"""
Pixel art of the Behemoth Shard and Ingot (16x16). The rest of the arsenal: tools/make_epic_textures.py.

    python tools/make_arsenal_textures.py

Needs numpy and Pillow.
"""
import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon", "textures")


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


P = {
    "k": hexc("1b0f24"),  # outline
    "d": hexc("3a1846"),  # dark metal
    "m": hexc("5b2c6f"),  # metal
    "l": hexc("8a4fa3"),  # light metal
    "h": hexc("c58ad8"),  # highlight
    "v": hexc("e0287a"),  # glowing vein
    "V": hexc("ff9ad6"),  # vein highlight
    "g": hexc("c9a447"),  # gold
    "G": hexc("f2d27a"),  # gold light
    "n": hexc("7d5f1d"),  # gold dark
    "b": hexc("4a2d1a"),  # handle
    "B": hexc("6b4426"),  # handle light
    "s": hexc("e0287a"),  # crystal
    "S": hexc("ffb3d9"),  # crystal light
    "c": hexc("8a1048"),  # crystal dark
    "w": hexc("ffffff"),
}


def from_rows(rows):
    assert len(rows) == 16, len(rows)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row)
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), P[ch])
    return img


def outline(grid):
    """grid: dict (x,y)->char. Adds 'k' around filled cells (4-neighbourhood)."""
    out = dict(grid)
    for (x, y) in grid:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in grid and 0 <= q[0] < 16 and 0 <= q[1] < 16:
                out[q] = "k"
    return out


def to_img(grid):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for (x, y), ch in grid.items():
        if 0 <= x < 16 and 0 <= y < 16:
            img.putpixel((x, y), P[ch])
    return img


def axis_shape(base, length_ranges):
    """Cells by (along, across) coordinates on the diagonal pointing up-right from base."""
    cells = {}
    ux, uy = 1 / math.sqrt(2), -1 / math.sqrt(2)
    px, py = 1 / math.sqrt(2), 1 / math.sqrt(2)
    for y in range(16):
        for x in range(16):
            rx, ry = x + 0.5 - base[0], y + 0.5 - base[1]
            along = rx * ux + ry * uy
            across = rx * px + ry * py
            for (a0, a1, half, fn) in length_ranges:
                if a0 <= along <= a1 and abs(across) <= half:
                    cells[(x, y)] = fn(along, across)
                    break
    return cells


def sword():
    def blade(a, c):
        if abs(c) < 0.45 and int(a * 1.4) % 3 == 0:
            return "v"
        return "h" if c < -0.3 else ("l" if c < 0.4 else "m")

    cells = axis_shape((3.0, 13.0), [
        (5.6, 16.2, 1.25, blade),                                   # blade
        (4.2, 5.6, 3.6, lambda a, c: "G" if c < 0 else "g"),         # guard
        (0.8, 4.2, 0.75, lambda a, c: "B" if c < 0 else "b"),        # grip
        (-0.6, 0.8, 1.1, lambda a, c: "g"),                          # pommel
    ])
    return to_img(outline(cells))


def warhammer():
    def head(a, c):
        if abs(c) < 0.7 and 11.0 < a < 13.5:
            return "v"
        if a > 14.6:
            return "d"
        return "h" if c < -2.5 else ("l" if c < 0 else "m")

    cells = axis_shape((2.5, 13.5), [
        (9.2, 15.4, 4.3, head),                                        # head
        (8.2, 9.2, 1.4, lambda a, c: "G" if c < 0 else "g"),            # collar
        (0.0, 8.2, 0.75, lambda a, c: "B" if c < 0 else "b"),           # handle
    ])
    return to_img(outline(cells))


SHARD = [
    "................",
    "................",
    "........kk......",
    ".......kSSk.....",
    "......kSSsk.....",
    "......kSsvsk....",
    ".....kSsvVsck...",
    ".....kSsvvsck...",
    "....kSssvsscck..",
    "....kSssvsscck..",
    "...kSsssvscck...",
    "...kcssssscck...",
    "....kcccscck....",
    ".....kkcckk.....",
    ".......kk.......",
    "................",
]

INGOT = [
    "................",
    "................",
    "................",
    "................",
    "......kkkkkkk...",
    ".....khhhhhhlk..",
    "....khlllvllmk..",
    "...khlllvVlmdk..",
    "..khllllvllmdk..",
    "..kmmmmmmmmdk...",
    "..kdddddddddk...",
    "...kkkkkkkkk....",
    "................",
    "................",
    "................",
    "................",
]

CATALYST = [
    "................",
    ".......kk.......",
    "......kGGk......",
    ".....kgSSgk.....",
    "....kgSssSgk....",
    "...kgSswwsSgk...",
    "..kGSsvwwvsSGk..",
    "..kGSsvwwvsSGk..",
    "...kgSswwsSgk...",
    "....kgSssSgk....",
    ".....kgSSgk.....",
    "......kGGk......",
    ".......kk.......",
    "................",
    "................",
    "................",
]

HELMET = [
    "................",
    "................",
    "................",
    "....kkkkkkkk....",
    "...khhhhhhllk...",
    "..khlvvvvvvlmk..",
    "..khlllllllmmk..",
    "..klmgGGGGgmdk..",
    "..klmk....kmdk..",
    "..klmk....kmdk..",
    "..kvmk....kmvk..",
    "...kk......kk...",
    "................",
    "................",
    "................",
    "................",
]

CHESTPLATE = [
    "................",
    "..kkkk....kkkk..",
    ".khhlmkkkkkllmk.",
    ".khlllmvvmllmdk.",
    ".khllllvvlllmdk.",
    "..kkhllvvllmkk..",
    "....khlGGlmk....",
    "....khlvvlmk....",
    "....khlvvlmk....",
    "....klllllmk....",
    "....klmmmmdk....",
    "....kgGGGGgk....",
    "....kkkkkkkk....",
    "................",
    "................",
    "................",
]

LEGGINGS = [
    "................",
    "....kkkkkkkk....",
    "....kgGGGGgk....",
    "....khlvvlmk....",
    "....khlmmlmk....",
    "....khlkklmk....",
    "....khlkklmk....",
    "....khvkkvmk....",
    "....khlkklmk....",
    "....khlkklmk....",
    "....klmkkmdk....",
    "....kkkkkkkk....",
    "................",
    "................",
    "................",
    "................",
]

BOOTS = [
    "................",
    "................",
    "................",
    "................",
    "..kkkk....kkkk..",
    "..khlk....khlk..",
    "..khlk....khlk..",
    "..khlk....khlk..",
    "..kvmk....kvmk..",
    "..khlk....khlk..",
    ".khllmk..khllmk.",
    "khlllmdkkhlllmdk",
    "kgGGGggkkgGGGggk",
    "kkkkkkkkkkkkkkkk",
    "................",
    "................",
]


# --------------------------------------------------------------------------- blocks
rng = np.random.default_rng(11)


def behemoth_block():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            inner = x in (1, 14) or y in (1, 14)
            if edge:
                c = P["d"]
            elif inner:
                c = P["l"] if (x + y) < 16 else P["m"]
            else:
                c = P["m"] if (x * 3 + y * 5 + int(rng.integers(0, 3))) % 7 else P["d"]
            img.putpixel((x, y), c)
    # glowing cracks
    for (x, y) in [(4, 3), (5, 4), (5, 5), (6, 6), (7, 6), (8, 7), (9, 8), (9, 9), (10, 10), (11, 11), (7, 9), (6, 10), (5, 11)]:
        img.putpixel((x, y), P["v"])
    for (x, y) in [(8, 7), (9, 9)]:
        img.putpixel((x, y), P["V"])
    for (x, y) in [(2, 2), (13, 2), (2, 13), (13, 13)]:
        img.putpixel((x, y), P["G"])
    return img


def beacon_side():
    img = Image.new("RGBA", (16, 16))
    obs = [hexc("1a0d24"), hexc("2a1238"), hexc("140a1c")]
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), obs[int(rng.integers(0, 3))])
    # gold frame
    for i in range(16):
        for p in [(i, 0), (i, 15), (0, i), (15, i)]:
            img.putpixel(p, P["g"] if i % 3 else P["G"])
    # window with a glowing core
    for y in range(4, 12):
        for x in range(4, 12):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 2.2:
                c = P["w"] if d < 1.0 else P["V"]
            elif d < 3.4:
                c = P["v"]
            else:
                c = hexc("3d1a4d")
            img.putpixel((x, y), c)
    for i in range(3, 13):
        for p in [(i, 3), (i, 12), (3, i), (12, i)]:
            img.putpixel(p, P["n"])
    return img


def beacon_top():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            ang = math.atan2(y - 7.5, x - 7.5)
            star = d < 2.0 + 2.5 * max(0.0, math.cos(4 * ang)) ** 6
            if x in (0, 15) or y in (0, 15):
                c = P["g"]
            elif star:
                c = P["w"] if d < 1.2 else (P["V"] if d < 2.5 else P["v"])
            else:
                c = hexc("2a1238") if (x + y) % 2 else hexc("1a0d24")
            img.putpixel((x, y), c)
    return img


def beacon_bottom():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            c = [hexc("1a0d24"), hexc("2a1238"), hexc("140a1c")][int(rng.integers(0, 3))]
            if x in (0, 15) or y in (0, 15):
                c = P["n"]
            img.putpixel((x, y), c)
    return img


# --------------------------------------------------------------------------- worn armor (64x32)
def metal_px(x, y, seed):
    r = (x * 7 + y * 13 + seed * 5) % 29
    if r == 0:
        return P["v"]
    if (x + 2 * y) % 9 == 0:
        return P["l"]
    return P["m"] if (x * 3 + y) % 5 else P["d"]


def fill(img, x0, y0, x1, y1, seed=0, trim_top=False, trim_bottom=False):
    for y in range(y0, y1):
        for x in range(x0, x1):
            c = metal_px(x, y, seed)
            if trim_top and y == y0:
                c = P["G"]
            if trim_bottom and y == y1 - 1:
                c = P["g"]
            img.putpixel((x, y), c)


def armor_layer_1():
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    fill(img, 0, 0, 32, 16, 1, trim_bottom=True)        # helmet (head box)
    # helmet crest on the hat layer front
    for y in range(8, 16):
        for x in (43, 44):
            img.putpixel((x, y), P["v"] if y % 2 else P["V"])
    fill(img, 16, 16, 40, 32, 2, trim_top=True)         # chestplate body
    fill(img, 40, 16, 56, 32, 3, trim_top=True)          # arms (pauldrons)
    fill(img, 0, 16, 16, 32, 4, trim_bottom=True)        # boots (legs box, lower part used)
    # make boots only cover the lower legs
    for y in range(20, 26):
        for x in range(0, 16):
            img.putpixel((x, y), (0, 0, 0, 0))
    # gem in the chest
    for (x, y) in [(23, 23), (24, 23), (23, 24), (24, 24)]:
        img.putpixel((x, y), P["V"])
    return img


def armor_layer_2():
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    fill(img, 0, 16, 16, 32, 5)                          # leggings legs
    fill(img, 16, 16, 40, 32, 6, trim_top=True)          # leggings waist (body box)
    for y in range(26, 32):                              # only the belt part of the body is visible
        for x in range(16, 40):
            img.putpixel((x, y), (0, 0, 0, 0))
    return img


def save(img, *parts):
    path = os.path.join(TEX, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print(os.path.relpath(path, ROOT), img.size)


if __name__ == "__main__":
    save(from_rows(SHARD), "item", "behemoth_shard.png")
    save(from_rows(INGOT), "item", "behemoth_ingot.png")
    # Since 1.4 the armor, weapons, Block of Behemoth and Meteor Beacon come from make_epic_textures.py.
