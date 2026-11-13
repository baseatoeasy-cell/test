"""A Crescent exile, the sorcerer: an old astral mage of the People of the Crescent, sent with the explorer to find a new
land. A long midnight robe down to the ankles with an embroidered brass band down the front and a hem of little stars;
a true mage's hat - wide brim, tall crown that bends back toward its tip, brass band with a crescent buckle and a violet
gem; a pale lavender face with long silver hair and beard and glowing eyes; a staff of dark star-wood topped with a
brass crescent that cradles a violet orb; three rune-stones of astral light circling around him."""
import numpy as np

import crescent_explorer as ce  # noqa: F401  (registers the cr_* materials)
from modelkit import Cube, Part
from materials import MATERIALS, finish, face_light, smooth_noise, rgb
from ravager import spike

NAME = "crescent_sorcerer"
CLASS = "CrescentSorcerer"
TEX_W = 128

ROBE_DARK, ROBE, ROBE_LIGHT = rgb("0f0a24"), rgb("23184a"), rgb("3e2c7a")
STAR, STAR_HOT = rgb("cdb8ff"), rgb("ffffff")
BEARD_DARK, BEARD = rgb("8e8aa6"), rgb("e4e1f2")
WOOD_DARK, WOOD = rgb("1c1428"), rgb("3a2b4a")
RUNE = rgb("b77bff")


HAT_DARK, HAT, HAT_LIGHT = rgb("160f33"), rgb("2c1f5e"), rgb("46348c")


def robe(face, w, h, cube, rng, band=True):
    """Midnight robe: deep folds, a brass-embroidered band down the front, a hem of little stars (all regular)."""
    x = np.arange(w)[None, :]
    folds = 0.5 + 0.5 * np.sin(x * 1.4 + 0.8)
    t = np.clip(folds * 0.6 + smooth_noise(rng, h, w, 2.5) * 0.4, 0, 1)
    col = ROBE_DARK * (1 - t[..., None]) + ROBE_LIGHT * t[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if band and face == "front" and w >= 6 and h >= 6:
        c = w // 2
        col[:, c - 1:c + 1] = ce.BRASS_DARK * face_light(face, h, 2)[..., None]
        col[1::3, c - 1:c + 1] = ce.BRASS
    if face in ("front", "back", "left", "right") and h >= 6:
        col[h - 1, :] = ce.BRASS_DARK
        col[h - 2, :] = col[h - 2, :] * 0.5 + ce.BRASS * 0.5
        col[h - 4, 1::3] = ce.BRASS_LIGHT    # a discreet stitched line above the hem
    return finish(col, glow, STAR)


def robe_plain(face, w, h, cube, rng):
    return robe(face, w, h, cube, rng, band=False)


def hat(face, w, h, cube, rng):
    """Felt of deep violet, smooth, lighter on top, a slightly darker edge."""
    n = smooth_noise(rng, h, w, 1.8)
    col = HAT_DARK * (1 - n[..., None]) * 0.4 + HAT * 0.45 + HAT_LIGHT * n[..., None] * 0.15
    col *= face_light(face, h, w)[..., None]
    if face == "top":
        col *= 1.12
    elif face in ("front", "back", "left", "right") and h >= 2:
        col[h - 1, :] *= 0.8
    return finish(col)


def beard(face, w, h, cube, rng):
    """Long silver hair: vertical strands, darker at the roots, no speckle."""
    x = np.arange(w)
    strands = np.where(x % 2 == 0, 1.0, 0.82)[None, :] * np.ones((h, 1))
    y = np.linspace(0.85, 1.0, h)[:, None]
    col = BEARD[None, None, :] * (strands * y)[..., None]
    col = col * 0.85 + BEARD_DARK * 0.15
    col *= face_light(face, h, w)[..., None]
    return finish(col)


def wood(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.5)
    col = WOOD_DARK * (1 - n[..., None]) + WOOD * n[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if face in ("front", "back", "left", "right"):
        for yy in range(1, h, 5):
            col[yy, :] = RUNE
            glow[yy, :] = 0.7
    return finish(col, glow, RUNE)


def rune(face, w, h, cube, rng):
    t = np.clip(smooth_noise(rng, h, w, 1.0), 0, 1)
    col = RUNE * (1 - t[..., None]) + STAR_HOT * t[..., None]
    return finish(col, np.full((h, w), 1.0), col)


MATERIALS.update({"so_robe": robe, "so_robe_plain": robe_plain, "so_hat": hat, "so_beard": beard, "so_wood": wood, "so_rune": rune})


def face(face_name, col, glow, w, h):
    if face_name != "front":
        return
    col[0:2, :, :3] *= 0.4
    for x0 in (1, w - 3):
        col[3, x0:x0 + 2, :3] = ce.EYE
        glow[3, x0:x0 + 2] = [*ce.EYE_RIM, 1.0]


def build():
    staff = Part("staff", (-0.5, 10.5, -0.5), (30, 0, 0), cubes=[
        Cube((-1, -24, -1), (2, 38, 2), "so_wood"),
        Cube((-1.5, -25, -1.5), (3, 2, 3), "cr_brass"),
        Cube((-1.5, -31, -1.5), (3, 3, 3), "cr_orb"),
    ], children=[
        spike("staff_horn_right", (-1.5, -25, 0), (0, 0, -35), 1, 7, "cr_brass"),
        spike("staff_horn_left", (1.5, -25, 0), (0, 0, 35), 1, 7, "cr_brass"),
    ])
    right_arm = Part("right_arm", (-5, -11, 0), (-30, 0, 0), cubes=[
        Cube((-2, -1, -2), (3, 12, 4), "so_robe_plain"),
        Cube((-2.5, 6, -2.5), (4, 4, 5), "so_robe"),          # wide sleeve
        Cube((-1.5, 10, -1.5), (2, 2, 3), "cr_skin"),
    ], children=[staff])
    left_arm = Part("left_arm", (5, -11, 0), cubes=[
        Cube((-1, -1, -2), (3, 12, 4), "so_robe_plain"),
        Cube((-1.5, 6, -2.5), (4, 4, 5), "so_robe"),
        Cube((-0.5, 10, -1.5), (2, 2, 3), "cr_skin"),
    ])
    # the mage's hat: a wide brim, a crown in four tiers that bends back toward its tip, a brass band with a crescent
    hat_tip = Part("hat_tip", (0, -2.5, 0), (-30, 0, 0), cubes=[Cube((-0.5, -2, -0.5), (1, 2, 1), "so_hat", inflate=0.1)])
    hat_top = Part("hat_top", (0, -3, 0), (-20, 0, 0), cubes=[Cube((-1.5, -3, -1.5), (3, 3, 3), "so_hat")], children=[hat_tip])
    hat_mid = Part("hat_mid", (0, -3, 0), (-12, 0, 0), cubes=[Cube((-2.5, -3, -2.5), (5, 3, 5), "so_hat")], children=[hat_top])
    hat_crown = Part("hat_crown", (0, -4, 0), (-6, 0, 0), cubes=[Cube((-3.5, -3, -3.5), (7, 3, 7), "so_hat")], children=[hat_mid])
    hat = Part("hat", (0, -8, 0), (-4, 0, 0), cubes=[
        Cube((-7, -1, -7), (14, 1, 14), "so_hat"),                # brim
        Cube((-4.5, -4, -4.5), (9, 3, 9), "so_hat"),              # base of the crown
        Cube((-4.5, -2.2, -4.5), (9, 1, 9), "cr_brass", inflate=0.15),   # band
        Cube((-1, -3.4, -5.3), (2, 2, 1), "cr_orb"),               # the gem of the buckle
    ], children=[
        hat_crown,
        spike("buckle_horn_right", (-1.2, -2.6, -5), (0, 0, -35), 1, 2, "cr_brass"),
        spike("buckle_horn_left", (1.2, -2.6, -5), (0, 0, 35), 1, 2, "cr_brass"),
    ])
    head = Part("head", (0, -12, 0), cubes=[
        Cube((-4, -8, -4), (8, 8, 8), "cr_skin", decal=face),
        Cube((-4.5, -7, 0.5), (9, 8, 4), "so_beard"),             # long silver hair at the back
        Cube((-4.5, -7, -3.5), (1, 6, 4), "so_beard"),             # and at the sides
        Cube((3.5, -7, -3.5), (1, 6, 4), "so_beard"),
        Cube((-3, -3, -4.6), (6, 4, 1), "so_beard"),
        Cube((-2.5, 1, -4.4), (5, 4, 1), "so_beard"),
        Cube((-1.5, 5, -4.2), (3, 3, 1), "so_beard"),
    ], children=[hat])
    collar = Part("collar", (0, -12, 0), cubes=[Cube((-5.5, -1, -3), (11, 3, 6), "so_robe")])
    skirt = Part("skirt", (0, 0, 0), cubes=[Cube((-5, -1, -3), (10, 10, 6), "so_robe")])
    body = Part("body", (0, -12, 0), cubes=[
        Cube((-4, -12, -2), (8, 12, 4), "so_robe"),
        Cube((-4.5, -1.5, -2.5), (9, 2, 5), "cr_brass"),         # belt
    ], children=[head, collar, left_arm, right_arm, skirt])
    right_leg = Part("right_leg", (-2, -12, 0), cubes=[Cube((-2, 0, -2), (4, 12, 4), "so_robe_plain")])
    left_leg = Part("left_leg", (2, -12, 0), cubes=[Cube((-2, 0, -2), (4, 12, 4), "so_robe_plain")])
    stones = Part("orbit", (0, -16, 0), children=[
        Part("rune_a", (11, 0, 0), (0, 0, 45), cubes=[Cube((-1, -1, -1), (2, 2, 2), "so_rune")]),
        Part("rune_b", (-5.5, -2, 9.5), (45, 0, 0), cubes=[Cube((-1, -1, -1), (2, 2, 2), "so_rune")]),
        Part("rune_c", (-5.5, 2, -9.5), (0, 45, 45), cubes=[Cube((-1, -1, -1), (2, 2, 2), "so_rune")]),
    ])
    return Part("body_root", (0, 24, 0), children=[body, right_leg, left_leg, stones])


S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 6.0, "loop": True, "bones": {
        "orbit": {"rot": kf((0, (0, 0, 0)), (3, (0, 180, 0)), (6, (0, 360, 0)), interp=L),
                  "pos": kf((0, (0, 0, 0)), (3, (0, 1.5, 0)), (6, (0, 0, 0)))},
        "body": {"rot": kf((0, (0, 0, 0)), (3, (1.5, 0, 0)), (6, (0, 0, 0)))},
        "skirt": {"rot": kf((0, (0, 0, 0)), (3, (-2, 0, 0)), (6, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (-10, 0, -6)), (3, (-14, 0, -9)), (6, (-10, 0, -6)))},
    }},
    "WALK": {"length": 1.2, "loop": True, "bones": {
        "right_leg": {"rot": kf((0, (22, 0, 0)), (0.6, (-22, 0, 0)), (1.2, (22, 0, 0)))},
        "left_leg": {"rot": kf((0, (-22, 0, 0)), (0.6, (22, 0, 0)), (1.2, (-22, 0, 0)))},
        "left_arm": {"rot": kf((0, (15, 0, 0)), (0.6, (-15, 0, 0)), (1.2, (15, 0, 0)))},
        "skirt": {"rot": kf((0, (6, 0, 0)), (0.6, (-6, 0, 0)), (1.2, (6, 0, 0)))},
    }},
    # casting (offsets from the rest pose: arm -30, staff +30): the staff swung back over the shoulder, then levelled
    # at the enemy like a pointer - the hand slides down near its foot so it does not cross the arm - and the bolt
    # leaves the orb at 0.45 s (the server fires it 9 ticks after the start); the free hand opens toward the target
    "CAST": {"length": 1.1, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, (0, 0, 0)), (0.22, (-100, 0, 8)), (0.42, (-45, 0, 0)), (0.8, (-47, 0, 0)), (1.1, (0, 0, 0)))},
        "staff": {"rot": kf((0, (0, 0, 0)), (0.22, (0, 0, 0)), (0.42, (117, 0, 0)), (0.8, (117, 0, 0)), (1.1, (0, 0, 0))),
                  "pos": kf((0, (0, 0, 0)), (0.22, (0, 0, 0)), (0.42, (0, -10, -6.5)), (0.8, (0, -10, -6.5)), (1.1, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.22, (-30, 0, -20)), (0.42, (-75, -25, 0)), (0.8, (-70, -25, 0)), (1.1, (0, 0, 0)))},
        "body": {"rot": kf((0, (0, 0, 0)), (0.22, (-7, 12, 0)), (0.42, (3, -6, 0)), (0.8, (2, -6, 0)), (1.1, (0, 0, 0)))},
    }},
    "GREET": {"length": 2.0, "loop": False, "bones": {
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.5, (-70, 35, 0)), (1.5, (-70, 35, 0)), (2.0, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.6, (18, 0, 0)), (1.4, (18, 0, 0)), (2.0, (0, 0, 0)))},
    }},
    "TALK": {"length": 2.4, "loop": False, "bones": {
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.5, (-55, 0, -18)), (1.2, (-48, 0, -24)), (1.9, (-55, 0, -18)), (2.4, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.6, (4, 0, 0)), (1.8, (4, 0, 0)), (2.4, (0, 0, 0)))},
    }},
}

SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot += netHeadYaw * DEG;
        this.head.xRot += headPitch * DEG;
        this.animateWalk(WALK, limbSwing, limbSwingAmount, 2.0F, 2.5F);
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.castState, CAST, ageInTicks);
        this.animate(entity.greetState, GREET, ageInTicks);
        this.animate(entity.talkState, TALK, ageInTicks);
"""
