"""Paints the Lord of the Seas' texture atlas from his UVs (tools/blender/sealord_model.py must have built the mesh).

    python3 tools/blender/sealord_paint.py RAW.blend OUT.blend

Every triangle of the UV atlas is filled texel by texel: the material of the face, the 3D point it shows (for noise
that does not break at the seams, and for details placed on the body: the eye sockets, the furrows of the forehead,
the sea stains growing towards the hems), and for the blade its own coordinates (along, spine to edge).
The atlas is sized for about 20 texels a block: the large "pixels" of the illustration.
Writes OUT.blend, sea_lord_tex.png and sea_lord_glow_tex.png next to it.
"""
import math
import os
import sys

import bpy  # noqa: E402
import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from sealord_model import MATS  # noqa: E402

DENSITY = 20.0


def h3(x, y, z, s=0):
    """Hash noise in [0, 1) on integer lattice points (numpy arrays)."""
    v = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (s * 2654435761)
    v = (v ^ (v >> 13)) * 1274126177
    v = v ^ (v >> 16)
    return (v & 0xFFFF) / 65536.0


def vnoise(p, scale, s=0):
    """Blocky value noise of the 3D points p (N, 3) at a cell size."""
    q = np.floor(p / scale).astype(np.int64)
    return h3(q[:, 0], q[:, 1], q[:, 2], s)


def mixc(a, b, t):
    t = np.clip(np.asarray(t, float), 0, 1)
    if t.ndim == 1:
        t = t[:, None]
    return np.asarray(a, float) * (1 - t) + np.asarray(b, float) * t


COAT = (30, 34, 46)
TEAL = (46, 92, 90)
LINING = (36, 116, 110)
BRONZE = (156, 120, 64)
BRONZE_DK = (92, 68, 38)
VERDI = (72, 132, 112)


def paint_mat(name, pos, nrm, attr, texel):
    """Colours (N, 3) and glow (N, 3) for texels of one material."""
    n = len(pos)
    tx, ty = texel[:, 0], texel[:, 1]
    grain = h3(tx, ty, np.zeros_like(tx), 5)               # one value per texel: the pixel look
    blot = vnoise(pos, 0.18, 1)
    glow = np.zeros((n, 3))
    z = pos[:, 2]
    if name == "coat" or name == "vest":
        # heavy black-blue wool in four tones (the big pixels of the sheet)
        tones = np.array([(19, 21, 28), (25, 28, 37), (31, 35, 46), (38, 43, 56)], float)
        k = np.clip((grain * 0.55 + blot * 0.45) * 4.0, 0, 3.999).astype(int)
        base = tones[k]
        if name == "vest":
            base = mixc((34, 34, 40), (50, 50, 58), grain)
        # sea stains: muted teal in clusters, mostly low on the skirts and the sleeves' ends
        lowness = np.clip((2.5 - z) / 1.6, 0, 1)
        stain = vnoise(pos, 0.085, 2) * 0.7 + vnoise(pos, 0.3, 8) * 0.3
        teal = (stain > 0.86 - 0.18 * lowness) & (grain > 0.45)
        base[teal] = mixc((30, 54, 58), (46, 86, 84), grain[teal])
        return base, glow
    if name == "lining" or name == "collar_glow":
        base = mixc(np.array(LINING) * 0.75, np.array(LINING) * 1.15, blot * 0.5 + grain * 0.5)
        if name == "collar_glow":
            base = mixc((60, 190, 172), (110, 240, 220), grain)
            glow = base * 0.55
        return base, glow
    if name == "bronze":
        base = mixc(BRONZE_DK, BRONZE, 0.55 + 0.45 * grain)
        base = mixc(base, (196, 160, 98), (grain > 0.85) * 0.6)
        v = (vnoise(pos, 0.07, 3) > 0.8) & (grain > 0.4)
        base[v] = mixc(base[v], VERDI, 0.65)
        return base, glow
    if name == "belt":
        return mixc((48, 36, 28), (74, 56, 42), grain * 0.7 + blot * 0.3), glow
    if name in ("boot", "glove"):
        base = mixc((22, 21, 24), (40, 38, 42), grain * 0.7 + blot * 0.3)
        base[grain > 0.94] = (58, 56, 60)
        return base, glow
    if name == "sole":
        return mixc((16, 14, 14), (28, 24, 22), grain), glow
    if name == "trousers":
        base = mixc((32, 32, 38), (48, 48, 56), grain * 0.6 + blot * 0.4)
        return base, glow
    if name == "steel":
        return mixc((104, 110, 116), (176, 182, 186), grain * 0.7 + blot * 0.3), glow
    if name == "felt":
        tones = np.array([(14, 14, 18), (20, 20, 25), (27, 27, 33)], float)
        base = tones[np.clip((grain * 0.6 + blot * 0.4) * 3.0, 0, 2.999).astype(int)]
        tealish = (vnoise(pos, 0.12, 4) > 0.88) & (grain > 0.5)
        base[tealish] = (34, 66, 66)
        return base, glow
    if name == "hair":
        streak = h3(np.floor(pos[:, 0] * 40).astype(np.int64), np.floor(pos[:, 1] * 40).astype(np.int64), np.zeros(n, np.int64), 6)
        base = mixc((22, 22, 26), (46, 46, 52), grain * 0.6 + blot * 0.4)
        grey = streak > 0.82
        base[grey] = mixc((70, 70, 76), (100, 100, 106), grain[grey])
        return base, glow
    if name == "beard":
        streak = h3(np.floor(pos[:, 0] * 30).astype(np.int64), np.floor(pos[:, 2] * 6).astype(np.int64), np.zeros(n, np.int64), 7)
        base = mixc((36, 36, 40), (92, 92, 98), streak * 0.65 + grain * 0.35)
        base[grain > 0.9] = (128, 128, 134)
        return base, glow
    if name == "skin":
        base = mixc((150, 112, 90), (184, 142, 116), grain * 0.5 + blot * 0.5)
        front = nrm[:, 1] < -0.3
        x, zz = pos[:, 0], pos[:, 2]
        # deep sockets under the brows, furrows on the forehead, a hard shadow under the nose
        socket = front & (np.abs(np.abs(x) - 0.095) < 0.07) & (zz > 4.9) & (zz < 4.98)
        base[socket] = base[socket] * 0.62
        furrow = front & (zz > 5.02) & (zz < 5.14) & ((np.floor(zz * 60).astype(int) % 3) == 0)
        base[furrow] = base[furrow] * 0.8
        return base, glow
    if name == "eye":
        base = np.tile(np.array((120, 255, 236), float), (n, 1))
        dark = grain < 0.25
        base[dark] = (40, 150, 140)
        return base, base * 1.0
    if name == "grip":
        u = attr[:, 0]
        base = mixc((22, 20, 22), (44, 40, 44), grain)
        return base, glow
    if name == "blade":
        along, across = attr[:, 0], attr[:, 1]
        base = mixc((20, 23, 28), (36, 40, 46), grain * 0.7 + blot * 0.3)
        sea = np.clip((across - 0.35) / 0.55, 0, 1) * (0.55 + 0.45 * grain)
        base = mixc(base, (40, 130, 124), sea)
        base[across > 0.97] = mixc((140, 150, 156), (190, 198, 204), grain[across > 0.97])
        # the crack: a jagged glowing line on the flat, from near the guard towards the middle
        path = 0.5 + 0.1 * np.sin(along * 23.0) + 0.06 * np.sin(along * 61.0 + 1.0)
        on = (along > 0.03) & (along < 0.6) & (np.abs(across - path) < 0.055 * (1.0 - along * 0.8))
        twig = (along > 0.12) & (along < 0.3) & (np.abs(across - (path - (along - 0.12) * 1.8)) < 0.035)
        crack = on | twig
        base[crack] = mixc((70, 220, 200), (120, 255, 235), grain[crack])
        glow[crack] = base[crack]
        return base, glow
    return np.tile(np.array((255, 0, 255), float), (n, 1)), glow


def main():
    raw, out = sys.argv[1], sys.argv[2]
    bpy.ops.wm.open_mainfile(filepath=raw)
    body = bpy.data.objects["SeaLord"]
    me = body.data
    me.calc_loop_triangles()
    uv = me.uv_layers["UVMap"].data
    attr = me.uv_layers["attr"].data if "attr" in me.uv_layers else None
    tris = me.loop_triangles
    # atlas size for the density wanted
    area3d = sum(t.area for t in tris)
    uvarea = 0.0
    for t in tris:
        a, b, c = (np.array(uv[l].uv) for l in t.loops)
        uvarea += abs((b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1])) / 2
    N = int(math.ceil(math.sqrt(DENSITY ** 2 * area3d / uvarea) / 32.0)) * 32
    print("area %.1f blocks2, uv %.2f, atlas %d" % (area3d, uvarea, N))
    img = np.zeros((N, N, 3), float)
    alpha = np.zeros((N, N), float)
    gimg = np.zeros((N, N, 3), float)
    for t in tris:
        L = list(t.loops)
        P = np.array([me.vertices[v].co for v in t.vertices])
        U = np.array([uv[l].uv for l in L]) * N
        A = np.array([attr[l].uv for l in L]) if attr else np.zeros((3, 2))
        nrm = np.array(t.normal)
        mat = MATS[me.polygons[t.polygon_index].material_index] if me.polygons[t.polygon_index].material_index < len(MATS) else "coat"
        x0, y0 = np.floor(U.min(0)).astype(int) - 1
        x1, y1 = np.ceil(U.max(0)).astype(int) + 1
        x0, y0 = max(x0, 0), max(y0, 0)
        x1, y1 = min(x1, N - 1), min(y1, N - 1)
        xs, ys = np.meshgrid(np.arange(x0, x1 + 1), np.arange(y0, y1 + 1))
        px, py = xs.ravel() + 0.5, ys.ravel() + 0.5
        (ax, ay), (bx, by), (cx, cy) = U
        den = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy)
        if abs(den) < 1e-12:
            continue
        w0 = ((by - cy) * (px - cx) + (cx - bx) * (py - cy)) / den
        w1 = ((cy - ay) * (px - cx) + (ax - cx) * (py - cy)) / den
        w2 = 1 - w0 - w1
        # a texel belongs to the triangle if its centre is in it, or (to close the seams) if it is within half a texel
        eps = 0.75 / max(1.0, math.sqrt(abs(den)))
        inside = (w0 >= -eps) & (w1 >= -eps) & (w2 >= -eps)
        if not inside.any():
            continue
        w = np.stack([w0, w1, w2], 1)[inside]
        w = np.clip(w, 0, None)
        w /= w.sum(1, keepdims=True)
        pos = w @ P
        att = w @ A
        tex = np.stack([xs.ravel()[inside], ys.ravel()[inside]], 1).astype(np.int64)
        col, gl = paint_mat(mat, pos, np.tile(nrm, (len(pos), 1)), att, tex)
        # flat shading baked lightly from the face's slope (the game lights the normals itself)
        img[N - 1 - tex[:, 1], tex[:, 0]] = col
        alpha[N - 1 - tex[:, 1], tex[:, 0]] = 255
        gimg[N - 1 - tex[:, 1], tex[:, 0]] = gl
    # bleed the colours one texel outwards so that no seam shows the background
    for _ in range(2):
        empty = alpha == 0
        for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            sh = np.roll(np.roll(img, dy, 0), dx, 1)
            sa = np.roll(np.roll(alpha, dy, 0), dx, 1)
            fill = empty & (sa > 0)
            img[fill] = sh[fill]
            alpha[fill] = 255
            empty = alpha == 0
    from PIL import Image
    d = os.path.dirname(out)
    rgba = np.dstack([np.clip(img, 0, 255), alpha]).astype(np.uint8)
    Image.fromarray(rgba, "RGBA").save(os.path.join(d, "sea_lord_tex.png"))
    Image.fromarray(np.clip(gimg, 0, 255).astype(np.uint8), "RGB").save(os.path.join(d, "sea_lord_glow_tex.png"))
    bpy.ops.wm.save_as_mainfile(filepath=out)
    print("painted", N)


if __name__ == "__main__":
    main()
