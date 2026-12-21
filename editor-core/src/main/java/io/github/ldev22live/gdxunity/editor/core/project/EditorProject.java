package io.github.ldev22live.gdxunity.editor.core.project;

import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectManifest;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectMarker;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectPaths;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

/**
 * A project folder opened by the editor (TD-033): it holds the assets, scenes and scripts, and is marked by a
 * {@value #MARKER_FILE} file. Asset paths in scenes are relative to {@link #getRoot()}.
 */
public final class EditorProject {
    /** File whose presence makes a folder a urGameForge project. */
    public static final String MARKER_FILE = "gdxunity.project";
    /** Script sources, relative to the project root. */
    static final String SCRIPTS_FOLDER = "scripts";
    /** Compiled scripts, relative to the project root. */
    static final String SCRIPTS_BUILD_FOLDER = "build" + File.separator + "scripts";

    private final File root;

    /**
     * @throws IllegalArgumentException if {@code root} has no {@value #MARKER_FILE} file
     */
    public EditorProject(File root) {
        Objects.requireNonNull(root, "root cannot be null");
        if (!isProject(root)) {
            throw new IllegalArgumentException("Not a urGameForge project (no " + MARKER_FILE + " file): "
                + root.getAbsolutePath());
        }
        this.root = root.getAbsoluteFile();
    }

    /** True when {@code folder} is a directory containing a {@value #MARKER_FILE} file. */
    public static boolean isProject(File folder) {
        return folder != null && folder.isDirectory() && new File(folder, MARKER_FILE).isFile();
    }

    /** Absolute project folder; also the asset root. */
    public File getRoot() {
        return root;
    }

    /** Folder of Java and Kotlin script sources. */
    public File getScriptsDir() {
        return new File(root, SCRIPTS_FOLDER);
    }

    /** Folder the script compiler writes classes to. */
    public File getScriptsBuildDir() {
        return new File(root, SCRIPTS_BUILD_FOLDER);
    }

    /**
     * Resolves this project's declared {@code startScene} inside {@link #getRoot()}, preferring
     * {@code project-manifest.json} when present (TD-106) and falling back to {@value #MARKER_FILE} for legacy
     * format-1 projects. Returns {@link Optional#empty()} when the project declares no start scene.
     *
     * @throws IOException                           if the manifest or project marker cannot be read
     * @throws ProjectPaths.UnsafePathException      if the declared {@code startScene} path is unsafe or escapes the project
     * @throws ProjectManifest.InvalidManifestException if {@code project-manifest.json} exists and is invalid
     */
    public Optional<File> resolveStartScene() throws IOException {
        Path rootPath = root.toPath();
        Path manifestFile = rootPath.resolve(ProjectManifest.FILE_NAME);
        String startScene;
        if (Files.isRegularFile(manifestFile)) {
            ProjectManifest manifest = ProjectManifest.parse(Files.readString(manifestFile, StandardCharsets.UTF_8));
            startScene = manifest.startScene();
        } else {
            ProjectMarker marker = ProjectMarker.read(rootPath);
            if (marker.hasManifest()) {
                throw new IOException("The marker names " + marker.manifest()
                    + ", which is missing; the start scene is not guessed.");
            }
            startScene = marker.startScene();
        }
        if (startScene == null || startScene.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(ProjectPaths.resolve(rootPath, startScene.trim()).toFile());
    }

    @Override
    public String toString() {
        return root.getPath();
    }
}
