"""v2.48.0 - the weapon of the three peoples (blade, bow, hammer), the blade of the dragons, Khar'Zuul's katana, the ancient golden hammer: models and icons.
python3 armes.py [preview.png]"""
import math, os, sys
import numpy as np
from forge import *


def wrap(pal="or", step=1.15, w=.16):
    """Straps wound round a haft."""
    def f(sh):
        x, y = sh.grid(); m = np.abs(((y + x * .55) / step) % 1 - .5) < w; sh.shade(m, .45); sh.shade(np.roll(m, -1, 0) & ~m, 1.25)
    return f


def crescent(t, c, r, w, th, a0, a1, pal, n=7, face=None):
    """A moon of turned plates, wide in the middle, sharp at the horns; angles from the top, clockwise."""
    for i in range(n):
        u = (i + .5) / n; a = math.radians(a0 + (a1 - a0) * u); k = math.sin(math.pi * u) ** .6; L = abs(a1 - a0) / n * math.pi / 180 * r * 1.16
        t.box((c[0] + r * math.sin(a), c[1] + r * math.cos(a), 0), (L, w * (.34 + .66 * k), th * (.55 + .45 * k)), pal, [("z", -math.degrees(a))], faces={"face": face} if face else None, base=.52)


def peuples_lame():
    t = Thing("peuples_lame")
    rows = [(6.6, -1.7, 1.7), (8.2, -2.7, 2.7), (10, -2.5, 2.5), (19, -2.2, 2.2), (23.5, -2.9, 2.9), (26, -2.7, 2.7), (29, -1.5, 1.5), (31.6, -.06, .06)]
    for f, l, r in t.blade(rows, 1.15, .16, "argent", bevel=1.25, left="jade", right="sang", brush="v", base=.5):
        x, y = f.grid(); m = (np.abs(x) < .5) & (y < 25); f.shade(m, .62)
        f.line([(0, 8.8), (0, 23.6)], .11, "soleil"); [f.line([(-.62, q - .8), (0, q), (.62, q - .8)], .09, "soleil") for q in (12, 15.4, 18.8, 22.2)]
        l.light((np.abs(np.abs(l.grid()[0]) - 1.7) < .07) & (np.abs(l.grid()[1] - 15) < 6.4) & (l.grid()[0] < 0) | False, "jade", dim=.15); r.light((np.abs(r.grid()[0] - 1.7) < .07) & (np.abs(r.grid()[1] - 15) < 6.4), "sang", dim=.15)
        l.light((np.abs(l.grid()[0] - 1.7) < .07) & (np.abs(l.grid()[1] - 15) < 6.4) & (l is None), "sang")
    t.rod(-6.6, 5.2, .72, "cuir", paint=wrap()); [t.rod(y, y + .55, 1.0, "or") for y in (-6.7, -.9, 4.4)]
    crescent(t, (0, 9.6), 5.4, 2.0, 1.9, 118, 242, "or", 7)
    t.box((-4.9, 7.6, 0), (1.0, 2.2, 1.1), "jade", [("z", -24)]); t.box((4.9, 7.6, 0), (1.0, 2.2, 1.1), "sang", [("z", 24)])
    t.box((0, 5.6, 0), (3.0, 3.0, 2.3), "basalte", [("z", 45)], chamfer=.5); t.gem((0, 5.6, 0), 1.05, 1.05, "or", "soleil", z=1.75)
    t.box((0, -7.7, 0), (1.9, 1.9, 1.7), "or", [("z", 45)]); t.gem((0, -7.7, 0), .8, .8, "argent", "lune", z=1.35)
    return t


def peuples_marteau():
    t = Thing("peuples_marteau"); H = 18.6
    t.rod(-9.4, 14, .82, "cuir", paint=wrap()); [t.rod(y, y + .7, 1.12, "or") for y in (-9.6, -3.4, 5.0, 11.6)]
    t.box((0, -10.4, 0), (2.1, 2.1, 1.9), "or", [("z", 45)]); t.gem((0, -10.4, 0), .9, .9, "argent", "lune", z=1.5)

    def rune(sh):
        sh.line([(0, -2.7), (0, 2.6)], .16, "soleil", .06); sh.line([(-1.5, 2.3), (0, .7), (1.5, 2.3)], .14, "soleil"); sh.line([(-1.5, .4), (0, -1.2), (1.5, .4)], .14, "soleil")
    t.box((0, H, 0), (5.0, 8.2, 7.4), "argent", chamfer=.8, brush="v", base=.46, faces={"face": rune}); t.box((0, 14.2, 0), (3.6, 1.4, 3.4), "or"); t.box((0, H + 4.5, 0), (3.2, 1.0, 3.4), "or")

    def veins(col, sgn):
        def f(sh):
            s = 1 if sgn > 0 else -1; sh.line([(-1.6 * s, -2.6), (-.3 * s, -.9), (-.8 * s, .8), (.8 * s, 2.7)], .11, col); sh.line([(-.3 * s, -.9), (1.5 * s, -1.9)], .09, col)
        return f
    for s, pal, col in ((-1, "jade", "jade"), (1, "sang", "sang")):
        t.box((s * 5.2, H, 0), (4.6, 7.2, 6.6), pal, chamfer=.9, base=.44, faces={"face": veins(col, s)}); t.box((s * 8.0, H, 0), (1.5, 8.4, 7.8), "basalte", chamfer=.9, base=.5)
        t.box((s * 2.75, H, 0), (1.0, 8.9, 8.1), "or", chamfer=.7, base=.48, faces={"face": lambda sh: [sh.shade(np.hypot(sh.grid()[0], sh.grid()[1] - q) < .24, 1.5) for q in (-3, 0, 3)]})
        t.gem((s * 9.0, H, 0), 1.7, 1.7, pal, col, rot=[("y", 90)], z=.7)
    crescent(t, (0, H + 1.2), 5.6, 1.5, 1.6, -52, 52, "or", 5)
    return t


def peuples_arc(corde=.16):
    t = Thing("peuples_arc"); X, Y1, Z, N = 6.26, .7, .45, 16.4
    pts = [(-4.9, 3.0), (-3.9, 6.4), (-1.4, 9.6), (.3, 12.6), (2.6, 14.9), (5.6, 16.3), (6.9, 18.4)]
    for s, pal, col in ((1, "jade", "jade"), (-1, "sang", "sang")):
        for i, ((ax, ay), (bx, by)) in enumerate(zip(pts[:-1], pts[1:])):
            L = math.hypot(bx - ax, by - ay); a = math.degrees(math.atan2(by - ay, bx - ax)); w = 2.1 - .2 * i
            f = (lambda sh, k=col, q=L: sh.line([(-q / 2, 0), (q / 2, 0)], .1, k)) if i < 4 else None
            t.box(((ax + bx) / 2, Y1 + s * (ay + by) / 2, Z), (L * 1.12, w, 1.5 - .1 * i), pal, [("z", s * a)], base=.5, faces={"face": f} if f else None)
        for i in (1, 3): t.box((pts[i][0] - .1, Y1 + s * pts[i][1], Z), (1.9, 1.9, 1.75), "or", [("z", 45)]); t.gem((pts[i][0] - .1, Y1 + s * pts[i][1], Z), .72, .72, pal, col, z=1.2)
        t.box((-3.3, Y1 + s * 8.6, Z), (1.1, 3.0, .7), "or", [("z", s * 38)], base=.55); t.box((X, Y1 + s * N, Z), (.9, .9, 1.2), "or")
    t.box((-5.1, Y1, Z), (1.9, 6.6, 1.9), "cuir", chamfer=.3, faces={"face": wrap()}); [t.box((-5.1, Y1 + q, Z), (2.4, .7, 2.3), "argent", base=.6) for q in (-3.2, 3.2)]
    t.box((-6.4, Y1 + 3.6, Z), (1.0, 2.6, .8), "argent", [("z", 30)], base=.6); t.box((-6.4, Y1 - 3.6, Z), (1.0, 2.6, .8), "argent", [("z", -30)], base=.6)
    lo, hi = t.bone("corde_basse", (X, Y1 - N, Z)), t.bone("corde_haute", (X, Y1 + N, Z)); nk = t.bone("encoches", (X, Y1, Z)); fl = t.bone("fleche", (X, Y1, Z), "encoches")
    for b, a, c in ((lo, Y1 - N, Y1), (hi, Y1, Y1 + N)):
        for r in (0, 90):
            sh = t.box((X, (a + c) / 2, Z), (corde, N, corde / 3), "argent", [("y", r)], bone=b, base=.8, rim=0)
    for q in t.sheets[-12:]: q.glow[:] = np.array(G["lune"]) * .7
    n0 = len(t.sheets)
    t.box((X - 11.4, Y1, Z), (23, .34, .34), "argent", bone=fl, base=.7, rim=0); t.box((X - 23.4, Y1, Z), (2.2, 2.2, .5), "or", [("z", 45)], bone=fl, base=.7)
    for a in (45, -45): t.box((X - 1.6, Y1, Z), (2.6, 1.9, .08), "argent", [("x", a)], bone=fl, base=.7)
    for q in t.sheets[n0:]: q.glow[:] = np.array(G["soleil"]) * .62
    D0 = 12.4; ONE = (1, 1, 1)
    def string(dx):
        L = math.hypot(dx, N); a = math.degrees(math.atan2(dx, N)); return quat("z", -a), quat("z", a), (1, L / N, 1)
    keys = [(i / 14, 1 - (1 - min(1, i / 14)) ** 1.7) for i in range(15)]; T = {k: [] for k in range(6)}
    for q, u in keys + [(1.06, .55), (1.12, 0), (1.25, 0)]:
        a, b, s = string(D0 * u); T[0].append((q, a)); T[1].append((q, b)); T[2].append((q, s)); T[3].append((q, ((X + D0 * u) / 16, Y1 / 16, Z / 16))); T[4].append((q, ONE if q <= 1.0 else (0, 0, 0)))
    t.clips["tension"] = {(lo, "rotation"): T[0], (hi, "rotation"): T[1], (lo, "scale"): T[2], (hi, "scale"): T[2], (nk, "translation"): T[3], (fl, "scale"): T[4]}
    a, b, s = string(D0); h = lambda v: [(0, v), (.6, v)]
    t.clips["maintien"] = {(lo, "rotation"): h(a), (hi, "rotation"): h(b), (lo, "scale"): h(s), (hi, "scale"): h(s), (nk, "translation"): h(((X + D0) / 16, Y1 / 16, Z / 16)), (fl, "scale"): h(ONE)}
    t.clips["repos"] = {(fl, "scale"): [(0, (0, 0, 0)), (1, (0, 0, 0))]}
    return t


def lame_des_dragons():
    t = Thing("lame_des_dragons"); rows = [(6.4, -2.0, 2.0)]
    for i in range(6):  # a saw of dragon bone, its teeth towards the hilt
        y = 8 + i * 3.5; w = 3.1 - .12 * i; rows += [(y, -w - .75, w + .75), (y + .5, -w + .35, w - .35), (y + 3.3, -w + .1, w - .1)]
    rows += [(29.4, -2.4, 2.4), (32.6, -1.2, 1.2), (34.4, -.06, .06)]
    for f, l, r in t.blade(rows, 1.35, .14, "noir", bevel=1.15, left="os", right="os", base=.46, brush="v"):
        for k, (col, ph) in enumerate((("feu", 0), ("glace", 2.094), ("foudre", 4.189))):  # three bloods, plaited
            y = np.linspace(8.2, 30.6, 60); x = .95 * np.sin(y * .62 + ph) * np.clip((32 - y) / 8, .15, 1); f.line(list(zip(x, y)), .15, col, .05)
    t.rod(-7.4, 5.0, .78, "noir", paint=wrap(step=1.4)); [t.rod(y, y + .6, 1.05, "os") for y in (-7.5, -1.2, 4.2)]
    for s in (-1, 1):  # two wings for a guard, three fingers each
        for k, (a, L) in enumerate(((8, 6.4), (32, 7.0), (58, 5.6))):
            r = math.radians(a); t.box((s * (1.2 + L / 2 * math.cos(r)), 5.2 + L / 2 * math.sin(r), 0), (L, .95 - .12 * k, 1.3 - .2 * k), "os", [("z", s * a)], base=.5)
            t.box((s * (1.2 + L * math.cos(r)), 5.2 + L * math.sin(r) + .5, 0), (.6, 1.7, .6), "os", [("z", -s * (24 - 10 * k))], base=.72)
        for a, L, w in ((19, 5.4, 2.0), (44, 5.4, 2.2)): r = math.radians(a); t.box((s * (1.4 + L / 2 * math.cos(r)), 5.2 + L / 2 * math.sin(r), 0), (L * .92, w, .34), "sang", [("z", s * a)], base=.3)
    t.box((0, 5.6, 0), (3.2, 3.2, 2.5), "noir", [("z", 45)], chamfer=.55, base=.6)
    for i, (c, x, y) in enumerate((("feu", -.85, 5.1), ("glace", .85, 5.1), ("foudre", 0, 6.6))): t.gem((x, y, 0), .72, .72, "noir", c, z=1.72)
    t.box((0, -8.4, 0), (1.0, 2.6, 1.0), "os", [("z", 0)], base=.6); t.blade([(-12.2, -.05, .05), (-10.6, -.55, .55), (-9.4, -.75, .75)], .7, .1, "os", bevel=.3, base=.7)
    return t


def katana():
    t = Thing("katana_khar_zuul"); rows = []
    for i in range(13):  # the curve of the blade
        u = i / 12; y = 6.4 + 27.6 * u; x = -2.6 * u * u; rows.append((y, x - 1.02 + .1 * u, x + .98 - .16 * u))
    rows += [(35.6, -3.75, -2.35), (37.2, -4.15, -3.6), (37.7, -4.22, -4.12)]
    for f, l, r in t.blade(rows, .62, .1, "noir", bevel=.62, left="noir", right="or", base=.4, amp=.3, brush="v"):
        yy = np.linspace(7, 35.4, 120); u = (yy - 6.4) / 27.6; x = -2.6 * u * u + .26 + .16 * np.sin(yy * 2.1) + .07 * np.sin(yy * 5.3); f.line(list(zip(x, yy)), .1, "lave")  # the hamon burns
        X, Y = r.grid(); uu = np.clip((Y - 6.4) / 27.6, 0, 1.1); r.light((X > -2.6 * uu ** 2 + .74 - .14 * uu) & (Y < 35.4), "soleil", dim=.2)
        X, Y = f.grid(); uu = (Y - 6.4) / 27.6; f.shade((np.abs(X + 2.6 * uu ** 2 + .42) < .12) & (Y < 31), .45)
    t.box((0, 6.2, 0), (2.4, 1.2, 1.1), "or", base=.6)
    for i in range(12):  # the guard is the black sun, its crown about it
        a = 30 * i; r = math.radians(a); t.box((2.55 * math.sin(r), 5.3, 2.55 * math.cos(r)), (1.42, .62, .7), "or", [("y", a)], base=.55); q = 3.5 + (.55 if i % 2 else 0)
        t.box((q * math.sin(r), 5.3, q * math.cos(r)), (.5, .34, 1.5 + (.9 if i % 2 else 0)), "or", [("y", a)], base=.75)
        for k in t.sheets[-6:]: k.glow[:] = np.array(G["lave"]) * (.8 if i % 2 else .5)
    t.rod(5.0, 5.6, 2.3, "noir", 12, base=.3)

    def tsuka(sh):
        x, y = sh.grid(); w = sh.w / 4; u = (x / w) % 1 - .5; m = np.abs(np.abs(u) * 2 - np.abs(((y / 1.7) % 2) - 1)) < .24; sh.paint(m, "noir", .1); sh.shade(np.roll(m, -1, 0) & ~m, .6)
    t.rod(-9.6, 5.0, .82, "or", 8, base=.42, amp=.2, paint=tsuka); t.rod(-10.4, -9.5, 1.02, "or", 8, base=.6); t.rod(4.3, 5.0, 1.02, "or", 8, base=.6)
    t.gem((0, -10.9, 0), .7, .7, "noir", "lave", z=.7)
    return t


def marteau_dore():
    t = Thing("marteau_dore"); H = 17.6
    t.rod(-9, 13.6, .85, "noir", paint=wrap(step=1.6), base=.5); [t.rod(y, y + .8, 1.18, "vieil_or") for y in (-9.2, -2.6, 5.4, 11.4)]; t.box((0, -10.2, 0), (2.2, 2.2, 2.0), "vieil_or", [("z", 45)]); t.gem((0, -10.2, 0), .95, .95, "sculk", "jade", z=1.6)

    def face(sh):  # five by five
        x, y = sh.grid()
        for i in range(5):
            for j in range(5):
                a, b = (i - 2) * 1.52, (j - 2) * 1.52; d = np.maximum(np.abs(x - a), np.abs(y - b)); sh.shade((d < .68) & (d > .5), .5); k = (i, j) == (2, 2)
                if k: sh.light(d < .42, "lave", d < .16)
                elif (i + j) % 2 == 0: sh.light(d < .2, "jade", dim=.2)

    def side(sh):
        sh.line([(-3.8, -1.9), (-1.6, -1.9), (-.6, 0), (.6, 0), (1.6, 1.9), (3.8, 1.9)], .13, "jade"); sh.line([(-3.8, 1.9), (-1.6, 1.9), (-.6, 0)], .11, "jade"); sh.line([(.6, 0), (1.6, -1.9), (3.8, -1.9)], .11, "jade"); x, y = sh.grid(); sh.light(np.abs(x) + np.abs(y) < .75, "lave", np.abs(x) + np.abs(y) < .3)
    t.box((0, H, 0), (9.4, 6.6, 6.6), "vieil_or", chamfer=.6, base=.56, faces={"face": side}); t.box((0, H - 3.7, 0), (3.6, 1.1, 3.6), "sculk", base=.5); t.box((0, H + 3.7, 0), (4.6, 1.0, 4.4), "sculk", base=.5)
    for s in (-1, 1):
        t.box((s * 6.5, H, 0), (3.8, 8.4, 8.4), "vieil_or", chamfer=.9, base=.62); t.box((s * 4.4, H, 0), (.7, 8.0, 8.0), "sculk", chamfer=.8, base=.45); t.box((s * 8.55, H, 0), (.5, 7.8, 7.8), "vieil_or", base=.64, faces={"left": None, "right": None} and {("right" if s > 0 else "left"): face})
        for z in (-1, 1): t.box((s * 6.5, H + 4.4, z * 3.0), (1.2, 1.4, 1.2), "vieil_or", [("z", 45)], base=.7)
    return t


ALL = {"peuples_lame": (peuples_lame, (-18, 8, -45)), "peuples_arc": (peuples_arc, (-14, 4, -45)), "peuples_marteau": (peuples_marteau, (-28, 14, -42)), "lame_des_dragons": (lame_des_dragons, (-14, 6, -45)), "katana_khar_zuul": (katana, (-20, 10, -48)),
       "marteau_dore": (marteau_dore, (-30, 14, -42))}
if __name__ == "__main__":
    import json
    for n, (f, v) in ALL.items():
        p, W, q, size = f().write(); print(n, W, q, "quads", size // 1024, "KB"); icon64(f(.9).write("/tmp/arc_icone.glb")[0] if "arc" in n else p, f"{A}/textures/item/{n}.png", *v, **({"clip": "repos"} if "arc" in n else {}))
        flat = {"parent": "minecraft:item/generated", "textures": {"layer0": f"behemothmoon:item/{n}"}}
        json.dump({"parent": "minecraft:item/generated", "textures": {"particle": f"behemothmoon:item/{n}"}, "loader": "forge:separate_transforms", "gui_light": "front", "base": {"parent": "minecraft:builtin/entity"},
                   "perspectives": {"gui": flat, "fixed": {"parent": "minecraft:builtin/entity"}}}, open(f"{A}/models/item/{n}.json", "w"), indent=2)
    if len(sys.argv) > 1:
        sys.path[:0] = [os.path.join(HERE, "..", "glb")]; import icon
        o = Image.new("RGB", (420 * len(ALL), 1180), (92, 98, 104))
        for i, n in enumerate(ALL):
            c = f"{A}/creatures/butin_{n}.glb"; m = icon.still(c, "maintien" if "arc" in n else None, 0)
            for k, y in enumerate((-22, 62)): im = icon.render([m], 420, y, 12); o.paste(im, (i * 420, k * 440), im)
            ic = Image.open(f"{A}/textures/item/{n}.png").resize((256, 256), 0); o.paste(ic, (i * 420 + 80, 900), ic)
        o.save(sys.argv[1])
