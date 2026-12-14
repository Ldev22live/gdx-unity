import { describeMissingScripts, describeUnsupported } from "../project/contract";
import {
  Camera,
  Color3,
  Color4,
  GizmoManager,
  HighlightLayer,
  Matrix,
  Plane,
  Quaternion,
  Vector3,
  MeshBuilder,
  type AbstractMesh,
  type ArcRotateCamera,
  type LinesMesh,
} from "@babylonjs/core";
import { ScenePlayer } from "../runtime/ScenePlayer";
import type { BuiltScene } from "../runtime/SceneBuilder";
import { parseSceneFile, type SceneFile, type TransformData } from "../scene/types";
import { byId, h } from "./dom";
import { EditorModel, emptyScene } from "./EditorModel";
import { HierarchyPanel } from "./hierarchy";
import { InspectorPanel } from "./inspector";
import { ENTITY_PRESETS } from "./presets";
import { SculptMode } from "./sculptMode";
import { TerrainEditing } from "./terrainEditing";
import { VIEW_ANGLES, type ViewPreset } from "./worldShell";
import type { StudioCamera } from "./studioShell";
import {
  fitBounds, gridDrawn, gridStep, MAX_HALF_HEIGHT, MIN_HALF_HEIGHT, pointerNdc, screenAxes, SNAP_ROTATION_DEGREES, SNAP_SCALE, SNAP_TRANSLATION,
  STUDIO_VIEWS, wheelZoomFactor, zoomOrthoAtPointer, zoomPerspectiveAtPoint,
} from "./studioCamera";
import { PLACEMENT_TURN_STEP, wrapYaw } from "./prefabPalette";

export type Tool = "select" | "move" | "rotate" | "scale";

/** Pointer movement in pixels beyond which a press is a camera drag, not a click that selects. */
const CLICK_SLOP_PX = 4;
const HIGHLIGHT_COLOR = new Color3(1, 0.75, 0.2);
/** Each press of the brush-size key scales the radius by this factor, and each strength key adds or removes this much. */
const BRUSH_SIZE_STEP = 1.2;
const BRUSH_STRENGTH_STEP = 0.05;
/** How far past the scene's size the orbit camera sits when framing everything. */
const FRAME_MARGIN = 1.3;

interface CameraState {
  alpha: number;
  beta: number;
  radius: number;
  target: Vector3;
  /** The orthographic half-height when the Studio view is orthographic (Isometric, Top); null in perspective. */
  halfHeight: number | null;
}

/** The Studio grid's line colour and opacity: visible on the sky and the ground without hiding either. */
const GRID_COLOR = new Color4(0.78, 0.84, 0.95, 0.22);
/** The Studio grid spreads this many times past the framed world on each side. */
const GRID_EXTENT = 1.5;

interface SampleEntry {
  file: string;
  name: string;
}

/**
 * The web editor: wires the model (scene data and undo), the panels and the Babylon viewport together. The viewport shows
 * a scene built from the model's data; edits either move a node (transforms) or rebuild the scene (everything else).
 * Play runs a copy of the scene, so playing never changes what is being edited.
 */
export class EditorApp {
  readonly model: EditorModel;
  /** The player that draws the viewport; public so tests and tools can reach the Babylon scene. */
  readonly player: ScenePlayer;
  private readonly hierarchy: HierarchyPanel;
  private readonly inspector: InspectorPanel;
  private readonly status = byId("status");
  /** Brush painting on the selected sculpt; public so tests and tools can drive it. */
  readonly sculpt: SculptMode;
  /** Terrain sculpting and painting (roadmap A14); the World shell's Terrain palette turns it on. */
  readonly terrain: TerrainEditing;
  private tool: Tool = "move";
  private gizmos: GizmoManager | null = null;
  private highlight: HighlightLayer | null = null;
  private readonly instrumented = new WeakSet<object>();
  private dragBefore: TransformData | null = null;
  private cameraState: CameraState | null = null;
  private fileHandle: FileSystemFileHandle | null = null;
  private playing = false;
  /** True after opening a scene: its models are not in yet, so the view is framed again once they are. */
  private frameWhenModelsLoad = false;
  /** While set, a click on the map places something there (the World shell's palettes) instead of selecting. */
  private placement: ((point: { x: number; y: number; z: number }) => void) | null = null;
  private placementTurn = 0;
  private readonly updateListeners: (() => void)[] = [];
  /** The Studio shell's view (V08, TD-112): set by {@link enableStudioControls}; null keeps the World and Classic orbit view. */
  private studio: { camera: StudioCamera; halfHeight: number; grid: boolean; snap: boolean; erase: boolean } | null = null;
  private gridLines: LinesMesh | null = null;

  constructor(player: ScenePlayer, initial: SceneFile) {
    this.player = player;
    this.model = new EditorModel(initial);
    const onError = (message: string) => this.setStatus(message, true);
    this.hierarchy = new HierarchyPanel(byId("hierarchy"), this.model, onError);
    this.inspector = new InspectorPanel(byId("inspector"), this.model, onError);
    this.sculpt = new SculptMode(this.model, (message, isError = false) => this.setStatus(message, isError));
    this.terrain = new TerrainEditing(this.model, player);
    this.terrain.onStatus = (message, isError = false) => this.setStatus(message, isError);
    this.sculpt.onChange = () => {
      this.attachSelection();
      this.updateToolbar();
    };

    player.useGameCamera = false;
    player.onSceneBuilt = (built) => this.onSceneBuilt(built);
    player.onModelsLoaded = (_built, failures) => this.onModelsLoaded(failures);
    this.model.addListener((kind) => this.onModelChanged(kind));

    this.buildToolbar();
    this.bindKeyboard();
    window.addEventListener("beforeunload", (event) => {
      if (this.model.isDirty) event.preventDefault();
    });
    this.rebuild(true);
    this.updateToolbar();
  }

  // ---- Model -> view ------------------------------------------------------------------------------------------

  private onModelChanged(kind: string): void {
    switch (kind) {
      case "transform": {
        const id = this.model.selection;
        if (id !== null) this.applyTransformToNode(id);
        this.inspector.refreshTransform();
        break;
      }
      case "scene":
        this.rebuild(false);
        this.hierarchy.render();
        this.inspector.render();
        break;
      case "replaced":
        this.rebuild(false);
        this.hierarchy.render();
        this.inspector.render();
        break;
      case "selection":
        this.hierarchy.render();
        this.inspector.render();
        this.sculpt.selectionChanged();
        this.attachSelection();
        break;
    }
    this.updateToolbar();
  }

  /** Rebuilds the viewport scene from the model, keeping the camera where it was. */
  private rebuild(frame: boolean): void {
    this.rememberCamera();
    this.gizmos?.dispose();
    this.gizmos = null;
    this.highlight = null;
    this.sculpt.detach();
    this.terrain.detach();
    this.player.useGameCamera = this.playing;
    const report = this.player.load(structuredClone(this.model.file));
    if (frame) this.frameAll();
    this.frameWhenModelsLoad = frame;
    // Terrains arrive after the scene is built too; the Studio view fits the world again once they are drawn
    if (frame && this.studio) void this.player.terrainsReady.then(() => this.frameAll());
    // ... and the panels that show the map size redraw once they are in (handled for both edit and Play loads in onSceneBuilt)
    // Components the web view does not draw or run (an atmosphere, another client's data) are named, never dropped (TD-106)
    const notes = [describeUnsupported(new Map([...report.unsupportedComponents, ...report.notDrawnFeatures])), describeMissingScripts(report.missingScripts)].filter((n) => n !== "");
    this.setStatus(`${this.model.file.name}: ${this.model.file.entities.length} entities${notes.map((n) => `. ${n}`).join("")}`);
  }

  /** Models arrive after the scene is built: outline the selected one now, and frame the scene if a frame was waiting. */
  private onModelsLoaded(failures: { entityName: string; path: string; message: string }[]): void {
    if (this.playing) return;
    this.attachSelection();
    if (this.frameWhenModelsLoad) {
      this.frameWhenModelsLoad = false;
      this.frameAll();
    }
    if (failures.length > 0) {
      this.setStatus(`Could not load ${failures.length} model(s): ${failures[0]!.path}: ${failures[0]!.message}`, true);
    }
  }

  private rememberCamera(): void {
    const built = this.player.getBuilt();
    if (!built || this.playing) return;
    const camera = built.viewerCamera;
    this.cameraState = { alpha: camera.alpha, beta: camera.beta, radius: camera.radius, target: camera.target.clone(),
      halfHeight: camera.mode === Camera.ORTHOGRAPHIC_CAMERA && this.studio ? this.studio.halfHeight : null };
  }

  private onSceneBuilt(built: BuiltScene): void {
    // Refresh toolbar/status map-size label once async terrain meshes finish loading in both Edit and Play modes (V10-OBS-001)
    void this.player.terrainsReady.then(() => {
      if (this.player.getBuilt() === built) this.updateToolbar();
    });
    if (this.playing) return;
    if (this.studio) this.installStudioCamera(built);
    if (this.cameraState) this.restoreCamera(built.viewerCamera, this.cameraState);
    if (this.studio) {
      // A rebuilt scene has a fresh perspective camera: give it the Studio projection (and the Studio angle the first time)
      const view = STUDIO_VIEWS[this.studio.camera];
      built.viewerCamera.mode = view.orthographic ? Camera.ORTHOGRAPHIC_CAMERA : Camera.PERSPECTIVE_CAMERA;
      if (!this.cameraState) {
        built.viewerCamera.alpha = view.alpha;
        built.viewerCamera.beta = view.beta;
      }
      this.updateOrthoProjection(built);
    }
    this.gizmos = new GizmoManager(built.scene);
    this.gizmos.usePointerToAttachGizmos = false;
    this.highlight = new HighlightLayer("selection", built.scene);
    this.sculpt.attach(built);
    this.terrain.attach(built);
    this.applyTool();
    this.attachSelection();
    this.installPicking(built);
    if (this.studio) this.drawGrid();
  }

  private restoreCamera(camera: ArcRotateCamera, state: CameraState): void {
    // Setting the target makes the camera recompute its angles from where it is, so it goes first
    camera.target = state.target.clone();
    camera.alpha = state.alpha;
    camera.beta = state.beta;
    camera.radius = state.radius;
    if (this.studio && state.halfHeight !== null) this.studio.halfHeight = state.halfHeight;
  }

  /**
   * Moves the camera so everything in the scene is in view. The Studio view keeps its camera (Isometric, Top or Perspective) and fits
   * the world to the window (Fit World, Home); the World and Classic views reset the orbit, seeing flat 2D scenes head-on.
   */
  frameAll(): void {
    if (this.studio) {
      this.fitWorld();
      return;
    }
    this.frameOrbit();
  }

  private frameOrbit(): void {
    const built = this.player.getBuilt();
    if (!built) return;
    const min = new Vector3(Infinity, Infinity, Infinity);
    const max = new Vector3(-Infinity, -Infinity, -Infinity);
    let flat = true;
    for (const entity of built.game.entities) {
      for (const mesh of entity.meshes) {
        // A model's root node has no geometry; its box would be a point at the origin
        if (mesh.getTotalVertices() === 0) continue;
        mesh.computeWorldMatrix(true);
        const box = mesh.getBoundingInfo().boundingBox;
        min.minimizeInPlace(box.minimumWorld);
        max.maximizeInPlace(box.maximumWorld);
        // Ground (a Terrain) is 3D too: framed head-on it would be seen edge-on, and nothing on it could be clicked
        if (mesh.metadata && (entity.getComponent("MeshPrimitiveComponent") || entity.getComponent("ModelComponent")
          || entity.getComponent("SculptMeshComponent") || entity.getComponent("Terrain"))) flat = false;
      }
    }
    if (!Number.isFinite(min.x)) {
      for (const entity of built.game.entities) {
        const p = entity.getWorldPosition();
        min.minimizeInPlace(p);
        max.maximizeInPlace(p);
      }
    }
    const camera = built.viewerCamera;
    if (!Number.isFinite(min.x)) {
      camera.target = Vector3.Zero();
      camera.radius = 500;
      return;
    }
    const size = Math.max(Vector3.Distance(min, max), 100);
    camera.target = min.add(max).scale(0.5);
    camera.radius = size * FRAME_MARGIN;
    // Seen from +Z, like the game cameras; flat scenes straight on, 3D scenes from above and in front
    camera.alpha = Math.PI / 2;
    camera.beta = flat ? Math.PI / 2 : 1.1;
    camera.upperBetaLimit = Math.PI;
    camera.maxZ = Math.max(camera.maxZ, size * 40);
    this.cameraState = { alpha: camera.alpha, beta: camera.beta, radius: camera.radius, target: camera.target.clone(), halfHeight: null };
  }

  // ---- Studio view (V08): isometric camera, Fit, grid, snap, erase --------------------------------------------------------

  /**
   * Turns on the Studio shell's view (TD-112, the desktop's V02 ergonomics): the Isometric orthographic camera by default, wheel zoom that
   * keeps the point under the pointer still, Fit World and Fit Selection that keep the camera's angle, the grid and transform snapping.
   */
  enableStudioControls(): void {
    if (this.studio) return;
    this.studio = { camera: "isometric", halfHeight: 500, grid: true, snap: false, erase: false };
    const canvas = this.player.getBuilt()?.scene.getEngine().getRenderingCanvas();
    canvas?.addEventListener("wheel", (event) => this.onStudioWheel(event), { passive: false });
    const built = this.player.getBuilt();
    if (built && !this.playing) {
      this.installStudioCamera(built);
      this.setStudioCamera("isometric");
      this.drawGrid();
      void this.player.terrainsReady.then(() => this.fitWorld());
    }
  }

  /** The Studio view's state, or null outside the Studio shell. */
  get studioView(): { camera: StudioCamera; halfHeight: number; grid: boolean; snap: boolean; erase: boolean } | null {
    return this.studio ? { ...this.studio } : null;
  }

  /** Babylon's own wheel zoom is replaced by the anchored zoom; panning speed follows the zoom so a drag moves the map with the pointer. */
  private installStudioCamera(built: BuiltScene): void {
    const camera = built.viewerCamera;
    camera.inputs.removeByType("ArcRotateCameraMouseWheelInput");
    camera.panningInertia = 0;
    camera.inertia = 0.6;
    camera.upperBetaLimit = Math.PI / 2 - 0.01;
    built.scene.onBeforeRenderObservable.add(() => this.updateOrthoProjection(built));
  }

  private updateOrthoProjection(built: BuiltScene): void {
    const studio = this.studio;
    const camera = built.viewerCamera;
    if (!studio || this.playing || built.scene.activeCamera !== camera) return;
    const engine = built.scene.getEngine();
    const width = engine.getRenderWidth();
    const height = engine.getRenderHeight();
    if (width <= 0 || height <= 0) return;
    if (camera.mode === Camera.ORTHOGRAPHIC_CAMERA) {
      const aspect = width / height;
      camera.orthoTop = studio.halfHeight;
      camera.orthoBottom = -studio.halfHeight;
      camera.orthoLeft = -studio.halfHeight * aspect;
      camera.orthoRight = studio.halfHeight * aspect;
      // One CSS pixel of drag moves the map by one pixel's worth of world
      const cssHeight = height * engine.getHardwareScalingLevel();
      camera.panningSensibility = cssHeight / (2 * studio.halfHeight);
      // Far enough back that nothing in view is clipped by the near plane
      camera.radius = Math.max(camera.radius, studio.halfHeight * 4);
      camera.maxZ = Math.max(camera.maxZ, camera.radius * 4);
    } else {
      camera.panningSensibility = Math.max(1, (height * engine.getHardwareScalingLevel()) / Math.max(camera.radius, 1));
    }
  }

  /** Switches the Studio camera (Isometric, Top: orthographic; Perspective), keeping what it looks at and how much of it shows. */
  setStudioCamera(choice: StudioCamera): void {
    const studio = this.studio;
    const built = this.player.getBuilt();
    if (!studio || !built || this.playing) return;
    const camera = built.viewerCamera;
    const view = STUDIO_VIEWS[choice];
    const wasOrtho = camera.mode === Camera.ORTHOGRAPHIC_CAMERA;
    const fovHalf = Math.tan(camera.fov / 2);
    if (view.orthographic && !wasOrtho) studio.halfHeight = Math.max(MIN_HALF_HEIGHT, camera.radius * fovHalf);
    if (!view.orthographic && wasOrtho) camera.radius = Math.max(10, studio.halfHeight / fovHalf);
    camera.mode = view.orthographic ? Camera.ORTHOGRAPHIC_CAMERA : Camera.PERSPECTIVE_CAMERA;
    camera.alpha = view.alpha;
    camera.beta = view.beta;
    studio.camera = choice;
    this.updateOrthoProjection(built);
    this.drawGrid();
    this.rememberCamera();
    this.updateToolbar();
  }

  /** The world-space box of every drawn mesh (or of every entity's position when nothing has geometry); null for an empty scene. */
  private boundsOf(ids: Set<string> | null): { min: Vector3; max: Vector3 } | null {
    const built = this.player.getBuilt();
    if (!built) return null;
    const min = new Vector3(Infinity, Infinity, Infinity);
    const max = new Vector3(-Infinity, -Infinity, -Infinity);
    for (const entity of built.game.entities) {
      if (ids && !ids.has(entity.id)) continue;
      for (const mesh of entity.meshes) {
        if (mesh.getTotalVertices() === 0) continue;
        mesh.computeWorldMatrix(true);
        const box = mesh.getBoundingInfo().boundingBox;
        min.minimizeInPlace(box.minimumWorld);
        max.maximizeInPlace(box.maximumWorld);
      }
    }
    if (!Number.isFinite(min.x)) {
      for (const entity of built.game.entities) {
        if (ids && !ids.has(entity.id)) continue;
        const p = entity.getWorldPosition();
        min.minimizeInPlace(p);
        max.maximizeInPlace(p);
      }
    }
    return Number.isFinite(min.x) ? { min, max } : null;
  }

  /** Fit World (Home): the whole scene fills the window from the current Studio camera angle. */
  fitWorld(): void {
    this.fitTo(this.boundsOf(null));
  }

  /** Fit Selection (F): the selected entity fills the window from the current Studio camera angle; nothing selected fits the world. */
  fitSelection(): void {
    const id = this.model.selection;
    this.fitTo(id === null ? this.boundsOf(null) : this.boundsOf(new Set([id])));
  }

  private fitTo(bounds: { min: Vector3; max: Vector3 } | null): void {
    const studio = this.studio;
    const built = this.player.getBuilt();
    if (!studio || !built || this.playing) return;
    const camera = built.viewerCamera;
    if (!bounds) {
      camera.target = Vector3.Zero();
      studio.halfHeight = 500;
      this.rememberCamera();
      return;
    }
    const engine = built.scene.getEngine();
    const aspect = Math.max(engine.getRenderWidth(), 1) / Math.max(engine.getRenderHeight(), 1);
    const axes = screenAxes(camera.alpha, camera.beta, built.scene.useRightHandedSystem);
    const fit = fitBounds(bounds.min, bounds.max, axes.right, axes.up, aspect);
    camera.target = new Vector3(fit.target.x, fit.target.y, fit.target.z);
    studio.halfHeight = Math.min(MAX_HALF_HEIGHT, fit.halfHeight);
    if (camera.mode === Camera.ORTHOGRAPHIC_CAMERA) {
      camera.radius = Math.max(fit.radius * 2, studio.halfHeight * 4);
    } else {
      camera.radius = Math.max(fit.halfHeight / Math.tan(camera.fov / 2), 10);
    }
    camera.maxZ = Math.max(camera.maxZ, camera.radius * 4);
    this.updateOrthoProjection(built);
    this.rememberCamera();
    if (studio.grid) this.drawGrid();
  }

  /** Wheel zoom anchored at the pointer: the point under it stays under it (orthographic exactly, perspective on the picked point). */
  private onStudioWheel(event: WheelEvent): void {
    const studio = this.studio;
    const built = this.player.getBuilt();
    if (!studio || !built || this.playing || built.scene.activeCamera !== built.viewerCamera) return;
    event.preventDefault();
    const camera = built.viewerCamera;
    const factor = wheelZoomFactor(event.deltaY);
    const canvas = event.currentTarget as HTMLCanvasElement;
    const rect = canvas.getBoundingClientRect();
    const ndc = pointerNdc(event.clientX - rect.left, event.clientY - rect.top, rect.width, rect.height);
    if (camera.mode === Camera.ORTHOGRAPHIC_CAMERA) {
      const axes = screenAxes(camera.alpha, camera.beta, built.scene.useRightHandedSystem);
      const zoomed = zoomOrthoAtPointer({ halfHeight: studio.halfHeight, target: camera.target }, axes.right, axes.up, ndc.x, ndc.y,
        rect.width / rect.height, factor);
      studio.halfHeight = zoomed.halfHeight;
      camera.target = new Vector3(zoomed.target.x, zoomed.target.y, zoomed.target.z);
    } else {
      const scene = built.scene;
      const hit = scene.pick(scene.pointerX, scene.pointerY, (mesh) => mesh.isPickable && mesh.isEnabled());
      const point = hit?.hit && hit.pickedPoint ? { x: hit.pickedPoint.x, y: hit.pickedPoint.y, z: hit.pickedPoint.z } : null;
      const zoomed = zoomPerspectiveAtPoint({ radius: camera.radius, target: camera.target }, point, factor, 1, camera.maxZ / 2);
      camera.radius = zoomed.radius;
      camera.target = new Vector3(zoomed.target.x, zoomed.target.y, zoomed.target.z);
    }
    this.updateOrthoProjection(built);
    this.rememberCamera();
  }

  /** Shows or hides the Studio grid (G). */
  setGridVisible(visible: boolean): void {
    if (!this.studio) return;
    this.studio.grid = visible;
    this.drawGrid();
    this.updateToolbar();
  }

  /** Turns transform snapping on or off (X): 10 units, 15 degrees and 0.1 scale steps, the desktop's defaults. */
  setSnap(enabled: boolean): void {
    if (!this.studio) return;
    this.studio.snap = enabled;
    this.applyTool();
    this.updateToolbar();
  }

  /** Arms the Erase tool: a click on a placed object deletes it (one undo step); the ground is never erased. */
  setErase(enabled: boolean): void {
    if (!this.studio) return;
    this.studio.erase = enabled;
    if (enabled) {
      this.placement = null;
      this.setTool("select");
    }
    this.updateToolbar();
  }

  /** The grid on the ground plane (y = 0) under the framed world, with a 1-2-5 step; rebuilt with the scene and on Fit. */
  private drawGrid(): void {
    this.gridLines?.dispose();
    this.gridLines = null;
    const built = this.player.getBuilt();
    if (!this.studio || !gridDrawn(this.studio.grid, this.studio.camera) || !built || this.playing) return;
    const bounds = this.boundsOf(null);
    const centreX = bounds ? (bounds.min.x + bounds.max.x) / 2 : 0;
    const centreZ = bounds ? (bounds.min.z + bounds.max.z) / 2 : 0;
    const span = bounds ? Math.max(bounds.max.x - bounds.min.x, bounds.max.z - bounds.min.z, 100) : 1000;
    const step = gridStep(span);
    const half = Math.ceil((span * GRID_EXTENT) / step) * step;
    const x0 = Math.round(centreX / step) * step;
    const z0 = Math.round(centreZ / step) * step;
    const lines: Vector3[][] = [];
    for (let d = -half; d <= half + 1e-6; d += step) {
      lines.push([new Vector3(x0 + d, 0, z0 - half), new Vector3(x0 + d, 0, z0 + half)]);
      lines.push([new Vector3(x0 - half, 0, z0 + d), new Vector3(x0 + half, 0, z0 + d)]);
    }
    const grid = MeshBuilder.CreateLineSystem("studio grid", { lines }, built.scene);
    grid.color = new Color3(GRID_COLOR.r, GRID_COLOR.g, GRID_COLOR.b);
    grid.alpha = GRID_COLOR.a;
    grid.isPickable = false;
    grid.metadata = { studioGrid: true, step };
    this.gridLines = grid;
  }

  // ---- Selection, picking, gizmos -----------------------------------------------------------------------------

  private installPicking(built: BuiltScene): void {
    let down: { x: number; y: number } | null = null;
    built.scene.onPointerObservable.add((info) => {
      const event = info.event as PointerEvent;
      if (info.type === 1 /* POINTERDOWN */) {
        down = event.button === 0 ? { x: event.clientX, y: event.clientY } : null;
      } else if (info.type === 2 /* POINTERUP */ && down !== null) {
        const moved = Math.hypot(event.clientX - down.x, event.clientY - down.y);
        down = null;
        if (moved > CLICK_SLOP_PX || this.dragBefore !== null || this.sculpt.isEnabled || this.terrain.isEnabled) return;
        if (this.placement) {
          const point = this.groundPoint(built);
          if (point) this.placement(point);
          else this.setStatus("Nothing to place on there: click the ground or an object", true);
          return;
        }
        const pick = built.scene.pick(built.scene.pointerX, built.scene.pointerY, (mesh) => mesh.metadata?.entityId !== undefined);
        const id = pick?.pickedMesh?.metadata?.entityId as string | undefined;
        if (this.studio?.erase && id !== undefined) {
          this.eraseEntity(id);
          return;
        }
        this.model.select(id ?? null);
      }
    });
  }

  private attachSelection(): void {
    const built = this.player.getBuilt();
    if (!built || !this.gizmos || !this.highlight) return;
    this.highlight.removeAllMeshes();
    const id = this.model.selection;
    const entity = id === null ? undefined : built.game.getById(id);
    if (!entity) {
      this.gizmos.attachToNode(null);
      return;
    }
    if (this.sculpt.isEnabled) {
      // The glow and the gizmo would hide the surface being painted
      this.gizmos.attachToNode(null);
      return;
    }
    for (const mesh of entity.meshes as AbstractMesh[]) this.highlight.addMesh(mesh as never, HIGHLIGHT_COLOR);
    this.gizmos.attachToNode(this.tool === "select" ? null : entity.node);
  }

  setTool(tool: Tool): void {
    this.sculpt.exit();
    this.tool = tool;
    this.applyTool();
    this.attachSelection();
    this.updateToolbar();
  }

  private applyTool(): void {
    const gizmos = this.gizmos;
    if (!gizmos) return;
    gizmos.positionGizmoEnabled = this.tool === "move";
    gizmos.rotationGizmoEnabled = this.tool === "rotate";
    gizmos.scaleGizmoEnabled = this.tool === "scale";
    // Studio Snap (X): the desktop's TransformSnapSettings steps; 0 is free movement
    const snapOn = this.studio?.snap === true;
    if (gizmos.gizmos.positionGizmo) gizmos.gizmos.positionGizmo.snapDistance = snapOn ? SNAP_TRANSLATION : 0;
    if (gizmos.gizmos.rotationGizmo) gizmos.gizmos.rotationGizmo.snapDistance = snapOn ? (SNAP_ROTATION_DEGREES * Math.PI) / 180 : 0;
    if (gizmos.gizmos.scaleGizmo) gizmos.gizmos.scaleGizmo.snapDistance = snapOn ? SNAP_SCALE : 0;
    // Each gizmo reports the start and end of a drag; one drag becomes one undo step
    const active = [gizmos.gizmos.positionGizmo, gizmos.gizmos.rotationGizmo, gizmos.gizmos.scaleGizmo];
    for (const gizmo of active) {
      if (!gizmo || this.instrumented.has(gizmo)) continue;
      this.instrumented.add(gizmo);
      gizmo.onDragStartObservable.add(() => (this.dragBefore = this.currentTransform()));
      gizmo.onDragEndObservable.add(() => this.commitDrag());
    }
  }

  private currentTransform(): TransformData | null {
    const id = this.model.selection;
    const entity = id === null ? undefined : this.player.getBuilt()?.game.getById(id);
    if (!entity) return null;
    const node = entity.node;
    const q = node.rotationQuaternion ?? Quaternion.Identity();
    return {
      position: { x: node.position.x, y: node.position.y, z: node.position.z },
      rotation: { x: q.x, y: q.y, z: q.z, w: q.w },
      scale: { x: node.scaling.x, y: node.scaling.y, z: node.scaling.z },
    };
  }

  private commitDrag(): void {
    const after = this.currentTransform();
    const before = this.dragBefore;
    const id = this.model.selection;
    // The press that ends a gizmo drag also reaches the picking handler; clear the flag only after it has run
    setTimeout(() => (this.dragBefore = null), 0);
    if (!after || !before || id === null || JSON.stringify(after) === JSON.stringify(before)) return;
    const label = this.tool === "rotate" ? "Rotate" : this.tool === "scale" ? "Scale" : "Move";
    this.model.setTransform(id, after, label);
  }

  private applyTransformToNode(id: string): void {
    const entity = this.player.getBuilt()?.game.getById(id);
    if (!entity) return;
    const t = this.model.require(id).transform;
    entity.node.position.set(t.position.x, t.position.y, t.position.z);
    entity.node.rotationQuaternion = new Quaternion(t.rotation.x, t.rotation.y, t.rotation.z, t.rotation.w);
    entity.node.scaling.set(t.scale.x, t.scale.y, t.scale.z);
  }

  /** The point under the pointer: on the first mesh hit, else on the ground plane (y = 0); null when the ray misses both. */
  private groundPoint(built: BuiltScene): { x: number; y: number; z: number } | null {
    const scene = built.scene;
    const hit = scene.pick(scene.pointerX, scene.pointerY, (mesh) => mesh.isPickable && mesh.isEnabled() && mesh.isVisible);
    if (hit?.hit && hit.pickedPoint) return { x: hit.pickedPoint.x, y: hit.pickedPoint.y, z: hit.pickedPoint.z };
    const ray = scene.createPickingRay(scene.pointerX, scene.pointerY, Matrix.Identity(), scene.activeCamera);
    const distance = ray.intersectsPlane(Plane.FromPositionAndNormal(Vector3.Zero(), Vector3.Up()));
    if (distance === null || distance < 0) return null;
    const p = ray.origin.add(ray.direction.scale(distance));
    return { x: p.x, y: 0, z: p.z };
  }

  /**
   * Arms placement: each click on the map calls {@code handler} with the point clicked, until {@link disarmPlacement} (the World
   * shell's palettes; Escape stops it). Selecting by clicking is off meanwhile.
   */
  armPlacement(handler: (point: { x: number; y: number; z: number }) => void): void {
    this.placement = handler;
  }

  disarmPlacement(): void {
    this.placement = null;
  }

  get isPlacing(): boolean {
    return this.placement !== null;
  }

  /** The turn the next placed prefab gets about the up axis, in degrees from 0 up to 360; [ and ] change it while placing (PP-3). */
  get placementYaw(): number {
    return this.placementTurn;
  }

  /** Turns the next placement by `steps` of {@link PLACEMENT_TURN_STEP} and says so in the status line. */
  turnPlacement(steps: number): void {
    this.placementTurn = wrapYaw(this.placementTurn + steps * PLACEMENT_TURN_STEP);
    this.setStatus(`Placing turned to ${Math.round(this.placementTurn)}°`);
  }

  get isPlaying(): boolean {
    return this.playing;
  }

  get currentTool(): Tool {
    return this.tool;
  }

  /** Turns the editor's orbit camera to a preset (the World shell's camera chip), keeping what it looks at and how far away. */
  setViewPreset(preset: ViewPreset): void {
    const built = this.player.getBuilt();
    if (!built || this.playing) return;
    const angles = VIEW_ANGLES[preset];
    built.viewerCamera.alpha = angles.alpha;
    built.viewerCamera.beta = angles.beta;
    this.rememberCamera();
  }

  /** Where the editor's view is centred (the orbit camera's target), in scene units; the origin before a scene is built. */
  viewCentre(): { x: number; y: number; z: number } {
    const target = this.player.getBuilt()?.viewerCamera.target;
    return target ? { x: target.x, y: target.y, z: target.z } : { x: 0, y: 0, z: 0 };
  }

  /** Calls {@code listener} whenever the toolbar state changes (selection, undo, play, file). */
  onUpdate(listener: () => void): void {
    this.updateListeners.push(listener);
  }

  /** Shows a message in the status line. */
  showStatus(message: string, isError = false): void {
    this.setStatus(message, isError);
  }

  // ---- Commands -----------------------------------------------------------------------------------------------

  addEntity(preset: string): void {
    this.model.addEntity(preset, null);
  }

  deleteSelected(): void {
    const id = this.model.selection;
    if (id === null) return;
    try {
      this.model.deleteEntity(id);
    } catch (error) {
      this.setStatus(error instanceof Error ? error.message : String(error), true);
    }
  }

  duplicateSelected(): void {
    const id = this.model.selection;
    if (id !== null) this.model.duplicateEntity(id);
  }

  /** Where an entity's origin appears in the view, in canvas pixels, or null when it is not in the scene. Used by tests. */
  screenPositionOf(id: string): { x: number; y: number } | null {
    const built = this.player.getBuilt();
    const entity = built?.game.getById(id);
    const camera = built?.scene.activeCamera;
    if (!built || !entity || !camera) return null;
    const engine = built.scene.getEngine();
    const viewport = camera.viewport.toGlobal(engine.getRenderWidth(), engine.getRenderHeight());
    const point = Vector3.Project(entity.getWorldPosition(), Matrix.Identity(), built.scene.getTransformMatrix(), viewport);
    // Babylon's pixels count the hardware scaling; the page sees CSS pixels
    const scale = engine.getHardwareScalingLevel();
    return { x: point.x * scale, y: point.y * scale };
  }

  /** Erase tool: deletes a placed object (one undo step). The ground (a Terrain) is sculpted and painted, never erased. */
  eraseEntity(id: string): void {
    const entity = this.model.file.entities.find((e) => e.id === id);
    if (!entity) return;
    if (entity.components.some((c) => c.type === "Terrain")) {
      this.setStatus("Erase removes placed objects; the ground is changed with Paint and Sculpt", true);
      return;
    }
    this.model.select(id);
    this.deleteSelected();
    this.setStatus(`Erased ${entity.name} (Ctrl+Z brings it back)`);
  }

  focusSelected(): void {
    if (this.studio) {
      this.fitSelection();
      return;
    }
    const id = this.model.selection;
    const built = this.player.getBuilt();
    const entity = id === null ? undefined : built?.game.getById(id);
    if (!built || !entity) return;
    built.viewerCamera.target = entity.getWorldPosition();
  }

  togglePlay(): void {
    if (this.playing) this.stop();
    else this.play();
  }

  private play(): void {
    this.sculpt.exit();
    this.placement = null;
    this.rememberCamera();
    this.gizmos?.dispose();
    this.gizmos = null;
    this.gridLines = null;
    this.playing = true;
    document.body.classList.add("playing");
    this.player.useGameCamera = true;
    // Play works on a copy of the scene: the model is never touched
    this.player.load(structuredClone(this.model.file));
    this.player.play();
    this.setStatus("Playing. Click the view and use the game's keys.");
    this.updateToolbar();
  }

  private stop(): void {
    this.player.stop();
    this.playing = false;
    document.body.classList.remove("playing");
    this.rebuild(false);
    this.updateToolbar();
  }

  // ---- Files --------------------------------------------------------------------------------------------------

  private confirmDiscard(): boolean {
    return !this.model.isDirty || window.confirm("This scene has unsaved changes. Discard them?");
  }

  newScene(): void {
    if (!this.confirmDiscard()) return;
    this.fileHandle = null;
    this.model.load(emptyScene());
    this.rebuild(true);
  }

  openText(text: string, handle: FileSystemFileHandle | null = null): void {
    let file: SceneFile;
    try {
      file = parseSceneFile(text);
    } catch (error) {
      this.setStatus(`Cannot open: ${error instanceof Error ? error.message : String(error)}`, true);
      return;
    }
    this.fileHandle = handle;
    this.model.load(file);
    this.rebuild(true);
  }

  async openSample(file: string): Promise<void> {
    if (!this.confirmDiscard()) return;
    const response = await fetch(`samples/${file}`);
    if (!response.ok) throw new Error(`Could not load samples/${file}: HTTP ${response.status}`);
    this.openText(await response.text());
  }

  async openFromDisk(): Promise<void> {
    if (!this.confirmDiscard()) return;
    const picker = (window as unknown as { showOpenFilePicker?: (o: object) => Promise<FileSystemFileHandle[]> }).showOpenFilePicker;
    if (picker) {
      const [handle] = await picker({ types: [{ description: "urGameForge scene", accept: { "application/json": [".json"] } }] });
      if (!handle) return;
      this.openText(await (await handle.getFile()).text(), handle);
      return;
    }
    const input = h("input", { type: "file", accept: ".json,application/json" }) as HTMLInputElement;
    input.addEventListener("change", async () => {
      const file = input.files?.[0];
      if (file) this.openText(await file.text());
    });
    input.click();
  }

  /** Saves to the file the scene came from when the browser allows it, otherwise downloads it. */
  async save(): Promise<void> {
    const text = this.model.serialize();
    const picker = (window as unknown as { showSaveFilePicker?: (o: object) => Promise<FileSystemFileHandle> }).showSaveFilePicker;
    try {
      if (picker) {
        this.fileHandle ??= await picker({
          suggestedName: `${this.model.file.name.replace(/[^\w-]+/g, "-").toLowerCase() || "scene"}.json`,
          types: [{ description: "urGameForge scene", accept: { "application/json": [".json"] } }],
        });
        const writable = await this.fileHandle.createWritable();
        await writable.write(text);
        await writable.close();
      } else {
        const link = h("a", { download: `${this.model.file.name || "scene"}.json` }) as HTMLAnchorElement;
        link.href = URL.createObjectURL(new Blob([text], { type: "application/json" }));
        link.click();
        URL.revokeObjectURL(link.href);
      }
      this.model.markSaved();
      this.setStatus("Saved");
      this.updateToolbar();
    } catch (error) {
      if (error instanceof DOMException && error.name === "AbortError") return;
      this.setStatus(`Cannot save: ${error instanceof Error ? error.message : String(error)}`, true);
    }
  }

  // ---- Toolbar and keyboard -----------------------------------------------------------------------------------

  private buildToolbar(): void {
    const click = (id: string, run: () => void) => byId(id).addEventListener("click", run);
    click("new", () => this.newScene());
    click("open", () => void this.openFromDisk().catch((e) => this.setStatus(String(e), true)));
    click("save", () => void this.save());
    click("undo", () => this.model.undo());
    click("redo", () => this.model.redo());
    click("play", () => this.togglePlay());
    click("delete", () => this.deleteSelected());
    click("duplicate", () => this.duplicateSelected());
    click("frame", () => this.frameAll());
    click("tool-sculpt", () => this.sculpt.toggle());
    for (const tool of ["select", "move", "rotate", "scale"] as const) click(`tool-${tool}`, () => this.setTool(tool));

    const add = byId<HTMLSelectElement>("add");
    for (const [key, preset] of Object.entries(ENTITY_PRESETS)) add.append(h("option", { value: key }, preset.label));
    add.addEventListener("change", () => {
      if (add.value) this.addEntity(add.value);
      add.value = "";
    });

    const samples = byId<HTMLSelectElement>("samples");
    samples.addEventListener("change", () => {
      const file = samples.value;
      samples.value = "";
      if (file) this.openSample(file).catch((e) => this.setStatus(String(e), true));
    });
    fetch("samples/index.json")
      .then((response) => (response.ok ? (response.json() as Promise<SampleEntry[]>) : []))
      .then((entries) => {
        for (const entry of entries) samples.append(h("option", { value: entry.file }, entry.name));
      })
      .catch(() => undefined);
  }

  private updateToolbar(): void {
    byId<HTMLButtonElement>("undo").disabled = !this.model.canUndo || this.playing;
    byId<HTMLButtonElement>("redo").disabled = !this.model.canRedo || this.playing;
    byId<HTMLButtonElement>("undo").title = this.model.undoLabel ? `Undo ${this.model.undoLabel} (Ctrl+Z)` : "Undo (Ctrl+Z)";
    byId<HTMLButtonElement>("redo").title = this.model.redoLabel ? `Redo ${this.model.redoLabel} (Ctrl+Y)` : "Redo (Ctrl+Y)";
    byId("play").textContent = this.playing ? "■ Stop" : "▶ Play";
    byId("dirty").textContent = this.model.isDirty ? "●" : "";
    byId("title").textContent = this.model.file.name;
    const hasSelection = this.model.selection !== null;
    byId<HTMLButtonElement>("delete").disabled = !hasSelection;
    byId<HTMLButtonElement>("duplicate").disabled = !hasSelection;
    for (const tool of ["select", "move", "rotate", "scale"] as const) {
      byId(`tool-${tool}`).classList.toggle("active", this.tool === tool);
    }
    for (const listener of this.updateListeners) listener();
  }

  private bindKeyboard(): void {
    window.addEventListener("keydown", (event) => {
      const target = event.target as HTMLElement | null;
      const typing = target !== null && (target.tagName === "INPUT" || target.tagName === "SELECT" || target.tagName === "TEXTAREA");
      const ctrl = event.ctrlKey || event.metaKey;
      // The Music tab has its own keys (and its own Save)
      if (document.body.classList.contains("music")) return;
      if (ctrl && event.key.toLowerCase() === "s") {
        event.preventDefault();
        void this.save();
        return;
      }
      if (this.playing || typing) return;
      if (event.key === "Escape" && this.sculpt.isEnabled) {
        this.sculpt.exit();
        return;
      }
      if (event.key === "Escape" && this.placement) {
        this.disarmPlacement();
        this.setStatus("Placing stopped");
        this.updateToolbar();
        return;
      }
      if (this.sculpt.isEnabled && !ctrl) {
        // The desktop's brush keys: ] and [ for size, = and - for strength
        const keys: Record<string, [number, number]> = { "]": [BRUSH_SIZE_STEP, 0], "[": [1 / BRUSH_SIZE_STEP, 0], "=": [1, BRUSH_STRENGTH_STEP], "-": [1, -BRUSH_STRENGTH_STEP] };
        const adjust = keys[event.key];
        if (adjust) {
          this.sculpt.adjustBrush(adjust[0], adjust[1]);
          return;
        }
      }
      if (this.placement && !ctrl && (event.key === "[" || event.key === "]")) {
        // Turn the next placement (PP-3); while sculpting the same keys size the brush, above
        this.turnPlacement(event.key === "]" ? 1 : -1);
        return;
      }
      if (!ctrl && event.key.toLowerCase() === "b") {
        this.sculpt.toggle();
        return;
      }
      if (ctrl && event.key.toLowerCase() === "z") {
        event.preventDefault();
        if (event.shiftKey) this.model.redo();
        else this.model.undo();
      } else if (ctrl && event.key.toLowerCase() === "y") {
        event.preventDefault();
        this.model.redo();
      } else if (ctrl && event.key.toLowerCase() === "d") {
        event.preventDefault();
        this.duplicateSelected();
      } else if (!ctrl && event.key === "Delete") {
        this.deleteSelected();
      } else if (!ctrl && event.key.toLowerCase() === "q") this.setTool("select");
      else if (!ctrl && event.key.toLowerCase() === "w") this.setTool("move");
      else if (!ctrl && event.key.toLowerCase() === "e") this.setTool("rotate");
      else if (!ctrl && event.key.toLowerCase() === "r") this.setTool("scale");
      else if (!ctrl && event.key.toLowerCase() === "f") this.focusSelected();
    });
  }

  private setStatus(message: string, isError = false): void {
    this.status.textContent = message;
    this.status.classList.toggle("error", isError);
  }
}
