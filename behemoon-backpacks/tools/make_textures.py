"""Recolours Sophisticated Backpacks textures into Enderite / Behemoth versions.
Usage: python3 tools/make_textures.py <path to sophisticatedbackpacks jar>  (run from the project root)"""
import io, sys, zipfile
from PIL import Image

jar = zipfile.ZipFile(sys.argv[1])
SRC = "assets/sophisticatedbackpacks/textures/"
OUT = "src/main/resources/assets/behemoon_backpacks/textures/"

PALETTES = {
    "enderite": [(6, 26, 24), (16, 62, 55), (27, 100, 88), (60, 170, 150), (150, 245, 220)],
    "behemoth": [(24, 8, 30), (66, 28, 82), (112, 56, 140), (190, 92, 200), (255, 170, 225)],
    # 1.1.0: sampled from Behemoth Moon's ingots and blocks
    "lunar_silver": [(23, 18, 39), (80, 75, 106), (141, 136, 168), (194, 185, 209), (250, 246, 255)],
    "sanguinite": [(25, 4, 6), (76, 14, 20), (128, 28, 34), (190, 66, 60), (255, 170, 120)],
    "selenite": [(24, 60, 58), (76, 142, 132), (130, 200, 182), (185, 235, 220), (240, 255, 250)],
    "heliorite": [(30, 27, 34), (92, 66, 34), (170, 130, 74), (228, 200, 146), (255, 252, 232)],
}
VESH = [(14, 10, 14), (44, 20, 22), (104, 30, 18), (214, 92, 26), (255, 214, 120)]  # 1.2.0: basalt and embers (from the Heliorite one: tools/vesh.py)


def ramp(pal, t):
    t = max(0.0, min(1.0, t)) * (len(pal) - 1)
    i = min(int(t), len(pal) - 2)
    f = t - i
    a, b = pal[i], pal[i + 1]
    return tuple(round(a[k] + (b[k] - a[k]) * f) for k in range(3))

def recolor(name, pal, lo=None, hi=None):
    im = Image.open(io.BytesIO(jar.read(SRC + name))).convert("RGBA")
    px = im.load()
    lums = [0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2] for p in (px[x, y] for y in range(im.height) for x in range(im.width)) if p[3] > 0]
    lo = min(lums) if lo is None else lo
    hi = max(lums) if hi is None else hi
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            l = 0.299 * r + 0.587 * g + 0.114 * b
            px[x, y] = ramp(pal, (l - lo) / max(1.0, hi - lo)) + (a,)
    return im

for tier, pal in PALETTES.items():
    recolor("block/netherite_clips.png", pal, lo=0, hi=170).save(OUT + f"block/{tier}_clips.png")
    if tier in ("enderite", "behemoth"):
        recolor("item/stack_upgrade_tier_4.png", pal).save(OUT + f"item/stack_upgrade_{tier}_tier.png")
print("ok")
