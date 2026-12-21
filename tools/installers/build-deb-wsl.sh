#!/usr/bin/env bash
# Builds the urGameForge Debian package (.deb) inside WSL or any Debian/Ubuntu machine (TD-123).
#
# Usage:  bash tools/installers/build-deb-wsl.sh <repository folder>
#
# jpackage cannot build a .deb on Windows, and building inside /mnt/c is slow and would mix Linux and Windows output in the
# same build folders. So the repository is copied to ~/urgameforge-build (only changed files after the first time), built
# there with the Linux JDK, and the .deb is copied back to <repository>/editor-desktop/build/package/installer/.
# The package is for this machine's CPU: amd64 on a normal PC, arm64 on an ARM machine.
set -euo pipefail

REPO="${1:?give the repository folder, e.g. /mnt/c/Users/me/gdx-unity}"
WORK="${URGAMEFORGE_DEB_WORKDIR:-$HOME/urgameforge-build}"
OUT="$REPO/editor-desktop/build/package/installer"

missing=()
command -v jpackage >/dev/null 2>&1 || missing+=("openjdk-21-jdk (or any JDK 21 or later with jpackage)")
command -v fakeroot >/dev/null 2>&1 || missing+=("fakeroot")
command -v dpkg-deb >/dev/null 2>&1 || missing+=("dpkg-dev")
command -v objcopy >/dev/null 2>&1 || missing+=("binutils")
command -v rsync >/dev/null 2>&1 || missing+=("rsync")
if [ ${#missing[@]} -gt 0 ]; then
  echo "Missing: ${missing[*]}" >&2
  echo "Install them with:  sudo apt update && sudo apt install -y openjdk-21-jdk fakeroot dpkg-dev binutils rsync" >&2
  exit 1
fi
# Gradle and jpackage use the JDK that holds the jpackage on PATH
JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v jpackage)")")")"
export JAVA_HOME

echo "Copying $REPO to $WORK"
mkdir -p "$WORK"
rsync -a --delete \
  --exclude '.git/' --exclude '.gradle/' --exclude 'build/' --exclude 'node_modules/' --exclude 'dist/' \
  --exclude 'test-results/' --exclude '.idea/' \
  "$REPO/" "$WORK/"
# A Windows checkout may have CRLF line endings, which bash cannot run
sed -i 's/\r$//' "$WORK/gradlew"
chmod +x "$WORK/gradlew"

echo "Building the .deb with $JAVA_HOME"
(cd "$WORK" && ./gradlew --no-daemon :editor-desktop:installerEditor "${@:2}")

mkdir -p "$OUT"
cp -v "$WORK"/editor-desktop/build/package/installer/*.deb "$OUT/"
echo "Done. Install it on a Debian-based system with:  sudo apt install ./$(basename "$(ls "$OUT"/*.deb | tail -1)")"
