"""v2.36.0 - pictures and data of the scout's quest: the HUD's arrow, her dead lantern, the advancement."""
import json, os
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, "..", "..", "src", "main", "resources"); A = os.path.join(RES, "assets", "behemothmoon"); D = os.path.join(RES, "data", "behemothmoon"); M = "behemothmoon"
# the arrow: a jade point rimmed with gold, 32 px, pointing up
im = Image.new("RGBA", (32, 32)); d = ImageDraw.Draw(im); K, G, g, J, j, W = (6, 30, 30, 255), (232, 196, 104, 255), (178, 132, 58, 255), (92, 240, 208, 255), (36, 168, 150, 255), (226, 255, 246, 255)
d.polygon([(16, 0), (29, 27), (16, 21), (3, 27)], fill=K); d.polygon([(16, 2), (27, 25), (16, 19), (5, 25)], fill=G); d.polygon([(16, 2), (16, 19), (5, 25)], fill=g)
d.polygon([(16, 7), (22, 20), (16, 16), (10, 20)], fill=J); d.polygon([(16, 7), (16, 16), (10, 20)], fill=j); d.line([(16, 8), (19, 14)], fill=W); im.save(os.path.join(A, "textures", "gui", "cap_ilun.png"))
# her lantern: the watch lantern's own picture, its light gone, a scarlet shard in the glass
s = Image.open(os.path.join(A, "textures", "item", "lanterne_de_releve.png")).convert("RGBA").crop((17, 0, 45, 28))       # (the lantern alone, off its stand)
q = s.load()
for y in range(s.height):
    for x in range(s.width):
        if y > 25 or y > 21 and abs(x - 14.5) > 12 - (y - 21) * 1.9 or y > 17 and not 3 <= x <= 25:
            q[x, y] = (0, 0, 0, 0)
s = s.resize((56, 56), 0); t = Image.new("RGBA", (64, 64)); t.paste(s, (4, 5)); s = t; o = Image.new("RGBA", s.size)
for y in range(s.height):
    for x in range(s.width):
        r, gg, b, a = s.getpixel((x, y)); l = (r + gg + b) / 3; cold = gg > r + 18 and b > r + 10; k = .34 if cold or l > 200 else .66
        o.putpixel((x, y), (int((r * .5 + l * .5) * k), int((gg * .5 + l * .5) * k), int((b * .5 + l * .5) * k * 1.06), a))
u = s.width / 64; d = ImageDraw.Draw(o); P = lambda *p: [(x * u, y * u) for x, y in p]
box = s.getbbox(); cx, cy = (box[0] + box[2]) / 2 / u - 1, (box[1] + box[3]) / 2 / u + 6
d.polygon(P((cx - 3, cy + 11), (cx + 2, cy - 1), (cx + 15, cy - 17), (cx + 9, cy + 1), (cx + 1, cy + 12)), fill=(38, 6, 12, 255))
d.polygon(P((cx - 1, cy + 9), (cx + 3, cy - 1), (cx + 13, cy - 14), (cx + 8, cy), (cx + 1, cy + 10)), fill=(196, 26, 40, 255)); d.polygon(P((cx + 1, cy + 6), (cx + 4, cy - 1), (cx + 13, cy - 14), (cx + 6, cy)), fill=(255, 92, 88, 255))
o.save(os.path.join(A, "textures", "item", "lanterne_eteinte.png"))


def w(p, x):
    os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(x, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)


w(f"{A}/models/item/lanterne_eteinte.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/lanterne_eteinte"}})
w(f"{D}/advancements/eclaireuse_du_gue.json", {"parent": f"{M}:behemoon", "display": {"icon": {"item": f"{M}:lanterne_de_releve"}, "title": {"translate": "advancements.behemothmoon.eclaireuse_du_gue.title"}, "description": {"translate": "advancements.behemothmoon.eclaireuse_du_gue.description"},
  "frame": "goal", "show_toast": True, "announce_to_chat": True, "hidden": False}, "criteria": {"rallumee": {"trigger": "minecraft:impossible"}}})
print("scout's quest: files written")
