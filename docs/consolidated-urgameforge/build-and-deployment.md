# urGameForge — Build & Deployment Guide

Verified commands for building, testing, running, and packaging desktop (`Java 21 / Gradle 9.6.1`) and web (`Node / Vite / Babylon.js`) artifacts on Windows (with Linux/macOS equivalents).

---

## 1. Prerequisites

- **JDK 21 LTS** (Gradle toolchain provisions/uses Eclipse Adoptium JDK `21.0.11+10-LTS`; `build.gradle` compiles with `sourceCompatibility = 21`).
- **OpenGL-capable desktop display** for running the editor or game runtime (unit/integration tests run headlessly).
- **Node.js & npm** (verified on Node `v26.12.1`) for `engine-babylon`.
- **Memory discipline (16 GB hosts):** Pass `--max-workers=1` to Gradle (`org.gradle.daemon=false` in `gradle.properties`) and do not run Gradle and Vitest/Playwright concurrently.

---

## 2. Desktop Editor & Game Runtime (`Gradle`)

Run from repository root (`.\gradlew.bat` on Windows PowerShell/cmd, `./gradlew` on bash):

```powershell
# Compile & test targeted modules (fast iteration)
.\gradlew.bat :editor-core:test :editor-desktop:test --continue --max-workers=1 --offline -x generateAssetList --console=plain

# Full 24-module test suite
.\gradlew.bat test --continue --max-workers=1 --offline -x generateAssetList --console=plain

# Build local runnable distributions
.\gradlew.bat :editor-desktop:installDist --offline --max-workers=1 -x generateAssetList
.\gradlew.bat :engine-desktop:installDist --offline --max-workers=1 -x generateAssetList

# Launch desktop editor or game runtime via Gradle
.\gradlew.bat :editor-desktop:run
.\gradlew.bat :engine-desktop:run
.\gradlew.bat :engine-desktop:run --args="--scene samples/hopper-3d.json --smoke-test=240"
```

### Fast Direct Windows Launch (Avoids `.bat` 8,192-Char Classpath Limit)

After `:editor-desktop:installDist`, launch directly via JDK 21 with working directory `assets/`:

```powershell
$java = "<path-to-jdk21>\bin\java.exe"
$cp = "C:\Users\lorean.devries\Documents\playground\gdx-unity\editor-desktop\build\install\urGameForgeEditor\lib\*"
Push-Location assets
& $java --enable-native-access=ALL-UNNAMED -cp $cp io.github.ldev22live.gdxunity.editor.desktop.EditorLauncher --project . --scene samples/landscape-cc0-terrain-3d.json --smoke-test=45
Pop-Location
```

### Desktop Packaging (`TD-033`, `TD-046`, `TD-047`)

```powershell
# Builds standalone OS editor package in editor-desktop/build/package/
.\gradlew.bat :editor-desktop:zipEditorPackage --max-workers=1
```

- **Windows:** Verified packaged editor & exported game launch in `M9.4`.
- **Linux / macOS:** Packaging tasks exist but have not yet been executed on native Linux/macOS hosts (`PROD-001`).

### Performance Baselines (`M9.5`)

```powershell
.\gradlew.bat :engine-desktop:test --tests "*LargeTerrainMapTest" --max-workers=1
.\gradlew.bat :engine-desktop:perfBaseline --max-workers=1
.\gradlew.bat :engine-desktop:perfCompare --max-workers=1
```

See [`specifications/performance-baselines.md`](specifications/performance-baselines.md) for column definitions and regression floors.

---

## 3. Web Studio & Player (`engine-babylon`)

Run from `engine-babylon/`:

```powershell
Set-Location engine-babylon

# Sync bundled samples & start local Vite dev server
npm run dev

# Type-check & build production bundle
npm run typecheck
npm run build

# Unit tests (Vitest) & real Chromium WebGL E2E (Playwright)
node node_modules/vitest/vitest.mjs run --maxWorkers=1
npx playwright test

# Package static web artifacts
npm run package
```

- Static production output deploys to any HTTPS static host (no Java or backend required for offline/standalone play).
- See `engine-babylon/README.md` and `engine-babylon/deploy/INSTALL.md` for web-specific deployment options.

---

## 4. Legacy / Blocked Deployment Paths

- **TeaVM Web Runtime (`engine-web`, `TD-036`):** `:engine-web:gdx_teavm_web_js_release_build` is currently **broken** (incompatible with Java audio/reflection/ImageIO/Jolt additions). Do not use for Alpha deployment pending owner retirement decision (`GATE-001`).
- **Streamed VPS Desktop Editor (`TD-037`):** Prototype scripts exist in `editor-desktop/deploy/stream/` (tested only against a fake `docker` shell harness on Windows; never built or run on Linux/VPS). Deferred to `A17` and requires explicit owner/security approval.
- **UrConnex Integration (`A16`):** Any future deployment into UrConnex routes (`/games/engine/`) is gated on external UrConnex API contracts and explicit deployment authorization.
