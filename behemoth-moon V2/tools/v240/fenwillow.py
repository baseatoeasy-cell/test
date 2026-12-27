"""v2.40.0 - the jade statue Fenwillow (delivery "Fenwillow-Forge-1.20.1.zip", sculpture by 6 / @Atahan3D, CC BY 4.0: CREDITS-Fenwillow.txt
goes in the jar). Its block, its two OBJ halves and its picture, under the mod's own names.

    python fenwillow.py <unpacked zip>/Forge/src/main/resources
"""
import json
import os
import shutil
import sys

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
        "shade_quads": True, "flip_v": True, "emissive_ambient": False, "ambientocclusion": False,
        "textures": {"jade": f"behemothmoon:block/{ID}", "particle": f"behemothmoon:block/{ID}_eclats"}})
shutil.copy(f"{F}/models/block/fenwillow_upper.mtl", f"{A}/models/block/{ID}.mtl")
shutil.copy(f"{F}/textures/block/fenwillow.png", f"{A}/textures/block/{ID}.png")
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
