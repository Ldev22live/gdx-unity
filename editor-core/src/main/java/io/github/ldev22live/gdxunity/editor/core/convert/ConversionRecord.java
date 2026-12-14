package io.github.ldev22live.gdxunity.editor.core.convert;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What a genre conversion did (TD-119), saved next to the scene it made as {@value #FILE_NAME}: the scene it came from and that
 * scene's SHA-256 when it was read (so the original can be found and shown unchanged), the target genre and mode, what became
 * of each part of the source, the assets that are missing, and which source files each made sprite was drawn from.
 *
 * @param source       the source scene, relative to the project's assets
 * @param sourceSha256 the source scene file's SHA-256 when it was converted
 * @param genre        the target genre id
 * @param mode         the target game mode's file value ("2d")
 * @param scene        the scene made, relative to the project's assets
 * @param items        what became of each part, in source order
 * @param sprites      each made sprite (relative path) and the source files it was drawn from (models; the terrain)
 */
public record ConversionRecord(String source, String sourceSha256, String genre, String mode, String scene, List<Item> items,
                               Map<String, List<String>> sprites) {
    /** File name of the record, in the folder of the scene it describes. */
    public static final String FILE_NAME = "conversion.json";
    /** The record's {@code kind}. */
    public static final String KIND = "genre-conversion";
    /** Schema version written and read. */
    public static final int SCHEMA_VERSION = 1;

    /** What became of a part of the source. */
    public enum Outcome {
        /** Made into its 2D counterpart (the player, the ground). */
        CONVERTED,
        /** A solid the player can jump onto. */
        PLATFORM,
        /** Drawn on the play line, behind the player, without collision. */
        SCENERY,
        /** Drawn in a parallax background layer. */
        BACKGROUND,
        /** Left out, with the reason. */
        OMITTED,
        /** Something the 2D game should have that the source has no material for; a stand-in is named. */
        MISSING
    }

    /** What became of one part of the source. */
    public record Item(String name, Outcome outcome, String detail) {
        public Item {
            Objects.requireNonNull(name, "name cannot be null");
            Objects.requireNonNull(outcome, "outcome cannot be null");
            Objects.requireNonNull(detail, "detail cannot be null");
        }
    }

    public ConversionRecord {
        Objects.requireNonNull(source, "source cannot be null");
        Objects.requireNonNull(sourceSha256, "sourceSha256 cannot be null");
        Objects.requireNonNull(genre, "genre cannot be null");
        Objects.requireNonNull(mode, "mode cannot be null");
        Objects.requireNonNull(scene, "scene cannot be null");
        items = List.copyOf(items);
        Map<String, List<String>> copy = new LinkedHashMap<>();
        sprites.forEach((path, from) -> copy.put(path, List.copyOf(from)));
        sprites = Collections.unmodifiableMap(copy);
    }

    /** The items with this outcome. */
    public List<Item> itemsWith(Outcome outcome) {
        return items.stream().filter(item -> item.outcome() == outcome).toList();
    }

    /** The record as JSON text. */
    public String toJson() {
        StringWriter text = new StringWriter();
        Json json = new Json(JsonWriter.OutputType.json);
        json.setWriter(new JsonWriter(text));
        json.writeObjectStart();
        json.writeValue("schemaVersion", SCHEMA_VERSION);
        json.writeValue("kind", KIND);
        json.writeValue("source", source);
        json.writeValue("sourceSha256", sourceSha256);
        json.writeValue("genre", genre);
        json.writeValue("mode", mode);
        json.writeValue("scene", scene);
        json.writeArrayStart("items");
        for (Item item : items) {
            json.writeObjectStart();
            json.writeValue("name", item.name());
            json.writeValue("outcome", item.outcome().name());
            json.writeValue("detail", item.detail());
            json.writeObjectEnd();
        }
        json.writeArrayEnd();
        json.writeArrayStart("sprites");
        for (Map.Entry<String, List<String>> sprite : sprites.entrySet()) {
            json.writeObjectStart();
            json.writeValue("path", sprite.getKey());
            json.writeArrayStart("from");
            for (String from : sprite.getValue()) {
                json.writeValue(from);
            }
            json.writeArrayEnd();
            json.writeObjectEnd();
        }
        json.writeArrayEnd();
        json.writeObjectEnd();
        return new JsonReader().parse(text.toString()).prettyPrint(JsonWriter.OutputType.json, 0) + "\n";
    }

    /**
     * Reads a record written by {@link #toJson}.
     *
     * @throws IOException when the text is not such a record
     */
    public static ConversionRecord fromJson(String text) throws IOException {
        Objects.requireNonNull(text, "text cannot be null");
        try {
            JsonValue root = new JsonReader().parse(text);
            if (root == null || !KIND.equals(root.getString("kind", null)) || root.getInt("schemaVersion", -1) != SCHEMA_VERSION) {
                throw new IOException("not a version " + SCHEMA_VERSION + " " + KIND + " record");
            }
            List<Item> items = new ArrayList<>();
            for (JsonValue item = root.get("items") != null ? root.get("items").child : null; item != null; item = item.next) {
                items.add(new Item(item.getString("name"), Outcome.valueOf(item.getString("outcome")), item.getString("detail")));
            }
            Map<String, List<String>> sprites = new LinkedHashMap<>();
            for (JsonValue sprite = root.get("sprites") != null ? root.get("sprites").child : null; sprite != null;
                 sprite = sprite.next) {
                List<String> from = new ArrayList<>();
                for (JsonValue f = sprite.get("from") != null ? sprite.get("from").child : null; f != null; f = f.next) {
                    from.add(f.asString());
                }
                sprites.put(sprite.getString("path"), from);
            }
            return new ConversionRecord(root.getString("source"), root.getString("sourceSha256"), root.getString("genre"),
                root.getString("mode"), root.getString("scene"), items, sprites);
        } catch (RuntimeException e) {
            throw new IOException("Cannot read the conversion record: " + e.getMessage(), e);
        }
    }
}
