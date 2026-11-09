"""The Behemoth Ravager: a hulking golem of violet stone and Behemoth crystal (about 3.5 blocks tall)."""
import numpy as np

from modelkit import Cube, Part
from materials import CRYSTAL_HOT, VEIN, rgb

NAME = "behemoth_ravager"
CLASS = "BehemothRavager"
TEX_W = 256


def eyes(face, col, glow, w, h):
    if face != "front":
        return
    eye = rgb("e7b6ff")
    hot = CRYSTAL_HOT
    for x0 in (2, w - 5):
        for dx in range(3):
            col[4, x0 + dx, :3] = hot if dx == 1 else eye
            glow[4, x0 + dx] = [*(hot if dx == 1 else eye), 1.0]
        col[3, x0:x0 + 3, :3] *= 0.35       # deep brow shadow above the eyes
        col[5, x0:x0 + 3, :3] *= 0.6
    # a glowing crack down the face
    for y in range(5, h - 1):
        x = w // 2 + (1 if y % 3 == 0 else 0)
        col[y, x, :3] = VEIN * 0.8
        glow[y, x] = [*VEIN, 0.8]


def mouth(face, col, glow, w, h):
    if face == "front":
        col[0, 1:w - 1, :3] = rgb("1a0a1e")
        for x in range(1, w - 1, 2):                 # stone teeth glowing faintly
            col[0, x, :3] = rgb("c9a8e0")
            glow[0, x] = [*rgb("c9a8e0"), 0.5]


def mirror(part, old="right", new="left"):
    """The left copy of a right-side part: x mirrored, y/z rotations negated."""
    p = Part(part.name.replace(old, new), (-part.pivot[0], part.pivot[1], part.pivot[2]),
             (part.rot[0], -part.rot[1], -part.rot[2]))
    for c in part.cubes:
        p.cubes.append(Cube((-(c.origin[0] + c.size[0]), c.origin[1], c.origin[2]), c.size, c.mat, c.inflate, c.decal, c.seed + 101))
    p.children = [mirror(ch, old, new) for ch in part.children]
    return p


def spike(name, pivot, rot, w, h, mat="crystal"):
    return Part(name, pivot, rot, [Cube((-w / 2, -h, -w / 2), (w, h, w), mat)])


def build():
    # ---------------- legs (children of the root so the hips can bob without sinking the feet)
    right_shin = Part("right_shin", (0, 9, 0), cubes=[
        Cube((-4, 0, -4), (8, 9, 8), "rock"),
        Cube((-4.5, 1, -5), (9, 6, 2), "rock_plate"),
        Cube((-5.5, 8, -7), (11, 3, 12), "rock_dark"),
        Cube((-4.5, 9, -9), (2, 2, 3), "claw"),
        Cube((-1, 9, -9.5), (2, 2, 3), "claw"),
        Cube((2.5, 9, -9), (2, 2, 3), "claw"),
    ])
    right_leg = Part("right_leg", (-7, -20, 1), cubes=[
        Cube((-4.5, -2, -4.5), (9, 11, 9), "rock"),
    ], children=[right_shin, spike("right_knee_spike", (-3, 4, -3), (-20, 0, -35), 2, 5)])

    # ---------------- arms
    right_forearm = Part("right_forearm", (-0.5, 14, 0), (-12, 0, 0), cubes=[
        Cube((-6, 0, -6), (12, 11, 12), "rock"),
        Cube((-6.5, 10, -6.5), (13, 8, 13), "rock_dark"),
        Cube((-5, 17, -6.5), (2, 4, 2), "claw"),
        Cube((-1, 17.5, -7), (2, 4, 2), "claw"),
        Cube((3, 17, -6.5), (2, 4, 2), "claw"),
    ], children=[
        spike("right_forearm_spike", (-6, 5, 0), (0, 0, -55), 2, 7),
        spike("right_forearm_spike_2", (-6, 9, 3), (25, 0, -65), 2, 5),
        spike("right_knuckle_spike", (-2, 11, -6), (-60, 0, 0), 2, 4),
    ])
    right_arm = Part("right_arm", (-13, -23, -1), (-10, 0, 10), cubes=[
        Cube((-8, -6, -7), (12, 11, 14), "rock"),
        Cube((-5, 4, -4.5), (9, 11, 9), "rock"),
    ], children=[
        right_forearm,
        spike("right_shoulder_spike", (-4, -6, -1), (-10, 0, -25), 3, 11),
        spike("right_shoulder_spike_2", (-6, -5, 4), (-35, 0, -40), 2, 8),
        spike("right_shoulder_spike_3", (-1, -6, -5), (15, 0, -15), 2, 6),
    ])

    # ---------------- head
    jaw = Part("jaw", (0, 1, -2), cubes=[Cube((-5, 0, -8.5), (10, 4, 9), "rock_dark", decal=mouth)])
    head = Part("head", (0, -29, -7), cubes=[
        Cube((-6, -7, -10), (12, 9, 11), "rock", decal=eyes),
        Cube((-6.5, -8, -11), (13, 3, 4), "rock_dark"),
    ], children=[
        jaw,
        spike("crown", (0, -7, -4), (-25, 0, 0), 3, 10),
        spike("crown_left", (4, -7, -3), (-20, 0, 25), 2, 7),
        spike("crown_right", (-4, -7, -3), (-20, 0, -25), 2, 7),
        spike("horn_left", (6, -5, -2), (-10, 0, 60), 2, 5),
        spike("horn_right", (-6, -5, -2), (-10, 0, -60), 2, 5),
    ])

    # ---------------- torso
    core = Part("core", (0, -20, -9.2), (0, 0, 45), [Cube((-2.5, -2.5, -1), (5, 5, 2), "crystal")])
    torso = Part("torso", (0, -4, 0), (10, 0, 0), cubes=[
        Cube((-9, -12, -6.5), (18, 12, 13), "rock"),
        Cube((-12, -27, -8), (24, 16, 16), "rock"),
        Cube((-8, -26, -9), (16, 11, 2), "rock_plate"),
        Cube((-6, -11, -7.5), (12, 8, 2), "rock_plate"),
    ], children=[
        core, head, right_arm, mirror(right_arm),
        spike("back_spike", (0, -26, 4), (-30, 0, 0), 4, 15),
        spike("back_spike_right", (-7, -25, 3), (-25, 0, -28), 3, 12),
        spike("back_spike_left", (7, -25, 3), (-25, 0, 28), 3, 12),
        spike("back_spike_low_right", (-4, -19, 7), (-55, 0, -15), 3, 8),
        spike("back_spike_low_left", (4, -19, 7), (-55, 0, 15), 3, 8),
        spike("back_spike_tail", (0, -12, 6), (-65, 0, 0), 2, 6),
    ])
    hips = Part("hips", (0, -20, 0), cubes=[Cube((-9, -4, -6), (18, 8, 12), "rock")], children=[torso])
    return Part("body_root", (0, 24, 0), children=[hips, right_leg, mirror(right_leg)])


# ============================================================================== animations
S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


def swap_lr(channels):
    return channels


ANIMS = {
    "IDLE": {"length": 3.2, "loop": True, "bones": {
        "torso": {"rot": kf((0, (0, 0, 0)), (1.6, (2.5, 0, 0)), (3.2, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (1.6, (-3, 4, 0)), (3.2, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (1.6, (5, 0, 0)), (3.2, (0, 0, 0)))},
        "right_arm": {"rot": kf((0, (0, 0, 0)), (1.6, (-3, 0, 3)), (3.2, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (1.6, (-3, 0, -3)), (3.2, (0, 0, 0)))},
        "hips": {"pos": kf((0, (0, 0, 0)), (1.6, (0, -0.4, 0)), (3.2, (0, 0, 0)))},
        "core": {"rot": kf((0, (0, 0, 0)), (3.2, (0, 0, 0)))},
    }},
    # heavy, rolling gait; played with animateWalk (speed follows the real movement)
    "WALK": {"length": 1.6, "loop": True, "bones": {
        "right_leg": {"rot": kf((0, (-24, 0, 0)), (0.4, (0, 0, 0)), (0.8, (24, 0, 0)), (1.2, (0, 0, 0)), (1.6, (-24, 0, 0)))},
        "right_shin": {"rot": kf((0, (6, 0, 0)), (0.4, (0, 0, 0)), (0.8, (6, 0, 0)), (1.0, (38, 0, 0)), (1.2, (28, 0, 0)), (1.4, (12, 0, 0)), (1.6, (6, 0, 0)))},
        "left_leg": {"rot": kf((0, (24, 0, 0)), (0.4, (0, 0, 0)), (0.8, (-24, 0, 0)), (1.2, (0, 0, 0)), (1.6, (24, 0, 0)))},
        "left_shin": {"rot": kf((0, (6, 0, 0)), (0.2, (38, 0, 0)), (0.4, (28, 0, 0)), (0.6, (12, 0, 0)), (0.8, (6, 0, 0)), (1.2, (0, 0, 0)), (1.6, (6, 0, 0)))},
        "right_arm": {"rot": kf((0, (18, 0, 0)), (0.8, (-18, 0, 0)), (1.6, (18, 0, 0)))},
        "left_arm": {"rot": kf((0, (-18, 0, 0)), (0.8, (18, 0, 0)), (1.6, (-18, 0, 0)))},
        "right_forearm": {"rot": kf((0, (-8, 0, 0)), (0.8, (-24, 0, 0)), (1.6, (-8, 0, 0)))},
        "left_forearm": {"rot": kf((0, (-24, 0, 0)), (0.8, (-8, 0, 0)), (1.6, (-24, 0, 0)))},
        "hips": {"pos": kf((0, (0, 0, 0)), (0.2, (0, -1.6, 0)), (0.4, (0, 0, 0)), (0.8, (0, 0, 0)), (1.0, (0, -1.6, 0)), (1.2, (0, 0, 0)), (1.6, (0, 0, 0)))},
        "torso": {"rot": kf((0, (0, -6, 3)), (0.8, (0, 6, -3)), (1.6, (0, -6, 3)))},
        "head": {"rot": kf((0, (0, 4, -3)), (0.8, (0, -4, 3)), (1.6, (0, 4, -3)))},
    }},
    # both fists raised overhead, then brought down like hammers (damage at 0.5 s)
    "ATTACK": {"length": 1.1, "loop": False, "bones": {
        "right_arm": {"rot": kf((0, (0, 0, 0)), (0.35, (-160, 0, -12)), (0.5, (-40, 0, 0)), (0.7, (-34, 0, 0)), (1.1, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.35, (-160, 0, 12)), (0.5, (-40, 0, 0)), (0.7, (-34, 0, 0)), (1.1, (0, 0, 0)))},
        "right_forearm": {"rot": kf((0, (0, 0, 0)), (0.35, (-40, 0, 0)), (0.5, (-5, 0, 0)), (1.1, (0, 0, 0)))},
        "left_forearm": {"rot": kf((0, (0, 0, 0)), (0.35, (-40, 0, 0)), (0.5, (-5, 0, 0)), (1.1, (0, 0, 0)))},
        "torso": {"rot": kf((0, (0, 0, 0)), (0.35, (-18, 0, 0)), (0.5, (26, 0, 0)), (0.7, (24, 0, 0)), (1.1, (0, 0, 0)))},
        "hips": {"pos": kf((0, (0, 0, 0)), (0.35, (0, 1, 0)), (0.5, (0, -2.5, 0)), (0.7, (0, -2.2, 0)), (1.1, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.35, (-25, 0, 0)), (0.5, (12, 0, 0)), (1.1, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.35, (30, 0, 0)), (0.6, (12, 0, 0)), (1.1, (0, 0, 0)))},
    }},
    # roar, rise, and slam both fists into the ground (shockwave at 1.0 s)
    "SHOCKWAVE": {"length": 1.9, "loop": False, "bones": {
        "head": {"rot": kf((0, (0, 0, 0)), (0.3, (-32, 0, 0)), (0.55, (-32, 0, 0)), (0.85, (-15, 0, 0)), (1.0, (20, 0, 0)), (1.3, (15, 0, 0)), (1.9, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.3, (38, 0, 0)), (0.55, (38, 0, 0)), (0.8, (10, 0, 0)), (1.0, (25, 0, 0)), (1.3, (10, 0, 0)), (1.9, (0, 0, 0)))},
        "right_arm": {"rot": kf((0, (0, 0, 0)), (0.3, (-50, 0, 55)), (0.55, (-55, 0, 60)), (0.85, (-170, 0, -5)), (1.0, (-55, 0, 0)), (1.3, (-50, 0, 0)), (1.9, (0, 0, 0)))},
        "left_arm": {"rot": kf((0, (0, 0, 0)), (0.3, (-50, 0, -55)), (0.55, (-55, 0, -60)), (0.85, (-170, 0, 5)), (1.0, (-55, 0, 0)), (1.3, (-50, 0, 0)), (1.9, (0, 0, 0)))},
        "right_forearm": {"rot": kf((0, (0, 0, 0)), (0.3, (-30, 0, 0)), (0.85, (-35, 0, 0)), (1.0, (0, 0, 0)), (1.9, (0, 0, 0)))},
        "left_forearm": {"rot": kf((0, (0, 0, 0)), (0.3, (-30, 0, 0)), (0.85, (-35, 0, 0)), (1.0, (0, 0, 0)), (1.9, (0, 0, 0)))},
        "torso": {"rot": kf((0, (0, 0, 0)), (0.3, (-20, 0, 0)), (0.55, (-22, 0, 0)), (0.85, (-24, 0, 0)), (1.0, (48, 0, 0)), (1.3, (45, 0, 0)), (1.9, (0, 0, 0)))},
        "hips": {"pos": kf((0, (0, 0, 0)), (0.55, (0, 0, 0)), (0.85, (0, 2, 0)), (1.0, (0, -4, 0)), (1.3, (0, -3.5, 0)), (1.9, (0, 0, 0)))},
        "right_leg": {"rot": kf((0, (0, 0, 0)), (0.85, (-8, 0, 0)), (1.0, (-18, 0, 0)), (1.3, (-16, 0, 0)), (1.9, (0, 0, 0)))},
        "left_leg": {"rot": kf((0, (0, 0, 0)), (0.85, (-8, 0, 0)), (1.0, (-18, 0, 0)), (1.3, (-16, 0, 0)), (1.9, (0, 0, 0)))},
        "right_shin": {"rot": kf((0, (0, 0, 0)), (0.85, (10, 0, 0)), (1.0, (22, 0, 0)), (1.3, (20, 0, 0)), (1.9, (0, 0, 0)))},
        "left_shin": {"rot": kf((0, (0, 0, 0)), (0.85, (10, 0, 0)), (1.0, (22, 0, 0)), (1.3, (20, 0, 0)), (1.9, (0, 0, 0)))},
    }},
}

# Seconds into the animation where the blow lands (the entity deals damage at that tick).
IMPACT = {"ATTACK": 0.5, "SHOCKWAVE": 1.0}

# Java body of setupAnim (see build_mobs.py)
SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot += netHeadYaw * DEG * 0.7F;
        this.head.xRot += headPitch * DEG * 0.7F;
        if (!entity.isBusy()) {
            this.animateWalk(WALK, limbSwing, limbSwingAmount, 4.0F, 2.5F);
        }
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.attackState, ATTACK, ageInTicks);
        this.animate(entity.shockwaveState, SHOCKWAVE, ageInTicks);
"""
