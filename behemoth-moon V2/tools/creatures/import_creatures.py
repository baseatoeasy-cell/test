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

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "sounds"))
import creature_sounds  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
DELIVERY = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "..", "delivery")

# id: source GLB (in the delivery), size of the hitbox, test statistics, locomotion clips and their ground speeds
# v2.18.0: the adults' routine (pasture with the muzzle on the grass, drinking facing the water, sleep at night)
VALCORNE_ADULT = [
    {"seq": ["broute*"], "hold": [6, 14], "weight": 6, "when": ["grass"]},
    {"seq": ["boit*"], "hold": [4, 8], "weight": 2, "when": ["water"]},
    {"seq": ["se-couche", "sommeil*", "se-releve"], "hold": [60, 180], "weight": 10, "when": ["night"]},
    {"seq": ["appel-troupeau"], "weight": 1, "when": ["herd_far"]},
    {"seq": ["repos*"], "hold": [4, 10], "weight": 2},
]

SPECIES = {
    # v2.22.0 - lot 3: the Mers de Regolithe (Regolithe-1/2.zip, Sautefaille and Picore-lune V02, Fendecume v01).
    # The beasts that can fight have plenty of health and are aggressive (Alexandre, 09/12: the hardest dimension).
    "picore_lune": dict(
        glb="02-Mers-de-Regolithe/Picore-lune-v02/Behemoon-Nouveautes-Claude/Mers-de-Regolithe/Picore-lune-v02/Picore-lune-v02.glb",
        width=0.45, height=0.45, health=6, speed=0.2, xp=[1, 2], category="ambient",
        idle="perche", walk="marche-sol", walk_speed=0.25,
        behavior={"move": "perch",
                  "actions": [{"seq": ["picore"], "weight": 4, "when": ["dry", "ground"]},
                              {"seq": ["perche*"], "hold": [4, 10], "weight": 3, "when": ["leaves"]},
                              {"seq": ["saut-perchoir"], "weight": 1, "when": ["leaves"]}]},
        sheet="Picore-lune V02 (Mers de Regolithe): GLB already at the 0.40 scale; short flights tree to tree, pecks seeds, dawn and dusk"),
    "lynx_du_val": dict(
        glb="Val-selenien/Lynx-du-Val-v04/Lynx-du-Val-v04.glb",
        width=0.8, height=1.3, health=60, speed=0.28, attack=12, armor=6, toughness=2, xp=[6, 10], category="creature",  # v2.21.1
        idle="veille", walk="marche", walk_speed=0.88 / 1.30, run="fuite", run_speed=1.93 / 0.70,
        # v2.18.0 (Alexandre: too slow) - 1.75 times the sheet's pace, the clips play faster to keep the feet planted
        speed_factor=1.75,
        behavior={"persistent": True, "action_interval": 220,
                  "actions": [{"seq": ["se-couche", "repos-couche*", "se-releve"], "hold": [20, 60], "weight": 3},
                              {"seq": ["veille*"], "hold": [4, 10], "weight": 2}],
                  # neutral: steps aside from a calm player, flees a running one and a jade dragon (fuite -> freine)
                  "flee": {"radius": 4, "near": 3, "dragon": True, "after": "freine", "distance": 16},
                  "attack": {"warn": "feule", "clip": "coup-de-patte", "hit": 0.3, "reach": 1.4}},
        sheet="Lynx du Val v0.4: walk 0.88 block / 1.30 s, gallop 1.93 block / 0.70 s"),
    "dragon_de_jade": dict(
        glb="01-Val-selenien/dragon-de-jade/Behemoon-Val-Selenien-Claude-v01/mobs/dragon-de-jade/dragon-de-jade.glb",
        width=2.6, height=2.4, health=500, speed=0.22, attack=20, armor=14, toughness=8, knockback_resistance=0.9, xp=[80, 100], category="creature",  # v2.21.1: the hardest dimension
        idle="repos", walk="marche", walk_speed=1.32 / 2.50, death="defaite", hurt="touche",
        behavior={"move": "flyer", "persistent": True, "territory": 12, "no_suffocation": True, "action_interval": 200, "wander_interval": 240,
                  "rests_at_night": True,
                  "actions": [{"seq": ["se-couche", "sommeil*", "reveil", "se-releve"], "hold": [40, 120], "weight": 6, "when": ["night"]},
                              {"seq": ["se-couche", "sommeil*", "reveil", "se-releve"], "hold": [20, 50], "weight": 1, "when": ["day"]},
                              {"seq": ["repos*"], "hold": [6, 14], "weight": 3}]},
        corrections="fix_flight.json",
        sheet="Dragon de jade v0.4: 80 HP, trunk box 2.6 x 2.4, walk 1.32 block / 2.50 s"),
    # ---- Val selenien (lot 2a): the sheets' first trials; locomotion speeds = advance per cycle / cycle duration
    "plieur_de_cime": dict(
        glb="01-Val-selenien/plieur-de-cime/Behemoon-Val-Selenien-Claude-v01/mobs/plieur-de-cime/plieur-de-cime.glb",
        width=0.65, height=0.65, health=6, speed=0.2, category="ambient",
        idle="perche", walk="marche-branche", walk_speed=0.38 / 1.21,
        behavior={"move": "glide", "rests_at_night": True, "wander_interval": 160,
                  "actions": [{"seq": ["perche*"], "hold": [5, 15], "weight": 3, "when": ["leaves"]}]},
        sheet="Plieur de cime v0.1: 6 HP, hitbox 0.65 x 0.65, branch walk 0.38 block / 1.21 s"),
    "oriflamme_du_val": dict(
        glb="01-Val-selenien/oriflamme-du-val/Behemoon-Val-Selenien-Claude-v01/mobs/oriflamme-du-val/oriflamme-du-val.glb",
        width=0.7, height=0.9, health=4, speed=0.15, category="ambient",
        idle="flotte", walk="derive", walk_speed=0.5,
        behavior={"move": "hover"},
        sheet="Oriflamme du Val v0.1: 4 HP, hitbox 0.7 x 0.9 (pouch), groups 2-4, 6-15 blocks above the ground"),
    "deux_rames": dict(
        glb="01-Val-selenien/deux-rames/Behemoon-Val-Selenien-Claude-v01/mobs/deux-rames/deux-rames.glb",
        width=0.6, height=0.35, health=4, speed=1.0 / 20, category="fish", aquatic=True,
        idle="stationnaire", walk="nage", walk_speed=1.0, run="fuite", run_speed=3.0,
        behavior={"move": "swim", "wander_interval": 60,
                  "actions": [{"seq": ["fouille-rive"], "weight": 3, "when": ["shore"]},
                              {"seq": ["fouille-rive"], "weight": 3, "when": ["frond"]},
                              {"seq": ["stationnaire*"], "hold": [2, 5], "weight": 2}],
                  "flee": {"radius": 6, "near": 2.5, "distance": 8}},
        sheet="Deux-Rames v0.1: 4 HP, hitbox 0.60 x 0.35, schools of 3-6, 1-3 blocks deep"),
    "sonde_roche": dict(
        glb="01-Val-selenien/sonde-roche/Behemoon-Val-Selenien-Claude-v01/mobs/sonde-roche/sonde-roche.glb",
        width=0.9, height=0.75, health=8, speed=0.2, category="ambient",
        idle="veille", walk="marche", walk_speed=0.64 / 1.71,
        behavior={"rocky": True, "action_interval": 120,
                  "actions": [{"seq": ["sondage"], "weight": 4, "when": ["wall", "no_dragon"]},
                              {"seq": ["veille*"], "hold": [3, 8], "weight": 2}],
                  "flee": {"radius": 5, "near": 3, "pre": "repli", "distance": 8}},
        sheet="Sonde-roche v0.1: 8 HP, hitbox 0.9 x 0.75, walk 0.64 block / 1.71 s"),
    "echassier_ilun": dict(
        glb="01-Val-selenien/echassier-ilun/Behemoon-Val-Selenien-Claude-v01/mobs/echassier-ilun/echassier-ilun.glb",
        width=0.8, height=2.0, health=10, speed=0.2, category="creature",
        idle="veille", walk="marche-gue", walk_speed=0.62 / 1.25,
        behavior={"move": "flyer", "wade": True, "persistent": True, "rests_at_night": True, "action_interval": 140,
                  "actions": [{"seq": ["picore"], "weight": 6, "when": ["water", "twilight"]},
                              {"seq": ["picore"], "weight": 2, "when": ["water"]},
                              {"seq": ["lisse-plumes"], "weight": 2, "when": ["dry"]},
                              {"seq": ["perche*"], "hold": [8, 25], "weight": 2, "when": ["dry"]},
                              {"seq": ["perche*"], "hold": [30, 90], "weight": 6, "when": ["night"]}],
                  "flee": {"radius": 10, "near": 4, "alert": "alerte", "fly": True, "distance": 14}},
        sheet="Echassier d'Ilun v0.1: no HP in the sheet (10 = test), hitbox 0.8 x 2.0 (test), wading walk 0.62 block / 1.25 s"),
    "poisson_de_jade": dict(
        glb="01-Val-selenien/poisson-de-jade/Behemoon-Val-Selenien-Claude-v01/mobs/poisson-de-jade/poisson-de-jade.glb",
        width=0.5, height=0.4, health=3, speed=1.2 / 20, category="fish", aquatic=True,
        idle="stationnaire", walk="nage-banc", walk_speed=1.2, run="fuite", run_speed=3.5,
        behavior={"move": "swim", "turn_clip": "virage-banc", "wander_interval": 50,
                  "actions": [{"seq": ["stationnaire*"], "hold": [2, 6], "weight": 2}],
                  "flee": {"radius": 6, "near": 3, "after": "regroupement", "distance": 8}},
        sheet="Poisson de jade v0.1: no HP in the sheet (3 = test), schools of 6-10 in open river water"),
    # ---- v2.21.0: the Vale's caves (delivery "Faune des grottes", IA/Reglages.json)
    "papillon_des_voutes": dict(
        glb="Val-selenien/Papillon-des-Voutes/Behemoon-Papillon-des-Voutes-v01.glb",
        width=0.4, height=0.3, health=3, speed=0.1, category="ambient",
        idle="papillon.perche", walk="papillon.vol", walk_speed=1.6,
        behavior={"move": "moth"},
        sheet="Papillon des voutes v0.1: wingspan 0.7 block, groups 2-5 on flowering vines, hops of 3.2 blocks at most"),
    "mousselet_des_corniches": dict(
        glb="Val-selenien/Mousselet-des-Corniches/Behemoon-Mousselet-des-Corniches-v02.glb",
        width=0.74, height=0.55, health=8, speed=0.15, category="ambient",
        idle="mousselet.veille", walk="mousselet.marche", walk_speed=0.33, run="mousselet.fuite", run_speed=0.76,
        behavior={"action_interval": 120, "wander_interval": 140,
                  "actions": [{"seq": ["mousselet.pature"], "weight": 5, "when": ["fern"]},
                              {"seq": ["mousselet.frottement"], "weight": 3, "when": ["flank_wall"]},
                              {"seq": ["mousselet.se_couche", "mousselet.sommeil*", "mousselet.reveil"], "hold": [8, 14], "weight": 3, "when": ["calm"]},
                              {"seq": ["mousselet.veille*"], "hold": [3, 6], "weight": 2}],
                  "flee": {"radius": 6, "near": 2.5, "wake": "mousselet.reveil", "refuge": True, "distance": 8, "after": "mousselet.veille"}},
        sheet="Mousselet des corniches v0.2: collision 0.74 x 0.55, walk 0.33 block/s, flight trot 0.76 block/s, groups 2-3"),
    "valcorne": dict(
        variants=[{"id": "valcorne_male", "weight": 1}, {"id": "valcorne_femelle", "weight": 2}, {"id": "valcorne_petit", "weight": 1}],
        # the herd's reaction (one entity type): alerte then trot away; the young shelters first
        behavior={"persistent": True,
                  "flee": {"radius": 12, "near": 4, "alert": "alerte", "alert_young": "se-met-a-l-abri", "distance": 14}},
        sheet="Valcorne v0.2: one entity, male / female / young synchronised"),
    "valcorne_male": dict(
        glb="Val-selenien/Valcorne-v02/male/Valcorne-male.glb", variant_of="valcorne",
        width=1.5, height=2.5, health=45, armor=2, speed=0.22, attack=10, category="creature",
        idle="repos", walk="marche", walk_speed=1.13 / 1.30, run="trot", run_speed=1.61 / 0.767,
        behavior={"rests_at_night": True, "actions": VALCORNE_ADULT + [{"seq": ["veille-sur-petit*"], "hold": [4, 8], "weight": 2, "when": ["young_near"]}],
                  "attack": {"warn": "avertit-du-sabot", "clip": "coup-de-bois", "hit": 0.79, "reach": 1.8}},
        corrections=[{"clips": ["broute"], "bone": "encolure", "axis": [1, 0, 0], "angle": 16},
                     {"clips": ["broute"], "bone": "tete", "axis": [1, 0, 0], "angle": 4}],
        sheet="Valcorne male: 2.3 blocks at the withers, 4 with the antlers (HP and speeds: test values)"),
    "valcorne_femelle": dict(
        glb="Val-selenien/Valcorne-v02/femelle/Valcorne-femelle.glb", variant_of="valcorne",
        width=1.3, height=2.2, health=36, armor=1, speed=0.22, attack=7, category="creature",
        idle="repos", walk="marche", walk_speed=1.13 / 1.30, run="trot", run_speed=1.61 / 0.767,
        behavior={"rests_at_night": True, "actions": VALCORNE_ADULT + [{"seq": ["veille-sur-petit*"], "hold": [4, 8], "weight": 3, "when": ["young_near"]},
                                                                      {"seq": ["rassemble-petit"], "weight": 1, "when": ["young_near"]}],
                  "attack": {"warn": "avertit-du-sabot", "clip": "repousse-de-cote", "hit": 0.73, "reach": 1.6}},
        corrections=[{"clips": ["broute"], "bone": "encolure", "axis": [1, 0, 0], "angle": 16},
                     {"clips": ["broute"], "bone": "tete", "axis": [1, 0, 0], "angle": 12}],
        sheet="Valcorne female: 2.1 blocks at the withers"),
    "valcorne_petit": dict(
        glb="Val-selenien/Valcorne-v02/petit/Valcorne-petit.glb", variant_of="valcorne",
        width=0.7, height=1.2, health=16, speed=0.24, category="creature",
        idle="repos", walk="marche", walk_speed=0.7, run="trot", run_speed=1.8,
        behavior={"rests_at_night": True,
                  "actions": [{"seq": ["broute*"], "hold": [5, 12], "weight": 5, "when": ["grass"]},
                              {"seq": ["boit*"], "hold": [3, 6], "weight": 2, "when": ["water"]},
                              {"seq": ["se-couche", "sommeil*", "se-releve"], "hold": [60, 180], "weight": 10, "when": ["night"]},
                              {"seq": ["depart-trot"], "weight": 1, "when": ["calm"]},
                              {"seq": ["repos*"], "hold": [3, 8], "weight": 2}]},
        corrections=[{"clips": ["broute"], "bone": "encolure", "axis": [1, 0, 0], "angle": 10},
                     {"clips": ["broute"], "bone": "tete", "axis": [1, 0, 0], "angle": 4}],
        sheet="Valcorne young: 1.1 block at the withers"),
    "sautefaille_du_croissant": dict(
        glb="02-Mers-de-Regolithe/Sautefaille-du-Croissant-v02/Behemoon-Nouveautes-Claude/Mers-de-Regolithe/Sautefaille-du-Croissant-v02/Sautefaille-du-Croissant-v02.glb",
        width=1.0, height=1.4, health=22, speed=0.24, xp=[1, 3], category="creature",
        idle="veille", walk="marche", walk_speed=0.78 / 1.30, run="fuite", run_speed=1.34 / 0.733,
        behavior={"persistent": True, "rests_at_night": True, "herd": True,
                  "jump": ["saut-faille", "reception"],
                  "actions": [{"seq": ["broute*"], "hold": [5, 12], "weight": 6, "when": ["grass"]},
                              {"seq": ["se-couche", "repos-couche*", "se-releve"], "hold": [40, 120], "weight": 10, "when": ["night", "calm"]},
                              {"seq": ["veille*"], "hold": [3, 8], "weight": 2}],
                  "flee": {"radius": 10, "near": 4, "alert": "alerte", "wake": "se-releve", "distance": 14, "wolf": True}},
        sheet="Sautefaille du Croissant V02: walk 0.78 block / 1.3 s, flight 1.34 block / 0.733 s; leaps the cracks of the terraces"),
    "loup_des_iles": dict(
        glb="02-Mers-de-Regolithe/loup-des-iles/Behemoon-Regolithe-Claude-v01/mobs/loup-des-iles/loup-des-iles.glb",
        width=0.9, height=1.5, health=50, speed=0.28, attack=9, armor=4, toughness=1, xp=[5, 8], category="creature",
        idle="repos", walk="marche", walk_speed=1.04 / 1.38, run="course", run_speed=5.0,
        speed_factor=1.4,
        behavior={"persistent": True, "pack": True, "jump": ["bond"],
                  "actions": [{"seq": ["repos*"], "hold": [6, 14], "weight": 3}],
                  "attack": {"clip": "riposte", "hit": 0.76, "reach": 1.6},
                  "hunt": {"prey": ["sautefaille_du_croissant", "retourne_galet"], "leap": "bond", "leap_at": 0.49}},
        sheet="Loup des iles v0.2: neutral, the pack answers a blow (riposte, bite at 0.76 s); walk 1.04 block / 1.38 s"),
    "fendecume": dict(
        glb="02-Mers-de-Regolithe/Fendecume-v01/Behemoon-Nouveautes-Claude/Mers-de-Regolithe/Fendecume-v01/Behemoon-Fendecume-v01.glb",
        width=1.4, height=1.0, health=70, speed=0.22, attack=10, armor=6, toughness=2, xp=[8, 12], category="creature",
        aquatic=True, yaw=-90.0,
        idle="fendecume.affut", walk="fendecume.marche", walk_speed=1.0,
        behavior={"move": "amphibious", "persistent": True, "no_suffocation": True, "water_move": "fendecume.nage", "water_idle": "fendecume.affut",
                  "dive": "fendecume.plongee"},
        sheet="Fendecume v01: refuge radius 6, alarm 3.8, tail 2.45 (tick 11, cooldown 44), bite 1.15 (tick 5, cooldown 27), hunts the Retourne-galet within 4.8"),
    "kraken_des_profondeurs": dict(
        glb="02-Mers-de-Regolithe/kraken/Behemoon-Regolithe-Claude-v01/mobs/kraken/kraken.glb",
        width=3.0, height=3.5, health=300, speed=0.12, attack=16, armor=10, toughness=4, knockback_resistance=0.8, xp=[40, 60],
        category="monster", aquatic=True,
        idle="nage", walk="nage", walk_speed=1.6,
        behavior={"move": "swim", "solitary": True},
        sheet="Kraken v0.2: hostile to a player in the water; saisie: signal 0.15-0.89 s, arm thrown at 1.11 s, released by a blow"),
    "meduse_lanterne": dict(
        glb="02-Mers-de-Regolithe/meduse-lanterne/Behemoon-Regolithe-Claude-v01/mobs/meduse-lanterne/meduse-lanterne.glb",
        width=0.9, height=1.2, health=8, speed=0.04, xp=[1, 2], category="water", aquatic=True,
        idle="pulsation", walk="pulsation", walk_speed=0.4,
        behavior={"move": "swim", "drift": True},
        sheet="Meduse-lanterne v0.2: passive, drifts in small groups; a bubble at 1.19 s of relache-bulle gives some air"),
    "voilier_des_brisants": dict(
        glb="02-Mers-de-Regolithe/voilier-des-brisants/Behemoon-Regolithe-Claude-v01/mobs/voilier-des-brisants/voilier-des-brisants.glb",
        width=1.6, height=0.9, health=14, speed=0.06, xp=[1, 3], category="water", aquatic=True,
        idle="nage", walk="nage", walk_speed=1.2,
        behavior={"move": "swim", "flee": {"radius": 5, "near": 3, "distance": 10, "dive": True,
                                           "predators": ["pelerin_du_croissant", "kraken_des_profondeurs"]}},
        sheet="Voilier des brisants v0.1: 10 HP, 2-3 near the reefs; at dusk the sail rises (remontee 0.64 block) and they reach an island's shelter"),
    "retourne_galet": dict(
        glb="02-Mers-de-Regolithe/retourne-galet/Behemoon-Regolithe-Claude-v01/mobs/retourne-galet/retourne-galet.glb",
        width=0.9, height=0.5, health=8, speed=0.15, xp=[1, 2], category="ambient",
        idle="veille", walk="marche-laterale", walk_speed=0.30 / 1.38,
        behavior={"sideways": True, "action_interval": 140, "wander_interval": 160,
                  "actions": [{"seq": ["souleve-galet"], "weight": 5, "when": ["beach"]},
                              {"seq": ["veille*"], "hold": [3, 8], "weight": 2}],
                  "flee": {"radius": 5, "near": 2.5, "pre": "repli", "distance": 6, "wolf": True}},
        sheet="Retourne-galet v0.1: 6 HP, 1-3 on the shores; side walk 0.30 block / 1.33 s; the pebble shows only while it lifts it"),
    "fusant_amethyste": dict(
        glb="02-Mers-de-Regolithe/fusant-amethyste/Behemoon-Regolithe-Claude-v01/mobs/fusant-amethyste/fusant-amethyste.glb",
        width=0.5, height=0.5, health=4, speed=1.4 / 20, xp=[1, 2], category="fish", aquatic=True,
        idle="veille-eau", walk="nage-banc", walk_speed=1.4, run="dispersion", run_speed=4.0,
        behavior={"move": "swim", "turn_clip": "virage-banc", "wander_interval": 50,
                  "actions": [{"seq": ["chasse-surface"], "weight": 2, "when": ["surface"]},
                              {"seq": ["veille-eau*"], "hold": [2, 5], "weight": 2}],
                  "flee": {"radius": 6, "near": 3, "distance": 9,
                           "predators": ["voilier_des_brisants", "pelerin_du_croissant", "kraken_des_profondeurs"]}},
        sheet="Fusant d'amethyste v0.1: schools of 8-12 in the open sea between the islands; follows a Pelerin's wake"),
    "pelerin_du_croissant": dict(
        glb="02-Mers-de-Regolithe/pelerin-croissant/Behemoon-Regolithe-Claude-v01/mobs/pelerin-croissant/pelerin-croissant.glb",
        width=4.0, height=3.0, health=160, speed=0.06, armor=6, knockback_resistance=1.0, xp=[10, 15], category="water", aquatic=True,
        idle="croisiere", walk="croisiere", walk_speed=1.4,
        behavior={"move": "swim", "solitary": True},
        sheet="Pelerin du Croissant v0.1: rare and alone in the open sea; croisiere -> remontee -> veille-surface -> souffle (0.80 s, souffle_fx) -> sillage -> plongeon"),
    "rosace_des_tombants": dict(
        glb="02-Mers-de-Regolithe/rosace-tombants/Behemoon-Regolithe-Claude-v01/mobs/rosace-tombants/rosace-tombants.glb",
        width=1.0, height=2.0, health=10, speed=0.0, xp=[1, 2], category="water", aquatic=True,
        idle="filtration", walk="filtration", walk_speed=0.0,
        behavior={"move": "fixed", "no_suffocation": True},
        sheet="Rosace des tombants v0.1: fixed on an underwater cliff, its back to the rock; closes when a diver comes near"),
}


def patch_lynx_eyes(path, shift=0.03):
    """v2.18.0 (Alexandre: the lynx squints): the muzzle hides the inner half of each eye seen from the front, so the
    iris, pupil and glint, centred on the whole eye, read as turned inward. They move outward to the middle of the
    visible part (x 0.17-0.24): only the copy in the mod changes, never the delivered GLB."""
    import numpy as np
    b = bytearray(open(path, "rb").read())
    n = struct.unpack("<I", b[12:16])[0]
    j = json.loads(b[20:20 + n])
    binstart = 20 + n + 8
    moved = 0
    for m in j["meshes"]:
        for prim in m["primitives"]:
            a = j["accessors"][prim["attributes"]["POSITION"]]
            bv = j["bufferViews"][a["bufferView"]]
            if bv.get("byteStride", 12) != 12:
                continue
            o = binstart + bv.get("byteOffset", 0) + a.get("byteOffset", 0)
            pos = np.frombuffer(bytes(b[o:o + a["count"] * 12]), dtype=np.float32).reshape(-1, 3).copy()
            sel = (np.abs(pos[:, 0]) >= 0.14) & (np.abs(pos[:, 0]) <= 0.21) & (pos[:, 1] >= 1.07) & (pos[:, 1] <= 1.17) \
                & (pos[:, 2] >= 1.05) & (pos[:, 2] <= 1.085)
            if not sel.any():
                continue
            pos[sel, 0] += np.sign(pos[sel, 0]) * shift
            moved += int(sel.sum())
            b[o:o + a["count"] * 12] = pos.astype(np.float32).tobytes()
            a["min"] = [float(x) for x in pos.min(0)]
            a["max"] = [float(x) for x in pos.max(0)]
    # the JSON chunk keeps its length (same keys, numbers padded) only by luck: rewrite it padded to 4 bytes
    js = json.dumps(j, separators=(",", ":")).encode()
    js += b" " * ((4 - len(js) % 4) % 4)
    rest = bytes(b[20 + n:])
    out = bytearray(b[:12]) + struct.pack("<I", len(js)) + b"JSON" + js + rest
    out[8:12] = struct.pack("<I", len(out))
    open(path, "wb").write(out)
    return moved


def add_clip(path, name, base, duration, offsets, axis=(1, 0, 0), fps=30, moves=None):
    """v2.19.0 - appends a clip to the mod's copy of a GLB: every channel of the base clip (looping), with local
    rotations added on some bones, {bone: [(time s, degrees), ...]} interpolated linearly. The delivered GLB is not
    touched. Used for the Jade Dragon's bite (Alexandre: an attack with the mouth), built on its rest pose."""
    import numpy as np
    import glb_preview as gp
    b = bytearray(open(path, "rb").read())
    n = struct.unpack("<I", b[12:16])[0]
    j = json.loads(b[20:20 + n])
    binlen = struct.unpack("<I", b[20 + n:24 + n])[0]
    bin_ = bytearray(b[28 + n:28 + n + binlen])
    if any(a.get("name") == name for a in j.get("animations", [])):
        return
    gj, gbn = j, bytes(bin_)
    base_anim = [a for a in j["animations"] if a["name"] == base][0]
    base_dur = max(float(gp.acc(gj, gbn, sm["input"])[:, 0].max()) for sm in base_anim["samplers"])
    names = [nd.get("name") for nd in j["nodes"]]
    times = np.arange(0.0, duration + 1e-6, 1.0 / fps, dtype=np.float32)
    if times[-1] < duration:
        times = np.append(times, np.float32(duration))
    frames = [gp.local_trs(gj, gbn, base, float(t) % base_dur) for t in times]
    targets = {}
    for ch in base_anim["channels"]:
        if ch["target"]["path"] in ("translation", "rotation", "scale"):
            targets[(ch["target"]["node"], ch["target"]["path"])] = True
    for bone in offsets:
        targets[(names.index(bone), "rotation")] = True
    for bone in (moves or {}):
        targets[(names.index(bone), "translation")] = True

    def offset_at(keys, t):
        for (t0, a0), (t1, a1) in zip(keys, keys[1:]):
            if t0 <= t <= t1:
                f = 0.0 if t1 == t0 else (t - t0) / (t1 - t0)
                f = f * f * (3 - 2 * f)
                return a0 + (a1 - a0) * f
        return keys[-1][1]

    def push(arr, comp_type, typ, count, extra=None):
        while len(bin_) % 4:
            bin_.append(0)
        off = len(bin_)
        data_ = np.ascontiguousarray(arr, dtype=np.float32).tobytes()
        bin_.extend(data_)
        j["bufferViews"].append({"buffer": 0, "byteOffset": off, "byteLength": len(data_)})
        acc_ = {"bufferView": len(j["bufferViews"]) - 1, "componentType": 5126, "count": count, "type": typ}
        if extra:
            acc_.update(extra)
        j["accessors"].append(acc_)
        return len(j["accessors"]) - 1

    tin = push(times, 5126, "SCALAR", len(times), {"min": [float(times[0])], "max": [float(times[-1])]})
    anim = {"name": name, "channels": [], "samplers": []}
    for (node, path_), _ in targets.items():
        k = {"translation": 0, "rotation": 1, "scale": 2}[path_]
        vals = []
        for t, fr in zip(times, frames):
            v = list(fr[node][k])
            if path_ == "rotation" and names[node] in offsets:
                v = list(gp.qmul(v, gp.axis_angle(list(axis), offset_at(offsets[names[node]], float(t)))))
            if path_ == "translation" and names[node] in (moves or {}):
                v = [v[q] + moves[names[node]][q] for q in range(3)]
            vals.append(v)
        out = push(np.array(vals), 5126, "VEC4" if path_ == "rotation" else "VEC3", len(vals))
        anim["samplers"].append({"input": tin, "output": out, "interpolation": "LINEAR"})
        anim["channels"].append({"sampler": len(anim["samplers"]) - 1, "target": {"node": node, "path": path_}})
    j["animations"].append(anim)
    j["buffers"][0]["byteLength"] = len(bin_)
    while len(bin_) % 4:
        bin_.append(0)
    js = json.dumps(j, separators=(",", ":")).encode()
    js += b" " * ((4 - len(js) % 4) % 4)
    out = bytearray(b"glTF") + struct.pack("<I", 2) + b"\0\0\0\0" + struct.pack("<I", len(js)) + b"JSON" + js \
        + struct.pack("<I", len(bin_)) + b"BIN\0" + bin_
    out[8:12] = struct.pack("<I", len(out))
    open(path, "wb").write(out)


def add_run_clip(path, name="course", base="marche", period=0.6, amp=1.55, bob=0.07, fps=30):
    """v2.22.1 - a run built from the species' own walk (Alexandre: the wolves chasing just walked): the same cycle at
    {period} s, the legs' and tail's swings widened by {amp} around their mean pose, the body bobbing twice a cycle.
    The other bones keep their walk motion. Appended to the mod's copy of the GLB; the delivery is not touched."""
    import numpy as np
    import glb_preview as gp
    b = bytearray(open(path, "rb").read())
    n = struct.unpack("<I", b[12:16])[0]
    j = json.loads(b[20:20 + n])
    binlen = struct.unpack("<I", b[20 + n:24 + n])[0]
    bin_ = bytearray(b[28 + n:28 + n + binlen])
    if any(a.get("name") == name for a in j.get("animations", [])):
        return False
    gj, gbn = j, bytes(bin_)
    base_anim = [a for a in j["animations"] if a["name"] == base][0]
    base_dur = max(float(gp.acc(gj, gbn, sm["input"])[:, 0].max()) for sm in base_anim["samplers"])
    names = [nd.get("name") for nd in j["nodes"]]
    times = np.arange(0.0, period + 1e-6, 1.0 / fps, dtype=np.float32)
    if abs(times[-1] - period) > 1e-4:
        times = np.append(times, np.float32(period))
    frames = [gp.local_trs(gj, gbn, base, float(t) / period * base_dur % base_dur) for t in times]
    swing = [i for i, nm in enumerate(names) if nm and (nm.startswith("avant_") or nm.startswith("arriere_") or nm.startswith("queue"))]
    # the mean rotation of each swinging bone over the walk cycle
    mean = {}
    for i in swing:
        q = np.array([fr[i][1] for fr in frames], dtype=np.float64)
        q[np.sum(q * q[0], axis=1) < 0] *= -1
        m = q.mean(axis=0)
        mean[i] = m / np.linalg.norm(m)

    def qinv(q):
        return [-q[0], -q[1], -q[2], q[3]]

    def qpow(q, e):
        # q = (x, y, z, w) unit quaternion raised to e (its angle times e)
        w = max(-1.0, min(1.0, q[3]))
        ang = 2.0 * np.arccos(w)
        sn = np.sqrt(max(0.0, 1.0 - w * w))
        if sn < 1e-6:
            return [0.0, 0.0, 0.0, 1.0]
        ax = [q[0] / sn, q[1] / sn, q[2] / sn]
        if ang > np.pi:
            ang -= 2.0 * np.pi
        h = ang * e / 2.0
        return [ax[0] * np.sin(h), ax[1] * np.sin(h), ax[2] * np.sin(h), np.cos(h)]

    def push(arr, typ, count, extra=None):
        while len(bin_) % 4:
            bin_.append(0)
        off = len(bin_)
        data_ = np.ascontiguousarray(arr, dtype=np.float32).tobytes()
        bin_.extend(data_)
        j["bufferViews"].append({"buffer": 0, "byteOffset": off, "byteLength": len(data_)})
        acc_ = {"bufferView": len(j["bufferViews"]) - 1, "componentType": 5126, "count": count, "type": typ}
        if extra:
            acc_.update(extra)
        j["accessors"].append(acc_)
        return len(j["accessors"]) - 1

    tin = push(times, "SCALAR", len(times), {"min": [float(times[0])], "max": [float(times[-1])]})
    anim = {"name": name, "channels": [], "samplers": []}
    root = names.index("racine") if "racine" in names else None
    for ch in base_anim["channels"]:
        node, path_ = ch["target"]["node"], ch["target"]["path"]
        if path_ not in ("translation", "rotation", "scale"):
            continue
        k = {"translation": 0, "rotation": 1, "scale": 2}[path_]
        vals = []
        for t, fr in zip(times, frames):
            v = list(fr[node][k])
            if path_ == "rotation" and node in mean:
                mq = list(mean[node])
                d = gp.qmul(qinv(mq), v)
                if d[3] < 0:
                    d = [-c for c in d]
                v = list(gp.qmul(mq, qpow(d, amp)))
            if path_ == "translation" and node == root:
                v[1] = v[1] + bob * abs(np.sin(2.0 * np.pi * float(t) / period))
            vals.append(v)
        out = push(np.array(vals), "VEC4" if path_ == "rotation" else "VEC3", len(vals))
        anim["samplers"].append({"input": tin, "output": out, "interpolation": "LINEAR"})
        anim["channels"].append({"sampler": len(anim["samplers"]) - 1, "target": {"node": node, "path": path_}})
    j["animations"].append(anim)
    j["buffers"][0]["byteLength"] = len(bin_)
    while len(bin_) % 4:
        bin_.append(0)
    js = json.dumps(j, separators=(",", ":")).encode()
    js += b" " * ((4 - len(js) % 4) % 4)
    out = bytearray(b"glTF") + struct.pack("<I", 2) + b"\0\0\0\0" + struct.pack("<I", len(js)) + b"JSON" + js \
        + struct.pack("<I", len(bin_)) + b"BIN\0" + bin_
    out[8:12] = struct.pack("<I", len(out))
    open(path, "wb").write(out)
    return True


# v2.24.1 (Alexandre: told to stay, the wolf needs a proper sitting animation) - "assis", a held sitting pose found with
# glb_preview on the wolf's own rig: the body pitched -37.8 degrees nose-up and lowered 0.24, the hind legs folded under
# it (thigh -20.94, shin 15.62, hock -111.91), the front legs straight down (upper 29.69, lower 20.26), neck and head back to level,
# the tail along the ground. Built on "repos" (t = 0), 2 s, looping.
_P = -37.8
WOLF_SIT = {
    "corps": [(0, _P), (2.0, _P)],
    "arriere_G_cuisse": [(0, -20.94), (2.0, -20.94)], "arriere_D_cuisse": [(0, -20.94), (2.0, -20.94)],
    "arriere_G_tibia": [(0, 15.62), (2.0, 15.62)], "arriere_D_tibia": [(0, 15.62), (2.0, 15.62)],
    "arriere_G_jarret": [(0, -111.91), (2.0, -111.91)], "arriere_D_jarret": [(0, -111.91), (2.0, -111.91)],
    "avant_G_haut": [(0, 29.69), (2.0, 29.69)], "avant_D_haut": [(0, 29.69), (2.0, 29.69)],
    "avant_G_bas": [(0, 20.26), (2.0, 20.26)], "avant_D_bas": [(0, 20.26), (2.0, 20.26)],
    "queue_base": [(0, -_P * 0.6 + 25), (2.0, -_P * 0.6 + 25)],
    "nuque": [(0, -_P * 0.55), (2.0, -_P * 0.55)], "tete": [(0, -_P * 0.45), (2.0, -_P * 0.45)],
}
WOLF_SIT_MOVES = {"corps": [0.0, 0.0, -0.24]}


# v2.19.0: the dragon's bite - windup (neck up, jaw open), lunge (neck forward and down, jaw wide), snap at 0.56 s
DRAGON_BITE = {
    "cou_1": [(0, 0), (0.30, -10), (0.50, 26), (0.62, 26), (0.85, 8), (1.1, 0)],
    "cou_2": [(0, 0), (0.30, -8), (0.50, 12), (0.62, 12), (0.85, 4), (1.1, 0)],
    "cou_3": [(0, 0), (0.30, -6), (0.50, 2), (0.62, 2), (0.85, 1), (1.1, 0)],
    "tete": [(0, 0), (0.30, -4), (0.50, -16), (0.62, -12), (0.85, -4), (1.1, 0)],
    "machoire": [(0, 0), (0.30, 18), (0.50, 30), (0.56, 0), (1.1, 0)],
}


def fx_samples(path, clip, mouth, axis_node, step=0.1):
    """Where the mouth is and where it points along a clip (entity space: +Z ahead, +Y up), for the server."""
    import numpy as np
    import glb_preview as gp
    j, bn = gp.load(path)
    idx = {nd.get("name"): i for i, nd in enumerate(j["nodes"])}
    dur = max(float(gp.acc(j, bn, sm["input"])[:, 0].max()) for a in j["animations"] if a["name"] == clip for sm in a["samplers"])
    out = []
    for t in np.arange(0.0, dur + 1e-6, step):
        w = gp.pose(j, bn, clip, float(t))
        m = w[idx[mouth]][:3, 3]
        a = w[idx[axis_node]][:3, 3]
        d = a - m
        d = d / max(1e-6, np.linalg.norm(d))
        out.append([round(float(t), 3)] + [round(float(x), 3) for x in m] + [round(float(x), 3) for x in d])
    return out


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
        if sid == "lynx_du_val" and os.path.exists(src):
            # only on a fresh copy of the delivery (v2.22.0: re-running without it moved the eyes twice)
            print("  lynx eyes: moved", patch_lynx_eyes(dst), "vertices")
        if sid == "dragon_de_jade":
            add_clip(dst, "morsure", "repos", 1.1, DRAGON_BITE)
        if sid == "loup_des_iles":
            print("  wolf run clip added:", add_run_clip(dst))
            add_clip(dst, "assis", "repos", 2.0, WOLF_SIT, moves=WOLF_SIT_MOVES)
            print("  wolf sitting clip added")
            print("  dragon: clip morsure added")
        data = {k: v for k, v in spec.items() if k not in ("glb",)}
        if isinstance(data.get("corrections"), str):
            # pose corrections computed with glb_preview.py (e.g. the dragon's wings in flight)
            with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), data["corrections"]), encoding="utf-8") as f:
                data["corrections"] = json.load(f)
        data["model"] = sid
        data["clips"] = clips(dst)
        # v2.19.0: the creature's own sounds (tools/sounds/creature_sounds.py)
        snd = creature_sounds.sounds_for(spec.get("variant_of", sid))
        if snd:
            data["sounds"] = snd
        if sid == "dragon_de_jade":
            # v2.19.0: the breath leaves the mouth (bouche_fx) along axe_souffle_fx; the bite hits at the snap
            data["fx"] = {"souffle-vert": fx_samples(dst, "souffle-vert", "bouche_fx", "axe_souffle_fx"),
                          "morsure": fx_samples(dst, "morsure", "bouche_fx", "axe_souffle_fx")}
        for key in ("idle", "walk", "run", "death", "hurt"):
            if data.get(key) and data[key] not in data["clips"]:
                raise SystemExit(f"{sid}: no clip {data[key]} in {list(data['clips'])}")
        with open(os.path.join(RES, "behemothmoon_creatures", sid + ".json"), "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
        print(sid, len(data["clips"]), "clips", os.path.getsize(dst) // 1024, "KB")


if __name__ == "__main__":
    main()
