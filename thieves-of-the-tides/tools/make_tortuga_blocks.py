"""Tortuga's blocks with their own 3D models: rum barrel, rope coil, hanging cage with a skeleton, fishing net, wanted
poster, and the cabaret's grand piano (2 by 2 blocks, the whole model carried by its first part).

    python3 make_tortuga_blocks.py [--preview]      (preview: /tmp/tortuga_blocks.png)
"""
import json
import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from art import Canvas, json_model_quads, rot_x, rot_y, tex_array, translate  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
A = os.path.join(ROOT, "assets", "thieves_tides")
D = os.path.join(ROOT, "data", "thieves_tides")
M = "thieves_tides:"
TEX = {}


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=1)


def noise_fill(img, base, amount, seed):
    rnd = random.Random(seed)
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            n = rnd.randint(-amount, amount)
            px[x, y] = tuple(max(0, min(255, c + n)) for c in base) + (255,)


def save_tex(name, img):
    path = os.path.join(A, "textures", "block", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    TEX[name] = img


# ------------------------------------------------------------------ textures
def textures():
    # rum barrel: staves with two iron hoops; the end with a stencilled skull and RUM
    side = Image.new("RGBA", (16, 16))
    noise_fill(side, (122, 78, 42), 8, 1)
    d = ImageDraw.Draw(side)
    for x in range(0, 16, 4):
        d.line([(x, 0), (x, 15)], fill=(84, 52, 28, 255))
    for y in (3, 12):
        d.rectangle([0, y, 15, y + 1], fill=(58, 58, 64, 255))
        d.line([(0, y), (15, y)], fill=(96, 96, 104, 255))
    save_tex("rum_barrel_side", side)
    end = Image.new("RGBA", (16, 16))
    noise_fill(end, (140, 92, 52), 7, 2)
    d = ImageDraw.Draw(end)
    d.rectangle([0, 0, 15, 15], outline=(60, 60, 66, 255))
    for y in (5, 10):
        d.line([(1, y), (14, y)], fill=(104, 66, 36, 255))
    # a small skull and RUM
    sk = [(6, 2), (7, 2), (8, 2), (9, 2), (5, 3), (6, 3), (7, 3), (8, 3), (9, 3), (10, 3), (5, 4), (7, 4), (8, 4), (10, 4), (6, 5), (7, 5), (8, 5), (9, 5), (6, 6), (8, 6)]
    for p in sk:
        end.putpixel(p, (236, 226, 200, 255))
    for p in [(6, 4), (9, 4)]:
        end.putpixel(p, (30, 20, 16, 255))
    letters = {"R": ["XX.", "X.X", "XX.", "X.X"], "U": ["X.X", "X.X", "X.X", ".X."], "M": ["X.X", "XXX", "X.X", "X.X"]}
    x0 = 2
    for ch in "RUM":
        for r, row in enumerate(letters[ch]):
            for c, v in enumerate(row):
                if v == "X":
                    end.putpixel((x0 + c, 9 + r), (210, 60, 40, 255))
        x0 += 4
    save_tex("rum_barrel_end", end)
    tap = Image.new("RGBA", (16, 16))
    noise_fill(tap, (176, 136, 60), 10, 3)
    save_tex("rum_barrel_tap", tap)
    stand = Image.new("RGBA", (16, 16))
    noise_fill(stand, (70, 46, 28), 6, 4)
    save_tex("rum_barrel_stand", stand)
    # rope: twisted strands
    rope = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            t = (x + y * 2) % 6
            c = (176, 146, 96) if t < 3 else (140, 110, 66)
            if t == 0:
                c = (120, 92, 56)
            rope.putpixel((x, y), c + (255,))
    save_tex("rope_coil_side", rope)
    top = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if 1.5 < r <= 7.8:
                band = int(r * 1.3 + math.atan2(y - 7.5, x - 7.5) * 0.6) % 2
                top.putpixel((x, y), ((176, 146, 96) if band else (128, 100, 60)) + (255,))
    save_tex("rope_coil_top", top)
    # cage: bars with rust, the metal of the frame, bone, a skull's face
    bars = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in (0, 3, 6, 9, 12, 15):
        for y in range(16):
            bars.putpixel((x, y), (72, 70, 74, 255) if (x * 3 + y) % 7 else (120, 70, 40, 255))
    for y in (0, 15):
        for x in range(16):
            bars.putpixel((x, y), (56, 54, 58, 255))
    save_tex("cage_bars", bars)
    metal = Image.new("RGBA", (16, 16))
    noise_fill(metal, (66, 64, 70), 6, 5)
    save_tex("cage_metal", metal)
    bone = Image.new("RGBA", (16, 16))
    noise_fill(bone, (226, 218, 192), 8, 6)
    save_tex("cage_bone", bone)
    face = Image.new("RGBA", (16, 16))
    noise_fill(face, (226, 218, 192), 6, 7)
    d = ImageDraw.Draw(face)
    d.rectangle([3, 5, 6, 8], fill=(24, 18, 16, 255))
    d.rectangle([9, 5, 12, 8], fill=(24, 18, 16, 255))
    d.rectangle([7, 9, 8, 10], fill=(40, 30, 26, 255))
    for x in range(4, 12, 2):
        d.line([(x, 12), (x, 14)], fill=(70, 60, 50, 255))
    save_tex("cage_skull", face)
    # fishing net: knotted mesh, two cork floats, a starfish
    net = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                net.putpixel((x, y), (150, 132, 96, 255) if (x + y) % 8 else (110, 94, 64, 255))
    for (cx, cy) in ((3, 3), (12, 4)):
        for dx in range(-1, 2):
            for dy in range(-1, 1):
                net.putpixel((cx + dx, cy + dy), (190, 120, 60, 255))
    for (dx, dy) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), (2, 1), (-2, 1), (1, 2), (-1, 2)):
        net.putpixel((9 + dx, 11 + dy), (226, 110, 70, 255))
    save_tex("fishing_net", net)
    # wanted poster (32 px): WANTED, a face in a tricorne, a reward
    po = Image.new("RGBA", (32, 32))
    noise_fill(po, (222, 202, 156), 9, 8)
    d = ImageDraw.Draw(po)
    d.rectangle([0, 0, 31, 31], outline=(150, 118, 70, 255))
    font = {"W": ["X...X", "X...X", "X.X.X", "XX.XX"], "A": [".XX.", "X..X", "XXXX", "X..X"], "N": ["X..X", "XX.X", "X.XX", "X..X"],
            "T": ["XXX", ".X.", ".X.", ".X."], "E": ["XXX", "XX.", "X..", "XXX"], "D": ["XX.", "X.X", "X.X", "XX."]}
    x0 = 3
    for ch in "WANTED":
        g = font[ch]
        for r, row in enumerate(g):
            for c, v in enumerate(row):
                if v == "X":
                    po.putpixel((x0 + c, 3 + r), (70, 36, 22, 255))
        x0 += len(g[0]) + 1
    d.rectangle([9, 9, 22, 22], fill=(196, 172, 124, 255), outline=(110, 80, 50, 255))
    d.ellipse([12, 12, 19, 20], fill=(150, 110, 80, 255))
    d.polygon([(10, 13), (16, 9), (21, 13)], fill=(40, 30, 26, 255))
    d.rectangle([13, 18, 18, 20], fill=(60, 40, 30, 255))
    po.putpixel((14, 15), (20, 14, 12, 255))
    po.putpixel((17, 15), (20, 14, 12, 255))
    for x in range(8, 24, 2):
        po.putpixel((x, 26), (60, 30, 20, 255))
    d.ellipse([12, 27, 19, 30], fill=(210, 170, 50, 255))
    po.putpixel((15, 1), (60, 60, 60, 255))
    save_tex("bounty_poster", po)
    # piano: glossy black, gold, keys, strings, sheet music
    black = Image.new("RGBA", (16, 16))
    noise_fill(black, (22, 20, 24), 3, 9)
    d = ImageDraw.Draw(black)
    d.line([(0, 2), (15, 2)], fill=(58, 56, 66, 255))
    d.line([(0, 9), (15, 9)], fill=(40, 38, 46, 255))
    save_tex("piano_black", black)
    gold = Image.new("RGBA", (16, 16))
    noise_fill(gold, (212, 170, 64), 14, 10)
    save_tex("piano_gold", gold)
    keys = Image.new("RGBA", (32, 16))
    noise_fill(keys, (238, 234, 222), 3, 11)
    d = ImageDraw.Draw(keys)
    for x in range(0, 32, 2):
        d.line([(x, 0), (x, 15)], fill=(150, 146, 140, 255))
    save_tex("piano_keys", keys)
    strings = Image.new("RGBA", (16, 16))
    noise_fill(strings, (120, 34, 30), 6, 12)
    for x in range(1, 16, 2):
        for y in range(16):
            strings.putpixel((x, y), (214, 176, 90, 255) if y % 5 else (240, 210, 120, 255))
    save_tex("piano_strings", strings)
    # furniture: dark oiled wood with grain, red leather, brass nails
    for name, base, seed in (("tavern_wood", (104, 70, 42), 21), ("tavern_wood_dark", (66, 44, 28), 22)):
        wd = Image.new("RGBA", (16, 16))
        noise_fill(wd, base, 6, seed)
        rnd = random.Random(seed)
        for x in range(16):
            if rnd.random() < 0.35:
                for y in range(16):
                    c = wd.getpixel((x, y))
                    wd.putpixel((x, y), (max(0, c[0] - 14), max(0, c[1] - 10), max(0, c[2] - 7), 255))
        for k in range(2):
            kx, ky = rnd.randint(2, 13), rnd.randint(2, 13)
            wd.putpixel((kx, ky), tuple(max(0, c - 30) for c in base) + (255,))
        save_tex(name, wd)
    cush = Image.new("RGBA", (16, 16))
    noise_fill(cush, (128, 30, 34), 6, 23)
    d = ImageDraw.Draw(cush)
    d.rectangle([0, 0, 15, 15], outline=(86, 18, 22, 255))
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14), (7, 1), (7, 14), (1, 7), (14, 7)):
        cush.putpixel((x, y), (214, 172, 70, 255))
    save_tex("cushion_red", cush)
    sheet = Image.new("RGBA", (16, 16))
    noise_fill(sheet, (236, 228, 204), 4, 13)
    for y in (3, 7, 11):
        for x in range(1, 15):
            sheet.putpixel((x, y), (60, 50, 40, 255))
    for (x, y) in ((3, 2), (6, 6), (9, 3), (12, 10), (4, 10), (11, 6)):
        sheet.putpixel((x, y), (20, 16, 14, 255))
        sheet.putpixel((x + 1, y), (20, 16, 14, 255))
    save_tex("piano_sheet", sheet)


# ------------------------------------------------------------------ models
def faces(tex, uv=None, cull=None, only=None):
    out = {}
    for f in ("north", "south", "east", "west", "up", "down"):
        if only and f not in only:
            continue
        out[f] = {"texture": "#" + (tex[f] if isinstance(tex, dict) else tex)}
        if uv:
            out[f]["uv"] = uv(f) if callable(uv) else uv
    return out


def box(a, b, tex, rot=None, uv=None, only=None):
    e = {"from": list(a), "to": list(b), "faces": faces(tex, uv, only=only)}
    if rot:
        e["rotation"] = rot
    return e


def auto_uv(a, b):
    """UVs that follow the element's size (so textures are not stretched), wrapped into 0..16."""
    def uv(f):
        x0, y0, z0 = a
        x1, y1, z1 = b
        if f in ("north", "south"):
            u, v = (x0, 16 - y1), (x1, 16 - y0)
        elif f in ("east", "west"):
            u, v = (z0, 16 - y1), (z1, 16 - y0)
        else:
            u, v = (x0, z0), (x1, z1)
        us = [u[0] % 16, v[0] % 16 or 16]
        vs = [u[1] % 16, v[1] % 16 or 16]
        if us[1] <= us[0]:
            us = [0, min(16, abs(v[0] - u[0]))]
        if vs[1] <= vs[0]:
            vs = [0, min(16, abs(v[1] - u[1]))]
        return [us[0], vs[0], us[1], vs[1]]
    return uv


def ebox(a, b, tex, rot=None, only=None):
    return box(a, b, tex, rot, auto_uv(a, b), only)


def models():
    mdl = {}
    # rum barrel: lying along z, an octagonal section built of three boxes, iron tap at the north end, a cradle
    T = {"t": M + "block/rum_barrel_side", "e": M + "block/rum_barrel_end", "s": M + "block/rum_barrel_stand", "g": M + "block/rum_barrel_tap",
         "particle": M + "block/rum_barrel_side"}
    side_end = lambda: {"north": "e", "south": "e", "east": "t", "west": "t", "up": "t", "down": "t"}
    mdl["rum_barrel"] = {"parent": "minecraft:block/block", "textures": T, "elements": [
        box((3, 2, 0), (13, 14, 16), side_end(), uv=lambda f: [3, 2, 13, 14] if f in ("north", "south") else [0, 0, 16, 16]),
        box((2, 3, 0.5), (14, 13, 15.5), side_end(), uv=lambda f: [2, 3, 14, 13] if f in ("north", "south") else [0, 3, 16, 13]),
        box((1, 4, 1), (15, 12, 15), side_end(), uv=lambda f: [1, 4, 15, 12] if f in ("north", "south") else [1, 4, 15, 12]),
        ebox((2, 0, 2), (14, 3, 4), "s"), ebox((2, 0, 12), (14, 3, 14), "s"),
        ebox((7, 4, -1.5), (9, 6, 0), "g"), ebox((7.5, 3, -1.5), (8.5, 4, -0.5), "g")]}
    # rope coil: three flattening rings and a loose end
    T = {"r": M + "block/rope_coil_side", "t": M + "block/rope_coil_top", "particle": M + "block/rope_coil_side"}
    mdl["rope_coil"] = {"parent": "minecraft:block/block", "textures": T, "render_type": "minecraft:cutout", "elements": [
        box((2, 0, 2), (14, 2, 14), {"north": "r", "south": "r", "east": "r", "west": "r", "up": "t", "down": "t"}, uv=lambda f: [2, 2, 14, 14] if f in ("up", "down") else [0, 0, 16, 2]),
        box((3, 2, 3), (13, 3.5, 13), {"north": "r", "south": "r", "east": "r", "west": "r", "up": "t", "down": "t"}, uv=lambda f: [3, 3, 13, 13] if f in ("up", "down") else [0, 4, 16, 6]),
        box((4.5, 3.5, 4.5), (11.5, 5, 11.5), {"north": "r", "south": "r", "east": "r", "west": "r", "up": "t", "down": "t"}, uv=lambda f: [4, 4, 12, 12] if f in ("up", "down") else [0, 8, 16, 10]),
        ebox((12, 0, 7), (16, 1, 8), "r")]}
    # hanging cage: frame, bars, a hook; a skeleton sitting inside
    T = {"b": M + "block/cage_bars", "m": M + "block/cage_metal", "o": M + "block/cage_bone", "s": M + "block/cage_skull", "particle": M + "block/cage_metal"}
    els = [ebox((3, 0, 3), (13, 1, 13), "m"), ebox((3, 14, 3), (13, 15, 13), "m"), ebox((6, 15, 6), (10, 16, 10), "m"),
           ebox((7.5, 16, 7.5), (8.5, 18, 8.5), "m")]
    for (x, z) in ((3, 3), (12, 3), (3, 12), (12, 12)):
        els.append(ebox((x, 1, z), (x + 1, 14, z + 1), "m"))
    els.append(box((3.2, 1, 3.2), (12.8, 14, 12.8), "b", uv=[0, 0, 16, 16], only=("north", "south", "east", "west")))
    els += [box((6, 7, 6), (10, 11, 10), {"north": "s", "south": "o", "east": "o", "west": "o", "up": "o", "down": "o"}, uv=[2, 2, 14, 14]),
            ebox((6.5, 3, 7), (9.5, 7, 9), "o"), ebox((7.5, 1, 7.5), (8.5, 3, 8.5), "o"),
            ebox((5, 1, 5), (6, 2, 9), "o"), ebox((10, 1, 5), (11, 2, 9), "o"),
            ebox((5.5, 4, 6), (6.5, 7, 7), "o", rot={"angle": 22.5, "axis": "z", "origin": [6, 7, 6.5]}),
            ebox((9.5, 4, 6), (10.5, 7, 7), "o", rot={"angle": -22.5, "axis": "z", "origin": [10, 7, 6.5]})]
    mdl["hanging_cage"] = {"parent": "minecraft:block/block", "textures": T, "render_type": "minecraft:cutout", "elements": els}
    # fishing net and wanted poster: thin panels against the wall behind (south, for facing north)
    mdl["fishing_net"] = {"parent": "minecraft:block/block", "textures": {"n": M + "block/fishing_net", "particle": M + "block/fishing_net"},
                          "render_type": "minecraft:cutout", "elements": [
        box((0, 0, 15.4), (16, 16, 15.6), "n", uv=[0, 0, 16, 16], only=("north", "south"))]}
    mdl["bounty_poster"] = {"parent": "minecraft:block/block", "textures": {"p": M + "block/bounty_poster", "particle": M + "block/bounty_poster"},
                            "elements": [box((3, 2, 15.6), (13, 14, 16), "p", uv=lambda f: [0, 0, 16, 16] if f in ("north", "south") else [0, 0, 1, 16])]}
    mdl["piano"] = piano()
    mdl.update(furniture())
    return mdl


def furniture():
    """Tables to put a candle or a bottle on, and chairs, stools and benches to sit on (facing north: the sitter
    looks north, the back of the chair is on the south side)."""
    W = {"w": M + "block/tavern_wood", "d": M + "block/tavern_wood_dark", "c": M + "block/cushion_red", "particle": M + "block/tavern_wood"}
    out = {}
    els = [ebox((0, 14, 0), (16, 16, 16), "w"), ebox((1, 12, 1), (15, 14, 2), "d"), ebox((1, 12, 14), (15, 14, 15), "d"),
           ebox((1, 12, 2), (2, 14, 14), "d"), ebox((14, 12, 2), (15, 14, 14), "d")]
    for (x, z) in ((1.5, 1.5), (12.5, 1.5), (1.5, 12.5), (12.5, 12.5)):
        els.append(ebox((x, 0, z), (x + 2, 12, z + 2), "d"))
    els.append(ebox((3.5, 3, 7.5), (12.5, 4, 8.5), "d"))
    out["tavern_table"] = {"parent": "minecraft:block/block", "textures": W, "elements": els}
    els = [ebox((2, 0, 2), (4, 8, 4), "d"), ebox((12, 0, 2), (14, 8, 4), "d"), ebox((2, 0, 12), (4, 8, 14), "d"), ebox((12, 0, 12), (14, 8, 14), "d"),
           ebox((4, 3, 2.5), (12, 4, 3.5), "d"), ebox((4, 3, 12.5), (12, 4, 13.5), "d"),
           ebox((1.5, 7.5, 1.5), (14.5, 8.5, 14.5), "w"), ebox((2.5, 8.5, 2.5), (13.5, 9.3, 12), "c"),
           ebox((2, 8.5, 12), (4, 21, 14), "d"), ebox((12, 8.5, 12), (14, 21, 14), "d"),
           ebox((4, 12, 12.5), (12, 13.5, 13.5), "w"), ebox((4, 15.5, 12.5), (12, 17, 13.5), "w"), ebox((3, 19, 12.3), (13, 21.5, 13.7), "w"),
           ebox((7, 13.5, 12.6), (9, 19, 13.4), "w")]
    out["tavern_chair"] = {"parent": "minecraft:block/block", "textures": W, "elements": els}
    els = [ebox((3.5, 0, 3.5), (5, 11, 5), "d"), ebox((11, 0, 3.5), (12.5, 11, 5), "d"), ebox((3.5, 0, 11), (5, 11, 12.5), "d"), ebox((11, 0, 11), (12.5, 11, 12.5), "d"),
           ebox((5, 4, 3.8), (11, 5, 4.7), "w"), ebox((5, 4, 11.3), (11, 5, 12.2), "w"), ebox((3.8, 4, 5), (4.7, 5, 11), "w"), ebox((11.3, 4, 5), (12.2, 5, 11), "w"),
           ebox((3, 10.5, 3), (13, 11.5, 13), "w"), ebox((3.5, 11.5, 3.5), (12.5, 12.3, 12.5), "c")]
    out["bar_stool"] = {"parent": "minecraft:block/block", "textures": W, "elements": els}
    els = [ebox((0, 7, 3), (16, 8.5, 13), "w"), ebox((1, 0, 4), (3, 7, 12), "d"), ebox((13, 0, 4), (15, 7, 12), "d"), ebox((3, 2, 7), (13, 3, 9), "d"),
           ebox((0.5, 8.5, 3.5), (15.5, 9, 12.5), "c")]
    out["tavern_bench"] = {"parent": "minecraft:block/block", "textures": W, "elements": els}
    # Copix's throne, built to his size (he is drawn half as big again as a man): the seat 12 px high and deep enough
    # for his hips 2 px in front of the middle, his back against the cushion of the back, the armrests outside his
    # arms (2.2 blocks wide), a footstool under his boots; dark wood, red cushions, gold
    T = dict(W, g="minecraft:block/gold_block")
    els = [ebox((-10, 0, -1), (26, 2, 17), "d"),                                     # the plinth
           ebox((-5.5, 2, 0), (21.5, 10, 14), "w"), ebox((-5.5, 9.4, -0.4), (21.5, 10.2, 14), "g"),
           ebox((-5, 10, 0.5), (21, 12, 10.5), "c"),                                  # the seat cushion
           ebox((-5.5, 2, 10.5), (21.5, 29, 15), "d"), ebox((-3, 13, 9.8), (19, 27.5, 10.5), "c"),   # the back
           ebox((-7, 29, 9.5), (23, 32, 16), "g"), ebox((-6, 27.5, 10), (22, 29, 15.5), "w"),        # its gilt crest
           ebox((-7, 2, 10), (-5, 30, 16), "g"), ebox((21, 2, 10), (23, 30, 16), "g")]                # gilt posts
    for (x0, x1) in ((-9.5, -5.5), (21.5, 25.5)):                                      # armrests, scrolled ends
        els += [ebox((x0, 2, 1), (x1, 20, 13), "d"), ebox((x0 - 0.5, 20, 0.5), (x1 + 0.5, 21.5, 13.5), "g"),
                ebox((x0 - 0.5, 13, -1.5), (x1 + 0.5, 22, 1.5), "g"), ebox((x0, 2, -1), (x1, 13, 1), "d")]
    els += [ebox((-3, 0, -15), (19, 7, -5), "d"), ebox((-2.5, 7, -14.5), (18.5, 9, -5.5), "c"),      # the footstool
            ebox((-3.3, 6, -15.3), (19.3, 7, -4.7), "g")]
    out["copix_throne"] = {"parent": "minecraft:block/block", "textures": T, "elements": els,
                           "display": {"gui": {"rotation": [30, 210, 0], "translation": [0, -2, 0], "scale": [0.45, 0.45, 0.45]},
                                       "ground": {"translation": [0, 2, 0], "scale": [0.25, 0.25, 0.25]},
                                       "fixed": {"scale": [0.5, 0.5, 0.5]},
                                       "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.25, 0.25, 0.25]},
                                       "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.25, 0.25, 0.25]}}}
    return out


def piano():
    """The grand piano, keyboard to the south of the first block, body and tail over the block north of it, two
    blocks wide (x 0..32, z -16..16 in the first block's model space); the lid propped open."""
    T = {"k": M + "block/piano_black", "g": M + "block/piano_gold", "w": M + "block/piano_keys", "s": M + "block/piano_strings",
         "m": M + "block/piano_sheet", "particle": M + "block/piano_black"}
    els = []
    # the case: a straight left side, the right side curving in to the tail
    case = [((1, 9, -2), (31, 16, 10)), ((1, 9, -8), (28, 16, -2)), ((1, 9, -12), (23, 16, -8)), ((1, 9, -15), (15, 16, -12))]
    for a, b in case:
        els.append(box(a, b, {"north": "k", "south": "k", "east": "k", "west": "k", "up": "s", "down": "k"}, uv=auto_uv(a, b)))
        els.append(ebox((a[0], 8, a[2] + 0.5), (b[0] - 0.5, 9, b[2] - 0.5), "g"))           # gilt moulding under the rim
    # the lid, hinged on the left side, propped open (two leaves, two angles), and its prop
    for a, b in case:
        els.append(ebox((a[0], 16, a[2]), (b[0], 16.6, b[2]), "k", rot={"angle": 22.5, "axis": "z", "origin": [1, 16.3, 0]}))
    els.append(ebox((24, 16, 2), (24.6, 26, 2.6), "g", rot={"angle": 22.5, "axis": "z", "origin": [24, 16, 2]}))
    # the keyboard: cheeks, key bed, white keys, black keys, the fallboard with its gilt line
    els += [ebox((1, 9, 10), (3, 15, 16), "k"), ebox((29, 9, 10), (31, 15, 16), "k"), ebox((3, 9, 11), (29, 12, 16), "k")]
    els.append(box((3, 12, 11), (29, 13, 15.5), {"north": "w", "south": "w", "east": "w", "west": "w", "up": "w", "down": "k"},
                   uv=lambda f: [0, 0, 16, 9] if f == "up" else [0, 0, 16, 1]))
    pattern = [1, 1, 0, 1, 1, 1, 0]
    x = 3.6
    for i in range(18):
        if pattern[i % 7]:
            els.append(ebox((x + 0.6, 13, 11), (x + 1.4, 13.8, 13), "k"))
        x += 1.43
    els += [ebox((3, 9, 10), (29, 16, 11), "k"), ebox((3.5, 15.2, 11), (28.5, 15.6, 11.2), "g")]
    # the music stand with a sheet of music, leaning back
    els.append(box((9, 16, 7), (23, 22, 7.6), {"north": "k", "south": "m", "east": "k", "west": "k", "up": "k", "down": "k"},
                   uv=lambda f: [0, 0, 16, 16] if f == "south" else [0, 0, 1, 6], rot={"angle": -22.5, "axis": "x", "origin": [16, 16, 7.3]}))
    els.append(ebox((9, 16, 7.6), (23, 16.6, 8.6), "k"))
    # three legs with gilt feet, the pedal lyre
    for (lx, lz) in ((2.5, 8), (26.5, 8), (12, -12)):
        els += [ebox((lx, 1, lz), (lx + 3, 9, lz + 3), "k"), ebox((lx - 0.3, 0, lz - 0.3), (lx + 3.3, 1, lz + 3.3), "g"),
                ebox((lx - 0.3, 8, lz - 0.3), (lx + 3.3, 9, lz + 3.3), "g")]
    els += [ebox((14, 1, 4), (14.8, 9, 5), "k"), ebox((17.2, 1, 4), (18, 9, 5), "k"), ebox((14, 1, 4), (18, 2, 5), "k"),
            ebox((14.4, 1.2, 5), (15.2, 1.8, 7), "g"), ebox((15.6, 1.2, 5), (16.4, 1.8, 7), "g"), ebox((16.8, 1.2, 5), (17.6, 1.8, 7), "g")]
    return {"parent": "minecraft:block/block", "textures": T, "elements": els,
            "display": {"gui": {"rotation": [30, 210, 0], "translation": [-2, -1, 0], "scale": [0.36, 0.36, 0.36]},
                        "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
                        "fixed": {"scale": [0.4, 0.4, 0.4]},
                        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.2, 0.2, 0.2]},
                        "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.2, 0.2, 0.2]}}}


def write():
    textures()
    mdl = models()
    for name, m in mdl.items():
        w(os.path.join(A, "models", "block", name + ".json"), m)
    w(os.path.join(A, "models", "block", "piano_part.json"), {"textures": {"particle": M + "block/piano_black"}, "elements": []})
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    for name in ("rum_barrel", "rope_coil", "hanging_cage", "fishing_net", "bounty_poster", "tavern_table", "tavern_chair", "bar_stool", "tavern_bench", "copix_throne"):
        w(os.path.join(A, "blockstates", name + ".json"),
          {"variants": {"facing=%s" % f: ({"model": M + "block/" + name, "y": r} if r else {"model": M + "block/" + name}) for f, r in rot.items()}})
        w(os.path.join(A, "models", "item", name + ".json"), {"parent": M + "block/" + name})
        w(os.path.join(D, "loot_tables", "blocks", name + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": M + name}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    v = {}
    for f, r in rot.items():
        for part in range(4):
            mm = {"model": M + "block/" + ("piano" if part == 0 else "piano_part")}
            if r:
                mm["y"] = r
            v["facing=%s,part=%d" % (f, part)] = mm
    w(os.path.join(A, "blockstates", "piano.json"), {"variants": v})
    w(os.path.join(A, "models", "item", "piano.json"), {"parent": M + "block/piano"})
    w(os.path.join(D, "loot_tables", "blocks", "piano.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": M + "piano"}], "conditions": [
        {"condition": "minecraft:block_state_property", "block": M + "piano", "properties": {"part": "0"}}]}]})
    # the old cannonball stack is gone (Supplementaries has a better one)
    for p in ("blockstates/cannonball_stack.json", "models/block/cannonball_stack.json", "models/item/cannonball_stack.json",
              "textures/block/cannonball_stack.png"):
        full = os.path.join(A, p)
        if os.path.exists(full):
            os.remove(full)
    full = os.path.join(D, "loot_tables", "blocks", "cannonball_stack.json")
    if os.path.exists(full):
        os.remove(full)
    return mdl


# ------------------------------------------------------------------ preview
class Scene:
    def __init__(self):
        self.quads = []

    def add(self, pts, uvs, tex):
        self.quads.append((pts, uvs, tex))


def render(model, size=360, yaw=35, pitch=28, scale=9.0, center=(8, 8, 8)):
    texmap = {}
    for k, v in model["textures"].items():
        name = v.split("/")[-1]
        if name in TEX:
            texmap[k] = tex_array(TEX[name])
    sc = Scene()
    json_model_quads(sc, model, texmap)
    cv = Canvas(size, size)
    m = rot_x(math.radians(pitch)) @ rot_y(math.radians(yaw)) @ translate(-center[0], -center[1], -center[2])
    for pts, uvs, tex in sc.quads:
        p = [(m @ np.array(list(q) + [1]))[:3] for q in pts]
        n = np.cross(np.array(p[1]) - p[0], np.array(p[2]) - p[0])
        if n[2] <= 0:
            continue
        light = 0.55 + 0.45 * abs(n[1]) / (np.linalg.norm(n) + 1e-9) if False else 0.6 + 0.4 * (n[2] / (np.linalg.norm(n) + 1e-9))
        sp = [(size / 2 + q[0] * scale, size / 2 - q[1] * scale, q[2]) for q in p]
        cv.quad(sp, uvs, tex, light)
    return cv.image()


if __name__ == "__main__":
    mdl = write()
    if "--preview" in sys.argv:
        shots = [render(mdl[n], 240, scale=11) for n in ("rum_barrel", "rope_coil", "hanging_cage", "fishing_net", "bounty_poster")]
        shots.append(render(mdl["piano"], 480, yaw=200, pitch=25, scale=11, center=(16, 10, 0)))
        shots.append(render(mdl["piano"], 480, yaw=-30, pitch=30, scale=11, center=(16, 10, 0)))
        furn = [render(mdl[n], 240, yaw=y, scale=9, center=(8, 10, 8)) for n in ("tavern_table", "tavern_chair", "bar_stool", "tavern_bench") for y in (200, 35)]
        sheet = Image.new("RGB", (240 * 5, 240 + 480 + 480), (58, 62, 72))
        for i, img in enumerate(shots[:5]):
            sheet.paste(img, (i * 240, 0))
        sheet.paste(shots[5], (0, 240))
        sheet.paste(shots[6], (480, 240))
        for i, img in enumerate(furn):
            sheet.paste(img, ((i % 4) * 240 + 120, 720 + (i // 4) * 240))
        sheet.save("/tmp/tortuga_blocks.png")
        print("/tmp/tortuga_blocks.png")
    print("tortuga blocks ok")
