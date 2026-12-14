package io.github.ldev22live.gdxunity.engine.render;

import io.github.ldev22live.gdxunity.engine.terrain.Surface;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainMaterialConfig;

import java.util.Arrays;
import java.util.Objects;

/**
 * Pure headless mathematics for V03 six-layer terrain PBR splatting, world-space tiling, triplanar slope blending,
 * and padded texture atlas mapping (TD-113).
 *
 * <p>Layer indices follow {@link Surface#layer()}:
 * {@code 0 = GRASS, 1 = SAND, 2 = SNOW, 3 = GRAVEL, 4 = ROCK, 5 = DIRT}.
 * Every vertex produces six non-negative weights summing to {@code 1.0}, packed into two generic attributes
 * ({@code a_splat0 = [grass, sand, snow, gravel]}, {@code a_splat1 = [rock, dirt]}).
 */
public final class TerrainSplatMath {
    /** Number of splat layers (matches {@link Surface#LAYER_COUNT}). */
    public static final int LAYER_COUNT = Surface.LAYER_COUNT;
    /** Vertex attribute name carrying layers 0..3 (GRASS, SAND, SNOW, GRAVEL). */
    public static final String SPLAT0_ATTRIBUTE = "a_splat0";
    /** Vertex attribute name carrying layers 4..5 (ROCK, DIRT). */
    public static final String SPLAT1_ATTRIBUTE = "a_splat1";

    /** Atlas layout constants: 4x2 power-of-two grid (1024x512) with 256x256 cells (224px core + 16px wrap gutter per side). */
    public static final int ATLAS_COLS = 4;
    public static final int ATLAS_ROWS = 2;
    public static final int ATLAS_CELL_SIZE = 256;
    public static final int ATLAS_PAD_PIXELS = 16;
    public static final int ATLAS_INNER_SIZE = ATLAS_CELL_SIZE - 2 * ATLAS_PAD_PIXELS;
    public static final int ATLAS_WIDTH = ATLAS_COLS * ATLAS_CELL_SIZE;
    public static final int ATLAS_HEIGHT = ATLAS_ROWS * ATLAS_CELL_SIZE;

    /** Minimum weight considered visible during fragment blending. */
    public static final float NEGLIGIBLE_WEIGHT = 0.004f;

    private static final int GRASS_LAYER = Surface.GRASS.layer();
    private static final int ROCK_LAYER = Surface.ROCK.layer();
    private static final int SNOW_LAYER = Surface.SNOW.layer();

    private TerrainSplatMath() { }

    /**
     * Resolves and normalizes all six PBR splat weights at grid vertex {@code (ix, iz)}, honoring base {@link Surface}
     * (including {@link Surface#AUTO} elevation snow and slope rock), soft paint weights (TD-089), and steep-slope
     * rock blending ({@link TerrainMaterialConfig}).
     *
     * @param terrain     source terrain
     * @param ix          grid column
     * @param iz          grid row
     * @param normalY     unit surface normal Y component
     * @param heightShare normalized elevation in {@code [0, 1]} across the terrain height range
     * @param out         output array of length at least {@value #LAYER_COUNT}
     */
    public static void resolveWeights(Terrain terrain, int ix, int iz, float normalY, float heightShare, float[] out) {
        Objects.requireNonNull(terrain, "terrain cannot be null");
        Objects.requireNonNull(out, "out cannot be null");
        if (out.length < LAYER_COUNT) {
            throw new IllegalArgumentException("out must hold at least " + LAYER_COUNT + " floats: " + out.length);
        }
        TerrainMaterialConfig config = terrain.getMaterialConfig();
        resolveWeights(terrain, ix, iz, normalY, heightShare, config.getSlopeRockStart(), config.getSlopeRockFull(), out);
    }

    /**
     * Resolves and normalizes all six PBR splat weights using explicit slope-rock thresholds.
     */
    public static void resolveWeights(Terrain terrain, int ix, int iz, float normalY, float heightShare,
                                      float rockStart, float rockFull, float[] out) {
        Arrays.fill(out, 0, LAYER_COUNT, 0f);
        float baseShare = terrain.getBaseWeight(ix, iz) / (float) Terrain.FULL_WEIGHT;
        if (baseShare > 0f) {
            accumulateSurface(terrain.getSurface(ix, iz), baseShare, normalY, heightShare, rockStart, rockFull, out);
        }
        if (baseShare < 1f) {
            for (int layer = 0; layer < LAYER_COUNT; layer++) {
                Surface surface = Surface.ofLayer(layer);
                int weight = terrain.getLayerWeight(ix, iz, surface);
                if (weight > 0) {
                    accumulateSurface(surface, weight / (float) Terrain.FULL_WEIGHT, normalY, heightShare, rockStart, rockFull, out);
                }
            }
        }
        normalize(out);
    }

    /**
     * Distributes {@code share} of {@code surface} into the 6-layer output array using the exact slope and elevation
     * rules established in {@link TerrainMeshBuilder}.
     */
    static void accumulateSurface(Surface surface, float share, float normalY, float heightShare,
                                  float rockStart, float rockFull, float[] out) {
        float rock = 1f - smoothstep(rockFull, rockStart, normalY);
        if (surface == Surface.AUTO) {
            float snow = smoothstep(TerrainMeshBuilder.SNOW_START, TerrainMeshBuilder.SNOW_FULL, heightShare) * (1f - rock * 0.6f);
            float nonSnow = 1f - snow;
            out[GRASS_LAYER] += share * nonSnow * (1f - rock);
            out[ROCK_LAYER] += share * nonSnow * rock;
            out[SNOW_LAYER] += share * snow;
            return;
        }
        float rockAmount = rock * rockShare(surface);
        out[surface.layer()] += share * (1f - rockAmount);
        out[ROCK_LAYER] += share * rockAmount;
    }

    /** Normalizes non-negative weights in {@code out[0..5]} so their sum equals 1.0 (falls back to Grass if all zero). */
    public static void normalize(float[] out) {
        float sum = 0f;
        for (int i = 0; i < LAYER_COUNT; i++) {
            float v = Float.isFinite(out[i]) && out[i] > 0f ? out[i] : 0f;
            out[i] = v;
            sum += v;
        }
        if (sum <= 1e-6f) {
            Arrays.fill(out, 0, LAYER_COUNT, 0f);
            out[GRASS_LAYER] = 1f;
            return;
        }
        float inv = 1f / sum;
        for (int i = 0; i < LAYER_COUNT; i++) {
            out[i] *= inv;
        }
    }

    /**
     * Selects up to {@code maxLayers} highest-weight layers (ignoring weights below {@code minWeight}) and re-normalizes
     * their weights so they sum to 1.0 (used by MEDIUM quality tier and headless quality tests).
     *
     * @return number of active layers selected (at least 1)
     */
    public static int selectTopLayers(float[] weights, int maxLayers, float minWeight, int[] outIndices, float[] outWeights) {
        if (maxLayers < 1 || maxLayers > LAYER_COUNT) {
            throw new IllegalArgumentException("maxLayers must be 1 to " + LAYER_COUNT + ": " + maxLayers);
        }
        boolean[] used = new boolean[LAYER_COUNT];
        int count = 0;
        float sum = 0f;
        for (int pick = 0; pick < maxLayers; pick++) {
            int best = -1;
            float bestWeight = -1f;
            for (int i = 0; i < LAYER_COUNT; i++) {
                if (!used[i] && weights[i] > bestWeight) {
                    bestWeight = weights[i];
                    best = i;
                }
            }
            if (best < 0 || (count > 0 && bestWeight < minWeight)) {
                break;
            }
            used[best] = true;
            outIndices[count] = best;
            outWeights[count] = Math.max(0f, bestWeight);
            sum += outWeights[count];
            count++;
        }
        if (count == 0 || sum <= 1e-6f) {
            outIndices[0] = GRASS_LAYER;
            outWeights[0] = 1f;
            return 1;
        }
        float inv = 1f / sum;
        for (int i = 0; i < count; i++) {
            outWeights[i] *= inv;
        }
        return count;
    }

    /** World-space XZ UV coordinate for a point at {@code (worldX, worldZ)} with tile repeat distance {@code worldTileSize}. */
    public static float[] worldUv(float worldX, float worldZ, float worldTileSize) {
        if (!Float.isFinite(worldTileSize) || worldTileSize <= 0f) {
            throw new IllegalArgumentException("worldTileSize must be positive: " + worldTileSize);
        }
        return new float[]{worldX / worldTileSize, worldZ / worldTileSize};
    }

    /**
     * Normalized triplanar projection weights {@code [wx, wy, wz]} from a world-space normal and blend sharpness.
     * Gentle ground maps predominantly to Y (XZ planar); steep cliffs transition smoothly to X/Z walls without stretching.
     */
    public static float[] triplanarBlendWeights(float nx, float ny, float nz, float sharpness) {
        float wx = (float) Math.pow(Math.max(Math.abs(nx), 1e-4f), sharpness);
        float wy = (float) Math.pow(Math.max(Math.abs(ny), 1e-4f), sharpness);
        float wz = (float) Math.pow(Math.max(Math.abs(nz), 1e-4f), sharpness);
        float sum = wx + wy + wz;
        return new float[]{wx / sum, wy / sum, wz / sum};
    }

    /**
     * Maps continuous world UV {@code (u, v)} into the padded sub-rectangle of {@code layerIndex} in the 4×2 atlas.
     * Matches the exact GLSL math in {@link TerrainPbrShader}.
     */
    public static float[] atlasUv(float u, float v, int layerIndex) {
        if (layerIndex < 0 || layerIndex >= LAYER_COUNT) {
            throw new IllegalArgumentException("layerIndex must be 0 to " + (LAYER_COUNT - 1) + ": " + layerIndex);
        }
        float fu = u - (float) Math.floor(u);
        float fv = v - (float) Math.floor(v);
        int col = layerIndex % ATLAS_COLS;
        int row = layerIndex / ATLAS_COLS;
        float padU = (float) ATLAS_PAD_PIXELS / ATLAS_WIDTH;
        float padV = (float) ATLAS_PAD_PIXELS / ATLAS_HEIGHT;
        float innerU = (float) ATLAS_INNER_SIZE / ATLAS_WIDTH;
        float innerV = (float) ATLAS_INNER_SIZE / ATLAS_HEIGHT;
        float cellU = 1f / ATLAS_COLS;
        float cellV = 1f / ATLAS_ROWS;
        return new float[]{
            col * cellU + padU + fu * innerU,
            row * cellV + padV + fv * innerV
        };
    }

    /** How much steep-ground rock shows through each surface (matches {@link TerrainMeshBuilder}). */
    static float rockShare(Surface surface) {
        return switch (surface) {
            case SAND -> 0.5f;
            case GRAVEL -> 0.3f;
            default -> 1f;
        };
    }

    static float smoothstep(float edge0, float edge1, float x) {
        float t = Math.max(0f, Math.min(1f, (x - edge0) / (edge1 - edge0)));
        return t * t * (3f - 2f * t);
    }
}
