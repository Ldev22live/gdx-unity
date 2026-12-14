package io.github.ldev22live.gdxunity.engine.scene.environment.serialization;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;

/** Serializer for {@link WaterfallComponent} (V05-006, TD-113). */
public class WaterfallComponentSerializer implements ComponentSerializer<WaterfallComponent> {
    public static final String TYPE_ID = "WaterfallComponent";

    @Override
    public String getTypeId() {
        return TYPE_ID;
    }

    @Override
    public Class<WaterfallComponent> getComponentClass() {
        return WaterfallComponent.class;
    }

    @Override
    public void serialize(WaterfallComponent component, Json json) {
        json.writeValue("width", component.getWidth());
        json.writeValue("height", component.getHeight());
        json.writeValue("flowDirectionX", component.getFlowDirectionX());
        json.writeValue("flowDirectionZ", component.getFlowDirectionZ());
        json.writeValue("flowSpeed", component.getFlowSpeed());
        Color color = component.getColor();
        AtmosphereComponentSerializer.writeColor(json, "color", color);
        json.writeValue("opacity", color.a);
        json.writeValue("foamIntensity", component.getFoamIntensity());
        json.writeValue("mistIntensity", component.getMistIntensity());
        json.writeValue("splashIntensity", component.getSplashIntensity());
        json.writeValue("maxParticles", component.getMaxParticles());
    }

    @Override
    public WaterfallComponent deserialize(JsonValue jsonData, Json json) {
        WaterfallComponent component = new WaterfallComponent();
        try {
            component.setDimensions(
                jsonData.getFloat("width", component.getWidth()),
                jsonData.getFloat("height", component.getHeight()));
            component.setFlowDirection(
                jsonData.getFloat("flowDirectionX", component.getFlowDirectionX()),
                jsonData.getFloat("flowDirectionZ", component.getFlowDirectionZ()));
            component.setFlowSpeed(jsonData.getFloat("flowSpeed", component.getFlowSpeed()));
            Color color = AtmosphereComponentSerializer.readColor(jsonData, "color", component.getColor());
            color.a = jsonData.getFloat("opacity", component.getOpacity());
            component.setColor(color);
            component.setFoamIntensity(jsonData.getFloat("foamIntensity", component.getFoamIntensity()));
            component.setMistIntensity(jsonData.getFloat("mistIntensity", component.getMistIntensity()));
            component.setSplashIntensity(jsonData.getFloat("splashIntensity", component.getSplashIntensity()));
            component.setMaxParticles(jsonData.getInt("maxParticles", component.getMaxParticles()));
        } catch (IllegalArgumentException e) {
            throw new SceneSerializationException("Invalid WaterfallComponent: " + e.getMessage(), e);
        }
        return component;
    }
}
