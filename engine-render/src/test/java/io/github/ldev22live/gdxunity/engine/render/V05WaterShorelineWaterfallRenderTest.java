package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.render.camera.PerspectiveCamera3D;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Persistent headless V05 tests for shoreline math, procedural water textures, shaders, waterfalls, and quality tiers. */
class V05WaterShorelineWaterfallRenderTest {

    @BeforeAll
    static void init() {
        GdxTestHelper.initNatives();
    }

    @Test
    void shouldSampleTerrainDepthRespectHolesAndFallbackCleanlyOutsideBounds() {
        Terrain terrain = new Terrain(17, 17, 100f); // spans [-800, +800]
        for (int iz = 0; iz < 17; iz++) {
            for (int ix = 0; ix < 17; ix++) {
                // Linear slope along X from -200 to +200
                terrain.setHeight(ix, iz, (ix - 8) * 25f);
            }
        }
        // Cut a hole at grid center (8, 8) -> world (0, 0)
        terrain.setHole(8, 8, true);

        List<WaterShorelineMath.TerrainSampleSource> sources =
            List.of(new WaterShorelineMath.TerrainSampleSource(terrain, new Matrix4()));
        Vector3 scratchA = new Vector3();
        Vector3 scratchB = new Vector3();

        // Water at Y = 0 over submerged terrain at X = -400 (terrain Y = -100) => depth = +100
        float subDepth = WaterShorelineMath.sampleDepth(-400f, 0f, 0f, 180f, sources, scratchA, scratchB);
        assertEquals(100f, subDepth, 1e-2f);

        // Dry hill at X = +400 (terrain Y = +100) => depth = -100
        float dryDepth = WaterShorelineMath.sampleDepth(400f, 0f, 0f, 180f, sources, scratchA, scratchB);
        assertEquals(-100f, dryDepth, 1e-2f);

        // Inside terrain hole at (0, 0) => deep open-water fallback (not 0 / no spurious shoreline foam)
        float holeDepth = WaterShorelineMath.sampleDepth(10f, 0f, 10f, 180f, sources, scratchA, scratchB);
        assertEquals(180f * WaterShorelineMath.OPEN_WATER_DEPTH_MULTIPLIER, holeDepth, 1e-2f);

        // Outside terrain bounds at X = 5000 => safe open-water fallback
        float outDepth = WaterShorelineMath.sampleDepth(5000f, 0f, 0f, 180f, sources, scratchA, scratchB);
        assertEquals(180f * WaterShorelineMath.OPEN_WATER_DEPTH_MULTIPLIER, outDepth, 1e-2f);
    }

    @Test
    void shouldBlendShallowToDeepColorFoamAndFresnelMonotonically() {
        Color shallow = new Color(0.3f, 0.85f, 0.80f, 1f);
        Color deep = new Color(0.04f, 0.18f, 0.34f, 1f);
        Color out = new Color();

        WaterShorelineMath.blendDepthColor(shallow, deep, 0f, 180f, out);
        assertEquals(shallow.r, out.r, 1e-4f);
        WaterShorelineMath.blendDepthColor(shallow, deep, 1000f, 180f, out);
        assertTrue(out.g < 0.25f && out.b < 0.40f, "deep water approaches deep colour");

        float shoreAlpha = WaterShorelineMath.shorelineAlpha(-10f, 0.8f, 180f);
        float midAlpha = WaterShorelineMath.shorelineAlpha(100f, 0.8f, 180f);
        assertEquals(0f, shoreAlpha, 1e-4f, "dry ground fades to 0 alpha");
        assertTrue(midAlpha > 0.4f && midAlpha <= 0.8f);

        float edgeFoam = WaterShorelineMath.shorelineFoam(8f, 1.0f, 180f, 0.8f);
        float deepFoam = WaterShorelineMath.shorelineFoam(300f, 1.0f, 180f, 0.8f);
        assertTrue(edgeFoam > 0.5f, "shoreline foam peaks at shallow edge");
        assertEquals(0f, deepFoam, 1e-4f, "shoreline foam drops to 0 in deep water");

        float topDownFresnel = WaterShorelineMath.fresnelSchlick(1.0f, 1.0f);
        float grazingFresnel = WaterShorelineMath.fresnelSchlick(0.05f, 1.0f);
        assertEquals(WaterShorelineMath.WATER_F0, topDownFresnel, 1e-4f);
        assertTrue(grazingFresnel > 0.7f, "grazing angles reflect strongly");
    }

    @Test
    void shouldGenerateDeterministicSeamlessProceduralWaterTextureBytes() {
        byte[] a = WaterProceduralTextures.generateRgbaBytes(64);
        byte[] b = WaterProceduralTextures.generateRgbaBytes(64);
        assertArrayEquals(a, b, "procedural water map must be 100% deterministic");
        assertEquals(64 * 64 * 4, a.length);
        // Periodic height wraps seamlessly at u=0 and u=1
        assertEquals(WaterProceduralTextures.rippleHeight(0f, 0.37f), WaterProceduralTextures.rippleHeight(1f, 0.37f), 1e-5f);
        assertEquals(WaterProceduralTextures.rippleHeight(0.42f, 0f), WaterProceduralTextures.rippleHeight(0.42f, 1f), 1e-5f);
    }

    @Test
    void shouldPatchRealPreExpandedGdxGltfShadersForWaterAndWaterfalls() throws IOException {
        String rawVs;
        String rawFs;
        String shadowsSrc;
        try (InputStream vs = getClass().getClassLoader().getResourceAsStream("net/mgsx/gltf/shaders/pbr/pbr.vs.glsl");
             InputStream fs = getClass().getClassLoader().getResourceAsStream("net/mgsx/gltf/shaders/pbr/pbr.fs.glsl");
             InputStream sh = getClass().getClassLoader().getResourceAsStream("net/mgsx/gltf/shaders/pbr/shadows.glsl")) {
            assertNotNull(vs);
            assertNotNull(fs);
            assertNotNull(sh);
            rawVs = new String(vs.readAllBytes(), StandardCharsets.UTF_8);
            rawFs = new String(fs.readAllBytes(), StandardCharsets.UTF_8);
            shadowsSrc = new String(sh.readAllBytes(), StandardCharsets.UTF_8);
        }
        // Pre-expand #include <shadows.glsl> exactly as gdx-gltf does at runtime
        String preExpandedFs = rawFs.replace("#include <shadows.glsl>", shadowsSrc);
        String envVs = EnvironmentShaderPatch.patchVertexShader(rawVs);
        String envFs = ToneMappingShader.apply(
            EnvironmentShaderPatch.patchFragmentShader(preExpandedFs), ToneMappingComponent.Operator.ACES_FILMIC);

        String waterVs = WaterPbrShader.patchVertexShader(envVs);
        String waterFs = WaterPbrShader.patchFragmentShader(envFs);
        assertTrue(waterVs.contains("attribute vec2 a_waterData;"));
        assertTrue(waterVs.contains("u_waterWave"));
        assertTrue(waterFs.contains("evaluateWaterSurface"));
        assertTrue(waterFs.contains("u_envHeightFog"), "water inherits V04 height fog");
        assertTrue(waterFs.contains("ACES filmic"), "water inherits ACES tone mapping");

        String wfVs = WaterfallPbrShader.patchVertexShader(envVs);
        String wfFs = WaterfallPbrShader.patchFragmentShader(envFs);
        assertTrue(wfVs.contains("attribute vec3 a_wfUv;"));
        assertTrue(wfFs.contains("evaluateWaterfall"));
        assertTrue(wfFs.contains("u_envHeightFog"), "waterfall inherits V04 height fog");
        assertTrue(wfFs.contains("ACES filmic"), "waterfall inherits ACES tone mapping");
    }

    @Test
    void shouldEnforceBoundedWaterfallGeometryAndQualityParticleLimits() {
        WaterfallComponent wf = new WaterfallComponent();
        wf.setDimensions(200f, 450f);
        wf.setMaxParticles(200);

        float[] curtain = new float[WaterfallMeshBuilder.curtainVertexCount() * WaterfallMeshBuilder.VERTEX_SIZE];
        WaterfallMeshBuilder.fillCurtain(wf, curtain);
        for (float v : curtain) {
            assertTrue(Float.isFinite(v));
        }
        float[] splash = new float[WaterfallMeshBuilder.baseSplashVertexCount() * WaterfallMeshBuilder.VERTEX_SIZE];
        WaterfallMeshBuilder.fillBaseSplash(wf, splash);
        for (float v : splash) {
            assertTrue(Float.isFinite(v));
        }

        assertEquals(0, WaterfallParticles.effectiveParticleCount(wf, RenderQuality3D.LOW));
        assertEquals(WaterfallParticles.MEDIUM_CAP, WaterfallParticles.effectiveParticleCount(wf, RenderQuality3D.MEDIUM));
        assertEquals(WaterfallParticles.HIGH_CAP, WaterfallParticles.effectiveParticleCount(wf, RenderQuality3D.HIGH));

        WaterfallParticles sim = new WaterfallParticles();
        sim.evaluate(wf, RenderQuality3D.MEDIUM, 1.0f);
        float y1 = sim.y(0);
        sim.evaluate(wf, RenderQuality3D.MEDIUM, 1.5f);
        float y2 = sim.y(0);
        assertNotEquals(y1, y2, "particle positions animate cleanly over time");
    }

    @Test
    void shouldCollectActiveWaterBodiesAndWaterfallsOnly() {
        Scene scene = new Scene("WaterCollection");
        scene.createEntity("W1").addComponent(new WaterBodyComponent());
        WaterBodyComponent offW = new WaterBodyComponent();
        offW.setEnabled(false);
        scene.createEntity("W2").addComponent(offW);
        scene.createEntity("WF1").addComponent(new WaterfallComponent());
        WaterfallComponent offWf = new WaterfallComponent();
        offWf.setEnabled(false);
        scene.createEntity("WF2").addComponent(offWf);

        assertEquals(1, SceneRenderer3D.collectWaterBodies(scene).size());
        assertEquals(1, SceneRenderer3D.collectWaterfalls(scene).size());
    }

    @Test
    void shouldKeepWaterAndWaterfallBlendingOpacityAtOneToPreventDoubleAlphaSquaring() throws IOException {
        // Regression test for V05 live GPU defect #1: gdx-gltf multiplies baseColor.a by BlendingAttribute.opacity (u_opacity),
        // so WaterBodyGpu, TerrainGpu, and WaterfallGpu must keep BlendingAttribute.opacity at 1.0f while shaders compute final alpha.
        String waterGpu = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/java/io/github/ldev22live/gdxunity/engine/render/WaterBodyGpu.java"));
        String terrainGpu = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/java/io/github/ldev22live/gdxunity/engine/render/TerrainGpu.java"));
        String wfGpu = java.nio.file.Files.readString(
            java.nio.file.Path.of("src/main/java/io/github/ldev22live/gdxunity/engine/render/WaterfallGpu.java"));

        assertTrue(waterGpu.contains("new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 1.0f)"));
        assertTrue(waterGpu.contains(".opacity = 1.0f;"));
        assertTrue(terrainGpu.contains("new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 1.0f)"));
        assertTrue(wfGpu.contains("new BlendingAttribute(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA, 1.0f)"));
    }

    @Test
    void shouldUpdateWaterShorelineDepthWhenTerrainIsEditedOrWaterElevationChanges() {
        Terrain terrain = new Terrain(17, 17, 100f);
        terrain.setHeight(8, 8, -80f); // center at world (0, -80, 0)
        List<WaterShorelineMath.TerrainSampleSource> sources =
            List.of(new WaterShorelineMath.TerrainSampleSource(terrain, new Matrix4()));

        float[] verts = new float[WaterSurfaceBuilder.vertexCount() * WaterSurfaceBuilder.V05_VERTEX_SIZE];
        int centerVertex = (WaterSurfaceBuilder.SEGMENTS / 2) * WaterSurfaceBuilder.VERTICES_PER_SIDE
            + (WaterSurfaceBuilder.SEGMENTS / 2);
        int depthOffset = centerVertex * WaterSurfaceBuilder.V05_VERTEX_SIZE + 6;

        // Water at Y = 20 => center depth = 20 - (-80) = 100
        WaterSurfaceBuilder.fillWithTerrainDepth(1600f, 1600f, 180f, new Matrix4().setToTranslation(0f, 20f, 0f), sources, verts);
        assertEquals(100f, verts[depthOffset], 1e-2f);

        // Raise water elevation to Y = 70 => center depth = 70 - (-80) = 150
        WaterSurfaceBuilder.fillWithTerrainDepth(1600f, 1600f, 180f, new Matrix4().setToTranslation(0f, 70f, 0f), sources, verts);
        assertEquals(150f, verts[depthOffset], 1e-2f);

        // Sculpt terrain up to Y = 110 (island rises above water) => center depth = 70 - 110 = -40 (dry)
        int beforeRev = terrain.getRevision();
        terrain.setHeight(8, 8, 110f);
        assertTrue(terrain.getRevision() > beforeRev, "terrain edit increments revision for GPU dirty detection");
        WaterSurfaceBuilder.fillWithTerrainDepth(1600f, 1600f, 180f, new Matrix4().setToTranslation(0f, 70f, 0f), sources, verts);
        assertEquals(-40f, verts[depthOffset], 1e-2f);
    }

    @Test
    void shouldDisposeRendererCleanlyAndIdempotentlyWithWaterAndWaterfalls() {
        PerspectiveCamera3D camera = new PerspectiveCamera3D();
        SceneRenderer3D renderer = new SceneRenderer3D(camera);
        Scene scene = new Scene("DisposeWater");
        scene.createEntity("Lake").addComponent(new WaterBodyComponent());
        scene.createEntity("Falls").addComponent(new WaterfallComponent());
        renderer.setActiveScene(scene);
        renderer.setQuality(RenderQuality3D.LOW);
        assertEquals(RenderQuality3D.LOW, renderer.getQuality());
        renderer.setQuality(RenderQuality3D.HIGH);
        assertEquals(RenderQuality3D.HIGH, renderer.getQuality());
        renderer.setWaterAnimationEnabled(false);
        assertFalse(renderer.isWaterAnimationEnabled());
        renderer.setWaterAnimationEnabled(true);
        assertTrue(renderer.isWaterAnimationEnabled());

        renderer.dispose();
        assertTrue(renderer.isDisposed());
        assertDoesNotThrow(renderer::dispose, "dispose must be idempotent");
    }
}
