package io.github.ldev22live.gdxunity.engine.render.play;

import io.github.ldev22live.gdxunity.engine.render.components.SpriteAnimatorComponent;
import io.github.ldev22live.gdxunity.engine.sprite.SpriteTag;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.Body;
import io.github.ldev22live.gdxunity.engine.scene.BaseComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics.PhysicsSystem2D;
import io.github.ldev22live.gdxunity.engine.scene.play.GameGenres;
import io.github.ldev22live.gdxunity.engine.scene.play.GameTestProfile;
import io.github.ldev22live.gdxunity.engine.scene.play.InputAction;
import io.github.ldev22live.gdxunity.engine.scene.play.InputMapping;
import io.github.ldev22live.gdxunity.engine.scene.play.InputSource;
import io.github.ldev22live.gdxunity.engine.scene.play.RuntimeOnlyComponent;

import java.util.Objects;

/**
 * The Platformer + 2D movement a genre profile puts on the player of the Play copy (TD-105): left and right set the horizontal
 * velocity of the player's dynamic Rigid Body 2D, and the jump key sets its upward velocity when {@link PhysicsSystem2D#isGrounded}
 * finds ground under it. Box2D's gravity and the level's 2D colliders do the rest; the vertical velocity is otherwise left alone, so
 * the player falls and lands as a body does. The jump is snappy rather than floaty: while rising with the key held the body's gravity
 * is {@link GameGenres#PLATFORMER_2D_RISE_GRAVITY_SCALE} times its own, otherwise (falling, or the key let go early, which makes a
 * shorter hop) {@link GameGenres#PLATFORMER_2D_FALL_GRAVITY_SCALE} times. The runtime body's rotation is fixed, so the player stays
 * upright. Never saved.
 *
 * <p>When the player draws with a {@link SpriteAnimatorComponent} whose sprite has the tags (TD-119), the mover also plays
 * {@value #TAG_JUMP} in the air, {@value #TAG_RUN} (or {@value #TAG_WALK}) while running and {@value #TAG_IDLE} standing, and
 * mirrors the sprite to face the way the player last ran. Tags the sprite lacks are skipped, so any sprite still runs.
 */
public class Run2DMover extends BaseComponent implements RuntimeOnlyComponent {
    /** Sprite tag played while standing on the ground. */
    public static final String TAG_IDLE = "idle";
    /** Sprite tag played while running on the ground. */
    public static final String TAG_RUN = "run";
    /** Sprite tag played while running when the sprite has no {@value #TAG_RUN} tag. */
    public static final String TAG_WALK = "walk";
    /** Sprite tag played in the air. */
    public static final String TAG_JUMP = "jump";

    private final GameTestProfile.MovementSetup movement;
    private final InputMapping keys;
    private final InputSource input;
    private final Vector2 velocity = new Vector2();
    private boolean upright;
    /** The body's own gravity scale when Play began; the jump's rise and fall scales multiply it. */
    private float authoredGravityScale = 1f;
    private boolean jumpHeld;
    private int jumps;

    public Run2DMover(GameTestProfile.MovementSetup movement, InputMapping keys, InputSource input) {
        this.movement = Objects.requireNonNull(movement, "movement cannot be null");
        this.keys = Objects.requireNonNull(keys, "keys cannot be null");
        this.input = Objects.requireNonNull(input, "input cannot be null");
        if (movement.kind() != GameTestProfile.MovementSetup.Kind.RUN_2D) {
            throw new IllegalArgumentException("A Run2DMover runs RUN_2D movement, not " + movement.kind());
        }
    }

    /**
     * @throws IllegalStateException when the scene has no 2D physics, or the player has no 2D body
     */
    @Override
    public void onUpdate(float deltaTime) {
        PhysicsSystem2D physics = getEntity().getScene() != null ? getEntity().getScene().getPhysics2D() : null;
        if (physics == null || physics.getBody(getEntity()) == null) {
            throw new IllegalStateException("'" + getEntity().getName() + "' runs with the Platformer + 2D profile, which needs 2D "
                + "physics: give it a Rigid Body 2D and a 2D collider");
        }
        Body body = physics.getBody(getEntity());
        if (!upright) {
            body.setFixedRotation(true);
            authoredGravityScale = body.getGravityScale();
            upright = true;
        }
        float direction = (keys.isActive(InputAction.MOVE_RIGHT, input) ? 1f : 0f) - (keys.isActive(InputAction.MOVE_LEFT, input) ? 1f : 0f);
        physics.getLinearVelocity(getEntity(), velocity);
        float vertical = velocity.y;
        boolean jumpPressed = keys.isActive(InputAction.JUMP, input);
        // One jump per press: holding the key does not jump again on landing
        if (jumpPressed && !jumpHeld && physics.isGrounded(getEntity())) {
            vertical = movement.jumpSpeed();
            jumps++;
        }
        jumpHeld = jumpPressed;
        // A snappy jump: strong gravity on the way up while the key is held, stronger on the way down or once it is let go
        boolean risingHeld = vertical > 0f && jumpPressed;
        body.setGravityScale(authoredGravityScale * (risingHeld ? GameGenres.PLATFORMER_2D_RISE_GRAVITY_SCALE
            : GameGenres.PLATFORMER_2D_FALL_GRAVITY_SCALE));
        physics.setLinearVelocity(getEntity(), direction * movement.speed(), vertical);
        animate(direction, physics.isGrounded(getEntity()) && vertical <= 0f);
    }

    /** Plays the sprite tag that fits what the player does, and faces the sprite the way it runs. */
    private void animate(float direction, boolean grounded) {
        SpriteAnimatorComponent sprite = getEntity().getComponent(SpriteAnimatorComponent.class);
        if (sprite == null || sprite.getDocument() == null) {
            return;
        }
        if (direction != 0f) {
            sprite.setFlipX(direction < 0f);
        }
        String wanted;
        if (!grounded) {
            wanted = TAG_JUMP;
        } else if (direction != 0f) {
            wanted = hasTag(sprite, TAG_RUN) ? TAG_RUN : TAG_WALK;
        } else {
            wanted = TAG_IDLE;
        }
        if (hasTag(sprite, wanted) && !wanted.equals(sprite.getCurrentTag())) {
            sprite.play(wanted);
        }
    }

    private static boolean hasTag(SpriteAnimatorComponent sprite, String name) {
        for (SpriteTag tag : sprite.getDocument().getTags()) {
            if (tag.name().equals(name)) {
                return true;
            }
        }
        return false;
    }

    /** How many jumps started since Play began. */
    public int getJumps() {
        return jumps;
    }
}
