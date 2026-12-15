"""v2.30.0 - the 13 end-game workshops' V3 models (ChatGPT, Alexandre 15/12: "Behemoon-Ateliers-Menus-Claude"), the one
reference for these blocks: Claude's lot 1/2 drawings are removed. Imported as they are (shapes, UVs, palettes); only:
  - the two tiny coplanar overlaps found pulled apart by a hair (no face may fight another);
  - the glowing parts named in the models (flames, embers, crystals, lantern glass, magic, cores) lit with Forge's
    per-face light; the lighthouse's lantern off when it is out;
  - worn regional anvils: their texture cracked (chipped, damaged), as vanilla's chipped and damaged anvils;
  - blockstates on the mod's own properties (the moving pieces drawn by the block entities' renderers);
  - the last metal's files kept as the zip names them (eclipsite) but bound to the mod's Heliorite anvil.
Usage: python3 v3.py <extracted zip folder>"""
import glob, json, os, random, shutil, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "preview"))
from modelfix import separate  # noqa: E402

SRC = os.path.join(sys.argv[1], "resources", "assets", "behemothmoon")
A = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon")
M3 = os.path.join(A, "models", "block", "atelier3")


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w"), indent=1, ensure_ascii=False)


# ---------------------------------------------------------------- Claude's old drawings out
for pat in ("textures/block/camp_*", "textures/block/enclume_*", "textures/block/feu_*",
            "models/block/feu_*", "models/block/enclume_*", "models/block/abreuvoir*", "models/block/phare*", "models/block/sismographe*",
            "models/block/metier_jade*", "models/block/sechoir*", "models/block/presse_trempe*"):
    for f in glob.glob(os.path.join(A, pat)):
        os.remove(f)

# ---------------------------------------------------------------- V3 in
for sub in ("models/block/atelier3", "textures/block/atelier3", "textures/gui/enclumes"):
    if os.path.isdir(os.path.join(A, sub)):
        shutil.rmtree(os.path.join(A, sub))
    shutil.copytree(os.path.join(SRC, sub), os.path.join(A, sub))

GLOW = ("flame", "ember", "lumen", "magic", "jewel", "core")
LIVE = ("signal",)  # lit by their renderer, by the state


def glow(elements):
    for e in elements:
        n = e.get("name", "")
        if any(g in n for g in GLOW) and not any(l in n for l in LIVE):
            for d in e["faces"].values():
                d["forge_data"] = {"block_light": 15, "sky_light": 15}


for f in glob.glob(os.path.join(M3, "*.json")) + glob.glob(os.path.join(M3, "pieces", "*.json")):
    m = json.load(open(f))
    separate(m["elements"])
    if not os.path.basename(f).endswith("_off.json"):
        glow(m["elements"])
    w(f, m)
ph = json.load(open(os.path.join(M3, "phare.json")))
for e in ph["elements"]:
    for d in e["faces"].values():
        d.pop("forge_data", None)
w(os.path.join(M3, "phare_eteint.json"), ph)

# ---------------------------------------------------------------- worn anvils: cracks drawn over the atlas
rnd = random.Random(3010)
for name in ("enclume_selenite", "enclume_argent_lunaire", "enclume_sanguinite"):
    base = Image.open(os.path.join(A, "textures", "block", "atelier3", name + ".png")).convert("RGBA")
    W, H = base.size
    for lvl in (1, 2):
        im = base.copy()
        px = im.load()
        for _ in range(int(W * H / 900) * lvl):
            x, y = rnd.randrange(W), rnd.randrange(H)
            for _ in range(rnd.randint(3, 6 + 3 * lvl)):
                if 0 <= x < W and 0 <= y < H and px[x, y][3] > 0:
                    r, g, b, a = px[x, y]
                    px[x, y] = (int(r * 0.35), int(g * 0.33), int(b * 0.35), a)
                x += rnd.choice((-1, 0, 1))
                y += rnd.choice((0, 1, 1))
        if lvl == 2:  # dulled, the colours tired
            for y in range(H):
                for x in range(W):
                    r, g, b, a = px[x, y]
                    if a:
                        m_ = (r + g + b) // 3
                        px[x, y] = ((r * 3 + m_) // 4 - 6, (g * 3 + m_) // 4 - 6, (b * 3 + m_) // 4 - 6, a)
        im.save(os.path.join(A, "textures", "block", "atelier3", "%s_usure%d.png" % (name, lvl)))
        for piece in ("body", "plateau"):
            w(os.path.join(M3, "pieces", "%s_%s_usure%d.json" % (name, piece, lvl)),
              {"parent": "behemothmoon:block/atelier3/pieces/%s_%s" % (name, piece),
               "textures": {"base": "behemothmoon:block/atelier3/%s_usure%d" % (name, lvl)}})

# ---------------------------------------------------------------- blockstates and item models
BS = os.path.join(A, "blockstates")
YR = {"north": 0, "east": 90, "south": 180, "west": 270}
HORN = {"east": 0, "south": 90, "west": 180, "north": 270}  # the anvils' FACING: where the horn points (+x in the model)


def rot(y):
    return {"y": y} if y else {}


def part(model, y, **when):
    return {"when": when, "apply": dict({"model": "behemothmoon:block/atelier3/" + model}, **rot(y))}


for f in ("feu_val", "feu_croissants", "feu_legion"):
    w(os.path.join(BS, f + ".json"), {"multipart": [part(f, y, facing=fa, lit="true") for fa, y in YR.items()]
                                      + [part(f + "_off", y, facing=fa, lit="false") for fa, y in YR.items()]})
ANVILS = {"enclume_selenite": "enclume_selenite", "enclume_argent_lunaire": "enclume_argent_lunaire",
          "enclume_sanguinite": "enclume_sanguinite", "enclume_heliorite": "enclume_eclipsite"}
for block, art in ANVILS.items():
    parts = []
    for fa, y in HORN.items():
        if block == "enclume_heliorite":
            parts.append(part("pieces/%s_body" % art, y, facing=fa))
        else:
            parts.append(part("pieces/%s_body" % art, y, facing=fa, usure="0"))
            for lvl in (1, 2):
                parts.append(part("pieces/%s_body_usure%d" % (art, lvl), y, facing=fa, usure=str(lvl)))
    w(os.path.join(BS, block + ".json"), {"multipart": parts})
for block, model in (("abreuvoir", "pieces/abreuvoir_body"), ("sismographe", "pieces/sismographe_body"), ("sechoir", "pieces/sechoir_body"),
                     ("presse_trempe", "pieces/presse_trempe_body"), ("metier_jade", "metier_jade")):
    w(os.path.join(BS, block + ".json"), {"multipart": [part(model, y, facing=fa) for fa, y in YR.items()]})
w(os.path.join(BS, "phare.json"), {"multipart": [part("phare", y, facing=fa, lit="true") for fa, y in YR.items()]
                                   + [part("phare_eteint", y, facing=fa, lit="false") for fa, y in YR.items()]})
for f in glob.glob(os.path.join(SRC, "models", "item", "*.json")):
    name = os.path.basename(f)[:-5]
    m = json.load(open(f))
    if name == "enclume_eclipsite":
        name = "enclume_heliorite"
    # the anvils turned as in the world (horn to the left of whoever holds it)
    w(os.path.join(A, "models", "item", name + ".json"), m)
print("V3 workshops imported")

# v2.31.0 - the lighthouse three blocks tall: its storeys, item and blockstate replace the one-block ones above
import subprocess, sys as _sys
subprocess.run([_sys.executable, os.path.join(os.path.dirname(os.path.abspath(__file__)), "phare3.py")], check=True)
# v2.32.0 - the anvils' top piece while they fall
subprocess.run([_sys.executable, os.path.join(os.path.dirname(os.path.abspath(__file__)), "anvil_fall.py")], check=True)
