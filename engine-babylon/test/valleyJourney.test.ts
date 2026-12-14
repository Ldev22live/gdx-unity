import { mkdtempSync, readFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { EditorModel } from "../src/editor/EditorModel";
import { assignOwner, playersOf, rulesOf, setMessage } from "../src/editor/scenarioEditing";
import { evaluate, manifestToJson, markerText, nextManifest, parseManifest, parseMarker, verifyAssets, type ProjectManifest } from "../src/project/contract";
import { buildScene } from "../src/runtime/SceneBuilder";
import { ScenarioRuntime } from "../src/runtime/ScenarioRuntime";
import { compareScenes, DESKTOP_NORMALIZATIONS } from "../src/scene/semanticDiff";
import { parseSceneFile, type EntityData } from "../src/scene/types";
import { parseTerrainFile } from "../src/terrain/terrain";
import { terrainToJson, TerrainStroke } from "../src/terrain/terrainStroke";
import { copyProject, ids, INTEROP_DIR, matchOrWrite, reader, writeFiles } from "./projectFiles";
import { createHeadlessEngine } from "./support";

/**
 * Roadmap A15 refreshed on the V07 Reference Valley: the web half of the cross-platform journey through the project contract (the
 * desktop half is ValleyJourneyInteropTest): vj2 raises the meadow, places a lookout owned by the Mountain Scouts and changes the
 * welcome rule on the desktop's first revision; vj4 reopens the desktop's next revision, finds both clients' edits, builds the valley
 * and plays its scenario to victory.
 */
const SCENE = "scenes/reference-valley.json";
const TERRAIN = "terrains/ReferenceValley64.terrain";
/** The meadow point the web raises: grid point (10, 54) of the 65 × 65, 80-unit valley (ValleyJourneyInteropTest MEADOW_INDEX). */
const MEADOW = { x: -1760, z: 1760, index: 54 * 65 + 10 };
const WELCOME = "Welcome back, Scouts: the lookout is up. Reach the Waterfall Overlook.";
const temp = () => mkdtempSync(join(tmpdir(), "valley-journey-"));
const manifestAt = (root: string): ProjectManifest => parseManifest(readFileSync(join(root, "project-manifest.json"), "utf8"));
const named = (entities: EntityData[], name: string) => entities.find((e) => e.name === name)!;
const withoutIds = (path: string) => path.replace(/\[[0-9a-f-]{36} /, "[");

async function open(root: string) {
  const manifest = manifestAt(root);
  expect(await verifyAssets(manifest, reader(root)), "every hash matches").toEqual([]);
  const marker = parseMarker(readFileSync(join(root, "gdxunity.project"), "utf8"));
  expect([marker["projectId"], marker["startScene"]]).toEqual([manifest.projectId, manifest.startScene]);
  return { manifest, evaluation: evaluate(manifest) };
}

describe("the cross-platform journey on the Reference Valley (web half, roadmap A15)", () => {
  it("step vj2: the web raises the meadow, places a lookout owned by the Mountain Scouts, changes the welcome and saves", async () => {
    const root = copyProject(join(INTEROP_DIR, "vj1-valley-desktop"), join(temp(), "vj2"));
    const { manifest, evaluation } = await open(root);
    expect(manifest.revision.client).toBe("desktop");
    expect(evaluation.access, "the web can edit and save the desktop's valley").toBe("full");
    const sceneText = readFileSync(join(root, SCENE), "utf8");
    const model = new EditorModel(parseSceneFile(sceneText));
    const next = ids("vj2-web");

    // Sculpt: raise the meadow with a soft brush
    const ground = parseTerrainFile(readFileSync(join(root, TERRAIN), "utf8"));
    const before = ground.heights[MEADOW.index]!;
    const stroke = new TerrainStroke(ground);
    stroke.begin({ type: "RAISE", radius: 400, strength: 1, inverted: false, surface: 0, falloff: 0.5 }, MEADOW.x, MEADOW.z);
    stroke.move(MEADOW.x + 40, MEADOW.z);
    stroke.end();
    expect(ground.heights[MEADOW.index]!).toBeGreaterThan(before + 5);

    // Place a lookout on the meadow and give it to the Mountain Scouts
    const lookoutId = next();
    model.edit("Place Scouts Lookout", "scene", (file) => file.entities.push({
      id: lookoutId, name: "Scouts Lookout", active: true, parentId: null,
      transform: { position: { x: MEADOW.x, y: ground.heights[MEADOW.index]! + 60, z: MEADOW.z }, rotation: { x: 0, y: 0, z: 0, w: 1 },
        scale: { x: 1, y: 1, z: 1 } },
      components: [{ type: "MeshPrimitiveComponent", enabled: true, data: { shape: "BOX", sizeX: 80, sizeY: 120, sizeZ: 80, colorR: 0.9,
        colorG: 0.5, colorB: 0.13, colorA: 1, materialPath: "" } }],
    }));
    const scouts = playersOf(model.file)[1]!;
    expect(scouts.name).toBe("Mountain Scouts");
    expect(assignOwner(model, [lookoutId], scouts.id)).toEqual({ ok: true });

    // Change a rule: the welcome message
    const welcome = rulesOf(model.file)[0]!;
    expect(welcome["name"]).toBe("Valley Welcome");
    expect(setMessage(model, String(welcome["id"]), 0, WELCOME, 5)).toEqual({ ok: true });

    const savedScene = model.serialize();
    const differences = compareScenes(sceneText, savedScene, DESKTOP_NORMALIZATIONS).map((d) => withoutIds(d.path));
    // An added entity is reported by its id; nothing else in the valley changed
    expect([...differences].sort(), "the lookout and the welcome, nothing else")
      .toEqual([`entities[${lookoutId}]`, "scenario.rules[0].then[0].text"]);

    const terrainText = terrainToJson(ground);
    const saved = await nextManifest(manifest, manifest.revision.id, { [SCENE]: savedScene, [TERRAIN]: terrainText },
      { newId: next, now: () => new Date("2026-12-07T19:10:00Z"), clientVersion: "web-interop" });
    writeFiles(root, { [SCENE]: savedScene, [TERRAIN]: terrainText, "project-manifest.json": manifestToJson(saved), "gdxunity.project": markerText(saved) });
    expect(await verifyAssets(saved, reader(root))).toEqual([]);
    expect(saved.required, "the web adds no capability the desktop lacks").toEqual(manifest.required);

    matchOrWrite(root, join(INTEROP_DIR, "vj2-valley-web"));
  });

  it("step vj4: the web reopens the desktop's valley with both clients' edits, builds it and plays the scenario to victory", async () => {
    const root = join(INTEROP_DIR, "vj3-valley-desktop");
    const { manifest, evaluation } = await open(root);
    expect(manifest.revision.client).toBe("desktop");
    expect(manifest.revision.base).toBe(manifestAt(join(INTEROP_DIR, "vj2-valley-web")).revision.id);
    expect(evaluation.access).toBe("full");

    // The desktop's edit: the cottage's back wall uses its own carved model; the outbuilding's wall and the original are unchanged
    const text = readFileSync(join(root, SCENE), "utf8");
    const file = parseSceneFile(text);
    const modelOf = (name: string) => String(named(file.entities, name).components.find((c) => c.type === "ModelComponent")!.data["model"]);
    const carved = modelOf("Main Valley Cottage Back Wall");
    expect(carved).toMatch(/^models\/edited\/Cottage wall carved/);
    expect(modelOf("Village Outbuilding Back Wall")).toBe("thirdparty/kenney/building-kit/Models/GLB format/wall.glb");
    expect(manifest.assets.map((a) => a.path)).toEqual(expect.arrayContaining([carved, TERRAIN, SCENE]));

    // The web's edits survived the desktop: only the desktop's geometry edit differs from the web's save
    const webRoot = join(INTEROP_DIR, "vj2-valley-web");
    const differences = compareScenes(readFileSync(join(webRoot, SCENE), "utf8"), text, DESKTOP_NORMALIZATIONS).map((d) => withoutIds(d.path));
    expect(differences, "only the desktop's geometry edit differs from the web's save")
      .toEqual(["entities[Main Valley Cottage Back Wall].components[ModelComponent#0].data.model"]);
    expect(parseTerrainFile(readFileSync(join(root, TERRAIN), "utf8")).heights)
      .toEqual(parseTerrainFile(readFileSync(join(webRoot, TERRAIN), "utf8")).heights);
    const players = (file as unknown as { scenario: { players: { id: string }[] } }).scenario.players;
    expect(named(file.entities, "Scouts Lookout").components.find((c) => c.type === "OwnerComponent")!.data["player"]).toBe(players[1]!.id);

    // The web builds the valley (the genre's player and spawn are run by the profile, not the scene builder)
    const engine = createHeadlessEngine();
    const built = buildScene(engine, file);
    expect([...built.unsupported.keys()].sort()).toEqual(["PlayerComponent", "SpawnPointComponent"]);
    built.scene.dispose();
    engine.dispose();

    // Play the scenario: the changed welcome, then the win when the Hero reaches the Waterfall Overlook
    const byId = new Map(file.entities.map((e) => [e.id, { id: e.id, components: e.components, parent: null }]));
    const runtime = ScenarioRuntime.create((file as unknown as Record<string, unknown>)["scenario"], (id) => byId.get(id), () => {})!;
    expect(runtime.skipped).toEqual([]);
    for (let i = 0; i < 4; i++) runtime.update(0.25);
    expect(runtime.message).toBe(WELCOME);
    runtime.onContact(byId.get(named(file.entities, "Waterfall Overlook Trigger").id)!, byId.get(named(file.entities, "Hero").id)!,
      "TRIGGER_ENTER");
    runtime.update(0.25);
    expect(runtime.objectiveLines()).toEqual(["[x] Reach the Waterfall Overlook"]);
    expect(runtime.result).toBe("VICTORY");
  });
});
