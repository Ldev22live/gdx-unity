import { expect, test } from "@playwright/test";

type EditorWindow = {
  editor: {
    model: {
      file: { entities: { name: string; components: { type: string; data: Record<string, unknown> }[] }[] } & Record<string, unknown>;
      serialize(): string;
    };
    player: {
      getBuilt(): {
        unsupported: Map<string, number>;
        waterAnimations: { kind: string }[];
        viewerCamera: { alpha: number; beta: number; radius: number; setTarget(v: unknown): void };
      } | null;
    };
    openText(text: string): void;
  };
};

test("BabylonJS editor loads, renders, animates, saves, and reopens V05 water and waterfall components", async ({ page }) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  // The World layout (TD-112 fallback); the default Studio shell has its own spec (v08Studio.spec.ts)
  await page.goto("/editor.html?layout=world");
  await page.waitForFunction(() => "world" in window && "editor" in window);

  const v05Scene = JSON.stringify({
    schemaVersion: 1,
    name: "V05 Babylon Water Showcase",
    gameMode: "3d",
    active: true,
    entities: [
      {
        id: "00000000-0000-0000-0000-000000000701",
        name: "Sun Light",
        active: true,
        parentId: null,
        transform: { position: { x: 0, y: 1200, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "DirectionalLightComponent",
            enabled: true,
            data: { directionX: -0.4, directionY: -0.8, directionZ: -0.45, colorR: 1, colorG: 0.96, colorB: 0.88, intensity: 1.4, castShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000702",
        name: "Sky Light",
        active: true,
        parentId: null,
        transform: { position: { x: 0, y: 0, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "SkyLightComponent",
            enabled: true,
            data: { skyR: 0.56, skyG: 0.76, skyB: 0.96, groundR: 0.25, groundG: 0.34, groundB: 0.22, intensity: 0.95 },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000703",
        name: "Basin Floor",
        active: true,
        parentId: null,
        transform: { position: { x: 0, y: -40, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "MeshPrimitiveComponent",
            enabled: true,
            data: { shape: "BOX", sizeX: 3200, sizeY: 40, sizeZ: 2600, colorR: 0.34, colorG: 0.52, colorB: 0.26, colorA: 1, castShadows: false, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000704",
        name: "Cliff Wall",
        active: true,
        parentId: null,
        transform: { position: { x: 0, y: 260, z: -760 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "MeshPrimitiveComponent",
            enabled: true,
            data: { shape: "BOX", sizeX: 1100, sizeY: 560, sizeZ: 260, colorR: 0.42, colorG: 0.40, colorB: 0.38, colorA: 1, castShadows: true, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000705",
        name: "Clear Lake",
        active: true,
        parentId: null,
        transform: { position: { x: 0, y: 45, z: 120 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "WaterBodyComponent",
            enabled: true,
            data: {
              width: 2200,
              length: 1600,
              colorR: 0.12,
              colorG: 0.38,
              colorB: 0.46,
              opacity: 0.72,
              roughness: 0.12,
              waveHeight: 5,
              waveLength: 600,
              waveSpeed: 65,
              shallowR: 0.20,
              shallowG: 0.62,
              shallowB: 0.64,
              depthTransitionDistance: 180,
              normalStrength: 0.75,
              flowDirectionX: 1,
              flowDirectionZ: 0,
              flowSpeed: 24,
              foamIntensity: 0.65,
              reflectionStrength: 0.75,
              presetId: "LAKE",
              futureV05Tag: "preserve-me",
            },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000706",
        name: "Cliff Waterfall",
        active: true,
        parentId: null,
        transform: { position: { x: 0, y: 45, z: -615 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "WaterfallComponent",
            enabled: true,
            data: {
              width: 280,
              height: 460,
              flowDirectionX: 0,
              flowDirectionZ: 1,
              flowSpeed: 300,
              colorR: 0.62,
              colorG: 0.84,
              colorB: 0.94,
              opacity: 0.86,
              foamIntensity: 0.95,
              mistIntensity: 0.75,
              splashIntensity: 0.9,
              maxParticles: 96,
            },
          },
        ],
      },
    ],
  });

  await page.evaluate((text) => (window as unknown as EditorWindow).editor.openText(text), v05Scene);

  await expect.poll(() =>
    page.evaluate(() => {
      const built = (window as unknown as EditorWindow).editor.player.getBuilt();
      if (!built) return null;
      return {
        unsupportedWater: built.unsupported.get("WaterBodyComponent") ?? 0,
        unsupportedWaterfall: built.unsupported.get("WaterfallComponent") ?? 0,
        waterAnimCount: built.waterAnimations.length,
      };
    })
  ).toEqual({ unsupportedWater: 0, unsupportedWaterfall: 0, waterAnimCount: 2 });

  // Frame cleanly to show the lake, cliff, and waterfall in BabylonJS WebGL
  await page.evaluate(() => {
    const built = (window as unknown as EditorWindow).editor.player.getBuilt();
    if (built) {
      built.viewerCamera.alpha = Math.PI * 0.36;
      built.viewerCamera.beta = Math.PI * 0.34;
      built.viewerCamera.radius = 2300;
    }
  });
  await page.waitForTimeout(450);

  await page.screenshot({ path: "../docs/consolidated-urgameforge/evidence/v05/v05-25-babylonjs-water.png" });

  // Save and reopen round-trip verifying V05 and unknown future fields survive intact
  const saved = await page.evaluate(() => (window as unknown as EditorWindow).editor.model.serialize());
  await page.evaluate((text) => (window as unknown as EditorWindow).editor.openText(text), saved);
  const reopened = await page.evaluate(() => (window as unknown as EditorWindow).editor.model.file);
  const lake = reopened.entities.find((e) => e.name === "Clear Lake");
  const falls = reopened.entities.find((e) => e.name === "Cliff Waterfall");
  expect(lake).toBeDefined();
  expect(falls).toBeDefined();
  expect(lake!.components[0]!.data["presetId"]).toBe("LAKE");
  expect(lake!.components[0]!.data["futureV05Tag"]).toBe("preserve-me");
  expect(falls!.components[0]!.data["height"]).toBe(460);
  expect(errors, "zero browser page errors").toEqual([]);
});
