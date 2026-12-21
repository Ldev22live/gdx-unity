"""Renders a thumbnail for every prefab of the World strip's Objects and Buildings (roadmap M2b.3): assets/prefabs/level/<Name>.png
and assets/prefabs/buildings/<Name>.png, beside each prefab, which is where the palette looks for them.

Run from the repository root:  python tools/make_palette_thumbnails.py [name ...] [--installed] [--fit-drawn] [--missing]
(--installed uses the runtime of ./gradlew :engine-desktop:installDist, much faster than one Gradle run per prefab; --fit-drawn crops
to what was drawn, for characters whose bind pose is wider than their idle pose; --missing renders only prefabs with no thumbnail.)

Each prefab is staged alone in a scene (a sun, a sky light and a camera framed on its size, looking down from the front right), the
game runtime draws it once (--smoke-test with GDXUNITY_SCREENSHOT), and the centre of the picture is cut to a square and scaled to
THUMBNAIL pixels. The scenes are written to a temporary folder, never into assets/. Every prefab gets its thumbnail the same way, so
the shape-built originals and the CC0 starter pack look alike in the palette. Run it again after changing a prefab.

Then run  python tools/record_original_assets.py  so the pictures' licence record (licenses/originals.json, TD-099) has
their new checksums; ShippedSpritesProvenanceTest fails until it does.
"""
import json
import math
import os
import struct
import subprocess
import sys
import tempfile
import uuid
from pathlib import Path

from PIL import Image, ImageChops

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
FOLDERS = ("prefabs/level", "prefabs/buildings", "prefabs/characters")
THUMBNAIL = 128
# The camera looks down at the prefab from this pitch, from the front right at this yaw (degrees)
PITCH = -24.0
YAW = 32.0
FIELD_OF_VIEW = 40.0
# How much of the view's height the prefab's bounding sphere fills (smaller leaves more margin)
FILL = 1.1
FRAMES = 40
# --installed: the runtime that ./gradlew :engine-desktop:installDist puts here, with the precompiled game scripts
LIBRARIES = ROOT / "engine-desktop" / "build" / "install" / "urGameForge" / "lib"
SCRIPTS = ROOT / "engine-desktop" / "build" / "classes" / "java" / "gameScripts"
MAIN_CLASS = "io.github.ldev22live.gdxunity.engine.desktop.DesktopLauncher"
# --fit-drawn: how far a pixel's colour must be from the background to count as drawn, and the margin around what was drawn
DRAWN_THRESHOLD = 12
DRAWN_MARGIN = 1.15


IDENTITY = [[1.0 if r == c else 0.0 for c in range(4)] for r in range(4)]


def matmul(a, b):
    return [[sum(a[r][k] * b[k][c] for k in range(4)) for c in range(4)] for r in range(4)]


def node_matrix(node):
    """A glTF node's local matrix: its matrix, or translation x rotation x scale."""
    if "matrix" in node:
        m = node["matrix"]  # column-major
        return [[m[c * 4 + r] for c in range(4)] for r in range(4)]
    tx, ty, tz = node.get("translation", [0, 0, 0])
    x, y, z, w = node.get("rotation", [0, 0, 0, 1])
    sx, sy, sz = node.get("scale", [1, 1, 1])
    rotation = [[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]]
    scale = (sx, sy, sz)
    return [[rotation[r][c] * scale[c] for c in range(3)] + [(tx, ty, tz)[r]] for r in range(3)] + [[0.0, 0.0, 0.0, 1.0]]


COMPONENT_FORMATS = {5120: "b", 5121: "B", 5122: "h", 5123: "H", 5125: "I", 5126: "f"}
COMPONENT_COUNTS = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}
NORMALISED_MAX = {5121: 255.0, 5123: 65535.0}


def read_gltf(path):
    """The JSON of a .glb or .gltf and its buffers' bytes (a .gltf's buffers are files beside it; a missing one is an empty buffer)."""
    if path.suffix.lower() == ".gltf":
        doc = json.loads(path.read_text(encoding="utf-8"))
        buffers = []
        for buffer in doc.get("buffers", []):
            file = path.parent / buffer.get("uri", "")
            buffers.append(file.read_bytes() if buffer.get("uri") and file.is_file() else b"")
        return doc, buffers
    data = path.read_bytes()
    length = struct.unpack_from("<I", data, 12)[0]
    doc = json.loads(data[20:20 + length].decode("utf-8"))
    binary = data[20 + length + 8:] if len(data) > 20 + length else b""
    return doc, [binary]


def read_accessor(doc, buffers, index):
    """An accessor's elements as tuples of floats (normalised integers scaled to 0..1)."""
    accessor = doc["accessors"][index]
    view = doc["bufferViews"][accessor["bufferView"]]
    fmt = COMPONENT_FORMATS[accessor["componentType"]]
    count = COMPONENT_COUNTS[accessor["type"]]
    size = struct.calcsize("<" + fmt)
    stride = view.get("byteStride") or size * count
    start = view.get("byteOffset", 0) + accessor.get("byteOffset", 0)
    data = buffers[view["buffer"]]
    scale = NORMALISED_MAX.get(accessor["componentType"]) if accessor.get("normalized") else None
    elements = []
    for i in range(accessor["count"]):
        values = struct.unpack_from(f"<{count}{fmt}", data, start + i * stride)
        elements.append(tuple(v / scale for v in values) if scale else values)
    return elements


def skinned_bounds(doc, buffers, node, worlds, lo, hi):
    """Widens lo/hi by a skinned mesh in its bind pose: each vertex placed by its joints' world matrices times their inverse bind
    matrices, weighted, as the renderer places it (glTF 2.0 skinning). The node's own transform does not apply to a skinned mesh."""
    skin = doc["skins"][node["skin"]]
    inverse = read_accessor(doc, buffers, skin["inverseBindMatrices"])
    placed = []
    for joint, values in zip(skin["joints"], inverse):
        bind = [[values[c * 4 + r] for c in range(4)] for r in range(4)]
        placed.append(matmul(worlds[joint], bind))
    for primitive in doc["meshes"][node["mesh"]]["primitives"]:
        attributes = primitive["attributes"]
        positions = read_accessor(doc, buffers, attributes["POSITION"])
        joints = read_accessor(doc, buffers, attributes["JOINTS_0"])
        weights = read_accessor(doc, buffers, attributes["WEIGHTS_0"])
        for position, joint_set, weight_set in zip(positions, joints, weights):
            point = [0.0, 0.0, 0.0]
            for joint, weight in zip(joint_set, weight_set):
                if weight:
                    m = placed[int(joint)]
                    for r in range(3):
                        point[r] += weight * (m[r][0] * position[0] + m[r][1] * position[1] + m[r][2] * position[2] + m[r][3])
            for i in range(3):
                lo[i] = min(lo[i], point[i])
                hi[i] = max(hi[i], point[i])


def glb_bounds(path):
    """Model-space bounds of a .glb, or of a .gltf (its JSON read directly; the accessors' min and max are in the JSON). A skinned mesh
    is measured vertex by vertex in its bind pose (skinned_bounds), since only its joints say where it is and how large."""
    if path.suffix.lower() == ".gltf":
        doc = json.loads(path.read_text(encoding="utf-8"))
    else:
        data = path.read_bytes()
        length = struct.unpack_from("<I", data, 12)[0]
        doc = json.loads(data[20:20 + length].decode("utf-8"))
    lo = [math.inf] * 3
    hi = [-math.inf] * 3
    if doc.get("skins"):
        doc, buffers = read_gltf(path)
        parents = {child: i for i, n in enumerate(doc["nodes"]) for child in n.get("children", [])}
        worlds = {}

        def world_of(i):
            if i not in worlds:
                local = node_matrix(doc["nodes"][i])
                worlds[i] = matmul(world_of(parents[i]), local) if i in parents else local
            return worlds[i]

        for i in range(len(doc["nodes"])):
            world_of(i)
        for node in doc["nodes"]:
            if "skin" in node and "mesh" in node:
                skinned_bounds(doc, buffers, node, worlds, lo, hi)

    def visit(index, parent):
        node = doc["nodes"][index]
        world = matmul(parent, node_matrix(node))
        if "mesh" in node and "skin" not in node:
            for primitive in doc["meshes"][node["mesh"]]["primitives"]:
                accessor = doc["accessors"][primitive["attributes"]["POSITION"]]
                # Every corner of the mesh's box, moved by the node's whole transform (turns included)
                for corner in range(8):
                    local = [accessor["max"][i] if corner >> i & 1 else accessor["min"][i] for i in range(3)]
                    point = [sum(world[r][c] * local[c] for c in range(3)) + world[r][3] for r in range(3)]
                    for i in range(3):
                        lo[i] = min(lo[i], point[i])
                        hi[i] = max(hi[i], point[i])
        for child in node.get("children", []):
            visit(child, world)

    for node in doc["scenes"][doc.get("scene", 0)]["nodes"]:
        visit(node, IDENTITY)
    if lo[0] == math.inf:
        raise SystemExit("No mesh positions in " + str(path))
    return lo, hi


def prefab_bounds(prefab):
    """World-unit bounds of a prefab whose parts are the root's children (as every palette prefab is), ignoring turns."""
    lo = [math.inf] * 3
    hi = [-math.inf] * 3
    for entity in prefab["entities"]:
        t = entity["transform"]
        p = [t["position"][k] for k in "xyz"]
        s = [t["scale"][k] for k in "xyz"]
        for component in entity["components"]:
            data = component.get("data", {})
            if component["type"] == "MeshPrimitiveComponent":
                half = [data["sizeX"] / 2 * s[0], data["sizeY"] / 2 * s[1], data["sizeZ"] / 2 * s[2]]
                box = ([p[i] - half[i] for i in range(3)], [p[i] + half[i] for i in range(3)])
            elif component["type"] == "ModelComponent":
                mlo, mhi = glb_bounds(ASSETS / data["model"])
                k = data.get("importScale", 100.0)
                # a model turned a quarter round swaps x and z, so allow for the larger of the two
                r = max(abs(mlo[0]), abs(mhi[0]), abs(mlo[2]), abs(mhi[2])) * k * s[0]
                box = ([p[0] - r, p[1] + mlo[1] * k * s[1], p[2] - r], [p[0] + r, p[1] + mhi[1] * k * s[1], p[2] + r])
            else:
                continue
            for i in range(3):
                lo[i] = min(lo[i], box[0][i])
                hi[i] = max(hi[i], box[1][i])
    if lo[0] == math.inf:
        raise SystemExit("Nothing to draw in " + prefab["name"])
    return lo, hi


def quaternion(yaw, pitch):
    """Yaw about y, then pitch about the camera's own x (the camera looks down -z)."""
    cy, sy = math.cos(math.radians(yaw) / 2), math.sin(math.radians(yaw) / 2)
    cp, sp = math.cos(math.radians(pitch) / 2), math.sin(math.radians(pitch) / 2)
    return {"x": cy * sp, "y": sy * cp, "z": -sy * sp, "w": cy * cp}


def entity(name, position, rotation, components):
    return {"id": str(uuid.uuid5(uuid.NAMESPACE_URL, "forgeroom/thumbnail/" + name)), "name": name, "active": True, "parentId": None,
            "transform": {"position": dict(zip("xyz", position)), "rotation": rotation, "scale": {"x": 1.0, "y": 1.0, "z": 1.0}},
            "components": components}


def stage(prefab):
    lo, hi = prefab_bounds(prefab)
    centre = [(lo[i] + hi[i]) / 2 for i in range(3)]
    radius = math.dist(lo, hi) / 2
    distance = radius / FILL / math.sin(math.radians(FIELD_OF_VIEW) / 2)
    yaw, pitch = math.radians(YAW), math.radians(PITCH)
    back = [math.sin(yaw) * math.cos(pitch), -math.sin(pitch), math.cos(yaw) * math.cos(pitch)]
    camera = [centre[i] + back[i] * distance for i in range(3)]
    entities = [
        entity("Sun", [0.0, 800.0, 400.0], {"x": 0.0, "y": 0.0, "z": 0.0, "w": 1.0}, [{"type": "DirectionalLightComponent", "enabled": True,
            "data": {"directionX": -0.4, "directionY": -1.0, "directionZ": -0.6, "colorR": 1.0, "colorG": 0.96, "colorB": 0.88,
                     "colorA": 1.0, "intensity": 1.0, "castShadows": False}}]),
        entity("Sky Light", [0.0, 0.0, 0.0], {"x": 0.0, "y": 0.0, "z": 0.0, "w": 1.0}, [
            {"type": "SkyLightComponent", "enabled": True, "data": {"skyR": 0.6, "skyG": 0.72, "skyB": 0.9, "groundR": 0.32,
                                                                      "groundG": 0.29, "groundB": 0.26, "intensity": 0.6}},
            {"type": "ToneMappingComponent", "enabled": True, "data": {"exposure": 1.0, "operator": "ACES_FILMIC"}}]),
        entity("Camera", camera, quaternion(YAW, PITCH), [{"type": "CameraComponent", "enabled": True, "data": {
            "projection": "PERSPECTIVE", "orthographicHeight": 480.0, "fieldOfView": FIELD_OF_VIEW, "nearPlane": 1.0,
            "farPlane": 50000.0}}]),
    ]
    staged = [json.loads(json.dumps(e)) for e in prefab["entities"]]
    for e in staged:
        e["components"] = [c for c in e.get("components", [])
                           if c.get("type") not in ("CharacterController3DComponent", "RigidBody3DComponent", "PlayerComponent")]
    entities += staged
    return {"schemaVersion": 1, "name": "Thumbnail " + prefab["name"], "gameMode": "3d", "active": True, "entities": entities}


def render(scene_file, picture, installed=False):
    """Draws the staged scene once and saves the picture: through Gradle, or with --installed straight with the installed runtime
    (./gradlew :engine-desktop:installDist :engine-desktop:gameScriptsClasses first), which starts several times faster."""
    env = dict(os.environ, GDXUNITY_SCREENSHOT=str(picture))
    if installed:
        if not LIBRARIES.is_dir():
            raise SystemExit(f"No installed runtime at {LIBRARIES}: run ./gradlew :engine-desktop:installDist first")
        home = os.environ.get("JAVA_HOME")
        java = str(Path(home) / "bin" / "java") if home else "java"
        command = [java, "-cp", str(LIBRARIES / "*"), f"-Dgdxunity.scripts={SCRIPTS}", "--enable-native-access=ALL-UNNAMED",
                   MAIN_CLASS, "--project", str(ASSETS), "--scene", str(scene_file), f"--smoke-test={FRAMES}"]
        result = subprocess.run(command, cwd=ASSETS, env=env, capture_output=True, text=True)
    else:
        gradlew = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
        args = f'--project "{ASSETS}" --scene "{scene_file}" --smoke-test={FRAMES}'
        result = subprocess.run([str(gradlew), "-q", ":engine-desktop:run", f"--args={args}"], cwd=ROOT, env=env,
                                capture_output=True, text=True)
    if result.returncode != 0 or not picture.is_file():
        raise SystemExit(f"The game runtime could not draw {scene_file.name}:\n{result.stdout}\n{result.stderr}")


def thumbnail(picture, target, fit_drawn=False):
    """The centre of the picture cut to a square; with fit_drawn, the square around what was drawn (pixels unlike the corner's
    background) with a margin, for models whose pose is much smaller than their bind-pose bounds (characters in a T-pose)."""
    with Image.open(picture) as image:
        image = image.convert("RGB")
        if fit_drawn:
            background = Image.new("RGB", image.size, image.getpixel((0, 0)))
            box = ImageChops.difference(image, background).convert("L").point(lambda v: 255 if v > DRAWN_THRESHOLD else 0).getbbox()
            if box is None:
                raise SystemExit(f"Nothing was drawn in {picture}")
            side = int(max(box[2] - box[0], box[3] - box[1]) * DRAWN_MARGIN)
            cx, cy = (box[0] + box[2]) // 2, (box[1] + box[3]) // 2
            square = Image.new("RGB", (side, side), image.getpixel((0, 0)))
            square.paste(image.crop((cx - side // 2, cy - side // 2, cx - side // 2 + side, cy - side // 2 + side)), (0, 0))
        else:
            side = min(image.size)
            left = (image.width - side) // 2
            top = (image.height - side) // 2
            square = image.crop((left, top, left + side, top + side))
        square.resize((THUMBNAIL, THUMBNAIL), Image.LANCZOS).save(target, optimize=True)


def main(arguments):
    """Arguments: prefab names (none: all), and the options --installed, --fit-drawn and --missing (only prefabs with no thumbnail)."""
    options = {a for a in arguments if a.startswith("--")}
    names = [a for a in arguments if not a.startswith("--")]
    unknown = options - {"--installed", "--fit-drawn", "--missing"}
    if unknown:
        raise SystemExit(f"Unknown option(s): {sorted(unknown)}")
    with tempfile.TemporaryDirectory(prefix="urgameforge-thumbnails-") as temp:
        for folder in FOLDERS:
            for path in sorted((ASSETS / folder).glob("*.prefab")):
                if names and path.stem not in names:
                    continue
                if "--missing" in options and path.with_suffix(".png").is_file():
                    continue
                prefab = json.loads(path.read_text(encoding="utf-8"))
                scene_file = Path(temp) / (path.stem + ".json")
                scene_file.write_text(json.dumps(stage(prefab)), encoding="utf-8")
                picture = Path(temp) / (path.stem + ".png")
                render(scene_file, picture, "--installed" in options)
                thumbnail(picture, path.with_suffix(".png"), "--fit-drawn" in options)
                print("Wrote", path.with_suffix(".png").relative_to(ROOT), flush=True)


if __name__ == "__main__":
    main(sys.argv[1:])
