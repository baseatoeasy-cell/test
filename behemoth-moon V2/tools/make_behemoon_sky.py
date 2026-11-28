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
  world.png          the world you came from, hanging in the sky (its night side hides the stars)
  airglow.png        the glow of the air above the horizon, tinted by each land
  moon_kaelun.png    the three moons, 8 phases each (4 x 2): Kaelun the grey-violet, Ilun the turquoise, Vesh the red
  moon_ilun.png
  moon_vesh.png

    python tools/make_behemoon_sky.py
"""
import os

import numpy as np
from PIL import Image, ImageFilter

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
    """A clean disc, hot white in the middle, with a soft corona that fades to nothing (no spikes: the game and the
    shaders add their own glare)."""
    x, y = grid(128)
    r = np.sqrt(x * x + y * y)
    disc = np.clip((0.22 - r) / 0.025, 0, 1)
    corona = np.exp(-np.maximum(r - 0.2, 0) * 11.0) * 0.55 * np.clip((1 - r) / 0.25, 0, 1) ** 2
    alpha = np.maximum(disc, corona)
    img = white(alpha)
    limb = np.clip(1 - (r / 0.22) ** 2, 0, 1)
    img[..., 2] = np.clip(0.85 + 0.15 * limb + (1 - disc) * 0.15, 0, 1)
    return img


def halo():
    x, y = grid(64)
    r = np.sqrt(x * x + y * y)
    return white(np.exp(-r * r * 6.0) * np.clip((1 - r) / 0.35, 0, 1) ** 2)


def sun_glow():
    """v2.11.0, without shaders: the soft glow of the air around a sun (drawn added, tinted by the sun). A wide
    gaussian that reaches exactly nothing before the edge of the square (no ring), lightly dithered (no bands)."""
    x, y = grid(256)
    r = np.sqrt(x * x + y * y)
    g = (np.exp(-r * r * 5.0) - np.exp(-5.0)) / (1.0 - np.exp(-5.0))
    fade = np.clip((1.0 - r) / 0.3, 0, 1)
    alpha = np.clip(g, 0, 1) * fade * fade * (3 - 2 * fade)
    rng = np.random.default_rng(7)
    alpha = np.clip(alpha + (rng.random(alpha.shape) - 0.5) / 255.0, 0, 1) * (r < 1.0)
    return white(alpha)


def wash():
    """Under shaders: the alpha of the land's wash over the sky, opaque from 25 degrees up, fading to nothing at the
    horizon (v = 0 is the zenith, v = 1 the horizon)."""
    _, y = grid(128, 8)
    v = (y + 1) / 2
    elevation = (1 - v) * 90
    t = np.clip(elevation / 25.0, 0, 1)
    return white(t * t * (3 - 2 * t))


def airglow():
    """The glow of the air above the horizon (tinted by the land): strong low, fading up."""
    _, y = grid(128, 8)
    t = (1 - y) / 2  # 0 at the bottom, 1 at the top
    alpha = np.exp(-t * 3.4) * np.clip(t / 0.08, 0, 1)
    return white(alpha)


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
    window = np.sin(np.clip((v + 1) / 2, 0, 1) * np.pi) ** 2  # nothing at the edges of the band
    img = np.concatenate([np.clip(colour + stars[..., None], 0, 1), (np.clip(alpha + stars * profile, 0, 1) * window)[..., None]], axis=2)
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
    # v2.11.2: no colour under the clear pixels (a shader that does not weigh them by their opacity showed the square)
    img[..., :3] *= np.clip(img[..., 3:4] * 255.0 / 24.0, 0, 1)
    return img


# ------------------------------------------------------------------ worlds

def sphere(n):
    x, y = grid(n)
    r2 = x * x + y * y
    inside = r2 <= 1.0
    z = np.sqrt(np.clip(1 - r2, 0, 1))
    return x, y, z, inside, np.sqrt(r2)


def blur(a, radius):
    img = Image.fromarray(np.clip(a * 255, 0, 255).astype(np.uint8), "L").filter(ImageFilter.GaussianBlur(radius))
    return np.asarray(img, dtype=np.float64) / 255.0


def globe(n, seed):
    """Longitude and latitude of each pixel of a sphere seen from the front, and noise read on it."""
    x, y, z, inside, r = sphere(n)
    lon = np.arctan2(x, z)
    lat = np.arcsin(np.clip(-y, -1, 1))
    return x, y, z, inside, r, lon, lat


def sample(field, lon, lat):
    h, w = field.shape
    u = ((lon / np.pi + 1) / 2 * w).astype(int) % w
    v = ((lat / np.pi + 0.5) * (h - 1)).astype(int).clip(0, h - 1)
    return field[v, u]


def world():
    """The world you came from: oceans, green and dry lands, ice at the poles, swirling clouds, the blue of its air on
    the lit edge; the night side is dark (it hides the stars)."""
    n = 512
    x, y, z, inside, r, lon, lat = globe(n, 401)
    land = sample(fbm(256, 512, 3, 401, 6), lon, lat)
    dry = sample(fbm(256, 512, 2, 402, 4), lon, lat)
    clouds = sample(fbm(256, 512, 6, 411, 6), lon, lat)
    swirl = sample(fbm(256, 512, 14, 412, 3), lon, lat)
    sea_deep, sea_shallow = np.array([0.04, 0.16, 0.42]), np.array([0.10, 0.40, 0.66])
    green, forest = np.array([0.22, 0.48, 0.20]), np.array([0.10, 0.32, 0.14])
    desert, ice = np.array([0.72, 0.62, 0.40]), np.array([0.93, 0.96, 1.0])
    coast = 0.63
    sea_t = np.clip((land - 0.35) / (coast - 0.35), 0, 1)[..., None]
    sea = sea_deep * (1 - sea_t) + sea_shallow * sea_t
    land_t = np.clip((land - coast) / 0.25, 0, 1)[..., None]
    ground = green * (1 - land_t) + forest * land_t
    dryness = np.clip((dry - 0.5) * 3 + (1 - np.abs(lat) / 0.6) * 0.3 - 0.3, 0, 1)[..., None]
    ground = ground * (1 - dryness) + desert * dryness
    is_land = np.clip((land - coast) / 0.01, 0, 1)[..., None]
    colour = sea * (1 - is_land) + ground * is_land
    polar = np.clip((np.abs(lat) - 1.12) / 0.12, 0, 1)[..., None]
    colour = colour * (1 - polar) + ice * polar
    cl = np.clip((clouds + (swirl - 0.5) * 0.3 - 0.52) * 3.0, 0, 0.9)[..., None]
    colour = colour * (1 - cl) + np.array([0.97, 0.98, 1.0]) * cl
    light = np.array([-0.70, -0.30, 0.65])
    light /= np.linalg.norm(light)
    cos = x * light[0] + y * light[1] + z * light[2]
    lit = np.clip(cos * 2.6 + 0.12, 0, 1)
    # sun glint on the sea
    half = light + np.array([0, 0, 1.0])
    half /= np.linalg.norm(half)
    spec = np.clip(x * half[0] + y * half[1] + z * half[2], 0, 1) ** 60 * (1 - is_land[..., 0]) * (1 - cl[..., 0]) * 0.6
    air = np.clip((r - 0.80) / 0.20, 0, 1) ** 2
    colour = colour * lit[..., None] + spec[..., None] + np.array([0.35, 0.62, 1.0]) * (air * np.clip(cos * 2 + 0.6, 0, 1))[..., None] * 0.7
    night = np.array([0.012, 0.016, 0.03])
    colour = np.where((lit < 0.02)[..., None], night + colour * 0.0, colour + night * (1 - lit[..., None]))
    edge = np.clip((1 - r) / 0.006, 0, 1)
    alpha = edge * inside
    return np.concatenate([np.clip(colour, 0, 1), alpha[..., None]], axis=2)


def moon(seed, dark, light, craters, crack=None, streaks=None, glow=None):
    """A moon, 8 phases (4 x 2). The dark side is painted (nearly black) so it hides the stars behind it; glowing
    cracks stay visible on it."""
    n = 128
    x, y, z, inside, r = sphere(n)
    rng = np.random.default_rng(seed)
    base = fbm(128, 128, 3, seed, 5)
    maria = blur(np.clip((fbm(128, 128, 2, seed + 3, 3) - 0.55) * 4, 0, 1), 3)
    tone = np.clip(base * 1.1 - 0.05 - maria * 0.35, 0, 1)
    colour = np.array(dark) * (1 - tone[..., None]) + np.array(light) * tone[..., None]
    hole = np.zeros((n, n))
    rim = np.zeros((n, n))
    for _ in range(craters):
        cx, cy, cr = rng.uniform(-0.85, 0.85), rng.uniform(-0.85, 0.85), rng.uniform(0.03, 0.16) * (1 if rng.random() < 0.8 else 1.6)
        d = np.sqrt((x - cx) ** 2 + (y - cy) ** 2) / cr
        hole = np.maximum(hole, np.clip(1 - d, 0, 1) ** 0.6 * 0.5)
        rim = np.maximum(rim, np.exp(-((d - 1.0) ** 2) * 30) * 0.5 * np.clip(-(x - cx) - (y - cy) + 0.3, 0, 1))
    hole, rim = blur(hole, 1.2), blur(rim, 0.8)
    colour = colour * (1 - hole[..., None] * 0.45) + rim[..., None] * 0.18
    if streaks:
        st = blur(np.clip((fbm(128, 128, 12, seed + 7, 3) - 0.6) * 4, 0, 1), 0.8)
        colour = colour * (1 - st[..., None] * 0.5) + np.array(streaks) * st[..., None] * 0.5
    emissive = np.zeros((n, n))
    if crack:
        c = fbm(128, 128, 8, seed + 9, 3)
        emissive = blur(np.clip(1 - np.abs(c - 0.5) / 0.025, 0, 1), 0.6)
        colour = colour * (1 - emissive[..., None]) + np.array(crack) * emissive[..., None]
    sheet = np.zeros((256, 512, 4))
    edge = np.clip((1 - r) / 0.025, 0, 1) * inside
    for phase in range(8):
        theta = phase / 8 * 2 * np.pi
        light_dir = np.array([np.sin(theta), 0.0, np.cos(theta)])
        lit = np.clip((x * light_dir[0] + y * light_dir[1] + z * light_dir[2]) * 4.0 + 0.08, 0, 1)
        limb = 0.7 + 0.3 * z
        shade = colour * (lit * limb)[..., None] + np.array([0.012, 0.012, 0.02]) * (1 - lit[..., None])
        if crack:
            shade = np.maximum(shade, np.array(crack) * (emissive * 0.8)[..., None])
        frame = np.concatenate([np.clip(shade, 0, 1), edge[..., None]], axis=2)
        col, row = phase % 4, phase // 4
        sheet[row * 128:(row + 1) * 128, col * 128:(col + 1) * 128] = frame
    return sheet


def main():
    """v2.11.0: sun, nebula, world and the three moons come from the art director's kit (tools/art_kit,
    Behemoon_Ciel_Kit_Claude_v1): they are no longer generated here, so this script cannot overwrite them. Pass
    --all to rebuild the old procedural versions (into a separate folder, for comparison only)."""
    import sys
    save(halo(), "halo")
    save(sun_glow(), "sun_glow")
    save(airglow(), "airglow")
    save(wash(), "wash")
    save(star(), "star")
    save(line(), "line")
    save(streak(), "streak")
    save(galaxy(), "galaxy")
    if "--all" in sys.argv:
        global OUT
        OUT = os.path.join(os.path.dirname(__file__), "..", "build", "procedural_sky")
        save(sun(), "sun")
        save(nebula(), "nebula")
        save(world(), "world")
        save(moon(501, [0.42, 0.40, 0.50], [0.82, 0.80, 0.90], 18), "moon_kaelun")
        save(moon(511, [0.30, 0.62, 0.62], [0.82, 1.0, 0.97], 8, streaks=[0.95, 1.0, 1.0]), "moon_ilun")
        save(moon(521, [0.35, 0.05, 0.05], [0.80, 0.22, 0.16], 12, crack=[1.0, 0.55, 0.2]), "moon_vesh")
    print("Behemoon sky textures written (the kit's textures were left untouched)")


if __name__ == "__main__":
    main()
