# PROD-003 — Manual acceptance verification (2026-12-10)

Separate verification report for the two PROD-003 criteria left open in
[`prod-003-project-store-seam-and-manifest-rules.md`](prod-003-project-store-seam-and-manifest-rules.md) §2 (criterion 7, seen working
in the running editor; criterion 8, save time on large projects). That report was **not** changed: updating it was not authorised.

| Item | Value |
|---|---|
| Agent | Claude Code |
| Platform | Windows 11 Pro, 8 logical CPUs, Temurin 21.0.11 (Gradle toolchain), editor at 1280x720 |
| Git | HEAD `460ada3` at start and end; nothing staged or committed |
| Baseline | Java 2,909 tests / 0 failures / 1 skipped; `tsc` clean; Vitest 668/668 |
| Evidence folder | [`evidence/prod-003/`](../evidence/prod-003/) |
| Projects used | Scratch copies only, outside the repository: **P1** = copy of `fixtures/contract-v1/interop/vj1-valley-desktop` (22 files, has a manifest); **P2** = copy of `assets/` (7,542 declared files, 160 MB) with `startScene` added to the copy's marker and a first manifest written by one headless save, because the editor uses the store only for projects that already have a manifest |

**Limitation, stated up front.** This agent cannot press keys or click in the editor window. The available UI-automation tools
work only with macOS apps and their accessibility trees, and the editor is a Windows OpenGL window. Every step that needs a click
in the editor is recorded as **Blocked (owner action needed)**. No unit test or headless run was substituted for it.

## 1. Phase 1 — Running-editor verification

| # | Step | Status | Evidence |
|---|---|---|---|
| 1.1 | Open a representative project in the editor | **Passed (open only)** | `--project` smoke launches, exit 0, 180 frames, 0 errors in the Output Log. Real frames saved by the editor: [`open-p1-valley-1280x720.png`](../evidence/prod-003/open-p1-valley-1280x720.png) (Reference Valley, outline 54, status "Saved"), [`open-p2-bench-1280x720.png`](../evidence/prod-003/open-p2-bench-1280x720.png) (outline 75, assets 6,575). Logs: `smoke-open-*.log`. Both projects opened through `ProjectStore.open()` (manifest present; no "manifest cannot be read" failure) |
| 1.2 | Save through the editor UI | **Blocked (owner action needed)** | The editor was opened on P1 at 21:17 with a monitor attached (CPU, memory, thread dump each second). As of 21:45 no save had happened: P1's files were byte-identical to the snapshot taken before launch, and the render thread never entered `LocalProjectStore.save` |
| 1.3 | Verify the manifest and project files after the UI save | **Blocked** (depends on 1.2) | Ready: snapshot of every P1 file's SHA-256 taken before launch, for a diff after the save |
| 1.4 | Close and reopen | **Blocked** (depends on 1.2) | — |
| 1.5 | Scenes, entities, components, prefabs and settings preserved | **Blocked** (depends on 1.2) | — |
| 1.6 | Screenshots and logs | **Partial** | Open frames and logs above; there are no frames of a save, because none was made |

**What the owner needs to do (about 5 minutes):** in the P1 editor, change Hero's Position X, place one building, press Ctrl+S,
read the status bar (expected: "Saved reference-valley.json (revision xxxxxxxx)"), close the editor, and report the values. The agent
then diffs the files, checks the manifest, and reopens the project for step 1.5.

## 2. Phase 2 — Large-project performance (P2, 7,542 files)

### 2.1 Measurements (reproducible)

[`SaveBench.java`](../evidence/prod-003/SaveBench.java) reopens the project and saves one scene through `LocalProjectStore.forEditor`,
the same store and the same call the editor makes. It runs on the calling thread, as the editor does. Five runs per project:

| Project | Reopen (wall) | Reopen (CPU) | Save (wall) | Save (CPU) | Peak heap | Manifest |
|---|---|---|---|---|---|---|
| P1, valley (21 entries) | 59–141 ms | 31–125 ms | 466–897 ms | 453–844 ms | 22–29 MB | 5 KB |
| P2, benchmark (7,542 entries) | **11.7–15.8 s** | 11.4–15.4 s | **61.2–95.5 s** | 60.4–92.0 s | 116–146 MB | 1.4 MB |

Raw data: [`bench-open-save-p1-valley.csv`](../evidence/prod-003/bench-open-save-p1-valley.csv),
[`bench-open-save-p2-7542-files.csv`](../evidence/prod-003/bench-open-save-p2-7542-files.csv). Earlier the same day the P2 save measured
35–55 s, and the contract-v1 store (only files a scene reaches, 72 entries) saved the same project in 0.85–1.03 s. Times vary with
machine load, and the scratch folder is 11 levels deep, which raises the per-path cost (§2.3). Memory is not a concern: under 150 MB
of heap.

**Reproduce:** compile `SaveBench.java` against `:editor-core`'s test runtime classpath, then run
`java SaveBench <project> <scene> <repo>/assets 5`.

### 2.2 Does a save block the editor thread?

**Yes, by code inspection and measurement. Not observed on screen.**

- **Code.** Save is the `Save Scene` action (`DefaultEditorActions.java:301`, `files::save`). It is run by scene2d listeners and shortcuts,
  which LibGDX handles inside the render loop on the LWJGL3 `main` thread. `SceneFileController` starts no thread and uses no
  executor (searched: no `Executor`, `Thread`, `CompletableFuture` or `postRunnable`). `saveRevision` calls `projectStore.save(...)`
  directly.
- **Measurement.** Save CPU time is 96–99% of its wall time, all on the calling thread. On the render thread, that means no frame is
  drawn for the whole save: 60–95 s on P2. Reopening (`AssetInventory.verify` re-reads and re-hashes every listed file) blocks for
  11–16 s in the same way.
- **UI responsiveness on screen:** **Blocked.** This needs the owner to save P2 in the editor while watching it. A monitor (kept outside the repository: CPU,
  memory and thread state every 0.5–1 s) is ready to record that session.

### 2.3 Where the time goes

[`CostSplit.java`](../evidence/prod-003/CostSplit.java) and a JFR profile of one save
([`cost-split-and-profile.txt`](../evidence/prod-003/cost-split-and-profile.txt)):

| Work over all 7,542 files | Time |
|---|---|
| List the declared files | 0.1–0.2 s |
| **SHA-256 of every file** | **0.9–1.1 s** |
| `ProjectPaths.resolve` of every path | 7.1–8.5 s per pass |
| `toRealPath` of every file | 3.8–5.0 s per pass |

The JFR profile shows **89.9%** of the render thread's native-method samples inside `sun.nio.fs.WindowsPath.toRealPath`, mostly Windows
`FindFirstFile`/`FindClose` (2,316 native samples against 77 Java samples). `ProjectPaths.resolve` calls `toRealPath` twice per path:
once on the project root, which is the same every call, and once on the file. The G5/G10 disk-spelling pass calls it once more per
file. A save resolves every declared file and every string in every JSON file that could be a path, so it makes tens of thousands
of these calls. **Hashing is about 1–2% of a save.**

### 2.4 Is the saved manifest accurate?

**Yes.** Checked independently in Python, without the product's code, against P2 after the benchmark saves:

| Check | Result |
|---|---|
| Declared files on disk (rules from TD-116 G5) vs manifest entries | 7,542 vs 7,542: none missing, none extra |
| Size and SHA-256 of every entry | 0 mismatches |
| Paths equal ignoring case (G10) | 0 |
| Entries with a licence id (G6) | 2,255; every id is a record in the project's `licenses/manifest.json`, and every file those 30 records cover carries its record's id |

## 3. Phase 3 — The two proposals (evaluation only; nothing implemented)

### 3.1 Skip re-hashing unchanged files (reuse the previous entry when size and modified time match)

- **Effect on time: small.** Hashing is about 1 s of a 60–95 s save (§2.3). On its own this proposal would barely change the measured
  delay. It would matter more on projects with large binaries (HD textures, models) and few files.
- **Manifest correctness:** a file changed without a size or modified-time change keeps a stale hash. That can happen with tools that
  preserve timestamps (some copy and archive tools), with coarse timestamp resolution (FAT/exFAT: 2 s), or with a same-size edit inside
  that resolution. The manifest would then claim a hash the file does not have.
- **Data integrity and recovery:** the damage is limited, because `open()` re-hashes every listed file (`AssetInventory.verify`) and
  reports a mismatch, but only at the next open, on this or another client. If sync (A16) trusts manifest hashes to decide what to
  upload, a stale hash could hold back a changed file. A safe version should re-hash when in doubt (for example, a timestamp within 2 s
  of the previous save), and always for scenes and files written by the save itself.
- **Concurrency:** none added (still on one thread).

### 3.2 Move saving into a background operation

- **Effect:** the editor keeps drawing frames and responding; the save takes as long as before. It needs a visible "Saving…" state.
- **Concurrency:** the scene must be captured on the render thread before the save starts (`sceneJsonForSave()` already returns a
  string, which helps). Edits made during the save must keep the editor *Unsaved*: `markClean()` must apply only to the captured state,
  not to whatever is current when the save ends. A second Save, Save As, Open, Play or Quit during a save must wait, be refused, or be
  queued. Two concurrent saves would race on the base revision. The store refuses a stale base with a conflict, so no data is lost,
  but the person would see a false "saved elsewhere" message.
- **Data integrity:** unchanged if the commit stays as it is (files written pending, the journal is the commit point, then moved into
  place). The long part (inventory and hashing) happens **before** the commit, so stopping there leaves the project untouched.
- **Recovery:** quitting the editor during the commit phase relies on the existing journal recovery. Quitting during the inventory phase
  loses only that save. Quit must wait for, or cancel, a running save; otherwise the JVM could exit between pending writes and the
  journal.

### 3.3 Observation (not one of the two proposals; also not implemented)

The measured cost is path resolution, not hashing. Resolving the project root's real path once per save instead of once per call, and
avoiding a per-file `toRealPath` where the walk already gives the disk spelling, would target about 90% of the time. Correctness needs
care: the symbolic-link escape check in `ProjectPaths.resolve` must keep checking each file's real location. This needs a decision
before any work.

## 4. Conclusion

| | Criteria |
|---|---|
| **Passed** | Projects open in the running editor through the store (P1 and P2, real frames); saved manifest accurate on the 7,542-file project (§2.4); save and reopen measured reproducibly with CPU and memory (§2.1); thread blocking established from the code and measurements (§2.2) |
| **Failed** | Save time on large projects: 61–95 s (and 11–16 s reopen) on the 7,542-file project, blocking the render thread. PROD-003 criterion 8 is **not met** |
| **Blocked (owner action)** | UI save, file check after it, close/reopen and preservation (Phase 1, 1.2–1.5); on-screen responsiveness during a P2 save (§2.2) |

**Remaining risks.** (1) Any project that grows to thousands of files freezes the editor for about a minute per save. (2) The proposal
most likely to be chosen first (skipping re-hashing) does not address the measured cost. (3) Reopen time grows the same way, since it
re-hashes and resolves every entry. (4) Nothing about saving has yet been seen in the running editor.

**Is PROD-003 ready for owner acceptance?** **Not yet.** Correctness looks sound (automated tests, manifest check), but criterion 7 is
blocked until the owner performs the UI save, and criterion 8 fails. The owner can accept the correctness work with the performance
finding tracked as a separate task, or keep PROD-003 open until a performance fix is approved and verified.

No commit, push, stash, reset, branch change or other destructive Git operation was performed. No process other than editors this
agent launched was started or stopped.
