"""
v1.4 art: Behemoth armor (worn layers + icons), sword and warhammer (32x32), smooth Block of Behemoth,
the beacon-style Meteor Beacon (glass / core / base), the falling star, and the Meteor Beacon menu.

    python tools/make_epic_textures.py            # writes the textures
    python tools/make_epic_textures.py --preview  # also writes preview sheets to build/previews/

Clean, hand-structured pixel art: smooth banded shading (light from the top-left), gold trims,
glowing magenta crystal. No random noise on the metal. Needs numpy and Pillow.
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon", "textures")


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


# ----------------------------------------------------------------------------------------- palette
P = {
    "K": hexc("120a1a"),  # outline
    "1": hexc("1d1029"),  # plate, darkest
    "2": hexc("2b173d"),
    "3": hexc("3d2156"),
    "4": hexc("552e75"),
    "5": hexc("713f97"),
    "6": hexc("9a66c4"),  # plate edge highlight
    "n": hexc("5e4012"),  # gold shadow
    "g": hexc("a87a26"),  # gold
    "G": hexc("dcb453"),  # gold light
    "Y": hexc("fff0b8"),  # gold shine
    "c": hexc("6d0d3f"),  # crystal deep
    "m": hexc("c81f69"),  # crystal
    "M": hexc("ff5fae"),  # crystal light
    "W": hexc("ffe3f2"),  # crystal core
    "b": hexc("2a1a12"),  # leather dark
    "B": hexc("4a3020"),  # leather
    "w": hexc("ffffff"),
}


def save(img, *parts):
    path = os.path.join(TEX, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print(os.path.relpath(path, ROOT), img.size)


def paint(img, x0, y0, rows):
    """Paints a block of rows. '.' = keep what is there, ' ' = transparent."""
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            img.putpixel((x0 + x, y0 + y), (0, 0, 0, 0) if ch == " " else P[ch])


def plate(img, x0, y0, w, h, light=0.0, levels="12345", flip=False):
    """Smooth banded plate: lighter at the top-left (or top-right if flip), darker at the bottom."""
    for y in range(h):
        for x in range(w):
            u = (w - 1 - x) / max(1, w - 1) if flip else x / max(1, w - 1)
            v = y / max(1, h - 1)
            t = 0.62 - 0.42 * v - 0.22 * u + light
            i = int(round(t * (len(levels) - 1)))
            i = max(0, min(len(levels) - 1, i))
            img.putpixel((x0 + x, y0 + y), P[levels[i]])


# ============================================================================== armor (64x32)
# UV (64x32): head 8x8x8 @ (0,0), hat @ (32,0), body 8x12x4 @ (16,16), arm 4x12x4 @ (40,16), leg 4x12x4 @ (0,16).
# Box layout: [top][bottom] on the first row, then [right][front][left][back] below.

def box_faces(u, v, w, h, d):
    """Returns dict face -> (x, y, width, height) for a box texture at (u, v)."""
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + d + w + d, v + d, w, h),
    }


HEAD = box_faces(0, 0, 8, 8, 8)
HAT = box_faces(32, 0, 8, 8, 8)
BODY = box_faces(16, 16, 8, 12, 4)
ARM = box_faces(40, 16, 4, 12, 4)
LEG = box_faces(0, 16, 4, 12, 4)


def armor_layer_1():
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))

    # ---------------- helmet: closed great helm, gold crest and brow, glowing visor slit, gold wings
    x, y, w, h = HEAD["front"]
    plate(img, x, y, w, h, 0.08)
    paint(img, x, y, [
        "...Gg...",
        "6..Gg..3",
        "gGGYGGgn",
        "KMWMMWMK",
        "..KmmK..",
        "...cc...",
        "g..KK..n",
        "gg....nn",
    ])
    for face, flip in (("right", False), ("left", True)):
        x, y, w, h = HEAD[face]
        plate(img, x, y, w, h, 0.0, flip=not flip)
        rows = [        # columns: back ... front
            "........",
            "6.......",
            "nggGGGGG",
            "K....KMK",
            "........",
            ".2....K.",
            ".1...Kg.",
            "nn...ngg",
        ]
        paint(img, x, y, [r[::-1] for r in rows] if flip else rows)
    x, y, w, h = HEAD["back"]
    plate(img, x, y, w, h, -0.06, flip=True)
    paint(img, x, y, [
        "...Gg...",
        "...Gg...",
        "nggGGGgn",
        "...mM...",
        "...Gg...",
        "...cm...",
        "........",
        "nn....nn",
    ])
    x, y, w, h = HEAD["top"]
    plate(img, x, y, w, h, 0.14)
    paint(img, x, y, [
        "...Gg...",
        "..KGgK..",
        "..KYgK..",
        "..KYgK..",
        "..KYgK..",
        "..KYgK..",
        "..KGgK..",
        "...Gg...",
    ])
    # hat layer, floating a little outside: crest fin, forehead jewel, swept-back gold wings
    paint(img, *HAT["top"][:2], [
        "   ng   ",
        "   Gg   ",
        "   YG   ",
        "   YG   ",
        "   YG   ",
        "   YG   ",
        "   Gg   ",
        "   Gg   ",
    ])
    paint(img, *HAT["front"][:2], [
        "   Gg   ",
        "   gn   ",
    ])
    paint(img, *HAT["back"][:2], [
        "   Gg   ",
        "   gn   ",
    ])
    for face, flip in (("right", False), ("left", True)):
        rows = [        # back ... front
            "Yg      ",
            "GGgn    ",
            " nGGgn  ",
            "   ngGGn",
            "     nn ",
        ]
        paint(img, *HAT[face][:2], [r[::-1] for r in rows] if flip else rows)

    # ---------------- chestplate: gold collar, pectoral plates framed by a gold V, glowing core, segmented abs
    x, y, w, h = BODY["front"]
    plate(img, x, y, w, h, 0.06)
    paint(img, x, y, [
        "nGGYYGGn",
        "6g5..4g2",
        "5.g..g.3",
        "4..gg..2",
        "4.KmMK.2",
        "3KmWWcK2",
        "3.KccK.2",
        "1111K111",
        "65.55.43",
        "1111K111",
        "54.44.32",
        "1......1",
    ])
    x, y, w, h = BODY["back"]
    plate(img, x, y, w, h, -0.04, flip=True)
    paint(img, x, y, [
        "nGGGGGGn",
        "...KK...",
        "..KMmK..",
        "...gn...",
        "..KMmK..",
        "...gn...",
        "..KmcK..",
        "1111K111",
        "........",
        "1111K111",
        "........",
        "1......1",
    ])
    for face, flip in (("right", False), ("left", True)):
        x, y, w, h = BODY[face]
        plate(img, x, y, w, h, -0.02, flip=flip)
        rows = ["gGGn", "....", "....", "....", "....", "....", "....", "1111", "....", "1111", "....", "1..1"]
        paint(img, x, y, [r[::-1] for r in rows] if flip else rows)
    x, y, w, h = BODY["top"]
    plate(img, x, y, w, h, 0.16)
    paint(img, x, y, ["nGGGGGGn", "........", "........", "nGGYYGGn"])

    # ---------------- arms: big pauldron (gold rim, crystal on the outside), mail, vambrace with a gem
    paint(img, *ARM["top"][:2], [
        "gGGg",
        "G65n",
        "G54n",
        "gnnn",
    ])
    paint(img, *ARM["bottom"][:2], ["2222", "2112", "2112", "2222"])
    for face, light in (("right", 0.10), ("front", 0.06), ("left", -0.14), ("back", -0.06)):
        x, y, w, h = ARM[face]
        plate(img, x, y, w, h, light)
        outer = face == "right"
        paint(img, x, y, [
            "6556" if outer else "6554",
            ".MW." if outer else "....",
            ".cm." if outer else "....",
            "gGGn",
            "KKKK",
            "2323",
            "3232",
            "6555",
            "....",
            ".Mm." if face in ("right", "front") else "....",
            "....",
            "ngGn",
        ])

    # ---------------- boots: gold cuff, plated shin, gold toe cap, heavy sole
    for face, light in (("right", 0.04), ("front", 0.08), ("left", -0.12), ("back", -0.06)):
        x, y, w, h = LEG[face]
        plate(img, x, y + 6, w, 6, light - 0.08)
        paint(img, x, y + 6, [
            "ngGn",
            "6555",
            ".mM." if face == "right" else "....",
            "....",
            "gGGn" if face == "front" else "....",
            "KnnK",
        ])
    paint(img, *LEG["bottom"][:2], ["KnnK", "n11n", "n11n", "KnnK"])
    return img


def armor_layer_2():
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    # ---------------- belt (body box, waist rows only; hidden under the chestplate when both are worn)
    for face in ("front", "back", "right", "left"):
        x, y, w, h = BODY[face]
        flip = face in ("left", "back")
        plate(img, x, y + 8, w, 4, -0.05, flip=flip)
        if face == "front":
            paint(img, x, y + 8, ["nGGYYGGn", "1KgMWgK1", "..KnnK..", "1......1"])
        elif face == "back":
            paint(img, x, y + 8, ["nGGGGGGn", "........", "........", "1......1"])
        else:
            paint(img, x, y + 8, ["gGGn" if not flip else "nGGg", "....", "....", "1..1"])
    # ---------------- legs: thigh plates, gold knee cop with a gem (rows 4..6), shin under the boots
    for face, light in (("right", 0.08), ("front", 0.10), ("left", -0.12), ("back", -0.06)):
        x, y, w, h = LEG[face]
        plate(img, x, y, w, 10, light)
        knee = face in ("front", "right")
        paint(img, x, y, [
            "6555",
            "....",
            ".m.." if face == "right" else "....",
            "1111",
            "gGGn" if knee else "6555",
            "nMWn" if face == "front" else "....",
            "nggn" if knee else "1111",
            "....",
            "....",
            "1..1",
        ])
    plate(img, *LEG["top"], 0.0)
    return img


# ============================================================================== armor icons (16x16)
HELMET_ICON = [
    "................",
    "................",
    ".......Gg.......",
    "..Yg.KKGgKK.gY..",
    "..GGK556g43KnG..",
    "...gK54Gg32Kg...",
    "....KgGYGGgK....",
    "....KMWMMWMK....",
    "....K4KmmK2K....",
    "....K53cc32K....",
    "....Kg3KK2nK....",
    ".....Kg..nK.....",
    "......K..K......",
    "................",
    "................",
    "................",
]
CHESTPLATE_ICON = [
    "................",
    "..KKKKK..KKKKK..",
    ".KgGGG6KK4gggnK.",
    ".KG6MW5GG4mcgnK.",
    ".KngGGnYYngggnK.",
    "..KKK5g44g3KKK..",
    "....K4KmMK2K....",
    "....K3mWWc2K....",
    "....K4KccK2K....",
    "....K1111K1K....",
    "....K65.543K....",
    "....K1111K1K....",
    "....K544332K....",
    ".....KKKKKK.....",
    "................",
    "................",
]
LEGGINGS_ICON = [
    "................",
    "................",
    "....KKKKKKKK....",
    "....KnGMWGnK....",
    "....K655K43K....",
    "....K5m4K42K....",
    "....K111K11K....",
    "....KgGnKgnK....",
    "....KMWnKmnK....",
    "....Kggn Kng K..".replace(" ", "")[:16],
    "....K543K32K....",
    "....K432K21K....",
    "....KKKKKKKK....",
    "................",
    "................",
    "................",
]
BOOTS_ICON = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "....KKKK.KKKK...",
    "....KngGKKgGnK..",
    "....K655KK554K..",
    "....K5mMKK4m3K..",
    "....K543KK432K..",
    "...KK543KK4322K.",
    "..KgGGgnKKgGgnnK",
    "..KKnnnnKKnnnnKK",
    "...KKKKKK.KKKKK.",
    "................",
    "................",
]


def icon(rows):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        row = (row + "." * 16)[:16]
        for x, ch in enumerate(row):
            if ch not in ". ":
                img.putpixel((x, y), P[ch])
    return img


# ============================================================================== weapons (32x32, diagonal)
# Diagonal coordinates: a = x - y (along the weapon, -31 = bottom-left, +31 = top-right),
# p = x + y - 31 (across it; negative = top-left side, which catches the light).

def diag_canvas(shape):
    """shape(a, p) -> palette char or None. Adds a dark outline around the silhouette."""
    grid = {}
    for y in range(32):
        for x in range(32):
            ch = shape(x - y, x + y - 31)
            if ch:
                grid[(x, y)] = ch
    out = dict(grid)
    for (x, y), ch in grid.items():
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in grid and 0 <= q[0] < 32 and 0 <= q[1] < 32:
                out[q] = "K"
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for (x, y), ch in out.items():
        img.putpixel((x, y), P[ch])
    return img


def sword_shape(a, p):
    ap = abs(p)
    # pommel: a crystal held in gold
    if -30 <= a <= -24:
        r = abs(a + 27) + ap
        if r <= 1:
            return "W" if r == 0 else "M"
        if r <= 2:
            return "m"
        if r <= 3:
            return "G" if p < 0 else ("g" if p == 0 else "n")
        return None
    # grip: wrapped leather with gold rings
    if -23 <= a <= -14:
        if ap <= 1:
            if (a + 23) % 4 == 0:
                return "G" if p < 0 else "g" if p == 0 else "n"
            return "B" if p < 0 else "b"
        return None
    # crossguard: a wide gold bar, its wings sweep up along the blade, a crystal in the middle
    if -13 <= a <= -6:
        if ap <= 1 and -12 <= a <= -9:
            return "W" if (p == 0 and a == -11) else "M" if ap == 0 else "m"
        if ap <= 9:
            lo = -13 + max(0, ap - 4)
            hi = lo + 2
            if lo <= a <= hi:
                if ap >= 8:
                    return "M" if a == hi else "m"   # crystal tips
                if a == hi:
                    return "n" if p > 0 else "G"
                return "Y" if (p < 0 and a == lo + 1) else "G" if p < 0 else "g"
        return None
    # blade: broad dark violet steel, bright lit edge, glowing fuller, a white glint
    if -5 <= a <= 29:
        if a <= 14:
            half = 4
        else:
            half = max(0, 4 - (a - 14 + 2) // 4)
        if ap > half:
            return None
        if p == 0 and a <= 20:
            return "W" if a in (-3, 7, 17) else "M"
        if p == -half:
            return "w" if 18 <= a <= 22 else "6"
        if p == half:
            return "2"
        if p < 0:
            return "6" if p == -half + 1 and a % 5 == 0 else "5"
        return "4" if p == 1 else "3"
    return None


def warhammer_shape(a, p):
    ap = abs(p)
    # pommel crystal
    if -30 <= a <= -25:
        r = abs(a + 27) + ap
        if r <= 1:
            return "W" if r == 0 else "M"
        if r <= 3:
            return "G" if p < 0 else "n" if p > 0 else "g"
        return None
    # grip: leather with gold bands
    if -24 <= a <= -13:
        if ap <= 1:
            if (a + 24) % 4 == 0:
                return "G" if p < 0 else "g" if p == 0 else "n"
            return "B" if p < 0 else "b"
        return None
    # shaft: dark steel with a glowing vein, gold collars
    if -12 <= a <= 6:
        if ap <= 1:
            if p == 0:
                return "M" if a % 6 == 0 else "m" if a % 3 == 0 else "4"
            return "5" if p < 0 else "2"
        if ap == 2 and a in (-12, -11, 5, 6):
            return "G" if p < 0 else "n"
        return None
    # head: a massive block across the shaft
    if 7 <= a <= 22:
        if ap <= 10:
            if ap >= 9:                                   # gold striking faces
                if a in (7, 22):
                    return "n"
                return "Y" if (p < 0 and 12 <= a <= 15) else "G" if p < 0 else "g"
            if ap == 8 or a in (7, 22):                   # gold frame
                return "G" if p < 0 and a != 7 else "g" if p < 0 else "n"
            d = abs(a - 14.5) + ap
            if d <= 1.5:
                return "W"
            if d <= 3:
                return "M"
            if d <= 4.5:
                return "m"
            if d <= 5.5:
                return "c"
            if a in (8, 21) or ap == 7:                   # inner bevel
                return "6" if (p < 0 or a == 21) else "2"
            return "5" if p < -3 else "4" if p < 0 else "3" if p <= 3 else "2"
        if ap == 11 and 11 <= a <= 18:                    # studs on the faces
            return "6" if p < 0 else "3"
        if ap == 12 and 13 <= a <= 16:
            return "5" if p < 0 else "2"
        return None
    # top spike
    if 23 <= a <= 28:
        half = 1 if a <= 25 else 0
        if ap <= half:
            return "6" if p < 0 else "5" if p == 0 else "3"
    return None


# ============================================================================== blocks
def behemoth_block():
    """Polished Behemoth metal: a clean bevelled frame, a smooth sheen, a small inlaid star."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            t = 0.55 - 0.30 * (x + y) / 30.0
            img.putpixel((x, y), P["34"[0] if t < 0.42 else "4"])
    plate(img, 1, 1, 14, 14, 0.06, levels="2345")
    paint(img, 0, 0, [
        "5555555555555554",
        "5..............2",
        "5..............2",
        "5..............2",
        "5..............2",
        "5..............2",
        "5......m.......2",
        "5.....mMm......2",
        "5......m.......2",
        "5..............2",
        "5..............2",
        "5..............2",
        "5..............2",
        "5..............2",
        "5..............2",
        "5222222222222221",
    ])
    # a soft diagonal sheen across the polished face
    for i in range(3, 9):
        x, y = i + 2, 11 - i
        if 1 <= x <= 14 and 1 <= y <= 14:
            img.putpixel((x, y), P["5"])
    for i in range(5, 8):
        x, y = i + 5, 13 - i
        img.putpixel((x, y), P["5"])
    # engraved inner frame
    for i in range(3, 13):
        img.putpixel((i, 3), P["3"])
        img.putpixel((3, i), P["3"])
        img.putpixel((i, 12), P["5"])
        img.putpixel((12, i), P["5"])
    img.putpixel((7, 7), P["W"])
    return img


def beacon_glass():
    """Like vanilla glass, but with a pale lavender frame and moonlit streaks. Transparent inside."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    frame = hexc("d9c2f0")
    light = hexc("f4eaff")
    dim = hexc("a98bcf")
    for i in range(16):
        for (x, y) in ((i, 0), (0, i), (i, 15), (15, i)):
            img.putpixel((x, y), frame)
    for i in range(1, 15):
        img.putpixel((i, 0), light if i < 6 else frame)
        img.putpixel((0, i), light if i < 6 else frame)
        img.putpixel((i, 15), dim)
        img.putpixel((15, i), dim)
    for (x, y) in ((3, 3), (4, 2), (2, 4), (11, 12), (12, 11), (5, 5)):
        img.putpixel((x, y), light)
    for (x, y) in ((13, 3), (12, 4)):
        img.putpixel((x, y), dim)
    return img


def beacon_core():
    """The heart of the beacon: a faceted violet crystal with a pink four-pointed star (used area 3..12 x 2..12)."""
    img = Image.new("RGBA", (16, 16), P["3"])
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            adx, ady = abs(dx), abs(dy)
            facet = "5" if dx + dy < -1 else "4" if dx + dy < 2 else "3"
            if adx + ady > 7.5:
                facet = "2"
            ch = facet
            if adx + ady <= 1:
                ch = "W"
            elif adx + ady <= 2:
                ch = "M"
            elif (adx < 1 and ady <= 4.5) or (ady < 1 and adx <= 4.5):
                ch = "M" if max(adx, ady) <= 3 else "m"
            elif abs(adx - ady) < 0.6 and adx <= 2.5:
                ch = "m"
            img.putpixel((x, y), P[ch])
    for i in range(3, 13):
        img.putpixel((i, 2), P["6"])
        img.putpixel((3, i), P["6"])
        img.putpixel((i, 12), P["2"])
        img.putpixel((12, i), P["2"])
    return img


def beacon_base():
    """Replaces the obsidian: dark violet stone with magenta veins and a gold rim (sides use rows 13..15)."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), P["1" if (x * 7 + y * 3) % 5 else "2"])
    # top: veins radiating from the middle + gold ring at the edge of the used area (2..13)
    for i in range(2, 14):
        for (x, y) in ((i, 2), (2, i), (i, 13), (13, i)):
            img.putpixel((x, y), P["g"])
    for (x, y) in ((4, 4), (5, 5), (11, 4), (10, 5), (4, 11), (5, 10), (11, 11), (10, 10)):
        img.putpixel((x, y), P["m"])
    for (x, y) in ((6, 6), (9, 6), (6, 9), (9, 9)):
        img.putpixel((x, y), P["M"])
    # sides: rows 13..15 -> gold trim on top, dark stone with a vein below
    for x in range(16):
        img.putpixel((x, 13), P["G" if x % 4 else "g"])
        img.putpixel((x, 14), P["2" if x % 5 else "m"])
        img.putpixel((x, 15), P["1"])
    return img


# ============================================================================== falling star (entity)
def falling_star(size=32):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    white, pink, violet = np.array([255, 245, 252]), np.array([255, 120, 200]), np.array([190, 80, 240])
    for y in range(size):
        for x in range(size):
            dx, dy = abs(x - c) / c, abs(y - c) / c
            rays = max(math.exp(-dy * 14) * max(0, 1 - dx), math.exp(-dx * 14) * max(0, 1 - dy))
            diag = math.exp(-abs(dx - dy) * 10) * max(0, 1 - (dx + dy) * 1.3) * 0.55
            core = max(0, 1 - math.hypot(dx, dy) * 3.2)
            v = min(1.0, rays + diag + core)
            if v < 0.04:
                continue
            if v > 0.7:
                col = white
            elif v > 0.35:
                f = (v - 0.35) / 0.35
                col = pink * (1 - f) + white * f
            else:
                f = v / 0.35
                col = violet * (1 - f) + pink * f
            img.putpixel((x, y), (int(col[0]), int(col[1]), int(col[2]), int(255 * min(1, v * 1.4))))
    return img


def falling_star_halo(size=32):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            r = math.hypot(x - c, y - c) / c
            if r >= 1:
                continue
            a = (1 - r) ** 2.2
            img.putpixel((x, y), (205, 95, 245, int(150 * a)))
    return img


# ============================================================================== Meteor Beacon menu (256x256)
def beacon_gui():
    W, H = 232, 200
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    rng = np.random.default_rng(14)
    top, bottom = np.array([28, 14, 44]), np.array([10, 6, 20])
    px = img.load()
    for y in range(H):
        for x in range(W):
            t = y / (H - 1)
            col = top * (1 - t) + bottom * t
            # faint nebulae
            for (nx, ny, r, tint) in ((60, 70, 70, (60, 20, 70)), (180, 140, 80, (70, 15, 55)), (150, 30, 50, (40, 20, 70))):
                d = math.hypot(x - nx, y - ny) / r
                if d < 1:
                    col = col + np.array(tint) * (1 - d) ** 2 * 0.6
            px[x, y] = (int(min(255, col[0])), int(min(255, col[1])), int(min(255, col[2])), 255)
    for _ in range(140):
        x, y = int(rng.integers(4, W - 4)), int(rng.integers(4, H - 4))
        b = int(rng.integers(120, 255))
        px[x, y] = (b, int(b * 0.9), 255, 255)
    for _ in range(10):  # a few twinkling crosses
        x, y = int(rng.integers(10, W - 10)), int(rng.integers(10, H - 10))
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            px[x + dx, y + dy] = (255, 235, 255, 255) if (dx, dy) == (0, 0) else (200, 150, 255, 255)

    d = ImageDraw.Draw(img)
    # frame: dark outer, gold inner line, corner gems
    d.rectangle([0, 0, W - 1, H - 1], outline=(18, 10, 26, 255))
    d.rectangle([1, 1, W - 2, H - 2], outline=(58, 34, 84, 255))
    d.rectangle([3, 3, W - 4, H - 4], outline=(185, 139, 44, 255))
    d.line([4, 4, W - 5, 4], fill=(232, 196, 99, 255))
    d.line([4, 4, 4, H - 5], fill=(232, 196, 99, 255))
    for (cx, cy) in ((3, 3), (W - 4, 3), (3, H - 4), (W - 4, H - 4)):
        d.polygon([(cx, cy - 4), (cx + 4, cy), (cx, cy + 4), (cx - 4, cy)], fill=(185, 139, 44, 255))
        d.polygon([(cx, cy - 2), (cx + 2, cy), (cx, cy + 2), (cx - 2, cy)], fill=(255, 95, 174, 255))

    def inset(x0, y0, x1, y1):
        box = Image.new("RGBA", (x1 - x0, y1 - y0), (20, 11, 32, 170))
        img.alpha_composite(box, (x0, y0))
        d.rectangle([x0, y0, x1 - 1, y1 - 1], outline=(70, 46, 100, 255))
        d.line([x0 + 1, y1 - 2, x1 - 2, y1 - 2], fill=(34, 20, 50, 255))

    # header divider (gold, fading at the ends)
    for x in range(14, W - 14):
        f = 1 - abs((x - W / 2) / (W / 2 - 14)) ** 2
        px[x, 34] = (int(185 * f + 20), int(139 * f + 10), int(44 * f + 30), 255)
    inset(8, 37, 96, 124)
    inset(98, 37, 224, 124)
    inset(8, 126, 224, 158)
    return img


# ============================================================================== previews
def affine_paste(canvas, tex, origin, u_vec, v_vec, shade=1.0):
    """Draws tex onto the parallelogram origin + s*u_vec + t*v_vec (s, t in 0..1)."""
    w, h = tex.size
    m = np.array([[u_vec[0] / w, v_vec[0] / h], [u_vec[1] / w, v_vec[1] / h]])
    inv = np.linalg.inv(m)
    a, b = inv[0]
    d_, e = inv[1]
    c = -(a * origin[0] + b * origin[1])
    f = -(d_ * origin[0] + e * origin[1])
    if shade != 1.0:
        arr = np.array(tex).astype(float)
        arr[..., :3] *= shade
        tex = Image.fromarray(arr.clip(0, 255).astype(np.uint8), "RGBA")
    warped = tex.transform(canvas.size, Image.AFFINE, (a, b, c, d_, e, f), resample=Image.NEAREST)
    xs = [origin[0], origin[0] + u_vec[0], origin[0] + v_vec[0], origin[0] + u_vec[0] + v_vec[0]]
    ys = [origin[1], origin[1] + u_vec[1], origin[1] + v_vec[1], origin[1] + u_vec[1] + v_vec[1]]
    mask = Image.new("L", canvas.size, 0)
    ImageDraw.Draw(mask).polygon(list(zip([xs[0], xs[1], xs[3], xs[2]], [ys[0], ys[1], ys[3], ys[2]])), fill=255)
    warped.putalpha(Image.fromarray(np.minimum(np.array(warped.getchannel("A")), np.array(mask))))
    canvas.alpha_composite(warped)


def crop(img, rect, flip=False):
    x, y, w, h = rect
    c = img.crop((x, y, x + w, y + h))
    return c.transpose(Image.FLIP_LEFT_RIGHT) if flip else c


PARTS = [  # (layer, faces, pos (x, y, z) of the min corner, size (w, h, d), mirrored, group)
    ("base", LEG, (-4, 0, -2), (4, 12, 4), False, "rleg"),
    ("base", LEG, (0, 0, -2), (4, 12, 4), True, "lleg"),
    ("base", BODY, (-4, 12, -2), (8, 12, 4), False, "body"),
    ("base", ARM, (-8, 12, -2), (4, 12, 4), False, "rarm"),
    ("base", ARM, (4, 12, -2), (4, 12, 4), True, "larm"),
    ("base", HEAD, (-4, 24, -4), (8, 8, 8), False, "head"),
]
INFLATE = {"l2": 0.5, "l1": 1.0, "hat": 1.5}


def armor_parts(l1, l2):
    """Every box of a player wearing the full set, inner to outer within each body part."""
    base = Image.new("RGBA", (64, 32), (128, 128, 132, 255))
    out = []
    for _, faces, pos, size, mirror, group in PARTS:
        layers = [(base, faces, 0.0)]
        if group in ("rleg", "lleg"):
            layers += [(l2, faces, INFLATE["l2"]), (l1, faces, INFLATE["l1"])]
        elif group == "body":
            layers += [(l2, faces, INFLATE["l2"]), (l1, faces, INFLATE["l1"])]
        elif group in ("rarm", "larm"):
            layers += [(l1, faces, INFLATE["l1"])]
        else:
            layers += [(l1, faces, INFLATE["l1"]), (l1, HAT, INFLATE["hat"])]
        for tex, f, inf in layers:
            p_ = (pos[0] - inf / 2, pos[1] - inf / 2, pos[2] - inf / 2)
            s_ = (size[0] + inf, size[1] + inf, size[2] + inf)
            out.append((tex, f, p_, s_, mirror, group))
    return out


def flat_view(l1, l2, view, k=11):
    """Orthographic front or back view (a 'paper doll')."""
    canvas = Image.new("RGBA", (int(20 * k), int(36 * k)), (44, 48, 56, 255))
    for tex, faces, pos, size, mirror, group in armor_parts(l1, l2):
        x, y, z = pos
        w, h, d = size
        face = crop(tex, faces["front" if view == "front" else "back"], mirror)
        sx = x if view == "front" else -(x + w)
        X0 = canvas.width / 2 + sx * k
        Y0 = canvas.height - 2 * k - (y + h) * k
        img = face.resize((max(1, int(round(w * k))), max(1, int(round(h * k)))), Image.NEAREST)
        canvas.alpha_composite(img, (int(round(X0)), int(round(Y0))))
    return canvas


def three_quarter_view(l1, l2, k=10):
    """Front-right-top view with the painter's algorithm."""
    canvas = Image.new("RGBA", (int(26 * k), int(42 * k)), (44, 48, 56, 255))
    ox, oy = canvas.width * 0.42, canvas.height - 6 * k
    ex = np.array([k * 0.92, -k * 0.18])
    ey = np.array([0.0, -k])
    ez = np.array([-k * 0.42, k * 0.22])

    def P_(x, y, z):
        return np.array([ox, oy]) + ex * x + ey * y + ez * z

    parts = armor_parts(l1, l2)
    order = {"lleg": 0, "rleg": 1, "larm": 2, "body": 3, "rarm": 4, "head": 5}
    order = {"larm": 0, "lleg": 1, "body": 2, "rleg": 3, "head": 4, "rarm": 5}
    parts.sort(key=lambda t: order[t[5]])
    for tex, faces, pos, size, mirror, group in parts:
        x, y, z = pos
        w, h, d = size
        front = crop(tex, faces["front"], mirror)
        side = crop(tex, faces["right" if mirror else "left"], mirror)
        topf = crop(tex, faces["top"], mirror)
        affine_paste(canvas, side, P_(x + w, y + h, z + d), -ez * d, -ey * h, shade=0.7)
        affine_paste(canvas, topf, P_(x, y + h, z), ex * w, ez * d, shade=1.12)
        affine_paste(canvas, front, P_(x, y + h, z + d), ex * w, -ey * h, shade=1.0)
    return canvas


def big(img, factor):
    return img.resize((img.width * factor, img.height * factor), Image.NEAREST)


def preview_sheet(l1, l2, icons, sword, hammer, block, glass, core, base, star, halo):
    sheet = Image.new("RGBA", (1240, 900), (32, 34, 40, 255))
    sheet.alpha_composite(flat_view(l1, l2, "front"), (10, 10))
    sheet.alpha_composite(flat_view(l1, l2, "back"), (240, 10))
    sheet.alpha_composite(three_quarter_view(l1, l2), (1240 - 270, 10))
    sheet.alpha_composite(big(l1, 4), (470, 10))
    sheet.alpha_composite(big(l2, 4), (470, 150))
    x = 470
    for ic in icons:
        sheet.alpha_composite(big(ic, 6), (x, 300))
        x += 104
    sheet.alpha_composite(big(sword, 6), (640, 470))
    sheet.alpha_composite(big(hammer, 6), (860, 470))
    sheet.alpha_composite(big(block, 8), (10, 470))
    tiled = Image.new("RGBA", (48, 48))
    for i in range(3):
        for j in range(3):
            tiled.paste(block, (i * 16, j * 16))
    sheet.alpha_composite(big(tiled, 4), (150, 470))
    beacon = Image.new("RGBA", (16, 16), (60, 60, 70, 255))
    beacon.alpha_composite(base.crop((0, 13, 16, 16)), (0, 13))
    beacon.alpha_composite(core.crop((3, 2, 13, 13)), (3, 2))
    beacon.alpha_composite(glass)
    sheet.alpha_composite(big(beacon, 8), (360, 470))
    sheet.alpha_composite(big(glass, 4), (510, 470))
    sheet.alpha_composite(big(core, 4), (510, 550))
    sheet.alpha_composite(big(base, 4), (510, 630))
    night = Image.new("RGBA", (96, 96), (10, 8, 24, 255))
    night.alpha_composite(halo.resize((96, 96), Image.BILINEAR))
    night.alpha_composite(star.resize((60, 60), Image.BILINEAR), (18, 18))
    sheet.alpha_composite(big(night, 2), (10, 690))
    return sheet


# ============================================================================== v1.4.1: epic block, ingot, shard
def epic_block():
    """Block of Behemoth: polished dark plate, gold corner brackets, a gold-ringed crystal heart with a star,
    magenta veins running to the edges. Tiles cleanly in a pyramid."""
    img = Image.new("RGBA", (16, 16))
    plate(img, 0, 0, 16, 16, 0.0, levels="12345")
    px = img.load()
    for i in range(16):
        px[i, 0] = P["5"]
        px[0, i] = P["5"]
        px[i, 15] = P["K"]
        px[15, i] = P["K"]
    for i in range(1, 15):
        px[i, 1] = P["4"] if 1 < i < 14 else px[i, 1]
        px[1, i] = P["4"] if 1 < i < 14 else px[1, i]
        px[i, 14] = P["1"]
        px[14, i] = P["1"]
    # gold corner brackets
    for (cx, cy, dx, dy) in ((2, 2, 1, 1), (13, 2, -1, 1), (2, 13, 1, -1), (13, 13, -1, -1)):
        lit = dx > 0 and dy > 0
        for k in range(3):
            px[cx + dx * k, cy] = P["G" if (lit or dy > 0) else "g"]
            px[cx, cy + dy * k] = P["G" if (lit or dx > 0) else "g"]
        px[cx, cy] = P["Y" if lit else "G" if (dx > 0 or dy > 0) else "n"]
    # crystal heart in a gold diamond
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d == 5:
                px[x, y] = P["G" if (x + y) <= 15 else "n" if (x + y) >= 17 else "g"]
            elif d == 6:
                px[x, y] = P["K"] if px[x, y] != P["5"] else px[x, y]
            elif d <= 4:
                ax, ay = abs(x - 7.5), abs(y - 7.5)
                if d <= 1:
                    ch = "W"
                elif ax < 1 or ay < 1:
                    ch = "M" if d <= 3 else "m"
                elif d <= 2:
                    ch = "M"
                elif d <= 3:
                    ch = "m" if (x + y) <= 15 else "c"
                else:
                    ch = "c" if (x + y) >= 16 else "m"
                px[x, y] = P[ch]
    # veins from the diamond to the middle of each edge
    for (x, y) in ((7, 1), (8, 1), (7, 14), (8, 14), (1, 7), (1, 8), (14, 7), (14, 8)):
        px[x, y] = P["m"]
    for (x, y) in ((7, 0), (8, 0), (0, 7), (0, 8)):
        px[x, y] = P["M"]
    return img


INGOT_ROWS = [
    "................",
    "................",
    "................",
    "................",
    "................",
    "..........KKKK..",
    "........KK6665K.",
    "......KK665MM5K.",
    "....KK6655MWM4K.",
    "..KK66555MMm54K.",
    ".K666555mm55443K",
    ".KGGYGgggggggnnK",
    ".K5554443332221K",
    ".K4443332221111K",
    "..KKKKKKKKKKKKK.",
    "................",
]

SHARD_ROWS = [
    "................",
    "..........KK....",
    ".........KWMK...",
    "........KWMmK...",
    "...KK..KWMmcK...",
    "..KWMK.K6MmcK...",
    "..K6mcKK6MmcK...",
    "..K6McK6WMmc1K..",
    "...K6mK65MmMc1K.",
    "...K6McK5MmMc1K.",
    "....KMK54mMmc1K.",
    "....KK5543mcc1K.",
    "....K55443cc21K.",
    ".....K4433221K..",
    "......KKKKKKK...",
    "................",
]


def rows_img(rows):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, len(row), row)
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), P[ch])
    return img


if __name__ == "__main__":
    l1, l2 = armor_layer_1(), armor_layer_2()
    icons = [icon(HELMET_ICON), icon(CHESTPLATE_ICON), icon(LEGGINGS_ICON), icon(BOOTS_ICON)]
    sword = diag_canvas(sword_shape)
    hammer = diag_canvas(warhammer_shape)
    block = behemoth_block()
    glass, core, base = beacon_glass(), beacon_core(), beacon_base()
    star, halo = falling_star(), falling_star_halo()

    save(l1, "models", "armor", "behemoth_layer_1.png")
    save(l2, "models", "armor", "behemoth_layer_2.png")
    for name, img in zip(("helmet", "chestplate", "leggings", "boots"), icons):
        save(img, "item", f"behemoth_{name}.png")
    save(sword, "item", "behemoth_sword.png")
    save(hammer, "item", "behemoth_warhammer.png")
    save(epic_block(), "block", "behemoth_block.png")
    save(rows_img(INGOT_ROWS), "item", "behemoth_ingot.png")
    save(rows_img(SHARD_ROWS), "item", "behemoth_shard.png")
    save(glass, "block", "meteor_beacon_glass.png")
    save(core, "block", "meteor_beacon_core.png")
    save(base, "block", "meteor_beacon_base.png")
    save(star, "entity", "falling_star.png")
    save(halo, "entity", "falling_star_halo.png")
    save(beacon_gui(), "gui", "meteor_beacon.png")

    if "--preview" in sys.argv:
        out = os.path.join(ROOT, "build", "previews")
        os.makedirs(out, exist_ok=True)
        preview_sheet(l1, l2, icons, sword, hammer, block, glass, core, base, star, halo).save(os.path.join(out, "v14_sheet.png"))
        print("preview ->", os.path.join(out, "v14_sheet.png"))
