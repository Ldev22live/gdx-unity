package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g3d.Attribute;

/**
 * Material attribute routing waterfall curtain, base splash-foam ring, and mist billboards to
 * {@link WaterfallPbrShader} with zero per-frame allocations (V05-006, TD-113).
 */
final class WaterfallAttribute extends Attribute {
    static final String ALIAS = "waterfallSurface";
    static final long Type = register(ALIAS);

    /** Mode 0 = falling curtain sheet, 1 = churning base splash ring, 2 = soft mist/splash puff billboard. */
    static final float MODE_CURTAIN = 0f;
    static final float MODE_BASE_SPLASH = 1f;
    static final float MODE_MIST_PARTICLE = 2f;

    final Color colorLinear = new Color(0.35f, 0.68f, 0.88f, 0.82f);
    float opacity = 0.82f;
    float flowSpeed = 260f;
    float foamIntensity = 0.85f;
    float splashIntensity = 0.80f;
    float mistIntensity = 0.70f;
    float timeSeconds = 0f;
    float surfaceMode = MODE_CURTAIN;
    int qualityTier = 1;
    Texture noiseTexture;

    WaterfallAttribute(float surfaceMode) {
        super(Type);
        this.surfaceMode = surfaceMode;
    }

    @Override
    public Attribute copy() {
        WaterfallAttribute c = new WaterfallAttribute(surfaceMode);
        c.colorLinear.set(colorLinear);
        c.opacity = opacity;
        c.flowSpeed = flowSpeed;
        c.foamIntensity = foamIntensity;
        c.splashIntensity = splashIntensity;
        c.mistIntensity = mistIntensity;
        c.timeSeconds = timeSeconds;
        c.qualityTier = qualityTier;
        c.noiseTexture = noiseTexture;
        return c;
    }

    @Override
    public int compareTo(Attribute o) {
        return Long.compare(type, o.type);
    }
}
