"""
The two turrets made of Behemoth Moon's materials (1.6.0): the Legion's ballista and the heliorite turret.

    python tools/make_behemoon.py <"behemoth-moon V2" folder>

Writes only their own files. The ballista's parts are those of the Legion's deck ballista of Behemoth Moon (same author),
copied with their textures so that Sentinelles keeps no dependency; the heliorite turret is modelled here.
"""
import copy
import json
import math
import os
import shutil
import sys

import numpy as np
from PIL import Image

from make_assets import (ASSETS, ITEM_DISPLAY, MOD, base_elements, element, hexa, noise, fill, plate, rivets, save,
                         shade_border, tex_base_side, tex_base_top, write_json)

BM = os.path.join(sys.argv[1], "src", "main", "resources", "assets", "behemothmoon")
PARTS = {"fork": "fourche", "stock": "fut", "winch": "treuil", "arm": "bras", "rope": "corde", "bolt": "carreau", "claw": "griffe"}
SCALE = 0.56
SWAP = {"north": "south", "south": "north", "east": "west", "west": "east", "up": "up", "down": "down"}


# =========================================================================== the ballista

def legion_part(name):
    with open(os.path.join(BM, "models", "block", "legion", f"baliste_{name}.json"), encoding="utf-8") as f:
        model = json.load(f)
    for key, tex in model["textures"].items():
        short = tex.split("/")[-1]
        out = os.path.join(ASSETS, "textures", "block", "behemoon", f"legion_{short}.png")
        os.makedirs(os.path.dirname(out), exist_ok=True)
        shutil.copyfile(os.path.join(BM, "textures", "block", "legion", short + ".png"), out)
        model["textures"][key] = f"{MOD}:block/behemoon/legion_{short}"
    return model


def turned(el, move):
    """The element after a half turn about a vertical axis; move(x, y, z) gives a point's new place."""
    el = copy.deepcopy(el)
    a, b = move(*el["from"]), move(*el["to"])
    el["from"] = [round(min(p, q), 3) for p, q in zip(a, b)]
    el["to"] = [round(max(p, q), 3) for p, q in zip(a, b)]
    el["faces"] = {SWAP[d]: dict(f, rotation=(f.get("rotation", 0) + 180) % 360) if d in ("up", "down") else f
                   for d, f in el["faces"].items()}
    if "rotation" in el:
        r = el["rotation"]
        r["origin"] = [round(v, 3) for v in move(*r["origin"])]
        if r["axis"] != "y":
            r["angle"] = -r["angle"]
    return el


def ballista():
    models = {k: legion_part(v) for k, v in PARTS.items()}
    for k, m in models.items():
        write_json(m, "models", "block", "behemoon", k + ".json")
    # at rest, in one piece: what one holds and sees in the menus
    whole, textures = [], {}

    def add(part, move=None):
        for el in models[part]["elements"]:
            el = turned(el, move) if move else copy.deepcopy(el)
            for f in el["faces"].values():
                f["texture"] = "#" + models[part]["textures"][f["texture"][1:]].split("/")[-1]
            whole.append(el)
        for tex in models[part]["textures"].values():
            textures[tex.split("/")[-1]] = tex

    for part in ("fork", "stock", "winch", "arm"):
        add(part)
    add("arm", lambda x, y, z: (16 - x, y, 42 - z))
    whole.append({"from": [-11.5, 20.6, 20.8], "to": [27.5, 21.4, 21.2],
                  "faces": {d: {"uv": [0, 7, 16, 8], "texture": "#legion_lin"} for d in ("north", "south", "up", "down")}})
    textures["legion_lin"] = f"{MOD}:block/behemoon/legion_lin"
    head = [turned(e, lambda x, y, z: (8 - (x - 8) * SCALE, 12 + (y - 20) * SCALE, 8 - (z - 8) * SCALE)) for e in whole]
    return {"textures": textures, "elements": head}


# =========================================================================== the heliorite turret

def tex_sun_dark():
    img = plate("2e2529", 101)
    img[7:9, 2:14, :3] *= 0.7
    return rivets(img, "e8b85a", [(2, 2), (13, 2), (2, 13), (13, 13)])


def tex_sun_gold():
    img = noise(fill("e2ac4c"), 6, 102)
    yy, xx = np.mgrid[0:16, 0:16]
    img[(xx + yy) % 9 < 2, :3] *= 1.13
    img[(xx + yy) % 9 == 5, :3] *= 0.86
    return shade_border(img, 0.62, 1.15)


def tex_sun_crystal():
    with Image.open(os.path.join(BM, "textures", "block", "heliorite_block.png")) as im:
        img = np.array(im.convert("RGBA").resize((16, 16), Image.NEAREST), dtype=float)
    img[..., :3] = np.clip(img[..., :3] * 1.12 + 12, 0, 255)
    return img


def tex_sun_glow():
    img = fill("fff3c4")
    yy, xx = np.mgrid[0:16, 0:16]
    img[(xx + yy) % 5 == 0, :3] = hexa("ffd873")[:3]
    img[(xx + yy) % 5 == 1, :3] = hexa("ffffff")[:3]
    return img


def tex_sun_cell():
    img = plate("7a1622", 103)
    for y in (3, 4, 7, 8, 11, 12):
        img[y, 2:14, :3] = hexa("ff6a3a" if y % 4 == 3 else "c42a2a")[:3]
    return img


def octagon(tex, inner, outer, z0, z1, seed):
    """Eight bars about (8, 12): inner and outer are distances from the middle to the middle of a side."""
    half = round(outer * math.tan(math.pi / 8), 3)
    o = [8, 12, 0]
    bars = [([8 - half, 12 + inner, z0], [8 + half, 12 + outer, z1]), ([8 - half, 12 - outer, z0], [8 + half, 12 - inner, z1]),
            ([8 + inner, 12 - half, z0], [8 + outer, 12 + half, z1]), ([8 - outer, 12 - half, z0], [8 - inner, 12 + half, z1])]
    out = []
    for i, (a, b) in enumerate(bars):
        out.append(element(a, b, tex, seed=seed + i))
        out.append(element(a, b, tex, seed=seed + i + 4, rotation={"angle": 45, "axis": "z", "origin": o}))
    return out


def rays(tex, start, end, width, z0, z1, turned_by, seed):
    out = []
    w = width / 2
    for i, (a, b) in enumerate([([8 - w, 12 + start, z0], [8 + w, 12 + end, z1]), ([8 - w, 12 - end, z0], [8 + w, 12 - start, z1]),
                                ([8 + start, 12 - w, z0], [8 + end, 12 + w, z1]), ([8 - end, 12 - w, z0], [8 - start, 12 + w, z1])]):
        out.append(element(a, b, tex, seed=seed + i, rotation={"angle": 45, "axis": "z", "origin": [8, 12, 0]} if turned_by else None))
    return out


def sun():
    tx = {"dark": f"{MOD}:block/behemoon/sun_dark", "gold": f"{MOD}:block/behemoon/sun_gold", "crystal": f"{MOD}:block/behemoon/sun_crystal",
          "glow": f"{MOD}:block/behemoon/sun_glow", "cell": f"{MOD}:block/behemoon/sun_cell", "selenite": f"{MOD}:block/behemoon/sun_selenite"}
    head = [
        element([5, 8, 6], [11, 9.5, 11], "gold", seed=1),
        element([4.75, 9, 5.5], [11.25, 15, 13], "dark", seed=2),
        element([4.25, 8.75, 5], [11.75, 15.25, 6], "gold", seed=3),
        element([4.25, 8.75, 11], [11.75, 15.25, 12], "gold", seed=4),
        # what it burns, on both sides; a selenite gem on its back
        element([3, 10, 6.5], [4.75, 14, 10.5], "cell", stretch=True),
        element([11.25, 10, 6.5], [13, 14, 10.5], "cell", stretch=True),
        element([6.75, 15, 7], [9.25, 16.5, 10], "selenite", seed=5),
        element([6.25, 15, 6.5], [9.75, 15.6, 10.5], "gold", seed=6),
        element([6.5, 10.5, 13], [9.5, 13.5, 14.5], "gold", seed=7),
        element([7, 11, 14.5], [9, 13, 15.25], "cell", stretch=True),
        # four claws that hold the ring
        element([7.4, 14.6, -0.5], [8.6, 15.8, 6], "gold", seed=8, rotation={"angle": 22.5, "axis": "x", "origin": [8, 15, 6]}),
        element([7.4, 8.2, -0.5], [8.6, 9.4, 6], "gold", seed=9, rotation={"angle": -22.5, "axis": "x", "origin": [8, 9, 6]}),
        element([10.6, 11.4, -0.5], [11.8, 12.6, 6], "gold", seed=10, rotation={"angle": 22.5, "axis": "y", "origin": [11, 12, 6]}),
        element([4.2, 11.4, -0.5], [5.4, 12.6, 6], "gold", seed=11, rotation={"angle": -22.5, "axis": "y", "origin": [5, 12, 6]}),
    ]
    ring = octagon("gold", 5.4, 6.8, -1.4, 0.2, 20) + octagon("glow", 4.7, 5.4, -1.0, -0.2, 40) \
        + rays("gold", 6.7, 8.0, 3.2, -1.1, -0.1, False, 60) + rays("gold", 8.0, 9.2, 1.9, -1.0, -0.2, False, 64) \
        + rays("crystal", 9.2, 10.4, 0.8, -0.9, -0.3, False, 68) \
        + rays("crystal", 6.7, 7.8, 2.2, -1.0, -0.2, True, 72) + rays("glow", 7.8, 8.8, 1.0, -0.9, -0.3, True, 76) + [
        # its heart: a heliorite, held in the middle
        element([6.7, 10.7, -3.2], [9.3, 13.3, 4.5], "crystal", seed=80, rotation={"angle": 45, "axis": "z", "origin": [8, 12, 0]}),
        element([7.3, 11.3, -5], [8.7, 12.7, -3.2], "glow", seed=81)]
    return {"textures": tx, "elements": head}, {"textures": tx, "elements": ring}


def tex_beam():
    """Across: a soft core; along: slow waves. It scrolls along the line."""
    yy, xx = np.mgrid[0:32, 0:16]
    d = np.abs(xx - 7.5) / 8
    a = np.clip(1.15 - d * 1.15, 0, 1) ** 1.4
    wave = 0.82 + 0.18 * np.sin(yy / 32 * 2 * np.pi * 2 + d * 3)
    img = np.zeros((32, 16, 4))
    img[..., :3] = 255
    img[..., 3] = 255 * np.clip(a * wave, 0, 1)
    return img


def tex_flare():
    yy, xx = np.mgrid[0:64, 0:64]
    x, y = (xx - 31.5) / 32, (yy - 31.5) / 32
    r = np.hypot(x, y)
    glow = np.clip(1 - r, 0, 1) ** 2.4
    cross = np.clip(1 - r, 0, 1) * (np.exp(-np.abs(x) * 26) + np.exp(-np.abs(y) * 26))
    img = np.zeros((64, 64, 4))
    img[..., :3] = 255
    img[..., 3] = 255 * np.clip(glow * 1.2 + cross * 0.9, 0, 1)
    return img


BOLT = """
.............aa.
............aAWa
...........aAWAa
..........saAAa.
.........sSsaa..
........wss.....
.......wWw......
......wWw.......
.....wWw........
....bBw.........
...rbb..........
..rRrr..........
.rRRrRr.........
rRRr.rr.........
.rr..r..........
..r............."""
BOLT_PAL = {"a": "4a4860", "A": "8a88a4", "W": "d8d8ea", "s": "8a4a1e", "S": "d88a40", "w": "4e2a1c", "W2": "", "b": "7a4a16", "B": "e2ac4c",
            "r": "6e0e1c", "R": "c02036"}


# =========================================================================== together

def turret(name, side, accent, top, seed, metal, head, extra=()):
    save(tex_base_side(side, accent, seed), "textures", "block", f"base_side_{name}.png")
    save(tex_base_top(top, accent, seed + 1), "textures", "block", f"base_top_{name}.png")
    base = {"side": f"{MOD}:block/base_side_{name}", "top": f"{MOD}:block/base_top_{name}", "trim": f"{MOD}:block/base_top_{name}",
            "metal": metal, "particle": f"{MOD}:block/base_side_{name}"}
    write_json({"textures": base, "elements": base_elements()}, "models", "block", f"{name}_turret.json")
    write_json({"textures": dict(head["textures"], particle=base["particle"]), "elements": head["elements"]}, "models", "block", f"{name}_turret_head.json")
    parts = [copy.deepcopy(e) for e in head["elements"] + list(extra)]
    for el in parts:
        for f in el["faces"].values():
            f["texture"] = "#h_" + f["texture"][1:]
    display = copy.deepcopy(ITEM_DISPLAY)
    display["gui"].update(scale=[0.54, 0.54, 0.54] if name == "ballista" else [0.6, 0.6, 0.6], translation=[0, -0.5, 0])
    write_json({"parent": "block/block", "render_type": "minecraft:cutout", "display": display,
                "textures": dict(base, **{"h_" + k: v for k, v in head["textures"].items()}), "elements": base_elements() + parts},
               "models", "item", f"{name}_turret.json")
    rot = {"up": (0, 0), "down": (180, 0), "north": (90, 0), "south": (90, 180), "east": (90, 90), "west": (90, 270)}
    write_json({"variants": {f"facing={k}": {"model": f"{MOD}:block/{name}_turret", **({"x": x} if x else {}), **({"y": y} if y else {})}
                             for k, (x, y) in rot.items()}}, "blockstates", f"{name}_turret.json")


def inside(model):
    """Faces that would read beyond their texture (and show a bit of the next one) are brought back into it."""
    for el in model["elements"]:
        for f in el["faces"].values():
            for i in (0, 1):
                over = max(f["uv"][i], f["uv"][i + 2]) - 16
                if over > 0:
                    f["uv"][i], f["uv"][i + 2] = round(f["uv"][i] - over, 3), round(f["uv"][i + 2] - over, 3)
    return model


def main():
    for name, fn in {"sun_dark": tex_sun_dark, "sun_gold": tex_sun_gold, "sun_crystal": tex_sun_crystal, "sun_glow": tex_sun_glow, "sun_cell": tex_sun_cell}.items():
        save(fn(), "textures", "block", "behemoon", name + ".png")
    shutil.copyfile(os.path.join(BM, "textures", "block", "selenite_block.png"), os.path.join(ASSETS, "textures", "block", "behemoon", "sun_selenite.png"))
    save(tex_beam(), "textures", "entity", "solar_beam.png")
    save(tex_flare(), "textures", "entity", "solar_flare.png")
    head, ring = map(inside, sun())
    write_json(ring, "models", "block", "behemoon", "ring.json")
    turret("heliorite", "2e2529", "e8b85a", "241c20", 111, f"{MOD}:block/behemoon/sun_gold", head, ring["elements"])
    turret("ballista", "4a1620", "c98a34", "32101a", 121, f"{MOD}:block/behemoon/legion_fer", ballista())
    rows = BOLT.strip("\n").split("\n")
    img = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                img[y, x] = hexa({"W": "d8d8ea"}.get(c) if c == "W" and y < 4 else "9a6238" if c == "W" else BOLT_PAL[c])
    save(img, "textures", "item", "ballista_bolt.png")
    write_json({"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/ballista_bolt"}}, "models", "item", "ballista_bolt.json")


if __name__ == "__main__":
    main()
