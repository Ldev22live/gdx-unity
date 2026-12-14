package io.github.ldev22live.gdxunity.engine.terrain;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * V03 (TD-113): verifies brush falloff mathematics, {@link TerrainMaterialConfig} validation,
 * {@code .terrain} version 1 backward compatibility, deterministic serialization, and unknown-field preservation.
 */
class TerrainMaterialAndFalloffTest {

    @Test
    void shouldValidateBrushFalloffAndApplyHardPlateauOrSmoothEdge() {
        TerrainBrush brush = new TerrainBrush();
        assertEquals(TerrainBrush.DEFAULT_FALLOFF, brush.getFalloff(), 1e-6f);

        brush.setFalloff(0f);
        assertEquals(0f, brush.getFalloff(), 1e-6f);
        assertEquals(0f, brush.copy().getFalloff(), 1e-6f);

        assertThrows(IllegalArgumentException.class, () -> brush.setFalloff(-0.1f));
        assertThrows(IllegalArgumentException.class, () -> brush.setFalloff(1.1f));
        assertThrows(IllegalArgumentException.class, () -> brush.setFalloff(Float.NaN));

        // Hard edge (falloff=0): full weight everywhere inside radius, 0 outside
        assertEquals(1f, TerrainStroke.weight(80f, 0f, 100f, 0f), 1e-6f);
        assertEquals(0f, TerrainStroke.weight(100f, 0f, 100f, 0f), 1e-6f);

        // Half falloff (falloff=0.5): flat plateau inside 50, smooth taper from 50 to 100
        assertEquals(1f, TerrainStroke.weight(45f, 0f, 100f, 0.5f), 1e-6f);
        float mid = TerrainStroke.weight(75f, 0f, 100f, 0.5f);
        assertEquals(0.5f, mid, 1e-5f);

        // Full falloff (falloff=1.0): matches exact pre-V03 smoothstep curve
        float fullMid = TerrainStroke.weight(50f, 0f, 100f, 1.0f);
        assertEquals(0.5f, fullMid, 1e-5f);
        assertTrue(TerrainStroke.weight(45f, 0f, 100f, 0.5f) > TerrainStroke.weight(45f, 0f, 100f, 1.0f));
    }

    @Test
    void shouldOmitDefaultMaterialsInVersion1JsonAndRoundTripCustomMaterialsAndUnknownFields() {
        Terrain defaultTerrain = new Terrain(5, 5, 10f);
        defaultTerrain.setName("Plain");
        String defaultJson = TerrainIO.toJson(defaultTerrain);
        assertTrue(defaultJson.contains("\"version\": 1"));
        assertFalse(defaultJson.contains("\"materials\""), "default material config must be omitted for v1 byte compatibility");
        assertEquals(defaultJson, TerrainIO.toJson(TerrainIO.fromJson(defaultJson)), "deterministic serialization");

        // Custom material config + material overrides
        TerrainMaterialConfig custom = TerrainMaterialConfig.DEFAULT
            .withWorldTileSize(192f)
            .withNormalStrength(1.25f)
            .withMaterialPath(Surface.ROCK, "materials/RockyTerrain02.material")
            .withMaterialPath(Surface.GRASS, "materials/Meadow.material");
        assertFalse(custom.isDefault());

        Terrain customTerrain = new Terrain(5, 5, 10f);
        customTerrain.setName("PBR Valley");
        customTerrain.setMaterialConfig(custom);
        customTerrain.setPreservedField("futureV04Biome", "{\"id\":\"alpine\",\"fog\":0.4}");

        String customJson = TerrainIO.toJson(customTerrain);
        assertTrue(customJson.contains("\"version\": 1"));
        assertTrue(customJson.contains("\"materials\""));
        assertTrue(customJson.contains("\"worldTileSize\": 192.0"));
        assertTrue(customJson.contains("\"GRASS\": \"materials/Meadow.material\""));
        assertTrue(customJson.contains("\"ROCK\": \"materials/RockyTerrain02.material\""));
        assertTrue(customJson.contains("\"futureV04Biome\""));

        Terrain reloaded = TerrainIO.fromJson(customJson);
        assertEquals(custom, reloaded.getMaterialConfig());
        assertEquals("{\"id\":\"alpine\",\"fog\":0.4}", reloaded.getPreservedFields().get("futureV04Biome"));
        assertEquals(customJson, TerrainIO.toJson(reloaded), "re-serialized terrain is byte-for-byte deterministic");
    }

    @Test
    void shouldRejectInvalidTerrainMaterialConfigurationsStrictly() {
        assertThrows(IllegalArgumentException.class, () -> TerrainMaterialConfig.DEFAULT.withWorldTileSize(0f));
        assertThrows(IllegalArgumentException.class, () -> TerrainMaterialConfig.DEFAULT.withNormalStrength(3f));
        assertThrows(IllegalArgumentException.class, () -> TerrainMaterialConfig.DEFAULT.withMaterialPath(Surface.AUTO, "materials/a.material"));
        assertThrows(IllegalArgumentException.class, () -> new TerrainMaterialConfig(256f, 4f, 1f, 0.5f, 0.6f, Map.of()));

        Terrain t = new Terrain(3, 3, 10f);
        String badJson = TerrainIO.toJson(t).replace("\n}", ",\n  \"materials\": {\"worldTileSize\": -5}\n}");
        assertThrows(TerrainFormatException.class, () -> TerrainIO.fromJson(badJson));
    }
}
