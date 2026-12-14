package io.github.ldev22live.gdxunity.editor.desktop.ui.menu;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.viewport.StretchViewport;
import io.github.ldev22live.gdxunity.editor.core.action.EditorAction;
import io.github.ldev22live.gdxunity.editor.core.action.EditorActionRegistry;
import io.github.ldev22live.gdxunity.editor.desktop.ui.EditorSkinFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** UI-MD3 phase 5: drop-down and right-click menus drawn with the menu surface, divider and row styles. */
class ContextMenuTest {
    private static final float STAGE_WIDTH = 800f;
    private static final float STAGE_HEIGHT = 600f;

    private static Files previousFiles;
    private static Application previousApp;
    private static Graphics previousGraphics;
    private static GL20 previousGl;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
        previousFiles = Gdx.files;
        previousApp = Gdx.app;
        previousGraphics = Gdx.graphics;
        previousGl = Gdx.gl;
        // The stage sets its viewport when made
        Gdx.gl = mock(GL20.class);
        Gdx.files = mock(Files.class);
        Gdx.app = mock(Application.class);
        Gdx.graphics = mock(Graphics.class);
        when(Gdx.graphics.getWidth()).thenReturn((int) STAGE_WIDTH);
        when(Gdx.graphics.getHeight()).thenReturn((int) STAGE_HEIGHT);
    }

    @AfterAll
    static void restore() {
        Gdx.files = previousFiles;
        Gdx.app = previousApp;
        Gdx.graphics = previousGraphics;
        Gdx.gl = previousGl;
    }

    @Test
    void shouldDrawTheMenuWithTheMenuSurfaceDividerAndRowStyles() {
        Skin skin = headlessSkin();
        Stage stage = new Stage(new StretchViewport(STAGE_WIDTH, STAGE_HEIGHT), mock(Batch.class));
        ContextMenu menu = new ContextMenu(skin);
        menu.show(stage, 10f, 500f, List.of(
            new ContextMenu.Item("Rename", "F2", true, () -> {}),
            ContextMenu.Item.separator(),
            new ContextMenu.Item("Delete", "Del", true, () -> {})));

        Table frame = frameOf(stage);
        assertSame(skin.getDrawable(EditorSkinFactory.MENU_BACKGROUND), frame.getBackground(), "menus sit on the menu surface");
        Table content = (Table) frame.getChildren().first();
        Image divider = (Image) content.getChildren().get(1);
        assertSame(skin.getDrawable(EditorSkinFactory.MENU_DIVIDER), divider.getDrawable(), "groups are split by the menu divider");
        TextButton rename = (TextButton) content.getChildren().first();
        assertSame(skin.get(EditorSkinFactory.MENU_ITEM_STYLE, TextButton.TextButtonStyle.class), rename.getStyle(),
            "rows use the menu row style, whose hover shows on the menu surface");
        assertEquals(ContextMenu.ITEM_HEIGHT, content.getCell(rename).getPrefHeight(), 0.01f);
        stage.dispose();
    }

    @Test
    void shouldRunAnEnabledRowAndCloseButNotRunADisabledOne() {
        Stage stage = new Stage(new StretchViewport(STAGE_WIDTH, STAGE_HEIGHT), mock(Batch.class));
        ContextMenu menu = new ContextMenu(headlessSkin());
        List<String> ran = new ArrayList<>();
        menu.show(stage, 10f, 500f, List.of(
            new ContextMenu.Item("Paste", "", false, () -> ran.add("paste")),
            new ContextMenu.Item("Copy", "", true, () -> ran.add("copy"))));
        Table content = (Table) frameOf(stage).getChildren().first();
        TextButton paste = (TextButton) content.getChildren().get(0);
        TextButton copy = (TextButton) content.getChildren().get(1);

        assertTrue(paste.isDisabled());
        paste.getClickListener().clicked(new InputEvent(), 1f, 1f);
        assertEquals(List.of(), ran, "a disabled row does nothing");
        assertTrue(menu.isOpen());

        copy.getClickListener().clicked(new InputEvent(), 1f, 1f);
        assertEquals(List.of("copy"), ran);
        assertFalse(menu.isOpen(), "choosing a row closes the menu");
        stage.dispose();
    }

    @Test
    void shouldOpenAMenuBarMenuByItsLabelOnlyWhenItExists() {
        EditorActionRegistry actions = new EditorActionRegistry();
        List<String> ran = new ArrayList<>();
        actions.register(EditorAction.builder("test.cube", "Cube", () -> ran.add("cube")).menu("Create", 0).build());
        Stage stage = new Stage(new StretchViewport(STAGE_WIDTH, STAGE_HEIGHT), mock(Batch.class));
        EditorMenuBar bar = new EditorMenuBar(actions, List.of("Create", "Empty"), headlessSkin());
        assertEquals(List.of("Create"), bar.getMenuLabels(), "a menu with no actions is left out");
        assertFalse(bar.openMenu("Create"), "a bar not on a stage cannot open a menu");

        stage.addActor(bar);
        assertFalse(bar.openMenu("Settings"));
        assertFalse(bar.isMenuOpen());
        assertTrue(bar.openMenu("Create"));
        TextButton cube = (TextButton) ((Table) frameOf(stage).getChildren().first()).getChildren().first();
        assertEquals("Cube", cube.getText().toString());
        cube.getClickListener().clicked(new InputEvent(), 1f, 1f);
        assertEquals(List.of("cube"), ran);
        assertFalse(bar.isMenuOpen());
        stage.dispose();
    }

    /** The menu frame is the last actor the menu adds, above its click-outside layer. */
    private static Table frameOf(Stage stage) {
        Actor last = stage.getActors().peek();
        return (Table) last;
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
        skin.add(EditorSkinFactory.MENU_BACKGROUND, new BaseDrawable(), Drawable.class);
        skin.add(EditorSkinFactory.MENU_DIVIDER, new BaseDrawable(), Drawable.class);
        skin.add("text-muted", Color.GRAY);
        for (String style : new String[] {"default", "muted"}) {
            skin.add(style, new Label.LabelStyle(font, Color.WHITE));
        }
        TextButton.TextButtonStyle row = new TextButton.TextButtonStyle();
        row.font = font;
        skin.add(EditorSkinFactory.MENU_ITEM_STYLE, row);
        skin.add("flat", row);
        return skin;
    }
}
