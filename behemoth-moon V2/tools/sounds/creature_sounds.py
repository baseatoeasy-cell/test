"""v2.19.0 - the sounds of the Vale's creatures and of the Vale itself (Alexandre: every animal has its own sounds).

One table for everything: each creature's sound kinds (synthesised files of this mod - tools/sounds/synth_creatures.py
- or Minecraft sounds re-tuned), the clip times they play at, the subtitles. Run:

    python3 tools/sounds/creature_sounds.py

writes the creature entries of assets/behemothmoon/sounds.json (other entries kept), the list of sound events
(behemothmoon_creatures/sound_events.json, registered by ModCreatureSounds) and the subtitles in the three languages.
import_creatures.py adds each species' "sounds" block (sounds_for).
"""
import collections
import json
import os
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources")
MOD = "behemothmoon"


def own(*names, volume=1.0, pitch=1.0, att=None):
    """Files of this mod (sounds/<name>.ogg)."""
    out = []
    for n in names:
        e = {"name": f"{MOD}:{n}", "volume": volume, "pitch": pitch}
        if att:
            e["attenuation_distance"] = att
        out.append(e)
    return out


def mc(*names, volume=1.0, pitch=1.0, att=None):
    """Minecraft's own sound files, re-tuned."""
    out = []
    for n in names:
        e = {"name": f"minecraft:{n}", "volume": volume, "pitch": pitch}
        if att:
            e["attenuation_distance"] = att
        out.append(e)
    return out


def rng(prefix, a, b):
    return [f"{prefix}{i}" for i in range(a, b + 1)]


def ev(name, volume=1.0, pitch=1.0):
    """v2.25.0 - a Minecraft sound event played under this one's name, re-tuned (its own files, whatever they are)."""
    return [{"name": f"minecraft:{name}", "type": "event", "volume": volume, "pitch": pitch}]


def evs(*entries):
    out = []
    for e in entries:
        out += e
    return out


# species -> kind -> (subtitle FR, subtitle EN, files)
KINDS = {
    "valcorne": {
        "ambient": ("Valcorne grogne", "Valcorne grunts", own(*rng("creature/valcorne/grunt", 1, 3), volume=0.8)),
        "young_ambient": ("Petit Valcorne grogne", "Valcorne calf grunts", own(*rng("creature/valcorne/young_grunt", 1, 2), volume=0.7)),
        "call": ("Valcorne brame", "Valcorne bugles", own("creature/valcorne/call1", "creature/valcorne/call2", volume=0.8, att=40)),
        "young_call": ("Petit Valcorne appelle", "Valcorne calf calls", own("creature/valcorne/young_call1", "creature/valcorne/young_call2", volume=0.6, att=24)),
        "alert": ("Valcorne s'ébroue", "Valcorne snorts", mc(*rng("mob/horse/breathe", 1, 3), volume=0.9, pitch=0.75)),
        "step": ("Sabots", "Hooves", mc(*rng("mob/horse/soft", 1, 6), volume=0.4, pitch=0.8)),
        "eat": ("Valcorne broute", "Valcorne grazes", mc(*rng("entity/horse/eat", 1, 5), volume=0.6, pitch=0.75)),
        "drink": ("Valcorne boit", "Valcorne drinks", mc("random/drink", volume=0.5, pitch=0.65)),
        "warn": ("Valcorne frappe du sabot", "Valcorne stamps", mc("mob/horse/land", volume=0.9, pitch=0.8)),
        "strike": ("Coup de bois", "Antler strike", mc("mob/goat/impact1", "mob/goat/impact2", volume=1.0, pitch=0.8)),
        "hurt": ("Valcorne blessé", "Valcorne hurts", mc(*rng("mob/goat/hurt", 1, 4), volume=0.9, pitch=0.6)),
        "death": ("Valcorne meurt", "Valcorne dies", mc(*rng("mob/goat/death", 1, 5), volume=1.0, pitch=0.55)),
        "young_hurt": ("Petit Valcorne blessé", "Valcorne calf hurts", mc(*rng("mob/goat/hurt", 1, 4), volume=0.7, pitch=1.05)),
        "young_death": ("Petit Valcorne meurt", "Valcorne calf dies", mc(*rng("mob/goat/death", 1, 5), volume=0.8, pitch=1.05)),
    },
    "lynx_du_val": {
        "ambient": ("Lynx ronronne", "Lynx purrs", mc(*rng("mob/cat/ocelot/idle", 1, 4), volume=0.5, pitch=0.65)),
        "growl": ("Lynx feule", "Lynx hisses", mc(*rng("mob/cat/hiss", 1, 3), volume=1.0, pitch=0.7)),
        "swipe": ("Coup de patte", "Paw swipe", mc(*rng("entity/player/attack/sweep", 1, 5), volume=0.6, pitch=1.4)),
        "pounce": ("Lynx bondit", "Lynx pounces", mc(*rng("entity/player/attack/sweep", 1, 5), volume=0.5, pitch=0.9)),
        "step": ("Pas feutrés", "Padded steps", mc(*rng("mob/wolf/step", 1, 5), volume=0.2, pitch=1.2)),
        "hurt": ("Lynx blessé", "Lynx hurts", mc(*rng("mob/cat/hitt", 1, 3), volume=0.9, pitch=0.7)),
        "death": ("Lynx meurt", "Lynx dies", mc(*rng("mob/cat/hitt", 1, 3), volume=1.0, pitch=0.55)),
    },
    "dragon_de_jade": {
        "ambient": ("Dragon de jade gronde", "Jade Dragon rumbles", mc(*rng("mob/ravager/idle", 1, 5), volume=1.0, pitch=0.7)
                    + mc(*rng("mob/enderdragon/growl", 1, 4), volume=0.8, pitch=1.3)),
        "warn": ("Dragon de jade avertit", "Jade Dragon warns", mc(*rng("mob/ravager/roar", 1, 4), volume=1.5, pitch=0.85, att=48)),
        "breath": ("Souffle de jade", "Jade breath", mc(*rng("mob/blaze/breathe", 1, 4), volume=1.4, pitch=0.5, att=32)),
        "slam": ("Le sol se fend", "The ground splits", mc(*rng("random/explode", 1, 4), volume=0.7, pitch=1.5, att=40)),
        "bite": ("Morsure", "Bite", mc(*rng("mob/ravager/bite", 1, 3), volume=1.2, pitch=0.85)),
        "wings": ("Battement d'ailes", "Wing beat", mc(*rng("mob/enderdragon/wings", 1, 6), volume=0.8, pitch=1.15, att=40)),
        "step": ("Pas lourds", "Heavy steps", mc(*rng("mob/ravager/step", 1, 5), volume=0.5, pitch=0.95)),
        "sleep": ("Dragon de jade dort", "Jade Dragon sleeps", mc(*rng("mob/fox/sleep", 1, 5), volume=0.8, pitch=0.45)),
        "hurt": ("Dragon de jade blessé", "Jade Dragon hurts", mc(*rng("mob/enderdragon/hit", 1, 4), volume=1.0, pitch=1.15)),
        "death": ("Dragon de jade vaincu", "Jade Dragon falls", mc(*rng("mob/ravager/death", 1, 3), volume=1.5, pitch=0.7, att=48)),
    },
    "plieur_de_cime": {
        "ambient": ("Plieur babille", "Treetop Folder chitters", own(*rng("creature/plieur/trill", 1, 3), volume=0.35, att=12)),
        "flap": ("Plieur se pose", "Treetop Folder lands", mc(*rng("block/azalea_leaves/step", 1, 5), volume=0.5, pitch=0.9, att=12)),
        "hurt": ("Plieur blessé", "Treetop Folder hurts", mc(*rng("mob/bat/hurt", 1, 4), volume=0.7, pitch=1.1)),
        "death": ("Plieur meurt", "Treetop Folder dies", mc("mob/bat/death", volume=0.7, pitch=1.2)),
    },
    "oriflamme_du_val": {
        "ambient": ("Oriflamme bourdonne", "Oriflamme hums", own("creature/oriflamme/hum1", "creature/oriflamme/hum2", volume=0.3, att=12)),
        "dispersion": ("Oriflamme sème", "Oriflamme sows", own("creature/oriflamme/dispersion", volume=0.5, att=12)),
        "rise": ("Oriflamme s'élève", "Oriflamme rises", mc(*rng("mob/phantom/flap", 1, 6), volume=0.25, pitch=0.8, att=12)),
        "hurt": ("Oriflamme touchée", "Oriflamme hurts", mc(*rng("block/amethyst/step", 1, 5), volume=0.8, pitch=1.4)),
        "death": ("Oriflamme se déchire", "Oriflamme tears", mc(*rng("block/amethyst/break", 1, 4), volume=0.8, pitch=1.4)),
    },
    "deux_rames": {
        "swim": ("Deux-Rames nage", "Two-Oars swims", mc(*rng("entity/fish/swim", 1, 7), volume=0.15, pitch=0.9, att=8)),
        "flop": ("Deux-Rames se débat", "Two-Oars flops", mc(*rng("entity/fish/flop", 1, 4), volume=0.8, pitch=0.95)),
        "dig": ("Deux-Rames fouille", "Two-Oars digs", mc(*rng("step/sand", 1, 5), volume=0.5, pitch=1.2)),
        "hurt": ("Deux-Rames blessé", "Two-Oars hurts", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=1.0)),
        "death": ("Deux-Rames meurt", "Two-Oars dies", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=0.85)),
    },
    "poisson_de_jade": {
        "swim": ("Poisson de jade nage", "Jade Fish swims", mc(*rng("entity/fish/swim", 1, 7), volume=0.12, pitch=1.2, att=8)),
        "flop": ("Poisson de jade se débat", "Jade Fish flops", mc(*rng("entity/fish/flop", 1, 4), volume=0.8, pitch=1.15)),
        "regroup": ("Le banc se regroupe", "The school regroups", mc(*rng("entity/fish/swim", 4, 7), volume=0.35, pitch=1.35)),
        "hurt": ("Poisson de jade blessé", "Jade Fish hurts", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=1.15)),
        "death": ("Poisson de jade meurt", "Jade Fish dies", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=1.0)),
    },
    "sonde_roche": {
        "ambient": ("Sonde-roche tapote", "Rock Sounder taps", own("creature/sonde/clicks1", "creature/sonde/clicks2", volume=0.4, att=12)),
        "knock": ("Sonde-roche sonde la roche", "Rock Sounder knocks", own(*rng("creature/sonde/knock", 1, 3), volume=1.0, att=32)),
        "retreat": ("Sonde-roche se replie", "Rock Sounder curls up", mc(*rng("block/tuff/step", 1, 5), volume=0.8, pitch=0.7)),
        "step": ("Griffes sur la pierre", "Claws on stone", mc(*rng("step/stone", 1, 5), volume=0.25, pitch=1.3)),
        "hurt": ("Sonde-roche blessé", "Rock Sounder hurts", mc(*rng("mob/turtle/hurt", 1, 5), volume=0.8, pitch=0.8)),
        "death": ("Sonde-roche meurt", "Rock Sounder dies", mc(*rng("mob/turtle/death", 1, 3), volume=0.8, pitch=0.8)),
    },
    "echassier_ilun": {
        "ambient": ("Échassier croasse", "Ilun Wader croaks", own("creature/echassier/croak1", "creature/echassier/croak2", volume=0.8, att=32)),
        "alarm": ("Échassier donne l'alarme", "Ilun Wader alarms", own("creature/echassier/alarm", volume=1.0, att=40)),
        "wings": ("Battement d'ailes", "Wing beat", mc(*rng("mob/parrot/fly", 1, 8), volume=0.9, pitch=0.55)),
        "wade": ("Échassier patauge", "Ilun Wader wades", mc(*rng("liquid/swim", 1, 4), volume=0.15, pitch=1.3)),
        "step": ("Pas", "Steps", mc("mob/chicken/step1", "mob/chicken/step2", volume=0.3, pitch=0.7)),
        "peck": ("Échassier picore", "Ilun Wader pecks", mc("liquid/splash", volume=0.15, pitch=2.0)),
        "preen": ("Échassier lisse ses plumes", "Ilun Wader preens", mc(*rng("mob/parrot/fly", 1, 8), volume=0.3, pitch=1.6)),
        "hurt": ("Échassier blessé", "Ilun Wader hurts", mc("mob/parrot/hurt1", "mob/parrot/hurt2", volume=0.9, pitch=0.6)),
        "death": ("Échassier meurt", "Ilun Wader dies", mc(*rng("mob/parrot/death", 1, 4), volume=0.9, pitch=0.6)),
    },
    "papillon_des_voutes": {
        "ambient": ("Papillon des voûtes bat des ailes", "Vault Moth flutters", own("creature/papillon/flutter1", "creature/papillon/flutter2", volume=0.25, att=8)),
        "flutter": ("Ailes qui battent", "Wings beat", own("creature/papillon/flutter1", "creature/papillon/flutter2", volume=0.2, att=8)),
        "sip": ("Papillon butine", "Vault Moth sips", mc(*rng("block/azalea_leaves/step", 1, 5), volume=0.25, pitch=1.5, att=8)),
        "hurt": ("Papillon touché", "Vault Moth hurts", own("creature/papillon/flutter1", volume=0.5, pitch=1.4, att=10)),
        "death": ("Papillon tombe", "Vault Moth falls", mc(*rng("block/azalea_leaves/break", 1, 5), volume=0.6, pitch=1.2, att=10)),
    },
    "mousselet_des_corniches": {
        "ambient": ("Mousselet souffle", "Ledge Mossling chuffs", own(*rng("creature/mousselet/chuff", 1, 3), volume=0.5, att=12)),
        "chew": ("Mousselet broute", "Ledge Mossling chews", mc(*rng("entity/horse/eat", 1, 5), volume=0.3, pitch=1.4, att=10)),
        "rub": ("Mousselet se frotte", "Ledge Mossling rubs", mc(*rng("block/moss/step", 1, 6), volume=0.6, pitch=0.8, att=10)),
        "alarm": ("Mousselet couine", "Ledge Mossling squeaks", own("creature/mousselet/squeak1", "creature/mousselet/squeak2", volume=0.6, att=16)),
        "step": ("Petits pas", "Little steps", mc(*rng("block/moss/step", 1, 6), volume=0.15, pitch=1.3)),
        "hurt": ("Mousselet blessé", "Ledge Mossling hurts", own("creature/mousselet/squeak1", "creature/mousselet/squeak2", volume=0.8, pitch=0.9, att=16)),
        "death": ("Mousselet meurt", "Ledge Mossling dies", own("creature/mousselet/squeak2", volume=0.8, pitch=0.7, att=16)),
    },
    # v2.22.0 - the Mers de Regolithe
    "picore_lune": {
        "ambient": ("Picore-lune pépie", "Moonpecker chirps", own("creature/picore/chirp1", "creature/picore/chirp2", volume=0.45, att=16)),
        "wings": ("Battement d'ailes", "Wing beat", mc(*rng("mob/parrot/fly", 1, 8), volume=0.4, pitch=1.2, att=12)),
        "peck": ("Picore-lune picore", "Moonpecker pecks", mc(*rng("step/sand", 1, 5), volume=0.3, pitch=1.6, att=8)),
        "alarm": ("Picore-lune s'alarme", "Moonpecker alarms", own("creature/picore/chirp2", volume=0.7, pitch=1.1, att=20)),
        "hurt": ("Picore-lune blessé", "Moonpecker hurts", mc("mob/parrot/hurt1", "mob/parrot/hurt2", volume=0.7, pitch=1.0)),
        "death": ("Picore-lune meurt", "Moonpecker dies", mc(*rng("mob/parrot/death", 1, 4), volume=0.7, pitch=1.0)),
    },
    "sautefaille_du_croissant": {
        "ambient": ("Sautefaille bêle", "Rift Leaper bleats", own(*rng("creature/sautefaille/bleat", 1, 3), volume=0.6, att=16)),
        "alert": ("Sautefaille s'alarme", "Rift Leaper alarms", own("creature/sautefaille/bleat2", volume=0.9, pitch=1.15, att=24)),
        "eat": ("Sautefaille broute", "Rift Leaper grazes", mc(*rng("entity/horse/eat", 1, 5), volume=0.45, pitch=1.1)),
        "step": ("Sabots sur la roche", "Hooves on rock", mc(*rng("step/stone", 1, 5), volume=0.25, pitch=1.3)),
        "leap": ("Sautefaille bondit", "Rift Leaper leaps", mc(*rng("mob/horse/soft", 1, 6), volume=0.6, pitch=1.2)),
        "land": ("Sautefaille se reçoit", "Rift Leaper lands", mc("mob/horse/land", volume=0.5, pitch=1.3)),
        "hurt": ("Sautefaille blessé", "Rift Leaper hurts", mc(*rng("mob/goat/hurt", 1, 4), volume=0.8, pitch=1.15)),
        "death": ("Sautefaille meurt", "Rift Leaper dies", mc(*rng("mob/goat/death", 1, 5), volume=0.9, pitch=1.1)),
    },
    # v2.25.0 - lot 4a: the Scarlet Legion's army. Armoured soldiers growl low (a piglin brute pitched down), their steel
    # rings; Korvath's beasts roar; Ysmera's mages speak like the illagers' casters, lower.
    # v2.33.0 - the Val's royal guards (ChatGPT's lot V5: their own files, the gains of combat.json)
    "gardien_espadon": {
        "step": ("Pas du gardien", "Guardian's steps", own(*[f"creature/garde_royale/espadon_marche_{i}" for i in range(1, 5)], volume=0.6)),
        "run_step": ("Course du gardien", "Guardian runs", own(*[f"creature/garde_royale/espadon_course_{i}" for i in range(1, 5)], volume=0.7)),
        "ambient": ("Armure du gardien", "Guardian's armour", ev("item.armor.equip_chain", 0.35, 0.8)),
        "sceau": ("Le gardien prend sa garde", "Guardian takes his guard", own("creature/garde_royale/sceau", volume=0.46)),
        "taille_1": ("Taille d'espadon", "Greatsword cut", own("creature/garde_royale/taille_1", volume=0.84)),
        "taille_2": ("Revers d'espadon", "Greatsword backhand", own("creature/garde_royale/taille_2", volume=0.74)),
        "taille_3": ("Coupe d'espadon", "Greatsword sweep", own("creature/garde_royale/taille_3", volume=0.93)),
        "reprise": ("Retour en garde", "Back on guard", own("creature/garde_royale/reprise", volume=0.45)),
        "levee": ("L'espadon se lève", "Greatsword raised", own("creature/garde_royale/levee", volume=0.47)),
        "eclat": ("Éclat de jade", "Jade burst", own("creature/garde_royale/eclat", volume=0.95)),
        "hurt": ("Gardien blessé", "Guardian hurts", ev("entity.player.hurt", 0.9, 0.8)),
        "death": ("Gardien tombe", "Guardian falls", ev("entity.player.death", 1.0, 0.8)),
    },
    "gardien_gantelets": {
        "step": ("Pas du gardien", "Guardian's steps", own(*[f"creature/garde_royale/gantelets_marche_{i}" for i in range(1, 5)], volume=0.6)),
        "run_step": ("Course du gardien", "Guardian runs", own(*[f"creature/garde_royale/gantelets_course_{i}" for i in range(1, 5)], volume=0.7)),
        "ambient": ("Armure du gardien", "Guardian's armour", ev("item.armor.equip_chain", 0.35, 0.85)),
        "air_gauche": ("Poing fend l'air", "Fist cuts the air", own("creature/garde_royale/air_gauche", volume=0.56)),
        "air_droit": ("Poing fend l'air", "Fist cuts the air", own("creature/garde_royale/air_droit", volume=0.63)),
        "direct": ("Direct du gardien", "Guardian's jab", own("creature/garde_royale/direct", volume=0.61)),
        "crochet": ("Crochet du gardien", "Guardian's hook", own("creature/garde_royale/crochet", volume=0.71)),
        "uppercut": ("Uppercut du gardien", "Guardian's uppercut", own("creature/garde_royale/uppercut", volume=0.87)),
        "montee": ("Le gardien s'élance", "Guardian springs up", own("creature/garde_royale/montee", volume=0.64)),
        "reception": ("Le gardien retombe", "Guardian lands", own("creature/garde_royale/reception", volume=0.5)),
        "charge_pied": ("Le gardien arme son pied", "Guardian winds up a kick", own("creature/garde_royale/charge_pied", volume=0.33)),
        "poussee": ("Poussée du gardien", "Guardian's push", own("creature/garde_royale/poussee", volume=0.69)),
        "expulsion": ("Coup de pied expulsé", "Kick throws back", own("creature/garde_royale/expulsion", volume=1.0)),
        "chute": ("Le gardien plonge", "Guardian dives", own("creature/garde_royale/chute", volume=0.77)),
        "fracas": ("Fracas de jade", "Jade crash", own("creature/garde_royale/fracas", volume=0.99)),
        "hurt": ("Gardien blessé", "Guardian hurts", ev("entity.player.hurt", 0.9, 0.85)),
        "death": ("Gardien tombe", "Guardian falls", ev("entity.player.death", 1.0, 0.85)),
    },
    "legionnaire_de_ligne": {
        "ambient": ("Légionnaire grogne", "Legionnaire growls", ev("entity.piglin_brute.ambient", 0.7, 0.7)),
        "swing": ("Lame de Légionnaire", "Legionnaire's blade", ev("entity.player.attack.sweep", 0.9, 0.85)),
        "bash": ("Coup d'écu", "Shield bash", ev("entity.player.attack.knockback", 1.0, 0.7)),
        "step": ("Pas ferrés", "Iron-shod steps", ev("item.armor.equip_iron", 0.25, 0.7)),
        "hurt": ("Légionnaire blessé", "Legionnaire hurts", ev("entity.piglin_brute.hurt", 1.0, 0.75)),
        "death": ("Légionnaire tombe", "Legionnaire falls", ev("entity.piglin_brute.death", 1.0, 0.7)),
        "fall": ("Armure au sol", "Armour hits the ground", ev("block.anvil.land", 0.35, 0.6)),
    },
    "briseur_ecarlate": {
        "ambient": ("Briseur gronde", "Breaker rumbles", ev("entity.piglin_brute.angry", 0.8, 0.55)),
        "swing": ("Grande lame", "Greatblade swings", ev("entity.player.attack.sweep", 1.0, 0.6)),
        "heavy": ("Frappe chargée", "Charged blow", ev("entity.player.attack.strong", 1.0, 0.55)),
        "roar": ("Briseur rugit", "Breaker roars", ev("entity.piglin_brute.angry", 1.2, 0.5)),
        "step": ("Pas lourds", "Heavy steps", ev("item.armor.equip_netherite", 0.3, 0.6)),
        "hurt": ("Briseur blessé", "Breaker hurts", ev("entity.piglin_brute.hurt", 1.0, 0.6)),
        "death": ("Briseur tombe", "Breaker falls", ev("entity.piglin_brute.death", 1.0, 0.55)),
        "fall": ("Armure au sol", "Armour hits the ground", ev("block.anvil.land", 0.45, 0.5)),
    },
    "cavalier_de_bronze": {
        "ambient": ("Destrier s'ébroue", "Warhorse snorts", ev("entity.horse.breathe", 0.9, 0.7)),
        "step": ("Sabots", "Hooves", ev("entity.horse.step", 0.6, 0.75)),
        "gallop": ("Galop", "Gallop", ev("entity.horse.gallop", 0.9, 0.8)),
        "charge": ("Le Cavalier charge", "The Rider charges", evs(ev("entity.horse.angry", 1.2, 0.7))),
        "thrust": ("Coup de lance", "Lance thrust", ev("item.trident.throw", 1.0, 0.7)),
        "hurt": ("Cavalier blessé", "Rider hurts", ev("entity.horse.hurt", 1.0, 0.7)),
        "death": ("Cavalier tombe", "Rider falls", ev("entity.horse.death", 1.0, 0.7)),
    },
    "vigie_des_cretes": {
        "ambient": ("Vigie murmure", "Watcher mutters", ev("entity.vindicator.ambient", 0.5, 0.75)),
        "spot": ("La Vigie lève sa lanterne", "Watcher raises its lantern", ev("block.lantern.place", 1.0, 0.8)),
        # v2.26.0 - the alarm heard: its bell, then the war horn (synth_creatures.py --v226)
        "bell": ("La Vigie sonne la cloche", "Watcher rings the bell", own("creature/vigie/bell", volume=1.0, att=40)),
        "alarm": ("La Vigie sonne l'alarme", "Watcher sounds the alarm", own("creature/vigie/horn", volume=1.4, att=72)),
        "step": ("Pas", "Steps", ev("block.gravel.step", 0.3, 0.8)),
        "hurt": ("Vigie blessée", "Watcher hurts", ev("entity.vindicator.hurt", 1.0, 0.75)),
        "death": ("Vigie meurt", "Watcher dies", ev("entity.vindicator.death", 1.0, 0.75)),
    },
    "titan_de_korvath": {
        "ambient": ("Titan souffle", "Titan breathes", ev("entity.ravager.ambient", 0.8, 0.55)),
        "alert": ("Titan rugit", "Titan roars", ev("entity.ravager.roar", 1.4, 0.6)),
        "slam": ("Le sol tremble", "The ground shakes", evs(ev("entity.warden.attack_impact", 1.6, 0.6), ev("entity.generic.explode", 0.6, 0.7))),
        "swing": ("Coup du Titan", "Titan's blow", ev("entity.player.attack.sweep", 1.2, 0.45)),
        "impact": ("Coup de tête", "Headbutt", evs(ev("entity.ravager.attack", 1.3, 0.6), ev("entity.zombie.attack_iron_door", 0.6, 0.6))),
        "inhale": ("Le Titan inspire", "Titan draws breath", ev("entity.ravager.stunned", 1.0, 0.5)),
        "breath": ("Souffle de feu", "Fire breath", evs(ev("entity.blaze.shoot", 1.2, 0.55), ev("item.firecharge.use", 1.0, 0.6))),
        "step": ("Pas du Titan", "Titan steps", ev("entity.iron_golem.step", 1.0, 0.55)),
        "hurt": ("Titan blessé", "Titan hurts", ev("entity.iron_golem.hurt", 1.0, 0.55)),
        "death": ("Titan s'effondre", "Titan collapses", ev("entity.iron_golem.death", 1.2, 0.5)),
    },
    "molosse_de_garde_de_korvath": {
        "ambient": ("Molosse gronde", "Hound growls", ev("entity.wolf.growl", 0.9, 0.5)),
        "alert": ("Trois gueules grondent", "Three maws growl", evs(ev("entity.hoglin.angry", 1.2, 0.6), ev("entity.wolf.growl", 1.0, 0.45))),
        "bite": ("Morsure", "Bite", ev("entity.ravager.attack", 0.9, 1.1)),
        "breath": ("Souffle de braise", "Ember breath", evs(ev("item.firecharge.use", 1.0, 0.7), ev("entity.blaze.shoot", 0.6, 0.6))),
        "leap": ("Le Molosse bondit", "Hound leaps", ev("entity.horse.jump", 1.0, 0.6)),
        "step": ("Pas lourds", "Heavy paws", ev("entity.wolf.step", 0.6, 0.55)),
        "hurt": ("Molosse blessé", "Hound hurts", ev("entity.hoglin.hurt", 1.0, 0.6)),
        "death": ("Molosse meurt", "Hound dies", ev("entity.hoglin.death", 1.0, 0.55)),
    },
    "tusker": {
        # v2.25.1 - its own growls from the delivery (Faune/01-Tusker)
        "ambient": ("Tusker grogne", "Tusker grunts", own("mob/tusker/growl", volume=0.8, att=24)),
        "grunt": ("Tusker gronde", "Tusker growls", own("mob/tusker/growl", volume=1.0, att=32)),
        "charge": ("Le Tusker charge", "Tusker charges", own("mob/tusker/charge_growl", volume=1.0, att=40)),
        "impact": ("Coup de défenses", "Tusk impact", ev("entity.ravager.attack", 1.2, 0.7)),
        "bite": ("Le Tusker mord", "Tusker bites", ev("entity.hoglin.attack", 1.2, 0.6)),
        "step": ("Pas du Tusker", "Tusker steps", ev("entity.hoglin.step", 0.7, 0.6)),
        "hurt": ("Tusker blessé", "Tusker hurts", ev("entity.hoglin.hurt", 1.0, 0.55)),
        "death": ("Tusker s'effondre", "Tusker collapses", ev("entity.hoglin.death", 1.0, 0.5)),
    },
    "graveur_des_sceaux": {
        "ambient": ("Graveur murmure", "Engraver murmurs", ev("entity.evoker.ambient", 0.7, 0.7)),
        "cast": ("Graveur incante", "Engraver casts", ev("entity.evoker.prepare_attack", 1.0, 0.75)),
        "seal": ("Le sceau éclate", "The seal bursts", evs(ev("entity.evoker.cast_spell", 1.0, 0.7), ev("item.firecharge.use", 0.8, 0.6))),
        "beam": ("Rayon de sang", "Blood beam", ev("entity.evoker.cast_spell", 1.0, 0.55)),
        "buff": ("Renfort de la Légion", "Legion reinforcement", ev("entity.evoker.prepare_wololo", 1.0, 0.7)),
        "punch": ("Coup de poing", "Punch", ev("entity.player.attack.strong", 0.9, 0.7)),
        "hurt": ("Graveur blessé", "Engraver hurts", ev("entity.evoker.hurt", 1.0, 0.7)),
        "death": ("Graveur meurt", "Engraver dies", ev("entity.evoker.death", 1.0, 0.7)),
    },
    "aiguilleur_de_sang": {
        "ambient": ("Aiguilleur chuchote", "Needler whispers", ev("entity.illusioner.ambient", 0.7, 0.8)),
        "cast": ("Aiguilleur incante", "Needler casts", ev("entity.illusioner.cast_spell", 1.0, 0.8)),
        "needle": ("Aiguille de sang", "Blood needle", ev("entity.arrow.shoot", 0.8, 1.7)),
        "blink": ("L'Aiguilleur disparaît", "Needler vanishes", ev("entity.illusioner.mirror_move", 1.0, 0.8)),
        "hurt": ("Aiguilleur blessé", "Needler hurts", ev("entity.illusioner.hurt", 1.0, 0.8)),
        "death": ("Aiguilleur meurt", "Needler dies", ev("entity.illusioner.death", 1.0, 0.8)),
    },
    # v2.25.1 - the scarlet region's wildlife: the delivery's own sounds where there are some, Minecraft's re-tuned otherwise
    "fauchecendre": {
        "ambient": ("Fauchecendre siffle", "Ashreaper whistles", own("mob/fauchecendre/signal", volume=0.7, att=32)),
        "alert": ("Fauchecendre lance son signal", "Ashreaper calls", own("mob/fauchecendre/signal", volume=1.0, att=40)),
        "bite": ("Morsure du Fauchecendre", "Ashreaper bites", own("mob/fauchecendre/morsure", volume=1.0)),
        "claws": ("Griffes", "Claws", own("mob/fauchecendre/griffes", volume=1.0)),
        "step": ("Pas griffus", "Clawed steps", ev("entity.horse.step", 0.4, 1.3)),
        "hurt": ("Fauchecendre blessé", "Ashreaper hurts", ev("entity.ravager.hurt", 0.9, 1.4)),
        "death": ("Fauchecendre meurt", "Ashreaper dies", ev("entity.ravager.death", 1.0, 1.3)),
    },
    "tarantule_des_failles": {
        "ambient": ("Tarantule cliquette", "Tarantula clicks", ev("entity.spider.ambient", 0.5, 0.5)),
        "listen": ("La Tarantule écoute", "Tarantula listens", own("mob/tarantule_des_failles/ecoute", volume=0.9)),
        "bite": ("Morsure de Tarantule", "Tarantula bites", own("mob/tarantule_des_failles/morsure", volume=1.0)),
        "leap": ("La Tarantule bondit", "Tarantula leaps", own("mob/tarantule_des_failles/bond", volume=1.0)),
        "step": ("Pattes de Tarantule", "Tarantula legs", ev("entity.spider.step", 0.5, 0.6)),
        "hurt": ("Tarantule blessée", "Tarantula hurts", ev("entity.spider.hurt", 1.0, 0.55)),
        "death": ("Tarantule meurt", "Tarantula dies", ev("entity.spider.death", 1.0, 0.55)),
    },
    "prionosuchus_des_greves": {
        "ambient": ("Prionosuchus souffle", "Prionosuchus hisses", ev("entity.hoglin.ambient", 0.5, 1.3)),
        "splash": ("Plongeon", "Splash", own("mob/prionosuchus/eclaboussure", volume=1.0)),
        "bite": ("Morsure du Prionosuchus", "Prionosuchus bites", own("mob/prionosuchus/morsure", volume=1.0)),
        "hurt": ("Prionosuchus blessé", "Prionosuchus hurts", ev("entity.hoglin.hurt", 1.0, 1.2)),
        "death": ("Prionosuchus meurt", "Prionosuchus dies", ev("entity.hoglin.death", 1.0, 1.2)),
    },
    "mosasaure_des_gouffres": {
        "ambient": ("Mosasaure gronde", "Mosasaur rumbles", ev("entity.elder_guardian.ambient", 0.6, 0.6)),
        "bite": ("Morsure du Mosasaure", "Mosasaur bites", own("mob/mosasaure/morsure", volume=1.0, att=32)),
        "breath": ("Jet de feu sous l'eau", "Underwater fire jet", own("mob/mosasaure/souffle", volume=1.0, att=32)),
        "bubble": ("Bulles", "Bubbles", own("mob/mosasaure/bulle", volume=0.8)),
        "hurt": ("Mosasaure blessé", "Mosasaur hurts", ev("entity.elder_guardian.hurt", 1.0, 0.6)),
        "death": ("Mosasaure meurt", "Mosasaur dies", ev("entity.elder_guardian.death", 1.0, 0.6)),
    },
    "charognard_ecarlate": {
        "ambient": ("Charognard croasse", "Scavenger croaks", ev("entity.parrot.ambient", 0.6, 0.5)),
        "wings": ("Battements d'ailes", "Wingbeats", ev("entity.parrot.fly", 0.8, 0.55)),
        "peck": ("Le Charognard picore les os", "Scavenger pecks bones", ev("block.bone_block.hit", 0.7, 1.2)),
        "hurt": ("Charognard blessé", "Scavenger hurts", ev("entity.parrot.hurt", 1.0, 0.6)),
        "death": ("Charognard meurt", "Scavenger dies", ev("entity.parrot.death", 1.0, 0.6)),
    },
    "detritivore_volcanique": {
        "ambient": ("Détritivore cliquette", "Detritivore clicks", ev("entity.silverfish.ambient", 0.35, 0.6)),
        "dig": ("Le Détritivore fouille", "Detritivore digs", ev("block.sand.break", 0.8, 0.7)),
        "step": ("Pattes", "Legs", ev("entity.silverfish.step", 0.35, 0.7)),
        "hurt": ("Détritivore blessé", "Detritivore hurts", ev("entity.silverfish.hurt", 1.0, 0.7)),
        "death": ("Détritivore meurt", "Detritivore dies", ev("entity.silverfish.death", 1.0, 0.7)),
    },

    "lava_golem": {
        "ambient": ("Lave qui couve", "Smouldering lava", ev("block.lava.ambient", 0.5, 0.7)),
        "wake": ("Le Lava Golem se réveille", "Lava Golem wakes", own("mob/lava_golem/reveil", volume=1.0, att=32)),
        "step": ("Pas de basalte", "Basalt steps", own("mob/lava_golem/pas", volume=0.8, att=24)),
        "breach": ("La roche cède", "The rock gives way", own("mob/lava_golem/percee", volume=1.0, att=40)),
        "emerge": ("Le Golem remonte", "The Golem rises", own("mob/lava_golem/sortie", volume=1.0, att=40)),
        "sweep": ("Revers de basalte", "Basalt backhand", own("mob/lava_golem/revers", volume=1.0, att=32)),
        "slam": ("Écrasement", "Crush", own("mob/lava_golem/ecrasement", volume=1.0, att=40)),
        "hurt": ("Lava Golem blessé", "Lava Golem hurts", ev("entity.iron_golem.hurt", 1.0, 0.5)),
        "death": ("Lava Golem s'effondre", "Lava Golem collapses", ev("entity.iron_golem.death", 1.0, 0.5)),
    },
    "roussette_des_fumerolles": {
        "ambient": ("Roussette pépie", "Fumarole bat squeaks", own("mob/roussette_des_fumerolles/cri", volume=0.4, att=16)),
        "cry": ("Roussette crie", "Fumarole bat cries", own("mob/roussette_des_fumerolles/cri", volume=0.8, att=24)),
        "wings": ("Battements de Roussette", "Bat wingbeats", own("mob/roussette_des_fumerolles/battement", volume=0.5, att=16)),
        "grip": ("La Roussette s'accroche", "Bat grips the vault", own("mob/roussette_des_fumerolles/accroche", volume=0.7, att=16)),
        "hurt": ("Roussette blessée", "Fumarole bat hurts", ev("entity.bat.hurt", 1.0, 0.7)),
        "death": ("Roussette meurt", "Fumarole bat dies", ev("entity.bat.death", 1.0, 0.7)),
    },
    "gecko_des_lianes": {
        "step": ("Pattes de Gecko", "Gecko steps", own("mob/gecko_des_lianes/appui", volume=0.5, att=12)),
        "autotomy": ("Le Gecko lâche sa queue", "Gecko drops its tail", own("mob/gecko_des_lianes/autotomie", volume=1.0, att=16)),
        "grip": ("Le Gecko s'agrippe", "Gecko grips", own("mob/gecko_des_lianes/prise", volume=0.7, att=12)),
        "hurt": ("Gecko blessé", "Gecko hurts", ev("entity.silverfish.hurt", 0.8, 1.5)),
        "death": ("Gecko meurt", "Gecko dies", ev("entity.silverfish.death", 0.8, 1.5)),
    },
    "loup_des_iles": {
        # v2.24.1 (Alexandre: the howl was too strange) - a real wolf's howl, low and not too loud
        "ambient": ("Loup des îles hurle", "Isle Wolf howls", mc("mob/wolf/howl1", "mob/wolf/howl2", volume=0.4, pitch=0.85, att=32)),
        "growl": ("Loup des îles gronde", "Isle Wolf growls", own("creature/loup/growl1", "creature/loup/growl2", volume=0.9, att=16)),
        "bite": ("Morsure", "Bite", mc(*rng("mob/ravager/bite", 1, 3), volume=0.8, pitch=1.4)),
        # v2.24.0 (Alexandre: the leap sounded like a blow struck) - a huff as it springs, not the player's sword sweep
        "leap": ("Loup des îles bondit", "Isle Wolf leaps", mc(*rng("mob/horse/breathe", 1, 3), volume=0.55, pitch=1.35)),
        "step": ("Pas feutrés", "Padded steps", mc(*rng("mob/wolf/step", 1, 5), volume=0.25, pitch=0.85)),
        "hurt": ("Loup des îles blessé", "Isle Wolf hurts", mc(*rng("mob/wolf/hurt", 1, 3), volume=0.9, pitch=0.75)),
        "death": ("Loup des îles meurt", "Isle Wolf dies", mc("mob/wolf/death", volume=1.0, pitch=0.7)),
    },
    "fendecume": {
        "ambient": ("Fendécume gronde", "Foamsplitter growls", own("creature/fendecume/growl1", volume=0.6, att=12)),
        "warn": ("Fendécume ouvre ses ouïes", "Foamsplitter flares its gills", own("creature/fendecume/rattle", volume=1.0, att=20)),
        "bite": ("Morsure", "Bite", mc(*rng("mob/ravager/bite", 1, 3), volume=0.9, pitch=1.2)),
        "tail": ("Coup de queue", "Tail sweep", mc(*rng("entity/player/attack/sweep", 1, 5), volume=0.8, pitch=0.7)),
        "dive": ("Fendécume plonge", "Foamsplitter dives", mc("liquid/splash", volume=0.5, pitch=0.8)),
        "step": ("Griffes mouillées", "Wet claws", mc(*rng("step/stone", 1, 5), volume=0.25, pitch=0.8)),
        "hurt": ("Fendécume blessé", "Foamsplitter hurts", own("creature/fendecume/growl2", volume=1.0, pitch=1.2, att=16)),
        "death": ("Fendécume meurt", "Foamsplitter dies", own("creature/fendecume/growl2", volume=1.0, pitch=0.8, att=16)),
    },
    "kraken_des_profondeurs": {
        "ambient": ("Kraken gronde dans les profondeurs", "Kraken rumbles in the deep", own("creature/kraken/rumble1", "creature/kraken/rumble2", volume=1.0, att=40)),
        "grab": ("Le Kraken lance un bras", "Kraken lashes an arm", mc(*rng("entity/player/attack/sweep", 1, 5), volume=1.0, pitch=0.5, att=24)),
        "hold": ("Le Kraken serre", "Kraken squeezes", mc(*rng("mob/ravager/bite", 1, 3), volume=1.0, pitch=0.55, att=24)),
        "hurt": ("Kraken blessé", "Kraken hurts", mc(*rng("mob/enderdragon/hit", 1, 4), volume=1.0, pitch=0.7)),
        "death": ("Kraken vaincu", "Kraken defeated", mc(*rng("mob/ravager/death", 1, 3), volume=1.4, pitch=0.5, att=48)),
    },
    "meduse_lanterne": {
        "ambient": ("Méduse-lanterne pulse", "Lantern Jelly pulses", own("creature/meduse/bubble1", volume=0.3, att=10)),
        "bubble": ("Une bulle d'air remonte", "An air bubble rises", own("creature/meduse/bubble2", volume=0.8, att=16)),
        "hurt": ("Méduse-lanterne touchée", "Lantern Jelly hurts", mc(*rng("block/amethyst/step", 1, 5), volume=0.6, pitch=0.6)),
        "death": ("Méduse-lanterne s'éteint", "Lantern Jelly fades", own("creature/meduse/bubble2", volume=0.8, pitch=0.7, att=12)),
    },
    "voilier_des_brisants": {
        "swim": ("Voilier nage", "Breaker Sailray swims", mc(*rng("entity/fish/swim", 1, 7), volume=0.2, pitch=0.6, att=10)),
        "surface": ("Une voile fend la surface", "A sail breaks the surface", mc(*rng("liquid/swim", 1, 4), volume=0.4, pitch=0.7, att=20)),
        "dive": ("Voilier plonge", "Breaker Sailray dives", mc("liquid/splash", volume=0.5, pitch=0.7)),
        "hurt": ("Voilier blessé", "Breaker Sailray hurts", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=0.6)),
        "death": ("Voilier meurt", "Breaker Sailray dies", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=0.5)),
    },
    "retourne_galet": {
        "ambient": ("Retourne-galet cliquette", "Pebble Flipper clicks", own("creature/retourne/clicks1", "creature/retourne/clicks2", volume=0.4, att=10)),
        "lift": ("Un galet se soulève", "A pebble is lifted", mc(*rng("block/tuff/step", 1, 5), volume=0.6, pitch=1.1, att=10)),
        "retreat": ("Retourne-galet se replie", "Pebble Flipper tucks in", mc(*rng("mob/turtle/hurt", 1, 5), volume=0.4, pitch=1.5)),
        "step": ("Petites pattes", "Little legs", mc(*rng("step/sand", 1, 5), volume=0.15, pitch=1.6)),
        "hurt": ("Retourne-galet blessé", "Pebble Flipper hurts", mc(*rng("mob/turtle/hurt", 1, 5), volume=0.8, pitch=1.4)),
        "death": ("Retourne-galet meurt", "Pebble Flipper dies", mc(*rng("mob/turtle/death", 1, 3), volume=0.8, pitch=1.4)),
    },
    "fusant_amethyste": {
        "swim": ("Fusant nage", "Amethyst Darter swims", mc(*rng("entity/fish/swim", 1, 7), volume=0.12, pitch=1.1, att=8)),
        "flop": ("Fusant se débat", "Amethyst Darter flops", mc(*rng("entity/fish/flop", 1, 4), volume=0.8, pitch=1.1)),
        "hunt": ("Le banc chasse en surface", "The school hunts at the surface", mc("liquid/splash", volume=0.35, pitch=1.4, att=24)),
        "hurt": ("Fusant blessé", "Amethyst Darter hurts", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=1.1)),
        "death": ("Fusant meurt", "Amethyst Darter dies", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=0.95)),
    },
    "pelerin_du_croissant": {
        "ambient": ("Pèlerin chante", "Crescent Pilgrim sings", own("creature/pelerin/song1", "creature/pelerin/song2", volume=1.0, att=64)),
        "blow": ("Pèlerin souffle", "Crescent Pilgrim blows", own("creature/pelerin/blow", volume=1.2, att=64)),
        "dive": ("Pèlerin plonge", "Crescent Pilgrim dives", mc("liquid/splash", volume=1.0, pitch=0.5, att=40)),
        "hurt": ("Pèlerin blessé", "Crescent Pilgrim hurts", mc(*rng("mob/turtle/hurt", 1, 5), volume=1.0, pitch=0.45)),
        "death": ("Pèlerin meurt", "Crescent Pilgrim dies", own("creature/pelerin/song2", volume=1.2, pitch=0.7, att=64)),
    },
    "rosace_des_tombants": {
        "ambient": ("Rosace des tombants vibre", "Cliff Rosette hums", own("creature/rosace/hum1", "creature/rosace/hum2", volume=0.35, att=12)),
        "close": ("Rosace se referme", "Cliff Rosette closes", mc(*rng("block/tuff/step", 1, 5), volume=0.5, pitch=0.8, att=12)),
        "hurt": ("Rosace touchée", "Cliff Rosette hurts", mc(*rng("block/amethyst/step", 1, 5), volume=0.7, pitch=0.6)),
        "death": ("Rosace s'éteint", "Cliff Rosette dies", own("creature/rosace/hum2", volume=0.7, pitch=0.6, att=12)),
    },
}

# species -> clip -> [(time in seconds, kind)] (looping clips: every cycle)
CLIPS = {
    "valcorne": {
        "appel-troupeau": [(0.1, "call")], "cherche-adulte": [(0.1, "young_call")], "alerte": [(0.15, "alert")],
        "se-met-a-l-abri": [(0.1, "young_call")], "broute": [(0.9, "eat"), (2.0, "eat")], "boit": [(0.8, "drink"), (1.9, "drink")],
        "avertit-du-sabot": [(0.55, "warn")], "coup-de-bois": [(0.79, "strike")], "repousse-de-cote": [(0.73, "strike")],
        "prend-fourrage": [(1.0, "eat")],
    },
    "lynx_du_val": {"feule": [(0.2, "growl")], "coup-de-patte": [(0.25, "swipe")], "bond": [(0.0, "pounce")]},
    "dragon_de_jade": {
        "avertissement": [(0.3, "warn")], "souffle-vert": [(1.0, "breath"), (1.9, "breath")], "colonnes-cristal": [(1.72, "slam")],
        "morsure": [(0.5, "bite")], "vol": [(0.4, "wings"), (1.6, "wings")], "decolle": [(0.9, "wings"), (1.6, "wings")],
        "atterrit": [(0.5, "wings"), (2.4, "step")], "virage-gauche": [(0.5, "wings")], "virage-droite": [(0.5, "wings")],
        "sommeil": [(0.4, "sleep"), (2.7, "sleep")], "se-couche": [(1.6, "step")],
    },
    "plieur_de_cime": {"atterrissage": [(0.2, "flap")]},
    "papillon_des_voutes": {"envol": [(0.15, "flutter")], "fuite": [(0.1, "flutter")], "butinage": [(0.6, "sip")]},
    "mousselet_des_corniches": {"pature": [(0.6, "chew"), (1.3, "chew")], "frottement": [(0.6, "rub"), (1.37, "rub")],
                                "reveil": [(0.3, "ambient")], "se_couche": [(0.8, "ambient")]},
    "oriflamme_du_val": {"dispersion": [(0.7, "dispersion")], "ascension": [(0.1, "rise")]},
    "deux_rames": { "fouille-rive": [(0.7, "dig"), (1.1, "dig")], "hors-eau": [(0.2, "flop")]},
    "poisson_de_jade": {"regroupement": [(0.2, "regroup")], "hors-eau": [(0.2, "flop")]},
    "sonde_roche": {"sondage": [(0.95, "knock"), (1.70, "knock")], "repli": [(0.1, "retreat")]},
    # v2.22.0 - the Mers de Regolithe
    "picore_lune": {"decollage": [(0.4, "wings")], "freinage": [(0.3, "wings")], "picore": [(0.39, "peck"), (0.88, "peck")], "alerte": [(0.1, "alarm")]},
    "sautefaille_du_croissant": {"alerte": [(0.1, "alert")], "broute": [(0.9, "eat"), (2.1, "eat")], "saut-faille": [(0.0, "leap")],
                                 "reception": [(0.05, "land")]},
    # v2.25.0 - the Legion (times in the clips as played, after the importer's retiming)
    # v2.33.0 - the royal guards (the blows' own sounds play when they land: the "sound" of their hits)
    "gardien_espadon": {"triple_taille": [(0.179, "sceau"), (1.404, "taille_1"), (1.791, "taille_2"), (2.656, "taille_3"), (3.464, "reprise")],
                        "fendant": [(0.226, "levee"), (0.764, "taille_3"), (0.978, "eclat")],
                        "taille": [(0.27, "taille_1"), (0.75, "reprise")], "dash": [(0.04, "sceau"), (0.2, "run_step"), (0.34, "run_step")]},
    "gardien_gantelets": {"direct": [(0.238, "air_gauche")], "crochet": [(0.323, "air_droit")], "uppercut": [(0.388, "montee"), (0.917, "reception")],
                          "expulsion": [(0.357, "charge_pied"), (0.685, "poussee"), (1.566, "reception")],
                          "fracas": [(0.286, "montee"), (0.998, "chute"), (1.322, "fracas")],
                          "bond": [(0.12, "montee"), (0.68, "chute"), (1.0, "fracas")]},
    "legionnaire_de_ligne": {"taille": [(0.52, "swing")], "coup_ecu": [(0.45, "bash")], "riposte": [(0.36, "swing")], "chute": [(1.42, "fall")]},
    "briseur_ecarlate": {"taille_courte": [(0.6, "swing")], "frappe_chargee": [(0.4, "roar"), (1.32, "heavy")],
                         "double_frappe": [(0.82, "swing"), (1.88, "swing")], "tourbillon_360": [(0.72, "swing"), (1.2, "swing"), (1.7, "swing")],
                         "chute": [(1.51, "fall")]},
    "cavalier_de_bronze": {"Charge": [(0.1, "charge"), (0.66, "gallop"), (1.0, "gallop"), (1.35, "gallop"), (1.7, "gallop")],
                           "Galop": [(0.0, "gallop")], "coup_de_lance": [(0.5, "thrust")], "estocades": [(0.34, "thrust"), (0.78, "thrust")]},
    "titan_de_korvath": {"frappe_du_sol": [(0.5, "ambient")], "marche": [(0.0, "step"), (0.5, "step")],
                         # v2.26.0 - its new blows
                         "double_frappe": [(0.3, "alert"), (0.95, "slam")], "coup_de_pied": [(0.55, "swing")], "coup_de_tete": [(0.2, "ambient"), (0.56, "impact")],
                         "souffle_feu": [(0.3, "inhale"), (0.75, "breath"), (1.35, "breath")]},
    "vigie_des_cretes": {"Signal": [(0.3, "spot"), (1.25, "bell"), (1.95, "alarm")]},
    "molosse_de_garde_de_korvath": {"morsure_centrale": [(0.6, "bite")], "morsure_droite": [(0.6, "bite")], "morsure_gauche": [(0.6, "bite")],
                                    "triple_morsure": [(0.58, "bite"), (1.15, "bite"), (1.74, "bite")], "bond_attaque": [(0.4, "leap"), (1.0, "bite")],
                                    "souffle_central": [(0.6, "breath")], "souffle_droit": [(0.6, "breath")], "souffle_gauche": [(0.6, "breath")],
                                    "triple_souffle": [(0.6, "breath"), (0.86, "breath"), (1.12, "breath")]},
    "tusker": {"tusker.charge": [(0.36, "grunt"), (0.77, "charge")], "tusker.grognement": [(0.3, "grunt")],
               "tusker.morsure": [(0.2, "grunt"), (0.44, "bite")], "tusker.coup_de_defenses": [(0.48, "impact")]},
    "graveur_des_sceaux": {"graveur.zone": [(0.5, "cast")], "graveur.rayon": [(0.6, "cast")], "graveur.melee": [(0.65, "punch"), (1.52, "punch")],
                           "graveur.renfort": [(0.5, "cast")]},
    "aiguilleur_de_sang": {"aiguilleur.salve": [(0.4, "cast")], "aiguilleur.teleportation": [(0.2, "cast")]},
    # v2.25.1 - the wildlife
    "fauchecendre": {"fauchecendre.coup_de_griffes": [(0.7, "claws")], "fauchecendre.bond_morsure": [(0.4, "alert"), (1.2, "bite")]},
    "tarantule_des_failles": {"tarantule.morsure": [(0.35, "bite")], "tarantule.bond_morsure": [(0.45, "leap"), (0.9, "bite")]},
    "prionosuchus_des_greves": {"prionosuchus.morsure": [(0.65, "bite")], "prionosuchus.entree_eau": [(0.3, "splash")], "prionosuchus.sortie_eau": [(0.2, "splash")]},
    "mosasaure_des_gouffres": {"mosasaure.montee_morsure": [(1.15, "bite")], "mosasaure.souffle_feu": [(1.0, "breath"), (2.4, "bubble")], "mosasaure.plongee": [(0.3, "bubble")]},
    "charognard_ecarlate": {"charognard.picore": [(0.63, "peck"), (1.29, "peck"), (1.92, "peck")], "charognard.decollage": [(0.3, "wings")], "charognard.atterrissage": [(0.4, "wings")]},
    "detritivore_volcanique": {"detritivore.fouille": [(0.5, "dig")], "detritivore.enfouissement": [(0.2, "dig")], "detritivore.emergence": [(0.2, "dig")]},
    "drake_de_vesh": {"vesh.braises": [(0.3, "growl")], "vesh.decollage": [(0.8, "wings"), (1.6, "wings")], "vesh.atterrissage": [(1.0, "wings")]},
    "lava_golem": {"lava_golem.sweep": [(0.6, "sweep")], "lava_golem.slam": [(1.0, "slam")], "lava_golem.breach": [(0.9, "breach"), (2.05, "breach")],
                   "lava_golem.emerge": [(0.6, "emerge")]},
    "gecko_des_lianes": {"gecko.bond": [(0.1, "step")], "gecko.prise": [(0.6, "grip")]},
    "loup_des_iles": {"riposte": [(0.3, "growl"), (0.76, "bite")], "bond": [(0.49, "leap")]},
    "fendecume": {"fendecume.avertissement": [(0.1, "warn")], "fendecume.morsure": [(0.25, "bite")], "fendecume.queue": [(0.55, "tail")],
                  "fendecume.plongee": [(0.4, "dive")]},
    "kraken_des_profondeurs": {"saisie": [(0.2, "ambient"), (1.11, "grab")]},
    "meduse_lanterne": {"relache-bulle": [(1.19, "bubble")]},
    "voilier_des_brisants": {"remontee": [(1.8, "surface")]},
    "retourne_galet": {"souleve-galet": [(0.9, "lift"), (2.2, "lift")], "repli": [(0.1, "retreat")]},
    "fusant_amethyste": {"chasse-surface": [(0.5, "hunt")], "hors-eau": [(0.2, "flop")]},
    "pelerin_du_croissant": {"souffle": [(0.8, "blow")], "plongeon": [(1.6, "dive")]},
    "rosace_des_tombants": {"repli": [(0.1, "close")], "reouverture": [(1.54, "ambient")]},
    "echassier_ilun": {
        "alerte": [(0.1, "alarm")], "decolle": [(0.5, "wings"), (1.0, "wings")], "vol-rase": [(0.3, "wings")],
        "virage": [(0.4, "wings")], "atterrit": [(0.3, "wings"), (1.4, "wade")], "picore": [(1.0, "peck")],
        "lisse-plumes": [(0.6, "preen"), (1.6, "preen")],
    },
}

# v2.21.0: rarer (Alexandre: sounds all the time for nothing)
INTERVAL = {"valcorne": 320, "lynx_du_val": 900, "dragon_de_jade": 600, "plieur_de_cime": 700, "oriflamme_du_val": 600,
            "sonde_roche": 900, "echassier_ilun": 600, "picore_lune": 500, "papillon_des_voutes": 500, "mousselet_des_corniches": 500,
            # v2.22.0
            "sautefaille_du_croissant": 420, "loup_des_iles": 1600, "fendecume": 700, "kraken_des_profondeurs": 500, "meduse_lanterne": 900,
            "voilier_des_brisants": 900, "retourne_galet": 700, "fusant_amethyste": 900, "pelerin_du_croissant": 900, "rosace_des_tombants": 900,
            # v2.25.0
            "legionnaire_de_ligne": 500, "briseur_ecarlate": 600, "cavalier_de_bronze": 500, "vigie_des_cretes": 900, "titan_de_korvath": 500,
            "molosse_de_garde_de_korvath": 400, "tusker": 450, "graveur_des_sceaux": 700, "aiguilleur_de_sang": 700,
            # v2.25.1
            "fauchecendre": 600, "tarantule_des_failles": 700, "prionosuchus_des_greves": 700, "mosasaure_des_gouffres": 500, "charognard_ecarlate": 500,
            "detritivore_volcanique": 900, "drake_de_vesh": 500, "lava_golem": 400, "roussette_des_fumerolles": 900, "gecko_des_lianes": 900}

INTERVAL_GUARDS = {"gardien_espadon": 400, "gardien_gantelets": 400}
# v2.35.0 - the ten deliveries' creatures
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "v235"))
import sons as _v235  # noqa: E402
KINDS.update(_v235.KINDS)
CLIPS.update(_v235.CLIPS)
INTERVAL_GUARDS.update(_v235.INTERVAL)
# v2.36.0
import importlib.util as _iu  # noqa: E402
_sp = _iu.spec_from_file_location("sons236", os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "v236", "sons.py")); _v236 = _iu.module_from_spec(_sp); _sp.loader.exec_module(_v236)
KINDS.update(_v236.KINDS)
CLIPS.update(_v236.CLIPS)
INTERVAL_GUARDS.update(_v236.INTERVAL)
_v235.PLAIN.update(_v236.PLAIN)
# v2.21.0: no more sounds of the Vale itself (Alexandre: only the animals); the jade bell and the echo beacon
AMBIENT = {
    "echo.clochette": ("La clochette de jade tinte", "Jade bell rings", own("item/clochette_jade", volume=1.0, att=32)),
    "echo.balise": ("Une balise d'écho répond", "An echo beacon answers", own("block/balise_echo", volume=1.0, att=32)),
    # v2.21.0: the herder's horn (a goat horn's call, lower: an antler horn)
    "item.cor_patre": ("Le cor du pâtre sonne", "Herder's horn sounds", mc("item/goat_horn/call2", "item/goat_horn/call5", volume=1.0, pitch=0.8, att=64)),
}


def event(sid, kind):
    return f"creature.{sid}.{kind}"


def sounds_for(sid):
    """The "sounds" block of a species file (None for a species without sounds)."""
    if sid not in KINDS:
        return None
    return {"events": {k: f"{MOD}:{event(sid, k)}" for k in KINDS[sid]},
            "clips": {c: [[t, k] for t, k in ev] for c, ev in CLIPS.get(sid, {}).items()},
            "interval": INTERVAL_GUARDS.get(sid, INTERVAL.get(sid, 240))}


def main():
    path = os.path.join(ROOT, "assets", MOD, "sounds.json")
    with open(path, encoding="utf-8") as f:
        sounds = json.load(f, object_pairs_hook=collections.OrderedDict)
    for k in [k for k in sounds if k.startswith("creature.") or k.startswith("ambient.vale") or k.startswith("echo.") or k.startswith("item.cor_patre")]:
        del sounds[k]
    events = []
    subs = {}
    for sid, kinds in KINDS.items():
        for kind, (fr, en, files) in kinds.items():
            name = event(sid, kind)
            sounds[name] = {"subtitle": f"subtitles.{MOD}.{name}", "sounds": files}
            events.append(name)
            subs[name] = (fr, en)
    for name, (fr, en, files) in AMBIENT.items():
        sounds[name] = {"subtitle": f"subtitles.{MOD}.{name}", "sounds": files}
        events.append(name)
        subs[name] = (fr, en)
    for name, entry in _v235.PLAIN.items():  # (Korvath: no subtitles)
        sounds[name] = entry
        events.append(name)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(sounds, f, ensure_ascii=False, indent=2)
        f.write("\n")
    with open(os.path.join(ROOT, "behemothmoon_creatures", "sound_events.json"), "w", encoding="utf-8") as f:
        json.dump(events, f, indent=1)
        f.write("\n")
    for lang, i in (("fr_fr", 0), ("fr_ca", 0), ("en_us", 1)):
        p = os.path.join(ROOT, "assets", MOD, "lang", lang + ".json")
        with open(p, encoding="utf-8") as f:
            d = json.load(f, object_pairs_hook=collections.OrderedDict)
        for name, pair in subs.items():
            d[f"subtitles.{MOD}.{name}"] = pair[i]
        with open(p, "w", encoding="utf-8") as f:
            json.dump(d, f, ensure_ascii=False, indent=2)
            f.write("\n")
    print(len(events), "sound events")


if __name__ == "__main__":
    main()
