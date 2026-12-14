package io.github.ldev22live.gdxunity.editor.core.project;

import io.github.ldev22live.gdxunity.engine.scene.GameMode;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import io.github.ldev22live.gdxunity.engine.core.asset.ThirdPartyManifest;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * The starter palette a new 3D or 2.5D project gets (roadmap M3c.5, finding H2 of M0.4): project-owned copies of the World strip's
 * level objects ({@value #LEVEL_FOLDER}), characters ({@value #CHARACTER_FOLDER}) and buildings ({@value #BUILDING_FOLDER}, UI M3), so
 * Objects, Characters and Buildings have something to place
 * in a new project, not only in the shipped assets folder. Most shipped prefabs are built from primitives and are original; the curated
 * CC0 starter pack (roadmap M2b.2) places Kenney models, so a prefab's model files, and what those name, are copied with it, and their
 * licence records go into the new project's {@code licenses/manifest.json} ({@link ProjectLicences}). A file the project already has
 * is never overwritten. 2D projects get none: these prefabs are 3D objects.
 */
public final class StarterPalette {
    /** Folder (project relative) whose prefabs are the World strip's Objects. */
    public static final String LEVEL_FOLDER = "prefabs/level";
    /** Folder (project relative) whose prefabs are the World strip's Characters: the player and the spawn point (M3c.2). */
    public static final String CHARACTER_FOLDER = "prefabs/characters";
    /** Folder (project relative) whose prefabs are the World strip's Buildings (UI M3). */
    public static final String BUILDING_FOLDER = "prefabs/buildings";
    /**
     * The built-in library's list of palette prefabs that are offered from the library only (PP-4): placing one copies it into the
     * project, but a new project does not get a copy, so new projects stay small.
     */
    public static final String LIBRARY_PATH = "prefabs/library.json";
    private static final String PREFAB_EXTENSION = ".prefab";

    private StarterPalette() { }

    /**
     * The game mode a scene file names, or empty when it names none (an older scene, whose mode the editor infers when it opens it;
     * such a project gets no palette rather than a guessed one).
     *
     * @throws IOException if the file cannot be read or names an unknown mode
     */
    public static Optional<GameMode> modeNamedBy(File sceneFile) throws IOException {
        Objects.requireNonNull(sceneFile, "sceneFile cannot be null");
        String value;
        try {
            value = new JsonReader().parse(Files.readString(sceneFile.toPath(), StandardCharsets.UTF_8)).getString("gameMode", null);
        } catch (RuntimeException e) {
            throw new IOException("Cannot read " + sceneFile.getName() + ": " + e.getMessage(), e);
        }
        if (value == null) {
            return Optional.empty();
        }
        GameMode mode = GameMode.fromFileValue(value);
        if (mode == null) {
            throw new IOException(sceneFile.getName() + " names an unknown game mode: " + value);
        }
        return Optional.of(mode);
    }

    /** Whether a new project in {@code mode} gets the palette. */
    public static boolean appliesTo(GameMode mode) {
        Objects.requireNonNull(mode, "mode cannot be null");
        return mode == GameMode.MODE_3D || mode == GameMode.MODE_2_5D;
    }

    /**
     * The palette's files in {@code sourceRoot}, project relative and in name order: its prefabs, every file they need (models and
     * what those name, M2b.2) and each prefab's thumbnail, the {@code .png} beside it (M2b.3); empty when it has none.
     */
    public static List<String> files(File sourceRoot) throws IOException {
        Objects.requireNonNull(sourceRoot, "sourceRoot cannot be null");
        Path root = sourceRoot.toPath().toAbsolutePath().normalize();
        TreeSet<String> found = new TreeSet<>();
        for (String prefab : prefabs(sourceRoot)) {
            found.addAll(TemplateProject.findDependencies(root, prefab));
            found.addAll(besidePrefab(root, prefab));
        }
        return new ArrayList<>(found);
    }

    /**
     * The palette's starter prefabs in {@code sourceRoot}, the ones a new project gets: project relative and in name order, without
     * the {@link #libraryOnly library-only} ones; empty when it has none.
     */
    public static List<String> prefabs(File sourceRoot) throws IOException {
        Set<String> libraryOnly = libraryOnly(sourceRoot);
        List<String> starter = new ArrayList<>(allPrefabs(sourceRoot));
        starter.removeAll(libraryOnly);
        return starter;
    }

    /**
     * The prefabs {@code sourceRoot} lists in {@link #LIBRARY_PATH} as offered from the library only (PP-4); empty when it has no such
     * file.
     *
     * @throws IOException if the file cannot be read, is not a prefab library, or names a path that is not a palette prefab
     */
    public static Set<String> libraryOnly(File sourceRoot) throws IOException {
        Objects.requireNonNull(sourceRoot, "sourceRoot cannot be null");
        Path file = sourceRoot.toPath().resolve(LIBRARY_PATH);
        if (!Files.isRegularFile(file)) {
            return Set.of();
        }
        JsonValue root;
        try {
            root = new JsonReader().parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (RuntimeException e) {
            throw new IOException(LIBRARY_PATH + " is not valid JSON: " + e.getMessage(), e);
        }
        if (root == null || !"prefab-library".equals(root.getString("kind", "")) || root.getInt("schemaVersion", 0) != 1) {
            throw new IOException(LIBRARY_PATH + " is not a version 1 prefab library");
        }
        TreeSet<String> paths = new TreeSet<>();
        JsonValue list = root.get("libraryOnly");
        for (JsonValue entry = list == null ? null : list.child; entry != null; entry = entry.next) {
            String path = entry.asString();
            if (!isPalettePrefab(path)) {
                throw new IOException(LIBRARY_PATH + " names " + path + ", which is not a palette prefab");
            }
            paths.add(path);
        }
        return Set.copyOf(paths);
    }

    /** Every palette prefab in {@code sourceRoot}, starter and library-only, project relative and in name order. */
    public static List<String> allPrefabs(File sourceRoot) throws IOException {
        Objects.requireNonNull(sourceRoot, "sourceRoot cannot be null");
        TreeSet<String> found = new TreeSet<>();
        for (String folder : List.of(LEVEL_FOLDER, CHARACTER_FOLDER, BUILDING_FOLDER)) {
            Path dir = sourceRoot.toPath().resolve(folder);
            if (!Files.isDirectory(dir)) {
                continue;
            }
            try (Stream<Path> list = Files.list(dir)) {
                list.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(PREFAB_EXTENSION))
                    .forEach(p -> found.add(folder + "/" + p.getFileName()));
            }
        }
        return new ArrayList<>(found);
    }

    /** Total size of {@link #files} in bytes. */
    public static long bytes(File sourceRoot) throws IOException {
        long total = 0;
        for (String file : files(sourceRoot)) {
            total += Files.size(sourceRoot.toPath().resolve(file));
        }
        return total;
    }

    /**
     * Copies single palette prefabs from {@code sourceRoot} (the editor's built-in library) into an existing project: each prefab,
     * every file it needs, its thumbnail and its palette entry, plus the licence records of the copied third-party files (TD-094). Used when a project
     * that has none of a palette folder's prefabs places one from the library for the first time (PP-1). A file the project already
     * has is never overwritten.
     *
     * @param prefabs project-relative prefab paths inside {@link #LEVEL_FOLDER}, {@link #CHARACTER_FOLDER} or {@link #BUILDING_FOLDER}
     * @return the project-relative files copied, in name order, including {@link ThirdPartyManifest#PATH} when its records changed
     * @throws IllegalArgumentException when a path is not a palette prefab or does not exist in {@code sourceRoot}
     * @throws IOException if a file cannot be copied
     */
    public static List<String> copyPrefabs(File sourceRoot, File targetRoot, Collection<String> prefabs) throws IOException {
        Objects.requireNonNull(sourceRoot, "sourceRoot cannot be null");
        Objects.requireNonNull(targetRoot, "targetRoot cannot be null");
        Objects.requireNonNull(prefabs, "prefabs cannot be null");
        Path root = sourceRoot.toPath().toAbsolutePath().normalize();
        TreeSet<String> wanted = new TreeSet<>();
        for (String prefab : prefabs) {
            if (!isPalettePrefab(prefab)) {
                throw new IllegalArgumentException("Not a palette prefab: " + prefab);
            }
            if (!Files.isRegularFile(root.resolve(prefab))) {
                throw new IllegalArgumentException(prefab + " is not in " + sourceRoot);
            }
            wanted.addAll(TemplateProject.findDependencies(root, prefab));
            wanted.addAll(besidePrefab(root, prefab));
        }
        TreeSet<String> copied = new TreeSet<>();
        for (String file : wanted) {
            Path target = targetRoot.toPath().resolve(file);
            if (Files.exists(target)) {
                continue; // the project's own copy wins
            }
            Files.createDirectories(target.getParent());
            Files.copy(root.resolve(file), target, StandardCopyOption.COPY_ATTRIBUTES);
            copied.add(file);
        }
        if (ProjectLicences.carry(sourceRoot, targetRoot, copied)) {
            copied.add(ThirdPartyManifest.PATH);
        }
        return new ArrayList<>(copied);
    }

    /**
     * The files that go with a palette prefab, beside it with its name: its thumbnail ({@code .png}, M2b.3) and its palette entry
     * ({@link ObjectPalette#PALETTE_ENTRY_EXTENSION}: group, size and clips, CART-006), those that exist.
     */
    static List<String> besidePrefab(Path root, String prefab) {
        String base = prefab.substring(0, prefab.length() - PREFAB_EXTENSION.length());
        List<String> files = new ArrayList<>();
        for (String extension : List.of(".png", ObjectPalette.PALETTE_ENTRY_EXTENSION)) {
            if (Files.isRegularFile(root.resolve(base + extension))) {
                files.add(base + extension);
            }
        }
        return files;
    }

    /** Whether {@code path} is a {@code .prefab} directly inside one of the palette folders. */
    public static boolean isPalettePrefab(String path) {
        if (path == null || !path.toLowerCase(Locale.ROOT).endsWith(PREFAB_EXTENSION) || path.contains("..")) {
            return false;
        }
        for (String folder : List.of(LEVEL_FOLDER, CHARACTER_FOLDER, BUILDING_FOLDER)) {
            if (path.startsWith(folder + "/") && path.indexOf('/', folder.length() + 1) < 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Copies the palette from {@code sourceRoot} into a project just made, when its mode gets one.
     *
     * @return the project made, with the copied files added to its list
     * @throws IOException if a file cannot be copied
     */
    public static TemplateProject.Result addTo(File sourceRoot, TemplateProject.Result made, GameMode mode) throws IOException {
        Objects.requireNonNull(sourceRoot, "sourceRoot cannot be null");
        Objects.requireNonNull(made, "made cannot be null");
        if (!appliesTo(mode)) {
            return made;
        }
        TreeSet<String> files = new TreeSet<>(made.files());
        List<String> copied = new ArrayList<>();
        for (String file : files(sourceRoot)) {
            Path target = made.folder().toPath().resolve(file);
            if (Files.exists(target)) {
                continue; // the template's own copy wins
            }
            Files.createDirectories(target.getParent());
            Files.copy(sourceRoot.toPath().resolve(file), target, StandardCopyOption.COPY_ATTRIBUTES);
            files.add(file);
            copied.add(file);
        }
        // The starter pack's Kenney models keep their licence records in the new project (TD-094, M2b.2)
        if (ProjectLicences.carry(sourceRoot, made.folder(), copied)) {
            files.add(ThirdPartyManifest.PATH);
        }
        return new TemplateProject.Result(made.folder(), made.startScene(), new ArrayList<>(files));
    }
}
