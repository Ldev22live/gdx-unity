package io.github.ldev22live.gdxunity.engine.scene.play;

import io.github.ldev22live.gdxunity.engine.scene.GameMode;

import java.util.Objects;

/**
 * The genre and game mode a scene is tested as (TD-118), kept apart from the scene's own genre and game mode. The scene's game mode
 * stays what the world is built as, and the editor's view follows it; Play uses this pair instead, on the copy it runs, so the
 * authored scene is never changed by it. Saved with the scene as {@code "playAs": {"genre": ..., "mode": ...}}; a scene without it
 * plays as its own genre and mode.
 *
 * @param genreId the genre's id, lower-case words joined by hyphens
 * @param mode    the mode to play as
 */
public record PlayAs(String genreId, GameMode mode) {
    public PlayAs {
        Objects.requireNonNull(genreId, "genreId cannot be null");
        Objects.requireNonNull(mode, "mode cannot be null");
        if (!genreId.matches("[a-z0-9]+(-[a-z0-9]+)*")) {
            throw new IllegalArgumentException("A genre id is lower case words joined by hyphens, not '" + genreId + "'");
        }
    }
}
