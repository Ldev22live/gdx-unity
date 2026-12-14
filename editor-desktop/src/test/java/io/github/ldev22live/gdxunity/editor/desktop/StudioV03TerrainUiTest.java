package io.github.ldev22live.gdxunity.editor.desktop;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Milestone V03 (TD-113): verifies desktop editor integration for the Falloff brush slider in compact
 * {@code LevelPalette} and the terrain-conforming {@code TerrainBrushPreviewRenderer} overlay in {@code ScenePaneFactory}.
 */
class StudioV03TerrainUiTest {
    private static final File LEVEL_PALETTE = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/LevelPalette.java");
    private static final File SCENE_PANE_FACTORY = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/ScenePaneFactory.java");
    private static final File BRUSH_PREVIEW = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/TerrainBrushPreviewRenderer.java");

    @Test
    void shouldExposeFalloffControlInCompactLevelPaletteAndWireBrushPreviewRenderer() throws IOException {
        String palette = Files.readString(LEVEL_PALETTE.toPath());
        String panes = Files.readString(SCENE_PANE_FACTORY.toPath());
        String preview = Files.readString(BRUSH_PREVIEW.toPath());

        assertTrue(palette.contains("new Label(\"Falloff\""), "LevelPalette exposes Falloff slider beside Size and Strength");
        assertTrue(palette.contains("brush.setFalloff(falloff.getValue())"), "Falloff slider mutates TerrainBrush.falloff");
        assertTrue(panes.contains("new TerrainBrushPreviewRenderer(editorState, terrainSession, camera)"),
            "PerspectivePane renders terrain brush preview overlay");
        assertTrue(panes.contains("new TerrainBrushPreviewRenderer(editorState, terrainSession, view.getCamera())"),
            "AxisPane (Isometric/Top) renders terrain brush preview overlay");
        assertTrue(preview.contains("preview.innerRadius()"), "brush preview renders both outer radius and falloff core ring");
    }
}
