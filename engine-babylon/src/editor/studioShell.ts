import type { BrushType } from "../terrain/terrainStroke";
import type { SceneFile } from "../scene/types";

/**
 * The web editor's Studio shell (V08, TD-112): the desktop's default `WorldShell.Style.STUDIO` composition in the browser — a branded
 * header (Create, Undo, Redo, Save, round Play, Project | Settings), a workspace tab row (Terrain … Scripts, a disabled AI Assistant,
 * Grid, Snap, Fit and the camera), a 7-tool left rail, a collapsible Properties panel with World Settings, an optional bottom drawer
 * (Assets | Layers | Console) and a status bar with the map size and the saved state. This module is the layout's data and arithmetic,
 * without the DOM, so it is tested headless; `studioLayout.ts` builds the page from it.
 */

/** Which composition the editor page uses: Studio (the default, TD-112), the A13 World shell, or the earlier IDE-style page. */
export type LayoutStyle = "studio" | "world" | "classic";

/** The style named by the page's `?layout=` parameter; anything else (or nothing) is the Studio shell, as on the desktop (TD-112). */
export function layoutStyle(search: string): LayoutStyle {
  const value = (new URLSearchParams(search).get("layout") ?? "").trim().toLowerCase();
  return value === "world" || value === "classic" ? value : "studio";
}

/** Bar and panel sizes in CSS pixels, the desktop's `WorldShell.STUDIO_*` values. */
export const STUDIO_HEADER_HEIGHT = 44;
export const STUDIO_TAB_ROW_HEIGHT = 46;
export const STUDIO_STATUS_BAR_HEIGHT = 32;
export const STUDIO_RAIL_WIDTH = 48;
export const STUDIO_PROPERTIES_WIDTH = 280;
export const STUDIO_DRAWER_HEIGHT = 200;
/** Below this window width the Properties panel floats over the map instead of narrowing it (the map keeps its width). */
export const STUDIO_OVERLAY_BREAKPOINT = 1100;
/** The share of the window the map must keep with Properties collapsed (TD-112; the desktop measured 79.0 % at 1280 x 720). */
export const STUDIO_MIN_COLLAPSED_SHARE = 0.7;

/** What is open around the map. */
export interface StudioPanels {
  properties: boolean;
  drawer: boolean;
}

/**
 * The share of a {@code width} × {@code height} window the map gets. Properties takes its width only at or above
 * {@link STUDIO_OVERLAY_BREAKPOINT}; below it, it floats over the map and the share does not change.
 */
export function studioViewportShare(width: number, height: number, panels: StudioPanels): number {
  if (!(width > 0) || !(height > 0)) throw new Error(`window size must be positive: ${width} x ${height}`);
  const docked = panels.properties && width >= STUDIO_OVERLAY_BREAKPOINT;
  const mapWidth = Math.max(0, width - STUDIO_RAIL_WIDTH - (docked ? STUDIO_PROPERTIES_WIDTH : 0));
  const mapHeight = Math.max(0, height - STUDIO_HEADER_HEIGHT - STUDIO_TAB_ROW_HEIGHT - STUDIO_STATUS_BAR_HEIGHT
    - (panels.drawer ? STUDIO_DRAWER_HEIGHT : 0));
  return (mapWidth * mapHeight) / (width * height);
}

/** The workspace tabs of the row under the header, in the desktop's order. */
export type WorkspaceTab = "terrain" | "objects" | "buildings" | "characters" | "assets" | "layers" | "scripts" | "assistant";

export interface WorkspaceTabInfo {
  id: WorkspaceTab;
  label: string;
  /** Set when the tab is shown but cannot be used yet; the text says why. */
  disabledReason?: string;
  /** For the placement tabs: the desktop palette folder whose prefabs Properties offers. */
  prefabFolder?: string;
}

export const WORKSPACE_TABS: readonly WorkspaceTabInfo[] = [
  { id: "terrain", label: "Terrain" },
  { id: "objects", label: "Objects", prefabFolder: "prefabs/level" },
  { id: "buildings", label: "Buildings", prefabFolder: "prefabs/buildings" },
  { id: "characters", label: "Characters", prefabFolder: "prefabs/characters" },
  { id: "assets", label: "Assets" },
  { id: "layers", label: "Layers" },
  { id: "scripts", label: "Scripts" },
  // Honestly disabled, as on the desktop (TD-112): the AI gateway is roadmap A18/A19
  { id: "assistant", label: "AI Assistant", disabledReason: "The AI Assistant is not available yet (roadmap A18 and A19)" },
];

/** The tools of the left rail, in the desktop's order. */
export type RailTool = "select" | "paint" | "sculpt" | "move" | "rotate" | "scale" | "erase";

export interface RailToolInfo {
  id: RailTool;
  label: string;
  /** Keyboard key, shown in the tooltip; the same keys as the desktop where it has one. */
  key: string;
  /** The rail icon: a plain glyph, so the page needs no icon font. */
  glyph: string;
}

export const RAIL_TOOLS: readonly RailToolInfo[] = [
  { id: "select", label: "Select", key: "Q", glyph: "➚" },
  { id: "paint", label: "Paint", key: "P", glyph: "✎" },
  { id: "sculpt", label: "Sculpt", key: "U", glyph: "⛰" },
  { id: "move", label: "Move", key: "W", glyph: "✥" },
  { id: "rotate", label: "Rotate", key: "E", glyph: "⟳" },
  { id: "scale", label: "Scale", key: "R", glyph: "⤢" },
  { id: "erase", label: "Erase", key: "Del", glyph: "⌫" },
];

/** The terrain brushes the Terrain Tool list offers; Paint is the Paint tool, the rest are Sculpt tools (as on the desktop). */
export const SCULPT_BRUSHES: readonly BrushType[] = ["RAISE", "LOWER", "SMOOTH", "FLATTEN", "NOISE", "ERODE", "RAMP", "HOLE"];

/** "RAISE" becomes "Raise". */
export function brushLabel(type: BrushType): string {
  return type.charAt(0) + type.slice(1).toLowerCase();
}

/** Which rail tool lights up for a terrain brush: Paint for PAINT, Sculpt for every other brush. */
export function railToolForBrush(type: BrushType): RailTool {
  return type === "PAINT" ? "paint" : "sculpt";
}

/** The ground materials of the Properties swatch grid: surface code, name and its colour in sRGB 0..1 (the desktop's swatches). */
export interface MaterialSwatch {
  surface: number;
  label: string;
  color: readonly [number, number, number];
}

/** The six paintable surfaces in the desktop's order (Grass, Sand, Snow, Gravel, Rock, Dirt) and Auto, which wipes paint. */
export function materialSwatches(surfaceColors: readonly (readonly [number, number, number])[]): MaterialSwatch[] {
  const names = ["Auto (wipe paint)", "Grass", "Sand", "Snow", "Gravel", "Rock", "Dirt"];
  const swatches: MaterialSwatch[] = [];
  for (let code = 1; code < names.length; code++) {
    const color = surfaceColors[code];
    if (!color) throw new Error(`No colour for surface ${code}`);
    swatches.push({ surface: code, label: names[code]!, color });
  }
  swatches.push({ surface: 0, label: names[0]!, color: surfaceColors[0] ?? [0.5, 0.5, 0.5] });
  return swatches;
}

/** The World Settings sub-tabs, in the desktop's order (General, Lighting, Water, Players, Rules). */
export type WorldSettingsTab = "general" | "lighting" | "water" | "players" | "rules";
export const WORLD_SETTINGS_TABS: readonly { id: WorldSettingsTab; label: string }[] = [
  { id: "general", label: "General" },
  { id: "lighting", label: "Lighting" },
  { id: "water", label: "Water" },
  { id: "players", label: "Players" },
  { id: "rules", label: "Rules" },
];

/** The camera choices of the tab row's camera list: the desktop's Isometric (default), Top and Perspective. */
export type StudioCamera = "isometric" | "top" | "perspective";
export const STUDIO_CAMERAS: readonly { id: StudioCamera; label: string }[] = [
  { id: "isometric", label: "Isometric" },
  { id: "top", label: "Top" },
  { id: "perspective", label: "Perspective" },
];

/** The component types the Lighting and Water tabs list, so a light or a water body can be selected and edited in Details. */
export const LIGHTING_COMPONENTS = ["DirectionalLightComponent", "PointLightComponent", "SpotLightComponent", "SkyLightComponent",
  "AtmosphereComponent", "ToneMappingComponent"] as const;
export const WATER_COMPONENTS = ["WaterBodyComponent", "WaterfallComponent"] as const;

/** The entities with any of {@code types}, by id and name with the matching component types, in scene order. */
export function entitiesWith(file: SceneFile, types: readonly string[]): { id: string; name: string; types: string[] }[] {
  const found: { id: string; name: string; types: string[] }[] = [];
  for (const entity of file.entities) {
    const matching = entity.components.filter((c) => types.includes(c.type)).map((c) => c.type);
    if (matching.length > 0) found.push({ id: entity.id, name: entity.name, types: matching });
  }
  return found;
}

/**
 * The status bar's map size: the terrain's logical cells (`resolution - 1`, so a 65 × 65-point heightmap is a "64 × 64" map, the size
 * the gallery and the target name), or null when the scene has no terrain grid loaded.
 */
export function mapSizeLabel(resolution: { x: number; z: number } | null): string | null {
  if (resolution === null) return null;
  if (!(resolution.x >= 2) || !(resolution.z >= 2)) throw new Error(`terrain resolution must be at least 2: ${resolution.x} x ${resolution.z}`);
  return `${resolution.x - 1} × ${resolution.z - 1}`;
}

/** The status bar's saved state: "Saved ✓" or "Unsaved ●". */
export function savedLabel(dirty: boolean): string {
  return dirty ? "Unsaved ●" : "Saved ✓";
}
