"""
Generates the crafting recipes (Forge conditional recipes: modded ingredients when the mods are present,
vanilla fallbacks otherwise).

    python tools/make_recipes.py

Every modded item id below was checked against the mods' source code (1.20.1 branches).
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "behemothmoon", "recipes")

BRASS_OR_GOLD = ["create:brass_sheet", "minecraft:gold_ingot"]  # either one is accepted


def ingredient(value):
    if isinstance(value, list):
        return [ingredient(v) for v in value]
    if value.startswith("#"):
        return {"tag": value[1:]}
    return {"item": value}


def shaped(pattern, key, result, count=1):
    return {
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": pattern,
        "key": {k: ingredient(v) for k, v in key.items()},
        "result": {"item": result, "count": count},
    }


def modded_items(key):
    items = set()
    for v in key.values():
        for i in (v if isinstance(v, list) else [v]):
            if not i.startswith("#") and not i.startswith("minecraft:") and not i.startswith("behemothmoon:"):
                items.add(i)
    return sorted(items)


def conditional(pattern, key, fallback, result, count=1):
    """key may use modded items; fallback replaces them (char -> vanilla) when any is missing."""
    variants = []
    needed = modded_items(key)
    if needed:
        variants.append({
            "conditions": [{"type": "forge:item_exists", "item": i} for i in needed],
            "recipe": shaped(pattern, key, result, count),
        })
    fb_key = dict(key)
    fb_key.update(fallback)
    assert not modded_items(fb_key), (result, modded_items(fb_key))
    variants.append({"conditions": [{"type": "forge:true"}], "recipe": shaped(pattern, fb_key, result, count)})
    return {"type": "forge:conditional", "recipes": variants}


GOLD = {"P": "minecraft:gold_ingot"}


def dual(pattern, key, fallback, result, count=1):
    """Two separate recipes: the modded one (only loaded when its mods exist) AND a vanilla one, same difficulty."""
    needed = modded_items(key)
    out = {}
    if needed:
        modded = shaped(pattern, key, result, count)
        modded = {"conditions": [{"type": "forge:item_exists", "item": i} for i in needed], **modded}
        out[""] = modded
        vanilla_key = dict(key)
        vanilla_key.update(fallback)
        assert not modded_items(vanilla_key), (result, modded_items(vanilla_key))
        out["_vanilla"] = shaped(pattern, vanilla_key, result, count)
    else:
        out[""] = shaped(pattern, key, result, count)
    return out

RECIPES = {
    # ---- instruments (brass sheet OR gold ingot, even with Create installed)
    "lunar_almanac": conditional(
        ["ATA", "GBG", "PCP"],
        dict(A="minecraft:amethyst_shard", T="minecraft:spyglass", G="minecraft:glow_ink_sac",
             B="minecraft:book", C="minecraft:clock", P=BRASS_OR_GOLD),
        GOLD, "behemothmoon:lunar_almanac"),
    "lunar_hourglass": conditional(
        ["PPP", "GSG", "PAP"],
        dict(P=BRASS_OR_GOLD, G="minecraft:glass", S="#minecraft:sand", A="minecraft:amethyst_shard"),
        GOLD, "behemothmoon:lunar_hourglass"),

    # ---- seals: base
    "blank_lunar_seal": conditional(
        ["PGP", "GAG", "PGP"],
        dict(P=BRASS_OR_GOLD, G="minecraft:glow_ink_sac", A="minecraft:amethyst_shard"),
        GOLD, "behemothmoon:blank_lunar_seal", count=2),

    # ---- seals, gentlest to hardest
    "seal_super_moon": dual(
        ["QGQ", "GBG", "QGQ"],
        dict(Q="minecraft:quartz", G="minecraft:glowstone_dust", B="behemothmoon:blank_lunar_seal"),
        {}, "behemothmoon:seal_super_moon"),
    "seal_harvest_moon": dual(
        ["IWI", "PBP", "IHI"],
        dict(I="mysticalagriculture:inferium_essence", W="minecraft:wheat", P="minecraft:pumpkin",
             H="minecraft:hay_block", B="behemothmoon:blank_lunar_seal"),
        {"I": "minecraft:bone_meal"}, "behemothmoon:seal_harvest_moon"),
    "seal_blue_moon": dual(
        ["LGL", "CBC", "LGL"],
        dict(L="minecraft:lapis_lazuli", G="iceandfire:sapphire_gem", C="minecraft:prismarine_crystals",
             B="behemothmoon:blank_lunar_seal"),
        {"G": "minecraft:diamond"}, "behemothmoon:seal_blue_moon"),
    "seal_blood_moon": dual(
        ["CTC", "OBO", "CFC"],
        dict(C="twilightforest:carminite", T="minecraft:ghast_tear", O="minecraft:bone_block",
             F="minecraft:fermented_spider_eye", B="behemothmoon:blank_lunar_seal"),
        {"C": "minecraft:redstone_block"}, "behemothmoon:seal_blood_moon"),
    "seal_super_harvest_moon": dual(
        ["PGP", "MHM", "PDP"],
        dict(P="mysticalagriculture:prosperity_shard", G="minecraft:golden_carrot",
             M="minecraft:glistering_melon_slice", D="minecraft:diamond", H="behemothmoon:seal_harvest_moon"),
        {"P": "minecraft:emerald"}, "behemothmoon:seal_super_harvest_moon"),
    "seal_super_blue_moon": dual(
        ["SDS", "DHD", "SXS"],
        dict(S="ars_nouveau:source_gem", D="minecraft:diamond", X="minecraft:heart_of_the_sea",
             H="behemothmoon:seal_blue_moon"),
        {"S": "minecraft:lapis_block"}, "behemothmoon:seal_super_blue_moon"),
    "seal_super_blood_moon": dual(
        ["WKW", "NHN", "WXW"],
        dict(W="minecraft:crying_obsidian", K="minecraft:wither_skeleton_skull", N="minecraft:netherite_scrap",
             X="iceandfire:fire_dragon_blood", H="behemothmoon:seal_blood_moon"),
        {"X": "minecraft:dragon_breath"}, "behemothmoon:seal_super_blood_moon"),
    "seal_behemoth_moon": dual(
        ["MAM", "EHE", "MNM"],
        dict(M="apotheosis:epic_material", A="enigmaticlegacy:astral_dust", E="minecraft:echo_shard",
             N="minecraft:nether_star", H="behemothmoon:seal_super_blood_moon"),
        {"M": "minecraft:netherite_ingot", "A": "minecraft:echo_shard"}, "behemothmoon:seal_behemoth_moon"),
}

def shapeless(ingredients, result, count=1, nbt=None):
    r = {"type": "minecraft:crafting_shapeless", "category": "misc",
         "ingredients": [ingredient(i) for i in ingredients], "result": {"item": result, "count": count}}
    if nbt:
        r["result"]["nbt"] = nbt
    return r


def book(enchantment, extra):
    r = shaped(["SXS", "SBS", "SXS"], dict(S="behemothmoon:behemoth_shard", X=extra, B="minecraft:book"), "minecraft:enchanted_book")
    r["result"]["nbt"] = '{StoredEnchantments:[{id:"behemothmoon:%s",lvl:1s}]}' % enchantment
    return r


SHARD = "behemothmoon:behemoth_shard"
INGOT = "behemothmoon:behemoth_ingot"


def upgrade(netherite_piece, result):
    return shaped(["SIS", "SNS", "SSS"], dict(S=SHARD, I=INGOT, N=netherite_piece), result)


RECIPES.update({
    # ---- Behemoth arsenal (vanilla + mod items only)
    "behemoth_ingot": shapeless([SHARD, SHARD, SHARD, SHARD, "minecraft:netherite_ingot"], INGOT),
    # v1.4.1: cheaper, so a whole Meteor Beacon pyramid is reachable (164 blocks = 21 crafts = 84 shards).
    # No way back to ingots (it would duplicate them).
    "behemoth_block": shaped(["OSO", "SAS", "OSO"], dict(O="minecraft:crying_obsidian", S=SHARD, A="minecraft:amethyst_block"),
                             "behemothmoon:behemoth_block", count=8),
    "behemoth_sword": upgrade("minecraft:netherite_sword", "behemothmoon:behemoth_sword"),
    "behemoth_helmet": upgrade("minecraft:netherite_helmet", "behemothmoon:behemoth_helmet"),
    "behemoth_chestplate": upgrade("minecraft:netherite_chestplate", "behemothmoon:behemoth_chestplate"),
    "behemoth_leggings": upgrade("minecraft:netherite_leggings", "behemothmoon:behemoth_leggings"),
    "behemoth_boots": upgrade("minecraft:netherite_boots", "behemothmoon:behemoth_boots"),
    "behemoth_warhammer": shaped(["ISI", "ISI", " R "], dict(I=INGOT, S=SHARD, R="minecraft:blaze_rod"), "behemothmoon:behemoth_warhammer"),
    "meteor_beacon": shaped(["SIS", "IBI", "OOO"], dict(S=SHARD, I=INGOT, B="minecraft:beacon", O="minecraft:crying_obsidian"), "behemothmoon:meteor_beacon"),
    # ---- exclusive enchanted books (level I; combine two at an anvil for higher levels)
    "book_colossus_slayer": book("colossus_slayer", "minecraft:netherite_scrap"),
    "book_starfall": book("starfall", "minecraft:fire_charge"),
    "book_lunar_aegis": book("lunar_aegis", "minecraft:shulker_shell"),
})

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    # v2.16.0: only rewrite our own recipes - other tools and hand-made files (selenian_altar, selenian_heart...) live here too
    for old in os.listdir(OUT):
        if old[:-5].split("_from_")[0] in RECIPES:
            os.remove(os.path.join(OUT, old))
    for name, recipe in RECIPES.items():
        variants = recipe if "type" not in recipe else {"": recipe}
        for suffix, r in variants.items():
            with open(os.path.join(OUT, name + suffix + ".json"), "w") as f:
                json.dump(r, f, indent=2)
            print(name + suffix)
