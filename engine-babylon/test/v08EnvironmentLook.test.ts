import { readFileSync } from "node:fs";
import { join } from "node:path";
import { Mesh, Scene, ShaderLanguage, StandardMaterial, VertexBuffer } from "@babylonjs/core";
import { describe, expect, it } from "vitest";
import { gridDrawn } from "../src/editor/studioCamera";
import { buildScene } from "../src/runtime/SceneBuilder";
import {
  atmosphereLook, FOAM_BAND_SHARE, waterfallNotDrawn, waterNotDrawn, SHORE_ALPHA, shorelineColor, shorelineParams, skyColorAt, skyGradientPixels, SKY_GRADIENT_ROWS,
  splatBuffers, TerrainSplatPlugin,
} from "../src/runtime/environmentLook";
import { tintWaterOverTerrain } from "../src/runtime/TerrainLoader";
import { accumulateSplat, normalizeSplat, parseTerrainFile, SPLAT_GRASS, SPLAT_ROCK, SPLAT_SNOW, terrainGeometry } from "../src/terrain/terrain";
import { createHeadlessEngine, loadSample, SAMPLES_DIR } from "./support";

const VALLEY_TERRAIN = join(SAMPLES_DIR, "..", "terrains", "ReferenceValley64.terrain");
const SAND = 1;

describe("V08 terrain splat weights (the desktop's TerrainSplatMath.resolveWeights)", () => {
  it("shouldSplitAutoGroundIntoGrassSlopeRockAndElevationSnow", () => {
    const out = new Float32Array(6);
    accumulateSplat(0, 1, 1, 0.1, out, 0); // flat, low
    expect(out[SPLAT_GRASS]).toBeCloseTo(1, 6);
    out.fill(0);
    accumulateSplat(0, 1, 0.5, 0.1, out, 0); // a cliff
    expect(out[SPLAT_ROCK]).toBeCloseTo(1, 6);
    out.fill(0);
    accumulateSplat(0, 1, 1, 0.99, out, 0); // a flat summit
    expect(out[SPLAT_SNOW]).toBeCloseTo(1, 6);
  });

  it("shouldKeepAPaintedLayerOnFlatGroundAndNormalizeToOne", () => {
    const out = new Float32Array(6);
    accumulateSplat(2, 0.5, 1, 0.2, out, 0); // painted sand, half
    accumulateSplat(0, 0.5, 1, 0.2, out, 0); // the other half Auto
    normalizeSplat(out, 0);
    expect(out[SAND]).toBeCloseTo(0.5, 6);
    expect(out[SPLAT_GRASS]).toBeCloseTo(0.5, 6);
    const empty = new Float32Array(6);
    normalizeSplat(empty, 0);
    expect([...empty]).toEqual([1, 0, 0, 0, 0, 0]);
  });

  it("shouldGiveEveryValleyPointSixNonNegativeWeightsSummingToOneWithSnowRockAndSand", () => {
    const geometry = terrainGeometry(parseTerrainFile(readFileSync(VALLEY_TERRAIN, "utf8")));
    const points = geometry.positions.length / 3;
    expect(geometry.splat.length).toBe(points * 6);
    const dominant = new Set<number>();
    for (let p = 0; p < points; p++) {
      let sum = 0;
      let best = 0;
      for (let l = 0; l < 6; l++) {
        const w = geometry.splat[p * 6 + l]!;
        expect(w).toBeGreaterThanOrEqual(0);
        sum += w;
        if (w > geometry.splat[p * 6 + best]!) best = l;
      }
      expect(sum).toBeCloseTo(1, 4);
      dominant.add(best);
    }
    // The valley's grass floor, its painted sand shore, its snowy summit and its rock cliffs all show
    for (const layer of [SPLAT_GRASS, SAND, SPLAT_SNOW, SPLAT_ROCK]) expect(dominant.has(layer)).toBe(true);
    const buffers = splatBuffers(geometry.splat);
    expect(buffers.splat0.length).toBe(points * 4);
    expect(buffers.splat1.length).toBe(points * 2);
    expect(buffers.splat1[1]).toBe(geometry.splat[5]);
    expect(() => splatBuffers(new Float32Array(7))).toThrow(/sixes/);
  });

  it("shouldInjectTheSplatOnlyIntoGlslStandardMaterials", () => {
    const engine = createHeadlessEngine();
    const scene = new Scene(engine);
    const plugin = new TerrainSplatPlugin(new StandardMaterial("ground", scene));
    expect(plugin.isCompatible(ShaderLanguage.GLSL)).toBe(true);
    expect(plugin.isCompatible(ShaderLanguage.WGSL)).toBe(false);
    const vertex = plugin.getCustomCode("vertex")!;
    expect(vertex["CUSTOM_VERTEX_DEFINITIONS"]).toContain("attribute vec4 splat0");
    const fragment = plugin.getCustomCode("fragment")!;
    expect(fragment["CUSTOM_FRAGMENT_UPDATE_DIFFUSE"]).toContain("baseColor.rgb *= splatAlbedo");
    expect(fragment["CUSTOM_FRAGMENT_BEFORE_LIGHTS"]).toContain("splatBump");
    scene.dispose();
    engine.dispose();
  });
});

describe("WEB-001 water features the web does not draw", () => {
  it("shouldNamePlanarReflectionsOnlyWhenTheyAreOn", () => {
    // Ripples and the sky's Fresnel reflection are drawn since V08-002; planar reflections of the scene are not
    expect(waterNotDrawn({})).toEqual([]);
    expect(waterNotDrawn({ planarReflection: true })).toEqual(["planar reflections"]);
  });

  it("shouldNameNothingOfTheWaterfallNowThatItsFoamAndSprayAreDrawn", () => {
    // Mist and splash spray and the curtain's foam shading are all drawn since V08-002
    expect(waterfallNotDrawn({})).toEqual([]);
    expect(waterfallNotDrawn({ foamIntensity: 1, mistIntensity: 0.4 })).toEqual([]);
  });
});

describe("V08 atmosphere on the web", () => {
  it("shouldReadTheValleysClearDayAndReportOnlyWhatIsNotDrawn", () => {
    const look = atmosphereLook({ zenithR: 0.2, zenithG: 0.48, zenithB: 0.86, fog: true, fogStart: 4800, fogEnd: 28000, weather: "CLEAR" });
    expect(look.zenith).toEqual({ r: 0.2, g: 0.48, b: 0.86 });
    expect(look.horizon).toEqual({ r: 0.72, g: 0.83, b: 0.94 }); // the desktop default
    expect(look.fog).toEqual({ color: look.horizon, start: 4800, end: 28000 });
    expect(look.notDrawn).toEqual([]);
    const stormy = atmosphereLook({ weather: "RAIN", weatherIntensity: 0.6, heightFog: true, timeOfDayEnabled: true, fog: false });
    expect(stormy.fog).toBeNull();
    expect(stormy.notDrawn).toEqual(["rain weather", "height fog", "time of day"]);
    expect(() => atmosphereLook({ fogStart: 900, fogEnd: 900 })).toThrow(/fogEnd/);
  });

  it("shouldRunTheSkyFromZenithAtTheTopToHorizonAtTheBottom", () => {
    const look = atmosphereLook({ zenithR: 0, zenithG: 0, zenithB: 1, horizonR: 1, horizonG: 1, horizonB: 1 });
    expect(skyColorAt(look, 0)).toEqual({ r: 0, g: 0, b: 1 });
    expect(skyColorAt(look, 1)).toEqual({ r: 1, g: 1, b: 1 });
    const pixels = skyGradientPixels(look);
    expect(pixels.length).toBe(SKY_GRADIENT_ROWS * 4);
    // Texture rows run bottom-up: the first row is the horizon, the last the zenith
    expect([...pixels.slice(0, 4)]).toEqual([255, 255, 255, 255]);
    expect([...pixels.slice(pixels.length - 4)]).toEqual([0, 0, 255, 255]);
  });

  it("shouldDrawTheValleysSkyAndFogAndHideTheFogInOrthographicViews", () => {
    const engine = createHeadlessEngine();
    const built = buildScene(engine, loadSample("reference-valley-64-3d.json"));
    expect(built.scene.layers.some((l) => l.name === "sky" && l.isBackground)).toBe(true);
    expect(built.scene.fogMode).toBe(Scene.FOGMODE_LINEAR);
    expect([built.scene.fogStart, built.scene.fogEnd]).toEqual([4800, 28000]);
    built.viewerCamera.mode = 1; // Camera.ORTHOGRAPHIC_CAMERA
    built.scene.activeCamera = built.viewerCamera;
    built.scene.onBeforeRenderObservable.notifyObservers(built.scene);
    expect(built.scene.fogEnabled).toBe(false);
    built.viewerCamera.mode = 0;
    built.scene.onBeforeRenderObservable.notifyObservers(built.scene);
    expect(built.scene.fogEnabled).toBe(true);
    built.scene.dispose();
    engine.dispose();
  });
});

describe("V08 water shoreline (the desktop's V05 depth tint)", () => {
  const params = shorelineParams({ colorR: 0, colorG: 0, colorB: 1, shallowR: 0, shallowG: 1, shallowB: 1, opacity: 0.8,
    depthTransitionDistance: 100, foamIntensity: 1 });

  it("shouldHideWaterUnderGroundFoamAtTheWaterlineAndDeepenWithDepth", () => {
    expect(shorelineColor(-5, params).a).toBe(0);
    expect(shorelineColor(0, params).a).toBe(0);
    const edge = shorelineColor(1, params);
    expect(edge.r).toBeGreaterThan(0.8); // foam is white
    const band = shorelineColor(100 * FOAM_BAND_SHARE + 1, params);
    expect(band.r).toBeCloseTo(0, 6); // past the foam band: no foam
    const deep = shorelineColor(500, params);
    expect(deep).toEqual({ r: 0, g: 0, b: 1, a: 0.8 });
    expect(SHORE_ALPHA).toBeLessThan(params.opacity);
  });

  it("shouldTintTheValleyLakeByItsDepthOverTheLoadedTerrain", () => {
    const engine = createHeadlessEngine();
    const built = buildScene(engine, loadSample("reference-valley-64-3d.json"));
    const data = parseTerrainFile(readFileSync(VALLEY_TERRAIN, "utf8"));
    // The terrain entity sits at the origin, as its ground mesh would
    const ground = new Mesh("ground", built.scene);
    expect(tintWaterOverTerrain(built, ground, data)).toBe(2);
    const lake = built.waterAnimations.find((b) => b.entity.name === "Valley Lake")!;
    expect(lake.mesh.metadata.shoreline).toBe(true);
    const colors = lake.mesh.getVerticesData(VertexBuffer.ColorKind)!;
    const alphas = Array.from({ length: colors.length / 4 }, (_, v) => colors[v * 4 + 3]!);
    // Where the shore rises above the lake it is hidden; out in the lake it has the deep water's opacity (0.76)
    expect(alphas.some((a) => a === 0)).toBe(true);
    expect(Math.max(...alphas)).toBeGreaterThan(0.7);
    built.scene.dispose();
    engine.dispose();
  });
});

describe("V08 Studio grid", () => {
  it("shouldDrawTheGridOnlyInOrthographicViewsWhenSwitchedOn", () => {
    expect(gridDrawn(true, "isometric")).toBe(true);
    expect(gridDrawn(true, "top")).toBe(true);
    expect(gridDrawn(true, "perspective")).toBe(false);
    expect(gridDrawn(false, "isometric")).toBe(false);
  });
});
