import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { describeEntry, type PaletteEntry } from "../src/editor/prefabPalette";

/** The desktop's palette entries, read from the desktop project (the web build's index carries the same fields, CART-006). */
const ASSETS = join(import.meta.dirname, "..", "..", "assets");

function entryOf(prefab: string): PaletteEntry {
  const palette = JSON.parse(readFileSync(join(ASSETS, prefab.replace(/\.prefab$/, ".palette.json")), "utf8"));
  return { path: prefab, name: prefab.split("/").pop()!.replace(/\.prefab$/, ""), thumbnail: null, ...palette };
}

describe("the palette tile's details (CART-006)", () => {
  it("should say the group, 3D, the clips and the size of an animated character", () => {
    const knight = entryOf("prefabs/characters/Knight (model).prefab");
    expect(describeEntry(knight)).toBe("Players · 3D · animated (Idle, Walk, Run, Jump, Fall, Hit, Death) · 1.3 × 1.7 × 0.9 m");
  });

  it("should call a building with no clips static", () => {
    const castle = entryOf("prefabs/buildings/Medieval Castle (Blue).prefab");
    expect(describeEntry(castle)).toMatch(/^Towers & castles · 3D · static · [\d.]+ × [\d.]+ × [\d.]+ m$/);
  });

  it("should say nothing more for an entry with no palette entry beside its prefab", () => {
    expect(describeEntry({ path: "prefabs/level/Fern.prefab", name: "Fern", thumbnail: null })).toBe("");
  });
});
