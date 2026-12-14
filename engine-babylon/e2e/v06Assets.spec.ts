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
        pendingModels: { path: string }[];
        viewerCamera: { alpha: number; beta: number; radius: number; setTarget(v: unknown): void };
      } | null;
    };
    openText(text: string): void;
  };
};

test("BabylonJS editor loads, renders, saves, and reopens V06 licensed vegetation, rock, and building assets", async ({ page }) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  // The World layout (TD-112 fallback); the default Studio shell has its own spec (v08Studio.spec.ts)
  await page.goto("/editor.html?layout=world");
  await page.waitForFunction(() => "world" in window && "editor" in window);

  const v06Scene = JSON.stringify({
    schemaVersion: 1,
    name: "V06 BabylonJS Environmental Asset Interop",
    gameMode: "3d",
    active: true,
    entities: [
      {
        id: "00000000-0000-0000-0000-000000000801",
        name: "Sun Light",
        active: true,
        parentId: null,
        transform: { position: { x: 0, y: 1200, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "DirectionalLightComponent",
            enabled: true,
            data: { directionX: -0.45, directionY: -0.78, directionZ: -0.42, colorR: 1, colorG: 0.95, colorB: 0.86, intensity: 1.5, castShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000802",
        name: "Sky Light",
        active: true,
        parentId: null,
        transform: { position: { x: 0, y: 0, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "SkyLightComponent",
            enabled: true,
            data: { skyR: 0.58, skyG: 0.76, skyB: 0.95, groundR: 0.34, groundG: 0.38, groundB: 0.25, intensity: 0.9 },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000803",
        name: "Ground Plane",
        active: true,
        parentId: null,
        transform: { position: { x: 0, y: -20, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "MeshPrimitiveComponent",
            enabled: true,
            data: { shape: "BOX", sizeX: 3600, sizeY: 40, sizeZ: 2800, colorR: 0.38, colorG: 0.46, colorB: 0.28, colorA: 1, castShadows: false, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000804",
        name: "Quiver Tree",
        active: true,
        parentId: null,
        transform: { position: { x: -340, y: 0, z: -120 }, rotation: { x: 0, y: 0.18, z: 0, w: 0.983 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "ModelComponent",
            enabled: true,
            data: { model: "models/thirdparty/polyhaven/quiver_tree_01/quiver_tree_01_1k.gltf", importScale: 100, castShadows: true, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000805",
        name: "Namaqualand Boulder",
        active: true,
        parentId: null,
        transform: { position: { x: -80, y: 0, z: -260 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1.2, y: 1.2, z: 1.2 } },
        components: [
          {
            type: "ModelComponent",
            enabled: true,
            data: { model: "models/thirdparty/polyhaven/namaqualand_boulder_02/namaqualand_boulder_02_1k.gltf", importScale: 100, castShadows: true, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000806",
        name: "Wild Rooibos Bush",
        active: true,
        parentId: null,
        transform: { position: { x: -190, y: 0, z: 110 }, rotation: { x: 0, y: 0.4, z: 0, w: 0.916 }, scale: { x: 1.4, y: 1.4, z: 1.4 } },
        components: [
          {
            type: "ModelComponent",
            enabled: true,
            data: { model: "models/thirdparty/polyhaven/wild_rooibos_bush/wild_rooibos_bush_1k.gltf", importScale: 100, castShadows: true, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000807",
        name: "Street Lamp",
        active: true,
        parentId: null,
        transform: { position: { x: 220, y: 0, z: 180 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "ModelComponent",
            enabled: true,
            data: { model: "models/thirdparty/polyhaven/street_lamp_01/street_lamp_01_1k.gltf", importScale: 100, castShadows: true, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000808",
        name: "Painted Wooden Bench",
        active: true,
        parentId: null,
        transform: { position: { x: 120, y: 0, z: 220 }, rotation: { x: 0, y: -0.25, z: 0, w: 0.968 }, scale: { x: 1.1, y: 1.1, z: 1.1 } },
        components: [
          {
            type: "ModelComponent",
            enabled: true,
            data: { model: "models/thirdparty/polyhaven/painted_wooden_bench/painted_wooden_bench_1k.gltf", importScale: 100, castShadows: true, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000809",
        name: "Modular Outpost",
        active: true,
        parentId: null,
        transform: { position: { x: 340, y: 0, z: -140 }, rotation: { x: 0, y: -0.35, z: 0, w: 0.936 }, scale: { x: 1, y: 1, z: 1 } },
        components: [],
      },
      {
        id: "00000000-0000-0000-0000-000000000810",
        name: "Outpost Door Wall",
        active: true,
        parentId: "00000000-0000-0000-0000-000000000809",
        transform: { position: { x: 0, y: 0, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 2.2, y: 2.2, z: 2.2 } },
        components: [
          {
            type: "ModelComponent",
            enabled: true,
            data: { model: "thirdparty/kenney/building-kit/Models/GLB format/wall-doorway-square.glb", importScale: 100, castShadows: true, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000811",
        name: "Outpost Window Wall",
        active: true,
        parentId: "00000000-0000-0000-0000-000000000809",
        transform: { position: { x: 220, y: 0, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 2.2, y: 2.2, z: 2.2 } },
        components: [
          {
            type: "ModelComponent",
            enabled: true,
            data: { model: "thirdparty/kenney/building-kit/Models/GLB format/wall-window-square-detailed.glb", importScale: 100, castShadows: true, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000812",
        name: "Oak Tree",
        active: true,
        parentId: null,
        transform: { position: { x: 520, y: 0, z: -260 }, rotation: { x: 0, y: 0.2, z: 0, w: 0.98 }, scale: { x: 1.5, y: 1.5, z: 1.5 } },
        components: [
          {
            type: "ModelComponent",
            enabled: true,
            data: { model: "thirdparty/kenney/nature-kit/Models/GLTF format/tree_oak.glb", importScale: 100, castShadows: true, receiveShadows: true },
          },
        ],
      },
      {
        id: "00000000-0000-0000-0000-000000000813",
        name: "Valley Pond",
        active: true,
        parentId: null,
        transform: { position: { x: -420, y: 4, z: 260 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
        components: [
          {
            type: "WaterBodyComponent",
            enabled: true,
            data: { width: 520, length: 420, colorR: 0.12, colorG: 0.38, colorB: 0.46, opacity: 0.72, presetId: "POND" },
          },
        ],
      },
    ],
  });

  await page.evaluate((text) => {
    (window as unknown as EditorWindow).editor.openText(text);
  }, v06Scene);

  // Give BabylonJS time to fetch and instantiate all glTF/GLB meshes and textures
  await page.waitForTimeout(4500);

  const inspection = await page.evaluate(() => {
    const win = window as unknown as EditorWindow;
    const built = win.editor.player.getBuilt();
    if (!built) {
      return null;
    }
    const cam = built.viewerCamera;
    cam.alpha = -Math.PI * 0.42;
    cam.beta = 1.15;
    cam.radius = 1280;
    return {
      unsupportedCount: built.unsupported.size,
      pendingCount: built.pendingModels.length,
    };
  });

  expect(inspection).not.toBeNull();
  expect(inspection!.unsupportedCount).toBe(0);
  expect(inspection!.pendingCount).toBeGreaterThanOrEqual(8);

  await page.waitForTimeout(800);
  await page.screenshot({ path: "../docs/consolidated-urgameforge/evidence/v06/v06-15-babylonjs-assets.png" });

  // Verify save & reopen round-trip inside the BabylonJS editor
  const reopenedCount = await page.evaluate(() => {
    const win = window as unknown as EditorWindow;
    const saved = win.editor.model.serialize();
    win.editor.openText(saved);
    return win.editor.model.file.entities.length;
  });
  expect(reopenedCount).toBe(13);
  expect(errors).toEqual([]);
});
