"""
Behemoon's sky (v2.9.0): the textures the mod draws it with (client/BehemoonSky.java). White or soft shapes, tinted
by the mod for each land; everything glows (additive), so shaders bloom it.

  sun.png            a sun: a bright core, its corona and faint rays
  halo.png           the wide glow of the air around a sun
  star.png           a star: a soft point with small spikes
  line.png           a faint line (the constellations' links)
  streak.png         a shooting star's trail
  nebula.png         the band of the galaxy: clouds of turquoise, violet and red, dark dust lanes, clusters of stars
  galaxy.png         a far spiral galaxy
  world.png / disc.png   the world you came from, hanging in the sky (lit part; and the disc that hides the stars)
  moon_kaelun.png    the three moons, 8 phases each (4 x 2): Kaelun the grey-violet, Ilun the turquoise, Vesh the red
  moon_ilun.png
  moon_vesh.png

    python tools/make_behemoon_sky.py
"""
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "behemothmoon", "textures",
                   "environment", "behemoon")


def save(rgba, name):
    os.makedirs(OUT, exist_ok=True)
    Image.fromarray(np.clip(rgba * 255.0, 0, 255).astype(np.uint8), "RGBA").save(os.path.join(OUT, name + ".png"))


def grid(n, m=None):
    m = m or n
    y, x = np.mgrid[0:n, 0:m]
    return (x + 0.5) / m * 2 - 1, (y + 0.5) / n * 2 - 1


def periodic_noise(h, w, cells_x, cells_y, seed):
    """Value noise that wraps around horizontally."""
    rng = np.random.default_rng(seed)
    g = rng.random((cells_y + 2, cells_x))
    y, x = np.mgrid[0:h, 0:w]
    fx, fy = x / w * cells_x, y / h * cells_y
    x0, y0 = fx.astype(int), fy.astype(int)
    tx, ty = fx - x0, fy - y0
    tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
    x1 = (x0 + 1) % cells_x
    a = g[y0, x0 % cells_x] * (1 - tx) + g[y0, x1] * tx
    b = g[y0 + 1, x0 % cells_x] * (1 - tx) + g[y0 + 1, x1] * tx
    return a * (1 - ty) + b * ty


def fbm(h, w, base, seed, octaves=5):
    total, amp, norm = 0.0, 1.0, 0.0
    for o in range(octaves):
        total = total + periodic_noise(h, w, base * 2 ** o, max(2, base * 2 ** o * h // w), seed + o) * amp
        norm += amp
        amp *= 0.55
    return total / norm


def white(alpha):
    out = np.ones(alpha.shape + (4,))
    out[..., 3] = np.clip(alpha, 0, 1)
    return out


# ------------------------------------------------------------------ light

def sun():
    x, y = grid(128)
    r = np.sqrt(x * x + y * y)
    core = np.clip((0.2 - r) / 0.02, 0, 1)
    corona = np.exp(-np.maximum(r - 0.18, 0) * 9.0) * 0.75
    angle = np.arctan2(y, x)
    rays = (np.cos(angle * 6) * 0.5 + 0.5) ** 6 * np.exp(-r * 3.2) * 0.35 + (np.cos(angle * 11 + 1) * 0.5 + 0.5) ** 10 * np.exp(-r * 4) * 0.2
    alpha = np.maximum(core, corona + rays) * np.clip((1 - r) / 0.12, 0, 1)
    img = white(alpha)
    img[..., 2] = np.clip(0.9 + core * 0.1, 0, 1)
    return img


def halo():
    x, y = grid(64)
    r = np.sqrt(x * x + y * y)
    return white(np.exp(-r * r * 4.5) * np.clip((1 - r) / 0.2, 0, 1))


def star():
    x, y = grid(32)
    r = np.sqrt(x * x + y * y)
    alpha = np.exp(-r * r * 30) + np.exp(-r * r * 6) * 0.25
    alpha += (np.exp(-(x * x) * 900) * np.exp(-y * y * 9) + np.exp(-(y * y) * 900) * np.exp(-x * x * 9)) * 0.35
    return white(alpha * np.clip((1 - r) / 0.15, 0, 1))


def line():
    _, y = grid(8, 32)
    return white(np.exp(-y * y * 6) * np.ones_like(y))


def streak():
    x, y = grid(8, 128)
    along = (x + 1) / 2  # 0 at the tail, 1 at the head
    return white(np.exp(-y * y * 8) * along ** 2.2)


# ------------------------------------------------------------------ the galaxy

def nebula():
    h, w = 256, 1024
    v = (np.mgrid[0:h, 0:w][0] + 0.5) / h * 2 - 1
    clouds = fbm(h, w, 6, 301)
    fine = fbm(h, w, 24, 311, 4)
    hue = fbm(h, w, 3, 321, 3)
    wobble = (periodic_noise(h, w, 5, 2, 331) - 0.5) * 0.5
    profile = np.exp(-((v - wobble) ** 2) * 5.5)
    density = np.clip(profile * (clouds * 1.4 - 0.25) + profile ** 3 * 0.25, 0, 1)
    dust = np.clip((fbm(h, w, 10, 341, 4) - 0.52) * 4, 0, 1) * np.exp(-((v - wobble) ** 2) * 22)
    density *= 1 - dust * 0.85
    turquoise, violet, red, gold = np.array([0.35, 0.95, 0.88]), np.array([0.62, 0.38, 1.0]), np.array([1.0, 0.32, 0.30]), np.array([1.0, 0.85, 0.6])
    t = hue[..., None]
    colour = np.where(t < 0.5, turquoise * (1 - t * 2) + violet * (t * 2), violet * (2 - t * 2) + red * (t * 2 - 1))
    colour = colour * 0.75 + gold * 0.25 * (fine[..., None] ** 3)
    alpha = density * (0.55 + fine * 0.6)
    rng = np.random.default_rng(351)
    stars = np.zeros((h, w))
    for _ in range(9000):
        x, y = rng.integers(0, w), int(np.clip(rng.normal(h / 2, h / 6), 0, h - 1))
        stars[y, x] = max(stars[y, x], rng.random() ** 3)
    img = np.concatenate([np.clip(colour + stars[..., None], 0, 1), np.clip(alpha + stars * profile, 0, 1)[..., None]], axis=2)
    return img


def galaxy():
    x, y = grid(128)
    r = np.sqrt(x * x + y * y) + 1e-6
    a = np.arctan2(y * 1.8, x)  # seen at a slant
    rr = np.sqrt(x * x + (y * 1.8) ** 2)
    arms = (np.cos(2 * a - np.log(rr + 0.02) * 4.2) * 0.5 + 0.5) ** 3
    alpha = np.exp(-rr * 3.5) * (0.35 + arms * 0.9) + np.exp(-rr * rr * 60) * 0.9
    alpha *= np.clip((1 - r) / 0.2, 0, 1)
    img = white(np.clip(alpha, 0, 1))
    img[..., 0] = np.clip(0.8 + np.exp(-rr * 6) * 0.2, 0, 1)
    img[..., 1] = np.clip(0.82 + arms * 0.1, 0, 1)
    return img


# ------------------------------------------------------------------ worlds

def sphere(n):
    x, y = grid(n)
    r2 = x * x + y * y
    inside = r2 <= 1.0
    z = np.sqrt(np.clip(1 - r2, 0, 1))
    return x, y, z, inside, np.sqrt(r2)


def world():
    n = 256
    x, y, z, inside, r = sphere(n)
    # rotate the globe a little and read the noise on it
    lon = np.arctan2(x, z)
    lat = np.arcsin(np.clip(-y, -1, 1))
    u = ((lon / np.pi + 1) / 2 * 512).astype(int) % 512
    vv = ((lat / np.pi + 0.5) * 255).astype(int).clip(0, 255)
    land = fbm(256, 512, 4, 401)[vv, u]
    clouds = fbm(256, 512, 8, 411)[vv, u]
    ocean = np.array([0.10, 0.28, 0.62])
    shallow = np.array([0.18, 0.50, 0.75])
    green = np.array([0.24, 0.52, 0.22])
    brown = np.array([0.46, 0.44, 0.30])
    snow = np.array([0.95, 0.97, 1.0])
    colour = np.where((land > 0.6)[..., None], np.where((land > 0.72)[..., None], brown, green), np.where((land > 0.55)[..., None], shallow, ocean))
    colour = np.where((np.abs(lat) > 1.2)[..., None], snow, colour)
    cl = np.clip((clouds - 0.55) * 3.5, 0, 0.85)[..., None]
    colour = colour * (1 - cl) + cl
    light = np.array([-0.62, -0.28, 0.73])
    light /= np.linalg.norm(light)
    lit = np.clip((x * light[0] + y * light[1] + z * light[2]) * 3.0 + 0.15, 0, 1)
    rim = np.clip((r - 0.86) / 0.14, 0, 1) ** 2 * inside
    colour = colour * lit[..., None] + np.array([0.45, 0.7, 1.0]) * (rim * (0.4 + lit * 0.6))[..., None]
    alpha = inside * np.clip(lit + rim * 0.7, 0, 1)
    # the thin air around it
    glow = np.clip(1 - (r - 1.0) / 0.03, 0, 1) * (r > 1.0) * 0.5
    alpha = np.maximum(alpha, glow * np.clip((x * light[0] + y * light[1]) * 2 + 0.6, 0, 1))
    colour = np.where((r > 1.0)[..., None], np.array([0.5, 0.75, 1.0]), colour)
    # leave a margin so the air is not cut
    return np.concatenate([np.clip(colour, 0, 1), alpha[..., None]], axis=2)


def disc():
    x, y = grid(128)
    r = np.sqrt(x * x + y * y)
    img = np.zeros((128, 128, 4))
    img[..., 3] = np.clip((1 - r) / 0.02, 0, 1)
    return img


def moon(seed, dark, light, craters, crack=None, streaks=None):
    n = 128
    x, y, z, inside, r = sphere(n)
    rng = np.random.default_rng(seed)
    base = fbm(128, 128, 3, seed, 4)
    tone = np.clip(base * 1.3 - 0.15, 0, 1)
    colour = np.array(dark) * (1 - tone[..., None]) + np.array(light) * tone[..., None]
    for _ in range(craters):
        cx, cy, cr = rng.uniform(-0.8, 0.8), rng.uniform(-0.8, 0.8), rng.uniform(0.04, 0.2)
        d = np.sqrt((x - cx) ** 2 + (y - cy) ** 2)
        colour[d < cr] *= 0.9
        ring = (d >= cr) & (d < cr * 1.2)
        colour[ring] = colour[ring] * 0.9 + 0.08
    if streaks:
        s = np.clip((fbm(128, 128, 12, seed + 7, 3) - 0.6) * 4, 0, 1)
        colour = colour * (1 - s[..., None] * 0.5) + np.array(streaks) * s[..., None] * 0.5
    if crack:
        c = fbm(128, 128, 8, seed + 9, 3)
        lines = np.clip(1 - np.abs(c - 0.5) / 0.02, 0, 1)
        colour = colour * (1 - lines[..., None]) + np.array(crack) * lines[..., None]
    sheet = np.zeros((256, 512, 4))
    for phase in range(8):
        theta = phase / 8 * 2 * np.pi
        light_dir = np.array([np.sin(theta), 0.0, np.cos(theta)])
        lit = np.clip((x * light_dir[0] + y * light_dir[1] + z * light_dir[2]) * 5.0 + 0.1, 0, 1)
        limb = 0.75 + 0.25 * z
        frame = np.concatenate([np.clip(colour * (lit * limb)[..., None], 0, 1), (inside * lit * np.clip((1 - r) / 0.02, 0, 1))[..., None]], axis=2)
        col, row = phase % 4, phase // 4
        sheet[row * 128:(row + 1) * 128, col * 128:(col + 1) * 128] = frame
    return sheet


def main():
    save(sun(), "sun")
    save(halo(), "halo")
    save(star(), "star")
    save(line(), "line")
    save(streak(), "streak")
    save(nebula(), "nebula")
    save(galaxy(), "galaxy")
    save(world(), "world")
    save(disc(), "disc")
    save(moon(501, [0.42, 0.40, 0.50], [0.82, 0.80, 0.90], 18), "moon_kaelun")
    save(moon(511, [0.30, 0.62, 0.62], [0.82, 1.0, 0.97], 8, streaks=[0.95, 1.0, 1.0]), "moon_ilun")
    save(moon(521, [0.35, 0.05, 0.05], [0.80, 0.22, 0.16], 12, crack=[1.0, 0.55, 0.2]), "moon_vesh")
    print("Behemoon sky textures written")


if __name__ == "__main__":
    main()
