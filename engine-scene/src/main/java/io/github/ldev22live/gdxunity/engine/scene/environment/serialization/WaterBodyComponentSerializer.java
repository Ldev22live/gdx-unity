package io.github.ldev22live.gdxunity.engine.scene.environment.serialization;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;

/**
 * Serializer for {@link WaterBodyComponent} (TD-090, V05 TD-113). Preserves all pre-V05 fields and writes optional
 * V05 shoreline, ripple, flow, foam, reflection, and preset fields backward-compatibly so legacy scenes load unchanged
 * while customized water bodies survive save and reopen losslessly.
 */
public class WaterBodyComponentSerializer implements ComponentSerializer<WaterBodyComponent> {
    public static final String TYPE_ID = "WaterBodyComponent";

    @Override
    public String getTypeId() {
        return TYPE_ID;
    }

    @Override
    public Class<WaterBodyComponent> getComponentClass() {
        return WaterBodyComponent.class;
    }

    @Override
    public void serialize(WaterBodyComponent component, Json json) {
        json.writeValue("width", component.getWidth());
        json.writeValue("length", component.getLength());
        Color color = component.getColor();
        AtmosphereComponentSerializer.writeColor(json, "color", color);
        json.writeValue("opacity", color.a);
        json.writeValue("roughness", component.getRoughness());
        json.writeValue("waveHeight", component.getWaveHeight());
        json.writeValue("waveLength", component.getWaveLength());
        json.writeValue("waveSpeed", component.getWaveSpeed());

        // V05 optional fields: omitted only when identical to LAKE defaults so pre-V05 scenes stay minimal
        Color shallow = component.getShallowColor();
        if (Math.abs(shallow.r - WaterBodyComponent.DEFAULT_SHALLOW_COLOR.r) > 1e-4f
            || Math.abs(shallow.g - WaterBodyComponent.DEFAULT_SHALLOW_COLOR.g) > 1e-4f
            || Math.abs(shallow.b - WaterBodyComponent.DEFAULT_SHALLOW_COLOR.b) > 1e-4f) {
            AtmosphereComponentSerializer.writeColor(json, "shallow", shallow);
        }
        if (Math.abs(component.getDepthTransitionDistance() - WaterBodyComponent.DEFAULT_DEPTH_TRANSITION) > 1e-4f) {
            json.writeValue("depthTransitionDistance", component.getDepthTransitionDistance());
        }
        if (Math.abs(component.getNormalStrength() - WaterBodyComponent.DEFAULT_NORMAL_STRENGTH) > 1e-4f) {
            json.writeValue("normalStrength", component.getNormalStrength());
        }
        if (Math.abs(component.getFlowDirectionX() - WaterBodyComponent.DEFAULT_FLOW_DIR_X) > 1e-4f
            || Math.abs(component.getFlowDirectionZ() - WaterBodyComponent.DEFAULT_FLOW_DIR_Z) > 1e-4f) {
            json.writeValue("flowDirectionX", component.getFlowDirectionX());
            json.writeValue("flowDirectionZ", component.getFlowDirectionZ());
        }
        if (Math.abs(component.getFlowSpeed() - WaterBodyComponent.DEFAULT_FLOW_SPEED) > 1e-4f) {
            json.writeValue("flowSpeed", component.getFlowSpeed());
        }
        if (Math.abs(component.getFoamIntensity() - WaterBodyComponent.DEFAULT_FOAM_INTENSITY) > 1e-4f) {
            json.writeValue("foamIntensity", component.getFoamIntensity());
        }
        if (Math.abs(component.getReflectionStrength() - WaterBodyComponent.DEFAULT_REFLECTION_STRENGTH) > 1e-4f) {
            json.writeValue("reflectionStrength", component.getReflectionStrength());
        }
        if (!component.getPresetId().isEmpty()) {
            json.writeValue("presetId", component.getPresetId());
        }
        if (component.isPlanarReflection()) {
            json.writeValue("planarReflection", true);
        }
    }

    @Override
    public WaterBodyComponent deserialize(JsonValue jsonData, Json json) {
        WaterBodyComponent component = new WaterBodyComponent();
        try {
            component.setSize(jsonData.getFloat("width", component.getWidth()), jsonData.getFloat("length", component.getLength()));
            Color color = AtmosphereComponentSerializer.readColor(jsonData, "color", component.getColor());
            color.a = jsonData.getFloat("opacity", component.getColor().a);
            if (!(color.a >= 0f && color.a <= 1f)) {
                throw new IllegalArgumentException("opacity must be within 0 and 1: " + color.a);
            }
            component.setColor(color);
            component.setRoughness(jsonData.getFloat("roughness", component.getRoughness()));
            component.setWaves(jsonData.getFloat("waveHeight", component.getWaveHeight()),
                jsonData.getFloat("waveLength", component.getWaveLength()),
                jsonData.getFloat("waveSpeed", component.getWaveSpeed()));

            component.setShallowColor(AtmosphereComponentSerializer.readColor(jsonData, "shallow", component.getShallowColor()));
            component.setDepthTransitionDistance(jsonData.getFloat("depthTransitionDistance", component.getDepthTransitionDistance()));
            component.setNormalStrength(jsonData.getFloat("normalStrength", component.getNormalStrength()));
            component.setFlowDirection(
                jsonData.getFloat("flowDirectionX", component.getFlowDirectionX()),
                jsonData.getFloat("flowDirectionZ", component.getFlowDirectionZ()));
            component.setFlowSpeed(jsonData.getFloat("flowSpeed", component.getFlowSpeed()));
            component.setFoamIntensity(jsonData.getFloat("foamIntensity", component.getFoamIntensity()));
            component.setReflectionStrength(jsonData.getFloat("reflectionStrength", component.getReflectionStrength()));
            component.setPresetId(jsonData.getString("presetId", component.getPresetId()));
            component.setPlanarReflection(jsonData.getBoolean("planarReflection", false));
        } catch (IllegalArgumentException e) {
            throw new SceneSerializationException("Invalid WaterBodyComponent: " + e.getMessage(), e);
        }
        return component;
    }
}
