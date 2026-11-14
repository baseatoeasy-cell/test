"""
3/4 views of a ship design (painter's algorithm on block faces, partial blocks drawn with their real size) so the look of
a ship is judged on a picture before building. Usage: from make_ships import Ship; shipview.render(ship.b, path).
"""
import math

import numpy as np
from PIL import Image, ImageDraw

FACES = {  # normal: 4 corners of the unit cube face
    (1, 0, 0): [(1, 0, 0), (1, 1, 0), (1, 1, 1), (1, 0, 1)],
    (-1, 0, 0): [(0, 0, 1), (0, 1, 1), (0, 1, 0), (0, 0, 0)],
    (0, 1, 0): [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
    (0, -1, 0): [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)],
    (0, 0, 1): [(1, 0, 1), (1, 1, 1), (0, 1, 1), (0, 0, 1)],
    (0, 0, -1): [(0, 0, 0), (0, 1, 0), (1, 1, 0), (1, 0, 0)],
}


def shape(st):
    """(x0, y0, z0, x1, y1, z1) inside the cell, and whether the block hides its neighbours' faces."""
    if "fence_gate" in st:
        return (0, 0, 0.4, 1, 0.9, 0.6), False
    if "fence" in st or "chain" in st or "wall" in st and "wall_" not in st and "_wall" in st:
        return (0.38, 0, 0.38, 0.62, 1, 0.62), False
    if "slab" in st:
        top = "type=top" in st
        return ((0, 0.5, 0, 1, 1, 1) if top else (0, 0, 0, 1, 0.5, 1)), False
    if "carpet" in st or "pressure_plate" in st:
        return (0, 0, 0, 1, 0.07, 1), False
    if "pane" in st or "bars" in st:
        return (0.44, 0, 0.44, 0.56, 1, 0.56), False
    if "ladder" in st or "trapdoor" in st:
        if "trapdoor" in st and "open=false" in st:
            return ((0, 0.8, 0, 1, 1, 1) if "half=top" in st else (0, 0, 0, 1, 0.2, 1)), False
        for f, b in (("facing=north", (0, 0, 0.85, 1, 1, 1)), ("facing=south", (0, 0, 0, 1, 1, 0.15)),
                     ("facing=west", (0.85, 0, 0, 1, 1, 1)), ("facing=east", (0, 0, 0, 0.15, 1, 1))):
            if f in st:
                return b, False
        return (0, 0, 0, 1, 1, 0.15), False
    if "lantern" in st or "torch" in st or "candle" in st or "flower_pot" in st:
        return (0.3, 0, 0.3, 0.7, 0.55, 0.7), False
    if "door" in st:
        return (0, 0, 0, 1, 1, 0.18), False
    if "stairs" in st:
        return (0, 0, 0, 1, 0.75, 1), False
    if "banner" in st or "sign" in st:
        return (0.1, 0.1, 0.45, 0.9, 1, 0.55), False
    return (0, 0, 0, 1, 1, 1), True


def render(blocks, path, color_of, yaw=35.0, pitch=24.0, scale=12, bg=(150, 190, 230), water=None, cut=None):
    """blocks: {(x, y, z): state}. Orthographic view from yaw/pitch (degrees). water: sea level y (draws a plane)."""
    cells = {k: v for k, v in blocks.items() if cut is None or cut(k)}
    solid = {k for k, v in cells.items() if shape(v)[1]}
    a, b = math.radians(yaw), math.radians(pitch)
    # camera basis: right, up, forward (view direction)
    fwd = np.array([math.sin(a) * math.cos(b), -math.sin(b), math.cos(a) * math.cos(b)])
    right = np.cross(fwd, [0, 1, 0])
    right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    light = np.array([0.4, 0.85, 0.35])
    light /= np.linalg.norm(light)
    polys = []
    for (x, y, z), st in cells.items():
        (x0, y0, z0, x1, y1, z1), full = shape(st)
        col = np.array(color_of(st), float)
        if water is not None and y < water:
            col = col * 0.55 + np.array([40, 90, 150]) * 0.45       # under the waterline
        for n, corners in FACES.items():
            if n @ fwd >= 0:
                continue                       # back face
            if full and (x + n[0], y + n[1], z + n[2]) in solid:
                continue                       # hidden face
            pts = []
            for cx, cy, cz in corners:
                p = np.array([x + (x1 if cx else x0), y + (y1 if cy else y0), z + (z1 if cz else z0)])
                pts.append(p)
            c = np.mean(pts, axis=0)
            depth = c @ fwd
            shade = 0.55 + 0.45 * max(0.0, float(np.array(n) @ light))
            polys.append((depth, [(p @ right, p @ up) for p in pts], tuple(int(v) for v in np.clip(col * shade, 0, 255))))
    if not polys:
        return
    xs = [q[0] for p in polys for q in p[1]]
    ys = [q[1] for p in polys for q in p[1]]
    mx, Mx, my, My = min(xs), max(xs), min(ys), max(ys)
    W, H = int((Mx - mx + 4) * scale), int((My - my + 4) * scale)
    img = Image.new("RGB", (W, H), bg)
    d = ImageDraw.Draw(img)

    def sc(q):
        return ((q[0] - mx + 2) * scale, (My - q[1] + 2) * scale)

    polys.sort(key=lambda p: -p[0])
    for depth, pts, col in polys:
        if col is None:
            continue
        d.polygon([sc(q) for q in pts], fill=col, outline=tuple(max(0, v - 18) for v in col))
    img.save(path)
    return img
