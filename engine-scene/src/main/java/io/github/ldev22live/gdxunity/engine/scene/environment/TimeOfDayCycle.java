package io.github.ldev22live.gdxunity.engine.scene.environment;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;

import java.util.Locale;
import java.util.Objects;

/**
 * Pure headless 24-hour day/night lighting evaluator (V04-005, TD-113).
 *
 * <p>Interpolates sun elevation, direction vector, sun/moon colour &amp; intensity, sky zenith &amp; horizon colours,
 * fog colour, sky/ground IBL colours, ambient fill intensity, and recommended exposure smoothly across a 24-hour
 * cycle without requiring a graphics context or Play Mode.
 */
public final class TimeOfDayCycle {
    /** Maximum sun elevation above the horizon at solar noon, in degrees. */
    public static final float MAX_NOON_ELEVATION_DEGREES = 65f;
    /** Minimum directional light elevation used for moonlight so night shadows stay stable rather than grazing. */
    public static final float MIN_MOON_ELEVATION_DEGREES = 28f;

    /** Evaluated lighting state at one instant of the 24-hour cycle. */
    public record Sample(
        float hours,
        float sunElevationDegrees,
        Vector3 lightDirection,
        Color lightColor,
        float lightIntensity,
        Color skyZenith,
        Color skyHorizon,
        Color fogColor,
        Color skyLightColor,
        Color groundLightColor,
        float ambientIntensity,
        float exposure
    ) {
        public Sample {
            lightDirection = new Vector3(Objects.requireNonNull(lightDirection, "lightDirection cannot be null")).nor();
            lightColor = new Color(Objects.requireNonNull(lightColor, "lightColor cannot be null"));
            skyZenith = new Color(Objects.requireNonNull(skyZenith, "skyZenith cannot be null"));
            skyHorizon = new Color(Objects.requireNonNull(skyHorizon, "skyHorizon cannot be null"));
            fogColor = new Color(Objects.requireNonNull(fogColor, "fogColor cannot be null"));
            skyLightColor = new Color(Objects.requireNonNull(skyLightColor, "skyLightColor cannot be null"));
            groundLightColor = new Color(Objects.requireNonNull(groundLightColor, "groundLightColor cannot be null"));
        }
    }

    private record Keyframe(
        float hour,
        Color lightColor,
        float lightIntensity,
        Color zenith,
        Color horizon,
        Color fog,
        Color skyIbl,
        Color groundIbl,
        float ambientIntensity,
        float exposure
    ) { }

    private static final Keyframe[] KEYS = {
        key(0.0f,  rgb(0.45f, 0.56f, 0.84f), 0.22f, rgb(0.01f, 0.02f, 0.06f), rgb(0.05f, 0.08f, 0.16f), rgb(0.05f, 0.08f, 0.16f), rgb(0.10f, 0.14f, 0.28f), rgb(0.05f, 0.06f, 0.09f), 0.30f, 0.95f),
        key(5.0f,  rgb(0.60f, 0.54f, 0.72f), 0.24f, rgb(0.05f, 0.07f, 0.18f), rgb(0.24f, 0.19f, 0.28f), rgb(0.22f, 0.18f, 0.26f), rgb(0.20f, 0.20f, 0.32f), rgb(0.10f, 0.09f, 0.11f), 0.36f, 0.98f),
        key(6.2f,  rgb(1.00f, 0.68f, 0.42f), 0.78f, rgb(0.25f, 0.34f, 0.62f), rgb(0.98f, 0.66f, 0.42f), rgb(0.90f, 0.68f, 0.52f), rgb(0.62f, 0.54f, 0.52f), rgb(0.28f, 0.22f, 0.18f), 0.55f, 1.08f),
        key(8.5f,  rgb(1.00f, 0.93f, 0.82f), 1.02f, rgb(0.24f, 0.48f, 0.84f), rgb(0.76f, 0.85f, 0.94f), rgb(0.75f, 0.84f, 0.92f), rgb(0.62f, 0.74f, 0.90f), rgb(0.32f, 0.29f, 0.25f), 0.65f, 1.04f),
        key(12.0f, rgb(1.00f, 0.97f, 0.91f), 1.15f, rgb(0.20f, 0.46f, 0.86f), rgb(0.72f, 0.84f, 0.96f), rgb(0.72f, 0.84f, 0.95f), rgb(0.64f, 0.78f, 0.96f), rgb(0.34f, 0.31f, 0.26f), 0.68f, 1.02f),
        key(16.0f, rgb(1.00f, 0.91f, 0.76f), 1.05f, rgb(0.24f, 0.45f, 0.80f), rgb(0.84f, 0.82f, 0.80f), rgb(0.82f, 0.80f, 0.78f), rgb(0.64f, 0.70f, 0.82f), rgb(0.33f, 0.28f, 0.23f), 0.62f, 1.05f),
        key(17.4f, rgb(1.00f, 0.72f, 0.38f), 0.92f, rgb(0.26f, 0.31f, 0.58f), rgb(0.99f, 0.66f, 0.34f), rgb(0.94f, 0.68f, 0.45f), rgb(0.66f, 0.52f, 0.46f), rgb(0.30f, 0.22f, 0.16f), 0.56f, 1.10f),
        key(18.7f, rgb(0.98f, 0.52f, 0.34f), 0.55f, rgb(0.18f, 0.16f, 0.38f), rgb(0.88f, 0.44f, 0.30f), rgb(0.72f, 0.42f, 0.36f), rgb(0.42f, 0.32f, 0.44f), rgb(0.19f, 0.14f, 0.14f), 0.44f, 1.04f),
        key(20.0f, rgb(0.50f, 0.58f, 0.82f), 0.26f, rgb(0.03f, 0.05f, 0.13f), rgb(0.11f, 0.14f, 0.25f), rgb(0.10f, 0.13f, 0.23f), rgb(0.15f, 0.19f, 0.34f), rgb(0.07f, 0.08f, 0.12f), 0.33f, 0.96f),
        key(24.0f, rgb(0.45f, 0.56f, 0.84f), 0.22f, rgb(0.01f, 0.02f, 0.06f), rgb(0.05f, 0.08f, 0.16f), rgb(0.05f, 0.08f, 0.16f), rgb(0.10f, 0.14f, 0.28f), rgb(0.05f, 0.06f, 0.09f), 0.30f, 0.95f)
    };

    private TimeOfDayCycle() { }

    /** Wraps {@code hours} into {@code [0, 24)}. */
    public static float normalizeHours(float hours) {
        if (!Float.isFinite(hours)) {
            throw new IllegalArgumentException("hours must be finite: " + hours);
        }
        float wrapped = hours % 24f;
        return wrapped < 0f ? wrapped + 24f : wrapped;
    }

    /** Formats hours into {@code HH:MM} (e.g., {@code 17.5f -> "17:30"}). */
    public static String formatClock(float hours) {
        float norm = normalizeHours(hours);
        int totalMinutes = Math.round(norm * 60f) % (24 * 60);
        return String.format(Locale.ROOT, "%02d:%02d", totalMinutes / 60, totalMinutes % 60);
    }

    /**
     * Evaluates the lighting and sky state at {@code hours} ({@code 0..24}) with the sun track oriented at
     * {@code azimuthDegrees}.
     */
    public static Sample evaluate(float hours, float azimuthDegrees) {
        float h = normalizeHours(hours);
        if (!Float.isFinite(azimuthDegrees)) {
            throw new IllegalArgumentException("azimuthDegrees must be finite: " + azimuthDegrees);
        }
        // Sun arc: 06:00 sunrise (0 deg), 12:00 noon (+65 deg), 18:00 sunset (0 deg), 00:00 (-65 deg)
        float phaseRad = (h - 6f) / 24f * MathUtils.PI2;
        float sunElevation = MathUtils.sin(phaseRad) * MAX_NOON_ELEVATION_DEGREES;
        float horizontalAngle = MathUtils.cos(phaseRad);
        float azRad = azimuthDegrees * MathUtils.degreesToRadians;

        // Effective directional light elevation: stays above horizon at night to simulate moonlight casting softly down
        float effectiveElev = sunElevation >= 6f
            ? sunElevation
            : (sunElevation <= -6f
                ? MIN_MOON_ELEVATION_DEGREES + Math.abs(sunElevation / MAX_NOON_ELEVATION_DEGREES) * 20f
                : MathUtils.lerp(MIN_MOON_ELEVATION_DEGREES, 10f, (sunElevation + 6f) / 12f));
        float elevRad = effectiveElev * MathUtils.degreesToRadians;
        float cosE = MathUtils.cos(elevRad);
        float sinE = MathUtils.sin(elevRad);
        // Sun travels east (+X/+Z) to west (-X/-Z) oriented by azimuth; light vector points FROM sun TOWARD ground
        float trackSign = sunElevation >= -6f ? horizontalAngle : -horizontalAngle;
        float dirX = -(MathUtils.cos(azRad) * trackSign * cosE + MathUtils.sin(azRad) * 0.35f * cosE);
        float dirY = -sinE;
        float dirZ = -(MathUtils.sin(azRad) * trackSign * cosE - MathUtils.cos(azRad) * 0.35f * cosE);
        Vector3 lightDir = new Vector3(dirX, dirY, dirZ).nor();

        Keyframe a = KEYS[0];
        Keyframe b = KEYS[KEYS.length - 1];
        for (int i = 0; i < KEYS.length - 1; i++) {
            if (h >= KEYS[i].hour && h <= KEYS[i + 1].hour) {
                a = KEYS[i];
                b = KEYS[i + 1];
                break;
            }
        }
        float span = Math.max(b.hour - a.hour, 1e-4f);
        float t = MathUtils.clamp((h - a.hour) / span, 0f, 1f);
        // Smoothstep eases transitions through dawn and dusk
        float s = t * t * (3f - 2f * t);

        return new Sample(
            h,
            sunElevation,
            lightDir,
            lerpColor(a.lightColor, b.lightColor, s),
            MathUtils.lerp(a.lightIntensity, b.lightIntensity, s),
            lerpColor(a.zenith, b.zenith, s),
            lerpColor(a.horizon, b.horizon, s),
            lerpColor(a.fog, b.fog, s),
            lerpColor(a.skyIbl, b.skyIbl, s),
            lerpColor(a.groundIbl, b.groundIbl, s),
            MathUtils.lerp(a.ambientIntensity, b.ambientIntensity, s),
            MathUtils.lerp(a.exposure, b.exposure, s)
        );
    }

    /** Advances {@code atmosphere}'s time-of-day clock when enabled and playing; returns true if the clock moved. */
    public static boolean advance(AtmosphereComponent atmosphere, float deltaSeconds) {
        if (atmosphere == null || !atmosphere.isTimeOfDayEnabled() || !atmosphere.isTimeOfDayPlaying()
            || atmosphere.getTimeOfDaySpeed() <= 0f || !(deltaSeconds > 0f)) {
            return false;
        }
        float next = normalizeHours(atmosphere.getTimeOfDayHours() + deltaSeconds * atmosphere.getTimeOfDaySpeed());
        atmosphere.setTimeOfDayHours(next);
        return true;
    }

    private static Color lerpColor(Color a, Color b, float t) {
        return new Color(
            a.r + (b.r - a.r) * t,
            a.g + (b.g - a.g) * t,
            a.b + (b.b - a.b) * t,
            1f
        );
    }

    private static Keyframe key(float hour, Color lightColor, float lightIntensity, Color zenith, Color horizon, Color fog,
                                Color skyIbl, Color groundIbl, float ambientIntensity, float exposure) {
        return new Keyframe(hour, lightColor, lightIntensity, zenith, horizon, fog, skyIbl, groundIbl, ambientIntensity, exposure);
    }

    private static Color rgb(float r, float g, float b) {
        return new Color(r, g, b, 1f);
    }
}
