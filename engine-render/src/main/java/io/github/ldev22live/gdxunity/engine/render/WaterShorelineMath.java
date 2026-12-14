package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.terrain.Terrain;

import java.util.List;
import java.util.Objects;

/**
 * Pure headless shoreline, depth-colour, foam, and Fresnel math for V05 water rendering (TD-113).
 *
 * <p>Evaluates terrain-aware water depth across any number of active terrains in world space, handling out-of-bounds
 * queries and terrain holes safely (returning deep open water so shoreline foam never appears spuriously off terrain
 * edges or inside carved holes).
 */
public final class WaterShorelineMath {
    /** Sentinel depth multiplier used when a water vertex lies outside all terrains or over a terrain hole. */
    public static final float OPEN_WATER_DEPTH_MULTIPLIER = 3.0f;
    /** Dielectric water normal-incidence Fresnel reflectance (IOR 1.333 -> ((0.333/2.333)^2) ~= 0.02). */
    public static final float WATER_F0 = 0.02f;

    /** One terrain instance in world space with its precomputed inverse transform for fast vertex sampling. */
    public static final class TerrainSampleSource {
        public final Terrain terrain;
        public final Matrix4 worldTransform;
        public final Matrix4 inverseTransform;

        public TerrainSampleSource(Terrain terrain, Matrix4 worldTransform) {
            this.terrain = Objects.requireNonNull(terrain, "terrain cannot be null");
            this.worldTransform = new Matrix4(Objects.requireNonNull(worldTransform, "worldTransform cannot be null"));
            this.inverseTransform = new Matrix4(this.worldTransform).inv();
        }
    }

    private WaterShorelineMath() {}

    /**
     * Samples signed vertical water depth ({@code waterWorldY - terrainWorldY}) at world position
     * {@code (worldX, waterWorldY, worldZ)} across all active terrains.
     *
     * <p>When multiple terrains overlap, returns the shallowest valid ground contact. When no terrain covers the
     * point (or the terrain has a hole there), returns {@code depthTransitionDistance * OPEN_WATER_DEPTH_MULTIPLIER}
     * so open ocean/lake edges remain smoothly deep without invalid sampling.
     */
    public static float sampleDepth(float worldX, float waterWorldY, float worldZ,
                                    float depthTransitionDistance,
                                    List<TerrainSampleSource> terrains,
                                    Vector3 scratchLocal, Vector3 scratchWorld) {
        float fallbackDepth = Math.max(1f, depthTransitionDistance) * OPEN_WATER_DEPTH_MULTIPLIER;
        if (terrains == null || terrains.isEmpty()) {
            return fallbackDepth;
        }
        float shallowestDepth = Float.POSITIVE_INFINITY;
        boolean foundGround = false;
        for (int i = 0; i < terrains.size(); i++) {
            TerrainSampleSource src = terrains.get(i);
            scratchLocal.set(worldX, waterWorldY, worldZ).mul(src.inverseTransform);
            float localH = src.terrain.heightAt(scratchLocal.x, scratchLocal.z);
            if (Float.isNaN(localH)) {
                continue;
            }
            if (src.terrain.isHoleAt(scratchLocal.x, scratchLocal.z)) {
                continue;
            }
            scratchWorld.set(scratchLocal.x, localH, scratchLocal.z).mul(src.worldTransform);
            float depth = waterWorldY - scratchWorld.y;
            if (!foundGround || depth < shallowestDepth) {
                shallowestDepth = depth;
                foundGround = true;
            }
        }
        return foundGround ? shallowestDepth : fallbackDepth;
    }

    /**
     * Exponential shallow-to-deep blend factor in {@code [0, 1]}: 0 at the shoreline ({@code depth <= 0}), approaching
     * 1 as {@code depth} exceeds {@code depthTransitionDistance}.
     */
    public static float depthFactor(float depth, float depthTransitionDistance) {
        if (depth <= 0f) {
            return 0f;
        }
        float transition = Math.max(1f, depthTransitionDistance);
        return MathUtils.clamp(1f - (float) Math.exp(-depth / transition), 0f, 1f);
    }

    /**
     * Interpolates shallow and deep water colours by {@link #depthFactor(float, float)} into {@code out}.
     */
    public static Color blendDepthColor(Color shallow, Color deep, float depth, float depthTransitionDistance, Color out) {
        float t = depthFactor(depth, depthTransitionDistance);
        out.r = MathUtils.lerp(shallow.r, deep.r, t);
        out.g = MathUtils.lerp(shallow.g, deep.g, t);
        out.b = MathUtils.lerp(shallow.b, deep.b, t);
        out.a = 1f;
        return out;
    }

    /**
     * Smooth shoreline alpha fade in {@code [0, 1]} eliminating hard polygon intersection edges and Z-fighting
     * where water meets sloping terrain.
     */
    public static float shorelineAlpha(float depth, float baseOpacity, float depthTransitionDistance) {
        float edgeFeather = smoothstep(-6f, Math.min(28f, Math.max(12f, depthTransitionDistance * 0.15f)), depth);
        float depthOpacity = MathUtils.lerp(baseOpacity * 0.42f, baseOpacity, depthFactor(depth, depthTransitionDistance));
        return MathUtils.clamp(edgeFeather * depthOpacity, 0f, 1f);
    }

    /**
     * Shoreline foam mask in {@code [0, 1]} peaking just inside the shallow water edge and tapering cleanly to zero
     * in deep water and on dry land.
     */
    public static float shorelineFoam(float depth, float foamIntensity, float depthTransitionDistance, float noiseSample) {
        if (foamIntensity <= 0f || depth < -8f) {
            return 0f;
        }
        float bandWidth = MathUtils.clamp(depthTransitionDistance * 0.24f, 18f, 85f);
        float rise = smoothstep(-4f, 6f, depth);
        float fall = 1f - smoothstep(6f, bandWidth, depth);
        float band = rise * fall;
        float modulated = band * (0.45f + 0.55f * MathUtils.clamp(noiseSample, 0f, 1f));
        return MathUtils.clamp(modulated * foamIntensity, 0f, 1f);
    }

    /** Schlick Fresnel reflectance for water at view-normal cosine {@code ndotv} in {@code [0, 1]}. */
    public static float fresnelSchlick(float ndotv, float reflectionStrength) {
        float clamped = MathUtils.clamp(ndotv, 0f, 1f);
        float fresnel = WATER_F0 + (1f - WATER_F0) * (float) Math.pow(1f - clamped, 5.0);
        return MathUtils.clamp(fresnel * Math.max(0f, reflectionStrength), 0f, 1f);
    }

    /** Standard GLSL-equivalent Hermite smoothstep. */
    public static float smoothstep(float edge0, float edge1, float x) {
        if (edge1 <= edge0) {
            return x < edge0 ? 0f : 1f;
        }
        float t = MathUtils.clamp((x - edge0) / (edge1 - edge0), 0f, 1f);
        return t * t * (3f - 2f * t);
    }
}
