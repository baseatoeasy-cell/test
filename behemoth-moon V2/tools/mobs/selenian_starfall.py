"""The Selenian starfall: the great turquoise meteorite that carries the Emissary down from Behemoon. A rough boulder of
dark meteoric rock veined with turquoise light, bristling with glowing selenite crystals (drawn larger by its renderer,
with a turquoise trail)."""
import numpy as np

from modelkit import Cube, Part
from materials import MATERIALS, finish, face_light, smooth_noise, rgb
from ravager import spike

NAME = "selenian_starfall"
CLASS = "SelenianStarfall"
TEX_W = 128

ROCK_DARK, ROCK = rgb("10161e"), rgb("2a3644")
VEIN, VEIN_HOT = rgb("2fd8c8"), rgb("d8fff8")


def rock(face, w, h, cube, rng):
    n = 0.6 * smooth_noise(rng, h, w, 2.0) + 0.4 * smooth_noise(rng, h, w, 0.8)
    col = ROCK_DARK * (1 - n[..., None]) + ROCK * n[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    for _ in range(max(2, (w * h) // 14)):
        x, y = rng.integers(0, w), rng.integers(0, h)
        for _ in range(int(rng.integers(3, 7))):
            if 0 <= x < w and 0 <= y < h:
                col[y, x] = VEIN
                glow[y, x] = 0.9
            if rng.random() < 0.5:
                x += rng.choice([-1, 1])
            else:
                y += rng.choice([-1, 1])
    return finish(col, glow, VEIN)


def crystal(face, w, h, cube, rng):
    t = np.clip(smooth_noise(rng, h, w, 1.0), 0, 1)
    col = rgb("1fa596") * (1 - t[..., None]) + VEIN_HOT * t[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col, np.full((h, w), 1.0), np.clip(col * 1.25, 0, 1))


MATERIALS.update({"sf_rock": rock, "sf_crystal": crystal})


def build():
    body = Part("head", (0, -10, 0), cubes=[
        Cube((-8, -8, -8), (16, 16, 16), "sf_rock"),
        Cube((-9, -5, -6), (18, 10, 12), "sf_rock"),
        Cube((-6, -9, -9), (12, 12, 18), "sf_rock"),
        Cube((-5, -10, -5), (10, 20, 10), "sf_rock"),
    ], children=[
        spike("crystal_a", (-4, -9, -3), (-20, 0, -25), 3, 9, "sf_crystal"),
        spike("crystal_b", (4, -9, 2), (15, 0, 30), 3, 8, "sf_crystal"),
        spike("crystal_c", (0, -10, 5), (40, 0, 5), 2, 7, "sf_crystal"),
        spike("crystal_d", (-8, 2, 3), (10, 0, -80), 2, 6, "sf_crystal"),
        spike("crystal_e", (8, 0, -4), (-10, 0, 85), 3, 7, "sf_crystal"),
        spike("crystal_f", (2, 9, -6), (-120, 0, 10), 2, 6, "sf_crystal"),
        spike("crystal_g", (-3, -2, -9), (-85, 0, 0), 2, 6, "sf_crystal"),
    ])
    return Part("body_root", (0, 24, 0), children=[body])


ANIMS = {}
SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
"""
