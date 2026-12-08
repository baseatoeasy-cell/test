"""v2.21.0 - textures of the new Vale blocks and items (16x16, the style of the delivery: dark outline #352f32, muted
palette). Run: python3 tools/vale221_textures.py  (writes into src/main/resources/assets/behemothmoon/textures)."""
import os
import random
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "behemothmoon", "textures")
OUT = (0x35, 0x2F, 0x32, 255)


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def load(rel):
    return Image.open(os.path.join(ROOT, rel + ".png")).convert("RGBA")


def save(im, rel):
    p = os.path.join(ROOT, rel + ".png")
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)
    print(rel)


def from_rows(rows, pal):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                im.putpixel((x, y), pal[ch])
    return im


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (c[3],)


# ---------------------------------------------------------------- items

def poudre_ramure():
    pal = {"o": OUT, "a": hexc("edd6a1"), "b": hexc("d4b37a"), "c": hexc("b99260"), "t": hexc("5fe8d6"), "w": hexc("fff3d6")}
    rows = [
        "................",
        "................",
        "................",
        "................",
        "......oooo......",
        ".....oawaao.....",
        "....oaaabaao....",
        "...oaawabtaao...",
        "..oabaaabaabao..",
        "..oaabtaaabaao..",
        ".oaabaaawaabaao.",
        ".obabaabaatabbo.",
        ".occbbcbbbcbcco.",
        "..occcccccccco..",
        "...oooooooooo...",
        "................",
    ]
    return from_rows(rows, pal)


def cor_patre():
    """A herder's horn: an antler tine, hollowed and curved, a leather band, its bell opening at the top right."""
    a, b, c = hexc("edd6a1"), hexc("d4b37a"), hexc("b99260")
    leather, dark = hexc("9d704b"), hexc("785439")
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    p0, p1, p2 = (3.0, 13.0), (2.5, 4.5), (12.0, 3.5)
    steps = 200
    for i in range(steps + 1):
        t = i / steps
        x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0]
        y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1]
        w = 0.6 + 1.9 * t ** 1.4
        for yy in range(16):
            for xx in range(16):
                d = ((xx + 0.5 - x) ** 2 + (yy + 0.5 - y) ** 2) ** 0.5
                if d <= w:
                    side = (yy + 0.5 - y) - (xx + 0.5 - x) * 0.3
                    col = a if side < -0.4 else (b if side < 0.5 else c)
                    if 0.40 < t < 0.52:
                        col = leather if side < 0.3 else dark
                    if t > 0.97 and d < w * 0.55:
                        col = dark  # the bell's mouth
                    im.putpixel((xx, yy), col)
    out = im.copy()
    for y in range(16):
        for x in range(16):
            if im.getpixel((x, y))[3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if 0 <= x + dx < 16 and 0 <= y + dy < 16 and im.getpixel((x + dx, y + dy))[3] > 0:
                        out.putpixel((x, y), OUT)
                        break
    # a turquoise bead on the band
    out.putpixel((4, 8), hexc("5fe8d6"))
    return out


def fronde_sechee():
    # the frond's own shape, dried: dark teal-olive, a dim glow left at the tips
    src = load("block/lumen_frond")
    pal = {"#2fc8b8": hexc("2f6a5c"), "#7ff8ec": hexc("4f8f72"), "#e8fffc": hexc("9fd8b8")}
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            p = src.getpixel((x, y))
            if p[3] > 0:
                key = "#%02x%02x%02x" % p[:3]
                im.putpixel((x, y), pal.get(key, hexc("3f7a64")))
    # dark outline around the shape
    out = im.copy()
    for y in range(16):
        for x in range(16):
            if im.getpixel((x, y))[3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if 0 <= x + dx < 16 and 0 <= y + dy < 16 and im.getpixel((x + dx, y + dy))[3] > 0:
                        out.putpixel((x, y), OUT)
                        break
    return out


def bloc_frondes(top):
    r = random.Random(11 if top else 12)
    base = [hexc("2f5e52"), hexc("355f50"), hexc("2b5648"), hexc("3a6b58")]
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if top:
                # a coil, like a dried kelp block seen from above
                cx, cy = x - 7.5, y - 7.5
                d = (cx * cx + cy * cy) ** 0.5
                ring = int(d * 1.3) % 2
                c = base[r.randrange(4)]
                c = shade(c, 1.15 if ring else 0.8)
                if d > 7.3:
                    c = shade(base[0], 0.7)
            else:
                # the fronds laid lengthwise, two bindings
                col = x % 3
                c = shade(base[r.randrange(4)], (1.12, 0.92, 0.78)[col])
                if y in (3, 12):
                    c = hexc("6b5a3a")
                elif y in (2, 4, 11, 13):
                    c = shade(c, 0.85)
            im.putpixel((x, y), c)
    # a few pale glows left in the dried fronds
    for i in range(5 if top else 6):
        x, y = r.randrange(1, 15), r.randrange(1, 15)
        if not top and y in (2, 3, 4, 11, 12, 13):
            continue
        im.putpixel((x, y), hexc("8fd8bf"))
    return im


def mousse_douce_bloc():
    r = random.Random(5)
    pal = [hexc("4d7447"), hexc("557c4c"), hexc("75934d"), hexc("6a8a4b"), hexc("5a8150")]
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), pal[r.randrange(5)])
    # soft tufts: light tops, dark undersides
    for i in range(14):
        x, y = r.randrange(0, 16), r.randrange(0, 16)
        im.putpixel((x, y), hexc("a9b569"))
        im.putpixel((x, (y + 1) % 16), hexc("3c5d3b"))
    # two little pale flowers
    for x, y in ((4, 5), (11, 11)):
        im.putpixel((x, y), hexc("f2ecd0"))
        im.putpixel((x, y + 1), hexc("ffdf89"))
    return im


# ---------------------------------------------------------------- the Selenian soil, tilled and trodden

def farmland(moist):
    soil = load("block/selenian_soil")
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            p = soil.getpixel((x, y))
            # furrows: 4 rows, ridge lighter, trough darker (vanilla farmland's rhythm)
            k = (1.12, 1.0, 0.82, 0.7)[y % 4]
            c = shade(p, k * (0.72 if moist else 1.0))
            if moist:
                c = (max(0, c[0] - 8), c[1], min(255, c[2] + 6), 255)
            im.putpixel((x, y), c)
    return im


def path_top():
    soil = load("block/selenian_soil")
    grass = load("block/selenian_grass_block_top")
    r = random.Random(3)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            p = soil.getpixel((x, y))
            # trodden: the soil, lighter and smoother, the grass left on the edges
            c = shade(p, 1.18)
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0 and r.random() < 0.7 or edge == 1 and r.random() < 0.2:
                c = shade(grass.getpixel((x, y)), 0.85)
            im.putpixel((x, y), c)
    return im


def path_side():
    side = load("block/selenian_grass_block_side")
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    # 15/16 high: the side texture shifted down by one pixel, the trodden top lighter
    for y in range(1, 16):
        for x in range(16):
            im.putpixel((x, y), side.getpixel((x, y - 1)))
    for x in range(16):
        im.putpixel((x, 1), shade(load("block/selenian_soil").getpixel((x, 0)), 1.18))
    return im


if __name__ == "__main__":
    save(poudre_ramure(), "item/poudre_ramure")
    save(cor_patre(), "item/cor_patre")
    save(fronde_sechee(), "item/fronde_sechee")
    save(bloc_frondes(True), "block/bloc_frondes_sechees_top")
    save(bloc_frondes(False), "block/bloc_frondes_sechees_side")
    save(mousse_douce_bloc(), "block/bloc_mousse_douce")
    save(farmland(False), "block/selenian_farmland")
    save(farmland(True), "block/selenian_farmland_moist")
    save(path_top(), "block/selenian_path_top")
    save(path_side(), "block/selenian_path_side")
