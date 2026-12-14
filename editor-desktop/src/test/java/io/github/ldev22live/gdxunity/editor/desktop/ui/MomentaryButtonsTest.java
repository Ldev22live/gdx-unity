package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/** E2E finding X1b: toolbar buttons stayed highlighted after a click, as if switched on. */
class MomentaryButtonsTest {
    private static Files previousFiles;
    private static Application previousApp;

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
    void shouldLeaveAPlainButtonCheckedAfterAClick() {
        Button plain = new Button(new Button.ButtonStyle());
        click(plain);
        assertTrue(plain.isChecked(), "the scene2d default the fix is for: a click checks the button");
    }

    @Test
    void shouldUncheckAMomentaryButtonAfterEachClick() {
        Button button = MomentaryButtons.momentary(new Button(new Button.ButtonStyle()));
        click(button);
        assertFalse(button.isChecked());
        click(button);
        assertFalse(button.isChecked());
    }

    @Test
    void shouldRunTheButtonsActionOncePerClick() {
        Button button = new Button(new Button.ButtonStyle());
        AtomicInteger runs = new AtomicInteger();
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                runs.incrementAndGet();
            }
        });
        assertSame(button, MomentaryButtons.momentary(button));
        click(button);
        click(button);
        assertEquals(2, runs.get(), "unchecking after a click must not fire a second change");
    }

    @Test
    void shouldRefuseANullButton() {
        assertThrows(NullPointerException.class, () -> MomentaryButtons.momentary(null));
    }

    private static void click(Button button) {
        button.getClickListener().clicked(new InputEvent(), 1f, 1f);
    }
}
