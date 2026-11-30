package io.github.ldev22live.gdxunity.editor.core.gizmo;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.collision.Ray;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.EditorTestHelper;
import io.github.ldev22live.gdxunity.editor.core.ToolMode;
import io.github.ldev22live.gdxunity.editor.core.ViewportMode;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.editor.core.viewport.OrthographicViewCamera;
import io.github.ldev22live.gdxunity.editor.core.viewport.OrthographicViewInteraction;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewKind;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportFocus;
import io.github.ldev22live.gdxunity.editor.core.viewport.WorldBounds;
import io.github.ldev22live.gdxunity.engine.render.components.MeshPrimitiveComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Milestone V02 (V02-001, V02-002, V02-003, V02-007): real-input headless regression tests for isometric camera
 * navigation, independent grid/snapping toggles, gizmo drags with snapping and inspector sync, Play/Stop preservation,
 * and saved scene geometry assertions.
 */
class TransformSnapAndV02FlowTest {

    @TempDir
    Path temp;

    @BeforeAll
    static void init() {
        EditorTestHelper.initNatives();
    }

    private static EditorState newState() {
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        SceneSerializer serializer = new SceneSerializer(registry);
        return new EditorState(serializer);
    }

    @Test
    void shouldValidateSnapIncrementsAndKeepGridAndSnapIndependentAcrossToolSwitches() {
        EditorState state = newState();
        TransformSnapSettings snap = state.getSnapSettings();

        assertTrue(state.isGridVisible(), "grid starts visible");
        assertFalse(snap.isEnabled(), "snapping starts off by default");

        // Toggling grid must not alter snapping
        assertFalse(state.toggleGridVisible());
        assertFalse(state.isGridVisible());
        assertFalse(snap.isEnabled());

        // Enabling snapping must not alter grid visibility
        assertTrue(snap.toggle());
        assertTrue(snap.isEnabled());
        assertFalse(state.isGridVisible());

        // Switching tool modes must preserve both independent flags
        state.setToolMode(ToolMode.MOVE);
        state.setToolMode(ToolMode.ROTATE);
        state.setToolMode(ToolMode.SCALE);
        state.setToolMode(ToolMode.SELECT);
        assertFalse(state.isGridVisible());
        assertTrue(snap.isEnabled());

        // Invalid increments fail loudly
        assertThrows(IllegalArgumentException.class, () -> snap.setTranslationStep(0f));
        assertThrows(IllegalArgumentException.class, () -> snap.setRotationStepDegrees(-15f));
        assertThrows(IllegalArgumentException.class, () -> snap.setScaleStep(Float.NaN));
    }

    @Test
    void shouldZoomAroundHoveredPointerPanTurnAndFrameWorldAndSelectionInIsometricView() {
        EditorState state = newState();
        Scene scene = new Scene("Iso Nav");
        Entity box = scene.createEntity("Tower");
        box.getTransform().setLocalPosition(200f, 30f, -150f);
        box.addComponent(new MeshPrimitiveComponent(MeshPrimitiveComponent.Shape.BOX, 40f, 60f, 40f));
        state.setActiveScene(scene);

        OrthographicViewCamera camera = new OrthographicViewCamera(ViewKind.ISOMETRIC);
        camera.resize(1280, 720);
        GizmoInteractionController gizmo = new GizmoInteractionController(state);
        OrthographicViewInteraction interaction = new OrthographicViewInteraction(state, camera, gizmo);

        // Fit World frames all boxes cleanly
        List<BoundingBox> worldBoxes = WorldBounds.boxes(scene, path -> null);
        assertFalse(worldBoxes.isEmpty());
        camera.frame(worldBoxes);
        Vector3 fittedFocus = camera.getFocus();
        assertEquals(200f, fittedFocus.x, 1f);
        assertEquals(30f, fittedFocus.y, 1f);
        assertEquals(-150f, fittedFocus.z, 1f);

        // Hover at an off-center point and scroll WITHOUT clicking first: point under cursor must stay anchored
        float hoverX = 960f;
        float hoverY = 520f;
        interaction.hovered(hoverX, hoverY, 1280f, 720f);
        Vector3 worldBeforeZoom = camera.worldPointAt(hoverX, hoverY);
        float zoomBefore = camera.getZoom();
        assertTrue(interaction.scrolled(-1f));
        assertTrue(camera.getZoom() < zoomBefore, "scrolling up zooms in");
        Vector3 worldAfterZoom = camera.worldPointAt(hoverX, hoverY);
        assertEquals(worldBeforeZoom.x, worldAfterZoom.x, 0.25f, "hovered world X stays under cursor");
        assertEquals(worldBeforeZoom.y, worldAfterZoom.y, 0.25f, "hovered world Y stays under cursor");
        assertEquals(worldBeforeZoom.z, worldAfterZoom.z, 0.25f, "hovered world Z stays under cursor");

        // Pan via middle-mouse drag moves focus smoothly
        Vector3 beforePan = camera.getFocus();
        assertTrue(interaction.touchDown(640f, 360f, 1280f, 720f, Input.Buttons.MIDDLE, 0));
        assertTrue(interaction.touchDragged(740f, 410f, 1280f, 720f));
        assertTrue(interaction.touchUp(Input.Buttons.MIDDLE));
        assertTrue(beforePan.dst(camera.getFocus()) > 1f, "middle drag pans camera focus");

        // Quarter-turn rotates view direction while keeping focus fixed
        Vector3 dir0 = camera.getDirection();
        Vector3 focusBeforeTurn = camera.getFocus();
        camera.turn(1);
        assertEquals(1, camera.getQuarterTurns());
        assertEquals(focusBeforeTurn, camera.getFocus());
        assertNotEquals(dir0, camera.getDirection());

        // Fit Selection frames entity center and radius
        camera.frame(ViewportFocus.focusCenter(box), ViewportFocus.boundingRadius(box));
        assertEquals(200f, camera.getFocus().x, 1f);
        assertEquals(30f, camera.getFocus().y, 1f);
        assertEquals(-150f, camera.getFocus().z, 1f);

        // Top (Y_AXIS) mode remains supported
        camera.setKind(ViewKind.Y_AXIS);
        assertEquals(ViewKind.Y_AXIS, camera.getKind());
        camera.frame(worldBoxes);
        assertEquals(200f, camera.getFocus().x, 1f);
    }

    @Test
    void shouldSnapMoveRotateScaleGizmosSynchronizeInspectorAndCommitOneUndoPerGesture() {
        EditorState state = newState();
        Scene scene = new Scene("Snap Gizmo");
        Entity actor = scene.createEntity("Hero");
        actor.getTransform().setLocalPosition(3f, 5f, 7f);
        state.setActiveScene(scene);
        state.setSelectedEntity(actor);

        List<Vector3> inspectorPositions = new ArrayList<>();
        state.addListener(new EditorState.Listener() {
            @Override
            public void onEntityTransformModified(Entity entity) {
                inspectorPositions.add(entity.getTransform().getLocalPosition());
            }
        });

        TransformSnapSettings snap = state.getSnapSettings();
        snap.setEnabled(true);
        snap.setTranslationStep(10f);
        snap.setRotationStepDegrees(15f);
        snap.setScaleStep(0.25f);

        GizmoInteractionController gizmo = new GizmoInteractionController(state);

        // 1. Snapped 3D MOVE along X: drag +23 -> world X = 26 -> snaps to 30, unmoved Y/Z stay exact (5, 7)
        state.setToolMode(ToolMode.MOVE);
        Ray startRay = new Ray(new Vector3(3f, 5f, 107f), new Vector3(0f, 0f, -1f));
        Ray moveRay1 = new Ray(new Vector3(14f, 5f, 107f), new Vector3(0f, 0f, -1f));
        Ray moveRay2 = new Ray(new Vector3(26f, 5f, 107f), new Vector3(0f, 0f, -1f));
        assertTrue(gizmo.startDrag3D(GizmoHandle.MOVE_X, startRay));
        gizmo.updateDrag3D(moveRay1, 1f);
        gizmo.updateDrag3D(moveRay2, 1f);
        gizmo.endDrag();

        assertEquals(30f, actor.getTransform().getLocalPosition().x, 0.001f);
        assertEquals(5f, actor.getTransform().getLocalPosition().y, 0.001f);
        assertEquals(7f, actor.getTransform().getLocalPosition().z, 0.001f);
        assertTrue(inspectorPositions.size() >= 2, "inspector notified live during drag");
        assertEquals(1, state.getCommandHistory().getUndoCount(), "exactly one undo command for the move gesture");

        // 2. Snapped 2D ROTATE_Z: ~22 deg drag snaps to 15 deg
        state.setToolMode(ToolMode.ROTATE);
        assertTrue(gizmo.startDrag(GizmoHandle.ROTATE_Z, new Vector2(80f, 5f)));
        double rad22 = Math.toRadians(22.0);
        gizmo.updateDrag(new Vector2(30f + (float) Math.cos(rad22) * 50f, 5f + (float) Math.sin(rad22) * 50f), 1f);
        gizmo.endDrag();
        Quaternion rot = actor.getTransform().getLocalRotation();
        assertEquals(15f, rot.getAngleAround(Vector3.Z), 0.1f);
        assertEquals(2, state.getCommandHistory().getUndoCount(), "exactly one undo command for the rotate gesture");

        // 3. Snapped 2D SCALE_X: drag +20 on axisLen 60 -> 1.333 -> snaps to 1.25
        state.setToolMode(ToolMode.SCALE);
        assertTrue(gizmo.startDrag(GizmoHandle.SCALE_X, new Vector2(90f, 5f)));
        gizmo.updateDrag(new Vector2(110f, 5f), 1f);
        gizmo.endDrag();
        assertEquals(1.25f, actor.getTransform().getLocalScale().x, 0.001f);
        assertEquals(1.0f, actor.getTransform().getLocalScale().y, 0.001f);
        assertEquals(3, state.getCommandHistory().getUndoCount(), "exactly one undo command for the scale gesture");

        // Undo all 3 gestures cleanly restores original transform
        assertTrue(state.undo());
        assertEquals(1.0f, actor.getTransform().getLocalScale().x, 0.001f);
        assertTrue(state.undo());
        assertEquals(0f, actor.getTransform().getLocalRotation().getAngleAround(Vector3.Z), 0.1f);
        assertTrue(state.undo());
        assertEquals(3f, actor.getTransform().getLocalPosition().x, 0.001f);

        // Redo restores snapped move
        assertTrue(state.redo());
        assertEquals(30f, actor.getTransform().getLocalPosition().x, 0.001f);
    }

    @Test
    void shouldPreserveCameraSelectionUndoAcrossPlayStopAndPersistTransformedGeometry() throws IOException {
        EditorState state = newState();
        Scene scene = new Scene("Persistence");
        Entity crate = scene.createEntity("Crate");
        crate.getTransform().setLocalPosition(10f, 0f, 20f);
        state.setActiveScene(scene);
        state.setViewportMode(ViewportMode.VIEW_3D);
        UUID crateId = crate.getId();
        state.setSelectedEntity(crate);

        // Move crate via gizmo (1 undo entry)
        GizmoInteractionController gizmo = new GizmoInteractionController(state);
        state.setToolMode(ToolMode.MOVE);
        state.getSnapSettings().setEnabled(true);
        state.getSnapSettings().setTranslationStep(10f);
        assertTrue(gizmo.startDrag3D(GizmoHandle.MOVE_PLANE_XZ, new Ray(new Vector3(10f, 100f, 20f), new Vector3(0f, -1f, 0f))));
        gizmo.updateDrag3D(new Ray(new Vector3(44f, 100f, 67f), new Vector3(0f, -1f, 0f)), 1f);
        gizmo.endDrag();
        assertEquals(new Vector3(40f, 0f, 70f), crate.getTransform().getLocalPosition());
        assertEquals(1, state.getCommandHistory().getUndoCount());

        // Camera position/zoom/turn before Play
        OrthographicViewCamera isoCamera = new OrthographicViewCamera(ViewKind.ISOMETRIC);
        isoCamera.resize(1280, 720);
        isoCamera.setFocus(new Vector3(40f, 0f, 70f));
        isoCamera.setZoom(0.65f);
        isoCamera.turn(2);

        // Enter Play, mutate runtime clone, Stop -> authored scene, undo history, camera, and selection preserved
        PlayModeController play = new PlayModeController(state);
        assertTrue(play.play());
        Entity runtimeCrate = state.getActiveScene().findEntityById(crateId);
        assertNotNull(runtimeCrate);
        runtimeCrate.getTransform().setLocalPosition(999f, 999f, 999f);
        assertTrue(play.stop());

        Entity restoredCrate = state.getActiveScene().findEntityById(crateId);
        assertNotNull(restoredCrate);
        assertEquals(new Vector3(40f, 0f, 70f), restoredCrate.getTransform().getLocalPosition());
        assertEquals(1, state.getCommandHistory().getUndoCount(), "Play/Stop must preserve undo history");
        assertEquals(new Vector3(40f, 0f, 70f), isoCamera.getFocus(), "camera focus preserved across Play/Stop");
        assertEquals(0.65f, isoCamera.getZoom(), 0.0001f, "camera zoom preserved across Play/Stop");
        assertEquals(2, isoCamera.getQuarterTurns(), "camera quarter turns preserved across Play/Stop");

        // Save to disk and reload: saved scene JSON must contain exact snapped geometry
        File out = temp.resolve("v02-saved.json").toFile();
        state.saveSceneToFile(out);
        state.loadSceneFromFile(out);
        Entity reloaded = state.getActiveScene().findEntityByName("Crate");
        assertNotNull(reloaded);
        assertEquals(40f, reloaded.getTransform().getLocalPosition().x, 0.001f);
        assertEquals(0f, reloaded.getTransform().getLocalPosition().y, 0.001f);
        assertEquals(70f, reloaded.getTransform().getLocalPosition().z, 0.001f);
    }
}
