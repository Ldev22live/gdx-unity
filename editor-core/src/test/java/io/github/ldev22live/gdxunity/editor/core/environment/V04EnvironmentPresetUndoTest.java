package io.github.ldev22live.gdxunity.editor.core.environment;

import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.EditorTestHelper;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.LightingPreset;
import io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.PointLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SkyLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SpotLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * V04 (TD-113): verifies undo/redo for scene-wide {@link LightingPreset} application, customization,
 * reset-to-preset, and local light creation commands in {@link EnvironmentPresets}.
 */
class V04EnvironmentPresetUndoTest {

    @BeforeAll
    static void init() {
        EditorTestHelper.initNatives();
    }

    @Test
    void shouldApplyCustomizeResetAndUndoRedoLightingPresetsInSingleSteps() {
        EditorState state = new EditorState();
        Scene scene = new Scene("PresetUndoScene");
        state.setActiveScene(scene);

        // 1. Applying Golden Hour on an empty scene creates Sun, Environment/SkyLight, Sky/Atmosphere, ToneMapping
        assertTrue(state.executeCommand(EnvironmentPresets.applyLightingPreset(state, LightingPreset.GOLDEN_HOUR)));
        Entity sunEntity = EnvironmentPresets.findDirectionalLightEntity(scene);
        Entity atmoEntity = EnvironmentPresets.findSkyEntity(scene);
        Entity skyEntity = EnvironmentPresets.findSkyLightEntity(scene);
        Entity toneEntity = EnvironmentPresets.findToneMappingEntity(scene);
        assertNotNull(sunEntity);
        assertNotNull(atmoEntity);
        assertNotNull(skyEntity);
        assertNotNull(toneEntity);
        assertEquals("GOLDEN_HOUR", atmoEntity.getComponent(AtmosphereComponent.class).getPresetId());
        assertEquals(LightingPreset.GOLDEN_HOUR.getSunIntensity(),
            sunEntity.getComponent(DirectionalLightComponent.class).getIntensity(), 1e-5f);

        // 2. Undo removes the created entities cleanly
        assertTrue(state.undo());
        assertNull(EnvironmentPresets.findDirectionalLightEntity(scene));
        assertNull(EnvironmentPresets.findSkyEntity(scene));

        // 3. Redo restores them
        assertTrue(state.redo());
        sunEntity = EnvironmentPresets.findDirectionalLightEntity(scene);
        atmoEntity = EnvironmentPresets.findSkyEntity(scene);
        assertNotNull(sunEntity);
        assertEquals("GOLDEN_HOUR", atmoEntity.getComponent(AtmosphereComponent.class).getPresetId());

        // 4. Customize sun intensity and exposure, then Reset to Preset in one undoable step
        DirectionalLightComponent sun = sunEntity.getComponent(DirectionalLightComponent.class);
        ToneMappingComponent tone = EnvironmentPresets.findToneMappingEntity(scene).getComponent(ToneMappingComponent.class);
        sun.setIntensity(2.75f);
        tone.setExposure(1.85f);

        assertTrue(state.executeCommand(EnvironmentPresets.resetLightingPreset(state)));
        assertEquals(LightingPreset.GOLDEN_HOUR.getSunIntensity(), sun.getIntensity(), 1e-5f);
        assertEquals(LightingPreset.GOLDEN_HOUR.getExposure(), tone.getExposure(), 1e-5f);

        // Undo reset restores customized values
        assertTrue(state.undo());
        assertEquals(2.75f, sun.getIntensity(), 1e-5f);
        assertEquals(1.85f, tone.getExposure(), 1e-5f);

        // 5. Switch to Night and back via undo
        assertTrue(state.executeCommand(EnvironmentPresets.applyLightingPreset(state, LightingPreset.NIGHT)));
        assertEquals("NIGHT", atmoEntity.getComponent(AtmosphereComponent.class).getPresetId());
        assertEquals(LightingPreset.NIGHT.getSunIntensity(), sun.getIntensity(), 1e-5f);
        assertTrue(state.undo());
        assertEquals("GOLDEN_HOUR", atmoEntity.getComponent(AtmosphereComponent.class).getPresetId());
    }

    @Test
    void shouldAddAndUndoLocalPointAndSpotLights() {
        EditorState state = new EditorState();
        Scene scene = new Scene("LocalLights");
        state.setActiveScene(scene);

        assertTrue(state.executeCommand(EnvironmentPresets.addPointLight(state, new Vector3(100f, 200f, 300f))));
        assertTrue(state.executeCommand(EnvironmentPresets.addSpotLight(state, new Vector3(-50f, 350f, 120f))));

        long pointCount = scene.getAllEntities().stream().filter(e -> e.getComponent(PointLightComponent.class) != null).count();
        long spotCount = scene.getAllEntities().stream().filter(e -> e.getComponent(SpotLightComponent.class) != null).count();
        assertEquals(1, pointCount);
        assertEquals(1, spotCount);

        assertTrue(state.undo());
        assertEquals(0, scene.getAllEntities().stream().filter(e -> e.getComponent(SpotLightComponent.class) != null).count());
        assertTrue(state.undo());
        assertEquals(0, scene.getAllEntities().stream().filter(e -> e.getComponent(PointLightComponent.class) != null).count());
    }
}
