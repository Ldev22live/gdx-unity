# urGameForge — Core Architectural Pseudocode

Concise reference pseudocode summarizing the binding runtime, editor, contract, and rendering algorithms across `engine-*`, `editor-*`, and `engine-babylon`.

---

## 1. Play Mode Isolation & Runtime Step (`TD-015`, `TD-088`, `TD-109`)

```text
function enterPlayMode(editorState):
    authoredSnapshot = SceneSerializer.toJson(editorState.activeScene)
    runtimeScene = SceneSerializer.fromJson(authoredSnapshot)
    for ext in playExtensions:
        errors = ext.onPlay(runtimeScene)   // graphs, animations, audio, profiles, scenario
        if errors not empty:
            abortPlay(errors); return false
    editorState.setActiveScene(runtimeScene)
    // authored scene & CommandHistory remain untouched

function stepPlayFrame(runtimeScene, dt):
    clampedDt = clamp(dt, 0, MAX_DELTA)
    if PhysicsSystem2D.active: physics2D.step(clampedDt)
    if PhysicsSystem3D.isUsedBy(runtimeScene): physics3D.step(clampedDt)
    ScenarioRuntime.step(runtimeScene, clampedDt)   // deterministic, non-chaining rules
    runtimeScene.updateScriptsAndGraphs(clampedDt)

function stopPlayMode(editorState):
    disposeRuntimeSystems()
    editorState.setActiveScene(authoredScene)       // restores pre-Play authored scene exactly
```

---

## 2. Transform Hierarchy Dirty-Flag Propagation (`TD-009`)

```text
function setParent(transform, newParent):
    if newParent == transform or isDescendant(newParent, transform):
        throw IllegalArgumentException("Cycle detected in transform hierarchy")
    detachFromCurrentParent(transform)
    attachTo(newParent, transform)
    markDirtyRecursive(transform)

function getWorldMatrix(transform):
    if transform.dirty:
        local = composeTRS(position, rotation, scale)
        transform.worldMatrix = (parent == null) ? local : parent.getWorldMatrix() * local
        transform.dirty = false
    return transform.worldMatrix
```

---

## 3. Gizmo Drag & Single-Command Undo Aggregation (`TD-016`, `TD-018`)

```text
function onPointerDown(x, y):
    hit = TransformGizmoMath.hitTest(ray(x, y), selectedTransform, cameraScale)
    if hit != NONE:
        dragSnapshot = TransformSnapshot.capture(selectedTransform)
        activeAxis = hit
        return true   // gizmo consumes input before entity picking
    return entityPicking(x, y)

function onPointerDrag(x, y):
    applyDeltaRelativeTo(dragSnapshot, activeAxis, ray(x, y))

function onPointerUp():
    if selectedTransform != dragSnapshot:
        editorState.executeCommand(new ChangeTransformCommand(entityId, dragSnapshot, current))
    activeAxis = NONE
```

---

## 4. Shared Project Contract & Capability Negotiation (`TD-106`)

```text
function openProject(manifest, clientCapabilities):
    missingRequired = manifest.capabilities.required - clientCapabilities
    missingOptional = manifest.capabilities.optional - clientCapabilities
    if missingRequired not empty:
        return OpenResult.READ_ONLY(missingRequired)
    if missingOptional not empty:
        return OpenResult.EDITABLE_WITH_NOTICE(missingOptional)
    return OpenResult.EDITABLE()

function saveScene(scene, originalRawJson):
    // Never drop unknown components (PreservedComponent), unknown fields (PreservedFields),
    // or unknown top-level keys written by another client (Desktop <-> Web).
    merged = serializeKnownComponents(scene) + preservedComponents + preservedTopLevelKeys
    return SceneTextFormat.formatDeterministically(merged)
```

---

## 5. Planned PBR Terrain Splatting & Shoreline Water (`TD-113`, `V03`–`V05`)

```text
// V03 — World-Space Tiled PBR Terrain Shader (desktop GLSL & Babylon material)
fragment_terrain(worldPos, worldNormal, splatWeights0..5):
    uv = worldPos.xz * TILE_SCALE
    albedo = vec3(0); normal = vec3(0,1,0); roughness = 0.0
    for i in 0..5:
        if splatWeights[i] > EPS:
            albedo    += splatWeights[i] * sampleAlbedo(i, uv)
            normal    += splatWeights[i] * sampleNormal(i, uv)
            roughness += splatWeights[i] * sampleRoughness(i, uv)
    slopeFactor = smoothstep(ROCK_SLOPE_START, ROCK_SLOPE_END, 1.0 - worldNormal.y)
    albedo = mix(albedo, sampleAlbedo(ROCK, uv), slopeFactor)
    return pbrLighting(albedo, normalize(normal), roughness, sunLight, skyIBL, shadowFactor, fog)

// V05 — Depth-Tinted Shoreline Water (visual-only in Alpha)
fragment_water(worldPos, terrainDepth, time):
    rippleNormal = blendScrollingNormals(worldPos.xz, time)
    depthT = clamp(terrainDepth / MAX_WATER_DEPTH, 0.0, 1.0)
    waterColor = mix(SHALLOW_TINT, DEEP_TINT, depthT)
    foam = smoothstep(FOAM_WIDTH, 0.0, terrainDepth) * foamNoise(worldPos.xz, time)
    alpha = mix(SHORE_ALPHA, DEEP_ALPHA, depthT)
    return vec4(mix(lit(waterColor, rippleNormal), FOAM_COLOR, foam), alpha)
```
