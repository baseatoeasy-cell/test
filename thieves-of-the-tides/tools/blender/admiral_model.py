"""The Admiral, "the Mad Dog" (Akainu), as a real polygonal model built in Blender (bpy), from Alexandre's four-view
sheet (28/11): about 4.5 blocks tall (a block less than the Lord of the Seas), as broad as him, solid proportioned legs.

    python3 tools/blender/admiral_model.py [OUT.blend]

The same tools as the Lord's (sealord_model: rings, bevelled rings, shells, smooth weights along limbs):
  * the body: a bordeaux double-breasted uniform jacket (stand-up collar, gold piping running down from the collar to
    his right side, gold buttons, a red rose on his left breast, the skirt of the jacket to the top of the thighs, its hem
    piped in gold), the black belt with its big gold buckle (the belt is the jacket's), bordeaux sleeves with a gold band
    on the forearm and at the cuff, black gloves with brass studs, charcoal trousers with a band at the knee, heavy black
    boots (thick cuff, a strap with brass rivets at the ankle, heel and sole);
  * the head: a square jaw, grey hair cut short at the sides and the back, a short grey beard along the jaw, heavy
    brows, dark red eyes (glowing), a cigar in the corner of his mouth on his left with a glowing tip (its own bone, on
    the head: it never leaves his mouth); the navy officer's cap (ivory band, black peak, the gold anchor and its wave);
  * gold epaulettes, square, three dark bars across them, sitting on the coat on his shoulders;
  * the ivory coat (CAPE): a separate piece laid on the shoulders, its own skeleton: the top (collar, yoke over the
    shoulders) follows his shoulders; four panels hang free to mid-calf (two at his sides, falling behind the arms,
    two at the back, a slit up the middle), each in three segments; two empty sleeves hang behind the arms, in two
    segments; navy lining, the navy anchor and wave on the back, a tall collar turned out;
  * his sabre: a navy officer's sabre (brass knuckle-bow hilt, black grip, a lightly curved blade), sheathed on his left
    hip, and in his right fist when drawn (both in the mesh, one shown at a time, as the Lord's).

Blender axes: z up, he faces -y, his right is -x. One unit = one block.
"""
import math
import random
import os
import sys

import bpy  # noqa: E402
import bmesh  # noqa: E402
from mathutils import Matrix, Vector  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import sealord_model as sm  # noqa: E402

MATS = ["jacket", "gold", "belt", "boot", "sole", "glove", "trousers", "skin", "hair", "stubble", "eye", "brow", "cap",
        "band", "visor", "coat", "lining", "emblem", "rose", "cigar", "ember", "steel", "grip", "scabbard", "mouth", "bar",
        "blade", "magma", "skin_dark", "lip", "stubble_dark"]
# the generic tools of sealord_model pick face materials from its table: it is the Admiral's here
sm.MATS[:] = MATS
sm.M.clear()
sm.M.update({n: i for i, n in enumerate(MATS)})
Part, rings_loft, ring, frame, ring_at, box, sweep = sm.Part, sm.rings_loft, sm.ring, sm.frame, sm.ring_at, sm.box, sm.sweep
rigid, chain, by_z, bring, hring, shell, buckle_frame = sm.rigid, sm.chain, sm.by_z, sm.bring, sm.hring, sm.shell, sm.buckle_frame
RNG = sm.RNG

# flat colours (the previews; the game's texture is painted later)
COLOURS = {"jacket": (0.36, 0.05, 0.07), "gold": (0.78, 0.56, 0.2), "belt": (0.06, 0.055, 0.055), "boot": (0.09, 0.085, 0.085),
           "sole": (0.035, 0.03, 0.03), "glove": (0.07, 0.07, 0.075), "trousers": (0.12, 0.115, 0.125), "skin": (0.58, 0.38, 0.28),
           "hair": (0.42, 0.42, 0.42), "stubble": (0.36, 0.33, 0.31), "eye": (0.95, 0.08, 0.04), "brow": (0.22, 0.21, 0.2),
           "cap": (0.06, 0.08, 0.17), "band": (0.82, 0.78, 0.68), "visor": (0.03, 0.03, 0.035), "coat": (0.84, 0.78, 0.64),
           "lining": (0.06, 0.09, 0.22), "emblem": (0.08, 0.1, 0.2), "rose": (0.72, 0.08, 0.08), "cigar": (0.32, 0.17, 0.08),
           "ember": (1.0, 0.42, 0.08), "steel": (0.72, 0.74, 0.76), "grip": (0.08, 0.07, 0.07), "scabbard": (0.11, 0.08, 0.07),
           "mouth": (0.3, 0.14, 0.12), "bar": (0.25, 0.16, 0.06), "blade": (0.16, 0.12, 0.11), "magma": (1.0, 0.62, 0.12),
           "skin_dark": (0.33, 0.19, 0.13), "lip": (0.42, 0.21, 0.17), "stubble_dark": (0.25, 0.23, 0.22)}

# ====================================================================== key points (blocks)
SH = {"r": Vector((-0.74, 0.02, 3.38)), "l": Vector((0.74, 0.02, 3.38))}
EL = {"r": Vector((-0.84, 0.07, 2.74)), "l": Vector((0.84, 0.07, 2.74))}
WR = {"r": Vector((-0.88, -0.01, 2.14)), "l": Vector((0.88, -0.01, 2.14))}
HIP = {"r": Vector((-0.27, 0.0, 2.0)), "l": Vector((0.27, 0.0, 2.0))}
KN = {"r": Vector((-0.3, -0.03, 1.12)), "l": Vector((0.3, -0.03, 1.12))}
AN = {"r": Vector((-0.32, 0.02, 0.32)), "l": Vector((0.32, 0.02, 0.32))}
HEAD_PIVOT = Vector((0.0, 0.0, 3.6))
HEAD_S, HEAD_LIFT = 1.13, 0.05          # the head as drawn, then a little bigger and higher (the sheet's face, clear of the collar)


def hx(p):
    """Where a point of the head as drawn ends up."""
    return HEAD_PIVOT + (Vector(p) - HEAD_PIVOT) * HEAD_S + Vector((0, 0, HEAD_LIFT))
# the torso: z, half width, half depth, centre (y); a broad deep chest, the waist a little narrower, the jacket's skirt
# flaring a little over the hips
TORSO = [(1.92, 0.56, 0.45, 0.0), (2.15, 0.53, 0.43, 0.0), (2.38, 0.5, 0.41, 0.0), (2.6, 0.54, 0.43, -0.01),
         (2.85, 0.6, 0.46, -0.02), (3.1, 0.65, 0.47, -0.02), (3.3, 0.67, 0.46, 0.0), (3.45, 0.62, 0.42, 0.02),
         (3.55, 0.42, 0.33, 0.03), (3.62, 0.2, 0.2, 0.03)]
SQ = 3.0
BELT = (2.3, 2.46)


def torso_at(z):
    for (z0, rx0, ry0, y0), (z1, rx1, ry1, y1) in zip(TORSO, TORSO[1:]):
        if z0 <= z <= z1:
            u = (z - z0) / (z1 - z0)
            return rx0 + (rx1 - rx0) * u, ry0 + (ry1 - ry0) * u, y0 + (y1 - y0) * u
    return TORSO[-1][1:] if z > TORSO[-1][0] else TORSO[0][1:]


def surf(x, z, side=-1, off=0.0):
    """The torso's surface at (x, z), front (side -1) or back (+1), pushed out by off."""
    rx, ry, yc = torso_at(z)
    q = max(0.0, 1.0 - abs(x / rx) ** SQ)
    return Vector((x, yc + side * (ry * q ** (1.0 / SQ) + off), z))


def ribbon(part, pts, width, off, mat, thick=0.03):
    """A flat band lying on the front of the torso along (x, z) points."""
    P = [surf(x, z, -1, off) for x, z in pts]
    rings = []
    for i, p in enumerate(P):
        t = (P[min(i + 1, len(P) - 1)] - P[max(i - 1, 0)]).normalized()
        nrm = Vector((0, -1, 0))
        s = t.cross(nrm).normalized()
        rings.append([p + s * width / 2, p - s * width / 2, p - s * width / 2 + Vector((0, thick, 0)), p + s * width / 2 + Vector((0, thick, 0))])
    rings_loft(part, rings, mat, cap0=mat, cap1=mat)


def flower(part, c, nrm, r):
    """A rose: three tiers of petals turned against each other, a closed heart; two leaves under it."""
    nrm = Vector(nrm).normalized()
    _, u, v = frame(nrm)
    for tier, (rr, h, k, rot) in enumerate(((r, 0.02, 5, 0.0), (r * 0.72, 0.045, 5, 0.6), (r * 0.45, 0.07, 4, 0.2))):
        for j in range(k):
            a = rot + 2 * math.pi * j / k
            d = u * math.cos(a) + v * math.sin(a)
            e = u * math.cos(a + math.pi / 2) + v * math.sin(a + math.pi / 2)
            ctr = c + d * rr * 0.55 + nrm * h
            M3 = Matrix((e, d, nrm)).transposed() @ Matrix.Rotation(-0.5, 3, "X")
            box(part, ctr, (rr * 0.9, rr * 0.7, 0.025), "rose", rot=M3)
    box(part, c + nrm * 0.09, (r * 0.35, r * 0.35, 0.04), "rose", rot=Matrix((u, v, nrm)).transposed())


# ====================================================================== body
def build_body(parts):
    # ---- the jacket: the torso from the skirt's hem up to the collar (trousers are the legs')
    P = Part("torso", by_z([("chest", 9), ("torso", 3.02), ("pelvis", 2.45)], 0.16))
    rings = [ring((0, yc, z), rx, ry, 16, rot=-math.pi / 2 + math.pi / 16, p=SQ) for z, rx, ry, yc in TORSO]
    rings_loft(P, rings, "jacket", cap0="trousers", cap1="jacket")
    parts.append(P)
    # the skirt's hem in gold, and the opening of the skirt in front
    H = Part("hem", by_z([("pelvis", 9)], 0.1))
    rings_loft(H, [ring((0, yc, z), rx + 0.02, ry + 0.02, 16, rot=-math.pi / 2 + math.pi / 16, p=SQ)
                   for z, (rx, ry, yc) in ((zz, torso_at(zz)) for zz in (1.92, 1.99))], "gold", cap0="gold", cap1="gold")
    ribbon(H, [(-0.035, 1.93), (-0.035, 2.3)], 0.05, 0.012, "gold")
    parts.append(H)
    # ---- neck
    N = Part("neck", by_z([("head", 9), ("neck", 3.68), ("chest", 3.56)], 0.05))
    rings_loft(N, [hring((0, 0.0, z), 0.18, 0.18, 0.35) for z in (3.5, 3.74)], "skin")
    parts.append(N)
    # ---- the jacket's stand-up collar, piped in gold, open in front
    C = Part("jcollar", by_z([("neck", 9), ("chest", 3.6)], 0.05))
    arcs = [[Vector((math.cos(a) * rx, 0.01 + math.sin(a) * ry, z)) for a in (math.radians(d) for d in range(-75, 256, 15))]
            for z, rx, ry in ((3.54, 0.25, 0.25), (3.64, 0.235, 0.235), (3.72, 0.235, 0.235))]
    inner = [[Vector((p.x * 0.85, 0.01 + (p.y - 0.01) * 0.85, p.z)) for p in arc] for arc in arcs]
    shell(C, arcs, inner, "jacket", "jacket", edge="gold")
    parts.append(C)
    # ---- the belt (the jacket's), its big gold buckle
    B = Part("belt", rigid("pelvis"))
    rings_loft(B, [ring((0, yc, z), rx + 0.035, ry + 0.035, 16, rot=-math.pi / 2 + math.pi / 16, p=SQ)
                   for z, (rx, ry, yc) in ((zz, torso_at(zz)) for zz in BELT)], "belt", cap0="belt", cap1="belt")
    buckle_frame(B, surf(0, 2.38, -1, 0.06), 0.3, 0.22, 0.06, "gold", facing=(0, -1, 0))
    parts.append(B)
    # ---- double-breasted front: the flap's edge in gold from the collar down to his right side, then straight down;
    # two rows of gold buttons; the rose on his left breast
    F = Part("front", by_z([("chest", 9), ("torso", 3.02), ("pelvis", 2.45)], 0.16))
    ribbon(F, [(0.06, 3.56), (-0.05, 3.48), (-0.2, 3.36), (-0.3, 3.2), (-0.33, 3.0), (-0.33, 2.75), (-0.33, 2.5)], 0.05, 0.015, "gold")
    for z in (3.13, 2.86, 2.6):
        for x in (-0.2, 0.2):
            box(F, surf(x, z, -1, 0.025), (0.065, 0.05, 0.065), "gold", rot=Matrix.Rotation(math.pi / 4, 3, "Y"))
    rc = surf(0.34, 3.18, -1, 0.02)
    flower(F, rc, (0.25, -1, 0.15), 0.085)
    for sx in (-1, 1):
        lf = rc + Vector((sx * 0.06, -0.02, -0.09))
        box(F, lf, (0.06, 0.02, 0.035), "trousers", rot=Matrix.Rotation(sx * 0.6, 3, "Y"))
    parts.append(F)


# ====================================================================== head
def build_head(parts):
    n0 = len(parts)
    _build_head(parts)
    for P in parts[n0:]:
        for v in P.bm.verts:
            v.co = hx(v.co)
    build_cigar_held(parts)


class _RestBone:
    def __init__(self, name, head, parent):
        self.name, self.head_local, self.parent = name, Vector(head), parent


def rest_bones():
    out = {}
    for name, (h, t, p) in BONES.items():
        out[name] = _RestBone(name, h, None)
    for name, (h, t, p) in BONES.items():
        out[name].parent = out[p] if p else None
    return out


def build_cigar_held(parts):
    """The cigar in his left hand (phase 2): the one in his mouth, moved into the hand as the phase's pose has it at
    the moment he takes it (make_admiral: phase2 at tick 26), so the one swaps for the other without a jump."""
    sys.path.insert(0, os.path.dirname(HERE))
    import make_admiral as ma
    ma.build_anims()
    rots, offs = ma.pose_at("phase2", 26)
    bones = rest_bones()
    pc, Wc = fk(bones, rots, offs, "cigar")
    ph, Wh = fk(bones, rots, offs, "hand_l")
    Whi = Wh.inverted()
    tmp = []
    build_cigar(tmp)
    held = tmp[0]
    held.name = "cigar_held"
    held.weights = rigid("cigar_held")
    hc, hh = bones["cigar"].head_local, bones["hand_l"].head_local
    for v in held.bm.verts:
        w = pc + Wc @ (hx(v.co) - hc)
        v.co = hh + Whi @ (w - ph)
    parts.append(held)


# The head's surface (blocks, before hx): a squarish superellipse per height (profile below), the face pushed forward
# or back by smooth bumps (chin, muzzle, cheekbones, brow ridge, eye sockets, cheek hollows). Everything on the face
# is placed on this same surface (head_pt / face_pt), never guessed.
HEAD_PROF = [(3.545, 0.15, 0.135, -0.045), (3.585, 0.19, 0.185, -0.035), (3.63, 0.205, 0.205, -0.03), (3.7, 0.212, 0.218, -0.02),
             (3.75, 0.215, 0.225, -0.01), (3.88, 0.218, 0.232, 0.0), (3.98, 0.205, 0.225, 0.01), (4.06, 0.17, 0.2, 0.02),
             (4.1, 0.11, 0.14, 0.02)]
HEAD_P = 2.6
# (x, z, width x, width z, forward amount; mirrored when x != 0)
FACE_BUMPS = [(0.0, 3.585, 0.075, 0.028, 0.045),        # the heavy square chin
              (0.0, 3.69, 0.085, 0.03, 0.016),          # the muzzle round the mouth
              (0.155, 3.7, 0.03, 0.035, -0.014),        # the hollow under the cheekbone
              (0.135, 3.795, 0.04, 0.025, 0.02),        # the cheekbone
              (0.085, 3.856, 0.042, 0.02, -0.024),      # the eye socket, deep
              (0.0, 3.905, 0.17, 0.018, 0.024),         # the brow ridge
              (0.0, 3.868, 0.02, 0.03, 0.01),           # the root of the nose
              (0.19, 3.9, 0.03, 0.05, -0.008)]          # the temple
HEAD_ROWS = [3.545, 3.565, 3.585, 3.605, 3.63, 3.655, 3.68, 3.705, 3.73, 3.755, 3.78, 3.805, 3.83, 3.855, 3.88, 3.905, 3.93,
             3.96, 3.99, 4.03, 4.07, 4.1]


def _head_prof(z):
    P = HEAD_PROF
    if z <= P[0][0]:
        return P[0][1:]
    for (z0, a0, b0, c0), (z1, a1, b1, c1) in zip(P, P[1:]):
        if z0 <= z <= z1:
            u = (z - z0) / (z1 - z0)
            return a0 + (a1 - a0) * u, b0 + (b1 - b0) * u, c0 + (c1 - c0) * u
    return P[-1][1:]


def _bump(x, z):
    f = 0.0
    for bx, bz, wx, wz, amt in FACE_BUMPS:
        for sx in ((1, -1) if bx else (1,)):
            f += amt * math.exp(-((x - sx * bx) / wx) ** 2 - ((z - bz) / wz) ** 2)
    return f


def head_pt(th, z, off=0.0):
    """The head's surface at angle th (0 in front, + towards his left, +x) and height z, pushed out by off."""
    rx, ry, yc = _head_prof(z)
    sn, cs = math.sin(th), math.cos(th)
    e = 2.0 / HEAD_P
    x = rx * math.copysign(abs(sn) ** e, sn)
    y = yc - ry * math.copysign(abs(cs) ** e, cs)
    n = Vector((x / rx ** 2, (y - yc) / ry ** 2, 0.0)).normalized()
    if cs > 0:
        y -= _bump(x, z) * min(1.0, cs * 1.6) ** 2
    return Vector((x, y, z)) + n * off


def face_pt(x, z, off=0.0):
    """The point of the face (front half) at across x and height z."""
    lo, hi = -math.pi / 2, math.pi / 2
    for _ in range(40):
        mid = (lo + hi) / 2
        if head_pt(mid, z).x < x:
            lo = mid
        else:
            hi = mid
    return head_pt((lo + hi) / 2, z, off)


def face_strip(part, pts, width, off, mat, widths=None):
    """A ribbon laid on the face along (x, z) points (a crease, a lip, an eyebrow), width across its path."""
    P = [face_pt(x, z, off) for x, z in pts]
    out = []
    for i, p in enumerate(P):
        t = (P[min(i + 1, len(P) - 1)] - P[max(i - 1, 0)]).normalized()
        n = (face_pt(pts[i][0], pts[i][1], off + 0.01) - p).normalized()
        side = n.cross(t).normalized() * (width * (widths[i] if widths else 1.0) / 2)
        out.append((part.v(p - side), part.v(p + side)))
    for (a, b), (c, d) in zip(out, out[1:]):
        part.face([a, b, d, c], mat)
    return P


def _build_head(parts):
    Hd = Part("head", rigid("head"))
    N = 44
    rings = [[head_pt(2 * math.pi * k / N, z) for k in range(N)] for z in HEAD_ROWS]

    def mat(i, j, c):
        th = 2 * math.pi * (j + 0.5) / N
        if c.z > 3.82 and math.cos(th) < 0.3:
            return "hair"                                      # cut short at the sides and the back
        return None
    rings_loft(Hd, rings, "skin", cap0="stubble", cap1="hair", mats=mat)
    _beard(Hd)
    _eyes_and_brows(Hd)
    _nose(Hd)
    _mouth(Hd)
    # the lines of a hard, older face: down from the nose's wings (into the beard), under the eyes, the frown between
    # the brows, crow's feet
    for sx in (-1, 1):
        face_strip(Hd, [(sx * 0.052, 3.752), (sx * 0.072, 3.728), (sx * 0.09, 3.7), (sx * 0.1, 3.672)], 0.011, 0.003, "skin_dark",
                   widths=[0.6, 1.0, 1.0, 0.7])
        face_strip(Hd, [(sx * 0.048, 3.834), (sx * 0.085, 3.826), (sx * 0.125, 3.834)], 0.008, 0.003, "skin_dark", widths=[0.5, 1.0, 0.5])
        face_strip(Hd, [(sx * 0.016, 3.872), (sx * 0.022, 3.912)], 0.008, 0.004, "skin_dark")
        for dz in (0.014, -0.006):
            face_strip(Hd, [(sx * 0.148, 3.858), (sx * 0.178, 3.858 + dz * 1.6)], 0.006, 0.003, "skin_dark", widths=[1.0, 0.4])
        # the ears: the shell, its rim, the dark hollow
        ec = head_pt(sx * math.pi / 2, 3.83, 0.008)
        box(Hd, ec + Vector((sx * 0.006, 0.02, 0.0)), (0.026, 0.085, 0.12), "skin")
        box(Hd, ec + Vector((sx * 0.02, 0.012, -0.005)), (0.008, 0.045, 0.07), "skin_dark")
    # a scar across his right brow (the sheet's mark)
    face_strip(Hd, [(-0.135, 3.965), (-0.118, 3.92), (-0.104, 3.885), (-0.095, 3.86)], 0.012, 0.03, "mouth", widths=[0.5, 1.0, 1.0, 0.6])
    parts.append(Hd)
    build_cigar(parts)
    build_cap(parts)


def _eyes_and_brows(Hd):
    for sx in (-1, 1):
        # the socket's shadow, the glowing eye (a narrow slit, hard), the heavy lid over it
        face_strip(Hd, [(sx * 0.038, 3.857), (sx * 0.085, 3.853), (sx * 0.138, 3.858)], 0.042, 0.002, "skin_dark", widths=[0.7, 1.0, 0.7])
        face_strip(Hd, [(sx * 0.052, 3.857), (sx * 0.088, 3.854), (sx * 0.124, 3.86)], 0.023, 0.007, "eye", widths=[0.7, 1.0, 0.6])
        face_strip(Hd, [(sx * 0.045, 3.871), (sx * 0.09, 3.87), (sx * 0.135, 3.876)], 0.009, 0.012, "skin", widths=[0.6, 1.0, 0.6])
        # the brows: thick, lowered towards the nose (the frown), in three tufts
        pts = [(sx * 0.016, 3.888), (sx * 0.06, 3.9), (sx * 0.11, 3.912), (sx * 0.16, 3.915), (sx * 0.195, 3.905)]
        face_strip(Hd, pts, 0.042, 0.022, "brow", widths=[0.75, 1.0, 1.0, 0.85, 0.5])
        face_strip(Hd, [(x, z + 0.012) for x, z in pts[:4]], 0.018, 0.03, "brow", widths=[0.6, 1.0, 0.9, 0.5])


def _nose(Hd):
    """A straight, strong nose: the bridge, the tip, the wings, the nostrils underneath."""
    def q(x, z, off):
        return Hd.v(face_pt(x, z, off))
    r_l, r_r = q(-0.022, 3.87, 0.004), q(0.022, 3.87, 0.004)
    b_l, b_r = q(-0.022, 3.81, 0.03), q(0.022, 3.81, 0.03)
    ridge_top, ridge = q(0.0, 3.872, 0.012), q(0.0, 3.81, 0.045)
    tip = q(0.0, 3.758, 0.072)
    t_l, t_r = q(-0.026, 3.75, 0.05), q(0.026, 3.75, 0.05)
    w_l, w_r = q(-0.06, 3.742, 0.008), q(0.06, 3.742, 0.008)
    base = q(0.0, 3.732, 0.035)
    sk = "skin"
    Hd.face([ridge_top, r_l, b_l, ridge], sk)
    Hd.face([ridge_top, ridge, b_r, r_r], sk)
    Hd.face([ridge, b_l, t_l, tip], sk)
    Hd.face([ridge, tip, t_r, b_r], sk)
    Hd.face([b_l, w_l, t_l], sk)
    Hd.face([b_r, t_r, w_r], sk)
    Hd.face([r_l, w_l, b_l], sk)
    Hd.face([r_r, b_r, w_r], sk)
    Hd.face([tip, t_l, base], "skin_dark")
    Hd.face([tip, base, t_r], "skin_dark")
    Hd.face([t_l, w_l, base], "skin_dark")
    Hd.face([t_r, base, w_r], "skin_dark")


def _mouth(Hd):
    """A hard mouth turned down at the corners: the line, a thin lower lip under it."""
    line = [(-0.07, 3.676), (-0.045, 3.684), (0.0, 3.686), (0.045, 3.684), (0.07, 3.676)]
    face_strip(Hd, line, 0.011, 0.006, "mouth", widths=[0.5, 1.0, 1.0, 1.0, 0.5])
    face_strip(Hd, [(x * 0.85, z - 0.012) for x, z in line], 0.013, 0.006, "lip", widths=[0.3, 0.9, 1.0, 0.9, 0.3])
    face_strip(Hd, [(x * 0.8, z + 0.009) for x, z in line[1:-1]], 0.008, 0.007, "lip")


def _beard_top(th):
    """How high the beard comes at angle th: under the lower lip in front, up the cheeks, into the sideburns."""
    d = abs(math.degrees(th))
    if d <= 18:
        return 3.664
    if d <= 50:
        return 3.664 + (3.71 - 3.664) * (d - 18) / 32
    return 3.71 + (3.845 - 3.71) * min(1.0, (d - 50) / 42)


def _beard(Hd):
    """A short, dense beard, trimmed square: from the sideburns along the jaw and round the chin (a shell over the
    skin with small tufts, two shades, a ragged edge under the jaw), and the moustache over the mouth into it."""
    rng = random.Random(29)
    K = 30
    ths = [math.radians(-100 + 200 * k / K) for k in range(K + 1)]
    rows = 6
    grid = []
    for th in ths:
        top = _beard_top(th)
        col = []
        for r in range(rows + 1):
            u = r / rows
            z = 3.548 + (top - 3.548) * u
            edge = r in (0, rows)
            off = 0.004 if r == rows else 0.016 + rng.uniform(-0.004, 0.006)
            col.append(head_pt(th, z, off))
        # under the jaw: folded in towards the neck, ragged
        under = head_pt(th, 3.548, 0.0)
        rx, ry, yc = _head_prof(3.548)
        centre = Vector((0.0, yc, 3.53))
        col.insert(0, under.lerp(centre, 0.45 + rng.uniform(-0.06, 0.06)) + Vector((0, 0, -0.012 + rng.uniform(-0.006, 0.006))))
        grid.append([Hd.v(p) for p in col])
    for i in range(K):
        for r in range(rows + 1):
            m = "stubble_dark" if rng.random() < 0.26 else "stubble"
            Hd.face([grid[i][r], grid[i + 1][r], grid[i + 1][r + 1], grid[i][r + 1]], m)
    # the moustache: thick over the lip, its ends turned down into the beard
    must = [(-0.092, 3.668), (-0.075, 3.69), (-0.045, 3.705), (-0.015, 3.71), (0.015, 3.71), (0.045, 3.705), (0.075, 3.69), (0.092, 3.668)]
    face_strip(Hd, must, 0.03, 0.022, "stubble", widths=[0.6, 0.9, 1.0, 0.9, 0.9, 1.0, 0.9, 0.6])
    face_strip(Hd, [(x, z + 0.006) for x, z in must[1:-1]], 0.016, 0.03, "stubble_dark", widths=[0.6, 1.0, 1.0, 1.0, 1.0, 0.6])


CIGAR_ROOT = face_pt(0.062, 3.681, 0.006)        # in the corner of his mouth, on his left
CIGAR_DIR = Vector((0.42, -0.86, -0.28)).normalized()
CIGAR_LEN = 0.24


def cigar_tip():
    return CIGAR_ROOT + CIGAR_DIR * CIGAR_LEN


def build_cigar(parts):
    """The cigar in the corner of his mouth, on his left, pointing forward and a little down; its tip glows."""
    Cg = Part("cigar", rigid("cigar"))
    a = CIGAR_ROOT - CIGAR_DIR * 0.02
    b = CIGAR_ROOT + CIGAR_DIR * (CIGAR_LEN - 0.035)
    sweep(Cg, [a, a.lerp(b, 0.5), b], 0.026, 6, "cigar", taper=[0.85, 1.0, 1.0])
    rings_loft(Cg, [ring_at(b, CIGAR_DIR, 0.024, 0.024, 6, rot=math.pi / 6),
                    ring_at(b + CIGAR_DIR * 0.035, CIGAR_DIR, 0.02, 0.02, 6, rot=math.pi / 6)], "ember", cap1="ember")
    rings_loft(Cg, [ring_at(a.lerp(b, 0.18), CIGAR_DIR, 0.029, 0.029, 6, rot=math.pi / 6),
                    ring_at(a.lerp(b, 0.3), CIGAR_DIR, 0.029, 0.029, 6, rot=math.pi / 6)], "gold")   # the band
    parts.append(Cg)


CROWN = ((4.07, 0.245, 0.262, 0.015), (4.15, 0.31, 0.33, -0.02), (4.25, 0.36, 0.37, -0.04), (4.29, 0.36, 0.37, -0.04),
         (4.32, 0.3, 0.31, -0.03))


def build_cap(parts):
    """The navy officer's cap: the ivory band round the head, the crown wider than it, flat on top and a little tilted
    forward, the black peak over his brow, the gold anchor and wave on the front of the crown."""
    T = Part("cap", rigid("head"))
    tilt = Matrix.Rotation(-0.06, 3, "X")
    O = Vector((0, 0.0, 4.0))

    def t(p):
        return O + tilt @ (Vector(p) - O)
    band = [[t(p) for p in ring((0, 0.015, z), 0.245, 0.262, 16, rot=math.pi / 16)] for z in (3.97, 4.07)]
    rings_loft(T, band, "band")
    crown = [[t(p) for p in ring((0, yc, z), rx, ry, 16, rot=math.pi / 16, p=2.3)] for z, rx, ry, yc in CROWN]
    vs = rings_loft(T, crown, "cap")
    top = T.v(t((0, -0.03, 4.33)))
    for j in range(16):
        T.face([vs[-1][j], vs[-1][(j + 1) % 16], top], "cap")
    # the peak: a curved black plate over the brow, a little down
    pk = []
    for k in range(9):
        a = math.radians(-90 - 60 + 120 * k / 8)
        p0 = Vector((math.cos(a) * 0.235, 0.015 + math.sin(a) * 0.252, 3.975))
        out = Vector((math.cos(a), math.sin(a), 0))
        reach = 0.17 * max(0.0, -math.sin(a)) ** 0.7
        pk.append((p0, p0 + out * reach + Vector((0, 0, -0.06 * max(0.0, -math.sin(a))))))
    for k in range(8):
        (a0, a1), (b0, b1) = pk[k], pk[k + 1]
        va, vb, vc, vd = (T.v(t(p)) for p in (a0, b0, b1, a1))
        T.face([va, vb, vc, vd], "visor")
        ua, ub, uc, ud = (T.v(t(p + Vector((0, 0, -0.025)))) for p in (a0, b0, b1, a1))
        T.face([ud, uc, ub, ua], "visor")
        T.face([vd, vc, uc, ud], "visor")
    # a gold cord over the peak
    cord = [t(Vector((math.cos(a) * 0.245, 0.015 + math.sin(a) * 0.262, 4.0))) for a in (math.radians(d) for d in range(-150, -29, 15))]
    sweep(T, cord, 0.012, 4, "gold")
    # the emblem: the anchor and its wave, gold, flat on the front of the crown, in its middle. The crown flares out
    # as it rises, so its front faces forward and a little down: the point and the slope are taken from its rings
    # (the front of a ring of 16 is the flat between its two front corners, at 0.983 of its depth)
    def front(z):
        for (z0, rx0, ry0, y0), (z1, rx1, ry1, y1) in zip(CROWN, CROWN[1:]):
            if z0 <= z <= z1:
                u = (z - z0) / (z1 - z0)
                return y0 + (y1 - y0) * u - 0.983 * (ry0 + (ry1 - ry0) * u)
        return None
    zc = 4.18
    slope = (front(zc + 0.02) - front(zc - 0.02)) / 0.04
    up = (tilt @ Vector((0, slope, 1))).normalized()
    nrm = (tilt @ Vector((0, -1, -slope))).normalized()
    c = t((0, front(zc), zc))
    side = up.cross(nrm).normalized()
    M3 = Matrix((side, up, nrm)).transposed()

    def piece(dx, dz, w, h, rot=0.0):
        box(T, c + side * dx + up * dz + nrm * 0.008, (w, h, 0.016), "gold", rot=M3 @ Matrix.Rotation(rot, 3, "Z"))
    piece(0, 0.012, 0.022, 0.12)                      # the shank
    piece(0, 0.058, 0.07, 0.018)                      # the stock
    piece(0, 0.084, 0.03, 0.03)                       # the ring
    for sx in (-1, 1):
        piece(sx * 0.028, -0.04, 0.052, 0.018, rot=sx * 0.55)  # the arms, curving up
        piece(sx * 0.052, -0.022, 0.018, 0.034)                # the flukes
        piece(sx * 0.04, -0.082, 0.085, 0.018, rot=-sx * 0.32)  # the wave below: a wide chevron
    parts.append(T)


# ====================================================================== arms, hands
def hand_frame(sx, wr, tip):
    a = (tip - wr).normalized()
    i = Vector((-sx, 0.0, 0.0))
    i = (i - a * i.dot(a)).normalized()
    f = a.cross(i) * (-1.0 if sx > 0 else 1.0)
    if f.y > 0:
        f = -f
    return a, i, f


def pinch_point_r():
    """Between the right hand's thumb and fingers (where he holds his quill), at rest: the left's, mirrored."""
    wr = WR["r"]
    tip = wr + (wr - EL["r"]).normalized() * 0.3
    a, i, f = hand_frame(-1, wr, tip)
    return wr + a * 0.3 + f * 0.1 + i * 0.06


def quill_axis():
    """The quill's direction in his right hand at rest (nib first): along the fingers, its feather back over the hand."""
    wr = WR["r"]
    tip = wr + (wr - EL["r"]).normalized() * 0.3
    a, i, f = hand_frame(-1, wr, tip)
    return (a - f * 0.35 - i * 0.25).normalized()


def build_quill(parts):
    """(04/12) His quill, in his right hand when he writes at his desk: a long white feather, its shaft, a dark nib."""
    Q = Part("quill", rigid("quill"))
    p, d = pinch_point_r(), quill_axis()
    nib, top = p + d * 0.14, p - d * 0.66
    sweep(Q, [nib, p + d * 0.08], 0.008, 4, "belt", taper=[0.3, 1.0])
    sweep(Q, [p + d * 0.08, p.lerp(top, 0.4), top], 0.011, 5, "band", taper=[1.0, 0.9, 0.5])
    _, u, v = frame(d)
    for k in range(6):
        t0, t1 = 0.2 + k * 0.13, 0.33 + k * 0.13
        c0, c1 = p - d * (0.66 * t0), p - d * (0.66 * min(1.0, t1))
        wdt = 0.05 * math.sin(math.pi * (0.2 + 0.8 * (k + 0.5) / 6))
        Q.face([Q.v(q) for q in (c0 + u * 0.004, c1 + u * 0.004, c1 + u * (wdt + 0.004) - d * 0.02, c0 + u * (wdt * 0.8 + 0.004))], "coat")
        Q.face([Q.v(q) for q in (c0 - u * 0.004, c0 - u * (wdt * 0.6 + 0.004), c1 - u * (wdt * 0.8 + 0.004) - d * 0.02, c1 - u * 0.004)], "coat")
    parts.append(Q)


def pinch_point():
    """Between the left hand's thumb and fingers (where it takes the cigar), at rest."""
    wr = WR["l"]
    tip = wr + (wr - EL["l"]).normalized() * 0.3
    a, i, f = hand_frame(1, wr, tip)
    return wr + a * 0.3 + f * 0.1 + i * 0.06


_C = Matrix(((1, 0, 0), (0, 0, 1), (0, -1, 0)))       # Minecraft's model axes -> Blender's


def fk(bones, rots, offs, name):
    """Where bone `name` is in a pose of the game's convention (rots per bone, offs in pixels): its head's position
    and its rotation, in the rest's frame (bones: rest heads and parents, as the armature's)."""
    chain = []
    b = bones[name]
    while b is not None:
        chain.append(b)
        b = b.parent
    chain.reverse()
    W = Matrix.Identity(3)
    pos = None
    prev = None
    for b in chain:
        h = b.head_local.copy()
        o = _C @ Vector(offs.get(b.name, (0, 0, 0))) / 16.0
        pos = h + o if prev is None else pos + W @ (h - prev.head_local + o)
        rx, ry, rz = rots.get(b.name, (0, 0, 0))
        W = W @ (_C @ (Matrix.Rotation(rz, 3, "Z") @ Matrix.Rotation(ry, 3, "Y") @ Matrix.Rotation(rx, 3, "X")) @ _C.inverted())
        prev = b
    return pos, W


def relaxed_hand(part, sx, wr, tip, curl0=0.85):
    """A big gloved hand, the fingers half closed (his hands at rest on the sheet)."""
    a, i, f = hand_frame(sx, wr, tip)
    M = Matrix((i, f, a)).transposed()
    box(part, wr + a * 0.15 + i * 0.01, (0.12, 0.27, 0.26), "glove", rot=M)
    box(part, wr + a * 0.02, (0.17, 0.25, 0.1), "glove", rot=M)                    # the glove's cuff
    box(part, wr + a * 0.03 - i * 0.09, (0.04, 0.07, 0.07), "gold", rot=M)        # a brass stud on the cuff
    for k, off in enumerate((0.1, 0.034, -0.034, -0.1)):
        base = wr + a * 0.27 + f * off
        curl = curl0 + 0.08 * k
        d1 = (a * math.cos(curl) + i * math.sin(curl)).normalized()
        d2 = (a * math.cos(curl * 2.6) + i * math.sin(curl * 2.6)).normalized()
        m = base + d1 * 0.13
        sweep(part, [base - a * 0.03, m, m + d2 * 0.11], 0.038, 4, "glove", taper=[1.0, 0.95, 0.85])
    tb = wr + a * 0.1 + f * 0.13 + i * 0.04
    t1 = tb + (a * 0.5 + f * 0.7 + i * 0.35).normalized() * 0.11
    t2 = t1 + (a * 0.7 + f * 0.2 + i * 0.6).normalized() * 0.1
    sweep(part, [tb, t1, t2], 0.041, 4, "glove", taper=[1.0, 0.95, 0.85])


def fist_on_grip(part, sx, wr, tip, grip):
    """The right fist closed round the sabre's grip (along y through `grip`)."""
    a, i, f = hand_frame(sx, wr, tip)
    g = Vector((0.0, 1.0, 0.0))
    ia = (i - g * i.dot(g)).normalized()
    aa = (a - g * a.dot(g) - ia * a.dot(ia)).normalized()
    M = Matrix((ia, g, aa)).transposed()
    box(part, grip - ia * 0.1 - aa * 0.04, (0.11, 0.29, 0.24), "glove", rot=M)
    box(part, wr + a * 0.02, (0.17, 0.25, 0.1), "glove", rot=Matrix((i, f, a)).transposed())
    rho = 0.05 + 0.04

    def at(theta, y, r=rho):
        th = math.radians(theta)
        return grip + ia * (-r * math.cos(th)) + aa * (r * math.sin(th)) + g * y
    for k in range(4):
        y = -0.1 + k * 0.067
        pts = [at(th, y, rho + (0.026 if th < 30 else 0.0)) for th in (-10, 40, 95, 150, 200)]
        sweep(part, pts, 0.037, 4, "glove", taper=[1.0, 1.05, 1.0, 0.95, 0.85])
    thumb = [at(th, y, rho + 0.026) for th, y in ((300, -0.105), (262, -0.13), (225, -0.14))]
    sweep(part, [grip - ia * 0.1 - aa * 0.09 + g * (-0.09)] + thumb, 0.04, 4, "glove", taper=[1.0, 1.0, 0.95, 0.85])


def build_arms(parts):
    for s in ("r", "l"):
        sx = -1 if s == "r" else 1
        sh, el, wr = SH[s], EL[s], WR[s]
        A = Part("arm_" + s, chain([("chest", Vector((sx * 0.4, 0, 3.4))), ("arm_" + s, sh), ("forearm_" + s, el), ("hand_" + s, wr)], 0.13))
        ua, fa = el - sh, wr - el
        uan = ua.normalized()
        out = Vector((sx, 0, 0))
        down = Vector((0, 0, -1))

        def tilt(w):
            return (uan * w + down * (1 - w)).normalized()
        cap = Vector((sx * 0.66, 0.02, 3.44))
        rings = [bring(cap, Vector((-0.25 * sx, 0, -1)).normalized(), 0.25, 0.23, 0.3),
                 bring(sh + ua * 0.22 - out * 0.03, tilt(0.4), 0.26, 0.23, 0.3),
                 bring(sh + ua * 0.55 - out * 0.02, tilt(0.8), 0.25, 0.22, 0.3),
                 bring(sh + ua * 0.85, uan, 0.235, 0.215, 0.3),
                 bring(el, uan + fa.normalized(), 0.215, 0.205, 0.36),
                 bring(el.lerp(wr, 0.35), fa, 0.225, 0.215, 0.3),
                 bring(el.lerp(wr, 0.97), fa, 0.2, 0.195, 0.3)]
        rings_loft(A, rings, "jacket", cap0="jacket", cap1="glove")
        box(A, el + Vector((0, 0.17, 0.02)), (0.19, 0.08, 0.12), "jacket", rot=Matrix.Rotation(sx * 0.15, 3, "Y"))
        # the gold band on the forearm and the cuff's
        for t0, t1 in ((0.42, 0.52), (0.8, 0.88)):
            c0, c1 = el.lerp(wr, t0), el.lerp(wr, t1)
            rings_loft(A, [bring(c0, fa, 0.235, 0.225), bring(c1, fa, 0.235, 0.225)], "gold")
        parts.append(A)
        tip = wr + (wr - el).normalized() * 0.3
        if s == "r":
            parts.append(Part("hand_r", rigid("hand_r")))
            Op = Part("palm_r", rigid("palm_r"))
            relaxed_hand(Op, sx, wr, tip)
            parts.append(Op)
            Fi = Part("fist_r", rigid("fist_r"))
            fist_on_grip(Fi, sx, wr, tip, sabre_grip())
            parts.append(Fi)
        else:
            Hl = Part("hand_l", rigid("hand_l"))
            relaxed_hand(Hl, sx, wr, tip, curl0=0.9)
            parts.append(Hl)


def build_epaulettes(parts):
    """Square gold boards on the shoulders (over the coat), bevelled, three dark bars across, a raised rim."""
    for s in ("r", "l"):
        sx = -1 if s == "r" else 1
        E = Part("epaulette_" + s, rigid("epaulette_" + s))
        c = EPAULETTE[s]
        R = Matrix.Rotation(sx * 0.22, 3, "Y")
        box(E, c, (0.4, 0.5, 0.13), "gold", rot=R)
        box(E, c + R @ Vector((0, 0, 0.07)), (0.36, 0.44, 0.02), "gold", rot=R)
        for y in (-0.13, 0.0, 0.13):
            box(E, c + R @ Vector((0, y, 0.083)), (0.3, 0.06, 0.012), "bar", rot=R)
        # the board's front edge, turned down a little, and a button by the collar
        box(E, c + R @ Vector((-sx * 0.15, 0, 0.08)), (0.06, 0.06, 0.04), "gold", rot=R)
        parts.append(E)


EPAULETTE = {"r": Vector((-0.72, 0.03, 3.56)), "l": Vector((0.72, 0.03, 3.56))}


# ====================================================================== legs, boots
def build_legs(parts):
    for s in ("r", "l"):
        sx = -1 if s == "r" else 1
        hp, kn, an = HIP[s], KN[s], AN[s]
        L = Part("leg_" + s, chain([("pelvis", Vector((sx * 0.1, 0, 2.3))), ("thigh_" + s, hp), ("shin_" + s, kn), ("foot_" + s, an)], 0.11))
        th = kn - hp
        down_k = (an - kn).normalized()
        rings = [bring(hp + Vector((0, 0, 0.16)), th, 0.3, 0.29, 0.3), bring(hp.lerp(kn, 0.45), th, 0.285, 0.275, 0.3),
                 bring(kn + Vector((0, 0, 0.14)), th, 0.24, 0.24, 0.32), bring(kn + Vector((0, 0.01, 0.0)), down_k, 0.235, 0.235, 0.32),
                 bring(kn + Vector((0, 0.0, -0.16)), down_k, 0.225, 0.225, 0.32)]
        rings_loft(L, rings, "trousers", cap0="trousers", cap1="trousers")
        # the band at the knee
        rings_loft(L, [bring(kn + Vector((0, 0, z)), down_k, 0.255, 0.255, 0.32) for z in (0.07, -0.07)], "trousers", cap0="trousers", cap1="trousers")
        box(L, kn + Vector((0, -0.21, 0.0)), (0.22, 0.08, 0.16), "boot", rot=Matrix.Rotation(-0.2, 3, "X"))
        # the boot: a wide straight shaft, a thick cuff at the top, the strap with brass rivets at the ankle
        down = Vector((0, 0, -1))
        top = kn.z - 0.2
        boot = [bring(Vector((an.x, kn.y, top)), down, 0.25, 0.26), bring(kn.lerp(an, 0.65), down, 0.26, 0.27),
                bring(an + Vector((0, 0, 0.06)), down, 0.27, 0.28)]
        rings_loft(L, boot, "boot", cap0="boot", cap1="boot")
        cuff = [bring(Vector((an.x, kn.y, top + z)), down, r, r) for z, r in ((0.02, 0.27), (-0.03, 0.29), (-0.2, 0.29), (-0.24, 0.27))]
        rings_loft(L, cuff, "boot", cap0="boot", cap1="boot")
        strap = [bring(an + Vector((0, 0, z)), down, 0.29, 0.3) for z in (0.2, 0.08)]
        rings_loft(L, strap, "belt", cap0="belt", cap1="belt")
        for a in (-0.7, 0.0, 0.7):
            p = an + Vector((sx * 0.29 * math.sin(a + sx * 0.6), -0.3 * math.cos(a + sx * 0.6), 0.14))
            box(L, p, (0.05, 0.05, 0.05), "gold")
        parts.append(L)
        Ft = Part("foot_" + s, chain([("shin_" + s, an + Vector((0, 0, 0.2))), ("foot_" + s, an)], 0.05))
        x0 = an.x
        prof = [(0.26, 0.0, 0.36), (0.06, 0.0, 0.4), (-0.16, 0.0, 0.3), (-0.38, 0.0, 0.22), (-0.55, 0.02, 0.18)]
        rings = []
        for y, z0, h in prof:
            w = 0.235 if y > -0.3 else 0.25
            rings.append([Vector((x0 - w, y, z0 + 0.07)), Vector((x0 + w, y, z0 + 0.07)), Vector((x0 + w * 0.9, y, z0 + h)), Vector((x0 - w * 0.9, y, z0 + h))])
        rings_loft(Ft, rings, "boot", cap0="boot", cap1="boot")
        box(Ft, (x0, -0.15, 0.04), (0.52, 0.86, 0.08), "sole")
        box(Ft, (x0, 0.17, 0.1), (0.48, 0.2, 0.14), "sole")              # the heel
        parts.append(Ft)


# ====================================================================== the coat (cape), its own skeleton
# Rows from the neckline down to the hem: z, half width, half depth, centre y, the front edge's angle (degrees from
# the front), squareness. Over the shoulders the front edge runs from the collar out over the shoulder (under the
# epaulette) and round behind the arm: under the epaulettes every bit of cloth hangs behind the arms (Alexandre).
COAT_ROWS = [
    (3.6, 0.27, 0.26, 0.02, 38, 2.0),
    (3.55, 0.6, 0.38, 0.03, 52, 2.2),
    (3.47, 0.97, 0.48, 0.05, 72, 2.4),
    (3.18, 1.12, 0.5, 0.1, 98, 2.4),
    (2.75, 1.15, 0.52, 0.12, 101, 2.4),
    (2.25, 1.18, 0.55, 0.14, 101, 2.4),
    (1.7, 1.23, 0.6, 0.15, 99, 2.4),
    (1.2, 1.29, 0.65, 0.17, 97, 2.4),
    (0.8, 1.35, 0.7, 0.18, 95, 2.4),
]
COAT_THICK = 0.05
SLIT_TOP = 1.5                                   # the slit up the middle of the back, from the hem
PANELS = [("side_r", -116.0), ("back_r", -160.0), ("back_l", 160.0), ("side_l", 116.0)]
SEG_Z = [3.02, 2.32, 1.55, 0.8]                  # the panels' segments: from the shoulders down to the hem
SLEEVES = {"r": (Vector((-1.0, 0.36, 3.22)), Vector((-1.07, 0.4, 2.18))), "l": (Vector((1.0, 0.36, 3.22)), Vector((1.07, 0.4, 2.18)))}


def coat_row(z):
    for r0, r1 in zip(COAT_ROWS, COAT_ROWS[1:]):
        if r1[0] <= z <= r0[0]:
            u = (r0[0] - z) / (r0[0] - r1[0])
            return tuple(a + (b - a) * u for a, b in zip(r0, r1))
    return COAT_ROWS[0] if z > COAT_ROWS[0][0] else COAT_ROWS[-1]


def coat_point(phi, row, off=0.0):
    """phi: degrees from the front, + to his left; on the row's superellipse, pushed out by off."""
    z, rx, ry, yc, edge, p = row
    a = math.radians(phi)
    s, c = math.sin(a), -math.cos(a)
    x = math.copysign(abs(s) ** (2.0 / p), s) * (rx + off)
    y = math.copysign(abs(c) ** (2.0 / p), c) * (ry + off)
    return Vector((x, yc + y, z))


def _smooth(u):
    u = max(0.0, min(1.0, u))
    return u * u * (3 - 2 * u)


def coat_weights(p):
    """The top (above the armpits) on the coat's root bone; below, a smooth mix of the four panels (by the angle round
    him) and of their three segments (by height). The two halves of the back part below the slit's top."""
    p = Vector(p)
    z = p.z
    row = coat_row(z)
    phi = math.degrees(math.atan2(p.x, -(p.y - row[3])))
    top_w = _smooth((z - (SEG_Z[0] - 0.16)) / 0.32)
    out = {}
    if top_w > 0:
        # over the shoulders the cloth rides on them (it rises when he lifts his arm, never cut through)
        sh = _smooth((abs(p.x) - 0.42) / 0.35) * _smooth((z - 3.12) / 0.25) * 0.85
        out["coat"] = top_w * (1 - sh)
        if sh > 0:
            out["shoulder_" + ("l" if p.x > 0 else "r")] = top_w * sh
    rest = 1.0 - top_w
    if rest <= 0:
        return out
    # panels by angle; the back's two halves mixed across the middle above the slit, apart below it
    split = _smooth((SLIT_TOP + 0.1 - z) / 0.2)            # 1 below the slit's top
    aw = {}
    for name, c in PANELS:
        d = abs(phi - c)
        d = min(d, 360 - d)
        aw[name] = max(0.0, 1.0 - d / 50.0) ** 1.5
    if abs(phi) > 140:
        left = p.x > 0
        mix = 0.5 + 0.5 * max(-1.0, min(1.0, p.x / 0.35))
        if split > 0.5:
            mix = 1.0 if left else 0.0
        aw["back_l"], aw["back_r"] = mix * max(aw["back_l"], aw["back_r"], 0.4), (1 - mix) * max(aw["back_l"], aw["back_r"], 0.4)
    tot = sum(aw.values()) or 1.0
    # segments by height, cross-faded at their joints
    bl = 0.14
    u1 = _smooth((SEG_Z[1] + bl - z) / (2 * bl))
    u2 = _smooth((SEG_Z[2] + bl - z) / (2 * bl))
    seg = (1 - u1, u1 * (1 - u2), u2)
    for name, w in aw.items():
        if w <= 0:
            continue
        for k in range(3):
            if seg[k] > 0:
                out["coat_%s_%d" % (name, k)] = out.get("coat_%s_%d" % (name, k), 0) + w / tot * rest * seg[k]
    s = sum(out.values()) or 1.0
    return {b: w / s for b, w in out.items()}


def build_coat(parts):
    """The ivory coat laid on his shoulders (its own piece), the navy lining, the tall collar, the emblem, the slit,
    the empty sleeves."""
    ncol = 14
    zs = [r[0] for r in COAT_ROWS]
    # more rows in the long fall, for the bends of the panels
    rows = []
    for r0, r1 in zip(COAT_ROWS, COAT_ROWS[1:]):
        n = 1 if r0[0] - r1[0] < 0.3 else 3
        for k in range(n):
            rows.append(coat_row(r0[0] - (r0[0] - r1[0]) * k / n))
    rows.append(COAT_ROWS[-1])
    for side in (1, -1):                        # his left half, then his right half: they meet down the back
        P = Part("coat_" + ("l" if side > 0 else "r"), coat_weights)
        outer, inner = [], []
        for i, row in enumerate(rows):
            z, rx, ry, yc, edge, p = row
            o_row, i_row = [], []
            for j in range(ncol + 1):
                v = j / ncol
                phi = side * (edge + (180.0 - edge) * v)
                zz = z
                if row is rows[-1]:                 # the hem: a little longer at the back, faint points
                    zz = z - 0.05 * v - (0.03 if j % 2 else 0.0)
                gap = 0.012 if (z < SLIT_TOP and j == ncol) else 0.0
                q = coat_point(phi, row, COAT_THICK) + Vector((side * gap, 0, zz - z))
                qi = coat_point(phi, row, 0.0) + Vector((side * gap, 0, zz - z))
                if j == ncol and z >= SLIT_TOP:      # the back's middle: shared by both halves (merged)
                    q.x, qi.x = 0.0, 0.0
                o_row.append(q)
                i_row.append(qi)
            outer.append(o_row)
            inner.append(i_row)
        if side < 0:                                 # the right half's faces turn the other way
            outer = [list(reversed(r)) for r in outer]
            inner = [list(reversed(r)) for r in inner]
        shell(P, outer, inner, "coat", "lining", edge="coat")
        parts.append(P)
    # the tall collar, standing round the back and the sides of the neck, turned out at the top, open in front
    Cl = Part("coat_collar", rigid("coat"))
    arcs = [[Vector((math.cos(a) * rx, 0.07 + math.sin(a) * ry, z + 0.05 * max(0.0, math.sin(a))))
             for a in (math.radians(d) for d in range(-20, 201, 13))]
            for z, rx, ry in ((3.56, 0.32, 0.31), (3.68, 0.35, 0.33), (3.78, 0.42, 0.39), (3.85, 0.52, 0.47))]
    inner = [[Vector((p.x * 0.87, 0.07 + (p.y - 0.07) * 0.87, p.z)) for p in arc] for arc in arcs]
    shell(Cl, arcs, inner, "coat", "lining", edge="coat")
    parts.append(Cl)
    # the emblem on the back: the anchor over a wave (navy), lying on the cloth
    Em = Part("coat_emblem", coat_weights)

    def on_back(x, z, w, h, rot=0.0):
        row = coat_row(z)
        lo, hi = 90.0, 180.0                        # the angle whose point on the cloth is x across
        for _ in range(40):
            mid = (lo + hi) / 2
            if coat_point(mid, row, COAT_THICK).x > abs(x):
                lo = mid
            else:
                hi = mid
        phi = math.copysign(lo, x) if x else 180.0
        c = coat_point(phi, row, COAT_THICK + 0.012)
        box(Em, c, (w, 0.02, h), "emblem", rot=Matrix.Rotation(rot, 3, "Y"))
    on_back(0.0, 2.9, 0.09, 0.56)                    # the shank
    on_back(0.0, 3.1, 0.4, 0.075)                    # the stock
    on_back(0.0, 3.22, 0.13, 0.11)                   # the ring
    for sx in (-1, 1):
        on_back(sx * 0.15, 2.64, 0.3, 0.08, rot=sx * 0.5)          # the arms, up to the flukes
        on_back(sx * 0.3, 2.74, 0.08, 0.16)
        on_back(sx * 0.2, 2.4, 0.46, 0.085, rot=-sx * 0.38)       # the wave: a wide chevron
        on_back(sx * 0.2, 2.26, 0.46, 0.085, rot=-sx * 0.38)
    parts.append(Em)
    # the empty sleeves: flattened tubes hanging behind the arms from the coat's shoulders, open below (lining)
    for s, (top, bot) in SLEEVES.items():
        sx = -1 if s == "r" else 1
        Sl = Part("sleeve_" + s, chain([("coat", top + Vector((0, 0, 0.2))), ("sleeve_%s_0" % s, top), ("sleeve_%s_1" % s, top.lerp(bot, 0.5))], 0.1))
        axis = (bot - top).normalized()
        rings = []
        for t, w, d in ((0.0, 0.15, 0.09), (0.2, 0.16, 0.1), (0.55, 0.17, 0.1), (0.85, 0.18, 0.11), (1.0, 0.19, 0.12)):
            c = top.lerp(bot, t)
            rings.append(ring_at(c, axis, w, d, 8, rot=0.0))
        inner_r = [ring_at(bot - axis * 0.02, axis, 0.15, 0.08, 8), ring_at(bot - axis * 0.25, axis, 0.13, 0.07, 8)]
        vs = rings_loft(Sl, rings, "coat")
        vi = rings_loft(Sl, inner_r, "lining", cap1="lining")
        for j in range(8):
            Sl.face([vs[-1][j], vi[0][j], vi[0][(j + 1) % 8], vs[-1][(j + 1) % 8]], "lining")
        # the cuff of the sleeve
        rings_loft(Sl, [ring_at(bot - axis * 0.12, axis, 0.2, 0.125, 8), ring_at(bot - axis * 0.0, axis, 0.205, 0.13, 8)], "coat")
        parts.append(Sl)


# ====================================================================== the sword of fire
# Bigger than an officer's sabre (Alexandre, 29/11: "plus grande et impressionnante, une épée de feu"): a broad, heavy,
# curved blade of dark steel, its edge glowing like molten rock, a vein of lava down each flat; a big brass guard whose
# quillons rise like flames; a grip long enough for both hands.
BLADE_L = 1.85
BLADE_W = 0.15
GRIP_MID = 0.17
GRIP_L = 0.46
# (29/11, Alexandre: the sheathed sword went into his chest) worn on the left hip, slanted: the hilt in front of the
# belt, its grip rising forward and across towards his right hand (drawn across the body), the scabbard going down
# and back outside the left leg
HILT = Vector((0.4, -0.5, 2.46))
SCAB_DIR = Vector((0.22, 0.44, -0.87))


def sabre_grip():
    wr, el = WR["r"], EL["r"]
    return wr + (wr - el).normalized() * 0.13


def blade_row(u):
    """The blade's section at u (0 at the guard, 1 at the point), in the sword's frame: (s, back z, edge z, thickness)."""
    s = BLADE_L * u
    rise = 0.16 * u ** 2                                  # the curve: the point rises
    if u < 0.82:
        w = BLADE_W * (1.0 + 0.25 * math.sin(math.pi * u / 0.82) - 0.15 * u)   # broadening towards the clip
    else:
        w = BLADE_W * 1.03 * max(0.0, 1.0 - (u - 0.82) / 0.18) ** 0.8
    t = 0.03 * (1.0 - 0.45 * u)
    return s, rise + w * 0.32, rise - w * 0.68, t


def build_sabre(part, M4, blade=True):
    """In its own frame: grip along +y behind the guard, the blade along -y, its back up (+z), curved."""
    def P(x, y, z):
        return (M4 @ Vector((x, y, z, 1.0))).to_3d()
    R3 = M4.to_3x3()
    if blade:
        steps = 18
        rows = []
        for i in range(steps + 1):
            s, back, edge, t = blade_row(i / steps)
            band = edge + (back - edge) * 0.26             # where the glowing edge starts
            mid = edge + (back - edge) * 0.62
            rows.append([(t, -s, back), (t * 0.9, -s, mid), (t * 0.45, -s, band), (0.004, -s, edge), (-0.004, -s, edge),
                         (-t * 0.45, -s, band), (-t * 0.9, -s, mid), (-t, -s, back)])
        vs = [[part.v(P(*p)) for p in r] for r in rows]
        n = 8
        for i in range(steps):
            for j in range(n):
                m = "ember" if j in (2, 3, 4) else "blade"
                part.face([vs[i][j], vs[i][(j + 1) % n], vs[i + 1][(j + 1) % n], vs[i + 1][j]], m)
        part.face(list(reversed(vs[0])), "blade")
        # the vein of lava down each flat, from the guard to two thirds of the blade
        for sx in (1, -1):
            for i in range(1, int(steps * 0.72)):
                s0, b0, e0, t0 = blade_row(i / steps)
                s1, b1, e1, t1 = blade_row((i + 1) / steps)
                m0, m1 = e0 + (b0 - e0) * 0.66, e1 + (b1 - e1) * 0.66
                hw = 0.011 * (1.0 + 0.6 * math.sin(i * 1.7))          # a crack, not a stripe: it swells and narrows
                q = [part.v(P(sx * (t0 * 0.9 + 0.003), -s0, m0 - hw)), part.v(P(sx * (t1 * 0.9 + 0.003), -s1, m1 - hw)),
                     part.v(P(sx * (t1 * 0.9 + 0.003), -s1, m1 + hw)), part.v(P(sx * (t0 * 0.9 + 0.003), -s0, m0 + hw))]
                part.face(q if sx > 0 else list(reversed(q)), "magma")
    # the guard: a heavy brass shell, two quillons rising like flames, the knuckle bow round the fist
    box(part, P(0, 0.01, 0.0), (0.12, 0.07, 0.3), "gold", rot=R3)
    for sz in (1, -1):
        sweep(part, [P(0, 0.0, sz * 0.14), P(0, -0.06, sz * 0.22), P(0, -0.15, sz * 0.25), P(0, -0.2, sz * 0.31)], 0.026, 4, "gold",
              taper=[1.0, 0.9, 0.7, 0.35])
    sweep(part, [P(0, 0.02, -0.15), P(0, 0.1, -0.2), P(0, 0.28, -0.21), P(0, 0.44, -0.15), P(0, GRIP_L + 0.04, -0.05)], 0.026, 4, "gold")
    # the long grip, wrapped, and a heavy pommel
    ax = R3 @ Vector((0, 1, 0))
    for k in range(7):
        y0 = 0.05 + k * 0.06
        rings_loft(part, [ring_at(P(0, y0, 0.0), ax, r, r, 8) for r in (0.045, 0.052)] +
                   [ring_at(P(0, y0 + 0.055, 0.0), ax, 0.045, 0.045, 8)], "grip", cap0="grip", cap1="grip")
    rings_loft(part, [ring_at(P(0, y, 0.0), ax, r, r, 8, rot=math.pi / 8)
                      for y, r in ((GRIP_L, 0.055), (GRIP_L + 0.02, 0.07), (GRIP_L + 0.08, 0.065), (GRIP_L + 0.1, 0.04))], "gold", cap0="gold", cap1="gold")


def _scabbard_rot():
    d = SCAB_DIR.normalized()
    xw = Vector((-1.0, 0.0, 0.0))
    xw = (xw - d * xw.dot(d)).normalized()
    yw = -d
    zw = xw.cross(yw)
    return Matrix((xw, yw, zw)).transposed().to_4x4()


def build_weapons(parts):
    wr, el = WR["r"], EL["r"]
    grip = sabre_grip()
    S = Part("sabre", rigid("sabre"))
    build_sabre(S, Matrix.Translation(grip + Vector((0.0, -GRIP_MID, 0.0))))
    parts.append(S)
    M4 = Matrix.Translation(HILT) @ _scabbard_rot()
    Hs = Part("hilt_sheathed", rigid("hilt_sheathed"))
    build_sabre(Hs, M4, blade=False)
    parts.append(Hs)

    def Pp(x, y, z):
        return (M4 @ Vector((x, y, z, 1.0))).to_3d()
    Sc = Part("scabbard", rigid("scabbard"))
    rows = []
    steps = 8
    for i in range(steps + 1):
        u = min(1.0, i / steps * 1.01)
        s, back, edge, t = blade_row(min(u, 0.82))
        s = (BLADE_L + 0.03) * (i / steps)
        rows.append([Pp(0.05, -s, back + 0.025), Pp(0.05, -s, edge - 0.025), Pp(-0.05, -s, edge - 0.025), Pp(-0.05, -s, back + 0.025)])
    rings_loft(Sc, rows, "scabbard", cap0="gold", cap1="gold", mats=lambda i, j, c: "gold" if i in (0, 3, 7) else None)
    # the scabbard glows through its seams (the blade inside is hot)
    for i in (1, 2, 4, 5, 6):
        a, b = rows[i], rows[i + 1]
        mid0, mid1 = (a[1] + a[2]) / 2, (b[1] + b[2]) / 2
        box(Sc, mid0.lerp(mid1, 0.5), (0.11, 0.02, 0.02), "ember")
    # the frog: a strap from the belt to the scabbard's mouth
    box(Sc, HILT + Vector((0.02, 0.06, 0.02)), (0.07, 0.04, 0.16), "belt")
    parts.append(Sc)


# ====================================================================== skeleton
BONES = {}


def define_bones():
    B = BONES
    B.clear()
    B["pelvis"] = ((0, 0, 2.05), (0, 0, 2.45), None)
    B["torso"] = ((0, 0, 2.47), (0, 0, 3.0), "pelvis")
    B["chest"] = ((0, 0, 3.02), (0, 0, 3.52), "torso")
    B["neck"] = ((0, 0.0, 3.54), (0, 0.0, 3.66), "chest")
    B["head"] = (tuple(HEAD_PIVOT), (0, 0.0, 4.3), "neck")
    B["cigar"] = (tuple(hx(CIGAR_ROOT)), tuple(hx(cigar_tip())), "head")
    B["cigar_held"] = (tuple(WR["l"]), tuple(WR["l"] + Vector((0, 0, -0.1))), "hand_l")
    for s, sx in (("r", -1), ("l", 1)):
        B["shoulder_" + s] = ((sx * 0.2, 0.02, 3.42), tuple(SH[s]), "chest")
        B["arm_" + s] = (tuple(SH[s]), tuple(EL[s]), "shoulder_" + s)
        B["epaulette_" + s] = (tuple(EPAULETTE[s]), tuple(EPAULETTE[s] + Vector((0, 0, 0.2))), "shoulder_" + s)
        B["forearm_" + s] = (tuple(EL[s]), tuple(WR[s]), "arm_" + s)
        tip = WR[s] + (WR[s] - EL[s]).normalized() * 0.3
        B["hand_" + s] = (tuple(WR[s]), tuple(tip), "forearm_" + s)
        B["thigh_" + s] = (tuple(HIP[s]), tuple(KN[s]), "pelvis")
        B["shin_" + s] = (tuple(KN[s]), tuple(AN[s]), "thigh_" + s)
        B["foot_" + s] = (tuple(AN[s]), (AN[s].x, -0.5, 0.1), "shin_" + s)
    wr_, er_ = WR["r"], EL["r"]
    ar = (wr_ - er_).normalized()
    B["palm_r"] = (tuple(wr_ + ar * 0.02), tuple(wr_ + ar * 0.3), "hand_r")
    B["quill"] = (tuple(pinch_point_r()), tuple(pinch_point_r() - quill_axis() * 0.5), "hand_r")
    B["fist_r"] = (tuple(wr_ + ar * 0.02), tuple(wr_ + ar * 0.25), "hand_r")
    grip = sabre_grip()
    B["sabre"] = (tuple(grip), tuple(grip + Vector((0, -0.5, 0))), "hand_r")
    B["scabbard"] = (tuple(HILT), tuple(HILT + SCAB_DIR), "pelvis")
    B["hilt_sheathed"] = (tuple(HILT), tuple(HILT + Vector((0, 0, 0.3))), "scabbard")
    # the coat: its root on the chest (the shoulders carry it), four panels of three segments, two sleeves of two
    B["coat"] = ((0, 0.1, 3.5), (0, 0.1, 3.1), "chest")
    for name, c in PANELS:
        parent = "coat"
        for k in range(3):
            h = coat_point(c, coat_row(SEG_Z[k]), COAT_THICK / 2)
            t = coat_point(c, coat_row(SEG_Z[k + 1]), COAT_THICK / 2)
            B["coat_%s_%d" % (name, k)] = (tuple(h), tuple(t), parent)
            parent = "coat_%s_%d" % (name, k)
    for s, (top, bot) in SLEEVES.items():
        mid = top.lerp(bot, 0.5)
        B["sleeve_%s_0" % s] = (tuple(top), tuple(mid), "coat")
        B["sleeve_%s_1" % s] = (tuple(mid), tuple(bot), "sleeve_%s_0" % s)


def make_armature():
    arm = bpy.data.armatures.new("AdmiralRig")
    ob = bpy.data.objects.new("AdmiralRig", arm)
    bpy.context.scene.collection.objects.link(ob)
    bpy.context.view_layer.objects.active = ob
    bpy.ops.object.mode_set(mode="EDIT")
    for name, (h, t, p) in BONES.items():
        b = arm.edit_bones.new(name)
        b.head, b.tail = Vector(h), Vector(t)
        if (b.tail - b.head).length < 1e-4:
            b.tail = b.head + Vector((0, 0, 0.1))
    for name, (h, t, p) in BONES.items():
        if p:
            arm.edit_bones[name].parent = arm.edit_bones[p]
    bpy.ops.object.mode_set(mode="OBJECT")
    return ob


def assemble(parts, rig):
    objs = []
    mats = []
    for n in MATS:
        m = bpy.data.materials.get(n) or bpy.data.materials.new(n)
        c = COLOURS[n]
        m.diffuse_color = (c[0], c[1], c[2], 1.0)
        mats.append(m)
    for P in parts:
        if not P.bm.verts:
            continue
        bmesh.ops.remove_doubles(P.bm, verts=P.bm.verts, dist=1e-5)
        bmesh.ops.recalc_face_normals(P.bm, faces=P.bm.faces)
        me = bpy.data.meshes.new(P.name)
        for m in mats:
            me.materials.append(m)
        P.bm.to_mesh(me)
        ob = bpy.data.objects.new(P.name, me)
        bpy.context.scene.collection.objects.link(ob)
        for vtx in me.vertices:
            for bone, w in P.weights(vtx.co).items():
                if w <= 0.0:
                    continue
                g = ob.vertex_groups.get(bone) or ob.vertex_groups.new(name=bone)
                g.add([vtx.index], w, "REPLACE")
        objs.append(ob)
    bpy.ops.object.select_all(action="DESELECT")
    for ob in objs:
        ob.select_set(True)
    bpy.context.view_layer.objects.active = objs[0]
    bpy.ops.object.join()
    body = bpy.context.view_layer.objects.active
    body.name = "Admiral"
    for f in body.data.polygons:
        f.use_smooth = False
    mod = body.modifiers.new("rig", "ARMATURE")
    mod.object = rig
    body.parent = rig
    return body


def build():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    define_bones()
    parts = []
    build_body(parts)
    build_head(parts)
    build_arms(parts)
    build_epaulettes(parts)
    build_legs(parts)
    build_coat(parts)
    build_weapons(parts)
    build_quill(parts)
    rig = make_armature()
    body = assemble(parts, rig)
    return rig, body


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 and sys.argv[1].endswith(".blend") else "/tmp/adm/admiral_raw.blend"
    rig, body = build()
    print("faces", len(body.data.polygons), "verts", len(body.data.vertices))
    zs = [v.co.z for v in body.data.vertices]
    print("height", round(max(zs), 3), "lowest", round(min(zs), 3))
    os.makedirs(os.path.dirname(out), exist_ok=True)
    bpy.ops.wm.save_as_mainfile(filepath=out)
