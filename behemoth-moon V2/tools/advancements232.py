"""v2.32.0 - hauts faits for the new things (Alexandre: "des succès pour les nouveaux items quand on les craft ou
interagit avec : enclume, presse, armures, nouveau minerai miné..."). Vanilla triggers (inventory_changed,
placed_block, item_used_on_block) and the mod's behemothmoon:event for the lava catch and the wing beat. Also moves
the two dragons' hauts faits under Béhémoon (they had no parent: each opened a tab of its own).
Titles in lang(): tools/vale221_data.py imports it.   python3 tools/advancements232.py"""
import json, os
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
D = os.path.join(ROOT, "src/main/resources/data/behemothmoon/advancements")
B = "behemothmoon:"


def has(*items):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [B + i for i in items]}]}}


def nbt(item_tag, snbt):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"nbt": snbt}]}}


def used(*blocks):
    return {"trigger": "minecraft:item_used_on_block", "conditions": {"location": [
        {"condition": "minecraft:location_check", "predicate": {"block": {"blocks": [B + b for b in blocks]}}}]}}


def placed(*blocks):
    return {"trigger": "minecraft:placed_block", "conditions": {"location": [
        {"condition": "minecraft:location_check", "predicate": {"block": {"blocks": [B + b for b in blocks]}}}]}}


def event(name):
    return {"trigger": "behemothmoon:event", "conditions": {"event": name}}


def ench(e, lvl):
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"enchantments": [{"enchantment": "minecraft:" + e, "levels": {"min": lvl}}]}]}}


ANVILS = ("enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite", "enclume_heliorite")
# id, parent, icon, frame, {criterion: trigger}, all (True: every criterion), FR title, FR description, EN title, EN description
ADV = [
    ("minerai_selenite", "behemoon", "selenite_gem", "task", {"a": has("selenite_gem")}, False,
     "Éclat du Val", "Extraire de la sélénite d'un minerai du Val.", "Shard of the Vale", "Mine selenite from an ore of the Vale."),
    ("minerai_argent", "minerai_selenite", "raw_lunar_silver", "task", {"a": has("raw_lunar_silver")}, False,
     "Argent des mers", "Extraire de l'argent lunaire brut.", "Silver of the Seas", "Mine raw lunar silver."),
    ("minerai_sanguinite", "minerai_argent", "raw_sanguinite", "task", {"a": has("raw_sanguinite")}, False,
     "Sang de la terre", "Extraire de la sanguinite brute.", "Blood of the Earth", "Mine raw sanguinite."),
    ("minerai_heliorite", "minerai_sanguinite", "heliorite", "goal", {"a": has("heliorite")}, False,
     "Fragment de soleil", "Extraire de l'héliorite.", "A Shard of Sun", "Mine heliorite."),
    ("enclume_regionale", "behemoon", "enclume_selenite", "task", {"a": used(*ANVILS)}, False,
     "Forgeron des lunes", "Travailler à une enclume régionale.", "Smith of the Moons", "Work at a regional anvil."),
    ("enclume_heliorite", "enclume_regionale", "enclume_heliorite", "goal", {"a": used("enclume_heliorite")}, False,
     "L'enclume du soleil", "Travailler à l'enclume d'héliorite.", "The Sun's Anvil", "Work at the heliorite anvil."),
    ("presse", "enclume_regionale", "presse_trempe", "task", {"a": placed("presse_trempe")}, False,
     "Sous pression", "Poser une presse de trempe.", "Under Pressure", "Place a tempering press."),
    ("plaque", "presse", "plaque_trempe_1", "task", {"a": has("plaque_trempe_1", "plaque_trempe_2", "plaque_trempe_3", "plaque_trempe_4")}, False,
     "Plaque chaude", "Presser une plaque de trempe.", "Hot Plate", "Press a tempering plate."),
    ("trempe", "plaque", "sanguinite_sword", "task", {"a": nbt(None, "{behemothmoon_trempe:{rang:1}}"), "b": nbt(None, "{behemothmoon_trempe:{rang:2}}"),
                                                      "c": nbt(None, "{behemothmoon_trempe:{rang:3}}"), "d": nbt(None, "{behemothmoon_trempe:{rang:4}}")}, False,
     "Première trempe", "Tremper une pièce.", "First Temper", "Temper a piece."),
    ("trempe_4", "trempe", "heliorite_sword", "challenge", {"a": nbt(None, "{behemothmoon_trempe:{rang:4}}")}, False,
     "Trempe solaire", "Porter une pièce au rang IV.", "Solar Temper", "Bring a piece to rank IV."),
    ("surenchant", "enclume_heliorite", "enchanted_book", "challenge", {"a": ench("sharpness", 6), "b": ench("efficiency", 6), "c": ench("protection", 5),
                                                                        "d": ench("power", 6), "e": ench("fortune", 4), "f": ench("unbreaking", 4)}, False,
     "Au-delà du maximum", "Obtenir un enchantement plus haut que son maximum.", "Beyond the Maximum", "Get an enchantment above its maximum."),
    ("feu_regional", "behemoon", "feu_val", "task", {"a": placed("feu_val", "feu_croissants", "feu_legion")}, False,
     "Feu de camp lunaire", "Allumer un feu régional.", "Lunar Campfire", "Set up a regional fire."),
    ("phare", "feu_regional", "phare", "task", {"a": placed("phare")}, False,
     "Gardien des brumes", "Dresser un phare des brumes.", "Keeper of the Mists", "Raise a mist lighthouse."),
    ("sismographe", "feu_regional", "sismographe", "task", {"a": used("sismographe")}, False,
     "Écouter la terre", "Lire un sismographe de basalte.", "Listening to the Ground", "Read a basalt seismograph."),
    ("metier", "feu_regional", "metier_jade", "task", {"a": used("metier_jade")}, False,
     "Doublure de jade", "Travailler au métier de jade.", "Jade Lining", "Work at the jade loom."),
    ("sechoir", "feu_regional", "sechoir", "task", {"a": used("sechoir")}, False,
     "Au vent des îles", "Pendre un poisson au séchoir.", "In the Islands' Wind", "Hang a fish on the drying rack."),
    ("abreuvoir", "feu_regional", "abreuvoir", "task", {"a": placed("abreuvoir")}, False,
     "Eau pour le troupeau", "Poser un abreuvoir.", "Water for the Herd", "Place a trough."),
    ("fumoir", "feu_regional", "fumoir_de_campagne", "task", {"a": used("fumoir_de_campagne")}, False,
     "Fumée écarlate", "Ouvrir un fumoir de campagne.", "Scarlet Smoke", "Open a field smokehouse."),
    ("vesh_piece", "drake_de_vesh", "vesh_helmet", "task", {"a": has("vesh_helmet", "vesh_chestplate", "vesh_leggings", "vesh_boots")}, False,
     "Écailles de Vesh", "Forger une pièce d'armure de Vesh.", "Scales of Vesh", "Forge a piece of Vesh armour."),
    ("vesh_ensemble", "vesh_piece", "vesh_chestplate", "challenge", {"a": has("vesh_helmet"), "b": has("vesh_chestplate"), "c": has("vesh_leggings"), "d": has("vesh_boots")}, True,
     "Le drake renaît", "Réunir les quatre pièces de Vesh.", "The Drake Reborn", "Gather the four Vesh pieces."),
    ("vesh_glaive", "drake_de_vesh", "vesh_glaive", "task", {"a": has("vesh_glaive")}, False,
     "Le dard pour lame", "Forger le glaive de Vesh.", "Stinger for a Blade", "Forge the Vesh glaive."),
    ("vesh_bouclier", "drake_de_vesh", "vesh_shield", "task", {"a": has("vesh_shield")}, False,
     "Mur de braise", "Forger le bouclier de Vesh.", "Wall of Embers", "Forge the Vesh shield."),
    ("vesh_elytres", "drake_de_vesh", "vesh_elytra", "goal", {"a": has("vesh_elytra")}, False,
     "Ailes de wyverne", "Forger les élytres de Vesh.", "Wyvern Wings", "Forge the Vesh elytra."),
    ("battement", "vesh_elytres", "syrkha_membrane", "task", {"a": event("battement")}, False,
     "Coup d'aile", "Battre des ailes en plein vol.", "Wing Beat", "Beat your wings in flight."),
    ("canne", "behemoon", "canne_du_val", "task", {"a": has("canne_du_val", "canne_des_iles", "canne_ecarlate")}, False,
     "Pêcheur de Béhémoon", "Fabriquer une canne de Béhémoon.", "Angler of Behemoon", "Make a Behemoon rod."),
    ("trois_cannes", "canne", "canne_des_iles", "goal", {"a": has("canne_du_val"), "b": has("canne_des_iles"), "c": has("canne_ecarlate")}, True,
     "Trois mers, trois cannes", "Avoir les trois cannes de Béhémoon.", "Three Seas, Three Rods", "Own the three Behemoon rods."),
    ("peche_lave", "canne", "canne_ecarlate", "challenge", {"a": event("peche_lave")}, False,
     "Pêche en fusion", "Pêcher dans la lave.", "Molten Catch", "Fish in lava."),
]


VAL_POSTS = ("grainier_ilun", "jardiniere_cimes", "borne_gue", "vivier_racines", "carillon_echo", "borne_tanieres", "vasque_frondes", "pupitre_departs", "cadran_ilun")
VAL_LOOKS = [s + o for s in ("turquoise", "ivoire", "jade") for o in ("", "_echarpe", "_apparat")]
TREASURES = ("faucille_ilun", "grelot_prairies", "bobine_brume", "rosee_cimes", "amphore_gue", "nacre_racines", "diapason_voutes", "etau_nomade",
             "lanterne_ronde", "encensoir_frondes", "sceau_courrier", "oculaire_ilun")


def trade(look):
    return {"trigger": "minecraft:villager_trade", "conditions": {"villager": {"nbt": '{VillagerData:{type:"behemothmoon:selenien_%s"}}' % look}}}


ADV += [
    ("val_poste", "behemoon", "grainier_ilun", "task", {"a": placed(*VAL_POSTS)}, False,
     "Un métier pour le Val", "Poser un poste de métier du Val.", "A Trade for the Vale", "Place a trade post of the Vale."),
    ("val_comptoir", "val_poste", "selenien_spawn_egg", "task", {l: trade(l) for l in VAL_LOOKS}, False,
     "Au comptoir du Val", "Commercer avec un Sélénien.", "At the Vale's Counter", "Trade with a Selenian."),
    ("val_tresor", "val_comptoir", "oculaire_ilun", "challenge", {"a": has(*TREASURES)}, False,
     "Trésor de maître", "Obtenir l'objet d'un maître sélénien.", "A Master's Treasure", "Get a Selenian master's item."),
]


def main():
    for (aid, parent, icon, frame, crit, every, frt, frd, ent, end) in ADV:
        d = {"parent": B + parent, "display": {"icon": {"item": (B + icon) if ":" not in icon and icon != "enchanted_book" else "minecraft:enchanted_book"},
                                               "title": {"translate": f"advancements.behemothmoon.{aid}.title"},
                                               "description": {"translate": f"advancements.behemothmoon.{aid}.description"},
                                               "frame": frame, "show_toast": True, "announce_to_chat": frame != "task", "hidden": False},
             "criteria": crit, "requirements": [[k] for k in crit] if every else [list(crit)]}
        json.dump(d, open(os.path.join(D, aid + ".json"), "w"), indent=2, ensure_ascii=False)
    for root in ("drake_de_vesh", "varkhun"):
        p = os.path.join(D, root + ".json")
        d = json.load(open(p))
        d["parent"] = B + "behemoon"
        json.dump(d, open(p, "w"), indent=2, ensure_ascii=False)
    print(len(ADV), "hauts faits")


def lang():
    out = {}
    for (aid, parent, icon, frame, crit, every, frt, frd, ent, end) in ADV:
        out[f"advancements.behemothmoon.{aid}.title"] = (frt, ent)
        out[f"advancements.behemothmoon.{aid}.description"] = (frd, end)
    return out


if __name__ == "__main__":
    main()
