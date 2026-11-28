"""
The three armours of Behemoon in 3D (v2.13.0), on the same system as the Behemoth armour (armor.py): two humanoid
models per material, OUTER (helmet on the head, chestplate on the body and arms, boots on the legs) and INNER
(leggings: a belt on the body, the legs), so the game shows the right pieces for each slot.

Rules learnt the hard way (2.12.0, Alexandre's screens):
  * every piece wraps its limb entirely (no bare skin between the legs, nor on the inner side of the thighs): the
    leggings are full 4x12x4 legs plus a belt that closes the crotch; the boots and the bracers sit over them;
  * no two faces on the same plane (they flicker): each layer has its own inflation (leggings 0.5, belt 0.6, boots
    and arms 1.0, chest 1.01, bracers 1.3...), and check_planes() refuses a model that breaks it.

Art direction (kit no 2, tools/art_kit2/apercus/armures_3d.png):
  selenite      pearl plates, turquoise crystal inlays and gem on the chest, the Seleniens' light
  lunar silver  brushed silver, lilac crescent diadem and clasp, a heavier left pauldron, two short tassets
  sanguinite    blood-red plates cracked with molten orange, a glowing visor slit, short spiked pauldrons
"""
import numpy as np

from materials import MATERIALS, finish, face_light, smooth_noise, rgb
from modelkit import Cube, Part
from ravager import mirror

SIDES = ("front", "back", "left", "right")

PAL = {
    "selenite": dict(deep=rgb("2c5852"), dark=rgb("5f9e95"), mid=rgb("a8d8cf"), light=rgb("dff4ef"), shine=rgb("f7fffd"),
                     trim=rgb("e9eef0"), trim_dark=rgb("8e9aa3"), under=rgb("1d4a48"), under_light=rgb("2e6c66"),
                     glow=rgb("38e8d6"), hot=rgb("c4fff6")),
    "lunar_silver": dict(deep=rgb("3a3152"), dark=rgb("746b94"), mid=rgb("b4abcd"), light=rgb("e6e0f4"), shine=rgb("fbf8ff"),
                         trim=rgb("8a5cd0"), trim_dark=rgb("4d2f82"), under=rgb("3b2160"), under_light=rgb("5b3590"),
                         glow=rgb("c89cff"), hot=rgb("f1e4ff")),
    "sanguinite": dict(deep=rgb("23070b"), dark=rgb("4e1118"), mid=rgb("8c2229"), light=rgb("c0444a"), shine=rgb("e5767a"),
                       trim=rgb("2b2226"), trim_dark=rgb("140f12"), under=rgb("1d1518"), under_light=rgb("34272c"),
                       glow=rgb("ff8a2a"), hot=rgb("ffe08a")),
    # v2.14.0, kit Héliorite: dark slate stone, opaque champagne shards, gold veins and visor (the only glow)
    "heliorite": dict(deep=rgb("161926"), dark=rgb("272c3c"), mid=rgb("3e4559"), light=rgb("5d6680"), shine=rgb("838da9"),
                      trim=rgb("ecd5a2"), trim_dark=rgb("b08f58"), under=rgb("1e2232"), under_light=rgb("2d3247"),
                      glow=rgb("ffbf3a"), hot=rgb("fff0b4")),
}


# ------------------------------------------------------------------ materials

def _plate(m, face, w, h, rng, pattern=True):
    p = PAL[m]
    n = 0.65 * smooth_noise(rng, h, w, 2.2) + 0.35 * smooth_noise(rng, h, w, 0.9)
    t = np.clip(0.30 + 0.5 * n, 0, 1)[..., None]
    col = p["dark"] * (1 - t) * 0.35 + p["mid"] * (1 - t) * 0.65 + p["light"] * t
    if m == "lunar_silver" and pattern:   # brushed: fine horizontal streaks
        col *= (0.94 + 0.10 * rng.random((h, 1)))[..., None]
    if m == "selenite" and pattern:       # pearl: soft vertical sheen
        col *= (0.95 + 0.09 * np.sin(np.arange(w) * 1.7 + rng.random() * 6))[None, :, None]
    if m == "sanguinite" and pattern:     # hammered: dark dents
        dents = rng.random((h, w)) < 0.07
        col[dents] *= 0.72
    col *= face_light(face, h, w)[..., None]
    glow = np.zeros((h, w))
    # bevel: lit upper edge, shaded lower edge and sides
    if face != "bottom" and h >= 3 and w >= 3:
        col[0, :] = col[0, :] * 0.45 + p["shine"] * 0.55
        col[-1, :] = col[-1, :] * 0.62
        col[:, 0] = col[:, 0] * 0.88
        col[:, -1] = col[:, -1] * 0.78
    return col, glow


def plate(m):
    def mat(face, w, h, cube, rng):
        col, glow = _plate(m, face, w, h, rng)
        p = PAL[m]
        # engraved inner line on big faces (lunar silver), sparse inlay glints (selenite)
        if m == "lunar_silver" and face in SIDES and w >= 6 and h >= 6:
            col[2, 2:-2] *= 0.7
            col[-3, 2:-2] *= 0.7
            col[2:-2, 2] *= 0.7
            col[2:-2, -3] *= 0.7
        if m == "selenite" and face in SIDES and w * h >= 24:
            for _ in range(max(1, w * h // 40)):
                x, y = int(rng.integers(1, w - 1)), int(rng.integers(1, h - 1))
                col[y, x] = p["glow"] * 0.9
                glow[y, x] = 0.55
        return finish(col, glow, p["glow"])
    return mat


def cracked(m):
    """Plates split by molten fissures (sanguinite): the cracks glow."""
    def mat(face, w, h, cube, rng):
        col, glow = _plate(m, face, w, h, rng)
        p = PAL[m]
        if face != "bottom" and w >= 3 and h >= 3:
            for _ in range(max(1, (w * h) // 22)):
                x, y = int(rng.integers(0, w)), int(rng.integers(0, h))
                for _ in range(int(rng.integers(3, 7))):
                    if 0 <= x < w and 0 <= y < h:
                        hot = rng.random() < 0.35
                        col[y, x] = p["hot"] if hot else p["glow"]
                        glow[y, x] = 1.0 if hot else 0.85
                    if rng.random() < 0.6:
                        y += 1
                        x += rng.choice([-1, 0, 1])
                    else:
                        x += rng.choice([-1, 1])
        return finish(col, glow, p["glow"])
    return mat


def trim(m):
    """The second metal: silver-white (selenite), violet (lunar silver), blackened iron (sanguinite)."""
    def mat(face, w, h, cube, rng):
        p = PAL[m]
        n = smooth_noise(rng, h, w, 1.4)
        col = p["trim_dark"] * (1 - n[..., None]) * 0.5 + p["trim"] * (0.5 + 0.5 * n[..., None])
        col *= face_light(face, h, w)[..., None]
        if face != "bottom" and h >= 2:
            col[0, :] = col[0, :] * 0.5 + p["shine"] * 0.5 if m != "sanguinite" else col[0, :] * 1.35
        return finish(col)
    return mat


def under(m):
    """What shows between the plates: mail and cloth."""
    def mat(face, w, h, cube, rng):
        p = PAL[m]
        yy, xx = np.mgrid[0:h, 0:w]
        rings = ((xx + (yy % 2)) % 2 == 0)
        col = np.where(rings[..., None], p["under_light"], p["under"]) * face_light(face, h, w)[..., None]
        return finish(col)
    return mat


def gem(m):
    """A set stone: bright at the heart, fully glowing."""
    def mat(face, w, h, cube, rng):
        p = PAL[m]
        yy, xx = np.mgrid[0:h, 0:w]
        d = np.hypot(xx - (w - 1) / 2, yy - (h - 1) / 2) / max(1.0, max(w, h) / 2)
        t = np.clip(1.0 - d, 0, 1)[..., None]
        col = p["glow"] * 0.75 * (1 - t) + p["hot"] * t
        if w >= 2 and h >= 2:
            col[0, 0] = p["hot"]
        return finish(col, np.full((h, w), 1.0), col)
    return mat


def crystal(m):
    """Crystal shards: a gradient to a bright tip (the top of the cube in model space), glowing."""
    def mat(face, w, h, cube, rng):
        p = PAL[m]
        if face in ("top", "bottom"):
            t = np.full((h, w), 0.9 if face == "top" else 0.3)
        else:
            v = (np.arange(h) / max(1, h - 1))[:, None]
            t = np.repeat(1.0 - 0.7 * v, w, axis=1)
            if w >= 2:
                t[:, 0] += 0.18
                t[:, -1] -= 0.18
        t = np.clip(t, 0, 1)[..., None]
        col = p["glow"] * 0.45 * (1 - t) + p["hot"] * t
        return finish(col, np.clip(0.55 + 0.45 * t[..., 0], 0, 1), col)
    return mat


for _m in PAL:
    MATERIALS.update({
        f"{_m}_plate": plate(_m), f"{_m}_cracked": cracked(_m), f"{_m}_trim": trim(_m), f"{_m}_under": under(_m),
        f"{_m}_gem": gem(_m), f"{_m}_crystal": crystal(_m),
    })


# ------------------------------------------------------------------ decals (painted over a cube's faces)

def _set(col, glow, y, x, c, g=0.0, gc=None):
    h, w = col.shape[:2]
    if 0 <= y < h and 0 <= x < w:
        col[y, x, :3] = c
        if g > 0:
            glow[y, x] = [*(gc if gc is not None else c), g]


def helm(m):
    p = PAL[m]

    def decal(face, col, glow, w, h):
        if face == "front" and m == "heliorite":
            # a closed stone helm, one horizontal visor of gold light
            for x in range(1, w - 1):
                _set(col, glow, 3, x, p["deep"])
                _set(col, glow, 5, x, p["deep"])
            for x in range(2, w - 2):
                _set(col, glow, 4, x, p["hot"] if 3 <= x < w - 3 else p["glow"], 1.0, p["glow"])
            return
        if face == "front":
            if m == "sanguinite":
                # closed great helm: a burning visor slit, a dark nose bar, breathing holes
                for x in range(1, w - 1):
                    _set(col, glow, 3, x, p["hot"] if 2 <= x < w - 2 else p["glow"], 1.0, p["glow"])
                    _set(col, glow, 4, x, p["deep"])
                for x in (w // 2 - 1, w // 2):
                    for y in range(2, h - 1):
                        _set(col, glow, y, x, p["trim"])
                for y, x in ((6, 2), (6, 4), (6, w - 3), (6, w - 5)):
                    _set(col, glow, y, x, p["deep"])
            elif m == "selenite":
                # a pearl face plate: a turquoise brow band, a glowing T-shaped visor, a fluted chin
                for x in range(w):
                    _set(col, glow, 1, x, p["glow"], 0.75)
                for x in range(1, w - 1):
                    _set(col, glow, 3, x, p["deep"])
                for x in list(range(1, 4)) + list(range(w - 4, w - 1)):
                    _set(col, glow, 3, x, p["glow"], 0.95, p["glow"])
                    _set(col, glow, 4, x, p["deep"] * 0.8)
                for y in range(3, h - 2):
                    _set(col, glow, y, w // 2 - 1, p["deep"])
                    _set(col, glow, y, w // 2, p["deep"])
                for y in range(4, h - 2):
                    _set(col, glow, y, w // 2 - 1, p["glow"] * 0.7, 0.5, p["glow"])
                for x in range(2, w - 2, 2):
                    _set(col, glow, h - 2, x, p["dark"])
            else:
                # lunar silver: a diadem with a crescent, a narrow visor
                for x in range(w):
                    _set(col, glow, 1, x, p["trim"])
                for x in range(2, w - 2):
                    _set(col, glow, 4, x, p["deep"] * 0.6)
                    _set(col, glow, 5, x, p["deep"] * 0.75)
                for x in (2, 3, w - 4, w - 3):
                    _set(col, glow, 4, x, p["glow"], 0.8)
                for y in range(5, h - 1):
                    _set(col, glow, y, w // 2 - 1, p["trim"])
                    _set(col, glow, y, w // 2, p["trim"])
        elif face in ("left", "right", "back"):
            if m == "selenite":
                for x in range(w):
                    _set(col, glow, 1, x, p["glow"], 0.6)
            elif m == "lunar_silver":
                for x in range(w):
                    _set(col, glow, 1, x, p["trim"])
            else:
                for y in range(1, h - 1, 3):
                    _set(col, glow, y, w // 2, p["glow"], 0.7)
    return decal


def chest(m):
    p = PAL[m]

    def decal(face, col, glow, w, h):
        if face == "front":
            # collar
            for x in range(w):
                _set(col, glow, 0, x, p["shine"] if m != "sanguinite" else p["trim"])
            if m == "selenite":
                # turquoise lines from the gem to the shoulders and down to the belt
                for i in range(w // 2 - 1):
                    _set(col, glow, 2 + i // 2, i, p["glow"], 0.8)
                    _set(col, glow, 2 + i // 2, w - 1 - i, p["glow"], 0.8)
                for y in range(7, h - 2):
                    _set(col, glow, y, w // 2 - 1, p["glow"], 0.7)
                    _set(col, glow, y, w // 2, p["glow"], 0.7)
            elif m == "lunar_silver":
                # a violet sash from the left shoulder to the right hip, and the Crescent's glowing moon over the heart
                for i in range(h - 2):
                    x = w - 1 - int(i * (w - 1) / (h - 3))
                    for dx in (0, 1):
                        _set(col, glow, 1 + i, x - dx, p["trim"] if dx == 0 else p["trim_dark"])
                cx, cy, r = w // 2 - 0.5, 5.5, 2.7
                for y in range(h):
                    for x in range(w):
                        d1 = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                        d2 = ((x - cx - 1.3) ** 2 + (y - cy + 0.4) ** 2) ** 0.5
                        if d1 <= r and d2 > r - 0.4:
                            _set(col, glow, y, x, p["hot"] if d1 < r - 1 else p["glow"], 1.0, p["glow"])
            elif m == "heliorite":
                # a gold vein from the right shoulder (the wearer's) down across to the other hip, with small branches
                for i in range(h - 3):
                    x = int(round(1 + i * (w - 3) / (h - 4)))
                    _set(col, glow, 1 + i, x, p["glow"] if i % 3 else p["hot"], 1.0, p["glow"])
                    if i in (3, 7):
                        _set(col, glow, 1 + i, x + 1, p["glow"], 0.9)
                        _set(col, glow, i, x + 2, p["glow"], 0.8)
            else:
                # a molten seam down the middle
                for y in range(2, h - 2):
                    _set(col, glow, y, w // 2, p["glow"], 0.85)
            for x in range(w):
                _set(col, glow, h - 2, x, p["trim"] if m != "selenite" else p["trim_dark"])
        elif face == "back":
            for x in range(w):
                _set(col, glow, 0, x, p["shine"] if m != "sanguinite" else p["trim"])
            if m != "lunar_silver":
                for y in range(3, h - 3, 3):
                    _set(col, glow, y, w // 2, p["glow"], 0.8)
    return decal


def band(m, lit=True):
    """A ring of the second metal with a glowing rune (bracers, boot tops, knee bands)."""
    p = PAL[m]

    def decal(face, col, glow, w, h):
        if face in SIDES:
            for x in range(w):
                _set(col, glow, 0, x, p["shine"] if m != "sanguinite" else p["trim"])
                _set(col, glow, h - 1, x, p["trim_dark"])
            if lit and face in ("front", "left", "right") and h >= 3 and w >= 3:
                for y in range(1, h - 1):
                    _set(col, glow, y, w // 2, p["glow"], 0.9)
    return decal


def boot(m):
    p = PAL[m]

    def decal(face, col, glow, w, h):
        if face in SIDES:
            for x in range(w):
                _set(col, glow, 0, x, p["shine"] if m != "sanguinite" else p["trim"])
                _set(col, glow, 1, x, p["trim"] if m != "sanguinite" else p["trim_dark"])
            if face == "front":
                for x in range(1, w - 1):
                    _set(col, glow, h - 2, x, p["glow"], 0.85)
    return decal


def belt(m):
    p = PAL[m]

    def decal(face, col, glow, w, h):
        if face in SIDES:
            for x in range(w):
                _set(col, glow, 0, x, p["trim"])
                _set(col, glow, 1, x, p["trim_dark"])
    return decal


# ------------------------------------------------------------------ the models

def _outer(m):
    P, T, U, G, C, K = f"{m}_plate", f"{m}_trim", f"{m}_under", f"{m}_gem", f"{m}_crystal", f"{m}_cracked"
    main = K if m == "sanguinite" else P
    head = Part("head", (0, 0, 0), cubes=[Cube((-4, -8, -4), (8, 8, 8), P, inflate=1.0, decal=helm(m))])
    body = Part("body", (0, 0, 0), cubes=[Cube((-4, 0, -2), (8, 12, 4), main, inflate=1.01, decal=chest(m))])
    arm = Part("right_arm", (-5, 2, 0), cubes=[
        Cube((-3, -2, -2), (4, 12, 4), P, inflate=1.0),
        Cube((-3, 6, -2), (4, 3, 4), T, inflate=1.3, decal=band(m)),         # bracer
    ])
    leg = Part("right_leg", (-1.9, 12, 0), cubes=[
        Cube((-2, 6, -2), (4, 6, 4), main, inflate=1.0, decal=boot(m)),
        Cube((-2, 10, -4.4), (4, 3, 2), T, inflate=0.15),                    # toe cap
    ])
    if m != "heliorite":
        # v2.14.0: small shining stones on the bracers and the boots (Alexandre: "des petits bouts brillants")
        arm.cubes += [Cube((-1.5, 7, -3.6), (1, 1, 1), G, inflate=0.05), Cube((-4.6, 7, -0.5), (1, 1, 1), G, inflate=0.05)]
        if m != "sanguinite":
            leg.cubes += [Cube((-0.5, 7.5, -3.4), (1, 1, 1), G, inflate=0.05)]
    if m == "heliorite":
        return _heliorite_outer(head, body, arm, leg)
    if m == "selenite":
        head.cubes += [
            Cube((-1, -9.6, -5.4), (2, 2, 1), G, inflate=0.2),               # forehead crystal
            Cube((-5.6, -7, -2.5), (1, 4, 5), T, inflate=0.05),              # cheek wings
            Cube((4.6, -7, -2.5), (1, 4, 5), T, inflate=0.05),
            Cube((-0.5, -10.4, -3), (1, 1, 7), T, inflate=0.1),              # crest
        ]
        head.children += [
            Part("right_fin", (-5.2, -6.5, 1), (-20, 0, -25), cubes=[Cube((-0.5, -4, -1), (1, 4, 2), C)]),
            Part("left_fin", (5.2, -6.5, 1), (-20, 0, 25), cubes=[Cube((-0.5, -4, -1), (1, 4, 2), C)]),
        ]
        body.cubes += [
            Cube((-2, 2, -3.9), (4, 4, 1), T, inflate=0.1),                  # gem mount
            Cube((-1.5, 2.5, -4.6), (3, 3, 1), G, inflate=0.05),             # the selenite
            Cube((-3.5, 0.2, 2.6), (7, 6, 1), P, inflate=0.1),               # back plate
            Cube((-1, 1.5, 3.3), (2, 3, 1), G),                              # back crystal
        ]
        arm.cubes += [
            Cube((-5.2, -4.4, -3.4), (5, 2, 7), P, inflate=0.05),            # pauldron, two layers
            Cube((-5.6, -2.6, -3), (4, 2, 6), T, inflate=0.05),
        ]
        arm.children += [
            Part("right_shard_a", (-3.5, -4.2, -1), (-10, 0, -20), cubes=[Cube((-0.5, -3, -0.5), (1, 3, 1), C)]),
            Part("right_shard_b", (-2, -4.2, 1.2), (15, 0, -10), cubes=[Cube((-0.5, -2, -0.5), (1, 2, 1), C)]),
        ]
        leg.cubes += [Cube((-2.6, 7.4, 1.8), (1, 3, 2), C)]                 # heel fin
    elif m == "lunar_silver":
        head.cubes += [
            Cube((-4.6, -9.8, -4.6), (9, 2, 2), T, inflate=0.05),            # diadem
            Cube((-1, -11.2, -5.2), (2, 2, 1), G, inflate=0.1),              # crescent stone
            Cube((-5.6, -6.3, -3.4), (1, 5, 5), P, inflate=0.05),            # cheek guards
            Cube((4.6, -6.3, -3.4), (1, 5, 5), P, inflate=0.05),
        ]
        body.cubes += [
            Cube((-2, 1.2, -3.8), (4, 3, 1), T, inflate=0.1),                # clasp
            Cube((-1, 1.6, -4.5), (2, 2, 1), G, inflate=0.05),
            Cube((-3.5, 9.3, -3.6), (7, 2, 1), T, inflate=0.05),             # waist band
        ]
        right = Part("right_arm", (-5, 2, 0), cubes=arm.cubes + [
            Cube((-4.8, -4.2, -3.3), (5, 3, 7), P, inflate=0.05),            # light right pauldron
        ])
        left = mirror(Part("right_arm", (-5, 2, 0), cubes=arm.cubes + [
            Cube((-6.2, -4.6, -3.6), (6, 2, 8), P, inflate=0.05),            # heavy left pauldron, three layers
            Cube((-5.8, -2.8, -3.4), (4, 2, 7), T, inflate=0.05),
            Cube((-5.2, -1.0, -3.2), (3, 2, 6), P, inflate=0.05),
            Cube((-4.6, -5.6, -1), (2, 1, 2), G, inflate=0.05),
        ]))
        leg.cubes += [Cube((-2.6, 6.6, -2.6), (5, 1, 5), T, inflate=0.05)]  # violet cuff
        root = Part("root", children=[head, Part("hat"), body, right, left, leg, _left_leg(leg)])
        return root
    else:  # sanguinite
        head.cubes += [
            Cube((-0.5, -10.2, -4.8), (1, 2, 9), T, inflate=0.1),            # dark crest
            Cube((-4.5, -5.2, -5.3), (9, 1, 1), T, inflate=0.05),            # visor ridge
        ]
        head.children += [
            Part("right_horn", (-4.6, -7.5, -1), (-30, 0, -45), cubes=[Cube((-0.5, -3, -0.5), (1, 3, 1), T, inflate=0.2)]),
            Part("left_horn", (4.6, -7.5, -1), (-30, 0, 45), cubes=[Cube((-0.5, -3, -0.5), (1, 3, 1), T, inflate=0.2)]),
        ]
        body.cubes += [
            Cube((-2.5, 1.5, -3.9), (5, 5, 1), K, inflate=0.1),              # breastplate boss
            Cube((-1, 3, -4.6), (2, 2, 1), G, inflate=0.05),                 # molten core
            Cube((-3.5, 0.5, 2.8), (7, 7, 1), K, inflate=0.1),               # back plate
        ]
        arm.cubes += [
            Cube((-5.4, -4.3, -3.4), (5, 3, 7), K, inflate=0.05),            # pauldron
        ]
        arm.children += [
            Part("right_spike_a", (-4.2, -4.3, -1.5), (0, 0, -35), cubes=[Cube((-0.5, -3, -0.5), (1, 3, 1), T, inflate=0.15)]),
            Part("right_spike_b", (-4.2, -4.3, 1.5), (0, 0, -35), cubes=[Cube((-0.5, -2, -0.5), (1, 2, 1), T, inflate=0.15)]),
            Part("right_knuckles", (-1, 9.5, 0), cubes=[Cube((-2.6, 0.2, -3.6), (4, 1, 1), T, inflate=0.1)]),
        ]
        leg.cubes += [Cube((-2, 7.2, -3.5), (4, 2, 1), G, inflate=0.05)]    # molten shin
    root = Part("root", children=[head, Part("hat"), body, arm, mirror(arm), leg, _left_leg(leg)])
    return root


def _inner(m):
    P, T, U, G, C, K = f"{m}_plate", f"{m}_trim", f"{m}_under", f"{m}_gem", f"{m}_crystal", f"{m}_cracked"
    main = K if m == "sanguinite" else P
    body = Part("body", (0, 0, 0), cubes=[
        Cube((-4, 6, -2), (8, 6, 4), U, inflate=0.6, decal=belt(m)),         # belt and the cloth that closes the crotch
        Cube((-1.5, 6.6, -3.1), (3, 2, 1), T, inflate=0.1),                  # buckle
    ])
    leg = Part("right_leg", (-1.9, 12, 0), cubes=[
        Cube((-2, 0, -2), (4, 12, 4), main, inflate=0.5),                    # the whole leg
        Cube((-2, 3.5, -3.3), (4, 3, 1), T, inflate=0.2, decal=band(m)),     # knee
        Cube((-3.3, 0.9, -2), (1, 3, 4), P, inflate=0.1),                    # hip plate
    ])
    if m == "selenite":
        body.cubes += [Cube((-0.5, 6.9, -4.25), (1, 1, 1), G, inflate=0.1)]
        leg.cubes += [Cube((-0.5, 4.1, -4.4), (1, 1, 1), G, inflate=0.05)]
    elif m == "lunar_silver":
        body.cubes += [Cube((-0.5, 6.9, -4.25), (1, 1, 1), G, inflate=0.1)]
        leg.cubes += [Cube((-0.5, 4.1, -4.4), (1, 1, 1), G, inflate=0.05)]
        # the two short tassets ride on the thighs (they follow the legs)
        leg.cubes += [Cube((-2.2, -0.2, -3.6), (4, 3, 1), T, inflate=0.05)]
    elif m == "heliorite":
        # champagne shards on the thighs, a gold seam on the belt
        body.cubes += [Cube((-0.5, 6.9, -4.25), (1, 1, 1), G, inflate=0.1)]
        leg.cubes += [Cube((-3.4, 1.6, -1.5), (1, 3, 3), T, inflate=0.05), Cube((-1.6, 2.2, -3.5), (3, 2, 1), T, inflate=0.05)]
    else:
        body.cubes += [Cube((-0.5, 6.9, -4.25), (1, 1, 1), G, inflate=0.1)]
        leg.children += [Part("right_knee_spike", (0, 4.6, -3.6), (70, 0, 0), cubes=[Cube((-0.5, -2, -0.5), (1, 2, 1), T, inflate=0.15)])]
    return Part("root", children=[Part("head"), Part("hat"), body, Part("right_arm", (-5, 2, 0)), Part("left_arm", (5, 2, 0)),
                                  leg, _left_leg(leg)])


def _heliorite_outer(head, body, arm, leg):
    """The asymmetric heliorite armour (kit Héliorite, references/01): a great champagne pauldron on the wearer's right
    shoulder, a compact left one, a horizontal visor, a gold vein across the chest, champagne shards breaking out of
    the stone (opaque, they keep their shading)."""
    P, T, G, C = "heliorite_plate", "heliorite_trim", "heliorite_gem", "heliorite_crystal"
    head.cubes += [
        Cube((-4.6, -10.4, -3.6), (5, 2, 6), T, inflate=0.05),               # the shard crest, set to one side
        Cube((-2.2, -11.8, -2.2), (3, 2, 4), T, inflate=0.05),
        Cube((4.6, -6.4, -4.2), (1, 3, 3), T, inflate=0.05),                 # a shard on the cheek
    ]
    body.cubes += [
        Cube((0, 1.2, -3.7), (4, 3, 1), T, inflate=0.1),                     # a champagne shard on the chest
        Cube((-3.5, 0.4, 2.8), (7, 6, 1), P, inflate=0.1),                   # back plate
    ]
    right = Part("right_arm", (-5, 2, 0), cubes=arm.cubes + [
        Cube((-6.4, -5.0, -3.8), (7, 3, 8), T, inflate=0.05),                # the great pauldron
        Cube((-6.9, -2.4, -3.4), (5, 2, 7), T, inflate=0.05),
        Cube((-4.2, -6.6, -2.0), (3, 2, 4), T, inflate=0.05),
    ], children=[Part("right_pauldron_shard", (-5.8, -4.8, 0.5), (0, 0, -30), cubes=[Cube((-1, -3, -1), (2, 3, 2), T, inflate=0.05)])])
    left = mirror(Part("right_arm", (-5, 2, 0), cubes=arm.cubes + [
        Cube((-4.8, -4.2, -3.2), (5, 2, 7), P, inflate=0.05),                # the compact left one
        Cube((-4.4, -2.6, -2.9), (3, 1, 6), T, inflate=0.05),
    ]))
    leg.cubes += [Cube((-2.6, 7.0, 1.0), (1, 2, 2), T, inflate=0.05)]       # heel shard
    return Part("root", children=[head, Part("hat"), body, right, left, leg, _left_leg(leg)])


def _left_leg(leg):
    """The left leg: mirrored, every cube a hair larger - the two legs overlap in the middle, and two coplanar faces
    there would flicker."""
    left = mirror(leg)
    for part in left.walk():
        for c in part.cubes:
            c.inflate += 0.06
    return left


def build(m):
    return _outer(m), _inner(m)


# ------------------------------------------------------------------ check: no two faces on one plane

def _faces(part, offset):
    """The six faces of each cube of a part (at rest, rotation-free parts only), as (axis, coord, rect, name)."""
    out = []
    ox, oy, oz = offset[0] + part.pivot[0], offset[1] + part.pivot[1], offset[2] + part.pivot[2]
    if any(abs(r) > 1e-6 for r in part.rot):
        return out, None
    for c in part.cubes:
        g = c.inflate
        lo = (c.origin[0] - g + ox, c.origin[1] - g + oy, c.origin[2] - g + oz)
        hi = (c.origin[0] + c.size[0] + g + ox, c.origin[1] + c.size[1] + g + oy, c.origin[2] + c.size[2] + g + oz)
        for axis in range(3):
            a, b = [k for k in range(3) if k != axis]
            for coord in (lo[axis], hi[axis]):
                out.append((axis, coord, (lo[a], hi[a], lo[b], hi[b]), part.name))
    return out, (ox, oy, oz)


def check_planes(*roots):
    faces = []

    def walk(part, offset):
        f, here = _faces(part, offset)
        faces.extend(f)
        if here is None:
            return
        for ch in part.children:
            walk(ch, here)

    for r in roots:
        walk(r, (0, 0, 0))
    bad = []
    for i in range(len(faces)):
        ai, ci, ri, ni = faces[i]
        for j in range(i + 1, len(faces)):
            aj, cj, rj, nj = faces[j]
            if ai != aj or abs(ci - cj) > 0.004:
                continue
            ox = min(ri[1], rj[1]) - max(ri[0], rj[0])
            oy = min(ri[3], rj[3]) - max(ri[2], rj[2])
            if ox > 0.01 and oy > 0.01:
                bad.append((ni, nj, "xyz"[ai], round(ci, 3)))
    return bad
