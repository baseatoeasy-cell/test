"""The Burrower: a low, broad digging beast of dark plum stone and packed earth. Huge shovel paws tipped with
moon crystal, a stubby snout with a crystal drill-nub, a ridge of glowing shards down its back (the only thing
you see when it swims under the cave floor) and two glowing eyes under a heavy brow.
The mini-Burrower uses the same model, rendered at half size."""
import numpy as np

from modelkit import Cube, Part
from materials import MATERIALS, CRYSTAL_HOT, finish, face_light, smooth_noise, rgb
from ravager import mirror, spike

NAME = "behemoth_burrower"
CLASS = "BehemothBurrower"
TEX_W = 128

STONE_DARK = rgb("1f1624")
STONE = rgb("3a2a44")
STONE_LIGHT = rgb("5d4a6a")
EARTH = rgb("4a3326")
EARTH_LIGHT = rgb("6b4a35")
VEIN = rgb("a34cf0")
EYE = rgb("f4dcff")
EYE_RIM = rgb("b260ff")


def burrow_stone(face, w, h, cube, rng, darker=0.0, earth=0.10, veins=0.02):
    """Chunky plum stone crusted with packed earth, thin glowing violet cracks."""
    n = 0.6 * smooth_noise(rng, h, w, 2.6) + 0.4 * smooth_noise(rng, h, w, 1.2)
    col = STONE_DARK * (1 - n[..., None]) + STONE_LIGHT * n[..., None]
    col = col * 0.6 + STONE * 0.4
    # packed earth: clumps on the lower half of the sides and everywhere underneath
    lower = (np.arange(h) / max(1, h - 1))[:, None] if face not in ("top", "bottom") else np.full((h, 1), 0.5)
    dirt = (rng.random((h, w)) < earth * (0.5 + lower * 1.5)) | ((face == "bottom") & (rng.random((h, w)) < 0.5))
    tone = rng.random((h, w))[..., None]
    col = np.where(dirt[..., None], EARTH * (1 - tone) + EARTH_LIGHT * tone, col)
    col *= face_light(face, h, w)[..., None] * (1.0 - darker)
    if h >= 3 and w >= 3:
        col[0, :] *= 1.15
        col[-1, :] *= 0.7
    glow = np.zeros((h, w))
    if face != "bottom":
        for _ in range(int(veins * w * h / 6 + rng.random())):
            x, y = rng.integers(0, w), rng.integers(0, h)
            for _ in range(rng.integers(2, max(3, (w + h) // 3))):
                if 0 <= x < w and 0 <= y < h:
                    col[y, x] = VEIN * 0.85
                    glow[y, x] = 0.75
                x += rng.choice([-1, 0, 1])
                y += rng.choice([0, 1])
    return finish(col, glow)


def burrow_dark(face, w, h, cube, rng):
    return burrow_stone(face, w, h, cube, rng, darker=0.3, earth=0.05, veins=0.01)


def burrow_belly(face, w, h, cube, rng):
    return burrow_stone(face, w, h, cube, rng, darker=0.1, earth=0.35, veins=0.0)


MATERIALS.update({"burrow_stone": burrow_stone, "burrow_dark": burrow_dark, "burrow_belly": burrow_belly})


def eyes(face, col, glow, w, h):
    if face != "front":
        return
    # two big wide-set glowing eyes (2x2, white-hot centre) under a heavy brow
    for x0 in (0, w - 2):
        for dy in range(2):
            for dx in range(2):
                c = EYE if (dy == 0 and dx == (1 if x0 == 0 else 0)) else EYE_RIM
                col[1 + dy, x0 + dx, :3] = c
                glow[1 + dy, x0 + dx] = [*c, 1.0]
        col[0, max(0, x0 - 1):x0 + 3, :3] *= 0.35
    col[h - 1, :, :3] *= 0.55


def build():
    claws = lambda y, z: [Cube((x, y, z), (1, 1, 4), "claw") for x in (-3, -1, 1, 3)]

    # ---------------- front legs: short, thick, splayed out like a mole's, with broad shovel paws
    fr_paw = Part("front_right_paw", (0, 5, 0), (0, 0, 10), cubes=[
        Cube((-3.5, 0, -3.5), (7, 3, 6), "burrow_stone"),
        *[Cube((x - 0.5, 2, -7.5), (1, 1, 4), "claw") for x in (-3, -1, 1, 3)],
    ])
    front_right = Part("front_right_leg", (-6, 1, -5), (0, 0, -10), cubes=[Cube((-2.5, -2, -2.5), (5, 7, 5), "burrow_stone")],
                       children=[fr_paw, spike("elbow_right", (-2, 1, 1), (40, 0, -40), 1, 3)])

    hr_foot = Part("hind_right_foot", (0, 4, 0), cubes=[Cube((-2, 0, -3), (4, 3, 5), "burrow_stone"),
                                                       *[Cube((x - 0.5, 2, -5), (1, 1, 2), "claw") for x in (-1, 1)]])
    hind_right = Part("hind_right_leg", (-4.5, 2, 6), cubes=[Cube((-2, -1.5, -2), (4, 6, 5), "burrow_stone")], children=[hr_foot])

    # ---------------- head: broad and flat, a crystal drill-horn on the snout, jaws with crystal teeth
    jaw = Part("jaw", (0, 2, -5), cubes=[
        Cube((-3.5, 0, -5), (7, 2, 5), "burrow_dark"),
        Cube((-3, -1, -4.8), (1, 1, 1), "claw"),
        Cube((2, -1, -4.8), (1, 1, 1), "claw"),
        Cube((-1, -1, -4.8), (2, 1, 1), "claw"),
    ])
    head = Part("head", (0, -1, -8), cubes=[
        Cube((-5, -3, -6), (10, 6, 6), "burrow_stone", decal=eyes),
        Cube((-3, 0, -10), (6, 3, 4), "burrow_dark"),
        Cube((-5.5, -4.5, -6.4), (11, 2, 4), "burrow_dark"),
    ], children=[
        jaw,
        spike("nose_drill", (0, 0.5, -9.5), (62, 0, 0), 2, 5),
        spike("brow_right", (-4.5, -3.5, -4), (-35, 0, -35), 2, 4),
        spike("brow_left", (4.5, -3.5, -4), (-35, 0, 35), 2, 4),
    ])

    # ---------------- tail: a stubby club with a shard
    tail = Part("tail", (0, -2, 8), (-15, 0, 0), cubes=[Cube((-1.5, -1.5, 0), (3, 3, 5), "burrow_dark")], children=[
        spike("tail_shard", (0, -1, 4.5), (-60, 0, 0), 2, 4),
    ])

    # ---------------- body: low, wide, armoured back plates, a fan of moon shards along the spine
    ridge = [
        spike("ridge_1", (0, -8.5, -5), (-15, 0, 0), 2, 6),
        spike("ridge_2", (0, -8.8, -1.5), (-25, 0, 0), 3, 10),
        spike("ridge_3", (0, -8.3, 2.5), (-35, 0, 0), 3, 8),
        spike("ridge_4", (0, -7.5, 6), (-48, 0, 0), 2, 6),
        spike("ridge_side_right", (-2.5, -8.2, 0.5), (-28, 0, -25), 2, 5),
        spike("ridge_side_left", (2.5, -8.2, 0.5), (-28, 0, 25), 2, 5),
    ]
    flank = [spike("flank_right_%d" % i, (-7, -3, z), (0, 0, -60), 1, h) for i, (z, h) in enumerate(((-3, 3), (2, 4), (6, 2)))]
    body = Part("body", (0, -9, 0), cubes=[
        Cube((-6.5, -5, -8), (13, 9, 16), "burrow_stone"),
        Cube((-7, -7.5, -7.5), (14, 4, 6), "burrow_dark", inflate=0.2),
        Cube((-6.5, -7, -2), (13, 3, 6), "burrow_dark"),
        Cube((-6, -6.5, 3.5), (12, 3, 5), "burrow_dark"),
        Cube((-5, 3, -6), (10, 2, 12), "burrow_belly"),
    ], children=[head, tail, front_right, mirror(front_right), hind_right, mirror(hind_right),
                 *ridge, *flank, *[mirror(f) for f in flank]])
    return Part("body_root", (0, 24, 0), children=[body])


S, L = "smooth", "linear"


def kf(*frames, interp=S):
    return [(t, v, interp) for t, v in frames]


ANIMS = {
    "IDLE": {"length": 2.0, "loop": True, "bones": {
        "body": {"pos": kf((0, (0, 0, 0)), (1.0, (0, 0.4, 0)), (2.0, (0, 0, 0)))},
        "head": {"rot": kf((0, (0, 0, 0)), (0.9, (-4, 5, 0)), (2.0, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (1.0, (8, 0, 0)), (2.0, (0, 0, 0)))},
        "tail": {"rot": kf((0, (0, -10, 0)), (1.0, (0, 10, 0)), (2.0, (0, -10, 0)))},
    }},
    # fast, low scuttle (front paws reach and pull like a mole)
    "WALK": {"length": 0.5, "loop": True, "bones": {
        "front_right_leg": {"rot": kf((0, (-35, 0, 0)), (0.25, (30, 0, 0)), (0.5, (-35, 0, 0)))},
        "front_left_leg": {"rot": kf((0, (30, 0, 0)), (0.25, (-35, 0, 0)), (0.5, (30, 0, 0)))},
        "hind_right_leg": {"rot": kf((0, (28, 0, 0)), (0.25, (-28, 0, 0)), (0.5, (28, 0, 0)))},
        "hind_left_leg": {"rot": kf((0, (-28, 0, 0)), (0.25, (28, 0, 0)), (0.5, (-28, 0, 0)))},
        "body": {"rot": kf((0, (0, 4, 2)), (0.25, (0, -4, -2)), (0.5, (0, 4, 2)))},
        "tail": {"rot": kf((0, (0, 12, 0)), (0.25, (0, -12, 0)), (0.5, (0, 12, 0)))},
    }},
    # bite + a raking swipe of the right paw (damage at 0.25 s)
    "ATTACK": {"length": 0.5, "loop": False, "bones": {
        "head": {"rot": kf((0, (0, 0, 0)), (0.12, (-25, 0, 0)), (0.25, (15, 0, 0)), (0.5, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.12, (40, 0, 0)), (0.25, (0, 0, 0)), (0.5, (0, 0, 0)))},
        "front_right_leg": {"rot": kf((0, (0, 0, 0)), (0.12, (-80, 0, 15)), (0.25, (20, 0, 0)), (0.5, (0, 0, 0)))},
        "body": {"rot": kf((0, (0, 0, 0)), (0.12, (-8, 0, 0)), (0.25, (6, 0, 0)), (0.5, (0, 0, 0)))},
    }},
    # surprise pounce: crouch, then fly forward with both paws out
    "LEAP": {"length": 0.9, "loop": False, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (0.2, (8, 0, 0)), (0.35, (-22, 0, 0)), (0.7, (10, 0, 0)), (0.9, (0, 0, 0))),
                 "pos": kf((0, (0, 0, 0)), (0.2, (0, -1.5, 0)), (0.35, (0, 0, 0)), (0.9, (0, 0, 0)))},
        "front_right_leg": {"rot": kf((0, (0, 0, 0)), (0.2, (20, 0, 0)), (0.35, (-85, 0, 10)), (0.7, (-60, 0, 10)), (0.9, (0, 0, 0)))},
        "front_left_leg": {"rot": kf((0, (0, 0, 0)), (0.2, (20, 0, 0)), (0.35, (-85, 0, -10)), (0.7, (-60, 0, -10)), (0.9, (0, 0, 0)))},
        "hind_right_leg": {"rot": kf((0, (0, 0, 0)), (0.2, (-20, 0, 0)), (0.35, (55, 0, 0)), (0.9, (0, 0, 0)))},
        "hind_left_leg": {"rot": kf((0, (0, 0, 0)), (0.2, (-20, 0, 0)), (0.35, (55, 0, 0)), (0.9, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (0, 0, 0)), (0.35, (35, 0, 0)), (0.9, (0, 0, 0)))},
    }},
    # diving into the ground: nose down, paws digging frantically
    "BURROW": {"length": 0.8, "loop": False, "bones": {
        "body": {"rot": kf((0, (0, 0, 0)), (0.3, (35, 0, 0)), (0.8, (45, 0, 0))),
                 "pos": kf((0, (0, 0, 0)), (0.3, (0, -3, 0)), (0.8, (0, -12, 0)))},
        "front_right_leg": {"rot": kf((0, (0, 0, 0)), (0.1, (-70, 0, 0)), (0.2, (20, 0, 0)), (0.3, (-70, 0, 0)), (0.4, (20, 0, 0)), (0.8, (-40, 0, 0)))},
        "front_left_leg": {"rot": kf((0, (0, 0, 0)), (0.1, (20, 0, 0)), (0.2, (-70, 0, 0)), (0.3, (20, 0, 0)), (0.4, (-70, 0, 0)), (0.8, (-40, 0, 0)))},
    }},
    # bursting out of the floor
    "EMERGE": {"length": 0.7, "loop": False, "bones": {
        "body": {"rot": kf((0, (-40, 0, 0)), (0.35, (-15, 0, 0)), (0.7, (0, 0, 0))),
                 "pos": kf((0, (0, -10, 0)), (0.35, (0, 1.5, 0)), (0.7, (0, 0, 0)))},
        "front_right_leg": {"rot": kf((0, (-90, 0, 20)), (0.35, (-40, 0, 10)), (0.7, (0, 0, 0)))},
        "front_left_leg": {"rot": kf((0, (-90, 0, -20)), (0.35, (-40, 0, -10)), (0.7, (0, 0, 0)))},
        "head": {"rot": kf((0, (-30, 0, 0)), (0.35, (-20, 0, 0)), (0.7, (0, 0, 0)))},
        "jaw": {"rot": kf((0, (30, 0, 0)), (0.35, (20, 0, 0)), (0.7, (0, 0, 0)))},
    }},
}

SETUP_ANIM = """
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot += netHeadYaw * DEG * 0.7F;
        this.head.xRot += headPitch * DEG * 0.5F;
        if (!entity.leapState.isStarted() && !entity.burrowState.isStarted()) {
            this.animateWalk(WALK, limbSwing, limbSwingAmount, 1.6F, 2.0F);
        }
        this.animate(entity.idleState, IDLE, ageInTicks);
        this.animate(entity.attackState, ATTACK, ageInTicks);
        this.animate(entity.leapState, LEAP, ageInTicks);
        this.animate(entity.burrowState, BURROW, ageInTicks);
        this.animate(entity.emergeState, EMERGE, ageInTicks);
"""
