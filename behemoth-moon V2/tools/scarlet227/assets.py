"""v2.27.0 - models, blockstates, item models, loot tables and tags of the remains, the Scarlet Sea's glowing life and
the Drake's nest egg-less decor. Run after draw_blocks.py."""
import json
import os

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources")
A = os.path.join(R, "assets", "behemothmoon")
D = os.path.join(R, "data", "behemothmoon")


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)


BONE, FLESH = "behemothmoon:block/os_blanchi", "behemothmoon:block/chair_sechee"


def el(f, t, tex="#os", rot=None):
    faces = {d: {"texture": tex, "uv": uv(f, t, d)} for d in ("north", "south", "east", "west", "up", "down")}
    e = {"from": f, "to": t, "faces": faces}
    if rot:
        e["rotation"] = rot
    return e


def uv(f, t, d):
    x0, y0, z0 = f
    x1, y1, z1 = t
    if d in ("north", "south"):
        a, b, c, e = x0, 16 - y1, x1, 16 - y0
    elif d in ("east", "west"):
        a, b, c, e = z0, 16 - y1, z1, 16 - y0
    else:
        a, b, c, e = x0, z0, x1, z1
    clamp = lambda v: max(0.0, min(16.0, v % 16 if v > 16 or v < 0 else v))
    a, b, c, e = clamp(a), clamp(b), clamp(c), clamp(e)
    if c <= a:
        c = min(16.0, a + 1)
    if e <= b:
        e = min(16.0, b + 1)
    return [a, b, c, e]


# ---- a human skeleton lying on its back (head to the north)
sk = [el([6, 0, -5], [10, 4, -1]),  # skull
      el([7, 1, -6], [9, 2, -5]),  # jaw
      el([7.5, 0.5, -1], [8.5, 1.5, 14]),  # spine
      el([5, 1, 0], [11, 2, 7]),  # sternum and ribs, flat
      el([4, 0.5, 0.5], [5, 2.5, 6.5]), el([11, 0.5, 0.5], [12, 2.5, 6.5]),
      el([5, 0, 12], [11, 2, 15]),  # pelvis
      el([2.5, 0.5, 0], [3.5, 1.5, 9], rot={"angle": -22.5, "axis": "y", "origin": [3, 1, 0]}),  # arms
      el([12.5, 0.5, 0], [13.5, 1.5, 9], rot={"angle": 22.5, "axis": "y", "origin": [13, 1, 0]}),
      el([6, 0.5, 15], [7, 1.5, 28]), el([9, 0.5, 15], [10, 1.5, 28]),  # legs
      el([5.5, 0, 27], [7.5, 1, 30]), el([8.5, 0, 27], [10.5, 1, 30])]
# ---- the carcass of a great beast: a spine, arched ribs, a horned skull, dried flesh
cb = [el([7, 6, -6], [9, 8, 24]),  # spine
      el([5, 0, -14], [11, 5, -6]),  # skull
      el([6, 0, -16], [10, 3, -14]),  # muzzle
      el([3, 4, -10], [5, 5, -8], rot={"angle": 45, "axis": "z", "origin": [4, 4.5, -9]}),
      el([11, 4, -10], [13, 5, -8], rot={"angle": -45, "axis": "z", "origin": [12, 4.5, -9]}),
      el([5, 7, 18], [11, 9, 22], tex="#chair"), el([6, 0, 20], [10, 3, 26], tex="#chair")]
for i, z in enumerate(range(-3, 19, 4)):
    h = 6 if i not in (0, 5) else 5
    cb += [el([1, 0, z], [2, h, z + 1]), el([14, 0, z], [15, h, z + 1]),
           el([1.5, h - 1, z], [7, h + 0.8, z + 1], rot={"angle": 22.5, "axis": "z", "origin": [7, h, z]}),
           el([9, h - 1, z], [14.5, h + 0.8, z + 1], rot={"angle": -22.5, "axis": "z", "origin": [9, h, z]})]
cb += [el([2, 0, 2], [6, 1, 10], tex="#chair"), el([10, 0, 8], [14, 1.5, 14], tex="#chair")]
# ---- scattered bones and a skull
ob = [el([2, 0, 3], [10, 1, 4], rot={"angle": 22.5, "axis": "y", "origin": [6, 0.5, 3.5]}),
      el([6, 0, 9], [15, 1, 10], rot={"angle": -45, "axis": "y", "origin": [10, 0.5, 9.5]}),
      el([3, 0, 11], [4, 1, 16]), el([1.5, 0, 10.5], [4.5, 1, 11.5]), el([2.5, 0, 15], [4.5, 1, 16]),
      el([10, 0, 1], [14, 3, 5]), el([11, 0, 0], [13, 1, 1]),
      el([5, 0, 6], [8, 0.5, 8], tex="#chair")]
for name, elems in (("squelette_humain", sk), ("carcasse_de_bete", cb), ("ossements", ob)):
    w(os.path.join(A, "models", "block", name + ".json"),
      {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"os": BONE, "chair": FLESH, "particle": BONE}, "elements": elems})
    w(os.path.join(A, "blockstates", name + ".json"),
      {"variants": {f"facing={f}": {"model": f"behemothmoon:block/{name}", "y": y} for f, y in
                    (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    w(os.path.join(A, "models", "item", name + ".json"), {"parent": f"behemothmoon:block/{name}",
                                                          "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.45, 0.45, 0.45]},
                                                                      "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]},
                                                                      "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.45, 0.45, 0.45]},
                                                                      "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3, 0.3, 0.3]},
                                                                      "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]}}})
    n = {"squelette_humain": (3, 6), "carcasse_de_bete": (5, 9), "ossements": (2, 4)}[name]
    w(os.path.join(D, "loot_tables", "blocks", name + ".json"),
      {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:bone", "functions": [
          {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": n[0], "max": n[1]}}]}],
                                             "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# ---- the Scarlet Sea's glowing life
for name in ("corail_de_braise", "anemone_de_braise"):
    w(os.path.join(A, "models", "block", name + ".json"),
      {"parent": "minecraft:block/cross", "textures": {"cross": f"behemothmoon:block/{name}"}, "render_type": "minecraft:cutout"})
    w(os.path.join(A, "blockstates", name + ".json"), {"variants": {"": {"model": f"behemothmoon:block/{name}"}}})
    w(os.path.join(A, "models", "item", name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"behemothmoon:block/{name}"}})
    w(os.path.join(D, "loot_tables", "blocks", name + ".json"),
      {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"behemothmoon:{name}"}],
                                             "conditions": [{"condition": "minecraft:match_tool", "predicate": {"items": ["minecraft:shears"]}}]}]})
w(os.path.join(A, "models", "block", "roche_de_braise.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": "behemothmoon:block/roche_de_braise"}})
w(os.path.join(A, "blockstates", "roche_de_braise.json"), {"variants": {"": {"model": "behemothmoon:block/roche_de_braise"}}})
w(os.path.join(A, "models", "item", "roche_de_braise.json"), {"parent": "behemothmoon:block/roche_de_braise"})
w(os.path.join(D, "loot_tables", "blocks", "roche_de_braise.json"),
  {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "behemothmoon:roche_de_braise"}],
                                         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for t, vals in (("minecraft:tags/blocks/mineable/pickaxe", ["behemothmoon:roche_de_braise"]),):
    pass
print("assets written")
