"""The Selenian Emissary: an envoy of the Seleniens, the people of light and wisdom of Behemoon. Tall and slender, jade
skin and pupil-less eyes of white light like the Great Guardian, long silver hair under a gold circlet set with a
turquoise crystal, pointed ears. Warrior and mage at once: a gold-and-jade breastplate over an ivory tunic with
turquoise glyphs, gold pauldrons with crystal fins, a turquoise cape, a sheathed blade at the hip, and in the right hand
a staff crowned with a turquoise crystal between two golden crescent prongs."""
import numpy as np

from modelkit import Cube, Part
from materials import MATERIALS, finish, face_light, smooth_noise, rgb
from ravager import mirror, spike

NAME = "selenian_emissary"
CLASS = "SelenianEmissary"
TEX_W = 128

JADE_DARK, JADE, JADE_LIGHT = rgb("2a8c7e"), rgb("57c9b8"), rgb("b4f4ea")
IVORY_DARK, IVORY, IVORY_LIGHT = rgb("b9c4bd"), rgb("e4ece6"), rgb("fbfffc")
TEAL_DARK, TEAL, TEAL_LIGHT = rgb("0a4650"), rgb("12707a"), rgb("2fb3b0")
GOLD_DARK, GOLD, GOLD_LIGHT = rgb("8a6416"), rgb("d9ad45"), rgb("ffe9a6")
CRYSTAL, CRYSTAL_HOT = rgb("49e6d8"), rgb("d8fffa")
EYE = rgb("f2fffd")
SILVER_DARK, SILVER = rgb("aab4c0"), rgb("eef3f8")
LEATHER_DARK, LEATHER = rgb("173a3e"), rgb("2a5c5f")


def gold(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.3)
    col = GOLD_DARK * (1 - n[..., None]) + GOLD_LIGHT * n[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col, np.full((h, w), 0.15), col)


def jade(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 2.0)
    col = JADE_DARK * (1 - n[..., None]) + JADE_LIGHT * n[..., None]
    col = col * 0.55 + JADE * 0.45
    col *= face_light(face, h, w)[..., None]
    return finish(col)


def tunic(face, w, h, cube, rng, glyphs=True):
    """Ivory cloth with soft folds, a turquoise border and glowing glyphs."""
    x = np.arange(w)[None, :]
    folds = 0.5 + 0.5 * np.sin(x * 1.1 + rng.random() * 6.0)
    t = np.clip(folds * 0.5 + smooth_noise(rng, h, w, 2.5) * 0.5, 0, 1)
    col = IVORY_DARK * (1 - t[..., None]) + IVORY_LIGHT * t[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if face in ("front", "back", "left", "right") and h >= 4:
        col[h - 1, :] = TEAL
        col[h - 2, :] = GOLD
        if glyphs and h >= 6:
            for xx in range(1, w - 1, 3):
                col[h - 4, xx] = CRYSTAL
                glow[h - 4, xx] = 0.9
    return finish(col, glow, CRYSTAL)


def tunic_plain(face, w, h, cube, rng):
    return tunic(face, w, h, cube, rng, glyphs=False)


def cape(face, w, h, cube, rng):
    x = np.arange(w)[None, :]
    folds = 0.5 + 0.5 * np.sin(x * 0.9 + rng.random() * 6.0)
    t = np.clip(folds * 0.55 + smooth_noise(rng, h, w, 3.0) * 0.45, 0, 1)
    col = TEAL_DARK * (1 - t[..., None]) + TEAL_LIGHT * t[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if face in ("front", "back"):
        col[0, :] = GOLD
        col[h - 2, :] = GOLD
        col[h - 1, :] = GOLD_DARK
        if face == "back":
            # a glowing sun-and-crescent sigil of the Seleniens
            cx, cy = (w - 1) / 2, h * 0.35
            yy, xx = np.mgrid[0:h, 0:w]
            ring = np.abs(np.hypot(xx - cx, yy - cy) - 2.6) < 0.6
            col[ring] = CRYSTAL
            glow[ring] = 0.9
            col[int(cy), int(round(cx))] = CRYSTAL_HOT
            glow[int(cy), int(round(cx))] = 1.0
    return finish(col, glow, CRYSTAL)


def plate(face, w, h, cube, rng):
    """Gold-rimmed jade breastplate with a crystal at its heart."""
    n = smooth_noise(rng, h, w, 1.5)
    col = JADE_DARK * (1 - n[..., None]) + JADE * n[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    col[0, :] = GOLD_LIGHT
    col[-1, :] = GOLD_DARK
    col[:, 0] = GOLD
    col[:, -1] = GOLD
    if face == "front" and w >= 5 and h >= 4:
        cx = w // 2
        for (y, xx) in ((2, cx), (3, cx - 1), (3, cx), (4, cx)):
            if y < h:
                col[y, xx] = CRYSTAL_HOT if (y, xx) == (3, cx) else CRYSTAL
                glow[y, xx] = 1.0
    return finish(col, glow, CRYSTAL)


def greave(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 2.0)
    col = LEATHER_DARK * (1 - n[..., None]) + LEATHER * n[..., None]
    col *= face_light(face, h, w)[..., None]
    if face in ("front", "back", "left", "right") and h >= 6:
        col[h - 4, :] = GOLD
        col[2, :] = GOLD_DARK
    return finish(col)


def hair(face, w, h, cube, rng):
    base = rng.random((1, w))
    t = np.clip(np.repeat(base, h, axis=0) * 0.5 + smooth_noise(rng, h, w, 1.5) * 0.5, 0, 1)
    col = SILVER_DARK * (1 - t[..., None]) + SILVER * t[..., None]
    col *= face_light(face, h, w)[..., None]
    rgba, g = finish(col)
    if face == "bottom":
        rgba[..., 3] = 0
    return rgba, g


def crystal(face, w, h, cube, rng):
    t = np.clip(smooth_noise(rng, h, w, 1.0), 0, 1)
    col = rgb("20a89c") * (1 - t[..., None]) + CRYSTAL_HOT * t[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col, np.full((h, w), 0.95), np.clip(col * 1.2, 0, 1))


def sheath(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 2.0)
    col = TEAL_DARK * (1 - n[..., None]) + rgb("1c5a60") * n[..., None]
    col *= face_light(face, h, w)[..., None]
    for y in range(0, h, 4):
        col[y, :] = GOLD
    return finish(col)


MATERIALS.update({
    "se_gold": gold, "se_jade": jade, "se_tunic": tunic, "se_tunic_plain": tunic_plain, "se_cape": cape,
    "se_plate": plate, "se_greave": greave, "se_hair": hair, "se_crystal": crystal, "se_sheath": sheath,
})


def face(face_name, col, glow, w, h):
    if face_name != "front":
        return
    # serene eyes of white light (like the Great Guardian), a shadowed brow, a thin mouth
    for x0 in (1, w - 3):
        col[4, x0:x0 + 2, :3] = EYE
        glow[4, x0:x0 + 2] = [*EYE, 1.0]
        col[3, x0:x0 + 2, :3] = JADE_DARK * 0.6
    col[7, w // 2 - 1:w // 2 + 1, :3] = JADE_DARK * 0.7
    col[5:7, w // 2 - 1:w // 2 + 1, :3] = col[5:7, w // 2 - 1:w // 2 + 1, :3] * 0.85


def build():
    # the arm comes forward and the fist closes around the staff, which stands upright in front of the body (its
    # rotation cancels the arm's, so it stays vertical and only crosses the arm inside the hand)
    staff = Part("staff", (-1, 11.5, -0.5), (40, 0, 0), cubes=[
        Cube((-1, -22, -1), (2, 41, 2), "se_gold"),
        Cube((-2, -28, -2), (4, 6, 4), "se_crystal"),
        Cube((-3, -23, -1), (6, 1, 2), "se_gold"),
    ], children=[
        spike("staff_prong_right", (-2.5, -23, 0), (0, 0, -28), 1, 5, "se_gold"),
        spike("staff_prong_left", (2.5, -23, 0), (0, 0, 28), 1, 5, "se_gold"),
    ])
    right_arm = Part("right_arm", (-6, -15, 0), (-40, 0, 0), cubes=[
        Cube((-3, -1, -2), (4, 13, 4), "se_tunic_plain"),
        Cube((-3.5, 6, -2.5), (5, 4, 5), "se_gold"),
        Cube((-2.5, 10, -1.5), (3, 3, 3), "se_jade"),
    ], children=[staff])
    left_arm = Part("left_arm", (6, -15, 0), cubes=[
        Cube((-1, -1, -2), (4, 13, 4), "se_tunic_plain"),
        Cube((-1.5, 6, -2.5), (5, 4, 5), "se_gold"),
        Cube((-0.5, 10, -1.5), (3, 3, 3), "se_jade"),
    ])
    pauldron = Part("right_pauldron", (-5.5, -15.5, 0), cubes=[
        Cube((-4, -1.5, -3.5), (5, 4, 7), "se_gold"),
    ], children=[spike("right_pauldron_fin", (-2.5, -1.5, 0), (0, 0, -30), 1, 4, "se_crystal")])
    head = Part("head", (0, -16, 0), cubes=[
        Cube((-4, -9, -4), (8, 9, 8), "se_jade", decal=face),
        Cube((-4.5, -9.6, -4.5), (9, 3, 9), "se_hair"),
        Cube((-4, -7, 3.6), (8, 13, 1), "se_hair"),
        Cube((-4.6, -7.5, -4.6), (9, 1, 9), "se_gold"),
        Cube((-1, -9, -5), (2, 2, 1), "se_crystal"),
        Cube((-0.5, -5, -4.6), (1, 2, 1), "se_jade"),
    ], children=[
        spike("right_ear", (-4, -5, 0), (0, 0, -60), 1, 3, "se_jade"),
        spike("left_ear", (4, -5, 0), (0, 0, 60), 1, 3, "se_jade"),
    ])
    cape_part = Part("cape", (0, -15.5, 3.2), (5, 0, 0), cubes=[Cube((-5, 0, 0), (10, 24, 1), "se_cape")])
    sword = Part("sword", (5.8, -2, 3), (0, 0, 22), cubes=[
        Cube((-0.5, 0, -1), (1, 10, 2), "se_sheath"),
        Cube((-0.5, -1, -2), (1, 1, 4), "se_gold"),
        Cube((-0.5, -4, -0.5), (1, 3, 1), "se_gold"),
    ])
    body = Part("body", (0, -14, 0), cubes=[
        Cube((-5, -16, -3), (10, 16, 6), "se_tunic"),
        Cube((-5.5, -15.5, -3.6), (11, 8, 1), "se_plate"),
        Cube((-5.5, -2.5, -3.5), (11, 2, 7), "se_gold"),
        Cube((-5.5, -1, -3.5), (11, 8, 7), "se_tunic"),
    ], children=[head, cape_part, right_arm, left_arm, sword, pauldron, mirror(pauldron)])
    right_leg = Part("right_leg", (-2.5, -14, 0), cubes=[Cube((-2, 0, -2), (4, 14, 4), "se_greave")])
    left_leg = Part("left_leg", (2.5, -14, 0), cubes=[Cube((-2, 0, -2), (4, 14, 4), "se_greave")])
    return Part("body_root", (0, 24, 0), children=[body, right_leg, left_leg])


S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 6.0, "loop": True, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (3, (1.2, 0, 0)), (6, (0, 0, 0)))},
        "cape": {"rot": kf((0, (5, 0, 0)), (3, (8, 0, 1)), (6, (5, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, -4)), (3, (-3, 0, -6)), (6, (0, 0, -4)))},
    }},
    "WALK": {"length": 1.2, "loop": True, "bones": {
        "right_leg": {"rot": kf((0, (28, 0, 0)), (0.6, (-28, 0, 0)), (1.2, (28, 0, 0)))},
        "left_leg": {"rot": kf((0, (-28, 0, 0)), (0.6, (28, 0, 0)), (1.2, (-28, 0, 0)))},
        "left_arm": {"rot": kf((0, (18, 0, -4)), (0.6, (-18, 0, -4)), (1.2, (18, 0, -4)))},
        "cape": {"rot": kf((0, (14, 0, 0)), (0.6, (18, 0, 0)), (1.2, (14, 0, 0)))},
    }},
    # a solemn greeting: the free hand on the heart, a bow of the head
    "GREET": {"length": 2.0, "loop": False, "bones": {
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.5, (-70, -35, 0)), (1.5, (-70, -35, 0)), (2.0, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.6, (20, 0, 0)), (1.4, (20, 0, 0)), (2.0, (0, 0, 0)))},
        "body": {"rot": kf((0, (0, 0, 0)), (0.6, (8, 0, 0)), (1.4, (8, 0, 0)), (2.0, (0, 0, 0)))},
    }},
    # speaking: the free hand opens toward the player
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
        this.animate(entity.greetState, GREET, ageInTicks);
        this.animate(entity.talkState, TALK, ageInTicks);
"""
