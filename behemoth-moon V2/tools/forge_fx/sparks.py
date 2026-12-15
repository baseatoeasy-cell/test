"""v2.31.0 - the forge sparks' particle textures, one family per regional anvil (Alexandre: "des étincelles stylées,
pas que des étincelles Minecraft"): selenite shards, lunar silver stars, sanguinite embers, heliorite solar rays and its
impact flash. 16x16 frames, drawn at 8x then reduced (soft edges); the colour is in the texture, the particle only fades."""
import math, os
from PIL import Image, ImageDraw, ImageFilter
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TEX = os.path.join(ROOT, "src/main/resources/assets/behemothmoon/textures/particle/forge")
PART = os.path.join(ROOT, "src/main/resources/assets/behemothmoon/particles")
os.makedirs(TEX, exist_ok=True); os.makedirs(PART, exist_ok=True)
S = 128

def canvas():
    return Image.new("RGBA", (S, S), (0, 0, 0, 0))

def glow(im, r, k=1.0):
    g = im.filter(ImageFilter.GaussianBlur(r))
    a = g.split()[3].point(lambda v: min(255, int(v * k)))
    g.putalpha(a)
    return Image.alpha_composite(g, im)

def save(im, name):
    im.resize((16, 16), Image.LANCZOS).save(os.path.join(TEX, name + ".png"))

def poly(d, pts, c):
    d.polygon([(S / 2 + x * S / 2, S / 2 + y * S / 2) for x, y in pts], fill=c)

frames = {}
# selenite: a crystal shard (elongated hexagonal prism seen sideways), three cuts
for i, (l, w) in enumerate(((0.62, 0.22), (0.5, 0.26), (0.7, 0.18))):
    im = canvas(); d = ImageDraw.Draw(im)
    poly(d, [(0, -l), (w, -l * 0.55), (w, l * 0.55), (0, l), (-w, l * 0.55), (-w, -l * 0.55)], (150, 225, 245, 235))
    poly(d, [(0, -l), (w, -l * 0.55), (0, -l * 0.2), (-w * 0.2, -l * 0.6)], (240, 252, 255, 255))
    poly(d, [(-w * 0.15, -l * 0.15), (w * 0.35, -l * 0.35), (w * 0.35, l * 0.4), (-w * 0.15, l * 0.6)], (205, 245, 255, 255))
    im = glow(im, 9, 0.9); save(im, f"selenite_{i}"); frames.setdefault("forge_selenite", []).append(f"selenite_{i}")
# lunar silver: a four-point star, twinkling (4 sizes)
for i, k in enumerate((1.0, 0.8, 0.6, 0.4)):
    im = canvas(); d = ImageDraw.Draw(im)
    a, b = 0.95 * k, 0.16 * k
    poly(d, [(0, -a), (b, -b), (a, 0), (b, b), (0, a), (-b, b), (-a, 0), (-b, -b)], (226, 214, 255, 245))
    poly(d, [(0, -a * 0.5), (b * 0.6, 0), (0, a * 0.5), (-b * 0.6, 0)], (255, 255, 255, 255))
    im = glow(im, 10, 1.1)
    d = ImageDraw.Draw(im); r = 0.14 * k * S / 2
    d.ellipse((S / 2 - r, S / 2 - r, S / 2 + r, S / 2 + r), fill=(255, 255, 255, 255))
    save(im, f"argent_{i}"); frames.setdefault("forge_argent", []).append(f"argent_{i}")
# sanguinite: an ember, a hot core cooling (4 stages)
for i, (core, halo, r) in enumerate((((255, 246, 200), (255, 120, 30), 0.34), ((255, 210, 120), (240, 80, 20), 0.3),
                                     ((255, 150, 60), (200, 40, 15), 0.25), ((210, 70, 30), (130, 20, 10), 0.2))):
    im = canvas(); d = ImageDraw.Draw(im)
    R = r * S / 2 * 2.2
    d.ellipse((S / 2 - R, S / 2 - R, S / 2 + R, S / 2 + R), fill=halo + (200,))
    im = im.filter(ImageFilter.GaussianBlur(10)); d = ImageDraw.Draw(im)
    R = r * S / 2
    d.ellipse((S / 2 - R, S / 2 - R, S / 2 + R, S / 2 + R), fill=core + (255,))
    save(im, f"sanguinite_{i}"); frames.setdefault("forge_sanguinite", []).append(f"sanguinite_{i}")
# heliorite: a solar spark, eight rays shrinking
for i, k in enumerate((1.0, 0.82, 0.64, 0.46)):
    im = canvas(); d = ImageDraw.Draw(im)
    for j in range(8):
        ang = j * math.pi / 4; L = (0.95 if j % 2 == 0 else 0.6) * k; w = 0.07 * k
        c, s_ = math.cos(ang), math.sin(ang)
        poly(d, [(c * L, s_ * L), (-s_ * w, c * w), (s_ * w, -c * w)], (255, 205, 80, 240))
    R = 0.24 * k * S / 2
    d.ellipse((S / 2 - R, S / 2 - R, S / 2 + R, S / 2 + R), fill=(255, 250, 220, 255))
    im = glow(im, 8, 1.2); save(im, f"heliorite_{i}"); frames.setdefault("forge_heliorite", []).append(f"heliorite_{i}")
# heliorite flash: a ring of light around a white sun (one frame, the particle grows and fades)
im = canvas(); d = ImageDraw.Draw(im)
for rr, a in ((0.92, 90), (0.8, 150), (0.7, 90)):
    R = rr * S / 2; d.ellipse((S / 2 - R, S / 2 - R, S / 2 + R, S / 2 + R), outline=(255, 214, 110, a), width=5)
R = 0.3 * S / 2; d.ellipse((S / 2 - R, S / 2 - R, S / 2 + R, S / 2 + R), fill=(255, 245, 210, 230))
im = glow(im, 6, 1.0); save(im, "heliorite_flash"); frames["forge_flash"] = ["heliorite_flash"]
import json
for name, fr in frames.items():
    with open(os.path.join(PART, name + ".json"), "w") as f:
        json.dump({"textures": ["behemothmoon:forge/" + x for x in fr]}, f, indent=2); f.write("\n")
print({k: len(v) for k, v in frames.items()})
