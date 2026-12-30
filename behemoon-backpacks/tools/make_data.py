"""Models, texts, recipes, loot tables, tags and advancements of the mod. Run: python3 tools/make_data.py (from the project root)"""
import json, os

R = "src/main/resources/"
A = R + "assets/behemoon_backpacks/"
D = R + "data/"
M = "behemoon_backpacks:"
BM = "behemothmoon:"

# id: (English, French, slots, upgrade slots)
PACKS = {
    "enderite": ("Enderite Backpack", "Sac à dos en Enderite", 140, 8),
    "behemoth": ("Behemoth Backpack", "Sac à dos de Béhémoth", 160, 8),
    "lunar_silver": ("Lunar Silver Backpack", "Sac à dos en argent lunaire", 180, 9),
    "sanguinite": ("Sanguinite Backpack", "Sac à dos en sanguinite", 200, 9),
    "selenite": ("Selenite Backpack", "Sac à dos en sélénite", 220, 10),
    "heliorite": ("Heliorite Backpack", "Sac à dos en héliorite", 240, 10),
    "vesh": ("Backpack of Vesh", "Sac de Vesh", 280, 10),
}
MOON = ["behemoth", "lunar_silver", "sanguinite", "selenite", "heliorite"]


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def needs(mod):
    return [{"type": "forge:mod_loaded", "modid": mod}]


en, fr = {}, {}


def t(key, e, f):
    en[key], fr[key] = e, f


t("itemGroup.behemoon_backpacks", "Behemoon - Backpacks", "Behemoon - Sacs à dos")
for k, (e, f, slots, ups) in PACKS.items():
    t("item.behemoon_backpacks.%s_backpack" % k, e, f)
    t("block.behemoon_backpacks.%s_backpack" % k, e, f)
    b = M + "block/%s_backpack" % k
    w(A + "blockstates/%s_backpack.json" % k, {"variants": {
        "facing=north": {"model": b}, "facing=east": {"model": b, "y": 90}, "facing=south": {"model": b, "y": 180}, "facing=west": {"model": b, "y": 270}}})
    w(A + "models/block/%s_backpack.json" % k, {"parent": "sophisticatedbackpacks:block/backpack", "textures": {"clips": M + "block/%s_clips" % k}})
    w(A + "models/item/%s_backpack.json" % k, {"parent": b})
    w(D + "behemoon_backpacks/loot_tables/blocks/%s_backpack.json" % k, {"type": "minecraft:block", "pools": [{
        "bonus_rolls": 0.0, "entries": [{"type": "minecraft:item", "name": M + k + "_backpack"}],
        "functions": [{"function": "sophisticatedbackpacks:copy_backpack_data"}], "name": "main", "rolls": 1.0}]})
for k, n, e, f in (("enderite", 32, "Enderite", "en Enderite"), ("behemoth", 64, "Behemoth", "de Béhémoth")):
    t("item.behemoon_backpacks.stack_upgrade_%s_tier" % k, "Stack Upgrade Tier " + e, "Module d'empilement " + f)
    t("item.behemoon_backpacks.stack_upgrade_%s_tier.tooltip" % k, "Multiplies the number of stacks that can fit in a slot by %d" % n,
      "Multiplie le nombre d'objets par emplacement par %d" % n)

every = [M + k + "_backpack" for k in PACKS]
for tag in ("accessories/tags/items/back", "curios/tags/items/back", "carryon/tags/blocks/block_blacklist"):
    w(D + tag + ".json", {"replace": False, "values": every})

# ---- recipes of the lunar tiers (what the bag holds is kept, like every Sophisticated upgrade)
for k, before, mat, block in (("lunar_silver", "behemoth", "lunar_silver_ingot", "lunar_silver_block"),
                              ("sanguinite", "lunar_silver", "sanguinite_ingot", "sanguinite_block"),
                              ("selenite", "sanguinite", "selenite_gem", "selenite_block")):
    w(D + "behemoon_backpacks/recipes/%s_backpack.json" % k, {
        "type": "sophisticatedbackpacks:backpack_upgrade", "conditions": needs("behemothmoon"), "pattern": ["III", "IBI", "IKI"],
        "key": {"I": {"item": BM + mat}, "K": {"item": BM + block}, "B": {"item": M + before + "_backpack"}},
        "result": {"item": M + k + "_backpack"}})
w(D + "behemoon_backpacks/recipes/heliorite_backpack.json", {
    "type": "sophisticatedbackpacks:smithing_backpack_upgrade", "conditions": needs("behemothmoon"),
    "template": {"item": BM + "heliorite_upgrade_smithing_template"}, "base": {"item": M + "selenite_backpack"},
    "addition": {"item": BM + "heliorite"}, "result": {"item": M + "heliorite_backpack"}})

# 1.2.0: a Black Heart and four Embers of Vesh, sewn on the Heliorite Backpack
w(D + "behemoon_backpacks/recipes/vesh_backpack.json", {
    "type": "sophisticatedbackpacks:backpack_upgrade", "conditions": needs("behemothmoon"), "pattern": ["EHE", "GBG", "EGE"],
    "key": {"E": {"item": BM + "braise_de_vesh"}, "H": {"item": BM + "khar_zuul_heart"}, "G": {"item": BM + "heliorite"}, "B": {"item": M + "heliorite_backpack"}},
    "result": {"item": M + "vesh_backpack"}})


# ---- advancements
def adv(name, icon, frame, parent, xp, title, desc, items=None, mod=None):
    """items: one entry = any item of the list; several entries = all of them."""
    t("advancements.behemoon_backpacks.%s.title" % name, *title)
    t("advancements.behemoon_backpacks.%s.description" % name, *desc)
    display = {"icon": {"item": icon}, "title": {"translate": "advancements.behemoon_backpacks.%s.title" % name},
               "description": {"translate": "advancements.behemoon_backpacks.%s.description" % name}, "frame": frame}
    if parent is None:
        display.update({"background": "minecraft:textures/block/purple_wool.png", "show_toast": False, "announce_to_chat": False})
    o = {}
    if mod:
        o["conditions"] = needs(mod)
    if parent:
        o["parent"] = M + parent
    o["display"] = display
    o["criteria"] = {"has_%d" % i: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": group}]}} for i, group in enumerate(items)}
    if xp:
        o["rewards"] = {"experience": xp}
    w(D + "behemoon_backpacks/advancements/%s.json" % name, o)


SB = "sophisticatedbackpacks:"
ALL_SB = [SB + x + "backpack" for x in ("", "copper_", "iron_", "gold_", "diamond_", "netherite_")]
adv("root", M + "enderite_backpack", "task", None, 0, ("Behemoon - Backpacks", "Behemoon - Sacs à dos"),
    ("Your whole life on your back", "Toute ta vie sur ton dos"), [ALL_SB + every])
adv("enderite", M + "enderite_backpack", "goal", "root", 100, ("From the End, With Luggage", "De l'End, avec bagages"),
    ("Upgrade a Netherite Backpack with Enderite: 140 slots", "Améliore un sac en Netherite avec de l'Enderite : 140 emplacements"), [[M + "enderite_backpack"]])
adv("behemoth", M + "behemoth_backpack", "goal", "enderite", 150, ("A Colossus on Your Shoulders", "Un colosse sur les épaules"),
    ("Craft the Behemoth Backpack: 160 slots", "Fabrique le sac à dos de Béhémoth : 160 emplacements"), [[M + "behemoth_backpack"]], "behemothmoon")
adv("lunar_silver", M + "lunar_silver_backpack", "goal", "behemoth", 200, ("Silver Lining", "Doublure d'argent"),
    ("Craft the Lunar Silver Backpack: 180 slots", "Fabrique le sac à dos en argent lunaire : 180 emplacements"), [[M + "lunar_silver_backpack"]], "behemothmoon")
adv("sanguinite", M + "sanguinite_backpack", "goal", "lunar_silver", 250, ("Spoils of the Legion", "Butin de la Légion"),
    ("Craft the Sanguinite Backpack: 200 slots", "Fabrique le sac à dos en sanguinite : 200 emplacements"), [[M + "sanguinite_backpack"]], "behemothmoon")
adv("selenite", M + "selenite_backpack", "goal", "sanguinite", 300, ("Moonlight Luggage", "Bagage de clair de lune"),
    ("Craft the Selenite Backpack: 220 slots", "Fabrique le sac à dos en sélénite : 220 emplacements"), [[M + "selenite_backpack"]], "behemothmoon")
adv("heliorite", M + "heliorite_backpack", "challenge", "selenite", 500, ("The Sun in a Bag", "Le soleil dans un sac"),
    ("Forge the Heliorite Backpack: 240 slots", "Forge le sac à dos en héliorite : 240 emplacements"),
    [[M + "heliorite_backpack"]], "behemothmoon")
adv("vesh", M + "vesh_backpack", "challenge", "heliorite", 1000, ("It Beats Under the Leather", "Ça bat sous le cuir"),
    ("Sew a Black Heart into a Heliorite Backpack: 280 slots", "Couds un Cœur noir dans un sac en héliorite : 280 emplacements"), [[M + "vesh_backpack"]], "behemothmoon")
adv("stack_enderite", M + "stack_upgrade_enderite_tier", "task", "enderite", 100, ("Fold It Small", "Bien plié, ça rentre"),
    ("Craft the Enderite Stack Upgrade (x32)", "Fabrique le module d'empilement en Enderite (×32)"), [[M + "stack_upgrade_enderite_tier"]])
adv("stack_behemoth", M + "stack_upgrade_behemoth_tier", "challenge", "stack_enderite", 200, ("Bottomless", "Sans fond"),
    ("Craft the Behemoth Stack Upgrade (x64)", "Fabrique le module d'empilement de Béhémoth (×64)"), [[M + "stack_upgrade_behemoth_tier"]], "behemothmoon")

w(A + "lang/en_us.json", en)
w(A + "lang/fr_fr.json", fr)
w(A + "lang/fr_ca.json", fr)
print("ok", len(en), "texts")
