"""
The title shown when a traveller lands on Behemoon (v2.10.0): "Behemoon" in Cinzel Decorative (SIL Open Font License,
tools/fonts/OFL.txt), filled with a turquoise light that pales upward, a thin dark edge, a soft glow, and a crescent
on each side.   ->  textures/gui/behemoon_title.png

    python tools/make_behemoon_title.py
"""
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(__file__)
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "behemothmoon", "textures", "gui", "behemoon_title.png")
W, H = 1024, 256


def crescent(draw, cx, cy, r, flip):
    draw.ellipse((cx - r, cy - r, cx + r, cy + r), fill=255)
    off = r * 0.42 * (1 if flip else -1)
    draw.ellipse((cx - r + off, cy - r - r * 0.12, cx + r + off, cy + r - r * 0.12), fill=0)


def main():
    font = ImageFont.truetype(os.path.join(HERE, "fonts", "CinzelDecorative-Bold.ttf"), 132)
    text = "Behemoon"
    mask = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(mask)
    box = d.textbbox((0, 0), text, font=font)
    tw, th = box[2] - box[0], box[3] - box[1]
    x = (W - tw) // 2 - box[0]
    y = (H - th) // 2 - box[1]
    d.text((x, y), text, font=font, fill=255)
    crescent(d, (W - tw) // 2 - 62, H // 2, 34, True)
    crescent(d, (W + tw) // 2 + 62, H // 2, 34, False)
    m = np.asarray(mask, dtype=np.float64) / 255.0
    # fill: turquoise at the bottom, pale at the top, with a bright line through the middle
    yy = np.linspace(0, 1, H)[:, None]
    top, bottom = np.array([0.88, 1.0, 0.98]), np.array([0.22, 0.86, 0.80])
    fill = top * (1 - yy[..., None]) + bottom * yy[..., None]
    fill = fill + np.exp(-((yy - 0.47) ** 2) * 900)[..., None] * 0.25
    fill = np.broadcast_to(fill, (H, W, 3))
    # thin dark edge
    edge = np.asarray(mask.filter(ImageFilter.MaxFilter(7)), dtype=np.float64) / 255.0
    # glow
    glow = np.asarray(mask.filter(ImageFilter.GaussianBlur(14)), dtype=np.float64) / 255.0
    rgb = np.zeros((H, W, 3))
    alpha = np.zeros((H, W))
    glow_col = np.array([0.30, 0.95, 0.88])
    rgb += glow_col * glow[..., None]
    alpha = np.maximum(alpha, glow * 0.75)
    edge_col = np.array([0.03, 0.12, 0.14])
    rgb = rgb * (1 - edge[..., None]) + edge_col * edge[..., None]
    alpha = np.maximum(alpha, edge * 0.9)
    rgb = rgb * (1 - m[..., None]) + np.clip(fill, 0, 1) * m[..., None]
    alpha = np.maximum(alpha, m)
    img = np.concatenate([np.clip(rgb, 0, 1), np.clip(alpha, 0, 1)[..., None]], axis=2)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    Image.fromarray((img * 255).astype(np.uint8), "RGBA").save(OUT)
    print("title written")


# ------------------------------------------------------------------ v2.11.2: the titles of the lands

LANDS = {
    # name: (English, French, top colour, bottom colour, glow, edge)
    "selenian_vale": ("Selenian Vale", "Val sélénien", (0.88, 1.0, 0.98), (0.22, 0.86, 0.80), (0.30, 0.95, 0.88), (0.03, 0.12, 0.14)),
    "regolith_seas": ("Regolith Seas", "Mers de Régolithe", (0.96, 0.90, 1.0), (0.58, 0.40, 0.92), (0.70, 0.52, 1.0), (0.09, 0.05, 0.16)),
    "scarlet_wastes": ("Scarlet Wastes", "Terres écarlates", (1.0, 0.88, 0.72), (0.88, 0.22, 0.14), (1.0, 0.42, 0.13), (0.14, 0.03, 0.02)),
    "scarlet_sea": ("Scarlet Sea", "Mer écarlate", (1.0, 0.84, 0.78), (0.72, 0.12, 0.16), (0.95, 0.25, 0.20), (0.12, 0.02, 0.03)),
}


def land_title(text, top, bottom, glow_col, edge_col, out):
    w, h = 1024, 160
    size = 96
    font = ImageFont.truetype(os.path.join(HERE, "fonts", "CinzelDecorative-Bold.ttf"), size)
    while True:
        probe = ImageDraw.Draw(Image.new("L", (1, 1))).textbbox((0, 0), text, font=font)
        if probe[2] - probe[0] <= w - 140 or size <= 40:
            break
        size -= 4
        font = ImageFont.truetype(os.path.join(HERE, "fonts", "CinzelDecorative-Bold.ttf"), size)
    mask = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(mask)
    box = d.textbbox((0, 0), text, font=font)
    tw, th = box[2] - box[0], box[3] - box[1]
    d.text(((w - tw) // 2 - box[0], (h - th) // 2 - box[1]), text, font=font, fill=255)
    m = np.asarray(mask, dtype=np.float64) / 255.0
    yy = np.linspace(0, 1, h)[:, None]
    fill = np.array(top) * (1 - yy[..., None]) + np.array(bottom) * yy[..., None]
    fill = np.broadcast_to(fill + np.exp(-((yy - 0.47) ** 2) * 900)[..., None] * 0.2, (h, w, 3))
    edge = np.asarray(mask.filter(ImageFilter.MaxFilter(5)), dtype=np.float64) / 255.0
    glow = np.asarray(mask.filter(ImageFilter.GaussianBlur(10)), dtype=np.float64) / 255.0
    rgb = np.array(glow_col) * glow[..., None]
    alpha = glow * 0.7
    rgb = rgb * (1 - edge[..., None]) + np.array(edge_col) * edge[..., None]
    alpha = np.maximum(alpha, edge * 0.9)
    rgb = rgb * (1 - m[..., None]) + np.clip(fill, 0, 1) * m[..., None]
    alpha = np.maximum(alpha, m)
    img = np.concatenate([np.clip(rgb, 0, 1), np.clip(alpha, 0, 1)[..., None]], axis=2)
    Image.fromarray((img * 255).astype(np.uint8), "RGBA").save(out)


def lands():
    folder = os.path.join(os.path.dirname(OUT), "lands")
    os.makedirs(folder, exist_ok=True)
    for name, (en, fr, top, bottom, glow, edge) in LANDS.items():
        land_title(en, top, bottom, glow, edge, os.path.join(folder, name + "_en.png"))
        land_title(fr, top, bottom, glow, edge, os.path.join(folder, name + "_fr.png"))
    print("land titles written")


if __name__ == "__main__":
    import sys
    if "--lands" in sys.argv:
        lands()
    else:
        main()
        lands()
