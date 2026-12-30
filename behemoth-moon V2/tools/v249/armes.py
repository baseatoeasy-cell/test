"""v2.49.0 - Ysmera's Thirst: a narrow blade of black silver split down its middle, a vein of blood running in it, fangs for a guard, a phial at the pommel.
python3 armes.py [preview.png]"""
import json, math, os, sys
import numpy as np
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'v248'))
from forge import *
from armes import wrap, crescent


def soif_ysmera():
    t = Thing("soif_ysmera"); rows = [(6.4, -1.5, 1.5)]
    for i in range(7):  # a blade that waves, sharper at each turn
        u = i / 6; y = 8 + 21.5 * u; k = .55 * math.sin(i * 1.9) * (1 - .5 * u); w = 2.15 - .55 * u; rows.append((y, -w + k, w + k))
    rows += [(32.4, -.95, .95), (35.4, -.05, .05)]
    for f, l, r in t.blade(rows, 1.0, .12, "noir", bevel=1.05, left="sang", right="argent", brush="v", base=.44):
        yy = np.linspace(7.6, 32.5, 90); x = .34 * np.sin(yy * .55) * np.clip((33 - yy) / 6, .2, 1)
        f.line(list(zip(x, yy)), .26, "sang", .1);
        for q in (12, 17.5, 23): f.line([(0, q), (.95, q + 1.5)], .08, "sang"); f.line([(0, q + 1.8), (-.95, q + 3.3)], .08, "sang")
    t.rod(-6.8, 5.0, .74, "cuir", paint=wrap("sang", 1.25)); [t.rod(y, y + .55, 1.0, "argent") for y in (-6.9, -.9, 4.3)]
    for s in (-1, 1):  # two fangs, bent towards the blade
        t.box((s * 2.6, 5.7, 0), (3.6, 1.7, 1.7), "argent", [("z", s * 14)], base=.55); t.box((s * 5.0, 7.0, 0), (1.5, 3.4, 1.2), "argent", [("z", -s * 20)], base=.62); t.box((s * 5.5, 9.4, 0), (.8, 2.6, .7), "os", [("z", -s * 4)], base=.78)
        t.box((s * 2.9, 4.4, 0), (2.4, .8, 1.0), "sang", [("z", s * 30)], base=.4); t.gem((s * 2.7, 5.8, 0), .55, .55, "sang", "sang", z=1.1)
    t.box((0, 5.7, 0), (3.0, 3.0, 2.2), "noir", [("z", 45)], chamfer=.5, base=.55); t.gem((0, 5.7, 0), 1.15, 1.15, "sang", "sang", z=1.65)
    t.box((0, -7.8, 0), (1.5, 1.2, 1.5), "argent", base=.6); t.gem((0, -9.6, 0), 1.25, 1.6, "sang", "sang", z=1.2); t.box((0, -11.4, 0), (.8, .9, .8), "argent", [("z", 45)], base=.7)
    return t


if __name__ == "__main__":
    n = "soif_ysmera"; p, W, q, size = soif_ysmera().write(); print(n, W, q, "quads", size // 1024, "KB"); icon64(p, f"{A}/textures/item/{n}.png", -14, 6, -45)
    m = json.load(open(f"{A}/models/item/lame_des_dragons.json")); s = json.dumps(m).replace("lame_des_dragons", n); open(f"{A}/models/item/{n}.json", "w").write(s)
    if len(sys.argv) > 1:
        sys.path[:0] = [os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "glb")]; import icon
        o = Image.new("RGB", (1100, 460), (92, 98, 104)); c = icon.still(f"{A}/creatures/butin_{n}.glb", None, 0)
        for k, y in enumerate((-22, 62)): im = icon.render([c], 420, y, 12); o.paste(im, (k * 420, 10), im)
        ic = Image.open(f"{A}/textures/item/{n}.png").resize((256, 256), 0); o.paste(ic, (842, 90), ic); o.save(sys.argv[1])
