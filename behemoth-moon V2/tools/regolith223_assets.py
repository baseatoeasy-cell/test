"""v2.23.0 - "Les terrasses du Croissant" V02: copies the delivery's textures, models, blockstates, recipes and tags
into the mod, writes the blocks' loot tables and the fins' armour layer.
Usage: python3 tools/regolith223_assets.py <unpacked delivery folder (with assets/ and data/)>"""
import json, os, shutil, sys

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
RES = os.path.join(ROOT, "src", "main", "resources")
MOD = "behemothmoon"


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def copy_tree(src, dst):
    n = 0
    for base, _, files in os.walk(src):
        for name in files:
            if name.endswith(".md") or (base.endswith("lang")):
                continue
            rel = os.path.relpath(os.path.join(base, name), src)
            out = os.path.join(dst, rel)
            os.makedirs(os.path.dirname(out), exist_ok=True)
            shutil.copyfile(os.path.join(base, name), out)
            n += 1
    return n


def item(name, count=None, conditions=None, functions=None):
    e = {"type": "minecraft:item", "name": f"{MOD}:{name}"}
    fn = list(functions or [])
    if count:
        fn.insert(0, {"function": "minecraft:set_count", "count": count})
    if fn:
        e["functions"] = fn
    if conditions:
        e["conditions"] = conditions
    return e


def age(block, value):
    return {"condition": "minecraft:block_state_property", "block": f"{MOD}:{block}", "properties": {"age": str(value)}}


def table(*pools):
    return {"type": "minecraft:block", "pools": [dict(rolls=1, **p) for p in pools]}


def loot():
    d = os.path.join(RES, "data", MOD, "loot_tables", "blocks")
    survives = [{"condition": "minecraft:survives_explosion"}]
    # seigle: ripe, 1 seigle and 1 to 3 seeds (Fortune adds as for wheat); green, its seed back
    write(os.path.join(d, "culture_seigle_embruns.json"), table(
        {"entries": [{"type": "minecraft:alternatives", "children": [
            item("seigle_embruns", conditions=[age("culture_seigle_embruns", 7)]),
            item("graines_seigle_embruns")]}]},
        # ripe: 1 to 3 seeds (sheet 01), Fortune adds as for wheat
        {"entries": [item("graines_seigle_embruns", count={"type": "minecraft:uniform", "min": 1, "max": 3},
                          functions=[{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                                      "formula": "minecraft:binomial_with_bonus_count", "parameters": {"extra": 0, "probability": 0.5714286}}])],
         "conditions": [age("culture_seigle_embruns", 7)]}))
    # the prunellier: its cutting back; ripe, 2 or 3 sloes too
    write(os.path.join(d, "prunellier_du_croissant.json"), table(
        {"entries": [item("bouture_prunellier")], "conditions": survives},
        {"entries": [item("prunelle_du_croissant", count={"type": "minecraft:uniform", "min": 2, "max": 3})],
         "conditions": [age("prunellier_du_croissant", 4)]}))
    # the farmed kelp: its cutting back; ripe, 2 or 3 blades too
    write(os.path.join(d, "varech_du_croissant_cultive.json"), table(
        {"entries": [item("bouture_varech_du_croissant")], "conditions": survives},
        {"entries": [item("lamelle_varech_du_croissant", count={"type": "minecraft:uniform", "min": 2, "max": 3})],
         "conditions": [age("varech_du_croissant_cultive", 3)]}))
    for name in ("mangeoire_croissant", "balise_de_plongee"):
        write(os.path.join(d, name + ".json"), table({"entries": [item(name)], "conditions": survives}))


def armour_layer():
    """The Palmes des criques worn: lilac membranes on the feet, in the item's own colours."""
    from PIL import Image
    icon = Image.open(os.path.join(RES, "assets", MOD, "textures", "item", "palmes_des_criques.png")).convert("RGBA")
    px = [p for p in icon.getdata() if p[3] > 200]
    px.sort(key=lambda p: p[0] + p[1] + p[2])
    dark, mid, light = px[len(px) // 6], px[len(px) // 2], px[len(px) * 5 // 6]
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    # the leg box at (0,16): 4 deep, 4 wide, 12 high; sides from y 20, the sole at (8,16)
    for x in range(0, 16):
        for y in range(28, 32):
            c = mid if (x + y) % 3 else light
            if y == 28:
                c = dark
            img.putpixel((x, y), c)
    for x in range(8, 12):
        for y in range(16, 20):
            img.putpixel((x, y), dark if (x + y) % 2 else mid)
    # the membrane flaring at the toes (front face x 4..8)
    for x in range(4, 8):
        img.putpixel((x, 27), light)
    out = os.path.join(RES, "assets", MOD, "textures", "models", "armor", "palmes_des_criques_layer_1.png")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    img.save(out)


if __name__ == "__main__":
    src = sys.argv[1]
    n = copy_tree(os.path.join(src, "assets", MOD), os.path.join(RES, "assets", MOD))
    n += copy_tree(os.path.join(src, "data", MOD), os.path.join(RES, "data", MOD))
    loot()
    armour_layer()
    print("regolith 2.23 assets:", n, "files copied")
