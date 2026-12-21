# UCX-AI Multimodal Creative Capability Roadmap

**Status:** Proposed roadmap — architecture and planning approval required  
**Scope:** UCX-AI, TrueForge and UrConnex integration  
**Document purpose:** Define the path from an informational assistant to a multimodal creative AI platform.

---

## 1. Vision

Transform UCX-AI from an informational assistant into a multimodal creative AI agent inside UrConnex.

Users should ultimately be able to ask UCX-AI to:

- Create 3D objects and models.
- Convert text descriptions and images into 3D assets.
- Generate and edit images and photographs.
- Create videos and animations from text, images and 3D assets.
- Generate songs, vocals, instrumental music and sound effects.
- Combine generated assets into complete multimedia projects.

UCX-AI should either perform a task directly through an available provider or coordinate specialist agents through TrueForge.

### Product and project boundaries

Preserve the existing project separation:

- **UrConnex:** User-facing platform and creative workspaces.
- **UCX-AI:** Shared AI assistant and intelligence layer.
- **TrueForge:** Multi-agent orchestration and execution harness.
- **urGameForge:** Separate creative/game development product.

Do not merge UrConnex and urGameForge. Shared AI infrastructure does not make them the same product.

---

## 2. Target architecture

```text
UrConnex users
      |
      v
UCX-AI — conversational assistant and task planner
      |
      v
TrueForge — multi-agent orchestration
      |
      v
UCX-AI Gateway — capability discovery and provider routing
      |
      +----------------+----------------+----------------+
      |                |                |                |
      v                v                v                v
  3D Agent         Image Agent      Video Agent       Music/Audio Agent
      |                |                |                |
      +----------------+----------------+----------------+
                              |
                              v
                  Creative Provider Registry
                              |
             +----------------+----------------+
             |                                 |
             v                                 v
      Local model providers              External providers
      ComfyUI / inference workers         Hosted APIs / services
             |                                 |
             +----------------+----------------+
                              |
                              v
                  Creative Job Management
                              |
             +----------------+----------------+
             |                |                |
             v                v                v
          GPU scheduler   Job queue       Asset storage
             |                |                |
             +----------------+----------------+
                              |
                              v
                 UrConnex creative workspaces
```

### Architectural principles

1. UCX-AI is the user-facing intelligence and planning layer; it should not be tightly coupled to one model.
2. TrueForge coordinates specialist agents, dependencies, retries and quality checks.
3. A provider registry describes what each model/provider can actually do.
4. Local and external providers should be interchangeable where their capabilities and output requirements are compatible.
5. ComfyUI may be used as a model execution/workflow engine; it should not replace UCX-AI or TrueForge.
6. Generation runs asynchronously through jobs, rather than tying up interactive API requests.
7. Generated assets must be validated and stored before UCX-AI reports successful completion.
8. GPU execution must be coordinated through the existing resource-management and lease mechanisms, after they have been audited.

---

## 3. Candidate technologies and models

These are candidates for evaluation, not approved installation choices. Model availability, licences, hardware needs and repository status must be checked at implementation time.

### 3.1 3D generation

| Candidate | Potential role | Evaluation notes |
|---|---|---|
| Microsoft TRELLIS | Image-to-3D generation | Evaluate supported inputs, output quality, memory use and licence |
| Microsoft TRELLIS.2 | High-quality image-to-3D and PBR assets | Check its stated VRAM requirements against the actual GPU |
| Tencent Hunyuan3D | Shape and texture generation | Review model and code licences separately, including commercial restrictions |
| TripoSR | Lower-resource image-to-3D baseline | Evaluate as a simpler baseline and fallback |

Required workflows:

- Text-to-3D, where supported by the selected model.
- Image-to-3D.
- Text-to-image followed by user-approved image-to-3D as an alternative workflow.
- Multi-view/reference-image input where supported.
- Texture generation.
- Mesh cleanup and optimisation.
- UV and material validation.
- Export to GLB/glTF and OBJ where supported.

Distinguish a textured mesh from a Gaussian splat or point cloud. These are different asset types and must be represented accurately in the product.

### 3.2 Image generation

| Candidate | Potential role | Evaluation notes |
|---|---|---|
| FLUX model family | Text-to-image and image workflows | Select a specific model and verify its commercial-use terms |
| Other suitable open-weight image models | Alternative local providers | Compare quality, VRAM, speed, editing support and licence |

Required workflows:

- Text-to-image.
- Image-to-image.
- Image editing and variations.
- Background removal.
- Upscaling.
- Multiple candidate outputs.
- Save generated images into UrConnex Media.

### 3.3 Video generation

| Candidate | Potential role | Evaluation notes |
|---|---|---|
| LTX model family | Text/image-to-video and audio/video workflows | Evaluate exact model version, memory and output support |
| Wan model family | Text-to-video and image-to-video | Evaluate quality, performance, licence and deployment complexity |

Required workflows:

- Text-to-video.
- Image-to-video.
- Video extension where supported.
- Scene and shot generation.
- Camera movement and cinematic styles.
- Upscaling and frame interpolation.
- Audio synchronisation.
- MP4 export.

### 3.4 Music and audio generation

| Candidate | Potential role | Evaluation notes |
|---|---|---|
| ACE-Step 1.5 | Music generation and editing | Evaluate vocals, lyrics, instrumental output, VRAM and licence |
| Other suitable open-weight audio models | Alternative music and sound providers | Assess each model's actual task coverage and commercial terms |

Required workflows:

- Text-to-music.
- Lyrics-to-song.
- Instrumental generation.
- Vocal generation.
- Background music.
- Sound effects.
- Audio-to-audio transformations.
- WAV and MP3 export.

Include consent and licensing controls for voice cloning and voice likeness.

### 3.5 Execution and workflow engine

**ComfyUI** should be evaluated as a common model execution and workflow engine. It can provide a node-based workflow environment and API integration for supported models and custom workflows.

It should remain behind UCX-AI's provider abstraction. UCX-AI and TrueForge should own user intent, task orchestration, provider selection, job state and application integration.

### 3.6 Provider evaluation checklist

For every candidate, document:

- Official repository and model source.
- Exact model/version and release status.
- Code licence and model-weight licence separately.
- Commercial-use restrictions and attribution requirements.
- Hardware and VRAM requirements.
- Supported input and output formats.
- Inference performance and memory use on target hardware.
- Installation and maintenance complexity.
- Integration/API method.
- Safety and content restrictions.
- Fallback alternatives.
- Evidence from a reproducible test.

Do not assume that open-source code or downloadable weights automatically permit commercial use.

---

## 4. Implementation roadmap

The roadmap is divided into independently testable milestones. Each milestone requires explicit approval before implementation begins.

### Milestone 0 — Infrastructure and foundations

**Objective:** Prepare the existing UCX-AI infrastructure for creative generation.

Work:

- Audit UCX-AI and TrueForge architecture and existing functionality.
- Verify NVIDIA driver, CUDA runtime, GPU visibility and available VRAM.
- Audit existing GPU leases, scheduling and resource controls.
- Evaluate ComfyUI as a separate generation service.
- Design a creative provider registry.
- Design asynchronous creative job management and queueing.
- Design progress reporting, cancellation and retry handling.
- Design persistent output storage and asset metadata.
- Separate model downloads, inference and application services.
- Establish health checks and observability for workers and providers.

Acceptance criteria:

- UCX-AI can submit a test generation job.
- TrueForge can select a registered test provider.
- The provider can execute the job and return an output.
- The output can be validated, stored and retrieved by UrConnex.
- Job state and progress are visible to the requesting user.
- Existing GPU lease and resource-management behaviour is preserved.

### Milestone 1 — Image generation

**Objective:** Enable UCX-AI to create and edit images.

Work:

- Integrate one approved image provider.
- Implement text-to-image.
- Implement image-to-image.
- Implement image editing and variations.
- Add background removal and upscaling where supported.
- Support multiple output candidates.
- Store outputs in UrConnex Media.
- Record provider, model, prompt, settings and generation metadata.

Acceptance criteria:

- A user can request an image in natural language.
- UCX-AI selects an available image provider.
- The generated output is validated and displayed.
- The user can save and reopen the result in UrConnex.
- UCX-AI reports failure accurately if generation does not complete.

### Milestone 2 — 3D generation

**Objective:** Enable UCX-AI to generate usable 3D assets.

Work:

- Implement image-to-3D using an approved model.
- Implement text-to-3D if a suitable provider supports it.
- Provide text-to-image followed by user-approved image-to-3D as an alternative.
- Evaluate multi-view input.
- Generate or apply textures.
- Clean and optimise meshes.
- Validate UVs, normals, materials and geometry.
- Validate exported GLB/glTF and OBJ files where applicable.
- Integrate previews and generated assets with UrConnex 3D Studio.

Acceptance criteria:

- A user can generate a model from an image.
- A user can generate a model from text directly or through an approved reference-image workflow.
- The exported asset passes the selected format validator.
- The asset loads in UrConnex 3D Studio.
- Materials and textures are preserved where supported.
- Asset type is correctly identified: mesh, splat or point cloud.

### Milestone 3 — Video generation

**Objective:** Enable UCX-AI to create videos and animations.

Work:

- Implement text-to-video.
- Implement image-to-video.
- Add scene and shot planning.
- Evaluate video extension and multi-shot workflows.
- Add camera movement and style controls supported by the provider.
- Add upscaling and frame interpolation where appropriate.
- Add audio synchronisation.
- Export MP4 and store metadata.
- Integrate with UrConnex Video Editor.

Acceptance criteria:

- A user can create a video from a text prompt or reference image.
- The job reports progress and can be cancelled.
- The resulting video passes media validation.
- The video can be opened in UrConnex Video Editor.
- UCX-AI reports actual output duration, format and completion status.

### Milestone 4 — Music and sound generation

**Objective:** Enable UCX-AI to produce music and audio assets.

Work:

- Implement text-to-music.
- Implement lyrics-to-song where supported.
- Implement instrumental generation.
- Evaluate vocal generation and voice controls.
- Add background music and sound-effect generation.
- Add supported audio transformation workflows.
- Export WAV and MP3.
- Integrate with UrConnex Sound Editor.
- Implement consent and rights controls for voice likeness and cloning.

Acceptance criteria:

- A user can generate a music or sound asset.
- The output passes audio validation.
- The user can play, save and edit it in Sound Editor.
- Model, prompt, duration and licensing metadata are recorded.
- Unsupported audio capabilities are not advertised.

### Milestone 5 — Creative multi-agent workflows

**Objective:** Allow TrueForge to coordinate several creative agents for one user request.

Example: create a cinematic advertisement.

1. UCX-AI interprets the request and creates a plan.
2. The planning agent prepares a script and scene breakdown.
3. Image Agent creates visual references.
4. 3D Agent creates required 3D assets.
5. Video Agent generates scenes.
6. Music Agent creates a soundtrack.
7. The workflow assembles the components using available editing services.
8. UCX-AI presents the completed project and its component assets.

Acceptance criteria:

- One request can initiate a multi-step workflow.
- Dependencies between tasks are respected.
- Each task has an independently visible state.
- Failed tasks can be retried or routed to compatible alternatives.
- Completed outputs are linked to the parent project.
- Users can review and approve intermediate results where required.

### Milestone 6 — UrConnex creative workspace integration

**Objective:** Make generated assets usable throughout UrConnex.

| UrConnex area | Integration |
|---|---|
| Media | Central library for generated and uploaded assets |
| 3D Models | Generated and imported models |
| 3D Studio | Preview and edit generated models |
| 3D Editor (AR) | Prepare generated assets for AR |
| AR World | Place compatible generated assets into the world |
| Video Editor | Edit generated video and combine scenes |
| Sound Editor | Edit generated music and effects |
| Image Editor | Edit generated photographs and artwork |

Acceptance criteria:

- Generated assets are accessible in the appropriate workspace.
- Users do not need unnecessary manual download/re-upload steps.
- Asset permissions and tenant ownership are preserved.
- Supported export and import formats are documented.
- Editing a derived asset does not silently overwrite the original.

### Milestone 7 — Production readiness

**Objective:** Make creative generation reliable and commercially operable for multiple users.

Work:

- Tenant isolation and user-specific generation history.
- GPU quotas and fair scheduling.
- Credit consumption, pricing and cost attribution.
- Provider health monitoring and fallback.
- Job cancellation, retries and recovery.
- Moderation and content-safety controls.
- Copyright and commercial licence checks.
- Storage lifecycle, retention and deletion.
- Metrics, logs, alerts and operational dashboards.
- Abuse prevention and rate limiting.
- Load, concurrency and failure testing.
- Backup and recovery procedures.

Acceptance criteria:

- Multiple tenants can use creative generation without data leakage.
- Resource limits are enforced.
- Credits are charged according to documented rules.
- Failed jobs do not incorrectly report success or consume credits without the agreed policy.
- Provider outages are handled gracefully.
- Operators can identify GPU, queue, provider and storage problems.
- Users can access their generation history and manage their assets.

---

## 5. Proposed service boundaries

These are logical service boundaries, not a requirement to deploy every component as a separate machine or container immediately.

| Service | Responsibility |
|---|---|
| `ucx-ai` | User-facing assistant, intent understanding and responses |
| `trueforge` | Multi-agent orchestration and task execution |
| `ucx-ai-gateway` | Provider discovery, capability matching and routing |
| `ucx-ai-creative` | Creative job lifecycle and API |
| `ucx-ai-worker-3d` | 3D inference and post-processing |
| `ucx-ai-worker-image` | Image inference and post-processing |
| `ucx-ai-worker-video` | Video inference and post-processing |
| `ucx-ai-worker-audio` | Music/audio inference and post-processing |
| `ucx-ai-storage` | Asset metadata and storage integration |

### Suggested technology roles

- **Spring Boot:** Existing UrConnex APIs, authentication, tenant-aware application integration and job APIs.
- **Python:** Model inference workers and ML-specific processing.
- **ComfyUI:** Candidate model execution and workflow engine.
- **Redis-backed queue:** Asynchronous job scheduling, if compatible with the existing infrastructure.
- **PostgreSQL:** Job records, provider metadata, asset metadata and audit history.
- **Object storage:** Large image, video, audio and 3D outputs.
- **WebSockets or SSE:** User-facing job progress.

Audit existing infrastructure before selecting or introducing replacements. Do not add duplicate queues, databases or storage systems without a demonstrated need.

---

## 6. GPU and model resource strategy

The planned RTX 4000 Ada server must be assessed using its actual available VRAM, driver and runtime configuration. Do not assume every candidate model fits.

Use a shared GPU scheduler:

- Monitor available VRAM and GPU utilisation.
- Coordinate model loading and unloading.
- Use the existing GPU lease/resource controls after auditing them.
- Prevent independent agents from loading large models without coordination.
- Prioritise and queue jobs according to explicit policy.
- Enforce per-tenant and per-job resource limits.
- Record peak memory and execution metrics.
- Provide cancellation and cleanup for failed or abandoned jobs.

Use two provider categories:

1. **Local providers:** Open models executed on UrConnex-controlled infrastructure.
2. **External providers:** Hosted models and commercial APIs used when local capacity is unavailable or unsuitable.

Provider fallback must only occur when the alternative supports the requested task, required input and acceptable output format. Do not silently change the user's requested quality or asset type.

---

## 7. UCX-AI capability awareness and truthful responses

UCX-AI must build its advertised capabilities from live provider and service status.

Represent provider states such as:

- Operational.
- Configured but unavailable.
- Waiting for GPU resources.
- Requires external credentials.
- Temporarily degraded.
- Unsupported.

UCX-AI must not claim it can create an asset merely because a model appears in a configuration file.

It must distinguish between:

- Capability supported by a model.
- Provider configured.
- Provider healthy and available.
- Job accepted.
- Job running.
- Job completed successfully.
- Output validated and accessible to the user.

Only advertise a capability as available when the required execution path is operational.

Example target response:

> I can create 3D objects and models from text and images, generate and edit photographs, create videos and animations, and produce songs, vocals, instrumental music and sound effects. I can also combine these capabilities into multimedia projects using the UrConnex creative tools.

The response must be adjusted dynamically to reflect actual availability.

---

## 8. Suggested development order

| Priority | Milestone | Main outcome |
|---:|---|---|
| 1 | Infrastructure and foundations | Reliable provider-to-application execution |
| 2 | Image generation | First complete generation capability |
| 3 | 3D generation | Models usable in 3D Studio |
| 4 | Music and audio | Complete audio generation |
| 5 | Video generation | Video creation and editing integration |
| 6 | Multi-agent workflows | Coordinated creative projects |
| 7 | Workspace integration | Asset movement across UrConnex tools |
| 8 | Production readiness | Secure, reliable, multi-tenant operation |

This is a recommended order, not an instruction to begin all milestones. Each milestone should have an explicit owner-approved scope and acceptance criteria.

---

## 9. First implementation assignment: Codex architecture audit

Use the following assignment before installing models or changing services.

### UCX-AI Multimodal Creative Capability — Architecture and Roadmap Audit

**Objective**

Prepare UCX-AI to become a multimodal creative AI platform capable of generating:

1. 3D objects and models from text and images.
2. Images and photographs from text and image references.
3. Videos and animations from text and images.
4. Songs, vocals, instrumental music and sound effects.

UCX-AI must orchestrate specialist creative agents through TrueForge and expose their capabilities through UrConnex.

**Existing project boundaries**

- UrConnex: Next.js frontend and Spring Boot backend.
- UCX-AI: Shared AI assistant and intelligence layer.
- TrueForge: Multi-agent orchestration and execution harness.
- urGameForge: Separate creative/game development product.

Do not merge UrConnex and urGameForge.

**Phase 1 — Audit existing implementation**

Inspect:

- UCX-AI architecture and capabilities.
- TrueForge agent registration and orchestration.
- Existing Python inference services.
- Existing provider integrations.
- GPU management and lease mechanisms.
- Existing model storage and download mechanisms.
- UrConnex media and creative editor integration.
- Authentication, tenant isolation and credit management.

Identify what already exists and what must be implemented. Do not duplicate existing functionality.

**Phase 2 — Design creative provider architecture**

Design a provider registry supporting:

- 3D generation.
- Image generation.
- Video generation.
- Music generation.
- Audio generation and editing.

Providers must expose capabilities, model requirements, licence information, supported inputs and outputs, resource requirements and availability.

Support local and external providers.

**Phase 3 — Evaluate candidate models**

Evaluate:

- 3D: TRELLIS, TRELLIS.2, Hunyuan3D and TripoSR.
- Images: FLUX and commercially suitable alternatives.
- Video: LTX and Wan model families.
- Music: ACE-Step 1.5 and commercially suitable alternatives.
- Execution: ComfyUI.

For every candidate document repository, exact version, model and code licences, commercial-use restrictions, hardware and VRAM requirements, supported inputs and outputs, inference performance, installation complexity and integration method.

Do not assume that open weights automatically permit commercial use.

**Phase 4 — Design job management**

Design a shared creative job lifecycle:

`QUEUED → VALIDATING → WAITING_FOR_GPU → RUNNING → PROCESSING → COMPLETED / FAILED / CANCELLED`

Include progress reporting, retry policies, cancellation, provider fallback, GPU scheduling, resource limits, tenant quotas, credit consumption, output validation and audit history.

**Phase 5 — UrConnex integration**

Design integration with Media, 3D Models, 3D Studio, AR World, 3D Editor (AR), Video Editor, Sound Editor and Image Editor.

Generated assets must be accessible through the relevant tools without unnecessary manual downloads and uploads.

**Phase 6 — UCX-AI capability awareness**

UCX-AI must dynamically determine which capabilities are available. It must distinguish operational providers, unavailable providers, providers requiring credentials, providers waiting for GPU resources and unsupported requests.

It must never claim to have generated content before the relevant job completes successfully and its output is validated.

**Deliverables**

1. Current architecture assessment.
2. Existing capability inventory.
3. Proposed service architecture.
4. Provider comparison matrix.
5. Model licence and commercial-use assessment.
6. GPU resource requirements.
7. Database and API design.
8. Job lifecycle design.
9. Security and tenant isolation design.
10. Phased implementation roadmap.
11. Dependencies and release blockers.
12. Test and acceptance criteria.

**Restrictions**

This is an architecture and planning checkpoint only.

- Do not install models.
- Do not download model weights.
- Do not modify production.
- Do not change existing GPU lease behaviour.
- Do not rewrite working services.
- Do not start implementation milestones.

Present findings and await explicit approval before proceeding.

---

## 10. Long-term vision

The longer-term objective is for UCX-AI to create complete multimedia projects rather than isolated assets.

For example, a user could request a cinematic advertisement or game concept. UCX-AI would plan the project, TrueForge would coordinate the specialist agents, and UrConnex would provide the creative workspaces to review, edit and export the results.

**UCX-AI becomes the creative intelligence behind UrConnex. TrueForge coordinates the specialist agents that perform the work.**

The provider platform is the strategic foundation: adding a new model should become a controlled provider integration, not a redesign of UCX-AI.
