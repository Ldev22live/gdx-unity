# UVSG v3 — technical review and implementation readiness

- **Date:** 2026-12-06
- **Reviewed:** [`specifications/uvsg-graph-v3.md`](../specifications/uvsg-graph-v3.md) (`TD-114`, `VS-M2`) against the code in `engine-visualscript`, `editor-visualscript`, `engine-scene` and `engine-babylon`.
- **Scope:** review, non-destructive tests, and corrections to the specification that the code supports. No production code was changed. No fixture or asset was rewritten.
- **Git:** HEAD `460ada3` at the start and the end. No stage, commit, push or other Git operation was performed. The owner's uncommitted V02–V08 work was left untouched.

**Statuses** used below: VERIFIED (shown by a test or read from the source), PROPOSED, NEEDS CORRECTION, BLOCKED, APPROVAL REQUIRED.

---

## 1. Overall assessment

The direction is sound and fits the codebase. The specification's main structural claims hold:

- one format on both sides;
- an interpreter plus generators;
- a pipeline that fits in `editor-visualscript`, which already depends on `editor-core` and `engine-visualscript`.

However, testing the specification against the 21 real graph files and against real execution showed that **several of its compatibility and semantics claims were wrong as written**. They are now corrected in the specification, each marked **(corrected)** or **(verified gap)**.

Three corrections are critical:

1. **No existing graph saves back byte-identical today** (0 of 21 on the desktop, 1 of 21 on the web). The graph content does survive.
2. **The interpreters and the generated code already disagree on float division by zero.**
3. **The web computes `FLOAT` in doubles.** As a result, 6 of 23 Number to Text cases differ between desktop and web.

All three need owner decisions before VS-M4 can write version 3. The recommendation is therefore **C** (§14).

## 2. Confirmed architectural decisions

| Decision | Status | Evidence |
|---|---|---|
| UVSG = `.graph` schema version 3; versions 1 and 2 stay readable | VERIFIED (direction; owner, 2026-12-06) | Both readers load all 21 files (`GraphFileCompatibilityTest`, `graphFileCompatibility.test.ts`) |
| Track runs beside V09 | VERIFIED (owner) | `TD-114` |
| Opt-in `@GraphCallable` method nodes for new projects | VERIFIED (owner, direction); details PROPOSED | Specification §6 |
| Generated TypeScript is checked in `engine-babylon`, not in Gradle | VERIFIED (owner) | `tsc --noEmit` and Vitest already run generated TypeScript (`codegen.test.ts`, new `semanticsNumberToText.test.ts`) |
| Pipeline lives in `editor-visualscript`; no new module | VERIFIED | `editor-visualscript/build.gradle` depends on `editor-core` (compilers, `TD-019`) and `engine-visualscript` (model and generators) |
| Rotation convention | VERIFIED | §4 |

## 3. Graph compatibility findings (critical)

Each check below loads all 21 tracked files (18 at version 1, 3 at version 2) and saves them in memory only. The saved desktop copies go to `engine-visualscript/build/graph-compatibility/` for inspection.

| # | Requirement | Desktop | Web | Status |
|---|---|---|---|---|
| 1 | v1 files readable | 18/18 | 18/18 | VERIFIED |
| 2 | v2 files readable | 3/3 | 3/3 | VERIFIED |
| 3 | Reading does not upgrade | No file is written at a higher version | same | VERIFIED |
| 3b | Version is kept | **`SandboxKick.graph` goes 2 → 1** (declares v2, uses no v2 feature) | same | NEEDS CORRECTION (spec §1.2 corrected: "never lower than read") |
| 4 | Unchanged save gives the original text | **0 of 21** | **1 of 21** (`Greeter.graph`) | **BLOCKED** (needs owner approval, §12) |
| 4b | Unchanged save keeps the graph's content | 21/21 at float precision, except 3b | 21/21 exactly, except 3b | VERIFIED |
| 4c | Saving twice is stable | 21/21 | not tested | VERIFIED (desktop) |
| 5 | Unknown keys retained | **Dropped** (top-level and per node) | **Dropped** | NEEDS CORRECTION (pre-existing gap against the `TD-106`/`TD-112` lossless rule; spec §1.3 marked) |
| 6 | v3 fields only when required | No v3 exists yet; the write-lowest-version logic exists on both sides | same | PROPOSED |
| 7 | Desktop and web interpret the same graph consistently | Same content read (4b). Execution agrees within a tolerance only: the existing trajectory replays allow 0.1 scene units "because the web does its sums in doubles"; Number to Text differs on 6/23 cases (§5) | | NEEDS CORRECTION (§6) |

**Why the text changes.** None of the 21 files was written by the current desktop serializer:

- the samples came from Python generators (`tools/make_collector_graph.py` and others: `json.dump(indent=2)`, floats such as `120.0`);
- `FunctionsDemo.graph` is laid out by hand;
- the desktop writer (`JsonValue.prettyPrint`) uses tabs and puts small objects on one line;
- the desktop writes floats widened to double (`Hop.graph` `0.8` → `0.800000011920929`; also `CollectorPlayer.graph`);
- the web writer (`JSON.stringify`, 2 spaces) turns `120.0` into `120`.

**When it happens.** The desktop's explicit **Save** writes even when the document is not dirty (`GraphEditorPanel.save`), and so does "generate code", which saves first. Only `saveIfDirty` skips an unedited graph.

**Required outcome not met:** the specification asks that all 21 files save back unchanged, and today none does on the desktop. Two routes exist:

- **(a)** A format-preserving writer. Hand-laid-out files make this impractical.
- **(b) Recommended:** one canonical layout for both writers (2-space JSON; floats as the shortest text that reads back as the same 32-bit float; key order as today), Save skipping clean documents, and a **one-time normalization of the 21 files** to that layout. Route (b) rewrites tracked assets and therefore needs owner approval. After it, both tests require 21/21 byte identity.

## 4. Rotation convention findings

| Item | Finding | Status |
|---|---|---|
| Representation | `Transform` stores a `Quaternion` (local and world); scene files store `rotation {x,y,z,w}` (`SceneSerializer`) | VERIFIED |
| Handedness | Right-handed, Y up. The web sets `useRightHandedSystem = true` (`SceneBuilder.ts:246`) and copies the components unchanged | VERIFIED |
| Axes and units | Degrees; yaw about +Y, pitch about +X, roll about +Z. Positive yaw turns −Z toward −X; positive pitch turns forward up | VERIFIED |
| Order | q = q_yaw · q_pitch · q_roll (LibGDX `setEulerAngles` = Babylon `RotationYawPitchRoll`) | VERIFIED |
| Euler layout | `Vector3` with x = yaw, y = pitch, z = roll: `Transform.getLocalEulerAngles`, the inspector row, the Rotate By "Yaw Pitch Roll" pin, and web `toYawPitchRoll` | VERIFIED |
| Rotate By | current · delta on both sides (`Transform.rotate`, `GameEntity.rotate`): a turn in the entity's own frame | VERIFIED |
| Camera | Web `CameraRig`: yaw 0 looks along −Z, positive yaw turns left, positive pitch looks up. This agrees with the right-hand rule | VERIFIED (from the source) |
| Terrain | `engine-terrain` has no rotation (heightmap on the XZ plane) | VERIFIED (from the source) |
| Spec | The earlier `ROTATION` literal `{"pitch","yaw","roll"}`, the "to confirm" note and the mapping are replaced by specification §3.6: named keys `{"yaw","pitch","roll"}`, the quaternion as the source of truth, Euler for display only | NEEDS CORRECTION → corrected |

**Tests.** `RotationConventionTest` (desktop, 4 tests) and `rotationConvention.test.ts` (web, 4 tests) check one independently computed table: yaw 90, pitch 90, roll 90, (30, 45, 60) and (−120, 10, 200), compared up to sign. Both also check the forward axis, the Euler read-back and the Rotate By order. No rotation behaviour was changed.

## 5. Number to Text findings

There are five implementations: the desktop interpreter `BuiltInNodes.formatNumber`, which is copied verbatim into generated Java and Kotlin; the web `nodes.ts` `formatNumber`; and identical code in `GraphTypeScriptGenerator`, `codegen.ts` and `codegenJvm.ts`.

| Input | Desktop (float) | Web (double) | Note |
|---|---|---|---|
| 0, −0.0, 3, −3 | `0`, `0`, `3`, `-3` | same | |
| 2.5, 0.1, 1/3 | `2.5`, `0.1`, `0.333` | same | up to 3 decimals, trailing zeros removed |
| 0.0625, −0.0625 | `0.063`, `-0.063` | same | ties round away from zero on both |
| 2.0005 | `2` | `2.001` | float32 rounding |
| 1.2345 | `1.235` | `1.234` | float32 rounding |
| 123456.7 | `123456.703` | `123456.7` | float32 rounding |
| 16777217 | `16777216` | `16777217` | float32 rounding |
| 1e20, −1e20 | `9223372036854775807`, `-9223372036854775808` | `100000000000000000000`, `-100000000000000000000` | **desktop defect**: `(long)` saturates |
| −0.0004 | `-0` | `-0` | **defect on both** |
| Infinity, −Infinity, NaN | by name | by name | |

Findings:

- On the desktop, the interpreter, generated Java and generated Kotlin print identical text for all 23 fixture cases. **VERIFIED.**
- On the web, the interpreter and generated TypeScript print identical text. They differ from the desktop on **6 of 23** cases, all caused by doubles instead of float32. **VERIFIED.**
- Given `Math.fround(value)`, the web formatter matches the desktop on every case below 2^63. **VERIFIED.**
- **Canonical rule (PROPOSED):** today's rule applied to the value as a 32-bit float, written once in the specification (§4). Changing either recorded defect alters what existing games print, so each needs **APPROVAL REQUIRED** and must change on both sides together.

**Fixtures** (shared by both sides): `engine-visualscript/src/test/resources/semantics/number-to-text.graph` and `number-to-text.expected.json`.

**Tests:**

- `NumberToTextEquivalenceTest` (desktop interpreter, Java, Kotlin);
- `NumberToTextFormatTest` (special values and the recorded defects);
- `semanticsNumberToText.test.ts` (web interpreter and generated TypeScript). It pins the 6 divergences as an exact list.

## 6. Interpreter and compiler equivalence findings

| Rule | Today | Status |
|---|---|---|
| Number to text | §5 | VERIFIED on the desktop (3 paths); **divergent** on the web (6/23) |
| Float ÷ 0 | **Both interpreters stop with a node error; generated Java/Kotlin/TypeScript give `Infinity`/`NaN`.** The specification claimed IEEE on every target | NEEDS CORRECTION → corrected; **APPROVAL REQUIRED**. Recommended: the node error everywhere, with generators emitting the check |
| Float precision | The web uses doubles except in the trig and method nodes (`Math.fround`); the desktop uses floats | NEEDS CORRECTION (spec §4 marked) |
| 32-bit integers, integer ÷ | No integer arithmetic node exists (INTEGER comes only through method nodes) | PROPOSED; nothing to verify yet |
| Pure nodes | Computed on each read, no reuse across reads (`GraphInstance.valueOf`) | VERIFIED (from the source); spec corrected |
| Loops | Generators **refuse** execution cycles; the interpreter stops a chain at 10,000 nodes; generated code has no counter. The spec's "same counter in generated code" was wrong | NEEDS CORRECTION → corrected. Bounded loop nodes beyond 10,000: not verified |
| Vector, rotation, comparison | Rotation order verified (§4). The existing `GraphCodeGeneratorTest` and `codegen.test.ts` compare position and yaw within 1e-3 (desktop) and 6 digits (web) | VERIFIED within tolerance; per-rule shared graphs not yet written |
| Type conversions | Only INTEGER → FLOAT exists, and it loses precision above 2^24 | Spec corrected (§3.4) |

**The specification's requirement:** every rule has one shared graph run through the interpreter, Java, Kotlin and TypeScript. That is done **only for Number to Text** (plus the divide-by-zero characterization). The rest is VS-M4 work, and it cannot pass until the float-precision and divide-by-zero decisions are made.

**Proposed tolerances:**

- exact equality for text, booleans and integers;
- exact float equality for + − × ÷ once the web rounds to float32;
- 1e-6 relative for transcendental functions;
- for positions after many frames, the existing 1e-3 until the web rounds to float32, then exact.

## 7. Type mapping findings

| Type | Finding | Status |
|---|---|---|
| BOOLEAN, STRING | Map cleanly on all three | VERIFIED (existing generators) |
| INTEGER | JVM `int` wraps; TypeScript `number` needs `\| 0`/`Math.imul` emitted. No integer arithmetic exists yet | PROPOSED |
| FLOAT | TypeScript has no float32 type; exactness needs `Math.fround` at every result and store | NEEDS CORRECTION (today's web differs) |
| DOUBLE, CHAR | Representable; CHAR in TypeScript needs a length-1 check | PROPOSED |
| VECTOR2/3/4, QUATERNION, COLOR | `Vector4` is present in gdx 1.14.2; TypeScript uses plain interfaces; copies on store are needed because LibGDX vectors are mutable | PROPOSED |
| ROTATION | Corrected per §4 | VERIFIED convention |
| TRANSFORM | Must be a value type (`TransformValue`), not the live `Transform`, which belongs to its entity (`Transform(Entity)` is package-private) | PROPOSED (confirmed necessary) |
| ENTITY | Nullable on all three (`Entity`, `Entity?`, `GameEntity \| null`) | VERIFIED (generators) |
| COMPONENT | Web support only for components the web runtime has (`components.ts`) | PROPOSED |
| OBJECT | Java/Kotlin only; the TypeScript generator refuses it | VERIFIED |
| LIST (Array) and MAP (Dictionary) | Merging is consistent: TypeScript cannot tell them apart. Map keys limited to STRING/INTEGER/ENUM because TypeScript `Map` compares objects by reference | PROPOSED |
| ENUM, STRUCT | Representable; TypeScript uses string unions and interfaces | PROPOSED |

**No type is unrepresentable.** FLOAT and INTEGER are representable in TypeScript only with emitted rounding; without it, they produce silent language-specific behaviour.

## 8. Module architecture assessment

The 12 pipeline stages fit `editor-visualscript` without a new module. **VERIFIED** (dependencies).

**Restructuring risk:**

- There are **five** generators: desktop Java/Kotlin, desktop TypeScript, web TypeScript and web Java/Kotlin.
- Moving them onto an IR is the largest change.
- Recommended: introduce the IR on the desktop and move one backend at a time, each behind its existing equivalence tests. The web's two generators stay as duplicates that shared fixture tests check (the pattern of `TD-065`).

**Error reporting gap.** Generators stop at the first problem, and "Cannot generate code for node type X" names the node type, not the node id. The compilation report in specification §5 replaces this. **VERIFIED** gap.

**Debug metadata and dependency management** do not exist yet. The schema proposals do not conflict with the code. **PROPOSED.**

## 9. TD-114 approval status

| Part | Status |
|---|---|
| UVSG = `.graph` v3, v1/v2 readable, lowest-version writing | Approved (owner, 2026-12-06) |
| Track beside V09 | Approved |
| Opt-in method nodes (amends `TD-060`) | Approved in direction; registration details APPROVAL REQUIRED |
| TypeScript checked in `engine-babylon` | Approved |
| Schema keys (specification §2) | PROPOSED |
| Type descriptors and mappings (§3) | PROPOSED |
| Rotation convention (§3.6) | VERIFIED as today's behaviour; recording it changes nothing. Confirmation requested |
| Shared semantics (§4): float32 on the web, divide-by-zero rule, Number to Text defects | **APPROVAL REQUIRED** |
| One canonical layout + one-time normalization of the 21 files | **APPROVAL REQUIRED** |

`TD-114` stays partially approved. `AGENTS.md` (which lists `TD-001`–`TD-113` as binding) was not changed.

**Conflicts with binding decisions**, recorded here and not resolved:

- **`TD-112` / `TD-106`:** they require lossless preservation of unknown data in existing formats, including `.graph`. Both `.graph` readers drop unknown keys today. This is a pre-existing deviation, not caused by `TD-114`; version 3 closes it.
- **`TD-045`:** it accepted desktop↔web graph portability with numeric tolerance (the replays allow 0.1 units). The specification's exact equivalence is stricter. Making the web round to float32 changes web behaviour for existing games slightly. It needs approval and is not a silent change.

## 10. Risks

1. Normalizing the 21 files touches tracked assets and the embedded graphs in generated sources (`GraphSourceEmbed` base64). Re-generated sources would differ as text.
2. Float32 rounding on the web changes the existing web trajectories within today's 0.1 tolerance. The recorded trajectories (`collector`, `runner`) must still pass.
3. Five generators drifting apart while the IR is introduced.
4. The divide-by-zero decision changes either what generated scripts do or what the interpreter does, for existing projects.
5. An unrelated, pre-existing web failure exists: `v08ValleyRoundTrip.test.ts` step v1. Its recorded interop fixture (`fixtures/contract-v1/interop/v1-valley-web/terrains/ReferenceValley64.terrain`, written 12:02) is older than `assets/terrains/ReferenceValley64.terrain` (rewritten 12:26). Both files are untracked V07/V08 work from before this review. Not touched here.

## 11. Recommended corrections (applied to the specification)

The following were corrected or marked in the specification:

- §1.2: "never lower than read"; the byte-identical claim replaced by the real state and route (b).
- §1.3: unknown keys are a verified gap.
- §3.2 and the new §3.6: the rotation convention.
- §3.4: INTEGER → FLOAT loses precision above 2^24.
- §4: float precision, divide by zero, Number to Text, pure nodes, loops and errors corrected.
- §5: the five generators.

Everything still unapproved stays marked **(proposed)**.

## 12. Decisions needed from the owner

1. Route (b) for byte identity: one canonical layout, Save skipping clean documents, and a one-time normalization of the 21 tracked `.graph` files.
2. Float division by zero: node error everywhere (recommended), or IEEE everywhere.
3. Make the web round `FLOAT` to float32 (recommended; required for exact equivalence).
4. Fix the two Number to Text defects (saturation at 2^63 and `-0`) on both sides, or keep them as specified behaviour.
5. Review the proposed schema keys and type mappings (specification §2–§3).

## 13. Tests and results

| Suite | Before | After | Result |
|---|---|---|---|
| `:engine-visualscript:test` | 93 | 107 (+14) | 107 passed, 0 failed |
| `:editor-visualscript:test` | 94 | 98 (+4) | 98 passed, 0 failed |
| `engine-babylon` Vitest (whole suite) | 600 | 613 (+13) | 612 passed, **1 failed (pre-existing, §10.5)** |
| `engine-babylon` `tsc --noEmit` | — | — | exit 0 |

The Gradle command was `./gradlew :engine-visualscript:test :editor-visualscript:test --continue` (exit 0). Counts were read from `build/test-results/test/*.xml`.

**New tests** (all non-destructive):

- `GraphFileCompatibilityTest` (6);
- `RotationConventionTest` (4);
- `NumberToTextFormatTest` (4);
- `NumberToTextEquivalenceTest` (4);
- `graphFileCompatibility.test.ts` (5);
- `rotationConvention.test.ts` (4);
- `semanticsNumberToText.test.ts` (4).

The compatibility and semantics tests pin today's gaps as **exact lists**. They pass now, and fail both when a new difference appears and when a gap is fixed, so each fix must shrink its list. The target for VS-M4 is that every list is empty.

## 14. Implementation readiness

**Recommendation: C — BLOCKED BY TECHNICAL DECISIONS.**

The critical compatibility requirement, that all 21 graphs save back unchanged, cannot be met without the owner approving a one-time normalization (§12.1). Exact interpreter/compiler equivalence cannot be met without the float-precision and divide-by-zero decisions (§12.2–3). Full implementation must not start until these are answered.

**Not blocked**, and could start on the owner's go-ahead, because none of it changes existing behaviour:

- the "never lower than read" version rule;
- keeping unknown keys on both sides (closes the `TD-112` deviation);
- writing floats as their shortest float text on the desktop;
- the compilation report naming node ids.
