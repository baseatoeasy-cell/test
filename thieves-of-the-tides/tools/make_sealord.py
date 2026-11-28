"""The Lord of the Seas (Seigneur des Mers): his animations, and the aura's texture.

Since V3 his body is a polygonal mesh built in Blender (tools/blender/sealord_model.py, exported by sealord_export.py);
this script now writes only SeaLordAnims.java (keyframes by bone name, the names of the Blender skeleton) and
textures/entity/sea_lord_aura.png. The cube model below (V1) is kept as the reference the animations were made on:
its bone names, its pivots and the previews.

The V1 description: his own model, about 5.6 blocks tall, with a full skeleton (pelvis, waist,
chest, shoulders, elbows, wrists, knees, ankles, epaulettes, hair and a three-piece beard), a coat whose skirts hang in
six panels of three segments each, his tricorne with the bronze compass rose, and Brise-Horizon, his black sabre with the
turquoise crack (in his hand, and in its scabbard on his left hip).

Writes:
  src/.../client/SeaLordMeshes.java     the mesh (LayerDefinition) and the bone names
  src/.../client/SeaLordAnims.java      the keyframed animations (sampled by SeaLordModel)
  textures/entity/sea_lord.png          the skin, and sea_lord_glow.png (eyes, the sabre's crack: drawn unlit)

    TIDES_PREVIEW=/tmp python3 tools/make_sealord.py      (also renders turnarounds and poses for checking)

Model space as in Minecraft: x to his left, y down, -z in front; the ground is at y = 24; 1 unit = 1/16 block.
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import mobkit  # noqa: E402
from art import ASSETS, ROOT, Scene, box_quads, mix, ramp, rot_x, rot_y, rot_z, shade, translate  # noqa: E402

mobkit.S = 1
mobkit.TEX = 320
TEX = mobkit.TEX
PREV = os.environ.get("TIDES_PREVIEW", "")

# ------------------------------------------------------------------ palette
COAT = (30, 34, 46)          # black with a blue cast
COAT_TEAL = (44, 78, 80)     # sea-worn mottling
LINING = (38, 118, 112)      # turquoise lining
BRONZE = (150, 116, 62)      # aged bronze
BRONZE_DK = (96, 72, 40)
VERDIGRIS = (70, 132, 112)
TROUSERS = (40, 39, 44)
LEATHER = (30, 27, 30)
BELT = (56, 42, 34)
STEEL = (150, 156, 160)
SKIN = (172, 132, 108)
HAIR = (34, 33, 37)
GREY = (116, 116, 122)
FELT = (24, 24, 29)
BLADE = (24, 27, 32)
SEA_GLOW = (96, 255, 228)
EYE = (120, 255, 236)


# ------------------------------------------------------------------ bones and cubes
class Cube(mobkit.Cube):
    """Whole-texel sizes (Minecraft's box UV): a fraction becomes a deformation, the box keeps the size asked for."""

    def __init__(self, name, x, y, z, w, h, d, grow=0.0, mat=None):
        g = grow if isinstance(grow, tuple) else (grow, grow, grow)
        sz, off = [], []
        for a, gg in zip((w, h, d), g):
            n = max(1, int(round(a)))
            sz.append(n)
            off.append((a - n) / 2.0 + gg)
        super().__init__(name, x + (w - sz[0]) / 2.0, y + (h - sz[1]) / 2.0, z + (d - sz[2]) / 2.0, sz[0], sz[1], sz[2], tuple(off), mat=mat)


BONES = []


def bone(name, parent, pivot, rot=(0, 0, 0), cubes=(), absolute=True):
    """pivot: absolute model coordinates (when every parent is at rest unrotated), or relative to the parent's pivot."""
    by = {b.name: b for b in BONES}
    if absolute and parent is not None:
        pa = by[parent].abs
        local = (pivot[0] - pa[0], pivot[1] - pa[1], pivot[2] - pa[2])
        ab = pivot
    elif parent is not None:
        local = pivot
        pa = by[parent].abs
        ab = (pa[0] + pivot[0], pa[1] + pivot[1], pa[2] + pivot[2])
    else:
        local = ab = pivot
    b = mobkit.Part(name, parent, local, rot, list(cubes))
    b.abs = ab
    BONES.append(b)
    return b


def C(name, x, y, z, w, h, d, grow=0.0, mat=None):
    return Cube(name, x, y, z, w, h, d, grow, mat)


def build():
    BONES.clear()
    # ---- pelvis (hips at 38/16 of a block) and the waist
    bone("pelvis", None, (0, -14, 0), cubes=[
        C("hips", -13, -8, -8.5, 26, 10, 17),
        C("belt", -14, -7, -9.5, 28, 3, 19),
        C("buckle", -3, -8.5, -11, 6, 5, 1),
        C("pouch_r", -12, -5, -11, 5, 6, 2),
        C("frog", 13.5, -7, -3, 2, 7, 5),
    ])
    bone("torso", "pelvis", (0, -22, 0), cubes=[
        C("abdomen", -12, -12, -8.5, 24, 12, 17),
        C("vest", -6, -12, -9.3, 12, 12, 1),
    ])
    bone("chest", "torso", (0, -34, 0), cubes=[
        C("chest", -16, -13, -10, 32, 13, 20),
        C("lapel_r", -10, -12.5, -10.9, 5, 11, 1),
        C("lapel_l", 5, -12.5, -10.9, 5, 11, 1),
        C("collar", -10, -18, 3, 20, 6, 7),
        C("collar_r", -11, -17, -6, 2, 5, 9),
        C("collar_l", 9, -17, -6, 2, 5, 9),
        C("buttons", -5, -12, -10.6, 10, 11, 1),
    ])
    bone("baldric", "chest", (2, -5, -10.8), rot=(0, 0, -0.62), absolute=False, cubes=[
        C("strap", -1.5, -13, -0.5, 3, 28, 1),
        C("strap_buckle", -2.5, -2, -1.2, 5, 4, 1),
    ])
    bone("neck", "chest", (0, -47, 0), cubes=[C("neck", -5, -3, -5, 10, 3, 9)])
    bone("head", "neck", (0, -49, 0), cubes=[
        C("head", -7, -13, -7, 14, 13, 14),
        C("brow", -6.5, -10, -8, 13, 2, 1),
        C("nose", -1, -8, -9, 2, 4, 2),
        C("mustache", -5, -4.5, -9.2, 10, 2, 1),
        C("hair_sides", -8.5, -11, -2, 17, 13, 9, mat="hair_sides"),
    ])
    bone("beard", "head", (0, -52, -7), cubes=[C("beard", -7.5, -2, -2.5, 15, 7, 7)])
    bone("beard_mid", "beard", (0, -48, -11.5), cubes=[C("beard_mid", -6.5, 0, -2, 13, 10, 5)])
    bone("beard_tip", "beard_mid", (0, 10, 0.5), absolute=False, cubes=[C("beard_tip", -4.5, 0, -2, 9, 7, 4), C("beard_point", -2.5, 7, -1.5, 5, 4, 3)])
    bone("hair_back", "head", (0, -60, 7), cubes=[C("hair_back", -8, 0, 0, 16, 14, 4)])
    bone("hair_low", "hair_back", (0, 14, 0.5), absolute=False, cubes=[C("hair_low", -7, 0, -0.5, 14, 9, 3)])
    # ---- the tricorne: a crown and three upturned walls meeting at a point in front
    bone("hat", "head", (0, -61, 0), cubes=[
        C("crown", -8, -7, -8, 16, 7, 16),
        C("brim", -11, -1, -5, 22, 1, 14),
        C("brim_front", -5, -1, -11, 10, 1, 6),
    ])
    bone("tri_back", "hat", (0, 0, 9.5), rot=(-0.35, 0, 0), absolute=False, cubes=[C("tri_back", -13.5, -9, -1, 27, 9, 2)])
    bone("tri_left", "hat", (0.6, 0.5, -13.5), rot=(-0.15, -1.02, 0), absolute=False, cubes=[C("tri_left", 0, -9, -1, 26, 9, 2)])
    bone("tri_right", "hat", (-0.6, 0.5, -13.5), rot=(-0.15, 1.02, 0), absolute=False, cubes=[C("tri_right", -26, -9, -1, 26, 9, 2)])
    # ---- arms: shoulder (shrug), upper arm, forearm (elbow), hand (wrist); epaulettes on the shoulders
    for side, sx in (("r", -1), ("l", 1)):
        bone("shoulder_" + side, "chest", (8 * sx, -46, 0))
        bone("arm_" + side, "shoulder_" + side, (17.5 * sx, -44, 0), cubes=[
            C("arm_" + side, -6, -2, -6, 12, 18, 12),
        ])
        bone("epaulette_" + side, "arm_" + side, (17.5 * sx, -44, 0), cubes=[C("epaulette_" + side, -7, -4.5, -6.5, 14, 3, 13)])
        bone("fringe_" + side, "epaulette_" + side, (0, -1.5, 0), absolute=False, cubes=[C("fringe_" + side, -7.5, 0, -7, 15, 5, 14)])
        bone("forearm_" + side, "arm_" + side, (17.5 * sx, -28, 0), cubes=[
            C("forearm_" + side, -5, 0, -5, 10, 15, 10),
            C("cuff_" + side, -6, 6, -6, 12, 7, 12),
        ])
        bone("hand_" + side, "forearm_" + side, (17.5 * sx, -13, 0), cubes=[C("hand_" + side, -4.5, 0, -4, 9, 7 if side == "l" else 8, 8)])
    bone("fingers_l", "hand_l", (0, 7, 0), absolute=False, cubes=[C("fingers_l", -4.5, 0, -3.5, 9, 5, 7)])
    # ---- legs: thigh, shin in the boot (knee), foot (ankle)
    for side, sx in (("r", -1), ("l", 1)):
        bone("thigh_" + side, "pelvis", (7 * sx, -14, 0), cubes=[C("thigh_" + side, -6, 0, -6, 12, 19, 12)])
        bone("shin_" + side, "thigh_" + side, (7 * sx, 5, 0), cubes=[
            C("boot_" + side, -6.5, 0, -6.5, 13, 15, 13),
            C("bootcuff_" + side, -7.5, -2, -7.5, 15, 6, 15),
            C("bootstrap_" + side, -6.5, 8, -6.5, 13, 2, 13, 0.6),
        ])
        bone("foot_" + side, "shin_" + side, (7 * sx, 20, 0), cubes=[
            C("foot_" + side, -6.5, 0, -10, 13, 4, 16.5),
            C("heel_" + side, -6.5, 0, 4.5, 13, 4, 2.5, 0.3),
        ])
    # ---- the coat's skirts: six panels hanging from the belt, each in three segments
    panels = [("front_r", (-8, -21, -10.2), (-0.06, 0, 0.06), "x", 11, (10, 9, 9)), ("front_l", (8, -21, -10.2), (-0.06, 0, -0.06), "x", 11, (10, 9, 9)),
              ("side_r", (-14.8, -21, 0.5), (0, 0, 0.12), "z", 18, (11, 11, 10)), ("side_l", (14.8, -21, 0.5), (0, 0, -0.12), "z", 18, (11, 11, 10)),
              ("back_r", (-7, -21, 10.2), (0.08, 0, 0.05), "x", 14, (12, 12, 11)), ("back_l", (7, -21, 10.2), (0.08, 0, -0.05), "x", 14, (12, 12, 11))]
    for name, piv, rot, axis, width, lengths in panels:
        parent = "pelvis"
        for k, ln in enumerate(lengths):
            bn = "coat_%s_%d" % (name, k)
            if axis == "x":
                cube = C(bn, -width / 2.0, 0, -1, width, ln + 0.5, 2)
            else:
                cube = C(bn, -1, 0, -width / 2.0, 2, ln + 0.5, width)
            if k == 0:
                bone(bn, parent, piv, rot=rot, cubes=[cube])
            else:
                bone(bn, parent, (0, lengths[k - 1], 0), absolute=False, cubes=[cube])
            parent = bn
    # ---- Brise-Horizon in his right fist (grip along z, the blade forward, the edge on the knuckle-bow side: +y)
    hilt = [
        C("grip", -1.5, -1.5, -5, 3, 3, 10),
        C("grip_wrap", -1.5, -1.5, -5, 3, 3, 10, 0.25),
        C("pommel", -2.5, -2.5, 5, 5, 5, 3),
        C("pommel_cap", -1.5, -1.5, 8, 3, 3, 1),
        C("guard", -2, -5, -7.5, 4, 10, 2.5),
        C("q_up1", -1.5, -11, -7, 3, 6, 2),
        C("q_up2", -1.5, -13, -11, 3, 2, 6),
        C("q_up3", -1.5, -12, -12, 3, 3, 2),
        C("q_dn1", -1.5, 5, -7, 3, 6, 2),
        C("q_dn2", -1.5, 10, -7, 3, 2, 10),
        C("q_dn3", -1.5, 7, 1, 3, 4, 2),
    ]
    bone("sabre", "hand_r", (0, 4.5, 0), absolute=False, cubes=hilt)
    bone("rose", "sabre", (0, 0, -8), rot=(0.785, 0, 0), absolute=False, cubes=[C("rose", -2.5, -3.5, -3.5, 5, 7, 7)])
    blade = [("blade0", (0, 0, -7.5), 0.0, (-1, -4, -11.5, 2, 10, 12)),
             ("blade1", (0, 0, -11), -0.09, (-1, -4.5, -11, 2, 11, 11.5)),
             ("blade2", (0, 0, -10.5), -0.13, (-1, -5, -10, 2, 11.5, 10.5)),
             ("blade3", (0, 0, -9.5), -0.2, (-1, -4.5, -8.5, 2, 10, 9)),
             ("blade4", (0, 0, -8), -0.3, (-1, -3.5, -6.5, 2, 7.5, 7)),
             ("blade5", (0, 0, -6), -0.45, (-1, -2.5, -5.5, 2, 4.5, 6))]
    parent = "sabre"
    for name, piv, rx, (x, y, z, w, h, d) in blade:
        cubes = [C(name, x, y, z, w, h, d)]
        if name == "blade2":
            cubes.append(C("spike", -1, -7.5, -6, 2, 3, 3.5))   # the notch and spike on the back
        bone(name, parent, piv, rot=(rx, 0, 0), absolute=False, cubes=cubes)
        parent = name
    # ---- the scabbard on his left hip, the hilt standing out of it (shown while the sabre is put away)
    bone("scabbard", "pelvis", (19, -21, -3), rot=(2.25, 0, -0.18), cubes=[
        C("sheath0", -1.8, -4.5, -13, 3.6, 11, 13),
        C("locket", -2.1, -5, -3, 4.2, 12, 3),
    ])
    bone("sheath1", "scabbard", (0, 0, -12.5), rot=(-0.12, 0, 0), absolute=False, cubes=[C("sheath1", -1.8, -4.5, -12, 3.6, 11, 12.5)])
    bone("sheath2", "sheath1", (0, 0, -11.5), rot=(-0.22, 0, 0), absolute=False, cubes=[C("sheath2", -1.8, -3.5, -11, 3.6, 8.5, 11.5)])
    bone("sheath3", "sheath2", (0, 0, -10.5), rot=(-0.4, 0, 0), absolute=False, cubes=[C("sheath3", -1.8, -2.5, -7, 3.6, 5, 7.5), C("chape", -2.1, -2.8, -8, 4.2, 5.6, 2)])
    bone("hilt_sheathed", "scabbard", (0, 0, 0), absolute=False, cubes=[Cube(c.name + "_s", c.x, c.y, c.z, c.w, c.h, c.d, c.grow) for c in hilt])
    bone("rose_sheathed", "hilt_sheathed", (0, 0, -8), rot=(0.785, 0, 0), absolute=False, cubes=[C("rose_s", -2.5, -3.5, -3.5, 5, 7, 7)])
    return BONES


# ------------------------------------------------------------------ texture packing (whole sheet, shelves)
def pack(parts):
    todo = [c for p in parts for c in p.cubes]
    todo.sort(key=lambda c: -(c.d + c.h))
    x = y = shelf = 0
    for c in todo:
        w, h = max(1, 2 * (c.d + c.w)), max(1, c.d + c.h)
        if x + w > TEX:
            x, y, shelf = 0, y + shelf, 0
        if y + h > TEX:
            raise RuntimeError("texture full at " + c.name)
        c.uv = (x, y)
        x += w
        shelf = max(shelf, h)
    return y + shelf


# ------------------------------------------------------------------ painting
class Painter:
    def __init__(self, parts):
        self.sk = mobkit.Skin(parts)
        self.glow = mobkit.Skin(parts)
        self.eyes = mobkit.Skin(parts)            # the glow without the sabre's crack (its sea effects turned off)
        self.rng = np.random.default_rng(11)

    def n(self, c, amt=5):
        return self.sk.noise(c, amt)

    def faces(self, cube, fn, which=("front", "back", "left", "right", "top", "bottom")):
        if not self.sk.has(cube):
            return
        for name in which:
            fn(self.sk.f(cube, name), name)

    def glowpx(self, cube, face, x, y, c, eyes=False):
        self.glow.f(cube, face).put(x, y, c)
        if eyes:
            self.eyes.f(cube, face).put(x, y, c)


def _h(x, y, s):
    v = (x * 374761393 + y * 668265263 + s * 2147483647) & 0xFFFFFFFF
    v = ((v ^ (v >> 13)) * 1274126177) & 0xFFFFFFFF
    return (v & 0xFFFF) / 65535.0


def coat_px(p, x, y, salt=0):
    """Heavy wool, black-blue: soft blotches (larger than a texel), sea-stained teal here and there, folds running down."""
    b = (_h(x // 3, y // 3, salt) + _h((x + 1) // 4, (y + 2) // 4, salt + 7)) / 2.0
    c = mix(shade(COAT, -0.12), shade(COAT, 0.14), b)
    if _h(x // 2, y // 2, salt + 3) > 0.93:
        c = mix(c, COAT_TEAL, 0.55)
    if (x + salt) % 6 == 0:
        c = shade(c, -0.14)                    # a fold
    return p.n(c, 3)


def trim(f, w=1, c=BRONZE, sides="lrtb"):
    for y in range(f.H):
        for x in range(f.W):
            edge = ("l" in sides and x < w) or ("r" in sides and x >= f.W - w) or ("t" in sides and y < w) or ("b" in sides and y >= f.H - w)
            if edge:
                f.put(x, y, mix(c, VERDIGRIS, 0.35) if (x * 5 + y * 3) % 11 == 0 else (shade(c, 0.12) if (x + y) % 3 == 0 else c))


def paint(parts):
    P = Painter(parts)
    sk = P.sk

    def fill(cube, fn, which=("front", "back", "left", "right", "top", "bottom")):
        P.faces(cube, lambda f, name: f.fill(lambda x, y: fn(x, y, name, f)), which)

    # ---- coat: hips, abdomen, chest, sleeves, skirts
    for k, cube in enumerate(("hips", "abdomen", "chest")):
        fill(cube, lambda x, y, n, f, k=k: coat_px(P, x, y, k))
    # the waistcoat and the open front of the coat
    fill("vest", lambda x, y, n, f: P.n((48, 46, 54), 3) if x not in (0, f.W - 1) else P.n(BRONZE_DK, 4))
    for x0 in (2, 8):
        for y in range(1, 12, 3):
            sk.f("vest", "front").put(x0 + 1, y, BRONZE)
    fill("buttons", lambda x, y, n, f: None)
    P.faces("buttons", lambda f, n: f.clear())
    bf = sk.f("buttons", "front")
    for yy in (1, 4, 7, 10):
        for xx in (0, 9):
            bf.put(xx, yy, shade(BRONZE, 0.15))
    for lap in ("lapel_r", "lapel_l"):
        fill(lap, lambda x, y, n, f: coat_px(P, x, y, 7))
        P.faces(lap, lambda f, n: trim(f, 1, BRONZE, "lr") if n == "front" else None)
    for c in ("collar", "collar_r", "collar_l"):
        fill(c, lambda x, y, n, f: coat_px(P, x, y, 3))
        P.faces(c, lambda f, n: trim(f, 1, BRONZE, "t") if n in ("front", "back", "left", "right") else None)
    # belt, buckle, pouches, the frog of the scabbard
    fill("belt", lambda x, y, n, f: P.n(BELT, 4) if 0 < y < f.H - 1 else P.n(shade(BELT, -0.3), 3))
    fill("buckle", lambda x, y, n, f: (STEEL if (x in (0, f.W - 1) or y in (0, f.H - 1)) else (36, 34, 36)) if n == "front" else P.n(shade(STEEL, -0.2), 3))
    fill("pouch_r", lambda x, y, n, f: P.n((52, 40, 32), 4) if y > 1 else P.n((40, 30, 26), 3))
    fill("frog", lambda x, y, n, f: P.n(BELT, 3))
    fill("strap", lambda x, y, n, f: P.n((58, 44, 34), 4) if 0 < x < f.W - 1 else P.n((38, 28, 22), 3))
    fill("strap_buckle", lambda x, y, n, f: BRONZE if (x in (0, f.W - 1) or y in (0, f.H - 1)) else (40, 34, 30))

    # ---- skirts: the coat outside, the turquoise lining inside, bronze edges, ragged hems
    for name in ("front_r", "front_l", "side_r", "side_l", "back_r", "back_l"):
        side_axis = name.startswith("side")
        for k in range(3):
            cube = "coat_%s_%d" % (name, k)
            outer = ("left" if name.endswith("_l") else "right") if side_axis else ("front" if name.startswith("front") else "back")
            inner = {"left": "right", "right": "left", "front": "back", "back": "front"}[outer]

            def px(x, y, n, f, k=k, outer=outer, inner=inner):
                if n == inner:
                    return P.n(LINING, 6) if (x + y) % 5 else P.n(shade(LINING, -0.15), 4)
                if n in ("top", "bottom"):
                    return P.n(BRONZE_DK, 3)
                return coat_px(P, x, y, k + 5)
            fill(cube, px)
            # bronze edging along the opening (front panels) and the sides
            f = sk.f(cube, outer)
            if name.startswith("front"):
                trim(f, 1, BRONZE, "r" if name.endswith("_r") else "l")
            # ragged hem: points cut into the last segment
            if k == 2:
                for fn in (outer, inner, "left" if not side_axis else "front", "right" if not side_axis else "back"):
                    fc = sk.f(cube, fn)
                    for x in range(fc.W):
                        depth = (2, 5, 1, 4, 0, 3, 6, 2, 4, 1)[(x // 2 + (3 if name.endswith("_l") else 0)) % 10]
                        for y in range(fc.H - depth, fc.H):
                            fc.put(x, y, (0, 0, 0, 0))
                        if depth < fc.H and fn == outer:
                            fc.put(x, fc.H - depth - 1, mix(BRONZE_DK, LINING, 0.3))

    # ---- sleeves, cuffs, epaulettes
    for s in ("r", "l"):
        fill("arm_" + s, lambda x, y, n, f: coat_px(P, x, y, 9) if n != "bottom" else P.n(COAT, 3))
        fill("forearm_" + s, lambda x, y, n, f: coat_px(P, x, y, 10))
        fill("cuff_" + s, lambda x, y, n, f: coat_px(P, x, y, 2))
        P.faces("cuff_" + s, lambda f, n: trim(f, 1, BRONZE, "tb") if n in ("front", "back", "left", "right") else None)
        for n in ("front", "back", "left", "right"):
            f = sk.f("cuff_" + s, n)
            for xx in range(2, f.W - 1, 4):
                f.put(xx, 3, shade(BRONZE, 0.2))            # three buttons on each side of the turned-back cuff
        fill("epaulette_" + s, lambda x, y, n, f: P.n(COAT, 3) if n == "bottom" else (BRONZE if (x in (0, f.W - 1) or y in (0, f.H - 1)) else P.n(mix(BRONZE, BRONZE_DK, 0.5), 5)))

        def fringe(x, y, n, f):
            if n in ("top", "bottom"):
                return (0, 0, 0, 0)
            if x % 2 == 1 and y > 0:
                return (0, 0, 0, 0)
            return shade(BRONZE, 0.1 - 0.05 * y) if y < f.H - 1 else shade(BRONZE, -0.25)
        fill("fringe_" + s, fringe)
        # gloves: black leather, a seam, knuckles
        fill("hand_" + s, lambda x, y, n, f: P.n(LEATHER, 4) if (x + y) % 7 else P.n(shade(LEATHER, 0.25), 3))
    fill("fingers_l", lambda x, y, n, f: P.n(LEATHER, 4) if (x % 2 == 0 or n in ("top", "back")) else P.n(shade(LEATHER, -0.3), 3))

    # ---- trousers, boots
    for s in ("r", "l"):
        fill("thigh_" + s, lambda x, y, n, f: P.n(TROUSERS, 4) if (x * 3 + y) % 9 else P.n(shade(TROUSERS, 0.12), 3))
        fill("boot_" + s, lambda x, y, n, f: P.n(LEATHER, 4) if (y * 5 + x) % 13 else P.n(shade(LEATHER, 0.3), 3))
        fill("bootcuff_" + s, lambda x, y, n, f: P.n(shade(LEATHER, 0.12), 4) if y > 0 else P.n(shade(LEATHER, 0.35), 3))
        fill("bootstrap_" + s, lambda x, y, n, f: P.n(BELT, 3))
        f = sk.f("bootstrap_" + s, "front")
        f.rect(4, 0, 9, f.H, lambda x, y: BRONZE if x in (4, 8) or y in (0, f.H - 1) else (30, 26, 24))
        fill("foot_" + s, lambda x, y, n, f: P.n(LEATHER, 3) if n != "bottom" else (18, 16, 16))
        fill("heel_" + s, lambda x, y, n, f: P.n((22, 20, 20), 2))

    # ---- the face: weathered, stern, the turquoise eyes
    sk_r = ramp(SKIN, 5, 0.45)
    fill("head", lambda x, y, n, f: P.n(SKIN, 3))
    face = sk.f("head", "front")
    face.rect(0, 0, 14, 3, lambda x, y: P.n(HAIR, 3))                     # hair line under the hat
    for y in range(3, 13):
        face.put(0, y, P.n(HAIR, 3))
        face.put(13, y, P.n(HAIR, 3))
    face.rect(1, 3, 13, 4, lambda x, y: shade(SKIN, -0.18) if x % 3 else shade(SKIN, -0.28))   # furrowed forehead
    for (ex, ey) in ((3, 5), (9, 5)):
        face.rect(ex - 1, ey - 1, ex + 3, ey, shade(SKIN, -0.4))           # deep sockets
        face.put(ex, ey, (20, 40, 44))
        face.put(ex + 1, ey, EYE)
        P.glowpx("head", "front", ex + 1, ey, EYE, True)
        P.glowpx("head", "front", ex, ey, (40, 150, 140), True)
        face.put(ex - 1, ey + 1, shade(SKIN, -0.3))                        # crow's feet
        face.put(ex + 2, ey + 1, shade(SKIN, -0.3))
    face.rect(1, 7, 13, 13, lambda x, y: P.n(mix(HAIR, GREY, 0.25 if (x + y) % 3 else 0.55), 4))   # the beard covers the jaw
    face.rect(5, 6, 9, 7, shade(SKIN, -0.1))
    for side in ("left", "right"):
        f = sk.f("head", side)
        f.rect(0, 0, 14, 4, lambda x, y: P.n(HAIR, 3))
        f.rect(0, 4, 14, 13, lambda x, y: P.n(mix(HAIR, GREY, 0.3 if (x * 2 + y) % 5 else 0.6), 4) if x < 7 or y > 8 else P.n(SKIN, 3))
        f.rect(8, 6, 10, 9, shade(SKIN, -0.2))                               # ear
    fill("brow", lambda x, y, n, f: P.n(mix(HAIR, GREY, 0.35), 3) if n == "front" and x not in (6,) else P.n(shade(SKIN, -0.2), 3))
    bf = sk.f("brow", "front")
    for x in range(13):
        bf.put(x, 0 if x in (0, 1, 2, 10, 11, 12) else 1, P.n(mix(HAIR, GREY, 0.4), 3))    # a scowl: brows lowered in the middle
    fill("nose", lambda x, y, n, f: P.n(shade(SKIN, -0.05 if n != "bottom" else -0.3), 3))
    sk.f("nose", "front").put(0, 3, shade(SKIN, -0.35))
    sk.f("nose", "front").put(1, 3, shade(SKIN, -0.35))
    for c in ("mustache", "beard", "beard_mid", "beard_tip", "beard_point"):
        fill(c, lambda x, y, n, f, c=c: P.n(mix(HAIR, GREY, 0.75), 5) if (x % 3 == 1 and (y + x) % 4) else P.n(mix(HAIR, GREY, 0.3 if (x + y) % 2 else 0.15), 4))
    # the mouth: a hard line in the beard
    sk.f("beard", "front").rect(4, 2, 11, 3, (22, 18, 20))
    for c in ("hair_back", "hair_low"):
        fill(c, lambda x, y, n, f: P.n(HAIR, 4) if (x // 2 + y // 4) % 4 else P.n(mix(HAIR, GREY, 0.5), 4))
    for c in ("hair_low",):
        for n in ("front", "back", "left", "right"):
            f = sk.f(c, n)
            for x in range(f.W):
                for y in range(f.H - (x * 7) % 4, f.H):
                    f.put(x, y, (0, 0, 0, 0))
    # side hair: only the outer locks show (the box overlaps the head)
    for n in ("front", "back", "top", "bottom"):
        sk.f("hair_sides", n).clear()
    for n in ("left", "right"):
        f = sk.f("hair_sides", n)
        f.fill(lambda x, y: P.n(HAIR, 4) if (x + y // 3) % 4 else P.n(mix(HAIR, GREY, 0.45), 4))
    for n in ("front",):
        f = sk.f("hair_sides", n)
        for y in range(f.H):
            for x in (0, 1, f.W - 2, f.W - 1):
                f.put(x, y, P.n(HAIR, 4))

    # ---- the tricorne: black felt, bronze piping, the compass rose on the left wing
    for c in ("crown", "brim", "brim_front", "tri_back", "tri_left", "tri_right"):
        fill(c, lambda x, y, n, f: P.n(FELT, 3) if (x + y) % 9 else P.n(shade(FELT, 0.2), 2))
    for c in ("tri_back", "tri_left", "tri_right"):
        P.faces(c, lambda f, n: trim(f, 1, BRONZE, "t") if n in ("front", "back") else None)
        P.faces(c, lambda f, n: f.fill(BRONZE) if n == "top" else None)
    for n in ("front", "back"):
        f = sk.f("tri_left", n)
        cx = 4 if n == "front" else f.W - 5
        rose(f, cx, 3)
    # ---- Brise-Horizon
    paint_sabre(P, "")
    paint_sabre(P, "_s")
    for c in ("sheath0", "sheath1", "sheath2", "sheath3"):
        fill(c, lambda x, y, n, f: P.n((22, 20, 24), 3) if (x + y) % 11 else P.n((40, 36, 40), 3))
    for c in ("locket", "chape"):
        fill(c, lambda x, y, n, f: BRONZE if (x + y) % 4 else shade(BRONZE, -0.2))
    img = sk.finish()
    P.glow_eyes = P.eyes.img
    return img, (P.glow.img, P.eyes.img)


def rose(f, cx, cy):
    """A bronze compass rose of four points on a face."""
    for d in range(0, 4):
        for (dx, dy) in ((d, 0), (-d, 0), (0, d), (0, -d)):
            f.put(cx + dx, cy + dy, shade(BRONZE, 0.25 - 0.08 * d))
    for (dx, dy) in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        f.put(cx + dx, cy + dy, BRONZE_DK)


def paint_sabre(P, sfx):
    sk = P.sk

    def fill(cube, fn):
        P.faces(cube + sfx, lambda f, name: f.fill(lambda x, y: fn(x, y, name, f)))
    # hilt: black wrapped grip, bronze guard, quillons and pommel with verdigris
    fill("grip", lambda x, y, n, f: P.n((26, 24, 26), 3))
    fill("grip_wrap", lambda x, y, n, f: (0, 0, 0, 0) if (n in ("front", "back") or (x + y) % 3) else P.n((44, 40, 44), 3))
    for c in ("pommel", "pommel_cap", "guard", "q_up1", "q_up2", "q_up3", "q_dn1", "q_dn2", "q_dn3"):
        fill(c, lambda x, y, n, f: mix(BRONZE, VERDIGRIS, 0.4) if (x * 5 + y * 3) % 13 == 0 else (shade(BRONZE, 0.15) if (x + y) % 4 == 0 else BRONZE))
    rc = "rose" if sfx == "" else "rose_s"
    P.faces(rc, lambda f, n: f.fill(lambda x, y: BRONZE if (x in (0, f.W - 1) or y in (0, f.H - 1)) else BRONZE_DK))
    for n in ("left", "right"):
        f = sk.f(rc, n)
        rose(f, f.W // 2, f.H // 2)
    if sfx:
        return
    # the blade: black steel, the turquoise of the deep sea rising from the edge (+y), a bright edge, the glowing crack
    for i in range(6):
        cube = "blade%d" % i

        def px(x, y, n, f, i=i):
            if n == "top":                                   # the spine
                return P.n((52, 56, 62), 3)
            if n == "bottom":                                # the edge
                return P.n(STEEL, 4)
            if n in ("front", "back"):
                return P.n(BLADE, 3)
            t = y / max(1, f.H - 1)                          # 0 at the spine, 1 at the edge
            if y == f.H - 1:
                return P.n(shade(STEEL, -0.15), 3)
            base = mix(BLADE, (30, 96, 92), max(0.0, t - 0.45) * 1.4)
            if (x * 3 + y * 7 + i) % 17 == 0:
                base = mix(base, (60, 150, 140), 0.5)
            return P.n(base, 4)
        fill(cube, px)
        # the crack: a jagged line along the flat, near the guard, fading towards the middle of the blade
        if i <= 2:
            for n in ("left", "right"):
                f = sk.f(cube, n)
                y = 3 + i
                for x in range(f.W):
                    if (x + i * 5) % 5 == 0:
                        y += 1 if (x // 5 + i) % 2 else -1
                    y = max(2, min(f.H - 4, y))
                    c = SEA_GLOW if i < 2 or x < f.W // 2 else mix(SEA_GLOW, BLADE, 0.4)
                    f.put(x, y, c)
                    P.glowpx(cube, n, x, y, c)
                    if (x * 7 + i) % 9 == 0:
                        f.put(x, y + 1, c)
                        P.glowpx(cube, n, x, y + 1, c)
    P.faces("spike", lambda f, n: f.fill(lambda x, y: P.n((48, 52, 58), 3)))


# ------------------------------------------------------------------ animations
# Each animation: length in ticks, loop, channels {bone: [(t, (rx, ry, rz))]} added to the rest pose, and offsets
# {bone: [(t, (dx, dy, dz))]} (the pelvis drops for a crouch or a kneel). Between keys: smoothstep.
B = math.pi


def stance():
    """His guard with the sabre drawn (V4.3): bladed, right foot forward, knees bent, the sabre low and forward on his
    right, the point towards the foe; the left arm close to his side, the hand relaxed by the hip (no arms held out)."""
    return {
        "pelvis": (0.0, 0.12, 0.0), "torso": (0.06, 0.1, 0.0), "chest": (0.06, 0.08, 0.0), "head": (-0.08, -0.2, 0.0),
        "thigh_r": (-0.38, 0.12, 0.08), "shin_r": (0.45, 0, 0), "foot_r": (-0.07, 0, 0),
        "thigh_l": (0.14, -0.1, -0.1), "shin_l": (0.34, 0, 0), "foot_l": (-0.44, 0, 0),
        "arm_r": (-0.42, 0.08, 0.1), "forearm_r": (-0.55, 0, 0), "hand_r": (0.4, 0, 0),
        "arm_l": (-0.12, -0.05, -0.08), "forearm_l": (-0.4, 0, 0), "hand_l": (0.1, 0, 0.05), "fingers_l": (0.3, 0, 0),
    }


def P(base=None, **bones):
    """A pose: the guard (or `base`) with some bones changed."""
    out = dict(base if base is not None else stance())
    out.update(bones)
    return out


def drop(y):
    return {"pelvis": (0, y, 0)}


ANIMS = {}


def anim(name, length, loop, keys, offs=None):
    ANIMS[name] = {"length": length, "loop": loop, "keys": keys, "offs": offs or {}}


def poses_to_keys(timeline):
    """[(t, {bone: rot})] -> {bone: [(t, rot)]}, with every bone present in every key (missing = zero)."""
    bones = sorted({b for _, p in timeline for b in p})
    return {b: [(t, p.get(b, (0, 0, 0))) for t, p in timeline] for b in bones}


# the legs of the Blender skeleton, in his side plane (forward, down), blocks: hip to knee, knee to ankle, and the
# ankle's height over the sole; the rest pose's own thigh angle (forward) and knee bend
LEG_L1, LEG_L2, ANKLE_H = math.hypot(0.03, 1.08), math.hypot(0.05, 0.94), 0.38
LEG_REST_THIGH, LEG_REST_BEND = math.atan2(0.03, 1.08), math.atan2(0.03, 1.08) + math.atan2(0.05, 0.94)
HIP_H = 2.4


def gait(stride, beta, front, lift, leg, arm, elbow, lean, twist, sway, length=40, step=4, leg_step=2):
    """A walk or run cycle (V4.2b). The feet are placed, the legs follow (two-bone IK in his side plane):
    - each foot is on the ground for `beta` of the cycle and moves back under him exactly as fast as he goes
      (`stride` blocks a cycle, the distance Java's clock uses), from `front` ahead of the hip to stride*beta - front
      behind: the foot never slides;
    - at the end of its stance the heel rises (the foot rolls onto its toes), then it swings forward, lifted by `lift`,
      toes up for the next heel strike;
    - the hips ride as high as the standing leg(s) allow with the knee nearly straight (`leg` = that leg's length);
      when no foot is down (a run) they follow a small arc.
    Phase: the right heel strikes at 0. Upper body from smooth curves (arms opposite the legs, a little late)."""
    D = stride * beta
    n = length * 8                                           # fine samples for the hips
    def foot(psi):
        """(forward of the hip, ankle height, pitch: + toes down, on the ground?) at the foot's own phase psi."""
        psi %= 1.0
        if psi < beta:
            u = psi / beta
            f = front - D * u
            roll = smooth(max(0.0, (u - 0.6) / 0.4))
            rise = 0.22 * roll                               # the heel lifts, the foot turns about its toes
            up = 0.25 * (1.0 - smooth(min(1.0, u / 0.12)))   # just landed on the heel, toes up: it turns about the heel
            pitch = math.asin(min(0.9, rise / 0.62)) - up
            return f, ANKLE_H + rise + 0.28 * math.sin(up), pitch, True
        s_ = (psi - beta) / (1.0 - beta)
        v = -D / beta * (1.0 - beta)                         # the stance's speed, in this swing's own time
        h00, h10, h01, h11 = 2 * s_ ** 3 - 3 * s_ ** 2 + 1, s_ ** 3 - 2 * s_ ** 2 + s_, -2 * s_ ** 3 + 3 * s_ ** 2, s_ ** 3 - s_ ** 2
        f = h00 * (front - D) + h10 * v + h01 * front + h11 * v
        p0 = math.asin(0.22 / 0.62)
        pitch = p0 * (1.0 - smooth(s_)) - 0.25 * smooth(s_)
        a = ANKLE_H + 0.22 * (1.0 - s_) ** 2 + lift * math.sin(math.pi * s_) + 0.28 * math.sin(0.25 * smooth(s_))
        return f, a, pitch, False
    reach = LEG_L1 + LEG_L2 - 0.004
    hip = []
    for i in range(n):
        psi = i / n
        hs = []
        for ph in (psi, psi + 0.5):
            f, a, _, down = foot(ph)
            if down:
                hs.append(a + math.sqrt(max(0.0, leg * leg - f * f)))
        hip.append(min(hs) if hs else None)
    # flight (a run): an arc from take-off to landing
    for i in range(n):
        if hip[i] is None:
            j0 = i
            while hip[(j0 - 1) % n] is None:
                j0 -= 1
            j1 = i
            while hip[j1 % n] is None:
                j1 += 1
            h0, h1 = hip[(j0 - 1) % n], hip[j1 % n]
            u = (i - j0 + 1) / (j1 - j0 + 1)
            hip[i] = h0 + (h1 - h0) * u + 0.1 * math.sin(math.pi * u)
    # soften the corners where one standing leg takes over from the other, never above what the legs reach
    soft = []
    for i in range(n):
        w = [hip[(i + k) % n] for k in range(-6, 7)]
        soft.append(min(sum(w) / len(w), hip[i] + 0.004))
    hip = [min(soft[i], HIP_H + 0.02) for i in range(n)]

    def legs(psi, h):
        out = []
        for ph in (psi, psi + 0.5):
            f, a, pitch, _ = foot(ph)
            dn = h - a
            r = min(reach, math.hypot(f, dn))
            cos_k = (LEG_L1 ** 2 + LEG_L2 ** 2 - r * r) / (2 * LEG_L1 * LEG_L2)
            bend = math.pi - math.acos(max(-1.0, min(1.0, cos_k)))
            alpha = math.acos(max(-1.0, min(1.0, (LEG_L1 ** 2 + r * r - LEG_L2 ** 2) / (2 * LEG_L1 * r))))
            thigh = math.atan2(f, dn) + alpha                 # forward of straight down
            th = -(thigh - LEG_REST_THIGH)                   # Minecraft: - is forward
            sh = bend - LEG_REST_BEND
            out.append((th, sh, -(th + sh) + pitch))
        return out
    lk = {}
    for t in range(0, length + 1, leg_step):
        psi = (t / length) % 1.0
        h = hip[int(round(psi * n)) % n]
        (thr, shr, ftr), (thl, shl, ftl) = legs(psi, h)
        lk[t] = {"thigh_r": (thr, 0, 0.03), "thigh_l": (thl, 0, -0.03), "shin_r": (shr, 0, 0), "shin_l": (shl, 0, 0),
                 "foot_r": (ftr, 0, 0), "foot_l": (ftl, 0, 0)}
    timeline = []
    for t in range(0, length + 1, step):
        ph = 2 * math.pi * t / length + math.pi / 2              # the right thigh furthest forward at pi/2
        sw = math.sin(ph - 0.3)
        el = math.sin(ph - 0.75)
        timeline.append((t, {
            "arm_r": (arm * sw, 0, 0.03), "arm_l": (-arm * sw, 0, -0.03),
            "forearm_r": (-(elbow + 0.22 * (0.5 - 0.5 * el)), 0, 0), "forearm_l": (-(elbow + 0.22 * (0.5 + 0.5 * el)), 0, 0),
            "hand_r": (0.08 * math.sin(ph - 1.1), 0, 0), "hand_l": (-0.08 * math.sin(ph - 1.1), 0, 0),
            "fingers_l": (0.6, 0, 0),
            "pelvis": (0, twist * math.sin(ph), 0),
            "torso": (lean, -twist * 0.7 * math.sin(ph - 0.15), 0),
            "chest": (lean * 0.5 + 0.012 * math.cos(2 * ph), -twist * 0.6 * math.sin(ph - 0.3), 0),
            "head": (-lean * 0.8 - 0.012 * math.cos(2 * ph), twist * 0.35 * math.sin(ph), 0),
        }))
    keys = poses_to_keys(timeline)
    keys.update(poses_to_keys(sorted(lk.items())))
    offs = []
    for t in range(0, length + 1, leg_step):
        psi = (t / length) % 1.0
        h = hip[int(round(psi * n)) % n]
        ph = 2 * math.pi * psi + math.pi / 2
        offs.append((t, (sway * math.cos(ph), (HIP_H - h) * 16.0, 0)))   # Minecraft y is down, in sixteenths
    return keys, {"pelvis": offs}


def build_anims():
    ANIMS.clear()
    rest_arms = {"arm_r": (0.04, 0, 0.04), "arm_l": (0.04, 0, -0.04), "forearm_r": (-0.18, 0, 0), "forearm_l": (-0.2, 0, 0),
                 "fingers_l": (0.6, 0, 0), "thigh_r": (0, 0, 0.03), "thigh_l": (0, 0, -0.03)}
    # idle: still, heavy breathing, a slow look about (the breath itself is added on top in Java, on the chest)
    idle0 = dict(rest_arms)
    idle1 = dict(rest_arms, **{"chest": (-0.025, 0, 0), "arm_r": (0.02, 0, 0.06), "arm_l": (0.02, 0, -0.06), "head": (0.04, 0.0, 0.0),
                                "shoulder_r": (0, 0, -0.03), "shoulder_l": (0, 0, 0.03)})
    anim("idle", 80, True, poses_to_keys([(0, idle0), (40, idle1), (80, idle0)]))
    # walk (V4.2): one cycle = 40 ticks of the clock (Java drives it with the distance walked), from smooth curves
    # sampled every 4 ticks and played back with smooth tangents (sample(): loops never stop at a key). Each part
    # follows the one that drives it a little late (thigh, then shin and foot; shoulder, then elbow, then wrist;
    # hips, then waist, then chest), the body rises over the standing leg and dips as the heel strikes, the weight
    # shifts over the standing foot, the arms swing close to the body.
    kw, ow = gait(stride=3.4, beta=0.5, front=0.65, lift=0.3, leg=2.015, arm=0.32, elbow=0.18, lean=0.05, twist=0.07, sway=0.5)
    anim("walk", 40, True, kw, ow)
    kr, orr = gait(stride=5.0, beta=0.36, front=0.8, lift=0.6, leg=1.86, arm=0.7, elbow=0.9, lean=0.2, twist=0.13, sway=0.35)
    anim("run", 40, True, kr, orr)
    # combat idle: the guard, breathing, the blade's point stirring a little (loops, smooth)
    s0 = stance()
    s1 = P(chest=(0.09, 0.08, 0.0), arm_r=(-0.46, 0.12, 0.1), hand_r=(0.44, 0.05, 0.0), arm_l=(-0.1, -0.05, -0.1))
    s2 = P(chest=(0.07, 0.06, 0.0), arm_r=(-0.4, 0.04, 0.1), hand_r=(0.36, -0.05, 0.0))
    anim("stance", 60, True, poses_to_keys([(0, s0), (20, s1), (40, s2), (60, s0)]),
         {"pelvis": [(0, (0, 1.5, 0)), (20, (0, 2.0, 0)), (40, (0, 1.7, 0)), (60, (0, 1.5, 0))]})
    # draw: the right hand crosses to the hilt on the left hip, pulls the blade out up and across, and down into guard.
    # The sabre leaves the scabbard at tick 9 (SeaLordModel shows it in the hand from then on).
    reach = dict(rest_arms, **{"torso": (0.08, 0.35, 0), "chest": (0.05, 0.25, 0), "head": (0.1, -0.3, 0),
                               "arm_r": (-0.45, 0.1, -0.85), "forearm_r": (-0.95, 0, 0), "hand_r": (0.9, 0, 0.3),
                               "arm_l": (0.25, 0, -0.2)})
    pull = dict(rest_arms, **{"torso": (-0.06, -0.25, 0), "chest": (-0.08, -0.2, 0), "head": (-0.12, -0.15, 0),
                              "arm_r": (-2.25, -0.35, -0.2), "forearm_r": (-0.35, 0, 0), "hand_r": (0.2, 0, 0.3),
                              "arm_l": (-0.2, 0, -0.2)})
    anim("draw", 26, False, poses_to_keys([(0, rest_arms), (8, reach), (10, reach), (16, pull), (26, stance())]),
         {"pelvis": [(0, (0, 0, 0)), (10, (0, 0.5, 0)), (16, (0, 0, 0)), (26, (0, 1.5, 0))]})
    anim("sheathe", 26, False, poses_to_keys([(0, stance()), (10, pull), (17, reach), (20, reach), (26, rest_arms)]),
         {"pelvis": [(0, (0, 1.5, 0)), (10, (0, 0, 0)), (20, (0, 0.5, 0)), (26, (0, 0, 0))]})

    # ---- the swordmaster (V4.3). The cuts chain: each one starts where the one before ended, and ends on its
    # follow-through (SeaLordModel fades into the next action, or back into the guard when the chain stops).
    # Their keys are shared below so the ends meet.
    blade = (1.3, -1.45, 0)                              # the hand turned so the sabre lies along the forearm
    wind_r = P(pelvis=(0, 0.3, 0), torso=(0.0, 0.5, 0), chest=(-0.05, 0.35, 0), head=(-0.05, -0.5, 0),
               arm_r=(-1.25, 1.05, 0.25), forearm_r=(-0.35, 0, 0), hand_r=blade, arm_l=(-0.35, -0.3, -0.15))
    cut_l = P(pelvis=(0, -0.3, 0), torso=(0.12, -0.55, 0), chest=(0.1, -0.4, 0), head=(0.05, 0.55, 0),
              arm_r=(-1.5, -0.55, 0.0), forearm_r=(-0.05, 0, 0), hand_r=(1.35, -1.45, 0),
              arm_l=(-0.2, 0.1, -0.35), thigh_r=(-0.6, 0.0, 0.1), shin_r=(0.7, 0, 0))
    low_l = P(pelvis=(0, -0.35, 0), torso=(0.2, -0.6, 0), chest=(0.15, -0.4, 0), head=(0.0, 0.55, 0),
              arm_r=(-0.6, -0.8, -0.4), forearm_r=(-0.55, 0, 0), hand_r=(1.2, -1.2, 0), arm_l=(-0.25, 0.2, -0.3),
              thigh_r=(-0.6, 0.0, 0.1), shin_r=(0.75, 0, 0))
    high_r = P(pelvis=(0, 0.35, 0), torso=(-0.12, 0.5, 0), chest=(-0.1, 0.32, 0), head=(-0.1, -0.45, 0),
               arm_r=(-2.45, 0.6, 0.45), forearm_r=(-0.15, 0, 0), hand_r=(1.0, -1.2, 0), arm_l=(-0.3, -0.3, -0.3))
    top_r = P(high_r, arm_r=(-2.7, 0.75, 0.55), forearm_r=(-0.5, 0, 0), hand_r=(0.9, -1.0, 0), torso=(-0.15, 0.55, 0))
    diag_l = P(pelvis=(0, -0.25, 0), torso=(0.3, -0.35, 0), chest=(0.2, -0.25, 0), head=(-0.1, 0.35, 0),
               arm_r=(-0.7, -0.6, -0.25), forearm_r=(-0.25, 0, 0), hand_r=(1.1, -1.3, 0), arm_l=(-0.1, 0.1, -0.25),
               thigh_r=(-0.7, 0.05, 0.1), shin_r=(0.85, 0, 0), thigh_l=(0.3, -0.05, -0.1), shin_l=(0.5, 0, 0))
    # 1. the horizontal cut, from his right to his left (hit at 8)
    anim("attack1", 16, False, poses_to_keys([(0, stance()), (5, wind_r), (8, cut_l), (11, low_l), (16, low_l)]),
         {"pelvis": [(0, (0, 1.5, 0)), (5, (0, 1.0, 0)), (8, (0, 3.0, 0)), (16, (0, 2.5, 0))]})
    # 3. the overhead, both hands, the whole weight into it (hit at 13): the finisher, ending in the guard
    up = P(torso=(-0.18, 0.1, 0), chest=(-0.18, 0.05, 0), head=(-0.15, -0.1, 0),
           arm_r=(-2.95, -0.25, 0.15), forearm_r=(-0.6, 0, 0), hand_r=(-0.4, 0, 0),
           arm_l=(-2.6, 0.45, -0.15), forearm_l=(-0.8, 0, 0), fingers_l=(1.1, 0, 0))
    down = P(torso=(0.42, 0.05, 0), chest=(0.3, 0, 0), head=(-0.25, 0, 0),
             arm_r=(-0.75, -0.2, 0.1), forearm_r=(-0.1, 0, 0), hand_r=(0.45, 0, 0),
             arm_l=(-0.65, 0.5, -0.05), forearm_l=(-0.35, 0, 0), fingers_l=(1.1, 0, 0),
             thigh_r=(-0.75, 0.15, 0.12), shin_r=(0.95, 0, 0), thigh_l=(0.3, 0, -0.18), shin_l=(0.55, 0, 0))
    anim("attack2", 28, False, poses_to_keys([(0, top_r), (8, up), (13, down), (18, down), (28, stance())]),
         {"pelvis": [(0, (0, 0.5, 0)), (8, (0, -1.0, 0)), (13, (0, 5.0, 0)), (18, (0, 5.0, 0)), (28, (0, 1.5, 0))]})
    # 2. the rising backhand, from low on his left to high on his right (hit at 6)
    anim("attack3", 14, False, poses_to_keys([(0, low_l), (6, high_r), (9, top_r), (14, top_r)]),
         {"pelvis": [(0, (0, 2.5, 0)), (6, (0, 0.0, 0)), (14, (0, 0.5, 0))]})
    # hurt: a jolt back, the head snapping, the left hand coming up (added on top of whatever he is doing)
    jolt = {"torso": (-0.16, 0.08, 0.04), "chest": (-0.12, 0, 0), "head": (-0.3, 0.1, 0), "arm_l": (-0.5, 0, -0.3), "shoulder_r": (0, 0, -0.08)}
    anim("hurt", 10, False, poses_to_keys([(0, {}), (3, jolt), (10, {})]))
    # death: he staggers, drops to one knee planting the sabre, bows his head, slumps (60 ticks; the mist takes him)
    stagger = dict(stance(), **{"torso": (-0.25, 0.15, 0.08), "chest": (-0.2, 0, 0), "head": (-0.35, 0.2, 0), "arm_l": (-0.3, 0.2, -0.6)})
    kneel = {"pelvis": (0.05, 0, 0), "torso": (0.32, 0, 0), "chest": (0.12, 0, 0), "head": (0.45, 0, 0),
             "thigh_r": (0.05, 0, 0.08), "shin_r": (1.5, 0, 0), "foot_r": (0.5, 0, 0),
             "thigh_l": (-1.45, 0, -0.1), "shin_l": (1.45, 0, 0), "foot_l": (0.0, 0, 0),
             "arm_r": (-0.95, -0.15, 0.2), "forearm_r": (0.1, 0, 0), "hand_r": (0.95, 0, 0),
             "arm_l": (-0.6, 0.2, -0.2), "forearm_l": (-0.6, 0, 0), "fingers_l": (0.9, 0, 0)}
    slump = dict(kneel, **{"torso": (0.55, 0, 0.05), "chest": (0.2, 0, 0), "head": (0.6, 0.1, 0), "arm_l": (0.2, 0, -0.15), "forearm_l": (-0.1, 0, 0)})
    anim("death", 60, False, poses_to_keys([(0, {}), (8, stagger), (22, kneel), (40, kneel), (52, slump), (60, slump)]),
         {"pelvis": [(0, (0, 0, 0)), (8, (0, 1, 2)), (22, (0, 16.5, 0)), (40, (0, 16.5, 0)), (60, (0, 17.5, 0))]})

    # ---- V4.3: the swordmaster's other moves (numbers after death: SeaLordAnims keeps the order)
    # 4. the diagonal down, from high on his right to low on his left (hit at 6): links the rise back to the cut
    anim("cut_diag", 14, False, poses_to_keys([(0, top_r), (6, diag_l), (9, low_l), (14, low_l)]),
         {"pelvis": [(0, (0, 0.5, 0)), (6, (0, 3.5, 0)), (14, (0, 2.5, 0))]})
    # 5. the lunge: drawn back, then a long thrust, the whole body behind the point (he covers 4 to 5 blocks
    # between 6 and 11, the server moves him); hit at 10; then back into the guard
    coil = P(pelvis=(0, 0.25, 0), torso=(0.05, 0.4, 0), chest=(0.0, 0.3, 0), head=(-0.05, -0.4, 0),
             arm_r=(-0.35, 0.9, 0.35), forearm_r=(-1.3, 0, 0), hand_r=(1.4, -1.5, 0), arm_l=(-0.9, 0.2, -0.3), forearm_l=(-0.3, 0, 0),
             thigh_r=(-0.2, 0.1, 0.05), shin_r=(0.9, 0, 0), thigh_l=(0.4, -0.1, -0.1), shin_l=(0.9, 0, 0))
    thrust = P(pelvis=(0, -0.2, 0), torso=(0.35, -0.2, 0), chest=(0.15, -0.15, 0), head=(-0.35, 0.3, 0),
               arm_r=(-1.6, 0.0, 0.0), forearm_r=(0.0, 0, 0), hand_r=(1.55, -1.5, 0), arm_l=(0.7, -0.1, -0.35), forearm_l=(-0.1, 0, 0),
               thigh_r=(-1.05, 0.0, 0.05), shin_r=(1.0, 0, 0), foot_r=(0.1, 0, 0), thigh_l=(0.75, 0, -0.05), shin_l=(0.15, 0, 0), foot_l=(-0.6, 0, 0))
    anim("lunge", 24, False, poses_to_keys([(0, stance()), (6, coil), (10, thrust), (14, thrust), (24, stance())]),
         {"pelvis": [(0, (0, 1.5, 0)), (6, (0, 3.5, 0)), (10, (0, 7.0, 0)), (14, (0, 7.0, 0)), (24, (0, 1.5, 0))]})
    # 6. the whirlwind: the blade out flat, a whole turn on his feet (hit all round at 11), then the guard
    spin0 = P(wind_r, pelvis=(0, 0.6, 0), arm_r=(-1.45, 0.9, 0.35))
    flat = dict(arm_r=(-1.5, 0.0, 0.25), forearm_r=(-0.05, 0, 0), hand_r=blade, arm_l=(-0.4, 0.0, -0.6), forearm_l=(-0.2, 0, 0),
                thigh_r=(-0.3, 0, 0.1), shin_r=(0.5, 0, 0), thigh_l=(0.1, 0, -0.1), shin_l=(0.5, 0, 0))
    turn = [(0, stance()), (5, spin0)]
    for k, t in enumerate((8, 10, 12, 14)):
        turn.append((t, P(pelvis=(0, 0.6 - (k + 1) * (2 * B + 0.6) / 4, 0), torso=(0.08, 0.15, 0), chest=(0.05, 0.1, 0), head=(0, -0.1, 0), **flat)))
    turn += [(17, P(pelvis=(0, -2 * B, 0), torso=(0.1, -0.2, 0), arm_r=(-1.2, -0.6, 0.1), hand_r=blade)), (24, P(pelvis=(0, -2 * B, 0)))]
    anim("whirl", 24, False, poses_to_keys(turn), {"pelvis": [(0, (0, 1.5, 0)), (5, (0, 3.0, 0)), (12, (0, 2.5, 0)), (24, (0, 1.5, 0))]})
    # 7. the parry: the blade brought up across in front, the flat towards the blow (held 3..8), and 8. the riposte
    # from it: a quick cut down and across (hit at 5)
    guard_up = P(torso=(-0.05, 0.25, 0), chest=(-0.05, 0.15, 0), head=(-0.05, -0.25, 0),
                 arm_r=(-1.7, 0.45, 0.2), forearm_r=(-0.9, 0, 0), hand_r=(0.2, 0.9, 1.2), arm_l=(-0.4, -0.2, -0.25), forearm_l=(-0.5, 0, 0),
                 thigh_r=(-0.45, 0.1, 0.08), shin_r=(0.6, 0, 0), thigh_l=(0.25, -0.1, -0.1), shin_l=(0.5, 0, 0))
    anim("parry", 10, False, poses_to_keys([(0, stance()), (3, guard_up), (8, guard_up), (10, guard_up)]),
         {"pelvis": [(0, (0, 1.5, 0)), (3, (0, 2.5, 0)), (10, (0, 2.5, 0))]})
    anim("riposte", 16, False, poses_to_keys([(0, guard_up), (2, P(guard_up, arm_r=(-2.0, 0.6, 0.3))), (5, diag_l), (8, low_l), (16, stance())]),
         {"pelvis": [(0, (0, 2.5, 0)), (5, (0, 4.0, 0)), (16, (0, 1.5, 0))]})
    # 9. the deflection: a short flick of the blade across his front (an arrow knocked aside)
    flick = P(arm_r=(-1.25, -0.35, 0.05), forearm_r=(-0.5, 0, 0), hand_r=(0.7, -0.6, 0.4), torso=(0.05, -0.15, 0))
    anim("deflect", 9, False, poses_to_keys([(0, stance()), (3, flick), (9, stance())]))
    # 10. the water blade: low on his right, a great rising sweep across, the wave leaves the blade at 12
    sweep_lo = P(pelvis=(0, 0.45, 0), torso=(0.25, 0.6, 0), chest=(0.15, 0.4, 0), head=(-0.15, -0.55, 0),
                 arm_r=(-0.3, 0.9, 0.55), forearm_r=(-0.2, 0, 0), hand_r=blade, arm_l=(-0.7, -0.4, -0.3),
                 thigh_r=(-0.3, 0.1, 0.1), shin_r=(0.85, 0, 0), thigh_l=(0.25, -0.1, -0.1), shin_l=(0.85, 0, 0))
    sweep_hi = P(pelvis=(0, -0.4, 0), torso=(-0.1, -0.6, 0), chest=(-0.1, -0.4, 0), head=(-0.1, 0.5, 0),
                 arm_r=(-2.3, -0.7, -0.2), forearm_r=(-0.05, 0, 0), hand_r=blade, arm_l=(-0.2, 0.3, -0.5),
                 thigh_r=(-0.7, 0.0, 0.1), shin_r=(0.5, 0, 0), thigh_l=(0.35, 0, -0.1), shin_l=(0.3, 0, 0))
    anim("wave", 24, False, poses_to_keys([(0, stance()), (8, sweep_lo), (12, sweep_hi), (15, sweep_hi), (24, stance())]),
         {"pelvis": [(0, (0, 1.5, 0)), (8, (0, 5.0, 0)), (12, (0, 0.5, 0)), (24, (0, 1.5, 0))]})
    # 11. the dash: he sinks low, the sabre drawn back along his side, the left hand reaching towards the foe, the
    # aura gathering (held, trembling, while he charges); 12. the rush: bent forward, the point first, held while
    # he flies at his foe; 13. the blow on arrival (hit at 3) and back up into the guard
    crouch = P(pelvis=(0, 0.5, 0), torso=(0.45, 0.35, 0), chest=(0.2, 0.25, 0), head=(-0.55, -0.45, 0),
               arm_r=(0.45, 0.6, 0.4), forearm_r=(-0.4, 0, 0), hand_r=(1.4, -1.5, 0.2), arm_l=(-1.45, -0.25, -0.2), forearm_l=(-0.1, 0, 0),
               fingers_l=(0.2, 0, 0), thigh_r=(-0.85, 0.15, 0.1), shin_r=(1.5, 0, 0), foot_r=(-0.3, 0, 0),
               thigh_l=(0.25, -0.15, -0.15), shin_l=(1.2, 0, 0), foot_l=(-0.7, 0, 0))
    crouch2 = P(crouch, chest=(0.24, 0.27, 0), arm_l=(-1.5, -0.22, -0.2), head=(-0.58, -0.43, 0))
    anim("dash_charge", 24, False, poses_to_keys([(0, stance()), (8, crouch), (12, crouch2), (16, crouch), (20, crouch2), (24, crouch)]),
         {"pelvis": [(0, (0, 1.5, 0)), (8, (0, 9.0, 0)), (24, (0, 9.0, 0))]})
    rush = P(pelvis=(0, 0.1, 0), torso=(0.7, 0.05, 0), chest=(0.25, 0.0, 0), head=(-0.85, 0.0, 0),
             arm_r=(-2.35, 0.1, 0.05), forearm_r=(-0.05, 0, 0), hand_r=(1.55, -1.5, 0), arm_l=(0.1, 0.0, -0.35), forearm_l=(-0.2, 0, 0),
             thigh_r=(-0.9, 0.0, 0.05), shin_r=(1.2, 0, 0), foot_r=(0.3, 0, 0), thigh_l=(0.8, 0.0, -0.05), shin_l=(0.6, 0, 0), foot_l=(0.4, 0, 0))
    anim("dash", 10, False, poses_to_keys([(0, crouch), (4, rush), (10, rush)]),
         {"pelvis": [(0, (0, 9.0, 0)), (4, (0, 4.0, 0)), (10, (0, 4.0, 0))]})
    anim("dash_hit", 18, False, poses_to_keys([(0, rush), (3, cut_l), (6, low_l), (18, stance())]),
         {"pelvis": [(0, (0, 4.0, 0)), (3, (0, 4.0, 0)), (18, (0, 1.5, 0))]})
    # 14. the maelstrom (second phase): down, a leap with the blade raised in both hands (the server makes him jump,
    # 7 to 18), the blade driven into the ground on landing (18), the wave going out; up again
    gather = P(pelvis=(0, 0, 0), torso=(0.35, 0, 0), chest=(0.15, 0, 0), head=(-0.3, 0, 0), arm_r=(0.5, 0.3, 0.3), arm_l=(0.5, -0.3, -0.3),
               thigh_r=(-0.9, 0.1, 0.1), shin_r=(1.6, 0, 0), foot_r=(-0.6, 0, 0), thigh_l=(-0.9, -0.1, -0.1), shin_l=(1.6, 0, 0), foot_l=(-0.6, 0, 0))
    leap = P(torso=(-0.2, 0, 0), chest=(-0.2, 0, 0), head=(-0.1, 0, 0), arm_r=(-3.0, 0.0, 0.1), forearm_r=(-0.4, 0, 0), hand_r=(-0.3, 0, 0),
             arm_l=(-2.9, 0.4, -0.1), forearm_l=(-0.7, 0, 0), fingers_l=(1.1, 0, 0),
             thigh_r=(-1.0, 0, 0.1), shin_r=(1.4, 0, 0), thigh_l=(-0.6, 0, -0.1), shin_l=(1.6, 0, 0))
    plunge = P(torso=(0.75, 0, 0), chest=(0.35, 0, 0), head=(-0.5, 0, 0), arm_r=(-0.9, -0.25, 0.0), forearm_r=(-0.1, 0, 0), hand_r=(1.2, 0, 0),
               arm_l=(-0.85, 0.45, 0.0), forearm_l=(-0.2, 0, 0), fingers_l=(1.1, 0, 0),
               thigh_r=(-1.2, 0.1, 0.1), shin_r=(1.9, 0, 0), foot_r=(-0.5, 0, 0), thigh_l=(0.1, -0.1, -0.1), shin_l=(1.85, 0, 0), foot_l=(-1.0, 0, 0))
    anim("maelstrom", 34, False, poses_to_keys([(0, stance()), (6, gather), (11, leap), (15, leap), (18, plunge), (24, plunge), (34, stance())]),
         {"pelvis": [(0, (0, 1.5, 0)), (6, (0, 11.0, 0)), (11, (0, -3.0, 0)), (15, (0, -2.0, 0)), (18, (0, 16.0, 0)), (24, (0, 16.0, 0)), (34, (0, 1.5, 0))]})
    # 16. (V4.4) the rum barrel: the left hand reaches behind his back, brings a barrel round (shown 12..54), lifts it
    # to his mouth, the head going back, three long gulps, he throws it away to his left and wipes his beard with
    # the back of his wrist. The sabre stays low in the right hand. Healed at 46 (SeaLordEntity).
    low_r = dict(arm_r=(-0.2, 0.1, 0.14), forearm_r=(-0.35, 0, 0), hand_r=(0.5, 0, 0))
    behind = P(torso=(0.04, -0.25, 0), chest=(0.02, -0.15, 0), head=(0.0, 0.2, 0), arm_l=(0.95, 0.3, -0.35), forearm_l=(-0.9, 0, 0),
               hand_l=(0.3, 0, 0), fingers_l=(0.8, 0, 0), **low_r)
    bring = P(torso=(0.0, 0.05, 0), chest=(0.0, 0.05, 0), head=(0.1, -0.1, 0), arm_l=(-0.95, 0.35, -0.25), forearm_l=(-1.15, 0, 0),
              hand_l=(0.0, 0.0, 0.0), fingers_l=(1.1, 0, 0), **low_r)
    # (the drinking arm fitted in Blender: the tap at his mouth, the barrel tipped up in front of him)
    lift = P(torso=(-0.08, 0.0, 0), chest=(-0.18, 0.0, 0), neck=(-0.25, 0, 0), head=(-0.5, 0.05, 0),
             arm_l=(-1.59, 0.24, -0.14), forearm_l=(-0.73, 0, 0), hand_l=(-1.43, 0.36, -0.49), fingers_l=(1.1, 0, 0), **low_r)
    gulp1 = P(lift, head=(-0.56, 0.05, 0), arm_l=(-1.64, 0.24, -0.14))
    gulp2 = P(lift, head=(-0.47, 0.05, 0), arm_l=(-1.56, 0.24, -0.14))
    tip = P(lift, chest=(-0.24, 0, 0), head=(-0.64, 0.05, 0), arm_l=(-1.78, 0.24, -0.12), hand_l=(-1.58, 0.36, -0.49))
    toss = P(torso=(0.05, -0.2, 0), chest=(0.05, -0.15, 0), head=(0.05, 0.35, 0), arm_l=(-1.2, -0.5, -1.0), forearm_l=(-0.3, 0, 0),
             hand_l=(0.0, 0, 0), fingers_l=(0.1, 0, 0), **low_r)
    wipe = P(torso=(0.06, 0.1, 0), chest=(0.05, 0.05, 0), head=(0.05, -0.25, 0), arm_l=(-1.45, 0.75, 0.15), forearm_l=(-1.95, 0, 0),
             hand_l=(0.3, 0, 0.2), fingers_l=(0.7, 0, 0), **low_r)
    anim("drink", 70, False, poses_to_keys([(0, stance()), (8, behind), (14, bring), (22, lift), (28, gulp1), (33, gulp2), (38, gulp1),
                                            (44, tip), (48, lift), (54, toss), (61, wipe), (64, wipe), (70, stance())]),
         {"pelvis": [(0, (0, 1.5, 0)), (8, (0, 1.0, 0)), (22, (0, 0.5, 0)), (44, (0, 0.2, 0)), (54, (0, 1.5, 0)), (70, (0, 1.5, 0))]})
    # 15. the second phase begins (half his life): he plants the sabre, rises, arms open, the sea answering
    plant = P(torso=(0.3, 0, 0), chest=(0.15, 0, 0), head=(0.25, 0, 0), arm_r=(-0.9, -0.3, 0.0), forearm_r=(-0.2, 0, 0), hand_r=(1.3, 0, 0),
              arm_l=(-0.85, 0.4, 0.0), forearm_l=(-0.3, 0, 0), fingers_l=(1.0, 0, 0), thigh_r=(-0.4, 0.1, 0.1), shin_r=(0.6, 0, 0))
    rise = P(torso=(-0.25, 0, 0), chest=(-0.25, 0, 0), head=(-0.4, 0, 0), arm_r=(-0.9, -0.3, 0.0), forearm_r=(-0.2, 0, 0), hand_r=(1.3, 0, 0),
             arm_l=(-0.4, 0.0, -1.3), forearm_l=(-0.2, 0, 0), fingers_l=(0.0, 0, 0), thigh_r=(-0.3, 0.1, 0.1), shin_r=(0.3, 0, 0), thigh_l=(0.1, 0, -0.1), shin_l=(0.2, 0, 0))
    anim("phase2", 44, False, poses_to_keys([(0, stance()), (8, plant), (18, plant), (28, rise), (36, rise), (44, stance())]),
         {"pelvis": [(0, (0, 1.5, 0)), (8, (0, 6.0, 0)), (18, (0, 6.0, 0)), (28, (0, 0.0, 0)), (36, (0, 0.0, 0)), (44, (0, 1.5, 0))]})

    # 17-19. (V4.4) at the wheel of his flagship (the giant's wheel: its hub 2.75 above his feet, its rim a block ahead).
    # Hands at ten and two, closed on the rim (both fists: the sabre is sheathed), leaning a little into it, feet apart;
    # he breathes and looks out over the bow, left, right. Put over to starboard or to port the wheel turns 30 degrees
    # and his hands go round with it (SeaLordModel blends these by how hard the ship turns). The arms were fitted in
    # Blender so that the hands hold the rim.
    def helm_pose(l, r, torso_y=0.0):
        return {"arm_r": tuple(r[0:3]), "forearm_r": (r[3], 0, 0), "hand_r": tuple(r[4:7]),
                "arm_l": tuple(l[0:3]), "forearm_l": (l[3], 0, 0), "hand_l": tuple(l[4:7]), "fingers_l": (1.1, 0, 0),
                "thigh_r": (0, 0, 0.06), "thigh_l": (0, 0, -0.06), "torso": (0.07, torso_y, 0), "chest": (0.05, torso_y * 0.85, 0),
                "head": (-0.1, 0, 0)}
    HL = (-0.51, 0.521, -0.072, -0.711, 0.707, -0.253, 0.345)
    HR = (-0.434, -0.488, -0.041, -0.652, 0.228, -0.012, -0.075)
    helm0 = helm_pose(HL, HR)
    helm_a = dict(helm0, chest=(0.03, 0, 0), head=(-0.12, 0.28, 0))
    helm_b = dict(helm0, chest=(0.06, 0, 0), head=(-0.08, -0.26, 0))
    anim("helm", 120, True, poses_to_keys([(0, helm0), (30, helm_a), (60, helm0), (90, helm_b), (120, helm0)]))
    sb = helm_pose((-0.507, 0.446, 0.271, -0.657, 0.287, -0.209, 0.82), (-0.511, -0.471, 0.056, -0.214, 0.083, -0.008, 0.026), -0.06)
    pt = helm_pose((-0.513, 0.448, -0.048, -0.221, 0.142, -0.01, 0.037), (-0.802, -0.815, 0.177, -0.648, 0.993, 0.155, -0.074), 0.06)
    anim("helm_starboard", 10, True, poses_to_keys([(0, sb), (10, sb)]))
    anim("helm_port", 10, True, poses_to_keys([(0, pt), (10, pt)]))


def smooth(u):
    return u * u * (3 - 2 * u)


def sample(keys, t, length, loop):
    """One channel at tick t. One-shot animations: smoothstep between keys (holds and snaps stay crisp). Loops
    (idle, guard, walk, run): cubic Hermite with Catmull-Rom tangents across the wrap, so the motion never stops at a
    key (SeaLordModel.sample does the same)."""
    if loop:
        t = t % length
    if t <= keys[0][0]:
        return keys[0][1]
    if t >= keys[-1][0]:
        return keys[-1][1]
    n = len(keys)
    for i in range(n - 1):
        (t0, a), (t1, b) = keys[i], keys[i + 1]
        if t0 <= t <= t1:
            h = max(1e-6, t1 - t0)
            u = (t - t0) / h
            if not loop or n < 3:
                u = smooth(u)
                return tuple(a[j] + (b[j] - a[j]) * u for j in range(3))
            tp, p = (keys[i - 1][0], keys[i - 1][1]) if i > 0 else (keys[n - 2][0] - length, keys[n - 2][1])
            tn, q = (keys[i + 2][0], keys[i + 2][1]) if i + 2 < n else (keys[i + 3 - n][0] + length, keys[i + 3 - n][1])
            h00, h10, h01, h11 = 2 * u ** 3 - 3 * u ** 2 + 1, u ** 3 - 2 * u ** 2 + u, -2 * u ** 3 + 3 * u ** 2, u ** 3 - u ** 2
            out = []
            for j in range(3):
                m0 = (b[j] - p[j]) / (t1 - tp)
                m1 = (q[j] - a[j]) / (tn - t0)
                out.append(h00 * a[j] + h10 * h * m0 + h01 * b[j] + h11 * h * m1)
            return tuple(out)
    return keys[-1][1]
    for (t0, a), (t1, b) in zip(keys, keys[1:]):
        if t0 <= t <= t1:
            u = smooth((t - t0) / max(1e-6, t1 - t0))
            return tuple(a[i] + (b[i] - a[i]) * u for i in range(3))
    return keys[-1][1]


def pose_at(name, t):
    a = ANIMS[name]
    rot = {b: sample(k, t, a["length"], a["loop"]) for b, k in a["keys"].items()}
    off = {b: sample(k, t, a["length"], a["loop"]) for b, k in a["offs"].items()}
    return rot, off


# ------------------------------------------------------------------ Java export
def java_anims(bones):
    idx = {b.name: i for i, b in enumerate(bones)}
    out = ["package dev.thievestides.client;", "",
           "/** Generated by tools/make_sealord.py: the Lord of the Seas' keyframes (rotations added to the rest pose, pivot offsets). */",
           "public final class SeaLordAnims {", "    private SeaLordAnims() {}", ""]
    names = list(ANIMS)
    out.append("    /** The bones the channels refer to (by index), by name: SeaLordModel finds them in the mesh's skeleton. */")
    out.append("    public static final String[] BONES = {%s};" % ", ".join('"%s"' % b.name for b in bones))
    out.append("    public static final String[] NAMES = {%s};" % ", ".join('"%s"' % n for n in names))
    for i, n in enumerate(names):
        out.append("    public static final int %s = %d;" % (n.upper(), i))
    out.append("    public static final int[] LENGTH = {%s};" % ", ".join(str(ANIMS[n]["length"]) for n in names))
    out.append("    public static final boolean[] LOOP = {%s};" % ", ".join("true" if ANIMS[n]["loop"] else "false" for n in names))
    out.append("    /**")
    out.append("     * Per animation: channels {bone, kind (0 rotation, 1 offset), key count, then t, x, y, z per key}. Kept as text and")
    out.append("     * read once (as numbers in code they would pass the 64 KB a class may have to set itself up).")
    out.append("     */")
    out.append("    public static final float[][] DATA = new float[%d][];" % len(names))
    out.append("")
    out.append("    static {")
    for k, n in enumerate(names):
        a = ANIMS[n]
        vals = []
        for kind, table in ((0, a["keys"]), (1, a["offs"])):
            for b, keys in table.items():
                if b not in idx:
                    raise SystemExit("unknown bone " + b)
                vals += [idx[b], kind, len(keys)]
                for t, v in keys:
                    vals += [t, v[0], v[1], v[2]]
        text = ",".join(("%.4f" % v).rstrip("0").rstrip(".") for v in vals)
        if len(text) > 60000:
            raise SystemExit("animation %s too long for one string" % n)
        out.append('        DATA[%d] = floats("%s");' % (k, text))
    out.append("    }")
    out.append("")
    out.append("    private static float[] floats(String text) {")
    out.append('        String[] parts = text.split(",");')
    out.append("        float[] out = new float[parts.length];")
    out.append("        for (int i = 0; i < parts.length; i++) out[i] = Float.parseFloat(parts[i]);")
    out.append("        return out;")
    out.append("    }")
    out.append("}")
    return "\n".join(out) + "\n"


def java_meshes(bones):
    lines = ["package dev.thievestides.client;", "",
             "import net.minecraft.client.model.geom.PartPose;", "import net.minecraft.client.model.geom.builders.CubeDeformation;",
             "import net.minecraft.client.model.geom.builders.CubeListBuilder;", "import net.minecraft.client.model.geom.builders.LayerDefinition;",
             "import net.minecraft.client.model.geom.builders.MeshDefinition;", "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
             "/** Generated by tools/make_sealord.py. Do not edit by hand. */", "public final class SeaLordMeshes {", "    private SeaLordMeshes() {}", "",
             "    /** The bones, in this order everywhere (SeaLordAnims refers to them by index). */",
             "    public static final String[] BONES = {%s};" % ", ".join('"%s"' % b.name for b in bones),
             "    public static final String[] PARENTS = {%s};" % ", ".join('"%s"' % (b.parent or "") for b in bones), "",
             mobkit.java_layer("seaLord", bones)]
    lines.append("}")
    return "\n".join(lines) + "\n"


# ------------------------------------------------------------------ preview
def matrices(bones, rot, off):
    by = {b.name: b for b in bones}
    cache = {}

    def m(b):
        if b.name in cache:
            return cache[b.name]
        rx, ry, rz = b.rot
        dr = rot.get(b.name, (0, 0, 0))
        do = off.get(b.name, (0, 0, 0))
        px, py, pz = b.pivot
        loc = translate(px + do[0], py + do[1], pz + do[2]) @ rot_z(rz + dr[2]) @ rot_y(ry + dr[1]) @ rot_x(rx + dr[0])
        r = (m(by[b.parent]) @ loc) if b.parent else loc
        cache[b.name] = r
        return r
    return {b.name: m(b) for b in bones}


def render(bones, img, rot=None, off=None, hidden=(), yaw=30, pitch=10, size=(420, 560), scale=4.6, center=(0, -22, 0)):
    tex = np.array(img)
    ms = matrices(bones, rot or {}, off or {})
    sc = Scene()
    by = {b.name: b for b in bones}
    for b in bones:
        q, hide = b, False
        while q:
            if q.name in hidden:
                hide = True
            q = by[q.parent] if q.parent else None
        if hide:
            continue
        for c in b.cubes:
            box_quads(sc, ms[b.name], c.x, c.y, c.z, c.w, c.h, c.d, c.uv[0], c.uv[1], tex, grow=c.grow, tex_scale=1)
    return sc.render(size[0], size[1], yaw, pitch, scale, center, up=(0, -1, 0))


DRAWN_HIDE = ("scabbard_hilt",)


def aura_texture():
    """The aura's ribbons and rings: across (u) a soft band, bright in the middle; along (v) streaks of foam."""
    W, H = 16, 64
    img = Image.new("RGB", (W, H))
    px = img.load()
    for y in range(H):
        for x in range(W):
            u = (x + 0.5) / W
            band = max(0.0, 1.0 - abs(u - 0.5) * 2.0) ** 1.4
            streak = 0.55 + 0.45 * math.sin(y / H * math.pi * 6 + math.sin(x * 0.9) * 1.3)
            foam = 1.0 if ((x * 7 + y * 13) % 29 == 0 and band > 0.4) else 0.0
            v = band * (0.65 + 0.35 * streak) + foam * 0.3
            px[x, y] = (int(min(255, 40 * v + 30 * foam * 4)), int(min(255, 230 * v)), int(min(255, 205 * v)))
    img.save(os.path.join(ASSETS, "textures", "entity", "sea_lord_aura.png"))


def main():
    bones = build()
    build_anims()
    jdir = os.path.join(ROOT, "src", "main", "java", "dev", "thievestides", "client")
    with open(os.path.join(jdir, "SeaLordAnims.java"), "w") as f:
        f.write(java_anims(bones))
    aura_texture()
    print("sea lord: %d animations, aura texture" % len(ANIMS))
    if not PREV:
        return
    used = pack(bones)
    img, (glow, eyes) = paint(bones)
    if PREV:
        sheathed = ("sabre",)
        drawn = ("hilt_sheathed",)
        shots = [render(bones, img, hidden=sheathed, yaw=y) for y in (180, 215, 270, 0)]
        sheet = Image.new("RGB", (420 * 4, 560))
        for i, s in enumerate(shots):
            sheet.paste(s, (i * 420, 0))
        sheet.save(os.path.join(PREV, "sealord_turn.png"))
        frames = [("stance", 0, drawn), ("draw", 8, ("sabre",)), ("draw", 16, drawn), ("attack1", 7, drawn), ("attack1", 11, drawn),
                  ("attack2", 10, drawn), ("attack2", 14, drawn), ("attack3", 6, drawn), ("attack3", 10, drawn), ("walk", 10, sheathed),
                  ("run", 10, drawn), ("death", 22, drawn), ("death", 60, drawn), ("hurt", 3, sheathed)]
        sheet = Image.new("RGB", (300 * 7, 400 * 2))
        for i, (a, t, hid) in enumerate(frames):
            r, o = pose_at(a, t)
            s = render(bones, img, r, o, hid, yaw=215, size=(300, 400), scale=3.3, center=(0, -18, 0))
            sheet.paste(s, ((i % 7) * 300, (i // 7) * 400))
        sheet.save(os.path.join(PREV, "sealord_poses.png"))
        side = Image.new("RGB", (300 * 4, 400))
        for i, (a, t) in enumerate((("stance", 0), ("attack1", 11), ("attack2", 14), ("death", 40))):
            r, o = pose_at(a, t)
            side.paste(render(bones, img, r, o, drawn, yaw=270, size=(300, 400), scale=3.3, center=(0, -18, 0)), (i * 300, 0))
        side.save(os.path.join(PREV, "sealord_side.png"))
        img.resize((TEX * 2, TEX * 2), Image.NEAREST).save(os.path.join(PREV, "sealord_tex.png"))


if __name__ == "__main__":
    main()
