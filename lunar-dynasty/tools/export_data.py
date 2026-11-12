"""
Writes Lunar Dynasty's data and translations:
recipes (smithing upgrades + lunar template), item tags, Better Combat weapon_attributes, Epic Fight capabilities,
advancements, and en_us / fr_fr / fr_ca language files.
Usage: python3 export_data.py [path/to/lunar-dynasty]
"""
import json
import os
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..")
RES = os.path.join(ROOT, "src/main/resources")
D = os.path.join(RES, "data/lunardynasty")
MOD = "lunardynasty"
THEMES = ("enderite", "behemoth")
PIECES = ("helmet", "chestplate", "leggings", "boots")
WEAPONS = ("katana", "wakizashi", "naginata", "odachi")


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def mod_loaded(*mods):
    return [{"type": "forge:mod_loaded", "modid": m} for m in mods]


# ============================================================================ tags
SD = "samurai_dynasty"
SD_ARMOR = {p: [f"{SD}:netherite_samurai_{p}", f"{SD}:netherite_samurai_{p}_light", f"{SD}:netherite_samurai_{p}_master"]
            for p in PIECES}
SD_ARMOR["helmet"].append(f"{SD}:mask_netherite_samurai_helmet")
SD_WEAPON = {w: f"{SD}:{w}_netherite" for w in WEAPONS}


def optional(ids):
    return [{"id": i, "required": False} for i in ids]


def tags():
    for p in PIECES:
        write(f"{D}/tags/items/netherite_samurai_{p}s.json" if p != "boots" and p != "leggings"
              else f"{D}/tags/items/netherite_samurai_{p}.json", {"replace": False, "values": optional(SD_ARMOR[p])})
    for t in THEMES:
        write(f"{D}/tags/items/{t}_samurai_armor.json",
              {"replace": False, "values": [f"{MOD}:{t}_samurai_{p}" for p in PIECES]})
        write(f"{D}/tags/items/{t}_samurai_weapons.json",
              {"replace": False, "values": [f"{MOD}:{t}_{w}" for w in WEAPONS]})
    write(f"{D}/tags/items/samurai_gear.json", {"replace": False, "values": [
        f"#{MOD}:{t}_samurai_{k}" for t in THEMES for k in ("armor", "weapons")]})


def base_tag(p):
    return f"{MOD}:netherite_samurai_{p}s" if p in ("helmet", "chestplate") else f"{MOD}:netherite_samurai_{p}"


# ============================================================================ recipes
UPGRADE = {
    "enderite": {"template": "enderite:enderite_upgrade_smithing_template", "addition": "enderite:enderite_ingot",
                 "mods": ("samurai_dynasty", "enderite")},
    "behemoth": {"template": f"{MOD}:lunar_upgrade_smithing_template", "addition": "behemothmoon:behemoth_ingot",
                 "mods": ("samurai_dynasty", "behemothmoon")},
}


def recipes():
    for t, u in UPGRADE.items():
        for p in PIECES:
            write(f"{D}/recipes/{t}_samurai_{p}_smithing.json", {
                "conditions": mod_loaded(*u["mods"]),
                "type": "minecraft:smithing_transform",
                "template": {"item": u["template"]},
                "base": {"tag": base_tag(p)},
                "addition": {"item": u["addition"]},
                "result": {"item": f"{MOD}:{t}_samurai_{p}"},
            })
        for w in WEAPONS:
            write(f"{D}/recipes/{t}_{w}_smithing.json", {
                "conditions": mod_loaded(*u["mods"]),
                "type": "minecraft:smithing_transform",
                "template": {"item": u["template"]},
                "base": {"item": SD_WEAPON[w]},
                "addition": {"item": u["addition"]},
                "result": {"item": f"{MOD}:{t}_{w}"},
            })
    # Lunar template: 7 Behemoth shards + 1 Behemoth ingot + 1 Netherite upgrade template
    write(f"{D}/recipes/lunar_upgrade_smithing_template.json", {
        "conditions": mod_loaded("behemothmoon"),
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": ["SIS", "SNS", "SSS"],
        "key": {"S": {"item": "behemothmoon:behemoth_shard"}, "I": {"item": "behemothmoon:behemoth_ingot"},
                "N": {"item": "minecraft:netherite_upgrade_smithing_template"}},
        "result": {"item": f"{MOD}:lunar_upgrade_smithing_template"},
    })
    # Duplication, like vanilla templates: 7 Behemoth shards + the template + obsidian -> 2 templates
    write(f"{D}/recipes/lunar_upgrade_smithing_template_duplicate.json", {
        "conditions": mod_loaded("behemothmoon"),
        "type": "minecraft:crafting_shaped",
        "category": "misc",
        "pattern": ["S#S", "SOS", "SSS"],
        "key": {"S": {"item": "behemothmoon:behemoth_shard"}, "#": {"item": f"{MOD}:lunar_upgrade_smithing_template"},
                "O": {"item": "minecraft:obsidian"}},
        "result": {"item": f"{MOD}:lunar_upgrade_smithing_template", "count": 2},
    })


# ============================================================================ Better Combat + Epic Fight
def attack(hitbox, mult, angle, anim, sound):
    return {"hitbox": hitbox, "damage_multiplier": mult, "angle": angle, "upswing": 0.5,
            "animation": f"bettercombat:{anim}", "swing_sound": {"id": f"bettercombat:{sound}"}}


BETTER_COMBAT = {
    "katana": {"parent": "bettercombat:katana"},
    "naginata": {"parent": "bettercombat:glaive"},
    "wakizashi": {"attributes": {
        "attack_range": 2.5, "category": "sword", "attacks": [
            attack("HORIZONTAL_PLANE", 0.95, 110, "one_handed_slash_horizontal_right", "katana_slash"),
            attack("HORIZONTAL_PLANE", 0.95, 110, "one_handed_slash_horizontal_left", "katana_slash"),
            attack("FORWARD_BOX", 1.15, 0, "one_handed_stab", "rapier_stab"),
        ]}},
    "odachi": {"attributes": {
        "attack_range": 3.25, "pose": "bettercombat:pose_two_handed_katana", "two_handed": True, "category": "katana",
        "attacks": [
            attack("HORIZONTAL_PLANE", 0.85, 150, "two_handed_slash_horizontal_right", "katana_slash"),
            attack("VERTICAL_PLANE", 1.2, 120, "two_handed_slash_vertical_left", "katana_slash"),
            attack("HORIZONTAL_PLANE", 0.85, 150, "two_handed_slash_horizontal_left", "katana_slash"),
            attack("VERTICAL_PLANE", 1.4, 90, "two_handed_slam", "claymore_slam"),
        ]}},
}
EPIC_FIGHT = {
    "katana": {"type": "epicfight:uchigatana", "attributes": {"common": {"impact": 0.7}}},
    "wakizashi": {"type": "epicfight:sword", "attributes": {"common": {"impact": 0.5}}},
    "naginata": {"type": "epicfight:trident", "attributes": {"common": {"impact": 2.3}}},
    "odachi": {"type": "epicfight:tachi", "attributes": {"common": {"impact": 1.2}}},
}


def combat():
    for t in THEMES:
        for w in WEAPONS:
            write(f"{D}/weapon_attributes/{t}_{w}.json", BETTER_COMBAT[w])
            write(f"{D}/capabilities/weapons/{t}_{w}.json", EPIC_FIGHT[w])


# ============================================================================ advancements
def adv(name, parent, icon, frame="task", criteria=None, requirements=None, background=None, hidden=False):
    display = {
        "icon": {"item": f"{MOD}:{icon}"},
        "title": {"translate": f"advancements.{MOD}.{name}.title"},
        "description": {"translate": f"advancements.{MOD}.{name}.description"},
        "frame": frame, "show_toast": True, "announce_to_chat": parent is not None, "hidden": hidden,
    }
    if background:
        display["background"] = background
    data = {"display": display, "criteria": criteria or {"code": {"trigger": "minecraft:impossible"}}}
    if parent:
        data["parent"] = f"{MOD}:{parent}"
    if requirements:
        data["requirements"] = requirements
    write(f"{D}/advancements/{name}.json", data)


def has(item=None, tag=None):
    pred = {"tag": tag} if tag else {"items": [item]}
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [pred]}}


def advancements():
    adv("root", None, "behemoth_samurai_helmet",
        criteria={"gear": has(tag=f"{MOD}:samurai_gear"), "template": has(item=f"{MOD}:lunar_upgrade_smithing_template")},
        requirements=[["gear", "template"]], background="minecraft:textures/block/obsidian.png")
    adv("enderite_samurai_piece", "root", "enderite_samurai_chestplate",
        criteria={"has": has(tag=f"{MOD}:enderite_samurai_armor")})
    adv("enderite_samurai_set", "enderite_samurai_piece", "enderite_samurai_helmet", frame="goal")
    adv("void_step", "enderite_samurai_set", "enderite_katana", frame="goal")
    adv("lunar_template", "root", "lunar_upgrade_smithing_template",
        criteria={"has": has(item=f"{MOD}:lunar_upgrade_smithing_template")})
    adv("behemoth_samurai_piece", "lunar_template", "behemoth_samurai_chestplate",
        criteria={"has": has(tag=f"{MOD}:behemoth_samurai_armor")})
    adv("behemoth_samurai_set", "behemoth_samurai_piece", "behemoth_samurai_helmet", frame="challenge")
    crit = {f"{t}_{w}": has(item=f"{MOD}:{t}_{w}") for t in THEMES for w in WEAPONS}
    adv("full_arsenal", "root", "behemoth_odachi", frame="challenge", criteria=crit)


# ============================================================================ languages
EN = {
    "itemGroup.lunardynasty": "Lunar Dynasty",
    "item.lunardynasty.enderite_samurai_helmet": "Enderite Samurai Helmet",
    "item.lunardynasty.enderite_samurai_chestplate": "Enderite Samurai Chestplate",
    "item.lunardynasty.enderite_samurai_leggings": "Enderite Samurai Leggings",
    "item.lunardynasty.enderite_samurai_boots": "Enderite Samurai Boots",
    "item.lunardynasty.behemoth_samurai_helmet": "Behemoth Samurai Helmet",
    "item.lunardynasty.behemoth_samurai_chestplate": "Behemoth Samurai Chestplate",
    "item.lunardynasty.behemoth_samurai_leggings": "Behemoth Samurai Leggings",
    "item.lunardynasty.behemoth_samurai_boots": "Behemoth Samurai Boots",
    "item.lunardynasty.enderite_katana": "Enderite Katana",
    "item.lunardynasty.enderite_wakizashi": "Enderite Wakizashi",
    "item.lunardynasty.enderite_naginata": "Enderite Naginata",
    "item.lunardynasty.enderite_odachi": "Enderite Odachi",
    "item.lunardynasty.behemoth_katana": "Behemoth Katana",
    "item.lunardynasty.behemoth_wakizashi": "Behemoth Wakizashi",
    "item.lunardynasty.behemoth_naginata": "Behemoth Naginata",
    "item.lunardynasty.behemoth_odachi": "Behemoth Odachi",
    "item.lunardynasty.lunar_upgrade_smithing_template": "Lunar Smithing Template",
    "upgrade.lunardynasty.lunar_upgrade": "Lunar Upgrade",
    "item.lunardynasty.smithing_template.lunar_upgrade.applies_to": "Netherite Samurai Gear",
    "item.lunardynasty.smithing_template.lunar_upgrade.ingredients": "Behemoth Ingot",
    "item.lunardynasty.smithing_template.lunar_upgrade.base_slot_description": "Add a Netherite samurai armor piece or weapon",
    "item.lunardynasty.smithing_template.lunar_upgrade.additions_slot_description": "Add a Behemoth Ingot",
    "tooltip.lunardynasty.set.enderite": "Enderite Samurai Armor",
    "tooltip.lunardynasty.set.behemoth": "Behemoth Samurai Armor",
    "tooltip.lunardynasty.set_header": "%s (%s/4)",
    "tooltip.lunardynasty.set_bonus": "Full set bonus:",
    "tooltip.lunardynasty.bonus.enderite.dodge": "Void Step: 25% chance to dodge a projectile by teleporting",
    "tooltip.lunardynasty.bonus.enderite.pearl": "No damage from ender pearls",
    "tooltip.lunardynasty.bonus.enderite.speed": "Speed I in the End",
    "tooltip.lunardynasty.bonus.behemoth.moon": "Under the Behemoth Moon: Strength I and Resistance I",
    "tooltip.lunardynasty.bonus.behemoth.damage": "+20% damage against Behemoth monsters with the set's weapons",
    "tooltip.lunardynasty.bonus.behemoth.glow": "Crystals and eyes shine brighter under the Behemoth Moon",
    "tooltip.lunardynasty.weapon_of": "Set: %s",
    "advancements.lunardynasty.root.title": "Lunar Dynasty",
    "advancements.lunardynasty.root.description": "Upgrade Netherite samurai gear with Enderite or Behemoth stone",
    "advancements.lunardynasty.enderite_samurai_piece.title": "Forged in the Void",
    "advancements.lunardynasty.enderite_samurai_piece.description": "Get a piece of Enderite samurai armor",
    "advancements.lunardynasty.enderite_samurai_set.title": "Shogun of the End",
    "advancements.lunardynasty.enderite_samurai_set.description": "Wear the full Enderite samurai armor",
    "advancements.lunardynasty.void_step.title": "Void Step",
    "advancements.lunardynasty.void_step.description": "Dodge a projectile by teleporting, thanks to the Enderite samurai armor",
    "advancements.lunardynasty.lunar_template.title": "Moon-Etched",
    "advancements.lunardynasty.lunar_template.description": "Get a Lunar Smithing Template",
    "advancements.lunardynasty.behemoth_samurai_piece.title": "Moonstone Plates",
    "advancements.lunardynasty.behemoth_samurai_piece.description": "Get a piece of Behemoth samurai armor",
    "advancements.lunardynasty.behemoth_samurai_set.title": "Daimyo of the Behemoth Moon",
    "advancements.lunardynasty.behemoth_samurai_set.description": "Wear the full Behemoth samurai armor under the Behemoth Moon",
    "advancements.lunardynasty.full_arsenal.title": "Master of Both Blades",
    "advancements.lunardynasty.full_arsenal.description": "Own all eight weapons of the Lunar Dynasty",
}
FR = {
    "itemGroup.lunardynasty": "Lunar Dynasty",
    "item.lunardynasty.enderite_samurai_helmet": "Casque de samouraï en Enderite",
    "item.lunardynasty.enderite_samurai_chestplate": "Plastron de samouraï en Enderite",
    "item.lunardynasty.enderite_samurai_leggings": "Jambières de samouraï en Enderite",
    "item.lunardynasty.enderite_samurai_boots": "Bottes de samouraï en Enderite",
    "item.lunardynasty.behemoth_samurai_helmet": "Casque de samouraï de Béhémoth",
    "item.lunardynasty.behemoth_samurai_chestplate": "Plastron de samouraï de Béhémoth",
    "item.lunardynasty.behemoth_samurai_leggings": "Jambières de samouraï de Béhémoth",
    "item.lunardynasty.behemoth_samurai_boots": "Bottes de samouraï de Béhémoth",
    "item.lunardynasty.enderite_katana": "Katana en Enderite",
    "item.lunardynasty.enderite_wakizashi": "Wakizashi en Enderite",
    "item.lunardynasty.enderite_naginata": "Naginata en Enderite",
    "item.lunardynasty.enderite_odachi": "Odachi en Enderite",
    "item.lunardynasty.behemoth_katana": "Katana de Béhémoth",
    "item.lunardynasty.behemoth_wakizashi": "Wakizashi de Béhémoth",
    "item.lunardynasty.behemoth_naginata": "Naginata de Béhémoth",
    "item.lunardynasty.behemoth_odachi": "Odachi de Béhémoth",
    "item.lunardynasty.lunar_upgrade_smithing_template": "Gabarit lunaire",
    "upgrade.lunardynasty.lunar_upgrade": "Amélioration lunaire",
    "item.lunardynasty.smithing_template.lunar_upgrade.applies_to": "Équipement de samouraï en netherite",
    "item.lunardynasty.smithing_template.lunar_upgrade.ingredients": "Lingot de Béhémoth",
    "item.lunardynasty.smithing_template.lunar_upgrade.base_slot_description": "Placez une pièce d'armure ou une arme de samouraï en netherite",
    "item.lunardynasty.smithing_template.lunar_upgrade.additions_slot_description": "Placez un lingot de Béhémoth",
    "tooltip.lunardynasty.set.enderite": "Armure de samouraï en Enderite",
    "tooltip.lunardynasty.set.behemoth": "Armure de samouraï de Béhémoth",
    "tooltip.lunardynasty.set_header": "%s (%s/4)",
    "tooltip.lunardynasty.set_bonus": "Bonus du set complet :",
    "tooltip.lunardynasty.bonus.enderite.dodge": "Pas du Vide : 25 % de chance d'esquiver un projectile en se téléportant",
    "tooltip.lunardynasty.bonus.enderite.pearl": "Aucun dégât des perles de l'Ender",
    "tooltip.lunardynasty.bonus.enderite.speed": "Vitesse I dans l'End",
    "tooltip.lunardynasty.bonus.behemoth.moon": "Sous la Lune Béhémoth : Force I et Résistance I",
    "tooltip.lunardynasty.bonus.behemoth.damage": "+20 % de dégâts contre les monstres Béhémoth avec les armes du set",
    "tooltip.lunardynasty.bonus.behemoth.glow": "Les cristaux et les yeux brillent plus fort sous la Lune Béhémoth",
    "tooltip.lunardynasty.weapon_of": "Set : %s",
    "advancements.lunardynasty.root.title": "Lunar Dynasty",
    "advancements.lunardynasty.root.description": "Améliorer l'équipement de samouraï en netherite avec de l'Enderite ou de la pierre de Béhémoth",
    "advancements.lunardynasty.enderite_samurai_piece.title": "Forgé dans le Vide",
    "advancements.lunardynasty.enderite_samurai_piece.description": "Obtenir une pièce d'armure de samouraï en Enderite",
    "advancements.lunardynasty.enderite_samurai_set.title": "Shogun de l'End",
    "advancements.lunardynasty.enderite_samurai_set.description": "Porter l'armure de samouraï en Enderite complète",
    "advancements.lunardynasty.void_step.title": "Pas du Vide",
    "advancements.lunardynasty.void_step.description": "Esquiver un projectile en vous téléportant grâce à l'armure de samouraï en Enderite",
    "advancements.lunardynasty.lunar_template.title": "Gravé par la Lune",
    "advancements.lunardynasty.lunar_template.description": "Obtenir un gabarit lunaire",
    "advancements.lunardynasty.behemoth_samurai_piece.title": "Plaques de pierre de lune",
    "advancements.lunardynasty.behemoth_samurai_piece.description": "Obtenir une pièce d'armure de samouraï de Béhémoth",
    "advancements.lunardynasty.behemoth_samurai_set.title": "Daimyo de la Lune Béhémoth",
    "advancements.lunardynasty.behemoth_samurai_set.description": "Porter l'armure de samouraï de Béhémoth complète sous la Lune Béhémoth",
    "advancements.lunardynasty.full_arsenal.title": "Maître des deux lames",
    "advancements.lunardynasty.full_arsenal.description": "Posséder les huit armes de la Lunar Dynasty",
}


def languages():
    assert set(EN) == set(FR), set(EN) ^ set(FR)
    lang = os.path.join(RES, "assets/lunardynasty/lang")
    write(f"{lang}/en_us.json", EN)
    write(f"{lang}/fr_fr.json", FR)
    write(f"{lang}/fr_ca.json", FR)


if __name__ == "__main__":
    tags()
    recipes()
    combat()
    advancements()
    languages()
    print("data written to", RES)
