"""Gives KayKit's rigged characters the animation clips of their own rig (cartoon asset library, CART-006).

KayKit ships each character (Adventurers 2.0, Skeletons 1.1) as a GLB with a 23-joint skeleton and no clips; the clips are in separate
Rig_Medium_*.glb files on the same skeleton, in the same pack. urGameForge's ModelComponent plays the clips of its own file only, so a
character could only stand in its T-pose. This tool copies a few of the rig's clips into a copy of each character, matching the joints by
name (the two files list the same 23 joints in a different order), and renames them to the names the engine's character animation
component looks for (Idle, Walk, Run, Jump, Fall, Land, Attack, Death) plus Block, Shoot, Interact and Hit. A clip that moves a joint
the character lacks stops the tool: the rigs must match.

The originals are not changed. The copies go to assets/thirdparty/kaykit/<pack>-animated/<Name>.glb and are recorded in
assets/licenses/manifest.json as their own entry: the same CC0 licence, author and source, with the conversion written down. The texture
stays embedded in each copy, as in the original.

Run from the repository root (after the packs were imported):  python tools/merge_kaykit_clips.py
Running it again writes the same files and the same manifest entries.
"""
import hashlib
import json
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
MANIFEST = ASSETS / "licenses" / "manifest.json"
GLB_MAGIC = 0x46546C67
JSON_CHUNK = 0x4E4F534A
BIN_CHUNK = 0x004E4942
# (pack folder, pack name in the manifest, characters folder, rig folder)
PACKS = [
    ("adventurers", "KayKit Adventurers 2.0", "KayKit_Adventurers_2.0_FREE/Characters/gltf",
     "KayKit_Adventurers_2.0_FREE/Animations/gltf/Rig_Medium"),
    ("skeletons", "KayKit Skeletons 1.1", "KayKit_Skeletons_1.1_FREE/characters/gltf",
     "KayKit_Skeletons_1.1_FREE/Animations/gltf/Rig_Medium"),
]
# The clips come from KayKit Character Animations 1.1 (imported as kaykit-character-animations, 2026-12-13): the same Rig_Medium
# skeleton as both packs, with the combat clips the packs' own rig files lack. Jump is the take-off only; the air (Fall) and the
# touch-down (Land) are their own clips, so a character animation component can follow the jump as it happens (TD-121).
CLIP_PACK = "kaykit-character-animations"
CLIP_RIG_FOLDER = "character-animations/KayKit_Character_Animations_1.1/Animations/gltf/Rig_Medium"
# (rig file, clip in it, name in the copy)
CLIPS = [
    ("Rig_Medium_General.glb", "Idle_A", "Idle"),
    ("Rig_Medium_MovementBasic.glb", "Walking_A", "Walk"),
    ("Rig_Medium_MovementBasic.glb", "Running_A", "Run"),
    ("Rig_Medium_MovementBasic.glb", "Jump_Start", "Jump"),
    ("Rig_Medium_MovementBasic.glb", "Jump_Idle", "Fall"),
    ("Rig_Medium_MovementBasic.glb", "Jump_Land", "Land"),
    ("Rig_Medium_CombatMelee.glb", "Melee_1H_Attack_Chop", "Attack"),
    ("Rig_Medium_CombatMelee.glb", "Melee_Block", "Block"),
    ("Rig_Medium_CombatRanged.glb", "Ranged_1H_Shoot", "Shoot"),
    ("Rig_Medium_General.glb", "Interact", "Interact"),
    ("Rig_Medium_General.glb", "Hit_A", "Hit"),
    ("Rig_Medium_General.glb", "Death_A", "Death"),
]


def read_glb(path):
    data = path.read_bytes()
    magic, _, _ = struct.unpack_from("<III", data, 0)
    if magic != GLB_MAGIC:
        raise SystemExit(f"{path} is not a binary glTF file")
    json_length, json_type = struct.unpack_from("<II", data, 12)
    if json_type != JSON_CHUNK:
        raise SystemExit(f"{path}: the first chunk is not JSON")
    doc = json.loads(data[20:20 + json_length].decode("utf-8"))
    offset = 20 + json_length
    binary = b""
    if offset < len(data):
        bin_length, bin_type = struct.unpack_from("<II", data, offset)
        if bin_type != BIN_CHUNK:
            raise SystemExit(f"{path}: the second chunk is not binary")
        binary = data[offset + 8:offset + 8 + bin_length]
    return doc, bytearray(binary)


def write_glb(path, doc, binary):
    text = json.dumps(doc, separators=(",", ":")).encode("utf-8")
    text += b" " * (-len(text) % 4)
    binary = bytes(binary) + b"\0" * (-len(binary) % 4)
    total = 12 + 8 + len(text) + 8 + len(binary)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(struct.pack("<III", GLB_MAGIC, 2, total) + struct.pack("<II", len(text), JSON_CHUNK) + text
                     + struct.pack("<II", len(binary), BIN_CHUNK) + binary)


def accessor_bytes(doc, binary, index):
    """The bytes of an accessor, tightly packed (animation accessors are never strided)."""
    accessor = doc["accessors"][index]
    view = doc["bufferViews"][accessor["bufferView"]]
    if view.get("byteStride"):
        raise SystemExit("A strided animation accessor is not expected in a KayKit rig")
    components = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4}[accessor["type"]]
    size = {5126: 4, 5123: 2, 5121: 1, 5122: 2, 5120: 1}[accessor["componentType"]] * components * accessor["count"]
    start = view.get("byteOffset", 0) + accessor.get("byteOffset", 0)
    return bytes(binary[start:start + size])


def copy_clip(target, target_bin, rig, rig_bin, clip, name):
    """Appends `clip` of the rig to the target as `name`, its channels aimed at the target's joints of the same names."""
    by_name = {node.get("name"): i for i, node in enumerate(target["nodes"])}
    source = next((a for a in rig["animations"] if a["name"] == clip), None)
    if source is None:
        raise SystemExit(f"The rig has no clip {clip}")
    copied = {}

    def copy_accessor(index):
        if index not in copied:
            data = accessor_bytes(rig, rig_bin, index)
            target_bin.extend(b"\0" * (-len(target_bin) % 4))
            target["bufferViews"].append({"buffer": 0, "byteOffset": len(target_bin), "byteLength": len(data)})
            target_bin.extend(data)
            accessor = {k: v for k, v in rig["accessors"][index].items() if k not in ("bufferView", "byteOffset")}
            accessor["bufferView"] = len(target["bufferViews"]) - 1
            target["accessors"].append(accessor)
            copied[index] = len(target["accessors"]) - 1
        return copied[index]

    samplers, channels = [], []
    for channel in source["channels"]:
        joint = rig["nodes"][channel["target"]["node"]].get("name")
        if joint not in by_name:
            raise SystemExit(f"The character has no joint {joint} that {clip} moves")
        sampler = source["samplers"][channel["sampler"]]
        samplers.append({"input": copy_accessor(sampler["input"]), "output": copy_accessor(sampler["output"]),
                         "interpolation": sampler.get("interpolation", "LINEAR")})
        channels.append({"sampler": len(samplers) - 1, "target": {"node": by_name[joint], "path": channel["target"]["path"]}})
    target.setdefault("animations", []).append({"name": name, "samplers": samplers, "channels": channels})


def merge(character, rigs):
    doc, binary = read_glb(character)
    if doc.get("animations"):
        raise SystemExit(f"{character} already has clips")
    for rig_file, clip, name in CLIPS:
        rig, rig_bin = rigs[rig_file]
        copy_clip(doc, binary, rig, rig_bin, clip, name)
    doc["buffers"][0]["byteLength"] = len(binary) + (-len(binary) % 4)
    doc.setdefault("asset", {})["generator"] = "urGameForge tools/merge_kaykit_clips.py (clips copied from the pack's Rig_Medium files)"
    return doc, binary


def main():
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    entries = {e["id"]: e for e in manifest["assets"]}
    if CLIP_PACK not in entries:
        raise SystemExit(f"Import KayKit_Character_Animations_1.1.zip first ({CLIP_PACK} is not in the manifest)")
    clip_rigs = ASSETS / "thirdparty" / "kaykit" / CLIP_RIG_FOLDER
    rigs = {name: read_glb(clip_rigs / name) for name in {c[0] for c in CLIPS}}
    for folder, pack_name, characters, rig_folder in PACKS:
        source = entries.get("kaykit-" + folder)
        if source is None:
            raise SystemExit(f"Import {pack_name} first (kaykit-{folder} is not in the manifest)")
        pack = ASSETS / "thirdparty" / "kaykit" / folder
        files = []
        for character in sorted((pack / characters).glob("*.glb")):
            doc, binary = merge(character, rigs)
            out = ASSETS / "thirdparty" / "kaykit" / (folder + "-animated") / character.name
            write_glb(out, doc, binary)
            data = out.read_bytes()
            files.append({"path": out.relative_to(ASSETS).as_posix(), "original": character.name, "bytes": len(data),
                          "sha256": hashlib.sha256(data).hexdigest()})
            print("Wrote", out.relative_to(ROOT), "with", ", ".join(c[2] for c in CLIPS))
        clip_list = ", ".join(f"{c[1]} ({c[0]}) as {c[2]}" for c in CLIPS)
        entry = {
            "id": f"kaykit-{folder}-animated", "name": f"{pack_name} characters with their rig's clips",
            "category": "characters", "source": source["source"], "licence": source["licence"],
            "licenceEvidence": source["licenceEvidence"], "authors": source["authors"], "retrieved": source["retrieved"],
            "retrievedWith": f"tools/merge_kaykit_clips.py from the imported packs kaykit-{folder} and {CLIP_PACK}",
            "format": "glb", "dependencies": [],
            "conversion": f"Each character's GLB from kaykit-{folder} with these clips of {CLIP_PACK}'s Rig_Medium (the same skeleton) "
                          "copied in, joints matched by name: " + clip_list,
            "importStatus": "converted", "files": files}
        entries[entry["id"]] = entry
    manifest["assets"] = sorted(entries.values(), key=lambda e: e["id"])
    # LF line ends, as ThirdPartyManifest.toJson writes them
    MANIFEST.write_text(json.dumps(manifest, indent=2, ensure_ascii=True) + "\n", encoding="utf-8", newline="\n")
    print("Recorded in", MANIFEST.relative_to(ROOT))


if __name__ == "__main__":
    main()
