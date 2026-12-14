# VS-M2 — UVSG schema and type system design

- **Date:** 2026-12-06
- **Request:** the owner's specification "Universal Visual Scripting and Multi-Language Compiler", step M2: "Design UVSG schema and type system".
- **Scope:** design and documentation only. No code, test or asset was changed.
- **Git:** HEAD `460ada3` at the start and the end. No stage, commit, push or other Git operation was performed. The many uncommitted changes already in the working tree (V02–V08 work, listed in [`agent-handover.md`](../agent-handover.md) §2) were not touched.

## 1. Owner decisions (2026-12-06)

These are the answers to the four open questions in [`vs-m1-visual-scripting-audit.md`](vs-m1-visual-scripting-audit.md) §4:

| Question | Answer |
|---|---|
| UVSG format | `.graph` schema version 3, recorded as `TD-114` |
| Roadmap placement | beside `V09` |
| Method-node safety (`TD-060`) | opt-in annotation for new projects |
| Where generated TypeScript is checked | in `engine-babylon` (`tsc --noEmit`, Vitest) |

The type-system order was not asked. The audit's recommendation (fixed-shape types first, containers and structs second) is used in the specification §3.5 and can be changed at review.

## 2. Deliverables

| Deliverable | Where |
|---|---|
| Version-3 schema, type system, target mappings, shared semantics, compiler pipeline, target-compatibility table, `TD-060` amendment, custom-node and AI outlines | [`specifications/uvsg-graph-v3.md`](../specifications/uvsg-graph-v3.md) |
| Decision record | `TD-114` in [`technical-decisions.md`](../technical-decisions.md) |
| Task list and roadmap entries | `VS-M2`..`VS-M12` in [`todo-list.md`](../todo-list.md) §10; [`milestone-roadmap.md`](../milestone-roadmap.md) §5 |

## 3. Acceptance criteria for M2

| Criterion | Met | Evidence |
|---|---|---|
| Schema covers every UVSG field the spec lists (§1: id, name, version, engine version, targets, nodes, pins, connections, variables, functions, events, dependencies, types, debug metadata) | Met (design) | Specification §2. Pins come from node definitions, as today, and are not repeated in the file |
| Schema is versioned, and existing projects stay loadable | Met (design) | Specification §1: v1/v2 read on both sides, write-lowest-version rule, unknown keys preserved |
| Type system covers the spec's 22 types with Java, Kotlin and TypeScript mappings | Met (design) | Specification §3. Array/List and Map/Dictionary are each merged into one type, for the reasons stated there |
| Implicit conversions limited; unsupported types reported per target | Met (design) | Specification §3.4 and §5 |
| Same semantics for interpreter and compiled code | Met (design) | Specification §4, with one equivalence test per rule |

The facts the design depends on were checked against the repository on 2026-12-06:

- `ValueType` has 7 types;
- `GraphSerializer.SCHEMA_VERSION` is 2, and the web reader rejects versions above 2;
- the tracked `.graph` files are 21: 18 at version 1 and 3 at version 2;
- `com/badlogic/gdx/math/Vector4.class` is present in `gdx-1.14.2.jar`;
- `projectVersion=1.0.0` is set in `gradle.properties`;
- `ClassCatalog.FORMAT_VERSION` is 1, and its Javadoc says it is "not a sandbox";
- the desktop graph editor has no node groups (the "group" matches are scene2d containers) and edits one graph at a time (no tabs).

## 4. Tests

None were run, because no code changed. Test counts are therefore unchanged from the baseline in [`project-status.md`](../project-status.md).

## 5. Open points for owner review

1. The details of the schema and type system (specification §2–§3) are **Proposed** until you review them.
2. `ROTATION` is planned as Euler degrees. VS-M4 must confirm the axis order against `Transform` before any file stores one.
3. The current behaviour of "text from number" and of pure-node reuse is not yet pinned down by tests. VS-M4 records both first; the shared semantics in specification §4 then follow whatever they show.
4. `AGENTS.md` still says decisions `TD-001`–`TD-113` are binding. I did not edit that line, because `TD-114` is only partly approved.

## 6. Next step

`VS-M3`: the editor work (comments, groups, reroute nodes, copy/paste/duplicate, multiple graph tabs). It needs an explicit go-ahead (`AGENTS.md` §10).

M3 has to save comments and groups, but those live in the version-3 `annotations` key. M3 can therefore build the editor features in memory and leave saving them for M4, or M4 can come before M3 so the format exists first. **Recommended: do M4 (version-3 serialization and validation, on both desktop and web) before M3**, so that nothing built in the editor is lost when the graph is saved.
