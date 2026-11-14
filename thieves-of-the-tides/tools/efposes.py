"""
Epic Fight item skins for the guns and the rum, solved with efkit on Epic Fight's own armature and animations
(never tuned by eye). Run by make_items.py; needs the Epic Fight jar unpacked in EF_DIR (see efkit). Without it the
last generated files are kept.

  musket : renderer "minecraft:ranged" with the crossbow's Tool_L correction (identity), so the crossbow-equivalent
           display puts it exactly where Epic Fight puts a crossbow: across the chest when held, at the shoulder when aimed.
  pistol : Epic Fight crossbow capability too (both hands forward when aiming), drawn in the right hand with a Tool_R
           correction solved in the aiming pose: barrel straight ahead past the hands, grip in the right fist.
  rum    : Tool_R correction solved in the idle pose: the bottle hangs from the fist by its neck. While a player drinks,
           the "drinking" model override switches to a display solved in Epic Fight's drinking pose (bottle tipped up,
           neck at the mouth, bottom up and out of the forearm).
"""
import json
import math
import os

import numpy as np

import efkit as ef
import gunpose as gp
import posekit as pk

PREVIEW = os.environ.get("TIDES_PREVIEW", "")
PISTOL_GRIP = (8, 7.6, 12.0)


def available():
    return os.path.isdir(os.path.join(ef.AM, "entity"))


def _pose(arm, base, composite=None, joints=None, frame=0.5):
    local = ef.load_anim(base, frame)
    if composite:
        local.update({k: v for k, v in ef.load_anim(composite, frame).items() if k in joints})
    return arm.world(local)


def solve():
    arm = ef.Armature()
    out = {}
    # musket: same correction as Epic Fight's own crossbow skin
    out["musket"] = {"renderer": "minecraft:ranged", "force_vanilla_first_person": True, "transforms": {"offhand": {"Tool_L": {}}}}
    # pistol: held in the idle pose like a real pistol (grip in the fist, barrel forward and a little down). The hand
    # turns completely when aiming (crossbow aim: both arms forward), so while a player aims the "aiming" model override
    # switches to a display solved in that pose: barrel straight ahead, grip in the right fist.
    _, pdisp, _ = ef.our_item("flintlock_pistol")
    idle = _pose(arm, "biped/living/idle.json")
    # at rest the barrel points at the ground along the hanging forearm, the top of the pistol facing forward:
    # that hold stays right whatever way the hand is turned around the forearm (Epic Fight's resting poses differ)
    fwd = np.array([0.0, -1.0, -0.12])
    fwd /= np.linalg.norm(fwd)
    up = np.array([0.0, 0.0, -1.0]) - fwd * fwd[2]
    up /= np.linalg.norm(up)
    C = ef.solve_correction(idle, "Tool_R", pdisp, PISTOL_GRIP, idle["Tool_R"][:3, 3], fwd, up, 0.65)
    out["flintlock_pistol"] = {"renderer": "minecraft:base", "force_vanilla_first_person": True,
                               "transforms": {"mainhand": {"Tool_R": ef.decompose_skin(C)}}}
    C = ef.skin_correction(out["flintlock_pistol"], "mainhand", "Tool_R")
    aim = _pose(arm, "biped/combat/crossbow_aim_mid.json")
    # aiming: the pistol held out in both hands in front of the face (where the crossbow's front hand is), barrel
    # straight ahead and well visible, instead of tucked against the cheek like a crossbow stock
    grip = np.array([0.09, 1.40, -0.60])
    T = pk.translate(*grip) @ gp.frame((0, 0, -1), (0, 1, 0)) @ pk.scale(0.65 / 16) @ pk.translate(*(-np.array(PISTOL_GRIP)))
    D = np.linalg.inv(C) @ np.linalg.inv(aim["Tool_R"]) @ T @ np.linalg.inv(pk.item_base())
    out["_pistol_aiming_display"] = gp.to_item_transform(D)
    # rum: idle pose, hanging from the fist by the neck, label to the front
    _, rdisp, _ = ef.our_item("rum")
    idle = _pose(arm, "biped/living/idle.json")
    C = ef.solve_correction(idle, "Tool_R", rdisp, (8, 11.0, 8), idle["Tool_R"][:3, 3], (0, 0, -1), (0, 1, 0), gp.RUM_SIZE)
    rum_entry = ef.decompose_skin(C)
    out["rum"] = {"renderer": "minecraft:base", "transforms": {"mainhand": {"Tool_R": rum_entry}}}
    # rum while drinking (display of the "drinking" override): bottom up, forward and outward, neck in the fist
    C = ef.skin_correction(out["rum"], "mainhand", "Tool_R")
    drink = _pose(arm, "biped/living/idle.json", "biped/living/drink_mainhand.json", ef.mask("right_arms"))
    hand = drink["Tool_R"][:3, 3]
    axis = np.array([0.25, 0.75, -0.6])
    axis /= np.linalg.norm(axis)
    up = -axis
    fwd = np.cross(np.array([1.0, 0, 0]), up)
    fwd /= np.linalg.norm(fwd)
    T = pk.translate(*hand) @ gp.frame(fwd, up) @ pk.scale(gp.RUM_SIZE / 16) @ pk.translate(-8, -11.0, -8)
    D = np.linalg.inv(C) @ np.linalg.inv(drink["Tool_R"]) @ T @ np.linalg.inv(pk.item_base())
    out["_rum_drinking_display"] = gp.to_item_transform(D)
    if PREVIEW:
        _previews(arm, out)
    return out


def _previews(arm, out):
    views = ((3.0, 1.6, 2.4), (-3.0, 1.5, 1.8), (0.4, 1.4, -3.4), (2.8, 1.6, -1.2))
    rows = []
    m, d, _ = ef.our_item("musket")
    for a in ("biped/living/hold_crossbow.json", "biped/combat/crossbow_aim_mid.json"):
        rows.append(ef.scene(a, m, d, out["musket"], views=views, arm=arm)[0])
    p, d, _ = ef.our_item("flintlock_pistol")
    rows.append(ef.scene("biped/living/idle.json", p, d, out["flintlock_pistol"], views=views, arm=arm)[0])
    rows.append(ef.scene("biped/living/walk.json", p, d, out["flintlock_pistol"], views=views, arm=arm)[0])
    rows.append(ef.scene("biped/combat/crossbow_aim_mid.json", p, out["_pistol_aiming_display"], out["flintlock_pistol"], views=views, arm=arm)[0])
    r, d, _ = ef.our_item("rum")
    rows.append(ef.scene("biped/living/walk.json", r, d, out["rum"], views=views, arm=arm)[0])
    rows.append(ef.scene("biped/living/idle.json", r, out["_rum_drinking_display"], out["rum"], views=views, arm=arm,
                         composite="biped/living/drink_mainhand.json", joints=ef.mask("right_arms"))[0])
    ef.sheet(rows, os.path.join(PREVIEW, "epicfight_items.png"))
