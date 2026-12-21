# PROD-003 Criterion 7 — Running-Editor UI Save Verification Preflight

| Field | Value |
|---|---|
| **Date Prepared** | 2026-12-14 |
| **Phase** | Preflight & Read-Only Investigation Only *(no manual UI save executed)* |
| **Target Criterion** | `PROD-003` Criterion 7 — *"Seen working in the running editor"* (`open a manifest project in the editor, save, reopen; confirm the status bar's revision and licence note`) |
| **Git Branch / HEAD** | `phase-12-3d-foundation` / `aa37a5b` (`UI advances`; no Git state changed) |
| **Authoritative Sources** | [`todo-list.md`](../todo-list.md), [`project-status.md`](../project-status.md), [`agent-handover.md`](../agent-handover.md), [`reports/prod-003-project-store-seam-and-manifest-rules.md`](prod-003-project-store-seam-and-manifest-rules.md), [`reports/prod-003-manual-acceptance-verification-2026-12-10.md`](prod-003-manual-acceptance-verification-2026-12-10.md), [`reports/prod-003-criterion-8-performance-fix.md`](prod-003-criterion-8-performance-fix.md) |
| **Current Criterion 7 Status** | **`NOT TESTED`** *(awaiting explicit owner approval and interactive execution)* |

**Evidence Labels Used:** `VERIFIED` (confirmed directly in repository source, tests, or recorded reports) · `INFERRED` (deduced from code paths without live UI observation) · `UNKNOWN` (not yet observable until live execution) · `FAILED` (observed defect) · `NOT TESTED` (interactive human step not yet executed).

---

## 1. Exact Acceptance Criteria (`VERIFIED` from Project Documentation)

No additional acceptance criteria have been invented. From [`prod-003-project-store-seam-and-manifest-rules.md`](prod-003-project-store-seam-and-manifest-rules.md) (§2 #7, §6 #2) and [`prod-003-manual-acceptance-verification-2026-12-10.md`](prod-003-manual-acceptance-verification-2026-12-10.md) (§1):

| Sub-Step | Exact Requirement | Current Status |
|---|---|---|
| **1.1** | Open a representative manifest project in the running desktop editor through `ProjectStore.open()` | **`VERIFIED` (smoke open only)** / **`NOT TESTED` (live owner session)** |
| **1.2** | Edit the scene and save through the running editor UI (`Ctrl+S` or header `Save` button), observing the status bar's revision and licence note | **`NOT TESTED`** |
| **1.3** | Verify `project-manifest.json`, project marker (`gdxunity.project`), `licenses/manifest.json`, and project files on disk after the UI save (`G5` declared files, `G6` licence ids, `G10` case-insensitive uniqueness, SHA-256 accuracy, zero transient leftovers) | **`NOT TESTED`** |
| **1.4** | Close the desktop editor completely and reopen the saved project | **`NOT TESTED`** |
| **1.5** | Confirm scenes, entities, components, prefabs, and settings are preserved intact after reopening (zero Console errors or asset mismatch notes) | **`NOT TESTED`** |
| **1.6** | Capture screenshots and logs evidencing open, save status bar, and reopen state | **`NOT TESTED`** *(only prior smoke-open frames exist)* |

*(Note: Criterion 8 large-project save/reopen performance was separately addressed on 2026-12-14 in [`reports/prod-003-criterion-8-performance-fix.md`](prod-003-criterion-8-performance-fix.md): `:editor-core:test` 765/0 [1 expected Windows POSIX skip], `:editor-desktop` interop 8/0, P2 11,288-file save `5.74–8.74 s` vs prior `61.2–95.5 s` on 7,542 files with full SHA-256 verification preserved. `VERIFIED`.)*

---

## 2. Relevant Implementation Entry Points (`VERIFIED`)

| Layer | File & Location | Verified Role |
|---|---|---|
| **Editor startup wiring** | `editor-desktop/.../EditorApplication.java:776` | Calls `sceneFiles.setProjectStoreFactory(ProjectStoreFactory.desktop(starterLibrary.map(File::toPath).orElse(null)))` so manifest projects use `LocalProjectStore.forEditor(...)` with the bundled starter library as licence source (`G3`, `G6`). |
| **UI Save trigger** | `editor-core/.../DefaultEditorActions.java:301` | `Save Scene` action (`Ctrl+S` / Studio header `Save` button) invokes `files::save` on the LWJGL3 render thread (`INFERRED` UI responsiveness: P1 saves in ~74–393 ms headless; live UI smoothness `NOT TESTED`). |
| **Document save flow** | `editor-core/.../file/SceneFileController.java:493–556` | `writeTo(File)` runs `beforeSaveHooks`, then calls `saveRevision(File)` when `projectStore != null && inProject(file)`. Calls `projectStore.save(baseRevision, Map.of(path, json), capabilitiesOf(), false)`. |
| **Observable UI success state** | `SceneFileController.java:534–542`, `EditorApplication.java:2032` | On `SaveResult.Saved`: updates `baseRevision`, calls `markClean()` (window title drops `*`, right status switches `Unsaved ●` → `Saved ✓`), sets status bar to `"Saved " + file.getName() + " (revision " + baseRevision.substring(0, 8) + ")" + unlicensedNote(saved.manifest())`, and calls `remember(file)`. |
| **Licence notice (`G6`)** | `SceneFileController.java:608–618` | `unlicensedNote(manifest)` returns `""` when every listed file in a `thirdparty/` folder has a `licence` id; otherwise appends `" N file(s) in a thirdparty folder has/have no licence record in licenses/manifest.json; record it/them before sharing the project."` |
| **Contract store & atomic commit** | `LocalProjectStore.java:115–123, 174–198, 281–329` | `forEditor` runs `open(false)` (journal recovery, marker/manifest check, read-only & conflict check), `AssetInventory.declaredInventory` (`G5`, `G10`), `withLicenceRecords` (`G6` atomic library licence merge), and `commit` (pending writes → `.forgeroom-save-journal.json` → atomic moves → journal delete). |
| **Reopen verification** | `LocalProjectStore.java:142–171`, `AssetInventory.java:262–280` | `open()` runs `recover()`, parses `project-manifest.json`, checks `marker.inconsistencies(manifest)`, and verifies every listed asset's presence, path containment, size, and SHA-256 (`AssetInventory.verify`). |

---

## 3. Required Test Data (`VERIFIED`)

| Option | Suitability | Rationale |
|---|---|---|
| **Disposable scratch copy of `fixtures/contract-v1/interop/vj1-valley-desktop`** | **REQUIRED (Recommended)** | `VERIFIED`: Already has `project-manifest.json`, format-2 `gdxunity.project` marker (`startScene=scenes/reference-valley.json`), 22 files (365 KB), Kenney third-party models, terrain, and scenario. Matches the `P1` project defined in `prod-003-manual-acceptance-verification-2026-12-10.md`. |
| **Existing user project** | **PROHIBITED** | Risk of modifying user data, revision history, or assets. |
| **Repository `assets/` folder** | **UNSUITABLE** | `VERIFIED`: Contains no `project-manifest.json`, so `SceneFileController` does not enter `saveRevision(...)` / `LocalProjectStore`. |
| **Committed fixture in place (`fixtures/contract-v1/interop/vj1-valley-desktop`)** | **PROHIBITED** | `VERIFIED`: `ValleyJourneyInteropTest` and `valleyJourney.test.ts` compare fixture folders byte-for-byte; saving in place breaks automated tests. |

**Disposable scratch location (created only after owner approval, not during preflight):**
`%TEMP%\prod003-c7-verify\project` (copied from `fixtures\contract-v1\interop\vj1-valley-desktop`).

---

## 4. Risks, Side-Effects & Unknowns

| Item | Classification | Impact & Mitigation |
|---|---|---|
| **`%APPDATA%\GdxUnity` recent files & workspace layout** | `VERIFIED` (code) | `SceneFileController.remember(file)` appends the scratch scene path to the user's `recent_files.json`, and closing the editor saves workspace layout in `%APPDATA%\GdxUnity`. **Mitigation:** Either accept one scratch entry in recent files, or launch with a temporary `APPDATA` override (e.g., `$env:APPDATA = "$env:TEMP\prod003-c7-verify\appdata"`) for zero impact on user settings. |
| **Committed fixture mutation** | `VERIFIED` (preventable) | Never pass `fixtures\contract-v1\interop\vj1-valley-desktop` directly to `--project`; always copy to `%TEMP%`. |
| **Terrain edits save per stroke (`TD-082`)** | `VERIFIED` (Known Issue #15) | Avoid sculpting terrain during this test unless intended, since terrain strokes write `.terrain` immediately while scene edits wait for `Ctrl+S`. Stick to entity transform + building placement so every disk change happens through the UI save. |
| **Unlicensed `thirdparty/` file behaviour in live UI** | `NOT TESTED` | In `vj1-valley-desktop`, `withLicenceRecords` copies matching library records from the bundled starter library; whether any remaining `thirdparty/` file lacks a licence record (triggering `unlicensedNote`) should be observed and verified directly against `project-manifest.json` after save. |
| **Live LWJGL3 UI responsiveness & visual rendering of status bar** | `UNKNOWN` / `NOT TESTED` | Headless P1 save takes `74–393 ms`; actual visual rendering of the full status message (and whether long messages truncate at `1280×720`) can only be confirmed by human observation. |

---

## 5. Step-by-Step Manual Verification Procedure (`NOT TESTED` — Preflight Only)

*Do not execute during preflight. Execute only after explicit owner approval.*

### Step 0 — Prepare Disposable Scratch Copy & Pre-Save Baseline
1. Copy `fixtures\contract-v1\interop\vj1-valley-desktop` to `$env:TEMP\prod003-c7-verify\project` (and optionally set `$env:APPDATA = "$env:TEMP\prod003-c7-verify\appdata"` to isolate user preferences).
2. Record the pre-save `revision.id` from `$P1\project-manifest.json` and capture a pre-save SHA-256 + file-size listing of every file under `$P1`.

### Step 1 — Launch Desktop Editor on `$P1` (Sub-step `1.1`)
1. Launch:
   ```powershell
   .\gradlew.bat :editor-desktop:run --args="--project $env:TEMP\prod003-c7-verify\project"
   ```
2. Verify:
   - Window title displays `reference-valley.json - urGameForge` (no `*`).
   - Status bar shows `64 × 64 · Saved ✓` and loaded message for `reference-valley.json`.
   - Output Log / Console shows **0 red errors** and **0 asset-verification warnings**.
   - Capture screenshot `c7-1-open.png`.

### Step 2 — Perform Representative Edits & Save Through UI (Sub-step `1.2`)
1. Select **`Hero`** in `Layers` / `Outline` and change **Transform → Position X** by a clearly recognizable value (e.g., `+50.0` units; record exact old and new values).
2. Open the **Buildings** drawer, select a starter building prefab (e.g., a Kenney cottage/wall or starter building), and place **1 instance** on dry terrain.
3. Confirm window title now shows `reference-valley.json* - urGameForge` and bottom-right status reads `Unsaved ●`.
4. Press **`Ctrl+S`** (or click the header **`Save`** button).
5. Observe and record:
   - Status bar message matches `"Saved reference-valley.json (revision <8-hex>)"` (note exact 8-character revision prefix and whether any `unlicensedNote` text appears).
   - Window title drops `*` (`reference-valley.json - urGameForge`) and right status switches to `Saved ✓`.
   - Output Log / Console shows **0 red errors**.
   - Save completes smoothly without noticeable UI hang.
   - Capture screenshot `c7-2-after-save.png` showing the status bar message and placed building.

### Step 3 — Verify Manifest, Marker, Licences & Files on Disk (Sub-step `1.3`)
*(Run read-only verification against `$P1` after Step 2.)*
1. Parse `$P1\project-manifest.json`:
   - `revision.base` equals the Step 0 pre-save `revision.id`.
   - `revision.id` is a new UUID whose first 8 characters match the status bar from Step 2.
   - `revision.client` is `"desktop"`.
2. Inspect `$P1\gdxunity.project`:
   - `format=2` and its recorded revision matches `project-manifest.json`.
3. Verify `TD-116` manifest invariants:
   - **`G5`:** Every declared regular file on disk (excluding `project-manifest.json`, `gdxunity.project`, dot-files/folders, `build/`, `.pending-*`, `Thumbs.db`, `desktop.ini`) is listed in `manifest.assets[]` — none missing, none extra.
   - **`G6`:** Every file in `thirdparty/` that matches a bundled library asset has its record in `$P1\licenses\manifest.json` and carries that record's `id` in `manifest.assets[].licence`; any unlicensed `thirdparty/` file matches the exact count reported in the status bar's `unlicensedNote`.
   - **`G10`:** Zero duplicate paths when compared case-insensitively (`Locale.ROOT`).
   - **SHA-256 & sizes:** Every entry in `manifest.assets[]` matches the exact byte size and SHA-256 on disk.
   - **Atomic commit cleanliness:** Zero `.forgeroom-save-journal.json` or `*.pending-*` files remain under `$P1`.

### Step 4 — Close & Reopen Project (Sub-steps `1.4`–`1.5`)
1. Close the desktop editor cleanly (verify no spurious "unsaved changes" prompt appears).
2. Relaunch on the exact same scratch project:
   ```powershell
   .\gradlew.bat :editor-desktop:run --args="--project $env:TEMP\prod003-c7-verify\project"
   ```
3. Verify:
   - Opens cleanly with **0 red Console errors** and **0 asset mismatch / recovery notes**.
   - Select **`Hero`**: Position X equals the exact edited value from Step 2.
   - Locate the **placed building** from Step 2: entity, transform, model/prefab, and components are present and rendered cleanly.
   - Scene settings (players, rules, lighting, terrain) remain intact.
   - Capture screenshot `c7-3-reopened.png`.

### Step 5 — Cleanup
1. Close the editor without making further edits.
2. Confirm `git status` in the repository is completely unchanged (zero files touched inside the repo).
3. Delete `$env:TEMP\prod003-c7-verify` once evidence screenshots and verification logs have been archived.

---

## 6. Evidence Required to Mark Criterion 7 Manually Verified

To transition `PROD-003` Criterion 7 from `NOT TESTED` to `VERIFIED` (human-validated):

1. **Three live desktop screenshots** (archived under `docs/consolidated-urgameforge/evidence/prod-003/` upon owner approval):
   - `c7-1-open.png` — initial open of scratch `P1` showing clean viewport & `Saved ✓`.
   - `c7-2-after-save.png` — immediately after UI `Save` showing `"Saved reference-valley.json (revision <8-hex>)"` (and licence note if any) + `Saved ✓`.
   - `c7-3-reopened.png` — after full close and relaunch showing edited `Hero` Position X and placed building intact.
2. **Recorded owner observations:** pre-save revision ID, post-save revision ID (status bar + manifest), exact old/new `Hero` Position X, name of placed building prefab, exact status bar text, and Console error count (`0`).
3. **Post-save disk verification log:** independent SHA-256, `G5` declared-file count, `G6` licence-id check, `G10` case-uniqueness check, and zero-leftover check against `$P1\project-manifest.json`.
4. **Explicit owner sign-off** recording Criterion 7 as `PASS` (or `FAIL` with defect notes).

---

## 7. Recommended Execution Sequence

1. **Owner reviews and approves this preflight report** (confirming whether to isolate `APPDATA` during the run).
2. **Agent prepares `$env:TEMP\prod003-c7-verify\project` and records the Step 0 pre-save SHA-256 snapshot** (zero repo modifications).
3. **Owner executes Steps 1–2 in the running desktop editor** (~5 minutes: inspect open state, move `Hero` X, place 1 building, press `Ctrl+S`, capture `c7-1` and `c7-2`, close editor).
4. **Agent runs Step 3 read-only disk/manifest/SHA-256/G5/G6/G10 verification** on `$P1`.
5. **Owner executes Step 4 reopen check** (~2 minutes: relaunch on `$P1`, confirm `Hero` X + placed building + 0 errors, capture `c7-3`, close editor).
6. **Record final Criterion 7 verdict** in a dedicated verification report and update `todo-list.md` / `project-status.md` only after explicit owner sign-off.
