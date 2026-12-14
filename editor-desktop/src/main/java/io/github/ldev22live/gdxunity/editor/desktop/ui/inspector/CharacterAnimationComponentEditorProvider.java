package io.github.ldev22live.gdxunity.editor.desktop.ui.inspector;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.command.ModifyComponentPropertyCommand;
import io.github.ldev22live.gdxunity.editor.core.inspector.ComponentEditorProvider;
import io.github.ldev22live.gdxunity.engine.render.character.CharacterAnimationStateMachine.State;
import io.github.ldev22live.gdxunity.engine.render.components.CharacterAnimationComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Details editor of a {@link CharacterAnimationComponent} (TD-121): for each state a drop-down of the clips the character's model
 * really has, with "Automatic" first (the clip named for the state, shown in brackets, or what plays instead when there is none);
 * the walk and run speeds, the run threshold and the blend time; and a line listing the states the model has no clip for. A clip
 * the model lacks cannot be chosen. Each change is an undoable command.
 */
public class CharacterAnimationComponentEditorProvider implements ComponentEditorProvider<CharacterAnimationComponent, Table> {
    /** The first entry of each clip drop-down. */
    static final String AUTOMATIC = "Automatic";

    @Override
    public Class<CharacterAnimationComponent> getComponentClass() {
        return CharacterAnimationComponent.class;
    }

    @Override
    public String getDisplayName() {
        return "Character Animation";
    }

    @Override
    public void buildEditor(Table container, Entity entity, CharacterAnimationComponent animation, EditorState state, Object skinObj) {
        Skin skin = (Skin) skinObj;
        container.left();
        List<String> available = animation.getAvailableClips();
        if (available.isEmpty()) {
            container.add(new Label("The model's clips show once it has loaded (on this entity or below it).", skin, "muted"))
                .left().padBottom(4).row();
        }
        for (State s : State.values()) {
            String automatic = automaticLabel(animation, s, available);
            List<String> options = new ArrayList<>();
            options.add(automatic);
            options.addAll(available);
            String chosen = animation.getClip(s);
            if (chosen != null && !available.contains(chosen) && !available.isEmpty()) {
                // A saved clip the model no longer has stays visible, marked
                options.add(chosen);
            }
            String current = chosen == null ? automatic : chosen;
            InspectorFieldRows.choiceRow(container, skin, s.label(), current, options.toArray(new String[0]), value -> {
                String clip = value.equals(automatic) ? null : value;
                if (!Objects.equals(clip, animation.getClip(s))) {
                    String old = animation.getClip(s);
                    state.executeCommand(new ModifyComponentPropertyCommand<>(state, entity.getId(), animation, old, clip,
                        c -> animation.setClip(s, c), "Change " + s.label() + " Clip"));
                }
            });
        }
        InspectorFieldRows.floatRow(container, skin, "Walk speed", animation.getWalkSpeed(),
            value -> change(state, entity, animation, animation.getWalkSpeed(), value, animation::setWalkSpeed, "Change Walk Speed"));
        InspectorFieldRows.floatRow(container, skin, "Run speed", animation.getRunSpeed(),
            value -> change(state, entity, animation, animation.getRunSpeed(), value, animation::setRunSpeed, "Change Run Speed"));
        InspectorFieldRows.floatRow(container, skin, "Run from", animation.getRunFrom(),
            value -> change(state, entity, animation, animation.getRunFrom(), value, animation::setRunFrom, "Change Run Threshold"));
        InspectorFieldRows.floatRow(container, skin, "Blend (s)", animation.getFadeSeconds(),
            value -> change(state, entity, animation, animation.getFadeSeconds(), value, animation::setFadeSeconds, "Change Blend Time"));
        List<State> missing = animation.missingStates();
        if (!missing.isEmpty()) {
            container.add(new Label("No clip in this model for: " + missing.stream().map(State::label).collect(Collectors.joining(", "))
                + ". A fallback plays instead.", skin, "muted")).left().padTop(4).row();
        }
        List<String> unknown = animation.unknownClips();
        if (!unknown.isEmpty()) {
            container.add(new Label("Not in this model, so not played: " + String.join(", ", unknown), skin, "muted"))
                .left().padTop(2).row();
        }
    }

    /** "Automatic (Idle)": the clip the state finds by name, or what plays without one. */
    static String automaticLabel(CharacterAnimationComponent animation, State state, List<String> available) {
        if (available.isEmpty()) {
            return AUTOMATIC;
        }
        return CharacterAnimationComponent.namedClip(state, available).map(clip -> AUTOMATIC + " (" + clip + ")")
            .orElse(AUTOMATIC + " (none: " + fallback(state) + ")");
    }

    private static String fallback(State state) {
        return switch (state) {
            case IDLE -> "rest pose";
            case WALK -> "Run, slower";
            case RUN -> "Walk, faster";
            case JUMP -> "Fall";
            case FALL -> "Jump, held";
            case LAND -> "skipped";
            case ATTACK, DEATH -> "nothing plays";
        };
    }

    /** Applies a change as an undoable command after checking the component accepts it. */
    private static <V> void change(EditorState state, Entity entity, CharacterAnimationComponent animation, V oldValue, V newValue,
                                   Consumer<V> setter, String description) {
        try {
            setter.accept(newValue);
        } catch (IllegalArgumentException e) {
            state.setStatusMessage(e.getMessage(), true);
            return;
        }
        setter.accept(oldValue);
        state.executeCommand(new ModifyComponentPropertyCommand<>(state, entity.getId(), animation, oldValue, newValue, setter,
            description));
    }
}
