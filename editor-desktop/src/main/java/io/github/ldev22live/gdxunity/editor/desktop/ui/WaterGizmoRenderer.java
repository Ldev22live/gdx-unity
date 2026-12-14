package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.engine.render.WaterfallMeshBuilder;
import io.github.ldev22live.gdxunity.engine.render.camera.Camera;
import io.github.ldev22live.gdxunity.engine.scene.Component;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterBodyComponent;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;

import java.util.Objects;

/**
 * Draws lightweight 3D wireframe viewport gizmos for {@link WaterBodyComponent} (bounds rectangle, elevation posts,
 * and directional flow arrow) and {@link WaterfallComponent} (width/height frame, curved fall arc, base plunge
 * ring, and orientation arrow) when not in Play Mode (V05-008, TD-113).
 */
public final class WaterGizmoRenderer {
    private static final Color WATER_SELECTED = new Color(0.28f, 0.88f, 1.0f, 0.95f);
    private static final Color WATER_UNSELECTED = new Color(0.22f, 0.68f, 0.86f, 0.45f);
    private static final Color FLOW_ARROW_COLOR = new Color(1.0f, 0.94f, 0.42f, 0.95f);
    private static final Color WATERFALL_SELECTED = new Color(0.55f, 0.96f, 1.0f, 0.95f);
    private static final Color WATERFALL_UNSELECTED = new Color(0.45f, 0.80f, 0.95f, 0.45f);
    private static final int RING_SEGMENTS = 20;

    private final EditorState editorState;
    private final Camera camera;

    private final Matrix4 world = new Matrix4();
    private final Vector3 a = new Vector3();
    private final Vector3 b = new Vector3();
    private final Vector3 c = new Vector3();
    private final Vector3 d = new Vector3();
    private final Vector3 p0 = new Vector3();
    private final Vector3 p1 = new Vector3();

    public WaterGizmoRenderer(EditorState editorState, Camera camera) {
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.camera = Objects.requireNonNull(camera, "camera cannot be null");
    }

    /** Renders water body and waterfall gizmos for the active scene while editing. */
    public void render(ShapeRenderer shapes) {
        if (shapes == null || editorState.isPlayModeActive()) {
            return;
        }
        Scene scene = editorState.getActiveScene();
        if (scene == null || !scene.isActive()) {
            return;
        }
        boolean any = false;
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) continue;
            for (Component comp : entity.getAllComponents()) {
                if (comp.isEnabled() && (comp instanceof WaterBodyComponent || comp instanceof WaterfallComponent)) {
                    any = true;
                    break;
                }
            }
            if (any) break;
        }
        if (!any) {
            return;
        }

        if (Gdx.gl != null) {
            Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
            Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
        shapes.setProjectionMatrix(camera.getCombinedMatrix());
        shapes.begin(ShapeRenderer.ShapeType.Line);
        try {
            for (Entity entity : scene.getAllEntities()) {
                if (!entity.isActiveInHierarchy()) continue;
                boolean selected = editorState.isSelected(entity.getId());
                world.set(entity.getTransform().getWorldMatrix());
                for (Component comp : entity.getAllComponents()) {
                    if (!comp.isEnabled()) continue;
                    if (comp instanceof WaterBodyComponent water) {
                        drawWaterBounds(shapes, water, selected);
                    } else if (comp instanceof WaterfallComponent wf) {
                        drawWaterfallBounds(shapes, wf, selected);
                    }
                }
            }
        } finally {
            shapes.end();
            if (Gdx.gl != null) {
                Gdx.gl.glDisable(GL20.GL_BLEND);
                Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
            }
        }
    }

    private void drawWaterBounds(ShapeRenderer shapes, WaterBodyComponent water, boolean selected) {
        float hw = water.getWidth() * 0.5f;
        float hl = water.getLength() * 0.5f;
        float yOff = 4f; // slight vertical lift above water plane to avoid Z-fighting
        a.set(-hw, yOff, -hl).mul(world);
        b.set(hw, yOff, -hl).mul(world);
        c.set(hw, yOff, hl).mul(world);
        d.set(-hw, yOff, hl).mul(world);

        shapes.setColor(selected ? WATER_SELECTED : WATER_UNSELECTED);
        shapes.line(a, b);
        shapes.line(b, c);
        shapes.line(c, d);
        shapes.line(d, a);

        if (selected) {
            // Corner elevation tick posts showing water surface height
            float tick = MathUtils.clamp(Math.min(hw, hl) * 0.14f, 35f, 180f);
            drawElevationPost(shapes, -hw, -hl, tick);
            drawElevationPost(shapes, hw, -hl, tick);
            drawElevationPost(shapes, hw, hl, tick);
            drawElevationPost(shapes, -hw, hl, tick);

            // Directional flow arrow across surface center
            float fx = water.getFlowDirectionX();
            float fz = water.getFlowDirectionZ();
            float rx = fz;
            float rz = -fx;
            float arrowLen = MathUtils.clamp(Math.min(hw, hl) * 0.45f, 90f, 600f);
            float headLen = arrowLen * 0.25f;
            float headW = arrowLen * 0.16f;
            shapes.setColor(FLOW_ARROW_COLOR);
            p0.set(-fx * arrowLen * 0.45f, yOff + 8f, -fz * arrowLen * 0.45f).mul(world);
            p1.set(fx * arrowLen * 0.55f, yOff + 8f, fz * arrowLen * 0.55f).mul(world);
            shapes.line(p0, p1);
            a.set(fx * (arrowLen * 0.55f - headLen) + rx * headW, yOff + 8f,
                fz * (arrowLen * 0.55f - headLen) + rz * headW).mul(world);
            b.set(fx * (arrowLen * 0.55f - headLen) - rx * headW, yOff + 8f,
                fz * (arrowLen * 0.55f - headLen) - rz * headW).mul(world);
            shapes.line(p1, a);
            shapes.line(p1, b);
        }
    }

    private void drawElevationPost(ShapeRenderer shapes, float lx, float lz, float tick) {
        p0.set(lx, -tick * 0.5f, lz).mul(world);
        p1.set(lx, tick, lz).mul(world);
        shapes.line(p0, p1);
    }

    private void drawWaterfallBounds(ShapeRenderer shapes, WaterfallComponent wf, boolean selected) {
        float hw = wf.getWidth() * 0.5f;
        float h = wf.getHeight();
        float reach = WaterfallMeshBuilder.outwardReach(wf);
        float fx = wf.getFlowDirectionX();
        float fz = wf.getFlowDirectionZ();
        float rx = fz;
        float rz = -fx;

        shapes.setColor(selected ? WATERFALL_SELECTED : WATERFALL_UNSELECTED);
        // Top lip bar (y = h)
        a.set(-rx * hw, h, -rz * hw).mul(world);
        b.set(rx * hw, h, rz * hw).mul(world);
        shapes.line(a, b);
        // Base impact bar (y = 0, shifted by outward reach)
        c.set(rx * hw + fx * reach, 2f, rz * hw + fz * reach).mul(world);
        d.set(-rx * hw + fx * reach, 2f, -rz * hw + fz * reach).mul(world);
        shapes.line(c, d);

        // Parabolic side rails + center guide curve
        drawFallArc(shapes, -hw, h, reach, fx, fz, rx, rz);
        drawFallArc(shapes, hw, h, reach, fx, fz, rx, rz);
        if (selected) {
            drawFallArc(shapes, 0f, h, reach, fx, fz, rx, rz);
            // Plunge splash ring outline
            float cx = fx * reach;
            float cz = fz * reach;
            float radA = wf.getWidth() * 0.72f;
            float radF = Math.max(wf.getWidth() * 0.42f, reach * 0.65f);
            for (int i = 0; i < RING_SEGMENTS; i++) {
                float a0 = MathUtils.PI2 * i / RING_SEGMENTS;
                float a1 = MathUtils.PI2 * (i + 1) / RING_SEGMENTS;
                p0.set(cx + rx * (MathUtils.cos(a0) * radA) + fx * (MathUtils.sin(a0) * radF), 4f,
                    cz + rz * (MathUtils.cos(a0) * radA) + fz * (MathUtils.sin(a0) * radF)).mul(world);
                p1.set(cx + rx * (MathUtils.cos(a1) * radA) + fx * (MathUtils.sin(a1) * radF), 4f,
                    cz + rz * (MathUtils.cos(a1) * radA) + fz * (MathUtils.sin(a1) * radF)).mul(world);
                shapes.line(p0, p1);
            }
            // Orientation arrow at lip pointing outward in flow direction
            shapes.setColor(FLOW_ARROW_COLOR);
            float arrowLen = Math.max(80f, reach * 0.9f);
            p0.set(0f, h + 10f, 0f).mul(world);
            p1.set(fx * arrowLen, h + 10f, fz * arrowLen).mul(world);
            shapes.line(p0, p1);
            a.set(fx * (arrowLen * 0.72f) + rx * (arrowLen * 0.18f), h + 10f,
                fz * (arrowLen * 0.72f) + rz * (arrowLen * 0.18f)).mul(world);
            b.set(fx * (arrowLen * 0.72f) - rx * (arrowLen * 0.18f), h + 10f,
                fz * (arrowLen * 0.72f) - rz * (arrowLen * 0.18f)).mul(world);
            shapes.line(p1, a);
            shapes.line(p1, b);
        }
    }

    private void drawFallArc(ShapeRenderer shapes, float across, float height, float reach,
                             float fx, float fz, float rx, float rz) {
        int steps = 8;
        for (int i = 0; i < steps; i++) {
            float v0 = (float) i / steps;
            float v1 = (float) (i + 1) / steps;
            float f0 = reach * (float) Math.sqrt(v0);
            float f1 = reach * (float) Math.sqrt(v1);
            p0.set(rx * across + fx * f0, height * (1f - v0 * v0), rz * across + fz * f0).mul(world);
            p1.set(rx * across + fx * f1, height * (1f - v1 * v1), rz * across + fz * f1).mul(world);
            shapes.line(p0, p1);
        }
    }
}
