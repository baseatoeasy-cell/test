"""
The Lord's ghostly sea: a tileable 256x256 texture of thin wisps of light (domain-warped ridged noise, periodic so it
repeats without a seam), scrolled over the water round his ship by GhostSea.java.

Writes: assets/thieves_tides/textures/misc/ghost_sea.png (+ .mcmeta: smooth filtering)

    python tools/make_ghost_sea.py
"""
import json
import os

import numpy as np
from PIL import Image
from scipy.ndimage import map_coordinates

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides", "textures", "misc")
N = 256
rng = np.random.default_rng(11)
y, x = np.mgrid[0:N, 0:N] / N


def periodic(waves, fmax, slope):
    """Sum of plane waves with whole frequencies: tiles exactly."""
    a = np.zeros((N, N))
    for _ in range(waves):
        fx, fy = rng.integers(-fmax, fmax + 1, 2)
        if fx == 0 and fy == 0:
            continue
        a += np.cos(2 * np.pi * (fx * x + fy * y) + rng.uniform(0, 2 * np.pi)) / np.hypot(fx, fy) ** slope
    return a


def ridged(n):
    n = (n - n.mean()) / n.std()
    return 1 - np.abs(np.tanh(n * 0.9))


w1, w2 = periodic(60, 5, 1.0), periodic(60, 5, 1.0)
w1 /= np.abs(w1).max()
w2 /= np.abs(w2).max()
base = np.zeros((N, N))
for waves, fmax, slope, weight in [(80, 6, 1.2, 1.0), (120, 12, 1.1, 0.55)]:
    n = periodic(waves, fmax, slope)
    yy, xx = np.mgrid[0:N, 0:N].astype(float)
    n = map_coordinates(n, [yy + w2 * 14, xx + w1 * 14], order=1, mode="grid-wrap")
    base += weight * ridged(n) ** 3
base = (base - base.min()) / (base.max() - base.min())
base = 0.25 + 0.75 * base ** 1.4
g = (np.clip(base, 0, 1) * 255).astype(np.uint8)
os.makedirs(OUT, exist_ok=True)
Image.fromarray(np.dstack([g, g, g, np.full_like(g, 255)]), "RGBA").save(os.path.join(OUT, "ghost_sea.png"))
with open(os.path.join(OUT, "ghost_sea.png.mcmeta"), "w") as f:
    json.dump({"texture": {"blur": True}}, f)
print("ghost_sea.png", g.mean())
