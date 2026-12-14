package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import io.github.ldev22live.gdxunity.engine.scene.lighting.ToneMappingComponent;
import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V03 (TD-113): headless verification of six-layer splat normalization, slope/elevation blending, world-space tiling,
 * padded atlas UVs, chunk-boundary and skirt splat continuity, procedural PBR texture determinism & seamlessness,
 * {@link TerrainPbrShader} patching against real {@code gdx-gltf} shaders, and {@link RenderQuality3D} fallback.
 */
class TerrainPbrSplattingTest {
    private static String pbrVertexShader;
    private static String pbrFragmentShader;

    @BeforeAll
    static void init() throws IOException {
        GdxTestHelper.initNatives();
        GltfTestFiles.installStubs();
        try (InputStream vs = TerrainPbrSplattingTest.class.getClassLoader().getResourceAsStream("net/mgsx/gltf/shaders/pbr/pbr.vs.glsl");
             InputStream fs = TerrainPbrSplattingTest.class.getClassLoader().getResourceAsStream("net/mgsx/gltf/shaders/pbr/pbr.fs.glsl")) {
            assertNotNull(vs, "gdx-gltf pbr.vs.glsl must be on classpath");
            assertNotNull(fs, "gdx-gltf pbr.fs.glsl must be on classpath");
            pbrVertexShader = new String(vs.readAllBytes(), StandardCharsets.UTF_8);
            pbrFragmentShader = new String(fs.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @AfterAll
    static void tearDown() {
        GltfTestFiles.removeStubs();
    }

    @Test
    void shouldNormalizeSixLayerWeightsAcrossAutoSlopeElevationAndOverlappingPaintLayers() {
        Terrain terrain = new Terrain(9, 9, 10f);
        float[] weights = new float[TerrainSplatMath.LAYER_COUNT];

        // 1. Flat AUTO ground at low elevation -> 100% Grass
        TerrainSplatMath.resolveWeights(terrain, 4, 4, 1.0f, 0.2f, weights);
        assertSumIsOne(weights);
        assertEquals(1f, weights[Surface.GRASS.layer()], 1e-5f);

        // 2. Steep AUTO cliff -> 100% Rock
        TerrainSplatMath.resolveWeights(terrain, 4, 4, 0.5f, 0.3f, weights);
        assertSumIsOne(weights);
        assertEquals(1f, weights[Surface.ROCK.layer()], 1e-5f);

        // 3. Flat AUTO summit -> 100% Snow
        TerrainSplatMath.resolveWeights(terrain, 4, 4, 1.0f, 1.0f, weights);
        assertSumIsOne(weights);
        assertEquals(1f, weights[Surface.SNOW.layer()], 1e-5f);

        // 4. Overlapping soft painted layers (Dirt + Gravel + base Grass) normalize cleanly
        terrain.fillSurface(Surface.GRASS);
        terrain.setLayerWeight(4, 4, Surface.DIRT, 102);   // 40%
        terrain.setLayerWeight(4, 4, Surface.GRAVEL, 51);  // 20%
        TerrainSplatMath.resolveWeights(terrain, 4, 4, 1.0f, 0.2f, weights);
        assertSumIsOne(weights);
        assertEquals(102f / 255f, weights[Surface.DIRT.layer()], 1e-4f);
        assertEquals(51f / 255f, weights[Surface.GRAVEL.layer()], 1e-4f);
        assertEquals(102f / 255f, weights[Surface.GRASS.layer()], 1e-4f);

        // 5. Steep Sand retains 50% Sand + 50% Rock (matching rockShare(SAND) = 0.5)
        terrain.fillSurface(Surface.SAND);
        terrain.setLayerWeight(4, 4, Surface.DIRT, 0);
        terrain.setLayerWeight(4, 4, Surface.GRAVEL, 0);
        TerrainSplatMath.resolveWeights(terrain, 4, 4, 0.3f, 0.2f, weights);
        assertSumIsOne(weights);
        assertEquals(0.5f, weights[Surface.SAND.layer()], 1e-4f);
        assertEquals(0.5f, weights[Surface.ROCK.layer()], 1e-4f);

        // 6. Top-3 layer selection for MEDIUM quality re-normalizes dominant layers and skips negligible weights
        float[] six = {0.45f, 0.25f, 0.18f, 0.08f, 0.039f, 0.001f};
        int[] indices = new int[3];
        float[] selected = new float[3];
        int count = TerrainSplatMath.selectTopLayers(six, 3, 0.01f, indices, selected);
        assertEquals(3, count);
        assertEquals(0, indices[0]);
        assertEquals(1, indices[1]);
        assertEquals(2, indices[2]);
        assertEquals(1f, selected[0] + selected[1] + selected[2], 1e-5f);
    }

    @Test
    void shouldKeepSplatWeightsIdenticalAcrossChunkBoundariesAndSkirts() {
        Terrain terrain = new Terrain(Terrain.CHUNK_CELLS * 2 + 1, Terrain.CHUNK_CELLS + 1, 10f);
        terrain.fillSurface(Surface.GRASS);
        terrain.setHeight(Terrain.CHUNK_CELLS, 4, 45f);
        terrain.setLayerWeight(Terrain.CHUNK_CELLS, 4, Surface.DIRT, 160);
        terrain.setLayerWeight(Terrain.CHUNK_CELLS, 4, Surface.GRAVEL, 60);

        int countX = TerrainMeshBuilder.vertexCountX(terrain, 0);
        int countZ = TerrainMeshBuilder.vertexCountZ(terrain, 0);
        float[] leftChunk = new float[TerrainMeshBuilder.vertexCount(countX, countZ) * TerrainMeshBuilder.FLOATS_PER_VERTEX];
        float[] rightChunk = new float[TerrainMeshBuilder.vertexCount(countX, countZ) * TerrainMeshBuilder.FLOATS_PER_VERTEX];

        TerrainMeshBuilder builder = new TerrainMeshBuilder();
        builder.vertices(terrain, 0, 0, 0f, 100f, leftChunk);
        builder.vertices(terrain, 1, 0, 0f, 100f, rightChunk);

        int stride = TerrainMeshBuilder.FLOATS_PER_VERTEX;
        int leftIdx = (4 * countX + (countX - 1)) * stride;
        int rightIdx = (4 * countX) * stride;
        for (int i = 0; i < stride; i++) {
            assertEquals(leftChunk[leftIdx + i], rightChunk[rightIdx + i], 1e-5f,
                "shared border vertex float " + i + " must match across chunks");
        }

        // Verify skirt vertex copies splat weights from its corresponding grid edge vertex
        int skirtStart = countX * countZ;
        int bottomEdgeSkirt = skirtStart * stride;
        for (int s = 0; s < TerrainSplatMath.LAYER_COUNT; s++) {
            assertEquals(leftChunk[TerrainMeshBuilder.SPLAT0_OFFSET + s],
                leftChunk[bottomEdgeSkirt + TerrainMeshBuilder.SPLAT0_OFFSET + s], 1e-6f,
                "skirt vertex must inherit splat weight " + s);
        }
    }

    @Test
    void shouldComputeContinuousWorldUvsTriplanarWeightsAndPaddedAtlasBounds() {
        float[] uvA = TerrainSplatMath.worldUv(256f, -128f, 256f);
        assertEquals(1.0f, uvA[0], 1e-6f);
        assertEquals(-0.5f, uvA[1], 1e-6f);

        float[] flatTri = TerrainSplatMath.triplanarBlendWeights(0f, 1f, 0f, 4f);
        assertTrue(flatTri[1] > 0.99f, "flat ground projects almost purely onto XZ");
        float[] wallTri = TerrainSplatMath.triplanarBlendWeights(1f, 0f, 0f, 4f);
        assertTrue(wallTri[0] > 0.99f, "vertical X-facing cliff projects onto ZY without stretching");
        assertEquals(1f, flatTri[0] + flatTri[1] + flatTri[2], 1e-5f);

        float cellU = 1f / TerrainSplatMath.ATLAS_COLS;
        float cellV = 1f / TerrainSplatMath.ATLAS_ROWS;
        float padU = (float) TerrainSplatMath.ATLAS_PAD_PIXELS / TerrainSplatMath.ATLAS_WIDTH;
        float padV = (float) TerrainSplatMath.ATLAS_PAD_PIXELS / TerrainSplatMath.ATLAS_HEIGHT;
        for (int layer = 0; layer < TerrainSplatMath.LAYER_COUNT; layer++) {
            int col = layer % TerrainSplatMath.ATLAS_COLS;
            int row = layer / TerrainSplatMath.ATLAS_COLS;
            for (float u : new float[]{-2.75f, 0f, 0.5f, 3.999f}) {
                float[] mapped = TerrainSplatMath.atlasUv(u, u * 0.7f, layer);
                assertTrue(mapped[0] >= col * cellU + padU - 1e-6f && mapped[0] <= (col + 1) * cellU - padU + 1e-6f,
                    "atlas U stays inside padded inner rect for layer " + layer);
                assertTrue(mapped[1] >= row * cellV + padV - 1e-6f && mapped[1] <= (row + 1) * cellV - padV + 1e-6f,
                    "atlas V stays inside padded inner rect for layer " + layer);
            }
        }
    }

    @Test
    void shouldGenerateDeterministicSeamlessProceduralPbrTilesForAllSixSurfaces() {
        int size = 64;
        for (int layer = 0; layer < TerrainSplatMath.LAYER_COUNT; layer++) {
            Surface surface = Surface.ofLayer(layer);
            TerrainProceduralTextures.TileSet a = TerrainProceduralTextures.generate(surface, size);
            TerrainProceduralTextures.TileSet b = TerrainProceduralTextures.generate(surface, size);

            assertArrayEquals(a.albedoRgba(), b.albedoRgba(), surface + " albedo must be deterministic");
            assertArrayEquals(a.normalRgba(), b.normalRgba(), surface + " normal must be deterministic");
            assertArrayEquals(a.armRgba(), b.armRgba(), surface + " ARM must be deterministic");

            // Check normal-map validity (+Z outward) and dielectric metallic == 0, realistic roughness
            double maxEdgeDelta = 0.0;
            for (int y = 0; y < size; y++) {
                int leftOff = (y * size) * 4;
                int rightOff = (y * size + (size - 1)) * 4;
                int dr = Math.abs((a.albedoRgba()[leftOff] & 0xFF) - (a.albedoRgba()[rightOff] & 0xFF));
                maxEdgeDelta = Math.max(maxEdgeDelta, dr);
                for (int x = 0; x < size; x++) {
                    int off = (y * size + x) * 4;
                    float nx = (a.normalRgba()[off] & 0xFF) / 127.5f - 1f;
                    float ny = (a.normalRgba()[off + 1] & 0xFF) / 127.5f - 1f;
                    float nz = (a.normalRgba()[off + 2] & 0xFF) / 127.5f - 1f;
                    float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    assertEquals(1f, len, 0.04f, surface + " normal vector must be unit length");
                    assertTrue(nz > 0.1f, surface + " tangent-space normal Z must point outward");

                    int ao = a.armRgba()[off] & 0xFF;
                    int rough = a.armRgba()[off + 1] & 0xFF;
                    int metal = a.armRgba()[off + 2] & 0xFF;
                    assertTrue(ao >= 100 && ao <= 255, surface + " AO within natural range");
                    assertTrue(rough >= 80 && rough <= 250, surface + " roughness within natural ground range");
                    assertEquals(0, metal, surface + " ground is dielectric");
                }
            }
            assertTrue(maxEdgeDelta < 120, surface + " periodic seam delta stays bounded: " + maxEdgeDelta);
        }

        // Verify distinct surfaces produce distinct textures
        TerrainProceduralTextures.TileSet grass = TerrainProceduralTextures.generate(Surface.GRASS, 32);
        TerrainProceduralTextures.TileSet snow = TerrainProceduralTextures.generate(Surface.SNOW, 32);
        assertFalse(Arrays.equals(grass.albedoRgba(), snow.albedoRgba()));

        // Verify wrapped atlas gutter matches opposite edge of tile
        byte[] atlas = new byte[64 * 64 * 4];
        TerrainProceduralTextures.blitWrappedTile(grass.albedoRgba(), 32, atlas, 64, 64, 0, 0, 32, 8);
        // Gutter pixel (cx=7, cy=8) wraps to tile pixel (sx=31, sy=0)
        int gutterOff = (8 * 64 + 7) * 4;
        int wrapSrcOff = (0 * 32 + 31) * 4;
        assertEquals(grass.albedoRgba()[wrapSrcOff], atlas[gutterOff]);
        assertEquals(grass.albedoRgba()[wrapSrcOff + 1], atlas[gutterOff + 1]);
    }

    @Test
    void shouldPatchGdxGltfPbrShadersCleanlyWithToneMappingPreserved() {
        String patchedVs = TerrainPbrShader.patchVertexShader(pbrVertexShader);
        assertTrue(patchedVs.contains("attribute vec4 a_splat0;"));
        assertTrue(patchedVs.contains("attribute vec2 a_splat1;"));
        assertTrue(patchedVs.contains("v_splat0 = a_splat0;"));
        assertTrue(patchedVs.contains("v_splat1 = a_splat1;"));

        String tonedFs = ToneMappingShader.apply(pbrFragmentShader, ToneMappingComponent.Operator.ACES_FILMIC);
        String patchedFs = TerrainPbrShader.patchFragmentShader(tonedFs);
        assertTrue(patchedFs.contains("uniform sampler2D u_terrainAlbedoAtlas;"));
        assertTrue(patchedFs.contains("uniform sampler2D u_terrainNormalAtlas;"));
        assertTrue(patchedFs.contains("uniform sampler2D u_terrainArmAtlas;"));
        assertTrue(patchedFs.contains("evaluateTerrainPbr("));
        assertTrue(patchedFs.contains("float alphaRoughness = perceptualRoughness * perceptualRoughness;"),
            "alphaRoughness declaration must be preserved in patched lit main()");
        assertTrue(patchedFs.contains("#if defined(GLSL3) || defined(USE_TEX_LOD)"),
            "GLSL3 desktop contexts use continuous textureLod sampling");
        assertTrue(patchedFs.contains("getShadow()"), "directional shadows preserved");
        assertTrue(patchedFs.contains("getIBLContribution"), "SkyLight IBL preserved");
        assertTrue(patchedFs.contains("ACES filmic"), "ToneMappingShader operator preserved");
        assertTrue(patchedFs.contains("u_fogColor"), "distance fog preserved");

        assertThrows(IllegalStateException.class, () -> TerrainPbrShader.patchVertexShader("void main() {}"));
        assertThrows(IllegalStateException.class, () -> TerrainPbrShader.patchFragmentShader("void main() {}"));
    }

    @Test
    void shouldSwitchTerrainPbrByRenderQualityAndDisposeAtlasIdempotently() {
        SceneRenderer3D renderer = new SceneRenderer3D();
        renderer.setTerrainPbrEnabled(true);
        renderer.setQuality(RenderQuality3D.MEDIUM);
        assertTrue(renderer.isTerrainPbrActive());

        renderer.setQuality(RenderQuality3D.HIGH);
        assertTrue(renderer.isTerrainPbrActive());

        renderer.setQuality(RenderQuality3D.LOW);
        assertFalse(renderer.isTerrainPbrActive(), "LOW quality falls back to vertex-colour terrain shading");

        renderer.setQuality(RenderQuality3D.HIGH);
        renderer.setTerrainPbrEnabled(false);
        assertFalse(renderer.isTerrainPbrActive(), "explicit toggle disables PBR terrain cleanly");

        TerrainTextureAtlas atlas = new TerrainTextureAtlas();
        atlas.dispose();
        atlas.dispose(); // idempotent disposal
        assertNotEquals(0, TerrainSplatAttribute.Type);
        VertexAttribute splat0 = new VertexAttribute(
            VertexAttributes.Usage.Generic, 4, GL20.GL_FLOAT, false, TerrainSplatMath.SPLAT0_ATTRIBUTE, 0);
        VertexAttribute splat1 = new VertexAttribute(
            VertexAttributes.Usage.Generic, 2, GL20.GL_FLOAT, false, TerrainSplatMath.SPLAT1_ATTRIBUTE, 1);
        assertNotEquals(splat0.getKey(), splat1.getKey(), "splat vertex attributes must have distinct BaseShader keys");
    }

    private static void assertSumIsOne(float[] weights) {
        float sum = 0f;
        for (float w : weights) {
            assertTrue(w >= 0f && w <= 1f, "weight out of range: " + w);
            sum += w;
        }
        assertEquals(1f, sum, 1e-4f, "splat weights must sum to 1.0");
    }
}
