"""v2.35.0 - species files (behemothmoon_creatures/*.json) of the ten deliveries' creatures: the seven Val soldiers in three
looks each, the selenite golem, the two elders, Ysmera; clip lengths read in the GLBs. Values from the deliveries' own
notes where they give them (times, reaches, cooldowns), the rest are bases to balance. Run from tools/v235."""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(HERE, "..", "glb"), os.path.join(HERE, "..", "sounds"), HERE]
import slim
RES = os.path.join(HERE, "..", "..", "src", "main", "resources"); GLB = os.path.join(RES, "assets", "behemothmoon", "creatures"); OUT = os.path.join(RES, "behemothmoon_creatures")
FX = json.load(open(os.path.join(HERE, "fx_soldats.json")))
IN = "/home/claude/in_v235/"


def clips(model):
    j, bn = slim.load(os.path.join(GLB, model + ".glb"))
    return {a["name"]: round(float(max(slim.acc(j, bn, s["input"]).max() for s in a["samplers"])), 4) for a in j.get("animations", [])}


def fx(d):
    return {k: [r + ([0, 0, 1] if len(r) == 4 else []) for r in v] for k, v in d.items()}


def node_track(model, clip, node, times, d=(0, 0, 1)):
    """Where a joint is at these times of a clip (model frame)."""
    pass
    import probe
    m = probe.M(os.path.join(GLB, model + ".glb")); i = m.names.index(node)
    return [[round(t, 3)] + (m.world(clip, t)[i][:3, 3]).round(3).tolist() + list(d) for t in times]


def write(sid, data):
    import creature_sounds as cs
    base = data.pop("_sounds", sid)
    s = cs.sounds_for(base)
    if s:
        data["sounds"] = s
    data.setdefault("clips", clips(data["model"]))
    with open(os.path.join(OUT, sid + ".json"), "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2); f.write("\n")


def soldier(name, looks, body, behavior, fxs=None, sheet=""):
    ids = []
    for k, look in enumerate(looks):
        model = name + ("_" + look if look else "")
        ids.append(f"garde_{name}_{look or 'azur'}")
        b = dict(behavior)
        write(ids[-1], {**body, "behavior": b, "sheet": sheet, "model": model, "fx": fx(fxs or {}), "_sounds": "garde_" + name})
    write("garde_" + name, {**body, "behavior": dict(behavior), "sheet": sheet, "model": name, "fx": fx(fxs or {}), "variants": [{"id": i, "weight": 1} for i in ids]})


def body(w, h, hp, atk, arm, tough=2, kb=0.3, speed=0.3, walk=1.26, run=None, run_speed=None, factor=1.0):
    d = {"width": w, "height": h, "health": hp, "speed": speed, "attack": atk, "armor": arm, "toughness": tough, "knockback_resistance": kb, "xp": [5, 5], "category": "creature",
         "idle": "repos", "walk": "marche", "walk_speed": walk, "speed_factor": factor}
    if run:
        d["run"], d["run_speed"] = run, run_speed
    return d


NOTE = "Garde d'Ilun (ChatGPT V3), v2.35.0"


def soldiers():
    g = {"guard": True, "detect": 22, "round": 10}
    # the arrow and the bolt, where the hand lets them go
    soldier("lancier", ["", "ivoire", "jade"], body(0.8, 2.25, 180, 16, 14, 4, 0.4),
            {**g, "attacks": [{"clip": "hast", "range": [0, 2.9], "weight": 1, "cooldown": 8, "hits": [{"t": 0.94, "dmg": 1.0, "reach": 3.0, "arc": 60, "knock": 0.5, "sound": "touche"},
                                                                                                    {"t": 2.07, "dmg": 1.15, "reach": 3.0, "arc": 60, "knock": 0.8, "sound": "touche"}]}],
             "trails": {"hast": {"windows": [[0.70, 1.15, "fer"], [1.82, 2.25, "fer"]]}}}, FX["lancier"], NOTE + ": 180 HP, two spear blows at 0.94 and 2.07 s")
    ripo = [{"t": 1.62, "dmg": 1.0, "reach": 2.5, "arc": 100, "sound": "touche"}, {"t": 2.32, "dmg": 1.2, "reach": 2.5, "arc": 100, "knock": 0.7, "sound": "touche"}]
    soldier("rempart", ["", "ivoire", "jade"], body(0.95, 2.4, 260, 14, 20, 8, 0.8),
            {**g, "block": {"clip": "parade", "window": [0.42, 0.9], "arc": 110, "chance": 0.45, "riposte": "double_riposte", "also": {"riposte": [[0.42, 0.9], [3.16, 3.69]]}},
             "attacks": [{"clip": "riposte", "range": [0, 2.5], "weight": 3, "cooldown": 10, "hits": ripo},
                         {"clip": "parade", "range": [0, 3.0], "weight": 1, "cooldown": 40, "guard": True},
                         {"clip": "double_riposte", "range": [0, 2.8], "weight": 0, "cooldown": 10, "hits": [{**h, "t": round(h["t"] - 0.9, 2)} for h in ripo]}],
             "trails": {"riposte": {"windows": [[1.18, 1.8, "fer"], [2.03, 2.55, "fer"]]}, "double_riposte": {"windows": [[0.28, 0.9, "fer"], [1.13, 1.65, "fer"]]}}},
            FX["rempart"], NOTE + ": 260 HP, armour 20, pavise in front, blows at 1.62 and 2.32 s")
    soldier("archer", ["", "ivoire", "jade"], body(0.75, 2.35, 130, 18, 10),
            {**g, "keep": [7.0, 17.0], "attacks": [{"clip": "archerie", "range": [5.0, 22.0], "weight": 1, "cooldown": 6,
                                                    "bolts": {"times": [2.58], "fx": "archerie@fleche", "kind": 0, "speed": 2.4, "gravity": 0.03, "dmg": 1.3, "reach": 34}}],
             "vanish": {"archerie": [["fleche", 2.58, 3.3]]}},
            {"archerie@fleche": node_track("archer", "archerie", "fleche", [2.45, 2.5, 2.55, 2.58])}, NOTE + ": arrow leaves at 2.58 s, from 5 blocks")
    soldier("soigneuse", ["", "ivoire", "turquoise"], body(0.75, 2.35, 130, 4, 8),
            {**g, "care": {"radius": 4.5, "one": 8, "one_share": 0.14, "circle": 6, "circle_share": 0.08, "circle_cooldown": 140, "rest": 20}}, FX["soigneuse"], NOTE + ": one ally at 1.9 s, garden circle at 1.8 s (7 s)")
    soldier("prismiste", ["", "ivoire", "jade"], body(0.75, 2.35, 130, 20, 8),
            {**g, "keep": [7.0, 15.0], "attacks": [
                {"clip": "eclats", "range": [5.0, 18.0], "weight": 4, "cooldown": 20, "bolts": {"times": [1.16, 1.425, 1.69], "fx": "eclats@main", "kind": 2, "speed": 1.5, "dmg": 0.55, "reach": 20, "look": "eclats"}},
                {"clip": "geode", "range": [5.0, 14.0], "weight": 1, "cooldown": 140, "lock": True, "geode": {"t": 1.03, "length": 15, "dmg": 0.9, "hold": 50, "look": "geode"}},
                {"clip": "prisme", "range": [5.0, 22.0], "weight": 3, "cooldown": 30, "beam": {"from": 1.45, "to": 2.5, "fx": "prisme@main", "length": 23, "every": 5, "dmg": 0.32, "look": "prisme"}}],
             "blink": {"clip": "transfert", "near": 5.0, "cooldown": 240, "at": 0.8, "distance": [8, 12], "look": "brume"}}, FX["prismiste"], NOTE + ": three shards, crystal fault, prism ray, step of mist")
    soldier("cavalier", ["", "ivoire", "jade"], body(1.4, 3.6, 260, 20, 14, 4, 0.7, 0.3, 0.844, "trot", 1.625, 1.9),
            {**g, "keep": [6.5, 16.0], "attacks": [{"clip": "salve", "range": [5.0, 21.0], "weight": 1, "cooldown": 30, "turn": -90,
                                                    "bolts": {"times": [2.52], "fx": "salve@carreau", "kind": 1, "speed": 3.0, "gravity": 0.02, "dmg": 1.5, "reach": 34}}],
             "vanish": {"salve": [["carreau", 2.52, 3.46]]}},
            {"salve@carreau": node_track("cavalier", "salve", "carreau", [2.4, 2.45, 2.5, 2.52], (-1, 0, 0))}, NOTE + ": bolt at 2.52 s, shot to his right from the saddle")
    soldier("eclaireuse", ["", "ivoire", "jade"], body(0.7, 1.95, 140, 15, 10, 2, 0.2, 0.32, 0.937, "course", 3.0625, 1.55),
            {**g, "detect": 28, "alarm": 26, "attacks": [
                {"clip": "duo", "range": [0, 2.5], "weight": 3, "cooldown": 8, "hits": [{"t": 0.6, "dmg": 0.7, "reach": 2.5, "arc": 110, "knock": 0.2, "sound": "touche"},
                                                                                        {"t": 1.15, "dmg": 0.7, "reach": 2.5, "arc": 110, "knock": 0.2, "sound": "touche"},
                                                                                        {"t": 1.7, "dmg": 1.0, "reach": 2.5, "arc": 110, "knock": 0.6, "sound": "touche"}]},
                {"clip": "assaut", "range": [2.5, 4.6], "weight": 6, "cooldown": 80, "headroom": 2, "lunge": {"from": 0.39, "to": 1.28, "distance": 3.6, "to_target": True, "stop": 1.3},
                 "hits": [{"t": 1.3, "dmg": 1.8, "reach": 2.6, "arc": 120, "knock": 0.7, "sound": "touche"}], "then": ["duo"]},
                {"clip": "bond", "range": [4.6, 8.0], "weight": 4, "cooldown": 80, "headroom": 2, "lunge": {"from": 0.18, "to": 0.82, "distance": 5.0, "to_target": True, "stop": 2.0}, "then": ["duo", "assaut"]}],
             "dodge": {"clip": "roulade", "near": 4.0, "cooldown": 65, "lock": True, "lunge": {"from": 0.05, "to": 1.1, "distance": 2.75, "aside": True}},
             "trails": {"duo": {"windows": [[0.4, 0.8, "fer"], [0.9, 1.32, "dague"], [1.42, 1.85, "fer"]]}, "assaut": {"windows": [[0.85, 1.45, "fer"], [0.85, 1.45, "dague"]]}}},
            FX["eclaireuse"], NOTE + ": sword and dagger, roll aside when struck, leaping cut")


def golem():
    write("golem_de_selenite", {
        "width": 1.65, "height": 3.41, "health": 1000, "speed": 0.28, "attack": 34, "armor": 30, "toughness": 16, "knockback_resistance": 1.0, "xp": [0, 0], "category": "creature",
        "idle": "repos", "walk": "marche", "walk_speed": 1.375, "run": "charge", "run_speed": 3.35, "death": "briser", "hurt": "choc",
        "behavior": {"guard": True, "golem": True, "absorb": 0.35, "mend": 0.01, "detect": 20, "leash": 32, "round": 12, "combat_idle": "repos",
                     "attacks": [{"clip": "revers", "range": [0, 3.2], "weight": 4, "cooldown": 11, "hits": [{"t": 0.75, "dmg": 1.0, "reach": 2.65, "arc": 100, "launch": [0.74, 0.3]}]},
                                 {"clip": "soulever", "range": [0, 2.7], "weight": 3, "cooldown": 34, "hits": [{"t": 0.75, "dmg": 1.27, "reach": 2.1, "arc": 75, "launch": [0.42, 0.89]}]},
                                 {"clip": "fracas", "range": [0, 3.6], "weight": 2, "crowd": 5, "cooldown": 95, "lock": True, "shake": {"t": 1.3, "radius": 10, "strength": 1.6, "ticks": 10},
                                  "hits": [{"t": 1.3, "dmg": 1.64, "reach": 3.5, "arc": 180, "launch": [0.91, 0.42]}]}],
                     "overlay": [{"model": "onde_de_selenite", "clips": {"eveil": [0, 9], "veille": [0, 9], "revers": [0, 9], "soulever": [0, 9], "fracas": [0, 9], "briser": [0, 9]}},
                                 {"model": "construction_du_golem", "clips": {"eveil": [0, 0.725]}}]},
        "sheet": "Golem de selenite (ChatGPT), v2.36.0: 1000 HP, armour 30, a third of every blow turned aside, mends itself out of a fight; back-hand, lift, ground crash; built of 4 selenite blocks and a carved pumpkin", "model": "golem_de_selenite"})


def elders():
    write("gardien_des_memoires", {
        "width": 0.7, "height": 2.15, "health": 200, "speed": 0.24, "attack": 0, "armor": 0, "xp": [0, 0], "category": "creature", "idle": "repos", "walk": "marche", "walk_speed": 0.495, "speed_factor": 1.7,
        "behavior": {"elder": "memoires", "overlay": [{"model": "trois_lunes", "at": [0, 0, 0.8125], "clips": {"invoquer": [0, 9], "expliquer": [0, 9], "dissiper": [0, 9]}}]}, "sheet": "Gardien des memoires (ChatGPT), v2.35.0: reads, welcomes, tells; cannot be hurt nor traded with", "model": "gardien_des_memoires"})
    write("grand_gardien", {
        "width": 0.8, "height": 2.45, "health": 400, "speed": 0.24, "attack": 0, "armor": 0, "xp": [0, 0], "category": "creature", "idle": "repos", "walk": "marche", "walk_speed": 0.4867, "run": "ronde", "run_speed": 0.376, "speed_factor": 1.8,
        "behavior": {"elder": "ilun", "overlay": [{"model": "table_du_val", "at": [0, 0, 1.131], "clips": {"projection": [0, 9]}}, {"model": "voile_protecteur", "clips": {"voile": [0, 9]}},
                                                    {"model": "chemin_ilun", "clips": {"chemin": [0, 9]}}]}, "sheet": "Grand Gardien (ChatGPT V2), v2.35.0: dialogues and daily round only", "model": "grand_gardien"})


def ysmera():
    b = {"width": 0.9, "height": 3.7, "health": 2000, "speed": 0.25, "attack": 26, "armor": 16, "toughness": 8, "knockback_resistance": 1.0, "xp": [1500, 1800], "category": "monster", "fire_immune": True,
         "idle": "ysmera.veille", "walk": "ysmera.marche", "walk_speed": 1.36, "death": "ysmera.envol", "behavior": {"legion": True, "detect": 40, "attacks": [], "dissolve": 0.5}, "sheet": "Ysmera (ChatGPT V6), v2.37.0: 2000 HP; ray, celestial fire, chains, wraiths; phases at 60 and 40 %"}
    c = clips("ysmera")
    c.pop("ysmera.enchainement", None)
    T = [i / 20 for i in range(0, 113)]
    f = {"ysmera.rayon@mainD": node_track("ysmera", "ysmera.rayon", "mainD", T), "ysmera.rayon@mainG": node_track("ysmera", "ysmera.rayon", "mainG", T),
         "ysmera.chaines@mainD": node_track("ysmera", "ysmera.chaines", "mainD", [i / 20 for i in range(73)]), "ysmera.chaines@mainG": node_track("ysmera", "ysmera.chaines", "mainG", [i / 20 for i in range(73)])}
    for q in ("feu_celeste", "ascension", "eclipse", "spectres"):
        n = int(c["ysmera." + q] * 10)
        f[f"ysmera.{q}@torse"] = node_track("ysmera", "ysmera." + q, "torse", [i / 10 for i in range(n + 1)])
    for k, sid in enumerate(("ysmera", "ysmera_ii", "ysmera_iii")):
        write(sid, {**b, "model": sid, "clips": c, "fx": f, "_sounds": "ysmera"})


if __name__ == "__main__":
    {"soldats": soldiers, "golem": golem, "anciens": elders, "ysmera": ysmera}.get(sys.argv[1] if len(sys.argv) > 1 else "", lambda: [f() for f in (soldiers, golem, elders, ysmera)])()
    print("species written")
