import { Vector3 } from "@babylonjs/core";
import type { ComponentData } from "../scene/types";
import type { GameEntity, GameScene } from "./GameEntity";
import type { Physics3D } from "./physics3d/Physics3D";

/**
 * The web counterpart of the desktop's `NpcBehaviourComponent` (TD-117): a placed character that idles, wanders, patrols, follows or
 * chases the player, with no script. The settings and their defaults are the desktop's, and so are the rules for each behaviour.
 *
 * Differences from the desktop, by design: the web has no navigation (Nav Mesh Bounds and Nav Agents are desktop only), so an NPC always
 * heads straight for its goal; and wandering picks its points with its own seeded generator, so a wanderer takes the same walk every Play
 * on the web, but not the same walk as on the desktop.
 */
export const NPC_TYPE = "NpcBehaviourComponent";

/** The behaviours, as the scene file names them. */
export type NpcBehaviourName = "IDLE" | "WANDER" | "PATROL" | "FOLLOW_PLAYER" | "CHASE_PLAYER";
const BEHAVIOURS: readonly NpcBehaviourName[] = ["IDLE", "WANDER", "PATROL", "FOLLOW_PLAYER", "CHASE_PLAYER"];

/** The desktop's defaults and limits (`NpcBehaviourComponent`). */
export const NPC_DEFAULTS = { speed: 200, range: 600, patrolOffsetX: 600, patrolOffsetZ: 0, pause: 2 } as const;
export const FOLLOW_STOP_DISTANCE = 150;
export const CHASE_GIVE_UP_FACTOR = 1.5;
export const ARRIVE_DISTANCE = 20;
const MAX_SPEED = 10000;
const MAX_RANGE = 100000;
const MAX_PAUSE = 600;

/** An NPC's settings, read from its component the way the desktop's serializer reads them. */
export interface NpcSettings {
  behaviour: NpcBehaviourName;
  speed: number;
  range: number;
  patrolOffsetX: number;
  patrolOffsetZ: number;
  pause: number;
}

/**
 * Reads an NPC Behaviour component's data: a missing field is the default, and an unknown behaviour or a value out of range is an error
 * naming it (the desktop refuses such a scene too).
 */
export function readNpcSettings(data: Record<string, unknown>): NpcSettings {
  const number = (key: keyof typeof NPC_DEFAULTS): number => {
    const value = data[key];
    if (value === undefined) return NPC_DEFAULTS[key];
    if (typeof value !== "number" || !Number.isFinite(value)) throw new Error(`Invalid NpcBehaviourComponent: ${key} is not a number`);
    return value;
  };
  const raw = data["behaviour"] ?? "IDLE";
  const behaviour = typeof raw === "string" ? raw.trim().toUpperCase() : "";
  if (!(BEHAVIOURS as readonly string[]).includes(behaviour)) throw new Error(`Invalid NpcBehaviourComponent: Unknown NPC behaviour: ${String(raw)}`);
  const settings: NpcSettings = {
    behaviour: behaviour as NpcBehaviourName, speed: number("speed"), range: number("range"),
    patrolOffsetX: number("patrolOffsetX"), patrolOffsetZ: number("patrolOffsetZ"), pause: number("pause"),
  };
  if (!(settings.speed > 0 && settings.speed <= MAX_SPEED)) throw new Error(`Invalid NpcBehaviourComponent: Speed must be above 0 and at most ${MAX_SPEED}: ${settings.speed}`);
  if (!(settings.range > 0 && settings.range <= MAX_RANGE)) throw new Error(`Invalid NpcBehaviourComponent: Range must be above 0 and at most ${MAX_RANGE}: ${settings.range}`);
  if (!(settings.pause >= 0 && settings.pause <= MAX_PAUSE)) throw new Error(`Invalid NpcBehaviourComponent: Pause must be from 0 to ${MAX_PAUSE} seconds: ${settings.pause}`);
  for (const key of ["patrolOffsetX", "patrolOffsetZ"] as const) {
    if (Math.abs(settings[key]) > MAX_RANGE) throw new Error(`Invalid NpcBehaviourComponent: Patrol offset must be within ${MAX_RANGE}: ${settings[key]}`);
  }
  return settings;
}

/** A small seeded generator (mulberry32), so a wanderer's walk is the same every Play. */
function seeded(text: string): () => number {
  let seed = 2166136261;
  for (let i = 0; i < text.length; i++) seed = Math.imul(seed ^ text.charCodeAt(i), 16777619);
  return () => {
    seed = (seed + 0x6d2b79f5) | 0;
    let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function flatDistance(a: { x: number; z: number }, b: { x: number; z: number }): number {
  return Math.hypot(b.x - a.x, b.z - a.z);
}

/** One NPC while playing. Updated every Play frame after physics, like the profile's mover. */
export class NpcBehaviour {
  private readonly home: Vector3;
  private readonly goal = new Vector3();
  private hasGoal = false;
  private toFarEnd = false;
  private chasing = false;
  private waitLeft = 0;
  private readonly random: () => number;
  private readonly velocity = new Vector3();

  constructor(readonly entity: GameEntity, readonly settings: NpcSettings, private readonly game: GameScene,
              private readonly physics: Physics3D | null) {
    this.home = entity.getWorldPosition();
    this.random = seeded(entity.id);
  }

  /** Whether it is walking toward a goal. */
  get walking(): boolean {
    return this.hasGoal;
  }

  /** Whether a chaser is after the player. */
  get isChasing(): boolean {
    return this.chasing;
  }

  update(deltaSeconds: number): void {
    if (!(deltaSeconds > 0) || !this.entity.isActiveInHierarchy) return;
    const position = this.entity.getWorldPosition();
    this.decide(position, deltaSeconds);
    this.steer(position, deltaSeconds);
  }

  private decide(position: Vector3, deltaSeconds: number): void {
    const s = this.settings;
    switch (s.behaviour) {
      case "IDLE":
        this.hasGoal = false;
        break;
      case "WANDER":
        if (this.nextWaypointDue(position, deltaSeconds)) {
          const angle = this.random() * Math.PI * 2;
          const distance = Math.sqrt(this.random()) * s.range;
          this.goal.set(this.home.x + Math.cos(angle) * distance, this.home.y, this.home.z + Math.sin(angle) * distance);
          this.hasGoal = true;
        }
        break;
      case "PATROL":
        if (this.nextWaypointDue(position, deltaSeconds)) {
          this.toFarEnd = !this.toFarEnd;
          this.goal.set(this.home.x + (this.toFarEnd ? s.patrolOffsetX : 0), this.home.y, this.home.z + (this.toFarEnd ? s.patrolOffsetZ : 0));
          this.hasGoal = true;
        }
        break;
      case "FOLLOW_PLAYER": {
        const player = this.player();
        this.hasGoal = false;
        if (player) {
          this.goal.copyFrom(player.getWorldPosition());
          const distance = flatDistance(position, this.goal);
          this.hasGoal = distance <= s.range && distance > FOLLOW_STOP_DISTANCE;
        }
        break;
      }
      case "CHASE_PLAYER": {
        const player = this.player();
        let distance = Number.POSITIVE_INFINITY;
        if (player) {
          this.goal.copyFrom(player.getWorldPosition());
          distance = flatDistance(position, this.goal);
        }
        this.chasing = this.chasing ? distance <= s.range * CHASE_GIVE_UP_FACTOR : distance <= s.range;
        if (!this.chasing) this.goal.copyFrom(this.home);
        this.hasGoal = this.chasing || flatDistance(position, this.home) > ARRIVE_DISTANCE;
        break;
      }
    }
  }

  /** Wander and patrol: arriving starts the wait; true when the wait is over and the next point should be set. */
  private nextWaypointDue(position: Vector3, deltaSeconds: number): boolean {
    if (this.hasGoal && flatDistance(position, this.goal) <= ARRIVE_DISTANCE) {
      this.hasGoal = false;
      this.waitLeft = this.settings.pause;
    }
    if (this.hasGoal) return false;
    this.waitLeft -= deltaSeconds;
    return this.waitLeft <= 0;
  }

  private steer(position: Vector3, deltaSeconds: number): void {
    const character = this.character();
    if (!this.hasGoal) {
      if (character) character.moveCharacter(this.entity, this.velocity.set(0, 0, 0));
      return;
    }
    const distance = flatDistance(position, this.goal);
    if (distance <= 0) return;
    const dx = (this.goal.x - position.x) / distance;
    const dz = (this.goal.z - position.z) / distance;
    this.entity.setLocalEulerAngles((Math.atan2(dx, dz) * 180) / Math.PI, 0, 0);
    if (character) {
      character.moveCharacter(this.entity, this.velocity.set(dx * this.settings.speed, 0, dz * this.settings.speed));
      return;
    }
    const step = Math.min(this.settings.speed * deltaSeconds, distance);
    const local = this.entity.getLocalPosition();
    this.entity.setLocalPosition(local.x + dx * step, local.y, local.z + dz * step);
  }

  /** The 3D physics when the entity walks through it (an enabled Character Controller 3D that has a body), else null. */
  private character(): Physics3D | null {
    return this.physics && this.physics.hasCharacter(this.entity) ? this.physics : null;
  }

  /** The player: the first active entity with an enabled Player component. */
  private player(): GameEntity | undefined {
    return this.game.entities.find((e) => e.isActiveInHierarchy && e.getComponent("PlayerComponent")?.enabled !== false
      && e.getComponent("PlayerComponent") !== undefined);
  }
}

/**
 * The NPCs of a scene starting Play: one {@link NpcBehaviour} per active entity with an enabled NPC Behaviour component. A component
 * whose settings cannot be read is left out and its reason returned, so Play still starts and says why that NPC stands still.
 */
export function startNpcs(game: GameScene, physics: Physics3D | null): { npcs: NpcBehaviour[]; problems: string[] } {
  const npcs: NpcBehaviour[] = [];
  const problems: string[] = [];
  for (const entity of game.entities) {
    const component: ComponentData | undefined = entity.getComponent(NPC_TYPE);
    if (!component || component.enabled === false) continue;
    try {
      npcs.push(new NpcBehaviour(entity, readNpcSettings(component.data ?? {}), game, physics));
    } catch (error) {
      problems.push(`${entity.name}: ${error instanceof Error ? error.message : String(error)}`);
    }
  }
  return { npcs, problems };
}
