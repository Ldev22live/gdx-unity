package io.github.ldev22live.gdxunity.engine.render;

import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.model.Animation;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.model.NodeAnimation;
import com.badlogic.gdx.graphics.g3d.model.NodeKeyframe;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@link ModelPoser} (TD-121): one clip, a blend of two, and the rest pose again; a model with one bone, made in code (no GL). */
class ModelPoserTest {
    private static final String BONE = "bone";

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    /** A model whose bone stands at x 0, with clip "Left" holding it at x -10 and clip "Right" at x +10. */
    private static ModelInstance twoClipModel() {
        Model model = new Model();
        Node bone = new Node();
        bone.id = BONE;
        model.nodes.add(bone);
        model.animations.add(holding(bone, "Left", -10f));
        model.animations.add(holding(bone, "Right", 10f));
        return new ModelInstance(model);
    }

    private static Animation holding(Node bone, String id, float x) {
        Animation animation = new Animation();
        animation.id = id;
        animation.duration = 1f;
        NodeAnimation track = new NodeAnimation();
        track.node = bone;
        track.translation = new Array<>();
        track.translation.add(new NodeKeyframe<>(0f, new Vector3(x, 0f, 0f)));
        track.translation.add(new NodeKeyframe<>(1f, new Vector3(x, 0f, 0f)));
        animation.nodeAnimations.add(track);
        return animation;
    }

    /** The pose the poser wrote: libGDX animation sets a node's local transform, not its rest translation. */
    private static float boneX(ModelInstance instance) {
        return instance.getNode(BONE).localTransform.getTranslation(new Vector3()).x;
    }

    @Test
    void shouldPoseOneClipBlendTwoByWeightAndReturnToTheRestPose() {
        ModelInstance instance = twoClipModel();
        ModelPoser poser = new ModelPoser(instance);

        assertTrue(poser.pose("Left", 0.5f));
        assertEquals(-10f, boneX(instance), 1e-4f);

        assertTrue(poser.pose("Left", 0.5f, "Right", 0.5f, 0.25f));
        assertEquals(-5f, boneX(instance), 1e-4f, "a quarter of Right, three quarters of Left");
        poser.pose("Left", 0.5f, "Right", 0.5f, 0.75f);
        assertEquals(5f, boneX(instance), 1e-4f);

        poser.pose("Left", 0.5f, "Right", 0.5f, 1f);
        assertEquals(10f, boneX(instance), 1e-4f, "a finished fade is the new clip alone");
        assertEquals("Right", poser.getAppliedAnimation());

        assertFalse(poser.pose(null, 0f));
        assertEquals(0f, boneX(instance), 1e-4f, "back in the rest pose");
    }

    @Test
    void shouldTreatAnUnknownFromClipAsTheNewClipAlone() {
        ModelInstance instance = twoClipModel();
        ModelPoser poser = new ModelPoser(instance);

        assertTrue(poser.pose("Missing", 0f, "Right", 0.5f, 0.3f));
        assertEquals(10f, boneX(instance), 1e-4f);
    }
}
