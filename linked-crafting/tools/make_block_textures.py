"""Block textures of the Linked Crafting Table (16x16 pixel art).

Each side texture holds two parts:
  rows 0-3  : edge of the workbench top (the model maps the top slab sides to uv [0,0,16,4])
  rows 4-15 : the chest body, columns 1-14 (the body is inset by 1 px, uv [1,4,15,16])
Run: python3 tools/make_block_textures.py <output dir>
"""
import random
import sys
from pathlib import Path

from PIL import Image

P = {
    'O': (52, 33, 16),     # outline / deep shadow
    'd': (92, 60, 29),     # dark wood
    'm': (139, 93, 46),    # wood
    'l': (166, 117, 62),   # light wood
    'h': (190, 140, 80),   # highlight wood
    's': (108, 70, 34),    # plank seam
    'k': (58, 58, 64),     # iron dark
    'i': (126, 126, 134),  # iron
    'I': (192, 192, 200),  # iron light
    'g': (122, 82, 12),    # gold dark
    'G': (212, 162, 46),   # gold
    'Y': (252, 222, 112),  # gold light
    'b': (72, 46, 22),     # grid line
    'c': (118, 80, 41),    # grid cell
    'C': (134, 92, 48),    # grid cell highlight
}


def new():
    return [['m'] * 16 for _ in range(16)]


def save(grid, path):
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), P[grid[y][x]] + (255,))
    img.save(path)


def planks_horizontal(grid, y0, y1, rng, base='l', alt='h', seam='s'):
    """Horizontal boards 4 px high with a seam line and a few staggered joints."""
    for y in range(y0, y1):
        for x in range(16):
            grid[y][x] = base
    for y in range(y0, y1):
        local = (y - y0) % 4
        if local == 3:
            for x in range(16):
                grid[y][x] = seam
        elif local == 0:
            for x in range(16):
                if rng.random() < 0.35:
                    grid[y][x] = alt
    # board joints
    for board_y in range(y0, y1, 4):
        jx = rng.choice([3, 5, 7, 9, 11, 13])
        for y in range(board_y, min(board_y + 3, y1)):
            grid[y][jx] = seam


def planks_vertical(grid, x0, x1, y0, y1, rng):
    for y in range(y0, y1):
        for x in range(x0, x1):
            grid[y][x] = 'm'
    for x in range(x0, x1):
        local = (x - x0) % 4
        for y in range(y0, y1):
            if local == 3:
                grid[y][x] = 's'
            elif local == 0 and rng.random() < 0.4:
                grid[y][x] = 'l'
            elif rng.random() < 0.08:
                grid[y][x] = 'd'


def slab_edge(grid):
    """Rows 0-3: thick oak edge of the workbench top with iron corner caps."""
    for x in range(16):
        grid[0][x] = 'h'
        grid[1][x] = 'l'
        grid[2][x] = 'm'
        grid[3][x] = 'O'
    for x in (4, 9, 12):
        grid[2][x] = 's'
    for x in (2, 7, 11):
        grid[1][x] = 'm'
    # iron caps on both corners
    for y in range(4):
        grid[y][0] = 'I' if y < 3 else 'k'
        grid[y][1] = 'i' if y < 3 else 'k'
        grid[y][14] = 'i' if y < 3 else 'k'
        grid[y][15] = 'k'
    grid[0][1] = 'I'
    grid[1][0] = 'I'


def body_frame(grid, rng):
    """Rows 4-15, cols 1-14: chest body with iron corner bands."""
    planks_vertical(grid, 1, 15, 4, 16, rng)
    for x in range(1, 15):
        grid[4][x] = 'O'      # shadow under the top
        grid[15][x] = 'd'     # bottom edge
    for y in range(5, 16):
        grid[y][1] = 'I'
        grid[y][2] = 'i'
        grid[y][13] = 'i'
        grid[y][14] = 'k'
    # rivets
    for y in (6, 13):
        grid[y][2] = 'I'
        grid[y][13] = 'I'
    grid[15][1] = 'i'
    grid[15][2] = 'k'
    grid[15][13] = 'k'
    grid[15][14] = 'k'
    # unused columns 0 and 15 (hidden): keep them neutral
    for y in range(4, 16):
        grid[y][0] = 'd'
        grid[y][15] = 'd'


def lid_seam(grid, row):
    for x in range(3, 13):
        grid[row][x] = 'O'
        grid[row - 1][x] = 'd' if grid[row - 1][x] != 's' else 'O'


def make_top(rng):
    g = new()
    planks_horizontal(g, 0, 16, rng, base='l', alt='h', seam='m')
    # outer frame
    for i in range(16):
        g[0][i] = 'h'
        g[i][0] = 'h'
        g[15][i] = 'd'
        g[i][15] = 'd'
    # 3x3 crafting grid, lines at 3, 6, 9, 12
    for y in range(3, 13):
        for x in range(3, 13):
            on_line = (x - 3) % 3 == 0 or (y - 3) % 3 == 0
            if on_line:
                g[y][x] = 'b'
            else:
                cx, cy = (x - 3) % 3, (y - 3) % 3
                g[y][x] = 'C' if (cx == 1 and cy == 1) else 'c'
    # iron corner brackets
    for (cx, cy, dx, dy) in ((0, 0, 1, 1), (15, 0, -1, 1), (0, 15, 1, -1), (15, 15, -1, -1)):
        for k in range(3):
            g[cy][cx + dx * k] = 'i'
            g[cy + dy * k][cx] = 'i'
        g[cy][cx] = 'I' if (dx == 1 and dy == 1) else ('k' if (dx == -1 and dy == -1) else 'i')
        g[cy + dy][cx + dx] = 'k'
    # golden link stud in the middle of each edge (ties the top to the chest's latch)
    for (x, y) in ((7, 1), (8, 1), (7, 14), (8, 14), (1, 7), (1, 8), (14, 7), (14, 8)):
        g[y][x] = 'G'
    g[1][7] = 'Y'
    g[7][1] = 'Y'
    return g


def make_front(rng):
    g = new()
    slab_edge(g)
    body_frame(g, rng)
    lid_seam(g, 9)
    # latch plate (the model also adds a 1 px deep latch element on top of these pixels)
    for y in range(7, 11):
        for x in range(6, 10):
            g[y][x] = 'O'
    for y in range(7, 11):
        for x in range(7, 9):
            g[y][x] = 'G'
    g[7][7] = 'Y'
    g[7][8] = 'Y'
    g[10][7] = 'g'
    g[10][8] = 'g'
    g[9][7] = 'g'   # key hole
    return g


def make_side(rng):
    g = new()
    slab_edge(g)
    body_frame(g, rng)
    lid_seam(g, 9)
    # carrying handle
    for x in range(6, 10):
        g[11][x] = 'k'
        g[10][x] = 'i'
    g[10][6] = 'I'
    g[11][5] = 'k'
    g[11][10] = 'k'
    g[10][5] = 'i'
    g[10][10] = 'i'
    return g


def make_back(rng):
    g = new()
    slab_edge(g)
    body_frame(g, rng)
    lid_seam(g, 9)
    # hinges
    for hx in (4, 10):
        for y in range(8, 11):
            g[y][hx] = 'i'
            g[y][hx + 1] = 'k'
        g[8][hx] = 'I'
    return g


def make_bottom(rng):
    g = new()
    planks_horizontal(g, 0, 16, rng, base='m', alt='l', seam='d')
    for i in range(16):
        g[0][i] = 'd'
        g[i][0] = 'd'
        g[15][i] = 'O'
        g[i][15] = 'O'
    return g


def main(out):
    out = Path(out)
    out.mkdir(parents=True, exist_ok=True)
    makers = {
        'linked_crafting_table_top': make_top,
        'linked_crafting_table_front': make_front,
        'linked_crafting_table_side': make_side,
        'linked_crafting_table_back': make_back,
        'linked_crafting_table_bottom': make_bottom,
    }
    for name, fn in makers.items():
        rng = random.Random(name)
        save(fn(rng), out / f'{name}.png')
        print('wrote', out / f'{name}.png')


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else 'src/main/resources/assets/linkedcrafting/textures/block')
