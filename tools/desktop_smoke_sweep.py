"""Desktop smoke sweep (A09): draws every shipped sample in the real game runtime and in the editor's Play mode.

For each scene in assets/samples/*.json (or --scenes) this launches, on the GPU of the machine it runs on:
  * the game runtime (DesktopLauncher) with --smoke-test=<frames>, and
  * the editor (EditorLauncher) with --scene <file> --play --smoke-test=<frames>,
each with GDXUNITY_SCREENSHOT, and records the exit code (both launchers exit 1 on a failure or, for the editor, on an error in
its Output Log), the wall time, the error lines and whether the last frame is blank or nearly one colour. The editor always runs
with a scratch APPDATA, so the user's saved layouts are neither read nor written.

Needs the installed distributions first:
    ./gradlew :editor-desktop:installDist :engine-desktop:installDist :engine-desktop:gameScriptsClasses
Run from the repository root:
    python tools/desktop_smoke_sweep.py --java <JDK 21>/bin/java --out <folder>
Writes <out>/results.tsv and <out>/<runtime|editor>/<scene>.png and .log. Exit code 0 when every run passed.
"""
import argparse
import os
import re
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
RUNTIME_LIB = ROOT / "engine-desktop" / "build" / "install" / "urGameForge" / "lib"
EDITOR_LIB = ROOT / "editor-desktop" / "build" / "install" / "urGameForgeEditor" / "lib"
GAME_SCRIPTS = ROOT / "engine-desktop" / "build" / "classes" / "java" / "gameScripts"
RUNTIME_MAIN = "io.github.ldev22live.gdxunity.engine.desktop.DesktopLauncher"
EDITOR_MAIN = "io.github.ldev22live.gdxunity.editor.desktop.EditorLauncher"
# A frame whose pixels hardly vary is reported as blank: the largest channel standard deviation below this value (0-255 scale)
BLANK_STDDEV = 4.0
# One launch may not take longer than this; a hung window counts as a failure
TIMEOUT_SECONDS = 300
ERROR_MARKERS = ("Exception", "ERROR", "error(s)", "Smoke test:")
# The launchers' own success summary ("0 runtime error(s)", "0 error(s) in the Output Log") is not an error
NO_ERRORS = re.compile(r"(?<![0-9])0 (runtime )?error\(s\)")


def frame_stddev(png: Path):
    """Largest per-channel standard deviation of the image, or None when Pillow is missing or the file is absent."""
    try:
        from PIL import Image, ImageStat
    except ImportError:
        return None
    if not png.is_file():
        return None
    with Image.open(png) as image:
        return max(ImageStat.Stat(image.convert("RGB")).stddev)


def run(kind: str, java: str, scene: str, frames: int, out: Path, clean_appdata: Path):
    folder = out / kind
    folder.mkdir(parents=True, exist_ok=True)
    stem = Path(scene).stem
    png = folder / f"{stem}.png"
    log = folder / f"{stem}.log"
    env = dict(os.environ, GDXUNITY_SCREENSHOT=str(png))
    common = [java, "--enable-native-access=ALL-UNNAMED"]
    if kind == "runtime":
        command = common + [f"-Dgdxunity.scripts={GAME_SCRIPTS}", "-cp", str(RUNTIME_LIB / "*"), RUNTIME_MAIN,
                            "--scene", scene, f"--smoke-test={frames}"]
    else:
        env["APPDATA"] = str(clean_appdata)
        env["GDXUNITY_EDITOR_WINDOW"] = "1280x720"
        env["GDXUNITY_EDITOR_ASSISTANT"] = "0"
        command = common + ["-cp", str(EDITOR_LIB / "*"), EDITOR_MAIN,
                            "--scene", scene, "--play", f"--smoke-test={frames}"]
    if png.exists():
        png.unlink()
    started = time.monotonic()
    try:
        completed = subprocess.run(command, cwd=ASSETS, env=env, capture_output=True, text=True,
                                   encoding="utf-8", errors="replace", timeout=TIMEOUT_SECONDS)
        code, output = completed.returncode, completed.stdout + completed.stderr
    except subprocess.TimeoutExpired as expired:
        code, output = "timeout", (expired.stdout or "") + (expired.stderr or "")
    seconds = time.monotonic() - started
    log.write_text(output, encoding="utf-8")
    errors = [line.strip() for line in output.splitlines()
              if any(marker in line for marker in ERROR_MARKERS) and not NO_ERRORS.search(line)]
    stddev = frame_stddev(png)
    blank = stddev is not None and stddev < BLANK_STDDEV
    passed = code == 0 and png.is_file() and not blank
    return {"kind": kind, "scene": scene, "exit": code, "seconds": f"{seconds:.1f}", "screenshot": png.is_file(),
            "stddev": "" if stddev is None else f"{stddev:.1f}", "blank": blank, "passed": passed,
            "first_error": errors[0][:200] if errors else ""}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--java", required=True, help="java executable of a JDK 21")
    parser.add_argument("--out", required=True, help="folder for results.tsv, screenshots and logs")
    parser.add_argument("--frames", type=int, default=120, help="frames per launch (default 120)")
    parser.add_argument("--kinds", default="runtime,editor", help="runtime, editor or both (default)")
    parser.add_argument("--scenes", nargs="*", help="scene paths relative to assets/ (default: every samples/*.json)")
    args = parser.parse_args()
    for required in (RUNTIME_LIB, EDITOR_LIB, GAME_SCRIPTS):
        if not required.is_dir():
            print(f"missing {required}: build the installed distributions first (see the module docstring)", file=sys.stderr)
            return 2
    scenes = args.scenes or sorted(f"samples/{p.name}" for p in (ASSETS / "samples").glob("*.json"))
    out = Path(args.out).resolve()
    clean_appdata = out / "appdata"
    clean_appdata.mkdir(parents=True, exist_ok=True)
    columns = ["kind", "scene", "exit", "seconds", "screenshot", "stddev", "blank", "passed", "first_error"]
    failures = 0
    with open(out / "results.tsv", "w", encoding="utf-8") as table:
        table.write("\t".join(columns) + "\n")
        for scene in scenes:
            for kind in args.kinds.split(","):
                result = run(kind.strip(), args.java, scene, args.frames, out, clean_appdata)
                failures += 0 if result["passed"] else 1
                table.write("\t".join(str(result[c]) for c in columns) + "\n")
                table.flush()
                print(("PASS " if result["passed"] else "FAIL ") + f"{kind:7} {scene} exit={result['exit']} "
                      f"{result['seconds']}s stddev={result['stddev']} {result['first_error']}", flush=True)
    print(f"{failures} failed run(s)")
    return 0 if failures == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
