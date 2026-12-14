package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.command.ChangeTransformCommand;
import io.github.ldev22live.gdxunity.editor.core.command.DeleteEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.command.ModifyComponentPropertyCommand;
import io.github.ldev22live.gdxunity.editor.core.environment.EnvironmentPresets;
import io.github.ldev22live.gdxunity.editor.core.gizmo.TransformSnapshot;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterPreset;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Compact zero-overflow Water &amp; Waterfall panel embedded inside STUDIO's {@code World Settings} drawer
 * (V05-008, TD-112, TD-113).
 *
 * <p>Provides undoable creation, selection, deletion, preset application &amp; reset, elevation/dimension/flow/foam/
 * reflection tuning, bounded waterfall controls, and live water animation preview toggle without leaving the STUDIO
 * workspace.
 */
public final class EnvironmentWaterPanel extends Table {
    /** Fixed compact width fitting inside STUDIO's 280 px Properties panel with vertical-only scrolling. */
    public static final float COMPACT_WIDTH = 228f;
    private static final float LABEL_WIDTH = 72f;
    private static final float VALUE_WIDTH = 38f;
    private static final float ROW_HEIGHT = 22f;

    private final Skin skin;
    private final EditorState editorState;
    private final BooleanSupplier animationGetter;
    private final Consumer<Boolean> animationSetter;
    private final Supplier<Vector3> spawnPosition;
    private WaterPreset createPreset = WaterPreset.LAKE;
    private boolean rebuilding;

    public EnvironmentWaterPanel(Skin skin,
                                 EditorState editorState,
                                 BooleanSupplier animationGetter,
                                 Consumer<Boolean> animationSetter,
                                 Supplier<Vector3> spawnPosition) {
        super(Objects.requireNonNull(skin, "skin cannot be null"));
        this.skin = skin;
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.animationGetter = Objects.requireNonNull(animationGetter, "animationGetter cannot be null");
        this.animationSetter = Objects.requireNonNull(animationSetter, "animationSetter cannot be null");
        this.spawnPosition = Objects.requireNonNull(spawnPosition, "spawnPosition cannot be null");
        top().left();
        defaults().left().padBottom(3f);

        editorState.addListener(new EditorState.Listener() {
            @Override
            public void onActiveSceneChanged(Scene oldScene, Scene newScene) {
                refresh();
            }

            @Override
            public void onHierarchyModified() {
                refresh();
            }

            @Override
            public void onSelectionChanged(UUID previousSelectedId, UUID newSelectedId) {
                refresh();
            }
        });
        refresh();
    }

    /** Rebuilds the compact vertical controls to reflect scene water bodies, waterfalls, and current selection. */
    public void refresh() {
        if (rebuilding) {
            return;
        }
        rebuilding = true;
        try {
            clearChildren();
            Scene scene = editorState.getActiveScene();
            if (scene == null) {
                add(new Label("No scene open.", skin, "muted")).width(COMPACT_WIDTH).row();
                return;
            }
            buildCreateSection(scene);
            buildPreviewSection();
            buildSceneWaterList(scene);

            Entity selected = editorState.getSelectedEntity();
            if (selected != null && selected.getComponent(WaterBodyComponent.class) != null) {
                buildSelectedWaterSection(selected, selected.getComponent(WaterBodyComponent.class));
            } else if (selected != null && selected.getComponent(WaterfallComponent.class) != null) {
                buildSelectedWaterfallSection(selected, selected.getComponent(WaterfallComponent.class));
            }
        } finally {
            rebuilding = false;
        }
    }

    private void buildCreateSection(Scene scene) {
        addSectionTitle("Create Water");
        List<WaterPreset> primary = WaterPreset.primaryPresets();
        String[] presetNames = new String[primary.size()];
        for (int i = 0; i < primary.size(); i++) {
            presetNames[i] = primary.get(i).getDisplayName();
        }
        SelectBox<String> presetBox = new SelectBox<>(skin);
        presetBox.setItems(presetNames);
        presetBox.setSelected(createPreset.getDisplayName());
        presetBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                WaterPreset.find(presetBox.getSelected()).ifPresent(p -> createPreset = p);
            }
        });
        add(presetBox).width(COMPACT_WIDTH).height(ROW_HEIGHT).row();

        Table btnRow = new Table(skin);
        btnRow.left();
        TextButton addWaterBtn = new TextButton("+ Water Body", skin, "primary");
        addWaterBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Vector3 pos = spawnPosition.get();
                editorState.executeCommand(EnvironmentPresets.addWater(editorState, pos, createPreset));
                selectNewest(scene, WaterBodyComponent.class);
            }
        });
        TextButton addWfBtn = new TextButton("+ Waterfall", skin, "flat");
        addWfBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Vector3 pos = spawnPosition.get();
                editorState.executeCommand(EnvironmentPresets.addWaterfall(editorState, pos));
                selectNewest(scene, WaterfallComponent.class);
            }
        });
        btnRow.add(addWaterBtn).width(122f).height(ROW_HEIGHT).padRight(6f);
        btnRow.add(addWfBtn).width(100f).height(ROW_HEIGHT);
        add(btnRow).width(COMPACT_WIDTH).row();
    }

    private void buildPreviewSection() {
        boolean animating = animationGetter.getAsBoolean();
        TextButton previewBtn = new TextButton(animating ? "Preview Animation: ON" : "Preview Animation: PAUSED", skin, "flat");
        previewBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                animationSetter.accept(!animationGetter.getAsBoolean());
                refresh();
            }
        });
        add(previewBtn).width(COMPACT_WIDTH).height(ROW_HEIGHT).row();
    }

    private void buildSceneWaterList(Scene scene) {
        List<Entity> waters = EnvironmentPresets.findWaterEntities(scene);
        List<Entity> waterfalls = EnvironmentPresets.findWaterfallEntities(scene);
        if (waters.isEmpty() && waterfalls.isEmpty()) {
            add(new Label("No water or waterfalls yet.", skin, "muted")).width(COMPACT_WIDTH).row();
            return;
        }
        addSectionTitle("Scene Water (" + (waters.size() + waterfalls.size()) + ")");
        for (Entity e : waters) {
            boolean sel = editorState.isSelected(e.getId());
            TextButton btn = new TextButton((sel ? "> " : "") + e.getName() + " [Water]", skin, sel ? "primary" : "flat");
            btn.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    editorState.setSelectedEntityId(e.getId());
                }
            });
            add(btn).width(COMPACT_WIDTH).height(ROW_HEIGHT).row();
        }
        for (Entity e : waterfalls) {
            boolean sel = editorState.isSelected(e.getId());
            TextButton btn = new TextButton((sel ? "> " : "") + e.getName() + " [Waterfall]", skin, sel ? "primary" : "flat");
            btn.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    editorState.setSelectedEntityId(e.getId());
                }
            });
            add(btn).width(COMPACT_WIDTH).height(ROW_HEIGHT).row();
        }
    }

    private void buildSelectedWaterSection(Entity entity, WaterBodyComponent water) {
        addSectionTitle("Selected: " + entity.getName());
        WaterPreset[] allPresets = WaterPreset.values();
        String[] names = new String[allPresets.length];
        for (int i = 0; i < allPresets.length; i++) {
            names[i] = allPresets[i].getDisplayName();
        }
        SelectBox<String> presetBox = new SelectBox<>(skin);
        presetBox.setItems(names);
        WaterPreset active = WaterPreset.matching(water)
            .or(() -> WaterPreset.find(water.getPresetId()))
            .orElse(WaterPreset.LAKE);
        presetBox.setSelected(active.getDisplayName());
        add(presetBox).width(COMPACT_WIDTH).height(ROW_HEIGHT).row();

        Table pRow = new Table(skin);
        pRow.left();
        TextButton applyBtn = new TextButton("Apply Preset", skin, "primary");
        applyBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                WaterPreset.find(presetBox.getSelected()).ifPresent(p ->
                    editorState.executeCommand(EnvironmentPresets.applyWater(editorState, entity, p)));
            }
        });
        TextButton resetBtn = new TextButton("Reset", skin, "flat");
        resetBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editorState.executeCommand(EnvironmentPresets.resetWaterPreset(editorState, entity));
            }
        });
        pRow.add(applyBtn).width(142f).height(ROW_HEIGHT).padRight(6f);
        pRow.add(resetBtn).width(80f).height(ROW_HEIGHT);
        add(pRow).width(COMPACT_WIDTH).row();

        addSliderRow("Elevation", -500f, 1500f, 5f, entity.getTransform().getLocalPosition().y, "%.0f", val -> {
            Vector3 oldPos = new Vector3(entity.getTransform().getLocalPosition());
            TransformSnapshot before = TransformSnapshot.capture(entity.getTransform());
            Vector3 p = new Vector3(oldPos);
            p.y = val;
            entity.getTransform().setLocalPosition(p);
            TransformSnapshot after = TransformSnapshot.capture(entity.getTransform());
            entity.getTransform().setLocalPosition(oldPos);
            editorState.executeCommand(new ChangeTransformCommand(editorState, entity.getId(), before, after, "Change Water Elevation"));
        });
        addSliderRow("Width", 100f, 12000f, 50f, water.getWidth(), "%.0f", val ->
            editWater(entity, water, w -> w.setSize(val, w.getLength()), "Change Water Width"));
        addSliderRow("Length", 100f, 12000f, 50f, water.getLength(), "%.0f", val ->
            editWater(entity, water, w -> w.setSize(w.getWidth(), val), "Change Water Length"));
        addSliderRow("Opacity", 0.05f, 1.0f, 0.02f, water.getOpacity(), "%.2f", val ->
            editWater(entity, water, w -> w.setOpacity(val), "Change Water Opacity"));
        addSliderRow("Depth Blend", 20f, 1000f, 10f, water.getDepthTransitionDistance(), "%.0f", val ->
            editWater(entity, water, w -> w.setDepthTransitionDistance(val), "Change Depth Transition"));
        addSliderRow("Flow Speed", 0f, 500f, 5f, water.getFlowSpeed(), "%.0f", val ->
            editWater(entity, water, w -> w.setFlowSpeed(val), "Change Flow Speed"));
        addSliderRow("Foam", 0f, 2.0f, 0.05f, water.getFoamIntensity(), "%.2f", val ->
            editWater(entity, water, w -> w.setFoamIntensity(val), "Change Shoreline Foam"));
        addSliderRow("Reflection", 0f, 1.5f, 0.05f, water.getReflectionStrength(), "%.2f", val ->
            editWater(entity, water, w -> w.setReflectionStrength(val), "Change Water Reflection"));

        Table actionRow = new Table(skin);
        actionRow.left();
        TextButton dupBtn = new TextButton("Duplicate", skin, "flat");
        dupBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editorState.setSelectedEntityId(entity.getId());
                editorState.duplicateSelectedEntity();
            }
        });
        TextButton deleteBtn = new TextButton("Delete", skin, "flat");
        deleteBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editorState.executeCommand(new DeleteEntityCommand(editorState, entity.getId()));
            }
        });
        actionRow.add(dupBtn).width(111f).height(ROW_HEIGHT).padRight(6f);
        actionRow.add(deleteBtn).width(111f).height(ROW_HEIGHT);
        add(actionRow).width(COMPACT_WIDTH).padTop(4f).row();
    }

    private void buildSelectedWaterfallSection(Entity entity, WaterfallComponent wf) {
        addSectionTitle("Waterfall: " + entity.getName());
        add(new Label("Visual-only effect (no fluid physics)", skin, "muted")).width(COMPACT_WIDTH).row();
        addSliderRow("Width", 20f, 1600f, 10f, wf.getWidth(), "%.0f", val ->
            editWaterfall(entity, wf, w -> w.setDimensions(val, w.getHeight()), "Change Waterfall Width"));
        addSliderRow("Height", 40f, 2000f, 10f, wf.getHeight(), "%.0f", val ->
            editWaterfall(entity, wf, w -> w.setDimensions(w.getWidth(), val), "Change Waterfall Height"));
        addSliderRow("Flow Speed", 0f, 800f, 10f, wf.getFlowSpeed(), "%.0f", val ->
            editWaterfall(entity, wf, w -> w.setFlowSpeed(val), "Change Waterfall Flow"));
        addSliderRow("Foam", 0f, 2.0f, 0.05f, wf.getFoamIntensity(), "%.2f", val ->
            editWaterfall(entity, wf, w -> w.setFoamIntensity(val), "Change Waterfall Foam"));
        addSliderRow("Mist", 0f, 2.0f, 0.05f, wf.getMistIntensity(), "%.2f", val ->
            editWaterfall(entity, wf, w -> w.setMistIntensity(val), "Change Waterfall Mist"));
        addSliderRow("Splash", 0f, 2.0f, 0.05f, wf.getSplashIntensity(), "%.2f", val ->
            editWaterfall(entity, wf, w -> w.setSplashIntensity(val), "Change Waterfall Splash"));

        Table actionRow = new Table(skin);
        actionRow.left();
        TextButton dupBtn = new TextButton("Duplicate", skin, "flat");
        dupBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editorState.setSelectedEntityId(entity.getId());
                editorState.duplicateSelectedEntity();
            }
        });
        TextButton deleteBtn = new TextButton("Delete", skin, "flat");
        deleteBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editorState.executeCommand(new DeleteEntityCommand(editorState, entity.getId()));
            }
        });
        actionRow.add(dupBtn).width(111f).height(ROW_HEIGHT).padRight(6f);
        actionRow.add(deleteBtn).width(111f).height(ROW_HEIGHT);
        add(actionRow).width(COMPACT_WIDTH).padTop(4f).row();
    }

    private void selectNewest(Scene scene, Class<? extends io.github.ldev22live.gdxunity.engine.scene.Component> type) {
        Entity newest = null;
        for (Entity e : scene.getAllEntities()) {
            if (e.getComponent(type) != null) {
                newest = e;
            }
        }
        if (newest != null) {
            editorState.setSelectedEntityId(newest.getId());
        }
    }

    private void editWater(Entity entity, WaterBodyComponent water, Consumer<WaterBodyComponent> mutator, String desc) {
        WaterBodyComponent after = water.copy();
        mutator.accept(after);
        editorState.executeCommand(new ModifyComponentPropertyCommand<>(
            editorState, entity.getId(), water, water.copy(), after, water::set, desc));
    }

    private void editWaterfall(Entity entity, WaterfallComponent wf, Consumer<WaterfallComponent> mutator, String desc) {
        WaterfallComponent after = wf.copy();
        mutator.accept(after);
        editorState.executeCommand(new ModifyComponentPropertyCommand<>(
            editorState, entity.getId(), wf, wf.copy(), after, wf::set, desc));
    }

    private void addSectionTitle(String title) {
        Label label = new Label(title, skin, "section");
        add(label).width(COMPACT_WIDTH).padTop(4f).padBottom(2f).row();
    }

    private void addSliderRow(String labelText, float min, float max, float step, float initial,
                              String format, Consumer<Float> onCommit) {
        Table row = new Table(skin);
        row.left();
        Label name = new Label(labelText, skin, "muted");
        float clamped = Math.max(min, Math.min(max, initial));
        Slider slider = new Slider(min, max, step, false, skin);
        slider.setValue(clamped);
        Label valLabel = new Label(String.format(Locale.US, format, clamped), skin, "muted");
        slider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                float v = slider.getValue();
                valLabel.setText(String.format(Locale.US, format, v));
                if (!rebuilding && !slider.isDragging()) {
                    onCommit.accept(v);
                }
            }
        });
        row.add(name).width(LABEL_WIDTH).left().padRight(4f);
        row.add(slider).width(COMPACT_WIDTH - LABEL_WIDTH - VALUE_WIDTH - 8f).padRight(4f);
        row.add(valLabel).width(VALUE_WIDTH).right();
        add(row).width(COMPACT_WIDTH).height(ROW_HEIGHT).row();
    }
}
