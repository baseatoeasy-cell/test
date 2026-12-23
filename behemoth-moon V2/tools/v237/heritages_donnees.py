"""v2.37.0 - the heritages' data: recipes (ChatGPT's grids, grafted so that the piece keeps what it carries), what each boss leaves, advancements,
the weapons' kinds for Epic Fight and Better Combat, the astrolabe's new icon and model.  python3 heritages_donnees.py <lot folder>"""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, "..", "..", "src", "main", "resources"); D = f"{RES}/data/behemothmoon"; A = f"{RES}/assets/behemothmoon"; M = "behemothmoon:"
LOT = sys.argv[1] if len(sys.argv) > 1 else "/home/claude/in_v237/butins/Behemoon-Heritages"
P = f"{LOT}/03-Gameplay/Patrons/data/behemothmoon"


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)


for f in sorted(os.listdir(f"{P}/recipes/butin")):
    r = json.load(open(f"{P}/recipes/butin/{f}")); r["type"] = M + "graft"
    assert r["key"][r["pattern"][1][1]]["item"].rsplit("_", 1)[1] == f[:-5].rsplit("_", 1)[1], f  # (the piece is in the middle: the graft reads it there)
    w(f"{D}/recipes/heritage/{f}", r)

RARE = {"thalven": ["thalven_claw"], "korvath": ["korvath_hammer", "korvath_horn"], "ysmera": ["ysmera_grimoire", "ysmera_bracelet"], "legion": ["legion_sword", "legion_dragon"], "khar_zuul": ["khar_zuul_bow", "khar_zuul_heart"]}
MAT = {"thalven": "thalven_geode", "korvath": "korvath_ingot", "ysmera": "ysmera_sun", "legion": "legion_scale", "khar_zuul": "khar_zuul_meteor"}
WHO = {"thalven": "thalven", "korvath": "korvath", "ysmera": "ysmera", "legion": "chef_des_legions"}
e = lambda i: {"type": "minecraft:item", "name": M + i}; quarter = [{"condition": "minecraft:random_chance", "chance": 0.25}]
for s in RARE:
    lot = json.load(open(f"{P}/loot_tables/butin/{s}.json")); names = [x["name"][13:] for p in lot["pools"] for x in p["entries"]]
    assert names == [MAT[s], MAT[s]] + RARE[s], (s, names)
    w(f"{D}/loot_tables/butin/{s}.json", {"type": "minecraft:generic", "pools": [{"rolls": 1, "entries": [e(MAT[s])]}, {"rolls": 1, "conditions": quarter, "entries": [e(MAT[s])]}, {"rolls": 1, "conditions": quarter, "entries": [e(i) for i in RARE[s]]}]})
    if s in WHO:  # (added to what he already leaves; Khar'Zuul's table waits for him)
        p = f"{D}/loot_tables/entities/{WHO[s]}.json"; t = json.load(open(p)); t["pools"] = [x for x in t["pools"] if x["entries"][0]["type"] != "minecraft:loot_table"]
        t["pools"].append({"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}], "entries": [{"type": "minecraft:loot_table", "name": f"{M}butin/{s}"}]}); w(p, t)


def adv(n, parent, icon, crit, req, frame):
    w(f"{D}/advancements/{n}.json", {"parent": M + parent, "display": {"icon": {"item": M + icon}, "title": {"translate": f"advancements.behemothmoon.{n}.title"}, "description": {"translate": f"advancements.behemothmoon.{n}.description"}, "frame": frame, "show_toast": True, "announce_to_chat": True, "hidden": False}, "criteria": crit, "requirements": req})


has = lambda ids: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [M + i for i in ids]}]}}
adv("heritage_objet", "behemoon", "legion_sword", {"a": has([i for s in RARE for i in RARE[s]])}, [["a"]], "goal")
for s in WHO:
    k = ["helmet", "chestplate", "leggings", "boots"]; adv(f"heritage_{s}", WHO[s], f"{s}_helmet", {x: has([f"{s}_{x}"]) for x in k}, [[x] for x in k], "goal")

ef = lambda t, neg, imp, n: {"attributes": {"common": {"armor_negation": neg, "impact": imp, "max_strikes": n}}, "type": "epicfight:" + t}
w(f"{D}/capabilities/weapons/legion_sword.json", ef("sword", 12.0, 3.0, 3)); w(f"{D}/capabilities/weapons/korvath_hammer.json", ef("greatsword", 16.0, 5.0, 4)); w(f"{D}/capabilities/weapons/thalven_claw.json", ef("dagger", 8.0, 1.6, 3))
w(f"{D}/weapon_attributes/legion_sword.json", {"parent": "bettercombat:sword", "attributes": {"attack_range": 3.0}}); w(f"{D}/weapon_attributes/korvath_hammer.json", {"parent": "bettercombat:hammer", "attributes": {"attack_range": 3.0}})
w(f"{D}/weapon_attributes/thalven_claw.json", {"parent": "bettercombat:sickle"})

# the traveller's astrolabe takes ChatGPT's drawing
i = "astrolabe_des_routes_perdues"; open(f"{A}/textures/item/{i}.png", "wb").write(open(f"{LOT}/02-Ressources/assets/behemothmoon/textures/item/thalven_astrolabe.png", "rb").read())
m = json.load(open(f"{A}/models/item/thalven_claw.json")); m = json.loads(json.dumps(m).replace("item/thalven_claw", f"item/{i}")); w(f"{A}/models/item/{i}.json", m)
print("recipes, spoils, advancements written")
