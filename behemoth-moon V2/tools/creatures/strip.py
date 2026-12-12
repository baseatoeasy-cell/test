"""
v2.26.0 - a film strip of clips for review: each frame a 3/4 view over a side view, fixed scale (the moves show).

    python3 tools/creatures/strip.py <file.glb> <out.jpg> clip:t [clip:t ...] [--yaw deg] [--size px] [--span m]
"""
import sys

import numpy as np
from PIL import Image, ImageDraw

import glb_preview as gp


def view(tris, R, size, span, center, label=None):
    img = Image.new("RGB", (size, size), (40, 46, 52))
    dr = ImageDraw.Draw(img)
    # the ground line (y = 0)
    g = R @ np.array([[-3, 0, 0], [3, 0, 0], [0, 0, -3], [0, 0, 3]], float).T
    gy = -(0 - center[1]) / span * size + size * 0.5
    dr.line([(0, gy), (size, gy)], fill=(70, 80, 60), width=1)
    rows = []
    for tri, col in tris:
        p = (R @ tri.T).T
        rows.append((p[:, 2].mean(), p, col))
    rows.sort(key=lambda r: r[0])
    for _, p, col in rows:
        n = np.cross(p[1] - p[0], p[2] - p[0])
        ln = np.linalg.norm(n)
        shade = 0.5 + 0.5 * abs(n[2]) / ln if ln > 0 else 0.6
        poly = [((q[0] - center[0]) / span * size + size / 2, -(q[1] - center[1]) / span * size + size / 2) for q in p]
        dr.polygon(poly, fill=tuple(int(c * shade) for c in col))
    if label:
        dr.text((4, 4), label, fill=(255, 220, 90))
    return img


def main():
    args = sys.argv[1:]
    path, out = args[0], args[1]
    yaw, size, span = 35.0, 260, None
    frames = []
    k = 2
    while k < len(args):
        if args[k] == "--yaw":
            yaw = float(args[k + 1]); k += 2; continue
        if args[k] == "--size":
            size = int(args[k + 1]); k += 2; continue
        if args[k] == "--span":
            span = float(args[k + 1]); k += 2; continue
        c, t = args[k].rsplit(":", 1)
        frames.append((c, float(t)))
        k += 1
    j, bn = gp.load(path)
    th = np.radians(yaw)
    Ry = np.array([[np.cos(th), 0, np.sin(th)], [0, 1, 0], [-np.sin(th), 0, np.cos(th)]])
    tp = np.radians(-12)
    Rx = np.array([[1, 0, 0], [0, np.cos(tp), -np.sin(tp)], [0, np.sin(tp), np.cos(tp)]])
    R34 = Rx @ Ry
    # side: looking at the creature's right flank, ahead to the right of the picture
    Rs = np.array([[0, 0, 1], [0, 1, 0], [-1, 0, 0]], float)
    tri_sets = [gp.mesh_triangles(j, bn, gp.pose(j, bn, c, t)) for c, t in frames]
    pts = np.concatenate([np.concatenate([t[0] for t in ts]) for ts in tri_sets])
    if span is None:
        span = float(max(pts[:, 1].max() - min(0.0, pts[:, 1].min()), np.abs(pts[:, [0, 2]]).max() * 2)) * 1.15
    center = np.array([0.0, (pts[:, 1].max() + min(0.0, pts[:, 1].min())) / 2])
    o = Image.new("RGB", (size * len(frames), size * 2))
    for i, ((c, t), ts) in enumerate(zip(frames, tri_sets)):
        o.paste(view(ts, R34, size, span, center, f"{c} {t:.2f}"), (i * size, 0))
        o.paste(view(ts, Rs, size, span, center), (i * size, size))
    o.save(out, quality=80)


if __name__ == "__main__":
    main()
