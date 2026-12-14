# V07 — Editable 64×64 Reference Valley & First-Run Gallery

- **Date:** 2026-12-06
- **Branch:** `phase-12-3d-foundation`
- **Starting HEAD:** `460ada3` · **Ending HEAD:** `460ada3` (no commit made)
- **Status:** **IMPLEMENTED & INTEGRATED — MANUALLY NOT VERIFIED** (ready for owner acceptance)
- **Roadmap:** [`milestone-roadmap.md#v07`](../milestone-roadmap.md#v07) · Binding decisions: `TD-086`, `TD-088`, `TD-108`, `TD-109`, `TD-112`, `TD-113`

## 1. Provenance of this work

The V07 implementation (sample, terrain, gallery entry, preview, generator script, tests and captures) was produced by an earlier agent session that was interrupted before the full regression run and before the documentation was updated. This session (2026-12-06) ran the full Java, Vitest and Playwright suites after the owner freed memory, refreshed one stale generated audit table, inspected every capture, and wrote this report and the status updates.

The roadmap recorded an open question about whether V07 could start without the `A08` audio work. Nothing in V07 depends on audio; the owner should still confirm the go-ahead retroactively during acceptance.

## 2. What was delivered

| Item | Location |
|---|---|
| Original editable valley scene (75 entities, Action RPG genre, 3D mode, scenario with players, bounds, 1 objective, rules) | [`assets/samples/reference-valley-64-3d.json`](../../../assets/samples/reference-valley-64-3d.json) |
| 64 × 64-cell terrain (65 × 65 height vertices, 6-layer V03 PBR splat weights, default materials) | [`assets/terrains/ReferenceValley64.terrain`](../../../assets/terrains/ReferenceValley64.terrain) |
| Deterministic generator for scene and terrain | [`tools/make_reference_valley_64.py`](../../../tools/make_reference_valley_64.py) |
| Gallery entry, listed first among templates | [`assets/templates/gallery.json`](../../../assets/templates/gallery.json) |
| Live-rendered gallery preview | [`assets/templates/previews/reference-valley-64-3d.png`](../../../assets/templates/previews/reference-valley-64-3d.png) |
| Sample README row | [`assets/samples/README.md`](../../../assets/samples/README.md) |
| Java end-to-end test (3 tests) | `editor-desktop/src/test/java/.../V07ReferenceValleyAndGalleryTest.java` |
| Web tests | `engine-babylon/test/v07ReferenceValleyInterop.test.ts` (2), `engine-babylon/e2e/v07ReferenceValley.spec.ts` (1) |

Content: snow-capped peak, Namaqualand cliff and boulder scans, pine and oak forest, dirt path, two modular Kenney Building Kit cottages with fences and a gate, lake (`WaterBodyComponent`) with a central island and bridge, cliff waterfall (`WaterfallComponent`), street lamp, bench, fire pit, ferns, grass and rooibos bushes. All assets are already in the repository (Kenney CC0, 15 V06 Poly Haven CC0-1.0 packs). V07 downloaded nothing new; the template copy carries `licenses/manifest.json`.

## 3. Acceptance criteria

| # | Criterion (roadmap V07) | Result | Evidence |
|---|---|---|---|
| 1 | Original, editable 64 × 64 valley: mountains/cliffs, forest, grass, paths, houses, lake, island, waterfall; licensed assets; real engine rendering | **Met** | `V07…Test#shouldExposeFeatured…` asserts 65 × 65 vertices + splat weights + lake/waterfall/cottage; captures `v07-02`, `v07-03` |
| 2 | Spawn point, terrain/object collisions, Action RPG + 3D profile, editable scenario objective | **Met (automated)** | Headless Play with Jolt: Hero reaches the Waterfall Overlook trigger, objective completes, result `VICTORY`; `ScenarioValidator` 0 problems; runtime capture `v07-05` |
| 3 | In Template Gallery with immutable original (`Play Sample`, `Use as Template`) | **Met** | Gallery index 3, `canPlaySample()`; original scene + terrain byte-identical after copy; capture `v07-01` |
| 4 | Terrain edit | **Met (automated)** | Raise stroke + undo/redo + Paint Dirt on the copied terrain; capture `v07-09` |
| 5 | House geometry `Customize` (3D Modeling) | **Met (automated)** | Face extrude on `Main Valley Cottage Back Wall`, saved as a project-owned model and persisted after reopen; capture `v07-06` |
| 6 | Object ownership | **Met (automated)** | `ScenarioEditor.assignOwner` + undo; capture `v07-04` (`Scenario Owner: Valley Keepers`) |
| 7 | Rule edit | **Met (automated)** | `RulesEditor.setMessage`; edited message fires in Play; capture `v07-07` |
| 8 | Play/Stop | **Met (automated, headless)** | `GameSession.start()` returns 0 errors; all rules active |
| 9 | Save/reopen | **Met (automated)** | Entity count, customized model path, scenario validity preserved |
| 10 | Game export | **Met (automated)** | Exported folder contains the scene and `ReferenceValley64.terrain` |
| 11 | Existing 2D/2.5D samples preserved | **Met** | Full Java suite and `SampleInventoryTest` green; only the valley row changed in the inventory tables |
| 12 | Human interactive walkthrough | **Not met — Manually Not Verified** | See §7 |

## 4. Commands, exit codes and test counts

Run on Windows 11, 2026-12-06 (2.4 GB RAM free at start).

| Command | Exit | Result |
|---|---|---|
| `./gradlew test --continue` | 1 | 2,742 tests; **1 failure** (`SampleInventoryTest.shouldKeepTheTablesInTheInventoryReportUpToDate`: stale table), 1 expected Windows skip |
| `GDXUNITY_UPDATE_AUDIT=1 ./gradlew :editor-desktop:test --tests "*SampleInventoryTest"` | 0 | Regenerated tables; the only difference is the valley row's test-coverage cell gaining `web sceneBuilder.test.ts` |
| `./gradlew :editor-desktop:test --tests "*SampleInventoryTest" --tests "*V07ReferenceValleyAndGalleryTest"` (no flag) | 0 | 10/10 + 3/3 pass |
| `npx tsc --noEmit` (engine-babylon) | 0 | 0 errors |
| `npx vitest run` | 0 | **575/575** across 54 files |
| `npx playwright test` | 0 | **4/4** (`v05Water`, `v06Assets`, `v07ReferenceValley`, `worldJourney`) |

Per-module Java counts after the refresh (from `build/test-results/test/*.xml`; before = post-V06 baseline):

| Module | Before | After | | Module | Before | After |
|---|---:|---:|---|---|---:|---:|
| editor-core | 688 (1 skip) | 688 (1 skip) | | engine-scene | 278 | 278 |
| editor-desktop | 239 | **242** (+3 V07) | | engine-render | 233 | 233 |
| editor-terrain | 79 | 79 | | engine-desktop | 175 | 175 |
| engine-core | 61 | 61 | | engine-physics | 60 | 60 |
| engine-terrain | 50 | 50 | | 15 other modules | 876 | 876 |
| **Total** | **2,739** | **2,742** — 2,741 pass, 0 fail, 1 skip | | | | |

The single failure was a generated table that did not yet list the new sample, not a regression; it is fixed by the documented refresh. Playwright rewrites `evidence/v07/v07-08-babylonjs-reference-valley.png` and `evidence/alpha-a14/world-shell-1280x720-placed.png` on every run by design. `assets/assets.txt` (generated, untracked) now has 7,552 entries (+3: scene, terrain, preview).

## 5. Visual evidence (inspected 2026-12-06)

| Capture | Shows |
|---|---|
| `v07-01-gallery-reference-valley-1280x720.png` | New Game dialog, Reference Valley selected first under Templates, preview, `Play Sample` / `Use as Template`, "Technical Demo / Partially Editable" note |
| `v07-02-studio-valley-1280x720.png` | STUDIO isometric view of the whole valley, status bar `65 × 65` |
| `v07-03-studio-valley-1920x1080.png` | Same at 1920 × 1080 |
| `v07-04-cottage-selected-ownership-1280x720.png` | Cottage selected, gizmo, Box Collider 3D, `Scenario Owner: Valley Keepers` |
| `v07-05-reference-valley-play-runtime.png` | Game runtime: objective HUD `[ ] Reach the Waterfall Overlook`, welcome message, cottages, lamp, lake shore |
| `v07-06-customize-cottage-wall-1280x720.png` | 3D Modeling panel on `Main Valley Cottage Back Wall` |
| `v07-07-rules-objective-1280x720.png` | World Settings → Rules, `No problems`, objective listed |
| `v07-08-babylonjs-reference-valley.png` | Web editor (Chromium) with the valley; status lists the 3 components the web does not draw |
| `v07-09-terrain-paint-1280x720.png` | Terrain tool with brush, falloff and 6 material swatches |

## 6. Observed issues and limitations (from the captures and tests)

1. **Some foliage renders near-black** near the lake shore in desktop editor, runtime (`v07-05`, lower right) and web. The cause is not diagnosed. Likely suspects are the Poly Haven `wild_rooibos_bush` or `fern_02` alpha-masked materials.
2. **Green wireframe boxes on trees and rocks with nothing selected** (`v07-02`, `-03`, `-07`, `-09`). These look like collider debug outlines drawn by default. They clutter the hero view.
3. **The east map edge renders as a tall white wall** (`v07-02`, `v07-03`): the raised east ridge's terrain side wall takes the elevation-snow colour.
4. **Properties panel clips at 1280 × 720 with a long inspector** (`v07-04`): the Box Collider `Size`/`Offset` second column and the `Add Component` button are cut off, and a horizontal scrollbar appears. This contradicts the V01 "zero horizontal overflow" claim for longer inspectors.
5. **The status bar shows `65 × 65`** (vertices) for the 64 × 64-cell map, which is inconsistent with the "64x64" title.
6. **Template audit:** the valley is rated "Technical Demo / Partially Editable": its 3D models are glTF, not editable meshes, and Customize works on a project-owned copy. The inventory row shows `3D models FAIL`.
7. **The player is a placeholder blue box** in the runtime capture.
8. **Web:** marked `web: false` in the gallery ("Web player: not checked"); the web editor does not draw `AtmosphereComponent`, `SpawnPointComponent` or `PlayerComponent` but preserves them on save. The header still reads "Forgeroom Web Editor" (V08 scope).
9. **No performance measurement** was taken for the valley (deferred to V09, consistent with the V06 owner directive).

### 6.1 Resolution of items 1–5 (`V07-002`, 2026-12-06, owner request "resolve the V07 issue")

| # | Cause found | Fix | Test (fails without the fix) | Seen in a capture |
|---|---|---|---|---|
| 1 | The Poly Haven glTFs point their alpha-blended/masked leaf materials at `*_diff_1k.jpg`; JPEG has no alpha, so whole leaf cards drew dark | Owner-approved download (choice "Download alpha maps") of Poly Haven's CC0 PNG colour maps with alpha for `wild_rooibos_bush` and `grass_medium_01`; `fern_02_diff_1k.png` built from Poly Haven's RGB diffuse plus its 16-bit `fern_02_alpha_1k.png` mask. The three glTFs now point at the PNGs; each file is recorded in `assets/licenses/manifest.json` with bytes, SHA-256 and a `conversion` note; copied to `engine-babylon/public` | `ThirdPartyAssetsTest` (manifest bytes/hashes) | Yes: `v07-12` (game runtime) shows cut-out bushes and ferns at the shore |
| 2 | `PhysicsDebugRenderer.isDebugVisible` started `true`, so `Collider3DRenderer` outlined every collider | The overlay starts off; the selection's colliders are still drawn (3D by `Collider3DRenderer`, 2D resize handles now also when the overlay is off); the Physics Debug toggle shows all | `V07VisualFixesTest.shouldStartWithThePhysicsOverlayOff…` | Yes: `v07-11` (nothing selected, no boxes), `v07-10` (only the selected cottage outlined) |
| 3 | Terrain LOD skirts (M3.8) hung below every chunk edge, including the map's outer border, where they stood as a wall in the edge vertex colour | `TerrainMeshBuilder.skirtIndices` skips edges on the terrain's outer border (no neighbour there to leave a gap) | `TerrainLodTest` (one-chunk terrain: 0 skirt indices; new `shouldSkirtOnlyTheEdgesThatMeetAnotherChunk`) | **Not seen**: neither new capture frames the east edge — **Manually Not Verified (Headless Environment)** |
| 4 | A scene2d text field asks for ~150 px and a `growX()` cell keeps that as its minimum, so a three-field row asked for ~500 px in the 280 px panel | New `InspectorLayout.sharedWidth(cell)` (`growX().minWidth(0).prefWidth(0)`) used by `InspectorFieldRows` (vector, colour, number and text rows), `InspectorPanel` Transform rows and the Box/Circle Collider 2D rows | `InspectorLayoutTest` (3) | Yes: `v07-10`, Box Collider 3D `Size`/`Offset` show all three values and `Remove` fits at 1280 × 720; `Add Component` was below the fold in that frame |
| 5 | The status bar printed the height-point resolution | `EditorApplication.mapSizeLabel` prints cells (resolution − 1) | `V07VisualFixesTest.shouldShowTheMapSizeInCells…` | Yes: `v07-10`/`-11` status bar reads `64 × 64` |

Also fixed while there: a desktop load and save of `reference-valley-64-3d.json` added default fields (`ContractRoundTripTest` failed). `tools/make_reference_valley_64.py` now writes the desktop serializer's defaults (Model `loop`/`playOnStart`/`speed`, Terrain Collider offsets/trigger, Character Controller fields, Player `useProfileMovement`) and a unit-length flow direction; the terrain file is byte-identical. The V08 round-trip fixtures `v1-valley-web`/`v2-valley-desktop` were regenerated and the web v3 check tightened to "only the desktop's fog edit differs". The two generated audit tables were refreshed with `GDXUNITY_UPDATE_AUDIT=1`.

## 7. Manual walkthrough (human sign-off pending)

All **Manually Not Verified (Headless Environment)**: the agent saw only still captures.

- `V07-M01` Open Project → New Game at 1280 × 720 and 1920 × 1080; Reference Valley is listed, preview shown; `Play Sample` runs and Stop returns cleanly.
- `V07-M02` `Use as Template` → new project; confirm the shipped sample is unchanged afterwards.
- `V07-M03` Sculpt and paint the valley terrain, undo/redo, save, reopen.
- `V07-M04` Select a cottage wall → Customize → edit → Save as new model; reopen and confirm.
- `V07-M05` Reassign cottage ownership in Players; edit the welcome rule; Play, walk the Hero to the Waterfall Overlook, see the objective complete.
- `V07-M06` Export the game and run the exported build.
- `V07-M07` Confirm the §6.1 fixes in the running editor: shore foliage, no collider boxes with nothing selected, no wall at the east edge, long inspectors fit at 1280 × 720, `64 × 64` in the status bar.

## 8. Diff review

Changes from this session: refreshed generated tables in `reports/sample-asset-migration-inventory.md` (one cell), this report, and status updates in `project-status.md`, `todo-list.md`, `milestone-roadmap.md`, `feature-matrix.md`, `known-issues.md`, `agent-handover.md`. Playwright regenerated two evidence PNGs as described in §4. All other working-tree changes (V02–V07 implementation by earlier sessions) were left as found.

**No `git add`, commit, push, reset, stash, branch change or other destructive Git operation was performed.**

## 9. Next steps

1. Owner acceptance of V07 (and confirmation that starting V07 without the `A08` audio work was acceptable).
2. §6 items 1–5 are fixed (§6.1); items 6–8 remain polish. The east-edge fix still needs a look in the running editor.
3. `V08` (web visual adaptation and desktop↔web valley round trip) requires explicit owner authorization.
