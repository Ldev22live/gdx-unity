package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** UI-MD3 phase 3: the Properties panel's switches (were "[x]" / "[ ]" text) and section chevrons (were "+" / "-"). */
class InspectorControlsTest {
    private static Files previousFiles;
    private static Application previousApp;
    private static Skin skin;
    private static CheckBox.CheckBoxStyle switchStyle;

    @BeforeAll
    static void setUp() {
        GdxNativesLoader.load();
        previousFiles = Gdx.files;
        previousApp = Gdx.app;
        Gdx.files = mock(Files.class);
        Gdx.app = mock(Application.class);
        skin = headlessSkin();
    }

    @AfterAll
    static void restore() {
        Gdx.files = previousFiles;
        Gdx.app = previousApp;
    }

    @Test
    void shouldShowTheValueWithoutCommittingAndCommitEachFlip() {
        List<Boolean> commits = new ArrayList<>();

        CheckBox toggle = InspectorControls.switchToggle(skin, "", true, "Enabled", commits::add);

        assertSame(switchStyle, toggle.getStyle(), "drawn as a switch");
        assertTrue(toggle.isChecked(), "shows the current value");
        assertTrue(commits.isEmpty(), "showing the value is not an edit");
        assertEquals("Enabled", PanelHeader.tooltipOf(toggle));

        toggle.toggle();
        toggle.toggle();
        assertEquals(List.of(false, true), commits, "one commit per flip, with the new value");
    }

    @Test
    void shouldKeepTheTextOfALabelledSwitch() {
        CheckBox toggle = InspectorControls.switchToggle(skin, "Is Trigger / Sensor", false, null, value -> { });

        assertEquals("Is Trigger / Sensor", toggle.getText().toString());
        assertFalse(toggle.isChecked());
        assertNull(PanelHeader.tooltipOf(toggle), "no tooltip asked for");
    }

    @Test
    void shouldPointTheChevronByStateAndRunTheToggle() {
        List<String> ran = new ArrayList<>();

        ImageButton open = InspectorControls.sectionChevron(skin, false, () -> ran.add("open"));
        ImageButton folded = InspectorControls.sectionChevron(skin, true, () -> ran.add("folded"));
        open.fire(new ChangeListener.ChangeEvent());

        assertSame(skin.get(EditorSkinFactory.TOOL_STYLE_PREFIX + InspectorControls.CHEVRON_OPEN, ImageButton.ImageButtonStyle.class),
            open.getStyle());
        assertSame(skin.get(EditorSkinFactory.TOOL_STYLE_PREFIX + InspectorControls.CHEVRON_FOLDED, ImageButton.ImageButtonStyle.class),
            folded.getStyle());
        assertEquals("Collapse", PanelHeader.tooltipOf(open));
        assertEquals("Expand", PanelHeader.tooltipOf(folded));
        assertEquals(List.of("open"), ran);
    }

    @Test
    void shouldDrawTheChevronsWithTheSkinsIconSet() {
        // The style names the panel asks for must be tool icons, which the skin factory registers as "tool-<name>"
        for (String name : List.of(InspectorControls.CHEVRON_OPEN, InspectorControls.CHEVRON_FOLDED, "delete")) {
            assertTrue(EditorSkinFactory.EditorIcon.valueOf(name.toUpperCase(Locale.ROOT)).tool, name + " is a tool icon");
        }
    }

    private static Skin headlessSkin() {
        BitmapFont.BitmapFontData data = new BitmapFont.BitmapFontData();
        data.lineHeight = 16f;
        data.capHeight = 12f;
        data.ascent = -12f;
        data.down = -16f;
        for (char c = 32; c < 127; c++) {
            BitmapFont.Glyph glyph = new BitmapFont.Glyph();
            glyph.id = c;
            glyph.width = 6;
            glyph.height = 12;
            glyph.xadvance = 7;
            data.setGlyph(c, glyph);
        }
        Texture texture = mock(Texture.class);
        when(texture.getWidth()).thenReturn(64);
        when(texture.getHeight()).thenReturn(64);
        BitmapFont font = new BitmapFont(data, new Array<>(new TextureRegion[] {new TextureRegion(texture, 0, 0, 64, 64)}), true);
        Skin result = new Skin();
        Drawable plain = new BaseDrawable();
        switchStyle = new CheckBox.CheckBoxStyle(plain, plain, font, Color.WHITE);
        result.add(InspectorControls.SWITCH_STYLE, switchStyle);
        result.add(EditorSkinFactory.TOOL_STYLE_PREFIX + InspectorControls.CHEVRON_OPEN, new ImageButton.ImageButtonStyle());
        result.add(EditorSkinFactory.TOOL_STYLE_PREFIX + InspectorControls.CHEVRON_FOLDED, new ImageButton.ImageButtonStyle());
        result.add("default", new TextTooltip.TextTooltipStyle(new Label.LabelStyle(font, Color.WHITE), plain));
        return result;
    }
}
