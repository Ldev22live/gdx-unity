package io.github.ldev22live.gdxunity.engine.visualscript;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector3;

import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Transform;

import org.junit.jupiter.api.Test;

/**
 * Pins the rotation convention that graphs, scripts, the inspector and scene files share today (UVSG v3 review §3): right-handed,
 * Y up; Euler angles in degrees given as (yaw about Y, pitch about X, roll about Z) and composed as q = qYaw · qPitch · qRoll; Rotate
 * By multiplies onto the local rotation (q = current · delta). The expected quaternions were computed independently from that
 * definition; {@code engine-babylon/test/rotationConvention.test.ts} checks the web runtime against the same table.
 */
class RotationConventionTest {

    /** Quaternion components agree to this, in float arithmetic. */
    private static final float EPSILON = 1e-5f;

    /** yaw, pitch, roll (degrees) and the expected quaternion x, y, z, w (up to sign). */
    static final float[][] CASES = {
        {90, 0, 0, 0f, 0.7071068f, 0f, 0.7071068f},
        {0, 90, 0, 0.7071068f, 0f, 0f, 0.7071068f},
        {0, 0, 90, 0f, 0f, 0.7071068f, 0.7071068f},
        {30, 45, 60, 0.4396797f, 0.02226f, 0.3604234f, 0.8223632f},
        {-120, 10, 200, -0.8571903f, 0.1068957f, 0.4774233f, -0.1608261f},
    };

    /** The transform of a fresh entity (a {@link Transform} belongs to its entity). */
    private static Transform newTransform() {
        return new Entity("Probe").getTransform();
    }

    private static void assertSameRotation(float x, float y, float z, float w, Quaternion actual, String what) {
        // q and -q are the same rotation
        float sign = Math.signum(x * actual.x + y * actual.y + z * actual.z + w * actual.w);
        assertTrue(sign != 0, what + ": " + actual);
        assertEquals(x, sign * actual.x, EPSILON, what + " x");
        assertEquals(y, sign * actual.y, EPSILON, what + " y");
        assertEquals(z, sign * actual.z, EPSILON, what + " z");
        assertEquals(w, sign * actual.w, EPSILON, what + " w");
    }

    @Test
    void shouldComposeYawPitchRollAsYawThenPitchThenRollAboutYXZ() {
        for (float[] c : CASES) {
            Transform transform = newTransform();
            transform.setLocalEulerAngles(c[0], c[1], c[2]);
            assertSameRotation(c[3], c[4], c[5], c[6], transform.getLocalRotation(), "euler " + c[0] + "," + c[1] + "," + c[2]);
        }
    }

    @Test
    void shouldTurnTheForwardAxisByTheRightHandRule() {
        Transform transform = newTransform();
        // Positive yaw turns -Z (forward) toward -X: counter-clockwise seen from above, right-handed and Y up
        transform.setLocalEulerAngles(90, 0, 0);
        Vector3 forward = transform.getLocalRotation().transform(new Vector3(0, 0, -1));
        assertEquals(-1f, forward.x, EPSILON);
        assertEquals(0f, forward.z, EPSILON);
        // Positive pitch turns forward up
        transform.setLocalEulerAngles(0, 90, 0);
        forward = transform.getLocalRotation().transform(new Vector3(0, 0, -1));
        assertEquals(1f, forward.y, EPSILON);
    }

    @Test
    void shouldReportEulerAnglesAsYawPitchRollInXYZOfAVector() {
        Transform transform = newTransform();
        transform.setLocalEulerAngles(30, 45, 60);
        Vector3 angles = transform.getLocalEulerAngles();
        // x = yaw, y = pitch, z = roll: the layout of the Rotate By node's "Yaw Pitch Roll" pin and of the inspector row
        assertEquals(30f, angles.x, 1e-3f);
        assertEquals(45f, angles.y, 1e-3f);
        assertEquals(60f, angles.z, 1e-3f);
    }

    @Test
    void shouldApplyRotateByInTheEntitysOwnFrame() {
        Transform transform = newTransform();
        transform.setLocalEulerAngles(90, 0, 0);
        transform.rotate(0, 90, 0);
        // current · delta: yaw 90 then pitch 90 about the turned X axis, the same as Euler (90, 90, 0)
        Transform expected = newTransform();
        expected.setLocalEulerAngles(90, 90, 0);
        Quaternion e = expected.getLocalRotation();
        assertSameRotation(e.x, e.y, e.z, e.w, transform.getLocalRotation(), "rotate by");
    }
}
