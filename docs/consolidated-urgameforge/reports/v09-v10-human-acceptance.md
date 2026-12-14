# V09 + V10 — Human Acceptance Report (for the owner)

- **Date prepared:** 2026-12-07 (refreshed 2026-12-08 pre-5pm walkthrough), HEAD `460ada3` (nothing committed)
- **Purpose:** consolidated 5pm session runbook for the owner's human acceptance walkthrough of **V09** (`V09-M01`..`M13`), **A15** ([`a15-v09-acceptance-walkthrough.md`](a15-v09-acceptance-walkthrough.md)), **`A09-M01`**, and **`V10-003-M`**. Every manual row remains **Manually Not Verified / OPEN**; no agent has marked any manual check passed or accepted.
- **Background:** [`v09-visual-functional-performance-acceptance.md`](v09-visual-functional-performance-acceptance.md), [`v10-release-readiness-editor-stabilisation.md`](v10-release-readiness-editor-stabilisation.md), [`a10-desktop-performance-investigation.md`](a10-desktop-performance-investigation.md), [`a15-v09-acceptance-walkthrough.md`](a15-v09-acceptance-walkthrough.md).

## 1. What automation already shows (so the walkthrough can focus on what only a person can judge)

| Area | Automated evidence | Result |
|---|---|---|
| Java, 24 modules | V10 clean-machine full rerun + 2026-12-08 pre-walkthrough wrap-up (`engine-scene` 278, `engine-render` 241, `editor-core` 710, `editor-desktop` 268) | **2,824 tests, 0 failures, 1 expected Windows POSIX skip** |
| Web (`engine-babylon`) | `tsc --noEmit`, Vitest (61 files) | **0 TS errors; 617/617 passed** |
| Web in Chromium | Playwright (`v05`, `v06`, `v07`, `v08` ×2, `worldJourney`, `v10Captures`) | **All 7 specs passed** (clean-machine rerun 2026-12-07, V10 report §9.4) |
| Project → Play workflow on the valley | `V10EditorWorkflowTest` | terrain, placement, move/rotate/delete, property, players, ownership, rule, save, reopen, Play: all persist |
| Crash-safe saves & Windows path safety | `AtomicFilesTest`, `TerrainFilesTest`, `EditorStateTest`, `ProjectContractTest` | scene & terrain replaced atomically; `: * ? " < > \|` in scene text saves safely |
| Pre-5pm defect wrap-up (2026-12-08) | `RulesPanelCompactLayoutTest`, `EditorProjectStartSceneTest`, `SceneRenderer2DTest`, `SceneSemanticDiffTest`, `v08StudioShell.test.ts` | Compact vertical `STUDIO` `RulesPanel` (fixes Known Issue #20 clipping), `--project` auto-opens `startScene` (`O2`), Web Play refreshes `"64 × 64"` map size (`V10-OBS-001`), 2D water flow diff normalized (`V08-003`), `SceneRenderer2D` `TD-008` disposal (`ENG-001`) |
| Desktop ↔ web valley contract journey | `ValleyJourneyInteropTest` (2/2), `valleyJourney.test.ts` (2/2), `ValleyRoundTripInteropTest`, `v08ValleyRoundTrip.test.ts` | Byte-deterministic `vj1`–`vj4` pass; browser UI project-folder open remains **`D-W1`** (tracked for Phase 2 `WEB-003`) |

## 2. Measured performance (`TD-115` Approved 2026-12-07; Subjective Check in `V09-M12`)

- **Controlled AC-power measurement (A10 investigation, 2026-12-07 18:00 UTC, 5+ GB free RAM, Chrome closed, `1280 × 720` default `MEDIUM`):**
  - Reference Valley (`samples/reference-valley-64-3d.json`): **`11.73 ms` mean (~85.3 FPS), `14.68 ms` p95 (~68.1 FPS)**.
  - **Approved `TD-115` Budget:** **`mean ≤ 16.7 ms` (60 FPS), `p95 ≤ 20.0 ms`** at `1280 × 720` default `MEDIUM`; re-recorded `baseline-windows.tsv` passes `:engine-desktop:perfCompare` with exit `0`.
- *(Historical earlier V10 runs under heavier machine load recorded `18.16 / 25.24 ms` in §9.2 and `23.35 / 39.77 ms` under 1–2 GB RAM pressure in §4.3; `V09-M12` below confirms real-world interactive smoothness during your 5pm run.)*

## 3. Before you start

- Close heavy apps; keep at least 4 GB RAM free.
- Desktop editor: `./gradlew :editor-desktop:run`. Game runtime: `./gradlew :engine-desktop:run --args="--scene samples/reference-valley-64-3d.json"`. Web editor: `cd engine-babylon && npm run dev`, then `editor.html?scene=reference-valley-64-3d.json`.
- Record PASS / FAIL / NOTE for each item below.

## 4. V09 checklist

| ID | Check | Result |
|---|---|---|
| V09-M01 | Project > New Game: pick **Reference Valley (64x64)**, Use as Template. The Studio layout opens on the valley in the isometric view; compare with `evidence/ui/urGameForge-target-2026-11-27.png` | |
| V09-M02 | Terrain: Sculpt (raise, lower, smooth) and Paint two surfaces with different falloff; Undo/Redo each | |
| V09-M03 | Objects/Assets: place a model from the asset drawer (Place in Scene); move, rotate, scale, delete with the gizmos; Grid (G), Snap (X), Fit (Home), Fit Selection (F) | |
| V09-M04 | Properties: change a light, the lake's water preset, a model's shadow flags; no clipping at 1280 × 720 and 1920 × 1080. Note: in the V10 captures the Layers/Assets/Console drawers were open from saved settings and the 3D view was about a quarter of the window — check that collapsing them gives the expected large view | |
| V09-M05 | World Settings: add a player, assign the outbuilding to it, edit the welcome rule's message; Rules shows no problems | |
| V09-M06 | Customize a cottage wall (Edit 3D Model), save it, Back to World | |
| V09-M07 | Save, close the editor, reopen the project: every change above is there | |
| V09-M08 | Play: the edited message shows; walk to the Waterfall Overlook; the objective completes; Stop returns the scene unchanged | |
| V09-M09 | Export the game (Windows) and run it | |
| V09-M10 | Open the same project in the web editor; compare with the desktop at the same camera; resize the browser from 1920 to 1024 px | |
| V09-M11 | Windows display scaling 125 % and 150 %: the editor stays usable | |
| V09-M12 | Frame rate: game runtime on the valley at 1280 × 720 feels smooth; compare with §2 | |
| V09-M13 | Decide whether the `WORLD` layout may be retired (TD-112). Until you decide, it stays | |

## 5. V10 checklist

| ID | Check | Result |
|---|---|---|
| V10-M01 | In a project that has a manifest, set a rule message containing a colon (e.g. "Quest: find the key"), Save: it saves without an error; reopen shows the message | Covered by the owner's V10 approval 2026-12-07; individual result not recorded |
| V10-M02 | During a series of terrain strokes, end the editor from Task Manager; reopen: the terrain opens (no "cannot read" error) and holds the strokes made before the last one | Covered by the owner's V10 approval 2026-12-07; individual result not recorded |
| V10-M03 | Project > Open a missing file and a broken scene file (e.g. a `.json` cut in half): each shows an error and the current world stays open | Covered by the owner's V10 approval 2026-12-07; individual result not recorded |

## 5A. Additional Open Human Checks for the 5pm Walkthrough

| ID | Check | Result |
|---|---|---|
| `A09-M01` | In the desktop editor, select a 3D mesh → `Customize → Edit 3D Model` → modify a vertex/face → click the window Close (`×`) button without saving the mesh: confirm the **"Unsaved Mesh Edits"** confirmation dialog appears, `Cancel` keeps the editor open, and `OK` closes | |
| `V10-003-M` | Workspace persistence: (1) drag `SplitPane` dividers, close and relaunch — dividers restore; (2) `Settings → Panels → Switch Studio / World Layout` and back — `STUDIO` and `WORLD` keep independent layouts; (3) `Settings → Panels → Reset Workspace Layout...` — `Cancel` changes nothing, `Confirm` resets only the active layout to first-run defaults (`>= 59.4%` viewport share with drawers closed) | |
| `A15` (`1–6`, `9–10`, `7/8a/8b/9w/10w`) | Walk the guided steps on a scratch copy (`$env:TEMP\a15-walkthrough\project`) in [`a15-v09-acceptance-walkthrough.md`](a15-v09-acceptance-walkthrough.md) §2, saving captures under `evidence/a15/manual/` (`V09-M08` overlaps Desktop Steps 9–10; `V09-M10` overlaps Web Steps 7–8 + `editor.html?scene=reference-valley-64-3d.json` resize). Keep `D-W1` recorded on Step 7 | |

## 5B. Features added before the session (agent-implemented 2026-12-08 midday; all **Manually Not Verified**)

Automated: Vitest 654/654 (67 files), `tsc` 0 errors; agent captures from software WebGL in `evidence/pre-acceptance-2026-12-08/`. Web steps use `editor.html?scene=reference-valley-64-3d.json` (no Save needed; do not Save over a sample).

| ID | Task | Check | Result |
|---|---|---|---|
| `PRE5-W1` | Web undo/save state (known issue, V08 report §5.2) | Web Studio: Create a Box → status bar "Unsaved ●"; Undo → "Saved ✓"; Redo → "Unsaved ●" | |
| `PRE5-W2` | `WEB-001` | Open the valley on the web: the status bar names only "Not shown on the web: SpawnPointComponent, PlayerComponent" (every valley water feature is now drawn) and ends "edit them in urGameForge Desktop." (hover or widen the window to read it all). Notices for other undrawn features (planar reflections, desktop-only scripts) are covered by automated tests | |
| `PRE5-W3` | `V08-002` sun glow (isometric) | Web Studio isometric view: a faint warm brightening in the lower part of the sky (very subtle with the valley's high sun) | |
| `PRE5-W4` | `V08-002` sun disc (perspective) | The valley's sun is about 51° up, above what the Studio perspective camera can look at. To see it: select **Sun Light**, set Direction Y to about −0.12 in Properties, switch to Perspective and orbit towards the sun: a white disc with a soft halo; hidden again in Isometric. Undo the change afterwards | |
| `PRE5-W5` | `V08-002` water ripples | Perspective view close to the lake: moving ripple shading on the water surface, drifting along the flow; compare with the desktop's lake (the web now draws the desktop's two MEDIUM-quality octaves, a broad one and a finer, faster one; the desktop adds a third on HIGH) | |
| `PRE5-W7` | `V08-002` water sky reflection | Same view: the lake brightens towards the sky colour where you look across it at a low angle and stays deeper blue looking straight down (Fresnel). Reflections of the hills and trees are not drawn on the web (desktop: also not, unless `planarReflection` is on) | |
| `PRE5-W6` | `V08-002` waterfall spray | Perspective view of the cliff waterfall: soft mist puffs rising and splash droplets arcing at its foot, animating | |
| `PRE5-W8` | `V08-002` waterfall curtain foam | Same view: the curtain shows white streaks falling at the flow speed, foam along the lip and at the base, soft see-through sides (before: a flat pale panel). The web curtain stays flat; the desktop's is curved | |
| `PRE5-D1` | `EDT-005` / `O2` | Already covered by A15 desktop step 1 (`--project` alone opens the start scene) and step 4 / `V09-M05` (Rules tab not clipped); agent capture `desktop-edt005-o2-rules-1280x720.png` | |

## 6. Open decisions for the 5pm session

1. **V09 Acceptance:** Accept V09 after recording `V09-M01`..`V09-M13`, or list required fixes.
2. **A15 Acceptance & `D-W1` Handling:** Decide whether to accept `A15` conditionally (*contract journey verified on both clients' code; desktop journey human-validated; `D-W1` browser project open/save tracked as Phase 2 `WEB-003`*) or hold `A15` open until `WEB-003` lands.
3. **`WORLD` Fallback Retirement (`V09-M13` / `TD-112`):** Decide whether `WorldShell.Style.WORLD` may now be retired or kept.
4. **Close `A09-M01` & `V10-003-M`:** Record results from §5A above.
5. **Post-Acceptance Engineering Gate (`PROD-003` & `WEB-003`):** Upon `A15` + `V09` acceptance, explicitly authorise starting `PROD-003` (Desktop `ProjectStore` seam + `TD-116` manifest rules) and `WEB-003` (Web `ProjectSource` abstraction + browser `TD-106` project open/save closing `D-W1`).
6. **Commit & Earlier Open Gates:** Nothing is committed (requires explicit approval); earlier governance gates `GATE-001` (TeaVM repair scope), `GATE-003` (`A08` audio), `VS-D1`..`VS-D5` (UVSG v3), and `GATE-004` (external UrConnex OpenAPI for Phase 3 `A16`) remain open.


> **Update 2026-12-07 (Claude Code):** clean-machine evidence for this checklist (valid performance numbers, desktop captures `evidence/v10/v10-1900-01`..`08`, web and full-suite results) is in [`v10-release-readiness-editor-stabilisation.md`](v10-release-readiness-editor-stabilisation.md) §9. No human checklist item has been marked complete.

> **V10 sign-off:** approved by the owner on 2026-12-07 (instruction "approve v10"). The rows `V10-M01`..`M03` above carry no individual results. V09 (`V09-M01`..`M13`) is **not** approved by this.
