"""v2.21.0 - data and assets of the Vale's retouch (Alexandre's feedback of 08/12) and of its caves (delivery
"Faune des grottes"): Selenian farmland and path, dried fronds, antler powder, herder's horn, the caves' Paillette
and Mousse douce with their blocks, the two cave creatures' eggs; loot, recipes, tags; names, messages and the JEI
pages (key U / R) of everything the Vale has, in EN / FR / FR-CA.

    python3 tools/vale221_data.py [delivery4]
"""
import json
import os
import shutil
import sys

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "behemothmoon")
DATA = os.path.join(RES, "data", "behemothmoon")
MOD = "behemothmoon"


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def read(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def m(name):
    return f"{MOD}:{name}"


# ---------------------------------------------------------------- models and block states

def models():
    item = os.path.join(ASSETS, "models", "item")
    block = os.path.join(ASSETS, "models", "block")
    states = os.path.join(ASSETS, "blockstates")
    for name in ("poudre_ramure", "cor_patre", "fronde_sechee", "paillette_voute", "mousse_douce"):
        write(os.path.join(item, name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": m("item/" + name)}})
    for egg in ("papillon_des_voutes", "mousselet_des_corniches",
                # v2.22.0 - the Mers de Regolithe
                "sautefaille_du_croissant", "loup_des_iles", "fendecume", "kraken_des_profondeurs", "meduse_lanterne",
                "voilier_des_brisants", "retourne_galet", "fusant_amethyste", "pelerin_du_croissant", "rosace_des_tombants"):
        write(os.path.join(item, egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    # Selenian farmland: dry and wet, like the Overworld's
    write(os.path.join(block, "selenian_farmland.json"), {"parent": "minecraft:block/template_farmland",
                                                          "textures": {"dirt": m("block/selenian_soil"), "top": m("block/selenian_farmland")}})
    write(os.path.join(block, "selenian_farmland_moist.json"), {"parent": "minecraft:block/template_farmland",
                                                                "textures": {"dirt": m("block/selenian_soil"), "top": m("block/selenian_farmland_moist")}})
    write(os.path.join(states, "selenian_farmland.json"), {"variants": {
        f"moisture={i}": {"model": m("block/selenian_farmland_moist" if i == 7 else "block/selenian_farmland")} for i in range(8)}})
    write(os.path.join(item, "selenian_farmland.json"), {"parent": m("block/selenian_farmland")})
    # the path: the Overworld's shape, the moon's textures
    write(os.path.join(block, "selenian_path.json"), {"parent": "minecraft:block/dirt_path", "textures": {
        "top": m("block/selenian_path_top"), "side": m("block/selenian_path_side"), "bottom": m("block/selenian_soil"),
        "particle": m("block/selenian_soil")}})
    write(os.path.join(states, "selenian_path.json"), {"variants": {"": [{"model": m("block/selenian_path")}, {"model": m("block/selenian_path"), "y": 90},
                                                                         {"model": m("block/selenian_path"), "y": 180}, {"model": m("block/selenian_path"), "y": 270}]}})
    write(os.path.join(item, "selenian_path.json"), {"parent": m("block/selenian_path")})
    # dried frond block (a bundle, like dried kelp)
    write(os.path.join(block, "bloc_frondes_sechees.json"), {"parent": "minecraft:block/cube_column", "textures": {
        "end": m("block/bloc_frondes_sechees_top"), "side": m("block/bloc_frondes_sechees_side")}})
    write(os.path.join(states, "bloc_frondes_sechees.json"), {"variants": {"": {"model": m("block/bloc_frondes_sechees")}}})
    write(os.path.join(item, "bloc_frondes_sechees.json"), {"parent": m("block/bloc_frondes_sechees")})
    # soft moss block and carpet
    write(os.path.join(block, "bloc_mousse_douce.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": m("block/bloc_mousse_douce")}})
    write(os.path.join(states, "bloc_mousse_douce.json"), {"variants": {"": {"model": m("block/bloc_mousse_douce")}}})
    write(os.path.join(item, "bloc_mousse_douce.json"), {"parent": m("block/bloc_mousse_douce")})
    write(os.path.join(block, "tapis_mousse_douce.json"), {"parent": "minecraft:block/carpet", "textures": {"wool": m("block/bloc_mousse_douce")}})
    write(os.path.join(states, "tapis_mousse_douce.json"), {"variants": {"": {"model": m("block/tapis_mousse_douce")}}})
    write(os.path.join(item, "tapis_mousse_douce.json"), {"parent": m("block/tapis_mousse_douce")})


# ---------------------------------------------------------------- loot, recipes, tags

def self_drop(name):
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": m(name)}],
                                                  "conditions": [{"condition": "minecraft:survives_explosion"}]}]}


def loot():
    lt = os.path.join(DATA, "loot_tables", "blocks")
    for name in ("selenian_farmland", "selenian_path"):
        write(os.path.join(lt, name + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": m("selenian_soil")}],
                                                                                        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for name in ("bloc_frondes_sechees", "bloc_mousse_douce", "tapis_mousse_douce"):
        write(os.path.join(lt, name + ".json"), self_drop(name))


def shapeless(name, ingredients, result, count=1):
    write(os.path.join(DATA, "recipes", name + ".json"), {"type": "minecraft:crafting_shapeless",
                                                          "ingredients": [{"item": i} for i in ingredients],
                                                          "result": {"item": result, "count": count}})


def shaped(name, pattern, key, result, count=1):
    write(os.path.join(DATA, "recipes", name + ".json"), {"type": "minecraft:crafting_shaped", "pattern": pattern,
                                                          "key": {k: {"item": v} for k, v in key.items()},
                                                          "result": {"item": result, "count": count}})


def cooking(name, ingredient, result, xp=0.1):
    for kind, t in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)):
        write(os.path.join(DATA, "recipes", f"{name}_{kind}.json"), {"type": "minecraft:" + kind, "ingredient": {"item": ingredient},
                                                                     "result": result, "experience": xp, "cookingtime": t})


def recipes():
    cooking("fronde_sechee", m("lumen_frond"), m("fronde_sechee"))
    shaped("bloc_frondes_sechees", ["FFF", "FFF", "FFF"], {"F": m("fronde_sechee")}, m("bloc_frondes_sechees"))
    shapeless("fronde_sechee_du_bloc", [m("bloc_frondes_sechees")], m("fronde_sechee"), 9)
    shapeless("poudre_ramure", [m("ramure_valcorne")], m("poudre_ramure"), 3)
    shaped("cor_patre", [" R", "PS"], {"R": m("ramure_valcorne"), "P": m("peau_valcorne"), "S": "minecraft:string"}, m("cor_patre"))
    shaped("bloc_mousse_douce", ["MM", "MM"], {"M": m("mousse_douce")}, m("bloc_mousse_douce"))
    shaped("tapis_mousse_douce", ["BB"], {"B": m("bloc_mousse_douce")}, m("tapis_mousse_douce"), 3)
    shapeless("colorant_cyan_de_paillette", [m("paillette_voute")], "minecraft:cyan_dye")
    shapeless("laine_verte_d_etoffe", [m("etoffe_vert_mousse")], "minecraft:green_wool")


def merge_tag(path, values):
    d = read(path) if os.path.exists(path) else {"replace": False, "values": []}
    for v in values:
        if v not in d["values"]:
            d["values"].append(v)
    write(path, d)


def tags():
    mc = os.path.join(RES, "data", "minecraft", "tags")
    merge_tag(os.path.join(mc, "blocks", "mineable", "shovel.json"), [m("selenian_farmland"), m("selenian_path")])
    merge_tag(os.path.join(mc, "blocks", "mineable", "hoe.json"), [m("bloc_frondes_sechees"), m("bloc_mousse_douce"), m("tapis_mousse_douce")])
    for t in ("dampens_vibrations", "occludes_vibration_signals"):
        merge_tag(os.path.join(mc, "blocks", t + ".json"), [m("bloc_mousse_douce"), m("tapis_mousse_douce")])
    merge_tag(os.path.join(mc, "blocks", "enderman_holdable.json"), [m("bloc_mousse_douce")])
    # v2.21.1: the axes that can take a Jade Dragon's scales (the dimension's own metals)
    merge_tag(os.path.join(DATA, "tags", "items", "dragon_scale_axes.json"),
              [m("lunar_silver_axe"), m("selenite_axe"), m("sanguinite_axe"), m("heliorite_axe")])


# ---------------------------------------------------------------- names, messages

NAMES = {
    # v2.22.0 - the Mers de Regolithe
    "entity.behemothmoon.sautefaille_du_croissant": ("Sautefaille du Croissant", "Crescent Rift Leaper"),
    "entity.behemothmoon.loup_des_iles": ("Loup des îles", "Isle Wolf"),
    "entity.behemothmoon.fendecume": ("Fendécume", "Foamsplitter"),
    "entity.behemothmoon.kraken_des_profondeurs": ("Kraken des profondeurs", "Deep Kraken"),
    "entity.behemothmoon.meduse_lanterne": ("Méduse-lanterne", "Lantern Jelly"),
    "entity.behemothmoon.voilier_des_brisants": ("Voilier des brisants", "Breaker Sailray"),
    "entity.behemothmoon.retourne_galet": ("Retourne-galet", "Pebble Flipper"),
    "entity.behemothmoon.fusant_amethyste": ("Fusant d'améthyste", "Amethyst Darter"),
    "entity.behemothmoon.pelerin_du_croissant": ("Pèlerin du Croissant", "Crescent Pilgrim"),
    "entity.behemothmoon.rosace_des_tombants": ("Rosace des tombants", "Cliff Rosette"),
    "item.behemothmoon.sautefaille_du_croissant_spawn_egg": ("Œuf d'apparition de Sautefaille du Croissant", "Crescent Rift Leaper Spawn Egg"),
    "item.behemothmoon.loup_des_iles_spawn_egg": ("Œuf d'apparition de Loup des îles", "Isle Wolf Spawn Egg"),
    "item.behemothmoon.fendecume_spawn_egg": ("Œuf d'apparition de Fendécume", "Foamsplitter Spawn Egg"),
    "item.behemothmoon.kraken_des_profondeurs_spawn_egg": ("Œuf d'apparition de Kraken des profondeurs", "Deep Kraken Spawn Egg"),
    "item.behemothmoon.meduse_lanterne_spawn_egg": ("Œuf d'apparition de Méduse-lanterne", "Lantern Jelly Spawn Egg"),
    "item.behemothmoon.voilier_des_brisants_spawn_egg": ("Œuf d'apparition de Voilier des brisants", "Breaker Sailray Spawn Egg"),
    "item.behemothmoon.retourne_galet_spawn_egg": ("Œuf d'apparition de Retourne-galet", "Pebble Flipper Spawn Egg"),
    "item.behemothmoon.fusant_amethyste_spawn_egg": ("Œuf d'apparition de Fusant d'améthyste", "Amethyst Darter Spawn Egg"),
    "item.behemothmoon.pelerin_du_croissant_spawn_egg": ("Œuf d'apparition de Pèlerin du Croissant", "Crescent Pilgrim Spawn Egg"),
    "item.behemothmoon.rosace_des_tombants_spawn_egg": ("Œuf d'apparition de Rosace des tombants", "Cliff Rosette Spawn Egg"),
    # id: (FR, EN)
    "block.behemothmoon.selenian_farmland": ("Terre labourée sélénienne", "Selenian Farmland"),
    "block.behemothmoon.selenian_path": ("Chemin sélénien", "Selenian Path"),
    "item.behemothmoon.fronde_sechee": ("Fronde séchée", "Dried Frond"),
    "block.behemothmoon.bloc_frondes_sechees": ("Bloc de frondes séchées", "Dried Frond Block"),
    "item.behemothmoon.poudre_ramure": ("Poudre de ramure", "Antler Powder"),
    "item.behemothmoon.cor_patre": ("Cor du pâtre", "Herder's Horn"),
    "item.behemothmoon.paillette_voute": ("Paillette de voûte", "Vault Spangle"),
    "item.behemothmoon.mousse_douce": ("Mousse douce", "Soft Moss"),
    "block.behemothmoon.bloc_mousse_douce": ("Bloc de mousse douce", "Soft Moss Block"),
    "block.behemothmoon.tapis_mousse_douce": ("Tapis de mousse douce", "Soft Moss Carpet"),
    "entity.behemothmoon.papillon_des_voutes": ("Papillon des voûtes", "Vault Moth"),
    "entity.behemothmoon.mousselet_des_corniches": ("Mousselet des corniches", "Ledge Mossling"),
    "item.behemothmoon.papillon_des_voutes_spawn_egg": ("Œuf d'apparition de Papillon des voûtes", "Vault Moth Spawn Egg"),
    "item.behemothmoon.mousselet_des_corniches_spawn_egg": ("Œuf d'apparition de Mousselet des corniches", "Ledge Mossling Spawn Egg"),
    "entity.behemothmoon.valcorne_male": ("Valcorne mâle", "Valcorne Stag"),
    "entity.behemothmoon.valcorne_femelle": ("Valcorne femelle", "Valcorne Doe"),
    "entity.behemothmoon.valcorne_petit": ("Petit Valcorne", "Valcorne Calf"),
    "behemothmoon.feve.need_support": ("La fève de treille se plante contre une barrière ou un muret (posé juste à côté).",
                                       "The trellis bean is planted against a fence or a wall (right next to it)."),
    "behemothmoon.feve.need_farmland": ("La fève de treille se plante sur une terre labourée.", "The trellis bean is planted on farmland."),
    "behemothmoon.feve.need_room": ("Il faut de la place au-dessus : la fève grimpe sur 2 blocs.", "It needs room above: the bean climbs 2 blocks high."),
    "behemothmoon.cor_patre.heard": ("%s Valcorne(s) vous ont entendu et arrivent.", "%s Valcorne(s) heard you and are coming."),
    "behemothmoon.cor_patre.none": ("Aucun Valcorne à portée (48 blocs).", "No Valcorne within reach (48 blocks)."),
    "subtitles.behemothmoon.item.cor_patre": ("Le cor du pâtre sonne", "Herder's horn sounds"),
    "behemothmoon.locate.dragon.found": ("Tanière d'un Dragon de jade : %s, à %s blocs (%s)", "A Jade Dragon's den: %s, %s blocks away (%s)"),
    "behemothmoon.locate.dragon.home": ("le dragon est là", "the dragon is there"),
    "behemothmoon.locate.dragon.away": ("le dragon n'y est pas en ce moment", "the dragon is not there now"),
    "behemothmoon.locate.dragon.unknown": ("pas encore explorée", "not explored yet"),
    "behemothmoon.locate.dragon.none": ("Aucune tanière à moins de 2 000 blocs.", "No den within 2,000 blocks."),
    "behemothmoon.chronicles.seleniens.p4": (
        "La faune du Val : les Valcornes paissent en troupeaux sur les prairies et se couchent la nuit ; les adultes protègent les petits. Le Lynx du Val vit seul, s’écarte du voyageur calme et fuit le Dragon. "
        "Les Plieurs de cime vivent sur les couronnes des petits jades et planent d’un arbre à l’autre ; les Oriflammes flottent au-dessus des clairières. Dans les rivières passent des bancs de Poissons de jade et de Deux-Rames, "
        "et l’Échassier d’Ilun arpente les gués à l’aube et au crépuscule. Le Sonde-roche sonde la pierre des rochers qui affleurent. Dans les grottes, les Papillons des voûtes butinent les lianes fleuries "
        "et les Mousselets des corniches broutent les fougères des terrasses. Sous un jade géant, dans sa tanière, veille un Dragon de jade : il avertit avant de frapper. "
        "Approche-toi lentement : une bête qu’on brusque s’enfuit.",
        "The Vale's wildlife: Valcornes graze in herds on the meadows and lie down at night; the adults protect the young. The Vale Lynx lives alone, steps aside from a calm traveller and flees the Dragon. "
        "Treetop Folders live on the crowns of the small jades and glide from tree to tree; Oriflammes float above the clearings. Schools of Jade Fish and Two-Oars pass in the rivers, "
        "and the Ilun Wader walks the fords at dawn and dusk. The Rock Sounder sounds the stone of the rocks that stick out. In the caves, Vault Moths sip at the flowering vines "
        "and Ledge Mosslings graze the ferns of the terraces. Under a great jade, in its den, a Jade Dragon keeps watch: it warns before it strikes. "
        "Come near slowly: a startled beast runs away."),
    "behemothmoon.chronicles.seleniens.p5": (
        "Vivre dans le Val : la houe fait de l’herbe sélénienne une terre labourée sélénienne, où tout pousse ; l’herbe du Val cache des graines d’orge d’Ilun (et plus rarement un navet nacré, une fève de treille ou une graine de melon-lanterne). "
        "L’orge donne le pain d’Ilun et le fourrage du Val ; la fève grimpe contre une barrière ou un muret et se récolte aux cisailles, le melon-lanterne pousse à côté de sa tige, la fronde séchée brûle comme le varech. "
        "Le Valcorne suit qui tient du fourrage ; un mâle et une femelle nourris donnent un petit, et le cor du pâtre rappelle le troupeau. La ramure se broie en engrais. "
        "Les rivières, les rives à frondes et les bassins sous les racines ont leurs propres poissons ; les bêtes laissent des présents : pollen, membrane, plaquettes, écailles, paillettes, mousse douce. "
        "Quatre écailles greffées sur un plastron de sélénite donnent le Plastron d’Envol de jade. (JEI : la touche U explique chaque chose du Val.)",
        "Living in the Vale: a hoe turns Selenian grass into Selenian farmland, where everything grows; the Vale's grass hides Ilun barley seeds (and, more rarely, a pearly turnip, a trellis bean or a lantern melon seed). "
        "Barley makes Ilun bread and Vale fodder; the bean climbs a fence or a wall and is harvested with shears, the lantern melon grows next to its stem, the dried frond burns like kelp. "
        "The Valcorne follows whoever holds fodder; a fed stag and doe have a calf, and the herder's horn calls the herd. Antlers grind into fertiliser. "
        "The rivers, the frond banks and the pools under the roots have their own fish; the beasts leave gifts: pollen, membrane, plates, scales, spangles, soft moss. "
        "Four scales grafted onto a selenite chestplate make the Jade Flight Plate. (JEI: the U key explains every thing of the Vale.)"),
    "behemothmoon.dragon.scales_regrowing": ("Ses écailles n'ont pas encore repoussé.", "Its scales have not grown back yet."),
    "behemothmoon.food.when_eaten": ("Une fois mangé :", "When eaten:"),
    "behemothmoon.locate.dragon.not_here": ("Les Dragons de jade vivent sur Béhémoon, dans le Val sélénien.", "Jade Dragons live on Behemoon, in the Selenian Vale."),
}

# ---------------------------------------------------------------- the JEI pages (U on an item: what it is for; R: how to get it)
# One entry per item; a "|" starts a new paragraph.
JEI = {
    # ---- the soil
    "selenian_grass_block": (
        "Herbe des Séléniens. Comme l'herbe de l'Overworld : elle s'étend sur la terre sélénienne voisine à la lumière, et redevient terre sous un bloc qui la couvre.|"
        "Houe (rien au-dessus) : terre labourée sélénienne. Pelle : chemin sélénien. Poudre d'os ou poudre de ramure : herbe et fleurs du Val autour.",
        "The Seleniens' grass. Like the Overworld's: it spreads to the Selenian soil around it in the light, and turns back to soil under a block that covers it.|"
        "Hoe (nothing above): Selenian farmland. Shovel: Selenian path. Bone meal or antler powder: grass and flowers of the Vale around it."),
    "selenian_soil": (
        "Terre des Séléniens. Houe : terre labourée sélénienne. Pelle : chemin sélénien. L'herbe sélénienne voisine s'y étend à la lumière.",
        "The Seleniens' soil. Hoe: Selenian farmland. Shovel: Selenian path. Selenian grass next to it spreads onto it in the light."),
    "selenian_grass": (
        "Herbe sélénienne (la plante). Cassée sans cisaille : parfois des graines du Val (orge d'Ilun 1 fois sur 8 ; navet nacré, fève de treille et graines de melon-lanterne 1 fois sur 50 chacune). À la cisaille : la plante elle-même.|"
        "Poudre d'os ou poudre de ramure : elle devient de l'herbe sélénienne haute.",
        "Selenian grass (the plant). Broken without shears: sometimes a seed of the Vale (Ilun barley 1 in 8; pearly turnip, trellis bean and lantern melon seeds 1 in 50 each). With shears: the plant itself.|"
        "Bone meal or antler powder: it grows into tall Selenian grass."),
    "selenian_farmland": (
        "Faite à la houe sur l'herbe, la terre ou le chemin sélénien (rien au-dessus). C'est la terre labourée de Béhémoon : toutes les cultures y poussent, celles du Val comme celles de l'Overworld.|"
        "Humide (plus sombre) avec de l'eau à 4 blocs ou sous la pluie : les cultures poussent deux fois plus vite. Sèche et sans culture, elle redevient terre ; sauter dessus la piétine.",
        "Made with a hoe on Selenian grass, soil or path (nothing above). It is Behemoon's farmland: every crop grows on it, the Vale's and the Overworld's.|"
        "Wet (darker) with water within 4 blocks or in the rain: crops grow twice as fast. Dry with nothing planted, it turns back to soil; jumping on it tramples it."),
    "selenian_path": (
        "Fait à la pelle sur l'herbe ou la terre sélénienne : un chemin, comme celui de l'Overworld. Une houe en fait une terre labourée.",
        "Made with a shovel on Selenian grass or soil: a path, like the Overworld's. A hoe turns it into farmland."),
    # ---- the crops
    "graines_orge_ilun": (
        "Où : en cassant l'herbe sélénienne du Val (1 fois sur 8). Aussi en récoltant l'orge mûre.|"
        "Plantation : sur une terre labourée (houe sur l'herbe ou la terre sélénienne), à la lumière. 8 stades ; deux fois plus vite sur une terre humide (eau à 4 blocs). La poudre de ramure ou la poudre d'os fait gagner des stades.|"
        "Mûre (épis dorés) : 1 à 2 orges d'Ilun et des graines.",
        "Where: by breaking the Selenian grass of the Vale (1 in 8). Also from the ripe barley.|"
        "Planting: on farmland (a hoe on Selenian grass or soil), in the light. 8 stages; twice as fast on wet farmland (water within 4 blocks). Antler powder or bone meal skips stages.|"
        "Ripe (golden ears): 1 to 2 Ilun barley and seeds."),
    "orge_ilun": (
        "Récoltée sur l'orge d'Ilun mûre.|3 orges en ligne : pain d'Ilun. 2 orges : fourrage du Val, la nourriture des Valcornes. Va au composteur.",
        "Harvested from ripe Ilun barley.|3 barley in a row: Ilun bread. 2 barley: Vale fodder, the Valcornes' food. Goes in the composter."),
    "pain_ilun": ("Le pain du Val : 3 orges d'Ilun en ligne. Plus nourrissant que le pain (7), et il donne Hâte I pendant 45 s.",
                  "The Vale's bread: 3 Ilun barley in a row. More filling than bread (7), and it gives Haste I for 45 s."),
    "fourrage_val": (
        "2 orges d'Ilun. La nourriture des Valcornes, comme le blé pour les vaches.|"
        "Tenu en main : les Valcornes à 10 blocs vous suivent et ne fuient plus. Donné à un adulte : il tombe amoureux pendant 30 s (cœurs). Un mâle et une femelle amoureux à moins de 8 blocs se rejoignent, et la femelle donne naissance à un petit (avec un peu d'expérience). Ensuite, 5 minutes de repos.|"
        "Donné à un petit : il grandit plus vite (il devient adulte en 20 minutes). La femelle a une ramure courte et une robe plus claire ; son nom l'indique (Valcorne femelle).",
        "2 Ilun barley. The Valcornes' food, as wheat is for cows.|"
        "Held in a hand: the Valcornes within 10 blocks follow you and stop fleeing. Given to an adult: it falls in love for 30 s (hearts). A male and a female in love within 8 blocks come together and the female gives birth to a calf (with a little experience). Then 5 minutes of rest.|"
        "Given to a calf: it grows faster (adult in 20 minutes). The doe has short antlers and a paler coat; its name says it (Valcorne Doe)."),
    "navet_nacre": (
        "Graine et légume à la fois. Où : en cassant l'herbe du Val (rare, 1 fois sur 50), ou en récoltant des navets.|"
        "Plantation : sur une terre labourée, à la lumière ; 4 stades. Se mange cru, se rôtit (four, fumoir, feu de camp), entre dans le ragoût de treille.",
        "Seed and vegetable at once. Where: by breaking the Vale's grass (rare, 1 in 50), or harvesting turnips.|"
        "Planting: on farmland, in the light; 4 stages. Eaten raw, roasted (furnace, smoker, campfire), part of the trellis stew."),
    "navet_nacre_roti": ("Navet nacré rôti au four, au fumoir ou sur un feu de camp. Nourrit 7 et donne Absorption I (2 cœurs de plus) pendant 60 s.",
                         "Pearly turnip roasted in a furnace, a smoker or on a campfire. Fills 7 and gives Absorption I (2 extra hearts) for 60 s."),
    "feve_treille": (
        "Où : en cassant l'herbe du Val (rare, 1 fois sur 50), ou d'une gousse (2 fèves).|"
        "Plantation : sur une terre labourée, CONTRE un support : une barrière ou un muret posé juste à côté de la plante (sur l'un de ses 4 côtés), avec de l'air au-dessus. Elle grimpe sur 2 blocs le long du support. Sans support, elle reste petite.|"
        "Mûre : clic droit avec une cisaille sur la plante : 1 à 2 gousses, et elle repousse. Se cuisine dans le ragoût de treille.",
        "Where: by breaking the Vale's grass (rare, 1 in 50), or from a pod (2 beans).|"
        "Planting: on farmland, AGAINST a support: a fence or a wall standing right next to the plant (on one of its 4 sides), with air above. It climbs 2 blocks up the support. Without a support it stays small.|"
        "Ripe: right-click the plant with shears: 1 to 2 pods, and it grows again. Cooked in the trellis stew."),
    "gousse_treille": ("Récoltée à la cisaille sur une fève de treille mûre. Donne 2 fèves (à replanter ou à cuisiner).",
                       "Harvested with shears from a ripe trellis bean. Gives 2 beans (to plant again or to cook)."),
    "ragout_treille": ("Bol + fève de treille + navet nacré. Le bol est rendu. Le repas le plus copieux du Val (11) : Régénération I 10 s et Résistance I 30 s.",
                       "Bowl + trellis bean + pearly turnip. The bowl comes back. The Vale's heartiest meal (11): Regeneration I 10 s and Resistance I 30 s."),
    "graines_melon_lanterne": (
        "Où : en cassant l'herbe du Val (rare, 1 fois sur 50), ou d'une tranche de melon-lanterne (2 graines).|"
        "Plantation : sur une terre labourée. La tige grandit, puis un melon-lanterne pousse sur un bloc libre à côté d'elle (terre, herbe ou terre labourée en dessous). Comme le melon de l'Overworld, la tige reste et en refait.",
        "Where: by breaking the Vale's grass (rare, 1 in 50), or from a lantern melon slice (2 seeds).|"
        "Planting: on farmland. The stem grows, then a lantern melon grows on a free block next to it (soil, grass or farmland under it). Like the Overworld's melon, the stem stays and grows more."),
    "melon_lanterne": ("Pousse à côté de sa tige. Il éclaire (lumière 4). Cassé : 3 à 5 tranches (Fortune en donne plus) ; au Toucher de soie, le bloc.",
                       "Grows next to its stem. It glows (light 4). Broken: 3 to 5 slices (more with Fortune); with Silk Touch, the block."),
    "tranche_melon_lanterne": ("Se mange (3) et donne Vision nocturne pendant 20 s : la lumière du melon. Une tranche donne aussi 2 graines de melon-lanterne.",
                               "Eaten (3), it gives Night Vision for 20 s: the melon's light. One slice also gives 2 lantern melon seeds."),
    "lumen_frond": (
        "Pousse dans l'eau du Val (rivières, lacs) et s'y replante. Elle éclaire de plus en plus en grandissant ; les Deux-Rames viennent la fouiller (perles).|"
        "À la cisaille sur une fronde haute : 1 fronde, et la plante repart et repousse.|"
        "Cuite (four, fumoir, feu de camp) : fronde séchée, comme le varech.",
        "Grows in the Vale's water (rivers, lakes) and is planted back there. It glows more as it grows; the Two-Oars come to search it (pearls).|"
        "Shears on a tall frond: 1 frond, and the plant starts again and regrows.|"
        "Cooked (furnace, smoker, campfire): a dried frond, like kelp."),
    "fronde_sechee": ("Fronde lumineuse cuite : un petit en-cas qui se mange vite (2) et donne Respiration aquatique 10 s. 9 frondes séchées : un bloc de frondes séchées (combustible).",
                      "A cooked lumen frond: a small snack eaten quickly (2), it gives Water Breathing for 10 s. 9 dried fronds: a dried frond block (fuel)."),
    "bloc_frondes_sechees": ("Combustible : un bloc cuit 20 objets dans un four, comme le bloc de varech séché. Il luit faiblement. Se défait en 9 frondes séchées ; va au composteur.",
                             "Fuel: one block smelts 20 items, like a dried kelp block. It glows faintly. Breaks down into 9 dried fronds; goes in the composter."),
    # ---- the Valcorne
    "viande_valcorne_crue": ("Sur un Valcorne adulte (2 à 4, plus avec Butin). Cuite si l'animal brûlait. Se cuit au four, au fumoir ou sur un feu de camp.",
                             "From an adult Valcorne (2 to 4, more with Looting). Cooked if the animal was burning. Cooked in a furnace, smoker or on a campfire."),
    "viande_valcorne_cuite": ("Viande de Valcorne cuite : plus nourrissante qu'un steak (9), et elle donne Force I pendant 30 s.", "Cooked Valcorne meat: more filling than a steak (9), and it gives Strength I for 30 s."),
    "peau_valcorne": (
        "Sur un Valcorne adulte (1 à 2).|Seule : un cuir. Avec une ramure et une ficelle : le cor du pâtre.",
        "From an adult Valcorne (1 to 2).|Alone: one leather. With an antler and a string: the herder's horn."),
    "ramure_valcorne": (
        "Sur un Valcorne mâle (la grande ramure).|Seule : 3 poudres de ramure (engrais, comme la poudre d'os). Avec une peau et une ficelle : le cor du pâtre.",
        "From a Valcorne stag (the great antlers).|Alone: 3 antler powder (fertiliser, like bone meal). With a hide and a string: the herder's horn."),
    "poudre_ramure": ("Engrais, comme la poudre d'os : fait pousser les cultures (du Val et de l'Overworld), les pousses d'arbres, l'herbe et les fleurs du Val.",
                      "Fertiliser, like bone meal: grows crops (the Vale's and the Overworld's), saplings, the Vale's grass and flowers."),
    "cor_patre": (
        "Ramure + peau de Valcorne + ficelle.|Sonné (clic droit maintenu) : tous les Valcornes à 48 blocs l'entendent et viennent vers vous pendant 30 s, sans fuir. Pratique pour ramener un troupeau à l'enclos. 7 s entre deux appels.",
        "Antler + Valcorne hide + string.|Blown (hold right-click): every Valcorne within 48 blocks hears it and comes to you for 30 s, without fleeing. Handy to bring a herd to its pen. 7 s between two calls."),
    "criniere_valcorne": ("Laissée par un Valcorne adulte au calme quand il mue (environ toutes les 30 minutes) : un élevage vivant en donne. 4 brins : étoffe vert mousse.",
                          "Dropped by a calm adult Valcorne when it moults (about every 30 minutes): a living herd gives some. 4 strands: moss-green cloth."),
    "etoffe_vert_mousse": ("4 brins de crinière de Valcorne. Se change en laine verte (lits, tapis, bannières).",
                           "4 Valcorne mane strands. Turns into green wool (beds, carpets, banners)."),
    # ---- fishing
    "poisson_jade_cru": ("Pêché dans les eaux du Val (en rivière surtout). Se cuit au four, au fumoir ou sur un feu de camp. Cuit : nourrit 6 et donne Grâce du dauphin 20 s.", "Fished in the Vale's waters (mostly rivers). Cooked in a furnace, smoker or on a campfire. Cooked: fills 6 and gives Dolphin's Grace for 20 s."),
    "deux_rames_cru": ("Pêché dans les eaux du Val (près des frondes surtout). Se cuit. Cuit : nourrit 5 et donne Respiration aquatique 30 s.", "Fished in the Vale's waters (mostly near the fronds). Cooked. Cooked: fills 5 and gives Water Breathing for 30 s."),
    "goujon_fronde_cru": ("Pêché dans les eaux du Val, entre les frondes lumineuses. Se cuit. Cuit : nourrit 4 et donne Vitesse I 20 s.", "Fished in the Vale's waters, among the lumen fronds. Cooked. Cooked: fills 4 and gives Speed I for 20 s."),
    "truite_ilun_cru": ("Pêchée dans les rivières du Val. Se cuit. Cuite : nourrit 7 et donne Saut amélioré I 30 s.", "Fished in the Vale's rivers. Cooked. Cooked: fills 7 and gives Jump Boost I for 30 s."),
    "anguille_racines_cru": ("Pêchée dans les eaux du Val, sous les racines des jades. Se cuit. Cuite : nourrit 7 et donne Régénération I 6 s.", "Fished in the Vale's waters, under the jades' roots. Cooked. Cooked: fills 7 and gives Regeneration I for 6 s."),
    # ---- the wildlife's goods
    "pollen_jade": ("Laissé par les Plieurs de cime perchés sur les feuilles en fleurs d'un jade. Sur les feuilles d'un jade que vous avez planté : une branche fleurit.",
                    "Dropped by Treetop Folders perched on a jade's flowering leaves. On the leaves of a jade you planted: a branch flowers."),
    "membrane_mue_plieur": ("Mue des Plieurs de cime (rare). Clic droit : chute lente pendant 4 s ; 15 s entre deux usages.",
                            "A Treetop Folder's moult (rare). Right-click: slow falling for 4 s; 15 s between two uses."),
    "plaquette_resonance": ("Tombée quand un Sonde-roche sonde la roche (rochers, plages du Val). Sert à la clochette de jade et à la balise d'écho.",
                            "Dropped when a Rock Sounder sounds the rock (rocks and beaches of the Vale). Used for the jade bell and the echo beacon."),
    "clochette_jade": ("Plaquette de résonance + lingot de cuivre + bâton. Sonnée : les 3 balises d'écho les plus proches (24 blocs) répondent en s'allumant ; les Sonde-roches se tournent vers vous.",
                       "Resonance plate + copper ingot + stick. Rung: the 3 nearest echo beacons (24 blocks) answer and light up; the Rock Sounders turn toward you."),
    "balise_echo": ("Plaquette de résonance + 2 pierres lunaires. Posée, elle répond à la clochette de jade : elle s'allume et sonne. Pour baliser un chemin ou retrouver un endroit.",
                    "Resonance plate + 2 lunar stones. Placed, it answers the jade bell: it lights up and rings. To mark a way or find a place again."),
    "ecaille_draconique": (
        "Deux façons seulement. 1) Clic droit sur un Dragon de jade avec une hache de Béhémoon (argent lunaire, sélénite, sanguinite ou héliorite) : 1 à 2 écailles, 8 de durabilité de la hache ; elles repoussent en 10 minutes, et le dragon, réveillé ou non, se retourne contre vous. 2) En tuant le dragon : 3 à 5 écailles (plus avec Butin).|"
        "4 écailles + plastron de sélénite : plastron d'Envol de jade. Garniture « jade draconique » à la table de forge. Répare le plastron d'Envol.",
        "Two ways only. 1) Right-click a Jade Dragon with an axe of Behemoon (lunar silver, selenite, sanguinite or heliorite): 1 to 2 scales, 8 durability off the axe; they grow back in 10 minutes, and the dragon, awake or asleep, turns on you. 2) By killing the dragon: 3 to 5 scales (more with Looting).|"
        "4 scales + a selenite chestplate: the Jade Flight Plate. 'Draconic jade' trim at the smithing table. Repairs the Flight Plate."),
    "plastron_envol_jade": (
        "À l'établi : plastron de sélénite au centre, 4 écailles draconiques aux coins (il garde ses enchantements).|"
        "Porté, il vole comme des élytres, deux fois plus vite. 1 de durabilité par seconde de vol ; se répare avec des écailles draconiques.",
        "Crafting table: a selenite chestplate in the middle, 4 draconic scales in the corners (it keeps its enchantments).|"
        "Worn, it flies like elytra, twice as fast. 1 durability per second of flight; repaired with draconic scales."),
    "moon_pearls": ("Laissées par les Deux-Rames qui fouillent les frondes lumineuses mûres.", "Dropped by the Two-Oars searching ripe lumen fronds."),
    # ---- the caves
    "paillette_voute": (
        "Laissée par un Papillon des voûtes après avoir butiné une liane fleurie, dans les grottes du Val (au plus une fois toutes les 10 minutes par papillon). Elle tombe sur la tablette sous la liane.|"
        "Un pigment : sur un panneau, elle fait briller le texte (comme l'encre luisante). Seule : un colorant cyan.",
        "Dropped by a Vault Moth after sipping at a flowering vine, in the Vale's caves (at most once every 10 minutes per moth). It falls on the ledge under the vine.|"
        "A pigment: on a sign, it makes the text glow (like glow ink). Alone: cyan dye."),
    "mousse_douce": (
        "Laissée par un Mousselet des corniches qui se frotte le flanc contre un rocher, dans les grottes du Val (au plus une fois toutes les 15 minutes par mousselet).|"
        "4 mousses douces : un bloc de mousse douce. Va au composteur.",
        "Dropped by a Ledge Mossling rubbing its flank against a rock, in the Vale's caves (at most once every 15 minutes per mossling).|"
        "4 soft moss: a soft moss block. Goes in the composter."),
    "bloc_mousse_douce": ("4 mousses douces. Doux comme la laine : il étouffe les pas et les sons (le sculk ne les entend pas), amortit les chutes (80 % de dégâts en moins), brûle. 2 blocs : 3 tapis.",
                          "4 soft moss. Soft as wool: it muffles steps and sounds (the sculk does not hear them), softens falls (80 % less damage), burns. 2 blocks: 3 carpets."),
    "tapis_mousse_douce": ("2 blocs de mousse douce : 3 tapis. Doux, il étouffe les pas comme un tapis de laine.", "2 soft moss blocks: 3 carpets. Soft, it muffles steps like a wool carpet."),
    # ---- v2.21.1: the axes that take a dragon's scales
    "lunar_silver_axe": ("Hache de Béhémoon : en clic droit sur un Dragon de jade, elle prélève 1 à 2 écailles draconiques (8 de durabilité ; elles repoussent en 10 minutes, et le dragon se met en colère).",
                "An axe of Behemoon: right-clicked on a Jade Dragon, it takes 1 to 2 draconic scales (8 durability; they grow back in 10 minutes, and the dragon gets angry)."),
    "selenite_axe": ("Hache de Béhémoon : en clic droit sur un Dragon de jade, elle prélève 1 à 2 écailles draconiques (8 de durabilité ; elles repoussent en 10 minutes, et le dragon se met en colère).",
                "An axe of Behemoon: right-clicked on a Jade Dragon, it takes 1 to 2 draconic scales (8 durability; they grow back in 10 minutes, and the dragon gets angry)."),
    "sanguinite_axe": ("Hache de Béhémoon : en clic droit sur un Dragon de jade, elle prélève 1 à 2 écailles draconiques (8 de durabilité ; elles repoussent en 10 minutes, et le dragon se met en colère).",
                "An axe of Behemoon: right-clicked on a Jade Dragon, it takes 1 to 2 draconic scales (8 durability; they grow back in 10 minutes, and the dragon gets angry)."),
    "heliorite_axe": ("Hache de Béhémoon : en clic droit sur un Dragon de jade, elle prélève 1 à 2 écailles draconiques (8 de durabilité ; elles repoussent en 10 minutes, et le dragon se met en colère).",
                "An axe of Behemoon: right-clicked on a Jade Dragon, it takes 1 to 2 draconic scales (8 durability; they grow back in 10 minutes, and the dragon gets angry)."),
    # ---- the creatures (their spawn eggs)
    "valcorne_spawn_egg": (
        "Valcorne : un cervidé paisible des prairies du Val, en troupeaux. Le mâle porte la grande ramure ; la femelle une ramure courte et une robe plus claire ; le petit suit sa mère. Les noms (et Jade) disent lequel est lequel.|"
        "Il fuit qui court ou s'approche trop, sauf si vous tenez du fourrage du Val : il vous suit alors. Un mâle défend un petit attaqué.|"
        "Élevage : fourrage du Val à un mâle et à une femelle, ils s'accouplent et la femelle a un petit. Cet œuf utilisé sur un adulte donne un petit.|"
        "Butin : viande, peau ; ramure (mâle). Mue : brins de crinière. Expérience : 1 à 3.",
        "Valcorne: a peaceful deer of the Vale's meadows, in herds. The stag has the great antlers; the doe short antlers and a paler coat; the calf follows its mother. The names (and Jade) say which is which.|"
        "It flees whoever runs or comes too close, unless you hold Vale fodder: then it follows you. A stag defends an attacked calf.|"
        "Breeding: Vale fodder to a stag and a doe, they mate and the doe has a calf. This egg used on an adult gives a calf.|"
        "Loot: meat, hide; antlers (stag). Moult: mane strands. Experience: 1 to 3."),
    "lynx_du_val_spawn_egg": (
        "Lynx du Val : un félin solitaire et dangereux (60 PV avant le bonus de niveau). Le Val est paisible : il ne vous attaque que si vous le frappez, ou si vous restez près de lui (10 secondes à moins de 8 blocs, ou 4 secondes à moins de 4) ; il feule d'abord. Il ne lâche prise que sous un quart de sa vie. Il chasse les Plieurs et les Picore-lunes et fuit le Dragon de jade. Expérience : 6 à 10.",
        "Vale Lynx: a solitary, dangerous cat (60 health before the level bonus). The Vale is peaceful: it only attacks you if you hit it, or if you stay by it (10 seconds within 8 blocks, or 4 seconds within 4); it hisses first. It only lets go under a quarter of its health. It hunts Treetop Folders and Moonpeckers and flees the Jade Dragon. Experience: 6 to 10."),
    "dragon_de_jade_spawn_egg": (
        "Dragon de jade : un par territoire (320 blocs), dans une tanière creusée sous un grand jade, sur un sol plat et sec du Val. La commande /behemothmoon locate dragon donne les tanières les plus proches.|"
        "Le plus redoutable du Val, mais le Val est paisible : il ne vous attaque que si vous le frappez, ou si vous restez près de lui (12 secondes à moins de 12 blocs, ou 5 secondes à moins de 6) ; il se réveille et avertit d'abord. 500 PV avant le bonus de niveau, une armure épaisse, presque pas de recul. Dérangé, il sort de sa tanière en volant par son tunnel, mord, souffle le jade, lève une vague de cristal et poursuit jusqu'à 40 blocs de sa tanière. Il dort la nuit et vole parfois autour de son territoire.|"
        "Écailles draconiques : une hache de Béhémoon en clic droit sur lui (il se met en colère), ou sa mort (3 à 5). Expérience : 80 à 100.",
        "Jade Dragon: one per territory (320 blocks), in a den dug under a great jade, on level, dry ground of the Vale. The command /behemothmoon locate dragon gives the nearest dens.|"
        "The most dangerous beast of the Vale, but the Vale is peaceful: it only attacks you if you hit it, or if you stay by it (12 seconds within 12 blocks, or 5 seconds within 6); it wakes up and warns first. 500 health before the level bonus, thick armour, hardly any knockback. Disturbed, it flies out of its den through its tunnel, bites, breathes jade, raises a crystal wave and chases up to 40 blocks from its den. It sleeps at night and sometimes flies around its territory.|"
        "Draconic scales: an axe of Behemoon right-clicked on it (it gets angry), or its death (3 to 5). Experience: 80 to 100."),
    "plieur_de_cime_spawn_egg": (
        "Plieur de cime : un petit planeur des arbres du Val, le jour. Il vit sur les couronnes des petits jades, plane d'un arbre à l'autre ; s'il tombe court, il marche jusqu'au tronc le plus proche et y remonte.|"
        "Perché sur des feuilles en fleurs, il laisse du pollen de jade ; parfois sa mue (membrane). Expérience : 1 à 3.",
        "Treetop Folder: a small glider of the Vale's trees, by day. It lives on the crowns of the small jades and glides from tree to tree; if it falls short, it walks to the nearest trunk and climbs back up.|"
        "Perched on flowering leaves, it leaves jade pollen; sometimes its moult (membrane). Experience: 1 to 3."),
    "oriflamme_du_val_spawn_egg": (
        "Oriflamme du Val : une voile vivante qui flotte en groupe, de 6 à 15 blocs au-dessus des prairies dégagées. Dérangée, elle s'élève ; parfois elle sème ses graines. Expérience : 1 à 3.",
        "Vale Oriflamme: a living sail floating in groups 6 to 15 blocks above the open meadows. Disturbed, it rises; sometimes it sows its seeds. Experience: 1 to 3."),
    "deux_rames_spawn_egg": (
        "Deux-Rames : un poisson des berges peu profondes du Val, en bancs. Il fouille les frondes lumineuses mûres et y laisse des perles de lune. Se pêche. Expérience : 1 à 3.",
        "Two-Oars: a fish of the Vale's shallow banks, in schools. It searches ripe lumen fronds and leaves moon pearls there. Can be fished. Experience: 1 to 3."),
    "sonde_roche_spawn_egg": (
        "Sonde-roche : il vit sur les rochers qui affleurent et, plus rarement, sur les plages du Val. Il sonde la pierre de la joue et laisse alors des plaquettes de résonance. Il se replie si on court vers lui. Il se tourne vers la clochette de jade. Expérience : 1 à 3.",
        "Rock Sounder: it lives on the rocks sticking out of the Vale and, more rarely, on its beaches. It sounds the stone with its cheek and then leaves resonance plates. It curls up if you run at it. It turns toward the jade bell. Experience: 1 to 3."),
    "echassier_ilun_spawn_egg": (
        "Échassier d'Ilun : un grand oiseau des gués, à l'aube et au crépuscule. Il picore dans l'eau, se lisse les plumes, dort sur une patte la nuit ; dérangé, il s'envole au ras de l'eau. Expérience : 1 à 3.",
        "Ilun Wader: a tall bird of the fords, at dawn and dusk. It pecks in the water, preens, sleeps on one leg at night; disturbed, it flies off low over the water. Experience: 1 to 3."),
    "poisson_de_jade_spawn_egg": ("Poisson de jade : en bancs dans les rivières du Val. Se pêche. Expérience : 1 à 3.", "Jade Fish: in schools in the Vale's rivers. Can be fished. Experience: 1 to 3."),
    "papillon_des_voutes_spawn_egg": (
        "Papillon des voûtes : dans les grottes du Val, en petits groupes sur les lianes de jade suspendues. Accroché tête en haut à une liane, il butine les lianes fleuries (bout lumineux) et laisse parfois une paillette de voûte sur la tablette en dessous ; puis il vole vers une autre liane libre.|"
        "Il s'envole si l'on court près de lui ou si on le frappe. Expérience : 1 à 3.",
        "Vault Moth: in the Vale's caves, in small groups on the hanging jade vines. Clinging head up to a vine, it sips at the flowering vines (glowing tip) and sometimes leaves a vault spangle on the ledge below; then it flies to another free vine.|"
        "It flies off if you run near it or hit it. Experience: 1 to 3."),
    "mousselet_des_corniches_spawn_egg": (
        "Mousselet des corniches : un petit brouteur des terrasses moussues des grottes du Val, en retrait du vide. Il broute les fougères sans les casser, se frotte au rocher (il laisse alors de la mousse douce) et fait la sieste.|"
        "Dérangé, il se réveille et court se cacher dans un renfoncement. Expérience : 1 à 3.",
        "Ledge Mossling: a small grazer of the mossy terraces of the Vale's caves, away from the drops. It grazes the ferns without breaking them, rubs against the rock (leaving soft moss) and naps.|"
        "Disturbed, it wakes up and runs to hide in a recess. Experience: 1 to 3."),
    # ---- v2.22.0 - the Mers de Regolithe
    "picore_lune_spawn_egg": (
        "Picore-lune : un petit oiseau des arbres du Croissant, sur les îles. Il saute de branche en branche, vole d'un arbre à l'autre (surtout à l'aube et au crépuscule), descend picorer au sol puis remonte se percher.|"
        "Si l'on court vers lui, s'approche à moins de 3 blocs debout ou le frappe, il s'alarme et s'envole vers un arbre plus loin. Accroupi, on peut l'observer de près. Expérience : 1 à 2.",
        "Moonpecker: a small bird of the crescent trees on the islands. It hops along the branches, flies from tree to tree (mostly at dawn and dusk), comes down to peck on the ground, then goes back up to a perch.|"
        "If you run at it, come within 3 blocks standing up or hit it, it raises the alarm and flies to a tree farther away. Crouching, you can watch it up close. Experience: 1 to 2."),
    "sautefaille_du_croissant_spawn_egg": (
        "Sautefaille du Croissant : un petit brouteur des terrasses rocheuses des îles, en troupeaux de 3 à 5. Il broute les violettes lunaires et les touffes, se couche la nuit sur un replat ; il franchit les failles d'un bond.|"
        "Prudent : il s'alarme et fuit qui court ou s'approche trop (accroupi, on peut l'approcher), et fuit le Loup des îles, son prédateur. Expérience : 1 à 3.",
        "Crescent Rift Leaper: a small grazer of the islands' rocky terraces, in herds of 3 to 5. It grazes the moon violets and tufts, lies down at night on a ledge, and leaps over the cracks.|"
        "Wary: it raises the alarm and flees whoever runs or comes too close (crouching, you can get near), and flees the Isle Wolf, its predator. Experience: 1 to 3."),
    "loup_des_iles_spawn_egg": (
        "Loup des îles : un loup en meute de 2 ou 3 sur la terre ferme des îles (50 PV avant le bonus de niveau). Il chasse les Sautefailles et les Retourne-galets d'un bond.|"
        "Approchez-le accroupi : debout à moins de 5 blocs, il gronde ; si vous insistez à moins de 3 blocs, il mord, et toute la meute avec lui. Frapper un loup lance toute la meute sur vous, en courant. La meute chasse ensemble : elle court après une proie, bondit puis mord jusqu'à la faire tomber, puis se repose quelques minutes. Expérience : 5 à 8.",
        "Isle Wolf: a wolf in packs of 2 or 3 on the islands' firm ground (50 health before the level bonus). It hunts Rift Leapers and Pebble Flippers with a leap.|"
        "Approach it crouching: standing within 5 blocks, it growls; if you keep coming within 3 blocks, it bites, and the whole pack with it. Hitting a wolf sets the whole pack running at you. The pack hunts together: it runs after a prey, leaps, then bites until it falls, then rests for a few minutes. Experience: 5 to 8."),
    "fendecume_spawn_egg": (
        "Fendécume : un prédateur amphibie des mares rocheuses, au bord des îles (70 PV avant le bonus de niveau). Il garde son refuge : il patrouille autour, marche sur la roche et nage dans la mare. Il chasse les Retourne-galets.|"
        "À moins de 4 blocs, il ouvre ses ouïes lumineuses et avertit ; si vous restez, il attaque : morsure de près, puissant coup de queue qui repousse. Il vous poursuit jusqu'à 14 blocs de son refuge, puis y retourne. Expérience : 8 à 12.",
        "Foamsplitter: an amphibious predator of the rock pools at the islands' edge (70 health before the level bonus). It guards its refuge: it patrols around it, walks on the rock and swims in the pool. It hunts Pebble Flippers.|"
        "Within 4 blocks, it flares its glowing gills and warns; if you stay, it attacks: a bite up close, a strong tail sweep that knocks you back. It chases you up to 14 blocks from its refuge, then goes back. Experience: 8 to 12."),
    "kraken_des_profondeurs_spawn_egg": (
        "Kraken des profondeurs : rare et seul, dans l'eau profonde (12 blocs ou plus) des Mers de Régolithe. Le plus dangereux de la mer : 300 PV avant le bonus de niveau, une armure épaisse.|"
        "Il chasse tout joueur dans l'eau à moins de 24 blocs, et sinon se nourrit de Voiliers, de Fusants et de Méduses. Ses zones nacrées s'allument, puis il lance un bras : s'il vous attrape, il vous tire contre lui et vous serre chaque seconde. Frappez-le pour vous libérer. En barque, on ne craint rien. Expérience : 40 à 60.",
        "Deep Kraken: rare and alone, in the deep water (12 blocks or more) of the Regolith Seas. The most dangerous beast of the sea: 300 health before the level bonus, thick armour.|"
        "It hunts any player in the water within 24 blocks, and otherwise feeds on Sailrays, Darters and Jellies. Its pearly patches light up, then it lashes an arm: if it catches you, it pulls you against it and squeezes every second. Strike it to break free. In a boat, you are safe. Experience: 40 to 60."),
    "meduse_lanterne_spawn_egg": (
        "Méduse-lanterne : une méduse paisible qui dérive en petits bancs. De temps en temps, elle remonte sous la surface, garde de l'air sous sa cloche et le relâche en bulle.|"
        "Plongeur : passez dans la bulle, elle vous rend un peu d'air (une fois toutes les 10 secondes). Expérience : 1 à 2.",
        "Lantern Jelly: a peaceful jellyfish drifting in small schools. Now and then it rises under the surface, keeps air under its bell and lets it go as a bubble.|"
        "Diver: swim through the bubble, it gives you back some air (once every 10 seconds). Experience: 1 to 2."),
    "voilier_des_brisants_spawn_egg": (
        "Voilier des brisants : une raie paisible des récifs côtiers, par 2 ou 3. Le jour, elle nage près du fond ; au crépuscule, sa voile remonte à fleur d'eau et elle gagne l'abri d'une île par les chenaux, jusqu'au matin. On peut la suivre en barque.|"
        "Le jour, elle chasse les Fusants d'une course rapide ; elle fuit le Pèlerin et le Kraken, qui la chassent. Touchée, elle plonge et s'éloigne. Expérience : 1 à 3.",
        "Breaker Sailray: a peaceful ray of the coastal reefs, in twos or threes. By day it swims near the bottom; at dusk its sail rises to the surface and it reaches the shelter of an island through the channels, until morning. You can follow it by boat.|"
        "By day it hunts the Darters with a quick dash; it flees the Pilgrim and the Kraken, which hunt it. Hit, it dives and swims away. Experience: 1 to 3."),
    "retourne_galet_spawn_egg": (
        "Retourne-galet : un petit crustacé des grèves de régolithe, au bord de l'eau. Il marche de côté, s'arrête et soulève un galet pour manger dessous.|"
        "Un coup, quelqu'un qui court vers lui ou un loup tout près : il se replie sous sa carapace puis s'éloigne. Accroupi, on peut le regarder de près. Proie du Loup des îles et du Fendécume. Expérience : 1 à 2.",
        "Pebble Flipper: a small crustacean of the regolith shores, at the water's edge. It walks sideways, stops and lifts a pebble to eat what is under it.|"
        "A blow, someone running at it or a wolf close by: it tucks in under its shell, then moves away. Crouching, you can watch it up close. Prey of the Isle Wolf and the Foamsplitter. Experience: 1 to 2."),
    "fusant_amethyste_spawn_egg": (
        "Fusant d'améthyste : un poisson du large, en bancs de 8 à 12 entre les îles. Proie du Voilier, du Pèlerin et du Kraken : le banc se disperse quand l'un d'eux charge. Le banc vire ensemble, chasse parfois à la surface (remous visibles de la barque) et suit un moment le sillage d'un Pèlerin qui vient de souffler. La nuit, il se rassemble sous les essaims lumineux de Méduses-lanternes. Expérience : 1 à 2.",
        "Amethyst Darter: an open-sea fish, in schools of 8 to 12 between the islands. Prey of the Sailray, the Pilgrim and the Kraken: the school scatters when one of them charges. The school turns together, sometimes hunts at the surface (ripples you can see from a boat) and follows for a while the wake of a Pilgrim that has just blown. At night it gathers under the glowing swarms of Lantern Jellies. Experience: 1 to 2."),
    "pelerin_du_croissant_spawn_egg": (
        "Pèlerin du Croissant : un grand animal marin paisible, rare et solitaire au large. Il croise lentement en profondeur, remonte, montre ses crêtes, souffle (un panache visible de loin), file en surface puis replonge. Il s'écarte d'une barque qui arrive devant lui.|"
        "Il se nourrit de Méduses-lanternes et, parfois, de Voiliers : il les poursuit en larges virages et les avale. Suivre son souffle mène souvent à un banc de Fusants dans son sillage. La nuit, il remonte vers les essaims lumineux de Méduses et s'en nourrit plus souvent. Expérience : 10 à 15.",
        "Crescent Pilgrim: a great, peaceful sea animal, rare and alone in the open sea. It cruises slowly at depth, rises, shows its crests, blows (a plume seen from afar), swims at the surface, then dives again. It turns away from a boat coming at it.|"
        "It feeds on Lantern Jellies and, sometimes, Sailrays: it chases them in wide turns and swallows them. Following its blow often leads to a school of Darters in its wake. At night it rises to the glowing swarms of Jellies and feeds on them more often. Experience: 10 to 15."),
    "rosace_des_tombants_spawn_egg": (
        "Rosace des tombants : fixée aux falaises sous-marines, sous les récifs. Ouverte, elle filtre l'eau et ses pointes lilas s'illuminent par vagues : elle signale le relief avant la descente.|"
        "Un plongeur qui bouge à moins de 4 blocs, qui la touche, ou un coup : elle s'éteint et se referme ; elle se rouvre après 5 secondes de calme. Restez immobile à côté d'elle pour la voir s'ouvrir et s'illuminer. Expérience : 1 à 2.",
        "Cliff Rosette: fixed to the underwater cliffs below the reefs. Open, it filters the water and its lilac tips light up in waves: it shows the relief before you dive.|"
        "A diver moving within 4 blocks, touching it, or a blow: it goes dark and closes; it opens again after 5 calm seconds. Keep still beside it to watch it open and light up. Experience: 1 to 2."),
}


# ======================================================================== v2.23.0 - the Croissant's terraces
NAMES.update({
    "item.behemothmoon.graines_seigle_embruns": ("Graines de seigle des embruns", "Spray Rye Seeds"),
    "item.behemothmoon.seigle_embruns": ("Seigle des embruns", "Spray Rye"),
    "item.behemothmoon.pain_des_embruns": ("Pain des embruns", "Spray Bread"),
    "item.behemothmoon.fourrage_des_iles": ("Fourrage des îles", "Isle Fodder"),
    "item.behemothmoon.bouture_prunellier": ("Bouture de prunellier", "Blackthorn Cutting"),
    "item.behemothmoon.prunelle_du_croissant": ("Prunelle du Croissant", "Crescent Sloe"),
    "item.behemothmoon.compote_de_prunelles": ("Compote de prunelles", "Sloe Compote"),
    "item.behemothmoon.bouture_varech_du_croissant": ("Bouture de varech du Croissant", "Crescent Kelp Cutting"),
    "item.behemothmoon.lamelle_varech_du_croissant": ("Lamelle de varech du Croissant", "Crescent Kelp Blade"),
    "item.behemothmoon.appat_des_chenaux": ("Appât des chenaux", "Channel Bait"),
    "item.behemothmoon.gobie_des_greves_cru": ("Gobie des grèves cru", "Raw Shore Goby"),
    "item.behemothmoon.gobie_des_greves_cuit": ("Gobie des grèves cuit", "Cooked Shore Goby"),
    "item.behemothmoon.hareng_de_brume_cru": ("Hareng de brume cru", "Raw Mist Herring"),
    "item.behemothmoon.hareng_de_brume_cuit": ("Hareng de brume cuit", "Cooked Mist Herring"),
    "item.behemothmoon.chabot_du_corail_cru": ("Chabot du corail cru", "Raw Coral Sculpin"),
    "item.behemothmoon.chabot_du_corail_cuit": ("Chabot du corail cuit", "Cooked Coral Sculpin"),
    "item.behemothmoon.fusant_amethyste_cru": ("Fusant d'améthyste cru", "Raw Amethyst Darter"),
    "item.behemothmoon.fusant_amethyste_cuit": ("Fusant d'améthyste cuit", "Cooked Amethyst Darter"),
    "item.behemothmoon.voilier_des_brisants_cru": ("Voilier des brisants cru", "Raw Breaker Sailray"),
    "item.behemothmoon.voilier_des_brisants_cuit": ("Voilier des brisants cuit", "Cooked Breaker Sailray"),
    "item.behemothmoon.sautefaille_cru": ("Viande de Sautefaille crue", "Raw Rift Leaper Meat"),
    "item.behemothmoon.sautefaille_cuit": ("Viande de Sautefaille cuite", "Cooked Rift Leaper Meat"),
    "item.behemothmoon.peau_de_sautefaille": ("Peau de Sautefaille", "Rift Leaper Hide"),
    "item.behemothmoon.plume_lilas": ("Plume lilas", "Lilac Feather"),
    "item.behemothmoon.membrane_de_voile": ("Membrane de voile", "Sail Membrane"),
    "item.behemothmoon.voile_de_traversee": ("Voile de traversée", "Crossing Sail"),
    "item.behemothmoon.eclat_de_mue": ("Éclat de mue", "Moult Shard"),
    "item.behemothmoon.sifflet_de_rappel": ("Sifflet de rappel", "Recall Whistle"),
    "item.behemothmoon.voile_nacre": ("Voile nacré", "Pearly Veil"),
    "item.behemothmoon.duvet_de_collerette": ("Duvet de collerette", "Ruff Down"),
    "item.behemothmoon.harnais_du_croissant": ("Harnais du Croissant", "Crescent Harness"),
    "item.behemothmoon.tendon_abyssal": ("Tendon abyssal", "Abyssal Tendon"),
    "item.behemothmoon.grappin_de_plongee": ("Grappin de plongée", "Diving Grapple"),
    "item.behemothmoon.membrane_de_fendecume": ("Membrane de Fendécume", "Foamsplitter Membrane"),
    "item.behemothmoon.palmes_des_criques": ("Palmes des criques", "Cove Fins"),
    "block.behemothmoon.culture_seigle_embruns": ("Seigle des embruns", "Spray Rye"),
    "block.behemothmoon.prunellier_du_croissant": ("Prunellier du Croissant", "Crescent Blackthorn"),
    "block.behemothmoon.varech_du_croissant_cultive": ("Varech du Croissant cultivé", "Farmed Crescent Kelp"),
    "block.behemothmoon.mangeoire_croissant": ("Mangeoire du Croissant", "Crescent Feeder"),
    "block.behemothmoon.balise_de_plongee": ("Balise de plongée", "Diving Beacon"),
    "item.behemothmoon.voile_de_traversee.hint": ("Sur une barque en bois du Croissant : +12 % de vitesse en ligne droite.", "On a boat of crescent wood: +12% speed going straight."),
    "item.behemothmoon.sifflet_de_rappel.hint": ("Rappelle vos Loups des îles apprivoisés à 24 blocs.", "Calls back your tamed Isle Wolves within 24 blocks."),
    "item.behemothmoon.harnais_du_croissant.hint": ("Sur votre Loup des îles : +6 d'armure, +20 % de vie.", "On your Isle Wolf: +6 armour, +20% health."),
    "item.behemothmoon.grappin_de_plongee.hint": ("Sous l'eau : vous tire vers un bloc visé à 20 blocs.", "Under water: pulls you to a block aimed at within 20 blocks."),
    "behemothmoon.whistle.called": ("%s loup(s) accourent.", "%s wolf/wolves come running."),
    "behemothmoon.whistle.none": ("Aucun de vos loups ne peut venir d'ici.", "None of your wolves can come from here."),
    "behemothmoon.grapple.water": ("Le grappin ne sert que sous l'eau.", "The grapple only works under water."),
    "behemothmoon.wolf.tamed": ("Le Loup des îles vous accepte.", "The Isle Wolf accepts you."),
    "behemothmoon.wolf.brushed": ("Sa collerette repousse encore.", "Its ruff is still growing back."),
    "behemothmoon.wolf.sit": ("Le loup reste ici.", "The wolf stays here."),
    "behemothmoon.wolf.follow": ("Le loup vous suit.", "The wolf follows you."),
    "behemothmoon.sail.already": ("Cette barque a déjà une voile.", "This boat already has a sail."),
    "behemothmoon.sail.crescent": ("La voile ne s'installe que sur une barque en bois du Croissant.", "The sail only fits a boat of crescent wood."),
    "behemothmoon.wolf.angry": ("Ce loup est sur vous : il ne prendra rien de votre main.", "This wolf is after you: it will take nothing from your hand."),
    "block.behemothmoon.voile_de_traversee_posee": ("Voile de traversée", "Crossing Sail"),
    "block.behemothmoon.voile_de_traversee_murale": ("Voile de traversée murale", "Crossing Sail on a Wall"),
    "behemothmoon.chronicles.crescent.p5": ("Depuis que Thalven est tombé face au Chef des Légions, les grottes sous les îles et les fonds du Croissant sont devenues dangereuses. Les bêtes du Béhémoth s'y terrent de jour comme de nuit : Trackers, Ravageurs et leurs sbires, Fouisseurs et leurs fragments. N'y descends pas sans être prêt.",
                                            "Since Thalven fell before the Chief of the Legions, the caves under the islands and the sea floors of the Crescent have become dangerous. The Behemoth's beasts lurk there by day and by night: Trackers, Ravagers and their minions, Burrowers and their fragments. Do not go down there unprepared."),
    "behemothmoon.traveller.seeds": ("« Tenez, pour vos terrasses : du seigle des embruns et deux boutures de prunellier. »", "\"Here, for your terraces: spray rye seeds and two blackthorn cuttings.\""),
})

JEI.update({
    "graines_seigle_embruns": (
        "Graines de seigle des embruns. Un explorateur du Croissant en donne un premier sachet (et deux boutures de prunellier) la première fois que vous lui parlez.|"
        "À planter sur une terre labourée (sélénienne ou de l'Overworld). 8 stades ; mûr (tiges lilas, grains blonds) il donne 1 seigle et 1 à 3 graines. Elles garnissent aussi la Mangeoire du Croissant.",
        "Spray rye seeds. A Crescent explorer gives you a first sachet (and two blackthorn cuttings) the first time you speak to him.|"
        "Plant on farmland (Selenian or the Overworld's). 8 stages; ripe (lilac stems, blond grain) it gives 1 rye and 1 to 3 seeds. They also fill the Crescent Feeder."),
    "seigle_embruns": (
        "Seigle des embruns, récolté mûr. 3 seigles : 1 Pain des embruns. 1 seigle : 1 Fourrage des îles. Avec une lamelle de varech : 2 Appâts des chenaux.",
        "Spray rye, harvested ripe. 3 rye: 1 Spray Bread. 1 rye: 1 Isle Fodder. With a kelp blade: 2 Channel Baits."),
    "pain_des_embruns": (
        "Pain des embruns : 7 points de faim (plus que le pain de l'Overworld) et 45 secondes de respiration aquatique, pour une plongée.",
        "Spray Bread: 7 hunger points (more than the Overworld's bread) and 45 seconds of water breathing, for a dive."),
    "fourrage_des_iles": (
        "Fourrage des îles, fait d'un seigle. Tenu en main, il attire les Sautefailles. Donné à un adulte : il entre en reproduction 30 secondes ; deux adultes ainsi nourris se rejoignent et un seul petit naît, puis les parents se reposent 5 minutes.|"
        "Donné à un petit : il retire 10 % de son temps de croissance restant (un petit grandit en un jour de jeu, 20 minutes).",
        "Isle Fodder, made from one rye. Held, it draws the Rift Leapers. Given to an adult: it is ready to breed for 30 seconds; two adults fed so come together and a single young is born, then the parents rest 5 minutes.|"
        "Given to a young one: it takes 10% off its remaining growth time (a young one grows up in one game day, 20 minutes)."),
    "bouture_prunellier": (
        "Bouture de prunellier, d'un explorateur du Croissant ou d'un prunellier mûr (accroupi, cisailles). À planter sur une terre labourée, à la lumière (8 ou plus).|"
        "5 stades. Mûr, clic droit : 2 à 3 prunelles, et le buisson repart au stade 2. Poudre d'os : il pousse.",
        "Blackthorn cutting, from a Crescent explorer or a ripe blackthorn (crouching, shears). Plant on farmland, in the light (8 or more).|"
        "5 stages. Ripe, right-click: 2 to 3 sloes, and the bush goes back to stage 2. Bone meal: it grows."),
    "prunelle_du_croissant": (
        "Prunelle du Croissant : 3 points de faim. 3 prunelles, du sucre et un bol : une Compote de prunelles.",
        "Crescent sloe: 3 hunger points. 3 sloes, sugar and a bowl: a Sloe Compote."),
    "compote_de_prunelles": (
        "Compote de prunelles : 7 points de faim et 8 secondes de régénération.",
        "Sloe Compote: 7 hunger points and 8 seconds of regeneration."),
    "bouture_varech_du_croissant": (
        "Bouture de varech, faite à l'établi d'un varech du Croissant sauvage. À planter dans une eau source sur un fond solide, avec au moins deux blocs d'eau source au-dessus.|"
        "4 stades. Mûr, cisailles : 2 à 3 lamelles, et le pied repart au stade 1. Retiré, il laisse l'eau source.",
        "Kelp cutting, made at the crafting table from wild Crescent kelp. Plant it in a water source on a solid floor, with at least two water source blocks above.|"
        "4 stages. Ripe, shears: 2 to 3 blades, and the plant goes back to stage 1. Removed, it leaves the water source."),
    "lamelle_varech_du_croissant": (
        "Lamelle de varech : 2 points de faim, se mange vite. Avec un seigle : 2 Appâts des chenaux.",
        "Kelp blade: 2 hunger points, eaten fast. With one rye: 2 Channel Baits."),
    "appat_des_chenaux": (
        "Appât des chenaux, dans la main secondaire en pêchant dans les Mers de Régolithe : chaque prise en use un, et rend plus probable le poisson du lieu (gobie sur la grève, voilier au récif, fusant au large et dans le sillage).",
        "Channel Bait, in the off hand while fishing in the Mers de Regolithe: each catch uses one and makes the spot's fish likelier (goby on the shore, sailray at the reef, darter in the open sea and the wake)."),
    "mangeoire_croissant": (
        "Mangeoire du Croissant : clic droit avec des graines de seigle (jusqu'à 4) ; elle paraît garnie dès la première.|"
        "Dans les Mers de Régolithe, un Picore-lune à 24 blocs ou moins vient se poser sur son rebord (8 places) et picore (s'il n'y en a aucun, la mangeoire en attire un ou deux des arbres voisins) : une graine à chaque coup de bec, deux coups par visite, une visite toutes les 30 à 60 secondes. En s'y nourrissant, il y laisse une Plume lilas toutes les 6 minutes. Cassée, elle rend ses graines.",
        "Crescent Feeder: right-click with spray rye seeds (up to 4); it looks filled from the first one.|"
        "In the Mers de Regolithe, a Moonpecker within 24 blocks comes to perch on its rim (8 places) and pecks (if there is none, the feeder draws one or two from the trees around): one seed each peck, two pecks a visit, a visit every 30 to 60 seconds. Feeding there, it leaves a Lilac Feather every 6 minutes. Broken, it gives its seeds back."),
    "balise_de_plongee": (
        "Balise de plongée : une lanterne de nacre qui éclaire (7) et se pose sous l'eau. Elle envoie une colonne de bulles jusqu'à la surface et la marque de remous lumineux et d'un fil de lumière qui s'élève : on retrouve de loin son point de plongée, de jour comme de nuit.",
        "Diving Beacon: a pearl lantern that gives light (7) and can be placed under water. It sends a column of bubbles up to the surface and marks it with glowing ripples and a rising thread of light: you find your diving spot again from afar, by day and by night."),
    "gobie_des_greves_cru": (
        "La pêche dans les Mers de Régolithe : une canne ordinaire, le lieu du flotteur décide du poisson.|"
        "Grève (8 blocs ou moins d'une rive, 1 à 4 blocs d'eau) : gobie 65, hareng 25, chabot 10. Récif (un corail de régolithe ou d'opale à 4 blocs) : chabot 45, hareng 30, gobie 20, voilier 5.|"
        "Large (5 blocs d'eau ou plus, aucune rive à moins de 6 blocs) : hareng 50, fusant 50. Sillage (un Pèlerin qui nage, un Voilier en chasse ou un banc de Fusants en fuite à 10 blocs) : hareng 25, fusant 75. Une mare isolée garde la pêche ordinaire.|"
        "Gobie cuit : 6 points de faim et 20 secondes de vitesse.",
        "Fishing in the Mers de Regolithe: an ordinary rod, the float's spot decides the fish.|"
        "Shore (within 8 blocks of a shore, 1 to 4 blocks of water): goby 65, herring 25, sculpin 10. Reef (a regolith or opal coral within 4 blocks): sculpin 45, herring 30, goby 20, sailray 5.|"
        "Open sea (5 blocks of water or more, no shore within 6 blocks): herring 50, darter 50. Wake (a Pilgrim swimming, a Sailray hunting or a school of Darters fleeing within 10 blocks): herring 25, darter 75. An isolated pool keeps the ordinary fishing.|"
        "Cooked goby: 6 hunger points and 20 seconds of speed."),
    "hareng_de_brume_cru": (
        "Hareng de brume : sur la grève, au récif, au large et dans le sillage. Cuit : 7 points de faim et 20 secondes de grâce du dauphin.",
        "Mist herring: on the shore, at the reef, in the open sea and the wake. Cooked: 7 hunger points and 20 seconds of dolphin's grace."),
    "chabot_du_corail_cru": (
        "Chabot du corail : surtout au récif. Cuit : 7 points de faim et 20 secondes de résistance.",
        "Coral sculpin: mostly at the reef. Cooked: 7 hunger points and 20 seconds of resistance."),
    "fusant_amethyste_cru": (
        "Fusant d'améthyste : au large et surtout dans le sillage. S'il nage un vrai Fusant à 10 blocs du flotteur, c'est lui qui est pris. Cuit : 8 points de faim et 30 secondes de vision nocturne.",
        "Amethyst darter: in the open sea and mostly in the wake. If a real Darter swims within 10 blocks of the float, it is the one caught. Cooked: 8 hunger points and 30 seconds of night vision."),
    "voilier_des_brisants_cru": (
        "Voilier des brisants : une prise rare du récif (plus fréquente avec un Appât des chenaux). Cuit : 8 points de faim et 20 secondes de chute lente.",
        "Breaker sailray: a rare catch at the reef (more frequent with a Channel Bait). Cooked: 8 hunger points and 20 seconds of slow falling."),
    "sautefaille_cru": (
        "Viande de Sautefaille : un adulte en donne 1 à 3 (cuite s'il brûlait), et 0 à 1 Peau. Les petits ne donnent rien. Cuite : 9 points de faim et 30 secondes de saut amélioré.",
        "Rift Leaper meat: an adult gives 1 to 3 (cooked if it was burning), and 0 to 1 Hide. Young ones give nothing. Cooked: 9 hunger points and 30 seconds of jump boost."),
    "peau_de_sautefaille": (
        "Peau de Sautefaille : à l'établi, elle donne un cuir.",
        "Rift Leaper hide: at the crafting table, it gives leather."),
    "plume_lilas": (
        "Plume lilas : un Picore-lune qui se nourrit à une Mangeoire du Croissant en laisse une toutes les 6 minutes (la première 1 à 3 minutes après son premier repas). Elle donne de la teinture violette.",
        "Lilac Feather: a Moonpecker feeding at a Crescent Feeder leaves one every 6 minutes (the first 1 to 3 minutes after its first meal). It gives purple dye."),
    "membrane_de_voile": (
        "Membrane de voile : un Voilier des brisants en laisse une en muant près d'un récif (environ toutes les 6 minutes). Elle sert à la Voile de traversée.",
        "Sail Membrane: a Breaker Sailray leaves one when it moults near a reef (about every 6 minutes). It makes the Crossing Sail."),
    "voile_de_traversee": (
        "Voile de traversée : clic droit sur une barque en bois du Croissant pour la gréer (mât, vergue, voile). Après 3 secondes en ligne droite sur l'eau, le vent la gonfle : +12 % de vitesse de pointe.|"
        "Un virage, un choc, la sortie de l'eau ou le relâchement de la touche avancer la font retomber en 1 seconde. Accroupi, cisailles : on la reprend ; la barque cassée la rend.|Posée sur un bloc, elle se dresse sur son mât comme une bannière (2 blocs de haut) ; posée contre un mur, elle s'y accroche par sa vergue.",
        "Crossing Sail: right-click a boat of crescent wood to rig it (mast, yard, sail). After 3 seconds straight ahead on the water, the wind fills it: +12% top speed.|"
        "A turn, a knock, leaving the water or letting go of the forward key brings it down in 1 second. Crouching, shears: you take it back; the broken boat gives it back.|Set on a block, it stands on its mast like a banner (2 blocks high); set against a wall, it hangs there from its yard."),
    "eclat_de_mue": (
        "Éclat de mue : un Retourne-galet en laisse un en muant sur sa grève (environ toutes les 8 minutes). Il sert au Sifflet de rappel.",
        "Moult Shard: a Pebble Flipper leaves one when it moults on its shore (about every 8 minutes). It makes the Recall Whistle."),
    "sifflet_de_rappel": (
        "Sifflet de rappel : vos Loups des îles apprivoisés à 24 blocs ou moins se lèvent et accourent, s'ils peuvent vous rejoindre.",
        "Recall Whistle: your tamed Isle Wolves within 24 blocks stand up and come running, if they can reach you."),
    "voile_nacre": (
        "Voile nacré : une Méduse-lanterne en laisse un en muant (environ toutes les 8 minutes). Il sert à la Balise de plongée.",
        "Pearly Veil: a Lantern Jelly leaves one when it moults (about every 8 minutes). It makes the Diving Beacon."),
    "duvet_de_collerette": (
        "Duvet de collerette : brossez votre Loup des îles apprivoisé (une brosse, clic droit) ; sa collerette repousse en 5 minutes. Il sert au Harnais du Croissant.",
        "Ruff Down: brush your tamed Isle Wolf (a brush, right-click); its ruff grows back in 5 minutes. It makes the Crescent Harness."),
    "harnais_du_croissant": (
        "Harnais du Croissant : clic droit sur votre Loup des îles apprivoisé. Un harnais matelassé, pas une selle : +6 d'armure, +20 % de vie, un tiers de recul en moins. Cisailles : on le reprend.",
        "Crescent Harness: right-click your tamed Isle Wolf. A padded harness, not a saddle: +6 armour, +20% health, a third less knockback. Shears: you take it back."),
    "tendon_abyssal": (
        "Tendon abyssal : le Kraken des profondeurs en laisse un en mourant (deux avec Butin parfois). Il sert au Grappin de plongée.",
        "Abyssal Tendon: the Deep Kraken leaves one when it dies (sometimes two with Looting). It makes the Diving Grapple."),
    "grappin_de_plongee": (
        "Grappin de plongée : sous l'eau, visez un bloc solide à 20 blocs ou moins : le grappin s'y accroche et vous tire jusqu'à lui en une seconde environ. 1,5 seconde entre deux lancers ; 128 utilisations.",
        "Diving Grapple: under water, aim at a solid block within 20 blocks: the grapple hooks there and pulls you to it in about a second. 1.5 seconds between two throws; 128 uses."),
    "membrane_de_fendecume": (
        "Membrane de Fendécume : un Fendécume en laisse une en muant près de son refuge (environ toutes les 10 minutes). Elle sert aux Palmes des criques et les répare.",
        "Foamsplitter Membrane: a Foamsplitter leaves one when it moults near its refuge (about every 10 minutes). It makes the Cove Fins and repairs them."),
    "palmes_des_criques": (
        "Palmes des criques : des bottes (1 d'armure) qui donnent +15 % de vitesse de nage.",
        "Cove Fins: boots (1 armour) that give +15% swimming speed."),
})
for _k, _fr, _en in (
        ("sautefaille_du_croissant_spawn_egg",
         "|Le Fourrage des îles les attire et les fait se reproduire : un seul petit par couple, à la moitié de la taille d'un adulte, qui suit un adulte et grandit en un jour de jeu.",
         "|Isle Fodder draws them and makes them breed: a single young per pair, half the size of an adult, that follows an adult and grows up in one game day."),
        ("loup_des_iles_spawn_egg",
         "|Apprivoiser : donnez-lui un poisson cru (une chance sur trois) ; un loup qui vous attaque le refuse (approchez accroupi pour qu'il ne s'énerve pas). Apprivoisé, il vous suit, s'assoit (il reste assis là) ou se lève (main vide), vous défend et attaque ce que vous attaquez ; un poisson cru le soigne. Brosse : Duvet de collerette. Ce n'est pas une monture.",
         "|Taming: give it a raw fish (one chance in three); a wolf that is after you turns it down (come near crouching so it does not get angry). Tamed, it follows you, sits down (and stays sitting there) or stands up (empty hand), defends you and attacks what you attack; a raw fish heals it. Brush: Ruff Down. It is not a mount."),
        ("picore_lune_spawn_egg",
         "|Il va d'abord à une Mangeoire du Croissant garnie à 24 blocs ou moins, sinon à un épi de seigle mûr (qu'il fait revenir au stade 6). À la mangeoire, il laisse parfois une Plume lilas.",
         "|It goes first to a filled Crescent Feeder within 24 blocks, else to a ripe ear of rye (which goes back to stage 6). At the feeder it sometimes leaves a Lilac Feather."),
        ("retourne_galet_spawn_egg", " Il mue sur sa grève : Éclat de mue.", " It moults on its shore: Moult Shard."),
        ("meduse_lanterne_spawn_egg", " Elle mue : Voile nacré.|La nuit lumineuse : la nuit, les Méduses-lanternes remontent en essaims juste sous la surface et s'illuminent ; les Fusants se rassemblent dessous et le Pèlerin vient s'en nourrir.", " It moults: Pearly Veil.|The luminous night: by night, the Lantern Jellies rise in swarms just under the surface and light up; the Darters gather under them and the Pilgrim comes up to feed on them."),
        ("voilier_des_brisants_spawn_egg", " Il mue près d'un récif : Membrane de voile.", " It moults near a reef: Sail Membrane."),
        ("fendecume_spawn_egg", " Il mue près de son refuge : Membrane de Fendécume.", " It moults near its refuge: Foamsplitter Membrane."),
        ("kraken_des_profondeurs_spawn_egg", " Mort, il laisse un Tendon abyssal.", " Dead, it leaves an Abyssal Tendon.")):
    JEI[_k] = (JEI[_k][0] + _fr, JEI[_k][1] + _en)

# v2.23.0 / v2.24.0 - the Behemoth's beasts in the Mers de Regolithe
_CAVES_FR = ("|Depuis que Thalven est tombé face au Chef des Légions, les grottes des Mers de Régolithe sont devenues dangereuses : "
             "de jour comme de nuit, les bêtes du Béhémoth y viennent (Trackers, Ravageur et sbires, Fouisseurs et fragments, Fouisseur des abysses), "
             "à 12-40 blocs, dans la grotte même où vous êtes (même une très grande caverne), et vous traquent : surtout des Fouisseurs, des Fouisseurs des abysses et des Ravageurs. Au plus 12 autour de vous ; elles s'en vont quand plus personne n'est à 72 blocs.")
_CAVES_EN = ("|Since Thalven fell before the Chief of the Legions, the caves of the Mers de Regolithe have become dangerous: "
             "by day and by night, the Behemoth's beasts come there (Trackers, Ravager and minions, Burrowers and fragments, Abyssal Burrower), "
             "12 to 40 blocks off, in the very cave you are in (even a great cavern), and track you: above all Burrowers, Abyssal Burrowers and Ravagers. At most 12 around you; they leave when no one is within 72 blocks.")
JEI.update({
    "behemoth_stalker_spawn_egg": (
        "Tracker du Béhémoth : une bête de la Lune Béhémoth (60 PV avant le bonus de niveau).|"
        "Dans les Mers de Régolithe, il vient la nuit sur les îles, en meute de 2 ou 3 : la meute apparaît à 20-40 blocs et traque le joueur pour qui elle est venue. À l'aube, les Trackers hors de vue repartent." + _CAVES_FR,
        "Behemoth Tracker: a beast of the Behemoth Moon (60 HP before the level bonus).|"
        "In the Mers de Regolithe it comes at night onto the islands, in packs of 2 or 3: the pack appears 20 to 40 blocks away and tracks the player it came for. At dawn, the Trackers out of sight leave." + _CAVES_EN),
    "behemoth_ravager_spawn_egg": (
        "Ravageur du Béhémoth : le boss de la Lune Béhémoth (220 PV).|"
        "Dans les Mers de Régolithe, il vient rarement la nuit sur les îles (une fois sur six à la place d'une meute de Trackers) et traque le joueur. À l'aube, hors de vue, il repart." + _CAVES_FR,
        "Behemoth Ravager: the Behemoth Moon's boss (220 HP).|"
        "In the Mers de Regolithe it rarely comes at night onto the islands (one time in six instead of a pack of Trackers) and tracks the player. At dawn, out of sight, it leaves." + _CAVES_EN),
    "behemoth_ravager_minion_spawn_egg": (
        "Sbire du Ravageur : il accompagne le Ravageur du Béhémoth (40 PV)." + _CAVES_FR,
        "Ravager Minion: it goes with the Behemoth Ravager (40 HP)." + _CAVES_EN),
    "behemoth_burrower_spawn_egg": (
        "Fouisseur : une bête du Béhémoth qui vit sous terre ; cassé, il se divise en fragments." + _CAVES_FR,
        "Burrower: a beast of the Behemoth that lives underground; broken, it splits into fragments." + _CAVES_EN),
    "behemoth_burrower_fragment_spawn_egg": (
        "Fragment de Fouisseur : un morceau de Fouisseur qui vit encore." + _CAVES_FR,
        "Burrower Fragment: a piece of Burrower that still lives." + _CAVES_EN),
    "behemoth_deep_burrower_spawn_egg": (
        "Fouisseur des abysses : le plus grand des Fouisseurs (125 PV), un seul à la fois autour de vous, plus souvent sous y 0." + _CAVES_FR,
        "Abyssal Burrower: the greatest of the Burrowers (125 HP), one at a time around you, more often below y 0." + _CAVES_EN),
})


# ---------------------------------------------------------------- v2.25.0 - lot 4a: the Scarlet Legion's army
LEGION_IDS = ["legionnaire_de_ligne", "briseur_ecarlate", "cavalier_de_bronze", "vigie_des_cretes", "titan_de_korvath",
              "molosse_de_garde_de_korvath", "tusker", "graveur_des_sceaux", "aiguilleur_de_sang"]
LEGION_NAMES = {
    "legionnaire_de_ligne": ("Légionnaire de ligne", "Line Legionnaire"),
    "briseur_ecarlate": ("Briseur écarlate", "Scarlet Breaker"),
    "cavalier_de_bronze": ("Cavalier de bronze", "Bronze Rider"),
    "vigie_des_cretes": ("Vigie des crêtes", "Ridge Watcher"),
    "titan_de_korvath": ("Titan de Korvath", "Titan of Korvath"),
    "molosse_de_garde_de_korvath": ("Molosse de garde de Korvath", "Korvath's Guard Hound"),
    "tusker": ("Tusker de Korvath", "Korvath's Tusker"),
    "graveur_des_sceaux": ("Graveur des sceaux", "Seal Engraver"),
    "aiguilleur_de_sang": ("Aiguilleur de sang", "Blood Needler"),
}
for _id, (_fr, _en) in LEGION_NAMES.items():
    NAMES["entity.behemothmoon." + _id] = (_fr, _en)
    NAMES["item.behemothmoon." + _id + "_spawn_egg"] = ("Œuf d'apparition de " + _fr, _en + " Spawn Egg")
NAMES.update({
    "entity.behemothmoon.aiguille_de_sang": ("Aiguille de sang", "Blood Needle"),
    "item.behemothmoon.viande_de_tusker": ("Viande de Tusker crue", "Raw Tusker Meat"),
    "item.behemothmoon.viande_de_tusker_rotie": ("Viande de Tusker rôtie", "Roasted Tusker Meat"),
    "behemothmoon.chronicles.legion.p4": (
        "Sur ses terres, la Légion tient les passages. Ses Légionnaires de ligne patrouillent derrière leur écu ; les Briseurs écarlates, "
        "ses élites à deux mains, mènent les patrouilles lourdes ; les Cavaliers de bronze chargent sur les plateaux dégagés. Sur les crêtes, "
        "les Vigies guettent les cols : si elles te gardent en vue jusqu'à ouvrir leur lanterne, l'alarme part vers la Légion déjà proche. "
        "Korvath mène ses bêtes de siège, les Tuskers, avec ses convois, et ses titans et ses molosses gardent ses garnisons. Les mages d'Ysmera, "
        "Graveurs des sceaux et Aiguilleurs de sang, marchent avec ses soldats. Aucun d'eux ne craint la lave, le feu ni le magma écarlate.",
        "On its lands, the Legion holds the passes. Its Line Legionnaires patrol behind their shields; the Scarlet Breakers, its two-handed "
        "elite, lead the heavy patrols; the Bronze Riders charge across the open plateaus. On the ridges, the Watchers keep the cols: if they "
        "keep you in sight until their lantern opens, the alarm goes to the Legion already near. Korvath sends his siege beasts, the Tuskers, "
        "with his convoys, and his titans and hounds guard his garrisons. Ysmera's mages, Seal Engravers and Blood Needlers, march with his "
        "soldiers. None of them fears lava, fire or the scarlet magma."),
})
_LEG_FR = "|Membre de la Légion écarlate : il ne craint ni la lave, ni le feu, ni le magma écarlate, et ne frappe jamais un autre membre de la Légion."
_LEG_EN = "|A member of the Scarlet Legion: it fears neither lava, fire nor the scarlet magma, and never strikes another member of the Legion."
_PATROL_FR = "|Il apparaît dans les Terres écarlates, en surface, sur la cendre et la roche sèches (jamais sur le magma ni dans la Mer écarlate) : en patrouilles qui suivent leur chef, deux au plus autour de vous dans 64 blocs."
_PATROL_EN = "|It appears on the surface of the Scarlet Wastes, on dry ash and rock (never on the magma nor in the Scarlet Sea): in patrols that follow their leader, at most two around you within 64 blocks."
JEI.update({
    "legionnaire_de_ligne_spawn_egg": (
        "Légionnaire de ligne : le fantassin au bouclier de la Légion écarlate (70 PV avant le bonus de niveau, 8 d'armure).|"
        "Il vous voit à 16 blocs, approche au pas de course, prend la garde puis frappe : une taille en diagonale de l'épaule à la hanche, un coup d'écu qui repousse. Il lève son écu devant lui pour bloquer : un coup porté de face (100°) s'y arrête dans une gerbe d'étincelles, par réflexe aussi une fois sur trois, et il riposte aussitôt d'un estoc. Ses flancs et son dos restent vulnérables."
        + _PATROL_FR + " Une patrouille compte 2 à 4 Légionnaires." + _LEG_FR + "|Butin : fer, pépites de sanguinite.",
        "Line Legionnaire: the Scarlet Legion's shield infantryman (70 HP before the level bonus, 8 armour).|"
        "It sees you at 16 blocks, runs in, takes guard and strikes: a diagonal cut from shoulder to hip, a shield bash that pushes back. It raises its shield before it to block: a blow from the front (100°) stops on it in a burst of sparks, by reflex too one time in three, and it ripostes at once with a thrust. Its flanks and back stay open."
        + _PATROL_EN + " A patrol is 2 to 4 Legionnaires." + _LEG_EN + "|Loot: iron, sanguinite nuggets."),
    "briseur_ecarlate_spawn_egg": (
        "Briseur écarlate : l'élite à deux mains de la Légion (140 PV, 12 d'armure).|"
        "Il porte une grande épée à deux mains, pointe vers vous. Taille courte au contact, frappe chargée à mi-portée (il lève l'épée au-dessus de sa tête puis l'abat : esquivez de côté), double frappe, et tourbillon à 360° quand plusieurs ennemis l'entourent (un seul coup par victime)."
        + _PATROL_FR + " Une patrouille sur huit est une patrouille lourde : un Briseur et 1 ou 2 Légionnaires." + _LEG_FR + "|Butin : fer, sanguinite.",
        "Scarlet Breaker: the Legion's two-handed elite (140 HP, 12 armour).|"
        "It wields a great two-handed sword, point toward you. Short cut up close, charged blow at mid range (it raises the sword over its head and brings it down: dodge aside), double strike, and a 360° whirl when several foes surround it (one hit per victim)."
        + _PATROL_EN + " One patrol in eight is a heavy patrol: a Breaker and 1 or 2 Legionnaires." + _LEG_EN + "|Loot: iron, sanguinite."),
    "cavalier_de_bronze_spawn_egg": (
        "Cavalier de bronze : l'unité montée de la Légion (160 PV, 10 d'armure).|"
        "Il patrouille au pas, galope vers vous en terrain ouvert et charge quand il a une voie dégagée, sèche et assez large : sa lance ne touche qu'une fois par passage. Un mur, un bord ou un fluide arrête la charge. Au contact, il frappe de la lance : un estoc appuyé, ou deux estocades rapides ; après quelques secondes de mêlée, il s'éloigne au trot pour reprendre son élan."
        "|Il apparaît seul dans les Terres écarlates, sur une bande sèche d'au moins 3 × 6 blocs avec 4 blocs de hauteur libre ; un au plus dans 64 blocs." + _LEG_FR + "|Butin : fer, sanguinite, cuir.",
        "Bronze Rider: the Legion's mounted unit (160 HP, 10 armour).|"
        "It patrols at a walk, gallops toward you on open ground and charges when it has a clear, dry, wide enough lane: its lance strikes once per pass. A wall, an edge or a fluid stops the charge. Up close it strikes with the lance: one driven thrust, or two quick jabs; after a few seconds of melee, it trots away to take its run again."
        "|It appears alone in the Scarlet Wastes, on a dry strip at least 3 × 6 blocks with 4 blocks of headroom; at most one within 64 blocks." + _LEG_EN + "|Loot: iron, sanguinite, leather."),
    "vigie_des_cretes_spawn_egg": (
        "Vigie des crêtes : la sentinelle de la Légion (50 PV). Elle ne se bat pas.|"
        "Depuis son poste en hauteur, elle vous repère à 18 blocs, s'arrête et lève sa lanterne. Si elle vous garde en vue jusqu'à l'ouverture du volet (2 s), l'alarme sonne (la cloche de sa lanterne, puis le cor de guerre, qu'on entend de loin) : toute la Légion déjà présente dans 24 blocs vous prend pour cible. Aucun renfort n'apparaît. Mettez-vous à couvert avant : elle termine son geste sans donner l'alarme. 12 s entre deux alarmes."
        "|Elle apparaît sur un rebord des Terres écarlates qui domine un passage d'au moins 3 blocs, en retrait du vide ; une au plus dans 64 blocs." + _LEG_FR + "|Butin : charbon lunaire, sanguinite.",
        "Ridge Watcher: the Legion's sentry (50 HP). It does not fight.|"
        "From its high post it spots you at 18 blocks, stops and raises its lantern. If it keeps you in sight until the shutter opens (2 s), the alarm sounds (its lantern's bell, then the war horn, heard from afar): all of the Legion already within 24 blocks targets you. No reinforcement appears. Get into cover before that: it ends its gesture without the alarm. 12 s between alarms."
        "|It appears on a ledge of the Scarlet Wastes overlooking a passage at least 3 blocks lower, set back from the drop; at most one within 64 blocks." + _LEG_EN + "|Loot: lunar coal, sanguinite."),
    "titan_de_korvath_spawn_egg": (
        "Titan de Korvath : la créature de choc des garnisons de Korvath (320 PV, 16 d'armure, presque insensible au recul).|"
        "Il pousse un cri en vous voyant et enchaîne cinq attaques : le poing au sol (dégâts forts près du poing, plus faibles dans une onde de 3 blocs), les deux poings levés au-dessus de la tête puis abattus ensemble (onde de 4 blocs), un coup de pied qui projette, un coup de tête de ses cornes, et un souffle de feu jusqu'à 9 blocs, la mâchoire grande ouverte, que la tête balaie de gauche à droite (un mur l'arrête). Chaque attaque touche une fois par victime et jamais à travers un mur ; il s'engage dans ses coups au sol : esquivez de côté."
        "|Il garde les garnisons de la Légion : il apparaîtra avec les structures. En attendant, seulement par son œuf ; il garde l'endroit où il est apparu." + _LEG_FR + "|Butin : fer, charbon lunaire, sanguinite brute.",
        "Titan of Korvath: the shock creature of Korvath's garrisons (320 HP, 16 armour, nearly immune to knockback).|"
        "It roars when it sees you and chains five attacks: the fist on the ground (heavy damage near the fist, less in a 3-block wave), both fists raised over its head then brought down together (4-block wave), a kick that throws, a headbutt with its horns, and a fire breath up to 9 blocks, jaw wide open, its head sweeping left to right (a wall stops it). Each attack hits a victim once and never through a wall; it commits to its ground blows: dodge aside."
        "|It guards the Legion's garrisons: it will appear with the structures. Until then, only from its egg; it guards the place it appeared at." + _LEG_EN + "|Loot: iron, lunar coal, raw sanguinite."),
    "molosse_de_garde_de_korvath_spawn_egg": (
        "Molosse de garde de Korvath : la bête de garde à trois têtes (200 PV, 10 d'armure).|"
        "Trois gueules : morsures simples ou triple morsure de près, bond-morsure à quelques blocs, et souffles de braise jusqu'à 8 blocs depuis chaque gueule (un, ou les trois décalés). Le souffle s'arrête au premier bloc plein : un mur vous protège."
        "|Il garde le périmètre des camps et des prisons de la Légion : il apparaîtra avec les structures. En attendant, seulement par son œuf. L'alarme d'une Vigie le lance sur vous." + _LEG_FR + "|Butin : os, sanguinite.",
        "Korvath's Guard Hound: the three-headed guard beast (200 HP, 10 armour).|"
        "Three maws: single or triple bites up close, a leaping bite from a few blocks, and ember breaths up to 8 blocks from each mouth (one, or all three in turn). The breath stops at the first solid block: a wall protects you."
        "|It guards the perimeter of the Legion's camps and prisons: it will appear with the structures. Until then, only from its egg. A Watcher's alarm sends it after you." + _LEG_EN + "|Loot: bones, sanguinite."),
    "tusker_spawn_egg": (
        "Tusker de Korvath : la bête de siège de la Légion (220 PV, 10 d'armure).|"
        "Il grogne, verrouille sa direction puis charge sur environ 5,5 blocs : un seul coup de défenses par victime, qui projette loin. Il s'arrête net contre un obstacle dur. Au contact, il mord et donne des coups de défenses de côté pendant quelques secondes, puis recule pour reprendre son élan (6 s entre deux charges) : esquivez de côté."
        "|Il accompagne une patrouille sur cinq dans les Terres écarlates (les convois de Korvath)." + _LEG_FR + "|Une Ration de siège donnée à la main le calme envers vous : il se mène en laisse et se reproduit (voir la Ration de siège). Le petit naît à la moitié de la taille d'un adulte et grandit en 20 minutes ; il suit les adultes et fuit les coups.|Butin : 1 à 3 viandes de Tusker crues (rien pour un petit).",
        "Korvath's Tusker: the Legion's siege beast (220 HP, 10 armour).|"
        "It growls, locks its heading and charges about 5.5 blocks: one tusk blow per victim, which throws far. It stops dead against a hard obstacle. Up close it bites and rakes with its tusks for a few seconds, then backs off to take its run again (6 s between charges): dodge aside."
        "|It goes with one patrol in five in the Scarlet Wastes (Korvath's convoys)." + _LEG_EN + "|A Siege Ration given by hand calms it toward you: it can be led on a lead and bred (see the Siege Ration). The young is born at half an adult's size and grows in 20 minutes; it follows the adults and flees blows.|Loot: 1 to 3 raw Tusker meat (nothing from a young)."),
    "graveur_des_sceaux_spawn_egg": (
        "Graveur des sceaux : un mage d'Ysmera (120 PV, 8 d'armure), grimoire en main.|"
        "Il garde ses distances : il grave un sceau au sol sous vos pieds (sortez-en avant qu'il n'éclate : dégâts et lenteur), lance un rayon de sang depuis sa paume droite (un mur l'arrête), frappe deux fois du poing au contact, et renforce un allié qui se bat (force, résistance, soins)."
        "|Il marche avec une patrouille sur quatre, ou avec l'Aiguilleur de sang." + _LEG_FR + "|Butin : sanguinite, papier.",
        "Seal Engraver: one of Ysmera's mages (120 HP, 8 armour), grimoire in hand.|"
        "It keeps its distance: it engraves a seal on the ground under your feet (step out before it bursts: damage and slowness), casts a blood beam from its right palm (a wall stops it), punches twice up close, and reinforces a fighting ally (strength, resistance, healing)."
        "|It walks with one patrol in four, or with the Blood Needler." + _LEG_EN + "|Loot: sanguinite, paper."),
    "aiguilleur_de_sang_spawn_egg": (
        "Aiguilleur de sang : un mage d'Ysmera (90 PV, 6 d'armure).|"
        "Il se tient à distance et lance des salves de trois aiguilles de sang. Si vous approchez à moins de 4 blocs, il se téléporte vers un endroit sûr à 8-12 blocs d'où il vous voit (8 s de recharge après son arrivée)."
        "|Il marche avec une patrouille sur quatre, ou avec le Graveur des sceaux." + _LEG_FR + "|Butin : sanguinite, pépites de fer.",
        "Blood Needler: one of Ysmera's mages (90 HP, 6 armour).|"
        "It stays at range and casts volleys of three blood needles. If you come within 4 blocks, it teleports to a safe place 8 to 12 blocks away from where it sees you (8 s of recharge after it arrives)."
        "|It walks with one patrol in four, or with the Seal Engraver." + _LEG_EN + "|Loot: sanguinite, iron nuggets."),
    "viande_de_tusker": (
        "Viande de Tusker crue : 1 à 3 par Tusker adulte. Nourrit 4 (porc cru : 3). À cuire au four, au fumoir ou au feu de camp.",
        "Raw Tusker Meat: 1 to 3 per adult Tusker. Feeds 4 (raw pork: 3). Cook it in a furnace, smoker or on a campfire."),
    "viande_de_tusker_rotie": (
        "Viande de Tusker rôtie : nourrit 10 (porc cuit : 8) et donne Résistance I pendant 30 s, la chair d'une bête de siège.",
        "Roasted Tusker Meat: feeds 10 (cooked pork: 8) and gives Resistance I for 30 s, the flesh of a siege beast."),
})

LEGION_LOOT = {
    "legionnaire_de_ligne": [("minecraft:iron_ingot", 0, 2), ("behemothmoon:sanguinite_nugget", 0, 2)],
    "briseur_ecarlate": [("minecraft:iron_ingot", 1, 3), ("behemothmoon:sanguinite_nugget", 1, 3), ("behemothmoon:raw_sanguinite", 0, 1)],
    "cavalier_de_bronze": [("minecraft:iron_ingot", 1, 2), ("behemothmoon:sanguinite_nugget", 1, 3), ("minecraft:leather", 0, 2)],
    "vigie_des_cretes": [("behemothmoon:lunar_coal", 0, 2), ("behemothmoon:sanguinite_nugget", 0, 1)],
    "titan_de_korvath": [("minecraft:iron_ingot", 1, 3), ("behemothmoon:lunar_coal", 0, 2), ("behemothmoon:raw_sanguinite", 1, 2)],
    "molosse_de_garde_de_korvath": [("minecraft:bone", 1, 3), ("behemothmoon:sanguinite_nugget", 0, 2)],
    "tusker": [("behemothmoon:viande_de_tusker", 1, 3)],
    "graveur_des_sceaux": [("behemothmoon:sanguinite_nugget", 1, 2), ("minecraft:paper", 0, 2)],
    "aiguilleur_de_sang": [("behemothmoon:sanguinite_nugget", 1, 2), ("minecraft:iron_nugget", 2, 5)],
}


def legion_data():
    item = os.path.join(ASSETS, "models", "item")
    for egg in LEGION_IDS:
        write(os.path.join(item, egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    lt = os.path.join(DATA, "loot_tables", "entities")
    for sid, drops in LEGION_LOOT.items():
        pools = []
        for name, lo, hi in drops:
            fn = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
                  {"function": "minecraft:looting_enchant", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]
            if name == "behemothmoon:viande_de_tusker":
                fn.insert(1, {"function": "minecraft:furnace_smelt", "conditions": [{"condition": "minecraft:entity_properties", "entity": "this",
                                                                                      "predicate": {"flags": {"is_on_fire": True}}}]})
            pools.append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": name, "functions": fn}],
                          "conditions": [{"condition": "minecraft:killed_by_player"}] if name.startswith("behemothmoon:sanguinite") or name.endswith("raw_sanguinite") else []})
        write(os.path.join(lt, sid + ".json"), {"type": "minecraft:entity", "pools": pools})


# ---------------------------------------------------------------- v2.25.1 - the scarlet region's wildlife
FAUNA_NAMES = {
    "fauchecendre": ("Fauchecendre", "Ashreaper"),
    "charognard_ecarlate": ("Charognard écarlate", "Scarlet Scavenger"),
    "detritivore_volcanique": ("Détritivore volcanique", "Volcanic Detritivore"),
    "drake_de_vesh": ("Drake de Vesh", "Drake of Vesh"),
    "prionosuchus_des_greves": ("Prionosuchus des grèves", "Shore Prionosuchus"),
    "mosasaure_des_gouffres": ("Mosasaure des gouffres", "Abyss Mosasaur"),
    "tarantule_des_failles": ("Tarantule des failles", "Rift Tarantula"),
    "lava_golem": ("Lava Golem", "Lava Golem"),
    "roussette_des_fumerolles": ("Roussette des fumerolles", "Fumarole Bat"),
    "gecko_des_lianes": ("Gecko des lianes", "Vine Gecko"),
    "queue_de_gecko": ("Queue de gecko", "Gecko Tail"),
}
for _id, (_fr, _en) in FAUNA_NAMES.items():
    NAMES["entity.behemothmoon." + _id] = (_fr, _en)
    NAMES["item.behemothmoon." + _id + "_spawn_egg"] = ("Œuf d'apparition de " + _fr, _en + " Spawn Egg")
NAMES.update({
    "entity.behemothmoon.boule_de_feu_du_drake": ("Boule de feu du Drake", "Drake Fireball"),
    "block.behemothmoon.liane_ecarlate": ("Liane écarlate", "Scarlet Vine"),
})
_FIRE_FR = " Il ne craint ni la lave, ni le feu, ni le magma écarlate."
_FIRE_EN = " It fears neither lava, fire nor the scarlet magma."
JEI.update({
    "fauchecendre_spawn_egg": (
        "Fauchecendre : le grand prédateur sauvage des Terres écarlates (260 PV, 10 d'armure).|"
        "Il vous repère à 24 blocs, approche bas et lentement, puis sprinte : bond-morsure de 3,5 à 8 blocs, coup de griffes au contact. Esquivez le bond de côté."
        "|Rare et seul, sur les plateaux isolés des Terres écarlates (un dans 96 blocs)." + _FIRE_FR + "|Butin : cuir, os, viande crue.",
        "Ashreaper: the great wild predator of the Scarlet Wastes (260 HP, 10 armour).|"
        "It spots you at 24 blocks, comes in low and slow, then sprints: a leaping bite from 3.5 to 8 blocks, a claw strike up close. Dodge the leap aside."
        "|Rare and alone, on the isolated plateaus of the Scarlet Wastes (one within 96 blocks)." + _FIRE_EN + "|Loot: leather, bones, raw meat."),
    "charognard_ecarlate_spawn_egg": (
        "Charognard écarlate : un oiseau charognard, paisible (24 PV).|"
        "Il suit de loin les patrouilles de la Légion et les grands prédateurs : quelques Charognards qui tournent en l'air signalent un combat. Il se pose près des restes, les picore et laisse les os. Il s'envole si vous approchez."
        "|Par 2 ou 3 au-dessus des Terres écarlates." + _FIRE_FR + "|Butin : plumes, os.",
        "Scarlet Scavenger: a carrion bird, peaceful (24 HP).|"
        "It follows the Legion's patrols and the great predators from afar: a few Scavengers circling tell of a fight. It lands by the remains, pecks them and leaves the bones. It flies off if you come close."
        "|In twos or threes over the Scarlet Wastes." + _FIRE_EN + "|Loot: feathers, bones."),
    "detritivore_volcanique_spawn_egg": (
        "Détritivore volcanique : un petit fouisseur à six pattes, paisible (30 PV).|"
        "Il fouille les restes laissés au sol (nourriture, os, chair) et les fait disparaître ; toutes les trois bouchées, il laisse de la poudre d'os. En danger, il s'enfouit dans la cendre : seuls ses yeux dépassent, puis il ressort quand tout est calme."
        "|Près du magma écarlate et des sites volcaniques des Terres écarlates." + _FIRE_FR + "|Butin : poudre d'os.",
        "Volcanic Detritivore: a small six-legged digger, peaceful (30 HP).|"
        "It digs through the remains left on the ground (food, bones, flesh) and makes them go; every third bite it leaves bone meal. In danger it buries itself in the ash: only its eyes show, and it comes out when all is calm."
        "|By the scarlet magma and the volcanic sites of the Scarlet Wastes." + _FIRE_EN + "|Loot: bone meal."),
    "drake_de_vesh_spawn_egg": (
        "Drake de Vesh : la grande créature volante de la région écarlate (700 PV, 16 d'armure).|"
        "Il se repose à son nid et fait sa ronde en vol au-dessus. Au sol : morsure, coup de queue sur les côtés et derrière, souffle de feu. En vol : souffle, boule de feu qui laisse de la vraie lave à l'impact (si les règles du monde le permettent), morsure, et la Chasse, un plongeon sur sa proie avec une onde de choc."
        "|Son nid sera sur les sommets avec les structures ; en attendant, seulement par son œuf." + _FIRE_FR + "|Butin : os, sanguinite.",
        "Drake of Vesh: the great flyer of the scarlet region (700 HP, 16 armour).|"
        "It rests at its nest and flies its round above it. On the ground: bite, tail sweep on the sides and behind, fire breath. In the air: breath, a fireball that leaves real lava where it lands (if the world rules allow it), bite, and the Hunt, a dive onto its prey with a shock wave."
        "|Its nest will be on the peaks with the structures; until then, only from its egg." + _FIRE_EN + "|Loot: bones, sanguinite."),
    "prionosuchus_des_greves_spawn_egg": (
        "Prionosuchus des grèves : un grand amphibien des rives de la Mer écarlate (120 PV).|"
        "Il se chauffe sur la roche au bord de l'eau ; dérangé (à 7 blocs, sans être accroupi), il file vers l'eau, plonge et s'éloigne en nageant, puis revient sur la rive. Frappé, il mord fort."
        "|Sur les rives de la Mer écarlate, 1 ou 2." + _FIRE_FR + "|Butin : cuir, viande crue.",
        "Shore Prionosuchus: a great amphibian of the Scarlet Sea's shores (120 HP).|"
        "It basks on the rock by the water; disturbed (within 7 blocks, not sneaking), it rushes to the water, dives and swims away, then comes back to the shore. Struck, it bites hard."
        "|On the shores of the Scarlet Sea, 1 or 2." + _FIRE_EN + "|Loot: leather, raw meat."),
    "mosasaure_des_gouffres_spawn_egg": (
        "Mosasaure des gouffres : le prédateur de pleine eau de la Mer écarlate (420 PV, 12 d'armure).|"
        "Il chasse qui nage à 24 blocs : morsure en remontant par-dessous, et jet de feu sous-marin entouré de bulles (7 blocs, un mur l'arrête). Il ne sort jamais de l'eau : regagnez la rive."
        "|En eau profonde (8 blocs au moins), un seul dans 96 blocs." + _FIRE_FR + "|Butin : os, sanguinite.",
        "Abyss Mosasaur: the open-water predator of the Scarlet Sea (420 HP, 12 armour).|"
        "It hunts whoever swims within 24 blocks: a bite rising from below, and an underwater fire jet wrapped in bubbles (7 blocks, a wall stops it). It never leaves the water: get to the shore."
        "|In deep water (8 blocks at least), only one within 96 blocks." + _FIRE_EN + "|Loot: bones, sanguinite."),
    "tarantule_des_failles_spawn_egg": (
        "Tarantule des failles : le prédateur des grottes sèches sous les Terres écarlates (140 PV).|"
        "Elle ne voit pas : elle sent les vibrations de vos pas à 10 blocs et avance vers elles. Arrêtez-vous ou avancez accroupi : elle se fige, puis repart au prochain pas. Morsure de près, bond-morsure à quelques blocs. Elle chasse aussi les Geckos."
        "|Dans les grottes des Terres écarlates, loin de l'eau." + _FIRE_FR + "|Butin : fil, yeux d'araignée.",
        "Rift Tarantula: the predator of the dry caves under the Scarlet Wastes (140 HP).|"
        "It does not see: it feels the vibrations of your steps within 10 blocks and goes toward them. Stop or sneak: it freezes, then moves again at the next step. A bite up close, a leaping bite from a few blocks. It hunts the Geckos too."
        "|In the caves of the Scarlet Wastes, away from water." + _FIRE_EN + "|Loot: string, spider eyes."),
    "lava_golem_spawn_egg": (
        "Lava Golem : un élémentaire de basalte et de lave (300 PV, 18 d'armure, insensible au recul).|"
        "Il dort en boule dans un renfoncement près d'un lac de lave. Un bloc miné à 12 blocs, un sprint à 7, un combat à 9 blocs (un coup porté, une mort) ou un coup reçu le réveillent ; approchez à pas normaux ou accroupi pour passer. Réveillé, il vous poursuit, arrache la roche pour vous rejoindre derrière un mur (si les règles du monde le permettent), frappe d'un revers puis écrase des deux poings. Sans signal pendant 8 s, il retourne dormir."
        "|Dans les grottes des Terres écarlates, près de la lave." + _FIRE_FR + "|Butin : basalte, magma, charbon lunaire.",
        "Lava Golem: an elemental of basalt and lava (300 HP, 18 armour, no knockback).|"
        "It sleeps curled up in a recess by a lava lake. A block mined within 12 blocks, a sprint within 7, a fight within 9 blocks (a blow struck, a death) or a hit wake it; walk normally or sneak to pass by. Awake, it hunts you, tears through the rock to reach you behind a wall (if the world rules allow it), strikes with a backhand then crushes with both fists. With no signal for 8 s, it goes back to sleep."
        "|In the caves of the Scarlet Wastes, by the lava." + _FIRE_EN + "|Loot: basalt, magma, lunar coal."),
    "roussette_des_fumerolles_spawn_egg": (
        "Roussette des fumerolles : une chauve-souris paisible (10 PV).|"
        "Elle dort suspendue sous les voûtes, en colonie de 3 à 5. Dérangée, elle s'envole avec toute la colonie, tourne dans la grotte puis s'accroche sous une autre voûte. Suivre la colonie mène souvent vers les passages en hauteur."
        "|Sous les voûtes des grottes de la région écarlate." + _FIRE_FR,
        "Fumarole Bat: a peaceful bat (10 HP).|"
        "It sleeps hanging under the vaults, in colonies of 3 to 5. Disturbed, it flies off with the whole colony, circles the cave and grips another vault. Following the colony often leads to the higher passages."
        "|Under the vaults of the scarlet region's caves." + _FIRE_EN),
    "gecko_des_lianes_spawn_egg": (
        "Gecko des lianes : un petit lézard paisible (10 PV).|"
        "Il grimpe aux parois, saute d'une liane à l'autre et file quand on l'approche. Si une Tarantule le mord à la queue, il la détache : la queue gigote 2 s et attire la Tarantule pendant qu'il fuit. Elle repousse en 2 minutes."
        "|Près des lianes écarlates des grottes de la région écarlate." + _FIRE_FR,
        "Vine Gecko: a small peaceful lizard (10 HP).|"
        "It climbs the walls, jumps from vine to vine and runs off when you come near. If a Tarantula bites its tail, it drops it: the tail wriggles for 2 s and draws the Tarantula while it flees. It grows back in 2 minutes."
        "|By the scarlet vines of the scarlet region's caves." + _FIRE_EN),
    "liane_ecarlate": (
        "Liane écarlate : une liane rouge qui pend des voûtes des grottes de la région écarlate, avec un bourgeon de braise au bout. On peut y grimper. Les Geckos des lianes vivent près d'elles.",
        "Scarlet Vine: a red vine hanging from the vaults of the scarlet region's caves, with an ember bud at its tip. It can be climbed. The Vine Geckos live by them."),
})
# ---- v2.26.0 - the workshops, the Scarlet Sea's catches, the kept Tusker (Fiches 01-03 of the Terres ecarlates)
NAMES.update({
    "item.behemothmoon.gobie_des_scories_cru": ("Gobie des scories cru", "Raw Slag Goby"),
    "item.behemothmoon.gobie_des_scories_cuit": ("Gobie des scories cuit", "Cooked Slag Goby"),
    "item.behemothmoon.hareng_de_braise_cru": ("Hareng de braise cru", "Raw Ember Herring"),
    "item.behemothmoon.hareng_de_braise_cuit": ("Hareng de braise cuit", "Cooked Ember Herring"),
    "item.behemothmoon.raie_des_cendres_cru": ("Raie des cendres crue", "Raw Ash Ray"),
    "item.behemothmoon.raie_des_cendres_cuit": ("Raie des cendres cuite", "Cooked Ash Ray"),
    "item.behemothmoon.anguille_des_events_cru": ("Anguille des évents crue", "Raw Vent Eel"),
    "item.behemothmoon.anguille_des_events_cuit": ("Anguille des évents cuite", "Cooked Vent Eel"),
    "item.behemothmoon.viande_de_tusker_fumee": ("Viande de Tusker fumée", "Smoked Tusker Meat"),
    "item.behemothmoon.scorie_vitrifiee": ("Scorie vitrifiée", "Vitrified Slag"),
    "item.behemothmoon.sel_ecarlate": ("Sel écarlate", "Scarlet Salt"),
    "item.behemothmoon.ration_de_siege": ("Ration de siège", "Siege Ration"),
    "item.behemothmoon.filet_sale": ("Filet salé", "Salted Fillet"),
    "block.behemothmoon.bac_a_scories": ("Bac à scories", "Slag Tray"),
    "block.behemothmoon.saline_de_basalte": ("Saline de basalte", "Basalt Salt Pan"),
    "block.behemothmoon.fumoir_de_campagne": ("Fumoir de campagne", "Field Smoker"),
    "behemothmoon.saline.no_sea": ("Il faut une source d'eau de la Mer écarlate contre la saline.", "It needs a Scarlet Sea water source beside it."),
})
_SPOTS_FR = ("|Où le pêcher (canne ordinaire, dans la Mer écarlate) : la grève (1 à 3 blocs d'eau près d'une rive), le chenal chaud (la pleine eau), "
             "le fond basaltique (4 blocs d'eau ou plus sur un fond de roche calcinée ou de basalte) et l'évent (4 blocs d'eau ou plus, du magma écarlate sous l'eau à 4 blocs ou moins).")
_SPOTS_EN = ("|Where to catch it (ordinary rod, in the Scarlet Sea): the shore (1 to 3 blocks of water by a bank), the warm channel (open water), "
             "the basalt floor (4 blocks of water or more over scorched rock or basalt) and the vent (4 blocks of water or more, scarlet magma under the water within 4 blocks).")
JEI.update({
    "bac_a_scories": (
        "Bac à scories : posez-le sur du magma écarlate. Clic droit avec une cendre écarlate pour le charger ; elle chauffe en 3 étapes de 80 s tant que le magma est dessous (sans magma, elle attend)."
        "|Clic droit quand la scorie est prête : 2 scories vitrifiées, et le bac est vide. Cassé en cours de chauffe, il rend la cendre.",
        "Slag Tray: set it on scarlet magma. Right-click with scarlet ash to load it; it heats in 3 stages of 80 s as long as the magma is under it (without magma, it waits)."
        "|Right-click when the slag is ready: 2 vitrified slag, and the tray is empty. Broken while heating, it gives the ash back."),
    "saline_de_basalte": (
        "Saline de basalte : posez-la au bord de la Mer écarlate, une source d'eau de mer contre l'un de ses côtés. Clic droit pour la remplir ; l'eau sèche en 3 étapes de 100 s sous le ciel ouvert (couverte, elle attend)."
        "|Clic droit quand le sel est sec : 2 sels écarlates.",
        "Basalt Salt Pan: set it by the Scarlet Sea, a sea water source against one of its sides. Right-click to fill it; the water dries in 3 stages of 100 s under the open sky (covered, it waits)."
        "|Right-click when the salt is dry: 2 scarlet salt."),
    "fumoir_de_campagne": (
        "Fumoir de campagne : un fumoir à trois cases. Viande de Tusker crue en haut, scorie vitrifiée en dessous (son seul combustible : une scorie par pièce). En 10 s, la viande de Tusker fumée.",
        "Field Smoker: a three-slot smoker. Raw Tusker meat on top, vitrified slag below (its only fuel: one slag a piece). In 10 s, smoked Tusker meat."),
    "scorie_vitrifiee": (
        "Scorie vitrifiée : sortie du bac à scories. Le combustible du fumoir de campagne (une pièce par scorie) ; elle ne brûle dans aucun autre four.",
        "Vitrified Slag: out of the slag tray. The field smoker's fuel (one piece per slag); it burns in no other furnace."),
    "sel_ecarlate": (
        "Sel écarlate : séché dans la saline de basalte. Pour la ration de siège (avec une prise crue de la Mer écarlate) et le filet salé (avec une prise cuite).",
        "Scarlet Salt: dried in the basalt salt pan. For the siege ration (with a raw catch of the Scarlet Sea) and the salted fillet (with a cooked catch)."),
    "ration_de_siege": (
        "Ration de siège : une prise crue de la Mer écarlate et un sel écarlate. La nourriture des Tuskers de Korvath."
        "|Donnée à la main à un Tusker qui ne charge pas, elle le calme envers vous : il quitte sa patrouille, ne vous attaque plus, ne s'en prend plus à personne à vue (il répond seulement à qui le frappe) et se mène en laisse."
        "|Un Tusker calmé qui mange une ration (à la main, ou posée dans son enclos à 8 blocs) est prêt à se reproduire 30 s ; deux ensemble donnent un petit. Donnée à un petit, elle lui fait gagner 10 % du temps de croissance restant.",
        "Siege Ration: a raw catch of the Scarlet Sea and a scarlet salt. The food of Korvath's Tuskers."
        "|Given by hand to a Tusker that is not charging, it calms it toward you: it leaves its patrol, no longer attacks you, no longer goes for anyone on sight (it only answers whoever strikes it) and can be led on a lead."
        "|A calmed Tusker that eats a ration (by hand, or lying in its pen within 8 blocks) is ready to breed for 30 s; two together give a young. Given to a young, it saves 10 % of the growth time left."),
    "filet_sale": (
        "Filet salé : une prise cuite de la Mer écarlate et un sel écarlate. Nourrit 8 et donne Absorption pendant 30 s.",
        "Salted Fillet: a cooked catch of the Scarlet Sea and a scarlet salt. Feeds 8 and gives Absorption for 30 s."),
    "viande_de_tusker_fumee": (
        "Viande de Tusker fumée : seulement au fumoir de campagne. Nourrit 11 (porc cuit : 8) et donne Résistance I pendant 60 s.",
        "Smoked Tusker Meat: only from the field smoker. Feeds 11 (cooked pork: 8) and gives Resistance I for 60 s."),
    "gobie_des_scories_cru": (
        "Gobie des scories : le poisson des grèves (65 % des prises sur la grève, 15 % au chenal, 10 % sur le fond, 5 % à l'évent). Cru, nourrit 3." + _SPOTS_FR,
        "Slag Goby: the fish of the shores (65 % of the catches on the shore, 15 % in the channel, 10 % on the floor, 5 % at a vent). Raw, feeds 3." + _SPOTS_EN),
    "hareng_de_braise_cru": (
        "Hareng de braise : le poisson du chenal chaud (65 % des prises au chenal, 45 % à l'évent, 30 % sur le fond, 25 % sur la grève). Cru, nourrit 3." + _SPOTS_FR,
        "Ember Herring: the fish of the warm channel (65 % of the catches in the channel, 45 % at a vent, 30 % on the floor, 25 % on the shore). Raw, feeds 3." + _SPOTS_EN),
    "raie_des_cendres_cru": (
        "Raie des cendres : le poisson des fonds de basalte (60 % des prises sur le fond, 38 % à l'évent, 20 % au chenal, 10 % sur la grève). Crue, nourrit 3." + _SPOTS_FR,
        "Ash Ray: the fish of the basalt floors (60 % of the catches on the floor, 38 % at a vent, 20 % in the channel, 10 % on the shore). Raw, feeds 3." + _SPOTS_EN),
    "anguille_des_events_cru": (
        "Anguille des évents : rare, seulement près des évents (12 % des prises à l'évent). Crue, nourrit 4." + _SPOTS_FR,
        "Vent Eel: rare, only by the vents (12 % of the catches at a vent). Raw, feeds 4." + _SPOTS_EN),
    "gobie_des_scories_cuit": (
        "Gobie des scories cuit : nourrit 6 (morue cuite : 5) et donne Résistance au feu pendant 15 s.",
        "Cooked Slag Goby: feeds 6 (cooked cod: 5) and gives Fire Resistance for 15 s."),
    "hareng_de_braise_cuit": (
        "Hareng de braise cuit : nourrit 7 et donne Résistance au feu pendant 30 s.",
        "Cooked Ember Herring: feeds 7 and gives Fire Resistance for 30 s."),
    "raie_des_cendres_cuit": (
        "Raie des cendres cuite : nourrit 7 et donne Résistance I pendant 20 s.",
        "Cooked Ash Ray: feeds 7 and gives Resistance I for 20 s."),
    "anguille_des_events_cuit": (
        "Anguille des évents cuite : nourrit 9 et donne Résistance au feu pendant 90 s.",
        "Cooked Vent Eel: feeds 9 and gives Fire Resistance for 90 s."),
})

# ---- v2.27.0 - Alexandre 13/12: the Legion from its eggs only for now; the wildlife's rates, behaviours and uses; the
# places of death and their Charognards; the Drake's nest; the Scarlet Sea's glowing life
_EGG_ONLY_FR = "|Pour l'instant, seulement par son œuf : les apparitions naturelles de la Légion viendront plus tard."
_EGG_ONLY_EN = "|For now, only from its egg: the Legion's natural appearances will come later."
NAMES.update({
    "block.behemothmoon.squelette_humain": ("Squelette humain", "Human Skeleton"),
    "block.behemothmoon.carcasse_de_bete": ("Carcasse de bête", "Beast Carcass"),
    "block.behemothmoon.ossements": ("Ossements", "Scattered Bones"),
    "block.behemothmoon.corail_de_braise": ("Corail de braise", "Ember Coral"),
    "block.behemothmoon.anemone_de_braise": ("Anémone de braise", "Ember Anemone"),
    "block.behemothmoon.roche_de_braise": ("Roche de braise", "Ember Rock"),
    "effect.behemothmoon.toile_collante": ("Toile collante", "Sticky Web"),
    "entity.behemothmoon.toile_de_tarantule": ("Toile de tarantule", "Tarantula Web"),
    "behemothmoon.locate.drake.found": ("Nid d'un Drake de Vesh : %s, à %s blocs (%s)", "A Drake of Vesh's nest: %s, %s blocks away (%s)"),
    "behemothmoon.locate.drake.none": ("Aucun nid à moins de 1 000 blocs.", "No nest within 1,000 blocks."),
    "behemothmoon.locate.drake.home": ("le Drake est dans les parages", "the Drake is about"),
    "behemothmoon.locate.drake.away": ("pas de Drake en vue", "no Drake about"),
    "behemothmoon.locate.drake.unknown": ("zone pas encore chargée", "area not loaded yet"),
})
_REMAINS_FR = ("|On les trouve sur les Terres écarlates, là où quelque chose est mort (un corps, parfois deux, et des os autour), et dans le nid du Drake de Vesh. "
               "Les Charognards écarlates tournent au-dessus puis viennent les picorer : des Charognards qui tournent dans le ciel signalent des restes en dessous."
               "|Décor qu'on traverse ; se pose comme un bloc.")
_REMAINS_EN = ("|They lie on the Scarlet Wastes where something died (a body, sometimes two, and bones around), and in the Drake of Vesh's nest. "
               "The Scarlet Scavengers circle above them, then come down to peck at them: Scavengers circling in the sky tell of remains below."
               "|Decor one walks through; can be placed like a block.")
JEI.update({
    "squelette_humain": ("Squelette humain : les restes d'un homme tombé sur les Terres écarlates. Cassé, il donne 3 à 6 os." + _REMAINS_FR,
                         "Human Skeleton: the remains of a man fallen on the Scarlet Wastes. Broken, it gives 3 to 6 bones." + _REMAINS_EN),
    "carcasse_de_bete": ("Carcasse de bête : la carcasse d'une grande bête. Cassée, elle donne 5 à 9 os." + _REMAINS_FR,
                         "Beast Carcass: the carcass of a great beast. Broken, it gives 5 to 9 bones." + _REMAINS_EN),
    "ossements": ("Ossements : des os épars autour des corps. Cassés, ils donnent 2 à 4 os." + _REMAINS_FR,
                  "Scattered Bones: bones strewn around the bodies. Broken, they give 2 to 4 bones." + _REMAINS_EN),
    "corail_de_braise": (
        "Corail de braise : un corail rouge qui luit (lumière 10) sur le fond de la Mer écarlate, en massifs avec les anémones de braise. Se récolte aux cisailles ; se replante sous l'eau.",
        "Ember Coral: a red coral that glows (light 10) on the floor of the Scarlet Sea, in beds with the ember anemones. Collected with shears; replanted under water."),
    "anemone_de_braise": (
        "Anémone de braise : une anémone rouge-orangé qui luit (lumière 12) sur le fond de la Mer écarlate. Se récolte aux cisailles ; se replante sous l'eau.",
        "Ember Anemone: a red-orange anemone that glows (light 12) on the floor of the Scarlet Sea. Collected with shears; replanted under water."),
    "roche_de_braise": (
        "Roche de braise : une roche volcanique encore chaude qui luit (lumière 9), en veines dans le fond de la Mer écarlate et en aiguilles qui s'en dressent. Sous l'eau, des bulles et des étincelles en montent. À la pioche ; se pose comme un bloc de construction lumineux.",
        "Ember Rock: a volcanic rock still hot that glows (light 9), in veins in the floor of the Scarlet Sea and in spires rising from it. Under water, bubbles and sparks rise from it. Mined with a pickaxe; a glowing building block."),
    # the wildlife
    "fauchecendre_spawn_egg": (
        "Fauchecendre : le grand prédateur sauvage des Terres écarlates (260 PV, 10 d'armure).|"
        "Il vous repère à 28 blocs. S'il ne vous a pas encore attaqué, il s'approche bas un court instant (3 s au plus), puis sprinte à 8,6 blocs/s (plus vite qu'un joueur qui sprinte) : il vous poursuit jusqu'à 80 blocs et vous cherche encore 30 s après vous avoir perdu de vue. "
        "Bond-morsure de 3,5 à 9,5 blocs (il saute sur vous), morsure et coup de griffes au contact. Esquivez le bond de côté ; un mur ou l'eau le ralentissent."
        "|Rare et seul, sur les hauteurs isolées des Terres écarlates (un dans 96 blocs)." + _FIRE_FR + "|Butin : cuir, os, viande de Tusker crue (sa proie).",
        "Ashreaper: the great wild predator of the Scarlet Wastes (260 HP, 10 armour).|"
        "It spots you at 28 blocks. If it has not attacked you yet it comes in low for a short moment (3 s at most), then sprints at 8.6 blocks/s (faster than a sprinting player): it hunts you up to 80 blocks and keeps looking for you 30 s after losing sight of you. "
        "A leaping bite from 3.5 to 9.5 blocks (it pounces on you), a bite and a claw strike up close. Dodge the leap aside; a wall or water slows it."
        "|Rare and alone, on the isolated heights of the Scarlet Wastes (one within 96 blocks)." + _FIRE_EN + "|Loot: leather, bones, raw Tusker meat (its prey)."),
    "charognard_ecarlate_spawn_egg": (
        "Charognard écarlate : un oiseau charognard, paisible (24 PV).|"
        "Il vit des restes des Terres écarlates (squelettes, carcasses, ossements) : il tourne en cercle au-dessus, se pose à côté et les picore, reste un moment puis repart tourner. Il suit aussi de loin les grands prédateurs et va aux morts récentes (il y laisse 1 ou 2 os). Il s'envole si vous approchez à 6 blocs."
        "|Utilité : des Charognards qui tournent dans le ciel signalent des restes en dessous (des os à ramasser) ; ses plumes servent aux flèches."
        "|Seulement au-dessus des lieux de mort : 2 ou 3 par site, à 24-64 blocs de vous, 4 au plus dans 128 blocs." + _FIRE_FR + "|Butin : plumes, os.",
        "Scarlet Scavenger: a carrion bird, peaceful (24 HP).|"
        "It lives on the remains of the Scarlet Wastes (skeletons, carcasses, bones): it circles above them, lands beside them and pecks at them, stays a while then goes back to circling. It also follows the great predators from afar and goes to fresh deaths (leaving 1 or 2 bones there). It flies off if you come within 6 blocks."
        "|Use: Scavengers circling in the sky tell of remains below (bones to collect); their feathers make arrows."
        "|Only over the places of death: 2 or 3 by a site, 24 to 64 blocks from you, at most 4 within 128 blocks." + _FIRE_EN + "|Loot: feathers, bones."),
    "detritivore_volcanique_spawn_egg": (
        "Détritivore volcanique : un petit fouisseur à six pattes, paisible (30 PV).|"
        "Il fouille les restes laissés au sol (nourriture, os, chair) et les fait disparaître ; toutes les trois bouchées, il laisse de la poudre d'os. En danger, il s'enfouit dans la cendre : seuls ses yeux dépassent, puis il ressort quand tout est calme."
        "|Utilité : il nettoie les objets abandonnés et donne de la poudre d'os (engrais)."
        "|1 ou 2 près du magma écarlate et des sites volcaniques des Terres écarlates, 4 au plus dans 48 blocs." + _FIRE_FR + "|Butin : poudre d'os.",
        "Volcanic Detritivore: a small six-legged digger, peaceful (30 HP).|"
        "It digs through the remains left on the ground (food, bones, flesh) and makes them go; every third bite it leaves bone meal. In danger it buries itself in the ash: only its eyes show, and it comes out when all is calm."
        "|Use: it cleans up abandoned items and gives bone meal (fertiliser)."
        "|1 or 2 by the scarlet magma and the volcanic sites of the Scarlet Wastes, at most 4 within 48 blocks." + _FIRE_EN + "|Loot: bone meal."),
    "drake_de_vesh_spawn_egg": (
        "Drake de Vesh : la grande créature volante de la région écarlate (700 PV, 16 d'armure). On ne le monte pas.|"
        "Son nid : au sommet le plus haut des Terres écarlates de son territoire (un territoire de 320 × 320 blocs, aussi rare que le Dragon de jade). Une corniche de roche calcinée, une grande coupe de troncs calcinés entrecroisés, un lit de cendre écarlate jonché de restes, et un coffre de ce qu'il a rapporté (or, sanguinite, os, parfois une pièce d'équipement en sanguinite). /behemothmoon locate drake donne les trois nids les plus proches."
        "|Il ne dort pas sur son nid : il s'y repose un moment, puis fait ses rondes en vol au-dessus de son territoire (48 à 80 blocs du nid), se pose sur une hauteur pour surveiller, puis rentre. Quiconque approche à 20 blocs de son nid est attaqué ; ailleurs, il vous voit à 48 blocs."
        "|Au sol : morsure, coup de queue sur les côtés et derrière, souffle de feu. En vol : il tourne autour de vous, souffle un jet de feu de 20 blocs qui enflamme le sol, crache des boules de feu visées là où vous allez (elles laissent de la vraie lave si les règles du monde le permettent), mord, et la Chasse : un plongeon sur vous avec une onde de choc."
        + _FIRE_FR + "|Butin : os, sanguinite brute, pépites de sanguinite ; le coffre du nid.",
        "Drake of Vesh: the great flyer of the scarlet region (700 HP, 16 armour). It cannot be ridden.|"
        "Its nest: on the highest summit of the Scarlet Wastes of its territory (a territory of 320 × 320 blocks, as rare as the Jade Dragon). A ledge of scorched rock, a great bowl of crossed charred trunks, a bed of scarlet ash strewn with remains, and a chest of what it brought back (gold, sanguinite, bones, sometimes a piece of sanguinite gear). /behemothmoon locate drake gives the three nearest nests."
        "|It does not sleep on its nest: it rests there a while, then flies its rounds over its territory (48 to 80 blocks from the nest), lands on a height to watch, then goes home. Whoever comes within 20 blocks of its nest is attacked; elsewhere it sees you at 48 blocks."
        "|On the ground: bite, tail sweep on the sides and behind, fire breath. In the air: it wheels around you, breathes a 20-block jet of fire that sets the ground alight, spits fireballs aimed where you are going (they leave real lava if the world rules allow it), bites, and the Hunt: a dive onto you with a shock wave."
        + _FIRE_EN + "|Loot: bones, raw sanguinite, sanguinite nuggets; the nest's chest."),
    "prionosuchus_des_greves_spawn_egg": (
        "Prionosuchus des grèves : un grand amphibien des rives de la Mer écarlate (120 PV).|"
        "Il se chauffe sur la roche au bord de l'eau, change de place le long de la rive, part nager un moment puis revient sur la berge. Dérangé (à 7 blocs, sans être accroupi), il file vers l'eau, plonge et s'éloigne en nageant. Frappé, il mord fort."
        "|Sur les rives de la Mer écarlate, 1 ou 2, 3 au plus dans 64 blocs." + _FIRE_FR + "|Butin : cuir, viande de Tusker crue.",
        "Shore Prionosuchus: a great amphibian of the Scarlet Sea's shores (120 HP).|"
        "It basks on the rock by the water, shifts its place along the bank, goes for a swim and comes back to the shore. Disturbed (within 7 blocks, not sneaking), it rushes to the water, dives and swims away. Struck, it bites hard."
        "|On the shores of the Scarlet Sea, 1 or 2, at most 3 within 64 blocks." + _FIRE_EN + "|Loot: leather, raw Tusker meat."),
    "tarantule_des_failles_spawn_egg": (
        "Tarantule des failles : le prédateur des grottes sèches sous les Terres écarlates (140 PV).|"
        "Elle ne voit pas : elle sent les vibrations de vos pas à 10 blocs et avance vers elles. Arrêtez-vous ou avancez accroupi : elle se fige, puis repart au prochain pas. Morsure de près, bond-morsure à quelques blocs. Elle chasse aussi les Geckos."
        "|De 5 à 14 blocs, elle lève ses deux pattes avant et vous lance deux toiles : touché, vous êtes ralenti de 40 % pendant 4 s (Toile collante), le temps qu'elle vous rejoigne. Esquivez-les de côté ou mettez un obstacle entre vous."
        "|Dans les grottes des Terres écarlates, loin de l'eau." + _FIRE_FR + "|Butin : fil, yeux d'araignée.",
        "Rift Tarantula: the predator of the dry caves under the Scarlet Wastes (140 HP).|"
        "It does not see: it feels the vibrations of your steps within 10 blocks and goes toward them. Stop or sneak: it freezes, then moves again at the next step. A bite up close, a leaping bite from a few blocks. It hunts the Geckos too."
        "|From 5 to 14 blocks it raises its two front legs and throws two webs at you: hit, you are slowed by 40 % for 4 s (Sticky Web), long enough for it to reach you. Dodge them aside or put an obstacle between you."
        "|In the caves of the Scarlet Wastes, away from water." + _FIRE_EN + "|Loot: string, spider eyes."),
    "lava_golem_spawn_egg": (
        "Lava Golem : un élémentaire de basalte et de lave (300 PV, 18 d'armure, insensible au recul).|"
        "Il dort en boule dans un renfoncement près d'un lac de lave. Un bloc miné à 12 blocs, un sprint à 7, un combat à 9 blocs ou un coup reçu le réveillent ; approchez à pas normaux ou accroupi pour passer."
        "|Réveillé, il rugit : le sol tremble (à 20 blocs), la poussière tombe de la voûte et il crache du feu. Puis il vous poursuit (4,3 blocs/s), crache un jet de feu de 3,5 à 10 blocs, frappe d'un revers et écrase des deux poings (le sol tremble), et arrache d'un coup tout un pan de roche pour vous rejoindre derrière un mur (si les règles du monde le permettent)."
        "|Celui qui l'a réveillé ou combattu, il ne le lâche plus : il le traque partout dans la dimension, même de loin, et ne se rendort pas. Seule issue : le tuer."
        "|Dans les grottes des Terres écarlates, près de la lave." + _FIRE_FR + "|Butin : basalte, magma, charbon lunaire.",
        "Lava Golem: an elemental of basalt and lava (300 HP, 18 armour, no knockback).|"
        "It sleeps curled up in a recess by a lava lake. A block mined within 12 blocks, a sprint within 7, a fight within 9 blocks or a hit wake it; walk normally or sneak to pass by."
        "|Awake, it roars: the ground shakes (within 20 blocks), dust falls from the vault and it spits fire. Then it hunts you (4.3 blocks/s), spits a jet of fire from 3.5 to 10 blocks, strikes with a backhand and crushes with both fists (the ground shakes), and tears a whole slab of rock at once to reach you behind a wall (if the world rules allow it)."
        "|Whoever woke it or fought it, it never lets go: it tracks him anywhere in the dimension, even from afar, and does not go back to sleep. The only way out: kill it."
        "|In the caves of the Scarlet Wastes, by the lava." + _FIRE_EN + "|Loot: basalt, magma, lunar coal."),
    "roussette_des_fumerolles_spawn_egg": (
        "Roussette des fumerolles : une chauve-souris paisible (10 PV).|"
        "Elle dort suspendue sous les voûtes, en colonie de 3 à 5. Dérangée, elle s'envole avec toute la colonie, tourne dans la grotte puis s'accroche sous une autre voûte."
        "|Utilité : une colonie signale la lave et les fumerolles toutes proches ; la suivre mène souvent vers les passages en hauteur."
        "|Sous les voûtes des grottes de la région écarlate." + _FIRE_FR + "|Butin : poudre d'os (son guano), parfois une membrane de phantom.",
        "Fumarole Bat: a peaceful bat (10 HP).|"
        "It sleeps hanging under the vaults, in colonies of 3 to 5. Disturbed, it flies off with the whole colony, circles the cave and grips another vault."
        "|Use: a colony tells of lava and fumaroles close by; following it often leads to the higher passages."
        "|Under the vaults of the scarlet region's caves." + _FIRE_EN + "|Loot: bone meal (its guano), sometimes a phantom membrane."),
    "gecko_des_lianes_spawn_egg": (
        "Gecko des lianes : un petit lézard paisible (10 PV).|"
        "Il grimpe aux parois, saute d'une liane à l'autre et file quand on l'approche. Si une Tarantule le mord à la queue, il la détache : la queue gigote 2 s et attire la Tarantule pendant qu'il fuit. Elle repousse en 2 minutes."
        "|Utilité : là où il y a des Geckos, il y a des Tarantules (et inversement) ; il donne des lianes écarlates, qu'on pose pour grimper."
        "|Près des lianes écarlates des grottes de la région écarlate." + _FIRE_FR + "|Butin : 1 ou 2 lianes écarlates.",
        "Vine Gecko: a small peaceful lizard (10 HP).|"
        "It climbs the walls, jumps from vine to vine and runs off when you come near. If a Tarantula bites its tail, it drops it: the tail wriggles for 2 s and draws the Tarantula while it flees. It grows back in 2 minutes."
        "|Use: where there are Geckos there are Tarantulas (and the other way round); it gives scarlet vines, which can be placed to climb."
        "|By the scarlet vines of the scarlet region's caves." + _FIRE_EN + "|Loot: 1 or 2 scarlet vines."),
})
# the Legion: from its eggs only for now
for _k in ("legionnaire_de_ligne_spawn_egg", "briseur_ecarlate_spawn_egg", "cavalier_de_bronze_spawn_egg", "vigie_des_cretes_spawn_egg",
           "tusker_spawn_egg", "graveur_des_sceaux_spawn_egg", "aiguilleur_de_sang_spawn_egg"):
    _fr, _en = JEI[_k]
    _fr = _fr.replace(_PATROL_FR, _EGG_ONLY_FR).replace(" Une patrouille compte 2 à 4 Légionnaires.", "").replace(
        " Une patrouille sur huit est une patrouille lourde : un Briseur et 1 ou 2 Légionnaires.", "")
    _en = _en.replace(_PATROL_EN, _EGG_ONLY_EN).replace(" A patrol is 2 to 4 Legionnaires.", "").replace(
        " One patrol in eight is a heavy patrol: a Breaker and 1 or 2 Legionnaires.", "")
    for _old_fr, _old_en in (
            ("|Il apparaît seul dans les Terres écarlates, sur une bande sèche d'au moins 3 × 6 blocs avec 4 blocs de hauteur libre ; un au plus dans 64 blocs.",
             "|It appears alone in the Scarlet Wastes, on a dry strip at least 3 × 6 blocks with 4 blocks of headroom; at most one within 64 blocks."),
            ("|Elle apparaît sur un rebord des Terres écarlates qui domine un passage d'au moins 3 blocs, en retrait du vide ; une au plus dans 64 blocs.",
             "|It appears on a ledge of the Scarlet Wastes overlooking a passage at least 3 blocks lower, set back from the drop; at most one within 64 blocks."),
            ("|Il accompagne une patrouille sur cinq dans les Terres écarlates (les convois de Korvath).",
             "|It goes with one patrol in five in the Scarlet Wastes (Korvath's convoys)."),
            ("|Il marche avec une patrouille sur quatre, ou avec l'Aiguilleur de sang.", "|It walks with one patrol in four, or with the Blood Needler."),
            ("|Il marche avec une patrouille sur quatre, ou avec le Graveur des sceaux.", "|It walks with one patrol in four, or with the Seal Engraver.")):
        if _old_fr in _fr:
            _fr = _fr.replace(_old_fr, _EGG_ONLY_FR)
            _en = _en.replace(_old_en, _EGG_ONLY_EN)
    JEI[_k] = (_fr, _en)
_fr, _en = JEI["cavalier_de_bronze_spawn_egg"]
JEI["cavalier_de_bronze_spawn_egg"] = (
    _fr.replace("et charge quand il a une voie dégagée, sèche et assez large : sa lance ne touche qu'une fois par passage.",
                "et charge (de 6 à 16 blocs) quand il a une voie dégagée, sèche et assez large : une longue charge d'environ 16 blocs qui tourne pour vous suivre si vous vous écartez ; sa lance ne touche qu'une fois par passage. Après une charge manquée, il fait volte-face et revient sur vous.")
       .replace("et le tusker", "et le tusker"),
    _en.replace("and charges when it has a clear, dry, wide enough lane: its lance strikes once per pass.",
                "and charges (from 6 to 16 blocks) when it has a clear, dry, wide enough lane: a long charge of about 16 blocks that turns to follow you if you step aside; its lance strikes once per pass. After a missed charge it wheels round and comes back at you."))
_fr, _en = JEI["tusker_spawn_egg"]
JEI["tusker_spawn_egg"] = (
    _fr.replace("puis charge sur environ 5,5 blocs", "puis charge (de 4 à 12 blocs) sur environ 10 blocs en infléchissant sa course vers vous").replace("(6 s entre deux charges)", "(5 s entre deux charges)"),
    _en.replace("and charges about 5.5 blocks", "and charges (from 4 to 12 blocks) about 10 blocks, bending its run toward you").replace("(6 s between charges)", "(5 s between charges)"))
_fr, _en = JEI["graveur_des_sceaux_spawn_egg"]
JEI["graveur_des_sceaux_spawn_egg"] = (
    _fr.replace("et renforce un allié qui se bat (force, résistance, soins).",
                "et renforce un allié qui se bat (force, résistance, soins). Frappé au corps à corps, une fois sur trois il libère un sceau de sang qui vous projette en arrière comme une explosion (et vous blesse)."),
    _en.replace("and reinforces a fighting ally (strength, resistance, healing).",
                "and reinforces a fighting ally (strength, resistance, healing). Struck in melee, one time in three it releases a seal of blood that throws you back like an explosion (and hurts you)."))

# ---- v2.28.0 - Alexandre 14/12: the fumoir redone (five pieces at once, any fuel, salt), the slag and the salt given a
# use, the ember rock redrawn, the Mosasaure's eyes, the Drake (its sleep, its shadow), the Tarantula on the walls
NAMES.update({
    "behemothmoon.fumoir.sel": ("Sel écarlate : sale ce qui sort (un sel pour 4 pièces)", "Scarlet salt: salts what comes out (one salt for 4 pieces)"),
    "behemothmoon.fumoir.combustible": ("Combustible : charbon, bois, scorie vitrifiée…", "Fuel: coal, wood, vitrified slag…"),
    "behemothmoon.sale": ("Salé : +2 faim, +2 saturation, effet 1,5 fois plus long", "Salted: +2 hunger, +2 saturation, effect half as long again"),
})
JEI.update({
    "fumoir_de_campagne": (
        "Fumoir de campagne : il fume cinq pièces à la fois pour le prix d'une. Cinq crochets en haut : tout ce qui est cru et se fume (viandes, poissons, viande de Tusker…), pas de minerai ; leurs cinq sorties en dessous. "
        "Un seul combustible à gauche (charbon, bois, scorie vitrifiée…) : il brûle comme dans un four, que le fumoir fume une pièce ou cinq. La viande de Tusker y devient de la viande de Tusker fumée, les autres ce qu'en ferait un fumoir."
        "|À droite, le sel écarlate : tant qu'il y en a, ce qui sort est salé (un sel pour 4 pièces) : +2 faim, +2 saturation, et son effet dure 1,5 fois plus longtemps."
        "|On voit les pièces pendues dans le fumoir, qui foncent en fumant ; la porte s'ouvre quand on regarde dedans (accroupi, main vide : clic droit pour la laisser ouverte ou la refermer) ; braises et fumée quand il travaille. Les entonnoirs : par le haut les crochets, par les côtés le combustible et le sel, par le bas les sorties.",
        "Field Smoker: it smokes five pieces at once for the price of one. Five hooks on top: anything raw that smokes (meat, fish, Tusker meat…), no ore; their five outputs below. "
        "One fuel on the left (coal, wood, vitrified slag…): it burns as in a furnace, whether the smoker smokes one piece or five. Tusker meat becomes smoked Tusker meat in it, the rest what a smoker would make of it."
        "|On the right, the scarlet salt: as long as there is some, what comes out is salted (one salt for 4 pieces): +2 hunger, +2 saturation, and its effect lasts half as long again."
        "|The pieces hang inside and darken as they smoke; the door opens while someone looks in (crouched, bare-handed: right-click to leave it open or shut it); embers and smoke while it works. Hoppers: from the top the hooks, from the sides the fuel and the salt, from below the outputs."),
    "scorie_vitrifiee": (
        "Scorie vitrifiée : sortie du bac à scories. Un combustible qui dure : 2 400 ticks (12 cuissons, une fois et demie le charbon) dans un four, un fumoir ou le fumoir de campagne. Elle servira aussi aux ateliers de la Légion.",
        "Vitrified Slag: out of the slag tray. A long-lasting fuel: 2,400 ticks (12 smeltings, one and a half coal) in a furnace, a smoker or the field smoker. It will also serve the Legion's workshops."),
    "sel_ecarlate": (
        "Sel écarlate : séché dans la saline de basalte. Pour la ration de siège (avec une prise crue de la Mer écarlate), le filet salé (avec une prise cuite), "
        "et dans le fumoir de campagne : ce qu'il fume sort salé (+2 faim, +2 saturation, effet 1,5 fois plus long ; un sel pour 4 pièces).",
        "Scarlet Salt: dried in the basalt salt pan. For the siege ration (with a raw catch of the Scarlet Sea), the salted fillet (with a cooked catch), "
        "and in the field smoker: what it smokes comes out salted (+2 hunger, +2 saturation, effect half as long again; one salt for 4 pieces)."),
    "roche_de_braise": (
        "Roche de braise : une pierre ponce grise, poreuse, où des braises luisent dans les trous et respirent (lumière 9) ; en veines dans le fond de la Mer écarlate et en aiguilles qui s'en dressent. Sous l'eau, des bulles et des étincelles en montent. À la pioche ; un bloc de construction lumineux.",
        "Ember Rock: a grey, porous pumice whose holes hold glowing, breathing embers (light 9); in veins in the floor of the Scarlet Sea and in spires rising from it. Under water, bubbles and sparks rise from it. Mined with a pickaxe; a glowing building block."),
})
for _k, _fr, _en in (
        ("mosasaure_des_gouffres_spawn_egg", "|Ses yeux brillent d'un rouge écarlate dans le noir. Il croise sans cesse en pleine eau, loin du fond.",
         "|Its eyes glow a bright scarlet in the dark. It cruises without rest in open water, clear of the floor."),
        ("tarantule_des_failles_spawn_egg", "|Elle grimpe aux parois comme une araignée, et court à 5,8 blocs/s.",
         "|It climbs the walls like a spider, and runs at 5.8 blocks/s."),
        ("fauchecendre_spawn_egg", "|Il court à 11 blocs/s : même en sautant en sprint, on ne le distance pas.",
         "|It runs at 11 blocks/s: even sprint-jumping, one does not outrun it."),
        ("drake_de_vesh_spawn_egg", "|La nuit, il dort couché sur son nid (de jour, parfois une sieste) : approchez accroupi pour ne pas le réveiller ; à pied à moins de 10 blocs, ou en courant à moins de 16, il se réveille et attaque. Il se soigne en dormant. "
         "Gravement blessé (moins de 30 %), il rompt le combat et rentre à son nid se soigner ; il ne se bat de nouveau que si on l'y suit. En vol, son ombre se dessine au sol.",
         "|At night it sleeps lying on its nest (by day, sometimes a nap): come crouching so as not to wake it; on foot within 10 blocks, or running within 16, it wakes and attacks. It mends while it sleeps. "
         "Badly hurt (under 30 %), it breaks off and flies home to mend; it fights again only if followed there. In flight, its shadow is drawn on the ground."),
        ("prionosuchus_des_greves_spawn_egg", "|Il remonte sur les berges basses ; s'il ne peut pas sortir, il repart nager et cherche une autre berge.",
         "|It climbs out onto low banks; if it cannot get out, it swims off and tries another bank.")):
    _a, _b = JEI[_k]
    JEI[_k] = (_a + _fr, _b + _en)

# ---- v2.29.0 - the end-game workshops (Alexandre's zip Behemoon-Ateliers-Claude, boards 01-02), lot 1: the three regional
# fires, the four regional anvils (the Eclipsy anvil became the Heliorite anvil, 14/12), the tempering press, its plates
NAMES.update({
    "block.behemothmoon.feu_val": ("Feu du Val", "Vale Fire"),
    "block.behemothmoon.feu_croissants": ("Feu des Croissants", "Crescents' Fire"),
    "block.behemothmoon.feu_legion": ("Feu de la Légion", "Legion Fire"),
    "block.behemothmoon.enclume_selenite": ("Enclume de sélénite", "Selenite Anvil"),
    "block.behemothmoon.enclume_argent_lunaire": ("Enclume d'argent lunaire", "Lunar Silver Anvil"),
    "block.behemothmoon.enclume_sanguinite": ("Enclume de sanguinite", "Sanguinite Anvil"),
    "block.behemothmoon.enclume_heliorite": ("Enclume d'héliorite", "Heliorite Anvil"),
    "block.behemothmoon.presse_trempe": ("Presse de trempe", "Tempering Press"),
    "item.behemothmoon.ecaille_de_vesh": ("Écaille de Vesh", "Vesh Scale"),
    "item.behemothmoon.coeur_de_lava_golem": ("Cœur de Lava Golem", "Lava Golem Heart"),
    "item.behemothmoon.fragment_de_basalte": ("Fragment de basalte", "Basalt Fragment"),
    "item.behemothmoon.plaque_trempe_1": ("Plaque de sanguinite comprimée", "Compressed Sanguinite Plate"),
    "item.behemothmoon.plaque_trempe_2": ("Plaque de sanguinite renforcée", "Reinforced Sanguinite Plate"),
    "item.behemothmoon.plaque_trempe_3": ("Plaque au cœur volcanique", "Volcanic Heart Plate"),
    "item.behemothmoon.plaque_trempe_4": ("Plaque d'héliorite", "Heliorite Plate"),
    "behemothmoon.feu.plein": ("Réserve pleine : %s / %s repas", "Store full: %s / %s meals"),
    "behemothmoon.feu.charge": ("Feu chargé : %s / %s repas", "Fire charged: %s / %s meals"),
    "behemothmoon.feu.complet": ("Plus de place sur le feu", "No room left on the fire"),
    "behemothmoon.feu.etat": ("Charge : %s / %s repas · %s en cuisson", "Charge: %s / %s meals · %s cooking"),
    "behemothmoon.feu.marque.val": ("Cuit au feu du Val : Régénération II 10 s", "Cooked on a Vale fire: Regeneration II 10 s"),
    "behemothmoon.feu.marque.croissants": ("Cuit au feu des Croissants : Vision nocturne et Respiration aquatique 3 min", "Cooked on a Crescents' fire: Night Vision and Water Breathing 3 min"),
    "behemothmoon.feu.marque.legion": ("Cuit au feu de la Légion : Résistance au feu 3 min", "Cooked on a Legion fire: Fire Resistance 3 min"),
    "behemothmoon.feu.info.val": ("6 places, deux fois plus vite · Régénération I à 8 blocs hors combat · chargé au pollen de jade", "6 places, twice as fast · Regeneration I within 8 blocks out of combat · charged with jade pollen"),
    "behemothmoon.feu.info.croissants": ("6 places, deux fois plus vite · Vision nocturne à 10 blocs · chargé à l'argent lunaire", "6 places, twice as fast · Night Vision within 10 blocks · charged with lunar silver"),
    "behemothmoon.feu.info.legion": ("8 places, quatre fois plus vite · Résistance au feu à 8 blocs · chargé à la sanguinite", "8 places, four times as fast · Fire Resistance within 8 blocks · charged with sanguinite"),
    "behemothmoon.enclume.selenite": ("Moitié des niveaux et des matériaux · renommer seul gratuit · dure 3 fois plus", "Half the levels and materials · renaming alone free · lasts 3 times longer"),
    "behemothmoon.enclume.argent": ("1 lingot d'argent lunaire remet la pénalité de travaux à zéro · dure 5 fois plus", "1 lunar silver ingot resets the work penalty · lasts 5 times longer"),
    "behemothmoon.enclume.sanguinite": ("Trempes I à III et spécialisation · dure 3 fois plus", "Tempering I to III and specialization · lasts 3 times longer"),
    "behemothmoon.enclume.heliorite": ("Tout à la fois : coût ×0,25, sans usure, sans plafond, trempe IV", "All at once: cost ×0.25, no wear, no cap, tempering IV"),
    "behemothmoon.enclume.usure.1": ("Ébréchée", "Chipped"),
    "behemothmoon.enclume.usure.2": ("Endommagée", "Damaged"),
    "behemothmoon.enclume.gratuit": ("Renommer : gratuit", "Renaming: free"),
    "behemothmoon.enclume.remise": ("Remise à zéro : %s", "Reset: %s"),
    "behemothmoon.enclume.trempe": ("Trempe : %s", "Tempering: %s"),
    "behemothmoon.presse.chaude": ("Chaleur : la lave en dessous chauffe la presse", "Heat: the lava below heats the press"),
    "behemothmoon.presse.froide": ("Pas de chaleur : posez la presse au-dessus d'une source de lave ou de Magma écarlate", "No heat: set the press above a lava source or Scarlet Magma"),
    "behemothmoon.trempe.plaque": ("Trempe %s · durabilité %s · %s niveaux", "Tempering %s · durability %s · %s levels"),
    "behemothmoon.trempe.plaque.spec": ("Donne aussi la spécialisation de la pièce", "Also gives the piece's specialization"),
    "behemothmoon.trempe.plaque.enclume": ("S'applique à l'enclume de sanguinite ou d'héliorite", "Applied at a Sanguinite or Heliorite anvil"),
    "behemothmoon.trempe.plaque.heliorite": ("S'applique à l'enclume d'héliorite", "Applied at the Heliorite anvil"),
    "behemothmoon.trempe.facteur.1": ("×1,25", "×1.25"),
    "behemothmoon.trempe.facteur.2": ("×1,5", "×1.5"),
    "behemothmoon.trempe.facteur.3": ("×2", "×2"),
    "behemothmoon.trempe.facteur.4": ("×2,5", "×2.5"),
    "behemothmoon.trempe.rang": ("Trempe %s · durabilité %s", "Tempering %s · durability %s"),
    "behemothmoon.trempe.spec.epee": ("Spécialisation : +%s %% de dégâts", "Specialization: +%s%% damage"),
    "behemothmoon.trempe.spec.hache": ("Spécialisation : +%s %% de dégâts", "Specialization: +%s%% damage"),
    "behemothmoon.trempe.spec.pioche": ("Spécialisation : +%s %% de vitesse de minage", "Specialization: +%s%% mining speed"),
    "behemothmoon.trempe.spec.armure": ("Spécialisation : +%s %% de robustesse", "Specialization: +%s%% toughness"),
    "behemothmoon.trempe.spec.arc": ("Spécialisation : +%s %% de dégâts des flèches", "Specialization: +%s%% arrow damage"),
    "behemothmoon.trempe.spec.bouclier": ("Spécialisation : désactivé %s %% moins longtemps", "Specialization: disabled %s%% shorter"),
})
_FIRE_FR = ("Clic droit avec un aliment qui se cuit au feu de camp : il prend une place libre. Main vide : on reprend une portion cuite (elle reste sur le feu jusque-là). "
            "Tous les aliments posés se voient.|Charge : %s. Une unité = 8 repas, réserve de 32 au plus. Chaque portion cuite tant qu'il reste de la charge en dépense une et porte la marque du feu : "
            "mangée, elle donne %s. À zéro, le feu cuit comme un feu normal ; les portions marquées ne s'empilent pas avec les autres.|Éteint à l'eau (seau) ou à la pelle, rallumé au briquet ou à la boule de feu. "
            "Éteint : pas de cuisson, d'aura, de lumière ni de bruit. Brûle qui marche dessus, comme un feu de camp.")
_FIRE_EN = ("Right-click with a food that cooks on a campfire: it takes a free place. Bare-handed: take back a cooked portion (it stays on the fire until then). "
            "Every food on it shows.|Charge: %s. One unit = 8 meals, 32 in store at most. Each portion cooked while charged spends one and bears the fire's mark: "
            "eaten, it gives %s. At zero the fire cooks as a plain one; marked portions do not stack with others.|Put out with water (bucket) or a shovel, lit again with a flint and steel or a fire charge. "
            "Put out: no cooking, aura, light nor sound. Burns whoever walks on it, as a campfire.")
JEI.update({
    "feu_val": ("Feu du Val : 6 places, cuit deux fois plus vite qu'un feu de camp. Aura (8 blocs) : Régénération I à qui n'a ni donné ni reçu de coup depuis 10 s. "
                "Recette : 3 bûches de jade, 3 bâtons, 1 pollen de jade.|" + _FIRE_FR % ("pollen de jade", "Régénération II 10 s"),
                "Vale Fire: 6 places, cooks twice as fast as a campfire. Aura (8 blocks): Regeneration I to whoever has neither dealt nor taken a blow for 10 s. "
                "Recipe: 3 jade logs, 3 sticks, 1 jade pollen.|" + _FIRE_EN % ("jade pollen", "Regeneration II 10 s")),
    "feu_croissants": ("Feu des Croissants : 6 places, cuit deux fois plus vite qu'un feu de camp. Aura (10 blocs) : Vision nocturne, renouvelée assez tôt pour ne jamais clignoter. "
                       "Recette : 3 bûches de bois-croissant, 3 bâtons, 1 lingot d'argent lunaire.|" + _FIRE_FR % ("lingot d'argent lunaire", "Vision nocturne et Respiration aquatique 3 min"),
                       "Crescents' Fire: 6 places, cooks twice as fast as a campfire. Aura (10 blocks): Night Vision, renewed early enough never to flicker. "
                       "Recipe: 3 crescent logs, 3 sticks, 1 lunar silver ingot.|" + _FIRE_EN % ("lunar silver ingot", "Night Vision and Water Breathing 3 min")),
    "feu_legion": ("Feu de la Légion : 8 places, cuit quatre fois plus vite qu'un feu de camp. Aura (8 blocs) : Résistance au feu. "
                   "Recette : 3 bûches calcinées, 3 bâtons, 1 lingot de sanguinite.|" + _FIRE_FR % ("lingot de sanguinite", "Résistance au feu 3 min"),
                   "Legion Fire: 8 places, cooks four times as fast as a campfire. Aura (8 blocks): Fire Resistance. "
                   "Recipe: 3 charred logs, 3 sticks, 1 sanguinite ingot.|" + _FIRE_EN % ("sanguinite ingot", "Fire Resistance 3 min")),
    "enclume_selenite": ("Enclume de sélénite : l'enclume de toujours (enchantements, affixes, noms… tout est gardé), à moitié prix : moitié des niveaux (arrondie au-dessus) et moitié des matériaux de réparation (au moins 1). "
                         "Renommer seul est gratuit (un nom ajouté à une combinaison ne la rend jamais gratuite).|Elle s'use trois fois moins qu'une enclume : ébréchée, puis endommagée, puis brisée. "
                         "Une enclume usée garde son usure une fois ramassée. Recette : 3 blocs de sélénite, 4 gemmes de sélénite (comme l'enclume).",
                         "Selenite Anvil: the anvil as ever (enchantments, affixes, names… all kept), at half price: half the levels (rounded up) and half the repair material (at least 1). "
                         "Renaming alone is free (a name added to a combination never makes it free).|It wears three times slower than an anvil: chipped, then damaged, then broken. "
                         "A worn anvil keeps its wear once picked up. Recipe: 3 selenite blocks, 4 selenite gems (as the anvil)."),
    "enclume_argent_lunaire": ("Enclume d'argent lunaire : l'enclume de toujours, et une action à elle : une pièce à gauche, 1 lingot d'argent lunaire à droite → la même pièce, sa pénalité de travaux remise à zéro "
                               "(chaque passage à l'enclume coûte de plus en plus cher : ici on repart du début). On voit le résultat avant de le prendre, pour 1 niveau. "
                               "Une pièce en argent lunaire abîmée est d'abord réparée par le lingot, comme d'habitude.|Elle s'use cinq fois moins qu'une enclume. "
                               "Recette : 3 blocs d'argent lunaire, 4 lingots d'argent lunaire.",
                               "Lunar Silver Anvil: the anvil as ever, and an action of its own: a piece on the left, 1 lunar silver ingot on the right → the same piece, its work penalty back to zero "
                               "(each pass at an anvil costs more and more: here it starts again). The result shows before it is taken, for 1 level. "
                               "A damaged lunar silver piece is first repaired by the ingot, as usual.|It wears five times slower than an anvil. "
                               "Recipe: 3 lunar silver blocks, 4 lunar silver ingots."),
    "enclume_sanguinite": ("Enclume de sanguinite : l'enclume de toujours, et la trempe : une pièce à gauche, une plaque de la presse de trempe à droite (I, II puis III, dans l'ordre, sans en sauter). "
                           "Trempe I : durabilité ×1,25 (8 niveaux) ; II : ×1,5 (16) ; III : ×2 (28) et une spécialisation selon la pièce.|"
                           "Spécialisation : épée +10 % de dégâts, hache +15 %, pioche +25 % de vitesse de minage, pièce d'armure +10 % de robustesse, arc et arbalète +10 % de dégâts des flèches, "
                           "bouclier désactivé 25 % moins longtemps. Refusé : les autres objets et ceux à énergie.|Elle s'use trois fois moins qu'une enclume. Recette : 3 blocs de sanguinite, 4 lingots de sanguinite.",
                           "Sanguinite Anvil: the anvil as ever, and tempering: a piece on the left, a plate from the tempering press on the right (I, II then III, in order, none skipped). "
                           "Tempering I: durability ×1.25 (8 levels); II: ×1.5 (16); III: ×2 (28) and a specialization by the piece.|"
                           "Specialization: sword +10% damage, axe +15%, pickaxe +25% mining speed, armour piece +10% toughness, bow and crossbow +10% arrow damage, "
                           "shield disabled 25% shorter. Refused: other items and those holding energy.|It wears three times slower than an anvil. Recipe: 3 sanguinite blocks, 4 sanguinite ingots."),
    "enclume_heliorite": ("Enclume d'héliorite : les trois enclumes en une. Coût en niveaux ×0,25 (arrondi au-dessus, jamais cumulé avec une autre remise), moitié des matériaux, renommer seul gratuit, "
                          "remise à zéro à l'argent lunaire, trempes I à IV ; pas d'usure, pas de « Trop cher ! », et la pénalité de travaux ne grandit plus.|"
                          "Trempe IV : plaque d'héliorite, durabilité ×2,5 (48 niveaux avant remise, donc 12 ici).|"
                          "Recette : 3 blocs d'héliorite en haut ; enclume de sélénite, héliorite, enclume d'argent lunaire ; héliorite, enclume de sanguinite, héliorite. Les enclumes usées sont acceptées.",
                          "Heliorite Anvil: the three anvils in one. Level cost ×0.25 (rounded up, never on top of another discount), half the materials, renaming alone free, "
                          "the lunar silver reset, tempering I to IV; no wear, no \"Too Expensive!\", and the work penalty grows no more.|"
                          "Tempering IV: the heliorite plate, durability ×2.5 (48 levels before the discount, so 12 here).|"
                          "Recipe: 3 heliorite blocks on top; selenite anvil, heliorite, lunar silver anvil; heliorite, sanguinite anvil, heliorite. Worn anvils are accepted."),
    "presse_trempe": ("Presse de trempe : posée au-dessus d'une source de lave (ou du Magma écarlate), elle presse une plaque toutes les 10 s avec ce qu'on met dans ses trois cases : "
                      "I : 2 lingots de sanguinite ; II : 4 lingots de sanguinite + 1 fragment de basalte ; III : 1 bloc de sanguinite + 1 cœur de Lava Golem + 1 écaille de Vesh ; "
                      "IV : 2 héliorites + 1 cœur de Lava Golem + 2 écailles de Vesh.|Sans chaleur, le cycle attend sans rien dépenser ; les ingrédients ne partent qu'une fois la plaque sortie. "
                      "La vis descend sur la plaque à la fin de chaque cycle. Recette : 4 basaltes, 2 lingots de cuivre, 1 piston, 2 lingots de sanguinite.",
                      "Tempering Press: set above a lava source (or Scarlet Magma), it presses a plate every 10 s from what is put in its three slots: "
                      "I: 2 sanguinite ingots; II: 4 sanguinite ingots + 1 basalt fragment; III: 1 sanguinite block + 1 Lava Golem heart + 1 Vesh scale; "
                      "IV: 2 heliorite + 1 Lava Golem heart + 2 Vesh scales.|Without heat the cycle waits, nothing spent; the ingredients go only once the plate is out. "
                      "The screw comes down on the plate at the end of each cycle. Recipe: 4 basalt, 2 copper ingots, 1 piston, 2 sanguinite ingots."),
    "plaque_trempe_1": ("Plaque de sanguinite comprimée (trempe I) : presse de trempe, 2 lingots de sanguinite. À l'enclume de sanguinite ou d'héliorite : durabilité ×1,25.",
                        "Compressed Sanguinite Plate (tempering I): tempering press, 2 sanguinite ingots. At a Sanguinite or Heliorite anvil: durability ×1.25."),
    "plaque_trempe_2": ("Plaque de sanguinite renforcée (trempe II) : presse de trempe, 4 lingots de sanguinite + 1 fragment de basalte. Sur une pièce trempée I : durabilité ×1,5.",
                        "Reinforced Sanguinite Plate (tempering II): tempering press, 4 sanguinite ingots + 1 basalt fragment. On a piece tempered I: durability ×1.5."),
    "plaque_trempe_3": ("Plaque au cœur volcanique (trempe III) : presse de trempe, 1 bloc de sanguinite + 1 cœur de Lava Golem + 1 écaille de Vesh. Sur une pièce trempée II : durabilité ×2 et spécialisation.",
                        "Volcanic Heart Plate (tempering III): tempering press, 1 sanguinite block + 1 Lava Golem heart + 1 Vesh scale. On a piece tempered II: durability ×2 and specialization."),
    "plaque_trempe_4": ("Plaque d'héliorite (trempe IV) : presse de trempe, 2 héliorites + 1 cœur de Lava Golem + 2 écailles de Vesh. Seulement à l'enclume d'héliorite, sur une pièce trempée III : durabilité ×2,5, spécialisation gardée.",
                        "Heliorite Plate (tempering IV): tempering press, 2 heliorite + 1 Lava Golem heart + 2 Vesh scales. Only at the Heliorite anvil, on a piece tempered III: durability ×2.5, specialization kept."),
    "ecaille_de_vesh": ("Écaille de Vesh : 2 à 4 par Drake de Vesh tué. Sert aux plaques de trempe III et IV.", "Vesh Scale: 2 to 4 from each Drake of Vesh killed. Used in the tempering plates III and IV."),
    "coeur_de_lava_golem": ("Cœur de Lava Golem : un par Lava Golem tué. Sert aux plaques de trempe III et IV.", "Lava Golem Heart: one from each Lava Golem killed. Used in the tempering plates III and IV."),
    "fragment_de_basalte": ("Fragment de basalte : 1 à 3 par Lava Golem tué. Sert à la plaque de trempe II.", "Basalt Fragment: 1 to 3 from each Lava Golem killed. Used in the tempering plate II."),
})

# ---- v2.29.0 - lot 2: the camp's life (board 02): trough, lighthouse, seismograph, loom, drying rack
NAMES.update({
    "block.behemothmoon.abreuvoir": ("Abreuvoir des Valcornes", "Valcorne Trough"),
    "block.behemothmoon.phare": ("Phare des brumes", "Mist Lighthouse"),
    "block.behemothmoon.sismographe": ("Sismographe de basalte", "Basalt Seismograph"),
    "block.behemothmoon.metier_jade": ("Métier de jade", "Jade Loom"),
    "block.behemothmoon.sechoir": ("Séchoir des îles", "Islands' Drying Rack"),
    "item.behemothmoon.sismographe_portatif": ("Sismographe portatif", "Portable Seismograph"),
    "item.behemothmoon.poisson_seche": ("Poisson séché", "Dried Fish"),
    "item.behemothmoon.appat_seche": ("Appât séché", "Dried Bait"),
    "item.behemothmoon.friandise_du_loup": ("Friandise du loup", "Wolf Treat"),
    "item.behemothmoon.ration_des_iles": ("Ration des îles", "Islands' Ration"),
    "item.behemothmoon.etoffe_de_jade": ("Étoffe de jade", "Jade Cloth"),
    "item.behemothmoon.fourrure_de_lynx": ("Fourrure de Lynx", "Lynx Fur"),
    "behemothmoon.abreuvoir.plein": ("L'abreuvoir est plein (4 seaux)", "The trough is full (4 buckets)"),
    "behemothmoon.abreuvoir.etat": ("Eau : %s / 4 seaux", "Water: %s / 4 buckets"),
    "behemothmoon.phare.allume": ("Phare allumé : rayon %s blocs", "Lighthouse lit: %s-block radius"),
    "behemothmoon.phare.eteint": ("Phare éteint : il faut le ciel au-dessus de sa lanterne", "Lighthouse out: it needs the open sky above its lantern"),
    "behemothmoon.sismographe.rien": ("Aucun Lava Golem à %s blocs", "No Lava Golem within %s blocks"),
    "behemothmoon.sismographe.etat.0": ("Lava Golem endormi à %s blocs", "Lava Golem asleep %s blocks away"),
    "behemothmoon.sismographe.etat.1": ("Lava Golem éveillé à %s blocs", "Lava Golem awake %s blocks away"),
    "behemothmoon.sismographe.etat.2": ("Lava Golem en train de forer à %s blocs !", "Lava Golem drilling %s blocks away!"),
    "behemothmoon.sismographe.portatif": ("En main : sent le Lava Golem à 48 blocs", "In hand: feels the Lava Golem within 48 blocks"),
    "behemothmoon.sechoir.espece": ("Espèce : %s", "Species: %s"),
    "behemothmoon.sechoir.appat": ("Attire : %s (main secondaire)", "Lures: %s (off hand)"),
    "behemothmoon.sechoir.etat": ("Crochets occupés : %s / %s", "Hooks in use: %s / %s"),
    "behemothmoon.sechoir.complet": ("Les trois crochets sont pris", "The three hooks are taken"),
    "behemothmoon.sechoir.sans_poisson": ("Il faut d'abord un poisson séché pendu", "A dried fish must hang there first"),
    "behemothmoon.metier.charger": ("Le métier attend une étoffe vert mousse et une matière (crinière, membrane, étoffe de jade, fourrure)", "The loom waits for a moss-green cloth and a material (mane, membrane, jade cloth, fur)"),
    "behemothmoon.metier.remplacer": ("Doublure %s → %s : clic droit encore pour remplacer", "Lining %s → %s: right-click again to replace"),
    "behemothmoon.metier.deja": ("Cette pièce a déjà cette doublure", "This piece already has this lining"),
    "behemothmoon.metier.etat": ("Étoffe : %s · matière : %s", "Cloth: %s · material: %s"),
    "behemothmoon.doublure.froid": ("Doublure de crinière : moins sensible au gel", "Mane lining: less prone to freezing"),
    "behemothmoon.doublure.chute": ("Doublure de membrane : chutes amorties", "Membrane lining: falls softened"),
    "behemothmoon.doublure.poison": ("Doublure de jade : poison écourté", "Jade lining: poison shortened"),
    "behemothmoon.doublure.discretion": ("Doublure de fourrure : pas étouffés", "Fur lining: muffled steps"),
})
JEI.update({
    "abreuvoir": ("Abreuvoir des Valcornes : il contient 4 seaux d'eau (clic droit avec un seau d'eau), un quart de seau par abreuvement. Toutes les 2 s il appelle un Valcorne domestique à 12 blocs "
                  "(nourri au fourrage au moins une fois, ou né d'un élevage ; les sauvages l'ignorent) qui n'a pas bu depuis 5 minutes.|Pendant 5 minutes après avoir bu : un petit grandit 1,5 fois plus vite, "
                  "un adulte se repose 30 % moins longtemps après une naissance et mue 1,25 fois plus souvent (sans cumul). Le fourrage reste nécessaire pour l'élevage.|"
                  "Les crins qu'il perd à 12 blocs vont dans l'abreuvoir (ils ne tombent pas aussi au sol) : main vide, clic droit pour les prendre. Recette : 4 pierres lunaires, 2 bois de Valcorne, 1 seau d'eau (rendu vide).",
                  "Valcorne Trough: it holds 4 buckets of water (right-click with a water bucket), a quarter of a bucket a drink. Every 2 s it calls a domestic Valcorne within 12 blocks "
                  "(fed fodder at least once, or born of breeding; wild ones ignore it) that has not drunk for 5 minutes.|For 5 minutes after drinking: a young grows 1.5 times as fast, "
                  "an adult rests 30% less after a birth and moults 1.25 times as often (never stacked). Fodder is still needed to breed.|"
                  "The mane strands it moults within 12 blocks go into the trough (they do not also fall to the ground): bare-handed, right-click to take them. Recipe: 4 lunar stone, 2 Valcorne antlers, 1 water bucket (given back empty)."),
    "phare": ("Phare des brumes : allumé tant que le ciel est ouvert au-dessus de sa lanterne. Son faisceau monte au ciel ; un verre teinté (clic droit) le colore. "
              "Rayon 64 blocs, 96 sur un socle de 3×3 blocs d'argent lunaire.|Dans son rayon : 4 créatures hostiles ordinaires sur 5 qui apparaîtraient d'elles-mêmes dans l'eau n'y viennent pas "
              "(le Kraken, les boss, les événements et les générateurs ne sont pas touchés) ; un bateau qui avance va 25 % plus vite, une seule fois même sous plusieurs phares.|"
              "Recette : 2 lingots d'argent lunaire, 1 lanterne, 2 verres, 4 planches de bois-croissant.",
              "Mist Lighthouse: lit as long as the sky is open above its lantern. Its beam rises to the sky; a stained glass (right-click) colours it. "
              "64-block radius, 96 on a 3×3 bed of lunar silver blocks.|Within it: 4 in 5 of the ordinary hostile creatures that would come up by themselves in the water stay away "
              "(the Kraken, bosses, events and spawners are untouched); a boat going ahead is 25% faster, only once even under several lighthouses.|"
              "Recipe: 2 lunar silver ingots, 1 lantern, 2 glass, 4 crescent planks."),
    "sismographe": ("Sismographe de basalte : il sent le Lava Golem à 48 blocs, une fois par seconde. Ses trois cristaux s'allument à 48, 32 et 16 blocs, de la couleur de l'état du golem : "
                    "ambre endormi, rouge éveillé, blanc brûlant quand il fore un mur. L'aiguille dit la même chose.|Redstone : rien sans golem, sinon 1 à 15 selon la distance. "
                    "Un golem qui fore passe avant les autres et fait sonner l'alarme ; au repos, il est silencieux.|Recette : 4 basaltes, 2 lingots de sanguinite, 2 lingots de cuivre, 1 comparateur.",
                    "Basalt Seismograph: it feels the Lava Golem within 48 blocks, once a second. Its three crystals light at 48, 32 and 16 blocks, in the colour of the golem's state: "
                    "amber asleep, red awake, white-hot when it drills through a wall. The needle says the same.|Redstone: nothing without a golem, else 1 to 15 by its distance. "
                    "A drilling golem comes first and rings the alarm; at rest it is silent.|Recipe: 4 basalt, 2 sanguinite ingots, 2 copper ingots, 1 comparator."),
    "sismographe_portatif": ("Sismographe portatif : en main (ou en main secondaire), il dit chaque seconde au-dessus de la barre si un Lava Golem est à 48 blocs, sa distance et son état "
                             "(endormi, éveillé, en train de forer). Pas de redstone. Recette : un sismographe de basalte et une boussole.",
                             "Portable Seismograph: in hand (or off hand), every second above the hotbar it says whether a Lava Golem is within 48 blocks, how far and in what state "
                             "(asleep, awake, drilling). No redstone. Recipe: a basalt seismograph and a compass."),
    "metier_jade": ("Métier de jade : il tisse une doublure dans une pièce d'armure. Clic droit pour poser une étoffe vert mousse, puis une matière ; clic droit avec la pièce pour la doubler "
                    "(sa trempe et ses enchantements restent). Une pièce déjà doublée autrement demande un second clic dans les 5 s pour remplacer. Accroupi, main vide : reprendre ce qui est posé.|"
                    "Crinière de Valcorne : on gèle moins vite dans la neige poudreuse. Membrane de mue du Plieur : chutes amorties. Étoffe de jade : poison écourté. "
                    "Fourrure de Lynx : le Drake et le Lava Golem endormis entendent les pas et la course de moins loin (jamais le minage ni les coups).|"
                    "15 % par pièce doublée portée, 60 % au plus. Recette : 1 métier à tisser, 2 étoffes vert mousse, 2 gemmes de sélénite.",
                    "Jade Loom: it weaves a lining into an armour piece. Right-click to lay a moss-green cloth, then a material; right-click with the piece to line it "
                    "(its tempering and enchantments stay). A piece lined otherwise asks a second click within 5 s to replace it. Crouched, bare-handed: take back what is laid.|"
                    "Valcorne mane: you freeze slower in powder snow. Plieur moult membrane: falls softened. Jade cloth: poison shortened. "
                    "Lynx fur: the Drake and the Lava Golem asleep hear steps and running from less far (never mining nor blows).|"
                    "15% a lined piece worn, 60% at most. Recipe: 1 loom, 2 moss-green cloths, 2 selenite gems."),
    "sechoir": ("Séchoir des îles : trois crochets, chacun à son rythme, sans combustible, un produit par cycle de 60 s. Un poisson cru de Béhémoon pendu → un poisson séché (son espèce gardée).|"
                "Sur un poisson séché pendu : une lamelle de varech du Croissant → un appât séché pour son espèce ; de la viande de Sautefaille cuite → une friandise du loup ; "
                "un pain des embruns → une ration des îles.|Main vide, clic droit : on reprend ce qui est prêt. On voit les pièces pendues. Recette : 4 planches de bois-croissant, 3 ficelles, 1 lingot d'argent lunaire.",
                "Islands' Drying Rack: three hooks, each at its own pace, no fuel, one product a 60 s cycle. A raw Behemoon fish hung → a dried fish (its species kept).|"
                "On a dried fish hung: a Crescent kelp strip → a dried bait for its species; cooked Sautefaille meat → a wolf treat; "
                "a spray bread → an islands' ration.|Bare-handed, right-click takes what is ready. The pieces hang in sight. Recipe: 4 crescent planks, 3 string, 1 lunar silver ingot."),
    "poisson_seche": ("Poisson séché : 6 faim et une forte saturation (12). Séchoir des îles, 60 s. Il garde son espèce pour l'appât.", "Dried Fish: 6 hunger and a high saturation (12). Islands' drying rack, 60 s. It keeps its species for the bait."),
    "appat_seche": ("Appât séché : en main secondaire en pêchant, la prochaine prise où son espèce peut mordre la rend deux fois plus probable (un appât dépensé alors).",
                    "Dried Bait: in the off hand while fishing, the next catch where its species can bite makes it twice as likely (one bait spent then)."),
    "friandise_du_loup": ("Friandise du loup : donnée à la main à un Loup des îles blessé, elle le soigne de 6 PV.", "Wolf Treat: given by hand to a hurt island wolf, it heals 6 HP."),
    "ration_des_iles": ("Ration des îles : 8 faim, 12 de saturation. Séchoir des îles : poisson séché + pain des embruns.", "Islands' Ration: 8 hunger, 12 saturation. Islands' drying rack: dried fish + spray bread."),
    "etoffe_de_jade": ("Étoffe de jade : une étoffe vert mousse et un pollen de jade. Au métier de jade, une doublure qui écourte le poison.", "Jade Cloth: a moss-green cloth and a jade pollen. At the jade loom, a lining that shortens poison."),
    "fourrure_de_lynx": ("Fourrure de Lynx : 0 ou 1 par Lynx du Val adulte tué. Au métier de jade, une doublure qui étouffe les pas.", "Lynx Fur: 0 or 1 from each adult Lynx du Val killed. At the jade loom, a lining that muffles steps."),
})

# ---- v2.30.0 - the Drake de Vesh is Syrkha (ChatGPT's wyvern, GeckoLib), under the drake's name and id (Alexandre, 15/12)
NAMES.update({
    "entity.behemothmoon.drake_de_vesh": ("Drake de Vesh", "Drake of Vesh"),
    "entity.behemothmoon.syrkha_cinder": ("Braise du Drake de Vesh", "Drake of Vesh's Cinder"),
    "entity.behemothmoon.syrkha_zone": ("Drake de Vesh", "Drake of Vesh"),
    "item.behemothmoon.syrkha_stinger": ("Dard de Vesh", "Vesh Stinger"),
    "item.behemothmoon.syrkha_crystal": ("Cristal de crête de Vesh", "Vesh Crest Crystal"),
    "item.behemothmoon.syrkha_membrane": ("Membrane de Vesh", "Vesh Membrane"),
    "item.behemothmoon.syrkha_mantle": ("Voile de Vesh", "Vesh Mantle"),
    "hint.behemothmoon.syrkha_mantle.flight": ("Utiliser pour bondir en avant et amortir sa chute pendant 6 s.", "Use to leap forward and fall slowly for 6 s."),
    "hint.behemothmoon.syrkha_mantle.cooldown": ("Vitesse I pendant 5 s. Recharge en 30 s.", "Speed I for 5 s. Recharges in 30 s."),
    "advancements.behemothmoon.syrkha.title": ("Le vent est tombé", "The Wind Has Fallen"),
    "advancements.behemothmoon.syrkha.description": ("Vaincre le Drake de Vesh et apprendre à fabriquer son voile.", "Defeat the Drake of Vesh and learn to craft its mantle."),
})
for _k, _fr, _en in (("cry", "pousse son cri territorial", "screeches"), ("growl", "gronde", "growls"), ("death", "rend son dernier souffle", "dies"),
                     ("wake", "se réveille", "awakens"), ("sleep", "respire lentement", "breathes slowly"), ("listen", "guette une proie", "listens for prey"),
                     ("wing", "bat des ailes", "flaps its wings"), ("step", "racle le sol de ses serres", "scrapes its talons"), ("bite", "fait claquer ses mâchoires", "snaps its jaws"),
                     ("sting", "fait siffler son dard", "lashes its stinger"), ("gust", "soulève une bourrasque", "unleashes a gust"), ("swoop", "fond sur sa proie", "dives"),
                     ("land", "frappe le sol", "strikes the ground"), ("inhale", "aspire de l'air", "draws breath"), ("fire", "crache des flammes", "breathes fire"),
                     ("launch", "projette une braise", "launches a cinder"), ("burst", "Une braise du Drake de Vesh explose", "A Drake of Vesh's cinder bursts"),
                     ("mantle", "Le voile de Vesh se déploie", "The Vesh mantle unfurls")):
    NAMES["subtitles.behemothmoon.syrkha." + _k] = (_fr if _fr[0].isupper() else "Le Drake de Vesh " + _fr, _en if _en[0].isupper() else "The Drake of Vesh " + _en)
JEI["drake_de_vesh_spawn_egg"] = (
    "Drake de Vesh : une wyverne de la région écarlate, debout sur deux pattes, ses ailes pour bras. Un seul par nid, au sommet de son territoire "
    "(/behemothmoon locate drake) : il y dort, ses fissures s'assombrissent. Il voit à 13 blocs, à 6,5 seulement si vous êtes accroupi ; un coup le réveille.|"
    "Éveillé, il patrouille autour de son nid à pied et en vol, chasse à 62 blocs (jamais plus loin que 84 blocs de son nid) et revient dormir.|"
    "Ses attaques, chacune annoncée : morsure (16), crochet de la queue (14 et Poison), bourrasque des ailes (10 et recul), sillage de feu jusqu'à 23 blocs (6 par souffle, à éviter derrière un relief), "
    "salve de trois braises, serres en piqué (21) après un vol stationnaire. Plus fort quand il est blessé.|"
    "360 PV à la base (plus avec les Paliers), 12 d'armure, insensible au feu et aux chutes. Il ne casse aucun bloc et ne met pas le feu au sol. "
    "Vaincu : 850 XP, un dard de Vesh, 2 à 4 cristaux de crête, 4 à 7 membranes et 2 à 4 écailles de Vesh.",
    "Drake of Vesh: a wyvern of the scarlet region, standing on two legs, its wings for arms. One per nest, on the summit of its territory "
    "(/behemothmoon locate drake): it sleeps there, its cracks dimming. It sees 13 blocks, only 6.5 if you crouch; a blow wakes it.|"
    "Awake, it patrols around its nest on foot and in the air, hunts within 62 blocks (never farther than 84 blocks from its nest) and comes back to sleep.|"
    "Its attacks, each announced: bite (16), tail hook (14 and Poison), wing gust (10 and knockback), fire trail up to 23 blocks (6 a breath; hide behind cover), "
    "volley of three cinders, swooping talons (21) after a hover. Stronger when hurt.|"
    "360 HP at base (more with Paliers), 12 armour, immune to fire and falls. It breaks no block and sets no fire on the ground. "
    "Defeated: 850 XP, a Vesh stinger, 2 to 4 crest crystals, 4 to 7 membranes and 2 to 4 Vesh scales.")
JEI.update({
    "syrkha_stinger": ("Dard de Vesh : un seul, sur le Drake de Vesh vaincu. Sert au voile de Vesh.", "Vesh Stinger: one, from the defeated Drake of Vesh. Used in the Vesh mantle."),
    "syrkha_crystal": ("Cristal de crête de Vesh : 2 à 4 sur le Drake de Vesh vaincu. Sert au voile de Vesh.", "Vesh Crest Crystal: 2 to 4 from the defeated Drake of Vesh. Used in the Vesh mantle."),
    "syrkha_membrane": ("Membrane de Vesh : 4 à 7 sur le Drake de Vesh vaincu. Sert au voile de Vesh.", "Vesh Membrane: 4 to 7 from the defeated Drake of Vesh. Used in the Vesh mantle."),
    "syrkha_mantle": ("Voile de Vesh : clic droit pour bondir en avant et en hauteur ; Chute lente 6 s et Vitesse I 5 s, recharge 30 s. Pas à dos de monture ni avec des élytres. "
                      "Recette apprise en battant le Drake de Vesh : membranes aux quatre coins, deux cristaux et le dard au milieu.",
                      "Vesh Mantle: right-click to leap forward and up; Slow Falling 6 s and Speed I 5 s, 30 s recharge. Not while riding nor with elytra. "
                      "Recipe learnt by defeating the Drake of Vesh: membranes at the four corners, two crystals and the stinger in the middle."),
})

# ---- v2.30.0 - the regional anvils' own screens (ChatGPT's menus): tabs, live labels, errors
NAMES.update({k: v for k, v in {
    "behemothmoon.atelier.tab.repair": ("Réparer", "Repair"), "behemothmoon.atelier.tab.fusion": ("Fusion", "Combine"),
    "behemothmoon.atelier.tab.rename": ("Renommer", "Rename"), "behemothmoon.atelier.tab.restore": ("Restaurer", "Restore"),
    "behemothmoon.atelier.tab.temper": ("Trempe", "Temper"), "behemothmoon.atelier.tab.forge": ("Forge", "Forge"),
    "behemothmoon.atelier.btn.repair": ("Réparer", "Repair"), "behemothmoon.atelier.btn.fusion": ("Fusionner", "Combine"),
    "behemothmoon.atelier.btn.rename": ("Renommer", "Rename"), "behemothmoon.atelier.btn.restore": ("Restaurer", "Restore"),
    "behemothmoon.atelier.btn.temper": ("Tremper", "Temper"), "behemothmoon.atelier.btn.forge": ("Forger", "Forge"),
    "behemothmoon.atelier.btn.confirmer": ("Confirmer", "Confirm"), "behemothmoon.atelier.btn.trempe_rang": ("Trempe %s", "Temper %s"),
    "behemothmoon.atelier.lingot": ("1 lingot", "1 ingot"), "behemothmoon.atelier.avant_apres": ("%s → %s niveaux", "%s → %s levels"),
    "behemothmoon.atelier.rang_prix": ("Rang %s · %s niveaux", "Rank %s · %s levels"), "behemothmoon.atelier.niveaux": ("%s niveaux", "%s levels"),
    "behemothmoon.atelier.niveau1": ("1 niveau", "1 level"), "behemothmoon.atelier.penalite": ("Pénalité", "Penalty"),
    "behemothmoon.atelier.penalite_change": ("Pénalité %s → 0", "Penalty %s → 0"), "behemothmoon.atelier.forge.fusion": ("Fusion · −75 %", "Combine · −75%"),
    "behemothmoon.atelier.forge.reparation": ("Réparation · −75 %", "Repair · −75%"), "behemothmoon.atelier.forge.vide": ("Forge · −75 %", "Forge · −75%"),
    "behemothmoon.atelier.second.livre": ("Livre enchanté", "Enchanted book"), "behemothmoon.atelier.second.meme": ("Même objet", "Same item"),
    "behemothmoon.atelier.second.reparation": ("Réparation", "Repair"), "behemothmoon.atelier.second.vide": ("Second objet", "Second item"),
    "behemothmoon.atelier.second.objet": ("Fusion", "Combine"), "behemothmoon.atelier.gratuit": ("Gratuit", "Free"),
    "behemothmoon.atelier.sans_plafond": ("Aucun plafond", "No cap"), "behemothmoon.atelier.piece.outil": ("Outil", "Tool"),
    "behemothmoon.atelier.piece.arme": ("Arme", "Weapon"), "behemothmoon.atelier.piece.armure": ("Armure", "Armour"),
    "behemothmoon.atelier.piece.piece": ("Pièce", "Piece"), "behemothmoon.atelier.resultat": ("Résultat", "Result"),
    "behemothmoon.atelier.moins50": ("−50 %", "−50%"), "behemothmoon.atelier.moins75": ("−75 % de coût", "−75% cost"),
    "behemothmoon.atelier.niveaux_mot": ("niveaux", "levels"), "behemothmoon.atelier.vers_zero": ("%s → 0", "%s → 0"),
    "behemothmoon.atelier.bonus_intacts": ("Bonus intacts", "Bonuses kept"), "behemothmoon.atelier.durabilite": ("Durabilité", "Durability"),
    "behemothmoon.atelier.gain": ("+%s %%", "+%s%%"), "behemothmoon.atelier.trempe_rang": ("Trempe %s", "Temper %s"),
    "behemothmoon.atelier.matiere": ("Matière", "Material"),
    "behemothmoon.atelier.matiere.rabais": ("Moitié de la matière de réparation (arrondi au-dessus, au moins 1)", "Half the repair material (rounded up, at least 1)"),
    "behemothmoon.atelier.spec.annonce": ("Rang III : spécialisation définitive — %s. Cliquez pour la confirmer.", "Rank III: a lasting specialization — %s. Click to confirm it."),
    "behemothmoon.atelier.spec.confirmer": ("Cliquez encore pour tremper : %s, définitive.", "Click again to temper: %s, for good."),
    "behemothmoon.atelier.err.piece": ("Posez une pièce dans la première case", "Put a piece in the first slot"),
    "behemothmoon.atelier.err.second": ("Posez un second objet", "Put a second item"),
    "behemothmoon.atelier.err.vider": ("Videz la seconde case pour renommer", "Empty the second slot to rename"),
    "behemothmoon.atelier.err.nom": ("Tapez un nouveau nom", "Type a new name"),
    "behemothmoon.atelier.err.incompatible": ("Ces deux objets ne vont pas ensemble", "These two items do not go together"),
    "behemothmoon.atelier.err.lingot": ("Il faut un lingot d'argent lunaire dans la seconde case", "A lunar silver ingot is needed in the second slot"),
    "behemothmoon.atelier.err.zero": ("Sa pénalité de travaux est déjà à zéro", "Its work penalty is already zero"),
    "behemothmoon.atelier.err.plaque": ("Il faut une plaque de trempe dans la seconde case", "A tempering plate is needed in the second slot"),
    "behemothmoon.atelier.err.max": ("La plaque IV se pose à l'enclume d'héliorite", "Plate IV is applied at the Heliorite anvil"),
    "behemothmoon.atelier.err.refus": ("Cette pièce ne peut pas être trempée", "This piece cannot be tempered"),
    "behemothmoon.atelier.err.deja": ("Elle est déjà trempée %s", "It is already tempered %s"),
    "behemothmoon.atelier.err.ordre": ("Il faut d'abord la trempe %s", "Tempering %s comes first"),
    "behemothmoon.atelier.err.materiau": ("Ce n'est pas sa matière de réparation", "That is not its repair material"),
    "behemothmoon.atelier.err.intacte": ("La pièce n'est pas abîmée", "The piece is not damaged"),
    "behemothmoon.atelier.err.niveaux": ("Il vous faut %s niveaux", "You need %s levels"),
}.items()})
for _a, _fr, _en in (("enclume_selenite", "Onglets : Réparer (moitié des niveaux et de la matière), Fusion (livres et objets, moitié des niveaux), Renommer (gratuit). ",
                      "Tabs: Repair (half the levels and material), Combine (books and items, half the levels), Rename (free). "),
                     ("enclume_argent_lunaire", "Onglets : Fusion (comme une enclume, réparation comprise), Renommer, Restaurer (1 lingot : pénalité à zéro). ",
                      "Tabs: Combine (as an anvil, repair included), Rename, Restore (1 ingot: penalty to zero). "),
                     ("enclume_sanguinite", "Onglets : Fusion (réparation comprise), Renommer, Trempe (une plaque ; au rang III, la spécialisation est annoncée et se confirme d'un second clic). ",
                      "Tabs: Combine (repair included), Rename, Temper (a plate; at rank III the specialization is told and confirmed with a second click). "),
                     ("enclume_heliorite", "Onglets : Forge (réparation ou fusion selon le second objet, −75 %), Renommer (gratuit), Restaurer (1 lingot), Trempe (I à IV). ",
                      "Tabs: Forge (repair or combine by the second item, −75%), Rename (free), Restore (1 ingot), Temper (I to IV). ")):
    if _a in JEI:
        JEI[_a] = ("Son écran à onglets : " + _fr + "Le résultat s'affiche avant qu'on le valide avec le bouton ; il prend la place de la pièce.|" + JEI[_a][0],
                   "Its tabbed screen: " + _en + "The result shows before it is confirmed with the button; it takes the piece's place.|" + JEI[_a][1])

# ---- v2.31.0 - Alexandre, 15/12 19:07: the drake fixed, Varkhûn (egg), tempering that changes the game, the Heliorite
# overcap, forge sparks, the lighthouse on three storeys, the Drake de Vesh's gear, three rods, the workshops' guides
NAMES.update({
    "entity.behemothmoon.varkhun": ("Varkhûn, le Fléau des Terres écarlates", "Varkhûn, Scourge of the Scarlet Wastes"),
    "entity.behemothmoon.varkhun_sun": ("Soleil noir", "Black Sun"),
    "entity.behemothmoon.varkhun_zone": ("Varkhûn", "Varkhûn"),
    "item.behemothmoon.varkhun_spawn_egg": ("Œuf d'apparition de Varkhûn", "Varkhûn Spawn Egg"),
    "item.behemothmoon.varkhun_scale": ("Écaille de Varkhûn", "Varkhûn's Scale"),
    "item.behemothmoon.varkhun_fang": ("Croc de Varkhûn", "Varkhûn's Fang"),
    "item.behemothmoon.varkhun_heart": ("Cœur de la Fournaise", "Heart of the Furnace"),
    "item.behemothmoon.varkhun_sigil": ("Sceau de la caldeira", "Caldera Sigil"),
    "hint.behemothmoon.varkhun_sigil.fire": ("Éteint les flammes et confère Résistance au feu pendant 30 s.", "Extinguishes flames and grants Fire Resistance for 30 s."),
    "hint.behemothmoon.varkhun_sigil.cooldown": ("Résistance I pendant 7 s. Recharge en 90 s.", "Resistance I for 7 s. Recharges in 90 s."),
    "advancements.behemothmoon.varkhun.title": ("Le volcan se tait", "The Volcano Falls Silent"),
    "advancements.behemothmoon.varkhun.description": ("Vaincre Varkhûn, le Fléau des Terres écarlates.", "Defeat Varkhûn, Scourge of the Scarlet Wastes."),
    # tempering: each rank's bonus, the rank IV solar effects
    "behemothmoon.trempe.bonus.degats": ("Trempe : +%s %% de dégâts", "Tempering: +%s%% damage"),
    "behemothmoon.trempe.bonus.armure": ("Trempe : +%s d'armure", "Tempering: +%s armour"),
    "behemothmoon.trempe.bonus.minage": ("Trempe : +%s %% de vitesse de minage", "Tempering: +%s%% mining speed"),
    "behemothmoon.trempe.bonus.fleches": ("Trempe : +%s %% de dégâts des flèches", "Tempering: +%s%% arrow damage"),
    "behemothmoon.trempe.bonus.bouclier": ("Trempe : désactivé %s %% moins longtemps", "Tempering: disabled %s%% shorter"),
    "behemothmoon.trempe.spec.outil": ("Spécialisation : +%s %% de vitesse de minage", "Specialization: +%s%% mining speed"),
    "behemothmoon.trempe.solaire.epee": ("Solaire : enflamme la cible (4 s)", "Solar: sets the target alight (4 s)"),
    "behemothmoon.trempe.solaire.hache": ("Solaire : enflamme la cible (4 s)", "Solar: sets the target alight (4 s)"),
    "behemothmoon.trempe.solaire.armure": ("Solaire : qui vous frappe au corps à corps brûle (1 s par pièce)", "Solar: whoever strikes you in melee burns (1 s a piece)"),
    "behemothmoon.trempe.solaire.pioche": ("Solaire : fait fondre les minerais minés", "Solar: smelts the ores it mines"),
    "behemothmoon.trempe.solaire.outil": ("Solaire : fait fondre les minerais minés", "Solar: smelts the ores it mines"),
    "behemothmoon.trempe.solaire.arc": ("Solaire : des flèches enflammées", "Solar: burning arrows"),
    "behemothmoon.trempe.solaire.bouclier": ("Solaire : brûle qui il bloque (3 s)", "Solar: burns whoever it blocks (3 s)"),
    "behemothmoon.trempe.plaque.saut": ("À l'enclume d'héliorite : peut sauter des rangs (chaque rang sauté est payé)", "At the Heliorite anvil: may skip ranks (each skipped rank is paid)"),
    # the Vesh gear
    "item.behemothmoon.vesh_helmet": ("Casque de Vesh", "Vesh Helmet"),
    "item.behemothmoon.vesh_chestplate": ("Plastron de Vesh", "Vesh Chestplate"),
    "item.behemothmoon.vesh_leggings": ("Jambières de Vesh", "Vesh Leggings"),
    "item.behemothmoon.vesh_boots": ("Bottes de Vesh", "Vesh Boots"),
    "item.behemothmoon.vesh_glaive": ("Glaive de Vesh", "Vesh Glaive"),
    "item.behemothmoon.vesh_shield": ("Bouclier de Vesh", "Vesh Shield"),
    "item.behemothmoon.vesh_elytra": ("Élytres de Vesh", "Vesh Elytra"),
    "behemothmoon.vesh.set": ("Ensemble complet de Vesh :", "Full Vesh set:"),
    "behemothmoon.vesh.set.feu": (" insensible au feu, à la lave et au magma", " no harm from fire, lava and magma"),
    "behemothmoon.vesh.set.riposte": (" qui vous frappe au corps à corps prend feu", " whoever strikes you in melee catches fire"),
    "behemothmoon.vesh.glaive": ("Portée +1 bloc ; chaque coup : Poison II 5 s et feu 4 s", "Reach +1 block; each blow: Poison II 5 s and fire 4 s"),
    "behemothmoon.vesh.bouclier": ("Brûle qui il bloque au corps à corps (4 s)", "Burns whoever it blocks in melee (4 s)"),
    "behemothmoon.vesh.elytres": ("Saut en vol plané : un battement d'ailes (recharge 8 s)", "Jump while gliding: a wing beat (8 s recharge)"),
    # the rods
    "item.behemothmoon.canne_du_val": ("Canne du Val", "Vale Rod"),
    "item.behemothmoon.canne_des_iles": ("Canne des Îles", "Isles Rod"),
    "item.behemothmoon.canne_ecarlate": ("Canne écarlate", "Scarlet Rod"),
    "behemothmoon.canne.val": ("Leurre lumineux ; les poissons mordent plus vite (Appât +1)", "A glowing lure; fish bite sooner (Lure +1)"),
    "behemothmoon.canne.iles": ("Chance de la mer +2 ; 15 % de prises doublées", "Luck of the Sea +2; 15% of catches doubled"),
    "behemothmoon.canne.ecarlate": ("Appât +2, Chance +3, 25 % doublées ; pêche aussi dans la lave", "Lure +2, Luck +3, 25% doubled; fishes in lava too"),
    # the guides (JEI)
    "behemothmoon.guide.enclume": ("Enclumes régionales", "Regional anvils"),
    "behemothmoon.guide.presse": ("Presse de trempe", "Tempering press"),
    "behemothmoon.guide.sechoir": ("Séchoir des îles", "Islands' drying rack"),
    "behemothmoon.guide.metier_jade": ("Métier de jade", "Jade loom"),
    "behemothmoon.guide.feu": ("Feux de camp régionaux", "Regional camp fires"),
    "behemothmoon.guide.bac_a_scories": ("Bac à scories", "Slag bac"),
    "behemothmoon.guide.saline_de_basalte": ("Saline de basalte", "Basalt saline"),
    "behemothmoon.guide.fumoir_de_campagne": ("Fumoir : le sel", "Fumoir: salt"),
    "behemothmoon.guide.abreuvoir": ("Abreuvoir", "Trough"),
    "behemothmoon.guide.phare": ("Phare des brumes", "Mist lighthouse"),
    "behemothmoon.guide.sismographe": ("Sismographe de basalte", "Basalt seismograph"),
    "behemothmoon.guide.nom": ("Lame de lune", "Moon Blade"),
    "behemothmoon.guide.presse.rang": ("Plaque %s · à l'enclume : %s niveaux", "Plate %s · at the anvil: %s levels"),
    "behemothmoon.guide.prix.moitie": ("Moitié des niveaux", "Half the levels"),
    "behemothmoon.guide.prix.gratuit": ("Gratuit", "Free"),
    "behemothmoon.guide.prix.lingot": ("1 lingot, 0 niveau", "1 ingot, 0 levels"),
    "behemothmoon.guide.prix.plein": ("Coût normal", "Normal cost"),
    "behemothmoon.guide.prix.quart": ("Un quart des niveaux", "A quarter of the levels"),
    "behemothmoon.guide.prix.trempe": ("Trempe %s : %s niveaux", "Temper %s: %s levels"),
    "behemothmoon.guide.note.selenite_reparer": ("Réparer : la pièce abîmée + sa matière. Moitié des niveaux et de la matière.", "Repair: the worn piece + its material. Half the levels and material."),
    "behemothmoon.guide.note.selenite_fusion": ("Fusion : une pièce + un livre (ou une pièce). Moitié des niveaux.", "Combine: a piece + a book (or a piece). Half the levels."),
    "behemothmoon.guide.note.selenite_nom": ("Renommer : écrire le nom, rien dans la seconde case. Gratuit.", "Rename: type the name, nothing in the second slot. Free."),
    "behemothmoon.guide.note.argent_restaurer": ("Restaurer : 1 lingot d'argent lunaire remet la pénalité de travaux à zéro, enchantements gardés.", "Restore: 1 lunar silver ingot resets the work penalty, enchantments kept."),
    "behemothmoon.guide.note.argent_fusion": ("Fusion : comme une enclume ordinaire, réparation comprise ; elle s'use 5 fois moins.", "Combine: as an ordinary anvil, repair included; it wears 5 times slower."),
    "behemothmoon.guide.note.sanguinite_trempe1": ("Trempe I : pièce neuve + plaque I (presse de trempe).", "Temper I: a fresh piece + plate I (tempering press)."),
    "behemothmoon.guide.note.sanguinite_trempe2": ("Trempe II : seulement sur une pièce déjà trempée I.", "Temper II: only on a piece already tempered I."),
    "behemothmoon.guide.note.sanguinite_trempe3": ("Trempe III : sur une pièce trempée II ; spécialisation (2e clic pour confirmer).", "Temper III: on a piece tempered II; specialization (2nd click to confirm)."),
    "behemothmoon.guide.note.heliorite_forge": ("Forge : deux niveaux égaux au maximum montent d'un cran au-delà, jusqu'à 10 (Tranchant V + V = VI).", "Forge: two equal levels at the maximum go one higher, up to 10 (Sharpness V + V = VI)."),
    "behemothmoon.guide.note.heliorite_forge10": ("Efficacité, Protection, Fortune, Puissance, Épines, Solidité… jusqu'au niveau 10, ici seulement.", "Efficiency, Protection, Fortune, Power, Thorns, Unbreaking… up to level 10, here only."),
    "behemothmoon.guide.note.heliorite_trempe": ("Ici, une plaque IV sur une pièce neuve donne le rang IV d'un coup ; chaque rang sauté est payé.", "Here a plate IV on a fresh piece gives rank IV at once; each skipped rank is paid."),
    "behemothmoon.guide.note.presse": ("Posée sur lave ou magma écarlate. Une plaque toutes les 10 s.", "Set on lava or scarlet magma. A plate every 10 s."),
    "behemothmoon.guide.note.sechoir_poisson": ("Un poisson cru pendu à un crochet sèche en 60 s.", "A raw fish hung on a hook dries in 60 s."),
    "behemothmoon.guide.note.sechoir_appat": ("Poisson séché + lamelle de varech : appât (main gauche : cette espèce 2 fois plus probable).", "Dried fish + kelp strip: a bait (off hand: that species twice as likely)."),
    "behemothmoon.guide.note.sechoir_friandise": ("Poisson séché + Sautefaille cuit : friandise (soigne un Loup des îles de 6 PV).", "Dried fish + cooked Sautefaille: a treat (heals an island wolf 6 HP)."),
    "behemothmoon.guide.note.sechoir_ration": ("Poisson séché + pain des embruns : ration des îles (8 faim, 12 saturation).", "Dried fish + spray bread: islands' ration (8 hunger, 12 saturation)."),
    "behemothmoon.guide.note.metier_froid": ("Étoffe + crinière, puis la pièce : doublure contre le froid.", "Cloth + mane, then the piece: a lining against the cold."),
    "behemothmoon.guide.note.metier_chute": ("Étoffe + membrane de Plieur, puis la pièce : moins de dégâts de chute.", "Cloth + Plieur membrane, then the piece: less fall damage."),
    "behemothmoon.guide.note.metier_poison": ("Étoffe + étoffe de jade, puis la pièce : poison plus court.", "Cloth + jade cloth, then the piece: shorter poison."),
    "behemothmoon.guide.note.metier_discretion": ("Étoffe + fourrure de lynx, puis la pièce : les bêtes vous entendent de moins loin.", "Cloth + lynx fur, then the piece: beasts hear you from nearer."),
    "behemothmoon.guide.note.feu_val": ("Chargé de pollen : chaque portion donne Régénération II 10 s.", "Charged with pollen: each portion gives Regeneration II 10 s."),
    "behemothmoon.guide.note.feu_croissants": ("Chargé d'argent lunaire : Vision nocturne et Respiration 180 s.", "Charged with lunar silver: Night Vision and Water Breathing 180 s."),
    "behemothmoon.guide.note.feu_legion": ("Chargé de sanguinite : Résistance au feu 180 s.", "Charged with sanguinite: Fire Resistance 180 s."),
    "behemothmoon.guide.note.bac": ("Cendre écarlate dans le bac, posé sur du magma écarlate : scorie vitrifiée.", "Scarlet ash in the bac, set on scarlet magma: vitrified slag."),
    "behemothmoon.guide.note.saline": ("L'eau de la Mer écarlate sèche à ciel ouvert : sel écarlate.", "The Scarlet Sea's water dries under the open sky: scarlet salt."),
    "behemothmoon.guide.note.fumoir_sel": ("Sel dans sa case : la viande sort salée (+2 faim, +2 saturation).", "Salt in its slot: the meat comes out salted (+2 hunger, +2 saturation)."),
    "behemothmoon.guide.note.abreuvoir": ("Eau pour les Valcornes domestiques ; les crins tombés s'y ramassent.", "Water for domestic Valcornes; the moulted strands gather in it."),
    "behemothmoon.guide.note.phare_couleur": ("Clic droit avec un verre teinté : la couleur du faisceau.", "Right-click with stained glass: the beam's colour."),
    "behemothmoon.guide.note.phare_argent": ("Sur 3×3 blocs d'argent lunaire : rayon 96 au lieu de 64.", "On 3×3 lunar silver blocks: radius 96 instead of 64."),
    "behemothmoon.guide.note.sismographe": ("Sent le Golem de lave à 48 blocs ; signal de redstone 1 à 15.", "Feels the Lava Golem within 48 blocks; redstone signal 1 to 15."),
    "behemothmoon.guide.note.sismographe_portatif": ("Avec une boussole : le sismographe portatif, en main.", "With a compass: the portable seismograph, in hand."),
})
for _k, _fr, _en in (("roar", "Varkhûn rugit", "Varkhûn roars"), ("death", "Varkhûn rend son dernier souffle", "Varkhûn breathes its last"),
                     ("wake", "Varkhûn se réveille", "Varkhûn awakens"), ("sleep", "Le dragon ronfle", "The dragon snores"), ("growl", "Varkhûn gronde", "Varkhûn growls"),
                     ("wing", "De grandes ailes battent", "Great wings beat"), ("step", "Pas du dragon", "Dragon steps"), ("bite", "Les mâchoires claquent", "Jaws snap"),
                     ("sweep", "La queue fouette l'air", "The tail lashes the air"), ("quake", "Le sol se fissure", "The ground cracks"), ("charge", "Le dragon inspire", "The dragon draws breath"),
                     ("flame", "Le feu déferle", "Fire surges"), ("launch", "Le Soleil noir fend l'air", "The Black Sun cleaves the air"), ("burst", "Le Soleil noir éclate", "The Black Sun bursts"),
                     ("relic", "Le sceau résonne", "The sigil resonates")):
    NAMES["subtitles.behemothmoon.varkhun." + _k] = (_fr, _en)
JEI["drake_de_vesh_spawn_egg"] = (
    "Drake de Vesh : une wyverne de la région écarlate. Un seul par nid, au sommet d'un territoire de 640 blocs (/behemothmoon locate drake) : il y dort. "
    "Il voit à 13 blocs, à 6,5 si vous êtes accroupi ; un coup le réveille. Il ne s'en prend jamais aux charognards qui le suivent.|"
    "Ses attaques : morsure (22), crochet de la queue (19 et Poison), bourrasque (14 et recul), souffle de feu qui suit sa proie (8 par souffle), "
    "salve de trois braises, serres en piqué (29). Plus fort blessé, et avec les Paliers.|"
    "520 PV à la base, 14 d'armure, insensible au feu. Vaincu : 850 XP, un dard, 2 à 4 cristaux, 4 à 7 membranes, 3 à 6 écailles de Vesh. "
    "Cinq jours plus tard, un autre drake revient dormir dans le nid vide (personne à moins de 96 blocs).",
    "Drake of Vesh: a wyvern of the scarlet region. One per nest, on the summit of a 640-block territory (/behemothmoon locate drake): it sleeps there. "
    "It sees 13 blocks, 6.5 if you crouch; a blow wakes it. It never attacks the scavengers that follow it.|"
    "Its attacks: bite (22), tail hook (19 and Poison), gust (14 and knockback), a fire breath that follows its prey (8 a breath), "
    "volley of three cinders, swooping talons (29). Stronger when hurt, and with Paliers.|"
    "520 HP at base, 14 armour, immune to fire. Defeated: 850 XP, a stinger, 2 to 4 crystals, 4 to 7 membranes, 3 to 6 Vesh scales. "
    "Five days later another drake comes back to sleep in the empty nest (nobody within 96 blocks).")
JEI.update({
    "varkhun_spawn_egg": ("Varkhûn : le grand dragon des Terres écarlates, pour l'instant seulement par cet œuf (aucun nid dans le monde). "
                          "900 PV à la base, 18 d'armure ; morsure, fouet de la queue, souffle de la Fournaise, Soleil noir, onde de caldeira, piqué.|"
                          "Vaincu : 2 500 XP, le Cœur de la Fournaise, 2 à 3 crocs, 7 à 12 écailles. Les charognards ne sont pas ses proies.",
                          "Varkhûn: the great dragon of the Scarlet Wastes, for now only from this egg (no nest in the world). "
                          "900 HP at base, 18 armour; bite, tail lash, Furnace breath, Black Sun, caldera wave, dive.|"
                          "Defeated: 2,500 XP, the Heart of the Furnace, 2 to 3 fangs, 7 to 12 scales. Scavengers are not its prey."),
    "varkhun_sigil": ("Sceau de la caldeira : clic droit, éteint les flammes, Résistance au feu 30 s et Résistance I 7 s (recharge 90 s). "
                      "Recette apprise en battant Varkhûn : 4 écailles, 2 crocs, le Cœur de la Fournaise au centre.",
                      "Caldera Sigil: right-click, puts out the flames, Fire Resistance 30 s and Resistance I 7 s (90 s recharge). "
                      "Recipe learnt by defeating Varkhûn: 4 scales, 2 fangs, the Heart of the Furnace in the middle."),
    "ecaille_de_vesh": ("Écaille de Vesh : 3 à 6 par Drake de Vesh tué. Sert aux plaques de trempe III et IV et à l'équipement de Vesh.",
                        "Vesh Scale: 3 to 6 from each Drake of Vesh killed. Used in the tempering plates III and IV and the Vesh gear."),
    "vesh_helmet": ("Équipement de Vesh : un peu au-dessus de la sélénite (60 d'armure, robustesse 10,5). L'ensemble complet : insensible au feu, à la lave et au magma ; "
                    "qui vous frappe au corps à corps prend feu (4 s).|Chaque pièce se fabrique à partir de la pièce de sélénite : "
                    "casque = casque de sélénite + 4 écailles + 1 cristal ; plastron = 3 écailles, 4 membranes, 1 cristal ; jambières = 3 écailles, 4 membranes ; bottes = 2 écailles, 2 membranes.",
                    "Vesh gear: a little above the selenite (60 armour, toughness 10.5). The full set: no harm from fire, lava and magma; "
                    "whoever strikes you in melee catches fire (4 s).|Each piece is made from the selenite piece: "
                    "helmet = selenite helmet + 4 scales + 1 crystal; chestplate = 3 scales, 4 membranes, 1 crystal; leggings = 3 scales, 4 membranes; boots = 2 scales, 2 membranes."),
    "vesh_glaive": ("Glaive de Vesh : le dard du drake pour lame. 23 de dégâts, un bloc de portée en plus ; chaque coup : Poison II 5 s et feu 4 s. "
                    "Recette : épée de sélénite, cristal de crête, dard de Vesh (en diagonale).",
                    "Vesh Glaive: the drake's stinger for a blade. 23 damage, one more block of reach; each blow: Poison II 5 s and fire 4 s. "
                    "Recipe: selenite sword, crest crystal, Vesh stinger (diagonally)."),
    "vesh_shield": ("Bouclier de Vesh : 1 200 de durabilité ; qui il bloque au corps à corps prend feu (4 s). Recette : 4 membranes, 2 écailles, 1 cristal.",
                    "Vesh Shield: 1,200 durability; whoever it blocks in melee catches fire (4 s). Recipe: 4 membranes, 2 scales, 1 crystal."),
    "vesh_elytra": ("Élytres de Vesh : 640 de durabilité, réparées avec des membranes. En vol plané, sauter donne un battement d'ailes (élan vers l'avant et le haut), "
                    "toutes les 8 s. Recette : des élytres, 6 membranes, 1 cristal.",
                    "Vesh Elytra: 640 durability, repaired with membranes. While gliding, jump for a wing beat (a push forward and up), "
                    "every 8 s. Recipe: elytra, 6 membranes, 1 crystal."),
    "canne_du_val": ("Canne du Val : son leurre éclaire vraiment l'eau autour de lui, et les poissons mordent plus vite (Appât +1). "
                     "Recette : 3 planches de jade, 2 ficelles, 1 pollen de jade.",
                     "Vale Rod: its lure truly lights the water around it, and fish bite sooner (Lure +1). Recipe: 3 jade planks, 2 strings, 1 jade pollen."),
    "canne_des_iles": ("Canne des Îles : Chance de la mer +2 et 15 % des prises doublées. Recette : 3 planches de bois-croissant, 2 voiles nacrés, 1 peau de Sautefaille.",
                       "Isles Rod: Luck of the Sea +2 and 15% of catches doubled. Recipe: 3 crescent planks, 2 pearl veils, 1 Sautefaille skin."),
    "canne_ecarlate": ("Canne écarlate, la meilleure : Appât +2, Chance +3, 25 % des prises doublées, et elle pêche aussi dans la lave "
                       "(anguilles des évents, scories, corail de braise, sanguinite, parfois une écaille de Vesh). Recette : 3 planches calcinées, 2 membranes de Fendécume, 1 lingot de sanguinite.",
                       "Scarlet Rod, the best: Lure +2, Luck +3, 25% of catches doubled, and it fishes in lava too "
                       "(vent eels, slag, ember coral, sanguinite, sometimes a Vesh scale). Recipe: 3 charred planks, 2 Fendecume membranes, 1 sanguinite ingot."),
})
for _p, _fr, _en in ((1, "+5 % de dégâts, +0,5 d'armure, +10 % de minage", "+5% damage, +0.5 armour, +10% mining"),
                     (2, "+10 % de dégâts, +1 d'armure, +20 % de minage", "+10% damage, +1 armour, +20% mining"),
                     (3, "+15 % de dégâts, +1,5 d'armure, +35 % de minage, et la spécialisation", "+15% damage, +1.5 armour, +35% mining, and the specialization"),
                     (4, "+25 % de dégâts, +2 d'armure, +50 % de minage, et un effet solaire (arme enflammée, armure brûlante, pioche qui fond le minerai)",
                      "+25% damage, +2 armour, +50% mining, and a solar effect (burning weapon, scorching armour, a pickaxe that smelts the ore)")):
    _k = "plaque_trempe_%d" % _p
    if _k in JEI:
        JEI[_k] = (JEI[_k][0] + " En plus de la durabilité : " + _fr + ". Voir le guide visuel (U sur la presse ou l'enclume).",
                   JEI[_k][1] + " Besides durability: " + _en + ". See the visual guide (U on the press or the anvil).")
if "plaque_trempe_4" in JEI:
    JEI["plaque_trempe_4"] = (JEI["plaque_trempe_4"][0].replace("sur une pièce trempée III", "sur une pièce de rang plus bas (les rangs sautés sont payés)"),
                              JEI["plaque_trempe_4"][1].replace("on a piece tempered III", "on a piece of any lower rank (skipped ranks are paid)"))
if "enclume_heliorite" in JEI:
    JEI["enclume_heliorite"] = (JEI["enclume_heliorite"][0] + "|Au-delà du maximum : deux enchantements égaux déjà au maximum montent d'un niveau (Tranchant V + V = VI), jusqu'à 10. "
                                "La trempe peut y sauter des rangs (plaque IV sur une pièce neuve = rang IV, chaque rang sauté payé).",
                                JEI["enclume_heliorite"][1] + "|Beyond the maximum: two equal enchantments already at their maximum go one level higher (Sharpness V + V = VI), up to 10. "
                                "Tempering may skip ranks there (plate IV on a fresh piece = rank IV, each skipped rank paid).")
if "phare" in JEI:
    JEI["phare"] = ("Phare des brumes, trois blocs de haut (il faut deux blocs libres au-dessus) : allumé tant que le ciel est ouvert au-dessus de sa lanterne, "
                    "toute la tour éclaire au maximum (lumière 15). " + JEI["phare"][0].split(" : ", 1)[1].split(". ", 1)[1],
                    "Mist Lighthouse, three blocks tall (it needs two free blocks above): lit while the sky is open above its lantern, "
                    "the whole tower shines at full light (15). " + JEI["phare"][1].split(": ", 1)[1].split(". ", 1)[1])
for _a in ("enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite", "presse_trempe"):
    if _a in JEI:
        JEI[_a] = (JEI[_a][0] + "|Exemples avec son écran : touche U sur le bloc.", JEI[_a][1] + "|Examples on its screen: the U key on the block.")

# ---- v2.32.0 - Alexandre, 16/12 00:40: dragons that really burn and hunt, scavengers that hoard, fixed tempering
# costs, falling anvils, the glaive that cleaves, wyvern wings, a seismograph that reads, hauts faits
import advancements232 as _adv
NAMES.update({
    "death.attack.behemothmoon.dragon_fire": ("%1$s a été réduit en cendres par %2$s", "%1$s was burnt to ashes by %2$s"),
    "death.attack.behemothmoon.dragon_fire.item": ("%1$s a été réduit en cendres par %2$s avec %3$s", "%1$s was burnt to ashes by %2$s using %3$s"),
    "behemothmoon.sismographe.lecture": ("%s, vers le %s · signal %s", "%s, to the %s · signal %s"),
    "behemothmoon.sismographe.dir.n": ("nord", "north"), "behemothmoon.sismographe.dir.ne": ("nord-est", "north-east"),
    "behemothmoon.sismographe.dir.e": ("est", "east"), "behemothmoon.sismographe.dir.se": ("sud-est", "south-east"),
    "behemothmoon.sismographe.dir.s": ("sud", "south"), "behemothmoon.sismographe.dir.so": ("sud-ouest", "south-west"),
    "behemothmoon.sismographe.dir.o": ("ouest", "west"), "behemothmoon.sismographe.dir.no": ("nord-ouest", "north-west"),
    "behemothmoon.guide.note.sismographe": ("Sent le Golem de lave à 48 blocs ; signal de redstone 1 à 15. Clic droit : son état, sa distance, sa direction.",
                                            "Feels the Lava Golem within 48 blocks; redstone signal 1 to 15. Right-click: its state, distance and direction."),
    "behemothmoon.vesh.glaive": ("Portée +1 bloc ; chaque coup touche jusqu'à 3 ennemis : Poison II 5 s et feu 4 s",
                                 "Reach +1 block; each blow hits up to 3 enemies: Poison II 5 s and fire 4 s"),
    "behemothmoon.trempe.plaque.saut": ("À l'enclume d'héliorite : peut sauter des rangs (on paie la somme des rangs)",
                                        "At the Heliorite anvil: may skip ranks (the ranks' sum is paid)"),
})
NAMES.update(_adv.lang())
import advancements234 as _adv234
NAMES.update(_adv234.lang())
JEI["drake_de_vesh_spawn_egg"] = (
    "Drake de Vesh : une wyverne de la région écarlate. Un seul par nid, au sommet d'un territoire de 640 blocs (/behemothmoon locate drake) : il y dort. "
    "Il voit à 13 blocs, à 6,5 si vous êtes accroupi ; un coup le réveille. Il épargne les créatures de sa région (charognards, détritivores…) et Varkhûn ; "
    "celles venues d'ailleurs sont des proies.|"
    "Ses attaques : morsure (44), crochet de la queue (19 et Poison), bourrasque d'ailes (16 et recul), souffle de feu qui suit sa proie (12 par souffle, enflamme le sol), "
    "salve de trois braises qui creusent la roche (25 au centre), serres en piqué (29). Plus fort blessé, et avec les Paliers.|"
    "Feu de dragon : la Résistance au feu (potion, pomme dorée enchantée) ne l'arrête pas ; l'ensemble de Vesh en retient la moitié. "
    "Les braises ne creusent que si mobGriefing est actif (obsidienne et blocs à inventaire épargnés).|"
    "Il vous traque jusqu'à 140 blocs de son nid et ne lâche qu'après 10 s sans vous voir. Restez sous son torse et il s'envole d'un battement qui repousse tout autour ; "
    "après un piqué, il se pose à 10 blocs et revient à la charge.|"
    "520 PV à la base, 14 d'armure, insensible au feu. Vaincu : 850 XP, un dard, 2 à 4 cristaux, 4 à 7 membranes, 3 à 6 écailles de Vesh. "
    "Cinq jours plus tard, un autre drake revient dormir dans le nid vide (personne à moins de 96 blocs).",
    "Drake of Vesh: a wyvern of the scarlet region. One per nest, on the summit of a 640-block territory (/behemothmoon locate drake): it sleeps there. "
    "It sees 13 blocks, 6.5 if you crouch; a blow wakes it. It spares the creatures of its region (scavengers, detritivores…) and Varkhûn; "
    "those from elsewhere are prey.|"
    "Its attacks: bite (44), tail hook (19 and Poison), wing gust (16 and knockback), a fire breath that follows its prey (12 a breath, sets the ground alight), "
    "volley of three cinders that dig into the rock (25 at the centre), swooping talons (29). Stronger when hurt, and with Paliers.|"
    "Dragon fire: Fire Resistance (potion, enchanted golden apple) does not stop it; the Vesh set holds back half. "
    "The cinders only dig if mobGriefing is on (obsidian and blocks with an inventory are spared).|"
    "It tracks you up to 140 blocks from its nest and only lets go after 10 s without seeing you. Stay under its chest and it takes off with a wing beat that throws everything back; "
    "after a swoop it lands 10 blocks away and charges again.|"
    "520 HP at base, 14 armour, immune to fire. Defeated: 850 XP, a stinger, 2 to 4 crystals, 4 to 7 membranes, 3 to 6 Vesh scales. "
    "Five days later another drake comes back to sleep in the empty nest (nobody within 96 blocks).")
JEI["varkhun_spawn_egg"] = (
    "Varkhûn : le grand dragon des Terres écarlates, pour l'instant seulement par cet œuf (aucun nid dans le monde). 900 PV à la base, 18 d'armure.|"
    "Ses attaques : morsure (54), fouet de la queue quand on le prend de côté ou de dos (30, projette loin), onde de caldeira (36, projette en l'air), "
    "souffle de la Fournaise (12 par souffle, enflamme le sol), Soleil noir (62 au centre, 13 blocs de rayon, creuse un cratère), piqué (40).|"
    "Après deux attaques à distance, il vient au contact. Il décolle et atterrit d'un battement d'ailes qui repousse tout autour, vous compris. "
    "Feu de dragon : la Résistance au feu ne l'arrête pas. Il épargne les créatures de sa région et le Drake de Vesh.|"
    "Vaincu : 2 500 XP, le Cœur de la Fournaise, 2 à 3 crocs, 7 à 12 écailles.",
    "Varkhûn: the great dragon of the Scarlet Wastes, for now only from this egg (no nest in the world). 900 HP at base, 18 armour.|"
    "Its attacks: bite (54), tail lash when taken from the side or behind (30, throws far), caldera wave (36, throws up), "
    "Furnace breath (12 a breath, sets the ground alight), Black Sun (62 at the centre, 13-block radius, digs a crater), dive (40).|"
    "After two ranged attacks it comes to close quarters. It takes off and lands with a wing beat that throws everything around back, you included. "
    "Dragon fire: Fire Resistance does not stop it. It spares the creatures of its region and the Drake of Vesh.|"
    "Defeated: 2,500 XP, the Heart of the Furnace, 2 to 3 fangs, 7 to 12 scales.")


def _sub(k, pairs):
    fr, en = JEI[k]
    for a, b in pairs:
        assert a in fr or a in en, (k, a)
        fr, en = fr.replace(a, b), en.replace(a, b)
    JEI[k] = (fr, en)


_sub("enclume_sanguinite", (("×1,25 (8 niveaux) ; II : ×1,5 (16) ; III : ×2 (28)", "×1,25 (50 niveaux) ; II : ×1,5 (75) ; III : ×2 (100)"),
                            ("×1.25 (8 levels); II: ×1.5 (16); III: ×2 (28)", "×1.25 (50 levels); II: ×1.5 (75); III: ×2 (100)")))
_sub("enclume_heliorite", (("jamais cumulé avec une autre remise)", "jamais cumulé avec une autre remise ; la trempe garde son prix fixe)"),
                           ("never on top of another discount)", "never on top of another discount; tempering keeps its fixed price)"),
                           ("(48 niveaux avant remise, donc 12 ici)", "(150 niveaux)"), ("(48 levels before the discount, so 12 here)", "(150 levels)"),
                           ("chaque rang sauté payé)", "on paie la somme des rangs : de neuve à IV, 50 + 75 + 100 + 150 = 375 niveaux)"),
                           ("each skipped rank paid)", "the ranks' sum is paid: from fresh to IV, 50 + 75 + 100 + 150 = 375 levels)")))
for _p, _lv in ((1, 50), (2, 75), (3, 100), (4, 150)):
    _k = "plaque_trempe_%d" % _p
    JEI[_k] = (JEI[_k][0] + " Prix fixe : %d niveaux." % _lv, JEI[_k][1] + " Fixed price: %d levels." % _lv)
JEI["sismographe"] = (JEI["sismographe"][0] + "|Clic droit : il dit l'état du golem, sa distance, sa direction (nord, sud-est…) et le signal.",
                      JEI["sismographe"][1] + "|Right-click: it tells the golem's state, distance, direction (north, south-east…) and the signal.")
_sub("charognard_ecarlate_spawn_egg", (("Il s'envole si vous approchez à 6 blocs.", "Il ramasse aussi les objets laissés au sol (8 piles au plus) et les lâche à sa mort. Il s'envole si vous approchez à 6 blocs."),
                                       ("It flies off if you come within 6 blocks.", "It also picks up items left on the ground (8 stacks at most) and drops them when it dies. It flies off if you come within 6 blocks."),
                                       ("Butin : plumes, os.", "Butin : plumes, os, et ce qu'il a ramassé."), ("Loot: feathers, bones.", "Loot: feathers, bones, and whatever it picked up.")))
_sub("vesh_glaive", (("23 de dégâts, un bloc de portée en plus ; chaque coup : Poison II 5 s et feu 4 s.",
                      "28 de dégâts, un bloc de portée en plus ; chaque coup touche jusqu'à 3 ennemis (la cible et 2 autres à 3,5 blocs devant vous) : Poison II 5 s et feu 4 s. Pas de balayage."),
                     ("23 damage, one more block of reach; each blow: Poison II 5 s and fire 4 s.",
                      "28 damage, one more block of reach; each blow hits up to 3 enemies (the target and 2 more within 3.5 blocks in front of you): Poison II 5 s and fire 4 s. No sweep.")))
JEI["vesh_elytra"] = (JEI["vesh_elytra"][0] + "|Sur le dos : de vraies ailes de wyverne, repliées au sol, déployées en vol ; le battement d'ailes se voit, pour vous comme pour les autres joueurs.",
                      JEI["vesh_elytra"][1] + "|On the back: true wyvern wings, folded on the ground, spread in flight; the wing beat shows, for you and for the other players.")
for _a in ("enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite"):
    JEI[_a] = (JEI[_a][0] + "|Elle tombe comme une enclume : sans rien dessous, elle chute et blesse qui se trouve en bas.",
               JEI[_a][1] + "|It falls like an anvil: with nothing beneath, it drops and hurts whoever is below.")

# ---- v2.32.0 - the Val's people (ChatGPT's Val V4 and commerce V5): Séléniens, their twelve posts, the trades, the
# masters' treasures
_JOBS = (("cultivateur", "Cultivateur d’Ilun", "Ilun Grower", "grainier_ilun", "Grainier d’Ilun", "Ilun Seed Bin", "dose le semis : le grain coule du grainier", "measures the sowing: grain spills from the bin"),
         ("patre", "Pâtre des Valcornes", "Valcorne Herder", "abreuvoir", None, None, "sonne le cor au-dessus de l'abreuvoir", "sounds the horn over the trough"),
         ("tisserand", "Tisserand de jade", "Jade Weaver", "metier_jade", None, None, "passe la navette", "throws the shuttle"),
         ("fleuriste", "Fleuriste des cimes", "Canopy Florist", "jardiniere_cimes", "Jardinière des cimes", "Canopy Planter", "dépose le pollen", "lays the pollen"),
         ("passeur", "Passeur des gués", "Ford Ferryman", "borne_gue", "Borne du gué", "Ford Mooring", "sonde le gué de sa pagaie", "sounds the ford with his paddle"),
         ("pecheur", "Pêcheur des racines", "Root Fisher", "vivier_racines", "Vivier des racines", "Root Fish Tank", "range la prise à l'épuisette", "stows the catch with his net"),
         ("accordeur", "Accordeur de pierre", "Stone Tuner", "carillon_echo", "Carillon d’écho", "Echo Chimes", "teste les échos : le carillon chante", "tests the echoes: the chimes sing"),
         ("forgeron", "Forgeron de sélénite", "Selenite Smith", "enclume_selenite", None, None, "frappe le métal : l'enclume jette ses éclats", "strikes the metal: the anvil throws its sparks"),
         ("veilleur", "Veilleur des tanières", "Den Watcher", "borne_tanieres", "Borne des tanières", "Den Waymarker", "relève les sentiers et tourne la borne", "reads the paths and turns the marker"),
         ("soigneur", "Soigneur des frondes", "Frond Healer", "vasque_frondes", "Vasque des frondes", "Frond Basin", "trempe les frondes, qui luisent", "dips the fronds, which glow"),
         ("intendant", "Intendant des départs", "Dispatch Steward", "pupitre_departs", "Pupitre des départs", "Dispatch Desk", "marque un envoi à la cire", "seals a dispatch in wax"),
         ("astronome", "Astronome d’Ilun", "Ilun Astronomer", "cadran_ilun", "Télescope d’Ilun", "Ilun Telescope", "relève un astre, de nuit", "reads a star, at night"))
for _id, _fr, _en, _post, _pfr, _pen, _gfr, _gen in _JOBS:
    NAMES["entity.minecraft.villager.behemothmoon.val_" + _id] = (_fr, _en)
    NAMES["entity.minecraft.villager.val_" + _id] = (_fr, _en)
    if _pfr:
        NAMES["block.behemothmoon." + _post] = (_pfr, _pen)
_SUBS = {"grain": ("Des grains roulent", "Grain rolls"), "cor": ("Le pâtre sonne le rappel", "The herder sounds the call"),
         "navette": ("Une navette glisse", "A shuttle slides"), "pollen": ("Une fleur libère son pollen", "A flower releases its pollen"),
         "pagaie": ("Une pagaie fend l’eau", "A paddle cuts the water"), "vivier": ("Un poisson frétille", "A fish wriggles"),
         "clochette": ("Un carillon résonne", "Chimes ring"), "forge": ("Le forgeron frappe l’enclume", "The smith strikes the anvil"),
         "fanion": ("Un fanion claque", "A pennant snaps"), "frondes": ("Des frondes sont trempées", "Fronds are dipped"),
         "cachet": ("Un cachet frappe le papier", "A seal strikes the paper"), "lunette": ("Une lunette se déploie", "A telescope extends")}
for _k, (_fr, _en) in _SUBS.items():
    NAMES["subtitles.behemothmoon.val." + _k] = (_fr, _en)
_TRESORS = {
    "faucille_ilun": ("Faucille d’Ilun", "Ilun Sickle", "Récolte et replante les cultures mûres dans un carré de 3 × 3. Réserve une graine par plant. Recharge de 12 s.",
                      "Harvests and replants ripe crops in a 3 × 3 square. Keeps one seed per plant. 12 s recharge."),
    "grelot_prairies": ("Grelot des prairies", "Meadow Bell", "Révèle les Valcornes dans un rayon de 44 blocs pendant 15 s, même derrière les arbres. Recharge de 25 s.",
                        "Reveals the Valcornes within 44 blocks for 15 s, even behind trees. 25 s recharge."),
    "bobine_brume": ("Bobine de brume", "Mist Spool", "Accorde 25 s de chute lente aux joueurs alliés et au porteur dans un rayon de 8 blocs. Recharge de 65 s.",
                     "Gives 25 s of slow falling to the bearer and allied players within 8 blocks. 65 s recharge."),
    "rosee_cimes": ("Rosée des cimes", "Canopy Dew", "Fait pousser jusqu’à huit plantes compatibles avec la poudre d’os dans un carré de 5 × 5. Recharge de 60 s.",
                    "Grows up to eight bone-meal-able plants in a 5 × 5 square. 60 s recharge."),
    "amphore_gue": ("Amphore du gué", "Ford Amphora", "Accorde la Grâce du dauphin pendant 35 s au porteur et aux alliés à 8 blocs. Recharge de 70 s.",
                    "Gives Dolphin's Grace for 35 s to the bearer and allies within 8 blocks. 70 s recharge."),
    "nacre_racines": ("Nacre des racines", "Root Pearl", "Révèle les poissons proches et permet de respirer sous l’eau pendant 90 s. Recharge de 110 s.",
                      "Reveals nearby fish and lets you breathe underwater for 90 s. 110 s recharge."),
    "diapason_voutes": ("Diapason des voûtes", "Vault Tuning Fork", "Fait scintiller jusqu’à six minerais de sélénite dans un rayon de 8 blocs pendant une impulsion. Recharge de 45 s.",
                        "Makes up to six selenite ores within 8 blocks sparkle for one pulse. 45 s recharge."),
    "etau_nomade": ("Étau nomade", "Travel Vise", "Consomme une gemme de sélénite pour rendre 15 % de durabilité à l’objet tenu en seconde main. Recharge de 90 s.",
                    "Uses a selenite gem to give back 15% durability to the item in your off hand. 90 s recharge."),
    "lanterne_ronde": ("Lanterne de ronde", "Watch Lantern", "Révèle les créatures hostiles dans un rayon de 24 blocs pendant 12 s. Recharge de 40 s.",
                       "Reveals hostile creatures within 24 blocks for 12 s. 40 s recharge."),
    "encensoir_frondes": ("Encensoir des frondes", "Frond Censer", "Dissipe le poison et régénère les alliés, le porteur et les villageois proches pendant 10 s. Recharge de 90 s.",
                          "Clears poison and regenerates the bearer, allies and nearby villagers for 10 s. 90 s recharge."),
    "sceau_courrier": ("Sceau du courrier", "Courier Seal", "Rappelle les objets que tu viens de jeter à 16 blocs ou moins. Respecte les droits de ramassage. Recharge de 18 s.",
                       "Calls back the items you just dropped within 16 blocks. Respects pickup rights. 18 s recharge."),
    "oculaire_ilun": ("Oculaire d’Ilun", "Ilun Eyepiece", "Donne 3 min de vision nocturne et indique le temps avant la prochaine aube ou le crépuscule. Recharge de 200 s.",
                      "Gives 3 min of night vision and tells the time until the next dawn or dusk. 200 s recharge."),
}
for _k, (_fr, _en, _tfr, _ten) in _TRESORS.items():
    NAMES["item.behemothmoon." + _k] = (_fr, _en)
    NAMES["item.behemothmoon." + _k + ".tip"] = (_tfr, _ten)
NAMES.update({
    "item.behemothmoon.selenien_spawn_egg": ("Œuf d'apparition de Sélénien", "Selenian Spawn Egg"),
    "behemothmoon.val.poste.libre": ("%s : poste libre", "%s: post free"),
    "behemothmoon.val.poste.tenu": ("%s : poste tenu", "%s: post held"),
    "behemothmoon.val.borne.aucun": ("Aucun relevé : sentier fermé tant qu'un veilleur n'est pas passé", "No reading: path closed until a watcher comes by"),
    "behemothmoon.val.borne.ancien": ("Relevé d'il y a %s min, trop ancien : sentier fermé par prudence", "Reading from %s min ago, too old: path closed for safety"),
    "behemothmoon.val.borne.ferme": ("Sentier fermé : un Dragon de jade rôde à %s blocs (relevé d'il y a %s min)", "Path closed: a Jade Dragon roams %s blocks away (reading from %s min ago)"),
    "behemothmoon.val.borne.sur": ("Chemin sûr (relevé d'il y a %s min)", "Path safe (reading from %s min ago)"),
    "behemothmoon.val.oculaire.crepuscule": ("Crépuscule dans %s s", "Dusk in %s s"),
    "behemothmoon.val.oculaire.aube": ("Aube dans %s s", "Dawn in %s s"),
    "behemothmoon.val.etau.usage": ("L'étau en main principale, la pièce usée en seconde main, une gemme de sélénite sur vous.",
                                    "The vise in your main hand, the worn piece in your off hand, a selenite gem on you."),
    "behemothmoon.val.tresor.rien": ("Aucune cible à portée.", "Nothing in reach."),
    "behemothmoon.val.comptoir.max": ("Rang maximal", "Top rank"),
    "behemothmoon.val.comptoir.echanges": ("Échanges", "Trades"),
    "behemothmoon.val.comptoir.lingots": ("Lingots de Béhémoth", "Behemoth ingots"),
    "behemothmoon.val.comptoir.hostilite": ("Hostilité", "Hostility"),
    "behemothmoon.val.comptoir.mefiance": ("Méfiance", "Distrust"),
    "behemothmoon.val.comptoir.entente": ("Bonne entente", "Good terms"),
    "behemothmoon.val.comptoir.hausse": ("Prix majoré de %s %%", "Prices up %s%%"),
    "behemothmoon.val.comptoir.habituel": ("Tarif habituel", "Usual prices"),
    "behemothmoon.val.comptoir.epuise": ("Épuisé", "Sold out"),
    "behemothmoon.val.comptoir.stock": ("Stock  %s / %s", "Stock  %s / %s"),
    "behemothmoon.val.comptoir.maitrise": ("Maîtrise acquise", "Mastery reached"),
    "behemothmoon.val.comptoir.xp": ("+%s XP métier", "+%s trade XP"),
})
JEI["selenien_spawn_egg"] = (
    "Sélénien : un habitant du Val, un vrai villageois, avec trois peaux (turquoise, ivoire, jade) et trois tenues (simple, écharpe, apparat). "
    "Pour l'instant seulement par cet œuf ; les villages viendront plus tard.|"
    "Il prend un métier comme les villageois de l'Overworld : près d'un poste du Val libre (48 blocs au plus), il y va et en devient le résident. "
    "Les douze postes du Val sont réservés aux Séléniens ; un Sélénien ne prend jamais un poste de l'Overworld.|"
    "Aux heures de travail, il se place à son poste et y fait le geste de son métier, avec son bruit et l'effet du poste ; l'astronome travaille la nuit et dort le jour. "
    "Il dort dans un lit, se réapprovisionne à son poste et a ses propres échanges (sans émeraude : troc et lingots de Béhémoth).|"
    "Reproduction comme dans l'Overworld : deux Séléniens nourris (pain, carottes, pommes de terre, betteraves ou pain d'Ilun) et un lit libre. "
    "L'enfant prend la peau d'un parent et une tenue au hasard. Un Sélénien tué par un zombie ne se relève pas en zombie.|"
    "Le frapper fait monter vos prix chez tous les Séléniens : +25 % pendant un jour, +50 % pendant trois jours si vous en tuez un.",
    "Selenian: an inhabitant of the Vale, a true villager, with three skins (turquoise, ivory, jade) and three outfits (plain, scarf, formal). "
    "For now only from this egg; villages will come later.|"
    "He takes a trade like the Overworld's villagers: near a free Vale post (48 blocks at most), he goes to it and becomes its resident. "
    "The twelve Vale posts are kept for the Selenians; a Selenian never takes an Overworld post.|"
    "During work hours he stands at his post and makes his trade's gesture there, with its sound and the post's effect; the astronomer works at night and sleeps by day. "
    "He sleeps in a bed, restocks at his post and has his own trades (no emeralds: barter and Behemoth ingots).|"
    "Breeding as in the Overworld: two fed Selenians (bread, carrots, potatoes, beetroots or Ilun bread) and a free bed. "
    "The child takes a parent's skin and a random outfit. A Selenian killed by a zombie does not rise as a zombie.|"
    "Hitting one raises your prices with every Selenian: +25% for a day, +50% for three days if you kill one.")
for _id, _fr, _en, _post, _pfr, _pen, _gfr, _gen in _JOBS:
    _line_fr = "Poste du %s : un Sélénien sans métier qui le trouve libre y devient %s. Au travail, il %s." % (_fr, _fr, _gfr)
    _line_en = "Post of the %s: a Selenian without a trade who finds it free becomes its %s. At work, he %s." % (_en, _en, _gen)
    if _pfr:
        _click_fr = " Clic : le poste est-il libre ou tenu ?"
        _click_en = " Click: is the post free or held?"
        if _post == "borne_tanieres":
            _click_fr = (" Clic : le dernier relevé du veilleur. Flèche : chemin sûr ; croix : un Dragon de jade chasse à 48 blocs (ou rôde à 24), "
                         "aucun relevé, ou relevé de plus d'un jour.")
            _click_en = (" Click: the watcher's last reading. Arrow: path safe; cross: a Jade Dragon hunts within 48 blocks (or roams within 24), "
                         "no reading, or a reading over a day old.")
        if _post == "vivier_racines":
            _click_fr += " Le pêcheur le remplira de ses prises avec ses tournées à la rivière, plus tard."
            _click_en += " The fisher will fill it with his catches on his river rounds, later."
        JEI[_post] = (_line_fr + _click_fr, _line_en + _click_en)
    elif _post in JEI:
        JEI[_post] = (JEI[_post][0] + "|" + _line_fr, JEI[_post][1] + "|" + _line_en)
for _k, (_fr, _en, _tfr, _ten) in _TRESORS.items():
    JEI[_k] = ("%s : objet de maître, vendu par un Sélénien au rang Maître. %s" % (_fr, _tfr), "%s: a master's item, sold by a Selenian at Master rank. %s" % (_en, _ten))

# ---- v2.33.0 - Alexandre, 19/12 17:14: the Séléniens' size, names, egg and family; the masters' treasures; the
# seismograph's 256 blocks; dragons that break everything; the royal guards, the inn, the musicians, the phonograph
NAMES.update({
    "entity.behemothmoon.selenien": ("Villageois sélénien", "Selenian Villager"),
    "item.behemothmoon.selenien_spawn_egg": ("Œuf de villageois sélénien", "Selenian Villager Spawn Egg"),
    "entity.minecraft.villager.behemothmoon.val_aubergiste": ("Aubergiste du Val", "Vale Innkeeper"),
    "entity.minecraft.villager.val_aubergiste": ("Aubergiste du Val", "Vale Innkeeper"),
    "entity.minecraft.villager.behemothmoon.val_musicien": ("Musicien du Val", "Vale Musician"),
    "entity.minecraft.villager.val_musicien": ("Musicien du Val", "Vale Musician"),
    "behemothmoon.val.tresor.recharge": ("Recharge : %s s", "Recharge: %s s"),
    "behemothmoon.guide.note.sismographe": ("Sent le Golem de lave à 256 blocs ; signal de redstone 1 à 15. Clic droit : son état, sa distance, sa direction.",
                                            "Feels the Lava Golem within 256 blocks; redstone signal 1 to 15. Right-click: its state, distance and direction."),
    # the royal guards
    "entity.behemothmoon.gardien_espadon": ("Gardien royal à l'espadon", "Royal Greatsword Guardian"),
    "entity.behemothmoon.siege_val": ("Siège du Val", "Vale Seat"),
    "entity.behemothmoon.gardien_gantelets": ("Gardien royal aux gantelets", "Royal Gauntlet Guardian"),
    "item.behemothmoon.gardien_espadon_spawn_egg": ("Œuf de Gardien royal à l'espadon", "Royal Greatsword Guardian Spawn Egg"),
    "item.behemothmoon.gardien_gantelets_spawn_egg": ("Œuf de Gardien royal aux gantelets", "Royal Gauntlet Guardian Spawn Egg"),
    # the inn
    "block.behemothmoon.billot_auberge": ("Billot du Val", "Vale Chopping Block"),
    "block.behemothmoon.fourneau_auberge": ("Fourneau à marmite", "Pot Stove"),
    "block.behemothmoon.tireuse_auberge": ("Tireuse à orge", "Barley Tap"),
    "block.behemothmoon.table_auberge": ("Table de l’auberge", "Inn Table"),
    "block.behemothmoon.comptoir_auberge": ("Comptoir de l’auberge", "Inn Counter"),
    "block.behemothmoon.tabouret_val": ("Tabouret du Val", "Vale Stool"),
    "item.behemothmoon.boisson_orge_mousseuse": ("Boisson d’orge mousseuse", "Frothy Barley Drink"),
    "behemothmoon.val.auberge.billot": ("Racines préparées : %s / %s", "Prepared roots: %s / %s"),
    "behemothmoon.val.auberge.fourneau": ("Portions dans la marmite : %s / %s", "Portions in the pot: %s / %s"),
    "behemothmoon.val.auberge.tireuse": ("Chopes tirées : %s / %s", "Mugs drawn: %s / %s"),
    "behemothmoon.val.auberge.table": ("Table dressée : %s / %s", "Table laid: %s / %s"),
    "subtitles.behemothmoon.val.auberge.bouillon": ("La marmite bouillonne", "The pot bubbles"),
    "subtitles.behemothmoon.val.auberge.cle": ("Une clé tinte", "A key jingles"),
    "subtitles.behemothmoon.val.auberge.cloche": ("La cloche du comptoir sonne", "The counter bell rings"),
    "subtitles.behemothmoon.val.auberge.coupe_1": ("Le couperet tranche", "The cleaver chops"),
    "subtitles.behemothmoon.val.auberge.coupe_2": ("Le couperet tranche", "The cleaver chops"),
    "subtitles.behemothmoon.val.auberge.coupe_3": ("Le couperet tranche", "The cleaver chops"),
    "subtitles.behemothmoon.val.auberge.coupe_4": ("Le couperet tranche", "The cleaver chops"),
    "subtitles.behemothmoon.val.auberge.croute": ("Une croûte craque", "A crust crunches"),
    "subtitles.behemothmoon.val.auberge.gorge_1": ("L'aubergiste boit", "The innkeeper drinks"),
    "subtitles.behemothmoon.val.auberge.gorge_2": ("L'aubergiste boit", "The innkeeper drinks"),
    "subtitles.behemothmoon.val.auberge.levier_ferme": ("Le robinet se ferme", "The tap closes"),
    "subtitles.behemothmoon.val.auberge.levier_ouvert": ("Le robinet s'ouvre", "The tap opens"),
    "subtitles.behemothmoon.val.auberge.louche_1": ("La louche tourne", "The ladle stirs"),
    "subtitles.behemothmoon.val.auberge.louche_2": ("La louche tourne", "The ladle stirs"),
    "subtitles.behemothmoon.val.auberge.mie": ("L'aubergiste mange", "The innkeeper eats"),
    "subtitles.behemothmoon.val.auberge.orge": ("L'orge coule", "Barley drink pours"),
    "subtitles.behemothmoon.val.auberge.pas_1": ("Pas", "Footsteps"),
    "subtitles.behemothmoon.val.auberge.pas_2": ("Pas", "Footsteps"),
    "subtitles.behemothmoon.val.auberge.plateau": ("Un plateau est posé", "A tray is set down"),
    "subtitles.behemothmoon.val.auberge.tissu": ("Un tablier froisse", "An apron rustles"),
    "subtitles.behemothmoon.val.auberge.trousseau": ("Un trousseau tinte", "A key ring jingles"),
    "subtitles.behemothmoon.val.musique.accord": ("Un musicien s'accorde", "A musician tunes up"),
    "subtitles.behemothmoon.val.musique.lyre": ("Une lyre joue", "A lyre plays"),
    "subtitles.behemothmoon.val.musique.flute": ("Une flûte de Pan joue", "A pan flute plays"),
    "subtitles.behemothmoon.val.musique.tambour": ("Un tambour bat", "A drum beats"),
    # the phonograph
    "block.behemothmoon.phonographe_ilun": ("Phonographe d’Ilun", "Ilun Phonograph"),
    "screen.behemothmoon.phonographe_ilun": ("Phonographe d’Ilun", "Ilun Phonograph"),
    "screen.behemothmoon.phonographe_ilun.fermer": ("Fermer", "Close"),
    "screen.behemothmoon.phonographe_ilun.mode": ("Changer le mode de lecture", "Change the play mode"),
    "screen.behemothmoon.phonographe_ilun.avant": ("Précédent", "Previous"),
    "screen.behemothmoon.phonographe_ilun.suite": ("Suivant", "Next"),
    "screen.behemothmoon.phonographe_ilun.pause": ("Pause", "Pause"),
    "screen.behemothmoon.phonographe_ilun.lecture": ("Lecture", "Play"),
    "screen.behemothmoon.phonographe_ilun.stop": ("Arrêter", "Stop"),
    "screen.behemothmoon.phonographe_ilun.volume": ("Volume %s %%", "Volume %s%%"),
    "screen.behemothmoon.phonographe_ilun.retour": ("Page précédente", "Previous page"),
    "screen.behemothmoon.phonographe_ilun.page": ("Page suivante", "Next page"),
    "subtitles.behemothmoon.val.phonographe": ("Le phonographe joue", "The phonograph plays"),
    # the Chronicles: the people of the Vale (the lots' own words)
    "behemothmoon.chronicles.seleniens.p6": (
        "Le peuple du Val : les villageois séléniens prennent un métier à un poste du Val (le grainier, l'abreuvoir, le métier à tisser, la forge de sélénite, le comptoir "
        "de l'auberge, le tabouret des musiciens…) et troquent sans émeraude. L'aubergiste accueille les voyageurs, cuisine et sert la boisson d'orge mousseuse ; "
        "les musiciens jouent « Les rives d'Ilun » à la lyre, à la flûte de Pan et au tambour : « Les voyageurs du Croissant chantaient l'autre moitié. Ici, on leur a "
        "gardé leur place. » Les gardiens royaux protègent le Val contre la Légion écarlate.",
        "The people of the Vale: the Selenian villagers take a trade at a Vale post (the seed bin, the trough, the loom, the selenite forge, the inn's counter, "
        "the musicians' stool…) and barter without emeralds. The innkeeper welcomes travellers, cooks and serves the frothy barley drink; "
        "the musicians play “The Shores of Ilun” on the lyre, the pan flute and the drum: “The Crescent's travellers sang the other half. Here, their place has "
        "been kept.” The royal guards protect the Vale against the Scarlet Legion."),
    # v2.35.0 - the soldiers, the golem and the two elders (the lots' own words)
    "behemothmoon.chronicles.seleniens.p7": (
        "La garde du Val : lanciers d'Ilun, remparts, archers des cimes, soigneuses du jardin, mages des prismes, cavaliers et éclaireuses veillent sur le Val. "
        "Au repos, ils suivent en file les pavés de ronde qu'on a posés pour eux. Quatre blocs de sélénite en T et une citrouille sculptée éveillent un golem de sélénite, "
        "qui défend ceux qui l'entourent et tend parfois une fleur aux enfants. Le Gardien des mémoires tient les archives du Val et répond à qui sait l'écouter ; "
        "le Grand Gardien reçoit dans son jardin.",
        "The guard of the Vale: Ilun lancers, ramparts, treetop archers, garden healers, prism mages, riders and scouts watch over the Vale. "
        "At rest they walk in file along the patrol paving laid for them. Four selenite blocks in a T and a carved pumpkin awaken a selenite golem, "
        "which defends those around it and sometimes holds a flower out to the children. The Keeper of Memories tends the Vale's archives and answers those who know how to listen; "
        "the Great Guardian receives visitors in his garden."),
})
# the twelve masters' treasures, end-game now
_TRESORS233 = {
    "faucille_ilun": ("Récolte les cultures mûres dans un carré de 7 × 7 et les replante avec leurs propres graines ; une chance sur deux d'une récolte en plus par plant.",
                      "Harvests ripe crops in a 7 × 7 square and replants them from their own seeds; one chance in two of an extra harvest per plant."),
    "grelot_prairies": ("Fait luire tous les animaux paisibles à 96 blocs pendant 30 s, ceux de Béhémoon compris (Valcornes, Sautefailles du Croissant, Plieurs de cime…) ; "
                        "ceux à 48 blocs viennent à vous et restent près de vous 15 s. Un tintement de cloche à l'activation.",
                        "Makes every peaceful animal within 96 blocks glow for 30 s, Béhémoon's included (Valcornes, Crescent Rift Leapers, Treetop Folders…); "
                        "those within 48 blocks come to you and stay near you for 15 s. A bell's chime when used."),
    "bobine_brume": ("Chute lente et Saut II pendant 60 s, pour vous et les joueurs alliés à 16 blocs. Tenue en main : aucun dégât de chute.",
                     "Slow Falling and Jump Boost II for 60 s, for you and allied players within 16 blocks. Held: no fall damage."),
    "rosee_cimes": ("Fait mûrir d'un coup jusqu'à 24 plantes dans un carré de 9 × 9.", "Ripens up to 24 plants at once in a 9 × 9 square."),
    "amphore_gue": ("Force du Conduit et Grâce du dauphin pendant 3 min, pour vous et les alliés à 16 blocs.",
                    "Conduit Power and Dolphin's Grace for 3 min, for you and allies within 16 blocks."),
    "nacre_racines": ("Respiration aquatique et vision nocturne pendant 8 min ; les créatures aquatiques à 64 blocs luisent 30 s.",
                      "Water Breathing and Night Vision for 8 min; aquatic creatures within 64 blocks glow for 30 s."),
    "diapason_voutes": ("Fait luire à travers la roche jusqu'à 64 minerais à 16 blocs pendant 20 s.",
                        "Makes up to 64 ores within 16 blocks glow through the rock for 20 s."),
    "etau_nomade": ("Contre une gemme de sélénite : rend 40 % de durabilité à l'objet en seconde main, ou 20 % à chaque pièce d'armure portée si la seconde main est vide.",
                    "For a selenite gem: gives back 40% durability to the item in your off hand, or 20% to each armour piece worn if the off hand is empty."),
    "lanterne_ronde": ("Fait luire les créatures hostiles à 96 blocs pendant 40 s.", "Makes hostile creatures within 96 blocks glow for 40 s."),
    "encensoir_frondes": ("Retire les effets néfastes et le feu, puis Régénération II 15 s et Absorption II 60 s : vous, vos alliés, les villageois et vos animaux à 12 blocs.",
                          "Removes harmful effects and fire, then Regeneration II 15 s and Absorption II 60 s: you, your allies, villagers and your pets within 12 blocks."),
    "sceau_courrier": ("Rappelle à vous tous les objets et l'expérience au sol à 32 blocs.", "Calls back to you every item and experience orb on the ground within 32 blocks."),
    "oculaire_ilun": ("Vision nocturne 10 min, tout ce qui vit à 64 blocs luit 20 s, et le temps avant l'aube ou le crépuscule.",
                      "Night Vision for 10 min, every living thing within 64 blocks glows for 20 s, and the time until dawn or dusk."),
}
_RECH = dict(zip(("faucille_ilun", "grelot_prairies", "bobine_brume", "rosee_cimes", "amphore_gue", "nacre_racines", "diapason_voutes", "etau_nomade",
                  "lanterne_ronde", "encensoir_frondes", "sceau_courrier", "oculaire_ilun"), (3, 15, 30, 20, 45, 60, 15, 20, 20, 45, 5, 60)))
for _k, (_tfr, _ten) in _TRESORS233.items():
    _fr, _en = NAMES["item.behemothmoon." + _k]
    NAMES["item.behemothmoon." + _k + ".tip"] = (_tfr, _ten)
    JEI[_k] = ("%s : objet de maître (épique, insensible au feu), vendu par un villageois sélénien au rang Maître. %s Recharge : %d s." % (_fr, _tfr, _RECH[_k]),
               "%s: a master's item (epic, fireproof), sold by a Selenian villager at Master rank. %s Recharge: %d s." % (_en, _ten, _RECH[_k]))
# the Sélénien's egg: his name, his size, his family
JEI["selenien_spawn_egg"] = (
    "Villageois sélénien : un habitant du Val, grand comme un explorateur du Croissant, avec trois peaux (turquoise, ivoire, jade) et trois tenues (simple, écharpe, apparat). "
    "Il porte le nom de son métier (« Villageois sélénien » sans métier). Pour l'instant seulement par cet œuf (en créatif, le clic molette sur un villageois sélénien donne cet œuf).|"
    "Il prend un métier comme les villageois de l'Overworld : près d'un poste du Val libre (48 blocs au plus), il y va et en devient le résident. "
    "Les quatorze postes du Val (dont le comptoir de l'aubergiste et le tabouret du musicien) sont réservés aux villageois séléniens ; ils ne prennent jamais un poste de l'Overworld.|"
    "Aux heures de travail, il se place à son poste et y fait le geste de son métier, avec son bruit et l'effet du poste ; l'astronome travaille la nuit et dort le jour. "
    "Il dort dans un lit et a ses propres échanges (sans émeraude : troc et lingots de Béhémoth). Quand vous tenez un objet qui l'intéresse, il vous regarde et vous tend ce qu'il propose en échange.|"
    "Famille : deux villageois séléniens adultes (avec ou sans métier), un lit à 8 blocs au plus, et de la nourriture de Béhémoon (pain d'Ilun, navets, viandes et poissons du Val…) : "
    "jetez-leur de quoi faire 12 points chacun. Ils se font la cour (cœurs) puis, 7 fois sur 10, un enfant naît ; sinon un nuage de colère : nourrissez-les de nouveau. "
    "L'enfant prend la peau d'un parent et une tenue au hasard.|"
    "Un villageois sélénien tué par un zombie ne se relève pas en zombie, et Villager Recruits n'en fait jamais un noble. "
    "Le frapper fait monter vos prix chez tous les villageois séléniens : +25 % pendant un jour, +50 % pendant trois jours si vous en tuez un ; les gardiens royaux vous prennent alors en chasse 30 s.",
    "Selenian villager: an inhabitant of the Vale, as tall as a Crescent explorer, with three skins (turquoise, ivory, jade) and three outfits (plain, scarf, formal). "
    "He bears his trade's name (“Selenian Villager” without one). For now only from this egg (in creative, middle-click on a Selenian villager gives this egg).|"
    "He takes a trade like the Overworld's villagers: near a free Vale post (48 blocks at most), he goes to it and becomes its resident. "
    "The fourteen Vale posts (with the innkeeper's counter and the musician's stool) are kept for Selenian villagers; they never take an Overworld post.|"
    "During work hours he stands at his post and makes his trade's gesture there, with its sound and the post's effect; the astronomer works at night and sleeps by day. "
    "He sleeps in a bed and has his own trades (no emeralds: barter and Behemoth ingots). When you hold an item he wants, he looks at you and holds out what he offers for it.|"
    "Family: two adult Selenian villagers (with or without a trade), a bed within 8 blocks, and Behemoon food (Ilun bread, turnips, the Vale's meats and fish…): "
    "throw them enough for 12 points each. They court (hearts), then 7 times in 10 a child is born; otherwise a cloud of anger: feed them again. "
    "The child takes a parent's skin and a random outfit.|"
    "A Selenian villager killed by a zombie does not rise as a zombie, and Villager Recruits never makes one a noble. "
    "Hitting one raises your prices with every Selenian villager: +25% for a day, +50% for three days if you kill one; the royal guards then hunt you for 30 s.")
# the seismograph's 256 blocks
_sub("sismographe", (("il sent le Lava Golem à 48 blocs, une fois par seconde. Ses trois cristaux s'allument à 48, 32 et 16 blocs",
                      "il sent le Lava Golem à 256 blocs, une fois par seconde. Ses trois cristaux s'allument à 256, 128 et 64 blocs"),))
_fr, _en = JEI["sismographe"]
if "48" in _en:
    _en = _en.replace("within 48 blocks", "within 256 blocks").replace("at 48, 32 and 16 blocks", "at 256, 128 and 64 blocks")
JEI["sismographe"] = (_fr, _en)
# dragons that break everything
_sub("drake_de_vesh_spawn_egg", (
    ("souffle de feu qui suit sa proie (12 par souffle, enflamme le sol), salve de trois braises qui creusent la roche (25 au centre)",
     "souffle de feu qui suit sa proie jusqu'à 32 blocs, au sol ou en vol stationnaire (22 par souffle, brûle et perce les blocs qui vous cachent), salve de trois braises qui creusent la roche (41 au centre)"),
    ("a fire breath that follows its prey (12 a breath, sets the ground alight), volley of three cinders that dig into the rock (25 at the centre)",
     "a fire breath that follows its prey up to 32 blocks, on the ground or hovering (22 a breath, burns through the blocks that hide you), volley of three cinders that dig into the rock (41 at the centre)"),
    ("Les braises ne creusent que si mobGriefing est actif (obsidienne et blocs à inventaire épargnés).",
     "Il casse tout, quelle que soit la règle mobGriefing, sauf les blocs à inventaire (coffres, fours…) et les blocs incassables : arbres et murs ne l'arrêtent pas, il creuse jusqu'à vous sous terre."),
    ("The cinders only dig if mobGriefing is on (obsidian and blocks with an inventory are spared).",
     "It breaks everything, whatever the mobGriefing rule, except blocks with an inventory (chests, furnaces…) and unbreakable blocks: trees and walls do not stop it, it digs down to you underground."),
    ("Il vous traque jusqu'à 140 blocs de son nid et ne lâche qu'après 10 s sans vous voir.", "Il vous traque jusqu'à 180 blocs de son nid, même hors de vue ; si vous volez ou fuyez, il s'envole à votre poursuite."),
    ("It tracks you up to 140 blocks from its nest and only lets go after 10 s without seeing you.", "It tracks you up to 180 blocks from its nest, even out of sight; if you fly or run, it takes off after you."),
))
_sub("varkhun_spawn_egg", (
    ("fouet de la queue quand on le prend de côté ou de dos (30, projette loin), onde de caldeira (36, projette en l'air), ",
     "fouet de la queue qui balaie ses flancs et son dos à 13 blocs (34, projette loin), onde de caldeira (42, projette en l'air, fend le sol), rugissement de feu et d'ailes (24 et recul à 15 blocs), "),
    ("tail lash when taken from the side or behind (30, throws far), caldera wave (36, throws up), ",
     "tail lash sweeping its flanks and back within 13 blocks (34, throws far), caldera wave (42, throws up, splits the ground), roar of fire and wings (24 and knockback within 15 blocks), "),
    ("souffle de la Fournaise (12 par souffle, enflamme le sol), Soleil noir (62 au centre, 13 blocs de rayon, creuse un cratère), piqué (40).",
     "souffle de la Fournaise jusqu'à 52 blocs, au sol comme en vol (22 par souffle, brûle et perce ce qui vous cache), Soleil noir (90 au centre, 16 blocs de rayon, creuse un grand cratère), piqué (40)."),
    ("Furnace breath (12 a breath, sets the ground alight), Black Sun (62 at the centre, 13-block radius, digs a crater), dive (40).",
     "Furnace breath up to 52 blocks, on the ground and in flight (22 a breath, burns through what hides you), Black Sun (90 at the centre, 16-block radius, digs a large crater), dive (40)."),
    ("Après deux attaques à distance, il vient au contact.",
     "Après deux attaques à distance, il charge au contact à travers arbres, murs et roche. Il casse tout (sauf les blocs à inventaire et les incassables), quelle que soit la règle mobGriefing, "
     "et creuse jusqu'à vous même 200 blocs sous terre. Si vous volez, fuyez ou montez, il s'envole, vous crache du feu et pique sur vous, puis se pose près de vous."),
    ("After two ranged attacks it comes to close quarters.",
     "After two ranged attacks it charges to close quarters through trees, walls and rock. It breaks everything (but blocks with an inventory and unbreakable ones), whatever the mobGriefing rule, "
     "and digs down to you even 200 blocks underground. If you fly, run or climb, it takes off, breathes fire at you and dives on you, then lands near you."),
))
# the royal guards
JEI["gardien_espadon_spawn_egg"] = (
    "Gardien royal à l'espadon : un des deux gardiens royaux du Val. Pour l'instant seulement par cet œuf. Il garde la place où on l'a posé et y revient après l'alerte.|"
    "Il protège les villageois séléniens et les joueurs : il attaque la Légion écarlate, les monstres, les créatures qui chassent un joueur ou un villageois, "
    "et quiconque frappe un villageois sélénien ou un gardien (un joueur en survie, pendant 30 s). Jamais un villageois, l'animal d'un joueur, un autre gardien ou un creeper.|"
    "Au repos, il se tient l'épée plantée devant lui, les deux mains sur la poignée ; face à un ennemi, il se met en garde.|"
    "Il couvre le terrain dégagé : de 4,5 à 11 blocs, il fond sur l'ennemi d'un dash et frappe dans la foulée ; au contact, il taille d'un coup, se rapproche et retaille, "
    "ou abat le fendant à deux mains (un coup lourd). La triple taille (trois coups, le dernier en pivot, qui balaie large) seulement quand il est sûr de toucher : "
    "l'ennemi tout près, devant lui, presque immobile. Ses coups laissent des traînées de jade.|"
    "Valeurs d'essai : 320 PV, 18 d'armure, 20 d'attaque (taille 22 ; fendant 44 ; triple taille 18, 18 puis 26).",
    "Royal Greatsword Guardian: one of the Vale's two royal guards. For now only from this egg. He keeps the place where he was set down and comes back to it after an alarm.|"
    "He protects the Selenian villagers and the players: he attacks the Scarlet Legion, monsters, creatures hunting a player or a villager, "
    "and whoever strikes a Selenian villager or a guard (a player in survival, for 30 s). Never a villager, a player's pet, another guard or a creeper.|"
    "At rest he stands with his sword planted before him, both hands on the grip; facing a foe, he comes on guard.|"
    "He covers the open ground: from 4.5 to 11 blocks he rushes the foe with a dash and strikes straight after; at close quarters he cuts once, closes in and cuts again, "
    "or brings down the two-handed overhead cut (one heavy blow). The triple cut (three blows, the last one pivoting, sweeping wide) only when he is sure to hit: "
    "the foe very close, before him, hardly moving. His blows leave jade trails.|"
    "Test values: 320 HP, 18 armour, 20 attack (cut 22; overhead cut 44; triple cut 18, 18 then 26).")
JEI["gardien_gantelets_spawn_egg"] = (
    "Gardien royal aux gantelets : un des deux gardiens royaux du Val. Pour l'instant seulement par cet œuf. Il garde la place où on l'a posé et y revient après l'alerte.|"
    "Mêmes amis et mêmes ennemis que le gardien à l'espadon. Lui dégage le passage quand l'ennemi presse : direct, crochet ou uppercut, une à trois frappes "
    "(après une touche, 72 % de chances d'enchaîner, puis 45 %), sans répéter le même coup ; la série s'arrête si l'ennemi recule.|"
    "Le grand coup de pied projette l'ennemi touché quelques blocs en arrière (toutes les 5 s, moins loin s'il résiste au recul) ; le fracas est un saut qui frappe le sol autour de lui "
    "(toutes les 6 s, s'il a la place de sauter).|"
    "Valeurs d'essai : 320 PV, 18 d'armure, 20 d'attaque (direct 16, crochet 18, uppercut 22, coup de pied 26, fracas 32).",
    "Royal Gauntlet Guardian: one of the Vale's two royal guards. For now only from this egg. He keeps the place where he was set down and comes back to it after an alarm.|"
    "Same friends and same foes as the greatsword guardian. He clears the way when the foe presses in: jab, hook or uppercut, one to three blows "
    "(after a hit, a 72% chance to go on, then 45%), never the same blow twice in a row; the series stops if the foe steps back.|"
    "The great kick throws the struck foe a few blocks back (every 5 s, less far if it resists knockback); the crash is a leap that strikes the ground around him "
    "(every 6 s, if he has room to jump).|"
    "Test values: 320 HP, 18 armour, 20 attack (jab 16, hook 18, uppercut 22, kick 26, crash 32).")
# the inn, the stool, the phonograph
_POST_FR = "Un villageois sélénien sans métier qui le trouve libre devient "
_POST_EN = "A Selenian villager without a trade who finds it free becomes "
JEI["comptoir_auberge"] = (
    "Comptoir de l'auberge : le poste de l'Aubergiste du Val. " + _POST_FR + "Aubergiste.|"
    "Autour de son comptoir (12 blocs), l'aubergiste fait tourner l'auberge avec les autres meubles : il coupe les racines au billot, fait mijoter la marmite du fourneau, "
    "tire les chopes à la tireuse et sert les repas sur les tables ; chaque meuble ne sert qu'à un aubergiste à la fois. Sans rien à faire, il mange une bouchée ou boit une gorgée, "
    "et il salue les joueurs qui viennent au comptoir, ou fait un tour dans son auberge.|Il vend la boisson d'orge mousseuse, des plats, des meubles d'auberge et, au rang Maître, le phonographe d'Ilun.",
    "Inn Counter: the Vale Innkeeper's post. " + _POST_EN + "an Innkeeper.|"
    "Around his counter (12 blocks), the innkeeper runs the inn with the other furniture: he cuts roots at the chopping block, simmers the stove's pot, "
    "draws mugs at the barley tap and serves meals on the tables; each piece serves one innkeeper at a time. With nothing to do, he eats a bite or takes a sip, "
    "and greets the players who come to the counter, or takes a stroll through his inn.|He sells the frothy barley drink, dishes, inn furniture and, at Master rank, the Ilun phonograph.")
JEI["billot_auberge"] = ("Billot du Val : l'aubergiste y coupe quatre rondelles de racines ; au quatrième coup, une portion est prête (4 au plus). Clic : les portions prêtes.",
                         "Vale Chopping Block: the innkeeper cuts four slices of roots on it; at the fourth blow, a portion is ready (4 at most). Click: the portions ready.")
JEI["fourneau_auberge"] = ("Fourneau à marmite : l'aubergiste y fait mijoter une portion préparée au billot, qui devient une portion de ragoût (4 au plus). Il éclaire un peu. Clic : les portions.",
                           "Pot Stove: the innkeeper simmers a portion prepared at the chopping block in it, which becomes a portion of stew (4 at most). It gives a little light. Click: the portions.")
JEI["tireuse_auberge"] = ("Tireuse à orge : l'aubergiste y tire une chope de boisson d'orge mousseuse (4 au plus). Clic droit : prenez une chope tirée.",
                          "Barley Tap: the innkeeper draws a mug of frothy barley drink at it (4 at most). Right-click: take a drawn mug.")
JEI["table_auberge"] = ("Table de l'auberge : l'aubergiste y apporte un repas de la marmite et la dresse. Clic droit sur une table dressée : le repas est à vous (pain d'Ilun, navet nacré rôti, viande de Valcorne cuite).",
                        "Inn Table: the innkeeper brings a meal from the pot and lays it. Right-click a laid table: the meal is yours (Ilun bread, roasted pearl turnip, cooked Valcorne meat).")
JEI["boisson_orge_mousseuse"] = ("Boisson d'orge mousseuse : tirée par l'aubergiste à la tireuse, ou achetée. 4 de nourriture et Régénération 10 s.",
                                 "Frothy Barley Drink: drawn by the innkeeper at the barley tap, or bought. 4 food and Regeneration for 10 s.")
JEI["tabouret_val"] = (
    "Tabouret du Val : le poste du Musicien du Val. " + _POST_FR + "Musicien. Son instrument dépend de sa tenue : simple la lyre, écharpe la flûte de Pan, apparat le tambour.|"
    "Aux heures de travail, un musicien donne un concert à son tabouret avec les musiciens libres à 16 blocs (un par instrument) : la lyre s'assoit sur le tabouret, "
    "les autres se tiennent de part et d'autre, tournés comme le tabouret. Ils s'accordent, jouent « Les rives d'Ilun » (deux fois en trio) et saluent ensemble.|"
    "Les joueurs qui écoutent à 16 blocs reçoivent Régénération I. Pas de concert à 16 blocs d'un phonographe qui joue ; une alerte l'arrête.|"
    "On s'y assoit : clic droit pour s'asseoir, accroupi pour se lever. Les villageois séléniens et les aubergistes sans rien à faire vont s'asseoir sur un tabouret libre "
    "à 10 blocs, de 30 à 90 s, tournés vers la table ou le comptoir voisin ; ils se lèvent pour le travail, la nuit, le danger ou un concert à ce tabouret.",
    "Vale Stool: the Vale Musician's post. " + _POST_EN + "a Musician. His instrument depends on his outfit: plain the lyre, scarf the pan flute, formal the drum.|"
    "During work hours, a musician gives a concert at his stool with the free musicians within 16 blocks (one per instrument): the lyre sits on the stool, "
    "the others stand on either side, facing the way the stool faces. They tune, play “The Shores of Ilun” (twice as a trio) and bow together.|"
    "Players listening within 16 blocks get Regeneration I. No concert within 16 blocks of a playing phonograph; an alarm stops it.|"
    "You can sit on it: right-click to sit, sneak to get up. Selenian villagers and innkeepers with nothing to do go and sit on a free stool "
    "within 10 blocks for 30 to 90 s, facing the table or counter beside it; they get up for work, the night, danger or a concert at that stool.")
JEI["phonographe_ilun"] = (
    "Phonographe d'Ilun : clic droit pour choisir un air ; on peut fermer l'écran et continuer à l'écouter (16 blocs autour). Le choix est commun à tous les joueurs autour de ce phonographe.|"
    "Lecture, pause, arrêt, précédent, suivant, volume, et trois modes : liste, en boucle, un seul titre. Quatre airs du Val pour l'instant ; d'autres viendront.",
    "Ilun Phonograph: right-click to choose a tune; you can close the screen and keep listening (16 blocks around). The choice is shared by every player around this phonograph.|"
    "Play, pause, stop, previous, next, volume, and three modes: list, loop, single track. Four tunes of the Vale for now; more will come.")


FAUNA_LOOT = {
    "fauchecendre": [("minecraft:leather", 1, 3), ("minecraft:bone", 1, 2), ("behemothmoon:viande_de_tusker", 1, 2)],
    "charognard_ecarlate": [("minecraft:feather", 1, 3), ("minecraft:bone", 0, 1)],
    "detritivore_volcanique": [("minecraft:bone_meal", 1, 3)],
    "prionosuchus_des_greves": [("minecraft:leather", 1, 3), ("behemothmoon:viande_de_tusker", 0, 2)],
    "mosasaure_des_gouffres": [("minecraft:bone", 3, 6), ("behemothmoon:raw_sanguinite", 1, 2)],
    "tarantule_des_failles": [("minecraft:string", 2, 4), ("minecraft:spider_eye", 0, 2)],
    "lava_golem": [("minecraft:basalt", 2, 5), ("minecraft:magma_block", 1, 2), ("behemothmoon:lunar_coal", 1, 3), ("behemothmoon:coeur_de_lava_golem", 1, 1), ("behemothmoon:fragment_de_basalte", 1, 3)],
    "roussette_des_fumerolles": [("minecraft:bone_meal", 1, 2), ("minecraft:phantom_membrane", 0, 1)],
    "gecko_des_lianes": [("behemothmoon:liane_ecarlate", 1, 2)],
    "queue_de_gecko": [],
}


def fauna_data():
    item = os.path.join(ASSETS, "models", "item")
    for egg in FAUNA_NAMES:
        write(os.path.join(item, egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    lt = os.path.join(DATA, "loot_tables", "entities")
    for sid, drops in FAUNA_LOOT.items():
        pools = []
        for name, lo, hi in drops:
            fn = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
                  {"function": "minecraft:looting_enchant", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]
            pools.append({"rolls": 1, "entries": [{"type": "minecraft:item", "name": name, "functions": fn}]})
        write(os.path.join(lt, sid + ".json"), {"type": "minecraft:entity", "pools": pools})


sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "v235"))
import noms as _v235          # v2.35.0 - the ten deliveries of 21/12
NAMES.update(_v235.NAMES)
JEI.update(_v235.JEI)
_v235._t.apply(JEI)
import importlib.util as _iu   # v2.36.0 - Alexandre's message of 22/12
_sp = _iu.spec_from_file_location("textes236", os.path.join(os.path.dirname(os.path.abspath(__file__)), "v236", "textes.py")); _v236 = _iu.module_from_spec(_sp); _sp.loader.exec_module(_v236)
NAMES.update(_v236.NAMES)
JEI.update(_v236.JEI)


def lang():
    keys_fr, keys_en = {}, {}
    for k, (fr, en) in NAMES.items():
        keys_fr[k], keys_en[k] = fr, en
    for item, (fr, en) in JEI.items():
        for i, (pf, pe) in enumerate(zip(fr.split("|"), en.split("|"))):
            k = f"jei.behemothmoon.info.{item}" + ("" if i == 0 else f".{i + 1}")
            keys_fr[k], keys_en[k] = pf, pe
    for code in ("fr_fr", "fr_ca", "en_us"):
        p = os.path.join(ASSETS, "lang", code + ".json")
        d = read(p)
        # paragraphs of an earlier text that are gone now
        for k in [k for k in d if k.startswith("jei.behemothmoon.info.") and k.rsplit(".", 1)[-1].isdigit()]:
            del d[k]
        d.update(keys_en if code == "en_us" else keys_fr)
        write(p, d)
    with open(os.path.join(RES, "behemothmoon_creatures", "jei_info.json"), "w", encoding="utf-8") as f:
        json.dump(sorted(JEI), f, indent=1)
        f.write("\n")


def textures(delivery):
    for name in ("paillette_voute", "mousse_douce"):
        src = os.path.join(delivery, "assets", "behemothmoon", "textures", "item", name + ".png")
        if os.path.exists(src):
            shutil.copyfile(src, os.path.join(ASSETS, "textures", "item", name + ".png"))


if __name__ == "__main__":
    textures(sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "..", "delivery4"))
    models()
    loot()
    recipes()
    tags()
    legion_data()
    fauna_data()
    lang()
    print("vale 2.21 data:", len(JEI), "JEI pages")
