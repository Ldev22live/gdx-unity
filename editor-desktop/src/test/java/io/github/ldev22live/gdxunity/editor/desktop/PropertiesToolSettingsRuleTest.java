package io.github.ldev22live.gdxunity.editor.desktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E2E finding X1b: on the Visual Scripting tab, Properties showed the terrain brush's settings. */
class PropertiesToolSettingsRuleTest {

    @Test
    void shouldShowTheMapToolsSettingsWhileTheMapIsOnScreen() {
        assertTrue(EditorApplication.showsMapToolSettings(true, EditorApplication.CENTER_TAB_WORLD));
        assertTrue(EditorApplication.showsMapToolSettings(true, EditorApplication.CENTER_TAB_SCENE));
    }

    @Test
    void shouldShowTheSelectionOnTheVisualScriptingTabEvenWithAMapDrawerOpen() {
        assertFalse(EditorApplication.showsMapToolSettings(true, EditorApplication.CENTER_TAB_GRAPH));
    }

    @Test
    void shouldShowTheSelectionWhenNoMapDrawerIsOpen() {
        assertFalse(EditorApplication.showsMapToolSettings(false, EditorApplication.CENTER_TAB_WORLD));
    }
}
