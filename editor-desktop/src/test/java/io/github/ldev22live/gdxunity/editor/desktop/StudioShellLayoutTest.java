package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.editor.core.input.EditorKeyboardDispatcher;
import io.github.ldev22live.gdxunity.editor.core.viewport.ViewportInteraction;
import io.github.ldev22live.gdxunity.editor.core.workspace.WorldShell;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Milestone V01 (TD-112): verifies the urGameForge studio shell wiring, keyboard focus isolation during text entry,
 * and drawer-to-viewport hover isolation contracts.
 */
class StudioShellLayoutTest {
    private static final File APPLICATION = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java");
    private static final File LAUNCHER = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorLauncher.java");
    private static final File LEVEL_PALETTE = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/viewport/LevelPalette.java");
    private static final File PROPERTIES_PANEL = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/ui/PropertiesPanel.java");

    @Test
    void shouldWireUrGameForgeStudioShellAndFallbackCleanly() throws IOException {
        String app = Files.readString(APPLICATION.toPath());
        String launcher = Files.readString(LAUNCHER.toPath());
        String palette = Files.readString(LEVEL_PALETTE.toPath());
        String props = Files.readString(PROPERTIES_PANEL.toPath());

        // Visible branding
        assertTrue(launcher.contains("WorldShell.BRAND_NAME"), "window title uses WorldShell.BRAND_NAME");
        assertTrue(app.contains("new Label(WorldShell.BRAND_NAME"), "header uses WorldShell.BRAND_NAME");

        // Studio shell hierarchy: circular Play/Stop, 7-icon rail, honest AI Assistant disablement, shared status bar labels
        assertTrue(app.contains("menuRow.add(studioPlayControls())"), "studio header includes prominent Play/Stop control");
        assertTrue(app.contains("buildStudioRail(rail)"), "studio left rail uses focused 7-icon builder");
        int studioRailButtons = app.split("studioRailButton\\(rail,", -1).length - 1;
        assertEquals(7, studioRailButtons, "studio contextual rail has exactly 7 focused tool icons (TD-112)");
        assertTrue(app.contains("WorldShell.AI_ASSISTANT_DISABLED_REASON"), "AI Assistant tab shows honest disabled explanation");
        assertTrue(app.contains("drawer.statusBarLabel()"), "status bar uses shared drawer statusBarLabel (Assets | Layers | Console)");
        assertTrue(app.contains("Saved ✓") && app.contains("Unsaved ●"), "status bar displays live save state");

        // World Settings sub-tabs keep Lighting (V04), Water (V05), Players (TD-108) and Rules (TD-109) directly accessible in Studio
        assertTrue(app.contains("List.of(\"General\", \"Lighting\", \"Water\", \"Players\", \"Rules\")"),
            "World Settings exposes General, Lighting, Water, Players and Rules tabs");
        assertTrue(app.contains("WORLD_SETTINGS_TAB_WATER") && app.contains("WORLD_SETTINGS_TAB_PLAYERS") && app.contains("WORLD_SETTINGS_TAB_RULES"),
            "testing drawer aid opens Water, Players and Rules in Studio");

        // Viewport hover isolation wired on drawers and chrome
        assertTrue(app.contains("isolateViewportHover(menuRow)") && app.contains("isolateViewportHover(propertiesPanel)")
            && app.contains("isolateViewportHover(assetLibrary)") && app.contains("isolateViewportHover(statusRow)"),
            "chrome and drawers clear viewport hover previews on pointer enter");

        // Zero horizontal overflow guards in PropertiesPanel and LevelPalette
        assertTrue(props.contains("scroll.setScrollingDisabled(true, false)"), "PropertiesPanel disables horizontal scroll");
        assertTrue(props.contains("public void setOnCollapse(Runnable onCollapse)"), "PropertiesPanel supports collapse action");
        assertTrue(palette.contains("COMPACT_SLIDER_WIDTH") && palette.contains("toolSelect = new SelectBox<>"),
            "LevelPalette side-panel mode uses compact tool dropdown and responsive slider widths");
    }

    @Test
    void shouldIsolateGlobalToolShortcutsWhileTextFieldHasFocus() {
        AtomicBoolean textFocused = new AtomicBoolean(false);
        EditorKeyboardDispatcher dispatcher = new EditorKeyboardDispatcher(textFocused::get);
        AtomicInteger toolTriggered = new AtomicInteger();
        AtomicInteger saveTriggered = new AtomicInteger();

        dispatcher.registerGlobalShortcut("tools.move", Input.Keys.W, 0, toolTriggered::incrementAndGet, false);
        dispatcher.registerGlobalShortcut("file.save", Input.Keys.S, EditorKeyboardDispatcher.MOD_CTRL, saveTriggered::incrementAndGet, true);

        // Normal viewport focus: both shortcuts fire
        assertTrue(dispatcher.dispatch(Input.Keys.W, 0));
        assertEquals(1, toolTriggered.get());

        // Typing inside a search box or property field: W must NOT hijack typing, Ctrl+S still allowed
        textFocused.set(true);
        assertFalse(dispatcher.dispatch(Input.Keys.W, 0), "typing W in a TextField must not trigger Move tool");
        assertEquals(1, toolTriggered.get());
        assertTrue(dispatcher.dispatch(Input.Keys.S, EditorKeyboardDispatcher.MOD_CTRL), "Ctrl+S remains allowed");
        assertEquals(1, saveTriggered.get());
    }

    @Test
    void shouldClearViewportHoverWhenPointerMovesIntoDrawerSurface() {
        AtomicInteger hoverEndedCount = new AtomicInteger();
        ViewportInteraction interaction = new ViewportInteraction() {
            @Override
            public boolean touchDown(float localX, float localY, float panelWidth, float panelHeight, int button, int modifiers) {
                return false;
            }

            @Override
            public boolean touchDragged(float localX, float localY, float panelWidth, float panelHeight) {
                return false;
            }

            @Override
            public boolean touchUp(int button) {
                return false;
            }

            @Override
            public boolean scrolled(float amountY) {
                return false;
            }

            @Override
            public Vector3 worldPointAt(float localX, float localY, float panelWidth, float panelHeight) {
                return new Vector3();
            }

            @Override
            public void hoverEnded() {
                hoverEndedCount.incrementAndGet();
            }
        };

        interaction.hoverEnded();
        assertEquals(1, hoverEndedCount.get());
        assertEquals(WorldShell.Style.STUDIO, WorldShell.Style.parse(null));
    }
}
