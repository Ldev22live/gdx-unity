package io.github.ldev22live.gdxunity.editor.core.convert;

import io.github.ldev22live.gdxunity.engine.sprite.AutoTileRule;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteDocument;
import java.util.Objects;

/**
 * The 2D art a conversion draws itself rather than bakes from a model (TD-119): a ground tile set with one tile for each
 * combination of neighbours (an {@link AutoTileRule}), a sky gradient, and hill silhouettes drawn from a row of the source
 * terrain's heights. Deterministic: the same input always gives the same pixels. Headless and pure.
 */
public final class GeneratedArt {
    /** Side of a ground tile in sprite pixels. */
    public static final int TILE_PIXELS = 16;
    /** Name of the ground tile set's auto-tile rule. */
    public static final String GROUND_RULE = "ground";
    /** Rows of grass on a tile whose top is open. */
    private static final int GRASS_ROWS = 4;
    /** Every how many pixels a grass blade hangs one row lower into the dirt. */
    private static final int BLADE_SPACING = 3;
    /** One pixel in this many of the dirt is a darker or lighter speck. */
    private static final int SPECK_ONE_IN = 7;
    /** Height of the sky gradient sprite in pixels; it is stretched to the screen. */
    public static final int SKY_PIXELS = 64;
    /** Width of the sky gradient sprite in pixels. */
    public static final int SKY_WIDTH = 4;
    /** Rows of the hill silhouette's lighter rim. */
    private static final int RIM_ROWS = 2;

    private GeneratedArt() {
    }

    /** The colours of the ground tiles, {@code 0xRRGGBBAA}. */
    public record GroundColours(int grassLight, int grass, int grassDark, int dirt, int dirtDark, int dirtLight, int edge) {
    }

    /** Grass and earth close to the valley sample's cartoon terrain. */
    public static final GroundColours MEADOW = new GroundColours(0x9BD45AFF, 0x6DB33FFF, 0x4A8A2EFF, 0x8A5A3BFF, 0x6B432BFF,
        0xA6724CFF, PixelArt.OUTLINE);

    /** The auto-tile rule of {@link #groundTiles}: the tile for neighbour mask {@code m} is frame {@code m}, id {@code m + 1}. */
    public static AutoTileRule groundRule() {
        int[] ids = new int[AutoTileRule.VARIANTS];
        for (int mask = 0; mask < ids.length; mask++) {
            ids[mask] = mask + 1;
        }
        return new AutoTileRule(GROUND_RULE, ids);
    }

    /**
     * A {@value #TILE_PIXELS}-pixel ground tile set of {@link AutoTileRule#VARIANTS} frames: frame {@code m} is the tile whose
     * neighbours in the group are mask {@code m} (north 1, east 2, south 4, west 8). An open top grows grass; an open side shows
     * a darker edge and the outline.
     */
    public static SpriteDocument groundTiles(GroundColours colours) {
        Objects.requireNonNull(colours, "colours cannot be null");
        SpriteDocument doc = new SpriteDocument(TILE_PIXELS, TILE_PIXELS);
        for (int frame = 1; frame < AutoTileRule.VARIANTS; frame++) {
            doc.insertFrame(doc.getFrameCount(), -1);
        }
        for (int mask = 0; mask < AutoTileRule.VARIANTS; mask++) {
            doc.setCel(0, mask, groundTile(mask, colours));
        }
        return doc;
    }

    private static int[] groundTile(int mask, GroundColours c) {
        boolean openNorth = (mask & AutoTileRule.NORTH) == 0;
        boolean openEast = (mask & AutoTileRule.EAST) == 0;
        boolean openSouth = (mask & AutoTileRule.SOUTH) == 0;
        boolean openWest = (mask & AutoTileRule.WEST) == 0;
        int n = TILE_PIXELS;
        int[] px = new int[n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int noise = hash(x, y, mask);
                int colour = c.dirt();
                if (noise % SPECK_ONE_IN == 0) {
                    colour = c.dirtDark();
                } else if (noise % SPECK_ONE_IN == 1) {
                    colour = c.dirtLight();
                }
                if (openNorth) {
                    int grassDepth = GRASS_ROWS + (x % BLADE_SPACING == 0 ? 1 : 0);
                    if (y == 0) {
                        colour = c.edge();
                    } else if (y == 1) {
                        colour = c.grassLight();
                    } else if (y < grassDepth) {
                        colour = y == grassDepth - 1 ? c.grassDark() : c.grass();
                    }
                }
                if ((openWest && x == 0) || (openEast && x == n - 1) || (openSouth && y == n - 1)) {
                    colour = c.edge();
                } else if ((openWest && x == 1) || (openEast && x == n - 2)) {
                    colour = openNorth && y < GRASS_ROWS ? c.grassDark() : c.dirtDark();
                }
                px[y * n + x] = colour;
            }
        }
        return px;
    }

    /**
     * A vertical gradient from {@code top} to {@code bottom}, {@value #SKY_WIDTH} by {@value #SKY_PIXELS} pixels, to be stretched
     * over the screen.
     */
    public static SpriteDocument sky(int top, int bottom) {
        SpriteDocument doc = new SpriteDocument(SKY_WIDTH, SKY_PIXELS);
        int[] px = new int[SKY_WIDTH * SKY_PIXELS];
        for (int y = 0; y < SKY_PIXELS; y++) {
            int colour = PixelArt.lerp(top, bottom, y / (float) (SKY_PIXELS - 1));
            for (int x = 0; x < SKY_WIDTH; x++) {
                px[y * SKY_WIDTH + x] = colour;
            }
        }
        doc.setCel(0, 0, px);
        return doc;
    }

    /**
     * A hill silhouette {@code heights.length} pixels wide and {@code height} high: column {@code x} is filled from the bottom
     * up to {@code heights[x]} pixels, in {@code fill}, with a lighter rim and the outline on top.
     *
     * @throws IllegalArgumentException when the size is not a sprite size
     */
    public static SpriteDocument hills(int[] heights, int height, int fill) {
        Objects.requireNonNull(heights, "heights cannot be null");
        int width = heights.length;
        SpriteDocument doc = new SpriteDocument(width, height);
        int rim = PixelArt.lerp(fill, 0xFFFFFFFF, 0.18f);
        int edge = PixelArt.lerp(fill, PixelArt.OUTLINE, 0.6f);
        int[] px = new int[width * height];
        for (int x = 0; x < width; x++) {
            int top = height - Math.max(1, Math.min(height, heights[x]));
            for (int y = top; y < height; y++) {
                int colour = y == top ? edge : (y <= top + RIM_ROWS ? rim : fill);
                px[y * width + x] = colour;
            }
        }
        doc.setCel(0, 0, px);
        return doc;
    }

    /** A small deterministic hash for speckles, so the art is the same every time. */
    private static int hash(int x, int y, int salt) {
        int h = x * 374_761_393 + y * 668_265_263 + salt * 2_147_483_647;
        h = (h ^ (h >>> 13)) * 1_274_126_177;
        return (h ^ (h >>> 16)) & Integer.MAX_VALUE;
    }
}
