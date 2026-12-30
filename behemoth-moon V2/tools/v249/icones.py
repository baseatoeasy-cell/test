"""v2.49.0 - lot 7: the small pictures (black nickel, star glass, keel, oath, whistle, phial, module, cells, disks, focus, three glyphs) and the blocks (black nickel ore
and block, the fallen star, the Vesh Burner). python3 icones.py [preview.png]"""
import json, os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'v248'))
from forge import A
from icones import PAL, hexa
O = f"{A}/textures/item/alliances"; os.makedirs(O, exist_ok=True)
# black nickel: a cold black with green-gold lights; star glass: white, cyan, violet; vesh: black and magenta
P = dict(PAL); P.update({"1": "0c0f12", "2": "1b2126", "3": "2f3a40", "4": "4c5c60", "5": "7d9490", "6": "b9d2c0", "7": "e8f6d8", "a": "0d2b3e", "A": "1c6a8c", "q": "58c8e8", "Q": "b8f4ff", "z": "5b3ea0", "Z": "b49cff",
                         "x": "4a0f30", "X": "a81c64", "h": "f0509c", "H": "ffc0e0", "d": "4a0a12", "D": "8c1420", "i": "c8283a", "I": "ff7080", "+": "241018"})
ART = {
"raw_black_nickel": """
................
.....11111......
....1343211.....
...134532221....
..1355432243111.
..13443122455431
.112321122344321
1343211233222321
1454321345432221
1344321234431211
.12322112332111.
.11222332211....
..1234432221....
...11332211.....
.....1111.......
................
""", "black_nickel_ingot": """
................
................
................
.........11111..
......1115555471
...1115555666451
1115555666654431
1756666655443321
1566655444332211
1355444333221111
124433322211113.
12332221111331..
1222111133311...
.11113333111....
...111111.......
................
""", "verre_d_etoile": """
.......ww.......
.......wQ.......
......aQQa......
......aQqa......
.....aQwqAa.....
.....aQqqAa.....
...aaQwQqAAaa...
wQQQwwwQqqAAzzZw
wQqqqQQwqAAzzzZw
...aaqqQAAzaa...
.....aqqAza.....
.....aqAAza.....
......aAza......
......aZza......
.......ZZ.......
.......ww.......
""", "quille_selenite": """
................
..............k.
............kkTk
..........kkTtk.
........kkTttJk.
......kkTttJJk..
.k..kkTttJJjk...
kGkkTttJJJjk....
kyGTtwJJjjGk....
kGyttJJjkkyGk...
.kGyGjkk.kGyGk..
..kGyGk...kGyGk.
...kGyGk...kGyk.
....kGyGk...kk..
.....kGyk.......
......kk........
""", "serment_legionnaire": """
..kkkkkkkkkkkk..
.kCCcCCCCCCcCCk.
kCcBCCCCCCCCBcCk
kCckkkkkkkkkkcCk
.kkCCDDCCDDCCkk.
..kCDiiCCiiDCk..
..kCDCiDDiCDCk..
..kCCCDiiDCCCk..
..kCDCiDDiCDCk..
..kCDiiCCiiDCk..
..kCCDDCCDDCCk..
.kkCCCCCCCCCCkk.
kCckkkkDDkkkkcCk
kCcBCCkiikCCBcCk
.kCCcCkIIkCcCCk.
..kkkk.kk.kkkk..
""", "sifflet_picore_lune": """
................
...........kkk..
..........klZlk.
.........klZwZk.
........kSlZlk..
.......kSlllk...
......kSlllk....
.....kSkllk.kyk.
....kSlllk..kGk.
...kSlkllk...k..
..kSlllk....kGk.
.kSllkk....kyk..
kzSlk...kkkGk...
kZzk..kkGyGk....
.kkkkkGykkk.....
.....kkk........
""", "sang_ysmera": """
......kkkk......
.....kGyyGk.....
......kCBk......
......kyGk......
.....kkllkk.....
....klD..Dlk....
...klDiiiiDlk...
..klDiIiiiiDlk..
..kDiIIiiDiiDk..
.kDiiIiiiiDiiDk.
.kDiiiiyyiiDiDk.
.kdDiiyYYyiiDdk.
..kDdiiyyiiDdk..
..kkdDDiiDDdkk..
...kkddddddkk...
.....kkkkkk.....
""", "module_lunaire": """
.11111111111111.
1355555555555531
1522222222222251
152222llll222251
15222lZZll222251
1522lZlk22222251
1522lZk222222251
1522lZk22jTj2251
1522lZlk2jtj2251
15222lZZllj22251
152222llll222251
1522222222222251
1355555555555531
.11111111111111.
..1y1.1y1.1y1...
..1G1.1G1.1G1...
""", "composant_heliorite": """
.....111111.....
...1133333311...
..135GGGGGG531..
..13GyyyyyyG31..
.13GyYYYYYYyG31.
13GyYk1kk1kYyG31
13GyY1TttT1YyG31
13GyYktTTtkYyG31
13GyYktTTtkYyG31
13GyY1TttT1YyG31
13GyYk1kk1kYyG31
.13GyYYYYYYyG31.
..13GyyyyyyG31..
..135GGGGGG531..
...1133333311...
.....111111.....
""", "cellule_heliorite": """
................
..111111111111..
.13555555555531.
.15aaaaaaaaaa51.
.15aGyyyyyyGa51.
.15ayYwYYYYya51.
.15ayYYYYYYya51.
.15aGyyyyyyGa51.
.15aaaaaaaaaa51.
.15322322322351.
.15344344344351.
.1532T32t32T351.
.15344344344351.
.13555555555531.
..111111111111..
................
""", "cellule_heliorite_fluide": """
................
..111111111111..
.13555555555531.
.15aaaaaaaaaa51.
.15aGyyyyyyGa51.
.15ayQwQQqQya51.
.15aqQQqqAqqa51.
.15aAqqAAqAAa51.
.15aaaaaaaaaa51.
.15322322322351.
.15344344344351.
.1532q32Q32q351.
.15344344344351.
.13555555555531.
..111111111111..
................
""", "disque_heliorite": """
................
.11111111111111.
.14444444444441.
.142yyyyyyyy241.
.142yYYwwYYy241.
.142yYGGGGYy241.
.142yYGkkGYy241.
.142yYGkkGYy241.
.142yYGGGGYy241.
.142yYYYYYYy241.
.142yyyyyyyy241.
.14222222222241.
.1433T33333G341.
.14444444444441.
.11111111111111.
................
""", "disque_heliorite_fluide": """
................
.11111111111111.
.14444444444441.
.142yyyyyyyy241.
.142yQQwwQQy241.
.142yQqqqqQy241.
.142yqqAAqqy241.
.142yqAAAAqy241.
.142yAAaaAAy241.
.142yAaaaaAy241.
.142yyyyyyyy241.
.14222222222241.
.1433q33333G341.
.14444444444441.
.11111111111111.
................
""", "focus_ecarlate": """
......kkkk......
....kkGyyGkk....
...kGyGkkGyGk...
..kGykkddkkyGk..
.kGykdDDDDdkyGk.
.kyGkDiiiiDkGyk.
kGkkDiIkkIiDkkGk
kyk+DikIIkiD+kyk
kyk+DiIIIIiD+kyk
kGkkDikIIkiDkkGk
.kyGkDikkiDkGyk.
.kGykdDiiDdkyGk.
..kGykkddkkyGk..
...kGyGkkGyGk...
....kkGyyGkk....
......kkkk......
""", "glyph_sceau_de_sang": """
................
.CCCCCCCCCCCCCC.
.CcccccccccccCB.
.CcccccDDccccCB.
.CccccDiiDcccCB.
.CcccDiIIiDccCB.
.CccDiIiiIiDcCB.
.CccDiDiiDiDcCB.
.CcDDDDiiDDDDCB.
.CccDiDiiDiDcCB.
.CccDiIiiIiDcCB.
.CcccDiIIiDccCB.
.CccccDiiDcccCB.
.CCCCCCDDCCCCCB.
.BBBBBBBBBBBBBB.
................
""", "glyph_lumiere_de_jade": """
................
.CCCCCCCCCCCCCC.
.CccccccjccccCB.
.CcccjccTccjcCB.
.CccccjcTcjccCB.
.CcccccjtjcccCB.
.CccccjtTtjccCB.
.CjTTttTwTttTjB.
.CccccjtTtjccCB.
.CccccejtjeccCB.
.CcccejcTcjecCB.
.CccejccTccjeCB.
.CceEcccjcccEeB.
.CCCeEEEEEEeCCB.
.BBBBBBBBBBBBBB.
................
""", "glyph_maree_lunaire": """
................
.CCCCCCCCCCCCCC.
.CccccczzzcccCB.
.CccccZZzccccCB.
.CcccZZzcccccCB.
.CcccZZzcccccCB.
.CcccZZzcccccCB.
.CccccZZzccnnCB.
.CnnccczzznNNnB.
.CNNnccccnNqqNB.
.CqqNnnnnNqQqNB.
.CQqqNNNNqQqNnB.
.CnNNqqqqqNNnCB.
.CCnnnNNNnnnCCB.
.BBBBBBBBBBBBBB.
................
"""}


def draw(s, pal=P):
    r = s.strip("\n").split("\n"); a = np.zeros((16, 16, 4), "u1"); assert len(r) == 16, len(r)
    for y, l in enumerate(r):
        assert len(l) == 16, (y, l, len(l))
        for x, c in enumerate(l):
            if c != ".": a[y, x] = (*hexa(pal[c]), 255)
    return a


def item(n, tex): json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": tex}}, open(f"{A}/models/item/{n}.json", "w"))
def cube(n): json.dump({"parent": f"behemothmoon:block/{n}"}, open(f"{A}/models/item/{n}.json", "w"))
def states(n, v): json.dump({"variants": v}, open(f"{A}/blockstates/{n}.json", "w"))


def ore():
    """Black nickel in the deep lunar stone: near-black nuggets with a cold gold-green light at their edge."""
    base = Image.open(f"{A}/textures/block/deep_lunar_stone.png").convert("RGBA"); W = base.size[0]; k = W // 16; a = np.asarray(base).copy(); g = np.zeros_like(a)
    spots = ["......11........", ".....1251.......", "....124641..11..", "....13431..1231.", ".....111..12463.", "..........1345..", ".11........11...", "1241............", "13631....111....", ".1341...12531...", "..11....14641...", "........12431...",
             "...11....111....", "..1251......11..", "..13461....1351.", "...111......11.."]
    r = np.random.default_rng(3)
    for y, l in enumerate(spots):
        for x, c in enumerate(l[:16]):
            if c == ".": continue
            for j in range(k):
                for i in range(k):
                    v = np.array(hexa(P[c]), float) * (1 + .08 * r.standard_normal()); a[y * k + j, x * k + i] = (*np.clip(v, 0, 255), 255)
                    if c == "6": g[y * k + j, x * k + i] = (*hexa("d8ffc0"), 255); a[y * k + j, x * k + i, :3] = hexa("b9d2c0")
    Image.fromarray(a, "RGBA").save(f"{A}/textures/block/black_nickel_ore.png"); Image.fromarray(g, "RGBA").save(f"{A}/textures/block/black_nickel_ore_glow.png")
    m = json.load(open(f"{A}/models/block/deep_sanguinite_ore.json")); m["textures"] = {"particle": "behemothmoon:block/black_nickel_ore", "all": "behemothmoon:block/black_nickel_ore", "glow": "behemothmoon:block/black_nickel_ore_glow"}
    json.dump(m, open(f"{A}/models/block/black_nickel_ore.json", "w")); cube("black_nickel_ore"); states("black_nickel_ore", {"": {"model": "behemothmoon:block/black_nickel_ore"}})


def block():
    r = np.random.default_rng(9); a = np.zeros((16, 16, 3)); c = [np.array(hexa(P[x]), float) for x in "12345"]
    for y in range(16):
        for x in range(16):
            e = min(x, y, 15 - x, 15 - y); v = c[2] if e > 1 else c[3] if (x < 8) ^ (y >= 8) else c[1]
            if e == 0: v = c[4] if x == 0 or y == 0 else c[0]
            if e > 1: v = v * (1.18 - .02 * (x + y)) * (1 + .05 * r.standard_normal())
            if e > 1 and (x - y) % 7 == 0: v = v * 1.35
            a[y, x] = v
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)): a[y, x] = hexa(P["6"])
    Image.fromarray(np.clip(a, 0, 255).astype("u1")).save(f"{A}/textures/block/black_nickel_block.png")
    json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": "behemothmoon:block/black_nickel_block"}}, open(f"{A}/models/block/black_nickel_block.json", "w")); cube("black_nickel_block")
    states("black_nickel_block", {"": {"model": "behemothmoon:block/black_nickel_block"}})


def el(a, b, uv, rot=None, glow=False, t="#t", faces=("north", "south", "east", "west", "up", "down")):
    e = {"from": a, "to": b, "faces": {f: {"uv": uv[f] if isinstance(uv, dict) else uv, "texture": t} for f in faces}}
    if rot: e["rotation"] = rot
    if glow: e["forge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}; e["shade"] = False
    return e


def star():
    """The fallen star: scorched ground, five shards of glass, a heart of light."""
    r = np.random.default_rng(4); T = np.zeros((32, 32, 4), "u1"); T[..., 3] = 255; cols = ["1c6a8c", "58c8e8", "b8f4ff", "ffffff"]
    for y in range(16):  # a shard: bright down its middle, violet at its foot
        for x in range(8):
            u = abs(x - 3.5) / 4; v = np.array(hexa("ffffff" if u < .2 else "b8f4ff" if u < .5 else "58c8e8" if u < .8 else "2c8cb8"), float); w = y / 15
            v = v * (1 - .45 * w) + np.array(hexa("7a58d8"), float) * .45 * w; T[y, x, :3] = np.clip(v * (1 + .05 * r.standard_normal()), 0, 255)
    T[0:8, 8:16, :3] = hexa("ffffff"); T[1:7, 9:15, :3] = hexa("e8ffff")
    for y in range(16, 32):
        for x in range(16):
            d = np.hypot(x - 7.5, y - 23.5) / 8; v = np.array(hexa("58c8e8" if d < .25 else "2a2434" if d < .9 else "1a1622"), float) * (1 + .15 * r.standard_normal()); T[y, x, :3] = np.clip(v, 0, 255)
            if .3 < d < .95 and r.random() < .1: T[y, x, :3] = hexa("b49cff")
    Image.fromarray(T, "RGBA").save(f"{A}/textures/block/etoile_tombee.png")
    s, h, g = [0, 0, 4, 8], [4, 0, 8, 4], [0, 8, 8, 16]
    def shard(x, z, w, H, ax, an): return el([x - w / 2, .4, z - w / 2], [x + w / 2, H, z + w / 2], s, {"origin": [x, 0, z], "axis": ax, "angle": an}, True)
    e = [el([2, 0, 2], [14, .8, 14], g), shard(8, 8, 3.2, 13, "y", 45), shard(5.2, 7, 2.2, 9, "z", 22.5), shard(11, 8.8, 2.2, 8.4, "z", -22.5), shard(8, 5, 2, 7.6, "x", -22.5), shard(8.6, 11.2, 2, 8, "x", 22.5),
         shard(4.4, 10.8, 1.5, 5, "z", 22.5), shard(11.6, 5, 1.5, 5.4, "z", -22.5), el([6.6, 2, 6.6], [9.4, 4.8, 9.4], h, {"origin": [8, 3.4, 8], "axis": "y", "angle": 22.5}, True)]
    json.dump({"parent": "block/block", "ambientocclusion": False, "textures": {"t": "behemothmoon:block/etoile_tombee", "particle": "behemothmoon:block/etoile_tombee"}, "elements": e}, open(f"{A}/models/block/etoile_tombee.json", "w"))
    cube("etoile_tombee"); states("etoile_tombee", {"": [{"model": "behemothmoon:block/etoile_tombee", "y": y} for y in (0, 90, 180, 270)]})


def burner():
    """The Vesh Burner: a cage of black nickel on a scarlet foot; an ember of Vesh burns in it (its flames move), or a cold stone."""
    r = np.random.default_rng(6); T = np.zeros((32, 32, 4), "u1")
    def put(x, y, w, h, cols, k=.08):
        for j in range(h):
            for i in range(w): T[y + j, x + i] = (*np.clip(np.array(hexa(cols[r.integers(len(cols))]), float) * (1 + k * r.standard_normal()), 0, 255), 255)
    put(0, 0, 16, 16, ["1b2126", "20272d", "171c20"]); put(16, 0, 16, 8, ["2f3a40", "364349", "2a343a"]); put(16, 8, 8, 8, ["8c1420", "7a1018", "9c1a28"]); put(24, 8, 8, 8, ["a8762a", "b88434", "98681f"]); put(0, 16, 16, 16, ["2a1a30", "341f3c", "221428"])
    for x in range(16, 32): T[0, x] = (*hexa("7d9490"), 255); T[7, x] = (*hexa("0c0f12"), 255)
    for i in range(16): T[0, i] = T[i, 0] = (*hexa("4c5c60"), 255); T[15, i] = T[i, 15] = (*hexa("0c0f12"), 255)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)): T[y, x] = (*hexa("b9d2c0"), 255)
    put(16, 16, 8, 8, ["a81c64", "f0509c", "ffc0e0", "ffffff", "f0509c"]); put(24, 16, 8, 8, ["241018", "2e1622", "3a1c2c"])
    Image.fromarray(T, "RGBA").save(f"{A}/textures/block/bruleur_de_vesh.png")
    N = 16; F = np.zeros((16 * N, 16, 4), "u1")  # the flames, sixteen frames: tongues that climb and thin
    ph = r.random((5, 3)) * 6.283
    for n in range(N):
        t = n / N * 6.283
        for x in range(16):
            h = 8.6 + sum(np.sin(x * (.5 + .33 * k) + ph[k, 0] + t * (1 + k % 3)) * (2.4 - .4 * k) for k in range(4)) - .055 * (x - 7.5) ** 2
            for y in range(16):
                u = (15 - y) / max(1, h)
                if u < 1: F[n * 16 + y, x] = (*hexa("ffffff" if u < .18 else "ffc0e0" if u < .38 else "f0509c" if u < .64 else "a81c64" if u < .86 else "5b1450"), 255 if u < .86 else 190)
    Image.fromarray(F, "RGBA").save(f"{A}/textures/block/bruleur_de_vesh_feu.png"); json.dump({"animation": {"frametime": 2, "interpolate": True}}, open(f"{A}/textures/block/bruleur_de_vesh_feu.png.mcmeta", "w"))
    pl, ba, sg, go, em, ce = [0, 0, 8, 8], [8, 0, 16, 4], [8, 4, 12, 8], [12, 4, 16, 8], [8, 8, 12, 12], [12, 8, 16, 12]
    foot = [el([1, 0, 1], [15, 2, 15], pl), el([2, 2, 2], [14, 3.2, 14], sg), el([3, 3.2, 3], [13, 4.2, 13], pl)]
    cage = [el([x, 2, z], [x + 2, 13, z + 2], ba) for x in (1.4, 12.6) for z in (1.4, 12.6)] + [el([1.2, 12, 1.2], [14.8, 14, 3.4], ba), el([1.2, 12, 12.6], [14.8, 14, 14.8], ba), el([1.2, 12, 3.4], [3.4, 14, 12.6], ba), el([12.6, 12, 3.4], [14.8, 14, 12.6], ba)]
    cage += [el([7.2, 2.4, z], [8.8, 12.4, z + .8], go) for z in (1.6, 13.6)] + [el([x, 2.4, 7.2], [x + .8, 12.4, 8.8], go) for x in (1.6, 13.6)] + [el([x, 13.2, z], [x + 1.6, 14.6, z + 1.6], go) for x in (1.6, 12.8) for z in (1.6, 12.8)]
    ember = lambda on: [el([5.4, 4.2, 5.4], [10.6, 8.6, 10.6], em if on else ce, {"origin": [8, 6, 8], "axis": "y", "angle": 45}, on), el([6.6, 6, 6.6], [9.4, 10, 9.4], em if on else ce, {"origin": [8, 8, 8], "axis": "z", "angle": 22.5}, on)]
    def flame(ax): return [{**el(a, b, [0, 0, 16, 16], {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}, True, "#f", f)} for a, b, f in (([1.5, 4.2, 8], [14.5, 18, 8], ("north", "south")), ([8, 4.2, 1.5], [8, 18, 14.5], ("east", "west")))]
    for n, on in (("bruleur_de_vesh", False), ("bruleur_de_vesh_allume", True)):
        json.dump({"parent": "block/block", "render_type": "minecraft:cutout", "ambientocclusion": False, "textures": {"t": "behemothmoon:block/bruleur_de_vesh", "f": "behemothmoon:block/bruleur_de_vesh_feu", "particle": "behemothmoon:block/bruleur_de_vesh"},
                   "elements": foot + cage + ember(on) + (flame(0) if on else [])}, open(f"{A}/models/block/{n}.json", "w"))
    json.dump({"parent": "behemothmoon:block/bruleur_de_vesh_allume"}, open(f"{A}/models/item/bruleur_de_vesh.json", "w"))
    states("bruleur_de_vesh", {f"blaze={b}": {"model": "behemothmoon:block/bruleur_de_vesh" + ("" if b == "none" else "_allume")} for b in ("none", "smouldering", "fading", "kindled", "seething")})


def main():
    for n, s in ART.items(): Image.fromarray(draw(s), "RGBA").save(f"{O}/{n}.png"); item(n, f"behemothmoon:item/alliances/{n}")
    ore(); block(); star(); burner()


if __name__ == "__main__":
    main()
    if len(sys.argv) > 1:
        l = list(ART); o = Image.new("RGB", (150 * 9, 150 * (len(l) // 9 + 1) + 170), (139, 139, 139))
        for i, f in enumerate(l): im = Image.open(f"{O}/{f}.png").convert("RGBA").resize((128, 128), 0); o.paste(im, (i % 9 * 150 + 11, i // 9 * 150 + 11), im)
        for i, f in enumerate(("black_nickel_ore", "black_nickel_block", "etoile_tombee", "bruleur_de_vesh")): im = Image.open(f"{A}/textures/block/{f}.png").convert("RGBA").resize((160, 160), 0); o.paste(im, (i * 170 + 5, 150 * (len(l) // 9 + 1) + 5), im)
        f = Image.open(f"{A}/textures/block/bruleur_de_vesh_feu.png").convert("RGBA")
        for i in range(3): im = f.crop((0, i * 80, 16, i * 80 + 16)).resize((160, 160), 0); o.paste(im, (690 + i * 170, 150 * (len(l) // 9 + 1) + 5), im)
        o.save(sys.argv[1])
