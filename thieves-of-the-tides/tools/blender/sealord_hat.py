"""The Lord of the Seas' tricorne as a hat a player can wear (dropped when he dies): its triangles taken from the painted
model (felt, and the bronze of its trim and compass rose), scaled and set on a player's head, written for
LordHatModel; and an inventory icon rendered from the same triangles.

    python3 tools/blender/sealord_hat.py tools/blender/sea_lord.blend

Writes assets/thieves_tides/models/entity/lord_hat.bin (gzip: int count, then per triangle 3 x (x, y, z, u, v), in
pixels of the player's head: its pivot at the neck, y down, -z the face) and textures/item/lord_hat.png.
The hat keeps the Lord's own texture (textures/entity/sea_lord.png).
"""

import gzip
import io
import math
import os
import struct
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy  # noqa: E402
from mathutils import Vector  # noqa: E402
from sealord_model import MATS, ASSETS  # noqa: E402

SCALE = 1.15          # the crown wide enough for the corners of a player's head (5.7 px from its middle)
BASE_Y = -6.0         # where the foot of its wall sits on the player's head (pixels above the neck: eyes at about -4)


def main():
    bpy.ops.wm.open_mainfile(filepath=sys.argv[1])
    body = bpy.data.objects["SeaLord"]
    me = body.data
    me.calc_loop_triangles()
    groups = {g.index: g.name for g in body.vertex_groups}
    uv = me.uv_layers["UVMap"].data

    def head_only(vi):
        ws = [(g.weight, groups[g.group]) for g in me.vertices[vi].groups if g.weight > 0.5]
        return any(n == "head" for _, n in ws)
    tris = []
    for t in me.loop_triangles:
        mat = MATS[me.polygons[t.polygon_index].material_index]
        if mat not in ("felt", "bronze"):
            continue
        ps = [body.matrix_world @ me.vertices[i].co for i in t.vertices]
        if not all(head_only(i) for i in t.vertices) or min(p.z for p in ps) < 4.86:
            continue
        tris.append((ps, [tuple(uv[l].uv) for l in t.loops]))
    zmin = min(p.z for ps, _ in tris for p in ps if True)
    cy = sum(p.y for ps, _ in tris for p in ps) / (3 * len(tris))

    def px(p):
        # Blender (x left, -y front, z up) -> the player's head (x, y down, -z front), in pixels
        return (p.x * 16.0 * SCALE, BASE_Y - (p.z - zmin) * 16.0 * SCALE, (p.y - cy) * 16.0 * SCALE)
    out = io.BytesIO()
    out.write(struct.pack(">i", len(tris)))
    lo, hi = [1e9] * 3, [-1e9] * 3
    for ps, uvs in tris:
        for p, (u, v) in zip(ps, uvs):
            q = px(p)
            for k in range(3):
                lo[k], hi[k] = min(lo[k], q[k]), max(hi[k], q[k])
            out.write(struct.pack(">fffff", q[0], q[1], q[2], u, 1.0 - v))
    d = os.path.join(ASSETS, "models", "entity")
    with open(os.path.join(d, "lord_hat.bin"), "wb") as f:
        f.write(gzip.compress(out.getvalue(), 9))
    print("hat: %d triangles, x %.1f..%.1f  y %.1f..%.1f  z %.1f..%.1f px" % (len(tris), lo[0], hi[0], lo[1], hi[1], lo[2], hi[2]))
    icon(tris, zmin, cy)


def icon(tris, zmin, cy):
    """The inventory icon (32 x 32): the hat painted with its own texture, three-quarters from the front, lit from
    above, drawn with a small z-buffer rasteriser (no Blender scene needed)."""
    import numpy as np
    from PIL import Image
    tex = np.asarray(Image.open(os.path.join(ASSETS, "textures", "entity", "sea_lord.png")).convert("RGB"), dtype=float)
    th, tw = tex.shape[:2]
    n = 128
    yaw, pitch = math.radians(35.0), math.radians(22.0)
    cy_, sy_ = math.cos(yaw), math.sin(yaw)
    cp, sp = math.cos(pitch), math.sin(pitch)
    centre = Vector((0.0, cy, zmin + 0.2))

    def view(p):
        q = p - centre
        x = q.x * cy_ + q.y * sy_                      # turned about z
        y = -q.x * sy_ + q.y * cy_
        z = q.z
        y2 = y * cp - z * sp                          # tilted: seen a little from above
        z2 = y * sp + z * cp
        return x, z2, y2                              # screen x, screen up, depth (larger = farther)
    pts = [[view(p) for p in ps] for ps, _ in tris]
    xs = [v[0] for t in pts for v in t]
    ys = [v[1] for t in pts for v in t]
    size = max(max(xs) - min(xs), max(ys) - min(ys)) * 1.06
    mx, my = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
    img = np.zeros((n, n, 4))
    zbuf = np.full((n, n), 1e9)
    light = Vector((0.3, -0.5, 0.8)).normalized()
    for (ps, uvs), t in zip(tris, pts):
        sx = [((v[0] - mx) / size + 0.5) * n for v in t]
        sy = [(0.5 - (v[1] - my) / size) * n for v in t]
        nrm = (ps[1] - ps[0]).cross(ps[2] - ps[0])
        shade = 0.55 + 0.45 * abs(nrm.normalized().dot(light)) if nrm.length > 1e-9 else 0.8
        x0, x1 = max(0, int(min(sx))), min(n - 1, int(max(sx)) + 1)
        y0, y1 = max(0, int(min(sy))), min(n - 1, int(max(sy)) + 1)
        den = (sy[1] - sy[2]) * (sx[0] - sx[2]) + (sx[2] - sx[1]) * (sy[0] - sy[2])
        if abs(den) < 1e-9:
            continue
        for py in range(y0, y1 + 1):
            for px_ in range(x0, x1 + 1):
                fx, fy = px_ + 0.5, py + 0.5
                a = ((sy[1] - sy[2]) * (fx - sx[2]) + (sx[2] - sx[1]) * (fy - sy[2])) / den
                b = ((sy[2] - sy[0]) * (fx - sx[2]) + (sx[0] - sx[2]) * (fy - sy[2])) / den
                c = 1 - a - b
                if a < -1e-4 or b < -1e-4 or c < -1e-4:
                    continue
                z = a * t[0][2] + b * t[1][2] + c * t[2][2]
                if z >= zbuf[py, px_]:
                    continue
                zbuf[py, px_] = z
                u = a * uvs[0][0] + b * uvs[1][0] + c * uvs[2][0]
                v = a * uvs[0][1] + b * uvs[1][1] + c * uvs[2][1]
                col = tex[min(th - 1, max(0, int((1.0 - v) * th))), min(tw - 1, max(0, int(u * tw)))]
                img[py, px_, :3] = col * shade
                img[py, px_, 3] = 255
    im = Image.fromarray(img.clip(0, 255).astype("uint8"), "RGBA").resize((32, 32), Image.LANCZOS)
    im.save(os.path.join(ASSETS, "textures", "item", "lord_hat.png"))
    Image.fromarray(img.clip(0, 255).astype("uint8"), "RGBA").save("/tmp/lord_hat_icon.png")


if __name__ == "__main__":
    main()
