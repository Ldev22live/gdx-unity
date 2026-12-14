package io.github.ldev22live.gdxunity.editor.desktop.ui.graph;

import com.badlogic.gdx.math.Rectangle;

import java.util.List;
import java.util.Objects;

/**
 * Where a node added from the palette goes (E2E finding X1b: a new Subtract node landed on top of Event Begin Play and hid it). The
 * wanted spot is kept when it is free; otherwise the node moves down in steps until its box overlaps no other node's box. Pure, so
 * it is tested without a screen.
 */
final class NodePlacement {
    /** The box a node is assumed to take before it is laid out, in canvas units (about a two-pin node). */
    static final float NEW_NODE_WIDTH = 180f;
    /** See {@link #NEW_NODE_WIDTH}. */
    static final float NEW_NODE_HEIGHT = 90f;
    /** Free space kept between a moved node and the one it would have covered, in canvas units. */
    static final float GAP = 16f;
    /** How many steps are tried before the wanted spot is used anyway (a very full graph): nothing is ever refused. */
    static final int MAX_STEPS = 200;

    private NodePlacement() {
    }

    /**
     * The position for a new node asked for at ({@code x}, {@code y}): a node's position is its bottom-left corner on the canvas, y up.
     *
     * @param occupied the boxes of the nodes already on the canvas, in canvas units (x, y is each box's bottom-left corner)
     * @return {x, y} of the free spot: the wanted one, or one below it
     */
    static float[] clearSpot(float x, float y, List<Rectangle> occupied) {
        Objects.requireNonNull(occupied, "occupied cannot be null");
        float bottom = y;
        for (int step = 0; step < MAX_STEPS; step++) {
            Rectangle candidate = new Rectangle(x, bottom, NEW_NODE_WIDTH, NEW_NODE_HEIGHT);
            Rectangle blocker = null;
            for (Rectangle box : occupied) {
                if (box.overlaps(candidate)) {
                    blocker = box;
                    break;
                }
            }
            if (blocker == null) {
                return new float[] {x, bottom};
            }
            // Just under the node in the way
            bottom = blocker.y - GAP - NEW_NODE_HEIGHT;
        }
        return new float[] {x, y};
    }
}
