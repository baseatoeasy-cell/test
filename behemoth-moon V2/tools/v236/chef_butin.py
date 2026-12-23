"""v2.36.0 - what comes with the Lord of the Legions: his trophy (the dragon of his pauldron), loot, advancement, egg, the shades' species."""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(HERE, "..", "glb"), HERE]
import icon, part
RES = os.path.join(HERE, "..", "..", "src", "main", "resources"); A = os.path.join(RES, "assets", "behemothmoon"); D = os.path.join(RES, "data", "behemothmoon"); C = os.path.join(A, "creatures") + "/"; B = os.path.join(RES, "behemothmoon_creatures") + "/"; M = "behemothmoon"


def w(p, o, **k):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w", encoding="utf-8"), ensure_ascii=False, **(k or {"indent": 2}))


def pool(item, lo, hi):
    return {"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}], "entries": [{"type": "minecraft:item", "name": f"{M}:{item}", "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}]}


def trophy(name, src, joints, clip, scale, yaw=-30):
    part.cut(C + src, C + name + ".glb", joints, pose=(clip, 0), scale=scale, base=5 / 16)
    icon.render([icon.still(C + name + ".glb", None, 0)], 64, yaw, 14, ss=4).save(os.path.join(A, "textures", "item", name + ".png"))
    w(f"{A}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/{name}"}})
    o = json.load(open(f"{A}/models/block/trophee_korvath.json")); w(f"{A}/models/block/{name}.json", o); w(f"{A}/blockstates/{name}.json", {"variants": {"": {"model": f"{M}:block/{name}"}}})
    w(f"{D}/loot_tables/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{M}:{name}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    p = f"{RES}/data/minecraft/tags/blocks/mineable/pickaxe.json"; d = json.load(open(p, encoding="utf-8"))
    if f"{M}:{name}" not in d["values"]: d["values"].append(f"{M}:{name}"); w(p, d)


def kill(entity, icon_item, parent="behemoon"):
    w(f"{D}/advancements/{entity}.json", {"parent": f"{M}:{parent}", "display": {"icon": {"item": f"{M}:{icon_item}"}, "title": {"translate": f"advancements.{M}.{entity}.title"}, "description": {"translate": f"advancements.{M}.{entity}.description"},
      "frame": "challenge", "show_toast": True, "announce_to_chat": True, "hidden": False}, "criteria": {"kill": {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": {"type": f"{M}:{entity}"}}}}})


if __name__ == "__main__":
    trophy("trophee_chef", "chef_des_legions.glb", ["dragon", "machoire"], "chef.garde", 0.72)
    w(f"{D}/loot_tables/entities/chef_des_legions.json", {"type": "minecraft:entity", "pools": [pool("trophee_chef", 1, 1), pool("sanguinite_block", 10, 14), pool("heliorite", 12, 18), pool("raw_sanguinite", 16, 24), pool("lunar_coal", 20, 32)]})
    w(f"{A}/models/item/chef_des_legions_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"}); kill("chef_des_legions", "trophee_chef")
    # the shades of his two arms: the third form's body, two clips, their tracks, one sound
    for n, src, cl in (("ombre_de_korvath", "korvath_iii", ["korvath.garde", "korvath.fracas"]), ("ombre_d_ysmera", "ysmera_iii", ["ysmera.veille", "ysmera.rayon"])):
        d = json.load(open(B + src + ".json")); d["behavior"] = {"legion": True, "attacks": []}; d["xp"] = [0, 0]; d["health"] = 100; d["idle"] = d["walk"] = cl[0]
        for k in ("run", "death", "hurt"): d.pop(k, None)
        keep = set(cl) | {d.get("warps", {}).get(c, [c])[0] for c in cl}; d["fx"] = {k: v for k, v in d["fx"].items() if k.split("@")[0] in keep}; d["clips"] = {k: v for k, v in d["clips"].items() if k in keep}
        if "warps" in d: d["warps"] = {k: v for k, v in d["warps"].items() if k in cl}
        s = d["sounds"]; s["clips"] = {k: v for k, v in s.get("clips", {}).items() if k in cl[1:]}; used = {x[1] for v in s["clips"].values() for x in v}; s["events"] = {k: v for k, v in s["events"].items() if k in used}; s["interval"] = 0
        w(B + n + ".json", d, separators=(",", ":"))
    print("the Lord's spoils written")
