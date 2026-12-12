"""v2.26.0 - the textures of Ysmera's blood magic (Graveur des sceaux, Aiguilleur de sang): a runic seal for the ground,
a ring, a glow, a spark, a beam and six glyphs. Drawn here (antialiased with cairo), written as particle sprites.

    python3 tools/vfx/blood_textures.py
"""
import json
import math
import os
import random

import cairocffi as cairo

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "behemothmoon")
TEX = os.path.join(ROOT, "textures", "particle")
PART = os.path.join(ROOT, "particles")
os.makedirs(TEX, exist_ok=True)
os.makedirs(PART, exist_ok=True)
rnd = random.Random(1906)


def surface(n):
    s = cairo.ImageSurface(cairo.FORMAT_ARGB32, n, n)
    c = cairo.Context(s)
    c.set_antialias(cairo.ANTIALIAS_BEST)
    return s, c


def glow_stroke(c, draw, width, rgba_core, rgba_glow, passes=4):
    for k in range(passes, 0, -1):
        c.set_line_width(width * (1 + k * 1.2))
        r, g, b, a = rgba_glow
        c.set_source_rgba(r, g, b, a / (k + 1))
        draw()
        c.stroke()
    c.set_line_width(width)
    c.set_source_rgba(*rgba_core)
    draw()
    c.stroke()


def glyph(c, cx, cy, s, seed):
    """A rune: strokes between the nodes of a 3x3 grid, never the same twice."""
    r = random.Random(seed)
    nodes = [(cx + (i - 1) * s, cy + (j - 1) * s * 1.3) for j in range(3) for i in range(3)]
    path = [r.randrange(9)]
    for _ in range(r.randint(3, 5)):
        path.append(r.randrange(9))

    def draw():
        c.move_to(*nodes[path[0]])
        for p in path[1:]:
            c.line_to(*nodes[p])
    return draw


def save(s, name):
    s.write_to_png(os.path.join(TEX, name + ".png"))


CORE = (1.0, 0.55, 0.35, 1.0)
GLOW = (0.95, 0.06, 0.04, 0.55)

# ---- the seal (128): two rings, a band of runes between them, an inner seven-pointed star, a core
s, c = surface(128)
cx = cy = 64
glow_stroke(c, lambda: c.arc(cx, cy, 58, 0, 2 * math.pi), 2.2, CORE, GLOW)
glow_stroke(c, lambda: c.arc(cx, cy, 47, 0, 2 * math.pi), 1.4, CORE, GLOW)
for i in range(12):
    a = i / 12 * 2 * math.pi
    gx, gy = cx + math.cos(a) * 52.5, cy + math.sin(a) * 52.5
    c.save()
    c.translate(gx, gy)
    c.rotate(a + math.pi / 2)
    glow_stroke(c, glyph(c, 0, 0, 2.3, 40 + i), 1.0, CORE, GLOW, passes=2)
    c.restore()
pts = [(cx + math.cos(-math.pi / 2 + i * 2 * math.pi / 7) * 42, cy + math.sin(-math.pi / 2 + i * 2 * math.pi / 7) * 42) for i in range(7)]


def star():
    k = 0
    c.move_to(*pts[0])
    for _ in range(7):
        k = (k + 3) % 7
        c.line_to(*pts[k])
    c.close_path()


glow_stroke(c, star, 1.3, CORE, GLOW)
glow_stroke(c, lambda: c.arc(cx, cy, 15, 0, 2 * math.pi), 1.6, CORE, GLOW)
g = cairo.RadialGradient(cx, cy, 0, cx, cy, 14)
g.add_color_stop_rgba(0, 1.0, 0.75, 0.55, 0.95)
g.add_color_stop_rgba(1, 0.9, 0.05, 0.03, 0.0)
c.set_source(g)
c.arc(cx, cy, 14, 0, 2 * math.pi)
c.fill()
save(s, "sceau_sang")

# ---- the ring (64): a bright thin circle with a soft edge, white (tinted by the particle)
s, c = surface(64)
for k, (w, a) in enumerate([(9, 0.12), (6, 0.25), (3.5, 0.55), (1.6, 1.0)]):
    c.set_line_width(w)
    c.set_source_rgba(1, 1, 1, a)
    c.arc(32, 32, 27, 0, 2 * math.pi)
    c.stroke()
save(s, "anneau")

# ---- the glow (32): a soft round light, white
s, c = surface(32)
g = cairo.RadialGradient(16, 16, 0, 16, 16, 16)
g.add_color_stop_rgba(0, 1, 1, 1, 1.0)
g.add_color_stop_rgba(0.25, 1, 1, 1, 0.75)
g.add_color_stop_rgba(0.6, 1, 1, 1, 0.2)
g.add_color_stop_rgba(1, 1, 1, 1, 0.0)
c.set_source(g)
c.paint()
save(s, "lueur")

# ---- the spark (16): a four-pointed star, white
s, c = surface(16)
for ang, ln in ((0, 7.5), (math.pi / 2, 7.5), (math.pi / 4, 4), (3 * math.pi / 4, 4)):
    c.save()
    c.translate(8, 8)
    c.rotate(ang)
    gr = cairo.LinearGradient(-ln, 0, ln, 0)
    gr.add_color_stop_rgba(0, 1, 1, 1, 0)
    gr.add_color_stop_rgba(0.5, 1, 1, 1, 1)
    gr.add_color_stop_rgba(1, 1, 1, 1, 0)
    c.set_source(gr)
    c.rectangle(-ln, -0.9, 2 * ln, 1.8)
    c.fill()
    c.restore()
save(s, "eclat")

# ---- the beam (32): across its width, dark-red edges, a white-hot core
s, c = surface(32)
gr = cairo.LinearGradient(0, 0, 32, 0)
for x, rgba in ((0.0, (0.6, 0.0, 0.0, 0.0)), (0.2, (0.85, 0.03, 0.02, 0.45)), (0.38, (1.0, 0.25, 0.15, 0.9)), (0.5, (1.0, 0.92, 0.85, 1.0)),
                (0.62, (1.0, 0.25, 0.15, 0.9)), (0.8, (0.85, 0.03, 0.02, 0.45)), (1.0, (0.6, 0.0, 0.0, 0.0))):
    gr.add_color_stop_rgba(x, *rgba)
c.set_source(gr)
c.paint()
save(s, "rayon")

# ---- six runes (32), glowing
for i in range(6):
    s, c = surface(32)
    glow_stroke(c, glyph(c, 16, 16, 7.0, 300 + i * 7), 1.8, CORE, GLOW, passes=3)
    save(s, f"rune_{i}")

SETS = {"sceau_sang": ["sceau_sang"], "anneau_sang": ["anneau"], "anneau_or": ["anneau"], "lueur_sang": ["lueur"], "eclat_sang": ["eclat"],
        "etincelle": ["eclat"], "rayon_sang": ["rayon"], "rune_sang": [f"rune_{i}" for i in range(6)]}
for name, tex in SETS.items():
    with open(os.path.join(PART, name + ".json"), "w") as f:
        json.dump({"textures": ["behemothmoon:" + t for t in tex]}, f, indent=2)
print("blood magic textures:", len(SETS), "particle sets")
