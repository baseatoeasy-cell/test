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


PISTOL_AIM_JSON = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "thieves_tides",
                               "animmodels", "animations", "biped", "pistol_aim.json")


def _rotation_between(a, b):
    a = a / np.linalg.norm(a)
    b = b / np.linalg.norm(b)
    v = np.cross(a, b)
    c = float(np.dot(a, b))
    if np.linalg.norm(v) < 1e-9:
        return np.eye(3)
    k = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]])
    return np.eye(3) + k + k @ k * (1.0 / (1.0 + c))


def pistol_aim_animation(arm):
    """Writes the pistol aim animation (Epic Fight's idle with the right arm raised straight ahead) and returns its
    local pose. The upper arm turns about the shoulder so that the hand ends up level with it, straight in front."""
    src = json.load(open(os.path.join(ef.AM, "animations", "biped", "living", "idle.json")))
    local = ef.load_anim("biped/living/idle.json", 0.0)
    world = arm.world(local)
    parent = world[arm.parent["Arm_R"]]
    o = world["Arm_R"][:3, 3]
    h = world["Hand_R"][:3, 3]
    target = np.array([-0.06, 0.0, -1.0])           # straight ahead, a touch towards the centre line
    M = np.eye(4)
    M[:3, :3] = _rotation_between(h - o, target)
    W = pk.translate(*o) @ M @ pk.translate(*(-o))     # turn about the shoulder, in the world
    D = np.linalg.inv(parent) @ W @ parent             # the same turn expressed in the parent's frame
    for j in src["animation"]:
        if j["name"] == "Arm_R":
            j["transform"] = [[round(float(x), 6) for x in (D @ ef._m(t)).flatten()] for t in j["transform"]]
    os.makedirs(os.path.dirname(PISTOL_AIM_JSON), exist_ok=True)
    with open(PISTOL_AIM_JSON, "w") as f:
        json.dump(src, f, separators=(",", ":"))
    local["Arm_R"] = D @ local["Arm_R"]
    return local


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
    # aiming: our own Epic Fight animation (thieves_tides:biped/pistol_aim, registered in CannonClient): the resting
    # pose with the right arm raised straight out in front, a duellist's aim; the pistol in that fist, barrel ahead
    aim = arm.world(pistol_aim_animation(arm))
    # aiming: the pistol held out in both hands in front of the face (where the crossbow's front hand is), barrel
    # straight ahead and well visible, instead of tucked against the cheek like a crossbow stock
    T = pk.translate(*aim["Tool_R"][:3, 3]) @ gp.frame((0, 0, -1), (0, 1, 0)) @ pk.scale(0.65 / 16) @ pk.translate(*(-np.array(PISTOL_GRIP)))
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
    rows.append(ef.scene(PISTOL_AIM_JSON, p, out["_pistol_aiming_display"], out["flintlock_pistol"], views=views, arm=arm)[0])
    r, d, _ = ef.our_item("rum")
    rows.append(ef.scene("biped/living/walk.json", r, d, out["rum"], views=views, arm=arm)[0])
    rows.append(ef.scene("biped/living/idle.json", r, out["_rum_drinking_display"], out["rum"], views=views, arm=arm,
                         composite="biped/living/drink_mainhand.json", joints=ef.mask("right_arms"))[0])
    ef.sheet(rows, os.path.join(PREVIEW, "epicfight_items.png"))
