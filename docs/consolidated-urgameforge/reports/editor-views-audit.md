# Editor views — audit (superseded by completed repair & verification report)

> [!NOTE]
> This interrupted audit was completed and verified on 2026-12-07. See [`editor-views-repairs-and-verification.md`](editor-views-repairs-and-verification.md) for the implemented fixes (Fix A, Fix B, Fix C), full 24-module test results (`2,755` passed, `0` failed), and 7 live GPU screenshots in [`../evidence/editor-view-repairs/`](../evidence/editor-view-repairs/).

- **Date:** 2026-12-06
- **Request:** "Diagnose and Repair the Editor View System".
- **State:** audit started; **no code was changed**. Work stopped early because the usage limit was reached.
- **Git:** HEAD `460ada3`; no Git operation was performed.

## Evidence so far

Captures were taken with the editor's own testing aids: `--smoke-test`, `GDXUNITY_SCREENSHOT` and `GDXUNITY_EDITOR_DRAWER`. Every run passed: 180 frames and 0 Output Log errors each.

| Run | Result |
|---|---|
| Default launch | Captured |
| Terrain | Captured and inspected |
| Objects | Captured and inspected |
| Buildings | Captured, not yet inspected |
| Characters | Captured, not yet inspected |
| Scripts | Captured, not yet inspected |

## Root causes found

1. **Stale saved view (main cause of the "grid with decorative objects" look).**
   - `%APPDATA%/GdxUnity/viewport_layout.json` was written on 2026-11-14 and holds `{"version":1,"root":{"type":"pane","view":"X_AXIS"}}`.
   - The Isometric view was only added on 2026-11-20 (commit `2391dad`), so this file could not have recorded a choice of Isometric.
   - `EditorApplication.loadViewportLayout` keeps a saved layout as is, so every launch opens the 3D scene edge-on from the X axis instead of in the V02 isometric view.
   - Proposed fix: `ViewportLayout` JSON version 2; a version-1 file resets once to `ViewportLayout.single(ISOMETRIC)` with an informational status message, covered by a test in `ViewportLayoutTest`.
   - **Workaround now:** choose *Isometric* in the view drop-down at the right of the tab row, or delete that file.
2. **The Scripts tab does not open the visual scripting editor.**
   - In `EditorDrawers.ALL`, Scripts is bound to `PanelLayout.TOGGLE_CONSOLE` (the Output Log and Profiler drawer).
   - The Blueprint-style `GraphEditorPanel` sits in the hidden centre `TabbedPanel` (`CENTER_TAB_GRAPH`). It is reachable only by opening a `.graph` asset or through Add Component → Graph Script.
   - Proposed fix: the Scripts tab selects `CENTER_TAB_GRAPH` (opening the last or selected graph) and the map tabs return to the World view. The Console stays on the status bar's Console link (TD-112). This changes the documented meaning of the tab, so `EditorDrawers` and its tests must change with it.
3. **"No ground yet: press New Level" is correct for the opened scene.** The Editor Sample Scene and the animation samples contain no terrain. The Terrain view shows its tool, brush settings and **Map & Ground Options**, which contains New Level, but the button is collapsed by default (`LevelPalette`), so the empty state does not show the action itself. Proposed fix: show New Level directly in the empty state.
4. **The AI Assistant tab is disabled on purpose** (`TD-112`, binding; `A18`/`A19` are blocked on the external UDX AI contract). Making it a working assistant needs an owner decision and that contract. It must not be faked.

## Verified working (from the captures)

- **Terrain:** the tab opens the level editor (Raise tool, brush size, strength, falloff) in Properties, and the rail switches to the terrain tool.
- **Objects:** the tab opens the object palette (Place, search, All/Trees/Rocks/Plants, 9 items with licences) in Properties.
- **Shared panels:** Assets (Project, Import, Poly Haven, ambientCG), Layers (the outline, with Create/Duplicate/Delete) and the Console drawers open.

Editing in these views is not yet verified: creating a level, sculpting, placing, transforming, layer operations, and save/reopen.

## Remaining work

- Inspect the Buildings, Characters and Scripts captures.
- Implement fixes 1–3 with tests.
- Verify each view's tools on a separate test project (do not touch `animation-samples-3d`): New Level, sculpt, paint, place, transform, delete, layers, save and reopen.
- Update `todo-list.md`, `known-issues.md` and `milestone-roadmap.md`.
