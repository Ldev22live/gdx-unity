package io.github.ldev22live.gdxunity.editor.core.environment;

import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.EditorTestHelper;
import io.github.ldev22live.gdxunity.editor.core.action.DefaultEditorActions;
import io.github.ldev22live.gdxunity.editor.core.action.EditorActionRegistry;
import io.github.ldev22live.gdxunity.editor.core.command.ChangeTransformCommand;
import io.github.ldev22live.gdxunity.editor.core.command.DeleteEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.command.ModifyComponentPropertyCommand;
import io.github.ldev22live.gdxunity.editor.core.component.ComponentCatalog;
import io.github.ldev22live.gdxunity.editor.core.gizmo.TransformSnapshot;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterPreset;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.serialization.WaterBodyComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.environment.serialization.WaterfallComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.Collider3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.RigidBody3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Persistent V05 editor workflow tests: water/waterfall creation, preset reset, undo/redo, catalog, and physics boundary. */
class V05WaterEditorWorkflowTest {

    @BeforeAll
    static void init() {
        EditorTestHelper.initNatives();
    }

    @Test
    void shouldCreateCustomizeResetAndUndoRedoWaterAndWaterfallWithoutAddingPhysicsColliders() {
        EditorState state = new EditorState();
        Scene scene = state.getActiveScene();

        assertTrue(state.executeCommand(EnvironmentPresets.addWater(state, new Vector3(100f, 30f, -50f), WaterPreset.RIVER)));
        assertEquals(1, EnvironmentPresets.findWaterEntities(scene).size());
        Entity waterEntity = EnvironmentPresets.findWaterEntities(scene).get(0);
        WaterBodyComponent water = waterEntity.getComponent(WaterBodyComponent.class);
        assertEquals(WaterPreset.RIVER, WaterPreset.matching(water).orElseThrow());
        assertNull(waterEntity.getComponent(RigidBody3DComponent.class), "water must never create rigid bodies");
        assertTrue(waterEntity.getComponents(Collider3DComponent.class).isEmpty(), "water must never become solid terrain");

        // Customize then reset back to RIVER in one undo step
        water.setFoamIntensity(1.9f);
        assertTrue(WaterPreset.matching(water).isEmpty());
        assertTrue(state.executeCommand(EnvironmentPresets.resetWaterPreset(state, waterEntity)));
        assertEquals(WaterPreset.RIVER, WaterPreset.matching(water).orElseThrow());

        // Undo reset restores custom foam; redo reapplies RIVER
        assertTrue(state.undo());
        assertEquals(1.9f, water.getFoamIntensity(), 1e-4f);
        assertTrue(state.redo());
        assertEquals(WaterPreset.RIVER, WaterPreset.matching(water).orElseThrow());

        // Create and delete bounded waterfall with undo/redo, ensuring zero collision components
        assertTrue(state.executeCommand(EnvironmentPresets.addWaterfall(state, new Vector3(0f, 120f, 0f))));
        assertEquals(1, EnvironmentPresets.findWaterfallEntities(scene).size());
        Entity wfEntity = EnvironmentPresets.findWaterfallEntities(scene).get(0);
        assertNotNull(wfEntity.getComponent(WaterfallComponent.class));
        assertTrue(wfEntity.getComponents(Collider3DComponent.class).isEmpty(), "waterfalls are visual-only");

        assertTrue(state.executeCommand(new DeleteEntityCommand(state, wfEntity.getId())));
        assertEquals(0, EnvironmentPresets.findWaterfallEntities(scene).size());
        assertTrue(state.undo());
        assertEquals(1, EnvironmentPresets.findWaterfallEntities(scene).size());
    }

    @Test
    void shouldExposeWaterBodyAndWaterfallInComponentCatalog() {
        ComponentCatalog catalog = ComponentCatalog.createDefault();
        assertTrue(catalog.search("water").stream().anyMatch(e -> e.displayName().equals("Water Body")));
        assertTrue(catalog.search("water").stream().anyMatch(e -> e.displayName().equals("Waterfall")));
    }

    @Test
    void shouldCreateViaCreateMenuTransformResizeDuplicateAndUndoRedoWaterAndWaterfall() {
        ComponentSerializerRegistry reg = new ComponentSerializerRegistry();
        reg.register(new WaterBodyComponentSerializer());
        reg.register(new WaterfallComponentSerializer());
        EditorState state = new EditorState(new SceneSerializer(reg));
        Scene scene = state.getActiveScene();
        EditorActionRegistry actions = new EditorActionRegistry();
        DefaultEditorActions.registerDefaults(actions, state);
        DefaultEditorActions.registerCreate3DActions(actions, state, () -> new Vector3(120f, 45f, -80f));

        // Create Water Body via Create menu
        assertTrue(actions.find(DefaultEditorActions.CREATE_WATER_BODY).isPresent());
        assertTrue(actions.find(DefaultEditorActions.CREATE_WATERFALL).isPresent());
        assertTrue(actions.execute(DefaultEditorActions.CREATE_WATER_BODY));
        assertEquals(1, EnvironmentPresets.findWaterEntities(scene).size());
        Entity waterEntity = EnvironmentPresets.findWaterEntities(scene).get(0);
        WaterBodyComponent water = waterEntity.getComponent(WaterBodyComponent.class);

        // Resize and adjust elevation via undoable commands
        WaterBodyComponent resized = water.copy();
        resized.setSize(2800f, 1900f);
        WaterPreset.MURKY_POND.applyTo(resized);
        assertTrue(state.executeCommand(new ModifyComponentPropertyCommand<>(
            state, waterEntity.getId(), water, water.copy(), resized, water::set, "Resize Water")));

        TransformSnapshot beforeT = TransformSnapshot.capture(waterEntity.getTransform());
        waterEntity.getTransform().setLocalPosition(120f, 95f, -80f);
        TransformSnapshot afterT = TransformSnapshot.capture(waterEntity.getTransform());
        waterEntity.getTransform().setLocalPosition(120f, 45f, -80f);
        assertTrue(state.executeCommand(new ChangeTransformCommand(state, waterEntity.getId(), beforeT, afterT, "Raise Water")));
        assertEquals(95f, waterEntity.getTransform().getLocalPosition().y, 1e-3f);

        // Duplicate selected water body and verify properties are cloned independently
        state.setSelectedEntityId(waterEntity.getId());
        Entity dupWater = state.duplicateSelectedEntity();
        assertNotNull(dupWater);
        assertEquals(2, EnvironmentPresets.findWaterEntities(scene).size());
        assertNotEquals(waterEntity.getId(), dupWater.getId());
        assertEquals(2800f, dupWater.getComponent(WaterBodyComponent.class).getWidth(), 1e-3f);
        assertEquals(WaterPreset.MURKY_POND, WaterPreset.matching(dupWater.getComponent(WaterBodyComponent.class)).orElseThrow());

        // Undo duplicate & elevation, then redo
        assertTrue(state.undo());
        assertEquals(1, EnvironmentPresets.findWaterEntities(scene).size());
        assertTrue(state.undo());
        assertEquals(45f, waterEntity.getTransform().getLocalPosition().y, 1e-3f);
        assertTrue(state.redo());
        assertEquals(95f, waterEntity.getTransform().getLocalPosition().y, 1e-3f);

        // Create and duplicate Waterfall via Create menu
        assertTrue(actions.execute(DefaultEditorActions.CREATE_WATERFALL));
        assertEquals(1, EnvironmentPresets.findWaterfallEntities(scene).size());
        Entity wf = EnvironmentPresets.findWaterfallEntities(scene).get(0);
        state.setSelectedEntityId(wf.getId());
        assertNotNull(state.duplicateSelectedEntity());
        assertEquals(2, EnvironmentPresets.findWaterfallEntities(scene).size());
        assertTrue(state.undo());
        assertEquals(1, EnvironmentPresets.findWaterfallEntities(scene).size());
    }
}
