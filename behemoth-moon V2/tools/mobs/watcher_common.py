"""Shared materials for the two sky watchers (giant busts drawn in the sky, not entities).
The lower rows of the bust dissolve into transparency, as if the giant rose out of the haze below the horizon."""
import numpy as np

from materials import MATERIALS, finish, face_light, smooth_noise, rgb

# ---- dawn: the sage (jade / turquoise skin, deep teal robes, gold)
JADE_DARK, JADE, JADE_LIGHT = rgb("1f8478"), rgb("49c3b2"), rgb("a6f2e6")
TEAL_DARK, TEAL, TEAL_LIGHT = rgb("06303a"), rgb("0d5563"), rgb("1b8a92")
GOLD_DARK, GOLD, GOLD_LIGHT = rgb("8a6416"), rgb("d9ad45"), rgb("ffe9a6")
DAWN_GLOW = rgb("e6fffb")
DAWN_CRYSTAL = rgb("7ff8ea")

# ---- dusk: the tyrant (black-red armour, crimson fire, red crystals)
IRON_DARK, IRON, IRON_LIGHT = rgb("0d0709"), rgb("1f0e12"), rgb("3d1a20")
CRIMSON = rgb("d01c34")
CRIMSON_HOT = rgb("ff7a5c")
BLOOD = rgb("5e0712")
ASH = rgb("231a1d")


def fade_bottom(face, col, glow, w, h, rows=10):
    """The base of the bust dissolves (alpha gradient on the lowest rows, nothing underneath)."""
    if face == "bottom":
        col[..., 3] = 0
        glow[..., 3] = 0
        glow[..., :3] = 0
        return
    if face == "top":
        return
    n = min(rows, h)
    for i in range(n):
        y = h - 1 - i
        a = (i + 0.5) / n
        col[y, :, 3] *= a
        glow[y, :, 3] *= a


def fade(rows):
    return lambda face, col, glow, w, h: fade_bottom(face, col, glow, w, h, rows)


def gold(face, w, h, cube, rng):
    n = smooth_noise(rng, h, w, 1.4)
    col = GOLD_DARK * (1 - n[..., None]) + GOLD_LIGHT * n[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col, np.full((h, w), 0.25), col)


def jade_skin(face, w, h, cube, rng):
    n = 0.6 * smooth_noise(rng, h, w, 3.0) + 0.4 * smooth_noise(rng, h, w, 1.2)
    col = JADE_DARK * (1 - n[..., None]) + JADE_LIGHT * n[..., None]
    col = col * 0.55 + JADE * 0.45
    col *= face_light(face, h, w)[..., None]
    # faint glowing lines, like veins of light under the skin
    glow = np.zeros((h, w))
    for _ in range(int(w * h / 90) + 1):
        x, y = rng.integers(0, w), rng.integers(0, h)
        for _ in range(rng.integers(3, 8)):
            if 0 <= x < w and 0 <= y < h:
                glow[y, x] = 0.35
            x += rng.choice([-1, 0, 1])
            y += rng.choice([-1, 1])
    return finish(col, glow, DAWN_CRYSTAL)


def teal_robe(face, w, h, cube, rng):
    x = np.arange(w)[None, :]
    folds = 0.5 + 0.5 * np.sin(x * 0.9 + rng.random() * 6.0)
    t = np.clip(folds * 0.5 + smooth_noise(rng, h, w, 3.0) * 0.5, 0, 1)
    col = TEAL_DARK * (1 - t[..., None]) + TEAL_LIGHT * t[..., None]
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    if face in ("front", "back", "left", "right") and h > 6:
        # a gold border and a band of glowing glyphs
        for y in (1, 2):
            col[y, :] = GOLD if y == 1 else GOLD_DARK
        gy = 4
        for xx in range(1, w - 1, 3):
            col[gy, xx] = DAWN_CRYSTAL
            glow[gy, xx] = 0.9
            if gy + 1 < h:
                col[gy + 1, xx] = DAWN_CRYSTAL * 0.7
    return finish(col, glow, DAWN_CRYSTAL)


def dawn_crystal(face, w, h, cube, rng):
    t = np.clip(smooth_noise(rng, h, w, 1.0), 0, 1)
    col = rgb("2fbfb2") * (1 - t[..., None]) + DAWN_CRYSTAL * t[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col, np.full((h, w), 0.95), np.clip(col * 1.3, 0, 1))


def dawn_halo(face, w, h, cube, rng):
    """A ring of light with glyph notches (front and back faces), transparent elsewhere."""
    rgba = np.zeros((h, w, 4))
    g = np.zeros((h, w, 4))
    if face in ("front", "back") and w > 4:
        yy, xx = np.mgrid[0:h, 0:w]
        cx, cy = (w - 1) / 2, (h - 1) / 2
        d = np.hypot(xx - cx, yy - cy)
        r = min(w, h) / 2 - 0.5
        ring = (d <= r) & (d >= r - 2.2)
        inner = (d <= r - 4.5) & (d >= r - 5.4)
        ang = np.arctan2(yy - cy, xx - cx)
        notches = ring & (np.mod(ang * 12 / np.pi, 2) < 0.35)
        m = ring | inner
        rgba[m, :3] = GOLD_LIGHT
        rgba[inner, :3] = DAWN_CRYSTAL
        rgba[notches, :3] = DAWN_GLOW
        rgba[m, 3] = 0.85
        g[m, :3] = DAWN_CRYSTAL
        g[ring, :3] = GOLD_LIGHT
        g[m, 3] = 0.8
    return rgba, g


def dark_iron(face, w, h, cube, rng, cracks=0.012):
    n = 0.6 * smooth_noise(rng, h, w, 2.4) + 0.4 * smooth_noise(rng, h, w, 1.0)
    col = IRON_DARK * (1 - n[..., None]) + IRON_LIGHT * n[..., None]
    col *= face_light(face, h, w)[..., None]
    if h >= 4 and w >= 4 and face != "bottom":
        col[0, :] = col[0, :] * 1.6 + BLOOD * 0.2
    glow = np.zeros((h, w))
    if face != "bottom":
        for _ in range(int(cracks * w * h / 4) + 1):
            x, y = rng.integers(0, w), rng.integers(0, h)
            for _ in range(rng.integers(3, max(4, (w + h) // 2))):
                if 0 <= x < w and 0 <= y < h:
                    col[y, x] = CRIMSON * 0.8
                    glow[y, x] = 0.7
                if rng.random() < 0.5:
                    x += rng.choice([-1, 1])
                else:
                    y += rng.choice([-1, 1])
    return finish(col, glow, CRIMSON)


def dark_iron_plain(face, w, h, cube, rng):
    return dark_iron(face, w, h, cube, rng, cracks=0.008)


def ash_cloth(face, w, h, cube, rng):
    t = np.clip(smooth_noise(rng, h, w, 2.0), 0, 1)
    col = ASH * (1 - t[..., None]) + BLOOD * t[..., None] * 0.8
    col *= face_light(face, h, w)[..., None]
    rgba, g = finish(col)
    if face in ("front", "back") and h > 6:
        # tattered bottom edge
        for x in range(w):
            cut = int(rng.integers(0, 6))
            if cut:
                rgba[h - cut:, x, 3] = 0
    return rgba, g


def red_crystal(face, w, h, cube, rng):
    t = np.clip(smooth_noise(rng, h, w, 1.0), 0, 1)
    col = rgb("6e0a1a") * (1 - t[..., None]) + CRIMSON_HOT * t[..., None]
    col *= face_light(face, h, w)[..., None]
    return finish(col, np.full((h, w), 0.95), np.clip(col * 1.4, 0, 1))


def eclipse(face, w, h, cube, rng):
    """A black sun with a crimson corona (front and back faces), transparent elsewhere."""
    rgba = np.zeros((h, w, 4))
    g = np.zeros((h, w, 4))
    if face in ("front", "back") and w > 4:
        yy, xx = np.mgrid[0:h, 0:w]
        cx, cy = (w - 1) / 2, (h - 1) / 2
        d = np.hypot(xx - cx, yy - cy)
        r = min(w, h) / 2 - 0.5
        ang = np.arctan2(yy - cy, xx - cx)
        flames = r - 3.5 + 2.0 * np.abs(np.sin(ang * 7 + 0.7)) + 1.2 * np.abs(np.sin(ang * 13))
        corona = (d <= np.minimum(flames + 1.5, r)) & (d >= r - 6.0)
        disc = d < r - 6.0
        hot = corona & (d < r - 4.8)
        rgba[corona, :3] = rgb("8a0a1c")
        rgba[hot, :3] = CRIMSON
        rgba[corona, 3] = 0.85
        rgba[disc, :3] = rgb("050203")
        rgba[disc, 3] = 0.95
        g[corona, :3] = rgb("a0101f")
        g[hot, :3] = CRIMSON_HOT
        g[corona, 3] = 0.8
    return rgba, g


MATERIALS.update({
    "w_gold": gold, "w_jade": jade_skin, "w_teal": teal_robe, "w_dawn_crystal": dawn_crystal, "w_dawn_halo": dawn_halo,
    "w_iron": dark_iron, "w_iron_plain": dark_iron_plain, "w_ash": ash_cloth, "w_red_crystal": red_crystal,
    "w_eclipse": eclipse,
})

ENTITY_IMPORT = "net.minecraft.world.entity.Entity"
ENTITY_CLASS = "Entity"
SETUP_ANIM = """
        this.pose(ageInTicks);
"""
EXTRA = """
    private final net.minecraft.world.entity.AnimationState idle = new net.minecraft.world.entity.AnimationState();

    /** Poses the watcher at this moment (it is not an entity: it lives in the sky). */
    public void pose(float ageInTicks) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.idle.startIfStopped(0);
        this.animate(this.idle, IDLE, ageInTicks);
    }
"""
