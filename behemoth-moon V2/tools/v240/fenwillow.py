"""v2.40.0 - the jade statue Fenwillow (delivery "Fenwillow-Forge-1.20.1.zip", sculpture by 6 / @Atahan3D, CC BY 4.0: CREDITS-Fenwillow.txt
goes in the jar). Its block, its two OBJ halves and its picture, under the mod's own names.

    python fenwillow.py <unpacked zip>/Forge/src/main/resources
"""
import json
import os
import shutil
import sys

import numpy as np
from PIL import Image

SRC = sys.argv[1]
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../src/main/resources")
A, D = os.path.join(RES, "assets/behemothmoon"), os.path.join(RES, "data")
ID = "statue_de_fenwillow"


def write(p, d):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(d, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)


F = os.path.join(SRC, "assets/fenwillow")
for half in ("lower", "upper"):
    t = open(f"{F}/models/block/fenwillow_{half}.obj").read().replace(f"fenwillow_{half}.mtl", f"{ID}.mtl")
    open(f"{A}/models/block/{ID}_{half}.obj", "w").write(t)
    write(f"{A}/models/block/{ID}_{half}.json", {
        "parent": "minecraft:block/block", "loader": "forge:obj", "model": f"behemothmoon:models/block/{ID}_{half}.obj", "automatic_culling": False,
        "shade_quads": False, "flip_v": True, "emissive_ambient": False, "ambientocclusion": False,
        "textures": {"jade": f"behemothmoon:block/{ID}", "particle": f"behemothmoon:block/{ID}_eclats"}})
shutil.copy(f"{F}/models/block/fenwillow_upper.mtl", f"{A}/models/block/{ID}.mtl")


def lit():
    """The game lights a face by the nearest of six directions: on a round body, neighbouring triangles jump from one to another and
    leave jagged stains. So it lights her not at all (shade_quads), and a soft light, from her own normals, is painted in her picture."""
    im = np.asarray(Image.open(f"{F}/textures/block/fenwillow.png").convert("RGB")).astype(np.float32)
    h, w = im.shape[:2]
    light, seen = np.ones((h, w), np.float32), np.zeros((h, w), bool)
    sun = np.array([-0.42, 0.42, 0.80])  # (she looks to +z)
    sun /= np.linalg.norm(sun)
    for half in ("lower", "upper"):
        vt, vn, faces = [], [], []
        for line in open(f"{F}/models/block/fenwillow_{half}.obj"):
            q = line.split()
            if q and q[0] == "vt":
                vt.append((float(q[1]) * w, (1 - float(q[2])) * h))
            elif q and q[0] == "vn":
                vn.append([float(x) for x in q[1:4]])
            elif q and q[0] == "f":
                faces.append([[int(x) - 1 for x in c.split("/")] for c in q[1:4]])
        vt, vn = np.array(vt), np.array(vn)
        k = 0.70 + 0.16 * np.maximum(vn[:, 1], 0) + 0.10 * np.minimum(vn[:, 1], 0) + 0.24 * np.maximum(vn @ sun, 0) - 0.07 * np.maximum(-(vn @ sun), 0)
        for f in faces:
            (a, b, c), g = vt[[x[1] for x in f]], k[[x[2] for x in f]]
            x0, y0 = np.floor(np.minimum(np.minimum(a, b), c)).astype(int) - 2
            x1, y1 = np.ceil(np.maximum(np.maximum(a, b), c)).astype(int) + 2
            x0, y0, x1, y1 = max(x0, 0), max(y0, 0), min(x1, w), min(y1, h)
            d = (b[1] - c[1]) * (a[0] - c[0]) + (c[0] - b[0]) * (a[1] - c[1])
            if abs(d) < 1e-9 or x1 <= x0 or y1 <= y0:
                continue
            Y, X = np.mgrid[y0:y1, x0:x1] + 0.5
            u = ((b[1] - c[1]) * (X - c[0]) + (c[0] - b[0]) * (Y - c[1])) / d
            v = ((c[1] - a[1]) * (X - c[0]) + (a[0] - c[0]) * (Y - c[1])) / d
            t = 1 - u - v
            e = 1.6 * max(np.hypot(*(a - b)), np.hypot(*(b - c)), np.hypot(*(c - a))) / abs(d)  # (a pixel and a half of margin)
            out = np.minimum(np.minimum(u, v), t)
            inside, near = out >= -1e-6, out >= -e
            m = np.clip(u, 0, 1) * g[0] + np.clip(v, 0, 1) * g[1] + np.clip(t, 0, 1) * g[2]
            S, L = seen[y0:y1, x0:x1], light[y0:y1, x0:x1]
            put = inside | (near & ~S)
            L[put] = m[put]
            S[inside] = True
    light[light == 1] = 0.8
    Image.fromarray(np.clip(im * light[..., None], 0, 255).round().astype(np.uint8)).save(f"{A}/textures/block/{ID}.png")


lit()
shutil.copy(f"{F}/textures/block/jade.png", f"{A}/textures/block/{ID}_eclats.png")
shutil.copy(f"{F}/textures/item/statue.png", f"{A}/textures/item/{ID}.png")
shutil.copy(os.path.join(SRC, "CREDITS.txt"), os.path.join(RES, "CREDITS-Fenwillow.txt"))
write(f"{A}/blockstates/{ID}.json", {"variants": {f"facing={f},half={h}": {"model": f"behemothmoon:block/{ID}_{h}", "y": y}
                                                  for f, y in (("north", 180), ("south", 0), ("west", 90), ("east", 270)) for h in ("lower", "upper")}})
write(f"{A}/models/item/{ID}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"behemothmoon:item/{ID}"}})
write(f"{D}/behemothmoon/loot_tables/blocks/{ID}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"behemothmoon:{ID}"}], "conditions": [
    {"condition": "minecraft:block_state_property", "block": f"behemothmoon:{ID}", "properties": {"half": "lower"}}, {"condition": "minecraft:survives_explosion"}]}]})
# as the two other sculptures of the Vale (recipes/val/dragon, valcorne): polished selenite on a plinth
write(f"{D}/behemothmoon/recipes/val/fenwillow.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": [" S ", "SES", " P "],
      "key": {"S": {"item": "behemothmoon:polished_selenite"}, "E": {"item": "behemothmoon:pollen_jade"}, "P": {"item": "behemothmoon:val_socle"}}, "result": {"item": f"behemothmoon:{ID}", "count": 1}})
p = f"{D}/minecraft/tags/blocks/mineable/pickaxe.json"
t = json.load(open(p))
if f"behemothmoon:{ID}" not in t["values"]:
    t["values"].append(f"behemothmoon:{ID}")
    write(p, t)
print("Fenwillow", os.path.getsize(f"{A}/textures/block/{ID}.png"))
