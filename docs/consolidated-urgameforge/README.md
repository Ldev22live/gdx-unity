# urGameForge — Authoritative Documentation

Welcome to the single authoritative documentation directory for **urGameForge** (formerly Forgeroom / GdxUnity; repository `gdx-unity`).

All legacy roadmaps, duplicated progress notes, and agent-specific handovers have been consolidated here. Future coding agents (Antigravity, Claude Code, Codex, Windsurf, and others) and human contributors must use this directory as the sole source of truth for project status, milestones, technical decisions, and active tasks.

---

## Mandatory Agent Startup Sequence

Before modifying code or starting a milestone, read in this order:

1. Root engineering rules: [`AGENTS.md`](../../AGENTS.md)
2. This index: [`README.md`](README.md)
3. Current verified status: [`project-status.md`](project-status.md)
4. Active operational tasks: [`todo-list.md`](todo-list.md)
5. Shared agent handover: [`agent-handover.md`](agent-handover.md)
6. Target milestone section in [`milestone-roadmap.md`](milestone-roadmap.md) and any binding records in [`technical-decisions.md`](technical-decisions.md)

Do **not** scan the entire documentation tree on every task, and do **not** create competing roadmaps or agent-specific handovers.

---

## Core Documents

| Document | Purpose |
|---|---|
| [`project-status.md`](project-status.md) | Verified current checkpoint (`V01` implemented & integrated), test baseline, and honest status classifications |
| [`todo-list.md`](todo-list.md) | Primary operational task list with stable IDs, priorities, dependencies, and acceptance targets |
| [`milestone-roadmap.md`](milestone-roadmap.md) | Unified authoritative roadmap reconciling `V00`–`V09`, `A00`–`A21`, and historical Phase 0–20 / R0–R10 / MC / UI tracks |
| [`agent-handover.md`](agent-handover.md) | Single shared handover for all coding agents (checkpoint, working tree, blockers, next task) |
| [`project-vision.md`](project-vision.md) | Authoritative product vision, desktop vs. web scope, and strict boundary from UrConnex / unrelated projects |
| [`architecture.md`](architecture.md) | Verified technology stack, 24 Gradle modules + `engine-babylon`, rendering, physics, persistence, and integration boundaries |
| [`technical-decisions.md`](technical-decisions.md) | Consolidated register of `TD-001`–`TD-116` with binding approvals (`TD-112`, `TD-113`, `TD-115`, `TD-116`), supersessions, and compatibility rules |
| [`feature-matrix.md`](feature-matrix.md) | Desktop vs. web feature matrix with automated verification, manual verification status, and limitations |
| [`development-guidelines.md`](development-guidelines.md) | Coding conventions, ECS/command/resource/physics/AI architecture rules, and Git governance |
| [`testing-strategy.md`](testing-strategy.md) | Unit, integration, desktop smoke, Babylon Vitest/Playwright E2E, performance baselines, and manual verification rules |
| [`known-issues.md`](known-issues.md) | Active pre-existing test failures, deferred V01 polish, broken `engine-web` TeaVM build, technical debt, and external blockers |
| [`build-and-deployment.md`](build-and-deployment.md) | Verified Gradle, `installDist`, Windows jpackage, Babylon Vite/Playwright, and VPS deployment notes |
| [`documentation-migration.md`](documentation-migration.md) | Complete traceability ledger of every audited document, disposition, preserved evidence, and test-fixture retention exceptions |

## Subdirectories

| Directory | Contents |
|---|---|
| [`specifications/`](specifications/) | Shared project contract JSON schemas (`contracts/`), Asset Library guide, Performance Baselines guide, AI Agent architecture reference, ADR template |
| [`milestones/`](milestones/) | Detailed milestone guides and foundational manual smoke-test checklists (e.g., `v01-v09-visual-transformation.md`, `milestone-6-transform-gizmos.md`, `phase-15-3d-physics.md`) |
| [`reports/`](reports/) | Preserved authoritative milestone verification reports (`v00-visual-baseline-audit.md`, `v01-shell-and-branding.md`, `alpha-a00`–`a15`, `m9-4`–`m9-6`, `ui-m8`, `m7a-6`, `mc-2`–`mc-4`) |
| [`evidence/`](evidence/) | Visual target references (`ui/`), live desktop/web captures (`v00/`, `v01/`, `alpha-a14/`), Windows performance baseline (`performance/`), and preserved third-party license/attribution notices (`licenses/`) |
| [`pseudocode/`](pseudocode/) | Concise architectural pseudocode for core engine lifecycle, Play Mode isolation, transform hierarchy, and `TD-113` rendering pipelines |

---

## Test-Bound Compatibility Files Outside This Directory

A small set of legacy files remain in `docs/` strictly because existing automated tests or Gradle build scripts read/write their exact paths (and source code was intentionally not modified during documentation consolidation). See [`documentation-migration.md`](documentation-migration.md) §2 for the full list of compatibility exceptions.
