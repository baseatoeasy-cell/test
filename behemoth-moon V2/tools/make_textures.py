"""
Generates the mod's textures (pure procedural pixel art).

    python tools/make_textures.py

Needs numpy and Pillow. Output goes to src/main/resources/...
"""
import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon", "textures")
rng = np.random.default_rng(7)


# --------------------------------------------------------------------------- moon surface
def moon_surface(size):
    """Returns (brightness[0..1], inside-mask) of a cracked, cratered moon disc, size x size."""
    yy, xx = np.mgrid[0:size, 0:size]
    c = (size - 1) / 2
    nx, ny = (xx - c) / (size / 2), (yy - c) / (size / 2)
    r = np.sqrt(nx ** 2 + ny ** 2)
    inside = r <= 0.98

    shade = 0.62 - 0.12 * r ** 2                               # limb darkening
    for cx, cy, cr, depth in [(-0.35, -0.2, 0.28, 0.22), (0.3, 0.35, 0.22, 0.18), (0.42, -0.42, 0.14, 0.15),
                              (-0.15, 0.5, 0.12, 0.12), (0.05, 0.05, 0.1, 0.1)]:
        d = np.sqrt((nx - cx) ** 2 + (ny - cy) ** 2)
        shade -= depth * (d < cr)
        shade += 0.08 * ((d >= cr) & (d < cr + 0.06))          # bright crater rims
    shade += 0.05 * rng.standard_normal((size, size))

    # Glowing cracks: jagged random walks from an off-centre "wound".
    cracks = np.zeros((size, size))
    origin = np.array([0.12, -0.08])
    for angle in np.linspace(0, 2 * math.pi, 7, endpoint=False) + rng.uniform(-0.3, 0.3, 7):
        p = origin.copy()
        heading = angle
        for _ in range(int(size * 0.9)):
            heading += rng.uniform(-0.45, 0.45)
            p += 0.9 / size * 2 * np.array([math.cos(heading), math.sin(heading)])
            if np.hypot(*p) > 0.95:
                break
            px, py = int(round(p[0] * size / 2 + c)), int(round(p[1] * size / 2 + c))
            if 0 <= px < size and 0 <= py < size:
                cracks[py, px] = 1.0
                if rng.random() < 0.08:                         # small side branches
                    bx, by = px + rng.integers(-1, 2), py + rng.integers(-1, 2)
                    if 0 <= bx < size and 0 <= by < size:
                        cracks[by, bx] = 0.8
    wound = np.sqrt((nx - origin[0]) ** 2 + (ny - origin[1]) ** 2)
    cracks = np.maximum(cracks, np.clip(1 - wound / 0.12, 0, 1))

    brightness = np.clip(np.maximum(shade, cracks), 0, 1)
    return brightness, inside, nx, ny, cracks


def moon_phases(cell=64, disc=36):
    """8 cells in a 4x2 grid like vanilla moon_phases.png. The Behemoth Moon is ALWAYS full: since the moon
    cycle can call it on any night (new moon included), every cell holds the full disc (v1.4.1)."""
    sheet = np.zeros((cell * 2, cell * 4, 4), dtype=np.float64)
    bright, inside, nx, ny, cracks = moon_surface(disc)
    rr = np.sqrt(np.clip(1 - ny ** 2, 0, 1))
    for phase in range(8):
        k = math.cos(2 * math.pi * phase / 8)
        if True:  # always full
            lit = np.ones_like(nx, dtype=bool)
        elif phase == 0:
            lit = np.ones_like(nx, dtype=bool)
        elif phase in (1, 2, 3):
            lit = nx <= k * rr
        elif phase in (5, 6, 7):
            lit = nx >= -k * rr
        else:
            lit = np.zeros_like(nx, dtype=bool)
        # The dark side keeps a faint glow and its cracks smoulder: a moon that is never fully asleep.
        value = np.where(lit, bright, 0.07 + 0.35 * cracks)
        value = np.where(inside, value, 0)
        tile = np.zeros((cell, cell, 4))
        o = (cell - disc) // 2
        # Slight warm/cold split so the tint stays scarlet in cracks, violet on the surface.
        tile[o:o + disc, o:o + disc, 0] = value
        tile[o:o + disc, o:o + disc, 1] = value * 0.92
        tile[o:o + disc, o:o + disc, 2] = value * np.where(cracks > 0.5, 0.75, 1.0)
        tile[o:o + disc, o:o + disc, 3] = inside * 1.0
        gx, gy = phase % 4, phase // 4
        sheet[gy * cell:(gy + 1) * cell, gx * cell:(gx + 1) * cell] = tile
    return Image.fromarray((np.clip(sheet, 0, 1) * 255).astype(np.uint8), "RGBA")


# --------------------------------------------------------------------------- effect icons (18x18)
def icon_behemoth():
    img = np.zeros((18, 18, 4))
    yy, xx = np.mgrid[0:18, 0:18]
    d = np.hypot(xx - 8.5, yy - 8.5)
    bite = np.hypot(xx - 12.5, yy - 6.0)
    crescent = (d <= 7.6) & (bite > 6.2)
    outline = (d <= 8.6) & ~(d <= 7.6) & (bite > 7.0) | ((bite <= 7.0) & (bite > 6.2) & (d <= 7.6))
    img[crescent] = [0.80, 0.16, 0.52, 1]
    img[crescent & (xx + yy < 13)] = [0.93, 0.35, 0.68, 1]       # highlight
    img[outline] = [0.18, 0.02, 0.14, 1]
    for x, y in [(4, 7), (5, 8), (5, 9), (6, 10), (6, 11), (7, 12), (4, 11), (3, 12)]:   # red crack
        img[y, x] = [1.0, 0.15, 0.2, 1]
    return Image.fromarray((img * 255).astype(np.uint8), "RGBA")


def icon_happy():
    img = np.zeros((18, 18, 4))
    yy, xx = np.mgrid[0:18, 0:18]
    d = np.hypot(xx - 8.5, yy - 8.5)
    ang = np.arctan2(yy - 8.5, xx - 8.5)
    rays = (d > 6.0) & (d <= 8.6) & (np.cos(8 * ang) > 0.55)
    img[rays] = [1.0, 0.72, 0.15, 1]
    img[d <= 5.2] = [1.0, 0.82, 0.25, 1]
    img[(d <= 5.2) & (xx + yy < 15)] = [1.0, 0.95, 0.55, 1]
    img[(d > 5.2) & (d <= 6.0)] = [0.75, 0.42, 0.05, 1]
    for x, y in [(6, 7), (11, 7), (6, 10), (7, 11), (8, 11), (9, 11), (10, 11), (11, 10)]:   # smile
        img[y, x] = [0.55, 0.25, 0.02, 1]
    return Image.fromarray((img * 255).astype(np.uint8), "RGBA")


# --------------------------------------------------------------------------- mod logo (mods list)
def logo(size=128):
    yy, xx = np.mgrid[0:size, 0:size] / (size - 1)
    sky = np.zeros((size, size, 4))
    sky[..., 0] = 0.10 + 0.25 * yy
    sky[..., 1] = 0.01 + 0.03 * yy
    sky[..., 2] = 0.12 + 0.10 * (1 - yy)
    sky[..., 3] = 1
    for _ in range(40):
        x, y = rng.integers(0, size, 2)
        sky[y, x, :3] = rng.uniform(0.5, 1.0)
    disc = 76
    bright, inside, _, _, cracks = moon_surface(disc)
    tint = np.array([0.85, 0.11, 0.45])
    o = (size - disc) // 2
    patch = sky[o:o + disc, o:o + disc, :3]
    moon = bright[..., None] * tint[None, None, :] * 1.15 + cracks[..., None] * np.array([0.35, 0.05, 0.1])
    # Halo
    hy, hx = np.mgrid[0:size, 0:size]
    halo = np.clip(1 - np.hypot(hx - size / 2, hy - size / 2) / (size * 0.55), 0, 1) ** 2
    sky[..., :3] += halo[..., None] * np.array([0.35, 0.03, 0.22])
    patch[inside] = np.clip(moon[inside], 0, 1)
    sky[o:o + disc, o:o + disc, :3] = patch
    return Image.fromarray((np.clip(sky, 0, 1) * 255).astype(np.uint8), "RGBA")


def save(img, *parts):
    path = os.path.join(*parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print(os.path.relpath(path, ROOT), img.size)


if __name__ == "__main__":
    save(moon_phases(), ASSETS, "environment", "behemoth_moon_phases.png")
    save(icon_behemoth(), ASSETS, "mob_effect", "behemoth_moon.png")
    save(icon_happy(), ASSETS, "mob_effect", "happy_day.png")
    save(logo(), ROOT, "src", "main", "resources", "behemothmoon_logo.png")
