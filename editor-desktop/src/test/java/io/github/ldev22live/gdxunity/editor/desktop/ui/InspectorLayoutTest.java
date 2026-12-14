package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** E2E finding O2: at 1920x1080 the Properties rows ran past the panel (Z fields, long names, a model's path). */
class InspectorLayoutTest {
    private static final float PANEL_WIDTH = 280f;
    private static final float LABEL_CELL_WIDTH = 80f;
    private static final float DELTA = 0.01f;

    private static Files previousFiles;
    private static Application previousApp;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    /**
     * scene2d tables look at {@code Gdx.files} when they are made and recurse without end when there is none, and a scroll pane makes a
     * gesture timer that wants {@code Gdx.app} (no graphics in a unit test, so both are mocks), as in {@code ScrollingBarTest}.
     */
    @BeforeAll
    static void giveScene2dAFilesObject() {
        previousFiles = Gdx.files;
        previousApp = Gdx.app;
        Gdx.files = mock(Files.class);
        Gdx.app = mock(Application.class);
    }

    @AfterAll
    static void restoreFiles() {
        Gdx.files = previousFiles;
        Gdx.app = previousApp;
    }

    @Test
    void shouldGiveTheContentThePanelsWidthWhenARowIsWider() {
        Table content = new Table();
        Table wideRow = new Table();
        content.add(wideRow).prefWidth(PANEL_WIDTH * 3f).minWidth(0f).growX();
        ScrollPane pane = InspectorLayout.verticalOnly(new ScrollPane(content, new ScrollPane.ScrollPaneStyle()));
        pane.setSize(PANEL_WIDTH, 400f);
        pane.layout();

        assertTrue(pane.isScrollingDisabledX());
        assertFalse(pane.isScrollingDisabledY());
        assertEquals(PANEL_WIDTH, content.getWidth(), DELTA, "a wide row must not widen the others");
    }

    @Test
    void shouldLetAPlainScrollPaneWidenTheContent() {
        Table content = new Table();
        content.add(new Table()).prefWidth(PANEL_WIDTH * 3f).minWidth(0f).growX();
        ScrollPane pane = new ScrollPane(content, new ScrollPane.ScrollPaneStyle());
        pane.setSize(PANEL_WIDTH, 400f);
        pane.layout();

        assertTrue(content.getWidth() > PANEL_WIDTH, "the default the fix is for");
    }

    @Test
    void shouldEndALongRowNameInsideItsCell() {
        Skin skin = headlessSkin();
        Label label = InspectorLayout.rowLabel("Angular velocity damping factor", skin);
        Table row = new Table();
        row.add(label).width(LABEL_CELL_WIDTH).left();
        row.setSize(PANEL_WIDTH, 30f);
        row.layout();
        label.layout();

        assertTrue(label.getGlyphLayout().width <= LABEL_CELL_WIDTH + DELTA,
            "drawn " + label.getGlyphLayout().width + " wide in an " + LABEL_CELL_WIDTH + " cell");
        assertEquals("Angular velocity damping factor", label.getText().toString(), "the label keeps its full text");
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
        Skin skin = new Skin();
        skin.add("muted", new Label.LabelStyle(font, Color.LIGHT_GRAY));
        return skin;
    }
}
