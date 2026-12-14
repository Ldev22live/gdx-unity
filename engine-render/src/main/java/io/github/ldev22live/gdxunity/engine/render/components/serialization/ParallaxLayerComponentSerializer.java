package io.github.ldev22live.gdxunity.engine.render.components.serialization;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.engine.render.components.ParallaxLayerComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;

/** Serializer for {@link ParallaxLayerComponent} (TD-119); missing keys take the component defaults (0). */
public class ParallaxLayerComponentSerializer implements ComponentSerializer<ParallaxLayerComponent> {
    public static final String TYPE_ID = "ParallaxLayerComponent";

    @Override
    public String getTypeId() {
        return TYPE_ID;
    }

    @Override
    public Class<ParallaxLayerComponent> getComponentClass() {
        return ParallaxLayerComponent.class;
    }

    @Override
    public void serialize(ParallaxLayerComponent component, Json json) {
        json.writeValue("factorX", component.getFactorX());
        json.writeValue("factorY", component.getFactorY());
        json.writeValue("referenceX", component.getReferenceX());
        json.writeValue("referenceY", component.getReferenceY());
    }

    @Override
    public ParallaxLayerComponent deserialize(JsonValue jsonData, Json json) {
        try {
            return new ParallaxLayerComponent(jsonData.getFloat("factorX", 0f), jsonData.getFloat("factorY", 0f),
                jsonData.getFloat("referenceX", 0f), jsonData.getFloat("referenceY", 0f));
        } catch (IllegalArgumentException e) {
            throw new SceneSerializationException("Invalid ParallaxLayerComponent: " + e.getMessage(), e);
        }
    }
}
