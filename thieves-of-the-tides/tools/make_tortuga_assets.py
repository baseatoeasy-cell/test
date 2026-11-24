"""Tortuga's assets: the doubloon pile and cannonball stack blocks, spawn eggs, the pirate paintings (pixel art drawn here),
and the structure's worldgen files. Run: python3 tools/make_tortuga_assets.py [--preview]"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
A = os.path.join(ROOT, "assets", "thieves_tides")
D = os.path.join(ROOT, "data", "thieves_tides")
M = "thieves_tides:"


def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)


# ------------------------------------------------------------------ blocks
def coins_texture():
    rnd = random.Random(7)
    img = Image.new("RGBA", (16, 16), (150, 104, 24, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = (138 + rnd.randint(-10, 10), 96 + rnd.randint(-8, 8), 20, 255)
    d = ImageDraw.Draw(img)
    spots = [(1, 1), (6, 0), (11, 2), (3, 5), (9, 6), (13, 8), (0, 9), (5, 10), (10, 12), (2, 13), (7, 14), (13, 13), (12, 4)]
    for (x, y) in spots:
        d.ellipse([x, y, x + 3, y + 2], fill=(236, 190, 62, 255), outline=(176, 124, 30, 255))
        px[min(15, x + 1), y] = (255, 236, 150, 255)
    return img


def cannonball_texture():
    rnd = random.Random(3)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = 52 + rnd.randint(-6, 6)
            px[x, y] = (v, v, v + 4, 255)
    for (x, y) in ((3, 3), (4, 3), (3, 4), (10, 2), (11, 3), (8, 9), (9, 9), (2, 11), (12, 12)):
        px[x, y] = (110, 110, 118, 255)
    return img


def blocks():
    tex = os.path.join(A, "textures", "block")
    os.makedirs(tex, exist_ok=True)
    coins_texture().save(os.path.join(tex, "treasure_pile.png"))
    cannonball_texture().save(os.path.join(tex, "cannonball_stack.png"))
    # the pile: one model per height, like snow layers
    variants = {}
    for n in range(1, 9):
        h = n * 2
        w(os.path.join(A, "models", "block", "treasure_pile_%d.json" % n), {
            "parent": "minecraft:block/thin_block", "textures": {"particle": M + "block/treasure_pile", "texture": M + "block/treasure_pile"},
            "elements": [{"from": [0, 0, 0], "to": [16, h, 16], "faces": {
                "down": {"uv": [0, 0, 16, 16], "texture": "#texture", "cullface": "down"},
                "up": {"uv": [0, 0, 16, 16], "texture": "#texture"} if n < 8 else {"uv": [0, 0, 16, 16], "texture": "#texture", "cullface": "up"},
                "north": {"uv": [0, 16 - h, 16, 16], "texture": "#texture", "cullface": "north"},
                "south": {"uv": [0, 16 - h, 16, 16], "texture": "#texture", "cullface": "south"},
                "west": {"uv": [0, 16 - h, 16, 16], "texture": "#texture", "cullface": "west"},
                "east": {"uv": [0, 16 - h, 16, 16], "texture": "#texture", "cullface": "east"}}}]})
        variants["layers=%d" % n] = {"model": M + "block/treasure_pile_%d" % n}
    w(os.path.join(A, "blockstates", "treasure_pile.json"), {"variants": variants})
    w(os.path.join(A, "models", "item", "treasure_pile.json"), {"parent": M + "block/treasure_pile_2"})

    def ball(x, y, z, s):
        return {"from": [x, y, z], "to": [x + s, y + s, z + s], "faces": {f: {"uv": [0, 0, s, s], "texture": "#ball"} for f in ("down", "up", "north", "south", "west", "east")}}
    els = [ball(1, 0, 1, 5), ball(6, 0, 1, 5), ball(11, 0, 1, 4), ball(1, 0, 6, 5), ball(6, 0, 6, 5), ball(11, 0, 6, 4), ball(1, 0, 11, 4), ball(6, 0, 11, 5),
           ball(11, 0, 11, 4), ball(3.5, 4.5, 3.5, 5), ball(8, 4.5, 3.5, 5), ball(3.5, 4.5, 8, 5), ball(8, 4.5, 8, 5), ball(5.5, 9, 5.5, 5)]
    w(os.path.join(A, "models", "block", "cannonball_stack.json"), {"parent": "minecraft:block/block", "textures": {"particle": M + "block/cannonball_stack",
                                                                                                                  "ball": M + "block/cannonball_stack"},
                                                                    "elements": els})
    w(os.path.join(A, "blockstates", "cannonball_stack.json"), {"variants": {"": {"model": M + "block/cannonball_stack"}}})
    w(os.path.join(A, "models", "item", "cannonball_stack.json"), {"parent": M + "block/cannonball_stack"})
    for egg in ("copix_spawn_egg", "tortuga_trader_spawn_egg"):
        w(os.path.join(A, "models", "item", egg + ".json"), {"parent": "minecraft:item/template_spawn_egg"})


# ------------------------------------------------------------------ paintings (32 pixels a block)
P = 32


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def vgrad(img, top, bottom, y0=0, y1=None):
    y1 = img.height if y1 is None else y1
    d = ImageDraw.Draw(img)
    for y in range(y0, y1):
        d.line([(0, y), (img.width, y)], fill=lerp(top, bottom, (y - y0) / max(1, y1 - y0 - 1)))


def grain(img, amount=10, seed=1):
    rnd = random.Random(seed)
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b = px[x, y][:3]
            n = rnd.randint(-amount, amount)
            px[x, y] = (max(0, min(255, r + n)), max(0, min(255, g + n)), max(0, min(255, b + n)), 255)


def frame(img, outer=(58, 36, 20), inner=(140, 96, 40)):
    d = ImageDraw.Draw(img)
    W, H = img.size
    d.rectangle([0, 0, W - 1, H - 1], outline=outer, width=2)
    d.rectangle([2, 2, W - 3, H - 3], outline=inner, width=1)


def skull(d, cx, cy, s, bone=(232, 226, 206), dark=(20, 18, 20)):
    d.ellipse([cx - s, cy - s, cx + s, cy + s * 0.8], fill=bone)
    d.rectangle([cx - s * 0.55, cy + s * 0.5, cx + s * 0.55, cy + s * 1.15], fill=bone)
    d.ellipse([cx - s * 0.62, cy - s * 0.2, cx - s * 0.15, cy + s * 0.35], fill=dark)
    d.ellipse([cx + s * 0.15, cy - s * 0.2, cx + s * 0.62, cy + s * 0.35], fill=dark)
    d.polygon([(cx, cy + s * 0.35), (cx - s * 0.14, cy + s * 0.6), (cx + s * 0.14, cy + s * 0.6)], fill=dark)
    for i in range(-2, 3):
        x = cx + i * s * 0.2
        d.line([(x, cy + s * 0.78), (x, cy + s * 1.12)], fill=dark, width=1)


def ship(d, cx, base, s, hull=(70, 44, 26), sail=(222, 210, 180), flag=(20, 20, 22), tilt=0.0):
    def rot(x, y):
        c, sn = math.cos(tilt), math.sin(tilt)
        return (cx + x * c - y * sn, base + x * sn + y * c)
    d.polygon([rot(-s, -s * 0.15), rot(s * 1.1, -s * 0.3), rot(s * 0.8, s * 0.25), rot(-s * 0.75, s * 0.25)], fill=hull)
    d.line([rot(-s * 0.9, -s * 0.05), rot(s * 1.0, -s * 0.2)], fill=(150, 110, 50), width=1)
    for mx, mh in ((-0.35, 1.5), (0.35, 1.8)):
        d.line([rot(s * mx, -s * 0.2), rot(s * mx, -s * (0.2 + mh))], fill=(60, 40, 24), width=2)
        for k in range(3):
            y0 = 0.35 + k * mh / 3.2
            d.polygon([rot(s * mx - s * 0.42, -s * (y0 + 0.08)), rot(s * mx + s * 0.42, -s * (y0 + 0.08)),
                       rot(s * mx + s * 0.36, -s * (y0 + mh / 3.6)), rot(s * mx - s * 0.36, -s * (y0 + mh / 3.6))], fill=sail)
    d.polygon([rot(s * 0.35, -s * 2.0), rot(s * 0.75, -s * 1.9), rot(s * 0.35, -s * 1.8)], fill=flag)


def waves(d, W, y, color, amp=2, period=12, seed=0):
    rnd = random.Random(seed)
    for x in range(0, W, 2):
        yy = y + amp * math.sin((x + seed * 7) / period * 2 * math.pi) + rnd.uniform(-0.6, 0.6)
        d.line([(x, yy), (x + 2, yy)], fill=color, width=1)


def p_jolly_roger():
    img = Image.new("RGB", (2 * P, 2 * P))
    vgrad(img, (28, 26, 30), (12, 12, 14))
    d = ImageDraw.Draw(img)
    # crossed sabers behind the skull
    for sgn in (-1, 1):
        d.line([(32 - sgn * 20, 50), (32 + sgn * 18, 14)], fill=(196, 198, 206), width=2)
        d.line([(32 - sgn * 22, 46), (32 - sgn * 15, 52)], fill=(212, 170, 60), width=2)
    skull(d, 32, 26, 11)
    grain(img, 6, 2)
    # tattered edge on the right
    rnd = random.Random(5)
    for y in range(0, 64, 3):
        cut = rnd.randint(1, 5)
        d.rectangle([64 - cut, y, 63, y + 2], fill=(68, 46, 28))
    frame(img)
    return img


def p_kraken():
    img = Image.new("RGB", (4 * P, 2 * P))
    vgrad(img, (40, 48, 70), (90, 96, 110), 0, 34)
    vgrad(img, (24, 52, 70), (10, 24, 36), 34, 64)
    d = ImageDraw.Draw(img)
    # lightning
    d.line([(96, 0), (90, 10), (98, 14), (88, 28)], fill=(230, 230, 255), width=1)
    ship(d, 58, 38, 14, tilt=-0.25)
    # tentacles
    rnd = random.Random(9)
    for (bx, h, side) in ((30, 34, 1), (84, 40, -1), (100, 26, -1), (44, 20, 1)):
        pts = []
        for i in range(14):
            t = i / 13
            pts.append((bx + side * math.sin(t * 3.2) * 10 * t, 64 - t * h))
        for i in range(len(pts) - 1):
            wdt = max(1, int(5 * (1 - i / 14)))
            d.line([pts[i], pts[i + 1]], fill=(120, 40, 70), width=wdt)
        for i in range(2, 12, 3):
            d.point(pts[i], fill=(220, 150, 170))
    for k in range(4):
        waves(d, 128, 36 + k * 6, (80 + k * 10, 120 + k * 8, 140), 2, 10 + k * 3, k)
    grain(img, 6, 3)
    frame(img)
    return img


def p_copix():
    W, H = 2 * P, 3 * P
    img = Image.new("RGB", (W, H))
    vgrad(img, (196, 170, 130), (150, 112, 74))
    d = ImageDraw.Draw(img)
    # the wash of red-orange behind him, as on his portrait
    d.ellipse([28, 40, 74, 100], fill=(186, 78, 40))
    img = img.filter(ImageFilter.GaussianBlur(3))
    d = ImageDraw.Draw(img)
    skin, beard, hat = (176, 124, 90), (52, 38, 32), (70, 48, 34)
    # body: bare arm, studded jerkin, red sash
    d.polygon([(18, 46), (46, 46), (50, 92), (14, 92)], fill=(64, 46, 38))
    d.rectangle([16, 66, 48, 71], fill=(160, 30, 34))
    d.line([(20, 48), (44, 66)], fill=(96, 62, 38), width=2)
    d.line([(44, 48), (20, 66)], fill=(96, 62, 38), width=2)
    for x in range(20, 46, 4):
        d.point((x, 52), fill=(200, 200, 206))
    d.polygon([(46, 47), (54, 50), (56, 72), (50, 74), (47, 58)], fill=skin)        # his only arm
    d.line([(52, 70), (58, 95)], fill=(210, 214, 222), width=2)                      # the blade
    d.rectangle([48, 68, 56, 72], fill=(40, 30, 26))
    d.polygon([(18, 47), (12, 52), (14, 58), (19, 56)], fill=skin)                   # the stump
    d.rectangle([12, 55, 19, 58], fill=(214, 200, 168))
    # head, hair, beard, tricorne
    d.rectangle([20, 18, 44, 38], fill=(40, 30, 26))
    d.ellipse([22, 14, 42, 38], fill=skin)
    d.rectangle([24, 22, 29, 24], fill=(30, 24, 22))
    d.rectangle([35, 22, 40, 24], fill=(30, 24, 22))
    d.point((26, 23), fill=(240, 240, 240))
    d.point((37, 23), fill=(240, 240, 240))
    d.polygon([(22, 28), (42, 28), (40, 46), (32, 50), (24, 46)], fill=beard)
    d.line([(28, 31), (36, 31)], fill=(110, 40, 36), width=1)
    d.rectangle([20, 12, 44, 15], fill=(150, 26, 30))
    d.polygon([(10, 12), (32, 4), (54, 12), (44, 15), (20, 15)], fill=hat)
    d.polygon([(22, 6), (32, 0), (42, 6)], fill=hat)
    grain(img, 7, 4)
    d = ImageDraw.Draw(img)
    d.text((6, H - 12), "COPIX", fill=(60, 30, 20))
    frame(img)
    return img


def p_treasure_map():
    img = Image.new("RGB", (2 * P, 2 * P))
    vgrad(img, (226, 206, 160), (196, 170, 120))
    d = ImageDraw.Draw(img)
    d.polygon([(8, 20), (18, 10), (30, 14), (36, 26), (28, 38), (14, 36)], fill=(150, 170, 100), outline=(110, 80, 50))
    d.polygon([(40, 40), (52, 36), (58, 48), (46, 56), (38, 50)], fill=(150, 170, 100), outline=(110, 80, 50))
    for i in range(10):
        t = i / 9
        x, y = 22 + (48 - 22) * t, 26 + (46 - 26) * t + 6 * math.sin(t * 6)
        d.point((x, y), fill=(120, 60, 40))
    d.line([(45, 43), (51, 49)], fill=(170, 20, 20), width=2)
    d.line([(51, 43), (45, 49)], fill=(170, 20, 20), width=2)
    # compass rose
    cx, cy = 50, 14
    d.polygon([(cx, cy - 8), (cx + 2, cy), (cx, cy + 8), (cx - 2, cy)], fill=(80, 50, 30))
    d.polygon([(cx - 8, cy), (cx, cy - 2), (cx + 8, cy), (cx, cy + 2)], fill=(80, 50, 30))
    grain(img, 8, 6)
    rnd = random.Random(2)
    for _ in range(40):
        x, y = rnd.randint(2, 61), rnd.randint(2, 61)
        d.point((x, y), fill=(170, 140, 96))
    frame(img)
    return img


def p_skull_cove():
    W, H = 4 * P, 3 * P
    img = Image.new("RGB", (W, H))
    vgrad(img, (250, 160, 70), (120, 60, 80), 0, 56)
    vgrad(img, (40, 70, 100), (14, 30, 50), 56, H)
    d = ImageDraw.Draw(img)
    d.ellipse([88, 34, 112, 58], fill=(255, 210, 120))
    # the island: rock with a skull face, palms, the town's lights
    d.polygon([(10, 58), (28, 30), (46, 18), (66, 26), (84, 44), (100, 58)], fill=(70, 62, 60))
    d.ellipse([34, 22, 62, 50], fill=(150, 140, 128))
    d.ellipse([39, 30, 46, 37], fill=(20, 16, 16))
    d.ellipse([50, 30, 57, 37], fill=(20, 16, 16))
    d.point((42, 33), fill=(255, 160, 40))
    d.point((53, 33), fill=(255, 160, 40))
    d.rectangle([44, 42, 52, 50], fill=(18, 16, 20))
    for (x, y) in ((72, 44), (78, 48), (66, 50), (20, 52), (26, 48)):
        d.point((x, y), fill=(255, 200, 90))
    for px_, top in ((16, 40), (90, 40)):
        d.line([(px_, 58), (px_ + 2, top)], fill=(70, 50, 30), width=2)
        for a in range(5):
            ang = -math.pi / 2 + (a - 2) * 0.6
            d.line([(px_ + 2, top), (px_ + 2 + 8 * math.cos(ang + 1.57), top + 5 * math.sin(ang + 1.57) - 2)], fill=(40, 90, 40), width=2)
    ship(d, 104, 70, 9)
    ship(d, 30, 76, 7, sail=(200, 190, 170))
    for k in range(6):
        waves(d, W, 60 + k * 5, (60 + k * 8, 100 + k * 6, 130), 1, 9 + k * 2, k)
    grain(img, 5, 7)
    frame(img)
    return img


def p_broadside():
    W, H = 4 * P, 2 * P
    img = Image.new("RGB", (W, H))
    vgrad(img, (150, 170, 190), (210, 200, 180), 0, 40)
    vgrad(img, (40, 80, 110), (20, 44, 70), 40, H)
    d = ImageDraw.Draw(img)
    ship(d, 32, 44, 13, flag=(20, 20, 22))
    ship(d, 96, 44, 13, hull=(40, 40, 60), sail=(236, 236, 236), flag=(30, 60, 160))
    rnd = random.Random(4)
    for _ in range(26):
        x, y, r = rnd.randint(44, 84), rnd.randint(26, 44), rnd.randint(2, 6)
        g = rnd.randint(170, 230)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(g, g, g))
    for x in (46, 50, 82, 78):
        d.ellipse([x - 2, 38, x + 2, 42], fill=(255, 170, 60))
    for k in range(4):
        waves(d, W, 46 + k * 4, (60 + k * 10, 110 + k * 6, 140), 1, 8 + k * 2, k)
    grain(img, 5, 8)
    frame(img)
    return img


def p_sea_lord():
    img = Image.new("RGB", (2 * P, 2 * P))
    vgrad(img, (20, 18, 34), (50, 30, 60), 0, 40)
    vgrad(img, (14, 24, 40), (6, 10, 18), 40, 64)
    d = ImageDraw.Draw(img)
    # a hooded giant on the prow of a black ship, eyes burning
    d.polygon([(8, 52), (56, 46), (50, 58), (12, 60)], fill=(16, 14, 18))
    d.polygon([(22, 46), (42, 46), (38, 14), (32, 8), (26, 14)], fill=(10, 10, 14))
    d.polygon([(20, 18), (44, 18), (40, 12), (32, 6), (24, 12)], fill=(26, 22, 30))
    d.point((29, 16), fill=(120, 255, 200))
    d.point((35, 16), fill=(120, 255, 200))
    d.line([(42, 30), (56, 8)], fill=(150, 150, 160), width=1)
    d.polygon([(54, 6), (58, 4), (58, 10)], fill=(150, 150, 160))
    d.line([(4, 4), (10, 14), (6, 20)], fill=(200, 200, 255))
    for k in range(3):
        waves(d, 64, 54 + k * 4, (30 + k * 10, 50 + k * 8, 80), 1, 7 + k, k)
    grain(img, 5, 9)
    frame(img, (30, 24, 34), (90, 70, 110))
    return img


PAINTINGS = {"jolly_roger": p_jolly_roger, "kraken": p_kraken, "copix_portrait": p_copix, "treasure_map": p_treasure_map,
             "skull_cove": p_skull_cove, "broadside": p_broadside, "sea_lord": p_sea_lord}


def paintings(preview=None):
    out = os.path.join(A, "textures", "painting")
    os.makedirs(out, exist_ok=True)
    imgs = {}
    for name, fn in PAINTINGS.items():
        img = fn().convert("RGB")
        img.save(os.path.join(out, name + ".png"))
        imgs[name] = img
    # the painting item may hang them too
    w(os.path.join(D, "tags", "painting_variant", "placeable.json"), {"replace": False, "values": [M + n for n in PAINTINGS]})
    w(os.path.join(ROOT, "data", "minecraft", "tags", "painting_variant", "placeable.json"), {"replace": False, "values": [M + n for n in PAINTINGS]})
    if preview:
        sheet = Image.new("RGB", (900, 420), (40, 40, 44))
        x, y = 10, 10
        for name, img in imgs.items():
            big = img.resize((img.width * 2, img.height * 2), Image.NEAREST)
            if x + big.width > 890:
                x, y = 10, y + 200
            sheet.paste(big, (x, y))
            x += big.width + 10
        sheet.save(preview)


# ------------------------------------------------------------------ worldgen
def worldgen():
    w(os.path.join(D, "worldgen", "structure", "tortuga.json"), {"type": M + "tortuga", "biomes": "#" + M + "has_tortuga", "step": "surface_structures",
                                                                  "spawn_overrides": {}, "terrain_adaptation": "none"})
    # rare: about as rare as a woodland mansion
    w(os.path.join(D, "worldgen", "structure_set", "tortugas.json"), {"structures": [{"structure": M + "tortuga", "weight": 1}],
                                                                       "placement": {"type": "minecraft:random_spread", "spacing": 88, "separation": 36,
                                                                                     "salt": 1407992311}})
    w(os.path.join(D, "tags", "worldgen", "biome", "has_tortuga.json"), {"replace": False, "values": [
        "minecraft:ocean", "minecraft:deep_ocean", "minecraft:warm_ocean", "minecraft:lukewarm_ocean", "minecraft:deep_lukewarm_ocean"]})
    w(os.path.join(D, "tags", "worldgen", "structure", "tortuga.json"), {"replace": False, "values": [M + "tortuga"]})


if __name__ == "__main__":
    blocks()
    paintings("/tmp/paintings.png" if "--preview" in sys.argv else None)
    worldgen()
    print("tortuga assets ok")
