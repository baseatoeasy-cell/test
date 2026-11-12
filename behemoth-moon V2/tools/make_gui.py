"""
Draws the Lunar Almanac GUI: an ancient tome fallen from the moon, open on two pages (300x196 on a 512x256 texture).

  - binding of midnight moon-leather strewn with tiny silver stars, worn at the edges
  - moon-silver fittings: crescent corner guards set with violet gems, spine clasps, a silver filet
  - the eight phases of the moon engraved along the top, faintly glowing runes along the margins
  - aged vellum pages: stains, foxing, deckled and darkened edges, the stack of pages, a deep gutter with stitching
  - faded violet-ink frames with crescent flourishes, a ghostly moon and constellations behind the text
  - a violet ribbon bookmark lying in the gutter

The text areas used by AlmanacScreen (x 22..136 and 164..278, y 18..164, page numbers at y 172) stay clear.

    python tools/make_gui.py

Needs numpy and Pillow. Output: src/main/resources/assets/behemothmoon/textures/gui/almanac.png
"""
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "behemothmoon", "textures", "gui", "almanac.png")
W, H = 300, 196
rng = np.random.default_rng(1969)
YY, XX = np.mgrid[0:H, 0:W]


def hexa(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], dtype=float)


def noise(cell, seed):
    """Smooth value noise in 0..1 over the whole book."""
    r = np.random.default_rng(seed)
    gh, gw = int(H / cell) + 3, int(W / cell) + 3
    grid = r.random((gh, gw))
    ys, xs = np.arange(H) / cell, np.arange(W) / cell
    y0, x0 = np.floor(ys).astype(int), np.floor(xs).astype(int)
    fy, fx = ys - y0, xs - x0
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a, b = grid[np.ix_(y0, x0)], grid[np.ix_(y0, x0 + 1)]
    c, d = grid[np.ix_(y0 + 1, x0)], grid[np.ix_(y0 + 1, x0 + 1)]
    top = a + (b - a) * fx[None, :]
    bot = c + (d - c) * fx[None, :]
    return top + (bot - top) * fy[:, None]


# palette
LEATHER_DARK, LEATHER, LEATHER_LIGHT = hexa("0e0f22"), hexa("1b1f3d"), hexa("343a66")
SILVER_DARK, SILVER, SILVER_LIGHT = hexa("4b5068"), hexa("9aa2c0"), hexa("e3e8f8")
GEM, GEM_LIGHT = hexa("9b4dff"), hexa("f0c8ff")
RUNE = hexa("8e63e8")
VELLUM, VELLUM_OLD, VELLUM_EDGE = hexa("eee2c4"), hexa("dcc9a0"), hexa("a88a5c")
INK_VIOLET = hexa("6a4a7e")
INK_SEPIA = hexa("7a5a3e")
RIBBON_DARK, RIBBON, RIBBON_LIGHT = hexa("3a1460"), hexa("6c2fb0"), hexa("a46ee0")

LEFT_PAGE = (10, 149)
RIGHT_PAGE = (151, 290)
PAGE_TOP, PAGE_BOTTOM = 8, 188


def blend(img, mask, color, alpha):
    """Mixes color into img where mask, by alpha (scalar or array)."""
    a = np.where(mask, alpha, 0.0)
    img[..., :3] = img[..., :3] * (1 - a[..., None]) + color * a[..., None]


def draw_circle(mask_out, cx, cy, r, ring=None):
    d = np.hypot(XX - cx, YY - cy)
    if ring is None:
        mask_out |= d <= r
    else:
        mask_out |= (d <= r) & (d > r - ring)


def line(mask, x0, y0, x1, y1):
    n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
    for t in np.linspace(0, 1, n):
        x, y = int(round(x0 + (x1 - x0) * t)), int(round(y0 + (y1 - y0) * t))
        if 0 <= x < W and 0 <= y < H:
            mask[y, x] = True


# ------------------------------------------------------------------ binding

def cover(img):
    r = 7
    inside = np.ones((H, W), bool)
    for cx, cy in [(r, r), (W - 1 - r, r), (r, H - 1 - r), (W - 1 - r, H - 1 - r)]:
        corner = ((XX < r) if cx == r else (XX > W - 1 - r)) & ((YY < r) if cy == r else (YY > H - 1 - r))
        inside &= ~(corner & (np.hypot(XX - cx, YY - cy) > r))
    n = 0.6 * noise(9, 1) + 0.4 * noise(3, 2)
    col = LEATHER_DARK * (1 - n[..., None]) + LEATHER_LIGHT * n[..., None] * 0.8
    col = col * 0.5 + LEATHER * 0.5
    col += rng.normal(0, 3.0, (H, W))[..., None]                       # grain
    # worn edges: lighter scuffs along the border
    edge_dist = np.minimum.reduce([XX, YY, W - 1 - XX, H - 1 - YY])
    wear = np.clip(1 - edge_dist / 5.0, 0, 1) * (noise(4, 3) > 0.55)
    col = col * (1 - 0.35 * wear[..., None]) + LEATHER_LIGHT * 0.35 * wear[..., None]
    # tiny silver stars embedded in the leather
    stars = (rng.random((H, W)) < 0.012) & (noise(6, 4) > 0.35)
    col[stars] = col[stars] * 0.3 + SILVER_LIGHT * 0.7
    img[..., :3] = np.where(inside[..., None], col, 0)
    img[..., 3] = np.where(inside, 255, 0)
    # dark outline and a bevel
    edge = inside & ~(np.roll(inside, 1, 0) & np.roll(inside, -1, 0) & np.roll(inside, 1, 1) & np.roll(inside, -1, 1))
    img[edge, :3] = hexa("05060f")
    bevel = inside & ~edge & (edge_dist == 1)
    blend(img, bevel & (YY < H / 2), LEATHER_LIGHT, 0.6)
    blend(img, bevel & (YY >= H / 2), LEATHER_DARK, 0.6)
    # silver filet just inside the border
    filet = inside & ((((XX == 3) | (XX == W - 4)) & (YY >= 3) & (YY <= H - 4)) |
                      (((YY == 3) | (YY == H - 4)) & (XX >= 3) & (XX <= W - 4)))
    blend(img, filet, SILVER, 0.75)
    return inside


def moon_phases(img):
    """The eight phases of the moon engraved in silver along the top edge, four on each side of the spine clasp."""
    xs = [108, 118, 128, 138, 162, 172, 182, 192]
    cy, r = 4.0, 2.6
    for i, cx in enumerate(xs):
        p = i / 8.0
        dx, dy = XX - cx, YY - cy
        disc = np.hypot(dx, dy) <= r
        half = np.sqrt(np.clip(r * r - dy * dy, 0, None))
        k = np.cos(2 * np.pi * p)
        lit = disc & ((dx > half * k) if p <= 0.5 else (dx < -half * k))
        img[disc, :3] = SILVER_DARK * 0.75
        img[lit, :3] = SILVER_LIGHT


def runes(img):
    """Faintly glowing runes engraved down the left and right margins of the cover."""
    glyphs = [["#.#", ".#.", "#.#", ".#.", "#.#"], ["##.", "#..", "###", "..#", ".##"], ["#.#", "###", "..#", "###", "#.#"],
              [".#.", "###", ".#.", "#.#", ".#."], ["###", "#.#", "#..", "#.#", "###"], ["#..", "##.", "#.#", ".##", "..#"]]

    def stamp(gx, gy, g):
        for yy, row in enumerate(g):
            for xx, ch in enumerate(row):
                if ch == "#":
                    x, y = gx + xx, gy + yy
                    img[y, x, :3] = img[y, x, :3] * 0.3 + RUNE * 0.7
                    for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        px, py = x + ddx, y + ddy
                        if 0 <= px < W and 0 <= py < H:
                            img[py, px, :3] = img[py, px, :3] * 0.88 + RUNE * 0.12
    for k, gy in enumerate(range(26, H - 30, 14)):
        stamp(4, gy, glyphs[k % len(glyphs)])
        stamp(W - 7, gy, glyphs[(k + 3) % len(glyphs)])


def corner_guards(img):
    """Moon-silver corner guards: a bevelled plate with an engraved crescent, a filigree line and a violet gem."""
    for cx, cy, sx, sy in [(0, 0, 1, 1), (W - 1, 0, -1, 1), (0, H - 1, 1, -1), (W - 1, H - 1, -1, -1)]:
        lx, ly = (XX - cx) * sx, (YY - cy) * sy                     # local coordinates from the corner
        plate = (lx >= 0) & (ly >= 0) & (lx + ly <= 17) & (img[..., 3] > 0)
        n = noise(2, 11)
        col = (SILVER_DARK * (1 - n[..., None]) + SILVER_LIGHT * n[..., None]) * 0.35 + SILVER * 0.65
        col *= np.clip(1.08 - (lx + ly) / 40.0, 0.7, 1.1)[..., None]
        img[plate, :3] = col[plate]
        img[plate & (lx + ly == 17), :3] = SILVER_DARK * 0.6                      # outer rim (shadow)
        img[plate & (lx + ly == 16), :3] = SILVER_LIGHT                           # bevel highlight
        img[plate & (lx + ly == 12), :3] = SILVER_DARK * 0.8                      # engraved filigree line
        for k in range(2, 11, 3):                                                 # tiny studs on the line
            img[plate & (lx == k) & (ly == 12 - k), :3] = SILVER_LIGHT
        moon = (np.hypot(lx - 6.5, ly - 6.5) <= 2.9) & ~(np.hypot(lx - 7.8, ly - 5.4) <= 2.4)
        img[moon & plate, :3] = SILVER_DARK * 0.5
        gem = (lx >= 2) & (lx <= 3) & (ly >= 2) & (ly <= 3)
        img[gem, :3] = GEM
        img[gem & (lx == 2) & (ly == 2), :3] = GEM_LIGHT


def spine_clasps(img):
    for top in (True, False):
        y0, y1 = (0, 9) if top else (H - 9, H)
        clasp = (XX >= 143) & (XX <= 157) & (YY >= y0) & (YY < y1) & (img[..., 3] > 0)
        n = noise(2, 21 if top else 22)
        col = (SILVER_DARK * (1 - n[..., None]) + SILVER_LIGHT * n[..., None]) * 0.5 + SILVER * 0.5
        img[clasp, :3] = col[clasp]
        border = clasp & ((XX == 143) | (XX == 157) | (YY == y0) | (YY == y1 - 1))
        img[border, :3] = SILVER_DARK * 0.7
        gy = 4 if top else H - 5
        gem = (np.abs(XX - 150) <= 1) & (np.abs(YY - gy) <= 1)
        img[gem, :3] = GEM
        img[(XX == 149) & (YY == gy - 1), :3] = GEM_LIGHT


# ------------------------------------------------------------------ pages

def pages(img):
    stain = 0.55 * noise(14, 31) + 0.3 * noise(5, 32) + 0.15 * noise(2, 33)
    deckle = noise(1.5, 34)
    for (x0, x1), spine_right in ((LEFT_PAGE, True), (RIGHT_PAGE, False)):
        outer_x = x0 if spine_right else x1 - 1
        # the stack of pages under the top one (outer side and bottom), 1 px steps
        for k in (3, 2, 1):
            sx0 = x0 - k if spine_right else x0
            sx1 = x1 if spine_right else x1 + k
            stack = (XX >= sx0) & (XX < sx1) & (YY >= PAGE_TOP + 1) & (YY < PAGE_BOTTOM + k)
            img[stack, :3] = (VELLUM_EDGE if k % 2 else VELLUM_OLD * 0.9)
        # the top page, with a slightly ragged (deckled) outer and bottom edge
        dist_outer = (XX - x0) if spine_right else (x1 - 1 - XX)
        dist_bottom = PAGE_BOTTOM - 1 - YY
        ragged = ((dist_outer >= 0) & (dist_outer < 1) & (deckle > 0.7)) | ((dist_bottom >= 0) & (dist_bottom < 1) & (deckle > 0.72))
        page = (XX >= x0) & (XX < x1) & (YY >= PAGE_TOP) & (YY < PAGE_BOTTOM) & ~ragged
        # vellum: lighter in the middle, aged and stained towards the edges
        to_edge = np.minimum.reduce([np.maximum(dist_outer, 0), np.maximum(YY - PAGE_TOP, 0), np.maximum(dist_bottom, 0)])
        age = np.clip(1 - to_edge / 14.0, 0, 1) ** 1.5
        col = VELLUM * (1 - age[..., None]) + VELLUM_OLD * age[..., None]
        col *= (0.95 + 0.08 * stain)[..., None]
        col += rng.normal(0, 1.6, (H, W))[..., None]
        burnt = np.clip(1 - to_edge / 3.0, 0, 1)
        col = col * (1 - 0.45 * burnt[..., None]) + VELLUM_EDGE * 0.45 * burnt[..., None]
        # the gutter: the page curves down into the spine
        dist_spine = (x1 - 1 - XX) if spine_right else (XX - x0)
        gutter = np.clip(1 - dist_spine / 13.0, 0, 1) ** 2
        col *= (1 - 0.32 * gutter)[..., None]
        img[page, :3] = col[page]
        # foxing: a few small age spots (kept rare and pale)
        fox = page & (rng.random((H, W)) < 0.0035)
        blend(img, fox, VELLUM_EDGE, 0.35)
        # a couple of faint water rings near the outer edge
        for _ in range(2):
            cx = x0 + 18 if spine_right else x1 - 18
            cy = rng.integers(40, 160)
            ring = np.zeros((H, W), bool)
            draw_circle(ring, cx + rng.integers(-6, 6), cy, rng.integers(9, 14), ring=1.2)
            blend(img, ring & page, VELLUM_EDGE, 0.12)
    # the spine: a dark crease with the binding thread
    img[PAGE_TOP - 1:PAGE_BOTTOM + 1, 149:151, :3] = hexa("1a1028")
    for y in range(PAGE_TOP + 4, PAGE_BOTTOM - 3, 7):
        img[y:y + 3, 149, :3] = hexa("b9a6d8")
        img[y + 1, 150, :3] = hexa("8a76b0")


def page_ink(img):
    """Faded violet-ink frames, crescent flourishes and medallions, a ghost moon and constellations."""
    for (x0, x1) in (LEFT_PAGE, RIGHT_PAGE):
        fx0, fx1 = x0 + 6, x1 - 7          # outer frame: 16..142 and 157..283
        fy0, fy1 = 12, 167
        frame = np.zeros((H, W), bool)
        for (a, b) in ((0, 0), (2, 2)):
            frame |= ((XX == fx0 + a) | (XX == fx1 - b)) & (YY >= fy0 + a) & (YY <= fy1 - b)
            frame |= ((YY == fy0 + a) | (YY == fy1 - b)) & (XX >= fx0 + a) & (XX <= fx1 - b)
        cx = (fx0 + fx1) / 2
        gap = (np.abs(XX - cx) <= 6) & (YY <= fy0 + 3)          # leave room for the medallion
        blend(img, frame & ~gap, INK_VIOLET, 0.55)
        # crescent flourishes in the frame corners
        for (px, py, sx, sy) in ((fx0, fy0, 1, 1), (fx1, fy0, -1, 1), (fx0, fy1, 1, -1), (fx1, fy1, -1, -1)):
            m = np.zeros((H, W), bool)
            draw_circle(m, px + 1.5 * sx, py + 1.5 * sy, 3.4)
            cut = np.zeros((H, W), bool)
            draw_circle(cut, px + 2.8 * sx, py + 0.6 * sy, 3.0)
            blend(img, m & ~cut, INK_VIOLET, 0.8)
        # medallion: a little moon at the top centre of each page
        med = np.zeros((H, W), bool)
        draw_circle(med, cx, fy0 + 1, 4.2, ring=1.2)
        blend(img, med, INK_VIOLET, 0.8)
        moon = np.zeros((H, W), bool)
        draw_circle(moon, cx, fy0 + 1, 2.4)
        shade = np.zeros((H, W), bool)
        draw_circle(shade, cx + 1.4, fy0, 2.2)
        blend(img, moon & ~shade, hexa("b08ad0"), 0.9)
        # flourishes either side of the page number
        num_y = 176
        for side in (-1, 1):
            seg = (YY == num_y) & (np.abs(XX - (cx + side * 28)) <= 6)
            blend(img, seg, INK_SEPIA, 0.45)
            dot = (np.abs(XX - (cx + side * 37)) <= 0) & (YY == num_y)
            blend(img, dot, INK_VIOLET, 0.7)
        # ghost moon behind the text: a ring with a few craters, very faint so the text stays easy to read
        gm = np.zeros((H, W), bool)
        mx, my = cx, 92
        draw_circle(gm, mx, my, 34, ring=1.0)
        blend(img, gm, INK_VIOLET, 0.12)
        for (ox, oy, rr) in ((-12, -10, 6), (9, -14, 4), (14, 8, 7), (-6, 14, 5), (-18, 6, 3), (2, 0, 3)):
            cr = np.zeros((H, W), bool)
            draw_circle(cr, mx + ox, my + oy, rr, ring=1.0)
            blend(img, cr, INK_VIOLET, 0.07)
        # constellations in the corners of the frame
        r2 = np.random.default_rng(int(x0) * 7 + 3)
        for (ax, ay) in ((fx0 + 10, fy0 + 12), (fx1 - 30, fy1 - 22)):
            pts = [(ax + r2.integers(0, 22), ay + r2.integers(0, 14)) for _ in range(5)]
            ln = np.zeros((H, W), bool)
            for (p, q) in zip(pts, pts[1:]):
                line(ln, p[0], p[1], q[0], q[1])
            blend(img, ln, INK_VIOLET, 0.08)
            for (sx, sy) in pts:
                st = (np.abs(XX - sx) + np.abs(YY - sy)) <= 1
                blend(img, st, INK_VIOLET, 0.22)


def ribbon(img):
    """A violet satin ribbon bookmark lying in the gutter of the right page, its tail forked."""
    x0, x1 = 152, 158
    top, end = 6, 74
    body = (XX >= x0) & (XX < x1) & (YY >= top) & (YY < end)
    fork = (YY >= end - 6) & (YY < end) & (np.abs(XX - (x0 + x1 - 1) / 2) < (YY - (end - 6)) * 0.55)
    body &= ~fork
    shadow = (XX >= x1) & (XX < x1 + 2) & (YY >= PAGE_TOP) & (YY < end - 1)
    blend(img, shadow, hexa("5a4a3a"), 0.35)
    t = (XX - x0) / (x1 - x0 - 1)
    col = RIBBON_DARK[None, None, :] * np.ones((H, W, 1))
    col = np.where((t < 0.3)[..., None], RIBBON_DARK * 0.6 + RIBBON * 0.4, col)
    col = np.where(((t >= 0.3) & (t < 0.75))[..., None], RIBBON, col)
    col = np.where((t >= 0.75)[..., None], RIBBON_LIGHT, col)
    sheen = (noise(3, 41) > 0.6)
    col = np.where(sheen[..., None], col * 1.12, col)
    img[body, :3] = np.clip(col[body], 0, 255)
    img[body, 3] = 255
    # a small embroidered crescent near the tail
    moon = (np.hypot(XX - 155, YY - (end - 12)) <= 2.2) & ~(np.hypot(XX - 156.2, YY - (end - 13)) <= 1.9)
    img[moon & body, :3] = hexa("e9d7ff")


def main():
    img = np.zeros((H, W, 4))
    cover(img)
    moon_phases(img)
    runes(img)
    pages(img)
    page_ink(img)
    ribbon(img)
    corner_guards(img)
    spine_clasps(img)
    out = np.zeros((256, 512, 4))
    out[:H, :W] = img
    out = np.clip(out, 0, 255).astype(np.uint8)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    Image.fromarray(out, "RGBA").save(OUT)
    print(os.path.relpath(OUT, ROOT))


if __name__ == "__main__":
    main()
