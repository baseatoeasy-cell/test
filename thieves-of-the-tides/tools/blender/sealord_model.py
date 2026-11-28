"""The Lord of the Seas as a real polygonal model, built in Blender (bpy) from the turnaround sheet (V3, V4 shapes).

V3: the four-view sheet for the shapes and proportions, the cube version (V1) for the Minecraft build (5.5 blocks, the
blocky mass), V2 for the mesh, the skeleton and the animations. Broad faces with bevelled corners on every limb,
a thicker chest and a less pinched waist, wide boots set apart, a face of a few large angular planes under a heavy brow,
a beard of big overlapping polygonal locks, hair falling behind the neck, a high collar, four thick coat skirts that
overlap and flare at rest (the legs show in front), epaulettes on the shoulders in darkened bronze.
V4.1: the epaulettes 0.25 lower, pressed on the sleeves; slimmer deltoids, an even slope from shoulder to elbow.
V4.2: the arms hang along his sides (elbows and wrists closer in) and are slimmer; no gap behind the knees.

    python3 tools/blender/sealord_model.py [--render OUTDIR]

Builds, in one Blender scene:
  * the mesh: faceted low-poly geometry (tricorne with its compass rose, long faceted beard and wild hair, stern face,
    high collar, lapels with studs, baldric and buckle, belt, epaulettes with fringe tabs, huge sleeves with bronze
    banded cuffs, gloved hands, two tiers of coat skirts with pointed hems and turquoise lining, trousers, big boots
    with folded cuffs and buckled straps), Brise-Horizon in his right fist and, sheathed, on his left hip;
  * an armature whose bones keep the names of the first (cube) version, so its animations still apply
    (SeaLordAnims), with smooth weights along each limb and down each skirt;
  * a UV atlas at about 16 texels a block (the pixel look of the illustration), painted here: the skin, and a glow
    map (eyes, the crack of the blade, the collar's turquoise edges) drawn unlit in the game;
  * tools/blender/sea_lord.blend, and the export read by the game (vertices, normals, UVs, weights, bones).

Blender axes: z up, the character faces -y, his right is -x. One unit = one block (he stands 5.6 tall).
"""
import json
import math
import os
import random
import sys

import bpy  # noqa: E402  (bpy first: it provides bmesh and mathutils)
import bmesh
import numpy as np
from mathutils import Matrix, Vector

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides")
RNG = random.Random(7)

MATS = ["coat", "lining", "bronze", "belt", "boot", "glove", "trousers", "skin", "hair", "beard", "felt", "steel",
        "blade", "grip", "eye", "vest", "sole", "collar_glow", "epaulet", "brow", "keg", "hoop", "bone_white"]
M = {n: i for i, n in enumerate(MATS)}


# ====================================================================== mesh building
class Part:
    """A piece of the model: its own bmesh, a material per face, and how its vertices follow the bones."""

    def __init__(self, name, weights):
        self.name = name
        self.bm = bmesh.new()
        self.attr = self.bm.loops.layers.uv.new("attr")   # extra per-corner data (the blade: along, across)
        self.weights = weights                             # callable(Vector) -> {bone: w}

    def v(self, p):
        return self.bm.verts.new(Vector(p))

    def face(self, verts, mat, attr=None):
        try:
            f = self.bm.faces.new(verts)
        except ValueError:
            return None
        f.material_index = M[mat]
        if attr:
            for loop, a in zip(f.loops, attr):
                loop[self.attr].uv = a
        return f


def rings_loft(part, rings, mat, cap0=None, cap1=None, closed=True, mats=None):
    """Bridges rings of equal size (lists of points). mats(i, j, quad_center) may pick a material per face."""
    vs = [[part.v(p) for p in r] for r in rings]
    n = len(rings[0])
    for i in range(len(vs) - 1):
        for j in range(n if closed else n - 1):
            a, b = vs[i][j], vs[i][(j + 1) % n]
            c, d = vs[i + 1][(j + 1) % n], vs[i + 1][j]
            m = mat
            if mats:
                ctr = (a.co + b.co + c.co + d.co) / 4
                m = mats(i, j, ctr) or mat
            part.face([a, b, c, d], m)
    if cap0:
        part.face(list(reversed(vs[0])), cap0)
    if cap1:
        part.face(vs[-1], cap1)
    return vs


def ring(c, rx, ry, n, rot=0.0, p=2.0, jitter=0.0):
    """An (super)ellipse of n points around c, horizontal."""
    out = []
    for k in range(n):
        a = rot + 2 * math.pi * k / n
        ca, sa = math.cos(a), math.sin(a)
        x = math.copysign(abs(ca) ** (2.0 / p), ca) * rx
        y = math.copysign(abs(sa) ** (2.0 / p), sa) * ry
        j = 1.0 + (RNG.uniform(-jitter, jitter) if jitter else 0.0)
        out.append(Vector((c[0] + x * j, c[1] + y * j, c[2])))
    return out


def frame(axis):
    axis = Vector(axis).normalized()
    up = Vector((0, 0, 1)) if abs(axis.z) < 0.9 else Vector((1, 0, 0))
    u = axis.cross(up).normalized()
    v = axis.cross(u).normalized()
    return axis, u, v


def ring_at(c, axis, r1, r2, n, rot=0.0, jitter=0.0):
    """A ring of n points around the axis through c (r1 along u, r2 along v)."""
    _, u, v = frame(axis)
    out = []
    for k in range(n):
        a = rot + 2 * math.pi * k / n
        j = 1.0 + (RNG.uniform(-jitter, jitter) if jitter else 0.0)
        out.append(Vector(c) + (u * math.cos(a) * r1 + v * math.sin(a) * r2) * j)
    return out


def box(part, c, size, mat, rot=None, mats=None):
    """A box (size full extents) centred on c, optionally rotated (Matrix 3x3). mats: {face name: material}."""
    sx, sy, sz = (s / 2 for s in size)
    R = rot or Matrix.Identity(3)
    pts = [Vector(c) + R @ Vector((x, y, z)) for z in (-sz, sz) for y in (-sy, sy) for x in (-sx, sx)]
    v = [part.v(p) for p in pts]
    faces = {"bottom": (0, 2, 3, 1), "top": (4, 5, 7, 6), "front": (0, 1, 5, 4), "back": (2, 6, 7, 3),
             "right": (0, 4, 6, 2), "left": (1, 3, 7, 5)}
    for name, idx in faces.items():
        part.face([v[i] for i in idx], (mats or {}).get(name, mat))
    return v


def sweep(part, pts, radius, n, mat, cap=True, twist=0.0, taper=None):
    """A tube of n sides along a polyline (square section for n=4), radius per point (taper)."""
    rings = []
    for i, p in enumerate(pts):
        t = (pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)])
        r = radius * (taper[i] if taper else 1.0)
        rings.append(ring_at(p, t, r, r, n, rot=math.pi / n + twist))
    return rings_loft(part, rings, mat, cap0=mat if cap else None, cap1=mat if cap else None)


def spike(part, base, r, tip, n, mat, mid=None, bend=0.25, jitter=0.15):
    """A faceted lock of hair or beard: a tapered prism from base to tip, bent through mid."""
    base, tip = Vector(base), Vector(tip)
    if mid is None:
        mid = base.lerp(tip, 0.5) + Vector((0, 0, bend * (tip - base).length * 0.3))
    rings = [ring_at(base, mid - base, r, r * 0.8, n, rot=RNG.random(), jitter=jitter),
             ring_at(mid, tip - base, r * 0.62, r * 0.5, n, rot=RNG.random(), jitter=jitter)]
    vs = rings_loft(part, rings, mat, cap0=mat)
    t = part.v(tip)
    for j in range(n):
        part.face([vs[-1][j], vs[-1][(j + 1) % n], t], mat)


# ---------------------------------------------------------------------- weights
def rigid(bone):
    return lambda p: {bone: 1.0}


def chain(joints, blend=0.12):
    """joints = [(bone, point)]: bone k runs from its point to the next; near each joint the two bones mix."""
    pts = [Vector(p) for _, p in joints]
    bones = [b for b, _ in joints]

    def w(p):
        p = Vector(p)
        # arc parameter of the projection on the polyline
        best, sbest, acc = None, 0.0, 0.0
        for i in range(len(pts) - 1):
            a, b = pts[i], pts[i + 1]
            ab = b - a
            L = ab.length
            t = max(0.0, min(1.0, (p - a).dot(ab) / (L * L))) if L > 0 else 0.0
            if i == len(pts) - 2:
                t = max(0.0, (p - a).dot(ab) / (L * L))
            if i == 0:                         # before the first joint: go on past it (a one-bone chain too)
                t = (min(t, 1.0) if i < len(pts) - 2 else t) if (p - a).dot(ab) >= 0 else (p - a).dot(ab) / (L * L)
            d = (a + ab * t - p).length
            if best is None or d < best - 1e-6:
                best, sbest = d, acc + t * L
            acc += L
        joints_s, acc = [], 0.0
        for i in range(len(pts) - 1):
            acc += (pts[i + 1] - pts[i]).length
            joints_s.append(acc)
        out = {}
        k = 0
        while k < len(joints_s) and sbest > joints_s[k]:
            k += 1
        out[bones[min(k, len(bones) - 1)]] = 1.0
        # blend with the neighbour across the nearest joint
        for jj, sj in enumerate(joints_s):
            if jj + 1 >= len(bones):
                continue
            d = sbest - sj
            if abs(d) < blend:
                u = (d + blend) / (2 * blend)
                u = u * u * (3 - 2 * u)
                return {bones[jj]: 1.0 - u, bones[jj + 1]: u}
        return out
    return w


def by_z(levels, blend=0.1):
    """levels = [(bone, z_from)] going down: the bone owns vertices below z_from until the next level."""
    def w(p):
        z = p[2]
        for i, (b, z0) in enumerate(levels):
            nxt = levels[i + 1][1] if i + 1 < len(levels) else -1e9
            if z <= z0 + 1e-9 and z > nxt:
                d = z - nxt
                if i + 1 < len(levels) and d < blend:
                    u = 0.5 + 0.5 * (d / blend)
                    return {b: u, levels[i + 1][0]: 1.0 - u}
                d0 = z0 - z
                if i > 0 and d0 < blend:
                    u = 0.5 + 0.5 * (d0 / blend)
                    return {b: u, levels[i - 1][0]: 1.0 - u}
                return {b: 1.0}
        return {levels[0][0] if z > levels[0][1] else levels[-1][0]: 1.0}
    return w


# ====================================================================== the body
# key points (blocks)
SH = {"r": Vector((-0.85, 0.02, 4.2)), "l": Vector((0.85, 0.02, 4.2))}
# V4.2: the elbows and wrists closer to the body (the arms hang along his sides, not held out)
EL = {"r": Vector((-0.98, 0.08, 3.42)), "l": Vector((0.98, 0.08, 3.42))}
WR = {"r": Vector((-1.04, 0.0, 2.74)), "l": Vector((1.04, 0.0, 2.74))}
# V4.1, the sheet's shoulders: the top of the shoulder slopes down outwards (CAP_SLOPE), the epaulettes lie on it,
# 0.3 lower than in V4 (their top at 4.26 like the sheet's)
CAP_SLOPE = 0.2
EPAULETTE = {"r": Vector((-0.8, 0.0, 4.23)), "l": Vector((0.8, 0.0, 4.23))}


def cap_centre(sx):
    return Vector((sx * 0.76, 0.02, 4.195))


def cap_axis(sx):
    return Vector((-CAP_SLOPE * sx, 0, -1)).normalized()
HIP = {"r": Vector((-0.3, 0.0, 2.4)), "l": Vector((0.3, 0.0, 2.4))}
KN = {"r": Vector((-0.36, -0.03, 1.32)), "l": Vector((0.36, -0.03, 1.32))}
AN = {"r": Vector((-0.4, 0.02, 0.38)), "l": Vector((0.4, 0.02, 0.38))}
TORSO_RINGS = [  # z, rx, ry, yc: the sheet's widths, a deep chest, the waist hardly narrower than the chest
    (2.2, 0.55, 0.44, 0.0), (2.55, 0.58, 0.46, 0.0), (2.85, 0.61, 0.48, 0.0), (3.1, 0.63, 0.5, 0.0),
    (3.42, 0.69, 0.54, -0.01), (3.75, 0.75, 0.58, -0.02), (4.03, 0.77, 0.57, 0.0), (4.24, 0.72, 0.52, 0.02),
    (4.38, 0.48, 0.4, 0.03), (4.46, 0.22, 0.24, 0.03)]
SQ = 3.2     # squareness of the torso's section


def bevel_pts(a, b, cut=0.3):
    """The eight corners of a rectangle (half sides a, b) with its corners cut off: broad faces, bevelled edges."""
    ca, cb = a * (1 - cut), b * (1 - cut)
    return [(a, -cb), (a, cb), (ca, b), (-ca, b), (-a, cb), (-a, -cb), (-ca, -b), (ca, -b)]


def bring(c, axis, a, b, cut=0.3, rot=0.0):
    """A bevelled ring around the axis through c (a along the axis' sideways u, b along v)."""
    _, u, v = frame(axis)
    if rot:
        R = Matrix.Rotation(rot, 3, Vector(axis).normalized())
        u, v = R @ u, R @ v
    return [Vector(c) + u * x + v * y for x, y in bevel_pts(a, b, cut)]


def hring(c, rx, ry, cut=0.3):
    """A horizontal bevelled ring (x across, y front-back)."""
    return [Vector((c[0] + x, c[1] + y, c[2])) for x, y in bevel_pts(rx, ry, cut)]


def torso_at(z):
    for (z0, rx0, ry0, y0), (z1, rx1, ry1, y1) in zip(TORSO_RINGS, TORSO_RINGS[1:]):
        if z0 <= z <= z1:
            u = (z - z0) / (z1 - z0)
            return rx0 + (rx1 - rx0) * u, ry0 + (ry1 - ry0) * u, y0 + (y1 - y0) * u
    return TORSO_RINGS[-1][1:] if z > TORSO_RINGS[-1][0] else TORSO_RINGS[0][1:]


def surf(x, z, side=-1, off=0.0):
    """The point of the torso surface at (x, z), front (side -1) or back (+1), pushed out by off."""
    rx, ry, yc = torso_at(z)
    q = max(0.0, 1.0 - abs(x / rx) ** SQ)
    return Vector((x, yc + side * (ry * q ** (1.0 / SQ) + off), z))


def build_body(parts):
    # ---- torso: trousers below the belt, the coat above, the waistcoat in the open front
    P = Part("torso", by_z([("chest", 9), ("torso", 3.62), ("pelvis", 3.0)], 0.16))
    rings = [ring((0, yc, z), rx, ry, 16, rot=-math.pi / 2 + math.pi / 16, p=SQ) for z, rx, ry, yc in TORSO_RINGS]

    def mat(i, j, c):
        if c.z < 2.95:
            return "trousers"
        if c.y < 0 and abs(c.x) < 0.24 and c.z < 4.25:
            return "vest"
        return "coat"
    rings_loft(P, rings, "coat", cap0="trousers", cap1="coat", mats=mat)
    parts.append(P)
    # ---- neck
    N = Part("neck", by_z([("head", 9), ("neck", 4.62), ("chest", 4.44)], 0.06))
    rings_loft(N, [hring((0, 0.03, z), 0.19, 0.19, 0.35) for z in (4.38, 4.7)], "skin")
    parts.append(N)
    # ---- belt and its buckle
    B = Part("belt", rigid("pelvis"))
    rings_loft(B, [ring((0, yc, z), rx + 0.04, ry + 0.04, 16, rot=-math.pi / 2 + math.pi / 16, p=SQ)
                   for z, (rx, ry, yc) in ((zz, torso_at(zz)) for zz in (2.82, 3.1))], "belt", cap0="belt", cap1="belt")
    front = surf(0, 2.96, -1, 0.05)
    buckle_frame(B, front, 0.34, 0.28, 0.06, "steel", facing=(0, -1, 0))
    parts.append(B)
    # ---- lapels with bronze edges and studs; the waistcoat's two rows of studs
    for sx in (-1, 1):
        L = Part("lapel_" + ("l" if sx > 0 else "r"), by_z([("chest", 9), ("torso", 3.62)], 0.16))
        outline = [(0.2, 4.36), (0.5, 4.28), (0.44, 3.75), (0.32, 3.3), (0.25, 3.1), (0.15, 3.1), (0.15, 3.8)]
        strip_on_body(L, [(sx * x, z) for x, z in outline], 0.03, 0.05, "coat", "bronze")
        parts.append(L)
        S = Part("studs_" + ("l" if sx > 0 else "r"), by_z([("chest", 9), ("torso", 3.62)], 0.2))
        for x, z in ((0.34, 4.05), (0.31, 3.75), (0.27, 3.45)):
            box(S, surf(sx * x, z, -1, 0.1), (0.08, 0.05, 0.08), "bronze")
        for x, z in ((0.1, 4.1), (0.1, 3.88), (0.1, 3.66), (0.1, 3.44), (0.1, 3.22)):
            box(S, surf(sx * x, z, -1, 0.022), (0.065, 0.045, 0.065), "bronze")
        parts.append(S)
    # ---- baldric: from his right shoulder across the chest to the left hip, the square buckle on the chest
    D = Part("baldric", by_z([("chest", 9), ("torso", 3.62), ("pelvis", 3.0)], 0.16))
    path = [(-0.54, 4.3), (-0.36, 4.1), (-0.13, 3.85), (0.09, 3.6), (0.29, 3.36), (0.46, 3.12), (0.56, 3.0)]
    ribbon_on_body(D, path, 0.15, 0.06, "belt")
    bc = surf(-0.13, 3.85, -1, 0.1)
    buckle_frame(D, bc, 0.22, 0.22, 0.045, "steel", facing=(0, -1, 0.15), rot=-0.75)
    parts.append(D)
    # ---- the collar: standing up high round the back and the sides of the head, turned out at the top,
    # turquoise along its edge
    C = Part("collar", by_z([("neck", 9), ("chest", 4.5)], 0.1))
    arcs = []
    for z, rx, ry in ((4.3, 0.42, 0.38), (4.52, 0.46, 0.41), (4.72, 0.52, 0.46), (4.8, 0.57, 0.5)):
        arcs.append([Vector((math.cos(a) * rx, 0.06 + math.sin(a) * ry, z - 0.12 * max(0.0, -math.sin(a)) * (z - 4.3) / 0.5))
                     for a in (math.radians(d) for d in range(-40, 221, 20))])
    inner = [[Vector((p.x * 0.86, 0.05 + (p.y - 0.05) * 0.86, p.z)) for p in arc] for arc in arcs]
    shell(C, arcs, inner, "coat", "lining", edge="collar_glow")
    parts.append(C)
    # ---- the back flap: a short cape across the shoulders under the hair, thick, with a notch in the middle
    Y = Part("yoke", rigid("chest"))
    cols = [-0.8, -0.6, -0.4, -0.2, -0.04, 0.04, 0.2, 0.4, 0.6, 0.8]
    rows = [4.34, 4.12, 3.92, 3.74]
    outer, innr = [], []
    for z in rows + [3.56]:
        o_row, i_row = [], []
        for x in cols:
            if z == 3.56:                              # the lower edge: two points, a notch between them
                zz = 3.7 if abs(x) < 0.05 else 3.5 if abs(x) < 0.3 else 3.58 if abs(x) < 0.5 else 3.66
            elif z == rows[0]:                         # V4.1: the top follows the shoulders down under the epaulettes
                zz = z - max(0.0, abs(x) - 0.45) * 0.5
            elif z == rows[1]:
                zz = min(z, rows[0] - max(0.0, abs(x) - 0.45) * 0.5 - 0.1)
            else:
                zz = z
            o_row.append(surf(x * 0.98, zz, 1, 0.13))
            i_row.append(surf(x * 0.98, zz, 1, 0.05))
        outer.append(o_row)
        innr.append(i_row)
    shell(Y, outer, innr, "coat", "lining", edge="bronze", closed=False)
    parts.append(Y)


def buckle_frame(part, c, w, h, d, mat, facing=(0, -1, 0), rot=0.0):
    """A square buckle frame standing on a surface (facing out)."""
    n = Vector(facing).normalized()
    _, u, v = frame(n)
    R = Matrix.Rotation(rot, 3, n)
    u, v = R @ u, R @ v
    t = 0.045
    for (cu, cv, lu, lv) in ((0, h / 2 - t / 2, w, t), (0, -h / 2 + t / 2, w, t), (w / 2 - t / 2, 0, t, h), (-w / 2 + t / 2, 0, t, h)):
        ctr = Vector(c) + u * cu + v * cv
        M3 = Matrix((u, v, n)).transposed()
        box(part, ctr, (lu, lv, d), mat, rot=M3)
    box(part, Vector(c) + u * 0.0 - n * 0.005, (0.03, h * 0.7, d * 0.6), mat, rot=Matrix((u, v, n)).transposed())


def strip_on_body(part, outline, off, thick, mat, edge):
    """A flat piece lying on the front of the body (outline in x, z), thick, with edges of another material."""
    top = [surf(x, z, -1, off + thick) for x, z in outline]
    bot = [surf(x, z, -1, off) for x, z in outline]
    vt = [part.v(p) for p in top]
    vb = [part.v(p) for p in bot]
    ctr_t = part.v(sum(top, Vector()) / len(top))
    for i in range(len(vt)):
        part.face([ctr_t, vt[i], vt[(i + 1) % len(vt)]], mat)
        part.face([vt[(i + 1) % len(vt)], vt[i], vb[i], vb[(i + 1) % len(vb)]], edge)


def ribbon_on_body(part, path, width, off, mat):
    pts = [surf(x, z, -1, off) for x, z in path]
    rings = []
    for i, p in enumerate(pts):
        t = (pts[min(i + 1, len(pts) - 1)] - pts[max(i - 1, 0)]).normalized()
        nrm = Vector((0, -1, 0))
        side = t.cross(nrm).normalized()
        rings.append([p + side * width / 2, p - side * width / 2, p - side * width / 2 + Vector((0, 0.035, 0)), p + side * width / 2 + Vector((0, 0.035, 0))])
    rings_loft(part, rings, mat, cap0=mat, cap1=mat)


def shell(part, outer, inner, mat_out, mat_in, edge=None, closed=False):
    """A thick sheet from two grids of points (rows of columns): outer face, inner face, and edges."""
    vo = [[part.v(p) for p in row] for row in outer]
    vi = [[part.v(p) for p in row] for row in inner]
    R, Cn = len(vo), len(vo[0])
    for i in range(R - 1):
        for j in range(Cn - 1):
            part.face([vo[i][j], vo[i + 1][j], vo[i + 1][j + 1], vo[i][j + 1]], mat_out)
            part.face([vi[i][j], vi[i][j + 1], vi[i + 1][j + 1], vi[i + 1][j]], mat_in)
    e = edge or mat_out
    for i in range(R - 1):
        part.face([vo[i][0], vi[i][0], vi[i + 1][0], vo[i + 1][0]], e)
        part.face([vo[i][-1], vo[i + 1][-1], vi[i + 1][-1], vi[i][-1]], e)
    for j in range(Cn - 1):
        part.face([vo[0][j], vo[0][j + 1], vi[0][j + 1], vi[0][j]], e)
        part.face([vo[-1][j], vi[-1][j], vi[-1][j + 1], vo[-1][j + 1]], e)


# ---------------------------------------------------------------------- head, beard, hair (V4)
def shard(part, base, tip, width, thick, front, mat, mid=0.55, swell=1.0):
    """A big polygonal lock: a diamond section (broad across, thin front to back) tapering from its root to a point,
    with a ridge down its front, so its two front planes catch the light differently."""
    base, tip, front = Vector(base), Vector(tip), Vector(front).normalized()
    axis = (tip - base).normalized()
    side = axis.cross(front).normalized()
    fr = side.cross(axis).normalized()
    if fr.dot(front) < 0:
        fr = -fr

    def section(c, w, t):
        return [c + side * w, c + fr * t, c - side * w, c - fr * t * 0.6]
    c1 = base.lerp(tip, mid) + fr * thick * 0.35
    s0 = section(base, width, thick)
    s1 = section(c1, width * 0.78 * swell, thick * 0.8)
    v0 = [part.v(p) for p in s0]
    v1 = [part.v(p) for p in s1]
    vt = part.v(tip)
    for j in range(4):
        j2 = (j + 1) % 4
        part.face([v0[j], v0[j2], v1[j2], v1[j]], mat)
        part.face([v1[j], v1[j2], vt], mat)
    part.face(list(reversed(v0)), mat)


def build_head(parts):
    H = Part("head", rigid("head"))
    rings = []
    for z, a, b, yc, cut in ((4.56, 0.15, 0.16, -0.04, 0.4), (4.68, 0.22, 0.23, -0.02, 0.36), (4.82, 0.25, 0.26, 0.0, 0.32),
                             (4.96, 0.26, 0.27, 0.0, 0.3), (5.1, 0.25, 0.27, 0.01, 0.34), (5.22, 0.2, 0.23, 0.02, 0.45)):
        rings.append(hring((0, yc, z), a, b, cut))
    rings_loft(H, rings, "skin", cap0="skin", cap1="hair")
    # the brows: heavy, nearly level, the end by the nose a little lower than the end by the temple, sitting right on
    # the upper lids; the eyes narrow and deep under them (calm, cold, severe)
    for sx in (-1, 1):
        inner, outer = Vector((sx * 0.028, -0.302, 4.872)), Vector((sx * 0.235, -0.272, 4.895))
        mid = (inner + outer) / 2
        d3 = outer - inner
        phi = math.atan2(d3.z, abs(d3.x))
        # turn about y so that the box's long side runs from the inner end up to the outer end
        R = Matrix.Rotation(-sx * phi, 3, "Y") @ Matrix.Rotation(sx * 0.13, 3, "Z") @ Matrix.Rotation(-0.3, 3, "X")
        box(H, mid, (d3.length + 0.02, 0.085, 0.048), "brow", rot=R)
        box(H, (sx * 0.112, -0.258, 4.832), (0.08, 0.014, 0.019), "eye")                   # a narrow slit
        box(H, (sx * 0.112, -0.252, 4.834), (0.125, 0.012, 0.05), "brow")                  # the dark socket
        # cheekbone: a broad flat plane turned out and down, under the eye
        box(H, (sx * 0.168, -0.24, 4.772), (0.12, 0.03, 0.07), "skin",
            rot=Matrix.Rotation(sx * 0.5, 3, "Z") @ Matrix.Rotation(-0.4, 3, "X"))
    # the nose: a long straight wedge from between the brows, broad at the wings
    root_l, root_r = H.v((-0.032, -0.29, 4.865)), H.v((0.032, -0.29, 4.865))
    ridge = H.v((0.0, -0.318, 4.85))
    tip = H.v((0.0, -0.405, 4.7))
    wl, wr_ = H.v((-0.078, -0.3, 4.665)), H.v((0.078, -0.3, 4.665))
    base = H.v((0.0, -0.33, 4.66))
    H.face([ridge, root_l, wl, tip], "skin")
    H.face([ridge, tip, wr_, root_r], "skin")
    H.face([tip, wl, base], "skin")
    H.face([tip, base, wr_], "skin")
    # forehead: two flat planes meeting in a shallow ridge above the brows (in the hat's shadow)
    f0, f1, f2 = H.v((-0.22, -0.262, 4.91)), H.v((0, -0.292, 4.91)), H.v((0.22, -0.262, 4.91))
    g0, g1, g2 = H.v((-0.2, -0.24, 5.03)), H.v((0, -0.262, 5.04)), H.v((0.2, -0.24, 5.03))
    H.face([f0, f1, g1, g0], "skin"), H.face([f1, f2, g2, g1], "skin")
    parts.append(H)

    # ---- the beard: dark, going grey; a core under big polygonal locks that overlap, drawn in to a point in the
    # middle of the chest (a V seen from the front); short locks out at the jaw, the longest in the middle
    Bd = Part("beard", chain([("beard", (0, -0.2, 4.78)), ("beard_mid", (0, -0.4, 4.4)), ("beard_tip", (0, -0.56, 4.08))], 0.09))
    rings = []
    for z, rx, ry, yc in ((4.64, 0.24, 0.15, -0.12), (4.44, 0.24, 0.16, -0.24), (4.2, 0.17, 0.12, -0.35),
                          (3.95, 0.08, 0.07, -0.45)):
        rings.append(hring((0, yc, z), rx, ry, 0.35))
    vs = rings_loft(Bd, rings, "beard", cap0="beard")
    end = Bd.v((0.0, -0.52, 3.7))
    for j in range(8):
        Bd.face([vs[-1][j], vs[-1][(j + 1) % 8], end], "beard")
    fwd = Vector((0, -1, 0))
    # (root, tip, width, thickness) on his left, mirrored. The back layer draws the V, the front one covers its seams.
    locks = [
        ((0.28, -0.02, 4.78), (0.33, -0.1, 4.4), 0.07, 0.05),       # sideburn, into the hair
        ((0.27, -0.11, 4.7), (0.22, -0.33, 4.08), 0.1, 0.055),      # the outer edge of the V
        ((0.2, -0.24, 4.63), (0.12, -0.46, 3.82), 0.1, 0.06),
        ((0.1, -0.33, 4.55), (0.045, -0.55, 3.63), 0.095, 0.06),
        ((0.25, -0.22, 4.67), (0.28, -0.35, 4.3), 0.075, 0.05),     # front layer: short at the jaw corner
        ((0.15, -0.34, 4.59), (0.14, -0.5, 4.02), 0.085, 0.055),
        ((0.055, -0.41, 4.53), (0.06, -0.57, 3.86), 0.08, 0.055),
        ((0.1, -0.39, 4.63), (0.12, -0.48, 4.3), 0.075, 0.045),     # under the moustache
    ]
    for (bx, by, bz), (tx, ty, tz), w, t in locks:
        for sx in (-1, 1):
            shard(Bd, (sx * bx, by, bz), (sx * tx + sx * RNG.uniform(-0.015, 0.015), ty, tz + RNG.uniform(-0.03, 0.03)), w, t,
                  fwd + Vector((sx * 0.7 * bx / 0.27, 0, 0)), "beard")
    shard(Bd, (0.0, -0.39, 4.51), (0.0, -0.6, 3.55), 0.1, 0.065, fwd, "beard")            # the point, in the middle
    # the moustache: from under the nose, out and down past the corners of the mouth
    for sx in (-1, 1):
        sweep(Bd, [Vector((sx * 0.025, -0.345, 4.66)), Vector((sx * 0.13, -0.37, 4.6)), Vector((sx * 0.2, -0.38, 4.46)),
                   Vector((sx * 0.22, -0.38, 4.29))], 0.05, 4, "hair", taper=[1.0, 1.15, 0.85, 0.35])
    parts.append(Bd)
    # ---- hair: a full mass from under the hat down behind the neck, locks fanning out to the shoulders
    Hr = Part("hair", chain([("head", (0, 0.1, 5.2)), ("hair_back", (0, 0.26, 4.95)), ("hair_low", (0, 0.4, 4.4))], 0.1))
    back = [hring((0, y, z), rx, ry, 0.3) for (y, z, rx, ry) in
            ((0.12, 5.18, 0.3, 0.22), (0.2, 4.9, 0.44, 0.27), (0.27, 4.55, 0.48, 0.26), (0.34, 4.2, 0.4, 0.2))]
    rings_loft(Hr, back, "hair", cap0="hair", cap1="hair")
    mass = [hring((0, y, z), rx, ry, 0.3) for (y, z, rx, ry) in
            ((0.3, 4.6, 0.42, 0.16), (0.38, 4.2, 0.38, 0.15), (0.44, 3.85, 0.24, 0.12))]
    vs = rings_loft(Hr, mass, "hair", cap0="hair")
    end = Hr.v((0.0, 0.48, 3.62))
    for j in range(8):
        Hr.face([vs[-1][j], vs[-1][(j + 1) % 8], end], "hair")
    for x, z, tx, ty, tz, r in ((0.0, 4.2, 0.0, 0.56, 3.55, 0.24), (-0.22, 4.25, -0.36, 0.54, 3.66, 0.22), (0.22, 4.25, 0.36, 0.54, 3.66, 0.22),
                                (-0.38, 4.45, -0.62, 0.46, 3.9, 0.2), (0.38, 4.45, 0.62, 0.46, 3.9, 0.2),
                                (-0.12, 4.55, -0.2, 0.64, 3.82, 0.22), (0.12, 4.55, 0.2, 0.64, 3.82, 0.22),
                                (-0.3, 4.78, -0.52, 0.58, 4.12, 0.2), (0.3, 4.78, 0.52, 0.58, 4.12, 0.2),
                                (0.0, 4.85, 0.02, 0.68, 4.0, 0.22), (-0.18, 5.0, -0.32, 0.6, 4.4, 0.18), (0.18, 5.0, 0.32, 0.6, 4.4, 0.18)):
        spike(Hr, (x, 0.3 + (z - 4.3) * 0.2, z), r, (tx, ty, tz + RNG.uniform(-0.05, 0.05)), 5, "hair", jitter=0.2)
    for sx in (-1, 1):
        for (y0, z0, tx, ty, tz, r) in ((0.0, 5.0, 0.64, 0.06, 4.42, 0.14), (0.12, 4.95, 0.78, 0.24, 4.28, 0.15),
                                        (0.2, 4.8, 0.7, 0.38, 4.0, 0.16), (-0.06, 5.05, 0.56, -0.04, 4.6, 0.11),
                                        (0.26, 4.7, 0.54, 0.48, 3.86, 0.15), (0.05, 5.1, 0.7, 0.12, 4.62, 0.12)):
            spike(Hr, (sx * 0.24, y0, z0), r, (sx * tx, ty, tz), 5, "hair", jitter=0.2)
    parts.append(Hr)
    build_hat(parts)


# ---------------------------------------------------------------------- the tricorne (V4)
# Three thick walls turned up round a closed, faceted crown. Seen from the front (the sheet): two crests close to the
# middle with a dip between them where the two front walls meet, the wings running down to the side points, which
# curl up a little; the front sits low over the brow, the back wall stands high behind. The compass rose stands out on
# the outside of the front wall on his left, high above the trim.
HAT_F = Vector((0.0, -0.68, 0.0))          # the front point
HAT_L = Vector((0.88, 0.3, 0.0))           # the wing points (his left, his right)
HAT_R = Vector((-0.88, 0.3, 0.0))
HAT_BACK = Vector((0.0, 0.86, 0.0))        # the back wall bows out behind the head (control point of its curve)
HAT_BULGE = 0.07                           # the front walls bow out a little too
HAT_WALL = 0.065                           # thickness of the walls
HAT_TRIM = 0.045                           # the bronze band along the top of the walls


def _lerp_table(t, table):
    for (t0, v0), (t1, v1) in zip(table, table[1:]):
        if t0 <= t <= t1:
            u = (t - t0) / (t1 - t0)
            u = u * u * (3 - 2 * u)
            return v0 + (v1 - v0) * u
    return table[-1][1]


FRONT_TOP = [(0.0, 5.41), (0.24, 5.5), (0.55, 5.33), (0.82, 5.12), (1.0, 5.0)]     # along a front wall, point -> wing
BACK_TOP = [(0.0, 5.0), (0.25, 5.28), (0.4, 5.36), (0.6, 5.36), (0.75, 5.28), (1.0, 5.0)]
FRONT_BASE = [(0.0, 4.95), (0.5, 4.95), (1.0, 4.92)]       # the front sits low, on the brow; the wings come down
BACK_BASE = [(0.0, 4.92), (0.5, 5.1), (1.0, 4.92)]


def hat_outline(n_front=16, n_back=16):
    """Points round the brim (front point, his left wing, the back, his right wing): (where, outward, base z, top z)."""
    pts = []
    for (a, b, side) in ((HAT_F, HAT_L, "fl"), (HAT_L, HAT_R, "b"), (HAT_R, HAT_F, "fr")):
        n = n_back if side == "b" else n_front
        e = b - a
        straight_out = Vector((e.y, -e.x, 0)).normalized()   # anticlockwise seen from above: right of e is out
        ctrl = HAT_BACK if side == "b" else (a + b) / 2 + straight_out * HAT_BULGE * 2
        for i in range(n):
            t = i / n
            # a quadratic curve from a to b through ctrl; outward = right of its tangent
            p = a * (1 - t) ** 2 + ctrl * 2 * t * (1 - t) + b * t * t
            tan = (ctrl - a) * 2 * (1 - t) + (b - ctrl) * 2 * t
            out = Vector((tan.y, -tan.x, 0)).normalized()
            if side == "fl":
                tt, base_tab, top_tab = t, FRONT_BASE, FRONT_TOP
            elif side == "fr":
                tt, base_tab, top_tab = 1 - t, FRONT_BASE, FRONT_TOP
            else:
                tt, base_tab, top_tab = t, BACK_BASE, BACK_TOP
            pts.append([p, out, _lerp_table(tt, base_tab), _lerp_table(tt, top_tab), side, tt])
    # at the three points the wall turns: the outward direction is the mean of both sides
    m = len(pts)
    for i, q in enumerate(pts):
        if q[5] in (0.0, 1.0) or i in (0, n_front, n_front + n_back):
            prev = pts[(i - 1) % m][1]
            q[1] = (prev + q[1]).normalized()
    return pts


def build_hat(parts):
    T = Part("hat", rigid("head"))
    pts = hat_outline()
    m = len(pts)
    P, Pt, Tm, Tt, It, Ib, C, D = [], [], [], [], [], [], [], []
    for p, out, zb, zt, side, tt in pts:
        h = zt - zb
        lean = out * (0.1 * h)                           # the walls lean out a little
        base = Vector((p.x, p.y, zb))
        top = Vector((p.x, p.y, zt)) + lean
        P.append(base)
        Tm.append(top - Vector((0, 0, HAT_TRIM)) - lean * (HAT_TRIM / max(h, 0.05)))
        Tt.append(top)
        It.append(top - out * HAT_WALL - Vector((0, 0, 0.01)))
        Ib.append(base - out * HAT_WALL + Vector((0, 0, 0.04)))
        # the crown's foot and the hole for the head, at the same angle round the middle
        d = Vector((p.x, p.y - 0.02, 0))
        d.normalize()
        C.append(Vector((d.x * 0.31, 0.02 + d.y * 0.32, zb + 0.04)))
        D.append(Vector((d.x * 0.29, 0.02 + d.y * 0.3, zb - 0.005)))
    vP, vTm, vTt, vIt, vIb, vC, vD = ([T.v(q) for q in L] for L in (P, Tm, Tt, It, Ib, C, D))
    for k in range(m):
        k2 = (k + 1) % m
        T.face([vP[k], vP[k2], vTm[k2], vTm[k]], "felt")          # outside of the wall
        T.face([vTm[k], vTm[k2], vTt[k2], vTt[k]], "bronze")      # the trim along its top
        T.face([vTt[k], vTt[k2], vIt[k2], vIt[k]], "bronze")      # its thickness
        T.face([vIt[k], vIt[k2], vIb[k2], vIb[k]], "felt")        # inside of the wall
        T.face([vIb[k], vIb[k2], vC[k2], vC[k]], "felt")          # the brim between the wall and the crown
        T.face([vP[k2], vP[k], vD[k], vD[k2]], "felt")            # underneath
    T.face(list(reversed(vD)), "felt")                              # closed under the crown
    # the crown: closed, in broad facets, rising to a ridge from front to back
    rings = []
    for z, sx, sy in ((4.9, 0.31, 0.32), (5.25, 0.3, 0.31), (5.33, 0.23, 0.26)):
        rings.append([Vector((math.cos(a) * sx, 0.02 + math.sin(a) * sy, z + (0.03 if math.sin(a) > 0.3 else 0.0)))
                      for a in (math.radians(-90 + 45 * i) for i in range(8))])
    vs = rings_loft(T, rings, "felt", cap0=None)
    ridge_f, ridge_b = T.v((0.0, -0.12, 5.38)), T.v((0.0, 0.2, 5.4))
    top = vs[-1]
    # ring order: front, front-left, left, back-left, back, back-right, right, front-right
    T.face([top[0], top[1], ridge_f], "felt")
    T.face([top[1], top[2], top[3], ridge_b, ridge_f], "felt")
    T.face([top[3], top[4], ridge_b], "felt")
    T.face([top[4], top[5], ridge_b], "felt")
    T.face([top[5], top[6], top[7], ridge_f, ridge_b], "felt")
    T.face([top[7], top[0], ridge_f], "felt")
    # the compass rose: on the outside of the front wall on his left, a third of the way to the wing, high
    i = int(16 * 0.34)
    p, out, zb, zt, side, tt = pts[i]
    h = zt - zb
    lean_dir = (Vector((0, 0, h)) + out * (0.1 * h)).normalized()
    nrm = out.cross(Vector((0, 0, 1))).cross(lean_dir).normalized()
    if nrm.dot(out) < 0:
        nrm = -nrm
    c = Vector((p.x, p.y, zb)) + lean_dir * (h * 0.52) + nrm * 0.006
    rose(T, c, nrm, 0.105)
    parts.append(T)
    return pts


def rose(part, c, nrm, r):
    """A compass rose: a ring and an eight-pointed star, raised from a surface."""
    _, u, v = frame(nrm)
    n = 16
    outer = [c + (u * math.cos(2 * math.pi * k / n) + v * math.sin(2 * math.pi * k / n)) * r for k in range(n)]
    inner = [c + (u * math.cos(2 * math.pi * k / n) + v * math.sin(2 * math.pi * k / n)) * r * 0.78 for k in range(n)]
    up = nrm * 0.025
    rings_loft(part, [outer, inner, [p + up for p in inner], [p + up for p in outer]], "bronze", closed=True)
    for k in range(8):
        a = 2 * math.pi * k / 8
        L = r * (1.25 if k % 2 == 0 else 0.8)
        tip = c + (u * math.cos(a) + v * math.sin(a)) * L + nrm * 0.03
        s1 = c + (u * math.cos(a + 0.4) + v * math.sin(a + 0.4)) * r * 0.16 + nrm * 0.03
        s2 = c + (u * math.cos(a - 0.4) + v * math.sin(a - 0.4)) * r * 0.16 + nrm * 0.03
        ctr = c + nrm * 0.055
        vt, v1, v2, vc = part.v(tip), part.v(s1), part.v(s2), part.v(ctr)
        part.face([vt, v1, vc], "bronze")
        part.face([vt, vc, v2], "bronze")


# ---------------------------------------------------------------------- arms and hands
def build_arms(parts):
    for s in ("r", "l"):
        sx = -1 if s == "r" else 1
        sh, el, wr = SH[s], EL[s], WR[s]
        A = Part("arm_" + s, chain([("chest", Vector((sx * 0.45, 0, 4.25))), ("arm_" + s, sh), ("forearm_" + s, el), ("hand_" + s, wr)], 0.14))
        ua, fa = el - sh, wr - el
        uan, out = ua.normalized(), Vector((sx, 0, 0))
        down = Vector((0, 0, -1))

        def tilt(w):                            # 0: a level ring, 1: square to the upper arm
            return (uan * w + down * (1 - w)).normalized()
        # the sleeve (V4.1, the sheet's shoulders): the top of the shoulder low and sloping down outwards under the
        # epaulette, the deltoid rounding over it, the upper arm slimmer on the outside and widening gently down to
        # the elbow (an even slope from shoulder to elbow); the forearm swelling to the cuff as before
        # V4.2: the whole sleeve slimmer (about 12 %), the arm hanging closer to his side
        rings = [bring(cap_centre(sx), cap_axis(sx), 0.27, 0.24, 0.3),
                 bring(sh + ua * 0.27 - out * 0.06, tilt(0.4), 0.27, 0.22, 0.3),
                 bring(sh + ua * 0.55 - out * 0.04, tilt(0.8), 0.27, 0.22, 0.3),
                 bring(sh + ua * 0.82 - out * 0.02, uan, 0.26, 0.23, 0.3),
                 bring(el, uan + fa.normalized(), 0.23, 0.22, 0.36),
                 bring(el.lerp(wr, 0.3), fa, 0.25, 0.25, 0.3),
                 bring(el.lerp(wr, 0.96), fa, 0.22, 0.23, 0.3)]
        rings_loft(A, rings, "coat", cap0="coat", cap1="glove")
        # the elbow: a fold of the sleeve at the back of the joint
        box(A, el + Vector((0, 0.2, 0.02)), (0.22, 0.09, 0.14), "coat", rot=Matrix.Rotation(sx * 0.15, 3, "Y"))
        # the cuff: a wide band with bronze edges
        c0, c1 = el.lerp(wr, 0.5), el.lerp(wr, 0.84)
        rings_loft(A, [bring(c0, fa, 0.28, 0.27), bring(c0.lerp(c1, 0.15), fa, 0.31, 0.29),
                       bring(c0.lerp(c1, 0.85), fa, 0.31, 0.29), bring(c1, fa, 0.28, 0.27)], "coat",
                   cap0="coat", cap1="coat", mats=lambda i, j, c: "bronze" if i != 1 else None)
        for k in range(3):                      # three bronze buttons on the cuff, outside
            p = c0.lerp(c1, 0.25 + 0.25 * k) + Vector((sx * 0.29, 0, 0))
            box(A, p, (0.05, 0.08, 0.08), "bronze")
        parts.append(A)
        # epaulette (V4.1): a board of darkened bronze lying flat on the top of the shoulder (0.25 lower than V4, with
        # the shoulder's slope), its fringe of tabs pressed on the sleeve all round: down the outside following the
        # deltoid, and over the front and the back of the shoulder
        E = Part("epaulette_" + s, rigid("epaulette_" + s))
        board_c = EPAULETTE[s]
        Rb = Matrix.Rotation(sx * math.atan(CAP_SLOPE), 3, "Y")
        box(E, board_c, (0.48, 0.58, 0.07), "epaulet", rot=Rb)
        box(E, board_c + Rb @ Vector((0, 0, 0.045)), (0.38, 0.48, 0.025), "coat", rot=Rb)
        edge = board_c + Rb @ Vector((sx * 0.235, 0, -0.035))           # the board's outer lower edge
        lean = 0.3                                                       # the deltoid's slope under the fringe
        Rt = Matrix.Rotation(-sx * lean, 3, "Y")
        for y in (-0.2, -0.068, 0.068, 0.2):
            top = edge + Vector((0, y, 0))
            box(E, top + Rt @ Vector((sx * -0.01, 0, -0.13)), (0.06, 0.12, 0.26), "epaulet", rot=Rt)
        hem = edge.z - 0.2                                               # the fringe's lower edge, level
        for side in (-1, 1):                                             # front (-1) and back (+1)
            for x in (0.74, 0.86, 0.98):
                top = board_c + Rb @ Vector((sx * (x - 0.8), side * 0.285, -0.035))
                L = top.z - hem
                Rf = Matrix.Rotation(side * 0.12, 3, "X")
                box(E, top + Rf @ Vector((0, 0, -L / 2)), (0.115, 0.06, L), "epaulet", rot=Rf)
        parts.append(E)
        build_hand(parts, s, sx, wr, wr + (wr - el).normalized() * 0.3)
        if s == "l":
            build_keg(parts)


def hand_frame(sx, wr, tip):
    """The hand's own axes: along it (wrist to fingertips), towards his body, forward."""
    a = (tip - wr).normalized()
    i = Vector((-sx, 0.0, 0.0))
    i = (i - a * i.dot(a)).normalized()
    f = a.cross(i) * (-1.0 if sx > 0 else 1.0)
    if f.y > 0:
        f = -f
    return a, i, f


def open_hand(part, sx, wr, tip):
    """A big gloved hand, open and relaxed (V4.3): the palm, four fingers of two joints curling a little towards the
    palm (the middle one longest), the thumb forward. The palm faces his thigh."""
    a, i, f = hand_frame(sx, wr, tip)
    M = Matrix((i, f, a)).transposed()
    box(part, wr + a * 0.17 + i * 0.01, (0.13, 0.3, 0.3), "glove", rot=M)
    box(part, wr + a * 0.04, (0.17, 0.27, 0.1), "glove", rot=M)                   # the glove's cuff at the wrist
    for k, (off, l1, l2) in enumerate(((0.11, 0.15, 0.12), (0.037, 0.165, 0.13), (-0.037, 0.155, 0.12), (-0.11, 0.125, 0.1))):
        base = wr + a * 0.31 + f * off + i * 0.0
        curl = 0.3 + 0.06 * k
        d1 = (a * math.cos(curl) + i * math.sin(curl)).normalized()
        d2 = (a * math.cos(curl * 3.0) + i * math.sin(curl * 3.0)).normalized()
        m = base + d1 * l1
        sweep(part, [base - a * 0.03, m, m + d2 * l2], 0.041, 4, "glove", taper=[1.0, 0.95, 0.82])
    tb = wr + a * 0.12 + f * 0.15 + i * 0.04
    t1 = tb + (a * 0.55 + f * 0.7 + i * 0.25).normalized() * 0.13
    t2 = t1 + (a * 0.85 + f * 0.25 + i * 0.45).normalized() * 0.12
    sweep(part, [tb, t1, t2], 0.045, 4, "glove", taper=[1.0, 0.95, 0.82])


def fist_on_grip(part, sx, wr, tip, grip):
    """The right hand closed on Brise-Horizon's grip (along y through `grip`): the palm outside, four fingers round
    the grip from below to his side of it, the thumb over the top. Shown only with the sabre in hand (V4.3)."""
    a, i, f = hand_frame(sx, wr, tip)
    g = Vector((0.0, 1.0, 0.0))
    ia = (i - g * i.dot(g)).normalized()
    aa = (a - g * a.dot(g) - ia * a.dot(ia)).normalized()
    M = Matrix((ia, g, aa)).transposed()
    box(part, grip - ia * 0.11 - aa * 0.05, (0.12, 0.33, 0.27), "glove", rot=M)    # the palm, outside the grip
    box(part, wr + a * 0.04, (0.17, 0.27, 0.1), "glove", rot=Matrix((i, f, a)).transposed())
    rho = 0.068 + 0.044

    def at(theta, y, r=rho):
        th = math.radians(theta)
        return grip + ia * (-r * math.cos(th)) + aa * (r * math.sin(th)) + g * y
    for k in range(4):
        y = -0.115 + k * 0.077
        end = 205 - 12 * (k == 3)
        pts = [at(th, y, rho + (0.03 if th < 30 else 0.0)) for th in (-10, 40, 95, 150, end)]
        sweep(part, pts, 0.042, 4, "glove", taper=[1.0, 1.05, 1.0, 0.95, 0.85])
    thumb = [at(th, y, rho + 0.03) for th, y in ((300, -0.12), (262, -0.15), (225, -0.16))]
    sweep(part, [grip - ia * 0.12 - aa * 0.1 + g * (-0.1)] + thumb, 0.046, 4, "glove", taper=[1.0, 1.0, 0.95, 0.85])


def build_hand(parts, s, sx, wr, tip):
    """Big gloved hands, open and relaxed (V4.3, Alexandre: open, the right one closing on the sabre): the right hand
    is in the mesh twice, open (palm_r, shown with the sabre sheathed) and closed on the grip (fist_r, with the sabre
    in hand); the left one is open, its fingers on their own bone to close them (the two-handed cuts)."""
    if s == "r":
        parts.append(Part("hand_r", rigid("hand_r")))
        Op = Part("palm_r", rigid("palm_r"))
        open_hand(Op, sx, wr, tip)
        parts.append(Op)
        Fi = Part("fist_r", rigid("fist_r"))
        fist_on_grip(Fi, sx, wr, tip, sabre_grip())
        parts.append(Fi)
    else:
        Hd = Part("hand_l", rigid("hand_l"))
        a, i, f = hand_frame(sx, wr, tip)
        M = Matrix((i, f, a)).transposed()
        box(Hd, wr + a * 0.17 + i * 0.01, (0.13, 0.3, 0.3), "glove", rot=M)
        box(Hd, wr + a * 0.04, (0.17, 0.27, 0.1), "glove", rot=M)
        tb = wr + a * 0.12 + f * 0.15 + i * 0.04
        t1 = tb + (a * 0.55 + f * 0.7 + i * 0.25).normalized() * 0.13
        t2 = t1 + (a * 0.85 + f * 0.25 + i * 0.45).normalized() * 0.12
        sweep(Hd, [tb, t1, t2], 0.045, 4, "glove", taper=[1.0, 0.95, 0.82])
        parts.append(Hd)
        Fg = Part("fingers_l", rigid("fingers_l"))
        for k, (off, l1, l2) in enumerate(((0.11, 0.15, 0.12), (0.037, 0.165, 0.13), (-0.037, 0.155, 0.12), (-0.11, 0.125, 0.1))):
            base = wr + a * 0.31 + f * off
            curl = 0.3 + 0.06 * k
            d1 = (a * math.cos(curl) + i * math.sin(curl)).normalized()
            d2 = (a * math.cos(curl * 3.0) + i * math.sin(curl * 3.0)).normalized()
            m = base + d1 * l1
            sweep(Fg, [base - a * 0.03, m, m + d2 * l2], 0.041, 4, "glove", taper=[1.0, 0.95, 0.82])
        parts.append(Fg)


def keg_frame():
    """The rum barrel in his left hand (V4.4): its centre and axis in the rest pose (held by its belly, the palm
    against it, the axis forward; the drink animation turns the hand to bring its tap to his mouth)."""
    wl, el = WR["l"], EL["l"]
    a, i, f = hand_frame(1.0, wl, wl + (wl - el).normalized() * 0.3)
    return wl + a * 0.26 + i * 0.46, f, a, i


def build_keg(parts):
    """A rum barrel for a giant (1 block long): bulging staves of dark oak, three iron hoops, the lids, a tap at the
    front, and a little bone skull on its belly (like the pirates' rum barrels). Its own bone (keg, on the left hand),
    shown only while he drinks."""
    K = Part("keg", rigid("keg"))
    c, ax, a, i = keg_frame()
    L, n = 1.0, 12
    _, u, v = frame(ax)

    def circ(t, r):
        return [c + ax * (t * L) + (u * math.cos(k * 2 * math.pi / n) + v * math.sin(k * 2 * math.pi / n)) * r for k in range(n)]
    rings = [circ(t, r) for t, r in ((-0.5, 0.31), (-0.32, 0.36), (0.0, 0.39), (0.32, 0.36), (0.5, 0.31))]
    rings_loft(K, rings, "keg", cap0="keg", cap1="keg")
    for t, r in ((-0.42, 0.355), (0.0, 0.405), (0.42, 0.355)):
        rings_loft(K, [circ(t - 0.035, r), circ(t + 0.035, r)], "hoop")
    tap = c + ax * (0.5 * L)
    sweep(K, [tap - ax * 0.02 + u * 0.12, tap + ax * 0.12 + u * 0.12, tap + ax * 0.14 + u * 0.05], 0.04, 4, "hoop")
    skull = c - a * 0.0 + (-i) * 0.4
    nrm = (-i).normalized()
    M3 = Matrix((nrm.cross(ax).normalized(), ax, nrm)).transposed()
    box(K, skull, (0.17, 0.15, 0.03), "bone_white", rot=M3)
    box(K, skull - ax * 0.09, (0.11, 0.06, 0.03), "bone_white", rot=M3)
    parts.append(K)


def sabre_grip():
    """Where the right fist holds the grip: the sabre's own frame is placed so that the middle of its grip is here."""
    wr, el = WR["r"], EL["r"]
    return wr + (wr - el).normalized() * 0.14


# ---------------------------------------------------------------------- legs and boots
def build_legs(parts):
    for s in ("r", "l"):
        sx = -1 if s == "r" else 1
        hp, kn, an = HIP[s], KN[s], AN[s]
        L = Part("leg_" + s, chain([("pelvis", Vector((sx * 0.1, 0, 2.7))), ("thigh_" + s, hp), ("shin_" + s, kn), ("foot_" + s, an)], 0.12))
        th = kn - hp
        down_k = (an - kn).normalized()
        # the trousers go on down into the boot (V4.2): no gap behind the knee when it bends
        rings = [bring(hp + Vector((0, 0, 0.14)), th, 0.3, 0.3, 0.3), bring(hp.lerp(kn, 0.5), th, 0.28, 0.27, 0.3),
                 bring(kn + Vector((0, 0, 0.16)), th, 0.24, 0.24, 0.32), bring(kn + Vector((0, 0.01, 0.0)), down_k, 0.235, 0.235, 0.32),
                 bring(kn + Vector((0, 0.0, -0.16)), down_k, 0.225, 0.225, 0.32)]
        rings_loft(L, rings, "trousers", cap0="trousers", cap1="trousers")
        box(L, kn + Vector((0, -0.2, 0.1)), (0.2, 0.08, 0.18), "trousers", rot=Matrix.Rotation(-0.25, 3, "X"))   # the knee
        # the boot: a wide straight shaft, the folded cuff over the knee, a strap with its buckle above the ankle
        down = Vector((0, 0, -1))
        boot = [bring(kn + Vector((0, 0, 0.0)), down, 0.26, 0.26), bring(kn.lerp(an, 0.55), down, 0.27, 0.27),
                bring(an + Vector((0, 0, 0.06)), down, 0.28, 0.29)]
        rings_loft(L, boot, "boot", cap0="boot", cap1="boot")
        cuff = [bring(kn + Vector((0, 0.0, z)), down, r, r) for z, r in ((-0.06, 0.28), (-0.11, 0.315), (-0.38, 0.31), (-0.44, 0.275))]
        rings_loft(L, cuff, "boot", cap0="boot", cap1="boot")
        strap = [bring(an + Vector((0, 0, z)), down, 0.305, 0.315) for z in (0.27, 0.13)]
        rings_loft(L, strap, "belt", cap0="belt", cap1="belt")
        buckle_frame(L, an + Vector((sx * 0.13, -0.3, 0.2)), 0.18, 0.16, 0.045, "steel", facing=(sx * 0.4, -1, 0))
        parts.append(L)
        Ft = Part("foot_" + s, chain([("shin_" + s, an + Vector((0, 0, 0.2))), ("foot_" + s, an)], 0.05))
        x0 = an.x
        # the foot: heel to a broad square toe, a thick sole and a heel block
        prof = [(0.28, 0.0, 0.4), (0.08, 0.0, 0.44), (-0.18, 0.0, 0.34), (-0.42, 0.0, 0.25), (-0.62, 0.02, 0.2)]
        rings = []
        for y, z0, h in prof:
            w = 0.25 if y > -0.3 else 0.265
            rings.append([Vector((x0 - w, y, z0 + 0.06)), Vector((x0 + w, y, z0 + 0.06)), Vector((x0 + w * 0.9, y, z0 + h)), Vector((x0 - w * 0.9, y, z0 + h))])
        rings_loft(Ft, rings, "boot", cap0="boot", cap1="boot")
        box(Ft, (x0, -0.18, 0.035), (0.56, 0.94, 0.07), "sole")
        box(Ft, (x0, 0.2, 0.09), (0.5, 0.2, 0.12), "sole")
        parts.append(Ft)


# ---------------------------------------------------------------------- coat skirts (V4)
# The sheet's layers: four long skirts (two in front cut away towards the opening, so the legs show; two behind,
# longest at their outer corners, a slit up the middle), each already spread out at rest and turned a little away
# from its neighbours; over them short flaps at the hips (one across the back with three points, one at each side);
# the yoke on the back under the hair is with the body.
PANELS = [  # name, inner angle (at the belt, at the hem), outer angle (degrees from the front, + to his left),
    #         hem at the inner edge and at the outer edge, how far out (to lie over or under its neighbours),
    #         how much the hem swings out to the side and back at rest
    ("front_r", (-15, -36), -112, 1.62, 1.18, 0.03, (-0.12, 0.0)), ("front_l", (15, 36), 112, 1.62, 1.18, 0.03, (0.12, 0.0)),
    ("back_r", (-93, -93), -177, 1.3, 1.04, 0.0, (-0.16, 0.2)), ("back_l", (93, 93), 177, 1.3, 1.04, 0.0, (0.16, 0.2))]
TOP = 2.93


def skirt_point(phi, z, extra=0.0):
    """A point of the skirt's surface: from the belt (an ellipse round the waist), flaring out towards the hem."""
    u = max(0.0, min(1.0, (TOP - z) / (TOP - 0.9)))
    f = u ** 1.1
    rx = 0.56 + 0.5 * f + extra
    back = 0.5 - 0.5 * math.cos(phi)              # 0 in front, 1 behind
    ry = 0.5 + (0.1 + 0.3 * back) * f + extra
    return Vector((math.sin(phi) * rx, -math.cos(phi) * ry, z))


def build_skirts(parts):
    for name, (in0, in1), out_a, hem_in, hem_out, extra, (swing_x, swing_y) in PANELS:
        seg = ["coat_%s_%d" % (name, k) for k in range(3)]
        L = TOP - min(hem_in, hem_out)
        P = Part("skirt_" + name, by_z([(seg[0], 9), (seg[1], TOP - L / 3), (seg[2], TOP - 2 * L / 3)], 0.14))
        cols, rows = 8, 7
        outer, inner = [], []
        for i in range(rows + 1):
            o_row, i_row = [], []
            for j in range(cols + 1):
                v = j / cols
                hem = hem_in + (hem_out - hem_in) * v ** 0.8
                z = TOP - (TOP - hem) * i / rows
                u = (TOP - z) / (TOP - 0.9)
                a_in = in0 + (in1 - in0) * min(1.0, u * 1.3)
                phi = math.radians(a_in + (out_a - a_in) * v)
                if i == rows:                          # a hem of points, the corners longest
                    z = hem - (0.18 if j % 2 == 1 else -0.02) - (0.08 if j in (0, cols) else 0.0) + RNG.uniform(-0.03, 0.03)
                fold = 0.05 * (j % 2) * min(1.0, i / 2.0)          # the folds: every other column stands out
                # spread at rest: the lower the more it swings out (sideways for the front ones, back for the back ones)
                sw = Vector((swing_x * u ** 1.5, swing_y * u ** 1.5, 0.0))
                o_row.append(skirt_point(phi, z, 0.075 + extra + fold) + sw)
                i_row.append(skirt_point(phi, z, extra + fold) + sw)
            outer.append(o_row)
            inner.append(i_row)
        shell(P, outer, inner, "coat", "lining", edge="bronze")
        if name.startswith("front"):
            for z in (2.62, 2.3, 1.98):
                u = (TOP - z) / (TOP - 0.9)
                a = (in0 + (in1 - in0) * min(1.0, u * 1.3)) + (5 if name.endswith("_l") else -5)
                box(P, skirt_point(math.radians(a), z, 0.15 + extra) + Vector((swing_x * u ** 1.5, 0, 0)), (0.08, 0.08, 0.08), "bronze")
        parts.append(P)
    # the flaps at the hips: across the back (three points, the middle one lowest), and one at each side
    for name, a0, a1, hem, points, w in (
            ("hip_back", 128, 232, 2.08, (1, 3, 5), lambda p: by_z([("coat_back_%s_0" % ("l" if p[0] > 0 else "r"), 9),
                                                                      ("coat_back_%s_1" % ("l" if p[0] > 0 else "r"), 2.3)], 0.12)(p)),
            ("hip_r", -128, -62, 2.24, (1, 3), by_z([("coat_back_r_0", 9), ("coat_back_r_1", 2.3)], 0.12)),
            ("hip_l", 62, 128, 2.24, (1, 3), by_z([("coat_back_l_0", 9), ("coat_back_l_1", 2.3)], 0.12))):
        P = Part("skirt_" + name, w)
        cols, rows = 6, 3
        outer, inner = [], []
        for i in range(rows + 1):
            o_row, i_row = [], []
            for j in range(cols + 1):
                phi = math.radians(a0 + (a1 - a0) * j / cols)
                z = TOP - (TOP - hem) * i / rows
                if i == rows:
                    z = hem - (0.2 if j in points else -0.02) - (0.1 if name == "hip_back" and j == 3 else 0.0)
                o_row.append(skirt_point(phi, z, 0.13))
                i_row.append(skirt_point(phi, z, 0.085))
            outer.append(o_row)
            inner.append(i_row)
        shell(P, outer, inner, "coat", "lining", edge="bronze")
        parts.append(P)


# ---------------------------------------------------------------------- Brise-Horizon
BLADE_L = 2.1


SABRE_GRIP_MID = 0.3                                       # from the guard to the middle of the grip
HILT = Vector((0.47, -0.56, 2.96))                        # the sheathed hilt, in front of his left hip
SCAB_DIR = Vector((0.26, 0.2, -1.0))                       # the scabbard hangs down, a little out and back


def _scabbard_rot():
    d = SCAB_DIR.normalized()                              # where the blade points, sheathed
    xw = Vector((-1.0, 0.0, 0.0))                         # the flat of the blade faces out: its curve follows the hip
    xw = (xw - d * xw.dot(d)).normalized()
    yw = -d
    zw = xw.cross(yw)
    m = Matrix((xw, yw, zw)).transposed()
    return m.to_4x4()


SCABBARD_ROT = _scabbard_rot()


def blade_lines(s):
    """Spine and edge heights (local z) at s along the blade (local -y). The edge is convex, the tip rises."""
    u = s / BLADE_L
    centre = 0.5 * u ** 2.4
    width = 0.27 + 0.16 * math.sin(min(1.0, u / 0.68) * math.pi / 2) if u < 0.68 else 0.43 * (1.0 - (u - 0.68) / 0.32) ** 0.85
    spine = centre + width * 0.32
    if 0.5 < u < 0.58:                         # the notch on the back, then the spike
        spine -= 0.07 * math.sin((u - 0.5) / 0.08 * math.pi)
    if 0.58 <= u < 0.66:
        spine += 0.06 * math.sin((u - 0.58) / 0.08 * math.pi)
    edge = centre - width * 0.68
    if u > 0.97:
        spine = edge = centre
    return spine, edge


def build_sabre(part, M4, glow_crack=True):
    """The sabre in its own frame: grip along +y behind the guard, the blade along -y, spine up (+z)."""
    def P(x, y, z):
        return (M4 @ Vector((x, y, z, 1.0))).to_3d()
    steps = 22
    rows = []
    for i in range(steps + 1):
        s = BLADE_L * i / steps
        sp, ed = blade_lines(s)
        thick = 0.055 * (1.0 - 0.6 * s / BLADE_L)
        mid = sp + (ed - sp) * 0.55
        rows.append([(thick / 2, -s, sp), (thick / 2, -s, mid), (0.006, -s, ed), (-0.006, -s, ed), (-thick / 2, -s, mid), (-thick / 2, -s, sp)])
    vs = [[part.v(P(*p)) for p in r] for r in rows]
    for i in range(steps):
        u0, u1 = i / steps, (i + 1) / steps
        for j in range(6):
            a, b = vs[i][j], vs[i][(j + 1) % 6]
            c, d = vs[i + 1][(j + 1) % 6], vs[i + 1][j]
            # attr: (along, across 0 spine .. 1 edge) for the paint
            acr = {0: 0.0, 1: 0.55, 2: 1.0, 3: 1.0, 4: 0.55, 5: 0.0}
            part.face([a, b, c, d], "blade", attr=[(u0, acr[j]), (u0, acr[(j + 1) % 6]), (u1, acr[(j + 1) % 6]), (u1, acr[j])])
    part.face(list(reversed(vs[0])), "blade")
    # guard: a bronze bar, the diamond with the compass rose on each side, the hooked quillons
    gb = Matrix(M4)
    box(part, P(0, 0.04, 0.03), (0.16, 0.09, 0.5), "bronze", rot=M4.to_3x3())
    dia = M4.to_3x3() @ Matrix.Rotation(math.pi / 4, 3, "X")
    box(part, P(0, 0.02, 0.03), (0.2, 0.25, 0.25), "bronze", rot=dia)
    for sx in (-1, 1):
        rose(part, P(sx * 0.102, 0.02, 0.03), (M4.to_3x3() @ Vector((sx, 0, 0))).normalized(), 0.085)
    # the quillons hook back towards the pommel: the upper one like a question mark, the lower one round the fist
    up = [P(0, 0.04, 0.25), P(0, 0.07, 0.42), P(0, 0.17, 0.53), P(0, 0.29, 0.51), P(0, 0.33, 0.4)]
    sweep(part, up, 0.065, 4, "bronze", taper=[1.0, 1.0, 0.95, 0.85, 0.7])
    dn = [P(0, 0.04, -0.2), P(0, 0.08, -0.34), P(0, 0.22, -0.4), P(0, 0.42, -0.37), P(0, 0.52, -0.26)]
    sweep(part, dn, 0.06, 4, "bronze", taper=[1.0, 1.0, 0.95, 0.85, 0.75])
    # grip, wrapped, and the faceted pommel
    for k in range(7):
        y0 = 0.07 + k * 0.065
        rings_loft(part, [ring_at(P(0, y0, 0.0), M4.to_3x3() @ Vector((0, 1, 0)), r, r, 8)
                          for r in (0.06, 0.068, 0.068, 0.06)][:2] +
                   [ring_at(P(0, y0 + 0.06, 0.0), M4.to_3x3() @ Vector((0, 1, 0)), 0.06, 0.06, 8)], "grip", cap0="grip", cap1="grip")
    rings_loft(part, [ring_at(P(0, y, 0.0), M4.to_3x3() @ Vector((0, 1, 0)), r, r, 8, rot=math.pi / 8)
                      for y, r in ((0.53, 0.085), (0.56, 0.12), (0.68, 0.12), (0.72, 0.08))], "bronze", cap0="bronze", cap1="bronze")


def build_weapons(parts):
    # in the right fist: grip along y through the fist centre, blade forward (shown only when drawn)
    wr, el = WR["r"], EL["r"]
    axis = (wr - el).normalized()
    fist = wr + axis * 0.14
    S = Part("sabre", rigid("sabre"))
    # V4.3: the middle of the grip (0.3 behind the guard) in the fist, not the guard
    build_sabre(S, Matrix.Translation(fist + Vector((0.0, -SABRE_GRIP_MID, 0.0))))
    parts.append(S)
    # sheathed on the left hip: hilt up by the belt, the blade down and back in its scabbard
    hilt = HILT
    M4 = Matrix.Translation(hilt) @ SCABBARD_ROT
    Sc = Part("scabbard", chain([("hilt_sheathed", hilt + Vector((0, 0, 0.3))), ("scabbard", hilt)], 0.02))
    # the hilt (same as the sabre's) and the scabbard around the blade
    tmp = Part("tmp", rigid("hilt_sheathed"))
    build_sabre(tmp, M4)
    # keep the hilt only: drop the blade faces
    for f in list(tmp.bm.faces):
        if MATS[f.material_index] == "blade":
            tmp.bm.faces.remove(f)
    for v in [v for v in tmp.bm.verts if not v.link_faces]:
        tmp.bm.verts.remove(v)
    tmp.name = "hilt_sheathed"
    parts.append(tmp)

    def Pp(x, y, z):
        return (M4 @ Vector((x, y, z, 1.0))).to_3d()
    steps = 10
    rows = []
    for i in range(steps + 1):
        s = (BLADE_L - 0.05) * i / steps
        sp, ed = blade_lines(s)
        sp, ed = sp + 0.04, ed - 0.03
        if i == steps:
            sp, ed = sp - 0.02, ed + 0.02
        rows.append([Pp(0.06, -s, sp), Pp(0.06, -s, ed), Pp(-0.06, -s, ed), Pp(-0.06, -s, sp)])
    vs = rings_loft(Sc, rows, "boot", cap0="bronze", cap1="bronze",
                    mats=lambda i, j, c: "bronze" if i in (0, 4, 9) else None)
    parts.append(Sc)


# ====================================================================== armature
BONES = {}   # name -> (head, tail, parent)


def define_bones():
    B = BONES
    B.clear()
    B["pelvis"] = ((0, 0, 2.45), (0, 0, 2.92), None)
    B["torso"] = ((0, 0, 2.95), (0, 0, 3.6), "pelvis")
    B["chest"] = ((0, 0, 3.62), (0, 0, 4.38), "torso")
    B["neck"] = ((0, 0.02, 4.44), (0, 0.02, 4.62), "chest")
    B["head"] = ((0, 0.0, 4.62), (0, 0.0, 5.3), "neck")
    B["beard"] = ((0, -0.2, 4.78), (0, -0.34, 4.42), "head")
    B["beard_mid"] = ((0, -0.34, 4.42), (0, -0.47, 4.15), "beard")
    B["beard_tip"] = ((0, -0.47, 4.15), (0, -0.53, 3.9), "beard_mid")
    B["hair_back"] = ((0, 0.24, 4.95), (0, 0.36, 4.45), "head")
    B["hair_low"] = ((0, 0.36, 4.45), (0, 0.48, 3.95), "hair_back")
    for s, sx in (("r", -1), ("l", 1)):
        B["shoulder_" + s] = ((sx * 0.2, 0.02, 4.3), tuple(SH[s]), "chest")
        B["arm_" + s] = (tuple(SH[s]), tuple(EL[s]), "shoulder_" + s)
        B["epaulette_" + s] = (tuple(EPAULETTE[s]), tuple(EPAULETTE[s] + Vector((0, 0, 0.2))), "arm_" + s)
        B["forearm_" + s] = (tuple(EL[s]), tuple(WR[s]), "arm_" + s)
        tip = WR[s] + (WR[s] - EL[s]).normalized() * 0.3
        B["hand_" + s] = (tuple(WR[s]), tuple(tip), "forearm_" + s)
        B["thigh_" + s] = (tuple(HIP[s]), tuple(KN[s]), "pelvis")
        B["shin_" + s] = (tuple(KN[s]), tuple(AN[s]), "thigh_" + s)
        B["foot_" + s] = (tuple(AN[s]), (AN[s].x, -0.55, 0.12), "shin_" + s)
    wl, el = WR["l"], EL["l"]
    axis = (wl - el).normalized()
    B["fingers_l"] = (tuple(wl + axis * 0.31), tuple(wl + axis * 0.55), "hand_l")
    wr_, er_ = WR["r"], EL["r"]
    ar = (wr_ - er_).normalized()
    B["palm_r"] = (tuple(wr_ + ar * 0.02), tuple(wr_ + ar * 0.3), "hand_r")
    B["fist_r"] = (tuple(wr_ + ar * 0.02), tuple(wr_ + ar * 0.25), "hand_r")
    al = (WR["l"] - EL["l"]).normalized()
    B["keg"] = (tuple(WR["l"] + al * 0.02), tuple(WR["l"] + al * 0.3), "hand_l")
    for name, (in0, in1), out_a, hem_in, hem_out, extra, swing in PANELS:
        mid = math.radians(((in0 + in1) / 2 + out_a) / 2)
        L = TOP - min(hem_in, hem_out)
        parent = "pelvis"
        for k in range(3):
            z0, z1 = TOP - L * k / 3, TOP - L * (k + 1) / 3
            h = skirt_point(mid, z0, 0.03 + extra)
            t = skirt_point(mid, z1, 0.03 + extra)
            B["coat_%s_%d" % (name, k)] = (tuple(h), tuple(t), parent)
            parent = "coat_%s_%d" % (name, k)
    wr = WR["r"]
    fist = wr + (wr - EL["r"]).normalized() * 0.14
    B["sabre"] = (tuple(fist), tuple(fist + Vector((0, -0.5, 0))), "hand_r")
    hilt = HILT
    B["scabbard"] = (tuple(hilt), tuple(hilt + SCAB_DIR), "pelvis")
    B["hilt_sheathed"] = (tuple(hilt), tuple(hilt + Vector((0, 0, 0.3))), "scabbard")


def make_armature():
    arm = bpy.data.armatures.new("SeaLordRig")
    ob = bpy.data.objects.new("SeaLordRig", arm)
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


# ====================================================================== assembly
def assemble(parts, rig):
    objs = []
    mats = [bpy.data.materials.get(n) or bpy.data.materials.new(n) for n in MATS]
    for P in parts:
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
    body.name = "SeaLord"
    for f in body.data.polygons:
        f.use_smooth = False
    mod = body.modifiers.new("rig", "ARMATURE")
    mod.object = rig
    body.parent = rig
    return body


def unwrap(body):
    bpy.context.view_layer.objects.active = body
    bpy.ops.object.select_all(action="DESELECT")
    body.select_set(True)
    bpy.ops.object.mode_set(mode="EDIT")
    bpy.ops.mesh.select_all(action="SELECT")
    bpy.ops.mesh.quads_convert_to_tris(quad_method="BEAUTY", ngon_method="BEAUTY")
    body.data.uv_layers.active = body.data.uv_layers["UVMap"] if "UVMap" in body.data.uv_layers else body.data.uv_layers.new(name="UVMap")
    bpy.ops.uv.smart_project(angle_limit=math.radians(50), island_margin=0.004, area_weight=0.0, correct_aspect=True, scale_to_bounds=False)
    bpy.ops.uv.average_islands_scale()
    bpy.ops.uv.pack_islands(rotate=False, margin=0.004)
    bpy.ops.object.mode_set(mode="OBJECT")


def build():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    define_bones()
    parts = []
    build_body(parts)
    build_head(parts)
    build_arms(parts)
    build_legs(parts)
    build_skirts(parts)
    build_weapons(parts)
    rig = make_armature()
    body = assemble(parts, rig)
    # the UV map used by the game ("attr" carries the blade's coordinates for the paint)
    body.data.uv_layers.new(name="UVMap")
    body.data.uv_layers.active = body.data.uv_layers["UVMap"]
    unwrap(body)
    body.data.uv_layers["UVMap"].active_render = True
    return rig, body


if __name__ == "__main__":
    rig, body = build()
    print("faces", len(body.data.polygons), "verts", len(body.data.vertices))
    os.makedirs("/tmp/sl4", exist_ok=True)
    bpy.ops.wm.save_as_mainfile(filepath="/tmp/sl4/sea_lord_raw.blend")
