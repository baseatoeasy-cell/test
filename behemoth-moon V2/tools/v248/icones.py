"""v2.48.0 - the small pictures of lot 6: relics, ring, ingots, seal, three dishes; the feast of the three peoples as a block (six servings). python3 icones.py [preview.png]"""
import json, os, sys
import numpy as np
from PIL import Image
from forge import P, A
O = f"{A}/textures/item/arsenal"; os.makedirs(O, exist_ok=True); hexa = lambda c: tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
PAL = {"k": "120e18", "K": "2a2434", "g": "5c3a12", "G": "a8762a", "y": "e6bc5c", "Y": "fff0b8", "j": "0d3a40", "J": "1f8078", "t": "4cc4ae", "T": "b4f6e2", "s": "3c3858", "S": "8580ae", "l": "c4bfe0", "L": "f8f6ff", "r": "3c0810", "R": "8e1a1e", "o": "d8492e", "O": "ffa860",
       "w": "ffffff", "v": "5a2a86", "V": "a468dc", "p": "e2c0ff", "b": "3a1c14", "B": "7a4226", "c": "b87642", "C": "e8b67c", "e": "2e5a1e", "E": "68a834", "f": "b4e060", "n": "1c3c6c", "N": "3c7cb8", "m": "9cd8f0", "x": "f0e4cc", "X": "b8a888", "u": "f0d040", "a": "e46a86", "A": "ffb4c0"}
ART = {
"relique_val": """
......kkkk......
....kkyYyGkk....
...kyGkkkkGyk...
..kyGk....kGyk..
..kGk......kGk..
..kGkk....kkGk..
...kGGkkkkGGk...
..kkjJkyGkJjkk..
.kjJtTJYyJtTJjk.
.kJtTwTttTtttJk.
.kJTTTtttttJJJk.
.kjJTtttttJJJjk.
..kjJtttJJJJjk..
...kjJttJJJjk...
....kjJJJjkk....
.....kkkkk......
""", "relique_croissant": """
.......kk.......
....kkkLlkkk....
..kkSllLlllSkk..
..kSlkkkkkkkSk..
.kSlknNNmNnkkSk.
.kllkNLLlNNnkSk.
kLlknLLlNNNNnkSk
kLlkNLlNNNuNNkSk
kllkNLlNNNNNNkSk
kSlknLLlNNNNlkSk
.kSlkNLLLllLNkk.
.kSlknNlLLlNnSk.
..kSlkknNNnkSk..
..kkSSkkkkkSkk..
....kkkSSkkk....
.......kk.......
""", "relique_legion": """
...k........k...
..kRk.kkkk.kRk..
..koRkKKKKkRok..
...koRKkkKRok...
....kRkooKRk....
.kkkKkoOOokKkkk.
kRRKkoOYYOokKRRk
.koRkoYwwYokRok.
.koRkoYwwYokRok.
kRRKkoOYYOokKRRk
.kkkKkoOOokKkkk.
....kRKookRk....
...koRKkkKRok...
..koRkKKKKkRok..
..kRk.kkkk.kRk..
...k........k...
""", "anneau_coeur_noir": """
.....kk..kk.....
....kRokkoRk....
...kRoOooOoRk...
...koOwOooooRk..
...kRoOoooRRk...
....kRoooRRk....
....kkRoRRkk....
...kKKkRRkKKk...
..kKSkkkkkkSKk..
.kKSk......kSKk.
.kKk........kKk.
.kKk........kKk.
.kKSk......kSKk.
..kKSkk..kkSKk..
...kKKSkkSKKk...
.....kkkkkk.....
""", "sceau_eternel": """
......kkkk......
....kkvVVvkk....
...kvVppVVVvk...
..kvVkkkkkkVvk..
.kvVkyGkkyGkVvk.
.kVkyYyGyYyGkVk.
kvVkYkkyYkkykVvk
kVpkykkkykkykVVk
kVpkykkyykkykVVk
kvVkYyyGYyyGkVvk
.kVkGyGkGyGkkVk.
.kvVkkkkkkkkVvk.
..kvVVpVVVVVvk..
...kvvVVVVvvk...
..kGykkkkkkGyk..
..kkk......kkk..
""", "plat_val": """
................
......kkkk......
....kkfEfAkk....
...kEfaAEfEEk...
..kfEaAuAEfTJk..
..kEfEAAfEtTJk..
.kCfEfEEfuJtJck.
.kCCEuaEfEEEcck.
kXxCCcEEEEccCxXk
kXxxCCCCCCCCxxXk
.kXxxxxxxxxxxXk.
.kkXXxxxxxxXXkk.
...kkXXXXXXkk...
.....kkkkkk.....
................
................
""", "plat_croissant": """
.....l....l.....
....l....l......
.....l....l.....
................
..kkkkkkkkkkkk..
.kLlmNmmNOmNllk.
kLlmNOoNmNoOmlSk
kSlNmNNmLLNmNlSk
.kSllmNmNmNllSk.
.kSSlllllllSSSk.
.knSNNNNNNNNSnk.
..knNNmmmmNNnk..
...knnNNNNnnk...
....kkkkkkkk....
................
................
""", "plat_legion": """
................
.........kkk....
.......kkxLxk...
....kkkBcxxk....
...kBCcBBxk.....
..kBCOcBBBk.....
.kbBCccBBbBk....
.kbBBcBBOoBbk...
kKkbBBBoOobkKk..
kSKkbbBBobkKSKk.
.kSSKkkkkkKSSk..
..kkKSSSSSSkk...
....kkkkkkkk....
................
................
................
"""}


def draw(s):
    r = s.strip("\n").split("\n"); a = np.zeros((16, 16, 4), "u1")
    for y, l in enumerate(r):
        for x, c in enumerate(l[:16]):
            if c != ".": a[y, x] = (*hexa(PAL[c]), 255)
    return a


def ingot(src, veins):
    a = np.asarray(Image.open(f"{A}/textures/item/{src}.png").convert("RGBA")).copy(); on = a[..., 3] > 0; lum = a[..., :3].mean(-1); r = np.random.default_rng(5)
    H, W = on.shape; k = W // 16
    for (x, y, c) in veins:
        for i in range(k):
            for j in range(k):
                yy, xx = y * k + j, x * k + i
                if on[yy, xx] and lum[yy, xx] > 30: a[yy, xx, :3] = (np.array(hexa(c)) * (.8 + .2 * lum[yy, xx] / max(1, lum[on].max())))
    return a


def tex16(rows): return draw("\n".join(rows))


def main():
    for n, s in ART.items(): Image.fromarray(draw(s), "RGBA").save(f"{O}/{n}.png")
    fl = [(4, 9, "ff9a30"), (5, 8, "ffd060"), (6, 8, "ff9a30"), (7, 7, "ffe890"), (8, 8, "ffb040"), (9, 7, "ffd060"), (10, 6, "ff9a30"), (11, 7, "ff7a20"), (6, 10, "ff7a20"), (7, 11, "ff9a30"), (9, 9, "ff7a20")]
    cu = [(4, 9, "3cd8a0"), (5, 8, "a0ffd8"), (6, 9, "3cd8a0"), (7, 8, "d0ffee"), (8, 7, "60f0c0"), (9, 7, "a0ffd8"), (10, 6, "3cd8a0"), (11, 6, "60f0c0"), (6, 11, "2cb088"), (8, 10, "3cd8a0"), (9, 9, "2cb088")]
    Image.fromarray(ingot("sanguinite_ingot", fl), "RGBA").save(f"{O}/ignitium_ecarlate.png"); Image.fromarray(ingot("lunar_silver_ingot", cu), "RGBA").save(f"{O}/cursium_lunaire.png")
    for n in list(ART) + ["ignitium_ecarlate", "cursium_lunaire"]: json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"behemothmoon:item/arsenal/{n}"}}, open(f"{A}/models/item/{n}.json", "w"))
    feast()


def feast():
    """A low table of slate and moonlit silver, one dish of each people on it; two servings of each."""
    r = np.random.default_rng(12); T = np.zeros((32, 32, 4), "u1"); T[..., 3] = 255; tile = {}
    def put(n, x, y, cols, w=8, h=8, spots=()):
        for j in range(h):
            for i in range(w): T[y + j, x + i, :3] = np.clip(np.array(hexa(cols[r.integers(len(cols))]), float) + r.integers(-8, 9), 0, 255)
        for (i, j, c) in spots: T[y + j, x + i, :3] = hexa(c)
        tile[n] = [x / 2, y / 2, (x + w) / 2, (y + h) / 2]
    put("slate", 0, 0, ["2e2b38", "35323f", "28252f"]); put("silver", 8, 0, ["c4bfe0", "aaa5c8", "d8d4ec"]); put("wood", 16, 0, ["6a3a22", "7a4628", "5c321e"]); put("plate", 24, 0, ["f0e4cc", "e6d8bc", "f6ecd8"])
    put("leaf", 0, 8, ["68a834", "4e8a2a", "84c044"], spots=[(1, 2, "e46a86"), (5, 1, "f0d040"), (3, 5, "ffb4c0"), (6, 6, "4cc4ae"), (2, 6, "f0d040")]); put("fruit", 8, 8, ["e46a86", "d05070", "ffb4c0"]); put("jade", 16, 8, ["4cc4ae", "1f8078", "b4f6e2"]); put("bread", 24, 8, ["e8b67c", "d49a5c", "f2cc98"])
    put("soup", 0, 16, ["3c7cb8", "4a90c8", "3470a8"], spots=[(2, 2, "ffa860"), (5, 3, "f8f6ff"), (3, 5, "9cd8f0"), (6, 6, "ffa860"), (1, 5, "68a834")]); put("fish", 8, 16, ["9cd8f0", "7cc0e0", "f8f6ff"]); put("bowl", 16, 16, ["8580ae", "767199", "9691ba"]); put("shell", 24, 16, ["ffa860", "e88a48", "ffc898"])
    put("meat", 0, 24, ["8a4a2a", "7a3e22", "a05c34"], spots=[(1, 1, "d8492e"), (4, 2, "c87a44"), (6, 5, "d8492e"), (2, 5, "c87a44")]); put("bone", 8, 24, ["f0e4cc", "fff8e8", "d8c8a8"]); put("ember", 16, 24, ["d8492e", "ffa860", "8e1a1e"]); put("iron", 24, 24, ["3a3644", "2a2434", "4c4858"])
    Image.fromarray(T, "RGBA").save(f"{A}/textures/block/festin.png", optimize=True)
    def el(a, b, t, top=None, rot=None):
        e = {"from": a, "to": b, "faces": {f: {"uv": tile[(top or t) if f == "up" else t], "texture": "#t"} for f in ("north", "south", "east", "west", "up", "down")}}
        if rot: e["rotation"] = rot
        return e
    table = [el([0, 0, 0], [16, 1.6, 16], "wood"), el([.6, 1.6, .6], [15.4, 2.2, 15.4], "slate")] + [el([x, 1.4, z], [x + 1.6, 2.6, z + 1.6], "silver") for x in (0, 14.4) for z in (0, 14.4)] + [el([7.4, 2.2, 7.4], [8.6, 5.2, 8.6], "bone"), el([7.7, 5.2, 7.7], [8.3, 6.2, 8.3], "ember")]
    val = [el([1.2, 2.2, 1.2], [7.2, 2.8, 7.2], "plate"), [el([1.9, 2.8, 1.9], [6.5, 4.4, 6.5], "leaf"), el([2.6, 4.4, 2.8], [4.2, 5.6, 4.4], "fruit"), el([4.4, 4.4, 4.2], [5.8, 5.4, 5.6], "jade")], [el([2.2, 2.8, 2.2], [4.8, 3.8, 4.8], "leaf")]]
    cro = [el([8.9, 2.2, 1.2], [14.8, 3.2, 7.1], "bowl"), [el([8.9, 3.2, 1.2], [14.8, 4.8, 2.0], "bowl"), el([8.9, 3.2, 6.3], [14.8, 4.8, 7.1], "bowl"), el([8.9, 3.2, 2.0], [9.7, 4.8, 6.3], "bowl"), el([14.0, 3.2, 2.0], [14.8, 4.8, 6.3], "bowl"), el([9.7, 3.2, 2.0], [14.0, 4.3, 6.3], "soup"), el([10.4, 4.3, 3.0], [13.4, 5.2, 3.9], "fish"), el([11.8, 4.3, 4.6], [13.2, 5.0, 5.8], "shell")],
           [el([8.9, 3.2, 1.2], [14.8, 4.8, 2.0], "bowl"), el([8.9, 3.2, 6.3], [14.8, 4.8, 7.1], "bowl"), el([8.9, 3.2, 2.0], [9.7, 4.8, 6.3], "bowl"), el([14.0, 3.2, 2.0], [14.8, 4.8, 6.3], "bowl"), el([9.7, 3.2, 2.0], [14.0, 3.6, 6.3], "soup")]]
    leg = [el([2.2, 2.2, 9.0], [13.8, 2.8, 14.8], "iron"), [el([3.4, 2.8, 9.9], [10.6, 6.6, 13.9], "meat"), el([10.6, 4.0, 11.2], [13.4, 5.2, 12.6], "bone"), el([13.0, 3.6, 10.9], [14.2, 5.6, 12.9], "bone"), el([3.0, 2.8, 9.4], [4.4, 3.8, 10.4], "ember"), el([8.6, 2.8, 13.6], [10.0, 3.8, 14.6], "ember")],
           [el([6.6, 2.8, 9.9], [10.6, 5.8, 13.9], "meat"), el([10.6, 4.0, 11.2], [13.4, 5.2, 12.6], "bone"), el([13.0, 3.6, 10.9], [14.2, 5.6, 12.9], "bone")]]
    for n in range(7):  # servings left: the Legion's go first, then the Crescent's, then the Val's
        e = list(table)
        for k, d in enumerate((val, cro, leg)):
            left = max(0, min(2, n - 2 * k)); e.append(d[0]); e += d[1] if left == 2 else d[2] if left == 1 else []
        json.dump({"parent": "block/block", "ambientocclusion": False, "textures": {"t": "behemothmoon:block/festin", "particle": "behemothmoon:block/festin"}, "elements": e}, open(f"{A}/models/block/festin_{n}.json", "w"))
    json.dump({"variants": {f"facing={f},parts={n}": {"model": f"behemothmoon:block/festin_{n}", "y": y} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for n in range(7)}}, open(f"{A}/blockstates/festin_des_trois_peuples.json", "w"))
    json.dump({"parent": "behemothmoon:block/festin_6"}, open(f"{A}/models/item/festin_des_trois_peuples.json", "w"))


if __name__ == "__main__":
    main()
    if len(sys.argv) > 1:
        l = sorted(f for f in os.listdir(O)); o = Image.new("RGB", (200 * len(l), 220), (139, 139, 139))
        for i, f in enumerate(l): im = Image.open(f"{O}/{f}").convert("RGBA").resize((176, 176), 0); o.paste(im, (i * 200 + 12, 20), im)
        o.save(sys.argv[1]); print(l)
