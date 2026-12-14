package io.github.ldev22live.gdxunity.editor.core.convert;

import io.github.ldev22live.gdxunity.engine.sprite.SpriteDocument;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteFile;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Saves a conversion into a project (TD-119): always into a new folder under {@value #CONVERTED_FOLDER}, never over an existing
 * file and never into the source scene's folder, so the source and every earlier conversion stay as they are. Headless.
 */
public final class ConversionWriter {
    /** The project folder conversions go in, relative to the project's assets. */
    public static final String CONVERTED_FOLDER = "converted";
    /** Highest number tried for a free folder name before giving up. */
    private static final int MAX_NUMBERED_FOLDERS = 999;

    private ConversionWriter() {
    }

    /**
     * A folder for a conversion of {@code sourcePath} that does not exist yet, relative to {@code assetsRoot}:
     * {@code converted/<source>-<genre>-<mode>}, then with " 2", " 3" and so on.
     *
     * @throws IOException when every numbered name is taken
     */
    public static String freeFolder(File assetsRoot, String sourcePath, String genre, String mode) throws IOException {
        Objects.requireNonNull(assetsRoot, "assetsRoot cannot be null");
        String base = CONVERTED_FOLDER + "/" + PlatformerConversion.slug(PlatformerConversion.fileStem(sourcePath)) + "-"
            + PlatformerConversion.slug(genre) + "-" + PlatformerConversion.slug(mode);
        if (!new File(assetsRoot, base).exists()) {
            return base;
        }
        for (int n = 2; n <= MAX_NUMBERED_FOLDERS; n++) {
            String numbered = base + "-" + n;
            if (!new File(assetsRoot, numbered).exists()) {
                return numbered;
            }
        }
        throw new IOException("No free folder for another conversion of " + sourcePath + " under " + CONVERTED_FOLDER);
    }

    /**
     * Writes the sprites, the scene ({@code sceneJson}, the result's scene as the editor saves it) and the record.
     *
     * @return the scene file written
     * @throws IOException when a file already exists or cannot be written
     */
    public static File write(File assetsRoot, PlatformerConversion.Result result, String sceneJson) throws IOException {
        Objects.requireNonNull(assetsRoot, "assetsRoot cannot be null");
        Objects.requireNonNull(result, "result cannot be null");
        Objects.requireNonNull(sceneJson, "sceneJson cannot be null");
        if (!result.scenePath().startsWith(CONVERTED_FOLDER + "/")) {
            throw new IOException("A conversion is written under " + CONVERTED_FOLDER + "/, not " + result.scenePath());
        }
        for (Map.Entry<String, SpriteDocument> sprite : result.sprites().entrySet()) {
            writeNew(new File(assetsRoot, sprite.getKey()), SpriteFile.write(sprite.getValue()));
        }
        File scene = new File(assetsRoot, result.scenePath());
        writeNew(scene, sceneJson);
        writeNew(new File(scene.getParentFile(), ConversionRecord.FILE_NAME), result.record().toJson());
        return scene;
    }

    private static void writeNew(File file, String text) throws IOException {
        if (file.exists()) {
            throw new IOException("Will not overwrite " + file + ": a conversion only writes new files");
        }
        Files.createDirectories(file.getParentFile().toPath());
        Files.writeString(file.toPath(), text, StandardCharsets.UTF_8);
    }

    /**
     * The record next to {@code sceneFile}, when the scene was made by a conversion.
     *
     * @throws IOException when there is a record that cannot be read
     */
    public static Optional<ConversionRecord> recordOf(File sceneFile) throws IOException {
        Objects.requireNonNull(sceneFile, "sceneFile cannot be null");
        File record = new File(sceneFile.getParentFile(), ConversionRecord.FILE_NAME);
        if (!record.isFile()) {
            return Optional.empty();
        }
        ConversionRecord read = ConversionRecord.fromJson(Files.readString(record.toPath(), StandardCharsets.UTF_8));
        return read.scene().endsWith("/" + sceneFile.getName()) || read.scene().equals(sceneFile.getName())
            ? Optional.of(read) : Optional.empty();
    }

    /** The SHA-256 of a file, as hex. */
    public static String sha256(Path file) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is missing from this Java runtime", e);
        }
    }
}
