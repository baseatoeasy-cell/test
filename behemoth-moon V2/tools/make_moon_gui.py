"""
Draws the Moon Merchant's screen: a starry night panel (256x208) with a gold frame, on a 256x256 texture.

    python tools/make_moon_gui.py

Output: src/main/resources/assets/behemothmoon/textures/gui/moon_merchant.png
"""
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon", "textures", "gui", "moon_merchant.png")
W, H = 256, 208
rng = np.random.default_rng(7)


def hexa(h, a=255):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)] + [a], dtype=float)


def main():
    img = np.zeros((256, 256, 4))
    yy, xx = np.mgrid[0:H, 0:W]

    # rounded panel mask
    r = 7
    inside = np.ones((H, W), bool)
    for cx, cy in [(r, r), (W - 1 - r, r), (r, H - 1 - r), (W - 1 - r, H - 1 - r)]:
        corner = ((xx < r) if cx == r else (xx > W - 1 - r)) & ((yy < r) if cy == r else (yy > H - 1 - r))
        inside &= ~(corner & (np.hypot(xx - cx, yy - cy) > r))

    # night sky: deep violet at the bottom, indigo at the top, a soft glow behind the title
    t = yy / H
    top, bottom = hexa("140a2e"), hexa("2e1250")
    sky = top[None, None, :] * (1 - t[..., None]) + bottom[None, None, :] * t[..., None]
    glow = np.exp(-(((xx - W / 2) / 70.0) ** 2 + ((yy - 14) / 26.0) ** 2))
    sky[..., :3] += glow[..., None] * np.array([70, 40, 90])
    sky[..., :3] += rng.normal(0, 2.0, (H, W))[..., None]
    # stars
    stars = rng.random((H, W)) < 0.012
    bright = rng.random((H, W)) < 0.25
    sky[stars] = np.array([235, 225, 255, 255])
    sky[stars & bright] = np.array([255, 236, 170, 255])
    # a few 4-point twinkles
    for _ in range(9):
        sx, sy = rng.integers(14, W - 14), rng.integers(10, H - 10)
        if 40 < sy < 186 and 12 < sx < W - 12:
            continue  # keep them in the margins
        for d in range(-2, 3):
            a = 255 - abs(d) * 70
            sky[sy, sx + d] = np.array([255, 240, 200, 255]) * (a / 255.0) + sky[sy, sx + d] * (1 - a / 255.0)
            sky[sy + d, sx] = np.array([255, 240, 200, 255]) * (a / 255.0) + sky[sy + d, sx] * (1 - a / 255.0)

    panel = np.where(inside[..., None], sky, 0)

    # gold frame: outer dark line, gold band, inner light line
    def erode(m):
        p = np.pad(m, 1, constant_values=False)
        return m & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]

    def ring(mask_in, color):
        panel[mask_in & ~erode(mask_in)] = color

    ring(inside, hexa("0b0614"))
    shrink = inside.copy()
    for k, col in enumerate([hexa("8a5a12"), hexa("e0b24a"), hexa("ffe08a"), hexa("b07e22"), hexa("3a1d5c")]):
        shrink = erode(shrink)
        ring(shrink, col)

    # content well (where the speech, the gift and the shop are drawn)
    x0, y0, x1, y1 = 9, 46, W - 9, 178
    well = (xx >= x0) & (xx < x1) & (yy >= y0) & (yy < y1)
    calm = top[None, None, :] * 0.75 + bottom[None, None, :] * 0.25 + np.zeros((H, W, 4))
    calm[..., :3] += rng.normal(0, 1.5, (H, W))[..., None]
    faint = (rng.random((H, W)) < 0.004)
    calm[faint] = np.array([120, 105, 150, 255])
    panel[well] = calm[well] * np.array([0.8, 0.78, 0.86, 1.0])
    panel[y0, x0:x1] = hexa("6a33a8")
    panel[y1 - 1, x0:x1] = hexa("8a5bc0")
    panel[y0:y1, x0] = hexa("6a33a8")
    panel[y0:y1, x1 - 1] = hexa("6a33a8")

    # gold corner flourishes
    gold, gold_l, gold_d = hexa("d9a93a"), hexa("ffe08a"), hexa("7d5f1d")
    for cx, cy, sx, sy in [(6, 6, 1, 1), (W - 7, 6, -1, 1), (6, H - 7, 1, -1), (W - 7, H - 7, -1, -1)]:
        for i in range(7):
            for j in range(7 - i):
                x, y = cx + sx * i, cy + sy * j
                panel[y, x] = gold_l if i + j < 2 else (gold if i + j < 5 else gold_d)

    # crescent emblem at the top centre, between two gold lines
    mx, my = W // 2, 11
    d = np.hypot(xx - mx, yy - my)
    bite = np.hypot(xx - (mx + 3.5), yy - (my - 1.5))
    moon = (d < 8.5) & (bite > 7.0)
    panel[moon] = hexa("fff0b8")
    rim = moon & ~(np.roll(moon, 1, 0) & np.roll(moon, -1, 0) & np.roll(moon, 1, 1) & np.roll(moon, -1, 1))
    panel[rim] = hexa("d9a93a")
    for x in list(range(26, mx - 14)) + list(range(mx + 15, W - 26)):
        panel[11, x] = gold if (x // 2) % 2 else gold_l
    # tab rail under the header
    panel[43, 12:W - 12] = hexa("8a5a12")

    # faint moon watermark in the well
    wx, wy = W - 52, 140
    dw = np.hypot(xx - wx, yy - wy)
    bw = np.hypot(xx - (wx + 9), yy - (wy - 6))
    mark = (dw < 26) & (bw > 22) & well
    panel[mark] = panel[mark] * np.array([1.12, 1.08, 1.18, 1.0])

    img[:H, :W] = panel
    img = np.clip(img, 0, 255).astype(np.uint8)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    Image.fromarray(img, "RGBA").save(OUT)
    print(os.path.relpath(OUT, ROOT))


if __name__ == "__main__":
    main()
