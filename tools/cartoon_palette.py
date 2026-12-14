"""The Characters and Buildings palette entries of the cartoon-style asset library (CART-006), for tools/make_library_prefabs.py.

Every entry is made from a model that was imported into assets/thirdparty/ (and recorded in assets/licenses/manifest.json); nothing is
hand-listed model by model. What is placed comes from the files: the clips are read from each model, the size is measured from its
mesh (skinned meshes vertex by vertex in their bind pose, make_palette_thumbnails.glb_bounds), and the import scale is chosen so the model
stands at its group's height. The group a model belongs to (Players, NPCs, Enemies, Animals, Creatures; Houses, Shops, Medieval,
Towers & castles, Modern, Modular) is derived from its pack and its name, as written in the tables below.

Also written here:
- the palette entry of each Characters and Buildings prefab, <Name>.palette.json beside it (group, 2D/2.5D/3D, clips, size in metres),
  which the editor's palette shows (ObjectPalette);
- assets/prefabs/characters/unsupported.json: the cartoon-style models that cannot be placed and why, from the archive catalogue
  (docs/consolidated-urgameforge/evidence/cartoon-assets/model-catalogue.tsv), so the palette names them instead of hiding them.
"""
import csv
import json
import re
from pathlib import Path

from make_palette_thumbnails import glb_bounds, matmul, node_matrix

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
CATALOGUE = ROOT / "docs" / "consolidated-urgameforge" / "evidence" / "cartoon-assets" / "model-catalogue.tsv"
UNSUPPORTED = ASSETS / "prefabs" / "characters" / "unsupported.json"
PALETTE_SUFFIX = ".palette.json"
UNITS_PER_METRE = 100.0

# Characters: (pack folder under assets/thirdparty, group, height in metres the model is placed at). Gobkit models are each authored at
# their own size (a hare taller than a doe, a hippo a hundred times larger), so a pack's models are placed at one height for the group.
CHARACTER_PACKS = [
    ("kaykit/adventurers-animated", "Players", 1.7),
    ("gobkit/human010-pack", "NPCs", 1.7),
    ("gobkit/human006-pack", "Enemies", 1.7),
    ("kaykit/skeletons-animated", "Enemies", 1.7),
    ("gobkit/free-pack", "Enemies", 1.2),
    ("gobkit/animal-pack", "Animals", 0.9),
    ("gobkit/animalb-pack", "Animals", 0.9),
    ("gobkit/animal006-pack", "Animals", 0.9),
    ("gobkit/animal007-pack", "Animals", 0.9),
    ("gobkit/animal008-pack", "Animals", 0.9),
    ("gobkit/animal009-pack", "Animals", 0.9),
    ("gobkit/animal010-pack", "Animals", 0.9),
    ("gobkit/animal011-pack", "Animals", 0.9),
    ("gobkit/animal012-pack", "Animals", 0.9),
    ("gobkit/animal013-pack", "Animals", 0.9),
    ("gobkit/birds-pack", "Animals", 0.7),
    ("gobkit/farm-pack", "Animals", 1.2),
    ("gobkit/dino-pack", "Creatures", 3.0),
    ("gobkit/insect001-pack", "Creatures", 0.5),
    ("gobkit/insect002-pack", "Creatures", 0.5),
]
# The Gobkit orcs of the Bloodiron pack (human010) fight with the orc legion: Enemies, not NPCs
ORC_PREFIX = "Orc"
HEXAGON = "thirdparty/kaykit/medieval-hexagon-pack/KayKit_Medieval_Hexagon_Pack_1.0_FREE/Assets/gltf/buildings/"
CITY = "thirdparty/kaykit/city-builder-bits/KayKit_City_Builder_Bits_1.0_FREE/Assets/gltf/"
# KayKit's building kits are in kit units: at 400 world units a unit a medieval house is 3.7 m tall and a city block 9 m
BUILDING_IMPORT_SCALE = 400.0
MEDIEVAL_COLOURS = ("blue", "green", "red", "yellow")
# Medieval Hexagon building families: file part -> (name, group)
MEDIEVAL = {
    "home_A": ("Medieval House A", "Houses"), "home_B": ("Medieval House B", "Houses"),
    "market": ("Medieval Market", "Shops"), "tavern": ("Medieval Tavern", "Shops"), "blacksmith": ("Medieval Blacksmith", "Shops"),
    "archeryrange": ("Medieval Archery Range", "Medieval"), "barracks": ("Medieval Barracks", "Medieval"),
    "church": ("Medieval Church", "Medieval"), "lumbermill": ("Medieval Lumber Mill", "Medieval"), "mine": ("Medieval Mine", "Medieval"),
    "watermill": ("Medieval Watermill", "Medieval"), "well": ("Medieval Well", "Medieval"), "windmill": ("Medieval Windmill", "Medieval"),
    "castle": ("Medieval Castle", "Towers & castles"), "tower_A": ("Medieval Tower A", "Towers & castles"),
    "tower_B": ("Medieval Tower B", "Towers & castles"), "tower_base": ("Medieval Tower Base", "Towers & castles"),
    "tower_catapult": ("Medieval Catapult Tower", "Towers & castles"),
}
# The pack's colourless structures: file -> (name, group). Its ground pieces (dirt, grain field) and the catapult's stone are not buildings
MEDIEVAL_NEUTRAL = {
    "building_destroyed": ("Ruined House", "Houses"), "building_scaffolding": ("Scaffolding", "Modular"),
    "building_bridge_A": ("Stone Bridge A", "Modular"), "building_bridge_B": ("Stone Bridge B", "Modular"),
    "building_stage_A": ("Wooden Stage A", "Modular"), "building_stage_B": ("Wooden Stage B", "Modular"),
    "building_stage_C": ("Wooden Stage C", "Modular"), "fence_stone_straight": ("Stone Fence", "Modular"),
    "fence_stone_straight_gate": ("Stone Fence Gate", "Modular"), "fence_wood_straight": ("Wooden Fence Section", "Modular"),
    "fence_wood_straight_gate": ("Wooden Fence Gate", "Modular"), "wall_straight": ("Castle Wall", "Modular"),
    "wall_straight_gate": ("Castle Wall Gate", "Modular"), "wall_corner_A_inside": ("Castle Wall Corner A (inside)", "Modular"),
    "wall_corner_A_outside": ("Castle Wall Corner A (outside)", "Modular"), "wall_corner_A_gate": ("Castle Wall Corner Gate", "Modular"),
    "wall_corner_B_inside": ("Castle Wall Corner B (inside)", "Modular"),
    "wall_corner_B_outside": ("Castle Wall Corner B (outside)", "Modular"),
}
CITY_BUILDINGS = {f"building_{letter}_withoutBase": (f"City Building {letter}", "Modern") for letter in "ABCDEFGH"}
CITY_BUILDINGS["watertower"] = ("Water Tower", "Modern")
# Groups of the palette prefabs made before this library, by prefab name (folder, name) -> group
EARLIER = {
    ("characters", "Player"): "Gameplay", ("characters", "Spawn Point"): "Gameplay",
    ("characters", "Warrior (model)"): "Players", ("characters", "Bloodiron Knight (model)"): "NPCs",
    ("characters", "Orc Iron Guard (model)"): "Enemies", ("characters", "Orc Archer (model)"): "Enemies",
    ("characters", "Thin Zombie (model)"): "Enemies", ("characters", "Fox (model)"): "Animals",
    ("characters", "Rabbit (model)"): "Animals", ("characters", "Doe (model)"): "Animals", ("characters", "Hare (model)"): "Animals",
    ("characters", "Squirrel (model)"): "Animals",
    ("buildings", "CC0 House"): "Houses", ("buildings", "Cottage"): "Houses", ("buildings", "Watchtower"): "Towers & castles",
    ("buildings", "Chain-link Fence"): "Modular", ("buildings", "Fence Corner"): "Modular", ("buildings", "Fence Gate"): "Modular",
    ("buildings", "Wooden Fence"): "Modular", ("buildings", "Dungeon Wall"): "Modular", ("buildings", "Dungeon Pillar"): "Modular",
    ("buildings", "Prototype Wall"): "Modular",
}
# Why a catalogued model is not offered, by the catalogue's compatibility note
NOT_PLACEABLE = {
    "7 morph targets": "Not supported: its 7 morph targets need more vertex attributes than the 3D renderer's shader has, so drawing it "
                     "would stop the game (known issue CART-003)",
    "licence forbids redistribution": "Not imported: the Quaternius Asset License does not allow passing the files on as assets",
}


def words(stem):
    """'TasmanianDevil' -> 'Tasmanian Devil', 'minion-a01' -> 'Minion A01', 'Skeleton_Mage' -> 'Skeleton Mage'."""
    text = re.sub(r"[_\-]+", " ", stem)
    text = re.sub(r"(?<=[a-z])(?=[A-Z])", " ", text)
    return " ".join(word[:1].upper() + word[1:] for word in text.split())


def clips(model):
    path = ASSETS / model
    if path.suffix.lower() == ".gltf":
        doc = json.loads(path.read_text(encoding="utf-8"))
    else:
        data = path.read_bytes()
        length = int.from_bytes(data[12:16], "little")
        doc = json.loads(data[20:20 + length].decode("utf-8"))
    return [a.get("name", "") for a in doc.get("animations", [])]


def idle_clip(names):
    for wanted in ("Idle", "idle"):
        if wanted in names:
            return wanted
    return names[0] if names else None


def size_metres(model, import_scale, scale=1.0):
    lo, hi = glb_bounds(ASSETS / model)
    return [round((hi[i] - lo[i]) * import_scale * scale / UNITS_PER_METRE, 2) for i in range(3)]


def character_scale(model, height):
    lo, hi = glb_bounds(ASSETS / model)
    tall = hi[1] - lo[1]
    if tall <= 0:
        raise SystemExit(f"{model} has no height")
    raw = height * UNITS_PER_METRE / tall
    digits = max(0, 1 - int(f"{raw:e}".split("e")[1]))  # two significant figures, so the prefab reads cleanly
    return round(raw, digits)


def entries(already, taken):
    """The cartoon library's palette prefabs as (folder, name, part, model, import scale, scale, collider, extra, palette info) tuples.

    `already` is the set of models an earlier, hand-listed prefab places: those keep their prefab and get no second one. `taken` is the
    set of (folder, name) of the prefabs that exist or are listed already: a model whose name is one of them (Gobkit's Fox beside the
    OpenGameArt Fox) gets its publisher in front of its name, so no prefab is ever overwritten."""
    found = []
    for pack, group, height in CHARACTER_PACKS:
        for model_file in sorted((ASSETS / "thirdparty" / pack).glob("*.glb")):
            model = model_file.relative_to(ASSETS).as_posix()
            if model in already:
                continue
            names = clips(model)
            stem_name = words(model_file.stem)
            this_group = "Enemies" if group == "NPCs" and model_file.stem.startswith(ORC_PREFIX) else group
            import_scale = character_scale(model, height)
            extra = {"animation": idle_clip(names)} if names else {}
            name = f"{stem_name} (model)"
            if ("characters", name) in taken:
                name = f"{pack.split('/')[0].replace('kaykit', 'KayKit').replace('gobkit', 'Gobkit')} {name}"
            if ("characters", name) in taken:
                raise SystemExit(f"{model}: the prefab names {stem_name} (model) and {name} are both taken")
            taken.add(("characters", name))
            found.append(("characters", name, stem_name, model, import_scale, 1.0, None, extra,
                          info(this_group, model, import_scale, 1.0, names)))
    for family, (name, group) in MEDIEVAL.items():
        for colour in MEDIEVAL_COLOURS:
            model = f"{HEXAGON}{colour}/building_{family}_{colour}.gltf"
            found.append(building(f"{name} ({colour.capitalize()})", model, group, already))
    for file, (name, group) in MEDIEVAL_NEUTRAL.items():
        found.append(building(name, f"{HEXAGON}neutral/{file}.gltf", group, already))
    for file, (name, group) in CITY_BUILDINGS.items():
        found.append(building(name, f"{CITY}{file}.gltf", group, already))
    return [entry for entry in found if entry is not None]


def building(name, model, group, already):
    if model in already:
        return None
    if not (ASSETS / model).is_file():
        raise SystemExit(f"{name}: {model} is not in assets/ (import the pack first)")
    # The part is named "Building": a part named like the prefab would get the root's id (ids come from names)
    return ("buildings", name, "Building", model, BUILDING_IMPORT_SCALE, 1.0, "box", {},
            info(group, model, BUILDING_IMPORT_SCALE, 1.0, clips(model)))


def info(group, model, import_scale, scale, names):
    return {"group": group, "dimension": "3D", "animations": names, "sizeMetres": size_metres(model, import_scale, scale)}


def earlier_info(folder, name, model, import_scale, scale):
    """The palette entry of a prefab made before this library, or None when it is not a Characters or Buildings prefab we know."""
    group = EARLIER.get((folder, name))
    if group is None:
        return None
    return info(group, model, import_scale, scale, clips(model)) if model else {"group": group, "dimension": "3D", "animations": [],
                                                                                "sizeMetres": None}


def prefab_size(prefab):
    """The prefab's size in metres (x, y, z): every part's model (at its import scale) or shape box, moved by the part's position,
    turn and scale and its parents'. None when nothing in it has a size."""
    by_id = {e["id"]: e for e in prefab["entities"]}

    def world(entity):
        t = entity["transform"]
        local = node_matrix({"translation": [t["position"][k] for k in "xyz"],
                             "rotation": [t["rotation"][k] for k in "xyzw"], "scale": [t["scale"][k] for k in "xyz"]})
        parent = by_id.get(entity.get("parentId"))
        return matmul(world(parent), local) if parent else local

    lo, hi = [float("inf")] * 3, [float("-inf")] * 3
    for entity in prefab["entities"]:
        for component in entity["components"]:
            data = component.get("data", {})
            if component["type"] == "ModelComponent":
                mlo, mhi = glb_bounds(ASSETS / data["model"])
                k = data.get("importScale", 100.0)
                box = ([v * k for v in mlo], [v * k for v in mhi])
            elif component["type"] == "MeshPrimitiveComponent":
                half = [data["sizeX"] / 2, data["sizeY"] / 2, data["sizeZ"] / 2]
                box = ([-v for v in half], half)
            else:
                continue
            m = world(entity)
            for corner in range(8):
                local = [box[1][i] if corner >> i & 1 else box[0][i] for i in range(3)]
                point = [sum(m[r][c] * local[c] for c in range(3)) + m[r][3] for r in range(3)]
                for i in range(3):
                    lo[i], hi[i] = min(lo[i], point[i]), max(hi[i], point[i])
    if lo[0] == float("inf"):
        return None
    return [round((hi[i] - lo[i]) / UNITS_PER_METRE, 2) for i in range(3)]


def write_palette_entry(prefab_path, entry):
    """Writes <Name>.palette.json beside the prefab, its size measured from the prefab as written."""
    entry = dict(entry, sizeMetres=prefab_size(json.loads(prefab_path.read_text(encoding="utf-8"))))
    data = {"schemaVersion": 1, "kind": "palette-entry", **entry}
    prefab_path.with_name(prefab_path.stem + PALETTE_SUFFIX).write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8",
                                                                         newline="\n")


def write_unsupported():
    """One entry per archive whose models cannot be offered, with how many models and why, read from the archive catalogue."""
    if not CATALOGUE.is_file():
        raise SystemExit(f"Run tools/catalogue_cartoon_archives.py first: {CATALOGUE} is missing")
    packs = {}
    with open(CATALOGUE, encoding="utf-8", newline="") as table:
        for row in csv.DictReader(table, delimiter="\t"):
            if "character" not in row["category (derived)"] and "monster" not in row["category (derived)"]:
                continue
            for note, reason in NOT_PLACEABLE.items():
                if note in row["compatibility notes"]:
                    pack = packs.setdefault(row["archive"], {"archive": row["archive"], "reason": reason, "models": []})
                    pack["models"].append(row["name"])
    entries = [{"name": f"{p['archive'][:-len('.zip')]} ({len(p['models'])} characters)", "archive": "cartoon-style/" + p["archive"],
                "models": sorted(set(p["models"])), "reason": p["reason"]} for p in sorted(packs.values(), key=lambda p: p["archive"].lower())]
    UNSUPPORTED.write_text(json.dumps({"schemaVersion": 1, "kind": "palette-unsupported",
                                       "note": "Written by tools/cartoon_palette.py from the archive catalogue: models in "
                                               "assets/cartoon-style/ that the palette cannot offer, and why.",
                                       "entries": entries}, indent=2) + "\n", encoding="utf-8", newline="\n")
    return len(entries)
