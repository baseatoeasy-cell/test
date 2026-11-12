"""The Watcher of the Dawn: a colossal serene sage-warrior of jade skin and teal robes, rising out of the haze
beyond the horizon on certain days to watch the world. Drawn in the sky (see SkyWatcherRenderer), not an entity."""
from modelkit import Cube, Part
from ravager import mirror, spike
from watcher_common import *  # noqa: F401,F403  (materials, ENTITY_*, SETUP_ANIM)
from watcher_common import extra, DAWN_GLOW, DAWN_CRYSTAL, JADE_DARK, GOLD

NAME = "watcher_dawn"
CLASS = "SkyWatcherDawn"
TEX_W = 256


def face(face_name, col, glow, w, h):
    if face_name != "front":
        return
    # serene, pupil-less eyes of white light under a shadowed brow, a gold mark of wisdom on the brow
    for x0 in (3, w - 6):
        for dx in range(3):
            for dy in range(2):
                col[7 + dy, x0 + dx, :3] = DAWN_GLOW
                glow[7 + dy, x0 + dx] = [*DAWN_GLOW, 1.0]
        col[6, x0 - 1:x0 + 4, :3] = JADE_DARK * 0.55
        col[9, x0:x0 + 3, :3] = JADE_DARK * 0.85
    for (y, x) in ((3, w // 2 - 1), (3, w // 2), (4, w // 2 - 1), (4, w // 2), (2, w // 2 - 1), (2, w // 2)):
        col[y, x, :3] = GOLD
    col[12, w // 2 - 2:w // 2 + 2, :3] = JADE_DARK * 0.7


def build():
    pauldron = Part("right_pauldron", (-13, -26, 0), cubes=[
        Cube((-9, -1, -7), (9, 6, 14), "w_teal"),
        Cube((-9.5, -3.5, -7.5), (10, 3, 15), "w_gold"),
    ], children=[spike("right_pauldron_fin", (-5, -3.5, 0), (0, 0, -25), 2, 6, "w_dawn_crystal")])
    # right arm: the forearm comes forward and the fist closes around the staff (the staff belongs to the hand, and
    # its rotation cancels the arm's, so it always stands upright in the grip)
    staff = Part("staff", (0, 2.5, 0), (80, 0, 0), cubes=[
        Cube((-1, -30, -1), (2, 44, 2), "w_gold"),
        Cube((-3.5, -37, -3.5), (7, 7, 7), "w_dawn_crystal"),
        Cube((-4.5, -31, -1), (9, 1, 2), "w_gold"),
        Cube((-1.5, -3.5, -1.5), (3, 1, 3), "w_gold"),
        Cube((-1.5, 4.5, -1.5), (3, 1, 3), "w_gold"),
    ], children=[
        spike("staff_prong_right", (-3, -30, 0), (0, 0, -30), 1, 6, "w_gold"),
        spike("staff_prong_left", (3, -30, 0), (0, 0, 30), 1, 6, "w_gold"),
    ])
    right_hand = Part("right_hand", (0, 11, 0), cubes=[Cube((-2.5, 0, -2.5), (5, 5, 5), "w_jade")], children=[staff])
    right_forearm = Part("right_forearm", (0, 11, 0), (-70, 0, 0), cubes=[
        Cube((-3, -1, -3), (6, 12, 6), "w_teal_plain"),
        Cube((-3.5, 8, -3.5), (7, 2, 7), "w_gold"),
    ], children=[right_hand])
    right_arm = Part("right_arm", (-15, -24, 0), (-10, 0, 0), cubes=[Cube((-3.5, -2, -3.5), (7, 14, 7), "w_teal")],
                     children=[right_forearm])
    # left arm: the hand rests before the belly, palm up, holding a small orb of light
    orb = Part("orb", (0, 4, -1), cubes=[Cube((-2, -2, -2), (4, 4, 4), "w_dawn_crystal")])
    left_hand = Part("left_hand", (0, 11, 0), cubes=[Cube((-2.5, 0, -2.5), (5, 4, 5), "w_jade")], children=[orb])
    left_forearm = Part("left_forearm", (0, 11, 0), (-75, 35, 0), cubes=[
        Cube((-3, -1, -3), (6, 12, 6), "w_teal_plain"),
        Cube((-3.5, 8, -3.5), (7, 2, 7), "w_gold"),
    ], children=[left_hand])
    left_arm = Part("left_arm", (15, -24, 0), (-15, 0, 0), cubes=[Cube((-3.5, -2, -3.5), (7, 14, 7), "w_teal")],
                    children=[left_forearm])
    head = Part("head", (0, -28, -0.5), cubes=[
        Cube((-7, -15, -7), (14, 15, 14), "w_jade", decal=face),
        Cube((-6, -19, -6), (12, 4, 12), "w_jade"),
        Cube((-7.5, -12, -7.5), (15, 2, 15), "w_gold"),
        Cube((-1.5, -13.5, -8.2), (3, 3, 1), "w_dawn_crystal"),
        Cube((-1, -7, -8), (2, 4, 1), "w_jade"),
    ], children=[
        spike("crest_right", (-7, -12, 1), (-20, 0, -35), 2, 9, "w_gold"),
        spike("crest_left", (7, -12, 1), (-20, 0, 35), 2, 9, "w_gold"),
        spike("crest_mid", (0, -19, 1), (-12, 0, 0), 2, 7, "w_dawn_crystal"),
    ])
    halo = Part("halo", (0, -38, 7), cubes=[Cube((-17, -17, 0), (34, 34, 1), "w_dawn_halo")])
    # below the waist the robe flows down and dissolves into the haze (the renderer fades it by elevation)
    robe = Part("robe", (0, 0, 0), cubes=[
        Cube((-12, 0, -6), (24, 12, 12), "w_teal_plain"),
        Cube((-5, 0, -6.6), (3, 12, 1), "w_gold"),
        Cube((2, 0, -6.6), (3, 12, 1), "w_gold"),
        Cube((-12.5, 10, -6.5), (25, 10, 13), "w_teal_wisp"),
        Cube((-10, 19, -5), (20, 9, 10), "w_teal_wisp"),
        Cube((-7, 27, -3.5), (14, 8, 7), "w_teal_wisp"),
    ])
    body = Part("body", (0, 0, 0), cubes=[
        Cube((-12, -26, -6), (24, 26, 12), "w_teal"),
        Cube((-5, -25, -6.6), (3, 18, 1), "w_gold"),
        Cube((2, -25, -6.6), (3, 18, 1), "w_gold"),
        Cube((-13, -28, -7), (26, 4, 14), "w_teal"),
        Cube((-10, -42, 3), (20, 15, 2), "w_teal"),
    ], children=[head, halo, right_arm, left_arm, robe, pauldron, mirror(pauldron)])
    return Part("body_root", (0, 24, 0), children=[body])


# eyes in the head's space (model pixels): centre x, y, z (just in front of the face) and glow size
EYES = [(-2.5, -7, -7.2, 2.6), (2.5, -7, -7.2, 2.6)]
EXTRA = extra(EYES)

S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 20.0, "loop": True, "bones": {
        "body": {"pos": kf((0, (0, 0, 0)), (5, (0, 1.2, 0)), (10, (0, 0, 0)), (15, (0, 1.2, 0)), (20, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (5, (1.5, 1.2, 1.5)), (10, (0, 0, 0)), (15, (1.5, -1.2, -1.5)), (20, (0, 0, 0)))},
        "halo": {"rot": kf((0, (0, 0, 0)), (20, (0, 0, 360)), interp=L)},
        "staff": {"rot": kf((0, (0, 0, 0)), (10, (0, 0, -2)), (20, (0, 0, 0)))},
    }},
}
