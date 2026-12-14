import { expect, test, type Page } from "@playwright/test";

/**
 * V08 in real Chromium with WebGL: the default Studio shell (TD-112) on the Reference Valley. Real pointer, wheel and keyboard input on
 * the canvas; the TD-113 look (terrain splat, sky and fog, shoreline); Properties collapsing and floating in narrow windows. Captures go
 * to docs/consolidated-urgameforge/evidence/v08/.
 */
const EVIDENCE = "../docs/consolidated-urgameforge/evidence/v08";

type Built = {
  scene: {
    layers: { name: string }[];
    fogMode: number;
    getMeshByName(name: string): { isVerticesDataPresent(kind: string): boolean; metadata: Record<string, unknown> | null } | null;
    meshes: { name: string; metadata: Record<string, unknown> | null; isVerticesDataPresent(kind: string): boolean }[];
  };
  viewerCamera: { orthoTop: number | null; mode: number };
  unsupported: Map<string, number>;
};
type StudioWindow = { editor: { player: { getBuilt(): Built | null; terrainsReady: Promise<unknown> } }; studio: unknown };

async function openValley(page: Page, errors: string[]): Promise<void> {
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto("/editor.html?scene=reference-valley-64-3d.json");
  await page.waitForFunction(() => "studio" in window && "editor" in window);
  await page.evaluate(() => (window as unknown as StudioWindow).editor.player.terrainsReady);
  // The models and the first fit settle
  await page.waitForTimeout(4000);
}

/**
 * Headless Chromium draws with SwiftShader (software WebGL): with the valley's 40-odd glTF models one frame takes about 2 seconds, and
 * every pointer or wheel event waits for a frame. The look is checked and captured with the models; the input steps then hide the
 * models (not the ground, water or sky) so the interactions run at about 18 frames a second. Measured 2026-12-06.
 */
async function hideModelsForInput(page: Page): Promise<void> {
  await page.evaluate(() => {
    const built = (window as unknown as StudioWindow).editor.player.getBuilt()!;
    for (const mesh of built.scene.meshes as unknown as { name: string; setEnabled(on: boolean): void; isVerticesDataPresent(k: string): boolean;
      metadata: Record<string, unknown> | null }[]) {
      const keep = mesh.isVerticesDataPresent("splat0") || mesh.metadata?.["waterFallback"] === true || mesh.name === "studio grid";
      if (!keep) mesh.setEnabled(false);
    }
  });
}

/** Fit frames the meshes as they are now: the water and waterfalls animate, so two fits differ by about 1 %. */
const FIT_TOLERANCE = 0.03;

const orthoTop = (page: Page) =>
  page.evaluate(() => (window as unknown as StudioWindow).editor.player.getBuilt()!.viewerCamera.orthoTop ?? 0);

test.setTimeout(300_000);

test("V08 Studio shell: the valley's look, wheel zoom, Fit, Grid, Snap and the rail in real Chromium", async ({ page }) => {
  const errors: string[] = [];
  await openValley(page, errors);

  // The TD-112 composition: header, tab row (nothing selected), rail with Move active, Properties, status bar with the map size
  await expect(page.locator("#studio-header")).toContainText("urGameForge");
  await expect(page.locator(".studio-tab.active")).toHaveCount(0);
  await expect(page.locator('.studio-tab[data-tab="ai"], .studio-tab:has-text("AI Assistant")').first()).toBeDisabled();
  await expect(page.locator('.studio-rail-tool[data-tool="move"]')).toHaveClass(/active/);
  await expect(page.locator("#studio-map-size")).toHaveText("64 × 64");
  await expect(page.locator("#studio-camera")).toHaveValue("isometric");

  // The TD-113 look within WebGL: splat-weighted ground, sky gradient and fog, depth-tinted water
  const look = await page.evaluate(() => {
    const built = (window as unknown as StudioWindow).editor.player.getBuilt()!;
    return {
      sky: built.scene.layers.some((l) => l.name === "sky"),
      fog: built.scene.fogMode,
      splat: built.scene.meshes.some((m) => m.isVerticesDataPresent("splat0") && m.isVerticesDataPresent("splat1")),
      shoreline: built.scene.meshes.filter((m) => m.metadata?.["shoreline"] === true).length,
      gaps: [...built.unsupported.keys()].sort(),
    };
  });
  expect(look).toEqual({ sky: true, fog: 3, splat: true, shoreline: 2, gaps: ["PlayerComponent", "SpawnPointComponent"] });
  await page.screenshot({ path: `${EVIDENCE}/v08-01-studio-isometric-1280.png` });
  await page.locator("#studio-camera").selectOption("perspective");
  await page.waitForTimeout(3000);
  await page.screenshot({ path: `${EVIDENCE}/v08-02-studio-perspective-1280.png` });
  await page.locator("#studio-camera").selectOption("isometric");
  await page.waitForTimeout(3000);
  await hideModelsForInput(page);

  // Wheel over the map zooms the orthographic view in; Fit (and Home) frames the whole world again
  const canvas = page.locator("#view");
  const box = (await canvas.boundingBox())!;
  // Fit frames what is drawn (the models are hidden now), so take the framing from Fit itself
  await page.locator("#studio-fit").click();
  await page.waitForTimeout(300);
  const framed = await orthoTop(page);
  await page.mouse.move(box.x + box.width * 0.4, box.y + box.height * 0.6);
  for (let i = 0; i < 4; i++) await page.mouse.wheel(0, -100);
  await page.waitForTimeout(300);
  expect(await orthoTop(page)).toBeLessThan(framed * 0.7);
  await page.locator("#studio-fit").click();
  await page.waitForTimeout(300);
  expect(Math.abs((await orthoTop(page)) / framed - 1)).toBeLessThan(FIT_TOLERANCE);
  for (let i = 0; i < 3; i++) await page.mouse.wheel(0, 100);
  await page.keyboard.press("Home");
  await page.waitForTimeout(300);
  expect(Math.abs((await orthoTop(page)) / framed - 1)).toBeLessThan(FIT_TOLERANCE);

  // Grid (button and G) and Snap (button and X)
  const gridShown = () => page.evaluate(() => (window as unknown as StudioWindow).editor.player.getBuilt()!.scene.getMeshByName("studio grid") !== null);
  expect(await gridShown()).toBe(true);
  await page.locator("#studio-grid").click();
  expect(await gridShown()).toBe(false);
  await page.keyboard.press("g");
  expect(await gridShown()).toBe(true);
  await expect(page.locator("#studio-snap")).not.toHaveClass(/active/);
  await page.keyboard.press("x");
  await expect(page.locator("#studio-snap")).toHaveClass(/active/);

  // Perspective view: the grid stays switched on but is not drawn across the sky; fog applies
  await page.locator("#studio-camera").selectOption("perspective");
  await page.waitForTimeout(500);
  expect(await gridShown()).toBe(false);
  await page.locator("#studio-camera").selectOption("isometric");
  await page.waitForTimeout(300);
  expect(await gridShown()).toBe(true);

  // The rail by keyboard: E rotate, R scale, Q select, then P opens the Terrain tab with Paint
  await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2);
  await page.keyboard.press("e");
  await expect(page.locator('.studio-rail-tool[data-tool="rotate"]')).toHaveClass(/active/);
  await page.keyboard.press("r");
  await expect(page.locator('.studio-rail-tool[data-tool="scale"]')).toHaveClass(/active/);
  await page.keyboard.press("q");
  await expect(page.locator('.studio-rail-tool[data-tool="select"]')).toHaveClass(/active/);
  await page.keyboard.press("p");
  await expect(page.locator('.studio-rail-tool[data-tool="paint"]')).toHaveClass(/active/);
  await expect(page.locator('.studio-tab[data-tab="terrain"]')).toHaveClass(/active/);
  expect(errors).toEqual([]);
});

test("V08 Studio shell: a real terrain stroke on the canvas, undo, Properties collapse and narrow windows", async ({ page }) => {
  const errors: string[] = [];
  await openValley(page, errors);
  await expect(page.locator("#studio-saved")).not.toHaveClass(/dirty/);
  await hideModelsForInput(page);

  // Sculpt with the rail, then drag across the meadow in front of the lake
  await page.locator('.studio-rail-tool[data-tool="sculpt"]').click();
  await expect(page.locator('.studio-tab[data-tab="terrain"]')).toHaveClass(/active/);
  const box = (await page.locator("#view").boundingBox())!;
  await page.mouse.move(box.x + box.width * 0.35, box.y + box.height * 0.72);
  await page.mouse.down();
  for (let i = 1; i <= 8; i++) await page.mouse.move(box.x + box.width * (0.35 + i * 0.01), box.y + box.height * 0.72, { steps: 2 });
  await page.mouse.up();
  await expect(page.locator("#studio-saved")).toHaveClass(/dirty/);
  await page.screenshot({ path: `${EVIDENCE}/v08-03-studio-sculpt-stroke-1280.png` });
  await expect(page.locator("#undo")).toBeEnabled();
  await page.keyboard.press("Control+z");
  // The stroke is undone (Redo has it); the world stays marked unsaved, as after any undo (known-issues.md)
  await expect(page.locator("#undo")).toBeDisabled();
  await expect(page.locator("#redo")).toBeEnabled();

  // Properties: × hides it and the map widens; the status bar brings it back
  const viewWidth = async () => (await page.locator("#view").boundingBox())!.width;
  const withProperties = await viewWidth();
  await page.locator("#studio-properties .studio-close").click();
  await expect(page.locator("body")).toHaveClass(/studio-properties-closed/);
  expect(await viewWidth()).toBeGreaterThan(withProperties + 200);
  await page.locator("#studio-properties-toggle").click();
  await expect(page.locator("body")).not.toHaveClass(/studio-properties-closed/);

  // 1024 × 640 (the editor's minimum): Properties floats over the map instead of narrowing it
  await page.setViewportSize({ width: 1024, height: 640 });
  await page.waitForTimeout(600);
  expect(await page.locator("#studio-properties").evaluate((el) => getComputedStyle(el).position)).toBe("absolute");
  expect(await viewWidth()).toBeGreaterThan(1024 - 48 - 20);
  await page.screenshot({ path: `${EVIDENCE}/v08-04-studio-1024x640.png` });

  // 1920 × 1080: the three columns again
  await page.setViewportSize({ width: 1920, height: 1080 });
  await page.waitForTimeout(600);
  expect(await page.locator("#studio-properties").evaluate((el) => getComputedStyle(el).position)).not.toBe("absolute");
  await page.keyboard.press("Home");
  await page.waitForTimeout(400);
  await page.screenshot({ path: `${EVIDENCE}/v08-05-studio-1920x1080.png` });
  expect(errors).toEqual([]);
});
