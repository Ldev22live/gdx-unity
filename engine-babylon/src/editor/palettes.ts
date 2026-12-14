import { h } from "./dom";
import type { EditorApp } from "./EditorApp";
import { describeEntry, parsePrefab, placePrefab, type PaletteEntry } from "./prefabPalette";
import { newId } from "./presets";
import { applyProfileFix } from "./profileFixes";
import * as scenarioEdit from "./scenarioEditing";
import type { ProfileProblem } from "../runtime/PlayProfiles";

/**
 * What the World layout (A13) and the Studio layout (V08, TD-112) share: the prefab index, arming a prefab for placement, saving
 * edited terrain files, and the safe fixes a refused Play offers. Every action runs the editor's existing commands, so undo works.
 */

/** What the Customize action says about editing a model's geometry or a sprite, which the web does not do (no fake editors). */
export const DESKTOP_HANDOFF = "3D model geometry, 2D sprites and terrain materials are edited in urGameForge Desktop (Customize → Edit 3D "
  + "Model or Edit 2D Asset). Changes made there show here after reopening.";

let prefabIndex: Promise<PaletteEntry[]> | null = null;

/** The palette's prefab list (`prefabs/index.json`), read once per page. A failed read is retried next time. */
export function loadPrefabIndex(): Promise<PaletteEntry[]> {
  prefabIndex ??= fetch("prefabs/index.json").then(async (response) => {
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    return await response.json() as PaletteEntry[];
  });
  prefabIndex.catch(() => (prefabIndex = null));
  return prefabIndex;
}

/**
 * Reads {@code entry}'s prefab and arms placement: each click on the map places a copy, owned by {@code owner()} (TD-108). Returns false,
 * after reporting why, when the prefab cannot be read.
 */
export async function armPrefab(app: EditorApp, entry: PaletteEntry, owner: () => string | null): Promise<boolean> {
  let text: string;
  try {
    const response = await fetch(entry.path);
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    text = await response.text();
  } catch (error) {
    app.showStatus(`Cannot read ${entry.path}: ${String(error)}`, true);
    return false;
  }
  let prefab;
  try {
    prefab = parsePrefab(text, entry.path);
  } catch (error) {
    app.showStatus(String(error instanceof Error ? error.message : error), true);
    return false;
  }
  app.armPlacement((point) => {
    const chosen = owner();
    if (chosen !== null && !scenarioEdit.playersOf(app.model.file).some((p) => p.id === chosen)) {
      // Never placed silently unowned: the chosen owner is gone (TD-108)
      app.showStatus("The owner chosen for placing is not a player of this scene any more: choose another in Players", true);
      return;
    }
    placePrefab(app.model, prefab, entry.path, point, newId, chosen, app.placementYaw);
  });
  app.showStatus(`Click the map to place ${entry.name}; [ and ] turn it, Esc stops`);
  return true;
}

/** A palette tile for {@code entry}: its thumbnail (or a placeholder) and name. */
export function prefabTile(entry: PaletteEntry): HTMLButtonElement {
  const details = describeEntry(entry);
  return h("button", { class: "tile", title: `Place ${entry.name}: click it, then click the map ([ and ] turn, Esc stops)`
      + (details ? `\n${details}` : "") },
    entry.thumbnail ? h("img", { src: entry.thumbnail, alt: "" }) : h("span", { class: "noimage" }, "□"),
    h("span", {}, entry.name)) as HTMLButtonElement;
}

/** Saves every edited terrain file: to the file the browser allows, otherwise a download named like the original. */
export async function saveTerrainFiles(app: EditorApp): Promise<void> {
  const paths = app.terrain.unsavedPaths;
  if (paths.length === 0) {
    app.showStatus("No terrain edits to save");
    return;
  }
  for (const path of paths) {
    const text = app.terrain.saveTerrain(path);
    const name = path.split("/").pop() ?? "ground.terrain";
    const picker = (window as unknown as { showSaveFilePicker?: (o: object) => Promise<FileSystemFileHandle> }).showSaveFilePicker;
    try {
      if (picker) {
        const handle = await picker({ suggestedName: name, types: [{ description: "urGameForge terrain", accept: { "application/json": [".terrain"] } }] });
        const writable = await handle.createWritable();
        await writable.write(text);
        await writable.close();
      } else {
        const link = h("a", { download: name }) as HTMLAnchorElement;
        link.href = URL.createObjectURL(new Blob([text], { type: "application/json" }));
        link.click();
        URL.revokeObjectURL(link.href);
      }
      app.showStatus(`Saved ${path}: put it in the project's ${path.slice(0, path.lastIndexOf("/") + 1) || "terrains/"} folder`);
    } catch (error) {
      if (error instanceof DOMException && error.name === "AbortError") return;
      app.showStatus(`Cannot save ${path}: ${String(error)}`, true);
    }
  }
}

/** One button per safe fix of a refused Play (TD-110); each applies one undo step, then {@code done} runs. */
export function fixButtons(app: EditorApp, problems: ProfileProblem[], done: () => void): HTMLElement[] {
  const buttons: HTMLElement[] = [];
  for (const problem of problems) {
    const fix = problem.fix;
    if (!fix) continue;
    const button = h("button", { title: problem.message }, fix.label);
    button.addEventListener("click", () => {
      const refused = applyProfileFix(app.model, fix);
      if (refused) app.showStatus(refused, true);
      else app.showStatus(`${fix.label}: done. Press Play again.`);
      done();
    });
    buttons.push(button);
  }
  return buttons;
}
