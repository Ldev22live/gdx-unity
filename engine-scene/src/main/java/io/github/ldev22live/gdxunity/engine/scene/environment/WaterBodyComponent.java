package io.github.ldev22live.gdxunity.engine.scene.environment;

import com.badlogic.gdx.graphics.Color;
import io.github.ldev22live.gdxunity.engine.scene.BaseComponent;

import java.util.Objects;

/**
 * A bounded body of water (roadmap M3.9 TD-090; V05 TD-113): a rectangular surface centred on the entity, level with
 * its position and turned with it, {@link #getWidth()} across its X axis and {@link #getLength()} along its Z axis
 * (the entity's scale applies too).
 *
 * <p><b>Visual-only boundary (V05-010):</b> water surfaces are rendered only; they do not collide, modify terrain
 * height, or apply buoyancy/swimming forces. The deep colour is stored in {@link #getColor()} (sRGB, alpha is
 * opacity) for backward compatibility with pre-V05 scenes, paired with optional V05 shoreline, shallow-water, normal
 * ripple, directional flow, foam, and Fresnel reflection properties. {@link WaterPreset} fills every look setting at
 * once.
 */
public class WaterBodyComponent extends BaseComponent {
    /** Largest width or length, in world units (10 km at 100 units per metre). */
    public static final float MAX_SIZE = 1_000_000f;
    /** Width and length of a new water body: 40 m at 100 units per metre. */
    public static final float DEFAULT_SIZE = 4000f;
    /** Maximum shoreline depth-transition distance, in world units. */
    public static final float MAX_DEPTH_TRANSITION = 10_000f;
    /** Maximum ripple normal strength. */
    public static final float MAX_NORMAL_STRENGTH = 2.0f;
    /** Maximum directional surface flow speed, in world units per second. */
    public static final float MAX_FLOW_SPEED = 5_000f;
    /** Maximum shoreline/crest foam intensity. */
    public static final float MAX_FOAM_INTENSITY = 2.0f;
    /** Maximum Fresnel environment reflection weight. */
    public static final float MAX_REFLECTION_STRENGTH = 1.5f;

    /** Default shallow-water tint for a calm lake (sRGB). */
    public static final Color DEFAULT_SHALLOW_COLOR = new Color(0.20f, 0.62f, 0.64f, 1f);
    /** Default vertical depth over which shallow water transitions to deep colour, in world units (1.8 m). */
    public static final float DEFAULT_DEPTH_TRANSITION = 180f;
    /** Default animated ripple normal strength. */
    public static final float DEFAULT_NORMAL_STRENGTH = 0.75f;
    /** Default normalized flow X component. */
    public static final float DEFAULT_FLOW_DIR_X = 1f;
    /** Default normalized flow Z component. */
    public static final float DEFAULT_FLOW_DIR_Z = 0f;
    /** Default surface flow speed, in world units per second. */
    public static final float DEFAULT_FLOW_SPEED = 24f;
    /** Default shoreline foam intensity. */
    public static final float DEFAULT_FOAM_INTENSITY = 0.60f;
    /** Default Fresnel environment reflection strength. */
    public static final float DEFAULT_REFLECTION_STRENGTH = 0.72f;

    private float width;
    private float length;
    private final Color color = new Color();
    private final Color shallowColor = new Color(DEFAULT_SHALLOW_COLOR);
    private float depthTransitionDistance = DEFAULT_DEPTH_TRANSITION;
    private float roughness;
    private float normalStrength = DEFAULT_NORMAL_STRENGTH;
    private float waveHeight;
    private float waveLength;
    private float waveSpeed;
    private float flowDirectionX = DEFAULT_FLOW_DIR_X;
    private float flowDirectionZ = DEFAULT_FLOW_DIR_Z;
    private float flowSpeed = DEFAULT_FLOW_SPEED;
    private float foamIntensity = DEFAULT_FOAM_INTENSITY;
    private float reflectionStrength = DEFAULT_REFLECTION_STRENGTH;
    private String presetId = WaterPreset.LAKE.name();
    private boolean planarReflection = false;

    /** A calm lake 40 m square ({@link WaterPreset#LAKE}). */
    public WaterBodyComponent() {
        setSize(DEFAULT_SIZE, DEFAULT_SIZE);
        WaterPreset.LAKE.applyTo(this);
    }

    /** Size across the entity's X axis, in world units. */
    public float getWidth() {
        return width;
    }

    /** Size along the entity's Z axis, in world units. */
    public float getLength() {
        return length;
    }

    /**
     * Sets the size of the surface.
     *
     * @throws IllegalArgumentException if either is not more than 0 or past {@link #MAX_SIZE}
     */
    public void setSize(float width, float length) {
        if (!(width > 0f && width <= MAX_SIZE) || !(length > 0f && length <= MAX_SIZE)) {
            throw new IllegalArgumentException("Water size must be within 0 and " + MAX_SIZE + ": " + width + " by " + length);
        }
        this.width = width;
        this.length = length;
    }

    /** Deep-water colour (a copy, sRGB); alpha is how opaque the water is. */
    public Color getColor() {
        return new Color(color);
    }

    /** Writes the deep-water colour into {@code out} and returns it; for per-frame use without allocating. */
    public Color getColor(Color out) {
        return out.set(color);
    }

    /** Sets the deep-water colour; alpha is how opaque the water is. */
    public void setColor(Color color) {
        Objects.requireNonNull(color, "color cannot be null");
        if (!(color.a >= 0f && color.a <= 1f) || !Float.isFinite(color.r) || !Float.isFinite(color.g) || !Float.isFinite(color.b)) {
            throw new IllegalArgumentException("Water colour must be finite with alpha within 0 and 1: " + color);
        }
        this.color.set(color);
    }

    /** Alias for {@link #getColor()} representing the deep-water colour. */
    public Color getDeepColor() {
        return getColor();
    }

    /** Sets deep-water RGB while keeping the current {@link #getOpacity()}. */
    public void setDeepColor(Color deep) {
        Objects.requireNonNull(deep, "deep cannot be null");
        float currentAlpha = this.color.a;
        this.color.set(deep.r, deep.g, deep.b, currentAlpha);
    }

    /** Opacity of the water surface (0 transparent to 1 opaque). */
    public float getOpacity() {
        return color.a;
    }

    /**
     * Sets the water surface opacity.
     *
     * @throws IllegalArgumentException if {@code opacity} is outside 0 to 1
     */
    public void setOpacity(float opacity) {
        if (!(opacity >= 0f && opacity <= 1f)) {
            throw new IllegalArgumentException("Opacity must be within 0 and 1: " + opacity);
        }
        this.color.a = opacity;
    }

    /** Shallow shoreline water colour (a copy, sRGB). */
    public Color getShallowColor() {
        return new Color(shallowColor);
    }

    /** Writes the shallow shoreline water colour into {@code out} without allocating. */
    public Color getShallowColor(Color out) {
        return out.set(shallowColor);
    }

    /** Sets the shallow shoreline water colour (sRGB; alpha forced to 1). */
    public void setShallowColor(Color shallow) {
        Objects.requireNonNull(shallow, "shallow cannot be null");
        if (!Float.isFinite(shallow.r) || !Float.isFinite(shallow.g) || !Float.isFinite(shallow.b)) {
            throw new IllegalArgumentException("Shallow colour must be finite: " + shallow);
        }
        this.shallowColor.set(shallow.r, shallow.g, shallow.b, 1f);
    }

    /** Vertical water depth, in world units, over which shallow tint transitions to deep colour. */
    public float getDepthTransitionDistance() {
        return depthTransitionDistance;
    }

    /**
     * Sets the shallow-to-deep depth transition distance.
     *
     * @throws IllegalArgumentException if outside {@code (0, MAX_DEPTH_TRANSITION]}
     */
    public void setDepthTransitionDistance(float distance) {
        if (!(distance > 0f && distance <= MAX_DEPTH_TRANSITION)) {
            throw new IllegalArgumentException("Depth transition distance must be within (0, " + MAX_DEPTH_TRANSITION + "]: " + distance);
        }
        this.depthTransitionDistance = distance;
    }

    /** 0 is a mirror, 1 is matte. */
    public float getRoughness() {
        return roughness;
    }

    /**
     * Sets how rough the surface is.
     *
     * @throws IllegalArgumentException if {@code roughness} is outside 0 to 1
     */
    public void setRoughness(float roughness) {
        if (!(roughness >= 0f && roughness <= 1f)) {
            throw new IllegalArgumentException("Roughness must be within 0 and 1: " + roughness);
        }
        this.roughness = roughness;
    }

    /** Strength of procedural ripple normal perturbation (0 flat to {@link #MAX_NORMAL_STRENGTH}). */
    public float getNormalStrength() {
        return normalStrength;
    }

    /**
     * Sets ripple normal strength.
     *
     * @throws IllegalArgumentException if outside {@code [0, MAX_NORMAL_STRENGTH]}
     */
    public void setNormalStrength(float normalStrength) {
        if (!(normalStrength >= 0f && normalStrength <= MAX_NORMAL_STRENGTH)) {
            throw new IllegalArgumentException("Normal strength must be within 0 and " + MAX_NORMAL_STRENGTH + ": " + normalStrength);
        }
        this.normalStrength = normalStrength;
    }

    /** How far, in world units, waves raise or lower the surface; 0 is still water. */
    public float getWaveHeight() {
        return waveHeight;
    }

    /** Distance, in world units, from one wave crest to the next. */
    public float getWaveLength() {
        return waveLength;
    }

    /** Wave frequency ({@code 1 / waveLength}, cycles per world unit). */
    public float getWaveFrequency() {
        return 1f / waveLength;
    }

    /** How fast waves travel, in world units per second. */
    public float getWaveSpeed() {
        return waveSpeed;
    }

    /**
     * Sets the waves.
     *
     * @throws IllegalArgumentException if {@code height} or {@code speed} is negative, {@code length} is not more
     *                                  than 0, or any is not finite
     */
    public void setWaves(float height, float length, float speed) {
        if (!(height >= 0f) || !Float.isFinite(height) || !(length > 0f) || !Float.isFinite(length)
            || !(speed >= 0f) || !Float.isFinite(speed)) {
            throw new IllegalArgumentException("Waves need height >= 0, length > 0 and speed >= 0: "
                + height + ", " + length + ", " + speed);
        }
        this.waveHeight = height;
        this.waveLength = length;
        this.waveSpeed = speed;
    }

    /** Normalized horizontal flow direction X component. */
    public float getFlowDirectionX() {
        return flowDirectionX;
    }

    /** Normalized horizontal flow direction Z component. */
    public float getFlowDirectionZ() {
        return flowDirectionZ;
    }

    /**
     * Sets the horizontal flow direction in entity XZ space and normalizes it.
     *
     * @throws IllegalArgumentException if {@code x} or {@code z} is non-finite or both are zero
     */
    public void setFlowDirection(float x, float z) {
        if (!Float.isFinite(x) || !Float.isFinite(z)) {
            throw new IllegalArgumentException("Flow direction must be finite: " + x + ", " + z);
        }
        float len = (float) Math.hypot(x, z);
        if (len < 1e-6f) {
            throw new IllegalArgumentException("Flow direction cannot be zero");
        }
        this.flowDirectionX = x / len;
        this.flowDirectionZ = z / len;
    }

    /** Directional surface flow speed in world units per second (0 for standing ripples). */
    public float getFlowSpeed() {
        return flowSpeed;
    }

    /**
     * Sets directional surface flow speed.
     *
     * @throws IllegalArgumentException if outside {@code [0, MAX_FLOW_SPEED]}
     */
    public void setFlowSpeed(float flowSpeed) {
        if (!(flowSpeed >= 0f && flowSpeed <= MAX_FLOW_SPEED)) {
            throw new IllegalArgumentException("Flow speed must be within 0 and " + MAX_FLOW_SPEED + ": " + flowSpeed);
        }
        this.flowSpeed = flowSpeed;
    }

    /** Shoreline and wave-crest foam intensity (0 off to {@link #MAX_FOAM_INTENSITY}). */
    public float getFoamIntensity() {
        return foamIntensity;
    }

    /**
     * Sets shoreline and wave-crest foam intensity.
     *
     * @throws IllegalArgumentException if outside {@code [0, MAX_FOAM_INTENSITY]}
     */
    public void setFoamIntensity(float foamIntensity) {
        if (!(foamIntensity >= 0f && foamIntensity <= MAX_FOAM_INTENSITY)) {
            throw new IllegalArgumentException("Foam intensity must be within 0 and " + MAX_FOAM_INTENSITY + ": " + foamIntensity);
        }
        this.foamIntensity = foamIntensity;
    }

    /** Fresnel environment reflection weight (0 to {@link #MAX_REFLECTION_STRENGTH}). */
    public float getReflectionStrength() {
        return reflectionStrength;
    }

    /**
     * Sets Fresnel environment reflection weight.
     *
     * @throws IllegalArgumentException if outside {@code [0, MAX_REFLECTION_STRENGTH]}
     */
    public void setReflectionStrength(float reflectionStrength) {
        if (!(reflectionStrength >= 0f && reflectionStrength <= MAX_REFLECTION_STRENGTH)) {
            throw new IllegalArgumentException("Reflection strength must be within 0 and " + MAX_REFLECTION_STRENGTH + ": " + reflectionStrength);
        }
        this.reflectionStrength = reflectionStrength;
    }

    /** Optional recorded {@link WaterPreset} identifier for Reset-to-Preset, or empty string when unset. */
    public String getPresetId() {
        return presetId;
    }

    /** Sets the recorded preset identifier (null normalized to empty string). */
    public void setPresetId(String presetId) {
        this.presetId = presetId == null ? "" : presetId.trim();
    }

    /**
     * Optional planar reflection hint (disabled by default in V05 per integrated-GPU budget; desktop uses Fresnel IBL
     * and environment reflections rather than recursive planar reflection passes).
     */
    public boolean isPlanarReflection() {
        return planarReflection;
    }

    /** Sets the optional planar reflection flag (default false). */
    public void setPlanarReflection(boolean planarReflection) {
        this.planarReflection = planarReflection;
    }

    /** A new component with the same settings; enabled like this one. */
    public WaterBodyComponent copy() {
        WaterBodyComponent copy = new WaterBodyComponent();
        copy.set(this);
        return copy;
    }

    /** Takes every setting of {@code other}, size and enabled state included. */
    public void set(WaterBodyComponent other) {
        Objects.requireNonNull(other, "other cannot be null");
        width = other.width;
        length = other.length;
        color.set(other.color);
        shallowColor.set(other.shallowColor);
        depthTransitionDistance = other.depthTransitionDistance;
        roughness = other.roughness;
        normalStrength = other.normalStrength;
        waveHeight = other.waveHeight;
        waveLength = other.waveLength;
        waveSpeed = other.waveSpeed;
        flowDirectionX = other.flowDirectionX;
        flowDirectionZ = other.flowDirectionZ;
        flowSpeed = other.flowSpeed;
        foamIntensity = other.foamIntensity;
        reflectionStrength = other.reflectionStrength;
        presetId = other.presetId;
        planarReflection = other.planarReflection;
        setEnabled(other.isEnabled());
    }
}
