package io.github.ldev22live.gdxunity.editor.core.convert;

import java.util.Objects;

/**
 * Turns a smooth rendered picture into crisp 2D sprite pixels (TD-119): shrink it by averaging blocks of pixels, make each pixel
 * fully opaque or fully clear, round its colour to fewer shades, and draw a one-pixel outline around the shape. Pixels are
 * {@code 0xRRGGBBAA} row by row from the top, as in a sprite document. Headless and pure.
 */
public final class PixelArt {
    /** Share of a block that must be covered for the shrunk pixel to be opaque. */
    public static final float COVERAGE_THRESHOLD = 0.45f;
    /** Shades per colour channel after {@link #posterize}; few enough to read as pixel art, enough to keep shading. */
    public static final int DEFAULT_SHADES = 12;
    /** The outline colour: a dark, slightly warm brown rather than black, so it reads as drawn. */
    public static final int OUTLINE = 0x2A1E1AFF;

    private static final int CHANNEL_MAX = 255;
    private static final int ALPHA_MASK = 0xFF;

    private PixelArt() {
    }

    /**
     * Shrinks {@code pixels} ({@code width} by {@code height}) by {@code factor} in both directions, averaging the colour of the
     * covered pixels of each block; a block less than {@value #COVERAGE_THRESHOLD} covered becomes clear, any other fully opaque.
     *
     * @throws IllegalArgumentException when the size does not match, or is not a multiple of {@code factor}
     */
    public static int[] shrink(int[] pixels, int width, int height, int factor) {
        Objects.requireNonNull(pixels, "pixels cannot be null");
        if (factor < 1 || width % factor != 0 || height % factor != 0 || pixels.length != width * height) {
            throw new IllegalArgumentException("Cannot shrink " + width + "x" + height + " (" + pixels.length + " pixels) by " + factor);
        }
        int outWidth = width / factor;
        int outHeight = height / factor;
        int[] out = new int[outWidth * outHeight];
        int blockPixels = factor * factor;
        for (int oy = 0; oy < outHeight; oy++) {
            for (int ox = 0; ox < outWidth; ox++) {
                long r = 0;
                long g = 0;
                long b = 0;
                long alpha = 0;
                for (int y = oy * factor; y < (oy + 1) * factor; y++) {
                    for (int x = ox * factor; x < (ox + 1) * factor; x++) {
                        int p = pixels[y * width + x];
                        int a = p & ALPHA_MASK;
                        r += (long) (p >>> 24) * a;
                        g += (long) ((p >>> 16) & ALPHA_MASK) * a;
                        b += (long) ((p >>> 8) & ALPHA_MASK) * a;
                        alpha += a;
                    }
                }
                if (alpha < COVERAGE_THRESHOLD * CHANNEL_MAX * blockPixels) {
                    continue;
                }
                out[oy * outWidth + ox] = rgba((int) (r / alpha), (int) (g / alpha), (int) (b / alpha), CHANNEL_MAX);
            }
        }
        return out;
    }

    /** Rounds every opaque pixel's colour channels to {@code shades} evenly spaced values, in place. */
    public static void posterize(int[] pixels, int shades) {
        Objects.requireNonNull(pixels, "pixels cannot be null");
        if (shades < 2 || shades > CHANNEL_MAX + 1) {
            throw new IllegalArgumentException("shades must be 2 to " + (CHANNEL_MAX + 1) + ": " + shades);
        }
        float step = CHANNEL_MAX / (float) (shades - 1);
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            if ((p & ALPHA_MASK) == 0) {
                continue;
            }
            pixels[i] = rgba(round(p >>> 24, step), round((p >>> 16) & ALPHA_MASK, step), round((p >>> 8) & ALPHA_MASK, step),
                p & ALPHA_MASK);
        }
    }

    private static int round(int channel, float step) {
        return Math.min(CHANNEL_MAX, Math.round(Math.round(channel / step) * step));
    }

    /**
     * Gives the shape a one-pixel {@code color} outline: every clear pixel next to an opaque one (left, right, above or below)
     * takes the colour. Returns a new array.
     */
    public static int[] outline(int[] pixels, int width, int height, int color) {
        Objects.requireNonNull(pixels, "pixels cannot be null");
        if (pixels.length != width * height) {
            throw new IllegalArgumentException(width + "x" + height + " does not match " + pixels.length + " pixels");
        }
        int[] out = pixels.clone();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (opaque(pixels, width, height, x, y)) {
                    continue;
                }
                if (opaque(pixels, width, height, x - 1, y) || opaque(pixels, width, height, x + 1, y)
                    || opaque(pixels, width, height, x, y - 1) || opaque(pixels, width, height, x, y + 1)) {
                    out[y * width + x] = color;
                }
            }
        }
        return out;
    }

    /** Mixes every opaque pixel {@code amount} (0 to 1) of the way toward {@code color}, in place; for far-away layers. */
    public static void tint(int[] pixels, int color, float amount) {
        Objects.requireNonNull(pixels, "pixels cannot be null");
        if (!(amount >= 0f && amount <= 1f)) {
            throw new IllegalArgumentException("amount must be 0 to 1: " + amount);
        }
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            if ((p & ALPHA_MASK) == 0) {
                continue;
            }
            pixels[i] = rgba(mix(p >>> 24, color >>> 24, amount), mix((p >>> 16) & ALPHA_MASK, (color >>> 16) & ALPHA_MASK, amount),
                mix((p >>> 8) & ALPHA_MASK, (color >>> 8) & ALPHA_MASK, amount), p & ALPHA_MASK);
        }
    }

    /** A colour between {@code from} and {@code to} ({@code 0xRRGGBBAA}), {@code amount} 0 to 1 of the way. */
    public static int lerp(int from, int to, float amount) {
        return rgba(mix(from >>> 24, to >>> 24, amount), mix((from >>> 16) & ALPHA_MASK, (to >>> 16) & ALPHA_MASK, amount),
            mix((from >>> 8) & ALPHA_MASK, (to >>> 8) & ALPHA_MASK, amount), mix(from & ALPHA_MASK, to & ALPHA_MASK, amount));
    }

    private static int mix(int a, int b, float amount) {
        return Math.round(a + (b - a) * amount);
    }

    private static boolean opaque(int[] pixels, int width, int height, int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height && (pixels[y * width + x] & ALPHA_MASK) != 0;
    }

    /** Packs channels 0 to 255 into {@code 0xRRGGBBAA}. */
    public static int rgba(int r, int g, int b, int a) {
        return (r & ALPHA_MASK) << 24 | (g & ALPHA_MASK) << 16 | (b & ALPHA_MASK) << 8 | (a & ALPHA_MASK);
    }
}
