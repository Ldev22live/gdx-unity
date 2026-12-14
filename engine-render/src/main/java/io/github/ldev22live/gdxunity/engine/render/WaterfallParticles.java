package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.math.MathUtils;
import io.github.ldev22live.gdxunity.engine.scene.environment.WaterfallComponent;

import java.util.Objects;

/**
 * Pure headless, bounded, zero-allocation spray &amp; mist particle simulator for one {@link WaterfallComponent}
 * (V05-006, TD-113).
 *
 * <p>Particle count is strictly bounded by both {@link WaterfallComponent#getMaxParticles()} and
 * {@link RenderQuality3D} ({@code LOW = 0}, {@code MEDIUM <= 64}, {@code HIGH <= 128}). Positions are computed
 * deterministically from elapsed time so animation is stable across arbitrary frame rates and pauses cleanly.
 */
public final class WaterfallParticles {
    static final int LOW_CAP = 0;
    static final int MEDIUM_CAP = 64;
    static final int HIGH_CAP = 128;

    private final float[] localX = new float[WaterfallComponent.MAX_PARTICLES_LIMIT];
    private final float[] localY = new float[WaterfallComponent.MAX_PARTICLES_LIMIT];
    private final float[] localZ = new float[WaterfallComponent.MAX_PARTICLES_LIMIT];
    private final float[] size = new float[WaterfallComponent.MAX_PARTICLES_LIMIT];
    private final float[] alpha = new float[WaterfallComponent.MAX_PARTICLES_LIMIT];
    private int activeCount;

    /** Quality-aware particle budget for {@code wf} at {@code quality}. */
    public static int effectiveParticleCount(WaterfallComponent wf, RenderQuality3D quality) {
        Objects.requireNonNull(wf, "wf cannot be null");
        Objects.requireNonNull(quality, "quality cannot be null");
        if (wf.getMistIntensity() <= 0.001f && wf.getSplashIntensity() <= 0.001f) {
            return 0;
        }
        int tierCap = switch (quality) {
            case LOW -> LOW_CAP;
            case MEDIUM -> MEDIUM_CAP;
            case HIGH -> HIGH_CAP;
        };
        return Math.min(wf.getMaxParticles(), tierCap);
    }

    /**
     * Evaluates deterministic mist &amp; splash billboard positions in entity local space at {@code timeSeconds}.
     */
    public void evaluate(WaterfallComponent wf, RenderQuality3D quality, float timeSeconds) {
        activeCount = effectiveParticleCount(wf, quality);
        if (activeCount == 0) {
            return;
        }
        float reach = WaterfallMeshBuilder.outwardReach(wf);
        float fx = wf.getFlowDirectionX();
        float fz = wf.getFlowDirectionZ();
        float rx = fz;
        float rz = -fx;
        float width = wf.getWidth();
        float height = wf.getHeight();
        float speedScale = 0.45f + wf.getFlowSpeed() / 420f;
        float mist = wf.getMistIntensity();
        float splash = wf.getSplashIntensity();

        for (int i = 0; i < activeCount; i++) {
            float seedA = hash01(i, 11);
            float seedB = hash01(i, 29);
            float seedC = hash01(i, 53);
            boolean isMist = (i % 3) != 0; // 2/3 soft rising mist puffs, 1/3 energetic base splash droplets
            float lifeCycle = (isMist ? 2.4f : 1.15f) / Math.max(0.35f, speedScale);
            float age = ((timeSeconds / lifeCycle) + seedA) % 1f;
            if (age < 0f) {
                age += 1f;
            }
            float across = (seedB - 0.5f) * width * (isMist ? (0.95f + 0.55f * age) : (0.85f + 0.35f * age));
            float outward = reach + (seedC - 0.25f) * width * 0.25f + age * (isMist ? width * 0.48f : width * 0.34f);
            float y;
            float radius;
            float a;
            if (isMist) {
                y = 10f + age * Math.min(height * 0.42f, 210f) + MathUtils.sin(age * MathUtils.PI2 + seedB * 6f) * 8f;
                radius = MathUtils.clamp(width * (0.20f + 0.34f * age), 18f, 130f);
                a = MathUtils.sin(age * MathUtils.PI) * 0.38f * mist;
            } else {
                // Parabolic splash arc leaping up and outward from plunge impact
                float arc = 4f * age * (1f - age);
                y = 6f + arc * Math.min(height * 0.24f, 105f);
                radius = MathUtils.clamp(width * (0.11f + 0.14f * age), 10f, 65f);
                a = MathUtils.sin(age * MathUtils.PI) * 0.62f * splash;
            }
            localX[i] = rx * across + fx * outward;
            localY[i] = y;
            localZ[i] = rz * across + fz * outward;
            size[i] = radius;
            alpha[i] = MathUtils.clamp(a, 0f, 0.85f);
        }
    }

    private static float hash01(int index, int salt) {
        int n = (index + 1) * 747796405 + salt * 289133645;
        n = ((n >>> ((n >>> 28) + 4)) ^ n) * 277803737;
        n ^= (n >>> 22);
        return (n & 0xFFFF) / 65535f;
    }

    public int count() {
        return activeCount;
    }

    public float x(int i) { return localX[i]; }
    public float y(int i) { return localY[i]; }
    public float z(int i) { return localZ[i]; }
    public float size(int i) { return size[i]; }
    public float alpha(int i) { return alpha[i]; }
}
