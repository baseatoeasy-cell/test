"""
Procedural materials for the Behemoth mobs. Each returns (rgba, glow_rgba) arrays of shape (h, w, 4), values 0..1.
Face names: top, bottom, right(-x), front(-z), left(+x), back(+z). Rows go downwards on side faces.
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
    """Baked light: tops bright, bottoms dark, sides darker towards the bottom."""
    if face == "top":
        return np.full((h, w), 1.12)
    if face == "bottom":
        return np.full((h, w), 0.62)
    v = (np.arange(h) / max(1, h - 1))[:, None]
    base = {"front": 1.0, "right": 0.9, "left": 0.9, "back": 0.82}[face]
    return np.repeat(base * (1.06 - 0.22 * v), w, axis=1)


def finish(col, glow_mask=None, glow_col=None):
    h, w = col.shape[:2]
    out = np.ones((h, w, 4))
    out[..., :3] = np.clip(col, 0, 1)
    g = np.zeros((h, w, 4))
    if glow_mask is not None:
        g[..., :3] = glow_col if glow_col is not None else col
        g[..., 3] = glow_mask
        g[glow_mask <= 0] = 0
    return out, g


# --------------------------------------------------------------------------- rock (Ravager)
ROCK_DARK = rgb("2b2733")
ROCK_MID = rgb("57505f")
ROCK_LIGHT = rgb("857c8c")
VEIN = rgb("b54dff")
VEIN_HOT = rgb("ff8fe8")


def rock(face, w, h, cube, rng, darker=0.0, veins=0.025, runes=True, plates=True):
    n = 0.65 * smooth_noise(rng, h, w, 3.2) + 0.35 * smooth_noise(rng, h, w, 1.4)
    t = np.clip(n * 1.1 - 0.05, 0, 1)
    col = ROCK_DARK[None, None] * (1 - t[..., None]) + ROCK_LIGHT[None, None] * t[..., None]
    col = col * 0.55 + ROCK_MID[None, None] * 0.45
    col *= face_light(face, h, w)[..., None] * (1.0 - darker)
    # chiselled plate edges: lit top/left rim, dark bottom/right rim
    if plates and h >= 3 and w >= 3:
        col[0, :] *= 1.18
        col[:, 0] *= 1.08
        col[-1, :] *= 0.62
        col[:, -1] *= 0.75
    # cracks with glowing magenta veins
    glow = np.zeros((h, w))
    n_cracks = int(veins * (w * h) / 12 + rng.random() * 0.9)
    if face in ("bottom",):
        n_cracks = 0
    for _ in range(n_cracks):
        x, y = rng.integers(0, w), rng.integers(0, h)
        length = rng.integers(3, max(4, (w + h) // 2))
        dx, dy = rng.choice([-1, 0, 1]), rng.choice([0, 1])
        for _ in range(length):
            if 0 <= x < w and 0 <= y < h:
                col[y, x] = VEIN * 0.85
                glow[y, x] = 0.85
            if rng.random() < 0.55:
                x += dx if dx else rng.choice([-1, 1])
            else:
                y += dy if dy else 1
            if rng.random() < 0.25:
                dx = rng.choice([-1, 0, 1])
    # seams between stone plates, lit from inside by the moon's violet fire
    if face not in ("bottom",) and min(w, h) >= 5 and rng.random() < 0.55:
        if rng.random() < 0.5:
            y = rng.integers(2, h - 2)
            for x in range(w):
                y = int(np.clip(y + rng.choice([-1, 0, 0, 1]), 1, h - 2))
                col[y, x] = VEIN * (0.75 + 0.25 * rng.random())
                glow[y, x] = 0.8
                col[min(h - 1, y + 1), x] *= 0.55
        else:
            x = rng.integers(2, w - 2)
            for y in range(h):
                x = int(np.clip(x + rng.choice([-1, 0, 0, 1]), 1, w - 2))
                col[y, x] = VEIN * (0.75 + 0.25 * rng.random())
                glow[y, x] = 0.8
                col[y, min(w - 1, x + 1)] *= 0.55
    # a carved rune on big faces
    if runes and face in ("front", "left", "right") and w >= 8 and h >= 8 and rng.random() < 0.22:
        glyph = RUNES[rng.integers(0, len(RUNES))]
        gy, gx = rng.integers(1, h - len(glyph)), rng.integers(1, w - len(glyph[0]))
        for yy, row in enumerate(glyph):
            for xx, ch in enumerate(row):
                if ch == "#":
                    col[gy + yy, gx + xx] = VEIN_HOT * 0.9
                    glow[gy + yy, gx + xx] = 1.0
    return finish(col, glow)


RUNES = [
    ["#.#", ".#.", "#.#"],
    ["##.", "#..", "###"],
    ["#.#", "###", "..#"],
    [".#.", "###", ".#."],
    ["###", "#.#", "#.."],
    ["#..", "##.", "#.#"],
]


def rock_dark(face, w, h, cube, rng):
    return rock(face, w, h, cube, rng, darker=0.25, veins=0.015, runes=False)


def rock_plate(face, w, h, cube, rng):
    """Smoother carved stone plates (chest, shin guards) with more runes."""
    return rock(face, w, h, cube, rng, darker=-0.08, veins=0.01, runes=True)


# --------------------------------------------------------------------------- Behemoth crystal (both mobs)
CRYSTAL_DEEP = rgb("3d1470")
CRYSTAL = rgb("8a3ce0")
CRYSTAL_LIGHT = rgb("d58bff")
CRYSTAL_HOT = rgb("ffd3fb")


def crystal(face, w, h, cube, rng):
    col = np.zeros((h, w, 3))
    glow = np.zeros((h, w))
    if face in ("top", "bottom"):
        t = np.full((h, w), 0.85 if face == "top" else 0.35)
    else:
        # brighter towards the tip (the top of the cube), a bright facet line, dark edges
        v = (np.arange(h) / max(1, h - 1))[:, None]
        t = np.repeat(1.0 - 0.75 * v, w, axis=1)
        if w >= 2:
            t[:, max(0, w // 3)] += 0.25
            t[:, -1] -= 0.25
        t[:, 0] -= 0.1
    t = np.clip(t + (rng.random((h, w)) - 0.5) * 0.08, 0, 1.2)
    for (lo, hi, a, b) in ((0.0, 0.35, CRYSTAL_DEEP, CRYSTAL), (0.35, 0.75, CRYSTAL, CRYSTAL_LIGHT), (0.75, 1.21, CRYSTAL_LIGHT, CRYSTAL_HOT)):
        m = (t >= lo) & (t < hi)
        k = ((t - lo) / (hi - lo))[..., None]
        col[m] = (a * (1 - k) + b * k)[m]
    glow[:] = np.clip(0.45 + 0.55 * t, 0, 1)
    if face == "bottom":
        glow[:] = 0.2
    return finish(col, glow, col * 0.85 + CRYSTAL_HOT * 0.15)


def claw(face, w, h, cube, rng):
    """Claws and fangs: pale, very bright Behemoth crystal."""
    rgba, g = crystal(face, w, h, cube, rng)
    rgba[..., :3] = rgba[..., :3] * 0.5 + CRYSTAL_HOT * 0.5
    g[..., 3] = np.maximum(g[..., 3], 0.75)
    return rgba, g


# --------------------------------------------------------------------------- fur (Stalker)
FUR_DARK = rgb("33193f")
FUR = rgb("6e3592")
FUR_LIGHT = rgb("a862d6")
FUR_TIP = rgb("c98af0")


def fur(face, w, h, cube, rng, darker=0.0, red=False):
    # strands: vertical streaks on the sides, flowing back on the top
    if face in ("top", "bottom"):
        streak = smooth_noise(rng, h, w, 1.0) * 0.5 + smooth_noise(rng, h, w, 2.5) * 0.5
    else:
        base = rng.random((1, w))
        streak = np.repeat(base, h, axis=0) * 0.55 + smooth_noise(rng, h, w, 2.0) * 0.45
    t = np.clip(streak, 0, 1)
    col = FUR_DARK * (1 - t[..., None]) + FUR_LIGHT * t[..., None]
    col = col * 0.6 + FUR * 0.4
    col *= face_light(face, h, w)[..., None] * (1.0 - darker)
    if face == "top":
        col = col * 0.85 + FUR_TIP * 0.15
    if face == "bottom":
        col *= 0.85
    # ragged darker tips at the bottom edge of side faces
    if face in ("front", "back", "left", "right") and h >= 3:
        jag = rng.random(w) < 0.5
        col[-1, jag] *= 0.6
    return finish(col)


def fur_dark(face, w, h, cube, rng):
    return fur(face, w, h, cube, rng, darker=0.35)


def muzzle(face, w, h, cube, rng):
    rgba, g = fur(face, w, h, cube, rng, darker=0.15)
    return rgba, g


def flesh(face, w, h, cube, rng):
    """Gums / mouth inside."""
    col = np.zeros((h, w, 3)) + rgb("5a1020")
    col *= (0.8 + 0.3 * rng.random((h, w)))[..., None]
    return finish(col)


def dark(face, w, h, cube, rng):
    col = np.zeros((h, w, 3)) + rgb("120a16")
    col *= (0.8 + 0.4 * rng.random((h, w)))[..., None]
    return finish(col)


MATERIALS = {
    "rock": rock, "rock_dark": rock_dark, "rock_plate": rock_plate,
    "crystal": crystal, "claw": claw,
    "fur": fur, "fur_dark": fur_dark, "muzzle": muzzle, "flesh": flesh, "dark": dark,
}


# --------------------------------------------------------------------------- obsidian stone (Ravager Minion)
OBS = [rgb("17131d"), rgb("201a28"), rgb("2a2333"), rgb("352c40"), rgb("40364c")]
OBS_VIOLET = [rgb("3f1878"), rgb("5a24a8"), rgb("7a3ad0")]


def obsidian(face, w, h, cube, rng, violet=0.06):
    """Chunky 2x2 pixel blocks of near-black stone, with glowing violet blocks scattered through it."""
    col = np.zeros((h, w, 3))
    glow = np.zeros((h, w))
    light = face_light(face, h, w)
    for y0 in range(0, h, 2):
        for x0 in range(0, w, 2):
            r = rng.random()
            if r < violet and face != "bottom":
                c = OBS_VIOLET[rng.integers(0, 3)]
                g = 0.5
            else:
                c = OBS[min(4, int(rng.random() ** 1.4 * 5))]
                g = 0.0
            for y in range(y0, min(h, y0 + 2)):
                for x in range(x0, min(w, x0 + 2)):
                    jitter = 0.92 + 0.16 * rng.random() if g == 0 else 1.0
                    col[y, x] = c * jitter * (light[y, x] if g == 0 else 1.0)
                    glow[y, x] = g
    if h >= 3 and w >= 3:
        col[-1, :] *= 0.7
    return finish(col, glow)


def obsidian_dense(face, w, h, cube, rng):
    return obsidian(face, w, h, cube, rng, violet=0.11)


MATERIALS.update({"obsidian": obsidian, "obsidian_dense": obsidian_dense})
