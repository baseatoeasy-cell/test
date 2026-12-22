"""v2.36.0 - the deck ballista, at a siege engine's size (Alexandre, 22/12: "plus grande, réaliste"): a mount that stays, a
fork that turns, a stock that also rises, two arms that bend, the rope, the winch, the bolt. Aims along +Z; pivot (8, 20, 8)."""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon"); D = os.path.join(HERE, "..", "..", "src", "main", "resources", "data", "behemothmoon"); M = "behemothmoon"
TEX = ["acier", "bois", "bronze", "lin", "or", "rouille", "fer", "bordage", "brai", "rouge", "os", "cuir", "rubis"]


def box(a, b, tex, only=None):
    """A box with its texture laid at 32 px a block (never stretched)."""
    (x0, y0, z0), (x1, y1, z1) = a, b; dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
    def uv(u, v, s): o = (s * 3) % 5; return [round(o, 3), round(o, 3), round(o + min(u, 16 - o), 3), round(o + min(v, 16 - o), 3)]
    f = {"north": uv(dx, dy, 1), "south": uv(dx, dy, 2), "east": uv(dz, dy, 0), "west": uv(dz, dy, 3), "up": uv(dx, dz, 1), "down": uv(dx, dz, 4)}
    return {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": {k: {"uv": v, "texture": "#" + tex} for k, v in f.items() if only is None or k in only}}


def sym(a, b, tex):
    """The box and its mirror about x = 8."""
    return [box(a, b, tex), box((16 - b[0], a[1], a[2]), (16 - a[0], b[1], b[2]), tex)]


B = box
base = [B((5.2, 0, -5), (10.8, 2.6, 21), "bois"), B((-5, 0, 5.2), (21, 2.61, 10.8), "bois"), *[B((4.6, 0, z), (11.4, 3.1, z + 2), "fer") for z in (-5.6, 19.6)], *[B((x, 0, 4.6), (x + 2, 3.1, 11.4), "fer") for x in (-5.6, 19.6)],
        B((3.6, 2.6, 3.6), (12.4, 4.2, 12.4), "bronze"), B((5.2, 4.2, 5.2), (10.8, 12.4, 10.8), "bordage"), *sym((3.6, 4.2, 6.9), (5.2, 9.6, 9.1), "bois"), B((6.9, 4.2, 3.6), (9.1, 9.6, 5.2), "bois"), B((6.9, 4.2, 10.8), (9.1, 9.6, 12.4), "bois"),
        *[B((x, 3, z), (x + 1.4, 4.4, z + 1.4), "or") for x in (4.2, 10.4) for z in (4.2, 10.4)], B((4.4, 12.4, 4.4), (11.6, 14, 11.6), "fer"), B((5, 11, 5), (11, 11.8, 11), "or")]
fork = [B((2.6, 14, 4.8), (13.4, 15.6, 11.2), "bronze"), *sym((2.6, 15.6, 5.6), (4.4, 22.4, 10.4), "brai"), *sym((2.1, 18.4, 6.4), (2.7, 21.6, 9.6), "or"), *sym((2.4, 22.4, 5.4), (4.6, 23.2, 10.6), "bronze"), B((3.4, 14.6, 4), (12.6, 15.2, 12), "or")]
stock = [B((6, 18.2, -15), (10, 21, 27), "bois"), B((5.6, 17.8, -15.4), (10.4, 21.4, -12.6), "bronze"), B((5.6, 17.8, 25), (10.4, 21.4, 27.6), "bronze"), B((5.7, 17.9, 6), (10.3, 21.3, 10), "fer"),
         *sym((6.2, 21, -11), (7.2, 21.9, 26), "acier"), B((4.4, 19.2, 7), (11.6, 20.8, 9), "or"),                       # rails, trunnion
         B((-1.6, 14.6, 17.4), (17.6, 16.4, 24.6), "brai"), B((-1.6, 25.6, 17.4), (17.6, 27.4, 24.6), "brai"),            # the frame of the springs
         *sym((-1.7, 16.4, 18), (0.1, 25.6, 24), "bois"), *sym((4.1, 16.4, 18), (5.5, 25.6, 24), "bois"),
         *sym((0.5, 13.9, 19.2), (3.7, 28.1, 22.8), "lin"), *sym((0.1, 13.4, 18.8), (4.1, 14.6, 23.2), "bronze"), *sym((0.1, 27.4, 18.8), (4.1, 28.6, 23.2), "bronze"), *sym((1.6, 12.9, 18), (2.6, 13.4, 24), "fer"), *sym((1.6, 28.6, 18), (2.6, 29.1, 24), "fer"),
         *sym((-1.9, 14.4, 24.6), (5.6, 16.6, 25.2), "or"), *sym((-1.9, 25.4, 24.6), (5.6, 27.6, 25.2), "or"),
         B((6.2, 27.4, 19.6), (9.8, 29.4, 22.4), "bronze"), B((7, 29.4, 20.2), (9, 31.6, 21.8), "or"),                    # crest
         B((3.2, 17.4, -12), (12.8, 18.2, -8.6), "fer"), *sym((3.2, 16.6, -12.4), (4.4, 21, -8.2), "fer")]                # winch cheeks
winch = [B((0.4, 18.6, -11), (15.6, 20, -9.6), "acier"), *sym((-0.8, 15.6, -11.1), (0.4, 23, -9.5), "bois"), *sym((-0.9, 18.5, -13.7), (0.3, 20.1, -6.9), "bois"), B((5, 18.2, -11.4), (11, 20.4, -9.2), "lin")]
arm = [B((-12.5, 19.7, 20), (2.1, 22.1, 22), "bois"), B((-12.9, 19.4, 19.6), (-10.4, 22.4, 22.4), "bronze"), B((-6.6, 19.5, 19.8), (-5.2, 22.3, 22.2), "fer"), B((-2.4, 19.5, 19.8), (-1, 22.3, 22.2), "fer"), B((-13.7, 20.4, 20.4), (-12.9, 21.4, 21.6), "or")]
rope = [B((7.55, 7.55, 0), (8.45, 8.45, 16), "lin")]
bolt = [B((7.35, 7.35, -8), (8.65, 8.65, 20), "bois"), B((6.9, 6.9, 18.6), (9.1, 9.1, 20.4), "or"), B((7.1, 6.4, 20.4), (8.9, 9.6, 23), "acier"), B((6.4, 7.1, 20.4), (9.6, 8.9, 23), "acier"), B((7.3, 7.0, 23), (8.7, 9.0, 25.4), "acier"), B((7.6, 7.6, 25.4), (8.4, 8.4, 27.2), "acier"),
        B((7.8, 5.6, -8), (8.2, 10.4, -2.4), "rouge"), B((5.6, 7.8, -8), (10.4, 8.2, -2.4), "rouge"), B((7.2, 7.2, -9), (8.8, 8.8, -8), "os")]
claw = [B((7, 20.9, -1), (9, 23.8, 1.2), "acier"), B((6.4, 20.9, -2.6), (9.6, 22, -1), "bronze")]
PARTS = {"base": base, "fourche": fork, "fut": stock, "treuil": winch, "bras": arm, "corde": rope, "carreau": bolt, "griffe": claw}


def turned(e, dx=0, dy=0, dz=0):
    e = json.loads(json.dumps(e)); e["from"] = [round(a + b, 3) for a, b in zip(e["from"], (dx, dy, dz))]; e["to"] = [round(a + b, 3) for a, b in zip(e["to"], (dx, dy, dz))]; return e


def mirror(e):
    e = json.loads(json.dumps(e)); a, b = e["from"][0], e["to"][0]; e["from"][0], e["to"][0] = round(16 - b, 3), round(16 - a, 3); return e


def model(elements, **k):
    used = {f["texture"][1:] for e in elements for f in e["faces"].values()}
    return {**k, "textures": {"particle": f"{M}:block/legion/bois", **{t: f"{M}:block/legion/{t}" for t in TEX if t in used}}, "elements": elements}


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w", encoding="utf-8"), separators=(",", ":"))


def main():
    for n, el in PARTS.items():
        for e in el:
            assert all(-16 <= v <= 32 for v in e["from"] + e["to"]), (n, e["from"], e["to"])
        w(f"{A}/models/block/legion/baliste_{n}.json", model(el))
    whole = base + fork + stock + winch + arm + [mirror(e) for e in arm] + claw + [turned(e, 0, 14.9, 4) for e in bolt]
    w(f"{A}/models/block/legion/baliste.json", model(base))
    w(f"{A}/models/item/legion_baliste.json", {**model(whole), "gui_light": "side", "display": {"gui": {"rotation": [24, 215, 0], "translation": [0, -0.4, 0], "scale": [.36, .36, .36]}, "ground": {"translation": [0, 2, 0], "scale": [.22, .22, .22]},
      "fixed": {"rotation": [0, 90, 0], "scale": [.4, .4, .4]}, "thirdperson_righthand": {"rotation": [70, 45, 0], "translation": [0, 2.5, 0], "scale": [.24, .24, .24]}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [.24, .24, .24]}}})
    w(f"{D}/recipes/legion_baliste.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SCS", "ILI", "PPP"], "key": {"S": {"item": "minecraft:string"}, "C": {"item": "minecraft:crossbow"}, "I": {"item": "minecraft:iron_ingot"}, "L": {"item": f"{M}:raw_sanguinite"}, "P": {"item": f"{M}:charred_planks"}}, "result": {"item": f"{M}:legion_baliste"}})
    print("ballista:", {n: len(e) for n, e in PARTS.items()})
    return whole


def preview(els, out, yaw=35, pitch=22, size=620):
    from PIL import Image, ImageDraw; import math
    avg = {t: Image.open(f"{A}/textures/block/legion/{t}.png").convert("RGB").resize((1, 1)).getpixel((0, 0)) for t in TEX}
    cy, sy, cp, sp = math.cos(math.radians(yaw)), math.sin(math.radians(yaw)), math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    def P(p):
        x, y, z = p[0] - 8, p[1] - 14, p[2] - 8; x, z = x * cy + z * sy, -x * sy + z * cy; y, z = y * cp + z * sp, -y * sp + z * cp; return x, y, z
    import numpy as np; s = size / 52; img = np.zeros((size, size, 3)) + 60; zb = np.full((size, size), 1e9)
    Y, X = np.mgrid[0:size, 0:size]; X = (X - size / 2) / s; Y = (size / 2 - Y) / s
    for e in els:
        a, b = e["from"], e["to"]; c = lambda i, j, k: (a[0] if i == 0 else b[0], a[1] if j == 0 else b[1], a[2] if k == 0 else b[2])
        for name, q, sh in (("up", (c(0, 1, 0), c(1, 1, 0), c(0, 1, 1)), 1.15), ("down", (c(0, 0, 0), c(1, 0, 0), c(0, 0, 1)), .5), ("north", (c(0, 0, 0), c(1, 0, 0), c(0, 1, 0)), .8), ("south", (c(0, 0, 1), c(1, 0, 1), c(0, 1, 1)), .8), ("west", (c(0, 0, 0), c(0, 0, 1), c(0, 1, 0)), .65), ("east", (c(1, 0, 0), c(1, 0, 1), c(1, 1, 0)), .65)):
            if name not in e["faces"]: continue
            o, u, v = map(P, q); u = [u[i] - o[i] for i in range(3)]; v = [v[i] - o[i] for i in range(3)]; det = u[0] * v[1] - u[1] * v[0]
            if abs(det) < 1e-6: continue
            al = ((X - o[0]) * v[1] - (Y - o[1]) * v[0]) / det; be = ((Y - o[1]) * u[0] - (X - o[0]) * u[1]) / det; z = o[2] + al * u[2] + be * v[2]; m = (al >= 0) & (al <= 1) & (be >= 0) & (be <= 1) & (z < zb)
            zb[m] = z[m]; img[m] = np.array(avg[e["faces"][name]["texture"][1:]]) * sh * 1.5
    Image.fromarray(img.clip(0, 255).astype("uint8")).save(out)


if __name__ == "__main__":
    els = main()
    if len(sys.argv) > 1:
        preview(els, sys.argv[1] + "_a.png"); preview(els, sys.argv[1] + "_b.png", 215, 25)
