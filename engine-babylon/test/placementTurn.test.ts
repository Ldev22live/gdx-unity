import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { EditorModel, emptyScene } from "../src/editor/EditorModel";
import { parsePrefab, placePrefab, PLACEMENT_TURN_STEP, turnedAboutUp, wrapYaw } from "../src/editor/prefabPalette";

/** The desktop's palette prefabs, read from the desktop project (the web build ships copies of the same files). */
const ASSETS = join(import.meta.dirname, "..", "..", "assets");
const HOUSE = "prefabs/buildings/CC0 House.prefab";

describe("turning a placement on the web (PP-3, PP-6)", () => {
  it("should turn by the desktop's step and keep every turn in one circle", () => {
    expect(PLACEMENT_TURN_STEP).toBe(15);
    expect(wrapYaw(-15)).toBe(345);
    expect(wrapYaw(375)).toBe(15);
    expect(wrapYaw(-360)).toBe(0);
    expect(() => wrapYaw(Number.NaN)).toThrow(/number of degrees/);
  });

  it("should turn a rotation about the up axis as the desktop's yaw does", () => {
    const quarter = turnedAboutUp({ x: 0, y: 0, z: 0, w: 1 }, 90);
    expect(quarter.x).toBeCloseTo(0);
    expect(quarter.y).toBeCloseTo(Math.SQRT1_2);
    expect(quarter.z).toBeCloseTo(0);
    expect(quarter.w).toBeCloseTo(Math.SQRT1_2);
    const twice = turnedAboutUp(turnedAboutUp({ x: 0, y: 0, z: 0, w: 1 }, 45), 45);
    expect(twice.y).toBeCloseTo(quarter.y);
    expect(twice.w).toBeCloseTo(quarter.w);
  });

  it("should place the prefab's root turned and leave its parts as they are", () => {
    const house = parsePrefab(readFileSync(join(ASSETS, HOUSE), "utf8"), HOUSE);
    const model = new EditorModel(emptyScene());
    const before = model.file.entities.length;

    const rootId = placePrefab(model, house, HOUSE, { x: 0, y: 0, z: 0 }, undefined, null, 90);

    const placed = model.file.entities.slice(before);
    const root = placed.find((e) => e.id === rootId)!;
    expect(root.transform.rotation.y).toBeCloseTo(Math.SQRT1_2);
    expect(root.transform.rotation.w).toBeCloseTo(Math.SQRT1_2);
    for (const entity of placed.filter((e) => e.id !== rootId)) {
      const source = house.entities.find((e) => e.transform.position.x === entity.transform.position.x
        && e.transform.position.z === entity.transform.position.z && e.name === entity.name)!;
      expect(entity.transform.rotation, `${entity.name} turns with its root, not on its own`).toEqual(source.transform.rotation);
    }
  });

  it("should leave an unturned placement exactly as the prefab has it", () => {
    const house = parsePrefab(readFileSync(join(ASSETS, HOUSE), "utf8"), HOUSE);
    const model = new EditorModel(emptyScene());

    const rootId = placePrefab(model, house, HOUSE, { x: 0, y: 0, z: 0 });

    const root = model.file.entities.find((e) => e.id === rootId)!;
    expect(root.transform.rotation).toEqual(house.entities.find((e) => e.id === house.rootId)!.transform.rotation);
  });
});
