"""
Procedural materials for Lunar Dynasty. Each returns (rgba, glow_rgba) arrays of shape (h, w, 4), values 0..1.
Face names: top, bottom, right, front, left, back. Rows go downwards on side faces.

Enderite colours are sampled from Enderite CJ Edition's palette (very dark teal + turquoise), the textures themselves
are original. Behemoth colours come from Behemoth Moon's tools/mobs/materials.py (violet-black stone, glowing crystal).
"""
import numpy as np


def rgb(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)])


def smooth_noise(rng, h, w, cell=3.0):
    gh, gw = int(h / cell) + 3, int(w / cell) + 3
    grid = rng.random((gh, gw))
    ys = np.arange(h) / cell
    xs = np.arange(w) / cell
    y0, x0 = np.floor(ys).astype(int), np.floor(xs).astype(int)
    fy, fx = ys - y0, xs - x0
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a = grid[np.ix_(y0, x0)]
    b = grid[np.ix_(y0, x0 + 1)]
    c = grid[np.ix_(y0 + 1, x0)]
    d = grid[np.ix_(y0 + 1, x0 + 1)]
    top = a + (b - a) * fx[None, :]
    bot = c + (d - c) * fx[None, :]
    return top + (bot - top) * fy[:, None]


def face_light(face, h, w):
    """Baked light: tops bright, bottoms dark, sides a little darker towards the bottom."""
    if face == "top":
        return np.full((h, w), 1.12)
    if face == "bottom":
        return np.full((h, w), 0.6)
    v = (np.arange(h) / max(1, h - 1))[:, None]
    base = {"front": 1.0, "right": 0.92, "left": 0.92, "back": 0.84}[face]
    return np.repeat(base * (1.06 - 0.2 * v), w, axis=1)


def finish(col, glow_mask=None, glow_col=None):
    h, w = col.shape[:2]
    out = np.ones((h, w, 4))
    out[..., :3] = np.clip(col, 0, 1)
    g = np.zeros((h, w, 4))
    if glow_mask is not None:
        g[..., :3] = glow_col if glow_col is not None else col
        g[..., 3] = np.clip(glow_mask, 0, 1)
        g[glow_mask <= 0] = 0
    return out, g


def mix(a, b, t):
    t = np.asarray(t)[..., None]
    return a * (1 - t) + b * t


def gradient(t, stops):
    """t (h, w) in 0..1 -> colours, stops = [(pos, colour), ...]."""
    out = np.zeros(t.shape + (3,))
    for (p0, c0), (p1, c1) in zip(stops, stops[1:]):
        m = (t >= p0) & (t <= p1 + 1e-9)
        k = ((t - p0) / max(1e-9, p1 - p0))[..., None]
        out[m] = (c0 * (1 - k) + c1 * k)[m]
    return out


def rims(col, face, strength=1.0):
    """Bevelled plate edges: lit top rim, dark bottom rim (side faces), a soft rim on every edge of top faces."""
    h, w = col.shape[:2]
    if h >= 2 and face not in ("top", "bottom"):
        col[0, :] *= 1.0 + 0.22 * strength
        col[-1, :] *= 1.0 - 0.38 * strength
    if face in ("top", "bottom") and h >= 3 and w >= 3:
        col[0, :] *= 0.85
        col[-1, :] *= 0.85
        col[:, 0] *= 0.85
        col[:, -1] *= 0.85
    return col


# =============================================================================== ENDERITE (teal + turquoise)
E0, E1, E2, E3 = rgb("021a16"), rgb("032620"), rgb("05372f"), rgb("0b4d42")
E4, E5, E6, E7, E8 = rgb("105e51"), rgb("258474"), rgb("349988"), rgb("8cf4e2"), rgb("d6fff7")


def e_plate(face, w, h, cube, rng):
    n = 0.65 * smooth_noise(rng, h, w, 3.5) + 0.35 * smooth_noise(rng, h, w, 1.5)
    col = mix(E2, E3, np.clip(n * 1.25 - 0.1, 0, 1))
    col *= face_light(face, h, w)[..., None]
    # lacquer sheen: a soft lighter row under the top rim of side faces
    if face not in ("top", "bottom") and h >= 4:
        col[1, :] = mix(col[1, :], E4, 0.45)
    col = rims(col, face)
    r = rng.random((h, w))
    col[r < 0.035] = E5
    col[r < 0.008] = E7
    return finish(col)


def e_plate_dark(face, w, h, cube, rng):
    col, _ = e_plate(face, w, h, cube, rng)
    return finish(col[..., :3] * 0.72)


def lacing(face, w, h, rng, plate_a, plate_b, cord_hi, cord, cord_lo, plate_hi):
    """Lacquered lames tied with vertical cords (odoshi): a cord every 3px, lit top rim, shadowed bottom row."""
    col = mix(plate_a, plate_b, smooth_noise(rng, h, w, 2.5))
    col *= face_light(face, h, w)[..., None]
    if face in ("top", "bottom"):
        return rims(col, face)
    col[0, :] = mix(col[0, :], plate_hi, 0.45)
    if h >= 2:
        col[-1, :] *= 0.72
    phase = 1 if face in ("front", "back") else 0
    cords = (np.arange(w) % 3 == phase)
    for y in range(h):
        c = cord_hi if y == 0 else (cord_lo if (y == h - 1 and h >= 2) else cord)
        col[y, cords] = c * (0.92 + 0.12 * rng.random(cords.sum()))[:, None]
    return col


def e_lame(face, w, h, cube, rng):
    """Horizontal lames of the neck guard / skirt / cuirass, laced with turquoise cords (odoshi)."""
    return finish(lacing(face, w, h, rng, E2, E3, E6, E5, E4, E4))


def e_trim(face, w, h, cube, rng):
    """Turquoise metal fittings (rims, crest base, collars)."""
    t = 0.55 + 0.25 * smooth_noise(rng, h, w, 2.0)
    col = gradient(t, [(0, E4), (0.5, E5), (0.8, E6), (1.0, E7)])
    col *= face_light(face, h, w)[..., None]
    if face not in ("top", "bottom") and h >= 2:
        col[0, :] = mix(col[0, :], E7, 0.6)
        col[-1, :] *= 0.7
    if face == "top":
        col = mix(col, E7, 0.25)
    return finish(col)


def e_horn(face, w, h, cube, rng):
    """Smooth turquoise metal for thin crest horns (no stripes)."""
    v = (np.arange(h) / max(1, h - 1))[:, None]
    t = np.repeat(0.85 - 0.35 * v, w, axis=1) + (rng.random((h, w)) - 0.5) * 0.06
    col = gradient(np.clip(t, 0, 1), [(0, E4), (0.5, E5), (0.8, E6), (1.0, E7)])
    col *= face_light(face, h, w)[..., None] ** 0.5
    return finish(col)


def e_dark(face, w, h, cube, rng):
    col = mix(E0, E1, rng.random((h, w)) * 0.8)
    col *= face_light(face, h, w)[..., None]
    return finish(col)


def e_crystal(face, w, h, cube, rng):
    if face in ("top", "bottom"):
        t = np.full((h, w), 0.9 if face == "top" else 0.4)
    else:
        v = (np.arange(h) / max(1, h - 1))[:, None]
        t = np.repeat(1.0 - 0.6 * v, w, axis=1)
        if w >= 2:
            t[:, w // 3] += 0.2
            t[:, -1] -= 0.2
    t = np.clip(t + (rng.random((h, w)) - 0.5) * 0.08, 0, 1)
    col = gradient(t, [(0, E4), (0.4, E6), (0.75, E7), (1.0, E8)])
    return finish(col, np.clip(0.45 + 0.55 * t, 0, 1), col * 0.8 + E8 * 0.2)


def e_eye(face, w, h, cube, rng):
    col = np.zeros((h, w, 3)) + E7
    if w >= 2:
        col[:, :] = mix(E7, E8, 0.5)
    return finish(col, np.ones((h, w)), E8 * 0.6 + E7 * 0.4)


# =============================================================================== BEHEMOTH (violet-black stone, crystals)
B0, B1, B2, B3 = rgb("120c17"), rgb("221829"), rgb("33273f"), rgb("45365a")
B4 = rgb("5f4c70")
VEIN, VEIN_HOT = rgb("b54dff"), rgb("ff8fe8")
CRYSTAL_DEEP, CRYSTAL, CRYSTAL_LIGHT, CRYSTAL_HOT = rgb("3d1470"), rgb("8a3ce0"), rgb("d58bff"), rgb("ffd3fb")
CORD_DARK, CORD, CORD_LIGHT = rgb("33193f"), rgb("6e3592"), rgb("a862d6")
MOON_PALE = rgb("f3e6ff")


def b_plate(face, w, h, cube, rng, veins=True):
    n = 0.6 * smooth_noise(rng, h, w, 3.2) + 0.4 * smooth_noise(rng, h, w, 1.3)
    col = gradient(np.clip(n * 1.2 - 0.1, 0, 1), [(0, B1), (0.5, B2), (1.0, B4)])
    col *= face_light(face, h, w)[..., None]
    col = rims(col, face)
    glow = np.zeros((h, w))
    # thin glowing violet cracks
    if veins and face != "bottom" and w * h >= 10:
        n_cracks = int(rng.random() < min(0.9, 0.012 * w * h + 0.2))
        for _ in range(n_cracks):
            x, y = rng.integers(0, w), rng.integers(0, h)
            for _ in range(rng.integers(3, max(4, (w + h) // 2))):
                if 0 <= x < w and 0 <= y < h:
                    col[y, x] = VEIN * 0.9
                    glow[y, x] = 0.85
                if rng.random() < 0.5:
                    x += rng.choice([-1, 1])
                else:
                    y += 1
    r = rng.random((h, w))
    col[(r < 0.025) & (glow == 0)] = B4 * 1.2
    return finish(col, glow)


def b_plate_dark(face, w, h, cube, rng):
    col, g = b_plate(face, w, h, cube, rng, veins=False)
    return finish(col[..., :3] * 0.7)


def b_lame(face, w, h, cube, rng):
    """Stone lames laced with violet cords."""
    return finish(lacing(face, w, h, rng, B1, B2, CORD_LIGHT, CORD, CORD_DARK, B4))


def b_trim(face, w, h, cube, rng):
    """Obsidian-black fittings with a violet sheen."""
    col = gradient(smooth_noise(rng, h, w, 1.8), [(0, B0), (0.6, B1), (1, CRYSTAL_DEEP)])
    col *= face_light(face, h, w)[..., None]
    if face not in ("top", "bottom") and h >= 2:
        col[0, :] = mix(col[0, :], CORD, 0.55)
    if face == "top":
        col = mix(col, CORD, 0.3)
    return finish(col)


def b_dark(face, w, h, cube, rng):
    col = mix(B0, B1, rng.random((h, w)))
    col *= face_light(face, h, w)[..., None]
    return finish(col)


def b_crystal(face, w, h, cube, rng, pale=0.0):
    if face in ("top", "bottom"):
        t = np.full((h, w), 0.85 if face == "top" else 0.35)
    else:
        v = (np.arange(h) / max(1, h - 1))[:, None]
        t = np.repeat(1.0 - 0.7 * v, w, axis=1)
        if w >= 2:
            t[:, max(0, w // 3)] += 0.25
            t[:, -1] -= 0.25
        t[:, 0] -= 0.1
    t = np.clip(t + pale + (rng.random((h, w)) - 0.5) * 0.08, 0, 1)
    col = gradient(t, [(0, CRYSTAL_DEEP), (0.35, CRYSTAL), (0.75, CRYSTAL_LIGHT), (1.0, CRYSTAL_HOT)])
    glow = np.clip(0.45 + 0.55 * t, 0, 1)
    if face == "bottom":
        glow[:] = 0.3
    return finish(col, glow, col * 0.85 + CRYSTAL_HOT * 0.15)


def b_moon(face, w, h, cube, rng):
    """Moon crystal: paler, brighter violet - the crescent ornaments."""
    col, g = b_crystal(face, w, h, cube, rng, pale=0.22)
    c = col[..., :3]
    c = mix(c, MOON_PALE, 0.12)
    glow = np.maximum(g[..., 3], 0.7)
    return finish(c, glow, c * 0.8 + MOON_PALE * 0.2)


def b_eye(face, w, h, cube, rng):
    col = np.zeros((h, w, 3)) + mix(VEIN_HOT, CRYSTAL_HOT, 0.5)
    return finish(col, np.ones((h, w)), mix(VEIN_HOT, CRYSTAL_HOT, 0.4))


def b_fang(face, w, h, cube, rng):
    col = np.zeros((h, w, 3)) + mix(CRYSTAL_LIGHT, MOON_PALE, 0.5)
    if face not in ("top", "bottom") and h >= 2:
        col[-1, :] = CRYSTAL_HOT
    return finish(col * face_light(face, h, w)[..., None], np.full((h, w), 0.3))


MATERIALS = {
    "e_plate": e_plate, "e_plate_dark": e_plate_dark, "e_lame": e_lame, "e_trim": e_trim, "e_dark": e_dark,
    "e_crystal": e_crystal, "e_eye": e_eye, "e_horn": e_horn,
    "b_plate": b_plate, "b_plate_dark": b_plate_dark, "b_lame": b_lame, "b_trim": b_trim, "b_dark": b_dark,
    "b_crystal": b_crystal, "b_moon": b_moon, "b_eye": b_eye, "b_fang": b_fang,
}


# =============================================================================== weapons
def wrap(face, w, h, cube, rng, base, cord, diamond):
    """Handle wrap (tsuka-ito): crossing cords leaving diamond windows of the ray-skin underneath."""
    col = np.zeros((h, w, 3)) + base
    if face in ("top", "bottom"):
        return finish(col * 0.9)
    for y in range(h):
        for x in range(w):
            k = (x + y) % 2
            col[y, x] = cord * (0.85 + 0.25 * rng.random()) if k == 0 else diamond * (0.9 + 0.15 * rng.random())
    col *= face_light(face, h, w)[..., None] ** 0.4
    return finish(col)


def e_wrap(face, w, h, cube, rng):
    return wrap(face, w, h, cube, rng, E0, E1 * 1.3, E5)


def b_wrap(face, w, h, cube, rng):
    return wrap(face, w, h, cube, rng, B0, CORD_DARK, CORD_LIGHT)


def e_blade(face, w, h, cube, rng):
    """Dark Enderite steel with a faint lighter ridge (shinogi) along the blade."""
    n = smooth_noise(rng, h, w, 2.5)
    col = mix(E2, E3, 0.3 + 0.6 * n)
    if face in ("front", "back") and w >= 2:
        col[:, 1] = mix(col[:, 1], E5, 0.45)          # shinogi ridge line
    col *= (face_light(face, h, w) ** 0.3)[..., None]
    r = rng.random((h, w))
    col[r < 0.03] = E4
    return finish(col)


def e_edge(face, w, h, cube, rng):
    """Bright turquoise cutting edge with a wavy temper line (hamon)."""
    t = 0.7 + 0.3 * smooth_noise(rng, h, w, 1.5)
    col = gradient(np.clip(t, 0, 1), [(0, E6), (0.6, E7), (1.0, E8)])
    return finish(col, np.full((h, w), 0.0))


def b_blade(face, w, h, cube, rng):
    """Violet-black stone-steel with a rare thin glowing vein on the flats."""
    n = smooth_noise(rng, h, w, 2.5)
    col = gradient(np.clip(0.15 + 0.6 * n, 0, 1), [(0, B0), (0.5, B1), (1, B3)])
    if face in ("front", "back") and w >= 2:
        col[:, 1] = mix(col[:, 1], B4, 0.35)          # ridge line
    glow = np.zeros((h, w))
    if face in ("front", "back") and h >= 3 and rng.random() < 0.6:
        y0 = rng.integers(0, h - 2)
        x = rng.integers(0, w)
        for y in range(y0, min(h, y0 + rng.integers(2, 4))):
            col[y, x] = VEIN * 0.9
            glow[y, x] = 0.8
    return finish(col, glow)


def b_edge(face, w, h, cube, rng):
    """Glowing violet crystal cutting edge, noisy rather than banded."""
    t = np.clip(0.45 + 0.45 * smooth_noise(rng, h, w, 1.6) + (rng.random((h, w)) - 0.5) * 0.1, 0, 1)
    col = gradient(t, [(0, CRYSTAL), (0.6, CRYSTAL_LIGHT), (1.0, CRYSTAL_HOT)])
    return finish(col, np.clip(0.55 + 0.4 * t, 0, 1), col * 0.85 + CRYSTAL_HOT * 0.15)


MATERIALS.update({"e_wrap": e_wrap, "b_wrap": b_wrap, "e_blade": e_blade, "e_edge": e_edge,
                  "b_blade": b_blade, "b_edge": b_edge})
