package io.github.ldev22live.gdxunity.editor.desktop.ui.inspector;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.command.ModifyComponentPropertyCommand;
import io.github.ldev22live.gdxunity.editor.core.inspector.ComponentEditorProvider;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.play.NpcBehaviourComponent;
import io.github.ldev22live.gdxunity.engine.scene.play.NpcBehaviourComponent.Behaviour;

import java.util.Arrays;
import java.util.function.Consumer;

/**
 * The inspector of <b>NPC Behaviour</b> (TD-117): the behaviour, and only the settings that behaviour uses. Every change is one undo
 * step.
 */
public class NpcBehaviourComponentEditorProvider implements ComponentEditorProvider<NpcBehaviourComponent, Table> {
    /** Wrap width of the hint under the settings. */
    private static final float HINT_WIDTH = 220f;

    @Override
    public Class<NpcBehaviourComponent> getComponentClass() {
        return NpcBehaviourComponent.class;
    }

    @Override
    public String getDisplayName() {
        return "NPC Behaviour";
    }

    @Override
    public void buildEditor(Table container, Entity entity, NpcBehaviourComponent npc, EditorState editorState, Object skinObj) {
        Skin skin = (Skin) skinObj;
        container.left();
        String[] labels = Arrays.stream(Behaviour.values()).map(Behaviour::getLabel).toArray(String[]::new);
        InspectorFieldRows.choiceRow(container, skin, "Behaviour", npc.getBehaviour().getLabel(), labels, label -> {
            Behaviour chosen = Arrays.stream(Behaviour.values()).filter(b -> b.getLabel().equals(label)).findFirst().orElseThrow();
            change(editorState, entity, npc, n -> n.setBehaviour(chosen), "NPC: " + label);
        });
        Behaviour behaviour = npc.getBehaviour();
        if (behaviour == Behaviour.IDLE) {
            hint(container, skin, "Stands where it was placed.");
            return;
        }
        InspectorFieldRows.floatRow(container, skin, "Speed", npc.getSpeed(),
            value -> change(editorState, entity, npc, n -> n.setSpeed(value), "Change NPC Speed"));
        if (behaviour != Behaviour.PATROL) {
            InspectorFieldRows.floatRow(container, skin, behaviour == Behaviour.WANDER ? "Wander radius" : "Sees player within",
                npc.getRange(), value -> change(editorState, entity, npc, n -> n.setRange(value), "Change NPC Range"));
        }
        if (behaviour == Behaviour.PATROL) {
            InspectorFieldRows.floatRow(container, skin, "Patrol to X", npc.getPatrolOffsetX(),
                value -> change(editorState, entity, npc, n -> n.setPatrolOffsetX(value), "Change Patrol Offset"));
            InspectorFieldRows.floatRow(container, skin, "Patrol to Z", npc.getPatrolOffsetZ(),
                value -> change(editorState, entity, npc, n -> n.setPatrolOffsetZ(value), "Change Patrol Offset"));
        }
        if (behaviour == Behaviour.WANDER || behaviour == Behaviour.PATROL) {
            InspectorFieldRows.floatRow(container, skin, "Wait (s)", npc.getPause(),
                value -> change(editorState, entity, npc, n -> n.setPause(value), "Change NPC Wait"));
        }
        if (behaviour == Behaviour.CHASE_PLAYER) {
            hint(container, skin, "What a touch does is up to the Rules: give it a trigger collider and a rule \"the player enters "
                + entity.getName() + "\".");
        } else {
            hint(container, skin, "Add a Nav Agent and Nav Mesh Bounds to walk around obstacles; otherwise it walks straight.");
        }
    }

    private static void hint(Table container, Skin skin, String text) {
        Label label = new Label(text, skin, "muted");
        label.setWrap(true);
        container.add(label).width(HINT_WIDTH).colspan(2).left().padTop(2f).row();
    }

    /** One undo step; {@code edit} runs on a copy first, so a refused value throws before anything changes. */
    private static void change(EditorState editorState, Entity entity, NpcBehaviourComponent npc, Consumer<NpcBehaviourComponent> edit,
                               String description) {
        NpcBehaviourComponent after = npc.copy();
        edit.accept(after);
        editorState.executeCommand(new ModifyComponentPropertyCommand<NpcBehaviourComponent, NpcBehaviourComponent>(editorState,
            entity.getId(), npc, npc.copy(), after, npc::set, description));
    }
}
