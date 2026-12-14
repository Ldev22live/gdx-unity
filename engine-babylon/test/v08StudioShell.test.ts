import { ArcRotateCamera, Camera, NullEngine, Scene, Vector3 } from "@babylonjs/core";
import { describe, expect, it } from "vitest";
import {
  entitiesWith, layoutStyle, LIGHTING_COMPONENTS, mapSizeLabel, materialSwatches, RAIL_TOOLS, railToolForBrush, savedLabel,
  STUDIO_CAMERAS, STUDIO_MIN_COLLAPSED_SHARE, studioViewportShare, WATER_COMPONENTS, WORKSPACE_TABS, WORLD_SETTINGS_TABS,
} from "../src/editor/studioShell";
import {
  fitBounds, gridDrawn, gridStep, MAX_HALF_HEIGHT, MIN_HALF_HEIGHT, orthoExtents, pointerNdc, screenAxes, snap, STUDIO_VIEWS, wheelZoomFactor,
  zoomOrthoAtPointer, zoomPerspectiveAtPoint, type Vec3,
} from "../src/editor/studioCamera";
import { SURFACE_COLORS } from "../src/terrain/terrain";
import { DEFAULT_FALLOFF, weight } from "../src/terrain/terrainStroke";
import { parseSceneFile } from "../src/scene/types";
import { readFileSync } from "node:fs";
import { join } from "node:path";

const VALLEY = join(import.meta.dirname, "..", "..", "assets", "samples", "reference-valley-64-3d.json");

describe("V08 Studio shell layout (TD-112)", () => {
  it("shouldUseTheStudioShellByDefaultAndKeepWorldAndClassicSelectable", () => {
    expect(layoutStyle("")).toBe("studio");
    expect(layoutStyle("?scene=reference-valley-64-3d.json")).toBe("studio");
    expect(layoutStyle("?layout=other")).toBe("studio");
    expect(layoutStyle("?layout=world")).toBe("world");
    expect(layoutStyle("?layout= Classic ")).toBe("classic");
  });

  it("shouldKeepTheDesktopsViewportShareWithPropertiesCollapsedAndStayAboveTheMinimumAtCommonSizes", () => {
    const collapsed = studioViewportShare(1280, 720, { properties: false, drawer: false });
    // The desktop measured 79.0 % at 1280 x 720 collapsed (V01); the web shares the desktop's bar sizes
    expect(collapsed).toBeGreaterThanOrEqual(STUDIO_MIN_COLLAPSED_SHARE);
    expect(collapsed).toBeCloseTo(((1280 - 48) * (720 - 44 - 46 - 32)) / (1280 * 720), 6);
    expect(studioViewportShare(1280, 720, { properties: true, drawer: false })).toBeCloseTo(((1280 - 48 - 280) * 598) / (1280 * 720), 6);
    // The desktop measured 66.0 % at 1920 x 1080 with Properties open (V01); the web map keeps more
    expect(studioViewportShare(1920, 1080, { properties: true, drawer: false })).toBeCloseTo((1592 * 958) / (1920 * 1080), 6);
    // Below the breakpoint Properties floats over the map: opening it does not shrink the map
    expect(studioViewportShare(1024, 640, { properties: true, drawer: false })).toBe(studioViewportShare(1024, 640, { properties: false, drawer: false }));
    expect(studioViewportShare(1280, 720, { properties: false, drawer: true })).toBeLessThan(collapsed);
    expect(() => studioViewportShare(0, 720, { properties: false, drawer: false })).toThrow(/positive/);
  });

  it("shouldOfferTheDesktopsTabsRailToolsCamerasAndWorldSettingsInOrderWithTheAssistantHonestlyDisabled", () => {
    expect(WORKSPACE_TABS.map((t) => t.label)).toEqual(["Terrain", "Objects", "Buildings", "Characters", "Assets", "Layers", "Scripts", "AI Assistant"]);
    expect(WORKSPACE_TABS.filter((t) => t.disabledReason).map((t) => t.id)).toEqual(["assistant"]);
    expect(WORKSPACE_TABS.find((t) => t.id === "assistant")!.disabledReason).toMatch(/A18/);
    expect(RAIL_TOOLS.map((t) => t.label)).toEqual(["Select", "Paint", "Sculpt", "Move", "Rotate", "Scale", "Erase"]);
    expect(new Set(RAIL_TOOLS.map((t) => t.key)).size).toBe(RAIL_TOOLS.length);
    expect(STUDIO_CAMERAS.map((c) => c.id)).toEqual(["isometric", "top", "perspective"]);
    expect(WORLD_SETTINGS_TABS.map((t) => t.label)).toEqual(["General", "Lighting", "Water", "Players", "Rules"]);
    expect(railToolForBrush("PAINT")).toBe("paint");
    expect(railToolForBrush("RAISE")).toBe("sculpt");
    expect(railToolForBrush("HOLE")).toBe("sculpt");
  });

  it("shouldShowSixPaintableMaterialsInTheDesktopsOrderAndAutoLast", () => {
    const swatches = materialSwatches(SURFACE_COLORS);
    expect(swatches.map((s) => s.label)).toEqual(["Grass", "Sand", "Snow", "Gravel", "Rock", "Dirt", "Auto (wipe paint)"]);
    expect(swatches.map((s) => s.surface)).toEqual([1, 2, 3, 4, 5, 6, 0]);
    expect(swatches[0]!.color).toBe(SURFACE_COLORS[1]);
  });

  it("shouldLabelTheValleyAs64By64CellsAndTheSavedState", () => {
    expect(mapSizeLabel({ x: 65, z: 65 })).toBe("64 × 64");
    expect(mapSizeLabel({ x: 129, z: 65 })).toBe("128 × 64");
    expect(mapSizeLabel(null)).toBeNull();
    expect(() => mapSizeLabel({ x: 1, z: 65 })).toThrow(/at least 2/);
    expect(savedLabel(false)).toBe("Saved ✓");
    expect(savedLabel(true)).toBe("Unsaved ●");
  });

  it("shouldListTheValleysLightsAndWaterForTheLightingAndWaterTabs", () => {
    const valley = parseSceneFile(readFileSync(VALLEY, "utf8"));
    const lights = entitiesWith(valley, LIGHTING_COMPONENTS);
    const water = entitiesWith(valley, WATER_COMPONENTS);
    expect(lights.some((e) => e.types.includes("DirectionalLightComponent"))).toBe(true);
    expect(lights.some((e) => e.types.includes("AtmosphereComponent"))).toBe(true);
    expect(water.map((e) => e.name)).toEqual(expect.arrayContaining(["Valley Lake", "Valley Cliff Waterfall"]));
  });
});

describe("V08 Studio camera (the desktop's V02 isometric ergonomics)", () => {
  const close = (a: Vec3, b: Vec3, digits = 6) => {
    expect(a.x).toBeCloseTo(b.x, digits);
    expect(a.y).toBeCloseTo(b.y, digits);
    expect(a.z).toBeCloseTo(b.z, digits);
  };

  it("shouldMatchBabylonsOwnCameraAxesForEveryStudioViewInRightAndLeftHandedScenes", () => {
    const engine = new NullEngine();
    for (const rightHanded of [true, false]) {
    const scene = new Scene(engine);
    scene.useRightHandedSystem = rightHanded;
    for (const view of Object.values(STUDIO_VIEWS)) {
      const camera = new ArcRotateCamera("c", view.alpha, view.beta, 100, new Vector3(5, 2, -3), scene);
      camera.mode = view.orthographic ? Camera.ORTHOGRAPHIC_CAMERA : Camera.PERSPECTIVE_CAMERA;
      camera.computeWorldMatrix();
      const axes = screenAxes(view.alpha, view.beta, rightHanded);
      const right = camera.getDirection(Vector3.Right());
      const up = camera.getDirection(Vector3.Up());
      const forward = camera.getDirection(Vector3.Forward());
      if (view.beta > 0.01) {
        close(axes.right, right, 4);
        close(axes.up, up, 4);
      }
      close(axes.forward, rightHanded ? { x: -forward.x, y: -forward.y, z: -forward.z } : forward, 4);
    }
    scene.dispose();
    }
    engine.dispose();
  });

  it("shouldLookFromPlusXPlusYPlusZInTheIsometricViewLikeTheDesktop", () => {
    // ViewKind.ISOMETRIC looks along (-1, -1, -1)
    const axes = screenAxes(STUDIO_VIEWS.isometric.alpha, STUDIO_VIEWS.isometric.beta);
    const third = -1 / Math.sqrt(3);
    close(axes.forward, { x: third, y: third, z: third }, 9);
    // ... with the desktop's up, (-1, 2, -1) normalised
    close(axes.up, { x: -1 / Math.sqrt(6), y: 2 / Math.sqrt(6), z: -1 / Math.sqrt(6) }, 9);
  });

  it("shouldKeepTheWorldPointUnderThePointerStillWhenZoomingOrthographically", () => {
    const view = STUDIO_VIEWS.isometric;
    const axes = screenAxes(view.alpha, view.beta);
    const start = { halfHeight: 800, target: { x: 120, y: 40, z: -60 } };
    const aspect = 16 / 9;
    const under = (v: { halfHeight: number; target: Vec3 }, ndcX: number, ndcY: number): Vec3 => ({
      x: v.target.x + axes.right.x * ndcX * v.halfHeight * aspect + axes.up.x * ndcY * v.halfHeight,
      y: v.target.y + axes.right.y * ndcX * v.halfHeight * aspect + axes.up.y * ndcY * v.halfHeight,
      z: v.target.z + axes.right.z * ndcX * v.halfHeight * aspect + axes.up.z * ndcY * v.halfHeight,
    });
    for (const [ndcX, ndcY, factor] of [[0.6, -0.3, 0.8], [-0.9, 0.9, 1.25], [0, 0, 0.5]] as const) {
      const zoomed = zoomOrthoAtPointer(start, axes.right, axes.up, ndcX, ndcY, aspect, factor);
      expect(zoomed.halfHeight).toBeCloseTo(start.halfHeight * factor, 9);
      close(under(zoomed, ndcX, ndcY), under(start, ndcX, ndcY), 6);
    }
    // Zooming at the centre never moves the target; the limits hold
    close(zoomOrthoAtPointer(start, axes.right, axes.up, 0, 0, aspect, 0.5).target, start.target);
    expect(zoomOrthoAtPointer({ ...start, halfHeight: MIN_HALF_HEIGHT }, axes.right, axes.up, 0.5, 0.5, aspect, 0.1).halfHeight).toBe(MIN_HALF_HEIGHT);
    expect(zoomOrthoAtPointer({ ...start, halfHeight: MAX_HALF_HEIGHT }, axes.right, axes.up, 0.5, 0.5, aspect, 10).halfHeight).toBe(MAX_HALF_HEIGHT);
    expect(() => zoomOrthoAtPointer(start, axes.right, axes.up, 0, 0, aspect, 0)).toThrow(/positive/);
  });

  it("shouldZoomPerspectiveTowardsThePickedPointAndAboutTheCentreWithoutOne", () => {
    const zoomed = zoomPerspectiveAtPoint({ radius: 1000, target: { x: 0, y: 0, z: 0 } }, { x: 100, y: 0, z: 50 }, 0.5, 1, 1e6);
    expect(zoomed.radius).toBe(500);
    close(zoomed.target, { x: 50, y: 0, z: 25 });
    close(zoomPerspectiveAtPoint({ radius: 1000, target: { x: 1, y: 2, z: 3 } }, null, 2, 1, 1e6).target, { x: 1, y: 2, z: 3 });
    expect(zoomPerspectiveAtPoint({ radius: 10, target: { x: 0, y: 0, z: 0 } }, null, 0.01, 5, 100).radius).toBe(5);
  });

  it("shouldFitEveryCornerOfTheBoundsInsideTheOrthographicFrustum", () => {
    const min = { x: -1280, y: -40, z: -1280 };
    const max = { x: 1280, y: 900, z: 1280 };
    const aspect = 1232 / 598; // the 1280 x 720 Studio map with Properties collapsed
    for (const view of Object.values(STUDIO_VIEWS)) {
      const axes = screenAxes(view.alpha, view.beta);
      const fit = fitBounds(min, max, axes.right, axes.up, aspect);
      close(fit.target, { x: 0, y: 430, z: 0 });
      const frustum = orthoExtents(fit.halfHeight, aspect);
      let widest = 0;
      for (const cx of [min.x, max.x]) for (const cy of [min.y, max.y]) for (const cz of [min.z, max.z]) {
        const d = { x: cx - fit.target.x, y: cy - fit.target.y, z: cz - fit.target.z };
        const sx = d.x * axes.right.x + d.y * axes.right.y + d.z * axes.right.z;
        const sy = d.x * axes.up.x + d.y * axes.up.y + d.z * axes.up.z;
        expect(sx).toBeGreaterThanOrEqual(frustum.left - 1e-6);
        expect(sx).toBeLessThanOrEqual(frustum.right + 1e-6);
        expect(sy).toBeGreaterThanOrEqual(frustum.bottom - 1e-6);
        expect(sy).toBeLessThanOrEqual(frustum.top + 1e-6);
        widest = Math.max(widest, Math.abs(sx) / frustum.right, Math.abs(sy) / frustum.top);
      }
      // Tight: the farthest corner uses the frame up to the margin
      expect(widest).toBeGreaterThan(0.8);
    }
    expect(() => fitBounds(max, min, { x: 1, y: 0, z: 0 }, { x: 0, y: 1, z: 0 }, 1)).toThrow(/min/);
  });

  it("shouldSnapGridAndWheelLikeTheDesktop", () => {
    expect(snap(14.9, 10)).toBe(10);
    expect(snap(15.1, 10)).toBe(20);
    expect(snap(0.27, 0.1)).toBeCloseTo(0.3, 9);
    expect(snap(7.3, 0)).toBe(7.3);
    // About 12 lines across the framed world, on a 1-2-5 step
    expect(gridStep(2560)).toBe(200);
    expect(gridStep(1000)).toBe(100);
    expect(gridStep(5000)).toBe(500);
    expect(gridStep(64)).toBe(5);
    expect(wheelZoomFactor(100)).toBeCloseTo(1.15, 9);
    expect(wheelZoomFactor(-100)).toBeCloseTo(1 / 1.15, 9);
    expect(wheelZoomFactor(Number.NaN)).toBe(1);
    expect(pointerNdc(0, 0, 200, 100)).toEqual({ x: -1, y: 1 });
    expect(pointerNdc(100, 50, 200, 100)).toEqual({ x: 0, y: 0 });
  });
});

describe("V08 terrain brush falloff (the desktop's V03 TerrainStroke.weight)", () => {
  it("shouldMatchTheDesktopsFalloffValues", () => {
    // TerrainMaterialAndFalloffTest's cases
    expect(weight(80, 0, 100, 0)).toBe(1);
    expect(weight(100, 0, 100, 0)).toBe(0);
    expect(weight(45, 0, 100, 0.5)).toBe(1);
    const mid = weight(75, 0, 100, 0.5);
    expect(mid).toBeGreaterThan(0);
    expect(mid).toBeLessThan(1);
    expect(mid).toBeCloseTo(0.5, 6);
    expect(weight(50, 0, 100, 1)).toBeCloseTo(0.5, 6);
    expect(weight(45, 0, 100, 0.5)).toBeGreaterThan(weight(45, 0, 100, 1));
    // The default keeps every stroke made before V03
    expect(DEFAULT_FALLOFF).toBe(1);
    expect(weight(30, 40, 100)).toBe(weight(30, 40, 100, 1));
  });
});

describe("V08-003 & V10-OBS-001 web editor polish", () => {
  it("shouldNormalizeWaterBody2DFlowDirectionsLikeTheDesktopSerializer", async () => {
    const { compareScenes, DESKTOP_NORMALIZATIONS } = await import("../src/scene/semanticDiff");
    const raw = {
      schemaVersion: 1,
      entities: [{
        id: "e1", name: "Valley Lake",
        components: [{ type: "WaterBodyComponent", data: { flowDirectionX: 0.2, flowDirectionZ: 0.98 } }],
      }],
    };
    const unit = {
      schemaVersion: 1,
      entities: [{
        id: "e1", name: "Valley Lake",
        components: [{ type: "WaterBodyComponent", data: { flowDirectionX: 0.19996001, flowDirectionZ: 0.97980404 } }],
      }],
    };
    const turned = {
      schemaVersion: 1,
      entities: [{
        id: "e1", name: "Valley Lake",
        components: [{ type: "WaterBodyComponent", data: { flowDirectionX: -0.19996001, flowDirectionZ: 0.97980404 } }],
      }],
    };
    expect(compareScenes(raw, unit, DESKTOP_NORMALIZATIONS)).toEqual([]);
    expect(compareScenes(raw, turned, DESKTOP_NORMALIZATIONS).map((d) => d.path)).toEqual([
      "entities[e1 Valley Lake].components[WaterBodyComponent#0].data.flowDirectionX",
      "entities[e1 Valley Lake].components[WaterBodyComponent#0].data.flowDirectionZ",
    ]);
  });

  it("shouldKeepTerrainResolutionAvailableFromCachedOverridesAndRefreshWhenPlayTerrainsFinishLoading", async () => {
    const { TerrainEditing } = await import("../src/editor/terrainEditing");
    const { EditorModel } = await import("../src/editor/EditorModel");
    const valley = parseSceneFile(readFileSync(VALLEY, "utf8"));
    const model = new EditorModel(valley);
    const overrides = new Map<string, {
      name: string; resolutionX: number; resolutionZ: number; cellSize: number;
      heights: Float32Array; surfaces: Uint8Array | null; layers: null; holes: null; waterLevel: null;
    }>();
    let built: {
      game: { entities: { meshes: { metadata?: Record<string, unknown> }[] }[] };
      pendingTerrains: { path: string }[];
    } | null = {
      game: { entities: [{ meshes: [] }] },
      pendingTerrains: [{ path: "terrains/TestGround.terrain" }],
    };
    const fakePlayer = {
      terrainOverrides: overrides,
      getBuilt: () => built,
    };
    const terrain = new TerrainEditing(model, fakePlayer as never);
    // Before async terrain finishes and with no override cached, resolution is null
    expect(terrain.loadedResolution()).toBeNull();

    // When terrainOverrides already holds the terrain, loadedResolution() avoids flashing "No ground" during Play rebuild
    overrides.set("terrains/TestGround.terrain", {
      name: "TestGround", resolutionX: 65, resolutionZ: 65, cellSize: 80,
      heights: new Float32Array(65 * 65), surfaces: null, layers: null, holes: null, waterLevel: null,
    });
    expect(mapSizeLabel(terrain.loadedResolution())).toBe("64 × 64");

    // Once the Play scene's async terrain mesh finishes loading, mesh metadata supplies 65x65 even without overrides
    overrides.clear();
    built = {
      game: { entities: [{ meshes: [{ metadata: { terrain: true, resolution: { x: 65, z: 65 } } }] }] },
      pendingTerrains: [],
    };
    expect(mapSizeLabel(terrain.loadedResolution())).toBe("64 × 64");
  });
});
