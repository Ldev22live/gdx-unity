package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;

/**
 * Deterministic, seamless, tileable procedural RGBA map for V05 water and waterfall rendering (TD-113):
 * <ul>
 *   <li><b>R, G:</b> tileable tangent-space ripple normal derivatives (encoded in {@code [0, 1]}, neutral {@code 0.5});</li>
 *   <li><b>B:</b> cellular/organic foam mask noise for shoreline surf and waterfall froth;</li>
 *   <li><b>A:</b> stretched directional caustic &amp; falling-streak detail noise.</li>
 * </ul>
 *
 * <p>Uses periodic trigonometric/lattice octaves so opposite edges wrap seamlessly with zero visible seams across
 * adjacent water surfaces and zero external texture downloads.
 */
public final class WaterProceduralTextures implements Disposable {
    /** Tile resolution (256x256 fits comfortably in integrated GPU L2 cache). */
    public static final int SIZE = 256;

    private final Texture texture;
    private boolean disposed;

    private WaterProceduralTextures(Texture texture) {
        this.texture = texture;
    }

    /** Creates the GPU texture with mipmaps and repeat wrapping. Needs a GL context. */
    public static WaterProceduralTextures createGpu() {
        byte[] rgba = generateRgbaBytes(SIZE);
        Pixmap pixmap = new Pixmap(SIZE, SIZE, Pixmap.Format.RGBA8888);
        try {
            pixmap.getPixels().put(rgba);
            pixmap.getPixels().flip();
            Texture tex = new Texture(pixmap, true);
            tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
            tex.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            return new WaterProceduralTextures(tex);
        } finally {
            pixmap.dispose();
        }
    }

    /** Headless deterministic RGBA8888 pixel generation for unit tests and GPU upload. */
    public static byte[] generateRgbaBytes(int size) {
        float[] height = new float[size * size];
        float[] foam = new float[size * size];
        float[] streak = new float[size * size];

        for (int y = 0; y < size; y++) {
            float v = (float) y / size;
            for (int x = 0; x < size; x++) {
                float u = (float) x / size;
                int idx = y * size + x;
                height[idx] = rippleHeight(u, v);
                foam[idx] = cellularFoam(u, v);
                streak[idx] = verticalStreak(u, v);
            }
        }

        byte[] out = new byte[size * size * 4];
        float strength = 3.2f;
        for (int y = 0; y < size; y++) {
            int ym = (y - 1 + size) % size;
            int yp = (y + 1) % size;
            for (int x = 0; x < size; x++) {
                int xm = (x - 1 + size) % size;
                int xp = (x + 1) % size;
                float dhdx = (height[y * size + xp] - height[y * size + xm]) * strength;
                float dhdy = (height[yp * size + x] - height[ym * size + x]) * strength;
                float nx = -dhdx;
                float ny = -dhdy;
                float nz = 1f;
                float inv = 1f / (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                int base = (y * size + x) * 4;
                out[base] = toByte(nx * inv * 0.5f + 0.5f);
                out[base + 1] = toByte(ny * inv * 0.5f + 0.5f);
                out[base + 2] = toByte(foam[y * size + x]);
                out[base + 3] = toByte(streak[y * size + x]);
            }
        }
        return out;
    }

    /** Periodic multi-directional ripple heightfield (exact wrap at u=0/1 and v=0/1). */
    static float rippleHeight(float u, float v) {
        double twoPi = Math.PI * 2.0;
        double p1 = twoPi * (2.0 * u + 1.0 * v);
        double p2 = twoPi * (-3.0 * u + 2.0 * v + 0.17);
        double p3 = twoPi * (5.0 * u + 4.0 * v + 0.41);
        double p4 = twoPi * (-4.0 * u + 6.0 * v + 0.73);
        double p5 = twoPi * (9.0 * u - 7.0 * v + 0.29);
        double p6 = twoPi * (11.0 * u + 13.0 * v + 0.61);
        double h = 0.34 * Math.sin(p1)
            + 0.26 * Math.sin(p2)
            + 0.17 * Math.sin(p3)
            + 0.12 * Math.sin(p4)
            + 0.06 * Math.sin(p5)
            + 0.05 * Math.sin(p6);
        return (float) (h * 0.5 + 0.5);
    }

    /** Periodic lacy foam pattern combining periodic value noise octaves. */
    private static float cellularFoam(float u, float v) {
        float n1 = periodicValueNoise(u, v, 8, 17);
        float n2 = periodicValueNoise(u, v, 16, 43);
        float n3 = periodicValueNoise(u, v, 32, 97);
        float fbm = n1 * 0.52f + n2 * 0.32f + n3 * 0.16f;
        // Ridged lacy contrast for foam webbing
        float ridge = 1f - Math.abs(fbm * 2f - 1f);
        return MathUtils.clamp(ridge * ridge * 0.65f + fbm * 0.45f, 0f, 1f);
    }

    /** Anisotropic periodic streak noise ideal for waterfall curtains and shallow caustics. */
    private static float verticalStreak(float u, float v) {
        float fine = periodicValueNoise(u, v, 24, 131);
        float stretched = periodicValueNoise(u * 2f, v * 0.5f, 12, 211);
        float ripple = 0.5f + 0.5f * MathUtils.sin(MathUtils.PI2 * (10f * u + 2f * v + stretched * 0.45f));
        return MathUtils.clamp(stretched * 0.50f + fine * 0.25f + ripple * 0.25f, 0f, 1f);
    }

    private static float periodicValueNoise(float u, float v, int period, int seed) {
        float fx = ((u % 1f) + 1f) % 1f * period;
        float fy = ((v % 1f) + 1f) % 1f * period;
        int x0 = (int) Math.floor(fx) % period;
        int y0 = (int) Math.floor(fy) % period;
        int x1 = (x0 + 1) % period;
        int y1 = (y0 + 1) % period;
        float tx = fx - (float) Math.floor(fx);
        float ty = fy - (float) Math.floor(fy);
        tx = tx * tx * (3f - 2f * tx);
        ty = ty * ty * (3f - 2f * ty);
        float h00 = hash01(x0, y0, seed);
        float h10 = hash01(x1, y0, seed);
        float h01 = hash01(x0, y1, seed);
        float h11 = hash01(x1, y1, seed);
        float a = h00 + (h10 - h00) * tx;
        float b = h01 + (h11 - h01) * tx;
        return a + (b - a) * ty;
    }

    private static float hash01(int x, int y, int seed) {
        int n = x * 374761393 + y * 668265263 + seed * 1442695041;
        n = (n ^ (n >>> 13)) * 1274126177;
        n ^= (n >>> 16);
        return (n & 0xFFFF) / 65535f;
    }

    private static byte toByte(float v) {
        int clamped = Math.round(MathUtils.clamp(v, 0f, 1f) * 255f);
        return (byte) clamped;
    }

    public Texture getTexture() {
        return texture;
    }

    @Override
    public void dispose() {
        if (!disposed) {
            disposed = true;
            texture.dispose();
        }
    }
}
