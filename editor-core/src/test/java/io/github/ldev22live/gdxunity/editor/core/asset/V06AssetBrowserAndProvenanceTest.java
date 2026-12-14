package io.github.ldev22live.gdxunity.editor.core.asset;

import io.github.ldev22live.gdxunity.engine.core.asset.AssetCatalog;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetMetadata;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetProvenance;
import io.github.ldev22live.gdxunity.engine.core.asset.AssetType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * V06 Asset Browser taxonomy, provenance, deduplication, filtering, pagination, and real repository manifest tests
 * (TD-094, TD-099, TD-103, TD-112, V06-001).
 */
class V06AssetBrowserAndProvenanceTest {

    private static File repoAssetsRoot() {
        File candidate = new File("../assets");
        if (candidate.isDirectory()) {
            return candidate;
        }
        return new File("assets");
    }

    @Test
    void shouldClassifyAllEnvironmentalCategoriesDeterministically() {
        assertEquals(V06AssetCategory.VEGETATION_TREES,
            V06AssetCategory.classify("models/thirdparty/polyhaven/quiver_tree_01/quiver_tree_01_1k.gltf", AssetType.MODEL));
        assertEquals(V06AssetCategory.VEGETATION_BUSHES,
            V06AssetCategory.classify("models/thirdparty/polyhaven/wild_rooibos_bush/wild_rooibos_bush_1k.gltf", AssetType.MODEL));
        assertEquals(V06AssetCategory.VEGETATION_GRASS,
            V06AssetCategory.classify("models/thirdparty/polyhaven/grass_medium_01/grass_medium_01_1k.gltf", AssetType.MODEL));
        assertEquals(V06AssetCategory.VEGETATION_REEDS,
            V06AssetCategory.classify("models/thirdparty/polyhaven/fern_02/fern_02_1k.gltf", AssetType.MODEL));
        assertEquals(V06AssetCategory.VEGETATION_FLOWERS,
            V06AssetCategory.classify("thirdparty/kenney/nature-kit/Models/GLTF format/flower_redA.glb", AssetType.MODEL));

        assertEquals(V06AssetCategory.ROCKS_BOULDERS,
            V06AssetCategory.classify("models/thirdparty/polyhaven/namaqualand_boulder_02/namaqualand_boulder_02_1k.gltf", AssetType.MODEL));
        assertEquals(V06AssetCategory.ROCKS_CLIFFS,
            V06AssetCategory.classify("models/thirdparty/polyhaven/namaqualand_cliff_01/namaqualand_cliff_01_1k.gltf", AssetType.MODEL));
        assertEquals(V06AssetCategory.ROCKS_STONES,
            V06AssetCategory.classify("models/thirdparty/polyhaven/rock_07/rock_07_1k.gltf", AssetType.MODEL));

        assertEquals(V06AssetCategory.BUILDINGS_MODULAR,
            V06AssetCategory.classify("thirdparty/kenney/building-kit/Models/GLB format/wall-window-square-detailed.glb", AssetType.MODEL));
        assertEquals(V06AssetCategory.PROPS_FENCES,
            V06AssetCategory.classify("models/thirdparty/polyhaven/modular_chainlink_fence/modular_chainlink_fence_1k.gltf", AssetType.MODEL));
        assertEquals(V06AssetCategory.PROPS_STREET_FURNITURE,
            V06AssetCategory.classify("models/thirdparty/polyhaven/street_lamp_01/street_lamp_01_1k.gltf", AssetType.MODEL));
        assertEquals(V06AssetCategory.PROPS_ROADS,
            V06AssetCategory.classify("models/thirdparty/polyhaven/concrete_road_barrier/concrete_road_barrier_1k.gltf", AssetType.MODEL));
        assertEquals(V06AssetCategory.PROPS_BRIDGES,
            V06AssetCategory.classify("thirdparty/kenney/nature-kit/Models/GLTF format/bridge_wood.glb", AssetType.MODEL));

        assertEquals(V06AssetCategory.MATERIALS, V06AssetCategory.classify("materials/Grass.material", AssetType.MATERIAL));
        assertEquals(V06AssetCategory.TEXTURES, V06AssetCategory.classify("textures/brick.png", AssetType.TEXTURE));
        assertEquals(V06AssetCategory.OTHER, V06AssetCategory.classify("music/meadow.song", AssetType.SONG));

        // Parent category matching
        assertTrue(V06AssetCategory.ALL.matches(V06AssetCategory.VEGETATION_TREES));
        assertTrue(V06AssetCategory.VEGETATION.matches(V06AssetCategory.VEGETATION_TREES));
        assertTrue(V06AssetCategory.VEGETATION.matches(V06AssetCategory.VEGETATION_REEDS));
        assertFalse(V06AssetCategory.ROCKS.matches(V06AssetCategory.VEGETATION_TREES));
        assertEquals(V06AssetCategory.ROCKS_CLIFFS, V06AssetCategory.find("Cliffs"));
        assertEquals(V06AssetCategory.VEGETATION_REEDS, V06AssetCategory.find("VEGETATION_REEDS"));
    }

    @Test
    void shouldResolveCompleteCc0ProvenanceForAllFifteenV06PolyHavenAcquisitions() throws IOException {
        File assetsRoot = repoAssetsRoot();
        assertTrue(assetsRoot.isDirectory(), "assets/ directory must exist");
        AssetCatalog catalog = new AssetCatalog(assetsRoot);
        catalog.scan();
        AssetProvenanceDetails provenance = AssetProvenanceDetails.read(assetsRoot);

        List<String> acquiredModels = List.of(
            "models/thirdparty/polyhaven/quiver_tree_01/quiver_tree_01_1k.gltf",
            "models/thirdparty/polyhaven/wild_rooibos_bush/wild_rooibos_bush_1k.gltf",
            "models/thirdparty/polyhaven/fern_02/fern_02_1k.gltf",
            "models/thirdparty/polyhaven/shrub_01/shrub_01_1k.gltf",
            "models/thirdparty/polyhaven/grass_medium_01/grass_medium_01_1k.gltf",
            "models/thirdparty/polyhaven/dead_quiver_branch_01/dead_quiver_branch_01_1k.gltf",
            "models/thirdparty/polyhaven/namaqualand_boulder_02/namaqualand_boulder_02_1k.gltf",
            "models/thirdparty/polyhaven/namaqualand_cliff_01/namaqualand_cliff_01_1k.gltf",
            "models/thirdparty/polyhaven/rock_07/rock_07_1k.gltf",
            "models/thirdparty/polyhaven/modular_chainlink_fence/modular_chainlink_fence_1k.gltf",
            "models/thirdparty/polyhaven/rollershutter_window_01/rollershutter_window_01_1k.gltf",
            "models/thirdparty/polyhaven/street_lamp_01/street_lamp_01_1k.gltf",
            "models/thirdparty/polyhaven/painted_wooden_bench/painted_wooden_bench_1k.gltf",
            "models/thirdparty/polyhaven/concrete_road_barrier/concrete_road_barrier_1k.gltf",
            "models/thirdparty/polyhaven/fire_hydrant/fire_hydrant_1k.gltf"
        );

        for (String modelPath : acquiredModels) {
            AssetMetadata meta = catalog.getAllAssets().stream()
                .filter(a -> a.getPath().equals(modelPath)).findFirst().orElse(null);
            assertNotNull(meta, "Catalog must index V06 CC0 model: " + modelPath);
            AssetProvenanceDetails.Details details = provenance.inspect(meta);
            assertEquals(AssetProvenance.Kind.THIRD_PARTY, details.provenanceKind(), modelPath);
            assertEquals("CC0-1.0", details.licenseId(), modelPath);
            assertTrue(details.sourceUrl().startsWith("https://polyhaven.com/a/"), "Source URL missing for " + modelPath);
            assertFalse(details.authors().isEmpty(), "Authors missing for " + modelPath);
            assertEquals(64, details.sha256().length(), "SHA-256 missing for " + modelPath);
            assertTrue(details.redistributionApproved(), modelPath);
            assertTrue(details.commercialApproved(), modelPath);
            assertFalse(details.attributionRequired(), "CC0-1.0 does not require attribution: " + modelPath);
            assertTrue(details.desktopSupported(), modelPath);
            assertTrue(details.babylonSupported(), modelPath);
        }

        // Verify duplicate detection recognizes the existing Kenney duplicate folders while preferring thirdparty/
        List<AssetProvenanceDetails.DuplicateGroup> duplicates = provenance.detectDuplicates(catalog.getAllAssets());
        assertFalse(duplicates.isEmpty(), "Existing Kenney duplicate GLBs should be detected without deleting files");
        boolean foundOakDuplicate = duplicates.stream()
            .anyMatch(g -> g.fileName().equalsIgnoreCase("tree_oak.glb")
                && g.canonicalPath().startsWith("thirdparty/")
                && g.allPaths().size() >= 2);
        assertTrue(foundOakDuplicate, "Duplicate tree_oak.glb should map canonical copy to thirdparty/");
    }

    @Test
    void shouldFilterByCategoryLicenseSearchDeduplicationAndPagination(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("thirdparty/kenney/nature-kit/Models/GLTF format"));
        Files.createDirectories(dir.resolve("kenney_nature-kit/Models/GLTF format"));
        Files.createDirectories(dir.resolve("models/rocks"));
        Files.createDirectories(dir.resolve("materials"));
        Files.createDirectories(dir.resolve("licenses"));

        // Duplicate tree_oak.glb in two folders with identical byte size
        byte[] oakBytes = "glb-oak-data-0123456789".getBytes();
        Files.write(dir.resolve("thirdparty/kenney/nature-kit/Models/GLTF format/tree_oak.glb"), oakBytes);
        Files.write(dir.resolve("kenney_nature-kit/Models/GLTF format/tree_oak.glb"), oakBytes);
        Files.writeString(dir.resolve("models/rocks/boulder_large.glb"), "glb-boulder");
        Files.writeString(dir.resolve("models/rocks/cliff_tall.glb"), "glb-cliff");
        Files.writeString(dir.resolve("materials/Grass.material"), "{}");

        Files.writeString(dir.resolve("licenses/manifest.json"), """
            {
              "schemaVersion": 1,
              "kind": "third-party-assets",
              "assets": [
                {
                  "id": "kenney-nature-kit",
                  "name": "Nature Kit",
                  "category": "model",
                  "source": "https://kenney.nl/assets/nature-kit",
                  "authors": ["Kenney"],
                  "licence": "CC0-1.0",
                  "licenceEvidence": "https://kenney.nl/assets/nature-kit",
                  "retrieved": "2026-11-01",
                  "retrievedWith": "test",
                  "format": "glb",
                  "conversion": "none",
                  "importStatus": "imported",
                  "files": [
                    {
                      "path": "thirdparty/kenney/nature-kit/Models/GLTF format/tree_oak.glb",
                      "original": "tree_oak.glb",
                      "bytes": 23,
                      "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
                    }
                  ]
                }
              ]
            }
            """);

        AssetCatalog catalog = new AssetCatalog(dir.toFile());
        catalog.scan();
        AssetBrowserFilterModel model = new AssetBrowserFilterModel(catalog);

        // Deduplication hides non-canonical duplicate copy by default when enabled
        model.setCategoryFilter(V06AssetCategory.VEGETATION_TREES);
        model.setHideDuplicates(true);
        List<AssetMetadata> dedupTrees = model.getFilteredAssets();
        assertEquals(1, dedupTrees.size());
        assertEquals("thirdparty/kenney/nature-kit/Models/GLTF format/tree_oak.glb", dedupTrees.get(0).getPath());
        assertEquals(1, model.getDuplicateCopyCount());

        model.setHideDuplicates(false);
        assertEquals(2, model.getFilteredAssets().size());

        // License filter: CC0-1.0 returns only recorded CC0 asset
        model.setCategoryFilter(V06AssetCategory.ALL);
        model.setHideDuplicates(true);
        model.setLicenseFilter("CC0-1.0");
        assertEquals(1, model.getFilteredAssets().size());
        assertEquals("thirdparty/kenney/nature-kit/Models/GLTF format/tree_oak.glb", model.getFilteredAssets().get(0).getPath());

        // Unrecorded filter finds unrecorded assets
        model.setLicenseFilter("UNRECORDED");
        assertTrue(model.getFilteredAssets().stream().anyMatch(m -> m.getPath().equals("models/rocks/boulder_large.glb")));

        // Category counts + pagination
        model.setLicenseFilter("");
        model.setCategoryFilter(V06AssetCategory.ROCKS);
        assertEquals(2, model.getFilteredAssets().size());
        model.setPageSize(1);
        assertEquals(2, model.getPageCount());
        assertEquals(1, model.getPageAssets().size());
        model.setPageIndex(1);
        assertEquals(1, model.getPageAssets().size());
        assertNotEquals(model.getFilteredAssets().get(0).getPath(), model.getPageAssets().get(0).getPath());

        Map<V06AssetCategory, Integer> counts = model.getCategoryCounts();
        assertEquals(2, counts.get(V06AssetCategory.ROCKS));
        assertEquals(1, counts.get(V06AssetCategory.ROCKS_BOULDERS));
        assertEquals(1, counts.get(V06AssetCategory.ROCKS_CLIFFS));
    }
}
