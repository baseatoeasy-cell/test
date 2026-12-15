"""v2.31.0 - Varkhûn (ChatGPT's GeckoLib dragon, Varkhun-Pour-Claude.zip), egg only (Alexandre, 15/12: "uniquement
disponible en oeuf pour que je le teste"): its module, assets and data WITHOUT the nest structure (structure,
structure_set, template pool, biome tag, hoard chest). Lang keys live in tools/vale221_data.py.
Usage: python3 tools/varkhun/integrate.py <extracted Varkhun folder>"""
import json, os, shutil, sys
SRC = os.path.abspath(sys.argv[1])
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
M = os.path.join(ROOT, "src", "main")
SA, SD = os.path.join(SRC, "src/main/resources/assets/behemothmoon"), os.path.join(SRC, "src/main/resources/data/behemothmoon")
A, D = os.path.join(M, "resources/assets/behemothmoon"), os.path.join(M, "resources/data/behemothmoon")
J = os.path.join(M, "java/fr/behemoon/varkhun")
os.makedirs(J, exist_ok=True)
for f in os.listdir(os.path.join(SRC, "src/main/java/fr/behemoon/varkhun")):
    shutil.copy(os.path.join(SRC, "src/main/java/fr/behemoon/varkhun", f), J)
for sub in ("animations", "geo", "textures/effect", "textures/entity", "textures/item", "models/item", "sounds/varkhun"):
    s = os.path.join(SA, sub)
    for root, _, files in os.walk(s):
        for f in files:
            if "varkhun" not in f and "varkhun" not in root:
                continue
            dst = os.path.join(A, sub, os.path.relpath(root, s))
            os.makedirs(dst, exist_ok=True)
            shutil.copy(os.path.join(root, f), dst)
with open(os.path.join(A, "models/item/varkhun_spawn_egg.json"), "w") as f:
    f.write('{\n  "parent": "minecraft:item/template_spawn_egg"\n}\n')
snd_p = os.path.join(A, "sounds.json")
snd = json.load(open(snd_p, encoding="utf-8"))
snd.update(json.load(open(os.path.join(SA, "sounds.json"), encoding="utf-8")))
json.dump(snd, open(snd_p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
for rel in ("recipes/varkhun_sigil.json", "loot_tables/entities/varkhun.json", "advancements/varkhun.json"):
    os.makedirs(os.path.dirname(os.path.join(D, rel)), exist_ok=True)
    shutil.copy(os.path.join(SD, rel), os.path.join(D, rel))
# v2.32.0 - the creatures of the scarlet region are never their prey (tag scarlet_natives)
with open(os.path.join(D, "tags/entity_types/varkhun_exempt.json"), "w") as f:
    f.write('{\n  "replace": false,\n  "values": [\n    "#behemothmoon:scarlet_natives", "behemothmoon:drake_de_vesh"\n  ]\n}\n')
# its spawn egg (the only way to meet it for now)
p = os.path.join(J, "VarkhunModule.java")
s = open(p, encoding="utf-8").read()
if "varkhun_spawn_egg" not in s:
    anchor = '    public static final RegistryObject<Item> RELIC='
    s = s.replace(anchor, '    /** v2.31.0 - egg only, for Alexandre\'s tests (no nest in the world yet). */\n'
                  '    public static final RegistryObject<Item> EGG=ITEMS.register("varkhun_spawn_egg",()->\n'
                  '        new net.minecraftforge.common.ForgeSpawnEggItem(DRAGON,0x201A23,0xEC0E05,new Item.Properties()));\n' + anchor, 1)
    open(p, "w", encoding="utf-8").write(s)
print("Varkhun integrated (egg only)")
