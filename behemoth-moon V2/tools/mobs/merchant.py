"""The Moon Merchant: a villager come down from the Behemoth Moon. Pale lunar skin, silver beard, violet starry
robe with gold trim, an open hood crowned with Behemoth crystals, glowing violet eyes, a crescent pendant and a
golden crescent halo turning slowly behind his head. He floats a little above the ground (no legs, a long robe)."""
import numpy as np

from modelkit import Cube, Part
from materials import MATERIALS, CRYSTAL_HOT, finish, face_light, smooth_noise, rgb
from ravager import spike

NAME = "moon_merchant"
CLASS = "MoonMerchant"
TEX_W = 128

ROBE_DARK = rgb("1e0c38")
ROBE = rgb("3e1a6e")
ROBE_LIGHT = rgb("6a33a8")
GOLD_DARK = rgb("8a5a12")
GOLD = rgb("d9a93a")
GOLD_LIGHT = rgb("ffe08a")
SKIN = rgb("cbbfe8")
SKIN_DARK = rgb("9d8cc8")
SILVER = rgb("e8e6f4")
SILVER_DARK = rgb("a9a4c4")
EYE = rgb("fbe9ff")
EYE_RIM = rgb("c070ff")
MOON = rgb("fff0b8")


# --------------------------------------------------------------------------- materials

def gold_band(col, glow, rows, face):
    """Gold trim on the given rows, with a little engraved pattern."""
    h, w = col.shape[:2]
    for i, y in enumerate(rows):
        if 0 <= y < h:
            for x in range(w):
                c = GOLD_LIGHT if (x + i) % 4 == 0 else GOLD if (x + y) % 3 else GOLD_DARK
                col[y, x] = c * (1.0 if face != "bottom" else 0.7)
                glow[y, x] = 0.25 if (x + i) % 4 == 0 else 0.0


def robe(face, w, h, cube, rng, trim_bottom=0, trim_top=0, stars=0.035):
    light = face_light(face, h, w)
    x = np.arange(w)[None, :]
    folds = 0.5 + 0.5 * np.sin(x * 1.3 + rng.random() * 6.0)
    t = np.clip(folds * 0.55 + smooth_noise(rng, h, w, 2.5) * 0.45, 0, 1)
    if face in ("top", "bottom"):
        t = smooth_noise(rng, h, w, 2.0)
    col = ROBE_DARK * (1 - t[..., None]) + ROBE_LIGHT * t[..., None]
    col = col * 0.55 + ROBE * 0.45
    col *= light[..., None]
    glow = np.zeros((h, w))
    # embroidered stars: tiny gold and white specks that glimmer
    if face not in ("bottom",):
        specks = rng.random((h, w)) < stars
        for (yy, xx) in zip(*np.nonzero(specks)):
            col[yy, xx] = GOLD_LIGHT if rng.random() < 0.6 else SILVER
            glow[yy, xx] = 0.65
    if face in ("front", "back", "left", "right"):
        gold_band(col, glow, [h - 1 - i for i in range(trim_bottom)], face)
        gold_band(col, glow, list(range(trim_top)), face)
    return finish(col, glow, col)


def robe_skirt(face, w, h, cube, rng):
    return robe(face, w, h, cube, rng, trim_bottom=2)


def robe_hem(face, w, h, cube, rng):
    rgba, g = robe(face, w, h, cube, rng, trim_bottom=1, trim_top=1, stars=0.06)
    # violet runes glowing between the two gold lines
    if face in ("front", "back", "left", "right") and h >= 3:
        for x in range(1, w - 1, 3):
            rgba[h // 2, x, :3] = CRYSTAL_HOT * 0.8
            g[h // 2, x, :3] = CRYSTAL_HOT
            g[h // 2, x, 3] = 0.9
    return rgba, g


def sleeve(face, w, h, cube, rng):
    return robe(face, w, h, cube, rng, trim_bottom=1)


def mantle(face, w, h, cube, rng):
    rgba, g = robe(face, w, h, cube, rng, trim_bottom=1, stars=0.02)
    rgba[..., :3] *= 0.75
    if face == "top":
        rgba[0, :, :3] = GOLD
        rgba[-1, :, :3] = GOLD
    return rgba, g


def skin(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 2.0)
    col = SKIN_DARK * (1 - n[..., None]) + SKIN * n[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col)


def beard(face, w, h, cube, rng):
    base = rng.random((1, w))
    t = np.clip(np.repeat(base, h, axis=0) * 0.6 + smooth_noise(rng, h, w, 1.5) * 0.4, 0, 1)
    col = SILVER_DARK * (1 - t[..., None]) + SILVER * t[..., None]
    col *= face_light(face, h, w)[..., None]
    rgba, g = finish(col)
    if face == "front" and h >= 3:
        # ragged pointed bottom
        for x in range(w):
            if x in (0, w - 1):
                rgba[-2:, x, 3] = 0
            elif x in (1, w - 2) and rng.random() < 0.7:
                rgba[-1, x, 3] = 0
    if face == "back":
        rgba[..., 3] = 0
    return rgba, g


def hood(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 2.5)
    col = rgb("160a2c") * (1 - n[..., None]) + rgb("2c1250") * n[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    rgba, g = finish(col, glow)
    if face == "front":
        # open hood: only a gold rim around the face opening
        rgba[1:, 1:-1, 3] = 0
        rgba[0, :, :3] = GOLD
        rgba[:, 0, :3] = GOLD
        rgba[:, -1, :3] = GOLD
        g[0, ::2, :3] = GOLD_LIGHT
        g[0, ::2, 3] = 0.4
    elif face == "bottom":
        rgba[..., 3] = 0
    elif face in ("left", "right", "back"):
        rgba[-1, :, :3] = GOLD_DARK
    return rgba, g


def gold(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.5)
    col = GOLD_DARK * (1 - n[..., None]) + GOLD_LIGHT * n[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col, np.full((h, w), 0.2), col)


def moon_disc(face, w, h, cube, rng):
    """A golden crescent on the front and back faces; everything else transparent."""
    rgba = np.zeros((h, w, 4))
    g = np.zeros((h, w, 4))
    if face in ("front", "back") and w > 2 and h > 2:
        yy, xx = np.mgrid[0:h, 0:w]
        cx, cy = (w - 1) / 2, (h - 1) / 2
        r = min(w, h) / 2 - 0.3
        disc = np.hypot(xx - cx, yy - cy) <= r
        bite = np.hypot(xx - (cx + r * 0.42 * (1 if face == "front" else -1)), yy - (cy - r * 0.18)) <= r * 0.82
        m = disc & ~bite
        edge = m & ~(np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1))
        rgba[m, :3] = MOON
        rgba[edge, :3] = GOLD
        rgba[m, 3] = 1.0
        g[m, :3] = MOON
        g[m, 3] = 0.85
        g[edge, 3] = 0.55
    return rgba, g


MATERIALS.update({
    "mm_robe": robe, "mm_skirt": robe_skirt, "mm_hem": robe_hem, "mm_sleeve": sleeve, "mm_mantle": mantle,
    "mm_skin": skin, "mm_beard": beard, "mm_hood": hood, "mm_gold": gold, "mm_moon": moon_disc,
})


# --------------------------------------------------------------------------- decals

def face_decal(face, col, glow, w, h):
    if face != "front":
        return
    # brows (shadow), glowing violet eyes with a white-hot centre
    col[3, 1:3, :3] *= 0.55
    col[3, 5:7, :3] *= 0.55
    for x0 in (1, 5):
        col[4, x0, :3] = EYE_RIM
        col[4, x0 + 1, :3] = EYE
        if x0 == 5:
            col[4, x0, :3], col[4, x0 + 1, :3] = EYE, EYE_RIM
        glow[4, x0:x0 + 2, :3] = EYE
        glow[4, x0:x0 + 2, 3] = 1.0
    # a small golden crescent mark on the forehead
    for (y, x) in ((1, 3), (1, 4), (2, 3)):
        col[y, x, :3] = GOLD_LIGHT
        glow[y, x, :3] = GOLD_LIGHT
        glow[y, x, 3] = 0.8


def chest_decal(face, col, glow, w, h):
    if face != "front":
        return
    # a gold chain down to a glowing crescent pendant
    cx = w // 2
    for y in range(0, 4):
        x = cx - 2 + y if y < 2 else cx + 1 - (y - 2)
        col[y, max(0, min(w - 1, x)), :3] = GOLD
    pendant = [(4, cx - 1), (4, cx), (5, cx - 2), (6, cx - 2), (7, cx - 1), (7, cx), (5, cx + 1), (6, cx + 1)]
    for (y, x) in [(4, cx - 1), (5, cx - 2), (6, cx - 2), (7, cx - 1), (4, cx), (7, cx)]:
        if 0 <= y < h and 0 <= x < w:
            col[y, x, :3] = MOON
            glow[y, x, :3] = MOON
            glow[y, x, 3] = 1.0
    for (y, x) in ((5, cx - 1), (6, cx - 1)):
        col[y, x, :3] = CRYSTAL_HOT
        glow[y, x, :3] = CRYSTAL_HOT
        glow[y, x, 3] = 1.0
    # gold belt
    for x in range(w):
        col[h - 2, x, :3] = GOLD if x % 3 else GOLD_LIGHT
        col[h - 1, x, :3] = GOLD_DARK
    col[h - 2, cx - 1:cx + 1, :3] = CRYSTAL_HOT
    glow[h - 2, cx - 1:cx + 1, :3] = CRYSTAL_HOT
    glow[h - 2, cx - 1:cx + 1, 3] = 1.0
    del pendant


# --------------------------------------------------------------------------- model

def build():
    head = Part("head", (0, -21, 0), cubes=[
        Cube((-4, -10, -4), (8, 10, 8), "mm_skin", decal=face_decal),
        Cube((-3, -4, -4.6), (6, 5, 1), "mm_beard"),
        Cube((-4.5, -10.5, -4.5), (9, 11, 9), "mm_hood"),
    ], children=[
        Part("nose", (0, -2, 0), cubes=[Cube((-1, -1, -6), (2, 4, 2), "mm_skin")]),
        spike("crown_mid", (0, -10.5, -0.5), (-8, 0, 0), 2, 6),
        spike("crown_right", (-2.8, -10.2, 0.5), (0, 0, -24), 2, 4),
        spike("crown_left", (2.8, -10.2, 0.5), (0, 0, 24), 2, 4),
        spike("crown_back", (0, -10.2, 3.0), (28, 0, 0), 1, 3),
    ])
    arms = Part("arms", (0, -18, -1), (-43, 0, 0), cubes=[
        Cube((-8, -2, -2), (4, 8, 4), "mm_sleeve"),
        Cube((4, -2, -2), (4, 8, 4), "mm_sleeve"),
        Cube((-4, 2, -2), (8, 4, 4), "mm_skin"),
    ])
    halo = Part("halo", (0, -27, 5.4), cubes=[Cube((-8, -8, 0), (16, 16, 1), "mm_moon")])
    cape = Part("cape", (0, -20, 3.2), (4, 0, 0), cubes=[Cube((-4, 0, 0), (8, 19, 1), "mm_mantle")])
    body = Part("body", (0, -3, 0), cubes=[
        Cube((-4, -21, -3), (8, 12, 6), "mm_robe", decal=chest_decal),
        Cube((-4.5, -9, -3.5), (9, 8, 7), "mm_skirt"),
        Cube((-5, -2.5, -4), (10, 3, 8), "mm_hem"),
        Cube((-5, -21.5, -3.5), (10, 3, 7), "mm_mantle"),
    ], children=[
        head, arms, halo, cape,
        spike("shoulder_right", (-4.6, -20.8, 0), (0, 0, -38), 2, 4),
        spike("shoulder_left", (4.6, -20.8, 0), (0, 0, 38), 2, 4),
    ])
    return Part("body_root", (0, 24, 0), children=[body])


S = "smooth"
L = "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    # floating: slow bob, the robe sways, the crescent halo turns slowly
    "IDLE": {"length": 8.0, "loop": True, "bones": {
        "body": {"pos": kf((0, (0, 0, 0)), (2, (0, 1.2, 0)), (4, (0, 0, 0)), (6, (0, 1.2, 0)), (8, (0, 0, 0))),
                 "rot": kf((0, (0, 0, 0)), (2, (1.5, 0, 0.8)), (4, (0, 0, 0)), (6, (1.5, 0, -0.8)), (8, (0, 0, 0)))},
        "cape": {"rot": kf((0, (0, 0, 0)), (2, (5, 0, 0)), (4, (1, 0, 0)), (6, (6, 0, 0)), (8, (0, 0, 0)))},
        "arms": {"rot": kf((0, (0, 0, 0)), (4, (-3, 0, 0)), (8, (0, 0, 0)))},
        "halo": {"rot": kf((0, (0, 0, 0)), (8, (0, 0, 360)), interp=L)},
    }},
    # coming down from the moon: arms raised, cape flying up
    "FALL": {"length": 0.6, "loop": True, "bones": {
        "arms": {"rot": kf((0, (-120, 0, 0)), (0.3, (-128, 0, 0)), (0.6, (-120, 0, 0)))},
        "cape": {"rot": kf((0, (40, 0, 0)), (0.3, (52, 0, 0)), (0.6, (40, 0, 0)))},
        "body": {"rot": kf((0, (-6, 0, 0)), (0.6, (-6, 0, 0)))},
        "head": {"rot": kf((0, (-25, 0, 0)), (0.6, (-25, 0, 0)))},
    }},
    # touch-down: a deep crouch, then he straightens up and lowers his arms
    "LAND": {"length": 1.2, "loop": False, "bones": {
        "body": {"pos": kf((0, (0, -4, 0)), (0.25, (0, -5, 0)), (0.7, (0, 0.5, 0)), (1.2, (0, 0, 0))),
                 "rot": kf((0, (10, 0, 0)), (0.25, (14, 0, 0)), (0.7, (-3, 0, 0)), (1.2, (0, 0, 0)))},
        "arms": {"rot": kf((0, (-100, 0, 0)), (0.35, (-60, 0, 0)), (1.2, (0, 0, 0)))},
        "head": {"rot": kf((0, (-20, 0, 0)), (0.5, (-10, 0, 0)), (1.2, (0, 0, 0)))},
        "cape": {"rot": kf((0, (25, 0, 0)), (0.5, (8, 0, 0)), (1.2, (0, 0, 0)))},
    }},
    # a respectful bow to the player
    "GREET": {"length": 1.4, "loop": False, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (0.45, (12, 0, 0)), (0.9, (12, 0, 0)), (1.4, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.45, (24, 0, 0)), (0.9, (24, 0, 0)), (1.4, (0, 0, 0)))},
        "arms": {"rot": kf((0, (0, 0, 0)), (0.45, (12, 0, 0)), (0.9, (12, 0, 0)), (1.4, (0, 0, 0)))},
        "cape": {"rot": kf((0, (0, 0, 0)), (0.45, (-10, 0, 0)), (1.4, (0, 0, 0)))},
    }},
}

SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        if (!entity.isFalling()) {
            this.head.yRot += netHeadYaw * DEG;
            this.head.xRot += headPitch * DEG;
        }
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.fallState, FALL, ageInTicks);
        this.animate(entity.landState, LAND, ageInTicks);
        this.animate(entity.greetState, GREET, ageInTicks);
"""
