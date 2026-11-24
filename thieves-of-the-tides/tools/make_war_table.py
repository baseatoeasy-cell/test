"""The war table of the legendary fortress: texture atlas (64x64), the two half models, the blockstate, the item model,
and a preview (isometric) to check the shape before it goes into the game."""
import json
import math
import os
import random

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "thieves_tides")
TEX = os.path.join(ROOT, "textures", "block", "war_table.png")
S = 4  # pixels per model unit in the atlas (64 px = 16 units)

# atlas regions, in model units (u0, v0, u1, v1)
R = {
    "map_l": (0, 0, 8, 6), "map_r": (8, 0, 16, 6),
    "wood": (0, 6, 8, 10), "leg": (8, 6, 12, 10),
    "brass": (12, 6, 14, 8), "ink": (14, 6, 16, 8),
    "red": (12, 8, 13, 9), "blue": (13, 8, 14, 9), "white": (14, 8, 16, 10),
    "wax": (12, 9, 13, 10), "flame": (13, 9, 14, 10),
    "scroll": (0, 10, 8, 12), "iron": (8, 10, 10, 11), "dark": (10, 10, 12, 11),
}


def paint():
    rnd = random.Random(7)
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = im.load()

    def fill(region, fn):
        u0, v0, u1, v1 = region
        for y in range(v0 * S, v1 * S):
            for x in range(u0 * S, u1 * S):
                px[x, y] = fn(x - u0 * S, y - v0 * S)

    # dark oak planks: boards 4 px wide, grain, joints
    def wood(x, y):
        board = y // 4
        base = [(74, 50, 30), (66, 44, 26), (80, 55, 33), (70, 47, 28)][board % 4]
        n = rnd.randint(-6, 6)
        if y % 4 == 3:
            return (44, 29, 17, 255)
        if (x + board * 7) % 13 == 0:
            n -= 12
        return (base[0] + n, base[1] + n, base[2] + n, 255)
    fill(R["wood"], wood)

    def leg(x, y):
        n = rnd.randint(-5, 5) + (-10 if x % 4 == 0 else 0)
        return (60 + n, 40 + n, 24 + n, 255)
    fill(R["leg"], leg)

    def flat(c, k=6):
        return lambda x, y: tuple(max(0, min(255, v + rnd.randint(-k, k))) for v in c) + (255,)
    fill(R["brass"], flat((196, 160, 70), 12))
    fill(R["ink"], flat((24, 24, 30), 4))
    fill(R["red"], flat((168, 36, 32)))
    fill(R["blue"], flat((40, 64, 150)))
    fill(R["white"], flat((228, 224, 210), 5))
    fill(R["wax"], flat((236, 228, 200), 4))
    fill(R["flame"], lambda x, y: (255, 200 - y * 8, 60, 255) if 1 <= x <= 2 else (255, 150, 40, 255))
    fill(R["iron"], flat((120, 122, 128)))
    fill(R["dark"], flat((40, 30, 20)))

    def scroll(x, y):
        n = rnd.randint(-8, 8)
        edge = -30 if y in (0, 7) else 0
        return (214 + n + edge, 196 + n + edge, 150 + n + edge, 255)
    fill(R["scroll"], scroll)

    # the sea chart, 64 x 24 px over both halves: parchment, sea, an island chain, rhumb lines, a route, a rose
    W, H = 64, 24
    chart = Image.new("RGBA", (W, H))
    cp = chart.load()
    land = set()
    blobs = [(10, 7, 6), (20, 16, 5), (38, 9, 7), (52, 17, 6), (47, 5, 3), (27, 6, 3)]
    for y in range(H):
        for x in range(W):
            for (bx, by, r) in blobs:
                wob = 1.3 * math.sin(x * 1.7 + y * 0.9) + math.cos(x * 0.6 - y * 1.3)
                if (x - bx) ** 2 + ((y - by) * 1.3) ** 2 < (r + wob) ** 2:
                    land.add((x, y))
    for y in range(H):
        for x in range(W):
            n = rnd.randint(-7, 7)
            if (x, y) in land:
                coast = any((x + dx, y + dy) not in land for dx in (-1, 0, 1) for dy in (-1, 0, 1))
                c = (120, 96, 60) if coast else (178 + n, 160 + n, 104 + n)
                if not coast and (x * 3 + y * 5) % 11 == 0:
                    c = (110, 130, 70)             # woods
            else:
                c = (196 + n, 190 + n, 158 + n)  # sea: pale parchment
                near = any((x + dx, y + dy) in land for dx in (-2, -1, 0, 1, 2) for dy in (-2, -1, 0, 1, 2))
                if near:
                    c = (150 + n, 172 + n, 170 + n)
            if x in (0, W - 1) or y in (0, H - 1):
                c = (96, 72, 44)
            cp[x, y] = c + (255,)
    d = ImageDraw.Draw(chart)
    # rhumb lines from a compass rose
    rx, ry = 31, 15
    for a in range(0, 360, 45):
        ex, ey = rx + 40 * math.cos(math.radians(a)), ry + 40 * math.sin(math.radians(a))
        for t in range(0, 60):
            x, y = int(rx + (ex - rx) * t / 60), int(ry + (ey - ry) * t / 60)
            if 0 < x < W - 1 and 0 < y < H - 1 and t % 3 == 0:
                r, g, b, _ = cp[x, y]
                cp[x, y] = (r - 30, g - 30, b - 30, 255)
    for (dx, dy) in ((0, -3), (0, 3), (-3, 0), (3, 0)):
        d.line([(rx, ry), (rx + dx, ry + dy)], fill=(120, 30, 26, 255))
    cp[rx, ry] = (230, 190, 60, 255)
    # a dotted route and a red cross: the pirates' haven
    route = [(6, 18), (14, 12), (24, 11), (33, 13), (44, 13), (56, 9)]
    for (a, b) in zip(route, route[1:]):
        for t in range(0, 12):
            x = int(a[0] + (b[0] - a[0]) * t / 12)
            y = int(a[1] + (b[1] - a[1]) * t / 12)
            if t % 2 == 0 and (x, y) not in land:
                cp[x, y] = (150, 30, 26, 255)
    for k in (-1, 0, 1):
        cp[56 + k, 9 + k] = (180, 20, 20, 255)
        cp[56 + k, 9 - k] = (180, 20, 20, 255)
    im.paste(chart.crop((0, 0, 32, 24)), (0, 0))
    im.paste(chart.crop((32, 0, 64, 24)), (32, 0))
    os.makedirs(os.path.dirname(TEX), exist_ok=True)
    im.save(TEX)
    return im


def uv(region, face_w, face_h):
    """A face takes a stretch of a region (from its corner), so small faces get small texture pieces."""
    u0, v0, u1, v1 = region
    return [u0, v0, min(u1, u0 + max(0.25, face_w)), min(v1, v0 + max(0.25, face_h))]


def box(frm, to, tex, faces=None, up=None, rot=None):
    (x0, y0, z0), (x1, y1, z1) = frm, to
    sx, sy, sz = x1 - x0, y1 - y0, z1 - z0
    f = {
        "north": {"uv": uv(R[tex], sx, sy), "texture": "#t"},
        "south": {"uv": uv(R[tex], sx, sy), "texture": "#t"},
        "west": {"uv": uv(R[tex], sz, sy), "texture": "#t"},
        "east": {"uv": uv(R[tex], sz, sy), "texture": "#t"},
        "up": {"uv": list(R[up]) if up else uv(R[tex], sx, sz), "texture": "#t"},
        "down": {"uv": uv(R[tex], sx, sz), "texture": "#t"},
    }
    if faces:
        f = {k: v for k, v in f.items() if k in faces}
    e = {"from": list(frm), "to": list(to), "faces": f}
    if rot:
        e["rotation"] = rot
    return e


def half(foot):
    """One half of the table, drawn for facing south (the commander south of it). Foot: west half; head: east half."""
    el = []
    el.append(box((0, 12, 1), (16, 14, 15), "wood"))                       # the board
    el.append(box((0, 10, 1.5), (16, 12, 2.5), "wood"))                    # aprons
    el.append(box((0, 10, 13.5), (16, 12, 14.5), "wood"))
    lx = (1, 3) if foot else (13, 15)
    el.append(box((lx[0], 10, 2.5), (lx[0] + 1, 12, 13.5), "wood"))       # end apron
    for z in ((2, 4), (12, 14)):                                           # turned legs
        el.append(box((lx[0], 0, z[0]), (lx[1], 1.5, z[1]), "leg"))
        el.append(box((lx[0] + 0.4, 1.5, z[0] + 0.4), (lx[1] - 0.4, 10, z[1] - 0.4), "leg"))
    el.append(box((lx[0] + 0.5, 2.5, 4), (lx[1] - 0.5, 3.5, 12), "leg"))   # stretcher
    el.append(box((0, 3, 7.5), (16, 4, 8.5), "leg"))                       # long rail between the ends
    # the chart over the board, wider than one block: left part, right part
    if foot:
        el.append(box((1, 14, 2), (16, 14.1, 14), "map_l", faces=("up",), up="map_l"))
        # compass (brass bowl, needle), inkwell and quill, a candle
        el.append(box((4, 14, 9), (7, 14.7, 12), "brass"))
        el.append(box((5.3, 14.7, 9.8), (5.7, 14.8, 11.2), "red"))
        el.append(box((11, 14, 3), (13, 15.6, 5), "ink"))
        el.append(box((11.9, 15.6, 3.8), (12.3, 19.5, 4.2), "white", rot={"origin": [12, 15.6, 4], "axis": "z", "angle": -22.5}))
        el.append(box((2.4, 14, 3), (3.6, 14.4, 4.2), "brass"))
        el.append(box((2.6, 14.4, 3.2), (3.4, 17.4, 4.0), "wax"))
        el.append(box((2.85, 17.4, 3.45), (3.15, 18.2, 3.75), "flame"))
    else:
        el.append(box((0, 14, 2), (15, 14.1, 14), "map_r", faces=("up",), up="map_r"))
        for (x, z, c) in ((3, 5, "red"), (9, 9, "blue"), (6, 10.5, "blue")):  # ship tokens: hull, mast, sail
            el.append(box((x, 14.1, z), (x + 2.6, 14.9, z + 1.2), c))
            el.append(box((x + 1.1, 14.9, z + 0.4), (x + 1.5, 16.9, z + 0.8), "dark"))
            el.append(box((x + 0.5, 15.4, z + 0.5), (x + 2.1, 16.6, z + 0.7), "white"))
        el.append(box((2, 14.1, 11.5), (9, 15.1, 12.5), "scroll"))             # a rolled chart
        el.append(box((10.5, 14.1, 3), (10.9, 14.4, 7), "iron", rot={"origin": [10.7, 14.2, 3], "axis": "y", "angle": 22.5}))  # dividers
        el.append(box((11.5, 14.1, 3), (11.9, 14.4, 7), "iron", rot={"origin": [11.7, 14.2, 3], "axis": "y", "angle": -22.5}))
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {"t": "thieves_tides:block/war_table", "particle": "thieves_tides:block/war_table"}, "elements": el}


def write():
    paint()
    models = os.path.join(ROOT, "models", "block")
    foot, head = half(True), half(False)
    json.dump(foot, open(os.path.join(models, "war_table_foot.json"), "w"), separators=(",", ":"))
    json.dump(head, open(os.path.join(models, "war_table_head.json"), "w"), separators=(",", ":"))
    variants = {}
    for facing, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
        for part in ("foot", "head"):
            v = {"model": "thieves_tides:block/war_table_" + part}
            if y:
                v["y"] = y
            variants["facing=%s,part=%s" % (facing, part)] = v
    json.dump({"variants": variants}, open(os.path.join(ROOT, "blockstates", "war_table.json"), "w"), indent=1)
    # the item: both halves side by side (the head shifted one block east), shrunk to fit
    el = [dict(e) for e in foot["elements"]]
    for e in head["elements"]:
        e = json.loads(json.dumps(e))
        e["from"][0] += 16
        e["to"][0] += 16
        if "rotation" in e:
            e["rotation"]["origin"][0] += 16
        el.append(e)
    item = {"textures": foot["textures"], "elements": el,
            "display": {"gui": {"rotation": [30, 225, 0], "translation": [3.5, 1.5, 0], "scale": [0.36, 0.36, 0.36]},
                        "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
                        "fixed": {"rotation": [0, 0, 0], "translation": [4, 0, 0], "scale": [0.4, 0.4, 0.4]},
                        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.25, 0.25, 0.25]},
                        "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.25, 0.25, 0.25]}}}
    json.dump(item, open(os.path.join(ROOT, "models", "item", "war_table.json"), "w"), separators=(",", ":"))
    return foot, head


def preview(foot, head, out="/tmp/war_table.png"):
    """Isometric view of both halves (facing south: we look from the south-east, above)."""
    atlas = Image.open(TEX).convert("RGBA")

    def colour(face, tex_uv):
        u0, v0, u1, v1 = tex_uv
        crop = atlas.crop((int(u0 * S), int(v0 * S), max(int(u0 * S) + 1, int(u1 * S)), max(int(v0 * S) + 1, int(v1 * S))))
        if face == "up" and (u1 - u0) >= 6:
            return crop                         # the chart drawn as a picture
        c = crop.resize((1, 1), Image.LANCZOS).getpixel((0, 0))
        shade = {"up": 1.0, "south": 0.8, "east": 0.65, "north": 0.6, "west": 0.6, "down": 0.4}[face]
        return tuple(int(v * shade) for v in c[:3])
    scale = 14
    img = Image.new("RGB", (32 * scale + 200, 24 * scale + 200), (180, 200, 220))
    d = ImageDraw.Draw(img)

    def proj(x, y, z):
        return (100 + (x - z * 0.55) * scale * 0.95, 360 - y * scale * 0.9 + (-z) * scale * 0.45 + 16 * scale * 0.45)
    boxes = []
    for off, m in ((0, foot), (16, head)):
        for e in m["elements"]:
            (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
            boxes.append(((x0 + off, y0, z0), (x1 + off, y1, z1), e["faces"]))
    boxes.sort(key=lambda b: (b[0][1] + b[1][1]) / 2 - (b[0][2] + b[1][2]) * 0.01)
    for (x0, y0, z0), (x1, y1, z1), faces in sorted(boxes, key=lambda b: (-(b[1][2]), b[0][1])):
        polys = {
            "up": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
            "south": [(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)],
            "east": [(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)],
        }
        for face in ("south", "east", "up"):
            if face not in faces:
                continue
            c = colour(face, faces[face]["uv"])
            pts = [proj(*p) for p in polys[face]]
            if isinstance(c, Image.Image):
                d.polygon(pts, fill=c.resize((1, 1)).getpixel((0, 0))[:3])
            else:
                d.polygon(pts, fill=c, outline=(0, 0, 0))
    img.save(out)
    return out


if __name__ == "__main__":
    f, h = write()
    print(preview(f, h))
