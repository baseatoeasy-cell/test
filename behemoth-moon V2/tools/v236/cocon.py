"""v2.36.0 - the threads of Ysmera's cocoon (64 x 128, tiles sideways): the weave, and the veins that glow in it."""
import os
import numpy as np
from PIL import Image
H = os.path.dirname(os.path.abspath(__file__)); T = os.path.join(H, "..", "..", "src/main/resources/assets/behemothmoon/textures/entity/"); r = np.random.default_rng(236); W, N = 64, 128
Y, X = np.mgrid[0:N, 0:W]; web = np.zeros((N, W)); vein = np.zeros((N, W))
for k in range(26):   # threads that wind round it, some up, some down
    s = r.choice([-1, 1]) * r.uniform(.25, 1.1); x0 = r.uniform(0, W); a = r.uniform(2, 6); f = r.integers(1, 4); w = r.uniform(.5, 1.25); d = np.abs((X - x0 - s * Y - a * np.sin(2 * np.pi * f * Y / N + k)) % W); d = np.minimum(d, W - d); web = np.maximum(web, np.clip(1.6 - d / w, 0, 1) * r.uniform(.55, 1))
    if k % 5 == 0: vein = np.maximum(vein, np.clip(1.5 - d / .62, 0, 1))
n = r.random((N, W)); base = .34 + .10 * n; v = np.clip(base + .52 * web, 0, 1); q = (v * 9).round() / 9
rgb = np.stack([28 + 176 * q ** 1.25, 2 + 22 * q ** 2.2, 10 + 30 * q ** 1.9], -1); al = np.clip(168 + 87 * web, 0, 255); Image.fromarray(np.dstack([rgb, al]).astype("uint8"), "RGBA").save(T + "cocon_sang.png")
g = np.dstack([np.full((N, W), 255), 46 + 60 * vein, 58 + 30 * vein, 255 * np.where(vein > .35, vein, 0)]); g[:4, :4] = (255, 40, 52, 255); Image.fromarray(g.astype("uint8"), "RGBA").save(T + "cocon_sang_lueur.png")
