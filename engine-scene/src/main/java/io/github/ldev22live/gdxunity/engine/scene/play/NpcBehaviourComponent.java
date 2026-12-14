package io.github.ldev22live.gdxunity.engine.scene.play;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import io.github.ldev22live.gdxunity.engine.scene.BaseComponent;
import io.github.ldev22live.gdxunity.engine.scene.Entity;
import io.github.ldev22live.gdxunity.engine.scene.Scene;
import io.github.ldev22live.gdxunity.engine.scene.Transform;
import io.github.ldev22live.gdxunity.engine.scene.navigation.NavAgent3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.navigation.NavigationSystem3D;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.CharacterController3DComponent;
import io.github.ldev22live.gdxunity.engine.scene.physics3d.PhysicsSystem3D;

import java.util.Locale;
import java.util.Objects;
import java.util.Random;

/**
 * A placeable non-player character's behaviour (TD-117), shown in the editor as <b>NPC Behaviour</b>: one of a small fixed set of
 * behaviours that needs no script or graph. While playing it decides where its entity goes; it never runs code.
 *
 * <ul>
 *   <li>{@link Behaviour#IDLE}: stands where it was placed.</li>
 *   <li>{@link Behaviour#WANDER}: walks to a random point within {@link #getRange()} of where it started, waits {@link #getPause()}
 *       seconds, and again.</li>
 *   <li>{@link Behaviour#PATROL}: walks between where it started and that point moved by the patrol offset, waiting at each end.</li>
 *   <li>{@link Behaviour#FOLLOW_PLAYER}: walks to the player while the player is within range, and stops a little way short of it.</li>
 *   <li>{@link Behaviour#CHASE_PLAYER}: runs at the player once the player comes within range, all the way, and goes back to where it
 *       started when the player gets away. What a touch does is up to the scene's rules (TD-109): give the NPC a trigger collider and
 *       a rule "the player enters it: end the scenario". There is no health or damage.</li>
 * </ul>
 * It belongs on an entity at the top of the scene's hierarchy (a placed prefab's root), whose position is its place in the world.
 * Walking: with a {@link NavAgent3DComponent} on the same entity and navigation under it ({@code NavMeshBoundsComponent}), the agent
 * walks the way around obstacles at this component's speed (TD-092). Otherwise the entity heads straight for its goal: through 3D
 * physics when it has a {@link CharacterController3DComponent} (TD-049), else by moving its transform. Facing: it turns (yaw only)
 * so its +Z axis points where it walks. The player is the first active entity with an enabled {@link PlayerComponent}. Nothing
 * about a walk is saved: the scene file holds only the settings, and wandering is the same every Play (its random choices are
 * seeded by the entity's id).
 */
public class NpcBehaviourComponent extends BaseComponent {
    /** What an NPC does while playing. */
    public enum Behaviour {
        IDLE("Idle"), WANDER("Wander"), PATROL("Patrol"), FOLLOW_PLAYER("Follow player"), CHASE_PLAYER("Chase player");

        private final String label;

        Behaviour(String label) {
            this.label = label;
        }

        /** The name the editor shows. */
        public String getLabel() {
            return label;
        }

        /** The behaviour named {@code name} (its constant name, any case), for files. */
        public static Behaviour parse(String name) {
            Objects.requireNonNull(name, "name cannot be null");
            try {
                return valueOf(name.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Unknown NPC behaviour: " + name, e);
            }
        }
    }

    /** Default walking speed: 2 m/s, slower than the player. */
    public static final float DEFAULT_SPEED = 200f;
    /** Default range: wander radius and how near the player must come, 6 m. */
    public static final float DEFAULT_RANGE = 600f;
    /** Default patrol offset along X: 6 m. */
    public static final float DEFAULT_PATROL_OFFSET_X = 600f;
    /** Default wait at a wander point or a patrol end, in seconds. */
    public static final float DEFAULT_PAUSE = 2f;
    /** Fastest an NPC may walk, in world units per second; the same limit as a Nav Agent. */
    public static final float MAX_SPEED = NavAgent3DComponent.MAX_SPEED;
    /** Widest range, in world units (1 km). */
    public static final float MAX_RANGE = 100000f;
    /** Longest wait, in seconds. */
    public static final float MAX_PAUSE = 600f;
    /** How far short of the player a following NPC stops, in world units. */
    public static final float FOLLOW_STOP_DISTANCE = 150f;
    /** A chaser gives up when the player is this many times its range away. */
    public static final float CHASE_GIVE_UP_FACTOR = 1.5f;
    /** Distance from a goal that counts as there, in world units. */
    static final float ARRIVE_DISTANCE = 20f;
    /** How often a moving goal (the player) is looked up again for the Nav Agent, in seconds. */
    static final float REPATH_SECONDS = 0.5f;

    private Behaviour behaviour = Behaviour.IDLE;
    private float speed = DEFAULT_SPEED;
    private float range = DEFAULT_RANGE;
    private float patrolOffsetX = DEFAULT_PATROL_OFFSET_X;
    private float patrolOffsetZ;
    private float pause = DEFAULT_PAUSE;

    // What a walk is doing; never saved
    private boolean started;
    private final Vector3 home = new Vector3();
    private final Vector3 goal = new Vector3();
    private boolean hasGoal;
    private boolean toFarEnd;
    private boolean chasing;
    private float waitLeft;
    private float repathLeft;
    private boolean agentWalking;
    private Random random;
    private final Vector3 position = new Vector3();
    private final Vector3 target = new Vector3();
    private final Vector3 velocity = new Vector3();

    public Behaviour getBehaviour() {
        return behaviour;
    }

    public void setBehaviour(Behaviour behaviour) {
        this.behaviour = Objects.requireNonNull(behaviour, "behaviour cannot be null");
    }

    /** Walking speed in world units per second. */
    public float getSpeed() {
        return speed;
    }

    public void setSpeed(float speed) {
        if (!(speed > 0f && speed <= MAX_SPEED)) {
            throw new IllegalArgumentException("Speed must be above 0 and at most " + MAX_SPEED + ": " + speed);
        }
        this.speed = speed;
    }

    /** Wander radius, and how near the player must come to be followed or chased, in world units. */
    public float getRange() {
        return range;
    }

    public void setRange(float range) {
        if (!(range > 0f && range <= MAX_RANGE)) {
            throw new IllegalArgumentException("Range must be above 0 and at most " + MAX_RANGE + ": " + range);
        }
        this.range = range;
    }

    /** Where a patrol's far end is along X, relative to where the NPC starts, in world units. */
    public float getPatrolOffsetX() {
        return patrolOffsetX;
    }

    public void setPatrolOffsetX(float offset) {
        this.patrolOffsetX = finiteOffset(offset);
    }

    /** Where a patrol's far end is along Z, relative to where the NPC starts, in world units. */
    public float getPatrolOffsetZ() {
        return patrolOffsetZ;
    }

    public void setPatrolOffsetZ(float offset) {
        this.patrolOffsetZ = finiteOffset(offset);
    }

    /** How long a wanderer or a patroller waits at each point, in seconds. */
    public float getPause() {
        return pause;
    }

    public void setPause(float pause) {
        if (!(pause >= 0f && pause <= MAX_PAUSE)) {
            throw new IllegalArgumentException("Pause must be from 0 to " + MAX_PAUSE + " seconds: " + pause);
        }
        this.pause = pause;
    }

    private static float finiteOffset(float offset) {
        if (!Float.isFinite(offset) || Math.abs(offset) > MAX_RANGE) {
            throw new IllegalArgumentException("Patrol offset must be a number within " + MAX_RANGE + ": " + offset);
        }
        return offset;
    }

    /** A new component with the same settings, enabled like this one; the walk in progress is not copied. */
    public NpcBehaviourComponent copy() {
        NpcBehaviourComponent copy = new NpcBehaviourComponent();
        copy.set(this);
        return copy;
    }

    /** Takes every setting of {@code other}; enabled state included. */
    public void set(NpcBehaviourComponent other) {
        Objects.requireNonNull(other, "other cannot be null");
        behaviour = other.behaviour;
        speed = other.speed;
        range = other.range;
        patrolOffsetX = other.patrolOffsetX;
        patrolOffsetZ = other.patrolOffsetZ;
        pause = other.pause;
        setEnabled(other.isEnabled());
    }

    /** Whether the NPC is walking toward a goal this frame (for tests and the status of a running game). */
    public boolean isWalking() {
        return hasGoal;
    }

    /** Whether a chaser is after the player. */
    public boolean isChasing() {
        return chasing;
    }

    @Override
    public void onUpdate(float deltaTime) {
        Entity entity = getEntity();
        if (entity == null || entity.getScene() == null || !(deltaTime > 0f)) {
            return;
        }
        Transform transform = entity.getTransform();
        transform.getWorldPosition(position);
        if (!started) {
            started = true;
            home.set(position);
            random = new Random(entity.getId().getMostSignificantBits() ^ entity.getId().getLeastSignificantBits());
            waitLeft = 0f;
        }
        boolean moved = decide(entity.getScene(), deltaTime);
        steer(entity, transform, deltaTime, moved);
    }

    /**
     * Sets {@link #goal} (and {@link #hasGoal}) for this frame.
     *
     * @return whether the goal moved since the last frame by more than counts as the same place
     */
    private boolean decide(Scene scene, float deltaTime) {
        Vector3 before = target.set(goal);
        boolean hadGoal = hasGoal;
        switch (behaviour) {
            case IDLE -> hasGoal = false;
            case WANDER -> {
                if (nextWaypointDue(deltaTime)) {
                    float angle = random.nextFloat() * MathUtils.PI2;
                    float distance = (float) Math.sqrt(random.nextFloat()) * range;
                    goal.set(home.x + MathUtils.cos(angle) * distance, home.y, home.z + MathUtils.sin(angle) * distance);
                    hasGoal = true;
                }
            }
            case PATROL -> {
                if (nextWaypointDue(deltaTime)) {
                    toFarEnd = !toFarEnd;
                    goal.set(home).add(toFarEnd ? patrolOffsetX : 0f, 0f, toFarEnd ? patrolOffsetZ : 0f);
                    hasGoal = true;
                }
            }
            case FOLLOW_PLAYER -> {
                Entity player = player(scene);
                hasGoal = false;
                if (player != null) {
                    player.getTransform().getWorldPosition(goal);
                    float distance = horizontalDistance(position, goal);
                    hasGoal = distance <= range && distance > FOLLOW_STOP_DISTANCE;
                }
            }
            case CHASE_PLAYER -> {
                Entity player = player(scene);
                float distance = Float.POSITIVE_INFINITY;
                if (player != null) {
                    player.getTransform().getWorldPosition(goal);
                    distance = horizontalDistance(position, goal);
                }
                chasing = chasing ? distance <= range * CHASE_GIVE_UP_FACTOR : distance <= range;
                if (!chasing) {
                    goal.set(home);
                }
                hasGoal = chasing || horizontalDistance(position, home) > ARRIVE_DISTANCE;
            }
        }
        return hasGoal && (!hadGoal || horizontalDistance(before, goal) > ARRIVE_DISTANCE);
    }

    /** Wander and patrol: arriving starts the wait; true when the wait is over and the caller should set the next point. */
    private boolean nextWaypointDue(float deltaTime) {
        if (hasGoal && horizontalDistance(position, goal) <= ARRIVE_DISTANCE) {
            hasGoal = false;
            waitLeft = pause;
        }
        if (hasGoal) {
            return false;
        }
        waitLeft -= deltaTime;
        return waitLeft <= 0f;
    }

    private void steer(Entity entity, Transform transform, float deltaTime, boolean goalMoved) {
        NavAgent3DComponent agent = entity.getComponent(NavAgent3DComponent.class);
        boolean navigation = agent != null && agent.isEnabled()
            && NavigationSystem3D.of(entity.getScene()).gridAt(position.x, position.z) != null;
        if (!hasGoal) {
            if (agentWalking && agent != null) {
                agent.stop();
            }
            agentWalking = false;
            halt(entity);
            return;
        }
        if (navigation) {
            // The agent walks the way around obstacles; look the goal up again when it moved, or now and then for a moving player
            repathLeft -= deltaTime;
            if (goalMoved || !agentWalking || repathLeft <= 0f) {
                agent.setSpeed(speed);
                agent.setStoppingDistance(ARRIVE_DISTANCE);
                agentWalking = agent.moveTo(goal);
                repathLeft = REPATH_SECONDS;
            }
            if (agentWalking) {
                return;
            }
        }
        agentWalking = false;
        float distance = horizontalDistance(position, goal);
        if (distance <= 0f) {
            return;
        }
        float dx = (goal.x - position.x) / distance;
        float dz = (goal.z - position.z) / distance;
        transform.setLocalEulerAngles((float) Math.toDegrees(Math.atan2(dx, dz)), 0f, 0f);
        PhysicsSystem3D physics = character(entity);
        if (physics != null) {
            physics.moveCharacter(entity, velocity.set(dx * speed, 0f, dz * speed));
            return;
        }
        float step = Math.min(speed * deltaTime, distance);
        Vector3 local = transform.getLocalPosition();
        transform.setLocalPosition(local.x + dx * step, local.y, local.z + dz * step);
    }

    private void halt(Entity entity) {
        PhysicsSystem3D physics = character(entity);
        if (physics != null) {
            physics.moveCharacter(entity, velocity.setZero());
        }
    }

    /** The player: the first active entity with an enabled Player component, or null. */
    private static Entity player(Scene scene) {
        for (Entity entity : scene.getAllEntities()) {
            PlayerComponent player = entity.getComponent(PlayerComponent.class);
            if (player != null && player.isEnabled() && entity.isActiveInHierarchy()) {
                return entity;
            }
        }
        return null;
    }

    private static PhysicsSystem3D character(Entity entity) {
        Scene scene = entity.getScene();
        PhysicsSystem3D physics = scene == null ? null : scene.getPhysics3D();
        CharacterController3DComponent controller = entity.getComponent(CharacterController3DComponent.class);
        return physics != null && controller != null && controller.isEnabled() && physics.hasBody(entity) ? physics : null;
    }

    private static float horizontalDistance(Vector3 a, Vector3 b) {
        float dx = b.x - a.x;
        float dz = b.z - a.z;
        return (float) Math.sqrt(dx * dx + dz * dz);
    }
}
