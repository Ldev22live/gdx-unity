package io.github.ldev22live.gdxunity.engine.scene.lighting;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.scene.BaseComponent;

import java.util.Objects;

/**
 * Spotlight component casting a directional cone of light from its entity's world position (V04, TD-113).
 *
 * <p>Uses glTF {@code KHR_lights_punctual} inner/outer cone angle semantics so desktop ({@code gdx-gltf}) and web
 * ({@code engine-babylon}) share consistent spotlight attenuation.
 */
public class SpotLightComponent extends BaseComponent {
    private static final float UNIT_LENGTH_TOLERANCE = 1e-5f;
    /** Default effective spotlight reach in world units (8 m at 100 units per metre). */
    public static final float DEFAULT_RANGE = 800f;
    /** Default full-brightness inner cone half-angle in degrees. */
    public static final float DEFAULT_INNER_ANGLE = 20f;
    /** Default outer cutoff cone half-angle in degrees. */
    public static final float DEFAULT_OUTER_ANGLE = 35f;
    /** Default distance falloff multiplier (1 = physical inverse-square scaled to range). */
    public static final float DEFAULT_ATTENUATION = 1.0f;
    /** Maximum valid outer cone half-angle in degrees. */
    public static final float MAX_OUTER_ANGLE = 89f;

    private final Vector3 direction = new Vector3(0f, -1f, 0f);
    private final Color color = new Color(1f, 0.96f, 0.88f, 1f);
    private float intensity = 2.0f;
    private float range = DEFAULT_RANGE;
    private float attenuation = DEFAULT_ATTENUATION;
    private float innerAngleDegrees = DEFAULT_INNER_ANGLE;
    private float outerAngleDegrees = DEFAULT_OUTER_ANGLE;
    private boolean castShadows = false;

    public SpotLightComponent() {
        super();
    }

    /** Normalized local/world spotlight aim direction (a copy). */
    public Vector3 getDirection() {
        return new Vector3(direction);
    }

    /** Sets the spotlight aim direction; normalized unless already unit length. */
    public void setDirection(Vector3 direction) {
        if (direction != null && !direction.isZero()) {
            this.direction.set(direction);
            normalizeUnlessUnit();
        }
    }

    /** Sets the spotlight aim direction by components. */
    public void setDirection(float x, float y, float z) {
        if (x == 0f && y == 0f && z == 0f) {
            throw new IllegalArgumentException("SpotLight direction cannot be zero");
        }
        this.direction.set(x, y, z);
        normalizeUnlessUnit();
    }

    private void normalizeUnlessUnit() {
        if (Math.abs(direction.len2() - 1f) > UNIT_LENGTH_TOLERANCE) {
            direction.nor();
        }
    }

    /** Spotlight sRGB colour (a copy). */
    public Color getColor() {
        return new Color(color);
    }

    /** Sets the spotlight sRGB colour. */
    public void setColor(Color color) {
        this.color.set(Objects.requireNonNull(color, "color cannot be null"));
    }

    /** Luminous intensity multiplier (>= 0). */
    public float getIntensity() {
        return intensity;
    }

    /** Sets the luminous intensity multiplier. */
    public void setIntensity(float intensity) {
        if (!(intensity >= 0f) || Float.isInfinite(intensity)) {
            throw new IllegalArgumentException("SpotLight intensity must be a finite value >= 0: " + intensity);
        }
        this.intensity = intensity;
    }

    /** Effective reach in world units (>= 0.1). */
    public float getRange() {
        return range;
    }

    /** Sets the effective reach in world units. */
    public void setRange(float range) {
        if (!(range >= 0.1f) || Float.isInfinite(range)) {
            throw new IllegalArgumentException("SpotLight range must be a finite value >= 0.1: " + range);
        }
        this.range = range;
    }

    /** Distance attenuation rate (>= 0.05; 1.0 = standard falloff). */
    public float getAttenuation() {
        return attenuation;
    }

    /** Sets the distance attenuation rate. */
    public void setAttenuation(float attenuation) {
        if (!(attenuation >= 0.05f) || Float.isInfinite(attenuation)) {
            throw new IllegalArgumentException("SpotLight attenuation must be a finite value >= 0.05: " + attenuation);
        }
        this.attenuation = attenuation;
    }

    /** Inner full-intensity cone half-angle in degrees. */
    public float getInnerAngleDegrees() {
        return innerAngleDegrees;
    }

    /** Outer cutoff cone half-angle in degrees. */
    public float getOuterAngleDegrees() {
        return outerAngleDegrees;
    }

    /**
     * Sets inner and outer cone half-angles in degrees.
     *
     * @throws IllegalArgumentException if angles are outside {@code 0 <= inner < outer <= 89}
     */
    public void setConeAngles(float innerDegrees, float outerDegrees) {
        if (!Float.isFinite(innerDegrees) || !Float.isFinite(outerDegrees)
            || innerDegrees < 0f || outerDegrees <= innerDegrees || outerDegrees > MAX_OUTER_ANGLE) {
            throw new IllegalArgumentException(
                "SpotLight cone angles require 0 <= inner < outer <= " + MAX_OUTER_ANGLE
                    + ", got inner=" + innerDegrees + ", outer=" + outerDegrees);
        }
        this.innerAngleDegrees = innerDegrees;
        this.outerAngleDegrees = outerDegrees;
    }

    /** Sets inner cone half-angle, clamping strictly below the current outer angle. */
    public void setInnerAngleDegrees(float innerDegrees) {
        if (!Float.isFinite(innerDegrees) || innerDegrees < 0f || innerDegrees >= outerAngleDegrees) {
            throw new IllegalArgumentException(
                "SpotLight innerAngleDegrees must be in [0, " + outerAngleDegrees + "): " + innerDegrees);
        }
        this.innerAngleDegrees = innerDegrees;
    }

    /** Sets outer cone half-angle, requiring strictly greater than the current inner angle. */
    public void setOuterAngleDegrees(float outerDegrees) {
        if (!Float.isFinite(outerDegrees) || outerDegrees <= innerAngleDegrees || outerDegrees > MAX_OUTER_ANGLE) {
            throw new IllegalArgumentException(
                "SpotLight outerAngleDegrees must be in (" + innerAngleDegrees + ", " + MAX_OUTER_ANGLE + "]: " + outerDegrees);
        }
        this.outerAngleDegrees = outerDegrees;
    }

    /** Whether shadow casting is requested for this spotlight (preserved in scene data). */
    public boolean isCastShadows() {
        return castShadows;
    }

    public void setCastShadows(boolean castShadows) {
        this.castShadows = castShadows;
    }
}
