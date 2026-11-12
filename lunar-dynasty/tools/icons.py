"""16x16 inventory icons: armor pieces are rendered from the real 3D models and reduced to pixel art;
the smithing template is drawn by hand."""
import numpy as np
from PIL import Image

import geokit as gk
import armor
from materials import MATERIALS, rgb, E2, E4, E6, E7, B1, B3, CRYSTAL, CRYSTAL_LIGHT, CRYSTAL_HOT, CORD

# Hand-drawn 16x16 pixel art. K outline, P plate, H highlight, S shadow, L lacing, T trim, C crystal/moon, E eyes,
# D dark cloth. The crest rows differ per theme.
HELMET_BASE = [
    "................",
    "................",
    "................",
    ".....KKKKKK.....",
    "....KHHHHHHK....",
    "...KHPPPPPPPK...",
    "..KHPPPPPPPPSK..",
    ".KTTTTTTTTTTTTK.",
    "KLLKDDDDDDDDKLLK",
    "KLLKDEEDDEEDKLLK",
    "KLLKPPPPPPPPKLLK",
    "KLLLKPPSSPPKLLLK",
    "KLLLLKPPPPKLLLLK",
    ".KKLLKLLLLKLLKK.",
    "...KK.KKKK.KK...",
    "................",
]
CREST = {
    "enderite": [
        "..C..........C..",
        "...T...CC...T...",
        "....T.CCCC.T....",
        ".....TKCCKT.....",
        "....KHHCCHHK....",
    ],
    "behemoth": [
        ".C............C.",
        ".CC..........CC.",
        "..CC........CC..",
        "...CCCKKKKCCC...",
        "....KHCCCCHK....",
    ],
}
CHEST = [
    "................",
    "................",
    ".KKK.KKKKKK.KKK.",
    "KTTTKHHHHHHKTTTK",
    "KLLLKHP{a}PHKLLLK",
    "KLLLKP{b}PKLLLK",
    "KLLLKPP{c}PPKLLLK",
    "KLLLKLLLLLLKLLLK",
    "KLLLKPPPPPPKLLLK",
    "KSSSKLLLLLLKSSSK",
    ".KKKKPPPPPPKKKK.",
    "....KLLLLLLK....",
    "....KPPPPPPK....",
    "....KLLLLLLK....",
    "....KKKKKKKK....",
    "................",
]
EMBLEM = {"enderite": ("CC", "CCCC", "CC"), "behemoth": ("PP", "CPPC", "CC")}
LEGS = [
    "................",
    "................",
    "..KKKKKKKKKKKK..",
    "..KDDDDTTDDDDK..",
    ".KLLLLLKKLLLLLK.",
    ".KPPPPPKKPPPPPK.",
    ".KLLLLLKKLLLLLK.",
    "KPPPPPPKKPPPPPPK",
    "KLLLLLLKKLLLLLLK",
    "KKKKKKKKKKKKKKKK",
    "..KDDDK..KDDDK..",
    "..KLLLK..KLLLK..",
    "..KDDDK..KDDDK..",
    "..KDDDK..KDDDK..",
    "..KKKKK..KKKKK..",
    "................",
]
BOOTS = [
    "................",
    "................",
    "................",
    "..KKKK...KKKK...",
    "..KTCK...KTCK...",
    "..KPHK...KPHK...",
    "..KPHK...KPHK...",
    "..KPHK...KPHK...",
    "..KDDK...KDDK...",
    "..KPPK...KPPK...",
    "KKKPPK.KKKPPK...",
    "KPPPPK.KPPPPK...",
    "KTTTTK.KTTTTK...",
    "KKKKKK.KKKKKK...",
    "................",
    "................",
]
PALETTE = {
    "enderite": dict(K=rgb("01110e"), P=rgb("0b4d42"), H=rgb("258474"), S=rgb("05372f"), L=(rgb("349988"), rgb("0b4d42")),
                     T=rgb("349988"), C=rgb("8cf4e2"), E=rgb("c8fff5"), D=rgb("032620")),
    "behemoth": dict(K=rgb("0a060d"), P=rgb("33273f"), H=rgb("5f4c70"), S=rgb("221829"), L=(rgb("8a4bb8"), rgb("2a1f33")),
                     T=rgb("6e3592"), C=rgb("d58bff"), E=rgb("ffb8f2"), D=rgb("170f1c")),
}


def draw(rows, theme, seed):
    pal = PALETTE[theme]
    rng = np.random.default_rng(seed)
    out = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        assert len(row) == 16, (row, len(row))
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            col = pal[ch]
            if ch == "L":
                col = col[0] if x % 2 == 0 else col[1]
            col = np.array(col) * (0.94 + 0.12 * rng.random())
            if ch == "C" and (x + y) % 3 == 0:
                col = np.clip(col * 1.15 + 0.1, 0, 1)
            out[y, x, :3] = col
            out[y, x, 3] = 1
    return Image.fromarray((np.clip(out, 0, 1) * 255).astype(np.uint8), "RGBA")


def armor_icon(theme, piece):
    if piece == "helmet":
        rows = list(HELMET_BASE)
        for i, r in enumerate(CREST[theme]):
            rows[i] = "".join(c if c != "." else rows[i][j] for j, c in enumerate(r))
    elif piece == "chestplate":
        a, b, c = EMBLEM[theme]
        rows = [r.replace("{a}", a).replace("{b}", b).replace("{c}", c) for r in CHEST]
    elif piece == "leggings":
        rows = LEGS
    else:
        rows = BOOTS
    return draw(rows, theme, hash((theme, piece)) & 0xffff)


SLOT_BONES = ("helmet", "chestplate", "leggings", "boots")


def template_icon(theme="behemoth"):
    """Lunar upgrade smithing template: a violet stone tablet with a glowing crescent."""
    tab = [
        "................",
        "..############..",
        ".#oooooooooooo#.",
        ".#o..........o#.",
        ".#o...cccc...o#.",
        ".#o..cc......o#.",
        ".#o.cc.......o#.",
        ".#o.c........o#.",
        ".#o.c........o#.",
        ".#o.cc.......o#.",
        ".#o..cc......o#.",
        ".#o...cccc...o#.",
        ".#o..........o#.",
        ".#oooooooooooo#.",
        "..############..",
        "................",
    ]
    rng = np.random.default_rng(7)
    out = np.zeros((16, 16, 4))
    for y, row in enumerate(tab):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            if ch == "#":
                col = rgb("120c17")
            elif ch == "o":
                col = B3 * (1.1 if y < 8 else 0.85)
            elif ch == "c":
                col = CRYSTAL_LIGHT if (x + y) % 3 else CRYSTAL_HOT
            out[y, x, :3] = col
            out[y, x, 3] = 1
    # stone fill
    for y in range(3, 13):
        for x in range(3, 13):
            if tab[y][x] == ".":
                out[y, x, :3] = (B1 * 0.8 + B3 * 0.2) * (0.9 + 0.2 * rng.random())
                out[y, x, 3] = 1
    return Image.fromarray((np.clip(out, 0, 1) * 255).astype(np.uint8), "RGBA")


if __name__ == "__main__":
    import sys
    outdir = sys.argv[1]
    tiles = []
    for theme in ("enderite", "behemoth"):
        for piece in SLOT_BONES:
            im = armor_icon(theme, piece)
            im.save(f"{outdir}/{theme}_samurai_{piece}.png")
            tiles.append(im)
    t = template_icon()
    t.save(f"{outdir}/lunar_upgrade_smithing_template.png")
    tiles.append(t)
    sheet = Image.new("RGBA", (len(tiles) * 18 * 8, 18 * 8), (40, 38, 48, 255))
    for i, im in enumerate(tiles):
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (i * 144 + 8, 8))
    sheet.save(f"{outdir}/icons_preview.png")
