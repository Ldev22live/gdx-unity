# A15 / V09 guided acceptance walkthrough

- **Prepared:** 2026-12-08 by Claude Code, on owner instruction. HEAD `460ada3`.
- **Status:** A15 is **READY FOR OWNER REVIEW**. Nothing here is accepted. A16 has not been started.
- **What this document changed:** nothing in the A15 implementation, the test projects or the user settings. It only adds this file.
- **Related:**
  - A15 report: [`alpha-a15-cross-platform-journey.md`](alpha-a15-cross-platform-journey.md)
  - V09 checklist: [`v09-v10-human-acceptance.md`](v09-v10-human-acceptance.md) (`V09-M01`..`M13`)

## 0. The project to open

**Open this exact project:** `fixtures/contract-v1/interop/vj3-valley-desktop`. It is the final state of the four-step journey. The pre-check confirmed these values:

| Item | Value |
|---|---|
| Manifest revision | `75a07ace…`, saved by `desktop` (`1.0.0-interop`) |
| Revision base | `4692241c…`, the web's vj2 save |
| Scene | `scenes/reference-valley.json` |
| Terrain | `terrains/ReferenceValley64.terrain` (65 × 65 points, 80-unit cells) |
| Meadow point (grid 10, 54, world x −1760, z 1760) | 272.2 → **292.2** (+20); 69 grid points changed in total |
| "Scouts Lookout" | Orange box 80 × 120 × 80 at (−1760, **352.2**, 1760), owned by **Mountain Scouts** (`5b6d5265…`) |
| Welcome rule ("Valley Welcome", rule 0) | **"Welcome back, Scouts: the lookout is up. Reach the Waterfall Overlook."** The shipped sample says "Welcome to Reference Valley! Explore the village and reach the Waterfall Overlook." |
| Main Valley Cottage Back Wall | `models/edited/Cottage wall carved.gltf`: one face extruded by 0.2 |
| Village Outbuilding Back Wall | `thirdparty/kenney/building-kit/Models/GLB format/wall.glb` (unchanged) |

**Work on a copy.** The fixture folder is compared byte for byte by the tests, so a save inside it would break them. In PowerShell, from the repository root:

```powershell
$W = "$env:TEMP\a15-walkthrough"
Remove-Item -Recurse -Force $W -ErrorAction SilentlyContinue
Copy-Item -Recurse fixtures\contract-v1\interop\vj3-valley-desktop "$W\project"
```

## 1. Evidence that already exists (automated)

None of this replaces your manual check.

| ID | Evidence | What it proves |
|---|---|---|
| AUTO-1 | `ValleyJourneyInteropTest` 2/2 (vj1, vj3) | Desktop: the first manifest. It then finds the web's meadow, lookout ownership and welcome, carves one wall only, and saves with the new model hashed |
| AUTO-2 | `engine-babylon/test/valleyJourney.test.ts` 2/2 (vj2, vj4) | Web, as a library: opens with full access and makes the three edits. Then the only difference is the wall model; it builds the valley and the scenario reaches `VICTORY` |
| AUTO-3 | The four folders under `fixtures/contract-v1/interop/vj*` reproduce byte for byte | The steps are deterministic |
| AUTO-4 | Re-verified 2026-12-08 midday (Claude Code): Java 24 modules 2,824 tests, 0 failures, 0 errors, 1 expected Windows skip (`gradlew test --continue` exit 0; editor-core 710, editor-desktop 268); `tsc --noEmit` 0 errors; Vitest 617/617 (61 files). Playwright not rerun (last 7/7, V10 clean-machine run) | No regression |
| AUTO-5 | `evidence/a15/vj3-desktop-runtime-1280x720.png`, plus the log line `Rule 'Valley Welcome' at 0.5 s: message "Welcome back, Scouts: …"` | The desktop game runtime plays the final project and shows the web's welcome |
| AUTO-6 | `evidence/a15/vj3-desktop-editor-1280x720.png` | The desktop editor opens the final project with the lookout selected at (−1760, 352.2, 1760), with 0 errors |

**Limits of the automated evidence:**
- AUTO-2 runs the web code headless in Node. **No browser and no web Studio UI were involved.**
- No capture shows the Owner field or the carved wall up close.
- Victory was reached by a simulated trigger contact, not by walking there.

## 2. Manual walkthrough

**How to record:** write **PASS**, **FAIL** or **BLOCKED** with a short note in the Result column. Put screenshots in `evidence/a15/manual/` (suggested names given). If something fails, do **not** fix it: write it in §3.

### Desktop editor (steps 1–6, 9–10)

**Launch:**
```powershell
.\gradlew.bat :editor-desktop:run --args="--project $W\project --scene scenes/reference-valley.json"
```
- *(Update 2026-12-08: `--project $W\project` without `--scene` now also opens `scenes/reference-valley.json` automatically after the `O2` fix in `EditorProject.resolveStartScene()`; passing `--scene` explicitly remains supported.)*
- The editor saves its window layout and recent files in your normal `%APPDATA%\GdxUnity`, as in everyday use.

| # | Action | Expected result and what to inspect | Pass / fail | Screenshot | Result |
|---|---|---|---|---|---|
| 1 | Launch as above and wait for the valley | Title shows `reference-valley.json`; status bar "Loaded scene from: reference-valley.json"; bottom right shows "64 × 64 · Saved". Console has no red errors. No "read-only" or "unsupported capability" notice. Valley, village, lake and waterfall all visible (as in AUTO-6) | **Fail:** an error dialog, a read-only notice, a missing terrain or black ground, or missing buildings | `m1-open.png` | |
| 2 | Look at the meadow at the left front of the valley (x −1760, z 1760). The lookout from step 3 stands on it | A gentle, round mound about 20 units high and roughly 400 units across. It is subtle on an 80-unit grid. **The decisive check is the base of the lookout box:** it sits exactly on the ground, because its centre is at 352.2 = 292.2 + 60 | **Fail:** the box floats about 20 units above the ground (meadow not raised), sinks into it, or the area has a sharp spike or hole | `m2-meadow.png` | |
| 3 | Select "Scouts Lookout" in Layers. Read Properties. Then open World Settings > Players | Position −1760.0 / 352.2 / 1760.0; Mesh Primitive BOX, size 80 / 120 / 80, orange (0.90 / 0.50 / 0.13). The **Owner** row reads **Mountain Scouts** (scroll Properties if needed). Players lists Valley Keepers and Mountain Scouts | **Fail:** Owner reads Unowned, Valley Keepers or "Unknown (…)"; wrong position or size; a player is missing | `m3-lookout-owner.png` | |
| 4 | World Settings > Rules, then open "Valley Welcome" | The message is exactly "Welcome back, Scouts: the lookout is up. Reach the Waterfall Overlook.", shown for 5 s. Rules reports no problems. "Discover Waterfall Overlook" is unchanged | **Fail:** the old "Welcome to Reference Valley!…" text, a cut-off or changed text, or a rule problem | `m4-welcome-rule.png` | |
| 5 | Select "Main Valley Cottage Back Wall" and frame it (F). Read the Model field in Properties | Model `models/edited/Cottage wall carved.gltf`. Its geometry differs from a plain Kenney wall: one face is pushed out by 0.2 model units, a small ledge or bulge. Textured normally, no holes or black faces | **Fail:** the Model still reads `wall.glb`; missing-model placeholder or errors; torn or untextured geometry | `m5-carved-wall.png` | |
| 6 | Select "Village Outbuilding Back Wall" and frame it | Model `thirdparty/kenney/building-kit/Models/GLB format/wall.glb`; it looks like the original flat Kenney wall. The original `wall.glb` was not overwritten | **Fail:** it points at the carved file or shows the same bulge | `m6-outbuilding-wall.png` | |
| 9 | Press Play (▶) in the desktop editor | The game starts in the valley; the Hero spawns at the Player Spawn | **Fail:** an error, a black view, or the Hero missing | `m9-play.png` | |
| 10 | Wait about 1 s, then walk the Hero to the Waterfall Overlook | At about 0.5 s the new welcome message appears for 5 s. The objective line "[ ] Reach the Waterfall Overlook" turns to "[x]" when you arrive, and the game ends in **victory**. **Stop** returns the editor scene unchanged: the lookout is back where it was and the scene is still marked "Saved" | **Fail:** the old message, no message, the objective not completing, no victory, or changes left behind after Stop | `m10-victory.png` | |

Steps 9 and 10 also cover `V09-M08`.

**After the desktop steps:** close the editor **without saving**. If it asks, choose Don't Save; the copy is scratch anyway.

### Web Studio (steps 7–8, and web 9–10)

**Blocking discrepancy D-W1 (§3).** The web Studio cannot open a project folder:
- Its only open paths are a shipped sample (`?scene=`) or a single scene `.json` chosen from disk.
- It loads terrains and models from its own server copy of `assets/` (`engine-babylon/public/`), not from the chosen project.
- No web UI code reads `project-manifest.json`. The contract functions (`parseManifest`, `verifyAssets`, `nextManifest`) are used only by the tests.

So step 7, "open the same project", cannot pass as written. Run the partial check below to record what the browser does show.

**Launch:**
```powershell
cd engine-babylon; npm run dev
```
- Then open `http://localhost:5173/editor.html` in Chrome (Vite's default port; use the URL it prints).
- `npm run dev` regenerates the Git-ignored `engine-babylon/public/` files. Close Chrome tabs you don't need: about 4 GB free RAM is advisable.

| # | Action | Expected **with today's code** | Pass / fail for this walkthrough | Screenshot | Result |
|---|---|---|---|---|---|
| 7 | Open… → choose `$W\project\scenes\reference-valley.json` | The scene opens. Terrain and models come from the server copy of the shipped assets, not from the project. No manifest is checked | Record **BLOCKED (D-W1)** for "open the project". Note any error message | `m7-web-open.png` | |
| 8a | Select "Scouts Lookout"; open Players and Rules | Lookout present at (−1760, 352.2, 1760), Owner "Mountain Scouts"; the welcome text matches step 4. These are in the scene file, so they should survive | **Pass** if all three match; **fail** otherwise | `m8-web-scenario.png` | |
| 8b | Look at the meadow and the cottage back wall | **Expected to differ:** the meadow is **not** raised (the box floats about 20 units above the ground), and the carved wall is missing or a placeholder, because the browser loads the shipped terrain and has no `models/edited/` | Record as **D-W1 consequence**, not a new defect, unless something else is wrong | `m8-web-terrain-wall.png` | |
| 9w | Press Play in the web Studio | The valley plays ("Playing. Click the view and use the game's keys.") | **Fail:** error or black view | `m9-web-play.png` | |
| 10w | Wait, then walk to the Waterfall Overlook | New welcome message, objective completes, victory (same as step 10) | **Fail:** old message, no objective completion, no victory | `m10-web-victory.png` | |
| — | **Do not press Save** in the web Studio | With the File System Access API it would overwrite the chosen file. It is a scratch copy, but the result would be a scene without a manifest update | — | — | |

**What remains of `V09-M10`:** compare the same camera on both clients, and resize the browser from 1920 to 1024 px. This can be done on the shipped Reference Valley sample, at `editor.html?scene=reference-valley-64-3d.json`.

## 3. Discrepancies found while preparing (for owner decision; none fixed)

| ID | Severity | Finding | Effect | Suggested handling (needs your approval) |
|---|---|---|---|---|
| **D-W1** | **High for A15 acceptance** | The web Studio has no "open project folder". It never reads `project-manifest.json` and loads terrains and models from its bundled `public/` copy. The web half of the journey (vj2, vj4) is verified only as library code in Node | A person cannot do the A15 journey in the browser. The roadmap's "A11, A12 … web adapters: Implemented & Integrated" overstates the web side: the adapters are Implemented, not Integrated into the web UI | **(a)** Accept A15 at "Implemented" for the web half, and log a new task to integrate the web project open/save (folder picker, manifest, revision check, project-relative asset loading). **(b)** Keep A15 open until that task is done. **(c)** Correct the A11/A12 roadmap wording now (documentation only) |
| O1 | Low | `WEB_SUPPORTED` in `engine-babylon/src/project/contract.ts` omits `terrain-edit/1`, `atmosphere/1` and the profiles | None today: the desktop never declares them | Fix together with D-W1 |
| O2 | Low *(Fixed 2026-12-08)* | The desktop editor started with `--project` alone previously did not open the project's start scene | Fixed in `EditorProject.resolveStartScene()` + `EditorApplication` (`EditorProjectStartSceneTest` 5/5): `--project` now opens the manifest's `startScene` (or legacy marker `startScene`) when `--scene` is omitted | Resolved with automated regression coverage |

Record further discrepancies from the walkthrough here, each with step number, screenshot and what you saw.

## 4. A15 / V09 acceptance checklist

| Area | Automated | Manual still required | Status |
|---|---|---|---|
| Desktop opens the final project (step 1) | AUTO-1, AUTO-6 | Step 1 | Automated ✓, manual open |
| Raised meadow (2) | AUTO-1, AUTO-2 (height +20 checked) | Step 2 | Automated ✓, manual open |
| Lookout ownership and placement (3) | AUTO-1, AUTO-2, AUTO-6 (position) | Step 3 (Owner field) | Automated ✓, manual open |
| Changed welcome (4) | AUTO-1, AUTO-2, AUTO-5 (runtime log and capture) | Step 4 | Automated ✓, manual open |
| Carved cottage wall (5) | AUTO-1, AUTO-2 | Step 5 (visual) | Automated ✓, manual open |
| Outbuilding wall unchanged (6) | AUTO-1, AUTO-2 | Step 6 | Automated ✓, manual open |
| Same project in web Studio (7, 8) | AUTO-2 (headless only) | Steps 7, 8a, 8b | **Blocked by D-W1** for the project; 8a can be checked |
| Build and play (9) | AUTO-2 (build), AUTO-5 (desktop runtime) | Steps 9, 9w | Automated ✓, manual open |
| Welcome and victory (10) | AUTO-2 (simulated contact → `VICTORY`) | Steps 10, 10w (walking there) | Automated ✓, manual open |
| V09 `M01`–`M13` | See `v09-v10-human-acceptance.md` | All 13 rows; `M08` and part of `M10` are covered by steps 9–10 and 7–8 here | Not started |
| `A09-M01` (A10 completion) | — | Owner check | Open |
| Cloud limits (cancelled uploads, large assets) | — | Needs A16 / A21 | Out of scope |

**Recommended decision.** A15 should **not** be accepted as complete in its current form. The automated journey is sound and the desktop side can be checked fully, but D-W1 means the web side is not reachable in the web Studio. My recommendation:
1. Run desktop steps 1–6 and 9–10, and web steps 8a, 9w and 10w.
2. If they pass, accept A15 **conditionally**: "the contract journey is verified on both clients' code, and the desktop journey is validated by the owner". The web project open becomes a new, separately approved task. Choose option (a) or (b) for D-W1.
3. Approve V09 only after its own 13 rows.

No next milestone will be started until you approve it explicitly.
