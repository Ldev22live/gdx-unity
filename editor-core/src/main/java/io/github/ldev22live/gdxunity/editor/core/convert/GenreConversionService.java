package io.github.ldev22live.gdxunity.editor.core.convert;

import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.file.SceneFileController;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainLibrary;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * The editor's Convert to 2D Platformer and Open Original Scene (TD-119). Convert reads the open scene's file again (so what is
 * converted is exactly what is saved, never the editor's live copy), converts it, writes the result into a new folder under
 * {@value ConversionWriter#CONVERTED_FOLDER} and opens it; the source file is not written. Open Original opens the scene a
 * converted scene came from and says whether that file is still the one that was converted. Every outcome is a status message.
 */
public final class GenreConversionService {
    private final EditorState editorState;
    private final SceneFileController files;
    private final File assetsRoot;
    private final TerrainLibrary terrains;
    private final ModelSpriteBaker baker;

    public GenreConversionService(EditorState editorState, SceneFileController files, File assetsRoot, TerrainLibrary terrains,
                                  ModelSpriteBaker baker) {
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.files = Objects.requireNonNull(files, "files cannot be null");
        this.assetsRoot = Objects.requireNonNull(assetsRoot, "assetsRoot cannot be null");
        this.terrains = Objects.requireNonNull(terrains, "terrains cannot be null");
        this.baker = Objects.requireNonNull(baker, "baker cannot be null");
    }

    /** Whether Convert to 2D Platformer can run now: outside Play, on a saved 3D or 2.5D scene inside the project. */
    public boolean canConvert() {
        return !editorState.isPlayModeActive() && editorState.getActiveScene() != null
            && editorState.getActiveScene().getGameMode() != GameMode.MODE_2D && relativeSource().isPresent();
    }

    /**
     * Converts the open scene into a new 2D Platformer scene and opens it.
     *
     * @return the new scene file, or empty when it was refused or failed (the status message says why)
     */
    public Optional<File> convertToPlatformer2D() {
        if (editorState.isPlayModeActive()) {
            return refuse("Stop Play before converting: the conversion reads the saved scene.");
        }
        Optional<String> relative = relativeSource();
        if (relative.isEmpty()) {
            return refuse("Convert to 2D Platformer works on a scene file inside the project; save the scene there first.");
        }
        if (files.isDirty()) {
            return refuse("Save the scene first: the conversion reads the scene file, and the unsaved changes would be left out.");
        }
        File sourceFile = files.getSourceFile();
        try {
            Scene source = editorState.getSerializer().fromJson(Files.readString(sourceFile.toPath(), StandardCharsets.UTF_8));
            PlatformerConversion conversion = new PlatformerConversion(baker, terrains);
            Optional<String> refused = conversion.refusal(source);
            if (refused.isPresent()) {
                return refuse("Cannot convert to 2D Platformer: " + refused.get());
            }
            String sha = ConversionWriter.sha256(sourceFile.toPath());
            String folder = ConversionWriter.freeFolder(assetsRoot, relative.get(), "platformer", "2d");
            PlatformerConversion.Result result = conversion.convert(source, relative.get(), sha, folder);
            File written = ConversionWriter.write(assetsRoot, result, editorState.getSerializer().toJson(result.scene()));
            if (!sha.equals(ConversionWriter.sha256(sourceFile.toPath()))) {
                return refuse("The source scene changed on disk during the conversion; the new scene is in " + folder + ".");
            }
            if (!files.openFile(written)) {
                return Optional.empty();
            }
            ConversionRecord record = result.record();
            editorState.setStatusMessage("Made a 2D Platformer version in " + folder + " (" + result.sprites().size() + " sprites, "
                + record.itemsWith(ConversionRecord.Outcome.PLATFORM).size() + " platforms; "
                + record.itemsWith(ConversionRecord.Outcome.OMITTED).size() + " left out and "
                + record.itemsWith(ConversionRecord.Outcome.MISSING).size() + " missing, listed in " + ConversionRecord.FILE_NAME
                + "). " + sourceFile.getName() + " is unchanged; Project > Open Original Scene goes back to it.", false);
            return Optional.of(written);
        } catch (IOException | RuntimeException e) {
            return refuse("Cannot convert to 2D Platformer: " + e.getMessage());
        }
    }

    /** The record of the open scene when it was made by a conversion. */
    public Optional<ConversionRecord> openRecord() {
        File file = files.getSourceFile();
        if (file == null) {
            return Optional.empty();
        }
        try {
            return ConversionWriter.recordOf(file);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** Whether Open Original Scene can run now. */
    public boolean canOpenOriginal() {
        return !editorState.isPlayModeActive() && openRecord().isPresent();
    }

    /**
     * Opens the scene the open (converted) scene was made from.
     *
     * @return whether it was opened
     */
    public boolean openOriginal() {
        Optional<ConversionRecord> record = openRecord();
        if (record.isEmpty()) {
            refuse("This scene was not made by Convert to 2D Platformer, so it has no original to open.");
            return false;
        }
        File original = new File(assetsRoot, record.get().source());
        if (!original.isFile()) {
            refuse("The original scene " + record.get().source() + " is no longer in the project.");
            return false;
        }
        if (!files.confirmDiscardChanges()) {
            return false;
        }
        try {
            boolean unchanged = record.get().sourceSha256().equals(ConversionWriter.sha256(original.toPath()));
            if (!files.openFile(original)) {
                return false;
            }
            editorState.setStatusMessage("Opened the original " + record.get().source() + ": " + (unchanged
                ? "the same file that was converted." : "it has changed since it was converted."), false);
            return true;
        } catch (IOException e) {
            refuse("Cannot read the original scene: " + e.getMessage());
            return false;
        }
    }

    /**
     * An earlier conversion of the open scene into {@code genreId} + {@code mode} that is still up to date (TD-120): a scene under
     * {@value ConversionWriter#CONVERTED_FOLDER} whose record names the open scene's file and that file's current SHA-256. A
     * conversion of an older version of the file does not count; it stays in the project as it is.
     */
    public Optional<File> findConversion(String genreId, GameMode mode) {
        Objects.requireNonNull(mode, "mode cannot be null");
        Optional<String> relative = relativeSource();
        File converted = new File(assetsRoot, ConversionWriter.CONVERTED_FOLDER);
        File[] folders = converted.listFiles(File::isDirectory);
        if (relative.isEmpty() || folders == null) {
            return Optional.empty();
        }
        try {
            String sha = ConversionWriter.sha256(files.getSourceFile().toPath());
            Arrays.sort(folders);
            for (File folder : folders) {
                File recordFile = new File(folder, ConversionRecord.FILE_NAME);
                if (!recordFile.isFile()) {
                    continue;
                }
                ConversionRecord record = ConversionRecord.fromJson(Files.readString(recordFile.toPath(), StandardCharsets.UTF_8));
                File scene = new File(assetsRoot, record.scene());
                if (record.source().equals(relative.get()) && record.sourceSha256().equals(sha) && record.genre().equals(genreId)
                    && record.mode().equals(mode.getFileValue()) && scene.isFile()) {
                    return Optional.of(scene);
                }
            }
        } catch (IOException | RuntimeException e) {
            editorState.setStatusMessage("Cannot read the earlier conversions: " + e.getMessage(), true);
        }
        return Optional.empty();
    }

    /**
     * Opens a scene an earlier conversion made ({@link #findConversion}), asking first about unsaved changes.
     *
     * @return whether it was opened
     */
    public boolean openConversion(File scene) {
        Objects.requireNonNull(scene, "scene cannot be null");
        if (editorState.isPlayModeActive()) {
            refuse("Stop Play before opening another scene.");
            return false;
        }
        String from = files.getSourceFile() == null ? "the scene" : files.getSourceFile().getName();
        if (!files.confirmDiscardChanges() || !files.openFile(scene)) {
            return false;
        }
        editorState.setStatusMessage("Opened the 2D Platformer version made earlier from " + from + ", which is unchanged since: "
            + relativeSource().orElse(scene.getName()) + ". Project > Open Original Scene goes back.", false);
        return true;
    }

    private Optional<String> relativeSource() {
        File file = files.getSourceFile();
        if (file == null) {
            return Optional.empty();
        }
        Path root = assetsRoot.toPath().toAbsolutePath().normalize();
        Path path = file.toPath().toAbsolutePath().normalize();
        if (!path.startsWith(root)) {
            return Optional.empty();
        }
        return Optional.of(root.relativize(path).toString().replace('\\', '/'));
    }

    private Optional<File> refuse(String message) {
        editorState.setStatusMessage(message, true);
        return Optional.empty();
    }
}
