"""v2.38.2 - Korvath's trident of fire, standing at the back of who wears his suit (Alexandre, 26/12: "I do not like the bands that turn about
him: pale, botched"). His own emblem, painted like the tongues of tools/v238/feux.py: flat colours, dark edge, white heart. Eight frames: the
molten metal runs up it. The outline never moves (client/HeritageAura gives it its thickness from it).

    python trident.py            -> textures/heritage/trident.png  (8 frames side by side)
"""
import math
import os

import cairocffi as cairo
import numpy as np
from PIL import Image

W, H, N = 44, 60, 8
S = 8
OUT = os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/behemothmoon/textures/heritage/trident.png")


def mask():
    s = cairo.ImageSurface(cairo.FORMAT_A8, W * S, H * S)
    c = cairo.Context(s)
    c.scale(S, S)
    c.set_source_rgba(1, 1, 1, 1)
    c.set_line_join(cairo.LINE_JOIN_MITER)

    def poly(p):
        c.move_to(*p[0])
        for q in p[1:]:
            c.line_to(*q)
        c.close_path()
        c.fill()

    m = W / 2
    poly([(m - 2.6, 13), (m + 2.6, 13), (m + 2.6, 54), (m, 59.5), (m - 2.6, 54)])  # the shaft
    poly([(m, 0.2), (m + 6.2, 13.5), (m + 2.4, 11.6), (m + 2.4, 16), (m - 2.4, 16), (m - 2.4, 11.6), (m - 6.2, 13.5)])  # the middle point
    for k in (-1, 1):  # the two others: out from the shaft, then up, and their barbs
        c.set_line_width(5.2)
        c.move_to(m, 31.5)
        c.curve_to(m + k * 9, 32, m + k * 16.5, 29, m + k * 16.6, 15)
        c.stroke()
        a = m + k * 16.6
        poly([(a + k * 1.2, 4.5), (a + k * 5.2, 17.5), (a + k * 2.2, 16), (a + k * 2.2, 19), (a - k * 2.6, 19), (a - k * 2.6, 15.4), (a - k * 5.6, 17)])
    poly([(m - 7.6, 35), (m, 29), (m + 7.6, 35), (m, 41)])  # where they meet
    poly([(m - 5.2, 47.5), (m + 5.2, 47.5), (m + 3.6, 50.5), (m - 3.6, 50.5)])
    a = np.frombuffer(s.get_data(), np.uint8).reshape(H * S, s.get_stride())[:, : W * S].astype(np.float32) / 255
    a = a.reshape(H, S, W, S).mean((1, 3)) > 0.5
    return a | a[:, ::-1]


def depth(a):
    d = np.zeros(a.shape, np.float32)
    cur = a.copy()
    while cur.any():
        d += cur
        p = np.pad(cur, 1)
        cur = cur & p[:-2, 1:-1] & p[2:, 1:-1] & p[1:-1, :-2] & p[1:-1, 2:]
    return d


FEU = [(0x5E, 0x0C, 0x0A), (0xB8, 0x22, 0x0C), (0xF0, 0x5A, 0x10), (0xFF, 0x9A, 0x1E), (0xFF, 0xD0, 0x48), (0xFF, 0xF4, 0xBE)]


def main():
    a = mask()
    d = depth(a)
    sheet = Image.new("RGBA", (W * N, H))
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    for f in range(N):
        t = f / N * 2 * math.pi
        run = np.sin(y * 0.42 + t + np.sin(x * 0.7) * 0.8) + 0.6 * np.sin(y * 0.21 + t * 2 + x * 0.33)
        heat = d + 0.55 * run + 0.35 * (1 - y / H)
        i = np.clip(np.floor(heat + 0.35), 1, 5).astype(int)
        i[d == 1] = np.where(run[d == 1] > 0.9, 1, 0)
        rgb = np.array(FEU, np.uint8)[i]
        jewel = np.abs(x - (W - 1) / 2) * 1.0 + np.abs(y - 34.5) < 3.6
        rgb[jewel] = (0xE0, 0x18, 0x28)
        rgb[np.abs(x - (W - 1) / 2) + np.abs(y - 34.0) < 1.6] = (0xFF, 0xB4, 0xA8)
        sheet.paste(Image.fromarray(np.dstack([rgb, (a * 255).astype(np.uint8)]), "RGBA"), (f * W, 0))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT)
    print(OUT, sheet.size, "solid", int(a.sum()))


if __name__ == "__main__":
    main()
