import sys
"""v2.28.0 - the Fumoir ecarlate after Alexandre's illustration (14/12): a cabinet of wine-red planks in a dark iron
frame with copper corners, hinges and handle, a copper-capped chimney, a stone firebox whose grate glows; inside, a
rail with five hooks over a grill. The door, the meats and the glow are drawn by its renderer (FumoirRenderer); the
block model holds the rest; the item model holds the whole, door shut."""
import json, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
R = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon")
T = os.path.join(R, "textures", "block")
M = os.path.join(R, "models", "block")
I = os.path.join(R, "models", "item")
rnd = random.Random(2284)
sys.path.insert(0, HERE)
from workshops import jitter, fill, box  # noqa: E402


def save(im, name):
    im.save(os.path.join(T, name + ".png"))


# wine-red planks, laid horizontally, dark seams every 4 px, end-joints offset
im = Image.new("RGBA", (16, 16))
for y in range(16):
    plank = y // 4
    base = [(122, 30, 34), (112, 26, 30), (128, 34, 36), (116, 28, 32)][plank]
    joint = (plank * 5 + 3) % 16
    for x in range(16):
        c = jitter(base, 6)
        if (x + y * 3) % 7 == 0:
            c = jitter((base[0] + 18, base[1] + 6, base[2] + 6), 3)
        if y % 4 == 3:
            c = jitter((56, 14, 18), 3)
        if y % 4 == 0:
            c = jitter((150, 46, 46), 4)
        im.putpixel((x, y), c)
save(im, "fumoir_planches")
# dark iron: frame bars, a light top edge, rivets
im = fill((50, 46, 52), 3)
for i in range(16):
    im.putpixel((i, 0), (84, 80, 88, 255))
    im.putpixel((0, i), (76, 72, 80, 255))
    im.putpixel((i, 15), (28, 26, 30, 255))
    im.putpixel((15, i), (30, 28, 34, 255))
save(im, "fumoir_fer")
# copper: warm orange-brown, a bright edge, a dark bevel
im = fill((176, 96, 58), 6)
for i in range(16):
    im.putpixel((i, 0), (232, 150, 98, 255))
    im.putpixel((0, i), (214, 132, 84, 255))
    im.putpixel((i, 15), (110, 56, 32, 255))
    im.putpixel((15, i), (120, 60, 36, 255))
for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
    im.putpixel((x, y), (250, 196, 140, 255))
save(im, "fumoir_cuivre")
# dark stone bricks of the firebox
im = fill((58, 52, 56), 4)
for y in range(16):
    for x in range(16):
        off = 4 if (y // 4) % 2 else 0
        if y % 4 == 3 or (x + off) % 8 == 7:
            im.putpixel((x, y), jitter((30, 26, 30), 2))
        elif y % 4 == 0:
            im.putpixel((x, y), jitter((78, 72, 76), 3))
save(im, "fumoir_pierre")
# the grate: iron bars over the embers (unlit: dark coal; lit: glowing)
for name, ember in (("fumoir_grille", ((40, 34, 34), (64, 50, 46))), ("fumoir_grille_allumee", ((255, 140, 40), (255, 210, 90)))):
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if x % 4 in (0, 3) and False:
                pass
            if x % 4 == 0:
                c = jitter((36, 32, 36), 2)
            else:
                hot = rnd.random() < 0.35
                c = jitter(ember[1] if hot else ember[0], 10)
                if name.endswith("allumee") and not hot:
                    c = jitter((200, 60, 24), 14)
            im.putpixel((x, y), c)
    save(im, name)
# soot inside
save(fill((30, 24, 26), 4), "fumoir_suie")
# the grill under the hooks
im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for y in range(16):
    for x in range(16):
        if x % 3 == 0 or y in (0, 15):
            im.putpixel((x, y), jitter((70, 64, 70), 4))
save(im, "fumoir_grill")

F = "#fer"
P = "#planches"
C = "#cuivre"
S = "#pierre"
tex = {"planches": "behemothmoon:block/fumoir_planches", "fer": "behemothmoon:block/fumoir_fer", "cuivre": "behemothmoon:block/fumoir_cuivre",
       "pierre": "behemothmoon:block/fumoir_pierre", "suie": "behemothmoon:block/fumoir_suie", "grill": "behemothmoon:block/fumoir_grill",
       "particle": "behemothmoon:block/fumoir_planches"}

body = [
    # the firebox: a plinth and a stone box, its grate in front
    box([0, 0, 0], [16, 1, 16], S), box([1, 1, 1], [15, 4, 15], S),
    # the cabinet: back, sides, floor, roof
    box([1.5, 4, 13.5], [14.5, 15, 15], P), box([1.5, 4, 1], [2.5, 15, 13.5], P), box([13.5, 4, 1], [14.5, 15, 13.5], P),
    box([2.5, 4, 1.5], [13.5, 4.5, 13.5], "#suie"),
    box([1, 15, 0.5], [15, 16.5, 15.5], P),
    # the iron frame: four posts, the roof's rim, the band over the firebox
    box([0.5, 4, 0.5], [2, 16, 2], F), box([14, 4, 0.5], [15.5, 16, 2], F), box([0.5, 4, 14], [2, 16, 15.5], F), box([14, 4, 14], [15.5, 16, 15.5], F),
    box([0.5, 16.5, 0.5], [15.5, 17, 2], F), box([0.5, 16.5, 14], [15.5, 17, 15.5], F),
    box([0.5, 16.5, 2], [2, 17, 14], F), box([14, 16.5, 2], [15.5, 17, 14], F), box([0.5, 3.5, 0.5], [15.5, 4.5, 15.5], F),
    # copper corners
    box([0, 15.5, 0], [2.5, 17.5, 2.5], C), box([13.5, 15.5, 0], [16, 17.5, 2.5], C), box([0, 15.5, 13.5], [2.5, 17.5, 16], C), box([13.5, 15.5, 13.5], [16, 17.5, 16], C),
    box([0, 0, 0], [2.5, 2, 2.5], C), box([13.5, 0, 0], [16, 2, 2.5], C), box([0, 0, 13.5], [2.5, 2, 16], C), box([13.5, 0, 13.5], [16, 2, 16], C),
    # the chimney, copper-capped
    box([6, 17, 8], [10, 20.5, 12], F), box([5.5, 20.5, 7.5], [10.5, 21.5, 12.5], C),
    # inside: the rail of the hooks and the grill
    box([2.5, 13.2, 7], [13.5, 13.8, 7.6], F), box([2.5, 6, 2.5], [13.5, 6.4, 13.5], "#grill"),
]
grate = []
for x0 in (3.5, 7, 10.5):
    g = box([x0, 1.4, 0.95], [x0 + 2, 3.4, 1], "#grille")
    for d in list(g["faces"]):
        if d != "north":
            g["faces"].pop(d)
    grate.append(g)


sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "preview"))
from modelfix import clean  # noqa: E402


def model(name, elements, extra_tex):
    t = dict(tex)
    t.update(extra_tex)
    json.dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": t, "elements": elements}, open(os.path.join(M, name + ".json"), "w"), indent=2)


DOOR = [box([2, 4.5, 0.5], [14, 15, 1.5], P),
        box([2, 4.5, 0.3], [14, 5.5, 1.6], F), box([2, 14, 0.3], [14, 15, 1.6], F),
        box([2, 5.5, 0.3], [3, 14, 1.6], F), box([13, 5.5, 0.3], [14, 14, 1.6], F),
        box([12.5, 6, 0], [14.2, 8, 0.5], C), box([12.5, 11.5, 0], [14.2, 13.5, 0.5], C),
        box([3.5, 8.5, -0.6], [4.5, 11.5, 0.3], C), box([3.5, 8.5, -0.9], [5.5, 9.3, -0.3], C)]
clean(body + grate + DOOR, keep=range(len(body)))  # v2.30.0: no two faces on one plane any more (Alexandre's screenshot)
model("fumoir_de_campagne_eteint", body + grate, {"grille": "behemothmoon:block/fumoir_grille"})
lit = json.loads(json.dumps(grate))
for g in lit:
    g["faces"]["north"]["forge_data"] = {"block_light": 15, "sky_light": 15}  # glows (Forge's per-face light)
model("fumoir_de_campagne_allume", body + lit, {"grille": "behemothmoon:block/fumoir_grille_allumee"})

# the door (hinged at x 14, in front of the cabinet): planks in an iron frame, copper hinges and handle
door = DOOR
model("fumoir_porte", door, {})
# a hook (hangs from the rail at y 13.2; the meat hangs below it)
hook = [box([7.7, 11.6, 7.05], [8.3, 13.2, 7.55], F), box([7.4, 11.2, 7.05], [8.6, 11.7, 7.55], F)]
model("fumoir_crochet", hook, {})
json.dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": dict(tex, grille="behemothmoon:block/fumoir_grille"), "elements": body + grate + door},
          open(os.path.join(I, "fumoir_de_campagne.json"), "w"), indent=2)
json.dump({"parent": "minecraft:block/block", "textures": dict(tex, grille="behemothmoon:block/fumoir_grille"), "elements": body + grate + door},
          open(os.path.join(M, "fumoir_ferme_apercu.json"), "w"), indent=2)
print("fumoir drawn")
