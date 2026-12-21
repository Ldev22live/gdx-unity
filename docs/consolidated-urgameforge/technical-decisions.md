# urGameForge — Consolidated Technical Decisions (`TD-001`–`TD-119`)

Authoritative register of architectural and engineering decisions for **urGameForge** (`gdx-unity`). Approved decisions are binding; overriding an approved decision requires a new `TD-xxx` record and explicit owner approval (`AGENTS.md` §0).

---

## 1. Current Active Binding Overrides & Compatibility Rules

| Rule | Binding Decision(s) | Operational Requirement |
|---|---|---|
| **Default Editor Shell (`V01`/`V08`)** | **`TD-112`** *(Approved 2026-11-30)* | `WorldShell.Style.STUDIO` (`urGameForge` header, top workspace tabs + `Isometric` dropdown, focused 7-icon left rail, collapsible right `Properties` with `World Settings` General/Players/Rules, shared bottom `Assets \| Layers \| Console` + map size + `Saved ✓` status bar, disabled `AI Assistant`) **supersedes `TD-107`'s `WORLD` layout as the default**. |
| **`WORLD` Fallback Retention** | **`TD-112`**, `TD-107` | `WorldShell.Style.WORLD` **must remain selectable** via `Settings → Panels → Switch Studio / World Layout` and `GDXUNITY_EDITOR_LAYOUT=world` until owner sign-off on **`V09`**. |
| **Package & Schema Compatibility** | **`TD-112`**, `TD-004`, `TD-010`, `TD-106` | Rebrand to `urGameForge` is **visible UI only**. Preserve Java root package `io.github.ldev22live.gdxunity`, Scene JSON `schemaVersion: 1`, `project-manifest.json` `contractVersion: 1`, and existing `.terrain`/`.material`/`.sprite`/`.graph`/`.anim`/`.song`/`.mesh` formats with lossless unknown-data preservation (`PreservedComponent`, `PreservedFields`). |
| **Visual Rendering Pipeline (`V03`–`V05`)** | **`TD-113`** *(Approved 2026-11-30)* | Governs world-space tiled PBR terrain splatting & slope transitions (`V03`), sunlit lighting/shadows/sky presets scaled via `RenderQuality3D` (`V04`), and depth-tinted shoreline water & visual waterfalls (`V05`, visual-only in Alpha). Any new `.terrain` fields must remain optional and backward-compatible with `version: 1`. |
| **Cross-Engine & Scenario Contracts** | `TD-106`, `TD-108`, `TD-109`, `TD-110`, `TD-111` | `TD-106` contract + SHA-256 digests + capability negotiation; `TD-108` Players & ownership; `TD-109` deterministic non-chaining Scenario Rules; `TD-110` web Play profiles (Action RPG 3D & Platformer 2.5D only); `TD-111` Playwright Chromium E2E (dev-only). |
| **Installers and Android game player** | **`TD-123`** *(Requested by owner 2026-12-21)* | Windows `.msi` and Debian-based Linux `.deb` (x64 and arm64) from jpackage, built locally (WiX on Windows, WSL for the `.deb`; `tools/installers/README.md`). Android gets a **player for exported games**, not the editor (Proposed plan `AND-1`–`AND-5`, needs the Android SDK and owner approval of the module split). |
| **Full rebrand: launchers, packages, logo** | **`TD-122`** *(Requested by owner 2026-12-21)* | Completes `TD-112`: packaged launchers `urGameForgeEditor` / `urGameForgeGame`, vendor, zip, web package `urgameforge-web`, env vars `URGAMEFORGE_*`, User-Agent `urGameForge/<version>`, and a new anvil-and-spark logo (`tools/make_icons.py`, `urgameforge*` icons, web SVG). Format identifiers stored in users' files keep the old name (see entry). |
| **Character animation by movement** | **`TD-121`** *(Approved 2026-12-13)* | A saved `CharacterAnimationComponent` plays a 3D character model's own Idle, Walk, Run, Jump, Fall, Land, Attack and Death clips from how its Character Controller 3D moves, blending between them; a clip the model lacks is never played or invented (fallbacks and a "no clip for" list instead). F attacks in a genre profile's Play, a fall or a lost scenario plays Death. Shift walks (new `InputAction.WALK`). The four cartoon genre samples use KayKit heroes with it. |
| **Choosing a genre draws it** | **`TD-120`** *(Approved 2026-12-12)* | Each genre has a game mode it is made in (Platformer 2D; Action RPG, the shooters, Racing 3D). Choosing a genre in the Game Genre drop-down opens the scene in that mode without changing the scene in place: a 2D Platformer version (an up-to-date earlier conversion, or a new one), or the original of a converted scene. Where no conversion exists the genre is set and the message says the scene keeps its mode. |
| **Genre conversion (2D Platformer)** | **`TD-119`** *(Approved 2026-12-12)* | Switching a 3D scene to 2D Platformer makes a new native 2D scene (tile ground, sprites drawn from the scene's own models, Box2D, parallax) in `converted/`; the original is never written and opens again from the converted one; `conversion.json` lists what was converted, left out or missing. |
| **Test As (genre switching)** | **`TD-118`** *(Approved 2026-12-12)* | A scene is tested as another genre and dimension through `playAs`; its `gameGenre` and `gameMode` and the editor's view do not change. 2D over a 3D world is an orthographic side view on the world's own 3D physics, never a conversion. Switching during Play restarts Play. |
| **Placeable NPCs (`PP-5`)** | **`TD-117`** *(Approved 2026-12-09)* | NPC Behaviour is a fixed set (Idle, Wander, Patrol, Follow, Chase) with no code run. It walks through the existing Nav Agent or character controller. A touch's outcome belongs to scenario rules; there is no health or damage system. |
| **Production-First Strategy, UrConnex Boundary & Future AI Gate** | **`TD-116`** *(Approved 2026-12-08)* | Desktop (`LibGDX`) and Web (`Vite + Babylon.js`) must reach full standalone & UrConnex-backed production readiness (**Phases 1–4**) **before** any AI or creative-generation functionality (**Phase 5**, `A18`/`A19`) is implemented or integrated. Freezes `editor-core` `ModelProviderRegistry`; keeps `AI Assistant` disabled; mandates engine-neutral `TD-106` portability, declared-file manifests, third-party provenance/licences, case-insensitive path uniqueness, and zero dependency on internal UCX-AI / TrueForge APIs. |

---

## 2. Key Recent Decisions in Full Detail (`TD-106`–`TD-123`)

### TD-123: Installers for Windows and Debian-Based Linux; Android Player for Exported Games (`INSTALL`, `AND`)
- **Status:** Part 1 (installers) **Requested by owner (2026-12-21)** and implemented. Part 2 (Android) **direction chosen by owner (2026-12-21)**: "Android player for exported games" over a web-editor APK; the module plan below is **Proposed** and needs owner approval before any module is created (`AGENTS.md` §4). Builds on `TD-033` (jpackage) and `TD-046` (game export).
- **Part 1 — Decision (installers):**
  1. One jpackage installer per OS, each built on that OS: `.msi` on Windows (per-user, Start menu group `urGameForge`, desktop shortcut, licence page, fixed upgrade UUID), `.deb` on Debian-based Linux (package `urgameforge`, `/opt/urgameforge`, menu entry, `Depends` on the run-time-loaded OpenGL/X11/ALSA libraries). macOS `.dmg` is unchanged and unverified.
  2. Built locally, as the owner chose over CI: the `.msi` needs WiX (3.14 for every JDK; WiX 4+ only with JDK 24+ jpackage, detected from the JDK's `release` file); the `.deb` is built from Windows in WSL by `tools/installers/build-deb-wsl.ps1`/`.sh`, which build in a Linux-side copy so Windows and Linux outputs never mix.
  3. Linux arm64 is supported: `jolt-jni-Linux_ARM64` natives, `JoltNatives` maps `linux`+`aarch64`, and the package keeps only the host CPU's natives.
- **Part 2 — Android (Proposed plan):** the editor cannot run on Android (runtime `javac`/Kotlin compiler, LWJGL3 windows, tinyfd dialogs). Exported games can, because they need no compiler. Facts checked 2026-12-21: `jolt-jni-Android:6.2.0` ships `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` and `riscv64`; LibGDX 1.14.2 has `gdx-backend-android`; `engine-desktop` mixes the shared game runtime with LWJGL3-only code (`DesktopLauncher`, `OggClips` uses the LWJGL3 Ogg decoder, tinyfd).
  - `AND-1` Move the platform-neutral game runtime (`GameSession`, `GameRenderer`, `GameScripts`, script registry/binder, `GameComponentSerializers`, audio mixing) from `engine-desktop` into a new `engine-game` module; `engine-desktop` keeps only the LWJGL3 launcher, tinyfd and Ogg decoding. No behaviour change; all existing tests stay green.
  - `AND-2` New `engine-android` module (Android Gradle Plugin, `gdx-backend-android`, LibGDX and Box2D natives, `jolt-jni-Android`): an `AndroidLauncher` that plays a project packed in the APK's assets; Android audio decodes Ogg natively. Check shaders on OpenGL ES 3.0.
  - `AND-3` Scripts on Android: the editor dexes the compiled Java/Kotlin script classes with a bundled D8 (R8 jar, Apache-2.0) at export; graphs run in the interpreter as they do today.
  - `AND-4` **File > Export Game > Android (APK)**: the editor fills a prebuilt player APK template with the project and dexed scripts, aligns and signs it with a bundled `apksigner` library (the user's keystore, or a generated one with a warning). End users need no Android SDK. Google Play (`.aab`) is later.
  - `AND-5` Touch: on-screen controls that drive the existing `InputAction`s of the genre profiles, and a phone-sized check of each sample.
  - **Prerequisites:** the Android SDK (Android Studio, or command-line tools with platform 35 and build-tools) on the build machine, an Android Gradle Plugin version that supports Gradle 9.6.1, and an Android device or emulator for checks.
- **Implementation Status:** Part 1 **Implemented** (`JoltPhysicsBackend3DTest.shouldNameUnsupportedPlatforms` covers Linux arm64); the `.msi` and `.deb` were **not built** on this machine on 2026-12-21 (no WiX, no WSL distribution) — Manually Not Verified. Part 2 **Not Started**.
- **Dependencies:** `TD-028` (Jolt), `TD-033`, `TD-035`, `TD-046`, `TD-122`.

### TD-122: Full urGameForge Rebrand of Launchers, Packages and Logo (`REBRAND`)
- **Status:** **Requested by owner (2026-12-21)** ("rebrand this app from forgeroom into urGameForge including logos"). **Completes `TD-112`** (visible name) and supersedes the remaining packaging names of `TD-042`; `TD-112`'s package and schema compatibility stays in force.
- **Decision:**
  1. Packaged names: jpackage launchers `urGameForgeEditor` and `urGameForgeGame` (`GameExporter.EDITOR_LAUNCHER_NAME`, `LAUNCHER_NAME`), vendor `urGameForge`, zip `urGameForgeEditor-<version>-<os>-<arch>.zip`, game runtime install folder `urGameForge`, macOS bundle id prefix `urgameforge.game.`, signing password variable `URGAMEFORGE_SIGN_PASSWORD`, test variables `URGAMEFORGE_UPDATE_GOLDEN` and `URGAMEFORGE_WRITE_FIXTURES`.
  2. Web: npm package and archive `urgameforge-web`, `deploy/nginx-urgameforge.conf`, Docker image and container `urgameforge-web`, default site folder `/var/www/urgameforge`.
  3. Logo: a white anvil under an orange spark on the editor's blue gradient, drawn by `tools/make_icons.py` from one shape list into `editor-desktop/packaging/icons/urgameforge.{ico,png,icns,svg}`, `urgameforge-icon-{32,64,128,256}.png` in the editor and game runtime resources, and `engine-babylon/public/urgameforge-logo.svg` (web favicon and header logo).
  4. Kept on purpose, because they are stored in users' files or derive stable ids: `// forgeroom-graph:begin v1` / `:end` in generated scripts, `.forgeroom-save-journal.json` and `.forgeroom-save.lock`, the glTF extras key `forgeroomMeshSource`, the heightmap PNG chunk `forgeroom.heightRange`, the `forgeroom/...` uuid5 namespaces of the sample generators, and checksummed asset files (glTF `generator` fields, licence manifest `retrievedWith` records). Historical reports and evidence are not rewritten.
- **Consequences:** a game exported by an editor packaged before this change still has `ForgeroomGame` files; exporting again from a new package gives `urGameForgeGame`. Scripts that set `FORGEROOM_SIGN_PASSWORD` must use the new name.
- **Implementation Status:** **Implemented** (automated tests: `ProductNameTest`, `GameExporterTest`, `GameExportRuntimeTest`, `GraphSourceInterchangeTest`, web `sourceInterchange.test.ts`); new logo in the running editor and in a packaged build **Manually Not Verified**.
- **Dependencies:** `TD-033` (packaging), `TD-046` (game export), `TD-095` (User-Agent), `TD-112`.

### TD-121: Character Animation Driven by Movement (`CHAR-ANIM`)
- **Status:** **Approved by owner (2026-12-13)**, on the proposal that answered the brief "Simplify Existing Sample Games, Integrate Available Assets and Apply Character Animations" ("A reusable animation component (an engine change, recorded as TD-121)…"), with the owner's choices: the four cartoon genre samples, KayKit heroes, Death on a fall or a lost scenario, samples edited in place with before-copies kept. **Adds to `TD-088`** (Play profiles; one new input action, below) and **`TD-031`** (model clips); both stay in force otherwise.
- **Decision:**
  1. **`CharacterAnimationComponent`** (engine-render, saved by `CharacterAnimationComponentSerializer`, in Add Component under Rendering 3D as "Character Animation", Inspector `CharacterAnimationComponentEditorProvider`). Put on a character's model or on the character; it plays the nearest model at or below it and reads the nearest Character Controller 3D at or above it (`PhysicsSystem3D.hasCharacter`, `getCharacterVelocity`, `isCharacterGrounded`), so it works with any mover: a genre profile's, a script's or a graph's.
  2. **States** (`CharacterAnimationStateMachine`, pure and headless): Idle, Walk and Run by ground speed (with a margin round the run threshold), Jump when the ground is left upward, Fall when it comes down or after a short grace off an edge, Land after a real fall, Attack once on the ground, Death until revived. Walk and Run play at the ground speed over their reference speeds (0.5–2.2×).
  3. **Clips are the model's own.** Each state uses the clip set for it in the Inspector (the drop-down offers only clips the model has) or the model's clip named for it (case ignored, common names known: `Running`, `Jump_Land`, `Dead`…). **A clip the model does not have is never played.** Fallbacks are stated, not invented: Run ↔ Walk at another speed, Jump ↔ Fall, Land skipped, Idle the rest pose, Attack and Death do nothing (`attack()` / `die()` return false); `missingStates()` and the Inspector list them.
  4. **Blending:** `ModelComponent.crossFadeTo(clip, seconds)` keeps the old clip running while it fades; `ModelPoser.pose(from, fromTime, clip, time, weight)` blends the two (libGDX `applyAnimations`). Runtime only, nothing saved.
  5. **Gameplay hooks:** during a genre profile's Play the fire key (F or Ctrl) attacks (`setAttackInput`, wired by `PlayProfiles.apply`); a player whose scenario ends in DEFEAT dies; `FallRespawner` plays Death (held where the player fell that deep, at most 2 s) before putting the player back and reviving it.
  6. **Walk key:** profiles run at their speed; **Shift walks** at 40 % (`InputAction.WALK`, `MovementSetup.speedNow`), so Walk is reachable in Play. This adds one action to `TD-088`'s mapping; remapping stays out of scope.
  7. **Samples** (`tools/make_cartoon_samples.py`, deterministic): Valley Knight, Courtyard Barbarian, Yard Ranger (attack = its Shoot clip), Platformer Rogue (in place of the Detective Bunny and its playback script), each with the component; placed scenery under one Scenery group; one goal per sample (`TD-109`: welcome, objective, trigger area, victory); help text states the goal and keys. The KayKit heroes carry 12 clips merged from the KayKit Character Animations pack (CC0, imported with `PackImporter`, `tools/merge_kaykit_clips.py`).
- **Rationale:** the samples showed one looping clip (or needed a sample script to switch clips). A component that reads the physics works for every genre and every character, and the clip list comes from the file, so nothing is faked.
- **Alternatives considered:** a script per sample (`CharacterVisualPlayback`: kept for existing scenes, but not reusable from the Inspector); a visual animation-graph editor (much larger; not asked for); a separate Attack key (F is already the profiles' action key).
- **Implementation Status:** Implemented and Integrated; **Manually Not Verified** for the look of the blends and clips in a window (headless tests drive the states with real Jolt physics; screenshots in the report). Tests: `CharacterAnimationStateMachineTest`, `CharacterAnimationComponentTest`, `ModelPoserTest`, `ModelComponentTest` (cross-fade), `CharacterAnimationSamplesTest`, `PlatformerChaseProfileOnJoltTest`, `CartoonSampleUpgradeTest`, `InputMappingTest`, `ComponentCloningAndSerializationCoverageTest`. Report: [`reports/sample-character-animation.md`](reports/sample-character-animation.md).
- **Not covered:** the web runtime reports the component as unsupported (it keeps the saved clip); no upper-body layering (an attack while running stops the run pose); Hit, Block and Interact clips are in the files but no state plays them; Gobkit characters have no Jump, Fall or Land clips (their fallbacks are listed); the profiles' movers keep turning a dying player.
- **Dependencies:** `TD-028`, `TD-031`, `TD-049`, `TD-088`, `TD-109`.

### TD-120: Choosing a Genre Draws the Scene the Way the Genre Is Made (`GENRE-SELECT`)
- **Status:** **Approved by owner (2026-12-12)** ("yes proceed"), on the proposal that followed the owner's note "when you select the genre the rendering should match that genre". **Amends `TD-088`** (choosing a genre only set the genre), **`TD-118`** and **`TD-119`** (conversion only from the Project menu); all stay in force otherwise.
- **Decision:**
  1. **A genre has a game mode it is made in** (`GameGenres.setDefaultMode` / `defaultMode`): Platformer / Side-scroller → 2D; Action RPG, First- and Third-person Shooter, Racing → 3D. Adventure, the strategies, Puzzle, Simulation and Sandbox have none and keep the scene's mode. The game mode decides the renderer and physics (`TD-067`), so this is the genre-to-renderer mapping.
  2. **Choosing a genre in the Game Genre drop-down** (World Settings and the footer) goes through `GenreSwitch` (editor-core): when the scene is already in the genre's mode, or the genre has none, only the genre is set, as before. Otherwise, **without changing the open scene's file**: Platformer on a 3D or 2.5D scene opens its 2D Platformer version, an earlier conversion when one was made from the file as it is now (`GenreConversionService.findConversion`, matched by source path and SHA-256), else a new one (`TD-119`); a 3D genre on a converted scene opens the original (then sets the genre there); any other change of mode has no conversion yet, so the genre is set and the status message says the scene is still drawn in its mode.
  3. **Overrides stay:** Game Mode still sets the mode apart from the genre; Test As still tests other pairs without changing the scene (`TD-118`, the 2.5D route). A scene that is saved as Platformer + 3D (the 3D platformer templates) keeps that until the genre is chosen again.
  4. Testing aid: `GDXUNITY_EDITOR_CONVERT` runs its steps in order and takes `genre:<id>` (as the drop-down) besides `platformer:2d`, `original` and `play`.
- **Rationale:** the owner asked that choosing a genre changes the rendering. The conversion (`TD-119`) already makes the real 2D game; the drop-down now reaches it. Opening a separate scene keeps the original recoverable and avoids making a new copy on every switch.
- **Alternatives considered:** converting in place (destroys the original); switching only the game mode (a 3D world drawn by the 2D renderer is empty, and that is "the same game with a different camera"); one drop-down entry per genre and mode (a larger UI change, not asked for).
- **Implementation Status:** Implemented and Integrated; **Manually Not Verified** (screenshots taken by the editor and looked at by the agent; the drop-down was not clicked by a person). Tests: `GenreSwitchRenderingTest`, `GameGenresTest.shouldMapEachGenreToTheGameModeItIsMadeInWhenChosen`. Report: [`reports/genre-conversion-2d-platformer.md`](reports/genre-conversion-2d-platformer.md) §9.
- **Not covered:** a 2D → 3D conversion (a native 2D scene stays 2D when a 3D genre is chosen, and says so); Platformer + 3D on an existing 3D world is now reached only through Test As, since choosing Platformer opens the 2D version; the genre change itself is still not an undo step and does not mark the scene unsaved (`TD-088`); the drop-down's entries do not yet say that choosing them opens another scene.
- **Dependencies:** `TD-067`, `TD-088`, `TD-118`, `TD-119`.

### TD-119: Genre Conversion — a Native 2D Platformer Made from a 3D Scene (`GENRE-CONVERT`)
- **Status:** **Approved by owner (2026-12-12)** ("yes please proceed"), on the architecture assessment and proposal that answered the owner's brief "Genre-Driven Rendering Architecture". Adds to `TD-118` (Test As stays the way to test a 3D world from the side, the 2.5D route) and `TD-067` (a scene's game mode decides its renderer and physics).
- **Decision:**
  1. **Rendering mode is the scene's game mode** (`TD-067`): 2D draws sprites and tile maps with Box2D, 2.5D and 3D draw models with Jolt. No second renderer: a converted game is drawn by the existing `SceneRenderer2D`.
  2. **Switching a 3D scene to 2D Platformer makes a new scene** (*Project > Convert to 2D Platformer…*, `GenreConversionService`): the source file is read again, never written, and its SHA-256 is recorded; the result goes into a new folder `converted/<source>-platformer-2d[-n]/` with its sprites and `conversion.json`; nothing is ever overwritten. *Project > Open Original Scene* goes back and says whether the original is still the converted file.
  3. **What the conversion makes** (`PlatformerConversion`, headless): the terrain along the player's line becomes auto-tiled ground (`TilemapComponent`, Box2D) with walls at both ends; every model becomes a sprite drawn side-on from that model (`ModelSpriteBaker`; the editor's `GlModelSpriteBaker` renders it orthographically with `ModelPreview.renderSide`, shrinks, posterizes and outlines it, `PixelArt`); low solids (collider *and* drawing low enough to jump onto) become static Box2D platforms; things near the line are scenery; things behind go into two parallax layers over hills drawn from the terrain's own rows (`GeneratedArt`); things in front are left out; the player becomes a dynamic Rigid Body 2D with a box collider and a sprite with `idle`, `run` and `jump` tags from its own animations. Units: 1 cm = 0.5 px; every sprite pixel is 2 px.
  4. **Nothing is substituted silently:** `conversion.json` lists each part as CONVERTED, PLATFORM, SCENERY, BACKGROUND, OMITTED (with the reason) or MISSING (with the stand-in, e.g. a jump pose taken from Run when the model has no Jump).
  5. **New engine pieces:** `ParallaxLayerComponent` (saved, `ParallaxLayerComponentSerializer`); `Run2DMover` plays a sprite's `idle`/`run`/`jump` tags and mirrors it to face the way it runs; `ModelPreview.renderSide`, `poseAt`, `animationDuration`, `getBounds`.
  6. Licence: converted sprites are recorded in `assets/licenses/originals.json` (`TD-099`) with `derivedFrom` the downloads they were drawn from (rule in `tools/record_original_assets.py`).
- **Rationale:** the brief rules out "the same 3D game with a different camera" (that is `TD-118`'s side view, kept as the 2.5D route). Baking from the sample's own CC0 models keeps the art licence-clean and consistent without new downloads (2D packs stay gated by `TD-099`).
- **Alternatives considered:** converting the scene in place (destroys the original); a second 2D renderer (the existing one already draws sprites, tile maps and Box2D); third-party 2D art (gated, not approved); generating 3D from a native 2D game (out of this slice; the owner accepted "back to the original" as Test B).
- **Implementation Status:** Implemented and Integrated; **Manually Not Verified** (screenshots taken by the editor and looked at by the agent; keyboard play by a person not done). Tests: `GenreConversionAcceptanceTest` (Tests A–D), `ParallaxLayerComponentTest`, `PixelArtTest`. Report: [`reports/genre-conversion-2d-platformer.md`](reports/genre-conversion-2d-platformer.md).
- **Not covered:** only 3D/2.5D → 2D Platformer converts; Pixel Art RPG and 2D Fighting stay planned; baked sprites read as pre-rendered 3D, not hand-drawn; the web editor does not draw `ParallaxLayerComponent`.
- **Dependencies:** `TD-066`, `TD-067`, `TD-088`, `TD-099`, `TD-105`, `TD-118`.

### TD-118: Test As — Testing a Scene as Another Genre and Dimension (`GENRE-SWITCH`)
- **Status:** **Approved by owner (2026-12-12)** ("yes, you build it"), on the proposal that followed the owner's brief "Dynamic Genre Switching and Test Environment Conversion". **Amends `TD-088`** (Play profiles) and **`TD-067`** (game modes) as below; both stay in force otherwise.
- **Decision:**
  1. **A scene can be tested as another genre and dimension** without changing it: `Scene.playAs` (`engine-scene` `PlayAs(genreId, mode)`), saved as an optional scene member `"playAs": {"genre": <id>, "mode": "2d" | "2.5d" | "3d"}` and written only when set, so existing files are unchanged. The scene's own `gameGenre` stays the **project genre**; its `gameMode` stays what the **world is built as**, and the editor's view keeps following it (`TD-067`). Play resolves `playAs` when present (`PlayProfiles.resolve` / `resolvePlayAs`), editor Play and the game runtime alike (`TD-035`), always on the copy Play runs.
  2. **2D over a 3D or 2.5D world is a side view, not a conversion.** A genre may register a side view (`GameGenres.setSideView`); Platformer's (`platformerSideView`) is an **orthographic** side camera (`CameraSetup.Kind.SIDE_ORTHOGRAPHIC`) that follows the player across and up and down and cuts the world `SIDE_VIEW_CUT_DISTANCE` (3 m) in front of the play plane (`CameraComponent.orthographicSection`, drawn by `GameCameraRig` at the entity's depth between its clip planes), with running along x at the player's depth, jumping and gravity on the world's own 3D colliders and terrain (Jolt). Nothing is deleted or converted to Box2D; what is off the play plane is still drawn but cannot be reached. A genre without a side view is refused in 2D over a 3D world, with the reason; a 2D world is refused 3D-physics pairs.
  3. **Switching during Play restarts Play** (`PlayAsChoices.choose`): stop (the authored scene is restored), set Test As on the authored scene, start again on a fresh copy, with a status line saying why (physics and the player's controller are made when Play starts). No camera rig, mover or entity is ever doubled.
  4. **Editor:** a **Test As** drop-down under Game Mode in World Settings, usable during Play, listing only pairs the world's physics can play; a summary (project genre, testing, dimension, camera, and whether the scene's own camera already has that projection); "Testing: …" in the status bar. Not an undo step (like the genre), but it marks the scene unsaved. Testing aid `GDXUNITY_EDITOR_PLAY_AS=<genre>:<mode>|scene[,…]`.
  5. `CameraComponent.orthographicSection` is a new optional camera key (`orthographicSection`, written only when on).
- **Rationale:** the owner's brief asks that choosing a genre transforms the *test* environment while the editor camera and the sample stay as they are. One setting could not do both (the game mode drives the editor's view), and a true Box2D conversion of a 3D level would rebuild every collider and lose its shape.
- **Alternatives considered:** changing `gameMode` (changes the editor view, forbidden by the brief); converting 3D colliders to Box2D (lossy, destructive); rotating the 3D camera side-on in perspective (the brief rules it out; Platformer + 2.5D already does that).
- **Implementation Status:** Implemented and Integrated; **Manually Not Verified** (screenshots taken by the editor and looked at by the agent). Tests: `GenreSwitchAcceptanceTest` (the owner's Tests 1–4 on `action-rpg-valley-3d`), `PlayAsTest` 5, `PlayAsResolutionTest` 4, `PlayAsChoicesTest` 5. Report: [`reports/genre-switch-test-as.md`](reports/genre-switch-test-as.md).
- **Not covered:** the web editor (`engine-babylon`) does not read `playAs` (it keeps it as an unknown member, `TD-106`); only Platformer has a side view.
- **Dependencies:** `TD-035`, `TD-049`, `TD-067`, `TD-088`, `TD-105`, `TD-106`.

### TD-117: Placeable NPC Behaviours Without Scripts (`PP-5`)
- **Status:** **Approved by owner (2026-12-09)**: the draft in [`reports/pp-prefab-placement.md`](reports/pp-prefab-placement.md) §5 was approved ("PP-5 NPC decision"). It was implemented with one change, item 4.
- **Decision:**
  1. A character can carry an **NPC Behaviour** component (`NpcBehaviourComponent`, type id `NpcBehaviourComponent`, in `engine-scene`), with one of a fixed set of behaviours: **Idle**, **Wander** (radius), **Patrol** (between the start and an offset), **Follow player** (stops 150 units short), and **Chase player** (all the way; goes home once the player is 1.5 times its range away). The settings are speed, range, patrol offset X/Z, and the wait. They are saved like every component, refused with a message naming the value when out of range, and copied by prefabs. Nothing about a walk in progress is saved.
  2. **Walking** reuses what exists. With a Nav Agent and navigation under it (`TD-092`), the agent walks round obstacles at the NPC's speed. Otherwise the NPC heads straight for its goal: through 3D physics (`moveCharacter`, `TD-049`) when it has a Character Controller 3D, else by moving its transform. It turns (yaw only) to face where it walks. There is no second path-finding or physics system.
  3. **The player** is the first active entity with an enabled Player component (`TD-088`). Wandering is seeded by the entity's id, so it takes the same walk every Play.
  4. **Change from the draft:** "damage per touch" is **not** implemented, because the engine has no health or damage system and inventing one is outside this decision. What a touch does is left to the scenario rules (`TD-109`): give the NPC a trigger collider, and add a rule "the player enters it" with an effect such as ending the scenario. The inspector says so.
  5. **Web** (`engine-babylon/src/runtime/NpcBehaviour.ts`): the same behaviours, settings, defaults and refusals in web Play. The differences are stated: the web has no navigation, so NPCs always walk straight; and wandering uses its own seeded generator, so it repeats on the web but differs from the desktop's walk. Editing NPC settings is desktop only; the web keeps them unchanged on save (`TD-106`).
  6. Combat, dialogue, animation state machines, and NPC prefabs that ship with behaviour are out of scope. The PP-4 character models are placed as statues; a person adds the component to make one an NPC.
- **Rationale:** beginners get moving characters without writing a script or graph. Reusing the Nav Agent, the character controller, and the scenario rules keeps one way of walking and one way of deciding outcomes.
- **Alternatives considered:** a visual-script graph per NPC (`TD-029`), which is more flexible but has no zero-setup defaults; leaving NPCs to scripts, which gives beginners nothing to place; and a health/damage system, which is a larger decision of its own.
- **Implementation Status:** Implemented and Integrated (Add Component → Game → NPC Behaviour, an inspector showing only the settings the behaviour uses, desktop and web Play). Tests: `NpcBehaviourComponentTest` (8), web `npcBehaviour.test.ts` (7), and `GameComponentSerializersTest` (47 types). **Manually Not Verified.**
- **Dependencies:** `TD-049`, `TD-088`, `TD-092`, `TD-106`, `TD-109`.

### TD-116: Production-First Development Strategy, UrConnex Cloud Architecture & UCX-AI Risk Boundaries (`A16`–`A21`)
- **Status:** **Approved by owner (2026-12-08)** *(Architecture & sequencing decision only; implementation **Not Started** — `A16` remains blocked on `A15`/`V09` acceptance and external UrConnex API specification; `A21` remains paused; `A18`/`A19` deferred to Phase 5).*
- **Extends:** `TD-041`, `TD-062`, `TD-094`, `TD-103`, `TD-106`, `TD-112`.
- **Implementation Status (2026-12-10, `PROD-003`, Claude Code; owner authorised it before the `A15`/`V09` acceptance):** desktop `ProjectStore` seam (G3: `ProjectStore.root()`, `ProjectStoreFactory`, `SceneFileController.setProjectStoreFactory`), G5 declared project files and G6 licence record ids in the editor's saves (`LocalProjectStore.forEditor`, `AssetInventory.declaredFiles`), G10 case-insensitive path uniqueness in both readers (`ProjectManifest`, web `parseManifest`). The contract-v1 `LocalProjectStore` constructors keep listing only reached files, so the committed interop fixtures were not regenerated. **Implemented & Integrated — Manually Not Verified.** Report: [`reports/prod-003-project-store-seam-and-manifest-rules.md`](reports/prod-003-project-store-seam-and-manifest-rules.md). This is the TD-106 addendum the assessment asked for (§6.3): G5 is a semantic change to which files are listed; G10 is a new validation rule; neither changes the schema's shape.
- **Supersedes (Provider Layer Only):** Historical direct local/cloud LLM multi-provider switcher and provider expansion proposals in [`specifications/ai-agent-architecture.md`](specifications/ai-agent-architecture.md) (§4.1, §5, Phase 9C). Local `AgentTool` and `EditorCommand` execution/undo mechanics remain valid.
- **Core Strategic Principle (Production-First):**
  - **urGameForge desktop and web must reach full production readiness before any AI functionality is implemented or integrated.**
  - urGameForge must operate as a complete, independently usable game-development product. AI is a future optional capability (**Phase 5**), never a prerequisite for editing, saving, building, exporting, or playing projects, and production verification must not depend on AI services being installed, available, or operational.

#### 1. Approved UrConnex Integration & Portability Directions
1. **Strict Repository & API Boundary (`AGENTS.md` §2):** Repository separation remains mandatory. UrGameForge agents work exclusively on UrGameForge and must not inspect or modify the UrConnex, UCX-AI, or TrueForge repositories; all UrConnex integration details must be supplied via an external API description (e.g., OpenAPI 3.x).
2. **Separate Engines, Embedded Web Studio (`TD-041`):** Desktop remains Java 21 / LibGDX; Web Studio remains Vite + TypeScript + Babylon.js (`engine-babylon`). Do **not** rewrite Web Studio in Next.js; embed the existing Vite + Babylon.js Studio build into an authenticated UrConnex Next.js route.
3. **Metadata & Blob Storage Architecture:** Use **PostgreSQL** for central project metadata, revisions, ownership, and permissions (`owner`, `editor`, `viewer`, independent of in-game `TD-108` `OwnerComponent`) with transactional `baseRevision` conflict detection (`409 Conflict`, no last-write-wins), and **VPS filesystem storage behind a `BlobStore` abstraction** for tenant-isolated, SHA-256 content-addressed file bytes (migratable to object storage; no PostgreSQL `bytea`).
4. **Declared Project Files Inventory (Assessment Gap `G5`):** Project manifests must include all declared project files required for editing, building, and running the project (not only scene-reachable strings — e.g., script sources/helpers and declared project assets), while excluding transient local lock/journal/sync/build files.
5. **Third-Party Asset Provenance & Licences (Assessment Gap `G6`):** Project saves must record third-party asset provenance and licence information (`TD-094` / `TD-103` identifiers via `assets[].licence` and project licence manifests) prior to cloud storage or distribution.
6. **Case-Insensitive Project Path Uniqueness (Assessment Gap `G10`):** Enforce case-insensitive project-relative path uniqueness (`Locale.ROOT`) so Linux/VPS/browser paths cannot collide on Windows working copies.
7. **`A16` Scope:** `A16` covers **project cloud storage, revision management, and project access control only**.
8. **`A21` Scope:** `A21` (shared remote database asset library) **remains paused**; bundled/project-declared assets remain self-contained.
9. **Mandatory Cross-Engine Portability (`TD-106`):** Project portability across LibGDX and Babylon.js using the engine-independent project format and lossless unknown-data preservation is mandatory. `urconnex-api` validates manifests structurally and stores project files byte-exactly without engine-specific parsing.

#### 2. Binding Five-Phase Production-First Development Sequence
- **Phase 1 — Desktop Production Readiness:** Complete and validate the LibGDX desktop editor, project workflows, asset handling, gameplay, crash-safe save/load, `ProjectStore` storage seam, packaging, and operational reliability (including `V09` human sign-off and `A09-M01`).
- **Phase 2 — Web Production Readiness:** Complete the Vite + Babylon.js Studio (`engine-babylon`) without rewriting in Next.js, including `ProjectSource` file-loading abstraction, full browser UI integration of the shared `TD-106` project format (resolving `D-W1`), project editing, asset handling, multi-file manifest saving, and supported gameplay workflows.
- **Phase 3 — UrConnex Integration (`A16`):** Integrate desktop (`RemoteProjectStore` over local working copy + OS credential store) and web (`UrConnexProjectSource` + Next.js route embedding) with the UrConnex platform, authentication, project APIs, tenant-aware access, atomic revision management, and persistent PostgreSQL + `BlobStore` storage using the shared engine-neutral project and asset contracts.
- **Phase 4 — Production Verification:** Complete end-to-end desktop↔web cloud interoperability, security, performance, compatibility, regression, deployment, backup, and recovery testing. **Production readiness and sign-off must have zero dependency on AI services being installed, available, or operational.**
- **Phase 5 — Future AI Integration (`A18`, `A19`, Creative Generation):** Begin **only after Phases 1–4 are formally accepted**. Introduces the single UrConnex-facing AI gateway adapter, UCX-AI / TrueForge creative services consumption, async generation-job status, client staging inbox, provenance/rights validation, explicit asset-import workflow, and desktop `AI Assistant` activation.

#### 3. Foundational Production-Readiness Work vs. Future AI Work
- **Foundational Production-Readiness Requirements (Phases 1–4 — Required for Production):**
  - Engine-neutral project format (`TD-106` contract v1) and lossless unknown-data preservation.
  - Portable asset formats and cross-engine LibGDX ↔ Babylon.js compatibility/budget validation (`TD-062`).
  - Project asset metadata, third-party provenance, and licence fields required by `TD-116` (`TD-094`, `TD-103`).
  - Optimistic revision concurrency and explicit `409 Conflict` resolution (`Save mine as a copy` / `Reload theirs`).
  - Reliable local-first saves (`.forgeroom-save-journal.json` / `AtomicFiles`) and remote synchronisation.
  - Resumable large-asset uploads and safe upload cancellation.
  - Full desktop/web project interoperability (closing `D-W1` on web).
  - UrConnex authentication, tenant/role authorization, and project-storage integration (`A16`).
- **Future AI Integration Work (Phase 5 Only — Do Not Implement Early to "Prepare"):**
  - Creative-provider selection, registry, and routing.
  - UCX-AI / TrueForge integration (consumed strictly behind UrConnex).
  - ComfyUI, Diffusers, Tripo3D, Meshy, TRELLIS, and any other generation-provider adapters.
  - GPU job scheduling and VRAM/queue orchestration for creative generation.
  - AI generation staging inbox and client import UX.
  - Provider-specific AI training-rights and generated-output redistribution enforcement.
  - Desktop `AI Assistant` tab activation (`A18` / `A19`).

#### 4. Architectural Risks Introduced by the UCX-AI Roadmap & Binding Mitigations
1. **Risk 1 — Pre-existing `ModelProviderRegistry` and direct-Ollama coupling in `editor-core`:**
   - *Detail:* `editor-core/.../agent/provider` already contains `ModelProviderRegistry` and `OllamaModelProvider` (`localhost:11434`), whereas UCX-AI binds Ollama and TrueForge privately on localhost behind Spring Boot and owns creative-provider orchestration. Extending `editor-core`'s registry would duplicate UCX-AI infrastructure and breach service isolation.
   - *Mitigation:* **Freeze `editor-core` provider expansion** — no creative-generation or GPU-provider registry expansion in `editor-core`; keep the desktop `AI Assistant` disabled under `TD-112` until Phase 5 (`A18`); route all future Phase 5 AI functionality through a **single UrConnex-facing gateway adapter**; keep `AgentTool` and `EditorCommand` strictly limited to validated local editing operations and Undo/Redo.
2. **Risk 2 — Generated-asset provenance, licence, and training-rights requirements:**
   - *Detail:* UCX-AI coordinates heterogeneous local/external models and creative providers whose outputs carry distinct commercial, attribution, redistribution, and dataset-training restrictions. Hosting unverified generated assets in UrConnex projects creates legal redistribution and dataset-contamination exposure.
   - *Mitigation:* Every generated asset imported in Phase 5 must carry structured **provider, model, provenance, licence, redistribution, attribution, and relevant training-rights metadata**; **unknown or unverified redistribution rights must default-deny hosted project imports**.
3. **Risk 3 — Shared VPS compute, memory, and disk contention:**
   - *Detail:* Running Ollama, TrueForge, specialist sandboxes, dataset pipelines, or creative-generation workloads on the same VPS as `urconnex-api` and `BlobStore` can create CPU, RAM, disk-space, and I/O contention during large (`<= 512 MiB`) project uploads and streaming SHA-256 verification.
   - *Mitigation:* Enforce local-commit-first offline resilience on desktop, resumable chunked uploads, `Idempotency-Key` commit retries, safe non-blocking upload cancellation, and strict VPS disk/quota separation between `gf_blobs` project storage and `/var/lib/ucx-ai` artifacts.
4. **Risk 4 — Asynchronous generation jobs and optimistic revision concurrency:**
   - *Detail:* Creative-generation jobs queued on GPU workers complete asynchronously over seconds or minutes; any background server write directly into a project's active revision would trigger `409 revision-conflict` against an open Desktop or Web Studio editing session.
   - *Mitigation:* **Generation jobs must never modify a project's `headRevision` automatically.** In Phase 5, generated outputs must enter a **staging inbox** and require **explicit client-side acceptance** by the owning editor session (applied as a local undoable `EditorCommand` and committed through a normal client save).
5. **Risk 5 — Cross-engine asset compatibility between LibGDX and Babylon.js:**
   - *Detail:* Diverse 3D/texture/audio providers (beyond ComfyUI — e.g., Tripo3D, Meshy, TRELLIS, procedural tools) may emit `.fbx`/`.obj` source formats, unsupported glTF extensions, broken relative URIs, or excessive polygon counts that break WebGL/software-GL limits or engine parity.
   - *Mitigation:* **All imported assets (human-authored, third-party, or Phase 5 generated) must satisfy the engine-neutral portable project format** (validated glTF 2.0 `.glb`/`.gltf` Core PBR, `.png`/`.jpg`, `.wav`/`.ogg`, v1/v3 schemas) **and `TD-062` geometry/runtime budgets** across both LibGDX (`gdx-gltf`) and Babylon.js before acceptance.
6. **Risk 6 — Premature coupling to unsettled UCX-AI Milestone 0 / Milestone 1 contracts:**
   - *Detail:* UCX-AI M0/M1 is still establishing baseline VPS governance, Ollama benchmarks, and TrueForge evaluation; internal task schemas, SSE payloads, and adapter interfaces are provisional and subject to change.
   - *Mitigation:* **urGameForge must not depend on internal UCX-AI or TrueForge APIs**, must not implement provisional endpoints or speculative AI prep code during Phases 1–4, and will integrate only against versioned, approved UrConnex-facing APIs in Phase 5.

### TD-115: Windows Performance Baseline Re-Recorded and Reference Valley Frame Budget (`V10-PERF-001`, `A10`)
- **Status:** **Approved by owner (2026-12-07)**.
- **Decision:**
  1. `evidence/performance/baseline-windows.tsv` is replaced by the controlled run of 2026-12-07 18:00 UTC (owner laptop, Intel Iris Xe, AC power, Chrome closed, 5+ GB free). The 2026-11-18 baseline is kept as `evidence/a10/baseline-windows-2026-11-18.tsv`.
  2. Frame budget for the Reference Valley (`samples/reference-valley-64-3d.json`) in the game runtime at 1280 × 720, default `MEDIUM` quality, on that laptop: **mean ≤ 16.7 ms (60 fps), p95 ≤ 20 ms**. Measured 11.73 / 14.68 ms.
  3. Performance is recorded on AC power, with Chrome closed and at least 4 GB free, before other heavy runs. A result that disagrees with the previous run is repeated before anything is decided on it.
- **Rationale:** the "+52–97 %" terrain slowdown recorded at 19:00 did not reproduce under controlled conditions; no scene's frame time regressed. The new baseline accepts the one real increase, the first frame of the terrain scenes (`terrain-3d` 587 ms, `action-rpg-valley-3d` 950 ms), which comes from the one-time terrain PBR setup of `TD-113`. Investigation: [`reports/a10-desktop-performance-investigation.md`](reports/a10-desktop-performance-investigation.md).
- **Implementation Status:** baseline recorded; `perfCompare` exit 0 against it. The valley is not one of the 11 `perfBaseline` scenes, so its budget is checked with `-PperfScenes=samples/reference-valley-64-3d.json`.
- **Dependencies:** `TD-113` (V03–V05 visuals), roadmap M9.5 (`perfBaseline`/`perfCompare`).

### TD-114: UVSG as `.graph` Schema Version 3, Graph Type System and Opt-In Method Nodes (`VS-M2`)
- **Status:** **Direction approved by owner (2026-12-06)**; schema and type details **Proposed** pending owner review of [`specifications/uvsg-graph-v3.md`](specifications/uvsg-graph-v3.md).
- **Extends:** `TD-029`, `TD-045`, `TD-070`. **Amends:** `TD-060` (method nodes become opt-in for new projects).
- **Decision (owner answers 2026-12-06):**
  1. The specification's "Universal Visual Script Graph" is `.graph` schema version 3, not a new format. Versions 1 and 2 stay readable on desktop and web, and a graph is written at the lowest version it needs.
  2. The visual scripting track (`VS-M2`..`VS-M12`) runs beside `V09`; it does not block or replace it.
  3. Method nodes become opt-in. `@GraphCallable` (in `engine-core`) marks project and engine methods; a checked-in method list covers third-party classes; `ClassCatalog` format 2 (`"exposure": "annotated"`) is written for new projects; existing format-1 projects keep today's behaviour until they switch.
  4. Generated TypeScript is type-checked and run in `engine-babylon` (`tsc --noEmit`, Vitest) against shared fixture graphs. The Gradle build gets no Node dependency, and desktop compilation reports say TypeScript was not type-checked there.
- **Proposed details:** type descriptors and Java/Kotlin/TypeScript mappings, shared execution semantics (32-bit integers, `Math.fround` floats, one number-to-text formatter), the compiler pipeline in `editor-visualscript` with node-mapped diagnostics and source maps, the per-node target compatibility table, and AI graphs gated on a clean validation report. All are in the specification.
- **Implementation Status:** **Not Started** (design only, `VS-M2`).
- **Dependencies:** `TD-019`, `TD-065`, `TD-106`/`TD-112` (lossless format compatibility).

### TD-113: Textured PBR Terrain Splatting, Sunlit Lighting & Shoreline Water Architecture (`V03`–`V05`)
- **Status:** **Approved by owner (2026-11-30)**
- **Decision:** Evolve desktop (`TerrainMeshBuilder`/`TerrainGpu`) and web (`TerrainLoader`) terrain rendering from untextured vertex colours to world-space tiled PBR surface textures (albedo, normal, roughness for Grass, Dirt, Rock, Sand, Snow, Gravel + slope-driven rock cliff blending). Harmonize sunlit `AtmospherePreset`s, `SkyLightComponent`, `DirectionalShadowLight`, and `ShadowBounds` scaled by `RenderQuality3D`. Upgrade `WaterBodyGpu`/terrain water to depth-tinted shoreline water with animated ripples and subtle shore foam, plus an editable visual waterfall asset/effect (no fluid simulation or swimming physics implied).
- **Rationale:** V00 visual audit identified untextured vertex-colour terrain and flat water quads as the primary visual gap against `evidence/ui/urGameForge-target-2026-11-27.png`.
- **Implementation Status:** **Not Started** (scheduled for `V03`, `V04`, `V05`).
- **Dependencies:** `V02`, `TD-082`, `TD-089`, `TD-090`, `TD-094`/`TD-095`, `TD-106`.

### TD-112: urGameForge Visual Transformation Shell & Workspace Navigation (`V00` / `V01`)
- **Status:** **Approved by owner (2026-11-30)**
- **Supersedes:** `TD-107` as default layout (retains `TD-107` `WORLD` as selectable fallback until `V09`).
- **Decision:** Establish `WorldShell.Style.STUDIO` as default layout matching `evidence/ui/urGameForge-target-2026-11-27.png`: `urGameForge` header branding with Undo/Redo/Save and prominent green circular Play/Stop, top workspace tabs (`Terrain`, `Objects`, `Buildings`, `Characters`, `Assets`, `Layers`, `Scripts`, honestly disabled `AI Assistant`) + `Isometric` camera dropdown, focused 7-icon left rail (`Select`, `Paint`, `Sculpt`, `Move`, `Rotate`, `Scale`, `Erase`), collapsible zero-overflow right `Properties` panel with `World Settings` (`General`, `Players`, `Rules`), and shared bottom `Assets | Layers | Console` + live map size + `Saved ✓` / `Unsaved ●` status bar. Viewport share `>= 70%` when collapsed at `1280x720` and `1920x1080`.
- **Implementation Status:** **Implemented & Integrated on Desktop (`V01`)** — Manually Not Verified; Web adaptation scheduled in `V08`.
- **Dependencies:** Preserves `TD-085`, `TD-106`, `TD-108`, `TD-109`, `TD-110`, `TD-111`.

### TD-111: Playwright for Real-Browser Web Editor Tests (`A14`)
- **Status:** **Approved by owner (2026-11-27)**
- **Decision:** Add `@playwright/test` (`^1.65.1`) as dev-only dependency in `engine-babylon` for headless Chromium WebGL canvas tests (`e2e/*.spec.ts`). Never shipped in production bundle; never substitutes for human validation.
- **Implementation Status:** **Implemented & Passing** (`1/1` Chromium E2E).

### TD-110: Web Alpha Genre Profiles (`A14`)
- **Status:** **Approved by owner (2026-11-26)**
- **Decision:** Web player supports **Action RPG + 3D** and **Platformer + 2.5D** on Jolt WASM matching desktop `PlayProfiles` semantics and movement trace fixtures; the other 5 desktop-playable pairs remain clearly labelled desktop-only.
- **Implementation Status:** **Implemented & Integrated** (`engine-babylon`).

### TD-109: Scenario Rules & Objectives (`A05`)
- **Status:** **Approved by owner (2026-11-26)**
- **Decision:** Deterministic, non-chaining `ScenarioRuntime` in `engine-scene` (`timer`, `enterArea`; `showMessage`, `completeObjective`, `endScenario`; max 256 rules, 8 effects/rule; HUD + Output Log trace; `ChangeScenarioCommand` undo; no dynamic code execution or runtime spawn effect in Alpha). Ported to Babylon web in `A14`.
- **Implementation Status:** **Implemented & Integrated** (desktop & web; Manually Not Verified).

### TD-108: Editing Scenario Players & Object Ownership (`A04`)
- **Status:** **Approved by owner (2026-11-26)**
- **Decision:** Authoring on `TD-106` `scenario.schema.json` v1: explicit scenario creation, up to 16 named/coloured player slots + optional neutral slot, stable UUIDs, optional spawn entity ref, X/Z bounds, `OwnerComponent` assignment on placement/selection, deletion safeguards (`ScenarioReferences`), and lossless unknown-data preservation. Ownership is saved data only in Alpha (no AI/diplomacy/economy).
- **Implementation Status:** **Implemented & Integrated** (desktop & web; Manually Not Verified).

### TD-107: World Shell to 2026-11-25 Scenario-Editor Reference (`A02`)
- **Status:** **Superseded as default by `TD-112` (2026-11-30); Retained as selectable fallback until `V09`** (Originally approved 2026-11-25).
- **Decision:** Bottom category bar (`Map`, `Terrain`, `Objects`, `Buildings`, `Characters`, `Players`, `Rules`), horizontal palette row, corner overlays/minimap/selection card, bottom footer.
- **Implementation Status:** **Implemented & Retained as `WorldShell.Style.WORLD` fallback**.

### TD-106: Shared Project Contract for Desktop and Web (`A11` / `A12`)
- **Status:** **Approved in principle (2026-11-25)**
- **Decision:** Versioned `project-manifest.json` (`contractVersion: 1`), `scenario.schema.json`, SHA-256 asset inventory, `capabilities.required`/`optional` negotiation, revision conflict detection, and lossless preservation of unknown components/fields/keys across desktop (`LocalProjectStore`, `PreservedComponent`, `PreservedFields`) and web (`engine-babylon/src/project/contract.ts`).
- **Implementation Status:** **Implemented & Verified in automated tests (`A12`)**; schemas preserved in [`specifications/contracts/`](specifications/contracts/).

---

## 3. Complete Historical & Binding Decision Register (`TD-001`–`TD-105`)

All 105 foundational decisions preserved for architectural traceability and compatibility.

| ID | Title | Status & Date | Core Decision / Current State |
|---|---|---|---|
| `TD-001` | Java 21 Compatibility | Approved | Target Java 21 LTS across all Gradle modules (`build.gradle`). |
| `TD-002` | Dependency Removal | Approved | Keep minimal dependencies; no speculative libraries. |
| `TD-003` | Multi-Module Structure | Approved | Clean Gradle subproject separation (`engine-*` never depends on `editor-*`). |
| `TD-004` | Package Naming | Approved | Root package `io.github.ldev22live.gdxunity` (retained under `TD-112`). |
| `TD-005` | Test Framework | Approved | JUnit 5 (Jupiter) headless tests with `GdxNativesLoader`. |
| `TD-006` | LibGDX Version | Approved | Pin LibGDX `1.14.2` (`gdxVersion` in `gradle.properties`). |
| `TD-007` | Engine Lifecycle State Machine & Timing | Approved | Explicit lifecycle states and deterministic timing abstraction (`engine-core`). |
| `TD-008` | LIFO Resource Ownership & Safe Disposal | Approved | Single owner per `Disposable`, idempotent `dispose()`, `ResourceDisposalException` with suppressed causes. |
| `TD-009` | Transform Hierarchy & Cycle Prevention | Approved | Dirty-flag local→world transform propagation and cycle rejection (`engine-scene`). |
| `TD-010` | Versioned Scene Serialization | Approved | Schema v1 JSON via `ComponentSerializerRegistry` (`GameComponentSerializers`). |
| `TD-011` | Camera Abstraction & Aspect Ratio | Approved *(superseded for editor view by `TD-024`)* | `OrthographicCamera2D` virtual viewport aspect preservation for game runtimes. |
| `TD-012` | Component-Driven Rendering Pipeline | Approved | Decoupled render components bound to entity transforms (`engine-render`). |
| `TD-013` | Programmatic `scene2d.ui` Skin | Approved | Zero external skin files; procedural dark/light palettes in `EditorSkinFactory`. |
| `TD-014` | UUID Selection & 2D Bounds Picking | Approved | Headless UUID selection in `EditorState` and bounds picking. |
| `TD-015` | Play Mode Scene Cloning & Isolation | Approved | Play clones authored scene via JSON serializer; Stop restores authored state cleanly. |
| `TD-016` | Visual Transform Gizmos | Approved | Headless `TransformGizmoMath`, `TransformGizmoRenderer`, `TransformSnapshot`, gizmo-first hit-test. |
| `TD-017` | Project-Relative Asset References & Browser | Approved | Normalized relative `AssetReference`, `AssetCatalog`, centralized `AssetService`. |
| `TD-018` | Command-Based Reversible Editing | Approved | All editor mutations via `EditorCommand` / bounded `CommandHistory`. |
| `TD-019` | Polyglot Java/Kotlin Scripting | Approved | Trusted in-process Java & Kotlin `ScriptComponent` compilation in `editor-core`. |
| `TD-020` | Unreal Engine as Reference Product | Approved (2026-10-29) | UE5 workflow inspiration (not rendering tech parity); original implementations only. |
| `TD-021` | Scalable Editor Typography (`gdx-freetype`) | Approved | Bundled Inter fonts via FreeType (`EditorSkinFactory`). |
| `TD-022` | Native File Dialogs (`tinyfd`) | Approved | LWJGL 3.3.3 `tinyfd` dialogs behind `EditorDialogService` (non-interactive stand-in for smoke tests). |
| `TD-023` | Editor Panel Naming | Approved | Outliner, Details/Properties, Content Browser/Assets, Output Log/Console. |
| `TD-024` | Editor Camera Fills Scene Viewport | Approved *(supersedes `TD-011` in editor)* | Off-screen FBO scene viewport fills allocated panel size directly. |
| `TD-025` | Built-in 3D Primitives & Editor Lighting | Approved (2026-11-09) | `MeshPrimitiveComponent` (box/sphere/plane) & default editor lighting. |
| `TD-026` | Unreal-Aligned Post-Phase-12 Roadmap | Approved (2026-10-29) | Sequenced Phases 13–18 (historical; reconciled in `milestone-roadmap.md`). |
| `TD-027` | Prefabs & Comparison-Based Overrides | Approved (2026-11-09) | `.prefab` assets, `PrefabInstanceComponent`, Apply/Revert/Unpack. |
| `TD-028` | 3D Physics Behind Engine Interface (Jolt) | Approved (2026-11-06) | `PhysicsBackend3D` implemented by `JoltPhysicsBackend3D` (`jolt-jni` 6.2.0) isolated inside `engine-physics`. |
| `TD-029` | Visual Scripting in Two Modules | Approved (2026-10-29) | `engine-visualscript` + `editor-visualscript`, `.graph` files, interpreter first. |
| `TD-030` | Adopt `gdx-gltf` 2.3.0 | Approved (2026-10-29) | glTF/GLB import, PBR shading, and skinning encapsulated inside `engine-render`. |
| `TD-031` | Keyframe Animation & Timeline Modules | Approved (2026-10-29) | `engine-animation` + `editor-animation`, `.anim` clips, FK/two-bone IK. |
| `TD-032` | Shadows, Sky Light & Tone Mapping (`gdx-gltf`) | Approved (2026-10-30) | Unified PBR shading model with directional shadows, IBL sky light, ACES tone mapping. |
| `TD-033` | Editor Packaging via `jpackage` | Approved (2026-11-09) | Standalone OS package (`:editor-desktop:zipEditorPackage`), per-user preferences. |
| `TD-034` | Game Camera, Screen Text & Sample Games | Approved (2026-11-09) | `CameraComponent`, HUD text, runnable 2D/3D samples. |
| `TD-035` | Game Runtime Parity & Precompiled Scripts | Approved (2026-11-09) | `engine-desktop` (`GameSession`/`GameRenderer`) shares `GameComponentSerializers`. |
| `TD-036` | Web Game Runtime via `gdx-teavm` | Approved (2026-11-09) — **Currently Broken** | `engine-web` release build broken since Nov 2026; superseded operationally by `TD-041` (`engine-babylon`), awaiting owner retirement decision. |
| `TD-037` | Streamed Desktop Editor on VPS | **Proposed (Not Approved)** (2026-11-02) | Docker/noVNC scripts written; never verified on Linux/VPS; deferred to `A17`. |
| `TD-038` | Sculpting as Fixed-Topology Vertex Editing | Approved (2026-11-09) | `engine-sculpt` + `editor-sculpt` (`.sculpt` assets & brushes). |
| `TD-039` | Multi-Pane 3D Scene View With Axis Views | Approved (2026-11-09) | `MultiViewportArea` supporting Isometric, Perspective, X/Y/Z panes. |
| `TD-040` | Music Studio (`engine-audio` / `editor-audio`) | Approved (2026-11-09) | Headless synth, drums, sampler, SoundFont reader, sfxr, mixer, `.song`, WAV export. |
| `TD-041` | Babylon.js Web Player & Editor (`engine-babylon`) | Approved (2026-11-09) | Standalone TypeScript/Vite/Babylon.js web player and World editor. |
| `TD-042` | Rename GdxUnity to Forgeroom | Approved (2026-11-04) — **Superseded visually by `TD-112`** | Visible branding evolved GdxUnity → Forgeroom → `urGameForge` (`TD-112`); package unchanged. |
| `TD-043` | Scene Sound Effects (`AudioSourceComponent`) | Approved (2026-11-09) | Scene sound effect playback in editor Play and runtime. |
| `TD-044` | Animations & Visual Scripting Tabs, Codegen | Approved (2026-11-08) | Dedicated tabs, humanoid clips, generated Java/Kotlin scripts. |
| `TD-045` | Desktop↔Web Embedded Graph Conversion | Approved (2026-11-06) | Portable `.graph` conversion between Java/Kotlin and TypeScript. |
| `TD-046` | Packaged Game Export, Start Scene & Crash Log | Approved (2026-11-08) | Export from packaged editor (`GameExporter`), `startScene`, game crash log. |
| `TD-047` | App Icon, Installer, Signing & Cross-OS Export | Approved (2026-11-08) | Windows icon/package built; Linux/macOS & signing pending host environments. |
| `TD-048` | Script Access to 3D Physics | Approved (2026-11-07) | Scene-unit `PhysicsSystem3D` API, contacts, raycasts, forces, velocities, graph nodes. |
| `TD-049` | 3D Character Controller | Approved (2026-11-07) | `CharacterController3DComponent` (`CharacterVirtual` on Jolt), mutually exclusive with rigid body/colliders. |
| `TD-050` | Camera Rigs (`FOLLOW`, `ORBIT`, `FIRST_PERSON`) | Approved (2026-11-07) | `CameraRigComponent` with optional physics wall occlusion. |
| `TD-051` | 3D Physics Joints | Approved (2026-11-07) | `Joint3DComponent` (FIXED, HINGE, SLIDER, DISTANCE, BALL) with limits/motors. |
| `TD-052` | 3D Convex Hull & Triangle Mesh Colliders | Approved (2026-11-07) | `ConvexHullCollider3DComponent` (64-pt cap) & static `MeshCollider3DComponent`. |
| `TD-053` | Character Creator (`engine-character`/`editor-character`) | Approved (2026-11-07) | Offline MakeHuman CC0 morph targets, game rig, glTF export, humanoid templates. |
| `TD-054` | In-Process Frame Capture Testing Aids | Approved (2026-11-07) | `GDXUNITY_SCREENSHOT` and `GDXUNITY_EDITOR_*` smoke-test environment hooks. |
| `TD-055` | Editor Layout Fixes | Approved (2026-11-08) | Details split height, Timeline scrolling, Content Browser wrapping. |
| `TD-056` | Live 3D Character Creator Preview & Sliders | Approved (2026-11-08) | `CharacterPreviewWidget` & slider controls in Character Creator. |
| `TD-057` | Web Player Automated Checks | Approved (2026-11-08) | Vitest + `tsc` verification for `engine-babylon`; `PointLightComponent` web support. |
| `TD-058` | Web 3D Physics Evaluation Study | Approved (2026-11-08) | Evaluated Jolt JS vs. Rapier vs. Havok; recommended Jolt WASM. |
| `TD-059` | Web 3D Physics on Jolt — Step 1 | Approved (2026-11-08) | Core bodies, primitive colliders, queries, contact events in `engine-babylon`. |
| `TD-060` | Java/Kotlin Method Nodes & Example Graphs | Approved (2026-11-08) | `ProjectNodeCatalog` exposing Engine API + compiled project script methods as graph nodes. |
| `TD-061` | Scene Music (`MusicSourceComponent`) | Approved (2026-11-08) | `.song` playback in scenes (editor Play & desktop runtime). |
| `TD-062` | Sculpt glTF Export & CPU GL Triangle Limit | Approved (2026-11-08) | Export `.sculpt` to glTF; triangle guard for software OpenGL. |
| `TD-063` | Positional Sound, Clips & Shared 2D/3D Depth | Approved (2026-11-09) | 3D spatial audio, recorded clips, shared depth compositing. |
| `TD-064` | Web 3D Physics on Jolt — Steps 2 & 3 | Approved (2026-11-09) | Hull/mesh colliders, joints, character controllers, camera rigs in `engine-babylon`. |
| `TD-065` | Web Safe Method Nodes & Java→Graph Import | Approved (2026-11-09) | Safe web method subset and Java-source-to-graph import. |
| `TD-066` | 2D/2.5D Authoring (`engine-sprite`/`editor-sprite`) | Approved (2026-11-09) | Layered `.sprite`, `SpriteAnimatorComponent`, `TilemapComponent`, Sprites & Tiles tabs. |
| `TD-067` | Scene Game Modes (`2D`, `2.5D`, `3D`) | Approved (2026-11-09) | `Scene.gameMode`, `GameModeProfile`, side-view 2.5D lock, mode screen. |
| `TD-068` | Blueprint-Style Visual Scripting | Approved (2026-11-10) | Editable sample graphs, component nodes, functions, variables, debugging (desktop & web). |
| `TD-069` | Graph Editor Node Palette | Approved (2026-11-10) | Searchable drag-and-drop node palette in Graph Editor. |
| `TD-070` | Graph Functions & Parameterized Custom Events | Approved (2026-11-11) | Function definitions and parameterized events in `.graph` (part 1 implemented). |
| `TD-071` | Editable Graph Sample — Collector Ball | Approved (2026-11-11) | Converted Collector sample to editable `.graph`. |
| `TD-072` | Key Pressed / Play Sound Nodes & Runner Graph | Approved (2026-11-11) | Added input/audio graph nodes and converted Runner sample. |
| `TD-073` | Mockito (Test Scope Only) | Approved (2026-11-11) | `mockitoVersion = 5.14.2` strictly in test scope. |
| `TD-074` | Extended Synth & Drum Presets | Approved (2026-11-11) | Expanded Music Studio synth/drum preset library. |
| `TD-075` | FM & Plucked-String Instruments | Approved (2026-11-11) | Added FM and Karplus-Strong plucked-string instruments (desktop & web). |
| `TD-076` | Music Studio & Graph Tab Visual Fixes | Approved (2026-11-11) | Fixed layout issues verified via in-process frame captures. |
| `TD-077` | Small Window Fit (`1024x640`, `1366x768`) | Approved (2026-11-11) | Minimum editor window `1024x640` with scrolling bars. |
| `TD-078` | Close TD-077 Findings | Approved (2026-11-12) | Music rack, Tiles tab, and palette fit fixes. |
| `TD-079` | Scroll Pane Input Tests & Remaining Music Sub-Tabs | Approved (2026-11-12) | Automated scroll input verification and mixer/piano-roll/playlist checks. |
| `TD-080` | Synthesized Car Engine Sound (Racing) | **Proposed (Unapproved)** (2026-11-13) | Implemented for Racing sample; awaiting formal owner approval. |
| `TD-081` | PBR Materials (`engine-material`, `.material`) | Approved (2026-11-13) | Dedicated `engine-material` module, `MaterialIO`, `MaterialLibrary`. |
| `TD-082` | Terrain Assets (`engine-terrain`/`editor-terrain`) | Approved (2026-11-14) | Heightmap `.terrain` format, chunk revisions, ray picking, undoable strokes. |
| `TD-083` | Level Editor (Surfaces, Objects, Level Button) | Approved (2026-11-14) | Campaign-style ground surfaces & prefab object placement (`LevelSession`). |
| `TD-084` | Customize Gateway & Back to World Contract | Approved (2026-11-14) | Non-destructive workspace switching preserving camera, selection, undo, unsaved state. |
| `TD-085` | World Layout Drawers & Selection-Aware Details | Approved (2026-11-14) | `PanelLayout` drawer state model (preserved under `TD-107` and `TD-112`). |
| `TD-086` | Template Gallery & Process-Restart Project Open | **Proposed (Built & Tested)** (2026-11-14) | `TemplateGallery` + `EditorRelaunch` to open newly created projects cleanly. |
| `TD-087` | Terrain Collision (`TerrainCollider3DComponent`) | Approved (2026-11-15) | Jolt `HeightFieldShapeSettings` collision for `.terrain` entities. |
| `TD-088` | Play Profiles (`GameGenres`, `GameTestProfile`) | Approved & Amended (2026-11-15) | Runtime-only gameplay profiles (7 desktop pairs playable), safe Play fixes, ground check. |
| `TD-089` | Terrain Soft Paint Layers, Holes & Water Level | Approved (2026-11-16) | Soft 6-surface layer weights, terrain holes (visual + physics), water plane. |
| `TD-090` | Sky/Weather, Water Bodies & 24-bit Depth Buffer | Recorded as Built (2026-11-17) | `AtmosphereComponent`, `WaterBodyComponent`, upgraded desktop depth buffer to 24-bit. |
| `TD-091` | Off-Screen Post-Process Volumes | Recorded as Built (2026-11-17) | `PostProcessVolumeComponent` (bloom, grading, AO, DoF, 7 presets). |
| `TD-092` | Baked Grid Navigation & Nav Agents | Recorded as Built (2026-11-17) | `NavMeshBounds`, A* `NavAgent`, Move To / Stop / Has Arrived graph nodes. |
| `TD-093` | Deterministic Text Layout (`SceneTextFormat`) | Recorded as Built (2026-11-18) | Canonical JSON formatting for minimal clean diffs on scene/prefab saves. |
| `TD-094` | Third-Party Asset Manifest & Download Rules | Approved (2026-11-19) | CC0-1.0 manifest with SHA-256 checksums (`assets/licenses/manifest.json`). |
| `TD-095` | Online Asset Providers (Offline-First, HD Limits) | Approved (2026-11-19) | Opt-in Poly Haven & ambientCG tabs, safe Kenney zip import, 500 MB confirm / 4 GB cap. |
| `TD-096` | Placed Object Collisions & Instancing/LOD Plan | Recorded as Built (2026-11-20) | Static colliders on Objects/Buildings starter prefabs; instancing/LOD plan for `V06`. |
| `TD-097` | Scatter Tool, Snapshot Undo & Object Culling | Recorded as Built (2026-11-20) | `ScatterPlanner`, `SceneSnapshotCommand.begin`, frustum & shadow `ObjectCulling`. |
| `TD-098` | Landscape Samples Migrated to Terrains | Recorded as Built (2026-11-20) | 5 terrain copies added beside original landscape samples. |
| `TD-099` | 2D File Licence Records & Appendix B1 Gate | Recorded as Built (2026-11-20) | `assets/licenses/originals.json` checksum verification; unapproved 2D packs remain gated. |
| `TD-100` | First Sample Refresh (`landscape-cc0-terrain-3d`) | Recorded as Built (2026-11-21) | Linked CC0 Kenney trees/rocks/bushes in terrain valley sample. |
| `TD-101` | Per-File Desktop & Web Asset Support Matrix | Recorded as Built (2026-11-21) | Generated `asset-support.tsv` & `ASSET_SUPPORT_MATRIX.md` (needs refresh post-`dd39218`). |
| `TD-102` | Editable Static Mesh Source (`.mesh`, `M7a.1`) | Approved (2026-11-23) | Self-contained static `.mesh` source with checksum/licence in `engine-sculpt`. |
| `TD-103` | CC BY 3.0 Source Records & Sample Credits | Approved (2026-11-23) | Extends `TD-094` for attributed CC BY 3.0 assets + in-game F1 credits HUD. |
| `TD-104` | 2D Studio Slice (`engine-vector`, `.sprite` v2) | Approved (2026-11-24) | New `engine-vector` module, SVG subset, per-frame hitboxes, vector source links. |
| `TD-105` | Platformer + 2D Drives `RigidBody2D` | Approved (2026-11-24) | Platformer + 2D profile drives Box2D `RigidBody2DComponent` directly. |
