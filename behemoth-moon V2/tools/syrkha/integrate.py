"""v2.30.0 - Alexandre (15/12): the old Drake de Vesh is taken out of the project (model, animations, brain, sounds);
Syrkha (ChatGPT's wyvern, a GeckoLib module) takes its place under its name and its id behemothmoon:drake_de_vesh, so
the drakes already on the nests of a world become her. Her nest, chest and blocks stay the mod's own (the zip's basalt
crown structure is not used). Usage: python3 integrate.py <extracted Syrkha folder> <mod folder>"""
import json, os, re, shutil, sys

SRC, MOD = sys.argv[1], sys.argv[2]
R = os.path.join(MOD, "src", "main", "resources")
A = os.path.join(R, "assets", "behemothmoon")
D = os.path.join(R, "data", "behemothmoon")
J = os.path.join(MOD, "src", "main", "java")


def rm(p):
    if os.path.isdir(p):
        shutil.rmtree(p)
    elif os.path.exists(p):
        os.remove(p)


# ---------------------------------------------------------------- the old drake out
rm(os.path.join(R, "behemothmoon_creatures", "drake_de_vesh.json"))
rm(os.path.join(A, "creatures", "drake_de_vesh.glb"))
rm(os.path.join(A, "sounds", "mob", "drake_de_vesh"))
rm(os.path.join(J, "dev", "behemothmoon", "creature", "DrakeBrain.java"))
sj = os.path.join(A, "sounds.json")
sounds = json.load(open(sj))
for k in [k for k in sounds if k.startswith("creature.drake_de_vesh.")]:
    del sounds[k]
se = os.path.join(R, "behemothmoon_creatures", "sound_events.json")
ev = [e for e in json.load(open(se)) if not e.startswith("creature.drake_de_vesh.")]
json.dump(ev, open(se, "w"), indent=1)

# ---------------------------------------------------------------- Syrkha in
S = os.path.join(SRC, "src", "main")
dst = os.path.join(J, "fr", "behemoon", "syrkha")
os.makedirs(dst, exist_ok=True)
for f in os.listdir(os.path.join(S, "java", "fr", "behemoon", "syrkha")):
    shutil.copy(os.path.join(S, "java", "fr", "behemoon", "syrkha", f), dst)
SA = os.path.join(S, "resources", "assets", "behemothmoon")
for sub in ("animations", "geo", "sounds/syrkha", "textures/effect", "textures/entity", "textures/item", "models/item"):
    for root, _, files in os.walk(os.path.join(SA, sub)):
        for f in files:
            rel = os.path.relpath(os.path.join(root, f), SA)
            os.makedirs(os.path.dirname(os.path.join(A, rel)), exist_ok=True)
            shutil.copy(os.path.join(root, f), os.path.join(A, rel))
for k, v in json.load(open(os.path.join(SA, "sounds.json"))).items():
    sounds[k] = v
json.dump(sounds, open(sj, "w"), indent=2, ensure_ascii=False)
SD = os.path.join(S, "resources", "data", "behemothmoon")
# her spoils, under her id, with the Vesh scales the tempering plates and (v2.31.0) the Vesh gear need: 3-6
loot = json.load(open(os.path.join(SD, "loot_tables", "entities", "syrkha.json")))
loot["pools"].append({"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"}],
                      "entries": [{"type": "minecraft:item", "name": "behemothmoon:ecaille_de_vesh",
                                   "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 3, "max": 6}}]}]})
json.dump(loot, open(os.path.join(D, "loot_tables", "entities", "drake_de_vesh.json"), "w"), indent=2)
adv = json.load(open(os.path.join(SD, "advancements", "syrkha.json")))
adv["criteria"]["defeat"]["conditions"]["entity"]["type"] = "behemothmoon:drake_de_vesh"
os.makedirs(os.path.join(D, "advancements"), exist_ok=True)
json.dump(adv, open(os.path.join(D, "advancements", "drake_de_vesh.json"), "w"), indent=2)
os.makedirs(os.path.join(D, "recipes"), exist_ok=True)
shutil.copy(os.path.join(SD, "recipes", "syrkha_mantle.json"), os.path.join(D, "recipes"))
os.makedirs(os.path.join(D, "tags", "entity_types"), exist_ok=True)
# v2.32.0 - the creatures of the scarlet region are never its prey (tag scarlet_natives)
with open(os.path.join(D, "tags", "entity_types", "syrkha_exempt.json"), "w") as f:
    f.write('{\n  "replace": false,\n  "values": [\n    "#behemothmoon:scarlet_natives", "behemothmoon:varkhun"\n  ]\n}\n')
for stale in ("advancements/syrkha.json", "loot_tables/entities/syrkha.json"):
    rm(os.path.join(D, stale))

# her registration under the drake's id, with the drake's spawn egg
p = os.path.join(dst, "SyrkhaModule.java")
s = open(p).read()
s = s.replace('TYPES.register("syrkha",', 'TYPES.register("drake_de_vesh",').replace('build(id("syrkha").toString())', 'build(id("drake_de_vesh").toString())')
s = s.replace('''    public static final RegistryObject<Item> MANTLE=ITEMS.register("syrkha_mantle",Mantle::new);''',
              '''    public static final RegistryObject<Item> MANTLE=ITEMS.register("syrkha_mantle",Mantle::new);
    /** Behemoth Moon: she is the Drake de Vesh (Alexandre, 15/12), and keeps its spawn egg. */
    public static final RegistryObject<Item> EGG=ITEMS.register("drake_de_vesh_spawn_egg",
        ()->new net.minecraftforge.common.ForgeSpawnEggItem(DRAGON,0x5A1A16,0xFF6A20,new Item.Properties()));''')
assert 'drake_de_vesh_spawn_egg' in s and 'TYPES.register("drake_de_vesh"' in s
open(p, "w").write(s)
print("Syrkha integrated as behemothmoon:drake_de_vesh; old drake removed")
