"""
Generates every client asset of Sentinelles: block / item textures, the GUI, block and item models, blockstates.

    python tools/make_assets.py

Needs numpy and Pillow. Output: src/main/resources/assets/sentinelles/
Turret = static base (block model) + head (separate model, rotated by the block entity renderer).
The item model of a turret is the base and the head merged.
"""
import json
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "sentinelles")
MOD = "sentinelles"
rng = np.random.default_rng(7)


# =========================================================================== helpers

def hexa(h, a=255):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)] + [a], dtype=float)


def save(img_arr, *path):
    out = os.path.join(ASSETS, *path)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    arr = np.clip(img_arr, 0, 255).astype(np.uint8)
    Image.fromarray(arr, "RGBA").save(out)


def write_json(data, *path):
    out = os.path.join(ASSETS, *path)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def fill(color, size=16):
    img = np.zeros((size, size, 4))
    img[:, :] = hexa(color)
    return img


def noise(img, amount, seed=None):
    r = np.random.default_rng(seed) if seed is not None else rng
    n = r.normal(0, amount, img.shape[:2])
    img[..., :3] += n[..., None]
    return img


def shade_border(img, dark=0.65, light=1.18, width=1):
    s = img.shape[0]
    img[:width, :, :3] *= light
    img[:, :width, :3] *= light
    img[s - width:, :, :3] *= dark
    img[:, s - width:, :3] *= dark
    return img


def rivets(img, color, positions):
    for (x, y) in positions:
        img[y, x] = hexa(color)
        if y + 1 < img.shape[0] and x + 1 < img.shape[1]:
            img[y + 1, x + 1, :3] *= 0.6
    return img


def plate(base, seed, border=True, rivet=None):
    img = noise(fill(base), 7, seed)
    if border:
        shade_border(img)
    if rivet:
        rivets(img, rivet, [(2, 2), (13, 2), (2, 13), (13, 13)])
    return img


# =========================================================================== block textures

def tex_gun_metal():
    img = plate("3a3d42", 1)
    img[7:9, :, :3] *= 0.75
    img[:, 7:9, :3] *= 0.85
    return rivets(img, "8a9099", [(2, 2), (13, 2), (2, 13), (13, 13)])


def tex_barrel_end():
    img = plate("2a2c30", 2)
    yy, xx = np.mgrid[0:16, 0:16]
    for cx, cy in [(5, 5), (10.5, 5), (5, 10.5), (10.5, 10.5)]:
        d = np.hypot(xx - cx, yy - cy)
        img[d < 2.2, :3] = hexa("0b0b0d")[:3]
        ring = (d >= 2.2) & (d < 2.9)
        img[ring, :3] = hexa("5b6068")[:3]
    return img


def tex_mortar_bore():
    img = plate("2a2c30", 3)
    yy, xx = np.mgrid[0:16, 0:16]
    d = np.hypot(xx - 7.5, yy - 7.5)
    img[d < 4.6, :3] = hexa("080809")[:3]
    img[(d >= 4.6) & (d < 5.6), :3] = hexa("6b7079")[:3]
    return img


def tex_brass():
    img = plate("b5893a", 4, rivet="f0d58a")
    img[5, 1:15, :3] *= 0.8
    img[10, 1:15, :3] *= 0.8
    return img


def tex_steel():
    img = plate("7d8794", 5, rivet="c9d1db")
    img[1:15, 7, :3] *= 0.82
    return img


def tex_hazard():
    img = plate("4a4f57", 6)
    yy, xx = np.mgrid[0:16, 0:16]
    band = (yy >= 1) & (yy <= 4)
    stripes = ((xx + yy) // 3) % 2 == 0
    img[band & stripes, :3] = hexa("e8b923")[:3]
    img[band & ~stripes, :3] = hexa("1d1d1f")[:3]
    return img


def tex_copper_coil():
    img = fill("b46a3c")
    noise(img, 6, 8)
    for y in range(0, 16, 2):
        img[y, :, :3] = hexa("e39a62")[:3]
        img[y + 1, :, :3] = hexa("7a3f22")[:3]
    return img


def tex_tesla_orb():
    img = fill("9fb8d6")
    yy, xx = np.mgrid[0:16, 0:16]
    d = np.hypot(xx - 6, yy - 6)
    img[..., :3] += (np.clip(6 - d, 0, 6) * 14)[..., None]
    noise(img, 4, 9)
    return img


def tex_frost_body():
    img = plate("8fb6d9", 10, rivet="e8f6ff")
    img[..., :3] = img[..., :3] * 0.9 + hexa("cde9ff")[:3] * 0.1
    return img


def tex_frost_crystal():
    img = fill("a9e4ff")
    yy, xx = np.mgrid[0:16, 0:16]
    facets = ((xx + 2 * yy) % 7 < 2)
    img[facets, :3] = hexa("e9fbff")[:3]
    img[(xx - yy) % 9 == 0, :3] = hexa("6cc3f0")[:3]
    noise(img, 4, 11)
    return img


def tex_gold():
    img = plate("d9a92c", 12, rivet="fff1a8")
    img[3:13, 3:13, :3] *= 1.06
    return img


def tex_support_marble():
    img = fill("ece6da")
    noise(img, 4, 16)
    yy, xx = np.mgrid[0:16, 0:16]
    vein = np.abs(np.sin((xx * 0.7 + yy * 1.3) * 0.9) * 6 - (yy % 7)) < 0.6
    img[vein, :3] = hexa("d4b25a")[:3]
    shade_border(img, 0.82, 1.06)
    return img


def tex_support_crystal():
    img = fill("ff8fb3")
    yy, xx = np.mgrid[0:16, 0:16]
    # vertical gradient + bright facets
    img[..., :3] += ((15 - yy) * 3.5)[..., None]
    img[(xx + yy) % 6 == 0, :3] = hexa("ffe3ee")[:3]
    img[(xx - yy) % 8 == 0, :3] = hexa("e0557f")[:3]
    img[6:10, 6:10, :3] = hexa("fff4f8")[:3]
    return img


def tex_support_cross():
    img = fill("e8323f")
    noise(img, 3, 17)
    img[0, :, :3] = hexa("ff8a92")[:3]
    img[:, 0, :3] = hexa("ff8a92")[:3]
    img[15, :, :3] = hexa("9c1824")[:3]
    img[:, 15, :3] = hexa("9c1824")[:3]
    return img


def tex_sculk_shell():
    img = fill("0f2a33")
    noise(img, 8, 14)
    r = np.random.default_rng(15)
    for _ in range(14):
        x, y = r.integers(0, 16, 2)
        img[y, x, :3] = hexa("1f5f6e")[:3]
    shade_border(img, 0.6, 1.25)
    return img


def tex_sculk_core():
    img = fill("06171d")
    yy, xx = np.mgrid[0:16, 0:16]
    d = np.hypot(xx - 7.5, yy - 7.5)
    glow = np.clip(1.0 - d / 7.0, 0, 1)
    img[..., :3] += glow[..., None] * hexa("29dfeb")[:3] * 0.95
    img[d < 2.0, :3] = hexa("c8fdff")[:3]
    return img


def tex_ocean_plate():
    img = plate("2f7f78", 18, rivet="9ff3e6")
    yy, xx = np.mgrid[0:16, 0:16]
    img[(yy % 5 == 2) & (xx > 1) & (xx < 14), :3] *= 0.8
    return img


def fpx(img, x0, y0, x1, y1, color):
    img[y0:y1 + 1, x0:x1 + 1] = hexa(color)


def tex_fuel_tank():
    """Side of a lying gas cylinder: red, lit from above, yellow label band in the middle."""
    img = np.zeros((16, 16, 4))
    rows = ["ff7a66", "e8463a", "d63a2e", "c93228", "c02c23", "b8281f", "b0241c", "a82019",
            "a01d17", "981a14", "901712", "861410", "7c120e", "70100c", "640d0a", "540a08"]
    for y, c in enumerate(rows):
        img[y, :] = hexa(c)
    noise(img, 2, 41)
    fpx(img, 6, 0, 9, 15, "e8b923")
    for y in range(0, 16, 3):
        fpx(img, 6, y, 9, y, "1d1d1f")
    fpx(img, 5, 0, 5, 15, "7a5c10")
    fpx(img, 10, 0, 10, 15, "7a5c10")
    return img


def tex_fuel_tank_top():
    img = fill("e04a3c")
    noise(img, 2, 42)
    fpx(img, 0, 0, 15, 0, "ff8a78")
    fpx(img, 0, 6, 15, 9, "e8b923")
    fpx(img, 0, 6, 15, 6, "7a5c10")
    fpx(img, 0, 9, 15, 9, "7a5c10")
    return img


def tex_tank_cap():
    img = fill("8a1a12")
    yy, xx = np.mgrid[0:16, 0:16]
    d = np.hypot(xx - 7.5, yy - 7.5)
    img[d < 7.5, :3] = hexa("b8281f")[:3]
    img[(d >= 6.5) & (d < 7.5), :3] = hexa("6a120c")[:3]
    img[d < 3.5, :3] = hexa("9aa2ac")[:3]          # valve
    img[d < 1.6, :3] = hexa("3a3f46")[:3]
    fpx(img, 7, 1, 8, 3, "c9d1db")                  # valve handle
    return img


def tex_flame_body():
    img = fill("3c4046")
    noise(img, 2, 43)
    fpx(img, 0, 0, 15, 0, "5c626b")
    fpx(img, 0, 0, 0, 15, "5c626b")
    fpx(img, 0, 15, 15, 15, "26292e")
    fpx(img, 15, 0, 15, 15, "26292e")
    fpx(img, 1, 12, 14, 13, "ff7a1f")               # orange heat band
    fpx(img, 1, 13, 14, 13, "c2550f")
    for x, y in ((2, 2), (13, 2), (2, 9), (13, 9)):
        fpx(img, x, y, x, y, "8a9099")
    return img


def tex_flame_decal():
    img = tex_flame_body()
    flame = [
        "......o.......",
        ".....oo.......",
        ".....ooo..o...",
        "....ooYoo.o...",
        "...ooYYoooo...",
        "...oYYYYoo....",
        "..ooYWWYYoo...",
        "..oYYWWWYYo...",
        "..oYWWWWWYo...",
        "...oYWWWYo....",
        "....ooooo.....",
    ]
    pal = {"o": "ff6a1a", "Y": "ffd23a", "W": "fff6c8"}
    for y, row in enumerate(flame):
        for x, ch in enumerate(row):
            if ch != ".":
                fpx(img, x + 1, y + 1, x + 1, y + 1, pal[ch])
    return img


def tex_flame_barrel():
    """Long nozzle tube: dark steel with blued heat bands toward the muzzle (texture top = muzzle side)."""
    img = fill("2f3338")
    noise(img, 2, 44)
    for y, c in ((1, "4a3a6a"), (2, "3d4a7a"), (4, "5a4a2a"), (6, "4a3a6a")):
        fpx(img, 0, y, 15, y, c)
    fpx(img, 0, 0, 15, 0, "1d1f23")
    fpx(img, 0, 15, 15, 15, "1d1f23")
    fpx(img, 0, 0, 0, 15, "4b525c")
    return img


def tex_flame_shroud():
    """Perforated heat shield around the nozzle."""
    img = fill("6a727c")
    noise(img, 2, 45)
    for y in range(2, 15, 3):
        for x in range(2 + (y // 3) % 2, 15, 3):
            fpx(img, x, y, x, y, "1d1f23")
            if x + 1 < 16:
                fpx(img, x + 1, y, x + 1, y, "3a3f46")
    fpx(img, 0, 0, 15, 0, "9aa2ac")
    fpx(img, 0, 15, 15, 15, "3a3f46")
    return img


def tex_flame_nozzle():
    img = fill("2a2c30")
    yy, xx = np.mgrid[0:16, 0:16]
    d = np.hypot(xx - 7.5, yy - 7.5)
    img[d < 7.6, :3] = hexa("3a3f46")[:3]
    img[(d >= 6.6) & (d < 7.6), :3] = hexa("1d1f23")[:3]
    img[d < 4.8, :3] = hexa("ff8a1f")[:3]            # glowing ring
    img[d < 3.8, :3] = hexa("c2550f")[:3]
    img[d < 2.8, :3] = hexa("0b0b0d")[:3]            # bore
    return img


def tex_hose():
    img = fill("1f2226")
    noise(img, 2, 46)
    for x in range(0, 16, 2):
        fpx(img, x, 0, x, 15, "2c3036")
    return img


def tex_pilot_flame_frames():
    """4-frame flickering pilot flame (animated texture, transparent background)."""
    frames = []
    shapes = [
        ["......", "..o...", "..oo..", ".oYo..", ".oYYo.", "oYWYo.", "oYWWYo", ".oYYo."],
        ["......", "...o..", "..oo..", "..oYo.", ".oYYo.", ".oYWYo", "oYWWYo", ".oYYo."],
        ["..o...", "..oo..", ".ooo..", ".oYo..", ".oYYo.", "oYWYo.", "oYWWYo", ".oYYo."],
        ["......", "......", "...o..", "..oo..", ".oYYo.", ".oYWo.", "oYWWYo", ".oYYo."],
    ]
    pal = {"o": "ff6a1a", "Y": "ffd23a", "W": "fff6c8"}
    for shape in shapes:
        img = np.zeros((16, 16, 4))
        for y, row in enumerate(shape):
            for x, ch in enumerate(row):
                if ch != ".":
                    # each flame pixel is 2x2 so the 8x8 drawing fills the 16x16 frame
                    fpx(img, x * 2 + 2, y * 2, x * 2 + 3, y * 2 + 1, pal[ch])
        frames.append(img)
    return np.concatenate(frames, axis=0)


def tex_workbench_top():
    img = plate("6f7883", 19, rivet="c9d1db")
    # a blueprint sheet on the bench
    img[3:12, 2:10, :3] = hexa("2d5f9e")[:3]
    img[3:12, 2, :3] = hexa("1d4373")[:3]
    for y in (5, 7, 9):
        img[y, 3:9, :3] = hexa("cfe3ff")[:3]
    img[4:11, 6, :3] = hexa("cfe3ff")[:3]
    # a wrench
    img[11:14, 12, :3] = hexa("b9c0c8")[:3]
    img[10, 11:14, :3] = hexa("b9c0c8")[:3]
    return img


def tex_base_side(main, accent, seed):
    img = plate(main, seed)
    img[0:2, :, :3] = hexa(accent)[:3]
    img[0, :, :3] *= 1.2
    img[13:16, :, :3] *= 0.7
    rivets(img, accent, [(3, 7), (12, 7)])
    return img


def tex_base_top(main, accent, seed):
    img = plate(main, seed)
    yy, xx = np.mgrid[0:16, 0:16]
    d = np.hypot(xx - 7.5, yy - 7.5)
    img[(d > 5.5) & (d < 6.6), :3] = hexa(accent)[:3]
    return img


BLOCK_TEXTURES = {
    "gun_metal": tex_gun_metal,
    "barrel_end": tex_barrel_end,
    "mortar_bore": tex_mortar_bore,
    "brass_plate": tex_brass,
    "steel_plate": tex_steel,
    "hazard_plate": tex_hazard,
    "copper_coil": tex_copper_coil,
    "tesla_orb": tex_tesla_orb,
    "frost_body": tex_frost_body,
    "frost_crystal": tex_frost_crystal,
    "gold_trim": tex_gold,
    "support_marble": tex_support_marble,
    "support_crystal": tex_support_crystal,
    "support_cross": tex_support_cross,
    "ocean_plate": tex_ocean_plate,
    "fuel_tank": tex_fuel_tank,
    "fuel_tank_top": tex_fuel_tank_top,
    "tank_cap": tex_tank_cap,
    "flame_body": tex_flame_body,
    "flame_decal": tex_flame_decal,
    "flame_barrel": tex_flame_barrel,
    "flame_shroud": tex_flame_shroud,
    "flame_nozzle": tex_flame_nozzle,
    "hose": tex_hose,
    "sculk_shell": tex_sculk_shell,
    "sculk_core": tex_sculk_core,
}

# base look per tier: (side main, accent, top main)
BASES = {
    "wood": ("6b5034", "a07a4c", "5a432b"),
    "brass": ("4a4f57", "c99a42", "3d4148"),
    "steel": ("59616c", "45b0e6", "4b525c"),
    "arcane": ("4c4a6b", "a98cf0", "3f3d5c"),
    "holy": ("e6dfd0", "d4a92c", "d9d1bf"),
    "ocean": ("2a5f5b", "7fe0d0", "234f4c"),
    "inferno": ("3a3236", "ff7a1f", "2e282b"),
    "sculk": ("13272e", "29dfeb", "0d1e24"),
}


# =========================================================================== models

def face_uv(direction, frm, to, seed):
    """Explicit UVs inside 0..16 (elements may go outside the block, auto-UV would not)."""
    sx, sy, sz = (to[i] - frm[i] for i in range(3))
    if direction in ("north", "south"):
        w, h = sx, sy
    elif direction in ("east", "west"):
        w, h = sz, sy
    else:
        w, h = sx, sz
    w = min(16.0, max(0.5, w))
    h = min(16.0, max(0.5, h))
    u0 = (seed * 5) % (16 - w + 1) if w < 16 else 0
    v0 = (seed * 3) % (16 - h + 1) if h < 16 else 0
    return [round(u0, 3), round(v0, 3), round(u0 + w, 3), round(v0 + h, 3)]


def element(frm, to, tex, faces=None, seed=0, rotation=None, stretch=False):
    """faces: optional {direction: texture key} overrides (e.g. the barrel's muzzle)."""
    out = {"from": frm, "to": to, "faces": {}}
    if rotation:
        out["rotation"] = rotation
    for i, d in enumerate(("north", "east", "south", "west", "up", "down")):
        t = (faces or {}).get(d, tex)
        if stretch or ((faces or {}).get(d) is not None and d in ("north", "south")):
            uv = [0, 0, 16, 16]
        else:
            uv = face_uv(d, frm, to, seed + i)
        out["faces"][d] = {"uv": uv, "texture": "#" + t}
    return out


def base_elements():
    return [
        element([1, 0, 1], [15, 4, 15], "side", {"up": "top", "down": "top"}),
        element([2, 4, 2], [14, 5, 14], "trim", seed=3),
        element([5, 5, 5], [11, 8, 11], "metal", seed=5),
    ]


HEADS = {
    "crossbow": {
        "textures": {"wood": "minecraft:block/spruce_planks", "limb": "minecraft:block/stripped_dark_oak_log",
                     "metal": "minecraft:block/iron_block", "string": "minecraft:block/white_wool"},
        "elements": [
            element([6, 8, 6], [10, 9, 10], "metal", seed=1),
            element([6, 9, 3], [10, 13, 13], "wood", seed=2),
            element([1, 11.5, 3], [15, 12.5, 5], "limb", seed=3),
            element([2, 11.75, 5], [14, 12.25, 5.5], "string", seed=4),
            element([7, 12, -3], [9, 13, 3], "metal", seed=5),
            element([7.5, 13, 8], [8.5, 14, 11], "metal", seed=6),
        ],
    },
    "gatling": {
        "textures": {"body": f"{MOD}:block/brass_plate", "gun": f"{MOD}:block/gun_metal",
                     "muzzle": f"{MOD}:block/barrel_end", "box": f"{MOD}:block/steel_plate"},
        "elements": [
            element([6, 8, 7], [10, 9, 11], "gun", seed=1),
            element([4, 9, 6], [12, 15, 13], "body", seed=2),
            element([5.5, 9.5, -5], [10.5, 14.5, 6], "gun", {"north": "muzzle"}, seed=3),
            element([5, 9, -2], [11, 15, -1], "body", seed=4),
            element([12, 9, 7], [15, 13, 12], "box", seed=5),
        ],
    },
    "mortar": {
        "textures": {"body": f"{MOD}:block/brass_plate", "gun": f"{MOD}:block/gun_metal",
                     "muzzle": f"{MOD}:block/mortar_bore"},
        "elements": [
            element([4, 8, 5], [12, 11, 11], "body", seed=1),
            element([5, 9, -2], [11, 15, 10], "gun", {"north": "muzzle"}, seed=2),
            element([4.5, 8.5, 1], [11.5, 15.5, 2], "body", seed=3),
            element([4.5, 8.5, 6], [11.5, 15.5, 7], "body", seed=4),
        ],
    },
    "flak": {
        "textures": {"body": f"{MOD}:block/steel_plate", "gun": f"{MOD}:block/gun_metal",
                     "muzzle": f"{MOD}:block/barrel_end", "plate": f"{MOD}:block/hazard_plate"},
        "elements": [
            element([4, 8, 5], [12, 15, 13], "body", {"south": "plate"}, seed=1),
            element([4.5, 11, -6], [6.5, 13, 5], "gun", seed=2),
            element([9.5, 11, -6], [11.5, 13, 5], "gun", seed=3),
            element([4, 10.5, -8], [7, 13.5, -6], "gun", {"north": "muzzle"}, seed=4),
            element([9, 10.5, -8], [12, 13.5, -6], "gun", {"north": "muzzle"}, seed=5),
            element([7, 15, 7], [9, 17, 10], "gun", seed=6),
        ],
    },
    "aquatic": {
        # harpoon gun: teal hull, barrel with a harpoon sticking out, prismarine air tanks
        "textures": {"hull": f"{MOD}:block/ocean_plate", "gun": f"{MOD}:block/gun_metal",
                     "tip": "minecraft:block/iron_block", "tank": "minecraft:block/prismarine_bricks",
                     "muzzle": f"{MOD}:block/mortar_bore"},
        "elements": [
            element([6, 8, 6], [10, 9, 10], "gun", seed=1),
            element([4, 9, 5], [12, 14, 12], "hull", seed=2),
            element([6, 9.5, -3], [10, 13.5, 5], "gun", {"north": "muzzle"}, seed=3),
            element([7.25, 10.75, -8], [8.75, 12.25, -3], "tip", seed=4),
            element([6.5, 10.5, -8.5], [9.5, 12.5, -7.5], "tip", seed=5),
            element([12, 9, 6], [14, 13, 11], "tank", seed=6),
            element([2, 9, 6], [4, 13, 11], "tank", seed=7),
        ],
    },
    "flamethrower": {
        # flamethrower: long lance with a perforated heat shield, flared nozzle and a dancing pilot flame,
        # two lying gas cylinders behind, joined to the receiver by a hose
        "textures": {"body": f"{MOD}:block/flame_body", "decal": f"{MOD}:block/flame_decal",
                     "barrel": f"{MOD}:block/flame_barrel", "shroud": f"{MOD}:block/flame_shroud",
                     "nozzle": f"{MOD}:block/flame_nozzle", "tank": f"{MOD}:block/fuel_tank",
                     "tank_top": f"{MOD}:block/fuel_tank_top", "cap": f"{MOD}:block/tank_cap",
                     "hose": f"{MOD}:block/hose", "flame": f"{MOD}:block/pilot_flame",
                     "gun": f"{MOD}:block/gun_metal"},
        "elements": [
            element([6, 8, 6], [10, 9, 10], "gun", seed=1),
            # receiver with the flame logo on top
            element([5.5, 9, 4], [10.5, 13, 11], "body", {"up": "decal"}, stretch=True),
            # lance, heat shield, flared nozzle
            element([7, 10, -6], [9, 12, 4], "barrel", stretch=True),
            element([6.5, 9.5, -3], [9.5, 12.5, 2], "shroud", stretch=True),
            element([6, 9, -8], [10, 13, -6], "body", {"north": "nozzle"}, stretch=True),
            # pilot flame dancing in front of the nozzle (animated, both directions visible)
            {"from": [8, 9, -12], "to": [8, 13, -8], "shade": False,
             "faces": {"east": {"uv": [16, 0, 0, 16], "texture": "#flame"},
                       "west": {"uv": [0, 0, 16, 16], "texture": "#flame"}}},
            {"from": [6, 9, -10], "to": [10, 13, -10], "shade": False,
             "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#flame"},
                       "south": {"uv": [16, 0, 0, 16], "texture": "#flame"}}},
            # gas cylinders lying along the lance, red caps with valves at the back
            element([2, 9.5, 5], [5, 12.5, 14], "tank", {"up": "tank_top", "down": "tank_top",
                                                          "north": "cap", "south": "cap"}, stretch=True),
            element([11, 9.5, 5], [14, 12.5, 14], "tank", {"up": "tank_top", "down": "tank_top",
                                                            "north": "cap", "south": "cap"}, stretch=True),
            # hose arching from the cylinders over the receiver
            element([3, 12.5, 8.5], [13, 13.5, 9.5], "hose", stretch=True),
            element([7.5, 13, 9.5], [8.5, 13.5, 12], "hose", stretch=True),
        ],
    },
    "tesla": {
        "textures": {"body": f"{MOD}:block/steel_plate", "coil": f"{MOD}:block/copper_coil",
                     "orb": f"{MOD}:block/tesla_orb", "copper": "minecraft:block/copper_block"},
        "elements": [
            element([4, 8, 4], [12, 10, 12], "body", seed=1),
            element([6, 10, 6], [10, 15, 10], "coil", seed=2),
            element([5, 15, 5], [11, 19, 11], "orb", seed=3),
            element([7, 11, 0], [9, 13, 6], "copper", seed=4),
            element([6.5, 10.5, -1], [9.5, 13.5, 0], "orb", seed=5),
        ],
    },
    "frost": {
        "textures": {"body": f"{MOD}:block/frost_body", "crystal": f"{MOD}:block/frost_crystal"},
        "elements": [
            element([5, 8, 5], [11, 13, 12], "body", seed=1),
            element([6.5, 9.5, -4], [9.5, 12.5, 5], "crystal", seed=2),
            element([3, 10, 6], [13, 11, 10], "body", seed=3),
            element([7, 13, 7], [9, 16, 9], "crystal", seed=4),
        ],
    },
    "support": {
        # a marble and gold shrine: four pillars, a rose healing crystal inside, a red cross floating on top
        "textures": {"gold": f"{MOD}:block/gold_trim", "marble": f"{MOD}:block/support_marble",
                     "crystal": f"{MOD}:block/support_crystal", "cross": f"{MOD}:block/support_cross"},
        "elements": [
            element([4, 8, 4], [12, 9.5, 12], "gold", seed=1),
            element([4, 9.5, 4], [5.5, 14, 5.5], "marble", seed=2),
            element([10.5, 9.5, 4], [12, 14, 5.5], "marble", seed=3),
            element([4, 9.5, 10.5], [5.5, 14, 12], "marble", seed=4),
            element([10.5, 9.5, 10.5], [12, 14, 12], "marble", seed=5),
            element([4, 14, 4], [12, 15, 5.5], "gold", seed=6),
            element([4, 14, 10.5], [12, 15, 12], "gold", seed=7),
            element([4, 14, 5.5], [5.5, 15, 10.5], "gold", seed=8),
            element([10.5, 14, 5.5], [12, 15, 10.5], "gold", seed=9),
            element([6.5, 9.5, 6.5], [9.5, 13, 9.5], "crystal", seed=10,
                    rotation={"angle": 45, "axis": "y", "origin": [8, 12, 8]}),
            element([7.25, 13, 7.25], [8.75, 14.5, 8.75], "crystal", seed=11,
                    rotation={"angle": 45, "axis": "y", "origin": [8, 12, 8]}),
            element([7.25, 16, 7.25], [8.75, 20.5, 8.75], "cross", seed=12),
            element([5.75, 17.75, 7.25], [10.25, 19.25, 8.75], "cross", seed=13),
            element([7.25, 17.75, 5.75], [8.75, 19.25, 10.25], "cross", seed=14),
        ],
    },
    "sculk": {
        "textures": {"shell": f"{MOD}:block/sculk_shell", "core": f"{MOD}:block/sculk_core",
                     "bone": "minecraft:block/bone_block_side"},
        "elements": [
            element([3, 8, 5], [13, 15, 13], "shell", seed=1),
            element([3.5, 8.5, 3], [12.5, 14.5, 5], "shell", {"north": "core"}, seed=2),
            element([6, 10, 1], [10, 13, 3], "core", seed=3),
            element([3, 15, 8], [5, 19, 10], "bone", seed=4),
            element([11, 15, 8], [13, 19, 10], "bone", seed=5),
            element([5, 9, 13], [11, 14, 15], "shell", seed=6),
        ],
    },
}

TYPE_BASE = {"crossbow": "wood", "gatling": "brass", "mortar": "brass", "flak": "brass",
             "tesla": "steel", "flamethrower": "inferno", "frost": "arcane", "support": "holy", "sculk": "sculk",
             "aquatic": "ocean"}

BASE_METAL = {"wood": "minecraft:block/iron_block", "brass": f"{MOD}:block/gun_metal",
              "steel": f"{MOD}:block/gun_metal", "arcane": f"{MOD}:block/gun_metal",
              "holy": f"{MOD}:block/gold_trim", "ocean": f"{MOD}:block/gun_metal",
              "inferno": f"{MOD}:block/flame_body",
              "sculk": f"{MOD}:block/sculk_shell"}

ITEM_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625, 0.625, 0.625]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
}


def base_textures(type_id):
    tier = TYPE_BASE[type_id]
    return {
        "side": f"{MOD}:block/base_side_{tier}",
        "top": f"{MOD}:block/base_top_{tier}",
        "trim": f"{MOD}:block/base_top_{tier}",
        "metal": BASE_METAL[tier],
        "particle": f"{MOD}:block/base_side_{tier}",
    }


def make_pilot_flame():
    save(tex_pilot_flame_frames(), "textures", "block", "pilot_flame.png")
    path = os.path.join(ASSETS, "textures", "block", "pilot_flame.png.mcmeta")
    with open(path, "w", encoding="utf-8") as f:
        json.dump({"animation": {"frametime": 2, "interpolate": False}}, f, indent=2)
        f.write("\n")


def make_models():
    for type_id, head in HEADS.items():
        name = f"{type_id}_turret"
        btex = base_textures(type_id)
        write_json({"textures": btex, "elements": base_elements()}, "models", "block", name + ".json")
        htex = dict(head["textures"])
        htex["particle"] = btex["particle"]
        write_json({"textures": htex, "elements": head["elements"]}, "models", "block", name + "_head.json")

        # item: base + head, the head's texture keys prefixed to avoid clashes
        item_tex = dict(btex)
        head_elements = []
        for el in head["elements"]:
            el2 = json.loads(json.dumps(el))
            for f in el2["faces"].values():
                f["texture"] = "#h_" + f["texture"][1:]
            head_elements.append(el2)
        for k, v in head["textures"].items():
            item_tex["h_" + k] = v
        write_json({"parent": "block/block", "render_type": "minecraft:cutout", "display": ITEM_DISPLAY,
                    "textures": item_tex,
                    "elements": base_elements() + head_elements}, "models", "item", name + ".json")

        # the turret sticks to the clicked face: same rotations as a vanilla lightning rod
        rot = {"up": (0, 0), "down": (180, 0), "north": (90, 0), "south": (90, 180), "east": (90, 90), "west": (90, 270)}
        variants = {}
        for facing, (x, y) in rot.items():
            v = {"model": f"{MOD}:block/{name}"}
            if x:
                v["x"] = x
            if y:
                v["y"] = y
            variants[f"facing={facing}"] = v
        write_json({"variants": variants}, "blockstates", name + ".json")

    for item in ITEMS:
        write_json({"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{item}"}},
                   "models", "item", item + ".json")


# =========================================================================== engineer workbench

def px(img, x0, y0, x1, y1, color):
    """Fills the pixel rectangle [x0, x1] x [y0, y1] (inclusive)."""
    img[y0:y1 + 1, x0:x1 + 1] = hexa(color)


def wb_base(seed):
    img = fill("7b848f")
    noise(img, 2.5, seed)
    return img


def wb_frame(img):
    """Shared frame of the side faces: brass top band, dark corner posts, dark foot."""
    px(img, 0, 0, 15, 0, "e8c063")
    px(img, 0, 1, 15, 1, "b5893a")
    px(img, 0, 2, 15, 2, "6e5422")
    px(img, 0, 3, 1, 15, "3a3f46")
    px(img, 14, 3, 15, 15, "3a3f46")
    px(img, 1, 3, 1, 15, "4b525c")
    px(img, 14, 3, 14, 15, "2e3238")
    px(img, 0, 15, 15, 15, "2a2d32")
    return img


def tex_wb_top():
    img = wb_base(31)
    px(img, 0, 0, 15, 0, "e8c063")
    px(img, 0, 15, 15, 15, "8a6a2c")
    px(img, 0, 0, 0, 15, "e8c063")
    px(img, 15, 0, 15, 15, "8a6a2c")
    # blueprint sheet with a grid and a turret sketch
    px(img, 2, 2, 10, 10, "2f5f9e")
    px(img, 2, 10, 10, 10, "21467a")
    px(img, 10, 2, 10, 10, "21467a")
    for i in (4, 6, 8):
        px(img, 3, i, 9, i, "4b7cc0")
        px(img, i, 3, i, 9, "4b7cc0")
    px(img, 4, 7, 8, 8, "dbe9ff")      # turret base
    px(img, 5, 5, 7, 6, "dbe9ff")      # head
    px(img, 6, 3, 6, 4, "dbe9ff")      # barrel
    px(img, 2, 2, 2, 2, "d83a3a")
    px(img, 10, 2, 10, 2, "d83a3a")
    # wrench lying on the bench
    px(img, 12, 6, 12, 12, "c9ced6")
    px(img, 13, 6, 13, 12, "8a9099")
    px(img, 11, 5, 14, 5, "c9ced6")
    px(img, 12, 4, 12, 4, "c9ced6")
    px(img, 14, 4, 14, 4, "c9ced6")
    # bolts
    for x, y in ((2, 13), (6, 13), (10, 13)):
        px(img, x, y, x, y, "3a3f46")
        px(img, x + 1, y, x + 1, y, "a9b1bb")
    return img


def tex_wb_front():
    img = wb_frame(wb_base(32))
    for top in (4, 10):
        px(img, 2, top, 13, top + 4, "8a939e")        # drawer face
        px(img, 2, top, 13, top, "aab2bc")             # highlight
        px(img, 2, top + 4, 13, top + 4, "5d646d")     # shadow
        px(img, 2, top, 2, top + 4, "5d646d")
        px(img, 13, top, 13, top + 4, "5d646d")
        px(img, 6, top + 2, 9, top + 2, "e2e6ea")      # handle
        px(img, 6, top + 3, 9, top + 3, "4b525c")
    px(img, 2, 9, 13, 9, "3a3f46")
    px(img, 2, 15, 13, 15, "2a2d32")
    px(img, 7, 3, 8, 3, "d83a3a")                      # little warning plate
    return img


def tex_wb_side():
    img = wb_frame(wb_base(33))
    px(img, 2, 3, 13, 14, "6a727c")                   # recessed panel
    px(img, 2, 3, 13, 3, "4b525c")
    px(img, 2, 3, 2, 14, "4b525c")
    # tool rack bar
    px(img, 3, 5, 12, 5, "3a3f46")
    # hammer
    px(img, 4, 6, 6, 7, "a9b1bb")
    px(img, 5, 8, 5, 12, "7a5534")
    # screwdriver
    px(img, 8, 6, 8, 9, "c9ced6")
    px(img, 8, 10, 8, 12, "d83a3a")
    # wrench
    px(img, 11, 6, 11, 12, "c9ced6")
    px(img, 10, 6, 10, 6, "c9ced6")
    px(img, 12, 6, 12, 6, "c9ced6")
    return img


def tex_wb_back():
    img = wb_frame(wb_base(34))
    px(img, 2, 3, 13, 14, "727a85")
    for x, y in ((3, 4), (12, 4), (3, 13), (12, 13)):
        px(img, x, y, x, y, "c9d1db")
        px(img, x + 1, y + 1, x + 1, y + 1, "4b525c")
    px(img, 4, 8, 11, 9, "e8b923")                    # hazard strip
    for x in range(4, 12, 2):
        px(img, x, 8, x, 8, "1d1d1f")
        px(img, x + 1, 9, x + 1, 9, "1d1d1f")
    return img


def tex_wb_bottom():
    img = fill("3a3f46")
    noise(img, 2, 35)
    return img


def tex_wb_metal():
    """Smooth dark metal for the small parts on top: any UV of it looks clean."""
    img = fill("5a6068")
    noise(img, 2, 36)
    return img


def tex_wb_brass():
    img = fill("c4963f")
    noise(img, 2, 37)
    img[0, :, :3] = hexa("e8c063")[:3]
    img[15, :, :3] = hexa("8a6a2c")[:3]
    return img


WORKBENCH_TEXTURES = {
    "workbench_top": tex_wb_top, "workbench_front": tex_wb_front, "workbench_side": tex_wb_side,
    "workbench_back": tex_wb_back, "workbench_bottom": tex_wb_bottom, "workbench_metal": tex_wb_metal,
    "workbench_brass": tex_wb_brass,
}


def full_faces(tex_by_face):
    return {d: {"uv": [0, 0, 16, 16], "texture": "#" + t,
                **({"cullface": d} if d != "up" else {})} for d, t in tex_by_face.items()}


def make_workbench():
    for name, fn in WORKBENCH_TEXTURES.items():
        save(fn(), "textures", "block", name + ".png")
    tex = {"top": f"{MOD}:block/workbench_top", "front": f"{MOD}:block/workbench_front",
           "side": f"{MOD}:block/workbench_side", "back": f"{MOD}:block/workbench_back",
           "bottom": f"{MOD}:block/workbench_bottom", "metal": f"{MOD}:block/workbench_metal",
           "brass": f"{MOD}:block/workbench_brass", "particle": f"{MOD}:block/workbench_side"}
    body = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": full_faces(
        {"north": "front", "south": "back", "east": "side", "west": "side", "up": "top", "down": "bottom"})}
    elements = [
        body,
        # bench vise (back right)
        element([10, 16, 1.5], [14.5, 18, 5.5], "brass", seed=1),
        element([11, 18, 2.5], [13.5, 19.5, 4.5], "metal", seed=2),
        element([9, 18.5, 3], [11, 19, 4], "metal", seed=3),
        # a turret head being assembled (left)
        element([2, 16, 10], [7, 18.5, 14.5], "metal", seed=4),
        element([3.5, 16.75, 5.5], [5.5, 18, 10], "metal", seed=5),
        element([3.25, 16.5, 5], [5.75, 18.25, 5.5], "brass", seed=6),
        # a gear lying flat
        element([9.5, 16, 10], [13.5, 16.5, 14], "brass", seed=7),
    ]
    write_json({"parent": "block/block", "textures": tex, "elements": elements}, "models", "block",
               "engineer_workbench.json")
    write_json({"parent": f"{MOD}:block/engineer_workbench"}, "models", "item", "engineer_workbench.json")
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    write_json({"variants": {f"facing={d}": {"model": f"{MOD}:block/engineer_workbench", "y": r} for d, r in rot.items()}},
               "blockstates", "engineer_workbench.json")


# =========================================================================== villager profession overlay

def make_villager():
    """Sentinel Armorer outfit painted on the vanilla 64x64 villager layout (also used for the zombie villager)."""
    img = np.zeros((64, 64, 4))

    def rect(x0, y0, x1, y1, color, n=4, seed=0):
        block = fill(color, 1)[0, 0]
        img[y0:y1, x0:x1] = block
        if n:
            r = np.random.default_rng(seed + x0 * 7 + y0)
            img[y0:y1, x0:x1, :3] += r.normal(0, n, (y1 - y0, x1 - x0))[..., None]

    leather, dark_leather, brass, glass, glove = "6b4a2b", "4a3220", "c99a42", "2a3d4a", "3b2b1e"
    # ---- welding goggles pushed up on the forehead (hat layer, uv 32,0, box 8x10x8)
    for x0, x1 in ((32, 40), (40, 48), (48, 56), (56, 64)):   # right, front, left, back faces
        rect(x0, 10, x1, 11, dark_leather, seed=1)
    rect(40, 9, 48, 12, brass, 3, 2)
    rect(41, 9, 43, 11, glass, 2, 3)
    rect(45, 9, 47, 11, glass, 2, 4)
    img[9, 41] = hexa("8fd3ff")
    img[9, 45] = hexa("8fd3ff")
    # ---- leather apron on the body (uv 16,20, 8x12x6) and on the robe (uv 0,38, 8x18x6)
    rect(23, 26, 29, 38, leather, seed=5)
    rect(23, 26, 24, 28, dark_leather, seed=6)
    rect(28, 26, 29, 28, dark_leather, seed=7)
    rect(7, 44, 13, 61, leather, seed=8)
    rect(7, 44, 8, 46, dark_leather, seed=9)
    rect(12, 44, 13, 46, dark_leather, seed=10)
    rect(8, 53, 12, 56, dark_leather, seed=11)      # pocket
    img[54, 9:11] = hexa("b9c0c8")                   # tool in the pocket
    img[53, 10] = hexa("b9c0c8")
    # ---- tool belt all around the robe, brass buckle in front
    for x0, x1 in ((0, 6), (6, 14), (14, 20), (20, 28)):
        rect(x0, 50, x1, 52, dark_leather, seed=12)
    rect(9, 50, 11, 52, brass, 2, 13)
    rect(15, 50, 17, 53, "8a9099", 3, 14)             # hammer head on the side
    # ---- thick gloves on the crossed arms (uv 44,22 and 40,38)
    rect(44, 30, 60, 34, glove, seed=15)
    rect(40, 42, 56, 46, glove, seed=16)
    rect(44, 38, 52, 42, glove, seed=17)
    for folder in ("villager", "zombie_villager"):
        save(img, "textures", "entity", folder, "profession", "sentinel_armorer.png")


# =========================================================================== item textures (pixel maps)

def render_map(rows, palette):
    img = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        assert len(row) == 16, (row, len(row))
        for x, ch in enumerate(row):
            if ch != ".":
                img[y, x] = hexa(palette[ch])
    return img


BULLETS = [
    "................",
    "................",
    "....g.....g.....",
    "...gGg...gGg....",
    "...gGg...gGg....",
    "...yYy...yYy....",
    "...yYy...yYy..g.",
    "...yYy...yYy.gGg",
    "...yYy...yYy.gGg",
    "...yYy...yYy.yYy",
    "...ddd...ddd.yYy",
    ".............yYy",
    ".............yYy",
    ".............ddd",
    "................",
    "................",
]
BULLETS_PAL = {"g": "8a8f96", "G": "c9ced6", "y": "b8862e", "Y": "e8c063", "d": "5e4318"}

SHELL = [
    "................",
    "......kk........",
    ".....kGGk.......",
    "....kGggGk......",
    "....kggggk......",
    "....kggggk......",
    "....rRRRRr......",
    "....kggggk......",
    "....kggggk......",
    "....kggggk......",
    "....kggggk......",
    "....rRRRRr......",
    "....yYYYYy......",
    "....yyyyyy......",
    "....dddddd......",
    "................",
]
SHELL_PAL = {"k": "26292e", "G": "8e959f", "g": "56606b", "r": "8f1f1f", "R": "d83a3a",
             "y": "a87a2c", "Y": "e2b55a", "d": "5e4318"}

HARPOON = [
    "............kWW.",
    "...........kWWW.",
    "..........kWWk..",
    ".........sWWk...",
    "........sbk.....",
    ".......sbs......",
    "......sbs.......",
    ".....sbs........",
    "....sbs.........",
    "...sbs..........",
    "..ttb...........",
    ".tTTt...........",
    ".tTt............",
    "..t.............",
    "................",
    "................",
]
HARPOON_PAL = {"k": "3a3f46", "W": "dfe7ee", "s": "4a3424", "b": "8a6440", "t": "1f6f68", "T": "6fd8c8"}

FRAME = [
    "................",
    ".kkkkkkkkkkkkkk.",
    ".kSsssssssssSsk.",
    ".ksk........kSk.",
    ".ksk........ksk.",
    ".ksk..hhhh..ksk.",
    ".ksk..hrrh..ksk.",
    ".ksk..hrrh..ksk.",
    ".ksk..hhhh..ksk.",
    ".ksk........ksk.",
    ".ksk........ksk.",
    ".kSk........kSk.",
    ".kSsssssssssSsk.",
    ".kkkkkkkkkkkkkk.",
    "................",
    "................",
]
FRAME_PAL = {"k": "2b2e33", "S": "c9d1db", "s": "7d8794", "h": "45494f", "r": "d83a3a"}

MODULE = [
    "................",
    "..kkkkkkkkkkkk..",
    ".kbbbbbbbbbbbbk.",
    ".kbaaaaaaaaaabk.",
    ".kba........abk.",
    ".kba........abk.",
    ".kba........abk.",
    ".kba........abk.",
    ".kba........abk.",
    ".kba........abk.",
    ".kba........abk.",
    ".kbaaaaaaaaaabk.",
    ".kbbbbbbbbbbbbk.",
    "..kGkGkGkGkGkk..",
    "..k.k.k.k.k.k...",
    "................",
]
MODULE_PAL = {"k": "1f2328", "b": "2f6a3a", "a": "3f8a4c", "G": "e8c063"}

ICONS = {
    # 8x8 symbols placed in the module window (x 4..11, y 4..10)
    "blank_module": ([], {}),
    "range_module": ([
        "...ee...",
        "..eWWe..",
        ".eW..We.",
        "eW.cc.We",
        "eW.cc.We",
        ".eW..We.",
        "..eWWe..",
    ], {"e": "1e8fd6", "W": "bfe9ff", "c": "ffffff"}),
    "speed_module": ([
        "....yY..",
        "...yY...",
        "..yYYYY.",
        ".YYYYy..",
        "...Yy...",
        "..Yy....",
        ".Yy.....",
    ], {"y": "e8a21f", "Y": "ffe36b"}),
    "damage_module": ([
        "...rr...",
        "..rRRr..",
        ".rRRRRr.",
        "rRRWWRRr",
        ".rRRRRr.",
        "..rRRr..",
        "...rr...",
    ], {"r": "8f1f1f", "R": "e04040", "W": "ffb0b0"}),
    "efficiency_module": ([
        "....gg..",
        "...gGg..",
        "..gGGg..",
        ".gGGg...",
        ".gGg....",
        "..g.....",
        ".g......",
    ], {"g": "1f7a3a", "G": "6be08a"}),
}

ITEMS = ["bullets", "mortar_shell", "harpoon", "turret_frame", "blank_module", "range_module", "speed_module",
         "damage_module", "efficiency_module"]


def make_item_textures():
    save(render_map(BULLETS, BULLETS_PAL), "textures", "item", "bullets.png")
    save(render_map(SHELL, SHELL_PAL), "textures", "item", "mortar_shell.png")
    save(render_map(HARPOON, HARPOON_PAL), "textures", "item", "harpoon.png")
    save(render_map(FRAME, FRAME_PAL), "textures", "item", "turret_frame.png")
    for name, (icon, pal) in ICONS.items():
        img = render_map(MODULE, MODULE_PAL)
        img[4:11, 3:13, :3] = hexa("12161a")[:3]
        for y, row in enumerate(icon):
            for x, ch in enumerate(row):
                if ch != ".":
                    img[4 + y, 4 + x] = hexa(pal[ch])
        save(img, "textures", "item", name + ".png")


# =========================================================================== GUI

def make_gui():
    W, H = 176, 224
    img = np.zeros((256, 256, 4))
    panel = np.zeros((H, W, 4))
    panel[:, :] = hexa("c6c6c6")
    # vanilla-like bevel
    panel[0:2, :, :3] = 255
    panel[:, 0:2, :3] = 255
    panel[H - 2:, :, :3] = hexa("555555")[:3]
    panel[:, W - 2:, :3] = hexa("555555")[:3]
    panel[0, :, 3] = 0
    panel[:, 0, 3] = 0
    panel[H - 1, :, 3] = 0
    panel[:, W - 1, 3] = 0
    panel[0, :, :3] = 0
    panel[:, 0, :3] = 0
    panel[0, 0, 3] = panel[0, W - 1, 3] = panel[H - 1, 0, 3] = panel[H - 1, W - 1, 3] = 0
    panel[0, 1:W - 1] = hexa("000000")
    panel[1:H - 1, 0] = hexa("000000")
    panel[H - 1, 1:W - 1] = hexa("000000")
    panel[1:H - 1, W - 1] = hexa("000000")

    def slot(x, y):
        panel[y:y + 18, x:x + 18, :3] = hexa("8b8b8b")[:3]
        panel[y:y + 17, x, :3] = hexa("373737")[:3]
        panel[y, x:x + 17, :3] = hexa("373737")[:3]
        panel[y + 1:y + 18, x + 17, :3] = 255
        panel[y + 17, x + 1:x + 18, :3] = 255

    def inset(x, y, w, h):
        panel[y:y + h, x:x + w, :3] = hexa("b4b4b4")[:3]
        panel[y:y + h, x, :3] = hexa("8b8b8b")[:3]
        panel[y, x:x + w, :3] = hexa("8b8b8b")[:3]
        panel[y:y + h, x + w - 1, :3] = hexa("f0f0f0")[:3]
        panel[y + h - 1, x:x + w, :3] = hexa("f0f0f0")[:3]

    for i in range(4):
        slot(8 + i * 18, 18)     # ammo
        slot(8 + i * 18, 40)     # modules
    for i in range(2):
        slot(8 + i * 18, 62)     # fuel
    # little "+" marks under the module row (upgrade hint)
    for i in range(4):
        cx = 8 + i * 18 + 8
        panel[59, cx - 1:cx + 2, :3] = hexa("6f6f6f")[:3]
        panel[58:61, cx, :3] = hexa("6f6f6f")[:3]
    inset(5, 92, 166, 46)        # info area
    for row in range(3):
        for col in range(9):
            slot(7 + col * 18, 141 + row * 18)
    for col in range(9):
        slot(7 + col * 18, 199)
    img[0:H, 0:W] = panel
    save(img, "textures", "gui", "turret.png")


# =========================================================================== main

def main():
    for name, fn in BLOCK_TEXTURES.items():
        save(fn(), "textures", "block", name + ".png")
    for i, (tier, (main_c, accent, top)) in enumerate(BASES.items()):
        save(tex_base_side(main_c, accent, 40 + i), "textures", "block", f"base_side_{tier}.png")
        save(tex_base_top(top, accent, 60 + i), "textures", "block", f"base_top_{tier}.png")
    make_item_textures()
    make_models()
    make_gui()
    make_workbench()
    make_pilot_flame()
    make_villager()
    print("assets written to", ASSETS)


if __name__ == "__main__":
    main()
