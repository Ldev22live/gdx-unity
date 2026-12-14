package io.github.ldev22live.gdxunity.editor.core.project;

import io.github.ldev22live.gdxunity.engine.core.asset.ThirdPartyManifest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Copying single palette prefabs from the built-in library into an existing project (PP-1). */
class StarterPaletteTest {
    private static final File SHIPPED = new File("../assets");
    private static final String FENCE = "prefabs/buildings/Wooden Fence.prefab";
    private static final String QUIVER_TREE = "prefabs/level/Quiver Tree.prefab";
    private static final String FOX = "prefabs/characters/Fox (model).prefab";
    private static final String HOUSE = "prefabs/buildings/CC0 House.prefab";
    private static final String HOUSE_WALL = "thirdparty/kenney/building-kit/Models/GLB format/wall.glb";

    @TempDir
    Path project;

    @Test
    void shouldCopyAPrefabWithItsModelsThumbnailAndLicenceRecords() throws IOException {
        List<String> copied = StarterPalette.copyPrefabs(SHIPPED, project.toFile(), List.of(HOUSE));

        assertTrue(copied.contains(HOUSE), copied.toString());
        assertTrue(copied.contains("prefabs/buildings/CC0 House.png"), "its thumbnail: " + copied);
        assertTrue(copied.contains("prefabs/buildings/CC0 House.palette.json"), "its palette entry (CART-006): " + copied);
        assertTrue(copied.contains(HOUSE_WALL), "the Kenney models it places: " + copied);
        assertTrue(copied.contains(ThirdPartyManifest.PATH), "the licence records of those models: " + copied);
        assertTrue(Files.isRegularFile(project.resolve(HOUSE_WALL)));
        ThirdPartyManifest manifest = ThirdPartyManifest.read(project.toFile());
        assertTrue(manifest.find(HOUSE_WALL).isPresent(), "the copied model keeps its licence record");
        assertArrayEquals(Files.readAllBytes(new File(SHIPPED, HOUSE).toPath()), Files.readAllBytes(project.resolve(HOUSE)));
    }

    @Test
    void shouldNeverOverwriteAFileTheProjectAlreadyHas() throws IOException {
        Files.createDirectories(project.resolve(HOUSE).getParent());
        Files.writeString(project.resolve(HOUSE), "the project's own house");

        List<String> copied = StarterPalette.copyPrefabs(SHIPPED, project.toFile(), List.of(HOUSE));

        assertFalse(copied.contains(HOUSE), copied.toString());
        assertEquals("the project's own house", Files.readString(project.resolve(HOUSE)));
    }

    @Test
    void shouldRefuseAPathThatIsNotAPalettePrefab() {
        assertThrows(IllegalArgumentException.class,
            () -> StarterPalette.copyPrefabs(SHIPPED, project.toFile(), List.of("scenes/main.json")));
        assertThrows(IllegalArgumentException.class,
            () -> StarterPalette.copyPrefabs(SHIPPED, project.toFile(), List.of("prefabs/buildings/../../secret.prefab")));
        assertThrows(IllegalArgumentException.class,
            () -> StarterPalette.copyPrefabs(SHIPPED, project.toFile(), List.of("prefabs/buildings/Missing.prefab")));
    }

    @Test
    void shouldRecogniseOnlyPrefabsDirectlyInsideThePaletteFolders() {
        assertTrue(StarterPalette.isPalettePrefab(HOUSE));
        assertTrue(StarterPalette.isPalettePrefab("prefabs/characters/Player.prefab"));
        assertTrue(StarterPalette.isPalettePrefab("prefabs/level/Rock.prefab"));
        assertFalse(StarterPalette.isPalettePrefab("prefabs/buildings/old/House.prefab"));
        assertFalse(StarterPalette.isPalettePrefab("prefabs/buildings/House.png"));
        assertFalse(StarterPalette.isPalettePrefab("prefabs/other/House.prefab"));
        assertFalse(StarterPalette.isPalettePrefab(null));
    }

    @Test
    void shouldKeepLibraryOnlyPrefabsOutOfNewProjectsButOfferAndCopyThem() throws IOException {
        Set<String> libraryOnly = StarterPalette.libraryOnly(SHIPPED);

        assertTrue(libraryOnly.containsAll(List.of(FENCE, QUIVER_TREE, FOX)), libraryOnly.toString());
        assertTrue(StarterPalette.allPrefabs(SHIPPED).containsAll(libraryOnly), "they are palette prefabs");
        List<String> starter = StarterPalette.prefabs(SHIPPED);
        assertTrue(starter.contains(HOUSE), "the starter set is unchanged");
        assertTrue(starter.stream().noneMatch(libraryOnly::contains), "a new project gets none of the library-only prefabs: " + starter);

        List<String> copied = StarterPalette.copyPrefabs(SHIPPED, project.toFile(), List.of(QUIVER_TREE));

        assertTrue(copied.contains("models/thirdparty/polyhaven/quiver_tree_01/quiver_tree_01.bin"), "with the buffer its glTF names");
        assertTrue(copied.stream().anyMatch(path -> path.endsWith("_diff_1k.jpg")), "and its textures: " + copied);
        assertEquals("CC0-1.0", ThirdPartyManifest.read(project.toFile())
            .find("models/thirdparty/polyhaven/quiver_tree_01/quiver_tree_01_1k.gltf").orElseThrow().licence());
    }

    @Test
    void shouldRecordTheLicenceOfEveryModelALibraryPrefabPlaces() throws IOException {
        ThirdPartyManifest manifest = ThirdPartyManifest.read(SHIPPED);
        Path root = SHIPPED.toPath().toAbsolutePath().normalize();

        for (String prefab : StarterPalette.libraryOnly(SHIPPED)) {
            List<String> models = TemplateProject.findDependencies(root, prefab).stream()
                .filter(path -> !path.endsWith(".prefab")).toList();
            assertFalse(models.isEmpty(), prefab + " places a model");
            for (String model : models) {
                assertTrue(manifest.find(model).isPresent(), prefab + " places " + model + ", which has no licence record");
            }
        }
        assertEquals("CC-BY-3.0", manifest.find("models/thirdparty/opengameart/warrior-low-poly/warrior.glb").orElseThrow().licence(),
            "the warrior model needs attribution, which copying carries with it");
    }

    @Test
    void shouldRefuseALibraryListThatIsNotOrNamesSomethingElse() throws IOException {
        Path library = Files.createDirectories(project.resolve("prefabs"));
        Files.writeString(library.resolve("library.json"),
            "{\"schemaVersion\": 1, \"kind\": \"prefab-library\", \"libraryOnly\": [\"scenes/main.json\"]}");
        assertThrows(IOException.class, () -> StarterPalette.libraryOnly(project.toFile()));

        Files.writeString(library.resolve("library.json"), "{\"kind\": \"scene\"}");
        assertThrows(IOException.class, () -> StarterPalette.prefabs(project.toFile()));

        Files.delete(library.resolve("library.json"));
        assertEquals(Set.of(), StarterPalette.libraryOnly(project.toFile()), "no list, nothing library-only");
    }
}
