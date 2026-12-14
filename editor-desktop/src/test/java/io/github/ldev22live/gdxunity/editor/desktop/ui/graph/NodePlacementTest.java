package io.github.ldev22live.gdxunity.editor.desktop.ui.graph;

import com.badlogic.gdx.math.Rectangle;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** E2E finding X1b: a node added from the palette landed on top of Event Begin Play and hid it. */
class NodePlacementTest {
    private static final float DELTA = 1e-4f;

    @Test
    void shouldKeepTheWantedSpotWhenItIsFree() {
        Rectangle elsewhere = new Rectangle(1000f, 1000f, 200f, 100f);
        assertArrayEquals(new float[] {10f, 20f}, NodePlacement.clearSpot(10f, 20f, List.of(elsewhere)), DELTA);
    }

    @Test
    void shouldMoveANewNodeBelowTheNodeItWouldCover() {
        Rectangle beginPlay = new Rectangle(0f, 0f, 200f, 100f);
        float[] spot = NodePlacement.clearSpot(20f, 10f, List.of(beginPlay));
        assertArrayEquals(new float[] {20f, -NodePlacement.GAP - NodePlacement.NEW_NODE_HEIGHT}, spot, DELTA);
        assertFalse(newNodeBox(spot).overlaps(beginPlay));
    }

    @Test
    void shouldKeepMovingDownPastAColumnOfNodes() {
        Rectangle first = new Rectangle(0f, 0f, 200f, 100f);
        Rectangle second = new Rectangle(0f, -150f, 200f, 100f);
        float[] spot = NodePlacement.clearSpot(0f, 0f, List.of(first, second));
        assertFalse(newNodeBox(spot).overlaps(first));
        assertFalse(newNodeBox(spot).overlaps(second));
    }

    @Test
    void shouldUseTheWantedSpotOnAnEmptyGraph() {
        assertArrayEquals(new float[] {-5f, 7f}, NodePlacement.clearSpot(-5f, 7f, List.of()), DELTA);
    }

    private static Rectangle newNodeBox(float[] spot) {
        return new Rectangle(spot[0], spot[1], NodePlacement.NEW_NODE_WIDTH, NodePlacement.NEW_NODE_HEIGHT);
    }
}
