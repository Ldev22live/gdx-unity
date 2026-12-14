package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;

import java.util.Objects;

/**
 * Buttons that act once per click. A scene2d button toggles its checked state on every click, and a style with a {@code checked}
 * drawable (the editor's {@code flat} style) then keeps it highlighted as if it were switched on (E2E finding X1b). A momentary
 * button is unchecked again as soon as its click has been handled, so it looks pressed only while it is pressed.
 */
public final class MomentaryButtons {
    private MomentaryButtons() {
    }

    /**
     * Makes {@code button} momentary and returns it. Its own listeners still see each click once; clearing the checked state fires no
     * second change event, because the button's programmatic change events are turned off.
     */
    public static <T extends Button> T momentary(T button) {
        Objects.requireNonNull(button, "button cannot be null");
        button.setProgrammaticChangeEvents(false);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (button.isChecked()) {
                    button.setChecked(false);
                }
            }
        });
        return button;
    }
}
