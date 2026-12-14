package io.github.ldev22live.gdxunity.engine.scene.environment;

import com.badlogic.gdx.graphics.Color;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Ready-made editable looks for {@link WaterBodyComponent} (roadmap M3.9 TD-090; V05 TD-113): deep &amp; shallow
 * colours, opacity, depth transition, roughness, ripple normal strength, waves, directional flow, foam, and Fresnel
 * reflection strength. A preset leaves the water's size and transform alone.
 */
public enum WaterPreset {
    /** Clear blue-green lake, smooth ripples, gentle shoreline foam. */
    LAKE("Lake",
        new Color(0.12f, 0.38f, 0.46f, 0.70f),
        new Color(0.20f, 0.62f, 0.64f, 1f),
        180f, 0.12f, 0.75f, 4f, 600f, 60f, 1f, 0f, 24f, 0.60f, 0.72f),

    /** Deep ocean blue, rolling swell, lively coastal foam. */
    OCEAN("Ocean",
        new Color(0.03f, 0.16f, 0.36f, 0.88f),
        new Color(0.08f, 0.38f, 0.52f, 1f),
        200f, 0.18f, 0.95f, 30f, 2400f, 260f, 0.86f, 0.51f, 85f, 0.95f, 0.85f),

    /** Bright turquoise tropical shoreline, crystal shallow water, soft surf foam. */
    TROPICAL("Tropical Shoreline",
        new Color(0.10f, 0.70f, 0.72f, 0.55f),
        new Color(0.28f, 0.90f, 0.82f, 1f),
        240f, 0.08f, 0.65f, 8f, 900f, 90f, 0.78f, 0.62f, 48f, 0.85f, 0.80f),

    /** Flowing river with directional current, crisp ripples, and bank foam. */
    RIVER("River",
        new Color(0.08f, 0.32f, 0.40f, 0.76f),
        new Color(0.22f, 0.56f, 0.54f, 1f),
        140f, 0.14f, 0.90f, 5f, 460f, 110f, 0f, 1f, 160f, 0.78f, 0.68f),

    /** Fast cold alpine stream with bright shallow clarity and brisk whitewater foam. */
    MOUNTAIN_STREAM("Mountain Stream",
        new Color(0.14f, 0.46f, 0.54f, 0.66f),
        new Color(0.42f, 0.78f, 0.82f, 1f),
        95f, 0.16f, 1.15f, 6f, 320f, 165f, 0f, 1f, 260f, 1.15f, 0.62f),

    /** Still sheltered pond with warm-emerald shallows and mirror-like sky reflection. */
    POND("Pond",
        new Color(0.11f, 0.29f, 0.24f, 0.80f),
        new Color(0.24f, 0.48f, 0.36f, 1f),
        120f, 0.10f, 0.42f, 1.5f, 420f, 22f, 1f, 0f, 8f, 0.25f, 0.88f),

    /** Murky olive-green pond with muted ripples, heavier turbidity, and subtle shoreline foam (V05 starter preset). */
    MURKY_POND("Murky Pond",
        new Color(0.14f, 0.21f, 0.13f, 0.88f),
        new Color(0.24f, 0.34f, 0.20f, 1f),
        95f, 0.28f, 0.38f, 1.0f, 380f, 18f, 1f, 0f, 10f, 0.22f, 0.42f),

    /** Murky green-brown swamp, opaque and nearly still (M3.9 compatibility). */
    SWAMP("Swamp",
        new Color(0.22f, 0.28f, 0.14f, 0.92f),
        new Color(0.30f, 0.36f, 0.18f, 1f),
        90f, 0.45f, 0.30f, 0.5f, 400f, 10f, 1f, 0f, 6f, 0.15f, 0.30f),

    /** Pale frosted glacial water, crisp and still (M3.9 compatibility). */
    ICY("Icy",
        new Color(0.70f, 0.82f, 0.90f, 0.85f),
        new Color(0.84f, 0.93f, 0.98f, 1f),
        160f, 0.30f, 0.20f, 0f, 1000f, 0f, 1f, 0f, 0f, 0.40f, 0.78f);

    /** Per-value tolerance when telling whether a water body still holds a preset (saved files round floats). */
    public static final float MATCH_TOLERANCE = 0.002f;

    private final String displayName;
    private final Color color;
    private final Color shallowColor;
    private final float depthTransitionDistance;
    private final float roughness;
    private final float normalStrength;
    private final float waveHeight;
    private final float waveLength;
    private final float waveSpeed;
    private final float flowDirectionX;
    private final float flowDirectionZ;
    private final float flowSpeed;
    private final float foamIntensity;
    private final float reflectionStrength;

    WaterPreset(String displayName, Color color, Color shallowColor, float depthTransitionDistance,
                float roughness, float normalStrength, float waveHeight, float waveLength, float waveSpeed,
                float flowDirectionX, float flowDirectionZ, float flowSpeed, float foamIntensity, float reflectionStrength) {
        this.displayName = displayName;
        this.color = color;
        this.shallowColor = shallowColor;
        this.depthTransitionDistance = depthTransitionDistance;
        this.roughness = roughness;
        this.normalStrength = normalStrength;
        this.waveHeight = waveHeight;
        this.waveLength = waveLength;
        this.waveSpeed = waveSpeed;
        float len = (float) Math.hypot(flowDirectionX, flowDirectionZ);
        this.flowDirectionX = len > 1e-6f ? flowDirectionX / len : 1f;
        this.flowDirectionZ = len > 1e-6f ? flowDirectionZ / len : 0f;
        this.flowSpeed = flowSpeed;
        this.foamIntensity = foamIntensity;
        this.reflectionStrength = reflectionStrength;
    }

    /** The primary V05 water presets in recommended UI order (including Clear Lake, Ocean, River, and Murky Pond). */
    public static List<WaterPreset> primaryPresets() {
        return List.of(LAKE, OCEAN, TROPICAL, RIVER, MOUNTAIN_STREAM, POND, MURKY_POND);
    }

    /** The name shown in the editor, such as "Ocean", "Tropical Shoreline", or "Mountain Stream". */
    public String getDisplayName() {
        return displayName;
    }

    /** Sets the look of {@code target} to this preset's; size and enabled state are left alone. */
    public void applyTo(WaterBodyComponent target) {
        Objects.requireNonNull(target, "target cannot be null");
        target.setColor(color);
        target.setShallowColor(shallowColor);
        target.setDepthTransitionDistance(depthTransitionDistance);
        target.setRoughness(roughness);
        target.setNormalStrength(normalStrength);
        target.setWaves(waveHeight, waveLength, waveSpeed);
        target.setFlowDirection(flowDirectionX, flowDirectionZ);
        target.setFlowSpeed(flowSpeed);
        target.setFoamIntensity(foamIntensity);
        target.setReflectionStrength(reflectionStrength);
        target.setPresetId(name());
    }

    /** Whether {@code water} has this preset's look (within tolerance). */
    public boolean matches(WaterBodyComponent water) {
        Objects.requireNonNull(water, "water cannot be null");
        return AtmosphereComponent.close(color, water.getColor(), MATCH_TOLERANCE)
            && AtmosphereComponent.close(shallowColor, water.getShallowColor(), MATCH_TOLERANCE)
            && Math.abs(depthTransitionDistance - water.getDepthTransitionDistance()) <= AtmosphereComponent.DISTANCE_TOLERANCE
            && Math.abs(roughness - water.getRoughness()) <= MATCH_TOLERANCE
            && Math.abs(normalStrength - water.getNormalStrength()) <= MATCH_TOLERANCE
            && Math.abs(waveHeight - water.getWaveHeight()) <= AtmosphereComponent.DISTANCE_TOLERANCE
            && Math.abs(waveLength - water.getWaveLength()) <= AtmosphereComponent.DISTANCE_TOLERANCE
            && Math.abs(waveSpeed - water.getWaveSpeed()) <= AtmosphereComponent.DISTANCE_TOLERANCE
            && Math.abs(flowDirectionX - water.getFlowDirectionX()) <= MATCH_TOLERANCE
            && Math.abs(flowDirectionZ - water.getFlowDirectionZ()) <= MATCH_TOLERANCE
            && Math.abs(flowSpeed - water.getFlowSpeed()) <= AtmosphereComponent.DISTANCE_TOLERANCE
            && Math.abs(foamIntensity - water.getFoamIntensity()) <= MATCH_TOLERANCE
            && Math.abs(reflectionStrength - water.getReflectionStrength()) <= MATCH_TOLERANCE;
    }

    /** The preset {@code water} looks like, or empty when its look is custom. */
    public static Optional<WaterPreset> matching(WaterBodyComponent water) {
        for (WaterPreset preset : values()) {
            if (preset.matches(water)) {
                return Optional.of(preset);
            }
        }
        return Optional.empty();
    }

    /** The preset named {@code name}, matching enum name or display name ignoring case, spaces and underscores. */
    public static Optional<WaterPreset> find(String name) {
        Objects.requireNonNull(name, "name cannot be null");
        String key = normalize(name);
        if (key.isEmpty()) {
            return Optional.empty();
        }
        if ("clearlake".equals(key)) {
            return Optional.of(LAKE);
        }
        for (WaterPreset preset : values()) {
            if (normalize(preset.name()).equals(key) || normalize(preset.displayName).equals(key)) {
                return Optional.of(preset);
            }
        }
        return Optional.empty();
    }

    private static String normalize(String s) {
        return s.replace(" ", "").replace("_", "").replace("-", "").toLowerCase(Locale.ROOT);
    }
}
