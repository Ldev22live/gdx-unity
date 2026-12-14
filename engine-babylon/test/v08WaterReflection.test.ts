import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { buildScene } from "../src/runtime/SceneBuilder";
import { atmosphereLook, reflectionStrength, waterFresnel, WaterReflectionPlugin, waterReflectionTint } from "../src/runtime/environmentLook";
import { parseSceneFile } from "../src/scene/types";
import { createHeadlessEngine } from "./support";

const SAMPLES_DIR = join(__dirname, "..", "..", "assets", "samples");

describe("V08-002 water sky reflection on the web", () => {
  it("shouldUseTheDesktopsSchlickFresnelCappedAt082", () => {
    // Looking straight down: the 2 % base reflectance
    expect(waterFresnel(1, 1)).toBeCloseTo(0.02);
    // Grazing: full reflectance, capped
    expect(waterFresnel(0, 1)).toBeCloseTo(0.82);
    // 60 degrees from the normal: 0.02 + 0.98 × 0.5^5
    expect(waterFresnel(0.5, 0.72)).toBeCloseTo((0.02 + 0.98 / 32) * 0.72);
    expect(waterFresnel(0.3, 0)).toBe(0);
  });

  it("shouldPickTheReflectionTintAsTheDesktop", () => {
    const look = atmosphereLook({ zenithR: 0.2, zenithG: 0.4, zenithB: 0.8, horizonR: 0.8, horizonG: 0.9, horizonB: 1, sunlight: 1 });
    const tint = waterReflectionTint(look, { color: { r: 1, g: 0, b: 0 }, intensity: 1 });
    // The atmosphere wins: 65 % horizon, 35 % zenith, × 0.85 sunlight
    expect(tint.r).toBeCloseTo((0.8 * 0.65 + 0.2 * 0.35) * 0.85);
    expect(tint.b).toBeCloseTo((1 * 0.65 + 0.8 * 0.35) * 0.85);
    // A dark atmosphere keeps at least 0.12 of its colour
    expect(waterReflectionTint(atmosphereLook({ sunlight: 0 }), null).r).toBeGreaterThan(0);
    expect(waterReflectionTint(null, { color: { r: 0.5, g: 0.5, b: 0.5 }, intensity: 2 })).toEqual({ r: 1, g: 1, b: 1 });
    expect(waterReflectionTint(null, null)).toEqual({ r: 0.56, g: 0.69, b: 0.82 });
  });

  it("shouldReadReflectionStrengthWithTheDesktopDefault", () => {
    expect(reflectionStrength({})).toBeCloseTo(0.72);
    expect(reflectionStrength({ reflectionStrength: 0 })).toBe(0);
    expect(reflectionStrength({ reflectionStrength: 3 })).toBe(1);
  });

  it("shouldGiveTheValleysWaterTheSkyReflectionAndNotTheWaterfall", () => {
    const parsed = parseSceneFile(readFileSync(join(SAMPLES_DIR, "reference-valley-64-3d.json"), "utf8"));
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      for (const water of built.waterAnimations) {
        const plugin = water.material.pluginManager?.getPlugin("WaterReflection") ?? null;
        if (water.kind === "water") expect(plugin).toBeInstanceOf(WaterReflectionPlugin);
        else expect(plugin).toBeNull();
      }
      built.scene.dispose();
    } finally {
      engine.dispose();
    }
  });
});
