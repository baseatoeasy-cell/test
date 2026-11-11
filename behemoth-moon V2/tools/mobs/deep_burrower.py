"""The Deep Burrower: a massive knuckle-walking brute of black abyssal stone. Huge digging arms ending in
pickaxe claws of moon crystal, a flat armoured head sunk between the shoulders with a great crystal drill-horn,
tusks, glowing eyes, and its back overgrown with big clusters of glowing Behemoth crystal."""
import numpy as np

from modelkit import Cube, Part
from materials import MATERIALS, finish, face_light, smooth_noise, rgb
from ravager import mirror, spike

NAME = "behemoth_deep_burrower"
CLASS = "BehemothDeepBurrower"
TEX_W = 256

ABYSS = [rgb("161119"), rgb("1f1826"), rgb("2a2134"), rgb("362b42"), rgb("43364f")]
ABYSS_VIOLET = [rgb("40177a"), rgb("5b22a6"), rgb("7d38d4")]
EYE = rgb("fff0ff")
EYE_RIM = rgb("c46bff")


def abyss_stone(face, w, h, cube, rng, violet=0.05, plates=True):
    """Near-black stone in chunky 2x2 grains, cut by glowing violet fissures."""
    col = np.zeros((h, w, 3))
    glow = np.zeros((h, w))
    light = face_light(face, h, w)
    n = smooth_noise(rng, h, w, 3.0)
    for y0 in range(0, h, 2):
        for x0 in range(0, w, 2):
            c = ABYSS[min(4, int((rng.random() * 0.6 + n[y0, x0] * 0.6) ** 1.3 * 5))]
            for y in range(y0, min(h, y0 + 2)):
                for x in range(x0, min(w, x0 + 2)):
                    col[y, x] = c * (0.93 + 0.14 * rng.random()) * light[y, x]
    if plates and h >= 4 and w >= 4:
        col[0, :] *= 1.25
        col[-1, :] *= 0.6
    if face != "bottom":
        # glowing fissures
        for _ in range(int(violet * w * h / 5 + rng.random())):
            x, y = rng.integers(0, w), rng.integers(0, h)
            for _ in range(rng.integers(3, max(4, (w + h) // 2))):
                if 0 <= x < w and 0 <= y < h:
                    col[y, x] = ABYSS_VIOLET[rng.integers(0, 3)]
                    glow[y, x] = 0.85
                if rng.random() < 0.5:
                    x += rng.choice([-1, 1])
                else:
                    y += 1
    return finish(col, glow)


def abyss_dense(face, w, h, cube, rng):
    return abyss_stone(face, w, h, cube, rng, violet=0.1)


def abyss_smooth(face, w, h, cube, rng):
    return abyss_stone(face, w, h, cube, rng, violet=0.02, plates=False)


MATERIALS.update({"abyss_stone": abyss_stone, "abyss_dense": abyss_dense, "abyss_smooth": abyss_smooth})


def eyes(face, col, glow, w, h):
    if face != "front":
        return
    # two slanted, furious glowing eyes (3x2), deep under the brow ridge
    cx = w // 2
    for side in (-1, 1):
        x0 = cx - 5 if side < 0 else cx + 2
        for dx in range(3):
            for dy in range(2):
                y = 3 + dy + (dx if side < 0 else 2 - dx) // 2
                hot = dy == 0 and dx == 1
                c = EYE if hot else EYE_RIM
                col[y, x0 + dx, :3] = c
                glow[y, x0 + dx] = [*c, 1.0]
            col[2, x0 + dx, :3] *= 0.3
    col[h - 1, :, :3] *= 0.5


def chest(face, col, glow, w, h):
    if face != "front":
        return
    # a glowing crescent scar of the moon across the chest
    cx, cy = w // 2, h // 2
    yy, xx = np.mgrid[0:h, 0:w]
    ring = (np.abs(np.hypot(xx - cx, (yy - cy) * 1.3) - 4.5) < 0.7) & (xx < cx + 1)
    col[ring, :3] = rgb("c47aff")
    glow[ring] = [*rgb("e2b0ff"), 1.0]


def build():
    def pick_claws(z):
        return [spike("right_claw_%s" % n, (x, 6.5, z), (115, 0, r), 2, 6, "claw") for n, x, r in (("a", -3.2, -8), ("b", 0, 0), ("c", 3.2, 8))]

    # ---------------- arms: massive, knuckle-walking, pickaxe claws of moon crystal
    fist = Part("right_fist", (0, 11, 0), cubes=[
        Cube((-5.5, 0, -6), (11, 7, 11), "abyss_dense"),
    ], children=pick_claws(-5))
    forearm = Part("right_forearm", (0, 10, 0), cubes=[
        Cube((-4.5, 0, -4.5), (9, 12, 9), "abyss_stone"),
    ], children=[fist, spike("forearm_spike_right", (-4.5, 4, 1), (20, 0, -70), 2, 5)])
    right_arm = Part("right_arm", (-13, -11, -6), cubes=[
        Cube((-5.5, -4, -5.5), (10, 15, 11), "abyss_stone"),
        Cube((-6.5, -5.5, -6.5), (10, 7, 13), "abyss_dense", inflate=0.3),
    ], children=[forearm,
                 spike("shoulder_spike_right_a", (-4, -5.5, -2), (-10, 0, -35), 3, 9),
                 spike("shoulder_spike_right_b", (-4.5, -4.5, 3), (15, 0, -50), 2, 6)])

    # ---------------- legs: short and stocky
    shin = Part("right_shin", (0, 7, 0), cubes=[Cube((-3.5, 0, -4), (7, 9, 8), "abyss_stone"),
                                                *[Cube((x, 7, -6.5), (1, 2, 3), "claw") for x in (-3, -0.5, 2)]])
    right_leg = Part("right_leg", (-7, 4, 10), cubes=[Cube((-4, -2, -4), (8, 9, 8), "abyss_stone")], children=[shin])

    # ---------------- head: flat, wide, sunk between the shoulders; drill-horn, tusks, heavy jaw
    jaw = Part("jaw", (0, 3, -3), cubes=[
        Cube((-5.5, 0, -8), (11, 4, 9), "abyss_dense"),
    ], children=[
        spike("tusk_right", (-4.5, 0.5, -7), (25, 0, -15), 2, 5, "claw"),
        spike("tusk_left", (4.5, 0.5, -7), (25, 0, 15), 2, 5, "claw"),
    ])
    head = Part("head", (0, -5, -15), cubes=[
        Cube((-7, -5, -10), (14, 9, 11), "abyss_stone", decal=eyes),
        Cube((-8, -6.5, -10.5), (16, 3, 7), "abyss_dense"),
    ], children=[
        jaw,
        spike("drill_horn", (0, -1, -10), (50, 0, 0), 4, 10),
        spike("drill_horn_tip", (0, -1, -10), (50, 0, 0), 2, 14, "claw"),
        spike("crest_right", (-5, -6, -4), (-35, 0, -25), 3, 7),
        spike("crest_left", (5, -6, -4), (-35, 0, 25), 3, 7),
    ])

    # ---------------- body: an enormous hunched back covered in crystal clusters
    cluster = lambda name, p, r, w, h: spike(name, p, r, w, h)
    crystals = [
        cluster("back_1", (0, -16, -6), (-8, 0, 0), 5, 16),
        cluster("back_2", (-5, -15.5, -4), (-15, 0, -28), 4, 12),
        cluster("back_3", (5, -15.5, -4), (-15, 0, 28), 4, 12),
        cluster("back_4", (0, -15, 1), (-28, 0, 0), 4, 13),
        cluster("back_5", (-4, -13.5, 4), (-35, 0, -22), 3, 9),
        cluster("back_6", (4, -13.5, 4), (-35, 0, 22), 3, 9),
        cluster("back_7", (0, -11, 9), (-50, 0, 0), 3, 8),
        cluster("back_8", (-8, -14, -9), (-5, 0, -40), 3, 8),
        cluster("back_9", (8, -14, -9), (-5, 0, 40), 3, 8),
        cluster("back_10", (2, -14, 6), (-45, 0, 12), 2, 6),
    ]
    body = Part("body", (0, -20, 0), cubes=[
        Cube((-11, -12, -12), (22, 18, 18), "abyss_stone", decal=chest),
        Cube((-13, -16, -13), (26, 8, 14), "abyss_dense"),
        Cube((-9, -10, 5), (18, 14, 9), "abyss_stone"),
        Cube((-8, 5, -9), (16, 3, 14), "abyss_smooth"),
    ], children=[head, right_arm, mirror(right_arm), right_leg, mirror(right_leg), *crystals])
    return Part("body_root", (0, 24, 0), children=[body])


S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 3.0, "loop": True, "bones": {
        "body": {"pos": kf((0, (0, 0, 0)), (1.5, (0, 0.8, 0)), (3.0, (0, 0, 0))),
                 "rot": kf((0, (0, 0, 0)), (1.5, (-2, 0, 0)), (3.0, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (1.5, (-4, 6, 0)), (3.0, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (1.5, (7, 0, 0)), (3.0, (0, 0, 0)))},
        "right_arm": {"rot": kf((0, (0, 0, 0)), (1.5, (-2, 0, 2)), (3.0, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (1.5, (-2, 0, -2)), (3.0, (0, 0, 0)))},
    }},
    # heavy knuckle-walk: arms swing forward in turn, the body rolls
    "WALK": {"length": 1.4, "loop": True, "bones": {
        "right_arm": {"rot": kf((0, (-26, 0, 0)), (0.7, (22, 0, 0)), (1.4, (-26, 0, 0)))},
        "left_arm": {"rot": kf((0, (22, 0, 0)), (0.7, (-26, 0, 0)), (1.4, (22, 0, 0)))},
        "right_forearm": {"rot": kf((0, (10, 0, 0)), (0.35, (-15, 0, 0)), (0.7, (0, 0, 0)), (1.4, (10, 0, 0)))},
        "left_forearm": {"rot": kf((0, (0, 0, 0)), (0.7, (10, 0, 0)), (1.05, (-15, 0, 0)), (1.4, (0, 0, 0)))},
        "right_leg": {"rot": kf((0, (22, 0, 0)), (0.7, (-22, 0, 0)), (1.4, (22, 0, 0)))},
        "left_leg": {"rot": kf((0, (-22, 0, 0)), (0.7, (22, 0, 0)), (1.4, (-22, 0, 0)))},
        "body": {"rot": kf((0, (0, 4, -3)), (0.7, (0, -4, 3)), (1.4, (0, 4, -3))),
                 "pos": kf((0, (0, 0, 0)), (0.35, (0, 1, 0)), (0.7, (0, 0, 0)), (1.05, (0, 1, 0)), (1.4, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, -4, 3)), (0.7, (0, 4, -3)), (1.4, (0, -4, 3)))},
    }},
    # overhead double-fist hammer (damage at 0.5 s)
    "ATTACK": {"length": 1.0, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, (0, 0, 0)), (0.35, (-165, 0, -15)), (0.5, (-20, 0, 0)), (1.0, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.35, (-165, 0, 15)), (0.5, (-20, 0, 0)), (1.0, (0, 0, 0)))},
        "body": {"rot": kf((0, (0, 0, 0)), (0.35, (-18, 0, 0)), (0.5, (20, 0, 0)), (1.0, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.35, (-15, 0, 0)), (0.5, (10, 0, 0)), (1.0, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.35, (25, 0, 0)), (0.6, (5, 0, 0)), (1.0, (0, 0, 0)))},
    }},
    # devastating leap: deep crouch, launch with arms raised, crash down on landing
    "LEAP": {"length": 1.6, "loop": False, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (0.4, (18, 0, 0)), (0.6, (-25, 0, 0)), (1.1, (-10, 0, 0)), (1.3, (25, 0, 0)), (1.6, (0, 0, 0))),
                 "pos": kf((0, (0, 0, 0)), (0.4, (0, -4, 0)), (0.6, (0, 0, 0)), (1.3, (0, -3, 0)), (1.6, (0, 0, 0)))},
        "right_arm": {"rot": kf((0, (0, 0, 0)), (0.4, (25, 0, 10)), (0.6, (-170, 0, -20)), (1.1, (-160, 0, -20)), (1.3, (-10, 0, 0)), (1.6, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.4, (25, 0, -10)), (0.6, (-170, 0, 20)), (1.1, (-160, 0, 20)), (1.3, (-10, 0, 0)), (1.6, (0, 0, 0)))},
        "right_leg": {"rot": kf((0, (0, 0, 0)), (0.4, (-30, 0, 0)), (0.6, (40, 0, 0)), (1.3, (0, 0, 0)), (1.6, (0, 0, 0)))},
        "left_leg": {"rot": kf((0, (0, 0, 0)), (0.4, (-30, 0, 0)), (0.6, (40, 0, 0)), (1.3, (0, 0, 0)), (1.6, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.6, (30, 0, 0)), (1.3, (35, 0, 0)), (1.6, (0, 0, 0)))},
    }},
    # tearing through rock: both arms claw forward in turn
    "DIG": {"length": 0.8, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, (0, 0, 0)), (0.2, (-120, 0, -10)), (0.4, (-20, 0, 0)), (0.8, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.3, (0, 0, 0)), (0.5, (-120, 0, 10)), (0.7, (-20, 0, 0)), (0.8, (0, 0, 0)))},
        "body": {"rot": kf((0, (0, 0, 0)), (0.2, (-8, 0, 0)), (0.4, (6, 0, 0)), (0.6, (-6, 0, 0)), (0.8, (0, 0, 0)))},
    }},
}

SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot += netHeadYaw * DEG * 0.5F;
        this.head.xRot += headPitch * DEG * 0.4F;
        if (!entity.leapState.isStarted()) {
            this.animateWalk(WALK, limbSwing, limbSwingAmount, 1.4F, 2.0F);
        }
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.attackState, ATTACK, ageInTicks);
        this.animate(entity.leapState, LEAP, ageInTicks);
        this.animate(entity.digState, DIG, ageInTicks);
"""
