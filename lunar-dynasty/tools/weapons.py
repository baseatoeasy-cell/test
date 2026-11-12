"""
The four weapons of each set, modelled along +y (tip up), blade width along x, thickness along z.
Katana, wakizashi and odachi share one builder (blade length, handle length, guard size); the naginata is a polearm.
Display transforms (how the weapon sits in the hand, in the GUI...) are computed in display.py.
"""
from geokit import Bone, sym
from helmets import crescent_cells, column_runs

SEG = 4  # px per blade segment


def sori(k, n):
    """Curvature: offset of blade segment k (of n) towards the spine (-x)."""
    return -0.34 * n * (k / n) ** 1.5


def blade_weapon(theme, segments=6, handle=8, guard=5, blade_base=1.5):
    e = theme == "enderite"
    blade_m, edge_m = ("e_blade", "e_edge") if e else ("b_blade", "b_edge")
    trim, wrap = ("e_trim", "e_wrap") if e else ("b_trim", "b_wrap")
    crystal = "e_crystal" if e else "b_crystal"
    plate = "e_plate" if e else "b_plate"

    root = Bone("weapon", (0, 0, 0))
    blade = Bone("blade", (0, blade_base, 0))
    hilt = Bone("hilt", (0, 0, 0))
    root.add(blade, hilt)

    n = segments
    for k in range(n):
        y = blade_base + k * SEG
        dx = sori(k, n)
        blade.box((-1.5 + dx, y, -0.5), (2, SEG, 1), blade_m, seed=k)
        blade.box((0.5 + dx, y, -0.5), (1, SEG, 1), edge_m, seed=k)
    y = blade_base + n * SEG
    dx = sori(n, n)
    blade.box((-1.5 + dx, y, -0.5), (2, 1, 1), blade_m, seed=90)
    blade.box((-0.5 + dx, y + 1, -0.5), (1, 1, 1), blade_m, seed=91)
    blade.box((0.5 + dx, y, -0.5), (1, 2, 1), edge_m, seed=92)
    blade.box((0 + dx, y + 2, -0.5), (1, 1, 1), edge_m, inflate=-0.15, seed=93)
    if not e:
        for i, k in enumerate(sorted({max(1, n // 4), max(2, n // 2), max(3, n - 2)})):
            yy = blade_base + k * SEG + 1.5
            blade.box((-2.3 + sori(k, n), yy, -0.5), (1, 1, 1), "b_crystal", inflate=-0.12, seed=20 + i)
            blade.box((-2.9 + sori(k, n), yy + 0.8, -0.5), (1, 1, 1), "b_crystal", inflate=-0.25, seed=30 + i)

    # habaki (collar) and tsuba (guard)
    hilt.box((-2, -0.25, -1), (4, 2, 2), trim, inflate=-0.25)
    g = guard
    hilt.box((-g / 2, -1, -1.5), (g, 1, 3), plate)
    hilt.box((-1.5, -1, -g / 2), (3, 1, g), plate)
    if e:
        sym(hilt, (-g / 2 - 0.5, -1.25, -0.5), (1, 1, 1), trim)
        hilt.box((-0.5, -1.25, -g / 2 - 0.5), (1, 1, 1), trim)
        hilt.box((-0.5, -1.25, g / 2 - 0.5), (1, 1, 1), trim)
        sym(hilt, (g / 2 - 1, -1.0, -0.5), (1, 1, 1), crystal, inflate=0.15)
    else:
        r = g / 5.0
        for x, y, h in column_runs(crescent_cells(outer=(3.6 * r, 4.6 * r), inner=(5.0 * r, 4.2 * r),
                                                  x_range=(-6, 6), y_range=(-2, 10))):
            hilt.box((x, y - 1, -0.5), (1, h, 1), "b_moon", seed=x)

    # tsuka (handle)
    hilt.box((-1, -1.75, -1), (2, 1, 2), trim, inflate=0.2)
    hilt.box((-1, -2 - handle, -1), (2, handle, 2), wrap)
    hilt.box((-1, -3 - handle, -1), (2, 1, 2), trim, inflate=0.25)
    if e:
        hilt.box((-0.5, -4 - handle, -0.5), (1, 1, 1), crystal)
    else:
        hilt.box((-0.5, -4.5 - handle, -0.5), (1, 2, 1), "b_crystal", inflate=-0.05)
    return root


def katana(theme):
    return blade_weapon(theme, segments=6, handle=8, guard=5)


def wakizashi(theme):
    return blade_weapon(theme, segments=4, handle=5, guard=4)


def odachi(theme):
    return blade_weapon(theme, segments=9, handle=12, guard=6)


def naginata(theme):
    """Polearm: lacquered shaft with bands, small guard, wide curved blade. Guard centred at y = 30.5."""
    e = theme == "enderite"
    blade_m, edge_m = ("e_blade", "e_edge") if e else ("b_blade", "b_edge")
    trim, wrap, dark = ("e_trim", "e_wrap", "e_dark") if e else ("b_trim", "b_wrap", "b_dark")
    crystal = "e_crystal" if e else "b_crystal"
    plate = "e_plate" if e else "b_plate"

    root = Bone("weapon", (0, 0, 0))
    shaft = Bone("shaft", (0, 0, 0))
    head = Bone("head", (0, 30, 0))
    root.add(shaft, head)

    shaft.box((-1, -18, -1), (2, 48, 2), dark)                          # shaft (y -18 .. 30)
    for y in (-14, -2, 10, 22):
        shaft.box((-1, y, -1), (2, 1, 2), trim, inflate=0.2)              # metal bands
    shaft.box((-1, 18, -1), (2, 10, 2), wrap)                              # grip wrap under the head
    shaft.box((-1, -19, -1), (2, 1, 2), trim, inflate=0.3)                 # ishizuki (butt cap)
    if e:
        shaft.box((-0.5, -20, -0.5), (1, 1, 1), crystal)
    else:
        shaft.box((-0.5, -20.5, -0.5), (1, 2, 1), "b_crystal", inflate=-0.05)

    head.box((-2, 30, -2), (4, 1, 4), plate)                               # guard
    head.box((-1.5, 31, -1), (3, 2, 2), trim, inflate=-0.2)                # collar
    n = 5
    base = 33.0
    for k in range(n):
        y = base + k * SEG
        dx = -0.45 * n * (k / n) ** 1.6
        edge_w = 1 if k < 2 else 2
        head.box((-1.5 + dx, y, -0.5), (2, SEG, 1), blade_m, seed=k)
        head.box((0.5 + dx, y, -0.5), (edge_w, SEG, 1), edge_m, seed=k)
    y = base + n * SEG
    dx = -0.45 * n
    head.box((-1.0 + dx, y, -0.5), (3, 1, 1), edge_m, seed=80)
    head.box((-0.75 + dx, y + 1, -0.5), (2, 1, 1), edge_m, seed=81)
    head.box((-0.75 + dx, y + 2, -0.5), (1, 1, 1), edge_m, inflate=-0.15, seed=82)
    head.box((-1.5 + dx, y, -0.5), (1, 1, 1), blade_m, seed=83)
    if e:
        sym(head, (1.5, 30.25, -0.5), (1, 1, 1), crystal, inflate=0.1)
        head.box((-0.5, 33.25, -0.75), (1, 1, 1), crystal)
    else:
        for x, yy, h in column_runs(crescent_cells(outer=(33.0, 4.0), inner=(34.3, 3.7), x_range=(-5, 5), y_range=(28, 38))):
            head.box((x, yy, -0.5), (1, h, 1), "b_moon", seed=x)
        for i, k in enumerate((1, 3)):
            yy = base + k * SEG + 1.5
            dx = -0.45 * n * (k / n) ** 1.6
            head.box((-2.3 + dx, yy, -0.5), (1, 1, 1), "b_crystal", inflate=-0.12, seed=40 + i)
            head.box((-2.9 + dx, yy + 0.8, -0.5), (1, 1, 1), "b_crystal", inflate=-0.25, seed=50 + i)
    return root


WEAPONS = {"katana": katana, "wakizashi": wakizashi, "odachi": odachi, "naginata": naginata}
