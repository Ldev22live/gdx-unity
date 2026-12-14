package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Animation;
import com.badlogic.gdx.graphics.g3d.utils.BaseAnimationController;

/**
 * Puts a model instance into the pose of one of its clips at an exact time. Unlike LibGDX's
 * {@code AnimationController} it keeps no clock of its own: the time comes from the scene (a
 * {@code ModelComponent} during play, the Timeline while previewing), so the same time always gives the same pose.
 */
public final class ModelPoser extends BaseAnimationController {
    private Animation applied;
    /** The second clip of the last blended pose, or null when the last pose was one clip. */
    private Animation appliedFrom;

    public ModelPoser(ModelInstance target) {
        super(target);
    }

    /**
     * Poses the instance at {@code time} seconds into the clip named {@code animation}; null or an unknown name
     * returns it to its rest pose.
     *
     * @return true if a clip was applied
     */
    public boolean pose(String animation, float time) {
        return pose(null, 0f, animation, time, 1f);
    }

    /**
     * Poses the instance as a blend (TD-121): {@code weight} of the clip {@code animation} at {@code time}, the rest of the clip
     * {@code fromAnimation} at {@code fromTime}. A weight of 1, or a from-clip that is null or unknown, is the one clip alone, as
     * {@link #pose(String, float)}.
     *
     * @return true if a clip was applied
     */
    public boolean pose(String fromAnimation, float fromTime, String animation, float time, float weight) {
        Animation next = animation == null ? null : target.getAnimation(animation);
        Animation from = fromAnimation == null || weight >= 1f ? null : target.getAnimation(fromAnimation);
        if (from == next) {
            from = null;
        }
        boolean changed = false;
        // Restores the rest pose of the nodes a clip of the last pose moved, when that clip is no longer part of the pose
        for (Animation old : new Animation[] {applied, appliedFrom}) {
            if (old != null && old != next && old != from) {
                removeAnimation(old);
                changed = true;
            }
        }
        if (changed) {
            target.calculateTransforms();
        }
        applied = next;
        appliedFrom = from;
        if (next == null) {
            return false;
        }
        float at = Math.max(0f, Math.min(next.duration, time));
        if (from == null) {
            applyAnimation(next, at);
        } else {
            applyAnimations(from, Math.max(0f, Math.min(from.duration, fromTime)), next, at, Math.max(0f, weight));
        }
        return true;
    }

    /** Name of the clip currently applied, or null in the rest pose. */
    public String getAppliedAnimation() {
        return applied == null ? null : applied.id;
    }
}
