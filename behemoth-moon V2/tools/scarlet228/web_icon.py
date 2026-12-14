"""v2.28.0 - the Sticky Web effect icon (Alexandre 14/12: ugly), in the style of the game's effect icons: crisp pixel
strands, a dark outline, 18x18; and the web the Tarantula throws, 16x16, for its projectile."""
import math, os
from PIL import Image

A = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "behemothmoon", "textures")


def line(px, x0, y0, x1, y1):
    dx, dy = abs(x1 - x0), -abs(y1 - y0)
    sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
    err = dx + dy
    while True:
        px.add((x0, y0))
        if x0 == x1 and y0 == y1:
            break
        e2 = 2 * err
        if e2 >= dy:
            err += dy
            x0 += sx
        if e2 <= dx:
            err += dx
            y0 += sy


def web(size, c, rings, strand, outline, knot):
    pts = set()
    R = size // 2 - 1
    ends = []
    for i in range(6):
        a = i * math.pi / 3 + math.pi / 6
        ends.append((round(c + math.cos(a) * R), round(c + math.sin(a) * R)))
        line(pts, round(c + math.cos(a) * 2), round(c + math.sin(a) * 2), *ends[-1])
    for r in rings:
        ring = []
        for i in range(6):
            a = i * math.pi / 3 + math.pi / 6
            ring.append((round(c + math.cos(a) * r), round(c + math.sin(a) * r)))
        for i in range(6):
            (x0, y0), (x1, y1) = ring[i], ring[(i + 1) % 6]
            # a strand sags a little toward the centre
            mx, my = (x0 + x1) / 2, (y0 + y1) / 2
            mx, my = round(c + (mx - c) * 0.82), round(c + (my - c) * 0.82)
            line(pts, x0, y0, mx, my)
            line(pts, mx, my, x1, y1)
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    pts = {(x, y) for x, y in pts if 0 <= x < size and 0 <= y < size}
    if outline:
        for x, y in pts:
            for dx, dy in ((1, 1), (0, 1)):
                q = (x + dx, y + dy)
                if 0 <= q[0] < size and 0 <= q[1] < size and q not in pts:
                    im.putpixel(q, outline)
    for x, y in pts:
        im.putpixel((x, y), strand)
    for q in ((c, c), (c - 1, c), (c + 1, c), (c, c - 1), (c, c + 1)):
        im.putpixel(q, knot if q == (c, c) else strand)
    return im


icon = web(18, 8, (4, 7), (236, 236, 244, 255), (34, 30, 44, 255), (255, 255, 255, 255))
icon.save(os.path.join(A, "mob_effect", "toile_collante.png"))
os.makedirs(os.path.join(A, "entity"), exist_ok=True)
proj = web(16, 7, (3, 6), (240, 240, 248, 235), None, (255, 255, 255, 255))
proj.save(os.path.join(A, "entity", "toile_de_tarantule.png"))
big = Image.new("RGBA", (18 * 8 + 16 * 8 + 8, 18 * 8), (60, 60, 60, 255))
big.paste(icon.resize((144, 144), Image.NEAREST), (0, 0), icon.resize((144, 144), Image.NEAREST))
big.paste(proj.resize((128, 128), Image.NEAREST), (152, 0), proj.resize((128, 128), Image.NEAREST))
big.save("/tmp/web_icons.png")
