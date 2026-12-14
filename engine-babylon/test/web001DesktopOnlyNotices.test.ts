import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { describeUnsupported } from "../src/project/contract";
import { buildScene } from "../src/runtime/SceneBuilder";
import { parseSceneFile } from "../src/scene/types";
import { createHeadlessEngine } from "./support";

const SAMPLES_DIR = join(__dirname, "..", "..", "assets", "samples");

describe("WEB-001 desktop-only notices on the Reference Valley", () => {
  it("shouldDrawEveryValleyWaterFeatureAndCountOnlyTheHeroAndSpawnAsUnsupported", () => {
    const parsed = parseSceneFile(readFileSync(join(SAMPLES_DIR, "reference-valley-64-3d.json"), "utf8"));
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      // The components are drawn (as fallbacks), so they are not unsupported: only the scenario's hero and spawn are
      expect([...built.unsupported.keys()].sort()).toEqual(["PlayerComponent", "SpawnPointComponent"]);
      // V08-002 drew every water and waterfall feature the valley switches on
      expect(Object.fromEntries(built.notDrawn)).toEqual({});
      built.scene.dispose();
    } finally {
      engine.dispose();
    }
  });

  it("shouldStillNameAWaterFeatureTheWebDoesNotDraw", () => {
    const parsed = parseSceneFile(readFileSync(join(SAMPLES_DIR, "reference-valley-64-3d.json"), "utf8"));
    // Planar reflections of the scene are desktop-only: switch them on for one water body of this in-memory copy
    const water = parsed.entities.flatMap((e) => e.components).find((c) => c.type === "WaterBodyComponent")!;
    water.data["planarReflection"] = true;
    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      expect(Object.fromEntries(built.notDrawn)).toEqual({ "WaterBodyComponent planar reflections": 1 });
      const note = describeUnsupported(new Map([...built.unsupported, ...built.notDrawn]));
      expect(note).toContain("WaterBodyComponent planar reflections");
      expect(note).toMatch(/edit them in urGameForge Desktop\.$/);
      built.scene.dispose();
    } finally {
      engine.dispose();
    }
  });
});
