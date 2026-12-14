# UrGameForge ↔ UrConnex VPS integration: architecture assessment

- **Date:** 2026-12-08. **Author:** Claude Code, on owner instruction. **Status:** proposal; nothing implemented and nothing approved. HEAD `460ada3`.
- **Scope:** how UrGameForge desktop and web Studio can read and save projects through `urconnex-api` without destabilising the desktop.
- **Not done:**
  - No UrGameForge code, project format, fixture or setting changed. This file is the only addition.
  - A16 has not started.
  - Nothing was sent to any server.
- **UrConnex was not inspected.** AGENTS.md §2 and `development-guidelines.md` forbid reading the UrConnex repository from this session. Everything said about the UrConnex side below is therefore a **requirement or an assumption to verify**, not a finding.
  - The earlier A01 audit (§9) and the asset-storage report ([`docs/reports/migration-to-urconnex-report.md`](../../reports/migration-to-urconnex-report.md)) reached the same position.
  - To verify the assumptions, either authorise a read of the UrConnex repository or have its side export an OpenAPI or route list.
- **Products not conflated:** `docs/urconnex-milestone-roadmap.md` in this repository is the **UCX Creative Suite** roadmap, a different UrConnex product. It was not used as a source for this design.

## 1. Architecture assessment

### 1.1 What exists today (verified in this repository)

| Area | Implementation | State |
|---|---|---|
| **Project format** | `gdxunity.project` marker (format 2: `projectId`, `manifest=`) plus `project-manifest.json`, `contractVersion: 1` (TD-106). Schema: [`specifications/contracts/project-manifest.schema.json`](../specifications/contracts/project-manifest.schema.json) | Stable. Covered by fixtures `fixtures/contract-v1/**` and both clients' tests |
| **Manifest fields** | `projectId` (UUID), `name`, `startScene`, `scenes[{id,path}]`, `assets[{path, kind, size, sha256, licence?}]`, `capabilities{required, optional}`, `revision{id, base, savedBy{client, version}, savedAt}`, `extensions` (kept unchanged) | Contract limits: 20 000 assets, 512 MiB per file, 512-character paths; no `..`, absolute or backslash paths |
| **Asset hashing** | `AssetInventory` (desktop) and `sha256Hex`/`verifyAssets` (web): SHA-256 of every file a scene reaches, transitively through JSON assets and glTF `uri`s, sorted by path | Implemented on both clients |
| **Revisions** | `ProjectStore` interface: `open`, `save(base, sceneTexts, addedRequired, createManifest)`, `saveAsCopy`. Results `Saved`, `Conflict(yourBase, current)`, `ReadOnly`, `NeedsManifest`. No last-write-wins and no automatic merge (TD-106). The interface Javadoc already requires a cloud store to compare the base **atomically on the server** | Interface is provider-neutral and ready for a second implementation |
| **Desktop store** | `LocalProjectStore`: file lock, pending files plus a journal as the commit point, crash recovery on open. Revisions are a **concurrency token, not a history**: each save replaces the previous files | Integrated. `SceneFileController` constructs `LocalProjectStore` directly (lines 317 and 489; field typed `LocalProjectStore`) |
| **Desktop asset editors** | Terrain, Edit 3D Model, materials, sprites and others write their files **straight into the project folder**. The store's commit covers only the scene texts, the manifest and the marker; the manifest then hashes whatever is on disk | Works locally. A cloud store must upload those files as part of the save (§3) |
| **Web contract library** | `engine-babylon/src/project/contract.ts`: `parseManifest`, `evaluate`, `verifyAssets(read)`, `nextManifest`, `RevisionConflict`, `markerText` | **Implemented, used only by tests** (A15 vj2 and vj4) |
| **Web Studio project I/O** | Opens a shipped sample (`?scene=`) or a single `.json` from disk. Loads terrains, models and textures by **relative URL from its own `public/` copy of `assets/`**. Saves the scene JSON only. Never reads or writes a manifest | **Not integrated** (A15 walkthrough discrepancy D-W1) |
| **Web Studio technology** | Vite + TypeScript + Babylon.js (`engine-babylon`, TD-041). **Not Next.js.** Next.js is the UrConnex front end (`project-vision.md`) | The brief's "Web Studio (Next.js)" needs a decision: embed the existing Studio in UrConnex's Next.js, or rewrite it (§4.1) |
| **"Ownership"** | `OwnerComponent` and `ownership/1` (TD-108) mean **in-game player ownership** of entities (Mountain Scouts and similar) | **No user, account, tenant or permission concept exists** in UrGameForge. Tenant ownership is entirely new and server-side |
| **Licences** | The manifest's `licence` field is meant to carry TD-094 record ids for third-party files | The editor passes an empty licence map (`SceneFileController` 317/489). The A15 manifests list 17 Kenney models with **no `licence`**. This matters as soon as a server redistributes files |
| **A16 requirements in the docs** | Blocked on an external UrConnex API contract (`GATE-004`). Stated needs: tenant-scoped authenticated access, server-side atomic revision check (409), offline-first desktop, tokens in the OS credential store, no embedded secrets, cancelled uploads, large-asset limits. A21 (shared asset library in UrConnex) is **paused** by the owner | Requirements only; no contract |

### 1.2 Assessment

- **The contract is a good fit for a server.** It already has a stable project id, a revision id plus base for optimistic concurrency, content hashes for every reached file, size and path limits, and capability negotiation. The cloud store can be built around it **without changing contract v1** (§6.3 lists the optional changes and their implications).
- **The desktop can stay unchanged inside.** About 60 source files use the file system directly. If the cloud store keeps a **local working-copy folder** and syncs it, every editor keeps working on real files. Only the save and open path changes, behind the existing `ProjectStore` interface.
- **The web is the larger job.** It needs a project concept, an asset URL resolver in place of relative `public/` fetches, multi-file save and the manifest flow. The contract library already exists.
- **The server can stay format-agnostic.** `urconnex-api` should validate the manifest structurally (schema, paths, limits, hashes, sizes) and store it **byte-exactly**. It should never parse scenes, terrains or models. That keeps engine knowledge out of UrConnex and preserves unknown data by construction.

## 2. Gap analysis

| ID | Gap | Where | Severity | Needed for |
|---|---|---|---|---|
| G1 | The UrConnex API, auth scheme, tenant model, storage and limits are unknown to this repository | External | **Blocker** | Phase 2 |
| G2 | The web Studio cannot open or save a project: no manifest, assets come from bundled `public/` (D-W1) | `engine-babylon/src/editor/EditorApp.ts`, `terrainEditing.ts`, `SceneBuilder`, `main.ts`, `editor-main.ts` | High | Phase 4 |
| G3 | `SceneFileController` is hard-wired to `LocalProjectStore` | `editor-core/.../file/SceneFileController.java` | Medium (small refactor) | Phase 3 |
| G4 | A save does not own its asset files: editors write them directly, and the commit covers scenes, manifest and marker only. A remote store must upload every changed reached file before committing | `LocalProjectStore.commit` | Medium | Phase 3 |
| G5 | The manifest lists only files **reached from scenes**. Files used only from code (script helper classes, files a script loads at runtime, unreferenced terrains or songs) would not be synced | `AssetInventory` | Medium; **owner decision** (§6.3) | Phase 3 |
| G6 | Third-party files are saved without `licence` ids | `SceneFileController` | Medium (legal before hosting) | Phase 3 |
| G7 | There is no revision history, only the current head. Local revision ids are client-generated, and `savedAt` is client time | Contract | Low (the server adds history, §5) | Phase 2 |
| G8 | There is no user, tenant or permission concept, and no sign-in | Both clients | High | Phases 3 and 4 |
| G9 | `WEB_SUPPORTED` is stale: it omits `terrain-edit/1`, `atmosphere/1` and the profiles (A15 observation O1) | `contract.ts` | Low | Phase 4 |
| G10 | Path case: Windows folders are case-insensitive, while a server and browsers are case-sensitive. Two manifest paths that differ only in case would collide on a Windows working copy | Contract path rule | Low; needs a rule | Phase 2 |
| G11 | glTF files load sibling `.bin` and `.png` files by relative URI. Hash-addressed download URLs break that unless downloads are also addressable by path | Web loaders | Medium | Phases 2 and 4 |
| G12 | The proposed storage decision record was earlier called "TD-110", but TD-110 is now the web genre profiles. The cloud decision needs a new number (next free: **TD-116**) | `technical-decisions.md` | Housekeeping | Phase 1 |

## 3. Proposed API contract (for agreement with the UrConnex side)

**Conventions:**
- Base path `/api/gameforge/v1`; JSON in UTF-8.
- Authorisation on every call (§3.4).
- Ids in URLs; project paths only as manifest data or in the read-by-path route below, checked with the contract's path rule.
- Errors use `application/problem+json`, with a machine-readable `code`.

### 3.1 Projects and revisions

| Method and route | Purpose | Responses |
|---|---|---|
| `GET /projects` | The caller's projects in the current tenant: id, name, head revision, role, updated time | 200 |
| `POST /projects` | Register a project: `{projectId, name}` from the manifest. The first revision follows through the commit flow (§3.2) | 201; 409 `project-exists` (id taken: the client must "Save as copy" with a new id) |
| `GET /projects/{id}` | Metadata, `headRevision`, the caller's role | 200; 404 (also when the caller lacks access, so ids are not revealed) |
| `GET /projects/{id}/head` | The head manifest, **byte-exact**. `ETag` is the revision id | 200; 304 with `If-None-Match` |
| `GET /projects/{id}/revisions?before=&limit=` | History: id, base, author, client, received time | 200 |
| `GET /projects/{id}/revisions/{rev}/manifest` | A past manifest, byte-exact | 200 |
| `POST /projects/{id}/revisions` | **Commit.** Body: `{baseRevision, manifest}` (manifest text). Header `Idempotency-Key: <manifest.revision.id>` | 201 `{revision}`; **409** `revision-conflict {yourBase, current}`; 422 `missing-blobs [sha256…]`, `invalid-manifest`, `limit-exceeded`; 403 `read-only` |
| `POST /projects/{id}/copies` | "Save mine as a copy": a new project id and name, first revision based on none | 201 |
| `PATCH /projects/{id}` / `DELETE /projects/{id}` | Rename / soft delete (restorable for a retention period) | 200 / 204 |
| `GET`, `PUT`, `DELETE /projects/{id}/members[/{userId}]` | Roles `owner`, `editor`, `viewer` within the tenant | 200 / 204 |

**Commit rules, applied in one database transaction:**
1. Lock the project row (`SELECT … FOR UPDATE`).
2. If `head ≠ baseRevision`, answer 409 with the current head.
3. Validate the manifest: schema, path rule, limits, `projectId` matches the route, and `revision.base` equals `baseRevision`.
4. Check that every `assets[].sha256` exists for this tenant with the stated `size`; otherwise 422 with the list of missing blobs.
5. Insert the revision, move the head, commit.

A repeated `Idempotency-Key` returns the first result, so a retry after a dropped connection is safe.

### 3.2 Assets (content-addressed, per tenant)

| Method and route | Purpose |
|---|---|
| `POST /projects/{id}/blobs:check` `{sha256: [...]}` | Which of these the server does **not** have for this tenant. Answers only for the caller's tenant, so it cannot be used to probe others |
| `PUT /projects/{id}/blobs/{sha256}` | Upload a small file (suggested ≤ 16 MiB) in one request. The server hashes while streaming and rejects a mismatch (422 `hash-mismatch`) |
| `POST /projects/{id}/uploads` `{sha256, size}` → `{uploadId, partSize}` | Start a resumable upload for large files |
| `PUT /uploads/{uploadId}/parts/{n}` | One part. Idempotent per part |
| `POST /uploads/{uploadId}/complete` | The server verifies the size and SHA-256, then publishes the blob |
| `DELETE /uploads/{uploadId}` | **Cancel.** Parts are discarded immediately. Abandoned uploads expire after a TTL (suggested 24 h) |
| `GET /projects/{id}/blobs/{sha256}` | Download. `ETag` = sha256, `Cache-Control: private, immutable`, `Range` supported. Allowed only if a revision of this project references the hash |
| `GET /projects/{id}/revisions/{rev}/files/{path…}` | **Read by project path** (resolved through that revision's manifest). Needed so glTF relative URIs and the web loaders work unchanged (G11). The same caching applies |

**Why cancelling is safe:** a blob is invisible to any project until a commit references it, and the commit is the only step that changes the head. Cancelling at any point leaves the project exactly at its previous revision. Orphaned blobs are garbage-collected (§5.4).

### 3.3 Save sequence (both clients)

1. Build the next manifest locally, with `revision.base` set to the head the client opened. This code exists on both clients.
2. `blobs:check` with every asset hash.
3. Upload the missing blobs: small ones by `PUT`, large ones resumable. Show progress, offer Cancel.
4. `POST revisions`. On 409, show TD-106's existing choice: **Save mine as a copy** or **Reload theirs**. On 422 `missing-blobs` (for example a blob was garbage-collected between check and commit), re-upload and retry once.

### 3.4 Authentication and tenancy (assumptions to verify against UrConnex)

**Identity.** UrConnex remains the identity provider; `urconnex-api` issues the tokens.
- **Desktop:** OAuth 2.0 **Authorization Code with PKCE through a loopback redirect** (or the Device Authorization Grant if that suits UrConnex better).
  - Short-lived access tokens and a refresh token, kept in the **OS credential store** (Windows Credential Manager first).
  - No embedded client secret.
- **Web:** the UrConnex session. Same-origin cookies when the Studio is served under the UrConnex domain (§4.1), so CORS stays closed.

**Tenancy.**
- Every project row carries `tenant_id`; every query filters on it.
- A project's members have a role (`owner`, `editor`, `viewer`).
- A `viewer` receives the manifest and blobs, but writes answer 403 `read-only`. The clients map that to the existing `SaveResult.ReadOnly` path, so no new UI state is needed.

**Kept separate.** Tenant and member roles are **unrelated** to the in-game `OwnerComponent` and `scenario.players` (TD-108). The server never reads or changes those.

### 3.5 Concurrent editing and conflicts

| Stage | Behaviour |
|---|---|
| **v1 (proposed)** | TD-106 as decided: optimistic concurrency, 409 on a stale base, then "Save mine as a copy" or "Reload theirs". No last-write-wins and no silent merge |
| **Optional v1.1** | An advisory **presence** marker (`POST /projects/{id}/presence`, a heartbeat): "Alex is editing on the web". It warns before a conflict happens and never blocks |
| **Later, own decision record** | A semantic three-way merge of scene files, built on the web `compareScenes` and a desktop equivalent: merge non-overlapping entity edits automatically and show overlaps. Terrains and binary assets stay "pick one" |

## 4. Client integration

### 4.1 Web Studio

**Hosting decision first.** Recommendation: **keep `engine-babylon` as the Studio and embed its static build in a UrConnex Next.js route** (for example `/games/engine/studio/[projectId]`, as `build-and-deployment.md` already anticipates). Rewriting the Studio in Next.js would discard the A13–A15 and V08 work and its tests. Next.js hosts the page and the session; the Studio stays a client-side application.

**Changes in `engine-babylon`, in this order:**
1. **`ProjectSource` abstraction**, a refactor with no behaviour change:
   - Its interface: `readText(path)`, `readBytes(path)`, `url(path)`, `manifest()`, `save(changes)`.
   - Implementations: `BundledSamples` (today's behaviour, kept for samples and tests) and later `UrConnexProject`.
   - Every relative `fetch(path)` and Babylon loader URL goes through `url(path)`. The known sites are `terrainEditing.terrainData`, the model, texture and material loaders in `SceneBuilder`, audio clips and graphs.
2. **`UrConnexProject` source:**
   - Open `head`, run `evaluate()` (read-only or limited when capabilities are missing) and verify the assets lazily with `verifyAssets`.
   - Load each file through the read-by-path route at the opened revision, so glTF relative URIs work.
   - Cache blobs in the browser Cache API, keyed by hash.
3. **Save:**
   - Collect the changed scene texts, the edited terrains (`terrainOverrides`) and any new files.
   - Run `nextManifest`, then the §3.3 sequence, with a progress bar, Cancel, and the conflict choice.
4. **Update `WEB_SUPPORTED`** to what the web really supports (G9), with tests.
5. **Optional:** a local-folder source using the File System Access API (Chrome and Edge only) for offline or local use. Not required for the cloud.

### 4.2 Desktop

**The principle: the editor keeps editing a real folder.** A remote project is a **working copy** in a cache directory (for example `%LOCALAPPDATA%\urGameForge\projects\<projectId>`), plus a small sync record. The sync record (`.urgameforge-remote.json`, outside the manifest) holds:
- the server URL;
- the project id;
- the last synced revision;
- any unpushed local revision.

**Steps:**
1. **Seam, no behaviour change:**
   - `SceneFileController` takes a `ProjectStore` from a factory instead of constructing `LocalProjectStore` (G3).
   - All existing tests must pass unchanged.
   - Local projects keep using `LocalProjectStore`, and they stay the default.
2. **`RemoteProjectStore implements ProjectStore`**, composed of a `LocalProjectStore` over the working copy plus an HTTP sync client.
   - **Open:**
     - fetch `head`;
     - download only the blobs missing from the hash-keyed cache, verifying each hash;
     - materialise the folder;
     - open it with `LocalProjectStore`.
   - **Save:**
     1. Commit locally first; the existing journal protects against crashes.
     2. Push: `blobs:check`, upload, commit, with `revision.base` set to the last synced head.
     3. On success, record the new head.
     4. On 409, return the existing `SaveResult.Conflict`; the existing UI handles it.
   - **Offline:** a save succeeds locally and the status reads "Saved on this computer, not uploaded". The next push, manual or on reconnect, sends the **current** state as one revision based on the last synced head. If the head has moved, the person gets the conflict choice. Nothing is lost: "Save mine as a copy" creates a new cloud project from the local state.
3. **Sign-in and project list:**
   - Project > "Open from UrConnex…" and "Upload to UrConnex…", the latter turning a local project into a cloud project by first commit.
   - Token storage as in §3.4.
   - Everything stays off when the person is not signed in.
4. **Asset files (G4):** because the push uploads **every file listed in the manifest** whose hash the server lacks, terrain, edited-mesh and material files written directly by the editors are uploaded without changing those editors.
5. **Not changed:**
   - the game runtime (it plays an exported or local folder);
   - the editors, gizmos, undo and Play;
   - legacy and local projects;
   - the export flow.

## 5. Storage

### 5.1 Recommendation

| Concern | Recommendation | Reason |
|---|---|---|
| Metadata and revisions | **PostgreSQL** | Transactions give the atomic base check; plain queries cover history, membership and quotas |
| File bytes | **Filesystem on the VPS behind a `BlobStore` interface** in `urconnex-api`, laid out `blobs/<tenant>/<ab>/<cd>/<sha256>`. Move to S3-compatible object storage (for example MinIO, or a provider) when the disk or backups demand it | Simplest on one VPS; the interface keeps the move cheap. **Not `bytea`**: it bloats backups and vacuum and streams badly |
| Integrity | SHA-256 verified **on upload** (server-side, streaming) and **on download** (client-side, already implemented) | The manifest already records the hashes |
| Revision model | **Manifest snapshots plus content-addressed blobs.** Each revision stores its full manifest (a few KB to a few hundred KB); unchanged files are shared by hash | Full history at almost incremental cost, with no diff or patch engine and trivial restores. Incremental scene diffs are not worth their complexity |
| Deduplication | **Per tenant only** | Cross-tenant deduplication would let a hash check reveal that another tenant has a file |

### 5.2 Suggested tables

```text
gf_projects        (id uuid pk, tenant_id, name, head_revision_id, created_by, created_at, deleted_at)
gf_project_members (project_id, user_id, role)                                   -- owner | editor | viewer
gf_revisions       (id uuid pk, project_id, base_id, manifest_text text, manifest jsonb,
                    client, client_version, client_saved_at, received_at, author_user_id)
gf_revision_assets (revision_id, path, sha256, size, kind)                       -- derived from the manifest, for reference queries and GC
gf_blobs           (tenant_id, sha256, size, storage_key, created_at, pk(tenant_id, sha256))
gf_uploads         (id uuid pk, tenant_id, project_id, sha256, size, received_bytes, state, expires_at)
```

### 5.3 Limits and permissions

- **Per file:** 512 MiB (the contract's `MAX_ASSET_BYTES`). Per project: 20 000 assets. Path length 512.
- **Per tenant:** a storage quota, which is UrConnex's decision; exceeding it answers 422 `quota-exceeded` **before** the upload starts.
- **Request sizes:** align nginx `client_max_body_size` and Spring's request limits with the single-`PUT` ceiling and the part size. Large files must use resumable uploads, never one huge request.
- **Storage access:**
  - The blob directory is owned by the API's service user, mode 0700. nginx never serves it directly.
  - Downloads go through the API's authorisation check, or through nginx `X-Accel-Redirect` **after** that check for speed.
- **Licences:** refuse files whose licence is unknown when the licence policy requires it. TD-094 and TD-103 records must be carried in the manifest first (G6) before third-party files are hosted. Serving them is redistribution.

### 5.4 Housekeeping

- **Garbage collection:** delete a blob when no revision of any non-deleted project in the tenant references it, no upload is pending, and a grace period (suggested 7 days) has passed.
- **Revision retention:** keep all revisions, or the last N plus daily snapshots. This is an owner decision.
- **Backups:** PostgreSQL dumps plus the blob directory, restored together. Test the restore before going live.

## 6. Migration plan

### 6.1 Phases

| Phase | Where | Content | Done when |
|---|---|---|---|
| **1. Stabilise** | This repository | Close A15 and V09 (owner walkthrough; D-W1 decision). Freeze contract v1 as the cloud baseline. Decide G5, G6 and G10 (§6.3). Write **TD-116** (cloud project store) once the API is agreed. Record that A16 covers **project** storage and A21 (paused) covers the **shared library** | A15/V09 accepted; TD-116 approved |
| **2. UrConnex API and storage** | **UrConnex repository**, by a session authorised there | §3 and §5 as an OpenAPI document, then the implementation. An isolated staging environment on the VPS. **Contract tests using this repository's fixtures** (`valley-journey-project`, `vj1`–`vj3`): upload, commit, download, byte-identical | OpenAPI agreed; staging passes the fixture round trip, cancellation, limits and 409 tests |
| **3. Desktop** | This repository | (a) The `ProjectStore` seam, with no behaviour change. (b) `RemoteProjectStore` against an **in-process fake server** generated from the OpenAPI. (c) Sign-in and token store. (d) Offline save and push. (e) Upload and conflict UI. (f) Licence ids in saves (G6). The cloud stays behind a setting until validated | All desktop tests unchanged and green; the fake-server tests pass; a manual staging walkthrough |
| **4. Web Studio** | This repository, then the UrConnex Next.js route | (a) The `ProjectSource` refactor on bundled samples (no behaviour change, Vitest and Playwright green). (b) `UrConnexProject` source and save. (c) `WEB_SUPPORTED` fix. (d) Embedding under the UrConnex route, with session and CSP | Web opens and saves a staging project; Playwright journey against staging |
| **5. Validate** | Both | The A15 journey vj1→vj4 **through the API** on staging: desktop and web, each by hand and in automation. Plus concurrent edits (409 both ways), offline save then reconnect, cancelled upload, a 500 MB file, quota exceeded, viewer read-only, backup and restore | Owner acceptance report; production deployment needs separate authorisation |

### 6.2 Recommended implementation order

1. Owner decisions in §7.
2. The OpenAPI contract, agreed by both sides. This is the single most important dependency.
3. In this repository, the two **no-behaviour-change seams**, desktop `ProjectStore` injection (3a) and web `ProjectSource` (4a). They are useful even without the cloud (the web gains local-folder open) and de-risk everything after them.
4. UrConnex staging: the API, storage and fixture contract tests.
5. Desktop `RemoteProjectStore`, against the fake server, then staging.
6. Web `UrConnexProject`, then embedding.
7. Phase 5 validation, then production.

### 6.3 Project-format implications (none required for contract v1)

| Topic | Change? | Implication |
|---|---|---|
| Manifest stored byte-exact; server validates only | No | Unknown data is preserved by construction |
| Push rewrites `revision.base` to the last synced head (local chains squashed into one revision) | No schema change | Local revision ids between pushes do not appear in cloud history. Document it in TD-116 |
| Server `received_at` alongside the client's `savedAt` | No (server-side column) | `savedAt` stays the client's clock |
| **G5:** also list files that no scene reaches (scripts' helper sources, runtime-loaded files) | **Semantic change** to `AssetInventory`; the schema already allows it | Older clients still read it. Manifests grow. Needs an addendum to TD-106 and fixture updates |
| **G6:** fill `licence` for third-party files | No schema change | Manifests change on the next save; regenerate the fixtures |
| **G10:** case rule, "paths must be unique ignoring case" | **Validation change** | Could reject an existing project with such a pair (none known). Needs an addendum to TD-106 |
| Sync record `.urgameforge-remote.json` | New local file, never uploaded | Must be excluded from the inventory, like `.forgeroom-save.lock` |

## 7. Dependencies, risks and decisions

### Dependencies

1. **UrConnex API contract and auth scheme (G1):** blocks phases 2–5. Needs either authorisation to read the UrConnex repository from this repository's sessions, or an exported OpenAPI or route list from the UrConnex side.
2. A VPS staging environment isolated from production, with its own database and blob directory.
3. Owner decisions: the web hosting model (§4.1); G5, G6 and G10; revision retention; quotas; whether A21's shared library joins later.

### Risks

| Risk | Mitigation |
|---|---|
| The desktop is destabilised | A working copy keeps all file access unchanged; local projects stay the default; the seam lands first with no behaviour change; the cloud stays behind a setting |
| Tenant data leaks | Every query filters on tenant; deduplication per tenant; 404 for no access; blob reads only via referencing revisions |
| A lost save or a silent overwrite | Atomic base check on the server, idempotent commits, local commit before push, no last-write-wins |
| Network failures and hangs | Timeouts, resumable uploads, explicit errors that name the file, offline saves |
| Licence and redistribution exposure | G6 fixed before any third-party file is hosted; unknown licences refused |
| VPS disk, backup and restore | Quotas, garbage collection, a tested restore, and the `BlobStore` interface to move to object storage |
| Large files through the proxy | Resumable parts within nginx and Spring limits |
| Web loader paths (glTF URIs) | The read-by-path route |
| Product boundary blurred | The API lives under its own `/api/gameforge/v1` namespace and tables `gf_*`; it never reads game content; the UCX Creative Suite and other UrConnex products are not involved |

### Decisions requested before any implementation

1. **UrConnex access:** may a session read the UrConnex repository to verify its auth, tenancy and storage (changing AGENTS.md §2 for this purpose)? Or will the UrConnex side provide an OpenAPI or route list?
2. **Web Studio hosting:** embed the existing `engine-babylon` Studio in a Next.js route (recommended), or rewrite it?
3. **Bytes storage:** filesystem behind `BlobStore` now, object storage later (recommended), or object storage from the start?
4. **G5, G6, G10** as in §6.3.
5. **Scope:** A16 is project storage only, and A21 (shared library) stays paused. Confirm.
6. **Order:** may the two no-behaviour-change seams (desktop `ProjectStore` injection, web `ProjectSource`) start after A15 and V09, before the UrConnex contract exists?

Nothing in this document has been implemented. No commit, push or change outside this file was made.

---

## 8. Owner Decision Resolution & Production-First Strategy (`TD-116`, Approved 2026-12-08)

The open architectural questions in §7, together with the UCX-AI boundary risks and production sequencing, were formally decided by the owner on 2026-12-08 and recorded as binding decision **`TD-116`** in [`../technical-decisions.md`](../technical-decisions.md):

1. **Decisions on §7 Questions:**
   - **Q1 (UrConnex repository access):** Repository separation (`AGENTS.md` §2) remains intact; integration details must be supplied via an external API description (OpenAPI / route contract), never by bypassing repository separation.
   - **Q2 (Web Studio hosting):** Retain Vite + TypeScript + Babylon.js (`engine-babylon`, `TD-041`) and embed the Studio into a UrConnex Next.js route (no Next.js rewrite).
   - **Q3 (Storage):** PostgreSQL for project/revision/permission metadata + VPS filesystem storage behind a `BlobStore` abstraction.
   - **Q4 (`G5`, `G6`, `G10`):** Approved — manifests include all declared project files required for editing, building, and running (`G5`); record third-party asset provenance and licences (`G6`); enforce case-insensitive project path uniqueness (`G10`); cross-engine portability between LibGDX and Babylon.js is mandatory.
   - **Q5 (`A16` / `A21` scope):** `A16` covers project cloud storage only; `A21` shared asset library remains **paused**.
   - **Q6 (Client seams):** Desktop `ProjectStore` injection and Web `ProjectSource` behaviour-preserving abstractions are authorised **only after** `A15` and `V09` acceptance.
2. **Production-First 5-Phase Sequence (`TD-116` §2):**
   - **Phase 1:** Desktop production readiness (`LibGDX`).
   - **Phase 2:** Web production readiness (`Vite + Babylon.js`, including full browser `TD-106` project contract integration resolving `D-W1`).
   - **Phase 3:** UrConnex platform, auth, revision, and project-storage integration (`A16`).
   - **Phase 4:** End-to-end production verification, security, performance, backup/recovery (zero dependency on AI services).
   - **Phase 5:** Future AI integration (`A18`/`A19`, single UrConnex-facing gateway, client staging inbox never mutating `headRevision`, default-deny provenance/redistribution-rights gate, `TD-062`/portable format validation, zero dependency on internal UCX-AI or TrueForge APIs).
3. **Implementation Status (2026-12-08):** Decisions recorded only; **no implementation work started**. `A15` and `V09` remain at their existing verification states pending human walkthrough evidence.
