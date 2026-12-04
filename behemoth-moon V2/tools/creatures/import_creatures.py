"""
v2.17.0 - brings the bestiary's GLB files into the mod, untouched, and writes what both sides need to know of each
creature (clips and durations read from the GLB itself, size, test statistics, locomotion clips):

    assets/behemothmoon/creatures/<id>.glb
    behemothmoon_creatures/<id>.json

    python3 tools/creatures/import_creatures.py <delivery folder>

The statistics are the sheets' test bases (or a neutral value when the sheet gives none): to be tuned in game.
"""
import json
import os
import shutil
import struct
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
DELIVERY = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "..", "delivery")

# id: source GLB (in the delivery), size of the hitbox, test statistics, locomotion clips and their ground speeds
SPECIES = {
    "picore_lune": dict(
        glb="Mers-de-Regolithe/Picore-lune-v02/Picore-lune-v02.glb",
        width=0.45, height=0.45, health=4, speed=0.2, category="creature",
        idle="perche", walk="marche-sol", walk_speed=0.25,
        sheet="Picore-lune v0.2 (Mers de Regolithe): GLB already at the 0.40 scale, not doubled"),
    "lynx_du_val": dict(
        glb="Val-selenien/Lynx-du-Val-v04/Lynx-du-Val-v04.glb",
        width=0.8, height=1.3, health=24, speed=0.28, attack=5, category="creature",
        idle="veille", walk="marche", walk_speed=0.88 / 1.30, run="fuite", run_speed=1.93 / 0.70,
        sheet="Lynx du Val v0.4: walk 0.88 block / 1.30 s, gallop 1.93 block / 0.70 s"),
    "dragon_de_jade": dict(
        glb="01-Val-selenien/dragon-de-jade/Behemoon-Val-Selenien-Claude-v01/mobs/dragon-de-jade/dragon-de-jade.glb",
        width=2.6, height=2.4, health=80, speed=0.22, attack=8, category="creature",
        idle="repos", walk="marche", walk_speed=1.32 / 2.50, death="defaite", hurt="touche",
        sheet="Dragon de jade v0.4: 80 HP, trunk box 2.6 x 2.4, walk 1.32 block / 2.50 s"),
    # ---- Val selenien (lot 2a): the sheets' first trials; locomotion speeds = advance per cycle / cycle duration
    "plieur_de_cime": dict(
        glb="01-Val-selenien/plieur-de-cime/Behemoon-Val-Selenien-Claude-v01/mobs/plieur-de-cime/plieur-de-cime.glb",
        width=0.65, height=0.65, health=6, speed=0.2, category="creature",
        idle="perche", walk="marche-branche", walk_speed=0.38 / 1.21,
        sheet="Plieur de cime v0.1: 6 HP, hitbox 0.65 x 0.65, branch walk 0.38 block / 1.21 s"),
    "oriflamme_du_val": dict(
        glb="01-Val-selenien/oriflamme-du-val/Behemoon-Val-Selenien-Claude-v01/mobs/oriflamme-du-val/oriflamme-du-val.glb",
        width=0.7, height=0.9, health=4, speed=0.15, category="creature",
        idle="flotte", walk="derive", walk_speed=0.5,
        sheet="Oriflamme du Val v0.1: 4 HP, hitbox 0.7 x 0.9 (pouch), groups 2-4, 6-15 blocks above the ground"),
    "deux_rames": dict(
        glb="01-Val-selenien/deux-rames/Behemoon-Val-Selenien-Claude-v01/mobs/deux-rames/deux-rames.glb",
        width=0.6, height=0.35, health=4, speed=0.6, category="fish", aquatic=True,
        idle="stationnaire", walk="nage", walk_speed=1.0,
        sheet="Deux-Rames v0.1: 4 HP, hitbox 0.60 x 0.35, schools of 3-6, 1-3 blocks deep"),
    "sonde_roche": dict(
        glb="01-Val-selenien/sonde-roche/Behemoon-Val-Selenien-Claude-v01/mobs/sonde-roche/sonde-roche.glb",
        width=0.9, height=0.75, health=8, speed=0.2, category="creature",
        idle="veille", walk="marche", walk_speed=0.64 / 1.71,
        sheet="Sonde-roche v0.1: 8 HP, hitbox 0.9 x 0.75, walk 0.64 block / 1.71 s"),
    "echassier_ilun": dict(
        glb="01-Val-selenien/echassier-ilun/Behemoon-Val-Selenien-Claude-v01/mobs/echassier-ilun/echassier-ilun.glb",
        width=0.8, height=2.0, health=10, speed=0.2, category="creature",
        idle="veille", walk="marche-gue", walk_speed=0.62 / 1.25,
        sheet="Echassier d'Ilun v0.1: no HP in the sheet (10 = test), hitbox 0.8 x 2.0 (test), wading walk 0.62 block / 1.25 s"),
    "poisson_de_jade": dict(
        glb="01-Val-selenien/poisson-de-jade/Behemoon-Val-Selenien-Claude-v01/mobs/poisson-de-jade/poisson-de-jade.glb",
        width=0.5, height=0.4, health=3, speed=0.7, category="fish", aquatic=True,
        idle="stationnaire", walk="nage-banc", walk_speed=1.2,
        sheet="Poisson de jade v0.1: no HP in the sheet (3 = test), schools of 6-10 in open river water"),
    "valcorne": dict(
        variants=[{"id": "valcorne_male", "weight": 2}, {"id": "valcorne_femelle", "weight": 2}, {"id": "valcorne_petit", "weight": 1}],
        sheet="Valcorne v0.2: one entity, male / female / young synchronised"),
    "valcorne_male": dict(
        glb="Val-selenien/Valcorne-v02/male/Valcorne-male.glb", variant_of="valcorne",
        width=1.5, height=2.5, health=30, speed=0.22, attack=6, category="creature",
        idle="repos", walk="marche", walk_speed=0.9, run="trot", run_speed=2.2,
        sheet="Valcorne male: 2.3 blocks at the withers, 4 with the antlers (HP and speeds: test values)"),
    "valcorne_femelle": dict(
        glb="Val-selenien/Valcorne-v02/femelle/Valcorne-femelle.glb", variant_of="valcorne",
        width=1.3, height=2.2, health=26, speed=0.22, attack=5, category="creature",
        idle="repos", walk="marche", walk_speed=0.9, run="trot", run_speed=2.2,
        sheet="Valcorne female: 2.1 blocks at the withers"),
    "valcorne_petit": dict(
        glb="Val-selenien/Valcorne-v02/petit/Valcorne-petit.glb", variant_of="valcorne",
        width=0.7, height=1.2, health=12, speed=0.24, category="creature",
        idle="repos", walk="marche", walk_speed=0.7, run="trot", run_speed=1.8,
        sheet="Valcorne young: 1.1 block at the withers"),
}


def clips(path):
    b = open(path, "rb").read()
    n = struct.unpack("<I", b[12:16])[0]
    j = json.loads(b[20:20 + n])
    out = {}
    for a in j.get("animations", []):
        d = 0.0
        for s in a["samplers"]:
            acc = j["accessors"][s["input"]]
            d = max(d, acc.get("max", [0.0])[0])
        out[a.get("name", "")] = round(d, 4)
    return out


def main():
    os.makedirs(os.path.join(RES, "assets", "behemothmoon", "creatures"), exist_ok=True)
    os.makedirs(os.path.join(RES, "behemothmoon_creatures"), exist_ok=True)
    for sid, spec in SPECIES.items():
        if "glb" not in spec:
            # an entity made of variants: its own file only lists them (and takes the first one's size for the type)
            first = SPECIES[spec["variants"][0]["id"]]
            data = dict(spec, width=first["width"], height=first["height"], health=first["health"], speed=first["speed"],
                        category=first["category"], model=spec["variants"][0]["id"])
            with open(os.path.join(RES, "behemothmoon_creatures", sid + ".json"), "w", encoding="utf-8") as f:
                json.dump(data, f, ensure_ascii=False, indent=2)
            print(sid, "variants", [v["id"] for v in spec["variants"]])
            continue
        src = os.path.join(DELIVERY, spec["glb"])
        dst = os.path.join(RES, "assets", "behemothmoon", "creatures", sid + ".glb")
        if os.path.exists(src):
            shutil.copyfile(src, dst)
        if not os.path.exists(dst):
            print("missing", src)
            continue
        data = {k: v for k, v in spec.items() if k not in ("glb",)}
        data["model"] = sid
        data["clips"] = clips(dst)
        for key in ("idle", "walk", "run", "death", "hurt"):
            if data.get(key) and data[key] not in data["clips"]:
                raise SystemExit(f"{sid}: no clip {data[key]} in {list(data['clips'])}")
        with open(os.path.join(RES, "behemothmoon_creatures", sid + ".json"), "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
        print(sid, len(data["clips"]), "clips", os.path.getsize(dst) // 1024, "KB")


if __name__ == "__main__":
    main()
