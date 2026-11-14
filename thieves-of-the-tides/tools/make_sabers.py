"""
Sabers as real 3D meshes (Forge OBJ loader) + inventory icons rendered from the same meshes.

Layout = the vanilla handheld sprite layout, so every vanilla / Epic Fight / mob pose holds them like a sword:
  handle at the lower left, blade towards the upper right, in the XY plane around z = 8 (model pixels).
  The cutting edge is on the UPPER-LEFT side of the diagonal: in hand, that side faces down / forward (checked with posekit).
  Real saber geometry: the blade leaves the grip straight and bends back towards the spine, so the edge is the convex side.
Run: python tools/make_sabers.py   (TIDES_PREVIEW=dir for previews)
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from art import ASSETS, ramp, rgba, shade  # noqa: E402
import posekit as pk  # noqa: E402

PREV = os.environ.get("TIDES_PREVIEW", "")
A = np.array([1.0, 1.0, 0.0]) / math.sqrt(2)      # along the weapon, handle -> tip
E = np.array([-1.0, 1.0, 0.0]) / math.sqrt(2)     # towards the cutting edge
Z = np.array([0.0, 0.0, 1.0])
HANDHELD = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
}
TILE = 16
TILES = ["flat", "bevel", "spine", "edge", "grip", "guard", "guard_dark", "pommel", "gem", "wrap"]


# ------------------------------------------------------------------ texture atlas (64x64, 16px tiles)
def atlas(blade, guard, grip, gem, wrap, etch=None):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 255))
    px = img.load()
    rng = np.random.default_rng(5)
    br = ramp(blade, 8, 0.55)
    gr = ramp(guard, 6, 0.6)
    gp = ramp(grip, 5, 0.5)
    wr = ramp(wrap, 4, 0.5)
    gm = ramp(gem, 4, 0.6)

    def tile(i, fn):
        ox, oy = (i % 4) * TILE, (i // 4) * TILE
        for y in range(TILE):
            for x in range(TILE):
                px[ox + x, oy + y] = rgba(fn(x, y))

    def flat(x, y):           # u = x along the blade, v = y spine(0) -> bevel(15)
        c = br[3 + (1 if y > 9 else 0) + (1 if y > 13 else 0)]
        if 3 <= y <= 5 and x < 11:
            c = br[1] if y == 4 else br[2]            # fuller
        if etch and x < 5 and 7 <= y <= 9 and (x + y) % 2 == 0:
            c = etch
        if rng.random() < 0.06:
            c = shade(c, 0.08)
        return c

    tile(0, flat)
    tile(1, lambda x, y: br[6] if y < 5 else br[5])                       # bevel: polished
    tile(2, lambda x, y: br[2] if y % 8 else br[1])                       # spine
    tile(3, lambda x, y: br[7])                                           # edge
    tile(4, lambda x, y: gp[1 + (x % 4 == 0) + (1 if (x + y // 3) % 4 == 2 else 0)])    # leather grip, wrapped
    tile(5, lambda x, y: gr[3 + (1 if y < 4 else 0) - (1 if y > 12 else 0) + (1 if (x + y) % 9 == 0 else 0)])
    tile(6, lambda x, y: gr[1 + (1 if y < 3 else 0)])
    tile(7, lambda x, y: gr[4 if (x + y) % 5 else 5])
    tile(8, lambda x, y: gm[3 if (x < 6 and y < 6) else 1 if x + y > 20 else 2])
    tile(9, lambda x, y: wr[2 + (1 if x % 3 == 0 else 0) - (1 if x % 3 == 2 else 0)])  # twisted wire
    return img


def uv_rect(tile, u0, u1, v0, v1):
    i = TILES.index(tile)
    ox, oy = (i % 4) * TILE, (i // 4) * TILE
    ins = 0.5

    def f(u, v):
        x = ox + ins + (TILE - 2 * ins) * u
        y = oy + ins + (TILE - 2 * ins) * v
        return (x / 64.0, 1.0 - y / 64.0)          # OBJ convention (v up); the model JSON sets flip_v
    return [f(u0, v0), f(u1, v0), f(u1, v1), f(u0, v1)]


# ------------------------------------------------------------------ mesh builder
class Obj:
    def __init__(self):
        self.faces = []        # (material, [p0..p3], [uv0..uv3])

    def quad(self, mat, pts, uvs):
        self.faces.append((mat, [np.array(p, float) for p in pts], uvs))

    def strip(self, mat, rings, u_of, v_of, closed=False, tile=None):
        """rings: list of point lists (same length). Quads between consecutive rings and consecutive points."""
        n = len(rings[0])
        last = n if closed else n - 1
        for i in range(len(rings) - 1):
            for j in range(last):
                k = (j + 1) % n
                pts = [rings[i][j], rings[i + 1][j], rings[i + 1][k], rings[i][k]]
                u0, u1 = u_of(i), u_of(i + 1)
                v0, v1 = v_of(j), v_of(j + 1)
                uv = uv_rect(tile or mat, 0, 1, 0, 1)
                uv = uv_rect(tile or mat, u0, u1, v0, v1)
                self.quad(mat, pts, [uv[0], uv[1], uv[2], uv[3]])

    def write(self, path, mtl_name, materials):
        verts, vts, vns, lines = [], [], [], []
        cur = None
        for mat, pts, uvs in self.faces:
            n = np.cross(pts[1] - pts[0], pts[2] - pts[0])
            if np.linalg.norm(n) < 1e-9 and len(pts) > 3:
                n = np.cross(pts[2] - pts[0], pts[3] - pts[0])
            ln = np.linalg.norm(n)
            if ln < 1e-9:
                continue
            n = n / ln
            if mat != cur:
                lines.append("usemtl " + mat)
                cur = mat
            idx = []
            for p, uv in zip(pts, uvs):
                verts.append(p / 16.0)
                vts.append(uv)
                idx.append((len(verts), len(vts)))
            vns.append(n)
            lines.append("f " + " ".join("%d/%d/%d" % (vi, ti, len(vns)) for vi, ti in idx))
        with open(path, "w") as f:
            f.write("# Thieves of the Tides saber\nmtllib %s\n" % mtl_name)
            for v in verts:
                f.write("v %.5f %.5f %.5f\n" % tuple(v))
            for t in vts:
                f.write("vt %.5f %.5f\n" % t)
            for n in vns:
                f.write("vn %.4f %.4f %.4f\n" % tuple(n))
            f.write("\n".join(lines) + "\n")
        with open(os.path.join(os.path.dirname(path), mtl_name), "w") as f:
            for m in materials:
                f.write("newmtl %s\nmap_Kd #%s\n\n" % (m, m))


def ring(center, axis, radius_a, radius_b, n=8, rot=0.0):
    """Polygon around a 3D axis; radius_a along the in-plane perpendicular (E-like), radius_b along Z-like."""
    axis = axis / np.linalg.norm(axis)
    side = np.cross(Z, axis)
    if np.linalg.norm(side) < 1e-6:
        side = np.cross(E, axis)
    side /= np.linalg.norm(side)
    up = np.cross(axis, side)
    return [center + side * math.cos(rot + 2 * math.pi * i / n) * radius_a + up * math.sin(rot + 2 * math.pi * i / n) * radius_b
            for i in range(n)]


def tube(obj, mat, path, radii, n=8, u_scale=1.0, caps=True, tile=None):
    """Swept polygon along a polyline (path: list of points), radii: list of (ra, rb)."""
    rings = []
    for i, p in enumerate(path):
        if i == 0:
            d = path[1] - path[0]
        elif i == len(path) - 1:
            d = path[-1] - path[-2]
        else:
            d = path[i + 1] - path[i - 1]
        rings.append(ring(p, d, radii[i][0], radii[i][1], n, rot=math.pi / n))
    total = sum(np.linalg.norm(path[i + 1] - path[i]) for i in range(len(path) - 1))
    acc = [0.0]
    for i in range(len(path) - 1):
        acc.append(acc[-1] + np.linalg.norm(path[i + 1] - path[i]))
    obj.strip(mat, rings, lambda i: min(1.0, acc[i] / max(total, 1e-6) * u_scale), lambda j: j / n, closed=True, tile=tile)
    if caps:
        for rg, rev in ((rings[0], True), (rings[-1], False)):
            c = sum(rg) / len(rg)
            for j in range(n):
                k = (j + 1) % n
                pts = [c, rg[j], rg[k], c] if not rev else [c, rg[k], rg[j], c]
                obj.quad(mat, pts, uv_rect(tile or mat, 0.4, 0.6, 0.4, 0.6))
    return rings


def blade(obj, origin, length, width0, width1, curve, thick, clip=0.8, pts=26):
    """Curved single-edged blade. origin = guard point on the grip axis."""
    rings = []
    for i in range(pts + 1):
        t = i / pts
        s = t * length
        bow = -curve * t ** 1.8                                 # bends back towards the spine
        c = origin + A * s + E * bow
        # tangent for a proper perpendicular
        t2 = min(1.0, t + 0.01)
        c2 = origin + A * (t2 * length) + E * (-curve * t2 ** 1.8)
        tan = c2 - c if t < 1 else c - (origin + A * ((t - 0.01) * length) + E * (-curve * (t - 0.01) ** 1.8))
        tan /= np.linalg.norm(tan)
        perp = np.cross(Z, tan)                                 # towards E (edge side)
        if perp @ E < 0:
            perp = -perp
        w = width0 + (width1 - width0) * min(1.0, t / 0.78)
        ws = 0.38 * w                                           # spine side
        we = 0.62 * w
        if t > clip:                                           # clipped point: the edge sweeps up to the spine
            k = (t - clip) / (1 - clip)
            ws = ws * (1 - 0.35 * k)
            we = we - (we + ws * 0.97) * k ** 1.6
        th = thick * (1 - 0.45 * t)
        sp = c - perp * ws
        ed = c + perp * we
        bv = sp + (ed - sp) * 0.55
        tb, te = th * 0.72, max(0.10, th * 0.12)
        if t > 0.97:
            te, tb = 0.06, th * 0.3
            th = th * 0.45
        rings.append([sp + Z * th / 2, bv + Z * tb / 2, ed + Z * te / 2, ed - Z * te / 2, bv - Z * tb / 2, sp - Z * th / 2])
    mats = ["flat", "bevel", "edge", "bevel", "flat", "spine"]
    for j in range(6):
        k = (j + 1) % 6
        mat = mats[j]
        for i in range(pts):
            u0, u1 = i / pts, (i + 1) / pts
            p = [rings[i][j], rings[i + 1][j], rings[i + 1][k], rings[i][k]]
            if mat == "flat" and j == 4:
                uv = uv_rect("flat", u0, u1, 1, 0)
            else:
                uv = uv_rect(mat, u0, u1, 0, 1)
            obj.quad(mat, p, uv)
    # base cap (hidden under the guard, but closes the mesh)
    r = rings[0]
    obj.quad("spine", [r[0], r[5], r[4], r[1]], uv_rect("spine", 0, 1, 0, 1))
    obj.quad("spine", [r[1], r[4], r[3], r[2]], uv_rect("spine", 0, 1, 0, 1))
    tip = rings[-1]
    return tip


def bezier(p0, p1, p2, n):
    return [(1 - t) ** 2 * p0 + 2 * t * (1 - t) * p1 + t * t * p2 for t in (i / n for i in range(n + 1))]


def box(obj, mat, center, ax, ay, az, hx, hy, hz, tile=None):
    """Oriented box: unit axes ax, ay, az with half sizes."""
    c = [center + ax * sx * hx + ay * sy * hy + az * sz * hz for sx in (-1, 1) for sy in (-1, 1) for sz in (-1, 1)]
    # index: (sx, sy, sz) -> i = (sx>0)*4 + (sy>0)*2 + (sz>0)
    faces = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]
    for f in faces:
        obj.quad(mat, [c[i] for i in f], uv_rect(tile or mat, 0, 1, 0, 1))


# ------------------------------------------------------------------ the four sabers
SPECS = {
    # name: blade colour, guard, grip, gem, wrap, geometry
    "pirate_saber": dict(blade=(168, 172, 182), guard=(96, 92, 100), grip=(92, 58, 36), gem=(120, 116, 124), wrap=(150, 140, 120),
                         length=13.6, w0=1.9, w1=2.35, curve=1.8, thick=0.95, guard_style="shell", grip_len=4.6, etch=None),
    "navy_cutlass": dict(blade=(204, 210, 224), guard=(206, 168, 76), grip=(30, 40, 92), gem=(206, 168, 76), wrap=(220, 190, 110),
                         length=13.0, w0=1.9, w1=2.1, curve=1.0, thick=0.9, guard_style="cup", grip_len=4.6, etch=None),
    "captain_saber": dict(blade=(200, 206, 222), guard=(236, 190, 62), grip=(130, 26, 34), gem=(214, 40, 60), wrap=(240, 206, 110),
                          length=14.4, w0=1.7, w1=2.1, curve=2.1, thick=0.9, guard_style="basket", grip_len=4.8, etch=(232, 190, 80)),
    "great_saber": dict(blade=(214, 220, 234), guard=(236, 190, 62), grip=(30, 40, 84), gem=(60, 120, 220), wrap=(240, 206, 110),
                        length=16.4, w0=2.3, w1=2.8, curve=2.2, thick=1.1, guard_style="grand", grip_len=6.6, etch=(226, 186, 76)),
}
MATS = ["flat", "bevel", "spine", "edge", "grip", "guard", "guard_dark", "pommel", "gem", "wrap"]


def build(spec):
    obj = Obj()
    gl = spec["grip_len"]
    hand = np.array([3.0, 3.0, 8.0])                    # where the fist closes (vanilla handheld layout, see posekit)
    guard_pt = hand + A * (gl * 0.5 + 0.4)
    pommel_pt = hand - A * (gl * 0.5 + 0.2)
    # ---- blade
    blade(obj, guard_pt + A * 0.3, spec["length"], spec["w0"], spec["w1"], spec["curve"], spec["thick"],
          clip=0.78 if spec["guard_style"] != "grand" else 0.8)
    # ---- ricasso collar + guard
    style = spec["guard_style"]
    box(obj, "guard", guard_pt, A, E, Z, 0.45, 1.9 if style != "grand" else 2.2, 0.75)                     # ferrule / langet block
    if style in ("shell", "cup", "basket"):
        # quillon towards the spine with a little curl
        q = bezier(guard_pt - E * 1.2, guard_pt - E * 2.6 + A * 0.2, guard_pt - E * 3.2 + A * 1.0, 5)
        tube(obj, "guard", q, [(0.45 - 0.05 * i, 0.45 - 0.05 * i) for i in range(len(q))], n=6)
        # knuckle bow: from the edge end of the guard, round the fingers, to the pommel
        kb0 = guard_pt + E * 2.0
        kb = bezier(kb0, (kb0 + pommel_pt) / 2 + E * 2.4 - A * 0.2, pommel_pt + E * 0.6, 9)
        tube(obj, "guard", kb, [(0.42, 0.55)] * len(kb), n=6)
    if style == "shell":
        # small oval shell plate in front of the hand
        shell = [guard_pt + E * 0.8 + Z * 0.9 + A * 0.1, guard_pt + E * 0.8 - Z * 0.9 + A * 0.1]
        tube(obj, "guard_dark", [guard_pt + E * 0.6 - A * 0.05, guard_pt + E * 0.6 + A * 0.25], [(1.7, 1.5), (1.6, 1.4)], n=10)
        del shell
    elif style == "cup":
        # figure-8 / half-basket plate (navy pattern 1804 cutlass)
        tube(obj, "guard", [guard_pt + E * 0.7 - A * 0.15, guard_pt + E * 0.9 + A * 0.25], [(2.2, 1.6), (2.4, 1.75)], n=12)
        tube(obj, "guard_dark", [guard_pt + E * 0.9 - A * 0.6, guard_pt + E * 0.9 - A * 0.14], [(1.6, 1.2), (2.15, 1.55)], n=12, caps=False)
    elif style == "basket":
        for side in (-1, 1):
            b = bezier(guard_pt + E * 1.4 + Z * side * 0.9, (guard_pt + pommel_pt) / 2 + E * 2.0 + Z * side * 1.9, pommel_pt + E * 0.4 + Z * side * 0.5, 8)
            tube(obj, "guard", b, [(0.3, 0.3)] * len(b), n=5)
        tube(obj, "guard", [guard_pt + E * 0.7 - A * 0.1, guard_pt + E * 0.8 + A * 0.25], [(1.9, 1.5), (2.0, 1.6)], n=12)
    elif style == "grand":
        # long cross-guard with drooping quillons and a central langet with a gem
        q = bezier(guard_pt - E * 3.8 - A * 0.9, guard_pt, guard_pt + E * 3.8 - A * 0.9, 10)
        tube(obj, "guard", q, [(0.55 + 0.25 * math.sin(math.pi * i / 10), 0.6) for i in range(11)], n=8)
        for side in (-1, 1):
            tube(obj, "pommel", [q[0 if side < 0 else -1] - A * 0.1, q[0 if side < 0 else -1] - A * 0.1 + (A * -0.2)], [(0.85, 0.85), (0.5, 0.5)], n=8)
        box(obj, "guard", guard_pt + A * 1.0, A, E, Z, 1.1, 0.9, 0.55)
        tube(obj, "gem", [guard_pt + A * 0.4 + Z * 0.55, guard_pt + A * 0.4 + Z * 0.75], [(0.6, 0.6), (0.35, 0.35)], n=8)
        tube(obj, "gem", [guard_pt + A * 0.4 - Z * 0.55, guard_pt + A * 0.4 - Z * 0.75], [(0.6, 0.6), (0.35, 0.35)], n=8)
    # ---- grip: slightly barrel-shaped, wire-wrapped
    g = [pommel_pt + A * 0.3 + (guard_pt - pommel_pt - A * 0.6) * (i / 6) for i in range(7)]
    rr = [0.62 + 0.14 * math.sin(math.pi * i / 6) for i in range(7)]
    tube(obj, "grip", g, [(r, r * 0.9) for r in rr], n=8)
    for i in range(1, 6):
        c = g[i]
        tube(obj, "wrap", [c - A * 0.12, c + A * 0.12], [(rr[i] + 0.08, rr[i] * 0.9 + 0.08)] * 2, n=8)
    # ---- pommel / backstrap cap
    if style == "grand":
        tube(obj, "pommel", [pommel_pt - A * 0.4, pommel_pt + A * 0.1, pommel_pt + A * 0.6], [(0.6, 0.6), (1.05, 1.05), (0.7, 0.7)], n=10)
        tube(obj, "gem", [pommel_pt - A * 0.75, pommel_pt - A * 0.3], [(0.3, 0.3), (0.65, 0.65)], n=8)
    else:
        tube(obj, "pommel", [pommel_pt - A * 0.15, pommel_pt + A * 0.25, pommel_pt + A * 0.65], [(0.55, 0.5), (0.95, 0.8), (0.7, 0.65)], n=8)
        if spec["gem"] != spec["guard"]:
            tube(obj, "gem", [pommel_pt - A * 0.35, pommel_pt - A * 0.05], [(0.25, 0.25), (0.5, 0.45)], n=8)
    return obj


def mesh_for_preview(obj, tex):
    m = pk.Mesh()
    arr = np.array(tex.convert("RGBA"))
    for mat, pts, uvs in obj.faces:
        m.add(np.array(pts), [(u * 64, (1 - v) * 64) for u, v in uvs], arr)
    return m


def icon(obj, tex, size=32, margin=1.0):
    """Inventory icon rendered straight from the mesh (front view, XY plane), then a dark outline."""
    arr = np.array(tex.convert("RGBA")).astype(float)
    pts = np.concatenate([np.array(p) for _, p, _ in obj.faces])
    lo, hi = pts[:, :2].min(0), pts[:, :2].max(0)
    span = max(hi - lo) + 2 * margin
    k = size / span
    off = (lo + hi) / 2
    S = 4                                                   # supersampling, then pick the dominant colour per pixel
    W = size * S
    rgb = np.zeros((W, W, 3))
    zb = np.full((W, W), -1e9)
    light = np.array([-0.55, 0.62, 0.55])
    light /= np.linalg.norm(light)
    for mat, p, uvs in obj.faces:
        p = [np.array(q) for q in p]
        n = np.cross(p[1] - p[0], p[2] - p[0])
        if np.linalg.norm(n) < 1e-9:
            n = np.cross(p[2] - p[0], p[3] - p[0])
        if np.linalg.norm(n) < 1e-9:
            continue
        n /= np.linalg.norm(n)
        if n[2] < 0:
            continue
        lit = (0.48 + 0.42 * max(0.0, float(n @ light))) * {'flat': 0.8, 'spine': 0.62, 'bevel': 1.0, 'edge': 1.08}.get(mat, 1.0)
        scr = [((q[0] - off[0]) * k * S + W / 2, W / 2 - (q[1] - off[1]) * k * S, q[2]) for q in p]
        uv = [(u * 64, (1 - v) * 64) for u, v in uvs]
        for tri in ((0, 1, 2), (0, 2, 3)):
            (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = [scr[i] for i in tri]
            den = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
            if abs(den) < 1e-9:
                continue
            mnx, mxx = int(max(0, min(x0, x1, x2))), int(min(W - 1, max(x0, x1, x2) + 1))
            mny, mxy = int(max(0, min(y0, y1, y2))), int(min(W - 1, max(y0, y1, y2) + 1))
            if mnx > mxx or mny > mxy:
                continue
            xs, ys = np.meshgrid(np.arange(mnx, mxx + 1) + 0.5, np.arange(mny, mxy + 1) + 0.5)
            a = ((y1 - y2) * (xs - x2) + (x2 - x1) * (ys - y2)) / den
            b = ((y2 - y0) * (xs - x2) + (x0 - x2) * (ys - y2)) / den
            c = 1 - a - b
            ins = (a >= 0) & (b >= 0) & (c >= 0)
            z = a * z0 + b * z1 + c * z2
            u = a * uv[tri[0]][0] + b * uv[tri[1]][0] + c * uv[tri[2]][0]
            v = a * uv[tri[0]][1] + b * uv[tri[1]][1] + c * uv[tri[2]][1]
            tx = arr[np.clip(v.astype(int), 0, 63), np.clip(u.astype(int), 0, 63)][:, :, :3] * lit
            sub_z = zb[mny:mxy + 1, mnx:mxx + 1]
            ok = ins & (z > sub_z)
            rgb[mny:mxy + 1, mnx:mxx + 1][ok] = tx[ok]
            sub_z[ok] = z[ok]
    cov = (zb > -1e8).reshape(size, S, size, S).mean(axis=(1, 3))
    col = rgb.reshape(size, S, size, S, 3)
    zz = (zb > -1e8).reshape(size, S, size, S)
    out = np.zeros((size, size, 4), np.uint8)
    for y in range(size):
        for x in range(size):
            if cov[y, x] >= 0.34:
                m = zz[y, :, x, :]
                c = col[y, :, x, :][m].mean(0)
                out[y, x] = [int(min(255, c[0])), int(min(255, c[1])), int(min(255, c[2])), 255]
    img = Image.fromarray(out, "RGBA")
    from art import outline
    return outline(img, (26, 20, 26, 255))


def main():
    os.makedirs(os.path.join(ASSETS, "models", "item"), exist_ok=True)
    prev_icons, prev_hand = [], []
    for name, spec in SPECS.items():
        obj = build(spec)
        tex = atlas(spec["blade"], spec["guard"], spec["grip"], spec["gem"], spec["wrap"], spec["etch"])
        tex.save(os.path.join(ASSETS, "textures", "item", name + "_3d.png"))
        obj.write(os.path.join(ASSETS, "models", "item", name + ".obj"), name + ".mtl", MATS)
        model3d = {
            "loader": "forge:obj",
            "model": "thieves_tides:models/item/%s.obj" % name,
            "flip_v": True,
            "automatic_culling": False,
            "shade_quads": True,
            "textures": dict({m: "thieves_tides:item/%s_3d" % name for m in MATS}, particle="thieves_tides:item/%s_3d" % name),
            "display": HANDHELD,
        }
        with open(os.path.join(ASSETS, "models", "item", name + "_3d.json"), "w") as f:
            json.dump(model3d, f, indent=1)
        ic = icon(obj, tex)
        ic.save(os.path.join(ASSETS, "textures", "item", name + ".png"))
        flat = {"parent": "minecraft:item/generated", "textures": {"layer0": "thieves_tides:item/" + name}}
        with open(os.path.join(ASSETS, "models", "item", name + ".json"), "w") as f:
            json.dump({"loader": "forge:separate_transforms", "gui_light": "front",
                       "base": {"parent": "thieves_tides:item/" + name + "_3d"},
                       "perspectives": {"gui": flat, "ground": flat, "fixed": flat}}, f, indent=1)
        # Epic Fight swing trail (Tool_R space, blocks), scaled to the blade
        tl = (spec["length"] + spec["grip_len"] * 0.5) * 0.85 / 16 * 0.97
        os.makedirs(os.path.join(ASSETS, "item_skins"), exist_ok=True)
        with open(os.path.join(ASSETS, "item_skins", name + ".json"), "w") as f:
            json.dump({"trail": {"color": [216, 220, 232], "begin_pos": [0.0, 0.1, -0.15], "end_pos": [0.0, -0.05, -round(tl, 3)],
                                 "lifetime": 4, "interpolations": 5, "texture_path": "epicfight:textures/particle/swing_trail.png",
                                 "particle_type": "epicfight:swing_trail"}}, f, indent=1)
        if PREV:
            mesh = mesh_for_preview(obj, tex)
            prev_icons.append(ic)
            prev_hand.append(pk.third_person(mesh, HANDHELD, "item", size=(260, 300)))
            pk.first_person(mesh, HANDHELD).save(os.path.join(PREV, "fp_" + name + ".png"))
            v = pk.View(420, 300, fov=40, bg=(58, 62, 72))
            v.draw(mesh, pk.look_at((8 + 9, 8 + 4, 8 + 26), (8.5, 8.5, 8)) @ pk.scale(1.0))
            v.image().save(os.path.join(PREV, "obj_" + name + ".png"))
    if PREV:
        from art import sheet
        sheet(prev_icons, os.path.join(PREV, "saber_icons.png"), k=8, cols=4)
        out = Image.new("RGB", (prev_hand[0].width, prev_hand[0].height * len(prev_hand)))
        for i, im in enumerate(prev_hand):
            out.paste(im, (0, i * im.height))
        out.save(os.path.join(PREV, "saber_hands.png"))
    print("sabers ok")


if __name__ == "__main__":
    main()
