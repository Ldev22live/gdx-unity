package io.github.ldev22live.gdxunity.editor.core.project;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import io.github.ldev22live.gdxunity.engine.core.asset.ThirdPartyManifest;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * What the World strip's palette shows for each prefab it offers (roadmap M2b.3): a name, a group (Trees, Rocks, Plants, Buildings),
 * a thumbnail and where its files come from, so a person can search, filter and see the licence before placing. Headless; the editor
 * draws it.
 *
 * <p><b>Groups</b> come from the prefab's folder (Buildings, Characters) or its name: tree, pine, oak, palm or fir is a tree; rock,
 * boulder, stone or cliff a rock; bush, plant, flower, fern, grass, shrub or mushroom a plant; anything else Other.
 * <b>Thumbnails</b> are the {@code .png} beside the prefab with the same name ({@code tools/make_palette_thumbnails.py} renders them).
 * <b>Licences</b> come from the project's {@code licenses/manifest.json} for the files the prefab uses (TD-094); a prefab that uses no
 * recorded file is made in urGameForge.
 *
 * <p><b>Palette entries</b> (CART-006): a prefab may have a {@code <Name>.palette.json} beside it, written by
 * {@code tools/make_library_prefabs.py} from the files it places: its group within Characters (Players, NPCs, Enemies, Animals,
 * Creatures) or Buildings (Houses, Shops, Medieval, Towers &amp; castles, Modern, Modular), 2D, 2.5D or 3D, the clips its model plays
 * and its size in metres. Its {@link Details} are read from that; a prefab without one has its group from its folder or name as
 * above, 3D or 2D from its components, and the clip it is set to play. A palette folder may also list models that cannot be offered,
 * with the reason ({@code unsupported.json}, {@link #unsupported}), so the palette names them instead of hiding them.
 */
public final class ObjectPalette {
    /** What a prefab made only of urGameForge's own shapes and files says about its licence. */
    public static final String MADE_IN_URGAMEFORGE = "Made in urGameForge (no third-party files)";
    private static final String PREFAB_EXTENSION = ".prefab";
    private static final String THUMBNAIL_EXTENSION = ".png";
    /** The palette entry beside a prefab, with the prefab's name (CART-006). */
    public static final String PALETTE_ENTRY_EXTENSION = ".palette.json";
    /** The list of models a palette folder cannot offer, in that folder (CART-006). */
    public static final String UNSUPPORTED_FILE = "unsupported.json";
    /** The group of the models a palette folder cannot offer; shown last. */
    public static final String NOT_SUPPORTED_GROUP = "Not supported";
    /** The groups of the Characters and Buildings palettes in the order they are shown; any other group follows by name. */
    public static final List<String> GROUP_ORDER = List.of("Players", "NPCs", "Enemies", "Animals", "Creatures", "Gameplay",
        "Houses", "Shops", "Medieval", "Towers & castles", "Modern", "Modular");
    private static final String PALETTE_ENTRY_KIND = "palette-entry";
    private static final String UNSUPPORTED_KIND = "palette-unsupported";
    private static final String PREFAB_KIND = "prefab";
    private static final String DIMENSION_2D = "2D";
    private static final String DIMENSION_3D = "3D";
    /** Components that make a prefab 2D: it is drawn as sprites or tiles. */
    private static final Set<String> SPRITE_COMPONENTS = Set.of("SpriteRendererComponent", "SpriteAnimatorComponent", "TilemapComponent");
    /** Components that make a prefab 3D: it is drawn as models or shapes. */
    private static final Set<String> MODEL_COMPONENTS = Set.of("ModelComponent", "MeshPrimitiveComponent");
    private static final int SIZE_AXES = 3;

    /** A palette group, in the order the palette shows them. */
    public enum Category {
        TREES("Trees", List.of("tree", "pine", "oak", "palm", "fir")),
        ROCKS("Rocks", List.of("rock", "boulder", "stone", "cliff")),
        PLANTS("Plants", List.of("bush", "plant", "flower", "fern", "grass", "shrub", "mushroom")),
        BUILDINGS("Buildings", List.of()),
        CHARACTERS("Characters", List.of()),
        OTHER("Other", List.of());

        private final String label;
        private final List<String> words;

        Category(String label, List<String> words) {
            this.label = label;
            this.words = words;
        }

        /** The group's name as the palette shows it. */
        public String label() {
            return label;
        }
    }

    /**
     * What the palette says about a prefab beyond its name (CART-006).
     *
     * @param group       its group within the palette (Players, Houses...; Trees, Rocks... for objects)
     * @param dimension   "2D", "2.5D" or "3D", or an empty string when it draws nothing
     * @param animations  the clips its model plays, empty for a static one
     * @param sizeMetres  its size in metres (x, y, z), or empty when not known
     * @param model       the first model it places, project relative, or an empty string (shown in the larger preview)
     * @param unsupported why it cannot be placed, or an empty string when it can
     */
    public record Details(String group, String dimension, List<String> animations, List<Float> sizeMetres, String model,
                          String unsupported) {
        public Details {
            Objects.requireNonNull(group, "group cannot be null");
            Objects.requireNonNull(dimension, "dimension cannot be null");
            animations = List.copyOf(Objects.requireNonNull(animations, "animations cannot be null"));
            sizeMetres = List.copyOf(Objects.requireNonNull(sizeMetres, "sizeMetres cannot be null"));
            Objects.requireNonNull(model, "model cannot be null");
            Objects.requireNonNull(unsupported, "unsupported cannot be null");
            if (!sizeMetres.isEmpty() && sizeMetres.size() != SIZE_AXES) {
                throw new IllegalArgumentException("A size has three axes, not " + sizeMetres);
            }
        }

        /** Whether it can be placed. */
        public boolean placeable() {
            return unsupported.isEmpty();
        }

        /** Whether its model plays clips. */
        public boolean animated() {
            return !animations.isEmpty();
        }

        /** "1.3 × 1.7 × 0.9 m", or an empty string when the size is not known. */
        public String sizeText() {
            if (sizeMetres.isEmpty()) {
                return "";
            }
            return String.format(Locale.ROOT, "%.1f × %.1f × %.1f m", sizeMetres.get(0), sizeMetres.get(1), sizeMetres.get(2));
        }

        /** The one line a tile shows under its name: "3D · animated", "3D · static" or "Not supported". */
        public String badge() {
            if (!placeable()) {
                return NOT_SUPPORTED_GROUP;
            }
            String motion = animated() ? "animated" : "static";
            return dimension.isEmpty() ? motion : dimension + " · " + motion;
        }

        /** "Players · 3D · animated (Idle, Walk) · 1.3 × 1.7 × 0.9 m", or the reason it cannot be placed. */
        public String summary() {
            if (!placeable()) {
                return unsupported;
            }
            List<String> parts = new ArrayList<>();
            parts.add(group);
            if (!dimension.isEmpty()) {
                parts.add(dimension);
            }
            parts.add(animated() ? "animated (" + String.join(", ", animations) + ")" : "static");
            if (!sizeMetres.isEmpty()) {
                parts.add(sizeText());
            }
            return String.join(" · ", parts);
        }
    }

    /**
     * One prefab as the palette shows it.
     *
     * @param path      the prefab, project relative (for an entry of {@link #unsupported}, its archive, which cannot be placed)
     * @param label     its name (the file name without {@code .prefab})
     * @param category  its palette (Trees, Rocks, Plants, Buildings, Characters, Other)
     * @param thumbnail the project-relative thumbnail, or an empty string when it has none
     * @param licence   where its files come from, in one line
     * @param details   its group, 2D or 3D, clips, size and whether it can be placed
     */
    public record Item(String path, String label, Category category, String thumbnail, String licence, Details details) {
        public Item {
            Objects.requireNonNull(path, "path cannot be null");
            Objects.requireNonNull(label, "label cannot be null");
            Objects.requireNonNull(category, "category cannot be null");
            Objects.requireNonNull(thumbnail, "thumbnail cannot be null");
            Objects.requireNonNull(licence, "licence cannot be null");
            Objects.requireNonNull(details, "details cannot be null");
        }

        /** An item with no palette entry: its group is its category, nothing else is known. */
        public Item(String path, String label, Category category, String thumbnail, String licence) {
            this(path, label, category, thumbnail, licence, new Details(category.label(), "", List.of(), List.of(), "", ""));
        }

        /** Its group within the palette (see {@link Details#group()}). */
        public String group() {
            return details.group();
        }

        /** True when every word of {@code query} is in its name, category or group (ignoring case); a blank query matches everything. */
        public boolean matches(String query) {
            if (query == null || query.isBlank()) {
                return true;
            }
            String text = (label + " " + category.label() + " " + details.group()).toLowerCase(Locale.ROOT);
            for (String word : query.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
                if (!text.contains(word)) {
                    return false;
                }
            }
            return true;
        }
    }

    private ObjectPalette() { }

    /**
     * Describes each prefab of {@code prefabPaths}, in their order.
     *
     * @throws IOException if the licence manifest or a prefab cannot be read
     */
    public static List<Item> describe(File assetRoot, List<String> prefabPaths) throws IOException {
        Objects.requireNonNull(assetRoot, "assetRoot cannot be null");
        Objects.requireNonNull(prefabPaths, "prefabPaths cannot be null");
        Path root = assetRoot.toPath().toAbsolutePath().normalize();
        ThirdPartyManifest manifest = ThirdPartyManifest.read(assetRoot);
        List<Item> items = new ArrayList<>();
        for (String path : prefabPaths) {
            String name = path.substring(path.lastIndexOf('/') + 1);
            String label = name.toLowerCase(Locale.ROOT).endsWith(PREFAB_EXTENSION)
                ? name.substring(0, name.length() - PREFAB_EXTENSION.length()) : name;
            String thumbnail = path.substring(0, path.length() - (name.length() - label.length())) + THUMBNAIL_EXTENSION;
            Category category = categoryOf(path, label);
            String base = path.substring(0, path.length() - (name.length() - label.length()));
            items.add(new Item(path, label, category, new File(assetRoot, thumbnail).isFile() ? thumbnail : "",
                licenceOf(manifest, TemplateProject.findDependencies(root, path)),
                detailsOf(root, path, base + PALETTE_ENTRY_EXTENSION, category)));
        }
        return items;
    }

    /**
     * The models a palette folder cannot offer, as items that cannot be placed (group {@link #NOT_SUPPORTED_GROUP}, with the reason):
     * read from {@code <folder>/unsupported.json} under {@code assetRoot}; empty when there is none.
     *
     * @param folder a palette folder, project relative ({@link StarterPalette#CHARACTER_FOLDER}...)
     * @throws IOException if the list cannot be read or is not one
     */
    public static List<Item> unsupported(File assetRoot, String folder) throws IOException {
        Objects.requireNonNull(assetRoot, "assetRoot cannot be null");
        Objects.requireNonNull(folder, "folder cannot be null");
        Path file = assetRoot.toPath().resolve(folder).resolve(UNSUPPORTED_FILE);
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        JsonValue list = readJson(file, UNSUPPORTED_KIND);
        Category category = categoryOf(folder + "/", "");
        List<Item> items = new ArrayList<>();
        for (JsonValue entry : children(list.get("entries"))) {
            String archive = entry.getString("archive");
            List<String> models = new ArrayList<>();
            for (JsonValue model : children(entry.get("models"))) {
                models.add(model.asString());
            }
            String licence = "In " + archive + (models.isEmpty() ? "" : ": " + String.join(", ", models));
            items.add(new Item(archive, entry.getString("name"), category, "", licence,
                new Details(NOT_SUPPORTED_GROUP, "", List.of(), List.of(), "", entry.getString("reason"))));
        }
        return items;
    }

    /** The groups {@code items} fall into: the categories' and {@link #GROUP_ORDER} first, then any other by name, unsupported last. */
    public static List<String> groups(List<Item> items) {
        Objects.requireNonNull(items, "items cannot be null");
        Set<String> present = new LinkedHashSet<>();
        items.forEach(item -> present.add(item.group()));
        List<String> ordered = new ArrayList<>();
        for (Category category : Category.values()) {
            if (present.remove(category.label())) {
                ordered.add(category.label());
            }
        }
        for (String group : GROUP_ORDER) {
            if (present.remove(group)) {
                ordered.add(group);
            }
        }
        boolean unsupported = present.remove(NOT_SUPPORTED_GROUP);
        present.stream().sorted(Comparator.naturalOrder()).forEach(ordered::add);
        if (unsupported) {
            ordered.add(NOT_SUPPORTED_GROUP);
        }
        return ordered;
    }

    /** The items in {@code group} (all of them for null) that match {@code query}, in their order. */
    public static List<Item> filterGroup(List<Item> items, String group, String query) {
        Objects.requireNonNull(items, "items cannot be null");
        return items.stream().filter(item -> group == null || item.group().equals(group)).filter(item -> item.matches(query)).toList();
    }

    /** A prefab's details: from its palette entry when it has one, otherwise from the prefab itself. */
    private static Details detailsOf(Path root, String prefabPath, String entryPath, Category category) throws IOException {
        JsonValue prefab = readJson(root.resolve(prefabPath), PREFAB_KIND);
        String model = "";
        String clip = "";
        boolean sprites = false;
        boolean models = false;
        for (JsonValue entity : children(prefab.get("entities"))) {
            for (JsonValue component : children(entity.get("components"))) {
                String type = component.getString("type", "");
                sprites |= SPRITE_COMPONENTS.contains(type);
                models |= MODEL_COMPONENTS.contains(type);
                JsonValue data = component.get("data");
                if ("ModelComponent".equals(type) && model.isEmpty() && data != null) {
                    model = data.getString("model", "");
                    clip = data.getString("animation", "");
                }
            }
        }
        Path entryFile = root.resolve(entryPath);
        if (!Files.isRegularFile(entryFile)) {
            String dimension = models ? DIMENSION_3D : sprites ? DIMENSION_2D : "";
            return new Details(category.label(), dimension, clip.isBlank() ? List.of() : List.of(clip), List.of(), model, "");
        }
        JsonValue entry = readJson(entryFile, PALETTE_ENTRY_KIND);
        List<String> animations = new ArrayList<>();
        for (JsonValue clipName : children(entry.get("animations"))) {
            animations.add(clipName.asString());
        }
        List<Float> size = new ArrayList<>();
        for (JsonValue axis : children(entry.get("sizeMetres"))) {
            size.add(axis.asFloat());
        }
        if (!size.isEmpty() && size.size() != SIZE_AXES) {
            throw new IOException(entryPath + ": sizeMetres has " + size.size() + " values, not " + SIZE_AXES);
        }
        return new Details(entry.getString("group", category.label()), entry.getString("dimension", ""), animations, size, model, "");
    }

    /** The children of a JSON array or object; none for null or a JSON null. */
    private static List<JsonValue> children(JsonValue value) {
        List<JsonValue> list = new ArrayList<>();
        for (JsonValue child = value == null || value.isNull() ? null : value.child; child != null; child = child.next) {
            list.add(child);
        }
        return list;
    }

    /** Reads a JSON file of the given kind ("prefab", "palette-entry"...). */
    private static JsonValue readJson(Path file, String kind) throws IOException {
        JsonValue value;
        try {
            value = new JsonReader().parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (SerializationException e) {
            throw new IOException(file + " is not valid JSON: " + e.getMessage(), e);
        }
        if (value == null || !kind.equals(value.getString("kind", ""))) {
            throw new IOException(file + " is not a " + kind + " file");
        }
        return value;
    }

    /** The items in {@code category} (all of them for null) that match {@code query}, in their order. */
    public static List<Item> filter(List<Item> items, Category category, String query) {
        Objects.requireNonNull(items, "items cannot be null");
        return items.stream().filter(item -> category == null || item.category() == category).filter(item -> item.matches(query)).toList();
    }

    /** The groups {@code items} fall into, in the palette's order. */
    public static List<Category> categories(List<Item> items) {
        Objects.requireNonNull(items, "items cannot be null");
        return Arrays.stream(Category.values()).filter(c -> items.stream().anyMatch(item -> item.category() == c)).toList();
    }

    /** A prefab's group, from its folder or its name (see the class description). */
    static Category categoryOf(String path, String label) {
        if (path.startsWith(StarterPalette.BUILDING_FOLDER + "/")) {
            return Category.BUILDINGS;
        }
        if (path.startsWith(StarterPalette.CHARACTER_FOLDER + "/")) {
            return Category.CHARACTERS;
        }
        String name = label.toLowerCase(Locale.ROOT);
        for (Category category : Category.values()) {
            if (category.words.stream().anyMatch(name::contains)) {
                return category;
            }
        }
        return Category.OTHER;
    }

    /** "CC0 1.0 · Nature Kit by Kenney (kenney.nl)" for the recorded files among {@code files}, or {@link #MADE_IN_URGAMEFORGE}. */
    static String licenceOf(ThirdPartyManifest manifest, Iterable<String> files) {
        Map<String, ThirdPartyManifest.Entry> sources = new LinkedHashMap<>();
        for (String file : files) {
            manifest.find(file).ifPresent(entry -> sources.putIfAbsent(entry.id(), entry));
        }
        if (sources.isEmpty()) {
            return MADE_IN_URGAMEFORGE;
        }
        List<String> parts = new ArrayList<>();
        Set<String> licences = new TreeSet<>();
        for (ThirdPartyManifest.Entry entry : sources.values()) {
            licences.add(entry.licence().replace("CC0-1.0", "CC0 1.0"));
            String by = entry.authors().isEmpty() ? "" : " by " + String.join(", ", entry.authors());
            parts.add(entry.name() + by + " (" + host(entry.source()) + ")");
        }
        return String.join(", ", licences) + " · " + String.join("; ", parts);
    }

    private static String host(String url) {
        try {
            String host = URI.create(url).getHost();
            return host == null ? url : host.startsWith("www.") ? host.substring(4) : host;
        } catch (IllegalArgumentException e) {
            return url;
        }
    }
}
