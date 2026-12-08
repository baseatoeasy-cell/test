"""v2.20.0 - brings the delivery v0.3 (Val sélénien: crops, foods, Valcorne goods) into the mod.

    python3 tools/make_vale_farm.py <delivery v0.3 folder>

Copies the delivered textures, models, blockstates and recipes (crop models get the cutout render type they need in
Forge), adds what the delivery leaves to the integration (attached melon stem turned toward its fruit, glowing
seams of the melon, the growing frond's four ages with their glowing tips, loot tables, tags, the English and
Canadian French names) and never touches the delivered files themselves.
"""
import collections
import json
import os
import shutil
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "behemothmoon")
DATA = os.path.join(ROOT, "data", "behemothmoon")
MOD = "behemothmoon"

# what this tool handles (the rest of v0.3 - fishing, fauna goods, the chestplate - comes later)
ITEMS = ["graines_orge_ilun", "orge_ilun", "pain_ilun", "fourrage_val", "navet_nacre", "navet_nacre_roti", "feve_treille",
         "gousse_treille", "ragout_treille", "graines_melon_lanterne", "tranche_melon_lanterne", "melon_lanterne",
         "viande_valcorne_crue", "viande_valcorne_cuite", "peau_valcorne", "ramure_valcorne", "criniere_valcorne",
         "etoffe_vert_mousse", "pollen_jade", "membrane_mue_plieur", "plaquette_resonance", "clochette_jade", "ecaille_draconique",
         "balise_echo", "plastron_envol_jade"] + [f"{f}_{k}" for f in ("poisson_jade", "deux_rames", "goujon_fronde", "truite_ilun", "anguille_racines")
                                  for k in ("cru", "cuit")]
BLOCK_TEXTURES = (["orge_ilun_stage%d" % i for i in range(8)] + ["navet_nacre_stage%d" % i for i in range(4)]
                  + ["feve_treille_stage%d" % i for i in range(4)] + ["feve_treille_haut_stage2", "feve_treille_haut_stage3"]
                  + ["melon_lanterne_tige_stage%d" % i for i in range(4)] + ["melon_lanterne_tige_liee", "melon_lanterne_side",
                                                                            "melon_lanterne_side_e", "melon_lanterne_top"]
                  + ["lumen_frond_stage%d" % i for i in range(4)] + ["lumen_frond_stage2_e", "lumen_frond_stage3_e"]
                  + ["balise_echo_front", "balise_echo_front_e", "balise_echo_side", "balise_echo_top"])
RECIPES = ["clochette_jade", "pain_ilun", "fourrage_val", "ragout_treille", "feve_treille", "graines_melon_lanterne", "etoffe_vert_mousse"] + [
    f"{x}_{k}" for x in ("navet_nacre_roti", "viande_valcorne_cuite", "poisson_jade_cuit", "deux_rames_cuit", "goujon_fronde_cuit",
                         "truite_ilun_cuit", "anguille_racines_cuit") for k in ("smelting", "smoking", "campfire_cooking")]

EN = {
    "item.behemothmoon.graines_orge_ilun": "Ilun Barley Seeds", "item.behemothmoon.orge_ilun": "Ilun Barley",
    "item.behemothmoon.pain_ilun": "Ilun Bread", "item.behemothmoon.fourrage_val": "Vale Fodder",
    "item.behemothmoon.navet_nacre": "Pearly Turnip", "item.behemothmoon.navet_nacre_roti": "Roasted Pearly Turnip",
    "item.behemothmoon.feve_treille": "Trellis Bean", "item.behemothmoon.gousse_treille": "Trellis Pod",
    "item.behemothmoon.ragout_treille": "Trellis Stew", "item.behemothmoon.graines_melon_lanterne": "Lantern Melon Seeds",
    "item.behemothmoon.tranche_melon_lanterne": "Lantern Melon Slice", "block.behemothmoon.melon_lanterne": "Lantern Melon",
    "item.behemothmoon.viande_valcorne_crue": "Raw Valcorne", "item.behemothmoon.viande_valcorne_cuite": "Roast Valcorne",
    "item.behemothmoon.peau_valcorne": "Valcorne Hide", "item.behemothmoon.ramure_valcorne": "Valcorne Antler",
    "item.behemothmoon.criniere_valcorne": "Valcorne Mane Strand", "item.behemothmoon.etoffe_vert_mousse": "Moss-Green Cloth",
    "block.behemothmoon.orge_ilun_culture": "Ilun Barley", "block.behemothmoon.navet_nacre_culture": "Pearly Turnip",
    "block.behemothmoon.feve_treille_culture": "Trellis Bean", "block.behemothmoon.feve_treille_haut": "Trellis Bean",
    "block.behemothmoon.melon_lanterne_tige": "Lantern Melon Stem",
    "item.behemothmoon.pollen_jade": "Jade Pollen", "item.behemothmoon.membrane_mue_plieur": "Treetop Folder Moult Membrane",
    "item.behemothmoon.plaquette_resonance": "Resonance Plate", "item.behemothmoon.clochette_jade": "Jade Bell",
    "item.behemothmoon.ecaille_draconique": "Draconic Scale", "block.behemothmoon.balise_echo": "Echo Beacon",
    "trim_material.behemothmoon.jade_draconique": "Draconic Jade",
    "item.behemothmoon.plastron_envol_jade": "Jade Flight Chestplate",
    "behemothmoon.pollen.not_planted": "Only a jade grown from a sapling takes pollen",
    "item.behemothmoon.poisson_jade_cru": "Raw Jade Fish", "item.behemothmoon.poisson_jade_cuit": "Cooked Jade Fish",
    "item.behemothmoon.deux_rames_cru": "Raw Two-Oars", "item.behemothmoon.deux_rames_cuit": "Cooked Two-Oars",
    "item.behemothmoon.goujon_fronde_cru": "Raw Frond Gudgeon", "item.behemothmoon.goujon_fronde_cuit": "Cooked Frond Gudgeon",
    "item.behemothmoon.truite_ilun_cru": "Raw Ilun Trout", "item.behemothmoon.truite_ilun_cuit": "Cooked Ilun Trout",
    "item.behemothmoon.anguille_racines_cru": "Raw Root Eel", "item.behemothmoon.anguille_racines_cuit": "Cooked Root Eel", "block.behemothmoon.melon_lanterne_tige_liee": "Lantern Melon Stem",
}
FR_EXTRA = {"block.behemothmoon.melon_lanterne_tige_liee": "Tige de melon-lanterne",
            "behemothmoon.pollen.not_planted": "Seul un jade issu d’une pousse plantée prend le pollen"}


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def read(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f, object_pairs_hook=collections.OrderedDict)


def cutout(model):
    model["render_type"] = "minecraft:cutout"
    return model


def glow_overlay(parent_elements, texture):
    """Elements of a cross model again, with the glowing texture and full light (the frond's tips, the seams)."""
    out = []
    for e in parent_elements:
        e = json.loads(json.dumps(e))
        for face in e["faces"].values():
            face["texture"] = "#glow"
        e["forge_data"] = {"block_light": 15, "sky_light": 15}
        out.append(e)
    return out


CROSS = [
    {"from": [0.8, 0, 8], "to": [15.2, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True},
     "shade": False, "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#cross"}, "south": {"uv": [0, 0, 16, 16], "texture": "#cross"}}},
    {"from": [8, 0, 0.8], "to": [8, 16, 15.2], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True},
     "shade": False, "faces": {"west": {"uv": [0, 0, 16, 16], "texture": "#cross"}, "east": {"uv": [0, 0, 16, 16], "texture": "#cross"}}},
]


def main(src):
    sa = os.path.join(src, "assets", MOD)
    for name in ITEMS:
        shutil.copyfile(os.path.join(sa, "textures", "item", name + ".png"), os.path.join(ASSETS, "textures", "item", name + ".png"))
        shutil.copyfile(os.path.join(sa, "models", "item", name + ".json"), os.path.join(ASSETS, "models", "item", name + ".json"))
    for name in BLOCK_TEXTURES:
        shutil.copyfile(os.path.join(sa, "textures", "block", name + ".png"), os.path.join(ASSETS, "textures", "block", name + ".png"))
    # crop models and states as delivered, with the cutout render type
    for f in os.listdir(os.path.join(sa, "models", "block")):
        m = read(os.path.join(sa, "models", "block", f))
        if m.get("parent") in ("minecraft:block/crop", "minecraft:block/cross"):
            cutout(m)
        if f == "melon_lanterne.json":
            continue
        write(os.path.join(ASSETS, "models", "block", f), m)
    for f in ("orge_ilun_culture", "navet_nacre_culture", "feve_treille_culture", "feve_treille_haut", "melon_lanterne_tige"):
        shutil.copyfile(os.path.join(sa, "blockstates", f + ".json"), os.path.join(ASSETS, "blockstates", f + ".json"))
    # the melon: a cut column, the seams glowing faintly over it
    write(os.path.join(ASSETS, "models", "block", "melon_lanterne.json"), {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
        "textures": {"particle": f"{MOD}:block/melon_lanterne_side", "side": f"{MOD}:block/melon_lanterne_side",
                     "end": f"{MOD}:block/melon_lanterne_top", "glow": f"{MOD}:block/melon_lanterne_side_e"},
        "elements": [
            {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                "down": {"texture": "#end", "cullface": "down"}, "up": {"texture": "#end", "cullface": "up"},
                "north": {"texture": "#side", "cullface": "north"}, "south": {"texture": "#side", "cullface": "south"},
                "west": {"texture": "#side", "cullface": "west"}, "east": {"texture": "#side", "cullface": "east"}}},
            {"from": [0, 0, 0], "to": [16, 16, 16], "forge_data": {"block_light": 15, "sky_light": 15}, "faces": {
                "north": {"texture": "#glow", "cullface": "north"}, "south": {"texture": "#glow", "cullface": "south"},
                "west": {"texture": "#glow", "cullface": "west"}, "east": {"texture": "#glow", "cullface": "east"}}}]})
    write(os.path.join(ASSETS, "blockstates", "melon_lanterne.json"), {"variants": {"": {"model": f"{MOD}:block/melon_lanterne"}}})
    # the bound stem turned toward its fruit (the delivered texture leans to the right of the picture)
    rot = {"east": 0, "south": 90, "west": 180, "north": 270}
    write(os.path.join(ASSETS, "blockstates", "melon_lanterne_tige_liee.json"), {"variants": {
        f"facing={d}": {"model": f"{MOD}:block/melon_lanterne_tige_liee", "y": r} for d, r in rot.items()}})
    # the frond's four ages, the glowing tips at 2 and 3
    for age in range(4):
        m = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
             "textures": {"particle": f"{MOD}:block/lumen_frond_stage{age}", "cross": f"{MOD}:block/lumen_frond_stage{age}"},
             "elements": json.loads(json.dumps(CROSS))}
        if age >= 2:
            m["textures"]["glow"] = f"{MOD}:block/lumen_frond_stage{age}_e"
            m["elements"] += glow_overlay(CROSS, "glow")
        write(os.path.join(ASSETS, "models", "block", f"lumen_frond_stage{age}.json"), m)
    write(os.path.join(ASSETS, "blockstates", "lumen_frond.json"), {"variants": {
        f"age={a}": {"model": f"{MOD}:block/lumen_frond_stage{a}"} for a in range(4)}})
    # recipes as delivered
    for r in RECIPES:
        shutil.copyfile(os.path.join(src, "data", MOD, "recipes", r + ".json"), os.path.join(DATA, "recipes", r + ".json"))
    # the hide counts as leather (tag forge:leather) and tans into one
    write(os.path.join(DATA, "recipes", "cuir_de_peau_valcorne.json"), {
        "type": "minecraft:crafting_shapeless", "ingredients": [{"item": f"{MOD}:peau_valcorne"}], "result": {"item": "minecraft:leather"}})
    # the echo beacon: faces of the delivery, its front flashing when it answers
    tex = {"top": f"{MOD}:block/balise_echo_top", "side": f"{MOD}:block/balise_echo_side", "front": f"{MOD}:block/balise_echo_front",
           "particle": f"{MOD}:block/balise_echo_side"}
    write(os.path.join(ASSETS, "models", "block", "balise_echo.json"), {"parent": "minecraft:block/orientable", "textures": {
        "top": tex["top"], "side": tex["side"], "front": tex["front"]}})
    lit = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
           "textures": dict(tex, glow=f"{MOD}:block/balise_echo_front_e"),
           "elements": [
               {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
                   "down": {"texture": "#top", "cullface": "down"}, "up": {"texture": "#top", "cullface": "up"},
                   "north": {"texture": "#front", "cullface": "north"}, "south": {"texture": "#side", "cullface": "south"},
                   "west": {"texture": "#side", "cullface": "west"}, "east": {"texture": "#side", "cullface": "east"}}},
               {"from": [0, 0, 0], "to": [16, 16, 16], "forge_data": {"block_light": 15, "sky_light": 15},
                "faces": {"north": {"texture": "#glow", "cullface": "north"}}}]}
    write(os.path.join(ASSETS, "models", "block", "balise_echo_lit.json"), lit)
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    write(os.path.join(ASSETS, "blockstates", "balise_echo.json"), {"variants": {
        f"facing={d},lit={l}": {"model": f"{MOD}:block/balise_echo" + ("_lit" if l == "true" else ""), "y": r}
        for d, r in rot.items() for l in ("false", "true")}})
    write(os.path.join(DATA, "recipes", "balise_echo.json"), {"type": "minecraft:crafting_shapeless", "ingredients": [
        {"item": f"{MOD}:plaquette_resonance"}, {"item": f"{MOD}:lunar_stone"}, {"item": f"{MOD}:lunar_stone"}],
        "result": {"item": f"{MOD}:balise_echo"}})
    write(os.path.join(DATA, "loot_tables", "blocks", "balise_echo.json"), {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [drop(f"{MOD}:balise_echo")], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    # the Jade draconique trim material (sheet 05): its palette, the atlas permutation, the ingredient
    pal = os.path.join(ASSETS, "textures", "trims", "color_palettes")
    os.makedirs(pal, exist_ok=True)
    shutil.copyfile(os.path.join(sa, "textures", "trims", "color_palettes", "jade_draconique.png"), os.path.join(pal, "jade_draconique.png"))
    write(os.path.join(DATA, "trim_material", "jade_draconique.json"), {
        "asset_name": "jade_draconique", "ingredient": f"{MOD}:ecaille_draconique", "item_model_index": 0.85,
        "description": {"translate": f"trim_material.{MOD}.jade_draconique", "color": "#3F9A6E"}})
    write(os.path.join(ROOT, "data", "minecraft", "tags", "items", "trim_materials.json"), {"replace": False, "values": [f"{MOD}:ecaille_draconique"]})
    patterns = ["coast", "sentry", "dune", "wild", "ward", "eye", "vex", "tide", "snout", "rib", "spire", "wayfinder", "shaper", "silence",
                "raiser", "host"]
    write(os.path.join(ROOT, "assets", "minecraft", "atlases", "armor_trims.json"), {"sources": [{
        "type": "paletted_permutations",
        "textures": [f"minecraft:trims/models/armor/{p}" for p in patterns] + [f"minecraft:trims/models/armor/{p}_leggings" for p in patterns],
        "palette_key": "minecraft:trims/color_palettes/trim_palette",
        "permutations": {"jade_draconique": f"{MOD}:trims/color_palettes/jade_draconique"}}]})
    # the Plastron d'Envol de jade: its 3D model (plastron and wings, drawn by PlastronLayer), an empty vanilla layer,
    # the graft that keeps the selenite chestplate's name, enchantments, trim and wear
    shutil.copyfile(os.path.join(src, "Equipement", "Plastron-Envol-de-Jade", "Plastron-Envol-de-Jade.glb"),
                    os.path.join(ASSETS, "creatures", "plastron_envol_jade.glb"))
    from PIL import Image
    os.makedirs(os.path.join(ASSETS, "textures", "models", "armor"), exist_ok=True)
    Image.new("RGBA", (64, 32), (0, 0, 0, 0)).save(os.path.join(ASSETS, "textures", "models", "armor", "empty.png"))
    write(os.path.join(DATA, "recipes", "plastron_envol_jade.json"), {
        "type": f"{MOD}:graft", "category": "equipment", "pattern": ["E E", " P ", "E E"],
        "key": {"E": {"item": f"{MOD}:ecaille_draconique"}, "P": {"item": f"{MOD}:selenite_chestplate"}},
        "result": {"item": f"{MOD}:plastron_envol_jade"}})
    # fishing in the Vale (ValeFishingModifier)
    write(os.path.join(DATA, "loot_modifiers", "vale_fishing.json"), {"type": f"{MOD}:vale_fishing", "conditions": []})
    glm = os.path.join(ROOT, "data", "forge", "loot_modifiers", "global_loot_modifiers.json")
    g = read(glm)
    if f"{MOD}:vale_fishing" not in g["entries"]:
        g["entries"].append(f"{MOD}:vale_fishing")
    write(glm, g)
    loot()
    tags()
    lang(os.path.join(sa, "lang", "fr_fr.json"))


def drop(item, count=None, conditions=None, functions=None):
    e = {"type": "minecraft:item", "name": item}
    fn = list(functions or [])
    if count:
        fn.insert(0, {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": count[0], "max": count[1]}})
    if fn:
        e["functions"] = fn
    if conditions:
        e["conditions"] = conditions
    return e


def age_is(block, age):
    return {"condition": "minecraft:block_state_property", "block": f"{MOD}:{block}", "properties": {"age": str(age)}}


def loot():
    lt = os.path.join(DATA, "loot_tables", "blocks")
    explo = [{"function": "minecraft:explosion_decay"}]
    # barley: like wheat - ripe, 1-2 sheaves and 1 seed plus a bonus seed; unripe, one seed
    write(os.path.join(lt, "orge_ilun_culture.json"), {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
            drop(f"{MOD}:orge_ilun", (1, 2), [age_is("orge_ilun_culture", 7)]), drop(f"{MOD}:graines_orge_ilun")]}]},
        {"rolls": 1, "entries": [drop(f"{MOD}:graines_orge_ilun", (1, 2))], "conditions": [age_is("orge_ilun_culture", 7)]}],
        "functions": explo})
    write(os.path.join(lt, "navet_nacre_culture.json"), {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
            drop(f"{MOD}:navet_nacre", (1, 3), [age_is("navet_nacre_culture", 3)]), drop(f"{MOD}:navet_nacre")]}]}], "functions": explo})
    write(os.path.join(lt, "feve_treille_culture.json"), {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [drop(f"{MOD}:feve_treille")]},
        {"rolls": 1, "entries": [drop(f"{MOD}:gousse_treille")], "conditions": [age_is("feve_treille_culture", 3)]}], "functions": explo})
    for stem in ("melon_lanterne_tige", "melon_lanterne_tige_liee"):
        write(os.path.join(lt, stem + ".json"), {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [drop(f"{MOD}:graines_melon_lanterne")]}], "functions": explo})
    write(os.path.join(lt, "melon_lanterne.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:alternatives", "children": [
            drop(f"{MOD}:melon_lanterne", conditions=[{"condition": "minecraft:match_tool", "predicate": {"enchantments": [
                {"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}]),
            drop(f"{MOD}:tranche_melon_lanterne", (3, 5), functions=[
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:uniform_bonus_count",
                 "parameters": {"bonusMultiplier": 1}},
                {"function": "minecraft:limit_count", "limit": {"max": 9}}, {"function": "minecraft:explosion_decay"}])]}]}]})
    # the Vale's grass gives a few barley seeds (sheet 02), rarely a turnip, a bean or a melon seed until the
    # Selenian gardens exist
    grass = os.path.join(lt, "selenian_grass.json")
    g = read(grass) if os.path.exists(grass) else {"type": "minecraft:block", "pools": []}
    g["pools"] = [p for p in g["pools"] if not p.get("behemothmoon_seeds")]
    shears = {"condition": "minecraft:inverted", "term": {"condition": "minecraft:match_tool", "predicate": {"items": ["minecraft:shears"]}}}
    for item, chance in ((f"{MOD}:graines_orge_ilun", 0.125), (f"{MOD}:navet_nacre", 0.02), (f"{MOD}:feve_treille", 0.02),
                         (f"{MOD}:graines_melon_lanterne", 0.02)):
        g["pools"].append({"behemothmoon_seeds": True, "rolls": 1, "entries": [drop(item)],
                           "conditions": [shears, {"condition": "minecraft:random_chance", "chance": chance}]})
    write(grass, g)


def tags():
    tg = os.path.join(DATA, "tags")
    write(os.path.join(tg, "blocks", "trellis_supports.json"), {"replace": False, "values": ["#minecraft:fences", "#minecraft:walls"]})
    mc = os.path.join(ROOT, "data", "minecraft", "tags")
    write(os.path.join(mc, "blocks", "crops.json"), {"replace": False, "values": [
        f"{MOD}:orge_ilun_culture", f"{MOD}:navet_nacre_culture", f"{MOD}:feve_treille_culture"]})
    write(os.path.join(mc, "blocks", "maintains_farmland.json"), {"replace": False, "values": [
        f"{MOD}:orge_ilun_culture", f"{MOD}:navet_nacre_culture", f"{MOD}:feve_treille_culture", f"{MOD}:melon_lanterne_tige",
        f"{MOD}:melon_lanterne_tige_liee"]})
    write(os.path.join(mc, "blocks", "mineable", "pickaxe.json"), merge_tag(os.path.join(mc, "blocks", "mineable", "pickaxe.json"),
                                                                             [f"{MOD}:balise_echo"]))
    write(os.path.join(mc, "blocks", "mineable", "axe.json"), merge_tag(os.path.join(mc, "blocks", "mineable", "axe.json"),
                                                                         [f"{MOD}:melon_lanterne"]))
    fg = os.path.join(ROOT, "data", "forge", "tags", "items")
    write(os.path.join(fg, "leather.json"), {"replace": False, "values": [f"{MOD}:peau_valcorne"]})
    write(os.path.join(fg, "seeds.json"), {"replace": False, "values": [f"{MOD}:graines_orge_ilun", f"{MOD}:graines_melon_lanterne",
                                                                        f"{MOD}:feve_treille"]})
    write(os.path.join(ROOT, "data", "minecraft", "tags", "items", "fishes.json"), {"replace": False, "values": [
        f"{MOD}:{f}_{k}" for f in ("poisson_jade", "deux_rames", "goujon_fronde", "truite_ilun", "anguille_racines") for k in ("cru", "cuit")]})
    write(os.path.join(fg, "crops.json"), {"replace": False, "values": [f"{MOD}:orge_ilun", f"{MOD}:navet_nacre"]})
    write(os.path.join(ROOT, "data", "minecraft", "tags", "items", "villager_plantable_seeds.json"),
          {"replace": False, "values": [f"{MOD}:graines_orge_ilun", f"{MOD}:navet_nacre"]})


def merge_tag(path, values):
    t = read(path) if os.path.exists(path) else {"replace": False, "values": []}
    for v in values:
        if v not in t["values"]:
            t["values"].append(v)
    return t


def lang(fr_path):
    fr = read(fr_path)
    keys = [k for k in fr if any(k.endswith("." + i) for i in ITEMS) or k in EN] + list(FR_EXTRA)
    for code in ("fr_fr", "fr_ca", "en_us"):
        p = os.path.join(ASSETS, "lang", code + ".json")
        d = read(p)
        for k in set(keys) | set(EN):
            d[k] = EN.get(k, fr.get(k)) if code == "en_us" else fr.get(k, FR_EXTRA.get(k, EN.get(k)))
        write(p, d)


if __name__ == "__main__":
    main(sys.argv[1])
