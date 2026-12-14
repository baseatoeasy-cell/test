"""v2.28.0 - the ember rock, redrawn (Alexandre 14/12: too close to the scarlet magma): a cool grey pumice, porous,
with a few embers glowing inside its pores and breathing (4 frames), no red and no cracks."""
import json, math, os, random
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "behemothmoon", "textures", "block")
rnd = random.Random(2281)
N = 4
base = Image.new("RGBA", (16, 16))
for x in range(16):
    for y in range(16):
        v = rnd.randint(0, 18) + (8 if (x * 7 + y * 3) % 11 == 0 else 0)
        base.putpixel((x, y), (78 + v, 80 + v, 88 + v, 255))
# soft darker blotches
for _ in range(7):
    cx, cy = rnd.randint(0, 15), rnd.randint(0, 15)
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            x, y = (cx + dx) % 16, (cy + dy) % 16
            r, g, b, a = base.getpixel((x, y))
            base.putpixel((x, y), (r - 12, g - 12, b - 10, 255))
# pores: dark holes with a light lip above
pores = []
while len(pores) < 11:
    x, y = rnd.randint(0, 14), rnd.randint(1, 14)
    if all(abs(x - px) > 2 or abs(y - py) > 2 for px, py, _ in pores):
        pores.append((x, y, rnd.random() < 0.5))
embers = pores[:5]
for x, y, _ in pores:
    base.putpixel((x, y), (30, 30, 36, 255))
    base.putpixel((x + 1, y), (40, 40, 46, 255))
    base.putpixel((x, y - 1), (118, 120, 128, 255))
frames = Image.new("RGBA", (16, 16 * N))
for f in range(N):
    im = base.copy()
    for i, (x, y, _) in enumerate(embers):
        k = 0.6 + 0.4 * math.sin((f / N + i * 0.37) * 2 * math.pi)
        core = (255, int(160 + 70 * k), int(60 + 80 * k), 255)
        rim = (int(210 + 40 * k), int(80 + 50 * k), 28, 255)
        im.putpixel((x, y), core)
        im.putpixel((x + 1, y), core)
        im.putpixel((x, y + 1), rim)
        im.putpixel((x + 1, y + 1), rim)
        im.putpixel((x, y - 1), (int(150 * k + 60), int(90 * k + 40), 40, 255))
    frames.paste(im, (0, 16 * f))
frames.save(os.path.join(ROOT, "roche_de_braise.png"))
json.dump({"animation": {"frametime": 10, "interpolate": True}}, open(os.path.join(ROOT, "roche_de_braise.png.mcmeta"), "w"), indent=2)
Image.open(os.path.join(ROOT, "roche_de_braise.png")).crop((0, 0, 16, 16)).resize((128, 128), Image.NEAREST).save("/tmp/roche.png")
