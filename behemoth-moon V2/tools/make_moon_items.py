"""
v2.13.0: the items of Behemoon's three materials, drawn here at 32 x 32 (Alexandre found the kit's sprites "too
Paint"): 15 tools, 12 armour icons, the gem, the raw metals, the ingots and the nuggets.

Every sprite is built from shapes (handle, blade, head...), each shape is shaded on its own (light from the upper
left: lit rim, shaded rim, a ramp of 6 tones), outlined in its darkest tone, and gets its glowing details (gems,
runes, molten cracks) in a second mask. The masks also give the 3D model held in the hand: the glowing pixels are
drawn full-bright there (forge_data), the guards, pommels and gems stand out of the blade.

    python tools/make_moon_items.py [--preview out.png]
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "behemothmoon")
TEX = os.path.join(ROOT, "textures", "item")
MODELS = os.path.join(ROOT, "models", "item")
N = 32


def hexes(*hs):
    return [np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)], dtype=float) / 255.0 for h in hs]


# six tones, dark to light, per material and part
RAMP = {
    "selenite": hexes("#0c2f30", "#1b5d5a", "#2f948c", "#62cfc2", "#aef0e6", "#f0fffc"),
    "lunar_silver": hexes("#221b38", "#463f66", "#736c98", "#a6a1c6", "#d6d3ec", "#ffffff"),
    "sanguinite": hexes("#24060a", "#530f16", "#8a1b22", "#bd2f35", "#e75e55", "#ffc79a"),
    "heliorite": hexes("#4a3518", "#7d5c2c", "#b48e53", "#dcc08a", "#f2e2bb", "#fffaf0"),
}
ACCENT = {  # second metal (guards, bands): pearl-silver, violet, blackened iron
    "selenite": hexes("#28343c", "#4c5d68", "#7f929d", "#b4c4cc", "#dfe9ee", "#ffffff"),
    "lunar_silver": hexes("#1c0d38", "#3a1e6a", "#5e35a3", "#8a5cd6", "#b993f2", "#e9dcff"),
    "sanguinite": hexes("#0a0708", "#19121a", "#2b2129", "#433540", "#5f4d5a", "#857380"),
    "heliorite": hexes("#2a1608", "#4d2c10", "#7a4a1c", "#a8692a", "#cf8f45", "#efc07a"),
}
GRIP = {  # the handles
    "selenite": hexes("#10201f", "#1d3a37", "#2c5a54", "#3f7c73", "#5aa197", "#7cc2b6"),
    "lunar_silver": hexes("#140d22", "#271a40", "#3b2a5e", "#53407f", "#6d59a0", "#8c7ac0"),
    "sanguinite": hexes("#0b0607", "#1a0f12", "#2c1a1f", "#3f262c", "#55333a", "#6e434b"),
    "heliorite": hexes("#1e130b", "#38240f", "#553719", "#704a24", "#8c5f33", "#a87745"),
}
GLOW = {  # glowing details: base and hot
    "selenite": hexes("#3ff2e0", "#d8fff9"),
    "lunar_silver": hexes("#c79cff", "#f6eeff"),
    "sanguinite": hexes("#ff7a1c", "#ffe58a"),
    "heliorite": hexes("#ffc23a", "#fff2b8"),
}


# ------------------------------------------------------------------ canvas

class Sprite:
    def __init__(self):
        self.mask = {}        # part name -> bool array
        self.order = []       # drawing order (later parts on top)
        self.ramp = {}
        self.glow = np.zeros((N, N), dtype=bool)
        self.glow_col = np.zeros((N, N, 3))
        self.depth = {}       # part -> thickness in pixels for the 3D model
        self.extra = []       # (y, x, colour, glow) painted over the shading

    def part(self, name, ramp, depth=1.0):
        if name not in self.mask:
            self.mask[name] = np.zeros((N, N), dtype=bool)
            self.order.append(name)
            self.ramp[name] = ramp
            self.depth[name] = depth
        return name

    def poly(self, name, pts):
        img = Image.new("L", (N, N), 0)
        ImageDraw.Draw(img).polygon([(float(x), float(y)) for x, y in pts], fill=255)
        self.mask[name] |= np.asarray(img) > 127

    def line(self, name, p0, p1, width=1.0):
        """A thick line (pixel centres within width/2 of the segment)."""
        yy, xx = np.mgrid[0:N, 0:N] + 0.5
        (x0, y0), (x1, y1) = p0, p1
        dx, dy = x1 - x0, y1 - y0
        L2 = dx * dx + dy * dy
        t = np.clip(((xx - x0) * dx + (yy - y0) * dy) / max(L2, 1e-9), 0, 1)
        d = np.hypot(xx - (x0 + t * dx), yy - (y0 + t * dy))
        self.mask[name] |= d <= width / 2

    def disc(self, name, c, r):
        yy, xx = np.mgrid[0:N, 0:N] + 0.5
        self.mask[name] |= np.hypot(xx - c[0], yy - c[1]) <= r

    def cut(self, name, other):
        self.mask[name] &= ~self.mask[other]

    def px(self, x, y, part=None):
        if part:
            self.mask[part][y, x] = True

    def glow_px(self, pts, col):
        for x, y in pts:
            if 0 <= x < N and 0 <= y < N:
                self.glow[y, x] = True
                self.glow_col[y, x] = col

    # ---------------------------------------------------------- rendering

    def owner(self):
        """Which part each pixel shows (the last drawn wins), -1 for none."""
        own = np.full((N, N), -1)
        for i, name in enumerate(self.order):
            own[self.mask[name]] = i
        return own

    def render(self):
        own = self.owner()
        solid = own >= 0
        out = np.zeros((N, N, 4))
        for i, name in enumerate(self.order):
            m = own == i
            if not m.any():
                continue
            ramp = self.ramp[name]
            # light from the upper left: a pixel whose upper-left neighbour is outside its part is lit, whose
            # lower-right neighbour is outside is shaded; distance to the shaded side gives the body tone
            same = np.pad(m, 2)
            c = slice(2, -2)
            ul = ~same[1:-3, 1:-3] | ~same[1:-3, c] | ~same[c, 1:-3]
            dr = ~same[3:-1, 3:-1] | ~same[3:-1, c] | ~same[c, 3:-1]
            ul2 = ~same[:-4, :-4] | ~same[:-4, c] | ~same[c, :-4]
            dr2 = ~same[4:, 4:] | ~same[4:, c] | ~same[c, 4:]
            # a five-step bevel: bright rim, highlight, body, shade, dark rim
            tone = np.full((N, N), 3.0)
            tone[ul2] = 4.0
            tone[dr2] = 2.2
            tone[ul2 & dr2] = 3.0
            tone[ul] = 5.0
            tone[dr] = 1.4
            tone[ul & dr] = 3.4
            # a soft gradient along the item (towards the upper right: brighter)
            yy, xx = np.mgrid[0:N, 0:N]
            tone += ((xx - yy) / N) * 0.6
            tone = np.clip(np.round(tone), 1, 5).astype(int)
            for k in range(6):
                sel = m & (tone == k)
                out[sel, :3] = ramp[k]
            out[m, 3] = 1.0
        # outline: the darkest tone of the neighbouring part, around the whole silhouette
        pad = np.pad(solid, 1)
        near = pad[:-2, 1:-1] | pad[2:, 1:-1] | pad[1:-1, :-2] | pad[1:-1, 2:]
        edge = near & ~solid
        for y, x in zip(*np.nonzero(edge)):
            nb = [(y + dy, x + dx) for dy, dx in ((-1, 0), (1, 0), (0, -1), (0, 1)) if 0 <= y + dy < N and 0 <= x + dx < N and own[y + dy, x + dx] >= 0]
            o = self.order[own[nb[0]]]
            out[y, x, :3] = self.ramp[o][0]
            out[y, x, 3] = 1.0
        # seams between parts: a darker line on the lower part's side
        for i, name in enumerate(self.order):
            m = own == i
            pad = np.pad(own, 1, constant_values=-1)
            other_above = (pad[:-2, 1:-1] > i) | (pad[1:-1, 2:] > i)
            seam = m & other_above
            out[seam, :3] = out[seam, :3] * 0.72
        for (y, x, col, g) in self.extra:
            if 0 <= x < N and 0 <= y < N:
                out[y, x, :3] = col
                out[y, x, 3] = 1.0
                if g:
                    self.glow[y, x] = True
                    self.glow_col[y, x] = col
        out[self.glow, :3] = self.glow_col[self.glow]
        out[self.glow, 3] = 1.0
        self.owner_map = own
        return out

    def save(self, name):
        rgba = self.render()
        Image.fromarray((np.clip(rgba, 0, 1) * 255).astype(np.uint8), "RGBA").save(os.path.join(TEX, name + ".png"))
        return rgba


# ------------------------------------------------------------------ handles

def handle(s, m, a, b, width=2.2, bands=(), pommel=None):
    """A grip from a (bottom left) to b, a metal band at each fraction in bands, a cap of the second metal at a."""
    s.part("grip", GRIP[m], 1.0)
    s.line("grip", a, b, width)
    if bands:
        s.part("band", ACCENT[m], 1.4)
        for t in bands:
            c = (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t)
            s.line("band", (c[0] - 0.6, c[1] - 0.6), (c[0] + 0.6, c[1] + 0.6), width + 0.8)
    if pommel:
        s.part("pommel", ACCENT[m], 1.6)
        s.line("pommel", a, (a[0] + 1.2, a[1] - 1.2), width + 0.6)


def wraps(s, m, a, b, step=3):
    """The leather wrap: a darker pixel every `step` along the grip, on its lower edge (a spiral seen from the side)."""
    L = math.hypot(b[0] - a[0], b[1] - a[1])
    for k in range(1, int(L / step)):
        t = k * step / L
        x, y = a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t
        s.extra.append((int(y + 0.5), int(x + 0.5), GRIP[m][1], False))


# ------------------------------------------------------------------ the five tools

def sword(m):
    s = Sprite()
    grip_a, grip_b = (4.5, 27.5), (9.5, 22.5)
    handle(s, m, grip_a, grip_b, 2.4, pommel=True)
    s.part("pommel_gem", RAMP[m], 2.2)
    s.disc("pommel_gem", (4.2, 27.8), 1.6)
    wraps(s, m, grip_a, grip_b, 2)
    # blade: a long tapering diamond from the guard to the tip, with a fuller
    s.part("blade", RAMP[m], 1.0)
    base_l, base_r = (8.2, 19.0), (13.0, 23.8)
    tip = (28.5, 3.5)
    mid_l, mid_r = (23.0, 5.0), (27.0, 9.0)
    s.poly("blade", [base_l, mid_l, tip, mid_r, base_r])
    # cross-guard across the blade's base, with a gem at its centre
    s.part("guard", ACCENT[m], 2.0)
    s.line("guard", (6.0, 17.5), (15.0, 26.5), 2.6)
    s.line("guard", (5.0, 16.0), (6.5, 18.0), 2.0)
    s.line("guard", (14.5, 26.0), (16.5, 27.0), 2.0)
    s.part("gem", RAMP[m], 2.5)
    s.disc("gem", (10.5, 22.0), 1.2)
    g = GLOW[m]
    # glowing fuller down the blade and a glowing gem
    pts = []
    for k in range(13):
        x, y = 12 + k, 19 - k
        if s.mask["blade"][y, x]:
            pts.append((x, y))
    if m == "lunar_silver":
        pts = pts[1::2]
    s.glow_px(pts, g[0])
    s.glow_px([(10, 21), (11, 22), (10, 22), (11, 21)], g[1])
    if m == "sanguinite":  # molten cracks near the edges
        s.glow_px([(17, 13), (18, 13), (21, 9), (22, 9), (15, 17), (24, 8)], g[0])
    # a bright cutting edge on the upper side
    for k in range(16):
        x, y = 10 + k, 17 - k
        if 0 <= x < N and 0 <= y < N and s.mask["blade"][y, x] and not s.mask["blade"][y - 1, x]:
            s.extra.append((y, x, RAMP[m][5], False))
    return s


def _bezier(p0, p1, p2, t):
    return ((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0], (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1])


def pickaxe(m):
    s = Sprite()
    a, b = (4.0, 28.0), (20.5, 11.5)
    handle(s, m, a, b, 2.4, bands=(0.62,), pommel=True)
    wraps(s, m, (6, 26), (15, 17), 2)
    s.part("head", RAMP[m], 1.6)
    # an arc across the top right corner, bulging away from the shaft, tapering to two sharp points
    p0, p1, p2 = (6.0, 7.5), (27.5, 2.5), (25.5, 25.0)
    pts = []
    for t in np.linspace(0, 1, 60):
        x, y = _bezier(p0, p1, p2, t)
        w = 0.8 + 3.6 * math.sin(math.pi * t) ** 0.8
        s.disc("head", (x, y), w / 2)
        pts.append((x, y))
    s.part("socket", ACCENT[m], 2.2)
    s.disc("socket", (20.0, 11.0), 2.3)
    s.part("gem", RAMP[m], 2.6)
    s.disc("gem", (20.0, 11.0), 1.0)
    g = GLOW[m]
    s.glow_px([(19, 10), (20, 10), (19, 11), (20, 11)], g[1])
    inlay = [(int(x - 0.5), int(y + 0.5)) for x, y in pts[8:52:3]]
    s.glow_px(inlay if m != "lunar_silver" else inlay[::2], g[0])
    return s


def axe(m):
    s = Sprite()
    a, b = (5.0, 28.0), (21.5, 6.5)
    handle(s, m, a, b, 2.4, bands=(0.6,), pommel=True)
    wraps(s, m, (6, 26), (14, 16), 2)
    s.part("head", RAMP[m], 1.6)
    # a great bearded blade on the upper left of the shaft: its cutting edge curves from the top to the beard
    edge = [(9.0, 3.5), (6.0, 6.5), (4.5, 10.5), (5.0, 14.5), (7.5, 17.5)]
    s.poly("head", [(19.0, 3.0), (14.0, 2.0)] + edge + [(10.5, 18.5), (12.0, 16.0), (14.0, 12.5), (19.0, 11.0)])
    # a short spike on the back of the head
    s.poly("head", [(21.0, 6.0), (27.5, 6.5), (22.5, 10.0)])
    s.part("socket", ACCENT[m], 2.2)
    s.line("socket", (18.5, 4.5), (22.5, 10.5), 3.0)
    s.part("gem", RAMP[m], 2.6)
    s.disc("gem", (13.0, 9.0), 1.3)
    g = GLOW[m]
    s.glow_px([(12, 8), (13, 8), (12, 9), (13, 9)], g[1])
    lit = [(7, 6), (6, 7), (6, 8), (5, 9), (5, 10), (5, 11), (5, 12), (6, 13), (6, 14), (6, 15), (7, 16)]
    s.glow_px(lit if m != "lunar_silver" else lit[::2], g[0])
    return s


def shovel(m):
    s = Sprite()
    a, b = (4.0, 28.0), (18.0, 14.0)
    handle(s, m, a, b, 2.4, bands=(0.7,), pommel=True)
    wraps(s, m, (6, 26), (13, 19), 2)
    s.part("head", RAMP[m], 1.4)
    # a pointed spade
    s.poly("head", [(16.5, 13.5), (17.0, 9.0), (20.0, 5.5), (24.0, 3.5), (27.5, 4.5), (28.5, 8.0), (27.0, 12.0), (23.5, 15.0), (19.0, 16.0)])
    s.part("socket", ACCENT[m], 2.2)
    s.line("socket", (15.5, 15.5), (19.0, 12.0), 3.2)
    s.part("gem", RAMP[m], 2.4)
    s.disc("gem", (23.0, 9.0), 1.2)
    g = GLOW[m]
    s.glow_px([(22, 8), (23, 8), (22, 9), (23, 9)], g[1])
    rim = [(23, 4), (24, 4), (25, 4), (26, 5), (27, 6), (27, 7), (27, 8), (26, 10)]
    s.glow_px(rim if m != "lunar_silver" else rim[::2], g[0])
    return s


def hoe(m):
    s = Sprite()
    a, b = (4.0, 28.0), (21.5, 9.5)
    handle(s, m, a, b, 2.4, bands=(0.6,), pommel=True)
    wraps(s, m, (6, 26), (14, 18), 2)
    s.part("head", RAMP[m], 1.6)
    # a flat blade across the top of the shaft, ending in a downward hook on the left
    s.poly("head", [(24.0, 6.0), (22.5, 3.5), (9.0, 3.5), (5.5, 5.5), (5.0, 11.5), (8.0, 12.0), (8.5, 7.0), (21.5, 8.0)])
    s.part("socket", ACCENT[m], 2.2)
    s.line("socket", (20.0, 5.5), (23.5, 9.0), 3.0)
    s.part("gem", RAMP[m], 2.6)
    s.disc("gem", (21.8, 7.2), 1.0)
    g = GLOW[m]
    s.glow_px([(21, 7), (22, 7)], g[1])
    edge = [(6, y) for y in range(6, 11)] + [(x, 4) for x in range(9, 20)]
    s.glow_px(edge if m != "lunar_silver" else edge[::2], g[0])
    return s


# ------------------------------------------------------------------ armour icons

# the heliorite armour is dark slate stone with champagne shards (its icons follow it)
SHELL = {"heliorite": hexes("#141724", "#252a3a", "#3a4156", "#545d77", "#737d99", "#98a1bb")}
TRIM = {"heliorite": RAMP["heliorite"]}


def helmet(m):
    s = Sprite()
    s.part("shell", SHELL.get(m, RAMP[m]), 1.0)
    s.poly("shell", [(6, 25), (6, 12), (9, 7), (16, 5), (23, 7), (26, 12), (26, 25), (21, 25), (21, 17), (11, 17), (11, 25)])
    s.part("trim", TRIM.get(m, ACCENT[m]), 1.6)
    s.poly("trim", [(6, 13), (9, 9), (16, 7), (23, 9), (26, 13), (26, 15), (6, 15)])
    s.part("gem", RAMP[m], 2.0)
    s.disc("gem", (16, 11), 1.6)
    g = GLOW[m]
    s.glow_px([(15, 10), (16, 10), (15, 11), (16, 11)], g[1])
    s.glow_px([(x, 14) for x in range(8, 25) if x % (2 if m == "lunar_silver" else 1) == 0], g[0])
    if m == "selenite":
        s.glow_px([(8, 5), (7, 4), (24, 5), (25, 4)], g[0])
    if m == "sanguinite":
        s.extra += [(4, 7, ACCENT[m][2], False), (3, 6, ACCENT[m][3], False), (4, 25, ACCENT[m][2], False), (3, 26, ACCENT[m][3], False)]
    return s


def chestplate(m):
    s = Sprite()
    s.part("shell", SHELL.get(m, RAMP[m]), 1.0)
    s.poly("shell", [(3, 7), (11, 4), (13, 7), (19, 7), (21, 4), (29, 7), (29, 15), (25, 15), (24, 28), (8, 28), (7, 15), (3, 15)])
    s.part("trim", TRIM.get(m, ACCENT[m]), 1.6)
    s.poly("trim", [(3, 7), (11, 4), (13, 7), (13, 9), (11, 6.5), (3, 9.5)])
    s.poly("trim", [(29, 7), (21, 4), (19, 7), (19, 9), (21, 6.5), (29, 9.5)])
    s.poly("trim", [(8, 25), (24, 25), (24, 28), (8, 28)])
    s.part("gem", RAMP[m], 2.2)
    s.disc("gem", (16, 14), 2.4)
    g = GLOW[m]
    s.glow_px([(15, 13), (16, 13), (15, 14), (16, 14), (17, 14), (16, 15)], g[1])
    s.glow_px([(16, y) for y in range(17, 25, 1 if m != "lunar_silver" else 2)], g[0])
    s.glow_px([(x, 26) for x in range(10, 23, 3)], g[0])
    return s


def leggings(m):
    s = Sprite()
    s.part("shell", SHELL.get(m, RAMP[m]), 1.0)
    s.poly("shell", [(7, 5), (25, 5), (26, 28), (19, 28), (17, 13), (15, 13), (13, 28), (6, 28)])
    s.part("trim", TRIM.get(m, ACCENT[m]), 1.6)
    s.poly("trim", [(7, 5), (25, 5), (25, 9), (7, 9)])
    s.poly("trim", [(7, 17), (14, 17), (14, 20), (7, 20)])
    s.poly("trim", [(18, 17), (25, 17), (25, 20), (18, 20)])
    g = GLOW[m]
    s.glow_px([(15, 7), (16, 7)], g[1])
    s.glow_px([(10, 18), (11, 18), (21, 18), (22, 18)], g[0])
    return s


def boots(m):
    s = Sprite()
    s.part("shell", SHELL.get(m, RAMP[m]), 1.0)
    s.poly("shell", [(4, 10), (13, 10), (13, 24), (15, 26), (15, 28), (3, 28), (3, 24), (4, 22)])
    s.poly("shell", [(17, 10), (26, 10), (26, 22), (28, 24), (28, 28), (16, 28), (16, 24), (17, 22)])
    s.part("trim", TRIM.get(m, ACCENT[m]), 1.6)
    s.poly("trim", [(4, 10), (13, 10), (13, 13), (4, 13)])
    s.poly("trim", [(17, 10), (26, 10), (26, 13), (17, 13)])
    g = GLOW[m]
    s.glow_px([(x, 25) for x in range(5, 13, 2)] + [(x, 25) for x in range(18, 27, 2)], g[0])
    s.glow_px([(8, 11), (21, 11)], g[1])
    return s


# ------------------------------------------------------------------ materials

def gem_item():
    m = "selenite"
    s = Sprite()
    s.part("crystal", RAMP[m], 2.0)
    s.poly("crystal", [(16, 3), (24, 9), (24, 22), (16, 29), (8, 22), (8, 9)])
    s.part("facet", ACCENT[m] if False else RAMP[m], 2.4)
    s.poly("facet", [(16, 7), (20, 11), (20, 20), (16, 24), (12, 20), (12, 11)])
    g = GLOW[m]
    s.glow_px([(14, 10), (15, 9), (14, 11), (13, 12)], g[1])
    s.glow_px([(16, y) for y in range(12, 21)], g[0])
    return s


def ingot(m):
    s = Sprite()
    s.part("top", RAMP[m], 2.0)
    s.poly("top", [(7, 13), (21, 8), (28, 12), (14, 18)])
    s.part("front", [c * 0.85 for c in RAMP[m]], 2.0)
    s.poly("front", [(7, 13), (14, 18), (14, 24), (6, 19)])
    s.part("side", [c * 0.7 for c in RAMP[m]], 2.0)
    s.poly("side", [(14, 18), (28, 12), (28, 18), (14, 24)])
    g = GLOW[m]
    s.glow_px([(12, 13), (13, 13), (17, 11), (18, 11)] if m == "lunar_silver" else [(11, 14), (15, 13), (19, 11), (22, 10)], g[0])
    if m == "sanguinite":
        s.glow_px([(20, 17), (21, 16), (22, 16), (9, 18), (10, 19)], g[0])
    return s


def raw(m):
    s = Sprite()
    s.part("lump", RAMP[m], 2.0)
    for c, r in (((13, 17), 7.0), ((20, 13), 6.0), ((19, 21), 5.5), ((10, 11), 4.0)):
        s.disc("lump", c, r)
    g = GLOW[m]
    rng = np.random.default_rng(7 if m == "lunar_silver" else 11)
    pts = []
    while len(pts) < 9:
        x, y = int(rng.integers(6, 26)), int(rng.integers(6, 26))
        if s.mask["lump"][y, x] and s.mask["lump"][y - 1, x - 1]:
            pts.append((x, y))
    s.glow_px(pts, g[0])
    # rough stone specks
    for x, y in [(9, 15), (15, 20), (21, 10), (17, 24), (12, 9)]:
        s.extra.append((y, x, RAMP[m][1], False))
    return s


def nugget(m):
    s = Sprite()
    s.part("lump", RAMP[m], 1.6)
    for c, r in (((12, 18), 4.2), ((19, 15), 3.6), ((17, 21), 3.0)):
        s.disc("lump", c, r)
    s.glow_px([(11, 16), (18, 13)], GLOW[m][0])
    return s


TOOLS = {"sword": sword, "pickaxe": pickaxe, "axe": axe, "shovel": shovel, "hoe": hoe}
ARMOUR = {"helmet": helmet, "chestplate": chestplate, "leggings": leggings, "boots": boots}


def heliorite_shard():
    """The heliorite: a long champagne crystal, one bright facet (kit Héliorite, references/00)."""
    m = "heliorite"
    s = Sprite()
    s.part("crystal", RAMP[m], 2.0)
    s.poly("crystal", [(24.5, 3.0), (28.5, 6.0), (22.0, 17.0), (12.0, 26.5), (5.0, 29.0), (3.5, 26.5), (9.5, 17.0), (17.5, 8.0)])
    s.part("facet", [c * 1.04 for c in RAMP[m]], 2.4)
    s.poly("facet", [(23.0, 6.0), (25.0, 8.0), (17.0, 17.0), (11.0, 22.0), (9.0, 20.0), (15.0, 13.0)])
    s.glow_px([(22, 7), (21, 8), (20, 9)], GLOW[m][1])
    s.glow_px([(14, 17), (13, 18), (12, 19)], GLOW[m][0])
    return s


def lunar_coal():
    """v2.15.0: the coal of the moon - a faceted lump of night, violet-black, with little stars caught inside."""
    s = Sprite()
    night = hexes("#07050d", "#141026", "#241c40", "#3a2f63", "#5b4c8f", "#8c7cc4")
    s.part("lump", night, 2.0)
    s.poly("lump", [(9, 7), (18, 4), (26, 9), (28, 18), (23, 26), (13, 28), (5, 23), (4, 14)])
    s.part("facet", [c * 1.15 for c in night], 2.4)
    s.poly("facet", [(10, 9), (18, 6.5), (21, 12), (15, 17), (8.5, 14)])
    s.part("facet2", [c * 0.85 for c in night], 2.2)
    s.poly("facet2", [(18, 17), (25, 14), (25.5, 21), (20, 25), (15, 24)])
    star, bright = hexes("#c9b8ff", "#ffffff")
    s.glow_px([(13, 11), (21, 20), (9, 19), (24, 12), (16, 23)], star)
    s.glow_px([(17, 15), (12, 21)], bright)
    s.extra += [(10, 12, night[5], False), (11, 13, night[5], False)]
    return s


PULSE_FRAMES = 6


def pulse_band(sprite, k):
    """The pixels of the blade lit at frame k of the pulse: a band running from the guard (k = 1) to the tip (k = 6)."""
    yy, xx = np.mgrid[0:N, 0:N] + 0.5
    g, t = np.array([10.5, 21.5]), np.array([28.5, 3.5])
    axis = t - g
    proj = ((xx - g[0]) * axis[0] + (yy - g[1]) * axis[1]) / (axis @ axis)
    centre = (k - 0.5) / PULSE_FRAMES
    return sprite.mask["blade"] & (np.abs(proj - centre) < 0.14)


def sprites():
    out = {}
    for m in RAMP:
        for t, f in TOOLS.items():
            out[f"{m}_{t}"] = (f(m), True)
        for t, f in ARMOUR.items():
            out[f"{m}_{t}"] = (f(m), False)
    out["selenite"] = (gem_item(), False)   # the gem's model points to item/selenite.png
    out["heliorite"] = (heliorite_shard(), False)
    out["lunar_coal"] = (lunar_coal(), False)
    for m in ("lunar_silver", "sanguinite"):
        out[f"{m}_ingot"] = (ingot(m), False)
        out[f"raw_{m}"] = (raw(m), False)
        out[f"{m}_nugget"] = (nugget(m), False)
    return out


# ------------------------------------------------------------------ 3D models in the hand

HANDHELD = {"thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
            "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4.0, 0.5], "scale": [0.85, 0.85, 0.85]},
            "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
            "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
            "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
            "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
            "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
            "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}}
GENERATED = {"ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
             "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
             "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
             "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
             "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]},
             "gui": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [1, 1, 1]}}


def model_3d(name, sprite, rgba, held, band=None, pulse_tex=None):
    """Box elements from the sprite: one per run of pixels in a row with the same depth and glow; deeper parts (guards,
    pommels, gems) stand out on both sides, glowing pixels are full-bright. 32 px = 16 model units."""
    own = sprite.owner_map
    solid = rgba[..., 3] > 0
    depth = np.zeros((N, N))
    for y in range(N):
        for x in range(N):
            if solid[y, x]:
                depth[y, x] = sprite.depth[sprite.order[own[y, x]]] if own[y, x] >= 0 else 1.0
    tex = f"behemothmoon:item/{name}"
    elements = []
    px = 16.0 / N
    for y in range(N):
        x = 0
        while x < N:
            if not solid[y, x]:
                x += 1
                continue
            lit = band is not None and bool(band[y, x])
            d, g = depth[y, x], bool(sprite.glow[y, x]) or lit
            x1 = x
            while x1 + 1 < N and solid[y, x1 + 1] and depth[y, x1 + 1] == d and (bool(sprite.glow[y, x1 + 1]) or (band is not None and bool(band[y, x1 + 1]))) == g \
                    and (band is not None and bool(band[y, x1 + 1])) == lit:
                x1 += 1
            half = 0.5 * d * px
            fx0, fx1 = x * px, (x1 + 1) * px
            fy0, fy1 = 16 - (y + 1) * px, 16 - y * px
            u0, u1, v0, v1 = x * px, (x1 + 1) * px, y * px, (y + 1) * px
            tt = "#p" if lit else "#t"
            faces = {
                "north": {"uv": [u1, v0, u0, v1], "texture": tt},
                "south": {"uv": [u0, v0, u1, v1], "texture": tt},
                "up": {"uv": [u0, v0, u1, v0 + px * 0.5], "texture": tt},
                "down": {"uv": [u0, v1 - px * 0.5, u1, v1], "texture": tt},
                "west": {"uv": [u0, v0, u0 + px * 0.5, v1], "texture": tt},
                "east": {"uv": [u1 - px * 0.5, v0, u1, v1], "texture": tt},
            }
            el = {"from": [round(fx0, 4), round(fy0, 4), round(8 - half, 4)], "to": [round(fx1, 4), round(fy1, 4), round(8 + half, 4)],
                  "faces": faces}
            if g:
                el["forge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
            elements.append(el)
            x = x1 + 1
    textures = {"t": tex, "particle": tex}
    if pulse_tex:
        textures["p"] = pulse_tex
    return {"credit": "Behemoth Moon - tools/make_moon_items.py", "gui_light": "front", "textures": textures,
            "elements": elements, "display": HANDHELD if held else GENERATED}


def write(name, sprite, rgba, held):
    path = os.path.join(MODELS, name + ".json")
    if name == "selenite":   # the altar's block keeps its item model; the gem's points here
        path = os.path.join(MODELS, "selenite_gem.json")
    model = model_3d(name, sprite, rgba, held)
    if name == "heliorite_sword":
        # v2.14.0: after a full-strength hit, a band of light runs from the guard to the tip (6 frames, chosen by the
        # item property behemothmoon:pulse, see client/SwordPulse)
        hot = rgba.copy()
        blade = sprite.mask["blade"]
        hot[blade, :3] = np.clip(rgba[blade, :3] * 0.4 + np.array(GLOW["heliorite"][1]) * 0.6, 0, 1)
        Image.fromarray((np.clip(hot, 0, 1) * 255).astype(np.uint8), "RGBA").save(os.path.join(TEX, "heliorite_sword_pulse.png"))
        model["overrides"] = []
        for k in range(1, PULSE_FRAMES + 1):
            frame = model_3d(name, sprite, rgba, held, pulse_band(sprite, k), "behemothmoon:item/heliorite_sword_pulse")
            with open(os.path.join(MODELS, f"heliorite_sword_pulse_{k}.json"), "w") as f:
                json.dump(frame, f, separators=(",", ":"))
            model["overrides"].append({"predicate": {"behemothmoon:pulse": k / 10.0}, "model": f"behemothmoon:item/heliorite_sword_pulse_{k}"})
    with open(path, "w") as f:
        json.dump(model, f, separators=(",", ":"))


def main(preview=None):
    os.makedirs(TEX, exist_ok=True)
    sheet_items = []
    for name, (sprite, held) in sprites().items():
        rgba = sprite.save(name)
        write(name, sprite, rgba, held)
        sheet_items.append((name, rgba))
    print("moon items: %d sprites and 3D models" % len(sheet_items))
    if preview:
        S, cols = 6, 9
        rows = (len(sheet_items) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * (N * S + 8), rows * (N * S + 8)), (38, 38, 46, 255))
        for i, (name, rgba) in enumerate(sheet_items):
            im = Image.fromarray((np.clip(rgba, 0, 1) * 255).astype(np.uint8), "RGBA").resize((N * S, N * S), Image.NEAREST)
            sheet.alpha_composite(im, ((i % cols) * (N * S + 8) + 4, (i // cols) * (N * S + 8) + 4))
        sheet.save(preview)


if __name__ == "__main__":
    main(sys.argv[sys.argv.index("--preview") + 1] if "--preview" in sys.argv else None)
