package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.log.EditorLog;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** UI-MD3 phase 2: the panel header bar shared by the Outline, Properties and Console panels. */
class PanelHeaderTest {
    private static final float WIDTH = 400f;
    private static final float DELTA = 0.01f;
    private static final String[] ICONS = {"add", "duplicate", "delete", "close"};

    private static Files previousFiles;
    private static Application previousApp;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    /** scene2d wants {@code Gdx.files} and {@code Gdx.app} when tables and scroll panes are made (as in {@code InspectorLayoutTest}). */
    @BeforeAll
    static void giveScene2dAFilesObject() {
        previousFiles = Gdx.files;
        previousApp = Gdx.app;
        Gdx.files = mock(Files.class);
        Gdx.app = mock(Application.class);
        // The console rebuilds on the render thread; here that is now
        doAnswer(call -> {
            ((Runnable) call.getArgument(0)).run();
            return null;
        }).when(Gdx.app).postRunnable(any(Runnable.class));
    }

    @AfterAll
    static void restoreFiles() {
        Gdx.files = previousFiles;
        Gdx.app = previousApp;
    }

    @Test
    void shouldShowTheTitleAndCountAndRunEachIconAction() {
        PanelHeader header = new PanelHeader(headlessSkin(), "Outline");
        header.setCount(10);
        List<String> ran = new ArrayList<>();
        header.addAction("add", "Create entity", () -> ran.add("add"));
        header.addAction("delete", "Delete selection", () -> ran.add("delete"));

        for (ImageButton button : header.getActionButtons()) {
            button.fire(new ChangeListener.ChangeEvent());
        }

        assertEquals("Outline", header.getTitleLabel().getText().toString());
        assertSame(header, header.getTitleLabel().getParent(), "a title is shown");
        assertEquals("10", header.getCountText());
        assertEquals(List.of("add", "delete"), ran);
        assertEquals("Create entity", PanelHeader.tooltipOf(header.getActionButtons().get(0)));
        assertEquals("Delete selection", PanelHeader.tooltipOf(header.getActionButtons().get(1)));
    }

    @Test
    void shouldNotLeaveAnActionLitAfterAClick() {
        PanelHeader header = new PanelHeader(headlessSkin(), "Outline");
        List<String> ran = new ArrayList<>();
        ImageButton add = header.addAction("add", "Create entity", () -> ran.add("add"));

        // A user's click (not toggle(), which is a programmatic change the momentary button does not report)
        add.getClickListener().clicked(new InputEvent(), 1f, 1f);

        assertEquals(List.of("add"), ran, "the click runs the action once");
        assertTrue(!add.isChecked(), "an action is not a switch: it is not left in the checked (lit) state");
    }

    @Test
    void shouldChangeAnActionsTooltip() {
        PanelHeader header = new PanelHeader(headlessSkin(), "Assets");
        ImageButton view = header.addAction("add", "Show as list", () -> { });

        PanelHeader.setTooltip(view, "Show as grid");

        assertEquals("Show as grid", PanelHeader.tooltipOf(view));
        assertThrows(IllegalArgumentException.class, () -> PanelHeader.setTooltip(new Label("x", headlessSkin(), "caption"), "y"));
    }

    @Test
    void shouldRefuseAnIconActionWithoutATooltip() {
        PanelHeader header = new PanelHeader(headlessSkin(), "Outline");

        assertThrows(IllegalArgumentException.class, () -> header.addAction("add", " ", () -> { }));
        assertThrows(IllegalArgumentException.class, () -> header.setCount(-1));
    }

    @Test
    void shouldGiveTheMiddleSlotTheSpareWidthAndKeepTheActionsAtTheRight() {
        PanelHeader header = new PanelHeader(headlessSkin(), "Outline");
        header.getMiddle().add(new Label("filter", headlessSkin(), "caption")).growX();
        header.addAction("add", "Create entity", () -> { });
        header.setSize(WIDTH, PanelHeader.HEIGHT);
        header.layout();

        ImageButton last = header.getActionButtons().get(0);
        float rightEdge = last.localToAscendantCoordinates(header, new Vector2(last.getWidth(), 0f)).x;
        assertEquals(PanelHeader.ACTION_SIZE, last.getWidth(), DELTA);
        assertTrue(rightEdge > WIDTH - PanelHeader.ACTION_SIZE, "the action sits at the right edge, at " + rightEdge);
        assertTrue(header.getMiddle().getWidth() > WIDTH / 2f, "the middle takes the spare width: " + header.getMiddle().getWidth());
    }

    @Test
    void shouldLeaveOutAnEmptyTitle() {
        PanelHeader header = new PanelHeader(headlessSkin(), "");

        assertNull(header.getTitleLabel().getParent(), "no empty title cell");
    }

    @Test
    void shouldFilterTheConsoleWithTheCheckedChipAndClearItWithTheIcon() {
        EditorLog log = new EditorLog();
        log.info("Editor", "hello");
        log.warning("Editor", "careful");
        OutputLogPanel panel = new OutputLogPanel(log, headlessSkin());
        PanelHeader header = panel.getHeader();
        List<TextButton> chips = new ArrayList<>();
        for (Actor actor : header.getMiddle().getChildren()) {
            if (actor instanceof TextButton chip) {
                chips.add(chip);
            }
        }

        assertEquals(List.of("All", "Warnings", "Errors"), chips.stream().map(c -> c.getText().toString()).toList());
        assertTrue(chips.get(0).isChecked(), "All is lit at first");
        assertEquals("2 messages", header.getCountText());

        chips.get(1).setChecked(true);
        assertEquals(EditorLog.Severity.WARNING, panel.getMinimumSeverity());
        assertTrue(!chips.get(0).isChecked(), "one chip is lit at a time");
        assertEquals("1 message", header.getCountText());

        ImageButton clear = header.getActionButtons().get(0);
        assertEquals("Clear the console", PanelHeader.tooltipOf(clear));
        clear.fire(new ChangeListener.ChangeEvent());
        assertEquals("0 messages", header.getCountText());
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
        Drawable plain = new BaseDrawable();
        skin.add("subheader-bg", plain, Drawable.class);
        skin.add("panel-bg", plain, Drawable.class);
        for (String style : new String[] {"panel-title", "caption", "default", "warning", "error", "muted"}) {
            skin.add(style, new Label.LabelStyle(font, Color.WHITE));
        }
        for (String icon : ICONS) {
            skin.add(EditorSkinFactory.TOOL_STYLE_PREFIX + icon, new ImageButton.ImageButtonStyle());
        }
        TextButton.TextButtonStyle chip = new TextButton.TextButtonStyle();
        chip.font = font;
        skin.add("chip", chip);
        skin.add("default", new TextTooltip.TextTooltipStyle(new Label.LabelStyle(font, Color.WHITE), plain));
        skin.add("default", new ScrollPane.ScrollPaneStyle());
        return skin;
    }
}
