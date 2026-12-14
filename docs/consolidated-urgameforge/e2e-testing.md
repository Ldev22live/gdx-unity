# urGameForge — Human End-to-End Walkthrough (recorded session)

- **Prepared:** 2026-12-09 by Claude Code, on owner instruction. HEAD `460ada3` (nothing committed).
- **Purpose:** one ordered, recorded walkthrough of every open human check on the desktop. It brings together the rows from
  [`reports/v09-v10-human-acceptance.md`](reports/v09-v10-human-acceptance.md) (`V09-M01`..`M13`, `A09-M01`, `V10-003-M`, `PRE5-*`) and
  [`reports/a15-v09-acceptance-walkthrough.md`](reports/a15-v09-acceptance-walkthrough.md) (A15 steps 1–10). Those documents
  still hold the detail and the background. This file is the running order for the session.
- **Status:** nothing below is passed until the owner does it. The agent records results only from what the owner did on screen
  and what the owner confirms in chat. An agent must never fill in a row it did not see.

## 0. How the session works

1. **The agent launches** the editor (and later the game runtime) and starts a **screen recording**.
2. **Recording method:**
   - `ffmpeg -f gdigrab -i desktop` records the whole desktop at 2 frames per second, with the mouse cursor drawn in.
   - The editor's console output goes to `editor.log`.
   - Both are saved in `%TEMP%\urgameforge-e2e\<session>\`, outside the repository. Selected frames are copied to
     `evidence/e2e-2026-12-09/` afterwards.
   - **The whole desktop is recorded, so keep other private windows off screen during the session.**
   - A window-only recording does not work: the editor's title changes with the scene and its saved state.
   - An input logger (clicks and keys) was tried first. Windows Defender blocked it as keylogger-like, and that block was
     respected.
3. **Tell the agent in chat when you start and finish each step**, for example "A3 start" and "A3 done". The agent notes the
   time, which links each step to its part of the video.
4. **Say PASS / FAIL / NOTE in chat** whenever you like, for example "A4 fail: message cut off". When you're done, the agent
   reviews the recording against the "Expected" column and drafts the Result column. **You confirm it before anything is marked.**
5. **If something fails, do not fix it.** Carry on, and the agent records it in §7.

**Before starting:** close Chrome and other heavy apps (aim for 4 GB or more of free RAM). Use a window size of at least 1280 × 720.

## Part A — A15 final project, desktop (`A15` steps 1–6, 9–10; `V09-M08`; `A09-M01`)

**Setup (the agent does this):** copy `fixtures/contract-v1/interop/vj3-valley-desktop` to `%TEMP%\a15-walkthrough\project` and launch
`gradlew :editor-desktop:run --args="--project %TEMP%\a15-walkthrough\project"`. The fixture itself must never be saved over.

| # | Action | Expected | Fail if |
|---|---|---|---|
| A1 | Wait for the valley to load | Title names `reference-valley.json`; status "Loaded scene from: reference-valley.json"; bottom right "64 × 64 · Saved". No red Console errors, no read-only notice. Valley, village, lake and waterfall visible | Error dialog, read-only notice, black ground, missing buildings |
| A2 | Look at the meadow at the left front (x −1760, z 1760) where the orange lookout box stands | A gentle round mound. **The base of the lookout box sits exactly on the ground** | Box floats about 20 units up, sinks in, or a spike or hole |
| A3 | Select **Scouts Lookout** in Layers and read Properties. Then open **World Settings > Players** | Position −1760.0 / 352.2 / 1760.0; BOX 80 / 120 / 80, orange. **Owner: Mountain Scouts.** Players lists Valley Keepers and Mountain Scouts | Owner reads Unowned or Unknown; wrong position or size; a player missing |
| A4 | **World Settings > Rules**, open **Valley Welcome** | Message exactly "Welcome back, Scouts: the lookout is up. Reach the Waterfall Overlook.", 5 s. Rules shows no problems and is not clipped | Old "Welcome to Reference Valley!" text, cut-off text, a rule problem |
| A5 | Select **Main Valley Cottage Back Wall**, press **F** | Model `models/edited/Cottage wall carved.gltf`; a small ledge or bulge, textured, no holes | Model still `wall.glb`; placeholder; torn geometry |
| A6 | Select **Village Outbuilding Back Wall**, press **F** | Model `…/building-kit/Models/GLB format/wall.glb`; a flat original wall | Points at the carved file or shows the bulge |
| A7 | Press **Play (▶)** | Game starts in the valley; the Hero spawns at Player Spawn | Error, black view, Hero missing |
| A8 | Wait about 1 s, then walk the Hero to the **Waterfall Overlook** | The new welcome shows for 5 s; "[ ] Reach the Waterfall Overlook" becomes "[x]"; **victory** | Old message, no message, objective not completing, no victory |
| A9 | Press **Stop** | The editor scene is back as before: lookout in place, still "Saved" | Changes left behind after Stop, scene marked unsaved |
| A10 (`A09-M01`) | Select the cottage back wall → **Customize > Edit 3D Model**. Move one vertex or face. **Don't save.** Click the window **×** | An **"Unsaved Mesh Edits"** dialog appears. **Cancel** keeps the editor open. Click × again, then **OK**: the editor closes | No dialog, or Cancel closes, or OK does not close |

If the editor asks about the scene when it closes, choose **Don't Save**: the copy is scratch.

## Part B — New game from the Reference Valley template (`V09-M01`..`M07`)

**Setup:** the agent relaunches the editor with no arguments.

| # | Action | Expected | Fail if |
|---|---|---|---|
| B1 (`M01`) | **Project > New Game**, pick **Reference Valley (64x64)**. Name it `E2E Valley`, press **Use as Template**, then **Open 'E2E Valley' (restarts the editor)** | The status names the new folder (note it in chat). The editor restarts in the Studio layout on the valley in isometric view, similar to `evidence/ui/urGameForge-target-2026-11-27.png` | Error making the project; the restart fails; the wrong scene |
| B2 (`M02`) | **Terrain:** Sculpt Raise, Lower, Smooth. Then Paint two different surfaces with different falloff. **Ctrl+Z / Ctrl+Y** after each | Each stroke is visible and smooth; the brush ring follows the cursor; undo and redo restore each step exactly | Stroke not visible, seams or holes, undo wrong or partial |
| B3 (`M03`) | **Assets** drawer: **Place in Scene** a model. Move, rotate, scale with the gizmos, then Delete it and Undo. Toggle **G** (Grid) and **X** (Snap). Press **Home** (Fit) and **F** (Fit Selection) | Gizmo handles respond where drawn; snap steps visibly; Fit frames the world; F frames the selection | Handle unresponsive or offset; Fit frames the wrong thing |
| B4 (`M04`) | **Properties:** change a light's colour or intensity, the lake's water preset, a model's shadow flags. Collapse the Layers, Assets and Console drawers | Each change shows in the view at once. No clipped fields. With drawers closed the 3D view is large (about 60 % of the window) | No visual change, clipped fields, view stays small |
| B5 (`M05`) | **World Settings:** add a player; set the outbuilding's Owner to it; edit the welcome rule's message (include a colon) | Player listed; Owner shows the name; Rules shows no problems | Owner unset after reselect; rule problem; clipping |
| B6 (`M06`) | Select a cottage wall → **Customize > Edit 3D Model**, change a face, **Save**, then **Back to World** | The world shows the edited wall; no error | Edit lost, error, or the original model file changed |
| B7 (`M07`) | **Save** (Ctrl+S). Close the editor. Tell the agent, who relaunches it on the project | Every change from B2–B6 is there; status "Saved" | Anything missing or reverted |
| B8 (`M08`) | **Play**: the edited message shows; walk to the Waterfall Overlook; the objective completes. **Stop** | Same as A8–A9, with your message | As A8–A9 |
| B9 (`M11`, optional) | Windows Settings > Display > Scale **125 %**, then **150 %**, with the editor open (restart it if asked) | Text readable, menus and drawers usable, nothing cut off | Unusable or clipped UI |

## Part C — Workspace persistence (`V10-003-M`)

| # | Action | Expected | Fail if |
|---|---|---|---|
| C1 | Drag two panel dividers to new positions. Close the editor; the agent relaunches it | The dividers come back where you left them | Reset to defaults |
| C2 | **Settings > Panels > Switch Studio / World Layout**, change a divider there, switch back | Studio and World each keep their own layout | One layout overwrites the other |
| C3 | **Settings > Panels > Reset Workspace Layout…** → **Cancel** | Nothing changes | Anything changes |
| C4 | Same again → **Confirm** | Only the active layout resets to first-run defaults (3D view about 60 % with drawers closed); the other layout keeps its state | Both reset, or no reset |

## Part D — Game runtime and export (`V09-M12`, `V09-M09`)

| # | Action | Expected | Fail if |
|---|---|---|---|
| D1 (`M12`) | The agent launches `:engine-desktop:run --args="--scene samples/reference-valley-64-3d.json"` at 1280 × 720. Walk around for a minute | Feels smooth (measured mean 11.7 ms / about 85 FPS, budget 16.7 ms) | Visible stutter or hitching |
| D2 (`M09`) | **Export Game only works from the packaged editor.** The agent builds it with `:editor-desktop:zipEditorPackage` and starts it. Open `E2E Valley`, **Project > Export Game…**, choose a folder, then start the exported `.exe` | Export completes with "Exported the game to …"; the exported game runs the valley and its rules | Export error; the game does not start; content missing |

## Part E — Web Studio (optional, separate recording)

The recorder ignores the browser by default. If you want this part, the agent restarts it with the browser included, and starts
`npm run dev` in `engine-babylon`. Use `editor.html?scene=reference-valley-64-3d.json` and **do not press Save**.

| # | Check | Expected |
|---|---|---|
| E1 (`PRE5-W1`) | Create a Box → Undo → Redo | Status "Unsaved ●" → "Saved ✓" → "Unsaved ●" |
| E2 (`PRE5-W2`) | Read the status bar | Names only "SpawnPointComponent, PlayerComponent" as not shown, ending "edit them in urGameForge Desktop." |
| E3 (`PRE5-W3`..`W8`) | Sun glow (isometric); sun disc (Sun Light Direction Y ≈ −0.12, Perspective; undo afterwards); lake ripples and Fresnel sky reflection; waterfall spray and curtain foam | As described in `v09-v10-human-acceptance.md` §5B |
| E4 (`M10`) | Same camera as the desktop; resize the browser from 1920 to 1024 px | Comparable look; layout usable at 1024 px |
| E5 (A15 7–10w) | Open the scratch `reference-valley.json`; check the lookout, Owner and welcome; Play to victory | 7: **BLOCKED (D-W1)**; 8a passes; 8b differs as expected (D-W1); 9w and 10w reach victory |

## Part F — Owner decisions at the end

1. `V09-M13`: may the `WORLD` layout be retired (TD-112)? Until you decide, it stays.
2. Accept V09, or list the fixes needed.
3. A15: conditional acceptance with `D-W1` tracked as `WEB-003`, or keep it open.
4. Whether to authorise `PROD-003` / `WEB-003` after acceptance.

## 7. Results (filled after the session, confirmed by the owner)

| Step | Result | Evidence | Note |
|---|---|---|---|
| A1–A10 | | | |
| B1–B9 | | | |
| C1–C4 | | | |
| D1–D2 | | | |
| E1–E5 | | | |

### Session 1 — 2026-12-09, 13:18–14:07 (agent observations from the recording; not owner-confirmed)

- **What was covered:**
  - **Recorded:** 13:19–13:50 in `part-a.mp4`; 13:50–14:07 in `part-a2.mp4`, which shows only the Windows lock screen.
  - **What happened:** the owner explored freely and sent no step markers. Only A1 can be matched to a step.
  - **How it ended:** Claude Code stopped the editor and the recording at about 14:07 because memory was low (2.9 GB free). The
    unsaved scratch changes were lost.
- **Frames:** in [`evidence/e2e-2026-12-09/`](evidence/e2e-2026-12-09/).

| ID | Time | Observation | Evidence | Suggested severity |
|---|---|---|---|---|
| A1 (observed) | 13:19 | Opens on the project. Title and header show `reference-valley.json`; status "Loaded scene from: reference-valley.json"; "64 × 64 · Saved". Console has 3 messages, none red. Village, lake, waterfall and the orange lookout are visible. Looks as expected (still needs owner confirmation) | `e2e-01` | — |
| E2E-O1 | 13:19 | A large, flat, washed-out white patch covers the east plateau in the isometric view. It looks like fog or an unresolved texture, not snow. A green terrain skirt hangs below the edge on one side only. Compare with the V07-002 east-edge fix | `e2e-02` | Medium (visual) |
| E2E-O2 | 13:21–13:26 | **Properties clipped at 1920 × 1080:** the Z column of Position, Rotation and Scale is cut off; labels run into their checkboxes ("Play On Start[x]", "Cast Shadow[x]", "Recv Shadow[x]"); the Model file path is truncated behind a horizontal scrollbar. The same happens with Lakeside Oak at 13:39 | `e2e-03`, `e2e-05` | Medium (V09-M04) |
| E2E-O3 | 13:26 | In Perspective the waterfall curtain's rectangle edges are visible: a bright straight line along its top and a thin blue vertical line on its right | `e2e-03` | Low (visual) |
| E2E-O4 | 13:28 | Scripts tab: a button pressed with no graph open logs **"No graph open" in red as an error**. It is a normal state, so a hint or disabled button would suit it better | `e2e-04` | Low |
| E2E-O5 | 13:28 | The **Import Script** dialog's file filter reads **"Scripts generated by Forgeroom"**, the old product name. The editor log also prints "Forgeroom Editor: opening …" at launch | `e2e-04` | Low (branding) |
| E2E-O6 | 13:28 | **Examples** in a project says "This project has no example graphs (graphs/samples/examples.json)", a dead end with no next step | `e2e-05` | Low |
| E2E-O7 | 13:28–13:37 | The Import Script dialog stayed open for about 9 minutes while Windows Quick Settings was open. The recording cannot tell whether the dialog was unresponsive or just left open. **The owner should say** | `e2e-04` | Unknown |
| E2E-O8 | 13:27 | Moving Cliff Ridge Pine 1 with the gizmo (MOVE_X/Y) worked; Console logged each drag and the status went to "Unsaved" | Console in `e2e-04` | — (works) |

### Session 2 — 2026-12-09, 14:46–14:52 (owner finding X1, checked against the recording and the source)

- **Recording:** `%TEMP%\urgameforge-e2e\2026-12-09-session2\rec_144628.mp4`.
- **Project:** a fresh scratch copy of the A15 project.
- **How it ended:** the owner closed the editor at about 14:52 (exit 0, not a crash).

#### X1a — Buildings and Characters show nothing to place (owner-reported, confirmed)

**Update 2026-12-09:** addressed by PP-1 and PP-2 (built-in starter library, and Characters in the thumbnail browser); see [`reports/pp-prefab-placement.md`](reports/pp-prefab-placement.md). Implemented & Integrated, Manually Not Verified: recheck in the next walkthrough.

| | |
|---|---|
| **Seen** | Buildings: "Buildings Tool · Place · **No prefabs in prefabs/buildings** · Click the ground to place". Characters: "**No prefabs in prefabs/characters**". Clicking the ground then logs a red **"Choose an object to place first"**, and the status bar turns to "Error". There is no list, no thumbnail, and no way to get one from there |
| **Evidence** | `e2e-07-buildings-empty-1448.png`, `e2e-08-characters-empty-1449.png`, `e2e-09-place-error-1449.png` |
| **Cause (source)** | The palettes list only the **open project's** `prefabs/buildings` and `prefabs/characters` folders (`StarterPalette.BUILDING_FOLDER` / `CHARACTER_FOLDER`, read by `ObjectPalette`, shown by `LevelPalette`). The shipped prefabs exist in the repository's `assets/prefabs/buildings` (CC0 House, Cottage, Watchtower) and `assets/prefabs/characters` (Player). They are copied into a project only when it is made through `StarterPalette.addTo`: the empty 2.5D and 3D starts, and the template path in `SceneFileController`. The A15 project, `fixtures/contract-v1/interop/vj3-valley-desktop`, was made by the interop journey, so it has no `prefabs/` folder |
| **Why it matters** | Any project without those folders — imported, made by the web client, older, or with the folder deleted — shows empty Buildings and Characters tabs and an error on click. That is a dead end with no explanation or remedy. Still to check in B1: whether **Project > New Game > Use as Template** projects get the palette (the gallery may take another code path) |
| **Suggested fix (needs approval)** | (a) When the project's folder is empty, list the shipped starter prefabs and copy one into the project the first time it is placed, the way Poly Haven downloads are handled. (b) At the least, replace the empty message with an "Add starter buildings/characters to this project" button. (c) Don't log "Choose an object to place first" as a red error when there is nothing to choose |
| **Severity** | **High:** it blocks a core World workflow, placing buildings and characters, in existing projects |

#### X1b — The graph editor (Scripts) is hard to notice and to read (owner-reported, confirmed)

| | |
|---|---|
| **Seen** | Scripts replaces the 3D view with a plain dark area that has no grid and no centred call to action. The only hint, "No graph open. Create one, or double-click a .graph", is small grey text in the top right corner, cut off at the panel edge. Its two rows of flat text buttons (New Graph … Refresh Nodes) have no icons or grouping. Several buttons stay highlighted after use (New Graph, Functions, Examples, Refresh Nodes, Generate TypeScript), which reads like a toggled state. Once a graph is made, nodes are small and low-contrast: "Event Begin Play" is barely visible, and a new "Subtract" node was dropped **on top of** it. The graph's name, "Foreground Pine 2 * graphs/Foreground Pine 2.grap…", is tiny and cut off. While on Scripts, Properties still shows the **Terrain tool** (Ramp, brush size), which is unrelated. Pressing a graph button with no graph open logs a red **"Open a graph first"** |
| **Evidence** | `e2e-10-graph-editor-empty-1450.png`, `e2e-11-graph-editor-nodes-1450.png`; Session 1 `e2e-05` |
| **Suggested fix (needs approval)** | An empty-state panel in the middle of the canvas ("New Graph", "Open Graph…", "Examples"), with a background grid. Node headers with contrast, and new nodes placed clear of existing ones. A readable graph title bar that isn't cut off. Toolbar buttons that don't stay highlighted. Properties showing the graph or the selected node instead of the terrain tool. Disable buttons that need an open graph instead of logging errors |
| **Severity** | Medium (usability; the feature works) |

#### Other observations in Session 2

| ID | Observation | Evidence | Severity |
|---|---|---|---|
| E2E-O10 | When the Terrain tool drop-down closes, its list stays visible faintly behind the brush sliders for a moment (Erode, Ramp, Path showing through) | `e2e-09` | Low |
| E2E-O11 | A new graph made while an entity is selected is named after it ("graphs/Foreground Pine 2.graph") and saved straight to disk ("Assets changed on disk: 1 added"). Nobody was asked for a name or place | `e2e-11` | Low |
| E2E-O1, O2 | Seen again: the washed-out east plateau, and the Properties clipping | `e2e-07` | as before |
