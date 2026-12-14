package io.github.ldev22live.gdxunity.engine.render.character;

import java.util.Objects;

/**
 * Which animation state a character is in (TD-121), worked out each frame from how it moves: on the ground or not, its speed across
 * the ground and its upward speed, and whether the one-shot clip it plays has finished. Pure and headless, so every transition can be
 * tested without a model or physics; {@link io.github.ldev22live.gdxunity.engine.render.components.CharacterAnimationComponent}
 * feeds it and plays the clips.
 *
 * <p>Rules: Death is final until {@link #revive()}. An attack plays to its end on the ground. Leaving the ground upward is a Jump,
 * which turns into a Fall when the clip ends or the character starts to come down; walking off an edge is a Fall once the character
 * has been in the air for {@link #EDGE_GRACE_SECONDS} (short hops over bumps do not flicker). Touching down after
 * {@link #LAND_AFTER_AIR_SECONDS} in the air is a Land, which ends with its clip or once the character moves on. On the ground it is
 * Idle, Walk or Run by speed, with a margin around the run threshold so speed near it does not flicker.
 */
public final class CharacterAnimationStateMachine {
    /** Ground speed below this is standing (contact corrections and slopes give small speeds), scene units per second. */
    public static final float MOVING_SPEED = 10f;
    /** Upward speed above this when the ground is left counts as a jump, scene units per second. */
    public static final float JUMP_RISE_SPEED = 100f;
    /** How long the character may be off the ground without a jump before it falls (steps, bumps). */
    public static final float EDGE_GRACE_SECONDS = 0.15f;
    /** How long in the air before touching down plays Land; shorter hops go straight back to moving. */
    public static final float LAND_AFTER_AIR_SECONDS = 0.3f;
    /** A Land is cut short when the character moves on after this long. */
    public static final float LAND_MIN_SECONDS = 0.1f;
    /** The run threshold's margin: Run starts above it times (1 + this) and ends below it times (1 - this). */
    public static final float RUN_MARGIN = 0.08f;

    /** The states, in the order the Inspector lists them. */
    public enum State {
        IDLE("Idle"), WALK("Walk"), RUN("Run"), JUMP("Jump"), FALL("Fall"), LAND("Land"), ATTACK("Attack"), DEATH("Death");

        private final String label;

        State(String label) {
            this.label = label;
        }

        /** The state's name as shown, and the clip name looked for first. */
        public String label() {
            return label;
        }

        /** Whether the state's clip plays once (Jump, Land, Attack, Death) rather than looping. */
        public boolean playsOnce() {
            return this == JUMP || this == LAND || this == ATTACK || this == DEATH;
        }
    }

    private final float runFrom;
    private final boolean hasLand;
    private State state = State.IDLE;
    private float airTime;
    private float stateTime;
    private boolean attackRequested;
    private boolean dead;

    /**
     * @param runFrom ground speed from which the character runs, scene units per second
     * @param hasLand whether the character has a landing clip; without one, touching down goes straight to Idle, Walk or Run
     * @throws IllegalArgumentException when {@code runFrom} is not above {@link #MOVING_SPEED}
     */
    public CharacterAnimationStateMachine(float runFrom, boolean hasLand) {
        if (!(runFrom > MOVING_SPEED) || !Float.isFinite(runFrom)) {
            throw new IllegalArgumentException("runFrom must be above " + MOVING_SPEED + ", got: " + runFrom);
        }
        this.runFrom = runFrom;
        this.hasLand = hasLand;
    }

    /**
     * Moves the state on by one frame.
     *
     * @param deltaTime       seconds since the last frame
     * @param grounded        whether the character stands on something
     * @param groundSpeed     speed across the ground, scene units per second
     * @param upwardSpeed     vertical speed, positive up
     * @param oneShotFinished whether the clip of a one-shot state (Jump, Land, Attack) has played to its end
     * @return the state for this frame
     */
    public State update(float deltaTime, boolean grounded, float groundSpeed, float upwardSpeed, boolean oneShotFinished) {
        State previous = state;
        state = next(deltaTime, grounded, groundSpeed, upwardSpeed, oneShotFinished);
        stateTime = state == previous ? stateTime + deltaTime : 0f;
        return state;
    }

    private State next(float deltaTime, boolean grounded, float groundSpeed, float upwardSpeed, boolean oneShotFinished) {
        if (dead) {
            return State.DEATH;
        }
        if (state == State.ATTACK && !oneShotFinished) {
            if (!grounded) {
                airTime += deltaTime;
            }
            return State.ATTACK;
        }
        if (attackRequested && grounded) {
            attackRequested = false;
            return State.ATTACK;
        }
        attackRequested = false;
        if (!grounded) {
            airTime += deltaTime;
            if (state == State.JUMP) {
                return oneShotFinished || upwardSpeed <= 0f ? State.FALL : State.JUMP;
            }
            if (state == State.FALL) {
                return State.FALL;
            }
            if (upwardSpeed > JUMP_RISE_SPEED) {
                return State.JUMP;
            }
            return airTime > EDGE_GRACE_SECONDS ? State.FALL : state;
        }
        boolean wasAirborne = state == State.JUMP || state == State.FALL;
        float air = airTime;
        airTime = 0f;
        if (wasAirborne && hasLand && air > LAND_AFTER_AIR_SECONDS) {
            return State.LAND;
        }
        if (state == State.LAND && !oneShotFinished && !(groundSpeed > MOVING_SPEED && stateTime >= LAND_MIN_SECONDS)) {
            return State.LAND;
        }
        return locomotion(groundSpeed);
    }

    private State locomotion(float groundSpeed) {
        if (groundSpeed < MOVING_SPEED) {
            return State.IDLE;
        }
        float threshold = state == State.RUN ? runFrom * (1f - RUN_MARGIN) : runFrom * (1f + RUN_MARGIN);
        return groundSpeed >= threshold ? State.RUN : State.WALK;
    }

    /** Asks for an attack: it starts on the next frame the character is on the ground and not already attacking. */
    public void requestAttack() {
        if (!dead && state != State.ATTACK) {
            attackRequested = true;
        }
    }

    /** The character dies: Death from the next frame until {@link #revive()}. */
    public void die() {
        dead = true;
    }

    /** Back to life, standing: after a respawn. */
    public void revive() {
        dead = false;
        attackRequested = false;
        airTime = 0f;
        state = State.IDLE;
        stateTime = 0f;
    }

    public boolean isDead() {
        return dead;
    }

    public State getState() {
        return state;
    }

    /** Seconds in the current state. */
    public float getStateTime() {
        return stateTime;
    }

    @Override
    public String toString() {
        return "CharacterAnimationStateMachine[" + Objects.toString(state) + (dead ? ", dead" : "") + "]";
    }
}
