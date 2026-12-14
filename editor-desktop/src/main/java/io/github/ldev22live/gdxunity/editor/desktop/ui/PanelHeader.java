package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * The header bar shared by the editor's panels (UI-MD3 phase 2): the panel's title, an optional count as a caption, a middle slot that
 * takes the spare width (a filter field, chips) and icon-only actions at the right, each with its name as a tool tip.
 *
 * <p>An empty title leaves the title out, for a panel whose tab already names it (the Console).
 */
public class PanelHeader extends Table {
    /** Height of the header bar, in UI pixels. */
    public static final float HEIGHT = 30f;
    /** Width and height of an icon action. */
    public static final float ACTION_SIZE = 24f;
    /** Space before the title, the count and the middle slot. */
    private static final float GAP = 8f;
    /** Space between two icon actions. */
    private static final float ACTION_GAP = 2f;
    /** Space after the last icon action. */
    private static final float END_PAD = 4f;

    private final Skin skin;
    private final Label count;
    private final Table middle;
    private final Table actions;
    private final List<ImageButton> actionButtons = new ArrayList<>();
    private final Label title;

    /**
     * @param skin  the editor skin; needs the {@code subheader-bg} drawable and the {@code panel-title} and {@code caption} label styles
     * @param title the panel's name in sentence case, or "" to leave it out
     */
    public PanelHeader(Skin skin, String title) {
        super(skin);
        this.skin = Objects.requireNonNull(skin, "skin cannot be null");
        Objects.requireNonNull(title, "title cannot be null");
        setBackground("subheader-bg");
        left();
        this.title = new Label(title, skin, "panel-title");
        this.count = new Label("", skin, "caption");
        this.middle = new Table(skin);
        this.middle.left();
        this.actions = new Table(skin);
        if (!title.isEmpty()) {
            add(this.title).left().padLeft(GAP);
        }
        add(count).left().padLeft(title.isEmpty() ? GAP : GAP / 2f);
        add(middle).growX().minWidth(0f).left().padLeft(GAP);
        add(actions).right().padRight(END_PAD);
    }

    /** Shows {@code value} as the count after the title, e.g. the number of entities. */
    public void setCount(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("count cannot be negative: " + value);
        }
        setCountText(Integer.toString(value));
    }

    /** Shows {@code text} where the count goes, e.g. "3 messages"; "" hides it. */
    public void setCountText(String text) {
        Objects.requireNonNull(text, "text cannot be null");
        if (!text.contentEquals(count.getText())) {
            count.setText(text);
        }
    }

    /** The count as shown. */
    public String getCountText() {
        return count.getText().toString();
    }

    /** The title label; it is not added to the bar when the title is "". */
    public Label getTitleLabel() {
        return title;
    }

    /** The slot between the count and the actions, which takes the spare width. */
    public Table getMiddle() {
        return middle;
    }

    /**
     * Adds an icon-only action at the right.
     *
     * @param icon    the {@link EditorSkinFactory.EditorIcon} name in lower case, e.g. "add"
     * @param tooltip what the action does; shown on hover, as the button has no text
     * @param action  run when the button is pressed
     */
    public ImageButton addAction(String icon, String tooltip, Runnable action) {
        Objects.requireNonNull(icon, "icon cannot be null");
        Objects.requireNonNull(action, "action cannot be null");
        if (tooltip == null || tooltip.isBlank()) {
            throw new IllegalArgumentException("an icon-only action needs a tooltip: " + icon);
        }
        // Momentary: an action is not a switch, so a click must not leave it lit in the style's checked state
        ImageButton button = MomentaryButtons.momentary(
            new ImageButton(skin, EditorSkinFactory.TOOL_STYLE_PREFIX + icon.toLowerCase(Locale.ROOT)));
        button.addListener(new TextTooltip(tooltip, skin));
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        actions.add(button).size(ACTION_SIZE).padLeft(ACTION_GAP);
        actionButtons.add(button);
        return button;
    }

    /** The icon actions, left to right. */
    public List<ImageButton> getActionButtons() {
        return List.copyOf(actionButtons);
    }

    /** Changes the text of the tool tip on {@code actor}, which must have one (e.g. an action whose meaning flips). */
    public static void setTooltip(Actor actor, String text) {
        Objects.requireNonNull(actor, "actor cannot be null");
        Objects.requireNonNull(text, "text cannot be null");
        for (EventListener listener : actor.getListeners()) {
            if (listener instanceof TextTooltip tooltip) {
                tooltip.getActor().setText(text);
                return;
            }
        }
        throw new IllegalArgumentException("the actor has no tool tip to change: " + actor);
    }

    /** The tool tip text of an actor made by {@link #addAction}, or null when it has none. */
    public static String tooltipOf(Actor actor) {
        Objects.requireNonNull(actor, "actor cannot be null");
        for (EventListener listener : actor.getListeners()) {
            if (listener instanceof TextTooltip tooltip) {
                return tooltip.getActor().getText().toString();
            }
        }
        return null;
    }
}
