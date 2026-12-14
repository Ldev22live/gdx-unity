package io.github.ldev22live.gdxunity.engine.scene.environment;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SkyLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Unified V04 environment lighting presets configuring directional sunlight, sky IBL, procedural sky, fog, exposure,
 * and shadow settings cohesively across the scene (V04-004, TD-113).
 *
 * <p>Every applied setting remains freely editable on the underlying scene components; {@link AtmosphereComponent#getPresetId()}
 * records the last applied preset so users can reset back to it at any time.
 */
public enum LightingPreset {
    /** Bright sunlit midday with clear blue sky, crisp shadows, and subtle far horizon haze. */
    CLEAR_DAY(
        "Clear Day",
        new Vector3(-0.38f, -0.86f, -0.34f), rgb(1.00f, 0.97f, 0.90f), 1.12f, true, 3200f, 0.0010f, 0.5f, true,
        rgb(0.62f, 0.77f, 0.95f), rgb(0.33f, 0.30f, 0.25f), 0.65f,
        AtmospherePreset.CLEAR_DAY, false, 0f, 0.002f, 1.0f, 12.5f,
        1.04f, ToneMappingComponent.Operator.ACES_FILMIC
    ),
    /** Low warm amber late-afternoon sun, long cinematic shadows, glowing horizon, and warm atmospheric haze. */
    GOLDEN_HOUR(
        "Golden Hour",
        new Vector3(-0.78f, -0.34f, -0.52f), rgb(1.00f, 0.74f, 0.42f), 1.25f, true, 3600f, 0.0014f, 0.8f, true,
        rgb(0.68f, 0.54f, 0.48f), rgb(0.30f, 0.22f, 0.16f), 0.58f,
        AtmospherePreset.GOLDEN_HOUR, true, 120f, 0.0018f, 1.0f, 17.3f,
        1.08f, ToneMappingComponent.Operator.ACES_FILMIC
    ),
    /** Soft diffused cool-grey cloud light, gentle shadows, elevated sky bounce, and closer mist. */
    OVERCAST(
        "Overcast",
        new Vector3(-0.26f, -0.92f, -0.29f), rgb(0.86f, 0.90f, 0.95f), 0.75f, true, 2800f, 0.0012f, 0.6f, true,
        rgb(0.64f, 0.67f, 0.72f), rgb(0.34f, 0.35f, 0.36f), 0.85f,
        AtmospherePreset.OVERCAST, true, 220f, 0.0015f, 1.1f, 13.0f,
        1.00f, ToneMappingComponent.Operator.ACES_FILMIC
    ),
    /** Deep twilight/moonlit night with cool silver-blue directional light, dark navy sky, and cool night haze. */
    NIGHT(
        "Night",
        new Vector3(0.42f, -0.72f, 0.55f), rgb(0.50f, 0.62f, 0.90f), 0.55f, true, 2400f, 0.0015f, 0.7f, true,
        rgb(0.11f, 0.16f, 0.30f), rgb(0.05f, 0.06f, 0.10f), 0.36f,
        AtmospherePreset.NIGHT, true, 80f, 0.0022f, 0.85f, 22.5f,
        0.96f, ToneMappingComponent.Operator.ACES_FILMIC
    ),
    /** Enclosed neutral interior bounce with directional sunlight muted so local point and spot lights lead. */
    INDOOR(
        "Indoor",
        new Vector3(-0.20f, -0.95f, -0.22f), rgb(0.95f, 0.92f, 0.86f), 0.22f, false, 1600f, 0.0010f, 0.4f, true,
        rgb(0.42f, 0.40f, 0.38f), rgb(0.24f, 0.22f, 0.20f), 0.55f,
        AtmospherePreset.INDOOR, false, 0f, 0.002f, 0.9f, 12.0f,
        1.05f, ToneMappingComponent.Operator.ACES_FILMIC
    );

    private final String displayName;
    private final Vector3 sunDirection;
    private final Color sunColor;
    private final float sunIntensity;
    private final boolean castShadows;
    private final float shadowDistance;
    private final float shadowBias;
    private final float shadowNormalBias;
    private final boolean softShadows;
    private final Color skyIblColor;
    private final Color groundIblColor;
    private final float skyIblIntensity;
    private final AtmospherePreset atmospherePreset;
    private final boolean heightFogEnabled;
    private final float heightFogBase;
    private final float heightFogFalloff;
    private final float ambientIntensity;
    private final float defaultTimeHours;
    private final float exposure;
    private final ToneMappingComponent.Operator toneOperator;

    LightingPreset(String displayName,
                   Vector3 sunDirection, Color sunColor, float sunIntensity, boolean castShadows,
                   float shadowDistance, float shadowBias, float shadowNormalBias, boolean softShadows,
                   Color skyIblColor, Color groundIblColor, float skyIblIntensity,
                   AtmospherePreset atmospherePreset, boolean heightFogEnabled, float heightFogBase, float heightFogFalloff,
                   float ambientIntensity, float defaultTimeHours,
                   float exposure, ToneMappingComponent.Operator toneOperator) {
        this.displayName = displayName;
        this.sunDirection = new Vector3(sunDirection).nor();
        this.sunColor = sunColor;
        this.sunIntensity = sunIntensity;
        this.castShadows = castShadows;
        this.shadowDistance = shadowDistance;
        this.shadowBias = shadowBias;
        this.shadowNormalBias = shadowNormalBias;
        this.softShadows = softShadows;
        this.skyIblColor = skyIblColor;
        this.groundIblColor = groundIblColor;
        this.skyIblIntensity = skyIblIntensity;
        this.atmospherePreset = atmospherePreset;
        this.heightFogEnabled = heightFogEnabled;
        this.heightFogBase = heightFogBase;
        this.heightFogFalloff = heightFogFalloff;
        this.ambientIntensity = ambientIntensity;
        this.defaultTimeHours = defaultTimeHours;
        this.exposure = exposure;
        this.toneOperator = toneOperator;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Vector3 getSunDirection() {
        return new Vector3(sunDirection);
    }

    public Color getSunColor() {
        return new Color(sunColor);
    }

    public float getSunIntensity() {
        return sunIntensity;
    }

    public boolean isCastShadows() {
        return castShadows;
    }

    public float getShadowDistance() {
        return shadowDistance;
    }

    public float getShadowBias() {
        return shadowBias;
    }

    public float getShadowNormalBias() {
        return shadowNormalBias;
    }

    public boolean isSoftShadows() {
        return softShadows;
    }

    public Color getSkyIblColor() {
        return new Color(skyIblColor);
    }

    public Color getGroundIblColor() {
        return new Color(groundIblColor);
    }

    public float getSkyIblIntensity() {
        return skyIblIntensity;
    }

    public AtmospherePreset getAtmospherePreset() {
        return atmospherePreset;
    }

    public float getDefaultTimeHours() {
        return defaultTimeHours;
    }

    public float getExposure() {
        return exposure;
    }

    public ToneMappingComponent.Operator getToneOperator() {
        return toneOperator;
    }

    /** Applies all directional, sky IBL, atmosphere, and tone-mapping parameters to non-null target components. */
    public void applyTo(DirectionalLightComponent sun, SkyLightComponent sky,
                        AtmosphereComponent atmosphere, ToneMappingComponent toneMapping) {
        if (sun != null) {
            sun.setDirection(sunDirection);
            sun.setColor(sunColor);
            sun.setIntensity(sunIntensity);
            sun.setCastShadows(castShadows);
            sun.setShadowDistance(shadowDistance);
            sun.setShadowBias(shadowBias);
            sun.setShadowNormalBias(shadowNormalBias);
            sun.setSoftShadows(softShadows);
            sun.setEnabled(true);
        }
        if (sky != null) {
            sky.setSkyColor(skyIblColor);
            sky.setGroundColor(groundIblColor);
            sky.setIntensity(skyIblIntensity);
            sky.setEnabled(true);
        }
        if (atmosphere != null) {
            atmospherePreset.applyTo(atmosphere);
            atmosphere.setPresetId(name());
            atmosphere.setAmbientIntensity(ambientIntensity);
            atmosphere.setHeightFogEnabled(heightFogEnabled);
            atmosphere.setHeightFogBase(heightFogBase);
            atmosphere.setHeightFogFalloff(heightFogFalloff);
            atmosphere.setTimeOfDayEnabled(false);
            atmosphere.setTimeOfDayPlaying(false);
            atmosphere.setTimeOfDayHours(defaultTimeHours);
            atmosphere.setEnabled(true);
        }
        if (toneMapping != null) {
            toneMapping.setExposure(exposure);
            toneMapping.setOperator(toneOperator);
            toneMapping.setEnabled(true);
        }
    }

    /** Matches a preset by constant name or display name ignoring case, spaces, and underscores. */
    public static Optional<LightingPreset> find(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String key = name.replace(" ", "").replace("_", "").replace("-", "").toLowerCase(Locale.ROOT);
        for (LightingPreset preset : values()) {
            String dKey = preset.displayName.replace(" ", "").toLowerCase(Locale.ROOT);
            String nKey = preset.name().replace("_", "").toLowerCase(Locale.ROOT);
            if (dKey.equals(key) || nKey.equals(key)) {
                return Optional.of(preset);
            }
        }
        return Optional.empty();
    }

    private static Color rgb(float r, float g, float b) {
        return new Color(r, g, b, 1f);
    }
}
