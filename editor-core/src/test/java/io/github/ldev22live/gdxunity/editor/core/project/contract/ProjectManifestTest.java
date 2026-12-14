package io.github.ldev22live.gdxunity.editor.core.project.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TD-116 G10: project paths in a manifest are unique ignoring case (roadmap PROD-003). */
class ProjectManifestTest {
    private static final Path FIXTURE = Path.of("..", "fixtures", "contract-v1", "valley-project", ProjectManifest.FILE_NAME);

    private static ProjectManifest fixture() throws IOException {
        return ProjectManifest.parse(Files.readString(FIXTURE));
    }

    private static ProjectManifest withAssets(ProjectManifest m, List<ProjectManifest.AssetEntry> assets) {
        return new ProjectManifest(m.projectId(), m.name(), m.startScene(), m.scenes(), assets, m.required(), m.optional(), m.revision(),
            m.extensions());
    }

    @Test
    void shouldRefuseAssetPathsThatDifferOnlyInCase() throws IOException {
        ProjectManifest manifest = fixture();
        ProjectManifest.AssetEntry first = manifest.assets().get(0);
        List<ProjectManifest.AssetEntry> assets = new ArrayList<>(manifest.assets());
        assets.add(new ProjectManifest.AssetEntry(first.path().toUpperCase(java.util.Locale.ROOT), first.kind(), first.size(),
            first.sha256(), null));

        ProjectManifest.ManifestException refused = assertThrows(ProjectManifest.ManifestException.class,
            () -> withAssets(manifest, assets));
        assertTrue(refused.getMessage().contains("asset paths must be unique ignoring case: '" + first.path() + "'"), refused.getMessage());

        String twin = manifest.toJson().replace("\"assets\": [", "\"assets\": [\n    {\"path\": \""
            + first.path().toUpperCase(java.util.Locale.ROOT) + "\", \"kind\": \"" + first.kind() + "\", \"size\": " + first.size()
            + ", \"sha256\": \"" + first.sha256() + "\"},");
        assertThrows(ProjectManifest.ManifestException.class, () -> ProjectManifest.parse(twin), "refused when read too");
    }

    @Test
    void shouldRefuseScenePathsThatDifferOnlyInCase() throws IOException {
        ProjectManifest m = fixture();
        List<ProjectManifest.SceneEntry> scenes = new ArrayList<>(m.scenes());
        scenes.add(new ProjectManifest.SceneEntry("00000000-0000-4000-8000-000000000001", m.startScene().toUpperCase(java.util.Locale.ROOT)));

        assertThrows(ProjectManifest.ManifestException.class, () -> new ProjectManifest(m.projectId(), m.name(), m.startScene(), scenes,
            m.assets(), m.required(), m.optional(), m.revision(), m.extensions()));
    }

    @Test
    void shouldStillReadTheShippedFixtureManifests() throws IOException {
        try (var files = Files.walk(Path.of("..", "fixtures", "contract-v1"))) {
            List<Path> manifests = files.filter(p -> p.getFileName().toString().equals(ProjectManifest.FILE_NAME)).toList();
            assertTrue(manifests.size() >= 10, "found " + manifests.size());
            for (Path file : manifests) {
                ProjectManifest.parse(Files.readString(file));
            }
        }
    }
}
