package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.command.ChangeTransformCommand;
import io.github.ldev22live.gdxunity.editor.core.command.DeleteEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.command.ModifyComponentPropertyCommand;
import io.github.ldev22live.gdxunity.editor.core.file.EditorDialogService;
import io.github.ldev22live.gdxunity.editor.core.file.SceneFileController;
import io.github.ldev22live.gdxunity.editor.core.gizmo.TransformSnapshot;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateGallery;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateProject;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectManifest;
import io.github.ldev22live.gdxunity.editor.core.scenario.RulesEditor;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioEditor;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioSetup;
import io.github.ldev22live.gdxunity.editor.terrain.LevelSession;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainSession;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainStrokeCommand;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.desktop.GameComponentSerializers;
import io.github.ldev22live.gdxunity.engine.render.ColliderGeometry;
import io.github.ldev22live.gdxunity.engine.render.TerrainHeightFields;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.scenario.OwnerComponent;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioValidator;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainBrush;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainDelta;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainStroke;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V10: the editor workflow from a new project to Play on the Reference Valley, through the operations the Studio shell calls and the
 * shared-contract save (TD-106): new project from the valley template, terrain sculpt and paint, a model placed from the asset drawer,
 * move, rotate, a property edit, delete, a new player, ownership and a rule, save, close, reopen, every change checked, then Play on the
 * reopened scene. A second test covers the failure paths: a missing and an invalid scene are refused and the open world stays.
 *
 * <p>What a person must see or click is not checked here; that is the V10 human checklist.
 */
class V10EditorWorkflowTest {
    /** Tests run in the module folder; the shipped assets are one level up. */
    private static final File ASSETS = new File("../assets");
    private static final String VALLEY_TITLE = "Reference Valley (64x64)";
    private static final String VALLEY_TERRAIN = "terrains/ReferenceValley64.terrain";
    /** Where the terrain is raised and painted, in the valley's local units (the western meadow). */
    private static final float EDIT_X = -500f;
    private static final float EDIT_Z = 300f;
    /** Where the model from the asset drawer is placed, on the ground. */
    private static final float PLACE_X = -300f;
    private static final float PLACE_Z = 500f;
    private static final float FRAME = 1f / 60f;

    @TempDir
    Path temp;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    private static EditorState newEditor() {
        EditorState state = new EditorState();
        GameComponentSerializers.registerAll(state.getSerializer().getRegistry());
        return state;
    }

    @Test
    void shouldCarryEveryEditFromANewValleyProjectThroughSaveReopenAndPlay() throws IOException {
        // 1-4. New project from the Reference Valley template, opened in the editor
        EditorState editor = newEditor();
        TemplateGallery.Choice valley = TemplateGallery.choices(ASSETS).stream().filter(c -> VALLEY_TITLE.equals(c.title())).findFirst()
            .orElseThrow();
        TemplateProject.Result made = TemplateGallery.create(valley, ASSETS, temp.resolve("projects").toFile(), "V10 Valley",
            editor.getSerializer());
        File root = made.folder();
        File sceneFile = new File(root, made.startScene());
        RecordingDialogs dialogs = new RecordingDialogs();
        SceneFileController files = new SceneFileController(editor, dialogs, root);
        assertTrue(files.openFile(sceneFile), editor.getStatusMessage());
        Scene scene = editor.getActiveScene();
        int entitiesAtStart = scene.getAllEntities().size();

        // 5. Terrain: raise and paint the meadow (each stroke is one undo step and writes the .terrain file)
        TerrainLibrary terrains = new TerrainLibrary(AssetSource.directory(root));
        TerrainSession terrainSession = new TerrainSession(terrains);
        Terrain terrain = terrainSession.getTerrainOf(scene.findEntityByName("Reference Valley Terrain (64x64)"));
        assertNotNull(terrain, "the valley's ground is found");
        float heightBefore = terrain.heightAt(EDIT_X, EDIT_Z);
        TerrainBrush brush = terrainSession.getBrush();
        brush.setType(TerrainBrush.Type.RAISE);
        brush.setRadius(240f);
        brush.setStrength(0.8f);
        assertTrue(editor.executeCommand(new TerrainStrokeCommand(terrains, VALLEY_TERRAIN, terrain, stroke(terrain, brush), "Terrain: Raise")));
        brush.setType(TerrainBrush.Type.PAINT);
        brush.setSurface(Surface.DIRT);
        assertTrue(editor.executeCommand(new TerrainStrokeCommand(terrains, VALLEY_TERRAIN, terrain, stroke(terrain, brush), "Terrain: Paint")));
        float heightAfter = terrain.heightAt(EDIT_X, EDIT_Z);
        assertTrue(heightAfter > heightBefore + 5f, "the raise brush lifts the meadow: " + heightBefore + " -> " + heightAfter);
        float[] editedHeights = terrain.copyHeights();

        // 6. Objects: place a model from the asset drawer (its Place in Scene action), then move, rotate and delete
        String benchModel = scene.findEntityByName("Village Bench").getComponent(ModelComponent.class).getModelPath();
        LevelSession level = new LevelSession(editor, terrainSession, root);
        Entity placed = level.placeModelOnGround(benchModel, PLACE_X, PLACE_Z, 0f);
        assertNotNull(placed, editor.getStatusMessage());
        UUID placedId = placed.getId();
        assertEquals(terrain.heightAt(PLACE_X, PLACE_Z), placed.getTransform().getWorldPosition().y, 0.5f, "placed on the ground");
        assertEquals(placed, editor.getSelectedEntity(), "the placed model is selected");

        Entity bridge = scene.findEntityByName("Lakeside Wooden Bridge");
        UUID bridgeId = bridge.getId();
        Vector3 bridgeTarget = bridge.getTransform().getLocalPosition().cpy().add(120f, 0f, -40f);
        Quaternion bridgeTurn = new Quaternion(Vector3.Y, 35f);
        transform(editor, bridge, t -> {
            bridge.getTransform().setLocalPosition(bridgeTarget.x, bridgeTarget.y, bridgeTarget.z);
            bridge.getTransform().setLocalRotation(bridgeTurn);
        }, "Move and Rotate Bridge");
        assertEquals(bridgeTarget.x, bridge.getTransform().getLocalPosition().x, 1e-3f);

        UUID fernId = scene.findEntityByName("Overlook Fern").getId();
        assertTrue(editor.executeCommand(new DeleteEntityCommand(editor, fernId)));
        assertNull(scene.findEntityById(fernId), "the fern is deleted");

        // 7. Properties: change the lake's opacity through the inspector's command
        WaterBodyComponent lake = scene.findEntityByName("Valley Lake").getComponent(WaterBodyComponent.class);
        float opacityBefore = lake.getOpacity();
        float opacityAfter = opacityBefore > 0.5f ? 0.42f : 0.73f;
        assertTrue(editor.executeCommand(new ModifyComponentPropertyCommand<>(editor, scene.findEntityByName("Valley Lake").getId(), lake,
            opacityBefore, opacityAfter, lake::setOpacity, "Lake Opacity")));
        assertEquals(opacityAfter, lake.getOpacity(), 1e-6f);

        // 9. Players and Rules: add a third player, give it the outbuilding, change the welcome message
        ScenarioEditor scenario = new ScenarioEditor(editor);
        assertTrue(scenario.addPlayer(), editor.getStatusMessage());
        ScenarioSetup setup = scenario.current().orElseThrow();
        assertEquals(3, setup.players().size());
        String newPlayer = setup.players().get(2).id();
        Entity outbuilding = scene.findEntityByName("Village Outbuilding");
        assertTrue(scenario.assignOwner(List.of(outbuilding.getId()), newPlayer), editor.getStatusMessage());
        RulesEditor rules = new RulesEditor(editor);
        String welcome = rules.rules().get(0).getString("id");
        assertTrue(rules.setMessage(welcome, 0, "V10: the valley remembers", 3f));
        assertEquals(List.of(), ScenarioValidator.validate(scene), "the edited scenario is valid");

        // Undo and redo the whole sequence once: the history is intact before saving
        int steps = editor.getCommandHistory().getUndoCount();
        for (int i = 0; i < steps; i++) {
            assertTrue(editor.undo(), "undo step " + (i + 1) + " of " + steps);
        }
        assertEquals(heightBefore, terrain.heightAt(EDIT_X, EDIT_Z), 1e-2f, "undo restores the terrain");
        assertEquals(entitiesAtStart, scene.getAllEntities().size(), "undo removes the placed model and restores the fern");
        for (int i = 0; i < steps; i++) {
            assertTrue(editor.redo(), "redo step " + (i + 1) + " of " + steps);
        }
        assertArrayEquals(editedHeights, terrain.copyHeights(), "redo puts every terrain edit back");

        // 10. Save: the project is offered a manifest once and saved as a revision of the shared contract
        assertTrue(files.isDirty(), "the edits mark the scene unsaved");
        assertTrue(files.save(), editor.getStatusMessage());
        assertFalse(files.isDirty(), "saved");
        assertEquals(1, dialogs.confirmations, "the manifest is offered once");
        assertEquals(List.of(), dialogs.errors, "the save reports no failure");
        assertTrue(Files.isRegularFile(root.toPath().resolve(ProjectManifest.FILE_NAME)), "the project now has a manifest");
        String savedText = Files.readString(sceneFile.toPath());

        // 11-12. Close and reopen in a new editor: every change is there, and nothing else changed
        EditorState reopened = newEditor();
        SceneFileController reopenedFiles = new SceneFileController(reopened, new RecordingDialogs(), root);
        assertTrue(reopenedFiles.openFile(sceneFile), reopened.getStatusMessage());
        Scene back = reopened.getActiveScene();
        assertEquals(entitiesAtStart, back.getAllEntities().size(), "one model added and one fern deleted");
        Entity placedBack = back.findEntityById(placedId);
        assertNotNull(placedBack, "the placed model survives");
        assertEquals(benchModel, placedBack.getComponent(ModelComponent.class).getModelPath());
        assertNull(back.findEntityById(fernId), "the deleted fern stays deleted");
        Entity bridgeBack = back.findEntityById(bridgeId);
        assertEquals(bridgeTarget.x, bridgeBack.getTransform().getLocalPosition().x, 1e-3f, "the move survives");
        assertEquals(bridgeTarget.z, bridgeBack.getTransform().getLocalPosition().z, 1e-3f, "the move survives");
        assertEquals(35f, bridgeBack.getTransform().getLocalRotation().getYaw(), 0.01f, "the rotation survives");
        assertEquals(opacityAfter, back.findEntityByName("Valley Lake").getComponent(WaterBodyComponent.class).getOpacity(), 1e-6f,
            "the property edit survives");
        ScenarioSetup setupBack = new ScenarioEditor(reopened).current().orElseThrow();
        assertEquals(3, setupBack.players().size(), "the new player survives");
        assertEquals(newPlayer, back.findEntityByName("Village Outbuilding").getComponent(OwnerComponent.class).getPlayerId(),
            "the ownership survives");
        RulesEditor rulesBack = new RulesEditor(reopened);
        assertEquals("V10: the valley remembers", rulesBack.rules().get(0).get("then").get(0).getString("text"),
            "the rule message survives");
        Terrain terrainBack = new TerrainLibrary(AssetSource.directory(root)).get(VALLEY_TERRAIN);
        assertArrayEquals(editedHeights, terrainBack.copyHeights(), "the sculpted terrain survives");
        assertEquals(heightAfter, terrainBack.heightAt(EDIT_X, EDIT_Z), 1e-3f);
        assertEquals(savedText, reopened.getSerializer().toJson(back), "the reopened scene saves to the same text");
        assertTrue(reopenedFiles.getBaseRevision() != null, "the reopened scene is under the shared contract");

        // 13-14. Play the reopened scene: the runtime holds the saved edits and stands on the saved ground
        back.setHeightFields(new TerrainHeightFields(new TerrainLibrary(AssetSource.directory(root))));
        back.setColliderGeometry(new ColliderGeometry(null));
        String authored = reopened.getSerializer().toJson(back);
        PlayModeController play = new PlayModeController(reopened);
        reopened.setPlayModeController(play);
        play.getProfileStep().setInput(key -> false);
        assertTrue(play.play(), reopened.getStatusMessage());
        try {
            Scene runtime = play.getRuntimeScene();
            assertNotNull(runtime.findEntityById(placedId), "Play has the placed model");
            assertNull(runtime.findEntityById(fernId), "Play has no deleted fern");
            assertEquals(bridgeTarget.x, runtime.findEntityById(bridgeId).getTransform().getLocalPosition().x, 1e-3f, "Play has the move");
            assertEquals(newPlayer, runtime.findEntityByName("Village Outbuilding").getComponent(OwnerComponent.class).getPlayerId());
            for (int i = 0; i < 60; i++) {
                play.update(FRAME);
            }
            assertEquals(List.of(), play.getScenarioStep().getRuntime().getSkipped(), "every rule is active in Play");
            assertEquals("V10: the valley remembers", play.getScenarioStep().getRuntime().getMessage(), "Play shows the saved message");
            Entity hero = runtime.findEntityByName("Hero");
            Vector3 heroAt = hero.getTransform().getWorldPosition();
            assertTrue(heroAt.y > terrain.heightAt(heroAt.x, heroAt.z) - 1f, "the hero stands on the saved ground, not below it");
        } finally {
            play.stop();
        }
        assertEquals(authored, reopened.getSerializer().toJson(reopened.getActiveScene()), "Stop returns the saved scene unchanged");
    }

    @Test
    void shouldRefuseMissingAndInvalidScenesAndKeepTheOpenWorld() throws IOException {
        EditorState editor = newEditor();
        TemplateGallery.Choice valley = TemplateGallery.choices(ASSETS).stream().filter(c -> VALLEY_TITLE.equals(c.title())).findFirst()
            .orElseThrow();
        TemplateProject.Result made = TemplateGallery.create(valley, ASSETS, temp.resolve("projects").toFile(), "V10 Errors",
            editor.getSerializer());
        File root = made.folder();
        File sceneFile = new File(root, made.startScene());
        RecordingDialogs dialogs = new RecordingDialogs();
        SceneFileController files = new SceneFileController(editor, dialogs, root);
        assertTrue(files.openFile(sceneFile), editor.getStatusMessage());

        File broken = new File(root, "scenes/broken.json");
        Files.createDirectories(broken.getParentFile().toPath());
        Files.writeString(broken.toPath(), "{ \"entities\": [ {");
        assertFalse(files.openFile(new File(root, "scenes/missing.json")), "a missing scene is refused");
        assertFalse(files.openFile(broken), "an invalid scene is refused");

        assertEquals(2, dialogs.errors.size(), "each failure is shown to the user: " + dialogs.errors);
        assertTrue(dialogs.errors.get(0).contains("missing.json"), dialogs.errors.get(0));
        assertTrue(dialogs.errors.get(1).contains("broken.json"), dialogs.errors.get(1));
        assertEquals(sceneFile, files.getCurrentFile(), "the open world is still the current file");
        assertNotNull(editor.getActiveScene().findEntityByName("Hero"), "the open world is still loaded");
    }

    private static TerrainDelta stroke(Terrain terrain, TerrainBrush brush) {
        TerrainStroke stroke = new TerrainStroke(terrain);
        stroke.begin(brush, EDIT_X, EDIT_Z);
        stroke.move(EDIT_X + 60f, EDIT_Z);
        TerrainDelta delta = stroke.end();
        assertFalse(delta.isEmpty(), "the stroke changed the ground");
        return delta;
    }

    /** One gizmo drag's worth of change: the edit, then one transform command from the snapshot before to the one after (TD-018). */
    private static void transform(EditorState editor, Entity entity, java.util.function.Consumer<Entity> edit, String description) {
        TransformSnapshot before = TransformSnapshot.capture(entity.getTransform());
        edit.accept(entity);
        TransformSnapshot after = TransformSnapshot.capture(entity.getTransform());
        assertTrue(editor.executeCommand(new ChangeTransformCommand(editor, entity.getId(), before, after, description)));
    }

    /** Answers yes to the manifest offer and records errors instead of showing them; never asks for a file. */
    private static final class RecordingDialogs implements EditorDialogService {
        private final List<String> errors = new ArrayList<>();
        private int confirmations;

        @Override
        public Optional<File> chooseOpenFile(String title, File initialDirectory, String filterDescription, String extension) {
            throw new AssertionError("no open dialog in the workflow: " + title);
        }

        @Override
        public Optional<File> chooseSaveFile(String title, File suggestedFile, String filterDescription, String extension) {
            throw new AssertionError("no save dialog in the workflow: " + title);
        }

        @Override
        public UnsavedChangesChoice askUnsavedChanges(String documentName) {
            throw new AssertionError("no unsaved-changes question in the workflow: " + documentName);
        }

        @Override
        public void showError(String title, String message) {
            errors.add(title + ": " + message);
        }

        @Override
        public boolean confirm(String title, String message) {
            confirmations++;
            return true;
        }
    }
}
