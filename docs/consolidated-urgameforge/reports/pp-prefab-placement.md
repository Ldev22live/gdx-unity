# PP — Editor Prefab Placement (PP-1..PP-6) and Placeable NPCs (TD-117)

**Date:** 2026-12-09. **Scope approved by the owner:** "wider scope approved", after the prefab-placement design report that followed the
E2E walkthrough finding `X1a` ([`../e2e-testing.md`](../e2e-testing.md) §7 Session 2).
**Branch:** `phase-12-3d-foundation`. **HEAD at start and end:** `460ada3` (no commit, push, or other Git operation was performed).

## 1. What was wrong (`X1a`)

The Buildings and Characters drawers were empty in projects that had no `prefabs/buildings` or `prefabs/characters` folder, such as the
A15 fixture. The palettes list only the open project's prefabs, and the starter prefabs are copied only into brand-new projects
(`StarterPalette.addTo`). Characters also used plain text buttons, not the thumbnail browser the other drawers use.

## 2. What was done

| Item | Change | Status |
|---|---|---|
| **PP-1** Built-in library | When the open project has no prefabs in a palette folder, the drawer lists the shipped starter prefabs (`EditorProjectLocator.starterLibrary`: the packaged app's bundled sample, or the repository's `assets` in a development run). Placing one copies it into the project first, together with its models, thumbnail, and licence entries (`StarterPalette.copyPrefabs`, which never overwrites a file). The instance links to the project's copy, so saving and reopening work without the library. The drawer says "Built-in library: placing one adds it to this project". The project's own prefabs always win. | Implemented, Integrated, **Manually Not Verified** |
| **PP-2** One browser for Characters | Characters now use the same thumbnail and search browser as Objects and Buildings. The rules stay in `LevelSession`: one player, one spawn point, and the keep-out distance. | Implemented, Integrated, **Manually Not Verified** |
| **PP-3** Placement mode | With Place in hand, nothing is armed until a tile is chosen. The status line says what is armed. **[** and **]** (or the -15 / +15 buttons) turn the next placement in 15° steps, and the turn is kept on the placed entity. Objects keep their random turn and size until turned by hand (a "Random: on/off" toggle). Esc stops placing. The preview ring shows a facing line and, once an instance of the prefab is in the scene, its turned footprint. A building or character that would overlap a placed building is refused, with the preview red and the reason in the status line. Touching is allowed (1-unit tolerance), and Objects may stand against buildings. | Implemented, Integrated, **Manually Not Verified** |
| **PP-6** Web parity | The web already armed on tile click, stopped on Esc, and showed Characters as tiles. Added: **[** and **]** turn the next placement (only while a prefab is armed; while sculpting they still size the brush), the root is placed turned (`placePrefab(..., yawDegrees)`), and the status and tooltips mention the keys. | Implemented, Integrated, **Manually Not Verified** |

Keys: Q, E and R are already the Select/Rotate/Scale tools and the fly-camera up/down keys, so turning uses **[** and **]**. The
desktop palette used them only on the web while sculpting, and they are not bound in the desktop level editor.

### Known limitations

- The preview is a ring, a facing line, and a footprint box. It is not a see-through mesh of the prefab. A ghost mesh needs a
  render-side instance outside the scene and is left for later.
- The footprint and the overlap check are known only once one instance of the prefab stands in the scene. The first one of each kind
  is checked by its centre point only.
- The overlap check compares footprints with placed **buildings** (axis-aligned world boxes). It is not a physics query, and
  characters and objects are not obstacles.
- Copying a library prefab into the project is not undone by Undo (the placement is). The copied files stay, which is harmless.
- The web cannot open project folders (`WEB-003`), so the built-in library fallback (PP-1) is desktop-only. The web reads the shipped
  `prefabs/index.json` as before.
- The desktop and web differ in one detail: the desktop sets the root's yaw (`setLocalEulerAngles`) and the web composes it with the
  prefab root's rotation. All shipped palette roots are unrotated, so the results match.

## 3. Tests

| Test | Module | Result |
|---|---|---|
| `StarterPaletteTest` (new, 4) | editor-core | 4 / 0 failures |
| `EditorProjectLocatorTest` (+3, 10 total) | editor-core | 10 / 0 |
| `LevelSessionStarterLibraryTest` (new, 6) | editor-terrain | 6 / 0 |
| `LevelSessionPlacementModeTest` (new, 8) | editor-terrain | 8 / 0 |
| `CharacterPlacementTest` (unchanged) | editor-terrain | 8 / 0 |
| `placementTurn.test.ts` (new, 4) | engine-babylon (Vitest) | 4 / 0 |

Module runs after the change:

- `:editor-terrain:test`: 93 tests, 0 failures.
- `:editor-desktop:test`: 268 tests, 1 failure, `SampleInventoryTest.shouldKeepTheTablesInTheInventoryReportUpToDate`. This failure
  is pre-existing and not caused by this work. One row of the uncommitted `reports/sample-asset-migration-inventory.md` lists web
  tests such as `v08SunDisc.test.ts` that the generator does not find. No asset or sample was changed here.
- engine-babylon Vitest: 68 files, 658 / 658.
- Full `gradlew test --continue`: see §6.

A first run showed that PP-3 had hidden the red preview when nothing was armed, which broke
`CharacterPlacementTest.shouldRefuseThePreviewWithNothingChosen`. The red "Choose an object to place first" ring was restored.

## 4. Files changed

- Java (main):
  - `editor-core/.../project/StarterPalette.java`
  - `editor-core/.../project/EditorProjectLocator.java`
  - `editor-terrain/.../LevelSession.java`
  - `editor-terrain/.../LevelViewportInteraction.java`
  - `editor-desktop/.../ui/viewport/LevelPalette.java`
  - `editor-desktop/.../ui/PlacementPreviewRenderer.java`
  - `editor-desktop/.../EditorApplication.java`
- Java (tests):
  - `StarterPaletteTest` (new)
  - `EditorProjectLocatorTest`
  - `LevelSessionStarterLibraryTest` (new)
  - `LevelSessionPlacementModeTest` (new)
- Web:
  - `engine-babylon/src/editor/prefabPalette.ts`
  - `engine-babylon/src/editor/EditorApp.ts`
  - `engine-babylon/src/editor/palettes.ts`
  - `engine-babylon/test/placementTurn.test.ts` (new)

`LevelSession`, `LevelPalette`, `EditorApplication`, `EditorProjectLocatorTest`, `EditorApp.ts` and `palettes.ts` already had
uncommitted user changes. Those were kept, and only the additions above were made.

## 5. PP-4 and PP-5 (owner-approved 2026-12-09, implemented)

The owner approved both proposals ("yes proceed", then PP-4 and PP-5 chosen explicitly). What was built differs from the proposals
where stated below.

### PP-4: 18 library prefabs from models already in the repository

`tools/make_library_prefabs.py` writes them. Every model is checked against `assets/licenses/manifest.json` before a prefab is written,
and no model was downloaded or changed. The thumbnails were made with `tools/make_palette_thumbnails.py` and recorded with
`tools/record_original_assets.py`: 18 new entries in `assets/licenses/originals.json`, each naming the download it shows, and no
other entry changed.

| Folder | Prefabs | Models | Licence |
|---|---|---|---|
| buildings | Wooden Fence, Fence Corner, Fence Gate | Kenney Nature Kit `fence_simple`, `fence_corner`, `fence_gate` | CC0-1.0 |
| buildings | Chain-link Fence | Poly Haven `modular_chainlink_fence` | CC0-1.0 |
| level | Rock Cliff Block, Rock Cliff Corner, Rock Cliff Steps | Kenney Nature Kit `cliff_block_rock`, `cliff_cornerInner_rock`, `cliff_steps_rock` | CC0-1.0 |
| level | Stone Fire Pit, Wooden Bench, Street Lamp, Quiver Tree, Fern, Namaqualand Boulder, Namaqualand Cliff | Poly Haven models of those names | CC0-1.0 |
| characters | Fox (model), Rabbit (model) | OpenGameArt `fox.glb`, `rabbit.glb` | CC0-1.0 |
| characters | Warrior (model), Thin Zombie (model) | OpenGameArt `warrior.glb`, `thin-zombie.glb` | **CC-BY-3.0** (attribution; copying a prefab into a project carries its licence record) |

Changes from the proposal:

- **Library only.** The prefabs are listed in `assets/prefabs/library.json` and are not copied into every new project, which would
  add about 45 MB of Poly Haven and OpenGameArt files to each one. `StarterPalette.addTo` (new projects) copies only the starter set,
  as before. The palette now lists the library's prefabs beside a project's own, so a new project, which already has the starter
  prefabs, still offers them. Placing one copies it in (PP-1).
- **Left out:**
  - the character-creator glTFs in `assets/characters/`, which have no licence record in the manifest;
  - Poly Haven `shrub_01`, whose file is a row of several small variants rather than one plant;
  - the stone variants of the Kenney cliffs, which duplicate the rock ones;
  - Kenney's `cliff_corner_rock`, a sliver in one corner of its tile, replaced by the full-tile inner corner.
- **Scale** is the one the shipped samples already use for each model. **Colliders:** one box measured from the model for solid
  things, and a narrow trunk box for the tree and the lamp. Ferns and the character models have none: the character models'
  skinned meshes have no box that can be measured from the file alone.
- **Character models are statues.** They stand and play their idle animation, the status line says they have no behaviour, and they
  are named "(model)". Adding NPC Behaviour (PP-5) makes one move.
- Tool fixes made on the way: `make_palette_thumbnails.py` now reads `.gltf` as well as `.glb`, applies node rotations, ignores node
  transforms for skinned meshes (as glTF specifies), and renders the Characters folder. `record_original_assets.py` has a rule for
  Characters thumbnails.

### PP-5: TD-117, NPC Behaviour

The decision record is [`TD-117`](../technical-decisions.md). In summary:
- **Add Component → Game → NPC Behaviour** offers Idle, Wander, Patrol, Follow player, and Chase player. The inspector shows only the
  settings the chosen behaviour uses, and every change is one undo step.
- NPCs walk through a Nav Agent when the scene has navigation (round obstacles). Otherwise they head straight for their goal, through
  the character controller or by moving the transform.
- The web plays the same behaviours, always walking straight, because the web has no navigation.
- **Change from the draft:** "damage per touch" is not implemented, because there is no health or damage system. A touch's outcome
  goes through the scenario rules (a trigger collider on the NPC, and a rule "the player enters it"), and the inspector says so.
- The patrol is between the start and an offset, not along a path entity.

New tests: `NpcBehaviourComponentTest` (8, engine-scene) and `npcBehaviour.test.ts` (7, Vitest). `GameComponentSerializersTest` now
expects 47 serializers.

## 6. Full test run

**Not completed.** Both full runs on 2026-12-09 (`gradlew test --continue`, the second with `--max-workers=2`) were stopped by the
system for low memory. They were not restarted without the owner. The second run wrote results for these modules before it stopped:

| Module | Tests | Failures | Skipped |
|---|---|---|---|
| editor-core | 720 | 0 | 1 |
| editor-desktop | 268 | 1 (`SampleInventoryTest`, pre-existing, §3) | 0 |
| editor-terrain | 94 | 0 | 0 |
| editor-visualscript | 98 | 0 | 0 |
| editor-sculpt | 72 | 0 | 0 |
| editor-sprite | 66 | 0 | 0 |
| editor-audio | 57 | 0 | 0 |
| editor-animation | 17 | 0 | 0 |
| editor-character | 10 | 0 | 0 |
| engine-desktop | 178 | 0 | 0 |

The engine modules other than engine-desktop have no results from that run. `engine-scene`'s new `NpcBehaviourComponentTest`
passed 8/8 on its own. The web: Vitest 69 files, 665 / 665.

## 7. Manual checks for the owner (Manually Not Verified, Headless Environment)

1. Open the A15 fixture (it has no `prefabs/buildings`). Open Buildings: the tiles show with the "Built-in library" note.
2. Place a CC0 House: it appears, and `prefabs/buildings/CC0 House.prefab` plus its models are now in the project. Save, reopen: the
   house is still there.
3. Open Characters: Player and Spawn Point appear as tiles (they have no thumbnail yet), with the four character models. Place a
   Player, then try a second: it is refused.
4. Choose a building tile and press ] twice: the status says 30°, the facing line turns, and the placed building stands turned.
5. Place a second copy over the first: the ring turns red, the status names the building, and nothing is placed. Beside it, it
   places.
6. Press Esc: placing stops, and a click on the ground places nothing.
7. On the web Studio: arm a tile, press ] three times, and click: the placed object stands at 45°.
8. In any project, open Buildings: Wooden Fence, Fence Gate and Chain-link Fence show with thumbnails, and their tooltip says "Built-in
   library". Place a fence: `prefabs/buildings/Wooden Fence.prefab` and its model appear in the project. Make a new 3D project: it does
   **not** contain the library prefabs.
9. Place Thin Zombie (model): the status says it has no behaviour. Add Component → Game → NPC Behaviour, choose Chase player, and set
   "Sees player within" to 800. Play with a player nearby: the zombie runs at the player. Walk away: it goes back.
10. Give the zombie a Box Collider 3D set as a trigger, and add a rule "the player enters Thin Zombie → End scenario: Defeat". Play:
    touching it ends the game.
11. On the web, open a scene saved with an NPC and press Play: it moves the same way, walking straight.
