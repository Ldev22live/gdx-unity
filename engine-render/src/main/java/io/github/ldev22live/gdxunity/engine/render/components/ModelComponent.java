package io.github.ldev22live.gdxunity.engine.render.components;

import com.badlogic.gdx.math.collision.BoundingBox;
import io.github.ldev22live.gdxunity.engine.scene.BaseComponent;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Shows an imported glTF model (TD-030) and plays one of its own animations, such as a skeletal walk cycle.
 *
 * <p>The scene stores the asset path and playback settings. The renderer loads the file and reports what it found
 * through {@link #setModelInfo}: clip names and lengths, and the model's bounds. Playback advances during play
 * ({@link #onUpdate}); in the editor the pose follows {@link #getTime()}, which the Timeline sets while previewing.
 */
public class ModelComponent extends BaseComponent {

    /** glTF files are in metres; scenes use 100 units per metre (the 3D physics scale, TD-028). */
    public static final float DEFAULT_IMPORT_SCALE = 100f;

    /** What the renderer learned from the loaded file; {@link #NONE} until it has been loaded. */
    public record ModelInfo(Map<String, Float> animationDurations, BoundingBox bounds, int boneCount, String error) {
        public static final ModelInfo NONE = new ModelInfo(Map.of(), null, 0, null);

        public ModelInfo {
            animationDurations = Map.copyOf(Objects.requireNonNull(animationDurations, "animationDurations cannot be null"));
        }

        public static ModelInfo failed(String error) {
            return new ModelInfo(Map.of(), null, 0, Objects.requireNonNull(error, "error cannot be null"));
        }

        /** Clip names, sorted. */
        public List<String> animationNames() {
            return animationDurations.keySet().stream().sorted().toList();
        }
    }

    private String modelPath;
    private float importScale = DEFAULT_IMPORT_SCALE;
    private String animation;
    private boolean loop = true;
    private boolean playOnStart = true;
    private float speed = 1f;
    private boolean castShadows = true;
    private boolean receiveShadows = true;

    private float time;
    private boolean playing;
    private ModelInfo info = ModelInfo.NONE;

    /** The clip being faded out by {@link #crossFadeTo}, or null when no fade runs. Not saved. */
    private String fadeFrom;
    private float fadeFromTime;
    private float fadeFromSpeed;
    private boolean fadeFromLoop;
    private float fadeLength;
    private float fadeElapsed;

    public ModelComponent(String modelPath) {
        setModelPath(modelPath);
    }

    /** Asset path of the {@code .gltf} or {@code .glb} file, relative to the asset root. */
    public String getModelPath() {
        return modelPath;
    }

    public void setModelPath(String modelPath) {
        Objects.requireNonNull(modelPath, "modelPath cannot be null");
        if (modelPath.isBlank()) {
            throw new IllegalArgumentException("modelPath cannot be blank");
        }
        if (!modelPath.equals(this.modelPath)) {
            this.modelPath = modelPath;
            this.info = ModelInfo.NONE;
            this.time = 0f;
        }
    }

    /** Scene units per model unit. */
    public float getImportScale() {
        return importScale;
    }

    public void setImportScale(float importScale) {
        if (!(importScale > 0f) || Float.isInfinite(importScale)) {
            throw new IllegalArgumentException("importScale must be positive, got: " + importScale);
        }
        this.importScale = importScale;
    }

    /** Name of the model's clip to show, or null for the rest pose. */
    public String getAnimation() {
        return animation;
    }

    /** Shows {@code animation} at once, from its start; a running {@link #crossFadeTo} fade ends. */
    public void setAnimation(String animation) {
        String clean = (animation == null || animation.isBlank()) ? null : animation;
        if (!Objects.equals(clean, this.animation)) {
            this.animation = clean;
            this.time = 0f;
        }
        fadeFrom = null;
    }

    /**
     * Changes to {@code animation} from its start, blending from the pose of the clip shown now over {@code seconds} so the change
     * does not snap (TD-121). The clip faded out keeps playing at its own speed while it fades. With no clip shown now, or
     * {@code seconds} not above 0, it is {@link #setAnimation}. Choosing the clip already shown does nothing.
     *
     * @throws IllegalArgumentException when {@code seconds} is not finite
     */
    public void crossFadeTo(String animation, float seconds) {
        if (!Float.isFinite(seconds)) {
            throw new IllegalArgumentException("seconds must be finite, got: " + seconds);
        }
        String clean = (animation == null || animation.isBlank()) ? null : animation;
        if (Objects.equals(clean, this.animation)) {
            return;
        }
        if (this.animation == null || clean == null || !(seconds > 0f)) {
            setAnimation(clean);
            return;
        }
        fadeFrom = this.animation;
        fadeFromTime = time;
        fadeFromSpeed = speed;
        fadeFromLoop = loop;
        fadeLength = seconds;
        fadeElapsed = 0f;
        this.animation = clean;
        this.time = 0f;
    }

    /** The clip being faded out, or null when no fade runs. */
    public String getFadeFromAnimation() {
        return fadeFrom;
    }

    /** Position in the clip being faded out, in seconds; meaningful only while {@link #getFadeFromAnimation()} is not null. */
    public float getFadeFromTime() {
        return fadeFromTime;
    }

    /** How much of the pose is the current clip, from 0 when a fade starts to 1 when it ends (1 when no fade runs). */
    public float getFadeWeight() {
        return fadeFrom == null ? 1f : Math.min(1f, fadeElapsed / fadeLength);
    }

    public boolean isLoop() {
        return loop;
    }

    public void setLoop(boolean loop) {
        this.loop = loop;
    }

    public boolean isPlayOnStart() {
        return playOnStart;
    }

    public void setPlayOnStart(boolean playOnStart) {
        this.playOnStart = playOnStart;
    }

    /** Playback rate; negative plays backwards. */
    public float getSpeed() {
        return speed;
    }

    public void setSpeed(float speed) {
        if (!Float.isFinite(speed)) {
            throw new IllegalArgumentException("speed must be finite, got: " + speed);
        }
        this.speed = speed;
    }

    /** Position in the current clip, in seconds. Not saved. */
    public float getTime() {
        return time;
    }

    /** Sets the clip position; it is wrapped (loop) or clamped to the clip once the clip's length is known. */
    public void setTime(float time) {
        if (!Float.isFinite(time)) {
            throw new IllegalArgumentException("time must be finite, got: " + time);
        }
        this.time = fitTime(time);
    }

    public boolean isPlaying() {
        return playing;
    }

    public void setPlaying(boolean playing) {
        this.playing = playing;
    }

    public ModelInfo getModelInfo() {
        return info;
    }

    /** Called by the renderer after loading (or failing to load) {@link #getModelPath()}. */
    public void setModelInfo(ModelInfo info) {
        this.info = Objects.requireNonNull(info, "info cannot be null");
        this.time = fitTime(time);
    }

    /** Length of the selected clip in seconds, or 0 when there is none or the model is not loaded yet. */
    public float getAnimationDuration() {
        if (animation == null) {
            return 0f;
        }
        Float duration = info.animationDurations().get(animation);
        return duration == null ? 0f : duration;
    }

    @Override
    public void onStart() {
        super.onStart();
        playing = playOnStart && animation != null;
    }

    @Override
    public void onUpdate(float deltaTime) {
        advanceFade(deltaTime);
        if (!playing || animation == null) {
            return;
        }
        float duration = getAnimationDuration();
        if (duration <= 0f) {
            return;
        }
        float next = time + deltaTime * speed;
        if (!loop && (next >= duration || next <= 0f)) {
            playing = false;
        }
        time = fitTime(next);
    }

    /** Moves the faded-out clip on at its own speed and ends the fade when it is over. */
    private void advanceFade(float deltaTime) {
        if (fadeFrom == null) {
            return;
        }
        fadeElapsed += deltaTime;
        if (fadeElapsed >= fadeLength) {
            fadeFrom = null;
            return;
        }
        Float duration = info.animationDurations().get(fadeFrom);
        float next = fadeFromTime + deltaTime * fadeFromSpeed;
        if (duration == null || duration <= 0f) {
            fadeFromTime = next;
        } else if (fadeFromLoop) {
            float wrapped = next % duration;
            fadeFromTime = wrapped < 0f ? wrapped + duration : wrapped;
        } else {
            fadeFromTime = Math.max(0f, Math.min(duration, next));
        }
    }

    private float fitTime(float t) {
        float duration = getAnimationDuration();
        if (duration <= 0f) {
            return t;
        }
        if (loop) {
            float wrapped = t % duration;
            return wrapped < 0f ? wrapped + duration : wrapped;
        }
        return Math.max(0f, Math.min(duration, t));
    }

    /** Whether this model casts shadows into the directional shadow map (V04). Default true. */
    public boolean isCastShadows() {
        return castShadows;
    }

    public void setCastShadows(boolean castShadows) {
        this.castShadows = castShadows;
    }

    /** Whether this model receives directional shadows (V04). Default true. */
    public boolean isReceiveShadows() {
        return receiveShadows;
    }

    public void setReceiveShadows(boolean receiveShadows) {
        this.receiveShadows = receiveShadows;
    }
}
