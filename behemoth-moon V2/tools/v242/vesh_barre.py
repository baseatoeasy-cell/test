# v2.42.0 - the Moon of Vesh's own bar (client/VeshBarre): 252 x 50. The moon in the middle, a wing of dark metal on each side, three anchors hanging below
import math, os, random
from PIL import Image
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src/main/resources/assets/behemothmoon/textures/gui/vesh_barre.png")
W, H, CX, CY, R = 252, 50, 126, 20, 17
rnd = random.Random(77)
im = Image.new("RGBA", (256, 192), (0, 0, 0, 0)); P = im.load()
def put(x, y, c, a=255):
    if 0 <= x < 256 and 0 <= y < 192: P[x, y] = (*[max(0, min(255, int(v))) for v in c], a)
def mix(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))
NOIR, OMBRE, ACIER, CLAIR, ROSE, PALE = (10, 5, 14), (30, 15, 36), (62, 34, 66), (128, 82, 124), (214, 34, 104), (255, 150, 190)
# --- the wings: a blade that thins out to its tip, notched at each half (a quarter of her life)
for x in range(0, 112):
    u = x / 111                                  # 0 the tip, 1 against the moon
    top = 16 - 2 - round(2.2 * u) - (2 if x in (56, 57, 58) else 0) - (1 if x in (55, 59) else 0)
    bot = 24 + 2 + round(1.6 * u) + (2 if x in (56, 57, 58) else 0) + (1 if x in (55, 59) else 0)
    if x < 13:                                   # the tip: a crescent claw
        k = x / 13; top = round(20 - 1 - 5.5 * math.sin(k * math.pi / 2)); bot = round(20 + 1 + 5 * math.sin(k * math.pi / 2) ** 1.4)
    for y in range(top, bot):
        if x >= 14 and 16 <= y < 24: continue    # (what is left of her shows through)
        e = min(y - top, bot - 1 - y)
        c = NOIR if e == 0 or x == 0 else mix(CLAIR, ACIER, 0.35) if y - top == 1 else ACIER if y < 20 else OMBRE
        c = tuple(v + rnd.randint(-4, 4) for v in c)
        for X in (x, W - 1 - x): put(X, y, c)
    for X in (x, W - 1 - x):
        if x >= 13:
            put(X, 15, NOIR); put(X, 24, NOIR)
for x in range(13, 109):                         # veins of rose light in the metal
    if (x * 7) % 23 < 9:
        for X in (x, W - 1 - x): put(X, 14 - round(2.2 * x / 111) + 1, mix(ROSE, PALE, 0.2 + 0.3 * ((x * 5) % 7) / 7))
for X in (57, W - 58):
    for y, c in ((12, PALE), (13, ROSE), (26, ROSE), (27, PALE)): put(X, y, c)
for x0, h, q in ((26, 4, 1), (42, 6, 2), (74, 5, 2), (92, 9, 3)):  # thorns on the back of the blade, leaning to the moon
    for i in range(h):
        y = 13 - round(2.2 * x0 / 111) - i; a, b = round(x0 - q + i * 0.9), round(x0 + q + 2 + i * 0.35)
        for x in range(a, max(a, b) + 1):
            for X in (x, W - 1 - x): put(X, y, NOIR if x in (a, max(a, b)) or i == h - 1 else mix(ACIER, CLAIR, i / h * .6))
# --- the ring that holds the moon
for y in range(0, 44):
    for x in range(CX - 24, CX + 24):
        d = math.hypot(x + .5 - CX, y + .5 - CY - .5); a = math.atan2(y - CY, x - CX)
        if R + 0.4 <= d < R + 4.6:
            k = (d - R - .4) / 4.2; n = 0.5 - 0.5 * math.sin(a + 0.9)
            c = NOIR if k < .18 or k > .82 else mix(OMBRE, CLAIR, n * (0.55 + 0.45 * (1 - abs(k - .5) * 2)))
            put(x, y, c)
for i in range(12):                              # twelve notches: the hours of the night
    a = i * math.pi / 6; x, y = CX + math.cos(a) * (R + 2.5), CY + .5 + math.sin(a) * (R + 2.5); put(int(x), int(y), PALE if i % 3 == 0 else ROSE)
# --- three hooks under it, for the anchors
for dx in (-26, 0, 26):
    x = CX + dx; y0 = 27 if dx else 41
    for y in range(y0, y0 + (6 if dx else 2)): put(x, y, ACIER if y % 2 else NOIR); 
# --- the moon herself (0,52)-(34,86): dark stone; her veins beside (36,52): added, they beat; broken: (72,52)
pts = [(rnd.uniform(-1.15, 1.15), rnd.uniform(-1.15, 1.15)) for _ in range(26)] + [(0, 0)]
S = 2 * R
for y in range(S):
    for x in range(S):
        u, v = (x + .5) / R - 1, (y + .5) / R - 1; d = math.hypot(u, v)
        if d > 1: continue
        z = math.sqrt(1 - d * d); f = 1 + 0.25 * (1 - z); U, V = u * f, v * f
        ds = sorted(((U - a) ** 2 + (V - b) ** 2, i) for i, (a, b) in enumerate(pts)); e = math.sqrt(ds[1][0]) - math.sqrt(ds[0][0]); i = ds[0][1]
        lum = 0.35 + 0.65 * max(0, -0.45 * u - 0.55 * v + 0.7 * z)
        c = mix((26, 10, 40), (112, 44, 128), lum * (0.62 + 0.38 * ((i * 37) % 11) / 11))
        trou = d < 0.27
        put(x, 52 + y, (6, 0, 8) if trou else c)
        g = max(0, 1 - e / 0.105); h = max(0, 1 - abs(d - 0.32) / 0.09); g = max(g if d > .3 else 0, h)
        if g > .12: put(36 + x, 52 + y, mix(ROSE, (255, 226, 240), g ** 1.6), int(255 * min(1, g * 1.25)))
        b = max(0, (d - .82) / .18)
        if b > 0: put(72 + x, 52 + y, mix(ROSE, PALE, b), int(170 * b))
# --- anchors 9 x 13: whole (110,52), broken (122,52), the right arm's crown (134,52) 13 x 13
A = [".....#...", "....###..", "...#.#.#.", "....###..", ".....#...", "..#..#..#", ".##..#.##", "###..#.###"[:9], ".##..#.##", ".###.###.", "..#####..", "...###...", "....#...."]
A = ["....#....", "...###...", "...#.#...", "...###...", "....#....", ".#######.", "....#....", "....#....", "#...#...#", "##..#..##", ".##.#.##.", "..#####..", "....#...."]
for y, l in enumerate(A):
    for x, k in enumerate(l):
        if k == "#":
            put(110 + x, 52 + y, mix(PALE, ROSE, y / 13)); br = (x + y * 2) % 7 == 0 or y in (6, 7) and x == 4
            if not br: put(122 + x + (1 if y > 6 else 0), 52 + y, mix((74, 44, 72), (40, 22, 44), y / 13))
C = ["#.....#.....#", "##...###...##", "###.#####.###", "#############", "#############", ".###########.", ".#.##.#.##.#.", ".###########.", "..#########.."]
for y, l in enumerate(C):
    for x, k in enumerate(l):
        if k == "#": put(134 + x, 54 + y, mix(PALE, ROSE, y / 9))
# --- what fills the wings: a slow rose and violet tide, 128 x 8, twice (0,96) (0,112); it repeats without a seam
for band, y0 in ((0, 96), (1, 112)):
    for y in range(8):
        for x in range(128):
            t = 2 * math.pi * x / 128
            n = 0.5 + 0.22 * math.sin(3 * t + y * .7 + band * 2) + 0.18 * math.sin(7 * t - y * 1.1 + band) + 0.12 * math.sin(13 * t + y * 1.9)
            n = max(0, min(1, n)); ed = 1 - abs(y - 3.2) / 5.5
            if band == 0: put(x, y0 + y, mix((96, 10, 86), mix(ROSE, PALE, max(0, n - .55) * 1.6), n * ed + .12))
            else: put(x, y0 + y, (255, 206, 228), int(255 * max(0, n - .66) * 2.2 * ed))
im.save(OUT, optimize=False)
if __name__ == "__main__":                       # a look at it, put together
    v = Image.new("RGBA", (W + 8, 70), (52, 20, 44, 255)); v2 = Image.new("RGBA", v.size, (52, 20, 44, 255))
    for k, (vv, vie, brok) in enumerate(((v, .8, 0), (v2, .42, 2))):
        for side in (0, 1):
            n = round(98 * vie)
            for i in range(n):
                for y in range(8):
                    X = 14 + 97 - i if side == 0 else W - 1 - (14 + 97 - i); vv.putpixel((4 + X, 4 + 16 + y), P[i % 128, 96 + y])
            for i in range(n, 98):
                for y in range(8):
                    X = 14 + 97 - i if side == 0 else W - 1 - (14 + 97 - i); vv.putpixel((4 + X, 4 + 16 + y), (14, 6, 16, 255))
        vv.alpha_composite(im.crop((0, 0, W, H)), (4, 4)); vv.alpha_composite(im.crop((0, 52, 34, 86)), (4 + CX - 17, 4 + CY - 16)); vv.alpha_composite(im.crop((36, 52, 70, 86)), (4 + CX - 17, 4 + CY - 16)); vv.alpha_composite(im.crop((72, 52, 106, 86)), (4 + CX - 17, 4 + CY - 16))
        for j, dx in enumerate((-26, 0, 26)):
            q = 110 if j >= brok else 122; vv.alpha_composite(im.crop((q, 52, q + 10, 65)), (4 + CX + dx - 4, 4 + (33 if dx else 43)))
    o = Image.new("RGBA", (W + 8, 140)); o.paste(v, (0, 0)); o.paste(v2, (0, 70)); o.resize((o.width * 4, o.height * 4), 0).convert("RGB").save("/tmp/vesh_barre.png")
