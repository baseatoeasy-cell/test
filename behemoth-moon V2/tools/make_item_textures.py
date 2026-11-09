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
