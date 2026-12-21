# urGameForge installers (TD-123)

The editor ships as an installer with its own Java runtime, so end users install nothing else. Each installer must be built
on the operating system it is for (jpackage cannot cross-build). All commands run from the repository root.

| Platform | File | Built with | Installs to |
|---|---|---|---|
| Windows 10/11 x64 | `urGameForgeEditor-1.0.0.msi` | `gradlew.bat :editor-desktop:installerEditor` on Windows | `%LOCALAPPDATA%\urGameForgeEditor` (per user, no admin), Start menu folder **urGameForge** and a desktop shortcut |
| Debian, Ubuntu, Linux Mint, Pop!_OS, Raspberry Pi OS 64-bit… (x64 or arm64) | `urgameforge_1.0.0-1_amd64.deb` / `_arm64.deb` | `tools/installers/build-deb-wsl.ps1` from Windows, or `./gradlew :editor-desktop:installerEditor` on Debian/Ubuntu | `/opt/urgameforge`, with a menu entry under Development and Games |
| Any of the above, no installer | `urGameForgeEditor-1.0.0-<os>-<arch>.zip` | `:editor-desktop:zipEditorPackage` | wherever it is unzipped |

Both installers also contain the game launcher (`urGameForgeGame`) that **File > Export Game** copies. The editor's first
start copies the bundled sample project into the user's own projects folder, so the read-only install folder is never written.

## Windows `.msi`

1. Install the WiX Toolset, which jpackage uses to make the `.msi`:
   - **WiX 3.14** (works with every JDK from 21): download it from <https://github.com/wixtoolset/wix3/releases> and add its
     `bin` folder to `PATH`, or pass `-PwixHome="C:\Program Files (x86)\WiX Toolset v3.14\bin"`.
   - or, when Gradle runs on **JDK 24 or later**, WiX 4 or later:
     `dotnet tool install --global wix` then
     `wix extension add --global WixToolset.Util.wixext WixToolset.UI.wixext`.
2. `gradlew.bat :editor-desktop:installerEditor`
3. The installer is `editor-desktop\build\package\installer\urGameForgeEditor-1.0.0.msi`. Installing a newer version
   upgrades the old one (same upgrade code); uninstall it from **Settings > Apps**.

Without a code-signing certificate Windows SmartScreen warns "Windows protected your PC" on first run (**More info > Run
anyway**). With a certificate: `-PsignCertificate=<file.pfx>` and the password in `URGAMEFORGE_SIGN_PASSWORD`; the
launchers inside are signed before the `.msi` is built.

## Debian-based Linux `.deb`

### From Windows, with WSL

1. Once: `wsl --install -d Debian` (or `Ubuntu-24.04`), open it and create the user, then inside it:
   `sudo apt update && sudo apt install -y openjdk-21-jdk fakeroot dpkg-dev binutils rsync`
   (Debian 12 has no `openjdk-21-jdk`: use Ubuntu 24.04, Debian 13, or install a JDK 21 such as Temurin.)
2. `powershell -ExecutionPolicy Bypass -File tools\installers\build-deb-wsl.ps1` (add `-Distro Debian` to choose one).
   It copies the repository into `~/urgameforge-build` inside WSL, builds there and copies the `.deb` back to
   `editor-desktop\build\package\installer\`.

### On a Debian or Ubuntu machine

Install the same packages as in step 1, then `./gradlew :editor-desktop:installerEditor`. On an ARM machine
(Raspberry Pi 4/5 with a 64-bit OS) this makes the `arm64` package.

### Installing it

`sudo apt install ./urgameforge_1.0.0-1_amd64.deb` (apt also installs the OpenGL, X11 and sound libraries it lists);
remove it with `sudo apt remove urgameforge`. The editor needs OpenGL 3.2 or later; on a Raspberry Pi use the default
(KMS) graphics driver.

## Android

Android is not an installer of the editor: the editor cannot run on Android (it compiles Java and Kotlin scripts with the
JDK compiler and uses desktop windows and file dialogs). The plan is an Android **player for exported games**: see
`TD-123` in `docs/consolidated-urgameforge/technical-decisions.md`.
