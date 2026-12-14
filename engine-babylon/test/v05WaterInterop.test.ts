import { describe, expect, it } from "vitest";
import { StandardMaterial } from "@babylonjs/core";
import { buildScene } from "../src/runtime/SceneBuilder";
import { parseSceneFile, type SceneFile } from "../src/scene/types";
import { createHeadlessEngine } from "./support";

describe("V05 water & waterfall Java<->BabylonJS interoperability", () => {
  it("shouldLoadWaterBodyAndWaterfallGracefullyAndPreserveAllV05AndUnknownFields", () => {
    // Representative Java SceneSerializer JSON containing both V05 WaterBodyComponent & WaterfallComponent plus unknown future fields
    const rawJson = JSON.stringify({
      schemaVersion: 1,
      name: "V05 Water Interop",
      gameMode: "3d",
      active: true,
      entities: [
        {
          id: "00000000-0000-0000-0000-000000000501",
          name: "Mountain River",
          active: true,
          parentId: null,
          transform: {
            position: { x: 100, y: 42, z: -200 },
            rotation: { x: 0, y: 0.3826834, z: 0, w: 0.9238795 },
            scale: { x: 1, y: 1, z: 1 },
          },
          components: [
            {
              type: "WaterBodyComponent",
              enabled: true,
              data: {
                width: 1400,
                length: 3600,
                colorR: 0.08,
                colorG: 0.32,
                colorB: 0.4,
                opacity: 0.76,
                roughness: 0.14,
                waveHeight: 5,
                waveLength: 460,
                waveSpeed: 110,
                shallowR: 0.22,
                shallowG: 0.56,
                shallowB: 0.54,
                depthTransitionDistance: 140,
                normalStrength: 0.9,
                flowDirectionX: 0,
                flowDirectionZ: 1,
                flowSpeed: 160,
                foamIntensity: 0.78,
                reflectionStrength: 0.68,
                presetId: "RIVER",
                futureCausticScale: 2.5,
              },
            },
          ],
        },
        {
          id: "00000000-0000-0000-0000-000000000502",
          name: "Cliff Falls",
          active: true,
          parentId: null,
          transform: {
            position: { x: 100, y: 42, z: -1800 },
            rotation: { x: 0, y: 0, z: 0, w: 1 },
            scale: { x: 1, y: 1, z: 1 },
          },
          components: [
            {
              type: "WaterfallComponent",
              enabled: true,
              data: {
                width: 240,
                height: 560,
                flowDirectionX: 0,
                flowDirectionZ: 1,
                flowSpeed: 310,
                colorR: 0.62,
                colorG: 0.84,
                colorB: 0.94,
                opacity: 0.84,
                foamIntensity: 0.95,
                mistIntensity: 0.75,
                splashIntensity: 0.9,
                maxParticles: 96,
                futureSoundPreset: "roaring-cascade",
              },
            },
          ],
        },
      ],
    });

    const parsed: SceneFile = parseSceneFile(rawJson);
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      expect(built.unsupported.has("WaterBodyComponent")).toBe(false);
      expect(built.unsupported.has("WaterfallComponent")).toBe(false);

      const river = built.game.getById("00000000-0000-0000-0000-000000000501");
      expect(river).toBeDefined();
      expect(river!.meshes.length).toBe(1);
      // Verify placement, transform, dimensions, colour, transparency, and metadata
      expect(river!.node.position.x).toBeCloseTo(100, 4);
      expect(river!.node.position.y).toBeCloseTo(42, 4);
      expect(river!.node.position.z).toBeCloseTo(-200, 4);
      expect(river!.node.rotationQuaternion!.y).toBeCloseTo(0.3826834, 4);
      const riverMesh = river!.meshes[0]!;
      const riverBox = riverMesh.getBoundingInfo().boundingBox;
      expect(riverBox.maximum.x - riverBox.minimum.x).toBeCloseTo(1400, 1);
      expect(riverBox.maximum.z - riverBox.minimum.z).toBeCloseTo(3600, 1);
      const riverMat = riverMesh.material as StandardMaterial;
      expect(riverMat.alpha).toBeCloseTo(0.76, 4);
      expect(riverMat.diffuseColor.r).toBeCloseTo(0.08 * 0.7 + 0.22 * 0.3, 4);
      expect(riverMat.diffuseColor.g).toBeCloseTo(0.32 * 0.7 + 0.56 * 0.3, 4);
      expect(riverMat.diffuseColor.b).toBeCloseTo(0.4 * 0.7 + 0.54 * 0.3, 4);
      expect(riverMesh.metadata?.waterFallback).toBe(true);
      expect(riverMesh.metadata?.flowSpeed).toBe(160);
      expect(riverMesh.metadata?.waveSpeed).toBe(110);

      const falls = built.game.getById("00000000-0000-0000-0000-000000000502");
      expect(falls).toBeDefined();
      expect(falls!.meshes.length).toBe(2); // curtain + base splash disc
      expect(falls!.node.position.x).toBeCloseTo(100, 4);
      expect(falls!.node.position.y).toBeCloseTo(42, 4);
      expect(falls!.node.position.z).toBeCloseTo(-1800, 4);
      const fallsMesh = falls!.meshes[0]!;
      const fallsBox = fallsMesh.getBoundingInfo().boundingBox;
      expect(fallsBox.maximum.x - fallsBox.minimum.x).toBeCloseTo(240, 1);
      expect(fallsBox.maximum.y - fallsBox.minimum.y).toBeCloseTo(560, 1);
      const fallsMat = fallsMesh.material as StandardMaterial;
      expect(fallsMat.alpha).toBeCloseTo(0.84, 4);
      expect(fallsMat.diffuseColor.b).toBeCloseTo(0.94, 4);
      expect(fallsMesh.metadata?.waterfallFallback).toBe(true);
      expect(falls!.meshes[1]!.metadata?.waterfallSplashFallback).toBe(true);

      // Verify supported BabylonJS fallback animation properties advance cleanly over time
      expect(built.waterAnimations.length).toBe(2);
      const waterAnim = built.waterAnimations.find((a) => a.kind === "water")!;
      const wfAnim = built.waterAnimations.find((a) => a.kind === "waterfall")!;
      waterAnim.update(0.0);
      const yAt0 = waterAnim.mesh.position.y;
      waterAnim.update(0.7);
      expect(waterAnim.mesh.position.y).not.toBeCloseTo(yAt0, 4);
      wfAnim.update(0.0);
      const emAt0 = wfAnim.material.emissiveColor.b;
      wfAnim.update(0.3);
      expect(wfAnim.material.emissiveColor.b).not.toBeCloseTo(emAt0, 4);

      // Save and reopen + BabylonJS -> Java round-trip: re-serialize parsed scene, reopen, and confirm every V05 & unknown field survives
      const savedJson = JSON.stringify(parsed);
      const reopened: SceneFile = parseSceneFile(savedJson);
      const riverData = reopened.entities[0]!.components[0]!.data;
      expect(riverData["presetId"]).toBe("RIVER");
      expect(riverData["depthTransitionDistance"]).toBe(140);
      expect(riverData["flowSpeed"]).toBe(160);
      expect(riverData["foamIntensity"]).toBe(0.78);
      expect(riverData["reflectionStrength"]).toBe(0.68);
      expect(riverData["futureCausticScale"]).toBe(2.5);

      const fallsData = reopened.entities[1]!.components[0]!.data;
      expect(fallsData["width"]).toBe(240);
      expect(fallsData["height"]).toBe(560);
      expect(fallsData["mistIntensity"]).toBe(0.75);
      expect(fallsData["splashIntensity"]).toBe(0.9);
      expect(fallsData["maxParticles"]).toBe(96);
      expect(fallsData["futureSoundPreset"]).toBe("roaring-cascade");
    } finally {
      engine.dispose();
    }
  });
});
