import {
  AbstractEngine,
  ArcRotateCamera,
  Camera,
  Color3,
  Color4,
  Constants,
  DirectionalLight,
  HemisphericLight,
  ImageProcessingConfiguration,
  Mesh,
  MeshBuilder,
  PointLight,
  Quaternion,
  RawTexture,
  Scene,
  ShadowGenerator,
  SpotLight,
  StandardMaterial,
  TransformNode,
  UniversalCamera,
  Vector3,
  VertexBuffer,
  VertexData,
} from "@babylonjs/core";
import { GameEntity, GameScene, type ColorLike, type EntityFactory } from "./GameEntity";
import { bool, num, str, type ColorData, type ComponentData, type SceneFile } from "../scene/types";
import { decodeMesh, type SculptMesh } from "../sculpt/SculptMesh";
import { parseTilemap, type TileMapData } from "../sprites/sprite";
import { SpriteBinding } from "./SpriteBinding";
import { createWaterfallSpray } from "./waterfallParticles";
import { createCurtainNoiseTexture, CURTAIN_SPEED_PER_FLOW, curtainFoamIntensity, WaterfallCurtainPlugin } from "./waterfallCurtain";
import {
  addSunDisc, applyAtmosphere, atmosphereLook, type AtmosphereLook, RIPPLE_TEXTURE_SIZE, RIPPLE_TILES_PER_UNIT, rippleNormalPixels, rippleOffset,
  RIPPLE_OCTAVE1_WEIGHT, rippleOctave2Strength, rippleOffset2, WaterRippleOctavePlugin,
  reflectionStrength, rippleStrength, sunLook, WaterReflectionPlugin, waterReflectionTint, waterfallNotDrawn, waterNotDrawn,
} from "./environmentLook";

/** Component types this player draws or simulates. Anything else in a scene file is reported, not silently dropped. */
export const SUPPORTED_COMPONENTS: ReadonlySet<string> = new Set([
  "MeshPrimitiveComponent",
  "SculptMeshComponent",
  "ModelComponent",
  "ShapeRendererComponent",
  "TextComponent",
  "CameraComponent",
  "DirectionalLightComponent",
  "PointLightComponent",
  "SpotLightComponent",
  // 3D physics (TD-059, step 1): bodies and box, sphere and capsule colliders; hull and mesh colliders, joints (TD-064 step 2), characters and camera rigs (step 3) follow
  "RigidBody3DComponent",
  "BoxCollider3DComponent",
  "SphereCollider3DComponent",
  "CapsuleCollider3DComponent",
  "ConvexHullCollider3DComponent",
  "MeshCollider3DComponent",
  // A terrain's ground as a static triangle mesh once its file has loaded (roadmap M3.11)
  "TerrainCollider3DComponent",
  "Joint3DComponent",
  "CharacterController3DComponent",
  // Played by the ScenePlayer: it moves and turns the entity after physics (TD-050, TD-064)
  "CameraRigComponent",
  "SkyLightComponent",
  "ToneMappingComponent",
  // V08 (TD-113): the sky gradient and distance fog; weather, height fog and time of day are reported as not drawn
  "AtmosphereComponent",
  // V05 graceful translucent fallback (TD-113): renders tinted bounds without shoreline/foam shader; full visual parity in V08
  "WaterBodyComponent",
  "WaterfallComponent",
  "RigidBody2DComponent",
  "BoxCollider2DComponent",
  "EntityScriptBindingComponent",
  "AudioSource",
  "AudioListener",
  "MusicSource",
  // Played by the ScenePlayer: a clip on the entity's bones, and a visual script (TD-044)
  "AnimatorComponent",
  "GraphScriptComponent",
  // Pixel-art sprites and tile maps (TD-066): drawn from `.sprite` files that load after the scene is built; tile maps also collide (Physics2D)
  "SpriteAnimatorComponent",
  "TilemapComponent",
  // Heightmap ground from a `.terrain` file (roadmap M3.11), drawn once the file has loaded (TerrainLoader)
  "Terrain",
  // The editor's link from a placed prefab's entities to the prefab file (TD-027): nothing to draw or play, the entities' own copies
  // of the prefab's components are what play (roadmap M2b.6)
  "PrefabInstance",
  // Which scenario player owns the entity (TD-106): data for the scenario rules (roadmap A04, A05), nothing to draw; kept as written
  "OwnerComponent",
  // Played by the ScenePlayer: a placed character's NPC behaviour (TD-117), nothing to draw
  "NpcBehaviourComponent",
]);

/** Counts one more component feature the web does not draw (its data is kept unchanged, TD-106). */
function countNotDrawn(counts: Map<string, number>, key: string): void {
  counts.set(key, (counts.get(key) ?? 0) + 1);
}

/** Distance an orthographic game camera is pulled back along its view axis, so the z = 0 plane is in front of it. */
export const ORTHO_BACK_OFF = 1000;
/** Spacing in depth between flat shapes drawn at the same z, so later entities draw over earlier ones. */
const SHAPE_LAYER_STEP = 0.01;
/** Gap in draw order between entities' sprites and tile layers, which are transparent and so sorted by alphaIndex; it leaves room for a tile map's layers. */
export const ALPHA_INDEX_STEP = 100;
const SHADOW_MAP_SIZE = 2048;
/** Water surfaces get this many cells per side, so the shoreline tint (V08) has vertices along the shore. */
export const WATER_SUBDIVISIONS = 64;

/** Shadow depth bias and normal bias; scenes are hundreds of units wide, so the defaults for small scenes show acne. */
const SHADOW_BIAS = 0.001;
const SHADOW_NORMAL_BIAS = 0.02;
/** Clear colour behind scenes that have no sky light. */
const BACKGROUND = new Color4(0.08, 0.09, 0.12, 1);

/** A text component placed on screen. {@code data.text} is read every frame, so scripts change it freely. */
export interface TextItem {
  entity: GameEntity;
  data: Record<string, unknown>;
}

/** The scene's own camera, driven by the transform of the entity that carries the Camera component. */
export class GameCamera {
  private readonly component: ComponentData | undefined;
  constructor(
    readonly entity: GameEntity,
    readonly camera: UniversalCamera,
    readonly orthographic: boolean,
    private readonly orthoHeight: number,
  ) {
    this.component = entity.components.find((component) => component.type === "CameraComponent");
  }

  /** Moves the Babylon camera to where the camera entity is now, and fits an orthographic view to the aspect ratio. */
  sync(aspect: number): void {
    const config = this.component;
    if (config) this.camera.fov = num(config.data, "fieldOfView", 60) * Math.PI / 180;
    const node = this.entity.node;
    node.computeWorldMatrix(true);
    const scale = new Vector3();
    const rotation = new Quaternion();
    const position = new Vector3();
    node.getWorldMatrix().decompose(scale, rotation, position);
    if (this.orthographic) {
      // The camera looks along its -Z; step back along +Z so the plane the 2D scene lives on is in front of it
      position.addInPlace(new Vector3(0, 0, ORTHO_BACK_OFF).applyRotationQuaternion(rotation));
      const halfHeight = this.orthoHeight / 2;
      this.camera.orthoTop = halfHeight;
      this.camera.orthoBottom = -halfHeight;
      this.camera.orthoLeft = -halfHeight * aspect;
      this.camera.orthoRight = halfHeight * aspect;
    }
    this.camera.position.copyFrom(position);
    this.camera.rotationQuaternion = rotation;
  }
}

/** A sculpt in the scene: the mesh data brushes edit, and the Babylon mesh drawn from it. */
export interface SculptBinding {
  entity: GameEntity;
  data: SculptMesh;
  mesh: Mesh;
}

/** A glTF model a Model component names; {@link loadPendingModels} loads it under {@code holder}. */
export interface PendingModel {
  entity: GameEntity;
  /** Scales the model from metres to scene units. */
  holder: TransformNode;
  path: string;
}

/** A Sprite Animator waiting for its `.sprite`; {@link loadPendingSprites} gives the plane its texture. */
export interface PendingSprite {
  entity: GameEntity;
  binding: SpriteBinding;
  path: string;
  tint: ColorData;
}

/** A Tilemap waiting for its tile set (a `.sprite` whose frames are the tiles); {@link loadPendingSprites} builds a mesh for each visible layer. */
export interface PendingTilemap {
  entity: GameEntity;
  map: TileMapData;
  path: string;
  tint: ColorData;
  /** Depth of the tile map's first layer under its entity, and the gap between layers. */
  depth: number;
  layerStep: number;
  /** The entity's order in the scene; its layers draw in this order, then in layer order (see {@link ALPHA_INDEX_STEP}). */
  order: number;
}

/** A Mesh Primitive's `.material` waiting to load (roadmap M2.5); {@link loadPendingMaterials} puts it on the mesh. */
export interface PendingMaterial {
  entity: GameEntity;
  mesh: Mesh;
  path: string;
  /** A plane is drawn from both sides whatever its material says, as on the desktop. */
  twoSided: boolean;
}

/** A Terrain component waiting for its `.terrain` file (roadmap M3.11); {@link loadPendingTerrains} builds its mesh. */
export interface PendingTerrain {
  entity: GameEntity;
  path: string;
}

/** Animated graceful web fallback binding for V05 WaterBodyComponent and WaterfallComponent (TD-113). */
export interface WaterAnimationBinding {
  kind: "water" | "waterfall";
  entity: GameEntity;
  mesh: Mesh;
  material: StandardMaterial;
  flowSpeed: number;
  waveHeight: number;
  waveSpeed: number;
  /** Advances lightweight fallback surface/curtain animation for the given elapsed seconds. */
  update(elapsedSeconds: number): void;
  /** The component data the sky reflection reads (V08-002). */
  reflectionData: Record<string, unknown>;
}

export interface BuiltScene {
  scene: Scene;
  game: GameScene;
  /** The camera entity's camera, or null when the scene has none (the viewer camera is used then). */
  gameCamera: GameCamera | null;
  /** Orbit camera for scenes without a camera component. */
  viewerCamera: ArcRotateCamera;
  texts: TextItem[];
  /** The sculpts in the scene by entity id: the editable mesh data and the Babylon mesh that shows it. */
  sculpts: Map<string, SculptBinding>;
  /** Models waiting to be loaded (the scene is built at once; models arrive asynchronously). */
  pendingModels: PendingModel[];
  /** Models that failed to load, filled in by {@link loadPendingModels}. */
  modelFailures: { entityName: string; path: string; message: string }[];
  /** Sprite Animators and Tilemaps waiting for their sprite files (loaded asynchronously, like models). */
  pendingSprites: PendingSprite[];
  pendingTilemaps: PendingTilemap[];
  /** Sprite files that failed to load, filled in by {@link loadPendingSprites}. */
  spriteFailures: { entityName: string; path: string; message: string }[];
  /** Mesh Primitives whose `.material` files are loading; until then they show their own colour. */
  pendingMaterials: PendingMaterial[];
  /** Material files that failed to load, filled in by {@link loadPendingMaterials}. */
  materialFailures: { entityName: string; path: string; message: string }[];
  /** Terrain components waiting for their `.terrain` files (loaded asynchronously, like models). */
  pendingTerrains: PendingTerrain[];
  /** Terrain files that failed to load, filled in by {@link loadPendingTerrains}. */
  terrainFailures: { entityName: string; path: string; message: string }[];
  /** The scene's shadow generators, so meshes that arrive later (terrains) cast and receive shadows too. */
  shadowGenerators: ShadowGenerator[];
  /** The scene's Sprite Animators; the player advances them while the game runs. */
  sprites: SpriteBinding[];
  /** Graceful animated fallbacks for V05 WaterBodyComponent and WaterfallComponent (TD-113). */
  waterAnimations: WaterAnimationBinding[];
  /** Component types in the file that the player does not support, with how many components have each. */
  unsupported: Map<string, number>;
  /**
   * Features of water and waterfalls the web draws only in part (WEB-001), as "WaterBodyComponent ripples" with counts; the
   * components themselves are drawn, and their data is kept unchanged.
   */
  notDrawn: Map<string, number>;
}

/** Builds a Babylon scene and the entity tree from a scene file. Needs an engine, but not a canvas (tests use NullEngine). */
export function buildScene(engine: AbstractEngine, file: SceneFile): BuiltScene {
  const scene = new Scene(engine);
  // The desktop engine is right-handed with Y up and cameras looking along -Z; match it so files need no conversion
  scene.useRightHandedSystem = true;
  scene.clearColor = BACKGROUND;

  const entities = file.entities.map((data) => {
    const node = new TransformNode(data.name, scene);
    node.position.set(data.transform.position.x, data.transform.position.y, data.transform.position.z);
    const r = data.transform.rotation;
    node.rotationQuaternion = new Quaternion(r.x, r.y, r.z, r.w);
    node.scaling.set(data.transform.scale.x, data.transform.scale.y, data.transform.scale.z);
    const entity = new GameEntity(data, node);
    node.setEnabled(data.active);
    return entity;
  });
  const game = new GameScene(entities);
  for (const [index, data] of file.entities.entries()) {
    if (data.parentId === null) continue;
    const parent = game.getById(data.parentId);
    const entity = entities[index]!;
    if (!parent) throw new Error(`Entity '${data.name}' has parentId ${data.parentId}, which is not in the scene`);
    entity.parent = parent;
    parent.children.push(entity);
    entity.node.parent = parent.node;
  }

  const builtMeshes: { mesh: Mesh; castShadows: boolean; receiveShadows: boolean }[] = [];
  const texts: TextItem[] = [];
  const sculpts = new Map<string, SculptBinding>();
  const pendingModels: PendingModel[] = [];
  const pendingSprites: PendingSprite[] = [];
  const pendingTilemaps: PendingTilemap[] = [];
  const pendingTerrains: PendingTerrain[] = [];
  const pendingMaterials: PendingMaterial[] = [];
  const sprites: SpriteBinding[] = [];
  const waterAnimations: WaterAnimationBinding[] = [];
  const unsupported = new Map<string, number>();
  const notDrawn = new Map<string, number>();
  let sunLight: DirectionalLight | null = null;
  let skyLightIntensity: number | undefined;
  let sunCasts = false;
  const shadowLights: { light: DirectionalLight; mapSize: number; bias: number; normalBias: number; soft: boolean }[] = [];
  let gameCamera: GameCamera | null = null;
  let hasLight = false;
  let skyColor: Color3 | null = null;
  let atmosphere: AtmosphereLook | null = null;

  for (const [index, entity] of entities.entries()) {
    for (const component of entity.components) {
      if (!component.enabled) continue;
      if (!SUPPORTED_COMPONENTS.has(component.type)) {
        unsupported.set(component.type, (unsupported.get(component.type) ?? 0) + 1);
        continue;
      }
      switch (component.type) {
        case "MeshPrimitiveComponent": {
          const mesh = createPrimitive(scene, entity, component);
          builtMeshes.push({
            mesh,
            castShadows: bool(component.data, "castShadows", true),
            receiveShadows: bool(component.data, "receiveShadows", true),
          });
          // A material file (TD-081) replaces the colour once it has loaded (roadmap M2.5)
          const materialPath = str(component.data, "materialPath", "");
          if (materialPath !== "") {
            pendingMaterials.push({ entity, mesh, path: materialPath, twoSided: str(component.data, "shape") === "PLANE" });
          }
          break;
        }
        case "SculptMeshComponent": {
          const binding = createSculpt(scene, entity, component);
          sculpts.set(entity.id, binding);
          builtMeshes.push({ mesh: binding.mesh, castShadows: true, receiveShadows: true });
          break;
        }
        case "ModelComponent": {
          const holder = new TransformNode(`${entity.name} model`, scene);
          holder.parent = entity.node;
          const scale = num(component.data, "importScale", 100);
          holder.scaling.set(scale, scale, scale);
          pendingModels.push({ entity, holder, path: str(component.data, "model") });
          break;
        }
        case "ShapeRendererComponent":
          createShape(scene, entity, component, index);
          break;
        case "SpriteAnimatorComponent": {
          const pending = createSpriteAnimator(scene, entity, component, index);
          if (pending) {
            pendingSprites.push(pending);
            sprites.push(pending.binding);
            entity.sprite = pending.binding;
          }
          break;
        }
        case "TilemapComponent": {
          const pending = createTilemap(entity, component, index);
          if (pending) pendingTilemaps.push(pending);
          break;
        }
        case "Terrain": {
          const path = str(component.data, "terrainPath", "");
          if (path !== "") pendingTerrains.push({ entity, path });
          break;
        }
        case "TextComponent":
          texts.push({ entity, data: component.data });
          break;
        case "CameraComponent":
          gameCamera ??= createGameCamera(scene, entity, component);
          break;
        case "DirectionalLightComponent": {
          const light = createDirectionalLight(scene, entity, component);
          hasLight = true;
          // The sky's sun follows the shadow-casting light, or else the first one (as the desktop's SceneRenderer3D)
          if (sunLight === null || (!sunCasts && bool(component.data, "castShadows", false))) {
            sunLight = light;
            sunCasts = bool(component.data, "castShadows", false);
          }
          if (bool(component.data, "castShadows", false)) {
            const rawRes = num(component.data, "shadowMapResolution", 0);
            shadowLights.push({
              light,
              mapSize: rawRes > 0 ? rawRes : SHADOW_MAP_SIZE,
              bias: num(component.data, "shadowBias", SHADOW_BIAS),
              normalBias: num(component.data, "shadowNormalBias", SHADOW_NORMAL_BIAS),
              soft: bool(component.data, "softShadows", true),
            });
          }
          break;
        }
        case "PointLightComponent":
          createPointLight(scene, entity, component);
          hasLight = true;
          break;
        case "SpotLightComponent":
          createSpotLight(scene, entity, component);
          hasLight = true;
          break;
        case "SkyLightComponent":
          skyColor = createSkyLight(scene, entity, component);
          skyLightIntensity ??= num(component.data, "intensity", 1);
          hasLight = true;
          break;
        case "ToneMappingComponent":
          applyToneMapping(scene, component);
          break;
        case "AtmosphereComponent": {
          if (atmosphere) break; // the desktop draws one atmosphere: the first
          atmosphere = atmosphereLook(component.data);
          for (const feature of atmosphere.notDrawn) countNotDrawn(unsupported, `AtmosphereComponent ${feature}`);
          break;
        }
        case "WaterBodyComponent":
          waterAnimations.push(createWaterFallback(scene, entity, component));
          for (const feature of waterNotDrawn(component.data)) countNotDrawn(notDrawn, `WaterBodyComponent ${feature}`);
          break;
        case "WaterfallComponent":
          waterAnimations.push(createWaterfallFallback(scene, entity, component));
          for (const feature of waterfallNotDrawn(component.data)) countNotDrawn(notDrawn, `WaterfallComponent ${feature}`);
          break;
        default:
          break; // physics and scripts are started by the player, not drawn
      }
    }
  }

  if (!hasLight && (builtMeshes.length > 0 || waterAnimations.length > 0)) {
    // A 3D scene with no light of its own would render black; light it the way an editor viewport does
    new HemisphericLight("viewer light", new Vector3(0.3, 1, 0.2), scene).intensity = 1;
  }
  if (skyColor) {
    const sky: Color3 = skyColor;
    scene.clearColor = new Color4(sky.r, sky.g, sky.b, 1);
  }
  // The atmosphere's sky replaces the sky light's flat background colour
  // V08-002: every water surface reflects the sky the way the desktop's water shader does
  const reflectionTint = waterReflectionTint(atmosphere,
    skyColor ? { color: skyColor, intensity: skyLightIntensity ?? 1 } : null);
  for (const water of waterAnimations) {
    if (water.kind !== "water") continue;
    const strength = reflectionStrength(water.reflectionData);
    if (strength > 0 && !scene.getEngine().isWebGPU) new WaterReflectionPlugin(water.material).configure(reflectionTint, strength);
  }
  if (atmosphere) {
    applyAtmosphere(scene, atmosphere);
    if (sunLight !== null) {
      const sun = sunLook(sunLight.direction, sunLight.diffuse, sunLight.intensity * atmosphere.sunlight);
      if (sun) addSunDisc(scene, sun);
    }
  }
  const generators: ShadowGenerator[] = [];
  for (const shadow of shadowLights) {
    const generator = new ShadowGenerator(shadow.mapSize, shadow.light);
    generators.push(generator);
    generator.usePercentageCloserFiltering = shadow.soft;
    generator.bias = shadow.bias;
    generator.normalBias = shadow.normalBias;
    for (const entry of builtMeshes) {
      if (entry.castShadows) generator.addShadowCaster(entry.mesh);
      entry.mesh.receiveShadows = entry.receiveShadows;
    }
  }

  game.attachFactory(createEntityFactory(scene, generators));
  const frameMeshes = [...builtMeshes.map((entry) => entry.mesh), ...waterAnimations.map((entry) => entry.mesh)];
  const viewerCamera = createViewerCamera(scene, frameMeshes);
  const own: GameCamera | null = gameCamera;
  scene.activeCamera = own ? own.camera : viewerCamera;
  return {
    scene,
    game,
    gameCamera: own,
    viewerCamera,
    texts,
    sculpts,
    pendingModels,
    modelFailures: [],
    pendingSprites,
    pendingTilemaps,
    spriteFailures: [],
    pendingMaterials,
    materialFailures: [],
    pendingTerrains,
    terrainFailures: [],
    shadowGenerators: generators,
    sprites,
    waterAnimations,
    unsupported,
    notDrawn,
  };
}

let runtimeEntityCounter = 0;

/** Lets scripts add entities, meshes and shapes while the game runs; new meshes join the scene's shadows. */
function createEntityFactory(scene: Scene, generators: ShadowGenerator[]): EntityFactory {
  return {
    createEntity(name: string): GameEntity {
      const node = new TransformNode(name, scene);
      node.rotationQuaternion = Quaternion.Identity();
      return new GameEntity(
        {
          id: `runtime-${++runtimeEntityCounter}`,
          name,
          active: true,
          parentId: null,
          transform: { position: { x: 0, y: 0, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
          components: [],
        },
        node,
      );
    },
    addMeshPrimitive(entity: GameEntity, shape: string, size: Vector3, color: ColorLike): void {
      const component: ComponentData = {
        type: "MeshPrimitiveComponent",
        enabled: true,
        data: { shape, sizeX: size.x, sizeY: size.y, sizeZ: size.z, colorR: color.r, colorG: color.g, colorB: color.b, colorA: color.a ?? 1 },
      };
      entity.components.push(component);
      const mesh = createPrimitive(scene, entity, component);
      for (const generator of generators) generator.addShadowCaster(mesh);
      mesh.receiveShadows = generators.length > 0;
    },
    addShapeRenderer(entity: GameEntity, width: number, height: number, color: ColorLike): void {
      const component: ComponentData = {
        type: "ShapeRendererComponent",
        enabled: true,
        data: { width, height, shapeType: "FILLED", centered: true, color: { r: color.r, g: color.g, b: color.b, a: color.a ?? 1 } },
      };
      entity.components.push(component);
      createShape(scene, entity, component, scene.transformNodes.length);
    },
  };
}

function createPrimitive(scene: Scene, entity: GameEntity, component: ComponentData): Mesh {
  const d = component.data;
  const sx = num(d, "sizeX");
  const sy = num(d, "sizeY");
  const sz = num(d, "sizeZ");
  const shape = str(d, "shape");
  let mesh: Mesh;
  switch (shape) {
    case "BOX":
      mesh = MeshBuilder.CreateBox(entity.name, { width: sx, height: sy, depth: sz }, scene);
      break;
    case "SPHERE":
      mesh = MeshBuilder.CreateSphere(entity.name, { diameterX: sx, diameterY: sy, diameterZ: sz, segments: 24 }, scene);
      break;
    case "PLANE":
      // A flat sheet in the XZ plane facing up; its Y size is only thickness in the file
      mesh = MeshBuilder.CreateGround(entity.name, { width: sx, height: sz }, scene);
      break;
    default:
      throw new Error(`Entity '${entity.name}': unknown MeshPrimitive shape '${shape}'`);
  }
  const material = new StandardMaterial(`${entity.name} material`, scene);
  material.diffuseColor = new Color3(num(d, "colorR"), num(d, "colorG"), num(d, "colorB"));
  material.specularColor = new Color3(0.08, 0.08, 0.08);
  material.alpha = num(d, "colorA", 1);
  mesh.material = material;
  mesh.parent = entity.node;
  mesh.metadata = { entityId: entity.id };
  entity.meshes.push(mesh);
  return mesh;
}

/** Copies a sculpt's positions and normals into the Babylon mesh; called after every brush dab. */
export function updateSculptMesh(binding: SculptBinding): void {
  binding.mesh.updateVerticesData(VertexBuffer.PositionKind, binding.data.positions);
  binding.mesh.updateVerticesData(VertexBuffer.NormalKind, binding.data.normals);
  binding.mesh.refreshBoundingInfo();
}

/**
 * Graceful translucent web fallback for WaterBodyComponent (V05-009, TD-113).
 * Renders a double-sided tinted water surface with lightweight supported wave/flow animation while preserving all
 * desktop fields on component.data; full shoreline/shader parity is scheduled for V08.
 */
function createWaterFallback(scene: Scene, entity: GameEntity, component: ComponentData): WaterAnimationBinding {
  const d = component.data;
  const width = num(d, "width", 4000);
  const length = num(d, "length", 4000);
  // Enough vertices for the shoreline tint (V08) to follow the shore once the terrain under it has loaded
  const mesh = MeshBuilder.CreateGround(`${entity.name} water`, { width, height: length, subdivisions: WATER_SUBDIVISIONS }, scene);
  const material = new StandardMaterial(`${entity.name} water material`, scene);
  const deepR = num(d, "colorR", 0.12);
  const deepG = num(d, "colorG", 0.38);
  const deepB = num(d, "colorB", 0.46);
  const shallowR = num(d, "shallowR", deepR);
  const shallowG = num(d, "shallowG", deepG);
  const shallowB = num(d, "shallowB", deepB);
  const diffuse = new Color3(deepR * 0.7 + shallowR * 0.3, deepG * 0.7 + shallowG * 0.3, deepB * 0.7 + shallowB * 0.3);
  material.diffuseColor = diffuse;
  const roughness = num(d, "roughness", 0.12);
  material.specularColor = new Color3(0.55 * (1 - roughness * 0.6), 0.60 * (1 - roughness * 0.6), 0.65 * (1 - roughness * 0.6));
  const baseEmissive = new Color3(diffuse.r * 0.18, diffuse.g * 0.22, diffuse.b * 0.24);
  material.emissiveColor = baseEmissive.clone();
  material.alpha = num(d, "opacity", 0.7);
  material.backFaceCulling = false;
  material.needDepthPrePass = false;
  mesh.material = material;
  mesh.parent = entity.node;
  const waveHeight = num(d, "waveHeight", 4);
  const waveSpeed = num(d, "waveSpeed", 60);
  const flowSpeed = num(d, "flowSpeed", 24);
  const flowDirectionX = num(d, "flowDirectionX", 1);
  const flowDirectionZ = num(d, "flowDirectionZ", 0);
  // V08-002: the desktop's ripple normals (first octave), tiled in world units and carried along the flow; on WebGL also its
  // second octave (the desktop's default MEDIUM quality draws two), with the first lowered to the desktop's mix share
  const ripples = rippleStrength(d);
  let rippleTexture: RawTexture | null = null;
  let octave2: WaterRippleOctavePlugin | null = null;
  if (ripples > 0) {
    rippleTexture = RawTexture.CreateRGBATexture(rippleNormalPixels(), RIPPLE_TEXTURE_SIZE, RIPPLE_TEXTURE_SIZE, scene, true, false,
      Constants.TEXTURE_TRILINEAR_SAMPLINGMODE);
    rippleTexture.name = `${entity.name} ripples`;
    rippleTexture.wrapU = Constants.TEXTURE_WRAP_ADDRESSMODE;
    rippleTexture.wrapV = Constants.TEXTURE_WRAP_ADDRESSMODE;
    rippleTexture.uScale = width * RIPPLE_TILES_PER_UNIT;
    rippleTexture.vScale = length * RIPPLE_TILES_PER_UNIT;
    material.bumpTexture = rippleTexture;
    if (!scene.getEngine().isWebGPU) {
      octave2 = new WaterRippleOctavePlugin(material);
      octave2.configure(rippleOctave2Strength(ripples));
    }
    rippleTexture.level = octave2 ? ripples * RIPPLE_OCTAVE1_WEIGHT : ripples;
  }
  mesh.metadata = {
    entityId: entity.id,
    waterFallback: true,
    presetId: str(d, "presetId", ""),
    width,
    length,
    waveHeight,
    waveSpeed,
    flowSpeed,
    flowDirectionX,
    flowDirectionZ,
  };
  entity.meshes.push(mesh);
  return {
    kind: "water",
    reflectionData: d,
    entity,
    mesh,
    material,
    flowSpeed,
    waveHeight,
    waveSpeed,
    update(elapsedSeconds: number) {
      if (rippleTexture) {
        const offset = rippleOffset(elapsedSeconds, flowDirectionX, flowDirectionZ, flowSpeed);
        rippleTexture.uOffset = offset.u;
        rippleTexture.vOffset = offset.v;
      }
      if (octave2) {
        const offset2 = rippleOffset2(elapsedSeconds, flowDirectionX, flowDirectionZ, flowSpeed);
        octave2.setOffset(offset2.u, offset2.v);
      }
      if (waveHeight > 0 && waveSpeed > 0) {
        const rate = Math.max(0.4, Math.min(4.0, waveSpeed * 0.025));
        mesh.position.y = Math.sin(elapsedSeconds * rate) * Math.min(waveHeight * 0.25, 4.0);
      }
      if (flowSpeed > 0 || waveSpeed > 0) {
        const pulse = 0.88 + 0.12 * Math.sin(elapsedSeconds * Math.max(0.8, (flowSpeed + waveSpeed) * 0.015));
        material.emissiveColor.set(baseEmissive.r * pulse, baseEmissive.g * pulse, baseEmissive.b * pulse);
      }
    },
  };
}

/**
 * Graceful translucent visual-only web fallback for WaterfallComponent (V05-009, TD-113).
 * Renders a tinted vertical falling ribbon plus optional base splash disc preserving all desktop metadata;
 * full particle/foam shader parity is scheduled for V08.
 */
function createWaterfallFallback(scene: Scene, entity: GameEntity, component: ComponentData): WaterAnimationBinding {
  const d = component.data;
  const width = num(d, "width", 180);
  const height = num(d, "height", 420);
  const flowDirectionX = num(d, "flowDirectionX", 0);
  const flowDirectionZ = num(d, "flowDirectionZ", 1);
  const flowSpeed = num(d, "flowSpeed", 260);
  const splashIntensity = num(d, "splashIntensity", 0.8);
  const mesh = MeshBuilder.CreatePlane(`${entity.name} waterfall`, { width, height, sideOrientation: Mesh.DOUBLESIDE }, scene);
  const material = new StandardMaterial(`${entity.name} waterfall material`, scene);
  material.diffuseColor = new Color3(num(d, "colorR", 0.62), num(d, "colorG", 0.84), num(d, "colorB", 0.94));
  const baseEmissive = new Color3(0.18, 0.25, 0.30);
  material.emissiveColor = baseEmissive.clone();
  material.alpha = num(d, "opacity", 0.82);
  material.backFaceCulling = false;
  // V08-002: the desktop curtain's falling foam, lip and base foam and soft edges (WebGL; WebGPU keeps the plain curtain)
  const foamIntensity = curtainFoamIntensity(d);
  let curtain: WaterfallCurtainPlugin | null = null;
  if (foamIntensity > 0 && !scene.getEngine().isWebGPU) {
    curtain = new WaterfallCurtainPlugin(material);
    curtain.configure(width, height, flowSpeed * CURTAIN_SPEED_PER_FLOW, foamIntensity,
      createCurtainNoiseTexture(scene, `${entity.name} curtain noise`));
  }
  mesh.material = material;
  mesh.parent = entity.node;
  mesh.position.set(0, height * 0.5, 0);
  if (Math.hypot(flowDirectionX, flowDirectionZ) > 1e-5) {
    mesh.rotation.y = Math.atan2(flowDirectionX, flowDirectionZ);
  }
  mesh.metadata = {
    entityId: entity.id,
    waterfallFallback: true,
    width,
    height,
    flowDirectionX,
    flowDirectionZ,
    flowSpeed,
  };
  entity.meshes.push(mesh);
  // V08-002: the desktop's mist and splash spray (not an entity mesh: not picked, framed or used for physics)
  const spray = createWaterfallSpray(scene, entity.name, entity.node, d);
  if (splashIntensity > 0.001) {
    const splash = MeshBuilder.CreateDisc(`${entity.name} splash`, { radius: Math.max(width * 0.45, 30), tessellation: 16 }, scene);
    const splashMat = new StandardMaterial(`${entity.name} splash material`, scene);
    splashMat.diffuseColor = new Color3(0.86, 0.93, 0.97);
    splashMat.emissiveColor = new Color3(0.22, 0.26, 0.28);
    splashMat.alpha = Math.min(0.75, 0.35 * splashIntensity);
    splashMat.backFaceCulling = false;
    splash.material = splashMat;
    splash.parent = entity.node;
    splash.rotation.x = Math.PI / 2;
    splash.position.set(0, 4, 0);
    splash.metadata = { entityId: entity.id, waterfallSplashFallback: true };
    entity.meshes.push(splash);
  }
  return {
    kind: "waterfall",
    reflectionData: d,
    entity,
    mesh,
    material,
    flowSpeed,
    waveHeight: 0,
    waveSpeed: 0,
    update(elapsedSeconds: number) {
      spray?.update(elapsedSeconds);
      curtain?.setTime(elapsedSeconds);
      if (flowSpeed > 0) {
        const shimmer = 0.82 + 0.18 * Math.sin(elapsedSeconds * Math.max(1.5, flowSpeed * 0.02));
        material.emissiveColor.set(baseEmissive.r * shimmer, baseEmissive.g * shimmer, baseEmissive.b * shimmer);
      }
    },
  };
}

function createSculpt(scene: Scene, entity: GameEntity, component: ComponentData): SculptBinding {
  const d = component.data;
  const data = decodeMesh({ positions: str(d, "positions"), triangles: str(d, "triangles") });
  const mesh = new Mesh(entity.name, scene);
  const vertexData = new VertexData();
  vertexData.positions = data.positions;
  vertexData.indices = data.triangles;
  vertexData.normals = data.normals;
  vertexData.applyToMesh(mesh, true);
  const material = new StandardMaterial(`${entity.name} material`, scene);
  material.diffuseColor = new Color3(num(d, "colorR", 0.75), num(d, "colorG", 0.75), num(d, "colorB", 0.75));
  material.specularColor = new Color3(0.15, 0.15, 0.15);
  mesh.material = material;
  mesh.parent = entity.node;
  mesh.metadata = { entityId: entity.id };
  entity.meshes.push(mesh);
  return { entity, data, mesh };
}

function createShape(scene: Scene, entity: GameEntity, component: ComponentData, order: number): void {
  const d = component.data;
  const width = num(d, "width");
  const height = num(d, "height");
  const colorData = d["color"] as ColorData | undefined;
  if (!colorData) throw new Error(`Entity '${entity.name}': ShapeRenderer has no color`);
  const mesh = MeshBuilder.CreatePlane(entity.name, { width, height, sideOrientation: Mesh.DOUBLESIDE }, scene);
  const material = new StandardMaterial(`${entity.name} material`, scene);
  material.disableLighting = true;
  material.emissiveColor = new Color3(colorData.r, colorData.g, colorData.b);
  material.alpha = colorData.a;
  mesh.material = material;
  mesh.parent = entity.node;
  mesh.metadata = { entityId: entity.id };
  entity.meshes.push(mesh);
  // "centered" false means the shape grows right and up from the entity's position
  const centered = bool(d, "centered", true);
  mesh.position.set(centered ? 0 : width / 2, centered ? 0 : height / 2, order * SHAPE_LAYER_STEP);
}

/** Reads the tint of a sprite or tile map component (white when it has none). */
function tintOf(d: Record<string, unknown>): ColorData {
  const t = d["tint"] as Partial<ColorData> | undefined;
  return { r: t?.r ?? 1, g: t?.g ?? 1, b: t?.b ?? 1, a: t?.a ?? 1 };
}

/**
 * A plane for a Sprite Animator: a unit square that is hidden until its sprite loads, then sized to the sprite (or the component's width and height).
 * Returns null, and reports nothing, for a component without a sprite path: there is nothing to draw.
 */
function createSpriteAnimator(scene: Scene, entity: GameEntity, component: ComponentData, order: number): PendingSprite | null {
  const d = component.data;
  const path = typeof d["assetPath"] === "string" ? d["assetPath"] : "";
  if (path === "") return null;
  const mesh = MeshBuilder.CreatePlane(`${entity.name} sprite`, { width: 1, height: 1, updatable: true }, scene);
  mesh.parent = entity.node;
  mesh.metadata = { entityId: entity.id };
  mesh.setEnabled(false);
  mesh.position.z = order * SHAPE_LAYER_STEP;
  // Transparent meshes are sorted by distance, which ties for flat layers; the entity's order decides instead
  mesh.alphaIndex = order * ALPHA_INDEX_STEP;
  entity.meshes.push(mesh);
  const binding = new SpriteBinding(mesh, {
    tag: typeof d["tag"] === "string" && d["tag"] !== "" ? d["tag"] : null,
    speed: num(d, "speed", 1),
    loop: bool(d, "loop", true),
    playOnStart: bool(d, "playOnStart", true),
    flipX: bool(d, "flipX", false),
    flipY: bool(d, "flipY", false),
    width: num(d, "width", 0),
    height: num(d, "height", 0),
    centered: bool(d, "centered", true),
  });
  return { entity, binding, path, tint: tintOf(d) };
}

/** A tile map: its cells are read now, its meshes are made when the tile set loads. A map without a tile set draws nothing (it can still collide). */
function createTilemap(entity: GameEntity, component: ComponentData, order: number): PendingTilemap | null {
  const map = parseTilemap(component.data);
  if (map.tileSet === null) return null;
  return { entity, map, path: map.tileSet, tint: tintOf(component.data), depth: order * SHAPE_LAYER_STEP, layerStep: SHAPE_LAYER_STEP / (map.layers.length + 1), order };
}

function createGameCamera(scene: Scene, entity: GameEntity, component: ComponentData): GameCamera {
  const d = component.data;
  const camera = new UniversalCamera(entity.name, Vector3.Zero(), scene);
  camera.rotationQuaternion = new Quaternion();
  camera.minZ = num(d, "nearPlane", 1);
  camera.maxZ = num(d, "farPlane", 50000);
  const orthographic = str(d, "projection") === "ORTHOGRAPHIC";
  if (orthographic) {
    camera.mode = Camera.ORTHOGRAPHIC_CAMERA;
    // The camera sits ORTHO_BACK_OFF away from its entity, so the near plane must start closer than that
    camera.minZ = 0.1;
    camera.maxZ = Math.max(camera.maxZ, ORTHO_BACK_OFF * 10);
  } else {
    camera.fov = (num(d, "fieldOfView", 60) * Math.PI) / 180;
  }
  return new GameCamera(entity, camera, orthographic, num(d, "orthographicHeight", 480));
}

function createDirectionalLight(scene: Scene, entity: GameEntity, component: ComponentData): DirectionalLight {
  const d = component.data;
  const direction = new Vector3(num(d, "directionX"), num(d, "directionY"), num(d, "directionZ"));
  const light = new DirectionalLight(entity.name, direction.normalize(), scene);
  light.diffuse = new Color3(num(d, "colorR"), num(d, "colorG"), num(d, "colorB"));
  light.specular = light.diffuse.scale(0.4);
  light.intensity = num(d, "intensity", 1);
  light.position = entity.getWorldPosition();
  return light;
}

/** A point light that follows its entity, with the desktop component's color, intensity and range (scene units). */
function createPointLight(scene: Scene, entity: GameEntity, component: ComponentData): PointLight {
  const d = component.data;
  const light = new PointLight(entity.name, Vector3.Zero(), scene);
  light.parent = entity.node;
  light.diffuse = new Color3(num(d, "colorR"), num(d, "colorG"), num(d, "colorB"));
  light.specular = light.diffuse.scale(0.4);
  light.intensity = num(d, "intensity", 1);
  light.range = num(d, "range", 600);
  return light;
}

/** A spotlight that follows its entity with the desktop component's direction, color, intensity, range, and cone angles (V04). */
function createSpotLight(scene: Scene, entity: GameEntity, component: ComponentData): SpotLight {
  const d = component.data;
  const direction = new Vector3(num(d, "directionX", 0), num(d, "directionY", -1), num(d, "directionZ", 0)).normalize();
  const outerRad = (num(d, "outerAngle", 35) * Math.PI) / 180;
  const innerRad = (num(d, "innerAngle", 20) * Math.PI) / 180;
  const light = new SpotLight(entity.name, Vector3.Zero(), direction, outerRad * 2, num(d, "attenuation", 1), scene);
  light.parent = entity.node;
  light.innerAngle = innerRad * 2;
  light.diffuse = new Color3(num(d, "colorR", 1), num(d, "colorG", 0.96), num(d, "colorB", 0.88));
  light.specular = light.diffuse.scale(0.4);
  light.intensity = num(d, "intensity", 2);
  light.range = num(d, "range", 800);
  return light;
}

function createSkyLight(scene: Scene, entity: GameEntity, component: ComponentData): Color3 {
  const d = component.data;
  const light = new HemisphericLight(entity.name, new Vector3(0, 1, 0), scene);
  const sky = new Color3(num(d, "skyR"), num(d, "skyG"), num(d, "skyB"));
  light.diffuse = sky;
  light.groundColor = new Color3(num(d, "groundR"), num(d, "groundG"), num(d, "groundB"));
  light.specular = Color3.Black();
  light.intensity = num(d, "intensity", 1);
  return sky;
}

function applyToneMapping(scene: Scene, component: ComponentData): void {
  const config = scene.imageProcessingConfiguration;
  const operator = str(component.data, "operator");
  config.exposure = num(component.data, "exposure", 1);
  switch (operator) {
    case "NONE":
      config.toneMappingEnabled = false;
      break;
    case "REINHARD":
      config.toneMappingEnabled = true;
      config.toneMappingType = ImageProcessingConfiguration.TONEMAPPING_STANDARD;
      break;
    case "ACES_FILMIC":
      config.toneMappingEnabled = true;
      config.toneMappingType = ImageProcessingConfiguration.TONEMAPPING_ACES;
      break;
    default:
      throw new Error(`Unknown tone mapping operator '${operator}'`);
  }
}

/** An orbit camera that frames everything drawn, for scenes that bring no camera of their own. */
function createViewerCamera(scene: Scene, meshes: Mesh[]): ArcRotateCamera {
  const min = new Vector3(Infinity, Infinity, Infinity);
  const max = new Vector3(-Infinity, -Infinity, -Infinity);
  for (const mesh of meshes) {
    mesh.computeWorldMatrix(true);
    const box = mesh.getBoundingInfo().boundingBox;
    min.minimizeInPlace(box.minimumWorld);
    max.maximizeInPlace(box.maximumWorld);
  }
  const hasBounds = Number.isFinite(min.x);
  const center = hasBounds ? min.add(max).scale(0.5) : Vector3.Zero();
  const radius = hasBounds ? Math.max(Vector3.Distance(min, max), 100) : 500;
  const camera = new ArcRotateCamera("viewer", -Math.PI / 2, Math.PI / 3, radius, center, scene);
  camera.minZ = 1;
  camera.maxZ = radius * 20;
  camera.wheelPrecision = 50 / Math.max(radius / 500, 0.1);
  camera.lowerRadiusLimit = 1;
  return camera;
}
