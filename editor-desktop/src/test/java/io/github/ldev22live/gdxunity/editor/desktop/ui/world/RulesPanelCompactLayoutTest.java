package io.github.ldev22live.gdxunity.editor.desktop.ui.world;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.List.ListStyle;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.scenario.RulesEditor;
import io.github.ldev22live.gdxunity.editor.core.scenario.ScenarioEditor;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.GameMode;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.BoxCollider3DComponent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Verifies Known Issue #20 fix: {@link RulesPanel} in compact STUDIO mode stacks controls, objectives, and rule cards
 * vertically within {@link RulesPanel#COMPACT_WIDTH} without horizontal clipping, while preserving the horizontal
 * WORLD layout when {@code compact == false}.
 */
class RulesPanelCompactLayoutTest {
    private static final File EDITOR_APP = new File("src/main/java/io/github/ldev22live/gdxunity/editor/desktop/EditorApplication.java");

    private static Files previousFiles;
    private static Application previousApp;

    @BeforeAll
    static void setUpHeadlessScene2d() {
        GdxNativesLoader.load();
        previousFiles = Gdx.files;
        previousApp = Gdx.app;
        Gdx.files = mock(Files.class);
        Gdx.app = mock(Application.class);
    }

    @AfterAll
    static void restoreGdx() {
        Gdx.files = previousFiles;
        Gdx.app = previousApp;
    }

    private static Skin createHeadlessSkin() {
        Skin skin = new Skin();
        BitmapFont.BitmapFontData data = new BitmapFont.BitmapFontData();
        data.lineHeight = 16f;
        data.capHeight = 12f;
        data.ascent = -12f;
        data.down = -16f;
        BitmapFont.Glyph space = new BitmapFont.Glyph();
        space.id = ' ';
        space.xadvance = 6;
        data.setGlyph(' ', space);
        for (char c = 33; c < 127; c++) {
            BitmapFont.Glyph g = new BitmapFont.Glyph();
            g.id = c;
            g.width = 6;
            g.height = 12;
            g.xadvance = 7;
            data.setGlyph(c, g);
        }
        Texture dummyTexture = mock(Texture.class);
        when(dummyTexture.getWidth()).thenReturn(64);
        when(dummyTexture.getHeight()).thenReturn(64);
        BitmapFont font = new BitmapFont(data, new Array<>(new TextureRegion[]{new TextureRegion(dummyTexture, 0, 0, 64, 64)}), true);
        BaseDrawable drawable = new BaseDrawable();

        skin.add("default", font);
        skin.add("card-bg", drawable, com.badlogic.gdx.scenes.scene2d.utils.Drawable.class);
        skin.add("success", Color.GREEN);
        skin.add("error", Color.RED);
        skin.add("warning", Color.ORANGE);

        Label.LabelStyle labelStyle = new Label.LabelStyle(font, Color.WHITE);
        skin.add("default", labelStyle);
        skin.add("muted", new Label.LabelStyle(font, Color.LIGHT_GRAY));

        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle(drawable, drawable, drawable, font);
        skin.add("default", buttonStyle);

        TextField.TextFieldStyle fieldStyle = new TextField.TextFieldStyle(font, Color.WHITE, drawable, drawable, drawable);
        skin.add("default", fieldStyle);

        ScrollPane.ScrollPaneStyle scrollStyle = new ScrollPane.ScrollPaneStyle();
        skin.add("default", scrollStyle);

        ListStyle listStyle = new ListStyle(font, Color.WHITE, Color.LIGHT_GRAY, drawable);
        SelectBox.SelectBoxStyle selectStyle = new SelectBox.SelectBoxStyle(font, Color.WHITE, drawable, scrollStyle, listStyle);
        skin.add("default", selectStyle);
        return skin;
    }

    @Test
    void shouldStackScenarioObjectivesAndRulesVerticallyWithinCompactWidthWithoutHorizontalOverflow() throws IOException {
        Scene scene = new Scene("Compact Rules Test");
        scene.setGameMode(GameMode.MODE_3D);
        Entity overlookArea = scene.createEntity("Waterfall Overlook Trigger");
        BoxCollider3DComponent trigger = new BoxCollider3DComponent();
        trigger.setTrigger(true);
        overlookArea.addComponent(trigger);

        EditorState state = new EditorState();
        state.setActiveScene(scene);
        ScenarioEditor scenarioEditor = new ScenarioEditor(state);
        scenarioEditor.createScenario();
        scenarioEditor.addPlayer();
        RulesEditor rulesEditor = new RulesEditor(state);
        rulesEditor.addObjective("Reach the Waterfall Overlook");
        rulesEditor.addRule(); // timer + show message
        rulesEditor.addRule();
        String secondRuleId = rulesEditor.rules().get(1).getString("id");
        String objectiveId = rulesEditor.objectives().get(0).getString("id");
        rulesEditor.setEnterArea(secondRuleId, overlookArea.getId(), RulesEditor.WHO_PLAYER);
        rulesEditor.setEffectType(secondRuleId, 0, RulesEditor.EffectType.COMPLETE_OBJECTIVE);
        rulesEditor.setCompletedObjective(secondRuleId, 0, objectiveId);
        rulesEditor.addEffect(secondRuleId, RulesEditor.EffectType.END_SCENARIO);

        Skin skin = createHeadlessSkin();

        RulesPanel compactPanel = new RulesPanel(skin, state, rulesEditor, Vector3::new, true);
        assertTrue(compactPanel.isCompact());
        compactPanel.act(0.016f);

        ScrollPane rulesScroll = new ScrollPane(compactPanel, skin);
        rulesScroll.setScrollingDisabled(true, false);
        rulesScroll.setSize(250f, 320f);
        rulesScroll.validate();

        assertTrue(compactPanel.getMinWidth() <= RulesPanel.COMPACT_WIDTH + 0.5f,
            "Compact RulesPanel minWidth must fit STUDIO World Settings (228px): " + compactPanel.getMinWidth());
        assertTrue(compactPanel.getPrefWidth() <= RulesPanel.COMPACT_WIDTH + 0.5f,
            "Compact RulesPanel prefWidth must not overflow horizontally: " + compactPanel.getPrefWidth());
        assertEquals(0f, rulesScroll.getMaxX(), 0.01f, "Horizontal scrolling must remain zero in compact STUDIO Rules tab");

        // WORLD fallback 4-arg constructor remains horizontal and wider than a single card
        RulesPanel worldPanel = new RulesPanel(skin, state, rulesEditor, Vector3::new);
        assertFalse(worldPanel.isCompact());
        worldPanel.act(0.016f);
        worldPanel.validate();
        assertTrue(worldPanel.getPrefWidth() > 500f,
            "WORLD RulesPanel retains side-by-side multi-column horizontal layout: " + worldPanel.getPrefWidth());

        String appSource = java.nio.file.Files.readString(EDITOR_APP.toPath(), StandardCharsets.UTF_8);
        assertTrue(appSource.contains("new RulesPanel(skin, editorState, rulesEditor, () -> new Vector3(viewCentre()), true)"),
            "STUDIO World Settings creates RulesPanel in compact mode");
        assertTrue(appSource.contains("rulesScroll.setScrollingDisabled(true, false)"),
            "STUDIO Rules sub-tab disables horizontal scrollbar");
    }
}
