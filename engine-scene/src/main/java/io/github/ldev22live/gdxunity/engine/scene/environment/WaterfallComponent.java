package io.github.ldev22live.gdxunity.engine.scene.environment;

import com.badlogic.gdx.graphics.Color;
import io.github.ldev22live.gdxunity.engine.scene.BaseComponent;

import java.util.Objects;

/**
 * Editable, bounded visual-only waterfall effect (roadmap V05-006, TD-113).
 *
 * <p><b>Visual-only boundary (V05-010):</b> draws an animated falling-water curtain, base plunge-pool foam, and
 * bounded spray/mist particles oriented by the entity's transform. It never creates collision geometry, fluid
 * simulation, hydraulic erosion, or physical forces.
 *
 * <p>Geometry is rooted at the waterfall's base centre ({@code y = 0}) rising to the cliff lip at
 * {@code y = getHeight()}, spanning {@code [-width/2, +width/2]} along local X and curving outward along local
 * flow direction (default {@code +Z}).
 */
public class WaterfallComponent extends BaseComponent {
    /** Minimum width or height, in world units. */
    public static final float MIN_DIMENSION = 10f;
    /** Maximum width or height, in world units (100 m). */
    public static final float MAX_DIMENSION = 10_000f;
    /** Maximum falling flow speed, in world units per second. */
    public static final float MAX_FLOW_SPEED = 5_000f;
    /** Maximum intensity for foam, mist, or splash controls. */
    public static final float MAX_EFFECT_INTENSITY = 2.0f;
    /** Hard upper cap on animated mist/splash particles per waterfall. */
    public static final int MAX_PARTICLES_LIMIT = 256;

    /** Default waterfall width: 1.8 m. */
    public static final float DEFAULT_WIDTH = 180f;
    /** Default waterfall height: 4.2 m. */
    public static final float DEFAULT_HEIGHT = 420f;
    /** Default falling speed: 2.6 m/s. */
    public static final float DEFAULT_FLOW_SPEED = 260f;
    /** Default foam intensity. */
    public static final float DEFAULT_FOAM_INTENSITY = 0.85f;
    /** Default mist intensity. */
    public static final float DEFAULT_MIST_INTENSITY = 0.70f;
    /** Default base splash intensity. */
    public static final float DEFAULT_SPLASH_INTENSITY = 0.80f;
    /** Default bounded particle budget (scaled further by RenderQuality3D). */
    public static final int DEFAULT_MAX_PARTICLES = 96;
    /** Default aerated waterfall tint (sRGB, alpha is opacity). */
    public static final Color DEFAULT_COLOR = new Color(0.62f, 0.84f, 0.94f, 0.82f);

    private float width = DEFAULT_WIDTH;
    private float height = DEFAULT_HEIGHT;
    private float flowDirectionX = 0f;
    private float flowDirectionZ = 1f;
    private float flowSpeed = DEFAULT_FLOW_SPEED;
    private final Color color = new Color(DEFAULT_COLOR);
    private float foamIntensity = DEFAULT_FOAM_INTENSITY;
    private float mistIntensity = DEFAULT_MIST_INTENSITY;
    private float splashIntensity = DEFAULT_SPLASH_INTENSITY;
    private int maxParticles = DEFAULT_MAX_PARTICLES;

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    /** Sets waterfall width and height in world units. */
    public void setDimensions(float width, float height) {
        if (!(width >= MIN_DIMENSION && width <= MAX_DIMENSION)
            || !(height >= MIN_DIMENSION && height <= MAX_DIMENSION)) {
            throw new IllegalArgumentException("Waterfall dimensions must be within " + MIN_DIMENSION
                + " and " + MAX_DIMENSION + ": " + width + " x " + height);
        }
        this.width = width;
        this.height = height;
    }

    public float getFlowDirectionX() {
        return flowDirectionX;
    }

    public float getFlowDirectionZ() {
        return flowDirectionZ;
    }

    /** Sets outward local XZ flow direction (normalized). */
    public void setFlowDirection(float x, float z) {
        if (!Float.isFinite(x) || !Float.isFinite(z)) {
            throw new IllegalArgumentException("Flow direction must be finite: " + x + ", " + z);
        }
        float len = (float) Math.hypot(x, z);
        if (len < 1e-6f) {
            throw new IllegalArgumentException("Flow direction cannot be zero");
        }
        this.flowDirectionX = x / len;
        this.flowDirectionZ = z / len;
    }

    public float getFlowSpeed() {
        return flowSpeed;
    }

    public void setFlowSpeed(float flowSpeed) {
        if (!(flowSpeed >= 0f && flowSpeed <= MAX_FLOW_SPEED)) {
            throw new IllegalArgumentException("Flow speed must be within 0 and " + MAX_FLOW_SPEED + ": " + flowSpeed);
        }
        this.flowSpeed = flowSpeed;
    }

    public Color getColor() {
        return new Color(color);
    }

    public Color getColor(Color out) {
        return out.set(color);
    }

    public void setColor(Color color) {
        Objects.requireNonNull(color, "color cannot be null");
        if (!(color.a >= 0f && color.a <= 1f) || !Float.isFinite(color.r) || !Float.isFinite(color.g) || !Float.isFinite(color.b)) {
            throw new IllegalArgumentException("Waterfall color must be finite with alpha in [0, 1]: " + color);
        }
        this.color.set(color);
    }

    public float getOpacity() {
        return color.a;
    }

    public void setOpacity(float opacity) {
        if (!(opacity >= 0f && opacity <= 1f)) {
            throw new IllegalArgumentException("Opacity must be within 0 and 1: " + opacity);
        }
        this.color.a = opacity;
    }

    public float getFoamIntensity() {
        return foamIntensity;
    }

    public void setFoamIntensity(float foamIntensity) {
        if (!(foamIntensity >= 0f && foamIntensity <= MAX_EFFECT_INTENSITY)) {
            throw new IllegalArgumentException("Foam intensity must be within 0 and " + MAX_EFFECT_INTENSITY + ": " + foamIntensity);
        }
        this.foamIntensity = foamIntensity;
    }

    public float getMistIntensity() {
        return mistIntensity;
    }

    public void setMistIntensity(float mistIntensity) {
        if (!(mistIntensity >= 0f && mistIntensity <= MAX_EFFECT_INTENSITY)) {
            throw new IllegalArgumentException("Mist intensity must be within 0 and " + MAX_EFFECT_INTENSITY + ": " + mistIntensity);
        }
        this.mistIntensity = mistIntensity;
    }

    public float getSplashIntensity() {
        return splashIntensity;
    }

    public void setSplashIntensity(float splashIntensity) {
        if (!(splashIntensity >= 0f && splashIntensity <= MAX_EFFECT_INTENSITY)) {
            throw new IllegalArgumentException("Splash intensity must be within 0 and " + MAX_EFFECT_INTENSITY + ": " + splashIntensity);
        }
        this.splashIntensity = splashIntensity;
    }

    public int getMaxParticles() {
        return maxParticles;
    }

    public void setMaxParticles(int maxParticles) {
        if (maxParticles < 0 || maxParticles > MAX_PARTICLES_LIMIT) {
            throw new IllegalArgumentException("maxParticles must be within 0 and " + MAX_PARTICLES_LIMIT + ": " + maxParticles);
        }
        this.maxParticles = maxParticles;
    }

    public WaterfallComponent copy() {
        WaterfallComponent copy = new WaterfallComponent();
        copy.set(this);
        return copy;
    }

    public void set(WaterfallComponent other) {
        Objects.requireNonNull(other, "other cannot be null");
        width = other.width;
        height = other.height;
        flowDirectionX = other.flowDirectionX;
        flowDirectionZ = other.flowDirectionZ;
        flowSpeed = other.flowSpeed;
        color.set(other.color);
        foamIntensity = other.foamIntensity;
        mistIntensity = other.mistIntensity;
        splashIntensity = other.splashIntensity;
        maxParticles = other.maxParticles;
        setEnabled(other.isEnabled());
    }
}
