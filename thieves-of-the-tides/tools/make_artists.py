"""The cabaret's singers and dancers: a slim humanoid model with long hair, a bust, puffed sleeves, a skirt of four
panels that flare when she turns; six original outfits (corsets, puffed blouses, bandanas, a top hat, a tricorne, a
madras headwrap...). Writes the Java mesh (ArtistMeshes.java), the textures, and previews.

    TIDES_PREVIEW=/tmp python3 tools/make_artists.py
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from art import ASSETS, ROOT, mix, ramp, shade  # noqa: E402
from mobkit import Cube as MCube, Part, Skin, java_layer, pack, preview  # noqa: E402

PREV = os.environ.get("TIDES_PREVIEW", "")
SKIRT, HAIR_LONG, BANDANA, TOPHAT, TRICORNE, WRAP, FLOWER, POUCHES, SASH, EARRINGS, HAIR_SIDES = (1 << i for i in range(11))
FLAG_PARTS = {SKIRT: ("skirt_front", "skirt_back", "skirt_left", "skirt_right"), HAIR_LONG: ("hair_back",), BANDANA: ("knot", "knot_tail_r", "knot_tail_l"),
              TOPHAT: ("tophat",), TRICORNE: ("tricorne", "tri_left", "tri_right", "tri_back", "feather"), WRAP: ("wrap",), FLOWER: ("flower",),
              POUCHES: ("pouches",), SASH: ("sash_tail",), EARRINGS: ("earrings",), HAIR_SIDES: ("hair_sides",)}


def Cube(name, x, y, z, w, h, d, grow=0.0, uv=None):
    """Sizes must be whole texels: the fraction becomes a deformation (the box keeps the size asked for)."""
    g = grow if isinstance(grow, tuple) else (grow, grow, grow)
    sz = []
    off = []
    for a, gg in zip((w, h, d), g):
        n = max(1, int(round(a)))
        sz.append(n)
        off.append((a - n) / 2.0 + gg)
    return MCube(name, x + (w - sz[0]) / 2.0, y + (h - sz[1]) / 2.0, z + (d - sz[2]) / 2.0, sz[0], sz[1], sz[2], tuple(off), uv=uv)


def parts():
    p = [
        Part("head", None, (0, 0, 0), cubes=[Cube("head", -4, -8, -4, 8, 8, 8, uv=(0, 0))]),
        Part("hat", None, (0, 0, 0), cubes=[Cube("hat", -4, -8, -4, 8, 8, 8, 0.32, uv=(32, 0))]),
        Part("body", None, (0, 0, 0), cubes=[Cube("body", -4, 0, -2, 8, 12, 4, uv=(16, 16)), Cube("jacket", -4, 0, -2, 8, 12, 4, 0.28, uv=(16, 32))]),
        Part("right_arm", None, (-5, 2.5, 0), cubes=[Cube("right_arm", -2, -2, -2, 3, 12, 4, uv=(40, 16)), Cube("right_sleeve", -2, -2, -2, 3, 12, 4, 0.25, uv=(40, 32))]),
        Part("left_arm", None, (5, 2.5, 0), cubes=[Cube("left_arm", -1, -2, -2, 3, 12, 4, uv=(32, 48)), Cube("left_sleeve", -1, -2, -2, 3, 12, 4, 0.25, uv=(48, 48))]),
        Part("right_leg", None, (-1.9, 12, 0), cubes=[Cube("right_leg", -2, 0, -2, 4, 12, 4, uv=(0, 16)), Cube("right_boot", -2, 0, -2, 4, 12, 4, 0.25, uv=(0, 32))]),
        Part("left_leg", None, (1.9, 12, 0), cubes=[Cube("left_leg", -2, 0, -2, 4, 12, 4, uv=(16, 48)), Cube("left_boot", -2, 0, -2, 4, 12, 4, 0.25, uv=(0, 48))]),
    ]
    p += [
        # her figure: the bust, the puffed sleeves of the blouse
        Part("bust", "body", (0, 2.3, -2.0), (0.3, 0, 0), [Cube("bust", -3.7, 0, -3.8, 7.4, 4, 3.8, 0.05)]),
        Part("puff_r", "right_arm", cubes=[Cube("puff_r", -2.6, -2.4, -2.6, 4.2, 5.5, 5.2)]),
        Part("puff_l", "left_arm", cubes=[Cube("puff_l", -1.6, -2.4, -2.6, 4.2, 5.5, 5.2)]),
        # hair
        Part("hair_back", "head", (0, -8.2, 3.7), (-0.1, 0, 0), [Cube("hair_back", -4.4, 0, 0, 8.8, 15, 1.3)]),
        Part("hair_sides", "head", cubes=[Cube("hair_side_r", -4.9, -7.6, -1.8, 1.0, 9, 5.2), Cube("hair_side_l", 3.9, -7.6, -1.8, 1.0, 9, 5.2)]),
        # a skirt in four panels, flaring
        Part("skirt_front", "body", (0, 10.5, -2.6), (-0.1, 0, 0), [Cube("skirt_front", -4.6, 0, -0.5, 9.2, 10, 1, 0.02)]),
        Part("skirt_back", "body", (0, 10.5, 2.6), (0.1, 0, 0), [Cube("skirt_back", -4.6, 0, -0.5, 9.2, 10, 1, 0.02)]),
        Part("skirt_right", "body", (-4.5, 10.5, 0), (0, 0, 0.12), [Cube("skirt_right", -0.5, 0, -2.6, 1, 10, 5.2, 0.02)]),
        Part("skirt_left", "body", (4.5, 10.5, 0), (0, 0, -0.12), [Cube("skirt_left", -0.5, 0, -2.6, 1, 10, 5.2, 0.02)]),
        # headgear
        Part("knot", "head", cubes=[Cube("knot", -1, -6.5, 4.0, 2, 2, 1.2)]),
        Part("knot_tail_r", "head", (-0.9, -5.0, 4.8), (0.3, 0, 0.22), [Cube("knot_tail_r", -0.5, 0, 0, 1, 4, 0.8)]),
        Part("knot_tail_l", "head", (0.9, -5.0, 4.8), (0.2, 0, -0.18), [Cube("knot_tail_l", -0.5, 0, 0, 1, 5, 0.8)]),
        Part("tophat", "head", (0, -8, 0), (-0.06, 0, 0.05), [Cube("hat_brim", -6, -0.9, -6, 12, 0.9, 12), Cube("hat_crown", -4, -7, -4, 8, 6.1, 8),
                                                         Cube("hat_band", -4.1, -2.6, -4.1, 8.2, 1.4, 8.2),
                                                         Cube("goggle_r", -3.6, -4.6, -4.9, 2.8, 2.6, 1), Cube("goggle_l", 0.8, -4.6, -4.9, 2.8, 2.6, 1)]),
        Part("tricorne", "head", (0, -8, 0), (-0.05, 0, 0), [Cube("tri_crown", -4.2, -2.6, -4.2, 8.4, 2.8, 8.4), Cube("tri_brim", -5.4, -0.6, -5.4, 10.8, 0.7, 10.8)]),
        Part("tri_left", "head", (5.3, -8.4, 0.3), (0, 0.0, 0.55), [Cube("tri_left", -0.4, -3.2, -4.6, 0.8, 3.2, 9.2)]),
        Part("tri_right", "head", (-5.3, -8.4, 0.3), (0, 0.0, -0.55), [Cube("tri_right", -0.4, -3.2, -4.6, 0.8, 3.2, 9.2)]),
        Part("tri_back", "head", (0, -8.4, 5.3), (-0.55, 0, 0), [Cube("tri_back", -4.6, -3.2, -0.4, 9.2, 3.2, 0.8)]),
        Part("feather", "head", (3.2, -10.5, 2.0), (-0.5, 0.3, -0.35), [Cube("feather", -0.4, -7, -0.5, 0.8, 7, 1.6)]),
        Part("wrap", "head", (0, -8, 0.4), (-0.28, 0, 0), [Cube("wrap", -4.6, -4.4, -4.2, 9.2, 5, 8.6), Cube("wrap_knot", -1.6, -6.2, -3.0, 3.2, 2.4, 2.8)]),
        Part("flower", "head", cubes=[Cube("flower", 3.4, -8.6, -2.6, 2, 2, 2), Cube("flower_leaf", 3.8, -7.2, -3.4, 1.2, 0.6, 1.6)]),
        Part("earrings", "head", cubes=[Cube("earring_r", -4.7, -2.6, -0.4, 0.6, 2, 1.2), Cube("earring_l", 4.1, -2.6, -0.4, 0.6, 2, 1.2)]),
        Part("pouches", "body", cubes=[Cube("pouch_r", -5.2, 9, -2.4, 2.2, 3, 2.4), Cube("pouch_l", 3.0, 9, -2.4, 2.2, 3, 2.4)]),
        Part("sash_tail", "body", (2.6, 10.2, -2.6), (-0.06, 0, -0.1), [Cube("sash_tail", -1, 0, -0.5, 2.2, 9, 0.8)]),
    ]
    return p


# ------------------------------------------------------------------ colours
SKIN = {"light": (236, 196, 164), "tan": (210, 160, 118), "brown": (160, 110, 76), "dark": (110, 72, 50), "pale": (244, 214, 190)}
HAIR = {"blond": (214, 180, 112), "black": (30, 26, 30), "dark": (64, 40, 28), "auburn": (140, 60, 32), "red": (178, 64, 34), "short_black": (28, 24, 26)}
CREAM, WHITE, BLACK = (232, 222, 196), (240, 238, 232), (26, 22, 26)
BURGUNDY, WINE, GOLD, PURPLE = (118, 24, 40), (90, 18, 32), (212, 170, 64), (72, 40, 84)
LEATHER, TEAL, RED = (104, 64, 38), (30, 108, 112), (170, 30, 36)
MADRAS = [(214, 40, 40), (248, 200, 40), (30, 120, 60), (240, 120, 30)]

VARIANTS = [
    dict(name="velvet", skin="tan", hair="blond", flags=HAIR_LONG | HAIR_SIDES | BANDANA | EARRINGS, wrap=CREAM, lips=(196, 96, 100),
         bodice=BURGUNDY, corset="brocade", corset_c=(PURPLE, GOLD), blouse=CREAM, sleeves="puff_long", bottom="bodysuit", legs="thigh_boots", boots=BLACK),
    dict(name="steam", skin="brown", hair="black", flags=HAIR_LONG | HAIR_SIDES | TOPHAT | POUCHES, lips=(150, 70, 70),
         bodice=CREAM, corset="straps", corset_c=(LEATHER, GOLD), blouse=CREAM, sleeves="puff_long", bottom="shorts", shorts=(34, 30, 34), legs="knee_boots",
         boots=(64, 40, 26)),
    dict(name="corsaire", skin="light", hair="dark", flags=SKIRT | HAIR_LONG | HAIR_SIDES | BANDANA | SASH | EARRINGS, wrap=WINE, lips=(190, 30, 40),
         bodice=WHITE, corset="laced", corset_c=((150, 24, 36), GOLD), blouse=WHITE, sleeves="puff_half", ribbon=BLACK, bottom="skirt", skirt=(34, 32, 38),
         points=True, sash=WINE, legs="knee_boots", boots=BLACK),
    dict(name="madras", skin="dark", hair="short_black", flags=SKIRT | WRAP | EARRINGS, lips=(120, 50, 54), madras=True,
         bodice=WHITE, corset="madras", corset_c=(MADRAS[0], MADRAS[1]), blouse=WHITE, sleeves="puff_short", bottom="skirt", skirt="madras", legs="sandals",
         boots=(130, 90, 50)),
    dict(name="lagon", skin="tan", hair="auburn", flags=SKIRT | HAIR_LONG | HAIR_SIDES | FLOWER | EARRINGS, lips=(176, 76, 80),
         bodice=CREAM, corset="laced", corset_c=(TEAL, GOLD), blouse=CREAM, sleeves="puff_half", ribbon=TEAL, bottom="skirt", skirt=(22, 86, 92), hem=GOLD,
         legs="knee_boots", boots=(92, 58, 34)),
    dict(name="perle_noire", skin="pale", hair="red", flags=SKIRT | TRICORNE | HAIR_SIDES | EARRINGS, lips=(170, 24, 36),
         bodice=WHITE, corset="laced", corset_c=(BLACK, (196, 196, 206)), blouse=WHITE, sleeves="puff_long", bottom="skirt", skirt=BLACK, lining=RED,
         points=True, legs="knee_boots", boots=BLACK, hat=BLACK, feather=RED),
]

FACE = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "................",
    "...bbb....bbb...",
    ".LLLLL....LLLLL.",
    "..wiPw....wPiw..",
    "...II......II...",
    "................",
    "..rr...nn...rr..",
    "................",
    "......UddU......",
    ".......pp.......",
    "................",
]


def paint_head(sk, v):
    skin, hair = SKIN[v["skin"]], HAIR[v["hair"]]
    eye = v.get("eyes", (70, 110, 60) if v["name"] in ("lagon", "perle_noire") else (96, 62, 36))
    pal = {"b": shade(hair, -0.2), "L": (28, 20, 22), "w": (244, 240, 236), "i": eye, "I": shade(eye, -0.25), "P": (16, 12, 12),
           "r": mix(skin, (220, 110, 110), 0.35), "n": shade(skin, -0.12), "U": mix(shade(v["lips"], -0.1), skin, 0.45), "d": shade(v["lips"], -0.12), "p": v["lips"]}
    f = sk.f("head", "front")
    f.fill(lambda x, y: sk.noise(skin, 2))
    f.rows(FACE, pal)
    short = v["hair"] == "short_black"
    # the hairline: a parting, locks framing the face
    hr = ramp(hair, 5, 0.45)
    f.rect(0, 0, 16, 3, lambda x, y: sk.noise(hr[2] if (x + y) % 4 else hr[1], 3))
    if not short:
        for y in range(3, 12):
            f.put(0, y, hr[1])
            f.put(15, y, hr[1])
            if y < 7:
                f.put(1, y, hr[2])
                f.put(14, y, hr[2])
        f.put(7, 2, hr[0])
        f.put(8, 3, hr[1])
    for side in ("left", "right"):
        s = sk.f("head", side)
        s.fill(lambda x, y: sk.noise(skin, 2))
        s.rect(7, 8, 9, 12, shade(skin, -0.12))                           # the ear
        s.rect(0, 0, 16, 5 if short else 6, lambda x, y: sk.noise(hr[2] if (x * 3 + y) % 5 else hr[1], 3))
        if not short:
            s.rect(6, 5, 16, 16, lambda x, y: sk.noise(hr[2] if (x * 2 + y) % 6 else hr[3], 3))
            s.rect(0, 6, 3, 13, lambda x, y: hr[2])
    b = sk.f("head", "back")
    b.fill(lambda x, y: sk.noise(hr[2] if (x // 2) % 3 else hr[1], 2))
    sk.f("head", "top").fill(lambda x, y: sk.noise(hr[2] if (x // 2 + y // 3) % 4 else hr[3], 2))
    sk.f("head", "bottom").fill(shade(skin, -0.25))
    # the hat layer: a bandana, or nothing
    for side in ("front", "back", "left", "right", "top", "bottom"):
        sk.f("hat", side).clear()
    if v["flags"] & BANDANA:
        wr = ramp(v["wrap"], 5, 0.4)
        for side in ("front", "back", "left", "right"):
            s = sk.f("hat", side)
            s.rect(0, 0, 16, 5, lambda x, y: sk.noise(wr[2] if (x + 2 * y) % 11 else wr[1], 1))
            s.rect(0, 5, 16, 6, wr[1])
        sk.f("hat", "top").fill(lambda x, y: sk.noise(wr[2] if (x + y * 3) % 13 else wr[3], 1))
        for c in ("knot", "knot_tail_r", "knot_tail_l"):
            sk.all(c, lambda s, n: s.fill(lambda x, y: sk.noise(wr[1] if (x + y) % 3 else wr[2], 2)))
    # long hair, side locks
    for c in ("hair_back", "hair_side_r", "hair_side_l"):
        sk.all(c, lambda s, n: s.fill(lambda x, y: sk.noise(hr[2] if (x // 2) % 3 else hr[1] if (x // 2) % 2 else hr[3], 2)))
        if v["hair"] == "blond" or v["hair"] == "auburn":
            # waves
            sk.all(c, lambda s, n: s.rect(0, 0, s.W, s.H, lambda x, y: hr[1] if (x + y // 3) % 6 == 0 else None))
    sk.all("hair_back", lambda s, n: s.rect(0, s.H - 3, s.W, s.H, lambda x, y: None if (x * 7) % 5 == 0 else hr[1]) if n in ("front", "back") else None)
    # hats
    hat = v.get("hat", BLACK)
    for c in ("hat_brim", "hat_crown", "tri_crown", "tri_brim", "tri_left", "tri_right", "tri_back"):
        sk.all(c, lambda s, n: s.fill(lambda x, y: sk.noise(shade(hat, 0.06) if (x + y) % 9 == 0 else hat, 2)))
    sk.all("hat_band", lambda s, n: s.fill(lambda x, y: (120, 70, 40) if y < 1 else (90, 52, 30)))
    for side in ("tri_left", "tri_right", "tri_back"):
        sk.all(side, lambda s, n: s.rect(0, 0, s.W, 1, GOLD) if n in ("left", "right", "front", "back") else None)
    for c in ("goggle_r", "goggle_l"):
        sk.all(c, lambda s, n: s.fill(lambda x, y: (196, 150, 70) if x in (0, s.W - 1) or y in (0, s.H - 1) else (40, 60, 70)))
    sk.all("feather", lambda s, n: s.fill(lambda x, y: shade(v.get("feather", RED), -0.15 if x % 2 else 0.05)))
    # madras headwrap
    if v["flags"] & WRAP:
        for c in ("wrap", "wrap_knot"):
            sk.all(c, lambda s, n: s.fill(lambda x, y: madras(x, y)))
    sk.all("flower", lambda s, n: s.fill(lambda x, y: (210, 40, 60) if (x + y) % 3 else (250, 200, 60)))
    sk.all("flower_leaf", lambda s, n: s.fill((50, 120, 50)))
    for c in ("earring_r", "earring_l"):
        sk.all(c, lambda s, n: s.fill(lambda x, y: GOLD if (x + y) % 2 else shade(GOLD, 0.2)))


def madras(x, y):
    """The plaid of the Antilles: red and yellow squares, green and orange threads."""
    if x % 8 in (0, 1) and y % 8 in (0, 1):
        return MADRAS[2]
    if x % 8 in (0, 1) or y % 8 in (0, 1):
        return MADRAS[3] if (x + y) % 2 else shade(MADRAS[1], -0.05)
    if x % 8 == 5 or y % 8 == 5:
        return MADRAS[2]
    return MADRAS[0] if ((x // 4) + (y // 4)) % 2 else MADRAS[1]


def paint_body(sk, v):
    skin = SKIN[v["skin"]]
    bl = ramp(v["blouse"], 5, 0.35)
    bod = v["bodice"]
    c1, c2 = v["corset_c"]
    cr = ramp(c1, 5, 0.4)

    def corset_px(x, y, W):
        k = v["corset"]
        if k == "brocade":
            # gold scrolls on purple
            a, b = x % 6, y % 6
            return GOLD if (a - 3) ** 2 + (b - 3) ** 2 in (4, 5) and (a + b) % 2 == 0 or (a == 0 and b % 2 == 0) else cr[2] if (x + y) % 3 else cr[1]
        if k == "straps":
            return c2 if y % 5 == 1 and 3 <= x <= W - 4 else (shade(c2, 0.2) if y % 5 == 1 and x in (3, W - 4) else cr[2] if (x + y) % 5 else cr[1])
        if k == "madras":
            return madras(x, y)
        # laced: crossed laces down the front
        m = W // 2
        if abs(x - m + 0.5) < 1.5 and ((y + abs(x - m)) % 3 == 0):
            return c2
        if x in (m - 2, m + 1) and y % 3 == 0:
            return shade(c2, 0.15)
        return cr[2] if (x * 2 + y) % 7 else cr[1]

    # the body: neckline, the bodice, the corset at the waist, then the hips (skirt, shorts, a bodysuit)
    for side in ("front", "back", "left", "right"):
        s = sk.f("body", side)
        W, H = s.W, s.H

        def px(x, y, side=side, W=W):
            if y < 4:
                if side == "front" and (abs(x - W / 2 + 0.5) < 5 - y or y < 2):
                    return sk.noise(skin, 2)
                if side in ("left", "right"):
                    return sk.noise(bl[2], 2) if v["sleeves"] != "puff_long" or y > 1 else sk.noise(skin, 2)
                return sk.noise(skin, 2) if y < 2 else sk.noise(bl[3], 2)
            if y < 6:
                return bl[3] if (x + y) % 2 else bl[2]                   # the frill of the blouse
            if y < 9:
                return sk.noise(bod if v["bodice"] != v["blouse"] else bl[2], 2)
            if y < 19:
                return corset_px(x, y, W)
            # below the corset
            bt = v["bottom"]
            if bt == "bodysuit":
                return sk.noise(shade(bod, -0.05 if (x + y) % 5 else 0.05), 2)
            if bt == "shorts":
                return sk.noise(v["shorts"], 2) if y < 21 else (shade(LEATHER, -0.1) if y < 22 else sk.noise(v["shorts"], 2))
            sk_ = v["skirt"]
            return madras(x, y) if sk_ == "madras" else sk.noise(sk_, 2)
        s.rect(0, 0, W, H, px)
    sk.f("body", "top").fill(lambda x, y: sk.noise(skin, 2))
    sk.f("body", "bottom").fill(sk.noise(v["skirt"] if isinstance(v.get("skirt"), tuple) else bod, 2))
    # the overlay: the corset stands out of the body, a belt or a sash
    for side in ("front", "back", "left", "right", "top", "bottom"):
        sk.f("jacket", side).clear()
    for side in ("front", "back", "left", "right"):
        s = sk.f("jacket", side)
        s.rect(0, 9, s.W, 19, lambda x, y, W=s.W: corset_px(x, y, W))
        s.rect(0, 9, s.W, 10, lambda x, y: shade(c1, -0.3))
        s.rect(0, 18, s.W, 19, lambda x, y: shade(c1, -0.3))
        if v["flags"] & SASH:
            s.rect(0, 19, s.W, 22, lambda x, y: sk.noise(v["sash"], 2))
            if side == "front":
                s.rect(s.W // 2 - 2, 19, s.W // 2 + 2, 22, lambda x, y: GOLD if x in (s.W // 2 - 2, s.W // 2 + 1) or y in (19, 21) else (60, 40, 20))
        if v["flags"] & POUCHES:
            s.rect(0, 19, s.W, 21, lambda x, y: (90, 60, 36) if x % 4 else GOLD)
            if side == "front":
                s.rect(s.W // 2 - 2, 19, s.W // 2 + 2, 21, GOLD)
    # the bust: the bodice's neckline
    def bust_px(x, y, s, W, H):
        cloth = bod if v["bodice"] != v["blouse"] else bl[2]
        if s == "top":
            # the frill of the blouse along the neckline
            return bl[3] if (x + y) % 2 else bl[2]
        if s == "bottom":
            return shade(cloth, -0.25)
        if s == "front":
            if y < 2:
                return bl[3] if (x + y) % 2 else bl[2]
            if abs(x - (W - 1) / 2.0) < 0.6:
                return shade(cloth, -0.3)                  # the seam down the middle of the bodice
            if y == H - 1:
                return shade(cloth, -0.18)
            return sk.noise(shade(cloth, 0.06) if y < H // 2 else cloth, 2)
        if y < 2:
            return bl[2]
        return sk.noise(shade(cloth, -0.08), 2)
    for side in ("front", "back", "left", "right", "top", "bottom"):
        s = sk.f("bust", side)
        s.rect(0, 0, s.W, s.H, lambda x, y, n=side, W=s.W, H=s.H: bust_px(x, y, n, W, H))
    # pouches, the sash's end
    for c in ("pouch_r", "pouch_l"):
        sk.all(c, lambda s, n: s.fill(lambda x, y: GOLD if (n == "front" and x == s.W // 2 and y == 1) else (96, 62, 38) if (x + y) % 4 else (80, 50, 30)))
    if "sash" in v:
        sk.all("sash_tail", lambda s, n: s.fill(lambda x, y: (None if (n in ("front", "back") and y >= s.H - 2 and (x + y) % 3 == 0) else sk.noise(v["sash"], 2))))


def paint_skirt(sk, v):
    if not v["flags"] & SKIRT:
        return
    col = v["skirt"]
    for c in ("skirt_front", "skirt_back", "skirt_left", "skirt_right"):
        for side in ("front", "back", "left", "right", "top", "bottom"):
            s = sk.f(c, side)
            W, H = s.W, s.H

            def px(x, y, side=side, W=W, H=H):
                inner = (side == "back" and c == "skirt_front") or (side == "front" and c == "skirt_back")
                if v.get("points") and side in ("front", "back", "left", "right") and y > H - 7:
                    # handkerchief points: the hem in triangles
                    k = (x % 8)
                    depth = 7 - abs(k - 4) * 2
                    if y > H - 7 + max(0, depth):
                        return None
                if v.get("lining") and inner:
                    return sk.noise(v["lining"], 2)
                if col == "madras":
                    return madras(x, y)
                base = shade(col, 0.05 if x % 4 == 0 else -0.04 if x % 4 == 2 else 0)
                if v.get("hem") and y >= H - 2:
                    return v["hem"]
                return sk.noise(base, 2)
            s.rect(0, 0, W, H, px)


def paint_arms(sk, v):
    skin = SKIN[v["skin"]]
    bl = ramp(v["blouse"], 5, 0.35)
    kind = v["sleeves"]
    for arm in ("right_arm", "left_arm"):
        for side in ("front", "back", "left", "right", "top", "bottom"):
            s = sk.f(arm, side)
            H = s.H

            def px(x, y, side=side, H=H):
                if side == "top":
                    return sk.noise(bl[2], 2) if kind != "puff_short" else sk.noise(skin, 2)
                if side == "bottom":
                    return sk.noise(skin, 2)
                if kind == "puff_long":
                    if y >= H - 4:
                        return sk.noise(skin, 2)
                    if y >= H - 7:
                        return bl[3] if (x + y) % 2 else bl[2]                # the ruffled cuff
                    return sk.noise(bl[2] if (x + y // 2) % 5 else bl[1], 2)
                if kind == "puff_half":
                    if y < 13:
                        return sk.noise(bl[2] if (x + y // 2) % 5 else bl[1], 2)
                    if y < 15 and v.get("ribbon"):
                        return v["ribbon"]
                    return sk.noise(skin, 2)
                return sk.noise(skin, 2)
            s.rect(0, 0, s.W, s.H, px)
        if v.get("madras"):
            # gold bangles
            for side in ("front", "back", "left", "right"):
                sk.f(arm, side).rect(0, 18, 6 if side in ("front", "back") else 8, 20, lambda x, y: GOLD if (x + y) % 2 else shade(GOLD, 0.2))
    for sleeve in ("right_sleeve", "left_sleeve"):
        for side in ("front", "back", "left", "right", "top", "bottom"):
            sk.f(sleeve, side).clear()
    for c in ("puff_r", "puff_l"):
        if kind == "puff_short":
            sk.all(c, lambda s, n: s.fill(lambda x, y: (bl[3] if (x + y) % 2 else bl[2]) if y < 6 else None))
        else:
            sk.all(c, lambda s, n: s.fill(lambda x, y: sk.noise(bl[3] if (x * 2 + y) % 6 else bl[2], 2)))


def paint_legs(sk, v):
    skin = SKIN[v["skin"]]
    boots = v["boots"]
    br = ramp(boots, 5, 0.4)
    for leg in ("right_leg", "left_leg"):
        for side in ("front", "back", "left", "right", "top", "bottom"):
            s = sk.f(leg, side)
            H = s.H

            def px(x, y, side=side, H=H):
                if side == "bottom":
                    return br[1]
                kind = v["legs"]
                if v["bottom"] == "bodysuit" and y < 3:
                    return sk.noise(v["bodice"], 2)
                if v["bottom"] == "shorts" and y < 5:
                    return sk.noise(v["shorts"], 2)
                if kind == "thigh_boots" and y >= 6:
                    return br[2] if (x + y) % 7 else br[3]
                if kind == "knee_boots" and y >= 12:
                    return br[2] if (x + y) % 7 else br[3]
                if kind == "sandals" and y >= 21:
                    return br[2] if y % 2 else sk.noise(skin, 2)
                return sk.noise(skin, 2)
            s.rect(0, 0, s.W, s.H, px)
    for boot in ("right_boot", "left_boot"):
        for side in ("front", "back", "left", "right", "top", "bottom"):
            sk.f(boot, side).clear()
        if v["legs"] in ("thigh_boots", "knee_boots"):
            top = 6 if v["legs"] == "thigh_boots" else 12
            for side in ("front", "back", "left", "right"):
                sk.f(boot, side).rect(0, top, 8, top + 2, br[3])
            sk.f(boot, "bottom").fill(br[0])


def paint(ps, v):
    sk = Skin(ps)
    paint_head(sk, v)
    paint_body(sk, v)
    paint_skirt(sk, v)
    paint_arms(sk, v)
    paint_legs(sk, v)
    return sk.finish()


def hidden_for(flags):
    out = set()
    for f, names in FLAG_PARTS.items():
        if not flags & f:
            out.update(names)
    return out


def main():
    ps = parts()
    pack(ps)
    java = ["package dev.thievestides.client;", "",
            "import net.minecraft.client.model.geom.PartPose;", "import net.minecraft.client.model.geom.builders.CubeDeformation;",
            "import net.minecraft.client.model.geom.builders.CubeListBuilder;", "import net.minecraft.client.model.geom.builders.LayerDefinition;",
            "import net.minecraft.client.model.geom.builders.MeshDefinition;", "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
            "/** Generated by tools/make_artists.py. Do not edit by hand. */", "public final class ArtistMeshes {", "    private ArtistMeshes() {}", "",
            java_layer("artist", ps), "",
            "    /** Per variant: which pieces she wears (bits: %s). */" % ", ".join("%d %s" % (i, n) for i, n in enumerate(
                ("skirt", "long hair", "bandana", "top hat", "tricorne", "headwrap", "flower", "pouches", "sash", "earrings", "side locks"))),
            "    public static final int[] FLAGS = {%s};" % ", ".join(str(v["flags"]) for v in VARIANTS), "}"]
    out = os.path.join(ROOT, "src", "main", "java", "dev", "thievestides", "client", "ArtistMeshes.java")
    with open(out, "w") as f:
        f.write("\n".join(java) + "\n")
    shots = []
    for i, v in enumerate(VARIANTS):
        img = paint(ps, v)
        path = os.path.join(ASSETS, "textures", "entity", "cabaret_artist", "%d.png" % i)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path)
        if PREV:
            hid = hidden_for(v["flags"])
            pose = {"right_arm": (0, 0, 0.1), "left_arm": (0, 0, -0.1)}
            shots.append((preview(ps, img, pose, hid, yaw=24), preview(ps, img, pose, hid, yaw=200)))
    if PREV:
        sheet = Image.new("RGB", (600 * 3, 840))
        for k, (a, b) in enumerate(shots):
            sheet.paste(a, ((k % 3) * 600, (k // 3) * 420))
            sheet.paste(b, ((k % 3) * 600 + 300, (k // 3) * 420))
        sheet.save(os.path.join(PREV, "artists.png"))
    print("artists ok")


if __name__ == "__main__":
    main()
