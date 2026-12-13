"""v2.27.0 - pixel textures (16x16) of the Scarlet Sea's glowing life and of the remains on the scarlet wastes."""
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "behemothmoon", "textures", "block")
rnd = random.Random(2271)


def img():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def put(im, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        im.putpixel((x, y), c)


# ---- corail de braise: branching coral, dark red stems, glowing ember tips
im = img()
STEM = [(92, 14, 14, 255), (128, 24, 20, 255), (160, 34, 24, 255)]
TIP = [(255, 120, 50, 255), (255, 176, 80, 255), (255, 222, 140, 255)]


def branch(x, y, dx, n, depth):
    for i in range(n):
        put(im, x, y, STEM[min(2, depth)])
        y -= 1
        if rnd.random() < 0.35:
            x += dx
    put(im, x, y, TIP[1])
    put(im, x, y - 1, TIP[2] if rnd.random() < 0.6 else TIP[0])
    return x, y


branch(7, 15, 0, 5, 0)
branch(8, 15, 0, 4, 0)
for (sx, sy, dx, n) in [(7, 11, -1, 6), (8, 12, 1, 6), (6, 9, -1, 4), (9, 9, 1, 5), (7, 8, 0, 5), (5, 12, -1, 3), (10, 12, 1, 3)]:
    branch(sx, sy, dx, n, 1 + (n < 5))
im.save(os.path.join(ROOT, "corail_de_braise.png"))

# ---- anemone de braise: a squat foot, arms curling up, burning tips
im = img()
for x in range(5, 11):
    for y in range(12, 16):
        put(im, x, y, (110 + rnd.randint(0, 30), 18, 22, 255))
for k in range(9):
    x = 3 + k * 1.25
    h = rnd.randint(6, 10)
    cx = x
    for i in range(h):
        y = 12 - i
        cx += (x - 8) * 0.06
        put(im, int(round(cx)), y, (180 + i * 6, 40 + i * 6, 40, 255))
    put(im, int(round(cx)), 12 - h, TIP[2])
    put(im, int(round(cx)), 13 - h, TIP[1])
im.save(os.path.join(ROOT, "anemone_de_braise.png"))

# ---- roche de braise: dark volcanic rock split by glowing seams
im = Image.new("RGBA", (16, 16))
for x in range(16):
    for y in range(16):
        v = rnd.randint(0, 14)
        im.putpixel((x, y), (34 + v, 26 + v // 2, 26 + v // 2, 255))
x, y = rnd.randint(0, 15), 0
for path in range(3):
    x, y = rnd.randint(1, 14), 0 if path != 1 else rnd.randint(0, 15)
    horiz = path == 1
    for i in range(20):
        put(im, x, y, (255, 90 + rnd.randint(0, 60), 30, 255))
        if rnd.random() < 0.5:
            put(im, x + (1 if horiz else 0), y + (0 if horiz else 1), (200, 50, 20, 255))
        if horiz:
            x = (x + 1) % 16
            y = max(0, min(15, y + rnd.choice((-1, 0, 0, 1))))
        else:
            y += 1
            x = max(0, min(15, x + rnd.choice((-1, 0, 0, 1))))
        if y > 15:
            break
for i in range(5):
    put(im, rnd.randint(0, 15), rnd.randint(0, 15), (255, 210, 120, 255))
im.save(os.path.join(ROOT, "roche_de_braise.png"))

# ---- the remains: weathered bone, dried flesh
im = Image.new("RGBA", (16, 16))
for x in range(16):
    for y in range(16):
        v = rnd.randint(0, 22)
        im.putpixel((x, y), (206 + v // 2, 196 + v // 2, 168 + v // 3, 255))
for i in range(14):
    put(im, rnd.randint(0, 15), rnd.randint(0, 15), (160, 148, 120, 255))
for x in range(16):
    put(im, x, rnd.choice((4, 11)), (176, 164, 136, 255))
im.save(os.path.join(ROOT, "os_blanchi.png"))
im = Image.new("RGBA", (16, 16))
for x in range(16):
    for y in range(16):
        v = rnd.randint(0, 30)
        im.putpixel((x, y), (86 + v, 26 + v // 3, 22 + v // 4, 255))
for i in range(20):
    put(im, rnd.randint(0, 15), rnd.randint(0, 15), (52, 14, 12, 255))
for i in range(10):
    put(im, rnd.randint(0, 15), rnd.randint(0, 15), (150, 60, 44, 255))
im.save(os.path.join(ROOT, "chair_sechee.png"))
print("drawn")
