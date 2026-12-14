package io.github.ldev22live.gdxunity.engine.scene.lighting;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.scene.BaseComponent;

/**
 * Directional light component for simulating light from a distant source (e.g., sun).
 * Directional lights have a direction but no position, affecting all objects equally.
 *
 * <p>With {@link #isCastShadows()} the 3D renderer draws this light's shadows. Only one directional light
 * casts shadows at a time: the first enabled one that has it switched on.
 */
public class DirectionalLightComponent extends BaseComponent {
    /**
     * A direction whose length squared is within this of 1 is already a unit direction and is kept exactly as given. Normalising a
     * unit vector again changes its last digit, so a saved light would read back slightly different and the scene file would differ
     * after every save and reopen.
     */
    private static final float UNIT_LENGTH_TOLERANCE = 1e-5f;
    /** Default directional shadow depth bias matching SceneRenderer3D's pre-V04 bias. */
    public static final float DEFAULT_SHADOW_BIAS = 0.001f;
    /** Maximum configurable shadow depth bias. */
    public static final float MAX_SHADOW_BIAS = 0.05f;
    /** Maximum configurable shadow normal bias (in shadow-texel units). */
    public static final float MAX_SHADOW_NORMAL_BIAS = 10f;
    /** Maximum configurable shadow distance in world units. */
    public static final float MAX_SHADOW_DISTANCE = 20000f;

    private final Vector3 direction = new Vector3(0f, -1f, -0.5f).nor();
    private Color color = new Color(1f, 1f, 1f, 1f);
    private float intensity = 1.0f;
    private boolean castShadows = true;
    private float shadowDistance = 0f;
    private float shadowBias = DEFAULT_SHADOW_BIAS;
    private float shadowNormalBias = 0f;
    private int shadowMapResolution = 0;
    private boolean softShadows = true;

    public DirectionalLightComponent() {
        super();
    }

    /**
     * Gets the light direction vector (normalized).
     */
    public Vector3 getDirection() {
        return new Vector3(direction);
    }

    /**
     * Sets the light direction vector. Will be normalized.
     */
    public void setDirection(Vector3 direction) {
        if (direction != null && !direction.isZero()) {
            this.direction.set(direction);
            normalizeUnlessUnit();
        }
    }

    /**
     * Sets the light direction by components. Will be normalized.
     */
    public void setDirection(float x, float y, float z) {
        this.direction.set(x, y, z);
        normalizeUnlessUnit();
    }

    private void normalizeUnlessUnit() {
        if (Math.abs(direction.len2() - 1f) > UNIT_LENGTH_TOLERANCE) {
            direction.nor();
        }
    }

    /**
     * Gets the light color.
     */
    public Color getColor() {
        return new Color(color);
    }

    /**
     * Sets the light color.
     */
    public void setColor(Color color) {
        if (color != null) {
            this.color.set(color);
        }
    }

    /**
     * Gets the light intensity multiplier.
     */
    public float getIntensity() {
        return intensity;
    }

    /**
     * Sets the light intensity multiplier.
     */
    public void setIntensity(float intensity) {
        this.intensity = Math.max(0f, intensity);
    }

    /**
     * Whether this light casts shadows in the 3D view. Default true.
     */
    public boolean isCastShadows() {
        return castShadows;
    }

    /**
     * Sets whether this light casts shadows in the 3D view.
     */
    public void setCastShadows(boolean castShadows) {
        this.castShadows = castShadows;
    }

    /** Shadow coverage width in world units; {@code 0} defers to the renderer / quality default. */
    public float getShadowDistance() {
        return shadowDistance;
    }

    /** Sets the shadow coverage width ({@code 0} = renderer default, or positive up to {@value #MAX_SHADOW_DISTANCE}). */
    public void setShadowDistance(float shadowDistance) {
        if (!Float.isFinite(shadowDistance) || shadowDistance < 0f || shadowDistance > MAX_SHADOW_DISTANCE) {
            throw new IllegalArgumentException("shadowDistance must be in [0, " + MAX_SHADOW_DISTANCE + "]: " + shadowDistance);
        }
        this.shadowDistance = shadowDistance;
    }

    /** Shadow depth bias preventing shadow acne. Default {@value #DEFAULT_SHADOW_BIAS}. */
    public float getShadowBias() {
        return shadowBias;
    }

    /** Sets the shadow depth bias in {@code [0, MAX_SHADOW_BIAS]}. */
    public void setShadowBias(float shadowBias) {
        if (!Float.isFinite(shadowBias) || shadowBias < 0f || shadowBias > MAX_SHADOW_BIAS) {
            throw new IllegalArgumentException("shadowBias must be in [0, " + MAX_SHADOW_BIAS + "]: " + shadowBias);
        }
        this.shadowBias = shadowBias;
    }

    /** Shadow normal bias in texel-scaled depth units preventing grazing-angle acne. Default {@code 0}. */
    public float getShadowNormalBias() {
        return shadowNormalBias;
    }

    /** Sets the shadow normal bias in {@code [0, MAX_SHADOW_NORMAL_BIAS]}. */
    public void setShadowNormalBias(float shadowNormalBias) {
        if (!Float.isFinite(shadowNormalBias) || shadowNormalBias < 0f || shadowNormalBias > MAX_SHADOW_NORMAL_BIAS) {
            throw new IllegalArgumentException("shadowNormalBias must be in [0, " + MAX_SHADOW_NORMAL_BIAS + "]: " + shadowNormalBias);
        }
        this.shadowNormalBias = shadowNormalBias;
    }

    /** Explicit shadow-map width in texels ({@code 0} = follow {@code RenderQuality3D}, or 512/1024/2048/4096). */
    public int getShadowMapResolution() {
        return shadowMapResolution;
    }

    /** Sets explicit shadow-map resolution ({@code 0} = automatic from quality preset, or power-of-two 512..4096). */
    public void setShadowMapResolution(int resolution) {
        if (resolution != 0 && resolution != 512 && resolution != 1024 && resolution != 2048 && resolution != 4096) {
            throw new IllegalArgumentException("shadowMapResolution must be 0, 512, 1024, 2048, or 4096: " + resolution);
        }
        this.shadowMapResolution = resolution;
    }

    /** Whether percentage-closer filtering (PCF) soft shadows are enabled for this light. Default {@code true}. */
    public boolean isSoftShadows() {
        return softShadows;
    }

    public void setSoftShadows(boolean softShadows) {
        this.softShadows = softShadows;
    }

    /** Returns an independent copy of this component's settings (including enabled state). */
    public DirectionalLightComponent copy() {
        DirectionalLightComponent copy = new DirectionalLightComponent();
        copy.set(this);
        return copy;
    }

    /** Copies all settings from {@code other}. */
    public void set(DirectionalLightComponent other) {
        if (other == null) {
            throw new IllegalArgumentException("other cannot be null");
        }
        this.direction.set(other.direction);
        this.color.set(other.color);
        this.intensity = other.intensity;
        this.castShadows = other.castShadows;
        this.shadowDistance = other.shadowDistance;
        this.shadowBias = other.shadowBias;
        this.shadowNormalBias = other.shadowNormalBias;
        this.shadowMapResolution = other.shadowMapResolution;
        this.softShadows = other.softShadows;
        setEnabled(other.isEnabled());
    }
}
