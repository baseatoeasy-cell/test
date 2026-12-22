"""v2.35.0 - the sounds of the ten deliveries' creatures, in creature_sounds.py's tables (KINDS, CLIPS), and Korvath's own
fragment (no subtitles, as his notes ask). Files: sounds/ilun, golem_de_selenite, anciens, ysmera, korvath, miroir_aelthir."""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__)); MOD = "behemothmoon"


def own(*names, volume=1.0, pitch=1.0, att=None):
    return [{"name": f"{MOD}:{n}", "volume": volume, "pitch": pitch, **({"attenuation_distance": att} if att else {})} for n in names]


def ev(name, volume=1.0, pitch=1.0):
    return [{"name": f"minecraft:{name}", "type": "event", "volume": volume, "pitch": pitch}]


# the film's gains sit under music: brought up for the game
G = 1.55
def il(n, v): return own("ilun/" + n, volume=round(min(1.0, v * G), 2))


def soldier(fr, en, pitch, kinds, steps=True):
    d = {"hurt": (f"{fr} : blessure", f"{en} hurts", ev("entity.player.hurt", 0.8, pitch)), "death": (f"{fr} : mort", f"{en} dies", ev("entity.player.death", 0.9, pitch)),
         "ambient": (f"{fr} : équipement", f"{en}'s gear", ev("item.armor.equip_chain", 0.3, 0.95))}
    if steps:
        d["step"] = (f"{fr} : pas", f"{en}'s steps", own(*[f"ilun/sol_{i}" for i in range(4)], volume=0.34))
    d.update(kinds)
    return d


KINDS = {
    "garde_lancier": soldier("Lancier", "Lancer", 0.9, {"mouvement": ("La lance part", "Spear thrusts", il("mouvement", 0.6)), "cran": ("La lance se cale", "Spear braced", il("cran", 0.3)),
                                                       "touche": ("Coup de lance", "Spear strikes", il("impact", 0.66))}),
    "garde_rempart": soldier("Rempart", "Rampart", 0.8, {"battement": ("Le pavois se lève", "Pavise raised", il("battement", 0.35)), "garde": ("Le pavois arrête un coup", "Pavise stops a blow", il("garde", 0.67)),
                                                       "epee": ("L'épée fend l'air", "Sword cuts the air", il("epee", 0.56)), "touche": ("Coup d'épée", "Sword strikes", il("impact", 0.6))}),
    "garde_archer": soldier("Archer", "Archer", 1.0, {"etui": ("Flèche tirée du carquois", "Arrow drawn from the quiver", il("etui", 0.35)), "cran": ("Flèche encochée", "Arrow nocked", il("cran", 0.25)),
                                                    "tension": ("L'arc se tend", "Bow drawn", il("tension", 0.3)), "tir": ("L'archer tire", "Archer shoots", il("tir", 0.6)), "touche": ("Flèche touche", "Arrow hits", il("impact", 0.4))}),
    "garde_soigneuse": soldier("Soigneuse", "Healer", 1.15, {"appel": ("La soigneuse appelle la lumière", "Healer calls the light", il("appel", 0.3)), "soin": ("Soin du Jardin", "Garden care", il("soin", 0.45)),
                                                           "aura": ("Cercle du Jardin", "Garden circle", il("aura", 0.5)), "tome": ("La lumière prend", "The light takes", il("tome", 0.28))}),
    "garde_prismiste": soldier("Mage des Prismes", "Prism Mage", 1.0, {"pages": ("Un livre s'ouvre", "A book opens", il("pages", 0.3)), "tome": ("Le livre répond", "The book answers", il("tome", 0.32)),
                                                                     "tir": ("Éclat de sélénite", "Selenite shard", il("eclat", 0.5)), "touche": ("Un éclat se brise", "A shard breaks", il("verre", 0.45)),
                                                                     "verre": ("Le cristal tinte", "Crystal rings", il("verre", 0.25)), "elan": ("Les runes s'élèvent", "Runes rise", il("elan", 0.3)),
                                                                     "geode": ("Faille de cristal", "Crystal fault", il("geode", 0.69)), "beam": ("Rayon prismatique", "Prism ray", il("rayon", 0.64)),
                                                                     "brume": ("Pas de brume", "Step of mist", il("brume", 0.64))}),
    "garde_cavalier": soldier("Cavalier", "Rider", 0.9, {"pas": ("Le Valcorne marche", "Valcorne walks", own("ilun/sol_0", "ilun/sol_1", "ilun/sol_2", "ilun/sol_3", volume=0.45)),
                                                       "etui": ("Carreau tiré de la selle", "Bolt drawn from the saddle", il("etui", 0.43)), "cran": ("L'arbalète est armée", "Crossbow set", il("cran", 0.44)),
                                                       "tension": ("L'arbalète se tend", "Crossbow drawn", il("tension", 0.3)), "tir": ("Le cavalier tire", "Rider shoots", il("trait", 0.64)), "touche": ("Carreau touche", "Bolt hits", il("impact", 0.45))}, steps=False),
    "garde_eclaireuse": soldier("Éclaireuse", "Scout", 1.2, {"tissu": ("L'éclaireuse bouge", "Scout moves", il("tissu", 0.25)), "epee": ("L'épée fend l'air", "Sword cuts the air", il("epee", 0.55)),
                                                           "dague": ("La dague fend l'air", "Dagger cuts the air", il("dague", 0.54)), "elan": ("L'éclaireuse s'élance", "Scout springs", il("elan", 0.46)),
                                                           "mouvement": ("Tour en l'air", "Spin in the air", il("mouvement", 0.33)), "atterri": ("L'éclaireuse atterrit", "Scout lands", il("atterri", 0.5)),
                                                           "roule": ("Roulade", "Roll", il("roule", 0.38)), "touche": ("Coup de lame", "Blade strikes", il("impact", 0.5))}),
    "golem_de_selenite": {
        "step": ("Pas du golem de sélénite", "Selenite golem's steps", own(*[f"golem_de_selenite/pas_{i}" for i in (1, 2, 3)], volume=0.9)),
        "eveil": ("Un golem de sélénite s'éveille", "A selenite golem wakes", own("golem_de_selenite/eveil")), "veille": ("Le golem prend sa garde", "Golem on watch", own("golem_de_selenite/veille", volume=0.8)),
        "fleur": ("Le golem tend une fleur", "Golem holds out a flower", own("golem_de_selenite/fleur", volume=0.8)), "revers": ("Revers du golem", "Golem's back-hand", own("golem_de_selenite/revers")),
        "soulever": ("Le golem soulève", "Golem lifts", own("golem_de_selenite/soulever")), "fracas": ("Fracas du golem", "Golem's crash", own("golem_de_selenite/fracas")),
        "hurt": ("Golem de sélénite touché", "Selenite golem hit", own("golem_de_selenite/choc", volume=0.9)), "death": ("Golem de sélénite se brise", "Selenite golem breaks", own("golem_de_selenite/briser")),
        "reparer": ("Golem de sélénite réparé", "Selenite golem mended", own("golem_de_selenite/reparer"))},
    "gardien_des_memoires": {
        "accueillir": ("Le Gardien des mémoires salue", "The Memory Keeper greets", own("anciens/accueillir", volume=0.8)), "tourner": ("Une page tourne", "A page turns", own("anciens/tourner", volume=0.8)),
        "invoquer": ("Trois lunes se lèvent", "Three moons rise", own("anciens/invoquer", volume=0.8)), "dissiper": ("La vision s'éteint", "The vision fades", own("anciens/dissiper", volume=0.8)),
        "revenir": ("Les pages reviennent", "The pages turn back", own("anciens/revenir", volume=0.8)),
        "step": ("Pas de l'ancien", "The elder's steps", own("ilun/sol_0", "ilun/sol_2", volume=0.25))},
    "grand_gardien": {
        "step": ("Pas du Grand Gardien", "The Great Guardian's steps", own("anciens/pas", volume=0.5)), "tissu": ("Sa robe bruisse", "His robe rustles", own("anciens/tissu", volume=0.5)),
        "etoile": ("Un éclat d'Ilun", "A gleam of Ilun", own("anciens/etoile", volume=0.45)), "route": ("Une lumière trace la route", "A light draws the way", own("anciens/route", volume=0.9)),
        "lotus": ("Un lotus s'ouvre", "A lotus opens", own("anciens/lotus", volume=0.85)), "pluie": ("Bruit de pluie", "Sound of rain", own("anciens/pluie", volume=0.4)),
        "abri": ("Un voile de lumière", "A veil of light", own("anciens/abri", volume=0.8)), "releve": ("Une lanterne se rallume", "A lantern is relit", own("anciens/releve", volume=0.85))},
    "ysmera": {
        **{k: (fr, en, own("ysmera/" + k, volume=v, att=48)) for k, (fr, en, v) in {
            "rayon": ("Rayon solaire d'Ysmera", "Ysmera's sun ray", 1.0), "appel": ("Feu céleste", "Celestial fire", 1.0), "chaines": ("Chaînes écarlates", "Scarlet chains", 1.0),
            "ascension": ("Ascension écarlate", "Scarlet ascension", 1.0), "eclipse": ("Éclipse souveraine", "Sovereign eclipse", 1.0), "spectres_3": ("Les failles s'ouvrent", "The rifts open", 1.0),
            "spectres_4": ("Les failles s'ouvrent", "The rifts open", 1.0), "spectres_5": ("Les failles s'ouvrent", "The rifts open", 1.0), "garde": ("Ysmera accepte le défi", "Ysmera takes the challenge", 1.0),
            "bouclier": ("Le dôme refuse le coup", "The dome refuses the blow", 0.8), "chute_9": ("Dernière salve", "Last volley", 1.0), "expiration": ("Les chaînes cèdent", "The chains let go", 0.9),
            "rupture": ("Une chaîne se rompt", "A chain breaks", 1.0), "tintement": ("La chaîne résiste", "The chain holds", 0.8), "lame": ("Lame du gouffre", "Abyss blade", 0.8), "souffle": ("Un spectre passe", "A wraith goes by", 0.6)}.items()},
        "chute": ("Le feu tombe", "Fire falls", own("ysmera/chute_1", "ysmera/chute_2", "ysmera/chute_3", volume=1.0, att=48)),
        "hurt": ("Ysmera touchée", "Ysmera is hit", ev("entity.player.hurt", 0.8, 1.25)), "death": ("Ysmera tombe", "Ysmera falls", own("ysmera/expiration", att=48))},
}
CLIPS = {
    "garde_lancier": {"hast": [(0.61, "cran"), (0.742, "mouvement"), (1.85, "mouvement")]},
    "garde_rempart": {"riposte": [(0.18, "battement"), (1.22, "epee"), (2.07, "epee")], "parade": [(0.18, "battement")], "double_riposte": [(0.32, "epee"), (1.17, "epee")]},
    "garde_archer": {"archerie": [(0.58, "etui"), (1.37, "cran"), (1.68, "tension")]},
    "garde_soigneuse": {"soin": [(0.28, "appel"), (1.11, "soin"), (1.89, "tome")], "aura": [(0.28, "appel"), (1.11, "aura"), (1.89, "tome")]},
    "garde_prismiste": {"eclats": [(0.08, "pages"), (0.21, "tome")], "geode": [(0.08, "pages"), (0.21, "tome"), (0.85, "elan"), (1.028, "geode"), (1.78, "verre")],
                        "prisme": [(0.08, "pages"), (0.21, "tome"), (0.67, "elan"), (1.61, "verre"), (2.31, "verre")], "transfert": [(0.46, "brume"), (0.94, "tome")]},
    "garde_cavalier": {"salve": [(0.14, "tension"), (0.62, "etui"), (1.37, "cran")], "marche": [(0.0, "pas"), (0.36, "pas"), (0.72, "pas"), (1.08, "pas")], "trot": [(0.0, "pas"), (0.48, "pas")]},
    "garde_eclaireuse": {"bond": [(0.12, "elan"), (0.82, "atterri")], "roulade": [(0.15, "elan"), (0.395, "roule")], "assaut": [(0.06, "tissu"), (0.342, "elan"), (0.63, "mouvement"), (1.132, "epee"), (1.184, "dague"), (1.279, "atterri")],
                         "duo": [(0.15, "tissu"), (0.435, "epee"), (0.943, "dague"), (1.46, "epee")]},
    "golem_de_selenite": {**{c: [(0.0, c)] for c in ("eveil", "veille", "fleur", "revers", "soulever", "fracas")}, "marche": [(0.0, "step"), (0.8, "step")], "charge": [(0.0, "step"), (0.5, "step")]},
    "gardien_des_memoires": {c: [(0.0, c)] for c in ("accueillir", "tourner", "invoquer", "dissiper", "revenir")},
    "grand_gardien": {"salut": [(0.32, "tissu"), (1.815, "etoile")], "dialogue": [(0.235, "tissu")], "marche": [(0.064, "step"), (0.958, "step")], "projection": [(0.605, "route")], "floraison": [(1.31, "lotus")],
                      "voile": [(0.0, "pluie"), (0.81, "abri")], "ronde": [(0.024, "step"), (1.035, "step")], "chemin": [(1.006, "route")], "rallumer": [(1.589, "releve")], "asseoir": [(0.747, "tissu")], "lever": [(0.317, "tissu")]},
    "ysmera": {"ysmera.rayon": [(0.0, "rayon")], "ysmera.feu_celeste": [(0.0, "appel")], "ysmera.chaines": [(0.0, "chaines")], "ysmera.ascension": [(0.0, "ascension")], "ysmera.eclipse": [(0.0, "eclipse")]},
}
INTERVAL = {k: 500 for k in KINDS}
# events without a subtitle, exactly as delivered
PLAIN = json.load(open(os.path.join(HERE, "sons_korvath.json"), encoding="utf-8"))
