"""Overview per theme: full armor (3 views) + the four weapons. python3 preview_final.py OUT_DIR"""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
import geokit as gk
import armor
import weapons
from materials import MATERIALS

out = sys.argv[1]
BG = (24, 22, 30)
try:
    FONT = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 26)
    SMALL = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 18)
except OSError:
    FONT = SMALL = ImageFont.load_default()
TITLES = {"enderite": "Lunar Dynasty — set de samouraï en Enderite",
          "behemoth": "Lunar Dynasty — set de samouraï de Béhémoth"}
NAMES = {"katana": "katana", "wakizashi": "wakizashi", "naginata": "naginata", "odachi": "odachi"}

for theme in ("enderite", "behemoth"):
    roots = armor.build(theme)
    tex, glow, _ = gk.paint(roots, MATERIALS, 128, uv_round="ceil")
    frames = []
    for (yaw, pitch, night), label in (((-30, 10, False), "avant"), ((150, 10, False), "arrière"), ((-30, 10, True), "de nuit")):
        sc = gk.Scene()
        gk.mannequin(sc, legs=True)
        sc.add_model(roots, tex, glow)
        im = sc.render(size=(380, 600), scale=12.5, yaw=yaw, pitch=pitch, center=(0, 18, 0), night=night)
        ImageDraw.Draw(im).text((12, 572), label, font=SMALL, fill=(170, 165, 185))
        frames.append(im)
    wframes = []
    for kind, fn in weapons.WEAPONS.items():
        root = fn(theme)
        wt, wg, _ = gk.paint([root], MATERIALS, 64)
        ys = [c.origin[1] for b, _ in root.walk() for c in b.cubes] + [c.origin[1] + c.size[1] for b, _ in root.walk() for c in b.cubes]
        lo, hi = min(ys), max(ys)
        sc = gk.Scene()
        sc.add_model([root], wt, wg)
        # same scale for every weapon so their lengths compare
        im = sc.render(size=(150, 600), scale=7.0, yaw=-25, pitch=8, center=(0, (lo + hi) / 2, 0))
        ImageDraw.Draw(im).text((10, 572), NAMES[kind], font=SMALL, fill=(170, 165, 185))
        wframes.append(im)
    W = sum(f.width for f in frames) + sum(f.width for f in wframes) + 4 * (len(frames) + len(wframes) - 1)
    canvas = Image.new("RGB", (W, 600 + 56), BG)
    d = ImageDraw.Draw(canvas)
    d.text((18, 14), TITLES[theme], font=FONT, fill=(230, 226, 240))
    x = 0
    for f in frames + wframes:
        canvas.paste(f, (x, 56))
        x += f.width + 4
    canvas.save(f"{out}/lunar_dynasty_{theme}.png")
    print(canvas.size)
