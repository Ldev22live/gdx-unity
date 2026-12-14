package io.github.ldev22live.gdxunity.engine.scene.environment;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.serialization.AtmosphereComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.PointLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SkyLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SpotLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.serialization.DirectionalLightComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.lighting.serialization.PointLightComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.lighting.serialization.SkyLightComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.lighting.serialization.SpotLightComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.lighting.serialization.ToneMappingComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * V04 (TD-113): headless tests covering lighting component defaults and validation, all 5 required
 * {@link LightingPreset}s, {@link TimeOfDayCycle} 24-hour interpolation &amp; clock playback, backward-compatible
 * scene JSON serialization, and lossless unknown future field preservation.
 */
class V04LightingAndEnvironmentTest {

    @BeforeAll
    static void init() {
        GdxNativesLoader.load();
    }

    @Test
    void shouldValidateLightingComponentDefaultsAndRejectInvalidPropertyValues() {
        DirectionalLightComponent sun = new DirectionalLightComponent();
        assertTrue(sun.isCastShadows());
        assertEquals(0f, sun.getShadowDistance());
        assertEquals(DirectionalLightComponent.DEFAULT_SHADOW_BIAS, sun.getShadowBias(), 1e-6f);
        assertEquals(0f, sun.getShadowNormalBias());
        assertEquals(0, sun.getShadowMapResolution());
        assertTrue(sun.isSoftShadows());

        assertThrows(IllegalArgumentException.class, () -> sun.setShadowDistance(-1f));
        assertThrows(IllegalArgumentException.class, () -> sun.setShadowDistance(Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> sun.setShadowBias(-0.001f));
        assertThrows(IllegalArgumentException.class, () -> sun.setShadowBias(0.5f));
        assertThrows(IllegalArgumentException.class, () -> sun.setShadowNormalBias(-1f));
        assertThrows(IllegalArgumentException.class, () -> sun.setShadowMapResolution(768));

        PointLightComponent point = new PointLightComponent();
        assertEquals(PointLightComponent.DEFAULT_ATTENUATION, point.getAttenuation(), 1e-6f);
        assertFalse(point.isCastShadows());
        assertThrows(IllegalArgumentException.class, () -> point.setAttenuation(0f));
        assertThrows(IllegalArgumentException.class, () -> point.setAttenuation(Float.NaN));

        SpotLightComponent spot = new SpotLightComponent();
        assertEquals(SpotLightComponent.DEFAULT_RANGE, spot.getRange(), 1e-5f);
        assertEquals(SpotLightComponent.DEFAULT_INNER_ANGLE, spot.getInnerAngleDegrees(), 1e-5f);
        assertEquals(SpotLightComponent.DEFAULT_OUTER_ANGLE, spot.getOuterAngleDegrees(), 1e-5f);
        assertEquals(SpotLightComponent.DEFAULT_ATTENUATION, spot.getAttenuation(), 1e-5f);
        assertFalse(spot.isCastShadows());
        assertThrows(IllegalArgumentException.class, () -> spot.setDirection(0f, 0f, 0f));
        assertThrows(IllegalArgumentException.class, () -> spot.setIntensity(-0.1f));
        assertThrows(IllegalArgumentException.class, () -> spot.setRange(0.01f));
        assertThrows(IllegalArgumentException.class, () -> spot.setAttenuation(0.01f));
        assertThrows(IllegalArgumentException.class, () -> spot.setConeAngles(30f, 30f));
        assertThrows(IllegalArgumentException.class, () -> spot.setConeAngles(20f, 95f));
        assertThrows(IllegalArgumentException.class, () -> spot.setInnerAngleDegrees(40f));

        ToneMappingComponent tone = new ToneMappingComponent();
        assertEquals(1f, tone.getExposure(), 1e-6f);
        assertEquals(ToneMappingComponent.Operator.ACES_FILMIC, tone.getOperator());
        assertThrows(IllegalArgumentException.class, () -> tone.setExposure(0f));
        assertThrows(IllegalArgumentException.class, () -> tone.setExposure(-1f));
        assertThrows(IllegalArgumentException.class, () -> tone.setExposure(Float.POSITIVE_INFINITY));
    }

    @Test
    void shouldApplyAndCustomizeAllFiveRequiredLightingPresets() {
        assertEquals(5, LightingPreset.values().length);
        assertTrue(LightingPreset.find("Clear Day").isPresent());
        assertTrue(LightingPreset.find("Golden Hour").isPresent());
        assertTrue(LightingPreset.find("Overcast").isPresent());
        assertTrue(LightingPreset.find("Night").isPresent());
        assertTrue(LightingPreset.find("Indoor").isPresent());

        DirectionalLightComponent sun = new DirectionalLightComponent();
        SkyLightComponent sky = new SkyLightComponent();
        AtmosphereComponent atmo = new AtmosphereComponent();
        ToneMappingComponent tone = new ToneMappingComponent();

        for (LightingPreset preset : LightingPreset.values()) {
            preset.applyTo(sun, sky, atmo, tone);
            assertEquals(preset.name(), atmo.getPresetId());
            assertEquals(preset.getSunIntensity(), sun.getIntensity(), 1e-5f);
            assertEquals(preset.isCastShadows(), sun.isCastShadows());
            assertEquals(preset.getExposure(), tone.getExposure(), 1e-5f);
            assertTrue(tone.isEnabled());
        }

        // Golden Hour has lower sun elevation and warmer tint than Clear Day
        LightingPreset.CLEAR_DAY.applyTo(sun, sky, atmo, tone);
        float clearSunY = sun.getDirection().y;
        LightingPreset.GOLDEN_HOUR.applyTo(sun, sky, atmo, tone);
        assertTrue(sun.getDirection().y > clearSunY, "Golden Hour sun should sit lower toward the horizon");
        assertTrue(sun.getColor().r > sun.getColor().b, "Golden Hour sun should be warm amber");
        assertTrue(atmo.isHeightFogEnabled());

        // Indoor disables directional shadow casting and fog so local lights lead
        LightingPreset.INDOOR.applyTo(sun, sky, atmo, tone);
        assertFalse(sun.isCastShadows());
        assertFalse(atmo.isFogEnabled());

        // Customizing after applying a preset stays editable and keeps presetId for reset
        sun.setIntensity(2.4f);
        tone.setExposure(1.35f);
        assertEquals(2.4f, sun.getIntensity(), 1e-5f);
        assertEquals("INDOOR", atmo.getPresetId());
    }

    @Test
    void shouldInterpolateTimeOfDaySmoothlyAndAdvanceClockWhenPlaying() {
        TimeOfDayCycle.Sample midnight = TimeOfDayCycle.evaluate(0f, 35f);
        TimeOfDayCycle.Sample dawn = TimeOfDayCycle.evaluate(6.2f, 35f);
        TimeOfDayCycle.Sample noon = TimeOfDayCycle.evaluate(12.0f, 35f);
        TimeOfDayCycle.Sample golden = TimeOfDayCycle.evaluate(17.4f, 35f);

        assertTrue(noon.sunElevationDegrees() > 60f, "Noon sun should be high");
        assertTrue(noon.lightIntensity() > midnight.lightIntensity() * 3f, "Noon should be much brighter than midnight");
        assertTrue(golden.lightColor().r > golden.lightColor().b * 1.5f, "Golden hour should be warm");
        assertTrue(midnight.skyZenith().b > midnight.skyZenith().r, "Night sky should be cool navy");
        assertTrue(dawn.skyHorizon().r > dawn.skyZenith().r, "Dawn horizon should glow warmer than zenith");
        assertEquals(1f, noon.lightDirection().len(), 1e-4f);
        assertEquals("17:30", TimeOfDayCycle.formatClock(17.5f));
        assertEquals(1f, TimeOfDayCycle.normalizeHours(25f), 1e-5f);
        assertEquals(23f, TimeOfDayCycle.normalizeHours(-1f), 1e-5f);

        AtmosphereComponent atmo = new AtmosphereComponent();
        atmo.setTimeOfDayEnabled(true);
        atmo.setTimeOfDayPlaying(false);
        atmo.setTimeOfDayHours(12f);
        atmo.setTimeOfDaySpeed(2f);
        assertFalse(TimeOfDayCycle.advance(atmo, 1f), "Paused time-of-day must not advance");
        assertEquals(12f, atmo.getTimeOfDayHours(), 1e-5f);

        atmo.setTimeOfDayPlaying(true);
        assertTrue(TimeOfDayCycle.advance(atmo, 0.5f));
        assertEquals(13f, atmo.getTimeOfDayHours(), 1e-4f);
    }

    @Test
    void shouldRoundTripV04LightingAndPreserveBackwardCompatibilityAndUnknownFields() {
        SceneSerializer serializer = createSerializer();

        // 1. Default pre-V04 components omit optional V04 fields for byte-identical compatibility
        Scene legacy = new Scene("LegacyCompat");
        legacy.createEntity("Sun").addComponent(new DirectionalLightComponent());
        legacy.createEntity("Lamp").addComponent(new PointLightComponent());
        legacy.createEntity("Sky").addComponent(new AtmosphereComponent());
        String legacyJson = serializer.toJson(legacy);
        assertFalse(legacyJson.contains("shadowDistance"));
        assertFalse(legacyJson.contains("shadowNormalBias"));
        assertFalse(legacyJson.contains("shadowMapResolution"));
        assertFalse(legacyJson.contains("attenuation"));
        assertFalse(legacyJson.contains("presetId"));
        assertFalse(legacyJson.contains("timeOfDayEnabled"));

        // 2. Customized V04 lighting, spotlight, shadow settings, height fog & time of day survive round trip
        Scene scene = new Scene("V04Full");
        DirectionalLightComponent sun = new DirectionalLightComponent();
        sun.setDirection(-0.7f, -0.5f, -0.4f);
        sun.setColor(new Color(1f, 0.8f, 0.5f, 1f));
        sun.setIntensity(1.4f);
        sun.setShadowDistance(4200f);
        sun.setShadowBias(0.0018f);
        sun.setShadowNormalBias(1.2f);
        sun.setShadowMapResolution(2048);
        sun.setSoftShadows(false);
        scene.createEntity("Sun").addComponent(sun);

        PointLightComponent lamp = new PointLightComponent();
        lamp.setColor(new Color(1f, 0.65f, 0.3f, 1f));
        lamp.setIntensity(2.8f);
        lamp.setRange(750f);
        lamp.setAttenuation(1.5f);
        lamp.setCastShadows(true);
        scene.createEntity("Torch").addComponent(lamp);

        SpotLightComponent spot = new SpotLightComponent();
        spot.setDirection(0.2f, -0.9f, -0.3f);
        spot.setColor(new Color(0.85f, 0.92f, 1f, 1f));
        spot.setIntensity(3.5f);
        spot.setRange(1200f);
        spot.setAttenuation(1.25f);
        spot.setConeAngles(18f, 42f);
        spot.setCastShadows(true);
        scene.createEntity("LanternSpot").addComponent(spot);

        AtmosphereComponent atmo = new AtmosphereComponent();
        LightingPreset.GOLDEN_HOUR.applyTo(null, null, atmo, null);
        atmo.setAmbientIntensity(1.25f);
        atmo.setHeightFogEnabled(true);
        atmo.setHeightFogBase(140f);
        atmo.setHeightFogFalloff(0.003f);
        atmo.setTimeOfDayEnabled(true);
        atmo.setTimeOfDayHours(17.25f);
        atmo.setTimeOfDayPlaying(true);
        atmo.setTimeOfDaySpeed(0.5f);
        atmo.setSunAzimuthDegrees(60f);
        scene.createEntity("Sky").addComponent(atmo);

        String saved = serializer.toJson(scene);
        // Inject unknown future field inside AtmosphereComponent data to verify lossless preservation (TD-106)
        String withFutureField = saved.replace("\"sunAzimuth\": 60.0",
            "\"sunAzimuth\": 60.0,\n            \"futureCloudCover\": 0.42");
        assertTrue(withFutureField.contains("futureCloudCover"));

        Scene restored = serializer.fromJson(withFutureField);
        DirectionalLightComponent rSun = restored.findEntityByName("Sun").getComponent(DirectionalLightComponent.class);
        assertEquals(4200f, rSun.getShadowDistance(), 1e-3f);
        assertEquals(0.0018f, rSun.getShadowBias(), 1e-6f);
        assertEquals(1.2f, rSun.getShadowNormalBias(), 1e-4f);
        assertEquals(2048, rSun.getShadowMapResolution());
        assertFalse(rSun.isSoftShadows());

        PointLightComponent rLamp = restored.findEntityByName("Torch").getComponent(PointLightComponent.class);
        assertEquals(1.5f, rLamp.getAttenuation(), 1e-4f);
        assertTrue(rLamp.isCastShadows());

        SpotLightComponent rSpot = restored.findEntityByName("LanternSpot").getComponent(SpotLightComponent.class);
        assertNotNull(rSpot);
        assertEquals(3.5f, rSpot.getIntensity(), 1e-4f);
        assertEquals(1200f, rSpot.getRange(), 1e-3f);
        assertEquals(1.25f, rSpot.getAttenuation(), 1e-4f);
        assertEquals(18f, rSpot.getInnerAngleDegrees(), 1e-4f);
        assertEquals(42f, rSpot.getOuterAngleDegrees(), 1e-4f);
        assertTrue(rSpot.isCastShadows());

        AtmosphereComponent rAtmo = restored.findEntityByName("Sky").getComponent(AtmosphereComponent.class);
        assertEquals("GOLDEN_HOUR", rAtmo.getPresetId());
        assertEquals(1.25f, rAtmo.getAmbientIntensity(), 1e-4f);
        assertTrue(rAtmo.isHeightFogEnabled());
        assertEquals(140f, rAtmo.getHeightFogBase(), 1e-3f);
        assertEquals(0.003f, rAtmo.getHeightFogFalloff(), 1e-5f);
        assertTrue(rAtmo.isTimeOfDayEnabled());
        assertEquals(17.25f, rAtmo.getTimeOfDayHours(), 1e-4f);
        assertTrue(rAtmo.isTimeOfDayPlaying());
        assertEquals(0.5f, rAtmo.getTimeOfDaySpeed(), 1e-4f);
        assertEquals(60f, rAtmo.getSunAzimuthDegrees(), 1e-4f);

        String reserialized = serializer.toJson(restored);
        assertTrue(reserialized.contains("futureCloudCover"), "Unknown future component fields must survive save/reopen");
    }

    private static SceneSerializer createSerializer() {
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        registry.register(new DirectionalLightComponentSerializer());
        registry.register(new PointLightComponentSerializer());
        registry.register(new SpotLightComponentSerializer());
        registry.register(new SkyLightComponentSerializer());
        registry.register(new ToneMappingComponentSerializer());
        registry.register(new AtmosphereComponentSerializer());
        return new SceneSerializer(registry);
    }
}
