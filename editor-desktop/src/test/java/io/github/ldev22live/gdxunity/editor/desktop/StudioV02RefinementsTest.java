package io.github.ldev22live.gdxunity.editor.desktop;

import io.github.ldev22live.gdxunity.editor.desktop.ui.world.PlayersPanel;
import io.github.ldev22live.gdxunity.editor.terrain.LevelSession;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Milestone V02: verifies deferred V01 compact UI refinements (V02-004 brush label spacing, V02-005 PlayersPanel
 * compact stacking, V02-006 single-pane MultiViewportArea overlay), 3D/isometric selection outline & gizmo Z-plane
 * rendering fixes, and Studio rail / Grid / Snap / Fit World wiring.
 */
class StudioV02RefinementsTest {
    private static final File APPLICATION = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java");
    private static final File LEVEL_PALETTE = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/LevelPalette.java");
    private static final File PLAYERS_PANEL = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/world/PlayersPanel.java");
    private static final File MULTI_VIEWPORT = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/MultiViewportArea.java");
    private static final File SCENE_PANE_FACTORY = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/ScenePaneFactory.java");
    private static final File SELECTION_OUTLINE = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/SelectionOutlineRenderer.java");
    private static final File GIZMO_RENDERER = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/TransformGizmoRenderer.java");

    @Test
    void shouldApplyV02004CompactBrushLabelAndSliderSpacing() throws IOException {
        String palette = Files.readString(LEVEL_PALETTE.toPath());
        assertTrue(palette.contains("COMPACT_LABEL_WIDTH = 74f"), "Brush Size label width increased from 66f to 74f (V02-004)");
        assertTrue(palette.contains("COMPACT_SLIDER_WIDTH = 104f"), "Brush slider width adjusted from 112f to 104f (V02-004)");
    }

    @Test
    void shouldApplyV02005CompactVerticalPlayersPanelWithoutHorizontalOverflow() throws IOException {
        String players = Files.readString(PLAYERS_PANEL.toPath());
        String app = Files.readString(APPLICATION.toPath());

        assertTrue(PlayersPanel.COMPACT_WIDTH <= 240f, "compact PlayersPanel width fits inside 280px Properties inspector");
        assertTrue(players.contains("public PlayersPanel(Skin skin, EditorState editorState, ScenarioEditor scenario, LevelSession level, boolean compact)"),
            "PlayersPanel supports compact stacking constructor while preserving WORLD fallback 4-arg constructor");
        assertTrue(players.contains("if (compact) {"), "compact mode stacks sideColumn, player cards, and bounds vertically");
        assertTrue(app.contains("new PlayersPanel(skin, editorState, scenarioEditor, levelSession, true)"),
            "STUDIO World Settings creates PlayersPanel in compact mode");
        assertTrue(app.contains("playersScroll.setScrollingDisabled(true, false)"),
            "STUDIO Players sub-tab disables horizontal scrollbar");
    }

    @Test
    void shouldApplyV02006CompactSinglePaneViewportOverlayAndRestoreHeadersOnSplit() throws IOException {
        String multi = Files.readString(MULTI_VIEWPORT.toPath());
        String app = Files.readString(APPLICATION.toPath());

        assertTrue(multi.contains("setCompactSinglePaneOverlay(boolean compactSinglePaneOverlay)"),
            "MultiViewportArea supports compact single-pane overlay mode");
        assertTrue(multi.contains("layout.getPanes().size() == 1"),
            "single-pane overlay omits duplicated camera label and Max/Close buttons when only one pane is open");
        assertTrue(app.contains("multiViewport.setCompactSinglePaneOverlay(layoutStyle == WorldShell.Style.STUDIO)"),
            "STUDIO layout enables compact single-pane overlay while WORLD fallback retains full chip");
    }

    @Test
    void shouldMapAllTerrainSculptToolsToStudioSculptRailIconAndWireGridSnapFitWorld() throws IOException {
        for (LevelSession.Tool sculpt : new LevelSession.Tool[]{
                LevelSession.Tool.RAISE, LevelSession.Tool.LOWER, LevelSession.Tool.SMOOTH,
                LevelSession.Tool.FLATTEN, LevelSession.Tool.NOISE, LevelSession.Tool.RAMP, LevelSession.Tool.HOLE}) {
            assertTrue(EditorApplication.isStudioSculptTool(sculpt), sculpt + " should light up the Sculpt rail icon");
        }
        assertFalse(EditorApplication.isStudioSculptTool(LevelSession.Tool.PAINT));
        assertFalse(EditorApplication.isStudioSculptTool(LevelSession.Tool.PLACE));
        assertFalse(EditorApplication.isStudioSculptTool(LevelSession.Tool.ERASE));

        String app = Files.readString(APPLICATION.toPath());
        assertTrue(app.contains("studioViewToggle(\"Grid\", ACTION_TOGGLE_GRID"), "Studio tab bar exposes Grid toggle");
        assertTrue(app.contains("studioViewToggle(\"Snap\", ACTION_TOGGLE_SNAP"), "Studio tab bar exposes independent Snap toggle");
        assertTrue(app.contains("studioViewToggle(\"Fit\", ACTION_FIT_WORLD"), "Studio tab bar exposes Fit World control");
        assertEquals("window.toggle-snap", EditorApplication.ACTION_TOGGLE_SNAP);
        assertEquals("view.fit-world", EditorApplication.ACTION_FIT_WORLD);
    }

    @Test
    void shouldRenderFull3DSelectionOutlineAndGizmoZDepthInIsometricAndOrthographicPanes() throws IOException {
        String paneFactory = Files.readString(SCENE_PANE_FACTORY.toPath());
        String outline = Files.readString(SELECTION_OUTLINE.toPath());
        String gizmo = Files.readString(GIZMO_RENDERER.toPath());

        assertTrue(paneFactory.contains("new SelectionOutlineRenderer(editorState, view.getCamera(), true)"),
            "AxisPane (Isometric/Top/Axis) uses full 3D selection outlines");
        assertTrue(outline.contains("boolean use3D = (camera instanceof PerspectiveCamera3D) || full3D"),
            "SelectionOutlineRenderer draws 3D bounding boxes in orthographic 3D panes");
        assertTrue(gizmo.contains("sr.box(ox, oy, oz, planeSize, planeSize, 0f)"),
            "MOVE_PLANE_XY draws at entity Z depth rather than z=0");
        assertFalse(gizmo.contains("sr.circle(ox, oy, rotRadius, 48)"),
            "ROTATE_Z draws 3D segments at entity Z depth rather than flat z=0 circle");
    }
}
