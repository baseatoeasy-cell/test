"""v2.35.0 - block files, icons, loot and egg models of the elders' furniture, the trophies and the new creatures."""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(HERE, "..", "glb"), HERE]
import icon, part
RES = os.path.join(HERE, "..", "..", "src", "main", "resources"); A = os.path.join(RES, "assets", "behemothmoon"); D = os.path.join(RES, "data", "behemothmoon"); C = os.path.join(A, "creatures") + "/"
M = "behemothmoon"


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(o, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)


# trophies: the helm and the mask, cut out of the bosses' own models as they stand at rest
part.cut(C + "korvath.glb", C + "trophee_korvath.glb", ["casque", "cimier"], pose=("korvath.repos", 0), scale=0.74, base=5 / 16)
part.cut(C + "ysmera.glb", C + "trophee_ysmera.glb", ["masque", "boucleD", "pointeD", "boucleG", "pointeG", "glandHaut"], pose=("ysmera.veille", 0), scale=1.12, base=5 / 16)
STILL = {"fauteuil_des_memoires": ("repos", 0, "minecraft:block/dark_oak_planks"), "pupitre_des_memoires": ("lire", 0, "minecraft:block/dark_oak_planks"), "banc_du_temple": ("repos", 0, "minecraft:block/calcite"),
         "table_du_val": ("projection", 5.5, "minecraft:block/calcite"), "jardiniere_de_jade": ("floraison", 5.1, "minecraft:block/calcite"), "lanterne_de_releve": ("rallumer", 4.5, "minecraft:block/calcite"),
         "trophee_korvath": (None, 0, "minecraft:block/polished_blackstone"), "trophee_ysmera": (None, 0, "minecraft:block/polished_blackstone")}
for b, (clip, t, dust) in STILL.items():
    trophy = b.startswith("trophee")
    icon.render([icon.still(C + b + ".glb", clip, t)], 64, -30 if trophy else -40, 14 if trophy else 28, ss=4).save(os.path.join(A, "textures", "item", b + ".png"))
    w(os.path.join(A, "models", "item", b + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/{b}"}})
    if trophy:
        gold = "minecraft:block/gold_block"; st = dust
        def box(a, c, tex): return {"from": a, "to": c, "faces": {f: {"texture": tex, **({"cullface": "down"} if f == "down" and a[1] == 0 else {})} for f in ("north", "south", "east", "west", "up", "down")}}
        w(os.path.join(A, "models", "block", b + ".json"), {"parent": "minecraft:block/block", "textures": {"particle": st, "s": st, "g": gold},
          "elements": [box([2, 0, 2], [14, 2, 14], "#s"), box([3, 2, 3], [13, 3, 13], "#g"), box([4, 3, 4], [12, 5, 12], "#s")]})
    else:
        w(os.path.join(A, "models", "block", b + ".json"), {"textures": {"particle": dust}})
    w(os.path.join(A, "blockstates", b + ".json"), {"variants": {"": {"model": f"{M}:block/{b}"}}})
    w(os.path.join(D, "loot_tables", "blocks", b + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{M}:{b}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for tag, ids in (("axe", ["fauteuil_des_memoires", "pupitre_des_memoires"]), ("pickaxe", ["banc_du_temple", "table_du_val", "jardiniere_de_jade", "lanterne_de_releve", "trophee_korvath", "trophee_ysmera"])):
    p = os.path.join(RES, "data", "minecraft", "tags", "blocks", "mineable", tag + ".json"); d = json.load(open(p, encoding="utf-8"))
    d["values"] += [f"{M}:{i}" for i in ids if f"{M}:{i}" not in d["values"]]; w(p, d)


def pool(item, lo, hi):
    return {"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}], "entries": [{"type": "minecraft:item", "name": f"{M}:{item}", "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}]}


# existing materials, many of them, and one trophy each (Alexandre, 22/12)
w(os.path.join(D, "loot_tables", "entities", "korvath.json"), {"type": "minecraft:entity", "pools": [pool("trophee_korvath", 1, 1), pool("sanguinite_block", 4, 6), pool("heliorite", 3, 5), pool("raw_sanguinite", 6, 10), pool("lunar_coal", 8, 14)]})
w(os.path.join(D, "loot_tables", "entities", "ysmera.json"), {"type": "minecraft:entity", "pools": [pool("trophee_ysmera", 1, 1), pool("sanguinite_block", 5, 8), pool("heliorite", 5, 8), pool("lunar_coal", 10, 16)]})
for e in ["korvath", "ysmera", "golem_de_selenite", "gardien_des_memoires", "grand_gardien"] + ["garde_" + s for s in ("lancier", "rempart", "archer", "soigneuse", "prismiste", "cavalier", "eclaireuse")]:
    w(os.path.join(A, "models", "item", e + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
# Korvath's experience, as Ysmera's: a great deal
for k in ("korvath", "korvath_i", "korvath_ii", "korvath_iii"):
    p = os.path.join(RES, "behemothmoon_creatures", k + ".json"); d = json.load(open(p, encoding="utf-8")); d["xp"] = [1000, 1200]; w(p, d)
print("resources written")
