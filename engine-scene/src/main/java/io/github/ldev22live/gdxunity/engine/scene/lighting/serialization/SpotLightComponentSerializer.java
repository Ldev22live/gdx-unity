package io.github.ldev22live.gdxunity.engine.scene.lighting.serialization;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SpotLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;

/**
 * Serializer for {@link SpotLightComponent} (V04, TD-113).
 */
public class SpotLightComponentSerializer implements ComponentSerializer<SpotLightComponent> {
    public static final String TYPE_ID = "SpotLightComponent";

    @Override
    public String getTypeId() {
        return TYPE_ID;
    }

    @Override
    public Class<SpotLightComponent> getComponentClass() {
        return SpotLightComponent.class;
    }

    @Override
    public void serialize(SpotLightComponent component, Json json) {
        json.writeValue("directionX", component.getDirection().x);
        json.writeValue("directionY", component.getDirection().y);
        json.writeValue("directionZ", component.getDirection().z);
        LightColorJson.write(json, component.getColor());
        json.writeValue("intensity", component.getIntensity());
        json.writeValue("range", component.getRange());
        json.writeValue("attenuation", component.getAttenuation());
        json.writeValue("innerAngle", component.getInnerAngleDegrees());
        json.writeValue("outerAngle", component.getOuterAngleDegrees());
        json.writeValue("castShadows", component.isCastShadows());
    }

    @Override
    public SpotLightComponent deserialize(JsonValue jsonData, Json json) {
        SpotLightComponent component = new SpotLightComponent();
        try {
            component.setDirection(
                jsonData.getFloat("directionX", 0f),
                jsonData.getFloat("directionY", -1f),
                jsonData.getFloat("directionZ", 0f));
            component.setColor(LightColorJson.read(jsonData, new Color(1f, 0.96f, 0.88f, 1f)));
            component.setIntensity(jsonData.getFloat("intensity", 2.0f));
            component.setRange(jsonData.getFloat("range", SpotLightComponent.DEFAULT_RANGE));
            component.setAttenuation(jsonData.getFloat("attenuation", SpotLightComponent.DEFAULT_ATTENUATION));
            float inner = jsonData.getFloat("innerAngle", SpotLightComponent.DEFAULT_INNER_ANGLE);
            float outer = jsonData.getFloat("outerAngle", SpotLightComponent.DEFAULT_OUTER_ANGLE);
            component.setConeAngles(inner, outer);
            component.setCastShadows(jsonData.getBoolean("castShadows", false));
        } catch (IllegalArgumentException e) {
            throw new SceneSerializationException("Invalid SpotLightComponent: " + e.getMessage(), e);
        }
        return component;
    }
}
