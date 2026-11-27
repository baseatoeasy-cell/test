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
        tones = np.array([(25, 27, 32), (29, 32, 38), (33, 36, 43), (38, 41, 49)], float)
        k = np.clip((grain * 0.3 + vnoise(pos, 0.09, 11) * 0.7) * 4.0, 0, 3.999).astype(int)
        base = tones[k]
        if name == "vest":
            base = mixc((30, 33, 41), (44, 48, 58), grain * 0.6 + blot * 0.4)
            return base, glow
        # the sea has got into the skirts: teal patches, more of them towards the hems
        low = np.clip((2.25 - z) / 1.25, 0, 1) ** 1.3
        patch = vnoise(pos, 0.07, 2) * 0.65 + vnoise(pos, 0.22, 8) * 0.35
        teal = patch < low * 0.5
        base[teal] = mixc((30, 54, 58), (44, 84, 82), grain[teal] * 0.6 + blot[teal] * 0.4)
        glow[teal] = base[teal] * 0.55                 # the sea in his coat shines faintly in the dark
        # and a few spots higher up
        spot = (vnoise(pos, 0.06, 9) > 0.97) & (grain > 0.5)
        base[spot] = mixc(base[spot], (40, 74, 76), 0.6)
        return base, glow
    if name == "lining" or name == "collar_glow":
        base = mixc(np.array(LINING) * 0.7, np.array(LINING) * 1.1, blot * 0.5 + grain * 0.5)
        glow = base * 0.45
        if name == "collar_glow":
            base = mixc((50, 170, 156), (96, 220, 204), grain)
            glow = base * 0.45
        return base, glow
    if name in ("bronze", "epaulet"):
        lo, hi = ((96, 72, 42), (134, 102, 58)) if name == "epaulet" else ((112, 86, 48), (152, 118, 66))
        base = mixc(lo, hi, 0.4 + 0.6 * grain)
        base = mixc(base, (170, 136, 82), (grain > 0.9) * 0.5)
        v = (vnoise(pos, 0.07, 3) > 0.8) & (grain > 0.4)
        base[v] = mixc(base[v], VERDI, 0.55)
        return base, glow
    if name == "belt":
        return mixc((46, 34, 27), (72, 54, 40), grain * 0.7 + blot * 0.3), glow
    if name in ("boot", "glove"):
        base = mixc((24, 23, 26), (36, 34, 38), grain * 0.6 + blot * 0.4)
        base[grain > 0.95] = (48, 46, 50)
        return base, glow
    if name == "sole":
        return mixc((16, 14, 14), (28, 24, 22), grain), glow
    if name == "trousers":
        return mixc((28, 28, 33), (38, 38, 45), grain * 0.5 + blot * 0.5), glow
    if name == "steel":
        return mixc((100, 106, 112), (170, 176, 180), grain * 0.7 + blot * 0.3), glow
    if name == "felt":
        tones = np.array([(14, 14, 18), (20, 20, 25), (27, 27, 33)], float)
        base = tones[np.clip((grain * 0.6 + blot * 0.4) * 3.0, 0, 2.999).astype(int)]
        tealish = (vnoise(pos, 0.12, 4) > 0.9) & (grain > 0.5)
        base[tealish] = (32, 60, 62)
        return base, glow
    if name == "brow":
        return mixc((34, 32, 34), (48, 46, 48), grain * 0.4 + blot * 0.6), glow
    if name == "hair":
        streak = h3(np.floor(pos[:, 0] * 40).astype(np.int64), np.floor(pos[:, 1] * 40).astype(np.int64), np.zeros(n, np.int64), 6)
        base = mixc((28, 28, 32), (40, 40, 46), grain * 0.1 + vnoise(pos, 0.12, 14) * 0.9)
        grey = (streak > 0.9) & (vnoise(pos, 0.1, 15) > 0.5)
        base[grey] = mixc((66, 66, 72), (92, 92, 98), grain[grey])
        return base, glow
    if name == "beard":
        # dark, going grey: grey streaks running down the locks
        streak = h3(np.floor(pos[:, 0] * 34).astype(np.int64), np.floor(pos[:, 1] * 34).astype(np.int64), np.floor(pos[:, 2] * 5).astype(np.int64), 7)
        region = vnoise(pos, 0.12, 12)
        base = mixc((36, 36, 40), (50, 50, 55), region * 0.9 + grain * 0.1)
        grey = (vnoise(pos, 0.09, 13) > 0.7)
        base[grey] = mixc((68, 68, 72), (84, 84, 88), region[grey] * 0.9 + grain[grey] * 0.1)
        return base, glow
    if name == "skin":
        base = mixc((142, 106, 86), (172, 132, 108), grain * 0.5 + blot * 0.5)
        zz = pos[:, 2]
        # the shadow of the tricorne over the upper face, deepest round the eyes
        shade = np.clip((zz - 4.84) / 0.16, 0, 1)
        base = base * (1.0 - 0.32 * shade)[:, None]
        front = nrm[:, 1] < -0.3
        furrow = front & (zz > 5.06) & (zz < 5.16) & ((np.floor(zz * 60).astype(int) % 3) == 0)
        base[furrow] = base[furrow] * 0.8
        return base, glow
    if name == "eye":
        base = np.tile(np.array((70, 190, 176), float), (n, 1))
        dark = grain < 0.3
        base[dark] = (36, 120, 112)
        return base, base * 0.7
    if name == "grip":
        u = attr[:, 0]
        base = mixc((22, 20, 22), (44, 40, 44), grain)
        return base, glow
    if name == "blade":
        along, across = attr[:, 0], attr[:, 1]
        base = mixc((20, 23, 28), (36, 40, 46), grain * 0.7 + blot * 0.3)
        sea = np.clip((across - 0.35) / 0.55, 0, 1) * (0.55 + 0.45 * grain)
        base = mixc(base, (40, 130, 124), sea)
        glow = np.asarray(base, float) * (sea * 0.45)[:, None]
        base[across > 0.97] = mixc((140, 150, 156), (190, 198, 204), grain[across > 0.97])
        # the crack: a jagged glowing line on the flat, from near the guard towards the middle
        path = 0.5 + 0.1 * np.sin(along * 23.0) + 0.06 * np.sin(along * 61.0 + 1.0)
        on = (along > 0.03) & (along < 0.6) & (np.abs(across - path) < 0.055 * (1.0 - along * 0.8))
        twig = (along > 0.12) & (along < 0.3) & (np.abs(across - (path - (along - 0.12) * 1.8)) < 0.035)
        crack = on | twig
        base[crack] = mixc((70, 220, 200), (120, 255, 235), grain[crack])
        glow[crack] = base[crack]
        return base, glow
    if name == "keg":
        # dark oak staves: a darker line between each stave, the grain along them
        ang = np.arctan2(pos[:, 1], pos[:, 0])
        stave = (np.floor((ang + np.pi) / (2 * np.pi) * 24).astype(int) % 2)
        base = mixc((58, 38, 22), (82, 56, 32), grain * 0.6 + blot * 0.4)
        base[stave == 1] = base[stave == 1] * 0.86
        return base, glow
    if name == "hoop":
        return mixc((40, 40, 44), (70, 70, 76), grain), glow
    if name == "bone_white":
        base = mixc((206, 200, 184), (232, 228, 214), grain)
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
    # a little lighter than the sheet: the game shades the sides of a model darker than a render does
    rgba = np.dstack([np.clip(img * 1.12, 0, 255), alpha]).astype(np.uint8)
    Image.fromarray(rgba, "RGBA").save(os.path.join(d, "sea_lord_tex.png"))
    Image.fromarray(np.clip(gimg, 0, 255).astype(np.uint8), "RGB").save(os.path.join(d, "sea_lord_glow_tex.png"))
    bpy.ops.wm.save_as_mainfile(filepath=out)
    print("painted", N)


if __name__ == "__main__":
    main()
