package io.github.ldev22live.gdxunity.editor.core.play;

import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.GameModeProfile;
import io.github.ldev22live.gdxunity.engine.render.camera.GameCameraRig;
import io.github.ldev22live.gdxunity.engine.render.components.CameraComponent;
import io.github.ldev22live.gdxunity.engine.render.play.PlayProfiles;
import io.github.ldev22live.gdxunity.engine.render.play.ProfileResolution;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenre;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import io.github.ldev22live.gdxunity.engine.scene.play.GameTestProfile;
import io.github.ldev22live.gdxunity.engine.scene.play.GenreSupport;
import io.github.ldev22live.gdxunity.engine.scene.play.PlayAs;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * What the Test As selector offers and says (TD-118), headless so it can be tested. A scene is tested as its own genre and game mode,
 * or as another genre and mode whose physics its world has: a 2D world only as 2D pairs, a 3D or 2.5D world as its 3D-physics pairs
 * and, for a genre with a side view, as a 2D side-scroller over that world. Choosing never changes the scene, its game mode or the
 * editor's view; during Play it restarts Play on a fresh copy, because the physics and the player's controller are made when Play
 * starts.
 */
public final class PlayAsChoices {
    /** The start of the label of the "as the scene" entry. */
    public static final String AS_SCENE_PREFIX = "As the scene: ";

    private PlayAsChoices() {
    }

    /**
     * One entry of the selector.
     *
     * @param playAs null for "as the scene"
     * @param label  what the selector shows
     */
    public record Choice(PlayAs playAs, String label) {
        public Choice {
            Objects.requireNonNull(label, "label cannot be null");
        }

        /** The selector draws an entry with its label. */
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * What the editor shows about testing the scene.
     *
     * @param project       the scene's own genre and the mode its world is built as, e.g. "Action RPG · 3D"
     * @param testing       what Play tests it as, e.g. "Platformer / Side-scroller · 2D side view"
     * @param dimension     "2D", "2.5D" or "3D" as played, with "(side view of a 3D world)" where that applies
     * @param camera        the camera Play gives it, or the scene's own camera when no profile applies
     * @param cameraMatches whether the scene's own camera already has the projection the profile uses; Play changes only its copy
     * @param refusal       why Play would refuse it, or empty
     */
    public record Summary(String project, String testing, String dimension, String camera, boolean cameraMatches, String refusal) {
    }

    /** The selector's entries for a scene whose world is built as {@code world}, with {@code current} kept even when not offered. */
    public static List<Choice> choices(GameGenres genres, String sceneGenreId, GameMode world, PlayAs current) {
        Objects.requireNonNull(genres, "genres cannot be null");
        Objects.requireNonNull(world, "world cannot be null");
        List<Choice> choices = new ArrayList<>();
        choices.add(new Choice(null, AS_SCENE_PREFIX + pairLabel(genres, sceneGenreId, world)));
        for (GameGenre genre : genres.genres()) {
            for (GameMode mode : GameMode.values()) {
                if (offered(genres, genre.id(), mode, world)) {
                    PlayAs playAs = new PlayAs(genre.id(), mode);
                    choices.add(new Choice(playAs, label(genres, playAs, world)));
                }
            }
        }
        if (current != null && choices.stream().noneMatch(choice -> current.equals(choice.playAs()))) {
            choices.add(new Choice(current, label(genres, current, world) + " (not offered)"));
        }
        return choices;
    }

    /** Whether a world built as {@code world} can be tested as {@code genreId} + {@code mode}. */
    public static boolean offered(GameGenres genres, String genreId, GameMode mode, GameMode world) {
        if (mode == GameMode.MODE_2D && world != GameMode.MODE_2D) {
            return genres.sideView(genreId).isPresent();
        }
        GenreSupport pair = genres.support(genreId, mode);
        if (!pair.isPlayable()) {
            return false;
        }
        boolean twoDPhysics = pair.profile().physics() == GameTestProfile.Physics.PHYSICS_2D;
        return twoDPhysics == (world == GameMode.MODE_2D);
    }

    /** The entry for {@code current} among {@code choices}; the first ("as the scene") for null. */
    public static Choice current(List<Choice> choices, PlayAs current) {
        for (Choice choice : Objects.requireNonNull(choices, "choices cannot be null")) {
            if (Objects.equals(choice.playAs(), current)) {
                return choice;
            }
        }
        throw new IllegalArgumentException("No choice for " + current);
    }

    /** "Genre · mode", with "2D side view" for 2D over a 3D or 2.5D world. */
    public static String label(GameGenres genres, PlayAs playAs, GameMode world) {
        Objects.requireNonNull(playAs, "playAs cannot be null");
        String genre = genres.find(playAs.genreId()).map(GameGenre::label).orElse("'" + playAs.genreId() + "'");
        if (playAs.mode() == GameMode.MODE_2D && world != GameMode.MODE_2D) {
            return genre + " · 2D side view";
        }
        return genre + " · " + playAs.mode().getLabel();
    }

    /** What the editor says about testing {@code scene} as {@code profiles} would play it. */
    public static Summary summary(PlayProfiles profiles, Scene scene) {
        Objects.requireNonNull(profiles, "profiles cannot be null");
        Objects.requireNonNull(scene, "scene cannot be null");
        GameGenres genres = profiles.getGenres();
        GameMode world = GameModeProfile.resolve(scene);
        String project = pairLabel(genres, scene.getGameGenre(), world);
        PlayAs playAs = scene.getPlayAs();
        String testing = playAs == null ? project : label(genres, playAs, world);
        GameMode played = playAs == null ? world : playAs.mode();
        String dimension = played.getLabel() + (played == GameMode.MODE_2D && world != GameMode.MODE_2D
            ? " (side view of a " + world.getLabel() + " world)" : "");
        ProfileResolution resolution = profiles.resolve(scene, world);
        CameraComponent own = GameCameraRig.findActiveCamera(scene);
        if (resolution.outcome() != ProfileResolution.Outcome.PROFILE) {
            String refusal = resolution.outcome() == ProfileResolution.Outcome.REFUSED ? resolution.message() : "";
            String camera = own == null ? "no camera" : "the scene's own " + projectionName(own.getProjection()) + " camera";
            return new Summary(project, testing, dimension, camera, true, refusal);
        }
        GameTestProfile.CameraSetup.Kind kind = resolution.profile().camera().kind();
        boolean matches = own != null && own.getProjection() == projectionOf(kind);
        return new Summary(project, testing, dimension, cameraName(kind), matches, "");
    }

    /**
     * Sets what Play tests the active scene as. During Play or Pause it stops Play, sets it on the authored scene and starts Play again
     * on a fresh copy, so nothing of the old test is left (no second camera rig, mover or player); the status bar says why.
     *
     * @return false when Test As was not changed (the same choice, or the change was refused)
     */
    public static boolean choose(EditorState editorState, PlayModeController play, PlayAs playAs) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(play, "play cannot be null");
        GameGenres genres = play.getProfileStep().getProfiles().getGenres();
        boolean running = !play.isStopped();
        if (running && Objects.equals(play.getAuthoredScene() == null ? null : play.getAuthoredScene().getPlayAs(), playAs)) {
            return false;
        }
        if (running) {
            play.stop();
        }
        boolean changed = editorState.setPlayAs(playAs);
        Scene scene = editorState.getActiveScene();
        String what = scene == null ? "" : playAs == null ? AS_SCENE_PREFIX.trim() + " "
            + pairLabel(genres, scene.getGameGenre(), GameModeProfile.resolve(scene)) : label(genres, playAs,
            GameModeProfile.resolve(scene));
        if (running) {
            play.play();
            String result = editorState.getStatusMessage();
            editorState.setStatusMessage("Test restarted as " + what + " (Play makes the physics and the player's controller when it "
                + "starts). " + (result == null ? "" : result), editorState.isStatusError());
        } else if (changed) {
            editorState.setStatusMessage("Test As: " + what + ". Play tests the scene as this; the scene, its game mode and the "
                + "editor's view are not changed.", false);
        }
        return changed;
    }

    /**
     * Reads a Test As written as {@code <genre>:<2d|2.5d|3d>}, or {@code scene} for "as the scene" (null).
     *
     * @throws IllegalArgumentException for anything else
     */
    public static PlayAs parse(String text) {
        Objects.requireNonNull(text, "text cannot be null");
        String value = text.trim();
        if (value.equalsIgnoreCase("scene")) {
            return null;
        }
        int colon = value.lastIndexOf(':');
        GameMode mode = colon < 0 ? null : GameMode.fromFileValue(value.substring(colon + 1).toLowerCase(Locale.ROOT));
        if (mode == null) {
            throw new IllegalArgumentException("Test As is <genre>:<2d|2.5d|3d> or scene, not '" + text + "'");
        }
        return new PlayAs(value.substring(0, colon), mode);
    }

    private static String pairLabel(GameGenres genres, String genreId, GameMode mode) {
        String genre = genreId == null ? "no genre" : genres.find(genreId).map(GameGenre::label).orElse("'" + genreId + "'");
        return genre + " · " + mode.getLabel();
    }

    /** The projection a profile camera uses. */
    static CameraComponent.Projection projectionOf(GameTestProfile.CameraSetup.Kind kind) {
        return switch (kind) {
            case FOLLOW_2D, SIDE_ORTHOGRAPHIC -> CameraComponent.Projection.ORTHOGRAPHIC;
            case SIDE_FOLLOW, THIRD_PERSON, ISOMETRIC, FIRST_PERSON, BEHIND_FACING -> CameraComponent.Projection.PERSPECTIVE;
        };
    }

    /** A profile camera in a few words. */
    static String cameraName(GameTestProfile.CameraSetup.Kind kind) {
        return switch (kind) {
            case SIDE_ORTHOGRAPHIC -> "orthographic side view, following the player";
            case FOLLOW_2D -> "orthographic 2D view, following the player";
            case SIDE_FOLLOW -> "perspective side view, following the player";
            case THIRD_PERSON -> "perspective third-person camera behind the player";
            case ISOMETRIC -> "perspective isometric camera";
            case FIRST_PERSON -> "perspective first-person camera";
            case BEHIND_FACING -> "perspective camera over the shoulder";
        };
    }

    private static String projectionName(CameraComponent.Projection projection) {
        return projection == CameraComponent.Projection.ORTHOGRAPHIC ? "orthographic" : "perspective";
    }
}
