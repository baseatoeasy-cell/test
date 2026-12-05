"""Mob models (Java mesh code), textures with colour/face variants, and previews. Run: python tools/make_mobs.py"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from art import ASSETS, ROOT, mix, ramp, shade  # noqa: E402
from mobkit import Cube, Part, Skin, base_parts, java_layer, pack, preview  # noqa: E402

PREV = os.environ.get("TIDES_PREVIEW", "")
SKINS = {"light": (232, 188, 150), "tan": (206, 152, 108), "brown": (154, 106, 74), "dark": (106, 72, 52), "pale": (240, 208, 180)}
HAIRS = {"black": (34, 30, 32), "brown": (88, 56, 32), "red": (156, 66, 28), "blond": (200, 164, 92), "grey": (150, 150, 152), "white": (226, 226, 222)}
GOLD, STEEL, LEATHER, FELT = (232, 186, 62), (170, 178, 192), (98, 60, 36), (34, 32, 38)
WHITE, BLACK = (232, 230, 222), (30, 28, 32)
B_BEARD, B_PONY, B_EARRING, B_FEATHER, B_PATCH, B_ONE_ARM = 1, 2, 4, 8, 16, 32

FACE = [
    "................",
    "................",
    "................",
    "................",
    "................",
    ".d............d.",
    "..bbbb....bbbb..",
    "..dddd....dddd..",
    "..WiIW....WIiW..",
    "..wiIw....wIiw..",
    ".......hd.......",
    "......dhhd......",
    ".....dnnnnd.....",
    "....dmmmmmmd....",
    ".....dLLLLd.....",
    "......dddd......",
]
# Beards painted on the face (16 px wide, rows 10..15). J dark hair, H hair, K light hair, y/Y stubble. The mouth (row 13) and the
# lower lip (row 14, x 6..9) stay visible. Size goes with rank: tier 1 < 2 < 3 < 4 (the strongest has the biggest beard).
BEARDS = {
    "stubble": ["", "y..............y", "yy............yy", "yYy...yyyy...yYy", "yYyy.y....y.yyYy", "Yyyy.yy..yy.yyyY", ".yYyyyYyyYyyyYy."],
    "mustache": ["", "", "....JHHKKHHJ....", "...JH......HJ...", "...J........J...", ""],
    "goatee": ["", "", "....JHHKKHHJ....", "....H......H....", "....JH....HJ....", ".....JHKKHJ....."],
    "short": ["J..............J", "JJ............JJ", "JHJ.JHHKKHHJ.JHJ", "JHHJH......HJHHJ", "JHHHJH....HJHHHJ", ".JHHHHKKKKHHHHJ."],
    "full": ["JJ............JJ", "JHJ..........JHJ", "JHHJJHHKKHHJJHHJ", "JHHHH......HHHHJ", "JHHHKH....HKHHHJ", "JHHHHHKKKKHHHHHJ"],
    "grand": ["JHJ..........JHJ", "JHHJ........JHHJ", "JHHHJHHKKHHJHHHJ", "JHKHH......HHKHJ", "JHHKHH....HHKHHJ", "JHHHHHKKKKHHHHHJ"],
}
BEARD_TIER = {"none": 0, "stubble": 1, "mustache": 1, "goatee": 1, "short": 2, "full": 3, "grand": 4}


def face_palette(v):
    skin = v["skin"]
    hair = v["hair"]
    return {".": skin, "l": shade(skin, 0.25), "d": shade(skin, -0.22), "D": shade(skin, -0.45), "n": shade(skin, -0.32), "h": shade(skin, 0.2),
            "w": (238, 238, 234), "W": (206, 206, 208), "i": v.get("eyes", (70, 110, 150)), "I": (26, 24, 30), "b": shade(hair, -0.1),
            "m": (92, 40, 38), "L": shade(skin, -0.12), "x": mix(skin, hair, 0.42), "H": hair, "s": (176, 96, 88), "r": mix(skin, (220, 110, 100), 0.5),
            "J": shade(hair, -0.3), "K": shade(hair, 0.22 if sum(hair) > 200 else 0.34), "y": mix(skin, hair, 0.28), "Y": mix(skin, hair, 0.45)}


def paint_head(sk, v):
    skin, hair = v["skin"], v["hair"]
    pal = face_palette(v)
    style = v.get("hairstyle", "short")
    f = sk.f("head", "front")
    f.fill(lambda x, y: sk.noise(skin, 3))
    f.rows(FACE, pal)
    if v.get("rosy"):
        f.rect(1, 10, 4, 12, pal["r"])
        f.rect(12, 10, 15, 12, pal["r"])
        f.rect(7, 10, 9, 12, pal["r"])
    if style != "bald":
        f.rect(0, 0, 16, 3, lambda x, y: sk.noise(hair, 5))
        f.rect(0, 3, 2, 6, hair)
        f.rect(14, 3, 16, 6, hair)
        for x in (3, 6, 9, 12):
            f.put(x, 3, hair)
    beard = v.get("beard", "none")
    tier = BEARD_TIER.get(beard, 0)
    if beard in BEARDS:
        f.rows(BEARDS[beard], pal, oy=10)
    if v.get("scar"):
        for i in range(6):
            f.put(11 + i // 2, 9 + i, pal["s"])
    if v.get("gold_tooth"):
        f.put(9, 13, GOLD)
        f.put(7, 13, (236, 232, 220))
    for side in ("left", "right"):
        f = sk.f("head", side)
        f.fill(lambda x, y: sk.noise(skin, 3))
        f.rect(7, 8, 10, 12, pal["d"])
        f.rect(8, 9, 9, 11, pal["n"])
        if style != "bald":
            f.rect(0, 0, 16, 5, lambda x, y: sk.noise(hair, 5))
            f.rect(5, 5, 7, 10, hair)
            f.rect(10, 5, 16, 14 if style == "long" else 9, lambda x, y: sk.noise(hair, 5))
        # jaw on the sides: the front edge of the side faces is x 0..
        if tier >= 2:
            for y in range(10 if tier >= 3 else 11, 16):
                w = 2 + (y - 9) // 2 + (1 if tier >= 3 else 0)
                for x in range(w):
                    f.put(x, y, pal["J"] if x == w - 1 else pal["H"] if (x + y) % 3 else pal["K"])
        elif beard == "stubble":
            for y in range(12, 16):
                for x in range(4):
                    f.put(x, y, pal["y"] if (x + y) % 2 else pal["Y"])
    f = sk.f("head", "back")
    f.fill(lambda x, y: sk.noise(skin, 3))
    if style != "bald":
        f.rect(0, 0, 16, 14 if style == "long" else 10, lambda x, y: sk.noise(shade(hair, -0.06 if (x + y) % 5 == 0 else 0), 5))
    sk.f("head", "top").fill(lambda x, y: sk.noise(hair if style != "bald" else skin, 5))
    sk.f("head", "bottom").fill(shade(skin, -0.25))
    # overlay layer: bandana wrap, eye patch, extra beard volume
    wrap = v.get("wrap")
    if wrap:
        wr = ramp(wrap, 5, 0.5)
        for side in ("front", "back", "left", "right"):
            f = sk.f("hat", side)
            f.rect(0, 0, 16, 5, lambda x, y: sk.noise(wr[2] if (x + y * 2) % 9 else wr[3], 2))
            f.rect(0, 4, 16, 5, wr[1])
            if side == "front":
                for x in range(16):
                    if x % 5 == 2:
                        f.put(x, 2, wr[1])
                        f.put(x + 1, 3, wr[1])
                if v.get("skull"):
                    f.rows([".www.", "wBwBw", ".www.", ".w.w."], {"w": WHITE, "B": BLACK}, ox=5, oy=1)
        sk.f("hat", "top").fill(lambda x, y: sk.noise(wr[2] if (x * 3 + y) % 9 else wr[3], 2))
    patch = v.get("patch")
    if patch:
        f = sk.f("hat", "front")
        ox = 1 if patch == "R" else 9
        f.rect(ox, 7, ox + 6, 11, BLACK)
        f.rect(ox + 1, 8, ox + 5, 10, (52, 48, 56))
        for x in range(16):
            f.put(x, 6 if patch == "R" else 6, BLACK) if (x < ox or x >= ox + 6) else None
        for side in ("left", "right", "back"):
            sk.f("hat", side).rect(0, 6, 16, 7, BLACK)
    # overlay layer: a little volume on the jaw line for tier 2+ (inner part left clear so the face shows through)
    if tier >= 2:
        f = sk.f("hat", "front")
        rows = BEARDS[beard]
        for j, line in enumerate(rows):
            for i, ch in enumerate(line):
                edge = i <= 2 or i >= 13 or j == 5
                if ch in "JHK" and edge:
                    f.put(i, 10 + j, pal[ch])
    if tier >= 3:
        paint_beard_cubes(sk, v, pal, tier)


def paint_beard_cubes(sk, v, pal, tier):
    """3D beard below the chin (tier 3) or long braided beard (tier 4): hair strands, no noise, shaped with transparency."""
    J, H, K = pal["J"], pal["H"], pal["K"]
    if sk.has("beard_chin"):
        tones = [H, K, H, J, H, K, K, H, J, H, H, K, H, J, K, H, H, J]
        jit = [0, 1, 0, 0, 1, 0, 1, 1, 0, 0, 1, 0, 0, 1, 0, 1]
        for side in ("front", "back", "left", "right", "top", "bottom"):
            f = sk.f("beard_chin", side)
            W, Hh = f.W, f.H
            for y in range(Hh):
                for x in range(W):
                    c = tones[(x * 7 + (y // 3)) % len(tones)]
                    if y >= Hh - 2:
                        c = J if c != K else H
                    if side == "front":
                        cx = (x + 0.5 - W / 2) / (W / 2)
                        bottom = Hh - (cx * cx) * Hh * (0.55 if tier == 3 else 0.4) - jit[x % len(jit)]
                        if tier == 4 and abs(cx) < 0.16 and y > Hh * 0.75:
                            bottom = Hh * 0.75
                        if y + 0.5 > bottom:
                            c = (0, 0, 0, 0)
                        elif y + 1.5 > bottom:
                            c = J
                    f.put(x, y, c)
    if sk.has("mustache"):
        for side in ("front", "back", "left", "right", "top", "bottom"):
            f = sk.f("mustache", side)
            for y in range(f.H):
                for x in range(f.W):
                    end = x < 2 or x >= f.W - 2
                    if side == "front" and end and y == 0:
                        f.put(x, y, (0, 0, 0, 0))
                        continue
                    f.put(x, y, K if (side == "front" and y == 0) else H if (x // 2) % 2 else J)
    for n in ("braid_l", "braid_r"):
        if sk.has(n):
            def fn(f, name):
                for y in range(f.H):
                    for x in range(f.W):
                        f.put(x, y, J if (x + y // 2) % 3 == 0 else H if (y // 2) % 2 else K)
            sk.all(n, fn)
    for n in ("braid_ring_l", "braid_ring_r"):
        if sk.has(n):
            solid(sk, n, GOLD, "metal")


def cloth(sk, color, x, y, folds=True):
    c = sk.noise(color, 3)
    if folds and (x % 6 == 5):
        c = sk.noise(shade(color, -0.12), 2)
    return c


def paint_body(sk, v):
    skin = v["skin"]
    shirt, stripes = v.get("shirt", WHITE), v.get("stripes")
    trousers = v.get("trousers", (60, 60, 80))
    belt = v.get("belt", LEATHER)
    neck = v.get("neck", 3)

    def base(x, y, front):
        c = cloth(sk, shirt, x, y)
        if stripes and (y // 2) % 2 == 0:
            c = sk.noise(stripes, 3)
        return c

    for side in ("front", "back", "left", "right"):
        f = sk.f("body", side)
        f.fill(lambda x, y: base(x, y, side == "front"))
        if side == "front" and neck:
            for j in range(neck * 2):
                hw = neck - j // 2
                f.rect(8 - hw, j, 8 + hw, j + 1, sk.noise(shade(skin, -0.05), 2))
            if neck >= 3:
                f.put(7, neck * 2 - 3, shade(skin, -0.2))
                f.put(8, neck * 2 - 3, shade(skin, -0.2))
        f.rect(0, 18, f.W, 20, lambda x, y: sk.noise(belt, 3))
        f.rect(0, 20, f.W, 24, lambda x, y: cloth(sk, trousers, x, y))
        if side == "front":
            f.rect(7, 18, 9, 20, GOLD)
    f = sk.f("body", "top")
    f.fill(lambda x, y: sk.noise(shirt, 3))
    f.rect(5, 2, 11, 6, shade(skin, -0.1))
    sk.f("body", "bottom").fill(shade(trousers, -0.2))


def paint_arm(sk, v, name):
    skin = v["skin"]
    shirt, stripes = v.get("shirt", WHITE), v.get("stripes")
    sleeves = v.get("sleeves", "long")
    glove = v.get("gloves")
    end = {"bare": 0, "short": 8, "long": 19}[sleeves]
    for side in ("front", "back", "left", "right"):
        f = sk.f(name, side)
        f.fill(lambda x, y: sk.noise(skin, 3))
        if end:
            f.rect(0, 0, f.W, end, lambda x, y: (sk.noise(stripes, 3) if stripes and (y // 2) % 2 == 0 else cloth(sk, shirt, x, y, False)))
            f.rect(0, end - 1, f.W, end, shade(shirt, -0.2))
        if glove:
            f.rect(0, 19, f.W, 24, lambda x, y: sk.noise(glove, 3))
        elif side in ("front", "back"):
            f.rect(0, 23, f.W, 24, shade(skin, -0.15))
        if v.get("tattoo") and sleeves != "long" and side in ("left", "right") and name == "right_arm":
            f.rows(["..aa..", ".aaaa.", "..aa..", "a.aa.a", ".aaaa.", "..aa.."], {"a": mix(skin, (30, 50, 90), 0.6)}, ox=1, oy=10)
    sk.f(name, "top").fill(lambda x, y: sk.noise(shirt if end else skin, 3))
    sk.f(name, "bottom").fill(shade(glove or skin, -0.2))


def paint_leg(sk, v, name):
    trousers = v.get("trousers", (60, 60, 80))
    stockings = v.get("stockings")
    shoes = v.get("shoes", (40, 34, 34))
    for side in ("front", "back", "left", "right"):
        f = sk.f(name, side)
        f.fill(lambda x, y: cloth(sk, trousers, x, y, False))
        if v.get("trouser_stripe") and side in ("left", "right"):
            f.rect(3, 0, 5, 24, v["trouser_stripe"])
        if stockings:
            f.rect(0, 12, f.W, 13, shade(trousers, -0.25))
            f.rect(0, 13, f.W, 24, lambda x, y: sk.noise(stockings, 3))
        f.rect(0, 20, f.W, 24, lambda x, y: sk.noise(shoes, 3))
        f.rect(0, 23, f.W, 24, shade(shoes, -0.3))
        if stockings and side == "front":
            f.rect(3, 20, 5, 22, GOLD)
    sk.f(name, "top").fill(trousers)
    sk.f(name, "bottom").fill(shade(shoes, -0.35))


def paint_boots(sk, v):
    b = v.get("boots")
    for name in ("right_boot", "left_boot"):
        if not b:
            continue
        color, height, cuff = b
        top = 24 - height
        for side in ("front", "back", "left", "right"):
            f = sk.f(name, side)
            f.rect(0, top, f.W, 24, lambda x, y: sk.noise(color, 3))
            if cuff:
                f.rect(0, top, f.W, top + 4, lambda x, y: sk.noise(shade(color, 0.18), 3))
                f.rect(0, top + 3, f.W, top + 4, shade(color, -0.25))
            f.rect(0, 22, f.W, 24, shade(color, -0.3))
            if side == "front":
                f.rect(1, 17, 7, 18, shade(color, -0.28))
                f.rect(3, 16, 5, 19, v.get("buckle", GOLD))
        sk.f(name, "bottom").fill(shade(color, -0.4))


def paint_jacket(sk, v):
    j = v.get("jacket")
    if not j:
        return
    kind, color = j["kind"], j["color"]
    trim, facing = j.get("trim"), j.get("facing")
    buttons = j.get("buttons", GOLD)
    length = j.get("length", 24)
    fr = sk.f("jacket", "front")
    if kind in ("vest", "coat"):
        gap = j.get("gap", 3)
        for y in range(length):
            g = gap + (1 if kind == "vest" and y > length - 4 else 0) + (1 if y < 2 else 0)
            for x in range(16):
                if 8 - g <= x < 8 + g:
                    continue
                c = cloth(sk, color, x, y)
                inner = x == 8 - g - 1 or x == 8 + g
                if facing and y < 11 and (8 - g - 3 <= x < 8 - g or 8 + g <= x < 8 + g + 3):
                    c = sk.noise(facing, 3)
                if trim and inner:
                    c = trim
                fr.put(x, y, c)
        for y in range(4, min(length, 17), 4):
            fr.put(8 - gap - 3, y, buttons)
            fr.put(8 + gap + 2, y, buttons)
        if kind == "coat":
            for x0 in (1, 12):
                fr.rect(x0, 15, x0 + 3, 16, shade(color, -0.25))
                fr.put(x0 + 1, 16, buttons)
    else:  # uniform / robe: closed
        fr.rect(0, 0, 16, length, lambda x, y: cloth(sk, color, x, y))
        if facing:
            for y in range(0, 14):
                hw = max(1, 4 - y // 4)
                fr.rect(8 - hw, y, 8 + hw, y + 1, sk.noise(facing, 3))
        if kind == "uniform":
            for y in range(3, 17, 3):
                fr.put(4 if not facing else 8 - max(1, 4 - y // 4) - 1, y, buttons)
                fr.put(11 if not facing else 8 + max(1, 4 - y // 4), y, buttons)
            fr.rect(0, 0, 16, 2, sk.noise(j.get("collar", facing or color), 3))
            fr.rect(6, 0, 10, 2, shade(v["skin"], -0.08))
        if kind == "robe":
            fr.rect(7, 0, 9, length, trim or GOLD)
            for y in range(2, length, 5):
                fr.put(7, y, shade(trim or GOLD, -0.3))
        belts = j.get("crossbelts")
        if belts:
            for y in range(0, 17):
                for d in (0, 1):
                    fr.put(1 + y * 14 // 17 + d, y, belts)
                    fr.put(14 - y * 14 // 17 - d, y, belts)
            fr.rect(7, 7, 9, 9, GOLD)
        wb = j.get("waistbelt")
        if wb:
            fr.rect(0, 17, 16, 19, sk.noise(wb, 3))
            fr.rect(7, 17, 9, 19, GOLD)
    if trim and kind != "vest":
        fr.rect(0, length - 1, 16, length, trim) if kind == "robe" else None
    medals = j.get("medals")
    if medals:
        for i, c in enumerate(medals):
            fr.put(10 + i * 2, 5, c)
            fr.put(10 + i * 2, 6, GOLD)
    for side in ("back", "left", "right"):
        f = sk.f("jacket", side)
        f.rect(0, 0, f.W, length, lambda x, y: cloth(sk, color, x, y))
        if side == "back":
            f.rect(7, 12, 9, length, shade(color, -0.25))
            if j.get("crossbelts"):
                for y in range(0, 17):
                    f.put(1 + y * 14 // 17, y, j["crossbelts"])
                    f.put(14 - y * 14 // 17, y, j["crossbelts"])
            if trim and kind == "coat":
                f.put(6, 13, buttons)
                f.put(9, 13, buttons)
        if j.get("waistbelt"):
            f.rect(0, 17, f.W, 19, sk.noise(j["waistbelt"], 3))
        if trim and kind in ("coat", "robe"):
            f.rect(0, length - 1, f.W, length, trim)
    t = sk.f("jacket", "top")
    t.fill(lambda x, y: sk.noise(color, 3))
    t.rect(5, 2, 11, 6, (0, 0, 0, 0))
    sl = v.get("sleeve")
    if sl:
        scolor, cuff, slen = sl.get("color", color), sl.get("cuff"), sl.get("length", 19)
        for name in ("right_sleeve", "left_sleeve"):
            for side in ("front", "back", "left", "right"):
                f = sk.f(name, side)
                f.rect(0, 0, f.W, slen, lambda x, y: cloth(sk, scolor, x, y, False))
                if cuff:
                    f.rect(0, slen - 6, f.W, slen, lambda x, y: sk.noise(cuff, 3))
                    f.rect(0, slen - 6, f.W, slen - 5, trim or shade(cuff, -0.25))
                    if side in ("left", "right"):
                        f.put(2, slen - 3, buttons)
                        f.put(5, slen - 3, buttons)
                if sl.get("shoulder") and side in ("left", "right"):
                    f.rect(0, 0, f.W, 2, sl["shoulder"])
            sk.f(name, "top").fill(lambda x, y: sk.noise(sl.get("shoulder", scolor), 3))


# ------------------------------------------------------------------ accessory painters
def solid(sk, cube, color, kind="cloth"):
    r = ramp(color, 5, 0.45)

    def fn(f, name):
        def px(x, y):
            if kind == "metal":
                return sk.noise(r[3] if (x + y) % 5 == 0 else r[2], 2)
            if kind == "leather":
                return sk.noise(r[2] if (x * 5 + y * 3) % 13 else r[1], 2)
            if kind == "felt":
                # brushed felt: soft noise, no stitches (stitches read as holes on a hat seen from above)
                return sk.noise(r[2] if (x * 3 + y * 7) % 17 else shade(r[2], 0.06), 3)
            if kind == "fur":
                return sk.noise(r[2] if (x + y * 2) % 5 else r[1], 4)
            return cloth(sk, color, x, y, kind == "cloth")
        f.fill(px)
    sk.all(cube, fn)


def trim_edges(sk, cube, color, faces=("front", "back", "left", "right"), top=False, bottom=True):
    for name in faces:
        f = sk.f(cube, name)
        if bottom:
            f.rect(0, f.H - 1, f.W, f.H, color)
        if top:
            f.rect(0, 0, f.W, 1, color)


def ellipse_alpha(f, color_fn, inner=None):
    for y in range(f.H):
        for x in range(f.W):
            dx, dy = (x + 0.5 - f.W / 2) / (f.W / 2), (y + 0.5 - f.H / 2) / (f.H / 2)
            d = dx * dx + dy * dy
            f.put(x, y, color_fn(x, y, d) if d <= 1.0 else (0, 0, 0, 0))


def paint_accessories(sk, v):
    hair = v["hair"]
    coat = (v.get("jacket") or {}).get("color", (80, 40, 40))
    trim = (v.get("jacket") or {}).get("trim") or GOLD
    wrap = v.get("wrap", (150, 30, 34))
    felt = v.get("hat_color", FELT)
    hat_trim = v.get("hat_trim", trim)
    for name, c in sk.cubes.items():
        m = c.mat
        if m in ("head", "hat", "body", "jacket", "beardx") or m.endswith(("_arm", "_leg", "_sleeve", "_boot")):
            continue
        if m == "wrap":
            solid(sk, name, wrap)
        elif m == "hair":
            solid(sk, name, hair, "fur")
        elif m == "gold":
            solid(sk, name, GOLD, "metal")
        elif m == "steel":
            solid(sk, name, v.get("steel", STEEL), "metal")
        elif m == "sash":
            solid(sk, name, v.get("sash", (150, 30, 34)))
            if name == "sash":
                f = sk.f(name, "front")
                for x in range(0, f.W, 4):
                    f.rect(x, 0, x + 1, f.H, shade(v.get("sash", (150, 30, 34)), -0.2))
        elif m == "leather":
            solid(sk, name, v.get("leather", LEATHER), "leather")
        elif m == "scabbard":
            solid(sk, name, v.get("scabbard", (52, 40, 36)), "leather")
            for side in ("front", "back", "left", "right"):
                f = sk.f(name, side)
                f.rect(0, 0, f.W, 2, hat_trim)
                f.rect(0, f.H - 3, f.W, f.H, hat_trim)
        elif m == "hilt_grip":
            solid(sk, name, v.get("grip", (110, 30, 34)), "leather")
            sk.f(name, "top").fill(GOLD)
        elif m == "wood":
            solid(sk, name, (92, 58, 34), "leather")
        elif m == "bottle":
            solid(sk, name, (120, 66, 24), "metal")
            sk.f(name, "front").rect(1, 2, 3, 5, (222, 200, 150))
        elif m == "cork":
            solid(sk, name, (150, 96, 40), "metal")
            sk.f(name, "top").fill((184, 140, 90))
        elif m == "coat":
            solid(sk, name, coat)
            trim_edges(sk, name, trim)
            for side in ("left", "right", "front", "back"):
                f = sk.f(name, side)
                if name in ("tail_fl", "tail_fr"):
                    f.rect(0, 0, 1, f.H, trim) if side == "front" else None
        elif m == "cuff":
            solid(sk, name, v.get("cuff", coat))
            trim_edges(sk, name, trim, top=True)
        elif m == "bootcuff":
            solid(sk, name, shade(v.get("boots", (LEATHER, 0, 0))[0], 0.2), "leather")
            trim_edges(sk, name, shade(v.get("boots", (LEATHER, 0, 0))[0], -0.3))
        elif m == "epaulette":
            solid(sk, name, v.get("epaulette", GOLD), "metal")
        elif m == "fringe":
            ec = v.get("epaulette", GOLD)
            sk.all(name, lambda f, n: f.fill(lambda x, y: (ec if x % 2 == 0 else shade(ec, -0.3)) if not (y == f.H - 1 and x % 2) else (0, 0, 0, 0)))
        elif m == "cape":
            cape, lining = v.get("cape", (120, 24, 30)), v.get("cape_lining", (40, 30, 36))
            edge = v.get("cape_trim")
            ragged = v.get("cape_ragged", False)
            for side, col in (("back", cape), ("front", lining), ("left", cape), ("right", cape)):
                f = sk.f(name, side)
                for y in range(f.H):
                    for x in range(f.W):
                        cc = cloth(sk, col, x, y)
                        if x % 6 == 2:
                            cc = sk.noise(shade(col, 0.1), 2)
                        if edge and side == "back" and (x < 2 or x >= f.W - 2 or y >= f.H - 2):
                            cc = edge
                        if ragged and y >= f.H - 4 and side in ("front", "back") and ((x * 7 + 3) % 11) < (y - (f.H - 5)) * 3:
                            cc = (0, 0, 0, 0)
                        f.put(x, y, cc)
            sk.f(name, "top").fill(cape)
            sk.f(name, "bottom").fill((0, 0, 0, 0))
        elif m == "felt":
            solid(sk, name, felt, "felt")
            if name.endswith("crown"):
                for side in ("front", "back", "left", "right"):
                    f = sk.f(name, side)
                    f.rect(0, f.H - 2, f.W, f.H, v.get("hat_band", hat_trim))
        elif m == "brim_round":
            for side in ("top", "bottom"):
                ellipse_alpha(sk.f(name, side), lambda x, y, d: hat_trim if (d > 0.86 and v.get("brim_trim", True)) else sk.noise(felt if side == "top" else shade(felt, -0.2), 3))
            for side in ("front", "back", "left", "right"):
                sk.f(name, side).fill((0, 0, 0, 0))
        elif m == "brim_tri":
            for side in ("top", "bottom"):
                f = sk.f(name, side)
                for y in range(f.H):
                    for x in range(f.W):
                        t = y / (f.H - 1)                     # 0 = back, 1 = front tip
                        hw = (f.W / 2) * (1.0 - 0.93 * max(0.0, (t - 0.08) / 0.92) ** 1.15)
                        dx = abs(x + 0.5 - f.W / 2)
                        ok = dx <= hw and not (t < 0.06 and dx > hw - 2)
                        f.put(x, y, sk.noise(felt if side == "top" else shade(felt, -0.2), 3) if ok else (0, 0, 0, 0))
            for side in ("front", "back", "left", "right"):
                sk.f(name, side).fill((0, 0, 0, 0))
        elif m in ("flap", "flap_big"):
            for side in ("front", "back", "left", "right"):
                f = sk.f(name, side)
                if f.W == 0 or f.H == 0:
                    continue
                for y in range(f.H):
                    for x in range(f.W):
                        u = (x + 0.5) / f.W
                        arch = math.sin(math.pi * u) ** (0.7 if m == "flap" else 0.45)
                        top = f.H * (1 - (0.45 + 0.55 * arch))
                        if y < top - 0.5:
                            f.put(x, y, (0, 0, 0, 0))
                        elif y < top + 1.5:
                            f.put(x, y, hat_trim)
                        else:
                            f.put(x, y, sk.noise(felt, 3))
                if m == "flap_big" and side == "front" and v.get("cockade"):
                    # round rosette (outer ring, white ring, heart) held by a gold loop
                    cx = f.W // 2
                    f.rows([".oooo.", "owwwwo", "owccwo", "owccwo", "owwwwo", ".oooo.", "..gg..", "..gg.."],
                           {"o": v["cockade"][1], "w": v["cockade"][0], "c": shade(v["cockade"][1], -0.3), "g": GOLD}, ox=cx - 3, oy=max(0, f.H - 8))
        elif m == "feather":
            fc = v.get("feather", (230, 230, 226))
            r = ramp(fc, 5, 0.5)
            for side in ("left", "right", "front", "back"):
                f = sk.f(name, side)
                if f.W == 0 or f.H == 0:
                    continue
                for y in range(f.H):
                    for x in range(f.W):
                        t = 1 - y / (f.H - 1)                 # 0 at the quill (bottom), 1 at the tip
                        cx = f.W * (0.2 + 0.55 * t ** 1.6)    # the plume curls backwards
                        hw = f.W * (0.1 + 0.26 * math.sin(math.pi * min(1.0, t * 1.05)) ** 0.7)
                        dx = x + 0.5 - cx
                        if abs(dx) <= hw:
                            c = r[3] if dx < 0 else r[2]
                            if abs(dx) < 0.8:
                                c = r[1]
                            elif (x + y) % 3 == 0:
                                c = r[4]
                            f.put(x, y, c)
                        else:
                            f.put(x, y, (0, 0, 0, 0))
        elif m == "shako":
            solid(sk, name, felt, "leather")
            f = sk.f(name, "front")
            f.rect(0, f.H - 2, f.W, f.H, BLACK)
            f.rows(["..gg..", ".gggg.", "gggggg", ".gggg.", "..gg.."], {"g": GOLD}, ox=f.W // 2 - 3, oy=3)
            for side in ("front", "back", "left", "right"):
                sk.f(name, side).rect(0, 0, 16, 1, hat_trim)
        elif m == "pompom":
            solid(sk, name, v.get("pompom", (190, 30, 34)), "fur")
        elif m == "pack":
            solid(sk, name, (120, 96, 66), "leather")
            f = sk.f(name, "back")
            f.rect(2, 0, 4, f.H, (70, 50, 36))
            f.rect(f.W - 4, 0, f.W - 2, f.H, (70, 50, 36))
            f.rect(0, 6, f.W, 7, (70, 50, 36))
        elif m == "bedroll":
            solid(sk, name, v.get("bedroll", (150, 150, 156)))
            for side in ("back", "top", "front"):
                f = sk.f(name, side)
                f.rect(3, 0, 4, f.H, BLACK)
                f.rect(f.W - 4, 0, f.W - 3, f.H, BLACK)
        elif m == "breastplate":
            st = ramp(v.get("steel", STEEL), 5, 0.5)
            for side in ("front", "back", "left", "right"):
                f = sk.f(name, side)
                f.fill(lambda x, y: sk.noise(st[3] if x in (3, 4) and side == "front" else st[2], 2))
                f.rect(0, 0, f.W, 1, GOLD)
                f.rect(0, f.H - 1, f.W, f.H, GOLD)
                if side == "front":
                    f.rect(7, 1, 9, f.H - 1, st[1])
                    f.rows([".g.g.", "ggggg", ".ggg.", "..g.."], {"g": GOLD}, ox=5, oy=5)
            sk.f(name, "top").fill((0, 0, 0, 0))
            sk.f(name, "bottom").fill((0, 0, 0, 0))
        elif m == "pauldron":
            st = ramp(v.get("steel", STEEL), 5, 0.5)
            sk.all(name, lambda f, n: f.fill(lambda x, y: sk.noise(st[3] if n == "top" else st[2], 2)))
            trim_edges(sk, name, GOLD)
        elif m == "fur":
            solid(sk, name, v.get("fur", (70, 52, 40)), "fur")
        elif m == "gun_wood":
            solid(sk, name, (86, 54, 32), "leather")
        elif m == "gun_steel":
            solid(sk, name, (120, 126, 140), "metal")
        elif m == "robe":
            robe = v.get("robe", coat)
            solid(sk, name, robe)
            for side in ("front", "back", "left", "right"):
                f = sk.f(name, side)
                f.rect(0, f.H - 3, f.W, f.H - 1, trim)
            sk.f(name, "top").fill((0, 0, 0, 0))
        elif m == "belly":
            solid(sk, name, coat)
            f = sk.f(name, "front")
            f.rect(7, 0, 9, f.H, trim)
            f.rect(0, f.H - 4, f.W, f.H - 2, v.get("sash", (150, 30, 34)))
        elif m == "purse":
            solid(sk, name, (120, 80, 40), "leather")
            sk.f(name, "front").rect(1, 0, 3, 2, GOLD)
            sk.f(name, "top").fill(GOLD)
        elif m == "beret":
            bc = v.get("hat_color", (120, 30, 60))
            for side in ("top", "bottom"):
                ellipse_alpha(sk.f(name, side), lambda x, y, d: sk.noise(bc if (x + y) % 6 else shade(bc, 0.12), 3))
            for side in ("front", "back", "left", "right"):
                f = sk.f(name, side)
                f.fill(lambda x, y: sk.noise(shade(bc, -0.1), 3))
                f.rect(0, 0, 3, f.H, (0, 0, 0, 0))
                f.rect(f.W - 3, 0, f.W, f.H, (0, 0, 0, 0))
        elif m in ("fiddle", "lute", "bow", "fingerboard"):
            col = {"fiddle": (150, 62, 24), "lute": (196, 150, 92), "bow": (74, 44, 26), "fingerboard": (28, 22, 20)}[m]
            solid(sk, name, col, "leather" if m != "fingerboard" else "metal")
            if m == "fiddle":
                f = sk.f(name, "front")
                for y in range(1, f.H - 1):
                    f.put(0, y, (20, 14, 12))
                    f.put(f.W - 1, y, (20, 14, 12))
        elif m == "stump":
            skin = v["skin"]
            for side in ("front", "back", "left", "right"):
                f = sk.f(name, side)
                f.fill(lambda x, y: sk.noise(skin, 3))
                f.rect(0, f.H - 5, f.W, f.H, lambda x, y: sk.noise((214, 200, 168), 3))      # the bandage
                f.rect(0, f.H - 4, f.W, f.H - 3, (170, 150, 120))
                f.put(2, f.H - 2, (120, 30, 28))
                f.put(3, f.H - 2, (140, 40, 34))
            sk.f(name, "top").fill(lambda x, y: sk.noise(skin, 3))
            sk.f(name, "bottom").fill(lambda x, y: sk.noise((200, 186, 150), 3))
        elif m == "strap":
            solid(sk, name, v.get("leather", LEATHER), "leather")
            for side in ("front", "back"):
                f = sk.f(name, side)
                for y in range(2, f.H, 5):
                    f.put(f.W // 2, y, (200, 200, 206))
        elif m == "studded":
            st = v.get("studs", (196, 196, 204))
            lc = v.get("vest_leather", (70, 50, 40))
            sk.all(name, lambda f, n: f.fill(lambda x, y: st if (x % 4 == 1 and y % 4 == 1) else sk.noise(shade(lc, 0.08 if n == "top" else 0.0), 3)))
            trim_edges(sk, name, shade(lc, -0.3))
        elif m == "band":
            solid(sk, name, hat_trim, "metal")
        else:
            raise RuntimeError("no painter for " + m)


def paint(parts, v):
    sk = Skin(parts)
    paint_head(sk, v)
    paint_body(sk, v)
    paint_arm(sk, v, "right_arm")
    paint_arm(sk, v, "left_arm")
    paint_leg(sk, v, "right_leg")
    paint_leg(sk, v, "left_leg")
    paint_boots(sk, v)
    paint_jacket(sk, v)
    paint_accessories(sk, v)
    return sk.finish()


# ------------------------------------------------------------------ shared pieces of gear
def scabbard(length=9, pivot=(4.7, 9.5, 0.2)):
    return [Part("scabbard", "body", pivot, (0.5, 0, -0.14), [Cube("scabbard", -0.5, 0, -1, 1, length, 2, (0.05, 0, -0.25))]),
            Part("sheathed", "scabbard", (0, 0, 0), cubes=[Cube("hilt", -0.5, -3, -0.5, 1, 3, 1, (0.05, 0, 0.05), mat="hilt_grip"),
                                                         Cube("hilt_guard", -1, -1, -2, 2, 1, 4, (-0.25, -0.2, -0.5), mat="gold")])]


def holster():
    return [Part("holster", "body", (-4.7, 9.6, 0.2), (0.3, 0, 0.12), [Cube("holster", -0.5, 0, -1.5, 1, 5, 3, (0.05, 0, -0.25), mat="leather")]),
            Part("holstered", "holster", (0, 0, 0), cubes=[Cube("pistol_grip", -0.5, -3, -0.2, 1, 3, 2, (-0.05, 0, -0.3), mat="gun_wood"),
                                                         Cube("pistol_cap", -0.5, -4, -0.2, 1, 1, 2, (0.05, -0.2, -0.2), mat="gold")])]


def bottle():
    return [Part("bottle", "body", (-2.4, 9.6, 2.5), (0, 0, 0.08), [Cube("bottle", -1, 0, 0, 2, 3, 2, (0.1, 0, -0.15)),
                                                                   Cube("bottle_neck", -0.5, -2, 0.5, 1, 2, 1, (-0.1, 0, -0.1), mat="cork")])]


def sash(tail=True):
    p = [Part("sash", "body", (0, 0, 0), cubes=[Cube("sash", -4, 8, -2, 8, 3, 4, 0.5)])]
    if tail:
        p.append(Part("sash_tail", "body", (3.4, 10.6, -2.4), (0, 0, -0.14), [Cube("sash_end", -1, 0, -0.5, 2, 5, 1, (0, 0, -0.25), mat="sash")]))
    return p


def tails(length=8):
    return [Part("tail_back", "body", (0, 11.6, 2.25), (0.06, 0, 0), [Cube("tail_b", -4, 0, 0, 8, length, 1, (0.3, 0, -0.2), mat="coat")]),
            Part("tail_l", "body", (4.25, 11.6, 0), cubes=[Cube("tail_l", 0, 0, -2, 1, length, 4, (-0.2, 0, 0.3), mat="coat")]),
            Part("tail_r", "body", (-4.25, 11.6, 0), cubes=[Cube("tail_r", -1, 0, -2, 1, length, 4, (-0.2, 0, 0.3), mat="coat")]),
            Part("tail_fl", "body", (2.2, 11.6, -2.25), cubes=[Cube("tail_fl", 0, 0, -1, 2, length - 1, 1, (0.3, 0, -0.2), mat="coat")]),
            Part("tail_fr", "body", (-2.2, 11.6, -2.25), cubes=[Cube("tail_fr", -2, 0, -1, 2, length - 1, 1, (0.3, 0, -0.2), mat="coat")])]


def cape(width=12, length=19):
    return [Part("cape", "body", (0, 0.3, 2.7), (0.12, 0, 0), [Cube("cape", -width / 2, 0, 0, width, length, 1, (0, 0, -0.3))])]


def epaulettes(mat="epaulette", fringe=True):
    r = [Cube("epaulette_r", -4, -3, -3, 5, 1, 6, (0, -0.1, -0.4), mat=mat)]
    l = [Cube("epaulette_l", -1, -3, -3, 5, 1, 6, (0, -0.1, -0.4), mat=mat)]
    if fringe:
        r.append(Cube("fringe_r", -4, -2, -3, 1, 2, 6, (-0.1, 0, -0.4), mat="fringe"))
        l.append(Cube("fringe_l", 3, -2, -3, 1, 2, 6, (-0.1, 0, -0.4), mat="fringe"))
    return [Part("epaulette_r", "right_arm", (0, 0, 0), (0, 0, -0.1), r), Part("epaulette_l", "left_arm", (0, 0, 0), (0, 0, 0.1), l)]


def cuffs(grow=0.6):
    return [Part("cuff_r", "right_arm", cubes=[Cube("cuff_r", -3, 5, -2, 4, 3, 4, grow, mat="cuff")]),
            Part("cuff_l", "left_arm", cubes=[Cube("cuff_l", -1, 5, -2, 4, 3, 4, grow, mat="cuff")])]


def bootcuffs():
    return [Part("bootcuff_r", "right_leg", cubes=[Cube("bootcuff_r", -2, 4, -2, 4, 2, 4, 0.75, mat="bootcuff")]),
            Part("bootcuff_l", "left_leg", cubes=[Cube("bootcuff_l", -2, 4, -2, 4, 2, 4, 0.75, mat="bootcuff")])]


def beard(tier):
    """3D beard for the high ranks: tier 3 = full beard just past the chin, tier 4 = long beard with two braids and gold rings."""
    if tier < 3:
        return []
    cubes = [Cube("mustache", -3, -2.3, -4.75, 6, 1, 1, (0.15, -0.15, -0.2), mat="beardx")]
    if tier == 3:
        cubes.append(Cube("beard_chin", -3, -0.6, -4.9, 6, 3, 1, (0.0, 0.0, 0.0), mat="beardx"))
    else:
        cubes.append(Cube("beard_chin", -3.5, -0.6, -5.0, 7, 6, 1, (0.0, 0.0, 0.0), mat="beardx"))
        cubes.append(Cube("braid_l", 0.4, 4.6, -4.8, 1, 4, 1, (0.05, 0, 0.05), mat="beardx"))
        cubes.append(Cube("braid_r", -1.4, 4.6, -4.8, 1, 4, 1, (0.05, 0, 0.05), mat="beardx"))
        cubes.append(Cube("braid_ring_l", 0.4, 7.0, -4.8, 1, 1, 1, (0.25, 0, 0.25), mat="beardx"))
        cubes.append(Cube("braid_ring_r", -1.4, 7.0, -4.8, 1, 1, 1, (0.25, 0, 0.25), mat="beardx"))
    return [Part("beard", "head", cubes=cubes)]


def tricorne(feather=True):
    p = [Part("tricorne", "head", (0, -8.2, 0), (-0.06, 0, 0), [Cube("tri_crown", -4, -3, -4, 8, 3, 8, (-0.5, 0, -0.5), mat="felt"),
                                                               Cube("tri_brim", -8, 0, -9, 16, 0, 16, mat="brim_tri")]),
         Part("tri_flap_l", "tricorne", (3.6, 0.1, -1.4), (0, 0.5, 0.2), [Cube("tri_flap_l", 0, -4, -8, 0, 4, 16, mat="flap")]),
         Part("tri_flap_r", "tricorne", (-3.6, 0.1, -1.4), (0, -0.5, -0.2), [Cube("tri_flap_r", 0, -4, -8, 0, 4, 16, mat="flap")]),
         Part("tri_flap_b", "tricorne", (0, 0.1, 6.4), (0.25, 0, 0), [Cube("tri_flap_b", -7, -4, 0, 14, 4, 0, mat="flap")])]
    if feather:
        p.append(Part("feather", "tricorne", (4.4, -2.0, 0.5), (-0.5, 0.15, 0.3), [Cube("feather", 0, -9, -2, 0, 10, 7)]))
    return p


def bicorne(big=False):
    w = 18 if big else 16
    h = 8 if big else 7
    # The crown covers the whole top of the head (nothing of the head may show from above), the two flaps rise from
    # its front and back edges.
    p = [Part("bicorne", "head", (0, -8.1, 0), (0, 0, 0), [Cube("bi_crown", -4, -2, -4, 8, 2, 8, (0.35, 0, 0.35), mat="felt")]),
         Part("bi_front", "bicorne", (0, 0.4, -4.45), (0.14, 0, 0), [Cube("bi_front", -w / 2, -h, 0, w, h, 0, mat="flap_big")]),
         Part("bi_back", "bicorne", (0, 0.4, 4.45), (-0.14, 0, 0), [Cube("bi_back", -w / 2, -h, 0, w, h, 0, mat="flap_big")])]
    if big:
        p.append(Part("feather", "bicorne", (0, -5.5, 0), (-0.25, 0, 0), [Cube("feather", 0, -9, -3, 0, 10, 8)]))
    return p


def round_hat(brim=14, crown=3, tilt=(-0.06, 0, 0.06), feather=False):
    p = [Part("hat_brim", "head", (0, -7.7, 0), tilt, [Cube("brim", -brim / 2, -1, -brim / 2, brim, 0, brim, mat="brim_round"),
                                                       Cube("crown", -4, -1 - crown, -4, 8, crown, 8, (-0.3, 0, -0.3), mat="felt")])]
    if feather:
        p.append(Part("feather", "hat_brim", (3.2, -1.5, 1.0), (-0.75, 0.1, 0.35), [Cube("feather", 0, -10, -2, 0, 11, 8)]))
    return p


def bandana():
    return [Part("knot", "head", cubes=[Cube("knot", -1, -6, 4, 2, 2, 1, (0, 0, -0.1), mat="wrap")]),
            Part("knot_tail_r", "head", (-0.9, -4.4, 4.7), (0.3, 0, 0.22), [Cube("knot_tail_r", -0.5, 0, 0, 1, 4, 1, (0.1, 0, -0.3), mat="wrap")]),
            Part("knot_tail_l", "head", (0.9, -4.4, 4.7), (0.2, 0, -0.18), [Cube("knot_tail_l", -0.5, 0, 0, 1, 5, 1, (0.1, 0, -0.3), mat="wrap")])]


def extras():
    return [Part("earring", "head", cubes=[Cube("earring", 4, -3, -1, 1, 1, 1, (-0.25, 0.1, -0.2), mat="gold")]),
            Part("ponytail", "head", (0, -3.5, 4.3), (0.18, 0, 0), [Cube("ponytail", -1, 0, 0, 2, 5, 1, (0, 0, -0.1), mat="hair")])]


# ------------------------------------------------------------------ styles
def instruments():
    """The cabaret's instruments, shown only on its musicians: a fiddle under the chin with its bow, a lute."""
    return [Part("fiddle", "left_arm", cubes=[Cube("fiddle_body", -0.5, -1, -4.5, 3, 5, 2, mat="fiddle"),
                                               Cube("fiddle_neck", 0.5, 4, -4, 1, 6, 1, mat="fingerboard"),
                                               Cube("fiddle_scroll", 0.5, 10, -4.2, 1, 1, 1, (0, 0, 0.1), mat="fingerboard")]),
            Part("bow", "right_arm", cubes=[Cube("bow_stick", -1, 9, -1, 11, 1, 1, (0, -0.3, -0.3), mat="bow"),
                                            Cube("bow_frog", -1, 9, -1.5, 2, 1, 1, mat="fingerboard")]),
            Part("lute", "body", cubes=[Cube("lute_body", -4, 6, -5.5, 7, 6, 3, mat="lute"),
                                        Cube("lute_rose", -1.5, 7, -5.3, 2, 2, 1, (0, 0, -0.4), mat="fingerboard")]),
            Part("lute_neck", "body", (2.0, 7.5, -4.0), (0, 0, -0.75), [Cube("lute_neck", 0, -0.5, -0.5, 9, 1, 1, mat="fingerboard"),
                                                                     Cube("lute_head", 9, -1, -0.7, 2, 2, 1, (0, 0, -0.1), mat="lute")])]


def swig(right=False):
    """A bottle of rum in the hand, shown only while drinking: held upside down along the forearm, so that raised to
    the mouth its neck points at the lips."""
    if right:
        return [Part("swig_r", "right_arm", cubes=[Cube("swig_r_body", -2.0, 7.2, -4.4, 2, 3, 2, mat="bottle"),
                                                    Cube("swig_r_neck", -1.5, 5.4, -3.9, 1, 2, 1, mat="bottle")])]
    return [Part("swig", "left_arm", cubes=[Cube("swig_body", 0.0, 7.2, -4.4, 2, 3, 2, mat="bottle"),
                                            Cube("swig_neck", 0.5, 5.4, -3.9, 1, 2, 1, mat="bottle")])]


def style_pirate():
    return base_parts(hat=0.28) + bootcuffs() + bandana() + extras() + sash() + scabbard(8) + bottle() + instruments() + swig()


def style_gunner():
    return (base_parts() + round_hat(14, 3, feather=True) + extras() + sash(False) + holster() + bottle() + swig()
            + [Part("pouch", "body", cubes=[Cube("pouch", 1, 6, -3, 2, 2, 1, (0.1, 0, -0.2), mat="leather")])])


def style_captain():
    return (base_parts(0.35) + tricorne() + extras() + beard(3) + sash() + tails(8) + cape(12, 18) + epaulettes() + cuffs() + bootcuffs()
            + scabbard(10) + [Part("buckle", "body", cubes=[Cube("buckle", -1, 9, -3, 2, 2, 1, (0.1, 0.1, -0.2), mat="gold")])])


def style_corsair():
    return (base_parts(0.4) + round_hat(18, 4, (-0.08, 0, 0.1), feather=True)
            + [Part("feather2", "hat_brim", (2.2, -1.5, 2.2), (-0.95, 0.5, 0.2), [Cube("feather2", 0, -10, -2, 0, 11, 8, mat="feather")])]
            + extras() + beard(4) + sash() + tails(9) + cape(14, 21) + cuffs(0.8) + bootcuffs() + scabbard(11, (5.0, 9.5, 0.2)) + holster() + bottle() + swig()
            + [Part("collar", "body", cubes=[Cube("collar", -5, -1, -3, 10, 3, 6, (0.2, 0, 0), mat="fur")]),
               Part("breastplate", "body", cubes=[Cube("breastplate", -4, 1, -2, 8, 8, 4, 0.8)]),
               Part("pauldron_r", "right_arm", (0, 0, 0), (0, 0, -0.12), [Cube("pauldron_r", -4, -3, -3, 5, 3, 6, (0.1, 0, -0.3), mat="pauldron")]),
               Part("pauldron_l", "left_arm", (0, 0, 0), (0, 0, 0.12), [Cube("pauldron_l", -1, -3, -3, 5, 3, 6, (0.1, 0, -0.3), mat="pauldron")]),
               Part("chest_pistol_l", "body", (2.2, 2.6, -3.2), (0, 0, 0.7), [Cube("chest_pistol_l", -0.5, 0, -0.5, 1, 5, 1, (0.1, 0, -0.05), mat="gun_wood"),
                                                                            Cube("chest_barrel_l", -0.5, 4, -0.5, 1, 3, 1, (-0.1, 0, -0.15), mat="gun_steel")]),
               Part("chest_pistol_r", "body", (-2.2, 2.6, -3.2), (0, 0, -0.7), [Cube("chest_pistol_r", -0.5, 0, -0.5, 1, 5, 1, (0.1, 0, -0.05), mat="gun_wood"),
                                                                             Cube("chest_barrel_r", -0.5, 4, -0.5, 1, 3, 1, (-0.1, 0, -0.15), mat="gun_steel")])])


def style_marine():
    return (base_parts() + [Part("shako", "head", (0, -8.1, 0), cubes=[Cube("shako", -4, -6, -4, 8, 6, 8, (-0.45, 0, -0.45)),
                                                                     Cube("visor", -4, -1, -7, 8, 1, 3, (-0.4, -0.35, 0), mat="leather"),
                                                                     Cube("pompom", -1, -9, -4, 2, 3, 2, (-0.2, 0, -0.5))])]
            + extras() + epaulettes("epaulette", False) + cuffs(0.5) + scabbard(8)
            + [Part("pack", "body", cubes=[Cube("pack", -3, 1, 2, 6, 7, 3, (0, 0, -0.3)), Cube("bedroll", -4, -1, 2, 8, 2, 3, (-0.2, -0.1, -0.3))])])


def style_officer():
    return (base_parts(0.35) + tricorne(False) + extras() + sash() + tails(7) + epaulettes() + cuffs() + bootcuffs() + scabbard(12, (4.8, 9.2, 0.2)))


def style_commander():
    return (base_parts(0.4) + tricorne(True) + extras() + beard(3) + sash() + tails(8) + cape(13, 20) + epaulettes() + cuffs(0.7) + bootcuffs()
            + scabbard(12, (4.9, 9.2, 0.2))
            + [Part("musket_back", "body", (0, 5, 3.4), (0, 0, 0.55), [Cube("musket_stock", -1, -9, 0, 2, 7, 1, (-0.2, 0, 0), mat="gun_wood"),
                                                                      Cube("musket_barrel", -0.5, -2, 0, 1, 13, 1, (0, 0, -0.1), mat="gun_steel")])])


def style_warden():
    """(05/12) The guards of the Admiral's prison: a kepi with a short visor, a dark uniform, the ring of keys of the cells
    at the belt, the cutlass on the other side; the deeper their floor, the higher their rank (steel, then gold)."""
    return (base_parts(0.35) + [Part("kepi", "head", (0, -8.1, 0), cubes=[Cube("shako", -4, -3, -4, 8, 3, 8, (-0.45, 0, -0.45)),
                                                                        Cube("visor", -4, -1, -7, 8, 1, 3, (-0.4, -0.35, 0), mat="leather")])]
            + extras() + epaulettes("epaulette", False) + cuffs(0.5) + bootcuffs() + scabbard(10)
            + [Part("keys", "body", (-2.6, 9.4, -2.6), (0.05, 0, 0.12), [Cube("key_ring", -1.5, 0, -0.5, 3, 2, 1, (0, 0, -0.1), mat="steel"),
                                                                         Cube("key_a", -1.6, 1.6, -0.6, 1, 4, 1, (-0.1, 0, -0.15), mat="steel"),
                                                                         Cube("key_b", -0.3, 1.6, -0.9, 1, 5, 1, (-0.1, 0, -0.15), mat="gold"),
                                                                         Cube("key_c", 0.9, 1.6, -0.6, 1, 4, 1, (-0.1, 0, -0.15), mat="steel")]),
               Part("belt_pouch", "body", cubes=[Cube("belt_pouch", 1, 9, -3, 3, 2, 1, (0.1, 0, -0.2), mat="leather")])])


def style_merchant():
    return (base_parts(0.35) + [Part("beret", "head", (0, -8.0, 0), (0.05, 0, 0.14), [Cube("beret", -6, -2, -6, 12, 2, 12, (0, -0.2, 0)),
                                                                                    Cube("beret_band", -4, -1, -4, 8, 1, 8, 0.35, mat="band")]),
                                Part("feather", "beret", (4.0, -1.5, 0.5), (-0.6, 0.1, 0.5), [Cube("feather", 0, -9, -2, 0, 10, 7)])]
            + extras()
            + [Part("belly", "body", cubes=[Cube("belly", -4, 5, -4, 8, 6, 2, (0.25, 0, 0))]),
               Part("purse", "body", (3.4, 10.4, -3.2), (0, 0, -0.1), [Cube("purse", -1, 0, -1, 2, 3, 2, (0, 0, -0.2))]),
               Part("robe_r", "right_leg", cubes=[Cube("robe_r", -2, 0, -2, 4, 9, 4, (0.5, 0, 0.6), mat="robe")]),
               Part("robe_l", "left_leg", cubes=[Cube("robe_l", -2, 0, -2, 4, 9, 4, (0.5, 0, 0.6), mat="robe")])]
            + cuffs(0.6))


def style_copix():
    """Copix L'exterminateur: tricorne over a red scarf, long black mane and beard, bare arms, studded leather jerkin,
    crossed straps, red sash and ragged red cloth, four bottles of rum on the belt, a bandaged stump for a left arm."""
    return (base_parts(0.4) + tricorne(False) + bandana() + extras() + beard(4) + sash() + bootcuffs() + scabbard(13, (5.0, 9.4, 0.2)) + swig(True)
            + [Part("mane", "head", (0, -6.0, 3.9), (0.16, 0, 0), [Cube("mane", -4, 0, 0, 8, 9, 1, (0.2, 0, 0.2), mat="hair")]),
               Part("lock_r", "head", (-3.6, -2.5, -1.0), (0, 0, 0.06), [Cube("lock_r", -1.5, 0, -1, 2, 9, 2, (-0.2, 0, 0), mat="hair")]),
               Part("lock_l", "head", (3.6, -2.5, -1.0), (0, 0, -0.06), [Cube("lock_l", -0.5, 0, -1, 2, 9, 2, (-0.2, 0, 0), mat="hair")]),
               Part("stump", "body", (5, 2, 0), cubes=[Cube("stump", -1, -2, -2, 4, 5, 4, 0.15, mat="stump")]),
               Part("pauldron_r", "right_arm", (0, 0, 0), (0, 0, -0.14), [Cube("pauldron_r", -4.2, -3, -3, 5, 4, 6, (0.1, 0, -0.3), mat="studded"),
                                                                       Cube("pauldron_r2", -4.6, -0.5, -2.5, 2, 3, 5, (0, 0, -0.1), mat="studded")]),
               Part("bracer_r", "right_arm", cubes=[Cube("bracer_r", -3, 4, -2, 4, 5, 4, 0.55, mat="leather")]),
               Part("strap_a", "body", (3.3, 0.2, -2.45), (0, 0, 0.57), [Cube("strap_a", -0.5, 0, -0.5, 1, 13, 1, (0.3, 0, -0.15), mat="strap")]),
               Part("strap_b", "body", (-3.3, 0.2, -2.5), (0, 0, -0.57), [Cube("strap_b", -0.5, 0, -0.5, 1, 13, 1, (0.3, 0, -0.15), mat="strap")]),
               Part("pendant", "body", cubes=[Cube("pendant", -0.5, 2.5, -3.0, 1, 2, 1, (0, -0.25, -0.25), mat="gold")]),
               Part("rags", "body", (0, 10.8, 2.2), (0.08, 0, 0), [Cube("rags", -4.5, 0, 0, 9, 10, 1, (0, 0, -0.2), mat="cape")]),
               Part("rag_side", "body", (-4.2, 10.8, 0), (0, 0, 0.1), [Cube("rag_side", -1, 0, -2, 1, 9, 4, (0, 0, 0), mat="cape")]),
               Part("bottle", "body", (0, 0, 0), cubes=[Cube("bottle_a", 2.4, 10.2, -3.2, 2, 3, 2, -0.2, mat="bottle"),
                                                        Cube("bottle_b", 4.2, 10.2, -1.6, 2, 3, 2, -0.2, mat="bottle"),
                                                        Cube("bottle_c", 4.2, 10.2, 0.6, 2, 3, 2, -0.2, mat="bottle"),
                                                        Cube("bottle_d", 1.4, 10.2, 2.2, 2, 3, 2, -0.2, mat="bottle"),
                                                        Cube("cork_a", 2.9, 8.7, -2.7, 1, 2, 1, -0.15, mat="cork"),
                                                        Cube("cork_b", 4.7, 8.7, -1.1, 1, 2, 1, -0.15, mat="cork"),
                                                        Cube("cork_c", 4.7, 8.7, 1.1, 1, 2, 1, -0.15, mat="cork"),
                                                        Cube("cork_d", 1.9, 8.7, 2.7, 1, 2, 1, -0.15, mat="cork")])])


def V(**kw):
    kw["skin"] = SKINS[kw.get("skin", "tan")]
    kw["hair"] = HAIRS[kw.get("hair", "black")]
    return kw


RED, GREEN, BLUE, YELLOW, PURPLE = (160, 34, 38), (44, 104, 62), (44, 78, 150), (214, 170, 50), (104, 50, 130)
NAVY, CREAM, BROWN, GREY, TEAL = (30, 44, 92), (226, 214, 186), (96, 62, 40), (92, 92, 100), (34, 110, 112)
PBOOT = ((62, 44, 34), 9, True)

STYLES = {
    "pirate": (style_pirate, [
        V(skin="tan", hair="black", wrap=RED, shirt=CREAM, stripes=(150, 40, 44), sleeves="short", trousers=(46, 52, 84), boots=PBOOT, beard="stubble",
          jacket=dict(kind="vest", color=BROWN, length=17), sash=RED, flags=B_EARRING, gold_tooth=True),
        V(skin="light", hair="red", wrap=GREEN, shirt=WHITE, sleeves="long", trousers=BROWN, boots=PBOOT, beard="full",
          jacket=dict(kind="vest", color=(40, 38, 46), length=17, trim=(120, 120, 130)), sash=(196, 150, 40), flags=B_BEARD),
        V(skin="dark", hair="black", wrap=YELLOW, shirt=WHITE, stripes=(40, 60, 120), sleeves="bare", trousers=GREY, boots=PBOOT, beard="goatee",
          patch="R", sash=(40, 60, 120), flags=B_EARRING, tattoo=True, hairstyle="bald"),
        V(skin="brown", hair="grey", wrap=BLUE, shirt=(206, 184, 140), sleeves="long", trousers=(36, 34, 40), boots=PBOOT, beard="mustache", scar=True,
          jacket=dict(kind="vest", color=(44, 80, 56), length=17), sash=(120, 40, 100), flags=0),
        V(skin="pale", hair="blond", wrap=(36, 34, 40), skull=True, shirt=WHITE, sleeves="short", trousers=BROWN, boots=PBOOT, beard="none",
          sash=RED, flags=B_PONY, hairstyle="long", tattoo=True, eyes=(60, 130, 90)),
        V(skin="tan", hair="brown", wrap=PURPLE, shirt=WHITE, stripes=(60, 90, 150), sleeves="long", trousers=(160, 130, 90), boots=PBOOT, beard="full",
          patch="L", jacket=dict(kind="vest", color=(110, 70, 40), length=17, trim=(70, 44, 26)), sash=(190, 80, 30), flags=B_BEARD | B_EARRING),
    ]),
    "pirate_gunner": (style_gunner, [
        V(skin="light", hair="brown", shirt=CREAM, trousers=(60, 50, 44), boots=PBOOT, beard="stubble", hat_color=(74, 48, 30), hat_trim=(40, 28, 20),
          feather=(190, 40, 40), jacket=dict(kind="coat", color=(40, 60, 100), trim=(200, 160, 60), length=20, gap=3), sleeve=dict(cuff=(30, 44, 76)), sash=RED,
          leather=(70, 46, 30), flags=B_FEATHER),
        V(skin="dark", hair="black", shirt=WHITE, trousers=(70, 70, 80), boots=PBOOT, beard="full", hat_color=(40, 38, 44), hat_trim=(110, 110, 120),
          feather=(230, 230, 226), jacket=dict(kind="coat", color=(96, 60, 38), trim=(60, 38, 24), length=20, gap=3), sleeve=dict(cuff=(70, 44, 28)), sash=(196, 150, 40),
          flags=B_BEARD | B_FEATHER | B_EARRING),
        V(skin="tan", hair="grey", shirt=CREAM, stripes=(120, 40, 40), trousers=(44, 44, 52), boots=PBOOT, beard="mustache", patch="L", hat_color=(60, 60, 68),
          hat_trim=(30, 30, 34), jacket=dict(kind="coat", color=(86, 88, 98), trim=(40, 40, 46), length=20, gap=3), sleeve=dict(cuff=(60, 60, 70)), sash=(40, 100, 80), flags=0),
        V(skin="pale", hair="red", shirt=WHITE, trousers=BROWN, boots=PBOOT, beard="goatee", scar=True, hat_color=(90, 30, 34), hat_trim=(196, 150, 40),
          feather=(40, 38, 46), jacket=dict(kind="coat", color=(120, 34, 38), trim=(196, 150, 40), length=20, gap=3), sleeve=dict(cuff=(80, 24, 28)), sash=(40, 38, 46),
          flags=B_FEATHER | B_PONY, hairstyle="long"),
    ]),
    "pirate_captain": (style_captain, [
        V(skin="tan", hair="black", shirt=WHITE, trousers=(40, 38, 46), boots=((40, 32, 30), 12, False), beard="full", feather=(236, 234, 226),
          jacket=dict(kind="coat", color=(140, 28, 34), trim=GOLD, facing=(96, 18, 24), gap=3), sleeve=dict(cuff=(96, 18, 24)), cuff=(96, 18, 24),
          cape=(60, 16, 22), cape_lining=(30, 26, 30), cape_ragged=True, sash=(196, 150, 40), flags=B_BEARD | B_FEATHER | B_EARRING, hairstyle="long"),
        V(skin="pale", hair="grey", shirt=(206, 200, 190), trousers=(60, 30, 30), boots=((40, 32, 30), 12, False), beard="full", patch="R", feather=(150, 26, 32),
          hat_trim=(170, 170, 180), jacket=dict(kind="coat", color=(38, 36, 44), trim=(170, 170, 180), facing=(60, 58, 68), gap=3, buttons=(190, 190, 200)),
          sleeve=dict(cuff=(60, 58, 68)), cuff=(60, 58, 68), epaulette=(170, 170, 180), cape=(26, 24, 30), cape_lining=(110, 24, 30), cape_ragged=True, sash=RED,
          flags=B_BEARD | B_FEATHER, hairstyle="long"),
        V(skin="light", hair="red", shirt=WHITE, trousers=(226, 214, 186), boots=((60, 40, 30), 12, False), beard="full", scar=True, feather=(190, 40, 40),
          jacket=dict(kind="coat", color=(34, 52, 110), trim=GOLD, facing=(200, 60, 50), gap=3), sleeve=dict(cuff=(200, 60, 50)), cuff=(200, 60, 50),
          cape=(22, 34, 76), cape_lining=(120, 30, 30), cape_ragged=True, sash=(200, 60, 50), flags=B_BEARD | B_FEATHER | B_PONY, hairstyle="long", eyes=(60, 130, 90)),
        V(skin="dark", hair="black", shirt=CREAM, trousers=(50, 40, 34), boots=((36, 30, 30), 12, False), beard="goatee", feather=(30, 28, 34),
          jacket=dict(kind="coat", color=(36, 84, 60), trim=GOLD, facing=(22, 56, 40), gap=3), sleeve=dict(cuff=(22, 56, 40)), cuff=(22, 56, 40),
          cape=(20, 50, 36), cape_lining=(196, 150, 40), cape_ragged=True, sash=(130, 50, 120), flags=B_FEATHER | B_EARRING, gold_tooth=True),
    ]),
    "grand_corsair": (style_corsair, [
        V(skin="tan", hair="grey", shirt=(40, 38, 46), trousers=(34, 32, 38), boots=((30, 26, 28), 13, False), beard="full", feather=(170, 26, 34), hat_color=(30, 28, 34),
          jacket=dict(kind="coat", color=(34, 32, 40), trim=GOLD, facing=(110, 20, 28), gap=3), sleeve=dict(cuff=(110, 20, 28)), cuff=(60, 62, 72), gloves=(40, 34, 34),
          cape=(130, 22, 30), cape_lining=(30, 26, 30), cape_trim=GOLD, sash=(130, 22, 30), fur=(60, 46, 38), flags=B_BEARD | B_FEATHER | B_EARRING, scar=True, hairstyle="long"),
        V(skin="dark", hair="black", shirt=(60, 30, 80), trousers=(40, 30, 50), boots=((36, 28, 30), 13, False), beard="full", feather=(236, 234, 226), hat_color=(44, 26, 58),
          jacket=dict(kind="coat", color=(74, 34, 96), trim=GOLD, facing=(196, 150, 40), gap=3), sleeve=dict(cuff=(196, 150, 40)), cuff=(60, 62, 72), gloves=(40, 34, 34),
          cape=(28, 24, 32), cape_lining=(196, 150, 40), cape_trim=GOLD, sash=(196, 150, 40), fur=(200, 196, 186), steel=(150, 140, 110),
          flags=B_BEARD | B_FEATHER | B_EARRING, patch="L", hairstyle="long"),
        V(skin="pale", hair="blond", shirt=WHITE, trousers=(44, 40, 44), boots=((50, 34, 28), 13, False), beard="goatee", feather=(30, 28, 34), hat_color=(90, 18, 26),
          jacket=dict(kind="coat", color=(150, 26, 36), trim=GOLD, facing=(30, 44, 92), gap=3), sleeve=dict(cuff=(30, 44, 92)), cuff=(60, 62, 72), gloves=(60, 40, 30),
          cape=(26, 38, 84), cape_lining=(150, 26, 36), cape_trim=GOLD, sash=(30, 44, 92), fur=(40, 36, 36), flags=B_FEATHER | B_PONY, scar=True, hairstyle="long",
          eyes=(110, 150, 190)),
    ]),
    "copix": (style_copix, [
        V(skin="tan", hair="brown", wrap=(150, 26, 30), shirt=(64, 46, 38), neck=3, sleeves="bare", trousers=(48, 46, 52), boots=((92, 60, 38), 13, True),
          hat_color=(70, 48, 34), hat_trim=(52, 36, 26), jacket=dict(kind="vest", color=(64, 46, 38), length=19, gap=2, trim=(40, 30, 26), buttons=(196, 196, 204)),
          sash=(160, 30, 34), cape=(150, 24, 28), cape_lining=(110, 20, 24), cape_ragged=True, leather=(96, 62, 38), vest_leather=(74, 52, 40),
          studs=(186, 186, 194), tattoo=True, scar=True, eyes=(92, 70, 48), hairstyle="long", grip=(40, 30, 26), scabbard=(46, 34, 28),
          flags=B_BEARD | B_EARRING | B_ONE_ARM),
    ]),
    "marine": (style_marine, [
        V(skin="light", hair="brown", shirt=WHITE, neck=0, trousers=WHITE, shoes=BLACK, boots=(BLACK, 8, False), buckle=(60, 60, 66), beard="none", hairstyle="short",
          jacket=dict(kind="uniform", color=NAVY, facing=(170, 30, 36), collar=(170, 30, 36), crossbelts=WHITE, waistbelt=WHITE), sleeve=dict(cuff=(170, 30, 36)),
          cuff=(170, 30, 36), epaulette=(170, 30, 36), pompom=(190, 30, 34), flags=0),
        V(skin="tan", hair="black", shirt=WHITE, neck=0, trousers=WHITE, shoes=BLACK, boots=(BLACK, 8, False), buckle=(60, 60, 66), beard="mustache",
          jacket=dict(kind="uniform", color=NAVY, facing=(170, 30, 36), collar=(170, 30, 36), crossbelts=WHITE, waistbelt=WHITE), sleeve=dict(cuff=(170, 30, 36)),
          cuff=(170, 30, 36), epaulette=(170, 30, 36), pompom=(236, 234, 226), flags=0),
        V(skin="dark", hair="black", shirt=WHITE, neck=0, trousers=WHITE, shoes=BLACK, boots=(BLACK, 8, False), buckle=(60, 60, 66), beard="none", hairstyle="short",
          jacket=dict(kind="uniform", color=NAVY, facing=(170, 30, 36), collar=(170, 30, 36), crossbelts=WHITE, waistbelt=WHITE), sleeve=dict(cuff=(170, 30, 36)),
          cuff=(170, 30, 36), epaulette=(170, 30, 36), pompom=(190, 30, 34), flags=0),
        V(skin="pale", hair="blond", shirt=WHITE, neck=0, trousers=WHITE, shoes=BLACK, boots=(BLACK, 8, False), buckle=(60, 60, 66), beard="stubble", scar=True,
          jacket=dict(kind="uniform", color=NAVY, facing=(170, 30, 36), collar=(170, 30, 36), crossbelts=WHITE, waistbelt=WHITE), sleeve=dict(cuff=(170, 30, 36)),
          cuff=(170, 30, 36), epaulette=(170, 30, 36), pompom=(60, 130, 80), flags=0, eyes=(60, 130, 90)),
    ]),
    "navy_officer": (style_officer, [
        V(skin="light", hair="brown", shirt=WHITE, neck=0, trousers=WHITE, stockings=None, boots=(BLACK, 12, False), beard="none", hairstyle="long",
          jacket=dict(kind="uniform", color=(24, 36, 80), facing=WHITE, collar=GOLD, trim=GOLD, waistbelt=None), sleeve=dict(cuff=WHITE, shoulder=GOLD), cuff=WHITE,
          sash=(170, 30, 36), cockade=((236, 234, 226), (40, 70, 160)), scabbard=(30, 30, 40), grip=(30, 40, 84), flags=B_PONY),
        V(skin="tan", hair="black", shirt=WHITE, neck=0, trousers=WHITE, boots=(BLACK, 12, False), beard="mustache", hairstyle="short",
          jacket=dict(kind="uniform", color=(24, 36, 80), facing=(170, 30, 36), collar=GOLD, trim=GOLD), sleeve=dict(cuff=(170, 30, 36), shoulder=GOLD), cuff=(170, 30, 36),
          sash=(214, 170, 50), cockade=((236, 234, 226), (170, 30, 36)), scabbard=(30, 30, 40), grip=(30, 40, 84), flags=0),
        V(skin="dark", hair="grey", shirt=WHITE, neck=0, trousers=WHITE, boots=(BLACK, 12, False), beard="goatee", hairstyle="short",
          jacket=dict(kind="uniform", color=(24, 36, 80), facing=WHITE, collar=GOLD, trim=GOLD), sleeve=dict(cuff=WHITE, shoulder=GOLD), cuff=WHITE,
          sash=(236, 234, 226), cockade=((236, 234, 226), (40, 70, 160)), scabbard=(30, 30, 40), grip=(30, 40, 84), flags=0),
    ]),
    "navy_commander": (style_commander, [
        V(skin="light", hair="grey", shirt=WHITE, neck=0, trousers=WHITE, boots=(BLACK, 13, False), beard="mustache", hairstyle="long", feather=(236, 234, 226),
          jacket=dict(kind="uniform", color=(18, 28, 66), facing=WHITE, collar=GOLD, trim=GOLD, medals=[(190, 30, 34), (40, 90, 170), (60, 150, 80)]),
          sleeve=dict(cuff=WHITE, shoulder=GOLD), cuff=GOLD, sash=(170, 30, 36), cape=(22, 34, 78), cape_lining=(236, 234, 226), cape_trim=GOLD,
          cockade=((236, 234, 226), (170, 30, 36)), scabbard=(26, 26, 36), grip=(30, 40, 84), flags=B_FEATHER | B_PONY),
        V(skin="brown", hair="white", shirt=WHITE, neck=0, trousers=WHITE, boots=(BLACK, 13, False), beard="full", hairstyle="short", feather=(190, 30, 34),
          jacket=dict(kind="uniform", color=(18, 28, 66), facing=(170, 30, 36), collar=GOLD, trim=GOLD, medals=[(214, 170, 50), (190, 30, 34), (236, 234, 226)]),
          sleeve=dict(cuff=(170, 30, 36), shoulder=GOLD), cuff=GOLD, sash=(214, 170, 50), cape=(236, 234, 226), cape_lining=(22, 34, 78), cape_trim=GOLD,
          cockade=((236, 234, 226), (40, 70, 160)), scabbard=(26, 26, 36), grip=(30, 40, 84), flags=B_FEATHER | B_BEARD),
    ]),
    "navy_warden": (style_warden, [
        # Gardien (first floor): charcoal grey, black facings, no braid
        V(skin="tan", hair="brown", shirt=(200, 196, 188), neck=0, trousers=(50, 50, 58), boots=(BLACK, 10, False), beard="none", hairstyle="short",
          hat_color=(46, 46, 54), hat_trim=(30, 30, 34), jacket=dict(kind="uniform", color=(62, 64, 72), facing=(30, 30, 36), collar=(30, 30, 36), trim=(40, 40, 46),
          crossbelts=(36, 32, 30), waistbelt=(36, 32, 30), buttons=(150, 150, 160)), sleeve=dict(cuff=(30, 30, 36)), cuff=(30, 30, 36), epaulette=(62, 64, 72),
          scabbard=(36, 32, 30), grip=(36, 32, 30), leather=(52, 40, 32), steel=(150, 154, 164), flags=0),
        # Gardien-chef (second floor): slate, red facings, steel braid
        V(skin="light", hair="black", shirt=(200, 196, 188), neck=0, trousers=(44, 44, 52), boots=(BLACK, 12, False), beard="mustache", hairstyle="short",
          hat_color=(40, 42, 50), hat_trim=STEEL, jacket=dict(kind="uniform", color=(50, 54, 64), facing=(120, 26, 30), collar=STEEL, trim=STEEL,
          crossbelts=(30, 28, 28), waistbelt=(30, 28, 28), buttons=STEEL), sleeve=dict(cuff=(120, 26, 30), shoulder=STEEL), cuff=(120, 26, 30), epaulette=STEEL,
          scabbard=(30, 28, 28), grip=(120, 26, 30), leather=(46, 36, 30), steel=(170, 176, 188), flags=0, scar=True),
        # Maitre geolier (deepest floor): black, blood-red facings, gold braid
        V(skin="brown", hair="grey", shirt=(190, 186, 178), neck=0, trousers=(30, 30, 36), boots=(BLACK, 13, False), beard="full", hairstyle="short",
          hat_color=(26, 26, 30), hat_trim=GOLD, jacket=dict(kind="uniform", color=(28, 28, 34), facing=(110, 18, 24), collar=GOLD, trim=GOLD,
          crossbelts=(24, 22, 24), waistbelt=(24, 22, 24), buttons=GOLD), sleeve=dict(cuff=(110, 18, 24), shoulder=GOLD), cuff=(110, 18, 24), epaulette=GOLD,
          scabbard=(24, 22, 24), grip=(110, 18, 24), leather=(40, 30, 26), steel=(150, 150, 160), flags=B_BEARD, eyes=(90, 70, 50)),
    ]),
    "merchant": (style_merchant, [
        V(skin="light", hair="brown", shirt=CREAM, neck=1, trousers=(60, 40, 70), shoes=(70, 44, 30), beard="mustache", rosy=True, hat_color=(104, 44, 124),
          hat_trim=GOLD, feather=(236, 200, 60), jacket=dict(kind="robe", color=(104, 44, 124), trim=GOLD, facing=None), sleeve=dict(cuff=GOLD), cuff=(196, 150, 40),
          sash=(196, 150, 40), flags=B_FEATHER),
        V(skin="tan", hair="black", shirt=WHITE, neck=1, trousers=(30, 80, 84), shoes=(60, 40, 30), beard="full", hat_color=TEAL, hat_trim=GOLD,
          feather=(236, 234, 226), jacket=dict(kind="robe", color=TEAL, trim=GOLD), sleeve=dict(cuff=(226, 214, 186)), cuff=(226, 214, 186), sash=(190, 80, 30),
          flags=B_FEATHER | B_BEARD | B_EARRING),
        V(skin="pale", hair="red", shirt=CREAM, neck=1, trousers=(90, 30, 40), shoes=(50, 36, 30), beard="goatee", rosy=True, hat_color=(130, 30, 44),
          hat_trim=(226, 214, 186), feather=(60, 150, 90), jacket=dict(kind="robe", color=(130, 30, 44), trim=(226, 214, 186)), sleeve=dict(cuff=(226, 214, 186)),
          cuff=(226, 214, 186), sash=(40, 60, 110), flags=B_FEATHER, eyes=(60, 130, 90)),
        V(skin="dark", hair="grey", shirt=WHITE, neck=1, trousers=(30, 90, 60), shoes=(60, 40, 30), beard="full", hat_color=(34, 120, 76), hat_trim=(230, 130, 40),
          feather=(230, 130, 40), jacket=dict(kind="robe", color=(34, 120, 76), trim=(230, 130, 40)), sleeve=dict(cuff=(230, 130, 40)), cuff=(230, 130, 40),
          sash=(230, 130, 40), flags=B_FEATHER | B_BEARD),
    ]),
}

# Beard by rank (bigger beard = stronger): pirates < captains < Grand Corsairs, marines < officers < commanders, merchants small.
RANK_BEARDS = {
    "pirate": ["stubble", "short", "goatee", "mustache", "none", "short"],
    "pirate_gunner": ["stubble", "short", "mustache", "goatee"],
    "pirate_captain": ["full", "full", "full", "full"],
    "grand_corsair": ["grand", "grand", "grand"],
    "marine": ["none", "mustache", "none", "stubble"],
    "navy_officer": ["short", "short", "short"],
    "navy_commander": ["full", "full"],
    "navy_warden": ["none", "mustache", "full"],
    "merchant": ["mustache", "goatee", "goatee", "mustache"],
    "copix": ["grand"],
}
for _name, (_b, _vs) in STYLES.items():
    for _v, _beard in zip(_vs, RANK_BEARDS[_name]):
        _v["beard"] = _beard
        _v["flags"] = (_v.get("flags", 0) & ~B_BEARD) | (B_BEARD if BEARD_TIER[_beard] >= 3 else 0)

POSES = {
    "idle": {"right_arm": (0, 0, 0.12), "left_arm": (0, 0, -0.12)},
    "aim": {"right_arm": (-1.5, -0.1, 0), "left_arm": (-1.45, 0.55, 0), "head": (0.02, 0, 0)},
    "slash": {"right_arm": (-2.1, 0.35, 0.5), "left_arm": (0.3, 0, -0.25), "body": (0, 0.3, 0), "right_leg": (-0.4, 0, 0), "left_leg": (0.4, 0, 0)},
    "drink": {"left_arm": (-2.2, 0.45, 0.1), "head": (-0.45, 0, 0), "right_arm": (0.1, 0, 0.15)},
    "piano": {"right_leg": (-1.42, 0.12, 0), "left_leg": (-1.42, -0.12, 0), "right_arm": (-0.95, -0.15, 0), "left_arm": (-0.95, 0.15, 0), "head": (0.3, 0, 0)},
    "fiddle": {"left_arm": (-1.55, 0.55, 0), "right_arm": (-1.15, -0.15, 0), "head": (0.15, 0.35, 0.3)},
    "lute": {"left_arm": (-1.0, -0.3, -0.2), "right_arm": (-0.55, -0.5, 0), "head": (0.25, 0, 0)},
}
INSTRUMENT_PARTS = ("fiddle", "bow", "lute", "lute_neck", "swig", "swig_r")


def main():
    java = ["package dev.thievestides.client;", "",
            "import net.minecraft.client.model.geom.PartPose;", "import net.minecraft.client.model.geom.builders.CubeDeformation;",
            "import net.minecraft.client.model.geom.builders.CubeListBuilder;", "import net.minecraft.client.model.geom.builders.LayerDefinition;",
            "import net.minecraft.client.model.geom.builders.MeshDefinition;", "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
            "/** Generated by tools/make_mobs.py. Do not edit by hand. */", "public final class SeafarerMeshes {", "    private SeafarerMeshes() {}", ""]
    shots = []
    for name, (builder, variants) in STYLES.items():
        parts = builder()
        pack(parts)
        java.append(java_layer(name, parts))
        java.append("")
        java.append("    public static final int[] %s_FLAGS = {%s};" % (name.upper(), ", ".join(str(v.get("flags", 0)) for v in variants)))
        java.append("")
        for i, v in enumerate(variants):
            img = paint(parts, v)
            path = os.path.join(ASSETS, "textures", "entity", name, "%d.png" % i)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            img.save(path)
            if PREV:
                hidden = set()
                fl = v.get("flags", 0)
                if not fl & B_BEARD:
                    hidden.add("beard")
                if not fl & B_PONY:
                    hidden.add("ponytail")
                if not fl & B_EARRING:
                    hidden.add("earring")
                if not fl & B_FEATHER:
                    hidden.update(("feather", "feather2"))
                if fl & B_ONE_ARM:
                    hidden.add("left_arm")
                else:
                    hidden.add("stump")
                if name == "marine" and i % 2 == 0:
                    hidden.update(("scabbard",))
                elif name == "marine":
                    hidden.update(("pack",))
                pose = POSES["idle"]
                hidden.update(INSTRUMENT_PARTS)
                shots.append((name, i, preview(parts, img, pose, hidden, yaw=28), preview(parts, img, pose, hidden, yaw=205)))
                if name == "pirate" and i == 0:
                    for mus, show_ in (("fiddle", ("fiddle", "bow")), ("lute", ("lute", "lute_neck")), ("piano", ())):
                        h3 = (set(hidden) - set(show_)) | {"sheathed"}
                        shots.append(("musicians", 0, preview(parts, img, POSES[mus], h3, yaw=215), preview(parts, img, POSES[mus], h3, yaw=150)))
                if i == 0:
                    extra = "aim" if name in ("pirate_gunner", "marine", "navy_commander") else "drink" if name == "pirate" else "slash"
                    if name == "copix":
                        extra = "slash"
                    hid2 = set(hidden) | ({"sheathed"} if extra == "slash" else set()) | ({"holstered"} if extra == "aim" else set())
                    shots.append((name, 9, preview(parts, img, POSES[extra], hid2, yaw=40), preview(parts, img, POSES[extra], hid2, yaw=-60)))
    java.append("}")
    out = os.path.join(ROOT, "src", "main", "java", "dev", "thievestides", "client", "SeafarerMeshes.java")
    with open(out, "w") as f:
        f.write("\n".join(java) + "\n")
    # (the old flat textures, entity/<name>.png, were removed long ago: the bosses' own textures live there now)
    if PREV:
        groups = {}
        for name, i, a, b in shots:
            groups.setdefault(name, []).append((a, b))
        for name, lst in groups.items():
            sheet = Image.new("RGB", (600 * ((len(lst) + 1) // 2), 840))
            for k, (a, b) in enumerate(lst):
                sheet.paste(a, ((k // 2) * 600, (k % 2) * 420))
                sheet.paste(b, ((k // 2) * 600 + 300, (k % 2) * 420))
            sheet.save(os.path.join(PREV, "mob_%s.png" % name))
    print("mobs ok")


if __name__ == "__main__":
    main()
