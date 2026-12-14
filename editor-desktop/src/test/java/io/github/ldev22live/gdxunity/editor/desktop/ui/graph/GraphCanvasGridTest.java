package io.github.ldev22live.gdxunity.editor.desktop.ui.graph;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** E2E finding X1b: the graph canvas has a background grid that pans with the nodes. */
class GraphCanvasGridTest {
    private static final float DELTA = 1e-4f;

    @Test
    void shouldStartTheGridAtTheContentOffsetWithinOneSpacing() {
        assertEquals(10f, GraphCanvas.firstGridLine(10f, 32f), DELTA);
        assertEquals(10f, GraphCanvas.firstGridLine(74f, 32f), DELTA);
    }

    @Test
    void shouldStartTheGridInsideTheCanvasWhenTheContentIsPannedLeft() {
        assertEquals(22f, GraphCanvas.firstGridLine(-10f, 32f), DELTA);
        assertEquals(0f, GraphCanvas.firstGridLine(-64f, 32f), DELTA);
    }
}
