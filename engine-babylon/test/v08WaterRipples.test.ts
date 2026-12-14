import { readFileSync } from "node:fs";
import { join } from "node:path";
import { type BaseTexture, type StandardMaterial } from "@babylonjs/core";
import { describe, expect, it } from "vitest";
import { buildScene } from "../src/runtime/SceneBuilder";
import {
  RIPPLE_OCTAVE1_WEIGHT, RIPPLE_OCTAVE2_WEIGHT, RIPPLE_TEXTURE_SIZE, RIPPLE_TILES_PER_UNIT, rippleHeight, rippleNormalPixels,
  rippleOctave2Strength, rippleOffset, rippleOffset2, rippleStrength, WaterRippleOctavePlugin,
} from "../src/runtime/environmentLook";
import { parseSceneFile } from "../src/scene/types";
import { createHeadlessEngine } from "./support";

const SAMPLES_DIR = join(__dirname, "..", "..", "assets", "samples");

describe("V08-002 water ripples on the web", () => {
  it("shouldUseTheDesktopsTileableRippleHeight", () => {
    // Periodic in both directions, within [0, 1]
    expect(rippleHeight(0.3, 0.7)).toBeCloseTo(rippleHeight(1.3, 0.7), 10);
    expect(rippleHeight(0.3, 0.7)).toBeCloseTo(rippleHeight(0.3, 1.7), 10);
    for (let i = 0; i < 50; i++) {
      const h = rippleHeight(i * 0.037, i * 0.053);
      expect(h).toBeGreaterThanOrEqual(0);
      expect(h).toBeLessThanOrEqual(1);
    }
    // The desktop's value at the origin: (0.34 sin 0 + 0.26 sin 0.34π + 0.17 sin 0.82π + 0.12 sin 1.46π + 0.06 sin 0.58π + 0.05 sin 1.22π) / 2 + 0.5
    const twoPi = Math.PI * 2;
    const expected = (0.26 * Math.sin(twoPi * 0.17) + 0.17 * Math.sin(twoPi * 0.41) + 0.12 * Math.sin(twoPi * 0.73)
      + 0.06 * Math.sin(twoPi * 0.29) + 0.05 * Math.sin(twoPi * 0.61)) * 0.5 + 0.5;
    expect(rippleHeight(0, 0)).toBeCloseTo(expected, 10);
  });

  it("shouldMakeAWrappingUpFacingNormalMapOnce", () => {
    const pixels = rippleNormalPixels();
    expect(pixels.length).toBe(RIPPLE_TEXTURE_SIZE * RIPPLE_TEXTURE_SIZE * 4);
    expect(rippleNormalPixels()).toBe(pixels);
    let minBlue = 255;
    for (let i = 0; i < pixels.length; i += 4) minBlue = Math.min(minBlue, pixels[i + 2]!);
    // Every normal leans less than 90 degrees from straight up
    expect(minBlue).toBeGreaterThan(128);
    // Not flat: the slopes vary
    const reds = new Set<number>();
    for (let i = 0; i < pixels.length; i += 4 * 97) reds.add(pixels[i]!);
    expect(reds.size).toBeGreaterThan(10);
  });

  it("shouldCarryTheRipplesAlongTheFlowAndDriftThemSideways", () => {
    expect(rippleOffset(0, 1, 0, 24)).toEqual({ u: -0, v: 0 });
    const east = rippleOffset(10, 1, 0, 100);
    // Sampling uv − flow × shift: the offset runs against the flow, 100 units/s × 10 s × 0.0022 tiles per unit
    expect(east.u).toBeCloseTo(-100 * 10 * RIPPLE_TILES_PER_UNIT);
    expect(east.v).toBeCloseTo(10 * 0.028 * 0.35);
    const north = rippleOffset(10, 0, 3, 100);
    expect(north.v).toBeCloseTo(-100 * 10 * RIPPLE_TILES_PER_UNIT);
    // Still water only drifts
    expect(Math.abs(rippleOffset(10, 1, 0, 0).u)).toBeCloseTo(0);
  });

  it("shouldReadNormalStrengthWithTheDesktopDefault", () => {
    expect(rippleStrength({})).toBeCloseTo(0.75);
    expect(rippleStrength({ normalStrength: 0 })).toBe(0);
    expect(rippleStrength({ normalStrength: 9 })).toBe(2);
  });

  it("shouldGiveTheValleysWaterTiledScrollingRipples", () => {
    const parsed = parseSceneFile(readFileSync(join(SAMPLES_DIR, "reference-valley-64-3d.json"), "utf8"));
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      const lake = built.waterAnimations.find((w) => w.kind === "water" && w.entity.name === "Valley Lake")!;
      const bump = (lake.material as StandardMaterial).bumpTexture as BaseTexture & { uScale: number; uOffset: number; level: number };
      expect(bump).not.toBeNull();
      const width = (lake.mesh.metadata as { width: number }).width;
      expect(bump.uScale).toBeCloseTo(width * RIPPLE_TILES_PER_UNIT);
      // The lake's normalStrength, at the desktop's first-octave share now that the second octave is drawn too
      expect(bump.level).toBeCloseTo(0.8 * RIPPLE_OCTAVE1_WEIGHT);
      lake.update(5);
      const first = bump.uOffset;
      lake.update(10);
      expect(bump.uOffset).not.toBeCloseTo(first);
      built.scene.dispose();
    } finally {
      engine.dispose();
    }
  });

  it("shouldMoveTheSecondOctaveFasterAlongTheFlowAndDriftTheOtherWay", () => {
    // At time 0 only the desktop's fixed phase (0.37, 0.61)
    expect(rippleOffset2(0, 1, 0, 24)).toEqual({ u: 0.37, v: 0.61 });
    // Flow along +x at 100 units/s for 10 s: the first octave shifts 100 × 10 × 0.0022 = 2.2 tiles, the second 1.45 × as far
    const first = rippleOffset(10, 1, 0, 100);
    const second = rippleOffset2(10, 1, 0, 100);
    expect(first.u).toBeCloseTo(-2.2);
    expect(second.u - 0.37).toBeCloseTo(-2.2 * 1.45);
    // Sideways drift: the first goes +perp (0.35 share), the second −perp (0.65 share); perp of +x flow is +z
    expect(first.v).toBeCloseTo(10 * 0.028 * 0.35);
    expect(second.v - 0.61).toBeCloseTo(-10 * 0.028 * 0.65);
  });

  it("shouldTiltTheNormalByTheDesktopsSecondOctaveShare", () => {
    expect(RIPPLE_OCTAVE1_WEIGHT + RIPPLE_OCTAVE2_WEIGHT).toBeCloseTo(1);
    expect(rippleOctave2Strength(0.8)).toBeCloseTo(0.8 * 0.55 * 0.42);
    expect(rippleOctave2Strength(0)).toBe(0);
  });

  it("shouldGiveTheValleysWaterTheSecondOctaveAndAnimateIt", () => {
    const parsed = parseSceneFile(readFileSync(join(SAMPLES_DIR, "reference-valley-64-3d.json"), "utf8"));
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      for (const water of built.waterAnimations) {
        const plugin = water.material.pluginManager?.getPlugin("WaterRippleOctave") ?? null;
        // Water with ripples gets the octave; the waterfall curtain has no ripple map and gets none
        if (water.kind === "water" && water.material.bumpTexture) expect(plugin).toBeInstanceOf(WaterRippleOctavePlugin);
        else expect(plugin).toBeNull();
      }
      const lake = built.waterAnimations.find((w) => w.kind === "water" && w.entity.name === "Valley Lake")!;
      const plugin = lake.material.pluginManager!.getPlugin("WaterRippleOctave") as unknown as { offset: { u: number; v: number } };
      const flow = lake.mesh.metadata as { flowDirectionX: number; flowDirectionZ: number; flowSpeed: number };
      lake.update(10);
      const expected = rippleOffset2(10, flow.flowDirectionX, flow.flowDirectionZ, flow.flowSpeed);
      expect(plugin.offset.u).toBeCloseTo(expected.u, 10);
      expect(plugin.offset.v).toBeCloseTo(expected.v, 10);
      // …and it moved from its starting phase
      expect(Math.hypot(plugin.offset.u - 0.37, plugin.offset.v - 0.61)).toBeGreaterThan(0);
      built.scene.dispose();
    } finally {
      engine.dispose();
    }
  });
});
