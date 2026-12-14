# Genre Conversion — 3D Action RPG to a Native 2D Platformer (`GENRE-CONVERT`, `TD-119`)

| | |
|---|---|
| Brief | Owner brief "UrGameForge — Genre-Driven Rendering Architecture" (2026-12-12) |
| Decision | [`TD-119`](../technical-decisions.md), approved 2026-12-12 ("yes please proceed") on the assessment and proposal below |
| Built by | Claude Code |
| Git | start `460ada3`, end `460ada3`, branch `phase-12-3d-foundation`; nothing staged, committed or pushed |
| Status | **Implemented and Integrated.** Screenshots taken by the editor and looked at by the agent; **Manually Not Verified** by a person (keyboard play in the window) |

## 1. Rendering architecture assessment

- **One renderer pair, no second engine needed.** `SceneRenderer2D` draws sprites (`SpriteAnimatorComponent`), tile maps (`TilemapComponent`), shapes and text in painter's order with an orthographic camera; `SceneRenderer3D` draws models, terrain, lights and sky. Both draw every scene.
- **Rendering mode = the scene's game mode** (`TD-067`): 2D is Box2D (`PhysicsSystem2D`, 100 px/m), sprites and tile maps; 2.5D and 3D are Jolt (`PhysicsSystem3D`) and models. The mode also drives the editor's view and which components a scene offers.
- **Genres** (`GameGenres`, `TD-088`): per genre and mode a `GameTestProfile` (camera, movement, physics, keys, requirements), applied by `PlayProfiles` on the Play copy. Platformer + 2D (`Run2DMover`, a 2D follow camera) already played native 2D scenes.
- **`TD-118` Test As** only changes the camera and movement over the same 3D world: the brief's "same 3D game with a different camera". It stays, as the **2.5D** route (orthographic side view, 3D models, fixed plane).
- **Reusable:** `.sprite` files with tags, `TileMapData` with auto-tile rules, Box2D bodies and colliders, the Platformer + 2D profile, off-screen model drawing (`ModelPreview` for thumbnails).
- **Missing before this work:** scene conversion between modes; parallax backgrounds; sprite animation driven by 2D movement; any 2D art for this sample (third-party 2D packs are gated by `TD-099`); the hero model has no Jump animation.

## 2. Genre-to-renderer mapping

| Genre | Default | Overrides | How |
|---|---|---|---|
| Platformer / Side-scroller | 2D | 2.5D, 3D | 2D native; a 3D world converts (this work) or is tested from the side (`TD-118`) |
| Action RPG | 3D | 2.5D (isometric) | existing profiles |
| First-/Third-person Shooter, Racing | 3D | — | existing profiles |
| Pixel Art RPG, 2D Fighting | (planned) | — | not built: their gameplay would be invented |

The mapping is the existing `GameGenres` support table; no single renderer is hard-coded.

## 3. Architectural changes (`TD-119`)

- **Conversion makes a new scene.** `GenreConversionService` (editor-core) re-reads the open scene's **file**, refuses when there are unsaved changes, converts with `PlatformerConversion`, writes with `ConversionWriter` into a new `converted/<source>-platformer-2d[-n]/` folder (never over a file), checks that the source's SHA-256 is unchanged, and opens the result. *Project > Open Original Scene* goes back.
- **`PlatformerConversion`** (headless): ground, platforms, scenery, two parallax layers, sky, camera, player — see §4. Every part is recorded in `conversion.json` as CONVERTED, PLATFORM, SCENERY, BACKGROUND, OMITTED (reason) or MISSING (stand-in).
- **`ModelSpriteBaker`** (interface, editor-core) / **`GlModelSpriteBaker`** (editor-desktop, GL): draws a model side-on with an orthographic camera (`ModelPreview.renderSide`, `poseAt`, `animationDuration`) four times larger than needed, crops to what every frame draws, and turns it into pixel art (`PixelArt`: shrink, 12 shades per channel, one-pixel outline).
- **`ParallaxLayerComponent`** (engine-render, saved, registered in `GameComponentSerializers`) moves its entity with the camera by a factor.
- **`Run2DMover`** plays the sprite's `idle`, `run` (or `walk`) and `jump` tags and mirrors the sprite to face the way it runs.
- **`SceneFileController.getSourceFile()`**: the file a scene was read from, a read-only sample included.
- Licence records: rule in `tools/record_original_assets.py`; each converted sprite is recorded with the downloads it was drawn from (`derivedFrom`).

## 4. Asset conversion and generation strategy

| Source | 2D result | Source of the art |
|---|---|---|
| Hero (`BloodironKnight.glb`, Idle/Run/Walk/…; no Jump) | sprite with `idle` (4 frames), `run` (8), `jump` (1); Rigid Body 2D dynamic + box collider; Player | baked from the model's own animations; **Jump missing** → one Run frame, recorded as MISSING |
| Terrain `Valley.terrain` along the hero's line (z 1500) | 80 columns of 32-px auto-tiled ground, Box2D, walls at both ends, 10 tiles deep | heights from the terrain; tiles drawn by `GeneratedArt` (grass top, earth, outline) |
| Boulder, Crate, Rocks 1–7 (low colliders, drawn ≤ 60 % of a jump) | 9 static platforms; collider = the drawn pixels | baked from each model |
| Trees, bushes, animals near the line | 11 scenery sprites behind the player, no collision; animals play Idle | baked |
| Everything behind the line | 41 sprites in a near (½ camera speed) and a far (⅘) parallax layer, smaller and hazed, over hills drawn from the terrain's own rows | baked + `PixelArt.tint`; hills from terrain heights |
| Sun, Sky Light | left out (sprites are not lit); a generated sky gradient stands in | — |
| Help Text | left out: it describes the Action RPG keys | — |
| Umbrella Tree 9 | left out: in front of the line, it would hide the player | — |
| Camera | orthographic, 540 px high; Platformer + 2D makes it follow | — |

50 sprite files (355 KB in total), all derived from the sample's CC0 models or its terrain, or generated. No download, no third-party 2D pack, no silent substitute.

## 5. Implementation (files)

| Module | File | |
|---|---|---|
| engine-render | `components/ParallaxLayerComponent.java`, `components/serialization/ParallaxLayerComponentSerializer.java` (new) | parallax |
| engine-render | `play/Run2DMover.java` | sprite tags and facing |
| engine-render | `ModelPreview.java` | `renderSide`, `poseAt`, `animationDuration`, `getBounds` |
| engine-desktop | `GameComponentSerializers.java` | registers the parallax serializer |
| editor-core | `convert/PlatformerConversion.java`, `ConversionRecord.java`, `ConversionWriter.java`, `GenreConversionService.java`, `ModelSpriteBaker.java`, `PixelArt.java`, `GeneratedArt.java` (new) | the conversion |
| editor-core | `file/SceneFileController.java` | `getSourceFile()` |
| editor-desktop | `convert/GlModelSpriteBaker.java` (new) | GL baking |
| editor-desktop | `EditorApplication.java` | Project menu actions, aid `GDXUNITY_EDITOR_CONVERT=<platformer:2d|original>[,original][,play]` |
| editor-desktop | `audit/AssetSupportMatrix.java` | a rule for `converted/` files |
| tools | `record_original_assets.py` | licence rule for converted sprites |
| assets | `converted/action-rpg-valley-3d-platformer-2d/` (new: scene, `conversion.json`, 50 sprites), `licenses/originals.json` (50 records added, none changed) | the converted sample |
| docs | `technical-decisions.md` (`TD-119`), `specifications/backend-support-matrix.md` (Parallax Layer row), generated tables in `reports/world-first-ux-audit.md`, `reports/sample-asset-migration-inventory.md`, `specifications/asset-support-matrix.md` | |
| tests | `GenreConversionAcceptanceTest`, `ParallaxLayerComponentTest`, `PixelArtTest` (new); `ActionInventoryTest`, `GameComponentSerializersTest` (counts) | |

## 6. Tests

| Command | Result (XML reports) |
|---|---|
| `:editor-desktop:test --tests "*GenreConversionAcceptanceTest"` | 1/0 before the last change (platform limit 0.8 → 0.6): Tests A (2D scene, no 3D model/collider/terrain/physics, Box2D, tile map, parallax, orthographic camera; hero runs right and left, faces each way, jumps, lands; idle/run/jump tags), B/D (Open Original: same SHA-256, plays as Action RPG + 3D), C (Platformer + 2.5D), no project file changed, a second conversion goes to a new folder. **Re-run after the last change by Claude Code, 2026-12-12 17:32: 1/0** (exit 0). |
| `:engine-render:test --tests "*ParallaxLayerComponentTest"` | 3/0 |
| `:editor-core:test --tests "*convert.PixelArtTest"` | 4/0 (re-run at 17:01, after the last change) |
| Four-module run before the last change | `engine-render` 248/0, `editor-core` 762/0 (1 skipped, pre-existing), `editor-desktop` 303 with 9 audit failures and `engine-desktop` 182 with 3, all inventories that list my new actions, component and files; fixed (counts, homes, matrix rule, backend row, regenerated tables) and the audits re-run: all audit classes 0 failures, `BackendSupportMatrixTest` 4/0, `GameComponentSerializersTest` 1/0 |
| Final four-module run after the last change | **Stopped by Claude Code for low system memory before it produced results; not re-run.** |
| Targeted re-run, 2026-12-12 17:32 (`GenreConversionAcceptanceTest`, `ParallaxLayerComponentTest`, `PixelArtTest`) | 1/0, 3/0, 4/0, exit 0. The full four-module run is still not repeated (about 2 GB of RAM free). |
| Editor smoke runs at 1920×1080 (five screenshots) | 0 errors each, exit 0 |

## 7. Screenshots (1920×1080, taken by the editor, looked at by the agent)

All in [`evidence/genre-convert/`](../evidence/genre-convert/):

| File | Shows |
|---|---|
| [`conv-01-action-rpg-3d-play-1920x1080.png`](../evidence/genre-convert/conv-01-action-rpg-3d-play-1920x1080.png) | **Before:** the sample playing as 3D Action RPG: perspective camera behind the knight, low-poly trees, rocks, terrain |
| [`conv-02-platformer-2d-play-1920x1080.png`](../evidence/genre-convert/conv-02-platformer-2d-play-1920x1080.png) | **Test A:** Project > Convert to 2D Platformer, then Play: pixel-art knight sprite on stepped grass-and-earth tiles, rock and crate platforms, pixel trees, hazed parallax trees and hills, sky gradient; status "Playing as Platformer / Side-scroller + 2D." |
| [`conv-03-platformer-2d-editor-1920x1080.png`](../evidence/genre-convert/conv-03-platformer-2d-editor-1920x1080.png) | the converted scene open in the editor in 2D (2D tools, tile map, the Outline listing Sky, Hills and the layer sprites) |
| [`conv-04-back-to-original-3d-play-1920x1080.png`](../evidence/genre-convert/conv-04-back-to-original-3d-play-1920x1080.png) | **Tests B/D:** from the converted scene, Open Original Scene and Play: the Console reads "Opened the original samples/action-rpg-valley-3d.json: the same file that was converted." then "Playing as Action RPG + 3D."; the view matches `conv-01` |
| [`conv-05-original-as-2-5d-play-1920x1080.png`](../evidence/genre-convert/conv-05-original-as-2-5d-play-1920x1080.png) | **Test C:** the original tested as Platformer + 2.5D (`TD-118` Test As): the existing perspective side camera over the 3D world, running across the screen; "Testing as Platformer / Side-scroller + 2.5D" |

## 8. Risks and outstanding decisions

- **Look:** baked sprites read as pre-rendered 3D in pixel-art form, not hand-drawn pixel art. The knight's big sword and shield make its silhouette busy at 2 px per pixel.
- **No jump animation** in the knight model: the `jump` tag is one Run frame (recorded MISSING). A real jump needs an animation made or imported.
- **Playability** checked by the automated test (runs both ways, jumps, lands, tags change) and the screenshots; **no person has played it** with the keyboard. The valley's slopes are steps of one 32-px tile, which the player jumps up.
- **Depth collapse:** all low obstacles anywhere in depth are put on the play line at their x, so some rocks stand side by side or stack; trees and bushes stay scenery.
- **Only 3D/2.5D → 2D Platformer** converts. Test B is "back to the original" (agreed); generating 3D from a native 2D game is not built. Pixel Art RPG and 2D Fighting remain planned.
- **Web:** the converted scene has not been opened in `engine-babylon`; its support matrix lists `ParallaxLayerComponent` as not supported there (layers would stay where placed).
- **Repository:** `assets/converted/` (355 KB) is new and recorded; whether it should ship with the samples is the owner's decision.

## 9. Follow-up: choosing the genre draws it (`TD-120`, 2026-12-12)

The owner asked that selecting a genre makes the rendering match it; approved as `TD-120` ("yes proceed").

| | |
|---|---|
| Mapping | `GameGenres.defaultMode`: Platformer → 2D; Action RPG, First-/Third-person Shooter, Racing → 3D; the rest none (keep the scene's mode) |
| Switch | `editor-core` `convert/GenreSwitch.java` (new): set the genre / convert / open the earlier conversion / open the original / say there is no conversion |
| Service | `GenreConversionService.findConversion` (earlier conversion of the same file at the same SHA-256) and `openConversion` |
| UI | `GameGenreSelector` takes a chooser; `EditorApplication` passes `GenreSwitch.choose` to both drop-downs (World Settings, footer) |
| Aid | `GDXUNITY_EDITOR_CONVERT` runs steps in order, adds `genre:<id>` |
| Tests | `GenreSwitchRenderingTest` (new, editor-desktop): Platformer on the 3D sample opens a 2D scene with no models that plays as Platformer + 2D; Action RPG there opens the unchanged original that plays as Action RPG + 3D; Platformer again reopens the same conversion (one folder); Action RPG on the native `platformer-2d` sample stays 2D and says why; no project file changed. `GameGenresTest` +1 |

**Runs** (Claude Code, 2026-12-12, HEAD `460ada3`, nothing committed):

| Command | Result |
|---|---|
| `:engine-scene:test --tests "*GameGenresTest"`, `:editor-desktop:test --tests "*GenreSwitchRenderingTest" --tests "*GenreConversionAcceptanceTest"` | 13/0, 1/0, 1/0, exit 0 |
| `:engine-scene:test` (full) | 292 tests, 0 failures, exit 0 |
| `:editor-core:test` (full) | 762 tests, 0 failures, 1 skipped (pre-existing), exit 0 |
| `:editor-desktop:test` (full) | 309 tests, 2 failures, exit 1: `ActionInventoryTest` (my edits had rewritten `EditorApplication.java` with CRLF line endings, so a source check looking for an LF line break failed; the 14 files I edited were set back to LF, the repository's `eol=lf`) and `SampleInventoryTest` (its generated table lists which tests use each sample: `GenreSwitchRenderingTest` added to two rows, regenerated with `GDXUNITY_UPDATE_AUDIT=1`). Re-run of every `audit` class plus the two genre tests: 69 tests, 0 failures, exit 0. The full suite was not run a second time |
| Editor smoke 1920×1080, `--scene samples/action-rpg-valley-3d.json --smoke-test`, `GDXUNITY_EDITOR_CONVERT=genre:platformer,play` | 180 frames, 0 errors, exit 0 |
| same, `GDXUNITY_EDITOR_CONVERT=genre:platformer,genre:action-rpg,play`, `GDXUNITY_EDITOR_DRAWER=General` | 180 frames, 0 errors, exit 0 |

Both runs reopened the existing `assets/converted/action-rpg-valley-3d-platformer-2d/` (its record's SHA-256 matches the sample); no new folder or file was written under `assets/`.

**Screenshots** in [`evidence/genre-select/`](../evidence/genre-select/), looked at by the agent:

| File | Shows |
|---|---|
| [`select-01-platformer-2d-play-1920x1080.png`](../evidence/genre-select/select-01-platformer-2d-play-1920x1080.png) | Platformer chosen on the 3D sample, then Play: the 2D version (tile ground, pixel sprites, parallax); Console "Opened the 2D Platformer version made earlier from action-rpg-valley-3d.json, which is unchanged since"; "Playing as Platformer / Side-scroller + 2D." |
| [`select-02-back-to-action-rpg-3d-play-1920x1080.png`](../evidence/genre-select/select-02-back-to-action-rpg-3d-play-1920x1080.png) | then Action RPG chosen, then Play: the 3D original again; World Settings shows Game Genre Action RPG, Game Mode 3D; "Playing as Action RPG + 3D." |

**Manually Not Verified:** no person has clicked the drop-down or played either result with the keyboard.

**Limitations:** no 2D → 3D conversion (says so instead); the drop-down's entries do not say that a choice opens another scene; choosing Platformer on a 3D scene now opens the 2D version, so Platformer + 3D on an existing 3D world is reached only through Test As (or a scene already saved as Platformer + 3D, such as the 3D platformer templates).

## 10. Follow-up: a snappier 2D jump (2026-12-12)

The owner found the Platformer + 2D jump floaty (650 px/s under plain gravity: about 0.66 s up, 1.3 s in the air). `Run2DMover` now sets the body's gravity scale by phase: ×2.5 while rising with Space held (`PLATFORMER_2D_RISE_GRAVITY_SCALE`), ×4 falling or once Space is let go (`PLATFORMER_2D_FALL_GRAVITY_SCALE`, so a tap is a short hop), both times the body's own scale. The jump speed is derived from `PLATFORMER_2D_JUMP_HEIGHT` (215 px, unchanged, so the converted level's platforms and other 2D levels still fit; `PlatformerConversion.jumpReach` uses the rise gravity): about 1027 px/s, at the top after about 0.42 s, about 0.75 s in the air. Applies to every scene played as Platformer + 2D.

Tests (exit 0): `Platformer2DProfileTest.shouldJumpSnappilyToTheFullHeightWhenHeldAndLowerWhenTapped` (new; full height within 10 %, under 0.85 s in the air, a tap below 80 % of it), `Platformer2DProfileTest` 3/0, `GameGenresTest` 13/0, `GenreConversionAcceptanceTest` 1/0, `GenreSwitchRenderingTest` 1/0; full `engine-render` 249/0, `engine-desktop` 182/0. **Manually Not Verified:** the feel is for a person to judge with the keyboard.

