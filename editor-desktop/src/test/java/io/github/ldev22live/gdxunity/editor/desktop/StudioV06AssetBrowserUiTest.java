package io.github.ldev22live.gdxunity.editor.desktop;

import io.github.ldev22live.gdxunity.engine.desktop.GameComponentSerializers;
import io.github.ldev22live.gdxunity.engine.render.components.ModelComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.serialization.SceneSerializer;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * V06 STUDIO Asset Browser UI contract and 5-demo-scene persistence verification (TD-112, TD-113, V06-001).
 */
class StudioV06AssetBrowserUiTest {

    private static File repoAssetsRoot() {
        File candidate = new File("../assets");
        return candidate.isDirectory() ? candidate : new File("assets");
    }

    @Test
    void shouldWireStudioAssetBrowserTreePreviewProvenancePaginationAndScatterControls() throws IOException {
        String app = Files.readString(new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java").toPath());
        String browser = Files.readString(new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/AssetBrowserPanel.java").toPath());
        String preview = Files.readString(new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/AssetPreviewWidget.java").toPath());
        String palette = Files.readString(new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/LevelPalette.java").toPath());
        String thumbs = Files.readString(new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/ModelThumbnails.java").toPath());

        // AssetBrowserPanel features
        assertTrue(browser.contains("V06AssetCategory"), "Category tree hierarchy wired in AssetBrowserPanel");
        assertTrue(browser.contains("licenseSelect"), "License filter selector wired");
        assertTrue(browser.contains("viewToggleBtn"), "Grid/List toggle wired");
        assertTrue(browser.contains("dedupBtn"), "Duplicate suppression toggle wired");
        assertTrue(browser.contains("prevBtn") && browser.contains("nextBtn"), "Pagination controls wired");
        assertTrue(browser.contains("cancelObsoleteThumbnails()"), "Obsolete thumbnail requests cancelled on filter/page change");
        assertTrue(browser.contains("implements Disposable"), "AssetBrowserPanel disposes preview resources");

        // AssetPreviewWidget features
        assertTrue(preview.contains("ModelPreview"), "3D model preview renderer wired");
        assertTrue(preview.contains("fitToBounds()"), "Reset/Fit preview button wired");
        assertTrue(preview.contains("Place in Scene"), "Explicit Place in Scene action wired");
        assertTrue(preview.contains("Scatter"), "Explicit Scatter action wired");
        assertTrue(preview.contains("eligibilitySummary()"), "Commercial/attribution provenance displayed");
        assertTrue(preview.contains("runtimeSupportSummary()"), "Desktop & BabylonJS runtime support displayed");
        assertTrue(preview.contains("Preview unavailable:"), "Graceful missing-preview placeholder present");

        // LevelPalette V06 bounded scatter controls
        assertTrue(palette.contains("Max Count"), "Scatter maxInstances control present");
        assertTrue(palette.contains("Seed"), "Scatter deterministic seed control present");
        assertTrue(palette.contains("Rot:Rnd"), "Scatter random/fixed rotation toggle present");
        assertTrue(palette.contains("Align:"), "Scatter terrain-normal alignment toggle present");
        assertTrue(palette.contains("Erase:"), "Scatter erase mode toggle present");

        // ModelThumbnails cancellation & EditorApplication wiring + WORLD layout preserved
        assertTrue(thumbs.contains("public void cancelPending()"), "ModelThumbnails exposes cancelPending()");
        assertTrue(app.contains("assetBrowser.setOnPlaceAsset"), "AssetBrowserPanel Place action wired in EditorApplication");
        assertTrue(app.contains("assetBrowser.setOnScatterAsset"), "AssetBrowserPanel Scatter action wired in EditorApplication");
        assertTrue(app.contains("assetBrowserPanel.dispose()"), "AssetBrowserPanel disposed on shutdown");
        assertTrue(app.contains("WorldShell.Style.WORLD"), "WORLD layout fallback remains intact until V09");
    }

    @Test
    void shouldRoundTripAllFiveV06DemoScenesWithValidAssetsAndHierarchy() throws IOException {
        File assetsRoot = repoAssetsRoot();
        SceneSerializer serializer = new SceneSerializer();
        GameComponentSerializers.registerAll(serializer.getRegistry());

        List<String> demoScenes = List.of(
            "scenes/v06/v06-scene-a-forest-valley.json",
            "scenes/v06/v06-scene-b-mountain-waterfall.json",
            "scenes/v06/v06-scene-c-residential.json",
            "scenes/v06/v06-scene-d-urban.json",
            "scenes/v06/v06-scene-e-action-rpg.json"
        );

        for (String relPath : demoScenes) {
            File file = new File(assetsRoot, relPath);
            assertTrue(file.isFile(), "V06 demo scene must exist: " + relPath);
            String json = Files.readString(file.toPath());
            Scene loaded = serializer.fromJson(json);
            assertNotNull(loaded, relPath);
            assertFalse(loaded.getAllEntities().isEmpty(), "Demo scene must contain entities: " + relPath);

            int modelCount = 0;
            for (Entity entity : loaded.getAllEntities()) {
                ModelComponent model = entity.getComponent(ModelComponent.class);
                if (model != null) {
                    modelCount++;
                    File assetFile = new File(assetsRoot, model.getModelPath());
                    assertTrue(assetFile.isFile(), "Referenced model must exist on disk for " + relPath + ": " + model.getModelPath());
                }
            }
            assertTrue(modelCount >= 10, "Demo scene should place at least 10 licensed environmental models: " + relPath + " had " + modelCount);

            // Round-trip save & reopen preserves entity count and parent-child hierarchy
            String saved = serializer.toJson(loaded);
            Scene reopened = serializer.fromJson(saved);
            assertEquals(loaded.getAllEntities().size(), reopened.getAllEntities().size(), "Entity count mismatch after round-trip: " + relPath);
            long parentedLoaded = loaded.getAllEntities().stream().filter(e -> e.getTransform().getParent() != null).count();
            long parentedReopened = reopened.getAllEntities().stream().filter(e -> e.getTransform().getParent() != null).count();
            assertEquals(parentedLoaded, parentedReopened, "Parent-child hierarchy mismatch after round-trip: " + relPath);
        }
    }
}
