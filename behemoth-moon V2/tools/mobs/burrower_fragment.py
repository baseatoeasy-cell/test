"""The Burrower Fragment: a living chunk of a dead Burrower. A lumpy broken block of its plum stone and packed earth,
one of its ridge shards still stuck in it, two mismatched glowing eyes and a crystal-toothed maw, scuttling on four
splayed crab legs tipped with crystal."""
from modelkit import Cube, Part
from ravager import mirror, spike
import burrower  # noqa: F401  (registers the burrow_* materials)
from burrower import EYE, EYE_RIM
from materials import rgb

NAME = "behemoth_burrower_fragment"
CLASS = "BehemothBurrowerFragment"
TEX_W = 64


def face(face, col, glow, w, h):
    if face != "front":
        return
    # mismatched eyes: a big 2x2 one and a small one, as if the chunk broke off around them
    for (x, y) in ((1, 0), (2, 0), (1, 1), (2, 1)):
        c = EYE if (x, y) == (2, 0) else EYE_RIM
        col[y, x, :3] = c
        glow[y, x] = [*c, 1.0]
    col[0, w - 2, :3] = EYE
    glow[0, w - 2] = [*EYE, 1.0]
    # a dark maw
    col[h - 1, 1:w - 1, :3] = rgb("0e0a12")


def build():
    leg = lambda name, pivot, rot: Part(name, pivot, rot, cubes=[
        Cube((-1, -0.5, -1), (2, 4, 2), "burrow_dark"),
        Cube((-0.5, 3, -1.5), (1, 2, 1), "claw"),
    ])
    front_right = leg("front_right_leg", (-3.2, -1.5, -2), (0, 0, 35))
    hind_right = leg("hind_right_leg", (-3.2, -1.5, 2), (0, 0, 35))
    jaw = Part("jaw", (0, 1.5, 0), cubes=[
        Cube((-2.5, 0, -2), (5, 1, 2), "burrow_dark"),
        Cube((-2, -1, -1.8), (1, 1, 1), "claw"),
        Cube((1, -1, -1.8), (1, 1, 1), "claw"),
    ])
    head = Part("head", (0, -1.5, -3.5), cubes=[Cube((-3, -1.5, -1), (6, 3, 1), "burrow_stone", decal=face)], children=[jaw])
    body = Part("body", (0, -4.5, 0), cubes=[
        Cube((-3.5, -3, -3.5), (7, 5, 7), "burrow_stone"),
        Cube((-2.5, -4.5, -1.5), (5, 2, 4), "burrow_dark"),
        Cube((1.5, -2.5, 1), (3, 3, 3), "burrow_stone"),
        Cube((-4.2, -1.5, -0.5), (2, 2, 3), "burrow_belly"),
    ], children=[
        head, front_right, mirror(front_right), hind_right, mirror(hind_right),
        spike("shard", (-0.5, -4.2, 0.5), (-22, 0, -12), 2, 7),
        spike("shard_small", (1.8, -3.5, -1.5), (-10, 0, 30), 1, 4),
        spike("shard_back", (-1.5, -2.5, 3), (-55, 0, -20), 1, 3),
    ])
    return Part("body_root", (0, 24, 0), children=[body])


S = "smooth"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 1.6, "loop": True, "bones": {
        "body": {"pos": kf((0, (0, 0, 0)), (0.8, (0, 0.4, 0)), (1.6, (0, 0, 0))),
                 "rot": kf((0, (0, 0, 0)), (0.8, (0, 0, 3)), (1.6, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.4, (12, 0, 0)), (0.6, (0, 0, 0)), (1.6, (0, 0, 0)))},
    }},
    # frantic crab scuttle
    "WALK": {"length": 0.3, "loop": True, "bones": {
        "front_right_leg": {"rot": kf((0, (-35, 0, 35)), (0.15, (35, 0, 25)), (0.3, (-35, 0, 35)))},
        "hind_left_leg": {"rot": kf((0, (-35, 0, -35)), (0.15, (35, 0, -25)), (0.3, (-35, 0, -35)))},
        "front_left_leg": {"rot": kf((0, (35, 0, -25)), (0.15, (-35, 0, -35)), (0.3, (35, 0, -25)))},
        "hind_right_leg": {"rot": kf((0, (35, 0, 25)), (0.15, (-35, 0, 35)), (0.3, (35, 0, 25)))},
        "body": {"rot": kf((0, (0, 0, -4)), (0.15, (0, 0, 4)), (0.3, (0, 0, -4))),
                 "pos": kf((0, (0, 0, 0)), (0.075, (0, 0.6, 0)), (0.15, (0, 0, 0)), (0.225, (0, 0.6, 0)), (0.3, (0, 0, 0)))},
    }},
    # a lunging bite (damage at 0.2 s)
    "ATTACK": {"length": 0.4, "loop": False, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (0.1, (-20, 0, 0)), (0.2, (18, 0, 0)), (0.4, (0, 0, 0))),
                 "pos": kf((0, (0, 0, 0)), (0.1, (0, 0, 1)), (0.2, (0, 0, -2)), (0.4, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.1, (40, 0, 0)), (0.2, (0, 0, 0)), (0.4, (0, 0, 0)))},
    }},
    # breaking off the dead Burrower: tumbles, then rights itself
    "EMERGE": {"length": 0.7, "loop": False, "bones": {
        "body": {"rot": kf((0, (0, 0, 120)), (0.35, (0, 0, -20)), (0.7, (0, 0, 0))),
                 "pos": kf((0, (0, 3, 0)), (0.35, (0, 0, 0)), (0.7, (0, 0, 0)))},
    }},
}

SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot += netHeadYaw * DEG * 0.3F;
        this.animateWalk(WALK, limbSwing, limbSwingAmount, 2.5F, 2.5F);
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.attackState, ATTACK, ageInTicks);
        this.animate(entity.emergeState, EMERGE, ageInTicks);
"""
