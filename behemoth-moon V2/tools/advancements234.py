"""v2.34.0 - hauts faits for (nearly) everything (Alexandre, 19/12: "des défis pour tout, en t'inspirant des défis de
l'Overworld, et de nouveaux pour à peu près tous les blocs" - a full heliorite armour gave nothing). Four new tabs:
Équipement, Nature et table, Faune, Le peuple du Val; every item checked against the mod's item models.
Titles in lang(): tools/vale221_data.py imports it.   python3 tools/advancements234.py"""
import json, os
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
D = os.path.join(ROOT, "src/main/resources/data/behemothmoon/advancements")
ITEMS = {f[:-5] for f in os.listdir(os.path.join(ROOT, "src/main/resources/assets/behemothmoon/models/item"))}
B = "behemothmoon:"


def ok(*items):
    for i in items:
        assert i in ITEMS, i
    return items


def has(*items):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [B + i for i in ok(*items)]}]}}


def eat(*items):
    return {"trigger": "minecraft:consume_item", "conditions": {"item": {"items": [B + i for i in ok(*items)]}}}


def placed(*blocks):
    return {"trigger": "minecraft:placed_block", "conditions": {"location": [
        {"condition": "minecraft:location_check", "predicate": {"block": {"blocks": [B + b for b in ok(*blocks)]}}}]}}


def kill(entity):
    return {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": [
        {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"type": B + entity}}]}}


def caught(*items):
    return {"trigger": "minecraft:fishing_rod_hooked", "conditions": {"item": {"items": [B + i for i in ok(*items)]}}}


def biome(b):
    return {"trigger": "minecraft:location", "conditions": {"player": [
        {"condition": "minecraft:entity_properties", "entity": "this", "predicate": {"location": {"biome": B + b}}}]}}


def event(name):
    return {"trigger": "behemothmoon:event", "conditions": {"event": name}}


def arrive():
    return {"trigger": "minecraft:changed_dimension", "conditions": {"to": "behemothmoon:behemoon"}}


ADV = []   # (id, parent, icon, frame, criteria, every, FR title, FR desc, EN title, EN desc[, background])


def add(aid, parent, icon, frame, crit, every, frt, frd, ent, end, bg=None):
    ADV.append((aid, parent, icon, frame, crit, every, frt, frd, ent, end, bg))


# ---------------------------------------------------------------- tab 1: gear
add("equipement", None, "selenite_pickaxe", "task", {"a": arrive()}, False, "Équipement de Béhémoon", "Les minerais, les armes et les armures de la lune.",
    "Gear of Béhémoon", "The moon's ores, weapons and armour.", "behemothmoon:textures/block/lunar_stone_bricks.png")
MATS = [("selenite", "selenite_gem", "sélénite", "Selenite", "du Val", "of the Vale"), ("lunar_silver", "lunar_silver_ingot", "argent lunaire", "Lunar Silver", "des mers", "of the Seas"),
        ("sanguinite", "sanguinite_ingot", "sanguinite", "Sanguinite", "écarlate", "Scarlet"), ("heliorite", "heliorite", "héliorite", "Heliorite", "solaire", "Solar")]
prev = "equipement"
for m, ingot, fr, en, frad, enad in MATS:
    de = "d'" if fr[0] in "aeéhi" else "de "
    what = {"selenite": "une gemme de sélénite", "lunar_silver": "un lingot d'argent lunaire", "sanguinite": "un lingot de sanguinite", "heliorite": "de l'héliorite"}[m]
    add(f"{m}_matiere", prev, ingot, "task", {"a": has(ingot)}, False, f"Matière {frad}", f"Obtenir {what}.",
        f"Matter {enad}", f"Get {en.lower()}{' gem' if m == 'selenite' else ' ingot' if m != 'heliorite' else ''}.")
    add(f"{m}_bloc", f"{m}_matiere", f"{m}_block", "task", {"a": has(f"{m}_block")}, False, f"Un bloc {de}{fr}", f"Compacter un bloc {de}{fr}.",
        f"A Block of {en}", f"Compact a block of {en.lower()}.")
    add(f"{m}_pioche", f"{m}_matiere", f"{m}_pickaxe", "task", {"a": has(f"{m}_pickaxe")}, False, f"Pioche {de}{fr}", f"Fabriquer une pioche {de}{fr}.",
        f"{en} Pickaxe", f"Craft a {en.lower()} pickaxe.")
    add(f"{m}_epee", f"{m}_matiere", f"{m}_sword", "task", {"a": has(f"{m}_sword")}, False, f"Lame {frad}", f"Fabriquer une épée {de}{fr}.",
        f"Blade {enad}", f"Craft a {en.lower()} sword.")
    tools = ["sword", "pickaxe", "axe", "shovel", "hoe"]
    add(f"{m}_outils", f"{m}_pioche", f"{m}_axe", "goal", {t: has(f"{m}_{t}") for t in tools}, True, f"Outillage {de}{fr}",
        f"Avoir l'épée, la pioche, la hache, la pelle et la houe {de}{fr}.", f"{en} Toolkit", f"Have the {en.lower()} sword, pickaxe, axe, shovel and hoe.")
    pieces = ["helmet", "chestplate", "leggings", "boots"]
    add(f"{m}_armure", f"{m}_matiere", f"{m}_chestplate", "task", {"a": has(*[f"{m}_{p}" for p in pieces])}, False, f"Vêtu {de}{fr}",
        f"Fabriquer une pièce d'armure {de}{fr}.", f"Suited in {en}", f"Craft a piece of {en.lower()} armour.")
    add(f"{m}_armure_complete", f"{m}_armure", f"{m}_helmet", "goal", {p: has(f"{m}_{p}") for p in pieces}, True, f"Couvert {de}{fr}",
        f"Avoir le casque, le plastron, les jambières et les bottes {de}{fr}.", f"Cover Me with {en}", f"Have the {en.lower()} helmet, chestplate, leggings and boots.")
    prev = f"{m}_matiere"
add("toutes_armures", "heliorite_armure_complete", "heliorite_chestplate", "challenge",
    {f"{m}_{p}": has(f"{m}_{p}") for m, *_ in MATS for p in ("helmet", "chestplate", "leggings", "boots")}, True,
    "Garde-robe lunaire", "Avoir les quatre armures complètes de Béhémoon : sélénite, argent lunaire, sanguinite et héliorite.",
    "Lunar Wardrobe", "Have Béhémoon's four full armours: selenite, lunar silver, sanguinite and heliorite.")
add("tous_outils", "heliorite_outils", "heliorite_pickaxe", "challenge",
    {f"{m}_{t}": has(f"{m}_{t}") for m, *_ in MATS for t in ("sword", "pickaxe", "axe", "shovel", "hoe")}, True,
    "Maître outilleur", "Avoir tous les outils et toutes les épées de Béhémoon.", "Master Toolsmith", "Have every tool and sword of Béhémoon.")
add("gabarit_heliorite", "heliorite_matiere", "heliorite_upgrade_smithing_template", "goal", {"a": has("heliorite_upgrade_smithing_template")}, False,
    "Le gabarit solaire", "Obtenir un gabarit d'amélioration en héliorite.", "The Solar Template", "Get a heliorite upgrade template.")
add("charbon_lunaire", "equipement", "lunar_coal", "task", {"a": has("lunar_coal")}, False, "Charbon de lune", "Extraire du charbon lunaire.", "Moon Coal", "Mine lunar coal.")
add("cristaux", "equipement", "crescent_crystal", "goal", {c: has(c) for c in ("crescent_crystal", "lumen_crystal", "scarlet_crystal")}, True,
    "Trois éclats", "Avoir un cristal du Croissant, un cristal de lumen et un cristal écarlate.", "Three Gleams", "Have a Crescent crystal, a lumen crystal and a scarlet crystal.")

# ---------------------------------------------------------------- tab 2: nature and table
add("nature", None, "jade_sapling", "task", {"a": arrive()}, False, "Nature et table de Béhémoon", "Les bois, les cultures, les fleurs, la pierre et la cuisine de la lune.",
    "Nature and Table of Béhémoon", "The moon's woods, crops, flowers, stone and cooking.", "behemothmoon:textures/block/jade_planks.png")
for w, fr, en in (("jade", "de jade", "Jade"), ("crescent", "du Croissant", "Crescent"), ("charred", "calciné", "Charred")):
    add(f"bois_{w}", "nature", f"{w}_log", "task", {"a": has(f"{w}_log")}, False, f"Bois {fr}", f"Couper une bûche {fr}.", f"{en} Wood", f"Cut a {en.lower()} log.")
    add(f"etabli_{w}", f"bois_{w}", f"{w}_crafting_table", "task", {"a": has(f"{w}_crafting_table")}, False, f"Établi {fr}", f"Fabriquer un établi {fr}.",
        f"{en} Workbench", f"Craft a {en.lower()} crafting table.")
    add(f"bateau_{w}", f"etabli_{w}", f"{w}_boat", "task", {"a": has(f"{w}_boat", f"{w}_chest_boat")}, False, f"Barque {fr}", f"Fabriquer un bateau {fr}.",
        f"{en} Boat", f"Craft a {en.lower()} boat.")
    add(f"coffre_{w}", f"etabli_{w}", f"{w}_chest", "task", {"a": has(f"{w}_chest")}, False, f"Coffre {fr}", f"Fabriquer un coffre {fr}.",
        f"{en} Chest", f"Craft a {en.lower()} chest.")
    add(f"porte_{w}", f"etabli_{w}", f"{w}_door", "task", {"a": placed(f"{w}_door")}, False, f"Une porte {fr}", f"Poser une porte {fr}.",
        f"A {en} Door", f"Place a {en.lower()} door.")
add("trois_bois", "nature", "crescent_planks", "goal", {"a": has("jade_planks"), "b": has("crescent_planks"), "c": has("charred_planks")}, True,
    "Les trois forêts", "Avoir des planches de jade, du Croissant et calcinées.", "The Three Forests", "Have jade, Crescent and charred planks.")
add("terre_du_val", "nature", "selenian_farmland", "task", {"a": has("selenian_soil", "selenian_farmland", "selenian_grass_block")}, False,
    "Terre du Val", "Ramasser de la terre sélénienne.", "Soil of the Vale", "Gather Selenian soil.")
CROPS = [("orge_ilun", "Orge d'Ilun", "Ilun Barley"), ("feve_treille", "Fève de treille", "Trellis Bean"), ("navet_nacre", "Navet nacré", "Pearl Turnip"),
         ("melon_lanterne", "Melon-lanterne", "Lantern Melon"), ("seigle_embruns", "Seigle des embruns", "Spray Rye"),
         ("prunelle_du_croissant", "Prunelle du Croissant", "Crescent Sloe"), ("lamelle_varech_du_croissant", "Varech du Croissant", "Crescent Kelp")]
for c, fr, en in CROPS:
    add(f"recolte_{c}", "terre_du_val", c, "task", {"a": has(c)}, False, fr, f"Récolter : {fr.lower()}.", en, f"Harvest: {en.lower()}.")
add("grenier_lunaire", "recolte_orge_ilun", "fourrage_val", "challenge", {c: has(c) for c, _, _ in CROPS}, True,
    "Grenier lunaire", "Récolter les sept cultures de Béhémoon.", "Lunar Granary", "Harvest Béhémoon's seven crops.")
FLOWERS = ("moon_lily", "dawn_tulip", "night_orchid", "moon_violet", "moonbloom", "starpetal", "selenite_rose", "starlace", "star_anemone", "violet_tuft", "ember_bloom", "lunar_lily")
add("fleur", "nature", "moon_lily", "task", {"a": has(*FLOWERS)}, False, "Fleur de lune", "Cueillir une fleur de Béhémoon.", "Moon Flower", "Pick a flower of Béhémoon.")
add("bouquet", "fleur", "starpetal", "challenge", {f: has(f) for f in FLOWERS}, True, "Bouquet lunaire", "Cueillir les douze fleurs de Béhémoon.",
    "Lunar Bouquet", "Pick Béhémoon's twelve flowers.")
STONES = ("lunar_stone_bricks", "polished_lunar_stone", "chiseled_lunar_stone", "cracked_lunar_stone_bricks", "deep_lunar_stone_bricks",
          "polished_deep_lunar_stone", "polished_selenite", "selenite_pillar")
add("macon", "nature", "lunar_stone_bricks", "task", {"a": has(*STONES)}, False, "Maçon lunaire", "Tailler de la pierre de lune.", "Lunar Mason",
    "Cut some moon stone.")
add("tailleur", "macon", "chiseled_lunar_stone", "goal", {s: has(s) for s in STONES}, True, "Tailleur de pierre", "Avoir toutes les pierres taillées de Béhémoon.",
    "Stonecutter", "Have every cut stone of Béhémoon.")
add("lanterne", "nature", "moon_lantern", "task", {"a": placed("moon_lantern", "firefly_jar")}, False, "Lumières de lune", "Poser une lanterne de lune ou un bocal de lucioles.",
    "Moonlights", "Place a moon lantern or a firefly jar.")
FOODS = ("pain_ilun", "pain_des_embruns", "ragout_treille", "compote_de_prunelles", "navet_nacre_roti", "tranche_melon_lanterne", "viande_valcorne_cuite",
         "viande_de_tusker_rotie", "viande_de_tusker_fumee", "sautefaille_cuit", "ration_des_iles", "filet_sale", "poisson_seche", "boisson_orge_mousseuse",
         "truite_ilun_cuit", "poisson_jade_cuit", "hareng_de_brume_cuit", "gobie_des_greves_cuit", "voilier_des_brisants_cuit", "hareng_de_braise_cuit")
add("pain_ilun", "nature", "pain_ilun", "task", {"a": eat("pain_ilun")}, False, "Le pain d'Ilun", "Manger du pain d'Ilun.", "Ilun Bread", "Eat Ilun bread.")
add("ragout", "pain_ilun", "ragout_treille", "task", {"a": eat("ragout_treille")}, False, "Ragoût de treille", "Manger un ragoût de treille.", "Trellis Stew", "Eat a trellis stew.")
add("fume", "pain_ilun", "viande_de_tusker_fumee", "task", {"a": eat("viande_de_tusker_fumee")}, False, "Fumé à point", "Manger de la viande de Tusker fumée.",
    "Smoked Just Right", "Eat smoked Tusker meat.")
add("a_la_votre", "pain_ilun", "boisson_orge_mousseuse", "task", {"a": eat("boisson_orge_mousseuse")}, False, "À la vôtre !", "Boire une boisson d'orge mousseuse.",
    "Cheers!", "Drink a frothy barley drink.")
add("regime", "ragout", "compote_de_prunelles", "challenge", {f: eat(f) for f in FOODS}, True, "Un régime lunaire", "Goûter vingt plats de Béhémoon.",
    "A Lunar Diet", "Taste twenty dishes of Béhémoon.")
FISH = ("truite_ilun_cru", "poisson_jade_cru", "goujon_fronde_cru", "anguille_racines_cru", "deux_rames_cru", "hareng_de_brume_cru", "gobie_des_greves_cru",
        "chabot_du_corail_cru", "fusant_amethyste_cru", "voilier_des_brisants_cru", "anguille_des_events_cru", "gobie_des_scories_cru", "hareng_de_braise_cru",
        "raie_des_cendres_cru")
add("premiere_prise", "nature", "truite_ilun_cru", "task", {"a": caught(*FISH)}, False, "Première prise", "Pêcher un poisson de Béhémoon.", "First Catch",
    "Catch a fish of Béhémoon.")
add("eaux_du_val", "premiere_prise", "poisson_jade_cru", "goal", {f: has(f) for f in FISH[:5]}, True, "Les eaux du Val", "Pêcher les cinq poissons du Val.",
    "Waters of the Vale", "Catch the Vale's five fish.")
add("eaux_des_mers", "premiere_prise", "hareng_de_brume_cru", "goal", {f: has(f) for f in FISH[5:10]}, True, "Les mers de Régolithe", "Pêcher les cinq poissons du Régolithe.",
    "The Regolith Seas", "Catch the Regolith's five fish.")
add("eaux_ecarlates", "premiere_prise", "hareng_de_braise_cru", "goal", {f: has(f) for f in FISH[10:]}, True, "Les eaux écarlates", "Pêcher les quatre poissons écarlates.",
    "Scarlet Waters", "Catch the four scarlet fish.")
add("toutes_les_eaux", "eaux_ecarlates", "raie_des_cendres_cru", "challenge", {f: has(f) for f in FISH}, True, "Toutes les eaux de Béhémoon",
    "Pêcher les quatorze poissons de Béhémoon.", "Every Water of Béhémoon", "Catch Béhémoon's fourteen fish.")
add("voyage", "nature", "selenian_grass_block", "goal", {b: biome(b) for b in ("selenian_vale", "regolith_seas", "scarlet_wastes", "scarlet_sea")}, True,
    "Tour de la lune", "Parcourir le Val sélénien, les Mers de Régolithe, les Terres écarlates et la Mer écarlate.", "Around the Moon",
    "Travel the Selenian Vale, the Regolith Seas, the Scarlet Wastes and the Scarlet Sea.")

# ---------------------------------------------------------------- tab 3: fauna
add("faune", None, "fourrure_de_lynx", "task", {"a": arrive()}, False, "Faune de Béhémoon", "Chasser, élever, apprivoiser.", "Fauna of Béhémoon",
    "Hunt, breed, tame.", "behemothmoon:textures/block/scorched_rock.png")
LEGION = [("legionnaire_de_ligne", "Légionnaire de ligne", "Line Legionnaire"), ("briseur_ecarlate", "Briseur écarlate", "Scarlet Breaker"),
          ("cavalier_de_bronze", "Cavalier de bronze", "Bronze Rider"), ("vigie_des_cretes", "Vigie des crêtes", "Ridge Lookout"),
          ("titan_de_korvath", "Titan de Korvath", "Titan of Korvath"), ("molosse_de_garde_de_korvath", "Molosse de Korvath", "Korvath's Hound"),
          ("tusker", "Tusker de Korvath", "Korvath's Tusker"), ("graveur_des_sceaux", "Graveur des sceaux", "Seal Engraver"),
          ("aiguilleur_de_sang", "Aiguilleur de sang", "Blood Needler")]
add("legion", "faune", "sanguinite_sword", "task", {k: kill(k) for k, _, _ in LEGION}, False, "Contre la Légion", "Vaincre un soldat de la Légion écarlate.",
    "Against the Legion", "Defeat a soldier of the Scarlet Legion.")
for k, fr, en in LEGION:
    add(f"vaincu_{k}", "legion", "sanguinite_ingot" if k != "titan_de_korvath" else "coeur_de_lava_golem", "task" if k != "titan_de_korvath" else "goal",
        {"a": kill(k)}, False, fr, f"Vaincre : {fr}.", en, f"Defeat: {en}.")
add("legion_entiere", "legion", "netherite_sword", "challenge", {k: kill(k) for k, _, _ in LEGION}, True, "Fléau de la Légion",
    "Vaincre chaque soldat de la Légion écarlate.", "Bane of the Legion", "Defeat every soldier of the Scarlet Legion.")
BEASTS = [("fauchecendre", "Fauchecendre", "Ashreaper"), ("tarantule_des_failles", "Tarantule des failles", "Rift Tarantula"), ("lava_golem", "Lava Golem", "Lava Golem"),
          ("mosasaure_des_gouffres", "Mosasaure des gouffres", "Chasm Mosasaur"), ("kraken_des_profondeurs", "Kraken des profondeurs", "Deep Kraken"),
          ("dragon_de_jade", "Dragon de jade", "Jade Dragon")]
add("predateur", "faune", "fourrure_de_lynx", "task", {k: kill(k) for k, _, _ in BEASTS}, False, "Plus fort que le prédateur", "Vaincre un grand prédateur de Béhémoon.",
    "Above the Predator", "Defeat one of Béhémoon's great predators.")
for k, fr, en in BEASTS:
    add(f"vaincu_{k}", "predateur", "fourrure_de_lynx" if k != "dragon_de_jade" else "ecaille_draconique", "challenge" if k in ("dragon_de_jade", "kraken_des_profondeurs", "lava_golem") else "goal",
        {"a": kill(k)}, False, fr, f"Vaincre : {fr}.", en, f"Defeat: {en}.")
for k, icon, fr, en in (("valcorne", "fourrage_val", "Un petit Valcorne", "A Valcorne Calf"), ("sautefaille_du_croissant", "fourrage_des_iles", "Un petit Sautefaille", "A Rift Leaper Kid"),
                        ("tusker", "ration_de_siege", "Un petit Tusker", "A Tusker Calf")):
    add(f"naissance_{k}", "faune", icon, "task", {"a": event(f"naissance_{k}")}, False, fr, "Faire naître un petit de cette espèce.", en, "Breed a young of this species.")
add("eleveur", "naissance_valcorne", "fourrage_val", "challenge", {k: event(f"naissance_{k}") for k in ("valcorne", "sautefaille_du_croissant", "tusker")}, True,
    "Éleveur de Béhémoon", "Faire naître un Valcorne, un Sautefaille et un Tusker.", "Béhémoon Breeder", "Breed a Valcorne, a Rift Leaper and a Tusker.")
add("loup", "faune", "friandise_du_loup", "goal", {"a": event("apprivoise_loup")}, False, "Le loup des îles", "Apprivoiser un loup des îles.", "Wolf of the Isles",
    "Tame an isle wolf.")

# ---------------------------------------------------------------- tab 4: the people of the Vale
add("peuple_du_val", None, "selenien_spawn_egg" if "selenien_spawn_egg" in ITEMS else "grainier_ilun", "task", {"a": arrive()}, False, "Le peuple du Val",
    "Les villageois séléniens, leurs métiers, l'auberge et la musique.", "The People of the Vale", "The Selenian villagers, their trades, the inn and the music.",
    "behemothmoon:textures/block/selenian_grass_block_top.png")
INN = ("comptoir_auberge", "billot_auberge", "fourneau_auberge", "tireuse_auberge", "table_auberge")
add("auberge", "peuple_du_val", "comptoir_auberge", "task", {"a": placed("comptoir_auberge")}, False, "Ouvrir une auberge", "Poser un comptoir d'auberge.",
    "Opening an Inn", "Place an inn counter.")
add("auberge_complete", "auberge", "fourneau_auberge", "goal", {b: placed(b) for b in INN}, True, "Une auberge complète",
    "Poser le comptoir, le billot, le fourneau, la tireuse et la table.", "A Complete Inn", "Place the counter, the chopping block, the stove, the tap and the table.")
add("repas_auberge", "auberge", "table_auberge", "task", {"a": event("repas_auberge")}, False, "Une table dressée", "Prendre un repas servi par un aubergiste.",
    "A Laid Table", "Take a meal served by an innkeeper.")
add("tabouret", "peuple_du_val", "tabouret_val", "task", {"a": event("assis")}, False, "Prendre place", "S'asseoir sur un tabouret.", "Take a Seat", "Sit on a stool.")
add("concert", "tabouret", "tabouret_val", "goal", {"a": event("concert")}, False, "Les rives d'Ilun", "Écouter un concert des musiciens du Val.",
    "The Shores of Ilun", "Listen to a concert of the Vale's musicians.")
add("phonographe", "tabouret", "phonographe_ilun", "task", {"a": placed("phonographe_ilun")}, False, "Un air du Val", "Poser un phonographe d'Ilun.",
    "A Tune of the Vale", "Place an Ilun phonograph.")
VALPOSTS = ("grainier_ilun", "jardiniere_cimes", "borne_gue", "vivier_racines", "carillon_echo", "borne_tanieres", "vasque_frondes", "pupitre_departs", "cadran_ilun",
            "comptoir_auberge", "tabouret_val")
add("tous_les_postes", "peuple_du_val", "cadran_ilun", "challenge", {b: placed(b) for b in VALPOSTS}, True, "Un village entier",
    "Poser chacun des postes de métier du Val.", "A Whole Village", "Place every trade post of the Vale.")


def main():
    for (aid, parent, icon, frame, crit, every, frt, frd, ent, end, bg) in ADV:
        item = icon if ":" in icon else (("minecraft:" + icon) if icon in ("netherite_sword", "enchanted_book") else B + icon)
        if ":" not in icon and icon not in ("netherite_sword", "enchanted_book"):
            ok(icon)
        disp = {"icon": {"item": item}, "title": {"translate": f"advancements.behemothmoon.{aid}.title"},
                "description": {"translate": f"advancements.behemothmoon.{aid}.description"},
                "frame": frame, "show_toast": parent is not None, "announce_to_chat": frame != "task", "hidden": False}
        if bg:
            disp["background"] = bg
        d = {"display": disp, "criteria": crit, "requirements": [[k] for k in crit] if every else [list(crit)]}
        if parent:
            d = {"parent": B + parent, **d}
        json.dump(d, open(os.path.join(D, aid + ".json"), "w"), indent=2, ensure_ascii=False)
    print(len(ADV), "hauts faits")


def lang():
    out = {}
    for (aid, parent, icon, frame, crit, every, frt, frd, ent, end, bg) in ADV:
        out[f"advancements.behemothmoon.{aid}.title"] = (frt, ent)
        out[f"advancements.behemothmoon.{aid}.description"] = (frd, end)
    return out


if __name__ == "__main__":
    main()
