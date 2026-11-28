"""Item sprites (32x), 3D in-hand models and block models (cannon, ship's wheel). Run: python tools/make_items.py"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gunpose  # noqa: E402
from art import ROOT, ASSETS, Scene, json_model_quads, mix, outline, ramp, rgba, save, shade, sheet, sprite, tex_array, upscale  # noqa: E402

PREV = os.environ.get("TIDES_PREVIEW", "")
rng = np.random.default_rng(11)

STEEL = (176, 184, 198)
DARK_STEEL = (92, 98, 112)
IRON = (62, 64, 72)
GOLD = (236, 190, 62)
BRASS = (200, 160, 70)
WOOD = (112, 72, 40)
WALNUT = (82, 50, 30)
LEATHER = (96, 58, 36)
RED = (150, 30, 34)
NAVY = (34, 52, 110)
PARCH = (222, 200, 150)
OUT = (26, 20, 26, 255)


def paint(img, fn):
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            c = fn(x + 0.5, y + 0.5)
            if c is not None:
                px[x, y] = rgba(c) if len(c) == 3 else c


def seg_dist(px, py, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy + 1e-9)))
    cx, cy = ax + dx * t, ay + dy * t
    return math.hypot(px - cx, py - cy), t, (px - cx) * (-dy) + (py - cy) * dx


# ------------------------------------------------------------------ sabers
def saber(blade, guard, grip, pommel, curve=3.0, length=1.0, width=1.0, guard_style="bow", gem=None, notch=False, etch=None):
    img = sprite(32)
    p0 = (3.5, 28.5)                      # pommel
    p1 = (10.0, 22.0)                     # guard
    tip = (10.0 + 19.0 * length, 22.0 - 19.5 * length)
    d = (tip[0] - p1[0], tip[1] - p1[1])
    dl = math.hypot(*d)
    n = (d[1] / dl * -1, d[0] / dl)       # points to the lower right (cutting edge side)
    n = (-d[1] / dl, d[0] / dl)
    if n[1] < 0:
        n = (-n[0], -n[1])
    ctrl = ((p1[0] + tip[0]) / 2 + n[0] * curve, (p1[1] + tip[1]) / 2 + n[1] * curve)
    pts = []
    for i in range(241):
        t = i / 240
        x = (1 - t) ** 2 * p1[0] + 2 * t * (1 - t) * ctrl[0] + t * t * tip[0]
        y = (1 - t) ** 2 * p1[1] + 2 * t * (1 - t) * ctrl[1] + t * t * tip[1]
        pts.append((x, y, t))
    r = ramp(blade, 6, 0.6)

    def half(t):
        if t < 0.8:
            return (1.45 + 0.9 * (t / 0.8)) * width
        return 2.35 * width * max(0.0, 1 - (t - 0.8) / 0.2) ** 0.75

    def blade_fn(x, y):
        best, bt, bs = 1e9, 0, 0
        for i in range(0, 240, 2):
            ax, ay, at = pts[i]
            bx, by, _ = pts[i + 2]
            dd, tt, side = seg_dist(x, y, ax, ay, bx, by)
            if dd < best:
                best, bt, bs = dd, at + tt * (2 / 240), side
        hw = half(bt)
        if best > hw or bt <= 0.001:
            return None
        s = (1 if bs > 0 else -1) * best / max(hw, 0.01)   # +1 = cutting edge (lower right), -1 = spine
        if bt > 0.8 and s < -0.2 - (1 - (bt - 0.8) / 0.2):
            return None                                     # clipped point on the spine side
        if s > 0.55:
            c = r[5]
        elif s > 0.1:
            c = r[4]
        elif s > -0.35:
            c = r[3]
        elif s > -0.62 and 0.1 < bt < 0.72:
            c = r[1]                                        # fuller
        else:
            c = r[2]
        if etch and 0.03 < bt < 0.3 and -0.3 < s < 0.3 and int(bt * 60) % 3 == 0:
            c = etch
        if notch and 0.52 < bt < 0.56 and s > 0.4:
            return None
        return c

    paint(img, blade_fn)
    g = ramp(guard, 5, 0.6)
    gr = ramp(grip, 4, 0.5)

    def hilt(x, y):
        # grip
        dd, tt, side = seg_dist(x, y, p0[0], p0[1], p1[0], p1[1])
        c = None
        if dd < 1.05:
            c = gr[2 if side < 0 else 1]
            if int(tt * 9) % 2 == 0:
                c = gr[3 if side < 0 else 0]
        # cross guard
        gx0, gy0 = p1[0] - n[0] * 2.8, p1[1] - n[1] * 2.8
        gx1, gy1 = p1[0] + n[0] * (4.6 if guard_style != "cross" else 3.2), p1[1] + n[1] * (4.6 if guard_style != "cross" else 3.2)
        dd, tt, side = seg_dist(x, y, gx0, gy0, gx1, gy1)
        if dd < 0.95:
            c = g[3 if side < 0 else 2]
            if dd < 0.4:
                c = g[4]
        if guard_style in ("bow", "basket"):
            # knuckle bow: from the edge end of the guard round to the pommel
            ex, ey = gx1, gy1
            mx, my = (ex + p0[0]) / 2 + n[0] * 3.4 - 1.2, (ey + p0[1]) / 2 + n[1] * 3.4 + 1.2
            prev = (ex, ey)
            for i in range(1, 13):
                t = i / 12
                bx = (1 - t) ** 2 * ex + 2 * t * (1 - t) * mx + t * t * p0[0]
                by = (1 - t) ** 2 * ey + 2 * t * (1 - t) * my + t * t * p0[1]
                dd, _, side = seg_dist(x, y, prev[0], prev[1], bx, by)
                if dd < (0.62 if guard_style == "bow" else 0.95):
                    c = g[3] if side > 0 else g[1]
                prev = (bx, by)
        # pommel
        if math.hypot(x - p0[0], y - p0[1]) < 1.45:
            c = g[4] if (x - p0[0]) + (y - p0[1]) < 0 else g[2]
            if gem and math.hypot(x - p0[0], y - p0[1]) < 0.9:
                c = gem
        return c

    paint(img, hilt)
    return outline(img, OUT)


# ------------------------------------------------------------------ guns (drawn in gun-local coordinates, then rotated)
def gun_sprite(parts, angle=-38.0, origin=(7.0, 23.0), size=32):
    img = sprite(size)
    ca, sa = math.cos(math.radians(angle)), math.sin(math.radians(angle))

    def fn(x, y):
        dx, dy = x - origin[0], y - origin[1]
        lx = dx * ca + dy * sa          # along the barrel
        ly = -(-dx * sa + dy * ca)      # up
        c = None
        for part in parts:
            r = part(lx, ly)
            if r is not None:
                c = r
        return c

    paint(img, fn)
    return outline(img, OUT)


def rect(x0, y0, x1, y1, color_fn):
    def f(x, y):
        if x0 <= x <= x1 and y0 <= y <= y1:
            return color_fn((x - x0) / max(1e-6, x1 - x0), (y - y0) / max(1e-6, y1 - y0))
        return None
    return f


def capsule(ax, ay, bx, by, r0, r1, color_fn):
    def f(x, y):
        dd, t, side = seg_dist(x, y, ax, ay, bx, by)
        if dd <= r0 + (r1 - r0) * t:
            return color_fn(t, side)
        return None
    return f


def ring(cx, cy, r_out, r_in, color, y_max=None):
    def f(x, y):
        d = math.hypot(x - cx, y - cy)
        if r_in <= d <= r_out and (y_max is None or y <= y_max):
            return color
        return None
    return f


def flintlock_sprite(long=False):
    st, wd, br = ramp(STEEL, 5, 0.6), ramp(WALNUT, 5, 0.55), ramp(BRASS, 5, 0.6)
    L = 27.0 if long else 20.0
    parts = []
    if long:
        # shoulder stock
        parts.append(capsule(-1.0, 0.2, -8.5, -3.2, 1.9, 2.9, lambda t, s: wd[3 if s > 0 else 1]))
        parts.append(capsule(-8.6, -1.2, -8.6, -5.4, 0.9, 0.9, lambda t, s: br[3]))
        parts.append(rect(-1, -1.2, L - 6, 1.2, lambda u, v: wd[1 if v < 0.35 else 2 if v < 0.75 else 3]))
        parts.append(rect(3, -1.9, L - 8, -1.25, lambda u, v: st[1]))                     # ramrod
        for bx in (8.0, 14.0, 19.0):
            parts.append(rect(bx, -1.5, bx + 1.0, 1.4, lambda u, v: br[3]))               # barrel bands
        parts.append(rect(0, 1.2, L, 2.9, lambda u, v: st[4 if v > 0.6 else 2 if v > 0.25 else 1]))
        parts.append(rect(L, 1.6, L + 4.5, 2.4, lambda u, v: st[4]))                      # bayonet
        parts.append(rect(L - 0.6, 0.9, L, 3.2, lambda u, v: st[3]))
    else:
        parts.append(capsule(0.5, 0.2, -3.6, -6.2, 1.9, 2.3, lambda t, s: wd[3 if s > 0 else 1]))   # grip
        parts.append(capsule(-3.8, -6.6, -3.2, -7.2, 1.7, 1.7, lambda t, s: br[3 if s > 0 else 2]))  # butt cap
        parts.append(rect(0, -1.3, L - 5, 1.2, lambda u, v: wd[1 if v < 0.35 else 2 if v < 0.75 else 3]))
        parts.append(rect(3, -2.0, L - 6, -1.35, lambda u, v: st[1]))                     # ramrod
        parts.append(rect(0, 1.2, L, 3.2, lambda u, v: st[4 if v > 0.62 else 2 if v > 0.25 else 1]))
        parts.append(rect(L - 1.2, 0.9, L, 3.5, lambda u, v: br[3 if v > 0.5 else 2]))    # muzzle ring
        parts.append(rect(L - 5.4, -1.5, L - 4.4, 1.3, lambda u, v: br[3]))
    # trigger guard and trigger
    parts.append(ring(3.4, -1.3, 2.7, 1.9, br[3], y_max=-1.2))
    parts.append(rect(3.0, -3.0, 3.6, -1.3, lambda u, v: st[1]))
    # lock plate, frizzen, hammer with flint
    parts.append(rect(1.0, 0.2, 6.5, 1.6, lambda u, v: br[2 if v < 0.5 else 4]))
    parts.append(rect(5.2, 3.2, 6.0, 5.4, lambda u, v: st[3]))
    parts.append(capsule(1.6, 2.6, 2.8, 5.6, 0.75, 0.9, lambda t, s: st[1 if s > 0 else 2]))
    parts.append(rect(2.6, 5.0, 4.4, 6.0, lambda u, v: st[2]))
    parts.append(rect(4.2, 4.9, 5.0, 5.7, lambda u, v: (58, 52, 48)))
    return gun_sprite(parts, angle=-40.0, origin=(9.0, 22.5) if long else (9.0, 23.0))


# ------------------------------------------------------------------ misc sprites
def rum_sprite():
    img = sprite(32)
    glass = ramp((120, 66, 22), 7, 0.8)
    cork = ramp((184, 140, 90), 4, 0.5)
    label = ramp(PARCH, 4, 0.4)
    wax = ramp((150, 30, 34), 4, 0.5)
    xs = ["X.X.X.X.X", ".X...X...", "X.X.X.X.X"]

    def fn(x, y):
        cx = 16.0
        c = None
        dx, dy = (x - cx) / 8.4, (y - 20.6) / 7.6
        d = dx * dx + dy * dy
        if d <= 1.0 and y < 28.0:
            k = 3 - int(dx * 2.6)                         # light from the left
            c = glass[max(0, min(5, k))]
            if y < 16.6:
                c = glass[max(0, min(5, k - 1))]          # empty top of the bottle is darker
            if -0.72 < dx < -0.5 and -0.6 < dy < 0.35:
                c = glass[6]                               # shine
            if d > 0.86:
                c = glass[0]
        if 27.4 <= y <= 28.9 and abs(x - cx) < 5.6:
            c = glass[0]
        if 7.6 <= y < 14.6:                                # neck and shoulders
            hw = 2.2 + max(0.0, (y - 11.6)) * 1.15
            if abs(x - cx) <= hw:
                c = glass[4 if x < cx - 0.8 else 2 if x < cx + 0.9 else 1]
        if 6.4 <= y < 8.0 and abs(x - cx) <= 3.1:
            c = glass[5 if x < cx - 1 else 3 if x < cx + 1.2 else 1]   # lip
        if 2.6 <= y < 6.4 and abs(x - cx) <= 2.0:
            c = cork[2 if x < cx else 1]
            if y < 3.8:
                c = cork[3]
        if 5.2 <= y < 6.6 and abs(x - cx) <= 2.4:
            c = wax[2 if x < cx else 1]                    # wax seal on the cork
        if 17.6 <= y <= 24.4 and abs(x - cx) <= 6.4 and d < 0.9:
            c = label[3 if x < cx - 2 else 2 if x < cx + 3 else 1]
            if y < 18.4 or y > 23.6:
                c = wax[1]
            ix, iy = int(x - (cx - 4.5)), int(y - 19.5)
            if 0 <= iy < 3 and 0 <= ix < 9 and xs[iy][ix] == "X":
                c = (60, 26, 22)
        return c

    paint(img, fn)
    return outline(img, OUT)


def coin(img, cx, cy, r=7.5, squash=1.0, emblem=True):
    g = ramp(GOLD, 6, 0.75)

    def fn(x, y):
        dx, dy = (x - cx) / r, (y - cy) / (r * squash)
        d = math.hypot(dx, dy)
        if d > 1.0:
            # coin thickness below
            dy2 = (y - 1.6 - cy) / (r * squash)
            if math.hypot(dx, dy2) <= 1.0 and squash < 1.0:
                return g[1] if int(x) % 2 else g[0]
            return None
        c = g[3]
        if d > 0.8:
            c = g[4] if dx + dy < 0 else g[2]
        elif d > 0.68:
            c = g[1]
        if emblem and d < 0.62:
            ex, ey = dx / 0.62, dy / 0.62
            skull = math.hypot(ex, (ey + 0.2) / 0.85) < 0.62 or (abs(ex) < 0.36 and 0.2 < ey < 0.72)
            if skull:
                c = g[5]
                if math.hypot(abs(ex) - 0.27, ey + 0.2) < 0.17 or (abs(ex) < 0.07 and 0.08 < ey < 0.28):
                    c = g[0]
                if 0.45 < ey < 0.72 and int((ex + 2) * 7) % 2 == 0:
                    c = g[1]
        if dx < -0.3 and dy < -0.45 and d < 0.8 and c == g[3]:
            c = g[5]
        return c

    paint(img, fn)


def doubloon_sprites():
    one = sprite(32)
    coin(one, 16, 16, 10.5)
    few = sprite(32)
    coin(few, 12.5, 21.5, 7.5, 0.62)
    coin(few, 20.5, 19.5, 7.5, 0.62)
    coin(few, 15.5, 12.0, 8.0)
    pile = sprite(32)
    for (x, y) in [(9, 25), (22, 25), (15.5, 23), (11, 19.5), (20.5, 19), (15.5, 16)]:
        coin(pile, x, y, 6.6, 0.6, emblem=False)
    coin(pile, 16.5, 9.5, 7.0)
    return [outline(i, OUT) for i in (one, few, pile)]


def cannonball_sprite():
    img = sprite(32)
    r = ramp((70, 72, 82), 7, 0.85)

    def fn(x, y):
        d = math.hypot(x - 16, y - 16.5) / 10.5
        if d > 1:
            return None
        l = math.hypot(x - 12.0, y - 12.0) / 10.5
        idx = 6 - int(min(6, l * 4.6))
        c = r[max(0, idx)]
        if l < 0.2:
            c = (214, 220, 232)
        if d > 0.86 and (x - 16) + (y - 16.5) > 0:
            c = r[0]
        if rng.random() < 0.06 and d < 0.8:
            c = mix(c[:3], (120, 70, 40), 0.35)
        return c

    paint(img, fn)
    return outline(img, OUT)


def medallion_sprite():
    img = sprite(32)

    def ribbon(x, y):
        for (ax, ay, bx, by) in ((7, 1, 14, 13), (25, 1, 18, 13)):
            dd, t, side = seg_dist(x, y, ax, ay, bx, by)
            if dd < 2.0:
                return RED if dd < 1.1 else shade(RED, -0.4)
        return None

    paint(img, ribbon)
    coin(img, 16, 20.5, 9.0)
    return outline(img, OUT)


def paper_sprite(kind):
    img = sprite(32)
    p = ramp(PARCH, 5, 0.45)

    def fn(x, y):
        if kind == "poster":
            if not (5 <= x <= 27 and 2 <= y <= 30):
                return None
            if (x < 6.2 or x > 25.8) and int(y * 0.7) % 3 == 0:
                return None                                 # torn edges
            c = p[3] if (int(x) + int(y) * 3) % 7 else p[2]
            if x > 24 or y > 27.5:
                c = p[1]
            if 5 <= y <= 7.6 and 8 <= x <= 24 and int(x) % 4 != 3:
                c = (110, 30, 26)                           # WANTED
            if 9.5 <= y <= 21.5 and 10 <= x <= 22:
                c = p[1] if (x < 11 or x > 21 or y < 10.5 or y > 20.5) else p[4]
                if math.hypot(x - 16, y - 14.0) < 2.6 or (y > 16.6 and abs(x - 16) < 4.2 - (20.5 - y) * 0.1 and y < 20.5):
                    c = (60, 44, 36)                        # portrait
                if 11.4 <= y <= 12.4 and abs(x - 16) < 3.6:
                    c = (40, 30, 28)                        # hat brim
            if y in (24.5, 26.5) and 9 <= x <= 23 and int(x) % 5 != 0:
                c = (96, 76, 60)
            return c
        # contract: rolled scroll with ribbon and wax seal
        dd, t, side = seg_dist(x, y, 7, 24, 25, 8)
        if dd < 4.6:
            c = p[3] if side < -1.5 else p[2] if side < 2 else p[1]
            if t < 0.06 or t > 0.94:
                c = p[0] if dd < 3.2 else p[1]
            if 0.44 < t < 0.56:
                c = NAVY if side < 1 else shade(NAVY, -0.4)
            return c
        if math.hypot(x - 19, y - 20) < 3.6:
            d = math.hypot(x - 19, y - 20)
            c = (150, 30, 34) if d < 2.6 else (110, 22, 28)
            if abs(x - 19) < 0.6 and abs(y - 20) < 1.8 or (abs(y - 21) < 0.6 and abs(x - 19) < 1.6):
                c = (226, 180, 60)                          # anchor mark
            return c
        return None

    paint(img, fn)
    return outline(img, OUT)


def logbook_sprite():
    """Leather-bound logbook with brass corners, a clasp and a compass rose on the cover, pages showing at the edge."""
    img = sprite(32)
    lea = ramp(LEATHER, 5, 0.5)
    pg = ramp(PARCH, 4, 0.35)

    def fn(x, y):
        if not (5 <= x <= 27 and 4 <= y <= 29):
            return None
        if x > 25 and 5.5 <= y <= 27.5:
            return pg[2] if int(y) % 2 else pg[1]                      # page edges
        if y > 27.5 and 6 <= x <= 25:
            return pg[1]
        if x < 7.5:
            return lea[1] if int(y) % 6 else BRASS                     # spine with bands
        c = lea[3] if (int(x * 1.7) + int(y * 2.3)) % 9 else lea[2]
        if x > 24 or y > 26.5:
            c = lea[1]
        if (x < 10 or x > 22) and (y < 7 or y > 24) and (x > 7.5):
            c = BRASS if (x + y) % 3 > 0.8 else shade(BRASS, -0.3)    # brass corners
        d = math.hypot(x - 16, y - 15.5)
        if 4.2 < d < 5.2:
            c = GOLD
        if d < 4.2 and (abs(x - 16) < 0.7 or abs(y - 15.5) < 0.7) or (d < 2.2 and abs(abs(x - 16) - abs(y - 15.5)) < 0.6):
            c = GOLD                                                   # compass rose
        if 24 <= x <= 27 and 14 <= y <= 17:
            c = BRASS                                                  # clasp
        return c

    paint(img, fn)
    return outline(img, OUT)


# ------------------------------------------------------------------ 3D JSON models
class JModel:
    """Builds a Minecraft JSON model from boxes textured with material tiles (64x64 texture, 2 texels per model pixel)."""
    TILE_W, TILE_H = 8.0, 4.0     # in uv units (= 32 x 16 texels)

    def __init__(self, texture, materials):
        self.texture = texture
        self.materials = list(materials)
        self.elements = []
        self.n = 0

    def tile(self, mat):
        i = self.materials.index(mat)
        return (i % 2) * self.TILE_W, (i // 2) * self.TILE_H

    def box(self, frm, to, mat, rot=None, faces="nsewud", mats=None, shade_flag=True, glow=False):
        el = {"from": [round(v, 3) for v in frm], "to": [round(v, 3) for v in to], "faces": {}}
        if rot:
            el["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
        if not shade_flag:
            el["shade"] = False
        dx, dy, dz = to[0] - frm[0], to[1] - frm[1], to[2] - frm[2]
        dims = {"north": (dx, dy), "south": (dx, dy), "west": (dz, dy), "east": (dz, dy), "up": (dx, dz), "down": (dx, dz)}
        self.n += 1
        for name in ("north", "south", "west", "east", "up", "down"):
            if name[0] not in faces:
                continue
            m = (mats or {}).get(name, mat)
            tu, tv = self.tile(m)
            w, h = dims[name]
            long_first = w >= h
            fw, fh = min(w * 0.5, self.TILE_W), min(h * 0.5, self.TILE_H)
            if not long_first and h * 0.5 > self.TILE_H:
                fh = self.TILE_H
            ou = ((self.n * 3) % 5) * 0.5 if fw + 2.5 <= self.TILE_W else 0.0
            ov = ((self.n * 2) % 3) * 0.5 if fh + 1.0 <= self.TILE_H else 0.0
            el["faces"][name] = {"uv": [round(tu + ou, 3), round(tv + ov, 3), round(tu + ou + fw, 3), round(tv + ov + fh, 3)], "texture": "#t"}
            if glow:
                el["faces"][name]["forge_data"] = {"block_light": 15, "sky_light": 15}
        if glow:
            el["shade"] = False
        self.elements.append(el)
        return el

    def model(self, display=None, extra=None):
        m = {"textures": {"t": self.texture, "particle": self.texture}, "elements": self.elements}
        if display:
            m["display"] = display
        if extra:
            m.update(extra)
        return m


def material_texture(materials, seed=3):
    """64x64 texture: one 32x16 tile per material, each with its own grain and a soft vertical gradient."""
    r = np.random.default_rng(seed)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 255))
    px = img.load()
    for i, (name, color, kind) in enumerate(materials):
        ox, oy = (i % 2) * 32, (i // 2) * 16
        rr = ramp(color, 7, 0.34 if kind == "wood" else 0.5)
        grain = r.integers(0, 3, size=(16, 32))
        streak = r.integers(-1, 2, size=16)
        for y in range(16):
            for x in range(32):
                idx = 3
                if kind == "wood":
                    idx = 3 + int(streak[y]) + (1 if (x + y * 5) % 11 == 0 else 0) - (1 if (x * 3 + y) % 17 == 0 else 0)
                    if y % 8 == 7:
                        idx -= 1
                elif kind == "metal":
                    idx = 3 + (1 if y % 4 == 1 else 0) - (1 if y % 4 == 3 else 0) + (1 if grain[y, x] == 2 and x % 3 == 0 else 0)
                elif kind == "gold":
                    idx = 3 + (1 if (x + y) % 6 < 2 else 0) - (1 if (x + y) % 6 == 4 else 0)
                elif kind == "flat":
                    idx = 3
                elif kind == "glass":
                    idx = 3 + (2 if x % 8 == 1 else 0) - (1 if x % 8 == 6 else 0)
                elif kind == "cloth":
                    idx = 3 + (1 if (x + y) % 2 == 0 else 0) - (1 if y % 5 == 4 else 0)
                elif kind == "rope":
                    idx = 3 + (1 if (x + y) % 4 < 2 else -1)
                px[ox + x, oy + y] = rgba(rr[max(0, min(6, idx))])
    return img


def write_model(name, model, kind="item"):
    path = os.path.join(ASSETS, "models", kind, name + ".json")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(model, f, separators=(",", ":"))


def preview_model(model, tex_img, path, yaw=35, pitch=20, scale=14, center=(8, 8, 8)):
    sc = Scene()
    json_model_quads(sc, model, {"t": tex_array(tex_img)})
    views = [sc.render(360, 300, yaw, pitch, scale, center), sc.render(360, 300, yaw + 180, pitch, scale, center),
             sc.render(360, 300, 90, 5, scale, center)]
    out = Image.new("RGB", (360 * 3, 300))
    for i, v in enumerate(views):
        out.paste(v, (i * 360, 0))
    out.save(path)


# Hand placement (see ItemInHandLayer): with no rotation the model's -Z runs along the arm past the hand,
# +Y is "up" when the arm is stretched forward. The fist is at (-1, -2, 0) px from the item origin.
def hand_display(grip, scale=1.0, first=(0.0, 3.0, 1.0), rot=(0, 0, 0), first_rot=(0, 0, 0), gui=None):
    if rot == (0, 0, 0):
        c = [(grip[i] - 8.0) * scale for i in range(3)]
    else:  # rotated 90° about X: (x, y, z) -> (x, -z, y)
        c = [(grip[0] - 8.0) * scale, -(grip[2] - 8.0) * scale, (grip[1] - 8.0) * scale]
    t = [-1.0 - c[0], -2.0 - c[1], 0.0 - c[2]]
    tl = [1.0 - c[0], t[1], t[2]]
    d = {
        "thirdperson_righthand": {"rotation": list(rot), "translation": [round(v, 2) for v in t], "scale": [scale] * 3},
        "thirdperson_lefthand": {"rotation": list(rot), "translation": [round(v, 2) for v in tl], "scale": [scale] * 3},
        "firstperson_righthand": {"rotation": list(first_rot), "translation": list(first), "scale": [1.0, 1.0, 1.0]},
        "firstperson_lefthand": {"rotation": list(first_rot), "translation": list(first), "scale": [1.0, 1.0, 1.0]},
    }
    if gui:
        d.update(gui)
    return d


def epic_fight_skins():
    """Epic Fight item skins (guns, rum) and the rum's "drinking" override, solved by efposes on Epic Fight's armature."""
    import efposes
    skins_dir = os.path.join(ASSETS, "item_skins")
    os.makedirs(skins_dir, exist_ok=True)
    cache = os.path.join(os.path.dirname(os.path.abspath(__file__)), "efposes_cache.json")
    if efposes.available():
        solved = efposes.solve()
        with open(cache, "w") as f:
            json.dump(solved, f, indent=1)
    else:
        print("  Epic Fight jar not unpacked: using", cache)
        solved = json.load(open(cache))
    for name in ("musket", "flintlock_pistol", "rum"):
        with open(os.path.join(skins_dir, name + ".json"), "w") as f:
            json.dump(solved[name], f, indent=1)
    d = solved["_rum_drinking_display"]
    write_model("rum_drinking_3d", {"parent": "thieves_tides:item/rum_3d", "display": {"thirdperson_righthand": d, "thirdperson_lefthand": d}})
    flat = {"parent": "minecraft:item/generated", "textures": {"layer0": "thieves_tides:item/rum"}}
    write_model("rum_drinking", {"loader": "forge:separate_transforms", "gui_light": "front",
                                 "base": {"parent": "thieves_tides:item/rum_drinking_3d"},
                                 "perspectives": {"gui": flat, "ground": flat, "fixed": flat}})
    # the rum switches model while a player drinks (ClientSetup registers thieves_tides:drinking)
    path = os.path.join(ASSETS, "models", "item", "rum.json")
    model = json.load(open(path))
    model["overrides"] = [{"predicate": {"thieves_tides:drinking": 1}, "model": "thieves_tides:item/rum_drinking"}]
    write_model("rum", model)
    # the pistol too while a player aims it under Epic Fight (ClientSetup registers thieves_tides:aiming)
    d = solved["_pistol_aiming_display"]
    write_model("flintlock_pistol_aiming_3d", {"parent": "thieves_tides:item/flintlock_pistol_3d",
                                               "display": {"thirdperson_righthand": d, "thirdperson_lefthand": d}})
    flat = {"parent": "minecraft:item/generated", "textures": {"layer0": "thieves_tides:item/flintlock_pistol"}}
    write_model("flintlock_pistol_aiming", {"loader": "forge:separate_transforms", "gui_light": "front",
                                            "base": {"parent": "thieves_tides:item/flintlock_pistol_aiming_3d"},
                                            "perspectives": {"gui": flat, "ground": flat, "fixed": flat}})
    path = os.path.join(ASSETS, "models", "item", "flintlock_pistol.json")
    model = json.load(open(path))
    model["overrides"] = [{"predicate": {"thieves_tides:aiming": 1}, "model": "thieves_tides:item/flintlock_pistol_aiming"}]
    write_model("flintlock_pistol", model)


def separate(name, sprite_name, model3d):
    flat = {"parent": "minecraft:item/generated", "textures": {"layer0": "thieves_tides:item/" + sprite_name}}
    write_model(name + "_3d", model3d)
    write_model(name, {
        "loader": "forge:separate_transforms",
        "gui_light": "front",
        "base": {"parent": "thieves_tides:item/" + name + "_3d"},
        "perspectives": {"gui": flat, "ground": flat, "fixed": flat},
    })


GUN_MATS = [("wood", WALNUT, "wood"), ("steel", (150, 158, 172), "metal"), ("dark", (70, 74, 86), "metal"), ("brass", BRASS, "gold"),
            ("flint", (64, 58, 54), "flat"), ("bore", (14, 12, 14), "flat")]


def flintlock_model():
    m = JModel("thieves_tides:item/flintlock_3d", [x[0] for x in GUN_MATS])
    # barrel along -Z (muzzle at z=0.5), top = +Y
    m.box((7, 9, 0.5), (9, 11, 11.5), "steel")
    m.box((7.3, 8.7, 0.5), (8.7, 11.3, 11.5), "steel")
    m.box((6.8, 8.8, 0.3), (9.2, 11.2, 1.3), "brass")                 # muzzle ring
    m.box((7.4, 9.4, 0.25), (8.6, 10.6, 0.35), "bore")
    m.box((7.85, 11.3, 1.4), (8.15, 11.75, 1.9), "brass")             # front bead
    m.box((7.55, 11.3, 10.3), (7.8, 11.7, 10.8), "dark")              # rear notch
    m.box((8.2, 11.3, 10.3), (8.45, 11.7, 10.8), "dark")
    m.box((7.1, 7.6, 2.5), (8.9, 9.0, 12.5), "wood")                  # forestock
    m.box((7.6, 7.2, 1.5), (8.4, 7.7, 9.5), "dark")                   # ramrod
    m.box((6.9, 7.5, 5.0), (9.1, 9.1, 6.0), "brass")                  # band
    m.box((6.9, 7.8, 10.0), (9.1, 10.2, 13.2), "wood")                # lock block
    m.box((9.05, 8.4, 9.6), (9.4, 10.0, 12.6), "brass")               # lock plate
    m.box((9.1, 10.0, 10.2), (9.6, 12.2, 10.9), "steel")              # frizzen
    m.box((9.1, 10.2, 11.8), (9.7, 12.6, 12.5), "dark", rot=([9.4, 10.2, 12.2], "x", 22.5))   # hammer
    m.box((9.1, 12.0, 11.0), (9.7, 12.7, 12.2), "dark")
    m.box((9.15, 12.05, 10.5), (9.65, 12.5, 11.1), "flint")
    # grip: sweeping down and back
    m.box((7.1, 5.4, 11.6), (8.9, 8.4, 14.0), "wood", rot=([8, 8, 12.5], "x", -22.5))
    m.box((7.1, 2.6, 13.2), (8.9, 6.2, 15.4), "wood", rot=([8, 6, 14], "x", -22.5))
    m.box((6.9, 1.6, 14.0), (9.1, 3.0, 16.4), "brass", rot=([8, 6, 14], "x", -22.5))          # butt cap
    # trigger guard
    m.box((7.7, 6.6, 8.6), (8.3, 7.0, 11.6), "brass")
    m.box((7.7, 6.6, 8.6), (8.3, 7.8, 9.0), "brass")
    m.box((7.8, 6.9, 10.2), (8.2, 7.9, 10.6), "dark")
    return m


def musket_model():
    m = JModel("thieves_tides:item/flintlock_3d", [x[0] for x in GUN_MATS])
    # long barrel: muzzle at z=-12, breech at z=11
    m.box((7.2, 9.2, -12), (8.8, 10.8, 11.5), "steel")
    m.box((7.45, 9.0, -12), (8.55, 11.0, 11.5), "steel")
    m.box((7.5, 9.5, -12.1), (8.5, 10.5, -12), "bore")
    m.box((7.85, 11.0, -11.2), (8.15, 11.7, -10.5), "brass")          # front sight blade
    m.box((7.5, 11.0, 8.6), (7.8, 11.7, 9.1), "dark")                 # rear notch
    m.box((8.2, 11.0, 8.6), (8.5, 11.7, 9.1), "dark")
    m.box((7.2, 7.9, -8), (8.8, 9.3, 12.5), "wood")                   # forestock
    m.box((7.65, 7.5, -10.5), (8.35, 8.0, 6), "dark")                 # ramrod
    for z in (-7.0, -1.0, 5.0):
        m.box((7.0, 7.8, z), (9.0, 11.0, z + 0.9), "brass")           # barrel bands
    m.box((7.75, 10.2, -17), (8.25, 10.7, -12), "steel")              # bayonet
    m.box((7.6, 10.0, -12.6), (8.4, 10.9, -11.4), "dark")
    m.box((7.0, 8.0, 10.0), (9.0, 10.4, 13.6), "wood")                # lock block
    m.box((8.95, 8.6, 9.8), (9.3, 10.2, 13.0), "brass")
    m.box((9.0, 10.2, 10.4), (9.5, 12.2, 11.1), "steel")
    m.box((9.0, 10.4, 12.0), (9.6, 12.6, 12.7), "dark", rot=([9.3, 10.4, 12.4], "x", 22.5))
    m.box((9.0, 12.0, 11.2), (9.6, 12.7, 12.4), "dark")
    m.box((9.05, 12.05, 10.7), (9.55, 12.5, 11.3), "flint")
    # wrist and shoulder stock (towards +Z = towards the shoulder)
    m.box((7.2, 7.0, 13.0), (8.8, 9.6, 17.0), "wood", rot=([8, 8.5, 13.5], "x", -22.5))
    m.box((7.1, 4.2, 16.0), (8.9, 8.6, 22.5), "wood")
    m.box((7.1, 5.2, 22.5), (8.9, 8.8, 24.0), "wood")
    m.box((6.95, 4.0, 23.6), (9.05, 9.0, 24.4), "brass")              # butt plate
    m.box((7.7, 6.4, 9.0), (8.3, 6.8, 12.6), "brass")                 # trigger guard
    m.box((7.7, 6.4, 9.0), (8.3, 7.9, 9.4), "brass")
    m.box((7.8, 6.8, 10.8), (8.2, 7.9, 11.2), "dark")
    for el in m.elements:               # keep every element inside the -16..32 range models allow
        el["from"][2] += 2.0
        el["to"][2] += 2.0
        if "rotation" in el:
            el["rotation"]["origin"] = [el["rotation"]["origin"][0], el["rotation"]["origin"][1], el["rotation"]["origin"][2] + 2.0]
    return m


RUM_MATS = [("glass", (104, 56, 20), "glass"), ("rum", (140, 78, 26), "glass"), ("cork", (176, 132, 84), "wood"),
            ("label", PARCH, "cloth"), ("dark", (58, 30, 14), "flat"), ("ink", (70, 30, 24), "flat")]


def rum_model():
    """A tall dark rum bottle (reads as a bottle from afar): body 0..7.6, shoulder, long neck, lip, cork."""
    m = JModel("thieves_tides:item/rum_3d", [x[0] for x in RUM_MATS])
    m.box((5.9, 0, 5.9), (10.1, 0.5, 10.1), "dark")                   # punt / foot
    m.box((5.6, 0.5, 6.0), (10.4, 7.6, 10.0), "rum")                  # body (two crossed boxes = rounded)
    m.box((6.0, 0.5, 5.6), (10.0, 7.6, 10.4), "rum")
    m.box((6.0, 7.6, 6.3), (10.0, 8.6, 9.7), "glass")                 # shoulder
    m.box((6.3, 7.6, 6.0), (9.7, 8.6, 10.0), "glass")
    m.box((6.6, 8.6, 6.6), (9.4, 9.4, 9.4), "glass")
    m.box((7.1, 9.4, 7.1), (8.9, 12.8, 8.9), "glass")                 # neck
    m.box((6.8, 12.4, 6.8), (9.2, 13.1, 9.2), "glass")                # lip
    m.box((7.3, 13.1, 7.3), (8.7, 14.4, 8.7), "cork")
    m.box((6.1, 1.8, 5.5), (9.9, 5.6, 5.6), "label", faces="n")       # label, front
    for i, x in enumerate((6.6, 7.6, 8.6)):
        m.box((x, 2.8, 5.45), (x + 0.8, 4.0, 5.5), "ink", faces="n")
    return m


BOOK_MATS = [("leather", LEATHER, "cloth"), ("page", PARCH, "flat"), ("brass", BRASS, "gold"), ("gold", GOLD, "gold"),
             ("ribbon", (150, 30, 30), "cloth"), ("dark", (60, 36, 22), "cloth")]


def logbook_model():
    """The captain's logbook as a real book: leather covers, a block of pages, rounded spine with raised bands, brass
    corners and clasp, a compass rose on the cover and a red ribbon. Lies in the XY plane like a flat item (thickness
    along Z, centred on z=8) so the vanilla "generated" hand transforms hold it like any item."""
    m = JModel("thieves_tides:item/logbook_3d", [x[0] for x in BOOK_MATS])
    x0, x1, y0, y1 = 3.0, 13.0, 1.5, 15.0
    m.box((x0, y0, 9.0), (x1, y1, 9.6), "leather")                     # front cover
    m.box((x0, y0, 6.4), (x1, y1, 7.0), "leather")                     # back cover
    m.box((x0 + 0.6, y0 + 0.5, 7.0), (x1 - 0.4, y1 - 0.5, 9.0), "page")   # pages
    m.box((x0 - 0.5, y0, 6.8), (x0 + 0.6, y1, 9.2), "dark")            # spine, rounded
    m.box((x0 - 0.8, y0 + 0.1, 7.3), (x0, y1 - 0.1, 8.7), "dark")
    for yb in (3.6, 7.0, 10.4, 13.2):                                  # raised bands on the spine
        m.box((x0 - 0.95, yb, 7.2), (x0 + 0.1, yb + 0.7, 8.8), "gold")
    for cx, cy in ((x1 - 1.6, y0), (x1 - 1.6, y1 - 1.6)):               # brass corners, front and back
        for z0, z1 in ((9.55, 9.75), (6.25, 6.45)):
            m.box((cx, cy, z0), (cx + 1.7, cy + 1.6, z1), "brass")
    m.box((x1 - 0.2, 7.2, 6.3), (x1 + 0.5, 9.3, 9.7), "dark")          # clasp strap round the edge
    m.box((x1 - 1.6, 7.4, 9.6), (x1 + 0.2, 9.1, 9.85), "brass")         # clasp plate
    cx, cy, z = 8.6, 8.4, 9.6                                           # compass rose on the cover
    m.box((cx - 0.3, cy - 2.6, z), (cx + 0.3, cy + 2.6, z + 0.15), "gold", faces="s")
    m.box((cx - 2.6, cy - 0.3, z), (cx + 2.6, cy + 0.3, z + 0.15), "gold", faces="s")
    m.box((cx - 1.0, cy - 1.0, z), (cx + 1.0, cy + 1.0, z + 0.1), "gold", faces="s")
    for (a, b) in ((-2.3, -2.3), (2.3, 2.3), (-2.3, 2.3), (2.3, -2.3)):
        m.box((cx + a - 0.3, cy + b - 0.3, z), (cx + a + 0.3, cy + b + 0.3, z + 0.12), "brass", faces="s")
    m.box((7.6, y0 - 1.8, 7.8), (8.4, y0 + 0.6, 8.2), "ribbon")         # ribbon out of the bottom
    return m


CANNON_MATS = [("wood", (104, 68, 40), "wood"), ("iron", (58, 60, 70), "metal"), ("bronze", (150, 112, 58), "gold"),
               ("dark", (36, 34, 40), "metal"), ("bore", (10, 9, 12), "flat"), ("rope", (190, 160, 110), "rope"),
               ("wood_dark", (72, 46, 28), "wood"), ("brass", BRASS, "gold")]


CANNON_PIVOT = (8.0, 13.0, 11.0)       # trunnion axis (barrel elevation) in the head block, cannon facing NORTH
CANNON_TRAVERSE = (8.0, 0.0, 16.0)     # the whole gun turns about the middle of its two blocks


def octo(m, x0, y0, x1, y1, z0, z1, mat, c):
    """Rounded prism along Z: two crossed boxes (a square with its corners cut off)."""
    rx, ry = (x1 - x0) / 2, (y1 - y0) / 2
    k = 0.72
    m.box((c[0] - rx, c[1] - ry * k, z0), (c[0] + rx, c[1] + ry * k, z1), mat)
    m.box((c[0] - rx * k, c[1] - ry, z0), (c[0] + rx * k, c[1] + ry, z1), mat)


def cannon_models():
    """A 24-pounder on a truck carriage, two blocks long: head block z 0..16 (muzzle side), tail block z 16..32."""
    names = [x[0] for x in CANNON_MATS]
    carriage = JModel("thieves_tides:block/cannon", names)
    carriage.box((3.2, 3.6, 3), (12.8, 5.4, 30), "wood")                       # bed
    for x0, x1 in ((2.0, 4.2), (11.8, 14.0)):
        carriage.box((x0, 3.6, 3.5), (x1, 12.4, 14.0), "wood")                 # brackets, stepped down towards the rear
        carriage.box((x0, 3.6, 14.0), (x1, 10.2, 20.5), "wood")
        carriage.box((x0, 3.6, 20.5), (x1, 7.8, 27.5), "wood")
        carriage.box((x0, 3.6, 27.5), (x1, 5.8, 30.0), "wood_dark")
        carriage.box((x0 - 0.05, 11.6, 9.4), (x1 + 0.05, 12.6, 12.6), "iron")  # cap squares over the trunnions
        carriage.box((x0 - 0.05, 4.2, 4.0), (x1 + 0.05, 4.8, 29.0), "iron")    # iron straps
    for zc in (7.0, 25.0):
        carriage.box((0.6, 2.2, zc - 1.1), (15.4, 4.2, zc + 1.1), "wood_dark")  # axletrees
    for x0, x1 in ((0.0, 2.4), (13.6, 16.0)):
        for zc, r in ((7.0, 3.6), (25.0, 3.1)):
            cy = r
            carriage.box((x0, cy - r * 0.42, zc - r), (x1, cy + r * 0.42, zc + r), "wood_dark")    # trucks: octagon in the YZ plane
            carriage.box((x0, cy - r, zc - r * 0.42), (x1, cy + r, zc + r * 0.42), "wood_dark")
            carriage.box((x0, cy - r * 0.72, zc - r * 0.72), (x1, cy + r * 0.72, zc + r * 0.72), "wood_dark")
            carriage.box((x0 - 0.2, cy - 0.8, zc - 0.8), (x1 + 0.2, cy + 0.8, zc + 0.8), "iron")
    carriage.box((6.0, 5.4, 21.0), (10.0, 8.2, 27.0), "wood_dark")            # quoin (elevating wedge)
    carriage.box((7.4, 6.6, 27.0), (8.6, 7.6, 29.0), "wood_dark")
    for x0, x1 in ((1.4, 2.0), (14.0, 14.6)):
        carriage.box((x0, 6.4, 23.0), (x1, 7.8, 24.4), "iron")                 # breeching rings
        carriage.box((x0, 5.0, 4.0), (x1, 6.2, 5.2), "iron")
    carriage.box((1.2, 6.8, 23.3), (2.0, 7.4, 31.0), "rope")                  # breeching rope, run aft
    carriage.box((14.0, 6.8, 23.3), (14.8, 7.4, 31.0), "rope")

    barrel = JModel("thieves_tides:block/cannon", names)
    cx, cy = CANNON_PIVOT[0], CANNON_PIVOT[1]
    # (z0, z1, radius): reinforce, first and second reinforce, chase, muzzle swell
    for z0, z1, r, mat in ((19.0, 26.0, 3.7, "iron"), (11.0, 19.0, 3.4, "iron"), (0.0, 11.0, 3.0, "iron"), (-9.0, 0.0, 2.75, "iron")):
        octo(barrel, cx - r, cy - r, cx + r, cy + r, z0, z1, mat, (cx, cy))
    for z0, z1, r in ((25.4, 26.6, 4.05), (18.6, 19.6, 3.8), (10.6, 11.6, 3.55), (-0.6, 0.4, 3.2), (-8.0, -6.4, 3.15), (-9.2, -8.4, 3.0)):
        octo(barrel, cx - r, cy - r, cx + r, cy + r, z0, z1, "bronze", (cx, cy))    # rings and astragals
    barrel.box((cx - 1.6, cy - 1.6, -9.26), (cx + 1.6, cy + 1.6, -9.2), "bore", faces="n")   # the muzzle sticks out past the gunport
    octo(barrel, cx - 2.2, cy - 2.2, cx + 2.2, cy + 2.2, 26.6, 28.0, "iron", (cx, cy))   # breech and cascabel
    octo(barrel, cx - 1.2, cy - 1.2, cx + 1.2, cy + 1.2, 28.0, 29.0, "iron", (cx, cy))
    octo(barrel, cx - 1.5, cy - 1.5, cx + 1.5, cy + 1.5, 29.0, 31.0, "bronze", (cx, cy))
    barrel.box((1.6, cy - 1.0, 10.0), (14.4, cy + 1.0, 12.0), "iron")                    # trunnions
    barrel.box((cx - 0.5, cy + 3.6, 22.0), (cx + 0.5, cy + 4.3, 23.0), "brass")         # vent
    barrel.box((cx - 0.9, cy + 3.3, 13.5), (cx + 0.9, cy + 4.0, 16.5), "bronze")        # dolphin handle
    return carriage, barrel, cy

WHEEL_MATS = [("wood", (124, 82, 46), "wood"), ("wood_dark", (78, 50, 30), "wood"), ("brass", BRASS, "gold"), ("iron", (62, 64, 74), "metal")]


WHEEL_HUB = (8.0, 18.5, 2.0)          # where the helmsman's hands meet the spokes; the wheel faces NORTH (the helmsman)


LORD_WHEEL_MATS = [("wood", (40, 42, 58), "wood"), ("wood_dark", (22, 23, 32), "wood"), ("iron", (46, 54, 66), "metal"), ("bone", (150, 236, 170), "flat"),
                   ("eye", (200, 255, 220), "flat"), ("socket", (16, 46, 30), "flat")]
LORD_HUB = (8.0, 20.0, 2.0)      # in the upper block (2.25 blocks up): a giant holds it at chest height


def skull(m, cx, cy, z0, facing):
    """A skull of pale green light, its face at z0 looking to -z (facing -1) or +z (facing 1)."""
    def zr(a, b):
        return (z0 + a, z0 + b) if facing < 0 else (z0 - b, z0 - a)
    za, zb = zr(0.0, 1.2)
    m.box((cx - 1.8, cy - 0.4, za), (cx + 1.8, cy + 2.5, zb), "bone", glow=True)          # cranium
    za, zb = zr(0.15, 1.1)
    m.box((cx - 1.5, cy + 2.5, za), (cx + 1.5, cy + 2.9, zb), "bone", glow=True)
    za, zb = zr(0.2, 1.1)
    m.box((cx - 1.2, cy - 1.7, za), (cx + 1.2, cy - 0.4, zb), "bone", glow=True)          # jaw
    za, zb = zr(-0.12, 0.0)
    for sx in (-1, 1):
        m.box((cx + sx * 0.8 - 0.5, cy + 0.5, za), (cx + sx * 0.8 + 0.5, cy + 1.5, zb), "eye", glow=True)   # eyes
    za, zb = zr(-0.1, 0.0)
    m.box((cx - 0.25, cy - 0.05, za), (cx + 0.25, cy + 0.4, zb), "socket")                 # nose
    za, zb = zr(-0.08, 0.2)
    for k in range(4):
        m.box((cx - 1.0 + k * 0.55, cy - 1.45, za), (cx - 0.75 + k * 0.55, cy - 0.75, zb), "socket")   # teeth


def lord_wheel_models():
    """The Lord of the Seas' wheel, sized for a giant: its hub 2.25 blocks up, 1.45 blocks across. Black wood with a
    blue sheen and iron, iron tips on the handles; a skull of pale green light on the axle before the hub (it stays
    upright while the wheel turns behind it) and another on the back of the drum, towards the bow. Three models: the
    post (lower block), the drum with the skulls and the turning wheel (both drawn from the upper block)."""
    names = [x[0] for x in LORD_WHEEL_MATS]
    stand = JModel("thieves_tides:block/lord_wheel", names)
    stand.box((3.6, 0, 5.0), (12.4, 1.4, 15.0), "wood_dark")
    stand.box((5.0, 1.4, 6.2), (11.0, 3.2, 13.8), "iron")
    stand.box((6.0, 3.2, 7.2), (10.0, 32.0, 12.8), "wood")
    for y in (9.0, 21.0):
        stand.box((5.6, y, 6.8), (10.4, y + 1.3, 13.2), "iron")
    head = JModel("thieves_tides:block/lord_wheel", names)
    hx, hy, hz = LORD_HUB
    head.box((5.2, 13.0, 4.0), (10.8, 26.5, 13.4), "wood")                  # the drum
    head.box((4.8, 26.0, 3.6), (11.2, 27.4, 13.8), "iron")
    head.box((4.8, 12.4, 3.6), (11.2, 13.6, 13.8), "iron")
    head.box((7.2, hy - 0.8, 0.6), (8.8, hy + 0.8, 4.0), "iron")            # axle
    skull(head, hx, hy - 0.4, hz - 2.0, -1)                                  # before the hub, to the helmsman
    skull(head, hx, hy - 0.6, 14.6, 1)                                       # on the back of the drum, to the bow
    wheel = JModel("thieves_tides:block/lord_wheel", names)
    c = [hx, hy, hz]
    r, seg = 9.0, 7.6
    z0, z1 = hz - 0.8, hz + 0.8
    for ang in (0, 45):
        wheel.box((hx - seg / 2, hy + r - 0.7, z0), (hx + seg / 2, hy + r + 0.7, z1), "wood", rot=(c, "z", ang))
        wheel.box((hx - seg / 2, hy - r - 0.7, z0), (hx + seg / 2, hy - r + 0.7, z1), "wood", rot=(c, "z", ang))
        wheel.box((hx + r - 0.7, hy - seg / 2, z0), (hx + r + 0.7, hy + seg / 2, z1), "wood", rot=(c, "z", ang))
        wheel.box((hx - r - 0.7, hy - seg / 2, z0), (hx - r + 0.7, hy + seg / 2, z1), "wood", rot=(c, "z", ang))
        wheel.box((hx - 0.5, hy - r - 2.6, z0 + 0.3), (hx + 0.5, hy + r + 2.6, z1 - 0.3), "wood_dark", rot=(c, "z", ang))
        wheel.box((hx - r - 2.6, hy - 0.5, z0 + 0.3), (hx + r + 2.6, hy + 0.5, z1 - 0.3), "wood_dark", rot=(c, "z", ang))
        for sx, sy in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            cx, cy = hx + sx * (r + 2.2), hy + sy * (r + 2.2)
            wheel.box((cx - 0.65, cy - 0.65, z0 + 0.15), (cx + 0.65, cy + 0.65, z1 - 0.15), "iron", rot=(c, "z", ang))
    wheel.box((hx - 1.8, hy - 1.8, z0 - 0.2), (hx + 1.8, hy + 1.8, z1 + 0.3), "iron")
    return stand, head, wheel


def scaled_elements(elements, k, dy=0.0, about=(8.0, 0.0, 8.0)):
    """The elements moved up by dy then scaled by k about a point (an item model that shows more than one block)."""
    import copy
    out = []
    for e in elements:
        e = copy.deepcopy(e)
        for key in ("from", "to"):
            e[key] = [round(about[i] + (e[key][i] + (dy if i == 1 else 0.0) - about[i]) * k, 3) for i in range(3)]
        if "rotation" in e:
            o = e["rotation"]["origin"]
            e["rotation"]["origin"] = [round(about[i] + (o[i] + (dy if i == 1 else 0.0) - about[i]) * k, 3) for i in range(3)]
        out.append(e)
    return out


def wheel_models():
    """Ship's wheel on a tall pedestal: two blocks high so a standing helmsman holds the upper spokes at chest height."""
    names = [x[0] for x in WHEEL_MATS]
    stand = JModel("thieves_tides:block/ship_wheel", names)
    hx, hy, hz = WHEEL_HUB
    stand.box((4.0, 0, 5.5), (12.0, 1.4, 14.5), "wood_dark")                  # foot
    stand.box((5.2, 1.4, 6.5), (10.8, 3.0, 13.5), "wood")
    stand.box((6.2, 3.0, 7.5), (9.8, 15.0, 12.5), "wood")                      # post
    stand.box((5.8, 7.0, 7.1), (10.2, 8.2, 12.9), "wood_dark")                 # mouldings
    stand.box((5.8, 13.0, 7.1), (10.2, 14.2, 12.9), "wood_dark")
    stand.box((5.4, 15.0, 4.0), (10.6, 22.0, 13.0), "wood")                    # head of the pedestal (drum)
    stand.box((5.0, 21.4, 3.6), (11.0, 22.6, 13.4), "wood_dark")
    stand.box((7.3, hy - 0.7, 1.6), (8.7, hy + 0.7, 4.0), "iron")             # axle
    wheel = JModel("thieves_tides:block/ship_wheel", names)
    c = [hx, hy, hz]
    r = 5.6
    seg = 4.8
    z0, z1 = hz - 0.7, hz + 0.7
    for ang in (0, 45):
        wheel.box((hx - seg / 2, hy + r - 0.6, z0), (hx + seg / 2, hy + r + 0.6, z1), "wood", rot=(c, "z", ang))
        wheel.box((hx - seg / 2, hy - r - 0.6, z0), (hx + seg / 2, hy - r + 0.6, z1), "wood", rot=(c, "z", ang))
        wheel.box((hx + r - 0.6, hy - seg / 2, z0), (hx + r + 0.6, hy + seg / 2, z1), "wood", rot=(c, "z", ang))
        wheel.box((hx - r - 0.6, hy - seg / 2, z0), (hx - r + 0.6, hy + seg / 2, z1), "wood", rot=(c, "z", ang))
        wheel.box((hx - 0.45, hy - r - 2.6, z0 + 0.25), (hx + 0.45, hy + r + 2.6, z1 - 0.25), "wood_dark", rot=(c, "z", ang))   # spokes + handles
        wheel.box((hx - r - 2.6, hy - 0.45, z0 + 0.25), (hx + r + 2.6, hy + 0.45, z1 - 0.25), "wood_dark", rot=(c, "z", ang))
    wheel.box((hx - 1.3, hy - 1.3, z0 - 0.3), (hx + 1.3, hy + 1.3, z1 + 0.3), "brass")      # hub
    wheel.box((hx - 0.4, hy + r + 1.6, z0 + 0.1), (hx + 0.4, hy + r + 2.7, z1 - 0.1), "brass")   # king spoke mark
    return stand, wheel


def main():
    prev = []
    # ---------------- sprites
    sprites = {
        "flintlock_pistol": flintlock_sprite(False),
        "musket": flintlock_sprite(True),
        "rum": rum_sprite(),
        "cannonball": cannonball_sprite(),
        "captain_medallion": medallion_sprite(),
        "wanted_poster": paper_sprite("poster"),
        "navy_contract": paper_sprite("contract"),
        "logbook": logbook_sprite(),
    }
    d1, d2, d3 = doubloon_sprites()
    sprites.update({"doubloon": d1, "doubloon_few": d2, "doubloon_pile": d3})
    for name, img in sprites.items():
        save(img, "item", name + ".png")
        prev.append(img)
    # ---------------- flat models (sabers: tools/make_sabers.py)
    for name in ("cannonball", "captain_medallion", "wanted_poster", "navy_contract"):
        write_model(name, {"parent": "minecraft:item/generated", "textures": {"layer0": "thieves_tides:item/" + name}})
    write_model("doubloon", {"parent": "minecraft:item/generated", "textures": {"layer0": "thieves_tides:item/doubloon"},
                             "overrides": [{"predicate": {"thieves_tides:count": 0.12}, "model": "thieves_tides:item/doubloon_few"},
                                           {"predicate": {"thieves_tides:count": 0.5}, "model": "thieves_tides:item/doubloon_pile"}]})
    for n in ("doubloon_few", "doubloon_pile"):
        write_model(n, {"parent": "minecraft:item/generated", "textures": {"layer0": "thieves_tides:item/" + n}})
    # ---------------- 3D items
    gun_tex = material_texture(GUN_MATS, 5)
    save(gun_tex, "item", "flintlock_3d.png")
    gp = gunpose.guns()
    gunpose.java(gp, os.path.join(ROOT, "src/main/java/dev/thievestides/client/GunPoses.java"))
    fm = flintlock_model()
    pdisp = hand_display((8, 5.2, 13.2), 0.65)
    pdisp["firstperson_righthand"] = pdisp["firstperson_lefthand"] = gp["flintlock_pistol"]["first"]
    fmodel = fm.model(pdisp)
    separate("flintlock_pistol", "flintlock_pistol", fmodel)
    mm = musket_model()
    mdisp = {"thirdperson_righthand": gp["musket"]["third"], "thirdperson_lefthand": gp["musket"]["third"],
             "firstperson_righthand": gp["musket"]["first"], "firstperson_lefthand": gp["musket"]["first"]}
    mmodel = mm.model(mdisp)
    separate("musket", "musket", mmodel)
    rum_tex = material_texture(RUM_MATS, 9)
    save(rum_tex, "item", "rum_3d.png")
    rm = rum_model()
    rdisp = {"thirdperson_righthand": gp["rum"]["third"], "thirdperson_lefthand": gp["rum"]["third"],
             "firstperson_righthand": gp["rum"]["first"], "firstperson_lefthand": gp["rum"]["first"]}
    rmodel = rm.model(rdisp)
    separate("rum", "rum", rmodel)
    book_tex = material_texture(BOOK_MATS, 41)
    save(book_tex, "item", "logbook_3d.png")
    # checked with posekit: held upright at the side, cover out (3rd person); spine and cover in the lower right (1st)
    bdisp = {"thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
             "firstperson_righthand": {"rotation": [-15, 20, 8], "translation": [0.5, 3.0, -3.0], "scale": [0.5, 0.5, 0.5]},
             "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]}}
    separate("logbook", "logbook", logbook_model().model(bdisp))
    epic_fight_skins()
    # ---------------- blocks
    can_tex = material_texture(CANNON_MATS, 21)
    save(can_tex, "block", "cannon.png")
    carriage, barrel, cy = cannon_models()
    block_display = {
        "gui": {"rotation": [30, 225, 0], "translation": [-1.5, -1.0, 0], "scale": [0.42, 0.42, 0.42]},
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
        "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.4, 0.4, 0.4]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3, 0.3, 0.3]},
        "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]},
        "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]},
    }
    write_model("cannon_carriage", carriage.model(extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"}), "block")
    write_model("cannon_barrel", barrel.model(extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"}), "block")
    full = JModel("thieves_tides:block/cannon", [x[0] for x in CANNON_MATS])
    full.elements = carriage.elements + barrel.elements
    write_model("cannon_full", full.model(extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"}), "block")
    write_model("pirate_cannon", full.model(block_display, extra={"parent": "minecraft:block/block"}))
    write_model("empty", {"textures": {"particle": "thieves_tides:block/cannon"}, "elements": []}, "block")
    write_model("ship_wheel_empty", {"textures": {"particle": "thieves_tides:block/ship_wheel"}, "elements": []}, "block")
    for old in ("cannon_base",):
        op = os.path.join(ASSETS, "models", "block", old + ".json")
        if os.path.exists(op):
            os.remove(op)
    wheel_tex = material_texture(WHEEL_MATS, 33)
    save(wheel_tex, "block", "ship_wheel.png")
    stand, wheel = wheel_models()
    write_model("ship_wheel_stand", stand.model(extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"}), "block")
    write_model("ship_wheel_wheel", wheel.model(extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"}), "block")
    wfull = JModel("thieves_tides:block/ship_wheel", [x[0] for x in WHEEL_MATS])
    wfull.elements = stand.elements + wheel.elements
    wdisp = dict(block_display)
    wdisp["gui"] = {"rotation": [20, 205, 0], "translation": [0, -3.5, 0], "scale": [0.45, 0.45, 0.45]}
    write_model("ship_wheel", wfull.model(wdisp, extra={"parent": "minecraft:block/block"}))
    # blockstates: the head of the cannon draws the whole gun (the tail block is only collision);
    # barrel=false -> drawn aimed by the block entity renderer. The wheel's lower half draws the whole wheel.
    rots = {"north": 0, "east": 90, "south": 180, "west": 270}
    cannon_state = {"variants": {}}
    wheel_state = {"multipart": []}
    for facing, y in rots.items():
        for barrel_v in ("true", "false"):
            for part in ("head", "foot"):
                model = "thieves_tides:block/cannon_full" if part == "head" and barrel_v == "true" else "thieves_tides:block/empty"
                cannon_state["variants"]["barrel=%s,facing=%s,part=%s" % (barrel_v, facing, part)] = {"model": model, "y": y}
        wheel_state["multipart"].append({"when": {"facing": facing, "half": "lower"}, "apply": {"model": "thieves_tides:block/ship_wheel_stand", "y": y}})
        wheel_state["multipart"].append({"when": {"facing": facing, "half": "lower"}, "apply": {"model": "thieves_tides:block/ship_wheel_wheel", "y": y}})
    wheel_state["multipart"].append({"when": {"half": "upper"}, "apply": {"model": "thieves_tides:block/ship_wheel_empty"}})
    lwheel_tex = material_texture(LORD_WHEEL_MATS, 34)
    save(lwheel_tex, "block", "lord_wheel.png")
    lstand, lhead, lwheel = lord_wheel_models()
    cut = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout"}
    write_model("lord_wheel_stand", lstand.model(extra=cut), "block")
    write_model("lord_wheel_head", lhead.model(extra=cut), "block")
    write_model("lord_wheel_wheel", lwheel.model(extra=cut), "block")
    for old in ("lord_wheel_empty",):
        op = os.path.join(ASSETS, "models", "block", old + ".json")
        if os.path.exists(op):
            os.remove(op)
    lfull = JModel("thieves_tides:block/lord_wheel", [x[0] for x in LORD_WHEEL_MATS])
    lfull.elements = scaled_elements(lstand.elements, 0.66) + scaled_elements(lhead.elements + lwheel.elements, 0.66, dy=16.0)
    ldisp = dict(block_display)
    ldisp["gui"] = {"rotation": [20, 205, 0], "translation": [0, -2.5, 0], "scale": [0.6, 0.6, 0.6]}
    write_model("lord_wheel", lfull.model(ldisp, extra={"parent": "minecraft:block/block"}))
    lord_state = {"multipart": []}
    for facing, y in rots.items():
        lord_state["multipart"].append({"when": {"facing": facing, "half": "lower"}, "apply": {"model": "thieves_tides:block/lord_wheel_stand", "y": y}})
        lord_state["multipart"].append({"when": {"facing": facing, "half": "upper"}, "apply": {"model": "thieves_tides:block/lord_wheel_head", "y": y}})
        lord_state["multipart"].append({"when": {"facing": facing, "half": "upper"}, "apply": {"model": "thieves_tides:block/lord_wheel_wheel", "y": y}})
    for name, st in (("pirate_cannon", cannon_state), ("ship_wheel", wheel_state), ("lord_wheel", lord_state)):
        with open(os.path.join(ASSETS, "blockstates", name + ".json"), "w") as f:
            json.dump(st, f, indent=1)
    old = os.path.join(ASSETS, "models", "block", "pirate_cannon.json")
    if os.path.exists(old):
        os.remove(old)
    if PREV:
        sheet(prev, os.path.join(PREV, "items.png"), k=6, cols=7)
        preview_model(fmodel, gun_tex, os.path.join(PREV, "flintlock3d.png"), scale=16, center=(8, 8, 8))
        preview_model(mmodel, gun_tex, os.path.join(PREV, "musket3d.png"), scale=8, center=(8, 8, 4))
        preview_model(rmodel, rum_tex, os.path.join(PREV, "rum3d.png"), scale=18, center=(8, 6.5, 8))
        preview_model(full.model(), can_tex, os.path.join(PREV, "cannon3d.png"), scale=7, center=(8, 8, 14), yaw=215)
        preview_model(wfull.model(), wheel_tex, os.path.join(PREV, "wheel3d.png"), scale=8, center=(8, 13, 8), yaw=200)
    print("items ok")


if __name__ == "__main__":
    main()
