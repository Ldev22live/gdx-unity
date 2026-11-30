package io.github.ldev22live.gdxunity.editor.core.gizmo;

/**
 * Transform and placement snapping settings (roadmap V02).
 *
 * <p>Operates independently of viewport grid visibility so authors can snap transforms with the grid hidden or
 * inspect the grid while moving freely.
 */
public final class TransformSnapSettings {
    /** Default world-unit increment when translation snapping is enabled. */
    public static final float DEFAULT_TRANSLATION_STEP = 10f;
    /** Default angular increment in degrees when rotation snapping is enabled. */
    public static final float DEFAULT_ROTATION_STEP_DEGREES = 15f;
    /** Default scale increment when scale snapping is enabled. */
    public static final float DEFAULT_SCALE_STEP = 0.1f;

    private boolean enabled;
    private float translationStep = DEFAULT_TRANSLATION_STEP;
    private float rotationStepDegrees = DEFAULT_ROTATION_STEP_DEGREES;
    private float scaleStep = DEFAULT_SCALE_STEP;

    /** Whether transform and object placement snapping is currently active. */
    public boolean isEnabled() {
        return enabled;
    }

    /** Enables or disables transform and placement snapping without affecting viewport grid visibility. */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** Toggles snapping and returns the new state. */
    public boolean toggle() {
        enabled = !enabled;
        return enabled;
    }

    /** World-unit increment for move gizmos and object placement. */
    public float getTranslationStep() {
        return translationStep;
    }

    /** Sets the world-unit translation increment (must be positive and finite). */
    public void setTranslationStep(float translationStep) {
        this.translationStep = requirePositive("translationStep", translationStep);
    }

    /** Angular increment in degrees for rotate gizmos. */
    public float getRotationStepDegrees() {
        return rotationStepDegrees;
    }

    /** Sets the angular increment in degrees (must be positive and finite). */
    public void setRotationStepDegrees(float rotationStepDegrees) {
        this.rotationStepDegrees = requirePositive("rotationStepDegrees", rotationStepDegrees);
    }

    /** Increment for scale gizmos. */
    public float getScaleStep() {
        return scaleStep;
    }

    /** Sets the scale increment (must be positive and finite). */
    public void setScaleStep(float scaleStep) {
        this.scaleStep = requirePositive("scaleStep", scaleStep);
    }

    /** Snaps {@code value} to the nearest multiple of {@link #getTranslationStep()} when enabled, else returns it unchanged. */
    public float snapTranslation(float value) {
        return enabled ? snap(value, translationStep) : value;
    }

    /** Snaps {@code angleDegrees} to the nearest multiple of {@link #getRotationStepDegrees()} when enabled. */
    public float snapAngleDegrees(float angleDegrees) {
        return enabled ? snap(angleDegrees, rotationStepDegrees) : angleDegrees;
    }

    /** Snaps {@code scale} to the nearest multiple of {@link #getScaleStep()} (clamped above {@link TransformGizmoMath#MIN_SCALE}) when enabled. */
    public float snapScale(float scale) {
        if (!enabled) {
            return scale;
        }
        return Math.max(TransformGizmoMath.MIN_SCALE, snap(scale, scaleStep));
    }

    private static float snap(float value, float step) {
        return Math.round(value / step) * step;
    }

    private static float requirePositive(String name, float value) {
        if (!Float.isFinite(value) || value <= 0f) {
            throw new IllegalArgumentException(name + " must be positive and finite, got: " + value);
        }
        return value;
    }
}
