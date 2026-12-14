package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.g3d.Attribute;

/**
 * Scene-wide V04 shadow and atmospheric height-fog uniform parameters attached to {@link com.badlogic.gdx.graphics.g3d.Environment}
 * and read by {@link EnvironmentPbrShader} and {@link TerrainPbrShader} (TD-113).
 *
 * <p>Also defines {@link NoShadowReceiveAttribute} for individual renderables whose {@code receiveShadows} flag is false.
 */
public final class EnvironmentRenderAttribute extends Attribute {
    public static final String ALIAS = "urGameForgeEnvRender";
    public static final long Type = register(ALIAS);

    /** Soft-shadow filter mode: default 4-tap PCF (0 or 2). */
    public static final float SHADOW_MODE_PCF4 = 2.0f;
    /** Soft-shadow filter mode: fast 1-tap hard shadow (LOW quality or softShadows=false). */
    public static final float SHADOW_MODE_HARD = 1.0f;
    /** Soft-shadow filter mode: smooth 9-tap 3x3 PCF (HIGH quality with softShadows=true). */
    public static final float SHADOW_MODE_PCF9 = 3.0f;

    /** World-space normal offset applied during shadow lookup to suppress grazing-angle shadow acne. */
    public float shadowNormalBiasWorld;
    /** Shadow filter mode ({@link #SHADOW_MODE_HARD}, {@link #SHADOW_MODE_PCF4}, or {@link #SHADOW_MODE_PCF9}). */
    public float shadowSoftMode = SHADOW_MODE_PCF4;
    /** Height-fog reference Y elevation in world units. */
    public float heightFogBase;
    /** Height-fog vertical falloff per world unit (> 0). */
    public float heightFogFalloff = 0.002f;
    /** Height-fog strength (0 disables height fog; > 0 blends valley mist). */
    public float heightFogStrength;

    public EnvironmentRenderAttribute() {
        super(Type);
    }

    public EnvironmentRenderAttribute(EnvironmentRenderAttribute other) {
        super(Type);
        set(other);
    }

    public EnvironmentRenderAttribute set(EnvironmentRenderAttribute other) {
        this.shadowNormalBiasWorld = other.shadowNormalBiasWorld;
        this.shadowSoftMode = other.shadowSoftMode;
        this.heightFogBase = other.heightFogBase;
        this.heightFogFalloff = other.heightFogFalloff;
        this.heightFogStrength = other.heightFogStrength;
        return this;
    }

    @Override
    public Attribute copy() {
        return new EnvironmentRenderAttribute(this);
    }

    @Override
    public int compareTo(Attribute o) {
        if (type != o.type) {
            return type < o.type ? -1 : 1;
        }
        EnvironmentRenderAttribute other = (EnvironmentRenderAttribute) o;
        int cmp = Float.compare(shadowNormalBiasWorld, other.shadowNormalBiasWorld);
        if (cmp != 0) return cmp;
        cmp = Float.compare(shadowSoftMode, other.shadowSoftMode);
        if (cmp != 0) return cmp;
        cmp = Float.compare(heightFogBase, other.heightFogBase);
        if (cmp != 0) return cmp;
        cmp = Float.compare(heightFogFalloff, other.heightFogFalloff);
        if (cmp != 0) return cmp;
        return Float.compare(heightFogStrength, other.heightFogStrength);
    }

    /**
     * Per-material marker attribute indicating that a mesh/model should not receive directional shadows
     * ({@code receiveShadows = false}).
     */
    public static final class NoShadowReceiveAttribute extends Attribute {
        public static final String ALIAS = "urGameForgeNoShadowReceive";
        public static final long Type = register(ALIAS);

        public NoShadowReceiveAttribute() {
            super(Type);
        }

        @Override
        public Attribute copy() {
            return new NoShadowReceiveAttribute();
        }

        @Override
        public int compareTo(Attribute o) {
            if (type != o.type) {
                return type < o.type ? -1 : 1;
            }
            return 0;
        }
    }
}
