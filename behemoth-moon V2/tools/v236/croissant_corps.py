"""v2.36.1 - the Crescent's people on the Séléniens' own body (Alexandre, 23/12: "qu'ils se rapprochent plus des villageois
séléniens"): the same boxes, the same size, the same walk, a pixel a twentieth of a block; what stays theirs is the hood, the
moon and the colours. ChatGPT's eleven models are no longer used. Writes creatures/croissant_*.glb (12 grown, 3 children)."""
import io, json, os, struct, sys
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(HERE, "..", "glb"), HERE]
import probe, slim
C = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon", "creatures") + "/"
U = 0.05      # one pixel


def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def shade(c, k): return tuple(max(0, min(255, int(v * k))) for v in c)


class Atlas:
    def __init__(s, n=128): s.n = n; s.im = Image.new("RGBA", (n, n)); s.glow = Image.new("RGBA", (n, n), (0, 0, 0, 255)); s.x = s.y = s.h = 0
    def put(s, face, lit):
        w, h = face.size
        if s.x + w + 1 > s.n: s.x = 0; s.y += s.h + 1; s.h = 0
        assert s.y + h < s.n, "atlas full"
        s.im.paste(face, (s.x, s.y))
        if lit: s.glow.paste(lit, (s.x, s.y))
        r = (s.x, s.y, w, h); s.x += w + 1; s.h = max(s.h, h); return r


class Corps:
    def __init__(s): s.P, s.N, s.T, s.J, s.I = [], [], [], [], []; s.a = Atlas(); s.bones = []
    def os(s, name, at, parent="corps"): s.bones.append((name, at, parent))
    def boite(s, bone, lo, size, peint, tilt=None, pivot=None):
        """A box in pixels; peint(face, w, h) gives its picture ("N" front +Z, "S" back, "E" the wearer's left +X, "W", "U", "D")."""
        lo, hi = np.array(lo, float), np.array(lo, float) + np.array(size, float); x0, y0, z0 = lo; x1, y1, z1 = hi; j = [b[0] for b in s.bones].index(bone)
        F = {"N": ([(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)], (0, 0, 1), size[0], size[1]), "S": ([(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)], (0, 0, -1), size[0], size[1]),
             "E": ([(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)], (1, 0, 0), size[2], size[1]), "W": ([(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)], (-1, 0, 0), size[2], size[1]),
             "U": ([(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], (0, 1, 0), size[0], size[2]), "D": ([(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)], (0, -1, 0), size[0], size[2])}
        for f, (q, n, w, h) in F.items():
            w, h = max(1, round(w)), max(1, round(h)); im = Image.new("RGBA", (w, h)); lit = None; got = peint(f, w, h)
            if got is None: continue
            if isinstance(got, tuple): got, lit = got
            im.paste(got, (0, 0)); X, Y, W, H = s.a.put(im, lit); e = 0.02; k = len(s.P)
            uv = [(X + e, Y + e), (X + W - e, Y + e), (X + W - e, Y + H - e), (X + e, Y + H - e)]
            for p, t in zip(q, uv):
                p = np.array(p) * U; m = np.array(n, float)
                if tilt is not None: c = np.array(pivot) * U; p = tilt @ (p - c) + c; m = tilt @ m
                s.P.append(p); s.N.append(m); s.T.append((t[0] / s.a.n, t[1] / s.a.n)); s.J.append(j)
            s.I += [k, k + 3, k + 2, k, k + 2, k + 1]


# ------------------------------------------------------------------ painting
def grain(im, seed, k=0.05):
    """The Séléniens' cloth: faint upright threads."""
    r = np.random.RandomState(seed); a = np.asarray(im, float).copy(); col = 1 + (r.rand(im.width) - 0.5) * k * 1.6; a[..., :3] *= col[None, :, None]; a[..., :3] *= 1 + (r.rand(im.height, im.width, 1) - 0.5) * k
    return Image.fromarray(np.clip(a, 0, 255).astype("uint8"), "RGBA").copy()


def uni(c, seed=1, f=None):
    """One colour, the sides a little darker as on the Séléniens; f(px, face, w, h) draws over it."""
    c = rgb(c) if isinstance(c, str) else c
    def g(face, w, h):
        im = Image.new("RGBA", (w, h), shade(c, {"N": 1, "S": 0.94, "E": 0.9, "W": 0.9, "U": 1.06, "D": 0.72}[face]) + (255,)); im = grain(im, seed + ord(face))
        if f:
            px = im.load()
            def dot(x, y, k):
                if 0 <= x < w and 0 <= y < h: px[x, y] = (rgb(k) if isinstance(k, str) else k) + (255,)
            r = f(dot, face, w, h)
            if r is not None: return im, r
        return im
    return g


MOON = ["..aa", ".aa.", "aa..", "aa..", ".aab", "..aa"]
TENUES = {  # main, dark, light, trim, accent, skin, dark skin, trousers, boots
    1: dict(m="5f3190", d="3b1c60", l="8a57bd", t="dba955", a="c9a6ee", s="7d6699", n="5b4775", p="3d2a5e", b="5a3524"),
    2: dict(m="2c3f86", d="1c2657", l="4c67b4", t="dba955", a="6fc7c4", s="66789f", n="475679", p="262f58", b="4a3228"),
    3: dict(m="8c3142", d="581c30", l="b5525a", t="e0ad5c", a="efb58a", s="96707f", n="6e4c5b", p="4a2433", b="57301f")}


def tete(c, k, P, lo=(-4, 26, -4), child=False):
    """The Séléniens' head, face and all, under the hood of the Crescent."""
    w0, h0 = (8, 9)
    def f(dot, face, w, h):
        if face == "N":
            for y in range(h):
                for x in range(w):
                    edge = x in (0, w - 1) or y == 0
                    dot(x, y, P["m"] if edge else shade(rgb(P["n"]), 1.0) if y == 1 else P["s"])
            for x in (1, 2, w - 3, w - 2): dot(x, 3, P["n"])                    # brows
            for x in (1, 2, w - 3, w - 2): dot(x, 4, "ffffff")                  # their eyes, as the Séléniens'
            dot(3, 7, P["n"]); dot(4, 7, P["n"]);
            for x in range(1, w - 1): dot(x, h - 1, P["d"])
            g = Image.new("RGBA", (w, h), (0, 0, 0, 255)); [g.putpixel((x, 4), (255, 255, 255, 255)) for x in (1, 2, w - 3, w - 2)]; return g
        if face in "EW":
            for y in range(h): dot(0 if face == "E" else w - 1, y, P["l"])
            for x in range(w): dot(x, h - 1, P["d"])
        if face == "S":
            for x in range(w): dot(x, h - 1, P["d"])
            for y in range(2, h - 1): dot(3, y, P["d"]); dot(4, y, P["d"])
    c.boite("tete", lo, (w0, h0, 8), uni(P["m"], 3 + k, f))
    x, y, z = lo
    c.boite("tete", (x + 3.4, y + 2.4, z + 8), (1.2, 2.3, 1), uni(P["n"], 5))       # nose
    # the hood's rim stands out all around the face, a point falls on the nape
    r = lambda col: uni(col, 7 + k)
    c.boite("tete", (x - 0.45, y + 8.55, z + 0.4), (8.9, 0.95, 8.35), uni(P["m"], 9 + k, lambda dot, face, w, h: [dot(i, 0, P["t"]) for i in (3, 5)] and (dot(4, 0, "f6e2ae")) if face == "N" else None))
    for sx in (x - 0.45, x + 7.5): c.boite("tete", (sx, y - 0.3, z + 0.4), (0.95, 8.85, 8.35), uni(P["m"], 11 + k, lambda dot, face, w, h: [dot(0, i, P["t"]) for i in range(h) if i % 2 == 0] and None if face == "N" else [dot(i, h - 1, P["d"]) for i in range(w)] and None))
    c.boite("tete", (x - 0.45, y - 0.3, z - 0.5), (8.9, 9.8, 0.95), uni(P["m"], 13 + k, lambda dot, face, w, h: lune(dot, 2, 2, P["t"], "f6e2ae") if face == "S" else None))


def lune(dot, x, y, a, b):
    for j, r in enumerate(MOON):
        for i, q in enumerate(r):
            if q != ".": dot(x + i, y + j, a if q == "a" else b)


def buste(c, k, P, metier):
    def f(dot, face, w, h):
        if face == "N":
            for y in range(h): dot(0, y, P["d"]); dot(w - 1, y, P["d"])
            if metier == "intendante":          # an apron
                for y in range(4, h):
                    for x in range(2, w - 2): dot(x, y, "e9dcc4" if (x + y) % 7 else "d6c5a6")
                for x in (2, 7): [dot(x, y, "e9dcc4") for y in range(1, 4)]
                lune(dot, 3, 6, P["m"], P["l"])
            elif metier == "voilier":           # a leather jerkin, laced
                for y in range(1, h):
                    for x in range(1, w - 1): dot(x, y, "80502f" if (x * 3 + y) % 5 else "734629")
                for y in range(2, h - 3): dot(4, y, P["m"]); dot(5, y, P["m"])
                for y in range(2, h - 3, 2): dot(4, y, "e8d4a4"); dot(5, y + 1, "e8d4a4")
            else:
                if metier in ("voyageur", "enfant"):        # the straps of his pack, the moon between them
                    lune(dot, 2, 4, P["t"], "f6e2ae")
                    for y in range(0, h if metier == "voyageur" else 0): dot(1, y, "7a4a2c"); dot(w - 2, y, "7a4a2c")
                else:
                    for y in range(1, h - 2): dot(1, y, P["a"]); dot(8, y, P["a"])
                    for x in (3, 5, 7): dot(x, h - 4, P["a"])
        elif face == "S":
            if metier == "intendante": [dot(x, 6, "e9dcc4") for x in range(w)]; [dot(x, y, "e9dcc4") for x, y in ((4, 7), (5, 7), (3, 8), (6, 8), (3, 9), (6, 9))]
            elif metier == "voilier": [dot(x, y, "80502f" if (x * 3 + y) % 5 else "734629") for y in range(1, h) for x in range(1, w - 1)]
            else: lune(dot, 2, 5, P["l"], P["l"])
        if metier == "cartographe" and face in "NS":     # the strap of the satchel
            for y in range(0, h - 2):
                x = (w - 1 - int(y * 0.75)) if face == "N" else int(y * 0.75)
                dot(x, y, "7a4a2c"); dot(x - 1, y, "8f5a35") if face == "N" else dot(x + 1, y, "8f5a35")
    c.boite("corps", (-5, 12, -3), (10, 14, 6), uni(P["m"], 20 + k, f))
    def pan(dot, face, w, h):
        for x in range(w): dot(x, h - 1, P["t"] if x % 3 else P["a"]); dot(x, h - 2, P["d"])
        if metier == "intendante" and face == "N": [dot(x, y, "e9dcc4") for x in range(2, w - 2) for y in range(h - 1)]
        if face in "NSEW":
            for x in range(w): dot(x, 0, "6b4028")
            if face == "N": dot(4, 0, P["t"]); dot(5, 0, P["t"])
    c.boite("corps", (-5.2, 8.5, -3.2), (10.4, 6, 6.4), uni(P["m"] if metier != "voilier" else P["d"], 23 + k, pan))
    c.boite("corps", (-5.3, 23.2, -3.25), (10.6, 2.8, 6.5), uni(P["d"], 25 + k, lambda dot, face, w, h: [dot(x, h - 1, P["t"] if x % 2 else P["d"]) for x in range(w)] and None))     # the cape's collar
    c.boite("corps", (-1.1, 22.0, 3.2), (2.2, 2.2, 0.7), uni(P["t"], 27, lambda dot, face, w, h: dot(1, 0, "fff2c8") if face == "N" else None))        # its clasp


def membres(c, k, P, metier):
    band = P["a"] if metier != "voilier" else "e8d4a4"
    for side, x, sg in (("bras_d", -8.9, "W"), ("bras_g", 5.1, "E")):
        def f(dot, face, w, h):
            if face == "U": return
            for y in range(h):
                for x_ in range(w):
                    dot(x_, y, P["m"] if y < 3 else P["l"] if y < 5 else P["m"] if y < 7 else band if y == 7 else P["d"] if y < 9 else shade(rgb(P["s"]), 1 if face != sg else 0.94)) if not (y in (4,) and x_ % 2) else dot(x_, y, P["t"])
            return
        c.boite(side, (x, 13, -2), (3.8, 13, 4), uni(P["m"], 31 + k, f))
    for side, x in (("jambe_d", -4.4), ("jambe_g", 0.4)):
        def f(dot, face, w, h):
            if face in "UD": return
            for y in range(7, h):
                for x_ in range(w): dot(x_, y, P["b"] if y > 7 else shade(rgb(P["b"]), 1.35)); 
            for x_ in range(w): dot(x_, h - 1, shade(rgb(P["b"]), 0.55))
            if face == "N": dot(1, 9, P["t"]); dot(2, 9, P["t"])
        c.boite(side, (x, 0, -2), (4, 12, 4), uni(P["p"], 41 + k, f))


def outils(c, k, P, metier):
    """What they carry on them, and what a gesture puts in their hands (bones hidden the rest of the time)."""
    wood, gold = "8a5a34", "dba955"
    if metier == "voyageur":
        c.boite("corps", (-3.8, 13.5, -6.6), (7.6, 9, 3.5), uni("7d4c2c", 51, lambda dot, face, w, h: ([dot(1, y, "5a3420") or dot(w - 2, y, "5a3420") for y in range(h)] and None) if face in "SU" else None))
        c.boite("corps", (-4.4, 22.4, -6.4), (8.8, 2.4, 2.8), uni(P["a"], 53, lambda dot, face, w, h: (dot(2, 0, "5a3420"), dot(2, 1, "5a3420"), dot(w - 3, 0, "5a3420"), dot(w - 3, 1, "5a3420")) and None))
    if metier == "cartographe":
        R = rot(0, 0, -28)
        c.boite("corps", (-1.5, 13, -5.9), (3, 12, 2.9), uni("7d4c2c", 55, lambda dot, face, w, h: [dot(x, y, gold) for x in range(w) for y in (1, h - 2)] and None if face in "NSEW" else None), R, (0, 18, -4.5))
        c.boite("corps", (-1.0, 25, -5.4), (2, 1.8, 1.9), uni("efe0bd", 57), R, (0, 18, -4.5))
    if metier == "intendante":
        c.boite("corps", (4.2, 9.2, 0.2), (2.2, 3.2, 2.2), uni("b9925a", 59, lambda dot, face, w, h: dot(0, 0, gold) if face in "NE" else None))
    if metier == "voilier":      # a coil of rope at the hip
        def corde(dot, face, w, h):
            for y in range(h):
                for x in range(w): dot(x, y, "e3cf9d" if (x + y) % 2 else "c4a970")
            if face in "EW":
                for y in range(1, h - 1):
                    for x in range(1, w - 1): dot(x, y, P["d"])
        c.boite("corps", (5.1, 8.6, -2), (1.2, 5, 4), uni("d8c08a", 61, corde))
    H = {"bras_d": (-7, 13.6, 0), "bras_g": (7, 13.6, 0)}
    c.os("outil", tuple(v * U for v in H["bras_d"]), "bras_d")        # (what he offers a player is drawn there)
    def dans(name, main="bras_d"): c.os(name, tuple(v * U for v in H[main]), main); return H[main]
    x, y, z = dans("ballot")
    b = lambda bone, lo, size, col, seed, f=None: c.boite(bone, (x + lo[0], y + lo[1], z + lo[2]), size, uni(col, seed, f))
    b("ballot", (2.5, -3.2, 0.6), (9, 6, 5), P["l"], 71, lambda dot, face, w, h: [dot(q, v, "7a4a2c") for q in (2, w - 3) for v in range(h)] and None)
    if metier == "cartographe":
        x, y, z = dans("lunette"); b("lunette", (-1.2, -1.2, -0.2), (2.4, 2.4, 5), P["d"], 73); b("lunette", (-1.5, -1.5, 4.8), (3, 3, 3.6), gold, 75, lambda dot, face, w, h: [dot(q, v, "a9dcec") for q in range(w) for v in range(h) if 0 < q < w - 1 and 0 < v < h - 1] and None if face == "N" else None)
        x, y, z = dans("plume"); b("plume", (-0.4, -1.4, 0.4), (0.8, 2, 0.8), "3a2418", 77); b("plume", (-0.5, 0.6, 0.2), (1, 4, 1.4), "f2ecff", 79)
        x, y, z = dans("releve"); b("releve", (0.5, -0.4, 0.2), (13, 0.5, 8), "efe0bd", 81, lambda dot, face, w, h: ([dot(q, v, "a77bd0") for q, v in ((3, 2), (4, 2), (4, 3), (8, 4), (9, 4), (9, 5))] + [dot(6, 3, "d02c40")]) and None if face in "UD" else None)
    if metier == "intendante":
        x, y, z = dans("louche"); b("louche", (-0.5, -5.5, 0.2), (1, 8, 1), wood, 83); b("louche", (-1.3, -7, -0.6), (2.6, 1.8, 2.6), "6d4426", 85)
        x, y, z = dans("poisson"); b("poisson", (-0.6, -5, 0.4), (1.2, 5.6, 2.2), "b7c4d8", 87, lambda dot, face, w, h: dot(1, 1, "22222e") if face in "EW" else None)
        x, y, z = dans("plateau"); b("plateau", (1.5, -0.6, 0.6), (11, 0.7, 7), wood, 89); b("plateau", (3, 0.1, 1.8), (3, 2, 3), "c58a4a", 91); b("plateau", (8, 0.1, 2.2), (2.6, 2.6, 2.6), "e9dcc4", 93)
    if metier == "voilier":
        x, y, z = dans("aiguille"); b("aiguille", (-0.3, -2.6, 0.6), (0.6, 4, 0.6), "e6ecf5", 95); b("aiguille", (-0.2, 1.4, 0.6), (0.4, 0.4, 4), "e8d4a4", 97)
        x, y, z = dans("cordage"); b("cordage", (-0.6, -0.8, -0.4), (1.2, 1.2, 9), "d8c08a", 99)
    if metier == "voyageur":
        x, y, z = dans("etoile")
        def star(dot, face, w, h): g = Image.new("RGBA", (w, h), (255, 226, 150, 255)); [dot(q, v, "ffe296") for q in range(w) for v in range(h)]; return g
        y += 6; c.boite("etoile", (x - 0.5, y - 2.5, z - 0.5), (1, 5, 1), uni("ffe296", 101, star)); c.boite("etoile", (x - 2.5, y - 0.5, z - 0.5), (5, 1, 1), uni("ffe296", 103, star)); c.boite("etoile", (x - 0.5, y - 0.5, z - 2.5), (1, 1, 5), uni("ffe296", 105, star))


# ------------------------------------------------------------------ gestures: whole arms, as the Séléniens at their posts
def rot(x, y, z):
    x, y, z = np.radians((x, y, z)); cx, sx, cy, sy, cz, sz = np.cos(x), np.sin(x), np.cos(y), np.sin(y), np.cos(z), np.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


def quat(m):
    w = np.sqrt(max(0, 1 + m[0, 0] + m[1, 1] + m[2, 2])) / 2
    if w > 1e-4: return np.array([(m[2, 1] - m[1, 2]) / (4 * w), (m[0, 2] - m[2, 0]) / (4 * w), (m[1, 0] - m[0, 1]) / (4 * w), w])
    x = np.sqrt(max(0, 1 + m[0, 0] - m[1, 1] - m[2, 2])) / 2; return np.array([x, (m[0, 1] + m[1, 0]) / (4 * x), (m[0, 2] + m[2, 0]) / (4 * x), (m[2, 1] - m[1, 2]) / (4 * x)])


# clip: seconds, tool, {bone: [(time, x, y, z)...]}; x < 0 raises an arm forward; D/G the right and left arms, T the head, C the body, O the tool
B = lambda t, *a: (t,) + a
GESTES = {
    "saluer": (1.8, None, {"D": [(0, 0, 0, 0), (.4, -150, 0, -14), (.7, -150, 0, 8), (1.0, -150, 0, -14), (1.3, -150, 0, 8), (1.8, 0, 0, 0)], "T": [(0, 0, 0, 0), (.4, -4, 0, 5), (1.3, -4, 0, 5), (1.8, 0, 0, 0)]}),
    "donner": (1.6, None, {"D": [(0, 0, 0, 0), (.5, -72, 0, 0), (1.0, -72, 0, 0), (1.6, 0, 0, 0)], "T": [(0, 0, 0, 0), (.5, 10, 0, 0), (1.0, 10, 0, 0), (1.6, 0, 0, 0)]}),
    "charger": (2.6, "ballot", {"D": [(0, -20, 0, 0), (.5, -62, 0, 0), (1.3, -74, 0, 0), (2.1, -62, 0, 0), (2.6, -20, 0, 0)], "G": [(0, -20, 0, 0), (.5, -62, 0, 0), (1.3, -74, 0, 0), (2.1, -62, 0, 0), (2.6, -20, 0, 0)], "T": [(0, 0, 0, 0), (.6, 14, 0, 0), (2.0, 8, 0, 0), (2.6, 0, 0, 0)], "O": [(0, 62, 0, 0), (2.6, 62, 0, 0)]}),
    "sangler": (2.4, None, {"D": [(0, 0, 0, 0), (.4, -58, -14, 0), (.8, -40, 16, 0), (1.2, -58, -14, 0), (1.6, -40, 16, 0), (2.0, -58, -14, 0), (2.4, 0, 0, 0)], "G": [(0, 0, 0, 0), (.4, -40, -16, 0), (.8, -58, 14, 0), (1.2, -40, -16, 0), (1.6, -58, 14, 0), (2.0, -40, -16, 0), (2.4, 0, 0, 0)], "T": [(0, 0, 0, 0), (.4, 20, 0, 0), (2.0, 20, 0, 0), (2.4, 0, 0, 0)]}),
    "tracer": (3.0, "plume", {"D": [(0, 0, 0, 0), (.4, -52, -10, 0), (.8, -56, 10, 0), (1.2, -50, -6, 0), (1.6, -56, 14, 0), (2.0, -50, -10, 0), (2.5, -54, 6, 0), (3.0, 0, 0, 0)], "G": [(0, 0, 0, 0), (.4, -42, 10, 0), (2.5, -42, 10, 0), (3.0, 0, 0, 0)], "T": [(0, 0, 0, 0), (.4, 22, 0, 0), (1.2, 22, 8, 0), (2.0, 22, -8, 0), (2.5, 22, 0, 0), (3.0, 0, 0, 0)], "O": [(0, 46, 0, 0), (3, 46, 0, 0)]}),
    "observer": (3.0, "releve", {"D": [(0, 0, 0, 0), (.4, -66, 0, 0), (2.5, -66, 0, 0), (3.0, 0, 0, 0)], "G": [(0, 0, 0, 0), (.4, -66, 0, 0), (2.5, -66, 0, 0), (3.0, 0, 0, 0)], "T": [(0, 0, 0, 0), (.4, 12, 0, 0), (1.1, 12, 16, 0), (1.9, 12, -16, 0), (2.5, 12, 0, 0), (3.0, 0, 0, 0)], "O": [(0, 96, 0, 0), (3, 96, 0, 0)]}),
    "viser": (3.0, "lunette", {"D": [(0, 0, 0, 0), (.5, -112, 26, 0), (2.5, -112, 26, 0), (3.0, 0, 0, 0)], "C": [(0, 0, 0, 0), (.6, 0, 0, 0), (1.4, 0, 14, 0), (2.2, 0, -14, 0), (2.6, 0, 0, 0), (3.0, 0, 0, 0)], "O": [(0, 112, -26, 0), (3, 112, -26, 0)]}),
    "suspendre": (2.6, "poisson", {"D": [(0, 0, 0, 0), (.5, -60, 0, 0), (1.1, -128, 0, 0), (1.8, -128, 0, 0), (2.6, 0, 0, 0)], "G": [(0, 0, 0, 0), (.6, -40, 0, 0), (1.1, -122, 0, 0), (1.8, -122, 0, 0), (2.6, 0, 0, 0)], "T": [(0, 0, 0, 0), (.6, 0, 0, 0), (1.1, -16, 0, 0), (1.8, -16, 0, 0), (2.6, 0, 0, 0)], "O": [(0, 50, 0, 0), (1.1, 120, 0, 0), (2.6, 120, 0, 0)]}),
    "mijoter": (3.0, "louche", {"D": [(0, 0, 0, 0), (.4, -54, 0, 0), (.8, -48, 14, 0), (1.2, -42, 0, 0), (1.6, -48, -14, 0), (2.0, -54, 0, 0), (2.5, -46, 12, 0), (3.0, 0, 0, 0)], "T": [(0, 0, 0, 0), (.4, 20, 0, 0), (2.5, 20, 0, 0), (3.0, 0, 0, 0)], "O": [(0, 40, 0, 0), (3, 40, 0, 0)]}),
    "servir": (2.6, "plateau", {"D": [(0, 0, 0, 0), (.4, -62, 0, 0), (2.1, -62, 0, 0), (2.6, 0, 0, 0)], "G": [(0, 0, 0, 0), (.4, -62, 0, 0), (2.1, -62, 0, 0), (2.6, 0, 0, 0)], "C": [(0, 0, 0, 0), (.5, 0, 0, 0), (1.0, 0, 12, 0), (1.6, 0, -12, 0), (2.1, 0, 0, 0), (2.6, 0, 0, 0)], "O": [(0, 62, 0, 0), (2.6, 62, 0, 0)]}),
    "coudre": (3.0, "aiguille", {"D": [(0, 0, 0, 0), (.4, -56, 10, 0), (.8, -84, -6, 0), (1.2, -56, 10, 0), (1.6, -84, -6, 0), (2.0, -56, 10, 0), (2.4, -84, -6, 0), (3.0, 0, 0, 0)], "G": [(0, 0, 0, 0), (.4, -48, -4, 0), (2.4, -48, -4, 0), (3.0, 0, 0, 0)], "T": [(0, 0, 0, 0), (.4, 22, 0, 0), (2.4, 22, 0, 0), (3.0, 0, 0, 0)], "O": [(0, 50, 0, 0), (3, 50, 0, 0)]}),
    "hisser": (3.0, "cordage", {"D": [(0, 0, 0, 0), (.4, -118, 0, 0), (.8, -50, 0, 0), (1.2, -118, 0, 0), (1.6, -50, 0, 0), (2.0, -118, 0, 0), (2.4, -50, 0, 0), (3.0, 0, 0, 0)], "G": [(0, 0, 0, 0), (.4, -50, 0, 0), (.8, -118, 0, 0), (1.2, -50, 0, 0), (1.6, -118, 0, 0), (2.0, -50, 0, 0), (2.4, -90, 0, 0), (3.0, 0, 0, 0)], "O": [(0, 60, 0, 0), (.4, 118, 0, 0), (.8, 50, 0, 0), (1.2, 118, 0, 0), (1.6, 50, 0, 0), (2.0, 118, 0, 0), (2.4, 50, 0, 0), (3.0, 60, 0, 0)]}),
    "guider": (3.0, "etoile", {"D": [(0, 0, 0, 0), (.6, -156, 0, 0), (2.4, -156, 0, 0), (3.0, 0, 0, 0)], "T": [(0, 0, 0, 0), (.6, -18, 0, 0), (2.4, -18, 0, 0), (3.0, 0, 0, 0)], "O": [(0, 156, 0, 0), (3, 156, 0, 0)]})}
QUI = {"voyageur": ("saluer", "donner", "charger", "sangler", "guider"), "cartographe": ("saluer", "donner", "charger", "sangler", "tracer", "observer", "viser"), "intendante": ("saluer", "donner", "charger", "sangler", "mijoter", "suspendre", "servir"),
       "voilier": ("saluer", "donner", "charger", "sangler", "coudre", "hisser"), "enfant": ("saluer",)}


def courbe(keys, t):
    for a, b in zip(keys, keys[1:]):
        if t <= b[0]: u = (t - a[0]) / (b[0] - a[0]); u = min(1, max(0, u)); u = u * u * (3 - 2 * u); return [a[i] + (b[i] - a[i]) * u for i in (1, 2, 3)]
    return keys[-1][1:]


def ecrire(c, dst, metier, base):
    """The model with the Séléniens' own idle and walk (read from their file) and its gestures."""
    j0, b0 = slim.load(C + base); names = [b[0] for b in c.bones]; world = {b[0]: np.array(b[1], float) for b in c.bones}; out = bytearray(); views, accs = [], []
    def put(a, typ, ct, mm=False, tgt=None):
        v = {"buffer": 0, "byteOffset": len(out), "byteLength": a.nbytes}
        if tgt: v["target"] = tgt
        views.append(v); out.extend(a.tobytes()); out.extend(b"\0" * (-len(out) % 4)); x = {"bufferView": len(views) - 1, "componentType": ct, "count": len(a), "type": typ}
        if mm: q = a.reshape(len(a), -1); x["min"], x["max"] = q.min(0).tolist(), q.max(0).tolist()
        accs.append(x); return len(accs) - 1
    n = len(c.P); J = np.zeros((n, 4), "<u2"); J[:, 0] = c.J; W = np.zeros((n, 4), "<f4"); W[:, 0] = 1
    at = {"POSITION": put(np.array(c.P, "<f4"), "VEC3", 5126, True, 34962), "NORMAL": put(np.array(c.N, "<f4"), "VEC3", 5126, False, 34962), "TEXCOORD_0": put(np.array(c.T, "<f4"), "VEC2", 5126, False, 34962), "JOINTS_0": put(J, "VEC4", 5123, False, 34962), "WEIGHTS_0": put(W, "VEC4", 5126, False, 34962)}
    ix = put(np.array(c.I, "<u2"), "SCALAR", 5123, False, 34963); ibm = np.tile(np.eye(4, dtype="<f4"), (len(names), 1, 1))
    for i, k in enumerate(names): ibm[i, 3, :3] = -world[k]
    ib = put(ibm.reshape(-1, 16), "MAT4", 5126); hidden = [k for k in names if k not in ("corps", "tete", "bras_d", "bras_g", "jambe_d", "jambe_g", "outil")]
    nodes = [{"name": os.path.basename(dst)[:-4], "mesh": 0, "skin": 0}]; par = {b[0]: b[2] for b in c.bones}
    for k in names:
        p = par[k]; nodes.append({"name": k, "translation": np.round(world[k] - (world[p] if p else 0), 5).tolist(), "rotation": [0, 0, 0, 1], "scale": [1e-5] * 3 if k in hidden else [1, 1, 1]}); ch = [names.index(b[0]) + 1 for b in c.bones if b[2] == k]
        if ch: nodes[-1]["children"] = ch
    anims = []
    for a in j0["animations"]:
        if a["name"] not in ("repos", "marche"): continue
        S, H = [], []
        for ch in a["channels"]:
            k = j0["nodes"][ch["target"]["node"]]["name"]
            if k not in names or k == "outil" or ch["target"]["path"] == "scale": continue
            s = a["samplers"][ch["sampler"]]; t = slim.acc(j0, b0, s["input"]).astype("<f4").reshape(-1); v = slim.acc(j0, b0, s["output"]).astype("<f4")
            if np.ptp(v, 0).max() < 1e-4: v = v[[0, -1]]; t = t[[0, -1]]
            S.append({"input": put(t, "SCALAR", 5126, True), "output": put(v, "VEC4" if v.shape[1] == 4 else "VEC3", 5126), "interpolation": "LINEAR"}); H.append({"sampler": len(S) - 1, "target": {"node": names.index(k) + 1, "path": ch["target"]["path"]}})
        anims.append({"name": a["name"], "samplers": S, "channels": H})
    for g in QUI[metier]:
        dur, tool, keys = GESTES[g]; t = np.linspace(0, dur, int(round(dur * 20)) + 1).astype("<f4"); S, H = [], []; ti = put(t, "SCALAR", 5126, True)
        for k, bone in (("D", "bras_d"), ("G", "bras_g"), ("T", "tete"), ("C", "corps"), ("O", tool)):
            if k not in keys or bone not in names: continue
            q = np.array([quat(rot(*courbe(keys[k], x))) for x in t]); q = np.array([v if i == 0 or 1 else v for i, v in enumerate(q)])
            for i in range(1, len(q)):
                if q[i] @ q[i - 1] < 0: q[i] = -q[i]
            S.append({"input": ti, "output": put(q.astype("<f4"), "VEC4", 5126), "interpolation": "LINEAR"}); H.append({"sampler": len(S) - 1, "target": {"node": names.index(bone) + 1, "path": "rotation"}})
        if tool in names:
            tt = np.array([0, .18, .28, dur - .32, dur - .2, dur], "<f4"); sc = np.array([[1e-5] * 3, [1e-5] * 3, [1] * 3, [1] * 3, [1e-5] * 3, [1e-5] * 3], "<f4")
            S.append({"input": put(tt, "SCALAR", 5126, True), "output": put(sc, "VEC3", 5126), "interpolation": "LINEAR"}); H.append({"sampler": len(S) - 1, "target": {"node": names.index(tool) + 1, "path": "scale"}})
        anims.append({"name": g, "samplers": S, "channels": H})
    im = []
    h = 128
    while h > 32 and not np.asarray(c.a.im)[h // 2:].any(): h //= 2
    for p in (c.a.im, c.a.glow.convert("RGBA")):
        q = io.BytesIO(); p.save(q, "PNG"); raw = q.getvalue(); views.append({"buffer": 0, "byteOffset": len(out), "byteLength": len(raw)}); out.extend(raw); out.extend(b"\0" * (-len(out) % 4)); im.append({"bufferView": len(views) - 1, "mimeType": "image/png"})
    g = {"asset": {"version": "2.0"}, "scene": 0, "scenes": [{"nodes": [1, 0]}], "nodes": nodes, "meshes": [{"primitives": [{"attributes": at, "indices": ix, "material": 0}]}], "skins": [{"joints": list(range(1, len(names) + 1)), "inverseBindMatrices": ib, "skeleton": 1}],
         "materials": j0["materials"], "samplers": [{"magFilter": 9728, "minFilter": 9728}], "textures": [{"source": 0, "sampler": 0}, {"source": 1, "sampler": 0}], "images": im, "animations": anims, "bufferViews": views, "accessors": accs, "buffers": [{"byteLength": len(out)}]}
    js = json.dumps(g, separators=(",", ":")).encode(); js += b" " * (-len(js) % 4)
    open(dst, "wb").write(struct.pack("<III", 0x46546C67, 2, 28 + len(js) + len(out)) + struct.pack("<II", len(js), 0x4E4F534A) + js + struct.pack("<II", len(out), 0x004E4942) + bytes(out))


def os_(c):
    for n, at, p in (("corps", (0, 0, 0), None), ("tete", (0, 1.3, 0), "corps"), ("bras_d", (-.35, 1.25, 0), "corps"), ("bras_g", (.35, 1.25, 0), "corps"), ("jambe_d", (-.12, .6, 0), "corps"), ("jambe_g", (.12, .6, 0), "corps")): c.os(n, at, p)


def enfant(c):
    """The Séléniens' own child: the body at 0.49, the head at 0.725."""
    t = [b[0] for b in c.bones].index("tete"); neck = np.array((0, 1.3, 0))
    c.P = [(np.array(p) - neck) * .725 + neck * .49 if j == t else np.array(p) * .49 for p, j in zip(c.P, c.J)]; c.bones = [(n, tuple(np.array(at) * .49), p) for n, at, p in c.bones]


def main():
    for m in ("voyageur", "cartographe", "intendante", "voilier"):
        for k, P in TENUES.items():
            c = Corps(); os_(c); tete(c, k, P); buste(c, k, P, m); membres(c, k, P, m); outils(c, k, P, m); ecrire(c, f"{C}croissant_{m}_{k}.glb", m, "val_habitant_turquoise.glb")
    for k, P in TENUES.items():
        c = Corps(); os_(c); tete(c, k, P); buste(c, k, P, "enfant"); membres(c, k, P, "enfant"); c.os("outil", (-.35, .68, 0), "bras_d"); enfant(c); ecrire(c, f"{C}croissant_enfant_{k}.glb", "enfant", "val_enfant_turquoise.glb")
    print({f: os.path.getsize(C + f) // 1024 for f in sorted(os.listdir(C)) if f.startswith("croissant_")})


if __name__ == "__main__": main()
