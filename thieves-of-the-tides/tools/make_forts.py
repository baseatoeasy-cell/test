"""
Navy forts, level 1 (outpost) to 10 (legendary fortress), each level built on top of the one before.

Every level is a function that changes the plan of the level before: it adds walls, towers, buildings, guns... and may
take earlier parts away (the palisade goes when the stone walls come). What the game places for an upgrade is only the
difference between two levels (fort_<n>.json), so a fort grows without being torn down.

Fort space: x east, z south, y up; y = 0 is the courtyard floor, the sea is to the NORTH (-z), the land gate to the south.
Markers (not blocks): "#officer" (the officer's post), "#guard" (where the garrison spawns), "#reward" (raid spoils),
"#banner_wall[facing=...]" / "#banner[rotation=...]" (Navy or pirate banners, chosen by the game).

Usage: python3 make_forts.py [--preview]   (writes data/thieves_tides/forts/*.json; --preview: renders in /tmp/forts)
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
OUT = os.path.join(ROOT, "src/main/resources/data/thieves_tides/forts")
AIR = "minecraft:air"
CANNON = "thieves_tides:pirate_cannon"

NAMES = {1: "outpost", 2: "stockade", 3: "redoubt", 4: "fortlet", 5: "fortress", 6: "stronghold", 7: "citadel",
         8: "great_citadel", 9: "bastion_citadel", 10: "legendary"}


def h(x, y, z, salt=0):
    """Deterministic hash of a position, 0..1 (material variation that does not move between runs)."""
    n = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    n = (n ^ (n >> 13)) * 1274126177
    return ((n ^ (n >> 16)) & 0xFFFFFF) / float(0xFFFFFF)


def pick(mix, x, y, z, salt=0):
    """mix: [(state, weight)]: one of them, the same for the same position."""
    total = sum(w for _, w in mix)
    r = h(x, y, z, salt) * total
    for st, w in mix:
        r -= w
        if r <= 0:
            return st
    return mix[-1][0]


STONE = [("minecraft:stone_bricks", 62), ("minecraft:mossy_stone_bricks", 10), ("minecraft:cracked_stone_bricks", 12),
         ("minecraft:andesite", 6), ("minecraft:cobblestone", 6), ("minecraft:tuff", 4)]
STONE_BASE = [("minecraft:cobblestone", 45), ("minecraft:mossy_cobblestone", 20), ("minecraft:stone_bricks", 20),
              ("minecraft:andesite", 15)]
DARK = [("minecraft:deepslate_bricks", 55), ("minecraft:cracked_deepslate_bricks", 15), ("minecraft:deepslate_tiles", 20),
        ("minecraft:polished_deepslate", 10)]
DIRT = [("minecraft:coarse_dirt", 40), ("minecraft:gravel", 20), ("minecraft:dirt_path", 25), ("minecraft:packed_mud", 15)]
PAVE = [("minecraft:stone_bricks", 35), ("minecraft:cobblestone", 20), ("minecraft:polished_andesite", 20),
        ("minecraft:andesite", 10), ("minecraft:mossy_cobblestone", 8), ("minecraft:gravel", 7)]
FLAG_POLE = "minecraft:spruce_fence"

OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}
DIRS = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}


class Plan:
    def __init__(self):
        self.b = {}           # (x, y, z) -> state (or AIR to take away)
        self.markers = {}     # (x, y, z) -> marker
        self.towers = {}      # (cx, cz) -> (args, kwargs): rebuilt over walls that are raised later

    def copy(self):
        p = Plan()
        p.b = dict(self.b)
        p.markers = dict(self.markers)
        p.towers = dict(self.towers)
        return p

    def retower(self):
        for (args, kw) in list(self.towers.values()):
            tower(self, *args, _keep=False, **kw)

    def set(self, x, y, z, st):
        self.b[(x, y, z)] = st

    def get(self, x, y, z):
        return self.b.get((x, y, z), AIR)

    def clear(self, x, y, z):
        self.b[(x, y, z)] = AIR
        self.markers.pop((x, y, z), None)

    def mark(self, x, y, z, m):
        self.markers[(x, y, z)] = m
        self.b.pop((x, y, z), None)

    def fill(self, x0, y0, z0, x1, y1, z1, st, mix=None, salt=0):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, pick(mix, x, y, z, salt) if mix else st)

    def empty(self, x0, y0, z0, x1, y1, z1):
        self.fill(x0, y0, z0, x1, y1, z1, AIR)
        for k in [k for k in self.markers if min(x0, x1) <= k[0] <= max(x0, x1) and min(y0, y1) <= k[1] <= max(y0, y1)
                  and min(z0, z1) <= k[2] <= max(z0, z1)]:
            del self.markers[k]

    def solid(self):
        return {k: v for k, v in self.b.items() if v != AIR}


# ------------------------------------------------------------------ shapes

def poly_cells(points):
    """Cells whose centre lies inside the polygon."""
    xs = [p[0] for p in points]
    zs = [p[1] for p in points]
    out = set()
    for x in range(int(math.floor(min(xs))) - 1, int(math.ceil(max(xs))) + 2):
        for z in range(int(math.floor(min(zs))) - 1, int(math.ceil(max(zs))) + 2):
            px, pz = x + 0.5, z + 0.5
            inside = False
            n = len(points)
            for i in range(n):
                ax, az = points[i]
                bx, bz = points[(i + 1) % n]
                if (az > pz) != (bz > pz):
                    t = (pz - az) / (bz - az)
                    if px < ax + t * (bx - ax):
                        inside = not inside
            if inside:
                out.add((x, z))
    return out


def depth(cells):
    """Chebyshev distance of each cell to the outside (1 = on the edge)."""
    d = {}
    frontier = []
    for (x, z) in cells:
        if any((x + dx, z + dz) not in cells for dx in (-1, 0, 1) for dz in (-1, 0, 1)):
            d[(x, z)] = 1
            frontier.append((x, z))
    k = 1
    while frontier:
        nxt = []
        for (x, z) in frontier:
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    c = (x + dx, z + dz)
                    if c in cells and c not in d:
                        d[c] = k + 1
                        nxt.append(c)
        frontier = nxt
        k += 1
    return d


def circle(cx, cz, r):
    return {(x, z) for x in range(int(cx - r) - 1, int(cx + r) + 2) for z in range(int(cz - r) - 1, int(cz + r) + 2)
            if (x + 0.5 - cx) ** 2 + (z + 0.5 - cz) ** 2 <= r * r}


def buttresses(p, cells, height, every=6, mix=STONE, salt=0, skip=lambda x, z: False):
    """Pilasters against the outer face of a wall, stepping in near the top."""
    d = depth(cells)
    n = 0
    for (x, z), k in sorted(d.items()):
        if k != 1:
            continue
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            o = (x + dx, z + dz)
            if o in cells:
                continue
            if (x * 7 + z * 13) % every != 0 or skip(*o):
                continue
            for y in range(0, height - 1):
                p.set(o[0], y, o[1], pick(STONE_BASE if y < 2 else mix, o[0], y, o[1], salt))
            p.set(o[0], height - 1, o[1], "minecraft:stone_brick_stairs[facing=%s,half=bottom]" % ({(1, 0): "west", (-1, 0): "east",
                                                                                                    (0, 1): "north", (0, -1): "south"}[(dx, dz)]))
            n += 1
    return n


def wall(p, cells, thickness, height, mix=STONE, base=STONE_BASE, crenel=True, salt=0, walk_slab=None):
    """A curtain wall on the edge of an enclosure: solid to `height`, wall-walk on top, merlons on the outer row."""
    d = depth(cells)
    for (x, z), k in d.items():
        if k > thickness:
            continue
        for y in range(1, height + 1):
            p.set(x, y, z, pick(base if y == 1 else mix, x, y, z, salt))
        for y in range(height + 1, height + 4):
            if p.get(x, y, z) != AIR and not p.get(x, y, z).startswith(CANNON):
                p.clear(x, y, z)
        if k == 1 and crenel:
            # merlons every other block, a string course below
            if (x + z) % 2 == 0:
                p.set(x, height + 1, z, pick(mix, x, height + 1, z, salt + 7))
            else:
                p.set(x, height + 1, z, "minecraft:stone_brick_slab[type=bottom]" if "stone_bricks" in mix[0][0] else
                      "minecraft:deepslate_brick_slab[type=bottom]")
        elif walk_slab and k == thickness:
            pass
    return d


def tower(p, cx, cz, r, height, mix=STONE, roof=None, roof_mat="minecraft:deepslate_tiles", door=None, floors=(),
          salt=0, top_floor="minecraft:spruce_planks", windows=True, crenel=True, batter=True, corbels=True, _keep=True):
    """Round (or square for r <= 1.6) tower: hollow ring, a ladder up the inside, a platform with merlons, maybe a roof.
    A battered (wider) foot and a ring of corbels under the parapet when the tower is big enough."""
    if _keep:
        # one tower per spot: a new one (taller, roofed) replaces the record of the old
        for k in [k for k in p.towers if abs(k[0] - cx) < 1.5 and abs(k[1] - cz) < 1.5]:
            del p.towers[k]
        p.towers[(cx, cz)] = ((cx, cz, r, height), dict(mix=mix, roof=roof, roof_mat=roof_mat, door=door, floors=floors, salt=salt,
                                                     top_floor=top_floor, windows=windows, crenel=crenel, batter=batter,
                                                     corbels=corbels))
    cells = circle(cx, cz, r)
    d = depth(cells)
    if batter and r >= 2.2:
        foot = circle(cx, cz, r + 0.8)
        for (x, z) in foot:
            if (x, z) in cells:
                continue
            for y in range(0, 3 if height >= 9 else 2):
                p.set(x, y, z, pick(STONE_BASE, x, y, z, salt + 1))
            p.set(x, 3 if height >= 9 else 2, z, "minecraft:stone_brick_slab[type=bottom]" if "stone" in mix[0][0] else
                  "minecraft:deepslate_brick_slab[type=bottom]")
    if corbels and r >= 2.2 and height >= 8:
        ring = circle(cx, cz, r + 0.8)
        for (x, z) in ring:
            if (x, z) in cells:
                continue
            dx, dz = x + 0.5 - cx, z + 0.5 - cz
            f = ("east" if dx > 0 else "west") if abs(dx) >= abs(dz) else ("south" if dz > 0 else "north")
            p.set(x, height, z, "minecraft:stone_brick_stairs[facing=%s,half=top]" % OPP[f])
            p.set(x, height + 1, z, pick(mix, x, height + 1, z, salt + 9) if (x + z) % 2 == 0 else AIR)
    for (x, z), k in d.items():
        for y in range(0, height + 1):
            if k == 1:
                p.set(x, y, z, pick(STONE_BASE if y <= 1 else mix, x, y, z, salt))
            else:
                p.set(x, y, z, AIR if 0 < y < height else (top_floor if y == height else pick(PAVE, x, y, z)))
        for y in floors:
            if k > 1:
                p.set(x, y, z, top_floor)
    # windows: arrow slits on the 4 sides
    if windows:
        for wy in range(4, height - 1, 4):
            for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                x = int(round(cx - 0.5 + dx * (r - 0.5)))
                z = int(round(cz - 0.5 + dz * (r - 0.5)))
                if (x, z) in d and d[(x, z)] == 1:
                    p.set(x, wy, z, "minecraft:iron_bars")
    # ladder against the north wall inside, up to the top (a hole in each floor)
    inner = [c for c, k in d.items() if k == 2] or [c for c, k in d.items() if k > 1]
    if inner:
        lx, lz = min(inner, key=lambda c: (c[1], abs(c[0] + 0.5 - cx)))
        for y in range(1, height + 1):
            p.set(lx, y, lz, "minecraft:ladder[facing=south]")
        for y in floors:
            p.set(lx, y, lz, "minecraft:ladder[facing=south]")
    if crenel:
        for (x, z), k in d.items():
            if k == 1 and (x + z) % 2 == 0:
                p.set(x, height + 1, z, pick(mix, x, height + 1, z, salt + 3))
            elif k == 1:
                p.set(x, height + 1, z, AIR)
    if door:
        dx, dz = DIRS[door]
        x = int(round(cx - 0.5 + dx * (r - 0.5)))
        z = int(round(cz - 0.5 + dz * (r - 0.5)))
        for y in (1, 2):
            p.set(x, y, z, AIR)
        p.set(x, 0, z, pick(PAVE, x, 0, z))
        x2, z2 = x - dx, z - dz
        if (x2, z2) in d and d[(x2, z2)] == 1:
            for y in (1, 2):
                p.set(x2, y, z2, AIR)
    if roof:
        conical_roof(p, cells, height + 2 if crenel else height + 1, roof_mat, cx, cz, r)
    return d


def conical_roof(p, cells, y0, mat, cx, cz, r):
    """Pointed cone over a round plan: overhangs by half a block, narrows half a block per course, a spire on top."""
    rr = r + 0.5
    y = y0
    # the eaves: a ring of upside-down stairs would need facings; a ring of the roof block one course below does it
    while rr > 0.45:
        ring = circle(cx, cz, rr)
        inner = circle(cx, cz, rr - 1.0)
        for (x, z) in ring:
            if (x, z) not in inner:
                p.set(x, y, z, mat)
        rr -= 0.5
        y += 1
    p.set(int(math.floor(cx)), y, int(math.floor(cz)), FLAG_POLE)
    p.set(int(math.floor(cx)), y + 1, int(math.floor(cz)), FLAG_POLE)
    p.mark(int(math.floor(cx)), y + 2, int(math.floor(cz)), "#banner[rotation=0]")


def gable(p, x0, x1, z0, z1, y0, mat, slab, block, along="x", overhang=1):
    """Gable roof of stairs over a rectangle; ridge along x (or z)."""
    if along == "x":
        w = z1 - z0 + 1
        for i in range((w + 1) // 2 + 1):
            y = y0 + i
            za, zb = z0 - overhang + i, z1 + overhang - i
            if za > zb:
                break
            for x in range(x0 - overhang, x1 + overhang + 1):
                if za == zb:
                    p.set(x, y, za, slab)
                else:
                    p.set(x, y, za, "%s[facing=south,half=bottom]" % mat)
                    p.set(x, y, zb, "%s[facing=north,half=bottom]" % mat)
                    for z in range(za + 1, zb):
                        if x in (x0 - overhang, x1 + overhang):
                            continue
                        if p.get(x, y, z) == AIR and (x in (x0, x1)):
                            p.set(x, y, z, block)          # gable ends
    else:
        w = x1 - x0 + 1
        for i in range((w + 1) // 2 + 1):
            y = y0 + i
            xa, xb = x0 - overhang + i, x1 + overhang - i
            if xa > xb:
                break
            for z in range(z0 - overhang, z1 + overhang + 1):
                if xa == xb:
                    p.set(xa, y, z, slab)
                else:
                    p.set(xa, y, z, "%s[facing=east,half=bottom]" % mat)
                    p.set(xb, y, z, "%s[facing=west,half=bottom]" % mat)
                    for x in range(xa + 1, xb):
                        if z in (z0 - overhang, z1 + overhang):
                            continue
                        if p.get(x, y, z) == AIR and (z in (z0, z1)):
                            p.set(x, y, z, block)


def house(p, x0, z0, x1, z1, floors=1, lower=STONE, upper="minecraft:spruce_planks", frame="minecraft:stripped_spruce_log",
          roof="minecraft:spruce_stairs", roof_slab="minecraft:spruce_slab[type=bottom]", door=("south", None), salt=0,
          along="x", inside=None, floor="minecraft:spruce_planks", roof_block="minecraft:spruce_planks"):
    """A house: stone ground floor, timber-framed upper floors, windows, a door, a gable roof."""
    fh = 4
    top = floors * fh
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            corner = x in (x0, x1) and z in (z0, z1)
            p.set(x, 0, z, floor if not edge else pick(STONE_BASE, x, 0, z))
            for y in range(1, top + 1):
                if not edge:
                    p.set(x, y, z, AIR if y % fh else floor)
                    continue
                if corner:
                    p.set(x, y, z, pick(lower, x, y, z, salt) if y <= fh else frame.replace("_log", "_log") + "[axis=y]")
                elif y <= fh:
                    p.set(x, y, z, pick(lower, x, y, z, salt))
                elif y % fh == 0:
                    p.set(x, y, z, frame + ("[axis=x]" if z in (z0, z1) else "[axis=z]"))
                else:
                    p.set(x, y, z, upper)
    # windows every 3 blocks
    for y in [fh * f + 2 for f in range(floors)]:
        for x in range(x0 + 2, x1 - 1, 3):
            for z in (z0, z1):
                p.set(x, y, z, "minecraft:glass_pane")
        for z in range(z0 + 2, z1 - 1, 3):
            for x in (x0, x1):
                p.set(x, y, z, "minecraft:glass_pane")
    # a ladder inside the north-west corner up to the floors above
    if floors > 1:
        for y in range(1, top):
            p.set(x0 + 1, y, z0 + 1, "minecraft:ladder[facing=south]")
    side, at = door
    if side in ("south", "north"):
        z = z1 if side == "south" else z0
        x = at if at is not None else (x0 + x1) // 2
        p.set(x, 1, z, "minecraft:spruce_door[facing=%s,half=lower,hinge=left,open=false]" % side)
        p.set(x, 2, z, "minecraft:spruce_door[facing=%s,half=upper,hinge=left,open=false]" % side)
        dz = 1 if side == "south" else -1
        p.set(x, 3, z + dz, "minecraft:lantern[hanging=false]") if False else None
        p.set(x + 1, 3, z + dz, "minecraft:wall_torch[facing=%s]" % side) if False else None
    else:
        x = x1 if side == "east" else x0
        z = at if at is not None else (z0 + z1) // 2
        p.set(x, 1, z, "minecraft:spruce_door[facing=%s,half=lower,hinge=left,open=false]" % side)
        p.set(x, 2, z, "minecraft:spruce_door[facing=%s,half=upper,hinge=left,open=false]" % side)
    gable(p, x0, x1, z0, z1, top + 1, roof, roof_slab, roof_block, along=along)
    if inside:
        inside(p)


def stairs_up(p, x, z, direction, steps, y0=1, mat="minecraft:stone_brick_stairs", support=STONE):
    """A flight of stairs climbing `steps` blocks towards `direction`, filled underneath."""
    dx, dz = DIRS[direction]
    for i in range(steps):
        sx, sz = x + dx * i, z + dz * i
        y = y0 + i
        for yy in range(1, y):
            p.set(sx, yy, sz, pick(support, sx, yy, sz))
        p.set(sx, y, sz, "%s[facing=%s,half=bottom]" % (mat, direction))
        for yy in range(y + 1, y + 4):
            if p.get(sx, yy, sz) != AIR and not p.get(sx, yy, sz).startswith("minecraft:ladder"):
                p.clear(sx, yy, sz)


def cannon(p, x, y, z, facing):
    """A two-block gun: head towards `facing`, the tail behind it."""
    dx, dz = DIRS[facing]
    p.set(x, y, z, "%s[facing=%s,part=head]" % (CANNON, facing))
    p.set(x - dx, y, z - dz, "%s[facing=%s,part=foot]" % (CANNON, facing))


def lantern_post(p, x, z, y=1, height=2):
    for yy in range(y, y + height):
        p.set(x, yy, z, "minecraft:spruce_fence")
    p.set(x, y + height, z, "minecraft:lantern[hanging=false]")


def flagpole(p, x, z, y, height):
    for yy in range(y, y + height):
        p.set(x, yy, z, FLAG_POLE)
    p.mark(x, y + height, z, "#banner[rotation=8]")


def ground(p, cells, mix, salt=0):
    for (x, z) in cells:
        p.set(x, 0, z, pick(mix, x, 0, z, salt))


def crates(p, spots):
    for i, (x, y, z) in enumerate(spots):
        p.set(x, y, z, ["minecraft:barrel[facing=up]", "minecraft:barrel[facing=north]", "minecraft:spruce_planks",
                        "minecraft:hay_block"][i % 4])


# ------------------------------------------------------------------ the levels

PALISADE = [(-9.5, -8.5), (5.5, -9.5), (10.5, -5.5), (9.5, 7.5), (3.5, 10.5), (-8.5, 9.5), (-10.5, 2.5)]
STONE_RING = [(-12.5, -12.5), (9.5, -13.5), (14.5, -8.5), (14.5, 9.5), (6.5, 14.5), (-11.5, 13.5), (-14.5, 3.5)]
OUTER_RING = [(-23.5, -21.5), (15.5, -24.5), (24.5, -15.5), (25.5, 17.5), (10.5, 25.5), (-18.5, 24.5), (-25.5, 7.5)]


def level1(p):
    """Outpost: a log palisade on an irregular plan, two watchtowers, the officer's hut, two guns on a platform."""
    cells = poly_cells(PALISADE)
    ground(p, cells, DIRT, 1)
    d = depth(cells)
    gate = {(x, z) for (x, z) in d if -2 <= x <= 0 and z >= 8}
    for (x, z), k in d.items():
        if k != 1 or (x, z) in gate:
            continue
        top = 3 + (1 if h(x, 0, z, 5) > 0.55 else 0)
        for y in range(1, top + 1):
            p.set(x, y, z, "minecraft:spruce_log[axis=y]" if h(x, y, z, 2) > 0.2 else "minecraft:stripped_spruce_log[axis=y]")
        p.set(x, top + 1, z, "minecraft:spruce_fence")
    # gate: a log lintel and two torches
    for x in range(-3, 2):
        for z in (9, 10):
            if (x, z) in d and d[(x, z)] == 1:
                p.set(x, 4, z, "minecraft:spruce_log[axis=x]")
    for (x, z) in gate:
        p.set(x, 0, z, "minecraft:dirt_path")
    # watchtowers: posts, a platform, a railing, a little roof
    for (tx, tz, hgt) in ((7, -7, 6), (-8, 7, 5)):
        for x in (tx - 1, tx + 1):
            for z in (tz - 1, tz + 1):
                for y in range(1, hgt + 3):
                    p.set(x, y, z, "minecraft:spruce_log[axis=y]")
        p.fill(tx - 1, hgt, tz - 1, tx + 1, hgt, tz + 1, "minecraft:spruce_planks")
        for x in range(tx - 1, tx + 2):
            for z in range(tz - 1, tz + 2):
                if (x, z) != (tx, tz) and (x in (tx - 1, tx + 1) and z in (tz - 1, tz + 1)) is False:
                    p.set(x, hgt + 1, z, "minecraft:spruce_fence")
        p.set(tx, hgt + 1, tz, AIR)
        for y in range(1, hgt + 1):
            p.set(tx, y, tz + 1 if tz < 0 else tz - 1, "minecraft:ladder[facing=%s]" % ("south" if tz < 0 else "north"))
        p.set(tx, hgt, tz + 1 if tz < 0 else tz - 1, "minecraft:ladder[facing=%s]" % ("south" if tz < 0 else "north"))
        gable(p, tx - 1, tx + 1, tz - 1, tz + 1, hgt + 3, "minecraft:spruce_stairs", "minecraft:spruce_slab[type=bottom]",
              "minecraft:spruce_planks", overhang=1)
        p.set(tx, hgt + 2, tz - 1 if tz < 0 else tz + 1, "minecraft:lantern[hanging=false]") if False else None
    # the officer's hut
    def hut_inside(q):
        q.set(-3, 1, -6, "minecraft:lectern[facing=south]")
        q.set(-1, 1, -6, "minecraft:cartography_table")
        q.set(0, 1, -6, "minecraft:barrel[facing=up]")
        q.set(0, 1, -4, "minecraft:chest[facing=west]")
        q.set(-3, 3, -5, "minecraft:lantern[hanging=true]")
        q.mark(-2, 1, -5, "#officer")
    house(p, -4, -7, 1, -2, floors=1, lower=[("minecraft:spruce_planks", 70), ("minecraft:stripped_spruce_log[axis=y]", 30)],
          door=("south", -2), inside=hut_inside, along="x")
    # gun platform behind the north palisade, the palisade lowered in front of the guns
    p.fill(-1, 1, -7, 5, 1, -5, "minecraft:spruce_planks")
    for x in range(-1, 6):
        p.set(x, 1, -5, "minecraft:spruce_slab[type=top]")
    stairs_up(p, 2, -3, "north", 1, mat="minecraft:spruce_stairs", support=[("minecraft:spruce_planks", 1)])
    cannon(p, 1, 2, -7, "north")
    cannon(p, 4, 2, -7, "north")
    for x in range(-1, 6):
        for z in (-9, -8):
            if p.get(x, 4, z) != AIR:
                p.clear(x, 4, z)
                p.clear(x, 5, z)
                p.set(x, 3, z, "minecraft:spruce_fence")
    # camp life
    p.set(3, 1, 3, "minecraft:campfire[lit=true]")
    for (x, z) in ((2, 3), (4, 3), (3, 4)):
        p.set(x, 1, z, "minecraft:spruce_slab[type=bottom]")
    crates(p, [(8, 1, 3), (8, 1, 4), (7, 1, 4), (8, 2, 4), (-8, 1, -2), (-8, 1, -1)])
    flagpole(p, 0, 1, 1, 7)
    lantern_post(p, -3, 7)
    lantern_post(p, 1, 7)
    for (x, z) in ((-5, 4), (5, -2), (-6, -3), (4, 6)):
        p.mark(x, 1, z, "#guard")
    p.mark(6, 1, 0, "#reward")


def level2(p):
    """Stockade: a wall-walk behind the palisade, a third tower on the west, a supply shed, a gun on the north tower."""
    cells = poly_cells(PALISADE)
    d = depth(cells)
    for (x, z), k in d.items():
        if k == 2 and p.get(x, 1, z) == AIR and not (-2 <= x <= 0 and z >= 7):
            p.set(x, 2, z, "minecraft:spruce_slab[type=top]")
            if (x + z) % 3 == 0:
                p.set(x, 1, z, "minecraft:spruce_fence")
    stairs_up(p, -7, 0, "north", 2, mat="minecraft:spruce_stairs", support=[("minecraft:spruce_planks", 1)])
    stairs_up(p, 7, 4, "south", 2, mat="minecraft:spruce_stairs", support=[("minecraft:spruce_planks", 1)])
    # west tower
    tx, tz, hgt = -9, -4, 7
    for x in (tx - 1, tx + 1):
        for z in (tz - 1, tz + 1):
            for y in range(1, hgt + 3):
                p.set(x, y, z, "minecraft:spruce_log[axis=y]")
    p.fill(tx - 1, hgt, tz - 1, tx + 1, hgt, tz + 1, "minecraft:spruce_planks")
    for y in range(1, hgt + 1):
        p.set(tx + 1 if False else tx, y, tz + 1, "minecraft:ladder[facing=south]")
    for (x, z) in ((tx - 1, tz), (tx + 1, tz), (tx, tz - 1)):
        p.set(x, hgt + 1, z, "minecraft:spruce_fence")
    gable(p, tx - 1, tx + 1, tz - 1, tz + 1, hgt + 3, "minecraft:dark_oak_stairs", "minecraft:dark_oak_slab[type=bottom]",
          "minecraft:dark_oak_planks", along="z")
    # supply shed against the east palisade
    p.fill(6, 1, -2, 8, 1, 1, AIR)
    for z in range(-2, 2):
        p.set(9, 3, z, "minecraft:spruce_planks")
        p.set(8, 3, z, "minecraft:spruce_stairs[facing=east,half=bottom]")
        p.set(6, 1, z, "minecraft:spruce_fence") if z in (-2, 1) else None
        p.set(6, 2, z, "minecraft:spruce_fence") if z in (-2, 1) else None
    for z in range(-2, 2):
        p.set(7, 3, z, "minecraft:spruce_slab[type=bottom]")
        p.set(6, 3, z, "minecraft:spruce_slab[type=bottom]")
    crates(p, [(8, 1, -2), (8, 1, -1), (8, 1, 0), (7, 1, -1), (8, 2, -1)])
    # a gun on the north-east watchtower
    cannon(p, 7, 7, -8, "north")
    p.clear(7, 7, -7)
    p.set(7, 7, -7, "%s[facing=north,part=foot]" % CANNON)
    for (x, z) in ((-3, 1), (2, -1)):
        lantern_post(p, x, z)
    p.mark(-6, 3, -6, "#guard")
    p.mark(5, 1, 4, "#guard")


def remove_palisade(p):
    """The wooden works go when the stone walls are up (the officer's hut stays)."""
    cells = poly_cells(PALISADE)
    d = depth(cells)
    for (x, z), k in d.items():
        if k <= 2:
            for y in range(1, 7):
                st = p.get(x, y, z)
                if "spruce" in st or "dark_oak" in st or "ladder" in st:
                    p.clear(x, y, z)
    for (tx, tz) in ((7, -7), (-8, 7), (-9, -4)):
        for x in range(tx - 2, tx + 3):
            for z in range(tz - 2, tz + 3):
                for y in range(1, 14):
                    st = p.get(x, y, z)
                    if "spruce" in st or "dark_oak" in st or "ladder" in st or st.startswith(CANNON):
                        p.clear(x, y, z)
    for x in range(-3, 2):
        for z in (9, 10):
            p.clear(x, 4, z)


def inner_gate(p):
    """The vaulted passage through the inner south wall (3 wide, 4 high), paved, with the raised portcullis."""
    for x in range(-2, 1):
        for z in range(9, 17):
            for y in range(1, 5):
                st = p.get(x, y, z)
                if st != AIR and not st.startswith("minecraft:iron_bars"):
                    p.clear(x, y, z)
            p.set(x, 0, z, pick(PAVE, x, 0, z))
        p.set(x, 4, 14, "minecraft:iron_bars")


def level3(p):
    """Redoubt: stone curtain walls replace the palisade, corner towers, a gatehouse with a portcullis, guns on the walls."""
    remove_palisade(p)
    cells = poly_cells(STONE_RING)
    ground(p, cells, DIRT, 3)
    d = wall(p, cells, 3, 5, salt=1)
    # gatehouse on the south: two square towers, a vaulted passage 3 wide
    for (gx, gz) in ((-5, 12), (3, 12)):
        tower(p, gx + 0.5, gz + 0.5, 2.2, 8, salt=4, windows=False)
    for x in range(-3, 2):
        for z in range(11, 16):
            p.set(x, 5, z, pick(STONE, x, 5, z))
        p.set(x, 4, 11, "minecraft:stone_brick_stairs[facing=south,half=top]")
    inner_gate(p)
    p.mark(-1, 3, 15, "#banner_wall[facing=south]")
    # towers on the corners
    tower(p, 11.5, -10.5, 3.2, 9, salt=5, door="west", floors=(5,))
    tower(p, -11.5, -9.5, 2.7, 8, salt=6, door="east")
    tower(p, 12.5, 10.5, 2.4, 7, salt=7, door="west")
    # stairs up to the wall-walk
    stairs_up(p, -9, 6, "north", 5)
    stairs_up(p, 9, -2, "north", 5)
    # guns on the north wall-walk, firing over the sea
    for x in (-6, -2, 3, 7):
        z = min(zz for (xx, zz) in d if xx == x)
        p.set(x, 6, z, AIR)
        cannon(p, x, 6, z, "north")
        if p.get(x, 6, z + 2) != AIR:
            p.clear(x, 6, z + 2)
    for (x, z) in ((-9, 9), (8, 9), (-5, 0)):
        p.mark(x, 1, z, "#guard")
    p.mark(-4, 6, -10, "#guard")
    p.mark(10, 1, 4, "#reward")
    lantern_post(p, 6, 8)
    lantern_post(p, -7, 8)


def level4(p):
    """Fortlet: the commandery (stone and timber, the officer moves in), barracks along the west wall, a well."""
    # the old hut becomes the storehouse
    p.clear(-3, 1, -6)
    p.markers.pop((-2, 1, -5), None)
    p.set(-3, 1, -6, "minecraft:barrel[facing=up]")
    p.set(-2, 1, -6, "minecraft:barrel[facing=up]")

    def commandery_inside(q):
        q.set(6, 1, -8, "minecraft:lectern[facing=south]")
        q.set(4, 1, -8, "minecraft:cartography_table")
        q.set(8, 1, -8, "minecraft:bookshelf")
        q.set(3, 1, -8, "minecraft:bookshelf")
        q.set(8, 1, -5, "minecraft:chest[facing=west]")
        q.set(5, 3, -6, "minecraft:lantern[hanging=true]")
        q.set(4, 5, -8, "minecraft:white_bed[facing=south,part=head]")
        q.set(4, 5, -7, "minecraft:white_bed[facing=south,part=foot]")
        q.mark(6, 1, -6, "#officer")
    # clear the gun platform where the commandery stands
    p.empty(2, 1, -9, 9, 2, -4)
    house(p, 2, -9, 9, -4, floors=2, door=("south", 5), inside=commandery_inside, along="x",
          roof="minecraft:dark_oak_stairs", roof_slab="minecraft:dark_oak_slab[type=bottom]", roof_block="minecraft:dark_oak_planks")
    # chimney
    for y in range(1, 13):
        p.set(9, y, -9, pick(STONE_BASE, 9, y, -9))
    p.set(9, 13, -9, "minecraft:campfire[lit=true,signal_fire=false]")

    def barracks_inside(q):
        for i, z in enumerate(range(-4, 5, 2)):
            q.set(-9, 1, z, "minecraft:blue_bed[facing=west,part=head]")
            q.set(-8, 1, z, "minecraft:blue_bed[facing=west,part=foot]")
        q.set(-6, 1, 4, "minecraft:crafting_table")
        q.set(-6, 1, -4, "minecraft:barrel[facing=up]")
        q.set(-7, 3, 0, "minecraft:lantern[hanging=true]")
    house(p, -10, -5, -5, 5, floors=1, door=("east", 0), inside=barracks_inside, along="z",
          roof="minecraft:spruce_stairs")
    # the well
    for (x, z) in ((2, 4), (3, 4), (2, 5), (3, 5)):
        p.set(x, 0, z, "minecraft:water")
    for x in range(1, 5):
        for z in range(3, 7):
            if x in (1, 4) or z in (3, 6):
                p.set(x, 1, z, "minecraft:cobblestone_wall")
    for (x, z) in ((1, 3), (4, 6)):
        p.set(x, 2, z, "minecraft:spruce_fence")
        p.set(x, 3, z, "minecraft:spruce_fence")
    p.fill(1, 4, 3, 4, 4, 6, "minecraft:spruce_slab[type=bottom]")
    p.clear(3, 1, 3)
    p.clear(2, 1, 3)
    p.clear(3, 1, 4) if False else None
    # remove the old campfire, put lanterns on the walls
    for (x, z) in ((3, 3), (2, 3), (4, 3), (3, 4)):
        pass
    p.mark(0, 1, -1, "#guard")
    p.mark(-3, 1, 5, "#guard")


def level5(p):
    """Fortress: two artillery bastions on the sea front, walls raised and thickened, a paved courtyard."""
    cells = poly_cells(STONE_RING)
    d = depth(cells)
    # pave the courtyard (not under buildings)
    for (x, z), k in d.items():
        if k > 3 and p.get(x, 0, z) in [m for m, _ in DIRT]:
            p.set(x, 0, z, pick(PAVE, x, 0, z, 5))
    # walls one higher
    for (x, z), k in d.items():
        if k <= 3 and p.get(x, 5, z) != AIR and not p.get(x, 6, z).startswith(CANNON):
            pass
    wall(p, cells, 3, 6, salt=11)
    buttresses(p, cells, 6, every=5, salt=12, skip=lambda x, z: z > 11 and -6 <= x <= 4)
    p.retower()
    for x in (-6, -2, 3, 7):
        z = min(zz for (xx, zz) in d if xx == x)
        p.set(x, 7, z, AIR)
        cannon(p, x, 7, z, "north")
        for zz in (z + 1, z + 2):
            if p.get(x, 7, zz).startswith(CANNON) and zz != z + 1:
                p.clear(x, 7, zz)
    # stairs one longer
    stairs_up(p, -9, 7, "north", 6)
    stairs_up(p, 9, -1, "north", 6)
    # bastions: arrow-head platforms out in front of the north corners
    for pts, guns in (([(-19.5, -15.5), (-13.5, -21.5), (-6.5, -16.5), (-8.5, -11.5), (-14.5, -9.5)],
                       [(-15, -16, "north"), (-12, -18, "north"), (-17, -13, "west")]),
                      ([(8.5, -16.5), (15.5, -22.5), (21.5, -15.5), (16.5, -9.5), (11.5, -11.5)],
                       [(13, -18, "north"), (16, -17, "north"), (18, -13, "east")])):
        bc = poly_cells(pts)
        bd = depth(bc)
        for (x, z), k in bd.items():
            for y in range(1, 5):
                if (x, z) in cells and y <= 6:
                    continue
                p.set(x, y, z, pick(STONE_BASE if y <= 2 else STONE, x, y, z, 13))
            p.set(x, 0, z, pick(STONE_BASE, x, 0, z))
            if k == 1 and (x, z) not in cells:
                p.set(x, 5, z, pick(STONE, x, 5, z, 17) if (x + z) % 2 == 0 else "minecraft:stone_brick_wall")
            elif (x, z) not in cells:
                p.set(x, 5, z, AIR)
        for (x, z, f) in guns:
            cannon(p, x, 5, z, f)
            p.set(x, 5, z, "%s[facing=%s,part=head]" % (CANNON, f))
    # passages from the wall-walk down onto the bastions
    for (x, z, f) in ((-11, -11, "north"), (11, -12, "north")):
        p.set(x, 6, z, AIR)
        p.set(x, 7, z, AIR)
    # paved road from the gate, a stable on the east side
    for z in range(6, 11):
        for x in range(-2, 1):
            p.set(x, 0, z, pick([("minecraft:stone_bricks", 3), ("minecraft:polished_andesite", 2)], x, 0, z))

    def stable_inside(q):
        for z in (-1, 2, 5):
            q.set(12, 1, z, "minecraft:hay_block")
        q.set(10, 1, 6, "minecraft:water_cauldron[level=3]")
    p.empty(6, 1, -2, 9, 4, 2)
    house(p, 9, -2, 13, 7, floors=1, door=("west", 3), inside=stable_inside, along="z",
          lower=[("minecraft:spruce_planks", 60), ("minecraft:stripped_spruce_log[axis=y]", 40)])
    p.mark(-15, 5, -14, "#guard")
    p.mark(15, 5, -15, "#guard")
    inner_gate(p)


def level6(p):
    """Stronghold: the towers rise and get roofs, a new tower on the west front, hoardings over the gate, banners."""
    tower(p, 11.5, -10.5, 3.2, 14, salt=5, door="west", floors=(5, 10), roof="minecraft:deepslate_tiles")
    tower(p, -11.5, -9.5, 2.7, 12, salt=6, door="east", floors=(6,), roof="minecraft:deepslate_tiles")
    tower(p, -14.5, 3.5, 2.6, 10, salt=8, door="east", roof="minecraft:dark_oak_planks")
    tower(p, 12.5, 10.5, 2.4, 10, salt=7, door="west", roof="minecraft:deepslate_tiles")
    # hoardings: a timber gallery over the gate
    for x in range(-5, 4):
        p.set(x, 9, 15, "minecraft:spruce_planks")
        p.set(x, 10, 15, "minecraft:spruce_fence" if x % 2 else "minecraft:stripped_spruce_log[axis=y]")
        p.set(x, 11, 15, "minecraft:spruce_planks")
        p.set(x, 12, 15, "minecraft:spruce_slab[type=bottom]")
    for (gx, gz) in ((-5, 12), (3, 12)):
        tower(p, gx + 0.5, gz + 0.5, 2.2, 10, salt=4, windows=False)
    for x in range(-3, 2):
        p.set(x, 9, 13, pick(STONE, x, 9, 13))
        p.set(x, 9, 14, pick(STONE, x, 9, 14))
    p.mark(-5, 7, 15, "#banner_wall[facing=south]")
    p.mark(3, 7, 15, "#banner_wall[facing=south]")
    inner_gate(p)
    # banners on the north wall (towards the sea)
    for x in (-8, 0, 5):
        p.mark(x, 4, -14 if x != 5 else -14, "#banner_wall[facing=north]")
    p.mark(-12, 13, 3, "#guard") if False else None


def level7(p):
    """Citadel: an outer wall all round (lower, with turrets), a barbican off to the east, the great north-east tower."""
    oc = poly_cells(OUTER_RING)
    inner = poly_cells(STONE_RING)
    for (x, z) in oc:
        if p.get(x, 0, z) == AIR:
            p.set(x, 0, z, pick(DIRT if (x, z) not in inner else PAVE, x, 0, z, 21))
    d = wall(p, oc, 2, 5, salt=21)
    buttresses(p, oc, 5, every=7, salt=24, skip=lambda x, z: 3 <= x <= 10 and z > 18)
    p.retower()
    # barbican: a gate through the outer wall on the south-east, between two turrets
    gate_x = range(5, 9)
    for x in gate_x:
        for z in range(20, 28):
            if (x, z) in d:
                for y in range(1, 7):
                    p.clear(x, y, z)
                p.set(x, 0, z, pick(PAVE, x, 0, z))
    tower(p, 3.5, 23.5, 2.3, 8, salt=22, windows=False, roof="minecraft:deepslate_tiles")
    tower(p, 10.5, 22.5, 2.3, 8, salt=23, windows=False, roof="minecraft:deepslate_tiles")
    for x in range(4, 10):
        p.set(x, 6, 24, pick(STONE, x, 6, 24))
        p.set(x, 7, 24, pick(STONE, x, 7, 24) if x % 2 else "minecraft:stone_brick_slab[type=bottom]")
        p.set(x, 5, 24, "minecraft:iron_bars")
    p.mark(7, 5, 25, "#banner_wall[facing=south]")
    # turrets on the outer corners
    for (cx, cz, r, hh) in ((-22.5, -19.5, 2.4, 8), (-23.5, 8.5, 2.2, 7), (23.5, 15.5, 2.4, 8), (-16.5, 23.5, 2.2, 7)):
        tower(p, cx, cz, r, hh, salt=int(cx * 3), roof="minecraft:dark_oak_planks", door=None)
    # the great tower takes the north-east corner of the inner walls
    tower(p, 12.5, -11.5, 4.3, 17, salt=31, door="west", floors=(5, 10, 14), roof="minecraft:deepslate_tiles",
          mix=[("minecraft:stone_bricks", 55), ("minecraft:deepslate_bricks", 20), ("minecraft:mossy_stone_bricks", 10),
               ("minecraft:cracked_stone_bricks", 15)])
    # inner walls raised to 7
    wall(p, inner, 3, 7, salt=33)
    p.retower()
    for x in (-6, -2, 3, 7):
        z = min(zz for (xx, zz) in depth(inner) if xx == x)
        for y in (6, 7):
            if p.get(x, y, z).startswith(CANNON) or p.get(x, y, z + 1).startswith(CANNON):
                p.clear(x, y, z)
                p.clear(x, y, z + 1)
        p.set(x, 8, z, AIR)
        cannon(p, x, 8, z, "north")
    stairs_up(p, -9, 8, "north", 7)
    stairs_up(p, 9, 0, "north", 7)
    # outer wall stairs and guns over the sea
    stairs_up(p, -20, 2, "north", 5)
    stairs_up(p, 20, 6, "north", 5)
    for (x, z) in ((-12, None), (-4, None), (4, None)):
        z = min(zz for (xx, zz) in d if xx == x)
        p.set(x, 6, z, AIR)
        cannon(p, x, 6, z, "north")
    for (x, z) in ((-18, 16), (16, 12), (-6, 19)):
        p.mark(x, 1, z, "#guard")
    p.mark(-14, 1, 14, "#reward")
    inner_gate(p)


def level8(p):
    """Great citadel: the outer bailey fills up: armoury, warehouse, a training yard; more guns on the outer wall."""
    def armoury_inside(q):
        for x in range(-19, -12, 2):
            q.set(x, 1, 13, "minecraft:smithing_table" if x % 4 else "minecraft:anvil[facing=north]")
        q.set(-18, 1, 17, "minecraft:blast_furnace[facing=north]")
        q.set(-15, 3, 15, "minecraft:lantern[hanging=true]")
    house(p, -20, 12, -12, 18, floors=1, door=("north", -16), inside=armoury_inside, along="x",
          roof="minecraft:dark_oak_stairs", roof_slab="minecraft:dark_oak_slab[type=bottom]", roof_block="minecraft:dark_oak_planks")

    def warehouse_inside(q):
        crates(q, [(16, 1, z) for z in range(-4, 8)] + [(16, 2, z) for z in range(-4, 8, 2)])
    house(p, 15, -5, 21, 9, floors=1, door=("west", 2), inside=warehouse_inside, along="z",
          lower=[("minecraft:spruce_planks", 50), ("minecraft:stripped_spruce_log[axis=y]", 20), ("minecraft:cobblestone", 30)])
    # training yard: targets and hay
    for (x, z) in ((-6, 20), (-9, 20), (-12, 20)):
        p.set(x, 1, z, "minecraft:hay_block")
        p.set(x, 2, z, "minecraft:target")
    crates(p, [(-17, 1, 2), (-17, 1, 3), (-18, 1, 2)])
    for (x, z) in ((-21, -10), (17, 18), (-3, 22)):
        lantern_post(p, x, z, height=3)
    for x in (-18, 10):
        d = depth(poly_cells(OUTER_RING))
        z = min(zz for (xx, zz) in d if xx == x)
        p.set(x, 6, z, AIR)
        cannon(p, x, 6, z, "north")
    p.mark(18, 1, 12, "#guard")


def level9(p):
    """Bastion citadel: artillery bastions on the outer land corners, a beacon tower over the sea."""
    oc = poly_cells(OUTER_RING)
    for pts, guns in (([(-26.5, 14.5), (-31.5, 24.5), (-22.5, 30.5), (-14.5, 27.5), (-20.5, 19.5)],
                       [(-25, 25, "west"), (-22, 27, "south"), (-27, 21, "west")]),
                      ([(19.5, 24.5), (26.5, 30.5), (32.5, 22.5), (28.5, 13.5), (23.5, 18.5)],
                       [(26, 27, "south"), (29, 22, "east"), (24, 24, "south")])):
        bc = poly_cells(pts)
        bd = depth(bc)
        for (x, z), k in bd.items():
            if (x, z) in oc:
                continue
            for y in range(0, 4):
                p.set(x, y, z, pick(STONE_BASE if y <= 1 else STONE, x, y, z, 41))
            if k == 1:
                p.set(x, 4, z, pick(STONE, x, 4, z, 43) if (x + z) % 2 == 0 else "minecraft:stone_brick_wall")
        for (x, z, f) in guns:
            cannon(p, x, 4, z, f)
    # openings from the outer wall-walk onto the bastions
    for (x, z) in ((-21, 20), (22, 19)):
        for y in (6, 7):
            p.set(x, y, z, AIR)
    # the beacon tower on the north-west sea front
    tower(p, -17.5, -24.5, 2.6, 19, salt=47, door="south", floors=(6, 12), roof=None, crenel=True,
          mix=[("minecraft:stone_bricks", 60), ("minecraft:polished_andesite", 20), ("minecraft:mossy_stone_bricks", 20)])
    for x in range(-19, -16):
        for z in range(-26, -23):
            p.set(x, 20, z, "minecraft:glass")
    p.set(-18, 20, -25, "minecraft:sea_lantern")
    p.set(-18, 21, -25, "minecraft:campfire[lit=true]")
    p.mark(-25, 4, 23, "#guard")
    p.mark(27, 4, 24, "#guard")


def level10(p):
    """Legendary fortress: the keep in the middle of the inner ward (the officer's hall), a grand gatehouse, banners."""
    # the keep: square with corner turrets, deepslate and stone
    x0, z0, x1, z1 = -7, -3, 3, 7
    p.empty(x0 - 1, 1, z0 - 1, x1 + 1, 12, z1 + 1)
    for (x, z) in ((2, 4), (3, 4), (2, 5), (3, 5)):
        p.set(x, 0, z, pick(PAVE, x, 0, z))
    keep_mix = [("minecraft:deepslate_bricks", 30), ("minecraft:stone_bricks", 40), ("minecraft:cracked_deepslate_bricks", 10),
                ("minecraft:polished_deepslate", 10), ("minecraft:mossy_stone_bricks", 10)]
    H = 18
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            p.set(x, 0, z, "minecraft:polished_andesite" if not edge else pick(DARK, x, 0, z))
            for y in range(1, H + 1):
                if edge:
                    p.set(x, y, z, pick(keep_mix, x, y, z, 51))
                else:
                    p.set(x, y, z, AIR if y % 6 else "minecraft:dark_oak_planks")
            if edge and (x + z) % 2 == 0:
                p.set(x, H + 1, z, pick(DARK, x, H + 1, z))
    for y in range(1, H):
        p.set(x0 + 1, y, z0 + 1, "minecraft:ladder[facing=south]")
    for y in (3, 9, 15):
        for x in range(x0 + 2, x1 - 1, 3):
            p.set(x, y, z0, "minecraft:iron_bars")
            p.set(x, y, z1, "minecraft:glass_pane")
        for z in range(z0 + 2, z1 - 1, 3):
            p.set(x0, y, z, "minecraft:glass_pane")
            p.set(x1, y, z, "minecraft:glass_pane")
    # great door to the south
    for x in (-3, -2, -1):
        for y in (1, 2, 3):
            p.set(x, y, z1, AIR)
    p.set(-2, 4, z1, "minecraft:chain[axis=y]")
    p.mark(-2, 5, z1 + 1, "#banner_wall[facing=south]")
    for (cx, cz) in ((x0 + 0.5, z0 + 0.5), (x1 + 0.5, z0 + 0.5), (x0 + 0.5, z1 + 0.5), (x1 + 0.5, z1 + 0.5)):
        tower(p, cx, cz, 1.9, H + 3, salt=int(cx * 7 + cz), windows=False, roof="minecraft:deepslate_tiles", mix=keep_mix)
    # the hall: the officer's new post
    p.set(-2, 1, z0 + 1, "minecraft:lectern[facing=south]")
    p.set(-4, 1, z0 + 1, "minecraft:cartography_table")
    p.set(0, 1, z0 + 1, "minecraft:bookshelf")
    p.set(-6 + 1, 1, z0 + 1, "minecraft:bookshelf")
    for x in range(-4, 1):
        p.set(x, 1, 2, "minecraft:red_carpet")
    p.set(-2, 5, 2, "minecraft:lantern[hanging=true]")
    for k in [k for k, m in p.markers.items() if m == "#officer"]:
        del p.markers[k]
    p.mark(-2, 1, z0 + 2, "#officer")
    # flag on the roof
    flagpole(p, -2, 2, H + 1, 6)
    # grand gatehouse: the inner gate towers rise and get roofs, banners all along the walls
    for (gx, gz) in ((-5, 12), (3, 12)):
        tower(p, gx + 0.5, gz + 0.5, 2.6, 12, salt=4, windows=True, roof="minecraft:deepslate_tiles")
    for x in range(-3, 2):
        p.set(x, 13, 15, AIR)
    for (x, y, z, f) in ((-22, 4, -21, "north"), (12, 4, -24, "north"), (-10, 5, 24, "south"), (20, 4, 18, "east"),
                         (-24, 4, 0, "west")):
        p.mark(x, y, z, "#banner_wall[facing=%s]" % f)
    for (x, z) in ((-5, 9), (2, 9), (-9, -9)):
        p.set(x, 1, z, "minecraft:chain[axis=y]")
        p.set(x, 2, z, "minecraft:lantern[hanging=true]") if False else None
    p.mark(-1, 1, 10, "#guard")
    p.mark(5, 1, 8, "#guard")
    inner_gate(p)


LEVELS = [None, level1, level2, level3, level4, level5, level6, level7, level8, level9, level10]


# ------------------------------------------------------------------ connections

def _base(st):
    return st.split("[")[0]


def _props(st):
    if "[" not in st:
        return {}
    return dict(kv.split("=") for kv in st[st.index("[") + 1:-1].split(","))


def _with(st, props):
    return _base(st) + ("[" + ",".join("%s=%s" % kv for kv in sorted(props.items())) + "]" if props else "")


def _full(st):
    if st == AIR or st.startswith("#"):
        return False
    b = _base(st)
    for k in ("fence", "_wall", "pane", "bars", "slab", "stairs", "door", "ladder", "lantern", "torch", "campfire", "bed",
              "chain", "carpet", "lectern", "pirate_cannon", "water", "cauldron", "anvil", "banner", "chest"):
        if k in b:
            return False
    return True


def connect(p):
    """Fences, walls, bars and panes joined to their neighbours, as the game would show them once placed."""
    sides = (("north", 0, -1), ("east", 1, 0), ("south", 0, 1), ("west", -1, 0))
    out = {}
    for (x, y, z), st in p.b.items():
        b = _base(st)
        fence = b.endswith("_fence") and "gate" not in b
        wallb = b.endswith("_wall") and "torch" not in b and "banner" not in b
        pane = b.endswith("_pane") or b.endswith("iron_bars")
        if not (fence or wallb or pane):
            continue
        props = _props(st)
        conn = {}
        for name, dx, dz in sides:
            n = p.get(x + dx, y, z + dz)
            nb = _base(n)
            if fence:
                ok = (nb.endswith("_fence") and "gate" not in nb and "nether" not in nb) or nb.endswith("fence_gate") or _full(n)
            elif wallb:
                ok = (nb.endswith("_wall") and "torch" not in nb and "banner" not in nb) or nb.endswith("fence_gate") \
                     or nb.endswith("_pane") or nb.endswith("iron_bars") or _full(n)
            else:
                ok = nb.endswith("_pane") or nb.endswith("iron_bars") or (nb.endswith("_wall") and "torch" not in nb) or _full(n)
            conn[name] = ok
        if wallb:
            above = p.get(x, y + 1, z)
            straight = (conn["north"] and conn["south"] and not conn["east"] and not conn["west"]) or \
                       (conn["east"] and conn["west"] and not conn["north"] and not conn["south"])
            for name in conn:
                props[name] = "low" if conn[name] else "none"
            props["up"] = "false" if straight and above == AIR else "true"
        else:
            for name in conn:
                props[name] = "true" if conn[name] else "false"
        out[(x, y, z)] = _with(st, props)
    p.b.update(out)


# ------------------------------------------------------------------ export

def build_all():
    plans = [Plan()]
    for n in range(1, 11):
        p = plans[-1].copy()
        # the plan before connections: each level works on the raw states
        p.b = {k: (_base(v) if _base(v).endswith(("_fence", "_wall", "_pane", "iron_bars")) and "gate" not in v
                   and "torch" not in v and "banner" not in v else v) for k, v in p.b.items()}
        LEVELS[n](p)
        connect(p)
        plans.append(p)
    return plans


def export(plans):
    os.makedirs(OUT, exist_ok=True)
    summary = {}
    for n in range(1, 11):
        before, after = plans[n - 1], plans[n]
        changed = {}
        for k in set(before.b) | set(after.b):
            a, b = before.b.get(k, AIR), after.b.get(k, AIR)
            if a != b:
                changed[k] = b
        # markers of this level: the whole list (they are not blocks)
        palette = []
        index = {}
        blocks = []
        for (x, y, z), st in sorted(changed.items(), key=lambda kv: (kv[0][1], kv[0][0], kv[0][2])):
            if st not in index:
                index[st] = len(palette)
                palette.append(st)
            blocks.append([x, y, z, index[st]])
        solid = after.solid()
        cols = sorted({(x, z) for (x, y, z) in solid if y == 0})
        top = max(y for (_, y, _) in solid)
        xs = [k[0] for k in solid] + [k[0] for k in after.markers]
        zs = [k[2] for k in solid] + [k[2] for k in after.markers]
        data = {"level": n, "name": NAMES[n], "palette": palette, "blocks": blocks,
                "markers": [[x, y, z, m] for (x, y, z), m in sorted(after.markers.items())],
                "footprint": [list(c) for c in cols], "bounds": [min(xs), 0, min(zs), max(xs), top + 3, max(zs)],
                "cannons": sum(1 for v in solid.values() if v.startswith(CANNON) and "part=head" in v)}
        with open(os.path.join(OUT, "fort_%d.json" % n), "w") as f:
            json.dump(data, f, separators=(",", ":"))
        summary[n] = (len(blocks), data["cannons"], len(solid), data["bounds"])
    return summary


# ------------------------------------------------------------------ preview

COLORS = [
    ("pirate_cannon", (58, 60, 70)), ("deepslate_tile", (58, 58, 64)), ("deepslate", (72, 72, 78)), ("mossy_stone", (110, 122, 96)),
    ("mossy_cobble", (104, 118, 92)), ("cracked_stone", (118, 116, 114)), ("stone_brick", (128, 126, 124)),
    ("polished_andesite", (138, 140, 138)), ("andesite", (130, 132, 130)), ("cobblestone", (118, 116, 116)), ("tuff", (108, 108, 100)),
    ("stripped_spruce", (132, 98, 60)), ("spruce_log", (70, 50, 32)), ("spruce", (112, 82, 50)), ("dark_oak", (66, 44, 26)),
    ("coarse_dirt", (110, 80, 56)), ("dirt_path", (146, 120, 70)), ("gravel", (130, 124, 122)), ("packed_mud", (140, 106, 80)),
    ("water", (50, 90, 200)), ("glass", (190, 220, 230)), ("iron_bars", (90, 92, 96)), ("lantern", (240, 200, 90)),
    ("campfire", (220, 120, 40)), ("hay", (200, 170, 50)), ("barrel", (120, 86, 50)), ("lectern", (150, 110, 70)),
    ("bed", (60, 80, 170)), ("target", (220, 220, 220)), ("chain", (60, 60, 70)), ("sea_lantern", (200, 230, 220)),
    ("bookshelf", (120, 80, 50)), ("cartography", (120, 100, 70)), ("chest", (150, 108, 50)), ("obsidian", (30, 20, 50)),
    ("ladder", (140, 110, 60)), ("carpet", (160, 40, 40)), ("anvil", (60, 60, 60)), ("smithing", (60, 50, 50)),
    ("blast", (90, 90, 90)), ("cauldron", (60, 60, 60)), ("crafting", (130, 90, 50)), ("#banner", (40, 60, 170)),
]


def color_of(st):
    for k, c in COLORS:
        if k in st:
            return c
    return (200, 0, 200)


def preview(plans, levels=(1, 3, 5, 7, 10), outdir="/tmp/forts"):
    import shipview
    os.makedirs(outdir, exist_ok=True)
    paths = []
    for n in levels:
        p = plans[n]
        blocks = dict(p.solid())
        for k, m in p.markers.items():
            if m.startswith("#banner"):
                blocks[k] = "#banner"
        # a strip of ground and sea around it, to read the setting
        xs = [k[0] for k in blocks]
        zs = [k[2] for k in blocks]
        for x in range(min(xs) - 3, max(xs) + 4):
            for z in range(min(zs) - 3, max(zs) + 4):
                if (x, 0, z) not in blocks:
                    blocks[(x, -1, z)] = "minecraft:water" if z < min(zs) + 2 else "minecraft:gravel"
        for yaw, tag in ((210, "a"), (35, "b")):
            path = os.path.join(outdir, "fort_%02d_%s.png" % (n, tag))
            shipview.render(blocks, path, color_of, yaw=yaw, pitch=32, scale=10)
            paths.append(path)
    return paths


if __name__ == "__main__":
    plans = build_all()
    s = export(plans)
    for n, (changed, guns, total, bounds) in s.items():
        print("level %2d %-16s changes %6d  blocks %6d  guns %2d  bounds %s" % (n, NAMES[n], changed, total, guns, bounds))
    if "--preview" in sys.argv:
        print(preview(plans))
