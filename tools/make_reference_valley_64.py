"""
Generates the original V07 Editable 64x64 Reference Valley terrain and playable sample scene:
  - assets/terrains/ReferenceValley64.terrain (65x65 vertices = 64x64 logical cells, cellSize=80.0, 6 paint layers, default V03 PBR materials)
  - assets/samples/reference-valley-64-3d.json (Action RPG + 3D, scenario players/rules, V03-V06 integrated)

Uses only verified CC0-1.0 / original assets already present in assets/.
"""
import base64
import json
import math
import os
import struct
import uuid

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TERRAIN_OUT = os.path.join(REPO, "assets", "terrains", "ReferenceValley64.terrain")
SCENE_OUT = os.path.join(REPO, "assets", "samples", "reference-valley-64-3d.json")

RES_X = 65
RES_Z = 65
CELL = 80.0
HALF_X = (RES_X - 1) * CELL * 0.5  # 2560.0
HALF_Z = (RES_Z - 1) * CELL * 0.5  # 2560.0
LAKE_Y = 60.0


def clamp(v, lo, hi):
    return lo if v < lo else (hi if v > hi else v)


def smoothstep(edge0, edge1, x):
    t = clamp((x - edge0) / (edge1 - edge0), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def gauss(x, z, cx, cz, rx, rz):
    dx = (x - cx) / rx
    dz = (z - cz) / rz
    return math.exp(-0.5 * (dx * dx + dz * dz))


def fbm(x, z):
    # Deterministic gentle organic modulation (no external dependencies)
    v = 0.0
    v += 0.50 * math.sin(x * 0.0021 + 0.4) * math.cos(z * 0.0019 - 0.7)
    v += 0.30 * math.sin((x + z) * 0.0037 - 1.1) * math.cos((x - z) * 0.0031 + 0.5)
    v += 0.20 * math.sin(x * 0.0067 - 2.0) * math.sin(z * 0.0073 + 1.3)
    return v


def dist_to_segment(px, pz, ax, az, bx, bz):
    vx, vz = bx - ax, bz - az
    wx, wz = px - ax, pz - az
    c1 = vx * wx + vz * wz
    if c1 <= 0.0:
        return math.hypot(px - ax, pz - az)
    c2 = vx * vx + vz * vz
    if c2 <= c1:
        return math.hypot(px - bx, pz - bz)
    t = c1 / c2
    return math.hypot(px - (ax + t * vx), pz - (az + t * vz))


# Winding village dirt path polyline from SW forest -> village cottages -> well -> waterfall overlook
PATH_POINTS = [
    (-1480.0, 1520.0),
    (-1120.0, 1080.0),
    (-860.0, 680.0),
    (-620.0, 380.0),
    (-340.0, 180.0),
    (-240.0, -60.0),
    (-140.0, -340.0),
]


def path_distance(x, z):
    best = 1e9
    for i in range(len(PATH_POINTS) - 1):
        ax, az = PATH_POINTS[i]
        bx, bz = PATH_POINTS[i + 1]
        d = dist_to_segment(x, z, ax, az, bx, bz)
        if d < best:
            best = d
    return best


def compute_terrain():
    heights = [0.0] * (RES_X * RES_Z)
    # Surface paint layers order: 0=GRASS, 1=SAND, 2=SNOW, 3=GRAVEL, 4=ROCK, 5=DIRT
    weights = bytearray(RES_X * RES_Z * 6)

    for iz in range(RES_Z):
        z = iz * CELL - HALF_Z
        for ix in range(RES_X):
            x = ix * CELL - HALF_X

            # Base sunlit rolling valley meadow
            h = 132.0 + 18.0 * fbm(x, z)

            # 1. Northwest snow-capped alpine mountain massif
            m1 = 620.0 * gauss(x, z, -1720.0, -1680.0, 620.0, 560.0)
            m2 = 510.0 * gauss(x, z, -1120.0, -1860.0, 520.0, 480.0)
            m3 = 420.0 * gauss(x, z, -2080.0, -1040.0, 540.0, 520.0)
            ridge_noise = (1.0 + 0.22 * math.sin(x * 0.008) * math.cos(z * 0.008))
            h += (m1 + m2 + m3) * ridge_noise

            # 2. Northeast rocky cliff plateau feeding the waterfall
            plateau_mask = smoothstep(80.0, 620.0, x) * smoothstep(-320.0, -760.0, z)
            plateau_h = 260.0 * plateau_mask + 85.0 * gauss(x, z, 1520.0, -1480.0, 760.0, 640.0)
            # Carve upper stream channel flowing south to the waterfall lip (x=840, z=-520)
            stream_carve = 52.0 * math.exp(-((x - 840.0) / 145.0) ** 2) * smoothstep(-380.0, -780.0, z)
            h += plateau_h - stream_carve

            # 3. Gentle village meadow flattening (center-left) so cottages & roads sit cleanly
            village_flat = gauss(x, z, -760.0, 260.0, 560.0, 480.0)
            h = h * (1.0 - 0.65 * village_flat) + 128.0 * (0.65 * village_flat)

            # 4. Southwest & South forested framing hills
            h += 115.0 * gauss(x, z, -1860.0, 1560.0, 760.0, 640.0)
            h += 85.0 * gauss(x, z, -720.0, 2020.0, 820.0, 520.0)
            h += 120.0 * gauss(x, z, 1980.0, 1460.0, 680.0, 760.0)
            h += 140.0 * gauss(x, z, 2120.0, 120.0, 520.0, 840.0)

            # 5. Deep carved valley lake basin (center-right / SE)
            lake_main = gauss(x, z, 580.0, 540.0, 660.0, 620.0)
            lake_north = gauss(x, z, 780.0, -120.0, 420.0, 390.0)
            lake_cove = gauss(x, z, 1120.0, 860.0, 420.0, 360.0)
            lake_depth = clamp(lake_main + 0.78 * lake_north + 0.55 * lake_cove, 0.0, 1.25)
            h -= 225.0 * smoothstep(0.18, 0.92, lake_depth)

            # 6. Central rocky tree-topped island rising cleanly above LAKE_Y=60
            island = gauss(x, z, 620.0, 560.0, 195.0, 185.0)
            h += 215.0 * smoothstep(0.14, 0.88, island)

            # Slight waterfall plunge pool deepening right below (840, -490)
            plunge = gauss(x, z, 840.0, -340.0, 220.0, 210.0)
            h -= 85.0 * plunge

            idx = iz * RES_X + ix
            heights[idx] = round(h, 3)

    # Compute slopes and assign 6-layer PBR paint weights
    for iz in range(RES_Z):
        z = iz * CELL - HALF_Z
        for ix in range(RES_X):
            x = ix * CELL - HALF_X
            idx = iz * RES_X + ix
            h = heights[idx]
            hL = heights[iz * RES_X + max(0, ix - 1)]
            hR = heights[iz * RES_X + min(RES_X - 1, ix + 1)]
            hD = heights[max(0, iz - 1) * RES_X + ix]
            hU = heights[min(RES_Z - 1, iz + 1) * RES_X + ix]
            dx = (hR - hL) / (2.0 * CELL)
            dz = (hU - hD) / (2.0 * CELL)
            slope = math.hypot(dx, dz)

            # Layer weights: 0=GRASS, 1=SAND, 2=SNOW, 3=GRAVEL, 4=ROCK, 5=DIRT
            w_grass = 0.75
            w_sand = 0.0
            w_snow = 0.0
            w_gravel = 0.0
            w_rock = 0.0
            w_dirt = 0.0

            # Sandy/gravel shoreline band around lake and island
            if h < LAKE_Y + 34.0:
                shore_t = 1.0 - smoothstep(LAKE_Y + 4.0, LAKE_Y + 34.0, h)
                w_sand += 1.35 * shore_t
                w_gravel += 0.35 * shore_t
                w_grass *= (1.0 - 0.85 * shore_t)

            # Winding village dirt & gravel path (staying above water)
            d_path = path_distance(x, z)
            if d_path < 135.0 and h > LAKE_Y + 12.0:
                p_t = 1.0 - smoothstep(42.0, 135.0, d_path)
                w_dirt += 1.55 * p_t
                w_gravel += 0.35 * p_t
                w_grass *= (1.0 - 0.85 * p_t)

            # Steep slopes & cliffs -> Rock
            if slope > 0.38:
                r_t = smoothstep(0.38, 0.82, slope)
                w_rock += 2.2 * r_t
                w_grass *= (1.0 - 0.9 * r_t)

            # High alpine peaks -> Snow
            if h > 410.0:
                s_t = smoothstep(410.0, 540.0, h)
                w_snow += 2.6 * s_t
                w_grass *= (1.0 - s_t)
                w_rock *= (1.0 - 0.45 * s_t)

            # Normalize to byte weights summing to 255
            raw = [w_grass, w_sand, w_snow, w_gravel, w_rock, w_dirt]
            total = sum(raw)
            if total <= 1e-6:
                raw = [1.0, 0.0, 0.0, 0.0, 0.0, 0.0]
                total = 1.0
            b_vals = [int(round(255.0 * w / total)) for w in raw]
            diff = 255 - sum(b_vals)
            max_i = max(range(6), key=lambda k: b_vals[k])
            b_vals[max_i] = clamp(b_vals[max_i] + diff, 0, 255)
            base = idx * 6
            for k in range(6):
                weights[base + k] = b_vals[k]

    return heights, weights


def height_at(heights, x, z):
    gx = clamp((x + HALF_X) / CELL, 0.0, RES_X - 1.001)
    gz = clamp((z + HALF_Z) / CELL, 0.0, RES_Z - 1.001)
    x0, z0 = int(gx), int(gz)
    fx, fz = gx - x0, gz - z0
    h00 = heights[z0 * RES_X + x0]
    h10 = heights[z0 * RES_X + x0 + 1]
    h01 = heights[(z0 + 1) * RES_X + x0]
    h11 = heights[(z0 + 1) * RES_X + x0 + 1]
    return (h00 * (1.0 - fx) + h10 * fx) * (1.0 - fz) + (h01 * (1.0 - fx) + h11 * fx) * fz


def write_terrain_file(heights, weights):
    os.makedirs(os.path.dirname(TERRAIN_OUT), exist_ok=True)
    h_bytes = struct.pack(f"<{len(heights)}f", *heights)
    doc = {
        "version": 1,
        "name": "ReferenceValley64",
        "resolutionX": RES_X,
        "resolutionZ": RES_Z,
        "cellSize": CELL,
        "heights": base64.b64encode(h_bytes).decode("ascii"),
        "layerCount": 6,
        "layers": base64.b64encode(bytes(weights)).decode("ascii"),
        # No "materials" block: the valley uses the V03 default PBR terrain materials (TerrainMaterialConfig.DEFAULT).
        # The block only has the fields TerrainIO reads (worldTileSize, triplanarSharpness, normalStrength,
        # slopeRockStart, slopeRockFull, layers); per-surface entries are not part of the format and would be dropped on save.
    }
    with open(TERRAIN_OUT, "w", encoding="utf-8", newline="\n") as f:
        json.dump(doc, f, indent=2)
        f.write("\n")
    print(f"Wrote {TERRAIN_OUT} ({RES_X}x{RES_Z} vertices = {RES_X-1}x{RES_Z-1} cells)")


def det_uuid(key):
    return str(uuid.uuid5(uuid.NAMESPACE_DNS, "urgameforge.v07.refvalley64." + key))


def yaw_quat(deg):
    rad = math.radians(deg) * 0.5
    return {"x": 0.0, "y": round(math.sin(rad), 6), "z": 0.0, "w": round(math.cos(rad), 6)}


def entity(uid_key, name, pos, rot=None, scale=1.0, comps=None, parent_id=None):
    if isinstance(scale, (int, float)):
        s = {"x": float(scale), "y": float(scale), "z": float(scale)}
    else:
        s = {"x": float(scale[0]), "y": float(scale[1]), "z": float(scale[2])}
    return {
        "id": det_uuid(uid_key),
        "name": name,
        "active": True,
        "parentId": parent_id,
        "transform": {
            "position": {"x": round(float(pos[0]), 3), "y": round(float(pos[1]), 3), "z": round(float(pos[2]), 3)},
            "rotation": rot if rot else {"x": 0.0, "y": 0.0, "z": 0.0, "w": 1.0},
            "scale": s,
        },
        "components": comps or [],
    }


def model_comp(path, import_scale=100.0, cast_shadows=True, receive_shadows=True):
    return {
        "type": "ModelComponent",
        "enabled": True,
        "data": {
            "model": path,
            "importScale": float(import_scale),
            # The desktop serializer's defaults, written out so a desktop load and save changes nothing (V07-002)
            "loop": True,
            "playOnStart": True,
            "speed": 1.0,
            "castShadows": cast_shadows,
            "receiveShadows": receive_shadows,
        },
    }


def box_collider(sx, sy, sz, oy=None, trigger=False):
    return {
        "type": "BoxCollider3DComponent",
        "enabled": True,
        "data": {
            "sizeX": float(sx), "sizeY": float(sy), "sizeZ": float(sz),
            "offsetX": 0.0, "offsetY": float(sy * 0.5 if oy is None else oy), "offsetZ": 0.0,
            "trigger": bool(trigger),
        },
    }


def camera_looking_at(uid_key, pos, target, fov=48.0):
    dx, dy, dz = target[0] - pos[0], target[1] - pos[1], target[2] - pos[2]
    horiz = math.hypot(dx, dz)
    yaw = math.atan2(-dx, -dz)
    pitch = math.atan2(dy, max(1e-4, horiz))
    cy, sy = math.cos(yaw * 0.5), math.sin(yaw * 0.5)
    cp, sp = math.cos(pitch * 0.5), math.sin(pitch * 0.5)
    rot = {
        "x": round(cy * sp, 6),
        "y": round(sy * cp, 6),
        "z": round(-sy * sp, 6),
        "w": round(cy * cp, 6),
    }
    return entity(uid_key, "Main Camera", pos, rot=rot, comps=[{
        "type": "CameraComponent",
        "enabled": True,
        "data": {
            "projection": "PERSPECTIVE",
            "fieldOfView": float(fov),
            "nearPlane": 10.0,
            "farPlane": 45000.0,
            "orthographicHeight": 720.0,
        },
    }])


KN = "thirdparty/kenney/nature-kit/Models/GLTF format/"
KB = "thirdparty/kenney/building-kit/Models/GLB format/"
PH = "models/thirdparty/polyhaven/"

QUIVER_TREE = PH + "quiver_tree_01/quiver_tree_01_1k.gltf"
ROOIBOS_BUSH = PH + "wild_rooibos_bush/wild_rooibos_bush_1k.gltf"
FERN_02 = PH + "fern_02/fern_02_1k.gltf"
GRASS_MED = PH + "grass_medium_01/grass_medium_01_1k.gltf"
NAMA_BOULDER = PH + "namaqualand_boulder_02/namaqualand_boulder_02_1k.gltf"
NAMA_CLIFF = PH + "namaqualand_cliff_01/namaqualand_cliff_01_1k.gltf"
ROCK_07 = PH + "rock_07/rock_07_1k.gltf"
STREET_LAMP = PH + "street_lamp_01/street_lamp_01_1k.gltf"
WOOD_BENCH = PH + "painted_wooden_bench/painted_wooden_bench_1k.gltf"
FIRE_PIT = PH + "stone_fire_pit/stone_fire_pit_1k.gltf"


def place_ground(ents, heights, key, name, path, x, z, yaw=0.0, scale=1.0, import_scale=100.0, y_off=0.0, collider=None, owner=None):
    y = height_at(heights, x, z) + y_off
    comps = [model_comp(path, import_scale=import_scale)]
    if collider:
        comps.append(box_collider(*collider))
    if owner:
        comps.append({"type": "OwnerComponent", "enabled": True, "data": {"player": owner}})
    ents.append(entity(key, name, (x, y, z), rot=yaw_quat(yaw), scale=scale, comps=comps))


def add_cottage(ents, heights, key, label, cx, cz, yaw, imp, owner=None):
    # Closed modular cottage using Kenney Building Kit (walls span Z=[-1,+1], height=2.4)
    cy = height_at(heights, cx, cz)
    half = imp
    wall_h = imp * 2.4
    root_comps = [box_collider(half * 2.15, wall_h + 70.0, half * 2.15)]
    if owner:
        root_comps.append({"type": "OwnerComponent", "enabled": True, "data": {"player": owner}})
    root = entity(key + ".root", label, (cx, cy, cz), rot=yaw_quat(yaw), comps=root_comps)
    ents.append(root)
    parts = [
        (label + " Front Door", KB + "wall-doorway-square.glb", 0, 0, half, 90),
        (label + " Back Wall", KB + "wall.glb", 0, 0, -half, -90),
        (label + " Left Window", KB + "wall-window-square-detailed.glb", -half, 0, 0, 0),
        (label + " Right Window", KB + "wall-window-square-detailed.glb", half, 0, 0, 180),
        (label + " Roof", KB + "roof-flat-square.glb", 0, wall_h, 0, 0),
        (label + " Steps", KB + "stairs-closed-short.glb", 0, 0, half + imp * 0.82, 180),
    ]
    for i, (nm, m, lx, ly, lz, lyaw) in enumerate(parts):
        ents.append(entity(f"{key}.p{i}", nm, (lx, ly, lz), rot=yaw_quat(lyaw),
                           comps=[model_comp(m, import_scale=imp)], parent_id=root["id"]))
    return root


def write_scene(heights):
    p1_id = det_uuid("player.keepers")
    p2_id = det_uuid("player.scouts")
    obj_id = det_uuid("objective.waterfall")
    rule_welcome_id = det_uuid("rule.welcome")
    rule_overlook_id = det_uuid("rule.overlook")
    spawn_id = det_uuid("spawn.hero")
    trigger_id = det_uuid("trigger.overlook")

    ents = []

    # 1. Sunlit Clear Day Lighting, Sky, Tone Mapping & Atmosphere (V04)
    ents.append(entity("sun", "Sun Light", (0, 1400, 600), comps=[{
        "type": "DirectionalLightComponent", "enabled": True,
        "data": {
            "directionX": -0.44, "directionY": -0.78, "directionZ": -0.44,
            "colorR": 1.0, "colorG": 0.96, "colorB": 0.87, "colorA": 1.0,
            "intensity": 1.42, "castShadows": True, "shadowMapResolution": 1024,
            "shadowDistance": 5600.0, "softShadows": True,
        },
    }]))
    ents.append(entity("sky", "Sky & Atmosphere", (0, 0, 0), comps=[
        {
            "type": "SkyLightComponent", "enabled": True,
            "data": {"skyR": 0.56, "skyG": 0.77, "skyB": 0.96, "groundR": 0.28, "groundG": 0.36, "groundB": 0.22, "intensity": 0.78},
        },
        {
            "type": "ToneMappingComponent", "enabled": True,
            "data": {"exposure": 1.02, "operator": "ACES_FILMIC"},
        },
        {
            "type": "AtmosphereComponent", "enabled": True,
            "data": {
                "zenithR": 0.20, "zenithG": 0.48, "zenithB": 0.86,
                "horizonR": 0.72, "horizonG": 0.85, "horizonB": 0.96,
                "fog": True, "fogR": 0.72, "fogG": 0.85, "fogB": 0.96,
                "fogStart": 4800.0, "fogEnd": 28000.0,
                "weather": "CLEAR", "weatherIntensity": 0.0, "sunlight": 1.0,
                "presetId": "CLEAR_DAY",
            },
        },
    ]))

    # 2. Editable 64x64 Reference Valley PBR Terrain + Jolt 3D Heightfield Collider (V03)
    ents.append(entity("terrain", "Reference Valley Terrain (64x64)", (0, 0, 0), comps=[
        {"type": "Terrain", "enabled": True, "data": {"terrainPath": "terrains/ReferenceValley64.terrain"}},
        {"type": "TerrainCollider3DComponent", "enabled": True,
         "data": {"offsetX": 0.0, "offsetY": 0.0, "offsetZ": 0.0, "trigger": False}},
    ]))

    # 3. Scenic Isometric-Style Overview Camera framing NW peaks, village, lake, island & waterfall
    ents.append(camera_looking_at("cam", (-1020, 1280, 2120), (80, 130, 60), fov=46.0))

    # 4. Playable Action RPG Hero + Spawn Point cleanly on the open village dirt road
    hx, hz = -450.0, 560.0
    hy = height_at(heights, hx, hz) + 72.0
    ents.append(entity("spawn.hero", "Player Spawn", (hx, hy, hz), comps=[
        {"type": "SpawnPointComponent", "enabled": True, "data": {}},
        {"type": "OwnerComponent", "enabled": True, "data": {"player": p1_id}},
    ]))
    ents.append(entity("hero", "Hero", (hx, hy, hz), rot=yaw_quat(-135), comps=[
        {
            "type": "MeshPrimitiveComponent", "enabled": True,
            "data": {
                "shape": "BOX", "sizeX": 56.0, "sizeY": 140.0, "sizeZ": 56.0,
                "colorR": 0.22, "colorG": 0.45, "colorB": 0.78, "colorA": 1.0,
                "castShadows": True, "receiveShadows": True,
            },
        },
        {"type": "CharacterController3DComponent", "enabled": True, "data": {
            "radius": 30.0, "height": 140.0, "slopeLimitDegrees": 45.0, "stepHeight": 30.0, "mass": 70.0, "gravityScale": 1.0,
            "layer": 0, "collisionMask": 65535}},
        {"type": "PlayerComponent", "enabled": True, "data": {"useProfileMovement": False}},
        {"type": "OwnerComponent", "enabled": True, "data": {"player": p1_id}},
    ]))

    # 5. Scenario Objective Trigger Area at the scenic dry Waterfall Overlook along the north-west shore
    tx, tz = -140.0, -340.0
    ty = height_at(heights, tx, tz)
    ents.append(entity("trigger.overlook", "Waterfall Overlook Trigger", (tx, ty, tz), comps=[
        box_collider(360.0, 240.0, 360.0, oy=120.0, trigger=True),
    ]))

    # 6. Valley Lake, Upper Cliff Stream & Plunging Waterfall (V05)
    ents.append(entity("lake", "Valley Lake", (620, LAKE_Y, 460), comps=[{
        "type": "WaterBodyComponent", "enabled": True,
        "data": {
            "width": 2300.0, "length": 2200.0,
            "colorR": 0.08, "colorG": 0.36, "colorB": 0.56, "opacity": 0.76,
            "shallowR": 0.16, "shallowG": 0.64, "shallowB": 0.72,
            "depthTransitionDistance": 170.0, "roughness": 0.10, "normalStrength": 0.80,
            "waveHeight": 4.5, "waveLength": 560.0, "waveSpeed": 62.0,
            # Unit length, as the desktop stores it ((0.2, 0.98) normalized in float32)
            "flowDirectionX": 0.19996001, "flowDirectionZ": 0.97980404, "flowSpeed": 28.0,
            "foamIntensity": 0.78, "reflectionStrength": 0.78, "presetId": "LAKE",
        },
    }]))
    ents.append(entity("stream", "Upper Cliff Stream", (840, 345, -1240), comps=[{
        "type": "WaterBodyComponent", "enabled": True,
        "data": {
            "width": 250.0, "length": 1160.0,
            "colorR": 0.12, "colorG": 0.44, "colorB": 0.62, "opacity": 0.78,
            "shallowR": 0.26, "shallowG": 0.70, "shallowB": 0.76,
            "depthTransitionDistance": 110.0, "roughness": 0.12, "normalStrength": 0.85,
            "waveHeight": 3.0, "waveLength": 360.0, "waveSpeed": 95.0,
            "flowDirectionX": 0.0, "flowDirectionZ": 1.0, "flowSpeed": 130.0,
            "foamIntensity": 0.82, "reflectionStrength": 0.70, "presetId": "RIVER",
        },
    }]))
    ents.append(entity("waterfall", "Valley Cliff Waterfall", (840, LAKE_Y - 2.0, -610), comps=[{
        "type": "WaterfallComponent", "enabled": True,
        "data": {
            "width": 250.0, "height": 305.0,
            "flowDirectionX": 0.0, "flowDirectionZ": 1.0, "flowSpeed": 315.0,
            "colorR": 0.66, "colorG": 0.88, "colorB": 0.96, "opacity": 0.88,
            "foamIntensity": 1.05, "mistIntensity": 0.92, "splashIntensity": 1.10, "maxParticles": 96,
        },
    }]))

    # 7. Village Cottage Cluster (Center-Left Meadow — Modular & Customize-Editable, Owned by Valley Keepers)
    add_cottage(ents, heights, "cottage.main", "Main Valley Cottage", -740, 140, yaw=22, imp=115.0, owner=p1_id)
    add_cottage(ents, heights, "cottage.barn", "Village Outbuilding", -1040, 290, yaw=22, imp=78.0, owner=p1_id)

    # Village Banner Pole & Flag (Valley Keepers emblem beside main cottage)
    bx, bz = -510.0, 90.0
    by = height_at(heights, bx, bz)
    banner_root = entity("village.banner", "Valley Keepers Banner", (bx, by, bz), comps=[
        {"type": "OwnerComponent", "enabled": True, "data": {"player": p1_id}},
        {
            "type": "MeshPrimitiveComponent", "enabled": True,
            "data": {"shape": "BOX", "sizeX": 14.0, "sizeY": 270.0, "sizeZ": 14.0,
                     "colorR": 0.42, "colorG": 0.28, "colorB": 0.16, "colorA": 1.0,
                     "castShadows": True, "receiveShadows": True},
        },
    ])
    ents.append(banner_root)
    ents.append(entity("village.banner.flag", "Banner Cloth", (0, 95, 42), comps=[
        {
            "type": "MeshPrimitiveComponent", "enabled": True,
            "data": {"shape": "BOX", "sizeX": 10.0, "sizeY": 88.0, "sizeZ": 76.0,
                     "colorR": 0.16, "colorG": 0.44, "colorB": 0.86, "colorA": 1.0,
                     "castShadows": True, "receiveShadows": True},
        },
    ], parent_id=banner_root["id"]))

    # Village props: Stone Fire Pit / Well landmark, Fences, Bench, Lantern, Bridge
    place_ground(ents, heights, "village.well", "Village Stone Hearth", FIRE_PIT, -280, 140, yaw=15, scale=1.2, import_scale=100.0, collider=(120, 90, 120))
    place_ground(ents, heights, "village.bench", "Village Bench", WOOD_BENCH, -580, 310, yaw=-25, scale=1.0, import_scale=100.0)
    place_ground(ents, heights, "village.lamp", "Village Lantern", STREET_LAMP, -480, 240, yaw=0, scale=1.0, import_scale=100.0)
    place_ground(ents, heights, "village.fence1", "Village Fence W", KN + "fence_simple.glb", -960, 440, yaw=22, scale=1.6, import_scale=130.0)
    place_ground(ents, heights, "village.fence2", "Village Fence Gate", KN + "fence_gate.glb", -810, 495, yaw=22, scale=1.6, import_scale=130.0)
    place_ground(ents, heights, "village.fence3", "Village Fence E", KN + "fence_simple.glb", -450, 190, yaw=110, scale=1.5, import_scale=130.0)
    place_ground(ents, heights, "shore.bridge", "Lakeside Wooden Bridge", KN + "bridge_wood.glb", -140, -195, yaw=18, scale=1.6, import_scale=145.0, y_off=8.0)

    # 8. Northeast Cliff Walls Flanking the Waterfall + Shoreline & Island Boulders
    cliffs_and_rocks = [
        ("cliff.w", "Waterfall Cliff West", NAMA_CLIFF, 560, -680, 18, 1.35, 115.0, -35.0, (280, 340, 240)),
        ("cliff.e", "Waterfall Cliff East", NAMA_CLIFF, 1140, -660, -24, 1.35, 115.0, -35.0, (280, 340, 240)),
        ("cliff.far", "Northeast Bluff Cliff", NAMA_CLIFF, 1480, -420, -48, 1.25, 110.0, -30.0, (260, 320, 220)),
        ("rock.island", "Island Crown Boulder", NAMA_BOULDER, 645, 535, 35, 1.25, 100.0, -10.0, (160, 120, 160)),
        ("rock.shore1", "Shoreline Boulder NW", NAMA_BOULDER, 90, 220, 120, 1.05, 100.0, -8.0, (140, 100, 140)),
        ("rock.shore2", "Shoreline Boulder S", NAMA_BOULDER, 420, 1160, 210, 1.15, 100.0, -8.0, (140, 100, 140)),
        ("rock.shore3", "Shoreline Boulder E", NAMA_BOULDER, 1340, 420, 75, 1.20, 100.0, -8.0, (140, 100, 140)),
        ("rock.meadow", "Meadow Outcrop Rock", NAMA_BOULDER, -1120, 680, 45, 1.30, 100.0, -8.0, (160, 120, 160)),
        ("rock.overlook", "Overlook Rock 07", ROCK_07, -10, -360, 90, 1.45, 100.0, -6.0, (110, 90, 110)),
        ("rock.plunge", "Plunge Pool Rock", ROCK_07, 1060, -360, 15, 1.55, 100.0, -6.0, (110, 90, 110)),
    ]
    for key, nm, m, x, z, yaw, sc, isc, yoff, col in cliffs_and_rocks:
        place_ground(ents, heights, key, nm, m, x, z, yaw=yaw, scale=sc, import_scale=isc, y_off=yoff, collider=col)

    # 9. Forest Pines, Deciduous Oaks, Island Tree & Flora (Framing the 64x64 Valley)
    trees = [
        # Central Island tree
        ("tree.island", "Island Pine", KN + "tree_pineDefaultA.glb", 580, 585, 25, 1.15, 145.0),
        # NW Mountain foothills forest
        ("tree.nw1", "Foothill Pine 1", KN + "tree_pineTallA.glb", -1240, -680, 15, 1.55, 160.0),
        ("tree.nw2", "Foothill Pine 2", KN + "tree_pineTallB.glb", -960, -820, 110, 1.60, 160.0),
        ("tree.nw3", "Foothill Pine 3", KN + "tree_pineDefaultA.glb", -1480, -420, 55, 1.45, 155.0),
        ("tree.nw4", "Foothill Oak 1", KN + "tree_oak.glb", -1160, -260, 80, 1.45, 150.0),
        ("tree.nw5", "Foothill Pine 4", KN + "tree_pineTallA.glb", -680, -760, 210, 1.50, 160.0),
        ("tree.nw6", "Foothill Oak 2", KN + "tree_detailed.glb", -420, -640, 145, 1.40, 150.0),
        # NE Cliff ridge forest
        ("tree.ne1", "Cliff Ridge Pine 1", KN + "tree_pineTallA.glb", 560, -920, 40, 1.55, 160.0),
        ("tree.ne2", "Cliff Ridge Pine 2", KN + "tree_pineTallB.glb", 1180, -860, 175, 1.60, 160.0),
        ("tree.ne3", "Cliff Ridge Pine 3", KN + "tree_pineDefaultA.glb", 1420, -680, 95, 1.45, 155.0),
        ("tree.ne4", "Cliff Ridge Oak", KN + "tree_oak.glb", 320, -720, 25, 1.40, 150.0),
        # Village & meadow shade trees
        ("tree.v1", "Village Oak", KN + "tree_detailed.glb", -1320, 140, 35, 1.45, 150.0),
        ("tree.v2", "Lakeside Oak", KN + "tree_oak.glb", -60, -340, 165, 1.45, 150.0),
        ("tree.v3", "Valley Quiver Tree", QUIVER_TREE, 1260, 180, 40, 1.0, 95.0),
        # Foreground SW & S pine forest
        ("tree.sw1", "Foreground Pine 1", KN + "tree_pineTallA.glb", -1520, 1180, 20, 1.60, 160.0),
        ("tree.sw2", "Foreground Pine 2", KN + "tree_pineTallB.glb", -1260, 1480, 130, 1.55, 160.0),
        ("tree.sw3", "Foreground Pine 3", KN + "tree_pineDefaultA.glb", -840, 1540, 70, 1.50, 155.0),
        ("tree.sw4", "Foreground Oak 1", KN + "tree_oak.glb", -480, 1380, 190, 1.45, 150.0),
        ("tree.sw5", "Foreground Pine 4", KN + "tree_pineTallA.glb", -140, 1460, 45, 1.55, 160.0),
        ("tree.se1", "East Shore Pine 1", KN + "tree_pineTallB.glb", 1560, 740, 105, 1.55, 160.0),
        ("tree.se2", "East Shore Pine 2", KN + "tree_pineDefaultA.glb", 1360, 1180, 220, 1.45, 155.0),
    ]
    for key, nm, m, x, z, yaw, sc, isc in trees:
        place_ground(ents, heights, key, nm, m, x, z, yaw=yaw, scale=sc, import_scale=isc, collider=(100, 320, 100))

    # Ground cover: bushes, ferns, grass, flowers, water lilies
    flora = [
        ("flora.rooibos1", "Shore Rooibos Bush 1", ROOIBOS_BUSH, -260, 560, 20, 1.45, 100.0, False),
        ("flora.rooibos2", "Shore Rooibos Bush 2", ROOIBOS_BUSH, 1240, 620, 150, 1.45, 100.0, False),
        ("flora.fern1", "Shore Fern 1", FERN_02, 160, 1100, 35, 2.0, 100.0, False),
        ("flora.fern2", "Island Fern", FERN_02, 665, 610, 110, 1.8, 100.0, False),
        ("flora.fern3", "Overlook Fern", FERN_02, 340, -180, 210, 2.0, 100.0, False),
        ("flora.grass1", "Meadow Grass 1", GRASS_MED, -380, 680, 15, 2.0, 100.0, False),
        ("flora.grass2", "Shore Grass 2", GRASS_MED, 180, 1140, 95, 2.0, 100.0, False),
        ("flora.flower1", "Meadow Flowers Y", KN + "flower_yellowA.glb", -420, 380, 0, 1.8, 120.0, False),
        ("flora.flower2", "Meadow Flowers P", KN + "flower_purpleA.glb", -860, 540, 45, 1.8, 120.0, False),
        ("flora.lily1", "Lake Water Lily 1", KN + "lily_large.glb", 320, 740, 25, 2.2, 130.0, True),
        ("flora.lily2", "Lake Water Lily 2", KN + "lily_small.glb", 880, 780, 130, 2.2, 130.0, True),
    ]
    for key, nm, m, x, z, yaw, sc, isc, is_water in flora:
        if is_water:
            ents.append(entity(key, nm, (x, LAKE_Y + 2.0, z), rot=yaw_quat(yaw), scale=sc, comps=[model_comp(m, import_scale=isc)]))
        else:
            place_ground(ents, heights, key, nm, m, x, z, yaw=yaw, scale=sc, import_scale=isc)

    scene = {
        "schemaVersion": 1,
        "name": "Reference Valley (64x64)",
        "gameMode": "3d",
        "gameGenre": "action-rpg",
        "active": True,
        "scenario": {
            "version": 1,
            "players": [
                {
                    "id": p1_id,
                    "name": "Valley Keepers",
                    "color": "#2e7dff",
                    "neutral": False,
                    "spawn": spawn_id,
                },
                {
                    "id": p2_id,
                    "name": "Mountain Scouts",
                    "color": "#e67e22",
                    "neutral": False,
                },
            ],
            "bounds": {
                "minX": -HALF_X,
                "minZ": -HALF_Z,
                "maxX": HALF_X,
                "maxZ": HALF_Z,
            },
            "objectives": [
                {
                    "id": obj_id,
                    "text": "Reach the Waterfall Overlook",
                    "initial": "active",
                },
            ],
            "rules": [
                {
                    "id": rule_welcome_id,
                    "name": "Valley Welcome",
                    "enabled": True,
                    "once": True,
                    "when": {"type": "timer", "seconds": 0.5},
                    "then": [
                        {
                            "type": "showMessage",
                            "text": "Welcome to Reference Valley! Explore the village and reach the Waterfall Overlook.",
                            "seconds": 5.0,
                        }
                    ],
                },
                {
                    "id": rule_overlook_id,
                    "name": "Discover Waterfall Overlook",
                    "enabled": True,
                    "once": True,
                    "when": {"type": "enterArea", "area": trigger_id, "who": "player"},
                    "then": [
                        {"type": "completeObjective", "objective": obj_id},
                        {"type": "showMessage", "text": "Objective Complete: Waterfall Overlook discovered!", "seconds": 5.0},
                        {"type": "endScenario", "result": "victory"},
                    ],
                },
            ],
        },
        "entities": ents,
    }

    with open(SCENE_OUT, "w", encoding="utf-8", newline="\n") as f:
        json.dump(scene, f, indent=2)
        f.write("\n")
    print(f"Wrote {SCENE_OUT} ({len(ents)} entities)")


if __name__ == "__main__":
    heights, weights = compute_terrain()
    write_terrain_file(heights, weights)
    write_scene(heights)
