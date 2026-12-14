package io.github.ldev22live.gdxunity.editor.desktop;

import com.badlogic.gdx.utils.GdxNativesLoader;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.core.gizmo.ColliderGizmoController;
import io.github.ldev22live.gdxunity.editor.core.play.PlayModeController;
import io.github.ldev22live.gdxunity.editor.desktop.ui.PhysicsDebugRenderer;
import io.github.ldev22live.gdxunity.engine.render.camera.OrthographicCamera2D;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** V07-002: the status bar's map size and the physics overlay's starting state (the inspector rows: InspectorLayoutTest). */
class V07VisualFixesTest {
    @BeforeAll
    static void natives() {
        GdxNativesLoader.load();
    }

    @Test
    void shouldShowTheMapSizeInCellsLikeTheTitleAndTheWebEditor() {
        // The reference valley: 65 x 65 height points, 64 x 64 cells
        assertEquals("64 × 64", EditorApplication.mapSizeLabel(new Terrain(65, 65, 80f)));
        assertEquals("128 × 32", EditorApplication.mapSizeLabel(new Terrain(129, 33, 10f)));
        assertThrows(NullPointerException.class, () -> EditorApplication.mapSizeLabel(null));
    }

    @Test
    void shouldStartWithThePhysicsOverlayOffSoAPopulatedWorldShowsNoColliderBoxes() {
        EditorState editorState = new EditorState();
        PhysicsDebugRenderer overlay = new PhysicsDebugRenderer(editorState, new PlayModeController(editorState),
            new ColliderGizmoController(editorState), new OrthographicCamera2D());
        assertFalse(overlay.isDebugVisible(), "no outline round every collider until Physics Debug is switched on");
        overlay.toggleDebugVisible();
        assertTrue(overlay.isDebugVisible(), "the toggle still shows them");
    }
}
