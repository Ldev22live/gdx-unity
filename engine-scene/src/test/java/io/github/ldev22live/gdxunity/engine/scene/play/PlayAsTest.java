package io.github.ldev22live.gdxunity.engine.scene.play;

import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TD-118: what a scene is tested as, saved beside its own genre and mode, and the registry's side views. */
class PlayAsTest {
    private final SceneSerializer serializer = new SceneSerializer(new ComponentSerializerRegistry());

    @BeforeAll
    static void init() {
        GdxNativesLoader.load();
    }

    @Test
    void shouldSaveAndLoadTestAsWithoutTouchingTheScenesOwnGenreAndMode() {
        Scene scene = new Scene("Valley");
        scene.setGameMode(GameMode.MODE_3D);
        scene.setGameGenre(GameGenres.ACTION_RPG);
        scene.setPlayAs(new PlayAs(GameGenres.PLATFORMER, GameMode.MODE_2D));

        String json = serializer.toJson(scene);
        JsonValue member = new JsonReader().parse(json).get("playAs");
        Scene loaded = serializer.fromJson(json);

        assertEquals("platformer", member.getString("genre"), json);
        assertEquals("2d", member.getString("mode"), json);
        assertEquals(new PlayAs(GameGenres.PLATFORMER, GameMode.MODE_2D), loaded.getPlayAs());
        assertEquals(GameGenres.ACTION_RPG, loaded.getGameGenre());
        assertEquals(GameMode.MODE_3D, loaded.getGameMode());
        assertTrue(loaded.getPreservedFields().isEmpty(), "playAs is read, not kept as an unknown member");
    }

    @Test
    void shouldWriteNothingForAScenePlayedAsItself() {
        Scene scene = new Scene("Plain");
        scene.setGameMode(GameMode.MODE_3D);

        String json = serializer.toJson(scene);

        assertFalse(json.contains("playAs"), json);
        assertNull(serializer.fromJson(json).getPlayAs());
    }

    @Test
    void shouldRefuseABrokenTestAs() {
        assertThrows(SceneSerializationException.class, () -> serializer.fromJson(
            "{\"schemaVersion\":1,\"name\":\"x\",\"gameMode\":\"3d\",\"playAs\":{\"genre\":\"platformer\",\"mode\":\"4d\"},\"entities\":[]}"));
        assertThrows(SceneSerializationException.class, () -> serializer.fromJson(
            "{\"schemaVersion\":1,\"name\":\"x\",\"gameMode\":\"3d\",\"playAs\":{\"genre\":\"Not An Id\",\"mode\":\"2d\"},\"entities\":[]}"));
        assertThrows(IllegalArgumentException.class, () -> new PlayAs("Side Scroller", GameMode.MODE_2D));
        assertThrows(NullPointerException.class, () -> new PlayAs(GameGenres.PLATFORMER, null));
    }

    @Test
    void shouldGivePlatformerAnOrthographicSideViewOnThe3DWorldsOwnPhysics() {
        GameGenres genres = GameGenres.standard();

        GameTestProfile side = genres.sideView(GameGenres.PLATFORMER).orElseThrow();

        assertEquals(GameTestProfile.CameraSetup.Kind.SIDE_ORTHOGRAPHIC, side.camera().kind());
        assertEquals(GameTestProfile.MovementSetup.Kind.PLANE_RUN, side.movement().kind(), "left and right along the play plane");
        assertTrue(side.movement().jumpSpeed() > 0f, "it jumps");
        assertEquals(GameTestProfile.Physics.PHYSICS_3D, side.physics(), "the world's own colliders and terrain are the platforms");
        assertTrue(side.requirements().contains(GameTestProfile.Requirement.CHARACTER_3D));
        assertTrue(genres.sideView(GameGenres.ACTION_RPG).isEmpty(), "only genres given one have a side view");
    }

    @Test
    void shouldOnlyAcceptASideViewWithTheSideCameraOn3DPhysics() {
        GameGenres genres = GameGenres.standard();
        GameGenre platformer = genres.find(GameGenres.PLATFORMER).orElseThrow();

        assertThrows(IllegalArgumentException.class, () -> genres.setSideView(GameGenres.platformer2D(platformer)));
        assertThrows(IllegalArgumentException.class, () -> genres.setSideView(GameGenres.platformer25D(platformer)));
        GameTestProfile side = GameGenres.platformerSideView(platformer);
        GameGenres empty = new GameGenres();
        assertThrows(IllegalArgumentException.class, () -> empty.setSideView(side), "an unregistered genre");
        genres.setSideView(side);
        assertSame(side, genres.sideView(GameGenres.PLATFORMER).orElseThrow());
    }
}
