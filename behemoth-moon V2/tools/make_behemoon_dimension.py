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

  v2.9.0 - the lands take shape, and only the moon's own blocks (tools/make_behemoon_blocks.py) lie on them:
    the terrain is the Overworld's, but its continentalness and erosion are bent by the temperature (the same noise that
    places the biomes), so each land gets its own relief: long prairies and small hills over the Seleniens (erosion
    raised), a sea dotted with islands rising into small mountains for the Crescent (continentalness lowered, then
    steep), great mountains over the Legion (erosion lowered). Density functions: data/behemothmoon/worldgen/
    density_function/behemoon/ (vanilla ones copied from tools/data/vanilla_overworld_df, Minecraft 1.20.1).
    Trees (jade small and immense, Crescent trees, charred dead trees), grass and flowers, lava lakes walled with
    scorched rock: configured and placed features behemothmoon:behemoon/...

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
        if name != "scarlet_ash":  # v2.11.2: its texture is drawn by make_behemoon_blocks.py (redrawn at Alexandre's request)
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
    tag = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}
    tag["values"] += [f"{MOD}:{n}" for n in BLOCKS if f"{MOD}:{n}" not in tag["values"]]
    write(path, tag)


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


STEEP = {"type": "minecraft:steep"}


def y_above(y):
    return {"type": "minecraft:y_above", "anchor": {"absolute": y}, "surface_depth_multiplier": 0, "add_stone_depth": False}


def not_(test):
    return {"type": "minecraft:not", "invert": test}


def surface_rule():
    lunar = block(f"{MOD}:lunar_stone")
    sand = block(f"{MOD}:pale_sand")
    scorched = block(f"{MOD}:scorched_rock")
    return seq(
        cond({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
              "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, block(f"{MOD}:lunar_bedrock")),
        cond({"type": "minecraft:above_preliminary_surface"}, seq(
            # the Seleniens: jade grass over Selenian soil; white sand on the shores and under the turquoise waters
            cond(biome_is("selenian_vale"), seq(
                cond(floor(), seq(cond(ABOVE_WATER, cond(y_above(64), block(f"{MOD}:selenian_grass_block"))), sand)),
                cond(floor(add_depth=True), seq(cond(ABOVE_WATER, cond(y_above(64), block(f"{MOD}:selenian_soil"))), sand)),
            )),
            # the Crescent: regolith, held up by rock over caves so it does not pour into them; bare moon rock on the
            # cliffs and the tops of the islands' mountains
            cond(biome_is("regolith_seas"), seq(
                cond(CEILING, lunar),
                cond(floor(), seq(cond(STEEP, lunar), cond(y_above(118), lunar))),
                cond(floor(add_depth=True), block(f"{MOD}:regolith")),
            )),
            # the Legion: ash over scorched rock; bare burnt rock on the slopes, the high peaks and in patches
            cond(biome_is("scarlet_wastes", "scarlet_sea"), seq(
                cond(floor(), seq(
                    cond(STEEP, scorched),
                    cond(y_above(150), scorched),
                    cond({"type": "minecraft:noise_threshold", "noise": "minecraft:surface", "min_threshold": 0.3, "max_threshold": 1.0}, scorched),
                    block(f"{MOD}:scarlet_ash"))),
                cond(floor(add_depth=True), scorched),
            )),
        )),
        # v2.12.0: the deep lunar stone, under Y = 0 (blended from -8 to +8), before the ores are laid in it
        cond({"type": "minecraft:vertical_gradient", "random_name": f"{MOD}:deep_lunar_stone",
              "true_at_and_below": {"absolute": -8}, "false_at_and_above": {"absolute": 8}},
             block(f"{MOD}:deep_lunar_stone", axis="y")),
    )


# ------------------------------------------------------------------ the relief of each land

DF = f"{MOD}:behemoon/"
VANILLA_DF = os.path.join(os.path.dirname(__file__), "data", "vanilla_overworld_df")


def point(location, value, derivative=0.0):
    return {"location": location, "value": value, "derivative": derivative}


def linear(coordinate, pairs):
    """A spline through these (input, output) points, straight between them (Hermite with the mean slopes)."""
    pts = []
    for i, (x, y) in enumerate(pairs):
        if i == 0:
            d = (pairs[1][1] - y) / (pairs[1][0] - x)
        elif i == len(pairs) - 1:
            d = (y - pairs[i - 1][1]) / (x - pairs[i - 1][0])
        else:
            d = ((pairs[i + 1][1] - pairs[i - 1][1]) / (pairs[i + 1][0] - pairs[i - 1][0]))
        pts.append(point(x, y, d))
    return {"coordinate": coordinate, "points": pts}


def by_land(vale, crescent, legion):
    """Blends three values (splines) along the temperature: the Seleniens (cold), the Crescent (temperate), the Legion
    (hot). The blends straddle the biome borders (-0.15 and 0.2)."""
    return {"type": "minecraft:flat_cache", "argument": {"type": "minecraft:spline", "spline": {
        "coordinate": DF + "temperature",
        "points": [point(-0.30, vale), point(-0.05, crescent), point(0.12, crescent), point(0.32, legion)]}}}


def density_functions():
    out = os.path.join(DATA, "worldgen", "density_function", "behemoon")
    shifted = lambda noise: {"type": "minecraft:flat_cache", "argument": {
        "type": "minecraft:shifted_noise", "noise": noise, "shift_x": "minecraft:shift_x", "shift_y": 0.0,
        "shift_z": "minecraft:shift_z", "xz_scale": 0.25, "y_scale": 0.0}}
    write(os.path.join(out, "temperature.json"), shifted("minecraft:temperature"))
    write(os.path.join(out, "raw_continents.json"), shifted("minecraft:continentalness"))
    write(os.path.join(out, "raw_erosion.json"), shifted("minecraft:erosion"))
    c, e = DF + "raw_continents", DF + "raw_erosion"
    # continentalness: < -0.11 is sea. The vale is mostly land; the Crescent's seas rise into islands only where the
    # land is strong, and steeply; the Legion has its red sea and wide lands.
    write(os.path.join(out, "continents.json"), by_land(
        linear(c, [(-1.2, -0.32), (1.0, 0.78)]),
        # v2.11.2: above all a sea, with islands only where the land is strongest (Alexandre found only mountains)
        linear(c, [(-1.2, -0.62), (0.25, -0.35), (0.42, -0.12), (0.6, 0.12), (1.0, 0.45)]),
        linear(c, [(-1.2, -0.71), (1.0, 1.05)])))
    # erosion: high = flat, low = mountains. Prairies and small hills; mountainous islands; great mountains.
    write(os.path.join(out, "erosion.json"), by_land(
        linear(e, [(-1.0, -0.07), (1.0, 0.43)]),
        linear(e, [(-1.0, -0.88), (1.0, -0.12)]),
        linear(e, [(-1.0, -1.05), (1.0, -0.05)])))
    rename = {f"minecraft:overworld/{n}": DF + n for n in ("continents", "erosion", "offset", "factor", "jaggedness", "depth", "sloped_cheese")}

    def renamed(obj):
        text = json.dumps(obj)
        for a, b in rename.items():
            text = text.replace(f'"{a}"', f'"{b}"')
        return json.loads(text)

    for name in ("offset", "factor", "jaggedness", "depth", "sloped_cheese"):
        write(os.path.join(out, name + ".json"), renamed(json.load(open(os.path.join(VANILLA_DF, name + ".json")))))
    return renamed


def noise_settings():
    base = json.load(open(os.path.join(os.path.dirname(__file__), "data", "vanilla_overworld_noise_settings.json")))
    base["default_block"] = {"Name": f"{MOD}:lunar_stone"}
    base["ore_veins_enabled"] = False
    base["surface_rule"] = surface_rule()
    renamed = density_functions()
    router = renamed(base["noise_router"])
    # v2.13.0: great caverns (Alexandre: "je veux pas que ce soit des petits tunnels"): the cheese caves open wider
    # (a lower threshold), larger (a slower noise) and taller (a thinner layering)
    text = json.dumps(router)
    cheese = '"argument1": 0.27, "argument2": {"type": "minecraft:noise", "noise": "minecraft:cave_cheese", "xz_scale": 1.0, "y_scale": 0.6666666666666666}'
    layer = '"argument1": 4.0, "argument2": {"type": "minecraft:square", "argument": {"type": "minecraft:noise", "noise": "minecraft:cave_layer"'
    assert cheese in text and layer in text
    text = text.replace(cheese, '"argument1": 0.1, "argument2": {"type": "minecraft:noise", "noise": "minecraft:cave_cheese", "xz_scale": 0.62, "y_scale": 0.45}')
    text = text.replace(layer, layer.replace("4.0", "2.5"))
    router = json.loads(text)
    router["temperature"] = DF + "temperature"
    base["noise_router"] = router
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
        out[int(step[1:])] = [f"{MOD}:behemoon/{n}" for n in names]
    return out


# ------------------------------------------------------------------ trees, plants and lava lakes

def state(name, **props):
    s = {"Name": name if ":" in name else f"{MOD}:{name}"}
    if props:
        s["Properties"] = props
    return s


def simple(name, **props):
    return {"type": "minecraft:simple_state_provider", "state": state(name, **props)}


def leaves_state(name):
    return simple(name, distance="7", persistent="false", waterlogged="false")


def tree(trunk, trunk_placer, foliage, foliage_placer, dirt, size):
    return {"type": "minecraft:tree", "config": {
        "trunk_provider": simple(trunk, axis="y"), "trunk_placer": trunk_placer,
        "foliage_provider": foliage, "foliage_placer": foliage_placer,
        "minimum_size": size, "dirt_provider": simple(dirt), "decorators": [], "ignore_vines": True, "force_dirt": False}}


def two_layers(limit, lower, upper):
    return {"type": "minecraft:two_layers_feature_size", "limit": limit, "lower_size": lower, "upper_size": upper}


def uniform(lo, hi):
    return {"type": "minecraft:uniform", "value": {"min_inclusive": lo, "max_inclusive": hi}}


def patch(tries, xz, y, provider):
    return {"type": "minecraft:random_patch", "config": {"tries": tries, "xz_spread": xz, "y_spread": y, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": provider}},
        "placement": [{"type": "minecraft:block_predicate_filter",
                       "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}}]}}}


UNDER_WATER = {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:water"}}


def ore_in_sea(name, size):
    """A blob of crystal on the seabed (v2.11.2): it takes the place of the water and of the floor around it."""
    return {"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0.0, "targets": [
        {"target": {"predicate_type": "minecraft:block_match", "block": block}, "state": state(name)}
        for block in ("minecraft:water", f"{MOD}:regolith", f"{MOD}:lunar_stone", f"{MOD}:pale_sand")]}}


def water_patch(tries, xz, y, provider):
    """Plants of the riverbed: placed only in water (they hold their own water)."""
    return {"type": "minecraft:random_patch", "config": {"tries": tries, "xz_spread": xz, "y_spread": y, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": provider}},
        "placement": [{"type": "minecraft:block_predicate_filter",
                       "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:water"}}]}}}


def two_rock_ore(name, size, discard=0.0):
    """v2.12.0: an ore in both rocks - <name>_ore in the lunar stone, deep_<name>_ore in the deep lunar stone."""
    return {"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": discard, "targets": [
        {"target": {"predicate_type": "minecraft:block_match", "block": f"{MOD}:lunar_stone"}, "state": state(f"{name}_ore")},
        {"target": {"predicate_type": "minecraft:block_match", "block": f"{MOD}:deep_lunar_stone"}, "state": state(f"deep_{name}_ore")}]}}


def rock_vein(block, size):
    return {"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0.0, "targets": [
        {"target": {"predicate_type": "minecraft:block_match", "block": f"{MOD}:{rock}"}, "state": state(block)}
        for rock in ("lunar_stone", "deep_lunar_stone")]}}


def simple_provider(name, **props):
    return {"type": "minecraft:simple_state_provider", "state": state(name, **props)}


def geode(inner, middle, outer, bud):
    return {"type": "minecraft:geode", "config": {
        "blocks": {"filling_provider": simple_provider("minecraft:air"),
                   "inner_layer_provider": simple_provider(inner),
                   "alternate_inner_layer_provider": simple_provider(inner),
                   "middle_layer_provider": simple_provider(middle),
                   "outer_layer_provider": simple_provider(outer, axis="y") if outer == "deep_lunar_stone" else simple_provider(outer),
                   "inner_placements": [state(bud, facing="up", waterlogged="false")],
                   "cannot_replace": "#minecraft:features_cannot_replace", "invalid_blocks": "#minecraft:geode_invalid_blocks"},
        "layers": {"filling": 1.7, "inner_layer": 2.2, "middle_layer": 3.2, "outer_layer": 4.2},
        "crack": {"generate_crack_chance": 0.9, "base_crack_size": 2.0, "crack_point_offset": 2},
        "use_potential_placements_chance": 0.35, "use_alternate_layer0_chance": 0.0,
        "placements_require_layer0_alternate": False,
        "outer_wall_distance": uniform(4, 6), "distribution_points": uniform(3, 4), "point_offset": uniform(1, 2),
        "min_gen_offset": -16, "max_gen_offset": 16, "noise_multiplier": 0.05, "invalid_blocks_threshold": 1}}


def weighted(*pairs):
    return {"type": "minecraft:weighted_state_provider", "entries": [{"weight": w, "data": state(n)} for n, w in pairs]}


def moss_patch(ground, surface, vegetation, chance, radius=(4, 7)):
    """v2.13.0: a carpet of moss on a cave floor or ceiling, with plants (or vines) on it."""
    return {"type": "minecraft:vegetation_patch", "config": {
        "replaceable": f"#{MOD}:cave_replaceable", "ground_state": simple_provider(ground), "surface": surface,
        "depth": 1, "extra_bottom_block_chance": 0.0, "vertical_range": 5, "vegetation_chance": chance,
        "xz_radius": uniform(*radius), "extra_edge_column_chance": 0.3,
        "vegetation_feature": {"feature": vegetation, "placement": []}}}


def plants(*pairs):
    return {"type": "minecraft:simple_block", "config": {"to_place": weighted(*pairs)}}


def vines(name):
    return {"type": "minecraft:block_column", "config": {
        "direction": "down", "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}, "prioritize_tip": True,
        "layers": [{"height": uniform(1, 6), "provider": simple_provider(name, tip="false")},
                   {"height": 1, "provider": simple_provider(name, tip="true")}]}}


def underground():
    """v2.12.0: the ores, the lichen, the geodes and the ember veins (the art director's kit). v2.13.0: more ore (and it
    glows), coal and ancient debris everywhere, and the great caves' life: moss, plants, vines, crystal spikes, glowing
    jade trees under the Vale; violet moss, vines and spikes under the Crescent; magma, red crystal and spikes, lava
    lakes under the Legion."""
    return {
        "selenite_ore": two_rock_ore("selenite", 8),
        "lunar_silver_ore": two_rock_ore("lunar_silver", 10),
        "sanguinite_ore": two_rock_ore("sanguinite", 8),
        "lunar_coal_ore": two_rock_ore("lunar_coal", 16),
        # v2.14.0: the Behemoth's shards lie in every land (common), the heliorite deep down (rare: kit Héliorite)
        "behemoth_ore": two_rock_ore("behemoth", 6),
        # 1 or 2 blocks around the chosen point, each only where the deep lunar stone is (scattered, as the ancient debris)
        "heliorite_ore": {"type": "minecraft:scattered_ore", "config": {"size": 2, "discard_chance_on_air_exposure": 0.0, "targets": [
            {"target": {"predicate_type": "minecraft:block_match", "block": f"{MOD}:deep_lunar_stone"}, "state": state("deep_heliorite_ore")}]}},
        "ancient_debris": {"type": "minecraft:ore", "config": {"size": 3, "discard_chance_on_air_exposure": 0.5, "targets": [
            {"target": {"predicate_type": "minecraft:block_match", "block": f"{MOD}:{rock}"}, "state": {"Name": "minecraft:ancient_debris"}}
            for rock in ("lunar_stone", "deep_lunar_stone")]}},
        "vale_lava_to_water": {"type": f"{MOD}:lava_to_water", "config": {}},
        "vale_cave_floor": moss_patch("jade_moss", "floor", plants(("selenian_grass", 12), ("jade_fern", 6), ("moonbloom", 3),
                                                                   ("starpetal", 2)), 0.55),
        "vale_cave_ceiling": moss_patch("jade_moss", "ceiling", vines("jade_vines"), 0.14),
        "vale_cave_spikes": {"type": f"{MOD}:cave_spikes", "config": {"state": state("jade_spike")}},
        "vale_cave_tree": {"type": "minecraft:huge_red_mushroom", "config": {
            "cap_provider": simple_provider("jade_blossom_leaves", distance="1", persistent="true", waterlogged="false"),
            "stem_provider": simple_provider("jade_log", axis="y"), "foliage_radius": 3}},
        "crescent_cave_floor": moss_patch("crescent_moss", "floor", plants(("violet_tuft", 10), ("moon_violet", 5)), 0.5),
        "crescent_cave_ceiling": moss_patch("crescent_moss", "ceiling", vines("violet_vines"), 0.14),
        "crescent_cave_spikes": {"type": f"{MOD}:cave_spikes", "config": {"state": state("crescent_spike")}},
        "scarlet_cave_magma": moss_patch("scarlet_magma", "floor", plants(("ember_shrub", 3), ("ember_bloom", 2)), 0.12, (2, 5)),
        "scarlet_cave_spikes": {"type": f"{MOD}:cave_spikes", "config": {"state": state("scarlet_spike")}},
        # the Legion's rock is burnt deep down too: great masses of scorched rock in the walls of its caves
        "scarlet_cave_rock": {"type": "minecraft:ore", "config": {"size": 56, "discard_chance_on_air_exposure": 0.0, "targets": [
            {"target": {"predicate_type": "minecraft:block_match", "block": f"{MOD}:{rock}"}, "state": state("scorched_rock")}
            for rock in ("lunar_stone", "deep_lunar_stone")]}},
        "scarlet_geode": geode("scarlet_crystal_block", "scorched_rock", "deep_lunar_stone", "scarlet_crystal"),
        "scarlet_crystal_floor": {"type": "minecraft:simple_block", "config": {"to_place": simple_provider("scarlet_crystal", facing="up", waterlogged="false")}},
        "scarlet_crystal_ceiling": {"type": "minecraft:simple_block", "config": {"to_place": simple_provider("scarlet_crystal", facing="down", waterlogged="false")}},
        "ember_vein": rock_vein("ember_vein", 12),
        "selenite_lichen": {"type": "minecraft:multiface_growth", "config": {
            "block": f"{MOD}:selenite_lichen", "search_range": 6, "chance_of_spreading": 0.35, "can_place_on_floor": False,
            "can_place_on_ceiling": True, "can_place_on_wall": True,
            "can_be_placed_on": [f"{MOD}:lunar_stone", f"{MOD}:deep_lunar_stone"]}},
        "crescent_geode": geode("crescent_geode", "polished_lunar_stone", "deep_lunar_stone", "crescent_bud"),
    }


def configured():
    jade_tree = tree("jade_log", {
        "type": "minecraft:cherry_trunk_placer", "base_height": 6, "height_rand_a": 2, "height_rand_b": 0,
        "branch_count": {"type": "minecraft:weighted_list", "distribution": [
            {"weight": 1, "data": 1}, {"weight": 1, "data": 2}, {"weight": 1, "data": 3}]},
        "branch_horizontal_length": uniform(2, 4),
        "branch_start_offset_from_top": {"min_inclusive": -4, "max_inclusive": -3},
        "branch_end_offset_from_top": uniform(-1, 0)},
        leaves_state("jade_leaves"), {
            "type": "minecraft:cherry_foliage_placer", "radius": 4, "offset": 0, "height": 5,
            "wide_bottom_layer_hole_chance": 0.25, "corner_hole_chance": 0.25,
            "hanging_leaves_chance": 0.16666667, "hanging_leaves_extension_chance": 0.33333334},
        "selenian_soil", two_layers(1, 0, 2))
    # v2.10.0: the great jade trees are drawn by the mod (worldgen/GiantJadeTreeFeature.java)
    jade_giant = {"type": f"{MOD}:giant_jade_tree", "config": {}}
    crescent_tree = tree("crescent_log", {
        "type": "minecraft:bending_trunk_placer", "base_height": 5, "height_rand_a": 3, "height_rand_b": 0,
        "bend_length": uniform(1, 2), "min_height_for_leaves": 3},
        leaves_state("crescent_leaves"),
        # v2.11.1: round crowns (the random-spread crowns were all cut flat at the same height)
        {"type": "minecraft:fancy_foliage_placer", "radius": 2, "offset": 3, "height": 4},
        "regolith", two_layers(1, 0, 1))
    charred_tree = tree("charred_log", {"type": "minecraft:forking_trunk_placer", "base_height": 4, "height_rand_a": 3, "height_rand_b": 3},
                        {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:air"}},
                        {"type": "minecraft:blob_foliage_placer", "radius": 0, "offset": 0, "height": 0},
                        "scarlet_ash", two_layers(1, 0, 1))
    return {
        "jade_tree": jade_tree,
        "jade_giant": jade_giant,
        # v2.18.1: one great jade per territory keeps a Jade Dragon's den (the feature finds its own spot)
        "jade_den": {"type": f"{MOD}:jade_dragon_den", "config": {}},
        "vale_bridge": {"type": f"{MOD}:pont_du_val", "config": {}},  # v2.36.0
        "sanctuary": {"type": f"{MOD}:sanctuaire_de_thalven", "config": {}},  # v2.36.0
        "crescent_tree": crescent_tree,
        "charred_tree": charred_tree,
        "vale_grass": patch(32, 7, 3, simple("selenian_grass")),
        "vale_flowers": patch(64, 7, 3, {"type": "minecraft:weighted_state_provider", "entries": [
            {"weight": 4, "data": state("jade_fern")}, {"weight": 2, "data": state("moonbloom")}, {"weight": 2, "data": state("starpetal")},
            {"weight": 2, "data": state("lunar_lily")}, {"weight": 2, "data": state("jade_bell")}, {"weight": 2, "data": state("starlace")},
            {"weight": 2, "data": state("dawn_tulip")}, {"weight": 1, "data": state("selenite_rose")}, {"weight": 1, "data": state("night_orchid")}]}),
        "vale_tall_plants": patch(24, 6, 3, {"type": "minecraft:weighted_state_provider", "entries": [
            {"weight": 5, "data": state("tall_selenian_grass", half="lower")}, {"weight": 1, "data": state("moon_lantern", half="lower")}]}),
        "violet_tuft": patch(24, 6, 3, simple("violet_tuft")),
        # v2.11.0: the rivers of the vale - seagrass and coral (no light), lumen fronds and moon pearls (they glow)
        "vale_water_plants": water_patch(48, 6, 2, {"type": "minecraft:weighted_state_provider", "entries": [
            {"weight": 6, "data": state("selenian_seagrass")}, {"weight": 2, "data": state("opal_coral")},
            {"weight": 3, "data": state("lumen_frond")}]}),
        "vale_moon_pearls": water_patch(10, 5, 2, simple("moon_pearls")),
        "ember_shrub": patch(12, 6, 3, simple("ember_shrub")),
        # v2.11.1: colour and light for the Crescent's islands and seas, light for the Legion's lands at night
        "moon_violet": patch(20, 6, 3, simple("moon_violet")),
        "crescent_sea_plants": water_patch(64, 7, 3, {"type": "minecraft:weighted_state_provider", "entries": [
            {"weight": 6, "data": state("crescent_kelp")}, {"weight": 3, "data": state("regolith_coral")},
            {"weight": 2, "data": state("star_anemone")}]}),
        "ember_bloom": patch(16, 6, 3, simple("ember_bloom")),
        # v2.11.2: the Crescent's seas: crystal reefs, lunar vents, banks of pale sand, glowing water lilies
        "crescent_reef": ore_in_sea("crescent_crystal", 22),
        "crescent_reef_glow": ore_in_sea("lumen_crystal", 7),
        "lunar_vent": {"type": "minecraft:block_column", "config": {
            "direction": "up", "allowed_placement": {"type": "minecraft:matching_blocks", "blocks": "minecraft:water"},
            "prioritize_tip": True, "layers": [
                {"height": {"type": "minecraft:uniform", "value": {"min_inclusive": 1, "max_inclusive": 4}}, "provider": simple("lunar_stone")},
                {"height": 1, "provider": simple("lunar_vent")}]}},
        "crescent_sand_bank": {"type": "minecraft:disk", "config": {
            "state_provider": {"fallback": {"type": "minecraft:simple_state_provider", "state": state("pale_sand")}, "rules": []},
            "target": {"type": "minecraft:matching_blocks", "blocks": [f"{MOD}:regolith", f"{MOD}:lunar_stone"]},
            "radius": {"type": "minecraft:uniform", "value": {"min_inclusive": 2, "max_inclusive": 5}}, "half_height": 1}},
        "moon_lily": patch(10, 7, 3, simple("moon_lily")),
        "scarlet_magma_vent": {"type": "minecraft:disk", "config": {
            "state_provider": {"fallback": {"type": "minecraft:simple_state_provider", "state": {"Name": f"{MOD}:scarlet_magma"}}, "rules": []},
            "target": {"type": "minecraft:matching_blocks", "blocks": [f"{MOD}:scarlet_ash", f"{MOD}:scorched_rock"]},
            "radius": {"type": "minecraft:uniform", "value": {"min_inclusive": 1, "max_inclusive": 2}}, "half_height": 1}},
        "lava_lake": {"type": "minecraft:lake", "config": {"fluid": simple("minecraft:lava", level="0"), "barrier": simple("scorched_rock")}},
    }


def on_ground(*blocks):
    return {"type": "minecraft:block_predicate_filter", "predicate": {
        "type": "minecraft:matching_blocks", "offset": [0, -1, 0], "blocks": [f"{MOD}:{b}" for b in blocks]}}


SURVIVES_JADE = {"type": "minecraft:block_predicate_filter", "predicate": {
    "type": "minecraft:would_survive", "state": state("jade_sapling", stage="0")}}
SQUARE = {"type": "minecraft:in_square"}
BIOME = {"type": "minecraft:biome"}
DRY = {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0}


def heightmap(kind):
    return {"type": "minecraft:heightmap", "heightmap": kind}


def count(*weights):
    return {"type": "minecraft:count", "count": {"type": "minecraft:weighted_list", "distribution": [
        {"weight": w, "data": n} for n, w in enumerate(weights)]}}


def rarity(chance):
    return {"type": "minecraft:rarity_filter", "chance": chance}


def placed():
    return {
        # the vale: wide prairies, a few small jade trees, here and there an immense one
        "jade_giant": ("jade_giant", [rarity(7), SQUARE, DRY, heightmap("OCEAN_FLOOR"), BIOME, SURVIVES_JADE]),
        "jade_den": ("jade_den", []),
        "vale_bridge": ("vale_bridge", [{"type": "minecraft:rarity_filter", "chance": 10}]),
        "sanctuary": ("sanctuary", []),
        "jade_tree": ("jade_tree", [count(10, 4, 1), SQUARE, DRY, heightmap("OCEAN_FLOOR"), BIOME, SURVIVES_JADE]),
        "vale_grass": ("vale_grass", [{"type": "minecraft:count", "count": 7}, SQUARE, heightmap("WORLD_SURFACE_WG"), BIOME]),
        "vale_flowers": ("vale_flowers", [{"type": "minecraft:count", "count": 3}, SQUARE, heightmap("MOTION_BLOCKING"), BIOME]),
        "vale_water_plants": ("vale_water_plants", [{"type": "minecraft:count", "count": 5}, SQUARE, heightmap("OCEAN_FLOOR"), BIOME]),
        "vale_moon_pearls": ("vale_moon_pearls", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("OCEAN_FLOOR"), BIOME]),
        "vale_tall_plants": ("vale_tall_plants", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("MOTION_BLOCKING"), BIOME]),
        # the Crescent's islands: a few trees and tufts
        "crescent_tree": ("crescent_tree", [rarity(5), SQUARE, DRY, heightmap("OCEAN_FLOOR"), BIOME, on_ground("regolith", "lunar_stone")]),
        "violet_tuft": ("violet_tuft", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("WORLD_SURFACE_WG"), BIOME]),
        # the Legion: lava lakes, burnt dead trees, smouldering shrubs
        "lava_lake_surface": ("lava_lake", [rarity(6), SQUARE, heightmap("WORLD_SURFACE_WG"), BIOME]),
        "lava_lake_underground": ("lava_lake", [rarity(7), SQUARE,
            {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 0},
                                                          "max_inclusive": {"below_top": 0}}},
            {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 32,
             "target_condition": {"type": "minecraft:all_of", "predicates": [
                 {"type": "minecraft:not", "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
                 {"type": "minecraft:inside_world_bounds", "offset": [0, -5, 0]}]},
             "allowed_search_condition": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
            {"type": "minecraft:surface_relative_threshold_filter", "heightmap": "OCEAN_FLOOR_WG", "max_inclusive": -5},
            BIOME]),
        "charred_tree": ("charred_tree", [count(4, 3, 1), SQUARE, DRY, heightmap("OCEAN_FLOOR"), BIOME, on_ground("scarlet_ash", "scorched_rock")]),
        "ember_shrub": ("ember_shrub", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("WORLD_SURFACE_WG"), BIOME]),
        "moon_violet": ("moon_violet", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("WORLD_SURFACE_WG"), BIOME]),
        "crescent_sea_plants": ("crescent_sea_plants", [{"type": "minecraft:count", "count": 6}, SQUARE, heightmap("OCEAN_FLOOR"), BIOME]),
        "ember_bloom": ("ember_bloom", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("WORLD_SURFACE_WG"), BIOME]),
        "crescent_reef": ("crescent_reef", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("OCEAN_FLOOR_WG"), UNDER_WATER, BIOME]),
        "crescent_reef_glow": ("crescent_reef_glow", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("OCEAN_FLOOR_WG"), UNDER_WATER, BIOME]),
        "lunar_vent": ("lunar_vent", [rarity(2), SQUARE, heightmap("OCEAN_FLOOR_WG"), UNDER_WATER, BIOME]),
        "crescent_sand_bank": ("crescent_sand_bank", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("OCEAN_FLOOR_WG"), UNDER_WATER, BIOME]),
        "moon_lily": ("moon_lily", [{"type": "minecraft:count", "count": 2}, SQUARE, heightmap("WORLD_SURFACE_WG"), BIOME]),
        "scarlet_magma_vent": ("scarlet_magma_vent", [{"type": "minecraft:count", "count": 3}, SQUARE, heightmap("WORLD_SURFACE_WG"), BIOME]),
        # v2.12.0, under the lands: selenite shallow under the Vale, lunar silver under the Crescent's islands and seabeds,
        # sanguinite deep under the Legion (most of it about the lava, under Y = -40), the lichen on the Vale's cave
        # walls, the Crescent's geodes, the ember veins by the deep lava
        # v2.13.0: Alexandre found none in spectator mode: about twice as much, and they glow
        "selenite_ore": ("selenite_ore", [{"type": "minecraft:count", "count": 14}, SQUARE, trapezoid(-32, 80), BIOME]),
        "lunar_silver_ore": ("lunar_silver_ore", [{"type": "minecraft:count", "count": 16}, SQUARE, height(-48, 64), BIOME]),
        "sanguinite_ore": ("sanguinite_ore", [{"type": "minecraft:count", "count": 10}, SQUARE, trapezoid(-80, 8), BIOME]),
        "sanguinite_ore_deep": ("sanguinite_ore", [{"type": "minecraft:count", "count": 6}, SQUARE, height(-64, -40), BIOME]),
        "black_nickel_ore": ("black_nickel_ore", [{"type": "minecraft:count", "count": 4}, SQUARE, height(-62, -44), BIOME]),  # v2.49.0 (tools/v249/donnees.py)
        "ember_vein": ("ember_vein", [{"type": "minecraft:count", "count": 6}, SQUARE, height(-64, -24), BIOME]),
        "lunar_coal_ore": ("lunar_coal_ore", [{"type": "minecraft:count", "count": 18}, SQUARE, trapezoid(-64, 128), BIOME]),
        "behemoth_ore": ("behemoth_ore", [{"type": "minecraft:count", "count": 12}, SQUARE, height(-60, 96), BIOME]),
        # the kit's 1 in 40 chunks gave none in the smoke test's ~800 chunks (the giant caves and the lava fill that depth):
        # 1 in 10, from Y -60 to -40
        # v2.15.0 (Alexandre could not find any): 1 in 6, still very rare (about 1 block per 11 chunks)
        "heliorite_ore": ("heliorite_ore", [rarity(6), SQUARE, height(-62, -38), BIOME]),
        "ancient_debris": ("ancient_debris", [{"type": "minecraft:count", "count": 2}, SQUARE, height(-64, -8), BIOME]),
        "vale_lava_to_water": ("vale_lava_to_water", [BIOME]),
        "vale_cave_floor": ("vale_cave_floor", cave_floor(70)),
        "vale_cave_ceiling": ("vale_cave_ceiling", cave_ceiling(45)),
        "vale_cave_spikes": ("vale_cave_spikes", cave_air(10)),
        "vale_cave_tree": ("vale_cave_tree", cave_floor(14)),
        "crescent_cave_floor": ("crescent_cave_floor", cave_floor(60)),
        "crescent_cave_ceiling": ("crescent_cave_ceiling", cave_ceiling(40)),
        "crescent_cave_spikes": ("crescent_cave_spikes", cave_air(12)),
        "scarlet_cave_magma": ("scarlet_cave_magma", cave_floor(40)),
        "scarlet_cave_spikes": ("scarlet_cave_spikes", cave_air(12)),
        "scarlet_cave_rock": ("scarlet_cave_rock", [{"type": "minecraft:count", "count": 10}, SQUARE, height(-62, 40), BIOME]),
        "scarlet_geode": ("scarlet_geode", [rarity(8), SQUARE, height(-56, 20), BIOME]),
        "scarlet_crystal_floor": ("scarlet_crystal_floor", cave_floor(24)),
        "scarlet_crystal_ceiling": ("scarlet_crystal_ceiling", cave_ceiling(24)),
        "lava_lake_cave": ("lava_lake", [{"type": "minecraft:count", "count": 2}, SQUARE, height(-56, 30),
            {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 32,
             "target_condition": {"type": "minecraft:all_of", "predicates": [
                 {"type": "minecraft:not", "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
                 {"type": "minecraft:inside_world_bounds", "offset": [0, -5, 0]}]},
             "allowed_search_condition": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
            {"type": "minecraft:surface_relative_threshold_filter", "heightmap": "OCEAN_FLOOR_WG", "max_inclusive": -8}, BIOME]),
        "selenite_lichen": ("selenite_lichen", [{"type": "minecraft:count", "count": uniform(70, 110)}, SQUARE, height(-56, 56),
                                                {"type": "minecraft:surface_relative_threshold_filter", "heightmap": "OCEAN_FLOOR_WG",
                                                 "max_inclusive": -12}, BIOME]),
        "crescent_geode": ("crescent_geode", [rarity(6), SQUARE, height(-50, 20), BIOME]),
    }


UNDERGROUND = {"type": "minecraft:surface_relative_threshold_filter", "heightmap": "OCEAN_FLOOR_WG", "max_inclusive": -8}


def cave_floor(count, lo=-58, hi=56):
    """In a cave, just above its floor."""
    return [{"type": "minecraft:count", "count": count}, SQUARE, height(lo, hi),
            {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 12,
             "target_condition": {"type": "minecraft:solid"},
             "allowed_search_condition": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
            {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": 1}, UNDERGROUND, BIOME]


def cave_ceiling(count, lo=-58, hi=56):
    """In a cave, just under its ceiling."""
    return [{"type": "minecraft:count", "count": count}, SQUARE, height(lo, hi),
            {"type": "minecraft:environment_scan", "direction_of_search": "up", "max_steps": 12,
             "target_condition": {"type": "minecraft:solid"},
             "allowed_search_condition": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
            {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": -1}, UNDERGROUND, BIOME]


def cave_air(count, lo=-58, hi=56):
    """Anywhere in a cave's air (the feature finds its floor and ceiling)."""
    return [{"type": "minecraft:count", "count": count}, SQUARE, height(lo, hi),
            {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}},
            UNDERGROUND, BIOME]


def height(lo, hi):
    return {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": lo},
                                                         "max_inclusive": {"absolute": hi}}}


def trapezoid(lo, hi):
    return {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid", "min_inclusive": {"absolute": lo},
                                                         "max_inclusive": {"absolute": hi}}}


def write_features():
    for name, feature in list(configured().items()) + list(underground().items()):
        write(os.path.join(DATA, "worldgen", "configured_feature", "behemoon", name + ".json"), feature)
    for name, (feature, placement) in placed().items():
        write(os.path.join(DATA, "worldgen", "placed_feature", "behemoon", name + ".json"),
              {"feature": f"{MOD}:behemoon/{feature}", "placement": placement})


CARVERS = {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon", f"{MOD}:giant_cave"]}


def carvers():
    """v2.13.0: great halls carved two to three times wider and taller than the game's caves."""
    write(os.path.join(DATA, "worldgen", "configured_carver", "giant_cave.json"), {"type": "minecraft:cave", "config": {
        "probability": 0.09, "y": {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 10}, "max_inclusive": {"absolute": 40}},
        "yScale": {"type": "minecraft:uniform", "value": {"min_inclusive": 0.5, "max_exclusive": 1.2}},
        "lava_level": {"above_bottom": 8}, "replaceable": "#minecraft:overworld_carver_replaceables",
        "horizontal_radius_multiplier": {"type": "minecraft:uniform", "value": {"min_inclusive": 2.0, "max_exclusive": 3.4}},
        "vertical_radius_multiplier": {"type": "minecraft:uniform", "value": {"min_inclusive": 1.8, "max_exclusive": 2.8}},
        "floor_level": {"type": "minecraft:uniform", "value": {"min_inclusive": -1.0, "max_exclusive": -0.4}}}})
    # what the caves' moss may replace
    write(os.path.join(DATA, "tags", "blocks", "cave_replaceable.json"), {"replace": False, "values": [
        f"{MOD}:{b}" for b in ("lunar_stone", "deep_lunar_stone", "regolith", "scorched_rock", "pale_sand", "scarlet_ash",
                               "selenian_soil", "lunar_coal_ore")]})


def biome(name, precipitation, temperature, downfall, sky, fog, water, water_fog, grass, foliage, feats, particle=None, music=None, spawners=None,
          additions=None):
    effects = {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": water_fog,
               "grass_color": grass, "foliage_color": foliage,
               "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}}
    if particle:
        effects["particle"] = particle
    if additions:
        # v2.19.0: the land's own sounds around the player (the Vale: wind chimes, breeze, a distant bugle)
        effects["additions_sound"] = {"sound": additions, "tick_chance": 0.0111}
    if music:
        effects["music"] = {"sound": music, "min_delay": 12000, "max_delay": 24000, "replace_current_music": False}
    write(os.path.join(DATA, "worldgen", "biome", name + ".json"), {
        # v2.15.0 (Alexandre): only day and night on the moon - no rain nor snow, one mild temperature everywhere
        "has_precipitation": False, "temperature": 0.8, "downfall": 0.0, "effects": effects,
        "spawners": spawners or {}, "spawn_costs": {}, "carvers": CARVERS, "features": feats})


# v2.18.1: fewer Valcornes (Alexandre). v2.18.0: the Vale's fauna from the sheets (05-Reglages-initiaux.json): herds of Valcornes on the meadows, a lone
# Lynx now and then, Echassiers by the shallows, schools of Deux-Rames along the banks and of jade fish in the rivers.
# The Plieurs (canopy), Oriflammes (air), Sonde-roches (galleries) and the Dragon (one per territory) come from ValLife.
VALE_SPAWNS = {
    "creature": [
        {"type": f"{MOD}:valcorne", "weight": 5, "minCount": 2, "maxCount": 4},
        {"type": f"{MOD}:lynx_du_val", "weight": 2, "minCount": 1, "maxCount": 1},
        {"type": f"{MOD}:echassier_ilun", "weight": 5, "minCount": 1, "maxCount": 2},
    ],
    "water_ambient": [
        {"type": f"{MOD}:deux_rames", "weight": 10, "minCount": 3, "maxCount": 6},
        {"type": f"{MOD}:poisson_de_jade", "weight": 15, "minCount": 6, "maxCount": 10},
    ],
}


def biomes():
    # v2.11.0: sky and fog colours from the art director's palettes (the day's middle and horizon): shaders read them
    biome("selenian_vale", True, 0.8, 0.5, 0x86C9D8, 0xBCEBDB, 0x2FD8C8, 0x0F6E66, 0x5FD39A, 0x3FBF8A,
          features(s2=["vale_lava_to_water"], s4=["vale_bridge"], s6=["lunar_coal_ore", "ancient_debris", "behemoth_ore", "heliorite_ore", "selenite_ore"],
                   s7=["selenite_lichen", "vale_cave_floor", "vale_cave_ceiling", "vale_cave_spikes", "vale_cave_tree"],
                   s9=["jade_den", "jade_giant", "jade_tree", "vale_grass", "vale_tall_plants", "vale_flowers", "vale_water_plants", "vale_moon_pearls"]),
          music="minecraft:music.overworld.cherry_grove", spawners=VALE_SPAWNS,
          )  # v2.11.0: the Vale has its music (it rises at the arrival); v2.21.0: no additions (only the animals sound)
    biome("regolith_seas", False, 0.9, 0.0, 0xB19EBF, 0xE3B18E, 0x9B6BFF, 0x3A2070, 0x8A78A8, 0x8E5CD6,
          features(s2=["vale_lava_to_water", "crescent_geode"], s6=["lunar_coal_ore", "ancient_debris", "behemoth_ore", "heliorite_ore", "lunar_silver_ore"],
                   s7=["crescent_cave_floor", "crescent_cave_ceiling", "crescent_cave_spikes"], s9=["crescent_sand_bank", "crescent_reef", "crescent_reef_glow", "lunar_vent", "crescent_tree", "violet_tuft",
                       "moon_violet", "crescent_sea_plants", "moon_lily"], s10=["sanctuary"]))
    ash = {"options": {"type": "minecraft:ash"}, "probability": 0.012}
    biome("scarlet_wastes", False, 2.0, 0.0, 0xB95348, 0xF6A16E, 0xB0221A, 0x3A0A08, 0x6B4A3A, 0x8A1A1A,
          features(s1=["lava_lake_underground", "lava_lake_surface", "lava_lake_cave"], s2=["scarlet_geode"],
                   s6=["scarlet_cave_rock", "lunar_coal_ore", "ancient_debris", "behemoth_ore", "heliorite_ore", "sanguinite_ore", "sanguinite_ore_deep", "black_nickel_ore", "ember_vein"],
                   s7=["scarlet_cave_magma", "scarlet_cave_spikes", "scarlet_crystal_floor", "scarlet_crystal_ceiling"],
                   s9=["scarlet_magma_vent", "charred_tree", "ember_shrub", "ember_bloom"]), ash)
    biome("scarlet_sea", False, 2.0, 0.0, 0x9F4D4E, 0xED966E, 0xB0221A, 0x3A0A08, 0x6B4A3A, 0x8A1A1A,
          features(s1=["lava_lake_cave"], s2=["scarlet_geode"], s6=["scarlet_cave_rock", "lunar_coal_ore", "ancient_debris", "behemoth_ore", "heliorite_ore", "sanguinite_ore", "sanguinite_ore_deep", "black_nickel_ore", "ember_vein"],
                   s7=["scarlet_cave_magma", "scarlet_cave_spikes", "scarlet_crystal_floor", "scarlet_crystal_ceiling"],
                   s9=["scarlet_magma_vent", "charred_tree", "ember_shrub", "ember_bloom"]), ash)


def main():
    blocks()
    dimension()
    biomes()
    carvers()
    write_features()
    print("Behemoon: dimension, 4 biomes and 3 blocks written")


if __name__ == "__main__":
    main()
    # v2.12.0: the art director's kit goes over the procedural textures (logs, planks, lunar stone)
    import apply_assets_kit
    apply_assets_kit.main()
    import make_behemoon_sets  # v2.12.0: the materials' loot, recipes, tags and names
    make_behemoon_sets.main()
    import make_vale_farm  # v2.20.0: the Vale's farming (seeds in the grass, crop loot and tags) after the plant loot
    make_vale_farm.loot()
    make_vale_farm.tags()
