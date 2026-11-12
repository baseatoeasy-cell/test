"""
The Lunar Almanac as an item: a real 3D tome in the hand, on the ground and in item frames, and a matching 2D icon in
inventories (forge:separate_transforms). Two states: asleep, and "awake" during a Behemoth Moon (the crescent of the
medallion and the runes of the spine burn magenta, and glow).

  textures/item/lunar_almanac_tome.png (+ _awake)   32x32, 1 texel per model pixel
  textures/item/lunar_almanac.png (+ _awake)        16x16 icons
  models/item/lunar_almanac.json (+ _awake), lunar_almanac_3d.json (+ _awake)

    python tools/make_almanac_item.py
"""
import json
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon")
TEX = os.path.join(ASSETS, "textures", "item")
MODELS = os.path.join(ASSETS, "models", "item")


def hexa(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)] + [255], dtype=float)


LEATHER_DARK, LEATHER, LEATHER_LIGHT = hexa("10132a"), hexa("1c2146"), hexa("2e3768")
SILVER_DARK, SILVER, SILVER_LIGHT = hexa("4e546e"), hexa("9aa2c0"), hexa("e6ebfa")
GEM, GEM_LIGHT = hexa("9b4dff"), hexa("f0c8ff")
VELLUM, VELLUM_DARK, VELLUM_EDGE = hexa("eadcbc"), hexa("cbb68a"), hexa("9c7f52")
RIBBON, RIBBON_DARK = hexa("7a35c4"), hexa("45197a")
RUNE = hexa("6f58b8")
AWAKE, AWAKE_HOT = hexa("ff3fa8"), hexa("ffd0f0")

# texture regions (texels in the 32x32 sheet): name -> (x, y, w, h)
R = {
    "front": (0, 0, 10, 13), "back": (10, 0, 10, 13), "spine": (20, 0, 5, 13),
    "fore": (25, 0, 3, 12), "edge_v": (28, 0, 1, 13), "edge_v2": (29, 0, 1, 13),
    "pages_top": (0, 13, 10, 3), "edge_h": (10, 13, 10, 1), "edge_h2": (10, 14, 10, 1),
    "medallion": (0, 16, 6, 6), "silver": (6, 16, 4, 4), "gem": (10, 16, 1, 1), "ribbon": (11, 16, 1, 3),
    "band": (12, 16, 5, 1), "band_side": (17, 16, 1, 1), "clasp": (18, 16, 2, 5),
}


def leather(rng, w, h):
    n = rng.random((h, w))
    img = LEATHER_DARK * (1 - n[..., None]) * 0.5 + LEATHER * 0.5 + LEATHER_LIGHT * (n[..., None] * 0.25)
    img[..., 3] = 255
    return img


def paint(awake):
    rng = np.random.default_rng(4)
    sheet = np.zeros((32, 32, 4))

    def put(name, img):
        x, y, w, h = R[name]
        sheet[y:y + h, x:x + w] = img

    # front cover: midnight leather, a silver filet, a few embedded star specks, worn corners
    f = leather(rng, 10, 13)
    f[1, 1:9] = f[11, 1:9] = SILVER_DARK
    f[1:12, 1] = f[1:12, 8] = SILVER_DARK
    for (x, y) in ((3, 3), (6, 10), (2, 8), (7, 2)):
        f[y, x] = SILVER_LIGHT
    f[0, :] = f[0, :] * 0.6 + LEATHER_LIGHT * 0.4
    put("front", f)
    # back cover: the phases of the moon in a column of silver dots
    b = leather(rng, 10, 13)
    b[1, 1:9] = b[11, 1:9] = SILVER_DARK
    b[1:12, 1] = b[1:12, 8] = SILVER_DARK
    for i, y in enumerate(range(3, 11, 2)):
        b[y, 4] = SILVER if i % 2 else SILVER_LIGHT
        b[y, 5] = SILVER_DARK if i < 2 else SILVER
    put("back", b)
    # spine: darker leather, runes down the middle (glowing magenta when awake)
    s = leather(rng, 5, 13) * np.array([0.8, 0.8, 0.8, 1])
    for y in (2, 5, 9):
        s[y, 2] = AWAKE if awake else RUNE
        s[y + 1, 1] = AWAKE_HOT if awake else RUNE * 0.8
        s[y + 1, 3] = AWAKE if awake else RUNE * 0.8
    put("spine", s)
    # page block: the fore-edge shows the layers of pages (vertical lines), aged at the ends
    fo = np.zeros((12, 3, 4))
    for x in range(3):
        fo[:, x] = VELLUM if x % 2 == 0 else VELLUM_DARK
    fo[0] = fo[0] * 0.8 + VELLUM_EDGE * 0.2
    fo[-1] = fo[-1] * 0.8 + VELLUM_EDGE * 0.2
    put("fore", fo)
    pt = np.zeros((3, 10, 4))
    for y in range(3):
        pt[y] = VELLUM if y % 2 == 0 else VELLUM_DARK
    pt[:, -1] = pt[:, -1] * 0.7 + VELLUM_EDGE * 0.3
    put("pages_top", pt)
    put("edge_v", np.tile(LEATHER_DARK, (13, 1, 1)))
    put("edge_v2", np.tile(LEATHER, (13, 1, 1)))
    put("edge_h", np.tile(LEATHER_DARK, (1, 10, 1)))
    put("edge_h2", np.tile(LEATHER, (1, 10, 1)))
    # medallion: a silver rim around a dark hollow, a bright crescent moon on its left (magenta and glowing when awake)
    lit, hot = (AWAKE, AWAKE_HOT) if awake else (SILVER_LIGHT, SILVER_LIGHT)
    rows = [".rrrr.", "rLHddr", "rLdddr", "rLdddr", "rLHddr", ".rrrr."]
    m = np.zeros((6, 6, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            m[y, x] = {".": np.zeros(4), "r": SILVER, "L": lit, "H": hot, "d": hexa("1a1d38")}[ch]
    m[0, 1:5] = SILVER_LIGHT
    m[5, 1:5] = SILVER_DARK
    put("medallion", m)
    put("silver", np.array([[SILVER_LIGHT, SILVER, SILVER, SILVER_DARK]] * 4))
    put("gem", np.array([[AWAKE_HOT if awake else GEM]]))
    put("ribbon", np.array([[RIBBON], [RIBBON], [RIBBON_DARK]]))
    put("band", np.array([[SILVER_LIGHT, SILVER, SILVER, SILVER, SILVER_DARK]]))
    put("band_side", np.array([[SILVER]]))
    put("clasp", np.array([[SILVER_LIGHT, SILVER]] + [[SILVER, SILVER_DARK]] * 3 + [[SILVER_DARK, SILVER_DARK]]))
    return sheet


def uv(name, flip_x=False):
    x, y, w, h = R[name]
    u0, v0, u1, v1 = x / 2, y / 2, (x + w) / 2, (y + h) / 2
    return [u1, v0, u0, v1] if flip_x else [u0, v0, u1, v1]


def face(name, glow=False, flip_x=False):
    f = {"uv": uv(name, flip_x), "texture": "#tome"}
    if glow:
        f["forge_data"] = {"block_light": 15, "sky_light": 15}
    return f


def box(frm, to, faces, name=None):
    e = {"from": frm, "to": to, "faces": faces}
    if name:
        e["name"] = name
    return e


def all_faces(name, glow=False):
    return {d: face(name, glow) for d in ("north", "south", "east", "west", "up", "down")}


def model(awake):
    els = []
    # covers (front faces south, toward the viewer in first/third person and in item frames)
    els.append(box([3.5, 1.5, 9.5], [13.5, 14.5, 10.5], {
        "south": face("front"), "north": face("edge_h2"), "east": face("edge_v"),
        "up": face("edge_h"), "down": face("edge_h")}, "front_cover"))
    els.append(box([3.5, 1.5, 5.5], [13.5, 14.5, 6.5], {
        "north": face("back", flip_x=True), "south": face("edge_h2"), "east": face("edge_v"),
        "up": face("edge_h"), "down": face("edge_h")}, "back_cover"))
    # the page block, slightly recessed
    els.append(box([4, 2, 6.5], [13, 14, 9.5], {
        "east": face("fore"), "up": face("pages_top"), "down": face("pages_top")}, "pages"))
    # rounded spine and its silver bands (the runes glow when awake)
    els.append(box([2.5, 1.5, 5.5], [3.5, 14.5, 10.5], {
        "west": face("spine", glow=awake), "up": face("edge_h"), "down": face("edge_h"),
        "north": face("edge_v"), "south": face("edge_v")}, "spine"))
    for y in (3.5, 7.5, 11.5):
        els.append(box([2.25, y, 5.25], [2.75, y + 1, 10.75], {
            "west": face("band"), "up": face("band"), "down": face("band"),
            "north": face("band_side"), "south": face("band_side")}, "band"))
    # moon-silver corner guards, front and back
    for (x0, x1) in ((3.5, 5.5), (11.75, 13.75)):
        for (y0, y1) in ((1.25, 3.25), (12.75, 14.75)):
            els.append(box([x0, y0, 10.5], [x1, y1, 10.75], {**all_faces("silver")}, "corner_front"))
            els.append(box([x0, y0, 5.25], [x1, y1, 5.5], {**all_faces("silver")}, "corner_back"))
    # the medallion and its gem
    els.append(box([5.5, 5, 10.5], [11.5, 11, 10.85], {
        "south": face("medallion", glow=awake), "east": face("silver"), "west": face("silver"),
        "up": face("silver"), "down": face("silver")}, "medallion"))
    els.append(box([8.5, 7.5, 10.85], [9.5, 8.5, 11.1], {**all_faces("gem", glow=True)}, "gem"))
    # the clasp: a silver strap over the fore-edge, its plate on the front cover
    els.append(box([13.5, 7, 5.75], [13.85, 9, 10.25], {
        "east": face("silver"), "up": face("silver"), "down": face("silver")}, "strap"))
    els.append(box([12.5, 6.75, 10.5], [13.85, 9.25, 10.8], {
        "south": face("clasp"), "east": face("silver"), "up": face("silver"), "down": face("silver"),
        "west": face("silver")}, "clasp"))
    # a violet ribbon slipping out at the bottom
    els.append(box([5, 0.25, 7.75], [6, 2, 8.25], {
        "south": face("ribbon"), "north": face("ribbon"), "east": face("ribbon"), "west": face("ribbon")}, "ribbon"))
    return {
        "credit": "Behemoth Moon - generated by tools/make_almanac_item.py",
        "textures": {"tome": "behemothmoon:item/lunar_almanac_tome" + ("_awake" if awake else ""),
                     "particle": "behemothmoon:item/lunar_almanac_tome" + ("_awake" if awake else "")},
        "elements": els,
        "display": {
            "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.6, 0.6, 0.6]},
            "firstperson_righthand": {"rotation": [0, -70, 15], "translation": [1.13, 3.2, 1.13], "scale": [0.6, 0.6, 0.6]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
            "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]},
            "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
            "gui": {"rotation": [20, -30, 0], "scale": [0.85, 0.85, 0.85]},
        },
    }


def icon(awake):
    """16x16 inventory icon: the closed tome seen from the front, spine on the left, page edges on the right."""
    img = np.zeros((16, 16, 4))
    rng = np.random.default_rng(9)
    O = hexa("07081a")
    # outline + spine
    img[1:15, 2:13] = O
    img[2:14, 3:12] = leather(rng, 9, 12)
    img[1:15, 2] = O
    img[2:14, 3] = LEATHER_DARK
    for y in (4, 8, 11):
        img[y, 2:4] = SILVER
    # page edges on the right and the bottom
    img[2:14, 12] = VELLUM
    img[2:14, 13] = O
    img[3:13, 12] = VELLUM_DARK
    img[14, 4:13] = VELLUM_DARK
    img[15, 4:13] = O
    # silver filet and corners
    img[3, 5:11] = SILVER_DARK
    img[12, 5:11] = SILVER_DARK
    for (x, y) in ((3, 2), (4, 2), (3, 13), (4, 13), (10, 2), (11, 2), (11, 3), (10, 13), (11, 13), (11, 12)):
        img[y, x] = SILVER_LIGHT if y < 8 else SILVER
    # medallion: a silver crescent moon with a violet gem in its hollow
    for (x, y) in ((7, 5), (8, 5), (6, 6), (5, 7), (5, 8), (6, 9), (7, 10), (8, 10)):
        img[y, x] = AWAKE if awake else SILVER_LIGHT
    for (x, y) in ((6, 7), (6, 8), (7, 6), (7, 9)):
        img[y, x] = AWAKE_HOT if awake else SILVER
    img[7, 8] = AWAKE_HOT if awake else GEM_LIGHT
    img[8, 8] = AWAKE if awake else GEM
    # clasp
    img[7:9, 11] = SILVER_LIGHT
    img[7:9, 12] = SILVER
    # ribbon
    img[14, 5] = RIBBON
    img[15, 5] = RIBBON_DARK
    return img


def save_png(arr, path):
    Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA").save(path)


def main():
    for awake in (False, True):
        suffix = "_awake" if awake else ""
        save_png(paint(awake), os.path.join(TEX, "lunar_almanac_tome%s.png" % suffix))
        save_png(icon(awake), os.path.join(TEX, "lunar_almanac%s.png" % suffix))
        with open(os.path.join(MODELS, "lunar_almanac_3d%s.json" % suffix), "w") as f:
            json.dump(model(awake), f, indent=2)
        top = {
            "loader": "forge:separate_transforms",
            "gui_light": "front",
            "base": {"parent": "behemothmoon:item/lunar_almanac_3d%s" % suffix},
            "perspectives": {
                "gui": {"parent": "minecraft:item/generated", "textures": {"layer0": "behemothmoon:item/lunar_almanac%s" % suffix}}
            },
        }
        if not awake:
            top["overrides"] = [{"predicate": {"behemothmoon:awake": 1.0}, "model": "behemothmoon:item/lunar_almanac_awake"}]
        with open(os.path.join(MODELS, "lunar_almanac%s.json" % suffix), "w") as f:
            json.dump(top, f, indent=2)
    print("almanac item: 3D tome + icons written")


if __name__ == "__main__":
    main()
