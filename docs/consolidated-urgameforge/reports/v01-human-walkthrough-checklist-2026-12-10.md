# V01 Human Walkthrough Checklist — Shell & Branding (2026-12-10)

Draft checklist for the owner's walkthrough of todo items `V01-M01` to `V01-M07`, expanded from
[`v01-shell-and-branding.md`](v01-shell-and-branding.md) §5 into step-by-step actions with an expected result and a place to record
what was seen.

| Item | Value |
|---|---|
| Status | **ACCEPTED BY OWNER 2026-12-10** — the owner ran the walkthrough on Windows 11 (desktop editor, launched at 1280x720) and approved it in writing: "you can approve the e2e testing its exactly what is required". Per-step results were not reported, so each row reads *Accepted by owner*, not Pass. |
| Prepared | 2026-12-10 (draft; no check has been performed or observed) |
| Platform | Windows 11, desktop editor (`./gradlew :editor-desktop:run`) |
| Recorded by | Owner only. An agent must not mark any check passed (AGENTS.md §8, §9). |

## 0. Before you start

1. **Run this after the 5 PM PROD-003 verification.** Check `V01-M02` also covers the 2026-12-10 Properties clipping change (E2E
   finding O2), which has not yet been tested.
2. Free memory: at least 4 GB, the same limit as the verification plan.
3. Launch from the repository root: `./gradlew :editor-desktop:run`. To start at a fixed size, set
   `GDXUNITY_EDITOR_WINDOW=1280x720` (or `1920x1080`) first; 1024x640 is the smallest the editor accepts.
4. **Do not save** during this walkthrough. If the editor asks about unsaved changes on close, choose not to save. Nothing in
   this checklist needs a saved file, and the bundled sample project should stay as it is.
5. Record each result as **Pass**, **Fail** (with what you saw) or **Not run**, and the window size you used.

## 1. Checks

### V01-M01 — Window title and header (P1)

| Step | Action | Expected |
|---|---|---|
| 1.1 | Launch the editor. Without opening or saving a scene, read the window title bar. | `Untitled - urGameForge` |
| 1.2 | Read the editor's own header (top left). | `urGameForge / Untitled` |
| 1.3 | Make any small edit (for example, move an object), then read the title again. Undo the edit with `Ctrl+Z`. | An asterisk appears after the edit: `Untitled* - urGameForge` |
| 1.4 | Look for the old product name anywhere on screen (header, menus, Settings > About). | No "Forgeroom" or "GdxUnity" visible |

Acceptance: brand matches TD-112, nothing breaks.  Result: ______  Notes: ______

### V01-M02 — Responsive Properties panel at 1280x720 and 1920x1080 (P1)

Run steps 2.1–2.5 at **1280x720**, then again at **1920x1080**.

| Step | Action | Expected |
|---|---|---|
| 2.1 | Open the **Terrain** drawer. Look at the Properties panel. | Brush settings fit the panel width; no control is cut off on the right; no horizontal scrollbar |
| 2.2 | Open **Objects**, then **Buildings**, then **Characters**. | Same as 2.1 for each |
| 2.3 | Close the drawers, select an object, and look at the Transform rows (Position, Rotation, Scale). | All three X, Y and Z fields are fully visible |
| 2.4 | Select an object with a model and read the Model **File** row. | A long path ends in "..." inside the panel; no scrollbar covers it |
| 2.5 | Look for row names that run into the field or checkbox beside them. | Long names end in "..."; hovering one shows the full name |

Acceptance: no horizontal clipping or overlapping widgets at either size.
Result at 1280x720: ______  Result at 1920x1080: ______  Notes: ______

### V01-M03 — Collapse and restore Properties (P1)

| Step | Action | Expected |
|---|---|---|
| 3.1 | Click **×** in the Properties header. | Properties hides; the viewport takes at least 70% of the window width |
| 3.2 | Click **Properties: off** in the status bar. | Properties returns (the status bar shows `auto`) |
| 3.3 | Collapse again, then open a map drawer (for example Terrain). | Properties comes back to show the tool's settings |

Acceptance: one click collapses; the status bar or a tool tab restores.  Result: ______  Notes: ______

### V01-M04 — Top tabs and bottom links stay in step (P1)

| Step | Action | Expected |
|---|---|---|
| 4.1 | Click the top **Assets** tab. | The Assets panel opens, and the bottom `Assets` link shows it as open; one panel only |
| 4.2 | Click the bottom **Assets** link. | The same panel closes; the top tab follows |
| 4.3 | Repeat 4.1–4.2 with **Layers**. | Same behaviour; never two Layers panels |
| 4.4 | Click the top **Scripts** tab. | The Visual Scripting graph editor opens. The Console does not open or close. |
| 4.5 | Click **Scripts** again. | Back to the world view |
| 4.6 | Click **Console** in the bottom status bar. | The Console opens and closes on its own, whatever Scripts is doing |

Acceptance: Assets and Layers share state across top and bottom; Scripts toggles Visual Scripting; Console stays separate.
Result: ______  Notes: ______

### V01-M05 — Disabled AI Assistant tab (P2)

| Step | Action | Expected |
|---|---|---|
| 5.1 | Hover the muted **AI Assistant** tab. | A tooltip says it is not available yet (A18/A19 pending) |
| 5.2 | Click it. | The status bar explains it honestly; no crash, and no prompt box that looks like it works |

Acceptance: honest tooltip and status; nothing misleading.  Result: ______  Notes: ______

### V01-M06 — Left-rail tools and the layout switch (P1)

| Step | Action | Expected |
|---|---|---|
| 6.1 | Click each left-rail tool in turn: **Select, Paint, Sculpt, Move, Rotate, Scale, Erase**. | Each one highlights, the previous one turns off, and Properties shows that tool's settings where it has any |
| 6.2 | With an object selected, try Move, Rotate and Scale on it, then `Ctrl+Z`. | The gizmo matches the tool; undo restores the object |
| 6.3 | Open **Settings → Panels → Switch Studio / World Layout**. | The TD-107 World layout opens; the scene and selection are unchanged |
| 6.4 | Switch back the same way. | The Studio layout returns with the scene and selection unchanged |

Acceptance: every tool activates cleanly; the layout switch keeps the scene.  Result: ______  Notes: ______

### V01-M07 — Typing letters does not trigger tool shortcuts (P1)

| Step | Action | Expected |
|---|---|---|
| 7.1 | Open **Objects**, click the search box and type `w e r f`. | The letters appear in the box; the active tool and the camera do not change |
| 7.2 | Select an object, click a Properties text field (for example the name) and type `w e r f`. | The letters appear in the field; no tool switches; the view does not jump to the selection |
| 7.3 | Click into the viewport and press `w`. | Now the shortcut works (the Move tool) |

Acceptance: text entry is never taken over by global shortcuts.  Result: ______  Notes: ______

## 2. Results summary (owner fills in)

| Check | Priority | Result | Window size(s) | Notes |
|---|---|---|---|---|
| V01-M01 | P1 | Accepted by owner (2026-12-10) | 1280x720 launched | Step results not reported |
| V01-M02 | P1 | Accepted by owner (2026-12-10) | 1280x720 launched | Step results not reported |
| V01-M03 | P1 | Accepted by owner (2026-12-10) | 1280x720 launched | Step results not reported |
| V01-M04 | P1 | Accepted by owner (2026-12-10) | 1280x720 launched | Step results not reported |
| V01-M05 | P2 | Accepted by owner (2026-12-10) | 1280x720 launched | Step results not reported |
| V01-M06 | P1 | Accepted by owner (2026-12-10) | 1280x720 launched | Step results not reported |
| V01-M07 | P1 | Accepted by owner (2026-12-10) | 1280x720 launched | Step results not reported |

## 3. After the walkthrough

- A failed check is recorded, not fixed on the spot. Any fix needs the owner's approval first (the same rule as the
  PP-M01/A15 acceptance).
- Status-document updates (`todo-list.md`, `project-status.md`, `feature-matrix.md`, `agent-handover.md`) are made only after the
  owner's written authorisation, using the results recorded above.
- No commit, push or other destructive Git operation was performed in preparing this checklist.

## 4. Session notes (2026-12-10, recorded by Claude Code)

- Ran after the PROD-003 automated check (full Java suite: 2,909 tests, 14 failures in `editor-desktop`/`engine-desktop`, none in PROD-003 code; web Vitest 667/667).
- The editor was launched twice with `GDXUNITY_EDITOR_WINDOW=1280x720`; both sessions ended with exit code 0 and no crash log. The owner confirmed they closed it and that object placement (a tower from Buildings on the plane) works as required.
- An agent observed none of the screens; the acceptance above is the owner's.

