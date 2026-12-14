package io.github.ldev22live.gdxunity.engine.render.play;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import io.github.ldev22live.gdxunity.engine.render.camera.Camera;
import io.github.ldev22live.gdxunity.engine.render.camera.GameCameraRig;
import io.github.ldev22live.gdxunity.engine.render.camera.OrthographicCamera2D;
import io.github.ldev22live.gdxunity.engine.render.components.CameraComponent;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.CameraComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import io.github.ldev22live.gdxunity.engine.scene.play.GameTestProfile;
import io.github.ldev22live.gdxunity.engine.scene.play.InputMapping;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayAs;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TD-118: Play resolves a scene's Test As against the world it is built as, and the side view's orthographic cross-section. */
class PlayAsResolutionTest {
    private final GameGenres genres = GameGenres.standard();
    private final PlayProfiles profiles = new PlayProfiles(genres);

    @BeforeAll
    static void init() {
        GdxNativesLoader.load();
    }

    private static Scene world(GameMode mode, String genre) {
        Scene scene = new Scene("World");
        scene.setGameMode(mode);
        scene.setGameGenre(genre);
        return scene;
    }

    @Test
    void shouldPlayA3DActionRpgWorldAsASideScrollerAndAsItselfAgain() {
        Scene scene = world(GameMode.MODE_3D, GameGenres.ACTION_RPG);
        assertEquals("Playing as Action RPG + 3D.", profiles.resolve(scene).message());

        scene.setPlayAs(new PlayAs(GameGenres.PLATFORMER, GameMode.MODE_2D));
        ProfileResolution side = profiles.resolve(scene);
        assertSame(genres.sideView(GameGenres.PLATFORMER).orElseThrow(), side.profile());
        assertTrue(side.message().startsWith("Testing as Platformer / Side-scroller + 2D: a side view of this 3D world."), side.message());
        assertSame(side.profile(), profiles.resolve(scene, GameMode.MODE_3D).profile(), "the editor's shown mode is the world's");

        scene.setPlayAs(new PlayAs(GameGenres.PLATFORMER, GameMode.MODE_3D));
        assertSame(genres.support(GameGenres.PLATFORMER, GameMode.MODE_3D).profile(), profiles.resolve(scene).profile(),
            "another 3D genre uses its own profile");

        scene.setPlayAs(null);
        assertSame(genres.support(GameGenres.ACTION_RPG, GameMode.MODE_3D).profile(), profiles.resolve(scene).profile());
        assertEquals(GameMode.MODE_3D, scene.getGameMode(), "Test As never changes the world's mode");
    }

    @Test
    void shouldRefuseWhatTheWorldsPhysicsCannotPlayWithTheReason() {
        Scene threeD = world(GameMode.MODE_3D, GameGenres.ACTION_RPG);
        threeD.setPlayAs(new PlayAs(GameGenres.ACTION_RPG, GameMode.MODE_2D));
        ProfileResolution noSideView = profiles.resolve(threeD);
        assertFalse(noSideView.allowsPlay());
        assertTrue(noSideView.message().contains("needs a 2D world"), noSideView.message());

        Scene twoD = world(GameMode.MODE_2D, GameGenres.PLATFORMER);
        twoD.setPlayAs(new PlayAs(GameGenres.ACTION_RPG, GameMode.MODE_3D));
        ProfileResolution no3D = profiles.resolve(twoD);
        assertFalse(no3D.allowsPlay());
        assertTrue(no3D.message().contains("needs a 3D world") && no3D.message().contains("this world is 2D"), no3D.message());

        twoD.setPlayAs(new PlayAs(GameGenres.PLATFORMER, GameMode.MODE_2D));
        assertSame(genres.support(GameGenres.PLATFORMER, GameMode.MODE_2D).profile(), profiles.resolve(twoD).profile(),
            "a 2D world tested as 2D plays on Box2D, not the side view");

        threeD.setPlayAs(new PlayAs("rhythm", GameMode.MODE_3D));
        assertTrue(profiles.resolve(threeD).message().contains("does not know"), profiles.resolve(threeD).message());
    }

    @Test
    void shouldMakeTheCopysCameraAnOrthographicSectionInFrontOfThePlayer() {
        Scene scene = world(GameMode.MODE_3D, GameGenres.ACTION_RPG);
        Entity hero = scene.createEntity("Hero");
        hero.getTransform().setLocalPosition(100f, 50f, -400f);
        Entity cameraEntity = scene.createEntity("Main Camera");
        CameraComponent camera = cameraEntity.addComponent(new CameraComponent(CameraComponent.Projection.PERSPECTIVE));
        GameTestProfile side = genres.sideView(GameGenres.PLATFORMER).orElseThrow();
        ProfileCameraRig rig = cameraEntity.addComponent(new ProfileCameraRig(side.camera(), "Hero", InputMapping.defaults(), key -> false));

        rig.onStart();
        rig.onUpdate(10f);

        assertEquals(CameraComponent.Projection.ORTHOGRAPHIC, camera.getProjection());
        assertTrue(camera.isOrthographicSection());
        assertEquals(GameGenres.SIDE_VIEW_HEIGHT, camera.getOrthographicHeight(), 1e-3f);
        Vector3 at = cameraEntity.getTransform().getWorldPosition();
        assertEquals(-400f + GameGenres.SIDE_VIEW_CUT_DISTANCE, at.z, 1f, "in front of the play plane by the cut distance");
        assertEquals(100f, at.x, 1f, "follows the player across");

        GameCameraRig cameras = new GameCameraRig();
        cameras.resize(1200, 600);
        Camera view = cameras.apply(camera);
        assertInstanceOf(OrthographicCamera2D.class, view);
        assertEquals(at.z, view.getPosition().z, 1e-3f, "the section keeps the camera's depth");
        assertEquals(camera.getNearPlane(), view.getGdxCamera().near, 1e-3f, "nothing nearer than the near plane is drawn");
        assertEquals(GameGenres.SIDE_VIEW_HEIGHT / 600f, view.getZoom(), 1e-6f);
    }

    @Test
    void shouldKeepAPlainOrthographicCameraAt2DDepthAndSaveTheSectionOnlyWhenOn() {
        Scene scene = new Scene("2D");
        Entity entity = scene.createEntity("Camera");
        entity.getTransform().setLocalPosition(5f, 6f, 70f);
        CameraComponent plain = entity.addComponent(new CameraComponent());
        GameCameraRig cameras = new GameCameraRig();
        cameras.resize(640, 480);
        assertEquals(0f, cameras.apply(plain).getPosition().z, "a 2D camera is unchanged");

        CameraComponentSerializer serializer = new CameraComponentSerializer();
        assertFalse(write(serializer, plain).has("orthographicSection"), "existing cameras are written as before");
        plain.setOrthographicSection(true);
        JsonValue written = write(serializer, plain);
        assertTrue(serializer.deserialize(written, new Json()).isOrthographicSection());
    }

    private static JsonValue write(CameraComponentSerializer serializer, CameraComponent camera) {
        StringWriter text = new StringWriter();
        Json json = new Json(JsonWriter.OutputType.json);
        json.setWriter(new JsonWriter(text));
        json.writeObjectStart();
        serializer.serialize(camera, json);
        json.writeObjectEnd();
        return new JsonReader().parse(text.toString());
    }
}
