package io.github.ldev22live.gdxunity.engine.render.components.serialization;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import io.github.ldev22live.gdxunity.engine.render.character.CharacterAnimationStateMachine.State;
import io.github.ldev22live.gdxunity.engine.render.components.CharacterAnimationComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializationException;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Serializer for {@link CharacterAnimationComponent} (TD-121). Only the clips set by hand are written, under {@code clips} by state
 * name in lower case ({@code "attack": "Shoot"}); a state left out uses the model's clip named for it. Missing speeds take the
 * component's defaults; an unknown state name is refused.
 */
public class CharacterAnimationComponentSerializer implements ComponentSerializer<CharacterAnimationComponent> {
    public static final String TYPE_ID = "CharacterAnimationComponent";

    @Override
    public String getTypeId() {
        return TYPE_ID;
    }

    @Override
    public Class<CharacterAnimationComponent> getComponentClass() {
        return CharacterAnimationComponent.class;
    }

    @Override
    public void serialize(CharacterAnimationComponent component, Json json) {
        Map<String, String> clips = new TreeMap<>();
        component.getClips().forEach((state, clip) -> clips.put(state.name().toLowerCase(Locale.ROOT), clip));
        if (!clips.isEmpty()) {
            json.writeObjectStart("clips");
            clips.forEach(json::writeValue);
            json.writeObjectEnd();
        }
        json.writeValue("walkSpeed", component.getWalkSpeed());
        json.writeValue("runSpeed", component.getRunSpeed());
        json.writeValue("runFrom", component.getRunFrom());
        json.writeValue("fadeSeconds", component.getFadeSeconds());
    }

    @Override
    public CharacterAnimationComponent deserialize(JsonValue jsonData, Json json) {
        CharacterAnimationComponent component = new CharacterAnimationComponent();
        try {
            JsonValue clips = jsonData.get("clips");
            if (clips != null) {
                for (JsonValue clip = clips.child; clip != null; clip = clip.next) {
                    component.setClip(State.valueOf(clip.name.toUpperCase(Locale.ROOT)), clip.asString());
                }
            }
            component.setWalkSpeed(jsonData.getFloat("walkSpeed", CharacterAnimationComponent.DEFAULT_WALK_SPEED));
            component.setRunSpeed(jsonData.getFloat("runSpeed", CharacterAnimationComponent.DEFAULT_RUN_SPEED));
            component.setRunFrom(jsonData.getFloat("runFrom", CharacterAnimationComponent.DEFAULT_RUN_FROM));
            component.setFadeSeconds(jsonData.getFloat("fadeSeconds", CharacterAnimationComponent.DEFAULT_FADE_SECONDS));
        } catch (IllegalArgumentException e) {
            throw new SceneSerializationException("Invalid CharacterAnimationComponent: " + e.getMessage(), e);
        }
        return component;
    }
}
