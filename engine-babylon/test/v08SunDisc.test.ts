import { readFileSync } from "node:fs";
import { join } from "node:path";
import { Camera, FreeCamera, Vector3 } from "@babylonjs/core";
import { describe, expect, it } from "vitest";
import { buildScene } from "../src/runtime/SceneBuilder";
import {
  SKY_GRADIENT_ROWS, SUN_GLOWS, SUN_ORTHO_BAND_SHARE, SUN_TEXTURE_SIZE, sunBillboardSize, sunGlowPixels, sunLook, sunOrthoGlowAlpha,
  sunOrthoGlowPixels,
} from "../src/runtime/environmentLook";
import { parseSceneFile } from "../src/scene/types";
import { createHeadlessEngine } from "./support";

const SAMPLES_DIR = join(__dirname, "..", "..", "assets", "samples");
const WHITE = { r: 1, g: 1, b: 1 };

describe("V08-002 sun disc on the web", () => {
  it("shouldPlaceTheSunOppositeTheLightAndScaleItsStrengthAsTheDesktop", () => {
    const sun = sunLook({ x: 0, y: -2, z: 0 }, WHITE, 1)!;
    expect(sun.toSun).toEqual({ x: -0, y: 1, z: -0 });
    expect(sun.strength).toBeCloseTo(0.75);
    // Capped at 1.2 however bright the light
    expect(sunLook({ x: 0, y: -1, z: 0 }, WHITE, 10)!.strength).toBeCloseTo(1.2);
  });

  it("shouldFadeTheSunInJustAboveTheHorizonAndDropItBelowOrWhenTooFaint", () => {
    // Pointing up: the sun is below the horizon
    expect(sunLook({ x: 0, y: 1, z: 0 }, WHITE, 1)).toBeNull();
    // A sun at the horizon (y 0) shows at a quarter of its strength: (0 + 0.05) / 0.2
    expect(sunLook({ x: 1, y: 0, z: 0 }, WHITE, 1)!.strength).toBeCloseTo(0.75 * 0.25);
    expect(sunLook({ x: 0, y: -1, z: 0 }, WHITE, 0.02)).toBeNull();
    expect(sunLook({ x: 0, y: 0, z: 0 }, WHITE, 1)).toBeNull();
  });

  it("shouldDrawTheGlowsBrightestInTheCentreAndClearAtTheEdge", () => {
    const pixels = sunGlowPixels(sunLook({ x: 0, y: -1, z: 0 }, { r: 1, g: 0.9, b: 0.8 }, 1)!);
    expect(pixels.length).toBe(SUN_TEXTURE_SIZE * SUN_TEXTURE_SIZE * 4);
    const alphaAt = (x: number, y: number) => pixels[(y * SUN_TEXTURE_SIZE + x) * 4 + 3]!;
    const centre = SUN_TEXTURE_SIZE / 2;
    expect(alphaAt(centre, centre)).toBeGreaterThan(200);
    expect(alphaAt(centre, centre)).toBeGreaterThan(alphaAt(centre + 10, centre));
    expect(alphaAt(centre + 10, centre)).toBeGreaterThan(alphaAt(centre + 40, centre));
    expect(alphaAt(0, 0)).toBe(0);
  });

  it("shouldSizeTheHaloToTheDesktopsShareOfTheViewHeight", () => {
    // At a 90-degree vertical field of view the view is 2 × distance high, so the halo (radius 0.24 of the height) is 0.96 × distance wide
    expect(sunBillboardSize(1000, Math.PI / 2)).toBeCloseTo(4 * SUN_GLOWS[0]!.radius * 1000);
  });

  it("shouldGlowLowInTheOrthographicSkyMoreForALowSunAsTheDesktop", () => {
    const high = sunLook({ x: 0, y: -1, z: 0 }, WHITE, 1)!;
    const low = sunLook({ x: -1, y: -0.3, z: 0 }, WHITE, 1)!;
    // 0.14 × 0.75 × (1 − 0.85 × 0.5)
    expect(sunOrthoGlowAlpha(high)).toBeCloseTo(0.14 * 0.75 * (1 - 0.85 * 0.5));
    expect(sunOrthoGlowAlpha(low)).toBeGreaterThan(sunOrthoGlowAlpha(high));
    expect(sunOrthoGlowAlpha(sunLook({ x: 0, y: -1, z: 0 }, WHITE, 100)!)).toBeLessThanOrEqual(0.2);
    const pixels = sunOrthoGlowPixels(low);
    const alphaAtRow = (row: number) => pixels[row * 4 + 3]!;
    // Row 0 is the bottom of the view: strongest there, gone above the band
    expect(alphaAtRow(0)).toBe(Math.round(sunOrthoGlowAlpha(low) * 255));
    expect(alphaAtRow(10)).toBeLessThan(alphaAtRow(0));
    expect(alphaAtRow(Math.ceil(SUN_ORTHO_BAND_SHARE * (SKY_GRADIENT_ROWS - 1)) + 1)).toBe(0);
    expect(alphaAtRow(SKY_GRADIENT_ROWS - 1)).toBe(0);
  });

  it("shouldShowTheValleysSunDiscInPerspectiveAndItsGlowBandInOrthographicViews", () => {
    const parsed = parseSceneFile(readFileSync(join(SAMPLES_DIR, "reference-valley-64-3d.json"), "utf8"));
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      const disc = built.scene.getMeshByName("sun disc");
      expect(disc).not.toBeNull();
      expect(disc!.isPickable).toBe(false);
      const camera = new FreeCamera("test camera", new Vector3(0, 500, 0), built.scene);
      built.scene.activeCamera = camera;
      built.scene.render();
      expect(disc!.isVisible).toBe(true);
      const glow = built.scene.layers.find((layer) => layer.name === "sun glow")!;
      expect(glow.isEnabled).toBe(false);
      // Towards the Sun Light (-0.44, -0.78, -0.44): up and to the +x/+z side
      expect(disc!.position.y).toBeGreaterThan(0);
      expect(disc!.position.x).toBeGreaterThan(0);
      expect(disc!.position.z).toBeGreaterThan(0);
      camera.mode = Camera.ORTHOGRAPHIC_CAMERA;
      built.scene.render();
      expect(disc!.isVisible).toBe(false);
      expect(glow.isEnabled).toBe(true);
      built.scene.dispose();
    } finally {
      engine.dispose();
    }
  });

  it("shouldNotDrawASunWithoutAnAtmosphere", () => {
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parseSceneFile(JSON.stringify({
        schemaVersion: 1, name: "No sky", active: true, entities: [{
          id: "11111111-1111-4111-8111-111111111111", name: "Sun", active: true, parentId: null,
          transform: { position: { x: 0, y: 0, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
          components: [{ type: "DirectionalLightComponent", enabled: true,
            data: { directionX: 0, directionY: -1, directionZ: 0, colorR: 1, colorG: 1, colorB: 1, intensity: 1 } }],
        }],
      })));
      expect(built.scene.getMeshByName("sun disc")).toBeNull();
      built.scene.dispose();
    } finally {
      engine.dispose();
    }
  });
});
