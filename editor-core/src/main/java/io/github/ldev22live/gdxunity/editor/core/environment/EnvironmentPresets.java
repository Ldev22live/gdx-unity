package io.github.ldev22live.gdxunity.editor.core.environment;

import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.command.CreateEntityCommand;
import io.github.ldev22live.gdxunity.editor.core.command.EditorCommand;
import io.github.ldev22live.gdxunity.editor.core.command.ModifyComponentPropertyCommand;
import io.github.ldev22live.gdxunity.engine.scene.Component;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmospherePreset;
import io.github.ldev22live.gdxunity.engine.scene.environment.LightingPreset;
import io.github.ldev22live.gdxunity.engine.scene.environment.PostProcessPreset;
import io.github.ldev22live.gdxunity.engine.scene.environment.PostProcessVolumeComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterPreset;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.PointLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SkyLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SpotLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Applying sky, water and post-processing presets as undoable steps (roadmap M3.9, TD-090; M6.2, TD-091). The Details panel, the
 * level palette and the {@code environment_preset} agent tool all go through here, so each is one undo step that restores every
 * setting.
 */
public final class EnvironmentPresets {
    /** Name of the entity made for a scene's first Sky and Weather. */
    public static final String SKY_ENTITY_NAME = "Sky and Weather";
    /** Name of an entity made for a new water body. */
    public static final String WATER_ENTITY_NAME = "Water";
    /** Name of an entity made for a new bounded waterfall (V05-006). */
    public static final String WATERFALL_ENTITY_NAME = "Waterfall";
    /** Name of the entity made for a scene's first global Post Process Volume (roadmap M6.2). */
    public static final String POST_PROCESS_ENTITY_NAME = "Post Process Volume";
    /** Name of the entity made for a scene's primary directional sunlight when absent (V04). */
    public static final String SUN_ENTITY_NAME = "Sun Light";
    /** Name of the entity made for a scene's sky light / tone mapping when absent (V04). */
    public static final String ENVIRONMENT_ENTITY_NAME = "Environment Lighting";
    /** Name of a newly placed point light entity (V04). */
    public static final String POINT_LIGHT_ENTITY_NAME = "Point Light";
    /** Name of a newly placed spotlight entity (V04). */
    public static final String SPOT_LIGHT_ENTITY_NAME = "Spot Light";

    private EnvironmentPresets() {}

    /** The entity holding {@code scene}'s Sky and Weather (the first enabled one, else the first), or null. */
    public static Entity findSkyEntity(Scene scene) {
        if (scene == null) {
            return null;
        }
        Entity disabled = null;
        for (Entity entity : scene.getAllEntities()) {
            AtmosphereComponent sky = entity.getComponent(AtmosphereComponent.class);
            if (sky != null) {
                if (sky.isEnabled() && entity.isActiveInHierarchy()) {
                    return entity;
                }
                if (disabled == null) {
                    disabled = entity;
                }
            }
        }
        return disabled;
    }

    /** Which preset the scene's sky holds, its display name, "Custom", or "None" when the scene has no Sky and Weather. */
    public static String describeSky(Scene scene) {
        Entity entity = findSkyEntity(scene);
        if (entity == null) {
            return "None";
        }
        return AtmospherePreset.matching(entity.getComponent(AtmosphereComponent.class))
            .map(AtmospherePreset::getDisplayName).orElse("Custom");
    }

    /**
     * One undo step that gives the active scene the {@code preset} sky: the existing Sky and Weather takes every setting
     * (and is enabled), or, when the scene has none, a "Sky and Weather" entity is made with it.
     *
     * @throws IllegalStateException if there is no active scene
     */
    public static EditorCommand applySky(EditorState editorState, AtmospherePreset preset) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(preset, "preset cannot be null");
        Scene scene = editorState.getActiveScene();
        if (scene == null) {
            throw new IllegalStateException("No scene is open");
        }
        Entity entity = findSkyEntity(scene);
        if (entity == null) {
            AtmosphereComponent sky = new AtmosphereComponent();
            preset.applyTo(sky);
            return new CreateEntityCommand(editorState, SKY_ENTITY_NAME, new Vector3(), List.<Component>of(sky));
        }
        AtmosphereComponent sky = entity.getComponent(AtmosphereComponent.class);
        AtmosphereComponent after = sky.copy();
        preset.applyTo(after);
        after.setEnabled(true);
        return new ModifyComponentPropertyCommand<AtmosphereComponent, AtmosphereComponent>(editorState, entity.getId(), sky,
            sky.copy(), after, sky::set, "Sky: " + preset.getDisplayName());
    }

    /** One undo step that gives {@code water} on {@code entity} the look of {@code preset}; its size is kept. */
    public static EditorCommand applyWater(EditorState editorState, Entity entity, WaterPreset preset) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(entity, "entity cannot be null");
        Objects.requireNonNull(preset, "preset cannot be null");
        WaterBodyComponent water = entity.getComponent(WaterBodyComponent.class);
        if (water == null) {
            throw new IllegalArgumentException(entity.getName() + " has no Water Body");
        }
        WaterBodyComponent after = water.copy();
        preset.applyTo(after);
        return new ModifyComponentPropertyCommand<WaterBodyComponent, WaterBodyComponent>(editorState, entity.getId(), water,
            water.copy(), after, water::set, "Water: " + preset.getDisplayName());
    }

    /** One undo step that makes a "Water" entity at {@code position} with a water body of {@code preset}'s look. */
    public static EditorCommand addWater(EditorState editorState, Vector3 position, WaterPreset preset) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(position, "position cannot be null");
        Objects.requireNonNull(preset, "preset cannot be null");
        WaterBodyComponent water = new WaterBodyComponent();
        preset.applyTo(water);
        return new CreateEntityCommand(editorState, WATER_ENTITY_NAME, position, List.<Component>of(water));
    }

    /**
     * One undo step resetting {@code entity}'s {@link WaterBodyComponent} back to its recorded {@link WaterPreset}
     * (or {@link WaterPreset#LAKE} when none was recorded), keeping its size and transform intact (V05-005).
     */
    public static EditorCommand resetWaterPreset(EditorState editorState, Entity entity) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(entity, "entity cannot be null");
        WaterBodyComponent water = entity.getComponent(WaterBodyComponent.class);
        if (water == null) {
            throw new IllegalArgumentException(entity.getName() + " has no Water Body");
        }
        WaterPreset target = WaterPreset.find(water.getPresetId()).orElse(WaterPreset.LAKE);
        WaterBodyComponent after = water.copy();
        target.applyTo(after);
        return new ModifyComponentPropertyCommand<WaterBodyComponent, WaterBodyComponent>(editorState, entity.getId(), water,
            water.copy(), after, water::set, "Reset Water: " + target.getDisplayName());
    }

    /** One undo step creating a bounded visual-only {@link WaterfallComponent} entity at {@code position} (V05-006). */
    public static EditorCommand addWaterfall(EditorState editorState, Vector3 position) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(position, "position cannot be null");
        return new CreateEntityCommand(editorState, WATERFALL_ENTITY_NAME, position, List.<Component>of(new WaterfallComponent()));
    }

    /** Returns all entities in {@code scene} carrying a {@link WaterBodyComponent}. */
    public static List<Entity> findWaterEntities(Scene scene) {
        if (scene == null) {
            return List.of();
        }
        List<Entity> result = new java.util.ArrayList<>();
        for (Entity entity : scene.getAllEntities()) {
            if (entity.getComponent(WaterBodyComponent.class) != null) {
                result.add(entity);
            }
        }
        return result;
    }

    /** Returns all entities in {@code scene} carrying a {@link WaterfallComponent}. */
    public static List<Entity> findWaterfallEntities(Scene scene) {
        if (scene == null) {
            return List.of();
        }
        List<Entity> result = new java.util.ArrayList<>();
        for (Entity entity : scene.getAllEntities()) {
            if (entity.getComponent(WaterfallComponent.class) != null) {
                result.add(entity);
            }
        }
        return result;
    }

    /** The entity holding {@code scene}'s global Post Process Volume (the first enabled one, else the first), or null. */
    public static Entity findGlobalPostProcessEntity(Scene scene) {
        if (scene == null) {
            return null;
        }
        Entity disabled = null;
        for (Entity entity : scene.getAllEntities()) {
            PostProcessVolumeComponent volume = entity.getComponent(PostProcessVolumeComponent.class);
            if (volume != null && volume.isGlobal()) {
                if (volume.isEnabled() && entity.isActiveInHierarchy()) {
                    return entity;
                }
                if (disabled == null) {
                    disabled = entity;
                }
            }
        }
        return disabled;
    }

    /** Which preset the scene's global Post Process Volume holds, its display name, "Custom", or "None" when there is none. */
    public static String describePostProcess(Scene scene) {
        Entity entity = findGlobalPostProcessEntity(scene);
        if (entity == null) {
            return "None";
        }
        return PostProcessPreset.matching(entity.getComponent(PostProcessVolumeComponent.class))
            .map(PostProcessPreset::getDisplayName).orElse("Custom");
    }

    /**
     * One undo step that gives the whole active scene the {@code preset} look: the global Post Process Volume takes the preset's
     * effects (and is enabled), or, when the scene has none, a "Post Process Volume" entity is made with it.
     *
     * @throws IllegalStateException if there is no active scene
     */
    public static EditorCommand applyScenePostProcess(EditorState editorState, PostProcessPreset preset) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(preset, "preset cannot be null");
        Scene scene = editorState.getActiveScene();
        if (scene == null) {
            throw new IllegalStateException("No scene is open");
        }
        Entity entity = findGlobalPostProcessEntity(scene);
        if (entity == null) {
            PostProcessVolumeComponent volume = new PostProcessVolumeComponent();
            preset.applyTo(volume);
            return new CreateEntityCommand(editorState, POST_PROCESS_ENTITY_NAME, new Vector3(), List.<Component>of(volume));
        }
        return applyPostProcess(editorState, entity, preset, true);
    }

    /** One undo step that gives the Post Process Volume on {@code entity} the effects of {@code preset}; its place and reach stay. */
    public static EditorCommand applyPostProcess(EditorState editorState, Entity entity, PostProcessPreset preset) {
        return applyPostProcess(editorState, entity, preset, false);
    }

    private static EditorCommand applyPostProcess(EditorState editorState, Entity entity, PostProcessPreset preset, boolean enable) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(entity, "entity cannot be null");
        Objects.requireNonNull(preset, "preset cannot be null");
        PostProcessVolumeComponent volume = entity.getComponent(PostProcessVolumeComponent.class);
        if (volume == null) {
            throw new IllegalArgumentException(entity.getName() + " has no Post Process Volume");
        }
        PostProcessVolumeComponent after = volume.copy();
        preset.applyTo(after);
        if (enable) {
            after.setEnabled(true);
        }
        return new ModifyComponentPropertyCommand<PostProcessVolumeComponent, PostProcessVolumeComponent>(editorState, entity.getId(),
            volume, volume.copy(), after, volume::set, "Post Process: " + preset.getDisplayName());
    }

    /** First active/enabled entity carrying a {@link DirectionalLightComponent} (or first carrying one), or null. */
    public static Entity findDirectionalLightEntity(Scene scene) {
        return findFirstWithComponent(scene, DirectionalLightComponent.class);
    }

    /** First active/enabled entity carrying a {@link SkyLightComponent} (or first carrying one), or null. */
    public static Entity findSkyLightEntity(Scene scene) {
        return findFirstWithComponent(scene, SkyLightComponent.class);
    }

    /** First active/enabled entity carrying a {@link ToneMappingComponent} (or first carrying one), or null. */
    public static Entity findToneMappingEntity(Scene scene) {
        return findFirstWithComponent(scene, ToneMappingComponent.class);
    }

    private static <T extends Component> Entity findFirstWithComponent(Scene scene, Class<T> type) {
        if (scene == null) {
            return null;
        }
        Entity fallback = null;
        for (Entity entity : scene.getAllEntities()) {
            T comp = entity.getComponent(type);
            if (comp != null) {
                if (comp.isEnabled() && entity.isActiveInHierarchy()) {
                    return entity;
                }
                if (fallback == null) {
                    fallback = entity;
                }
            }
        }
        return fallback;
    }

    /** Currently recorded V04 {@link LightingPreset} on the scene's atmosphere, if any. */
    public static Optional<LightingPreset> findActiveLightingPreset(Scene scene) {
        Entity skyEntity = findSkyEntity(scene);
        if (skyEntity == null) {
            return Optional.empty();
        }
        AtmosphereComponent atmo = skyEntity.getComponent(AtmosphereComponent.class);
        return atmo == null ? Optional.empty() : LightingPreset.find(atmo.getPresetId());
    }

    /**
     * Single undoable command applying a V04 {@link LightingPreset} cohesively to the scene's directional light,
     * sky IBL light, procedural sky/fog atmosphere, and tone mapping (creating missing environment entities cleanly
     * and removing them again on undo).
     */
    public static EditorCommand applyLightingPreset(EditorState editorState, LightingPreset preset) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(preset, "preset cannot be null");
        if (editorState.getActiveScene() == null) {
            throw new IllegalStateException("No scene is open");
        }
        return new ApplyLightingPresetCommand(editorState, preset);
    }

    /**
     * Single undoable command resetting the scene's environment back to its last applied {@link LightingPreset}
     * (or {@link LightingPreset#CLEAR_DAY} when no preset was previously recorded).
     */
    public static EditorCommand resetLightingPreset(EditorState editorState) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Scene scene = editorState.getActiveScene();
        if (scene == null) {
            throw new IllegalStateException("No scene is open");
        }
        LightingPreset target = findActiveLightingPreset(scene).orElse(LightingPreset.CLEAR_DAY);
        return new ApplyLightingPresetCommand(editorState, target, "Reset Environment: " + target.getDisplayName());
    }

    /** Single undoable command creating a new Point Light entity at {@code position}. */
    public static EditorCommand addPointLight(EditorState editorState, Vector3 position) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(position, "position cannot be null");
        PointLightComponent light = new PointLightComponent();
        light.setRange(600f);
        light.setIntensity(2.0f);
        return new CreateEntityCommand(editorState, POINT_LIGHT_ENTITY_NAME, new Vector3(position), List.of(light));
    }

    /** Single undoable command creating a new Spot Light entity at {@code position}. */
    public static EditorCommand addSpotLight(EditorState editorState, Vector3 position) {
        Objects.requireNonNull(editorState, "editorState cannot be null");
        Objects.requireNonNull(position, "position cannot be null");
        SpotLightComponent light = new SpotLightComponent();
        return new CreateEntityCommand(editorState, SPOT_LIGHT_ENTITY_NAME, new Vector3(position), List.of(light));
    }

    /**
     * Ensures a scene has directional light, sky light, atmosphere, and tone mapping components and applies
     * {@code preset} directly (useful for runtime/headless smoke preview without an editor history).
     */
    public static void applyLightingPresetToScene(Scene scene, LightingPreset preset) {
        Objects.requireNonNull(scene, "scene cannot be null");
        Objects.requireNonNull(preset, "preset cannot be null");
        Entity sunEntity = findDirectionalLightEntity(scene);
        DirectionalLightComponent sun = sunEntity != null ? sunEntity.getComponent(DirectionalLightComponent.class) : null;
        if (sun == null) {
            sun = new DirectionalLightComponent();
            scene.createEntity(SUN_ENTITY_NAME).addComponent(sun);
        }
        Entity skyEntity = findSkyLightEntity(scene);
        SkyLightComponent sky = skyEntity != null ? skyEntity.getComponent(SkyLightComponent.class) : null;
        if (sky == null) {
            sky = new SkyLightComponent();
            scene.createEntity(ENVIRONMENT_ENTITY_NAME).addComponent(sky);
        }
        Entity atmoEntity = findSkyEntity(scene);
        AtmosphereComponent atmo = atmoEntity != null ? atmoEntity.getComponent(AtmosphereComponent.class) : null;
        if (atmo == null) {
            atmo = new AtmosphereComponent();
            scene.createEntity(SKY_ENTITY_NAME).addComponent(atmo);
        }
        Entity toneEntity = findToneMappingEntity(scene);
        ToneMappingComponent tone = toneEntity != null ? toneEntity.getComponent(ToneMappingComponent.class) : null;
        if (tone == null) {
            tone = new ToneMappingComponent();
            Entity host = findSkyLightEntity(scene);
            if (host != null) {
                host.addComponent(tone);
            } else {
                scene.createEntity(ENVIRONMENT_ENTITY_NAME).addComponent(tone);
            }
        }
        preset.applyTo(sun, sky, atmo, tone);
    }

    /** Reversible single-step command applying a {@link LightingPreset} across all four environment components. */
    private static final class ApplyLightingPresetCommand implements EditorCommand {
        private final EditorState editorState;
        private final LightingPreset preset;
        private final String description;

        private Entity sunEntity;
        private boolean createdSunEntity;
        private DirectionalLightComponent sunComp;
        private DirectionalLightComponent sunBefore;

        private Entity skyEntity;
        private boolean createdSkyEntity;
        private SkyLightComponent skyComp;
        private SkyLightComponent skyBefore;

        private Entity atmoEntity;
        private boolean createdAtmoEntity;
        private AtmosphereComponent atmoComp;
        private AtmosphereComponent atmoBefore;

        private Entity toneEntity;
        private boolean createdToneEntity;
        private boolean addedToneToExisting;
        private ToneMappingComponent toneComp;
        private ToneMappingComponent toneBefore;

        private boolean captured;

        ApplyLightingPresetCommand(EditorState editorState, LightingPreset preset) {
            this(editorState, preset, "Environment Preset: " + preset.getDisplayName());
        }

        ApplyLightingPresetCommand(EditorState editorState, LightingPreset preset, String description) {
            this.editorState = editorState;
            this.preset = preset;
            this.description = description;
        }

        @Override
        public boolean execute() {
            Scene scene = editorState.getActiveScene();
            if (scene == null) {
                return false;
            }
            if (!captured) {
                sunEntity = findDirectionalLightEntity(scene);
                if (sunEntity != null) {
                    sunComp = sunEntity.getComponent(DirectionalLightComponent.class);
                    sunBefore = sunComp.copy();
                } else {
                    sunEntity = scene.createEntity(SUN_ENTITY_NAME);
                    sunComp = sunEntity.addComponent(new DirectionalLightComponent());
                    createdSunEntity = true;
                }

                skyEntity = findSkyLightEntity(scene);
                if (skyEntity != null) {
                    skyComp = skyEntity.getComponent(SkyLightComponent.class);
                    skyBefore = skyComp.copy();
                } else {
                    skyEntity = scene.createEntity(ENVIRONMENT_ENTITY_NAME);
                    skyComp = skyEntity.addComponent(new SkyLightComponent());
                    createdSkyEntity = true;
                }

                atmoEntity = findSkyEntity(scene);
                if (atmoEntity != null) {
                    atmoComp = atmoEntity.getComponent(AtmosphereComponent.class);
                    atmoBefore = atmoComp.copy();
                } else {
                    atmoEntity = scene.createEntity(SKY_ENTITY_NAME);
                    atmoComp = atmoEntity.addComponent(new AtmosphereComponent());
                    createdAtmoEntity = true;
                }

                toneEntity = findToneMappingEntity(scene);
                if (toneEntity != null) {
                    toneComp = toneEntity.getComponent(ToneMappingComponent.class);
                    toneBefore = toneComp.copy();
                } else if (skyEntity != null) {
                    toneEntity = skyEntity;
                    toneComp = toneEntity.addComponent(new ToneMappingComponent());
                    addedToneToExisting = !createdSkyEntity;
                } else {
                    toneEntity = scene.createEntity(ENVIRONMENT_ENTITY_NAME);
                    toneComp = toneEntity.addComponent(new ToneMappingComponent());
                    createdToneEntity = true;
                }
                captured = true;
            } else {
                // Re-attach created entities and their components on redo (Scene.removeEntity detaches components)
                if (createdSunEntity && scene.findEntityById(sunEntity.getId()) == null) {
                    scene.addEntity(sunEntity);
                    if (sunEntity.getComponent(DirectionalLightComponent.class) == null) {
                        sunEntity.addComponent(sunComp);
                    }
                }
                if (createdSkyEntity && scene.findEntityById(skyEntity.getId()) == null) {
                    scene.addEntity(skyEntity);
                    if (skyEntity.getComponent(SkyLightComponent.class) == null) {
                        skyEntity.addComponent(skyComp);
                    }
                }
                if (createdAtmoEntity && scene.findEntityById(atmoEntity.getId()) == null) {
                    scene.addEntity(atmoEntity);
                    if (atmoEntity.getComponent(AtmosphereComponent.class) == null) {
                        atmoEntity.addComponent(atmoComp);
                    }
                }
                if (createdToneEntity && scene.findEntityById(toneEntity.getId()) == null) {
                    scene.addEntity(toneEntity);
                    if (toneEntity.getComponent(ToneMappingComponent.class) == null) {
                        toneEntity.addComponent(toneComp);
                    }
                } else if (toneEntity != null && toneEntity.getComponent(ToneMappingComponent.class) == null) {
                    toneEntity.addComponent(toneComp);
                }
            }

            preset.applyTo(sunComp, skyComp, atmoComp, toneComp);
            editorState.notifyHierarchyModified();
            return true;
        }

        @Override
        public boolean undo() {
            Scene scene = editorState.getActiveScene();
            if (scene == null || !captured) {
                return false;
            }
            if (createdToneEntity) {
                scene.removeEntity(toneEntity);
            } else if (addedToneToExisting) {
                toneEntity.removeComponent(toneComp);
            } else if (toneBefore != null) {
                toneComp.set(toneBefore);
            }

            if (createdAtmoEntity) {
                scene.removeEntity(atmoEntity);
            } else if (atmoBefore != null) {
                atmoComp.set(atmoBefore);
            }

            if (createdSkyEntity) {
                scene.removeEntity(skyEntity);
            } else if (skyBefore != null) {
                skyComp.set(skyBefore);
            }

            if (createdSunEntity) {
                scene.removeEntity(sunEntity);
            } else if (sunBefore != null) {
                sunComp.set(sunBefore);
            }

            editorState.notifyHierarchyModified();
            return true;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }
}
