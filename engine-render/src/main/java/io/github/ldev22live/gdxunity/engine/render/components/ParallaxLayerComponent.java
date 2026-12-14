package io.github.ldev22live.gdxunity.engine.render.components;

import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.scene.BaseComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;

/**
 * A 2D background layer that scrolls slower than the world (TD-119): while the scene runs, the entity is moved with the camera by
 * {@link #getFactorX()} and {@link #getFactorY()} of the camera's travel away from {@link #getReferenceX()},
 * {@link #getReferenceY()}, so a factor of 0 stays put like the level, 1 stays fixed on screen like the sky, and values between
 * look farther away the nearer they are to 1. Where the entity is placed is where it shows when the camera is at the reference
 * point, which is also how the editor shows it. The entity's own renderers (a sprite, a shape) draw it; this component only moves
 * it.
 *
 * <p>The camera is the first enabled {@link CameraComponent} of the scene, in the scene's order. Put layers after the camera's
 * entity so they follow the camera's position of the same frame.
 */
public class ParallaxLayerComponent extends BaseComponent {
    /** Largest factor: a layer that moves faster than the camera would look nearer than the level, not farther. */
    public static final float MAX_FACTOR = 1f;

    private float factorX;
    private float factorY;
    private float referenceX;
    private float referenceY;
    private final Vector3 base = new Vector3();

    /** A layer that does not move (both factors 0), referenced at the origin. */
    public ParallaxLayerComponent() {
        this(0f, 0f, 0f, 0f);
    }

    /**
     * @param factorX    share of the camera's horizontal travel the layer follows, 0 to {@value #MAX_FACTOR}
     * @param factorY    share of the camera's vertical travel the layer follows, 0 to {@value #MAX_FACTOR}
     * @param referenceX camera x at which the layer is where it was placed
     * @param referenceY camera y at which the layer is where it was placed
     */
    public ParallaxLayerComponent(float factorX, float factorY, float referenceX, float referenceY) {
        setFactors(factorX, factorY);
        setReference(referenceX, referenceY);
    }

    public float getFactorX() {
        return factorX;
    }

    public float getFactorY() {
        return factorY;
    }

    /**
     * @throws IllegalArgumentException when a factor is outside 0 to {@value #MAX_FACTOR}, or not a number
     */
    public void setFactors(float factorX, float factorY) {
        this.factorX = checkFactor("factorX", factorX);
        this.factorY = checkFactor("factorY", factorY);
    }

    public float getReferenceX() {
        return referenceX;
    }

    public float getReferenceY() {
        return referenceY;
    }

    /**
     * @throws IllegalArgumentException when a coordinate is not a finite number
     */
    public void setReference(float referenceX, float referenceY) {
        if (!Float.isFinite(referenceX) || !Float.isFinite(referenceY)) {
            throw new IllegalArgumentException("A parallax reference must be finite: " + referenceX + ", " + referenceY);
        }
        this.referenceX = referenceX;
        this.referenceY = referenceY;
    }

    private static float checkFactor(String name, float value) {
        if (!(value >= 0f && value <= MAX_FACTOR)) {
            throw new IllegalArgumentException(name + " must be 0 to " + MAX_FACTOR + ": " + value);
        }
        return value;
    }

    @Override
    public void onStart() {
        super.onStart();
        base.set(getEntity().getTransform().getLocalPosition());
    }

    @Override
    public void onUpdate(float deltaTime) {
        if (!isStarted()) {
            onStart();
        }
        Entity camera = findCamera(getEntity().getScene());
        if (camera == null) {
            return;
        }
        Vector3 view = camera.getTransform().getWorldPosition();
        getEntity().getTransform().setLocalPosition(base.x + (view.x - referenceX) * factorX, base.y + (view.y - referenceY) * factorY,
            base.z);
    }

    /** The first enabled camera of {@code scene} in the scene's order, or null when there is none (or no scene). */
    static Entity findCamera(Scene scene) {
        if (scene == null) {
            return null;
        }
        for (Entity entity : scene.getAllEntities()) {
            CameraComponent camera = entity.getComponent(CameraComponent.class);
            if (camera != null && camera.isEnabled() && entity.isActiveInHierarchy()) {
                return entity;
            }
        }
        return null;
    }
}
