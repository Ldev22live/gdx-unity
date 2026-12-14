import { readdirSync, readFileSync, statSync } from "node:fs";
import { basename, join } from "node:path";
import { describe, expect, it } from "vitest";
import { parseGraph, serializeGraph } from "../src/visualscript/graph";
import { GRAPHS_DIR } from "./graphSupport";

/**
 * Compatibility of every tracked `.graph` file with the web reader and writer (UVSG v3 review §2, TD-114 §1), the counterpart of the
 * desktop `GraphFileCompatibilityTest`. Files are read and written back in memory only; the originals are never written.
 *
 * What holds today is asserted outright; what does not is pinned as an exact list of known gaps, so the tests fail both when a new
 * problem appears and when a gap is fixed (then shrink the list). The target (VS-M4) is that every list is empty.
 */
const TEST_GRAPH = join(import.meta.dirname, "..", "..", "engine-visualscript", "src", "test", "resources", "functions-parity.graph");
/** Gap 1: a file that declares version 2 but uses no version-2 feature is written as version 1. */
const KNOWN_VERSION_DOWNGRADES = ["SandboxKick.graph"];
/** Gap 3: the only file whose text survives a save; the others lose "120.0"-style floats or their hand layout. */
const KNOWN_UNCHANGED_TEXT = ["Greeter.graph"];
/** Tracked graph files on 2026-12-06: 18 at version 1 and 3 at version 2. */
const EXPECTED_FILE_COUNT = 21;

function graphFiles(): string[] {
  const files: string[] = [];
  const walk = (dir: string) => {
    for (const name of readdirSync(dir).sort()) {
      const path = join(dir, name);
      if (statSync(path).isDirectory()) walk(path);
      else if (name.endsWith(".graph")) files.push(path);
    }
  };
  walk(GRAPHS_DIR);
  files.push(TEST_GRAPH);
  return files;
}

const read = (file: string) => readFileSync(file, "utf8").replace(/\r\n/g, "\n").trim();
const versionOf = (text: string) => (JSON.parse(text) as { schemaVersion: number }).schemaVersion;

/** Differences between two JSON trees; numbers compare by value, so 2 and 2.0 are equal. */
function differences(a: unknown, b: unknown, path = ""): string[] {
  if (typeof a === "number" && typeof b === "number") return a === b ? [] : [`${path}: ${a} -> ${b}`];
  if (Array.isArray(a) && Array.isArray(b)) {
    const out = a.length === b.length ? [] : [`${path}: ${a.length} items -> ${b.length}`];
    for (let i = 0; i < Math.min(a.length, b.length); i++) out.push(...differences(a[i], b[i], `${path}[${i}]`));
    return out;
  }
  if (a && b && typeof a === "object" && typeof b === "object" && !Array.isArray(a) && !Array.isArray(b)) {
    const x = a as Record<string, unknown>;
    const y = b as Record<string, unknown>;
    const out: string[] = [];
    for (const key of Object.keys(x)) out.push(...(key in y ? differences(x[key], y[key], `${path}.${key}`) : [`${path}.${key} removed`]));
    for (const key of Object.keys(y)) if (!(key in x)) out.push(`${path}.${key} added`);
    return out;
  }
  return a === b ? [] : [`${path}: ${JSON.stringify(a)} -> ${JSON.stringify(b)}`];
}

describe("graph file compatibility (web)", () => {
  it("should find every tracked graph file", () => {
    expect(graphFiles()).toHaveLength(EXPECTED_FILE_COUNT);
  });

  it("should read every graph file without upgrading its version", () => {
    const changed: string[] = [];
    for (const file of graphFiles()) {
      const original = versionOf(read(file));
      const saved = versionOf(serializeGraph(parseGraph(read(file))));
      expect(saved, file).toBeLessThanOrEqual(original);
      if (saved !== original) changed.push(basename(file));
    }
    expect(changed).toEqual(KNOWN_VERSION_DOWNGRADES);
  });

  it("should keep the content of every graph file when saved unchanged", () => {
    const problems = graphFiles().flatMap((file) => {
      const original = read(file);
      const found = differences(JSON.parse(original), JSON.parse(serializeGraph(parseGraph(original))))
        .filter((d) => !(KNOWN_VERSION_DOWNGRADES.includes(basename(file)) && d === ".schemaVersion: 2 -> 1"));
      return found.length ? [`${file}: ${found.slice(0, 3).join("; ")}`] : [];
    });
    expect(problems).toEqual([]);
  });

  it("should record that unknown keys are dropped when saved (gap 4)", () => {
    const saved = JSON.parse(serializeGraph(parseGraph(JSON.stringify({
      schemaVersion: 1, kind: "graph", name: "Future", futureTopLevel: { a: 1 }, variables: [],
      nodes: [{ id: "n1", type: "event.beginPlay", x: 0, y: 0, literals: [], properties: [], futureNodeKey: true }],
      links: [],
    })))) as { futureTopLevel?: unknown; nodes: { futureNodeKey?: unknown }[] };
    expect(saved.futureTopLevel).toBeUndefined();
    expect(saved.nodes[0]?.futureNodeKey).toBeUndefined();
  });

  it("should record which files are saved back to their exact original text", () => {
    const unchanged = graphFiles().filter((file) => serializeGraph(parseGraph(read(file))) === read(file)).map((file) => basename(file));
    expect(unchanged).toEqual(KNOWN_UNCHANGED_TEXT);
  });
});
