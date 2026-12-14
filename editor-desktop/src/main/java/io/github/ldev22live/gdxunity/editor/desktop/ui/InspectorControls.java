package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Small controls shared by the Properties panel's editors (UI-MD3 phase 3): an on/off switch in place of the "[x]" / "[ ]" text
 * buttons, and the chevron that folds a section.
 */
public final class InspectorControls {
    /** The skin's switch style (a track and thumb, see {@code EditorSkinFactory}). */
    public static final String SWITCH_STYLE = "switch";
    /** Icon of a folded section: a chevron pointing right. */
    public static final String CHEVRON_FOLDED = "chevron_right";
    /** Icon of an open section: a chevron pointing down. */
    public static final String CHEVRON_OPEN = "chevron_down";

    private InspectorControls() {}

    /**
     * An on/off switch showing {@code value}; each flip by the user passes the new value to {@code onCommit} (one undo step each, as
     * the text toggles did).
     *
     * @param text    the switch's label after the track, or "" when a row label already names it
     * @param tooltip what the switch turns on and off; null for none
     */
    public static CheckBox switchToggle(Skin skin, String text, boolean value, String tooltip, Consumer<Boolean> onCommit) {
        Objects.requireNonNull(skin, "skin cannot be null");
        Objects.requireNonNull(text, "text cannot be null");
        Objects.requireNonNull(onCommit, "onCommit cannot be null");
        CheckBox toggle = new CheckBox(text, skin, SWITCH_STYLE);
        // Set before the listener, so showing the current value commits nothing
        toggle.setChecked(value);
        if (!text.isEmpty()) {
            toggle.getLabelCell().padLeft(6f);
        }
        if (tooltip != null && !tooltip.isBlank()) {
            toggle.addListener(new TextTooltip(tooltip, skin));
        }
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onCommit.accept(toggle.isChecked());
            }
        });
        return toggle;
    }

    /**
     * The chevron at the start of a section header: pointing down while open, right while folded, named "Collapse" or "Expand" on
     * hover; pressing it runs {@code onToggle}.
     */
    public static ImageButton sectionChevron(Skin skin, boolean folded, Runnable onToggle) {
        Objects.requireNonNull(skin, "skin cannot be null");
        Objects.requireNonNull(onToggle, "onToggle cannot be null");
        ImageButton chevron = MomentaryButtons.momentary(
            new ImageButton(skin, EditorSkinFactory.TOOL_STYLE_PREFIX + (folded ? CHEVRON_FOLDED : CHEVRON_OPEN)));
        chevron.addListener(new TextTooltip(folded ? "Expand" : "Collapse", skin));
        chevron.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onToggle.run();
            }
        });
        return chevron;
    }
}
