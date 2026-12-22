"""v2.36.0 - block files of the vigil stones (and of what follows): python3 tools/v236/ressources.py"""
import json, os
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, "..", "..", "src", "main", "resources"); A = os.path.join(RES, "assets", "behemothmoon"); D = os.path.join(RES, "data", "behemothmoon"); M = "behemothmoon"


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)


T = os.path.join(A, "textures", "block", "legion") + "/"
for b, n in (("veille_de_korvath", 1), ("veille_d_ysmera", 2), ("veille_du_chef", 3)):
    im = Image.open(T + f"rune{n}.png").convert("RGBA"); glow = Image.new("RGBA", im.size, (0, 0, 0, 0)); cold = im.copy()
    for y in range(im.height):
        for x in range(im.width):
            r, g, bl, a = im.getpixel((x, y))
            if r > 150 and r > bl * 1.5:      # the sign itself
                glow.putpixel((x, y), (255, int(g * .72), int(bl * .5), 255)); k = (r + g + bl) / 3
                cold.putpixel((x, y), (int(k * .52), int(k * .44), int(k * .48), 255))
    glow.save(T + b + "_lueur.png"); cold.save(T + b + ".png")
    side = {"texture": "#cote"}
    base = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {**{f: {"texture": "#cote", "cullface": f} for f in ("north", "south", "east", "west")}, "down": {"texture": "#cote", "cullface": "down"}, "up": {"texture": "#signe", "cullface": "up", "rotation": 180}}}
    lit = {"from": [0, 16.02, 0], "to": [16, 16.02, 16], "shade": False, "faces": {"up": {"texture": "#lueur", "rotation": 180, "forge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}}}}
    tex = {"particle": f"{M}:block/legion/noir", "cote": f"{M}:block/legion/frise", "signe": f"{M}:block/legion/{b}", "lueur": f"{M}:block/legion/{b}_lueur"}
    w(f"{A}/models/block/{b}_eteinte.json", {"parent": "minecraft:block/block", "textures": {k: v for k, v in tex.items() if k != "lueur"}, "elements": [base]})
    w(f"{A}/models/block/{b}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tex, "elements": [base, lit]})
    w(f"{A}/models/item/{b}.json", {"parent": f"{M}:block/{b}"})
    w(f"{A}/blockstates/{b}.json", {"variants": {f"facing={f},lit={str(l).lower()}": {"model": f"{M}:block/{b}" + ("" if l else "_eteinte"), **({"y": y} if y else {})}
                                                for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for l in (True, False)}})
print("vigil stones written")
