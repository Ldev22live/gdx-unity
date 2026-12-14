import type { ComponentData, EntityData } from "../scene/types";
import type { EditorModel } from "./EditorModel";
import { newId } from "./presets";

/**
 * The placement palettes of the web World shell (roadmap A13): the desktop's own palette prefabs (Objects `prefabs/level`,
 * Buildings `prefabs/buildings`, Characters `prefabs/characters`), shipped with the web build by `scripts/sync-samples.mjs`.
 * A placed prefab becomes a linked instance in the same form the desktop writes (`PrefabInstanceComponent` on every entity), so the
 * desktop treats it exactly like one it placed itself and keeps it up to date with the prefab.
 */

/** One palette entry, from `prefabs/index.json`. */
export interface PaletteEntry {
  /** Project-relative prefab path, e.g. `prefabs/level/CC0 Oak Tree.prefab`. */
  path: string;
  name: string;
  /** Project-relative thumbnail (`.png` beside the prefab), or null. */
  thumbnail: string | null;
  /** The palette entry beside the prefab (`<Name>.palette.json`, CART-006), when it has one: its group (Players, Animals, Houses...). */
  group?: string;
  /** "2D", "2.5D" or "3D". */
  dimension?: string;
  /** The clips its model plays; empty for a static model. */
  animations?: string[];
  /** Its size in metres (x, y, z), or null when nothing in it has a size. */
  sizeMetres?: number[] | null;
}

/**
 * What a palette tile says about `entry` beyond its name (CART-006): group, 2D/2.5D/3D, animated or static (with the clips), size.
 * Empty for an entry with no palette entry beside its prefab.
 */
export function describeEntry(entry: PaletteEntry): string {
  const parts: string[] = [];
  if (entry.group) parts.push(entry.group);
  if (entry.dimension) parts.push(entry.dimension);
  if (entry.animations) {
    parts.push(entry.animations.length > 0 ? `animated (${entry.animations.join(", ")})` : "static");
  }
  if (entry.sizeMetres && entry.sizeMetres.length === 3) {
    parts.push(`${entry.sizeMetres.map((v) => v.toFixed(1)).join(" × ")} m`);
  }
  return parts.join(" · ");
}

/** A prefab file: the desktop's `PrefabDocument` form. */
export interface PrefabFile {
  schemaVersion: number;
  kind: "prefab";
  name: string;
  rootId: string;
  entities: EntityData[];
}

/** The component type of the prefab link (the desktop's `PrefabInstanceComponentSerializer.TYPE_ID`). */
export const PREFAB_LINK_TYPE = "PrefabInstance";

/** The palette entries under `folder` (`prefabs/level`), in name order. */
export function entriesIn(index: readonly PaletteEntry[], folder: string): PaletteEntry[] {
  const prefix = folder.endsWith("/") ? folder : `${folder}/`;
  return index.filter((entry) => entry.path.startsWith(prefix)).sort((a, b) => a.name.localeCompare(b.name));
}

/**
 * Parses a prefab file.
 *
 * @throws Error naming what is wrong when it is not a prefab this editor can place
 */
export function parsePrefab(text: string, path: string): PrefabFile {
  const parsed = JSON.parse(text) as Partial<PrefabFile>;
  if (parsed.kind !== "prefab" || parsed.schemaVersion !== 1) {
    throw new Error(`${path} is not a version 1 prefab`);
  }
  if (!Array.isArray(parsed.entities) || typeof parsed.rootId !== "string" || !parsed.entities.some((e) => e.id === parsed.rootId)) {
    throw new Error(`${path} has no root entity`);
  }
  return parsed as PrefabFile;
}

/**
 * Places a linked instance of `prefab` with its root at `position` (scene units), as one undo step, and selects the root. Every
 * entity gets a new id and a link to its prefab entity; the root's link also lists the prefab's entity ids (`knownSourceIds`), as
 * the desktop's do. The root keeps the prefab's scale, and its rotation turned by `yawDegrees` about the up axis (PP-3).
 *
 * @param makeId  where new entity ids come from (UUIDs; tests pass a fixed sequence)
 * @param ownerId the scenario player that owns the placed root (TD-108: in the same undo step), or null for Unowned
 * @returns the new root's id
 */
export function placePrefab(model: EditorModel, prefab: PrefabFile, prefabPath: string,
                            position: { x: number; y: number; z: number }, makeId: () => string = newId,
                            ownerId: string | null = null, yawDegrees = 0): string {
  const ids = new Map<string, string>();
  for (const entity of prefab.entities) ids.set(entity.id, makeId());
  const knownSourceIds = prefab.entities.map((entity) => entity.id);
  const copies: EntityData[] = prefab.entities.map((entity) => {
    const copy = structuredClone(entity);
    const root = entity.id === prefab.rootId;
    copy.id = ids.get(entity.id)!;
    copy.parentId = root ? null : entity.parentId === null ? null : ids.get(entity.parentId) ?? null;
    copy.components = copy.components.filter((component) => component.type !== PREFAB_LINK_TYPE);
    const link: ComponentData = {
      type: PREFAB_LINK_TYPE,
      enabled: true,
      data: root
        ? { prefab: prefabPath, sourceId: entity.id, root: true, overrides: [], knownSourceIds }
        : { prefab: prefabPath, sourceId: entity.id, root: false, overrides: [] },
    };
    copy.components.push(link);
    if (root) copy.transform.position = { x: position.x, y: position.y, z: position.z };
    if (root && yawDegrees !== 0) copy.transform.rotation = turnedAboutUp(copy.transform.rotation, yawDegrees);
    if (root && ownerId !== null) {
      copy.components = copy.components.filter((component) => component.type !== "OwnerComponent");
      copy.components.push({ type: "OwnerComponent", enabled: true, data: { player: ownerId } });
    }
    return copy;
  });
  const rootId = ids.get(prefab.rootId)!;
  model.edit(`Place ${prefab.name}`, "scene", (file) => file.entities.push(...copies));
  model.select(rootId);
  return rootId;
}

/** How far [ and ] turn the next placement, in degrees: the desktop's `LevelSession.PLACEMENT_TURN_STEP` (PP-3). */
export const PLACEMENT_TURN_STEP = 15;

/** Any turn in degrees brought into 0 up to 360, as the desktop keeps it. */
export function wrapYaw(degrees: number): number {
  if (!Number.isFinite(degrees)) throw new Error(`A turn must be a number of degrees: ${degrees}`);
  const wrapped = degrees % 360;
  return wrapped < 0 ? wrapped + 360 : wrapped === 0 ? 0 : wrapped;
}

/** `rotation` turned by `yawDegrees` about the world's up axis (a turn about Y applied after it), as x, y, z, w. */
export function turnedAboutUp(rotation: { x: number; y: number; z: number; w: number }, yawDegrees: number):
    { x: number; y: number; z: number; w: number } {
  const half = (yawDegrees * Math.PI) / 360;
  const s = Math.sin(half);
  const c = Math.cos(half);
  return {
    x: c * rotation.x + s * rotation.z,
    y: c * rotation.y + s * rotation.w,
    z: c * rotation.z - s * rotation.x,
    w: c * rotation.w - s * rotation.y,
  };
}
