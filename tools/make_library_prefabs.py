"""Writes the built-in library's extra prefabs (PP-4): fences, cliffs, props, plants and animal and character models, made from models that are
already in the repository and recorded in assets/licenses/manifest.json. No model is downloaded or changed; these prefabs only place them.

Run from the repository root:  python tools/make_library_prefabs.py
Then render their thumbnails and record those:
    python tools/make_palette_thumbnails.py <names printed at the end>
    python tools/record_original_assets.py

The prefabs are **library only** (assets/prefabs/library.json): a new project does not get copies of them (StarterPalette.addTo copies only
the starter set), so new projects stay small. The palette lists them beside a project's own prefabs, and placing one copies it, its model
files and their licence records into the project (PP-1).

The characters here are models with no behaviour ("(model)" in the name): they stand and play their idle animation. They are not NPCs or
enemies. The scale of every model is the one the shipped samples already use for it, so a placed copy matches the samples. Each solid
prefab gets one box collider measured from its model; plants that a character should walk through get none, and so do the character
models, whose skinned meshes have no box that can be measured from the file alone. Ids are derived from names,
so running the script again writes the same files.
"""
import json
import math
import sys
import uuid
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from make_palette_thumbnails import glb_bounds  # noqa: E402  (the same bounds the thumbnails frame)
import cartoon_palette  # noqa: E402  (the cartoon library's Characters and Buildings, CART-006)

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
LIBRARY = ASSETS / "prefabs" / "library.json"
NATURE = "thirdparty/kenney/nature-kit/Models/GLTF format/"
POLYHAVEN = "models/thirdparty/polyhaven/"
OPENGAMEART = "models/thirdparty/opengameart/"
FOREST = "thirdparty/kaykit/forest-nature-pack/KayKit_Forest_Nature_Pack_1.0_FREE/Assets/gltf/"
DUNGEON = "thirdparty/kaykit/dungeon-pack/KayKit_Dungeon_Pack_1.1_FREE/Assets/gltf/"
PROTOTYPE = "thirdparty/kaykit/prototype-bits/KayKit_Prototype_Bits_1.1_FREE/Assets/gltf/"
PLATFORMER = "thirdparty/kaykit/platformer-pack/KayKit_Platformer_Pack_1.0_FREE/Assets/gltf/"
GOBKIT = "thirdparty/gobkit/"
# Kenney's Nature Kit fences as the reference valley places them: import scale 130 and a scale of 1.6
FENCE = {"import": 130.0, "scale": 1.6}
# Kenney's cliff pieces are one kit unit; at 100 units per unit and a scale of 2 a block is a 2 m step
CLIFF = {"import": 100.0, "scale": 2.0}

# (folder, prefab name, part name, model, import scale, entity scale, collider ("box", "trunk" or None), extra model data)
PREFABS = [
    ("buildings", "Wooden Fence", "Fence (Kenney Nature Kit)", NATURE + "fence_simple.glb", FENCE["import"], FENCE["scale"], "box", {}),
    ("buildings", "Fence Corner", "Fence corner (Kenney Nature Kit)", NATURE + "fence_corner.glb", FENCE["import"], FENCE["scale"], "box", {}),
    ("buildings", "Fence Gate", "Gate (Kenney Nature Kit)", NATURE + "fence_gate.glb", FENCE["import"], FENCE["scale"], "box", {}),
    ("buildings", "Chain-link Fence", "Chain-link fence (Poly Haven)",
     POLYHAVEN + "modular_chainlink_fence/modular_chainlink_fence_1k.gltf", 100.0, 1.0, "box", {}),
    ("level", "Rock Cliff Block", "Cliff block (Kenney Nature Kit)", NATURE + "cliff_block_rock.glb", CLIFF["import"], CLIFF["scale"], "box", {}),
    ("level", "Rock Cliff Corner", "Cliff corner (Kenney Nature Kit)", NATURE + "cliff_cornerInner_rock.glb", CLIFF["import"], CLIFF["scale"], "box", {}),
    ("level", "Rock Cliff Steps", "Cliff steps (Kenney Nature Kit)", NATURE + "cliff_steps_rock.glb", CLIFF["import"], CLIFF["scale"], "box", {}),
    ("level", "Stone Fire Pit", "Fire pit (Poly Haven)", POLYHAVEN + "stone_fire_pit/stone_fire_pit_1k.gltf", 100.0, 1.0, "box", {}),
    ("level", "Wooden Bench", "Bench (Poly Haven)", POLYHAVEN + "painted_wooden_bench/painted_wooden_bench_1k.gltf", 100.0, 1.0, "box", {}),
    ("level", "Street Lamp", "Street lamp (Poly Haven)", POLYHAVEN + "street_lamp_01/street_lamp_01_1k.gltf", 100.0, 1.0, "trunk", {}),
    ("level", "Quiver Tree", "Quiver tree (Poly Haven)", POLYHAVEN + "quiver_tree_01/quiver_tree_01_1k.gltf", 95.0, 1.0, "trunk", {}),
    ("level", "Fern", "Fern (Poly Haven)", POLYHAVEN + "fern_02/fern_02_1k.gltf", 100.0, 2.0, None, {}),
    # Not Poly Haven's shrub_01: the file is a row of several small variants, not one plant to place
    ("level", "Namaqualand Boulder", "Boulder (Poly Haven)",
     POLYHAVEN + "namaqualand_boulder_02/namaqualand_boulder_02_1k.gltf", 100.0, 1.25, "box", {}),
    ("level", "Namaqualand Cliff", "Cliff (Poly Haven)", POLYHAVEN + "namaqualand_cliff_01/namaqualand_cliff_01_1k.gltf", 115.0, 1.35, "box", {}),
    ("characters", "Fox (model)", "Fox (OpenGameArt)", OPENGAMEART + "fox/fox.glb", 5.0, 1.0, None, {"animation": "IDLE"}),
    ("characters", "Rabbit (model)", "Rabbit (OpenGameArt)", OPENGAMEART + "rabbit/rabbit.glb", 3.0, 1.0, None, {"animation": "Sitting.000"}),
    ("characters", "Warrior (model)", "Warrior (OpenGameArt)", OPENGAMEART + "warrior-low-poly/warrior.glb", 76.0, 1.0, None, {}),
    ("characters", "Thin Zombie (model)", "Thin zombie (OpenGameArt)", OPENGAMEART + "thin-zombie/thin-zombie.glb", 19.0, 1.0, None,
     {"animation": "idle"}),
    # Cartoon-style library (KayKit and Gobkit CC0 packs, imported with the Asset Library's pack import): see
    # docs/consolidated-urgameforge/reports/cartoon-asset-library-upgrade.md. KayKit models are in metres; the sizes below were
    # checked against a 1.4 m character in the game runtime.
    ("level", "Cartoon Oak", "Round oak (KayKit Forest)", FOREST + "Tree_1_A_Color1.gltf", 100.0, 1.2, "trunk", {}),
    ("level", "Cartoon Pine", "Pine (KayKit Forest)", FOREST + "Tree_4_A_Color1.gltf", 100.0, 1.2, "trunk", {}),
    ("level", "Cartoon Umbrella Tree", "Umbrella tree (KayKit Forest)", FOREST + "Tree_3_A_Color1.gltf", 100.0, 1.2, "trunk", {}),
    ("level", "Cartoon Bare Tree", "Bare tree (KayKit Forest)", FOREST + "Tree_Bare_1_A_Color1.gltf", 100.0, 1.2, "trunk", {}),
    ("level", "Cartoon Bush", "Round bush (KayKit Forest)", FOREST + "Bush_1_A_Color1.gltf", 400.0, 1.0, None, {}),
    ("level", "Cartoon Wide Bush", "Wide bush (KayKit Forest)", FOREST + "Bush_3_A_Color1.gltf", 250.0, 1.0, None, {}),
    ("level", "Cartoon Rock", "Flat rock (KayKit Forest)", FOREST + "Rock_3_A_Color1.gltf", 150.0, 1.0, "box", {}),
    ("level", "Cartoon Stacked Rocks", "Stacked rocks (KayKit Forest)", FOREST + "Rock_1_A_Color1.gltf", 200.0, 1.0, "box", {}),
    ("level", "Gold Chest", "Gold chest (KayKit Dungeon)", DUNGEON + "chest_gold.gltf", 50.0, 1.0, "box", {}),
    ("level", "Barrel", "Barrel (KayKit Dungeon)", DUNGEON + "barrel_large.gltf", 50.0, 1.0, "box", {}),
    ("level", "Stacked Crates", "Stacked crates (KayKit Dungeon)", DUNGEON + "crates_stacked.gltf", 60.0, 1.0, "box", {}),
    ("level", "Standing Torch", "Lit torch (KayKit Dungeon)", DUNGEON + "torch_lit.gltf", 100.0, 1.0, None, {}),
    ("level", "Training Target", "Target stand (KayKit Prototype)", PROTOTYPE + "target_stand_A.gltf", 75.0, 1.0, "box", {}),
    ("level", "Goal Flag", "Flag (KayKit Platformer)", PLATFORMER + "green/flag_A_green.gltf", 150.0, 1.0, None, {}),
    ("buildings", "Dungeon Wall", "Wall (KayKit Dungeon)", DUNGEON + "wall.gltf", 50.0, 1.0, "box", {}),
    ("buildings", "Dungeon Pillar", "Pillar (KayKit Dungeon)", DUNGEON + "pillar.gltf", 75.0, 1.0, "box", {}),
    ("buildings", "Prototype Wall", "Wall (KayKit Prototype)", PROTOTYPE + "Wall.gltf", 75.0, 1.0, "box", {}),
    ("characters", "Bloodiron Knight (model)", "Bloodiron knight (Gobkit)", GOBKIT + "human010-pack/BloodironKnight.glb", 60.0, 1.0,
     None, {"animation": "Idle"}),
    ("characters", "Orc Iron Guard (model)", "Orc iron guard (Gobkit)", GOBKIT + "human006-pack/OrcIronGuard.glb", 60.0, 1.0, None,
     {"animation": "Idle"}),
    ("characters", "Orc Archer (model)", "Orc archer (Gobkit)", GOBKIT + "human006-pack/OrcLegionArcher.glb", 60.0, 1.0, None,
     {"animation": "Idle"}),
    ("characters", "Doe (model)", "Doe (Gobkit)", GOBKIT + "animal006-pack/Doe.glb", 30.0, 1.0, None, {"animation": "idle"}),
    ("characters", "Hare (model)", "Hare (Gobkit)", GOBKIT + "animal006-pack/Hare.glb", 15.0, 1.0, None, {"animation": "idle"}),
    ("characters", "Squirrel (model)", "Squirrel (Gobkit)", GOBKIT + "animal006-pack/Squirrel.glb", 12.0, 1.0, None, {"animation": "idle"}),
]
# A trunk collider is this share of the model's width, so characters walk under a crown or beside a lamp's arm
TRUNK_SHARE = 0.25
# The smallest collider side in world units, so a thin fence still blocks
MIN_SIDE = 10.0


def entity_id(prefab, name):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, f"forgeroom/prefab/{prefab}/{name}"))


def transform(scale):
    return {"position": {"x": 0.0, "y": 0.0, "z": 0.0}, "rotation": {"x": 0.0, "y": 0.0, "z": 0.0, "w": 1.0},
            "scale": {"x": scale, "y": scale, "z": scale}}


def collider(kind, model, import_scale):
    """A box around the model (in the part's own units, before its scale), or a narrow one at its centre for a trunk."""
    lo, hi = glb_bounds(ASSETS / model)
    size = [(hi[i] - lo[i]) * import_scale for i in range(3)]
    centre = [(hi[i] + lo[i]) / 2 * import_scale for i in range(3)]
    if kind == "trunk":
        side = max(min(size[0], size[2]) * TRUNK_SHARE, MIN_SIDE)
        size[0] = size[2] = side
        centre[0] = centre[2] = 0.0
    size = [max(round(v, 1), MIN_SIDE) for v in size]
    return {"type": "BoxCollider3DComponent", "enabled": True,
            "data": {"sizeX": size[0], "sizeY": size[1], "sizeZ": size[2], "offsetX": round(centre[0], 1),
                     "offsetY": round(centre[1], 1), "offsetZ": round(centre[2], 1), "trigger": False}}


def prefab(name, part, model, import_scale, scale, kind, extra):
    if not (ASSETS / model).is_file():
        raise SystemExit(f"{name}: {model} is not in assets/")
    root_id = entity_id(name, name)
    data = {"model": model, "importScale": import_scale, "loop": True, "playOnStart": True, "speed": 1.0}
    data.update(extra)
    components = [{"type": "ModelComponent", "enabled": True, "data": data}]
    if kind is not None:
        components.append(collider(kind, model, import_scale))
    return {"schemaVersion": 1, "kind": "prefab", "name": name, "rootId": root_id, "entities": [
        {"id": root_id, "parentId": None, "name": name, "active": True, "transform": transform(1.0), "components": []},
        {"id": entity_id(name, part), "parentId": root_id, "name": part, "active": True, "transform": transform(scale),
         "components": components},
    ]}


def recorded_models():
    manifest = json.loads((ASSETS / "licenses" / "manifest.json").read_text(encoding="utf-8"))
    return {f["path"] for entry in manifest["assets"] for f in entry["files"]}


def palette_entries_of_starter_prefabs(done):
    """Palette entries (group, size, clips) for the Characters and Buildings prefabs this script does not write: the starter set's."""
    for folder in ("characters", "buildings"):
        for path in sorted((ASSETS / "prefabs" / folder).glob("*.prefab")):
            if path in done:
                continue
            prefab_data = json.loads(path.read_text(encoding="utf-8"))
            part = next((e for e in prefab_data["entities"] for c in e["components"] if c["type"] == "ModelComponent"), None)
            if part is None:
                entry = cartoon_palette.earlier_info(folder, path.stem, None, 0.0, 1.0)
            else:
                data = next(c["data"] for c in part["components"] if c["type"] == "ModelComponent")
                entry = cartoon_palette.earlier_info(folder, path.stem, data["model"], data.get("importScale", 100.0),
                                                     part["transform"]["scale"]["x"])
            if entry is not None:
                cartoon_palette.write_palette_entry(path, entry)


def main():
    recorded = recorded_models()
    written = []
    done = set()
    # The hand-listed prefabs first (their palette entry from cartoon_palette.EARLIER), then the cartoon library's, made from its packs
    listed = [(*spec, None) for spec in PREFABS]
    taken = {(spec[0], spec[1]) for spec in PREFABS}
    # ...and the prefabs on disk that this script did not write (its last run's are in library.json), so none is overwritten
    previous = set(json.loads(LIBRARY.read_text(encoding="utf-8"))["libraryOnly"]) if LIBRARY.is_file() else set()
    taken |= {(path.parent.name, path.stem) for path in (ASSETS / "prefabs").glob("*/*.prefab")
              if path.relative_to(ASSETS).as_posix() not in previous}
    listed += cartoon_palette.entries({spec[3] for spec in PREFABS}, taken)
    for folder, name, part, model, import_scale, scale, kind, extra, entry in listed:
        if model not in recorded:
            raise SystemExit(f"{name}: {model} has no licence record in assets/licenses/manifest.json")
        path = ASSETS / "prefabs" / folder / (name + ".prefab")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(prefab(name, part, model, import_scale, scale, kind, extra), indent=2) + "\n", encoding="utf-8")
        written.append(f"prefabs/{folder}/{name}.prefab")
        done.add(path)
        if entry is None and folder in ("characters", "buildings"):
            entry = cartoon_palette.earlier_info(folder, name, model, import_scale, scale)
        if entry is not None:
            cartoon_palette.write_palette_entry(path, entry)
        print("Wrote", path.relative_to(ROOT))
    palette_entries_of_starter_prefabs(done)
    print("Listed", cartoon_palette.write_unsupported(), "unsupported packs in", cartoon_palette.UNSUPPORTED.relative_to(ROOT))
    LIBRARY.write_text(json.dumps({
        "schemaVersion": 1, "kind": "prefab-library",
        "note": "Written by tools/make_library_prefabs.py (PP-4). These palette prefabs are offered from the built-in library and copied "
                "into a project when first placed; StarterPalette.addTo does not copy them into new projects.",
        "libraryOnly": written}, indent=2) + "\n", encoding="utf-8")
    print("Wrote", LIBRARY.relative_to(ROOT))
    print("Thumbnails:", " ".join(f'"{Path(p).stem}"' for p in written))


if __name__ == "__main__":
    main()
