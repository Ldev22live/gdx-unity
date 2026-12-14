"""Writes fixtures/contract-v1/valley-journey-project: the starting project of the Reference Valley journey (urGameForge Alpha A15).

Run from the repository root:  python tools/make_valley_journey_fixture.py

The shipped Reference Valley (assets/samples/reference-valley-64-3d.json) as a legacy project (format 1 marker, no manifest yet: the
desktop's first save makes one, step vj1), with everything the journey edits and plays:
- terrains/ReferenceValley64.terrain: the valley ground (the web sculpts it, step vj2);
- the Kenney CC0 models the valley places (cottage walls, roof, stairs, fences, trees, bridge, flowers, lilies), at the same paths as in
  assets/, with the textures they load (the desktop edits a cottage wall's geometry, step vj3);
- scenes/reference-valley.json: the valley scene with its players, rules, spawn point and overlook trigger (the web places an owned
  object and changes a rule, step vj2; the web plays it, step vj4).
The 21 Poly Haven decorations (about 44 MB of models and 1k textures) are left out, so the four committed steps stay small; nothing
else references them. The output is byte-for-byte reproducible from the sample.
"""
import json
import shutil
import struct
from pathlib import Path

ASSETS = Path("assets")
SAMPLE = ASSETS / "samples" / "reference-valley-64-3d.json"
TERRAIN = "terrains/ReferenceValley64.terrain"
PROJECT = Path("fixtures/contract-v1/valley-journey-project")
SCENE = "scenes/reference-valley.json"
LEFT_OUT = "/polyhaven/"


def model_of(entity):
    for component in entity["components"]:
        if component["type"] == "ModelComponent":
            return component["data"]["model"]
    return None


def external_images(glb):
    """The image URIs a binary glTF loads from beside it (Kenney's colormap), not the embedded ones."""
    data = glb.read_bytes()
    length = struct.unpack_from("<I", data, 12)[0]
    document = json.loads(data[20:20 + length])
    return [image["uri"] for image in document.get("images", []) if "uri" in image and not image["uri"].startswith("data:")]


def copy(relative):
    target = PROJECT / relative
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copyfile(ASSETS / relative, target)


def main():
    scene = json.loads(SAMPLE.read_text(encoding="utf-8"))
    left_out = {e["id"] for e in scene["entities"] if (model_of(e) or "").find(LEFT_OUT) >= 0}
    assert not any(e.get("parentId") in left_out for e in scene["entities"]), "a left-out decoration has children"
    assert not any(i in json.dumps(scene.get("scenario", {})) for i in left_out), "the scenario names a left-out decoration"
    scene["entities"] = [e for e in scene["entities"] if e["id"] not in left_out]

    if PROJECT.exists():
        shutil.rmtree(PROJECT)
    (PROJECT / "scenes").mkdir(parents=True)
    (PROJECT / SCENE).write_text(json.dumps(scene, indent=2) + "\n", encoding="utf-8", newline="\n")
    copy(TERRAIN)
    for model in sorted({m for m in map(model_of, scene["entities"]) if m}):
        copy(model)
        for image in external_images(ASSETS / model):
            copy(str(Path(model).parent / image).replace("\\", "/"))
    (PROJECT / "gdxunity.project").write_text(f"name=Reference Valley Journey\nstartScene={SCENE}\n", encoding="utf-8", newline="\n")
    print(f"{PROJECT}: {len(scene['entities'])} entities ({len(left_out)} Poly Haven decorations left out)")


if __name__ == "__main__":
    main()
