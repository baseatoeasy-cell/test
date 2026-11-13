"""Generates the Reinforcer textures (run from the project root): base block, animated emissive
overlays (runes, magic circle), the floating crystal, and the GUI."""
import json
import math
import random
from PIL import Image, ImageDraw

OUT = "src/main/resources/assets/renforceur/textures/"
rnd = random.Random(42)
FRAMES = 16

DARK = (38, 28, 46)
GOLD = (222, 176, 70)
GOLD_D = (150, 106, 38)
GOLD_L = (255, 226, 140)


def clamp(v):
    return max(0, min(255, int(v)))


def noise_fill(img, base, spread, speckle=None):
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            d = rnd.randint(-spread, spread)
            c = tuple(clamp(c + d) for c in base)
            if speckle and rnd.random() < 0.05:
                c = speckle
            px[x, y] = c + (255,)


def lerp(a, b, f):
    return tuple(clamp(a[i] + (b[i] - a[i]) * f) for i in range(3))


def animated(name, frame_fn, frametime=2):
    strip = Image.new("RGBA", (16, 16 * FRAMES), (0, 0, 0, 0))
    for f in range(FRAMES):
        strip.paste(frame_fn(f), (0, 16 * f))
    strip.save(OUT + name + ".png")
    with open(OUT + name + ".png.mcmeta", "w") as fh:
        json.dump({"animation": {"frametime": frametime, "interpolate": True}}, fh)


# ---------------------------------------------------------------- base block
side = Image.new("RGBA", (16, 16)); noise_fill(side, DARK, 6, speckle=(90, 40, 140))
d = ImageDraw.Draw(side)
d.rectangle([0, 0, 15, 1], fill=GOLD); d.line([0, 0, 15, 0], fill=GOLD_L); d.line([0, 2, 15, 2], fill=GOLD_D)
d.rectangle([0, 14, 15, 15], fill=GOLD_D); d.line([0, 13, 15, 13], fill=GOLD)
for x in (0, 15):
    d.line([x, 3, x, 12], fill=(24, 16, 30))
for p in [(1, 3), (14, 3), (1, 12), (14, 12)]:
    side.putpixel(p, GOLD + (255,))
side.save(OUT + "block/reinforcer_side.png")

top = Image.new("RGBA", (16, 16)); noise_fill(top, (56, 44, 64), 5)
d = ImageDraw.Draw(top)
d.rectangle([0, 0, 15, 15], outline=GOLD); d.rectangle([1, 1, 14, 14], outline=GOLD_D)
top.save(OUT + "block/reinforcer_top.png")

bottom = Image.new("RGBA", (16, 16)); noise_fill(bottom, (30, 22, 36), 4)
ImageDraw.Draw(bottom).rectangle([0, 0, 15, 15], outline=GOLD_D)
bottom.save(OUT + "block/reinforcer_bottom.png")

# ---------------------------------------------------------------- emissive overlays
RUNE = [(7, 4), (8, 4), (6, 5), (9, 5), (5, 6), (10, 6), (5, 7), (10, 7), (6, 8), (9, 8), (7, 9), (8, 9),
        (7, 10), (8, 10), (6, 11), (9, 11), (5, 11), (10, 11)]
RUNE_CORE = [(7, 6), (8, 6), (7, 7), (8, 7)]
SIDE_GLYPHS = [(3, 5), (3, 7), (3, 9), (12, 5), (12, 7), (12, 9), (2, 6), (13, 8)]
VIOLET, PINK, WHITE = (150, 70, 255), (255, 120, 230), (255, 235, 255)


def glow_side(f):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    phase = f / FRAMES * 2 * math.pi
    pulse = 0.5 + 0.5 * math.sin(phase)
    col = lerp(VIOLET, PINK, pulse)
    for p in RUNE:
        img.putpixel(p, col + (255,))
    for p in RUNE_CORE:
        img.putpixel(p, lerp(col, WHITE, 0.4 + 0.6 * pulse) + (255,))
    for i, p in enumerate(SIDE_GLYPHS):
        a = 0.5 + 0.5 * math.sin(phase + i * 0.8)
        if a > 0.35:
            img.putpixel(p, lerp(VIOLET, PINK, a) + (clamp(255 * a),))
    # energy running along the gold trim
    for k in range(3):
        x = (f + k * 5) % 16
        img.putpixel((x, 1), lerp(GOLD_L, WHITE, 0.5) + (230,))
        img.putpixel((15 - x, 14), GOLD_L + (200,))
    return img


def glow_top(f):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    ang0 = f / FRAMES * 2 * math.pi
    ring = []
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if 5.0 <= r < 6.1:
                ring.append((x, y))
    for (x, y) in ring:
        a = math.atan2(y - 7.5, x - 7.5)
        light = 0.5 + 0.5 * math.cos(a * 3 - ang0)
        img.putpixel((x, y), lerp(VIOLET, PINK, light) + (clamp(110 + 145 * light),))
    pulse = 0.5 + 0.5 * math.sin(ang0 * 2)
    for y in range(16):
        for x in range(16):
            dd = abs(x - 7.5) + abs(y - 7.5)
            if dd < 3.2:
                img.putpixel((x, y), lerp(PINK, WHITE, pulse * (1 - dd / 3.2)) + (255,))
            elif 3.2 <= dd < 4.2:
                img.putpixel((x, y), VIOLET + (clamp(160 + 95 * pulse),))
    return img


animated("block/reinforcer_glow_side", glow_side)
animated("block/reinforcer_glow_top", glow_top)


# ---------------------------------------------------------------- floating crystal
def crystal(f):
    img = Image.new("RGBA", (16, 16))
    shift = f / FRAMES
    for y in range(16):
        for x in range(16):
            facet = ((x // 4) + (y // 4)) % 2
            band = 0.5 + 0.5 * math.sin(((x + y) / 16.0 - shift) * 2 * math.pi)
            base = lerp((120, 40, 200), (230, 110, 255), 0.35 * facet + 0.5 * band)
            if band > 0.92:
                base = lerp(base, WHITE, 0.7)
            if x in (0, 15) or y in (0, 15):
                base = lerp(base, (70, 20, 120), 0.6)
            img.putpixel((x, y), base + (255,))
    return img


animated("block/reinforcer_crystal", crystal)

# ---------------------------------------------------------------- GUI (176x166 inside 256x256)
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
    g.rectangle([x - 1, y - 1, x + 16, y + 16], fill=(139, 139, 139))
    g.line([x - 1, y - 1, x + 15, y - 1], fill=(55, 55, 55)); g.line([x - 1, y - 1, x - 1, y + 15], fill=(55, 55, 55))
    g.line([x, y + 16, x + 16, y + 16], fill=(255, 255, 255)); g.line([x + 16, y, x + 16, y + 16], fill=(255, 255, 255))
    if accent:
        g.rectangle([x - 2, y - 2, x + 17, y + 17], outline=accent)
        g.rectangle([x - 3, y - 3, x + 18, y + 18], outline=GOLD_D)


slot(26, 35, accent=(140, 70, 200))
slot(62, 35); slot(80, 35)
g.rectangle([48, 42, 56, 43], fill=(85, 85, 85)); g.rectangle([51, 39, 53, 47], fill=(85, 85, 85))
g.line([8, 30, 168, 30], fill=(150, 110, 190)); g.line([8, 31, 168, 31], fill=(222, 200, 240))
for row in range(3):
    for col in range(9):
        slot(8 + col * 18, 84 + row * 18)
for col in range(9):
    slot(8 + col * 18, 142)
gui.save(OUT + "gui/reinforcer.png")
print("textures written")
