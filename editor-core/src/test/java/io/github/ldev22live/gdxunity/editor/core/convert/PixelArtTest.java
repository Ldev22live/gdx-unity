package io.github.ldev22live.gdxunity.editor.core.convert;

import io.github.ldev22live.gdxunity.engine.sprite.AutoTileRule;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteDocument;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TD-119: rendered pixels become crisp sprite pixels; the generated art is deterministic; the record reads back. */
class PixelArtTest {
    private static final int RED = 0xFF0000FF;
    private static final int CLEAR = 0;

    @Test
    void shouldShrinkByAveragingCoveredPixelsAndMakeEachOpaqueOrClear() {
        // 4x2 into 2x1: the left block fully red, the right block one red pixel in four
        int[] big = {RED, RED, RED, CLEAR, RED, RED, CLEAR, CLEAR};
        int[] small = PixelArt.shrink(big, 4, 2, 2);
        assertArrayEquals(new int[] {RED, CLEAR}, small);
        assertThrows(IllegalArgumentException.class, () -> PixelArt.shrink(big, 4, 2, 3));
    }

    @Test
    void shouldOutlineTheShapeAndPosterizeItsColours() {
        int[] dot = new int[9];
        dot[4] = PixelArt.rgba(130, 7, 250, 255);
        int[] outlined = PixelArt.outline(dot, 3, 3, PixelArt.OUTLINE);
        assertEquals(PixelArt.OUTLINE, outlined[1], "above");
        assertEquals(PixelArt.OUTLINE, outlined[3], "left");
        assertEquals(CLEAR, outlined[0], "corners are not outline");
        PixelArt.posterize(outlined, 3);
        assertEquals(PixelArt.rgba(128, 0, 255, 255), outlined[4], "three shades: 0, 128, 255");
        PixelArt.tint(outlined, 0xFFFFFFFF, 1f);
        assertEquals(0xFFFFFFFF, outlined[4]);
        assertEquals(CLEAR, outlined[0], "clear pixels stay clear");
    }

    @Test
    void shouldDrawOneGroundTileForEachNeighbourMaskTheSameEveryTime() {
        SpriteDocument tiles = GeneratedArt.groundTiles(GeneratedArt.MEADOW);
        assertEquals(AutoTileRule.VARIANTS, tiles.getFrameCount());
        assertEquals(GeneratedArt.TILE_PIXELS, tiles.getWidth());
        AutoTileRule rule = GeneratedArt.groundRule();
        assertEquals(1, rule.tileFor(0));
        assertEquals(AutoTileRule.VARIANTS, rule.tileFor(AutoTileRule.VARIANTS - 1));
        int open = 0;
        int covered = AutoTileRule.NORTH;
        assertEquals(GeneratedArt.MEADOW.grassLight(), tiles.getPixel(0, open, 5, 1), "an open top grows grass");
        assertNotEquals(GeneratedArt.MEADOW.grassLight(), tiles.getPixel(0, covered | AutoTileRule.EAST | AutoTileRule.SOUTH
            | AutoTileRule.WEST, 5, 1), "a covered tile is earth");
        assertArrayEquals(tiles.flatten(3), GeneratedArt.groundTiles(GeneratedArt.MEADOW).flatten(3), "deterministic");

        SpriteDocument hills = GeneratedArt.hills(new int[] {1, 5, 10}, 10, 0x336633FF);
        assertEquals(CLEAR, hills.getPixel(0, 0, 0, 0), "a low column leaves the sky above it");
        assertEquals(0x336633FF, hills.getPixel(0, 0, 2, 9), "a column is filled from the bottom");
    }

    @Test
    void shouldWriteAndReadTheConversionRecord() throws Exception {
        ConversionRecord record = new ConversionRecord("samples/a.json", "abc", "platformer", "2d", "converted/a/a.json",
            List.of(new ConversionRecord.Item("Oak", ConversionRecord.Outcome.BACKGROUND, "behind")),
            Map.of("converted/a/sprites/oak.sprite", List.of("models/oak.glb")));
        ConversionRecord read = ConversionRecord.fromJson(record.toJson());
        assertEquals(record, read);
        assertEquals(1, read.itemsWith(ConversionRecord.Outcome.BACKGROUND).size());
        assertThrows(IOException.class, () -> ConversionRecord.fromJson("{\"kind\":\"scene\"}"));
        assertTrue(PlatformerConversion.jumpReach() > 200f, "a Platformer + 2D jump reaches about 215 pixels");
    }
}
