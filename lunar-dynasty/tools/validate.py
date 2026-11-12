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

atlas = load(os.path.join(RES, "assets/minecraft/atlases/blocks.json")) or {"sources": []}
generated = set()
for src in atlas["sources"]:
    if src.get("type") != "paletted_permutations":
        err(f"atlas: unexpected source {src.get('type')}")
        continue
    for pal in [src["palette_key"]] + list(src["permutations"].values()):
        ns, p = pal.split(":")
        if not os.path.exists(os.path.join(RES, f"assets/{ns}/textures/{p}.png")):
            err(f"atlas: missing palette {pal}")
    key = Image.open(os.path.join(RES, "assets/lunardynasty/textures/" + src["palette_key"].split(":")[1] + ".png"))
    for pal in src["permutations"].values():
        if Image.open(os.path.join(RES, "assets/lunardynasty/textures/" + pal.split(":")[1] + ".png")).size != key.size:
            err(f"atlas: {pal} has not the size of its key")
    for tex in src["textures"]:
        for suffix in src["permutations"]:
            generated.add(f"{tex}_{suffix}")


def check_texture(owner, tex):
    ns, p = tex.split(":") if ":" in tex else ("minecraft", tex)
    if tex in generated:
        return
    if ns == "lunardynasty" and not os.path.exists(os.path.join(ASSETS, f"textures/{p}.png")):
        err(f"{owner}: missing texture {tex}")
    elif ns != "lunardynasty" and ns != "minecraft":
        err(f"{owner}: texture {tex} of another mod that is not recoloured by our atlas")


HAND = {"thirdperson_righthand", "thirdperson_lefthand", "firstperson_righthand", "firstperson_lefthand"}
for it in items:
    model = load(os.path.join(ASSETS, f"models/item/{it}.json"))
    for lang, d in langs.items():
        if f"item.lunardynasty.{it}" not in d:
            err(f"{lang}: missing name of {it}")
    if model is None:
        continue
    weapon = any(it.endswith(w) for w in WEAPONS)
    if weapon:
        for need in (f"geo/item/{it}.geo.json", f"textures/item/weapon/{it}.png", f"textures/item/weapon/{it}_glowmask.png"):
            if not os.path.exists(os.path.join(ASSETS, need)):
                err(f"{it}: missing {need}")
        if model.get("loader") == "forge:separate_transforms":
            base = model["base"]
            if base.get("parent") != "builtin/entity" or set(base.get("display", {})) != HAND:
                err(f"{it}: base model must be builtin/entity with the four hand transforms")
            for ctx in ("gui", "fixed", "ground"):
                ref = model["perspectives"].get(ctx, {}).get("parent", "")
                icon = load(os.path.join(ASSETS, "models/" + ref.split(":")[1] + ".json")) if ref.startswith("lunardynasty:") else None
                if not icon:
                    err(f"{it}: missing {ctx} icon model {ref}")
                    continue
                for tex in icon.get("textures", {}).values():
                    check_texture(it, tex)
            check_texture(it, base["textures"]["particle"])
        else:
            if model.get("parent") != "builtin/entity" or set(model.get("display", {})) < HAND | {"gui", "fixed", "ground"}:
                err(f"{it}: incomplete builtin/entity model")
    else:
        for tex in model.get("textures", {}).values():
            check_texture(it, tex)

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

# armor: textures, glow masks and the generated Java model data
for t in THEMES:
    for need in (f"textures/armor/{t}_samurai_armor.png", f"textures/armor/{t}_samurai_armor_glowmask.png"):
        if not os.path.exists(os.path.join(ASSETS, need)):
            err(f"missing {need}")
meshes_java = os.path.join(ROOT, "src/main/java/dev/lunardynasty/client/ArmorMeshes.java")
if not os.path.exists(meshes_java):
    err("missing client/ArmorMeshes.java (run tools/export_assets.py)")
else:
    src = open(meshes_java, encoding="utf-8").read()
    for t in THEMES:
        for key in ("head/head", "chest/body", "chest/right_arm", "chest/left_arm", "legs/body", "legs/right_leg",
                    "legs/left_leg", "feet/right_leg", "feet/left_leg"):
            if f'case "{t}/{key}"' not in src:
                err(f"ArmorMeshes: no cubes for {t}/{key}")
        tex = Image.open(os.path.join(ASSETS, f"textures/armor/{t}_samurai_armor.png"))
        m = re.search(r'case "%s" -> (\d+);' % t, src[src.index("textureHeight"):])
        if not m or int(m.group(1)) != tex.size[1]:
            err(f"ArmorMeshes: texture height of {t} does not match its texture")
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
