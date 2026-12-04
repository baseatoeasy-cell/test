"""The Admiral's office: his seat and his desk, built to his size (4.6 blocks tall: two and a half times a man).

Navy colours: dark wood, navy-blue velvet tufted with gold buttons, gold trim, a gold anchor on the front of the desk;
on the desk a blue leather blotter, his papers, an inkwell and its quill, a globe, a spyglass and a candle.

    admiral_seat   one block (the model 2.9 blocks wide and 3 high): seat 20 px high, the sitter looking to FACING
    admiral_desk   three blocks side by side (part=left|center|right, left as seen by the one sitting behind it); the
                   centre carries the whole model; its front (the anchor) faces FACING, the kneehole the other way

    python3 make_admiral_blocks.py [--preview]      (preview: /tmp/admiral_blocks.png)
"""
import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_tortuga_blocks as tb  # noqa: E402
from make_tortuga_blocks import A, D, M, box, ebox, w  # noqa: E402
from art import Canvas, json_model_quads, rot_x, rot_y, tex_array, translate  # noqa: E402

TEX = tb.TEX


def px_noise(img, base, amount, seed):
    rnd = random.Random(seed)
    p = img.load()
    for y in range(img.height):
        for x in range(img.width):
            n = rnd.randint(-amount, amount)
            p[x, y] = tuple(max(0, min(255, c + n)) for c in base) + (255,)


def textures():
    for name in ("tavern_wood_dark",):
        TEX[name] = Image.open(os.path.join(A, "textures", "block", name + ".png")).convert("RGBA")
    # navy velvet, tufted: diamond seams and gold buttons
    v = Image.new("RGBA", (16, 16))
    px_noise(v, (30, 42, 96), 5, 11)
    d = ImageDraw.Draw(v)
    for k in range(-16, 32, 8):
        d.line([(k, 0), (k + 16, 16)], fill=(22, 30, 72, 255))
        d.line([(k + 16, 0), (k, 16)], fill=(22, 30, 72, 255))
    for (x, y) in ((0, 0), (8, 0), (0, 8), (8, 8), (4, 4), (12, 4), (4, 12), (12, 12)):
        if (x // 4 + y // 4) % 2 == 0:
            v.putpixel((x % 16, y % 16), (232, 190, 74, 255))
    for (x, y) in ((4, 4), (12, 4), (4, 12), (12, 12)):
        v.putpixel((x, y), (236, 196, 80, 255))
        v.putpixel((x + 1, y), (170, 124, 40, 255))
    tb.save_tex("admiral_velvet", v)
    # gold: polished, a light edge and a darker one
    g = Image.new("RGBA", (16, 16))
    px_noise(g, (214, 168, 58), 10, 12)
    d = ImageDraw.Draw(g)
    d.line([(0, 0), (15, 0)], fill=(252, 226, 128, 255))
    d.line([(0, 15), (15, 15)], fill=(150, 104, 30, 255))
    for y in (5, 10):
        d.line([(0, y), (15, y)], fill=(236, 198, 92, 255))
    tb.save_tex("admiral_gold", g)
    # the blotter: dark blue leather, a gold fillet round it
    l = Image.new("RGBA", (16, 16))
    px_noise(l, (24, 36, 70), 4, 13)
    d = ImageDraw.Draw(l)
    d.rectangle([0, 0, 15, 15], outline=(206, 160, 60, 255))
    d.rectangle([1, 1, 14, 14], outline=(18, 26, 52, 255))
    tb.save_tex("admiral_leather", l)
    # paper (orders, charts), ink, wax
    p = Image.new("RGBA", (16, 16))
    px_noise(p, (232, 224, 200), 6, 14)
    d = ImageDraw.Draw(p)
    for y in range(3, 15, 2):
        d.line([(2, y), (13 - (y * 7) % 5, y)], fill=(120, 112, 100, 255))
    d.rectangle([10, 11, 13, 14], fill=(160, 28, 30, 255))                    # a red seal
    tb.save_tex("admiral_paper", p)
    k = Image.new("RGBA", (16, 16))
    px_noise(k, (20, 20, 26), 4, 15)
    tb.save_tex("admiral_ink", k)
    # the globe: sea, and land
    gl = Image.new("RGBA", (16, 16))
    px_noise(gl, (52, 98, 150), 6, 16)
    d = ImageDraw.Draw(gl)
    for (x, y, r) in ((4, 5, 3), (11, 4, 2), (10, 11, 3), (3, 12, 1)):
        d.ellipse([x - r, y - r, x + r, y + r], fill=(176, 154, 96, 255))
    tb.save_tex("admiral_globe", gl)
    # the front of the desk: a dark panel, a gold frame, the Navy's anchor
    f = Image.new("RGBA", (16, 16))
    px_noise(f, (64, 40, 26), 5, 17)
    d = ImageDraw.Draw(f)
    d.rectangle([0, 0, 15, 15], outline=(206, 160, 60, 255))
    d.rectangle([1, 1, 14, 14], outline=(44, 26, 16, 255))
    gold, dark = (232, 186, 72, 255), (150, 104, 30, 255)
    d.ellipse([6, 2, 9, 5], outline=gold)                                    # the ring
    d.line([(7, 5), (7, 12)], fill=gold)
    d.line([(8, 5), (8, 12)], fill=dark)
    d.line([(5, 6), (10, 6)], fill=gold)                                     # the stock
    d.line([(3, 9), (4, 12), (7, 13), (8, 13), (11, 12), (12, 9)], fill=gold)  # the arms
    d.point([(3, 8), (12, 8), (2, 9), (13, 9)], fill=gold)                    # the flukes
    tb.save_tex("admiral_desk_front", f)


T = {"w": M + "block/tavern_wood_dark", "v": M + "block/admiral_velvet", "g": M + "block/admiral_gold",
     "l": M + "block/admiral_leather", "p": M + "block/admiral_paper", "k": M + "block/admiral_ink",
     "o": M + "block/admiral_globe", "f": M + "block/admiral_desk_front", "particle": M + "block/tavern_wood_dark"}


def rot(axis, angle, origin):
    return {"axis": axis, "angle": angle, "origin": list(origin)}


def seat():
    """Facing north: he looks north, the back of the seat on the south side. Seat 20 px high, 20 deep, 36 wide."""
    els = [ebox((-14, 0, -7), (30, 2, 23), "w"),                                      # the plinth
           ebox((-14.3, 1.6, -7.3), (30.3, 2.3, 23.3), "g"),
           ebox((-10, 2, -4), (26, 17, 17), "w"), ebox((-10.3, 16.4, -4.3), (26.3, 17.4, 17), "g"),   # the seat, gilt band
           ebox((-9.5, 17, -4.5), (25.5, 20, 16), "v"),                                # its cushion
           ebox((-10, 2, 16), (26, 42, 21), "w"),                                       # the back
           ebox((-7, 20, 15.3), (23, 40, 16), "v"),                                     # its velvet panel
           ebox((-7.5, 19.5, 15.1), (23.5, 20.2, 16.2), "g"), ebox((-7.5, 39.8, 15.1), (23.5, 40.5, 16.2), "g"),
           ebox((-12, 42, 15), (28, 45, 22), "g"), ebox((-10, 41, 15.5), (26, 42, 21.5), "w"),    # the crest
           ebox((2, 45, 16.5), (14, 48, 20.5), "g"),                                    # its centre: room for the anchor
           ebox((-13, 2, 14.5), (-9, 46, 22.5), "g"), ebox((25, 2, 14.5), (29, 46, 22.5), "g"),   # gilt posts
           ebox((-13.5, 46, 14), (-8.5, 48, 23), "g"), ebox((24.5, 46, 14), (29.5, 48, 23), "g")]
    for (x0, x1) in ((-15, -10), (26, 31)):                                               # the armrests
        els += [ebox((x0, 2, -3), (x1, 25, 15), "w"),
                ebox((x0 - 0.3, 25, -3.5), (x1 + 0.3, 27.5, 15), "v"),
                ebox((x0 - 0.5, 16, -5), (x1 + 0.5, 28, -2.5), "g"),                    # scrolled gilt fronts
                ebox((x0 - 0.4, 2, -4), (x1 + 0.4, 4, 15.5), "g")]
    # the back seen from behind: a panel with the Navy's anchor
    els.append(box((-6, 12, 21), (22, 38, 21.5), {"south": "f", "north": "w", "east": "w", "west": "w", "up": "w", "down": "w"},
                   uv=lambda f: [0, 0, 16, 16] if f == "south" else [0, 0, 1, 16]))
    # the anchor on the crest (gold on gold, raised), seen from the front
    els += [ebox((7.3, 43.5, 15.3), (8.7, 47.5, 15.6), "w"), ebox((5.5, 46.5, 15.3), (10.5, 47.2, 15.6), "w")]
    return {"parent": "minecraft:block/block", "textures": T, "elements": els,
            "display": {"gui": {"rotation": [30, 210, 0], "translation": [0, -3, 0], "scale": [0.33, 0.33, 0.33]},
                        "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
                        "fixed": {"scale": [0.4, 0.4, 0.4]},
                        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.2, 0.2, 0.2]},
                        "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.2, 0.2, 0.2]}}}


def desk():
    """Facing north: the anchor on the north front; the one who sits at it is on the south side, his left to the west
    (part left at x -16..0, centre 0..16, right 16..32). Top 24 px high."""
    els = []
    for (x0, x1) in ((-15, -1), (17, 31)):                                               # the two pedestals
        els += [ebox((x0, 1.5, 1), (x1, 22, 15), "w"),
                ebox((x0 - 0.5, 0, 0.5), (x1 + 0.5, 1.5, 15.5), "g"),                   # gilt feet
                box((x0 + 1, 3, 0.4), (x1 - 1, 20, 1), {"north": "f", "south": "w", "east": "w", "west": "w", "up": "w", "down": "w"},
                    uv=lambda f: [0, 0, 16, 16] if f == "north" else [0, 0, 1, 16])]
        for y in (3, 9.5, 16):                                                            # drawers, his side
            els += [ebox((x0 + 1.5, y, 15), (x1 - 1.5, y + 5, 15.5), "w"),
                    ebox((x0 + 1.3, y - 0.2, 15.4), (x1 - 1.3, y + 0.3, 15.6), "g"),
                    ebox((x0 + 6, y + 2, 15.5), (x0 + 8, y + 3, 16.3), "g")]
    els += [ebox((-1, 4, 1.5), (17, 22, 3.5), "w"),                                     # the modesty panel
            box((0, 6, 1.0), (16, 21, 1.5), {"north": "f", "south": "w", "east": "w", "west": "w", "up": "w", "down": "w"},
                uv=lambda f: [0, 0, 16, 16] if f == "north" else [0, 0, 1, 16]),
            ebox((-16, 22, 0), (32, 24, 16), "w"),                                       # the top
            ebox((-16.0, 21.6, -0.4), (32, 22.4, 0.4), "g"), ebox((-16.0, 23.6, -0.4), (32, 24.2, 0.4), "g"),
            ebox((-16, 21.6, 15.6), (32, 22.4, 16.0), "g"),
            box((-13, 24, 3), (29, 24.3, 14), {"up": "l", "north": "l", "south": "l", "east": "l", "west": "l", "down": "l"},
                uv=lambda f: [0, 0, 16, 16] if f == "up" else [0, 0, 16, 1])]
    # on the desk: his orders (a pile, the top one askew), the inkwell and its quill, the globe, the spyglass, a candle
    els += [ebox((-10, 24.3, 5), (-1, 25.1, 12), "p"),
            ebox((-9, 25.1, 4.5), (0, 25.4, 11.5), "p", rot("y", 22.5, (-4.5, 25, 8))),
            ebox((5, 24.3, 9), (14, 24.6, 13.5), "p"),                                  # a chart, unrolled
            ebox((5.3, 24.6, 8.6), (6.3, 25.6, 13.9), "p"), ebox((12.7, 24.6, 8.6), (13.7, 25.6, 13.9), "p"),
            ebox((19, 24.3, 9), (22, 27, 12), "k"), ebox((19.3, 27, 9.3), (21.7, 27.6, 11.7), "g"),
            ebox((20.2, 26, 10.2), (20.8, 33, 10.8), "p", rot("z", -22.5, (20.5, 27, 10.5))),
            ebox((-13, 24.3, 6), (-7, 25.2, 12), "g"),                                 # the globe, on its stand
            ebox((-10.6, 25.2, 8.4), (-9.4, 27, 9.6), "g"),
            ebox((-13.5, 28, 6.5), (-6.5, 33, 11.5), "o"), ebox((-13, 27.5, 6), (-7, 33.5, 12), "o"),
            ebox((-12.5, 27, 5.5), (-7.5, 34, 12.5), "o"),
            ebox((-14.2, 30, 8.6), (-5.8, 30.8, 9.4), "g", rot("z", 22.5, (-10, 30.4, 9))),
            ebox((0, 24.3, 3.6), (11, 26, 5.2), "g", rot("y", -22.5, (5.5, 25, 4.4))),  # the spyglass
            ebox((10.5, 24.1, 3.4), (12.3, 26.2, 5.4), "w", rot("y", -22.5, (5.5, 25, 4.4))),
            ebox((25, 24.3, 4), (29, 25, 8), "g"), ebox((26.2, 25, 5.2), (27.8, 30, 6.8), "p"),     # the candle
            ebox((26.8, 30, 5.8), (27.2, 31, 6.2), "k")]
    return {"parent": "minecraft:block/block", "textures": T, "elements": els,
            "display": {"gui": {"rotation": [30, 210, 0], "translation": [0, -1, 0], "scale": [0.3, 0.3, 0.3]},
                        "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
                        "fixed": {"scale": [0.35, 0.35, 0.35]},
                        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.18, 0.18, 0.18]},
                        "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.18, 0.18, 0.18]}}}


def render(model, size=360, yaw=35, pitch=28, scale=9.0, center=(8, 8, 8)):
    """make_tortuga_blocks.render, the faces turned towards the camera kept (its own keeps the far ones, which only
    looks right on single boxes)."""
    texmap = {k: tex_array(TEX[v.split("/")[-1]]) for k, v in model["textures"].items() if v.split("/")[-1] in TEX}
    sc = tb.Scene()
    json_model_quads(sc, model, texmap)
    cv = Canvas(size, size)
    m = rot_x(math.radians(pitch)) @ rot_y(math.radians(yaw)) @ translate(-center[0], -center[1], -center[2])
    for pts, uvs, tex in sc.quads:
        p = [(m @ np.array(list(q) + [1]))[:3] for q in pts]
        n = -np.cross(np.array(p[1]) - p[0], np.array(p[2]) - p[0])
        if n[2] <= 0:
            continue
        light = 0.55 + 0.45 * (n[2] / (np.linalg.norm(n) + 1e-9)) + 0.12 * (n[1] / (np.linalg.norm(n) + 1e-9))
        sp = [(size / 2 + q[0] * scale, size / 2 - q[1] * scale, q[2]) for q in p]
        cv.quad(sp, uvs, tex, min(1.0, light))
    return cv.image()


def handcuffs():
    """The handcuffs' sprite: two iron rings joined by three links, a keyhole on each."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    dark, mid, light = (52, 54, 62, 255), (120, 124, 134, 255), (196, 200, 208, 255)
    for (cx, cy) in ((4, 11), (11, 4)):
        d.ellipse([cx - 4, cy - 4, cx + 3, cy + 3], outline=dark)
        d.ellipse([cx - 3, cy - 3, cx + 2, cy + 2], outline=mid)
        d.point([(cx - 2, cy - 3), (cx - 3, cy - 2)], fill=light)
        d.rectangle([cx + 1, cy - 1, cx + 3, cy + 1], fill=mid)             # the lock
        d.point([(cx + 2, cy)], fill=dark)
    for (x, y) in ((6, 8), (7, 7), (8, 6)):                                  # the links
        d.rectangle([x, y, x + 1, y + 1], outline=mid)
        d.point([(x, y)], fill=light)
    path = os.path.join(A, "textures", "item", "handcuffs.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    w(os.path.join(A, "models", "item", "handcuffs.json"), {"parent": "minecraft:item/handheld", "textures": {"layer0": M + "item/handcuffs"}})
    return img


def write():
    textures()
    handcuffs()
    mdl = {"admiral_seat": seat(), "admiral_desk": desk()}
    for name, m in mdl.items():
        w(os.path.join(A, "models", "block", name + ".json"), m)
        w(os.path.join(A, "models", "item", name + ".json"), {"parent": M + "block/" + name})
    w(os.path.join(A, "models", "block", "admiral_desk_part.json"), {"textures": {"particle": M + "block/tavern_wood_dark"}, "elements": []})
    turn = {"north": 0, "east": 90, "south": 180, "west": 270}
    w(os.path.join(A, "blockstates", "admiral_seat.json"),
      {"variants": {"facing=%s" % f: ({"model": M + "block/admiral_seat", "y": r} if r else {"model": M + "block/admiral_seat"}) for f, r in turn.items()}})
    v = {}
    for f, r in turn.items():
        for part in ("left", "center", "right"):
            mm = {"model": M + "block/" + ("admiral_desk" if part == "center" else "admiral_desk_part")}
            if r:
                mm["y"] = r
            v["facing=%s,part=%s" % (f, part)] = mm
    w(os.path.join(A, "blockstates", "admiral_desk.json"), {"variants": v})
    w(os.path.join(D, "loot_tables", "blocks", "admiral_seat.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": M + "admiral_seat"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    w(os.path.join(D, "loot_tables", "blocks", "admiral_desk.json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": M + "admiral_desk"}], "conditions": [
        {"condition": "minecraft:block_state_property", "block": M + "admiral_desk", "properties": {"part": "center"}}]}]})
    return mdl


def preview(mdl, path="/tmp/admiral_blocks.png"):
    """Both blocks as they stand in the office (the seat behind the desk), and each alone from two sides; a man
    (1.8 blocks) beside them for the scale."""
    tiles = []
    for name, yaw, c, sc in (("admiral_seat", 200, (8, 22, 8), 5.2), ("admiral_seat", 330, (8, 22, 8), 5.2),
                             ("admiral_desk", 200, (8, 16, 8), 5.2), ("admiral_desk", 20, (8, 16, 8), 5.2)):
        tiles.append(render(mdl[name], 380, yaw=yaw, pitch=22, scale=sc, center=c))
    # the office: seat at z 31 facing south, desk at z 33 facing south (both turned 180: drawn here as north models,
    # the seat 2 blocks south of the desk, seen from the visitor's side)
    office = {"textures": T, "elements": []}
    for el in mdl["admiral_seat"]["elements"]:
        e = dict(el, **{"from": [el["from"][0], el["from"][1], el["from"][2] + 32], "to": [el["to"][0], el["to"][1], el["to"][2] + 32]})
        if "rotation" in el:
            e["rotation"] = dict(el["rotation"], origin=[el["rotation"]["origin"][0], el["rotation"]["origin"][1], el["rotation"]["origin"][2] + 32])
        office["elements"].append(e)
    office["elements"] += mdl["admiral_desk"]["elements"]
    # a man (1.8 blocks: 29 px) standing in front of the desk, for the scale
    office["elements"] += [ebox((40, 0, -14), (48, 18, -10), "k"), ebox((40, 18, -14), (48, 24, -10), "v"),
                           ebox((41, 24, -15), (47, 30, -9), "w")]
    office["textures"] = dict(T)
    big = render(office, 760, yaw=200, pitch=24, scale=6.0, center=(8, 20, 24))
    sheet = Image.new("RGB", (760 + 380 * 2, 760), (58, 62, 72))
    sheet.paste(big, (0, 0))
    for i, t in enumerate(tiles):
        sheet.paste(t, (760 + (i % 2) * 380, (i // 2) * 380))
    d = ImageDraw.Draw(sheet)
    d.text((12, 10), "Bureau de l'Amiral (vu du visiteur) - a gauche, un joueur (1,8 bloc) pour l'echelle", fill=(230, 230, 230))
    d.text((772, 10), "Siege de l'Amiral", fill=(230, 230, 230))
    d.text((772, 390), "Bureau de l'Amiral (cote ancre / cote tiroirs)", fill=(230, 230, 230))
    sheet.save(path)
    return path


if __name__ == "__main__":
    mdl = write()
    if "--preview" in sys.argv:
        print(preview(mdl))
    print("admiral blocks ok")
