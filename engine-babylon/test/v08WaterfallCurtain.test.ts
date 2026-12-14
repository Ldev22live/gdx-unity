import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { buildScene } from "../src/runtime/SceneBuilder";
import {
  CURTAIN_NOISE_SIZE, cellularFoam, curtainEdgeFade, curtainFoamAmount, curtainFoamIntensity, curtainNoisePixels, noiseHash01,
  periodicValueNoise, verticalStreak, WaterfallCurtainPlugin,
} from "../src/runtime/waterfallCurtain";
import { parseSceneFile } from "../src/scene/types";
import { createHeadlessEngine } from "./support";

const SAMPLES_DIR = join(__dirname, "..", "..", "assets", "samples");

describe("V08-002 waterfall curtain foam on the web", () => {
  it("shouldHashAsTheDesktopsJavaIntegerArithmetic", () => {
    // Reference values from an independent emulation of WaterProceduralTextures.hash01's 32-bit int arithmetic
    expect(noiseHash01(0, 0, 17)).toBeCloseTo(0.5446250095368886, 12);
    expect(noiseHash01(5, 7, 43)).toBeCloseTo(0.7429465171282521, 12);
    expect(noiseHash01(31, 31, 97)).toBeCloseTo(0.5586480506599527, 12);
    expect(noiseHash01(11, 3, 131)).toBeCloseTo(0.9457846952010376, 12);
    expect(noiseHash01(7, 9, 211)).toBeCloseTo(0.0720683604180972, 12);
  });

  it("shouldTileTheNoiseSeamlessly", () => {
    // Lattice points: the noise equals the hash; u = 1 wraps to u = 0
    expect(periodicValueNoise(0, 0, 8, 17)).toBeCloseTo(noiseHash01(0, 0, 17));
    expect(periodicValueNoise(0.999999, 0.3, 8, 17)).toBeCloseTo(periodicValueNoise(0, 0.3, 8, 17), 3);
    for (const [u, v] of [[0.1, 0.2], [0.5, 0.9], [0.77, 0.03]] as const) {
      expect(cellularFoam(u, v)).toBeGreaterThanOrEqual(0);
      expect(cellularFoam(u, v)).toBeLessThanOrEqual(1);
      expect(verticalStreak(u, v)).toBeGreaterThanOrEqual(0);
      expect(verticalStreak(u, v)).toBeLessThanOrEqual(1);
    }
    const pixels = curtainNoisePixels();
    expect(pixels.length).toBe(CURTAIN_NOISE_SIZE * CURTAIN_NOISE_SIZE * 4);
    // Foam in blue, streaks in alpha, as the desktop's texture
    expect(pixels[2]).toBe(Math.round(cellularFoam(0, 0) * 255));
    expect(pixels[3]).toBe(Math.round(verticalStreak(0, 0) * 255));
  });

  it("shouldFoamAtTheLipAndTheBaseAndFadeTheEdgesAsTheDesktop", () => {
    // No streak foam: lip foam 0.78 at the top, none in the middle, base foam 0.95 at the bottom, times the intensity
    expect(curtainFoamAmount(0, 0, 0, 1)).toBeCloseTo(0.78);
    expect(curtainFoamAmount(0.5, 0, 0, 1)).toBe(0);
    expect(curtainFoamAmount(1, 0, 0, 1)).toBeCloseTo(0.95);
    expect(curtainFoamAmount(1, 0, 0, 0.5)).toBeCloseTo(0.475);
    // Full streak noise adds 0.72, capped at 1
    expect(curtainFoamAmount(0.5, 1, 1, 1)).toBeCloseTo(0.72);
    expect(curtainFoamAmount(0, 1, 1, 1)).toBe(1);
    // Soft sides and ends, full in the middle
    expect(curtainEdgeFade(0.5, 0.5)).toBe(1);
    expect(curtainEdgeFade(0, 0.5)).toBe(0);
    expect(curtainEdgeFade(0.5, 1)).toBe(0);
  });

  it("shouldReadFoamIntensityWithTheDesktopDefault", () => {
    expect(curtainFoamIntensity({})).toBeCloseTo(0.85);
    expect(curtainFoamIntensity({ foamIntensity: 0 })).toBe(0);
    expect(curtainFoamIntensity({ foamIntensity: 4 })).toBe(1);
  });

  it("shouldPutTheFoamOnTheValleysWaterfallAndMoveItWithTime", () => {
    const parsed = parseSceneFile(readFileSync(join(SAMPLES_DIR, "reference-valley-64-3d.json"), "utf8"));
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      const falls = built.waterAnimations.filter((w) => w.kind === "waterfall");
      expect(falls.length).toBeGreaterThan(0);
      for (const fall of falls) {
        const plugin = fall.material.pluginManager?.getPlugin("WaterfallCurtain") ?? null;
        expect(plugin).toBeInstanceOf(WaterfallCurtainPlugin);
        fall.update(7.5);
        expect((plugin as WaterfallCurtainPlugin).time).toBe(7.5);
      }
      // Lakes and streams do not get the curtain
      for (const water of built.waterAnimations.filter((w) => w.kind === "water")) {
        expect(water.material.pluginManager?.getPlugin("WaterfallCurtain") ?? null).toBeNull();
      }
      built.scene.dispose();
    } finally {
      engine.dispose();
    }
  });
});
