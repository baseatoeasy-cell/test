"""v2.24.0 - the Voile de traversee set down like a banner: block models (standing / on a wall), blockstates, loot, and
the sail's texture on the block atlas. Usage: python3 tools/regolith224_assets.py"""
import json, os, shutil

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
A = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon")
D = os.path.join(ROOT, "src", "main", "resources", "data", "behemothmoon")


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")


def wood(frm, to, axis="y"):
    """A pole of stripped crescent log; its bark grain along the pole (uv rotated for a horizontal one)."""
    rot = 0 if axis == "y" else 90
    faces = {}
    for f in ("north", "south", "east", "west"):
        faces[f] = {"texture": "#wood", "rotation": rot} if rot else {"texture": "#wood"}
    faces["up"] = {"texture": "#wood_top"}
    faces["down"] = {"texture": "#wood_top"}
    return {"from": frm, "to": to, "faces": faces}


def cloth(frm, to):
    """The sail, a flat sheet seen from both sides (the whole texture on each face)."""
    return {"from": frm, "to": to, "shade": False,
            "faces": {"north": {"uv": [16, 0, 0, 16], "texture": "#sail"}, "south": {"uv": [0, 0, 16, 16], "texture": "#sail"}}}


TEX = {"sail": "behemothmoon:block/voile_de_traversee", "wood": "behemothmoon:block/stripped_crescent_log",
       "wood_top": "behemothmoon:block/stripped_crescent_log_top", "particle": "behemothmoon:block/stripped_crescent_log"}

# standing (facing north: the sail faces the north, its mast behind it): 2 blocks high, as a banner
standing = {"render_type": "minecraft:cutout", "textures": TEX, "elements": [
    wood([7, 0, 9], [9, 31, 11]),
    wood([0, 28.5, 8], [16, 30, 9.5], "x"),
    wood([1, 9, 8.25], [15, 10, 9.25], "x"),
    cloth([0.5, 10, 8], [15.5, 28.5, 8]),
], "display": {}}
# on a wall (facing north: the wall to the south): hung from a yard on two brackets, down into the block below
wall = {"render_type": "minecraft:cutout", "textures": TEX, "elements": [
    wood([0, 14.5, 13], [16, 16, 14.5], "x"),
    wood([1.5, 14, 14.5], [3, 16, 16]),
    wood([13, 14, 14.5], [14.5, 16, 16]),
    wood([1, -3, 13.25], [15, -2, 14.25], "x"),
    cloth([0.5, -2, 13.75], [15.5, 14.5, 13.75]),
]}


def main():
    shutil.copyfile(os.path.join(A, "textures", "entity", "voile_de_traversee.png"), os.path.join(A, "textures", "block", "voile_de_traversee.png"))
    write(os.path.join(A, "models", "block", "voile_de_traversee_posee.json"), standing)
    write(os.path.join(A, "models", "block", "voile_de_traversee_murale.json"), wall)
    for name in ("voile_de_traversee_posee", "voile_de_traversee_murale"):
        write(os.path.join(A, "blockstates", name + ".json"), {"variants": {
            f"facing={f}": {"model": f"behemothmoon:block/{name}", **({"y": y} if y else {})}
            for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write(os.path.join(D, "loot_tables", "blocks", "voile_de_traversee_posee.json"), {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "behemothmoon:voile_de_traversee"}],
         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    print("sail decoration assets written")


if __name__ == "__main__":
    main()
