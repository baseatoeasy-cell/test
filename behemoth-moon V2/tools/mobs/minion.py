"""The Ravager Minion: a small golem of black stone flecked with glowing Behemoth violet (user's design)."""
import numpy as np

from modelkit import Cube, Part
from materials import CRYSTAL_HOT, rgb
from ravager import mirror

NAME = "behemoth_ravager_minion"
CLASS = "BehemothRavagerMinion"
TEX_W = 128

EYE = rgb("f2d6ff")
EYE_RIM = rgb("b56dff")
VEIN = rgb("9b4de8")
VEIN_HOT = rgb("d9a6ff")


def face_decal(face, col, glow, w, h):
    if face != "front":
        return
    # two big square eyes, white-hot in the middle with a violet rim, glowing
    for x0 in (2, w - 4):
        for dy in range(2):
            for dx in range(2):
                col[4 + dy, x0 + dx, :3] = EYE
                glow[4 + dy, x0 + dx] = [*EYE, 1.0]
        for (x, y) in ((x0 - 1, 4), (x0 - 1, 5), (x0 + 2, 4), (x0 + 2, 5), (x0, 6), (x0 + 1, 6)):
            if 0 <= x < w:
                col[y, x, :3] = EYE_RIM * 0.7
                glow[y, x] = [*EYE_RIM, 0.55]
        col[3, x0:x0 + 2, :3] *= 0.4      # heavy brow shadow
    # a dark mouth slit
    col[h - 2, 3:w - 3, :3] = rgb("0c0910")


def chest_decal(face, col, glow, w, h):
    if face != "front":
        return
    # glowing V-shaped vein running down to the belly, like the concept art
    cx = w // 2
    for i in range(h - 1):
        for x in (cx - 4 + i // 2, cx + 3 - i // 2):
            if 0 <= x < w and i < 8:
                col[i, x, :3] = VEIN
                glow[i, x] = [*VEIN, 0.9]
    for y in range(7, h):
        x = cx - (1 if y % 3 else 0)
        col[y, x, :3] = VEIN_HOT
        glow[y, x] = [*VEIN_HOT, 1.0]


def build():
    right_forearm = Part("right_forearm", (0, 7, 0), (-8, 0, 0), cubes=[
        Cube((-3, 0, -3), (6, 5, 6), "obsidian"),
        Cube((-3.5, 4, -3.5), (7, 6, 7), "obsidian_dense"),
    ])
    right_arm = Part("right_arm", (-8, -9.5, 0), (-8, 0, 6), cubes=[
        Cube((-4, -3, -3.5), (7, 6, 7), "obsidian"),
        Cube((-2.5, 3, -2.5), (5, 5, 5), "obsidian"),
    ], children=[right_forearm])
    head = Part("head", (0, -11, -1), cubes=[Cube((-5, -9, -5.5), (10, 9, 10), "obsidian", decal=face_decal)])
    body = Part("body", (0, -8, 0), (14, 0, 0), cubes=[
        Cube((-6, -11, -3.5), (12, 11, 7), "obsidian", decal=chest_decal),
    ], children=[head, right_arm, mirror(right_arm)])
    right_leg = Part("right_leg", (-3, -8, 0.5), cubes=[Cube((-2.5, 0, -2.5), (5, 8, 5), "obsidian")])
    return Part("body_root", (0, 24, 0), children=[body, right_leg, mirror(right_leg)])


S = "smooth"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 2.0, "loop": True, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (1.0, (3, 0, 0)), (2.0, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (1.0, (-3, 6, 0)), (2.0, (0, 0, 0)))},
        "right_arm": {"rot": kf((0, (0, 0, 0)), (1.0, (-4, 0, 3)), (2.0, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (1.0, (-4, 0, -3)), (2.0, (0, 0, 0)))},
    }},
    # quick, aggressive scuttle
    "WALK": {"length": 0.7, "loop": True, "bones": {
        "right_leg": {"rot": kf((0, (-34, 0, 0)), (0.35, (34, 0, 0)), (0.7, (-34, 0, 0)))},
        "left_leg": {"rot": kf((0, (34, 0, 0)), (0.35, (-34, 0, 0)), (0.7, (34, 0, 0)))},
        "right_arm": {"rot": kf((0, (28, 0, 0)), (0.35, (-30, 0, 0)), (0.7, (28, 0, 0)))},
        "left_arm": {"rot": kf((0, (-30, 0, 0)), (0.35, (28, 0, 0)), (0.7, (-30, 0, 0)))},
        "body": {"rot": kf((0, (0, -5, 4)), (0.35, (0, 5, -4)), (0.7, (0, -5, 4))),
                 "pos": kf((0, (0, 0, 0)), (0.175, (0, 0.8, 0)), (0.35, (0, 0, 0)), (0.525, (0, 0.8, 0)), (0.7, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 4, -3)), (0.35, (0, -4, 3)), (0.7, (0, 4, -3)))},
    }},
    # both fists hammer down fast (damage at 0.3 s)
    "ATTACK": {"length": 0.6, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, (0, 0, 0)), (0.18, (-150, 0, -10)), (0.3, (-35, 0, 0)), (0.6, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.18, (-150, 0, 10)), (0.3, (-35, 0, 0)), (0.6, (0, 0, 0)))},
        "body": {"rot": kf((0, (0, 0, 0)), (0.18, (-14, 0, 0)), (0.3, (22, 0, 0)), (0.6, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.18, (-12, 0, 0)), (0.3, (8, 0, 0)), (0.6, (0, 0, 0)))},
    }},
    # burst out of the Ravager / the ground: hunched, then springs up
    "EMERGE": {"length": 0.8, "loop": False, "bones": {
        "body": {"rot": kf((0, (55, 0, 0)), (0.45, (30, 0, 0)), (0.8, (0, 0, 0))),
                 "pos": kf((0, (0, -5, 0)), (0.45, (0, -2, 0)), (0.8, (0, 0, 0)))},
        "right_arm": {"rot": kf((0, (-40, 0, 25)), (0.45, (-20, 0, 40)), (0.8, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (-40, 0, -25)), (0.45, (-20, 0, -40)), (0.8, (0, 0, 0)))},
        "head": {"rot": kf((0, (-30, 0, 0)), (0.45, (-20, 0, 0)), (0.8, (0, 0, 0)))},
    }},
}

IMPACT = {"ATTACK": 0.3}

SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot += netHeadYaw * DEG * 0.8F;
        this.head.xRot += headPitch * DEG * 0.6F;
        this.animateWalk(WALK, limbSwing, limbSwingAmount, 2.0F, 2.5F);
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.attackState, ATTACK, ageInTicks);
        this.animate(entity.emergeState, EMERGE, ageInTicks);
"""
