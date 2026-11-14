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
            "ingredients": [{"item": f"{MOD}:{wood}_log"}], "result": {"item": f"{MOD}:{wood}_planks", "count": 4}})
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
    flowers = ["moonbloom", "starpetal"]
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
    add(root, "mineable/pickaxe", ["scorched_rock"])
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

    recipes()
    tags()
    print("Behemoon blocks written")


if __name__ == "__main__":
    main()
