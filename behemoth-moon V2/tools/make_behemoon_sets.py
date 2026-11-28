"""
v2.12.0: the data of Behemoon's materials (registry/MoonSets.java; textures, models and blockstates come from the art
director's kit, tools/art_kit2, copied by tools/apply_assets_kit.py): loot tables, recipes, tags and names (EN, FR,
FR-CA). The world generation (deep lunar stone, ores, lichen, geodes, ember veins) is in make_behemoon_dimension.py.

    python tools/make_behemoon_sets.py
"""
import json
import os
from collections import OrderedDict

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
DATA = os.path.join(ROOT, "data", "behemothmoon")
LANG = os.path.join(ROOT, "assets", "behemothmoon", "lang")
MOD = "behemothmoon"

WOODS = ["jade", "crescent", "charred"]
METALS = ["selenite", "lunar_silver", "sanguinite"]
# the material each set is made of
MATERIAL = {"selenite": "selenite_gem", "lunar_silver": "lunar_silver_ingot", "sanguinite": "sanguinite_ingot"}

STONES = ["cobbled_lunar_stone", "polished_lunar_stone", "lunar_stone_bricks", "cracked_lunar_stone_bricks", "chiseled_lunar_stone",
          "deep_lunar_stone", "cobbled_deep_lunar_stone", "polished_deep_lunar_stone", "deep_lunar_stone_bricks"]
ORES = {"selenite_ore": "selenite_gem", "deep_selenite_ore": "selenite_gem", "lunar_silver_ore": "raw_lunar_silver",
        "deep_lunar_silver_ore": "raw_lunar_silver", "sanguinite_ore": "raw_sanguinite", "deep_sanguinite_ore": "raw_sanguinite"}
CAVE_BLOCKS = ["lunar_coal_ore", "deep_lunar_coal_ore", "jade_moss", "crescent_moss", "jade_vines", "violet_vines", "jade_spike",
               "crescent_spike", "scarlet_spike", "scarlet_crystal_block", "scarlet_crystal"]
STORAGE = ["selenite_block", "lunar_silver_block", "sanguinite_block", "raw_lunar_silver_block", "raw_sanguinite_block"]


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def m(name):
    return name if ":" in name else f"{MOD}:{name}"


def wood_blocks(w):
    return {"stripped_log": f"stripped_{w}_log", "slab": f"{w}_slab", "stairs": f"{w}_stairs", "fence": f"{w}_fence",
            "fence_gate": f"{w}_fence_gate", "door": f"{w}_door", "trapdoor": f"{w}_trapdoor", "button": f"{w}_button",
            "pressure_plate": f"{w}_pressure_plate", "sign": f"{w}_sign", "wall_sign": f"{w}_wall_sign",
            "hanging_sign": f"{w}_hanging_sign", "wall_hanging_sign": f"{w}_wall_hanging_sign"}


# ------------------------------------------------------------------ loot tables

SURVIVES = {"condition": "minecraft:survives_explosion"}
SILK = {"condition": "minecraft:match_tool", "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}
SHEARS = {"condition": "minecraft:match_tool", "predicate": {"items": ["minecraft:shears"]}}


def loot(name, pools):
    write(os.path.join(DATA, "loot_tables", "blocks", name + ".json"), {"type": "minecraft:block", "pools": pools})


def pool(entries, conditions=None):
    p = {"rolls": 1, "bonus_rolls": 0, "entries": entries}
    if conditions:
        p["conditions"] = conditions
    return p


def item(name, conditions=None, functions=None):
    e = {"type": "minecraft:item", "name": m(name)}
    if conditions:
        e["conditions"] = conditions
    if functions:
        e["functions"] = functions
    return e


def self_drop(name, drop=None):
    loot(name, [pool([item(drop or name)], [SURVIVES])])


def silk_or(name, other, functions=None):
    """The block itself with silk touch, otherwise `other` (with fortune for the ores)."""
    loot(name, [pool([{"type": "minecraft:alternatives", "children": [
        item(name, [SILK]), item(other, None, (functions or []) + [{"function": "minecraft:explosion_decay"}])]}])])


FORTUNE = {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}


def loot_tables():
    silk_or("lunar_stone", "cobbled_lunar_stone")
    silk_or("deep_lunar_stone", "cobbled_deep_lunar_stone")
    for name in STONES:
        if name != "deep_lunar_stone":
            self_drop(name)
    for ore, drop in ORES.items():
        silk_or(ore, drop, [FORTUNE])
    for name in STORAGE + ["crescent_geode", "ember_vein"]:
        self_drop(name)
    # the lichen: one per face, with shears (as the glow lichen)
    faces = [{"function": "minecraft:set_count", "add": True, "count": 1, "conditions": [{
        "condition": "minecraft:block_state_property", "block": m("selenite_lichen"), "properties": {face: "true"}}]}
        for face in ("down", "up", "north", "south", "west", "east")]
    loot("selenite_lichen", [pool([item("selenite_lichen", [SHEARS], faces + [
        {"function": "minecraft:set_count", "add": True, "count": -1}, {"function": "minecraft:explosion_decay"}])])])
    # the crystal bud: only with silk touch, as the amethyst buds
    loot("crescent_bud", [pool([item("crescent_bud", [SILK])])])
    # v2.13.0: the caves
    silk_or("behemoth_ore", "behemoth_shard", [FORTUNE])
    silk_or("deep_behemoth_ore", "behemoth_shard", [FORTUNE])
    silk_or("deep_heliorite_ore", "heliorite", [FORTUNE])
    self_drop("heliorite_block")
    silk_or("lunar_coal_ore", "minecraft:coal", [FORTUNE])
    silk_or("deep_lunar_coal_ore", "minecraft:coal", [FORTUNE])
    for name in CAVE_BLOCKS:
        if name not in ("lunar_coal_ore", "deep_lunar_coal_ore"):
            self_drop(name)
    for w in WOODS:
        b = wood_blocks(w)
        for key in ("stripped_log", "stairs", "fence", "fence_gate", "trapdoor", "button", "pressure_plate"):
            self_drop(b[key])
        loot(b["slab"], [pool([item(b["slab"], None, [
            {"function": "minecraft:set_count", "add": False, "count": 2,
             "conditions": [{"condition": "minecraft:block_state_property", "block": m(b["slab"]), "properties": {"type": "double"}}]},
            {"function": "minecraft:explosion_decay"}])])])
        loot(b["door"], [pool([item(b["door"], [{"condition": "minecraft:block_state_property", "block": m(b["door"]),
                                                  "properties": {"half": "lower"}}])], [SURVIVES])])
        for key, drop in (("sign", "sign"), ("wall_sign", "sign"), ("hanging_sign", "hanging_sign"), ("wall_hanging_sign", "hanging_sign")):
            self_drop(b[key], b[drop])


# ------------------------------------------------------------------ recipes

def recipe(name, obj):
    write(os.path.join(DATA, "recipes", name + ".json"), obj)


def ing(name):
    return {"tag": name[1:]} if name.startswith("#") else {"item": m(name)}


def shaped(name, pattern, keys, result, count=1, category="building", group=None):
    r = {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
         "key": {k: ing(v) for k, v in keys.items()}, "result": {"item": m(result), "count": count}}
    if group:
        r["group"] = group
    recipe(name, r)


def shapeless(name, ingredients, result, count=1, category="misc", group=None):
    r = {"type": "minecraft:crafting_shapeless", "category": category, "ingredients": [ing(i) for i in ingredients],
         "result": {"item": m(result), "count": count}}
    if group:
        r["group"] = group
    recipe(name, r)


def cooking(name, kind, ingredient, result, xp, time):
    recipe(name, {"type": f"minecraft:{kind}", "category": "misc" if kind == "blasting" else "blocks", "ingredient": ing(ingredient),
                  "result": m(result), "experience": xp, "cookingtime": time})


def smelt(ingredient, result, xp, blast=False, name=None):
    base = name or f"{result}_from_smelting_{ingredient}"
    cooking(base, "smelting", ingredient, result, xp, 200)
    if blast:
        cooking((name or result) + f"_from_blasting_{ingredient}", "blasting", ingredient, result, xp, 100)


def cut(ingredient, result, count=1):
    recipe(f"{result}_from_{ingredient}_stonecutting", {"type": "minecraft:stonecutting", "ingredient": ing(ingredient),
                                                        "result": m(result), "count": count})


def recipes():
    for w in WOODS:
        b = wood_blocks(w)
        planks = f"{w}_planks"
        logs = f"#{MOD}:{w}_logs"
        shapeless(planks, [logs], planks, 4, "building", "planks")
        shaped(b["slab"], ["PPP"], {"P": planks}, b["slab"], 6, group="wooden_slab")
        shaped(b["stairs"], ["P  ", "PP ", "PPP"], {"P": planks}, b["stairs"], 4, group="wooden_stairs")
        shaped(b["fence"], ["PSP", "PSP"], {"P": planks, "S": "minecraft:stick"}, b["fence"], 3, "misc", "wooden_fence")
        shaped(b["fence_gate"], ["SPS", "SPS"], {"P": planks, "S": "minecraft:stick"}, b["fence_gate"], 1, "redstone", "wooden_fence_gate")
        shaped(b["door"], ["PP", "PP", "PP"], {"P": planks}, b["door"], 3, "redstone", "wooden_door")
        shaped(b["trapdoor"], ["PPP", "PPP"], {"P": planks}, b["trapdoor"], 2, "redstone", "wooden_trapdoor")
        shapeless(b["button"], [planks], b["button"], 1, "redstone", "wooden_button")
        shaped(b["pressure_plate"], ["PP"], {"P": planks}, b["pressure_plate"], 1, "redstone", "wooden_pressure_plate")
        shaped(b["sign"], ["PPP", "PPP", " S "], {"P": planks, "S": "minecraft:stick"}, b["sign"], 3, "misc", "wooden_sign")
        shaped(b["hanging_sign"], ["C C", "LLL", "LLL"], {"C": "minecraft:chain", "L": b["stripped_log"]}, b["hanging_sign"], 6, "misc", "hanging_sign")
        shaped(f"{w}_boat", ["P P", "PPP"], {"P": planks}, f"{w}_boat", 1, "misc", "boat")
        shapeless(f"{w}_chest_boat", [f"{w}_boat", "minecraft:chest"], f"{w}_chest_boat", 1, "misc", "chest_boat")
    # the lunar stone and the deep lunar stone (crafting, furnace and stonecutter)
    smelt("cobbled_lunar_stone", "lunar_stone", 0.1)
    smelt("cobbled_deep_lunar_stone", "deep_lunar_stone", 0.1)
    smelt("lunar_stone_bricks", "cracked_lunar_stone_bricks", 0.1)
    shaped("polished_lunar_stone", ["SS", "SS"], {"S": "lunar_stone"}, "polished_lunar_stone", 4)
    shaped("lunar_stone_bricks", ["SS", "SS"], {"S": "polished_lunar_stone"}, "lunar_stone_bricks", 4)
    shaped("chiseled_lunar_stone", ["S", "S"], {"S": "lunar_stone_bricks"}, "chiseled_lunar_stone", 1)
    shaped("polished_deep_lunar_stone", ["SS", "SS"], {"S": "cobbled_deep_lunar_stone"}, "polished_deep_lunar_stone", 4)
    shaped("deep_lunar_stone_bricks", ["SS", "SS"], {"S": "polished_deep_lunar_stone"}, "deep_lunar_stone_bricks", 4)
    for result in ("polished_lunar_stone", "lunar_stone_bricks", "chiseled_lunar_stone"):
        cut("lunar_stone", result)
    for result in ("lunar_stone_bricks", "chiseled_lunar_stone"):
        cut("polished_lunar_stone", result)
    cut("lunar_stone_bricks", "chiseled_lunar_stone")
    for result in ("polished_deep_lunar_stone", "deep_lunar_stone_bricks"):
        cut("cobbled_deep_lunar_stone", result)
    cut("polished_deep_lunar_stone", "deep_lunar_stone_bricks")
    # the ores: the furnace and the blast furnace
    smelt("raw_lunar_silver", "lunar_silver_ingot", 1.0, True)
    smelt("raw_sanguinite", "sanguinite_ingot", 2.0, True)
    for ore, drop in ORES.items():
        result = {"raw_lunar_silver": "lunar_silver_ingot", "raw_sanguinite": "sanguinite_ingot"}.get(drop, drop)
        smelt(ore, result, 1.0, True)
    # nuggets, ingots and blocks
    for small, big, block in (("lunar_silver_nugget", "lunar_silver_ingot", "lunar_silver_block"),
                              ("sanguinite_nugget", "sanguinite_ingot", "sanguinite_block"),
                              (None, "selenite_gem", "selenite_block"),
                              (None, "raw_lunar_silver", "raw_lunar_silver_block"),
                              (None, "raw_sanguinite", "raw_sanguinite_block")):
        if small:
            shapeless(f"{small}_from_{big}", [big], small, 9)
            shaped(f"{big}_from_nuggets", ["NNN", "NNN", "NNN"], {"N": small}, big, 1, "misc", big)
        shaped(block, ["III", "III", "III"], {"I": big}, block, 1)
        shapeless(f"{big}_from_{block}", [block], big, 9, "misc", big)
    # v2.14.0: the heliorite - its block, and the smithing table: a regional piece + a heliorite (the template) + a
    # netherite ingot = the same piece in heliorite, enchantments kept
    shaped("heliorite_block", ["III", "III", "III"], {"I": "heliorite"}, "heliorite_block", 1)
    shapeless("heliorite_from_heliorite_block", ["heliorite_block"], "heliorite", 9, "misc", "heliorite")
    for piece in ("sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots"):
        recipe(f"heliorite_{piece}_smithing", {"type": "minecraft:smithing_transform", "template": ing("heliorite"),
                                               "base": ing(f"#{MOD}:heliorite_upgradable/{piece}"),
                                               "addition": ing("minecraft:netherite_ingot"), "result": {"item": m(f"heliorite_{piece}")}})
    # the tools and the armours
    for metal in METALS:
        mat = MATERIAL[metal]
        stick = "minecraft:stick"
        shaped(f"{metal}_sword", ["M", "M", "S"], {"M": mat, "S": stick}, f"{metal}_sword", 1, "equipment")
        shaped(f"{metal}_pickaxe", ["MMM", " S ", " S "], {"M": mat, "S": stick}, f"{metal}_pickaxe", 1, "equipment")
        shaped(f"{metal}_axe", ["MM", "MS", " S"], {"M": mat, "S": stick}, f"{metal}_axe", 1, "equipment")
        shaped(f"{metal}_shovel", ["M", "S", "S"], {"M": mat, "S": stick}, f"{metal}_shovel", 1, "equipment")
        shaped(f"{metal}_hoe", ["MM", " S", " S"], {"M": mat, "S": stick}, f"{metal}_hoe", 1, "equipment")
        shaped(f"{metal}_helmet", ["MMM", "M M"], {"M": mat}, f"{metal}_helmet", 1, "equipment")
        shaped(f"{metal}_chestplate", ["M M", "MMM", "MMM"], {"M": mat}, f"{metal}_chestplate", 1, "equipment")
        shaped(f"{metal}_leggings", ["MMM", "M M", "M M"], {"M": mat}, f"{metal}_leggings", 1, "equipment")
        shaped(f"{metal}_boots", ["M M", "M M"], {"M": mat}, f"{metal}_boots", 1, "equipment")


# ------------------------------------------------------------------ tags

def add(namespace, kind, tag, names):
    path = os.path.join(ROOT, "data", namespace, "tags", kind, tag + ".json")
    t = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}
    for n in names:
        if m(n) not in t["values"]:
            t["values"].append(m(n))
    write(path, t)


def remove(namespace, kind, tag, names):
    path = os.path.join(ROOT, "data", namespace, "tags", kind, tag + ".json")
    if os.path.exists(path):
        t = json.load(open(path))
        t["values"] = [v for v in t["values"] if v not in [m(n) for n in names]]
        write(path, t)


def both(namespace, tag, names):
    add(namespace, "blocks", tag, names)
    add(namespace, "items", tag, names)


def tags():
    ores = list(ORES)
    pick = ["lunar_stone"] + STONES + ores + STORAGE + ["crescent_geode", "crescent_bud", "ember_vein"]
    add("minecraft", "blocks", "mineable/pickaxe", pick)
    # v2.14.0 (Alexandre): every ore of the moon wants at least a netherite pickaxe (the moon's own pickaxes can too)
    moon_ores = ores + ["behemoth_ore", "deep_behemoth_ore", "deep_heliorite_ore"]
    remove("minecraft", "blocks", "needs_iron_tool", moon_ores)
    remove("minecraft", "blocks", "needs_diamond_tool", moon_ores)
    add("forge", "blocks", "needs_netherite_tool", moon_ores)
    add("minecraft", "blocks", "needs_iron_tool", ["selenite_block", "lunar_silver_block", "raw_lunar_silver_block"])
    add("minecraft", "blocks", "needs_diamond_tool", ["sanguinite_block", "raw_sanguinite_block", "heliorite_block"])
    add("minecraft", "blocks", "mineable/pickaxe", ["behemoth_ore", "deep_behemoth_ore", "deep_heliorite_ore", "heliorite_block"])
    add("minecraft", "blocks", "beacon_base_blocks", ["heliorite_block"])
    add("minecraft", "items", "beacon_payment_items", ["heliorite"])
    for piece in ("sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots"):
        add(MOD, "items", f"heliorite_upgradable/{piece}", [f"{mt}_{piece}" for mt in METALS])
    add("minecraft", "blocks", "beacon_base_blocks", ["selenite_block", "lunar_silver_block", "sanguinite_block"])
    add("minecraft", "items", "beacon_payment_items", ["selenite_gem", "lunar_silver_ingot", "sanguinite_ingot"])
    add("minecraft", "blocks", "overworld_carver_replaceables", ["deep_lunar_stone"])
    # v2.13.0: the caves
    add("minecraft", "blocks", "mineable/pickaxe", ["lunar_coal_ore", "deep_lunar_coal_ore", "jade_spike", "crescent_spike", "scarlet_spike",
                                                    "scarlet_crystal_block", "scarlet_crystal"])
    add("minecraft", "blocks", "mineable/hoe", ["jade_moss", "crescent_moss"])
    add("minecraft", "blocks", "dirt", ["jade_moss", "crescent_moss"])
    add("minecraft", "items", "dirt", ["jade_moss", "crescent_moss"])
    add("minecraft", "blocks", "climbable", ["jade_vines", "violet_vines"])
    both("forge", "ores", ["lunar_coal_ore", "deep_lunar_coal_ore"])
    both("forge", "ores/coal", ["lunar_coal_ore", "deep_lunar_coal_ore"])
    add("minecraft", "items", "stone_crafting_materials", ["cobbled_lunar_stone", "cobbled_deep_lunar_stone"])
    add("minecraft", "items", "stone_tool_materials", ["cobbled_lunar_stone", "cobbled_deep_lunar_stone"])
    axe = []
    for w in WOODS:
        b = wood_blocks(w)
        axe += [v for v in b.values()]
        both(MOD, f"{w}_logs", [f"{w}_log", b["stripped_log"]])
        both("minecraft", "logs", [b["stripped_log"]])
        both("minecraft", "wooden_slabs", [b["slab"]])
        both("minecraft", "wooden_stairs", [b["stairs"]])
        both("minecraft", "wooden_fences", [b["fence"]])
        both("minecraft", "fence_gates", [b["fence_gate"]])
        both("minecraft", "wooden_doors", [b["door"]])
        both("minecraft", "wooden_trapdoors", [b["trapdoor"]])
        both("minecraft", "wooden_buttons", [b["button"]])
        both("minecraft", "wooden_pressure_plates", [b["pressure_plate"]])
        add("minecraft", "blocks", "standing_signs", [b["sign"]])
        add("minecraft", "blocks", "wall_signs", [b["wall_sign"]])
        add("minecraft", "blocks", "ceiling_hanging_signs", [b["hanging_sign"]])
        add("minecraft", "blocks", "wall_hanging_signs", [b["wall_hanging_sign"]])
        add("minecraft", "items", "signs", [b["sign"]])
        add("minecraft", "items", "hanging_signs", [b["hanging_sign"]])
        add("minecraft", "items", "boats", [f"{w}_boat"])
        add("minecraft", "items", "chest_boats", [f"{w}_chest_boat"])
    add("minecraft", "blocks", "mineable/axe", axe)
    # for the other mods (Forge's common tags)
    both("forge", "ores", ores)
    both("forge", "ores/selenite", ["selenite_ore", "deep_selenite_ore"])
    both("forge", "ores/lunar_silver", ["lunar_silver_ore", "deep_lunar_silver_ore"])
    both("forge", "ores/sanguinite", ["sanguinite_ore", "deep_sanguinite_ore"])
    both("forge", "storage_blocks", STORAGE)
    add("forge", "items", "gems", ["selenite_gem"])
    add("forge", "items", "gems/selenite", ["selenite_gem"])
    add("forge", "items", "ingots", ["lunar_silver_ingot", "sanguinite_ingot"])
    add("forge", "items", "ingots/lunar_silver", ["lunar_silver_ingot"])
    add("forge", "items", "ingots/sanguinite", ["sanguinite_ingot"])
    add("forge", "items", "nuggets", ["lunar_silver_nugget", "sanguinite_nugget"])
    add("forge", "items", "raw_materials", ["raw_lunar_silver", "raw_sanguinite"])


# ------------------------------------------------------------------ names

WOOD_EN = {"jade": "Jade", "crescent": "Crescentwood", "charred": "Charred"}
# French: "de jade", "de bois-croissant", or the agreed adjective "calciné"
WOOD_FR = {"jade": "de jade", "crescent": "de bois-croissant"}


def fr_wood(w, gender="m", plural=False):
    if w != "charred":
        return WOOD_FR[w]
    return "calciné" + ("e" if gender == "f" else "") + ("s" if plural else "")


METAL_EN = {"selenite": "Selenite", "lunar_silver": "Lunar Silver", "sanguinite": "Sanguinite"}
METAL_FR = {"selenite": "de sélénite", "lunar_silver": "d'argent lunaire", "sanguinite": "de sanguinite"}


def names():
    en, fr, ca = OrderedDict(), OrderedDict(), OrderedDict()

    def put(key, e, f, c=None):
        en[key], fr[key], ca[key] = e, f, c or f

    blk = lambda n: f"block.{MOD}.{n}"
    itm = lambda n: f"item.{MOD}.{n}"
    put(blk("cobbled_lunar_stone"), "Cobbled Lunar Stone", "Pierre lunaire taillée")
    put(blk("polished_lunar_stone"), "Polished Lunar Stone", "Pierre lunaire polie")
    put(blk("lunar_stone_bricks"), "Lunar Stone Bricks", "Briques de pierre lunaire")
    put(blk("cracked_lunar_stone_bricks"), "Cracked Lunar Stone Bricks", "Briques de pierre lunaire craquelées")
    put(blk("chiseled_lunar_stone"), "Chiseled Lunar Stone", "Pierre lunaire sculptée")
    put(blk("deep_lunar_stone"), "Deep Lunar Stone", "Pierre lunaire profonde")
    put(blk("cobbled_deep_lunar_stone"), "Cobbled Deep Lunar Stone", "Pierre lunaire profonde taillée")
    put(blk("polished_deep_lunar_stone"), "Polished Deep Lunar Stone", "Pierre lunaire profonde polie")
    put(blk("deep_lunar_stone_bricks"), "Deep Lunar Stone Bricks", "Briques de pierre lunaire profonde")
    for metal in METALS:
        put(blk(f"{metal}_ore"), f"{METAL_EN[metal]} Ore", f"Minerai {METAL_FR[metal]}")
        put(blk(f"deep_{metal}_ore"), f"Deep {METAL_EN[metal]} Ore", f"Minerai {METAL_FR[metal]} profond")
        put(blk(f"{metal}_block"), f"Block of {METAL_EN[metal]}", f"Bloc {METAL_FR[metal]}")
    put(blk("raw_lunar_silver_block"), "Block of Raw Lunar Silver", "Bloc d'argent lunaire brut")
    put(blk("raw_sanguinite_block"), "Block of Raw Sanguinite", "Bloc de sanguinite brute")
    put(itm("selenite_gem"), "Selenite Gem", "Gemme de sélénite")
    put(itm("raw_lunar_silver"), "Raw Lunar Silver", "Argent lunaire brut")
    put(itm("lunar_silver_ingot"), "Lunar Silver Ingot", "Lingot d'argent lunaire")
    put(itm("lunar_silver_nugget"), "Lunar Silver Nugget", "Pépite d'argent lunaire")
    put(itm("raw_sanguinite"), "Raw Sanguinite", "Sanguinite brute")
    put(itm("sanguinite_ingot"), "Sanguinite Ingot", "Lingot de sanguinite")
    put(itm("sanguinite_nugget"), "Sanguinite Nugget", "Pépite de sanguinite")
    put(blk("selenite_lichen"), "Selenite Lichen", "Lichen de sélénite")
    put(blk("crescent_geode"), "Crescent Geode", "Géode du Croissant")
    put(blk("crescent_bud"), "Crescent Bud", "Pousse du Croissant")
    put(blk("ember_vein"), "Ember Vein", "Veine de braise")
    put(blk("lunar_coal_ore"), "Lunar Coal Ore", "Minerai de charbon lunaire")
    put(blk("behemoth_ore"), "Behemoth Ore", "Minerai de Béhémoth")
    put(blk("deep_behemoth_ore"), "Deep Behemoth Ore", "Minerai de Béhémoth profond")
    # the heliorite (French from the kit Héliorite)
    put(blk("deep_heliorite_ore"), "Deep Heliorite Ore", "Minerai profond d’héliorite")
    put(blk("heliorite_block"), "Block of Heliorite", "Bloc d’héliorite")
    put(itm("heliorite"), "Heliorite", "Héliorite")
    for key, e, f in (("sword", "Sword", "Épée"), ("pickaxe", "Pickaxe", "Pioche"), ("axe", "Axe", "Hache"), ("shovel", "Shovel", "Pelle"),
                      ("hoe", "Hoe", "Houe"), ("helmet", "Helmet", "Casque"), ("chestplate", "Chestplate", "Plastron"),
                      ("leggings", "Leggings", "Jambières"), ("boots", "Boots", "Bottes")):
        put(itm(f"heliorite_{key}"), f"Heliorite {e}", f"{f} d’héliorite")
    put(blk("deep_lunar_coal_ore"), "Deep Lunar Coal Ore", "Minerai de charbon lunaire profond")
    put(blk("jade_moss"), "Jade Moss", "Mousse de jade")
    put(blk("crescent_moss"), "Crescent Moss", "Mousse du Croissant")
    put(blk("jade_vines"), "Jade Vines", "Lianes de jade")
    put(blk("violet_vines"), "Violet Vines", "Lianes violettes")
    put(blk("jade_spike"), "Jade Spike", "Pique de jade")
    put(blk("crescent_spike"), "Crescent Spike", "Pique du Croissant")
    put(blk("scarlet_spike"), "Scarlet Spike", "Pique écarlate")
    put(blk("scarlet_crystal_block"), "Block of Scarlet Crystal", "Bloc de cristal écarlate")
    put(blk("scarlet_crystal"), "Scarlet Crystal", "Cristal écarlate")
    tools = [("sword", "Sword", "Épée"), ("pickaxe", "Pickaxe", "Pioche"), ("axe", "Axe", "Hache"), ("shovel", "Shovel", "Pelle"),
             ("hoe", "Hoe", "Houe"), ("helmet", "Helmet", "Casque"), ("chestplate", "Chestplate", "Plastron"),
             ("leggings", "Leggings", "Jambières"), ("boots", "Boots", "Bottes")]
    for metal in METALS:
        for key, e, f in tools:
            put(itm(f"{metal}_{key}"), f"{METAL_EN[metal]} {e}", f"{f} {METAL_FR[metal]}")
    for w in WOODS:
        W = WOOD_EN[w]
        b = wood_blocks(w)
        put(blk(b["stripped_log"]), f"Stripped {W} Log", f"Bûche {fr_wood(w, 'f')} écorcée")
        put(blk(b["slab"]), f"{W} Slab", f"Dalle {fr_wood(w, 'f')}")
        put(blk(b["stairs"]), f"{W} Stairs", f"Escalier {fr_wood(w)}")
        put(blk(b["fence"]), f"{W} Fence", f"Barrière {fr_wood(w, 'f')}")
        put(blk(b["fence_gate"]), f"{W} Fence Gate", f"Portillon {fr_wood(w)}")
        put(blk(b["door"]), f"{W} Door", f"Porte {fr_wood(w, 'f')}")
        put(blk(b["trapdoor"]), f"{W} Trapdoor", f"Trappe {fr_wood(w, 'f')}")
        put(blk(b["button"]), f"{W} Button", f"Bouton {fr_wood(w)}")
        put(blk(b["pressure_plate"]), f"{W} Pressure Plate", f"Plaque de pression {fr_wood(w, 'f')}")
        put(blk(b["sign"]), f"{W} Sign", f"Panneau {fr_wood(w)}", f"Pancarte {fr_wood(w, 'f')}")
        put(blk(b["wall_sign"]), f"{W} Wall Sign", f"Panneau mural {fr_wood(w)}", f"Pancarte murale {fr_wood(w, 'f')}")
        put(blk(b["hanging_sign"]), f"{W} Hanging Sign", f"Panneau suspendu {fr_wood(w)}", f"Pancarte suspendue {fr_wood(w, 'f')}")
        put(blk(b["wall_hanging_sign"]), f"{W} Wall Hanging Sign", f"Panneau suspendu mural {fr_wood(w)}",
            f"Pancarte suspendue murale {fr_wood(w, 'f')}")
        put(itm(f"{w}_boat"), f"{W} Boat", f"Bateau {fr_wood(w)}")
        put(itm(f"{w}_chest_boat"), f"{W} Boat with Chest", f"Bateau {fr_wood(w)} avec coffre")
    put(f"entity.{MOD}.boat", "Boat", "Bateau")
    put(f"entity.{MOD}.chest_boat", "Boat with Chest", "Bateau avec coffre")
    for lang, table in (("en_us", en), ("fr_fr", fr), ("fr_ca", ca)):
        path = os.path.join(LANG, lang + ".json")
        data = json.load(open(path, encoding="utf-8"), object_pairs_hook=OrderedDict)
        data.update(table)
        write(path, data)
    return len(en)


def main():
    loot_tables()
    recipes()
    tags()
    n = names()
    print(f"Behemoon sets: loot, recipes, tags and {n} names written")


if __name__ == "__main__":
    main()
