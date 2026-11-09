"""
Draws the Lunar Almanac GUI: an open book (300x196) on a 512x256 texture.

    python tools/make_gui.py

Needs numpy and Pillow. Output: src/main/resources/assets/behemothmoon/textures/gui/almanac.png
"""
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon", "textures", "gui", "almanac.png")
W, H = 300, 196
rng = np.random.default_rng(42)


def hexa(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)] + [255], dtype=float)


def main():
    img = np.zeros((256, 512, 4))
    yy, xx = np.mgrid[0:H, 0:W]

    # --- leather cover (rounded corners)
    r = 6
    inside = np.ones((H, W), bool)
    for cx, cy in [(r, r), (W - 1 - r, r), (r, H - 1 - r), (W - 1 - r, H - 1 - r)]:
        corner = ((xx < r) if cx == r else (xx > W - 1 - r)) & ((yy < r) if cy == r else (yy > H - 1 - r))
        inside &= ~(corner & (np.hypot(xx - cx, yy - cy) > r))
    leather = hexa("3d1a4d")[None, None, :] * np.ones((H, W, 1))
    grain = rng.normal(0, 6, (H, W))
    leather[..., :3] += grain[..., None]
    shade = 1.0 - 0.18 * (np.abs(xx - W / 2) / (W / 2)) ** 2
    leather[..., :3] *= shade[..., None]
    cover = np.where(inside[..., None], leather, 0)
    # outline
    edge = inside & ~(np.roll(inside, 1, 0) & np.roll(inside, -1, 0) & np.roll(inside, 1, 1) & np.roll(inside, -1, 1))
    cover[edge] = hexa("150a1c")
    # gold stitching along the border
    stitch = inside & (((xx == 3) | (xx == W - 4)) & (yy % 4 < 2) & (yy > 6) & (yy < H - 7) |
                       ((yy == 3) | (yy == H - 4)) & (xx % 4 < 2) & (xx > 6) & (xx < W - 7))
    cover[stitch] = hexa("b8902f")

    # --- pages
    def page(x0, x1, spine_right):
        p = np.zeros((H, W), bool)
        p[8:H - 9, x0:x1] = True
        base = hexa("efe4c8")
        col = base[None, None, :] * np.ones((H, W, 1))
        dist = (x1 - xx) if spine_right else (xx - x0)  # distance from the spine
        dark = np.clip(1 - dist / 22.0, 0, 1) ** 2
        col[..., :3] *= (1 - 0.22 * dark)[..., None]
        col[..., :3] += rng.normal(0, 2.2, (H, W))[..., None]
        # page edges (stacked pages) on the outer side
        outer = (xx < x0 + 3) if spine_right else (xx > x1 - 4)
        col[outer & p] *= np.array([0.9, 0.88, 0.82, 1.0])
        return p, col

    for x0, x1, right in [(10, 149, True), (151, 290, False)]:
        p, col = page(x0, x1, right)
        cover = np.where(p[..., None], col, cover)
        # thin page outline
        cover[8, x0:x1] = hexa("b9aa86")
        cover[H - 10, x0:x1] = hexa("a8987a")
        cover[8:H - 9, x0] = hexa("b9aa86")
        cover[8:H - 9, x1 - 1] = hexa("b9aa86")
    # spine gutter
    cover[6:H - 7, 149:151] = hexa("2a1036")

    # --- gold corners on the cover
    gold, gold_light, gold_dark = hexa("c9a447"), hexa("f2d27a"), hexa("7d5f1d")
    for cx, cy, sx, sy in [(1, 1, 1, 1), (W - 2, 1, -1, 1), (1, H - 2, 1, -1), (W - 2, H - 2, -1, -1)]:
        for i in range(9):
            for j in range(9 - i):
                x, y = cx + sx * i, cy + sy * j
                if 0 <= x < W and 0 <= y < H and inside[y, x]:
                    cover[y, x] = gold_light if i + j < 3 else (gold if i + j < 7 else gold_dark)

    # --- faint moon watermark at the bottom of each page
    for mx in (79, 220):
        my = 150
        d = np.hypot(xx - mx, yy - my)
        bite = np.hypot(xx - (mx + 5), yy - (my - 3))
        mark = (d < 12) & (bite > 10)
        cover[mark] = cover[mark] * np.array([0.93, 0.9, 0.95, 1.0])

    img[:H, :W] = cover
    img = np.clip(img, 0, 255).astype(np.uint8)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    Image.fromarray(img, "RGBA").save(OUT)
    print(os.path.relpath(OUT, ROOT))


if __name__ == "__main__":
    main()
