"""The Behemoth armour in 3D (v2.4): plates of violet Behemoth alloy trimmed with gold, inlaid with dark moon-stone
whose seams glow, and crowned with the same glowing crystals as the Behemoth's creatures.

Two humanoid armour models (vanilla part names and pivots, so they follow every pose):
  OUTER  helmet (head), chestplate (body + arms), boots (legs)
  INNER  leggings (body = belt, legs)
"""
import numpy as np

from materials import MATERIALS, finish, face_light, smooth_noise, rgb, VEIN, VEIN_HOT, CRYSTAL_HOT
from modelkit import Cube, Part
from ravager import mirror, spike

ALLOY_DARK, ALLOY, ALLOY_LIGHT = rgb("1c1028"), rgb("3c2458"), rgb("6d4b93")
GOLD_DARK, GOLD, GOLD_LIGHT = rgb("7a5418"), rgb("c8962e"), rgb("ffe08a")
STONE_DARK, STONE = rgb("15111b"), rgb("2c2536")
CORE = rgb("ff9cf0")


def alloy(face, w, h, cube, rng, trim=True, seams=True):
    """Violet Behemoth alloy: brushed, lit top edge, gold trim, and a glowing violet seam across big faces."""
    n = 0.6 * smooth_noise(rng, h, w, 2.5) + 0.4 * smooth_noise(rng, h, w, 1.0)
    t = np.clip(0.25 + 0.55 * n, 0, 1)
    col = ALLOY_DARK * (1 - t[..., None]) + ALLOY_LIGHT * t[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if face != "bottom" and h >= 3 and w >= 3:
        col[0, :] = col[0, :] * 0.5 + ALLOY_LIGHT * 0.6
        col[-1, :] *= 0.6
    if trim and face in ("front", "back", "left", "right") and h >= 5:
        col[h - 1, :] = GOLD_DARK
        col[h - 2, :] = GOLD
    if seams and face in ("front", "back", "left", "right") and w >= 4 and h >= 6 and rng.random() < 0.7:
        y = int(rng.integers(1, h - 3))
        for x in range(w):
            y = int(np.clip(y + rng.choice([-1, 0, 0, 1]), 1, h - 3))
            col[y, x] = VEIN * 0.9
            glow[y, x] = 0.85
    return finish(col, glow, VEIN)


def alloy_plain(face, w, h, cube, rng):
    return alloy(face, w, h, cube, rng, trim=False, seams=False)


def alloy_trim(face, w, h, cube, rng):
    return alloy(face, w, h, cube, rng, trim=True, seams=False)


def gold(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.3)
    col = GOLD_DARK * (1 - n[..., None]) + GOLD_LIGHT * n[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col)


def moonstone(face, w, h, cube, rng):
    """Dark moon-stone, cracked with glowing violet veins (like the Behemoth's creatures)."""
    n = smooth_noise(rng, h, w, 1.8)
    col = STONE_DARK * (1 - n[..., None]) + STONE * n[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if face != "bottom":
        for _ in range(max(1, (w * h) // 18)):
            x, y = rng.integers(0, w), rng.integers(0, h)
            for _ in range(int(rng.integers(2, 5))):
                if 0 <= x < w and 0 <= y < h:
                    col[y, x] = VEIN * 0.85
                    glow[y, x] = 0.8
                if rng.random() < 0.5:
                    x += rng.choice([-1, 1])
                else:
                    y += rng.choice([-1, 1])
    return finish(col, glow, VEIN)


def core(face, w, h, cube, rng):
    """The moon core set in the armour: bright, almost white at the heart."""
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.hypot(xx - (w - 1) / 2, yy - (h - 1) / 2) / max(1.0, max(w, h) / 2)
    t = np.clip(1.0 - d, 0, 1)[..., None]
    col = VEIN * (1 - t) + CRYSTAL_HOT * t
    return finish(col, np.full((h, w), 1.0), col * 0.7 + CORE * 0.3)


# ------------------------------------------------------------------ decals

def helm_face(face_name, col, glow, w, h):
    """A dark visor band with two glowing eye slits, a gold brow and nose guard."""
    if face_name != "front":
        if face_name in ("left", "right", "back"):
            col[1, :, :3] = GOLD
        return
    col[1, :, :3] = GOLD
    col[2, :, :3] = GOLD_DARK
    col[3:5, :, :3] = rgb("08050c")
    for x0 in (1, w - 3):
        col[3, x0:x0 + 2, :3] = VEIN_HOT
        glow[3, x0:x0 + 2] = [*VEIN_HOT, 1.0]
        col[4, x0:x0 + 2, :3] = rgb("2a0f3a")
        glow[4, x0:x0 + 2] = [*VEIN, 0.25]
    col[2:7, w // 2 - 1:w // 2 + 1, :3] = GOLD
    col[6, 1:w - 1, :3] = col[6, 1:w - 1, :3] * 0.7


def chest_face(face_name, col, glow, w, h):
    """Gold collar and a gold V converging on the moon core; violet light running down from it."""
    if face_name == "front":
        col[0, :, :3] = GOLD_LIGHT
        for i in range(w // 2):
            y = 1 + i
            if y < h:
                col[y, i, :3] = GOLD
                col[y, w - 1 - i, :3] = GOLD
        for y in range(6, h - 3):
            col[y, w // 2, :3] = VEIN * 0.9
            glow[y, w // 2] = [*VEIN, 0.6]
        col[h - 2, :, :3] = GOLD
        col[h - 1, :, :3] = GOLD_DARK
    elif face_name == "back":
        col[0, :, :3] = GOLD_LIGHT
        col[h - 2, :, :3] = GOLD
        for y in range(2, h - 3, 3):
            col[y, w // 2, :3] = VEIN
            glow[y, w // 2] = [*VEIN, 0.8]
    elif face_name in ("left", "right"):
        col[0, :, :3] = GOLD
        col[h - 2, :, :3] = GOLD


def rune_band(face_name, col, glow, w, h):
    """A gold band with a glowing rune on the bracers."""
    if face_name in ("front", "back", "left", "right"):
        col[0, :, :3] = GOLD_LIGHT
        col[h - 1, :, :3] = GOLD_DARK
        if h >= 4 and w >= 3 and face_name in ("front", "right", "left"):
            for (y, x) in ((1, w // 2), (2, w // 2)):
                col[y, x, :3] = VEIN_HOT
                glow[y, x] = [*VEIN, 0.9]


def boot_top(face_name, col, glow, w, h):
    if face_name in ("front", "back", "left", "right"):
        col[0, :, :3] = GOLD_LIGHT
        col[1, :, :3] = GOLD


def belt(face_name, col, glow, w, h):
    if face_name in ("front", "back", "left", "right"):
        col[0, :, :3] = GOLD_LIGHT
        col[1, :, :3] = GOLD_DARK


MATERIALS.update({
    "a_alloy": alloy, "a_alloy_plain": alloy_plain, "a_alloy_trim": alloy_trim, "a_gold": gold,
    "a_stone": moonstone, "a_core": core,
})


# ------------------------------------------------------------------ models

def build_outer():
    right_horn = Part("right_horn", (-4.5, -7, 0), (-25, 0, -40), cubes=[Cube((-1, -4, -1), (2, 4, 2), "a_stone")],
                      children=[spike("right_horn_tip", (0, -4, 0), (-20, 0, 25), 1, 4, "crystal")])
    head = Part("head", (0, 0, 0), cubes=[
        Cube((-4, -8, -4), (8, 8, 8), "a_alloy_plain", inflate=1.0, decal=helm_face),
        Cube((-5.5, -6, -4.5), (1, 5, 6), "a_alloy_trim"),
        Cube((4.5, -6, -4.5), (1, 5, 6), "a_alloy_trim"),
        Cube((-1, -10.5, -4.5), (2, 2, 9), "a_gold"),
    ], children=[
        right_horn, mirror(right_horn),
        spike("helm_crystal", (0, -10, 0.5), (-15, 0, 0), 2, 5, "crystal"),
        spike("helm_crystal_back", (0, -9.5, 3.5), (-45, 0, 0), 1, 3, "crystal"),
    ])
    hat = Part("hat", (0, 0, 0))
    body = Part("body", (0, 0, 0), cubes=[
        Cube((-4, 0, -2), (8, 12, 4), "a_alloy_plain", inflate=1.01, decal=chest_face),
        Cube((-1.5, 2.5, -3.7), (3, 3, 1), "a_core"),
        Cube((-3.5, 6, -3.4), (2, 4, 1), "a_stone"),
        Cube((1.5, 6, -3.4), (2, 4, 1), "a_stone"),
    ], children=[
        spike("back_crystal_a", (-2, 3, 3.2), (-60, 0, -15), 2, 5, "crystal"),
        spike("back_crystal_b", (1.5, 2, 3.2), (-55, 0, 20), 2, 6, "crystal"),
        spike("back_crystal_c", (0, 6.5, 3.2), (-50, 0, 0), 1, 4, "crystal"),
    ])
    right_arm = Part("right_arm", (-5, 2, 0), cubes=[
        Cube((-3, -2, -2), (4, 12, 4), "a_alloy", inflate=1.0),
        Cube((-5, -4.2, -3.5), (6, 3, 7), "a_alloy_trim"),
        Cube((-5, -1.5, -3), (3, 3, 6), "a_stone", inflate=0.3),
        Cube((-3, 7, -2), (4, 3, 4), "a_alloy_plain", inflate=1.25, decal=rune_band),
    ], children=[
        spike("right_pauldron_crystal", (-3, -4, 0.5), (0, 0, -30), 2, 4, "crystal"),
        spike("right_pauldron_crystal_b", (-1, -4, -1.5), (15, 0, -10), 1, 3, "crystal"),
    ])
    right_leg = Part("right_leg", (-1.9, 12, 0), cubes=[
        Cube((-2, 6, -2), (4, 6, 4), "a_alloy_plain", inflate=1.0, decal=boot_top),
        Cube((-2.5, 9.8, -4.4), (5, 3, 2), "a_alloy_plain"),
        Cube((-2.2, 11.8, -5.5), (1, 1, 1), "claw"),
        Cube((-0.5, 11.8, -5.7), (1, 1, 1), "claw"),
        Cube((1.2, 11.8, -5.5), (1, 1, 1), "claw"),
    ], children=[spike("right_boot_crystal", (-3.1, 8, 0.5), (-15, 0, -55), 1, 3, "crystal")])
    root = Part("root", (0, 0, 0), children=[head, hat, body, right_arm, mirror(right_arm), right_leg, mirror(right_leg)])
    return root


def build_inner():
    body = Part("body", (0, 0, 0), cubes=[
        Cube((-4, 7, -2), (8, 5, 4), "a_stone", inflate=0.5, decal=belt),
        Cube((-1.5, 7.5, -2.9), (3, 3, 1), "a_core"),
    ])
    right_leg = Part("right_leg", (-1.9, 12, 0), cubes=[
        Cube((-2, 0, -2), (4, 12, 4), "a_alloy", inflate=0.5),
        Cube((-2.5, 3.5, -3.4), (5, 3, 1), "a_alloy_trim", inflate=0.1),
        Cube((-3.4, 0.5, -2), (1, 5, 4), "a_alloy_trim"),
    ], children=[spike("right_knee_crystal", (0, 4.5, -3.3), (75, 0, 0), 1, 3, "crystal")])
    root = Part("root", (0, 0, 0), children=[
        Part("head", (0, 0, 0)), Part("hat", (0, 0, 0)), body,
        Part("right_arm", (-5, 2, 0)), Part("left_arm", (5, 2, 0)),
        right_leg, mirror(right_leg)])
    return root
