"""
The blocks of Behemoon's lands (v2.9.0): textures (16x16, drawn here), blockstates, models, loot tables, tags and
recipes. Nothing of the Overworld grows or lies on the moon.

  ground : selenian_grass_block, selenian_soil, pale_sand (white sand), scorched_rock, lunar_bedrock
  plants : selenian_grass, jade_fern, moonbloom (glows), starpetal, violet_tuft, ember_shrub (embers)
  woods  : jade (log, leaves, planks, sapling), crescent (log, leaves, planks, sapling), charred (log, planks)

    python tools/make_behemoon_blocks.py
"""
import json
import os

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
DATA = os.path.join(ROOT, "data", "behemothmoon")
ASSETS = os.path.join(ROOT, "assets", "behemothmoon")
MOD = "behemothmoon"


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def hexa(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], dtype=np.float64)


def value_noise(n, cell, seed, m=None):
    m = m or n
    rng = np.random.default_rng(seed)
    g = rng.random((n // cell + 2, m // cell + 2))
    y, x = np.mgrid[0:n, 0:m] / cell
    x0, y0 = x.astype(int), y.astype(int)
    fx, fy = x - x0, y - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a = g[y0, x0] * (1 - fx) + g[y0, x0 + 1] * fx
    b = g[y0 + 1, x0] * (1 - fx) + g[y0 + 1, x0 + 1] * fx
    return a * (1 - fy) + b * fy


def mix(dark, light, n):
    return hexa(dark) * (1 - n[..., None]) + hexa(light) * n[..., None]


def save(img, name):
    img = np.clip(img, 0, 255).astype(np.uint8)
    mode = "RGBA" if img.shape[2] == 4 else "RGB"
    path = os.path.join(ASSETS, "textures", "block", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(img, mode).save(path)


def rgba(rgb, alpha):
    return np.concatenate([rgb, alpha[..., None] * 255.0], axis=2)


# ------------------------------------------------------------------ ground

def soil():
    n = value_noise(16, 4, 101) * 0.6 + value_noise(16, 2, 102) * 0.4
    img = mix("4a4552", "6e6878", n)
    rng = np.random.default_rng(103)
    for _ in range(9):
        x, y = rng.integers(0, 16, 2)
        img[y, x] = hexa("8a8597") if rng.random() < 0.6 else hexa("3a3542")
    for _ in range(3):
        x, y = rng.integers(0, 16, 2)
        img[y, x] = hexa("5fc9b0")  # a grain of selenite
    return img


def grass_top():
    n = value_noise(16, 4, 111) * 0.5 + value_noise(16, 2, 112) * 0.5
    img = mix("2f9a7a", "5fd8a8", n)
    rng = np.random.default_rng(113)
    for _ in range(26):
        x, y = rng.integers(0, 16, 2)
        img[y, x] = img[y, x] * 0.55 + hexa("9ff2d8") * 0.45 if rng.random() < 0.55 else img[y, x] * 0.75
    return img


def grass_side():
    img = soil()
    top = grass_top()
    rng = np.random.default_rng(114)
    for x in range(16):
        depth = 3 + int(rng.integers(0, 3)) - (1 if x % 5 == 0 else 0)
        img[:depth, x] = top[:depth, x]
        img[depth - 1, x] = img[depth - 1, x] * 0.8
    return img


def pale_sand():
    n = value_noise(16, 2, 121) * 0.6 + value_noise(16, 4, 122) * 0.4
    img = mix("d9e1e2", "f7fbfa", n)
    rng = np.random.default_rng(123)
    for _ in range(12):
        x, y = rng.integers(0, 16, 2)
        img[y, x] = hexa("c4d4da") if rng.random() < 0.7 else hexa("bfeee4")
    return img


def scorched_rock():
    n = value_noise(16, 4, 131) * 0.6 + value_noise(16, 2, 132) * 0.4
    img = mix("1f1a1c", "3d3336", n)
    crack = value_noise(16, 4, 133)
    lines = np.abs(crack - 0.5) < 0.045
    img[lines] = hexa("7a1f12")
    hot = np.abs(crack - 0.5) < 0.018
    img[hot] = hexa("d4561f")
    return img


def lunar_bedrock():
    n = value_noise(16, 2, 141) * 0.5 + value_noise(16, 4, 142) * 0.5
    img = mix("1d2236", "4a5370", n)
    swirl = value_noise(16, 8, 143)
    img[swirl > 0.74] = img[swirl > 0.74] * 0.5 + hexa("2d6e8a") * 0.5
    return img


# ------------------------------------------------------------------ woods

def bark(dark, light, seed, vein=None):
    n = value_noise(16, 4, seed, 16)
    stripes = np.tile((np.sin(np.arange(16) * 1.7 + seed) * 0.5 + 0.5)[None, :], (16, 1))
    v = np.clip(n * 0.5 + stripes * 0.5, 0, 1)
    img = mix(dark, light, v)
    for x in (2, 7, 12):
        img[:, x] = img[:, x] * 0.7
    if vein:
        rng = np.random.default_rng(seed + 1)
        for _ in range(7):
            x, y = rng.integers(0, 16, 2)
            img[y:y + 2, x] = hexa(vein)
    return img


def log_top(bark_img, ring_dark, ring_light):
    y, x = np.mgrid[0:16, 0:16]
    d = np.sqrt((x - 7.5) ** 2 + (y - 7.5) ** 2)
    rings = (np.sin(d * 1.9) * 0.5 + 0.5)
    img = mix(ring_dark, ring_light, rings)
    edge = (x == 0) | (x == 15) | (y == 0) | (y == 15)
    img[edge] = bark_img[edge]
    return img


def planks(dark, light, seed):
    n = value_noise(16, 4, seed, 16) * 0.4
    grain = np.tile((np.sin(np.arange(16) * 2.3 + seed) * 0.5 + 0.5)[None, :], (16, 1)) * 0.25
    img = mix(dark, light, np.clip(0.45 + n + grain - 0.2, 0, 1))
    for y in (3, 7, 11, 15):
        img[y, :] = img[y, :] * 0.62
    for y0, x in ((0, 5), (4, 11), (8, 3), (12, 9)):
        img[y0:y0 + 3, x] = img[y0:y0 + 3, x] * 0.7
    return img


def leaves(dark, light, glint, seed):
    n = value_noise(16, 2, seed) * 0.6 + value_noise(16, 4, seed + 1) * 0.4
    img = mix(dark, light, n)
    rng = np.random.default_rng(seed + 2)
    alpha = np.ones((16, 16))
    holes = value_noise(16, 2, seed + 3) < 0.26
    alpha[holes] = 0.0
    for _ in range(10):
        x, y = rng.integers(0, 16, 2)
        img[y, x] = hexa(glint)
        alpha[y, x] = 1.0
    return rgba(img, alpha)


# ------------------------------------------------------------------ plants (cut-out sprites)

def sprite():
    return np.zeros((16, 16, 4))


def put(img, x, y, colour, a=1.0):
    if 0 <= x < 16 and 0 <= y < 16:
        img[y, x, :3] = hexa(colour)
        img[y, x, 3] = 255 * a


def blades(img, colours, seed, count=9, tall=(6, 14)):
    rng = np.random.default_rng(seed)
    for i in range(count):
        x = 1 + int(i * 14 / count) + int(rng.integers(0, 2))
        h = int(rng.integers(*tall))
        lean = rng.choice([-1, 0, 1])
        for k in range(h):
            xx = x + (lean if k > h * 0.6 else 0)
            put(img, xx, 15 - k, colours[min(len(colours) - 1, k * len(colours) // h)])


def selenian_grass():
    img = sprite()
    blades(img, ["1f7a62", "2fae86", "5fd8a8", "a8f5dc"], 151)
    return img


def jade_fern():
    img = sprite()
    for x0, h, d in ((4, 12, -1), (8, 14, 0), (11, 11, 1)):
        for k in range(h):
            x = x0 + (d if k > h // 2 else 0)
            put(img, x, 15 - k, "2a8f5a")
            if k > 2 and k % 2 == 0:
                put(img, x - 1, 15 - k, "4fc47e")
                put(img, x + 1, 15 - k, "4fc47e")
                if k % 4 == 0:
                    put(img, x - 2, 14 - k, "7fe0a4")
                    put(img, x + 2, 14 - k, "7fe0a4")
    return img


def flower(stem, petals, heart, seed, star=False):
    img = sprite()
    for k in range(9):
        put(img, 8, 15 - k, stem)
    put(img, 7, 11, stem)
    put(img, 6, 10, stem)
    put(img, 9, 12, stem)
    put(img, 10, 11, stem)
    cy = 5
    if star:
        for dx, dy in ((0, -3), (0, -2), (0, 2), (0, 3), (-3, 0), (-2, 0), (2, 0), (3, 0), (-2, -2), (2, -2), (-2, 2), (2, 2)):
            put(img, 8 + dx, cy + dy, petals)
        for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1), (-1, -1), (1, 1), (-1, 1), (1, -1)):
            put(img, 8 + dx, cy + dy, "f2f6ff")
    else:
        for dx in range(-3, 4):
            for dy in range(-3, 3):
                if dx * dx + (dy + 0.5) ** 2 <= 9.5:
                    put(img, 8 + dx, cy + dy, petals)
        for dx, dy in ((-3, -3), (3, -3), (0, -4)):
            put(img, 8 + dx, cy + dy, petals)
        for dx, dy in ((-2, -1), (2, -1), (-1, -2), (1, -2)):
            put(img, 8 + dx, cy + dy, "c8fff4")
    put(img, 8, cy, heart)
    put(img, 8, cy - 1, heart)
    return img


def violet_tuft():
    img = sprite()
    blades(img, ["3a2a5e", "6a48a8", "9a72e0", "d2b8ff"], 161, count=8, tall=(4, 11))
    return img


def ember_shrub():
    img = sprite()
    branches = [((8, 15), (8, 9)), ((8, 11), (4, 6)), ((8, 10), (12, 5)), ((5, 8), (3, 3)), ((11, 7), (13, 2)), ((8, 9), (7, 4))]
    for (x0, y0), (x1, y1) in branches:
        n = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(n + 1):
            put(img, round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), "201818")
        put(img, x1, y1, "ff8a2a")
    for x, y in ((6, 10), (10, 8), (4, 5), (12, 4)):
        put(img, x, y, "c4381a")
    return img


def sapling(trunk, crown_dark, crown_light, seed):
    img = sprite()
    for k in range(7):
        put(img, 8, 15 - k, trunk)
    put(img, 7, 10, trunk)
    rng = np.random.default_rng(seed)
    for dx in range(-4, 5):
        for dy in range(-3, 4):
            if dx * dx / 16 + dy * dy / 9 <= 1.0 and rng.random() < 0.85:
                put(img, 8 + dx, 5 + dy, crown_light if rng.random() < 0.4 else crown_dark)
    return img


# ------------------------------------------------------------------ v2.10.0: more flowers, tall plants, blossoms

def stem(img, x, top, colour="2f8a66", leaves=((11, -1), (8, 1))):
    for y in range(top, 16):
        put(img, x, y, colour)
    for y, d in leaves:
        put(img, x + d, y, colour)
        put(img, x + 2 * d, y - 1, "4fc48e")


def lunar_lily():
    img = sprite()
    stem(img, 8, 6)
    for x, y in ((8, 5), (7, 5), (9, 5), (6, 6), (10, 6), (7, 6), (9, 6), (8, 6)):
        put(img, x, y, "b8a0f0")
    for x, y in ((6, 7), (10, 7), (5, 8), (11, 8)):
        put(img, x, y, "8e6ad8")
    for x, y in ((7, 4), (9, 4), (8, 3)):
        put(img, x, y, "e4d8ff")
    put(img, 8, 7, "fff4b0")
    return img


def jade_bell():
    img = sprite()
    for x0 in (5, 10):
        for y in range(5, 16):
            put(img, x0 + (1 if y < 9 and x0 == 5 else 0), y, "2f8a66")
    for bx, by in ((4, 5), (7, 3), (10, 4), (12, 7), (6, 9)):
        for x, y in ((0, 0), (1, 0), (-1, 1), (0, 1), (1, 1), (2, 1), (-1, 2), (2, 2)):
            put(img, bx + x, by + y, "5fe0c0" if y < 2 else "2fb69a")
        put(img, bx, by - 1, "2f8a66")
    return img


def starlace():
    img = sprite()
    stem(img, 8, 7)
    for x, y in ((8, 6), (5, 5), (11, 5), (6, 3), (10, 3), (8, 2), (4, 3), (12, 3)):
        put(img, x, y, "f4f8ff")
        put(img, x + 1, y, "dfe8ff")
    for x, y in ((6, 6), (10, 6), (7, 5), (9, 5), (8, 4)):
        put(img, x, y, "4f9a7a")
    return img


def dawn_tulip():
    img = sprite()
    stem(img, 8, 7)
    for y in range(3, 8):
        for x in range(6, 11):
            if not (y == 3 and x in (7, 9)):
                put(img, x, y, "ffd166" if y < 5 else "ffb347")
    for x in (6, 8, 10):
        put(img, x, 2, "ffe9a8")
    put(img, 8, 6, "4fe0c0")
    put(img, 8, 5, "4fe0c0")
    return img


def selenite_rose():
    img = sprite()
    stem(img, 8, 7, "3a8a8a")
    for x, y, c in ((7, 3, "e8fbff"), (8, 3, "bff2ff"), (9, 3, "e8fbff"), (6, 4, "9fe4f4"), (7, 4, "dffaff"), (8, 4, "ffffff"),
                    (9, 4, "dffaff"), (10, 4, "9fe4f4"), (6, 5, "7fd0e8"), (7, 5, "bff2ff"), (8, 5, "dffaff"), (9, 5, "bff2ff"),
                    (10, 5, "7fd0e8"), (7, 6, "7fd0e8"), (8, 6, "9fe4f4"), (9, 6, "7fd0e8"), (8, 2, "ffffff")):
        put(img, x, y, c)
    return img


def night_orchid():
    img = sprite()
    stem(img, 8, 8, "2a6a5a")
    for x, y in ((6, 4), (7, 4), (9, 4), (10, 4), (5, 5), (6, 5), (10, 5), (11, 5), (7, 6), (9, 6), (6, 7), (10, 7)):
        put(img, x, y, "3a2a9a")
    for x, y in ((7, 5), (9, 5), (8, 4), (8, 7)):
        put(img, x, y, "6a4ad8")
    put(img, 8, 5, "5ff0d8")
    put(img, 8, 6, "5ff0d8")
    return img


def tall_grass_whole():
    """v2.11.0: the two halves drawn as one 16 x 32 plant, so each blade runs on from the lower block into the upper one
    (drawn apart, they looked like two short grasses stacked, with a gap between)."""
    img = np.zeros((32, 16, 4))
    rng = np.random.default_rng(156)
    dark, mid, light, tip = (np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)]) for c in ("1f7a62", "2fae86", "5fd8a8", "a8f5dc"))
    for x0, top_y, lean in ((2, 9, 1), (4, 4, 0), (7, 2, 1), (9, 11, -1), (11, 5, 0), (13, 8, -1), (5, 16, 1)):
        height = 31 - top_y
        for y in range(31, top_y - 1, -1):
            t = (31 - y) / height  # 0 at the root, 1 at the tip
            x = int(round(x0 + lean * t * t * 2.0))
            if not 0 <= x < 16:
                continue
            colour = dark + (mid - dark) * min(1, t * 2) if t < 0.5 else mid + (light - mid) * (t - 0.5) * 2
            if y - top_y < 2:
                colour = tip
            img[y, x, :3] = colour
            img[y, x, 3] = 255
            if t < 0.25 and x + 1 < 16 and rng.random() < 0.3:  # thicker at the root
                img[y, x + 1, :3] = dark
                img[y, x + 1, 3] = 255
    return img


def tall_grass_half(top):
    whole = tall_grass_whole()
    return whole[:16] if top else whole[16:]


def moon_lantern_half(top):
    img = sprite()
    if not top:
        for y in range(0, 16):
            put(img, 8, y, "2f8a66")
        for y, d in ((12, -1), (9, 1), (6, -1), (3, 1)):
            put(img, 8 + d, y, "3fae7e")
            put(img, 8 + 2 * d, y - 1, "5fd09a")
        return img
    for y in range(9, 16):
        put(img, 8, y, "2f8a66")
    put(img, 7, 9, "2f8a66")
    put(img, 9, 9, "2f8a66")
    for dy in range(-3, 4):
        for dx in range(-3, 4):
            if dx * dx + dy * dy * 1.3 <= 9:
                put(img, 8 + dx, 6 + dy, "bffef0" if dx * dx + dy * dy <= 2 else "5fe8d0")
    for x, y in ((5, 3), (11, 3), (8, 2)):
        put(img, x, y, "2f8a66")
    return img


def blossom_leaves():
    img = leaves("1f8a68", "4fd49c", "b8ffe8", 173)
    rng = np.random.default_rng(211)
    for _ in range(7):
        x, y = rng.integers(1, 15, 2)
        for dx, dy, c in ((0, 0, "ffffff"), (1, 0, "c8fff0"), (-1, 0, "c8fff0"), (0, 1, "c8fff0"), (0, -1, "c8fff0")):
            xx, yy = x + dx, y + dy
            if 0 <= xx < 16 and 0 <= yy < 16:
                img[yy, xx, :3] = hexa(c)
                img[yy, xx, 3] = 255
    return img


def double_plant(name):
    write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
        "half=lower": {"model": f"{MOD}:block/{name}_bottom"}, "half=upper": {"model": f"{MOD}:block/{name}_top"}}})
    for half in ("bottom", "top"):
        model(f"{name}_{half}", "minecraft:block/cross", {"cross": f"{MOD}:block/{name}_{half}"}, "minecraft:cutout")
    write(os.path.join(ASSETS, "models", "item", name + ".json"),
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/{name}_top"}})


def lower_half_pool(name, conditions=()):
    return {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
            "conditions": [{"condition": "minecraft:block_state_property", "block": f"{MOD}:{name}",
                            "properties": {"half": "lower"}}, *conditions]}


NEW_FLOWERS = {"lunar_lily": lunar_lily, "jade_bell": jade_bell, "starlace": starlace, "dawn_tulip": dawn_tulip,
               "selenite_rose": selenite_rose, "night_orchid": night_orchid}


def v210():
    for name, draw in NEW_FLOWERS.items():
        save(draw(), name)
        plant(name)
        loot(name, [self_pool(name)])
    for half, top in (("bottom", False), ("top", True)):
        save(tall_grass_half(top), f"tall_selenian_grass_{half}")
        save(moon_lantern_half(top), f"moon_lantern_{half}")
    double_plant("tall_selenian_grass")
    loot("tall_selenian_grass", [lower_half_pool("tall_selenian_grass", (SHEARS,))])
    double_plant("moon_lantern")
    loot("moon_lantern", [lower_half_pool("moon_lantern", ({"condition": "minecraft:survives_explosion"},))])
    save(blossom_leaves(), "jade_blossom_leaves")
    cube("jade_blossom_leaves", "minecraft:cutout_mipped")
    leaves_loot("jade_blossom_leaves", "jade_sapling")


# ------------------------------------------------------------------ v2.11.0: the rivers of the vale, fireflies, jars

def seagrass():
    img = sprite()
    blades(img, ["1f6e66", "2fa89a", "4fd8c4", "8ff0e0"], 221, count=7, tall=(8, 16))
    return img


def opal_coral():
    img = sprite()
    for x0, h in ((5, 9), (8, 12), (11, 8)):
        for k in range(h):
            put(img, x0 + (1 if k > h * 0.6 and x0 > 8 else (-1 if k > h * 0.6 and x0 < 8 else 0)), 15 - k, "d8cfe0")
    for x, y in ((4, 6), (6, 5), (8, 3), (10, 4), (12, 7), (7, 8), (9, 6)):
        put(img, x, y, "f4eef8")
        put(img, x + 1, y, "e8b8d0")
    return img


def lumen_frond():
    img = sprite()
    for x0, h, d in ((5, 11, -1), (8, 14, 0), (11, 10, 1)):
        for k in range(h):
            x = x0 + (d if k > h // 2 else 0)
            put(img, x, 15 - k, "2fc8b8")
            if k > 2 and k % 2 == 1:
                put(img, x - 1, 15 - k, "7ff8ec")
                put(img, x + 1, 15 - k, "7ff8ec")
        put(img, x0 + d, 15 - h, "e8fffc")
    return img


def moon_pearls():
    img = sprite()
    for cx, cy, r in ((6, 12, 2), (10, 13, 2), (8, 9, 2), (11, 9, 1), (5, 8, 1)):
        for dx in range(-r, r + 1):
            for dy in range(-r, r + 1):
                if dx * dx + dy * dy <= r * r + 0.5:
                    put(img, cx + dx, cy + dy, "f4fbff" if dx < 0 and dy < 0 else ("d8f4f8" if dx * dx + dy * dy < r * r else "a8dce8"))
    for x in range(3, 14):
        put(img, x, 15, "5a5568")
    return img


def jar_glass(fireflies):
    img = np.zeros((16, 16, 4))
    img[..., :3] = hexa("cfeef0")
    img[..., 3] = 255 * 0.28
    for y in range(16):
        img[y, 6, :3] = hexa("ffffff")
        img[y, 6, 3] = 255 * 0.5
    img[:, 5, 3] = 255 * 0.55
    img[:, 10, 3] = 255 * 0.55
    if fireflies:
        rng = np.random.default_rng(231)
        for _ in range(9):
            x, y = rng.integers(5, 11), rng.integers(7, 16)
            img[y, x, :3] = hexa("e8ff9a") if rng.random() < 0.5 else hexa("9ffff0")
            img[y, x, 3] = 255
        img[..., :3] = img[..., :3] * 0.85 + hexa("dfffc8") * 0.15
    return img


def jar_lid():
    return planks("6a5590", "a690cc", 241)


def firefly_particle():
    """16 x 16 (v2.11.0: the 8 x 8 one was a speck): a bright round core and a soft glow."""
    y, x = np.mgrid[0:16, 0:16]
    r = np.sqrt((x - 7.5) ** 2 + (y - 7.5) ** 2) / 8.0
    alpha = np.clip(np.exp(-r * r * 3.0) * 1.6, 0, 1) * (r < 1.0)
    img = np.ones((16, 16, 4)) * 255
    img[..., 3] = alpha * 255
    return img


def jar_model(name, glass):
    def box(f, t, tex, uv_side, uv_top):
        faces = {d: {"uv": uv_side, "texture": tex} for d in ("north", "south", "east", "west")}
        faces["up"] = {"uv": uv_top, "texture": tex}
        faces["down"] = {"uv": uv_top, "texture": tex}
        return {"from": f, "to": t, "faces": faces}

    for hanging in (False, True):
        o = 2 if hanging else 0
        elements = [box([5, o, 5], [11, o + 9, 11], "#glass", [5, 7, 11, 16], [5, 5, 11, 11]),
                    box([6, o + 9, 6], [10, o + 10, 10], "#lid", [6, 0, 10, 1], [6, 6, 10, 10])]
        if hanging:
            elements.append(box([7.5, o + 10, 7.5], [8.5, 16, 8.5], "#lid", [7, 0, 8, 4], [7, 7, 8, 8]))
        model(name + ("_hanging" if hanging else ""), "minecraft:block/block",
              {"particle": f"{MOD}:block/{glass}", "glass": f"{MOD}:block/{glass}", "lid": f"{MOD}:block/jar_lid"},
              "minecraft:translucent")
        path = os.path.join(ASSETS, "models", "block", name + ("_hanging" if hanging else "") + ".json")
        m = json.load(open(path))
        m["elements"] = elements
        write(path, m)
    write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
        "hanging=false": {"model": f"{MOD}:block/{name}"}, "hanging=true": {"model": f"{MOD}:block/{name}_hanging"}}})
    item_block(name)
    loot(name, [self_pool(name)])


def v211():
    for name, draw in (("selenian_seagrass", seagrass), ("opal_coral", opal_coral), ("lumen_frond", lumen_frond), ("moon_pearls", moon_pearls)):
        save(draw(), name)
        plant(name)
        loot(name, [self_pool(name)] if name in ("opal_coral", "moon_pearls") else
             [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}], "conditions": [SHEARS]}])
    save(jar_glass(False), "glass_jar")
    save(jar_glass(True), "firefly_jar")
    save(jar_lid(), "jar_lid")
    jar_model("glass_jar", "glass_jar")
    jar_model("firefly_jar", "firefly_jar")
    path = os.path.join(ASSETS, "textures", "particle", "firefly.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(firefly_particle(), 0, 255).astype(np.uint8), "RGBA").save(path)
    for p in ("firefly", "jar_firefly"):
        write(os.path.join(ASSETS, "particles", p + ".json"), {"textures": [f"{MOD}:firefly"]})
    write(os.path.join(DATA, "recipes", "glass_jar.json"), {
        "type": "minecraft:crafting_shaped", "category": "decorations", "pattern": [" P ", "G G", "GGG"],
        "key": {"P": {"tag": "minecraft:planks"}, "G": {"item": "minecraft:glass"}},
        "result": {"item": f"{MOD}:glass_jar", "count": 2}})


# ------------------------------------------------------------------ v2.11.1: the Crescent and the Legion

def moon_violet():
    img = sprite()
    for k in range(7):
        put(img, 8 + (1 if k > 4 else 0), 15 - k, "3e7a5a")
    put(img, 7, 12, "4f9a6e")
    put(img, 6, 11, "4f9a6e")
    put(img, 10, 13, "4f9a6e")
    cx, cy = 9, 7
    for dx, dy, c in ((0, -2, "b48cff"), (-1, -2, "9a6aea"), (1, -2, "9a6aea"), (-2, -1, "8a5ae0"), (2, -1, "8a5ae0"),
                      (-2, 0, "7a4ad0"), (2, 0, "7a4ad0"), (-1, 1, "9a6aea"), (1, 1, "9a6aea"), (0, 2, "7a4ad0"),
                      (-3, -1, "6a3ac0"), (3, -1, "6a3ac0"), (-1, -1, "d8c4ff"), (1, -1, "d8c4ff"), (-1, 0, "d8c4ff"), (1, 0, "d8c4ff")):
        put(img, cx + dx, cy + dy, c)
    put(img, cx, cy - 1, "fff4c8")
    put(img, cx, cy, "fffbe8")
    return img


def crescent_kelp():
    img = sprite()
    for x0, h, phase in ((4, 15, 0), (8, 16, 2), (11, 13, 1)):
        for k in range(h):
            x = x0 + (1 if (k + phase) % 6 < 3 else 0)
            put(img, x, 15 - k, ["3a2068", "5a3498", "7a50c0", "a078e0"][min(3, k * 4 // h)])
            if k % 5 == 2:
                put(img, x + 1, 15 - k, "8a60d0")
    return img


def regolith_coral():
    img = sprite()
    branches = [((8, 15), (8, 8)), ((8, 11), (5, 6)), ((8, 10), (11, 5)), ((5, 7), (3, 3)), ((6, 7), (7, 3)), ((11, 6), (13, 3)), ((10, 6), (9, 2))]
    for (x0, y0), (x1, y1) in branches:
        n = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(n + 1):
            put(img, round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), "b878c8")
        put(img, x1, y1, "f0c8f4")
    for x, y in ((6, 9), (10, 8), (4, 5), (12, 5)):
        put(img, x, y, "d8a0e0")
    return img


def star_anemone():
    img = sprite()
    for x in range(6, 11):
        for y in range(12, 16):
            put(img, x, y, "8a5a8a" if (x + y) % 3 else "a070a0")
    import math
    for angle, length in ((-55, 7), (-35, 8), (-15, 9), (5, 9), (25, 8), (45, 7), (65, 6)):
        a = math.radians(angle)
        for k in range(1, length + 1):
            bend = 0.06 * k * (1 if angle > 0 else -1)
            x = round(8 + math.sin(a + bend) * k * 0.75)
            y = round(11 - math.cos(a + bend) * k)
            put(img, x, y, "fffbd8" if k == length else ("f0d8f8" if k > length - 3 else "c898d8"))
    return img


def ember_bloom():
    img = sprite()
    for k in range(8):
        put(img, 8, 15 - k, "2a1a18")
    put(img, 7, 12, "2a1a18")
    put(img, 6, 11, "3a2420")
    put(img, 9, 13, "2a1a18")
    cx, cy = 8, 5
    for dy in range(-3, 4):
        for dx in range(-3, 4):
            d = dx * dx + dy * dy
            if d <= 10 and not (abs(dx) == 3 and abs(dy) == 3):
                put(img, cx + dx, cy + dy, "fff0a0" if d <= 1 else ("ffb040" if d <= 4 else ("ff6a20" if d <= 7 else "c8301a")))
    return img


def scarlet_magma():
    n = tile_noise(16, 4, 301) * 0.6 + tile_noise(16, 2, 302) * 0.4
    img = mix("3a0e0c", "5e1a14", n)
    rng = np.random.default_rng(303)
    # glowing cracks wandering across the tile (they wrap at the edges, so the blocks join)
    for start in ((2, 3), (10, 1), (6, 10)):
        x, y = start
        for _ in range(8):
            for px, py, c in ((x, y, "ffb040"), ((x + 1) % 16, y, "ff6a20")):
                img[py % 16, px % 16] = hexa(c)
            x += int(rng.integers(-1, 2))
            y += 1 if rng.random() < 0.7 else 0
            x %= 16
    for _ in range(6):
        x, y = rng.integers(0, 16, 2)
        img[y, x] = hexa("ffe08a")
    return img


def tile_noise(n, cell, seed):
    """Value noise that wraps at the edges: the blocks join without a seam."""
    rng = np.random.default_rng(seed)
    k = n // cell
    g = rng.random((k, k))
    y, x = np.mgrid[0:n, 0:n] / cell
    x0, y0 = x.astype(int), y.astype(int)
    fx, fy = x - x0, y - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a = g[y0 % k, x0 % k] * (1 - fx) + g[y0 % k, (x0 + 1) % k] * fx
    b = g[(y0 + 1) % k, x0 % k] * (1 - fx) + g[(y0 + 1) % k, (x0 + 1) % k] * fx
    return a * (1 - fy) + b * fy


def scarlet_ash():
    """v2.11.1, redrawn at Alexandre's request: a soft ash in the game's style (no stripes, no dotted lines)."""
    n = tile_noise(16, 4, 311) * 0.55 + tile_noise(16, 2, 312) * 0.3 + tile_noise(16, 8, 313) * 0.15
    img = mix("4e2420", "7a3a30", n)
    rng = np.random.default_rng(314)
    for _ in range(22):
        x, y = rng.integers(0, 16, 2)
        r = rng.random()
        img[y, x] = hexa("8e4a3c") if r < 0.45 else (hexa("3a1a18") if r < 0.85 else hexa("c4502a"))
    return img


def v2111():
    for name, draw in (("moon_violet", moon_violet), ("ember_bloom", ember_bloom)):
        save(draw(), name)
        plant(name)
        loot(name, [self_pool(name)])
    for name, draw in (("crescent_kelp", crescent_kelp), ("regolith_coral", regolith_coral), ("star_anemone", star_anemone)):
        save(draw(), name)
        plant(name)
        loot(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}], "conditions": [SHEARS]}]
             if name == "crescent_kelp" else [self_pool(name)])
    save(scarlet_magma(), "scarlet_magma")
    cube("scarlet_magma")
    loot("scarlet_magma", [self_pool("scarlet_magma")])
    save(scarlet_ash(), "scarlet_ash")


# ------------------------------------------------------------------ v2.11.2: the Crescent's seas

def crystal(dark, mid, light, seed, glow=False):
    n = tile_noise(16, 4, seed) * 0.6 + tile_noise(16, 2, seed + 1) * 0.4
    img = mix(dark, mid, n)
    rng = np.random.default_rng(seed + 2)
    # facets: light diagonal streaks, as on amethyst
    for _ in range(5):
        x, y = rng.integers(0, 16, 2)
        for k in range(int(rng.integers(3, 6))):
            img[(y + k) % 16, (x + k) % 16] = hexa(light)
            img[(y + k) % 16, (x + k + 1) % 16] = img[(y + k) % 16, (x + k + 1) % 16] * 0.6 + hexa(light) * 0.4
    if glow:
        for _ in range(7):
            x, y = rng.integers(0, 16, 2)
            img[y, x] = hexa("fff4ff")
    return img


def lunar_vent_top():
    n = tile_noise(16, 4, 331) * 0.6 + tile_noise(16, 2, 332) * 0.4
    img = mix("4a4552", "6e6878", n)
    y, x = np.mgrid[0:16, 0:16]
    r = np.sqrt((x - 7.5) ** 2 + (y - 7.5) ** 2)
    glow = np.clip(1.0 - (r - 2.0) / 3.5, 0, 1)[..., None]
    img = img * (1 - glow) + (hexa("8ff8ec") * 0.6 + hexa("ffffff") * 0.4) * glow
    img[r < 2.2] = hexa("e8fffc")
    return img


def lunar_vent_side():
    n = tile_noise(16, 4, 333) * 0.6 + tile_noise(16, 2, 334) * 0.4
    img = mix("3e3a46", "625c6c", n)
    rng = np.random.default_rng(335)
    for _ in range(4):
        x = int(rng.integers(1, 15))
        for yy in range(0, int(rng.integers(3, 7))):
            img[yy, x] = hexa("5fd8c8") * 0.7 + img[yy, x] * 0.3
    return img


def moon_lily():
    img = sprite()
    y, x = np.mgrid[0:16, 0:16]
    r = np.sqrt((x - 7.5) ** 2 + (y - 7.5) ** 2)
    pad = (r <= 7.2) & ~((x >= 8) & (np.abs(y - 7.5) < 1.2 + (x - 8) * 0.35))  # a pad with its notch
    img[pad] = np.concatenate([hexa("3a2a6e"), [255]])
    img[pad & (r > 5.8)] = np.concatenate([hexa("2a1e52"), [255]])
    for k in range(1, 7):  # veins
        for vx, vy in ((7 - k, 7), (7, 7 - k), (7, 8 + k), (7 - k, 8 + k // 2)):
            if 0 <= vx < 16 and 0 <= vy < 16 and pad[vy, vx]:
                img[vy, vx, :3] = hexa("5a48a0")
    # the flower, glowing
    for dx, dy, c in ((0, 0, "fffbe8"), (-1, 0, "e8d8ff"), (1, 0, "e8d8ff"), (0, -1, "e8d8ff"), (0, 1, "e8d8ff"),
                      (-2, 0, "b490ff"), (2, 0, "b490ff"), (0, -2, "b490ff"), (0, 2, "b490ff"),
                      (-1, -1, "c8a8ff"), (1, 1, "c8a8ff"), (-1, 1, "c8a8ff"), (1, -1, "c8a8ff")):
        put(img, 5 + dx, 6 + dy, c)
    return img


def v2112():
    save(crystal("4a2a7a", "7a4ab8", "c8a0ff", 321), "crescent_crystal")
    save(crystal("7a3aa8", "b070e0", "ffe0ff", 324, glow=True), "lumen_crystal")
    for name in ("crescent_crystal", "lumen_crystal"):
        cube(name)
        loot(name, [self_pool(name)])
    save(lunar_vent_top(), "lunar_vent_top")
    save(lunar_vent_side(), "lunar_vent_side")
    blockstate("lunar_vent")
    model("lunar_vent", "minecraft:block/cube_bottom_top", {"top": f"{MOD}:block/lunar_vent_top", "bottom": f"{MOD}:block/lunar_vent_side",
                                                           "side": f"{MOD}:block/lunar_vent_side"})
    item_block("lunar_vent")
    loot("lunar_vent", [self_pool("lunar_vent")])
    save(moon_lily(), "moon_lily")
    blockstate("moon_lily")
    model("moon_lily", "minecraft:block/lily_pad", {"texture": f"{MOD}:block/moon_lily", "particle": f"{MOD}:block/moon_lily"}, "minecraft:cutout")
    item_sprite("moon_lily")
    loot("moon_lily", [self_pool("moon_lily")])


# ------------------------------------------------------------------ data

def blockstate(name, model=None):
    write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"": {"model": model or f"{MOD}:block/{name}"}}})


def model(name, parent, textures, render=None):
    m = {"parent": parent, "textures": textures}
    if render:
        m["render_type"] = render
    write(os.path.join(ASSETS, "models", "block", name + ".json"), m)


def item_block(name):
    write(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": f"{MOD}:block/{name}"})


def item_sprite(name):
    write(os.path.join(ASSETS, "models", "item", name + ".json"),
          {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/{name}"}})


def loot(name, pools):
    write(os.path.join(DATA, "loot_tables", "blocks", name + ".json"), {"type": "minecraft:block", "pools": pools})


def self_pool(name):
    return {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}


SILK = {"condition": "minecraft:match_tool", "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
SHEARS = {"condition": "minecraft:match_tool", "predicate": {"items": ["minecraft:shears"]}}
SHEARS_OR_SILK = {"condition": "minecraft:any_of", "terms": [SHEARS, SILK]}


def cube(name, render=None):
    blockstate(name)
    model(name, "minecraft:block/cube_all", {"all": f"{MOD}:block/{name}"}, render)
    item_block(name)


def plant(name):
    blockstate(name)
    model(name, "minecraft:block/cross", {"cross": f"{MOD}:block/{name}"}, "minecraft:cutout")
    item_sprite(name)


def log(name):
    write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
        "axis=y": {"model": f"{MOD}:block/{name}"},
        "axis=z": {"model": f"{MOD}:block/{name}", "x": 90},
        "axis=x": {"model": f"{MOD}:block/{name}", "x": 90, "y": 90}}})
    model(name, "minecraft:block/cube_column", {"end": f"{MOD}:block/{name}_top", "side": f"{MOD}:block/{name}"})
    item_block(name)
    loot(name, [self_pool(name)])


def leaves_loot(name, sapling):
    pools = [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"{MOD}:{name}", "conditions": [SHEARS_OR_SILK]},
        {"type": "minecraft:item", "name": f"{MOD}:{sapling}", "conditions": [
            {"condition": "minecraft:survives_explosion"},
            {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.05, 0.0625, 0.083333336, 0.1]}]}]}]},
             {"rolls": 1, "bonus_rolls": 0, "conditions": [{"condition": "minecraft:inverted", "term": SHEARS_OR_SILK}],
              "entries": [{"type": "minecraft:item", "name": "minecraft:stick", "conditions": [
                  {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.02, 0.022222223, 0.025, 0.033333335, 0.1]}],
                  "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1.0, "max": 2.0}},
                                {"function": "minecraft:explosion_decay"}]}]}]
    loot(name, pools)


def recipes():
    rec = os.path.join(DATA, "recipes")
    for wood in ("jade", "crescent", "charred"):
        write(os.path.join(rec, f"{wood}_planks.json"), {
            "type": "minecraft:crafting_shapeless", "category": "building", "group": "planks",
            "ingredients": [{"tag": f"{MOD}:{wood}_logs"}], "result": {"item": f"{MOD}:{wood}_planks", "count": 4}})
    write(os.path.join(rec, "pale_glass.json"), {
        "type": "minecraft:smelting", "category": "blocks", "ingredient": {"item": f"{MOD}:pale_sand"},
        "result": "minecraft:glass", "experience": 0.1, "cookingtime": 200})


def tags():
    root = os.path.join(ROOT, "data", "minecraft", "tags", "blocks")
    items = os.path.join(ROOT, "data", "minecraft", "tags", "items")

    def add(folder, tag, names):
        path = os.path.join(folder, tag + ".json")
        t = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}
        for n in names:
            if f"{MOD}:{n}" not in t["values"]:
                t["values"].append(f"{MOD}:{n}")
        write(path, t)

    logs = ["jade_log", "crescent_log", "charred_log"]
    planks_ = ["jade_planks", "crescent_planks", "charred_planks"]
    leaves_ = ["jade_leaves", "crescent_leaves"]
    saplings = ["jade_sapling", "crescent_sapling"]
    plants_ = ["selenian_grass", "jade_fern", "violet_tuft", "ember_shrub"]
    flowers = ["moonbloom", "starpetal"] + list(NEW_FLOWERS) + ["moon_violet", "ember_bloom"]
    leaves_ += ["jade_blossom_leaves"]
    add(root, "tall_flowers", ["moon_lantern"])
    add(items, "tall_flowers", ["moon_lantern"])
    add(root, "replaceable_by_trees", ["tall_selenian_grass", "moon_lantern"])
    add(root, "dirt", ["selenian_grass_block", "selenian_soil"])
    add(root, "sand", ["pale_sand"])
    add(root, "logs", logs)
    add(root, "planks", planks_)
    add(root, "leaves", leaves_)
    add(root, "saplings", saplings)
    add(root, "small_flowers", flowers)
    add(root, "flowers", flowers)
    add(root, "replaceable_by_trees", plants_ + flowers)
    add(root, "mineable/axe", logs + planks_)
    add(root, "mineable/hoe", leaves_)
    add(root, "mineable/shovel", ["selenian_grass_block", "selenian_soil", "pale_sand"])
    add(root, "mineable/pickaxe", ["scorched_rock", "scarlet_magma", "crescent_crystal", "lumen_crystal", "lunar_vent"])
    add(root, "overworld_carver_replaceables", ["selenian_grass_block", "selenian_soil", "pale_sand", "scorched_rock"])
    add(root, "features_cannot_replace", ["lunar_bedrock"])
    add(root, "dragon_immune", ["lunar_bedrock"])
    add(root, "wither_immune", ["lunar_bedrock"])
    add(items, "logs", logs)
    add(items, "planks", planks_)
    add(items, "leaves", leaves_)
    add(items, "saplings", saplings)
    add(items, "small_flowers", flowers)
    add(items, "flowers", flowers)
    add(items, "dirt", ["selenian_grass_block", "selenian_soil"])
    add(items, "sand", ["pale_sand"])
    add(items, "smelts_to_glass", ["pale_sand"])


def main():
    # ground
    save(soil(), "selenian_soil")
    save(grass_top(), "selenian_grass_block_top")
    save(grass_side(), "selenian_grass_block_side")
    save(pale_sand(), "pale_sand")
    save(scorched_rock(), "scorched_rock")
    save(lunar_bedrock(), "lunar_bedrock")
    blockstate("selenian_grass_block")
    model("selenian_grass_block", "minecraft:block/cube_bottom_top", {
        "top": f"{MOD}:block/selenian_grass_block_top", "side": f"{MOD}:block/selenian_grass_block_side",
        "bottom": f"{MOD}:block/selenian_soil"})
    item_block("selenian_grass_block")
    loot("selenian_grass_block", [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"{MOD}:selenian_grass_block", "conditions": [SILK]},
        {"type": "minecraft:item", "name": f"{MOD}:selenian_soil", "conditions": [{"condition": "minecraft:survives_explosion"}]}]}]}])
    for name in ("selenian_soil", "pale_sand", "scorched_rock"):
        cube(name)
        loot(name, [self_pool(name)])
    cube("lunar_bedrock")

    # woods
    jade_bark = bark("2c5a54", "4f8f84", 171, vein="7fe8cc")
    save(jade_bark, "jade_log")
    save(log_top(jade_bark, "4aa58a", "8fdcc2"), "jade_log_top")
    save(planks("4a9a84", "8fd4bc", 172), "jade_planks")
    save(leaves("1f8a68", "4fd49c", "b8ffe8", 173), "jade_leaves")
    save(sapling("2c5a54", "1f8a68", "5fe0aa", 174), "jade_sapling")
    cres_bark = bark("2a1f40", "4c3a6e", 181, vein="b48cff")
    save(cres_bark, "crescent_log")
    save(log_top(cres_bark, "6a4f9a", "a88ad6"), "crescent_log_top")
    save(planks("6a5590", "a690cc", 182), "crescent_planks")
    save(leaves("5a2fa8", "9a6ae0", "e2d0ff", 183), "crescent_leaves")
    save(sapling("2a1f40", "5a2fa8", "a87cf0", 184), "crescent_sapling")
    char_bark = bark("151112", "2c2426", 191, vein="b8421a")
    save(char_bark, "charred_log")
    save(log_top(char_bark, "1f1718", "4a2e26"), "charred_log_top")
    save(planks("231c1d", "4a3a36", 192), "charred_planks")
    for wood in ("jade", "crescent", "charred"):
        log(f"{wood}_log")
        cube(f"{wood}_planks")
        loot(f"{wood}_planks", [self_pool(f"{wood}_planks")])
    for wood in ("jade", "crescent"):
        cube(f"{wood}_leaves", "minecraft:cutout_mipped")
        leaves_loot(f"{wood}_leaves", f"{wood}_sapling")
        plant(f"{wood}_sapling")
        loot(f"{wood}_sapling", [self_pool(f"{wood}_sapling")])

    # plants
    save(selenian_grass(), "selenian_grass")
    save(jade_fern(), "jade_fern")
    save(flower("2a8f6a", "3fe8d0", "f6fff8", 201), "moonbloom")
    save(flower("3a8a6a", "e6ecff", "ffe48a", 202, star=True), "starpetal")
    save(violet_tuft(), "violet_tuft")
    save(ember_shrub(), "ember_shrub")
    for name in ("selenian_grass", "jade_fern", "violet_tuft", "ember_shrub"):
        plant(name)
        loot(name, [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                     "conditions": [SHEARS]}])
    for name in ("moonbloom", "starpetal"):
        plant(name)
        loot(name, [self_pool(name)])

    v210()
    v211()
    v2111()
    v2112()
    recipes()
    tags()
    print("Behemoon blocks written")


if __name__ == "__main__":
    main()
    # v2.12.0: the art director's kit goes over the procedural textures (logs, planks, lunar stone)
    import apply_assets_kit
    apply_assets_kit.main()
    import make_behemoon_sets  # v2.12.0: the materials' loot, recipes, tags and names
    make_behemoon_sets.main()
