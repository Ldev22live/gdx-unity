package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.editor.terrain.TerrainSession;
import io.github.ldev22live.gdxunity.engine.render.camera.Camera;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;
import io.github.ldev22live.gdxunity.engine.terrain.TerrainBrush;

import java.util.Objects;

/**
 * Draws a terrain-conforming brush preview over textured PBR ground (V03, TD-113): an outer ring at the full brush
 * radius and an inner falloff-plateau ring, each drawn with a subtle dark contrast backing beneath a high-contrast
 * foreground line so it remains legible over grass, dirt, sand, snow, gravel, and rock.
 */
public final class TerrainBrushPreviewRenderer {
    private static final int SEGMENTS = 48;
    /** Small vertical lift in terrain-local units so the preview lines never Z-fight the textured terrain mesh. */
    private static final float LIFT_Y = 3.5f;
    private static final float SHADOW_LIFT_Y = 2.0f;

    private static final Color BACKING = new Color(0.05f, 0.08f, 0.12f, 0.90f);
    private static final Color PAINT_OUTER = new Color(0.25f, 0.95f, 1.0f, 1.0f);
    private static final Color PAINT_INNER = new Color(1.0f, 0.95f, 0.45f, 0.90f);
    private static final Color SCULPT_OUTER = new Color(1.0f, 0.85f, 0.25f, 1.0f);
    private static final Color SCULPT_INNER = new Color(1.0f, 0.98f, 0.72f, 0.85f);
    private static final Color HOLE_OUTER = new Color(1.0f, 0.35f, 0.28f, 1.0f);

    private final EditorState editorState;
    private final TerrainSession session;
    private final Camera camera;
    private final Matrix4 identity = new Matrix4();
    private final Matrix4 previousTransform = new Matrix4();
    private final Vector3 a = new Vector3();
    private final Vector3 b = new Vector3();

    public TerrainBrushPreviewRenderer(EditorState editorState, TerrainSession session, Camera camera) {
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.session = Objects.requireNonNull(session, "session cannot be null");
        this.camera = Objects.requireNonNull(camera, "camera cannot be null");
    }

    public void render(ShapeRenderer shapeRenderer) {
        TerrainSession.BrushPreview preview = session.getBrushPreview();
        if (shapeRenderer == null || preview == null || !session.isPaintMode() || editorState.isPlayModeActive()) {
            return;
        }
        Terrain terrain = session.getTerrainOf(preview.ground());
        if (terrain == null) {
            return;
        }
        Matrix4 toWorld = preview.ground().getTransform().getWorldMatrix();
        previousTransform.set(shapeRenderer.getTransformMatrix());
        shapeRenderer.setTransformMatrix(identity);
        shapeRenderer.setProjectionMatrix(camera.getCombinedMatrix());
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);

        Color outerColor = preview.type() == TerrainBrush.Type.HOLE
            ? HOLE_OUTER
            : preview.type() == TerrainBrush.Type.PAINT ? PAINT_OUTER : SCULPT_OUTER;
        Color innerColor = preview.type() == TerrainBrush.Type.PAINT ? PAINT_INNER : SCULPT_INNER;

        // Dark contrast halo slightly below the bright ring for readability on snow, sand, and dark rock
        drawRing(shapeRenderer, terrain, toWorld, preview.localX(), preview.localZ(), preview.radius(), SHADOW_LIFT_Y, BACKING);
        drawRing(shapeRenderer, terrain, toWorld, preview.localX(), preview.localZ(), preview.radius(), LIFT_Y, outerColor);

        float inner = preview.innerRadius();
        if (inner > terrain.getCellSize() * 0.25f && inner < preview.radius() - 1f) {
            drawRing(shapeRenderer, terrain, toWorld, preview.localX(), preview.localZ(), inner, LIFT_Y, innerColor);
        }

        shapeRenderer.end();
        shapeRenderer.setTransformMatrix(previousTransform);
    }

    private void drawRing(ShapeRenderer sr, Terrain terrain, Matrix4 toWorld,
                          float cx, float cz, float radius, float liftY, Color color) {
        sr.setColor(color);
        float step = MathUtils.PI2 / SEGMENTS;
        for (int i = 0; i < SEGMENTS; i++) {
            float ang0 = i * step;
            float ang1 = ang0 + step;
            float x0 = cx + MathUtils.cos(ang0) * radius;
            float z0 = cz + MathUtils.sin(ang0) * radius;
            float x1 = cx + MathUtils.cos(ang1) * radius;
            float z1 = cz + MathUtils.sin(ang1) * radius;
            float y0 = terrain.heightAt(x0, z0);
            float y1 = terrain.heightAt(x1, z1);
            if (Float.isNaN(y0) || Float.isNaN(y1)) {
                continue;
            }
            a.set(x0, y0 + liftY, z0).mul(toWorld);
            b.set(x1, y1 + liftY, z1).mul(toWorld);
            sr.line(a, b);
        }
    }
}
