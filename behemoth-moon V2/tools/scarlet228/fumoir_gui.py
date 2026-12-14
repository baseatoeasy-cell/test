"""v2.28.0 - the Fumoir ecarlate's screen (256x256 sheet, panel 176x166): five hooks in a row over their five outputs,
the fuel under its flame, the salt; sprites of the burning flame and of the arrows at (176, 0)."""
import os
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "behemothmoon", "textures", "gui", "fumoir.png")
im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
d = ImageDraw.Draw(im)
W, H = 176, 166
BG, LIGHT, DARK, EDGE = (198, 198, 198, 255), (255, 255, 255, 255), (85, 85, 85, 255), (0, 0, 0, 255)
d.rectangle([0, 0, W - 1, H - 1], fill=BG)
# the game's rounded bevelled frame
d.line([(1, 0), (W - 4, 0)], fill=EDGE); d.line([(0, 1), (0, H - 4)], fill=EDGE)
d.line([(W - 1, 3), (W - 1, H - 2)], fill=EDGE); d.line([(3, H - 1), (W - 2, H - 1)], fill=EDGE)
d.line([(1, 1), (W - 4, 1)], fill=LIGHT); d.line([(1, 1), (1, H - 4)], fill=LIGHT); d.line([(2, 2), (W - 5, 2)], fill=LIGHT); d.line([(2, 2), (2, H - 5)], fill=LIGHT)
d.line([(W - 2, 3), (W - 2, H - 2)], fill=DARK); d.line([(3, H - 2), (W - 2, H - 2)], fill=DARK)
d.line([(W - 3, 4), (W - 3, H - 3)], fill=DARK); d.line([(4, H - 3), (W - 3, H - 3)], fill=DARK)
for c in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1), (W - 2, 0), (W - 3, 0), (W - 1, 1), (W - 1, 2), (0, H - 2), (0, H - 3), (1, H - 1), (2, H - 1)):
    im.putpixel(c, (0, 0, 0, 0))


def slot(x, y):
    d.rectangle([x, y, x + 17, y + 17], fill=(139, 139, 139, 255))
    d.line([(x, y), (x + 16, y)], fill=(55, 55, 55, 255)); d.line([(x, y), (x, y + 16)], fill=(55, 55, 55, 255))
    d.line([(x + 1, y + 17), (x + 17, y + 17)], fill=LIGHT); d.line([(x + 17, y + 1), (x + 17, y + 17)], fill=LIGHT)


for i in range(5):
    slot(43 + i * 18, 16)
    slot(43 + i * 18, 52)
    # the empty arrow between them (grey, pointing down)
    x = 43 + i * 18 + 5
    for k in range(10):
        w = 3 if k < 6 else 3 - (k - 6) * 2 + 4
        if k < 6:
            d.line([(x + 2, 36 + k), (x + 5, 36 + k)], fill=(139, 139, 139, 255))
        else:
            half = 4 - (k - 6)
            d.line([(x + 3.5 - half, 36 + k), (x + 3.5 + half, 36 + k)], fill=(139, 139, 139, 255))
slot(16, 52)
slot(142, 52)
# the empty flame over the fuel
FLAME = ["......##......", ".....####.....", ".....####.....", "....######....", "...#######....", "...########...", "..##########..",
         "..##########..", ".############.", ".############.", ".############.", "..##########..", "...########...", "....######...."]
for y, row in enumerate(FLAME):
    for x, ch in enumerate(row):
        if ch == "#":
            im.putpixel((18 + x, 36 + y), (139, 139, 139, 255))
            im.putpixel((176 + x, y), (255, 120 + y * 8, 30, 255) if y > 3 else (255, 230, 120, 255))
# the filled arrow sprite at (176, 16), 8x10
for k in range(10):
    if k < 6:
        for x in range(2, 6):
            im.putpixel((176 + x, 16 + k), (255, 255, 255, 255))
    else:
        half = 4 - (k - 6)
        for x in range(int(3.5 - half + 0.5), int(3.5 + half + 0.5)):
            if 0 <= x < 8:
                im.putpixel((176 + x, 16 + k), (255, 255, 255, 255))
# a faint salt pile in the salt slot, a faint hook over the inputs
for x, y in ((147, 64), (148, 63), (149, 63), (150, 62), (151, 63), (152, 63), (153, 64), (149, 64), (150, 64), (151, 64), (148, 64), (152, 64)):
    im.putpixel((x, y), (160, 160, 160, 255))
# player inventory
for r in range(3):
    for c in range(9):
        slot(7 + c * 18, 83 + r * 18)
for c in range(9):
    slot(7 + c * 18, 141)
im.save(OUT)
im.crop((0, 0, 176, 166)).resize((352, 332), Image.NEAREST).save("/tmp/fumoir_gui.png")
