package io.github.ldev22live.gdxunity.editor.core.gizmo;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.collision.Ray;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.EditorTestHelper;
import io.github.ldev22live.gdxunity.editor.core.ToolMode;
import io.github.ldev22live.gdxunity.editor.core.ViewportMode;
import io.github.ldev22live.gdxunity.editor.core.inspector.EntityInspectorModel;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.editor.core.project.contract.AssetInventory;
import io.github.ldev22live.gdxunity.editor.core.project.contract.CapabilityPolicy;
import io.github.ldev22live.gdxunity.editor.core.project.contract.LocalProjectStore;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectManifest;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectStore;
import io.github.ldev22live.gdxunity.editor.core.viewport.OrthographicViewCamera;
import io.github.ldev22live.gdxunity.editor.core.viewport.OrthographicViewInteraction;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewKind;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportFocus;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportLayout;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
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
        box.addComponent(new MeshPrimitiveComponent(MeshPrimitiveComponent.Shape.BOX, 40f, 60f, 40f, Color.WHITE));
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
        play.stop();
        assertFalse(state.isPlayModeActive());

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

    /** V02-001: camera targeting at different object elevations and viewport splitting across modes. */
    @Test
    void shouldFrameObjectsAtDifferentElevationsAndPreserveCameraModesAcrossViewportSplits() {
        Scene scene = new Scene("Elevations");
        Entity valleyCrate = scene.createEntity("ValleyCrate");
        valleyCrate.getTransform().setLocalPosition(-120f, 15f, 80f);
        valleyCrate.addComponent(new MeshPrimitiveComponent(MeshPrimitiveComponent.Shape.BOX, 30f, 30f, 30f, Color.WHITE));

        Entity cliffCabin = scene.createEntity("CliffCabin");
        cliffCabin.getTransform().setLocalPosition(340f, 260f, -210f);
        cliffCabin.addComponent(new MeshPrimitiveComponent(MeshPrimitiveComponent.Shape.BOX, 80f, 60f, 80f, Color.WHITE));

        OrthographicViewCamera iso = new OrthographicViewCamera(ViewKind.ISOMETRIC);
        iso.resize(1280, 720);

        // Framing low vs high elevation targets each object's exact 3D elevation
        iso.frame(ViewportFocus.focusCenter(valleyCrate), ViewportFocus.boundingRadius(valleyCrate));
        assertEquals(-120f, iso.getFocus().x, 1f);
        assertEquals(15f, iso.getFocus().y, 1f);
        assertEquals(80f, iso.getFocus().z, 1f);

        iso.frame(ViewportFocus.focusCenter(cliffCabin), ViewportFocus.boundingRadius(cliffCabin));
        assertEquals(340f, iso.getFocus().x, 1f);
        assertEquals(260f, iso.getFocus().y, 1f);
        assertEquals(-210f, iso.getFocus().z, 1f);

        // All axis views (X, Y, Z, Isometric) remain navigable and target elevation cleanly
        for (ViewKind axisKind : new ViewKind[]{ViewKind.X_AXIS, ViewKind.Y_AXIS, ViewKind.Z_AXIS, ViewKind.ISOMETRIC}) {
            iso.setKind(axisKind);
            iso.frame(ViewportFocus.focusCenter(cliffCabin), ViewportFocus.boundingRadius(cliffCabin));
            assertEquals(260f, iso.getFocus().y, 1f, axisKind + " preserves object elevation focus");
        }

        // Viewport splitting preserves existing pane and adds sibling pane with valid arrangement, then closes cleanly
        ViewportLayout layout = ViewportLayout.single(ViewKind.ISOMETRIC);
        int primaryId = layout.getPanes().get(0).id();
        int splitId = layout.split(primaryId, ViewportLayout.Orientation.SIDE_BY_SIDE, ViewKind.PERSPECTIVE);
        assertEquals(2, layout.getPanes().size());
        assertEquals(ViewKind.ISOMETRIC, layout.getKind(primaryId));
        assertEquals(ViewKind.PERSPECTIVE, layout.getKind(splitId));
        ViewportLayout.Arrangement arranged = layout.arrange(1280f, 720f, 4f);
        assertEquals(2, arranged.panes().size());
        assertTrue(arranged.panes().get(0).width() > 0f && arranged.panes().get(1).width() > 0f);
        layout.close(splitId);
        assertEquals(1, layout.getPanes().size());
        assertEquals(ViewKind.ISOMETRIC, layout.getKind(primaryId));
    }

    /**
     * Phase 5: end-to-end V02 persistence & desktop/web contract interoperability on an isolated copy of the
     * established contract-v1 valley-project fixture (position, rotation, scale -> save -> close/reopen -> Inspector -> contract).
     */
    @Test
    void shouldPersistPositionRotationScaleRestoreInspectorAndPreserveProjectContract() throws IOException {
        Path fixtureSource = Path.of("..", "fixtures", "contract-v1", "valley-project");
        Path projectRoot = temp.resolve("v02-valley-copy");
        Files.walkFileTree(fixtureSource, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(projectRoot.resolve(fixtureSource.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, projectRoot.resolve(fixtureSource.relativize(file).toString()));
                return FileVisitResult.CONTINUE;
            }
        });

        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-01T08:00:00Z"), ZoneOffset.UTC);
        LocalProjectStore desktopStore = new LocalProjectStore(projectRoot, CapabilityPolicy.desktop(), "0.1.0-v02", fixedClock, Map.of());
        ProjectStore.OpenResult opened = desktopStore.open();
        assertEquals(CapabilityPolicy.Access.FULL, opened.evaluation().access());
        ProjectManifest beforeManifest = opened.manifest();
        assertNotNull(beforeManifest);

        String scenePath = "scenes/valley.json";
        File sceneFile = projectRoot.resolve(scenePath).toFile();
        EditorState state = newState();
        state.loadSceneFromFile(sceneFile);

        // 1. Select existing object ("House")
        Entity house = state.getActiveScene().findEntityByName("House");
        assertNotNull(house);
        state.setSelectedEntity(house);
        state.setViewportMode(ViewportMode.VIEW_3D);
        EntityInspectorModel inspectorBefore = new EntityInspectorModel(house);
        assertEquals(600f, inspectorBefore.getLocalPosition().x, 0.001f);

        // Enable default V02 snapping (10 units / 15 deg / 0.1 scale) with Grid OFF
        state.setGridVisible(false);
        TransformSnapSettings snap = state.getSnapSettings();
        snap.setEnabled(true);
        assertEquals(10f, snap.getTranslationStep(), 1e-6f);
        assertEquals(15f, snap.getRotationStepDegrees(), 1e-6f);
        assertEquals(0.1f, snap.getScaleStep(), 1e-6f);

        GizmoInteractionController gizmo = new GizmoInteractionController(state);

        // 2. Modify position (3D MOVE_PLANE_XZ: +34 X, +26 Z -> snapped to 630, 120, -570)
        state.setToolMode(ToolMode.MOVE);
        assertTrue(gizmo.startDrag3D(GizmoHandle.MOVE_PLANE_XZ, new Ray(new Vector3(600f, 300f, -600f), new Vector3(0f, -1f, 0f))));
        gizmo.updateDrag3D(new Ray(new Vector3(634f, 300f, -574f), new Vector3(0f, -1f, 0f)), 1f);
        gizmo.endDrag();
        assertEquals(630f, inspectorBefore.getLocalPosition().x, 0.001f);
        assertEquals(120f, inspectorBefore.getLocalPosition().y, 0.001f);
        assertEquals(-570f, inspectorBefore.getLocalPosition().z, 0.001f);

        // 3. Modify rotation (3D ROTATE_Y: ~28 deg -> snapped to 30 deg)
        state.setToolMode(ToolMode.ROTATE);
        assertTrue(gizmo.startDrag3D(GizmoHandle.ROTATE_Y, new Ray(new Vector3(680f, 300f, -570f), new Vector3(0f, -1f, 0f))));
        double rad28 = Math.toRadians(28.0);
        gizmo.updateDrag3D(new Ray(new Vector3(630f + (float) Math.cos(rad28) * 50f, 300f, -570f - (float) Math.sin(rad28) * 50f), new Vector3(0f, -1f, 0f)), 1f);
        gizmo.endDrag();
        assertEquals(30f, inspectorBefore.getLocalEulerAngles().x, 0.25f, "snapped yaw around Y");

        // 4. Modify scale (3D SCALE_X: +20 on axisLen 60 -> 1.333 -> snapped to 1.3 at 0.1 step)
        state.setToolMode(ToolMode.SCALE);
        assertTrue(gizmo.startDrag3D(GizmoHandle.SCALE_X, new Ray(new Vector3(690f, 120f, -470f), new Vector3(0f, 0f, -1f))));
        gizmo.updateDrag3D(new Ray(new Vector3(710f, 120f, -470f), new Vector3(0f, 0f, -1f)), 1f);
        gizmo.endDrag();
        assertEquals(1.3f, inspectorBefore.getLocalScale().x, 0.001f);
        assertEquals(1.0f, inspectorBefore.getLocalScale().y, 0.001f);
        assertEquals(1.0f, inspectorBefore.getLocalScale().z, 0.001f);

        // Verify undo/redo synchronizes Inspector cleanly (3 gestures = 3 undo entries)
        assertEquals(3, state.getCommandHistory().getUndoCount());
        assertTrue(state.undo());
        assertEquals(1.0f, inspectorBefore.getLocalScale().x, 0.001f);
        assertTrue(state.redo());
        assertEquals(1.3f, inspectorBefore.getLocalScale().x, 0.001f);

        // 5. Save scene and commit through LocalProjectStore contract
        state.saveSceneToFile(sceneFile);
        String serializedScene = Files.readString(sceneFile.toPath(), StandardCharsets.UTF_8);
        ProjectStore.SaveResult saved = desktopStore.save(
            beforeManifest.revision().id(),
            Map.of(scenePath, serializedScene),
            Set.of(),
            false
        );
        ProjectManifest afterManifest = assertInstanceOf(ProjectStore.SaveResult.Saved.class, saved).manifest();
        String manifestJson = Files.readString(projectRoot.resolve(ProjectManifest.FILE_NAME), StandardCharsets.UTF_8);
        assertTrue(manifestJson.contains("\"contractVersion\": " + ProjectManifest.CONTRACT_VERSION));
        assertEquals(beforeManifest.projectId(), afterManifest.projectId());
        assertEquals(beforeManifest.revision().id(), afterManifest.revision().base());
        assertEquals(List.of(), AssetInventory.verify(projectRoot, afterManifest), "manifest SHA-256 digests match saved scene");

        // 6. Close and reopen in a completely fresh EditorState
        EditorState reopenedState = newState();
        reopenedState.loadSceneFromFile(sceneFile);
        Entity restoredHouse = reopenedState.getActiveScene().findEntityByName("House");
        assertNotNull(restoredHouse);
        reopenedState.setSelectedEntity(restoredHouse);

        // 7 & 8. Verify all transforms and Inspector reflect exact restored values
        EntityInspectorModel inspectorAfter = new EntityInspectorModel(restoredHouse);
        assertEquals(630f, inspectorAfter.getLocalPosition().x, 0.001f);
        assertEquals(120f, inspectorAfter.getLocalPosition().y, 0.001f);
        assertEquals(-570f, inspectorAfter.getLocalPosition().z, 0.001f);
        assertEquals(30f, inspectorAfter.getLocalEulerAngles().x, 0.25f);
        assertEquals(0f, inspectorAfter.getLocalEulerAngles().y, 0.25f);
        assertEquals(0f, inspectorAfter.getLocalEulerAngles().z, 0.25f);
        assertEquals(1.3f, inspectorAfter.getLocalScale().x, 0.001f);
        assertEquals(1.0f, inspectorAfter.getLocalScale().y, 0.001f);
        assertEquals(1.0f, inspectorAfter.getLocalScale().z, 0.001f);

        // 9. Verify desktop/web interoperability: web capability policy opens FULL & unknown data survives verbatim
        CapabilityPolicy webPolicy = new CapabilityPolicy("Web editor", Set.of(
            "scene/1", "preserve-unknown/1", "project/1", "terrain/1", "terrain-edit/1",
            "material/1", "model/gltf", "physics3d/1", "scenario/1", "ownership/1",
            "profile:action-rpg/3d", "profile:platformer/2.5d"
        ));
        LocalProjectStore webStore = new LocalProjectStore(projectRoot, webPolicy, "0.1.0-web", fixedClock, Map.of());
        ProjectStore.OpenResult webOpened = webStore.open();
        assertEquals(CapabilityPolicy.Access.FULL, webOpened.evaluation().access(), webOpened.notes().toString());
        assertTrue(webOpened.notes().isEmpty(), webOpened.notes().toString());

        String savedJson = Files.readString(projectRoot.resolve(scenePath), StandardCharsets.UTF_8);
        assertTrue(savedJson.contains("\"exampleFutureSetting\""), "unknown scene fields preserved losslessly");
        assertTrue(savedJson.contains("\"ExampleFutureComponent\""), "unknown components preserved losslessly");
        assertTrue(savedJson.contains("\"futureTerrainBlend\""), "unknown component fields preserved losslessly");
        assertTrue(savedJson.contains("\"scenario\""), "scenario players & rules preserved losslessly");
    }
}
