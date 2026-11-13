"""
Textures of the Selenian content (v2.5, "The Emissary"):

  blocks: selenite (raw turquoise crystal), selenian_meteorite (meteoric rock veined with turquoise light),
          polished_selenite, selenite_pillar (side + top), selenian_altar (top, side, bottom)
  items:  chronicles_of_behemoon, selenian_heart
  entity: crescent_explorer_b (+ glow): the second explorer, indigo mantle with silver stars (recoloured)
  gui:    chronicles.png: the Chronicles of Behemoon, a Selenian tome (ivory-jade binding, gold, turquoise)

    python tools/make_selenian_assets.py
"""
import colorsys
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon")
BLOCKS = os.path.join(ASSETS, "textures", "block")
ITEMS = os.path.join(ASSETS, "textures", "item")
ENTITY = os.path.join(ASSETS, "textures", "entity")
rng = np.random.default_rng(2025)


def hexa(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], dtype=float)


def save(img, folder, name):
    os.makedirs(folder, exist_ok=True)
    arr = np.clip(img, 0, 255).astype(np.uint8)
    mode = "RGBA" if arr.shape[2] == 4 else "RGB"
    Image.fromarray(arr, mode).save(os.path.join(folder, name + ".png"))


def value_noise(n, cell, seed):
    r = np.random.default_rng(seed)
    g = r.random((n // cell + 2, n // cell + 2))
    ys = np.arange(n) / cell
    y0 = ys.astype(int)
    f = ys - y0
    f = f * f * (3 - 2 * f)
    a = g[np.ix_(y0, y0)]
    b = g[np.ix_(y0, y0 + 1)]
    c = g[np.ix_(y0 + 1, y0)]
    d = g[np.ix_(y0 + 1, y0 + 1)]
    top = a + (b - a) * f[None, :]
    bot = c + (d - c) * f[None, :]
    return top + (bot - top) * f[:, None]


TEAL_DEEP, TEAL, TURQ, TURQ_LIGHT, GLINT = hexa("0b4a52"), hexa("178c8a"), hexa("35d0c2"), hexa("9af5ea"), hexa("eafffb")
GOLD_DARK, GOLD, GOLD_LIGHT = hexa("8a6416"), hexa("d9ad45"), hexa("ffe9a6")
STONE_DARK, STONE, STONE_LIGHT = hexa("6fa7a3"), hexa("a9d8d2"), hexa("d8f3ef")
ROCK_DARK, ROCK = hexa("10161e"), hexa("2c3846")


# ------------------------------------------------------------------ blocks

def selenite():
    """Raw selenite: big crystal facets in turquoise, bright edges, a few white glints."""
    n = 16
    img = np.zeros((n, n, 3))
    # facets: a few random planes, each with its own shade
    pts = rng.integers(0, n, (7, 2))
    yy, xx = np.mgrid[0:n, 0:n]
    d = np.stack([np.hypot(xx - px, yy - py) for py, px in pts])
    owner = d.argmin(0)
    second = np.sort(d, 0)[1] - d.min(0)
    shades = rng.uniform(0.0, 1.0, len(pts))
    for i, s in enumerate(shades):
        m = owner == i
        grad = (xx[m] + yy[m]) / (2 * n)
        t = np.clip(s * 0.7 + grad * 0.3, 0, 1)
        img[m] = TEAL * (1 - t[:, None]) + TURQ_LIGHT * t[:, None]
    edge = second < 0.9
    img[edge] = img[edge] * 0.5 + GLINT * 0.5
    for _ in range(5):
        x, y = rng.integers(0, n, 2)
        img[y, x] = GLINT
    return img


def meteorite():
    """Meteoric rock: near-black, pitted, veined with turquoise light."""
    n = 16
    t = 0.6 * value_noise(n, 4, 11) + 0.4 * value_noise(n, 2, 12)
    img = ROCK_DARK * (1 - t[..., None]) + ROCK * t[..., None]
    img += rng.normal(0, 4, (n, n))[..., None]
    for _ in range(4):
        x, y = rng.integers(0, n, 2)
        for _ in range(int(rng.integers(3, 7))):
            img[y % n, x % n] = TURQ if rng.random() < 0.7 else TURQ_LIGHT
            if rng.random() < 0.5:
                x += rng.choice([-1, 1])
            else:
                y += rng.choice([-1, 1])
    pits = rng.random((n, n)) < 0.05
    img[pits] *= 0.55
    return img


def polished():
    """Polished selenite: smooth pale turquoise stone, a bevelled border and a faint inner glow."""
    n = 16
    t = value_noise(n, 5, 21)
    img = STONE_DARK * (1 - t[..., None]) * 0.3 + STONE * 0.7 + STONE_LIGHT * (t[..., None] * 0.15)
    img[0, :] = STONE_LIGHT
    img[:, 0] = STONE_LIGHT
    img[-1, :] = STONE_DARK * 0.85
    img[:, -1] = STONE_DARK * 0.85
    img[1, 1:-1] = img[1, 1:-1] * 0.5 + STONE_LIGHT * 0.5
    return img


def pillar_side():
    n = 16
    img = np.zeros((n, n, 3))
    for x in range(n):
        flute = 0.5 + 0.5 * np.cos((x % 4) / 4 * 2 * np.pi)
        img[:, x] = STONE_DARK * (1 - flute) + STONE_LIGHT * flute
    img[0:2, :] = GOLD
    img[1, :] = GOLD_DARK
    img[-2:, :] = GOLD
    img[-2, :] = GOLD_LIGHT
    img += rng.normal(0, 3, (n, n))[..., None]
    return img


def pillar_top():
    n = 16
    yy, xx = np.mgrid[0:n, 0:n]
    d = np.hypot(xx - 7.5, yy - 7.5)
    img = STONE * np.ones((n, n, 1))
    img[d > 6.5] = STONE_DARK
    img[(d > 5.0) & (d <= 6.5)] = GOLD
    img[d <= 2.0] = TURQ
    img[d <= 1.0] = GLINT
    img[0, :] = STONE_DARK * 0.8
    img[:, 0] = STONE_DARK * 0.8
    return img


def altar_top():
    """The altar's face: a turquoise sun with a crescent inside, in gold, on polished selenite."""
    n = 16
    img = polished()
    yy, xx = np.mgrid[0:n, 0:n]
    d = np.hypot(xx - 7.5, yy - 7.5)
    img[(d > 5.6) & (d <= 6.6)] = GOLD
    ang = np.arctan2(yy - 7.5, xx - 7.5)
    rays = (d > 6.6) & (d <= 7.6) & (np.cos(ang * 8) > 0.6)
    img[rays] = GOLD_LIGHT
    disc = d <= 5.0
    img[disc] = TEAL_DEEP
    crescent = (d <= 4.2) & (np.hypot(xx - 9.0, yy - 6.5) > 3.4)
    img[crescent] = TURQ_LIGHT
    img[(d <= 4.2) & (d > 3.4) & crescent] = TURQ
    img[7, 5] = GLINT
    return img


def altar_side():
    n = 16
    img = polished()
    img[2, 1:-1] = GOLD
    img[n - 3, 1:-1] = GOLD
    for x in range(3, n - 3, 3):
        img[7, x] = TURQ_LIGHT
        img[8, x] = TURQ
    img[7:9, n // 2 - 1:n // 2 + 1] = GLINT
    return img


def altar_bottom():
    img = polished()
    img *= 0.85
    return img


# ------------------------------------------------------------------ items

def chronicles_icon():
    """A Selenian tome: ivory-jade cover, gold corners and spine, a turquoise sun-and-crescent on the front."""
    n = 16
    img = np.zeros((n, n, 4))
    cover = (slice(2, 15), slice(3, 14))
    img[cover] = [*hexa("d9ece6"), 255]
    img[2:15, 3] = [*GOLD_DARK, 255]
    img[2:15, 4] = [*GOLD, 255]
    img[2, 3:14] = [*GOLD, 255]
    img[14, 3:14] = [*GOLD_DARK, 255]
    img[2:15, 13] = [*hexa("9fc4bb"), 255]
    img[3:14, 14] = [*hexa("efe3c4"), 255]          # page edges
    img[15, 4:14] = [*hexa("c9b896"), 255]
    yy, xx = np.mgrid[0:n, 0:n]
    d = np.hypot(xx - 8.5, yy - 8.0)
    ring = (d <= 3.6) & (d > 2.6)
    img[ring] = [*GOLD, 255]
    disc = d <= 2.6
    img[disc] = [*TEAL, 255]
    cres = (d <= 2.6) & (np.hypot(xx - 9.6, yy - 7.4) > 1.9)
    img[cres] = [*TURQ_LIGHT, 255]
    for (y, x) in ((3, 5), (3, 12), (13, 5), (13, 12)):
        img[y, x] = [*GOLD_LIGHT, 255]
    img[1, 6:9] = [*TURQ, 255]                        # ribbon
    img[0, 7] = [*TEAL, 255]
    return img


def heart_icon():
    """The Selenian Heart: a faceted turquoise heart of light in a gold setting."""
    n = 16
    img = np.zeros((n, n, 4))
    yy, xx = np.mgrid[0:n, 0:n]
    x = (xx - 7.5) / 6.0
    y = -(yy - 7.0) / 6.0
    heart = (x ** 2 + y ** 2 - 1) ** 3 - x ** 2 * y ** 3 <= 0
    edge = heart & ~(np.roll(heart, 1, 0) & np.roll(heart, -1, 0) & np.roll(heart, 1, 1) & np.roll(heart, -1, 1))
    t = np.clip((xx + yy) / 30.0, 0, 1)
    col = TURQ_LIGHT * (1 - t[..., None]) + TEAL * t[..., None]
    img[heart, :3] = col[heart]
    img[heart, 3] = 255
    img[edge, :3] = GOLD
    inner = heart & (np.hypot(xx - 6, yy - 5.5) < 1.6)
    img[inner, :3] = GLINT
    img[13:15, 7:9] = [*GOLD_DARK, 255]
    return img


# ------------------------------------------------------------------ the second explorer

def explorer_variant():
    """Indigo mantle with silver stars: the violets of the first explorer shifted towards deep blue."""
    for suffix in ("", "_glow"):
        src = os.path.join(ENTITY, "crescent_explorer%s.png" % suffix)
        im = np.asarray(Image.open(src).convert("RGBA")).astype(float)
        out = im.copy()
        h, w = im.shape[:2]
        for y in range(h):
            for x in range(w):
                r, g, b, a = im[y, x]
                if a == 0:
                    continue
                hh, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
                if 0.68 < hh < 0.86 and s > 0.25:
                    hh = (hh - 0.09) % 1.0
                    rr, gg, bb = colorsys.hsv_to_rgb(hh, min(1.0, s * 1.05), v)
                    out[y, x, :3] = [rr * 255, gg * 255, bb * 255]
                elif s < 0.2 and v > 0.8:
                    out[y, x, :3] = [225, 232, 245]          # stars: silver
        Image.fromarray(out.astype(np.uint8), "RGBA").save(os.path.join(ENTITY, "crescent_explorer_b%s.png" % suffix))


# ------------------------------------------------------------------ the Chronicles' book

def chronicles_gui():
    """The Chronicles of Behemoon: the almanac's book, rebound by the Seleniens (ivory and jade, gold, turquoise)."""
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import make_gui as g
    g.OUT = os.path.join(ASSETS, "textures", "gui", "chronicles.png")
    g.rng = np.random.default_rng(1977)
    g.LEATHER_DARK, g.LEATHER, g.LEATHER_LIGHT = hexa("5c8f86"), hexa("9fcac0"), hexa("e6f6f0")
    g.SILVER_DARK, g.SILVER, g.SILVER_LIGHT = hexa("7a5512"), hexa("d4a63c"), hexa("fff0b0")
    g.GEM, g.GEM_LIGHT = hexa("1fb7a8"), hexa("d8fff8")
    g.RUNE = hexa("1a8f86")
    g.VELLUM, g.VELLUM_OLD, g.VELLUM_EDGE = hexa("f4efdd"), hexa("e7dcbf"), hexa("b5a27a")
    g.INK_VIOLET = hexa("2a7f7a")
    g.INK_SEPIA = hexa("8a6a3a")
    g.RIBBON_DARK, g.RIBBON, g.RIBBON_LIGHT = hexa("0b5a58"), hexa("1c9a94"), hexa("6fe0d4")
    g.main()


if __name__ == "__main__":
    save(selenite(), BLOCKS, "selenite")
    save(meteorite(), BLOCKS, "selenian_meteorite")
    save(polished(), BLOCKS, "polished_selenite")
    save(pillar_side(), BLOCKS, "selenite_pillar")
    save(pillar_top(), BLOCKS, "selenite_pillar_top")
    save(altar_top(), BLOCKS, "selenian_altar_top")
    save(altar_side(), BLOCKS, "selenian_altar_side")
    save(altar_bottom(), BLOCKS, "selenian_altar_bottom")
    save(chronicles_icon(), ITEMS, "chronicles_of_behemoon")
    save(heart_icon(), ITEMS, "selenian_heart")
    explorer_variant()
    chronicles_gui()
    print("selenian assets done")
