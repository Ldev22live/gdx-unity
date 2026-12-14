package io.github.ldev22live.gdxunity.editor.core.play;

import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.ViewportMode;
import io.github.ldev22live.gdxunity.engine.render.components.CameraComponent;
import io.github.ldev22live.gdxunity.engine.render.play.PlayProfiles;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayAs;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TD-118: what the Test As selector offers for a world, what it says, and setting it outside Play. */
class PlayAsChoicesTest {
    private static final PlayAs SIDE_SCROLLER = new PlayAs(GameGenres.PLATFORMER, GameMode.MODE_2D);
    private final GameGenres genres = GameGenres.standard();

    @BeforeAll
    static void init() {
        GdxNativesLoader.load();
    }

    private static List<String> labels(List<PlayAsChoices.Choice> choices) {
        List<String> labels = new ArrayList<>();
        choices.forEach(choice -> labels.add(choice.label()));
        return labels;
    }

    @Test
    void shouldOfferA3DWorldItsOwnPairsAndASideScrollerButNoBox2DPair() {
        List<PlayAsChoices.Choice> choices = PlayAsChoices.choices(genres, GameGenres.ACTION_RPG, GameMode.MODE_3D, null);
        List<String> labels = labels(choices);

        assertEquals("As the scene: Action RPG · 3D", labels.get(0));
        assertNull(choices.get(0).playAs());
        assertTrue(labels.contains("Platformer / Side-scroller · 2D side view"), labels.toString());
        assertTrue(labels.contains("Action RPG · 3D"), labels.toString());
        assertTrue(labels.contains("Action RPG · 2.5D"), labels.toString());
        assertTrue(labels.contains("First-person Shooter · 3D"), labels.toString());
        assertFalse(labels.contains("Action RPG · 2D side view"), "Action RPG has no side view");
        assertTrue(labels.stream().noneMatch(label -> label.contains("Racing")), "planned pairs are not offered");
    }

    @Test
    void shouldOfferA2DWorldOnly2DPairsAndKeepAnUnofferedCurrentChoice() {
        List<String> labels = labels(PlayAsChoices.choices(genres, GameGenres.PLATFORMER, GameMode.MODE_2D, null));
        assertEquals(List.of("As the scene: Platformer / Side-scroller · 2D", "Platformer / Side-scroller · 2D"), labels);

        PlayAs saved = new PlayAs(GameGenres.ACTION_RPG, GameMode.MODE_3D);
        List<PlayAsChoices.Choice> withSaved = PlayAsChoices.choices(genres, GameGenres.PLATFORMER, GameMode.MODE_2D, saved);
        assertEquals("Action RPG · 3D (not offered)", PlayAsChoices.current(withSaved, saved).label(), "kept, so it is never lost");
    }

    @Test
    void shouldReadTheTestingAidsFormat() {
        assertEquals(SIDE_SCROLLER, PlayAsChoices.parse("platformer:2d"));
        assertEquals(new PlayAs("action-rpg", GameMode.MODE_2_5D), PlayAsChoices.parse(" action-rpg:2.5D "));
        assertNull(PlayAsChoices.parse("scene"));
        assertThrows(IllegalArgumentException.class, () -> PlayAsChoices.parse("platformer"));
        assertThrows(IllegalArgumentException.class, () -> PlayAsChoices.parse("platformer:4d"));
    }

    @Test
    void shouldSayWhatIsTestedInWhichDimensionAndWhetherTheCameraMatches() {
        Scene scene = new Scene("Valley");
        scene.setGameMode(GameMode.MODE_3D);
        scene.setGameGenre(GameGenres.ACTION_RPG);
        scene.createEntity("Main Camera").addComponent(new CameraComponent(CameraComponent.Projection.PERSPECTIVE));
        PlayProfiles profiles = new PlayProfiles(genres);

        PlayAsChoices.Summary own = PlayAsChoices.summary(profiles, scene);
        assertEquals("Action RPG · 3D", own.project());
        assertEquals("Action RPG · 3D", own.testing());
        assertEquals("3D", own.dimension());
        assertEquals("perspective third-person camera behind the player", own.camera());
        assertTrue(own.cameraMatches());
        assertEquals("", own.refusal());

        scene.setPlayAs(SIDE_SCROLLER);
        PlayAsChoices.Summary side = PlayAsChoices.summary(profiles, scene);
        assertEquals("Action RPG · 3D", side.project(), "the project's genre is unchanged");
        assertEquals("Platformer / Side-scroller · 2D side view", side.testing());
        assertEquals("2D (side view of a 3D world)", side.dimension());
        assertEquals("orthographic side view, following the player", side.camera());
        assertFalse(side.cameraMatches(), "the scene's camera is perspective; Play changes only its copy");

        scene.setPlayAs(new PlayAs(GameGenres.ACTION_RPG, GameMode.MODE_2D));
        assertTrue(PlayAsChoices.summary(profiles, scene).refusal().contains("needs a 2D world"));
    }

    @Test
    void shouldSetTestAsOutsidePlayWithoutChangingTheModeOrTheView() {
        EditorState editor = new EditorState();
        editor.getActiveScene().setGameMode(GameMode.MODE_3D);
        editor.getActiveScene().setGameGenre(GameGenres.ACTION_RPG);
        PlayModeController play = new PlayModeController(editor);
        editor.setPlayModeController(play);
        List<PlayAs> heard = new ArrayList<>();
        editor.addListener(new EditorState.Listener() {
            @Override
            public void onPlayAsChanged(PlayAs oldPlayAs, PlayAs newPlayAs) {
                heard.add(newPlayAs);
            }
        });
        ViewportMode view = editor.getViewportMode();

        assertTrue(PlayAsChoices.choose(editor, play, SIDE_SCROLLER));
        assertEquals(SIDE_SCROLLER, editor.getPlayAs());
        assertTrue(editor.getStatusMessage().startsWith("Test As: Platformer / Side-scroller · 2D side view."), editor.getStatusMessage());
        assertFalse(PlayAsChoices.choose(editor, play, SIDE_SCROLLER), "the same choice changes nothing");
        assertTrue(PlayAsChoices.choose(editor, play, null));
        assertEquals(Arrays.asList(SIDE_SCROLLER, null), heard);
        assertEquals(GameMode.MODE_3D, editor.getGameMode());
        assertEquals(view, editor.getViewportMode());
        assertEquals(GameGenres.ACTION_RPG, editor.getGameGenre());
    }
}
