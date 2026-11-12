"""Kabuto (helmet with neck guard and front crest) + menpo (face mask) for both themes. Bedrock space, y up, -z = front."""
import math

from geokit import Bone, sym

THEMES = {
    "enderite": dict(plate="e_plate", plate_dark="e_plate_dark", lame="e_lame", trim="e_trim", dark="e_dark",
                     crystal="e_crystal", eye="e_eye", crest="kuwagata", mouth="e_trim", tehen="e_crystal"),
    "behemoth": dict(plate="b_plate", plate_dark="b_plate_dark", lame="b_lame", trim="b_trim", dark="b_dark",
                     crystal="b_crystal", eye="b_eye", crest="crescent", mouth="b_fang", tehen="b_crystal",
                     moon="b_moon"),
}


def crescent_cells(cx=0.0, outer=(36.0, 6.6), inner=(37.7, 6.0), x_range=(-8, 8), y_range=(28, 40)):
    """1px cells of a horns-up crescent: inside the outer disc, outside the inner disc."""
    cells = []
    for x in range(*x_range):
        for y in range(*y_range):
            px, py = x + 0.5, y + 0.5
            in_outer = (px - cx) ** 2 + (py - outer[0]) ** 2 <= outer[1] ** 2
            in_inner = (px - cx) ** 2 + (py - inner[0]) ** 2 <= inner[1] ** 2
            if in_outer and not in_inner:
                cells.append((x, y))
    return cells


def column_runs(cells):
    """Merges vertical runs of cells into (x, y_bottom, height)."""
    cols = {}
    for x, y in cells:
        cols.setdefault(x, []).append(y)
    runs = []
    for x, ys in sorted(cols.items()):
        ys.sort()
        start = prev = ys[0]
        for y in ys[1:] + [None]:
            if y is not None and y == prev + 1:
                prev = y
                continue
            runs.append((x, start, prev - start + 1))
            if y is not None:
                start = prev = y
    return runs


def build(theme):
    t = THEMES[theme]
    head = Bone("armorHead", (0, 24, 0))
    root = Bone("bipedHead", (0, 24, 0), children=[head])

    # ---------------------------------------------------------------- hachi (bowl)
    kabuto = Bone("kabuto", (0, 29, 0))
    head.add(kabuto)
    kabuto.box((-5, 29, -5), (10, 4, 10), t["plate"])                # clear of the skin's hat layer (+-4.5)
    kabuto.box((-4, 33, -4), (8, 1, 8), t["plate"])
    kabuto.box((-3, 34, -3), (6, 1, 6), t["plate"])
    kabuto.box((-1, 35, -1), (2, 1, 2), t["tehen"])
    kabuto.box((-5.5, 28.5, -5.5), (11, 1, 11), t["trim"])          # koshimaki band
    sym(kabuto, (-5.5, 29.5, -0.5), (1, 3, 1), t["trim"])            # side ribs
    kabuto.box((-0.5, 29.5, 4.5), (1, 3, 1), t["trim"])              # back rib
    sym(kabuto, (-4.25, 33.5, -0.5), (1, 1, 1), t["trim"])           # rib ends on the crown

    # ---------------------------------------------------------------- mabizashi (visor)
    visor = Bone("mabizashi", (0, 28.5, -5))
    head.add(visor)
    visor.box((-4.5, 28.5, -7), (9, 1, 2), t["plate_dark"])
    visor.box((-4, 28, -7.5), (8, 1, 1), t["trim"])

    # ---------------------------------------------------------------- shikoro (neck guard): 3 laced lames
    shikoro = Bone("shikoro", (0, 28, 4))
    head.add(shikoro)
    for k, (y, off) in enumerate(((26.75, 5.0), (25.5, 5.75), (24.25, 6.5))):
        depth = int(math.ceil(off + 1 + 2.5))                          # sides start 2.5px behind the face
        sym(shikoro, (off, y, off + 1 - depth), (1, 2, depth), t["lame"], seed=k)
        width = int(math.ceil(2 * (off + 1)))
        shikoro.box((-width / 2, y, off), (width, 2, 1), t["lame"], seed=k)

    # ---------------------------------------------------------------- fukigaeshi (turned-back wings) + mon
    wings = Bone("fukigaeshi", (0, 27, -3.5))
    head.add(wings)
    sym(wings, (4.75, 25.75, -4.25), (2, 3, 1), t["plate"])
    sym(wings, (4.75, 28.5, -4.25), (2, 1, 1), t["trim"])
    sym(wings, (5.25, 26.75, -4.5), (1, 1, 1), t["trim"])          # mon (family crest stud)

    # ---------------------------------------------------------------- maedate (front crest)
    crest = Bone("maedate", (0, 30.5, -5.5))
    head.add(crest)
    crest.box((-1, 29.5, -5.75), (2, 2, 1), t["trim"])               # haraidate mount
    if t["crest"] == "kuwagata":
        # an Enderite crystal between two rising horns
        crest.box((-0.5, 30, -6.5), (1, 5, 1), t["crystal"])
        crest.box((-1.5, 31, -6.5), (3, 2, 1), t["crystal"])
        for i, (x, y, h) in enumerate(((1.0, 30.5, 3), (2.0, 32.5, 3), (2.75, 34.5, 3))):
            sym(crest, (x, y, -6.25), (1, h, 1), "e_horn", seed=i)
        sym(crest, (3.25, 37.0, -6.25), (1, 2, 1), t["crystal"])
    else:
        # a wide glowing crescent moon, horns up
        for x, y, h in column_runs(crescent_cells()):
            crest.box((x, y, -6.5), (1, h, 1), t["moon"], seed=x)
        crest.box((-1, 29.25, -6.75), (2, 1, 1), t["crystal"])     # moonstone at the root of the crescent
        # crystal shards growing from the bowl
        for i, (x, y, z, h) in enumerate(((4.75, 31, -2.5, 2), (5.0, 30.5, 1.5, 3), (2.5, 33.5, 2.0, 2))):
            sym(crest, (x, y, z), (1, h, 1), t["crystal"], seed=i)
        crest.box((-0.5, 34.5, 2.5), (1, 2, 1), t["crystal"])

    # ---------------------------------------------------------------- menpo (face mask) + glowing eyes
    menpo = Bone("menpo", (0, 25, -5))
    head.add(menpo)
    menpo.box((-5, 26.75, -5), (10, 2, 1), t["dark"])                # shadow behind the eye slit (hides the face)
    sym(menpo, (1, 27, -5.25), (2, 1, 1), t["eye"])
    menpo.box((-4.5, 24, -5.5), (9, 3, 1), t["plate"])               # mask plate
    sym(menpo, (4, 24, -5), (1, 4, 3), t["plate"])                    # cheek guards
    menpo.box((-1, 25.75, -6.5), (2, 2, 1), t["plate"])               # nose
    if theme == "enderite":
        menpo.box((-2.5, 24.5, -5.75), (5, 1, 1), t["dark"])         # mouth slit
        menpo.box((-2, 23.5, -6), (4, 1, 1), t["trim"])               # chin
    else:
        menpo.box((-2.5, 24.5, -5.75), (5, 1, 1), t["dark"])
        sym(menpo, (1.5, 23.75, -6), (1, 1, 1), t["mouth"])           # crystal fangs
        menpo.box((-1, 23.5, -5.75), (2, 1, 1), t["plate"])           # chin
    # yodare-kake (throat guard)
    menpo.box((-4, 22.5, -5.25), (8, 2, 1), t["lame"], seed=7)
    menpo.box((-3.5, 21.25, -5.0), (7, 2, 1), t["lame"], seed=8)
    return root
