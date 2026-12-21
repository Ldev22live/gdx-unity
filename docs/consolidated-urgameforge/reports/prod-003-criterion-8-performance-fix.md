# PROD-003 — Criterion 8 Large-Project Save & Reopen Performance Fix

| Item | Value |
|---|---|
| **Date** | 2026-12-14 |
| **Task** | `PROD-003` Criterion 8 ([`todo-list.md`](../todo-list.md), [`reports/prod-003-manual-acceptance-verification-2026-12-10.md`](prod-003-manual-acceptance-verification-2026-12-10.md)) |
| **Authorisation** | Owner authorised 2026-12-14 (keeping `V09` and `A15` OPEN / Manually Not Verified) |
| **Git Branch / HEAD** | `phase-12-3d-foundation` / `aa37a5b` (`UI advances`, start and end unchanged; no commit, push, reset, clean, or branch change performed) |
| **Status** | **Implemented & Verified (Headless Tests + Reproducible Benchmark) — Criterion 7 (Running-Editor UI Save) Remains Manually Not Verified** |

---

## 1. Root Cause & Changes Implemented

JFR profiling in [`reports/prod-003-manual-acceptance-verification-2026-12-10.md`](prod-003-manual-acceptance-verification-2026-12-10.md) §2.3 established that **89.9%** of large-project save time was spent inside `WindowsPath.toRealPath`, while SHA-256 hashing was only ~1–2%. Code inspection confirmed three compounding causes:

1. **`ProjectPaths.resolve(Path, String)` repeated `projectRoot.toRealPath()` and per-file `toRealPath()` on every call** — including tens of thousands of non-path JSON strings scanned by `AssetInventory.enqueue`.
2. **`AssetInventory.declaredInventory` / `inventory`** walked `projectRoot` via `walkFileTree`, then re-resolved every declared file through `ProjectPaths.resolve` + a second `file.toRealPath()` for disk spelling, and checked duplicate JSON strings repeatedly without deduplication.
3. **`LocalProjectStore.save()` called `open()`**, which ran a full `AssetInventory.verify(root, manifest)` (hashing every file on disk) and immediately discarded its `notes` before `nextManifest()` hashed every file a second time.

### Files Changed
- `editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/project/contract/ProjectPaths.java`:
  - Added package-private `ProjectPaths.Resolver` (`resolver(Path)` and `resolver(Path, Set<Path>)`) that resolves `projectRoot.toRealPath()` once per operation and caches verified real non-symlink, non-other directories (`!attrs.isSymbolicLink() && !attrs.isOther()`), falling back to `toRealPath().startsWith(realRoot)` for any symlink or Windows junction/reparse point.
  - Added `Resolver.resolveExistingRegularFile(String)` for fast single-lookup JSON candidate probing without walking missing ancestors.
- `editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/project/contract/AssetInventory.java`:
  - `walkDeclaredFiles(Path realRoot)` now records exact on-disk paths, file sizes, and verified real directories in one pass (skipping symlinks/other reparse points, dot-files/folders, `build`, pending files, and Windows system files).
  - `inventory(...)` uses `ProjectPaths.Resolver`, skips redundant resolution/spelling checks for exact declared-file matches, deduplicates JSON string candidates via `seenCandidates`, and reuses one `MessageDigest` + 64 KB buffer.
  - `verify(Path, ProjectManifest)` creates one `ProjectPaths.Resolver`, `MessageDigest`, and 64 KB buffer per call.
- `editor-core/src/main/java/io/github/ldev22live/gdxunity/editor/core/project/contract/LocalProjectStore.java`:
  - Added private `open(boolean verifyAssets)`: public `open()` calls `open(true)` (unchanged behavior), while `save()` calls `open(false)` (still running `recover()`, marker/manifest checks, read-only policy, and revision conflict checks, without discarding a duplicate full-project SHA-256 verification pass).
  - `commit()` and `recover()` reuse `ProjectPaths.resolver(root)`.
- Tests added:
  - `editor-core/src/test/java/io/github/ldev22live/gdxunity/editor/core/project/contract/LocalProjectStoreTest.java`: `shouldSaveAndReopenManyDeclaredJsonFilesAccuratelyAndQuickly` (402 declared files, verifying manifest accuracy, `AssetInventory.verify`, and reopen cleanliness).
  - `editor-core/src/test/java/io/github/ldev22live/gdxunity/editor/core/project/contract/ProjectContractTest.java`: `shouldResolveNestedPathsWithResolverWhilePreservingSymlinkContainment`.

---

## 2. Reproducible Benchmark Results (`SaveBench.java`)

Executed using the exact benchmark harness [`evidence/prod-003/SaveBench.java`](../evidence/prod-003/SaveBench.java) on scratch copies in `%TEMP%` (5 consecutive runs per project, full SHA-256 verification intact, zero unsafe mtime skipping):

| Project | Metric | Before (2026-12-10, 7,542 files) | After (2026-12-14) | Improvement |
|---|---|---:|---:|---|
| **P1** (`vj1-valley-desktop`, 21 entries, 5 KB manifest) | Open (wall) | `59–141 ms` | **`21–137 ms`** (`21–42 ms` warm) | ~2–3× faster warm |
| **P1** (`vj1-valley-desktop`, 21 entries) | Save (wall) | `466–897 ms` | **`74–393 ms`** (`74–237 ms` warm) | **~4–6× faster** |
| **P2** (scratch copy of `assets/` excl. `cartoon-style/`, **11,288 entries** — +50% more files than 2026-12-10, 2.29 MB manifest) | Open (wall) | `11.7–15.8 s` (`1.55–2.09 ms/file`) | **`5.86–8.75 s`** (`0.52–0.77 ms/file`) | **~3× faster per file** |
| **P2** (**11,288 entries**) | Save (wall) | **`61.2–95.5 s`** (`8.11–12.66 ms/file`) | **`5.74–8.74 s`** (`0.51–0.77 ms/file`) | **~16× faster per file (~11× faster wall time despite +50% files)** |
| **P2** (**11,288 entries**) | Peak heap | `116–146 MB` | **`111–145 MB`** | Unchanged / slightly lower |

---

## 3. Automated Test Verification

All counts read directly from Gradle JUnit XML reports:

| Command / Suite | Exit | Suites | Tests | Failures | Errors | Skipped | Status |
|---|---:|---:|---:|---:|---:|---:|---|
| `:editor-core:test` (contract classes rerun) | `0` | 4 | 31 | 0 | 0 | 0 | **PASS** (`LocalProjectStoreTest` 7/0, `ProjectContractTest` 13/0, `ProjectManifestTest` 3/0, `SceneFileControllerContractTest` 8/0) |
| `:editor-core:test` (full module) | `0` | 112 | **765** *(was 763)* | **0** | **0** | **1** *(Windows POSIX)* | **PASS** |
| `:editor-desktop:test` interop classes (`JourneyInteropTest` 2/0, `ValleyJourneyInteropTest` 2/0, `CrossPlatformInteropTest` 3/0, `ValleyRoundTripInteropTest` 1/0) | `0` | 4 | **8** | **0** | **0** | **0** | **PASS** |

---

## 4. Known Limitations & Remaining Gates

1. **Synchronous full-project SHA-256 on 11k+ files (~6–9 s):** Eliminating redundant `toRealPath` calls reduced per-file save cost by ~16× (61–95 s → 5.7–8.7 s on an even larger 11,288-file tree) without weakening cryptographic verification. Moving saves off the render thread (with a `"Saving…"` indicator) remains an optional future UX enhancement if projects routinely exceed 10,000+ files.
2. **PROD-003 Criterion 7 (`Manually Not Verified`):** Running-editor UI save check (save in editor UI, inspect manifest & status bar, close and reopen) still requires owner interactive execution.
3. **V09 & A15:** Remain **OPEN (`MANUALLY NOT VERIFIED`)** per owner instruction.
4. **Next unstarted `TD-116` milestone:** `WEB-003` (Phase 2 Web `ProjectSource` + browser `TD-106` project open/save resolving `D-W1` & `O1`), awaiting explicit owner authorisation.
5. **Git statement:** No `git add`, `commit`, `push`, `reset`, `clean`, or branch operation was performed. HEAD remains `aa37a5b`.
