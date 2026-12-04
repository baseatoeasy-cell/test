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
STORAGE = ["selenite_block", "lunar_silver_block", "sanguinite_block", "raw_lunar_silver_block", "raw_sanguinite_block", "lunar_coal_block"]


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
    silk_or("lunar_coal_ore", "lunar_coal", [FORTUNE])
    silk_or("deep_lunar_coal_ore", "lunar_coal", [FORTUNE])
    for w in WOODS:
        self_drop(f"{w}_crafting_table")
        self_drop(f"{w}_chest")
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
    shaped("lunar_coal_block", ["CCC", "CCC", "CCC"], {"C": "lunar_coal"}, "lunar_coal_block", 1)
    shapeless("lunar_coal_from_lunar_coal_block", ["lunar_coal_block"], "lunar_coal", 9, "misc", "lunar_coal")
    # v2.15.0: with a template in the game's style - template + regional piece + heliorite = the heliorite piece
    for piece in ("sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots"):
        recipe(f"heliorite_{piece}_smithing", {"type": "minecraft:smithing_transform", "template": ing("heliorite_upgrade_smithing_template"),
                                               "base": ing(f"#{MOD}:heliorite_upgradable/{piece}"),
                                               "addition": ing("heliorite"), "result": {"item": m(f"heliorite_{piece}")}})
    # the first template from Behemoth shards and a heliorite; then copied as the game copies its templates
    shaped("heliorite_upgrade_smithing_template", ["BDB", "DHD", "BDB"], {"B": "behemoth_shard", "D": "minecraft:diamond", "H": "heliorite"},
           "heliorite_upgrade_smithing_template", 1, "misc")
    shaped("heliorite_upgrade_smithing_template_copy", ["DTD", "DSD", "DDD"], {"D": "minecraft:diamond", "T": "heliorite_upgrade_smithing_template",
                                                                              "S": "deep_lunar_stone"}, "heliorite_upgrade_smithing_template", 2, "misc")
    # v2.15.0: a crafting table and a chest of each wood (planks and logs: the game's own recipes take any planks)
    for w in WOODS:
        shaped(f"{w}_crafting_table", ["PP", "LL"], {"P": f"{w}_planks", "L": f"#{MOD}:{w}_logs"}, f"{w}_crafting_table", 1, "misc")
        shaped(f"{w}_chest", ["PLP", "L L", "PLP"], {"P": f"{w}_planks", "L": f"#{MOD}:{w}_logs"}, f"{w}_chest", 1, "misc")
    smelt("lunar_coal_ore", "lunar_coal", 0.1, True)
    smelt("deep_lunar_coal_ore", "lunar_coal", 0.1, True)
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
    add("minecraft", "items", "coals", ["lunar_coal"])
    add("minecraft", "blocks", "mineable/axe", [f"{w}_{k}" for w in WOODS for k in ("crafting_table", "chest")])
    both("forge", "chests", [f"{w}_chest" for w in WOODS])
    both("forge", "chests/wooden", [f"{w}_chest" for w in WOODS])
    both("forge", "workbench", [f"{w}_crafting_table" for w in WOODS])
    add("minecraft", "blocks", "guarded_by_piglins", [f"{w}_chest" for w in WOODS])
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


ORES_EN = "Needs a netherite pickaxe at least (or a pickaxe of the moon)."
ORES_FR = "Demande au moins une pioche en netherite (ou une pioche de la lune)."
JEI_INFO = {
    "behemoth_ore": (f"Behemoth Ore: common in every land of Behemoon, from Y -60 to 96, in the lunar stone. Gives Behemoth shards - the shards that fall from the sky after the red moon come from here. {ORES_EN}",
                     f"Minerai de Béhémoth : commun dans toutes les terres de Béhémoon, de Y -60 à 96, dans la pierre lunaire. Donne des éclats de Béhémoth – ceux qui tombent du ciel après la lune rouge viennent d'ici. {ORES_FR}"),
    "deep_behemoth_ore": (f"The Behemoth ore of the deep lunar stone (below Y 0). {ORES_EN}", f"Le minerai de Béhémoth de la pierre lunaire profonde (sous Y 0). {ORES_FR}"),
    "selenite_ore": (f"Selenite: under the Selenian Vale, from Y -32 to 80, glows in the dark. Gives selenite gems (Fortune). {ORES_EN}",
                     f"Sélénite : sous le Val sélénien, de Y -32 à 80, luit dans le noir. Donne des gemmes de sélénite (Fortune). {ORES_FR}"),
    "deep_selenite_ore": (f"The selenite of the deep lunar stone. {ORES_EN}", f"La sélénite de la pierre lunaire profonde. {ORES_FR}"),
    "lunar_silver_ore": (f"Lunar silver: under the islands and seabeds of the Regolith Seas, from Y -48 to 64. Gives raw lunar silver, to smelt. {ORES_EN}",
                         f"Argent lunaire : sous les îles et les fonds des Mers de Régolithe, de Y -48 à 64. Donne de l'argent lunaire brut, à fondre. {ORES_FR}"),
    "deep_lunar_silver_ore": (f"The lunar silver of the deep lunar stone. {ORES_EN}", f"L'argent lunaire de la pierre lunaire profonde. {ORES_FR}"),
    "sanguinite_ore": (f"Sanguinite: deep under the Scarlet Wastes and the Scarlet Sea, mostly near the lava (below Y 8). Gives raw sanguinite, to smelt. {ORES_EN}",
                       f"Sanguinite : en profondeur sous les Terres écarlates et la Mer écarlate, surtout près de la lave (sous Y 8). Donne de la sanguinite brute, à fondre. {ORES_FR}"),
    "deep_sanguinite_ore": (f"The sanguinite of the deep lunar stone. {ORES_EN}", f"La sanguinite de la pierre lunaire profonde. {ORES_FR}"),
    "deep_heliorite_ore": (f"Heliorite: very rare, in the deep lunar stone of every land, from Y -62 to -38, one or two blocks at a time. Its gold veins glow. Operators can find the nearest with /behemothmoon heliorite. {ORES_EN}",
                           f"Héliorite : très rare, dans la pierre lunaire profonde de toutes les terres, de Y -62 à -38, un ou deux blocs à la fois. Ses veines d'or luisent. Les opérateurs trouvent la plus proche avec /behemothmoon heliorite. {ORES_FR}"),
    "lunar_coal_ore": ("Lunar coal: everywhere under Behemoon, from Y -64 to 128. Gives lunar coal.", "Charbon lunaire : partout sous Béhémoon, de Y -64 à 128. Donne du charbon lunaire."),
    "deep_lunar_coal_ore": ("The lunar coal of the deep lunar stone.", "Le charbon lunaire de la pierre lunaire profonde."),
    "lunar_coal": ("A very strong fuel: one lunar coal smelts 64 items in a furnace. Makes torches and campfires like coal; 9 make a block of lunar coal.",
                   "Un combustible très puissant : un charbon lunaire cuit 64 objets au four. Fait des torches et des feux de camp comme le charbon ; 9 donnent un bloc de charbon lunaire."),
    "lunar_coal_block": ("Nine lunar coals packed together, stars caught inside. The strongest fuel: smelts 640 items in a furnace (ten times a lunar coal).",
                         "Neuf charbons lunaires tassés, des étoiles prises dedans. Le combustible le plus puissant : cuit 640 objets au four (dix fois un charbon lunaire)."),
    "heliorite": ("The rarest crystal of the moon. With the heliorite upgrade template at the smithing table, raises a piece of selenite, lunar silver or sanguinite to heliorite (enchantments kept).",
                  "Le cristal le plus rare de la lune. Avec le modèle d'amélioration en héliorite, à la table de forge, élève une pièce en sélénite, argent lunaire ou sanguinite en héliorite (enchantements gardés)."),
    "heliorite_upgrade_smithing_template": ("Smithing table: this template + a selenite, lunar silver or sanguinite piece + a heliorite = the heliorite piece. The first one is crafted from Behemoth shards, diamonds and a heliorite; then copied with 7 diamonds and deep lunar stone.",
                                            "Table de forge : ce modèle + une pièce en sélénite, argent lunaire ou sanguinite + une héliorite = la pièce en héliorite. Le premier se fabrique avec des éclats de Béhémoth, des diamants et une héliorite ; puis il se copie avec 7 diamants et de la pierre lunaire profonde."),
    "heliorite_sword": ("After a hit at full strength, a band of light runs along the blade from the guard to the tip.",
                        "Après un coup à pleine charge, une bande de lumière parcourt la lame, de la garde à la pointe."),
    "selenite_gem": ("From the selenite ores under the Selenian Vale. Makes the selenite tools and armour - the best protection of the three regional sets.",
                     "Des minerais de sélénite sous le Val sélénien. Fait les outils et l'armure de sélénite – la meilleure protection des trois sets régionaux."),
    "raw_lunar_silver": ("From the lunar silver ores under the Regolith Seas. Smelt it into ingots for the lunar silver tools and armour.",
                         "Des minerais d'argent lunaire sous les Mers de Régolithe. À fondre en lingots pour les outils et l'armure d'argent lunaire."),
    "raw_sanguinite": ("From the sanguinite ores deep under the Legion's lands. Smelt it into ingots for the sanguinite tools and armour - the hardest blows.",
                       "Des minerais de sanguinite au fond des terres de la Légion. À fondre en lingots pour les outils et l'armure de sanguinite – les coups les plus forts."),
    "behemoth_shard": ("Falls from the sky after the red moon, and lies in the Behemoth ore of every land of Behemoon.",
                       "Tombe du ciel après la lune rouge, et se trouve dans le minerai de Béhémoth de toutes les terres de Béhémoon."),
    "selenite_helmet": ("Selenite set (all four pieces): turquoise motes rise around the wearer. Its stones glow at night.",
                        "Set de sélénite (les quatre pièces) : des lueurs turquoise montent autour du porteur. Ses pierres brillent la nuit."),
    "lunar_silver_helmet": ("Lunar silver set (all four pieces): lilac moon dust drifts around the wearer. Its crescent glows at night.",
                            "Set d'argent lunaire (les quatre pièces) : une poussière de lune lilas flotte autour du porteur. Son croissant brille la nuit."),
    "sanguinite_helmet": ("Sanguinite set (all four pieces): embers, then flames while fighting. Its cracks glow at night; the pieces do not burn in lava.",
                          "Set de sanguinite (les quatre pièces) : des braises, puis des flammes au combat. Ses fissures brillent la nuit ; les pièces ne brûlent pas dans la lave."),
    "heliorite_helmet": ("Heliorite armour: the strongest of the moon. Made at the smithing table from a regional piece (see the heliorite template).",
                         "Armure d'héliorite : la plus forte de la lune. Se fait à la table de forge à partir d'une pièce régionale (voir le modèle d'héliorite)."),
    "crescent_bud": ("Grows in the violet geodes under the Regolith Seas; glows violet. Only with silk touch.",
                     "Pousse dans les géodes violettes sous les Mers de Régolithe ; brille en violet. Seulement au toucher de soie."),
    "crescent_geode": ("The shell of the violet geodes under the Regolith Seas.", "La coque des géodes violettes sous les Mers de Régolithe."),
    "selenite_lichen": ("Turquoise lichen on the cave walls under the Selenian Vale. With shears.", "Lichen turquoise sur les parois des grottes sous le Val sélénien. Aux cisailles."),
    "ember_vein": ("Lunar stone veined with embers, by the deep lava under the Legion's lands.", "Pierre lunaire veinée de braises, près de la lave profonde sous les terres de la Légion."),
    "jade_spike": ("Jade crystal stalagmites and stalactites, in the great caves under the Selenian Vale. They glow.",
                   "Stalagmites et stalactites de cristal de jade, dans les grandes grottes sous le Val sélénien. Elles luisent."),
    "crescent_spike": ("Violet crystal spikes, in the caves under the Regolith Seas.", "Piques de cristal violet, dans les grottes sous les Mers de Régolithe."),
    "scarlet_spike": ("Red crystal spikes, in the caves under the Legion's lands.", "Piques de cristal rouge, dans les grottes sous les terres de la Légion."),
    "jade_vines": ("Hang from the ceilings of the caves under the Selenian Vale; their tip glows.", "Pendent aux plafonds des grottes sous le Val sélénien ; leur bout brille."),
    "violet_vines": ("Hang from the ceilings of the caves under the Regolith Seas; their tip glows.", "Pendent aux plafonds des grottes sous les Mers de Régolithe ; leur bout brille."),
    "jade_moss": ("Covers the floors and ceilings of the caves under the Selenian Vale. Plants of the Vale grow on it.",
                  "Couvre sols et plafonds des grottes sous le Val sélénien. Les plantes du Val y poussent."),
    "crescent_moss": ("Covers the caves under the Regolith Seas. Moon violets grow on it.", "Couvre les grottes sous les Mers de Régolithe. Les violettes de lune y poussent."),
    "scarlet_crystal": ("Red crystal clusters on the floors and ceilings of the Legion's caves, and in its geodes.",
                        "Grappes de cristal rouge sur les sols et plafonds des grottes de la Légion, et dans ses géodes."),
    "scarlet_crystal_block": ("The inside of the red geodes under the Legion's lands.", "L'intérieur des géodes rouges sous les terres de la Légion."),
    "jade_crafting_table": ("Each wood of the moon has its crafting table (2 planks over 2 logs of that wood). The game's recipe still makes the oak one from any planks.",
                            "Chaque bois de la lune a sa table de craft (2 planches sur 2 bûches de ce bois). La recette du jeu fait toujours celle en chêne avec n'importe quelles planches."),
    "jade_chest": ("Each wood of the moon has its chest, single or double (4 planks and 4 logs of that wood).",
                   "Chaque bois de la lune a son coffre, simple ou double (4 planches et 4 bûches de ce bois)."),
    "deep_lunar_stone": ("Below Y 0 in every land of Behemoon (blended from Y 8 to -8). Drops cobbled deep lunar stone.",
                         "Sous Y 0 dans toutes les terres de Béhémoon (fondu de Y 8 à -8). Donne de la pierre lunaire profonde taillée."),
    "lunar_stone": ("The rock of Behemoon. Drops cobbled lunar stone (itself with silk touch).", "La roche de Béhémoon. Donne de la pierre lunaire taillée (elle-même au toucher de soie)."),
}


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
    put(itm("lunar_coal"), "Lunar Coal", "Charbon lunaire")
    put(blk("lunar_coal_block"), "Block of Lunar Coal", "Bloc de charbon lunaire")
    put(itm("heliorite_upgrade_smithing_template"), "Smithing Template", "Modèle de forge")
    tm = f"item.{MOD}.smithing_template.heliorite_upgrade."
    put(tm + "applies_to", "Moon Equipment", "Équipement de la lune")
    put(tm + "ingredients", "Heliorite", "Héliorite")
    put(tm + "title", "Heliorite Upgrade", "Amélioration en héliorite")
    put(tm + "base_slot_description", "Add selenite, lunar silver or sanguinite armor, weapon, or tool",
        "Ajoutez une pièce d'armure, une arme ou un outil en sélénite, argent lunaire ou sanguinite")
    put(tm + "additions_slot_description", "Add Heliorite", "Ajoutez de l'héliorite")
    for w in WOODS:
        put(blk(f"{w}_crafting_table"), f"{WOOD_EN[w]} Crafting Table", f"Table de craft {fr_wood(w, 'f')}",
            f"Table d'artisanat {fr_wood(w, 'f')}")
        put(blk(f"{w}_chest"), f"{WOOD_EN[w]} Chest", f"Coffre {fr_wood(w)}")
    for key, (e, f) in JEI_INFO.items():
        put(f"jei.{MOD}.info.{key}", e, f)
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
