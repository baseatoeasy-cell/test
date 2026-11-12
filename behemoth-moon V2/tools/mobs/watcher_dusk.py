"""The Watcher of the Dusk: a colossal armoured tyrant of black-red iron and crimson crystal, horned helm,
burning eyes, hands on a great sword planted before it, an eclipsed sun behind its head. It rises beyond the
horizon on certain nights. Drawn in the sky (see SkyWatcherRenderer), not an entity."""
from modelkit import Cube, Part
from ravager import mirror, spike
from watcher_common import *  # noqa: F401,F403
from watcher_common import fade, CRIMSON, CRIMSON_HOT, rgb

NAME = "watcher_dusk"
CLASS = "SkyWatcherDusk"
TEX_W = 256


def visor(face_name, col, glow, w, h):
    if face_name != "front":
        return
    # a black T-shaped visor with two burning eyes and a third, slit eye above
    dark = rgb("030102")
    col[6:9, 2:w - 2, :3] = dark
    col[8:13, w // 2 - 1:w // 2 + 1, :3] = dark
    for x0 in (3, w - 6):
        for dx in range(3):
            c = CRIMSON_HOT if dx == 1 else CRIMSON
            col[7, x0 + dx, :3] = c
            glow[7, x0 + dx] = [*c, 1.0]
    for y in (2, 3, 4):
        col[y, w // 2 - 1:w // 2 + 1, :3] = CRIMSON
        glow[y, w // 2 - 1:w // 2 + 1] = [*CRIMSON_HOT, 1.0]


def horn(name, pivot, rot, tip_rot):
    return Part(name, pivot, rot, cubes=[Cube((-2, -10, -2), (4, 10, 4), "w_iron_plain")], children=[
        Part(name + "_tip", (0, -10, 0), tip_rot, cubes=[Cube((-1.5, -9, -1.5), (3, 9, 3), "w_iron_plain")], children=[
            spike(name + "_point", (0, -8, 0), (0, 0, 0), 1, 3, "w_red_crystal")])])


def build():
    pauldron = Part("right_pauldron", (-14, -27, 0), cubes=[
        Cube((-10, -2, -8), (11, 8, 16), "w_iron"),
        Cube((-10.5, -4, -8.5), (11, 3, 17), "w_iron_plain"),
    ], children=[
        spike("right_pauldron_spike_a", (-6, -4, -3), (0, 0, -20), 2, 9, "w_iron_plain"),
        spike("right_pauldron_spike_b", (-7, -4, 3), (10, 0, -40), 2, 7, "w_red_crystal"),
    ])
    arms = Part("arms", (0, -20, -4), (-42, 0, 0), cubes=[
        Cube((-19, -2, -4.5), (7, 15, 9), "w_iron"),
        Cube((12, -2, -4.5), (7, 15, 9), "w_iron"),
        Cube((-12, 7, -4.5), (24, 7, 9), "w_iron_plain"),
    ])
    sword = Part("sword", (0, -14, -16), cubes=[
        Cube((-2.5, 0, -0.5), (5, 16, 1), "w_iron"),
        Cube((-8, -2, -1.5), (16, 2, 3), "w_iron_plain"),
        Cube((-1, -9, -1), (2, 7, 2), "w_iron_plain"),
        Cube((-2, -12, -2), (4, 3, 4), "w_red_crystal"),
    ], children=[
        spike("guard_right", (-8, -1, 0), (0, 0, -60), 2, 4, "w_red_crystal"),
        spike("guard_left", (8, -1, 0), (0, 0, 60), 2, 4, "w_red_crystal"),
    ])
    head = Part("head", (0, -28, -0.5), cubes=[
        Cube((-8, -17, -8), (16, 17, 16), "w_iron", decal=visor),
        Cube((-8.5, -18, -6), (17, 3, 13), "w_iron_plain"),
        Cube((-5, -3, -9), (10, 4, 2), "w_iron_plain"),
    ], children=[
        horn("horn_right", (-8, -12, 1), (-10, 0, -70), (0, 0, 55)),
        horn("horn_left", (8, -12, 1), (-10, 0, 70), (0, 0, -55)),
        spike("crown_mid", (0, -18, 0), (-8, 0, 0), 3, 10, "w_red_crystal"),
        spike("crown_right", (-4, -18, 1), (-8, 0, -20), 2, 7, "w_red_crystal"),
        spike("crown_left", (4, -18, 1), (-8, 0, 20), 2, 7, "w_red_crystal"),
    ])
    cape = Part("cape", (0, -27, 7), (6, 0, 0), cubes=[Cube((-14, 0, 0), (28, 28, 1), "w_ash", decal=fade(10))])
    halo = Part("halo", (0, -38, 9), cubes=[Cube((-18, -18, 0), (36, 36, 1), "w_eclipse")])
    body = Part("body", (0, 0, 0), cubes=[
        Cube((-13, -26, -6.5), (26, 26, 13), "w_iron", decal=fade(16)),
        Cube((-2, -22, -7.4), (4, 5, 1), "w_red_crystal"),
        Cube((-14, -28, -7), (28, 4, 14), "w_iron_plain"),
    ], children=[head, cape, halo, arms, sword, pauldron, mirror(pauldron)])
    return Part("body_root", (0, 24, 0), children=[body])


S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 20.0, "loop": True, "bones": {
        "body": {"pos": kf((0, (0, 0, 0)), (5, (0, 0.8, 0)), (10, (0, 0, 0)), (15, (0, 0.8, 0)), (20, (0, 0, 0)))},
        "head": {"rot": kf((0, (8, 0, 0)), (6, (11, -5, -1)), (10, (8, 0, 0)), (16, (12, 5, 1)), (20, (8, 0, 0)))},
        "cape": {"rot": kf((0, (6, 0, 0)), (5, (10, 0, 0)), (10, (5, 0, 0)), (15, (11, 0, 0)), (20, (6, 0, 0)))},
        "halo": {"rot": kf((0, (0, 0, 0)), (20, (0, 0, -360)), interp=L)},
    }},
}
