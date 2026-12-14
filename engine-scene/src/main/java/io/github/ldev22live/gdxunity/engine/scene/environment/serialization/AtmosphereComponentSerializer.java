package io.github.ldev22live.gdxunity.engine.scene.environment.serialization;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;

/**
 * Serializer for {@link AtmosphereComponent} (TD-090). Every setting is written; a missing field reads as the clear
 * day default, and a value out of range is an error naming it.
 */
public class AtmosphereComponentSerializer implements ComponentSerializer<AtmosphereComponent> {
    public static final String TYPE_ID = "AtmosphereComponent";

    @Override
    public String getTypeId() {
        return TYPE_ID;
    }

    @Override
    public Class<AtmosphereComponent> getComponentClass() {
        return AtmosphereComponent.class;
    }

    @Override
    public void serialize(AtmosphereComponent component, Json json) {
        writeColor(json, "zenith", component.getZenithColor());
        writeColor(json, "horizon", component.getHorizonColor());
        json.writeValue("fog", component.isFogEnabled());
        writeColor(json, "fog", component.getFogColor());
        json.writeValue("fogStart", component.getFogStart());
        json.writeValue("fogEnd", component.getFogEnd());
        json.writeValue("weather", component.getWeather().name());
        json.writeValue("weatherIntensity", component.getWeatherIntensity());
        json.writeValue("sunlight", component.getSunlight());
        // V04 optional fields: omitted when equal to pre-V04 defaults for byte-identical compatibility
        if (!component.getPresetId().isEmpty()) {
            json.writeValue("presetId", component.getPresetId());
        }
        if (Math.abs(component.getAmbientIntensity() - 1f) > 1e-5f) {
            json.writeValue("ambientIntensity", component.getAmbientIntensity());
        }
        if (component.isHeightFogEnabled()) {
            json.writeValue("heightFog", true);
            json.writeValue("heightFogBase", component.getHeightFogBase());
            json.writeValue("heightFogFalloff", component.getHeightFogFalloff());
        }
        if (component.isTimeOfDayEnabled()
            || component.isTimeOfDayPlaying()
            || Math.abs(component.getTimeOfDayHours() - AtmosphereComponent.DEFAULT_TIME_HOURS) > 1e-4f
            || Math.abs(component.getTimeOfDaySpeed() - AtmosphereComponent.DEFAULT_TIME_SPEED) > 1e-5f
            || Math.abs(component.getSunAzimuthDegrees() - AtmosphereComponent.DEFAULT_SUN_AZIMUTH) > 1e-4f) {
            json.writeValue("timeOfDayEnabled", component.isTimeOfDayEnabled());
            json.writeValue("timeOfDayHours", component.getTimeOfDayHours());
            json.writeValue("timeOfDayPlaying", component.isTimeOfDayPlaying());
            json.writeValue("timeOfDaySpeed", component.getTimeOfDaySpeed());
            json.writeValue("sunAzimuth", component.getSunAzimuthDegrees());
        }
    }

    @Override
    public AtmosphereComponent deserialize(JsonValue jsonData, Json json) {
        AtmosphereComponent component = new AtmosphereComponent();
        String weather = jsonData.getString("weather", component.getWeather().name());
        try {
            component.setZenithColor(readColor(jsonData, "zenith", component.getZenithColor()));
            component.setHorizonColor(readColor(jsonData, "horizon", component.getHorizonColor()));
            component.setFogEnabled(jsonData.getBoolean("fog", component.isFogEnabled()));
            component.setFogColor(readColor(jsonData, "fog", component.getFogColor()));
            component.setFogRange(jsonData.getFloat("fogStart", component.getFogStart()),
                jsonData.getFloat("fogEnd", component.getFogEnd()));
            component.setWeather(AtmosphereComponent.Weather.valueOf(weather));
            component.setWeatherIntensity(jsonData.getFloat("weatherIntensity", component.getWeatherIntensity()));
            component.setSunlight(jsonData.getFloat("sunlight", component.getSunlight()));
            component.setPresetId(jsonData.getString("presetId", ""));
            component.setAmbientIntensity(jsonData.getFloat("ambientIntensity", 1f));
            component.setHeightFogEnabled(jsonData.getBoolean("heightFog", false));
            component.setHeightFogBase(jsonData.getFloat("heightFogBase", 0f));
            component.setHeightFogFalloff(jsonData.getFloat("heightFogFalloff", AtmosphereComponent.DEFAULT_HEIGHT_FOG_FALLOFF));
            component.setTimeOfDayEnabled(jsonData.getBoolean("timeOfDayEnabled", false));
            component.setTimeOfDayHours(jsonData.getFloat("timeOfDayHours", AtmosphereComponent.DEFAULT_TIME_HOURS));
            component.setTimeOfDayPlaying(jsonData.getBoolean("timeOfDayPlaying", false));
            component.setTimeOfDaySpeed(jsonData.getFloat("timeOfDaySpeed", AtmosphereComponent.DEFAULT_TIME_SPEED));
            component.setSunAzimuthDegrees(jsonData.getFloat("sunAzimuth", AtmosphereComponent.DEFAULT_SUN_AZIMUTH));
        } catch (IllegalArgumentException e) {
            throw new SceneSerializationException("Invalid AtmosphereComponent (weather '" + weather + "'): " + e.getMessage(), e);
        }
        return component;
    }

    static void writeColor(Json json, String prefix, Color color) {
        json.writeValue(prefix + "R", color.r);
        json.writeValue(prefix + "G", color.g);
        json.writeValue(prefix + "B", color.b);
    }

    static Color readColor(JsonValue jsonData, String prefix, Color fallback) {
        return new Color(
            jsonData.getFloat(prefix + "R", fallback.r),
            jsonData.getFloat(prefix + "G", fallback.g),
            jsonData.getFloat(prefix + "B", fallback.b),
            1f);
    }
}
