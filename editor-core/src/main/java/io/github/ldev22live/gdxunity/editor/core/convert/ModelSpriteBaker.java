package io.github.ldev22live.gdxunity.editor.core.convert;

import io.github.ldev22live.gdxunity.engine.sprite.SpriteDocument;
import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * Draws a project's 3D model, seen level from the side with an orthographic camera, into the frames of a 2D sprite (TD-119). The
 * editor's implementation needs a GL context; a conversion only asks for sprites through this interface, so it stays headless.
 */
public interface ModelSpriteBaker {

    /**
     * One animation of the model drawn as a sprite tag.
     *
     * @param tag       the sprite tag's name
     * @param animation the model's animation, or null for its rest pose
     * @param frames    how many frames, evenly over the animation's length (1 for a still pose)
     * @param frameMs   how long each frame shows, milliseconds
     * @param startAt   where in the animation the first frame is, 0 to 1 of its length (a still pose from a running animation)
     */
    record Clip(String tag, String animation, int frames, int frameMs, float startAt) {
        public Clip {
            Objects.requireNonNull(tag, "tag cannot be null");
            if (frames < 1 || frameMs < 1 || !(startAt >= 0f && startAt <= 1f)) {
                throw new IllegalArgumentException("Bad clip " + tag + ": " + frames + " frames of " + frameMs + " ms from " + startAt);
            }
        }
    }

    /**
     * What to bake.
     *
     * @param modelPath          the model, relative to the project's assets
     * @param worldUnitsPerModel how many world units (centimetres) one model unit is in the source scene: the import scale times
     *                           the entity's scale
     * @param worldUnitsPerPixel how many world units one sprite pixel shows
     * @param yawDegrees         from where the model is seen (see {@code ModelPreview.renderSide})
     * @param clips              the tags to draw, in frame order
     */
    record Request(String modelPath, float worldUnitsPerModel, float worldUnitsPerPixel, float yawDegrees, List<Clip> clips) {
        public Request {
            Objects.requireNonNull(modelPath, "modelPath cannot be null");
            clips = List.copyOf(clips);
            if (clips.isEmpty() || !(worldUnitsPerModel > 0f) || !(worldUnitsPerPixel > 0f)) {
                throw new IllegalArgumentException("Bad bake request for " + modelPath + ": " + worldUnitsPerModel + ", "
                    + worldUnitsPerPixel + ", " + clips.size() + " clips");
            }
        }
    }

    /**
     * A baked sprite.
     *
     * @param sprite        the frames, with one tag per clip
     * @param footRow       pixel rows between the bottom of the canvas and the model's lowest point (where it stands)
     * @param worldUnitsPerPixel as requested: the sprite is shown at its pixel size times this
     */
    record Result(SpriteDocument sprite, int footRow, float worldUnitsPerPixel) {
        public Result {
            Objects.requireNonNull(sprite, "sprite cannot be null");
        }
    }

    /**
     * @throws IOException when the model cannot be read or has no animation a clip names
     */
    Result bake(Request request) throws IOException;

    /**
     * The names of the model's animations, so a conversion can pick its idle, run and jump and record what is missing.
     *
     * @throws IOException when the model cannot be read
     */
    List<String> animationNames(String modelPath) throws IOException;
}
