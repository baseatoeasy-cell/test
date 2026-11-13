"""Generates the Reinforcer block and GUI textures (run from the project root)."""
import random
from PIL import Image, ImageDraw

OUT = "src/main/resources/assets/renforceur/textures/"
rnd = random.Random(42)

def noise_fill(img, base, spread):
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            d = rnd.randint(-spread, spread)
            px[x, y] = tuple(max(0, min(255, c + d)) for c in base) + (255,)

DARK = (52, 44, 52)
GOLD = (214, 170, 72)
GOLD_D = (150, 110, 40)
VIOLET = (176, 92, 255)
VIOLET_L = (226, 180, 255)

# side
side = Image.new("RGBA", (16, 16)); noise_fill(side, DARK, 7)
d = ImageDraw.Draw(side)
d.rectangle([0, 0, 15, 1], fill=GOLD); d.line([0, 1, 15, 1], fill=GOLD_D)
d.rectangle([0, 14, 15, 15], fill=GOLD_D)
for x in (0, 15):
    d.line([x, 2, x, 13], fill=(34, 28, 34))
# glowing rune
for p in [(7, 4), (8, 4), (6, 5), (9, 5), (5, 6), (10, 6), (5, 7), (10, 7), (6, 8), (9, 8), (7, 9), (8, 9)]:
    side.putpixel(p, VIOLET + (255,))
for p in [(7, 6), (8, 6), (7, 7), (8, 7)]:
    side.putpixel(p, VIOLET_L + (255,))
for p in [(7, 10), (8, 10), (7, 11), (8, 11), (7, 12), (8, 12)]:
    side.putpixel(p, (120, 60, 180, 255))
side.save(OUT + "block/reinforcer_side.png")

# top: anvil-like plate with a glowing diamond
top = Image.new("RGBA", (16, 16)); noise_fill(top, (70, 62, 72), 6)
d = ImageDraw.Draw(top)
d.rectangle([0, 0, 15, 15], outline=GOLD)
d.rectangle([1, 1, 14, 14], outline=GOLD_D)
diamond = [(7, 3), (8, 3), (6, 4), (9, 4), (5, 5), (10, 5), (4, 6), (11, 6), (4, 7), (11, 7), (4, 8), (11, 8), (4, 9), (11, 9),
           (5, 10), (10, 10), (6, 11), (9, 11), (7, 12), (8, 12)]
for p in diamond:
    top.putpixel(p, VIOLET + (255,))
for y in range(4, 12):
    for x in range(4, 12):
        if abs(x - 7.5) + abs(y - 7.5) < 3.2:
            top.putpixel((x, y), VIOLET_L + (255,))
top.save(OUT + "block/reinforcer_top.png")

bottom = Image.new("RGBA", (16, 16)); noise_fill(bottom, (40, 34, 40), 5)
ImageDraw.Draw(bottom).rectangle([0, 0, 15, 15], outline=GOLD_D)
bottom.save(OUT + "block/reinforcer_bottom.png")

# GUI (176x166 inside a 256x256 sheet)
W, H = 176, 166
gui = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
g = ImageDraw.Draw(gui)
g.rectangle([0, 0, W - 1, H - 1], fill=(198, 198, 198, 255))
g.line([1, 0, W - 2, 0], fill=(0, 0, 0)); g.line([0, 1, 0, H - 2], fill=(0, 0, 0))
g.line([W - 1, 1, W - 1, H - 2], fill=(0, 0, 0)); g.line([1, H - 1, W - 2, H - 1], fill=(0, 0, 0))
g.line([1, 1, W - 3, 1], fill=(255, 255, 255)); g.line([1, 1, 1, H - 3], fill=(255, 255, 255))
g.line([2, H - 2, W - 2, H - 2], fill=(85, 85, 85)); g.line([W - 2, 2, W - 2, H - 2], fill=(85, 85, 85))
for c in [(0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)]:
    gui.putpixel(c, (0, 0, 0, 0))

def slot(x, y, accent=None):
    # x, y = item position; the frame is 18x18 around it
    g.rectangle([x - 1, y - 1, x + 16, y + 16], fill=(139, 139, 139))
    g.line([x - 1, y - 1, x + 15, y - 1], fill=(55, 55, 55)); g.line([x - 1, y - 1, x - 1, y + 15], fill=(55, 55, 55))
    g.line([x, y + 16, x + 16, y + 16], fill=(255, 255, 255)); g.line([x + 16, y, x + 16, y + 16], fill=(255, 255, 255))
    if accent:
        g.rectangle([x - 2, y - 2, x + 17, y + 17], outline=accent)

slot(26, 35, accent=(140, 70, 200))
slot(62, 35); slot(80, 35)
# "+" between the item and the cost
g.rectangle([48, 42, 56, 43], fill=(85, 85, 85)); g.rectangle([51, 39, 53, 47], fill=(85, 85, 85))
# decorative violet line under the title area
g.line([8, 30, 168, 30], fill=(150, 120, 170))
for row in range(3):
    for col in range(9):
        slot(8 + col * 18, 84 + row * 18)
for col in range(9):
    slot(8 + col * 18, 142)
gui.save(OUT + "gui/reinforcer.png")
print("textures written")
