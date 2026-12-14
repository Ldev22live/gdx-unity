package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.project.EditorProject;
import io.github.ldev22live.gdxunity.editor.core.project.GameExportCommand;
import io.github.ldev22live.gdxunity.editor.core.project.GameExporter;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateGallery;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateProject;
import io.github.ldev22live.gdxunity.editor.core.scenario.RulesEditor;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioEditor;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioSetup;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshDraftKeeper;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshPartEditor;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshSaveSession;
import io.github.ldev22live.gdxunity.editor.sculpt.MeshWorkspace;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainSession;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainStrokeCommand;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.desktop.GameComponentSerializers;
import io.github.ldev22live.gdxunity.engine.desktop.GameScripts;
import io.github.ldev22live.gdxunity.engine.desktop.GameSession;
import io.github.ldev22live.gdxunity.engine.render.ColliderGeometry;
import io.github.ldev22live.gdxunity.engine.render.TerrainHeightFields;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;
import io.github.ldev22live.gdxunity.engine.scene.scenario.OwnerComponent;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioRuntime;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioValidator;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainBrush;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainDelta;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainIO;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainStroke;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end V07 Reference Valley (64x64) & First-Run Template Gallery acceptance tests:
 * immutable original sample, Use as Template project creation, 64x64 terrain editing,
 * house geometry Customize (3D Modeling), scenario ownership & rules editing, real Jolt Play/Stop
 * objective completion, save/reopen persistence, and standalone game export.
 */
class V07ReferenceValleyAndGalleryTest {
    private static final File ASSETS = new File("../assets");
    private static final String VALLEY_SCENE = "samples/reference-valley-64-3d.json";
    private static final String VALLEY_TERRAIN = "terrains/ReferenceValley64.terrain";
    private static final String VALLEY_TITLE = "Reference Valley (64x64)";

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    private static EditorState newEditorState() {
        EditorState state = new EditorState();
        GameComponentSerializers.registerAll(state.getSerializer().getRegistry());
        return state;
    }

    @Test
    void shouldExposeFeaturedReferenceValleyInGalleryAndCopyCompleteEditableTemplateWithoutMutatingOriginal(@TempDir Path temp) throws IOException {
        byte[] origSceneBytes = Files.readAllBytes(ASSETS.toPath().resolve(VALLEY_SCENE));
        byte[] origTerrainBytes = Files.readAllBytes(ASSETS.toPath().resolve(VALLEY_TERRAIN));

        List<TemplateGallery.Choice> choices = TemplateGallery.choices(ASSETS);
        // Empty starts are indices 0..2; Reference Valley (64x64) is featured first among templates at index 3
        TemplateGallery.Choice featured = choices.get(3);
        assertEquals(VALLEY_TITLE, featured.title());
        assertEquals(VALLEY_SCENE, featured.scene());
        assertEquals("Action RPG", featured.genre());
        assertEquals(GameMode.MODE_3D, featured.mode());
        assertTrue(featured.canPlaySample());
        assertNotNull(featured.preview(), "Reference Valley must have a live-rendered gallery preview PNG");
        assertTrue(new File(ASSETS, featured.preview()).isFile(), "Preview PNG must exist on disk: " + featured.preview());

        EditorState editor = newEditorState();
        TemplateProject.Result made = TemplateGallery.create(featured, ASSETS, temp.resolve("projects").toFile(),
            "My Valley", editor.getSerializer());
        assertTrue(new File(made.folder(), made.startScene()).isFile());
        assertTrue(new File(made.folder(), VALLEY_TERRAIN).isFile(), "Template copy must carry ReferenceValley64.terrain");
        assertTrue(new File(made.folder(), "licenses/manifest.json").isFile(), "Template copy must carry third-party CC0 manifest");

        // Verify exact 64x64 logical cells (65x65 vertices) + 6 PBR paint layers
        Terrain terrain = TerrainIO.fromJson(Files.readString(made.folder().toPath().resolve(VALLEY_TERRAIN), StandardCharsets.UTF_8));
        assertEquals(65, terrain.getResolutionX(), "64x64 logical cells = 65x65 heightmap vertices");
        assertEquals(65, terrain.getResolutionZ());
        assertTrue(terrain.hasWeights(), "ReferenceValley64 must include 6-layer PBR splat weights");

        // Open template copy and verify landmarks, V05 water/waterfall, scenario validity, and Action RPG 3D mode
        editor.loadSceneFromFile(new File(made.folder(), made.startScene()));
        Scene scene = editor.getActiveScene();
        assertEquals(GameMode.MODE_3D, scene.getGameMode());
        assertEquals("action-rpg", scene.getGameGenre());
        assertEquals(List.of(), ScenarioValidator.validate(scene), "Reference Valley scenario block must validate with 0 problems");
        assertNotNull(scene.findEntityByName("Valley Lake").getComponent(WaterBodyComponent.class));
        assertNotNull(scene.findEntityByName("Valley Cliff Waterfall").getComponent(WaterfallComponent.class));
        assertNotNull(scene.findEntityByName("Main Valley Cottage").getComponent(OwnerComponent.class));

        // Original shipped sample & terrain remain byte-for-byte immutable
        assertArrayEquals(origSceneBytes, Files.readAllBytes(ASSETS.toPath().resolve(VALLEY_SCENE)));
        assertArrayEquals(origTerrainBytes, Files.readAllBytes(ASSETS.toPath().resolve(VALLEY_TERRAIN)));
    }

    @Test
    void shouldShipValleyTerrainThatTerrainIoSavesWithoutDroppingOrChangingAnyField() throws IOException {
        String raw = Files.readString(ASSETS.toPath().resolve(VALLEY_TERRAIN), StandardCharsets.UTF_8);
        Terrain terrain = TerrainIO.fromJson(raw);
        assertTrue(terrain.getMaterialConfig().isDefault(), "The valley uses the V03 default PBR terrain materials");

        JsonValue original = new JsonReader().parse(raw);
        JsonValue resaved = new JsonReader().parse(TerrainIO.toJson(terrain));
        assertEquals(fieldNames(original), fieldNames(resaved), "A desktop save must keep every top-level field of the shipped terrain");
        for (JsonValue field = original.child; field != null; field = field.next) {
            JsonValue saved = resaved.get(field.name);
            if (field.isNumber()) {
                assertEquals(field.asDouble(), saved.asDouble(), 1e-6, field.name);
            } else {
                assertEquals(field.toJson(JsonWriter.OutputType.json), saved.toJson(JsonWriter.OutputType.json), field.name);
            }
        }
    }

    private static List<String> fieldNames(JsonValue object) {
        List<String> names = new ArrayList<>();
        for (JsonValue field = object.child; field != null; field = field.next) {
            names.add(field.name);
        }
        names.sort(null);
        return names;
    }

    @Test
    void shouldSupportTerrainEditHouseCustomizeOwnershipRuleEditPlayObjectiveSaveReopenAndExport(@TempDir Path temp) throws IOException {
        EditorState editor = newEditorState();
        TemplateGallery.Choice featured = TemplateGallery.choices(ASSETS).stream()
            .filter(c -> VALLEY_TITLE.equals(c.title())).findFirst().orElseThrow();
        TemplateProject.Result made = TemplateGallery.create(featured, ASSETS, temp.resolve("projects").toFile(),
            "Edited Valley", editor.getSerializer());
        File projectDir = made.folder();
        File sceneFile = new File(projectDir, made.startScene());
        editor.loadSceneFromFile(sceneFile);
        Scene scene = editor.getActiveScene();

        // 1. Terrain sculpt & paint edit on the copied 64x64 terrain + undo/redo
        TerrainLibrary library = new TerrainLibrary(AssetSource.directory(projectDir));
        TerrainSession terrainSession = new TerrainSession(library);
        Entity ground = scene.findEntityByName("Reference Valley Terrain (64x64)");
        assertNotNull(ground);
        Terrain terrain = terrainSession.getTerrainOf(ground);
        assertNotNull(terrain);
        float beforeHeight = terrain.heightAt(-500f, 300f);
        TerrainBrush brush = terrainSession.getBrush();
        brush.setType(TerrainBrush.Type.RAISE);
        brush.setRadius(240f);
        brush.setStrength(0.8f);
        TerrainStroke raiseStroke = new TerrainStroke(terrain);
        raiseStroke.begin(brush, -500f, 300f);
        raiseStroke.move(-440f, 300f);
        TerrainDelta raiseDelta = raiseStroke.end();
        assertFalse(raiseDelta.isEmpty());
        assertTrue(editor.executeCommand(new TerrainStrokeCommand(library, VALLEY_TERRAIN, terrain, raiseDelta, "Terrain: Raise")));
        float afterRaise = terrain.heightAt(-500f, 300f);
        assertTrue(afterRaise > beforeHeight + 5f, "Raise brush must elevate copied 64x64 terrain");
        assertTrue(editor.undo());
        assertEquals(beforeHeight, terrain.heightAt(-500f, 300f), 1e-2f, "Undo restores terrain height");
        assertTrue(editor.redo());
        assertEquals(afterRaise, terrain.heightAt(-500f, 300f), 1e-2f);

        // Paint Dirt on copied terrain
        brush.setType(TerrainBrush.Type.PAINT);
        brush.setSurface(Surface.DIRT);
        TerrainStroke paintStroke = new TerrainStroke(terrain);
        paintStroke.begin(brush, -500f, 300f);
        paintStroke.move(-460f, 300f);
        TerrainDelta paintDelta = paintStroke.end();
        assertFalse(paintDelta.isEmpty());
        assertTrue(editor.executeCommand(new TerrainStrokeCommand(library, VALLEY_TERRAIN, terrain, paintDelta, "Terrain: Paint Dirt")));

        // 2. House geometry Customize (3D Modeling) via MeshDraftKeeper & MeshSaveSession
        Entity cottageWall = scene.findEntityByName("Main Valley Cottage Back Wall");
        assertNotNull(cottageWall);
        assertNotNull(cottageWall.getComponent(ModelComponent.class));
        MeshDraftKeeper keeper = new MeshDraftKeeper();
        MeshSaveSession meshSession = keeper.session(cottageWall,
            () -> new MeshSaveSession(projectDir.toPath(), new MeshWorkspace(projectDir.toPath(), cottageWall).open(cottageWall)));
        assertTrue(meshSession.drafts().getFirst().apply(MeshPartEditor.Tool.Extrude, MeshPartEditor.Kind.Face, 0, 0.2f, 0, 0),
            "Cottage wall static GLB must be editable in 3D Modeling");
        assertEquals(List.of("Main Valley Cottage Back Wall"), keeper.unsavedParts());
        String savedUniqueModel = meshSession.save(MeshSaveSession.Mode.UNIQUE, "Custom Cottage Wall", editor, false);
        keeper.markSaved(meshSession);
        assertTrue(new File(projectDir, savedUniqueModel).isFile(), "Customized house mesh must save cleanly into project");

        // 3. Scenario ownership & rule editing with undo/redo
        ScenarioEditor scenarioEditor = new ScenarioEditor(editor);
        ScenarioSetup setup = scenarioEditor.current().orElseThrow();
        assertEquals(2, setup.players().size());
        String secondPlayerId = setup.players().get(1).id();
        Entity cottageRoot = scene.findEntityByName("Main Valley Cottage");
        assertTrue(scenarioEditor.assignOwner(List.of(cottageRoot.getId()), secondPlayerId));
        assertEquals(secondPlayerId, cottageRoot.getComponent(OwnerComponent.class).getPlayerId());
        assertTrue(editor.undo());
        assertEquals(setup.players().get(0).id(), cottageRoot.getComponent(OwnerComponent.class).getPlayerId());

        RulesEditor rulesEditor = new RulesEditor(editor);
        assertEquals(2, rulesEditor.rules().size());
        String welcomeId = rulesEditor.rules().get(0).getString("id");
        assertTrue(rulesEditor.setMessage(welcomeId, 0, "Custom Welcome to Reference Valley!", 4f));
        assertEquals(List.of(), ScenarioValidator.validate(scene));

        // 4. Save & reopen persistence
        editor.saveSceneToFile(sceneFile);
        assertTrue(sceneFile.isFile());
        EditorState reopenedEditor = newEditorState();
        reopenedEditor.loadSceneFromFile(sceneFile);
        Scene reopened = reopenedEditor.getActiveScene();
        assertEquals(scene.getAllEntities().size(), reopened.getAllEntities().size());
        assertEquals(savedUniqueModel, reopened.findEntityByName("Main Valley Cottage Back Wall").getComponent(ModelComponent.class).getModelPath());
        assertEquals(List.of(), ScenarioValidator.validate(reopened));

        // 5. Real headless Play with Jolt 3D physics + ScenarioRuntime objective completion
        reopened.setColliderGeometry(new ColliderGeometry(null));
        reopened.setHeightFields(new TerrainHeightFields(new TerrainLibrary(AssetSource.directory(projectDir))));
        List<String> logs = new ArrayList<>();
        GameSession playSession = new GameSession(AssetSource.directory(projectDir), reopened,
            new GameScripts(temp.resolve("no-scripts").toFile(), getClass().getClassLoader()),
            new GameSession.Log() {
                @Override public void info(String m) { logs.add(m); }
                @Override public void error(String m) { logs.add("ERROR " + m); }
            });
        try {
            playSession.setInput(key -> false);
            assertEquals(List.of(), playSession.start(), "Reference Valley must start Play cleanly with 0 errors");
            ScenarioRuntime runtime = playSession.getScenario();
            assertNotNull(runtime);
            assertEquals(List.of(), runtime.getSkipped(), "All Reference Valley scenario rules must be active");

            // Advance 0.7s -> edited welcome rule fires
            for (int i = 0; i < 42; i++) {
                playSession.update(1f / 60f);
            }
            assertEquals("Custom Welcome to Reference Valley!", runtime.getMessage());
            assertFalse(runtime.getObjectives().get(0).complete());

            // Move Hero to Waterfall Overlook Trigger -> completes objective & triggers victory
            Entity hero = reopened.findEntityByName("Hero");
            Entity trigger = reopened.findEntityByName("Waterfall Overlook Trigger");
            playSession.getPhysicsSystem3D().teleportCharacter(hero, trigger.getTransform().getWorldPosition());
            for (int i = 0; i < 15 && runtime.getResult() == null; i++) {
                playSession.update(1f / 60f);
            }
            assertTrue(runtime.getObjectives().get(0).complete(), "Waterfall Overlook objective must complete: " + logs);
            assertEquals(ScenarioRuntime.Result.VICTORY, runtime.getResult());
        } finally {
            playSession.dispose();
        }

        // 6. Standalone Game Export
        Path fakeRuntime = temp.resolve("fake-runtime");
        Files.createDirectories(fakeRuntime.resolve("app"));
        Files.createDirectories(fakeRuntime.resolve("runtime/bin"));
        Files.writeString(fakeRuntime.resolve(GameExporter.EDITOR_LAUNCHER_NAME + ".exe"), "stub", StandardCharsets.UTF_8);
        Files.writeString(fakeRuntime.resolve(GameExporter.LAUNCHER_NAME + ".exe"), "stub", StandardCharsets.UTF_8);
        Files.writeString(fakeRuntime.resolve("runtime/bin/java.dll"), "stub", StandardCharsets.UTF_8);
        Files.writeString(fakeRuntime.resolve("app/engine-desktop-1.0.0.jar"), "stub", StandardCharsets.UTF_8);
        Files.writeString(fakeRuntime.resolve("app/" + GameExporter.LAUNCHER_NAME + ".cfg"), "stub", StandardCharsets.UTF_8);
        Files.writeString(fakeRuntime.resolve("app/" + GameExporter.EDITOR_LAUNCHER_NAME + ".cfg"), "stub", StandardCharsets.UTF_8);
        GameExporter.Result exported = GameExportCommand.run(new EditorProject(projectDir), null,
            fakeRuntime.toFile(), temp.resolve("export-out").toFile());
        assertTrue(new File(exported.folder(), "app/" + GameExporter.GAME_FOLDER + "/" + made.startScene()).isFile());
        assertTrue(new File(exported.folder(), "app/" + GameExporter.GAME_FOLDER + "/" + VALLEY_TERRAIN).isFile());
    }
}
