package io.github.ldev22live.gdxunity.editor.core.asset;

import io.github.ldev22live.gdxunity.engine.core.asset.AssetMetadata;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Environmental Asset Browser category hierarchy for V06 (TD-112, V06-001).
 *
 * <p>Provides a deterministic hierarchical taxonomy over all project assets without mutating on-disk paths:
 * Vegetation (Trees, Bushes, Grass, Flowers, Reeds &amp; Ferns), Rocks (Stones, Boulders, Cliffs),
 * Buildings (Residential, Commercial, Industrial, Modular), Props (Roads, Bridges, Fences, Street Furniture),
 * Materials, Textures, and Other.
 */
public enum V06AssetCategory {
    ALL("All Assets", null),

    VEGETATION("Vegetation", null),
    VEGETATION_TREES("Trees", VEGETATION),
    VEGETATION_BUSHES("Bushes", VEGETATION),
    VEGETATION_GRASS("Grass", VEGETATION),
    VEGETATION_FLOWERS("Flowers", VEGETATION),
    VEGETATION_REEDS("Reeds & Ferns", VEGETATION),

    ROCKS("Rocks", null),
    ROCKS_STONES("Stones", ROCKS),
    ROCKS_BOULDERS("Boulders", ROCKS),
    ROCKS_CLIFFS("Cliffs", ROCKS),

    BUILDINGS("Buildings", null),
    BUILDINGS_RESIDENTIAL("Residential", BUILDINGS),
    BUILDINGS_COMMERCIAL("Commercial", BUILDINGS),
    BUILDINGS_INDUSTRIAL("Industrial", BUILDINGS),
    BUILDINGS_MODULAR("Modular", BUILDINGS),

    PROPS("Props", null),
    PROPS_ROADS("Roads", PROPS),
    PROPS_BRIDGES("Bridges", PROPS),
    PROPS_FENCES("Fences", PROPS),
    PROPS_STREET_FURNITURE("Street Furniture", PROPS),

    MATERIALS("Materials", null),
    TEXTURES("Textures", null),
    OTHER("Other", null);

    private final String label;
    private final V06AssetCategory parent;

    V06AssetCategory(String label, V06AssetCategory parent) {
        this.label = label;
        this.parent = parent;
    }

    /** Human-readable category label shown in the Asset Browser category tree. */
    public String getLabel() {
        return label;
    }

    /** Parent category, or null for top-level categories. */
    public V06AssetCategory getParent() {
        return parent;
    }

    /** True for top-level categories in the tree. */
    public boolean isTopLevel() {
        return parent == null;
    }

    /** Direct child subcategories of this category (empty for leaf categories). */
    public List<V06AssetCategory> children() {
        List<V06AssetCategory> out = new ArrayList<>();
        for (V06AssetCategory candidate : values()) {
            if (candidate.parent == this) {
                out.add(candidate);
            }
        }
        return List.copyOf(out);
    }

    /** Top-level categories in display order. */
    public static List<V06AssetCategory> topLevel() {
        List<V06AssetCategory> out = new ArrayList<>();
        for (V06AssetCategory candidate : values()) {
            if (candidate.isTopLevel()) {
                out.add(candidate);
            }
        }
        return List.copyOf(out);
    }

    /**
     * Whether an asset classified as {@code leaf} belongs under this filter category.
     * {@link #ALL} matches everything; a parent category matches itself and all of its children.
     */
    public boolean matches(V06AssetCategory leaf) {
        Objects.requireNonNull(leaf, "leaf cannot be null");
        if (this == ALL) {
            return true;
        }
        return leaf == this || leaf.parent == this;
    }

    /** Resolves a category by enum name or display label, ignoring case, spaces, underscores, and hyphens. */
    public static V06AssetCategory find(String text) {
        if (text == null || text.isBlank()) {
            return ALL;
        }
        String key = normalize(text);
        for (V06AssetCategory cat : values()) {
            if (normalize(cat.name()).equals(key) || normalize(cat.label).equals(key)) {
                return cat;
            }
        }
        return null;
    }

    private static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT).replace(" ", "").replace("_", "").replace("-", "").replace("&", "");
    }

    /** Deterministically classifies an asset into its most specific leaf {@link V06AssetCategory}. */
    public static V06AssetCategory classify(AssetMetadata meta) {
        Objects.requireNonNull(meta, "meta cannot be null");
        return classify(meta.getPath(), meta.type());
    }

    /** Deterministically classifies an asset path and {@link AssetType}. */
    public static V06AssetCategory classify(String path, AssetType type) {
        Objects.requireNonNull(path, "path cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        if (type == AssetType.MATERIAL) {
            return MATERIALS;
        }
        if (type == AssetType.TEXTURE) {
            return TEXTURES;
        }
        if (type != AssetType.MODEL && type != AssetType.PREFAB) {
            return OTHER;
        }

        String lower = path.toLowerCase(Locale.ROOT).replace('\\', '/');
        String fileName = lower.substring(lower.lastIndexOf('/') + 1);

        // Props: bridges, fences, roads/paths, street furniture
        if (containsAny(fileName, "bridge")) {
            return PROPS_BRIDGES;
        }
        if (containsAny(fileName, "fence", "chainlink", "barricade")) {
            return PROPS_FENCES;
        }
        if (containsAny(fileName, "road", "path_", "ground_path", "barrier")) {
            return PROPS_ROADS;
        }
        if (containsAny(fileName, "street_lamp", "bench", "hydrant", "trash", "lantern", "sign", "campfire", "fire_pit", "seating", "barrel", "crate", "canoe", "tent", "pot_", "statue")) {
            return PROPS_STREET_FURNITURE;
        }

        // Buildings & modular architecture
        if (containsAny(lower, "building-kit", "building_kit", "prefabs/buildings/")) {
            if (containsAny(fileName, "house", "cottage", "cabin", "apartment", "residential")) {
                return BUILDINGS_RESIDENTIAL;
            }
            if (containsAny(fileName, "shop", "store", "commercial", "market")) {
                return BUILDINGS_COMMERCIAL;
            }
            if (containsAny(fileName, "warehouse", "industrial", "watchtower", "pipe", "gutter", "plating")) {
                return BUILDINGS_INDUSTRIAL;
            }
            return BUILDINGS_MODULAR;
        }
        if (containsAny(fileName, "rollershutter", "industrial", "warehouse", "horror-sci-fi")) {
            return BUILDINGS_INDUSTRIAL;
        }
        if (containsAny(fileName, "house", "cottage", "cabin")) {
            return BUILDINGS_RESIDENTIAL;
        }
        if (containsAny(fileName, "wall", "roof", "door", "window", "stairs", "column", "floor", "ruin")) {
            return BUILDINGS_MODULAR;
        }

        // Rocks & geological formations
        if (containsAny(fileName, "cliff", "cave")) {
            return ROCKS_CLIFFS;
        }
        if (containsAny(fileName, "boulder", "rock_large", "rock_tall", "stone_large", "stone_tall")) {
            return ROCKS_BOULDERS;
        }
        if (containsAny(fileName, "rock", "stone", "gravel")) {
            return ROCKS_STONES;
        }

        // Vegetation
        if (containsAny(fileName, "tree", "oak", "pine", "palm", "fir", "quiver", "jacaranda", "stump", "log", "branch", "trunk", "cactus")) {
            return VEGETATION_TREES;
        }
        if (containsAny(fileName, "bush", "shrub", "rooibos", "plant_", "succulent")) {
            return VEGETATION_BUSHES;
        }
        if (containsAny(fileName, "fern", "reed", "lily", "moss", "hanging_moss")) {
            return VEGETATION_REEDS;
        }
        if (containsAny(fileName, "flower", "crop")) {
            return VEGETATION_FLOWERS;
        }
        if (containsAny(fileName, "grass", "ground_grass", "mushroom")) {
            return VEGETATION_GRASS;
        }

        return OTHER;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
