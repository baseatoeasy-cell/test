"""The Behemoth Stalker: a huge, fast wolf-like hunter with violet fur and Behemoth crystal spines, claws and fangs."""
from modelkit import Cube, Part
from materials import rgb
from ravager import mirror, spike

NAME = "behemoth_stalker"
CLASS = "BehemothStalker"
TEX_W = 128

EYE = rgb("ff5ab0")
EYE_HOT = rgb("ffe0f4")
SCAR = rgb("b0203c")


def eyes(face, col, glow, w, h):
    if face == "front":
        # slanted, furious eyes (outer corner higher), deep shadow under the brow
        for (x0, step) in ((1, 1), (w - 4, -1)):
            pts = [(x0, 3 if step == 1 else 2), (x0 + 1, 2 if step == 1 else 2), (x0 + 2, 2 if step == 1 else 3)]
            pts = [(x0, 2 + (0 if step == 1 else 1)), (x0 + 1, 2), (x0 + 2, 2 + (1 if step == 1 else 0))]
            for i, (x, y) in enumerate(pts):
                c = EYE_HOT if i == 1 else EYE
                col[y, x, :3] = c
                glow[y, x] = [*c, 1.0]
            for x in range(x0, x0 + 3):
                col[1, x, :3] *= 0.45
        col[h - 1, :, :3] *= 0.7
    if face in ("left", "right"):
        # blood-red scars across the cheek, like the claw marks of an older kill
        for k in range(3):
            for i in range(3):
                x, y = 1 + i + k, 2 + i
                if 0 <= x < w and 0 <= y < h:
                    col[y, x, :3] = SCAR


def nose(face, col, glow, w, h):
    if face in ("front", "top"):
        col[0, :, :3] = rgb("3a2a40")


def build():
    claws = lambda y, z: [Cube((-2, y, z), (1, 1, 2), "claw"), Cube((-0.5, y, z - 0.5), (1, 1, 2), "claw"), Cube((1, y, z), (1, 1, 2), "claw")]

    # ---------------- legs (children of the root; joints sit inside the body's fur)
    fr_lower = Part("front_right_lower", (0, 8, 0), cubes=[
        Cube((-1.5, 0, -1.5), (3, 6, 3), "fur"),
        Cube((-2, 5, -3.5), (4, 2, 5), "fur_dark"),
        *claws(6, -5),
    ])
    front_right = Part("front_right_leg", (-4.5, -1, -8), cubes=[Cube((-2.5, -1, -2.5), (5, 9, 5), "fur")], children=[fr_lower])
    hr_lower = Part("hind_right_lower", (0, 8, 1), cubes=[
        Cube((-1.5, 0, -1.5), (3, 6, 3), "fur"),
        Cube((-2, 5, -3.5), (4, 2, 5), "fur_dark"),
        *claws(6, -5),
    ])
    hind_right = Part("hind_right_leg", (-4, -1, 8), cubes=[Cube((-2.5, -1, -3), (5, 10, 7), "fur")], children=[hr_lower])

    # ---------------- head
    jaw = Part("jaw", (0, 3, -7), cubes=[
        Cube((-2.5, 0, -6), (5, 2, 6), "muzzle"),
        Cube((-2, -1.5, -5.5), (1, 2, 1), "claw"),
        Cube((1, -1.5, -5.5), (1, 2, 1), "claw"),
        Cube((-1.5, -0.5, -5), (3, 1, 4), "flesh"),
    ])
    right_ear = Part("right_ear", (-3, -4, -3), (-15, 0, -18), [Cube((-1.5, -5, -1), (3, 5, 2), "fur_dark")])
    head = Part("head", (0, -1, -6), (20, 0, 0), cubes=[
        Cube((-4.5, -4, -7), (9, 8, 7), "fur", decal=eyes),
        Cube((-3, -1, -13), (6, 4, 6), "muzzle", decal=nose),
        Cube((-1.5, -1.6, -13.4), (3, 2, 2), "dark"),
        Cube((-2.6, 3, -12.6), (1, 3, 1), "claw"),
        Cube((1.6, 3, -12.6), (1, 3, 1), "claw"),
        Cube((-3.2, 2, -9), (1, 4, 1), "claw"),
        Cube((2.2, 2, -9), (1, 4, 1), "claw"),
        Cube((-5, -3, -6), (10, 7, 5), "fur_dark", inflate=0.3),
    ], children=[jaw, right_ear, mirror(right_ear)])
    neck = Part("neck", (0, -3, -12), (-20, 0, 0), cubes=[
        Cube((-3.5, -4, -7), (7, 8, 8), "fur"),
        Cube((-4, -5, -6), (8, 6, 6), "fur_dark", inflate=0.4),
    ], children=[head])

    # ---------------- tail: bushy, carried high, crystal shards at the tip
    tail_tip = Part("tail_tip", (0, 0, 7.5), (-25, 0, 0), cubes=[Cube((-3, -3, 0), (6, 6, 12), "fur", inflate=0.3)], children=[
        spike("tail_spike", (0, -2, 10), (-80, 0, 0), 2, 5),
        spike("tail_spike_right", (-2, -1, 7), (-60, 0, -35), 1, 4),
        spike("tail_spike_left", (2, -1, 7), (-60, 0, 35), 1, 4),
    ])
    tail = Part("tail", (0, -5, 11), (40, 0, 0), cubes=[Cube((-2, -2, 0), (4, 4, 8), "fur")], children=[tail_tip])

    # ---------------- body: deep chest, lean hindquarters, crystal spines and curved rib spikes
    ribs = [spike("rib_right_%d" % i, (-5.5, -5, z), (-35, 0, -55 - 5 * i), 2, 8 - i) for i, z in enumerate((-6, 0, 5))]
    body = Part("body", (0, -14, 0), cubes=[
        Cube((-6, -7, -13), (12, 13, 13), "fur"),
        Cube((-5, -6, -1), (10, 10, 13), "fur"),
        Cube((-6.5, -8.5, -14), (13, 7, 9), "fur_dark", inflate=0.5),
    ], children=[
        neck, tail, front_right, mirror(front_right), hind_right, mirror(hind_right),
        spike("spine_1", (0, -8, -9), (-55, 0, 0), 2, 7),
        spike("spine_2", (0, -8, -4), (-60, 0, 0), 3, 10),
        spike("spine_3", (0, -6, 2), (-65, 0, 0), 2, 8),
        spike("spine_4", (0, -6, 7), (-70, 0, 0), 2, 6),
        *ribs, *[mirror(r) for r in ribs],
    ])
    return Part("body_root", (0, 24, 0), children=[body])


# ============================================================================== animations
S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


def gallop_leg(phase, swing, length=0.6):
    """A leg channel for the gallop: forward at 'phase', back half a cycle later."""
    pts = []
    for k in range(5):
        t = k * length / 4
        a = ((t / length) - phase) % 1.0
        import math
        pts.append((round(t, 4), (-swing * math.cos(2 * math.pi * a), 0, 0)))
    return kf(*pts)


ANIMS = {
    "IDLE": {"length": 2.4, "loop": True, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (1.2, (-1.2, 0, 0)), (2.4, (0, 0, 0)))},
        "neck": {"rot": kf((0, (0, 0, 0)), (1.2, (-3, 0, 0)), (2.4, (0, 0, 0)))},
        "tail": {"rot": kf((0, (0, -12, 0)), (1.2, (4, 12, 0)), (2.4, (0, -12, 0)))},
        "tail_tip": {"rot": kf((0, (0, 10, 0)), (1.2, (-6, -10, 0)), (2.4, (0, 10, 0)))},
        "right_ear": {"rot": kf((0, (0, 0, 0)), (1.0, (0, 0, 0)), (1.1, (-15, 0, -10)), (1.3, (0, 0, 0)), (2.4, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (1.2, (6, 0, 0)), (2.4, (0, 0, 0)))},
    }},
    # bounding gallop; played with animateWalk so it follows the real speed
    "RUN": {"length": 0.6, "loop": True, "bones": {
        "front_right_leg": {"rot": gallop_leg(0.0, 42)},
        "front_left_leg": {"rot": gallop_leg(0.1, 42)},
        "hind_right_leg": {"rot": gallop_leg(0.5, 40)},
        "hind_left_leg": {"rot": gallop_leg(0.6, 40)},
        "front_right_lower": {"rot": kf((0, (0, 0, 0)), (0.15, (0, 0, 0)), (0.3, (10, 0, 0)), (0.45, (55, 0, 0)), (0.6, (0, 0, 0)))},
        "front_left_lower": {"rot": kf((0, (10, 0, 0)), (0.15, (0, 0, 0)), (0.3, (0, 0, 0)), (0.45, (20, 0, 0)), (0.51, (55, 0, 0)), (0.6, (10, 0, 0)))},
        "hind_right_lower": {"rot": kf((0, (-45, 0, 0)), (0.15, (-10, 0, 0)), (0.3, (0, 0, 0)), (0.45, (0, 0, 0)), (0.6, (-45, 0, 0)))},
        "hind_left_lower": {"rot": kf((0, (-30, 0, 0)), (0.06, (-45, 0, 0)), (0.21, (-10, 0, 0)), (0.36, (0, 0, 0)), (0.51, (0, 0, 0)), (0.6, (-30, 0, 0)))},
        "body": {"rot": kf((0, (-7, 0, 0)), (0.15, (0, 0, 0)), (0.3, (7, 0, 0)), (0.45, (0, 0, 0)), (0.6, (-7, 0, 0))),
                 "pos": kf((0, (0, 0, 0)), (0.15, (0, 1.2, 0)), (0.3, (0, 0, 0)), (0.45, (0, 1.2, 0)), (0.6, (0, 0, 0)))},
        "neck": {"rot": kf((0, (8, 0, 0)), (0.3, (-8, 0, 0)), (0.6, (8, 0, 0)))},
        "tail": {"rot": kf((0, (-12, 0, 0)), (0.3, (12, 0, 0)), (0.6, (-12, 0, 0)))},
        "right_ear": {"rot": kf((0, (-25, 0, 0)), (0.6, (-25, 0, 0)))},
        "left_ear": {"rot": kf((0, (-25, 0, 0)), (0.6, (-25, 0, 0)))},
    }},
    # snapping bite (damage at 0.28 s)
    "BITE": {"length": 0.55, "loop": False, "bones": {
        "neck": {"rot": kf((0, (0, 0, 0)), (0.15, (-14, 0, 0)), (0.28, (24, 0, 0)), (0.55, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.15, (-10, 0, 0)), (0.28, (10, 0, 0)), (0.55, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.15, (48, 0, 0)), (0.26, (40, 0, 0)), (0.3, (0, 0, 0)), (0.55, (0, 0, 0)))},
        "body": {"pos": kf((0, (0, 0, 0)), (0.15, (0, 0, 1.5)), (0.28, (0, 0, -2.5)), (0.55, (0, 0, 0)))},
        "front_right_leg": {"rot": kf((0, (0, 0, 0)), (0.28, (-15, 0, 0)), (0.55, (0, 0, 0)))},
        "front_left_leg": {"rot": kf((0, (0, 0, 0)), (0.28, (-15, 0, 0)), (0.55, (0, 0, 0)))},
    }},
    # crouch, spring, fly with claws forward, land (the jump itself is physics)
    "LEAP": {"length": 0.9, "loop": False, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (0.22, (8, 0, 0)), (0.35, (-22, 0, 0)), (0.6, (-8, 0, 0)), (0.9, (0, 0, 0))),
                 "pos": kf((0, (0, 0, 0)), (0.22, (0, -3, 0)), (0.35, (0, 1, 0)), (0.9, (0, 0, 0)))},
        "front_right_leg": {"rot": kf((0, (0, 0, 0)), (0.22, (30, 0, 0)), (0.35, (-80, 0, 0)), (0.6, (-70, 0, 0)), (0.9, (0, 0, 0)))},
        "front_left_leg": {"rot": kf((0, (0, 0, 0)), (0.22, (30, 0, 0)), (0.35, (-80, 0, 0)), (0.6, (-70, 0, 0)), (0.9, (0, 0, 0)))},
        "front_right_lower": {"rot": kf((0, (0, 0, 0)), (0.22, (-20, 0, 0)), (0.35, (25, 0, 0)), (0.9, (0, 0, 0)))},
        "front_left_lower": {"rot": kf((0, (0, 0, 0)), (0.22, (-20, 0, 0)), (0.35, (25, 0, 0)), (0.9, (0, 0, 0)))},
        "hind_right_leg": {"rot": kf((0, (0, 0, 0)), (0.22, (-35, 0, 0)), (0.35, (70, 0, 0)), (0.6, (55, 0, 0)), (0.9, (0, 0, 0)))},
        "hind_left_leg": {"rot": kf((0, (0, 0, 0)), (0.22, (-35, 0, 0)), (0.35, (70, 0, 0)), (0.6, (55, 0, 0)), (0.9, (0, 0, 0)))},
        "hind_right_lower": {"rot": kf((0, (0, 0, 0)), (0.22, (40, 0, 0)), (0.35, (-10, 0, 0)), (0.9, (0, 0, 0)))},
        "hind_left_lower": {"rot": kf((0, (0, 0, 0)), (0.22, (40, 0, 0)), (0.35, (-10, 0, 0)), (0.9, (0, 0, 0)))},
        "neck": {"rot": kf((0, (0, 0, 0)), (0.22, (10, 0, 0)), (0.35, (12, 0, 0)), (0.9, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.3, (0, 0, 0)), (0.4, (45, 0, 0)), (0.7, (40, 0, 0)), (0.9, (0, 0, 0)))},
        "tail": {"rot": kf((0, (0, 0, 0)), (0.22, (-15, 0, 0)), (0.35, (25, 0, 0)), (0.9, (0, 0, 0)))},
    }},
    # long howl when it locks on to a target far away
    "HOWL": {"length": 1.6, "loop": False, "bones": {
        "neck": {"rot": kf((0, (0, 0, 0)), (0.3, (-50, 0, 0)), (1.25, (-55, 0, 0)), (1.6, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.3, (-25, 0, 0)), (1.25, (-28, 0, 0)), (1.6, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.3, (30, 0, 0)), (1.0, (35, 0, 0)), (1.3, (5, 0, 0)), (1.6, (0, 0, 0)))},
        "body": {"rot": kf((0, (0, 0, 0)), (0.3, (-10, 0, 0)), (1.25, (-10, 0, 0)), (1.6, (0, 0, 0)))},
        "right_ear": {"rot": kf((0, (0, 0, 0)), (0.3, (-35, 0, 0)), (1.25, (-35, 0, 0)), (1.6, (0, 0, 0)))},
        "left_ear": {"rot": kf((0, (0, 0, 0)), (0.3, (-35, 0, 0)), (1.25, (-35, 0, 0)), (1.6, (0, 0, 0)))},
        "tail": {"rot": kf((0, (0, 0, 0)), (0.3, (20, 0, 0)), (1.25, (20, 0, 0)), (1.6, (0, 0, 0)))},
    }},
}

IMPACT = {"BITE": 0.28}

# Java body of setupAnim (see build_mobs.py)
SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot += netHeadYaw * DEG * 0.8F;
        this.head.xRot += headPitch * DEG * 0.6F;
        if (!entity.leapState.isStarted() && !entity.howlState.isStarted()) {
            this.animateWalk(RUN, limbSwing, limbSwingAmount, 1.2F, 2.0F);
        }
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.biteState, BITE, ageInTicks);
        this.animate(entity.leapState, LEAP, ageInTicks);
        this.animate(entity.howlState, HOWL, ageInTicks);
"""
