"""v2.48.0 - the selenite automaton: its model (creatures/automate_selenien.glb), its head as a block. python3 automate.py [preview.png]"""
import json, os, sys
from forge import *


def eyes(sh):
    x, y = sh.grid(); m = (np.abs(y) < 1.25) & (np.abs(x) < 3.5); sh.paint(m, "noir", -.2); e = (np.abs(np.abs(x) - 1.75) < .75) & (np.abs(y) < .62); sh.light(e, "jade", (np.abs(np.abs(x) - 1.75) < .3) & (np.abs(y) < .3))


def automate():
    t = Thing("automate_selenien"); c = t.bone("corps", (0, 12, 0)); h = t.bone("tete", (0, 17.4, 0), c); r = t.bone("anneau", (0, 6.6, 0), c); k = t.bone("cristal", (0, 6.6, 0), c)
    # the trunk: selenite plates on a dark frame, a moon's window over the heart
    t.box((0, 13.6, 0), (7.2, 6.4, 5.6), "jade", chamfer=1.1, bone=c, base=.52)

    def chest(sh):
        x, y = sh.grid(); d = np.hypot(x, y); sh.paint(d < 2.0, "noir"); sh.light((d < 1.45) & (np.hypot(x - .75, y - .3) > 1.1), "lune", (d < 1.3) & (np.hypot(x - .85, y - .3) > 1.35)); sh.paint((d < 2.0) & (d > 1.62), "or", .2)
    t.box((0, 13.8, 2.75), (4.8, 4.8, .9), "argent", chamfer=1.2, bone=c, base=.6, faces={"front": chest}); t.box((0, 13.8, -2.9), (4.4, 4.8, 1.4), "basalte", chamfer=.7, bone=c)
    for y in (14.9, 12.7): t.box((0, y, -3.75), (2.6, .7, .3), "sculk", bone=c); t.sheets[-6].glow[:] = np.array(G["jade"]) * .7; t.sheets[-5].glow[:] = np.array(G["jade"]) * .7
    t.box((0, 10.1, 0), (5.4, 1.2, 4.4), "or", chamfer=.4, bone=c); t.box((0, 9.0, 0), (3.6, 1.4, 3.2), "basalte", chamfer=.4, bone=c); t.box((0, 17.0, 0), (3.0, .9, 2.8), "basalte", bone=c)
    # it stands on nothing: a crystal under it, a ring turning about
    for i in range(4): t.gem((0, 5.6, 0), 1.7, 3.6, "jade", "jade", bone=k, rot=[("y", 45 * i)], z=.9)
    for i in range(10):
        a = 36 * i; q = math.radians(a); t.box((4.0 * math.sin(q), 6.6, 4.0 * math.cos(q)), (2.1, .8, .8), "or" if i % 5 else "argent", [("y", a)], bone=r, base=.55)
        if i % 5 == 0: t.gem((4.6 * math.sin(q), 6.6, 4.6 * math.cos(q)), .6, .8, "argent", "lune", bone=r, rot=[("y", a)], z=.6)
    # the head: a visor, two horns of silver like a moon lying down
    t.box((0, 20.6, 0), (8.0, 6.2, 6.8), "jade", chamfer=1.2, bone=h, base=.55, faces={"front": eyes}); t.box((0, 23.9, 0), (5.4, .8, 5.0), "or", chamfer=.4, bone=h); t.box((0, 18.3, 3.2), (4.2, 1.1, .8), "argent", bone=h, base=.6)
    for s in (-1, 1):
        t.box((s * 4.4, 20.8, 0), (1.1, 3.2, 3.2), "or", chamfer=.4, bone=h)
        for i, (x, y, a, w) in enumerate(((4.7, 23.2, 14, 1.3), (4.2, 25.4, -14, 1.05), (3.2, 27.1, -44, .75))): t.box((s * x, y, 0), (w, 2.5, w), "argent", [("z", -s * a)], bone=h, base=.62)
    t.gem((0, 24.6, 1.6), .8, 1.1, "argent", "lune", bone=h, z=.6)
    for s, n in ((-1, "bras_d"), (1, "bras_g")):
        b = t.bone(n, (s * 4.9, 15.4, 0), c); t.box((s * 5.3, 15.4, 0), (2.4, 2.6, 2.8), "argent", chamfer=.6, bone=b, base=.6); t.box((s * 5.6, 12.7, 0), (1.3, 3.4, 1.4), "basalte", bone=b); t.box((s * 5.7, 9.7, 0), (2.3, 3.2, 2.4), "jade", chamfer=.6, bone=b, base=.52); t.box((s * 5.7, 8.0, 0), (2.6, .7, 2.7), "or", bone=b)
        if s < 0:  # the mending hand: a stone between three fingers
            t.gem((s * 5.7, 6.0, 0), .9, 1.5, "jade", "jade", bone=b, z=.9)
            for a in (0, 120, 240): q = math.radians(a); t.box((s * 5.7 + 1.1 * math.sin(q), 6.6, 1.1 * math.cos(q)), (.5, 2.6, .5), "argent", [("y", a)], bone=b, base=.65)
        else:
            for x in (-.75, .75): t.box((s * 5.7 + x, 6.6, .3), (.7, 2.3, 1.7), "basalte", bone=b, base=.6)
            t.box((s * 5.7, 6.7, -1.0), (.7, 1.8, .6), "basalte", bone=b, base=.6)
    return t


def head_block():
    """The head alone, set on two selenite blocks: a block like the other automatons' heads."""
    T = f"{A}/textures/block"; d = 2  # 32 texels a block
    def sheet(pal, w, h, seed, f=None, **k):
        s = Sheet(pal, -w / 2, -h / 2, w, h, seed=seed, d=d, **k)
        if f: f(s)
        return np.clip(s.rgb + s.glow * .85, 0, 255).round().astype("u1")
    im = np.zeros((32, 32, 4), "u1")
    def eye(s): x, y = s.grid(); s.paint((np.abs(y) < 2) & (np.abs(x) < 4.4), "noir", -.2); s.light((np.abs(np.abs(x) - 2.2) < 1.0) & (np.abs(y) < 1), "jade", (np.abs(np.abs(x) - 2.2) < .5) & (np.abs(y) < .5), dim=0)
    im[0:16, 0:20, :3] = sheet("jade", 10, 8, 3, eye, base=.55); im[16:32, 0:20, :3] = sheet("jade", 10, 8, 4, base=.52); im[0:16, 20:32, :3] = sheet("or", 6, 8, 5, base=.55); im[16:32, 20:32, :3] = sheet("argent", 6, 8, 6, base=.62); im[..., 3] = 255
    Image.fromarray(im, "RGBA").save(f"{T}/tete_selenienne.png", optimize=True)
    u = lambda *a: {"uv": list(a), "texture": "#t"}; F, S, O, M = (0, 0, 10, 8), (0, 8, 10, 16), (10, 0, 16, 8), (10, 8, 16, 16)
    def el(a, b, f, **k): return {"from": a, "to": b, "faces": {n: u(*(k.get(n, f))) for n in ("north", "south", "east", "west", "up", "down")}, **({"rotation": k["rot"]} if "rot" in k else {})}
    e = [el([3, 1, 3], [13, 9, 13], S, north=F), el([4.5, 0, 4.5], [11.5, 1, 11.5], O), el([4.5, 9, 4.5], [11.5, 10, 11.5], O), el([1.6, 3, 5.5], [3, 7, 10.5], O), el([13, 3, 5.5], [14.4, 7, 10.5], O), el([1.4, 7, 7.2], [3, 11.5, 8.8], M), el([13, 7, 7.2], [14.6, 11.5, 8.8], M),
         el([2.4, 11.5, 7.3], [3.8, 14, 8.7], M), el([12.2, 11.5, 7.3], [13.6, 14, 8.7], M), el([5.5, 1.5, 2.3], [10.5, 3, 3], M)]
    json.dump({"parent": "block/block", "textures": {"t": "behemothmoon:block/tete_selenienne", "particle": "behemothmoon:block/tete_selenienne"}, "elements": e}, open(f"{A}/models/block/tete_selenienne.json", "w"))
    json.dump({"variants": {f"facing={f}": {"model": "behemothmoon:block/tete_selenienne", "y": y} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, open(f"{A}/blockstates/tete_selenienne.json", "w"))
    json.dump({"parent": "behemothmoon:block/tete_selenienne"}, open(f"{A}/models/item/tete_selenienne.json", "w"))


if __name__ == "__main__":
    p = f"{A}/creatures/automate_selenien.glb"; print(automate().write(p)); head_block()
    if len(sys.argv) > 1:
        sys.path[:0] = [os.path.join(HERE, "..", "glb")]; import icon
        m = icon.still(p); o = Image.new("RGB", (1500, 500), (92, 98, 104))
        for i, y in enumerate((-28, 40, 180)): im = icon.render([m], 500, y, 8); o.paste(im, (i * 500, 0), im)
        o.save(sys.argv[1])
