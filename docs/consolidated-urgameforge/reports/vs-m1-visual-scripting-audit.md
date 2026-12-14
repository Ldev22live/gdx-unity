# VS-M1 — Visual scripting and multi-language compiler: audit of what exists

- **Date:** 2026-12-06
- **Request:** the owner's specification "Universal Visual Scripting and Multi-Language Compiler" (pasted 2026-12-06), implementation step M1: "Audit existing scripting architecture".
- **Scope:** read-only. This report changes no code. It maps the specification onto the code that exists and lists the decisions the owner has to make before M2.
- **Git:** HEAD `460ada3` at the start and the end. No commit, push or other Git operation was performed.

## 1. Summary

Most of the specification's core already exists under approved decisions `TD-019`, `TD-029`, `TD-044`, `TD-045`, `TD-060`, `TD-065`, `TD-069` and `TD-070`:

- one language-neutral graph format (`.graph`, schema version 2);
- an interpreter, on the desktop and on the web;
- a validator;
- generators for Java, Kotlin and TypeScript, all reading the same graph;
- tests that compile the generated Java and Kotlin and check that they behave like the interpreter;
- an undoable graph editor with a searchable node palette.

The specification's "UVSG" is therefore best made **the next version of the existing `.graph` format**, not a second format. A parallel format would break `AC12` (existing projects stay loadable) and contradict `TD-029` and `TD-045`.

The large gaps are:

1. the type system (7 types against the 22 asked for);
2. a compiler pipeline with reports and node-mapped errors;
3. a debugger (breakpoints, stepping, variable inspection);
4. editor features (comments, reroute nodes, copy and paste, duplicate);
5. most of the requested node catalogue (Switch, Gate, Do Once, While, health and damage, UI, world, AI, raycast, audio control);
6. AI-assistant graph tools.

## 2. What exists

| Part | Where | What it does |
|---|---|---|
| Graph model | `engine-visualscript` `Graph`, `GraphNode`, `GraphLink`, `GraphVariable`, `GraphFunction`, `GraphEventDef` | Nodes, execution and data wires, variables, functions with their own bodies, declared custom events with typed parameters (`TD-070`) |
| Format | `GraphSerializer` | `.graph` JSON, `schemaVersion` 1 and 2; values carry their type; a graph without functions or events is still written as version 1 |
| Node definitions | `NodeType` (EVENT / ACTION / PURE), `PinDef`, `NodeRegistry` | Each node type has pins, properties, a category and its interpreter behaviour |
| Node catalogue | `BuiltInNodes`, `LoopNodes`, `ComponentNodes`, `FunctionNodes` | About 55 nodes. **Events:** begin play, tick, collision, trigger, custom. **Flow:** branch, sequence, delay, repeat, for each entity. **Actions:** print, set position, move by, rotate by, destroy, add force, add impulse, set velocity, move character, jump, nav move to and stop, play cue. **Values:** variables, self, position, name, velocity, is grounded, has arrived, input key and axis. **Maths:** + − × ÷, sin, cos, power, compare, and/or/not. **Vectors:** make, break, add, scale. **Text:** append, from number. **Other:** component get/set nodes, functions (entry, return, call), fire event |
| Method nodes | `JavaMethodNodes`, `ClassCatalog` (`TD-060`) | Nodes made from the public methods of a **listed** set of engine classes plus the project's script classes; run through cached method handles |
| Web method subset | `WebMethodNodes` (`TD-065`) + `engine-babylon/src/visualscript/javaMethodNodes.json` | The `MathUtils` and `Vector3` method nodes that have an exact TypeScript counterpart; a test on each side fails when the lists disagree |
| Validation | `GraphValidator` | Unknown node types, missing settings, wires between existing pins of matching kind and type, one wire per data input, no data loops; each problem names its node id |
| Interpreter | `GraphInstance` (desktop), `engine-babylon/src/visualscript/interpreter.ts` (web) | Per-entity execution; pure nodes are evaluated on demand; delays; function frames; endless-loop guard (`MAX_NODES_PER_EVENT` = 10,000); a failing node stops its chain only and is reported with its node |
| Runtime integration | `GraphScriptComponent` (+ serializer), `GraphCollisionForwarder`, `GraphContactForwarder`, `GraphPlayModeExtension` | Graphs attached to entities run in editor Play mode and in the game runtime |
| Java and Kotlin generation | `GraphCodeGenerator` (`TD-044`) | A graph becomes a `ScriptComponent` source; refuses graphs that fail validation or whose execution wires loop |
| TypeScript generation | `GraphTypeScriptGenerator` (desktop), `codegen.ts` (web) (`TD-045`) | A web `ScriptComponent`; follows the web editor's generator |
| Round trip of code | `GraphSourceEmbed`, `sourceEmbed.ts` | The graph travels inside the generated source as base64 comment lines; edits to the code itself are **not** read back, only detected (`findEdit`). The graph stays the source of truth, as the specification asks |
| Equivalence tests | `GraphCodeGeneratorTest` and the other `Graph*CodeTest` classes; web `codegen.test.ts`, `sampleGraphs.test.ts` | Generated Java and Kotlin are **compiled** (`JavaScriptCompiler`, `KotlinScriptCompiler`) and run against the interpreter: same messages, same position and rotation after the same frames. The web generator's output is run against the web interpreter |
| Editor | `editor-visualscript` `GraphDocument`, `GraphCommands`; `editor-desktop` `GraphCanvas`, `GraphNodeView`, `NodePalette`, `GraphEditorPanel` | Pan and zoom canvas, add/remove/move nodes, connect/disconnect, literals and properties, method-kind switch, variables; every edit is an undoable `EditorCommand`; searchable palette (`TD-069`) |
| Tracing | `GraphExecutionTrace` | Records when each node last ran, for highlighting |

## 3. Acceptance criteria against the code

| AC | Status today | Gap |
|---|---|---|
| AC1 Create and edit | **Met** (Implemented & Integrated) | Comments, groups, reroute nodes, copy and paste, duplicate, and multiple graph tabs are missing or not confirmed (no code found for comments, reroute, paste or duplicate) |
| AC2 Save and load | **Met** | Format lacks the specification's graph id, engine version, target list, dependencies and debug metadata |
| AC3 Compile to Java | **Met** for supported nodes | No compiler report; errors are a validation list or an `IllegalArgumentException` |
| AC4 Compile to Kotlin | **Met** for supported nodes | As AC3 |
| AC5 Compile to TypeScript | **Partly met** | Generated; run against the web interpreter in Vitest. Not type-checked with `tsc` from the desktop side; no per-target support table |
| AC6 Valid and executable | **Met** for Java and Kotlin (compiled and run in tests); **partly** for TypeScript | As AC5 |
| AC7 Unsupported nodes and types reported | **Partly met** | The web subset is enforced for method nodes only; no general per-node target compatibility declaration |
| AC8 Interpreter | **Met** on desktop and web | — |
| AC9 Compiled execution | **Partly met** | Generated scripts compile and run as `ScriptComponent`s; there is no one-step "compile this graph and register it with the runtime" pipeline |
| AC10 Errors mapped to nodes | **Partly met** | Validator and interpreter errors name the node; compiler errors in generated code are **not** mapped back (no node-to-line map) |
| AC11 Custom nodes | **Partly met** | Project classes become method nodes through `ClassCatalog`; there is no explicit registration interface for custom events, components or target-specific implementations |
| AC12 Existing projects compatible | **Met** today | Must be kept: any new version must read versions 1 and 2 |
| AC13 No C++ or Unreal dependency | **Met** | — |
| AC14 AI graphs validated before execution | **Not met** | No `AgentTool` creates or edits graphs; the validator exists and can be the gate |

## 4. Conflicts and decisions for the owner

1. **"UVSG" is the next `.graph` version, not a new format.** Recommended: `.graph` schema version 3, adding graph id, engine version, declared compilation targets, dependencies and debug metadata. Versions 1 and 2 are read and migrated in memory. This needs a new decision record (proposed `TD-114`) that extends `TD-029` and `TD-070`.
2. **Method nodes against "no unrestricted reflection".** `TD-060` already limits method nodes to a listed set of classes (`ClassCatalog`), but it lists every public method of those classes and of the project's own script classes, and its Javadoc says plainly that it is "not a sandbox". The specification asks for explicit registration and safe API boundaries. Options:
   - (a) keep `TD-060` as is and add an explicit registration API beside it;
   - (b) narrow method nodes to methods marked for graphs (for example with an annotation) in new projects, keeping existing graphs loadable.

   Either way, the change needs owner approval because it changes `TD-060`.
3. **Type system.** Going from 7 types to 22 changes the format, all three generators, both interpreters and the web contract. Recommended order: add Double, Vector2, Vector4, Quaternion and Rotation, Color, Transform and Enum first, then Array and List, Map and Dictionary, and custom structures as a second step, since containers need generic pins.
4. **Where the compiler pipeline lives.** The generators already live in `engine-visualscript`, and compiling Java and Kotlin lives in `editor-core` (`TD-019`). The pipeline (validate, resolve types, check target compatibility, build an intermediate representation, generate, compile, map errors, register) fits in `editor-visualscript` without a new module. A new module would need approval under `AGENTS.md` §4.
5. **TypeScript compile step on the desktop.** Type-checking generated TypeScript from Gradle needs Node and `tsc` at build time, or a check delegated to the web project's tests. Recommended: delegate to the web project (`engine-babylon`'s existing `tsc --noEmit` and Vitest), with a shared fixture, so the Java build gains no Node dependency.
6. **Node catalogue scope.** The specification lists about 75 nodes across 11 categories; roughly 30 exist. Several need engine features that do not exist yet:
   - a health and damage model;
   - a UI system reachable from scripts;
   - time of day and weather at runtime;
   - level loading and save games;
   - AI states.

   Those nodes should wait for the features; nodes must not be placeholders (`AGENTS.md` §6, no silent fallbacks).
7. **Roadmap placement.** The work is not in `milestone-roadmap.md`. V09 (visual, functional and performance acceptance on owner hardware) is the current next milestone. The owner should say whether this visual scripting track (proposed ids `VS-M2`..`VS-M12`) comes before, after or beside V09.

## 5. Proposed order (following the specification's own order)

| Step | Content | Builds on |
|---|---|---|
| VS-M2 | Decision record `TD-114`; `.graph` v3 schema and type system design with mappings to Java, Kotlin and TypeScript; migration of v1 and v2 | §4 items 1 and 3 |
| VS-M3 | Editor: comments, groups, reroute nodes, copy/paste/duplicate, multiple graph tabs | `GraphCommands`, `GraphCanvas` |
| VS-M4 | Serialization of v3 and validation of types and target compatibility | `GraphSerializer`, `GraphValidator` |
| VS-M5 | A reference graph that runs through the interpreter (desktop and web) with the new types | `GraphInstance`, `interpreter.ts` |
| VS-M6..M8 | Compiler pipeline with reports and a node-to-source map; then Java, Kotlin and TypeScript backends one at a time, each with an equivalence test against the interpreter on the same reference graph | `GraphCodeGenerator`, `GraphTypeScriptGenerator` |
| VS-M9 | Node catalogue growth for features that exist; the rest listed as waiting for their engine feature | §4 item 6 |
| VS-M10 | Debugger: breakpoints, stepping, variable inspection in the interpreter; compiled execution reports through the node map | `GraphExecutionTrace` |
| VS-M11 | Explicit custom node registration | §4 item 2 |
| VS-M12 | `AgentTool`s to create, explain and validate graphs; validation as the gate before running | `editor-core/.../agent/tools` |

## 6. Evidence

Read for this audit:

- the class documentation of every class in `engine-visualscript/src/main` (5,272 lines) and `editor-visualscript/src/main` (1,418 lines);
- the test list (14 and 21 test classes);
- `GraphCodeGeneratorTest`, which compiles the generated Java and Kotlin;
- `engine-babylon/src/visualscript/` and `engine-babylon/test/codegen.test.ts`;
- `TD-019`, `TD-029`, `TD-044`, `TD-045`, `TD-060`, `TD-065`, `TD-069` and `TD-070` in `technical-decisions.md`.

Not verified:

- whether the desktop graph editor already has groups (three files mention "group" but no group feature was confirmed);
- the exact behaviour of the web generator's tests beyond their names.
