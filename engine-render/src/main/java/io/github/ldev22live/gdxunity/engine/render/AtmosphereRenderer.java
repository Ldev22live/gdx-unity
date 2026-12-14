package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import io.github.ldev22live.gdxunity.engine.scene.environment.AtmosphereComponent;

/**
 * Draws an {@link AtmosphereComponent}'s procedural sky behind the scene and its rain or snow in front of it
 * (M3.9, TD-090; upgraded in V04, TD-113).
 *
 * <p>On {@link RenderQuality3D#LOW}, uses the lightweight two-quad sky gradient fallback for integrated GPUs.
 * On {@link RenderQuality3D#MEDIUM} and {@link RenderQuality3D#HIGH}, renders a multi-band horizon-blended
 * analytical procedural sky gradient with subtle horizon haze tinting and a procedural sun disc and warm solar halo
 * oriented along the active directional light (no external HDRI or skybox texture assets required).
 */
final class AtmosphereRenderer implements Disposable {
    /** Vertices the shape renderer holds before it flushes: room for every rain streak at once. */
    private static final int SHAPE_VERTICES = WeatherParticles.MAX_PARTICLES * 2 + 256;
    /** Length of a rain streak in world units (45 cm). */
    static final float RAIN_STREAK = 45f;
    /** Half the size of a snow flake's cross in world units (5 cm). */
    static final float SNOW_FLAKE = 5f;
    /** Rain colour (sRGB) and how opaque a streak is. */
    static final Color RAIN_COLOR = new Color(0.78f, 0.82f, 0.90f, 0.5f);
    /** Snow colour (sRGB) and how opaque a flake is. */
    static final Color SNOW_COLOR = new Color(0.97f, 0.98f, 1f, 0.9f);
    /** Seed of the weather's random positions, so a smoke test's picture repeats. */
    private static final long WEATHER_SEED = 0x5EA50FL;
    /** Horizontal sky gradient bands drawn on MEDIUM/HIGH for smooth horizon blending. */
    private static final int PROCEDURAL_SKY_BANDS = 10;
    /** Number of radial segments for the procedural sun disc and halo. */
    private static final int SUN_DISC_SEGMENTS = 24;

    private ShapeRenderer shapes;
    private final SkyGradient gradient = new SkyGradient();
    private final WeatherParticles particles = new WeatherParticles(WEATHER_SEED);
    private final Matrix4 screen = new Matrix4().setToOrtho2D(0f, 0f, 1f, 1f);
    private final Color horizon = new Color();
    private final Color zenith = new Color();
    private final Color bandBottom = new Color();
    private final Color bandTop = new Color();
    private final Color sunTint = new Color();
    private final Color glowCenter = new Color();
    private final Color glowEdge = new Color();
    private final Vector3 toSun = new Vector3();
    private final Vector3 projectedSun = new Vector3();
    private boolean disposed;

    /** Fills the current viewport with the sky gradient for {@code camera}. Legacy overload delegating to procedural sky. */
    void drawSky(Camera camera, AtmosphereComponent atmosphere) {
        drawSky(camera, atmosphere, null, null, null, null, 1f, RenderQuality3D.LOW);
    }

    /**
     * Fills the current viewport with the procedural sky (horizon blend, atmospheric haze band, and sun disc/halo
     * when visible). Uses explicit {@code zenithOverride}/{@code horizonOverride} when Time-of-Day drives the sky.
     */
    void drawSky(Camera camera, AtmosphereComponent atmosphere, Color zenithOverride, Color horizonOverride,
                 Vector3 sunDirection, Color sunColor, float sunIntensity, RenderQuality3D quality) {
        if (disposed || Gdx.gl == null) {
            return;
        }
        float pitch = (float) Math.toDegrees(Math.asin(MathUtils.clamp(camera.direction.y, -1f, 1f)));
        boolean perspective = camera instanceof PerspectiveCamera;
        float fov = perspective ? ((PerspectiveCamera) camera).fieldOfView : 0f;
        if (horizonOverride != null) {
            horizon.set(horizonOverride);
        } else {
            atmosphere.getHorizonColor(horizon);
        }
        if (zenithOverride != null) {
            zenith.set(zenithOverride);
        } else {
            atmosphere.getZenithColor(zenith);
        }
        gradient.compute(pitch, fov, perspective, horizon, zenith);
        float h = MathUtils.clamp(gradient.horizonFraction, 0f, 1f);

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        ShapeRenderer renderer = shapes();
        renderer.setProjectionMatrix(screen);
        renderer.begin(ShapeRenderer.ShapeType.Filled);
        if (h > 0f) {
            renderer.setColor(horizon);
            renderer.rect(0f, 0f, 1f, h);
        }
        if (h < 1f) {
            if (quality == RenderQuality3D.LOW) {
                Color low = gradient.lowColor;
                Color top = gradient.topColor;
                renderer.rect(0f, h, 1f, 1f - h, low, low, top, top);
            } else {
                // Multi-band analytical sky curve: concentrates atmospheric haze near the horizon and deepens zenith
                float span = 1f - h;
                for (int i = 0; i < PROCEDURAL_SKY_BANDS; i++) {
                    float t0 = i / (float) PROCEDURAL_SKY_BANDS;
                    float t1 = (i + 1) / (float) PROCEDURAL_SKY_BANDS;
                    float k0 = skyCurve(t0);
                    float k1 = skyCurve(t1);
                    lerpColor(gradient.lowColor, gradient.topColor, k0, bandBottom);
                    lerpColor(gradient.lowColor, gradient.topColor, k1, bandTop);
                    renderer.rect(0f, h + t0 * span, 1f, (t1 - t0) * span, bandBottom, bandBottom, bandTop, bandTop);
                }
            }
        }
        renderer.end();

        // Procedural sun disc & atmospheric scatter halo on MEDIUM/HIGH when directional light is active above horizon
        if (quality != RenderQuality3D.LOW && sunDirection != null && !sunDirection.isZero() && sunIntensity > 0.05f) {
            drawProceduralSun(camera, perspective, renderer, sunDirection, sunColor, sunIntensity, h);
        }
    }

    /** Analytical horizon-to-zenith curve keeping a warm/bright atmospheric haze band near the horizon. */
    static float skyCurve(float t) {
        float clamped = MathUtils.clamp(t, 0f, 1f);
        return (float) Math.pow(clamped, 0.72);
    }

    private void drawProceduralSun(Camera camera, boolean perspective, ShapeRenderer renderer,
                                   Vector3 sunDirection, Color sunColor, float sunIntensity, float horizonFrac) {
        toSun.set(sunDirection).nor().scl(-1f);
        if (toSun.y <= -0.05f) {
            return;
        }
        float sunVis = MathUtils.clamp((toSun.y + 0.05f) / 0.2f, 0f, 1f);
        float strength = MathUtils.clamp(sunIntensity * 0.75f, 0f, 1.2f) * sunVis;
        if (strength <= 0.02f) {
            return;
        }
        float aspect = camera.viewportHeight > 0f ? camera.viewportWidth / camera.viewportHeight : 16f / 9f;
        if (sunColor != null) {
            sunTint.set(sunColor);
        } else {
            sunTint.set(1f, 0.95f, 0.84f, 1f);
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        renderer.setProjectionMatrix(screen);
        renderer.begin(ShapeRenderer.ShapeType.Filled);
        if (perspective) {
            float dot = camera.direction.dot(toSun);
            if (dot > 0.05f) {
                projectedSun.set(camera.position).mulAdd(toSun, 1000f);
                camera.project(projectedSun, 0f, 0f, 1f, 1f);
                float sx = projectedSun.x;
                float sy = projectedSun.y;
                if (sx >= -0.4f && sx <= 1.4f && sy >= -0.4f && sy <= 1.4f) {
                    // Wide atmospheric forward-scatter halo + core disc
                    drawEllipseGlow(renderer, sx, sy, 0.24f / aspect, 0.24f,
                        sunTint.r, sunTint.g, sunTint.b, 0.16f * strength);
                    drawEllipseGlow(renderer, sx, sy, 0.095f / aspect, 0.095f,
                        sunTint.r, sunTint.g, sunTint.b, 0.34f * strength);
                    drawEllipseGlow(renderer, sx, sy, 0.024f / aspect, 0.024f,
                        Math.min(1f, sunTint.r * 1.08f), Math.min(1f, sunTint.g * 1.06f), Math.min(1f, sunTint.b * 1.02f),
                        Math.min(0.92f, 0.85f * strength));
                }
            }
        } else {
            // Orthographic/isometric sky: subtle warm directional horizon glow band along sun side
            float glowAlpha = MathUtils.clamp(0.14f * strength * (1f - Math.min(toSun.y, 0.85f) * 0.5f), 0f, 0.20f);
            glowCenter.set(sunTint.r, sunTint.g, sunTint.b, glowAlpha);
            glowEdge.set(sunTint.r, sunTint.g, sunTint.b, 0f);
            float bandHeight = Math.max(0.22f, (1f - horizonFrac) * 0.45f);
            renderer.rect(0f, horizonFrac, 1f, bandHeight, glowCenter, glowCenter, glowEdge, glowEdge);
        }
        renderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawEllipseGlow(ShapeRenderer renderer, float cx, float cy, float rx, float ry,
                                 float r, float g, float b, float centerAlpha) {
        glowCenter.set(r, g, b, centerAlpha);
        glowEdge.set(r, g, b, 0f);
        float step = MathUtils.PI2 / SUN_DISC_SEGMENTS;
        for (int i = 0; i < SUN_DISC_SEGMENTS; i++) {
            float a0 = i * step;
            float a1 = (i + 1) * step;
            renderer.triangle(
                cx, cy,
                cx + MathUtils.cos(a0) * rx, cy + MathUtils.sin(a0) * ry,
                cx + MathUtils.cos(a1) * rx, cy + MathUtils.sin(a1) * ry,
                glowCenter, glowEdge, glowEdge);
        }
    }

    private static void lerpColor(Color a, Color b, float t, Color out) {
        out.r = a.r + (b.r - a.r) * t;
        out.g = a.g + (b.g - a.g) * t;
        out.b = a.b + (b.b - a.b) * t;
        out.a = 1f;
    }

    /**
     * Moves the rain or snow on by {@code deltaSeconds} and draws it with depth testing, so terrain and models hide what
     * falls behind them. Nothing is drawn in clear weather.
     */
    void drawWeather(Camera camera, AtmosphereComponent atmosphere, float deltaSeconds) {
        particles.update(deltaSeconds, camera.position, atmosphere.getWeather(), atmosphere.getWeatherIntensity());
        if (disposed || Gdx.gl == null || particles.count() == 0) {
            return;
        }
        boolean rain = particles.weather() == AtmosphereComponent.Weather.RAIN;
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glDepthMask(false);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        ShapeRenderer renderer = shapes();
        renderer.setProjectionMatrix(camera.combined);
        renderer.begin(ShapeRenderer.ShapeType.Line);
        renderer.setColor(rain ? RAIN_COLOR : SNOW_COLOR);
        for (int i = 0; i < particles.count(); i++) {
            float x = particles.x(i);
            float y = particles.y(i);
            float z = particles.z(i);
            if (rain) {
                renderer.line(x, y, z, x - RAIN_STREAK * WeatherParticles.RAIN_SLANT, y + RAIN_STREAK, z);
            } else {
                renderer.line(x - SNOW_FLAKE, y, z, x + SNOW_FLAKE, y, z);
                renderer.line(x, y - SNOW_FLAKE, z, x, y + SNOW_FLAKE, z);
                renderer.line(x, y, z - SNOW_FLAKE, x, y, z + SNOW_FLAKE);
            }
        }
        renderer.end();
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
    }

    /** Particles falling after the last {@link #drawWeather}, for tests and statistics. */
    int weatherParticles() {
        return particles.count();
    }

    private ShapeRenderer shapes() {
        if (shapes == null) {
            shapes = new ShapeRenderer(SHAPE_VERTICES);
        }
        return shapes;
    }

    /** Disposes the shape renderer. Idempotent. */
    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        if (shapes != null) {
            ShapeRenderer renderer = shapes;
            shapes = null;
            renderer.dispose();
        }
    }
}
