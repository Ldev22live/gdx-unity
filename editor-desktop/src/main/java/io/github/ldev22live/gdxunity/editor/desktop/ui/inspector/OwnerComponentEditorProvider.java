package io.github.ldev22live.gdxunity.editor.desktop.ui.inspector;

import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.inspector.ComponentEditorProvider;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioEditor;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioSetup;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.scenario.OwnerComponent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Details inspector editor for {@link OwnerComponent} (TD-108, A04, V07): displays the entity's scenario owner slot
 * and lets the author switch ownership (or clear to Unowned) via undoable {@link ScenarioEditor} commands.
 */
public final class OwnerComponentEditorProvider implements ComponentEditorProvider<OwnerComponent, Table> {
    private static final String UNOWNED = "Unowned";

    @Override
    public Class<OwnerComponent> getComponentClass() {
        return OwnerComponent.class;
    }

    @Override
    public String getDisplayName() {
        return "Scenario Owner";
    }

    @Override
    public void buildEditor(Table container, Entity entity, OwnerComponent owner, EditorState editorState, Object skinObj) {
        Skin skin = (Skin) skinObj;
        container.left();

        Scene scene = editorState.getActiveScene();
        List<ScenarioSetup.PlayerSlot> slots = scene != null
            ? ScenarioSetup.read(scene).map(ScenarioSetup::players).orElse(List.of())
            : List.of();

        Map<String, String> labelToId = new LinkedHashMap<>();
        labelToId.put(UNOWNED, null);
        String currentLabel = UNOWNED;
        for (ScenarioSetup.PlayerSlot slot : slots) {
            String label = slot.name();
            labelToId.put(label, slot.id());
            if (slot.id().equals(owner.getPlayerId())) {
                currentLabel = label;
            }
        }
        if (currentLabel.equals(UNOWNED) && owner.getPlayerId() != null && !owner.getPlayerId().isBlank()) {
            String unknown = "Unknown (" + owner.getPlayerId() + ")";
            labelToId.put(unknown, owner.getPlayerId());
            currentLabel = unknown;
        }

        List<String> choices = new ArrayList<>(labelToId.keySet());
        ScenarioEditor scenarioEditor = new ScenarioEditor(editorState);
        InspectorFieldRows.choiceRow(container, skin, "Owner", currentLabel, choices.toArray(new String[0]), chosen -> {
            String targetPlayerId = labelToId.get(chosen);
            scenarioEditor.assignOwner(List.of(entity.getId()), targetPlayerId);
        });
    }
}
