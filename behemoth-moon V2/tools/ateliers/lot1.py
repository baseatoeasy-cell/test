"""Ateliers de fin de jeu, lot 1 (Alexandre's boards 01): the three regional campfires and the four regional anvils
(the Eclipsite one is the Heliorite's). Textures and block models; the moving parts (the argent lunaire's floating
plate, the sanguinite's chains, the heliorite's sun) are drawn by their renderers. Run from the repo root."""
import json, math, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "scarlet228"))
from workshops import box  # noqa: E402

R = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon")
T = os.path.join(R, "textures", "block")
M = os.path.join(R, "models", "block")
rnd = random.Random(3001)


def jit(c, k=6):
    v = rnd.randint(-k, k)
    return tuple(max(0, min(255, x + v)) for x in c[:3]) + ((c[3],) if len(c) > 3 else (255,))


def fill(c, k=6, size=16):
    im = Image.new("RGBA", (size, size))
    for x in range(size):
        for y in range(size):
            im.putpixel((x, y), jit(c, k))
    return im


def save(im, name, frametime=None):
    im.save(os.path.join(T, name + ".png"))
    if frametime:
        json.dump({"animation": {"frametime": frametime, "interpolate": False}}, open(os.path.join(T, name + ".png.mcmeta"), "w"))


def bevel(im, hi, lo):
    for i in range(16):
        im.putpixel((i, 0), hi)
        im.putpixel((0, i), hi)
        im.putpixel((i, 15), lo)
        im.putpixel((15, i), lo)
    return im


def marble(base, vein, k=5):
    im = fill(base, k)
    for _ in range(3):
        x, y = rnd.randint(0, 15), 0
        while y < 16:
            im.putpixel((x % 16, y), jit(vein, 4))
            x += rnd.choice((-1, 0, 1, 1))
            y += 1
    return im


def log_side(bark, dark, band=None):
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            c = jit(bark, 6)
            if x % 4 == 0:
                c = jit(dark, 4)
            im.putpixel((x, y), c)
    if band:
        for x in range(16):
            for y in (2, 3, 12, 13):
                im.putpixel((x, y), jit(band, 5))
    return im


def log_end(core, ring, bark):
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            c = bark if d > 6.6 else (ring if int(d) % 2 == 0 else core)
            im.putpixel((x, y), jit(c, 4))
    return im


def flames(c_core, c_mid, c_tip, n=8):
    """An animated flame sheet (n frames of 16x16): licks rising and flickering."""
    sheet = Image.new("RGBA", (16, 16 * n), (0, 0, 0, 0))
    for f in range(n):
        for x in range(16):
            h = 6 + 6 * (0.5 + 0.5 * math.sin(x * 0.9 + f * 0.8)) * (1 - abs(x - 7.5) / 9) + rnd.random() * 2
            for y in range(16):
                up = 15 - y
                if up < h:
                    k = up / max(1, h)
                    c = c_core if k < 0.35 else c_mid if k < 0.75 else c_tip
                    if (x + y + f) % 7 == 0 and k > 0.5:
                        continue
                    sheet.putpixel((x, 16 * f + y), jit(c + (255,), 8))
    return sheet


# ---------------------------------------------------------------- textures
# the Vale's fire: pale jade-barked logs with moss, green flames, jade crystals, mossy stone
save(log_side((206, 196, 168), (170, 158, 128)), "feu_val_buche")
save(log_end((232, 220, 186), (200, 186, 150), (160, 150, 120)), "feu_val_bout")
im = fill((86, 132, 70), 10)
for _ in range(20):
    im.putpixel((rnd.randint(0, 15), rnd.randint(0, 15)), jit((120, 170, 80), 10))
save(im, "feu_val_mousse")
save(bevel(marble((110, 214, 180), (190, 250, 228)), (220, 255, 240, 255), (60, 150, 120, 255)), "cristal_jade")
save(flames((210, 255, 230), (80, 240, 160), (30, 170, 110)), "feu_val_flamme", 3)
# the Crescents' fire: violet logs bound in silver, violet flames, pale amethysts
save(log_side((112, 64, 158), (84, 44, 120), band=(196, 196, 214)), "feu_croissants_buche")
save(log_end((150, 100, 196), (120, 76, 170), (84, 44, 120)), "feu_croissants_bout")
save(bevel(marble((176, 140, 230), (226, 206, 255)), (236, 226, 255, 255), (110, 80, 170, 255)), "cristal_croissant")
save(flames((250, 220, 255), (190, 110, 255), (120, 50, 210)), "feu_croissants_flamme", 3)
# the Legion's fire: charred logs capped in gold, red flames, embers in the cracks
im = log_side((46, 38, 38), (30, 24, 24))
for _ in range(8):
    x, y = rnd.randint(1, 14), rnd.randint(0, 15)
    im.putpixel((x, y), (255, 90, 40, 255))
save(im, "feu_legion_buche")
save(bevel(fill((196, 150, 60), 8), (250, 210, 120, 255), (120, 84, 30, 255)), "feu_legion_or")
save(flames((255, 236, 170), (255, 90, 40), (190, 24, 20)), "feu_legion_flamme", 3)
im = fill((40, 30, 30), 5)
for _ in range(22):
    im.putpixel((rnd.randint(0, 15), rnd.randint(0, 15)), jit((255, 110, 40), 30))
save(im, "feu_legion_braises")
save(fill((70, 64, 62), 6), "feu_pierre")

# anvils
save(marble((176, 230, 206), (236, 255, 246)), "enclume_selenite_dessus")
im = fill((206, 214, 196), 7)
for _ in range(3):  # roots
    x = rnd.randint(1, 14)
    for y in range(16):
        im.putpixel((x, y), jit((110, 80, 52), 6))
        x = max(0, min(15, x + rnd.choice((-1, 0, 1))))
for _ in range(10):
    im.putpixel((rnd.randint(0, 15), rnd.randint(0, 15)), jit((96, 160, 70), 12))
save(im, "enclume_selenite_pierre")
save(bevel(fill((60, 230, 160), 10), (200, 255, 230, 255), (20, 140, 90, 255)), "enclume_selenite_coeur")
save(bevel(marble((200, 196, 224), (240, 238, 255), 4), (246, 244, 255, 255), (130, 124, 160, 255)), "enclume_argent_dessus")
im = fill((92, 66, 150), 6)
for y in (3, 4, 11, 12):
    for x in range(16):
        im.putpixel((x, y), jit((128, 100, 190), 5))
save(im, "enclume_argent_socle")
save(fill((190, 120, 255), 12), "enclume_argent_lueur")
im = fill((58, 52, 58), 4)
x, y = 2, 0
for _ in range(3):
    x, y = rnd.randint(1, 14), 0
    while y < 16:
        im.putpixel((x, y), (220, 40, 34, 255))
        if rnd.random() < 0.4:
            im.putpixel((min(15, x + 1), y), (150, 20, 20, 255))
        x = max(0, min(15, x + rnd.choice((-1, 0, 1))))
        y += 1
save(im, "enclume_sanguinite_fer")
save(bevel(fill((220, 36, 40), 12), (255, 140, 140, 255), (120, 10, 16, 255)), "enclume_sanguinite_cristal")
im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for y in range(16):
    for x in (6, 7, 8, 9):
        if (y % 4 in (0, 3)) == (x in (6, 9)) or y % 4 in (1, 2) and x in (6, 9):
            im.putpixel((x, y), jit((120, 128, 110), 8))
save(im, "enclume_chaine")
save(bevel(fill((206, 160, 66), 8), (255, 220, 130, 255), (120, 86, 30, 255)), "or_rivet")
# the heliorite anvil: a body of starry night, heliorite trims, the sun
im = fill((26, 20, 48), 5)
for _ in range(10):
    im.putpixel((rnd.randint(0, 15), rnd.randint(0, 15)), jit((220, 210, 255), 20))
for _ in range(3):
    im.putpixel((rnd.randint(0, 15), rnd.randint(0, 15)), (150, 110, 230, 255))
save(im, "enclume_heliorite_nuit")
save(bevel(fill((236, 206, 140), 8), (255, 244, 200, 255), (170, 130, 60, 255)), "enclume_heliorite_garde")
im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for x in range(16):
    for y in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        if d < 3.8:
            im.putpixel((x, y), (10, 6, 16, 255))
        elif d < 5.2:
            im.putpixel((x, y), (255, 236, 170, 255))
        elif d < 7.6 and (int(math.degrees(math.atan2(y - 7.5, x - 7.5))) // 30) % 2 == 0:
            im.putpixel((x, y), (255, 190, 90, 220))
save(im, "enclume_heliorite_soleil")


# ---------------------------------------------------------------- models
def model(name, tex, elements):
    tex = dict(tex)
    tex.setdefault("particle", list(tex.values())[0])
    json.dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tex, "elements": elements},
              open(os.path.join(M, name + ".json"), "w"), indent=2)


def logs_cross(side, end, top_tex=None):
    """The campfire's four logs: two along z at the bottom, two along x on them; their ends their own."""
    def log(f, t, along):
        e = box(f, t, side)
        if along == "z":
            e["faces"]["north"]["texture"] = end
            e["faces"]["south"]["texture"] = end
            for d in ("north", "south"):
                e["faces"][d]["uv"] = [0, 0, 16, 16]
        else:
            e["faces"]["east"]["texture"] = end
            e["faces"]["west"]["texture"] = end
            for d in ("east", "west"):
                e["faces"][d]["uv"] = [0, 0, 16, 16]
        if top_tex:
            e["faces"]["up"]["texture"] = top_tex
        return e
    return [log([1, 0, 0], [5, 4, 16], "z"), log([11, 0, 0], [15, 4, 16], "z"),
            log([0, 3, 11], [16, 7, 15], "x"), log([0, 3, 1], [16, 7, 5], "x")]


def fire_planes(tex, h=16, lit=True):
    if not lit:
        return []
    planes = []
    for ang in (45, -45):
        e = {"from": [0.8, 1, 8], "to": [15.2, h, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": ang},
             "shade": False,
             "faces": {"north": {"texture": tex, "uv": [0, 0, 16, 16], "forge_data": {"block_light": 15, "sky_light": 15}},
                       "south": {"texture": tex, "uv": [0, 0, 16, 16], "forge_data": {"block_light": 15, "sky_light": 15}}}}
        planes.append(e)
    return planes


def crystals(tex, spots):
    out = []
    for (x, z, h) in spots:
        out.append(box([x, 0, z], [x + 1.5, h, z + 1.5], tex))
        out.append(box([x + 1.2, 0, z + 0.6], [x + 2.2, h * 0.6, z + 1.6], tex))
    return out


for lit in (True, False):
    sfx = "" if lit else "_eteint"
    model("feu_val" + sfx, {"buche": "behemothmoon:block/feu_val_buche", "bout": "behemothmoon:block/feu_val_bout", "mousse": "behemothmoon:block/feu_val_mousse",
                            "cristal": "behemothmoon:block/cristal_jade", "flamme": "behemothmoon:block/feu_val_flamme", "pierre": "behemothmoon:block/feu_pierre"},
          [box([0, 0, 0], [16, 0.5, 16], "#pierre")] + logs_cross("#buche", "#bout", "#mousse") + crystals("#cristal", [(0, 13.5, 4), (13.5, 0.2, 3)])
          + fire_planes("#flamme", 15, lit))
    model("feu_croissants" + sfx, {"buche": "behemothmoon:block/feu_croissants_buche", "bout": "behemothmoon:block/feu_croissants_bout",
                                   "cristal": "behemothmoon:block/cristal_croissant", "flamme": "behemothmoon:block/feu_croissants_flamme", "pierre": "behemothmoon:block/feu_pierre"},
          [box([0, 0, 0], [16, 0.5, 16], "#pierre")] + logs_cross("#buche", "#bout") + crystals("#cristal", [(0.5, 0.5, 3.5), (13, 13, 4.5), (14, 6, 2.5)])
          + fire_planes("#flamme", 16, lit))
    legion = [box([0, 0, 0], [16, 1, 16], "#braises")] + logs_cross("#buche", "#or")
    for x0, z0 in ((1, 0), (11, 0), (1, 15), (11, 15)):
        legion.append(box([x0 - 0.3, -0.0, z0 - 0.3 if z0 == 0 else z0 + 0.3 - 1], [x0 + 4.3, 4.3, (z0 + 0.7) if z0 == 0 else z0 + 1.3], "#or"))
    model("feu_legion" + sfx, {"buche": "behemothmoon:block/feu_legion_buche", "or": "behemothmoon:block/feu_legion_or", "braises": "behemothmoon:block/feu_legion_braises",
                               "flamme": "behemothmoon:block/feu_legion_flamme"},
          legion + fire_planes("#flamme", 16, lit))


def anvil(base, step, waist, top, horn=None):
    return [box([2, 0, 2], [14, 4, 14], base), box([4, 4, 3], [12, 5, 13], step), box([5, 5, 4.5], [11, 10, 11.5], waist),
            box([0.5, 10, 3], [13, 15.5, 13], top), box([13, 11, 4.5], [15, 15, 11.5], horn or top), box([15, 12.5, 6], [16, 14.5, 10], horn or top)]


model("enclume_selenite", {"dessus": "behemothmoon:block/enclume_selenite_dessus", "pierre": "behemothmoon:block/enclume_selenite_pierre",
                           "coeur": "behemothmoon:block/enclume_selenite_coeur", "cristal": "behemothmoon:block/cristal_jade"},
      anvil("#pierre", "#pierre", "#pierre", "#dessus") + [box([6.5, 6, 4], [9.5, 9, 4.6], "#coeur"), box([6.5, 6, 11.4], [9.5, 9, 12], "#coeur")]
      + crystals("#cristal", [(0.5, 0.5, 4), (13.5, 12.5, 3.5), (0.5, 13, 2.5)]))
model("enclume_argent_lunaire", {"dessus": "behemothmoon:block/enclume_argent_dessus", "socle": "behemothmoon:block/enclume_argent_socle",
                                 "lueur": "behemothmoon:block/enclume_argent_lueur"},
      anvil("#socle", "#dessus", "#socle", "#dessus") + [box([1.5, 0, 1.5], [3.5, 5, 3.5], "#dessus"), box([12.5, 0, 1.5], [14.5, 5, 3.5], "#dessus"),
                                                       box([1.5, 0, 12.5], [3.5, 5, 14.5], "#dessus"), box([12.5, 0, 12.5], [14.5, 5, 14.5], "#dessus")])
for e in json.load(open(os.path.join(M, "enclume_argent_lunaire.json")))["elements"]:
    pass
san = anvil("#fer", "#fer", "#fer", "#fer") + [box([6.5, 5.5, 4.1], [9.5, 9.5, 4.6], "#cristal"), box([6.5, 5.5, 11.4], [9.5, 9.5, 11.9], "#cristal")]
for x0, z0 in ((1.2, 1.2), (12.8, 1.2), (1.2, 12.8), (12.8, 12.8)):
    san.append(box([x0 - 0.8, 0, z0 - 0.8], [x0 + 0.8, 1.6, z0 + 0.8], "#or"))
for z0 in (3.5, 12.5):  # chains from the top's underside to the base
    c = {"from": [4, 4, z0], "to": [6, 10, z0], "faces": {"north": {"texture": "#chaine", "uv": [5, 0, 11, 16]}, "south": {"texture": "#chaine", "uv": [5, 0, 11, 16]}}}
    san.append(c)
    c2 = json.loads(json.dumps(c))
    c2["from"][0], c2["to"][0] = 10, 12
    san.append(c2)
model("enclume_sanguinite", {"fer": "behemothmoon:block/enclume_sanguinite_fer", "cristal": "behemothmoon:block/enclume_sanguinite_cristal",
                             "or": "behemothmoon:block/or_rivet", "chaine": "behemothmoon:block/enclume_chaine"}, san)
hel = anvil("#nuit", "#garde", "#nuit", "#nuit", "#garde")
hel += [box([0.3, 15.3, 2.8], [13.2, 15.8, 3.4], "#garde"), box([0.3, 15.3, 12.6], [13.2, 15.8, 13.2], "#garde"),
        box([1.8, 3.8, 1.8], [14.2, 4.3, 14.2], "#garde"), box([1, 0, 1], [15, 1, 15], "#garde")]
sun = {"from": [5, 5, 3.9], "to": [11, 11, 3.9], "faces": {"north": {"texture": "#soleil", "uv": [0, 0, 16, 16], "forge_data": {"block_light": 15, "sky_light": 15}}}}
sun2 = json.loads(json.dumps(sun))
sun2["from"][2] = sun2["to"][2] = 12.1
sun2["faces"] = {"south": sun2["faces"]["north"]}
hel += [sun, sun2]
model("enclume_heliorite", {"nuit": "behemothmoon:block/enclume_heliorite_nuit", "garde": "behemothmoon:block/enclume_heliorite_garde",
                            "soleil": "behemothmoon:block/enclume_heliorite_soleil"}, hel)
print("lot 1 drawn")
