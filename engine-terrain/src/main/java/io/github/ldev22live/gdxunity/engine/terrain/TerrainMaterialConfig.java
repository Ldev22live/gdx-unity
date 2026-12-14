package io.github.ldev22live.gdxunity.engine.terrain;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Optional PBR surface material configuration for a {@link Terrain} (TD-113, V03).
 *
 * <p>All fields have defaults that preserve existing {@code .terrain} version 1 appearance and file bytes:
 * {@link TerrainIO} omits the {@code materials} block whenever {@link #isDefault()} is true.
 * Per-surface {@code .material} overrides allow replacing procedural ground textures with licensed
 * {@code engine-material} assets (e.g., Poly Haven or ambientCG packs) without changing the terrain format.
 */
public final class TerrainMaterialConfig {
    /** Default world-space repeat distance of one ground texture tile, in scene units. */
    public static final float DEFAULT_WORLD_TILE_SIZE = 256f;
    /** Minimum allowed world-space tile size, in scene units. */
    public static final float MIN_WORLD_TILE_SIZE = 1f;
    /** Maximum allowed world-space tile size, in scene units. */
    public static final float MAX_WORLD_TILE_SIZE = 100_000f;
    /** Default triplanar blending sharpness on steep cliffs. */
    public static final float DEFAULT_TRIPLANAR_SHARPNESS = 4f;
    /** Default normal-map strength multiplier (0 = flat vertex normals, 1 = full normal detail). */
    public static final float DEFAULT_NORMAL_STRENGTH = 1f;
    /** Default normal.y below which steep ground begins blending toward rock. */
    public static final float DEFAULT_SLOPE_ROCK_START = 0.85f;
    /** Default normal.y at which steep ground reaches full rock blend. */
    public static final float DEFAULT_SLOPE_ROCK_FULL = 0.65f;

    /** Default configuration: world tile 256, triplanar sharpness 4, normal strength 1, standard slope thresholds, no overrides. */
    public static final TerrainMaterialConfig DEFAULT = new TerrainMaterialConfig(
        DEFAULT_WORLD_TILE_SIZE,
        DEFAULT_TRIPLANAR_SHARPNESS,
        DEFAULT_NORMAL_STRENGTH,
        DEFAULT_SLOPE_ROCK_START,
        DEFAULT_SLOPE_ROCK_FULL,
        Map.of()
    );

    private final float worldTileSize;
    private final float triplanarSharpness;
    private final float normalStrength;
    private final float slopeRockStart;
    private final float slopeRockFull;
    private final Map<Surface, String> materialPaths;

    /**
     * Creates a validated terrain material configuration.
     *
     * @param worldTileSize      world units per texture tile repeat ({@value #MIN_WORLD_TILE_SIZE}..{@value #MAX_WORLD_TILE_SIZE})
     * @param triplanarSharpness cliff triplanar blending sharpness (1..16)
     * @param normalStrength     normal-map perturbation strength (0..2)
     * @param slopeRockStart     normal.y where steep rock blend begins (0..1, strictly above {@code slopeRockFull})
     * @param slopeRockFull      normal.y where steep rock blend reaches full strength (0..1)
     * @param materialPaths      optional project-relative {@code .material} path overrides per non-AUTO {@link Surface}
     */
    public TerrainMaterialConfig(float worldTileSize, float triplanarSharpness, float normalStrength,
                                 float slopeRockStart, float slopeRockFull, Map<Surface, String> materialPaths) {
        if (!Float.isFinite(worldTileSize) || worldTileSize < MIN_WORLD_TILE_SIZE || worldTileSize > MAX_WORLD_TILE_SIZE) {
            throw new IllegalArgumentException("worldTileSize must be " + MIN_WORLD_TILE_SIZE + " to " + MAX_WORLD_TILE_SIZE + ": " + worldTileSize);
        }
        if (!Float.isFinite(triplanarSharpness) || triplanarSharpness < 1f || triplanarSharpness > 16f) {
            throw new IllegalArgumentException("triplanarSharpness must be 1 to 16: " + triplanarSharpness);
        }
        if (!Float.isFinite(normalStrength) || normalStrength < 0f || normalStrength > 2f) {
            throw new IllegalArgumentException("normalStrength must be 0 to 2: " + normalStrength);
        }
        if (!Float.isFinite(slopeRockStart) || !Float.isFinite(slopeRockFull)
            || slopeRockFull < 0f || slopeRockStart > 1f || slopeRockStart <= slopeRockFull) {
            throw new IllegalArgumentException("slopeRock thresholds must satisfy 0 <= full < start <= 1: full="
                + slopeRockFull + ", start=" + slopeRockStart);
        }
        Objects.requireNonNull(materialPaths, "materialPaths cannot be null");
        EnumMap<Surface, String> copy = new EnumMap<>(Surface.class);
        for (Map.Entry<Surface, String> entry : materialPaths.entrySet()) {
            Surface surface = Objects.requireNonNull(entry.getKey(), "surface key cannot be null");
            if (surface == Surface.AUTO) {
                throw new IllegalArgumentException("AUTO cannot carry a material override");
            }
            String path = entry.getValue();
            if (path != null && !path.isBlank()) {
                copy.put(surface, path.trim().replace('\\', '/'));
            }
        }
        this.worldTileSize = worldTileSize;
        this.triplanarSharpness = triplanarSharpness;
        this.normalStrength = normalStrength;
        this.slopeRockStart = slopeRockStart;
        this.slopeRockFull = slopeRockFull;
        this.materialPaths = copy.isEmpty() ? Map.of() : Collections.unmodifiableMap(copy);
    }

    /** World units per ground texture repeat. */
    public float getWorldTileSize() {
        return worldTileSize;
    }

    /** Steep-slope triplanar blending sharpness. */
    public float getTriplanarSharpness() {
        return triplanarSharpness;
    }

    /** Normal-map intensity multiplier (0..2). */
    public float getNormalStrength() {
        return normalStrength;
    }

    /** Normal.y where slope-driven rock transition starts. */
    public float getSlopeRockStart() {
        return slopeRockStart;
    }

    /** Normal.y where slope-driven rock transition reaches full strength. */
    public float getSlopeRockFull() {
        return slopeRockFull;
    }

    /** Unmodifiable map of optional {@code .material} asset path overrides keyed by non-AUTO {@link Surface}. */
    public Map<Surface, String> getMaterialPaths() {
        return materialPaths;
    }

    /** Optional {@code .material} asset path for {@code surface}, or empty string when using the built-in PBR set. */
    public String getMaterialPath(Surface surface) {
        Objects.requireNonNull(surface, "surface cannot be null");
        return materialPaths.getOrDefault(surface, "");
    }

    /** Returns a copy with {@code worldTileSize} updated. */
    public TerrainMaterialConfig withWorldTileSize(float worldTileSize) {
        return new TerrainMaterialConfig(worldTileSize, triplanarSharpness, normalStrength, slopeRockStart, slopeRockFull, materialPaths);
    }

    /** Returns a copy with {@code normalStrength} updated. */
    public TerrainMaterialConfig withNormalStrength(float normalStrength) {
        return new TerrainMaterialConfig(worldTileSize, triplanarSharpness, normalStrength, slopeRockStart, slopeRockFull, materialPaths);
    }

    /** Returns a copy with {@code surface}'s optional {@code .material} override set (or cleared if null/blank). */
    public TerrainMaterialConfig withMaterialPath(Surface surface, String path) {
        Objects.requireNonNull(surface, "surface cannot be null");
        if (surface == Surface.AUTO) {
            throw new IllegalArgumentException("AUTO cannot carry a material override");
        }
        EnumMap<Surface, String> next = new EnumMap<>(Surface.class);
        next.putAll(materialPaths);
        if (path == null || path.isBlank()) {
            next.remove(surface);
        } else {
            next.put(surface, path.trim().replace('\\', '/'));
        }
        return new TerrainMaterialConfig(worldTileSize, triplanarSharpness, normalStrength, slopeRockStart, slopeRockFull, next);
    }

    /** True when every setting matches {@link #DEFAULT} (so {@link TerrainIO} omits the optional {@code materials} block). */
    public boolean isDefault() {
        return Float.compare(worldTileSize, DEFAULT_WORLD_TILE_SIZE) == 0
            && Float.compare(triplanarSharpness, DEFAULT_TRIPLANAR_SHARPNESS) == 0
            && Float.compare(normalStrength, DEFAULT_NORMAL_STRENGTH) == 0
            && Float.compare(slopeRockStart, DEFAULT_SLOPE_ROCK_START) == 0
            && Float.compare(slopeRockFull, DEFAULT_SLOPE_ROCK_FULL) == 0
            && materialPaths.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TerrainMaterialConfig that)) return false;
        return Float.compare(worldTileSize, that.worldTileSize) == 0
            && Float.compare(triplanarSharpness, that.triplanarSharpness) == 0
            && Float.compare(normalStrength, that.normalStrength) == 0
            && Float.compare(slopeRockStart, that.slopeRockStart) == 0
            && Float.compare(slopeRockFull, that.slopeRockFull) == 0
            && materialPaths.equals(that.materialPaths);
    }

    @Override
    public int hashCode() {
        return Objects.hash(worldTileSize, triplanarSharpness, normalStrength, slopeRockStart, slopeRockFull, materialPaths);
    }
}
