"""Pirate skins (64x64 humanoid layout), item icons and cannon textures. Run from the project root."""
import math
import random
from PIL import Image, ImageDraw

OUT = "src/main/resources/assets/behemoon_pirates/textures/"
rnd = random.Random(7)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + ((c[3],) if len(c) > 3 else (255,))


def noisy(c, amount=6):
    d = rnd.randint(-amount, amount)
    return tuple(max(0, min(255, v + d)) for v in c[:3]) + (255,)


class Skin:
    """Paints the faces of the boxes of a 64x64 humanoid texture."""

    def __init__(self):
        self.img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.px = self.img.load()

    # box at texture offset (u, v), size w (x) h (y) d (z)
    @staticmethod
    def faces(u, v, w, h, d):
        return {
            "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
            "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h),
        }

    def fill(self, rect, fn):
        x0, y0, w, h = rect
        for y in range(h):
            for x in range(w):
                c = fn(x, y, w, h)
                if c is not None:
                    self.px[x0 + x, y0 + y] = c

    def box(self, u, v, w, h, d, side_fn, top_fn=None, bottom_fn=None, front_fn=None):
        f = self.faces(u, v, w, h, d)
        for name in ("right", "left", "back", "front"):
            fn = front_fn if (name == "front" and front_fn) else side_fn
            self.fill(f[name], fn)
        self.fill(f["top"], top_fn or (lambda x, y, w_, h_: side_fn(x, 0, w_, h)))
        self.fill(f["bottom"], bottom_fn or (lambda x, y, w_, h_: side_fn(x, h - 1, w_, h)))

    def save(self, path):
        self.img.save(path)


SKIN = (196, 146, 104)
SKIN_D = (168, 118, 80)
WHITE = (232, 226, 210)
RED = (168, 32, 36)
RED_D = (120, 20, 24)
BROWN = (92, 60, 34)
BROWN_D = (60, 38, 20)
BLACK = (28, 24, 26)
GOLD = (224, 180, 64)
NAVY = (34, 48, 92)
NAVY_D = (22, 32, 64)
BEARD_BROWN = (78, 48, 26)
BEARD_BLACK = (30, 26, 28)


def face(x, y, w, h, *, band, beard, patch=False, eyes=(1, 5)):
    if y <= 1:
        return noisy(band)
    if y == 2:
        return noisy(SKIN)
    if y == 3:
        if patch and x in (5, 6):
            return BLACK
        if x in (eyes[0], eyes[0] + 1, eyes[1], eyes[1] + 1):
            return WHITE + (255,) if x in (eyes[0], eyes[1]) else (40, 30, 26, 255)
        if patch and x in (2, 3, 4, 7):
            return BLACK if y == 3 and x == 7 else noisy(SKIN)
        return noisy(SKIN)
    if y == 4:
        return SKIN_D + (255,) if x in (3, 4) else noisy(SKIN)
    if y == 5:
        return noisy(beard) if x in (0, 1, 6, 7) else (noisy(SKIN) if x not in (2, 5) else noisy(beard))
    return noisy(beard) if not (y == 6 and x in (3, 4)) else (120, 50, 40, 255)


def head(sk, *, band, beard, patch=False, band_back=True):
    def side(x, y, w, h):
        if y <= 1:
            return noisy(band)
        if y >= 5:
            return noisy(beard) if x >= w - 3 or x <= 2 else noisy(SKIN)
        return noisy(SKIN) if y > 2 or not band_back else noisy(band)

    sk.box(0, 0, 8, 8, 8, side, top_fn=lambda x, y, w, h: noisy(band),
           bottom_fn=lambda x, y, w, h: noisy(beard), front_fn=lambda x, y, w, h: face(x, y, w, h, band=band, beard=beard, patch=patch))
    # back of the head: bandana knot / hair
    f = sk.faces(0, 0, 8, 8, 8)["back"]
    sk.fill(f, lambda x, y, w, h: noisy(band) if y <= 2 or (y == 3 and x in (3, 4)) else noisy(beard if y >= 4 else BROWN_D))


def body(sk, shirt_fn, belt=True):
    def side(x, y, w, h):
        if belt and y in (8, 9):
            return GOLD + (255,) if (y == 8 and x in (3, 4) and w == 8) else noisy(BROWN_D)
        if y >= 10:
            return noisy((70, 52, 40))
        return shirt_fn(x, y, w, h)

    sk.box(16, 16, 8, 12, 4, side)


def arm(sk, sleeve_fn, sleeve_len=6, hand=SKIN):
    def side(x, y, w, h):
        if y < sleeve_len:
            return sleeve_fn(x, y, w, h)
        return noisy(hand)

    sk.box(40, 16, 4, 12, 4, side, bottom_fn=lambda x, y, w, h: noisy(SKIN_D))


def leg(sk, pants, boots=BLACK, boot_from=8):
    def side(x, y, w, h):
        if y >= boot_from:
            return noisy(boots) if y != boot_from else noisy(shade(boots, 1.4))
        return noisy(pants)

    sk.box(0, 16, 4, 12, 4, side)


def stripes(a, b):
    return lambda x, y, w, h: noisy(a if y % 2 == 0 else b)


# ---------------------------------------------------------------- sailor
s = Skin()
head(s, band=RED, beard=BEARD_BROWN)
body(s, stripes(WHITE, RED))
arm(s, stripes(WHITE, RED), sleeve_len=7)
leg(s, (64, 52, 44))
s.save(OUT + "entity/pirate.png")

# ---------------------------------------------------------------- gunner (blue coat, black bandana, eye patch)
g = Skin()
head(g, band=BLACK, beard=BEARD_BLACK, patch=True)


def coat(x, y, w, h):
    if w == 8 and x in (3, 4):
        return WHITE + (255,) if y < 8 else noisy(NAVY_D)
    if w == 8 and x in (2, 5) and y % 3 == 1:
        return GOLD + (255,)
    return noisy(NAVY)


body(g, coat)
arm(g, lambda x, y, w, h: GOLD + (255,) if y == 8 else noisy(NAVY), sleeve_len=9)
leg(g, (88, 70, 50), boots=BROWN_D, boot_from=7)
g.save(OUT + "entity/pirate_gunner.png")

# ---------------------------------------------------------------- captain (red long coat, tricorn hat on the hat layer, black beard)
c = Skin()
head(c, band=BLACK, beard=BEARD_BLACK, patch=True)


def captain_coat(x, y, w, h):
    if w == 8 and x in (3, 4) and y < 9:
        return WHITE + (255,) if y < 3 else (200, 196, 180, 255)
    if w == 8 and x in (2, 5) and y % 2 == 1 and y < 10:
        return GOLD + (255,)
    if y >= 10:
        return noisy(RED_D)
    return noisy(RED)


def captain_body_side(x, y, w, h):
    if y in (8,):
        return noisy(BLACK) if not (w == 8 and x in (3, 4)) else GOLD + (255,)
    return captain_coat(x, y, w, h)


c.box(16, 16, 8, 12, 4, captain_body_side)
arm(c, lambda x, y, w, h: noisy(GOLD) if y in (8, 9) else noisy(RED), sleeve_len=10, hand=SKIN)
leg(c, BLACK, boots=(48, 30, 18), boot_from=6)


# tricorn: hat layer (texture offset 32,0), black with gold trim and a white skull on the front
def hat_side(x, y, w, h):
    if y <= 2:
        return noisy(BLACK)
    if y == 3:
        return GOLD + (255,)
    return None


def hat_front(x, y, w, h):
    if y == 3:
        return GOLD + (255,)
    if y <= 2:
        if (y == 0 and x in (3, 4)) or (y == 1 and x in (2, 3, 4, 5)) or (y == 2 and x in (3, 4)):
            return (236, 232, 220, 255)
        return noisy(BLACK)
    return None


c.box(32, 0, 8, 8, 8, hat_side, top_fn=lambda x, y, w, h: noisy(BLACK), bottom_fn=lambda x, y, w, h: None, front_fn=hat_front)
c.save(OUT + "entity/pirate_captain.png")


# ---------------------------------------------------------------- items (16x16)
def icon():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def cannonball():
    im = icon()
    p = im.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 5.6:
                l = 1.0 - math.hypot(x - 5.5, y - 5.5) / 9.0
                v = int(30 + 70 * max(0, l))
                p[x, y] = (v, v, v + 6, 255)
            elif d <= 6.4:
                p[x, y] = (14, 14, 16, 255)
    p[5, 5] = (150, 150, 158, 255)
    return im


def doubloon():
    im = icon()
    p = im.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 6.2:
                p[x, y] = (232, 186, 60, 255) if d < 5.0 else (176, 128, 30, 255)
    for (x, y) in [(6, 5), (7, 5), (8, 5), (9, 5), (5, 6), (6, 6), (9, 6), (10, 6), (6, 7), (7, 7), (8, 7), (9, 7), (7, 8), (8, 8), (6, 10), (8, 10), (7, 9), (9, 9)]:
        p[x, y] = (150, 104, 22, 255)
    p[5, 4] = (255, 240, 170, 255)
    return im


def rum():
    im = icon()
    d = ImageDraw.Draw(im)
    d.rectangle([7, 1, 8, 4], fill=(110, 70, 40))
    d.rectangle([7, 0, 8, 0], fill=(160, 120, 80))
    d.rectangle([5, 5, 10, 14], fill=(96, 46, 18))
    d.rectangle([4, 7, 11, 14], fill=(110, 54, 20))
    d.rectangle([5, 9, 10, 12], fill=(226, 210, 170))
    d.point([(7, 10), (8, 10), (7, 11)], fill=(30, 24, 20))
    d.line([5, 7, 5, 13], fill=(160, 100, 50))
    return im


def saber(blade, hilt, guard):
    im = icon()
    p = im.load()
    # curved blade from bottom-left to top-right
    pts = []
    for i in range(11):
        x = 4 + i
        y = 11 - i + (1 if 3 <= i <= 6 else 0)
        pts.append((x, y))
    for (x, y) in pts:
        if 0 <= x < 16 and 0 <= y < 16:
            p[x, y] = blade
            if 0 <= y + 1 < 16:
                p[x, y + 1] = shade(blade, 0.7)
    p[15, 1] = shade(blade, 1.2)
    for (x, y) in [(2, 11), (3, 12), (4, 13), (3, 10), (5, 12)]:
        p[x, y] = guard
    for (x, y) in [(2, 13), (1, 14), (0, 15)]:
        p[x, y] = hilt
    p[3, 14] = guard
    return im


def flintlock():
    im = icon()
    d = ImageDraw.Draw(im)
    d.rectangle([3, 5, 14, 6], fill=(90, 92, 100))
    d.line([3, 5, 14, 5], fill=(150, 152, 160))
    d.rectangle([2, 6, 7, 8], fill=(110, 70, 36))
    d.polygon([(2, 7), (5, 7), (4, 13), (1, 13)], fill=(96, 58, 28))
    d.line([1, 13, 4, 13], fill=(200, 160, 60))
    d.point([(6, 4), (7, 4)], fill=(60, 60, 66))
    d.line([5, 9, 6, 10], fill=(60, 60, 66))
    return im


cannonball().save(OUT + "item/cannonball.png")
doubloon().save(OUT + "item/doubloon.png")
rum().save(OUT + "item/rum.png")
saber((206, 210, 220, 255), (80, 48, 24, 255), (196, 160, 60, 255)).save(OUT + "item/pirate_saber.png")
saber((120, 230, 230, 255), (30, 24, 26, 255), (240, 200, 70, 255)).save(OUT + "item/captain_saber.png")
flintlock().save(OUT + "item/flintlock_pistol.png")

# ---------------------------------------------------------------- cannon block textures
wood = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        base = (98, 64, 36) if (y // 4) % 2 == 0 else (88, 56, 30)
        wood.putpixel((x, y), noisy(base, 7))
for y in (3, 7, 11, 15):
    for x in range(16):
        wood.putpixel((x, y), (60, 38, 20, 255))
wood.save(OUT + "block/cannon_wood.png")
iron = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        iron.putpixel((x, y), noisy((52, 54, 60), 5))
for x in range(16):
    iron.putpixel((x, 0), (90, 92, 100, 255))
    iron.putpixel((x, 15), (30, 30, 34, 255))
iron.save(OUT + "block/cannon_iron.png")
print("textures ok")
