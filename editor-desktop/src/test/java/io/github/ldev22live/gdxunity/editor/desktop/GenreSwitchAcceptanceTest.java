package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.ViewportMode;
import io.github.ldev22live.gdxunity.editor.core.file.SceneFileController;
import io.github.ldev22live.gdxunity.editor.core.play.PlayAsChoices;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateGallery;
import io.github.ldev22live.gdxunity.editor.core.project.TemplateProject;
import io.github.ldev22live.gdxunity.editor.desktop.HouseReplaySupport.NoDialogs;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetSource;
import io.github.ldev22live.gdxunity.engine.render.ColliderGeometry;
import io.github.ldev22live.gdxunity.engine.render.TerrainHeightFields;
import io.github.ldev22live.gdxunity.engine.render.components.CameraComponent;
import io.github.ldev22live.gdxunity.engine.render.camera.GameCameraRig;
import io.github.ldev22live.gdxunity.engine.render.play.GroundWalkMover;
import io.github.ldev22live.gdxunity.engine.render.play.PlaneRunMover;
import io.github.ldev22live.gdxunity.engine.render.play.ProfileCameraRig;
import io.github.ldev22live.gdxunity.engine.scene.Component;
import io.github.ldev22live.gdxunity.engine.scene.scenario.ScenarioRuntimeComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import io.github.ldev22live.gdxunity.engine.scene.play.InputAction;
import io.github.ldev22live.gdxunity.engine.scene.play.InputMapping;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayAs;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static io.github.ldev22live.gdxunity.editor.desktop.HouseReplaySupport.FRAME;
import static io.github.ldev22live.gdxunity.editor.desktop.HouseReplaySupport.newEditor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * TD-118, the owner's acceptance scenario: the Action RPG Valley sample, built and saved as 3D Action RPG, is tested as a 2D
 * side-scroller during Play and back as itself, then saved and reopened tested as a side-scroller. The camera, the player's movement
 * and the jump change with it; the authored scene, its game mode and the editor's view never do, and no camera rig, mover or entity
 * is ever doubled.
 */
class GenreSwitchAcceptanceTest {
    private static final File ASSETS = new File("../assets");
    private static final String SAMPLE = "samples/action-rpg-valley-3d.json";
    private static final String HERO = "Hero";
    private static final PlayAs SIDE_SCROLLER = new PlayAs(GameGenres.PLATFORMER, GameMode.MODE_2D);
    /** Frames to settle on the ground before a key is pressed, and frames a key is held. */
    private static final int SETTLE_FRAMES = 60;
    private static final int HOLD_FRAMES = 40;
    /** Smallest move that counts as moving, in scene units. */
    private static final float MOVED = 20f;
    /** Largest drift that still counts as staying on the play plane, in scene units. */
    private static final float ON_PLANE = 0.5f;

    @TempDir
    Path temp;

    private static Input previousInput;
    private final Set<Integer> held = new HashSet<>();

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
        previousInput = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[] {Input.class},
            (proxy, method, args) -> method.getReturnType() == boolean.class ? false
                : method.getReturnType() == int.class ? 0
                : method.getReturnType() == float.class ? 0f
                : method.getReturnType() == long.class ? 0L : null);
    }

    @AfterAll
    static void restoreInput() {
        Gdx.input = previousInput;
    }

    @Test
    void shouldTestTheActionRpgSampleAsASideScrollerAndBackWithoutChangingItThenKeepItAfterReopening() throws Exception {
        // Test 1: the sample as it is, 3D Action RPG
        EditorState editor = newEditor();
        TemplateGallery.Choice valley = TemplateGallery.samples(ASSETS).stream().filter(c -> SAMPLE.equals(c.scene())).findFirst()
            .orElseThrow(() -> new AssertionError("the gallery offers the Action RPG Valley sample"));
        TemplateProject.Result made = TemplateGallery.create(valley, ASSETS, temp.resolve("projects").toFile(), "Valley",
            editor.getSerializer());
        File sceneFile = new File(made.folder(), made.startScene());
        SceneFileController files = new SceneFileController(editor, new NoDialogs(), made.folder());
        assertTrue(files.openFile(sceneFile), editor.getStatusMessage());
        Scene authored = editor.getActiveScene();
        giveTerrain(authored, made.folder());
        assertEquals(GameGenres.ACTION_RPG, authored.getGameGenre());
        assertEquals(GameMode.MODE_3D, authored.getGameMode());
        assertNull(authored.getPlayAs(), "the sample is tested as itself");
        String original = editor.getSerializer().toJson(authored);
        int entities = authored.getAllEntities().size();
        ViewportMode view = editor.getViewportMode();

        PlayModeController play = new PlayModeController(editor);
        editor.setPlayModeController(play);
        play.getProfileStep().setInput(held::contains);
        editor.addListener(new EditorState.Listener() {
            @Override
            public void onStatusMessage(String message, boolean isError) {
                lastStatus = message;
            }
        });
        assertTrue(play.play(), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().startsWith("Playing as Action RPG + 3D."), editor.getStatusMessage());
        assertThirdPerson(play.getRuntimeScene(), entities);
        Vector3 start = settle(play);
        Vector3 walked = hold(play, InputAction.MOVE_FORWARD);
        assertTrue(walked.dst(start) > MOVED, "W walks the hero across the ground: " + start + " -> " + walked);

        // Test 2: tested as a 2D side-scroller during Play; Play restarts on a fresh copy
        assertTrue(PlayAsChoices.choose(editor, play, SIDE_SCROLLER), editor.getStatusMessage());
        assertTrue(play.isPlaying());
        assertTrue(editor.getStatusMessage().startsWith("Test restarted as Platformer / Side-scroller · 2D side view"),
            editor.getStatusMessage());
        Scene side = play.getRuntimeScene();
        assertEquals(entities, sceneEntities(side), () -> "no entity is added or lost: "
            + side.getAllEntities().stream().map(Entity::getName).filter(name -> authored.findEntityByName(name) == null).toList());
        assertEquals(1, count(side, ProfileCameraRig.class), "one camera rig");
        assertEquals(1, count(side, PlaneRunMover.class), "one side-running mover");
        assertEquals(0, count(side, GroundWalkMover.class), "the Action RPG mover is gone with the old copy");
        CameraComponent sideCamera = GameCameraRig.findActiveCamera(side);
        settle(play);
        assertEquals(CameraComponent.Projection.ORTHOGRAPHIC, sideCamera.getProjection(), "the side view is orthographic");
        assertTrue(sideCamera.isOrthographicSection(), "it cuts the world in front of the player");
        Vector3 hero = position(side);
        Vector3 cameraAt = sideCamera.getEntity().getTransform().getWorldPosition();
        assertTrue(cameraAt.z > hero.z, "the camera is in front of the play plane, looking along -Z: " + cameraAt + " " + hero);
        Vector3 before = position(side);
        Vector3 ran = hold(play, InputAction.MOVE_RIGHT);
        assertTrue(ran.x - before.x > MOVED, "D runs the hero right: " + before + " -> " + ran);
        assertEquals(before.z, ran.z, ON_PLANE, "running keeps the hero on the play plane");
        float ground = settle(play).y;
        held.add(InputMapping.defaults().keysOf(InputAction.JUMP)[0]);
        float top = ground;
        for (int i = 0; i < HOLD_FRAMES / 2; i++) {
            play.update(FRAME);
            top = Math.max(top, position(side).y);
        }
        held.clear();
        assertTrue(top - ground > MOVED, "Space jumps: from " + ground + " to " + top);
        assertEquals(ground, settle(play).y, MOVED, "gravity brings the hero back down onto the platform");
        assertEquals(GameMode.MODE_3D, play.getAuthoredScene().getGameMode(), "the world is still built as 3D");
        assertEquals(view, editor.getViewportMode(), "the editor's own view is not changed");

        // Test 3: back to the sample's own genre
        assertTrue(PlayAsChoices.choose(editor, play, null), editor.getStatusMessage());
        assertTrue(editor.getStatusMessage().contains("Playing as Action RPG + 3D."), editor.getStatusMessage());
        assertThirdPerson(play.getRuntimeScene(), entities);
        play.stop();
        assertEquals(original, editor.getSerializer().toJson(editor.getActiveScene()),
            "after the round trip the authored scene is exactly as loaded");
        assertEquals(CameraComponent.Projection.PERSPECTIVE, GameCameraRig.findActiveCamera(editor.getActiveScene()).getProjection());

        // Test 4: saved tested as a side-scroller, closed and reopened
        assertTrue(editor.setPlayAs(SIDE_SCROLLER));
        assertTrue(files.isDirty(), "changing Test As leaves something to save");
        assertTrue(files.save(), editor.getStatusMessage());
        assertTrue(Files.readString(sceneFile.toPath()).contains("\"playAs\""));
        EditorState reopened = newEditor();
        assertTrue(new SceneFileController(reopened, new NoDialogs(), made.folder()).openFile(sceneFile), reopened.getStatusMessage());
        assertEquals(SIDE_SCROLLER, reopened.getActiveScene().getPlayAs());
        assertEquals(GameGenres.ACTION_RPG, reopened.getActiveScene().getGameGenre(), "the project's genre is kept");
        assertEquals(GameMode.MODE_3D, reopened.getActiveScene().getGameMode());
        giveTerrain(reopened.getActiveScene(), made.folder());
        PlayModeController replay = new PlayModeController(reopened);
        reopened.setPlayModeController(replay);
        replay.getProfileStep().setInput(key -> false);
        assertTrue(replay.play(), reopened.getStatusMessage());
        assertTrue(reopened.getStatusMessage().startsWith("Testing as Platformer / Side-scroller + 2D: a side view of this 3D world."),
            reopened.getStatusMessage());
        assertEquals(1, count(replay.getRuntimeScene(), PlaneRunMover.class));
        replay.stop();
    }

    /** What the editor gives an open scene so Play can build its terrain and mesh colliders. */
    private static void giveTerrain(Scene scene, File root) {
        scene.setHeightFields(new TerrainHeightFields(new TerrainLibrary(AssetSource.directory(root))));
        scene.setColliderGeometry(new ColliderGeometry(null));
    }

    /** The scene's own entities: all but the one that carries the scenario rules while the game runs (TD-109). */
    private static int sceneEntities(Scene runtime) {
        return (int) runtime.getAllEntities().stream().filter(e -> !e.getName().equals(ScenarioRuntimeComponent.ENTITY_NAME)).count();
    }

    private static void assertThirdPerson(Scene runtime, int entities) {
        assertEquals(entities, sceneEntities(runtime), "no entity is added or lost");
        assertEquals(1, count(runtime, ProfileCameraRig.class), "one camera rig");
        assertEquals(1, count(runtime, GroundWalkMover.class), "one ground-walking mover");
        assertEquals(0, count(runtime, PlaneRunMover.class));
        CameraComponent camera = GameCameraRig.findActiveCamera(runtime);
        assertNotNull(camera);
        assertEquals(CameraComponent.Projection.PERSPECTIVE, camera.getProjection(), "the Action RPG camera is perspective");
        assertFalse(camera.isOrthographicSection());
    }

    private Vector3 settle(PlayModeController play) {
        held.clear();
        for (int i = 0; i < SETTLE_FRAMES; i++) {
            play.update(FRAME);
            assertTrue(play.isPlaying(), "Play stopped: " + statusOf(play));
        }
        return position(play.getRuntimeScene());
    }

    private Vector3 hold(PlayModeController play, InputAction action) {
        held.add(InputMapping.defaults().keysOf(action)[0]);
        for (int i = 0; i < HOLD_FRAMES; i++) {
            play.update(FRAME);
        }
        held.clear();
        return position(play.getRuntimeScene());
    }

    private static String statusOf(PlayModeController play) {
        return String.valueOf(lastStatus);
    }

    private static String lastStatus;

    private static Vector3 position(Scene scene) {
        Entity hero = scene.findEntityByName(HERO);
        assertNotNull(hero, "the sample's player is " + HERO);
        return new Vector3(hero.getTransform().getWorldPosition());
    }

    private static int count(Scene scene, Class<? extends Component> type) {
        int found = 0;
        for (Entity entity : scene.getAllEntities()) {
            found += entity.getComponents(type).size();
        }
        return found;
    }
}
