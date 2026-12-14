package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.math.MathUtils;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;

import java.util.Objects;

/**
 * Pure headless geometry builder for bounded visual-only waterfalls (V05-006, TD-113):
 * <ul>
 *   <li>curved parabolic falling-water sheet from cliff lip ({@code y = height}) to plunge base ({@code y = 0});</li>
 *   <li>churning elliptical base plunge-pool foam disc at the waterfall impact zone.</li>
 * </ul>
 */
public final class WaterfallMeshBuilder {
    static final int CURTAIN_COLS = 14;
    static final int CURTAIN_ROWS = 18;
    /** Position(3) + Normal(3) + WaterfallUvAlpha(3: u, v, alpha). */
    static final int VERTEX_SIZE = 9;
    static final int BASE_SEGMENTS = 20;

    private WaterfallMeshBuilder() {}

    /** Outward horizontal plunge reach as a bounded fraction of waterfall height. */
    public static float outwardReach(WaterfallComponent wf) {
        Objects.requireNonNull(wf, "wf cannot be null");
        return MathUtils.clamp(wf.getHeight() * 0.28f, 24f, 220f);
    }

    static int curtainVertexCount() {
        return (CURTAIN_COLS + 1) * (CURTAIN_ROWS + 1);
    }

    static short[] curtainIndices() {
        short[] idx = new short[CURTAIN_COLS * CURTAIN_ROWS * 6];
        int at = 0;
        int stride = CURTAIN_COLS + 1;
        for (int r = 0; r < CURTAIN_ROWS; r++) {
            for (int c = 0; c < CURTAIN_COLS; c++) {
                short a = (short) (r * stride + c);
                short b = (short) (a + 1);
                short c0 = (short) (a + stride);
                short d = (short) (c0 + 1);
                idx[at++] = a;
                idx[at++] = c0;
                idx[at++] = b;
                idx[at++] = b;
                idx[at++] = c0;
                idx[at++] = d;
            }
        }
        return idx;
    }

    /**
     * Fills the curved falling-water curtain mesh in entity local space.
     * {@code u} runs {@code [0, 1]} across width; {@code v} runs {@code 0} at top lip to {@code 1} at plunge base.
     */
    static void fillCurtain(WaterfallComponent wf, float[] vertices) {
        Objects.requireNonNull(wf, "wf cannot be null");
        if (vertices.length < curtainVertexCount() * VERTEX_SIZE) {
            throw new IllegalArgumentException("vertices too small for waterfall curtain");
        }
        float width = wf.getWidth();
        float height = wf.getHeight();
        float reach = outwardReach(wf);
        float fx = wf.getFlowDirectionX();
        float fz = wf.getFlowDirectionZ();
        // Right axis perpendicular to horizontal flow direction in XZ
        float rx = fz;
        float rz = -fx;

        int at = 0;
        for (int r = 0; r <= CURTAIN_ROWS; r++) {
            float v = (float) r / CURTAIN_ROWS; // 0 = top cliff lip, 1 = plunge base
            // Parabolic trajectory: water launches horizontally from lip and accelerates downward
            float forward = reach * (float) Math.sqrt(Math.max(0f, v));
            float y = height * (1f - v * v);
            // Analytical tangent along falling curve (dForward/dv, dY/dv) -> outward normal
            float dfdv = reach / (2f * Math.max(0.08f, (float) Math.sqrt(Math.max(0.006f, v))));
            float dydv = -2f * height * v;
            float nFwd = -dydv;
            float nY = dfdv;
            float invN = 1f / (float) Math.sqrt(nFwd * nFwd + nY * nY);
            nFwd *= invN;
            nY *= invN;

            // Gentle widening near plunge base
            float rowWidth = width * (1f + 0.14f * v * v);
            for (int c = 0; c <= CURTAIN_COLS; c++) {
                float u = (float) c / CURTAIN_COLS;
                float across = (u - 0.5f) * rowWidth;
                // Subtle natural bow outward at centre of curtain
                float arch = (1f - (2f * u - 1f) * (2f * u - 1f)) * Math.min(18f, width * 0.08f) * (0.25f + 0.75f * v);
                float fTotal = forward + arch;
                float px = rx * across + fx * fTotal;
                float pz = rz * across + fz * fTotal;

                vertices[at++] = px;
                vertices[at++] = y;
                vertices[at++] = pz;
                vertices[at++] = fx * nFwd;
                vertices[at++] = nY;
                vertices[at++] = fz * nFwd;
                vertices[at++] = u;
                vertices[at++] = v;
                vertices[at++] = 1f;
            }
        }
    }

    static int baseSplashVertexCount() {
        return BASE_SEGMENTS + 2; // center + ring + wrap
    }

    static short[] baseSplashIndices() {
        short[] idx = new short[BASE_SEGMENTS * 3];
        int at = 0;
        for (int i = 0; i < BASE_SEGMENTS; i++) {
            idx[at++] = 0;
            idx[at++] = (short) (i + 1);
            idx[at++] = (short) (i + 2);
        }
        return idx;
    }

    /** Fills the churning elliptical plunge-pool foam ring at the waterfall's impact base. */
    static void fillBaseSplash(WaterfallComponent wf, float[] vertices) {
        Objects.requireNonNull(wf, "wf cannot be null");
        if (vertices.length < baseSplashVertexCount() * VERTEX_SIZE) {
            throw new IllegalArgumentException("vertices too small for waterfall base splash");
        }
        float reach = outwardReach(wf);
        float fx = wf.getFlowDirectionX();
        float fz = wf.getFlowDirectionZ();
        float rx = fz;
        float rz = -fx;
        float cx = fx * reach;
        float cz = fz * reach;
        float radiusAcross = wf.getWidth() * 0.72f;
        float radiusForward = Math.max(wf.getWidth() * 0.42f, reach * 0.65f);

        int at = 0;
        // Center vertex (u = 0.5, v = 0.0 => radial distance 0)
        vertices[at++] = cx;
        vertices[at++] = 3f;
        vertices[at++] = cz;
        vertices[at++] = 0f;
        vertices[at++] = 1f;
        vertices[at++] = 0f;
        vertices[at++] = 0.5f;
        vertices[at++] = 0f;
        vertices[at++] = 1f;

        for (int i = 0; i <= BASE_SEGMENTS; i++) {
            float angle = MathUtils.PI2 * i / BASE_SEGMENTS;
            float ca = MathUtils.cos(angle);
            float sa = MathUtils.sin(angle);
            float px = cx + rx * (ca * radiusAcross) + fx * (sa * radiusForward);
            float pz = cz + rz * (ca * radiusAcross) + fz * (sa * radiusForward);
            vertices[at++] = px;
            vertices[at++] = 3f;
            vertices[at++] = pz;
            vertices[at++] = 0f;
            vertices[at++] = 1f;
            vertices[at++] = 0f;
            vertices[at++] = (float) i / BASE_SEGMENTS;
            vertices[at++] = 1f; // radial edge v = 1
            vertices[at++] = 1f;
        }
    }
}
