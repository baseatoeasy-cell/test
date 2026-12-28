"""v2.45.0 - what is drawn for the hearth of Vesh and the rifts: its stone, its embers, its flame that never repeats at the seam, its screen;
the shard and the key. python3 pixels.py [contact sheet]"""
import os, sys, math, random
import numpy as np
from PIL import Image, ImageDraw
T = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'behemothmoon', 'textures')
h = lambda c, a=255: (int(c[:2], 16), int(c[2:4], 16), int(c[4:], 16), a)
OUT = {}


def put(name, im, meta=None):
    p = os.path.join(T, name + '.png'); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p); OUT[name] = im
    if meta: open(p + '.mcmeta', 'w').write(meta)


# ---- the stone: dark, a breath of plum, worn lighter at its upper edge, a few cracks
def pierre(seed, crack=None):
    r = random.Random(seed); pal = ['17101c', '1f1626', '281d31', '33263d', '40304a']; im = Image.new('RGBA', (16, 16)); g = np.array([[r.random() for _ in range(16)] for _ in range(16)])
    g = (g + np.roll(g, 1, 1) + np.roll(g, 1, 0) + np.roll(g, -1, 1)) / 4
    for y in range(16):
        for x in range(16):
            v = 1 + int(g[y, x] * 4.6 - 0.6); v = max(0, min(3, v)); v = 4 if y == 0 else 0 if y == 15 else min(4, v + 1) if x == 0 else max(0, v - 1) if x == 15 else v
            im.putpixel((x, y), h(pal[v]))
    for path in ([(3, 2), (4, 3), (4, 4), (5, 5), (5, 6), (4, 7), (5, 8)], [(12, 13), (11, 12), (11, 11), (10, 10), (11, 9), (12, 8)], [(9, 3), (10, 4), (11, 4)]):
        for x, y in path: im.putpixel((x, y), h(crack or '0c0710'))
    if crack:
        for x, y in ((4, 3), (5, 6), (11, 11), (10, 4)): im.putpixel((x, y), h('ffb0dc'))
    return im


put('block/foyer_pierre', pierre(5)); put('block/foyer_pierre_ardente', pierre(5, 'e0207c'))
# ---- the claws: horn, pale at its tip
im = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        k = ['6a4a52', '58404a', '4a3542', '3c2b38', '30222e', '261a26', '1f1520'][min(6, y // 2)]; im.putpixel((x, y), h(k if (x * 7 + y * 3) % 5 else '1a1119'))
        if y < 2: im.putpixel((x, y), h('d8b8b0' if (x + y) % 3 else 'b8948e'))
put('block/foyer_griffe', im)
# ---- the seal on its front: a crescent held by a claw, dead then alive
S = '''
................
................
.....aaaaaa.....
....abbbbbba....
...abccccccba...
..abccaaaaccba..
..abca....acba..
..abca.dd.acba..
..abca.dd.acba..
..abccaaaaccba..
...abccccccba...
....abbbbbba....
.....aaaaaa.....
......a..a......
................
................'''.strip('\n').split('\n')
for n, pal in (('foyer_sceau', dict(a='120a16', b='4a3440', c='2a1c2c', d='5a2a44')), ('foyer_sceau_ardent', dict(a='2a0a1e', b='b8145e', c='ff53a1', d='ffd8f0'))):
    im = pierre(9)
    for y, r in enumerate(S):
        for x, c in enumerate(r):
            if c != '.': im.putpixel((x, y), h(pal[c]))
    put('block/' + n, im)


# ---- noise that comes back upon itself, for the flame and the embers
def bruit(w, hh, cell, seed):
    r = np.random.RandomState(seed); g = r.rand(hh // cell, w // cell); Y, X = np.mgrid[0:hh, 0:w] / cell; x0, y0 = X.astype(int), Y.astype(int); fx, fy = X - x0, Y - y0; fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    G = lambda y, x: g[y % g.shape[0], x % g.shape[1]]
    return (G(y0, x0) * (1 - fx) + G(y0, x0 + 1) * fx) * (1 - fy) + (G(y0 + 1, x0) * (1 - fx) + G(y0 + 1, x0 + 1) * fx) * fy


N = 32; im = Image.new('RGBA', (16, 16 * N), (0, 0, 0, 0)); pal = ['6a0c46', 'a8145e', 'db166f', 'ff3f94', 'ff7cc0', 'ffc4e8', 'ffffff']
LANGUES = [(7.5, 3.6, 14.2, 1.6, 1, 0.0), (3.6, 2.6, 9.2, 2.4, 2, 1.9), (11.6, 2.6, 10.4, 2.2, 2, 4.0), (9.6, 1.8, 12.0, 2.6, 3, 2.7)]  # foot, half width, height, how much it leaps, how fast, when
for f in range(N):
    a = 2 * math.pi * f / N
    for y in range(16):
        for x in range(16):
            up = 15.5 - y; v = -1
            for cx, w, hh, saut, vite, ph in LANGUES:
                top = hh + saut * math.sin(a * vite + ph); k = up / top
                if k < 1: v = max(v, 1 - abs(x - cx - 1.5 * k * math.sin(a * vite * 1 - up * 0.42 + ph)) / (w * (1 - k) ** 0.62 * (1 + 0.25 * math.sin(k * math.pi)) + 0.35) - 0.25 * k)
            if v > 0: im.putpixel((x, f * 16 + y), h(pal[min(6, int((v * 0.85 + 0.30 * (1 - up / 15)) * 7))]))
    for i in range(3):  # sparks
        q = (f * 2 + i * 21) % 64; x, y = int(3 + i * 4.6 + 1.3 * math.sin(q * 0.4)), 13 - q // 3
        if 0 <= y < 6: im.putpixel((x, f * 16 + y), h(pal[4]))
put('block/foyer_flamme', im, '{"animation":{"frametime":2,"interpolate":false}}')
for n, on in (('foyer_braises', 0), ('foyer_braises_ardentes', 1)):
    F = 16 if on else 1; C = bruit(16, 16, 2, 11); D = bruit(16, 32, 4, 21); im = Image.new('RGBA', (16, 16 * F)); p = ['2a0818', '7a0f48', 'd01a70', 'ff5aa8', 'ffc0e4'] if on else ['0d080f', '150d18', '1e1420', '281a2a', '32222f']
    for f in range(F):
        for y in range(16):
            for x in range(16):
                v = C[y, x] * 0.7 + (0.38 * D[(y + 2 * f) % 32, x] if on else 0.2); im.putpixel((x, f * 16 + y), h(p[max(0, min(4, int(v * 5.2 - 0.6)))]))
    put('block/' + n, im, '{"animation":{"frametime":3,"interpolate":true}}' if on else None)

# ---- its screen, in the game's own grey
g = Image.new('RGBA', (256, 256), (0, 0, 0, 0)); d = ImageDraw.Draw(g)
def panneau(x0, y0, x1, y1):
    d.rectangle((x0, y0, x1, y1), fill=h('c6c6c6')); d.line((x0 + 2, y0, x1 - 3, y0), fill=h('000000')); d.line((x0, y0 + 2, x0, y1 - 3), fill=h('000000')); d.line((x0 + 3, y1, x1 - 2, y1), fill=h('000000')); d.line((x1, y0 + 3, x1, y1 - 2), fill=h('000000'))
    d.rectangle((x0 + 1, y0 + 1, x1 - 3, y0 + 2), fill=h('ffffff')); d.rectangle((x0 + 1, y0 + 1, x0 + 2, y1 - 3), fill=h('ffffff')); d.rectangle((x0 + 3, y1 - 2, x1 - 1, y1 - 1), fill=h('555555')); d.rectangle((x1 - 2, y0 + 3, x1 - 1, y1 - 1), fill=h('555555'))
    for q in ((x0, y0), (x0 + 1, y0), (x0, y0 + 1), (x1, y0), (x1 - 1, y0), (x1, y0 + 1), (x0, y1), (x0 + 1, y1), (x0, y1 - 1), (x1, y1), (x1 - 1, y1), (x1, y1 - 1)): g.putpixel(q, (0, 0, 0, 0))
    for q in ((x0 + 1, y0 + 1), (x1 - 1, y0 + 1), (x0 + 1, y1 - 1), (x1 - 1, y1 - 1)): g.putpixel(q, h('000000'))
def creux(x, y, w, hh, fond='8b8b8b'):
    d.rectangle((x, y, x + w - 1, y + hh - 1), fill=h(fond)); d.line((x, y, x + w - 2, y), fill=h('373737')); d.line((x, y, x, y + hh - 2), fill=h('373737')); d.line((x + 1, y + hh - 1, x + w - 1, y + hh - 1), fill=h('ffffff')); d.line((x + w - 1, y + 1, x + w - 1, y + hh - 1), fill=h('ffffff'))
panneau(0, 0, 175, 165); creux(25, 46, 18, 18)
for r in range(3):
    for c in range(9): creux(7 + c * 18, 83 + r * 18, 18, 18)
for c in range(9): creux(7 + c * 18, 141, 18, 18)
creux(147, 16, 18, 54, '1c1220')
for i in range(1, 4): d.line((148, 16 + i * 13, 151, 16 + i * 13), fill=h('4a3450'))
for y in range(52):
    k = y / 51; a, b = (255, 196, 236), (150, 10, 84); col = tuple(int(a[i] + (b[i] - a[i]) * k) for i in range(3))
    for x in range(16): g.putpixel((176 + x, y), (*[min(255, int(v * (1.12 if x in (3, 4) else 0.86 if x > 12 else 1))) for v in col], 255))
fl = im_f = OUT['block/foyer_flamme'].crop((0, 16 * 5, 16, 16 * 6)).resize((20, 24), Image.NEAREST)
g.paste(fl, (192, 0), fl); sil = Image.new('RGBA', fl.size, h('9a9a9a')); g.paste(sil, (24, 19), fl)
put('gui/foyer_de_vesh', g)

# ---- the shard of a rift, the key of the worlds
def ascii_(m, pal):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, r in enumerate(m.strip('\n').split('\n')):
        for x, c in enumerate(r):
            if c != '.': im.putpixel((x, y), h(pal[c]))
    return im
put('item/liens/eclat_de_faille', ascii_('''
................
..........aa....
.........aba....
........abba....
.......abcba..a.
......abcdba.aba
.....abcdeba.aa.
.a..abcdeeba....
aba.abdeefca....
.a..abdefdba....
....abcddba.....
.....abccba.....
......abba..aa..
.......aa..aba..
............a...
................''', dict(a='1a0b2c', b='5a2a9a', c='8f4ae0', d='58c8e8', e='c8f4ff', f='ffffff')))
put('item/liens/cle_des_mondes', ascii_('''
................
...aaaa.........
..abbbba........
.abcaacba.......
.aca17aca.......
.aba26aba.......
.abca5bca.......
..abbbbba.......
...aaabcba......
......abcba.....
.......abcba....
........abcbaa..
.........abcbca.
..........abcca.
.........acaaa..
..........a.....''', {'a': '1c1024', 'b': 'c08a34', 'c': 'ffe08a', '1': 'ff6a1e', '2': 'b060ff', '5': '46d08a', '6': '86d4ff', '7': 'ffffff'}))
if len(sys.argv) > 1:
    k = 9; s = Image.new('RGBA', (16 * k * 7 + 30, 16 * k * 2 + 260), h('3a3a44')); x = y = 0
    for n, i in OUT.items():
        if n.startswith('gui'): s.paste(i.resize((256, 256)), (0, 16 * k * 2 + 4), i); continue
        i = i.crop((0, 16 * 5 if i.height > 90 else 0, 16, 16 * 5 + 16 if i.height > 90 else 16)).resize((16 * k, 16 * k), Image.NEAREST); s.paste(i, (x, y), i); x += 16 * k + 4
        if x > 16 * k * 6 + 20: x = 0; y += 16 * k + 4
    s.save(sys.argv[1])
