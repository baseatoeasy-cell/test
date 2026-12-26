"""v2.38.0 - real fire for the heritages (Alexandre: "the texture is too pale, it looks like a filter"): tongues of flame that dance (eight frames that
loop, four fires: the Legion's, Ysmera's ruby, Thalven's violet, Khar'Zuul's black) and the billows the dragon spits. Painted from moving noise,
then cut into flat colours, as the game's own fire.  python3 feux.py"""
import json, os
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon")
rng = np.random.default_rng(238)


def noise(w, h, py, px, off, seed):
    """Smooth noise, periodic: px cells across, py down; off moves it upwards (in cells)."""
    g = np.random.default_rng(seed).random((py, px)); y = (np.arange(h) / h * py + off) % py; x = np.arange(w) / w * px
    y0, x0 = np.floor(y).astype(int), np.floor(x).astype(int); fy, fx = y - y0, x - x0; fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a = lambda i, j: g[(y0 + i) % py][:, (x0 + j) % px]
    return (a(0, 0) * (1 - fx) + a(0, 1) * fx) * (1 - fy[:, None]) + (a(1, 0) * (1 - fx) + a(1, 1) * fx) * fy[:, None]


# from the edge to the heart
PAL = {"feu": ["6b0f0a", "b5200c", "ea4a0e", "ff8a1c", "ffc53d", "fff2b0"], "rubis": ["4a0416", "960a22", "d81838", "ff4a52", "ffae6a", "fff0c8"],
       "violet": ["26084e", "4a1690", "7a34d0", "a868f4", "d4aaff", "faf0ff"], "noir": ["070206", "16040c", "3a0612", "8c0c18", "e0202a", "ff9a78"]}
rgb = lambda h: [int(h[i:i + 2], 16) for i in (0, 2, 4)]


def cut(v, pal, lv):
    out = np.zeros(v.shape + (4,), "u1")
    for i, t in enumerate(lv): out[v > t] = rgb(pal[i]) + [255]
    return out


W, H, N = 24, 40, 8
sheet = np.zeros((H * N, W * 4, 4), "u1")
for n in range(N):
    yy, xx = np.mgrid[0:H, 0:W]; up = 1 - (yy + .5) / H; k = n / N
    sway = 0.10 * np.sin(2 * np.pi * (k + up * 0.9)) * up
    u = (xx + .5) / W - .5 - sway
    body = 1 - np.abs(u) / (0.44 * (1 - up) ** 0.62 * (0.55 + 0.45 * np.minimum(1, up * 5 + .4)) + 1e-3)
    f = 0.62 * noise(W, H, 4, 3, 4 * k, 5) + 0.38 * noise(W, H, 8, 5, 8 * k, 9)
    v = body * 0.75 + (f - 0.5) * 1.35 * (0.35 + up) + 0.22 * (1 - up) - 0.10 * up
    v[body < -0.55] = -1
    for i, p in enumerate(PAL.values()): sheet[n * H:(n + 1) * H, i * W:(i + 1) * W] = cut(v, p, (0.10, 0.22, 0.36, 0.52, 0.72, 0.93))
os.makedirs(f"{A}/textures/heritage", exist_ok=True); Image.fromarray(sheet).save(f"{A}/textures/heritage/flammes.png")

# the billows: a ball of white fire that swells, tears, reddens, and ends in smoke
S, M = 32, 10
for n in range(M):
    k = n / (M - 1); yy, xx = np.mgrid[0:S, 0:S]; r = np.hypot(xx + .5 - S / 2, yy + .5 - S / 2) / (S / 2)
    f = 0.6 * noise(S, S, 4, 4, 0.9 * k, 21) + 0.4 * noise(S, S, 8, 8, 1.7 * k, 22)
    v = (0.52 + 0.30 * min(1, k * 3)) - r + (f - 0.5) * (0.35 + 0.95 * k); v[r > 0.94] = -1
    heat = v * (1.55 - 1.25 * k) + 0.30 * (1 - k)
    o = np.zeros((S, S, 4), "u1"); on = v > 0.04 + 0.22 * max(0, k - 0.6)
    pal = ["2a1512", "5c1a10", "a4200c", "e4480e", "ff8a1c", "ffc53d", "fff2b0", "ffffff"]
    for c, t in zip(pal, (-9, 0.10, 0.20, 0.32, 0.46, 0.64, 0.84, 1.06)): o[on & (heat > t)] = rgb(c) + [255]
    if k > 0.75: o[..., 3] = (o[..., 3] * (1 - (k - 0.75) * 2.2)).astype("u1")
    Image.fromarray(o).save(f"{A}/textures/particle/brasier_{n}.png")
json.dump({"textures": [f"behemothmoon:brasier_{n}" for n in range(M)]}, open(f"{A}/particles/brasier.json", "w"), indent=2)
if __name__ == "__main__":
    im = Image.new("RGB", (1200, 760), (205, 214, 214)); a = Image.fromarray(sheet)
    for i in range(4):
        for n in range(N): t = a.crop((i * W, n * H, (i + 1) * W, (n + 1) * H)).resize((W * 3, H * 3), 0); im.paste(t, (10 + n * 78 + (i % 2) * 600 * 0, 10 + i * 124), t)
    for n in range(M): t = Image.open(f"{A}/textures/particle/brasier_{n}.png").resize((112, 112), 0); im.paste(t, (10 + n * 116, 560), t)
    im.save("/tmp/feux.png")
