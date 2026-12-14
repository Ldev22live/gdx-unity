import { describe, expect, it } from "vitest";
import { NullEngine, SpotLight } from "@babylonjs/core";
import { buildScene } from "../src/runtime/SceneBuilder";
import { parseSceneFile } from "../src/scene/types";

describe("V04 lighting, shadow & environment Java <-> BabylonJS interoperability", () => {
  it("parses and builds Java V04 SpotLightComponent, directional shadow config, shadow flags, and tone mapping", () => {
    const javaSceneJson = JSON.stringify({
      schemaVersion: 1,
      name: "V04InteropScene",
      active: true,
      entities: [
        {
          id: "00000000-0000-0000-0000-000000000001",
          name: "Sun",
          active: true,
          parentId: null,
          transform: {
            position: { x: 0, y: 500, z: 0 },
            rotation: { x: 0, y: 0, z: 0, w: 1 },
            scale: { x: 1, y: 1, z: 1 },
          },
          components: [
            {
              type: "DirectionalLightComponent",
              enabled: true,
              data: {
                directionX: -0.78,
                directionY: -0.34,
                directionZ: -0.52,
                colorR: 1.0,
                colorG: 0.74,
                colorB: 0.42,
                intensity: 1.25,
                castShadows: true,
                shadowDistance: 3600,
                shadowBias: 0.0014,
                shadowNormalBias: 0.8,
                shadowMapResolution: 1024,
                softShadows: false,
                futureDirectionalField: "keep-me",
              },
            },
          ],
        },
        {
          id: "00000000-0000-0000-0000-000000000002",
          name: "LanternSpot",
          active: true,
          parentId: null,
          transform: {
            position: { x: 120, y: 240, z: -80 },
            rotation: { x: 0, y: 0, z: 0, w: 1 },
            scale: { x: 1, y: 1, z: 1 },
          },
          components: [
            {
              type: "SpotLightComponent",
              enabled: true,
              data: {
                directionX: 0,
                directionY: -1,
                directionZ: 0,
                colorR: 1.0,
                colorG: 0.9,
                colorB: 0.7,
                intensity: 3.2,
                range: 950,
                attenuation: 1.4,
                innerAngle: 18,
                outerAngle: 40,
                castShadows: false,
              },
            },
          ],
        },
        {
          id: "00000000-0000-0000-0000-000000000003",
          name: "SkyAndTone",
          active: true,
          parentId: null,
          transform: {
            position: { x: 0, y: 0, z: 0 },
            rotation: { x: 0, y: 0, z: 0, w: 1 },
            scale: { x: 1, y: 1, z: 1 },
          },
          components: [
            {
              type: "ToneMappingComponent",
              enabled: true,
              data: {
                exposure: 1.15,
                operator: "REINHARD",
              },
            },
            {
              type: "AtmosphereComponent",
              enabled: true,
              data: {
                zenithR: 0.24,
                zenithG: 0.33,
                zenithB: 0.62,
                horizonR: 0.99,
                horizonG: 0.69,
                horizonB: 0.38,
                fog: true,
                fogR: 0.95,
                fogG: 0.72,
                fogB: 0.48,
                fogStart: 3500,
                fogEnd: 24000,
                weather: "CLEAR",
                weatherIntensity: 0,
                sunlight: 0.95,
                presetId: "GOLDEN_HOUR",
                ambientIntensity: 1.0,
                heightFog: true,
                heightFogBase: 120,
                heightFogFalloff: 0.0018,
                timeOfDayEnabled: true,
                timeOfDayHours: 17.3,
                timeOfDayPlaying: false,
                timeOfDaySpeed: 0.25,
                sunAzimuth: 35,
              },
            },
          ],
        },
        {
          id: "00000000-0000-0000-0000-000000000004",
          name: "NoShadowBox",
          active: true,
          parentId: null,
          transform: {
            position: { x: 0, y: 50, z: 0 },
            rotation: { x: 0, y: 0, z: 0, w: 1 },
            scale: { x: 1, y: 1, z: 1 },
          },
          components: [
            {
              type: "MeshPrimitiveComponent",
              enabled: true,
              data: {
                shape: "BOX",
                sizeX: 100,
                sizeY: 100,
                sizeZ: 100,
                colorR: 0.8,
                colorG: 0.8,
                colorB: 0.8,
                colorA: 1,
                castShadows: false,
                receiveShadows: false,
              },
            },
          ],
        },
      ],
    });

    const parsed = parseSceneFile(javaSceneJson);
    const engine = new NullEngine();
    const built = buildScene(engine, parsed);
    try {
      // SpotLightComponent is supported (not reported unsupported) and creates a Babylon SpotLight
      expect(built.unsupported.has("SpotLightComponent")).toBe(false);
      // V08: the sky and fog are drawn; the golden hour's height fog and time of day stay desktop-only and are reported by name
      expect(built.unsupported.has("AtmosphereComponent")).toBe(false);
      expect([...built.unsupported.keys()].filter((k) => k.startsWith("AtmosphereComponent")).sort())
        .toEqual(["AtmosphereComponent height fog", "AtmosphereComponent time of day"]);
      expect(built.scene.fogStart).toBe(3500);
      expect(built.scene.fogEnd).toBe(24000);

      const spot = built.scene.lights.find((l): l is SpotLight => l instanceof SpotLight);
      expect(spot).toBeDefined();
      expect(spot!.intensity).toBeCloseTo(3.2, 4);
      expect(spot!.range).toBeCloseTo(950, 2);
      expect(spot!.angle).toBeCloseTo((40 * 2 * Math.PI) / 180, 4);
      expect(spot!.innerAngle).toBeCloseTo((18 * 2 * Math.PI) / 180, 4);

      // Directional shadow generator honors V04 optional shadow settings
      expect(built.shadowGenerators.length).toBe(1);
      const gen = built.shadowGenerators[0]!;
      expect(gen.usePercentageCloserFiltering).toBe(false);
      expect(gen.bias).toBeCloseTo(0.0014, 5);
      expect(gen.normalBias).toBeCloseTo(0.8, 4);

      // MeshPrimitiveComponent shadow caster/receiver flags honored
      const boxMesh = built.scene.getMeshByName("NoShadowBox");
      expect(boxMesh).toBeTruthy();
      expect(boxMesh!.receiveShadows).toBe(false);
      expect(gen.getShadowMap()?.renderList?.includes(boxMesh!)).toBe(false);

      // ToneMappingComponent REINHARD accepted cleanly
      expect(built.scene.imageProcessingConfiguration.toneMappingEnabled).toBe(true);
      expect(built.scene.imageProcessingConfiguration.exposure).toBeCloseTo(1.15, 4);

      // Lossless JSON preservation for Java <-> BabylonJS round trip (V04 fields + unknown future fields)
      const roundTripped = parseSceneFile(JSON.stringify(parsed));
      const atmoComp = roundTripped.entities[2]!.components.find((c) => c.type === "AtmosphereComponent");
      expect(atmoComp?.data["presetId"]).toBe("GOLDEN_HOUR");
      expect(atmoComp?.data["heightFog"]).toBe(true);
      expect(atmoComp?.data["timeOfDayHours"]).toBeCloseTo(17.3, 4);
      const sunComp = roundTripped.entities[0]!.components[0]!;
      expect(sunComp.data["futureDirectionalField"]).toBe("keep-me");
    } finally {
      built.scene.dispose();
      engine.dispose();
    }
  });
});
