package io.github.ldev22live.gdxunity.engine.render.character;

import io.github.ldev22live.gdxunity.engine.render.character.CharacterAnimationStateMachine.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The character animation states (TD-121): every transition the component relies on, without a model or physics. */
class CharacterAnimationStateMachineTest {
    private static final float FRAME = 1f / 60f;
    private static final float RUN_FROM = 260f;

    private final CharacterAnimationStateMachine machine = new CharacterAnimationStateMachine(RUN_FROM, true);

    private State ground(float speed) {
        return machine.update(FRAME, true, speed, 0f, false);
    }

    private State air(float upward, boolean clipDone) {
        return machine.update(FRAME, false, 0f, upward, clipDone);
    }

    @Test
    void shouldStandWalkAndRunByGroundSpeed() {
        assertEquals(State.IDLE, ground(0f));
        assertEquals(State.IDLE, ground(CharacterAnimationStateMachine.MOVING_SPEED - 1f), "a contact correction is not walking");
        assertEquals(State.WALK, ground(160f));
        assertEquals(State.RUN, ground(400f));
        assertEquals(State.IDLE, ground(0f));
    }

    @Test
    void shouldNotFlickerBetweenWalkAndRunNearTheThreshold() {
        assertEquals(State.WALK, ground(RUN_FROM));
        assertEquals(State.WALK, ground(RUN_FROM * 1.05f), "just above the threshold stays a walk");
        assertEquals(State.RUN, ground(RUN_FROM * 1.1f));
        assertEquals(State.RUN, ground(RUN_FROM * 0.95f), "just below the threshold stays a run");
        assertEquals(State.WALK, ground(RUN_FROM * 0.9f));
    }

    @Test
    void shouldJumpThenFallThenLandWhenTheGroundIsLeftUpward() {
        ground(400f);
        assertEquals(State.JUMP, air(600f, false));
        assertEquals(State.JUMP, air(300f, false), "rising: still the jump");
        assertEquals(State.FALL, air(-50f, false), "coming down: falling");
        for (int i = 0; i < 20; i++) {
            air(-400f, false);
        }
        assertEquals(State.LAND, ground(0f), "touching down after a real fall");
        assertEquals(State.LAND, ground(0f));
        assertEquals(State.IDLE, machine.update(FRAME, true, 0f, 0f, true), "the land clip ended");
    }

    @Test
    void shouldFallWhenTheJumpClipEndsWhileStillRising() {
        ground(0f);
        air(600f, false);
        assertEquals(State.FALL, air(200f, true));
    }

    @Test
    void shouldCutALandingShortWhenTheCharacterRunsOn() {
        ground(0f);
        air(600f, false);
        for (int i = 0; i < 30; i++) {
            air(-300f, false);
        }
        assertEquals(State.LAND, ground(400f));
        for (int i = 0; i < 10; i++) {
            ground(400f);
        }
        assertEquals(State.RUN, ground(400f), "after the shortest landing, running takes over");
    }

    @Test
    void shouldSkipLandWhenTheModelHasNoLandClip() {
        CharacterAnimationStateMachine noLand = new CharacterAnimationStateMachine(RUN_FROM, false);
        noLand.update(FRAME, true, 0f, 0f, false);
        noLand.update(FRAME, false, 0f, 600f, false);
        for (int i = 0; i < 30; i++) {
            noLand.update(FRAME, false, 0f, -300f, false);
        }
        assertEquals(State.IDLE, noLand.update(FRAME, true, 0f, 0f, false));
    }

    @Test
    void shouldNotFallOnAShortBumpButFallOffAnEdge() {
        ground(160f);
        assertEquals(State.WALK, air(0f, false), "a frame off the ground over a bump keeps walking");
        assertEquals(State.WALK, ground(160f));
        State state = State.WALK;
        for (int i = 0; i < 15; i++) {
            state = air(-100f, false);
        }
        assertEquals(State.FALL, state, "off an edge for longer: falling");
        assertEquals(State.IDLE, ground(0f), "a short drop lands without the land clip");
    }

    @Test
    void shouldPlayAnAttackToItsEndOnlyOnTheGround() {
        ground(0f);
        machine.requestAttack();
        assertEquals(State.ATTACK, ground(0f));
        assertEquals(State.ATTACK, ground(400f), "an attack is not cut by moving");
        assertEquals(State.RUN, machine.update(FRAME, true, 400f, 0f, true), "it ends with its clip");
        air(600f, false);
        machine.requestAttack();
        assertEquals(State.JUMP, air(500f, false), "no attack in the air");
    }

    @Test
    void shouldStayDeadUntilRevived() {
        ground(400f);
        machine.die();
        assertTrue(machine.isDead());
        assertEquals(State.DEATH, ground(400f));
        assertEquals(State.DEATH, air(600f, false));
        machine.requestAttack();
        assertEquals(State.DEATH, ground(0f), "the dead do not attack");
        machine.revive();
        assertFalse(machine.isDead());
        assertEquals(State.IDLE, ground(0f));
    }

    @Test
    void shouldRefuseARunThresholdAtOrBelowStanding() {
        assertThrows(IllegalArgumentException.class, () -> new CharacterAnimationStateMachine(CharacterAnimationStateMachine.MOVING_SPEED, true));
        assertThrows(IllegalArgumentException.class, () -> new CharacterAnimationStateMachine(Float.NaN, true));
    }
}
