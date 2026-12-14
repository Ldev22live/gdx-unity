# PROD-003 — Desktop ProjectStore seam and TD-116 manifest rules (G3, G5, G6, G10)

| Item | Value |
|---|---|
| Task | `PROD-003` ([`todo-list.md`](../todo-list.md)), decision [`TD-116`](../technical-decisions.md) (gaps from [`urconnex-integration-architecture-assessment.md`](urconnex-integration-architecture-assessment.md)) |
| Authorisation | The owner authorised PROD-003 on 2026-12-10, **before** the `A15`/`V09` acceptance that the todo entry originally required (recorded in TD-116's implementation note) |
| Status | **Implemented & Integrated — Manually Not Verified.** Not accepted by the owner: the 2026-12-10 owner approval covered the V01 walkthrough only |
| Verified by | Claude Code, 2026-12-10 (implementation by an earlier session the same day; this report was written afterwards from the code, the tests and a timing check) |
| Platform | Windows 11, Java 21; web checks in `engine-babylon` (Node, Vitest) |
| Git | HEAD `460ada3` at start and end (unchanged). All work is uncommitted |

## 1. What changed

| Gap | Change | Where |
|---|---|---|
| **G3** — store seam | `ProjectStore.root()` added. New `ProjectStoreFactory` (one method, `create(projectRoot, clientVersion)`; `desktop(licenceLibrary)` is the default). `SceneFileController` takes its store from the factory (`setProjectStoreFactory`) instead of constructing `LocalProjectStore`, so a cloud working copy (A16) is a different factory, not an editor change. The editor sets the factory at start-up with its starter library as the licence library. | `editor-core/.../project/contract/ProjectStore.java`, `ProjectStoreFactory.java` (new), `editor-core/.../file/SceneFileController.java`, `editor-desktop/.../EditorApplication.java:752` |
| **G5** — declared project files | `LocalProjectStore.forEditor(...)` saves list **every** regular file under the project (`AssetInventory.declaredFiles`), not only files a scene reaches. Left out: the manifest and marker at the root, dot-files and dot-folders (save lock, journal, sync record, VCS), unfinished save files, `build` folders, `Thumbs.db`, `desktop.ini`. Symbolic links are not followed. Each path is listed under its spelling on disk. | `AssetInventory.java`, `LocalProjectStore.java` |
| **G6** — licence ids | Each listed file that the project's `licenses/manifest.json` (TD-094) records carries that record's id as `licence`. A file the project has no record for, whose path **and** SHA-256 and size match a record in the editor's library, is an unchanged copy of a bundled third-party file: its record is copied into the project's licence manifest in the same atomic save. Nothing else is guessed. | `LocalProjectStore.withLicenceRecords` |
| **G10** — case-insensitive uniqueness | Scene paths and asset paths must be unique ignoring case (`Locale.ROOT` on the desktop, `toLowerCase()` on the web); a manifest that breaks this is refused when read, on both clients. | `ProjectManifest.java`, `engine-babylon/src/project/contract.ts` (`parseManifest`) |
| Path safety (found on the way) | `ProjectPaths.resolve` turns a path the file system cannot name (e.g. `Quest: find the key` on Windows) into `UnsafePathException` instead of an `InvalidPathException` crash; the inventory skips it as text. | `ProjectPaths.java`, `AssetInventory.java` |

**Unchanged on purpose:** the public contract-v1 `LocalProjectStore` constructors still list only reached files, so the committed
interop fixtures under `fixtures/contract-v1/` were not regenerated and still read. The manifest schema's shape is unchanged; G5
changes which files are listed and G10 adds a validation rule (the TD-106 addendum the assessment asked for, §6.3).

## 2. Acceptance criteria

| # | Criterion (from `todo-list.md` PROD-003) | Result | Evidence |
|---|---|---|---|
| 1 | Behaviour-preserving local `LocalProjectStore` operation | **Met** | `SceneFileControllerTest` 20/20, `SceneFileControllerContractTest` 8/8, `ProjectContractTest` 12/12; old constructors keep reached-files-only lists (`shouldKeepListingOnlyReachedFilesWithTheContractV1Constructor`); shipped fixtures still read (`shouldStillReadTheShippedFixtureManifests`) |
| 2 | Store injection seam in `SceneFileController` | **Met** | `shouldOpenAndSaveThroughTheStoreItsFactoryMakes` (`SceneFileControllerContractTest`) |
| 3 | G5 declared project files | **Met** | `shouldListEveryDeclaredProjectFileButNoTransientFileWhenTheEditorSaves`, `shouldKeepTheEditorRulesInASavedCopy` (`LocalProjectStoreTest`) |
| 4 | G6 licence ids populated | **Met** | `shouldCarryTheProjectsOwnLicenceRecordIdsIntoTheManifest`, `shouldAddTheLibrarysRecordForAnUnchangedCopyOfItsFileAndNoneForAChangedOne`, `shouldSayWhenASavedThirdPartyFileHasNoLicenceRecord`; real save of the valley fixture: 18 of 21 entries got a licence id (§4) |
| 5 | G10 case-insensitive uniqueness on LibGDX and Babylon.js | **Met** | `ProjectManifestTest` (asset and scene paths), `shouldListAFileOnceUnderItsOwnSpellingWhenASceneNamesItInAnotherCase`; web `contract.test.ts` "refuses asset or scene paths that differ only in case" |
| 6 | JUnit 5 regression tests | **Met** | Listed above; all pass (§3) |
| 7 | Seen working in the running editor | **Not met — Manually Not Verified** | No agent opened and saved a project in the running editor. The owner's V01 session (2026-12-10) placed objects but did not save (the checklist says not to) |
| 8 | Acceptable save time on large projects | **Not met (new finding)** | §4: 35–55 s per save on a 7,541-file project |

## 3. Commands and results

| Command | Exit | Result |
|---|---|---|
| `./gradlew test --continue` (before the test fixes, 2026-12-10) | 1 | 24 modules, 2,909 tests: 2,894 passed, **14 failed**, 1 skipped. Failures in `editor-desktop` (12) and `engine-desktop` (2); **none in PROD-003 code** (§5) |
| PROD-003 classes in that run (`editor-core`) | — | `LocalProjectStoreTest` 6/6, `ProjectManifestTest` 3/3, `ProjectContractTest` 12/12, `SceneFileControllerContractTest` 8/8, `SceneFileControllerTest` 20/20, `SceneFileControllerRecentFilesTest` 4/4, `EditorProjectLocatorTest` 10/10, `EditorProjectStartSceneTest` 5/5 |
| `npx tsc --noEmit` (`engine-babylon`) | 0 | 0 errors |
| `npx vitest run` (`engine-babylon`) | 0 | 69 files, 667/667 (668/668 after the NPC fix in §5) |
| `./gradlew test --continue` (after the test fixes, 2026-12-10) | **0** | 24 modules, 2,909 tests: **2,908 passed, 0 failed, 0 errors, 1 skipped** (the known POSIX-only skip in `editor-core`) |

## 4. Save and open timing (headless, scratch copies only)

A small harness (kept out of the repository) opened and saved one scene three times through `LocalProjectStore.forEditor` and through
the contract-v1 constructor, on scratch copies. Nothing in the repository was written.

| Project | Store | Open | Save | Manifest |
|---|---|---|---|---|
| Valley fixture `vj1-valley-desktop` (22 files, 365 KB) | PROD-003 (`forEditor`) | 28–93 ms | 350–434 ms | 21 entries, 18 with a licence id, 5 KB |
| Copy of bundled `assets/` (7,541 files, 160 MB; start scene added to the copy's marker) | contract-v1 (reached files) | 93–189 ms | 849–1,029 ms | 72 entries, 15 KB |
| Same copy | PROD-003 (`forEditor`) | 62 ms first, then **9.9–12.6 s** | **35.0–54.6 s** | 7,541 entries, 2,255 with a licence id, 1.4 MB |

**Finding.** G5 hashes and lists every project file on every save, so save time grows with the project's size, not the scene's. For
the 7.5k-file project a save is about 40–50× slower and reopening about 60× slower than before. The save runs synchronously on
the editor's thread, so the editor would likely stop responding for that long (inferred from the code; not observed on screen).

**Who is affected.** Not the bundled `assets/` folder (it has no manifest, so the store is never used for it) and not new projects
from New Game (`StarterPalette` copies only the prefabs a template uses). Any project that grows, for example after Poly Haven or
ambientCG HD downloads (TD-095 allows up to 4 GB), will be. Suggested follow-up (not done, needs owner approval): reuse the
previous manifest's hash when a file's size and modified time are unchanged, and/or save off the render thread with progress.

## 5. Other failures found during verification (not PROD-003)

Fixed on 2026-12-10 at the owner's request ("fix the failing tests"):

| Test | Cause | Fix |
|---|---|---|
| `ProductNameTest` (3) | The string-literal regex had `\\]` where `\\\\]` was meant, so the class failed to initialise | Regex escaping corrected |
| `InspectorLayoutTest` (3), `MomentaryButtonsTest` (3) | scene2d `Cell.defaults()` recurses without end when `Gdx.files` is null | Mock `Gdx.files`/`Gdx.app` in `@BeforeAll`, restored in `@AfterAll`, as `ScrollingBarTest` does |
| `ActionInventoryTest`, `AssetSupportMatrixTest`, `SampleInventoryTest` (1 each) | Generated audits out of date after the product rename (Forgeroom → urGameForge), the recent-files actions and the new library prefabs | Regenerated with `GDXUNITY_UPDATE_AUDIT=1`; diffs reviewed (rename text and new rows only) |
| `BackendSupportMatrixTest` (2) | `NpcBehaviourComponent` (TD-117) had no row. Also a real web bug: web Play walks NPCs, but `SceneBuilder.SUPPORTED_COMPONENTS` did not list the type, so the web reported NPCs as not shown | Row added (desktop Works, TeaVM Blocked, Babylon Partial); `NpcBehaviourComponent` added to `SUPPORTED_COMPONENTS`; new Vitest case in `npcBehaviour.test.ts` |

## 6. Known limitations and next steps

1. **Save time on large projects** (§4): open; needs an owner decision on the fix.
2. **Manual check:** open a manifest project in the editor, save, reopen; confirm the status bar's revision and licence note. Manually Not Verified.
3. The desktop keeps its conservative dirty flag (undo back to the saved state still reads Unsaved), as noted in `known-issues.md`.
4. `WEB-003` (web `ProjectSource` and browser project open/save, resolving `D-W1`) is the web counterpart and has not started.

## 7. Git statement

No commit, push, stash, reset, branch switch or other destructive Git operation was performed. HEAD `460ada3` before and after; the
owner's pre-existing uncommitted changes were left as they were.
