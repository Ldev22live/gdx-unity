package io.github.ldev22live.gdxunity.editor.core.project.contract;

import io.github.ldev22live.gdxunity.engine.core.asset.ThirdPartyManifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The editor's folder store under the TD-116 manifest rules G5 (declared files) and G6 (licence records), roadmap PROD-003. */
class LocalProjectStoreTest {
    private static final Path FIXTURE = Path.of("..", "fixtures", "contract-v1", "valley-project");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC);
    private static final String SCENE = "scenes/valley.json";
    private static final String MATERIAL = "materials/Meadow.material";

    @TempDir
    Path temp;

    private Path copyFixture(String name) throws IOException {
        Path target = temp.resolve(name);
        Files.walkFileTree(FIXTURE, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(target.resolve(FIXTURE.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, target.resolve(FIXTURE.relativize(file).toString()));
                return FileVisitResult.CONTINUE;
            }
        });
        return target;
    }

    private static void write(Path root, String path, String text) throws IOException {
        Path file = root.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }

    private static LocalProjectStore editorStore(Path root, Path library) {
        return LocalProjectStore.forEditor(root, CapabilityPolicy.desktop(), "0.1.0-test", CLOCK, library);
    }

    /** Saves the scene unchanged from the current revision and returns the new manifest. */
    private static ProjectManifest saveScene(LocalProjectStore store, Path root, Map<String, String> extraScenes) throws IOException {
        String base = store.open().revision();
        Map<String, String> scenes = new java.util.LinkedHashMap<>(extraScenes);
        scenes.put(SCENE, Files.readString(root.resolve(SCENE), StandardCharsets.UTF_8));
        ProjectStore.SaveResult result = store.save(base, scenes, Set.of(), false);
        return assertInstanceOf(ProjectStore.SaveResult.Saved.class, result, String.valueOf(result)).manifest();
    }

    private static List<String> paths(ProjectManifest manifest) {
        return manifest.assets().stream().map(ProjectManifest.AssetEntry::path).toList();
    }

    private static ProjectManifest.AssetEntry asset(ProjectManifest manifest, String path) {
        return manifest.assets().stream().filter(a -> a.path().equals(path)).findFirst()
            .orElseThrow(() -> new AssertionError(path + " is not listed: " + paths(manifest)));
    }

    /** A licence manifest with one CC0 entry listing {@code files} as they are under {@code root}. */
    private static ThirdPartyManifest records(Path root, String id, List<String> files) throws IOException {
        List<ThirdPartyManifest.FileRecord> records = new java.util.ArrayList<>();
        for (String path : files) {
            Path file = root.resolve(path);
            records.add(new ThirdPartyManifest.FileRecord(path, file.getFileName().toString(), Files.size(file),
                AssetInventory.sha256(file)));
        }
        return ThirdPartyManifest.empty().with(new ThirdPartyManifest.Entry(id, "Test Kit", "models", "https://example.com/kit",
            "CC0-1.0", "https://example.com/kit/licence", List.of("Test Author"), "2026-12-10", "test", "glb", "none", "imported",
            records));
    }

    @Test
    void shouldListEveryDeclaredProjectFileButNoTransientFileWhenTheEditorSaves() throws IOException {
        Path root = copyFixture("declared");
        write(root, "graphs/Helper.graph", "{\"nodes\": []}");
        write(root, "scripts/PathHelper.java", "class PathHelper { }");
        write(root, "terrains/Unused.terrain", "terrain");
        write(root, ".urgameforge-remote.json", "{}");
        write(root, ".git/config", "[core]");
        write(root, "build/out.txt", "built");
        write(root, "models/build/kept.txt", "a folder named build below the root is also build output");
        write(root, "Thumbs.db", "x");
        write(root, "materials/desktop.ini", "x");

        ProjectManifest saved = saveScene(editorStore(root, null), root, Map.of());

        assertEquals(List.of("graphs/Helper.graph", MATERIAL, SCENE, "scripts/PathHelper.java", "terrains/Unused.terrain"),
            paths(saved), "files no scene reaches are listed; lock, journal, sync record, build output and system files are not");
        assertEquals("script", asset(saved, "scripts/PathHelper.java").kind());
        assertEquals(List.of(), AssetInventory.verify(root, saved));
        assertEquals(saved, ProjectManifest.parse(Files.readString(root.resolve(ProjectManifest.FILE_NAME))), "the written manifest");
    }

    @Test
    void shouldKeepListingOnlyReachedFilesWithTheContractV1Constructor() throws IOException {
        Path root = copyFixture("reached");
        write(root, "graphs/Helper.graph", "{\"nodes\": []}");
        LocalProjectStore store = new LocalProjectStore(root, CapabilityPolicy.desktop(), "0.1.0-test", CLOCK, Map.of());

        ProjectManifest saved = saveScene(store, root, Map.of());

        assertEquals(List.of(MATERIAL, SCENE), paths(saved), "unchanged: the interop fixtures are written this way");
    }

    @Test
    void shouldListAFileOnceUnderItsOwnSpellingWhenASceneNamesItInAnotherCase() throws IOException {
        Path root = copyFixture("case");

        ProjectManifest saved = saveScene(editorStore(root, null), root,
            Map.of("scenes/second.json", "{\"note\": \"MATERIALS/meadow.material\"}"));

        assertEquals(List.of(MATERIAL, "scenes/second.json", SCENE), paths(saved),
            "one entry, spelled as on disk, on case-insensitive and case-sensitive file systems alike");
    }

    @Test
    void shouldCarryTheProjectsOwnLicenceRecordIdsIntoTheManifest() throws IOException {
        Path root = copyFixture("own-records");
        records(root, "test-meadow", List.of(MATERIAL)).write(root.toFile());

        ProjectManifest saved = saveScene(editorStore(root, null), root, Map.of());

        assertEquals("test-meadow", asset(saved, MATERIAL).licence());
        assertNull(asset(saved, SCENE).licence(), "a project-owned file has none");
        assertNull(asset(saved, ThirdPartyManifest.PATH).licence(), "the licence manifest is a declared project file of its own");
        assertEquals(List.of(), AssetInventory.verify(root, saved));
    }

    @Test
    void shouldAddTheLibrarysRecordForAnUnchangedCopyOfItsFileAndNoneForAChangedOne() throws IOException {
        Path library = temp.resolve("editor-library");
        write(library, "thirdparty/kit/wall.glb", "wall bytes");
        write(library, "thirdparty/kit/roof.glb", "roof bytes");
        records(library, "test-kit", List.of("thirdparty/kit/wall.glb", "thirdparty/kit/roof.glb")).write(library.toFile());
        Path root = copyFixture("project-with-copies");
        write(root, "thirdparty/kit/wall.glb", "wall bytes");
        write(root, "thirdparty/kit/roof.glb", "roof bytes, edited in this project");
        assertFalse(Files.exists(root.resolve(ThirdPartyManifest.PATH)));

        ProjectManifest saved = saveScene(editorStore(root, library), root, Map.of());

        assertEquals("test-kit", asset(saved, "thirdparty/kit/wall.glb").licence(), "same path and SHA-256: the library's file");
        assertNull(asset(saved, "thirdparty/kit/roof.glb").licence(), "a changed file is not given the library's record");
        ThirdPartyManifest projectRecords = ThirdPartyManifest.read(root.toFile());
        assertEquals(Set.of("thirdparty/kit/wall.glb"), projectRecords.paths(), "the record was added to the project in the same save");
        assertEquals(List.of(), AssetInventory.verify(root, saved), "the licence manifest entry hashes the file as written");
        assertTrue(paths(saved).contains(ThirdPartyManifest.PATH));
    }

    @Test
    void shouldKeepTheEditorRulesInASavedCopy() throws IOException {
        Path root = copyFixture("copy-source");
        write(root, "graphs/Helper.graph", "{\"nodes\": []}");
        LocalProjectStore store = editorStore(root, null);
        String scene = Files.readString(root.resolve(SCENE), StandardCharsets.UTF_8);

        ProjectStore.OpenResult copy = store.saveAsCopy("copy-target", Map.of(SCENE, scene));

        assertTrue(paths(copy.manifest()).contains("graphs/Helper.graph"), "Save Mine as a Copy also lists every declared file");
    }

    @Test
    void shouldSaveAndReopenManyDeclaredJsonFilesAccuratelyAndQuickly() throws IOException {
        Path root = copyFixture("many-files");
        for (int dir = 0; dir < 20; dir++) {
            for (int i = 0; i < 20; i++) {
                write(root, "prefabs/group" + dir + "/item_" + i + ".prefab",
                    "{\"name\": \"Item " + i + "\", \"tag\": \"TransformComponent\", \"note\": \"Quest: test\", \"mat\": \"" + MATERIAL + "\"}");
            }
        }
        LocalProjectStore store = editorStore(root, null);

        long saveStart = System.nanoTime();
        ProjectManifest saved = saveScene(store, root, Map.of());
        long saveMs = (System.nanoTime() - saveStart) / 1_000_000L;

        long openStart = System.nanoTime();
        ProjectStore.OpenResult reopened = store.open();
        long openMs = (System.nanoTime() - openStart) / 1_000_000L;

        assertEquals(402, saved.assets().size(), "400 prefabs + scene + material");
        assertEquals(List.of(), AssetInventory.verify(root, saved));
        assertEquals(List.of(), reopened.notes(), "reopen verifies every declared file cleanly");
        assertTrue(saveMs < 10_000L, "402-file save should complete well under 10s, took " + saveMs + " ms");
        assertTrue(openMs < 10_000L, "402-file reopen should complete well under 10s, took " + openMs + " ms");
    }
}
