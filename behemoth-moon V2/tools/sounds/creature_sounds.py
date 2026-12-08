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


# species -> kind -> (subtitle FR, subtitle EN, files)
KINDS = {
    "valcorne": {
        "ambient": ("Valcorne grogne", "Valcorne grunts", own(*rng("creature/valcorne/grunt", 1, 3), volume=0.8)),
        "young_ambient": ("Petit Valcorne grogne", "Valcorne calf grunts", own(*rng("creature/valcorne/young_grunt", 1, 2), volume=0.7)),
        "call": ("Valcorne brame", "Valcorne bugles", own("creature/valcorne/call1", "creature/valcorne/call2", volume=1.0, att=64)),
        "young_call": ("Petit Valcorne appelle", "Valcorne calf calls", own("creature/valcorne/young_call1", "creature/valcorne/young_call2", att=40)),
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
        "ambient": ("Plieur gazouille", "Treetop Folder trills", own(*rng("creature/plieur/trill", 1, 3), volume=0.6)),
        "glide": ("Plieur plane", "Treetop Folder glides", mc(*rng("mob/phantom/swoop", 1, 4), volume=0.3, pitch=1.8)),
        "flap": ("Plieur se pose", "Treetop Folder lands", mc(*rng("mob/parrot/fly", 1, 8), volume=0.5, pitch=1.2)),
        "hurt": ("Plieur blessé", "Treetop Folder hurts", mc(*rng("mob/bat/hurt", 1, 4), volume=0.7, pitch=1.1)),
        "death": ("Plieur meurt", "Treetop Folder dies", mc("mob/bat/death", volume=0.7, pitch=1.2)),
    },
    "oriflamme_du_val": {
        "ambient": ("Oriflamme bourdonne", "Oriflamme hums", own("creature/oriflamme/hum1", "creature/oriflamme/hum2", volume=0.55)),
        "dispersion": ("Oriflamme sème", "Oriflamme sows", own("creature/oriflamme/dispersion", volume=0.7)),
        "rise": ("Oriflamme s'élève", "Oriflamme rises", mc(*rng("mob/phantom/swoop", 1, 4), volume=0.3, pitch=2.0)),
        "hurt": ("Oriflamme touchée", "Oriflamme hurts", mc(*rng("block/amethyst/step", 1, 5), volume=0.8, pitch=1.4)),
        "death": ("Oriflamme se déchire", "Oriflamme tears", mc(*rng("block/amethyst/break", 1, 4), volume=0.8, pitch=1.4)),
    },
    "deux_rames": {
        "swim": ("Deux-Rames nage", "Two-Oars swims", mc(*rng("entity/fish/swim", 1, 7), volume=0.35, pitch=0.9)),
        "flop": ("Deux-Rames se débat", "Two-Oars flops", mc(*rng("entity/fish/flop", 1, 4), volume=0.8, pitch=0.95)),
        "dig": ("Deux-Rames fouille", "Two-Oars digs", mc(*rng("step/sand", 1, 5), volume=0.5, pitch=1.2)),
        "hurt": ("Deux-Rames blessé", "Two-Oars hurts", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=1.0)),
        "death": ("Deux-Rames meurt", "Two-Oars dies", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=0.85)),
    },
    "poisson_de_jade": {
        "swim": ("Poisson de jade nage", "Jade Fish swims", mc(*rng("entity/fish/swim", 1, 7), volume=0.3, pitch=1.2)),
        "flop": ("Poisson de jade se débat", "Jade Fish flops", mc(*rng("entity/fish/flop", 1, 4), volume=0.8, pitch=1.15)),
        "regroup": ("Le banc se regroupe", "The school regroups", mc(*rng("entity/fish/swim", 4, 7), volume=0.35, pitch=1.35)),
        "hurt": ("Poisson de jade blessé", "Jade Fish hurts", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=1.15)),
        "death": ("Poisson de jade meurt", "Jade Fish dies", mc(*rng("entity/fish/hurt", 1, 4), volume=0.8, pitch=1.0)),
    },
    "sonde_roche": {
        "ambient": ("Sonde-roche cliquette", "Rock Sounder clicks", own("creature/sonde/clicks1", "creature/sonde/clicks2", volume=0.5)),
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
    "picore_lune": {
        "ambient": ("Picore-lune pépie", "Moon Pecker chirps", mc(*rng("mob/parrot/idle", 1, 5), volume=0.6, pitch=1.3)),
        "hurt": ("Picore-lune blessé", "Moon Pecker hurts", mc("mob/parrot/hurt1", "mob/parrot/hurt2", volume=0.7, pitch=1.3)),
        "death": ("Picore-lune meurt", "Moon Pecker dies", mc(*rng("mob/parrot/death", 1, 4), volume=0.7, pitch=1.3)),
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
    "plieur_de_cime": {"planer": [(0.05, "glide")], "atterrissage": [(0.2, "flap")]},
    "oriflamme_du_val": {"dispersion": [(0.7, "dispersion")], "ascension": [(0.1, "rise")]},
    "deux_rames": {"nage": [(0.3, "swim")], "fouille-rive": [(0.7, "dig"), (1.1, "dig")], "hors-eau": [(0.2, "flop")]},
    "poisson_de_jade": {"nage-banc": [(0.3, "swim")], "regroupement": [(0.2, "regroup")], "hors-eau": [(0.2, "flop")]},
    "sonde_roche": {"sondage": [(0.95, "knock"), (1.70, "knock")], "repli": [(0.1, "retreat")]},
    "echassier_ilun": {
        "alerte": [(0.1, "alarm")], "decolle": [(0.5, "wings"), (1.0, "wings")], "vol-rase": [(0.3, "wings")],
        "virage": [(0.4, "wings")], "atterrit": [(0.3, "wings"), (1.4, "wade")], "picore": [(1.0, "peck")],
        "lisse-plumes": [(0.6, "preen"), (1.6, "preen")],
    },
}

INTERVAL = {"valcorne": 200, "lynx_du_val": 700, "dragon_de_jade": 500, "plieur_de_cime": 260, "oriflamme_du_val": 220,
            "sonde_roche": 320, "echassier_ilun": 420, "picore_lune": 240}

# the Vale: random additions near the player (wind chimes, breeze, a distant bugle)
AMBIENT = {
    "echo.clochette": ("La clochette de jade tinte", "Jade bell rings", own("item/clochette_jade", volume=1.0, att=32)),
    "echo.balise": ("Une balise d'écho répond", "An echo beacon answers", own("block/balise_echo", volume=1.0, att=32)),
    "ambient.vale.additions": ("Le vent dans le Val", "Wind in the Vale",
                               own("ambient/vale/chimes1", "ambient/vale/chimes2", "ambient/vale/chimes3", volume=0.35)
                               + own("ambient/vale/breeze1", "ambient/vale/breeze2", volume=0.5)
                               + own("creature/valcorne/call1", "creature/valcorne/call2", volume=0.12, pitch=0.9)),
}


def event(sid, kind):
    return f"creature.{sid}.{kind}"


def sounds_for(sid):
    """The "sounds" block of a species file (None for a species without sounds)."""
    if sid not in KINDS:
        return None
    return {"events": {k: f"{MOD}:{event(sid, k)}" for k in KINDS[sid]},
            "clips": {c: [[t, k] for t, k in ev] for c, ev in CLIPS.get(sid, {}).items()},
            "interval": INTERVAL.get(sid, 240)}


def main():
    path = os.path.join(ROOT, "assets", MOD, "sounds.json")
    with open(path, encoding="utf-8") as f:
        sounds = json.load(f, object_pairs_hook=collections.OrderedDict)
    for k in [k for k in sounds if k.startswith("creature.") or k.startswith("ambient.vale") or k.startswith("echo.")]:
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
