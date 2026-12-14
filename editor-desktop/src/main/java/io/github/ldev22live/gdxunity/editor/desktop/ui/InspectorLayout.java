package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.TextTooltip;

import java.util.Objects;

/**
 * Layout rules shared by the Details (inspector) rows (V07-002).
 *
 * <p>A scene2d text field asks for about 150 pixels, and a growing cell keeps that as its minimum, so a row of three fields plus a
 * label asked for about 500 pixels and the 280-pixel Properties panel cut its last fields and buttons off. A field cell made with
 * {@link #sharedWidth} asks for nothing and shares whatever width its row has, so every row fits the panel.
 */
public final class InspectorLayout {
    private InspectorLayout() {}

    /**
     * Makes {@code cell} take an equal share of its row's spare width instead of its widget's preferred width.
     *
     * @param cell the cell of a field in an inspector row
     * @return the same cell, for chaining
     */
    public static <T extends Actor> Cell<T> sharedWidth(Cell<T> cell) {
        Objects.requireNonNull(cell, "cell cannot be null");
        return cell.growX().minWidth(0f).prefWidth(0f);
    }

    /**
     * A row's name label (E2E finding O2): a name longer than its fixed-width cell ends in "..." instead of running into the field or
     * checkbox beside it, and the full name shows as a tooltip.
     */
    public static Label rowLabel(String text, Skin skin) {
        Objects.requireNonNull(text, "text cannot be null");
        Objects.requireNonNull(skin, "skin cannot be null");
        Label label = new Label(text, skin, "muted");
        label.setEllipsis(true);
        if (skin.has("default", TextTooltip.TextTooltipStyle.class)) {
            label.addListener(new TextTooltip(text, skin));
        }
        return label;
    }

    /**
     * Makes {@code pane} scroll up and down only (E2E finding O2). A pane that also scrolls sideways lets one long row (a model's
     * path, say) widen every row, which pushed the Z fields of Position, Rotation and Scale off the panel's right edge and put a
     * scrollbar over the path. Scrolling only vertically gives the content exactly the panel's width.
     *
     * @return the same pane, for chaining
     */
    public static ScrollPane verticalOnly(ScrollPane pane) {
        Objects.requireNonNull(pane, "pane cannot be null");
        pane.setScrollingDisabled(true, false);
        pane.setFadeScrollBars(false);
        return pane;
    }
}
