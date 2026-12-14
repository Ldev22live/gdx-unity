"""Catalogues the cartoon-style asset archives in assets/cartoon-style/ without extracting them (read-only; the archives are never changed).

Writes two tables to docs/consolidated-urgameforge/evidence/cartoon-assets/:

- archive-inventory.tsv  one row per ZIP: size, entries, files by format, licence file and what it says, previews, unsafe paths,
                         whether urGameForge can read it, and what this task did with it (imported, catalogued only, excluded).
- model-catalogue.tsv    one row per glTF/GLB model: archive, path, family (the name without its colour), category, rig and clips,
                         morph targets, size in metres, duplicates in other archives, where it was imported, compatibility notes.

Everything in the tables is read from the archives (verified); the category is derived from the pack and the file name (stated as
such in the report). Usage, from the repository root:  python tools/catalogue_cartoon_archives.py
"""
import collections
import hashlib
import json
import struct
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "assets" / "cartoon-style"
OUT = ROOT / "docs" / "consolidated-urgameforge" / "evidence" / "cartoon-assets"
MANIFEST = ROOT / "assets" / "licenses" / "manifest.json"
READABLE = {"gltf", "glb", "bin", "png", "jpg", "jpeg", "wav", "ogg", "txt", "md"}  # PackImporter.SUPPORTED
# Imported by this task (archive -> folder under assets/), through the Asset Library's pack import
IMPORTED = {
    "KayKit_Forest_Nature_Pack_1.0_FREE.zip": "thirdparty/kaykit/forest-nature-pack",
    "KayKit_Platformer_Pack_1.0_FREE.zip": "thirdparty/kaykit/platformer-pack",
    "KayKit_Dungeon_Pack_1.1_FREE.zip": "thirdparty/kaykit/dungeon-pack",
    "KayKit_Prototype_Bits_1.1_FREE.zip": "thirdparty/kaykit/prototype-bits",
    "gobkit-human006-pack.zip": "thirdparty/gobkit/human006-pack",
    "gobkit-human010-pack.zip": "thirdparty/gobkit/human010-pack",
    "gobkit-animal006-pack.zip": "thirdparty/gobkit/animal006-pack",
    # CART-006: the packs the Characters and Buildings drawers offer
    "KayKit_Adventurers_2.0_FREE.zip": "thirdparty/kaykit/adventurers",
    "KayKit_Skeletons_1.1_FREE.zip": "thirdparty/kaykit/skeletons",
    "KayKit_Medieval_Hexagon_Pack_1.0_FREE.zip": "thirdparty/kaykit/medieval-hexagon-pack",
    "KayKit_City_Builder_Bits_1.0_FREE.zip": "thirdparty/kaykit/city-builder-bits",
    **{f"gobkit-{pack}-pack.zip": f"thirdparty/gobkit/{pack.lower()}-pack" for pack in (
        "animal", "animal007", "animal008", "animal009", "animal010", "animal011", "animal012", "animal013", "animalB",
        "birds", "dino", "farm", "free", "insect001", "insect002")},
}
EXCLUDED = {"Bestiary - Dungeon Monsters Kit[Standard].zip":
            "excluded: Quaternius Asset License forbids redistributing the assets as assets; a repository and its packaged editor do that"}
COLOURS = ("_blue", "_green", "_red", "_yellow", "_purple", "_orange", "_pink", "_white", "_black", "_brown", "_neutral")
CATEGORY_BY_PACK = {
    "KayKit_Adventurers": "character", "KayKit_Skeletons": "character", "KayKit_Character_Animations": "animation rig",
    "KayKit_BlockBits": "blocks and terrain tiles", "KayKit_City_Builder": "buildings and roads", "KayKit_Dungeon": "dungeon structure and props",
    "KayKit_Forest": "trees, bushes, rocks, grass", "KayKit_Furniture": "furniture", "KayKit_Halloween": "halloween props",
    "KayKit_Medieval_Hexagon": "hex tiles, buildings, nature", "KayKit_Platformer": "platforms and props", "KayKit_Prototype": "prototype structure and props",
    "KayKit_ResourceBits": "resources and pickups", "KayKit_Restaurant": "restaurant props", "KayKit_Space_Base": "space base structure and props",
    "gobkit-human": "animated character", "gobkit-animal": "animated animal", "gobkit-birds": "animated animal", "gobkit-dino": "animated animal",
    "gobkit-farm": "animated animal", "gobkit-insect": "animated creature", "gobkit-free": "animated monster", "gobkit-nature": "nature and terrain",
    "Bestiary": "monster character",
}


def licence_of(zip_file):
    for name in zip_file.namelist():
        base = name.rsplit("/", 1)[-1].lower()
        if base.startswith(("license", "licence")):
            text = zip_file.read(name).decode("utf-8", "replace").lower()
            if "quaternius asset license" in text:
                return name, "Quaternius Asset License (QAL) v1.0: free use in products, no credit required, no redistribution as assets"
            if "cc0" in text or "creative commons zero" in text or "publicdomain/zero" in text:
                return name, "CC0 1.0 (public domain dedication); attribution not required"
            return name, "unrecognised licence text"
    return "", "no licence file"


def gltf_json(data, name):
    if name.lower().endswith(".glb"):
        length = struct.unpack_from("<I", data, 12)[0]
        return json.loads(data[20:20 + length].decode("utf-8"))
    return json.loads(data.decode("utf-8"))


def category(archive, name):
    for prefix, value in CATEGORY_BY_PACK.items():
        if archive.startswith(prefix):
            if "Rig_" in name and "Animations" in name:
                return "animation rig"
            return value
    return "unknown"


def size_of(doc):
    lo, hi = [float("inf")] * 3, [float("-inf")] * 3
    for mesh in doc.get("meshes", []):
        for primitive in mesh["primitives"]:
            accessor = doc["accessors"][primitive["attributes"]["POSITION"]]
            if "min" in accessor:
                for i in range(3):
                    lo[i], hi[i] = min(lo[i], accessor["min"][i]), max(hi[i], accessor["max"][i])
    return "" if lo[0] == float("inf") else "x".join(f"{hi[i] - lo[i]:.2f}" for i in range(3))


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    recorded = {f["path"] for e in json.loads(MANIFEST.read_text(encoding="utf-8"))["assets"] for f in e["files"]}
    archives, models = [], []
    owners = collections.defaultdict(set)
    for path in sorted(SOURCE.glob("*.zip"), key=lambda p: p.name.lower()):
        with zipfile.ZipFile(path) as zf:
            files = [i for i in zf.infolist() if not i.is_dir()]
            for info in files:
                if info.filename.lower().endswith((".glb", ".gltf", ".png")):
                    owners[hashlib.sha256(zf.read(info)).hexdigest()].add(path.name)
    for path in sorted(SOURCE.glob("*.zip"), key=lambda p: p.name.lower()):
        with zipfile.ZipFile(path) as zf:
            files = [i for i in zf.infolist() if not i.is_dir()]
            formats = collections.Counter(i.filename.rsplit(".", 1)[-1].lower() for i in files)
            unsafe = [i.filename for i in zf.infolist() if i.filename.startswith("/") or ".." in i.filename.split("/") or ":" in i.filename
                      or "\\" in i.filename]
            licence_file, licence = licence_of(zf)
            previews = [i.filename for i in files if i.filename.lower().endswith((".png", ".jpg")) and
                        any(k in i.filename.lower() for k in ("sample", "contents", "preview", "thumbnail"))]
            readable = sum(1 for i in files if i.filename.rsplit(".", 1)[-1].lower() in READABLE)
            status = ("imported to assets/" + IMPORTED[path.name]) if path.name in IMPORTED else EXCLUDED.get(path.name, "catalogued only")
            archives.append([path.name, str(path.stat().st_size), str(len(files)), " ".join(f"{k}:{v}" for k, v in sorted(formats.items())),
                             licence_file, licence, str(len(previews)), str(len(unsafe)), f"{readable}/{len(files)}", status])
            for info in files:
                name = info.filename
                if not name.lower().endswith((".glb", ".gltf")):
                    continue
                data = zf.read(info)
                doc = gltf_json(data, name)
                stem = name.rsplit("/", 1)[-1].rsplit(".", 1)[0]
                family = stem
                for colour in COLOURS:
                    if family.lower().endswith(colour):
                        family = family[:-len(colour)]
                clips = [a.get("name", "") for a in doc.get("animations", [])]
                morphs = max([len(p.get("targets", [])) for m in doc.get("meshes", []) for p in m["primitives"]] or [0])
                notes = []
                if path.name in EXCLUDED:
                    notes.append("licence forbids redistribution")
                if morphs:
                    notes.append(f"{morphs} morph targets: too many vertex attributes for the PBR shader, the game stops (not drawable as is)")
                if doc.get("skins") and not clips and "Animations" not in name:
                    notes.append("rigged without clips: KayKit's clips are in separate Rig_* files (needs retargeting into one file)")
                if clips == ["movement"] or (len(clips) == 1 and doc.get("skins")):
                    notes.append("one merged clip (idle, attack, dead...) in one track: ModelComponent plays whole clips only")
                if clips and all(c[:1].islower() for c in clips) and doc.get("skins"):
                    notes.append("lowercase clip names (idle, walk): CharacterVisualPlayback expects Idle, Walk, Run")
                if doc.get("extensionsRequired"):
                    notes.append("requires " + ",".join(doc["extensionsRequired"]))
                duplicate = owners[hashlib.sha256(data).hexdigest()] - {path.name}
                target = ""
                if path.name in IMPORTED:
                    candidate = IMPORTED[path.name] + "/" + name
                    target = candidate if candidate in recorded else ""
                models.append([path.name, name, stem, family, category(path.name, name), name.rsplit(".", 1)[-1].lower(),
                               "yes" if doc.get("skins") else "no", " ".join(clips), str(morphs), size_of(doc),
                               ", ".join(sorted(duplicate)), target, "; ".join(notes)])
    write(OUT / "archive-inventory.tsv", ["archive", "bytes", "files", "files by format", "licence file", "licence (from the file)",
                                          "previews", "unsafe paths", "readable by urGameForge", "status"], archives)
    write(OUT / "model-catalogue.tsv", ["archive", "path in archive", "name", "family", "category (derived)", "format", "rigged",
                                        "clips", "morph targets", "size in model units (x y z, before node transforms)",
                                        "same file in other archives", "imported as", "compatibility notes"], models)
    print(f"{len(archives)} archives, {len(models)} models -> {OUT.relative_to(ROOT)}")


def write(path, header, rows):
    with open(path, "w", encoding="utf-8", newline="\n") as out:
        out.write("\t".join(header) + "\n")
        for row in rows:
            out.write("\t".join(cell.replace("\t", " ").replace("\n", " ") for cell in row) + "\n")


if __name__ == "__main__":
    main()
