import { NullEngine, Scene, TransformNode } from "@babylonjs/core";
import { describe, expect, it } from "vitest";
import { GameEntity, GameScene } from "../src/runtime/GameEntity";
import {
  ARRIVE_DISTANCE, CHASE_GIVE_UP_FACTOR, FOLLOW_STOP_DISTANCE, NPC_DEFAULTS, NPC_TYPE, readNpcSettings, startNpcs,
} from "../src/runtime/NpcBehaviour";
import { SUPPORTED_COMPONENTS } from "../src/runtime/SceneBuilder";
import type { ComponentData } from "../src/scene/types";

/** TD-117 on the web: the desktop's NPC behaviours, straight walking (the web has no navigation), and the desktop's settings. */
const FRAME = 1 / 60;

function entity(babylon: Scene, name: string, x: number, z: number, components: ComponentData[]): GameEntity {
  const data = {
    id: `${name}-id`, name, active: true, parentId: null,
    transform: { position: { x, y: 0, z }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
    components,
  };
  const node = new TransformNode(name, babylon);
  node.position.set(x, 0, z);
  return new GameEntity(data, node);
}

function world(npc: Record<string, unknown>, npcAt: [number, number], playerAt: [number, number] | null) {
  const babylon = new Scene(new NullEngine());
  babylon.useRightHandedSystem = true;
  const walker = entity(babylon, "NPC", npcAt[0], npcAt[1], [{ type: NPC_TYPE, enabled: true, data: npc }]);
  const entities = [walker];
  const player = playerAt ? entity(babylon, "Player", playerAt[0], playerAt[1], [{ type: "PlayerComponent", enabled: true, data: {} }]) : null;
  if (player) entities.push(player);
  const game = new GameScene(entities);
  const started = startNpcs(game, null);
  const run = (seconds: number) => {
    for (let t = 0; t < seconds; t += FRAME) for (const n of started.npcs) n.update(FRAME);
  };
  return { walker, player, started, run };
}

const flat = (a: { x: number; z: number }, b: { x: number; z: number }) => Math.hypot(a.x - b.x, a.z - b.z);

describe("NPC behaviours on the web (TD-117)", () => {
  it("should not report an NPC as unsupported, since web Play walks it", () => {
    expect(SUPPORTED_COMPONENTS.has(NPC_TYPE)).toBe(true);
  });

  it("should read the desktop's settings, defaults and refusals", () => {
    expect(readNpcSettings({})).toEqual({ behaviour: "IDLE", ...NPC_DEFAULTS });
    expect(readNpcSettings({ behaviour: "chase_player", speed: 300 }).behaviour).toBe("CHASE_PLAYER");
    expect(() => readNpcSettings({ behaviour: "DANCE" })).toThrow(/Unknown NPC behaviour: DANCE/);
    expect(() => readNpcSettings({ speed: 0 })).toThrow(/Speed must be above 0/);
    expect(() => readNpcSettings({ pause: -1 })).toThrow(/Pause/);
  });

  it("should leave an NPC with broken settings out of Play and say why", () => {
    const { started } = world({ behaviour: "DANCE" }, [0, 0], null);
    expect(started.npcs).toHaveLength(0);
    expect(started.problems).toEqual(["NPC: Invalid NpcBehaviourComponent: Unknown NPC behaviour: DANCE"]);
  });

  it("should stand still when idle", () => {
    const { walker, run } = world({ behaviour: "IDLE" }, [100, 100], [150, 100]);
    run(2);
    expect(walker.getWorldPosition().x).toBeCloseTo(100);
    expect(walker.getWorldPosition().z).toBeCloseTo(100);
  });

  it("should patrol to the far end and back, facing where it walks", () => {
    const { walker, run } = world({ behaviour: "PATROL", patrolOffsetX: 400, patrolOffsetZ: 0, speed: 200, pause: 0.5 }, [0, 0], null);
    run(2.1);
    expect(Math.abs(walker.getWorldPosition().x - 400)).toBeLessThanOrEqual(ARRIVE_DISTANCE + 1);
    expect(walker.getWorldYawDegrees()).toBeCloseTo(90, 0);
    let nearestHome = Number.MAX_VALUE;
    for (let t = 0; t < 3; t += FRAME) {
      run(FRAME);
      nearestHome = Math.min(nearestHome, Math.abs(walker.getWorldPosition().x));
    }
    expect(nearestHome).toBeLessThanOrEqual(ARRIVE_DISTANCE + 1);
  });

  it("should wander within its radius, the same walk every Play", () => {
    const first = world({ behaviour: "WANDER", range: 300, pause: 0.2 }, [500, -300], null);
    const second = world({ behaviour: "WANDER", range: 300, pause: 0.2 }, [500, -300], null);
    let farthest = 0;
    for (let s = 0; s < 20; s++) {
      first.run(1);
      second.run(1);
      const at = first.walker.getWorldPosition();
      farthest = Math.max(farthest, flat(at, { x: 500, z: -300 }));
      expect(flat(at, { x: 500, z: -300 })).toBeLessThanOrEqual(301);
      expect(at.x).toBeCloseTo(second.walker.getWorldPosition().x, 3);
    }
    expect(farthest).toBeGreaterThan(50);
  });

  it("should follow the player in range and stop short of it", () => {
    const { walker, player, run } = world({ behaviour: "FOLLOW_PLAYER", range: 800 }, [0, 0], [600, 0]);
    run(5);
    expect(flat(walker.getWorldPosition(), player!.getWorldPosition())).toBeCloseTo(FOLLOW_STOP_DISTANCE, -1);
  });

  it("should chase the player in range all the way and go home when it gets away", () => {
    const { walker, player, started, run } = world({ behaviour: "CHASE_PLAYER", range: 500, speed: 300 }, [0, 0], [700, 0]);
    run(1);
    expect(walker.getWorldPosition().x).toBeCloseTo(0);
    expect(started.npcs[0]!.isChasing).toBe(false);

    player!.setLocalPosition(450, 0, 0);
    run(2);
    expect(started.npcs[0]!.isChasing).toBe(true);
    expect(flat(walker.getWorldPosition(), player!.getWorldPosition())).toBeLessThanOrEqual(ARRIVE_DISTANCE + 5);

    player!.setLocalPosition(450 + 500 * CHASE_GIVE_UP_FACTOR + 400, 0, 0);
    run(4);
    expect(started.npcs[0]!.isChasing).toBe(false);
    expect(flat(walker.getWorldPosition(), { x: 0, z: 0 })).toBeLessThanOrEqual(ARRIVE_DISTANCE + 5);
  });
});
