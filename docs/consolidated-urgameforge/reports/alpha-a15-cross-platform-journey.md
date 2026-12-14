# A15 Cross-platform authoring journey

## 7–8 December 2026: refresh on the V07 Reference Valley (owner authorisation 2026-12-07)

**Status: READY FOR OWNER REVIEW** (not self-accepted).
- The A15 journey now runs on the V07 Reference Valley through the full project contract: desktop → web edits (terrain, an owned object, a rule) → desktop edits geometry → web plays the scenario to victory.
- The journey's final project draws in the desktop runtime and editor without errors.
- What remains needs a person or the cloud store (see the end of this section).
- HEAD `460ada3` at start and end. No commit, push or destructive Git operation. No application code changed.

### Baseline before any change (all passed)

| Check | Result |
|---|---|
| `./gradlew :editor-desktop:test --tests "*JourneyInteropTest" --tests "*CrossPlatformInteropTest" --tests "*ValleyRoundTripInteropTest" :engine-desktop:test --tests "*ContractRoundTripTest"` | exit 0; 2 + 3 + 1 + 4 = 10 passed |
| `tsc --noEmit` in engine-babylon | exit 0 |
| Vitest, full suite (`--maxWorkers=1`) | exit 0; 613 tests, 60 files |
| Playwright `e2e/worldJourney.spec.ts` | exit 0; 1 passed (23 s). The two `evidence/alpha-a14/` screenshots it rewrites were restored from a backup, checked by SHA-256 |

### Gap and new coverage

**The gap.** The valley round trip of V08 (v1–v3) covers terrain, a moved lake and fog, without the project contract (no manifest, hashes or revisions). It never places an owned object, edits a rule, edits geometry on the desktop or plays the scenario. The full journey existed only on the small `journey-project`.

**New fixture.** `tools/make_valley_journey_fixture.py` writes `fixtures/contract-v1/valley-journey-project` (357 KB): the shipped valley as a legacy project with its terrain, 17 Kenney CC0 models and their texture, players, rules, spawn point and overlook trigger. The 21 Poly Haven decorations (about 44.6 MB) are left out so that four committed steps stay small (about 1.1 MB in total); the script checks that nothing references them.

**The four steps** (each step's folder under `fixtures/contract-v1/interop/` must match byte for byte):
1. **vj1, desktop** (`ValleyJourneyInteropTest`): the first save makes the manifest. 19 hashed assets; required capabilities `scene/1`, `preserve-unknown/1`, `ownership/1`, `scenario/1` (exactly what the editor declares; all supported by the web).
2. **vj2, web** (`valleyJourney.test.ts`):
   - Opens it with **full** access.
   - Raises the meadow with a soft brush.
   - Places "Scouts Lookout", owned by the Mountain Scouts.
   - Changes the Valley Welcome message.
   - Saves a new revision without adding a capability.
   - Semantic diff: exactly the new entity and the welcome text.
3. **vj3, desktop:**
   - Opens with no notes.
   - Finds the raised meadow (more than 5 units higher), the owned lookout and the new welcome; the scenario still validates.
   - Gives `Main Valley Cottage Back Wall` its own carved geometry (`models/edited/Cottage wall carved.gltf`). The outbuilding's identical wall keeps `wall.glb`, and the original file is kept.
   - Saves; the new model is in the manifest and no capability is added.
4. **vj4, web:**
   - Reopens it with full access.
   - The only semantic difference from its own save is the wall's model; the heights are identical and the ownership is intact.
   - Builds the valley; only `PlayerComponent` and `SpawnPointComponent` are left to the profile, as in V08.
   - Plays the scenario: the new welcome appears, then the Hero entering the Waterfall Overlook trigger completes the objective with `VICTORY`.

**Fixtures** were written with `GDXUNITY_UPDATE_INTEROP=1` / `UPDATE_INTEROP=1`, then every step was re-run without the flag and reproduced them exactly.

**On the desktop, with the real apps** (scratch copy of vj3, scratch `APPDATA`; `evidence/a15/`):
- **Game runtime** (`--project <vj3 copy> --smoke-test=120`): exit 0, 0 errors. Its log shows the web's rule running on desktop: *Rule 'Valley Welcome' at 0.5 s: message "Welcome back, Scouts: the lookout is up. Reach the Waterfall Overlook."* The capture shows the message, the objective, the cottage, the lake and the waterfall.
- **Editor** (`--project <vj3 copy> --scene scenes/reference-valley.json --smoke-test`, `GDXUNITY_EDITOR_SELECT=Scouts Lookout`): exit 0, 180 frames, 0 Output Log errors. The capture shows the web's lookout selected at (−1760, 352.2, 1760) on the raised meadow.

### Regression after the change

| Run | Result |
|---|---|
| Vitest, full | exit 0; **615** tests, 61 files (+2 new) |
| `./gradlew :editor-core:test :editor-desktop:test --rerun --continue` (19:13–19:19 UTC) | editor-core 705 / 0 failures (1 skipped); editor-desktop 267 with 1 failure, `SampleInventoryTest` |
| `SampleInventoryTest` after its documented refresh | 10 / 10. The stale cell: the terrain's "named in" column now also lists `tools/make_valley_journey_fixture.py`. editor-desktop is therefore 267 / 0 |

### Observations (no defect blocking A15)

- **Low:** `WEB_SUPPORTED` in `engine-babylon/src/project/contract.ts` and its comment predate V03–V08. They omit `terrain-edit/1`, `atmosphere/1` and the profiles, though the web now sculpts terrain, draws the sky and fog, and runs profiles. No effect today, because the desktop editor never declares those capabilities, but a client that did would make the web open read-only.
- **Low:** the editor launched with `--project` alone (command line) does not open the project's start scene. The editor's own flows pass `--scene` (`openProjectByRestarting`), so users are not affected.

### Remaining for A15 acceptance

- **Owner review** of this refresh.
- **Human walkthrough** of the journey in the running apps (desktop editor ↔ web Studio, the same steps by hand), part of the V09 walkthrough (`V09-M10` covers opening the same project on the web): **Manually Not Verified**.
- The web's **visual** check of the journey's final project in the browser: the web e2e loads shipped samples by name, so the vj3 project was not opened in the browser Studio. Manually Not Verified.
- Cancelled uploads and large-asset limits: need the cloud store (A16 / A21), unchanged.

## 27 November 2026 continuation

The desktop-first journey passes at file and scenario-runtime level. The web sculpts the ground, places a crate owned by Player 2 and changes a rule. Desktop reopens the result, extrudes the wall and saves a unique model. Web reopens that revision, checks that only the model reference changed, then supplies a trigger contact to the scenario runtime and observes victory. The fixture chain is in [interop](../../fixtures/contract-v1/interop/). The test injects the contact directly. It supplies no evidence of rendered appearance, keyboard movement or collision detection in either editor.

The handoff exposed two save defects. Desktop used the previous scene to discover assets while hashing the new scene, which omitted the edited model from the manifest. It also treated embedded glTF data as a filesystem path on Windows. The store now inventories staged scene files and skips embedded glTF URIs. The fixture builder includes the Kenney wall's external texture. The original model remains on disk and is compared byte for byte on reopen. Binary fixture comparisons now check the texture and GLB bytes.

| Check | Result |
|---|---|
| Web creates the second revision | `UPDATE_INTEROP=1 node node_modules/vitest/vitest.mjs run test/journey.test.ts -t "step j2"` in engine-babylon, exit 0, one passed |
| Desktop creates the third revision | `GDXUNITY_UPDATE_INTEROP=1 gradlew.bat --offline --daemon :editor-desktop:test --tests "*JourneyInteropTest.stepJ3*"`, exit 0, one passed after fixing the missing texture, manifest inventory and embedded URI handling |
| Full web suite, no fixture update | `node node_modules/vitest/vitest.mjs run --maxWorkers=1` in engine-babylon, exit 0, 567 tests across 50 files |
| Initial full Gradle run | `gradlew.bat test --continue`, exit 1. The desktop suite reported three failures and its binary report collided with a concurrent focused run. The initial desktop XML count is unavailable. |
| Reverse journey | Existing web-created project round trip covers desktop edits and reopening on web. A full reverse gameplay and geometry walkthrough is outstanding. |
| Human visual acceptance | Manually Not Verified (Headless Environment). Both running-editor journeys remain open. |
| Cloud limits and cancellation | Pending the cloud store in A16/A21. |
| Source texture inventory | The fixture carries the GLB's external PNG. The manifest scanner follows URI references in textual glTF only, so the source GLB's PNG has no independent manifest hash. |

Starting HEAD was `85ccc0a`. The working tree already contained changes across the desktop, web, fixtures, roadmap and milestone reports, including the initial journey tests and first desktop revision. No commit, push or destructive Git operation was performed.

### Regression investigation

The first isolated full Gradle rerun (exit 1) produced complete XML for 2,669 tests, including one skipped test. Both A15 desktop steps passed. Two desktop tests failed. WebPlacedPrefabsTest found zero linked prefab roots because the web palette wrote the Java class name instead of the serialized type ID `PrefabInstance`. The palette and its web-generated scene fixture now use the registered type ID. SampleInventoryTest found two stale entries, one for web test coverage and one for the journey terrain's source. Only those two generated rows changed.

## 26 November 2026 baseline

**Partly met. The two full A15 journeys are blocked by A14** (web scenario authoring, still open). The browser cannot yet edit terrain, place objects with ownership or change rules, so "create on desktop → edit in the web → back to desktop → Play in the web" cannot be walked end to end.

**Done today:** the automated desktop↔web round trip (the A12 interop chain) now carries the A04/A05 scenario data through both clients. The desktop edits the scenario with the same Players and Rules editors the World tabs use. The web reopens the result with every edit intact and nothing else changed. The shared fixture gained a real Spawn Point (see the A05 report).

The starting HEAD was `85ccc0a`, with A04–A07 uncommitted in the working tree. The owner asked to continue with A15 directly; the roadmap lists A14 as a dependency, and that dependency is recorded here, not waived.

## Audit against the roadmap

| A15 requirement | Where it stands | Evidence |
|---|---|---|
| Journey: desktop project → web edits (terrain, object, rule) → desktop (house geometry) → web Play | **Blocked by A14.** The file-level part works today: the web moves and renames objects (step 2), and the desktop edits ownership, lighting, a player's name and a rule's timer (step 3). Terrain and rule editing in the web, and web Play of rules and profiles, are A14 work. | `CrossPlatformInteropTest`, `interop.test.ts` |
| Reverse journey starting on the web | File level met: the web creates a project with a player and ownership, the desktop opens it, edits and saves, and the web reopens it (steps r1–r3). The full reverse journey is blocked by A14 for the same reasons. | Same |
| Preserve source assets, unknown data, profile metadata and references | Met at file level at every step: `ExampleFutureComponent`, `futureTerrainBlend`, `exampleFutureSetting`, the scenario block, ownership and asset hashes. **New:** the scenario's players and rules survive both clients, and the web's check against the original fixture now expects exactly six edits: four entity edits and two scenario edits. | `interop.test.ts` step 4 |
| Offline editing | Desktop: met (`LocalProjectStore` needs no network). Web offline editing is A14/A16. | A12 reports |
| Explicit conflict resolution; no last-write-wins | Met: a stale save gets `Conflict`, with "Save mine as a copy" and "Reload theirs", in the store, the desktop editor and the web. | `ProjectContractTest`, `SceneFileControllerContractTest` (A12.11) |
| Incompatible versions | Met: a future contract version is refused with its number; a newer scenario block is read-only (A04, A05). | `ProjectContractTest`, `contract.test.ts`, `ScenarioEditorTest`, `RulesEditorTest` |
| Missing assets | Met: hashes are checked on open and a missing file is reported. | `ProjectContractTest`, `contract.test.ts` |
| Interrupted save and recovery | Met locally: a journalled save is rolled forward on the next open. | `ProjectContractTest` (interrupted save test) |
| Cancelled upload, large asset limits | Not applicable until there is a cloud store: A16 (projects) and A21 (asset storage, added today). | |
| Semantic project equality on both engines | Met at file level (`SceneSemanticDiff` on the desktop, `compareScenes` on the web). | Interop chain |
| Visual and runtime behaviour on both engines | **Blocked:** the web player runs no genre profiles and no rules yet (A14; `BACKEND_SUPPORT_MATRIX.md`). | |
| Documented support matrix | Met and updated: `BACKEND_SUPPORT_MATRIX.md` has a row for scenario rules (desktop runs them; the web keeps them). | |

## Changes

- `editor-desktop/.../CrossPlatformInteropTest` step 3 now edits the scenario through `ScenarioEditor.renamePlayer` (Player 2 → "Raiders") and `RulesEditor.setTimer` (Welcome, 2 → 3 s), checks that the scenario still validates, and expects four changed paths.
- `engine-babylon/test/interop.test.ts` step 4 checks the renamed player, the rule name and the new timer, and expects `scenario.players[1].name` and `scenario.rules[0].when.seconds` among the differences from the original fixture.
- `fixtures/contract-v1/interop/3-desktop` was regenerated with the update flag, then verified without it.

## Test evidence

| Command | Exit | Result |
|---|---|---|
| `GDXUNITY_UPDATE_INTEROP=1 gradlew :editor-desktop:test --tests "*CrossPlatformInteropTest"` | 0 | 3 tests, 0 failures; `3-desktop` rewritten |
| `npx vitest run` (`engine-babylon`, full suite) | 0 | 42 files, 532 tests passed |
| `gradlew :editor-desktop:test --tests "*CrossPlatformInteropTest"` (no update flag) | 0 | 3 tests, 0 failures; the committed folders equal what the steps produce |

## Next

- A14 (web scenario authoring and playable preview) unblocks the full journeys. It starts with the A13 web World shell, which is the owner-approved order in the roadmap.
- Human gate: both journeys walked by a person once A14 lands.

No commit, push or destructive Git operation was performed.
