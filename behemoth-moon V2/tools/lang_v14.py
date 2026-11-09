"""One-off v1.4 language update (kept for reference). Run from the project root."""
import json
import os

LANG = os.path.join("src", "main", "resources", "assets", "behemothmoon", "lang")

REMOVE = [
    "item.behemothmoon.lunar_catalyst", "item.behemothmoon.lunar_catalyst.desc",
    "behemothmoon.almanac.enchants.catalyst", "behemothmoon.almanac.enchants.catalyst_title",
    "behemothmoon.almanac.enchants.catalyst_steps",
    "behemothmoon.beacon.inactive", "behemothmoon.beacon.info",
]

# key: (english, french)
SET = {
    # ---- config texts left at their default (now translated)
    "behemothmoon.moon.name": ("Behemoth Moon", "Lune Béhémoth"),
    "behemothmoon.moon.set_message": ("The Behemoth Moon fades. The heavy hitters retreat into the dark.",
                                      "La Lune Béhémoth s'efface. Les gros morceaux retournent dans l'ombre."),
    "behemothmoon.happy.start_message": ("☀ A Happy Day dawns! The survivors of the Behemoth Moon are blessed.",
                                         "☀ Un Jour Heureux se lève ! Les survivants de la Lune Béhémoth sont bénis."),
    "behemothmoon.happy.end_message": ("The Happy Day comes to an end. Rest well.",
                                       "Le Jour Heureux touche à sa fin. Reposez-vous bien."),
    "behemothmoon.merchant.name": ("Happy Day Merchant", "Marchand du Jour Heureux"),

    # ---- sounds
    "subtitles.behemothmoon.epic_unlock": ("Epic fanfare", "Fanfare épique"),
    "subtitles.behemothmoon.rare_unlock": ("Achievement chime", "Carillon de succès"),

    # ---- advancements: rarities and announcement
    "behemothmoon.rarity.common": ("COMMON", "COMMUN"),
    "behemothmoon.rarity.rare": ("RARE", "RARE"),
    "behemothmoon.rarity.epic": ("EPIC", "ÉPIQUE"),
    "behemothmoon.rarity.legendary": ("LEGENDARY", "LÉGENDAIRE"),
    "behemothmoon.advancement.announce": ("%1$s %2$s unlocked %3$s", "%1$s %2$s a débloqué %3$s"),

    # ---- enchantments (the .desc keys are also read by "Enchantment Descriptions"-style mods)
    "enchantment.behemothmoon.colossus_slayer.desc": (
        "Melee weapons: +15% damage per level against big monsters (40+ health), +25% per level against Behemoth Moon mobs. Scarlet sparks show when it triggers.",
        "Armes de mêlée : +15 % de dégâts par niveau contre les gros monstres (40 PV et plus), +25 % par niveau contre les mobs de la Lune Béhémoth. Des étincelles écarlates montrent qu'il se déclenche."),
    "enchantment.behemothmoon.starfall.desc": (
        "Melee weapons: each hit has 8% chance per level to call a falling star onto the target.",
        "Armes de mêlée : chaque coup a 8 % de chance par niveau d'appeler une étoile filante sur la cible."),
    "enchantment.behemothmoon.lunar_aegis.desc": (
        "Chestplate: -4% damage per level from monsters, -10% per level from Behemoth Moon mobs. A violet ward flashes when it absorbs a blow.",
        "Plastron : -4 % de dégâts subis par niveau face aux monstres, -10 % par niveau face aux mobs de la Lune Béhémoth. Un éclat violet apparaît quand il absorbe un coup."),

    # ---- Meteor Beacon menu
    "behemothmoon.beacon.menu.status.active": ("Active: watching the sky", "Actif : il veille sur le ciel"),
    "behemothmoon.beacon.menu.status.disabled": ("Turned off", "Éteint"),
    "behemothmoon.beacon.menu.status.no_pyramid": ("Asleep: build it a pyramid", "Endormi : construis-lui une pyramide"),
    "behemothmoon.beacon.menu.layers": ("Pyramid: %s / 4", "Pyramide : %s / 4"),
    "behemothmoon.beacon.menu.next_layer": ("Next layer: %s blocks (%s×%s)", "Étage suivant : %s blocs (%s×%s)"),
    "behemothmoon.beacon.menu.full": ("Pyramid complete!", "Pyramide complète !"),
    "behemothmoon.beacon.menu.power": ("Power", "Puissance"),
    "behemothmoon.beacon.menu.range": ("Range", "Portée"),
    "behemothmoon.beacon.menu.range_value": ("%s blocks", "%s blocs"),
    "behemothmoon.beacon.menu.rate": ("Fire rate", "Cadence"),
    "behemothmoon.beacon.menu.rate_value": ("every %s s", "toutes les %s s"),
    "behemothmoon.beacon.menu.damage": ("Damage / star", "Dégâts / étoile"),
    "behemothmoon.beacon.menu.shots": ("Stars / volley", "Étoiles / salve"),
    "behemothmoon.beacon.menu.shots_hint": ("Power 3+: two targets at once", "Puissance 3+ : deux cibles à la fois"),
    "behemothmoon.beacon.menu.materials": ("Pyramid materials", "Matériaux de la pyramide"),
    "behemothmoon.beacon.menu.material_value": ("power ×%s", "puissance ×%s"),
    "behemothmoon.beacon.menu.enable": ("Turn on", "Allumer"),
    "behemothmoon.beacon.menu.disable": ("Turn off", "Éteindre"),
    "behemothmoon.beacon.menu.roofed": ("A roof blocks the beam: it stops at the ceiling", "Un toit bloque le rayon : il s'arrête au plafond"),
    "behemothmoon.beacon.menu.tip": ("Behemoth ×4 · Netherite ×3 · Diamond ×2 · Iron ×1", "Béhémoth ×4 · Netherite ×3 · Diamant ×2 · Fer ×1"),

    # ---- almanac: home
    "behemothmoon.almanac.home.feats_title": ("Feats", "Hauts faits"),
    "behemothmoon.almanac.home.feats": (
        "The sky remembers the brave. 21 feats await you: survive a Behemoth Moon, forge the arsenal, call a moon with its seal, raise a full Meteor Beacon... Open the Advancements screen (L) to follow them.",
        "Le ciel se souvient des braves. 21 hauts faits t'attendent : survivre à une Lune Béhémoth, forger l'arsenal, appeler une lune avec son sceau, ériger un Phare météore complet... Ouvre l'écran des Progrès (L) pour les suivre."),
    "behemothmoon.almanac.home.feats_rarities": (
        "Common · Rare · Epic · Legendary: the rarer the feat, the louder the sky sings it in the chat.",
        "Commun · Rare · Épique · Légendaire : plus le haut fait est rare, plus le ciel le chante fort dans le chat."),

    # ---- almanac: arsenal
    "behemothmoon.almanac.arsenal.sword": (
        "✦ 16 damage, 2800 durability (netherite: 8 and 2031).\n✦ Forged from a netherite sword.",
        "✦ 16 dégâts, 2800 de durabilité (netherite : 8 et 2031).\n✦ Forgée à partir d'une épée en netherite."),
    "behemothmoon.almanac.arsenal.warhammer": (
        "✦ 25 damage, very slow.\n✦ Every hit sends a shockwave: monsters within 3.5 blocks take 40% of the damage and are thrown back.",
        "✦ 25 dégâts, très lent.\n✦ Chaque coup envoie une onde de choc : les monstres à 3,5 blocs subissent 40 % des dégâts et sont repoussés."),
    "behemothmoon.almanac.arsenal.armor": (
        "✦ Armor 7/16/12/7 (netherite 3/8/6/3).\n✦ Toughness 7 per piece, knockback resistance 15%.\n✦ Fire-proof, like netherite.",
        "✦ Armure 7/16/12/7 (netherite 3/8/6/3).\n✦ Robustesse 7 par pièce, résistance au recul 15 %.\n✦ Ne brûle pas, comme la netherite."),
    "behemothmoon.almanac.arsenal.set_bonus": (
        "Full set: Strength I and Resistance I under the Behemoth Moon, +1 shard per kill, the violet fog thins before your eyes, and an EPIC feat the first time you wear it.",
        "Set complet : Force I et Résistance I sous la Lune Béhémoth, +1 éclat par mob, le brouillard violet s'éclaircit devant tes yeux, et un haut fait ÉPIQUE la première fois que tu le portes."),
    "behemothmoon.almanac.arsenal.stats_title": ("Forge Figures", "Les chiffres de la forge"),
    "behemothmoon.almanac.arsenal.stat_sword": ("Sword: 16 damage (netherite 8)", "Épée : 16 dégâts (netherite 8)"),
    "behemothmoon.almanac.arsenal.stat_warhammer": ("Warhammer: 25 damage", "Marteau : 25 dégâts"),
    "behemothmoon.almanac.arsenal.stat_armor": ("Armor: 42 points (netherite 20)", "Armure : 42 points (netherite 20)"),
    "behemothmoon.almanac.arsenal.stat_toughness": ("Toughness: 28 (netherite 12)", "Robustesse : 28 (netherite 12)"),
    "behemothmoon.almanac.arsenal.stats_note": (
        "75% stronger than before. Note: vanilla Minecraft caps armor at 30 points and toughness at 20 (some mods raise these caps).",
        "75 % plus fort qu'avant. À savoir : Minecraft plafonne l'armure à 30 points et la robustesse à 20 (certains mods relèvent ces limites)."),

    # ---- almanac: beacon
    "behemothmoon.almanac.beacon.intro": (
        "A beacon that listens to the sky. Once awake it lights a violet beam up to the clouds, and from that beam falling stars leap onto the monsters around.",
        "Un phare qui écoute le ciel. Une fois éveillé, il projette un rayon violet jusqu'aux nuages, et de ce rayon jaillissent des étoiles filantes sur les monstres alentour."),
    "behemothmoon.almanac.beacon.rules": (
        "✦ Place it on a pyramid of beacon blocks, like a normal beacon.\n✦ It shoots only monsters: players, pets and villagers are safe.\n✦ Right-click it to open its menu.",
        "✦ Pose-le sur une pyramide de blocs, comme une balise normale.\n✦ Il ne vise que les monstres : joueurs, animaux et villageois ne craignent rien.\n✦ Clic droit dessus pour ouvrir son menu."),
    "behemothmoon.almanac.beacon.menu_title": ("Its Menu", "Son menu"),
    "behemothmoon.almanac.beacon.menu": (
        "✦ Pyramid, power, range, fire rate, damage per star.\n✦ The blocks of your pyramid and what each one is worth.\n✦ An on/off switch: turn it off to stop the stars (and the beam).\n✦ Glass lets the beam through; a solid roof stops it at the ceiling.",
        "✦ Pyramide, puissance, portée, cadence, dégâts par étoile.\n✦ Les blocs de ta pyramide et ce que vaut chacun.\n✦ Un interrupteur : éteins-le pour arrêter les étoiles (et le rayon).\n✦ Le verre laisse passer le rayon ; un toit plein l'arrête au plafond."),

    # ---- almanac: enchantments
    "behemothmoon.almanac.enchants.intro": (
        "Three enchantments born of the Behemoth Moon. No enchanting table knows them: you write them with shards, or find them where the old powers sleep.",
        "Trois enchantements nés de la Lune Béhémoth. Aucune table d'enchantement ne les connaît : on les écrit avec des éclats, ou on les trouve là où dorment les anciennes puissances."),
    "behemothmoon.almanac.enchants.rules": (
        "✦ Craft the book (level I), then combine two identical books at an anvil to reach II, then III.\n✦ Colossus Slayer and Starfall go on swords, axes, tridents and other melee weapons; Lunar Aegis on chestplates.",
        "✦ Crafte le livre (niveau I), puis combine deux livres identiques à l'enclume pour monter au II, puis au III.\n✦ Tueur de colosses et Chute d'étoiles vont sur les épées, haches, tridents et autres armes de mêlée ; Égide lunaire sur les plastrons."),
    "behemothmoon.almanac.enchants.where_title": ("Where to Find Them", "Où les trouver"),
    "behemothmoon.almanac.enchants.where": (
        "✦ Loot chests: random enchanted books, and extra chances in ancient cities, end cities, bastions, stronghold libraries, mansions, temples, dungeons and mineshafts.\n✦ Librarian villagers can sell them.\n✦ The Happy Day merchant always offers one (level I).\n✦ Never at the enchanting table.",
        "✦ Coffres : livres enchantés aléatoires, et chances en plus dans les cités antiques, cités de l'End, bastions, bibliothèques de forteresse, manoirs, temples, donjons et puits de mine.\n✦ Les villageois bibliothécaires peuvent les vendre.\n✦ Le marchand du Jour Heureux en propose toujours un (niveau I).\n✦ Jamais à la table d'enchantement."),
    "behemothmoon.almanac.enchants.feedback": (
        "Colossus Slayer throws scarlet sparks when its bonus applies (big monsters and Behemoth mobs only). Lunar Aegis flashes violet and chimes when it softens a blow.",
        "Tueur de colosses projette des étincelles écarlates quand son bonus s'applique (gros monstres et mobs Béhémoth seulement). Égide lunaire brille en violet et tinte quand elle amortit un coup."),
}

ADV = {
    "root": (("Behemoth Moon", "Something enormous stirs above the clouds..."),
             ("Lune Béhémoth", "Quelque chose d'énorme s'agite au-dessus des nuages...")),
    "lunar_almanac": (("Reading the Sky", "Obtain a Lunar Almanac"), ("Lire le ciel", "Obtenir un Almanach lunaire")),
    "lunar_hourglass": (("Sands of the Moon", "Obtain a Lunar Hourglass"), ("Les sables de la lune", "Obtenir un Sablier lunaire")),
    "seal_used": (("Moon Caller", "Break a Lunar Seal to summon a moon"),
                  ("Celui qui appelle la lune", "Briser un Sceau lunaire pour invoquer une lune")),
    "seal_behemoth": (("Call of the Behemoth", "Summon a Behemoth Moon with its seal. Are you sure about this?"),
                      ("L'appel du Béhémoth", "Invoquer une Lune Béhémoth avec son sceau. Tu es sûr de toi ?")),
    "behemoth_moon_seen": (("The Heavy Hitters Are Out", "Witness a Behemoth Moon rise"),
                           ("Les gros morceaux sont de sortie", "Assister au lever d'une Lune Béhémoth")),
    "survived_behemoth_moon": (("Dawn of the Survivors", "Survive a Behemoth Moon until the Happy Day"),
                               ("L'aube des survivants", "Survivre à une Lune Béhémoth jusqu'au Jour Heureux")),
    "happy_merchant": (("Happy Customer", "Trade with the Happy Day Merchant"),
                       ("Client heureux", "Commercer avec le Marchand du Jour Heureux")),
    "first_behemoth_kill": (("Giant Slayer", "Kill a monster of the Behemoth Moon"),
                            ("Tueur de géants", "Tuer un monstre de la Lune Béhémoth")),
    "behemoth_hunter": (("Behemoth Hunter", "Kill 25 monsters of the Behemoth Moon"),
                        ("Chasseur de Béhémoths", "Tuer 25 monstres de la Lune Béhémoth")),
    "behemoth_bane": (("Bane of the Behemoths", "Kill 100 monsters of the Behemoth Moon"),
                      ("Fléau des Béhémoths", "Tuer 100 monstres de la Lune Béhémoth")),
    "behemoth_shard": (("A Fallen Fragment", "Obtain a Behemoth Shard"), ("Un fragment tombé du ciel", "Obtenir un Éclat de Béhémoth")),
    "behemoth_ingot": (("Moon-Forged", "Forge a Behemoth Ingot"), ("Forgé par la lune", "Forger un Lingot de Béhémoth")),
    "behemoth_sword": (("Blade of the Eclipse", "Forge the Behemoth Sword"), ("Lame de l'éclipse", "Forger l'Épée de Béhémoth")),
    "behemoth_warhammer": (("Hammer of the Heavens", "Forge the Behemoth Warhammer"),
                           ("Marteau des cieux", "Forger le Marteau de guerre de Béhémoth")),
    "earthshaker": (("Earthshaker", "Hit 4 or more monsters with a single shockwave of the Warhammer"),
                    ("Ébranleur de terre", "Toucher au moins 4 monstres avec une seule onde de choc du Marteau")),
    "full_behemoth_armor": (("Clad in the Behemoth", "Wear the full Behemoth armor"),
                            ("Revêtu du Béhémoth", "Porter l'armure de Béhémoth complète")),
    "meteor_beacon": (("Star Forge", "Wake a Meteor Beacon on a pyramid"), ("La forge d'étoiles", "Éveiller un Phare météore sur une pyramide")),
    "meteor_beacon_full": (("Citadel of Falling Stars", "Power a Meteor Beacon with a full 4-layer pyramid"),
                           ("Citadelle des étoiles filantes", "Alimenter un Phare météore avec une pyramide complète de 4 étages")),
    "lunar_book": (("Forbidden Lore", "Obtain a Behemoth enchanted book"), ("Savoir interdit", "Obtenir un livre enchanté du Béhémoth")),
    "starfall_kill": (("Wish Upon a Falling Star", "Kill a monster with a Starfall star"),
                      ("Fais un vœu", "Tuer un monstre avec une étoile de Chute d'étoiles")),
    "all_lunar_books": (("Moonlit Library", "Own the Colossus Slayer, Starfall and Lunar Aegis books"),
                        ("Bibliothèque au clair de lune", "Posséder les livres Tueur de colosses, Chute d'étoiles et Égide lunaire")),
}
for name, ((en_t, en_d), (fr_t, fr_d)) in ADV.items():
    SET[f"advancements.behemothmoon.{name}.title"] = (en_t, fr_t)
    SET[f"advancements.behemothmoon.{name}.description"] = (en_d, fr_d)


def update(file, index):
    path = os.path.join(LANG, file)
    data = json.load(open(path, encoding="utf-8"))
    for key in REMOVE:
        data.pop(key, None)
    for key, values in SET.items():
        data[key] = values[index]
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")
    return data


if __name__ == "__main__":
    update("en_us.json", 0)
    fr = update("fr_fr.json", 1)
    # Canadian French players get the same French texts.
    with open(os.path.join(LANG, "fr_ca.json"), "w", encoding="utf-8") as f:
        json.dump(fr, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print(len(SET), "keys set,", len(REMOVE), "removed")
