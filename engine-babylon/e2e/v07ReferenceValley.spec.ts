import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { expect, test } from "@playwright/test";

const HERE = dirname(fileURLToPath(import.meta.url));

/** What the web player does not draw or play in the valley (v07ReferenceValleyInterop.test.ts). */
// V08 draws the atmosphere's sky and fog, so it is no longer a gap
const VALLEY_WEB_GAPS = ["PlayerComponent", "SpawnPointComponent"];

type EditorWindow = {
  editor: {
    model: {
      file: { entities: unknown[]; scenario?: unknown } & Record<string, unknown>;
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

test("BabylonJS editor opens, renders, saves, and reopens the V07 64x64 Reference Valley", async ({ page }) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  // The World layout (TD-112 fallback); the default Studio shell has its own spec (v08Studio.spec.ts)
  await page.goto("/editor.html?layout=world");
  await page.waitForFunction(() => "world" in window && "editor" in window);

  const valleyJson = readFileSync(join(HERE, "..", "..", "assets", "samples", "reference-valley-64-3d.json"), "utf8");
  const expectedEntities = JSON.parse(valleyJson).entities.length;

  await page.evaluate((text) => {
    (window as unknown as EditorWindow).editor.openText(text);
  }, valleyJson);

  // Give BabylonJS time to load ReferenceValley64.terrain and CC0 glTF/GLB assets
  await page.waitForTimeout(5000);

  const stats = await page.evaluate(() => {
    const win = window as unknown as EditorWindow;
    const built = win.editor.player.getBuilt();
    if (!built) {
      return null;
    }
    const cam = built.viewerCamera;
    cam.alpha = -Math.PI * 0.68;
    cam.beta = 1.05;
    cam.radius = 2850;
    return {
      unsupported: [...built.unsupported.keys()].sort(),
      pendingModels: built.pendingModels.length,
    };
  });

  expect(stats).not.toBeNull();
  expect(stats!.unsupported).toEqual(VALLEY_WEB_GAPS);
  expect(stats!.pendingModels).toBeGreaterThanOrEqual(40);

  await page.waitForTimeout(900);
  await page.screenshot({ path: "../docs/consolidated-urgameforge/evidence/v07/v07-08-babylonjs-reference-valley.png" });

  // Verify lossless save & reopen round-trip in BabylonJS editor
  const roundTrip = await page.evaluate(() => {
    const win = window as unknown as EditorWindow;
    const saved = win.editor.model.serialize();
    win.editor.openText(saved);
    return {
      entityCount: win.editor.model.file.entities.length,
      hasScenario: Boolean(win.editor.model.file.scenario),
    };
  });
  expect(roundTrip.entityCount).toBe(expectedEntities);
  expect(roundTrip.hasScenario).toBe(true);
  expect(errors).toEqual([]);
});
