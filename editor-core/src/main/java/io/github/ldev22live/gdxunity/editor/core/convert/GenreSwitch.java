package io.github.ldev22live.gdxunity.editor.core.convert;

import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.play.GenreChoices;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenre;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import java.io.File;
import java.util.Objects;
import java.util.Optional;

/**
 * What choosing a genre in the Game Genre drop-down does (TD-120): the scene ends up drawn the way the genre is made. A genre has a
 * game mode it is made in ({@link GameGenres#defaultMode}); the game mode decides the renderer and physics (TD-067). When the open
 * scene is already in that mode, or the genre has none, only the genre is set, as before. Otherwise the scene is never changed in
 * place: choosing 2D Platformer on a 3D or 2.5D scene opens a 2D Platformer version of it (an up-to-date earlier conversion, or a new
 * one, TD-119); choosing a 3D genre on a converted scene opens the original it came from; and where no conversion exists the genre is
 * set and the message says the scene keeps its mode, instead of pretending the rendering changed.
 */
public final class GenreSwitch {
    /** What a choice does. */
    public enum Action {
        /** The scene is in the genre's mode already, or the genre has none: only the genre is set. */
        SET_GENRE,
        /** Makes a new 2D Platformer version of the scene and opens it. */
        CONVERT,
        /** Opens the 2D Platformer version made earlier from the scene as it is now. */
        OPEN_CONVERSION,
        /** The scene was made by a conversion: opens the original, then sets the genre there. */
        OPEN_ORIGINAL,
        /** The genre is made in another mode, but there is no conversion to it: the genre is set, the mode stays. */
        NO_CONVERSION
    }

    /**
     * A choice's outcome before it is carried out.
     *
     * @param action     what happens
     * @param targetMode the mode the genre is made in; null when it has none
     * @param conversion the earlier conversion to open, for {@link Action#OPEN_CONVERSION}; null otherwise
     */
    public record Plan(Action action, GameMode targetMode, File conversion) {
        public Plan {
            Objects.requireNonNull(action, "action cannot be null");
        }
    }

    private final EditorState editorState;
    private final GameGenres genres;
    private final GenreConversionService conversions;

    public GenreSwitch(EditorState editorState, GameGenres genres, GenreConversionService conversions) {
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.genres = Objects.requireNonNull(genres, "genres cannot be null");
        this.conversions = Objects.requireNonNull(conversions, "conversions cannot be null");
    }

    /** What choosing {@code genreId} (null for none) would do in the open scene. */
    public Plan plan(String genreId) {
        Scene scene = editorState.getActiveScene();
        Optional<GameMode> target = genres.defaultMode(genreId);
        if (scene == null || target.isEmpty() || target.get() == scene.getGameMode()) {
            return new Plan(Action.SET_GENRE, target.orElse(null), null);
        }
        if (target.get() != GameMode.MODE_2D && conversions.openRecord().isPresent()) {
            return new Plan(Action.OPEN_ORIGINAL, target.get(), null);
        }
        if (target.get() == GameMode.MODE_2D && GameGenres.PLATFORMER.equals(genreId)) {
            Optional<File> earlier = conversions.findConversion(genreId, GameMode.MODE_2D);
            return earlier.map(file -> new Plan(Action.OPEN_CONVERSION, GameMode.MODE_2D, file))
                .orElseGet(() -> new Plan(Action.CONVERT, GameMode.MODE_2D, null));
        }
        return new Plan(Action.NO_CONVERSION, target.get(), null);
    }

    /**
     * Chooses {@code genreId} for the open scene, as {@link #plan} says; every outcome is a status message.
     *
     * @return whether the genre or the open scene changed; false when the choice was refused (during Play, unsaved changes)
     */
    public boolean choose(String genreId) {
        if (editorState.isPlayModeActive()) {
            // Refused with the editor's own message; the drop-down is locked during Play anyway
            return editorState.setGameGenre(genreId);
        }
        Plan plan = plan(genreId);
        String label = genres.find(genreId).map(GameGenre::label).orElse(String.valueOf(genreId));
        switch (plan.action()) {
            case SET_GENRE:
                return GenreChoices.choose(editorState, genres, genreId);
            case CONVERT:
                if (conversions.convertToPlatformer2D().isEmpty()) {
                    return false;
                }
                prefix(label + " is made in 2D, so this is a 2D Platformer version of the scene. ");
                return true;
            case OPEN_CONVERSION:
                return conversions.openConversion(plan.conversion());
            case OPEN_ORIGINAL:
                return openOriginal(genreId, label, plan.targetMode());
            case NO_CONVERSION:
            default:
                return setWithoutConversion(genreId, label, plan.targetMode());
        }
    }

    private boolean openOriginal(String genreId, String label, GameMode target) {
        if (!conversions.openOriginal()) {
            return false;
        }
        String opened = editorState.getStatusMessage();
        if (!Objects.equals(genreId, editorState.getGameGenre())) {
            GenreChoices.choose(editorState, genres, genreId);
        }
        GameMode mode = editorState.getGameMode();
        String note = mode == target ? "" : " It is built in " + mode.getLabel() + ", not " + target.getLabel() + "; Game Mode can change "
            + "that.";
        editorState.setStatusMessage(label + " is made in " + target.getLabel() + ", so the original scene is open again. " + opened
            + note, false);
        return true;
    }

    private boolean setWithoutConversion(String genreId, String label, GameMode target) {
        GameMode mode = editorState.getGameMode();
        if (!GenreChoices.choose(editorState, genres, genreId)) {
            return false;
        }
        editorState.setStatusMessage(editorState.getStatusMessage() + " " + label + " is made in " + target.getLabel() + ", but there is "
            + "no conversion from " + mode.getLabel() + " to " + target.getLabel() + " yet, so the scene is still drawn in "
            + mode.getLabel() + ".", false);
        return true;
    }

    private void prefix(String text) {
        editorState.setStatusMessage(text + editorState.getStatusMessage(), false);
    }
}
