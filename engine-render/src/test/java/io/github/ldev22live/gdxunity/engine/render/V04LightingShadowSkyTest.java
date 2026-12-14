package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.SpotLightsAttribute;
import com.badlogic.gdx.graphics.g3d.environment.SpotLight;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.render.camera.PerspectiveCamera3D;
import io.github.ldev22live.gdxunity.engine.render.components.MeshPrimitiveComponent;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.MeshPrimitiveComponentSerializer;
import io.github.ldev22live.gdxunity.engine.render.components.serialization.ModelComponentSerializer;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.LightingPreset;
import io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.PointLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SpotLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;
import io.github.ldev22live.gdxunity.engine.scene.serialization.ComponentSerializerRegistry;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * V04 (TD-113): headless rendering tests covering unified spotlight/point-light environment sync, quality-tiered
 * light/shadow/height-fog fallbacks, orthographic-centered {@link ShadowBounds}, {@link EnvironmentShaderPatch}
 * compatibility with {@link ToneMappingShader} and {@link TerrainPbrShader}, Time-of-Day driving the renderer,
 * and mesh/model shadow caster/receiver serialization.
 */
class V04LightingShadowSkyTest {
    private static String pbrVertexShader;
    private static String pbrFragmentShader;

    @BeforeAll
    static void init() throws IOException {
        GdxTestHelper.initNatives();
        GltfTestFiles.installStubs();
        try (InputStream vs = V04LightingShadowSkyTest.class.getClassLoader().getResourceAsStream("net/mgsx/gltf/shaders/pbr/pbr.vs.glsl");
             InputStream fs = V04LightingShadowSkyTest.class.getClassLoader().getResourceAsStream("net/mgsx/gltf/shaders/pbr/pbr.fs.glsl")) {
            assertNotNull(vs);
            assertNotNull(fs);
            pbrVertexShader = new String(vs.readAllBytes(), StandardCharsets.UTF_8);
            pbrFragmentShader = new String(fs.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @AfterAll
    static void tearDown() {
        GltfTestFiles.removeStubs();
    }

    @Test
    void shouldComposeEnvironmentShaderPatchWithToneMappingAndTerrainPbrShaderCleanly() {
        String envVs = EnvironmentShaderPatch.patchVertexShader(pbrVertexShader);
        String envFs = EnvironmentShaderPatch.patchFragmentShader(pbrFragmentShader);
        assertTrue(envVs.contains("u_envShadowParams"));
        assertTrue(envFs.contains("getEnvironmentShadow()"));
        assertTrue(envFs.contains("u_envHeightFog"));

        // Must compose cleanly with ACES & Reinhard ToneMappingShader AND V03 TerrainPbrShader
        String acesFs = ToneMappingShader.apply(envFs, ToneMappingComponent.Operator.ACES_FILMIC);
        String terrainVs = TerrainPbrShader.patchVertexShader(envVs);
        String terrainFs = TerrainPbrShader.patchFragmentShader(acesFs);
        assertTrue(terrainVs.contains("attribute vec4 a_splat0;"));
        assertTrue(terrainVs.contains("attribute vec2 a_splat1;"));
        assertTrue(terrainVs.contains("u_envShadowParams"));
        assertTrue(terrainFs.contains("evaluateTerrainPbr"));
        assertTrue(terrainFs.contains("getEnvironmentShadow()"));
        assertTrue(terrainFs.contains("u_envHeightFog"));
        assertTrue(terrainFs.contains("ACES filmic"));

        // Regression test (V04 live GPU fix): must also patch pre-expanded shaders where #include <shadows.glsl> is already resolved
        try (InputStream shadowsIn = V04LightingShadowSkyTest.class.getClassLoader()
            .getResourceAsStream("net/mgsx/gltf/shaders/pbr/shadows.glsl")) {
            assertNotNull(shadowsIn);
            String shadowsSrc = new String(shadowsIn.readAllBytes(), StandardCharsets.UTF_8);
            String preExpandedFs = pbrFragmentShader.replace("#include <shadows.glsl>", shadowsSrc);
            assertFalse(preExpandedFs.contains("#include <shadows.glsl>"), "runtime config pre-expands includes");
            String expFs = EnvironmentShaderPatch.patchFragmentShader(preExpandedFs);
            String expAces = ToneMappingShader.apply(expFs, ToneMappingComponent.Operator.ACES_FILMIC);
            String expTerrainFs = TerrainPbrShader.patchFragmentShader(expAces);
            assertTrue(expTerrainFs.contains("getEnvironmentShadow()"));
            assertTrue(expTerrainFs.contains("evaluateTerrainPbr"));
        } catch (IOException e) {
            fail(e);
        }
    }

    @Test
    void shouldUploadSpotLightsWithKhrConeAnglesAndRespectQualityTierLightCaps() {
        Scene scene = new Scene("SpotAndCaps");
        Entity spotEntity = scene.createEntity("Spot1");
        spotEntity.getTransform().setLocalPosition(100f, 300f, 200f);
        SpotLightComponent spot = new SpotLightComponent();
        spot.setDirection(0f, -1f, 0f);
        spot.setColor(new Color(1f, 0.8f, 0.6f, 1f));
        spot.setIntensity(3.0f);
        spot.setRange(900f);
        spot.setConeAngles(15f, 35f);
        spotEntity.addComponent(spot);

        // Add 5 point lights and 3 spotlights to test LOW vs MEDIUM vs HIGH caps
        for (int i = 0; i < 5; i++) {
            Entity p = scene.createEntity("P" + i);
            p.getTransform().setLocalPosition(i * 100f, 50f, 0f);
            p.addComponent(new PointLightComponent());
        }
        for (int i = 0; i < 2; i++) {
            Entity s = scene.createEntity("S" + i);
            s.getTransform().setLocalPosition(i * 200f, 200f, 0f);
            s.addComponent(new SpotLightComponent());
        }

        SceneRenderer3D renderer = headlessRenderer(scene);
        renderer.setQuality(RenderQuality3D.MEDIUM);
        renderer.updateEnvironmentLights();
        assertEquals(5, renderer.getActivePointLightCount());
        assertEquals(3, renderer.getActiveSpotLightCount());

        SpotLightsAttribute spotAttr = renderer.getEnvironment().get(SpotLightsAttribute.class, SpotLightsAttribute.Type);
        assertNotNull(spotAttr);
        assertEquals(3, spotAttr.lights.size);
        SpotLight uploaded = spotAttr.lights.get(0);
        assertEquals(100f, uploaded.position.x, 1e-4f);
        assertEquals(-1f, uploaded.direction.y, 1e-4f);
        // Verify KHR_lights_punctual angular attenuation coefficients
        float cosIn = (float) Math.cos(Math.toRadians(15.0));
        float cosOut = (float) Math.cos(Math.toRadians(35.0));
        float expectedScale = 1f / (cosIn - cosOut);
        float expectedOffset = -cosOut * expectedScale;
        assertEquals(expectedOffset, uploaded.cutoffAngle, 1e-4f);
        assertEquals(expectedScale, uploaded.exponent, 1e-4f);

        // LOW quality caps local lights to preserve integrated GPU performance
        renderer.setQuality(RenderQuality3D.LOW);
        renderer.updateEnvironmentLights();
        assertEquals(2, renderer.getActivePointLightCount());
        assertEquals(1, renderer.getActiveSpotLightCount());
        renderer.dispose();
    }

    @Test
    void shouldApplyShadowQualityHeightFogAndTimeOfDayInRendererEnvironment() {
        Scene scene = new Scene("EnvControls");
        DirectionalLightComponent sun = new DirectionalLightComponent();
        sun.setShadowDistance(4000f);
        sun.setShadowBias(0.002f);
        sun.setShadowNormalBias(1.5f);
        sun.setShadowMapResolution(2048);
        sun.setSoftShadows(true);
        scene.createEntity("Sun").addComponent(sun);

        AtmosphereComponent atmo = new AtmosphereComponent();
        LightingPreset.GOLDEN_HOUR.applyTo(null, null, atmo, null);
        atmo.setHeightFogEnabled(true);
        atmo.setHeightFogBase(120f);
        atmo.setHeightFogFalloff(0.0025f);
        scene.createEntity("Sky").addComponent(atmo);

        SceneRenderer3D renderer = headlessRenderer(scene);
        renderer.setQuality(RenderQuality3D.MEDIUM);
        renderer.updateEnvironmentLights();

        assertEquals(2048, renderer.getEffectiveShadowMapSize());
        assertEquals(4000f, renderer.getEffectiveShadowDistance(), 1e-3f);
        Environment env = renderer.getEnvironment();
        EnvironmentRenderAttribute envAttr = env.get(EnvironmentRenderAttribute.class, EnvironmentRenderAttribute.Type);
        assertNotNull(envAttr);
        assertEquals(EnvironmentRenderAttribute.SHADOW_MODE_PCF4, envAttr.shadowSoftMode, 1e-5f);
        assertTrue(envAttr.shadowNormalBiasWorld > 0f);
        assertTrue(envAttr.heightFogStrength > 0f);
        assertEquals(120f, envAttr.heightFogBase, 1e-4f);

        // HIGH uses 9-tap PCF
        renderer.setQuality(RenderQuality3D.HIGH);
        renderer.updateEnvironmentLights();
        envAttr = renderer.getEnvironment().get(EnvironmentRenderAttribute.class, EnvironmentRenderAttribute.Type);
        assertEquals(EnvironmentRenderAttribute.SHADOW_MODE_PCF9, envAttr.shadowSoftMode, 1e-5f);

        // LOW caps shadow map at 1024, scales shadow distance by 0.7, switches to hard shadow, disables height fog & terrain PBR
        renderer.setQuality(RenderQuality3D.LOW);
        renderer.updateEnvironmentLights();
        assertEquals(1024, renderer.getEffectiveShadowMapSize());
        assertEquals(2800f, renderer.getEffectiveShadowDistance(), 1e-2f);
        envAttr = renderer.getEnvironment().get(EnvironmentRenderAttribute.class, EnvironmentRenderAttribute.Type);
        assertEquals(EnvironmentRenderAttribute.SHADOW_MODE_HARD, envAttr.shadowSoftMode, 1e-5f);
        assertEquals(0f, envAttr.heightFogStrength, 1e-5f);
        assertFalse(renderer.isTerrainPbrActive());

        // Time-of-day drives effective sun direction & fog color cleanly
        renderer.setQuality(RenderQuality3D.MEDIUM);
        atmo.setTimeOfDayEnabled(true);
        atmo.setTimeOfDayHours(12.0f);
        renderer.updateEnvironmentLights();
        Vector3 noonDir = renderer.getEffectiveSunDirection();

        atmo.setTimeOfDayHours(17.5f);
        renderer.updateEnvironmentLights();
        Vector3 duskDir = renderer.getEffectiveSunDirection();
        assertTrue(duskDir.y > noonDir.y, "Sun should sit closer to horizon at 17:30 than at noon");
        ColorAttribute fogColor = renderer.getEnvironment().get(ColorAttribute.class, ColorAttribute.Fog);
        assertNotNull(fogColor);
        assertTrue(fogColor.color.r > fogColor.color.b, "Dusk fog should be warmer than blue");
        renderer.dispose();
    }

    @Test
    void shouldCenterOrthographicShadowBoundsOnFocusPointWithTexelSnapping() {
        Vector3 focus = new Vector3(1200f, 80f, -640f);
        Vector3 light = new Vector3(-0.4f, -0.85f, -0.35f).nor();
        ShadowBounds bounds = new ShadowBounds().fitCentered(focus, light, 3200f, 2048);
        float texel = 3200f / 2048f;
        assertTrue(bounds.getCenter().dst(focus) < texel * 1.5f,
            "Orthographic shadow center should stay on focus rather than projecting underground");
        float rightTexels = bounds.getCenter().dot(bounds.getRight()) / texel;
        float upTexels = bounds.getCenter().dot(bounds.getUp()) / texel;
        assertEquals(Math.round(rightTexels), rightTexels, 1e-2f);
        assertEquals(Math.round(upTexels), upTexels, 1e-2f);
    }

    @Test
    void shouldRoundTripMeshAndModelShadowFlagsWithoutBreakingDefaultJson() {
        ComponentSerializerRegistry registry = new ComponentSerializerRegistry();
        registry.register(new MeshPrimitiveComponentSerializer());
        registry.register(new ModelComponentSerializer());
        SceneSerializer serializer = new SceneSerializer(registry);

        Scene defaults = new Scene("Defaults");
        defaults.createEntity("Box").addComponent(new MeshPrimitiveComponent(MeshPrimitiveComponent.Shape.BOX));
        defaults.createEntity("Prop").addComponent(new ModelComponent("models/prop.glb"));
        String defaultJson = serializer.toJson(defaults);
        assertFalse(defaultJson.contains("castShadows"));
        assertFalse(defaultJson.contains("receiveShadows"));

        Scene custom = new Scene("CustomShadows");
        MeshPrimitiveComponent box = new MeshPrimitiveComponent(MeshPrimitiveComponent.Shape.BOX);
        box.setCastShadows(false);
        box.setReceiveShadows(false);
        custom.createEntity("NoShadowBox").addComponent(box);

        ModelComponent model = new ModelComponent("models/prop.glb");
        model.setCastShadows(false);
        model.setReceiveShadows(true);
        custom.createEntity("NoCastModel").addComponent(model);

        Scene restored = serializer.fromJson(serializer.toJson(custom));
        MeshPrimitiveComponent rBox = restored.findEntityByName("NoShadowBox").getComponent(MeshPrimitiveComponent.class);
        assertFalse(rBox.isCastShadows());
        assertFalse(rBox.isReceiveShadows());

        ModelComponent rModel = restored.findEntityByName("NoCastModel").getComponent(ModelComponent.class);
        assertFalse(rModel.isCastShadows());
        assertTrue(rModel.isReceiveShadows());
    }

    private static SceneRenderer3D headlessRenderer(Scene scene) {
        SceneRenderer3D renderer = new SceneRenderer3D(new PerspectiveCamera3D(60f, 800f, 600f, 0.1f, 10000f), scene) {
            @Override
            protected ModelBatch createModelBatch() {
                return null;
            }
        };
        renderer.initialize();
        return renderer;
    }
}
