# UVSG — `.graph` Schema Version 3 and the Graph Type System (`TD-114`, `VS-M2`)

- **Status:** design. The direction was approved by the owner on 2026-12-06 (answers in [`reports/vs-m2-uvsg-design.md`](../reports/vs-m2-uvsg-design.md) §1). The details below are **proposed** until the owner reviews this document. Nothing here is implemented yet.
- **Reviewed:** 2026-12-06 against the code, in [`reports/uvsg-v3-technical-review.md`](../reports/uvsg-v3-technical-review.md). Statements marked **(verified)** are backed by a test named in that report. Statements marked **(corrected)** replace an earlier wrong claim. Statements marked **(proposed)** still need owner approval.
- **Extends:** `TD-029` (graph modules, `.graph`, interpreter first), `TD-045` (desktop↔web portability), `TD-070` (functions and custom events, schema version 2).
- **Amends:** `TD-060` (method nodes), §6.
- **Binding constraints:** `TD-112` / `TD-106` (formats stay loadable, unknown data is kept), `TD-019` (Java and Kotlin scripts compiled in `editor-core`), `TD-065` (web method subset kept in step by a test on each side), `AGENTS.md` §6 (no placeholder nodes, no silent fallbacks).

The owner's specification calls the canonical graph representation the "Universal Visual Script Graph (UVSG)". The **UVSG is `.graph` schema version 3**, not a second format. Every requirement below is checked against the code that exists ([`reports/vs-m1-visual-scripting-audit.md`](../reports/vs-m1-visual-scripting-audit.md)).

---

## 1. Compatibility rules (non-negotiable)

1. Versions 1, 2 and 3 are read by both `GraphSerializer` (desktop) and `engine-babylon/src/visualscript/graph.ts` (web). They are migrated in memory. A file is never rewritten just because it was opened.
2. **Write the lowest version the graph needs, but never lower than the version the file was read at.** A graph with no version-3 feature is still written as version 1 or 2. **(corrected)** Today both writers write only the version the graph needs, so `SandboxKick.graph` (declared version 2, with no functions or events) is written back as version 1. The "never lower than read" half is new and has to be implemented.
2a. **Byte-identical saves — (corrected)** Today **none** of the 21 tracked files saves back to its exact text on the desktop, and only `Greeter.graph` does on the web. The graph content survives in every case. Three causes:
    - the files were written by Python generators (`json.dump`, 2-space indent, floats such as `120.0`) or by hand;
    - the desktop writer uses tabs and puts small objects on one line;
    - the desktop writes floats widened to double (`0.8` becomes `0.800000011920929`).

    Byte identity therefore needs all three of the following, and the third requires owner approval because it rewrites tracked assets once:
    - one canonical layout shared by both writers (proposed: 2-space JSON, and floats written as the shortest text that reads back as the same 32-bit float);
    - Save writes nothing when the document is not dirty (the explicit Save does not check this today; `saveIfDirty` does);
    - a one-time normalization of the 21 files to that layout.

    The tests `GraphFileCompatibilityTest` and `graphFileCompatibility.test.ts` pin today's gaps exactly and become the acceptance test.
3. **(verified gap)** Today both readers drop unknown keys, at the top level and per node. Version-3 files must keep the keys they do not understand: unknown top-level keys, unknown per-node keys and unknown per-link keys are read into a preserved map and written back unchanged (the `PreservedFields` rule of `TD-106`). This lets a newer editor add data without an older one throwing it away.
4. Desktop and web move together. No milestone may make either side **write** version 3 until the other side **reads** it, in the same milestone. Today the web reader rejects any `schemaVersion > 2`.
5. The version-1 and version-2 type names (`FLOAT`, `BOOLEAN`, `STRING`, `VECTOR3`, `ENTITY`, `INTEGER`, `OBJECT`) keep their spelling and meaning. Every version-3 type is new spelling (§3).

## 2. Version-3 file

New keys appear only in version 3. The keys that exist today are unchanged.

```json
{
  "schemaVersion": 3,
  "kind": "graph",
  "name": "Door",
  "id": "5d1c8a52-0f7e-4d3b-9a5e-2c4f1b7e9a10",
  "revision": 7,
  "engineVersion": "1.0.0",
  "targets": ["JAVA", "KOTLIN", "TYPESCRIPT"],
  "dependencies": [
    { "kind": "graph", "ref": "graphs/shared/Health.graph" },
    { "kind": "nodeLibrary", "ref": "io.example.mygame.nodes.MyGameNodes" }
  ],
  "types": {
    "enums":   [ { "name": "DoorState", "constants": ["CLOSED", "OPENING", "OPEN"] } ],
    "structs": [ { "name": "Loot", "fields": [ { "name": "item", "type": "STRING" }, { "name": "count", "type": "INTEGER" } ] } ]
  },
  "variables": [ { "name": "state", "type": "ENUM:DoorState", "value": "CLOSED" } ],
  "nodes": [ { "id": "n1", "type": "event.tick", "x": 0, "y": 0, "literals": [], "properties": [] } ],
  "links": [ { "from": "n1", "fromPin": "then", "to": "n2", "toPin": "exec" } ],
  "events": [],
  "functions": [],
  "annotations": [
    { "id": "c1", "kind": "comment", "x": -20, "y": -40, "width": 400, "height": 220, "text": "Opening logic", "color": "#4A6B8A" }
  ],
  "compilation": { "className": "DoorGraph", "javaPackage": "io.example.mygame.graphs" },
  "debug": { "breakpoints": [ { "node": "n2", "enabled": true } ], "watches": ["state"] }
}
```

| Key | Spec item | Meaning | Required in v3 |
|---|---|---|---|
| `id` | Graph identifier | A UUID made when a graph is first written as version 3. It is never changed afterwards, even when the file is renamed. Version-1/2 graphs have no id; tools key them by path. | yes |
| `revision` | Graph version | A whole number that goes up by one each time the editor saves a changed graph. It identifies the content, not the format (`schemaVersion` does that). | yes |
| `engineVersion` | Target engine version | The urGameForge version that last wrote the file (`projectVersion` in `gradle.properties`, today `1.0.0`). A reader that is older than this value warns but still reads. | yes |
| `targets` | Compilation targets | Some of `JAVA`, `KOTLIN`, `TYPESCRIPT`. When a target is listed, the validator checks every node, type and dependency against it (§5). A version-1/2 graph migrates to all three. Unsupported nodes are then **reported**, never dropped. | yes |
| `dependencies` | Dependencies | Other graphs this one uses, plus custom node libraries (§7). A missing dependency is a validation error that names it. | no (empty) |
| `types` | Enums, custom structures | Graph-local declarations (§3.3). | no |
| `annotations` | Comments, groups | Editor-only boxes that never take part in execution: a `comment` has text; a `group` also has a `nodes` list and moves those nodes with it. | no |
| `compilation` | Compilation settings | Generated class name and package (Java and Kotlin), and per-target options. These replace the generator's current defaults only when present. | no |
| `debug` | Debugging metadata | Breakpoints and watched variables. Execution never reads these; a graph runs the same with or without them. | no |

Nodes, links, variables, functions and events keep their version-2 shape. A version-3 node adds no keys. **Reroute** is an ordinary node type, `flow.reroute`, with one input and one output. It takes its pin kind (execution or data) and data type from the wire it is placed on. Interpreters pass the value straight through, and generators inline it, so it costs nothing at run time.

**The visual graph stays the source of truth.** Generated sources keep carrying the embedded graph (`GraphSourceEmbed`, `sourceEmbed.ts`). An edit made to the generated code is still only *detected* (`findEdit`) and is never merged back.

## 3. Type system

### 3.1 Type descriptors

A type is written as a string. Every version-1/2 type name is a valid descriptor, so old files parse unchanged.

```
type      := simple | ENUM:<Name> | STRUCT:<Name> | COMPONENT:<class> | OBJECT[:<class>]
           | LIST<type> | MAP<key,type>
simple    := BOOLEAN | INTEGER | FLOAT | DOUBLE | CHAR | STRING
           | VECTOR2 | VECTOR3 | VECTOR4 | ROTATION | QUATERNION | TRANSFORM | COLOR | ENTITY
key       := STRING | INTEGER | ENUM:<Name>
```

How the spec's 22 types map onto these descriptors:

- *Array* and *List* are **one type**, `LIST<T>`. TypeScript has no fixed-size array that differs from a list. Two palette names for one type would mislead users, so the palette shows "Array (List)".
- *Map* and *Dictionary* are **one type**, `MAP<K,V>`, for the same reason.
- *Object* stays `OBJECT`. It is Java and Kotlin only, as today.

### 3.2 Target mappings

| Descriptor | Java | Kotlin | TypeScript (web runtime) | Literal in file |
|---|---|---|---|---|
| `BOOLEAN` | `boolean` | `Boolean` | `boolean` | `true` |
| `INTEGER` | `int` | `Int` | `number`, kept 32-bit (§4) | `3` |
| `FLOAT` | `float` | `Float` | `number`, rounded with `Math.fround` (§4) | `1.5` |
| `DOUBLE` | `double` | `Double` | `number` | `1.5` |
| `CHAR` | `char` | `Char` | `string` of length 1, checked | `"a"` |
| `STRING` | `String` | `String` | `string` | `"text"` |
| `VECTOR2` | `Vector2` | `Vector2` | `Vec2 {x,y}` | `{"x":0,"y":0}` |
| `VECTOR3` | `Vector3` | `Vector3` | `Vec3 {x,y,z}` (exists) | `{"x":0,"y":0,"z":0}` |
| `VECTOR4` | `Vector4` (present in gdx 1.14.2) | `Vector4` | `Vec4 {x,y,z,w}` | `{"x":0,"y":0,"z":0,"w":0}` |
| `QUATERNION` | `Quaternion` | `Quaternion` | `Quat {x,y,z,w}` | `{"x":0,"y":0,"z":0,"w":1}` |
| `ROTATION` | **(verified convention)** Euler degrees in a `Vector3` with x = yaw, y = pitch, z = roll, the layout of Rotate By's "Yaw Pitch Roll" pin, `Transform.getLocalEulerAngles()` and the inspector. Stored and run as a quaternion (§3.6) | same | `Vector3` (same layout) | `{"yaw":90,"pitch":0,"roll":0}` (named keys, so the axis order cannot be misread) |
| `TRANSFORM` | new immutable `TransformValue` record (position, rotation, scale) — a value, **not** the live `Transform` | same class | `TransformValue` interface | object with `position`, `rotation`, `scale` |
| `COLOR` | `Color` | `Color` | `Rgba {r,g,b,a}` | `{"r":1,"g":1,"b":1,"a":1}` |
| `ENTITY` | `Entity` (nullable) | `Entity?` | `GameEntity \| null` (exists) | none |
| `COMPONENT:<class>` | that class | that class, nullable | the web component type **if the web runtime has it**, otherwise unsupported for `TYPESCRIPT` | none |
| `OBJECT[:<class>]` | that class / `Object` | same | **unsupported** (as today) | none |
| `ENUM:<Name>` | nested `enum` | nested `enum class` | string-literal union type (no TS `enum`, so the output stays erasable) | `"CONSTANT"` |
| `STRUCT:<Name>` | nested `record` | `data class` | `interface` plus a copy on assignment | object with the field values |
| `LIST<T>` | `List<T>` (`ArrayList`) | `MutableList<T>` | `T[]` | JSON array (only when `T` has literals) |
| `MAP<K,V>` | `Map<K,V>` (`LinkedHashMap`) | `LinkedHashMap<K,V>` | `Map<K,V>` (keeps insertion order, like `LinkedHashMap`) | JSON array of `{key,value}` |

Map keys are limited to `STRING`, `INTEGER` and enums because those are the only keys whose equality behaves the same on all three targets. TypeScript's `Map` compares vectors by reference, while Java compares them by value.

### 3.3 Value and reference semantics

- Vectors, quaternions, rotations, colours, transforms and structs are **values**. Storing one copies it (as `ValueType.copy` does today), so changing one variable never changes another. Generators must emit the copy. LibGDX vectors are mutable, so leaving the copy out is a real bug, not a style issue.
- `LIST` and `MAP` are **references** on every target. Assigning one shares it, and an explicit **Copy List** / **Copy Map** node makes a copy. This matches what all three languages do natively, so no hidden copies are needed.
- `ENTITY`, `COMPONENT` and `OBJECT` are references and may be null. Using a null one stops the node with a node-mapped runtime error, as the interpreter does today.

### 3.4 Conversions

- **Implicit (widening only):** `INTEGER → FLOAT` (exists today), `INTEGER → DOUBLE`, `FLOAT → DOUBLE`, and any `COMPONENT:<C>` → `OBJECT`.
- **(corrected)** `INTEGER → FLOAT` widens in Java's sense only: whole numbers above 2^24 (16,777,216) lose precision (for example, 16,777,217 becomes 16,777,216). It stays implicit because existing graphs rely on it (`TD-060`), and the validator should warn when a literal above 2^24 crosses it. `INTEGER → DOUBLE` and `FLOAT → DOUBLE` are exact.
- **Everything else needs an explicit conversion node**, for example "To Whole Number" (truncates toward zero on every target), "To Text", "Quaternion from Rotation", and "Char to Text".
- A wire between two types with no implicit conversion is a validation error. The error names both pins and the conversion node that would fix it.

### 3.5 Rollout

| Step | Types | Why this order |
|---|---|---|
| A (VS-M4) | `DOUBLE`, `CHAR`, `VECTOR2`, `VECTOR4`, `QUATERNION`, `ROTATION`, `COLOR`, `TRANSFORM`, `ENUM`, `COMPONENT` | These are fixed-shape types. They need new literals and mappings, but no generic pins. |
| B (later in VS-M4 or its own step) | `LIST`, `MAP`, `STRUCT` | Containers need generic pins (a "For Each" item pin typed by its list) in the validator, both editors and all generators. |

Every step changes `ValueType` (or the class that replaces it), `GraphSerializer`, both interpreters, all three generators (and the web's own two generators, `codegen.ts` and `codegenJvm.ts`), both validators and both editors' literal fields. A type is **not** listed as supported until all of those handle it and an equivalence test (§4) covers it.

### 3.6 Rotation convention (verified)

| Item | Rule |
|---|---|
| Coordinate system | Right-handed, Y up. The desktop uses LibGDX. The web sets `scene.useRightHandedSystem = true` and copies quaternion components unchanged (`SceneBuilder.ts`). |
| Units | Degrees, in graphs, the inspector and scripts |
| Axes | Yaw about +Y, pitch about +X, roll about +Z. Positive yaw turns forward (−Z) toward −X; positive pitch turns forward up. |
| Order | q = q_yaw · q_pitch · q_roll. This is LibGDX `Quaternion.setEulerAngles(yaw, pitch, roll)` and Babylon `Quaternion.RotationYawPitchRoll(yaw, pitch, roll)`. |
| Rotate By | Multiplies onto the current rotation: q = current · delta (LibGDX `mul`, Babylon `multiply`), so it turns the entity in its own frame. |
| Storage | Scene files store a quaternion `{x,y,z,w}`. The quaternion is the source of truth; Euler angles are a view of it. |
| Converting back | Quaternion → Euler is not unique (q and −q are the same rotation, and the result is ambiguous at pitch ±90°). It is a display conversion only and must never be stored and read back as the rotation. |

`RotationConventionTest` (desktop) and `rotationConvention.test.ts` (web) check five single- and combined-axis cases against one table of quaternions computed independently, plus the Rotate By order. No existing rotation behaviour changes.

## 4. Shared execution semantics

Interpreted and compiled execution must give the same results. These rules are stated once here, and each one gets an equivalence test that runs the same fixture graph through the desktop interpreter, generated Java, generated Kotlin, the web interpreter and generated TypeScript:

| Area | Rule |
|---|---|
| `INTEGER` arithmetic | 32-bit wrap. TypeScript emits `\| 0` and `Math.imul`. Integer division truncates toward zero. **Integer division by zero is a node error** on every target (Java throws; TypeScript must check, because JavaScript gives `Infinity`). |
| `FLOAT` arithmetic | **(verified gap)** Today the web interpreter and generated TypeScript compute in doubles; only the trig nodes and the Java method nodes call `Math.fround`. **(proposed)** Results of `+ − × ÷` and stores to `FLOAT` pins and variables are rounded to 32-bit float in TypeScript (`Math.fround`). That makes the four basic operations bit-identical with Java's `float`. Transcendental functions (`sin`, `cos`, `pow`) are equal only within 1e-6 relative, and the tests say so. |
| Float ÷ 0 | **(corrected)** Today **both interpreters stop** the Divide node with "Division by zero" (a node error), while generated Java, Kotlin and TypeScript divide as IEEE 754 does and give `Infinity`/`NaN`. `NumberToTextEquivalenceTest` records this divergence. **Approval required:** pick one rule. Recommended: the node error, because it is the behaviour users see in Play mode; generators then emit the check. |
| Number to text | **(verified)** Today's rule, `BuiltInNodes.formatNumber`, is copied verbatim into generated Java and Kotlin, and an equivalent exists in `nodes.ts` and the TypeScript generators:<br>• a finite whole value prints with no fraction;<br>• any other value prints with up to 3 decimals, rounding half away from zero, with trailing zeros and a trailing point removed;<br>• `Infinity`, `-Infinity` and `NaN` print by name;<br>• `-0.0` prints `0`.<br>The desktop interpreter, generated Java and generated Kotlin agree on all 23 fixture cases. The web interpreter and generated TypeScript agree with each other, but differ from the desktop on 6 cases, because they do not round to float32 first. **(proposed)** The canonical rule is today's rule applied to the value as a 32-bit float. Two recorded defects need approval to change: whole numbers of magnitude 2^63 or more saturate to `Long.MAX_VALUE`/`MIN_VALUE` on the desktop; and small negative values print `-0` on both sides. |
| Pure nodes | **(verified from the source)** A pure node is computed each time an input reads it (`GraphInstance.valueOf`). Results are kept only within that one evaluation, with no reuse across reads. Generators must not hoist or share pure results in a way that would change this (for example, for a pure node that reads a position that changed in between). |
| Endless loops | **(corrected)** The generators **refuse** graphs whose execution wires loop back, at generation time. The interpreter runs them and stops a chain after `MAX_NODES_PER_EVENT` (10,000) nodes. Generated code has no counter. **Not verified:** whether a bounded loop node (Repeat, For Each Entity) can pass 10,000 nodes in the interpreter while the generated code finishes it. If it can, that is a divergence to settle in VS-M4. |
| Errors | A failing node stops its own execution chain only, and the error names the node (today's interpreter rule). Generated code reports the node id through the source map (§5). **(verified gap)** Today the generators throw at the **first** problem, and "Cannot generate code for node type …" names the node **type**, not the node id. The §5 report has to replace this. |

## 5. Compiler pipeline and target compatibility

The pipeline lives in `editor-visualscript` (`GraphCompiler`), so no new module is needed (`AGENTS.md` §4). The generators stay in `engine-visualscript`.

| Stage (spec §5) | Where | Output |
|---|---|---|
| 1 Load | `GraphSerializer` (+ migration of v1/v2) | `Graph` |
| 2–4 Structure, definitions, connections | `GraphValidator` (exists, extended) | diagnostics |
| 5 Types | new type resolver: infers reroute and generic pins, applies §3.4 | typed graph |
| 6 Target compatibility | new: each `NodeType` declares the targets that implement it | diagnostics per target |
| 7 Intermediate representation | new: one block list per event and per function. Execution order is made explicit, pure-node expressions become trees, and reroutes are removed. | `GraphIr` |
| 8 Optimize | Constant folding of pure nodes whose inputs are all literals only. Unreachable nodes get a **warning** and are left out of the generated code. Nothing that can run is removed. | `GraphIr` |
| 9 Generate | the existing generators, moved to read `GraphIr` one backend at a time. **(verified)** There are **five** today: desktop `GraphCodeGenerator` (Java and Kotlin), desktop `GraphTypeScriptGenerator`, web `codegen.ts` (TypeScript) and web `codegenJvm.ts` (Java and Kotlin). The IR is defined on the desktop. The web generators either consume a shared IR description or stay as checked duplicates | source + **source map** (generated line range → node id) |
| 10 Compile | Java and Kotlin: `editor-core` compilers (`TD-019`). TypeScript: **not on the desktop** (owner decision 2026-12-06). The desktop report says "generated, not type-checked here". Shared fixture graphs are type-checked and run by `engine-babylon`'s `tsc --noEmit` and Vitest. | class files / diagnostics |
| 11 Validate artifacts | compiled class implements `ScriptComponent` and declares the expected events | diagnostics |
| 12 Register | the compiled script is bound to the entity in Play mode, like a hand-written script | runtime binding |

A **compilation report** is a list of diagnostics. Each diagnostic has:

- severity;
- a stable code;
- the target;
- the node id, and the pin or link when there is one;
- a message.

Compiler errors from `javac` and `kotlinc` are mapped back through the source map to the node that produced the line. When the generated line belongs to no node (a class header, say), the diagnostic says so, rather than pointing at a guessed node.

**Target compatibility table.** Each node type declares the targets that implement it: desktop interpreter, web interpreter, `JAVA`, `KOTLIN`, `TYPESCRIPT`. The table is generated into a checked-in JSON file, the way `javaMethodNodes.json` is today (`TD-065`). A test on each side fails when the table and the code disagree. The same table becomes the published "supported nodes and targets" document.

## 6. Method-node safety (`TD-060` amendment)

Owner decision 2026-12-06: **opt-in annotation**.

- A new annotation, `@GraphCallable`, lives in `engine-core`, the lowest module, so that engine classes in any module and project scripts can use it. A method or constructor becomes a node only when it carries the annotation.
- Third-party classes cannot be annotated, for example LibGDX's `Vector3`, `Quaternion` and `MathUtils`. Their exposed methods come from a checked-in **method list** that names each method (signature included), like the web subset file. A class name alone exposes nothing.
- `ClassCatalog` file format 2 (`graphs/classes.json`) adds `"exposure": "annotated"`. **New projects** (templates and New Game) are written with format 2.
- **Existing projects** keep format 1 and today's behaviour (every public method of the listed classes), so their graphs keep loading and running. The editor shows a notice and offers a one-step, undoable switch to format 2.
- After the switch, a node whose method is no longer exposed loads as an *unknown node*. The validator already reports those with their node id, so the graph does not run and nothing is silently dropped.
- Even with the annotation, the code does not run in a sandbox: method nodes still run as trusted code (`TD-019`). The annotation limits **what can be called**, not what the called code does. The documentation must keep saying so.

## 7. Custom nodes (outline for VS-M11)

- A **node library** is a Java or Kotlin class that implements `GraphNodeLibrary` and is named in the graph's `dependencies`. The editor loads it explicitly; there is no classpath scan.
- In `register(NodeRegistrar)`, the library declares each node:
  - a namespaced id;
  - its pins and their types;
  - its interpreter behaviour;
  - one emitter per target it supports (Java, Kotlin, TypeScript).
- A node with no emitter for a target is reported as unsupported for that target by the §5 check.
- **TypeScript custom nodes** are registered on the web side, in a module with the same node id and pin descriptor. The descriptor JSON is shared and checked on both sides, as `TD-065` does.
- Custom events and custom components use the same registrar. Every call goes through declared pins; there is no free-form reflection.

## 8. AI-assisted graphs (outline for VS-M12)

- `AgentTool`s in `editor-core/.../agent/tools` will create, edit, explain and validate graphs. Each edit goes through `GraphCommands`, so it is undoable.
- **Running a graph requires a validation report with no errors for the active target.** The report is computed by the same §5 stages that manual graphs use; there is no separate AI path. A graph that has not been validated since its last edit is refused by Play mode and by `GraphScriptComponent` binding.
- Write tools stay behind the existing approval gate (`A19`, blocked on `A18`). Read-only explain and validate tools do not depend on `A18`.
