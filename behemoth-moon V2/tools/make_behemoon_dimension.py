"""
The dimension of Behemoon - the skeleton (v2.8.0): dimension type, generator, the four biomes of the moon, and its
three base blocks (textures, models, loot, tags).

  Biomes (multi_noise; the terrain itself is shaped like the Overworld's - tools/data/vanilla_overworld_noise_settings.json,
  Minecraft 1.20.1, from misode/mcmeta):
    selenian_vale   - the Seleniens: green-jade plains and turquoise rivers, a bright sky (two suns, drawn by the mod)
    regolith_seas   - the People of the Crescent: violet, translucent seas and islands of regolith, a grey-orange sky;
                      also a strip of regolith dunes between the two warring lands (the neutral ground)
    scarlet_wastes  - the Scarlet Legion: dull ash lands, blood-red sky, lava lakes
    scarlet_sea     - the Legion's red sea
  Placement: low continentalness = sea (regolith_seas, or scarlet_sea where hot); on land, cold = selenian_vale,
  temperate = regolith dunes, hot = scarlet_wastes. So the Seleniens and the Legion never touch: the Crescent's
  seas and dunes lie between them.

  Blocks: lunar_stone (the moon's rock, everywhere underground), regolith (falling violet-grey sand), scarlet_ash.

    python tools/make_behemoon_dimension.py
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


def value_noise(n, cell, seed):
    rng = np.random.default_rng(seed)
    g = rng.random((n // cell + 2, n // cell + 2))
    y, x = np.mgrid[0:n, 0:n] / cell
    x0, y0 = x.astype(int), y.astype(int)
    fx, fy = x - x0, y - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a = g[y0, x0] * (1 - fx) + g[y0, x0 + 1] * fx
    b = g[y0 + 1, x0] * (1 - fx) + g[y0 + 1, x0 + 1] * fx
    return a * (1 - fy) + b * fy


def save_png(rgb, name):
    img = np.clip(rgb, 0, 255).astype(np.uint8)
    path = os.path.join(ASSETS, "textures", "block", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(img, "RGB").save(path)


# ------------------------------------------------------------------ textures

def lunar_stone():
    """Pale blue-grey moon rock, with soft craters and specks of glassy dust."""
    n = value_noise(16, 4, 11) * 0.6 + value_noise(16, 2, 12) * 0.4
    dark, light = hexa("6d7486"), hexa("aab2c4")
    img = dark * (1 - n[..., None]) + light * n[..., None]
    rng = np.random.default_rng(13)
    for cx, cy, r in ((4, 5, 2.2), (11, 10, 1.6), (12, 3, 1.1)):
        y, x = np.mgrid[0:16, 0:16]
        d = np.sqrt((x - cx) ** 2 + (y - cy) ** 2)
        img[d < r] *= 0.86
        rim = (d >= r) & (d < r + 0.9) & (y < cy)
        img[rim] = img[rim] * 0.8 + light * 0.25
    for _ in range(6):
        x, y = rng.integers(0, 16, 2)
        img[y, x] = hexa("d8e4f2")
    return img


def regolith():
    """Fine violet-grey dust of the Regolith Seas."""
    n = value_noise(16, 2, 21) * 0.5 + value_noise(16, 4, 22) * 0.5
    dark, light = hexa("6f6584"), hexa("a597bc")
    img = dark * (1 - n[..., None]) + light * n[..., None]
    rng = np.random.default_rng(23)
    for _ in range(14):
        x, y = rng.integers(0, 16, 2)
        img[y, x] = img[y, x] * 0.7 + hexa("d6c8ee") * 0.3 if rng.random() < 0.5 else img[y, x] * 0.8
    return img


def scarlet_ash():
    """Dull, scorched ash of the Legion's lands, with dried-blood streaks and a few embers' marks."""
    n = value_noise(16, 4, 31) * 0.6 + value_noise(16, 2, 32) * 0.4
    dark, light = hexa("3e2a26"), hexa("6e4b42")
    img = dark * (1 - n[..., None]) + light * n[..., None]
    streak = value_noise(16, 8, 33)
    img[streak > 0.72] = img[streak > 0.72] * 0.6 + hexa("7a1a14") * 0.4
    rng = np.random.default_rng(34)
    for _ in range(5):
        x, y = rng.integers(0, 16, 2)
        img[y, x] = hexa("2a1a17")
    return img


# ------------------------------------------------------------------ blocks

BLOCKS = {"lunar_stone": (lunar_stone, "pickaxe"), "regolith": (regolith, "shovel"), "scarlet_ash": (scarlet_ash, "shovel")}


def blocks():
    for name, (paint, tool) in BLOCKS.items():
        save_png(paint(), name)
        write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"": {"model": f"{MOD}:block/{name}"}}})
        write(os.path.join(ASSETS, "models", "block", name + ".json"),
              {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/{name}"}})
        write(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": f"{MOD}:block/{name}"})
        write(os.path.join(DATA, "loot_tables", "blocks", name + ".json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    tags = os.path.join(ROOT, "data", "minecraft", "tags", "blocks")
    for tool in ("pickaxe", "shovel"):
        path = os.path.join(tags, "mineable", tool + ".json")
        tag = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}
        for name, (_, t) in BLOCKS.items():
            if t == tool and f"{MOD}:{name}" not in tag["values"]:
                tag["values"].append(f"{MOD}:{name}")
        write(path, tag)
    # the caves and canyons carve the moon's rock too
    path = os.path.join(tags, "overworld_carver_replaceables.json")
    write(path, {"replace": False, "values": [f"{MOD}:{n}" for n in BLOCKS]})


# ------------------------------------------------------------------ the dimension

def block(name, **props):
    state = {"Name": name}
    if props:
        state["Properties"] = props
    return {"type": "minecraft:block", "result_state": state}


def cond(test, then):
    return {"type": "minecraft:condition", "if_true": test, "then_run": then}


def seq(*rules):
    return {"type": "minecraft:sequence", "sequence": list(rules)}


def floor(add_depth=False, offset=0):
    return {"type": "minecraft:stone_depth", "offset": offset, "add_surface_depth": add_depth, "secondary_depth_range": 0,
            "surface_type": "floor"}


CEILING = {"type": "minecraft:stone_depth", "offset": 0, "add_surface_depth": False, "secondary_depth_range": 0, "surface_type": "ceiling"}
ABOVE_WATER = {"type": "minecraft:water", "offset": -1, "surface_depth_multiplier": 0, "add_stone_depth": False}


def biome_is(*names):
    return {"type": "minecraft:biome", "biome_is": [f"{MOD}:{n}" for n in names]}


def surface_rule():
    lunar = block(f"{MOD}:lunar_stone")
    return seq(
        cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
              "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, block("minecraft:bedrock")),
        cond({"type": "minecraft:above_preliminary_surface"}, seq(
            # the Seleniens: jade grass over earth; white sand under the turquoise rivers
            cond(biome_is("selenian_vale"), seq(
                cond(floor(), seq(cond(ABOVE_WATER, block("minecraft:grass_block", snowy="false")), block("minecraft:sand"))),
                cond(floor(add_depth=True), seq(cond(ABOVE_WATER, block("minecraft:dirt")), block("minecraft:sand"))),
            )),
            # the Crescent: regolith everywhere, held up by rock over caves so it does not pour into them
            cond(biome_is("regolith_seas"), seq(
                cond(CEILING, lunar),
                cond(floor(add_depth=True), block(f"{MOD}:regolith")),
            )),
            # the Legion: ash over blackstone
            cond(biome_is("scarlet_wastes", "scarlet_sea"), seq(
                cond(floor(), block(f"{MOD}:scarlet_ash")),
                cond(floor(add_depth=True), block("minecraft:blackstone")),
            )),
        )),
    )


def noise_settings():
    base = json.load(open(os.path.join(os.path.dirname(__file__), "data", "vanilla_overworld_noise_settings.json")))
    base["default_block"] = {"Name": f"{MOD}:lunar_stone"}
    base["ore_veins_enabled"] = False
    base["surface_rule"] = surface_rule()
    return base


def biome_entry(name, temperature, continentalness):
    full = [-1.0, 1.0]
    return {"biome": f"{MOD}:{name}", "parameters": {
        "temperature": temperature, "humidity": full, "continentalness": continentalness,
        "erosion": full, "weirdness": full, "depth": 0.0, "offset": 0.0}}


SEA = [-1.2, -0.11]
LAND = [-0.11, 1.0]


def dimension():
    write(os.path.join(DATA, "dimension_type", "behemoon.json"), {
        "ultrawarm": False, "natural": True, "piglin_safe": False, "respawn_anchor_works": False, "bed_works": True,
        "has_raids": False, "has_skylight": True, "has_ceiling": False, "coordinate_scale": 1.0, "ambient_light": 0.0,
        "logical_height": 384, "min_y": -64, "height": 384, "infiniburn": "#minecraft:infiniburn_overworld",
        "effects": f"{MOD}:behemoon",
        "monster_spawn_light_level": {"type": "minecraft:uniform", "value": {"min_inclusive": 0, "max_inclusive": 7}},
        "monster_spawn_block_light_limit": 0})
    write(os.path.join(DATA, "worldgen", "noise_settings", "behemoon.json"), noise_settings())
    write(os.path.join(DATA, "dimension", "behemoon.json"), {
        "type": f"{MOD}:behemoon",
        "generator": {"type": "minecraft:noise", "settings": f"{MOD}:behemoon", "biome_source": {
            "type": "minecraft:multi_noise", "biomes": [
                biome_entry("selenian_vale", [-1.0, -0.15], LAND),
                biome_entry("regolith_seas", [-0.15, 0.2], LAND),
                biome_entry("regolith_seas", [-1.0, 0.2], SEA),
                biome_entry("scarlet_wastes", [0.2, 1.0], LAND),
                biome_entry("scarlet_sea", [0.2, 1.0], SEA),
            ]}}})


def features(**steps):
    out = [[] for _ in range(11)]
    for step, names in steps.items():
        out[int(step[1:])] = names
    out[10] = ["minecraft:freeze_top_layer"]
    return out


CARVERS = {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"]}


def biome(name, precipitation, temperature, downfall, sky, fog, water, water_fog, grass, foliage, feats, particle=None):
    effects = {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": water_fog,
               "grass_color": grass, "foliage_color": foliage,
               "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}}
    if particle:
        effects["particle"] = particle
    write(os.path.join(DATA, "worldgen", "biome", name + ".json"), {
        "has_precipitation": precipitation, "temperature": temperature, "downfall": downfall, "effects": effects,
        "spawners": {}, "spawn_costs": {}, "carvers": CARVERS, "features": feats})


def biomes():
    biome("selenian_vale", True, 0.8, 0.5, 0x8FD8F2, 0xC4F2EC, 0x2FD8C8, 0x0F6E66, 0x5FD39A, 0x3FBF8A,
          features(s9=["minecraft:patch_grass_plain", "minecraft:flower_plains"]))
    biome("regolith_seas", False, 0.9, 0.0, 0xB39C88, 0xCBA68C, 0x9B6BFF, 0x3A2070, 0x8A78A8, 0x8E5CD6, features())
    ash = {"options": {"type": "minecraft:ash"}, "probability": 0.012}
    biome("scarlet_wastes", False, 2.0, 0.0, 0xB3261E, 0x5A1A14, 0xB0221A, 0x3A0A08, 0x6B4A3A, 0x8A1A1A,
          features(s1=["minecraft:lake_lava_surface", "minecraft:lake_lava_underground"]), ash)
    biome("scarlet_sea", False, 2.0, 0.0, 0xB3261E, 0x5A1A14, 0xB0221A, 0x3A0A08, 0x6B4A3A, 0x8A1A1A, features(), ash)


def main():
    blocks()
    dimension()
    biomes()
    print("Behemoon: dimension, 4 biomes and 3 blocks written")


if __name__ == "__main__":
    main()
