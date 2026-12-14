package io.github.ldev22live.gdxunity.engine.desktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The GDXUNITY_GAME_WINDOW testing aid (V10): the game window's size for measurements at other sizes. */
class DesktopLauncherWindowSizeTest {

    @Test
    void shouldKeepTheDefaultSizeWhenTheAidIsUnsetOrBlank() {
        assertArrayEquals(new int[] {1280, 720}, DesktopLauncher.windowSize(null));
        assertArrayEquals(new int[] {1280, 720}, DesktopLauncher.windowSize("  "));
    }

    @Test
    void shouldReadWidthByHeight() {
        assertArrayEquals(new int[] {1920, 1080}, DesktopLauncher.windowSize("1920x1080"));
        assertArrayEquals(new int[] {1366, 768}, DesktopLauncher.windowSize(" 1366X768 "));
    }

    @Test
    void shouldRefuseTextThatIsNotASizeOrIsTooSmall() {
        assertTrue(assertThrows(IllegalArgumentException.class, () -> DesktopLauncher.windowSize("full"))
            .getMessage().contains("GDXUNITY_GAME_WINDOW"));
        assertThrows(IllegalArgumentException.class, () -> DesktopLauncher.windowSize("1920*1080"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> DesktopLauncher.windowSize("200x100"))
            .getMessage().contains("smaller"));
    }
}
