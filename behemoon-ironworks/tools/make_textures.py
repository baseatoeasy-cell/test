"""Every texture of the mod, drawn here. Run: python3 tools/make_textures.py (from the project root; needs Pillow).
tools/art/ holds the metal of each block of Behemoth Moon, which the furnaces and the chests are made of."""
import json, math, os, random
from PIL import Image

T = "src/main/resources/assets/behemoon_ironworks/textures/"
# darkest, dark, metal, light, brightest / fire: top, middle, heart
P = {
    "enderite": [(8, 28, 27), (18, 62, 56), (34, 112, 98), (74, 184, 162), (176, 250, 228)],
    "lunar_silver": [(44, 38, 62), (92, 84, 118), (158, 148, 184), (212, 206, 228), (252, 250, 255)],
    "sanguinite": [(38, 8, 16), (84, 20, 30), (138, 36, 44), (206, 70, 62), (255, 168, 130)],
    "selenite": [(16, 52, 48), (42, 108, 94), (94, 180, 152), (164, 230, 204), (236, 255, 246)],
    "heliorite": [(74, 46, 20), (140, 96, 44), (208, 162, 92), (242, 212, 142), (255, 250, 222)],
}
FIRE = {
    "enderite": [(20, 110, 130), (60, 220, 200), (220, 255, 245)],
    "lunar_silver": [(96, 80, 190), (176, 168, 255), (255, 255, 255)],
    "sanguinite": [(150, 14, 20), (255, 72, 30), (255, 220, 130)],
    "selenite": [(20, 130, 110), (90, 240, 180), (240, 255, 240)],
    "heliorite": [(230, 120, 20), (255, 206, 70), (255, 255, 230)],
}
COAL = [(12, 10, 14), (26, 23, 29), (44, 40, 48)]
TIERS = list(P)


def save(im, path):
    os.makedirs(os.path.dirname(T + path), exist_ok=True)
    im.save(T + path)


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def metal(k):
    """16x16 of the bare metal"""
    if k != "enderite":
        return Image.open("tools/art/%s.png" % k).convert("RGB").crop((0, 0, 16, 16))
    r, p, im = random.Random(7), P[k], Image.new("RGB", (16, 16))
    for y in range(16):
        for x in range(16):
            v = 0.5 + 0.5 * math.sin((x + y * 1.6) * 0.62) * math.cos((x - y) * 0.35)
            v = min(1, max(0, v * 0.8 + r.random() * 0.25))
            im.putpixel((x, y), mix(p[1], p[3], round(v * 4) / 4 * 0.8))
    for x, y in ((3, 4), (11, 2), (6, 10), (12, 12)):
        im.putpixel((x, y), p[4])
    return im


def shade(im, f):
    return im.point(lambda v: max(0, min(255, int(v * f))))


def frame(im, k, x0, y0, x1, y1, rivets=True):
    """A bevelled border of two pixels"""
    p = P[k]
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            d = min(x - x0, y - y0, x1 - x, y1 - y)
            if d == 0:
                im.putpixel((x, y), p[3] if (x - x0 == 0 or y - y0 == 0) and not (x == x1 or y == y1) else p[1])
            elif d == 1:
                im.putpixel((x, y), p[2])
    if rivets:
        for x, y in ((x0 + 1, y0 + 1), (x1 - 1, y0 + 1), (x0 + 1, y1 - 1), (x1 - 1, y1 - 1)):
            im.putpixel((x, y), p[4])


def side(k):
    im = shade(metal(k), 0.72)
    frame(im, k, 0, 0, 15, 15)
    p = P[k]
    for i in range(3, 13):  # an inner plate
        im.putpixel((i, 3), p[0]); im.putpixel((i, 12), p[3]); im.putpixel((3, i), p[0]); im.putpixel((12, i), p[3])
    return im


def front(k):
    p = P[k]
    im = shade(metal(k), 0.72)
    frame(im, k, 0, 0, 15, 15)
    # the vent, above
    for x in range(4, 12):
        for y in range(3, 6):
            im.putpixel((x, y), COAL[1] if y > 3 else COAL[0])
    for x in (4, 11):
        im.putpixel((x, 3), p[1])
    for x in range(3, 13):
        im.putpixel((x, 2), p[3])
        im.putpixel((x, 6), p[3])
    # the gem between the vent and the mouth
    for x, y, c in ((7, 6, p[4]), (8, 6, p[3]), (7, 7, p[3]), (8, 7, p[1])):
        im.putpixel((x, y), c)
    # the mouth
    for x in range(3, 13):
        for y in range(8, 14):
            arch = (y == 8 and x in (3, 4, 11, 12)) or (y == 9 and x in (3, 12))
            if not arch:
                im.putpixel((x, y), COAL[0] if y < 11 else COAL[1])
    for x in range(5, 11):
        im.putpixel((x, 8), p[1])
    for x, y in ((3, 9), (4, 8), (12, 9), (11, 8)):
        im.putpixel((x, y), p[3])
    for x in range(3, 13):
        im.putpixel((x, 13), COAL[2])
    return im


def fire(im, k, f, x0=4, x1=11, base=13, top=8):
    for x in range(x0, x1 + 1):
        h = 2.6 + 1.5 * math.sin(x * 1.9 + f * math.pi / 2) + 1.0 * math.cos(x * 0.8 - f * math.pi)
        for y in range(base, top, -1):
            t = (base - y) / max(h, 0.6)
            if t <= 1.0:
                im.putpixel((x, y), FIRE[k][2] if t < 0.34 else FIRE[k][1] if t < 0.72 else FIRE[k][0])
    return im


def grate(im, k, f=None):
    p = P[k]
    for x in range(3, 13):
        for y in range(9, 14):
            bar = x in (3, 12) or y in (9, 13) or x % 2 == 1
            im.putpixel((x, y), (p[3] if y == 9 else p[2] if y < 13 else p[1]) if bar else
                        COAL[0] if f is None else FIRE[k][(2, 1, 1, 0)[(y + f + x // 2) % 4]])
    return im


def logs(im, k, f=None):
    bark, wood = [(52, 34, 24), (78, 52, 34), (110, 76, 48)], [(150, 112, 70), (186, 146, 96)]
    for x in range(3, 13):
        for y in range(11, 14):
            im.putpixel((x, y), bark[(x * 3 + y * 5) % 3])
    for cx in (4, 8, 11):
        im.putpixel((cx, 12), wood[1]); im.putpixel((cx, 11), wood[0]); im.putpixel((cx, 13), wood[0])
    if f is not None:
        for x in range(4, 12):
            h = 2 + int(round(1.2 * math.sin(x * 2.1 + f * math.pi / 2)))
            for i in range(h):
                im.putpixel((x, 11 - i), FIRE[k][2 - min(2, i)])
    return im


def film(make, path):
    frames = [make(f) for f in range(4)]
    im = Image.new("RGB", (16, 64))
    for i, f in enumerate(frames):
        im.paste(f, (0, 16 * i))
    save(im, path)
    with open(T + path + ".mcmeta", "w") as f:
        json.dump({"animation": {"interpolate": True, "frametime": 5}}, f)


def furnace(k):
    b = "block/%s_furnace_" % k
    save(side(k), b + "side.png")
    top = side(k)
    for x in range(16):
        for y in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 4.3:
                top.putpixel((x, y), P[k][1] if d > 3.4 else COAL[1] if d > 2.2 else COAL[0])
    save(top, b + "top_smoke.png")
    save(front(k), b + "front.png")
    save(grate(front(k), k), b + "front_blast.png")
    save(logs(front(k), k), b + "front_smoke.png")
    film(lambda f: fire(front(k), k, f), b + "front_on.png")
    film(lambda f: grate(front(k), k, f), b + "front_on_blast.png")
    film(lambda f: logs(front(k), k, f), b + "front_on_smoke.png")


# ---- the chests: the 64x64 sheet of the game's chest (the sides are upside down in it), with a body of 9 pixels and not 10:
# it stops where the lid begins (see TierChestRenderer), so that nothing flickers between the two
MOTIF = {
    "enderite": ["..####..", ".#oooo#.", "#oO**Oo#", "#o*@@*o#", "#o*@@*o#", "#oO**Oo#", ".#oooo#.", "..####.."],
    "lunar_silver": ["..####..", ".##OO#..", "#OO#....", "#O#...*.", "#O#.....", "#OO#...#", ".#OO###.", "..####.."],
    "sanguinite": ["#......#", ".#....#.", ".O#..#O.", "..OO*O..", "..O*OO..", ".O#..#O.", ".#....#.", "#......#"],
    "selenite": ["...OO...", "..O**O..", ".O*@@*O.", "O*@@@@*O", ".O*@@*O.", "..O**O..", "...OO...", "........"],
    "heliorite": ["#..OO..#", ".#O**O#.", ".O*@@*O.", "O*@@@@*O", "O*@@@@*O", ".O*@@*O.", ".#O**O#.", "#..OO..#"],
}


def plate(k, w, h, dark=0.55):
    m = shade(metal(k), dark)
    im = Image.new("RGB", (w, h))
    for x in range(w):
        for y in range(h):
            im.putpixel((x, y), m.getpixel(((x + 1) % 16, (y + 2) % 16)))
    return im


def face(k, w, h, band=None):
    """A side: a dark plate held by a metal frame"""
    p, im = P[k], plate(k, w, h)
    for x in range(w):
        for y in range(h):
            d = min(x, y, w - 1 - x, h - 1 - y)
            if d == 0:
                im.putpixel((x, y), p[3] if y == 0 or x == 0 else p[1] if y == h - 1 else p[2])
    if h > 6:
        for x in range(1, w - 1):
            im.putpixel((x, 1), p[0]); im.putpixel((x, h - 2), mix(p[1], p[2], 0.5))
        for x in (3, w - 4) if w < 20 else (3, 10, w - 11, w - 4):
            for y in range(1, h - 1):
                im.putpixel((x, y), p[2] if y % 3 else p[4])
    for x, y in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)):
        im.putpixel((x, y), p[4])
    return im


def lid(k, w=14):
    p, im = P[k], plate(k, w, 14, 0.62)
    for i in range(w):
        for j in range(14):
            d = min(i, j, w - 1 - i, 13 - j)
            if d == 0:
                im.putpixel((i, j), p[3] if i == 0 or j == 0 else p[2])
            elif d == 1:
                im.putpixel((i, j), p[0])
    for x, y in ((0, 0), (w - 1, 0), (0, 13), (w - 1, 13)):
        im.putpixel((x, y), p[4])
    for y, row in enumerate(MOTIF[k]):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x + w // 2 - 4, y + 3), {"#": p[2], "o": p[0], "O": p[3], "*": p[4], "@": FIRE[k][1]}[c])
    if w > 20:  # a double chest: a strap on each side of the emblem
        for x in (6, w - 7):
            for y in range(1, 13):
                im.putpixel((x, y), p[2] if y % 3 else p[4])
    return im


def chest(k):
    p = P[k]
    for name, w in (("", 14), ("_right", 30), ("_left", 30)):
        im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        half = w // 2 if name else w  # a half of a double chest is 15 wide
        inside = Image.new("RGB", (w, 14))
        for x in range(w):
            for y in range(14):
                d = min(x, y, w - 1 - x, 13 - y)
                inside.putpixel((x, y), p[3] if d == 0 else mix(p[0], (0, 0, 0), 0.4 + 0.06 * min(d, 5)))

        def cut(picture, behind=False):
            """The part of this half: seen from the front (or from above), the right half is on the left"""
            first = not name or (name == "_right") != behind
            return picture.crop((0, 0, half, picture.height) if first else (w - half, 0, w, picture.height))

        def box(u, v, h, under, over, front_):
            turn, flip = Image.Transpose.ROTATE_180, Image.Transpose.FLIP_TOP_BOTTOM
            im.paste(cut(under).transpose(flip), (u + 14, v)); im.paste(cut(over).transpose(flip), (u + 14 + half, v))
            end, back = face(k, 14, h).transpose(turn), cut(face(k, w, h), True).transpose(turn)
            im.paste(end, (u, v + 14)); im.paste(back, (u + 14, v + 14)); im.paste(end, (u + 14 + half, v + 14))
            im.paste(cut(front_).transpose(turn), (u + 28 + half, v + 14))

        m = w // 2
        f = face(k, w, 9)
        for x in range(m - 2, m + 2):  # the plate behind the lock
            for y in range(0, 4):
                f.putpixel((x, y), p[2] if x in (m - 2, m + 1) or y == 3 else p[0])
        l = face(k, w, 5)
        for x in range(m - 2, m + 2):
            for y in range(1, 5):
                l.putpixel((x, y), p[2] if x in (m - 2, m + 1) or y == 1 else p[0])
        box(0, 0, 5, inside, lid(k, w), l)
        box(0, 19, 9, face(k, w, 14), inside, f)
        # the lock, 2x4x1 (1x4x1 on each half of a double chest): a gem
        wide = 4 if name else 6
        for x in range(wide):
            for y in range(5):
                if y == 0 and not 1 <= x < wide - 1:
                    continue
                im.putpixel((x, y), (p[4] if y in (0, 1) else FIRE[k][1] if y < 4 else p[2]) + (255,))
        save(im, "entity/chest/%s%s.png" % (k, name))
    save(plate(k, 16, 16, 0.75), "block/%s_chest.png" % k)


# ---- the items
def paste(im, rows, x0, y0, colors):
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in colors:
                im.putpixel((x0 + x, y0 + y), tuple(colors[c]) + (255,))


ARROW = ["...#...", "..#*#..", ".#*O*#.", "#**O**#", "##*O*##", ".#*O*#.", ".#*O*#.", ".#*O*#.", ".#*O*#.", ".#*O*#.", ".#####."]
MINI_FURNACE = ["llllllllll", "lmmmmmmmmd", "lmkkkkkkmd", "lmkkkkkkmd", "lmmmmmmmmd", "lmmkkkkmmd", "lmkkkkkkmd", "lmkkkkkkmd", "lmkkkkkkmd", "dddddddddd"]
MINI_CHEST = ["llllllllll", "lmmmmmmmmd", "lmmmmmmmmd", "lddwwdddd d", "lmmwwmmmmd", "lmmmmmmmmd", "lmmmmmmmmd", "lmmmmmmmmd", "dddddddddd"]
STONE = [(30, 26, 30), (54, 48, 54), (78, 70, 78), (112, 104, 112), (160, 150, 160)]  # netherite
DIAMOND = [(16, 70, 74), (28, 118, 120), (56, 190, 186), (120, 236, 226), (220, 255, 250)]


def upgrades(i, k):
    for name, rows in (("furnace", MINI_FURNACE), ("chest", MINI_CHEST)):
        b = P[TIERS[i - 1]] if i else STONE if name == "furnace" else DIAMOND
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        paste(im, rows, 0, 16 - len(rows), {"l": b[3], "m": b[2], "d": b[1], "k": COAL[0], "w": b[4]})
        paste(im, ARROW, 9, 0, {"#": P[k][0], "*": P[k][2], "O": P[k][4]})
        save(im, "item/%s_%s_upgrade.png" % (k, name))


def link():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    e, v = P["enderite"], [(40, 14, 62), (92, 40, 140), (160, 90, 220), (226, 176, 255)]
    for cx, cy, pal in ((5.0, 10.0, [e[0], e[1], e[3], e[4]]), (10.0, 5.0, v)):
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - cx, y - cy)
                if 2.2 < d <= 4.9:
                    lit = (cx - x) + (cy - y)
                    c = pal[0] if d > 4.1 else pal[3] if lit > 2.5 else pal[2] if lit > -1.5 else pal[1]
                    if im.getpixel((x, y))[3] == 0 or (x + y) % 2 == 0 and d <= 4.1 or x > 8:
                        im.putpixel((x, y), c + (255,))
    for x, y, c in ((7, 7, (255, 255, 255)), (8, 8, e[4]), (7, 8, v[3]), (8, 7, v[3])):  # the spark where they meet
        im.putpixel((x, y), c + (255,))
    for x, y in ((1, 3), (14, 12), (12, 14)):
        im.putpixel((x, y), v[3] + (255,))
    save(im, "item/ender_link.png")


def buttons():
    im = Image.new("RGBA", (48, 32), (0, 0, 0, 0))
    r, d, w, g = (206, 44, 44), (120, 18, 24), (226, 226, 232), (96, 96, 110)
    magnet = ["................", "..ddd....ddd....", "..rrd....rrd....", "..rrd....rrd....", "..rrd....rrd....", "..rrd....rrd....", "..rrd....rrd....",
              "..rrrd..drrd....", "...rrrrrrrd.....", "....rrrrrd......", "......ddd......."]
    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paste(icon, magnet[::1], 1, 3, {"r": r, "d": d})
    for x in (3, 4, 5, 10, 11, 12):
        for y in (4, 5):
            icon.putpixel((x, y), (w if x not in (5, 12) else g) + (255,))
    im.paste(icon, (0, 0))
    refill = ["................", "................", "......GG........", "......GG........", "......GG........", "....GGGGGG......", ".....GGGG.......", "......GG........",
              "................", "..wwwwwwwwwww...", "..wkkkkkkkkkg...", "..wkkkkkkkkkg...", "..wkkkkkkkkkg...", "..ggggggggggg..."]
    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paste(icon, refill, 1, 0, {"G": (60, 180, 70), "w": w, "g": g, "k": (60, 60, 70)})
    im.paste(icon, (16, 0))
    icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i, n in enumerate((11, 8, 5)):
        for x in range(n):
            for y in range(2):
                icon.putpixel((3 + x, 3 + i * 4 + y), ((70, 120, 200) if y == 0 else (36, 66, 130)) + (255,))
    im.paste(icon, (32, 0))
    for x in range(48):  # switched off: grey, and barred
        for y in range(16):
            c = im.getpixel((x, y))
            v = (c[0] + c[1] + c[2]) // 3
            im.putpixel((x, y + 16), (v, v, v, c[3] // 2))
    for b in range(3):
        for i in range(2, 14):
            im.putpixel((b * 16 + i, 16 + i), (230, 40, 40, 255))
            im.putpixel((b * 16 + i, 16 + min(15, i + 1)), (150, 16, 20, 255))
    save(im, "gui/buttons.png")


for i, k in enumerate(TIERS):
    furnace(k)
    chest(k)
    upgrades(i, k)
link()
buttons()
print("ok")
