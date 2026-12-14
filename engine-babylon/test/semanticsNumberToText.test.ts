import { readFileSync } from "node:fs";
import { join } from "node:path";
import { NullEngine, Scene, TransformNode, Vector3 } from "@babylonjs/core";
import { transformWithOxc } from "vite";
import { afterEach, describe, expect, it, vi } from "vitest";
import { GameEntity, GameScene } from "../src/runtime/GameEntity";
import { graphEntity } from "../src/runtime/GraphEntity";
import { ScriptComponent } from "../src/runtime/ScriptComponent";
import { className, generateTypeScript } from "../src/visualscript/codegen";
import { parseGraph } from "../src/visualscript/graph";
import { GraphInstance, type GraphHost } from "../src/visualscript/interpreter";
import { createDefaultRegistry, formatNumber } from "../src/visualscript/nodes";

/**
 * The Number to Text rule (UVSG v3 review §4) on the web: the interpreter and generated TypeScript run the shared fixture
 * `engine-visualscript/src/test/resources/semantics/number-to-text.graph`, whose expected lines are the desktop's (interpreter,
 * generated Java and generated Kotlin print exactly those, see the desktop `NumberToTextEquivalenceTest`).
 *
 * The web does not round FLOAT values to 32 bits, so it differs from the desktop on the cases in KNOWN_DIVERGENCES. They are listed
 * so the test fails both when a new difference appears and when one of these is fixed (then remove it from the list).
 */
const FIXTURES = join(import.meta.dirname, "..", "..", "engine-visualscript", "src", "test", "resources", "semantics");
const REGISTRY = createDefaultRegistry();

/** Fixture value → what the web prints today, where that differs from the desktop reference. */
const KNOWN_DIVERGENCES: Record<string, string> = {
  "2.0005": "2.001",
  "1.2345": "1.234",
  "123456.7": "123456.7",
  "16777217": "16777217",
  "1e20": "100000000000000000000",
  "-1e20": "-100000000000000000000",
};

interface Case {
  value: string;
  text: string;
}

const graphText = readFileSync(join(FIXTURES, "number-to-text.graph"), "utf8");
const cases = (JSON.parse(readFileSync(join(FIXTURES, "number-to-text.expected.json"), "utf8")) as { cases: Case[] }).cases;
const webExpected = cases.map((c) => KNOWN_DIVERGENCES[c.value] ?? c.text);

function entityIn(engine: NullEngine): { entity: GameEntity; scene: GameScene } {
  const babylon = new Scene(engine);
  babylon.useRightHandedSystem = true;
  const data = {
    id: "Self", name: "Self", active: true, parentId: null,
    transform: { position: { x: 0, y: 0, z: 0 }, rotation: { x: 0, y: 0, z: 0, w: 1 }, scale: { x: 1, y: 1, z: 1 } },
    components: [],
  };
  const entity = new GameEntity(data, new TransformNode("Self", babylon));
  return { entity, scene: new GameScene([entity]) };
}

afterEach(() => vi.restoreAllMocks());

describe("Number to Text semantics (web)", () => {
  it("should cover every case of the desktop reference and list only real divergences", () => {
    expect(cases).toHaveLength(23);
    for (const value of Object.keys(KNOWN_DIVERGENCES)) expect(cases.map((c) => c.value)).toContain(value);
  });

  it("should print the desktop reference in the interpreter except for the known divergences", () => {
    const engine = new NullEngine();
    const { entity, scene } = entityIn(engine);
    const lines: string[] = [];
    const host: GraphHost = { log: (_i, message) => lines.push(message), error: (_i, error) => { throw error; } };
    new GraphInstance(parseGraph(graphText), REGISTRY, graphEntity(entity, scene), host).beginPlay();
    engine.dispose();
    expect(lines).toEqual(webExpected);
  });

  it("should print the same in generated TypeScript as in the interpreter", async () => {
    const graph = parseGraph(graphText);
    const { code } = await transformWithOxc(generateTypeScript(graph, REGISTRY), "Generated.ts", { lang: "ts" });
    const modules: Record<string, unknown> = { "@babylonjs/core": { Vector3 }, "../runtime/ScriptComponent": { ScriptComponent } };
    const body = code
      .replace(/^import \{ (.+?) \} from "(.+?)";$/gm, (_all, names: string, module: string) => `const { ${names} } = __modules[${JSON.stringify(module)}];`)
      .replace(/^export class /m, "class ");
    const Script = new Function("__modules", `${body}\nreturn ${className(graph)};`)(modules) as new () => ScriptComponent;
    const engine = new NullEngine();
    const { entity, scene } = entityIn(engine);
    const lines: string[] = [];
    vi.spyOn(console, "log").mockImplementation((message: unknown) => void lines.push(String(message)));
    const script = new Script();
    script.entity = entity;
    script.scene = scene;
    script.onStart();
    engine.dispose();
    expect(lines).toEqual(webExpected);
  });

  it("should match the desktop on every case once values are rounded to 32-bit floats, except saturation", () => {
    // The desktop formats a float; giving the web formatter the same float value removes every divergence but the
    // desktop's saturation of whole numbers at or above 2^63 (a recorded desktop defect)
    for (const c of cases) {
      const web = formatNumber(Math.fround(Number(c.value)));
      if (Math.abs(Number(c.value)) >= 2 ** 63) expect(web, c.value).not.toBe(c.text);
      else expect(web, c.value).toBe(c.text);
    }
    expect(formatNumber(Infinity)).toBe("Infinity");
    expect(formatNumber(-Infinity)).toBe("-Infinity");
    expect(formatNumber(NaN)).toBe("NaN");
  });
});
