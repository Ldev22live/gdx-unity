package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g3d.Attribute;

/**
 * Material attribute routing a water surface renderable to {@link WaterPbrShader} and carrying all per-frame V05
 * water uniforms without allocating (TD-113).
 */
final class WaterSurfaceAttribute extends Attribute {
    static final String ALIAS = "waterSurface";
    static final long Type = register(ALIAS);

    final Color shallowColorLinear = new Color(0.05f, 0.35f, 0.38f, 1f);
    final Color deepColorLinear = new Color(0.02f, 0.12f, 0.18f, 1f);
    final Color reflectColorLinear = new Color(0.35f, 0.55f, 0.78f, 1f);

    float opacity = 0.70f;
    float depthTransitionDistance = 180f;
    float normalStrength = 0.75f;
    float roughness = 0.12f;

    float waveHeight = 4f;
    float waveLength = 600f;
    float waveSpeed = 60f;
    float timeSeconds = 0f;

    float flowDirX = 1f;
    float flowDirZ = 0f;
    float flowSpeed = 24f;
    float foamIntensity = 0.60f;
    float reflectionStrength = 0.72f;
    /** 0 = LOW, 1 = MEDIUM, 2 = HIGH. */
    int qualityTier = 1;

    Texture normalFoamTexture;

    WaterSurfaceAttribute() {
        super(Type);
    }

    @Override
    public Attribute copy() {
        WaterSurfaceAttribute c = new WaterSurfaceAttribute();
        c.shallowColorLinear.set(shallowColorLinear);
        c.deepColorLinear.set(deepColorLinear);
        c.reflectColorLinear.set(reflectColorLinear);
        c.opacity = opacity;
        c.depthTransitionDistance = depthTransitionDistance;
        c.normalStrength = normalStrength;
        c.roughness = roughness;
        c.waveHeight = waveHeight;
        c.waveLength = waveLength;
        c.waveSpeed = waveSpeed;
        c.timeSeconds = timeSeconds;
        c.flowDirX = flowDirX;
        c.flowDirZ = flowDirZ;
        c.flowSpeed = flowSpeed;
        c.foamIntensity = foamIntensity;
        c.reflectionStrength = reflectionStrength;
        c.qualityTier = qualityTier;
        c.normalFoamTexture = normalFoamTexture;
        return c;
    }

    @Override
    public int compareTo(Attribute o) {
        return Long.compare(type, o.type);
    }
}
