package io.github.ldev22live.gdxunity.engine.render;

import io.github.ldev22live.gdxunity.engine.terrain.Surface;

import java.util.Objects;

/**
 * Deterministic, seamless, tileable procedural PBR texture generator for the six ground surfaces (TD-113, V03).
 *
 * <p>Provenance: 100% original procedural synthesis in pure Java with zero third-party image dependencies.
 * Every noise octave uses integer-wrapped lattice coordinates ({@code Math.floorMod}) so all generated tiles wrap
 * seamlessly horizontally and vertically. Output maps follow glTF PBR conventions:
 * <ul>
 *   <li>{@code albedoRgba}: sRGB base colour (alpha = 255)</li>
 *   <li>{@code normalRgba}: linear OpenGL tangent-space normal ({@code +X} right, {@code +Y} up, {@code +Z} out)</li>
 *   <li>{@code armRgba}: linear packed {@code R = Ambient Occlusion}, {@code G = Perceptual Roughness}, {@code B = Metallic (0)}</li>
 * </ul>
 */
public final class TerrainProceduralTextures {
    /** One generated PBR tile set (albedo sRGB, tangent-space normal, and packed ARM) at {@code size x size} pixels. */
    public record TileSet(int size, byte[] albedoRgba, byte[] normalRgba, byte[] armRgba) {
        public TileSet {
            int expected = size * size * 4;
            if (size <= 0 || albedoRgba.length != expected || normalRgba.length != expected || armRgba.length != expected) {
                throw new IllegalArgumentException("TileSet buffers must match size " + size);
            }
        }
    }

    private TerrainProceduralTextures() { }

    /**
     * Generates a deterministic seamless PBR {@link TileSet} for {@code surface} at {@code size x size} pixels.
     *
     * @param surface one of the six paintable ground surfaces (not {@link Surface#AUTO})
     * @param size    tile width and height in pixels (positive)
     */
    public static TileSet generate(Surface surface, int size) {
        Objects.requireNonNull(surface, "surface cannot be null");
        if (surface == Surface.AUTO) {
            throw new IllegalArgumentException("AUTO has no single procedural tile; use one of the six paint layers");
        }
        if (size < 4 || size > 1024) {
            throw new IllegalArgumentException("size must be 4 to 1024: " + size);
        }
        float[] heights = new float[size * size];
        byte[] albedo = new byte[size * size * 4];
        byte[] arm = new byte[size * size * 4];

        switch (surface) {
            case GRASS -> synthesizeGrass(size, heights, albedo, arm);
            case SAND -> synthesizeSand(size, heights, albedo, arm);
            case SNOW -> synthesizeSnow(size, heights, albedo, arm);
            case GRAVEL -> synthesizeGravel(size, heights, albedo, arm);
            case ROCK -> synthesizeRock(size, heights, albedo, arm);
            case DIRT -> synthesizeDirt(size, heights, albedo, arm);
            default -> throw new IllegalStateException("Unhandled surface: " + surface);
        }
        float normalScale = switch (surface) {
            case ROCK -> 3.4f;
            case GRAVEL -> 3.0f;
            case DIRT -> 2.1f;
            case GRASS -> 1.8f;
            case SAND -> 1.4f;
            case SNOW -> 1.0f;
            default -> 1.5f;
        };
        byte[] normal = heightsToNormalMap(heights, size, normalScale);
        return new TileSet(size, albedo, normal, arm);
    }

    /**
     * Copies a seamless {@code srcSize x srcSize} RGBA tile into a padded cell of a larger atlas buffer, filling the
     * {@code padPixels} gutter on all four edges by wrapping periodically so mipmaps never bleed across atlas cells.
     */
    public static void blitWrappedTile(byte[] srcRgba, int srcSize, byte[] atlasRgba, int atlasWidth, int atlasHeight,
                                       int cellOriginX, int cellOriginY, int innerSize, int padPixels) {
        int cellSize = innerSize + 2 * padPixels;
        for (int cy = 0; cy < cellSize; cy++) {
            int ay = cellOriginY + cy;
            if (ay < 0 || ay >= atlasHeight) {
                continue;
            }
            int sy = Math.floorMod(cy - padPixels, innerSize) * srcSize / innerSize;
            for (int cx = 0; cx < cellSize; cx++) {
                int ax = cellOriginX + cx;
                if (ax < 0 || ax >= atlasWidth) {
                    continue;
                }
                int sx = Math.floorMod(cx - padPixels, innerSize) * srcSize / innerSize;
                int srcOff = (sy * srcSize + sx) * 4;
                int dstOff = (ay * atlasWidth + ax) * 4;
                atlasRgba[dstOff] = srcRgba[srcOff];
                atlasRgba[dstOff + 1] = srcRgba[srcOff + 1];
                atlasRgba[dstOff + 2] = srcRgba[srcOff + 2];
                atlasRgba[dstOff + 3] = srcRgba[srcOff + 3];
            }
        }
    }

    private static void synthesizeGrass(int size, float[] heights, byte[] albedo, byte[] arm) {
        for (int y = 0; y < size; y++) {
            float v = (float) y / size;
            for (int x = 0; x < size; x++) {
                float u = (float) x / size;
                float patch = fbm(u, v, 4, 4, 11);
                float tuft = fbm(u, v, 12, 3, 29);
                // Directional fine grass-blade micro-variation (periodic horizontally and vertically)
                float blade = periodicNoise(u * 32f + patch * 1.2f, v * 16f, 32, 16, 47);
                float h = clamp01(0.45f * patch + 0.35f * tuft + 0.20f * blade);
                heights[y * size + x] = h;

                // Lush sunlit valley grass: deep moss shadow -> rich meadow green -> warm sunlit tips
                float r = mix(0.18f, 0.36f, h) + (patch - 0.5f) * 0.08f;
                float g = mix(0.34f, 0.57f, h) + (tuft - 0.5f) * 0.07f;
                float b = mix(0.10f, 0.21f, h) + (blade - 0.5f) * 0.04f;
                float ao = clamp01(0.68f + 0.32f * h);
                float rough = clamp01(0.92f - 0.14f * blade);
                writePixel(albedo, arm, y * size + x, r, g, b, ao, rough);
            }
        }
    }

    private static void synthesizeSand(int size, float[] heights, byte[] albedo, byte[] arm) {
        for (int y = 0; y < size; y++) {
            float v = (float) y / size;
            for (int x = 0; x < size; x++) {
                float u = (float) x / size;
                float warp = fbm(u, v, 4, 3, 71) * 0.45f;
                // Seamless periodic wind-ripples across sand surface
                float ripple = 0.5f + 0.5f * (float) Math.sin((v * 8.0 + u * 2.0 + warp) * Math.PI * 2.0);
                float grain = fbm(u, v, 24, 2, 83);
                float sparkle = periodicNoise(u * 48f, v * 48f, 48, 48, 97);
                float h = clamp01(0.55f * ripple + 0.35f * grain + 0.10f * sparkle);
                heights[y * size + x] = h;

                float r = mix(0.70f, 0.85f, h) + (sparkle - 0.5f) * 0.05f;
                float g = mix(0.61f, 0.76f, h) + (sparkle - 0.5f) * 0.04f;
                float b = mix(0.39f, 0.53f, h) + (grain - 0.5f) * 0.04f;
                float ao = clamp01(0.80f + 0.20f * ripple);
                float rough = clamp01(0.86f - 0.12f * sparkle);
                writePixel(albedo, arm, y * size + x, r, g, b, ao, rough);
            }
        }
    }

    private static void synthesizeSnow(int size, float[] heights, byte[] albedo, byte[] arm) {
        for (int y = 0; y < size; y++) {
            float v = (float) y / size;
            for (int x = 0; x < size; x++) {
                float u = (float) x / size;
                float drift = fbm(u, v, 4, 4, 131);
                float crust = fbm(u, v, 14, 3, 149);
                float glint = periodicNoise(u * 48f, v * 48f, 48, 48, 163);
                float h = clamp01(0.62f * drift + 0.30f * crust + 0.08f * glint);
                heights[y * size + x] = h;

                // Subtle cool sky tint in troughs, crisp bright snow on crests
                float r = mix(0.82f, 0.96f, h);
                float g = mix(0.86f, 0.97f, h);
                float b = mix(0.92f, 0.99f, h);
                float ao = clamp01(0.84f + 0.16f * drift);
                float rough = clamp01(0.66f - 0.22f * (glint > 0.82f ? 1f : glint * 0.5f));
                writePixel(albedo, arm, y * size + x, r, g, b, ao, rough);
            }
        }
    }

    private static void synthesizeGravel(int size, float[] heights, byte[] albedo, byte[] arm) {
        for (int y = 0; y < size; y++) {
            float v = (float) y / size;
            for (int x = 0; x < size; x++) {
                float u = (float) x / size;
                float[] cell = worley(u, v, 14, 211);
                float pebble = clamp01(1f - cell[0] * 1.35f);
                float edgeGap = clamp01((cell[1] - cell[0]) * 3.2f);
                float grit = fbm(u, v, 20, 3, 223);
                float h = clamp01(0.65f * pebble * edgeGap + 0.35f * grit);
                heights[y * size + x] = h;

                float tone = cell[2]; // per-pebble deterministic tint
                float base = mix(0.33f, 0.58f, tone * 0.65f + h * 0.35f);
                float warm = (tone - 0.5f) * 0.08f;
                float r = base + warm;
                float g = base + warm * 0.4f;
                float b = base - warm * 0.5f;
                float ao = clamp01(0.55f + 0.45f * edgeGap);
                float rough = clamp01(0.93f - 0.12f * pebble);
                writePixel(albedo, arm, y * size + x, r, g, b, ao, rough);
            }
        }
    }

    private static void synthesizeRock(int size, float[] heights, byte[] albedo, byte[] arm) {
        for (int y = 0; y < size; y++) {
            float v = (float) y / size;
            for (int x = 0; x < size; x++) {
                float u = (float) x / size;
                float warp = fbm(u, v, 4, 3, 307) * 0.25f;
                float[] crack = worley(u + warp * 0.3f, v + warp * 0.3f, 6, 313);
                float fissure = clamp01((crack[1] - crack[0]) * 4.5f);
                float strata = 0.5f + 0.5f * (float) Math.sin((v * 6.0 + warp * 3.0) * Math.PI * 2.0);
                float micro = fbm(u, v, 16, 4, 331);
                float h = clamp01((0.45f * strata + 0.55f * micro) * (0.45f + 0.55f * fissure));
                heights[y * size + x] = h;

                float stone = mix(0.28f, 0.56f, h);
                float r = stone + 0.03f * strata;
                float g = stone + 0.015f * strata;
                float b = stone - 0.01f * (1f - micro);
                float ao = clamp01(0.50f + 0.50f * fissure);
                float rough = clamp01(0.92f - 0.14f * micro);
                writePixel(albedo, arm, y * size + x, r, g, b, ao, rough);
            }
        }
    }

    private static void synthesizeDirt(int size, float[] heights, byte[] albedo, byte[] arm) {
        for (int y = 0; y < size; y++) {
            float v = (float) y / size;
            for (int x = 0; x < size; x++) {
                float u = (float) x / size;
                float loam = fbm(u, v, 6, 4, 401);
                float clods = fbm(u, v, 18, 3, 419);
                float[] bits = worley(u, v, 12, 431);
                float pebble = bits[0] < 0.22f ? (1f - bits[0] / 0.22f) : 0f;
                float h = clamp01(0.52f * loam + 0.38f * clods + 0.10f * pebble);
                heights[y * size + x] = h;

                float r = mix(0.29f, 0.49f, h) + pebble * 0.08f;
                float g = mix(0.21f, 0.36f, h) + pebble * 0.07f;
                float b = mix(0.13f, 0.24f, h) + pebble * 0.07f;
                float ao = clamp01(0.64f + 0.36f * h);
                float rough = clamp01(0.96f - 0.10f * pebble);
                writePixel(albedo, arm, y * size + x, r, g, b, ao, rough);
            }
        }
    }

    /** Periodic Sobel central-difference normal map in OpenGL tangent space (+X right, +Y up, +Z out). */
    private static byte[] heightsToNormalMap(float[] heights, int size, float strength) {
        byte[] normal = new byte[size * size * 4];
        for (int y = 0; y < size; y++) {
            int ym = Math.floorMod(y - 1, size);
            int yp = Math.floorMod(y + 1, size);
            for (int x = 0; x < size; x++) {
                int xm = Math.floorMod(x - 1, size);
                int xp = Math.floorMod(x + 1, size);
                float tl = heights[ym * size + xm];
                float t = heights[ym * size + x];
                float tr = heights[ym * size + xp];
                float l = heights[y * size + xm];
                float r = heights[y * size + xp];
                float bl = heights[yp * size + xm];
                float b = heights[yp * size + x];
                float br = heights[yp * size + xp];

                float dx = ((tr + 2f * r + br) - (tl + 2f * l + bl)) * strength;
                float dy = ((bl + 2f * b + br) - (tl + 2f * t + tr)) * strength;
                float nx = -dx;
                float ny = -dy;
                float nz = 1f;
                float invLen = 1f / (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                int off = (y * size + x) * 4;
                normal[off] = toByte(nx * invLen * 0.5f + 0.5f);
                normal[off + 1] = toByte(ny * invLen * 0.5f + 0.5f);
                normal[off + 2] = toByte(nz * invLen * 0.5f + 0.5f);
                normal[off + 3] = (byte) 255;
            }
        }
        return normal;
    }

    private static void writePixel(byte[] albedo, byte[] arm, int pixelIndex,
                                   float r, float g, float b, float ao, float roughness) {
        int off = pixelIndex * 4;
        albedo[off] = toByte(r);
        albedo[off + 1] = toByte(g);
        albedo[off + 2] = toByte(b);
        albedo[off + 3] = (byte) 255;
        arm[off] = toByte(ao);
        arm[off + 1] = toByte(roughness);
        arm[off + 2] = 0; // non-metallic dielectric ground
        arm[off + 3] = (byte) 255;
    }

    private static float fbm(float u, float v, int basePeriod, int octaves, int seed) {
        float sum = 0f;
        float amp = 0.5f;
        float norm = 0f;
        int period = basePeriod;
        for (int o = 0; o < octaves; o++) {
            sum += amp * periodicNoise(u * period, v * period, period, period, seed + o * 17);
            norm += amp;
            amp *= 0.5f;
            period *= 2;
        }
        return sum / norm;
    }

    private static float periodicNoise(float x, float y, int periodX, int periodY, int seed) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        float tx = smooth(x - x0);
        float ty = smooth(y - y0);
        int ix0 = Math.floorMod(x0, periodX);
        int ix1 = Math.floorMod(x0 + 1, periodX);
        int iy0 = Math.floorMod(y0, periodY);
        int iy1 = Math.floorMod(y0 + 1, periodY);
        float a = hash01(ix0, iy0, seed);
        float b = hash01(ix1, iy0, seed);
        float c = hash01(ix0, iy1, seed);
        float d = hash01(ix1, iy1, seed);
        return mix(mix(a, b, tx), mix(c, d, tx), ty);
    }

    /** Periodic 2D Worley distance returning {@code [f1, f2, cellTone]}. */
    private static float[] worley(float u, float v, int cells, int seed) {
        float x = u * cells;
        float y = v * cells;
        int cx = (int) Math.floor(x);
        int cy = (int) Math.floor(y);
        float d1 = Float.MAX_VALUE;
        float d2 = Float.MAX_VALUE;
        float tone = 0.5f;
        for (int oy = -1; oy <= 1; oy++) {
            for (int ox = -1; ox <= 1; ox++) {
                int gx = Math.floorMod(cx + ox, cells);
                int gy = Math.floorMod(cy + oy, cells);
                float px = cx + ox + 0.15f + 0.70f * hash01(gx, gy, seed);
                float py = cy + oy + 0.15f + 0.70f * hash01(gx, gy, seed + 53);
                float dx = x - px;
                float dy = y - py;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                if (dist < d1) {
                    d2 = d1;
                    d1 = dist;
                    tone = hash01(gx, gy, seed + 109);
                } else if (dist < d2) {
                    d2 = dist;
                }
            }
        }
        return new float[]{d1, d2, tone};
    }

    private static float hash01(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFF) / 65535f;
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static byte toByte(float unit) {
        return (byte) Math.round(clamp01(unit) * 255f);
    }
}
