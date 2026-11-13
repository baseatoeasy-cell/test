"""A Crescent explorer: one of the last of the People of the Crescent, the explorers of Behemoon broken by the Scarlet
Legion, masters of astral magic. A deep violet hooded mantle strewn with glowing star-specks, a pale lavender face with
glowing violet eyes in the shadow of the hood, a scarf, a leather harness and boots, a backpack with a bedroll and
rolled star-maps, a brass spyglass at the belt, and in the left hand an astral lantern: a brass cage around a floating
violet orb. (The second explorer uses a recoloured texture: indigo mantle with silver stars.)"""
import numpy as np

from modelkit import Cube, Part
from materials import MATERIALS, finish, face_light, smooth_noise, rgb
from ravager import spike

NAME = "crescent_explorer"
CLASS = "CrescentExplorer"
TEX_W = 128

CLOAK_DARK, CLOAK, CLOAK_LIGHT = rgb("1f0d38"), rgb("40206e"), rgb("6e3fb0")
SKIN_DARK, SKIN = rgb("9e93c2"), rgb("cfc6ec")
EYE, EYE_RIM = rgb("fbe9ff"), rgb("b46cff")
LEATHER_DARK, LEATHER, LEATHER_LIGHT = rgb("2e1d14"), rgb("5a3a26"), rgb("8a5e3c")
BRASS_DARK, BRASS, BRASS_LIGHT = rgb("6e4a1a"), rgb("b8862e"), rgb("f0cf7a")
STAR, ORB, ORB_HOT = rgb("e9dcff"), rgb("a259ff"), rgb("f3d9ff")
SCARF_DARK, SCARF = rgb("4a3a6e"), rgb("8b78c0")
PAPER = rgb("e6d7b4")


def cloak(face, w, h, cube, rng, stars=0.05):
    x = np.arange(w)[None, :]
    folds = 0.5 + 0.5 * np.sin(x * 1.2 + rng.random() * 6.0)
    t = np.clip(folds * 0.5 + smooth_noise(rng, h, w, 2.5) * 0.5, 0, 1)
    col = CLOAK_DARK * (1 - t[..., None]) + CLOAK_LIGHT * t[..., None]
    col = col * 0.6 + CLOAK * 0.4
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if face != "bottom":
        specks = rng.random((h, w)) < stars
        for (yy, xx) in zip(*np.nonzero(specks)):
            col[yy, xx] = STAR
            glow[yy, xx] = 0.8
    if face in ("front", "back", "left", "right") and h >= 4:
        col[h - 1, :] = BRASS_DARK
    return finish(col, glow, STAR)


def cloak_ragged(face, w, h, cube, rng):
    rgba, g = cloak(face, w, h, cube, rng)
    if face in ("front", "back", "left", "right") and h > 6:
        for xx in range(w):
            cut = int(rng.integers(0, 3))
            if cut:
                rgba[h - cut:, xx, 3] = 0
                g[h - cut:, xx] = 0
    return rgba, g


def hood(face, w, h, cube, rng):
    rgba, g = cloak(face, w, h, cube, rng, stars=0.03)
    if face == "front":
        rgba[1:, 1:-1, 3] = 0          # open in front: the face shows, in its shadow
        g[1:, 1:-1] = 0
    elif face == "bottom":
        rgba[..., 3] = 0
        g[...] = 0
    return rgba, g


def skin(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 2.0)
    col = SKIN_DARK * (1 - n[..., None]) + SKIN * n[..., None]
    col *= face_light(face, h, w)[..., None]
    col *= 0.8                          # in the shadow of the hood
    return finish(col)


def leather(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.8)
    col = LEATHER_DARK * (1 - n[..., None]) + LEATHER_LIGHT * n[..., None]
    col *= face_light(face, h, w)[..., None]
    if face in ("front", "back", "left", "right") and h >= 5:
        col[0, :] = LEATHER_DARK
        col[h - 1, :] = LEATHER_DARK
    return finish(col)


def tunic(face, w, h, cube, rng):
    """Violet tunic under a leather harness: two crossing straps and a belt with a brass buckle."""
    rgba, g = cloak(face, w, h, cube, rng, stars=0.0)
    if face in ("front", "back") and w >= 6 and h >= 8:
        for y in range(h - 2):
            for xx in (int(y * (w - 1) / (h - 3)), int((w - 1) - y * (w - 1) / (h - 3))):
                if 0 <= xx < w:
                    rgba[y, xx, :3] = LEATHER
        rgba[h - 3:h - 1, :, :3] = LEATHER_DARK
        if face == "front":
            rgba[h - 3:h - 1, w // 2 - 1:w // 2 + 1, :3] = BRASS_LIGHT
    return rgba, g


def brass(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.2)
    col = BRASS_DARK * (1 - n[..., None]) + BRASS_LIGHT * n[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col, np.full((h, w), 0.1), col)


def cage(face, w, h, cube, rng):
    """Brass bars with gaps through which the orb glows."""
    rgba, g = brass(face, w, h, cube, rng)
    if face in ("front", "back", "left", "right") and w >= 3 and h >= 3:
        rgba[1:-1, 1:-1, 3] = 0
        g[1:-1, 1:-1] = 0
    return rgba, g


def orb(face, w, h, cube, rng):
    t = np.clip(smooth_noise(rng, h, w, 1.0), 0, 1)
    col = ORB * (1 - t[..., None]) + ORB_HOT * t[..., None]
    return finish(col, np.full((h, w), 1.0), col)


def scarf(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.5)
    col = SCARF_DARK * (1 - n[..., None]) + SCARF * n[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col)


def bedroll(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.5)
    col = rgb("5b4a7a") * (1 - n[..., None]) + rgb("8a76ad") * n[..., None]
    col *= face_light(face, h, w)[..., None]
    if face in ("front", "back", "top") and w >= 6:
        col[:, 1] = LEATHER_DARK
        col[:, w - 2] = LEATHER_DARK
    return finish(col)


def maps(face, w, h, cube, rng):
    col = np.ones((h, w, 3)) * PAPER
    col *= face_light(face, h, w)[..., None]
    if face in ("top", "bottom"):
        col[:] = rgb("b39c6e")
    return finish(col)


MATERIALS.update({
    "cr_cloak": cloak, "cr_cloak_ragged": cloak_ragged, "cr_hood": hood, "cr_skin": skin, "cr_leather": leather,
    "cr_tunic": tunic, "cr_brass": brass, "cr_cage": cage, "cr_orb": orb, "cr_scarf": scarf, "cr_bedroll": bedroll,
    "cr_maps": maps,
})


def face(face_name, col, glow, w, h):
    if face_name != "front":
        return
    col[0:2, :, :3] *= 0.45                   # the hood's shadow over the brow
    for x0 in (1, w - 3):
        col[3, x0, :3] = EYE_RIM if x0 == 1 else EYE
        col[3, x0 + 1, :3] = EYE if x0 == 1 else EYE_RIM
        glow[3, x0:x0 + 2] = [*EYE_RIM, 1.0]
    col[6, w // 2 - 1:w // 2 + 1, :3] *= 0.7


def build():
    lantern = Part("lantern", (0.5, 11.5, -1), (25, 0, 0), cubes=[
        Cube((0, 0, -0.5), (1, 2, 1), "cr_brass"),
        Cube((-1, 2, -1.5), (3, 4, 3), "cr_cage"),
        Cube((-0.5, 2.5, -1), (2, 2, 2), "cr_orb"),
        Cube((-1.5, 6, -2), (4, 1, 4), "cr_brass"),
    ])
    left_arm = Part("left_arm", (5, -11, 0), (-25, 0, 0), cubes=[
        Cube((-1, -1, -2), (3, 12, 4), "cr_cloak"),
        Cube((-1.2, 8, -2.2), (3, 4, 4), "cr_leather"),
    ], children=[lantern])
    right_arm = Part("right_arm", (-5, -11, 0), cubes=[
        Cube((-2, -1, -2), (3, 12, 4), "cr_cloak"),
        Cube((-2.2, 8, -2.2), (3, 4, 4), "cr_leather"),
    ])
    head = Part("head", (0, -12, 0), cubes=[
        Cube((-4, -8, -4), (8, 8, 8), "cr_skin", decal=face),
        Cube((-4.5, -8.5, -4.5), (9, 9, 9), "cr_hood"),
    ], children=[spike("hood_point", (0, -7.5, 3.5), (-60, 0, 0), 2, 4, "cr_cloak")])
    pack = Part("pack", (0, -6, 2.5), cubes=[
        Cube((-3.5, -5, 0), (7, 8, 3), "cr_leather"),
        Cube((-4, -7, 0.5), (8, 2, 2), "cr_bedroll"),
        Cube((2.5, -9, 1.5), (1, 6, 1), "cr_maps"),
        Cube((-3.5, -8, 1.5), (1, 5, 1), "cr_maps"),
    ])
    spyglass = Part("spyglass", (1.5, -2, -2.6), (0, 0, 70), cubes=[
        Cube((-0.5, 0, -0.5), (1, 5, 1), "cr_brass"),
        Cube((-0.6, 4, -0.6), (1, 1, 1), "cr_leather"),
    ])
    body = Part("body", (0, -12, 0), cubes=[
        Cube((-4, -12, -2), (8, 12, 4), "cr_tunic"),
        Cube((-5, -12.5, -2.5), (10, 4, 5), "cr_cloak"),
        Cube((-4.5, -12.2, -2.6), (9, 2, 5), "cr_scarf"),
        Cube((-4.5, -1, -2.5), (9, 5, 5), "cr_cloak_ragged"),
    ], children=[head, left_arm, right_arm, pack, spyglass])
    right_leg = Part("right_leg", (-2, -12, 0), cubes=[
        Cube((-2, 0, -2), (4, 12, 4), "cr_leather"),
    ])
    left_leg = Part("left_leg", (2, -12, 0), cubes=[
        Cube((-2, 0, -2), (4, 12, 4), "cr_leather"),
    ])
    return Part("body_root", (0, 24, 0), children=[body, right_leg, left_leg])


S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 5.0, "loop": True, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (2.5, (1.5, 0, 0)), (5, (0, 0, 0)))},
        "lantern": {"rot": kf((0, (25, 0, 6)), (2.5, (25, 0, -6)), (5, (25, 0, 6)))},
        "right_arm": {"rot": kf((0, (0, 0, 3)), (2.5, (-2, 0, 5)), (5, (0, 0, 3)))},
    }},
    "WALK": {"length": 1.0, "loop": True, "bones": {
        "right_leg": {"rot": kf((0, (30, 0, 0)), (0.5, (-30, 0, 0)), (1.0, (30, 0, 0)))},
        "left_leg": {"rot": kf((0, (-30, 0, 0)), (0.5, (30, 0, 0)), (1.0, (-30, 0, 0)))},
        "right_arm": {"rot": kf((0, (-25, 0, 0)), (0.5, (25, 0, 0)), (1.0, (-25, 0, 0)))},
        "lantern": {"rot": kf((0, (35, 0, 0)), (0.5, (15, 0, 0)), (1.0, (35, 0, 0)))},
    }},
    # greeting: the free hand raised high
    "GREET": {"length": 1.6, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, (0, 0, 0)), (0.4, (-160, 0, 12)), (0.8, (-150, 0, 22)), (1.2, (-160, 0, 12)), (1.6, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.4, (-8, 0, 0)), (1.2, (-8, 0, 0)), (1.6, (0, 0, 0)))},
    }},
    "TALK": {"length": 2.0, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, (0, 0, 0)), (0.4, (-50, 20, 0)), (1.0, (-40, 10, 0)), (1.6, (-50, 20, 0)), (2.0, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.5, (0, 0, 6)), (1.5, (0, 0, -4)), (2.0, (0, 0, 0)))},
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
