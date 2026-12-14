# Genre Switching in the Test Environment — Test As (`GENRE-SWITCH`, `TD-118`)

| | |
|---|---|
| Brief | Owner brief "UrGameForge — Dynamic Genre Switching and Test Environment Conversion" (2026-12-12) |
| Decision | [`TD-118`](../technical-decisions.md) (approved 2026-12-12: "yes, you build it"); amends `TD-088` and `TD-067` |
| Built by | Claude Code (the brief named Antigravity; the owner chose Claude Code) |
| Git | start `460ada3`, end `460ada3`, branch `phase-12-3d-foundation`; nothing staged, committed or pushed |
| Status | **Implemented and Integrated.** Screenshots taken by the editor and looked at by the agent; **Manually Not Verified** by a person (driving Play with the keyboard in the window) |

## 1. Inspection findings

The genre system already existed and was more than a label: `GameGenres` (`engine-scene`) registers eleven genres and, for each genre and game mode, a `GameTestProfile` with the camera, movement, jump, physics, input mapping and requirements. `PlayProfiles` (`engine-render`) applies it to the copy Play runs, the same code for editor Play and the game runtime. Action RPG + 3D (a perspective camera behind the player, walking relative to the camera, Jolt) and Platformer + 2D (an orthographic follow camera, Box2D) were both playable; the Action RPG Valley sample (`assets/samples/action-rpg-valley-3d.json`) is saved as `action-rpg` + `3d`.

Where genre configuration stopped being applied:

1. The dimension was the scene's **Game Mode**, which also switches the editor's own view (`EditorState.setGameMode` → `setViewportMode`). Testing "3D Action RPG" as "2D Side-Scroller" could not be done without changing the editor's camera, which the brief forbids.
2. Genre and mode were **locked during Play**.
3. **Platformer + 2D needs Box2D** bodies and 2D colliders. The valley's player, terrain and colliders are 3D, so Play refused it.
4. The game camera's **orthographic mode was 2D-only** (fixed at depth 0, drawing every depth), so a side view of a 3D world would have been blocked by the terrain in front of the player.

## 2. Architecture (`TD-118`)

- **A test setting apart from the scene's own:** `Scene.playAs` = `PlayAs(genreId, mode)`, saved as `"playAs": {"genre", "mode"}` only when set. The scene's `gameGenre` stays the project genre and its `gameMode` what the world is built as, so the editor's view never changes. Play resolves `playAs` first (`PlayProfiles.resolvePlayAs`), in the editor and in the game runtime.
- **2D over a 3D world is a side view:** `GameGenres.setSideView` / `sideView`; Platformer's is `platformerSideView`: camera `SIDE_ORTHOGRAPHIC` (an orthographic follow camera 3 m in front of the play plane that draws nothing nearer, so the world in front of the player is cut away), movement `PLANE_RUN` (left/right along x at the player's depth, jump), physics 3D on the world's own colliders and terrain. Nothing in the scene is converted or deleted.
- **Camera support:** `CameraComponent.orthographicSection` (new, saved only when on); `GameCameraRig` draws such a camera at its entity's depth between its clip planes. `ProfileCameraRig` turns the Play copy's camera into the section when Play starts; the authored camera keeps its own projection.
- **Switching:** `PlayAsChoices.choose`: outside Play it sets Test As; during Play it stops Play (the authored scene is restored), sets it, and starts Play on a fresh copy, saying so in the status bar.
- **Validation:** a 2D world is refused 3D-physics pairs; a genre without a side view is refused 2D over a 3D world; unknown genres and planned pairs are refused, each with the reason.

## 3. Implementation (files)

| Module | File | Change |
|---|---|---|
| engine-scene | `play/PlayAs.java` (new) | the Test As value |
| engine-scene | `Scene.java`, `serialization/SceneSerializer.java` | `playAs` field, read and written (only when set), refused when broken |
| engine-scene | `play/GameTestProfile.java` | camera kind `SIDE_ORTHOGRAPHIC` |
| engine-scene | `play/GameGenres.java` | side-view constants, `platformerSideView`, `setSideView` / `sideView`; registered in `standard()` |
| engine-render | `components/CameraComponent.java`, `serialization/CameraComponentSerializer.java` | `orthographicSection` |
| engine-render | `camera/GameCameraRig.java` | a section camera at the entity's depth with its clip planes |
| engine-render | `play/ProfileCameraRig.java` | the `SIDE_ORTHOGRAPHIC` rig; makes the copy's camera the section |
| engine-render | `play/PlayProfiles.java` | `resolvePlayAs`; `resolve` uses `playAs` |
| editor-core | `EditorState.java` | `getPlayAs` / `setPlayAs` (refused during Play), `onPlayAsChanged` |
| editor-core | `file/SceneFileController.java` | a Test As change marks the scene unsaved |
| editor-core | `play/PlayAsChoices.java` (new) | the offered choices, labels, summary, `choose` (restarting Play), `parse` |
| editor-desktop | `ui/PlayAsSelector.java` (new) | the Test As drop-down, its summary and the status bar badge |
| editor-desktop | `EditorApplication.java` | Test As under Game Mode in World Settings; "Testing: …" in the status bar; aids `GDXUNITY_EDITOR_PLAY_AS` and `GDXUNITY_EDITOR_DRAWER=General` |
| docs | `technical-decisions.md` | `TD-118` |

## 4. Tests

| Command | Result (from the XML reports) |
|---|---|
| `./gradlew :editor-desktop:test --tests "*GenreSwitchAcceptanceTest"` | 1/0. The owner's acceptance Tests 1–4 on the real `action-rpg-valley-3d` sample: (1) plays as Action RPG + 3D, perspective camera, one ground-walking mover, W walks across the ground; (2) Test As Platformer · 2D during Play restarts Play: same entity count, one camera rig, one side-running mover and no Action RPG mover, orthographic section camera in front of the play plane, D runs right with depth kept within 0.5, Space jumps and gravity brings the hero back down, world mode still 3D, the editor's view unchanged; (3) back to the scene's own genre: third-person again, and after Stop the authored scene's JSON is **identical** to the one loaded, camera still perspective; (4) saved, file holds `"playAs"`, reopened in a new editor with the same Test As, project genre and mode, Play starts as the side view |
| `:engine-scene:test --tests "*PlayAsTest"` (new) | 5/0: save/load, nothing written when unset, broken values refused, Platformer's side view, `setSideView` validation |
| `:engine-render:test --tests "*PlayAsResolutionTest"` (new) | 4/0: resolution 3D → side view → another 3D genre → itself; refusals with reasons (no side view, 3D pair on a 2D world, unknown genre; a 2D world tested as 2D stays on Box2D); the rig makes the copy's camera an orthographic section 3 m in front of the player; a plain 2D orthographic camera unchanged; `orthographicSection` saved only when on |
| `:editor-core:test --tests "*PlayAsChoicesTest"` (new) | 5/0: choices for a 3D and a 2D world, unoffered saved choice kept, aid format, the summary (project, testing, dimension, camera, camera match, refusal), setting outside Play without changing genre, mode or view |
| Test 5, regression: `./gradlew :engine-scene:test :engine-render:test :editor-core:test :editor-desktop:test :engine-desktop:test --continue` | `engine-scene` 291/0, `engine-render` 245/0, `editor-core` 758/0 (1 skipped, pre-existing), `engine-desktop` 182/0, `editor-desktop` 307 with **1 failure**: `SampleInventoryTest`, a generated table now listing `GenreSwitchAcceptanceTest` among the Action RPG Valley sample's tests (caused by this work). Regenerated with `GDXUNITY_UPDATE_AUDIT=1`; re-run without it: `SampleInventoryTest` 10/0, `AssetSupportMatrixTest` 6/0. The existing 2D, 2.5D and 3D profile tests (`PlayProfilesTest` 18, `Platformer2DProfileTest` 2, `PlayableGenrePairsTest` 2, `GameCameraRigTest` 4, `ProfilePlayStepTest` 6, `GenreChoicesTest` 5) pass unchanged |
| Smoke runs at 1920×1080, `--scene samples/action-rpg-valley-3d.json --play` with `GDXUNITY_EDITOR_PLAY_AS` unset, `platformer:2d`, `platformer:2d,scene`, and `platformer:2d` with `GDXUNITY_EDITOR_DRAWER=General` | `Smoke test rendered 150/150/240/150 frames, 0 error(s)`, exit 0 each |

## 5. Screenshots (1920×1080, taken by the editor, looked at by the agent)

All in [`evidence/genre-switch/`](../evidence/genre-switch/), from `--scene samples/action-rpg-valley-3d.json --play --smoke-test`:

| File | Shows |
|---|---|
| [`play-01-action-rpg-3d-1920x1080.png`](../evidence/genre-switch/play-01-action-rpg-3d-1920x1080.png) | the sample as itself: perspective camera behind the Hero, the valley in depth |
| [`play-02-side-scroller-2d-1920x1080.png`](../evidence/genre-switch/play-02-side-scroller-2d-1920x1080.png) | `GDXUNITY_EDITOR_PLAY_AS=platformer:2d`: orthographic side view, the terrain cut in front of the Hero, trees behind at one scale; status bar "Testing: Platformer / Side-scroller · 2D side view"; the Console's "Testing as Platformer / Side-scroller + 2D: a side view of this 3D world…" |
| [`play-03-switched-back-3d-1920x1080.png`](../evidence/genre-switch/play-03-switched-back-3d-1920x1080.png) | `platformer:2d,scene`: started as the side-scroller, switched back during Play; the Console shows "Simulation stopped. Authored scene restored." then the restart, the status bar "Testing: Action RPG · 3D", and the view is the same third-person view as `play-01` |
| [`play-04-test-as-panel-1920x1080.png`](../evidence/genre-switch/play-04-test-as-panel-1920x1080.png) | World Settings › General during the side-scroller test: Game Genre still Action RPG, Game Mode still 3D, Test As and its summary |

## 6. Save and reopen

`GenreSwitchAcceptanceTest` Test 4: Test As set to Platformer · 2D, the scene is marked unsaved, saved, the file holds `"playAs"`, a new editor reopens it with the same Test As, the project genre still Action RPG and the mode still 3D, and Play starts as the side view with one side-running mover.

## 7. Outstanding limitations

- **Only Platformer has a side view.** Other genres in 2D over a 3D world are refused with the reason; adding one is a `setSideView` call with its own profile.
- **The side view's look:** the cut shows the terrain's surface between the play plane and the cut as a steep green band under the player, and the sky shows below it; trees within 3 m in front are cut. Tuning (`SIDE_VIEW_CUT_DISTANCE`, `SIDE_VIEW_HEIGHT`) has not been reviewed by the owner.
- **Things that stay as authored:** the sample's on-screen help text still describes the Action RPG keys; NPCs, animals and objects off the play plane are drawn but cannot be reached. Nothing is deleted.
- **Exported games** play `playAs` too (the runtime resolves the same way, `TD-035`); remove Test As before exporting to ship the project genre.
- **Web:** `engine-babylon` does not read `playAs`; it keeps it as an unknown member (`TD-106`).
- **Not checked by a person:** keyboard play in the window (running, jumping, landing on platforms in the side view); the drop-down itself has no headless widget test (its logic is `PlayAsChoices`, tested).
