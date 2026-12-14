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
import io.github.ldev22live.gdxunity.editor.core.command.ModifyComponentPropertyCommand;
import io.github.ldev22live.gdxunity.editor.core.environment.EnvironmentPresets;
import io.github.ldev22live.gdxunity.engine.render.RenderQuality3D;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.LightingPreset;
import io.github.ldev22live.gdxunity.engine.scene.environment.TimeOfDayCycle;
import io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Compact zero-overflow Lighting &amp; Atmosphere panel embedded inside STUDIO's {@code World Settings} drawer
 * (V04-006, TD-112, TD-113).
 *
 * <p>Provides cohesive live controls for environment presets (apply &amp; reset), 24-hour time-of-day preview
 * without requiring Play Mode, directional sunlight, shadow resolution/distance/bias/PCF, fog &amp; height fog,
 * exposure &amp; tone mapping, hardware-aware {@link RenderQuality3D}, and one-click local light creation — all
 * routed through undoable {@link io.github.ldev22live.gdxunity.editor.core.command.EditorCommand}s.
 */
public final class EnvironmentLightingPanel extends Table {
    /** Fixed compact width fitting inside STUDIO's 280 px Properties panel with vertical-only scrolling. */
    public static final float COMPACT_WIDTH = 228f;
    private static final float LABEL_WIDTH = 72f;
    private static final float VALUE_WIDTH = 36f;
    private static final float ROW_HEIGHT = 22f;
    private static final String[] SHADOW_RES_LABELS = {"Auto", "512", "1024", "2048", "4096"};
    private static final int[] SHADOW_RES_VALUES = {0, 512, 1024, 2048, 4096};

    private final Skin skin;
    private final EditorState editorState;
    private final Supplier<RenderQuality3D> qualityGetter;
    private final Consumer<RenderQuality3D> qualitySetter;
    private final Supplier<Vector3> spawnPosition;
    private boolean rebuilding;

    public EnvironmentLightingPanel(Skin skin,
                                    EditorState editorState,
                                    Supplier<RenderQuality3D> qualityGetter,
                                    Consumer<RenderQuality3D> qualitySetter,
                                    Supplier<Vector3> spawnPosition) {
        super(Objects.requireNonNull(skin, "skin cannot be null"));
        this.skin = skin;
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.qualityGetter = Objects.requireNonNull(qualityGetter, "qualityGetter cannot be null");
        this.qualitySetter = Objects.requireNonNull(qualitySetter, "qualitySetter cannot be null");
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
                // Keep lighting controls synced without unnecessary rebuild churn
            }
        });
        refresh();
    }

    /** Rebuilds the compact vertical controls to reflect the active scene's lighting components. */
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
            Entity sunEntity = EnvironmentPresets.findDirectionalLightEntity(scene);
            DirectionalLightComponent sun = sunEntity != null ? sunEntity.getComponent(DirectionalLightComponent.class) : null;
            Entity atmoEntity = EnvironmentPresets.findSkyEntity(scene);
            AtmosphereComponent atmo = atmoEntity != null ? atmoEntity.getComponent(AtmosphereComponent.class) : null;
            Entity toneEntity = EnvironmentPresets.findToneMappingEntity(scene);
            ToneMappingComponent tone = toneEntity != null ? toneEntity.getComponent(ToneMappingComponent.class) : null;

            buildPresetsSection(scene);
            buildTimeOfDaySection(atmoEntity, atmo);
            buildSunAndShadowsSection(sunEntity, sun);
            buildSkyAndFogSection(atmoEntity, atmo);
            buildExposureAndQualitySection(toneEntity, tone);
            buildLocalLightsSection();
        } finally {
            rebuilding = false;
        }
    }

    private void buildPresetsSection(Scene scene) {
        addSectionTitle("Environment Preset");
        String[] presetNames = new String[LightingPreset.values().length];
        for (int i = 0; i < LightingPreset.values().length; i++) {
            presetNames[i] = LightingPreset.values()[i].getDisplayName();
        }
        SelectBox<String> presetBox = new SelectBox<>(skin);
        presetBox.setItems(presetNames);
        LightingPreset active = EnvironmentPresets.findActiveLightingPreset(scene).orElse(LightingPreset.CLEAR_DAY);
        presetBox.setSelected(active.getDisplayName());
        add(presetBox).width(COMPACT_WIDTH).height(ROW_HEIGHT).row();

        Table btnRow = new Table(skin);
        btnRow.left();
        TextButton applyBtn = new TextButton("Apply Preset", skin, "primary");
        applyBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                LightingPreset.find(presetBox.getSelected()).ifPresent(p ->
                    editorState.executeCommand(EnvironmentPresets.applyLightingPreset(editorState, p)));
            }
        });
        TextButton resetBtn = new TextButton("Reset", skin, "flat");
        resetBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editorState.executeCommand(EnvironmentPresets.resetLightingPreset(editorState));
            }
        });
        btnRow.add(applyBtn).width(142f).height(ROW_HEIGHT).padRight(6f);
        btnRow.add(resetBtn).width(80f).height(ROW_HEIGHT);
        add(btnRow).width(COMPACT_WIDTH).row();
    }

    private void buildTimeOfDaySection(Entity atmoEntity, AtmosphereComponent atmo) {
        addSectionTitle("Time of Day");
        boolean enabled = atmo != null && atmo.isTimeOfDayEnabled();
        float hours = atmo != null ? atmo.getTimeOfDayHours() : AtmosphereComponent.DEFAULT_TIME_HOURS;
        boolean playing = atmo != null && atmo.isTimeOfDayPlaying();

        Table topRow = new Table(skin);
        topRow.left();
        TextButton enableBtn = new TextButton(enabled ? "Cycle: ON" : "Cycle: OFF", skin, enabled ? "primary" : "flat");
        enableBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (atmo == null) {
                    editorState.executeCommand(EnvironmentPresets.applyLightingPreset(editorState, LightingPreset.CLEAR_DAY));
                }
                Entity e = EnvironmentPresets.findSkyEntity(editorState.getActiveScene());
                AtmosphereComponent target = e != null ? e.getComponent(AtmosphereComponent.class) : null;
                if (target != null) {
                    editAtmosphere(e, target, a -> a.setTimeOfDayEnabled(!target.isTimeOfDayEnabled()), "Toggle Time of Day");
                }
            }
        });
        TextButton playBtn = new TextButton(playing ? "Pause" : "Play", skin, "flat");
        playBtn.setDisabled(!enabled);
        playBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (atmo != null && atmoEntity != null && atmo.isTimeOfDayEnabled()) {
                    editAtmosphere(atmoEntity, atmo, a -> a.setTimeOfDayPlaying(!atmo.isTimeOfDayPlaying()),
                        atmo.isTimeOfDayPlaying() ? "Pause Time of Day" : "Play Time of Day");
                }
            }
        });
        Label clockLabel = new Label(TimeOfDayCycle.formatClock(hours), skin);
        topRow.add(enableBtn).width(96f).height(ROW_HEIGHT).padRight(4f);
        topRow.add(playBtn).width(64f).height(ROW_HEIGHT).padRight(6f);
        topRow.add(clockLabel).width(58f);
        add(topRow).width(COMPACT_WIDTH).row();

        if (atmo != null && atmoEntity != null) {
            addSliderRow("Time", 0f, 23.95f, 0.1f, hours, v -> TimeOfDayCycle.formatClock(v), value -> {
                editAtmosphere(atmoEntity, atmo, a -> {
                    a.setTimeOfDayEnabled(true);
                    a.setTimeOfDayHours(value);
                }, "Set Time of Day");
            });
            addSliderRow("Speed", 0f, 4f, 0.05f, atmo.getTimeOfDaySpeed(), v -> String.format(Locale.ROOT, "%.2f", v),
                value -> editAtmosphere(atmoEntity, atmo, a -> a.setTimeOfDaySpeed(value), "Change Time Speed"));
        }
    }

    private void buildSunAndShadowsSection(Entity sunEntity, DirectionalLightComponent sun) {
        addSectionTitle("Sun & Shadows");
        if (sun == null || sunEntity == null) {
            add(new Label("Apply a preset to add Sun Light.", skin, "muted")).width(COMPACT_WIDTH).row();
            return;
        }
        Table headerRow = new Table(skin);
        headerRow.left();
        TextButton selectSun = new TextButton("Select Sun", skin, "flat");
        selectSun.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editorState.setSelectedEntityId(sunEntity.getId());
            }
        });
        TextButton shadowToggle = new TextButton(sun.isCastShadows() ? "Shadows: ON" : "Shadows: OFF", skin,
            sun.isCastShadows() ? "primary" : "flat");
        shadowToggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editSun(sunEntity, sun, s -> s.setCastShadows(!sun.isCastShadows()), "Toggle Sun Shadows");
            }
        });
        headerRow.add(selectSun).width(104f).height(ROW_HEIGHT).padRight(6f);
        headerRow.add(shadowToggle).width(118f).height(ROW_HEIGHT);
        add(headerRow).width(COMPACT_WIDTH).row();

        addSliderRow("Intensity", 0f, 3f, 0.05f, sun.getIntensity(), v -> String.format(Locale.ROOT, "%.2f", v),
            value -> editSun(sunEntity, sun, s -> s.setIntensity(value), "Change Sun Intensity"));

        // Shadow resolution selector
        Table resRow = new Table(skin);
        resRow.left();
        resRow.add(new Label("Shadow Res", skin, "muted")).width(LABEL_WIDTH).left();
        SelectBox<String> resBox = new SelectBox<>(skin);
        resBox.setItems(SHADOW_RES_LABELS);
        resBox.setSelected(shadowResLabel(sun.getShadowMapResolution()));
        resBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (rebuilding) return;
                int chosen = shadowResValue(resBox.getSelected());
                if (chosen != sun.getShadowMapResolution()) {
                    editSun(sunEntity, sun, s -> s.setShadowMapResolution(chosen), "Change Shadow Resolution");
                }
            }
        });
        resRow.add(resBox).width(COMPACT_WIDTH - LABEL_WIDTH).height(ROW_HEIGHT);
        add(resRow).width(COMPACT_WIDTH).row();

        float currentDist = sun.getShadowDistance() > 0f ? sun.getShadowDistance() : 3000f;
        addSliderRow("Distance", 800f, 8000f, 200f, currentDist, v -> String.format(Locale.ROOT, "%.0f", v),
            value -> editSun(sunEntity, sun, s -> s.setShadowDistance(value), "Change Shadow Distance"));

        addSliderRow("Bias", 0f, 0.01f, 0.0002f, sun.getShadowBias(), v -> String.format(Locale.ROOT, "%.4f", v),
            value -> editSun(sunEntity, sun, s -> s.setShadowBias(value), "Change Shadow Bias"));

        addSliderRow("Norm Bias", 0f, 3f, 0.1f, sun.getShadowNormalBias(), v -> String.format(Locale.ROOT, "%.1f", v),
            value -> editSun(sunEntity, sun, s -> s.setShadowNormalBias(value), "Change Normal Bias"));

        TextButton softBtn = new TextButton(sun.isSoftShadows() ? "Soft Shadows (PCF): ON" : "Soft Shadows (PCF): OFF", skin, "flat");
        softBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editSun(sunEntity, sun, s -> s.setSoftShadows(!sun.isSoftShadows()), "Toggle Soft Shadows");
            }
        });
        add(softBtn).width(COMPACT_WIDTH).height(ROW_HEIGHT).row();
    }

    private void buildSkyAndFogSection(Entity atmoEntity, AtmosphereComponent atmo) {
        addSectionTitle("Sky & Fog");
        if (atmo == null || atmoEntity == null) {
            add(new Label("Apply a preset to edit Sky & Fog.", skin, "muted")).width(COMPACT_WIDTH).row();
            return;
        }
        addSliderRow("Ambient", 0f, 2.5f, 0.05f, atmo.getAmbientIntensity(), v -> String.format(Locale.ROOT, "%.2f", v),
            value -> editAtmosphere(atmoEntity, atmo, a -> a.setAmbientIntensity(value), "Change Ambient Intensity"));

        Table fogBtns = new Table(skin);
        fogBtns.left();
        TextButton fogBtn = new TextButton(atmo.isFogEnabled() ? "Fog: ON" : "Fog: OFF", skin,
            atmo.isFogEnabled() ? "primary" : "flat");
        fogBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editAtmosphere(atmoEntity, atmo, a -> a.setFogEnabled(!atmo.isFogEnabled()), "Toggle Distance Fog");
            }
        });
        TextButton hFogBtn = new TextButton(atmo.isHeightFogEnabled() ? "Height: ON" : "Height: OFF", skin,
            atmo.isHeightFogEnabled() ? "primary" : "flat");
        hFogBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                editAtmosphere(atmoEntity, atmo, a -> a.setHeightFogEnabled(!atmo.isHeightFogEnabled()), "Toggle Height Fog");
            }
        });
        fogBtns.add(fogBtn).width(110f).height(ROW_HEIGHT).padRight(6f);
        fogBtns.add(hFogBtn).width(112f).height(ROW_HEIGHT);
        add(fogBtns).width(COMPACT_WIDTH).row();

        if (atmo.isFogEnabled()) {
            addSliderRow("Fog Start", 0f, 10000f, 100f, Math.min(atmo.getFogStart(), 10000f),
                v -> String.format(Locale.ROOT, "%.0f", v),
                value -> editAtmosphere(atmoEntity, atmo, a -> a.setFogRange(value, Math.max(value + 500f, a.getFogEnd())),
                    "Change Fog Start"));
            addSliderRow("Fog End", 1000f, 40000f, 500f, Math.min(atmo.getFogEnd(), 40000f),
                v -> String.format(Locale.ROOT, "%.0f", v),
                value -> editAtmosphere(atmoEntity, atmo, a -> a.setFogRange(Math.min(a.getFogStart(), value - 500f), value),
                    "Change Fog End"));
        }
    }

    private void buildExposureAndQualitySection(Entity toneEntity, ToneMappingComponent tone) {
        addSectionTitle("Exposure & Quality");
        if (tone != null && toneEntity != null) {
            addSliderRow("Exposure", 0.25f, 2.5f, 0.05f, tone.getExposure(), v -> String.format(Locale.ROOT, "%.2f", v),
                value -> editTone(toneEntity, tone, t -> t.setExposure(value), "Change Exposure"));

            Table opRow = new Table(skin);
            opRow.left();
            opRow.add(new Label("Tone Map", skin, "muted")).width(LABEL_WIDTH).left();
            SelectBox<ToneMappingComponent.Operator> opBox = new SelectBox<>(skin);
            opBox.setItems(ToneMappingComponent.Operator.values());
            opBox.setSelected(tone.getOperator());
            opBox.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (rebuilding) return;
                    ToneMappingComponent.Operator chosen = opBox.getSelected();
                    if (chosen != tone.getOperator()) {
                        editTone(toneEntity, tone, t -> t.setOperator(chosen), "Change Tone Mapping");
                    }
                }
            });
            opRow.add(opBox).width(COMPACT_WIDTH - LABEL_WIDTH).height(ROW_HEIGHT);
            add(opRow).width(COMPACT_WIDTH).row();
        }

        Table qualityRow = new Table(skin);
        qualityRow.left();
        qualityRow.add(new Label("Quality", skin, "muted")).width(LABEL_WIDTH).left();
        SelectBox<RenderQuality3D> qualityBox = new SelectBox<>(skin);
        qualityBox.setItems(RenderQuality3D.values());
        qualityBox.setSelected(qualityGetter.get());
        qualityBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (rebuilding) return;
                RenderQuality3D chosen = qualityBox.getSelected();
                if (chosen != null && chosen != qualityGetter.get()) {
                    qualitySetter.accept(chosen);
                }
            }
        });
        qualityRow.add(qualityBox).width(COMPACT_WIDTH - LABEL_WIDTH).height(ROW_HEIGHT);
        add(qualityRow).width(COMPACT_WIDTH).row();
    }

    private void buildLocalLightsSection() {
        addSectionTitle("Local Lights");
        Table row = new Table(skin);
        row.left();
        TextButton addPoint = new TextButton("+ Point Light", skin, "flat");
        addPoint.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Vector3 pos = new Vector3(spawnPosition.get());
                pos.y += 180f;
                editorState.executeCommand(EnvironmentPresets.addPointLight(editorState, pos));
            }
        });
        TextButton addSpot = new TextButton("+ Spot Light", skin, "flat");
        addSpot.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Vector3 pos = new Vector3(spawnPosition.get());
                pos.y += 280f;
                editorState.executeCommand(EnvironmentPresets.addSpotLight(editorState, pos));
            }
        });
        row.add(addPoint).width(111f).height(ROW_HEIGHT).padRight(6f);
        row.add(addSpot).width(111f).height(ROW_HEIGHT);
        add(row).width(COMPACT_WIDTH).row();
    }

    private void addSectionTitle(String title) {
        Label label = new Label(title, skin, "section");
        add(label).width(COMPACT_WIDTH).padTop(4f).padBottom(2f).left().row();
    }

    private void addSliderRow(String label, float min, float max, float step, float initial,
                              java.util.function.Function<Float, String> formatter, Consumer<Float> onCommit) {
        Table row = new Table(skin);
        row.left();
        row.add(new Label(label, skin, "muted")).width(LABEL_WIDTH).left();
        float clamped = Math.max(min, Math.min(max, initial));
        Slider slider = new Slider(min, max, step, false, skin);
        slider.setValue(clamped);
        Label valLabel = new Label(formatter.apply(clamped), skin, "muted");
        slider.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                float v = slider.getValue();
                valLabel.setText(formatter.apply(v));
                if (!rebuilding && !slider.isDragging()) {
                    onCommit.accept(v);
                }
            }
        });
        row.add(slider).width(COMPACT_WIDTH - LABEL_WIDTH - VALUE_WIDTH - 4f).height(ROW_HEIGHT).padRight(4f);
        row.add(valLabel).width(VALUE_WIDTH).right();
        add(row).width(COMPACT_WIDTH).row();
    }

    private void editSun(Entity entity, DirectionalLightComponent sun, Consumer<DirectionalLightComponent> edit, String desc) {
        DirectionalLightComponent after = sun.copy();
        edit.accept(after);
        editorState.executeCommand(new ModifyComponentPropertyCommand<>(
            editorState, entity.getId(), sun, sun.copy(), after, sun::set, desc));
    }

    private void editAtmosphere(Entity entity, AtmosphereComponent atmo, Consumer<AtmosphereComponent> edit, String desc) {
        AtmosphereComponent after = atmo.copy();
        edit.accept(after);
        editorState.executeCommand(new ModifyComponentPropertyCommand<>(
            editorState, entity.getId(), atmo, atmo.copy(), after, atmo::set, desc));
    }

    private void editTone(Entity entity, ToneMappingComponent tone, Consumer<ToneMappingComponent> edit, String desc) {
        ToneMappingComponent after = tone.copy();
        edit.accept(after);
        editorState.executeCommand(new ModifyComponentPropertyCommand<>(
            editorState, entity.getId(), tone, tone.copy(), after, tone::set, desc));
    }

    private static String shadowResLabel(int res) {
        for (int i = 0; i < SHADOW_RES_VALUES.length; i++) {
            if (SHADOW_RES_VALUES[i] == res) {
                return SHADOW_RES_LABELS[i];
            }
        }
        return SHADOW_RES_LABELS[0];
    }

    private static int shadowResValue(String label) {
        for (int i = 0; i < SHADOW_RES_LABELS.length; i++) {
            if (SHADOW_RES_LABELS[i].equals(label)) {
                return SHADOW_RES_VALUES[i];
            }
        }
        return 0;
    }
}
