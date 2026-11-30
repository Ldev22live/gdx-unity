# urGameForge

An offline-capable, Java-first 2D/2.5D/3D game engine and world-first creative studio built on [libGDX](https://libgdx.com/) paired with a Babylon.js web creator and player (`engine-babylon`), inspired by modular Unreal Engine workflows (`TD-020`, original implementation, not affiliated with Epic Games).

- **Engineering rules for contributors and AI agents:** [`AGENTS.md`](AGENTS.md)
- **Authoritative documentation hub:** [`docs/consolidated-urgameforge/README.md`](docs/consolidated-urgameforge/README.md)
- **Current project status:** [`docs/consolidated-urgameforge/project-status.md`](docs/consolidated-urgameforge/project-status.md)
- **Active operational TODO list:** [`docs/consolidated-urgameforge/todo-list.md`](docs/consolidated-urgameforge/todo-list.md)
- **Unified milestone roadmap:** [`docs/consolidated-urgameforge/milestone-roadmap.md`](docs/consolidated-urgameforge/milestone-roadmap.md)
- **Feature matrix:** [`docs/consolidated-urgameforge/feature-matrix.md`](docs/consolidated-urgameforge/feature-matrix.md)

## Requirements

- JDK 21
- Windows, macOS or Linux desktop with OpenGL support (to run the editor/runtime; tests are headless)

## Modules

| Module | Purpose |
|---|---|
| `engine-core` | Lifecycle, timing, resource ownership, asset references |
| `engine-scene` | Entities, components, transforms, scenes, serialization, 2D physics, scripting components |
| `engine-render` | 2D/3D cameras and scene renderers |
| `engine-desktop` | Desktop runtime launcher |
| `editor-core` | Headless editor logic: state, undo/redo, gizmos, picking, play mode, script compiler, AI agent tools |
| `editor-desktop` | Desktop editor UI |

The `core/` and `lwjgl3/` directories are leftovers from the original gdx-liftoff template and are not part of
the build (`settings.gradle`).

## Common commands

Use `gradlew.bat` on Windows (cmd/PowerShell) or `./gradlew` elsewhere.

```bash
./gradlew test --continue          # run all tests
./gradlew :editor-core:test        # run one module's tests
./gradlew :editor-desktop:run      # launch the editor
./gradlew :engine-desktop:run      # launch the runtime
```

The build is configured with `org.gradle.logging.level=quiet`, so a passing run prints very little. Check the
exit code and the reports in `<module>/build/reports/tests/test/index.html`.
