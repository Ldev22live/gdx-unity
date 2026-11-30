package io.github.ldev22live.gdxunity.editor.core.gizmo;

import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Plane;
import com.badlogic.gdx.math.Quaternion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.collision.Ray;
import io.github.ldev22live.gdxunity.editor.core.ToolMode;
import io.github.ldev22live.gdxunity.engine.scene.Transform;

/**
 * Pure mathematical algorithms for Move, Rotate, and Scale gizmo handle hit-testing and manipulation.
 * Isolated from rendering and windowing contexts for 100% deterministic unit testing.
 */
public final class TransformGizmoMath {

    public static final float DEFAULT_AXIS_LENGTH = 60f;
    public static final float DEFAULT_HANDLE_RADIUS = 10f;
    public static final float DEFAULT_CENTER_RADIUS = 12f;
    public static final float DEFAULT_ROTATION_RADIUS = 50f;
    public static final float ROTATION_RING_TOLERANCE = 12f;
    public static final float MIN_SCALE = 0.001f;
    /** Side length of the 3D planar move handles as a fraction of the axis length. */
    public static final float PLANE_HANDLE_SIZE_RATIO = 0.35f;
    /** In a perspective view the axis length is this fraction of the visible height at the gizmo's depth. */
    public static final float PERSPECTIVE_VIEW_FRACTION = 0.15f;
    /** Below this, a ray and an axis (or plane) are treated as parallel. */
    private static final float PARALLEL_EPSILON = 1e-6f;

    private TransformGizmoMath() {}

    /**
     * Hit-tests gizmo handles at the given world coordinate.
     *
     * @param toolMode     active tool mode (MOVE, ROTATE, SCALE)
     * @param origin       world-space origin of the selected entity
     * @param clickWorldPos point of world click
     * @param scaleFactor  camera zoom/scaling factor (to keep pixel-relative sizes)
     * @return GizmoHandle hit or GizmoHandle.NONE
     */
    public static GizmoHandle hitTest(ToolMode toolMode, Vector3 origin, Vector2 clickWorldPos, float scaleFactor) {
        if (toolMode == null || origin == null || clickWorldPos == null || toolMode == ToolMode.SELECT) {
            return GizmoHandle.NONE;
        }

        float effectiveScale = (scaleFactor <= 0f) ? 1.0f : scaleFactor;
        float axisLen = DEFAULT_AXIS_LENGTH * effectiveScale;
        float handleRadius = DEFAULT_HANDLE_RADIUS * effectiveScale;
        float centerRadius = DEFAULT_CENTER_RADIUS * effectiveScale;
        float rotRadius = DEFAULT_ROTATION_RADIUS * effectiveScale;
        float rotTol = ROTATION_RING_TOLERANCE * effectiveScale;

        float ox = origin.x;
        float oy = origin.y;
        float cx = clickWorldPos.x;
        float cy = clickWorldPos.y;

        float distToOrigin = Vector2.dst(ox, oy, cx, cy);

        switch (toolMode) {
            case MOVE -> {
                // 1. Center handle (plane translation)
                if (distToOrigin <= centerRadius) {
                    return GizmoHandle.MOVE_CENTER;
                }

                // 2. X Axis (from (ox, oy) to (ox + axisLen, oy))
                if (cx >= ox && cx <= ox + axisLen + handleRadius && Math.abs(cy - oy) <= handleRadius) {
                    return GizmoHandle.MOVE_X;
                }

                // 3. Y Axis (from (ox, oy) to (ox, oy + axisLen))
                if (cy >= oy && cy <= oy + axisLen + handleRadius && Math.abs(cx - ox) <= handleRadius) {
                    return GizmoHandle.MOVE_Y;
                }
            }
            case ROTATE -> {
                // Check distance to circular rotation ring
                if (Math.abs(distToOrigin - rotRadius) <= rotTol) {
                    return GizmoHandle.ROTATE_Z;
                }
            }
            case SCALE -> {
                // 1. Center / Uniform Scale handle
                if (distToOrigin <= centerRadius) {
                    return GizmoHandle.SCALE_UNIFORM;
                }

                // 2. X Axis scale handle (box at end of axis or on axis)
                if (cx >= ox && cx <= ox + axisLen + handleRadius && Math.abs(cy - oy) <= handleRadius) {
                    return GizmoHandle.SCALE_X;
                }

                // 3. Y Axis scale handle
                if (cy >= oy && cy <= oy + axisLen + handleRadius && Math.abs(cx - ox) <= handleRadius) {
                    return GizmoHandle.SCALE_Y;
                }
            }
            default -> {}
        }

        return GizmoHandle.NONE;
    }

    /**
     * Calculates the new local position during a MOVE gizmo drag.
     */
    public static Vector3 calculateMovedLocalPosition(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector2 startWorldPos,
        Vector2 currentWorldPos
    ) {
        return calculateMovedLocalPosition(snapshot, handle, startWorldPos, currentWorldPos, null);
    }

    /**
     * Calculates the new local position during a MOVE gizmo drag, applying {@code snap} to moved world axes when enabled.
     */
    public static Vector3 calculateMovedLocalPosition(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector2 startWorldPos,
        Vector2 currentWorldPos,
        TransformSnapSettings snap
    ) {
        if (snapshot == null || handle == null || startWorldPos == null || currentWorldPos == null) {
            return snapshot != null ? snapshot.localPosition() : new Vector3();
        }

        float deltaX = currentWorldPos.x - startWorldPos.x;
        float deltaY = currentWorldPos.y - startWorldPos.y;
        boolean doSnap = snap != null && snap.isEnabled();

        Vector3 targetWorldPos = new Vector3(snapshot.worldPosition());

        switch (handle) {
            case MOVE_X -> targetWorldPos.x = doSnap ? snap.snapTranslation(targetWorldPos.x + deltaX) : targetWorldPos.x + deltaX;
            case MOVE_Y -> targetWorldPos.y = doSnap ? snap.snapTranslation(targetWorldPos.y + deltaY) : targetWorldPos.y + deltaY;
            case MOVE_CENTER -> {
                targetWorldPos.x = doSnap ? snap.snapTranslation(targetWorldPos.x + deltaX) : targetWorldPos.x + deltaX;
                targetWorldPos.y = doSnap ? snap.snapTranslation(targetWorldPos.y + deltaY) : targetWorldPos.y + deltaY;
            }
            default -> {
                return snapshot.localPosition();
            }
        }

        // Convert targetWorldPos to local space based on snapshot parent
        return worldToLocalPosition(targetWorldPos, snapshot);
    }

    /**
     * Calculates the new local rotation (Quaternion) during a ROTATE_Z gizmo drag.
     */
    public static Quaternion calculateRotatedLocalRotation(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector2 startWorldPos,
        Vector2 currentWorldPos
    ) {
        return calculateRotatedLocalRotation(snapshot, handle, startWorldPos, currentWorldPos, null);
    }

    /**
     * Calculates the new local rotation (Quaternion) during a ROTATE_Z gizmo drag, snapping angular delta when {@code snap} is enabled.
     */
    public static Quaternion calculateRotatedLocalRotation(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector2 startWorldPos,
        Vector2 currentWorldPos,
        TransformSnapSettings snap
    ) {
        if (snapshot == null || handle != GizmoHandle.ROTATE_Z || startWorldPos == null || currentWorldPos == null) {
            return snapshot != null ? snapshot.localRotation() : new Quaternion();
        }

        float ox = snapshot.worldPosition().x;
        float oy = snapshot.worldPosition().y;

        float startAngle = MathUtils.atan2(startWorldPos.y - oy, startWorldPos.x - ox) * MathUtils.radDeg;
        float currentAngle = MathUtils.atan2(currentWorldPos.y - oy, currentWorldPos.x - ox) * MathUtils.radDeg;

        float deltaAngleDeg = currentAngle - startAngle;
        if (snap != null && snap.isEnabled()) {
            deltaAngleDeg = snap.snapAngleDegrees(deltaAngleDeg);
        }

        // Apply delta rotation around Z axis to snapshot world rotation
        Quaternion deltaRot = new Quaternion().setFromAxis(0f, 0f, 1f, deltaAngleDeg);
        Quaternion newWorldRot = new Quaternion(deltaRot).mul(snapshot.worldRotation());

        // Convert newWorldRot into local rotation using parent
        return worldToLocalRotation(newWorldRot, snapshot);
    }

    /**
     * Calculates the new local scale during a SCALE gizmo drag.
     */
    public static Vector3 calculateScaledLocalScale(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector2 startWorldPos,
        Vector2 currentWorldPos,
        float scaleFactor
    ) {
        return calculateScaledLocalScale(snapshot, handle, startWorldPos, currentWorldPos, scaleFactor, null);
    }

    /**
     * Calculates the new local scale during a SCALE gizmo drag, snapping scaled axes when {@code snap} is enabled.
     */
    public static Vector3 calculateScaledLocalScale(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector2 startWorldPos,
        Vector2 currentWorldPos,
        float scaleFactor,
        TransformSnapSettings snap
    ) {
        if (snapshot == null || handle == null || startWorldPos == null || currentWorldPos == null) {
            return snapshot != null ? snapshot.localScale() : new Vector3(1f, 1f, 1f);
        }

        float effectiveScale = (scaleFactor <= 0f) ? 1.0f : scaleFactor;
        float axisLen = DEFAULT_AXIS_LENGTH * effectiveScale;
        if (axisLen == 0f) axisLen = 1f;
        boolean doSnap = snap != null && snap.isEnabled();

        Vector3 newLocalScale = new Vector3(snapshot.localScale());

        float deltaX = currentWorldPos.x - startWorldPos.x;
        float deltaY = currentWorldPos.y - startWorldPos.y;

        switch (handle) {
            case SCALE_X -> {
                float factor = 1.0f + (deltaX / axisLen);
                float targetScaleX = sanitizeScale(snapshot.localScale().x * factor);
                newLocalScale.x = doSnap ? snap.snapScale(targetScaleX) : targetScaleX;
            }
            case SCALE_Y -> {
                float factor = 1.0f + (deltaY / axisLen);
                float targetScaleY = sanitizeScale(snapshot.localScale().y * factor);
                newLocalScale.y = doSnap ? snap.snapScale(targetScaleY) : targetScaleY;
            }
            case SCALE_UNIFORM -> {
                // Average delta along both axes
                float deltaUniform = (deltaX + deltaY) * 0.5f;
                float factor = 1.0f + (deltaUniform / axisLen);
                float sx = sanitizeScale(snapshot.localScale().x * factor);
                float sy = sanitizeScale(snapshot.localScale().y * factor);
                newLocalScale.x = doSnap ? snap.snapScale(sx) : sx;
                newLocalScale.y = doSnap ? snap.snapScale(sy) : sy;
            }
            default -> {}
        }

        return newLocalScale;
    }

    /**
     * Hit-tests 3D gizmo handles using a world-space picking ray (see {@code ViewportPicker.getPickRay}).
     *
     * <p>Handle extents mirror what {@code TransformGizmoRenderer} draws in a perspective viewport:
     * axis handles span from the origin to the tip box at {@code axisLen + handleRadius}, planar move
     * handles are squares of side {@code axisLen * PLANE_HANDLE_SIZE_RATIO}, and rotation rings are
     * circles of radius {@code DEFAULT_ROTATION_RADIUS} in the planes perpendicular to each world axis.
     * Rotation mode has no center handle.
     *
     * @param toolMode    active tool mode (MOVE, ROTATE, SCALE)
     * @param origin      world-space origin of the selected entity
     * @param ray         world-space picking ray
     * @param scaleFactor scaling factor to keep pixel-relative sizes
     * @return GizmoHandle hit or GizmoHandle.NONE
     */
    public static GizmoHandle hitTest3D(ToolMode toolMode, Vector3 origin, Ray ray, float scaleFactor) {
        if (toolMode == null || origin == null || ray == null || toolMode == ToolMode.SELECT) {
            return GizmoHandle.NONE;
        }

        float effectiveScale = (scaleFactor <= 0f) ? 1.0f : scaleFactor;
        float axisLen = DEFAULT_AXIS_LENGTH * effectiveScale;
        float handleRadius = DEFAULT_HANDLE_RADIUS * effectiveScale;
        float centerRadius = DEFAULT_CENTER_RADIUS * effectiveScale;
        float rotRadius = DEFAULT_ROTATION_RADIUS * effectiveScale;
        float rotTol = ROTATION_RING_TOLERANCE * effectiveScale;
        float axisReach = axisLen + handleRadius;
        float planeSize = axisLen * PLANE_HANDLE_SIZE_RATIO;
        float planeHalfThickness = handleRadius * 0.5f;

        switch (toolMode) {
            case MOVE -> {
                if (rayHitsBox(ray, origin, -centerRadius, -centerRadius, -centerRadius, centerRadius, centerRadius, centerRadius)) {
                    return GizmoHandle.MOVE_CENTER;
                }
                if (rayHitsBox(ray, origin, 0f, 0f, -planeHalfThickness, planeSize, planeSize, planeHalfThickness)) {
                    return GizmoHandle.MOVE_PLANE_XY;
                }
                if (rayHitsBox(ray, origin, 0f, -planeHalfThickness, 0f, planeSize, planeHalfThickness, planeSize)) {
                    return GizmoHandle.MOVE_PLANE_XZ;
                }
                if (rayHitsBox(ray, origin, -planeHalfThickness, 0f, 0f, planeHalfThickness, planeSize, planeSize)) {
                    return GizmoHandle.MOVE_PLANE_YZ;
                }
                if (rayHitsBox(ray, origin, 0f, -handleRadius, -handleRadius, axisReach, handleRadius, handleRadius)) {
                    return GizmoHandle.MOVE_X;
                }
                if (rayHitsBox(ray, origin, -handleRadius, 0f, -handleRadius, handleRadius, axisReach, handleRadius)) {
                    return GizmoHandle.MOVE_Y;
                }
                if (rayHitsBox(ray, origin, -handleRadius, -handleRadius, 0f, handleRadius, handleRadius, axisReach)) {
                    return GizmoHandle.MOVE_Z;
                }
            }
            case ROTATE -> {
                if (rayHitsRing(ray, origin, Vector3.Z, rotRadius, rotTol)) {
                    return GizmoHandle.ROTATE_Z;
                }
                if (rayHitsRing(ray, origin, Vector3.Y, rotRadius, rotTol)) {
                    return GizmoHandle.ROTATE_Y;
                }
                if (rayHitsRing(ray, origin, Vector3.X, rotRadius, rotTol)) {
                    return GizmoHandle.ROTATE_X;
                }
            }
            case SCALE -> {
                if (rayHitsBox(ray, origin, -centerRadius, -centerRadius, -centerRadius, centerRadius, centerRadius, centerRadius)) {
                    return GizmoHandle.SCALE_UNIFORM;
                }
                if (rayHitsBox(ray, origin, 0f, -handleRadius, -handleRadius, axisReach, handleRadius, handleRadius)) {
                    return GizmoHandle.SCALE_X;
                }
                if (rayHitsBox(ray, origin, -handleRadius, 0f, -handleRadius, handleRadius, axisReach, handleRadius)) {
                    return GizmoHandle.SCALE_Y;
                }
                if (rayHitsBox(ray, origin, -handleRadius, -handleRadius, 0f, handleRadius, handleRadius, axisReach)) {
                    return GizmoHandle.SCALE_Z;
                }
            }
            default -> {}
        }

        return GizmoHandle.NONE;
    }

    /** Tests the ray against an axis-aligned box given as min/max offsets from {@code origin}. */
    private static boolean rayHitsBox(
        Ray ray, Vector3 origin,
        float minX, float minY, float minZ,
        float maxX, float maxY, float maxZ
    ) {
        BoundingBox box = new BoundingBox(
            new Vector3(origin.x + minX, origin.y + minY, origin.z + minZ),
            new Vector3(origin.x + maxX, origin.y + maxY, origin.z + maxZ)
        );
        return Intersector.intersectRayBoundsFast(ray, box);
    }

    /** Tests whether the ray crosses the ring of {@code radius} around {@code origin} in the plane with {@code normal}. */
    private static boolean rayHitsRing(Ray ray, Vector3 origin, Vector3 normal, float radius, float tolerance) {
        Vector3 hitPoint = new Vector3();
        if (!Intersector.intersectRayPlane(ray, new Plane(normal, origin), hitPoint)) {
            return false;
        }
        return Math.abs(hitPoint.dst(origin) - radius) <= tolerance;
    }

    /**
     * Calculates the new local position during a 3D MOVE gizmo drag.
     */
    public static Vector3 calculateMoved3DLocalPosition(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector3 startWorldPos,
        Vector3 currentWorldPos
    ) {
        return calculateMoved3DLocalPosition(snapshot, handle, startWorldPos, currentWorldPos, null);
    }

    /**
     * Calculates the new local position during a 3D MOVE gizmo drag, snapping moved world axes when {@code snap} is enabled.
     */
    public static Vector3 calculateMoved3DLocalPosition(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector3 startWorldPos,
        Vector3 currentWorldPos,
        TransformSnapSettings snap
    ) {
        if (snapshot == null || handle == null || startWorldPos == null || currentWorldPos == null) {
            return snapshot != null ? snapshot.localPosition() : new Vector3();
        }

        Vector3 delta = new Vector3(currentWorldPos).sub(startWorldPos);
        Vector3 targetWorldPos = new Vector3(snapshot.worldPosition());
        boolean doSnap = snap != null && snap.isEnabled();

        switch (handle) {
            case MOVE_X -> targetWorldPos.x = doSnap ? snap.snapTranslation(targetWorldPos.x + delta.x) : targetWorldPos.x + delta.x;
            case MOVE_Y -> targetWorldPos.y = doSnap ? snap.snapTranslation(targetWorldPos.y + delta.y) : targetWorldPos.y + delta.y;
            case MOVE_Z -> targetWorldPos.z = doSnap ? snap.snapTranslation(targetWorldPos.z + delta.z) : targetWorldPos.z + delta.z;
            case MOVE_CENTER, MOVE_PLANE_XY -> {
                targetWorldPos.x = doSnap ? snap.snapTranslation(targetWorldPos.x + delta.x) : targetWorldPos.x + delta.x;
                targetWorldPos.y = doSnap ? snap.snapTranslation(targetWorldPos.y + delta.y) : targetWorldPos.y + delta.y;
            }
            case MOVE_PLANE_XZ -> {
                targetWorldPos.x = doSnap ? snap.snapTranslation(targetWorldPos.x + delta.x) : targetWorldPos.x + delta.x;
                targetWorldPos.z = doSnap ? snap.snapTranslation(targetWorldPos.z + delta.z) : targetWorldPos.z + delta.z;
            }
            case MOVE_PLANE_YZ -> {
                targetWorldPos.y = doSnap ? snap.snapTranslation(targetWorldPos.y + delta.y) : targetWorldPos.y + delta.y;
                targetWorldPos.z = doSnap ? snap.snapTranslation(targetWorldPos.z + delta.z) : targetWorldPos.z + delta.z;
            }
            default -> {
                return snapshot.localPosition();
            }
        }

        return worldToLocalPosition(targetWorldPos, snapshot);
    }

    /**
     * Calculates the new local rotation during a 3D ROTATE gizmo drag around an axis.
     */
    public static Quaternion calculateRotated3DLocalRotation(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        float deltaAngleDeg
    ) {
        return calculateRotated3DLocalRotation(snapshot, handle, deltaAngleDeg, null);
    }

    /**
     * Calculates the new local rotation during a 3D ROTATE gizmo drag around an axis, snapping angle when {@code snap} is enabled.
     */
    public static Quaternion calculateRotated3DLocalRotation(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        float deltaAngleDeg,
        TransformSnapSettings snap
    ) {
        if (snapshot == null || handle == null) {
            return snapshot != null ? snapshot.localRotation() : new Quaternion();
        }

        Vector3 axis;
        switch (handle) {
            case ROTATE_X -> axis = Vector3.X;
            case ROTATE_Y -> axis = Vector3.Y;
            case ROTATE_Z -> axis = Vector3.Z;
            default -> {
                return snapshot.localRotation();
            }
        }

        float effectiveAngle = (snap != null && snap.isEnabled()) ? snap.snapAngleDegrees(deltaAngleDeg) : deltaAngleDeg;
        Quaternion deltaRot = new Quaternion().setFromAxis(axis, effectiveAngle);
        Quaternion newWorldRot = new Quaternion(deltaRot).mul(snapshot.worldRotation());
        return worldToLocalRotation(newWorldRot, snapshot);
    }

    /**
     * Calculates the new local scale during a 3D SCALE gizmo drag.
     */
    public static Vector3 calculateScaled3DLocalScale(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector3 delta,
        float scaleFactor
    ) {
        return calculateScaled3DLocalScale(snapshot, handle, delta, scaleFactor, null);
    }

    /**
     * Calculates the new local scale during a 3D SCALE gizmo drag, snapping scaled axes when {@code snap} is enabled.
     */
    public static Vector3 calculateScaled3DLocalScale(
        TransformSnapshot snapshot,
        GizmoHandle handle,
        Vector3 delta,
        float scaleFactor,
        TransformSnapSettings snap
    ) {
        if (snapshot == null || handle == null || delta == null) {
            return snapshot != null ? snapshot.localScale() : new Vector3(1f, 1f, 1f);
        }

        float effectiveScale = (scaleFactor <= 0f) ? 1.0f : scaleFactor;
        float axisLen = DEFAULT_AXIS_LENGTH * effectiveScale;
        if (axisLen == 0f) axisLen = 1f;
        boolean doSnap = snap != null && snap.isEnabled();

        Vector3 newLocalScale = new Vector3(snapshot.localScale());

        switch (handle) {
            case SCALE_X -> {
                float factor = 1.0f + (delta.x / axisLen);
                float sx = sanitizeScale(snapshot.localScale().x * factor);
                newLocalScale.x = doSnap ? snap.snapScale(sx) : sx;
            }
            case SCALE_Y -> {
                float factor = 1.0f + (delta.y / axisLen);
                float sy = sanitizeScale(snapshot.localScale().y * factor);
                newLocalScale.y = doSnap ? snap.snapScale(sy) : sy;
            }
            case SCALE_Z -> {
                float factor = 1.0f + (delta.z / axisLen);
                float sz = sanitizeScale(snapshot.localScale().z * factor);
                newLocalScale.z = doSnap ? snap.snapScale(sz) : sz;
            }
            case SCALE_UNIFORM -> {
                float deltaUniform = (delta.x + delta.y + delta.z) / 3f;
                float factor = 1.0f + (deltaUniform / axisLen);
                float sx = sanitizeScale(snapshot.localScale().x * factor);
                float sy = sanitizeScale(snapshot.localScale().y * factor);
                float sz = sanitizeScale(snapshot.localScale().z * factor);
                newLocalScale.x = doSnap ? snap.snapScale(sx) : sx;
                newLocalScale.y = doSnap ? snap.snapScale(sy) : sy;
                newLocalScale.z = doSnap ? snap.snapScale(sz) : sz;
            }
            default -> {}
        }

        return newLocalScale;
    }

    /**
     * Scale factor that keeps a 3D gizmo a constant size on screen (TD-016 extension for perspective cameras):
     * the axis length becomes {@link #PERSPECTIVE_VIEW_FRACTION} of the visible height at the gizmo's distance.
     *
     * @param fieldOfViewDegrees vertical field of view of the perspective camera
     */
    public static float orthographicScaleFactor(float visibleHeight) {
        return Math.max(MIN_SCALE, Math.abs(visibleHeight) * PERSPECTIVE_VIEW_FRACTION / DEFAULT_AXIS_LENGTH);
    }

    /**
     * Gizmo size factor for a perspective camera; see {@link #orthographicScaleFactor(float)} for orthographic views.
     */
    public static float perspectiveScaleFactor(Vector3 cameraPosition, Vector3 origin, float fieldOfViewDegrees) {
        float distance = cameraPosition.dst(origin);
        float visibleHeight = 2f * distance * (float) Math.tan(Math.toRadians(fieldOfViewDegrees) * 0.5);
        return Math.max(MIN_SCALE, visibleHeight * PERSPECTIVE_VIEW_FRACTION / DEFAULT_AXIS_LENGTH);
    }

    /**
     * Point on the infinite line {@code origin + s * axis} closest to the ray, or {@code null} when the ray is
     * parallel to the axis.
     */
    public static Vector3 closestPointOnAxis(Ray ray, Vector3 origin, Vector3 axis) {
        Vector3 w0 = new Vector3(origin).sub(ray.origin);
        float a = axis.dot(axis);
        float b = axis.dot(ray.direction);
        float c = ray.direction.dot(ray.direction);
        float d = axis.dot(w0);
        float e = ray.direction.dot(w0);
        float denominator = a * c - b * b;
        if (Math.abs(denominator) < PARALLEL_EPSILON) {
            return null;
        }
        float s = (b * e - c * d) / denominator;
        return new Vector3(axis).scl(s).add(origin);
    }

    /**
     * Where a 3D drag of {@code handle} is measured: the closest point on the handle's axis for axis handles,
     * otherwise the ray's intersection with the handle's plane through {@code origin}. Returns {@code null}
     * when the ray is parallel to that axis or plane.
     */
    public static Vector3 dragPoint3D(GizmoHandle handle, Ray ray, Vector3 origin) {
        Vector3 axis = handleAxis(handle);
        if (axis != null) {
            return closestPointOnAxis(ray, origin, axis);
        }
        Vector3 normal = handlePlaneNormal(handle);
        if (normal == null) {
            return null;
        }
        Vector3 hit = new Vector3();
        if (Math.abs(ray.direction.dot(normal)) < PARALLEL_EPSILON
            || !Intersector.intersectRayPlane(ray, new Plane(normal, origin), hit)) {
            return null;
        }
        return hit;
    }

    /** World axis an axis handle moves or scales along, or {@code null} for plane, ring and center handles. */
    public static Vector3 handleAxis(GizmoHandle handle) {
        return switch (handle) {
            case MOVE_X, SCALE_X -> Vector3.X;
            case MOVE_Y, SCALE_Y -> Vector3.Y;
            case MOVE_Z, SCALE_Z -> Vector3.Z;
            default -> null;
        };
    }

    /**
     * Normal of the plane a plane, ring or center handle is dragged in. Center handles use the XY plane, matching
     * {@link #calculateMoved3DLocalPosition}.
     */
    public static Vector3 handlePlaneNormal(GizmoHandle handle) {
        return switch (handle) {
            case MOVE_PLANE_XY, MOVE_CENTER, SCALE_UNIFORM, ROTATE_Z -> Vector3.Z;
            case MOVE_PLANE_XZ, ROTATE_Y -> Vector3.Y;
            case MOVE_PLANE_YZ, ROTATE_X -> Vector3.X;
            default -> null;
        };
    }

    /** Signed angle in degrees from {@code from} to {@code to}, counter-clockwise around {@code normal}. */
    public static float signedAngleDegrees(Vector3 from, Vector3 to, Vector3 normal) {
        float sine = new Vector3(from).crs(to).dot(normal);
        float cosine = from.dot(to);
        return (float) Math.toDegrees(Math.atan2(sine, cosine));
    }

    public static float sanitizeScale(float scale) {
        if (Float.isNaN(scale) || Float.isInfinite(scale)) {
            return 1.0f;
        }
        if (scale < MIN_SCALE) {
            return MIN_SCALE;
        }
        return scale;
    }

    // --- Helper transformations between World and Local space based on snapshot parent ---

    public static Vector3 worldToLocalPosition(Vector3 targetWorldPos, TransformSnapshot snapshot) {
        if (snapshot.parentWorldPosition() == null) {
            return new Vector3(targetWorldPos);
        }

        Vector3 diff = new Vector3(targetWorldPos).sub(snapshot.parentWorldPosition());
        Quaternion invParentRot = new Quaternion(snapshot.parentWorldRotation()).conjugate();
        invParentRot.transform(diff);

        Vector3 pScale = snapshot.parentWorldScale();
        if (pScale.x != 0f) diff.x /= pScale.x;
        if (pScale.y != 0f) diff.y /= pScale.y;
        if (pScale.z != 0f) diff.z /= pScale.z;

        return diff;
    }

    public static Quaternion worldToLocalRotation(Quaternion targetWorldRot, TransformSnapshot snapshot) {
        if (snapshot.parentWorldRotation() == null) {
            return new Quaternion(targetWorldRot);
        }
        return new Quaternion(snapshot.parentWorldRotation()).conjugate().mul(targetWorldRot);
    }
}
