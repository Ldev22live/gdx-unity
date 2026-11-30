# urGameForge — Development Guidelines

Operational engineering standards distilled from [`AGENTS.md`](../../AGENTS.md) and approved technical decisions.

---

## 1. Repository Boundaries & Git Safety (Non-Negotiable)

- **Repository scope:** Work strictly inside `C:\Users\lorean.devries\Documents\playground\gdx-unity`. Never read, search, copy from, or modify unrelated local projects (Weskaap, Pulse for Processing, UrConnex) or unrelated root roadmaps (`UCX-AI-roadmap.md`, `urconnex-ai-agent-roadmap.md`).
- **Git safety:** Never run `git add`, `git commit`, `git amend`, `git push`, `git reset`, `git rebase`, `git clean`, `git stash`, `git checkout`, or branch creation/switching unless explicitly authorized in the current task.
- **Preserve user work:** Run `git status` before editing; never discard or overwrite uncommitted changes. Record starting and ending `git rev-parse --short HEAD` in every milestone report.
- **Governance approval gates:** Require explicit owner approval before:
  - Creating or deleting Gradle modules (`settings.gradle`) or removing `core/`/`lwjgl3/`
  - Upgrading dependency versions or adding new dependencies
  - Changing or overriding any approved `TD-xxx` in [`technical-decisions.md`](technical-decisions.md)
  - Downloading third-party assets or modifying `assets/licenses/`
  - Deploying to external infrastructure

---

## 2. Module & Architecture Rules

- **Strict layering:** Engine modules (`engine-*`) must **never** depend on editor modules (`editor-*`). Put all testable editor logic in `editor-core` (or feature `editor-*` modules); keep `editor-desktop` thin (UI and OpenGL glue only).
- **No template leakage:** Do not add code to `core/` or `lwjgl3/` (excluded from `settings.gradle`).
- **ECS & Serialization:** New components extend `BaseComponent`, implement a `ComponentSerializer` registered in `GameComponentSerializers` (`ComponentSerializerRegistry`), and add clone + round-trip test coverage (`ComponentCloningAndSerializationCoverageTest`). Preserve unknown components/fields per `TD-106`.
- **Undoable Mutations (`TD-018`):** All scene edits must go through `EditorCommand` (or `ChangeScenarioCommand` / `SceneSnapshotCommand`). UI code must never mutate scene state directly.
- **Resource Ownership (`TD-008`):** Every `Disposable` has one owner (prefer `ResourceManager`). `dispose()` must be idempotent, null out references, continue disposing remaining resources on error, and throw `ResourceDisposalException` with suppressed causes (do not copy legacy swallowing in `SceneRenderer2D`/`SceneRenderer3D`).
- **Rendering:** Stay on LibGDX facilities (`ModelBatch`, `Environment`, `ShapeRenderer`, `SpriteBatch`, `gdx-gltf`). No Vulkan/custom native backend without an approved feasibility study.
- **Gizmos (`TD-016`):** Pure headless math in `TransformGizmoMath`, rendering in `TransformGizmoRenderer`, drag deltas relative to `TransformSnapshot`, hit-test before picking, one `ChangeTransformCommand` per drag, distance-scaled handles in perspective 3D views.
- **Physics (`TD-028`, `TD-048`, `TD-049`):** Box2D for 2D; Jolt behind `PhysicsBackend3D` inside `engine-physics` only. Never import Jolt types outside `engine-physics`. Create Jolt backend only when `PhysicsSystem3D.isUsedBy(scene)` is true. Walking 3D characters use `CharacterController3DComponent` exclusively (never combined with `RigidBody3DComponent` or 3D colliders).
- **Scripting (`TD-019`):** Java and Kotlin scripts extend `ScriptComponent`, bound via `EntityScriptBindingComponent`, compiled in `editor-core`.
- **AI Automation:** Expose editor actions as `AgentTool` implementations in `editor-core/.../agent/tools` returning structured `AgentToolResult.success/failure`.

---

## 3. Java & TypeScript Coding Conventions

- **Naming:** `PascalCase` types, `camelCase` members, `UPPER_SNAKE_CASE` constants. Name things for what they are.
- **No magic numbers:** Promote tuning constants to named constants with a concise Javadoc comment.
- **Clean imports:** Use explicit imports; avoid inline fully qualified class names.
- **Input validation:** Validate public API arguments with `Objects.requireNonNull(x, "x cannot be null")` or `IllegalArgumentException` naming the offending value.
- **No silent fabrication:** Never swallow exceptions with empty `catch` blocks or fabricate fake results (e.g., returning a made-up ray when no camera exists). Fail loudly or return an explicit empty/none value.
- **Javadoc:** Document every public engine API, scripting API, `AgentTool`, and extension point.
- **Hot-path hygiene:** Avoid per-frame heap allocations inside `render`/`update` paths in new code.

---

## 4. Honesty & Documentation Standards

- **Status words:** Strictly distinguish **Implemented** (code + automated tests), **Integrated** (reachable in app), and **Validated** (verified by a human on the stated platform). Automated screenshots never count as human validation; mark interactive checks **Manually Not Verified** until a human executes them.
- **Repository-relative links:** Always use relative paths inside Markdown docs (never `file:///C:/...`).
- **Milestone completion checklist:** Every milestone report in `reports/` must include:
  1. Acceptance criteria table (MET / NOT MET / BLOCKED + evidence)
  2. Exact commands run, exit codes, and per-module test counts (before & after)
  3. Classification of pre-existing failures vs. regressions
  4. Diff review confirming zero unrelated changes
  5. Updates to `project-status.md`, `todo-list.md`, `milestone-roadmap.md`, `feature-matrix.md`, and `agent-handover.md`
  6. Known limitations, manual verification checklist, and next steps
  7. Explicit Git safety statement (`HEAD` before & after, no commit/push)
- **Stop after each milestone:** Wait for explicit user instruction before starting the next milestone.
