import { existsSync, mkdtempSync, readFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { EditorModel } from "../src/editor/EditorModel";
import { buildScene } from "../src/runtime/SceneBuilder";
import { compareScenes, DESKTOP_NORMALIZATIONS } from "../src/scene/semanticDiff";
import { parseSceneFile } from "../src/scene/types";
import { parseTerrainFile, terrainGeometry } from "../src/terrain/terrain";
import { terrainToJson, TerrainStroke } from "../src/terrain/terrainStroke";
import { INTEROP_DIR, matchOrWrite, writeFiles } from "./projectFiles";
import { createHeadlessEngine, SAMPLES_DIR } from "./support";

/**
 * V08's bidirectional valley round trip (the desktop half is ValleyRoundTripInteropTest):
 * v1 (here): the web opens the desktop-authored Reference Valley, raises and paints a meadow with a soft brush and moves the lake;
 * v2 (desktop): the desktop reads the web's save, finds every edit, changes the fog and saves;
 * v3 (here): the web reopens the desktop's save, finds both clients' edits and builds it with the sky and fog.
 * Each step's folder under fixtures/contract-v1/interop/ must equal the committed one (UPDATE_INTEROP=1 rewrites the web's).
 */
const SCENE = "scenes/reference-valley-64-3d.json";
const TERRAIN = "terrains/ReferenceValley64.terrain";
/** The meadow point the web edits: grid point (10, 54) of the 65 × 65, 80-unit valley. */
const MEADOW = { x: -1760, z: 1760, index: 54 * 65 + 10 };
const LAKE_X = 700;

describe("V08 desktop <-> web Reference Valley round trip (web half)", () => {
  it("step v1: the web raises and paints the meadow with a soft brush, moves the lake and saves", () => {
    const sceneText = readFileSync(join(SAMPLES_DIR, "reference-valley-64-3d.json"), "utf8");
    const terrain = parseTerrainFile(readFileSync(join(SAMPLES_DIR, "..", TERRAIN), "utf8"));
    const before = terrain.heights[MEADOW.index]!;

    const raise = new TerrainStroke(terrain);
    raise.begin({ type: "RAISE", radius: 400, strength: 1, inverted: false, surface: 0, falloff: 0.5 }, MEADOW.x, MEADOW.z);
    raise.move(MEADOW.x + 40, MEADOW.z);
    raise.end();
    const paint = new TerrainStroke(terrain);
    paint.begin({ type: "PAINT", radius: 300, strength: 1, inverted: false, surface: 2, falloff: 0.5 }, MEADOW.x, MEADOW.z);
    paint.end();
    expect(terrain.heights[MEADOW.index]!).toBeGreaterThan(before + 5);
    // The splat weights the web draws now put sand on the meadow
    expect(terrainGeometry(terrain).splat[MEADOW.index * 6 + 1]!).toBeGreaterThan(0.5);

    const model = new EditorModel(parseSceneFile(sceneText));
    const lake = model.file.entities.find((e) => e.name === "Valley Lake")!;
    model.edit("Move Valley Lake", "scene", (file) => {
      file.entities.find((e) => e.id === lake.id)!.transform.position.x = LAKE_X;
    });

    const root = mkdtempSync(join(tmpdir(), "valley-v1-"));
    writeFiles(root, { [SCENE]: model.serialize(), [TERRAIN]: terrainToJson(terrain) });
    const differences = compareScenes(sceneText, model.serialize(), DESKTOP_NORMALIZATIONS).map((d) => d.path.replace(/\[[0-9a-f-]{36} /, "["));
    expect(differences, "the web's save changes only the lake").toEqual(["entities[Valley Lake].transform.position.x"]);
    matchOrWrite(root, join(INTEROP_DIR, "v1-valley-web"));
  });

  it("step v3: the web reopens the desktop's save with both clients' edits and draws its sky and fog", () => {
    const root = join(INTEROP_DIR, "v2-valley-desktop");
    expect(existsSync(root), "run ValleyRoundTripInteropTest with GDXUNITY_UPDATE_INTEROP=1 first").toBe(true);
    const webScene = readFileSync(join(INTEROP_DIR, "v1-valley-web", SCENE), "utf8");
    const desktopScene = readFileSync(join(root, SCENE), "utf8");
    const differences = compareScenes(webScene, desktopScene, DESKTOP_NORMALIZATIONS).map((d) => d.path.replace(/\[[0-9a-f-]{36} /, "["));
    // The valley sample is in the desktop's own form (V07-002: defaults written out, unit flow directions), so a desktop load and
    // save adds and drops nothing: only the desktop's fog edit differs
    expect(differences, "only the desktop's fog edit differs from the web's save").toEqual([
      "entities[Sky & Atmosphere].components[AtmosphereComponent#0].data.fogEnd",
    ]);

    const webTerrain = parseTerrainFile(readFileSync(join(INTEROP_DIR, "v1-valley-web", TERRAIN), "utf8"));
    const desktopTerrain = parseTerrainFile(readFileSync(join(root, TERRAIN), "utf8"));
    expect(desktopTerrain.heights).toEqual(webTerrain.heights);
    expect(desktopTerrain.layers).toEqual(webTerrain.layers);

    const file = parseSceneFile(desktopScene);
    expect(file.entities.find((e) => e.name === "Valley Lake")!.transform.position.x).toBe(LAKE_X);
    const engine = createHeadlessEngine();
    const built = buildScene(engine, file);
    expect(built.scene.fogEnd).toBe(30000);
    expect([...built.unsupported.keys()].sort()).toEqual(["PlayerComponent", "SpawnPointComponent"]);
    built.scene.dispose();
    engine.dispose();
  });
});
