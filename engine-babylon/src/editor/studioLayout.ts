import { byId, h } from "./dom";
import type { EditorApp } from "./EditorApp";
import { entriesIn, type PaletteEntry } from "./prefabPalette";
import { armPrefab, DESKTOP_HANDOFF, fixButtons, loadPrefabIndex, prefabTile, saveTerrainFiles } from "./palettes";
import * as scenarioEdit from "./scenarioEditing";
import { ownerChoices, renderPlayers, renderRules } from "./scenarioPanels";
import { MAP_SIZES, type MapSize } from "./terrainEditing";
import { genreAndMode } from "./worldShell";
import {
  brushLabel, entitiesWith, LIGHTING_COMPONENTS, mapSizeLabel, materialSwatches, RAIL_TOOLS, railToolForBrush, savedLabel,
  SCULPT_BRUSHES, STUDIO_CAMERAS, WATER_COMPONENTS, WORKSPACE_TABS, WORLD_SETTINGS_TABS,
  type RailTool, type StudioCamera, type WorkspaceTab, type WorldSettingsTab,
} from "./studioShell";
import { SURFACE_COLORS } from "../terrain/terrain";
import type { BrushType } from "../terrain/terrainStroke";
import { resolveProfile } from "../runtime/PlayProfiles";

/** What the Properties panel shows: terrain brushes, a placement palette, or the selection's Details. */
type PropertiesContext = "terrain" | "place" | "details";
/** The bottom drawer's tabs. */
type DrawerTab = "assets" | "layers" | "console";
/** The Console tab keeps this many status messages. */
const CONSOLE_LIMIT = 200;

/**
 * Re-composes the editor page into the Studio shell (V08, TD-112; the desktop's default `WorldShell.Style.STUDIO`): branded header,
 * workspace tab row with Grid, Snap, Fit and the camera, a 7-tool rail, a collapsible contextual Properties panel with World Settings,
 * a bottom drawer (Assets | Layers | Console) and a status bar with the map size and the saved state. Every control runs the editor's
 * existing command, so undo, save and Play work exactly as in the World and Classic layouts, which stay selectable (`?layout=`).
 */
export class StudioLayout {
  private readonly header = h("header", { id: "studio-header" });
  private readonly worldName = h("span", { class: "studio-world" });
  private readonly playButton = h("button", { id: "studio-play", class: "studio-play", title: "Play the scene (Stop returns to editing)" }, "▶") as HTMLButtonElement;
  private readonly tabButtons = new Map<WorkspaceTab, HTMLButtonElement>();
  private readonly railButtons = new Map<RailTool, HTMLButtonElement>();
  private readonly gridButton = h("button", { id: "studio-grid", title: "Show the grid (G)" }, "Grid") as HTMLButtonElement;
  private readonly snapButton = h("button", { id: "studio-snap", title: "Snap moves to 10 units, turns to 15°, scales to 0.1 (X)" }, "Snap") as HTMLButtonElement;
  private readonly cameraSelect = h("select", { id: "studio-camera", title: "Camera" }) as HTMLSelectElement;
  private readonly properties = h("aside", { id: "studio-properties" });
  private readonly propertiesBody = h("div", { class: "studio-properties-body" });
  private readonly details = h("div", { id: "studio-details" });
  private readonly detailsTitle = h("h3", {}, "Details");
  private readonly ownerRow = h("div", { class: "studio-row owner", hidden: "" });
  private readonly ownerSelect = h("select", { title: "Who owns the selected objects" }) as HTMLSelectElement;
  private readonly context = h("div", { id: "studio-context" });
  private readonly worldSettings = h("section", { id: "studio-world-settings" });
  private readonly worldSettingsToggle = h("button", { class: "studio-ws-toggle" }) as HTMLButtonElement;
  private readonly worldSettingsTabs = h("div", { class: "studio-ws-tabs" });
  private readonly worldSettingsBody = h("div", { class: "studio-ws-body" });
  private readonly drawer = h("section", { id: "studio-drawer", hidden: "" });
  private readonly drawerBody = h("div", { class: "studio-drawer-body" });
  private readonly drawerAssets = h("div", { class: "studio-assets" });
  private readonly drawerLayers = h("div", { class: "studio-layers" });
  private readonly drawerConsole = h("div", { class: "studio-console" });
  private readonly statusButtons = new Map<DrawerTab | "properties", HTMLButtonElement>();
  private readonly mapSize = h("span", { id: "studio-map-size" });
  private readonly saved = h("span", { id: "studio-saved" });
  private readonly running = h("span", { class: "studio-state" });
  private readonly fixes = h("span", { class: "studio-fixes" });

  private tab: WorkspaceTab | null = null;
  private rail: RailTool = "move";
  private contextKind: PropertiesContext = "details";
  private wsOpen = false;
  private wsTab: WorldSettingsTab = "general";
  private drawerTab: DrawerTab | null = null;
  private propertiesOpen = true;
  /** The last sculpt brush, so the Sculpt tool resumes it (as on the desktop). */
  private lastSculpt: BrushType = "RAISE";
  /** The scenario player that owns what is placed next (TD-108); null for Unowned. */
  private placementOwner: string | null = null;
  private drawnContextKey = "";
  private drawnSettingsKey = "";
  private assetFilter = "";

  constructor(private readonly app: EditorApp) {
    document.body.classList.add("layout-studio");
    document.title = "urGameForge Web Editor";
    this.buildHeader();
    this.buildTabs();
    this.buildWorkspace();
    this.buildDrawer();
    this.buildStatusBar();
    this.bindKeys();
    app.onUpdate(() => this.refresh());
    app.model.addListener(() => this.refresh());
    app.player.onProfileMessage = (message, isProblem) => app.showStatus(message, isProblem);
    app.player.onProfileProblems = (problems) => this.fixes.replaceChildren(...fixButtons(app, problems, () => this.fixes.replaceChildren()));
    app.enableStudioControls();
    this.selectRail("move");
    this.refresh();
  }

  /** The open workspace tab (null when none is), for tests. */
  get openTab(): WorkspaceTab | null {
    return this.tab;
  }

  /** The active rail tool, for tests. */
  get railTool(): RailTool {
    return this.rail;
  }

  // ---- Header -------------------------------------------------------------------------------------------------------------

  private buildHeader(): void {
    const logo = h("img", { class: "studio-logo", src: "./urgameforge-logo.svg", alt: "", "aria-hidden": "true" });
    const brand = h("div", { class: "studio-brand" }, logo, h("strong", {}, "urGameForge"), h("span", { class: "studio-sep" }, "/"), this.worldName,
      byId("dirty"));
    const add = byId<HTMLSelectElement>("add");
    add.title = "Create an entity";
    (add.options[0] as HTMLOptionElement).textContent = "Create";
    const undo = byId("undo");
    const redo = byId("redo");
    const save = byId("save");
    save.textContent = "💾";
    save.title = "Save (Ctrl+S)";
    this.playButton.addEventListener("click", () => this.app.togglePlay());
    const project = this.menu("studio-project", "Project", [
      ["New scene", () => byId("new").click()],
      ["Open…", () => byId("open").click()],
      ["Open the player", () => window.open("./index.html", "_blank")],
    ], [byId("samples")]);
    const settings = this.menu("studio-settings", "Settings", [
      ["Map (this view)", () => this.showWorkspace("viewport")],
      ["Animations", () => this.showWorkspace("animations")],
      ["Visual Scripting", () => this.showWorkspace("scripting")],
      ["Music", () => this.showWorkspace("music")],
      ["World layout (A13)", () => this.switchLayout("world")],
      ["Classic layout", () => this.switchLayout("classic")],
    ], [h("div", { class: "studio-menu-note" }, DESKTOP_HANDOFF)]);
    const right = h("div", { class: "studio-header-actions" }, add, undo, redo, save, this.playButton, project.button,
      h("span", { class: "studio-sep" }, "|"), settings.button);
    this.header.append(brand, right, project.menu, settings.menu);
    document.body.insertBefore(this.header, document.body.firstChild);
  }

  /** A header button opening a small menu of actions (and extra elements, such as the Samples list). */
  private menu(id: string, label: string, items: [string, () => void][], extra: HTMLElement[]): { button: HTMLElement; menu: HTMLElement } {
    const menu = h("div", { id: `${id}-menu`, class: "studio-menu", hidden: "" });
    for (const [text, run] of items) {
      const item = h("button", { class: "studio-menu-item" }, text);
      item.addEventListener("click", () => {
        menu.hidden = true;
        run();
      });
      menu.append(item);
    }
    menu.append(...extra);
    const button = h("button", { id, class: "flat" }, label);
    button.addEventListener("click", (event) => {
      event.stopPropagation();
      for (const other of document.querySelectorAll<HTMLElement>(".studio-menu")) if (other !== menu) other.hidden = true;
      menu.hidden = !menu.hidden;
    });
    document.addEventListener("click", (event) => {
      if (!menu.hidden && !menu.contains(event.target as Node)) menu.hidden = true;
    });
    return { button, menu };
  }

  private switchLayout(style: "world" | "classic"): void {
    const url = new URL(window.location.href);
    url.searchParams.set("layout", style);
    window.location.href = url.toString();
  }

  /** Shows the map or one of the other workspaces (the existing tabs, whose switch hides the rest). */
  private showWorkspace(name: "viewport" | "animations" | "scripting" | "music"): void {
    byId(`tab-${name}`).click();
    this.refresh();
  }

  // ---- Workspace tab row ------------------------------------------------------------------------------------------------

  private buildTabs(): void {
    const row = h("nav", { id: "studio-tabs" });
    const tabs = h("div", { class: "studio-tab-list" });
    for (const info of WORKSPACE_TABS) {
      const button = h("button", { class: "studio-tab", "data-tab": info.id, title: info.disabledReason ?? info.label }, info.label) as HTMLButtonElement;
      if (info.disabledReason) button.disabled = true;
      button.addEventListener("click", () => this.selectTab(info.id));
      this.tabButtons.set(info.id, button);
      tabs.append(button);
    }
    for (const camera of STUDIO_CAMERAS) this.cameraSelect.append(h("option", { value: camera.id }, camera.label));
    this.cameraSelect.addEventListener("change", () => this.app.setStudioCamera(this.cameraSelect.value as StudioCamera));
    this.gridButton.addEventListener("click", () => this.app.setGridVisible(!this.app.studioView?.grid));
    this.snapButton.addEventListener("click", () => this.app.setSnap(!this.app.studioView?.snap));
    const fit = h("button", { id: "studio-fit", class: "flat", title: "Fit World (Home); F fits the selection" }, "Fit");
    fit.addEventListener("click", () => this.app.fitWorld());
    row.append(tabs, h("div", { class: "studio-view-controls" }, this.gridButton, this.snapButton, fit, this.cameraSelect));
    this.header.after(row);
  }

  /** Opens a workspace tab: Terrain and the placement tabs change Properties; Assets and Layers open the drawer; Scripts its workspace. */
  selectTab(id: WorkspaceTab): void {
    if (this.app.isPlaying) return;
    const info = WORKSPACE_TABS.find((t) => t.id === id);
    if (!info || info.disabledReason) return;
    if (id === "assets" || id === "layers") {
      this.toggleDrawer(id);
      return;
    }
    if (id === "scripts") {
      this.showWorkspace("scripting");
      return;
    }
    this.showWorkspace("viewport");
    this.tab = id;
    this.app.disarmPlacement();
    if (id === "terrain") {
      // The Terrain tab resumes the last terrain tool: Sculpt when it was sculpting, otherwise Paint (as on the desktop)
      this.selectRail(this.rail === "sculpt" ? "sculpt" : "paint");
      return;
    }
    // A placement tab: Properties shows its palette; the transform tools stay as they were
    this.app.terrain.setEnabled(false);
    this.app.setErase(false);
    if (this.rail === "paint" || this.rail === "sculpt" || this.rail === "erase") this.selectRail("move", false);
    this.contextKind = "place";
    this.openProperties(true);
    this.refresh(true);
  }

  // ---- Rail, map and Properties ----------------------------------------------------------------------------------------

  private buildWorkspace(): void {
    const rail = h("nav", { id: "studio-rail" });
    for (const tool of RAIL_TOOLS) {
      const button = h("button", { class: "studio-rail-tool", "data-tool": tool.id, title: `${tool.label} (${tool.key})`, "aria-label": tool.label },
        tool.glyph) as HTMLButtonElement;
      button.addEventListener("click", () => this.selectRail(tool.id));
      this.railButtons.set(tool.id, button);
      rail.append(button);
    }
    const close = h("button", { class: "flat studio-close", title: "Collapse Properties (the status bar brings it back)" }, "×");
    close.addEventListener("click", () => this.openProperties(false));
    this.ownerRow.append(h("span", { class: "muted" }, "Owner"), this.ownerSelect);
    this.ownerSelect.addEventListener("change", () => {
      const id = this.app.model.selection;
      if (id === null) return;
      const result = scenarioEdit.assignOwner(this.app.model, [id], this.ownerSelect.value === "" ? null : this.ownerSelect.value);
      if (!result.ok) this.app.showStatus(result.reason, true);
      this.refresh();
    });
    const customize = h("button", { class: "studio-wide", title: DESKTOP_HANDOFF }, "Customize…");
    customize.addEventListener("click", () => this.app.showStatus(DESKTOP_HANDOFF));
    const inspector = byId("inspector");
    this.details.append(this.detailsTitle, this.ownerRow, inspector, customize);
    this.worldSettingsToggle.addEventListener("click", () => {
      this.wsOpen = !this.wsOpen;
      this.refresh(true);
    });
    for (const tab of WORLD_SETTINGS_TABS) {
      const button = h("button", { class: "flat", "data-ws": tab.id }, tab.label);
      button.addEventListener("click", () => {
        this.wsTab = tab.id;
        this.refresh(true);
      });
      this.worldSettingsTabs.append(button);
    }
    this.worldSettings.append(this.worldSettingsToggle, this.worldSettingsTabs, this.worldSettingsBody);
    this.propertiesBody.append(this.context, this.details);
    this.properties.append(h("div", { class: "studio-properties-head" }, h("span", {}, "Properties"), close), this.propertiesBody, this.worldSettings);
    const workspace = byId("workspace");
    workspace.prepend(rail);
    workspace.append(this.properties);
  }

  /** Chooses a rail tool: Select, the transform gizmos, Paint and Sculpt (the terrain brushes) or Erase. */
  selectRail(tool: RailTool, refresh = true): void {
    if (this.app.isPlaying) return;
    this.rail = tool;
    this.app.disarmPlacement();
    const terrainTool = tool === "paint" || tool === "sculpt";
    this.app.setErase(tool === "erase");
    if (tool === "move" || tool === "rotate" || tool === "scale" || tool === "select") this.app.setTool(tool);
    if (terrainTool) {
      const brush = this.app.terrain.brush;
      if (tool === "paint") brush.type = "PAINT";
      else brush.type = this.lastSculpt;
      this.app.setTool("select");
      this.tab = "terrain";
      this.contextKind = "terrain";
      this.openProperties(true);
    } else if (this.contextKind === "terrain") {
      this.contextKind = "details";
      if (this.tab === "terrain") this.tab = null;
    }
    this.app.terrain.setEnabled(terrainTool && this.hasGround());
    if (refresh) this.refresh(true);
  }

  private hasGround(): boolean {
    return this.app.model.file.entities.some((e) => e.components.some((c) => c.type === "Terrain" && c.enabled));
  }

  private openProperties(open: boolean): void {
    this.propertiesOpen = open;
    document.body.classList.toggle("studio-properties-closed", !open);
    this.app.player.getBuilt()?.scene.getEngine().resize();
    this.refresh();
  }

  /** The Properties context: terrain brush settings, a prefab palette, then Details for the selection. */
  private renderContext(): void {
    this.context.replaceChildren();
    if (this.contextKind === "terrain") {
      this.context.append(...this.terrainControls());
    } else if (this.contextKind === "place" && this.tab !== null) {
      const info = WORKSPACE_TABS.find((t) => t.id === this.tab);
      if (info?.prefabFolder) {
        const grid = h("div", { class: "studio-tiles" });
        this.context.append(h("h3", {}, info.label), this.placementOwnerRow(), grid);
        void this.fillTiles(grid, info.prefabFolder, () => this.tab === info.id && this.contextKind === "place");
      }
    }
  }

  /** The owner of what is placed next, when the scene has editable players (TD-108). */
  private placementOwnerRow(): HTMLElement {
    const file = this.app.model.file;
    if (scenarioEdit.scenarioState(file).readOnlyReason !== null || scenarioEdit.playersOf(file).length === 0) return h("span");
    const select = h("select", { title: "Who owns what you place next" }) as HTMLSelectElement;
    for (const [id, label] of ownerChoices(file)) select.append(h("option", { value: id }, label));
    select.value = this.placementOwner ?? "";
    select.addEventListener("change", () => (this.placementOwner = select.value === "" ? null : select.value));
    return h("div", { class: "studio-row" }, h("span", { class: "muted" }, "Place for"), select);
  }

  private async fillTiles(grid: HTMLElement, folder: string | null, stillShowing: () => boolean): Promise<void> {
    let index: PaletteEntry[];
    try {
      index = await loadPrefabIndex();
    } catch (error) {
      this.app.showStatus(`Cannot read the palette (prefabs/index.json): ${String(error)}`, true);
      return;
    }
    if (!stillShowing()) return;
    const filter = this.assetFilter.trim().toLowerCase();
    const entries = (folder === null ? index : entriesIn(index, folder)).filter((e) => filter === "" || e.name.toLowerCase().includes(filter));
    grid.replaceChildren();
    if (entries.length === 0) grid.append(h("div", { class: "muted" }, folder ? `No prefabs in ${folder}.` : "Nothing matches."));
    for (const entry of entries) {
      const tile = prefabTile(entry);
      tile.addEventListener("click", async () => {
        if (!(await armPrefab(this.app, entry, () => this.placementOwner))) return;
        for (const other of document.querySelectorAll(".tile.armed")) other.classList.remove("armed");
        tile.classList.add("armed");
      });
      grid.append(tile);
    }
  }

  /** The Terrain context: New Ground when there is none, else the tool, Brush Size, Strength, Falloff, Material and Save Terrain. */
  private terrainControls(): HTMLElement[] {
    const terrain = this.app.terrain;
    if (!this.hasGround()) {
      const size = h("select") as HTMLSelectElement;
      for (const [key, cells] of Object.entries(MAP_SIZES)) size.append(h("option", { value: key }, `${key.charAt(0)}${key.slice(1).toLowerCase()}: ${cells} × ${cells}`));
      size.value = "SMALL";
      const base = h("select") as HTMLSelectElement;
      for (const swatch of materialSwatches(SURFACE_COLORS)) if (swatch.surface !== 0) base.append(h("option", { value: String(swatch.surface) }, swatch.label));
      const create = h("button", { class: "primary studio-wide" }, "New Ground");
      create.addEventListener("click", () => {
        const made = terrain.createGround(size.value as MapSize, Number(base.value));
        if ("reason" in made) this.app.showStatus(made.reason, true);
        else {
          this.app.showStatus(`New level on ${made.path}: sculpt and paint it, then Save Terrain`);
          void this.app.player.terrainsReady.then(() => {
            this.app.fitWorld();
            this.selectRail(this.rail);
          });
        }
      });
      return [h("h3", {}, "Terrain"), h("div", { class: "muted" }, "This scene has no ground yet"),
        h("div", { class: "studio-row" }, h("span", { class: "muted" }, "Size"), size),
        h("div", { class: "studio-row" }, h("span", { class: "muted" }, "Ground"), base), create];
    }
    const tool = h("select", { id: "studio-terrain-tool", title: "Terrain Tool" }) as HTMLSelectElement;
    tool.append(h("option", { value: "PAINT" }, "Paint (Ground)"));
    for (const type of SCULPT_BRUSHES) tool.append(h("option", { value: type }, brushLabel(type)));
    tool.value = terrain.brush.type;
    tool.addEventListener("change", () => {
      const type = tool.value as BrushType;
      if (type !== "PAINT") this.lastSculpt = type;
      terrain.setType(type);
      this.rail = railToolForBrush(type);
      this.refresh(true);
    });
    const slider = (id: string, label: string, min: number, max: number, step: number, value: number, shown: (v: number) => string,
      set: (v: number) => void) => {
      const input = h("input", { id, type: "range", min: String(min), max: String(max), step: String(step), value: String(value) }) as HTMLInputElement;
      const text = h("span", { class: "studio-value" }, shown(value));
      input.addEventListener("input", () => {
        set(Number(input.value));
        text.textContent = shown(Number(input.value));
      });
      return h("label", { class: "studio-slider" }, h("span", {}, label), input, text);
    };
    const brush = terrain.brush;
    const sliders = [
      slider("studio-brush-size", "Brush Size", 20, 3000, 10, brush.radius, (v) => String(Math.round(v)), (v) => (brush.radius = v)),
      slider("studio-brush-strength", "Strength", 0.05, 1, 0.05, brush.strength, (v) => `${Math.round(v * 100)}%`, (v) => (brush.strength = v)),
      slider("studio-brush-falloff", "Falloff", 0, 1, 0.05, brush.falloff ?? 1, (v) => `${Math.round(v * 100)}%`, (v) => (brush.falloff = v)),
    ];
    const swatches = h("div", { class: "studio-swatches", title: "Material painted by the Paint tool" });
    for (const swatch of materialSwatches(SURFACE_COLORS)) {
      const [r, g, b] = swatch.color;
      const cell = h("button", {
        class: `studio-swatch${brush.surface === swatch.surface ? " active" : ""}${swatch.surface === 0 ? " auto" : ""}`,
        title: swatch.label, "aria-label": swatch.label, "data-surface": String(swatch.surface),
        style: `background: rgb(${Math.round(r * 255)}, ${Math.round(g * 255)}, ${Math.round(b * 255)})`,
      }, swatch.surface === 0 ? "A" : "");
      cell.addEventListener("click", () => {
        brush.surface = swatch.surface;
        if (brush.type !== "PAINT") this.selectRail("paint");
        else this.refresh(true);
      });
      swatches.append(cell);
    }
    const save = h("button", { class: "studio-wide", title: "Save each edited .terrain file (the scene's own Save keeps the scene)" }, "Save Terrain…");
    save.addEventListener("click", () => void saveTerrainFiles(this.app).then(() => this.refresh(true)));
    const unsaved = terrain.unsavedPaths;
    return [
      h("h3", {}, "Terrain"),
      h("label", { class: "studio-field" }, h("span", { class: "muted" }, "Terrain Tool"), tool),
      ...sliders,
      h("div", { class: "muted studio-label" }, "Material"),
      swatches,
      h("div", { class: "muted studio-hint" }, `${brushLabel(brush.type)}: drag on the ground. Ctrl inverts; right-drag pans; wheel zooms.`),
      h("div", { class: "muted studio-hint" }, unsaved.length === 0 ? "Ground saved" : `Unsaved: ${unsaved.join(", ")}`),
      save,
    ];
  }

  /** World Settings: General, Lighting, Water, Players and Rules (the desktop's sub-tabs). */
  private renderWorldSettings(): void {
    this.worldSettingsToggle.textContent = `${this.wsOpen ? "v" : ">"} World Settings`;
    this.worldSettings.classList.toggle("open", this.wsOpen);
    this.worldSettingsTabs.hidden = !this.wsOpen;
    this.worldSettingsBody.hidden = !this.wsOpen;
    for (const button of this.worldSettingsTabs.querySelectorAll<HTMLElement>("button")) {
      button.classList.toggle("active", button.dataset["ws"] === this.wsTab);
    }
    this.worldSettingsBody.replaceChildren();
    if (!this.wsOpen) return;
    const file = this.app.model.file;
    switch (this.wsTab) {
      case "general": {
        const { genre, mode } = genreAndMode(file);
        const play = resolveProfile(file);
        const note = play.outcome === "PROFILE" ? "plays here with its profile"
          : play.outcome === "DESKTOP_ONLY" ? "its profile plays on the desktop only"
            : play.outcome === "REFUSED" ? play.message : "no genre profile";
        this.worldSettingsBody.append(
          h("div", { class: "studio-row" }, h("span", { class: "muted" }, "World"), h("span", {}, file.name)),
          h("div", { class: "studio-row" }, h("span", { class: "muted" }, "Genre"), h("span", {}, genre)),
          h("div", { class: "studio-row" }, h("span", { class: "muted" }, "Mode"), h("span", {}, mode)),
          h("div", { class: "muted studio-hint" }, `Play: ${note}`),
          h("div", { class: "muted studio-hint" }, `${file.entities.length} entities`));
        break;
      }
      case "lighting":
        this.worldSettingsBody.append(...this.entityList(LIGHTING_COMPONENTS, "No lights or atmosphere in this scene.",
          "Select one to edit its fields in Details. Lighting presets and time of day are edited in urGameForge Desktop (V04)."));
        break;
      case "water":
        this.worldSettingsBody.append(...this.entityList(WATER_COMPONENTS, "No water bodies or waterfalls in this scene.",
          "Select one to edit its fields in Details. Water presets are applied in urGameForge Desktop (V05)."));
        break;
      case "players":
        this.worldSettingsBody.append(...renderPlayers(this.app, () => this.placementOwner, (id) => (this.placementOwner = id)));
        break;
      case "rules":
        this.worldSettingsBody.append(...renderRules(this.app, () => this.app.viewCentre()));
        break;
    }
  }

  private entityList(types: readonly string[], empty: string, note: string): HTMLElement[] {
    const found = entitiesWith(this.app.model.file, types);
    const rows: HTMLElement[] = [];
    if (found.length === 0) rows.push(h("div", { class: "muted" }, empty));
    for (const entity of found) {
      const select = h("button", { class: "studio-list-item", title: entity.types.join(", ") }, entity.name);
      if (entity.id === this.app.model.selection) select.classList.add("active");
      select.addEventListener("click", () => this.app.model.select(entity.id));
      rows.push(select);
    }
    rows.push(h("div", { class: "muted studio-hint" }, note));
    return rows;
  }

  // ---- Drawer and status bar -------------------------------------------------------------------------------------------

  private buildDrawer(): void {
    const tabs = h("div", { class: "studio-drawer-tabs" });
    const search = h("input", { type: "search", placeholder: "Search assets", class: "studio-search" }) as HTMLInputElement;
    const grid = h("div", { class: "studio-tiles wide" });
    search.addEventListener("input", () => {
      this.assetFilter = search.value;
      void this.fillTiles(grid, null, () => this.drawerTab === "assets");
    });
    this.drawerAssets.append(h("div", { class: "studio-row" }, search, h("span", { class: "muted" }, "Click a tile, then the map, to place it")), grid);
    this.drawerLayers.append(byId("hierarchy"));
    this.drawerBody.append(this.drawerAssets, this.drawerLayers, this.drawerConsole);
    this.drawer.append(tabs, this.drawerBody);
    const status = byId("status");
    new MutationObserver(() => this.logStatus(status)).observe(status, { childList: true, characterData: true, subtree: true, attributes: true });
  }

  private logStatus(status: HTMLElement): void {
    const text = status.textContent ?? "";
    if (text === "" || this.drawerConsole.lastElementChild?.textContent?.endsWith(text)) return;
    const time = new Date().toLocaleTimeString();
    this.drawerConsole.append(h("div", { class: status.classList.contains("error") ? "error" : "" }, `${time}  ${text}`));
    while (this.drawerConsole.childElementCount > CONSOLE_LIMIT) this.drawerConsole.firstElementChild?.remove();
    if (this.drawerTab === "console") this.drawerConsole.scrollTop = this.drawerConsole.scrollHeight;
  }

  /** Opens a drawer tab, or closes the drawer when that tab is already open. */
  toggleDrawer(tab: DrawerTab): void {
    this.drawerTab = this.drawerTab === tab ? null : tab;
    if (this.drawerTab === "assets") void this.fillTiles(this.drawerAssets.querySelector(".studio-tiles")!, null, () => this.drawerTab === "assets");
    this.refresh();
    this.app.player.getBuilt()?.scene.getEngine().resize();
  }

  private buildStatusBar(): void {
    const bar = h("footer", { id: "studio-statusbar" });
    for (const [id, label] of [["assets", "Assets"], ["layers", "Layers"], ["console", "Console"]] as [DrawerTab, string][]) {
      const button = h("button", { class: "flat", "data-drawer": id }, label) as HTMLButtonElement;
      button.addEventListener("click", () => this.toggleDrawer(id));
      this.statusButtons.set(id, button);
      bar.append(button);
    }
    const props = h("button", { id: "studio-properties-toggle", class: "flat" }, "Properties: auto") as HTMLButtonElement;
    props.addEventListener("click", () => this.openProperties(!this.propertiesOpen));
    this.statusButtons.set("properties", props);
    const status = byId("status");
    bar.append(props, status, this.fixes, h("span", { class: "spacer" }), this.running, this.mapSize, h("span", { class: "studio-sep" }, "·"), this.saved);
    document.body.append(this.drawer, bar);
  }

  // ---- Keys -------------------------------------------------------------------------------------------------------------

  private bindKeys(): void {
    window.addEventListener("keydown", (event) => {
      const target = event.target as HTMLElement | null;
      const typing = target !== null && (target.tagName === "INPUT" || target.tagName === "SELECT" || target.tagName === "TEXTAREA");
      if (typing || this.app.isPlaying || event.ctrlKey || event.metaKey || event.altKey) return;
      if (document.body.classList.contains("fullpanel")) return;
      const key = event.key.toLowerCase();
      if (event.key === "Home") {
        event.preventDefault();
        this.app.fitWorld();
      } else if (key === "g") this.app.setGridVisible(!this.app.studioView?.grid);
      else if (key === "x") this.app.setSnap(!this.app.studioView?.snap);
      else if (key === "p") this.selectRail("paint");
      else if (key === "u") this.selectRail("sculpt");
      // Q, W, E and R reach EditorApp's own keys; keep the rail in step with them
      else if (key === "q" || key === "w" || key === "e" || key === "r") {
        const tool = ({ q: "select", w: "move", e: "rotate", r: "scale" } as const)[key];
        queueMicrotask(() => this.selectRail(tool));
      }
    });
  }

  // ---- State ------------------------------------------------------------------------------------------------------------

  /** Redraws what depends on the scene; {@code force} redraws Properties and World Settings even when their inputs did not change. */
  refresh(force = false): void {
    const app = this.app;
    const file = app.model.file;
    const studio = app.studioView;
    this.worldName.textContent = file.name;
    this.playButton.textContent = app.isPlaying ? "■" : "▶";
    this.playButton.classList.toggle("stop", app.isPlaying);
    this.playButton.title = app.isPlaying ? "Stop (returns to editing)" : "Play the scene";
    const fullpanel = document.body.classList.contains("fullpanel");
    const scripting = fullpanel && !byId("scripting").hidden;
    for (const [id, button] of this.tabButtons) {
      const open = id === "scripts" ? scripting
        : id === "assets" || id === "layers" ? this.drawerTab === id
          : !fullpanel && id === this.tab;
      button.classList.toggle("active", open);
    }
    for (const [id, button] of this.railButtons) button.classList.toggle("active", id === this.rail);
    this.gridButton.classList.toggle("active", studio?.grid === true);
    this.snapButton.classList.toggle("active", studio?.snap === true);
    if (studio) this.cameraSelect.value = studio.camera;
    // Properties: open, contextual, and Details for the selection
    document.body.classList.toggle("studio-properties-closed", !this.propertiesOpen);
    this.statusButtons.get("properties")!.textContent = `Properties: ${this.propertiesOpen ? "auto" : "off"}`;
    const contextKey = `${this.contextKind}|${this.tab}|${this.hasGround()}|${app.terrain.brush.type}|${app.terrain.brush.surface}`
      + `|${app.terrain.unsavedPaths.join()}|${scenarioEdit.playersOf(file).map((p) => p.id).join()}`;
    if (force || contextKey !== this.drawnContextKey) {
      this.drawnContextKey = contextKey;
      this.renderContext();
    }
    const id = app.model.selection;
    const entity = id === null ? undefined : file.entities.find((e) => e.id === id);
    this.details.hidden = this.contextKind !== "details" && entity === undefined;
    this.detailsTitle.textContent = "Details";
    this.refreshOwner(entity ?? null);
    const settingsKey = `${this.wsOpen}|${this.wsTab}|${JSON.stringify((file as unknown as Record<string, unknown>)["scenario"] ?? null)}`
      + `|${file.entities.map((e) => e.id + e.name + e.components.length).join()}|${id}|${file.name}`;
    if (force || settingsKey !== this.drawnSettingsKey) {
      this.drawnSettingsKey = settingsKey;
      this.renderWorldSettings();
    }
    // Drawer and status bar
    this.drawer.hidden = this.drawerTab === null;
    this.drawerAssets.hidden = this.drawerTab !== "assets";
    this.drawerLayers.hidden = this.drawerTab !== "layers";
    this.drawerConsole.hidden = this.drawerTab !== "console";
    for (const tab of ["assets", "layers", "console"] as DrawerTab[]) this.statusButtons.get(tab)!.classList.toggle("active", this.drawerTab === tab);
    const resolution = app.terrain.loadedResolution();
    const size = mapSizeLabel(resolution);
    this.mapSize.textContent = size ?? "No ground";
    this.saved.textContent = savedLabel(app.model.isDirty);
    this.saved.classList.toggle("dirty", app.model.isDirty);
    this.running.textContent = app.isPlaying ? "Playing" : "Ready";
  }

  private refreshOwner(entity: { id: string; components: { type: string; data: Record<string, unknown> }[] } | null): void {
    const file = this.app.model.file;
    const editable = entity !== null && scenarioEdit.scenarioState(file).readOnlyReason === null && scenarioEdit.playersOf(file).length > 0;
    this.ownerRow.hidden = !editable;
    if (!editable) return;
    const current = String(entity!.components.find((c) => c.type === "OwnerComponent")?.data["player"] ?? "");
    const choices = ownerChoices(file);
    if (!choices.some(([value]) => value === current)) choices.push([current, `Unknown player (${current.slice(0, 8)})`]);
    const key = JSON.stringify(choices) + current;
    if (this.ownerSelect.dataset["key"] === key) return;
    this.ownerSelect.dataset["key"] = key;
    this.ownerSelect.replaceChildren(...choices.map(([value, label]) => h("option", { value }, label)));
    this.ownerSelect.value = current;
  }
}
