package io.github.ldev22live.gdxunity.engine.scene.environment;

import com.badlogic.gdx.graphics.Color;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.serialization.WaterBodyComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.environment.serialization.WaterfallComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Persistent V05 tests for water bodies, presets, waterfalls, backward compatibility, and unknown-field preservation. */
class V05WaterAndWaterfallTest {

    private static SceneSerializer serializer() {
        ComponentSerializerRegistry reg = new ComponentSerializerRegistry();
        reg.register(new WaterBodyComponentSerializer());
        reg.register(new WaterfallComponentSerializer());
        return new SceneSerializer(reg);
    }

    @Test
    void shouldValidateWaterDefaultsAndProperties() {
        WaterBodyComponent w = new WaterBodyComponent();
        assertEquals(WaterBodyComponent.DEFAULT_SIZE, w.getWidth(), 1e-4f);
        assertEquals(WaterBodyComponent.DEFAULT_SIZE, w.getLength(), 1e-4f);
        assertEquals(WaterPreset.LAKE, WaterPreset.matching(w).orElseThrow());
        assertFalse(w.isPlanarReflection(), "planar reflections stay disabled by default");

        w.setFlowDirection(3f, 4f);
        assertEquals(0.6f, w.getFlowDirectionX(), 1e-5f);
        assertEquals(0.8f, w.getFlowDirectionZ(), 1e-5f);

        assertThrows(IllegalArgumentException.class, () -> w.setSize(0f, 100f));
        assertThrows(IllegalArgumentException.class, () -> w.setOpacity(1.2f));
        assertThrows(IllegalArgumentException.class, () -> w.setDepthTransitionDistance(0f));
        assertThrows(IllegalArgumentException.class, () -> w.setNormalStrength(-0.1f));
        assertThrows(IllegalArgumentException.class, () -> w.setFlowDirection(0f, 0f));
        assertThrows(IllegalArgumentException.class, () -> w.setFlowSpeed(-5f));
        assertThrows(IllegalArgumentException.class, () -> w.setFoamIntensity(3f));
        assertThrows(IllegalArgumentException.class, () -> w.setReflectionStrength(2f));
    }

    @Test
    void shouldProvideAllPrimaryAndStarterV05WaterPresetsAndDetectCustomization() {
        assertEquals(7, WaterPreset.primaryPresets().size());
        assertEquals(WaterPreset.LAKE, WaterPreset.find("Clear Lake").orElseThrow());
        assertEquals(WaterPreset.LAKE, WaterPreset.find("Lake").orElseThrow());
        assertEquals(WaterPreset.OCEAN, WaterPreset.find("Ocean").orElseThrow());
        assertEquals(WaterPreset.TROPICAL, WaterPreset.find("Tropical Shoreline").orElseThrow());
        assertEquals(WaterPreset.TROPICAL, WaterPreset.find("Tropical").orElseThrow());
        assertEquals(WaterPreset.RIVER, WaterPreset.find("River").orElseThrow());
        assertEquals(WaterPreset.MOUNTAIN_STREAM, WaterPreset.find("Mountain Stream").orElseThrow());
        assertEquals(WaterPreset.POND, WaterPreset.find("Pond").orElseThrow());
        assertEquals(WaterPreset.MURKY_POND, WaterPreset.find("Murky Pond").orElseThrow());

        for (WaterPreset preset : WaterPreset.values()) {
            WaterBodyComponent w = new WaterBodyComponent();
            w.setSize(1234f, 5678f);
            preset.applyTo(w);
            assertEquals(preset, WaterPreset.matching(w).orElseThrow(), preset.name());
            assertEquals(1234f, w.getWidth(), 1e-4f, "preset preserves size");
            assertEquals(preset.name(), w.getPresetId());
        }

        WaterBodyComponent customized = new WaterBodyComponent();
        WaterPreset.RIVER.applyTo(customized);
        customized.setFoamIntensity(1.75f);
        assertTrue(WaterPreset.matching(customized).isEmpty(), "customized water reports custom");
        assertEquals("RIVER", customized.getPresetId(), "recorded presetId remains available for Reset");
    }

    @Test
    void shouldValidateBoundedWaterfallDefaultsAndLimits() {
        WaterfallComponent wf = new WaterfallComponent();
        assertEquals(WaterfallComponent.DEFAULT_WIDTH, wf.getWidth(), 1e-4f);
        assertEquals(WaterfallComponent.DEFAULT_HEIGHT, wf.getHeight(), 1e-4f);
        assertTrue(wf.getMaxParticles() <= WaterfallComponent.MAX_PARTICLES_LIMIT);

        wf.setDimensions(300f, 620f);
        wf.setFlowDirection(0f, -2f);
        assertEquals(0f, wf.getFlowDirectionX(), 1e-5f);
        assertEquals(-1f, wf.getFlowDirectionZ(), 1e-5f);

        assertThrows(IllegalArgumentException.class, () -> wf.setDimensions(5f, 200f));
        assertThrows(IllegalArgumentException.class, () -> wf.setFlowSpeed(-1f));
        assertThrows(IllegalArgumentException.class, () -> wf.setMaxParticles(WaterfallComponent.MAX_PARTICLES_LIMIT + 1));
        assertThrows(IllegalArgumentException.class, () -> wf.setFoamIntensity(5f));
        assertThrows(IllegalArgumentException.class, () -> wf.setMistIntensity(-0.1f));
        assertThrows(IllegalArgumentException.class, () -> wf.setSplashIntensity(2.5f));
    }

    @Test
    void shouldRoundTripMultipleWaterBodiesWaterfallsLegacyJsonAndUnknownFutureFields() {
        Scene scene = new Scene("V05 RoundTrip");
        Entity lake = scene.createEntity("Lake");
        WaterBodyComponent lakeW = new WaterBodyComponent();
        WaterPreset.TROPICAL.applyTo(lakeW);
        lakeW.setSize(2200f, 1800f);
        lake.addComponent(lakeW);

        Entity stream = scene.createEntity("Stream");
        WaterBodyComponent streamW = new WaterBodyComponent();
        WaterPreset.MOUNTAIN_STREAM.applyTo(streamW);
        streamW.setSize(420f, 2800f);
        streamW.setFlowDirection(0.6f, 0.8f);
        stream.addComponent(streamW);

        Entity falls = scene.createEntity("Falls");
        WaterfallComponent wf = new WaterfallComponent();
        wf.setDimensions(260f, 540f);
        wf.setFlowSpeed(320f);
        wf.setFoamIntensity(1.1f);
        wf.setMistIntensity(0.85f);
        wf.setSplashIntensity(0.95f);
        wf.setMaxParticles(80);
        falls.addComponent(wf);

        SceneSerializer ser = serializer();
        String json = ser.toJson(scene);
        Scene restored = ser.fromJson(json);

        WaterBodyComponent rLake = restored.findEntityByName("Lake").getComponent(WaterBodyComponent.class);
        assertEquals(WaterPreset.TROPICAL, WaterPreset.matching(rLake).orElseThrow());
        assertEquals(2200f, rLake.getWidth(), 1e-3f);

        WaterBodyComponent rStream = restored.findEntityByName("Stream").getComponent(WaterBodyComponent.class);
        assertEquals(0.6f, rStream.getFlowDirectionX(), 1e-4f);
        assertEquals(260f, rStream.getFlowSpeed(), 1e-3f);

        WaterfallComponent rFalls = restored.findEntityByName("Falls").getComponent(WaterfallComponent.class);
        assertEquals(260f, rFalls.getWidth(), 1e-3f);
        assertEquals(540f, rFalls.getHeight(), 1e-3f);
        assertEquals(320f, rFalls.getFlowSpeed(), 1e-3f);
        assertEquals(80, rFalls.getMaxParticles());

        // Legacy pre-V05 WaterBodyComponent JSON (only pre-V05 keys) + unknown future field preservation
        String legacyWithFuture = """
            {
              "schemaVersion": 1,
              "name": "Legacy",
              "active": true,
              "entities": [
                {
                  "id": "00000000-0000-0000-0000-000000000099",
                  "name": "OldPond",
                  "active": true,
                  "parentId": null,
                  "transform": {
                    "position": {"x": 0, "y": 10, "z": 0},
                    "rotation": {"x": 0, "y": 0, "z": 0, "w": 1},
                    "scale": {"x": 1, "y": 1, "z": 1}
                  },
                  "components": [
                    {
                      "type": "WaterBodyComponent",
                      "enabled": true,
                      "data": {
                        "width": 1500,
                        "length": 1500,
                        "colorR": 0.1,
                        "colorG": 0.3,
                        "colorB": 0.4,
                        "opacity": 0.75,
                        "roughness": 0.15,
                        "waveHeight": 3,
                        "waveLength": 500,
                        "waveSpeed": 40,
                        "futureFoamShaderMode": "v9-spectral"
                      }
                    }
                  ]
                }
              ]
            }
            """;
        Scene loadedLegacy = ser.fromJson(legacyWithFuture);
        WaterBodyComponent oldW = loadedLegacy.findEntityByName("OldPond").getComponent(WaterBodyComponent.class);
        assertEquals(1500f, oldW.getWidth(), 1e-3f);
        assertEquals(0.75f, oldW.getOpacity(), 1e-4f);
        assertEquals(WaterBodyComponent.DEFAULT_DEPTH_TRANSITION, oldW.getDepthTransitionDistance(), 1e-3f);
        String reserialized = ser.toJson(loadedLegacy);
        assertTrue(reserialized.contains("futureFoamShaderMode"), "unknown future fields survive round-trip");
        assertTrue(reserialized.contains("v9-spectral"));
    }

    @Test
    void shouldDeserializeBabylonReserializedWaterAndWaterfallSceneLosslessly() {
        // Simulates a scene saved/re-serialized by engine-babylon returning to Java desktop (V05-G07)
        String babylonJson = """
            {
              "schemaVersion": 1,
              "name": "BabylonToJavaWater",
              "gameMode": "3d",
              "active": true,
              "entities": [
                {
                  "id": "00000000-0000-0000-0000-000000000511",
                  "name": "MurkyBasin",
                  "active": true,
                  "parentId": null,
                  "transform": {
                    "position": {"x": 250, "y": 65, "z": -120},
                    "rotation": {"x": 0, "y": 0.258819, "z": 0, "w": 0.9659258},
                    "scale": {"x": 1, "y": 1, "z": 1}
                  },
                  "components": [
                    {
                      "type": "WaterBodyComponent",
                      "enabled": true,
                      "data": {
                        "width": 1800,
                        "length": 1400,
                        "colorR": 0.14,
                        "colorG": 0.21,
                        "colorB": 0.13,
                        "opacity": 0.88,
                        "roughness": 0.28,
                        "waveHeight": 1.0,
                        "waveLength": 380,
                        "waveSpeed": 18,
                        "shallowR": 0.24,
                        "shallowG": 0.34,
                        "shallowB": 0.20,
                        "depthTransitionDistance": 95,
                        "normalStrength": 0.38,
                        "flowDirectionX": 1.0,
                        "flowDirectionZ": 0.0,
                        "flowSpeed": 10,
                        "foamIntensity": 0.22,
                        "reflectionStrength": 0.42,
                        "presetId": "MURKY_POND",
                        "webCustomTag": "babylon-verified"
                      }
                    }
                  ]
                },
                {
                  "id": "00000000-0000-0000-0000-000000000512",
                  "name": "CliffCascade",
                  "active": true,
                  "parentId": null,
                  "transform": {
                    "position": {"x": 0, "y": 65, "z": -600},
                    "rotation": {"x": 0, "y": 0, "z": 0, "w": 1},
                    "scale": {"x": 1, "y": 1, "z": 1}
                  },
                  "components": [
                    {
                      "type": "WaterfallComponent",
                      "enabled": true,
                      "data": {
                        "width": 220,
                        "height": 480,
                        "flowDirectionX": 0,
                        "flowDirectionZ": 1,
                        "flowSpeed": 290,
                        "colorR": 0.62,
                        "colorG": 0.84,
                        "colorB": 0.94,
                        "opacity": 0.85,
                        "foamIntensity": 0.9,
                        "mistIntensity": 0.75,
                        "splashIntensity": 0.85,
                        "maxParticles": 96
                      }
                    }
                  ]
                }
              ]
            }
            """;
        SceneSerializer ser = serializer();
        Scene restored = ser.fromJson(babylonJson);
        Entity pondEntity = restored.findEntityByName("MurkyBasin");
        assertNotNull(pondEntity);
        assertEquals(65f, pondEntity.getTransform().getLocalPosition().y, 1e-3f);
        WaterBodyComponent pond = pondEntity.getComponent(WaterBodyComponent.class);
        assertEquals(WaterPreset.MURKY_POND, WaterPreset.matching(pond).orElseThrow());
        assertEquals(1800f, pond.getWidth(), 1e-3f);
        assertEquals(1400f, pond.getLength(), 1e-3f);

        Entity fallsEntity = restored.findEntityByName("CliffCascade");
        assertNotNull(fallsEntity);
        WaterfallComponent falls = fallsEntity.getComponent(WaterfallComponent.class);
        assertEquals(220f, falls.getWidth(), 1e-3f);
        assertEquals(480f, falls.getHeight(), 1e-3f);
        assertEquals(290f, falls.getFlowSpeed(), 1e-3f);

        String roundTripped = ser.toJson(restored);
        assertTrue(roundTripped.contains("webCustomTag"));
        assertTrue(roundTripped.contains("babylon-verified"));
    }
}
