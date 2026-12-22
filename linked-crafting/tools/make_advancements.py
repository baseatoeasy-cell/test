"""Advancements of the mod and their texts (en, fr, fr_ca). Run: python3 tools/make_advancements.py (from the project root)"""
import json, os

R = "src/main/resources/"
TABLE = "linkedcrafting:linked_crafting_table"
IMPOSSIBLE = {"done": {"trigger": "minecraft:impossible"}}
ADV = [
    # name, icon, frame, parent, xp, (title en, fr), (description en, fr), criteria
    ("root", TABLE, "task", None, 0, ("Linked Crafting", "Établi relié"),
     ("Craft the table that reaches into your chests", "Fabrique l'établi qui se sert dans tes coffres"),
     {"table": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": [TABLE]}]}}}),
    ("linked", "minecraft:chest", "task", "root", 20, ("Well Connected", "Bien entouré"),
     ("Open a Linked Crafting Table touching a chest or a barrel", "Ouvre un établi relié collé à un coffre ou à un tonneau"), IMPOSSIBLE),
    ("one_click", "minecraft:knowledge_book", "task", "linked", 20, ("One Click Is Enough", "Un clic suffit"),
     ("Fill the grid from your chests with the + button of JEI", "Remplis la grille depuis tes coffres avec le bouton + de JEI"), IMPOSSIBLE),
    ("endless_craft", "minecraft:crafting_table", "goal", "one_click", 40, ("Assembly Line", "À la chaîne"),
     ("Craft while the chests refill the grid by themselves", "Fabrique pendant que les coffres remplissent la grille tout seuls"), IMPOSSIBLE),
    ("tidy_up", "minecraft:barrel", "task", "linked", 20, ("Empty Your Pockets", "Vide tes poches"),
     ("Put your whole inventory away in the chests with one button", "Range tout ton inventaire dans les coffres avec un seul bouton"), IMPOSSIBLE),
    ("web", "minecraft:cobweb", "goal", "linked", 80, ("Spider's Web", "Toile d'araignée"),
     ("Link 10 chests, barrels or storage blocks to one table", "Relie 10 coffres, tonneaux ou stockages à un seul établi"), IMPOSSIBLE),
    ("library", "minecraft:ender_chest", "challenge", "web", 200, ("Everything at Hand", "Tout sous la main"),
     ("Have 250 different items within reach of one table", "Aie 250 objets différents à portée d'un seul établi"), IMPOSSIBLE),
]


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


L = R + "assets/linkedcrafting/lang/"
en, fr = load(L + "en_us.json"), load(L + "fr_fr.json")
for name, icon, frame, parent, xp, title, desc, criteria in ADV:
    key = "advancements.linkedcrafting." + name
    en[key + ".title"], fr[key + ".title"] = title
    en[key + ".description"], fr[key + ".description"] = desc
    display = {"icon": {"item": icon}, "title": {"translate": key + ".title"}, "description": {"translate": key + ".description"}, "frame": frame}
    o = {"display": display, "criteria": criteria}
    if parent:
        o["parent"] = "linkedcrafting:" + parent
        o["rewards"] = {"experience": xp}
    else:
        display.update({"background": "minecraft:textures/block/spruce_planks.png", "show_toast": True, "announce_to_chat": False})
    w(R + "data/linkedcrafting/advancements/%s.json" % name, o)
w(L + "en_us.json", en)
w(L + "fr_fr.json", fr)
w(L + "fr_ca.json", fr)
print("ok", len(ADV))
