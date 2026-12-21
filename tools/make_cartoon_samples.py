"""Upgrades four existing samples with the cartoon-style CC0 library (KayKit and Gobkit packs imported from assets/cartoon-style/ with
the Asset Library's pack import; see docs/consolidated-urgameforge/reports/cartoon-asset-library-upgrade.md):

- samples/action-rpg-valley-3d.json   Action RPG Valley: the KayKit Knight for the hero, a KayKit crate, a forest of KayKit trees,
                                       bushes and rocks on the valley's terrain, Gobkit deer, hares and a squirrel, and a chest to find.
- samples/action-rpg-iso-25d.json     Action RPG Courtyard: KayKit dungeon walls and corner towers, a pillar, a crate, torches,
                                       barrels, a chest to reach, training targets, orc guards and the KayKit Barbarian for the hero.
- samples/third-person-yard-3d.json   Third-person Yard: KayKit prototype walls with a target wall to reach, crates, targets, barrels
                                       and the KayKit Ranger for the Gunner (its attack is the Shoot clip).
- samples/platformer-profile-3d.json  Platformer Profile 3D: KayKit platforms, a goal flag, a finish sign and the KayKit Rogue for the
                                       Jumper (in place of the Detective Bunny and its playback script).

Gameplay is kept. Every entity the genre profiles or physics use keeps its id, name, transform and colliders; only its Mesh Primitive
stops drawing (enabled false, its size is still there) and a model is added as a child, named so no sample's name rule picks it up. A
hero's model is a child of the character (the Platformer Profile 3D convention) with a Character Animation (TD-121), which plays the
model's Idle, Walk, Run, Jump, Fall, Land, Attack and Death clips by how the character moves; the KayKit heroes carry all of them
(tools/merge_kaykit_clips.py). So the heroes still need no script. Scenery is placed as instances of the library prefabs
(tools/make_library_prefabs.py), exactly as the editor saves a placed prefab, so each piece is a prefab you can select, move and place
more of; every placed piece sits under one Scenery group, so the Outliner opens on what the game is made of.

Each sample also gets one goal (TD-109 scenario rules): a welcome message, an objective, and a trigger area at a landmark that completes
it and wins; the Help Text says the goal and the keys.

Deterministic and re-runnable: every added entity has an id derived from the sample and a key; running the script again first removes
the entities it added, then adds them again. Usage, from the repository root:  python tools/make_cartoon_samples.py
"""
import base64
import json
import math
import struct
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
SAMPLES = ASSETS / "samples"
NAMESPACE = "urgameforge/cartoon-samples"
# 100 scene units are one metre (TD-028); KayKit models are in metres
UNITS_PER_METRE = 100.0
# Gobkit orcs drawn at this import scale stand about 1.5 m tall, the height of the samples' 1.4 m character capsule
CHARACTER_SCALE = 60.0
# The samples' character capsule (radius 30, height 80) reaches 70 units below the character's centre
FEET = -70.0
FOREST = "thirdparty/kaykit/forest-nature-pack/KayKit_Forest_Nature_Pack_1.0_FREE/Assets/gltf/"
DUNGEON = "thirdparty/kaykit/dungeon-pack/KayKit_Dungeon_Pack_1.1_FREE/Assets/gltf/"
PROTOTYPE = "thirdparty/kaykit/prototype-bits/KayKit_Prototype_Bits_1.1_FREE/Assets/gltf/"
PLATFORMER = "thirdparty/kaykit/platformer-pack/KayKit_Platformer_Pack_1.0_FREE/Assets/gltf/"
# KayKit adventurers with the 12 clips merged in by tools/merge_kaykit_clips.py
ADVENTURERS = "thirdparty/kaykit/adventurers-animated/"
# The Character Animation's saved settings (TD-121): its defaults, which suit every genre profile's speeds
ANIMATION_SETTINGS = {"walkSpeed": 160.0, "runSpeed": 400.0, "runFrom": 260.0, "fadeSeconds": 0.15}
# The original hero model the Platformer Profile 3D sample shipped with, replaced by a KayKit hero
BUNNY = "Detective Bunny"
SCALE_OVERRIDES = ["transform/scale/x", "transform/scale/y", "transform/scale/z"]
CREDIT = "Cartoon models: KayKit by Kay Lousberg and Gobkit (CC0)"
# The kinds of placed prefab (their keys are prefab/<kind>/<index>), and the most of one kind or of one wall's pieces in a sample
PREFAB_KINDS = ("tree", "bush", "rock", "animal", "prop", "tower", "building")
MAX_PER_KIND = 200


def yaw(degrees):
    half = math.radians(degrees) / 2
    return {"x": 0.0, "y": math.sin(half), "z": 0.0, "w": math.cos(half)}


def transform(position, turn=0.0, scale=(1.0, 1.0, 1.0)):
    return {"position": dict(zip("xyz", (float(v) for v in position))), "rotation": yaw(turn),
            "scale": dict(zip("xyz", (float(v) for v in scale)))}


def model(path, import_scale, animation=None):
    if not (ASSETS / path).is_file():
        raise SystemExit(f"{path} is not in assets/")
    data = {"model": path, "importScale": import_scale, "loop": True, "playOnStart": True, "speed": 1.0}
    if animation:
        data["animation"] = animation
    return {"type": "ModelComponent", "enabled": True, "data": data}


class Upgrade:
    """The entities added to one sample, with ids derived from the sample and a key."""

    def __init__(self, sample):
        self.sample = sample
        self.added = []

    def uid(self, key):
        return str(uuid.uuid5(uuid.NAMESPACE_URL, f"{NAMESPACE}/{self.sample}/{key}"))

    def child(self, key, parent, name, position, components, turn=0.0, scale=(1.0, 1.0, 1.0)):
        """An entity under `parent` (an entity of the sample, or one added before)."""
        entity = {"id": self.uid(key), "name": name, "active": True, "parentId": parent["id"] if parent else None,
                  "transform": transform(position, turn, scale), "components": components}
        self.added.append(entity)
        return entity

    def look(self, parent, path, import_scale, offset=(0.0, 0.0, 0.0), turn=0.0, scale=(1.0, 1.0, 1.0), name=None):
        """A model drawn in place of `parent`'s Mesh Primitive, which stops drawing but keeps its size for the scripts that read it."""
        for component in parent["components"]:
            if component["type"] == "MeshPrimitiveComponent":
                component["enabled"] = False
        return self.child("look/" + parent["id"], parent, name or parent["name"] + " Look", offset, [model(path, import_scale)], turn,
                          scale)

    def hero(self, character, name, clips=None):
        """The KayKit adventurer `name` for a character controller, turned to face the way the character walks, with a Character
        Animation (TD-121) that plays its clips by how the character moves; `clips` sets a state's clip by hand ({"attack": "Shoot"})."""
        for component in character["components"]:
            if component["type"] == "MeshPrimitiveComponent":
                component["enabled"] = False
        path = ADVENTURERS + name + ".glb"
        settings = ({"clips": dict(sorted(clips.items()))} if clips else {}) | ANIMATION_SETTINGS
        components = [model(path, CHARACTER_SCALE, "Idle"),
                      {"type": "CharacterAnimationComponent", "enabled": True, "data": settings}]
        return self.child("hero/" + character["id"], character, character["name"] + " Look", (0.0, FEET, 0.0), components,
                          turn=180.0)

    def goal(self, scene, hero, objective, welcome, done, area_name, centre, size):
        """One goal for the sample (TD-109): an objective, a welcome message, and a trigger box at `centre` (its base) that completes
        the objective and wins when the hero walks in. Replaces any scenario the sample had (none of the four has its own)."""
        player = self.uid("scenario/player")
        objective_id = self.uid("scenario/objective")
        area = self.child("goal-area", None, area_name, centre, [
            {"type": "BoxCollider3DComponent", "enabled": True,
             "data": {"offsetX": 0.0, "offsetY": size[1] / 2, "offsetZ": 0.0, "trigger": True,
                      "sizeX": float(size[0]), "sizeY": float(size[1]), "sizeZ": float(size[2])}}])
        scene["scenario"] = {
            "version": 1,
            "players": [{"id": player, "name": hero["name"], "color": "#2e7dff", "neutral": False}],
            "objectives": [{"id": objective_id, "text": objective, "initial": "active"}],
            "rules": [
                {"id": self.uid("scenario/welcome"), "name": "Welcome", "enabled": True, "once": True,
                 "when": {"type": "timer", "seconds": 0.5},
                 "then": [{"type": "showMessage", "text": welcome, "seconds": 5.0}]},
                {"id": self.uid("scenario/goal"), "name": "Reach the goal", "enabled": True, "once": True,
                 "when": {"type": "enterArea", "area": area["id"], "who": "player"},
                 "then": [{"type": "completeObjective", "objective": objective_id},
                          {"type": "showMessage", "text": done, "seconds": 5.0},
                          {"type": "endScenario", "result": "victory"}]}]}
        return area

    def group_scenery(self):
        """Puts every placed prefab that stands at the top under one Scenery group at the origin (their places do not change)."""
        group = self.child("scenery", None, "Scenery", (0.0, 0.0, 0.0), [])
        for entity in self.added:
            if entity["parentId"] is None and entity is not group and any(
                    c["type"] == "PrefabInstance" and c["data"].get("root") for c in entity["components"]):
                entity["parentId"] = group["id"]
        # The group first, so its pieces' parent is read before them
        self.added.remove(group)
        self.added.insert(0, group)
        return group

    def remove_earlier(self, scene):
        """Takes out what an earlier run added, whatever it planned: every id this class can derive, and everything under one."""
        keys = ["finish", "scenery", "goal-area"] + [f"prefab/{kind}/{i}" for kind in PREFAB_KINDS for i in range(MAX_PER_KIND)]
        for entity in scene["entities"]:
            keys += ["look/" + entity["id"], "hero/" + entity["id"]] + [f"wall/{entity['id']}/{i}" for i in range(MAX_PER_KIND)]
        removed = {self.uid(key) for key in keys} & {e["id"] for e in scene["entities"]}
        while True:
            under = {e["id"] for e in scene["entities"] if e.get("parentId") in removed} - removed
            if not under:
                break
            removed |= under
        scene["entities"] = [e for e in scene["entities"] if e["id"] not in removed]
        return len(removed)

    def prefab(self, key, prefab_path, name, position, turn=0.0, scale=1.0):
        """A placed library prefab: its root at `position`, its parts under it, each linked by a PrefabInstance (as the editor saves)."""
        prefab = json.loads((ASSETS / prefab_path).read_text(encoding="utf-8"))
        root_id = self.uid("prefab/" + key)
        ids = {prefab["rootId"]: root_id}
        for member in prefab["entities"]:
            if member["id"] != prefab["rootId"]:
                ids[member["id"]] = str(uuid.uuid5(uuid.NAMESPACE_URL, f"{NAMESPACE}/{self.sample}/{root_id}/{member['id']}"))
        link = {"prefab": prefab_path, "sourceId": prefab["rootId"], "root": True,
                "overrides": SCALE_OVERRIDES if scale != 1.0 else [], "knownSourceIds": [e["id"] for e in prefab["entities"]]}
        self.added.append({"id": root_id, "name": name, "active": True, "parentId": None,
                           "transform": transform(position, turn, (scale, scale, scale)),
                           "components": [{"type": "PrefabInstance", "enabled": True, "data": link}]})
        for member in prefab["entities"]:
            if member["id"] == prefab["rootId"]:
                continue
            self.added.append({"id": ids[member["id"]], "name": member["name"], "active": member["active"],
                               "parentId": ids[member["parentId"]], "transform": json.loads(json.dumps(member["transform"])),
                               "components": json.loads(json.dumps(member["components"])) + [
                                   {"type": "PrefabInstance", "enabled": True,
                                    "data": {"prefab": prefab_path, "sourceId": member["id"], "root": False, "overrides": []}}]})


class Terrain:
    """Heights of a .terrain file (its grid is centred on the origin), sampled as the engine does: bilinear in the cell."""

    def __init__(self, path):
        doc = json.loads(path.read_text(encoding="utf-8"))
        self.nx, self.nz, self.cell = doc["resolutionX"], doc["resolutionZ"], doc["cellSize"]
        raw = base64.b64decode(doc["heights"])
        self.heights = struct.unpack(f"<{len(raw) // 4}f", raw)
        self.half_x = (self.nx - 1) * self.cell / 2
        self.half_z = (self.nz - 1) * self.cell / 2

    def height(self, x, z):
        gx = min(max((x + self.half_x) / self.cell, 0.0), self.nx - 1.001)
        gz = min(max((z + self.half_z) / self.cell, 0.0), self.nz - 1.001)
        x0, z0 = int(gx), int(gz)
        fx, fz = gx - x0, gz - z0
        h, n = self.heights, self.nx
        return ((h[z0 * n + x0] * (1 - fx) + h[z0 * n + x0 + 1] * fx) * (1 - fz)
                + (h[(z0 + 1) * n + x0] * (1 - fx) + h[(z0 + 1) * n + x0 + 1] * fx) * fz)


class Random:
    """A small seeded generator (an LCG), so the scatter is the same on every run and every Python."""

    def __init__(self, seed):
        self.state = seed

    def next(self):
        self.state = (self.state * 6364136223846793005 + 1442695040888963407) % (1 << 64)
        return (self.state >> 11) / float(1 << 53)

    def between(self, low, high):
        return low + (high - low) * self.next()


def by_name(scene, name):
    found = [e for e in scene["entities"] if e["name"] == name]
    if len(found) != 1:
        raise SystemExit(f"{scene['name']}: expected one entity named {name!r}, found {len(found)}")
    return found[0]


def set_help(scene, text):
    """Replaces the sample's Help Text with `text`: the goal first, then the keys."""
    for entity in scene["entities"]:
        if entity["name"] == "Help Text":
            for component in entity["components"]:
                if component["type"] == "TextComponent":
                    component["data"]["text"] = text
                    return
    raise SystemExit(f"{scene['name']} has no Help Text")


def scatter(random, count, area, spacing, keep_clear, taken):
    """Up to `count` points in `area` (x0, x1, z0, z1), `spacing` apart and from `taken`, outside every (x, z, radius) of `keep_clear`."""
    points = []
    for _ in range(count * 60):
        if len(points) == count:
            break
        x, z = random.between(area[0], area[1]), random.between(area[2], area[3])
        if any(math.dist((x, z), (cx, cz)) < r for cx, cz, r in keep_clear):
            continue
        if any(math.dist((x, z), p) < spacing for p in taken + points):
            continue
        points.append((x, z))
    taken.extend(points)
    return points


def valley(scene):
    up = Upgrade("action-rpg-valley-3d")
    terrain = Terrain(ASSETS / "terrains" / "Valley.terrain")
    hero = by_name(scene, "Hero")
    up.hero(hero, "Knight")
    # The 120-unit crate: KayKit's 1.5 m crate at 80 units per metre, its base at the bottom of the collider
    up.look(by_name(scene, "Crate"), DUNGEON + "box_large.gltf", 80.0, offset=(0.0, -60.0, 0.0), name="Crate Look")

    # Keep the hero's start, the walk down the valley floor and the existing boulders, crate and animals clear
    start = hero["transform"]["position"]
    # ...and where the follow camera starts, behind the hero, so nothing large fills the first view
    keep = [(start["x"], start["z"], 380.0), (start["x"], start["z"] + 450.0, 520.0)]
    for name in ("Boulder", "Crate", "Ridge Boulder", "Path Boulder", "Valley Rabbit", "Valley Fox"):
        p = by_name(scene, name)["transform"]["position"]
        keep.append((p["x"], p["z"], 220.0))
    path = [(0.0, z, 260.0) for z in range(-2400, 1800, 150)]
    # Medieval village buildings on the valley slopes (clear of the hero's start, camera and central path)
    buildings = [
        ("Medieval House A (Blue)", "Valley Cottage 1", (-1180.0, -420.0), 35.0),
        ("Medieval Tavern (Blue)", "Valley Tavern", (1120.0, -760.0), -40.0),
        ("Medieval Tower A (Blue)", "Valley Watchtower", (-1040.0, -1480.0), 20.0),
        ("Medieval Windmill (Blue)", "Valley Windmill", (1260.0, -1580.0), -25.0),
    ]
    for i, (prefab, name, (x, z), turn) in enumerate(buildings):
        keep.append((x, z, 360.0))
        up.prefab(f"building/{i}", f"prefabs/buildings/{prefab}.prefab", name, (x, terrain.height(x, z) - 10.0, z), turn=turn)
    random = Random(20261211)
    taken = []
    trees = scatter(random, 26, (-2300, 2300, -2400, 1900), 330.0, keep + path, taken)
    kinds = ["prefabs/level/Cartoon Oak.prefab", "prefabs/level/Cartoon Pine.prefab", "prefabs/level/Cartoon Umbrella Tree.prefab",
             "prefabs/level/Cartoon Pine.prefab", "prefabs/level/Cartoon Oak.prefab", "prefabs/level/Cartoon Bare Tree.prefab"]
    for i, (x, z) in enumerate(trees):
        prefab = kinds[i % len(kinds)]
        # Trees stand 10 units into the ground so a root never floats over a slope
        up.prefab(f"tree/{i}", prefab, f"{Path(prefab).stem.replace('Cartoon ', '')} {i + 1}", (x, terrain.height(x, z) - 10.0, z),
                  turn=random.between(0, 360), scale=round(random.between(0.85, 1.2), 3))
    bushes = scatter(random, 18, (-2000, 2000, -2200, 1900), 180.0, keep, taken)
    for i, (x, z) in enumerate(bushes):
        prefab = "prefabs/level/Cartoon Bush.prefab" if i % 3 else "prefabs/level/Cartoon Wide Bush.prefab"
        up.prefab(f"bush/{i}", prefab, f"Bush {i + 1}", (x, terrain.height(x, z) - 4.0, z), turn=random.between(0, 360),
                  scale=round(random.between(0.8, 1.3), 3))
    rocks = scatter(random, 7, (-1900, 1900, -2200, 1700), 260.0, keep + path, taken)
    # Flat rocks only: KayKit's stacked rocks read as grey boxes on the open grass (they stay in the library for walls and ruins)
    for i, (x, z) in enumerate(rocks):
        up.prefab(f"rock/{i}", "prefabs/level/Cartoon Rock.prefab", f"Rock {i + 1}", (x, terrain.height(x, z) - 8.0, z),
                  turn=random.between(0, 360), scale=round(random.between(0.9, 1.4), 3))
    animals = [("Doe (model)", "Doe", (-620.0, 420.0), 210.0), ("Doe (model)", "Doe", (-760.0, 300.0), 160.0),
               ("Hare (model)", "Hare", (560.0, 760.0), 250.0), ("Hare (model)", "Hare", (-380.0, 1180.0), 120.0),
               ("Squirrel (model)", "Squirrel", (700.0, 380.0), 300.0)]
    for i, (prefab, name, (x, z), turn) in enumerate(animals):
        up.prefab(f"animal/{i}", f"prefabs/characters/{prefab}.prefab", f"Valley {name} {i + 1}", (x, terrain.height(x, z), z), turn=turn)
    # The goal: a chest at the far end of the valley floor, on the path kept clear of trees
    chest = (0.0, terrain.height(0.0, -1800.0), -1800.0)
    up.prefab("prop/0", "prefabs/level/Gold Chest.prefab", "Valley Chest", chest)
    up.goal(scene, hero, "Find the chest at the far end of the valley", "Walk down the valley and find the chest at its far end.",
            "You found the chest!", "Chest Area", chest, (400.0, 240.0, 400.0))
    set_help(scene, "Goal: find the chest at the far end of the valley. WASD or the arrows run (hold Shift to walk), Space jumps, "
             "F attacks, Q and E turn the camera.")
    up.group_scenery()
    return up


def wall_run(up, wall, path, import_scale, along_x, length, segment, thickness_visual, inward, height):
    """Wall pieces along a wall entity (its centre at half its height): `inward` moves them to the courtyard side of the collider."""
    count = max(1, round(length / segment))
    step = length / count
    stretch = step / segment
    for i in range(count):
        offset = -length / 2 + step * (i + 0.5)
        inset = inward * thickness_visual
        position = (offset, -height / 2, inset) if along_x else (inset, -height / 2, offset)
        up.child(f"wall/{wall['id']}/{i}", wall, f"{wall['name']} Piece {i + 1}", position, [model(path, import_scale)],
                 turn=0.0 if along_x else 90.0, scale=(stretch, 1.0, 1.0))
    for component in wall["components"]:
        if component["type"] == "MeshPrimitiveComponent":
            component["enabled"] = False


def courtyard(scene):
    up = Upgrade("action-rpg-iso-25d")
    hero = by_name(scene, "Hero")
    up.hero(hero, "Barbarian")
    # Walls 200 high and 100 thick: KayKit's 4 m dungeon wall at 50 units per metre is 200 by 200 by 50, set against the inner face
    wall = DUNGEON + "wall.gltf"
    wall_run(up, by_name(scene, "North Wall"), wall, 50.0, True, 2600.0, 200.0, 25.0, 1, 200.0)
    wall_run(up, by_name(scene, "South Wall"), wall, 50.0, True, 2600.0, 200.0, 25.0, -1, 200.0)
    wall_run(up, by_name(scene, "East Wall"), wall, 50.0, False, 3000.0, 200.0, 25.0, -1, 200.0)
    wall_run(up, by_name(scene, "West Wall"), wall, 50.0, False, 3000.0, 200.0, 25.0, 1, 200.0)
    for i, (x, z) in enumerate([(1000.0, -1500.0), (1000.0, 1500.0), (-1500.0, -1500.0), (-1500.0, 1500.0)]):
        up.prefab(f"tower/{i}", "prefabs/buildings/Dungeon Pillar.prefab", f"Corner Tower {i + 1}", (x, 0.0, z))
    # The 140 x 300 x 140 pillar: KayKit's 1.5 x 4 x 1.5 m pillar, stretched to the collider
    up.look(by_name(scene, "Pillar"), DUNGEON + "pillar.gltf", 100.0, offset=(0.0, -150.0, 0.0), scale=(0.933, 0.75, 0.933))
    up.look(by_name(scene, "Crate"), DUNGEON + "box_large.gltf", 80.0, offset=(0.0, -60.0, 0.0))
    props = [
        ("prefabs/level/Standing Torch.prefab", "Torch 1", (-1380.0, 40.0, -1380.0), 0.0),
        ("prefabs/level/Standing Torch.prefab", "Torch 2", (880.0, 40.0, -1380.0), 0.0),
        ("prefabs/level/Standing Torch.prefab", "Torch 3", (-1380.0, 40.0, 1380.0), 0.0),
        ("prefabs/level/Standing Torch.prefab", "Torch 4", (880.0, 40.0, 1380.0), 0.0),
        ("prefabs/level/Gold Chest.prefab", "Treasure Chest", (720.0, 0.0, -1330.0), 0.0),
        ("prefabs/level/Barrel.prefab", "Barrel 1", (860.0, 0.0, -1150.0), 30.0),
        ("prefabs/level/Barrel.prefab", "Barrel 2", (860.0, 0.0, -1020.0), 75.0),
        ("prefabs/level/Stacked Crates.prefab", "Supply Crates 1", (-1340.0, 0.0, -300.0), 90.0),
        ("prefabs/level/Stacked Crates.prefab", "Supply Crates 2", (-1340.0, 0.0, -100.0), 80.0),
        ("prefabs/level/Training Target.prefab", "Training Target 1", (-120.0, 0.0, 420.0), 200.0),
        ("prefabs/level/Training Target.prefab", "Training Target 2", (-520.0, 0.0, 300.0), 160.0),
        ("prefabs/characters/Orc Iron Guard (model).prefab", "Gate Guard 1", (-200.0, 0.0, -1350.0), 0.0),
        ("prefabs/characters/Orc Iron Guard (model).prefab", "Gate Guard 2", (200.0, 0.0, -1350.0), 0.0),
        ("prefabs/characters/Orc Archer (model).prefab", "Archer on Watch", (720.0, 0.0, 900.0), 230.0),
        ("prefabs/level/Cartoon Oak.prefab", "Courtyard Oak 1", (-1280.0, 0.0, 1220.0), 40.0),
        ("prefabs/level/Cartoon Oak.prefab", "Courtyard Oak 2", (760.0, 0.0, 1240.0), 170.0),
        ("prefabs/level/Cartoon Bush.prefab", "Courtyard Bush 1", (-1060.0, 0.0, 1340.0), 0.0),
        ("prefabs/level/Cartoon Bush.prefab", "Courtyard Bush 2", (520.0, 0.0, 1350.0), 90.0),
        ("prefabs/level/Cartoon Wide Bush.prefab", "Courtyard Bush 3", (-1360.0, 0.0, 900.0), 45.0),
    ]
    for i, (prefab, name, position, turn) in enumerate(props):
        up.prefab(f"prop/{i}", prefab, name, position, turn=turn)
    up.goal(scene, hero, "Reach the treasure chest", "Find the treasure chest!",
            "The treasure is yours!", "Treasure Area", (720.0, 0.0, -1330.0), (360.0, 240.0, 300.0))
    set_help(scene, "Goal: reach the treasure chest by the far wall. WASD or the arrows run (hold Shift to walk), Space jumps, "
             "F attacks.")
    # The goal's objective line is drawn at the top left; the credits move to the top right so the two do not overlap
    for component in by_name(scene, "Asset Credits")["components"]:
        if component["type"] == "TextComponent":
            component["data"].update({"anchor": "TOP_RIGHT", "offsetX": -16.0})
    up.group_scenery()
    return up


def yard(scene):
    up = Upgrade("third-person-yard-3d")
    gunner = by_name(scene, "Gunner")
    # The Ranger's attack is its Shoot clip, so F shoots with the bow pose as well as the genre's shot
    up.hero(gunner, "Ranger", {"attack": "Shoot"})
    # Walls 300 high and 100 thick: KayKit's 4 m prototype wall at 75 units per metre, the north one with a target wall in the middle
    wall, target_wall = PROTOTYPE + "Wall.gltf", PROTOTYPE + "Wall_Target.gltf"
    north = by_name(scene, "North Wall")
    wall_run(up, north, wall, 75.0, True, 2400.0, 300.0, 20.0, 1, 300.0)
    for piece in up.added:
        if piece["parentId"] == north["id"] and piece["name"].endswith(("Piece 4", "Piece 5")):
            piece["components"] = [model(target_wall, 75.0)]
    wall_run(up, by_name(scene, "South Wall"), wall, 75.0, True, 2400.0, 300.0, 20.0, -1, 300.0)
    wall_run(up, by_name(scene, "East Wall"), wall, 75.0, False, 2500.0, 300.0, 20.0, -1, 300.0)
    wall_run(up, by_name(scene, "West Wall"), wall, 75.0, False, 2500.0, 300.0, 20.0, 1, 300.0)
    for name in ("Crate Left", "Crate Middle", "Crate Right"):
        up.look(by_name(scene, name), DUNGEON + "box_large.gltf", 80.0, offset=(0.0, -60.0, 0.0))
    props = [
        ("prefabs/level/Training Target.prefab", "Target 1", (-650.0, 0.0, -1130.0), 180.0),
        ("prefabs/level/Training Target.prefab", "Target 2", (650.0, 0.0, -1130.0), 180.0),
        ("prefabs/level/Barrel.prefab", "Barrel 1", (-1080.0, 0.0, -1180.0), 20.0),
        ("prefabs/level/Barrel.prefab", "Barrel 2", (-960.0, 0.0, -1190.0), 70.0),
        ("prefabs/level/Barrel.prefab", "Barrel 3", (1080.0, 0.0, 1180.0), 10.0),
        ("prefabs/level/Stacked Crates.prefab", "Stacked Crates 1", (1060.0, 0.0, -1160.0), 0.0),
        ("prefabs/level/Stacked Crates.prefab", "Stacked Crates 2", (-1060.0, 0.0, 1160.0), 90.0),
        ("prefabs/level/Standing Torch.prefab", "Lamp 1", (-1120.0, 40.0, 0.0), 0.0),
        ("prefabs/level/Standing Torch.prefab", "Lamp 2", (1120.0, 40.0, 0.0), 0.0),
    ]
    for i, (prefab, name, position, turn) in enumerate(props):
        up.prefab(f"prop/{i}", prefab, name, position, turn=turn)
    up.goal(scene, gunner, "Reach the target range", "Walk up to the target wall at the far end of the yard.",
            "You reached the target range!", "Target Range Area", (0.0, 0.0, -1100.0), (1000.0, 240.0, 300.0))
    set_help(scene, "Goal: reach the target range at the north wall. Q and E turn, W and S walk, A and D step sideways (hold Shift "
             "to go slower), Space jumps, F or Ctrl shoots straight ahead.")
    up.group_scenery()
    return up


def platformer(scene):
    up = Upgrade("platformer-profile-3d")
    # KayKit platforms are 1 m thick with their base at the origin; the colliders are 80 thick, centred on the entity
    up.look(by_name(scene, "Start Platform"), PLATFORMER + "green/platform_6x6x1_green.gltf", 100.0, offset=(0.0, -40.0, 0.0),
            scale=(1.0, 0.8, 1.0))
    for name, colour in (("Stone 1", "blue"), ("Stone 2", "yellow"), ("Stone 3", "red")):
        up.look(by_name(scene, name), PLATFORMER + f"{colour}/platform_4x4x1_{colour}.gltf", 100.0, offset=(0.0, -40.0, 0.0),
                scale=(0.75, 0.8, 0.75))
    up.look(by_name(scene, "Goal Platform"), PLATFORMER + "yellow/platform_6x6x1_yellow.gltf", 100.0, offset=(0.0, -40.0, 0.0),
            scale=(1.0, 0.8, 1.0))
    # The flag pole (300 high, centred) and its cloth become one KayKit flag, its cloth turned to fly to the right as before
    flag = by_name(scene, "Flag")
    for component in flag["components"]:
        if component["type"] == "MeshPrimitiveComponent":
            component["enabled"] = False
    up.look(by_name(scene, "Flag Pole"), PLATFORMER + "green/flag_A_green.gltf", 150.0, offset=(0.0, -150.0, 0.0), turn=-90.0,
            name="Goal Flag Look")
    goal = by_name(scene, "Goal Platform")["transform"]["position"]
    up.child("finish", None, "Finish Sign", (goal["x"], goal["y"] + 40.0, goal["z"] + 240.0),
             [model(PLATFORMER + "neutral/signage_finish.gltf", 90.0)])
    # The Jumper's original bunny model (and its playback script) gives way to a KayKit hero with every clip a platformer needs
    jumper = by_name(scene, "Jumper")
    scene["entities"] = [e for e in scene["entities"] if not (e["name"] == BUNNY and e.get("parentId") == jumper["id"])]
    up.hero(jumper, "Rogue")
    # The goal platform's top: 40 above its centre
    up.goal(scene, jumper, "Reach the flag", "Jump across the stones to the flag on the far platform.", "You reached the flag!",
            "Flag Area", (goal["x"], goal["y"] + 40.0, goal["z"]), (500.0, 240.0, 500.0))
    set_help(scene, "Goal: jump across the stones to the flag. WASD or the arrows run (hold Shift to walk), Space jumps, F attacks, "
             "Q and E turn the camera. Falling off ends your run and returns you to the start.")
    return up


def first_person_range(scene):
    up = Upgrade("first-person-range-3d")
    # Walls 300 high and 100 thick: KayKit's 4 m prototype wall at 75 units per metre, matching third-person-yard-3d
    wall = PROTOTYPE + "Wall.gltf"
    wall_run(up, by_name(scene, "North Wall"), wall, 75.0, True, 2400.0, 300.0, 20.0, 1, 300.0)
    wall_run(up, by_name(scene, "South Wall"), wall, 75.0, True, 2400.0, 300.0, 20.0, -1, 300.0)
    wall_run(up, by_name(scene, "East Wall"), wall, 75.0, False, 2500.0, 300.0, 20.0, -1, 300.0)
    wall_run(up, by_name(scene, "West Wall"), wall, 75.0, False, 2500.0, 300.0, 20.0, 1, 300.0)
    # The three 80x80x80 dynamic crates on the shelf: KayKit's 1.5 m crate at 53.3 units per metre, base at -40
    for name in ("Crate Left", "Crate Middle", "Crate Right"):
        up.look(by_name(scene, name), DUNGEON + "box_large.gltf", 53.3, offset=(0.0, -40.0, 0.0))
    # Linked library props along the flanks (clear of the shelf and firing lane) and city buildings beyond the perimeter
    props = [
        ("prefabs/level/Training Target.prefab", "Range Target Left", (-760.0, 0.0, -780.0), 155.0),
        ("prefabs/level/Training Target.prefab", "Range Target Right", (760.0, 0.0, -780.0), 205.0),
        ("prefabs/level/Barrel.prefab", "Range Barrel 1", (-1020.0, 0.0, -420.0), 25.0),
        ("prefabs/level/Barrel.prefab", "Range Barrel 2", (-1020.0, 0.0, -280.0), 80.0),
        ("prefabs/level/Stacked Crates.prefab", "Range Supply Crates 1", (1000.0, 0.0, -340.0), 0.0),
        ("prefabs/level/Stacked Crates.prefab", "Range Supply Crates 2", (-1000.0, 0.0, 420.0), 90.0),
        ("prefabs/level/Standing Torch.prefab", "Range Lamp 1", (-1080.0, 40.0, 0.0), 0.0),
        ("prefabs/level/Standing Torch.prefab", "Range Lamp 2", (1080.0, 40.0, 0.0), 0.0),
    ]
    for i, (prefab, name, position, turn) in enumerate(props):
        up.prefab(f"prop/{i}", prefab, name, position, turn=turn)
    buildings = [
        ("City Building A", "Skyline Building West", (-1900.0, 0.0, -1800.0), 15.0),
        ("City Building B", "Skyline Building East", (1850.0, 0.0, -1950.0), -20.0),
        ("Water Tower", "Skyline Water Tower", (-1750.0, 0.0, -500.0), 0.0),
    ]
    for i, (prefab, name, position, turn) in enumerate(buildings):
        up.prefab(f"building/{i}", f"prefabs/buildings/{prefab}.prefab", name, position, turn=turn)
    up.group_scenery()
    return up


SAMPLES_TO_UPGRADE = {
    "action-rpg-valley-3d.json": valley,
    "action-rpg-iso-25d.json": courtyard,
    "third-person-yard-3d.json": yard,
    "platformer-profile-3d.json": platformer,
    "first-person-range-3d.json": first_person_range,
}


def credit(scene):
    """Adds the courtesy credit to a sample's Asset Credits text, once (KayKit and Gobkit are CC0: credit is welcome, not required)."""
    for entity in scene["entities"]:
        if entity["name"] == "Asset Credits":
            for component in entity["components"]:
                if component["type"] == "TextComponent" and CREDIT not in component["data"]["text"]:
                    lines = component["data"]["text"].split("\n")
                    component["data"]["text"] = "\n".join(lines[:1] + [CREDIT] + lines[1:])


def main():
    for file_name, build in SAMPLES_TO_UPGRADE.items():
        path = SAMPLES / file_name
        text = path.read_text(encoding="utf-8")
        # Keep the file's own ending (one sample has no final newline), so the diff shows only the upgrade
        ending = "\n" if text.endswith("\n") else ""
        scene = json.loads(text)
        # Take out what an earlier run added, then build on the sample as it was
        Upgrade(file_name[:-len(".json")]).remove_earlier(scene)
        upgrade = build(scene)
        scene["entities"].extend(upgrade.added)
        credit(scene)
        path.write_text(json.dumps(scene, indent=2, ensure_ascii=False) + ending, encoding="utf-8", newline="\n")
        print(f"Wrote {path.relative_to(ROOT)}: {len(upgrade.added)} entities added, {len(scene['entities'])} in all")


if __name__ == "__main__":
    main()
