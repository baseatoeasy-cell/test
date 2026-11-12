"""
Static checks of Lunar Dynasty's resources (run by the GitHub workflow before compiling):
every JSON parses, every item registered in Java has a model, a texture, a name in every language,
every model/geo/texture path referenced exists, glow masks match their textures, advancements point to real items.
Usage: python3 validate.py [path/to/lunar-dynasty]
"""
import glob
import json
import os
import re
import sys

from PIL import Image

ROOT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..")
RES = os.path.join(ROOT, "src/main/resources")
ASSETS = os.path.join(RES, "assets/lunardynasty")
DATA = os.path.join(RES, "data/lunardynasty")
errors = []


def err(msg):
    errors.append(msg)


def load(path):
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except Exception as e:  # noqa
        err(f"{path}: {e}")
        return None


# every JSON parses
for path in glob.glob(os.path.join(RES, "**/*.json"), recursive=True):
    load(path)

# items registered in Java
THEMES = ("enderite", "behemoth")
PIECES = ("helmet", "chestplate", "leggings", "boots")
WEAPONS = ("katana", "wakizashi", "naginata", "odachi")
items = [f"{t}_samurai_{p}" for t in THEMES for p in PIECES] + [f"{t}_{w}" for t in THEMES for w in WEAPONS]
items.append("lunar_upgrade_smithing_template")

java = ""
for path in glob.glob(os.path.join(ROOT, "src/main/java/**/*.java"), recursive=True):
    java += open(path, encoding="utf-8").read()
if '"lunar_upgrade_smithing_template"' not in java:
    err("template not registered in Java")

langs = {}
for lang in ("en_us", "fr_fr", "fr_ca"):
    langs[lang] = load(os.path.join(ASSETS, f"lang/{lang}.json")) or {}
keys = set(langs["en_us"])
for lang, d in langs.items():
    if set(d) != keys:
        err(f"{lang}: keys differ from en_us: {sorted(set(d) ^ keys)}")

for it in items:
    model = load(os.path.join(ASSETS, f"models/item/{it}.json"))
    for lang, d in langs.items():
        if f"item.lunardynasty.{it}" not in d:
            err(f"{lang}: missing name of {it}")
    if model is None:
        continue
    for tex in model.get("textures", {}).values():
        ns, p = tex.split(":") if ":" in tex else ("minecraft", tex)
        if ns == "lunardynasty" and not os.path.exists(os.path.join(ASSETS, f"textures/{p}.png")):
            err(f"{it}: missing texture {tex}")
    if model.get("parent") == "builtin/entity":
        name = it
        for need in (f"geo/item/{name}.geo.json", f"textures/item/weapon/{name}.png",
                     f"textures/item/weapon/{name}_glowmask.png"):
            if not os.path.exists(os.path.join(ASSETS, need)):
                err(f"{it}: missing {need}")
        if set(model.get("display", {})) < {"gui", "thirdperson_righthand", "firstperson_righthand", "ground", "fixed"}:
            err(f"{it}: incomplete display transforms")

# referenced translation keys in Java exist
for key in set(re.findall(r'"(tooltip\.lunardynasty\.[a-z_.]+)"', java)):
    if not key.endswith(".") and key not in keys:
        err(f"Java uses missing key {key}")
for t in THEMES:
    for k in (("dodge", "pearl", "speed") if t == "enderite" else ("moon", "damage", "glow")):
        if f"tooltip.lunardynasty.bonus.{t}.{k}" not in keys:
            err(f"missing tooltip.lunardynasty.bonus.{t}.{k}")
    if f"tooltip.lunardynasty.set.{t}" not in keys:
        err(f"missing tooltip.lunardynasty.set.{t}")

# armor geo + textures, glow masks the same size as their textures, UVs inside the texture
for t in THEMES:
    for need in (f"geo/armor/{t}_samurai_armor.geo.json", f"textures/armor/{t}_samurai_armor.png",
                 f"textures/armor/{t}_samurai_armor_glowmask.png"):
        if not os.path.exists(os.path.join(ASSETS, need)):
            err(f"missing {need}")
    geo = load(os.path.join(ASSETS, f"geo/armor/{t}_samurai_armor.geo.json"))
    if geo:
        bones = {b["name"] for b in geo["minecraft:geometry"][0]["bones"]}
        for b in ("armorHead", "armorBody", "armorRightArm", "armorLeftArm", "armorRightLeg", "armorLeftLeg",
                  "armorRightBoot", "armorLeftBoot", "armorWaist"):
            if b not in bones:
                err(f"{t} armor: missing bone {b}")
for geo_path in glob.glob(os.path.join(ASSETS, "geo/**/*.geo.json"), recursive=True):
    geo = load(geo_path)
    if not geo:
        continue
    g = geo["minecraft:geometry"][0]
    tw, th = g["description"]["texture_width"], g["description"]["texture_height"]
    for b in g["bones"]:
        for c in b.get("cubes", []):
            w, h, d = (int(v) for v in c["size"])
            u, v = c["uv"]
            if u + 2 * (w + d) > tw or v + d + h > th:
                err(f"{os.path.basename(geo_path)}: cube UV outside texture {c}")
for png in glob.glob(os.path.join(ASSETS, "textures/**/*_glowmask.png"), recursive=True):
    base = png.replace("_glowmask.png", ".png")
    if not os.path.exists(base):
        err(f"{png}: no base texture")
    elif Image.open(png).size != Image.open(base).size:
        err(f"{png}: size differs from its texture")
for t in THEMES:
    for kind in WEAPONS:
        geo = load(os.path.join(ASSETS, f"geo/item/{t}_{kind}.geo.json"))
        tex = os.path.join(ASSETS, f"textures/item/weapon/{t}_{kind}.png")
        if geo and os.path.exists(tex):
            g = geo["minecraft:geometry"][0]["description"]
            if Image.open(tex).size != (g["texture_width"], g["texture_height"]):
                err(f"{t}_{kind}: texture size does not match the geo")

# data: recipes produce our items, advancements use our items, Better Combat / Epic Fight files for every weapon
for path in glob.glob(os.path.join(DATA, "recipes/*.json")):
    r = load(path) or {}
    res = r.get("result", {}).get("item", "")
    if res.startswith("lunardynasty:") and res.split(":")[1] not in items:
        err(f"{path}: unknown result {res}")
for path in glob.glob(os.path.join(DATA, "advancements/*.json")):
    a = load(path) or {}
    icon = a.get("display", {}).get("icon", {}).get("item", "")
    if icon.split(":")[1] not in items:
        err(f"{path}: unknown icon {icon}")
    title = a.get("display", {}).get("title", {}).get("translate")
    if title not in keys:
        err(f"{path}: missing translation {title}")
for t in THEMES:
    for w in WEAPONS:
        for folder in ("weapon_attributes", "capabilities/weapons"):
            if not os.path.exists(os.path.join(DATA, f"{folder}/{t}_{w}.json")):
                err(f"missing {folder}/{t}_{w}.json")

if errors:
    print("\n".join(errors))
    print(f"{len(errors)} problem(s)")
    sys.exit(1)
print(f"resources OK ({len(items)} items)")
