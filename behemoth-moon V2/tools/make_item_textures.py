"""
Pixel art (16x16) for the Lunar Almanac and the Lunar Hourglass, drawn from character maps.

    python tools/make_item_textures.py

Needs Pillow. Output: src/main/resources/assets/behemothmoon/textures/item/
"""
import json
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon", "textures", "item")


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def render(rows, palette):
    assert len(rows) == 16, len(rows)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row, len(row))
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), palette[ch])
    return img


# --------------------------------------------------------------------------- Lunar Almanac
ALMANAC = [
    "................",
    ".kkkkkkkkkkkkkk.",
    ".kBnwwwwVVVnBpk.",
    ".knwwVVVVVVVnpk.",
    ".kSwVVVVVcVVvqk.",
    ".kSVVVVgGgVVvpk.",
    ".kbVVVgGVVVVvqk.",
    ".kSVVVgGVVcVvpk.",
    ".kSVVVgGVVVVvqk.",
    ".kbVVVVgGgVVvpk.",
    ".kSVVVVVVVVVvqk.",
    ".kSVVVVVVVVVvpk.",
    ".knVvvvvvvvvnqk.",
    ".kBnvvvvvvvnBpk.",
    ".kkkkkrRkkkkkkk.",
    "......rR........",
]

ALMANAC_PALETTE = {
    "k": hexc("1b0f24"),
    "S": hexc("3d1a4d"),
    "b": hexc("c9a447"),
    "V": hexc("4b2163"),
    "w": hexc("6a3388"),
    "v": hexc("351747"),
    "B": hexc("f2d27a"),
    "n": hexc("9a7428"),
    "p": hexc("efe4c8"),
    "q": hexc("c9b993"),
    "g": hexc("d9a521"),
    "G": hexc("fff1a0"),
    "c": hexc("fff1a0"),
    "r": hexc("c22a45"),
    "R": hexc("7a1528"),
}

# Awake variant: the crescent turns into a glowing magenta Behemoth moon.
ALMANAC_AWAKE_PALETTE = dict(ALMANAC_PALETTE)
ALMANAC_AWAKE_PALETTE.update({
    "g": hexc("e0287a"),
    "G": hexc("ff9ad6"),
    "c": hexc("ffffff"),
    "w": hexc("7d2f86"),
})


# --------------------------------------------------------------------------- Lunar Hourglass
# Frame: brass caps (B/b/n), dark wood posts (o/O), glass (x/X), sand (s/S + stream f).
HOURGLASS_FRAME = [
    "................",
    "..nBBBBBBBBBBn..",
    "..nbbbbbbbbbbn..",
    "...oX......xo...",
    "...oX......xo...",
    "...o.x....x.o...",
    "...o..x..x..o...",
    "...o...xx...o...",
    "...o...xx...o...",
    "...o..x..x..o...",
    "...o.x....x.o...",
    "...oX......xo...",
    "...oX......xo...",
    "..nbbbbbbbbbbn..",
    "..nBBBBBBBBBBn..",
    "................",
]

# Inside of the glass (cells where sand can be), top bulb then bottom bulb, as (x, y) lists per row.
TOP_ROWS = {3: range(5, 11), 4: range(5, 11), 5: range(6, 10), 6: range(7, 9)}
BOTTOM_ROWS = {9: range(7, 9), 10: range(6, 10), 11: range(5, 11), 12: range(5, 11)}
NECK = [(7, 7), (8, 8)]

FRAME_PALETTE = {
    "B": hexc("f2d27a"),
    "b": hexc("c9a447"),
    "n": hexc("7d5f1d"),
    "o": hexc("4a2d1a"),
    "O": hexc("6b4426"),
    "x": hexc("bfe3f0", 200),
    "X": hexc("ffffff", 230),
}

SANDS = {
    "idle": (hexc("c7c2d6"), hexc("8e88a6")),       # pale moon-silver
    "behemoth": (hexc("ff4fa3"), hexc("a3125f")),   # glowing violet-scarlet
    "happy": (hexc("ffd54a"), hexc("c9921a")),      # gold
}


def hourglass_frame(sand, top_fill, bottom_fill, stream_phase=None, glow=False):
    img = render(HOURGLASS_FRAME, FRAME_PALETTE)
    light, dark = SANDS[sand]
    # top bulb: sand sits at the bottom of the top bulb (rows 5-6 first, then 4, 3)
    top_cells = [(x, y) for y in sorted(TOP_ROWS, reverse=True) for x in TOP_ROWS[y]]
    for i, (x, y) in enumerate(top_cells[:top_fill]):
        img.putpixel((x, y), dark if (x + y) % 3 == 0 else light)
    # bottom bulb: pile from the bottom row up
    bottom_cells = [(x, y) for y in sorted(BOTTOM_ROWS, reverse=True) for x in BOTTOM_ROWS[y]]
    for i, (x, y) in enumerate(bottom_cells[:bottom_fill]):
        img.putpixel((x, y), dark if (x * 2 + y) % 4 == 0 else light)
    # falling stream through the neck and into the bottom bulb
    if stream_phase is not None:
        stream = [(7, 7), (8, 8), (7, 9), (8, 10)]
        for j, (x, y) in enumerate(stream):
            if (j + stream_phase) % 2 == 0 and img.getpixel((x, y))[3] < 255 or (x, y) in NECK:
                if (j + stream_phase) % 2 == 0:
                    img.putpixel((x, y), light)
    if glow:
        # sparkles on the glass
        for (x, y) in [(5, 3), (10, 12)]:
            img.putpixel((x, y), hexc("ffffff"))
    return img


def strip(frames):
    sheet = Image.new("RGBA", (16, 16 * len(frames)), (0, 0, 0, 0))
    for i, f in enumerate(frames):
        sheet.paste(f, (0, 16 * i))
    return sheet


def save(img, name, frametime=None):
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, name + ".png")
    img.save(path)
    if frametime is not None:
        with open(path + ".mcmeta", "w") as f:
            json.dump({"animation": {"frametime": frametime}}, f, indent=2)
    print(os.path.relpath(path, ROOT), img.size)


if __name__ == "__main__":
    save(render(ALMANAC, ALMANAC_PALETTE), "lunar_almanac")
    save(render(ALMANAC, ALMANAC_AWAKE_PALETTE), "lunar_almanac_awake")

    # Idle: still, most sand at the bottom.
    save(hourglass_frame("idle", top_fill=3, bottom_fill=14), "lunar_hourglass")
    # Active: sand flows (4-frame loop, levels stay put so the loop is seamless).
    for sand in ("behemoth", "happy"):
        frames = [hourglass_frame(sand, top_fill=9, bottom_fill=8, stream_phase=i % 2, glow=(i % 4 == 0)) for i in range(4)]
        save(strip(frames), "lunar_hourglass_" + sand, frametime=4)


# --------------------------------------------------------------------------- Lunar Seals
SEAL_STYLES = {
    # name: (face dark, face light, moon colour, moon highlight, super?)
    "super_moon": ("2a2f4a", "3e4670", "f4f4f4", "ffffff", True),
    "harvest_moon": ("3b2a12", "5a4019", "ffd24a", "fff3a0", False),
    "blue_moon": ("0f2440", "1b3d66", "6fe3ff", "d8fbff", False),
    "blood_moon": ("2e0a0e", "4a1016", "e23a3a", "ff9a8a", False),
    "super_harvest_moon": ("3b2a12", "5a4019", "ffc21a", "fff6c0", True),
    "super_blue_moon": ("0f2440", "1b3d66", "38d2ff", "ffffff", True),
    "super_blood_moon": ("2e0a0e", "4a1016", "ff1f2e", "ffc2b8", True),
    "behemoth_moon": ("1e0820", "3a0f3c", "e0287a", "ff9ad6", True),
}


def seal(style):
    import math
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rim_dark, rim, rim_light = hexc("7d5f1d"), hexc("c9a447"), hexc("f2d27a")
    outline = hexc("1b0f24")
    if style is None:
        face_dark, face_light = hexc("3a2a4a"), hexc("55406b")
    else:
        fd, fl, mc, mh, sup = SEAL_STYLES[style]
        face_dark, face_light = hexc(fd), hexc(fl)
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= 7.3:
                if d > 6.4:
                    img.putpixel((x, y), outline)
                elif d > 5.2:
                    # rim with light from top-left
                    img.putpixel((x, y), rim_light if (x + y) < 12 else (rim if (x + y) < 19 else rim_dark))
                else:
                    img.putpixel((x, y), face_light if (x + y) < 14 else face_dark)
    # rim notches (a wax-seal / medallion feel)
    for (x, y) in [(7, 1), (8, 1), (1, 7), (1, 8), (14, 7), (14, 8), (7, 14), (8, 14)]:
        img.putpixel((x, y), rim_dark)
    if style is None:
        # blank: an amethyst set in the middle
        for (x, y), c in {(7, 6): "d9b3ff", (8, 6): "b98aff", (6, 7): "b98aff", (7, 7): "e9d4ff", (8, 7): "9a64e6",
                          (9, 7): "8a54d6", (6, 8): "9a64e6", (7, 8): "8a54d6", (8, 8): "7a44c6", (9, 8): "6b3ab0",
                          (7, 9): "6b3ab0", (8, 9): "5a2e96"}.items():
            img.putpixel((x, y), hexc(c))
        return img
    moon, hl = hexc(mc), hexc(mh)
    r = 3.2 if sup else 2.6
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            # ordinary moons are crescents, super moons are full and larger
            bite = (not sup) and math.hypot(x - (cx + 1.6), y - (cy - 1.2)) < r * 0.95
            if d <= r and not bite:
                img.putpixel((x, y), hl if (x - cx) + (y - cy) < -1.5 else moon)
    if style == "behemoth_moon":
        for (x, y) in [(6, 6), (7, 7), (8, 7), (9, 8), (7, 9), (6, 10)]:
            if math.hypot(x - cx, y - cy) <= r:
                img.putpixel((x, y), hexc("ff2a3a"))
    if sup:
        for (x, y) in [(3, 4), (12, 4), (4, 12), (11, 11)]:
            img.putpixel((x, y), hexc("ffffff"))
    return img


def save_seals():
    save(seal(None), "blank_lunar_seal")
    for style in SEAL_STYLES:
        save(seal(style), "seal_" + style)


if __name__ == "__main__":
    save_seals()
