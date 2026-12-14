import { readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { buildScene } from "../src/runtime/SceneBuilder";
import { parseSceneFile, type SceneFile } from "../src/scene/types";
import { createHeadlessEngine } from "./support";

const V06_SCENES_DIR = join(__dirname, "..", "..", "assets", "scenes", "v06");

describe("V06 environmental asset Java<->BabylonJS interoperability", () => {
  const sceneFiles = [
    "v06-scene-a-forest-valley.json",
    "v06-scene-b-mountain-waterfall.json",
    "v06-scene-c-residential.json",
    "v06-scene-d-urban.json",
    "v06-scene-e-action-rpg.json",
  ];

  it("shouldLoadAllFiveV06DemoScenesWithValidModelsTransformsAndHierarchy", () => {
    for (const fileName of sceneFiles) {
      const rawJson = readFileSync(join(V06_SCENES_DIR, fileName), "utf8");
      const parsed: SceneFile = parseSceneFile(rawJson);
      const engine = createHeadlessEngine();
      try {
        const built = buildScene(engine, parsed);
        expect(built.pendingModels.length, `${fileName} should queue glTF/GLB models`).toBeGreaterThanOrEqual(10);
        expect(built.unsupported.has("ModelComponent")).toBe(false);
        expect(built.unsupported.has("WaterBodyComponent")).toBe(false);
        expect(built.unsupported.has("WaterfallComponent")).toBe(false);
        expect(built.unsupported.has("TerrainComponent")).toBe(false);

        // Verify every queued model has a normalized path ending in .gltf or .glb
        for (const pending of built.pendingModels) {
          expect(pending.path.toLowerCase()).toMatch(/\.(gltf|glb)$/);
          expect(pending.holder.scaling.x).toBeGreaterThan(0);
        }

        // Verify parent-child hierarchy preserved for modular building scenes
        const parentedInFile = parsed.entities.filter((e) => e.parentId !== null);
        for (const child of parentedInFile) {
          const builtChild = built.game.getById(child.id);
          const builtParent = built.game.getById(child.parentId!);
          expect(builtChild, `${fileName}: child ${child.name}`).toBeDefined();
          expect(builtParent, `${fileName}: parent ${child.parentId}`).toBeDefined();
          expect(builtChild!.node.parent).toBe(builtParent!.node);
        }
      } finally {
        engine.dispose();
      }
    }
  });

  it("shouldPreserveUnknownFutureMetadataAcrossJavaBabylonRoundTrip", () => {
    const rawJson = readFileSync(join(V06_SCENES_DIR, "v06-scene-e-action-rpg.json"), "utf8");
    const parsedObj = JSON.parse(rawJson);
    // Attach an unknown V06+ provenance tag on the first ModelComponent entity
    const firstModelEntity = parsedObj.entities.find((e: { components: { type: string }[] }) =>
      e.components.some((c) => c.type === "ModelComponent")
    );
    expect(firstModelEntity).toBeDefined();
    const modelComp = firstModelEntity.components.find((c: { type: string }) => c.type === "ModelComponent");
    modelComp.data.v06ProvenanceId = "polyhaven-quiver-tree-01";

    const roundTripped = parseSceneFile(JSON.stringify(parsedObj));
    const reserialized = JSON.stringify(roundTripped);
    const reloaded = parseSceneFile(reserialized);

    const reloadedEntity = reloaded.entities.find((e) => e.id === firstModelEntity.id);
    const reloadedModel = reloadedEntity?.components.find((c) => c.type === "ModelComponent");
    expect(reloadedModel?.data.v06ProvenanceId).toBe("polyhaven-quiver-tree-01");
    expect(reloadedModel?.data.model).toBe(modelComp.data.model);
  });
});
