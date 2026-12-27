# v2.41.0 - the round stones' look: an arrow (where they face on guard) and footsteps in a ring, cut in the Legion's black stone and in the Val's ivory one
import json, os, random
from PIL import Image, ImageDraw
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src/main/resources/assets/behemothmoon")
T = os.path.join(R, "textures/block")

def signe():
    """What is carved: 1 the ring, 2 the arrow, 3 the steps (32 x 32, the arrow to the north)."""
    m = Image.new("L", (32, 32), 0); d = ImageDraw.Draw(m)
    for y in range(32):
        for x in range(32):
            u, v = abs(x - 15.5), abs(y - 15.5)
            o = max(u, v, (u + v) * 0.72)
            if 13.2 <= o < 14.4 or 11.6 <= o < 12.2:
                m.putpixel((x, y), 1)
    for k, top in ((2, 6), (2, 11)):           # two chevrons
        for i in range(7):
            for e in range(3):
                for x in (15 - i, 16 + i):
                    m.putpixel((x, top + i + e), k)
    for x, y in ((12, 21), (18, 23), (12, 25)): # footsteps behind it: a sole and a heel
        d.rectangle((x, y - 1, x + 1, y + 1), fill=3)
    return m

def dessine(nom, base, creux, rebord, vifs, lueur):
    s = signe(); b = Image.open(os.path.join(T, base + ".png")).convert("RGBA").crop((0, 0, 32, 32)).copy(); rnd = random.Random(nom)
    g = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for y in range(32):
        for x in range(32):
            k = s.getpixel((x, y))
            if x in (0, 31) or y in (0, 31):
                b.putpixel((x, y), rebord[0 if x == 0 or y == 0 else 1] + (255,))
            if k:
                j = rnd.randint(-5, 5)
                b.putpixel((x, y), tuple(max(0, min(255, c + j)) for c in creux) + (255,))
                g.putpixel((x, y), vifs[k - 1] + (255,))
            elif y and s.getpixel((x, y - 1)):      # the lower lip of the groove catches the light
                p = b.getpixel((x, y)); b.putpixel((x, y), tuple(min(255, int(c * 1.18) + 6) for c in p[:3]) + (255,))
    b.save(os.path.join(T, nom + ".png")); g.save(os.path.join(T, nom + "_lueur.png"))

dessine("legion/pierre_de_ronde_legion", "legion/noir", (58, 24, 26), ((94, 52, 44), (24, 16, 22)), ((214, 46, 28), (255, 132, 44), (255, 84, 36)), 1)
dessine("val/pierre_de_ronde_val", "val/pierre", (20, 84, 78), ((250, 240, 214), (176, 152, 116)), ((214, 160, 72), (92, 244, 200), (60, 206, 170)), 1)

def ecrit(p, j):
    p = os.path.join(R, p); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(j, open(p, "w"), indent=2)

for nom, dossier, cote, dessous in (("pierre_de_ronde_legion", "legion", "frise", "noir"), ("pierre_de_ronde_val", "val", "liseret_jade", "pierre")):
    v = json.load(open(os.path.join(R, "models/block/veille_de_korvath.json")))
    v["textures"] = {"particle": f"behemothmoon:block/{dossier}/{dessous}", "cote": f"behemothmoon:block/{dossier}/{cote}", "signe": f"behemothmoon:block/{dossier}/{nom}", "lueur": f"behemothmoon:block/{dossier}/{nom}_lueur"}
    for e in v["elements"]:
        e["faces"].get("up", {}).pop("rotation", None)  # (the arrow goes where the stone faces)
    ecrit(f"models/block/{nom}.json", v)
    ecrit(f"models/item/{nom}.json", {"parent": f"behemothmoon:block/{nom}"})
    ecrit(f"blockstates/{nom}.json", {"variants": {f"facing={f}": {"model": f"behemothmoon:block/{nom}", **({"y": y} if y else {})} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
