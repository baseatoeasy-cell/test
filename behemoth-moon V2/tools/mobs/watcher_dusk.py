"""The Watcher of the Dusk: a colossal tyrant in blackened plate trimmed with dull bronze, charcoal and deep scarlet cloth,
a horned great helm crowned with smouldering spikes and two burning eyes, both hands on a great sword planted
before it whose blade still drips with blood, a black sun behind its head. It rises beyond the horizon on certain
nights. Below the waist its tabard, cape and tassets dissolve into the haze. Drawn in the sky (see
SkyWatcherRenderer), not an entity."""
from modelkit import Cube, Part
from ravager import mirror, spike
from watcher_common import *  # noqa: F401,F403
from watcher_common import extra, rgb, finish, smooth_noise, face_light, MATERIALS
from watcher_common import CRIMSON, CRIMSON_HOT, BLOOD_DARK, BLOOD, BLOOD_WET
import numpy as np

NAME = "watcher_dusk"
CLASS = "SkyWatcherDusk"
TEX_W = 256


def visor(face_name, col, glow, w, h):
    if face_name != "front":
        return
    # a black T-shaped visor and two burning eye slits, nothing else
    dark = rgb("030102")
    col[6:9, 2:w - 2, :3] = dark
    col[8:14, w // 2 - 1:w // 2 + 1, :3] = dark
    col[5, 2:w - 2, :3] = col[5, 2:w - 2, :3] * 0.5
    for x0 in (3, w - 6):
        for dx in range(3):
            c = CRIMSON_HOT if dx == 1 else CRIMSON
            col[7, x0 + dx, :3] = c
            glow[7, x0 + dx] = [*c, 1.0]
        # the glow bleeds faintly into the dark of the visor
        for dx in range(-1, 4):
            if 2 <= x0 + dx < w - 2:
                for y in (6, 8):
                    col[y, x0 + dx, :3] = rgb("2a0306")
                    glow[y, x0 + dx] = [*rgb("5a0610"), 0.6]


def blood_streaks(face_name, col, glow, w, h):
    """Blood running down the blade towards the tip (the sword points down): thin at the top, thicker below."""
    rng = np.random.default_rng(7 if face_name == "front" else 11)
    if face_name in ("front", "back"):
        for x in range(w):
            start = int(rng.integers(4, h - 4)) if x not in (0, w - 1) else int(rng.integers(h // 2, h - 2))
            for y in range(start, h):
                k = (y - start) / max(1, h - start)
                c = BLOOD_DARK * (1 - k) + BLOOD * k
                col[y, x, :3] = c
                glow[y, x] = [*rgb("4a0308"), 0.25]
            if rng.random() < 0.6:
                col[min(h - 1, start + int(rng.integers(1, 4))), x, :3] = BLOOD_WET
        # a few splashes higher up
        for _ in range(3):
            x, y = int(rng.integers(1, w - 1)), int(rng.integers(1, h // 2))
            col[y, x, :3] = BLOOD
    elif face_name in ("left", "right"):
        for y in range(h // 2, h):
            if rng.random() < 0.7:
                col[y, :, :3] = BLOOD_DARK
                glow[y, :] = [*rgb("4a0308"), 0.25]


def blood(face, w, h, cube, rng):
    t = np.clip(smooth_noise(rng, h, w, 1.0), 0, 1)
    col = BLOOD_DARK * (1 - t[..., None]) + BLOOD * t[..., None]
    if face in ("front", "left") and h >= 1 and w >= 1:
        col[0, 0] = BLOOD_WET
    return finish(col, np.full((h, w), 0.3), BLOOD * 0.8)


MATERIALS["w_blood"] = blood


def horn(name, pivot, rot, tip_rot):
    return Part(name, pivot, rot, cubes=[Cube((-2, -10, -2), (4, 10, 4), "w_horn")], children=[
        Part(name + "_tip", (0, -10, 0), tip_rot, cubes=[Cube((-1.5, -9, -1.5), (3, 9, 3), "w_horn")], children=[
            spike(name + "_point", (0, -8, 0), (0, 0, 0), 1, 4, "w_horn_tip")])])


def build():
    pauldron = Part("right_pauldron", (-14, -27, 0), cubes=[
        Cube((-10, -2, -8), (11, 8, 16), "w_plate"),
        Cube((-10.5, -4, -8.5), (11, 3, 17), "w_plate_plain"),
        Cube((-10.2, 5, -7.5), (10, 3, 15), "w_plate"),
    ], children=[
        spike("right_pauldron_spike_a", (-6, -4, -3), (0, 0, -20), 2, 8, "w_black_spike"),
        spike("right_pauldron_spike_b", (-7, -4, 3), (10, 0, -38), 2, 6, "w_black_spike"),
    ])
    arms = Part("arms", (0, -20, -4), (-42, 0, 0), cubes=[
        Cube((-19, -2, -4.5), (7, 15, 9), "w_plate"),
        Cube((12, -2, -4.5), (7, 15, 9), "w_plate"),
        Cube((-12, 7, -4.5), (24, 7, 9), "w_plate_plain"),
        Cube((-19.5, 4, -5), (8, 3, 10), "w_bronze"),
        Cube((11.5, 4, -5), (8, 3, 10), "w_bronze"),
    ])
    sword = Part("sword", (0, -14, -16), cubes=[
        Cube((-3, 0, -0.5), (6, 18, 1), "w_steel", decal=blood_streaks),
        Cube((-2, 18, -0.5), (4, 2, 1), "w_blood"),
        Cube((-1, 20, -0.5), (2, 1, 1), "w_blood"),
        Cube((-0.5, 22.5, -0.5), (1, 1, 1), "w_blood"),
        Cube((-0.5, 25, -0.5), (1, 1, 1), "w_blood"),
        Cube((-8, -2, -1.5), (16, 2, 3), "w_plate_plain"),
        Cube((-1, -9, -1), (2, 7, 2), "w_plate_plain"),
        Cube((-2, -12, -2), (4, 3, 4), "w_ruby"),
    ], children=[
        spike("guard_right", (-8, -1, 0), (0, 0, -60), 2, 4, "w_black_spike"),
        spike("guard_left", (8, -1, 0), (0, 0, 60), 2, 4, "w_black_spike"),
    ])
    head = Part("head", (0, -28, -0.5), cubes=[
        Cube((-8, -17, -8), (16, 17, 16), "w_plate", decal=visor),
        Cube((-8.5, -18, -6), (17, 3, 13), "w_plate_plain"),
        Cube((-5, -3, -9), (10, 4, 2), "w_plate_plain"),
        Cube((-8.4, -12, -8.4), (17, 1, 3), "w_bronze"),
    ], children=[
        horn("horn_right", (-8, -12, 1), (-10, 0, -70), (0, 0, 55)),
        horn("horn_left", (8, -12, 1), (-10, 0, 70), (0, 0, -55)),
        spike("crown_mid", (0, -18, 0), (-8, 0, 0), 2, 10, "w_black_spike"),
        spike("crown_right", (-3.5, -18, 0.5), (-8, 0, -16), 2, 7, "w_black_spike"),
        spike("crown_left", (3.5, -18, 0.5), (-8, 0, 16), 2, 7, "w_black_spike"),
        spike("crown_far_right", (-6.5, -17.5, 1), (-6, 0, -30), 1, 5, "w_black_spike"),
        spike("crown_far_left", (6.5, -17.5, 1), (-6, 0, 30), 1, 5, "w_black_spike"),
    ])
    cape = Part("cape", (0, -27, 7), (6, 0, 0), cubes=[Cube((-14, 0, 0), (28, 46, 1), "w_scarlet")])
    halo = Part("halo", (0, -38, 9), cubes=[Cube((-17, -17, 0), (34, 34, 1), "w_eclipse_ring")])
    # below the waist: plated tassets, a scarlet skirt and tabard, all dissolving into the haze
    skirt = Part("skirt", (0, 0, 0), cubes=[
        Cube((-13, 0, -6.5), (26, 7, 13), "w_plate"),
        Cube((-12, 7, -6), (24, 12, 12), "w_char"),
        Cube((-10, 18, -5), (20, 10, 10), "w_char"),
        Cube((-6, -14, -7.6), (12, 34, 1), "w_char"),
    ])
    body = Part("body", (0, 0, 0), cubes=[
        Cube((-13, -26, -6.5), (26, 26, 13), "w_plate_etched"),
        Cube((-1, -26, -7.3), (2, 11, 1), "w_plate_plain"),
        Cube((-1.5, -22, -7.9), (3, 3, 1), "w_ruby"),
        Cube((-14, -29, -7.5), (28, 4, 15), "w_plate"),
        Cube((-13.5, -3, -7), (27, 3, 14), "w_plate_plain"),
        Cube((-2, -3.5, -8.4), (4, 4, 1), "w_bronze"),
    ], children=[head, cape, halo, arms, sword, skirt, pauldron, mirror(pauldron)])
    return Part("body_root", (0, 24, 0), children=[body])


# eyes in the head's space (model pixels): centre x, y, z (just in front of the visor) and glow size
EYES = [(-3.5, -9.5, -8.2, 2.4), (3.5, -9.5, -8.2, 2.4)]
EXTRA = extra(EYES)

S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 20.0, "loop": True, "bones": {
        "body": {"pos": kf((0, (0, 0, 0)), (5, (0, 0.8, 0)), (10, (0, 0, 0)), (15, (0, 0.8, 0)), (20, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (6, (1.5, -1, -0.5)), (10, (0, 0, 0)), (16, (1.5, 1, 0.5)), (20, (0, 0, 0)))},
        "cape": {"rot": kf((0, (6, 0, 0)), (5, (9, 0, 0)), (10, (5, 0, 0)), (15, (10, 0, 0)), (20, (6, 0, 0)))},
        "halo": {"rot": kf((0, (0, 0, 0)), (20, (0, 0, -360)), interp=L)},
    }},
}
