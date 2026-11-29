"""The boss bars of the Lord of the Seas and of the Admiral (client/BossBars.java draws them in place of the game's).

    python3 tools/make_bossbars.py [PREVIEW_DIR]

Writes textures/gui/boss_bars.png (256 x 128, GUI pixels):
    y   0..31   the Lord's frame: a dark sea-green plate, brass rim, a skull over crossed tridents in a medallion (left)
    y  32..63   the Admiral's frame: dark iron and bordeaux, gold rim, the Navy's anchor in a medallion (left)
    y  64..71   the Lord's fill (turquoise sea, wave crests; tiles across, scrolled by the game)
    y  72..79   the Lord's fill in his second phase (deeper, brighter crests)
    y  80..87   the Admiral's fill (fire: red, orange, yellow core; tiles)
    y  88..95   the Admiral's fill in his second phase (white-hot)
    y  96..103  the lost-health trail (pale), y 104..111 the empty track
The frame: medallion 32 x 32 at x 0; the track from x 30 to 250 (220 x 8) at y 13..20 of the frame.
With a preview dir: boss_bars_preview.png, the two bars as the game shows them (GUI scale 3), with a line of speech.
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides", "textures", "gui")
TRACK_X, TRACK_Y, TRACK_W, TRACK_H = 30, 13, 220, 8
RNG = random.Random(5)


def mix(a, b, u):
    return tuple(int(a[i] + (b[i] - a[i]) * u) for i in range(3)) + (255,)


def frame(img, y0, plate, plate_dark, rim, rim_dark, emblem):
    d = ImageDraw.Draw(img)
    # the plate behind the track: a long bevelled bar, pointed ends
    x0, x1 = 22, 254
    for y in range(8, 26):
        for x in range(x0, x1):
            # the pointed right end
            if x > x1 - 8 and abs(y - 16.5) > (x1 - x) * 1.1:
                continue
            edge = y in (8, 25) or x == x0 or (x > x1 - 8 and abs(abs(y - 16.5) - (x1 - x) * 1.1) < 1.2)
            inner = y in (9, 24)
            if edge:
                c = rim_dark
            elif inner:
                c = rim
            else:
                u = abs(y - 16.5) / 8.0
                c = mix(plate, plate_dark, u)
                if RNG.random() < 0.08:
                    c = mix(c, plate_dark, 0.5)
            img.putpixel((x, y0 + y), c)
    # rivets along the rim
    for x in range(44, 246, 24):
        for yy in (10, 23):
            img.putpixel((x, y0 + yy), rim_dark)
            img.putpixel((x + 1, y0 + yy), rim)
    # the track's well (dark), where the fill goes
    d.rectangle([TRACK_X - 1, y0 + TRACK_Y - 1, TRACK_X + TRACK_W, y0 + TRACK_Y + TRACK_H], fill=(12, 10, 10, 255))
    # the medallion
    cx, cy, R = 16, y0 + 16, 15.5
    for y in range(32):
        for x in range(32):
            r = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if r > R:
                continue
            if r > R - 1.5:
                c = rim_dark
            elif r > R - 3.2:
                c = mix(rim, rim_dark, (r - (R - 3.2)) / 1.7) if r > R - 2.2 else rim
            else:
                c = mix(plate, plate_dark, r / (R - 3.2) * 0.8)
            img.putpixel((x, y0 + y), c)
    emblem(img, d, cx, cy)


def skull_tridents(img, d, cx, cy):
    """The Lord's mark: crossed tridents behind a skull, brass and bone."""
    brass, bone, shade, eye = (214, 172, 84, 255), (236, 230, 210, 255), (150, 140, 120, 255), (60, 230, 200, 255)
    for s in (-1, 1):
        for t in range(-10, 11):
            x, y = cx + s * t * 0.85, cy + t * 0.85
            d.point((round(x), round(y)), fill=brass)
        tx, ty = cx - s * 9, cy - 9                       # the trident's head
        for k in (-2, 0, 2):
            d.line([(tx + k * 0.7 * s + k * 0.7, ty - 3), (tx + k * 0.7 * s, ty)], fill=brass)
    d.ellipse([cx - 6, cy - 7, cx + 6, cy + 4], fill=bone)
    d.rectangle([cx - 4, cy + 3, cx + 4, cy + 7], fill=bone)
    for x in (cx - 3, cx + 2):
        d.rectangle([x, cy - 3, x + 1, cy - 1], fill=eye)
    d.point((cx, cy + 1), fill=shade)
    for x in range(cx - 3, cx + 4, 2):
        d.line([(x, cy + 4), (x, cy + 7)], fill=shade)


def anchor(img, d, cx, cy):
    """The Navy's anchor, gold, with a ring of flame round it."""
    gold, dark, fire = (232, 190, 92, 255), (120, 84, 30, 255), (255, 120, 30, 255)
    d.line([(cx, cy - 8), (cx, cy + 8)], fill=gold, width=2)
    d.line([(cx - 5, cy - 5), (cx + 5, cy - 5)], fill=gold, width=2)
    d.ellipse([cx - 2, cy - 12, cx + 2, cy - 8], outline=gold)
    for s in (-1, 1):
        pts = [(cx, cy + 8), (cx + s * 4, cy + 7), (cx + s * 7, cy + 4), (cx + s * 8, cy + 1)]
        d.line(pts, fill=gold, width=2)
        d.polygon([(cx + s * 8, cy - 1), (cx + s * 10, cy + 3), (cx + s * 6, cy + 2)], fill=gold)
    d.point((cx + 1, cy - 4), fill=dark)
    for a in range(0, 360, 30):
        r = 12.5
        x, y = cx + math.cos(math.radians(a)) * r, cy + math.sin(math.radians(a)) * r
        d.point((round(x), round(y)), fill=fire)


def fill_strip(img, y0, base, crest, deep, kind, hot=False):
    """A tiling strip 256 x 8: the sea (wave crests running across) or fire (tongues licking up, a bright core)."""
    for x in range(256):
        ph = x / 256.0 * 2 * math.pi
        for y in range(8):
            v = y / 7.0
            if kind == "sea":
                wave = 0.5 + 0.5 * math.sin(ph * 4 + v * 2.0) * math.sin(ph * 3 + 1.3)
                c = mix(deep, base, 1.0 - v * 0.7)
                if y <= 1 + int(2 * wave):
                    c = mix(c, crest, 0.55 if y > 0 else 0.8)
                if RNG.random() < 0.05:
                    c = mix(c, crest, 0.4)
            else:
                lick = 0.5 + 0.5 * math.sin(ph * 6 + math.sin(ph * 11) * 1.5)
                core = abs(v - 0.55) < 0.22 + 0.12 * lick
                c = mix(deep, base, 0.6 + 0.4 * lick * (1 - abs(v - 0.5) * 2))
                if core:
                    c = mix(c, crest, 0.6 + 0.3 * lick)
                if hot and y in (3, 4):
                    c = mix(c, (255, 250, 230), 0.5)
                if RNG.random() < 0.04:
                    c = mix(c, crest, 0.7)
            img.putpixel((x, y0 + y), c)


def build():
    img = Image.new("RGBA", (256, 128), (0, 0, 0, 0))
    frame(img, 0, (22, 58, 60, 255), (8, 26, 30, 255), (196, 156, 78, 255), (90, 64, 28, 255), skull_tridents)
    frame(img, 32, (70, 18, 22, 255), (26, 20, 22, 255), (222, 182, 90, 255), (96, 66, 26, 255), anchor)
    fill_strip(img, 64, (40, 190, 170, 255), (210, 255, 245, 255), (10, 70, 90, 255), "sea")
    fill_strip(img, 72, (60, 230, 210, 255), (240, 255, 255, 255), (10, 90, 120, 255), "sea", hot=True)
    fill_strip(img, 80, (230, 90, 20, 255), (255, 215, 90, 255), (140, 20, 10, 255), "fire")
    fill_strip(img, 88, (255, 140, 30, 255), (255, 245, 170, 255), (190, 40, 10, 255), "fire", hot=True)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 96, 255, 103], fill=(250, 235, 215, 255))
    d.rectangle([0, 104, 255, 111], fill=(30, 26, 26, 255))
    os.makedirs(OUT, exist_ok=True)
    img.save(os.path.join(OUT, "boss_bars.png"))
    return img


def preview(img, out):
    """The two bars as the game will draw them (GUI scale 3) over a sky, with names and a line of speech."""
    S = 3
    W, H = 300, 120
    sky = Image.new("RGBA", (W, H), (126, 168, 232, 255))
    for y in range(H):
        for x in range(W):
            if y > 92:
                sky.putpixel((x, y), (86, 122, 56, 255))
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 7)
        ifont = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Oblique.ttf", 7)
    except OSError:
        font = ifont = ImageFont.load_default()
    d = ImageDraw.Draw(sky)
    for k, (name, fy, fill, frac, trail, line, col) in enumerate((
            ("Seigneur des Mers", 0, 64, 0.62, 0.7, "« J'en ai vu d'autres, des comme toi. Ils dorment tous au fond de l'océan. »", (120, 240, 220)),
            ("L'Amiral, « le Chien fou »", 32, 88, 0.35, 0.41, "« Tu m'as obligé à jeter mon cigare... Brûle ! »", (255, 170, 80)))):
        bx, by = (W - 256) // 2, 10 + k * 52
        tw = d.textlength(name, font=font)
        d.text(((W - tw) / 2, by - 1), name, font=font, fill=(255, 226, 150) if k else (200, 255, 240))
        sky.alpha_composite(img.crop((0, fy, 256, fy + 32)), (bx, by + 6))
        tr = img.crop((0, 96, int(TRACK_W * trail), 104))
        sky.alpha_composite(tr, (bx + TRACK_X, by + 6 + TRACK_Y))
        fl = img.crop((40, fill, 40 + int(TRACK_W * frac), fill + 8))
        sky.alpha_composite(fl, (bx + TRACK_X, by + 6 + TRACK_Y))
        if k == 1:                                         # the 40% mark on the Admiral's
            mx = bx + TRACK_X + int(TRACK_W * 0.4)
            d.line([(mx, by + 6 + TRACK_Y - 2), (mx, by + 6 + TRACK_Y + TRACK_H + 1)], fill=(255, 240, 200))
        else:
            mx = bx + TRACK_X + int(TRACK_W * 0.5)
            d.line([(mx, by + 6 + TRACK_Y - 2), (mx, by + 6 + TRACK_Y + TRACK_H + 1)], fill=(220, 255, 250))
        lw = d.textlength(line, font=ifont)
        d.text(((W - lw) / 2 + 1, by + 40), line, font=ifont, fill=(20, 20, 20))
        d.text(((W - lw) / 2, by + 39), line, font=ifont, fill=col)
    sky = sky.resize((W * S, H * S), Image.NEAREST)
    sky.save(os.path.join(out, "boss_bars_preview.png"))


if __name__ == "__main__":
    im = build()
    if len(sys.argv) > 1:
        preview(im, sys.argv[1])
