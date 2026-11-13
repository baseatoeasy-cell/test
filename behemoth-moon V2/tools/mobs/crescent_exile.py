"""A Crescent exile, the explorer: one of the People of the Crescent who left Behemoon to flee the war, wandering the
worlds with a sorcerer and a wheelbarrow full of camp gear. Same people as the Emissary's explorers, but worn by the
road: a dusty, patched violet mantle, a frayed hood, a small pack with a hanging astral lantern, and a crescent sabre
of moon-silver whose edge glows violet - he does not want trouble, but those who come from the endgame moon know how to
fight. He pulls the wheelbarrow with his left hand."""
import numpy as np

import crescent_explorer as ce  # noqa: F401  (registers the cr_* materials)
from modelkit import Cube, Part
from materials import MATERIALS, finish, face_light, smooth_noise, rgb
from ravager import spike

NAME = "crescent_exile"
CLASS = "CrescentExile"
TEX_W = 128

DUST_DARK, DUST, DUST_LIGHT = rgb("231a33"), rgb("4a3a5e"), rgb("75628f")
PATCH = rgb("5e4a3a")
SILVER_DARK, SILVER, SILVER_LIGHT = rgb("6a6f88"), rgb("b9bfd8"), rgb("f1f3ff")
EDGE = rgb("c58cff")


def dusty(face, w, h, cube, rng, stars=0.025, patches=True):
    x = np.arange(w)[None, :]
    folds = 0.5 + 0.5 * np.sin(x * 1.1 + rng.random() * 6.0)
    t = np.clip(folds * 0.45 + smooth_noise(rng, h, w, 2.2) * 0.55, 0, 1)
    col = DUST_DARK * (1 - t[..., None]) + DUST_LIGHT * t[..., None]
    col = col * 0.6 + DUST * 0.4
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if patches and face in ("front", "back", "left", "right") and w >= 4 and h >= 5 and rng.random() < 0.7:
        py, px = int(rng.integers(0, h - 3)), int(rng.integers(0, w - 2))
        col[py:py + 3, px:px + 2] = PATCH * face_light(face, 3, 2)[..., None]
        col[py, px] = PATCH * 0.6
    if face != "bottom":
        for (yy, xx) in zip(*np.nonzero(rng.random((h, w)) < stars)):
            col[yy, xx] = ce.STAR
            glow[yy, xx] = 0.6
    return finish(col, glow, ce.STAR)


def dusty_ragged(face, w, h, cube, rng):
    rgba, g = dusty(face, w, h, cube, rng)
    if face in ("front", "back", "left", "right") and h > 4:
        for xx in range(w):
            cut = int(rng.integers(0, 3))
            if cut:
                rgba[h - cut:, xx, 3] = 0
                g[h - cut:, xx] = 0
    return rgba, g


def dusty_hood(face, w, h, cube, rng):
    rgba, g = dusty(face, w, h, cube, rng, stars=0.02, patches=False)
    if face == "front":
        rgba[1:, 1:-1, 3] = 0
        g[1:, 1:-1] = 0
    elif face == "bottom":
        rgba[..., 3] = 0
        g[...] = 0
    return rgba, g


def blade(face, w, h, cube, rng):
    """Moon-silver, with a violet glowing edge along the bottom."""
    n = smooth_noise(rng, h, w, 1.2)
    col = SILVER_DARK * (1 - n[..., None]) + SILVER_LIGHT * n[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if face == "bottom":
        col[:] = EDGE
        glow[:] = 1.0
    elif face in ("left", "right") and h >= 2:
        col[h - 1, :] = EDGE
        glow[h - 1, :] = 1.0
    return finish(col, glow, EDGE)


MATERIALS.update({"ex_cloak": dusty, "ex_cloak_ragged": dusty_ragged, "ex_hood": dusty_hood, "ex_blade": blade})


def build():
    sabre = Part("sabre", (-0.5, 10.5, 0), (-20, 0, 0), cubes=[
        Cube((-0.5, -0.5, -1), (1, 1, 3), "cr_leather"),          # grip, in the fist
        Cube((-1.5, -1, -2), (3, 2, 1), "cr_brass"),               # guard
        Cube((-0.5, -1, -8), (1, 2, 6), "ex_blade", inflate=-0.25),
        Cube((-0.5, -1.6, -12), (1, 2, 4), "ex_blade", inflate=-0.25),   # the curve rises toward the tip
        Cube((-0.5, -2.2, -14.5), (1, 1, 3), "ex_blade", inflate=-0.2),
    ])
    right_arm = Part("right_arm", (-5, -11, 0), (-10, 0, 0), cubes=[
        Cube((-2, -1, -2), (3, 12, 4), "ex_cloak"),
        Cube((-2.2, 8, -2.2), (3, 4, 4), "cr_leather"),
    ], children=[sabre])
    left_arm = Part("left_arm", (5, -11, 0), cubes=[
        Cube((-1, -1, -2), (3, 12, 4), "ex_cloak"),
        Cube((-1.2, 8, -2.2), (3, 4, 4), "cr_leather"),
    ])
    head = Part("head", (0, -12, 0), cubes=[
        Cube((-4, -8, -4), (8, 8, 8), "cr_skin", decal=ce.face),
        Cube((-4.5, -8.5, -4.5), (9, 9, 9), "ex_hood"),
    ], children=[spike("hood_point", (0, -7.5, 3.5), (-65, 0, 0), 2, 4, "ex_cloak")])
    lantern = Part("lantern", (3, -5, 3), (0, 0, 0), cubes=[
        Cube((-0.5, 0, -0.5), (1, 2, 1), "cr_brass"),
        Cube((-1.5, 2, -1.5), (3, 3, 3), "cr_cage"),
        Cube((-1, 2.5, -1), (2, 2, 2), "cr_orb"),
        Cube((-2, 5, -2), (4, 1, 4), "cr_brass"),
    ])
    pack = Part("pack", (0, -6, 2.5), cubes=[
        Cube((-3, -4, 0), (6, 6, 3), "cr_leather"),
        Cube((-3.5, -6, 0.5), (7, 2, 2), "cr_bedroll"),
    ], children=[lantern])
    # at rest the sabre sleeps in its scabbard on the left hip (the hands are on the wheelbarrow's handles)
    scabbard = Part("scabbard", (4.6, -3, 0), (35, 0, 0), cubes=[
        Cube((-0.5, 0, -1), (1, 12, 2), "cr_leather"),
        Cube((-0.6, 10, -1.1), (1, 2, 2), "cr_brass", inflate=0.1),
    ], children=[Part("sheathed_hilt", (0, 0, 0), cubes=[
        Cube((-1.5, -1, -1), (3, 1, 2), "cr_brass"),
        Cube((-0.5, -4, -0.5), (1, 3, 1), "cr_leather"),
        Cube((-0.5, -5, -0.5), (1, 1, 1), "cr_brass", inflate=0.15),
    ])])
    body = Part("body", (0, -12, 0), cubes=[
        Cube((-4, -12, -2), (8, 12, 4), "cr_tunic"),
        Cube((-5, -12.5, -2.5), (10, 4, 5), "ex_cloak"),
        Cube((-4.5, -12.2, -2.6), (9, 2, 5), "cr_scarf"),
        Cube((-4.5, -1, -2.5), (9, 6, 5), "ex_cloak_ragged"),
    ], children=[head, left_arm, right_arm, pack, scabbard])
    right_leg = Part("right_leg", (-2, -12, 0), cubes=[Cube((-2, 0, -2), (4, 12, 4), "cr_leather")])
    left_leg = Part("left_leg", (2, -12, 0), cubes=[Cube((-2, 0, -2), (4, 12, 4), "cr_leather")])
    return Part("body_root", (0, 24, 0), children=[body, right_leg, left_leg])


S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


GUARD_R = (-55, 15, 0)
GUARD_L = (-25, -15, -12)
GUARD_BODY = (6, -18, 0)


ANIMS = {
    "IDLE": {"length": 5.0, "loop": True, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (2.5, (1.5, 0, 0)), (5, (0, 0, 0)))},
        "lantern": {"rot": kf((0, (0, 0, 8)), (2.5, (0, 0, -8)), (5, (0, 0, 8)))},
    }},
    "WALK": {"length": 1.0, "loop": True, "bones": {
        "right_leg": {"rot": kf((0, (30, 0, 0)), (0.5, (-30, 0, 0)), (1.0, (30, 0, 0)))},
        "left_leg": {"rot": kf((0, (-30, 0, 0)), (0.5, (30, 0, 0)), (1.0, (-30, 0, 0)))},
        "right_arm": {"rot": kf((0, (-20, 0, 0)), (0.5, (15, 0, 0)), (1.0, (-20, 0, 0)))},
        "left_arm": {"rot": kf((0, (20, 0, 0)), (0.5, (-20, 0, 0)), (1.0, (20, 0, 0)))},
        "lantern": {"rot": kf((0, (15, 0, 0)), (0.5, (-15, 0, 0)), (1.0, (15, 0, 0)))},
    }},
    # walking with the hands busy (on the handles, or on the sabre): only the legs move
    "WALK_LEGS": {"length": 1.0, "loop": True, "bones": {
        "right_leg": {"rot": kf((0, (28, 0, 0)), (0.5, (-28, 0, 0)), (1.0, (28, 0, 0)))},
        "left_leg": {"rot": kf((0, (-28, 0, 0)), (0.5, (28, 0, 0)), (1.0, (-28, 0, 0)))},
        "lantern": {"rot": kf((0, (12, 0, 0)), (0.5, (-12, 0, 0)), (1.0, (12, 0, 0)))},
    }},
    # pulling the wheelbarrow: both hands behind him on the handles, leaning into the load
    "PULL": {"length": 1.0, "loop": True, "bones": {
        "right_arm": {"rot": kf((0, (14, 0, 6)), (0.5, (16, 0, 6)), (1.0, (14, 0, 6)))},
        "left_arm": {"rot": kf((0, (14, 0, -6)), (0.5, (16, 0, -6)), (1.0, (14, 0, -6)))},
        "body": {"rot": kf((0, (8, 0, 0)), (0.5, (9, 0, 0)), (1.0, (8, 0, 0)))},
        "head": {"rot": kf((0, (-8, 0, 0)), (1.0, (-8, 0, 0)))},
    }},
    # sabre drawn: side-on stance, blade forward, free hand open for balance
    "GUARD": {"length": 2.0, "loop": True, "bones": {
        "right_arm": {"rot": kf((0, GUARD_R), (1.0, (-60, 18, 0)), (2.0, GUARD_R))},
        "left_arm": {"rot": kf((0, GUARD_L), (1.0, (-28, -15, -14)), (2.0, GUARD_L))},
        "body": {"rot": kf((0, GUARD_BODY), (1.0, (8, -18, 0)), (2.0, GUARD_BODY))},
        "sabre": {"rot": kf((0, (40, 0, 0)), (2.0, (40, 0, 0)))},
        "right_leg": {"rot": kf((0, (-18, 0, 4)), (2.0, (-18, 0, 4)))},
        "left_leg": {"rot": kf((0, (16, 0, -4)), (2.0, (16, 0, -4)))},
    }},
    # 1: a diagonal cut from high over the right shoulder down across the body
    "ATTACK_A": {"length": 0.75, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, GUARD_R), (0.25, (-175, -25, 25)), (0.38, (-35, 45, -25)), (0.5, (0, 55, -15)), (0.75, GUARD_R))},
        "sabre": {"rot": kf((0, (40, 0, 0)), (0.25, (20, 0, 0)), (0.38, (70, 0, 0)), (0.75, (40, 0, 0)))},
        "body": {"rot": kf((0, GUARD_BODY), (0.25, (-8, 30, 0)), (0.38, (16, -30, 0)), (0.5, (14, -34, 0)), (0.75, GUARD_BODY))},
        "left_arm": {"rot": kf((0, GUARD_L), (0.25, (-60, -10, -30)), (0.38, (20, 0, -20)), (0.75, GUARD_L))},
        "right_leg": {"rot": kf((0, (-18, 0, 4)), (0.38, (-32, 0, 4)), (0.75, (-18, 0, 4)))},
        "left_leg": {"rot": kf((0, (16, 0, -4)), (0.38, (28, 0, -4)), (0.75, (16, 0, -4)))},
    }},
    # 2: a horizontal sweep from right to left
    "ATTACK_B": {"length": 0.7, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, GUARD_R), (0.22, (-95, -75, 0)), (0.36, (-90, 65, 0)), (0.48, (-80, 80, 0)), (0.7, GUARD_R))},
        "sabre": {"rot": kf((0, (40, 0, 0)), (0.22, (85, 0, 0)), (0.36, (90, 0, 0)), (0.7, (40, 0, 0)))},
        "body": {"rot": kf((0, GUARD_BODY), (0.22, (4, 40, 0)), (0.36, (8, -40, 0)), (0.48, (8, -45, 0)), (0.7, GUARD_BODY))},
        "left_arm": {"rot": kf((0, GUARD_L), (0.22, (-40, -30, -40)), (0.36, (-10, 20, -50)), (0.7, GUARD_L))},
    }},
    # 3: a lunging thrust
    "ATTACK_C": {"length": 0.65, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, GUARD_R), (0.2, (-55, 0, 0)), (0.3, (-95, -8, 0)), (0.42, (-92, -8, 0)), (0.65, GUARD_R))},
        "sabre": {"rot": kf((0, (40, 0, 0)), (0.2, (80, 0, 0)), (0.3, (92, 0, 0)), (0.65, (40, 0, 0)))},
        "body": {"rot": kf((0, GUARD_BODY), (0.2, (-6, 22, 0)), (0.3, (20, -8, 0)), (0.42, (20, -8, 0)), (0.65, GUARD_BODY)),
                 "pos": kf((0, (0, 0, 0)), (0.3, (0, 1.5, -3)), (0.42, (0, 1.5, -3)), (0.65, (0, 0, 0)))},
        "right_leg": {"rot": kf((0, (-18, 0, 4)), (0.3, (-45, 0, 4)), (0.42, (-45, 0, 4)), (0.65, (-18, 0, 4)))},
        "left_leg": {"rot": kf((0, (16, 0, -4)), (0.3, (35, 0, -4)), (0.42, (35, 0, -4)), (0.65, (16, 0, -4)))},
        "left_arm": {"rot": kf((0, GUARD_L), (0.3, (35, 0, -25)), (0.65, GUARD_L))},
    }},
    # the leap: sabre raised overhead, knees drawn up
    "LEAP": {"length": 0.8, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, GUARD_R), (0.15, (-170, 0, 15)), (0.6, (-170, 0, 15)), (0.8, GUARD_R))},
        "sabre": {"rot": kf((0, (40, 0, 0)), (0.15, (10, 0, 0)), (0.8, (40, 0, 0)))},
        "left_arm": {"rot": kf((0, GUARD_L), (0.15, (-40, 0, -50)), (0.6, (-40, 0, -50)), (0.8, GUARD_L))},
        "body": {"rot": kf((0, GUARD_BODY), (0.15, (22, 0, 0)), (0.6, (22, 0, 0)), (0.8, GUARD_BODY))},
        "right_leg": {"rot": kf((0, (-18, 0, 4)), (0.15, (-60, 0, 0)), (0.6, (-60, 0, 0)), (0.8, (-18, 0, 4)))},
        "left_leg": {"rot": kf((0, (16, 0, -4)), (0.15, (20, 0, 0)), (0.6, (20, 0, 0)), (0.8, (16, 0, -4)))},
    }},
    "GREET": {"length": 1.6, "loop": False, "bones": {
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.4, (-160, 0, -12)), (0.8, (-150, 0, -22)), (1.2, (-160, 0, -12)), (1.6, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.4, (-8, 0, 0)), (1.2, (-8, 0, 0)), (1.6, (0, 0, 0)))},
    }},
    "TALK": {"length": 2.0, "loop": False, "bones": {
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.4, (-50, -20, 0)), (1.0, (-40, -10, 0)), (1.6, (-50, -20, 0)), (2.0, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.5, (0, 0, 6)), (1.5, (0, 0, -4)), (2.0, (0, 0, 0)))},
    }},
}

SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        boolean armed = entity.isArmed();
        this.getAnyDescendantWithName("sabre").ifPresent(p -> p.visible = armed);
        this.getAnyDescendantWithName("sheathed_hilt").ifPresent(p -> p.visible = !armed);
        this.head.yRot += netHeadYaw * DEG;
        this.head.xRot += headPitch * DEG;
        this.animateWalk(armed || entity.isPulling() ? WALK_LEGS : WALK, limbSwing, limbSwingAmount, armed ? 2.6F : 2.0F, 2.5F);
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.pullState, PULL, ageInTicks);
        this.animate(entity.guardState, GUARD, ageInTicks);
        this.animate(entity.attackAState, ATTACK_A, ageInTicks);
        this.animate(entity.attackBState, ATTACK_B, ageInTicks);
        this.animate(entity.attackCState, ATTACK_C, ageInTicks);
        this.animate(entity.leapState, LEAP, ageInTicks);
        this.animate(entity.greetState, GREET, ageInTicks);
        this.animate(entity.talkState, TALK, ageInTicks);
"""
