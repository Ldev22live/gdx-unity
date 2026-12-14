package io.github.ldev22live.gdxunity.editor.desktop;

import io.github.ldev22live.gdxunity.editor.desktop.ui.EnvironmentWaterPanel;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Persistent V05 STUDIO UI wiring & zero-overflow contract tests (TD-112, TD-113). */
class StudioV05WaterUiTest {

    @Test
    void shouldWireStudioWaterTabGizmosInspectorAndZeroOverflowGuards() throws IOException {
        String app = Files.readString(new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java").toPath());
        String waterPanel = Files.readString(new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/EnvironmentWaterPanel.java").toPath());
        String inspector = Files.readString(new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/InspectorPanel.java").toPath());
        String paneFactory = Files.readString(new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/ScenePaneFactory.java").toPath());

        assertTrue(EnvironmentWaterPanel.COMPACT_WIDTH <= 240f, "EnvironmentWaterPanel fits inside 280 px STUDIO Properties column");
        assertTrue(app.contains("EnvironmentWaterPanel"), "STUDIO World Settings embeds EnvironmentWaterPanel");
        assertTrue(app.contains("waterScroll.setScrollingDisabled(true, false)"), "Water tab disables horizontal scrolling");
        assertTrue(app.contains("ScrollingBar.around(wsTabs.getTabRow(), skin)"), "5 World Settings tabs wrap in ScrollingBar to prevent overflow");
        assertTrue(app.contains("WORLD_SETTINGS_TAB_WATER"), "GDXUNITY_EDITOR_DRAWER=Water testing aid wired");
        assertTrue(waterPanel.contains("Preview Animation:"), "live water animation preview toggle present");
        assertTrue(waterPanel.contains("Visual-only effect"), "waterfall panel states visual-only boundary honestly");
        assertTrue(waterPanel.contains("new TextButton(\"Duplicate\""), "Water panel exposes Duplicate action");
        assertTrue(inspector.contains("EnvironmentComponentEditorProviders.Waterfall"), "Waterfall inspector registered");
        assertTrue(paneFactory.contains("WaterGizmoRenderer"), "3D water and waterfall gizmos wired into viewports");
    }
}
