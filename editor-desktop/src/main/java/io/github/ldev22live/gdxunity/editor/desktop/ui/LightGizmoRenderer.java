package io.github.ldev22live.gdxunity.editor.desktop.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.editor.core.EditorState;
import io.github.ldev22live.gdxunity.engine.render.camera.Camera;
import io.github.ldev22live.gdxunity.engine.scene.Component;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.lighting.DirectionalLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.PointLightComponent;
import io.github.ldev22live.gdxunity.engine.scene.lighting.SpotLightComponent;

import java.util.Objects;

/**
 * Draws lightweight 3D wireframe light visualization gizmos for directional, point, and spotlight entities in editor
 * viewports (V04-006, TD-113).
 *
 * <p>Selected light entities display full directional rays, point-light range spheres, or spotlight inner/outer cones;
 * unselected lights display subtle compact markers so artists can locate and pick lights cleanly without clutter.
 */
public final class LightGizmoRenderer {
    private static final int CIRCLE_SEGMENTS = 24;
    private static final float DIRECTIONAL_RAY_LENGTH = 180f;
    private static final float DIRECTIONAL_RING_RADIUS = 38f;
    private static final float MARKER_RADIUS = 24f;
    private static final float UNSELECTED_CONE_LENGTH = 120f;
    private static final float UNSELECTED_ALPHA = 0.55f;

    private final EditorState editorState;
    private final Camera camera;

    private final Vector3 pos = new Vector3();
    private final Vector3 dir = new Vector3();
    private final Vector3 right = new Vector3();
    private final Vector3 up = new Vector3();
    private final Vector3 p0 = new Vector3();
    private final Vector3 p1 = new Vector3();
    private final Vector3 base = new Vector3();
    private final Quaternion rot = new Quaternion();
    private final Color drawColor = new Color();

    public LightGizmoRenderer(EditorState editorState, Camera camera) {
        this.editorState = Objects.requireNonNull(editorState, "editorState cannot be null");
        this.camera = Objects.requireNonNull(camera, "camera cannot be null");
    }

    /** Renders light gizmos for the active scene while not in Play Mode. */
    public void render(ShapeRenderer shapes) {
        if (shapes == null || editorState.isPlayModeActive()) {
            return;
        }
        Scene scene = editorState.getActiveScene();
        if (scene == null || !scene.isActive()) {
            return;
        }
        boolean anyLight = false;
        for (Entity entity : scene.getAllEntities()) {
            if (!entity.isActiveInHierarchy()) continue;
            for (Component c : entity.getAllComponents()) {
                if (c.isEnabled() && (c instanceof DirectionalLightComponent || c instanceof PointLightComponent
                    || c instanceof SpotLightComponent)) {
                    anyLight = true;
                    break;
                }
            }
            if (anyLight) break;
        }
        if (!anyLight) {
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
                pos.set(entity.getTransform().getWorldPosition());
                for (Component comp : entity.getAllComponents()) {
                    if (!comp.isEnabled()) continue;
                    if (comp instanceof DirectionalLightComponent sun) {
                        drawDirectional(shapes, sun, selected);
                    } else if (comp instanceof PointLightComponent point) {
                        drawPoint(shapes, point, selected);
                    } else if (comp instanceof SpotLightComponent spot) {
                        drawSpot(shapes, entity, spot, selected);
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

    private void drawDirectional(ShapeRenderer shapes, DirectionalLightComponent sun, boolean selected) {
        dir.set(sun.getDirection()).nor();
        buildBasis(dir, right, up);
        setLightColor(sun.getColor(), selected, 1.0f);
        shapes.setColor(drawColor);
        float radius = selected ? DIRECTIONAL_RING_RADIUS : MARKER_RADIUS * 0.85f;
        drawCircle(shapes, pos, right, up, radius);
        float rayLen = selected ? DIRECTIONAL_RAY_LENGTH : DIRECTIONAL_RAY_LENGTH * 0.45f;
        // Center ray + 4 parallel sun rays
        p1.set(pos).mulAdd(dir, rayLen);
        shapes.line(pos, p1);
        for (int i = 0; i < 4; i++) {
            float angle = i * MathUtils.HALF_PI;
            float ox = MathUtils.cos(angle) * radius * 0.65f;
            float oy = MathUtils.sin(angle) * radius * 0.65f;
            p0.set(pos).mulAdd(right, ox).mulAdd(up, oy);
            p1.set(p0).mulAdd(dir, rayLen * 0.85f);
            shapes.line(p0, p1);
        }
    }

    private void drawPoint(ShapeRenderer shapes, PointLightComponent point, boolean selected) {
        setLightColor(point.getColor(), selected, 1.0f);
        shapes.setColor(drawColor);
        drawCross(shapes, pos, MARKER_RADIUS);
        if (selected) {
            float range = point.getRange();
            drawColor.a = 0.65f;
            shapes.setColor(drawColor);
            drawCircle(shapes, pos, Vector3.X, Vector3.Z, range);
            drawCircle(shapes, pos, Vector3.X, Vector3.Y, range);
            drawCircle(shapes, pos, Vector3.Z, Vector3.Y, range);
        }
    }

    private void drawSpot(ShapeRenderer shapes, Entity entity, SpotLightComponent spot, boolean selected) {
        dir.set(spot.getDirection());
        rot.set(entity.getTransform().getWorldRotation());
        rot.transform(dir).nor();
        buildBasis(dir, right, up);

        setLightColor(spot.getColor(), selected, 1.0f);
        shapes.setColor(drawColor);
        drawCross(shapes, pos, MARKER_RADIUS * 0.7f);

        float length = selected ? spot.getRange() : Math.min(spot.getRange(), UNSELECTED_CONE_LENGTH);
        float outerRadius = length * MathUtils.sinDeg(spot.getOuterAngleDegrees()) / Math.max(0.05f, MathUtils.cosDeg(spot.getOuterAngleDegrees()));
        base.set(pos).mulAdd(dir, length);

        // Outer cone circle + 4 silhouette rays
        drawCircle(shapes, base, right, up, outerRadius);
        for (int i = 0; i < 4; i++) {
            float angle = i * MathUtils.HALF_PI;
            p1.set(base).mulAdd(right, MathUtils.cos(angle) * outerRadius).mulAdd(up, MathUtils.sin(angle) * outerRadius);
            shapes.line(pos, p1);
        }

        if (selected && spot.getInnerAngleDegrees() > 0.5f) {
            float innerRadius = length * MathUtils.sinDeg(spot.getInnerAngleDegrees()) / Math.max(0.05f, MathUtils.cosDeg(spot.getInnerAngleDegrees()));
            drawColor.a = 0.55f;
            shapes.setColor(drawColor);
            drawCircle(shapes, base, right, up, innerRadius);
        }
    }

    private void setLightColor(Color lightColor, boolean selected, float selectedAlpha) {
        if (selected) {
            drawColor.set(
                Math.max(0.35f, lightColor.r),
                Math.max(0.35f, lightColor.g),
                Math.max(0.35f, lightColor.b),
                selectedAlpha);
        } else {
            drawColor.set(
                Math.max(0.35f, lightColor.r),
                Math.max(0.35f, lightColor.g),
                Math.max(0.35f, lightColor.b),
                UNSELECTED_ALPHA);
        }
    }

    private void drawCross(ShapeRenderer shapes, Vector3 center, float radius) {
        shapes.line(center.x - radius, center.y, center.z, center.x + radius, center.y, center.z);
        shapes.line(center.x, center.y - radius, center.z, center.x, center.y + radius, center.z);
        shapes.line(center.x, center.y, center.z - radius, center.x, center.y, center.z + radius);
    }

    private void drawCircle(ShapeRenderer shapes, Vector3 center, Vector3 axisA, Vector3 axisB, float radius) {
        float step = MathUtils.PI2 / CIRCLE_SEGMENTS;
        for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
            float a0 = i * step;
            float a1 = (i + 1) * step;
            p0.set(center).mulAdd(axisA, MathUtils.cos(a0) * radius).mulAdd(axisB, MathUtils.sin(a0) * radius);
            p1.set(center).mulAdd(axisA, MathUtils.cos(a1) * radius).mulAdd(axisB, MathUtils.sin(a1) * radius);
            shapes.line(p0, p1);
        }
    }

    private static void buildBasis(Vector3 forward, Vector3 outRight, Vector3 outUp) {
        Vector3 ref = Math.abs(forward.y) > 0.99f ? Vector3.Z : Vector3.Y;
        outRight.set(forward).crs(ref).nor();
        outUp.set(outRight).crs(forward).nor();
    }
}
