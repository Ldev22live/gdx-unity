import { expect, test, type Page } from "@playwright/test";

/**
 * V10 captures of the web editor on the Reference Valley in the Studio layout (TD-112), the web side of the desktop's V10 screenshots:
 * the terrain tool, the object inspector, the asset drawer, World Settings Players and Rules, and Play. Each step also checks that the
 * panel it captures is open. Captures go to docs/consolidated-urgameforge/evidence/v10/. Headless Chromium draws with SwiftShader, so
 * frames are slow (see v08Studio.spec.ts); the waits let a frame land before each capture.
 */
const EVIDENCE = "../docs/consolidated-urgameforge/evidence/v10";
const SETTLE_MS = 4000;

type CaptureWindow = {
  editor: {
    player: { terrainsReady: Promise<unknown> };
    model: { file: { entities: { id: string; name: string }[] }; select(id: string | null): void };
  };
  studio: unknown;
};

async function capture(page: Page, name: string): Promise<void> {
  await page.waitForTimeout(SETTLE_MS);
  await page.screenshot({ path: `${EVIDENCE}/${name}.png` });
}

test.setTimeout(600_000);

test("V10 web captures: terrain, inspector, assets, Players, Rules and Play on the valley", async ({ page }) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto("/editor.html?scene=reference-valley-64-3d.json");
  await page.waitForFunction(() => "studio" in window && "editor" in window);
  await page.evaluate(() => (window as unknown as CaptureWindow).editor.player.terrainsReady);

  // Terrain: the Paint tool from the rail opens the Terrain tab
  await page.locator('.studio-rail-tool[data-tool="paint"]').click();
  await expect(page.locator('.studio-tab[data-tab="terrain"]')).toHaveClass(/active/);
  await capture(page, "v10-11-web-terrain-paint-1280x720");

  // Object inspector: the main cottage selected, as a click in the view would
  await page.locator('.studio-rail-tool[data-tool="select"]').click();
  await page.evaluate(() => {
    const editor = (window as unknown as CaptureWindow).editor;
    editor.model.select(editor.model.file.entities.find((e) => e.name === "Main Valley Cottage")!.id);
  });
  // The name is the value of the Name input, which toContainText does not read
  await expect(page.locator("#studio-properties").getByRole("textbox", { name: "Name" })).toHaveValue("Main Valley Cottage");
  await capture(page, "v10-12-web-object-inspector-1280x720");

  // Asset drawer from the status bar
  await page.locator('[data-drawer="assets"]').click();
  await expect(page.locator("#studio-drawer")).toBeVisible();
  await capture(page, "v10-13-web-asset-drawer-1280x720");
  await page.locator('[data-drawer="assets"]').click();

  // World Settings: Players, then Rules
  await page.evaluate(() => (window as unknown as CaptureWindow).editor.model.select(null));
  const worldSettings = page.locator("#studio-world-settings");
  // Player and rule names are edited in text inputs (scenarioPanels.ts textInput), which toContainText does not read
  const nameInput = (name: string) => worldSettings.locator(`input[type="text"][value="${name}"]`);
  if (!(await page.locator('[data-ws="players"]').isVisible())) {
    await page.locator(".studio-ws-toggle").click();
  }
  await page.locator('[data-ws="players"]').click();
  await expect(nameInput("Valley Keepers")).toHaveValue("Valley Keepers");
  await expect(nameInput("Mountain Scouts")).toHaveValue("Mountain Scouts");
  await capture(page, "v10-14-web-players-1280x720");
  await page.locator('[data-ws="rules"]').click();
  await expect(nameInput("Valley Welcome")).toHaveValue("Valley Welcome");
  await capture(page, "v10-15-web-rules-1280x720");

  // Play, then Stop
  await page.locator("#studio-play").click();
  await capture(page, "v10-16-web-play-1280x720");
  await page.locator("#studio-play").click();

  expect(errors).toEqual([]);
});
