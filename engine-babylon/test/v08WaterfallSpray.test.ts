import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { buildScene } from "../src/runtime/SceneBuilder";
import {
  evaluateSpray, puffPixels, sprayHash01, WATERFALL_PARTICLE_CAP, waterfallParticleCount, waterfallSprayParams,
} from "../src/runtime/waterfallParticles";
import { parseSceneFile } from "../src/scene/types";
import { createHeadlessEngine } from "./support";

const SAMPLES_DIR = join(__dirname, "..", "..", "assets", "samples");

describe("V08-002 waterfall mist and splash spray on the web", () => {
  it("shouldHashAsTheDesktopsJavaIntegerArithmetic", () => {
    // Values from the desktop's WaterfallParticles.hash01, computed with 32-bit integer arithmetic
    expect(sprayHash01(0, 11)).toBeCloseTo(0.39990844586861984, 6);
    expect(sprayHash01(1, 29)).toBeCloseTo(0.04065003433279927, 6);
    expect(sprayHash01(2, 53)).toBeCloseTo(0.8472877088578622, 6);
    expect(sprayHash01(63, 11)).toBeCloseTo(0.9291676203555352, 6);
    expect(sprayHash01(40, 53)).toBeCloseTo(0.18834210727092393, 6);
  });

  it("shouldUseTheComponentsBudgetWithinTheDesktopsDefaultCapAndNoneWhenSprayIsOff", () => {
    expect(waterfallParticleCount(waterfallSprayParams({}))).toBe(WATERFALL_PARTICLE_CAP);
    expect(waterfallParticleCount(waterfallSprayParams({ maxParticles: 20 }))).toBe(20);
    expect(waterfallParticleCount(waterfallSprayParams({ mistIntensity: 0, splashIntensity: 0 }))).toBe(0);
  });

  it("shouldRaiseMistAndArcSplashFadingInAndOut", () => {
    const params = waterfallSprayParams({ width: 180, height: 420, flowDirectionX: 0, flowDirectionZ: 2 });
    expect(params.flowZ).toBe(1);
    const spray = evaluateSpray(params, 3.7);
    expect(spray.length).toBe(WATERFALL_PARTICLE_CAP);
    expect(spray.filter((p) => p.mist).length).toBe(Math.floor((WATERFALL_PARTICLE_CAP * 2) / 3) + (WATERFALL_PARTICLE_CAP % 3 === 2 ? 1 : 0));
    for (const p of spray) {
      expect(p.alpha).toBeGreaterThanOrEqual(0);
      expect(p.alpha).toBeLessThanOrEqual(0.85);
      if (p.mist) {
        expect(p.radius).toBeGreaterThanOrEqual(18);
        expect(p.radius).toBeLessThanOrEqual(130);
      } else {
        expect(p.radius).toBeGreaterThanOrEqual(10);
        expect(p.radius).toBeLessThanOrEqual(65);
        // A splash arc stays between 6 and 6 + min(0.24 × height, 105)
        expect(p.y).toBeGreaterThanOrEqual(6);
        expect(p.y).toBeLessThanOrEqual(6 + 100.8 + 1e-9);
      }
    }
    // Deterministic, and moving over time
    expect(evaluateSpray(params, 3.7)).toEqual(spray);
    expect(evaluateSpray(params, 4.2)[1]!.y).not.toBeCloseTo(spray[1]!.y);
    // Mostly out along the flow (+z), spread across it (x)
    const meanZ = spray.reduce((sum, p) => sum + p.z, 0) / spray.length;
    expect(meanZ).toBeGreaterThan(0);
  });

  it("shouldMakeASoftRoundPuff", () => {
    const pixels = puffPixels();
    const size = Math.sqrt(pixels.length / 4);
    expect(pixels[((size / 2) * size + size / 2) * 4 + 3]).toBeGreaterThan(240);
    expect(pixels[3]).toBe(0);
  });

  it("shouldGiveTheValleysWaterfallASprayThatIsNotAnEntityMesh", () => {
    const parsed = parseSceneFile(readFileSync(join(SAMPLES_DIR, "reference-valley-64-3d.json"), "utf8"));
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      const falls = built.waterAnimations.find((w) => w.kind === "waterfall")!;
      const spray = built.scene.meshes.find((m) => (m.metadata as { waterfallSpray?: boolean } | null)?.waterfallSpray === true)!;
      expect(spray).toBeDefined();
      expect(spray.parent).toBe(falls.entity.node);
      expect(spray.isPickable).toBe(false);
      expect(falls.entity.meshes).not.toContain(spray);
      // 64 quads of 4 vertices
      expect(spray.getTotalVertices()).toBe(WATERFALL_PARTICLE_CAP * 4);
      falls.update(2);
      built.scene.dispose();
    } finally {
      engine.dispose();
    }
  });
});
