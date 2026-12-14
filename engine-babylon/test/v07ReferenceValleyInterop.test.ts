import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { buildScene } from "../src/runtime/SceneBuilder";
import { parseSceneFile } from "../src/scene/types";
import { parseTerrainFile } from "../src/terrain/terrain";
import { terrainToJson } from "../src/terrain/terrainStroke";
import { createHeadlessEngine } from "./support";

const ASSETS_DIR = join(__dirname, "..", "..", "assets");

/** The parts of the scene file the web player keeps without reading (TD-106): mode, genre and the scenario block. */
interface ValleyExtras {
  gameMode?: string;
  gameGenre?: string;
  scenario?: { players: unknown[]; objectives: unknown[]; rules: unknown[] };
}

/** What the web player does not draw or play in the valley: presentation-only atmosphere (TD-106) and the Action RPG profile's hero and spawn. */
// V08 draws the valley's sky and fog, so its atmosphere is no longer a gap
const VALLEY_WEB_GAPS = ["PlayerComponent", "SpawnPointComponent"];

describe("V07 64x64 Reference Valley Java<->BabylonJS interoperability", () => {
  it("shouldReadTheValleyTerrainAs64x64CellsAndWriteItBackUnchanged", () => {
    const raw = readFileSync(join(ASSETS_DIR, "terrains", "ReferenceValley64.terrain"), "utf8");
    const terrain = parseTerrainFile(raw);
    expect(terrain.resolutionX).toBe(65);
    expect(terrain.resolutionZ).toBe(65);
    expect(terrain.cellSize).toBe(80);
    expect(terrain.layers).not.toBeNull();
    // The valley uses the default PBR terrain materials, so there is no materials block to keep
    expect(terrain.materials).toBeUndefined();

    const again = parseTerrainFile(terrainToJson(terrain));
    expect(again.resolutionX).toBe(65);
    expect(again.resolutionZ).toBe(65);
    expect(Array.from(again.heights)).toEqual(Array.from(terrain.heights));
    expect(Array.from(again.layers!)).toEqual(Array.from(terrain.layers!));
  });

  it("shouldBuildTheValleySceneWithOnlyItsKnownWebGapsAndKeepTheScenario", () => {
    const rawJson = readFileSync(join(ASSETS_DIR, "samples", "reference-valley-64-3d.json"), "utf8");
    const parsed = parseSceneFile(rawJson);
    const extras = parsed as unknown as ValleyExtras;
    expect(extras.gameMode).toBe("3d");
    expect(extras.gameGenre).toBe("action-rpg");
    expect(extras.scenario?.players.length).toBe(2);
    expect(extras.scenario?.objectives.length).toBe(1);
    expect(extras.scenario?.rules.length).toBe(2);

    const engine = createHeadlessEngine();
    try {
      const built = buildScene(engine, parsed);
      expect([...built.unsupported.keys()].sort()).toEqual(VALLEY_WEB_GAPS);
      expect(built.pendingModels.length).toBeGreaterThanOrEqual(40);
      expect(built.pendingTerrains.length).toBe(1);
      expect(built.pendingTerrains[0]!.path).toBe("terrains/ReferenceValley64.terrain");
      expect(built.waterAnimations.length).toBeGreaterThanOrEqual(3);
      built.scene.dispose();
    } finally {
      engine.dispose();
    }

    // A web save keeps every entity and the scenario block exactly
    const reloaded = parseSceneFile(JSON.stringify(parsed));
    expect(reloaded.entities.length).toBe(parsed.entities.length);
    expect((reloaded as unknown as ValleyExtras).scenario).toEqual(extras.scenario);
  });
});
