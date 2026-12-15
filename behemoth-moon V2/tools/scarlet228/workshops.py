"""v2.28.0 - the bac a scories and the saline de basalte redrawn (Alexandre 14/12: their textures looked like
nothing, in the inventory too): clean pixel textures (scorched-stone bricks bound with iron, polished basalt), cleaner
contents, and models that are blocks (proper icon in the inventory and in the hand)."""
import json, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "scarlet227"))
R = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon")
T = os.path.join(R, "textures", "block")
M = os.path.join(R, "models", "block")
rnd = random.Random(2283)


def jitter(c, k=6):
    v = rnd.randint(-k, k)
    return tuple(max(0, min(255, x + v)) for x in c[:3]) + (255,)


def fill(c, k=6):
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            im.putpixel((x, y), jitter(c, k))
    return im


def bricks(base, mortar, hi, lo):
    im = fill(base, 5)
    for y in range(16):
        row = y // 4
        for x in range(16):
            off = 4 if row % 2 else 0
            if y % 4 == 3 or (x + off) % 8 == 7:
                im.putpixel((x, y), jitter(mortar, 3))
            elif y % 4 == 0:
                im.putpixel((x, y), jitter(hi, 4))
            elif (x + off) % 8 == 6:
                im.putpixel((x, y), jitter(lo, 3))
    return im


# scorched stone bricks of the trough
bricks((78, 64, 62), (36, 28, 28), (104, 88, 84), (60, 48, 46)).save(os.path.join(T, "bac_a_scories_cadre.png"))
# its iron bands: dark iron, a lighter edge, rivets
im = fill((72, 72, 80), 4)
for i in range(16):
    im.putpixel((i, 0), (120, 120, 132, 255))
    im.putpixel((0, i), (110, 110, 120, 255))
    im.putpixel((i, 15), (40, 40, 46, 255))
    im.putpixel((15, i), (44, 44, 50, 255))
for x, y in ((3, 3), (12, 3), (3, 12), (12, 12), (3, 7), (12, 7)):
    im.putpixel((x, y), (170, 170, 182, 255))
    im.putpixel((x + 1, y + 1), (36, 36, 40, 255))
im.save(os.path.join(T, "bac_a_scories_fer.png"))
# polished basalt of the salt pan: smooth bands, a light rim
im = Image.new("RGBA", (16, 16))
for x in range(16):
    band = (68, 68, 78) if (x // 4) % 2 == 0 else (80, 80, 92)
    for y in range(16):
        c = jitter(band, 3)
        if x % 4 == 0:
            c = jitter((98, 98, 112), 3)
        if x % 4 == 3:
            c = jitter((52, 52, 60), 2)
        im.putpixel((x, y), c)
for x in range(16):
    im.putpixel((x, 0), (116, 116, 130, 255))
    im.putpixel((x, 15), (44, 44, 52, 255))
im.save(os.path.join(T, "saline_de_basalte_cadre.png"))

# contents
ash = fill((96, 90, 92), 7)
for _ in range(14):
    ash.putpixel((rnd.randint(0, 15), rnd.randint(0, 15)), jitter((66, 60, 62), 4))
ash.save(os.path.join(T, "ecarlate_cendre_du_bac.png"))
hot = ash.copy()
for _ in range(10):
    x, y = rnd.randint(0, 15), rnd.randint(0, 15)
    hot.putpixel((x, y), (255, rnd.randint(120, 190), 50, 255))
    if x < 15:
        hot.putpixel((x + 1, y), (200, 70, 30, 255))
hot.save(os.path.join(T, "ecarlate_cendre_chaude.png"))
crust = fill((52, 42, 42), 5)
x, y = rnd.randint(0, 15), 0
for path in range(4):
    x, y = rnd.randint(0, 15), rnd.randint(0, 15)
    for i in range(9):
        crust.putpixel((x % 16, y % 16), (255, 130 + rnd.randint(0, 60), 40, 255))
        x += rnd.choice((-1, 0, 1))
        y += rnd.choice((0, 1))
crust.save(os.path.join(T, "ecarlate_scories_croute.png"))
water = fill((150, 26, 30), 6)
for y in (3, 8, 13):
    for x in range(16):
        if (x + y) % 6 < 3:
            water.putpixel((x, y), (196, 60, 60, 255))
water.save(os.path.join(T, "ecarlate_saline_eau_rouge.png"))
brine = fill((176, 74, 78), 8)
for _ in range(26):
    brine.putpixel((rnd.randint(0, 15), rnd.randint(0, 15)), jitter((238, 214, 214), 8))
brine.save(os.path.join(T, "ecarlate_saline_saumure.png"))
salt = fill((232, 200, 204), 8)
for _ in range(18):
    x, y = rnd.randint(0, 14), rnd.randint(0, 14)
    salt.putpixel((x, y), (255, 244, 246, 255))
    salt.putpixel((x + 1, y + 1), (196, 150, 158, 255))
salt.save(os.path.join(T, "ecarlate_sel_ecarlate.png"))


def wrap(uv):
    """A part sticking out of the block: its UVs moved back into the texture by whole tiles (never squashed flat)."""
    uv = list(uv)
    for i in (0, 1):
        a, b = uv[i], uv[i + 2]
        lo, hi = min(a, b), max(a, b)
        if hi - lo >= 16:
            uv[i], uv[i + 2] = 0, 16
            continue
        while lo < 0:
            lo, hi, a, b = lo + 16, hi + 16, a + 16, b + 16
        while hi > 16:
            lo, hi, a, b = lo - 16, hi - 16, a - 16, b - 16
        if lo < 0:  # straddles a tile edge: the whole span from 0
            a, b = (0, hi - lo) if a <= b else (hi - lo, 0)
        uv[i], uv[i + 2] = a, b
    return uv


def face(tex, f, t, d, cull=None):
    x0, y0, z0 = f
    x1, y1, z1 = t
    if d in ("north", "south"):
        uv = [x0, 16 - y1, x1, 16 - y0]
    elif d in ("east", "west"):
        uv = [z0, 16 - y1, z1, 16 - y0]
    else:
        uv = [x0, z0, x1, z1]
    o = {"texture": tex, "uv": wrap(uv)}
    if cull:
        o["cullface"] = cull
    return o


def box(f, t, tex, top=None):
    faces = {d: face(top if (top and d == "up") else tex, f, t, d, "down" if d == "down" and f[1] == 0 else None)
             for d in ("north", "south", "east", "west", "up", "down")}
    return {"from": f, "to": t, "faces": faces}


def model(name, textures, elements):
    textures = dict(textures)
    textures.setdefault("particle", textures["cadre"])
    json.dump({"parent": "minecraft:block/block", "textures": textures, "elements": elements},
              open(os.path.join(M, name + ".json"), "w"), indent=2)


# ---- the bac a scories: a trough of scorched-stone bricks bound by four iron posts
TRough = [box([1, 0, 1], [15, 2, 15], "#cadre"),
          box([1, 2, 1], [15, 8, 3], "#cadre"), box([1, 2, 13], [15, 8, 15], "#cadre"),
          box([1, 2, 3], [3, 8, 13], "#cadre"), box([13, 2, 3], [15, 8, 13], "#cadre")]
for x, z in ((0, 0), (13, 0), (0, 13), (13, 13)):
    TRough.append(box([x, 0, z], [x + 3, 8.5, z + 3], "#fer"))
TRough.append(box([0.5, 5, 0.5], [15.5, 6, 15.5], "#fer"))  # an iron band around it, half sunk in the bricks
TRough[-1]["faces"].pop("up")
TRough[-1]["faces"].pop("down")
tx = {"cadre": "behemothmoon:block/bac_a_scories_cadre", "fer": "behemothmoon:block/bac_a_scories_fer"}
model("bac_a_scories_vide", tx, TRough)
model("bac_a_scories_0", dict(tx, interieur="behemothmoon:block/ecarlate_cendre_du_bac"), TRough + [box([3, 2, 3], [13, 5, 13], "#interieur")])
model("bac_a_scories_1", dict(tx, interieur="behemothmoon:block/ecarlate_cendre_chaude"), TRough + [box([3, 2, 3], [13, 5.5, 13], "#interieur")])
model("bac_a_scories_2", dict(tx, interieur="behemothmoon:block/ecarlate_scories_croute"), TRough + [box([3, 2, 3], [13, 6, 13], "#interieur")])
model("bac_a_scories_3", dict(tx, interieur="behemothmoon:block/ecarlate_scories_croute", scorie="behemothmoon:block/ecarlate_scorie_vitrifiee"),
      TRough + [box([3, 2, 3], [13, 6, 13], "#interieur"), box([4.5, 6, 4.5], [8, 8.5, 8], "#scorie"), box([8.5, 6, 8], [11.5, 8, 11.5], "#scorie")])

# ---- the saline de basalte: a shallow pan of polished basalt
PAN = [box([0, 0, 0], [16, 2, 16], "#cadre"),
       box([0, 2, 0], [16, 5, 1.5], "#cadre"), box([0, 2, 14.5], [16, 5, 16], "#cadre"),
       box([0, 2, 1.5], [1.5, 5, 14.5], "#cadre"), box([14.5, 2, 1.5], [16, 5, 14.5], "#cadre")]
sx = {"cadre": "behemothmoon:block/saline_de_basalte_cadre"}
model("saline_de_basalte_vide", sx, PAN)
model("saline_de_basalte_0", dict(sx, interieur="behemothmoon:block/ecarlate_saline_eau_rouge"), PAN + [box([1.5, 2, 1.5], [14.5, 4.5, 14.5], "#interieur")])
model("saline_de_basalte_1", dict(sx, interieur="behemothmoon:block/ecarlate_saline_saumure"), PAN + [box([1.5, 2, 1.5], [14.5, 4, 14.5], "#interieur")])
model("saline_de_basalte_2", dict(sx, interieur="behemothmoon:block/ecarlate_saline_saumure", cristaux="behemothmoon:block/ecarlate_sel_ecarlate"),
      PAN + [box([1.5, 2, 1.5], [14.5, 3.5, 14.5], "#interieur"), box([4, 3.5, 4], [6, 5, 6], "#cristaux"), box([10, 3.5, 9], [12, 4.5, 11], "#cristaux")])
model("saline_de_basalte_3", dict(sx, interieur="behemothmoon:block/ecarlate_sel_ecarlate", cristaux="behemothmoon:block/ecarlate_sel_ecarlate"),
      PAN + [box([1.5, 2, 1.5], [14.5, 3.5, 14.5], "#interieur"), box([3, 3.5, 3], [6, 5.5, 6], "#cristaux"),
             box([9, 3.5, 4], [12, 5, 7], "#cristaux"), box([5, 3.5, 9], [8, 5, 12], "#cristaux"), box([10, 3.5, 10], [13, 6, 13], "#cristaux")])
print("workshops redrawn")
