package io.github.ldev22live.gdxunity.editor.core.theme;

import com.badlogic.gdx.graphics.Color;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UI-MD3 design tokens: the tonal selected state, outline and secondary accent, and their fallbacks for older palettes. */
class EditorThemePaletteTest {

    @Test
    void shouldGiveTheDarkThemeATonalSelectedStateThatIsNotTheBrightPrimary() {
        EditorThemePalette dark = EditorThemePalette.createDarkPalette();

        assertNotEquals(dark.getPrimary(), dark.getSecondaryContainer(), "a selected control is tonal, not the primary fill");
        assertTrue(luminance(dark.getSecondaryContainer()) < luminance(dark.getPrimary()), "the tonal fill is darker than the primary");
        assertTrue(luminance(dark.getOnSecondaryContainer()) - luminance(dark.getSecondaryContainer()) > 0.5f,
            "text on the tonal fill keeps a high contrast");
        assertTrue(luminance(dark.getOutline()) > luminance(dark.getSurface()), "field edges show against the panel");
    }

    @Test
    void shouldFallBackToExistingTokensWhenAPaletteLeavesTheNewOnesOut() {
        Color selection = new Color(0.2f, 0.3f, 0.4f, 1f);
        Color text = new Color(0.9f, 0.9f, 0.9f, 1f);
        Color border = new Color(0.3f, 0.3f, 0.3f, 1f);
        Color primary = new Color(0.3f, 0.6f, 1f, 1f);
        Color any = new Color(0.5f, 0.5f, 0.5f, 1f);
        EditorThemePalette palette = new EditorThemePalette.Builder()
            .background(any).surface(any).surfaceVariant(any).surfaceElevated(any).header(any).subheader(any)
            .textPrimary(text).textSecondary(any).textMuted(any).textOnAccent(any)
            .border(border).borderMuted(any).splitHandle(any)
            .primary(primary).primaryActive(any).selection(selection).cursor(any).focus(any)
            .success(any).warning(any).error(any).disabled(any).playTint(any)
            .build();

        assertSame(selection, palette.getSecondaryContainer());
        assertSame(text, palette.getOnSecondaryContainer());
        assertSame(border, palette.getOutline());
        assertSame(primary, palette.getSecondaryAccent());
    }

    @Test
    void shouldKeepTheLightThemesTonalTextDarkOnItsLightFill() {
        EditorThemePalette light = EditorThemePalette.createLightPalette();

        assertTrue(luminance(light.getSecondaryContainer()) - luminance(light.getOnSecondaryContainer()) > 0.5f);
        assertEquals(1f, light.getSecondaryContainer().a);
    }

    /** Relative luminance (sRGB weights), enough to compare contrast. */
    private static float luminance(Color color) {
        return 0.2126f * color.r + 0.7152f * color.g + 0.0722f * color.b;
    }
}
