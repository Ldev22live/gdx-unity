package io.github.ldev22live.gdxunity.engine.scene.play.serialization;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.engine.scene.play.NpcBehaviourComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;

/**
 * Serializer for {@link NpcBehaviourComponent} (TD-117), type id {@value #TYPE_ID}. Every setting is written; a missing field reads as
 * the default, and an unknown behaviour or a value out of range is an error naming it. A walk in progress is never saved.
 */
public class NpcBehaviourComponentSerializer implements ComponentSerializer<NpcBehaviourComponent> {
    public static final String TYPE_ID = "NpcBehaviourComponent";

    @Override
    public String getTypeId() {
        return TYPE_ID;
    }

    @Override
    public Class<NpcBehaviourComponent> getComponentClass() {
        return NpcBehaviourComponent.class;
    }

    @Override
    public void serialize(NpcBehaviourComponent component, Json json) {
        json.writeValue("behaviour", component.getBehaviour().name());
        json.writeValue("speed", component.getSpeed());
        json.writeValue("range", component.getRange());
        json.writeValue("patrolOffsetX", component.getPatrolOffsetX());
        json.writeValue("patrolOffsetZ", component.getPatrolOffsetZ());
        json.writeValue("pause", component.getPause());
    }

    @Override
    public NpcBehaviourComponent deserialize(JsonValue data, Json json) {
        NpcBehaviourComponent c = new NpcBehaviourComponent();
        try {
            c.setBehaviour(NpcBehaviourComponent.Behaviour.parse(data.getString("behaviour", c.getBehaviour().name())));
            c.setSpeed(data.getFloat("speed", c.getSpeed()));
            c.setRange(data.getFloat("range", c.getRange()));
            c.setPatrolOffsetX(data.getFloat("patrolOffsetX", c.getPatrolOffsetX()));
            c.setPatrolOffsetZ(data.getFloat("patrolOffsetZ", c.getPatrolOffsetZ()));
            c.setPause(data.getFloat("pause", c.getPause()));
        } catch (IllegalArgumentException e) {
            throw new SceneSerializationException("Invalid NpcBehaviourComponent: " + e.getMessage(), e);
        }
        return c;
    }
}
