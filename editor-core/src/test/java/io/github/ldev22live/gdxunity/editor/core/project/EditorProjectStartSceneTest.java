package io.github.ldev22live.gdxunity.editor.core.project;

import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectManifest;
import io.github.ldev22live.gdxunity.editor.core.project.contract.ProjectPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies startup scene resolution for projects opened with {@code --project} without an explicit {@code --scene}
 * argument (walkthrough observation O2).
 */
class EditorProjectStartSceneTest {

    @Test
    void shouldReturnEmptyWhenLegacyProjectMarkerDeclaresNoStartScene(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve(EditorProject.MARKER_FILE), "format=1\nname=Sample Without Start\n", StandardCharsets.UTF_8);
        EditorProject project = new EditorProject(tempDir.toFile());

        assertEquals(Optional.empty(), project.resolveStartScene());
    }

    @Test
    void shouldResolveStartSceneFromLegacyFormat1Marker(@TempDir Path tempDir) throws IOException {
        Path scenesDir = Files.createDirectories(tempDir.resolve("scenes"));
        Path sceneFile = Files.writeString(scenesDir.resolve("intro.json"), "{\"schemaVersion\":1,\"entities\":[]}", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve(EditorProject.MARKER_FILE),
            "format=1\nname=Legacy Valley\nstartScene=scenes/intro.json\n", StandardCharsets.UTF_8);

        EditorProject project = new EditorProject(tempDir.toFile());
        Optional<File> resolved = project.resolveStartScene();

        assertTrue(resolved.isPresent());
        assertEquals(sceneFile.toRealPath(), resolved.get().toPath().toRealPath());
    }

    @Test
    void shouldPreferProjectManifestStartSceneOverStaleMarker(@TempDir Path tempDir) throws IOException {
        Path scenesDir = Files.createDirectories(tempDir.resolve("scenes"));
        Path manifestScene = Files.writeString(scenesDir.resolve("reference-valley.json"),
            "{\"schemaVersion\":1,\"entities\":[]}", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve(EditorProject.MARKER_FILE),
            "format=2\nname=Valley\nstartScene=scenes/stale.json\nprojectId=11111111-1111-4111-8111-111111111111\nmanifest=project-manifest.json\n",
            StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve(ProjectManifest.FILE_NAME), """
            {
              "contractVersion": 1,
              "projectId": "11111111-1111-4111-8111-111111111111",
              "name": "Valley",
              "startScene": "scenes/reference-valley.json",
              "scenes": [
                {"id": "22222222-2222-4222-8222-222222222222", "path": "scenes/reference-valley.json"}
              ],
              "assets": [],
              "capabilities": {"required": ["scene/1"], "optional": []},
              "revision": {
                "id": "33333333-3333-4333-8333-333333333333",
                "base": null,
                "savedBy": {"client": "desktop", "version": "1.0.0"},
                "savedAt": "2026-12-08T08:00:00Z"
              }
            }
            """, StandardCharsets.UTF_8);

        EditorProject project = new EditorProject(tempDir.toFile());
        Optional<File> resolved = project.resolveStartScene();

        assertTrue(resolved.isPresent());
        assertEquals(manifestScene.toRealPath(), resolved.get().toPath().toRealPath());
    }

    @Test
    void shouldRejectUnsafeStartScenePathInLegacyMarker(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve(EditorProject.MARKER_FILE),
            "format=1\nname=Unsafe\nstartScene=../outside.json\n", StandardCharsets.UTF_8);
        EditorProject project = new EditorProject(tempDir.toFile());

        assertThrows(ProjectPaths.UnsafePathException.class, project::resolveStartScene);
    }

    @Test
    void shouldFailLoudlyWhenFormat2MarkerReferencesMissingManifest(@TempDir Path tempDir) throws IOException {
        Files.writeString(tempDir.resolve(EditorProject.MARKER_FILE),
            "format=2\nname=Broken\nstartScene=scenes/main.json\nprojectId=11111111-1111-4111-8111-111111111111\nmanifest=project-manifest.json\n",
            StandardCharsets.UTF_8);
        EditorProject project = new EditorProject(tempDir.toFile());

        assertThrows(IOException.class, project::resolveStartScene);
    }
}
