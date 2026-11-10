"""GUI sheet (512x256) for the Linked Crafting Table, vanilla style.

Layout (must match LinkedCraftingScreen / LinkedCraftingMenu):
  (0,0)   296x166  background: storage panel (x 0..123) + crafting area (x 120..295, vanilla crafting layout)
  (0,176)  12x15   scroll knob, (12,176) disabled knob
  (24,176) 12x12   small button, (36,176) hovered
  (48,176) 14x14   big button,   (62,176) hovered
  (0,192)   8x8    sort icons: count, name (8,192), mod (16,192)
  (0,202)  10x10   action icons: clear grid, deposit inventory (10,202)
Run: python3 tools/make_gui.py <out.png>
"""
import sys

from PIL import Image

W, H = 512, 256
BG = (198, 198, 198, 255)
WHITE = (255, 255, 255, 255)
SHADOW = (85, 85, 85, 255)
BLACK = (0, 0, 0, 255)
SLOT_DARK = (55, 55, 55, 255)
SLOT_FILL = (139, 139, 139, 255)
LABEL = (64, 64, 64, 255)

img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
px = img.load()


def rect(x, y, w, h, c):
    for j in range(y, y + h):
        for i in range(x, x + w):
            px[i, j] = c


def frame(x, y, w, h):
    """Vanilla window: rounded black outline, white/grey bevel, light grey fill."""
    rect(x + 3, y + 3, w - 6, h - 6, BG)
    # outline
    for i in range(x + 2, x + w - 3):
        px[i, y] = BLACK
    for i in range(x + 3, x + w - 2):
        px[i, y + h - 1] = BLACK
    for j in range(y + 2, y + h - 3):
        px[x, j] = BLACK
    for j in range(y + 3, y + h - 2):
        px[x + w - 1, j] = BLACK
    px[x + 1, y + 1] = BLACK
    px[x + w - 2, y + h - 2] = BLACK
    px[x + w - 3, y + 1] = BLACK
    px[x + w - 2, y + 2] = BLACK
    px[x + 1, y + h - 3] = BLACK
    px[x + 2, y + h - 2] = BLACK
    # highlight (top / left)
    rect(x + 2, y + 1, w - 5, 2, WHITE)
    rect(x + 1, y + 2, 2, h - 5, WHITE)
    px[x + 3, y + 3] = WHITE
    # shadow (bottom / right)
    rect(x + 3, y + h - 3, w - 5, 2, SHADOW)
    rect(x + w - 3, y + 3, 2, h - 5, SHADOW)
    px[x + w - 4, y + h - 4] = SHADOW
    # corners that mix both
    px[x + w - 3, y + 2] = BG
    px[x + 2, y + h - 3] = BG
    px[x + w - 4, y + 2] = WHITE if False else BG
    px[x + 2, y + h - 4] = BG


def slot(x, y, size=18):
    """Recessed slot. (x, y) = top-left of the 18x18 frame (item at x+1, y+1)."""
    rect(x, y, size, size, SLOT_FILL)
    for i in range(size - 1):
        px[x + i, y] = SLOT_DARK
        px[x, y + i] = SLOT_DARK
    for i in range(1, size):
        px[x + i, y + size - 1] = WHITE
        px[x + size - 1, y + i] = WHITE


def recess(x, y, w, h, fill=SLOT_FILL):
    rect(x, y, w, h, fill)
    for i in range(w - 1):
        px[x + i, y] = SLOT_DARK
    for j in range(h - 1):
        px[x, y + j] = SLOT_DARK
    for i in range(1, w):
        px[x + i, y + h - 1] = WHITE
    for j in range(1, h):
        px[x + w - 1, y + j] = WHITE


def arrow(x, y):
    """Crafting arrow (22x15), like the vanilla one."""
    c = SLOT_FILL
    for j in range(5, 10):
        for i in range(0, 15):
            px[x + i, y + j] = c
    for k in range(8):
        for j in range(7 - k, 8 + k):
            if 0 <= j < 15:
                px[x + 21 - k, y + j] = c


# ---------------------------------------------------------------- background
PANEL_W = 124
MAIN_X = 120
frame(0, 0, PANEL_W, 166)
frame(MAIN_X, 0, 176, 166)

# seamless join: the crafting window overlaps the panel's right border
for j in range(3, 163):
    for i in range(MAIN_X, MAIN_X + 3):
        px[i, j] = BG
for j in range(1, 165):
    px[MAIN_X - 1, j] = BG if 2 < j < 163 else px[MAIN_X - 1, j]
# small notch so the two windows read as attached, not merged
for j in range(14, 152):
    px[MAIN_X + 1, j] = (176, 176, 176, 255)
    px[MAIN_X + 2, j] = (214, 214, 214, 255)

# search field (black box with grey border), x 7..96, y 16..28
recess(7, 16, 90, 13, fill=(0, 0, 0, 255))
for i in range(8, 96):
    px[i, 17] = (16, 16, 16, 255)

# panel grid 5 x 7 (items at 8 + c*18, 32 + r*18)
for r in range(7):
    for c in range(5):
        slot(7 + c * 18, 31 + r * 18)

# scrollbar track (x 100..113, y 31..158)
recess(100, 31, 14, 128, fill=(110, 110, 110, 255))

# crafting area: vanilla positions + MAIN_X
for r in range(3):
    for c in range(3):
        slot(MAIN_X + 29 + c * 18, 16 + r * 18)
recess(MAIN_X + 119, 30, 26, 26)  # result
arrow(MAIN_X + 90, 35)
for r in range(3):
    for c in range(9):
        slot(MAIN_X + 7 + c * 18, 83 + r * 18)
for c in range(9):
    slot(MAIN_X + 7 + c * 18, 141)

# ---------------------------------------------------------------- sprites


def knob(x, y, enabled):
    face = (198, 198, 198, 255) if enabled else (150, 150, 150, 255)
    hi = WHITE if enabled else (190, 190, 190, 255)
    lo = SHADOW if enabled else (100, 100, 100, 255)
    rect(x, y, 12, 15, face)
    for i in range(12):
        px[x + i, y] = hi
        px[x + i, y + 14] = lo
    for j in range(15):
        px[x, y + j] = hi
        px[x + 11, y + j] = lo
    px[x + 11, y] = face
    px[x, y + 14] = face
    if enabled:
        for gy in (5, 7, 9):
            for gx in range(3, 9):
                px[x + gx, y + gy] = SHADOW
                px[x + gx, y + gy + 1] = WHITE


knob(0, 176, True)
knob(12, 176, False)


def button(x, y, size, hovered):
    outline = WHITE if hovered else (32, 32, 32, 255)
    face = (172, 184, 214, 255) if hovered else (198, 198, 198, 255)
    rect(x, y, size, size, face)
    for i in range(size):
        px[x + i, y] = outline
        px[x + i, y + size - 1] = outline
        px[x, y + i] = outline
        px[x + size - 1, y + i] = outline
    for i in range(1, size - 1):
        px[x + i, y + 1] = WHITE
        px[x + 1, y + i] = WHITE
        px[x + i, y + size - 2] = SHADOW if not hovered else (110, 120, 150, 255)
        px[x + size - 2, y + i] = SHADOW if not hovered else (110, 120, 150, 255)


button(24, 176, 12, False)
button(36, 176, 12, True)
button(48, 176, 14, False)
button(62, 176, 14, True)


def icon(x, y, rows, palette):
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch != '.':
                px[x + i, y + j] = palette[ch]


DARK = (48, 48, 48, 255)
ICON_PALETTE = {
    '#': DARK,
    'w': WHITE,
    'r': (190, 40, 40, 255),
    'R': (240, 90, 80, 255),
    'b': (120, 80, 38, 255),
    'B': (168, 118, 62, 255),
    'o': (64, 40, 18, 255),
    'g': (212, 162, 46, 255),
    'G': (40, 150, 60, 255),
    'L': (90, 200, 100, 255),
    's': (150, 150, 150, 255),
}

# sort by count: descending bars
icon(0, 192, [
    '######..',
    '######..',
    '........',
    '####....',
    '####....',
    '........',
    '##......',
    '##......',
], ICON_PALETTE)
# sort by name: "A" over "Z"
icon(8, 192, [
    '.##.....',
    '#..#....',
    '####.#..',
    '#..#.#..',
    '.....#..',
    '####.#..',
    '..#.###.',
    '####.#..',
], ICON_PALETTE)
# sort by mod: "@"
icon(16, 192, [
    '.####...',
    '#....#..',
    '#.##.#..',
    '#.#.##..',
    '#.###...',
    '#.......',
    '.####...',
    '........',
], ICON_PALETTE)

# clear grid -> storage: 3x3 grid with an arrow down into a chest
icon(0, 202, [
    '.ss.ss.ss.',
    '.ss.ss.ss.',
    '....LL....',
    '.ss.LL.ss.',
    '...LLLL...',
    '....LL....',
    '.oooooooo.',
    '.oBBBgBBo.',
    '.obbbgbbo.',
    '.oooooooo.',
], ICON_PALETTE)
# deposit inventory -> storage: person bag... a stack of items with an arrow into a chest
icon(10, 202, [
    '..ww..ww..',
    '..ws..ws..',
    '....LL....',
    '....LL....',
    '...LLLL...',
    '....LL....',
    '.oooooooo.',
    '.oBBBgBBo.',
    '.obbbgbbo.',
    '.oooooooo.',
], ICON_PALETTE)

out = sys.argv[1] if len(sys.argv) > 1 else 'src/main/resources/assets/linkedcrafting/textures/gui/linked_crafting_table.png'
img.save(out)
print('wrote', out)
