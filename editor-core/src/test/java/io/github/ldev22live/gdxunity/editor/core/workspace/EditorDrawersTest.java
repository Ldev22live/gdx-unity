package io.github.ldev22live.gdxunity.editor.core.workspace;

import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.EditorTestHelper;
import io.github.ldev22live.gdxunity.editor.core.action.EditorActionRegistry;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The nine tool drawers of UI M3: one list for the top bar, the World strip and the Window menu. */
class EditorDrawersTest {
    @BeforeAll
    static void init() {
        EditorTestHelper.initNatives();
    }

    @Test
    void shouldNameTheDrawersAndSeparateScriptsWorkspaceFromConsoleDock() {
        assertEquals(List.of("Terrain", "Objects", "Buildings", "Characters", "Assets", "Layers", "Scripts", "AI Assistant",
            "Console", "Properties"), EditorDrawers.ALL.stream().map(EditorDrawers.Drawer::label).toList());
        assertEquals(List.of("Assets", "Layers", "Scripts", "AI Assistant"),
            EditorDrawers.tabs().stream().map(EditorDrawers.Drawer::label).toList(), "top bar keeps Assets, Layers, Scripts, AI Assistant");
        assertEquals(List.of("Assets", "Layers", "AI Assistant", "Console", "Properties"),
            EditorDrawers.docked().stream().map(EditorDrawers.Drawer::label).toList(), "docked drawers keep Console and Properties on the status bar");
        assertEquals(EditorDrawers.Place.LEFT, EditorDrawers.tabs().get(1).place(), "Layers, the scene hierarchy");
        assertEquals(EditorDrawers.Place.CENTER, EditorDrawers.tabs().get(2).place(), "Scripts opens the centre visual scripting workspace");
        assertEquals(2, EditorDrawers.ALL.stream().filter(d -> d.place() == EditorDrawers.Place.RIGHT).count(), "Properties, Assistant");
        assertEquals(2, EditorDrawers.ALL.stream().filter(d -> d.place() == EditorDrawers.Place.BOTTOM).count(), "Assets and Console");
    }

    @Test
    void shouldOpenEveryMapDrawerFromTheWorldStripOfA3DScene() {
        List<WorldStrip.Section> mapSections = EditorDrawers.ALL.stream().filter(d -> d.place() == EditorDrawers.Place.MAP)
            .map(EditorDrawers.Drawer::section).toList();

        assertEquals(WorldStrip.sectionsFor(GameMode.MODE_3D), mapSections, "in the strip's order");
        for (WorldStrip.Section section : mapSections) {
            assertEquals(Optional.empty(), WorldStrip.unavailableReason(section, GameMode.MODE_3D), section + " opens a drawer in 3D");
            assertEquals(Optional.empty(), WorldStrip.unavailableReason(section, GameMode.MODE_2_5D), section + " in 2.5D");
        }
    }

    @Test
    void shouldHaveARegisteredActionForEveryDockedDrawerButTheAssistantWhichTheEditorOwns() {
        EditorActionRegistry registry = new EditorActionRegistry();
        PanelLayout.registerActions(registry, new EditorState(), new PanelLayout(new WorkspaceLayoutSerializer().createDefaultConfig()));

        for (EditorDrawers.Drawer drawer : EditorDrawers.docked()) {
            if (!drawer.actionId().equals(EditorDrawers.TOGGLE_ASSISTANT)) {
                assertTrue(registry.execute(drawer.actionId()), drawer.label() + " opens through " + drawer.actionId());
            }
        }
    }

    @Test
    void shouldSeparateScriptsVisualScriptingTabFromConsoleStatusDrawer() {
        EditorDrawers.Drawer scriptsTab = EditorDrawers.tabs().stream()
            .filter(d -> "Scripts".equals(d.label()))
            .findFirst()
            .orElseThrow();
        EditorDrawers.Drawer consoleDrawer = EditorDrawers.docked().stream()
            .filter(d -> PanelLayout.TOGGLE_CONSOLE.equals(d.actionId()))
            .findFirst()
            .orElseThrow();
        assertEquals(EditorDrawers.TOGGLE_SCRIPTS, scriptsTab.actionId(), "Scripts tab opens visual scripting");
        assertNotEquals(consoleDrawer.actionId(), scriptsTab.actionId(), "Scripts no longer hijacks Console");
        assertFalse(EditorDrawers.docked().contains(scriptsTab), "Scripts is a centre workspace tab, not a bottom dock");
        assertEquals("Console", consoleDrawer.label(), "Console remains independently accessible on the status bar");
        assertEquals("Console", consoleDrawer.statusBarLabel());
        assertFalse(EditorDrawers.tabs().contains(consoleDrawer), "Console stays on the status bar without adding a duplicate top tab");
    }

    @Test
    void shouldRefuseADrawerThatIsNeitherOnTheMapNorDocked() {
        assertThrows(IllegalArgumentException.class, () -> new EditorDrawers.Drawer("Lost", EditorDrawers.Place.MAP, null, null));
        assertThrows(IllegalArgumentException.class,
            () -> new EditorDrawers.Drawer("Both", EditorDrawers.Place.LEFT, "x", WorldStrip.Section.TERRAIN));
        assertThrows(IllegalArgumentException.class, () -> new EditorDrawers.Drawer("Silent", EditorDrawers.Place.BOTTOM, null, null));
    }
}
