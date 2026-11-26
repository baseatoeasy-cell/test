"""Tortuga, the den of the Brethren of the Coast, planned block by block and checked like the forts.

Plan space: x east, z south, y up; y = 0 is the first layer above the sea (the water's top is y = -1). The island is
some 230 blocks across: a ring of hills and cliffs round a lagoon that opens to the south between two headlands (the
Skull Rock on the west, the lighthouse and its battery on the east). The town climbs the slopes round the harbour in
terraces (quays y 1, lower town y 4, market y 9, upper town y 15); Copix's lair stands on its plateau (y 27) under the
northern peak, waterfalls on both flanks.

The game turns the plan a random quarter, fills under each column down to the sea floor (rock) and clears above it.
Exported to data/thieves_tides/islands/tortuga.json.gz: columns of runs (see TortugaPlan.java).

    python3 make_tortuga.py [--preview] [--nocheck]
"""
import gzip
import json
import math
import os
import random
import sys
import time

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fortcheck  # noqa: E402
import make_forts as mf  # noqa: E402
from make_forts import AIR, CANNON, HANG, LANTERN, SACK, CRATE, Plan, mod, pick  # noqa: E402

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "data", "thieves_tides", "islands")
SHIPS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "thieves_tides", "ships")
FAR = 10 ** 6
N = 118                       # half size of the grid
WATER = "minecraft:water"
FALL = "minecraft:water[level=8]"

# ------------------------------------------------------------------ materials
ROCK = [("minecraft:stone", 36), ("minecraft:andesite", 20), ("minecraft:tuff", 12), ("minecraft:cobblestone", 8),
        ("minecraft:mossy_cobblestone", 10), ("minecraft:diorite", 4), ("minecraft:granite", 4), ("minecraft:deepslate", 6)]
MASONRY = [("minecraft:stone_bricks", 40), ("minecraft:mossy_stone_bricks", 22), ("minecraft:cracked_stone_bricks", 14),
           ("minecraft:cobblestone", 12), ("minecraft:mossy_cobblestone", 12)]
QUAY = [("minecraft:stone_bricks", 40), ("minecraft:mossy_stone_bricks", 25), ("minecraft:cracked_stone_bricks", 15),
        ("minecraft:polished_andesite", 10), ("minecraft:andesite", 10)]
STREET = [("minecraft:cobblestone", 30), ("minecraft:gravel", 12), ("minecraft:dirt_path", 22), ("minecraft:packed_mud", 18),
          ("minecraft:mossy_cobblestone", 10), ("minecraft:coarse_dirt", 8)]
PLAZA = [("minecraft:stone_bricks", 30), ("minecraft:polished_andesite", 20), ("minecraft:cobblestone", 15), ("minecraft:mossy_stone_bricks", 15),
         ("minecraft:cracked_stone_bricks", 10), ("minecraft:andesite", 10)]
WILD = [("minecraft:grass_block", 70), ("minecraft:coarse_dirt", 10), ("minecraft:rooted_dirt", 6), ("minecraft:moss_block", 8),
        ("minecraft:podzol", 6)]
SAND = [("minecraft:sand", 85), ("minecraft:gravel", 8), ("minecraft:suspicious_sand|minecraft:sand", 0)]
SAND = [("minecraft:sand", 88), ("minecraft:gravel", 12)]
WALLS = [("minecraft:spruce_planks", 30), ("minecraft:dark_oak_planks", 22), ("minecraft:oak_planks", 10), ("minecraft:stripped_spruce_log[axis=y]", 10),
         ("minecraft:mangrove_planks", 6), ("minecraft:jungle_planks", 8), ("minecraft:stripped_dark_oak_log[axis=y]", 8), ("minecraft:birch_planks", 6)]
FOUND = [("minecraft:cobblestone", 45), ("minecraft:mossy_cobblestone", 30), ("minecraft:stone_bricks", 15), ("minecraft:andesite", 10)]
LAIR = [("minecraft:deepslate_bricks", 40), ("minecraft:cracked_deepslate_bricks", 15), ("minecraft:deepslate_tiles", 15),
        ("minecraft:polished_blackstone_bricks", 15), ("minecraft:cracked_polished_blackstone_bricks", 8), ("minecraft:blackstone", 7)]
SKULL = [("minecraft:calcite", 55), ("minecraft:diorite", 20), ("minecraft:bone_block[axis=y]", 10), ("minecraft:smooth_quartz|minecraft:calcite", 0),
         ("minecraft:polished_diorite", 15)]
PLANK_FLOOR = [("minecraft:spruce_planks", 45), ("minecraft:dark_oak_planks", 30), ("minecraft:oak_planks", 15), ("minecraft:jungle_planks", 10)]

DOUBLOONS = "thieves_tides:treasure_pile[layers=%d]"
BALLS = "supplementaries:cannonball[balls=%d]|minecraft:air"
SCONCE = "supplementaries:sconce_wall[facing=%s,lit=true]|minecraft:wall_torch[facing=%s]"
ROPE = mod("supplementaries:rope", "minecraft:chain")
ROPE_COIL = "thieves_tides:rope_coil"
RUM_BARREL = "thieves_tides:rum_barrel[facing=%s]"
CAGE = "thieves_tides:hanging_cage"
NET = "thieves_tides:fishing_net[facing=%s]"
POSTER = "thieves_tides:bounty_poster[facing=%s]"
AWNING = "supplementaries:awning_%s[facing=%s,slanted=true,bottom=false]|minecraft:%s_wool"
BUNTING = "supplementaries:bunting_%s[axis=%s]|minecraft:air"
CRATES = [mod("farmersdelight:%s_crate" % c, "minecraft:barrel[facing=up]") for c in ("carrot", "potato", "beetroot", "cabbage", "tomato", "onion")]
HAMMOCK = "comforts:hammock_red[facing=%s,part=%s]|minecraft:red_bed[facing=%s,part=%s]"
RUG = mod("farmersdelight:canvas_rug", "minecraft:brown_carpet")
POT = mod("farmersdelight:cooking_pot[facing=%s]", "minecraft:cauldron")
JAR = mod("supplementaries:jar", "minecraft:flower_pot")
GLOBE = mod("supplementaries:globe[facing=%s]", "minecraft:lectern[facing=%s]")
CANDLE = "minecraft:candle[candles=3,lit=true]"
DIRS = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}
LEFT = {"north": "west", "west": "south", "south": "east", "east": "north"}

R = random.Random(1987)


def h(x, y, z, salt=0):
    return mf.h(x, y, z, salt)


# ------------------------------------------------------------------ the land

LAG_C = (0, 40)
LAG_R = (52, 46)
CHANNEL = (-13, 13, 70)       # x0, x1, from z


def lagoon_water(x, z):
    dx, dz = (x - LAG_C[0]) / LAG_R[0], (z - LAG_C[1]) / LAG_R[1]
    wob = 0.04 * math.sin(math.atan2(dz, dx) * 5 + 1.3)
    if dx * dx + dz * dz < (1 + wob) ** 2:
        return True
    return CHANNEL[0] <= x <= CHANNEL[1] and z >= CHANNEL[2]


def outer_r(x, z):
    a = math.atan2(z, x)
    r = 104 + 5 * math.sin(3 * a + 1.1) + 3 * math.sin(7 * a + 0.4) + 2 * math.sin(11 * a + 2.0)
    r += 9 * max(0.0, -math.sin(a)) ** 2                 # longer to the north, under the peak
    return r


class Land:
    def __init__(self):
        n = 2 * N + 1
        self.n = n
        xs = np.arange(-N, N + 1)
        self.top = np.full((n, n), -999, int)            # top block y (-999: open sea, outside the plan)
        self.kind = np.zeros((n, n), int)                # 0 sea, 1 lagoon, 2 land
        self.mat = {}                                    # (x, z) -> surface mix name
        self.road = set()
        self.reserved = set()
        self.stairs = {}                                 # (x, z) -> facing (stairs on the top block)
        self.parapet = set()                             # road cells that get a parapet where the ground falls away
        water = np.zeros((n, n), bool)
        land = np.zeros((n, n), bool)
        for i, x in enumerate(xs):
            for j, z in enumerate(xs):
                r = math.hypot(x, z)
                if lagoon_water(x, z) and r < outer_r(x, z) + 6:
                    water[i, j] = True
                elif r < outer_r(x, z):
                    land[i, j] = True
        self.water, self.land = water, land
        self.dlag = self._dist(water)                     # distance to the harbour's water
        self.dsea = self._dist(~(land | water))           # distance to the open sea
        self.dland = self._dist(land)
        self.shelf = (~land) & (~water) & (self.dland <= 6)

    def idx(self, x, z):
        return x + N, z + N

    @staticmethod
    def _dist(src):
        from collections import deque
        n = src.shape[0]
        d = np.full(src.shape, 10 ** 6, int)
        q = deque()
        for i, j in zip(*np.nonzero(src)):
            d[i, j] = 0
            q.append((i, j))
        while q:
            i, j = q.popleft()
            for di, dj in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                a, b = i + di, j + dj
                if 0 <= a < n and 0 <= b < n and d[a, b] > d[i, j] + 1:
                    d[a, b] = d[i, j] + 1
                    q.append((a, b))
        return d

    def dsea_land(self, land):
        return self._dist(land)

    def is_land(self, x, z):
        i, j = self.idx(x, z)
        return 0 <= i < self.n and 0 <= j < self.n and self.land[i, j]

    def height(self, x, z):
        i, j = self.idx(x, z)
        return int(self.top[i, j])

    def set_h(self, x, z, y):
        i, j = self.idx(x, z)
        self.top[i, j] = y


def band(d):
    """Terrace height by distance from the harbour's water."""
    if d <= 4:
        return 1
    if d <= 22:
        return 4
    if d <= 38:
        return 9
    if d <= 52:
        return 15
    return None


def noise2(x, z, s=0):
    return (math.sin(x * 0.11 + s) * math.cos(z * 0.093 + 2 * s) + 0.6 * math.sin((x + z) * 0.071 + 3 * s) + 0.4 * math.cos((x - z) * 0.13 + s)) / 2.0


PEAK = (0, -100)
LAIR_BOX = (-34, -94, 34, -62)       # x0, z0, x1, z1 of the plateau
LAIR_Y = 27
MARKET = (-50, -42, 30, -26)
MARKET_Y = 9
YARD = (-82, 14, -56, 66)             # the shipyard, flat at the quay's height


def shape_land(L):
    for x in range(-N, N + 1):
        for z in range(-N, N + 1):
            i, j = L.idx(x, z)
            if L.water[i, j]:
                L.kind[i, j] = 1
                continue
            if not L.land[i, j]:
                continue
            L.kind[i, j] = 2
            d = L.dlag[i, j]
            ds = L.dsea[i, j]
            b = band(d)
            if b is None:
                # wild hills behind the town, highest under the northern peak
                hill = 15 + (d - 52) * 1.25 + 7 * noise2(x, z, 1.0)
                pk = 64 * math.exp(-(((x - PEAK[0]) / 48.0) ** 2 + ((z - PEAK[1]) / 22.0) ** 2))
                b = int(round(max(hill, pk + 10 * noise2(x, z, 2.0))))
            # the outer coast: beaches and cliffs down to the sea
            coast = 0 if ds <= 2 else 1 + int((ds - 2) * (2.6 if ds > 6 else 1.0))
            y = min(b, coast)
            L.top[i, j] = y
            L.mat[(x, z)] = "sand" if y <= 1 and ds <= 4 else "wild"
    # the plateaus: lair, market, shipyard
    for x in range(LAIR_BOX[0], LAIR_BOX[2] + 1):
        for z in range(LAIR_BOX[1], LAIR_BOX[3] + 1):
            if L.is_land(x, z):
                L.set_h(x, z, LAIR_Y)
                L.mat[(x, z)] = "plaza"
    for x in range(MARKET[0], MARKET[2] + 1):
        for z in range(MARKET[1], MARKET[3] + 1):
            if L.is_land(x, z):
                L.set_h(x, z, MARKET_Y)
                L.mat[(x, z)] = "plaza"
    for x in range(YARD[0], YARD[2] + 1):
        for z in range(YARD[1], YARD[3] + 1):
            if L.is_land(x, z):
                L.set_h(x, z, 1)
                L.mat[(x, z)] = "street"
    # the lair stands on a spur: no slope rises over it nearby (the mountain climbs further back), and the wild
    # ground never makes a cliff: at most two blocks a step (cliffs only where the sea cuts the coast)
    for x in range(-N, N + 1):
        for z in range(-N, N + 1):
            if L.mat.get((x, z)) != "wild":
                continue
            dx = max(LAIR_BOX[0] - x, 0, x - LAIR_BOX[2])
            dz = max(LAIR_BOX[1] - z, 0, z - LAIR_BOX[3])
            d = math.hypot(dx, dz)
            if d < 40:
                L.set_h(x, z, min(L.height(x, z), LAIR_Y - 1 + int(max(0.0, d - 5) * 1.3)))
    # two rocky pinnacles on the flanks of the island, seen from the harbour
    for (px_, pz_, ph, pr) in ((-74, -52, 58, 15), (78, -46, 52, 13), (-88, 30, 34, 10)):
        for x in range(px_ - pr * 3, px_ + pr * 3):
            for z in range(pz_ - pr * 3, pz_ + pr * 3):
                if L.mat.get((x, z)) != "wild":
                    continue
                d = math.hypot(x - px_, z - pz_)
                peak = int(ph * math.exp(-(d / pr) ** 2) + 3 * noise2(x * 3, z * 3, 7.0))
                if peak > L.height(x, z):
                    L.set_h(x, z, peak)
    smooth_wild(L)
    # the town's terraces are streets, the quays stone
    for x in range(-N, N + 1):
        for z in range(-N, N + 1):
            if (x, z) not in L.mat or L.mat[(x, z)] in ("plaza",):
                continue
            y = L.height(x, z)
            i, j = L.idx(x, z)
            if L.dsea[i, j] <= 6:
                continue
            if y == 1 and L.dlag[i, j] <= 4:
                L.mat[(x, z)] = "quay"
            elif y in (4, 9, 15) and L.dlag[i, j] <= 52:
                L.mat[(x, z)] = "street"


def smooth_wild(L, slope=2):
    """No wild slope steeper than `slope` blocks a step towards any lower ground (town or wild)."""
    top = L.top.astype(float)
    land = L.land.copy()
    wild = np.zeros(land.shape, bool)
    for (x, z), m in L.mat.items():
        if m in ("wild", "sand"):
            i, j = L.idx(x, z)
            wild[i, j] = True
    big = 10 ** 6
    for _ in range(80):
        h_ = np.where(land, top, big)
        nb = np.full(h_.shape, big, float)
        nb[1:, :] = np.minimum(nb[1:, :], h_[:-1, :])
        nb[:-1, :] = np.minimum(nb[:-1, :], h_[1:, :])
        nb[:, 1:] = np.minimum(nb[:, 1:], h_[:, :-1])
        nb[:, :-1] = np.minimum(nb[:, :-1], h_[:, 1:])
        new = np.where(wild, np.minimum(top, nb + slope), top)
        if np.array_equal(new, top):
            break
        top = new
    L.top = top.astype(int)


DEAD_ENDS = []


def road(L, pts, width=3, walls=False, keep_old=False):
    """A road along axis-aligned legs through waypoints (x, z) or (x, z, y): its height follows the ground, never
    more than a block a step (stairs), pinned where a waypoint gives a height. Cut into the slopes, built up on an
    embankment (with a parapet) where the ground falls away."""
    cells = []
    x, z = pts[0][0], pts[0][1]
    pins = {0: pts[0][2]} if len(pts[0]) > 2 else {}
    cells.append((x, z, None))
    for pt in pts[1:]:
        tx, tz = pt[0], pt[1]
        while (x, z) != (tx, tz):
            d = "east" if tx > x else "west" if tx < x else "south" if tz > z else "north"
            dx, dz = DIRS[d]
            x, z = x + dx, z + dz
            cells.append((x, z, d))
        if len(pt) > 2:
            pins[len(cells) - 1] = pt[2]
    n = len(cells)
    half = width // 2

    def ground(c):
        cx, cz, _ = c
        hs = [L.height(cx + ox, cz + oz) for ox in range(-half, half + 1) for oz in range(-half, half + 1) if L.is_land(cx + ox, cz + oz)]
        return int(round(sum(hs) / len(hs))) if hs else 1
    g = [ground(c) for c in cells]
    old = set()
    if keep_old:
        for i, (cx, cz, _) in enumerate(cells):
            if (cx, cz) in L.road:
                pins[i] = L.height(cx, cz)
        old = set(L.road)
    fixed = set(pins)
    if pins:
        lo = [max(v - abs(i - f) for f, v in pins.items()) for i in range(n)]
        hi = [min(v + abs(i - f) for f, v in pins.items()) for i in range(n)]
    else:
        lo, hi = [-99] * n, [999] * n
    prof = [pins[i] if i in pins else min(hi[i], max(lo[i], g[i])) for i in range(n)]
    # cut down (never below what the pins need) until no step is higher than one block
    for _ in range(400):
        changed = False
        for i in list(range(1, n)) + list(range(n - 2, -1, -1)):
            for j in (i - 1, i + 1):
                if 0 <= j < n and i not in fixed and prof[i] > prof[j] + 1 and prof[j] + 1 >= lo[i]:
                    prof[i] = prof[j] + 1
                    changed = True
        if not changed:
            break
    # no one-block bumps or dips (a step up straight followed by a step down): level them
    for _ in range(4):
        for i in range(1, n - 1):
            if i not in fixed and prof[i - 1] == prof[i + 1] and prof[i] != prof[i - 1]:
                prof[i] = prof[i - 1]
    done = set()

    def lay(x2, z2, y, i):
        if not L.is_land(x2, z2) or (x2, z2) in done or (x2, z2) in old:
            return
        done.add((x2, z2))
        L.set_h(x2, z2, y)
        L.road.add((x2, z2))
        if L.mat.get((x2, z2)) != "plaza":
            L.mat[(x2, z2)] = "street"
        L.stairs.pop((x2, z2), None)
        if walls:
            L.parapet.add((x2, z2))
    # across the road at each cell (perpendicular to the way it goes), then the corners filled in
    for i, (cx, cz, d) in enumerate(cells):
        dd = d or (cells[1][2] if n > 1 else "north")
        dx, dz = DIRS[dd]
        for o in range(-half, half + 1):
            lay(cx + (-dz) * o, cz + dx * o, prof[i], i)
    for i, (cx, cz, d) in enumerate(cells):
        if 0 < i < n - 1 and cells[i + 1][2] != d:
            for ox in range(-half, half + 1):
                for oz in range(-half, half + 1):
                    lay(cx + ox, cz + oz, prof[i], i)
    # the steps: on the higher cell of each change, facing the way up, across the road's width
    for i in range(1, n):
        (ax, az, _), (bx, bz, d) = cells[i - 1], cells[i]
        if prof[i] == prof[i - 1]:
            continue
        up_cell, face = ((bx, bz), d) if prof[i] > prof[i - 1] else ((ax, az), OPP[d])
        dx, dz = DIRS[d]
        for o in range(-half, half + 1):
            cx, cz = up_cell[0] + (-dz) * o, up_cell[1] + dx * o
            if L.is_land(cx, cz) and L.height(cx, cz) == max(prof[i], prof[i - 1]) and (cx, cz) not in old:
                L.stairs[(cx, cz)] = face
    # a street never ends in a wall: say so when the ground goes on higher than a step past its end
    ex, ez, ed = cells[-1]
    if ed:
        dx, dz = DIRS[ed]
        nx, nz = ex + dx, ez + dz
        if L.is_land(nx, nz) and L.height(nx, nz) > prof[-1] + 1 and (nx, nz) not in L.road:
            print("   ROAD DEAD END at", (ex, ez), "road", prof[-1], "ground beyond", L.height(nx, nz))
            DEAD_ENDS.append((ex, ez))
    return prof


def stairway(L, x0, z0, direction, length, width=3):
    """A flight cut into the terraces along a straight line: the road climbs at most one block a step (stairs)."""
    dx, dz = DIRS[direction]
    px, pz = (-dz, dx)
    prev = None
    for k in range(length):
        cx, cz = x0 + dx * k, z0 + dz * k
        if not L.is_land(cx, cz):
            prev = None
            continue
        t = min(L.height(cx + px * o, cz + pz * o) for o in range(-(width // 2), width // 2 + 1) if L.is_land(cx + px * o, cz + pz * o))
        r = t if prev is None else min(t, prev + 1)
        if prev is not None and r < prev - 1:
            r = prev - 1                                   # going down: never more than a block at a time
        for o in range(-(width // 2), width // 2 + 1):
            x, z = cx + px * o, cz + pz * o
            if not L.is_land(x, z):
                continue
            L.set_h(x, z, r)
            L.road.add((x, z))
            L.mat[(x, z)] = "street" if L.mat.get((x, z)) != "plaza" else "plaza"
            if prev is not None and r == prev + 1:
                L.stairs[(x, z)] = direction
            elif prev is not None and r == prev - 1:
                L.stairs[(cx - dx + px * o, cz - dz + pz * o)] = OPP[direction]
        prev = r


def ramp(L, pts, width=3):
    """A road along axis-aligned legs through waypoints (x, z, y): it climbs a block a step as soon as it can (stairs),
    cut into the slope or built up on an embankment."""
    (x, z, y) = pts[0]
    cur = y
    cells = [(x, z, cur, None)]
    for (tx, tz, ty) in pts[1:]:
        while (x, z) != (tx, tz):
            d = "east" if tx > x else "west" if tx < x else "south" if tz > z else "north"
            dx, dz = DIRS[d]
            x, z = x + dx, z + dz
            nxt = cur + (1 if ty > cur else -1 if ty < cur else 0)
            cells.append((x, z, nxt, d if nxt != cur else None))
            cur = nxt
    for (x, z, y, d) in cells:
        for ox in range(-(width // 2), width // 2 + 1):
            for oz in range(-(width // 2), width // 2 + 1):
                cx, cz = x + ox, z + oz
                if not L.is_land(cx, cz):
                    continue
                if (cx, cz) in L.road and L.height(cx, cz) > y and (cx, cz) not in L.stairs:
                    continue
                L.set_h(cx, cz, y)
                L.road.add((cx, cz))
                L.mat[(cx, cz)] = "street"
                L.stairs.pop((cx, cz), None)
        if d:
            # the step goes on the cell itself, across the whole width of the road
            dx, dz = DIRS[d]
            for o in range(-(width // 2), width // 2 + 1):
                cx, cz = (x + (-dz) * o, z + dx * o)
                if L.height(cx, cz) == y:
                    L.stairs[(cx, cz)] = d if y > L.height(cx - dx, cz - dz) else OPP[d]


def paint_land(p, L):
    """The ground into the plan: top layers of each column (deeper where a wall shows), the harbour's water and floor."""
    base = {}
    for x in range(-N, N + 1):
        for z in range(-N, N + 1):
            i, j = L.idx(x, z)
            k = L.kind[i, j]
            if k == 1:
                floor = -9 - (2 if L.dlag[i, j] == 0 and False else 0)
                # deeper in the middle of the harbour
                floor = -12 + min(4, int(L.dsea_from_shore(i, j) / 6)) if False else -10
                for y in range(floor + 1, 0):
                    p.set(x, y, z, WATER)
                p.set(x, floor, z, pick(SAND, x, floor, z))
                p.set(x, floor - 1, z, "minecraft:sand")
                base[(x, z)] = "minecraft:stone"
                continue
            if k != 2:
                if L.shelf[i, j]:
                    sy = -2 - min(8, int(L.dland[i, j]) * 2)
                    for y in range(sy + 1, 0):
                        p.set(x, y, z, WATER)
                    p.set(x, sy, z, pick(SAND, x, sy, z))
                    base[(x, z)] = "minecraft:sandstone"
                continue
            y = L.height(x, z)
            drop = 0
            for ddx, ddz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if L.is_land(x + ddx, z + ddz):
                    drop = max(drop, y - L.height(x + ddx, z + ddz))
                else:
                    drop = max(drop, y + 2)
            m = L.mat.get((x, z), "wild")
            depth = max(3, drop + 1)
            for yy in range(y - depth + 1, y + 1):
                if yy < -14:
                    continue
                top = yy == y
                if m == "sand":
                    st = pick(SAND, x, yy, z) if yy >= y - 2 else "minecraft:sandstone"
                elif drop >= 2 and m in ("street", "quay", "plaza") and yy > y - drop:
                    st = pick(MASONRY, x, yy, z, 3)                   # retaining wall of a terrace or a quay
                elif top and m == "wild" and (drop >= 3 or (y > 24 and drop >= 2 and noise2(x * 2, z * 2, 5.0) > 0.35)):
                    st = pick(ROCK, x, yy, z, 4)                      # bare rock on the cliffs and the high slopes
                elif top:
                    st = pick({"wild": WILD, "street": STREET, "quay": QUAY, "plaza": PLAZA}[m], x, yy, z, 1)
                elif m == "wild" and yy >= y - 2 and drop < 3:
                    st = "minecraft:dirt"
                else:
                    st = pick(ROCK, x, yy, z, 2)
                p.set(x, yy, z, st)
            if (x, z) in L.stairs:
                f = L.stairs[(x, z)]
                mat = "minecraft:stone_brick_stairs" if m in ("plaza", "quay") else "minecraft:cobblestone_stairs"
                p.set(x, y, z, "%s[facing=%s,half=bottom]" % (mat, f))
            base[(x, z)] = "minecraft:sandstone" if m == "sand" else "minecraft:stone"
    return base


# ------------------------------------------------------------------ small furniture

def lamp_post(p, x, y, z, hgt=3):
    """A post on the ground at top block y."""
    for k in range(1, hgt + 1):
        p.set(x, y + k, z, "minecraft:spruce_fence" if k < hgt else "minecraft:dark_oak_log[axis=y]")
    p.set(x, y + hgt + 1, z, LANTERN)


def bollard(p, x, y, z):
    p.set(x, y + 1, z, "minecraft:spruce_fence")
    p.set(x, y + 2, z, "minecraft:spruce_trapdoor[facing=north,half=bottom,open=false]")


def corpse(p, x, y, z, salt=0):
    """What is left of a sailor of the Navy: a skull, his bones, his blue coat."""
    r = int(h(x, y, z, salt) * 16)
    p.set(x, y + 1, z, "minecraft:skeleton_skull[rotation=%d]" % r)
    ax = "x" if r % 2 else "z"
    dx, dz = (1, 0) if ax == "x" else (0, 1)
    if p.get(x + dx, y + 1, z + dz) == AIR and p.get(x + dx, y, z + dz) != AIR:
        p.set(x + dx, y + 1, z + dz, "minecraft:blue_carpet")
    if p.get(x - dx, y + 1, z - dz) == AIR and p.get(x - dx, y, z - dz) != AIR:
        p.set(x - dx, y + 1, z - dz, "minecraft:bone_block[axis=%s]" % ax if r % 3 else "minecraft:cobweb")


def crates(p, x, y, z, n=3, salt=0):
    # each one on the ground (the street may step down beside the first)
    while n > 0 and not all(p.get(x + k, y, z) != AIR and p.get(x + k, y + 1, z) == AIR for k in range(n)):
        n -= 1
    for k in range(n):
        st = [CRATE, SACK, "minecraft:barrel[facing=north]", mod("farmersdelight:rice_bag", SACK), "minecraft:hay_block[axis=y]"][int(h(x + k, y, z, salt) * 5)]
        p.set(x + k, y + 1, z, st)
    if n >= 2:
        p.set(x, y + 2, z, CRATE)


def palm(p, L, x, z, salt=0):
    if not L.is_land(x, z) or any((x + dx, z + dz) in L.road or (x + dx, z + dz) in L.reserved for dx in range(-4, 5) for dz in range(-4, 5)):
        return
    y = L.height(x, z)
    hgt = 6 + int(h(x, 0, z, salt) * 4)
    lean = ["north", "south", "east", "west"][int(h(x, 1, z, salt) * 4)]
    dx, dz = DIRS[lean]
    cx, cz = x, z
    for k in range(1, hgt + 1):
        if k in (hgt // 2, hgt - 1):
            p.set(cx, y + k, cz, "minecraft:jungle_log[axis=y]")
            cx, cz = cx + dx, cz + dz
        p.set(cx, y + k, cz, "minecraft:jungle_log[axis=y]")
    ty = y + hgt
    p.set(cx, ty + 1, cz, "minecraft:jungle_leaves[persistent=true]")
    for fdx, fdz in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1), (1, -1), (-1, 1)):
        ln = 3 if fdx == 0 or fdz == 0 else 2
        for t in range(1, ln + 1):
            yy = ty + 1 - (1 if t == ln else 0)
            p.set(cx + fdx * t, yy, cz + fdz * t, "minecraft:jungle_leaves[persistent=true]")
            if t == ln:
                p.set(cx + fdx * t, yy - 1, cz + fdz * t, "minecraft:jungle_leaves[persistent=true]")
    if h(x, 2, z, salt) < 0.5:
        p.set(cx + 1, ty - 1, cz, "minecraft:cocoa[age=2,facing=west]")


def bush(p, L, x, z):
    if not L.is_land(x, z) or (x, z) in L.road:
        return
    y = L.height(x, z)
    p.set(x, y + 1, z, "minecraft:jungle_leaves[persistent=true]" if h(x, y, z, 5) < 0.6 else "minecraft:oak_leaves[persistent=true]")


PAINTING_SIZES = {"jolly_roger": (2, 2), "kraken": (4, 2), "copix_portrait": (2, 3), "treasure_map": (2, 2), "skull_cove": (4, 3), "broadside": (4, 2),
                  "sea_lord": (2, 2)}
CCW = {"south": "east", "north": "west", "east": "north", "west": "south"}


def painting_cells(x, y, z, name, face):
    w_, h_ = PAINTING_SIZES[name]
    ax, az = DIRS[CCW[face]]
    xs = range(-(w_ // 2 - 1), w_ // 2 + 1) if w_ % 2 == 0 else range(-(w_ // 2), w_ // 2 + 1)
    ys = range(0, h_) if h_ % 2 == 0 else range(-(h_ // 2), h_ // 2 + 1)
    return [(x + ax * i, y + j, z + az * i) for i in xs for j in ys]


def wall_up_paintings(p):
    """No window behind a painting: the wall is closed there."""
    for (x, y, z), m in p.markers.items():
        if m.startswith("#painting"):
            name, face = m[10:-1].split(",")
            bx, bz = DIRS[OPP[face]]
            for (cx, cy, cz) in painting_cells(x, y, z, name, face):
                if fortcheck.support(p.get(cx + bx, cy, cz + bz)) is None:
                    p.set(cx + bx, cy, cz + bz, "minecraft:stripped_dark_oak_log[axis=y]")
                    sx, sz = DIRS[face]
                    if "trapdoor" in p.get(cx + bx - sx * 2, cy + 1, cz + bz - sz * 2):
                        p.clear(cx + bx - sx * 2, cy + 1, cz + bz - sz * 2)


# ------------------------------------------------------------------ buildings

class Lot:
    def __init__(self, x0, z0, x1, z1, y, face):
        self.x0, self.z0, self.x1, self.z1, self.y, self.face = x0, z0, x1, z1, y, face


def free(p, L, x0, z0, x1, z1, y, margin=1):
    for x in range(x0 - margin, x1 + margin + 1):
        for z in range(z0 - margin, z1 + margin + 1):
            if not L.is_land(x, z) or (x, z) in L.road or (x, z) in L.reserved or L.height(x, z) != y:
                return False
    return True


def reserve(L, x0, z0, x1, z1, margin=1):
    for x in range(x0 - margin, x1 + margin + 1):
        for z in range(z0 - margin, z1 + margin + 1):
            L.reserved.add((x, z))


def door(p, x, y, z, facing, wood="dark_oak", wide=False):
    """A door in a wall at ground y (the floor block is y); wide: a 3-wide, 4-high gateway with open doors."""
    if not wide:
        p.set(x, y + 1, z, "minecraft:%s_door[facing=%s,half=lower,hinge=left,open=false]" % (wood, facing))
        p.set(x, y + 2, z, "minecraft:%s_door[facing=%s,half=upper,hinge=left,open=false]" % (wood, facing))
        return
    lx, lz = DIRS[LEFT[facing]]
    for o in (-1, 0, 1):
        for k in range(1, 5):
            p.set(x + lx * o, y + k, z + lz * o, AIR)
    p.set(x + lx * 0, y + 5, z + lz * 0, "minecraft:dark_oak_log[axis=%s]" % ("x" if facing in ("north", "south") else "z"))


def door_cell(x0, z0, x1, z1, face):
    if face in ("north", "south"):
        return (x0 + x1) // 2, (z0 if face == "north" else z1)
    return (x0 if face == "west" else x1), (z0 + z1) // 2


def shack(p, L, lot, floors, salt, inside=None, wide=False, roof="minecraft:dark_oak_stairs", roof_slab="minecraft:dark_oak_slab[type=bottom]",
          roof_block="minecraft:dark_oak_planks", label="a house"):
    """A pirate house: cobble footing, mismatched plank walls on a dark frame, shuttered windows, a pitched roof; a
    ladder to the upper floors, lanterns inside."""
    x0, z0, x1, z1, y = lot.x0, lot.z0, lot.x1, lot.z1, lot.y
    fh = 4
    top = y + floors * fh
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            corner = x in (x0, x1) and z in (z0, z1)
            p.set(x, y, z, pick(PLANK_FLOOR, x, y, z, salt) if not edge else pick(FOUND, x, y, z, salt))
            for yy in range(y + 1, top + 1):
                if not edge:
                    p.set(x, yy, z, AIR if (yy - y) % fh else pick(PLANK_FLOOR, x, yy, z, salt))
                elif corner:
                    p.set(x, yy, z, "minecraft:dark_oak_log[axis=y]" if yy > y + 1 else pick(FOUND, x, yy, z, salt))
                elif yy == y + 1:
                    p.set(x, yy, z, pick(FOUND, x, yy, z, salt))
                elif (yy - y) % fh == 0:
                    p.set(x, yy, z, "minecraft:dark_oak_log[axis=%s]" % ("x" if z in (z0, z1) else "z"))
                else:
                    p.set(x, yy, z, pick(WALLS, x, yy, z, salt + 7))
    # windows with shutters
    for f in range(floors):
        wy = y + f * fh + 2
        for x in range(x0 + 2, x1 - 1, 3):
            for z, side in ((z0, "north"), (z1, "south")):
                p.set(x, wy, z, "minecraft:glass_pane" if h(x, wy, z, salt) < 0.6 else "minecraft:iron_bars")
                dx, dz = DIRS[side]
                if h(x, wy, z, salt + 1) < 0.7:
                    p.set(x, wy + 1, z + dz, "minecraft:spruce_trapdoor[facing=%s,half=top,open=true]" % side)
        for z in range(z0 + 2, z1 - 1, 3):
            for x, side in ((x0, "west"), (x1, "east")):
                p.set(x, wy, z, "minecraft:glass_pane" if h(x, wy, z, salt) < 0.6 else "minecraft:iron_bars")
    # the door (in the middle of the front), and the step outside
    face = lot.face
    dx_, dz_ = door_cell(x0, z0, x1, z1, face)
    door(p, dx_, y, dz_, face, wide=wide)
    ox, oz = DIRS[face]
    lx_, lz_ = (1, 0) if face in ("north", "south") else (0, 1)
    if not wide and p.get(dx_ + lx_, y + 3, dz_ + lz_) not in (AIR,) and "pane" not in p.get(dx_ + lx_, y + 3, dz_ + lz_):
        p.set(dx_ + lx_ + ox, y + 3, dz_ + lz_ + oz, "minecraft:wall_torch[facing=%s]" % face)
    p.lots.append(lot)
    # ladder up
    if floors > 1:
        lx, lz = (x1 - 1, z1 - 1) if face != "south" else (x1 - 1, z0 + 1)
        ff = "north" if lz == z1 - 1 else "south"
        for yy in range(y + 1, top):
            p.set(lx, yy, lz, "minecraft:ladder[facing=%s]" % ff)
        for fl in range(1, floors):
            p.target((x0 + x1) // 2, y + fl * fh + 1, (z0 + z1) // 2, "upper floor of %s" % label)
    p.target((x0 + x1) // 2, y + 1, (z0 + z1) // 2 + (1 if face == "north" else -1 if face == "south" else 0), "inside %s" % label)
    # roof along the longer side
    along = "x" if (x1 - x0) >= (z1 - z0) else "z"
    mf.gable(p, x0, x1, z0, z1, top + 1, roof, roof_slab, roof_block, along=along)
    # a chimney
    if h(x0, y, z0, salt + 4) < 0.6:
        cx, cz = (x0 + 1, z0 + 1)
        ry = top + 1
        for yy in range(ry, ry + (min(x1 - x0, z1 - z0) + 1) // 2 + 3):
            p.set(cx, yy, cz, "minecraft:bricks")
        p.set(cx, ry + (min(x1 - x0, z1 - z0) + 1) // 2 + 3, cz, "minecraft:campfire[lit=true,signal_fire=false]")
        p.set(cx, ry + (min(x1 - x0, z1 - z0) + 1) // 2 + 2, cz, "minecraft:bricks")
    # inside: a lantern on each floor, the furniture
    for f in range(floors):
        p.set((x0 + x1) // 2, y + (f + 1) * fh - 1, (z0 + z1) // 2, HANG)
    furnish(p, lot, floors, salt)
    if inside:
        inside(p, lot)
    reserve(L, x0, z0, x1, z1)


def furnish(p, lot, floors, salt):
    x0, z0, x1, z1, y = lot.x0, lot.z0, lot.x1, lot.z1, lot.y
    fh = 4
    for f in range(floors):
        fy = y + f * fh
        spots = [(x0 + 1, z0 + 1), (x1 - 1, z0 + 1), (x0 + 1, z1 - 1), (x1 - 1, z1 - 1)]
        for k, (sx, sz) in enumerate(spots):
            if p.get(sx, fy + 1, sz) != AIR:
                continue
            if any(p.get(sx + ddx, fy + 1, sz + ddz).endswith("door]") or "door[" in p.get(sx + ddx, fy + 1, sz + ddz)
                   for ddx, ddz in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                continue
            r = h(sx, fy, sz, salt + k)
            if r < 0.25:
                p.set(sx, fy + 1, sz, "minecraft:chest[facing=%s]" % ("south" if sz == z0 + 1 else "north"))
                p.mark(sx, fy + 1, sz, "#loot[supplies]")
            elif r < 0.45:
                p.set(sx, fy + 1, sz, CRATE)
                p.set(sx, fy + 2, sz, SACK)
            elif r < 0.6:
                p.set(sx, fy + 1, sz, mod("supplementaries:jar", "minecraft:barrel[facing=up]"))
            elif r < 0.75:
                p.set(sx, fy + 1, sz, "minecraft:spruce_fence")
                p.set(sx, fy + 2, sz, CANDLE)
            else:
                p.set(sx, fy + 1, sz, "minecraft:barrel[facing=up]")
        if x1 - x0 >= 5 and z1 - z0 >= 5:
            # a hammock against the back wall (Comforts, or a bed)
            xm, zm = (x0 + x1) // 2, (z0 + z1) // 2
            foot, head, f = {"west": ((x1 - 1, zm), (x1 - 2, zm), "west"), "east": ((x0 + 1, zm), (x0 + 2, zm), "east"),
                             "north": ((xm, z1 - 1), (xm, z1 - 2), "north"), "south": ((xm, z0 + 1), (xm, z0 + 2), "south")}[lot.face]
            if p.get(foot[0], fy + 1, foot[1]) == AIR and p.get(head[0], fy + 1, head[1]) == AIR:
                p.set(foot[0], fy + 1, foot[1], HAMMOCK % (f, "foot", f, "foot"))
                p.set(head[0], fy + 1, head[1], HAMMOCK % (f, "head", f, "head"))


# ------------------------------------------------------------------ the harbour

def ship_plan(name):
    return json.load(open(os.path.join(SHIPS, name + ".json")))


def moor(p, name, sx, sz, pier_side, pier_x, built=True, salt=0):
    """A ship of the plans lying alongside a pier (blocks only, she never sails). Returns the ship's data."""
    data = ship_plan(name)
    pal = data["palette"]
    draft = data["draft"]
    b = data["blocks"]
    for i in range(0, len(b), 5):
        x, y, z, idx = b[i:i + 4]
        st = pal[idx]
        if st.endswith("|minecraft:air"):
            st = st.split("|")[0]
        px, py, pz = sx + x, y - draft, sz + z
        if "pirate_cannon" in st and ((pier_side == "east" and "facing=east" in st) or (pier_side == "west" and "facing=west" in st)):
            st = "minecraft:barrel[facing=up]" if "part=head" in st else SACK
        if "fence_gate" in st and ((x > 0) == (pier_side == "east")):
            continue
        p.set(px, py, pz, st)
        if st.startswith("minecraft:chest"):
            p.mark(px, py, pz, "#loot[ship]")
    for i in range(0, len(data["dry"]), 3):
        x, y, z = data["dry"][i:i + 3]
        px, py, pz = sx + x, y - draft, sz + z
        if py < 0 and p.get(px, py, pz) in (AIR, WATER):
            p.set(px, py, pz, "minecraft:cave_air")
    # a gangway from the pier (top y 1) up to her side
    best = None
    for (gx, gy, gz) in data["gangways"]:
        if (gx > 0) == (pier_side == "east"):
            best = (gx, gy, gz)
    if best:
        gx, gy, gz = best
        top = gy - draft - 1                     # block y of the bridge (the deck's height)
        hx = sx + gx
        step = 1 if pier_x < hx else -1
        out = hx - step                          # first cell outside her side
        z = sz + gz
        for x in range(pier_x + step, out + step, step):
            p.set(x, top, z, "minecraft:spruce_planks")
            p.set(x, top + 1, z, AIR)
            p.set(x, top + 2, z, AIR)
        # a flight along the pier up to the bridge
        for k in range(0, top - 1):
            yy = top - k
            p.set(pier_x, yy, z + k, "minecraft:spruce_stairs[facing=north,half=bottom]")
            for y2 in range(2, yy):
                p.set(pier_x, y2, z + k, "minecraft:spruce_planks")
            for y2 in range(yy + 1, yy + 3):
                p.set(pier_x, y2, z + k, AIR)
        for k in range(-1, top + 1):
            for y2 in range(2, top + 3):
                if p.get(pier_x, y2, z + k) in ("minecraft:spruce_fence", LANTERN):
                    p.set(pier_x, y2, z + k, AIR)
    for (x, y, z) in data["deck_spots"][1:3]:
        p.mark(sx + x, y - draft, sz + z, "#resident")
    dx_, dy_, dz_ = data["deck_spots"][0]
    p.target(sx + dx_, dy_ - draft, sz + dz_, "the deck of the %s" % name)
    return data


def pier(p, x0, x1, z0, z1):
    """A timber pier on piles: deck at y 1, piles down into the water, bollards and lanterns."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p.set(x, 1, z, "minecraft:spruce_planks" if (z % 5) else "minecraft:stripped_spruce_log[axis=x]")
            p.set(x, 0, z, AIR)
            if (x in (x0, x1)) and z % 4 == 0:
                for y in range(-10, 1):
                    p.set(x, y, z, "minecraft:spruce_log[axis=y]")
    for z in range(z0 + 2, z1 + 1, 6):
        for x in (x0, x1):
            p.set(x, 2, z, "minecraft:spruce_fence")
            if z % 12 == 2:
                p.set(x, 3, z, LANTERN)


def ship_cells(name, sx, sz):
    d = ship_plan(name)
    b = d["blocks"]
    return {(b[i] + sx, b[i + 2] + sz) for i in range(0, len(b), 5)}


def clear_berth(L, name, sx, z_range, avoid=(), margin=3):
    """The z where the ship lies with at least `margin` blocks of water round her (and clear of the piers)."""
    best, best_d = None, -1
    for sz in z_range:
        cells = ship_cells(name, sx, sz)
        d = min(int(L.dland[L.idx(x, z)]) if not L.land[L.idx(x, z)] else -1 for (x, z) in cells)
        if any((x, z) in avoid for (x, z) in cells):
            continue
        if d > best_d:
            best, best_d = sz, d
        if d >= margin + 2:
            return sz
    if best_d < margin:
        raise SystemExit("no berth with %d blocks of water for the %s (best %d)" % (margin, name, best_d))
    return best


def harbour(p, L):
    """Two timber piers from the north quay far into the harbour; four ships lying alongside with two blocks of water
    between hull and pier, made fast with chains, fenders over the side, gangways with a rail; cargo on the piers."""
    piers = {"A": (-22, -20), "B": (8, 10)}
    ends = 62
    pier_cells = set()
    for key, (a, b_) in piers.items():
        zs = min(z for z in range(-40, 60) if not L.is_land(a, z) and not L.is_land(b_, z)) - 1
        pier(p, a, b_, zs, ends)
        for x in range(a, b_ + 1):
            L.road.add((x, zs))
            for z in range(zs, ends + 1):
                pier_cells.add((x, z))
        # the pier's head: a crane and stacked cargo
        crane(p, b_ if key == "A" else a, ends - 2, 1, 1 if key == "A" else -1)
        for z in range(zs + 4, ends - 6, 9):
            crates(p, a + 1, 1, z, 1, salt=z)
            p.set(a + 1, 2, z + 2, ROPE_COIL)
    fleet = [("pirate_frigate", -32, "east", -22), ("pirate_brig", -11, "west", -20),
             ("pirate_sloop", 2, "east", 8), ("pirate_man_of_war", 21, "west", 10)]
    for name, sx, side, pier_x in fleet:
        sz = clear_berth(L, name, sx, range(16, 48), pier_cells)
        moor(p, name, sx, sz, side, pier_x)
        # made fast: chains from the pier's bollards to her side, fenders hanging between
        cells = ship_cells(name, sx, sz)
        zs_ = sorted(z for (x, z) in cells)
        for zz in (zs_[len(zs_) // 5], zs_[4 * len(zs_) // 5]):
            while any("stairs" in p.get(pier_x, yy, zz + o) for yy in range(1, 7) for o in (-1, 0, 1)):
                zz += 3
            hull = [x for (x, z) in cells if z == zz]
            if not hull:
                continue
            step = 1 if side == "east" else -1
            # a post on the pier, the chain from it to the first plank of her side at that height
            for cy in (3, 4, 2, 5):
                run = []
                x = pier_x - step
                while len(run) < 9 and p.get(x, cy, zz) == AIR:
                    run.append(x)
                    x -= step
                if run and len(run) < 9 and fortcheck.support(p.get(x, cy, zz)) is not None or (run and "stairs" in p.get(x, cy, zz)) or (run and "slab" in p.get(x, cy, zz)):
                    break
                run = []
            if not run:
                continue
            for yy in range(2, cy + 1):
                p.set(pier_x, yy, zz, "minecraft:stripped_spruce_log[axis=y]")
            p.set(pier_x, cy + 1, zz, "minecraft:spruce_trapdoor[facing=north,half=bottom,open=false]")
            for x in run:
                p.set(x, cy, zz, "minecraft:chain[axis=x]")
            p.set(pier_x + step, 0, zz + 2, "minecraft:barrel[facing=%s]" % ("west" if side == "west" else "east"))
            p.set(pier_x + step, 0, zz - 2, mod("farmersdelight:straw_bale", "minecraft:hay_block[axis=x]"))
    # lanterns and bollards along the quays
    for x in range(-N, N + 1):
        for z in range(-N, N + 1):
            if L.mat.get((x, z)) == "quay" and L.dlag[L.idx(x, z)] == 1 and (x * 7 + z * 3) % 11 == 0 and (x, z) not in L.road:
                bollard(p, x, 1, z) if (x + z) % 2 else lamp_post(p, x, 1, z, 3)


def crane(p, x, z, y, jib):
    """A timber cargo crane: a post, a jib over the water, a rope with a net of crates."""
    for yy in range(y + 1, y + 9):
        p.set(x, yy, z, "minecraft:spruce_log[axis=y]")
    for k in range(1, 6):
        p.set(x + jib * k, y + 8, z, "minecraft:spruce_log[axis=x]")
    p.set(x + jib, y + 7, z, "minecraft:spruce_fence")
    for yy in range(y + 4, y + 8):
        p.set(x + jib * 5, yy, z, ROPE)
    p.set(x + jib * 5, y + 3, z, CRATE)
    p.set(x, y + 9, z, LANTERN)


def shipyard(p, L):
    """The slipway in the west: a frigate on her keel blocks, half planked, ribs bare; cranes, timber, scaffolding."""
    data = ship_plan("pirate_frigate")
    pal = data["palette"]
    sx, sz = -69, 40
    b = data["blocks"]
    deck = data["deck"]
    for i in range(0, len(b), 5):
        x, y, z, idx = b[i:i + 4]
        st = pal[idx].split("|")[0]
        n = fortcheck.name(st)
        if y > deck or any(k in n for k in ("cannon", "wool", "banner", "chest", "barrel", "lantern", "wheel", "ladder", "door", "trapdoor", "rope",
                                             "chain", "fence", "carpet", "torch", "bed", "sack", "bell")):
            continue
        rib = z % 3 == 0
        if not rib and y > 2 + (z * 7 % 3):
            continue                                       # the strakes are only planked up to the turn of the bilge
        if rib and ("planks" in n or "log" in n or "stairs" in n or "slab" in n):
            st = "minecraft:stripped_spruce_log[axis=y]" if abs(x) >= 3 else "minecraft:stripped_spruce_log[axis=x]"
        p.set(sx + x, y + 2, sz + z, st)
    # a way in through her open side (east): the planking is not on yet there
    for z in range(sz - 1, sz + 2):
        for x in range(sx + 1, sx + 10):
            for y in range(3, 8):
                if p.get(x, y, z) != AIR and x >= sx + 2:
                    p.clear(x, y, z)
            if p.get(x, 2, z) == AIR:
                p.set(x, 2, z, "minecraft:spruce_planks")
    # keel blocks and the cradle
    for z in range(sz - 22, sz + 23, 3):
        for x in (sx - 1, sx, sx + 1):
            p.set(x, 2, z, "minecraft:spruce_log[axis=z]") if p.get(x, 2, z) == AIR else None
    # scaffolding along her sides
    for z in range(sz - 18, sz + 19, 6):
        for side in (-1, 1):
            xs = sx + side * 9
            for y in range(2, 9):
                p.set(xs, y, z, mod("minecraft:scaffolding[distance=0,bottom=false]", "minecraft:spruce_fence"))
            p.set(xs - side, 8, z, "minecraft:spruce_slab[type=bottom]")
    # two cranes
    for (cx, cz, jib) in ((sx - 11, sz - 12, 1), (sx + 11, sz + 10, -1)):
        for y in range(2, 17):
            p.set(cx, y, cz, "minecraft:spruce_log[axis=y]")
            p.set(cx + 1, y, cz, "minecraft:spruce_fence") if y % 4 == 0 else None
        for k in range(0, 10):
            p.set(cx + jib * k, 17, cz, "minecraft:spruce_log[axis=x]")
        for y in range(10, 17):
            p.set(cx + jib * 8, y, cz, ROPE)
        p.set(cx + jib * 8, 9, cz, CRATE)
        p.set(cx, 18, cz, LANTERN)
    # timber stacks and tools
    for (tx, tz) in ((sx - 9, sz - 22), (sx - 9, sz + 22), (sx + 8, sz - 24)):
        for k in range(4):
            for y in (2, 3):
                p.set(tx + k, y, tz, "minecraft:stripped_spruce_log[axis=z]" if y == 2 else "minecraft:spruce_log[axis=z]")
        p.set(tx, 2, tz + 2, "minecraft:smithing_table")
        p.set(tx + 1, 2, tz + 2, "minecraft:stonecutter[facing=north]")
    p.mark(sx - 6, 2, sz, "#resident")
    p.mark(sx + 6, 2, sz - 8, "#resident")
    p.target(sx, 3, sz, "the hull on the slipway")
    reserve(L, sx - 12, sz - 26, sx + 12, sz + 26, 0)


# ------------------------------------------------------------------ the market and the wheel

def giant_wheel(p, cx, gy, cz):
    """The great ship's wheel of Tortuga: 17 blocks across, standing on its plinth, spokes and handles of dark oak."""
    r = 7
    cy = gy + 3 + r + 1
    for y in range(gy + 1, gy + 4):
        for x in range(cx - 2, cx + 3):
            for z in range(cz - 1, cz + 2):
                p.set(x, y, z, pick(MASONRY, x, y, z, 9) if y < gy + 3 else "minecraft:polished_blackstone_bricks")
    p.set(cx, gy + 4, cz, "minecraft:dark_oak_log[axis=y]")
    for a in range(0, 360, 2):
        t = math.radians(a)
        for rr in (r, r - 0.6):
            x, y = cx + int(round(rr * math.cos(t))), cy + int(round(rr * math.sin(t)))
            p.set(x, y, cz, "minecraft:stripped_dark_oak_log[axis=z]")
    for k in range(8):
        t = math.radians(k * 45)
        for s in range(1, r + 3):
            x, y = cx + int(round(s * math.cos(t))), cy + int(round(s * math.sin(t)))
            if s <= r - 1:
                p.set(x, y, cz, "minecraft:dark_oak_fence")
            elif s >= r + 1:
                p.set(x, y, cz, "minecraft:dark_oak_log[axis=z]" if s == r + 2 else "minecraft:dark_oak_fence")
    for y in range(cy - 1, cy + 2):
        for x in range(cx - 1, cx + 2):
            p.set(x, y, cz, "minecraft:gold_block" if (x, y) == (cx, cy) else "minecraft:polished_blackstone")
    p.set(cx, cy, cz - 1, "minecraft:chain[axis=z]")
    p.set(cx, cy, cz + 1, "minecraft:chain[axis=z]")
    # the post holding it up (from the plinth into the hub)
    for y in range(gy + 4, cy - 1):
        p.set(cx, y, cz, "minecraft:dark_oak_log[axis=y]")


STALL_GOODS = {
    "fish": ["minecraft:barrel[facing=up]", mod("farmersdelight:rice_bag", SACK), "minecraft:barrel[facing=up]", "minecraft:dried_kelp_block"],
    "fruit": [mod("farmersdelight:tomato_crate", CRATE), mod("farmersdelight:cabbage_crate", CRATE), "minecraft:melon", "minecraft:pumpkin"],
    "arms": ["minecraft:barrel[facing=up]", CRATE, "minecraft:smithing_table", "minecraft:anvil[facing=east]"],
    "maps": [mod("supplementaries:book_pile", "minecraft:bookshelf"), "minecraft:cartography_table", "minecraft:bookshelf", CRATE],
    "rum": [RUM_BARREL % "east", RUM_BARREL % "east", "minecraft:barrel[facing=up]", SACK],
    "cloth": ["minecraft:red_wool", "minecraft:white_wool", "minecraft:black_wool", "minecraft:loom[facing=north]"],
}
STALL_TOP = {"fish": "minecraft:sea_pickle[pickles=3,waterlogged=false]", "fruit": "minecraft:sweet_berry_bush[age=3]",
             "arms": BALLS % 3, "maps": GLOBE % ("east", "east"), "rum": JAR, "cloth": "minecraft:white_carpet"}


def stall(p, x0, y, z0, face, wool, salt, kind="fruit", trader=None):
    """A market stall 5 by 4: corner posts, a striped awning sloping to the front, a counter with goods on it, the
    stock at the back, the trader in between, a lantern under the awning."""
    w_, d_ = 5, 4
    front_z = z0 + d_ - 1 if face == "south" else z0
    back_z = z0 if face == "south" else z0 + d_ - 1
    mid_z = z0 + 1 if face == "south" else z0 + 2
    for x in range(x0, x0 + w_):
        for z in range(z0, z0 + d_):
            corner = x in (x0, x0 + w_ - 1) and z in (z0, z0 + d_ - 1)
            if corner:
                for yy in range(y + 1, y + 4):
                    p.set(x, yy, z, "minecraft:dark_oak_fence" if yy > y + 1 else "minecraft:dark_oak_log[axis=y]")
            # the awning: higher at the back, striped
            ay = y + 4 if z != front_z else y + 3 + (1 if False else 0)
            st = AWNING % (wool if (x + salt) % 2 else "white", face, wool if (x + salt) % 2 else "white")
            p.set(x, y + 4, z, st)
    for x in range(x0 + 1, x0 + w_ - 1):
        p.set(x, y + 1, front_z, "minecraft:spruce_planks" if x != x0 + 2 else "minecraft:barrel[facing=%s]" % face)
        p.set(x, y + 2, front_z, STALL_TOP[kind] if x != x0 + 2 else (STALL_GOODS[kind][0] if "jar" in STALL_GOODS[kind][0] else JAR))
    goods = STALL_GOODS[kind]
    for i, x in enumerate(range(x0 + 1, x0 + w_ - 1)):
        p.set(x, y + 1, back_z, goods[(i + salt) % len(goods)])
        if i != 1:
            p.set(x, y + 2, back_z, goods[(i + salt + 1) % len(goods)] if "anvil" not in goods[(i + salt + 1) % len(goods)] else CRATE)
    p.set(x0 + 2, y + 3, mid_z, "minecraft:lantern[hanging=true]")
    if trader:
        p.mark(x0 + 2, y + 1, mid_z, "#trader[%s]" % trader)
    else:
        p.mark(x0 + 2, y + 1, mid_z, "#resident")


def gallows(p, x, y, z):
    """The gallows by the square, a noose or two, and what is left of the last sailors."""
    for (px, pz) in ((x, z), (x + 4, z)):
        for yy in range(y + 1, y + 6):
            p.set(px, yy, pz, "minecraft:dark_oak_log[axis=y]")
    for xx in range(x, x + 5):
        p.set(xx, y + 6, z, "minecraft:dark_oak_log[axis=x]")
    for xx in range(x - 1, x + 6):
        for zz in range(z - 1, z + 2):
            p.set(xx, y + 1, zz, "minecraft:dark_oak_slab[type=bottom]") if p.get(xx, y + 1, zz) == AIR else None
    for nx in (x + 1, x + 3):
        p.set(nx, y + 5, z, "minecraft:chain")
        p.set(nx, y + 4, z, CAGE)
    corpse(p, x + 2, y + 1, z + 2, 1)
    corpse(p, x + 6, y, z - 2, 2)


def market(p, L):
    """The market square: the great wheel in the middle, two rows of stalls under striped awnings, strings of
    lanterns across, barrels, crates and cannonballs everywhere, the gallows, a notice board of wanted men."""
    y = MARKET_Y
    giant_wheel(p, 0, y, -34)
    north = [(-28, "red", "fish", "fence"), (-21, "black", "rum", None), (-14, "yellow", "fruit", None),
             (8, "blue", "maps", "cartographer"), (15, "red", "arms", "gunsmith"), (22, "green", "cloth", None)]
    for k, (sx, wool, kind, trader) in enumerate(north):
        stall(p, sx, y, -41, "south", wool, k, kind, trader)
    south = [(-28, "orange", "fruit", None), (-21, "red", "fish", None), (15, "black", "rum", None), (22, "yellow", "arms", None)]
    for k, (sx, wool, kind, trader) in enumerate(south):
        stall(p, sx, y, -30, "north", wool, k + 6, kind, trader)
    gallows(p, 6, y, -29)
    # strings of lanterns across the square, from poles at its corners
    for z in (-39, -31):
        for x in range(-31, 30):
            if abs(x) <= 3 and z == -39:
                continue                                   # over the wheel
            p.set(x, y + 7, z, "minecraft:chain[axis=x]")
            if x % 5 == 0:
                p.set(x, y + 6, z, "minecraft:lantern[hanging=true]")
            elif x % 5 == 2:
                p.set(x, y + 6, z, BUNTING % (["red", "black", "white", "yellow"][(x // 5) % 4], "x"))
        for x in (30,):                                    # the west end is made fast to the tavern's wall
            for yy in range(y + 1, y + 8):
                p.set(x, yy, z, "minecraft:dark_oak_log[axis=y]")
            p.set(x, y + 8, z, LANTERN)
    for (lx, lz) in ((-8, -27), (8, -27), (-8, -42), (8, -42)):
        lamp_post(p, lx, y, lz, 3)
    # clutter: barrels, crates, cannonballs, rum on tables
    for (bx, bz, n) in ((-6, -38, 0), (6, -38, 1), (-9, -30, 2), (11, -36, 3), (-11, -36, 4), (4, -27, 5)):
        p.set(bx, y + 1, bz, ["minecraft:barrel[facing=up]", RUM_BARREL % "north", CRATE, CRATES[n % 6], SACK, ROPE_COIL][n])
        if n % 2 == 0:
            p.set(bx, y + 2, bz, BALLS % 4 if n % 4 == 0 else JAR)
    for (tx, tz) in ((-6, -29), (-14, -34)):
        p.set(tx, y + 1, tz, "minecraft:dark_oak_fence")
        p.set(tx, y + 2, tz, "minecraft:dark_oak_pressure_plate")
        p.set(tx + 1, y + 1, tz, "minecraft:spruce_stairs[facing=west,half=bottom]")
        p.set(tx - 1, y + 1, tz, "minecraft:spruce_stairs[facing=east,half=bottom]")
        p.set(tx, y + 3, tz, "minecraft:air")
    for k in range(6):
        p.mark(-20 + k * 7, y + 1, -35 + (k % 3), "#resident")
    p.target(0, y + 1, -29, "the market square")
    reserve(L, MARKET[0], MARKET[1], MARKET[2], MARKET[3], 0)


CW = {"north": "east", "east": "south", "south": "west", "west": "north"}
CCW = {v: k for k, v in CW.items()}
YAW = {"south": 0.0, "west": 90.0, "north": 180.0, "east": 270.0}
TABLE = "thieves_tides:tavern_table[facing=north]"
CHAIR = "thieves_tides:tavern_chair[facing=%s]"
STOOL = "thieves_tides:bar_stool[facing=%s]"
BENCH = "thieves_tides:tavern_bench[facing=%s]"
ON_TABLE = ["minecraft:candle[candles=2,lit=true]", JAR, "minecraft:candle[candles=3,lit=true]", "minecraft:air", "minecraft:candle[candles=1,lit=true]"]
ON_BAR = [JAR, "minecraft:candle[candles=2,lit=true]", "minecraft:brewing_stand", JAR, "minecraft:air", "minecraft:candle[candles=1,lit=true]"]


class Frame:
    """Local coordinates of a building whose door faces `face`: u along the facade (left to right seen from the
    street), v from the front wall (0) to the back; local directions front, back, left, right."""

    def __init__(self, lot):
        self.face = lot.face
        self.back = OPP[lot.face]
        self.right = CW[self.back]
        self.left = CCW[self.back]
        bx, bz = DIRS[self.back]
        rx, rz = DIRS[self.right]
        ox = lot.x0 if (rx + bx) > 0 else lot.x1
        oz = lot.z0 if (rz + bz) > 0 else lot.z1
        self.o = (ox, oz)
        self.W = (abs(lot.x1 - lot.x0) + 1) if self.right in ("east", "west") else (abs(lot.z1 - lot.z0) + 1)
        self.D = (abs(lot.z1 - lot.z0) + 1) if self.back in ("north", "south") else (abs(lot.x1 - lot.x0) + 1)

    def at(self, u, v):
        bx, bz = DIRS[self.back]
        rx, rz = DIRS[self.right]
        return self.o[0] + rx * u + bx * v, self.o[1] + rz * u + bz * v

    def d(self, local):
        return {"front": self.face, "back": self.back, "left": self.left, "right": self.right}[local]

    def axis(self, local):
        """Block axis (x or z) of a horizontal log running in this local direction."""
        return "x" if self.d(local) in ("east", "west") else "z"


class Hall:
    """Writes a building through its Frame."""

    def __init__(self, p, f, y):
        self.p, self.f, self.y = p, f, y

    def put(self, u, v, yy, st):
        x, z = self.f.at(u, v)
        self.p.set(x, yy, z, st)

    def get(self, u, v, yy):
        x, z = self.f.at(u, v)
        return self.p.get(x, yy, z)

    def mark(self, u, v, yy, m):
        x, z = self.f.at(u, v)
        self.p.mark(x, yy, z, m)

    def target(self, u, v, yy, label):
        x, z = self.f.at(u, v)
        self.p.target(x, yy, z, label)

    def shell(self, W, D, top, storeys, walls, accent, salt, beam="minecraft:dark_oak_log", ceiling=True):
        """Floor, walls with posts every four blocks, a beam at each storey, the inside cleared, the floors of the upper
        storeys (storeys: the floor height of each storey above the first)."""
        y = self.y
        for u in range(W):
            for v in range(D):
                edge = u in (0, W - 1) or v in (0, D - 1)
                self.put(u, v, y, pick(FOUND, u, y, v, salt) if edge else pick(PLANK_FLOOR, u, y, v, salt))
                for yy in range(y + 1, top + 1):
                    if not edge:
                        floor = yy in storeys or (ceiling and yy == top)
                        self.put(u, v, yy, ("minecraft:dark_oak_planks" if yy == top else pick(PLANK_FLOOR, u, yy, v, salt)) if floor else AIR)
                        continue
                    post = (u % 4 == 0 and v in (0, D - 1)) or (v % 4 == 0 and u in (0, W - 1)) or (u in (0, W - 1) and v in (0, D - 1))
                    if yy == y + 1:
                        st = pick(FOUND, u, yy, v, salt + 3)
                    elif post:
                        st = "minecraft:stripped_dark_oak_log[axis=y]"
                    elif yy in storeys or yy == top:
                        st = "%s[axis=%s]" % (beam, self.f.axis("right") if v in (0, D - 1) else self.f.axis("back"))
                    else:
                        st = accent if accent and (yy + u + v) % 7 == 0 else pick(walls, u, yy, v, salt + 7)
                    self.put(u, v, yy, st)

    def windows(self, W, D, levels, skip=()):
        """Windows on every side, two high, between the posts; open shutters outside."""
        for base in levels:
            for yy in (base + 2, base + 3):
                for u in range(2, W - 2, 4):
                    for (v, side) in ((0, "front"), (D - 1, "back")):
                        if (u, v) in skip or (u + 1, v) in skip:
                            continue
                        self.put(u, v, yy, "minecraft:glass_pane")
                        self.put(u + 1, v, yy, "minecraft:glass_pane")
                for v in range(2, D - 2, 4):
                    for u in (0, W - 1):
                        if (u, v) in skip:
                            continue
                        self.put(u, v, yy, "minecraft:glass_pane")
                        self.put(u, v + 1, yy, "minecraft:glass_pane")

    def flight(self, us, v0, dv, y0, rise, travel, rail=True):
        """A straight flight of stairs from floor y0 up to the floor y0 + rise: steps at v0, v0 + dv... in the columns
        us, climbing towards `travel` (a local direction). The floor above is opened over the steps you would hit your
        head on, a railing round the opening."""
        face = self.f.d(travel)
        opening = []
        for k in range(rise):
            v = v0 + dv * k
            for u in us:
                for yy in range(y0 + 1, y0 + 1 + k):
                    self.put(u, v, yy, "minecraft:spruce_planks")
                self.put(u, v, y0 + 1 + k, "minecraft:spruce_stairs[facing=%s,half=bottom]" % face)
                for yy in range(y0 + 2 + k, y0 + rise + 3):
                    if yy == y0 + rise and not (max(0, rise - 4) <= k <= rise - 2):
                        continue
                    self.put(u, v, yy, AIR)
                if max(0, rise - 4) <= k <= rise - 2:
                    opening.append((u, v))
        if not rail:
            return
        cells = set(opening)
        for (u, v) in opening:
            for (du, dvv) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = (u + du, v + dvv)
                if n in cells:
                    continue
                if n[1] == v0 + dv * (rise - 1) and n[0] in us:
                    continue                                   # the top step: the way off the stairs
                st = self.get(n[0], n[1], y0 + rise)
                if st != AIR and "stairs" not in st and self.get(n[0], n[1], y0 + rise + 1) == AIR:
                    self.put(n[0], n[1], y0 + rise + 1, "minecraft:dark_oak_fence")

    def table(self, u, v, y, sides, k, seats, sitters=()):
        """A table with a candle or a bottle, chairs on the given sides (local directions) looking at it."""
        self.put(u, v, y + 1, TABLE)
        self.put(u, v, y + 2, ON_TABLE[k % len(ON_TABLE)])
        opp = {"front": "back", "back": "front", "left": "right", "right": "left"}
        step = {"front": (0, -1), "back": (0, 1), "left": (-1, 0), "right": (1, 0)}
        for i, side in enumerate(sides):
            du, dv = step[side]
            cu, cv = u + du, v + dv
            if self.get(cu, cv, y + 1) != AIR:
                continue
            self.put(cu, cv, y + 1, CHAIR % self.f.d(opp[side]))
            self.mark(cu, cv, y + 1, "#resident[sit]" if (k * 4 + i) in sitters else "#seat")
            seats.append((cu, cv))

    def chandelier(self, u, v, top, drop=2, arms=((2, 0), (-2, 0), (0, 2), (0, -2))):
        """A wheel of lanterns hanging on a chain from the ceiling."""
        for k in range(drop):
            self.put(u, v, top - k, "minecraft:chain")
        c = top - drop
        self.put(u, v, c, "minecraft:lantern[hanging=true]")
        for (du, dv) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (du * 2, dv * 2) in arms:
                self.put(u + du, v + dv, c + 1, "minecraft:dark_oak_trapdoor[facing=%s,half=top,open=false]" % self.f.d("front"))
        for (du, dv) in arms:
            for yy in range(c + 1, top + 1):
                self.put(u + du, v + dv, yy, "minecraft:chain")
            self.put(u + du, v + dv, c, "minecraft:lantern[hanging=true]")

    def sconce(self, u, v, yy, side):
        """A light on the inside of the wall at side (a local direction): it looks away from that wall."""
        opp = {"front": "back", "back": "front", "left": "right", "right": "left"}
        d = self.f.d(opp[side])
        self.put(u, v, yy, SCONCE % (d, d))


def front_steps(p, L, door, y, face, half):
    """Stairs straight down from a great door to the ground below, as wide as the door."""
    fx, fz = DIRS[face]
    lx, lz = DIRS[LEFT[face]]
    level = y                                   # the block one stands on
    went_down = False
    for k in range(1, 14):
        cx, cz = door[0] + fx * k, door[1] + fz * k
        g = min(L.height(cx + lx * o, cz + lz * o) if L.is_land(cx + lx * o, cz + lz * o) else -1 for o in range(-half, half + 1))
        if g >= level:
            if went_down or k > 4:
                break
            continue                                 # the flat ground before the door
        went_down = True
        for o in range(-half, half + 1):
            x, z = cx + lx * o, cz + lz * o
            p.set(x, level, z, "minecraft:stone_brick_stairs[facing=%s,half=bottom]" % OPP[face])
            for yy in range(level + 1, level + 4):
                p.set(x, yy, z, AIR)
            underpin(p, x, level, z, pick(MASONRY, x, level, z, 5))
        level -= 1
    return level


def tavern(p, L):
    """Le Rhum Noir: three storeys of timber over a stone footing, a wide door on the market square. On the ground
    floor the long bar with its stools, the barman, barrels and racks of rum behind, tables and chairs, a fireplace;
    a staircase to the gaming room (card tables, a banquet table, the captain's chest), and another to the rooms
    under the roof (beds, sea chests, a map table)."""
    x0, z0, x1, z1, y = -48, -46, -32, -28, MARKET_Y
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            L.set_h(x, z, y)
    lot = Lot(x0, z0, x1, z1, y, "east")
    f = Frame(lot)
    b = Hall(p, f, y)
    W, D = f.W, f.D                       # 19 along the square, 17 deep
    fh = 5
    s2, s3 = y + fh, y + 2 * fh
    top = y + 3 * fh
    b.shell(W, D, top, (s2, s3), WALLS, "minecraft:mangrove_planks", 31)
    mid = W // 2
    b.windows(W, D, (y, s2, s3), skip={(mid - 1, 0), (mid, 0), (mid + 1, 0), (mid - 2, 0), (mid + 2, 0)})
    # the wide door, an awning and lanterns, the sign of the tavern (banners)
    for u in (mid - 1, mid, mid + 1):
        for yy in range(y + 1, y + 5):
            b.put(u, 0, yy, AIR)
    for u in range(mid - 2, mid + 3):
        b.put(u, 0, y + 5, "minecraft:dark_oak_log[axis=%s]" % f.axis("right"))
        b.put(u, -1, y + 5, AWNING % ("black", f.face, "black"))
    for u in (mid - 2, mid + 2):
        for yy in range(y + 1, y + 5):
            b.put(u, 0, yy, "minecraft:dark_oak_log[axis=y]")
        b.put(u, -1, y + 4, SCONCE % (f.face, f.face))
    p.doorways.append((f.at(mid, 0), y, f.face, 1))
    for u in (mid - 4, mid + 4):
        b.mark(u, -1, s2 + 2, "#banner_wall[%s]" % f.face)
    seats = []

    # ---- ground floor: the bar along the back
    bar_v = 11
    for u in range(2, 12):
        b.put(u, bar_v, y + 1, "minecraft:stripped_dark_oak_log[axis=%s]" % f.axis("right") if u % 3 else "minecraft:barrel[facing=%s]" % f.face)
        b.put(u, bar_v, y + 2, ON_BAR[u % len(ON_BAR)])
    for v in range(bar_v + 1, bar_v + 3):
        b.put(11, v, y + 1, "minecraft:stripped_dark_oak_log[axis=%s]" % f.axis("back"))
    for u in range(1, 12):
        b.put(u, D - 2, y + 1, RUM_BARREL % f.face if u % 2 else "minecraft:barrel[facing=%s]" % f.face)
        b.put(u, D - 2, y + 2, RUM_BARREL % f.face if u % 2 == 0 else "minecraft:barrel[facing=%s]" % f.face)
        b.put(u, D - 2, y + 3, "minecraft:spruce_slab[type=bottom]")
        if u % 3 == 1:
            b.put(u, D - 2, y + 4, JAR)
    b.mark(6, bar_v + 2, y + 1, "#trader[tavern]")
    for u in (3, 5, 7, 9):
        b.put(u, bar_v - 1, y + 1, STOOL % f.back)
        b.mark(u, bar_v - 1, y + 1, "#resident[sit]" if u in (5, 9) else "#seat")
        seats.append((u, bar_v - 1))
    for u in (3, 8):
        b.chandelier(u, 12, s2 - 1, 1)
    # tables and chairs
    for k, (u, v) in enumerate(((3, 3), (3, 7), (13, 3), (13, 7))):
        b.table(u, v, y, ("left", "right", "front", "back"), k, seats, sitters=(1, 6, 11))
    # the fireplace on the left wall
    for v in (5, 7):
        for yy in range(y + 1, y + 4):
            b.put(1, v, yy, "minecraft:bricks")
    for yy in (y + 3, y + 4):
        b.put(1, 6, yy, "minecraft:bricks")
    b.put(1, 6, y + 1, "minecraft:campfire[lit=true,signal_fire=false,facing=%s]" % f.right)
    b.put(1, 6, y + 2, AIR)
    b.mark(1, 2, y + 2, "#painting[sea_lord,%s]" % f.right)
    b.chandelier(7, 5, s2 - 1, 1)
    for (u, v, side) in ((1, 9, "left"), (W - 2, 2, "right"), (W - 2, 13, "right"), (1, 13, "left")):
        b.sconce(u, v, y + 3, side)
    b.mark(4, 1, y + 2, "#painting[jolly_roger,%s]" % f.back)
    # the stairs up the right wall, towards the back
    b.flight((W - 3, W - 2), 6, 1, y, fh, "back")
    b.target(mid, 3, y + 1, "the tavern's hall")
    b.mark(mid, 5, y + 1, "#resident")
    b.mark(9, 8, y + 1, "#resident")

    # ---- first floor: the gaming room
    for k, (u, v) in enumerate(((4, 4), (4, 9))):
        b.table(u, v, s2, ("left", "right", "front", "back"), k + 4, seats, sitters=(17,))
    # the banquet table down the middle: three tables in a row, benches on both sides
    for k, v in enumerate((11, 12, 13)):
        b.put(9, v, s2 + 1, TABLE)
        b.put(9, v, s2 + 2, ON_TABLE[(k + 1) % len(ON_TABLE)])
        for (du, face) in ((-1, f.right), (1, f.left)):
            b.put(9 + du, v, s2 + 1, BENCH % face)
            b.mark(9 + du, v, s2 + 1, "#seat")
            seats.append((9 + du, v))
    b.put(1, 14, s2 + 1, "minecraft:chest[facing=%s]" % f.right)
    b.mark(1, 14, s2 + 1, "#loot[supplies]")
    b.put(1, 13, s2 + 1, "minecraft:barrel[facing=up]")
    b.put(1, 13, s2 + 2, DOUBLOONS % 3)
    b.put(2, 14, s2 + 1, "minecraft:barrel[facing=up]")
    b.chandelier(4, 6, s3 - 1, 1)
    b.chandelier(9, 12, s3 - 1, 1)
    for (u, v, side) in ((1, 3, "left"), (W - 2, 12, "right"), (10, D - 2, "back"), (12, 1, "front")):
        b.sconce(u, v, s2 + 3, side)
    b.mark(6, D - 2, s2 + 2, "#painting[treasure_map,%s]" % f.face)
    b.mark(14, D - 2, s2 + 2, "#painting[broadside,%s]" % f.face)
    # the stairs up the left wall, towards the front
    b.flight((1, 2), 10, -1, s2, fh, "front")
    b.target(9, 7, s2 + 1, "the tavern's gaming room")
    b.mark(7, 7, s2 + 1, "#resident")

    # ---- second floor: the rooms (left: the crew's quarters with the map table; right: two cabins)
    for yy in range(s3 + 1, top):
        for v in range(1, D - 1):
            if v != 6:
                b.put(9, v, yy, pick(WALLS, 9, yy, v, 5))
        for u in range(10, W - 1):
            if u != 12:
                b.put(u, 8, yy, pick(WALLS, u, yy, 8, 6))
    b.put(9, 6, s3 + 1, "minecraft:dark_oak_door[facing=%s,half=lower,hinge=left,open=false]" % f.right)
    b.put(9, 6, s3 + 2, "minecraft:dark_oak_door[facing=%s,half=upper,hinge=left,open=false]" % f.right)
    b.put(12, 8, s3 + 1, "minecraft:dark_oak_door[facing=%s,half=lower,hinge=left,open=false]" % f.back)
    b.put(12, 8, s3 + 2, "minecraft:dark_oak_door[facing=%s,half=upper,hinge=left,open=false]" % f.back)
    for (bu, bv, face) in ((14, 2, f.right), (14, 13, f.right), (4, 2, f.right), (4, 14, f.right)):
        b.put(bu, bv, s3 + 1, HAMMOCK % (face, "foot", face, "foot"))
        b.put(bu + 1, bv, s3 + 1, HAMMOCK % (face, "head", face, "head"))
    for (cu, cv, face) in ((W - 2, 5, f.left), (W - 2, 10, f.left), (7, 1, f.back)):
        b.put(cu, cv, s3 + 1, "minecraft:chest[facing=%s]" % face)
        b.mark(cu, cv, s3 + 1, "#loot[supplies]")
    b.put(5, 11, s3 + 1, TABLE)
    b.put(5, 11, s3 + 2, GLOBE % (f.back, f.back))
    b.put(6, 11, s3 + 1, TABLE)
    b.put(6, 11, s3 + 2, "minecraft:candle[candles=3,lit=true]")
    b.put(5, 10, s3 + 1, CHAIR % f.back)
    b.mark(5, 10, s3 + 1, "#seat")
    seats.append((5, 10))
    b.put(W - 2, 3, s3 + 1, "minecraft:barrel[facing=up]")
    b.put(W - 2, 12, s3 + 1, "minecraft:barrel[facing=up]")
    for (u, v) in ((5, 5), (13, 4), (13, 12)):
        b.put(u, v, top - 1, "minecraft:lantern[hanging=true]")
    b.target(5, 8, s3 + 1, "the tavern's top floor")
    b.target(13, 4, s3 + 1, "a cabin of the tavern")
    b.target(13, 12, s3 + 1, "a cabin of the tavern")
    # the roof, along the square
    xs = [f.at(u, v)[0] for u in (0, W - 1) for v in (0, D - 1)]
    zs = [f.at(u, v)[1] for u in (0, W - 1) for v in (0, D - 1)]
    mf.gable(p, min(xs), max(xs), min(zs), max(zs), top + 1, "minecraft:dark_oak_stairs", "minecraft:dark_oak_slab[type=bottom]",
             "minecraft:dark_oak_planks", along="x" if f.axis("right") == "x" else "z")
    reserve(L, x0, z0, x1, z1)
    p.lots.append(lot)
    return lot


def cabaret(p, L):
    """La Sirène Ivre, the cabaret: a great hall under a red timber front. At the back the stage with its curtains and
    footlights, the grand piano, a fiddler and a lute player; tables and chairs, the bar on the right with its
    stools and its barman; a staircase up the left wall to the gallery, where the singers and dancers have their
    three rooms."""
    W, Dd = 23, 17
    best = None
    y = 4
    for face in ("north", "south", "east", "west"):
        w_, d_ = (W, Dd) if face in ("north", "south") else (Dd, W)
        fx, fz = DIRS[face]
        for x0 in range(-N + 8, N - 8 - w_):
            for z0 in range(-N + 8, N - 8 - d_):
                x1, z1 = x0 + w_ - 1, z0 + d_ - 1
                dx_, dz_ = door_cell(x0, z0, x1, z1, face)
                if (LAG_C[0] - dx_) * fx + (LAG_C[1] - dz_) * fz <= 0:
                    continue
                if not all(L.is_land(dx_ + fx * k + o * fz, dz_ + fz * k + o * fx) and L.height(dx_ + fx * k + o * fz, dz_ + fz * k + o * fx) == y
                           and (dx_ + fx * k + o * fz, dz_ + fz * k + o * fx) not in L.reserved for k in (1, 2) for o in (-1, 0, 1)):
                    continue
                cut = 0
                ok = True
                for x in range(x0, x1 + 1):
                    for z in range(z0, z1 + 1):
                        if not L.is_land(x, z) or (x, z) in L.road or (x, z) in L.reserved or not y <= L.height(x, z) <= y + 6:
                            ok = False
                            break
                        cut += L.height(x, z) - y
                    if not ok:
                        break
                if not ok:
                    continue
                score = cut + 4 * int(L.dlag[L.idx(dx_, dz_)])
                if best is None or score < best[0]:
                    best = (score, Lot(x0, z0, x1, z1, y, face))
    if best is None:
        print("no room for the cabaret")
        return None
    lot = best[1]
    for x in range(lot.x0, lot.x1 + 1):
        for z in range(lot.z0, lot.z1 + 1):
            for yy in range(y + 1, L.height(x, z) + 1):
                p.set(x, yy, z, AIR)
            L.set_h(x, z, y)
            L.mat[(x, z)] = "street"
    print("cabaret at", lot.x0, lot.z0, lot.x1, lot.z1, lot.face, "cut", best[0])
    f = Frame(lot)
    b = Hall(p, f, y)
    H = 11
    top = y + H
    gal = y + 6                                   # the gallery's floor
    reserve(L, lot.x0 - 1, lot.z0 - 1, lot.x1 + 1, lot.z1 + 1, 0)
    red = [("minecraft:mangrove_planks", 55), ("minecraft:crimson_planks", 25), ("minecraft:stripped_mangrove_log[axis=y]", 20)]
    b.shell(W, Dd, top, (), red, "minecraft:crimson_planks", 41)
    mid = W // 2
    # windows: the hall's (low) and the rooms' (on the front, high)
    for yy in (y + 2, y + 3, gal + 2, gal + 3):
        for v in range(3, Dd - 2, 4):
            for u in (0, W - 1):
                b.put(u, v, yy, "minecraft:glass_pane")
                b.put(u, v + 1, yy, "minecraft:glass_pane")
    for u in (2, 3, 17, 18, 19):
        for yy in (gal + 2, gal + 3):
            b.put(u, 0, yy, "minecraft:glass_pane")
    for u in (10, 11, 12):
        for yy in (gal + 2, gal + 3):
            b.put(u, 0, yy, "minecraft:glass_pane")
    # the floor of the hall: dark boards; the door, an awning, lanterns, banners, a balcony rail under the high windows
    for u in range(1, W - 1):
        for v in range(1, Dd - 1):
            b.put(u, v, y, "minecraft:dark_oak_planks" if (u + v) % 2 else "minecraft:spruce_planks")
    for u in (mid - 1, mid, mid + 1):
        for yy in range(y + 1, y + 5):
            b.put(u, 0, yy, AIR)
    for u in (mid - 2, mid + 2):
        for yy in range(y + 1, y + 6):
            b.put(u, 0, yy, "minecraft:dark_oak_log[axis=y]")
    for u in range(mid - 2, mid + 3):
        b.put(u, 0, y + 5, "minecraft:dark_oak_log[axis=%s]" % f.axis("right"))
        b.put(u, -1, y + 6, AWNING % ("red", f.face, "red"))
    for u in (mid - 3, mid + 3):
        b.put(u, -1, y + 4, SCONCE % (f.face, f.face))
        b.mark(u, -1, y + 8, "#banner_wall[%s]" % f.face)
    p.doorways.append((f.at(mid, 0), y, f.face, 1))
    # the roof
    xs = [f.at(u, v)[0] for u in (0, W - 1) for v in (0, Dd - 1)]
    zs = [f.at(u, v)[1] for u in (0, W - 1) for v in (0, Dd - 1)]
    mf.gable(p, min(xs), max(xs), min(zs), max(zs), top + 1, "minecraft:dark_oak_stairs", "minecraft:dark_oak_slab[type=bottom]",
             "minecraft:dark_oak_planks", along="x" if f.axis("right") == "x" else "z")
    seats = []

    # ---- the stage at the back: one block up, steps in the middle, footlights, curtains
    s0, s1 = 11, Dd - 2
    for u in range(4, 19):
        for v in range(s0, s1 + 1):
            b.put(u, v, y + 1, "minecraft:spruce_planks" if v > s0 else "minecraft:stripped_dark_oak_log[axis=%s]" % f.axis("right"))
        if mid - 1 <= u <= mid + 1:
            b.put(u, s0 - 1, y + 1, "minecraft:dark_oak_stairs[facing=%s,half=bottom]" % f.back)
        elif u % 3 == 0:
            b.put(u, s0, y + 2, "minecraft:candle[candles=3,lit=true]")
    for u in range(4, 19):
        for yy in range(y + 2, top):
            b.put(u, s1, yy, "minecraft:red_wool")
        b.put(u, s1, top - 1, "minecraft:yellow_wool")
        b.put(u, s0, top - 1, "minecraft:red_wool" if u % 2 else "minecraft:yellow_wool")
    for u in (4, 18):
        for v in range(s0, s1):
            for yy in range(y + 7, top):
                b.put(u, v, yy, "minecraft:red_wool")
    # the grand piano on the left of the stage, its tail to the left; the pianist on his bench
    pf = f.d("left")
    for k in range(4):
        uu = 6 - (k >> 1)
        vv = 12 + (k & 1)
        b.put(uu, vv, y + 2, "thieves_tides:piano[facing=%s,part=%d]" % (pf, k))
    b.put(7, 12, y + 2, BENCH % pf)
    b.mark(7, 12, y + 2, "#musician[piano,%s]" % pf)
    b.mark(11, 13, y + 2, "#musician[fiddle,%s]" % f.face)
    b.mark(14, 13, y + 2, "#musician[lute,%s]" % f.face)
    b.target(mid, 12, y + 2, "the cabaret's stage")

    # ---- the bar on the right: counter, stools, the barman, barrels and racks behind
    for v in range(2, 9):
        b.put(17, v, y + 1, "minecraft:stripped_dark_oak_log[axis=%s]" % f.axis("back") if v % 3 else "minecraft:barrel[facing=%s]" % f.left)
        b.put(17, v, y + 2, ON_BAR[v % len(ON_BAR)])
        b.put(W - 2, v, y + 1, RUM_BARREL % f.left if v % 2 else "minecraft:barrel[facing=%s]" % f.left)
        b.put(W - 2, v, y + 2, RUM_BARREL % f.left if v % 2 == 0 else "minecraft:barrel[facing=%s]" % f.left)
        b.put(W - 2, v, y + 3, "minecraft:spruce_slab[type=bottom]")
        if v % 2:
            b.put(W - 2, v, y + 4, JAR)
    for v in (3, 5, 7):
        b.put(16, v, y + 1, STOOL % f.right)
        b.mark(16, v, y + 1, "#resident[sit]" if v == 5 else "#seat")
        seats.append((16, v))
    b.mark(19, 5, y + 1, "#trader[tavern]")
    # tables and chairs in the hall
    for k, (u, v) in enumerate(((5, 3), (5, 7), (8, 5), (13, 3), (13, 7))):
        b.table(u, v, y, ("left", "right", "front", "back"), k, seats, sitters=(2, 9, 13, 18))
    # under the gallery and over the hall: chandeliers, sconces, paintings
    b.chandelier(mid, 10, top - 1, 2, arms=((2, 0), (-2, 0)))
    b.chandelier(mid - 6, 10, top - 1, 2, arms=((2, 0),))
    b.chandelier(mid + 6, 10, top - 1, 2, arms=((-2, 0),))
    for (u, v) in ((5, 5), (13, 5), (19, 4)):
        b.put(u, v, gal - 1, "minecraft:lantern[hanging=true]")
    for (u, v, side) in ((1, 6, "left"), (W - 2, 9, "right"), (1, 3, "left")):
        b.sconce(u, v, y + 3, side)
    b.mark(W - 2, 12, y + 3, "#painting[skull_cove,%s]" % f.left)
    b.mark(5, 1, y + 3, "#painting[jolly_roger,%s]" % f.back)

    # ---- the gallery: three rooms over the front, a corridor along them, a rail over the hall
    for u in range(1, W - 1):
        for v in range(1, 9):
            b.put(u, v, gal, "minecraft:spruce_planks")
        b.put(u, 8, gal + 1, "minecraft:dark_oak_fence") if u > 2 else None
    for yy in range(gal + 1, top):
        for u in range(1, W - 1):
            b.put(u, 5, yy, pick(red, u, yy, 5, 9))
        for v in range(1, 5):
            b.put(7, v, yy, pick(red, 7, yy, v, 9))
            b.put(15, v, yy, pick(red, 15, yy, v, 9))
    rooms = ((4, 1, 6), (11, 8, 14), (18, 16, 21))        # (door, first, last) along u
    for k, (du, ua, ub) in enumerate(rooms):
        b.put(du, 5, gal + 1, "minecraft:dark_oak_door[facing=%s,half=lower,hinge=left,open=false]" % f.back)
        b.put(du, 5, gal + 2, "minecraft:dark_oak_door[facing=%s,half=upper,hinge=left,open=false]" % f.back)
        b.sconce(du - 1, 6, gal + 3, "front") if du - 1 > 0 else None
        cu = (ua + ub) // 2
        # inside: a rug, two chairs for the guest, the performer's place under a lantern, curtains, a candle
        for u in range(ua, ub + 1):
            for v in range(1, 5):
                b.put(u, v, gal + 1, "minecraft:red_carpet" if (u + v) % 5 else "minecraft:yellow_carpet")
        b.put(cu, 2, gal + 1, AIR)
        b.mark(cu, 2, gal + 1, "#artist_room[%d,%s]" % (k, f.d("back")))
        b.put(ua, 4, gal + 1, CHAIR % f.face)          # the guests' chairs (behind a door: not for the night's drinkers)
        b.put(ub, 4, gal + 1, CHAIR % f.face)
        b.put(cu, 2, top - 1, "minecraft:lantern[hanging=true]")
        b.put(ua, 1, gal + 1, "minecraft:potted_azalea_bush")
        b.put(ub, 1, gal + 1, "minecraft:barrel[facing=up]")
        b.put(ub, 1, gal + 2, "minecraft:candle[candles=3,lit=true]")
        b.target(cu, 3, gal + 1, "room %d of the cabaret" % k)
    for u in (3, 9, 13, 19):
        b.put(u, 7, top - 1, "minecraft:lantern[hanging=true]")
    # the stairs up the left wall, from the stage's side to the gallery
    b.flight((1, 2), 14, -1, y, 6, "front", rail=False)
    b.target(10, 7, gal + 1, "the cabaret's gallery")
    # the artists wait in the hall; the way up to each room, step by step (so they never lose it)
    for (u, v, kind) in ((3, 9, "singer"), (10, 9, "dancer"), (15, 9, "singer"), (19, 10, "dancer")):
        b.mark(u, v, y + 1, "#artist[%s]" % kind)
    for i, (u, v, yy) in enumerate(((3, 15, y + 1), (2, 13, y + 3), (2, 10, y + 6), (2, 7, gal + 1))):
        b.mark(u, v, yy, "#artist_path[%d]" % i)                 # the foot of the stairs, up them, the gallery
    for k, (du, ua, ub) in enumerate(rooms):
        b.mark(du, 6, gal + 1, "#artist_door[%d,0]" % k)          # before the room's door, then inside
        b.mark(du, 4, gal + 1, "#artist_door[%d,1]" % k)
    p.lots.append(lot)
    front_steps(p, L, f.at(mid, 0), y, f.face, 1)
    b.mark(9, 9, y + 1, "#resident")
    return lot


# ------------------------------------------------------------------ Copix's lair

def lair(p, L):
    """The lair: a black fortress-hall on the plateau, gate 5 wide and 7 high, the great hall 10 high with Copix's throne,
    the vault behind it, two gun towers over the bay."""
    y = LAIR_Y
    x0, z0, x1, z1 = -20, -90, 20, -66
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            p.set(x, y, z, pick(LAIR, x, y, z) if edge else ("minecraft:polished_blackstone_bricks" if (x + z) % 2 else "minecraft:deepslate_tiles"))
            for yy in range(y + 1, y + 12):
                if edge:
                    p.set(x, yy, z, pick(LAIR, x, yy, z, 4))
                else:
                    p.set(x, yy, z, AIR)
            p.set(x, y + 12, z, pick(LAIR, x, y + 12, z, 5))
    # buttresses and slit windows
    for x in range(x0 + 4, x1 - 3, 6):
        for z in (z0 - 1, z1 + 1):
            if z == z1 + 1 and abs(x) <= 10:
                continue
            for yy in range(y + 1, y + 10):
                p.set(x, yy, z, pick(LAIR, x, yy, z, 6))
        for z in (z0, z1):
            for yy in (y + 6, y + 7, y + 8):
                if x + 3 < x1:
                    p.set(x + 3, yy, z, "minecraft:iron_bars")
    # the great gate (south): 5 wide, 7 high, an arch, banners
    for x in range(-2, 3):
        for yy in range(y + 1, y + 8):
            p.set(x, yy, z1, AIR)
    for x in (-3, 3):
        for yy in range(y + 1, y + 9):
            p.set(x, yy, z1 + 1, "minecraft:polished_blackstone_bricks")
    for x in range(-3, 4):
        p.set(x, y + 8, z1 + 1, "minecraft:polished_blackstone_brick_stairs[facing=north,half=top]" if abs(x) < 3 else "minecraft:chiseled_polished_blackstone")
    p.set(0, y + 9, z1 + 1, "minecraft:skeleton_skull[rotation=8]" if False else "minecraft:chiseled_polished_blackstone")
    p.set(0, y + 10, z1 + 1, "minecraft:wither_skeleton_skull[rotation=0]")
    p.mark(-5, y + 7, z1 + 1, "#banner_wall[south]")
    p.mark(5, y + 7, z1 + 1, "#banner_wall[south]")
    # inside: pillars, a red carpet to the throne, chandeliers, tables
    for z in range(z1 - 3, z0 + 3, -5):
        for x in (-11, 11):
            for yy in range(y + 1, y + 12):
                p.set(x, yy, z, "minecraft:dark_oak_log[axis=y]")
            p.set(x + (1 if x < 0 else -1), y + 5, z, "minecraft:wall_torch[facing=%s]" % ("east" if x < 0 else "west"))
    for z in range(z0 + 4, z1):
        for x in (-1, 0, 1):
            p.set(x, y + 1, z, "minecraft:red_carpet")
    for (cx, cz) in ((0, -72), (0, -80), (-6, -76), (6, -76)):
        for yy in range(y + 8, y + 12):
            p.set(cx, yy, cz, "minecraft:chain")
        p.set(cx, y + 7, cz, HANG)
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p.set(cx + dx, y + 8, cz + dz, "minecraft:lantern[hanging=true]") if False else None
    for (tx, z_a, z_b) in ((-7, -84, -70), (7, -84, -70)):
        for z in range(z_a, z_b + 1):
            p.set(tx, y + 1, z, TABLE)
            p.set(tx, y + 2, z, (CANDLE if z % 3 == 0 else JAR if z % 3 == 1 else AIR) if z % 2 else AIR)
            if z % 2:
                for (sx, face) in ((tx - 1, "east"), (tx + 1, "west")):
                    p.set(sx, y + 1, z, CHAIR % face)
                    p.mark(sx, y + 1, z, "#resident[sit]" if z % 6 == 1 else "#seat")
    # the east aisle: his own bar in the back corner, a piano further down (the hall has its music at night too)
    for z in range(z0 + 2, z0 + 9):
        p.set(15, y + 1, z, "minecraft:stripped_dark_oak_log[axis=z]" if z % 3 else "minecraft:barrel[facing=west]")
        p.set(15, y + 2, z, ON_BAR[z % len(ON_BAR)])
        p.set(x1 - 1, y + 1, z, RUM_BARREL % "west" if z % 2 else "minecraft:barrel[facing=west]")
        p.set(x1 - 1, y + 2, z, RUM_BARREL % "west" if z % 2 == 0 else "minecraft:barrel[facing=west]")
        p.set(x1 - 1, y + 3, z, "minecraft:spruce_slab[type=bottom]")
        if z % 2:
            p.set(x1 - 1, y + 4, z, JAR)
    for x in range(15, x1):
        p.set(x, y + 1, z0 + 9, "minecraft:stripped_dark_oak_log[axis=x]")
        p.set(x, y + 2, z0 + 9, ON_BAR[(x + 3) % len(ON_BAR)])
    for z in (z0 + 3, z0 + 5, z0 + 7):
        p.set(14, y + 1, z, STOOL % "east")
        p.mark(14, y + 1, z, "#resident[sit]" if z == z0 + 5 else "#seat")
    p.mark(17, y + 1, z0 + 4, "#trader[tavern]")            # two barmen behind his bar
    p.mark(17, y + 1, z0 + 7, "#trader[tavern]")
    for k in range(4):
        px_, pz_ = 15 + (k >> 1), -74 + (k & 1)
        p.set(px_, y + 1, pz_, "thieves_tides:piano[facing=east,part=%d]" % k)
    p.set(14, y + 1, -74, BENCH % "east")
    p.mark(14, y + 1, -74, "#musician[piano,east]")
    # the west aisle: the cell, behind bars, where a Navy officer and his commando wait for Copix's pleasure
    cx0, cz0, cx1, cz1 = x0 + 1, z0 + 1, x0 + 6, z0 + 7          # walls on x = cx1 and z = cz1
    for x in range(cx0, cx1 + 1):
        for z in range(cz0, cz1 + 1):
            front = x == cx1 or z == cz1
            if not front:
                p.set(x, y, z, "minecraft:cobblestone" if (x * 7 + z * 3) % 5 else "minecraft:mossy_cobblestone")
                p.set(x, y + 4, z, "minecraft:polished_blackstone_brick_slab[type=bottom]")
                continue
            corner = (x == cx1 and z in (cz0, cz1)) or (z == cz1 and x == cx0)
            for yy in range(y + 1, y + 4):
                p.set(x, yy, z, "minecraft:polished_blackstone_bricks" if corner else "minecraft:iron_bars")
            p.set(x, y + 4, z, "minecraft:polished_blackstone_bricks")
    dz_ = cz0 + 3                                                   # the iron door, no handle on either side
    p.set(cx1, y + 1, dz_, "minecraft:iron_door[facing=west,half=lower,hinge=left,open=false]")
    p.set(cx1, y + 2, dz_, "minecraft:iron_door[facing=west,half=upper,hinge=left,open=false]")
    p.set(cx1, y + 3, dz_, "minecraft:polished_blackstone_bricks")
    p.set(cx0, y + 1, cz0, "minecraft:hay_block[axis=y]")
    p.set(cx0 + 1, y + 1, cz0, "minecraft:hay_block[axis=x]")
    p.set(cx0, y + 1, cz1 - 1, "minecraft:cauldron")
    p.set(cx1 - 1, y + 3, cz0, "minecraft:cobweb")
    p.set(cx0 + 2, y + 3, cz0 + 2, "minecraft:chain")
    p.set(cx0 + 2, y + 2, cz0 + 2, "minecraft:chain")
    for (mx, mz, who) in ((cx0 + 2, cz0 + 1, "officer"), (cx0 + 1, cz0 + 3, "swordsman"), (cx0 + 3, cz0 + 4, "marine"), (cx0 + 4, cz0 + 2, "swordsman")):
        p.mark(mx, y + 1, mz, "#prisoner[%s]" % who)
    # his guard: two swords and two pistols, always at his side
    for (gx, gz, kind) in ((-3, z0 + 7, "blade"), (3, z0 + 7, "blade"), (-6, z0 + 6, "gunner"), (6, z0 + 6, "gunner")):
        p.mark(gx, y + 1, gz, "#guard[%s]" % kind)
    # the dais and the throne (north), heaps of doubloons
    for x in range(-5, 6):
        for z in range(z0 + 1, z0 + 5):
            p.set(x, y + 1, z, "minecraft:polished_blackstone_bricks")
        p.set(x, y + 1, z0 + 5, "minecraft:polished_blackstone_brick_stairs[facing=north,half=bottom]")
    p.set(0, y + 2, z0 + 2, "thieves_tides:copix_throne[facing=south]")      # he sits facing his hall
    p.set(-2, y + 2, z0 + 2, "minecraft:gold_block")
    p.set(2, y + 2, z0 + 2, "minecraft:gold_block")
    p.set(0, y + 2, z0 + 1, "minecraft:gold_block")
    p.set(0, y + 3, z0 + 1, "minecraft:gold_block")
    p.set(0, y + 4, z0 + 1, "minecraft:wither_skeleton_skull[rotation=8]" if False else "minecraft:skeleton_skull[rotation=0]")
    for (gx, gz, n) in ((-4, z0 + 1, 8), (-3, z0 + 1, 6), (-4, z0 + 2, 4), (3, z0 + 1, 7), (4, z0 + 1, 8), (4, z0 + 2, 3), (-2, z0 + 1, 3), (2, z0 + 1, 2)):
        p.set(gx, y + 2, gz, DOUBLOONS % n)
    p.mark(0, y + 1, z0 + 7, "#copix")
    p.target(0, y + 1, z0 + 8, "Copix's great hall")
    p.mark(-3, y + 5, z0 + 1, "#painting[copix_portrait,south]")
    p.mark(-14, y + 4, z1 - 1, "#painting[jolly_roger,north]")
    p.mark(14, y + 4, z1 - 1, "#painting[skull_cove,north]")
    p.mark(-19, y + 4, -78, "#painting[sea_lord,east]")
    for k in range(6):
        p.mark(-9 + (k % 2) * 18, y + 1, -70 - k * 3, "#resident" if k % 3 else "#resident_gunner")
    # banners along the hall
    for z in range(z1 - 4, z0 + 4, -6):
        p.mark(x0 + 1, y + 8, z, "#banner_wall[east]")
        p.mark(x1 - 1, y + 8, z, "#banner_wall[west]")
    # the great roof, the keep over it with the black flag, the gate's turrets and the skull over the gate
    mf.gable(p, x0, x1, z0, z1, y + 13, "minecraft:deepslate_tile_stairs", "minecraft:deepslate_tile_slab[type=bottom]", "minecraft:deepslate_tiles", along="x")
    keep(p, -5, -86, 5, -76, y + 13, y + 34)
    for tx in (-6, 6):
        turret(p, tx, z1 + 1, y, 3, 18)
    skull_relief(p, 0, y + 11, z1 + 2)
    # the vault behind the throne: doubloons, chests
    vx0, vx1, vz0, vz1 = -6, 6, z0 - 7, z0
    for x in range(vx0, vx1 + 1):
        for z in range(vz0, vz1 + 1):
            edge = x in (vx0, vx1) or z == vz0
            p.set(x, y, z, pick(LAIR, x, y, z, 8))
            for yy in range(y + 1, y + 6):
                p.set(x, yy, z, pick(LAIR, x, yy, z, 9) if edge else (AIR if z != z0 else p.get(x, yy, z)))
            p.set(x, y + 6, z, pick(LAIR, x, y + 6, z, 10))
    for x in (-1, 0, 1):
        for yy in (y + 1, y + 2, y + 3):
            p.set(x, yy, z0, AIR)                  # three high: the hall's floor is a step above the vault's
        p.set(x, y + 4, z0, "minecraft:iron_bars")
    # the throne stands in front of the vault's door: a way round it
    for (cx, cz) in ((vx0 + 1, vz0 + 1), (vx1 - 1, vz0 + 1), (vx0 + 1, vz0 + 3), (vx1 - 1, vz0 + 3)):
        p.set(cx, y + 1, cz, "minecraft:chest[facing=%s]" % ("east" if cx < 0 else "west"))
        p.mark(cx, y + 1, cz, "#loot[vault]")
    for x in range(vx0 + 2, vx1 - 1):
        for z in range(vz0 + 1, vz0 + 4):
            n = 1 + int(h(x, y, z, 77) * 7)
            if (x, z) not in ((0, vz0 + 3),):
                p.set(x, y + 1, z, DOUBLOONS % n)
    p.set(0, y + 5, vz0 + 3, HANG)
    p.target(0, y + 1, vz0 + 5, "the vault")
    # gun towers on the corners of the courtyard
    for tx in (-28, 28):
        tower(p, tx, -68, y, 4, 12)
    # cannons along the plateau's edge over the bay
    for x in range(-24, 25, 8):
        if abs(x) < 6:
            continue
        p.set(x, y + 1, -61, mf.CANNON + "[facing=south,part=head]") if False else None
    reserve(L, LAIR_BOX[0], LAIR_BOX[1], LAIR_BOX[2], LAIR_BOX[3], 0)


def keep(p, x0, z0, x1, z1, y0, y1):
    """The keep rising out of the roof: walls of black stone, arrow slits glowing blue, battlements, the flag."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            for y in range(y0, y1 + 1):
                if edge:
                    slit = (y - y0) % 6 == 3 and (x == (x0 + x1) // 2 or z == (z0 + z1) // 2)
                    p.set(x, y, z, "minecraft:soul_lantern[hanging=false]" if slit and y > y0 + 12 else pick(LAIR, x, y, z, 14))
                elif y == y1:
                    p.set(x, y, z, pick(LAIR, x, y, z, 15))
                else:
                    p.set(x, y, z, "minecraft:deepslate_tiles")
            if edge and (x + z) % 2 == 0:
                p.set(x, y1 + 1, z, "minecraft:polished_blackstone_brick_wall")
    # corner bartizans
    for (cx, cz) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        for y in range(y1 - 3, y1 + 3):
            p.set(cx, y, cz, "minecraft:polished_blackstone_bricks")
        p.set(cx, y1 + 3, cz, "minecraft:soul_lantern[hanging=false]")
    # the flag of the Brethren: black, a white skull, on a pole
    mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
    for y in range(y1 + 1, y1 + 14):
        p.set(mx, y, mz, "minecraft:dark_oak_fence")
    flag = ["BBBBBBBBB", "BBBWWWBBB", "BBWBWBWBB", "BBBWWWBBB", "BBBWBWBBB", "BWBBBBBWB", "BBWWBWWBB"]
    for r_, row in enumerate(flag):
        for c, ch in enumerate(row):
            p.set(mx + 1 + c, y1 + 13 - r_, mz, "minecraft:white_wool" if ch == "W" else "minecraft:black_wool")
    p.set(mx, y1 + 14, mz, "minecraft:gold_block")


def turret(p, cx, cz, y, r, hgt):
    """A solid round turret flanking the gate: black stone, a crown of battlements, a fire on top."""
    for x in range(cx - r, cx + r + 1):
        for z in range(cz - r, cz + r + 1):
            d = math.hypot(x - cx, z - cz)
            if d > r + 0.4:
                continue
            for yy in range(y + 1, y + hgt + 1):
                p.set(x, yy, z, pick(LAIR, x, yy, z, 16))
            if d > r - 0.8 and (x + z) % 2 == 0:
                p.set(x, y + hgt + 1, z, "minecraft:polished_blackstone_brick_wall")
    p.set(cx, y + hgt + 1, cz, "minecraft:campfire[lit=true,signal_fire=false]")
    for yy in (y + 8, y + 13):
        p.set(cx, yy, cz + r + 1, "minecraft:soul_lantern[hanging=false]") if False else None
    p.mark(cx, y + hgt - 2, cz + r + 1, "#banner_wall[south]")


def skull_relief(p, cx, y0, z):
    """A great skull of bone carved over the gate."""
    rows = ["..BBBBB..", ".BBBBBBB.", "BBBBBBBBB", "BBEEBEEBB", "BBEEBEEBB", "BBBBNBBBB", ".BBBBBBB.", "..BTBTB..", "..TBTBT.."]
    for r_, row in enumerate(rows):
        for c, ch in enumerate(row):
            x, y = cx - 4 + c, y0 + len(rows) - 1 - r_
            if ch == ".":
                continue
            st = {"B": "minecraft:calcite", "E": "minecraft:blackstone", "N": "minecraft:blackstone", "T": "minecraft:bone_block[axis=y]"}[ch]
            p.set(x, y, z, st)
            if ch == "E" and c in (3, 6) and r_ == 3:
                p.set(x, y, z, "minecraft:shroomlight") if False else None


def tower(p, cx, cz, y, r, hgt):
    """A round gun tower: walls, a ladder, a crenellated top with cannons."""
    for x in range(cx - r, cx + r + 1):
        for z in range(cz - r, cz + r + 1):
            d = math.hypot(x - cx, z - cz)
            if d > r + 0.4:
                continue
            wall = d > r - 0.8
            for yy in range(y + 1, y + hgt + 1):
                p.set(x, yy, z, pick(LAIR, x, yy, z, 12) if wall else AIR)
            p.set(x, y + hgt + 1, z, pick(LAIR, x, y + hgt, z, 13))
            if wall and (x + z) % 2 == 0:
                p.set(x, y + hgt + 2, z, "minecraft:polished_blackstone_brick_wall")
    # door towards the courtyard and a ladder up
    for yy in (y + 1, y + 2):
        p.set(cx, yy, cz + r, AIR)
    for yy in range(y + 1, y + hgt + 2):
        p.set(cx, yy, cz - r + 1, "minecraft:ladder[facing=south]")
    p.set(cx, y + hgt + 1, cz - r + 1, "minecraft:ladder[facing=south]")
    p.set(cx, y + hgt + 2, cz - r + 1, AIR)
    for (dx, dz, f) in ((0, r - 1, "south"), (r - 1, 0, "east" if cx > 0 else "west")):
        if f == "west" and cx > 0 or f == "east" and cx < 0:
            continue
        gx, gz = cx + (dx if f != "west" else -dx), cz + dz
        p.set(gx, y + hgt + 2, gz, mf.CANNON + "[facing=%s,part=head]" % f)
        p.mark(gx, y + hgt + 2, gz, "#tortuga_gun")
        bx, bz = DIRS[OPP[f]]
        p.set(gx + bx, y + hgt + 2, gz + bz, mf.CANNON + "[facing=%s,part=foot]" % f)
        ox, oz = DIRS[f]
        p.set(gx + ox, y + hgt + 2, gz + oz, AIR)
    p.set(cx, y + hgt + 2, cz, BALLS % 3)
    p.mark(cx + 1, y + hgt + 2, cz, "#resident_gunner[watch]")
    p.target(cx - 1, y + hgt + 2, cz, "the top of the tower at %d" % cx)


# ------------------------------------------------------------------ the headlands

def skull_rock(p, L):
    """The Skull Rock on the west headland: a skull of bone-white rock 32 blocks high looking out to sea, fire in its
    eyes; its jaws open on a sea cave with a little dock and a hoard."""
    cx, cz = -32, 94
    rx, rz = 15, 13
    cy, ry = 15, 17
    for x in range(cx - rx - 1, cx + rx + 2):
        for z in range(cz - rz - 1, cz + rz + 2):
            for y in range(-4, cy + ry + 1):
                # a wide cranium, the face narrowing to the cheekbones and the jaw
                t = max(0.0, (cy - y) / ry)
                wx = rx * (1.0 - 0.32 * t)
                dx, dy, dz = (x - cx) / wx, (y - cy) / ry, (z - cz) / rz
                d = dx * dx + dy * dy * (1.0 if y > cy else 0.45) + dz * dz
                if d <= 1.0:
                    p.set(x, y, z, pick(SKULL, x, y, z))
    fz = cz + rz
    # the brow ridge over the eyes
    for x in range(cx - 12, cx + 13):
        for z in (fz - 1, fz):
            if p.get(x, 24, z - 1) != AIR:
                p.set(x, 24, z, pick(SKULL, x, 24, z, 2))
    # eye sockets (deep, a fire in each), the nose, the mouth opening into the cave
    for ex in (-7, 7):
        ey = 18
        for x in range(cx + ex - 5, cx + ex + 6):
            for y in range(ey - 5, ey + 6):
                if ((x - cx - ex) / 4.6) ** 2 + ((y - ey) / 4.2) ** 2 <= 1.0:
                    for z in range(fz - 6, fz + 3):
                        p.set(x, y, z, AIR)
                    p.set(x, y, fz - 7, "minecraft:blackstone")
        for (gx, gy_) in ((0, -1), (-1, 0), (1, 0), (0, 0), (0, 1)):
            p.set(cx + ex + gx, ey + gy_, fz - 7, "minecraft:magma_block" if (gx + gy_) % 2 else "minecraft:shroomlight")
        p.set(cx + ex, ey - 4, fz - 6, "minecraft:blackstone")
        p.set(cx + ex, ey - 3, fz - 6, "minecraft:soul_campfire[lit=true,signal_fire=false]")
    for y in range(10, 15):
        half = (15 - y) // 2 + 1
        for x in range(cx - half, cx + half + 1):
            for z in range(fz - 4, fz + 3):
                p.set(x, y, z, AIR)
            p.set(x, y, fz - 5, "minecraft:blackstone")
    # the mouth: from the water up to y 8, a row of teeth above and below; the cave behind it
    for x in range(cx - 8, cx + 9):
        for y in range(-3, 9):
            for z in range(cz - 6, fz + 3):
                d = ((x - cx) / 9.5) ** 2 + ((y - 2) / 7.5) ** 2 + ((z - cz - 1) / 10.0) ** 2
                if d <= 1.0 or (z >= fz - 2 and abs(x - cx) <= 7 and y <= 8):
                    p.set(x, y, z, WATER if y < 0 else AIR)
    for x in range(cx - 7, cx + 8):
        p.set(x, 9, fz - 1, "minecraft:bone_block[axis=y]")
        if x % 2 == 0:
            p.set(x, 8, fz - 1, "minecraft:bone_block[axis=y]")
            p.set(x, 7, fz - 1, "minecraft:pointed_dripstone[thickness=tip,vertical_direction=down]")
    # the lower jaw: a shelf of bone at the water's edge, its teeth standing up, gaps to walk through
    for x in range(cx - 9, cx + 10):
        for z in range(fz - 2, fz + 3):
            for y in range(-4, 1):
                p.set(x, y, z, pick(SKULL, x, y, z, 7))
            for y in (1, 2):
                p.set(x, y, z, AIR)
        if abs(x - cx) <= 7 and x % 2 == 0 and x != cx:
            p.set(x, 1, fz + 2, "minecraft:bone_block[axis=y]")
            p.set(x, 2, fz + 2, "minecraft:pointed_dripstone[thickness=tip,vertical_direction=up]")
    # cracks and moss on the old bone
    for k in range(40):
        x, y = cx - 12 + int(h(k, 1, 2, 3) * 25), 3 + int(h(k, 4, 5, 6) * 26)
        for z in range(cz, fz + 3):
            if p.get(x, y, z) != AIR and p.get(x, y, z + 1) == AIR:
                p.set(x, y, z, "minecraft:mossy_cobblestone" if k % 3 else "minecraft:moss_block")
                if p.get(x, y - 1, z + 1) == AIR and k % 2:
                    p.set(x, y - 1, z + 1, "minecraft:vine[south=true]")
                break
    # a ledge and dock inside, the hoard, lights
    for x in range(cx - 6, cx + 1):
        for z in range(cz - 4, cz + 1):
            p.set(x, 0, z, "minecraft:spruce_planks" if z > cz - 3 else pick(ROCK, x, 0, z))
            p.set(x, -1, z, "minecraft:spruce_log[axis=y]" if (x + z) % 3 == 0 else WATER)
    p.set(cx - 5, 1, cz - 4, "minecraft:chest[facing=south]")
    p.mark(cx - 5, 1, cz - 4, "#loot[hoard]")
    for (gx, gz, n) in ((cx - 4, cz - 4, 5), (cx - 3, cz - 4, 3), (cx - 6, cz - 3, 2)):
        p.set(gx, 1, gz, DOUBLOONS % n)
    corpse(p, cx - 2, 0, cz - 2, 4)
    p.set(cx - 1, 6, cz - 3, HANG)
    for yy in range(7, 9):
        p.set(cx - 1, yy, cz - 3, "minecraft:chain")
    p.target(cx - 3, 1, cz - 1, "the cave in the Skull's jaws")
    # a boardwalk on piles from the shore of the channel to the jaw
    jx = cx + 10
    for x in range(jx, jx + 24):
        if L.is_land(x, fz) and L.height(x, fz) >= 0:
            for y in range(1, L.height(x, fz) + 1):
                pass
            break
        p.set(x, 0, fz, "minecraft:spruce_planks")
        p.set(x, 0, fz + 1, "minecraft:spruce_planks")
        for y in (1, 2):
            p.set(x, y, fz, AIR)
            p.set(x, y, fz + 1, AIR)
        if x % 3 == 0:
            # the piles go right up under the deck
            for y in range(-8, 1):
                p.set(x, y, fz + 1, "minecraft:spruce_log[axis=y]")
            for y in range(-8, 0):
                p.set(x, y, fz, "minecraft:spruce_log[axis=y]")
            p.set(x, 1, fz + 1, "minecraft:spruce_fence")
            if x % 6 == 0:
                p.set(x, 2, fz + 1, LANTERN)
    for z in range(cz + 1, fz - 1):
        p.set(cx, 0, z, "minecraft:spruce_planks")
        if z % 3 == 0:
            p.set(cx, -1, z, "minecraft:spruce_log[axis=y]")
    reserve(L, cx - rx - 2, cz - rz - 2, cx + rx + 2, cz + rz + 2, 0)


LIGHT = (36, 96)


def force_land(L, cx, cz, r, y, mat="plaza", rim=3):
    """An islet of rock: land at height y within r of (cx, cz), falling to the sea over a rocky rim."""
    for x in range(cx - r - rim, cx + r + rim + 1):
        for z in range(cz - r - rim, cz + r + rim + 1):
            d = math.hypot(x - cx, z - cz)
            if d > r + rim:
                continue
            i, j = L.idx(x, z)
            if not (0 <= i < L.n and 0 <= j < L.n):
                continue
            if d <= r:
                hh, m = y, mat
            else:
                hh, m = max(0, int(y - (d - r) * (y + 1) / rim)), "wild"
                if L.land[i, j] and L.top[i, j] >= hh:
                    continue
            L.land[i, j] = True
            L.water[i, j] = False
            L.kind[i, j] = 2
            L.top[i, j] = hh
            L.mat[(x, z)] = m


def flatten_headland(L):
    cx, cz = LIGHT
    force_land(L, cx, cz, 10, 3)


def lighthouse(p, L):
    """The east headland: a striped lighthouse 30 blocks high on its islet of rock. Inside, a spiral stair round a
    stone core up to the gallery; on top a glass lantern room with its great light, a copper dome and a weathervane;
    a keeper's hut at its foot and a walled battery of guns looking out to sea."""
    cx, cz = LIGHT
    gy = L.height(cx, cz)
    hgt = 28
    # the plinth: an octagon of stone, 3 high, door on the north
    for x in range(cx - 6, cx + 7):
        for z in range(cz - 6, cz + 7):
            if abs(x - cx) + abs(z - cz) > 9:
                continue
            for y in range(gy + 1, gy + 4):
                p.set(x, y, z, pick(MASONRY, x, y, z, 21))
            p.set(x, gy + 4, z, "minecraft:polished_andesite")
            if abs(x - cx) + abs(z - cz) >= 8 and (x + z) % 2 == 0:
                p.set(x, gy + 5, z, "minecraft:stone_brick_wall")
    p.footings.append((cx - 6, cz - 6, cx + 6, cz + 6, gy + 1))
    # the tower: tapering, red and white bands, a band of stone at each storey
    top = gy + 4 + hgt
    for y in range(gy + 1, top + 1):
        r = 4.4 - 1.2 * (y - gy) / (top - gy)
        band = (y - gy) % 6 == 0
        for x in range(cx - 5, cx + 6):
            for z in range(cz - 5, cz + 6):
                d = math.hypot(x - cx, z - cz)
                if d > r:
                    continue
                if d <= 1.6:
                    continue                                   # the stairwell
                st = "minecraft:polished_andesite" if band else ("minecraft:white_terracotta" if ((y - gy) // 6) % 2 else "minecraft:red_terracotta")
                p.set(x, y, z, st)
    # the core and the spiral stair round it (one turn = 8 steps)
    ring = [(0, -1, "east"), (1, -1, "south"), (1, 0, "south"), (1, 1, "west"), (0, 1, "west"), (-1, 1, "north"), (-1, 0, "north"), (-1, -1, "east")]
    for y in range(gy + 1, top + 1):
        p.set(cx, y, cz, "minecraft:stone_bricks" if (y - gy) % 4 else "minecraft:chiseled_stone_bricks")
        for (dx, dz, _) in ring:
            p.set(cx + dx, y, cz + dz, AIR)
    k = 0
    y = gy + 1
    while y <= top:
        dx, dz, face = ring[k % 8]
        p.set(cx + dx, y, cz + dz, "minecraft:spruce_stairs[facing=%s,half=bottom]" % face)
        p.flights.append((cx + dx, y, cz + dz, face))
        if k % 8 == 4:
            p.set(cx + dx * 2, y + 1, cz + dz * 2, "minecraft:glass_pane")   # a window on each turn
        if k % 16 == 2:
            p.set(cx, y + 2, cz, "minecraft:lantern")
        k += 1
        y += 1
    # the door through the plinth (north), lit
    for (dx, dz) in ((0, -2), (0, -3), (0, -4), (0, -5), (0, -6)):
        for yy in (gy + 1, gy + 2):
            p.set(cx + dx, yy, cz + dz, AIR)
    p.set(cx, gy + 3, cz - 6, "minecraft:stone_brick_stairs[facing=south,half=top]")
    for dz in (-2, -3):
        p.set(cx, gy + 3, cz + dz, AIR)              # the head rises with the first step before the feet are on it
    for (sx_, f) in ((cx - 1, "north"), (cx + 1, "north")):
        p.set(sx_, gy + 3, cz - 7, SCONCE % (f, f))
    # the gallery round the lantern room, with a railing (the last step of the stair comes out on it)
    gyr = top
    for x in range(cx - 5, cx + 6):
        for z in range(cz - 5, cz + 6):
            d = math.hypot(x - cx, z - cz)
            if d <= 4.8:
                p.set(x, gyr, z, "minecraft:polished_andesite" if d > 1.5 or (x, z) == (cx, cz) else p.get(x, gyr, z))
            if 4.3 < d <= 4.8:
                p.set(x, gyr + 1, z, "minecraft:iron_bars")
    last = ring[(k - 1) % 8]
    well = {(ring[(k - j) % 8][0], ring[(k - j) % 8][1]) for j in (2, 3, 4)}
    for (dx, dz, _) in ring:
        if (dx, dz) != (last[0], last[1]):
            p.set(cx + dx, gyr, cz + dz, AIR if (dx, dz) in well else "minecraft:polished_andesite")
    p.set(cx + last[0], gyr, cz + last[1], "minecraft:spruce_stairs[facing=%s,half=bottom]" % last[2])
    # the lantern room: glass walls, the light inside (sea lanterns, glowstone, a fire), smoke from the chimney
    for y in range(gyr + 1, gyr + 5):
        for x in range(cx - 2, cx + 3):
            for z in range(cz - 2, cz + 3):
                d = math.hypot(x - cx, z - cz)
                if d > 2.9:
                    continue
                edge = d > 1.9
                if edge:
                    p.set(x, y, z, "minecraft:dark_oak_log[axis=y]" if abs(x - cx) == abs(z - cz) else "minecraft:glass_pane")
                elif (x, z) == (cx, cz):
                    p.set(x, y, z, {0: "minecraft:polished_blackstone_bricks", 1: "minecraft:sea_lantern", 2: "minecraft:glowstone", 3: "minecraft:sea_lantern"}[y - gyr - 1])
                else:
                    p.set(x, y, z, AIR)
    p.set(cx, gyr + 1, cz - 2, AIR)
    p.set(cx, gyr + 2, cz - 2, AIR)
    for (dx, dz) in ((4, 2), (-4, 2), (4, -2), (-4, -2), (2, 4), (-2, 4), (2, -4), (-2, -4)):
        if p.get(cx + dx, gyr + 1, cz + dz) == "minecraft:iron_bars":
            p.set(cx + dx, gyr + 2, cz + dz, LANTERN)
    # copper dome, weathervane, the black flag
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4):
            d = math.hypot(x - cx, z - cz)
            if d <= 3.2:
                p.set(x, gyr + 5, z, "minecraft:weathered_cut_copper")
            if d <= 2.2:
                p.set(x, gyr + 6, z, "minecraft:weathered_cut_copper")
            if d <= 1.2:
                p.set(x, gyr + 7, z, "minecraft:weathered_cut_copper")
    p.set(cx, gyr + 8, cz, "minecraft:lightning_rod")
    p.set(cx, gyr + 9, cz, mod("supplementaries:wind_vane", "minecraft:lightning_rod"))
    p.set(cx + 3, gyr + 1, cz - 3, "minecraft:dark_oak_fence")
    p.target(cx, gyr + 1, cz - 3, "the gallery of the lighthouse")
    p.mark(cx - 3, gyr + 1, cz + 1, "#resident_gunner")
    # the keeper's hut against the plinth (west)
    hut = Lot(cx - 13, cz - 3, cx - 7, cz + 3, gy, "north")
    shack(p, L, hut, 1, 61, label="the lighthouse keeper's hut")
    # the battery: a low wall on the islet's southern edge, four guns
    for x in range(cx - 9, cx + 10):
        z = cz + 9
        if abs(x - cx) in (8, 9) or L.is_land(x, z + 1) is False:
            pass
        p.set(x, gy + 1, z, pick(MASONRY, x, gy + 1, z, 22))
        if x % 2 == 0:
            p.set(x, gy + 2, z, "minecraft:stone_brick_wall")
    p.footings.append((cx - 9, cz + 9, cx + 9, cz + 9, gy + 1))
    for gx in (cx - 6, cx - 2, cx + 2, cx + 6):
        p.set(gx, gy + 1, cz + 9, AIR)
        p.set(gx, gy + 2, cz + 9, AIR)
        p.set(gx, gy + 1, cz + 8, mf.CANNON + "[facing=south,part=head]")
        p.set(gx, gy + 1, cz + 7, mf.CANNON + "[facing=south,part=foot]")
        p.mark(gx, gy + 1, cz + 8, "#tortuga_gun")
        p.set(gx + 1, gy + 1, cz + 7, BALLS % 4)
    p.mark(cx - 4, gy + 1, cz + 7, "#resident_gunner[watch]")
    p.mark(cx + 4, gy + 1, cz + 7, "#resident_gunner[watch]")
    p.set(cx + 8, gy + 1, cz + 5, "minecraft:barrel[facing=up]")
    p.set(cx + 8, gy + 2, cz + 5, mod("supplementaries:gunpowder", "minecraft:air"))
    p.mark(cx + 7, gy + 2, cz - 7, "#banner[8]") if False else None
    for (lx, lz) in ((cx - 8, cz - 4), (cx + 8, cz - 4)):
        lamp_post(p, lx, gy, lz, 3)
    reserve(L, cx - 12, cz - 12, cx + 12, cz + 12, 0)


def waterfall(p, L, x, z, direction, top=None):
    """A fall of water from a spring in the cliff down into a pool at the foot."""
    dx, dz = DIRS[direction]
    # find the cliff: walk until the ground drops a lot
    y0 = L.height(x, z) if top is None else top
    sx, sz = x, z
    for k in range(40):
        nx, nz = sx + dx, sz + dz
        if not L.is_land(nx, nz):
            return
        if L.height(nx, nz) < L.height(sx, sz) - 4:
            break
        sx, sz = nx, nz
    lip = L.height(sx, sz)
    fx, fz = sx + dx, sz + dz
    foot = L.height(fx, fz)
    # the spring: a pool cut into the lip
    for o in (-1, 0, 1):
        px, pz = sx + (-dz) * o, sz + dx * o
        p.set(px, lip, pz, WATER)
        p.set(px - dx, lip, pz - dz, WATER)
        p.set(px, lip - 1, pz, pick(ROCK, px, lip - 1, pz))
        for yy in range(foot + 1, lip):
            p.set(fx + (-dz) * o, yy, fz + dx * o, FALL)
    # the pool at the foot
    for a in range(-2, 3):
        for b in range(0, 4):
            px, pz = fx + (-dz) * a + dx * b, fz + dx * a + dz * b
            if L.is_land(px, pz) and L.height(px, pz) == foot:
                p.set(px, foot, pz, WATER)
                p.set(px, foot - 1, pz, pick(ROCK, px, foot - 1, pz))
                L.reserved.add((px, pz))
    for yy in range(foot + 1, lip):
        L.reserved.add((fx, fz))


# ------------------------------------------------------------------ the town

def town(p, L):
    """Houses on the terraces round the harbour: first along the front of each terrace (nearest the harbour), then
    behind; each keeps a street before its door."""
    rnd = random.Random(42)
    lots = []
    sizes = [(9, 7), (8, 7), (8, 6), (7, 6), (6, 6), (6, 5)]
    for y in (4, 9, 15):
        cand = [(x, z) for x in range(-N + 4, N - 4) for z in range(-N + 4, N - 4)
                if L.is_land(x, z) and L.height(x, z) == y and L.mat.get((x, z)) == "street"]
        rnd.shuffle(cand)
        cand.sort(key=lambda c: int(L.dlag[L.idx(c[0], c[1])]) // 4)
        for (x, z) in cand:
            lot = try_lot(p, L, x, z, y, sizes[rnd.randint(0, 2):], rnd)
            if lot is None:
                continue
            floors = 1 + (rnd.random() < 0.55) + (rnd.random() < 0.2)
            shack(p, L, lot, floors, len(lots) * 13 + 5, label="house %d" % len(lots))
            dress_house(p, L, lot, floors, len(lots))
            reserve(L, lot.x0 - 1, lot.z0 - 1, lot.x1 + 1, lot.z1 + 1, 0)
            lots.append(lot)
            if rnd.random() < 0.45:
                fx, fz = DIRS[lot.face]
                dx_, dz_ = door_cell(lot.x0, lot.z0, lot.x1, lot.z1, lot.face)
                p.mark(dx_ + fx * 2, y + 1, dz_ + fz * 2, "#resident")
            if len(lots) >= 90:
                return lots
    return lots


def try_lot(p, L, x, z, y, sizes, rnd):
    vx, vz = LAG_C[0] - x, LAG_C[1] - z
    face = ("east" if vx > 0 else "west") if abs(vx) > abs(vz) else ("south" if vz > 0 else "north")
    for (w_, d_) in sizes:
        if face in ("east", "west"):
            w_, d_ = d_, w_
        x0, z0 = x - w_ // 2, z - d_ // 2
        x1, z1 = x0 + w_ - 1, z0 + d_ - 1
        if not free(p, L, x0, z0, x1, z1, y, margin=1):
            continue
        fx, fz = DIRS[face]
        dxx, dzz = door_cell(x0, z0, x1, z1, face)
        if all(L.is_land(dxx + fx * k + lx, dzz + fz * k + lz) and L.height(dxx + fx * k + lx, dzz + fz * k + lz) == y
               and (dxx + fx * k + lx, dzz + fz * k + lz) not in L.reserved
               for k in (1, 2) for (lx, lz) in ((0, 0), (-fz, fx), (fz, -fx))):
            return Lot(x0, z0, x1, z1, y, face)
    return None


def dress_house(p, L, lot, floors, k):
    """What makes a house lived in: an awning or a lantern over the door, barrels and crates by the wall, a flower
    box, a rum barrel, a fishing net drying, a wanted poster, a black flag on the gable."""
    fx, fz = DIRS[lot.face]
    dx_, dz_ = door_cell(lot.x0, lot.z0, lot.x1, lot.z1, lot.face)
    y = lot.y
    lx, lz = DIRS[LEFT[lot.face]]
    colors = ["red", "black", "brown", "white", "blue", "green"]
    if k % 3 == 0:
        p.set(dx_ + fx, y + 4, dz_ + fz, AWNING % (colors[k % 6], lot.face, colors[k % 6]))
        p.set(dx_ + fx + lx, y + 4, dz_ + fz + lz, AWNING % (colors[k % 6], lot.face, colors[k % 6]))
        p.set(dx_ + fx - lx, y + 4, dz_ + fz - lz, AWNING % (colors[k % 6], lot.face, colors[k % 6]))
    else:
        # a light on the front wall beside the door: on a solid piece of wall, not on a window
        for (o, yy) in ((1, y + 3), (-1, y + 3), (2, y + 3), (-2, y + 3), (1, y + 4), (-1, y + 4)):
            wx, wz = dx_ + lx * o, dz_ + lz * o
            w = p.get(wx, yy, wz)
            if w != AIR and fortcheck.support(w) == 1.0 and "pane" not in w and "bars" not in w and p.get(wx + fx, yy, wz + fz) == AIR:
                p.set(wx + fx, yy, wz + fz, SCONCE % (lot.face, lot.face))
                break
    # against the front wall, beside the door
    side = [(dx_ + fx + lx * 2, dz_ + fz + lz * 2), (dx_ + fx - lx * 2, dz_ + fz - lz * 2)]
    things = [RUM_BARREL % LEFT[lot.face], "minecraft:barrel[facing=up]", CRATES[k % len(CRATES)], ROPE_COIL, SACK]
    for i, (sx, sz) in enumerate(side):
        if p.get(sx, y + 1, sz) == AIR and L.height(sx, sz) == y:
            p.set(sx, y + 1, sz, things[(k + i) % len(things)])
            if i == 0 and k % 2 == 0:
                p.set(sx, y + 2, sz, JAR)
    # a poster or a net on the wall
    wx, wz = dx_ + lx * 2 + fx, dz_ + lz * 2 + fz
    if p.get(wx, y + 2, wz) == AIR:
        p.set(wx, y + 2, wz, (POSTER if k % 2 else NET) % lot.face)
    # the black flag on a pole at a gable end
    if k % 4 == 1:
        gx, gz = (lot.x0, lot.z0)
        top = y + floors * 4 + 1
        for yy in range(top, top + 6):
            p.set(gx, yy, gz, "minecraft:dark_oak_fence")
        p.mark(gx + 1, top + 5, gz, "#banner_wall[east]")


# ------------------------------------------------------------------ last touches

VERBOSE = "--verbose" in sys.argv
OBSTACLES = ("log", "fence", "barrel", "crate", "lantern", "jar", "sack", "rope_coil", "candle", "flower_pot", "cannonball", "hay_block",
             "straw_bale", "bale", "potted", "chest")
WALL_HUNG = ("wall_torch", "sconce_wall", "fishing_net", "bounty_poster", "wall_sign", "tripwire_hook")
# goods piled on the streets and quays: never over the void
PROPS = ("barrel", "crate", "sack", "rice_bag", "hay_block", "straw_bale")
FLOOR_STANDING = ("torch", "candle", "lantern", "redstone_torch", "soul_torch", "flower_pot", "potted_", "carpet", "pressure_plate",
                  "skull", "jar", "brewing_stand", "rail")


def finish(p, L):
    """What would look wrong in the game: things in front of the doors, lights and decorations hanging on nothing,
    water left above the sea, and the dark corners where monsters would spawn."""
    # the way through every great door stays free
    cleared = 0
    for ((x, z), y, face, half) in p.doorways:
        fx, fz = DIRS[face]
        lx, lz = DIRS[LEFT[face]]
        for k in (1, 2, 3):
            for o in range(-half - 1, half + 2):
                for yy in range(y + 1, y + 4):
                    cx, cz = x + fx * k + lx * o, z + fz * k + lz * o
                    st = p.get(cx, yy, cz)
                    if st != AIR and any(w in fortcheck.name(st) for w in OBSTACLES):
                        p.set(cx, yy, cz, AIR)
                        cleared += 1
    # nothing built hangs over the void: footings go down to the ground (houses, walls, the battery)
    pinned = 0
    for lot in p.lots:
        for x in range(lot.x0, lot.x1 + 1):
            for z in range(lot.z0, lot.z1 + 1):
                pinned += underpin(p, x, lot.y, z, pick(FOUND, x, lot.y, z, 9))
    for (x0, z0, x1, z1, y) in p.footings:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                st = p.get(x, y, z)
                if st != AIR and not any(w in st for w in ("stairs", "slab", "_wall", "fence", "cannon")):
                    pinned += underpin(p, x, y, z, st)
    # what hangs on a wall needs the wall, what stands needs a floor, a hanging lantern something to hang from
    dropped = 0
    for _ in range(3):
        for (x, y, z), st in list(p.b.items()):
            if st == AIR:
                continue
            n = fortcheck.name(st)
            pr = fortcheck.props(st)
            ok = True
            if any(n == w or n.endswith(w) for w in WALL_HUNG) and "facing" in pr:
                dx, dz = DIRS.get(pr["facing"], (0, 0))
                behind = p.get(x - dx, y, z - dz)
                ok = behind != AIR and not fortcheck.is_open(behind) and "pane" not in behind and "glass" not in behind and "bars" not in behind
            elif n == "lantern" and pr.get("hanging") == "true":
                above = p.get(x, y + 1, z)
                ok = above != AIR and not fortcheck.is_open(above) or "chain" in above
            elif y >= 1 and any(w in st for w in PROPS) and p.get(x, y - 1, z) == AIR:
                ok = False
            elif any(n == w or n.startswith(w) or n.endswith(w) for w in FLOOR_STANDING) and n not in ("wall_torch",):
                below = p.get(x, y - 1, z)
                ok = below != AIR and fortcheck.name(below) not in ("water",) and not (fortcheck.is_open(below) and "carpet" not in below and "light" not in below)
            if not ok:
                fill = AIR
                if "facing" in pr and any(n == w or n.endswith(w) for w in WALL_HUNG):
                    # it stood in the wall itself: the wall is made whole again
                    ax, az = DIRS[CW[pr["facing"]]] if pr["facing"] in CW else (0, 0)
                    a, b2 = p.get(x + ax, y, z + az), p.get(x - ax, y, z - az)
                    if a != AIR and b2 != AIR and fortcheck.support(a) == 1.0 and not fortcheck.is_open(a):
                        fill = a
                p.set(x, y, z, fill)
                dropped += 1
                if VERBOSE:
                    print("   removed", st[:50], (x, y, z))
    # no water above the sea (a pool left over from a waterfall)
    dried = 0
    for (x, y, z), st in list(p.b.items()):
        if y >= 1 and fortcheck.name(st) == "water":
            below = p.get(x, y - 1, z)
            p.set(x, y, z, below if below != AIR and "water" not in below else pick(PLAZA, x, y, z, 2))
            dried += 1
    print("doorways cleared %d, things hanging on nothing removed %d, water dried %d, footings %d" % (cleared, dropped, dried, pinned))
    light_up(p, L)


PAINT_SIZES = {"jolly_roger": (2, 2), "kraken": (4, 2), "copix_portrait": (2, 3), "treasure_map": (2, 2), "skull_cove": (4, 3), "broadside": (4, 2),
               "sea_lord": (2, 2)}


def framed_cells(p):
    ccw = {"south": "east", "north": "west", "east": "north", "west": "south"}
    out = set()
    for (x, y, z), m in p.markers.items():
        if not m.startswith("#painting"):
            continue
        name, face = m[10:-1].split(",")
        w_, h_ = PAINT_SIZES[name]
        ax, az = DIRS[ccw[face]]
        for i in range(-w_ // 2 - 1, w_ // 2 + 2):
            for j in range(-h_ // 2 - 1, h_ + 1):
                out.add((x + ax * i, y + j, z + az * i))
    return out


def water_exits(p, L):
    """Steps out of the water along the quays and the piers, every few blocks: whoever falls in (a pirate hurrying
    ashore from his ship, a player) can climb back out."""
    chosen = []
    cands = []
    for (x, y, z), st in list(p.b.items()):
        if y != 1 or st == AIR or fortcheck.is_open(st) or fortcheck.support(st) != 1.0 or any(w in st for w in ("stairs", "slab", "log", "fence", "cannon")):
            continue
        if p.get(x, 2, z) != AIR or p.get(x, 3, z) != AIR:
            continue
        for d, (dx, dz) in DIRS.items():
            n0, n1 = (x + dx, z + dz), (x + 2 * dx, z + 2 * dz)
            if L.is_land(*n0) or L.is_land(*n1):
                continue
            col = [p.get(n0[0], yy, n0[1]) for yy in range(-1, 5)] + [p.get(n1[0], yy, n1[1]) for yy in range(0, 5)]
            if all(c == AIR or "water" in c for c in col):
                cands.append((x, z, d))
    cands.sort()
    for (x, z, d) in cands:
        if any(abs(x - a) + abs(z - b) < 10 for (a, b) in chosen):
            continue
        dx, dz = DIRS[d]
        lx, lz = DIRS[LEFT[d]]
        # a landing of plain blocks just at the water's surface, two wide: a swimmer climbs onto it, then a single
        # block up onto the quay (mobs do not find their way up stairs out of the water)
        for o in (0, 1):
            ox, oz = x + dx + lx * o, z + dz + lz * o
            if p.get(ox, 1, oz) != AIR:
                continue
            for yy in range(-6, 1):
                p.set(ox, yy, oz, "minecraft:stone_bricks" if yy < 0 else "minecraft:mossy_stone_bricks")
        chosen.append((x, z))
    print("steps out of the water: %d" % len(chosen))


def underpin(p, x, y, z, st):
    """Fills down from under (x, y, z) to the ground. Returns how many blocks were added."""
    if p.get(x, y, z) == AIR or p.get(x, y - 1, z) != AIR:
        return 0
    k = 0
    yy = y - 1
    while yy > -20 and p.get(x, yy, z) == AIR and k < 40:
        p.set(x, yy, z, st)
        yy -= 1
        k += 1
    return k


def light_up(p, L):
    """Monsters spawn where the block light is 0: every place one could spawn on the island gets some light. Under
    a roof a lantern hangs from the ceiling when there is room for it, elsewhere an invisible light block."""
    t = time.time()
    b = p.b
    cols = {}
    for (x, y, z), st in b.items():
        if st != AIR:
            cols.setdefault((x, z), []).append(y)
    cells = []
    for (x, z), ys in cols.items():
        if not L.is_land(x, z) and not any(y >= 0 for y in ys):
            continue
        for y in ys:
            if y < 0:
                continue
            if fortcheck.spawn_floor(b.get((x, y, z))) and fortcheck.spawn_empty(b.get((x, y + 1, z))) and fortcheck.spawn_empty(b.get((x, y + 2, z))):
                cells.append((x, y + 1, z))
    level = {}
    queue = [[] for _ in range(16)]
    for k, st in b.items():
        e = fortcheck.emission(st)
        if e:
            level[k] = e
            queue[e].append(k)

    def spread():
        for lv in range(15, 1, -1):
            todo = queue[lv]
            queue[lv] = []
            for k in todo:
                if level.get(k, 0) != lv:
                    continue
                x, y, z = k
                for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                    n = (x + d[0], y + d[1], z + d[2])
                    if level.get(n, 0) >= lv - 1:
                        continue
                    if fortcheck.opaque(b.get(n)):
                        continue
                    level[n] = lv - 1
                    queue[lv - 1].append(n)
    spread()
    lamps = lights = 0
    framed = framed_cells(p)
    cells.sort(key=lambda c: (c[1], c[0], c[2]))
    for (x, y, z) in cells:
        if level.get((x, y, z), 0) >= 2 or b.get((x, y, z), AIR) != AIR and fortcheck.name(b.get((x, y, z))) == "light":
            continue
        # a roof over it? hang a lantern from the ceiling if the head stays clear
        ceil = None
        for yy in range(y + 2, y + 7):
            st = b.get((x, yy, z), AIR)
            if st != AIR:
                ceil = yy if fortcheck.support(st) == 1.0 and not fortcheck.is_open(st) else None
                break
        if ceil is not None and ceil - 1 >= y + 2 and b.get((x, ceil - 1, z), AIR) == AIR and (x, ceil - 1, z) not in framed:
            pos, st, e = (x, ceil - 1, z), "minecraft:lantern[hanging=true]", 15
            lamps += 1
        else:
            pos, st, e = (x, y + 1, z), "minecraft:light[level=14]", 14
            if b.get(pos, AIR) != AIR or pos in framed:
                pos = (x, y, z)
            lights += 1
        p.set(pos[0], pos[1], pos[2], st)
        level[pos] = e
        queue[e].append(pos)
        spread()
    print("lit: %d lanterns, %d light blocks for %d places (%.1fs)" % (lamps, lights, len(cells), time.time() - t))


def scatter(p, L):
    """Palms, bushes, wrecks and bones, crates on the quays, lanterns along the streets."""
    rnd = random.Random(7)
    for x in range(-N, N + 1, 3):
        for z in range(-N, N + 1, 3):
            if not L.is_land(x, z) or (x, z) in L.reserved or (x, z) in L.road:
                continue
            m = L.mat.get((x, z))
            y = L.height(x, z)
            r = h(x, 7, z, 11)
            if m == "wild":
                if r < 0.06:
                    palm(p, L, x + rnd.randint(-1, 1), z + rnd.randint(-1, 1), salt=x * 31 + z)
                elif r < 0.2:
                    bush(p, L, x, z)
                elif r < 0.3 and p.get(x, y + 1, z) == AIR:
                    p.set(x, y + 1, z, ["minecraft:fern", "minecraft:grass", "minecraft:dandelion", "minecraft:poppy", "minecraft:large_fern[half=lower]"][int(r * 50) % 4])
            elif m == "sand":
                if r < 0.04:
                    palm(p, L, x, z, salt=x * 17 + z)
                elif r < 0.055:
                    corpse(p, x, y, z, int(r * 1000))
            elif m in ("street", "quay") and y in (1, 4, 9, 15):
                if r < 0.025 and p.get(x, y + 1, z) == AIR and p.get(x + 1, y + 1, z) == AIR:
                    lamp_post(p, x, y, z, 3)
                elif r < 0.045 and all(p.get(x + k, y + 1, z) == AIR for k in range(3)):
                    crates(p, x, y, z, 2 + int(r * 40) % 2, salt=x + z)


def plan_watchtowers(L):
    """Timber watchtowers on the heights round the island, a gun on each looking out to sea, a pirate on watch;
    a trail climbs to each from the nearest street (planned before the ground is painted)."""
    spots = []
    for x in range(-N + 6, N - 6, 2):
        for z in range(-N + 6, N - 6, 2):
            if L.mat.get((x, z)) != "wild" or (x, z) in L.reserved:
                continue
            i, j = L.idx(x, z)
            if not (5 <= L.dsea[i, j] <= 22) or (x, z) in L.road:
                continue
            hgt = L.height(x, z)
            if hgt < 12:
                continue
            if any(L.height(x + dx, z + dz) > hgt + 1 for dx in range(-4, 5, 2) for dz in range(-4, 5, 2) if L.is_land(x + dx, z + dz)):
                continue
            spots.append((hgt, x, z))
    spots.sort(reverse=True)
    chosen = []
    for (hgt, x, z) in spots:
        if all(math.hypot(x - a, z - b) > 46 for (_, a, b) in chosen):
            chosen.append((hgt, x, z))
        if len(chosen) >= 7:
            break
    for k, (hgt, x, z) in enumerate(chosen):
        out = math.atan2(z - 10, x)
        face = "east" if abs(math.cos(out)) > abs(math.sin(out)) and math.cos(out) > 0 else \
            "west" if abs(math.cos(out)) > abs(math.sin(out)) else ("south" if math.sin(out) > 0 else "north")
        trail_to(L, x, z)
        for xx in range(x - 3, x + 4):
            for zz in range(z - 3, z + 4):
                L.reserved.add((xx, zz))
        chosen[k] = (hgt, x, z, face)
    return chosen


def watchtowers(p, L, towers):
    for k, (hgt, x, z, face) in enumerate(towers):
        watchtower(p, L, x, z, face, k)


def watchtower(p, L, cx, cz, face, k):
    """A 5 by 5 timber tower on stilts: four posts, cross braces, a ladder, a railed platform 11 blocks up with a
    gun, cannonballs, a lantern and the black flag; a little roof on posts."""
    gy = max(L.height(x, z) for x in range(cx - 2, cx + 3) for z in range(cz - 2, cz + 3) if L.is_land(x, z))
    floor = gy + 11
    for (px_, pz_) in ((cx - 2, cz - 2), (cx + 2, cz - 2), (cx - 2, cz + 2), (cx + 2, cz + 2)):
        for y in range(L.height(px_, pz_) + 1, floor + 5):
            p.set(px_, y, pz_, "minecraft:spruce_log[axis=y]" if y <= floor else "minecraft:spruce_fence")
    # cross braces on two sides
    for y in range(gy + 3, floor - 1, 4):
        for x in range(cx - 1, cx + 2):
            p.set(x, y, cz - 2, "minecraft:stripped_spruce_log[axis=x]")
            p.set(x, y, cz + 2, "minecraft:stripped_spruce_log[axis=x]")
        for z in range(cz - 1, cz + 2):
            p.set(cx - 2, y + 2, z, "minecraft:stripped_spruce_log[axis=z]")
            p.set(cx + 2, y + 2, z, "minecraft:stripped_spruce_log[axis=z]")
    # the platform, its rail, the ladder up the inside of the south face
    for x in range(cx - 2, cx + 3):
        for z in range(cz - 2, cz + 3):
            p.set(x, floor, z, "minecraft:spruce_planks")
            if (x in (cx - 2, cx + 2) or z in (cz - 2, cz + 2)) and p.get(x, floor + 1, z) == AIR:
                p.set(x, floor + 1, z, "minecraft:spruce_fence")
    for y in range(L.height(cx, cz + 1) + 1, floor + 1):
        p.set(cx, y, cz + 1, "minecraft:ladder[facing=north]")
    p.set(cx, floor, cz + 1, "minecraft:ladder[facing=north]")
    # the ladder hangs on a beam along the south side
    for y in range(L.height(cx, cz + 2) + 1, floor):
        if p.get(cx, y, cz + 2) == AIR:
            p.set(cx, y, cz + 2, "minecraft:stripped_spruce_log[axis=y]")
    # the roof
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4):
            r = max(abs(x - cx), abs(z - cz))
            if r == 3:
                p.set(x, floor + 5, z, "minecraft:dark_oak_slab[type=bottom]")
            elif r == 2:
                p.set(x, floor + 5, z, "minecraft:dark_oak_planks")
            elif r == 1:
                p.set(x, floor + 6, z, "minecraft:dark_oak_slab[type=bottom]")
            else:
                p.set(x, floor + 6, z, "minecraft:dark_oak_planks")
    for y in range(floor + 7, floor + 11):
        p.set(cx, y, cz, "minecraft:dark_oak_fence")
    p.mark(cx + 1, floor + 10, cz, "#banner_wall[east]")
    # the gun looking out to sea
    dx, dz = DIRS[face]
    hx, hz = cx + dx, cz + dz
    if (hx, hz) == (cx, cz + 1):
        hx, hz = cx + 1, cz
        face = "east"
        dx, dz = 1, 0
    p.set(hx, floor + 1, hz, mf.CANNON + "[facing=%s,part=head]" % face)
    p.set(hx - dx, floor + 1, hz - dz, mf.CANNON + "[facing=%s,part=foot]" % face)
    p.set(cx + dx * 2, floor + 1, cz + dz * 2, AIR)
    p.mark(hx, floor + 1, hz, "#tortuga_gun")
    p.set(cx - 1, floor + 1, cz - 1, BALLS % 4) if (cx - 1, cz - 1) != (hx - dx, hz - dz) else None
    p.set(cx + 1, floor + 4, cz - 1, "minecraft:lantern[hanging=true]")
    p.mark(cx - 1, floor + 1, cz, "#resident_gunner[watch]")
    p.target(cx - 1, floor + 1, cz + 1, "watchtower %d" % k)
    reserve(L, cx - 3, cz - 3, cx + 3, cz + 3, 0)


HALL = (-22, -98, 22, -62)


def trail_to(L, x, z):
    """A path from the nearest street (or the lair's courtyard) up to the foot of the tower at (x, z), a block a step;
    never across the lair."""
    def crosses(path):
        for (ax, az), (bx, bz) in zip(path, path[1:]):
            for t in range(0, 101):
                px_ = ax + (bx - ax) * t / 100
                pz_ = az + (bz - az) * t / 100
                if HALL[0] <= px_ <= HALL[2] and HALL[1] <= pz_ <= HALL[3]:
                    return True
        return False
    starts = sorted(((abs(rx - x) + abs(rz - z), rx, rz) for (rx, rz) in L.road), key=lambda t: t[0])
    starts += sorted(((abs(rx - x) + abs(rz - z), rx, rz) for (rx, rz), m in L.mat.items() if m == "plaza"
                      and LAIR_BOX[0] <= rx <= LAIR_BOX[2] and LAIR_BOX[1] <= rz <= LAIR_BOX[3]), key=lambda t: t[0])
    starts.sort(key=lambda t: t[0])
    for (_, rx, rz) in starts[:400]:
        for path in ([(rx, rz), (x, rz), (x, z + 4)], [(rx, rz), (rx, z + 4), (x, z + 4)]):
            if not crosses(path):
                ty = L.height(x, z + 3)
                road(L, [path[0], path[1], (path[2][0], path[2][1], ty)], 1, keep_old=True)
                return True
    return False


def wreck(p, L):
    """A broken hull washed up on a beach: ribs out of the sand, a mast lying across, a chest, a drowned sailor.
    Only on sand, every piece standing on the ground."""
    best = None
    for x0 in range(-N + 10, N - 10, 2):
        for z0 in range(-N + 10, N - 20, 2):
            cells = [(x0 + dx, z0 + k) for k in range(12) for dx in range(-4, 5)]
            if all(L.is_land(x, z) and L.mat.get((x, z)) == "sand" and (x, z) not in L.reserved and L.height(x, z) <= 2 for (x, z) in cells):
                d = abs(x0 - 60) + abs(z0 - 70)
                if best is None or d < best[0]:
                    best = (d, x0, z0)
    if best is None:
        return
    _, x0, z0 = best

    def g(x, z):
        return L.height(x, z)
    for k in range(0, 12):
        z = z0 + k
        for x in (x0 - 3, x0 + 3):
            for y in range(1, 4 - abs(k - 6) // 3):
                p.set(x, g(x, z) + y, z, "minecraft:stripped_dark_oak_log[axis=y]" if k % 2 == 0 else "minecraft:dark_oak_planks")
        if k % 3 == 0:
            for x in range(x0 - 2, x0 + 3):
                p.set(x, g(x, z) + 1, z, "minecraft:dark_oak_slab[type=bottom]")
    for k in range(0, 9):
        x, z = x0 + 4 - k // 3, z0 + 2 + k
        p.set(x, g(x, z) + 1, z, "minecraft:spruce_log[axis=z]")
    p.set(x0, g(x0, z0 + 5) + 1, z0 + 5, "minecraft:chest[facing=north]")
    p.mark(x0, g(x0, z0 + 5) + 1, z0 + 5, "#loot[ship]")
    corpse(p, x0 - 1, g(x0 - 1, z0 + 8), z0 + 8, 9)
    p.set(x0 + 1, g(x0 + 1, z0 + 9) + 1, z0 + 9, ROPE_COIL)
    reserve(L, x0 - 4, z0, x0 + 4, z0 + 11, 0)


PAINTING_SIZES = {"jolly_roger": (2, 2), "kraken": (4, 2), "copix_portrait": (2, 3), "treasure_map": (2, 2), "skull_cove": (4, 3), "broadside": (4, 2),
                  "sea_lord": (2, 2)}
CCW = {"south": "east", "north": "west", "east": "north", "west": "south"}


def painting_cells(x, y, z, name, face):
    w_, h_ = PAINTING_SIZES[name]
    ax, az = DIRS[CCW[face]]
    xs = range(-(w_ // 2 - 1), w_ // 2 + 1) if w_ % 2 == 0 else range(-(w_ // 2), w_ // 2 + 1)
    ys = range(0, h_) if h_ % 2 == 0 else range(-(h_ // 2), h_ // 2 + 1)
    return [(x + ax * i, y + j, z + az * i) for i in xs for j in ys]


def wall_up_paintings(p):
    """No window behind a painting: the wall is closed there."""
    for (x, y, z), m in p.markers.items():
        if m.startswith("#painting"):
            name, face = m[10:-1].split(",")
            bx, bz = DIRS[OPP[face]]
            for (cx, cy, cz) in painting_cells(x, y, z, name, face):
                if fortcheck.support(p.get(cx + bx, cy, cz + bz)) is None:
                    p.set(cx + bx, cy, cz + bz, "minecraft:stripped_dark_oak_log[axis=y]")
                    sx, sz = DIRS[face]
                    if "trapdoor" in p.get(cx + bx - sx * 2, cy + 1, cz + bz - sz * 2):
                        p.clear(cx + bx - sx * 2, cy + 1, cz + bz - sz * 2)


# ------------------------------------------------------------------ build

def build():
    t = time.time()
    L = Land()
    shape_land(L)
    print("land shaped %.1fs" % (time.time() - t))
    # the roads: the avenue from the harbour to the market, the grand stair from the market to Copix's gate, and the
    # streets climbing the terraces all round the harbour (each follows the ground, a block a step at most)
    flatten_headland(L)
    road(L, [(0, -7, 1), (0, -27, MARKET_Y)], 5)
    road(L, [(0, -43, MARKET_Y), (0, -64, LAIR_Y)], 5, walls=True)
    road(L, [(-16, -43, MARKET_Y), (-16, -62, LAIR_Y)], 3)
    road(L, [(16, -43, MARKET_Y), (16, -62, LAIR_Y)], 3)
    road(L, [(36, -3), (36, -58)], 3)
    road(L, [(-56, -3), (-56, -69)], 3)
    road(L, [(55, 40), (100, 40)], 3)
    road(L, [(-48, 8), (-100, 8)], 3)
    road(L, [(46, 72), (63, 72)], 3)
    road(L, [(-46, 76), (-90, 76)], 3)
    towers = plan_watchtowers(L)
    p = Plan()
    p.doorways = []
    p.lots = []
    p.footings = []
    base = paint_land(p, L)
    print("land painted %.1fs (%d blocks)" % (time.time() - t, len(p.b)))
    harbour(p, L)
    shipyard(p, L)
    market(p, L)
    tavern(p, L)
    lair(p, L)
    skull_rock(p, L)
    lighthouse(p, L)
    wreck(p, L)
    watchtowers(p, L, towers)
    cab = cabaret(p, L)
    lots = town(p, L)
    print("town: %d houses %.1fs" % (len(lots), time.time() - t))
    scatter(p, L)
    wall_up_paintings(p)
    water_exits(p, L)
    finish(p, L)
    mf.connect(p)
    return p, L, base


# ------------------------------------------------------------------ checks

class TallGrid(fortcheck.Grid):
    """Someone 3.5 blocks tall (Copix): 4 blocks of room."""

    def _node(self, x, y, z):
        st = self.at(x, y, z)
        if fortcheck.is_ladder(st):
            return
        if fortcheck.low_floor(st):
            if all(fortcheck.is_open(self.at(x, y + k, z)) for k in (1, 2, 3, 4)):
                self._add(x, y + 1, z, y + 0.5)
            return
        if not fortcheck.is_open(st):
            return
        h_ = fortcheck.support(self.at(x, y - 1, z))
        if h_ is None:
            return
        if all(fortcheck.is_open(self.at(x, y + k, z)) for k in (1, 2, 3)):
            self._add(x, y, z, y - 1 + h_)

    def head_room(self, x, f, z):
        top = math.floor(f + 4.3)
        return all(fortcheck.is_open(self.at(x, y, z)) for y in range(math.floor(f) + 1, top + 1))


def check(p, start, L=None):
    t = time.time()
    probs = []
    if L is not None:
        # every step of the roads leads somewhere: the ground ahead at its height or one more, behind one lower
        for (x, z), f in L.stairs.items():
            y = L.height(x, z)
            dx, dz = DIRS[f]
            ahead = L.height(x + dx, z + dz) if L.is_land(x + dx, z + dz) else None
            behind = L.height(x - dx, z - dz) if L.is_land(x - dx, z - dz) else None
            if "stairs" not in p.get(x, y, z):
                continue
            if (x + dx, z + dz) not in L.road:
                # the road turns here: one of the side cells must carry it on
                if any(L.is_land(x + sx, z + sz) and L.height(x + sx, z + sz) in (y, y + 1) for (sx, sz) in ((-dz, dx), (dz, -dx))):
                    continue
            if ahead is None or ahead not in (y, y + 1) or p.get(x + dx, y + 1, z + dz) not in (AIR,) and "stairs" not in p.get(x + dx, y + 1, z + dz):
                probs.append("a step at (%d, %d, %d) facing %s leads into %s" % (x, y, z, f, p.get(x + dx, y + 1, z + dz) if ahead in (y, y + 1) else "a wall (ground %s)" % ahead))
            if behind is None or behind not in (y - 1, y):
                probs.append("a step at (%d, %d, %d) facing %s has a drop of %s behind it" % (x, y, z, f, None if behind is None else y - behind))
    g = fortcheck.Grid(p, FAR)
    g.strict = True
    seen = g.reach(start)
    print("walk: %d places reached of %d (%.1fs)" % (len(seen), len(g.nodes), time.time() - t))
    for (x, y, z, label) in p.targets:
        if not any((x + dx, y + dy, z + dz) in seen for dx in (-1, 0, 1) for dz in (-1, 0, 1) for dy in (-1, 0, 1)):
            probs.append("cannot reach %s at (%d, %d, %d)" % (label, x, y, z))
    for k, m in p.markers.items():
        if m.startswith(("#resident", "#trader", "#copix", "#musician", "#artist")) and not any((k[0] + dx, k[1] + dy, k[2] + dz) in seen
                                                                        for dx in (-1, 0, 1) for dz in (-1, 0, 1) for dy in (0, 1)):
            probs.append("%s cannot be reached at %s" % (m, k))
    # flights of stairs that make you jump
    for (a, b) in g.stair_jumps(seen):
        if L is not None and (a[0], a[2]) in L.stairs:
            continue                                   # off the side of a street's step onto the slope: not a flight
        probs.append("a jump from the stairs at %s to %s" % (a, b))
    # the paintings hang where the game will let them (wall behind every block, room in front)
    sizes = PAINT_SIZES
    ccw = {"south": "east", "north": "west", "east": "north", "west": "south"}
    for (x, y, z), m in p.markers.items():
        if not m.startswith("#painting"):
            continue
        name, face = m[10:-1].split(",")
        w_, h_ = sizes[name]
        ax, az = DIRS[ccw[face]]
        bx, bz = DIRS[OPP[face]]
        for i in range(-(w_ - 1) // 2 if w_ % 2 else -(w_ // 2 - 1), (w_ // 2 + 1) if w_ % 2 == 0 else (w_ // 2 + 1)):
            for j in (range(0, h_) if h_ % 2 == 0 else range(-(h_ // 2), h_ // 2 + 1)):
                cx, cy, cz = x + ax * i, y + j, z + az * i
                if p.get(cx, cy, cz) != AIR:
                    probs.append("painting %s at %s: %s in the way at %s" % (name, (x, y, z), p.get(cx, cy, cz), (cx, cy, cz)))
                if fortcheck.support(p.get(cx + bx, cy, cz + bz)) is None:
                    probs.append("painting %s at %s: no wall behind %s" % (name, (x, y, z), (cx, cy, cz)))
    # Copix walks from his hall down to the market
    tg = TallGrid(p, FAR)
    cop = next(k for k, m in p.markers.items() if m == "#copix")
    tseen = tg.reach((cop[0], cop[1], cop[2])) if (cop[0], cop[1], cop[2]) in tg.nodes else set()
    if not any((x, MARKET_Y + 1, z) in tseen for x in range(-4, 5) for z in range(-34, -26)):
        probs.append("Copix cannot walk from his hall to the market (%d places for him)" % len(tseen))
    print("checks %.1fs" % (time.time() - t))
    return probs, seen


# ------------------------------------------------------------------ export

def export(p, base):
    os.makedirs(OUT, exist_ok=True)
    cols = {}
    for (x, y, z), st in p.b.items():
        if st == AIR:
            continue
        cols.setdefault((x, z), []).append((y, st))
    palette, index = [], {}

    def ix(st):
        if st not in index:
            index[st] = len(palette)
            palette.append(st)
        return index[st]
    out = []
    for (x, z), lst in sorted(cols.items()):
        lst.sort()
        runs = []
        for y, st in lst:
            i = ix(st)
            if runs and runs[-1][1] == i and runs[-1][0] + runs[-1][2] == y:
                runs[-1][2] += 1
            else:
                runs.append([y, i, 1])
        b = base.get((x, z))
        row = [x, z, ix(b) if b else -1]
        for r in runs:
            row += r
        out.append(row)
    xs = [k[0] for k in cols]
    zs = [k[1] for k in cols]
    ys = [k[1] for k in p.b]
    data = {"name": "tortuga", "palette": palette, "cols": out, "markers": [[x, y, z, m] for (x, y, z), m in sorted(p.markers.items())],
            "bounds": [min(xs), min(ys), min(zs), max(xs), max(ys), max(zs)]}
    path = os.path.join(OUT, "tortuga.json.gz")
    raw = json.dumps(data, separators=(",", ":")).encode()
    with gzip.open(path, "wb", compresslevel=9) as f:
        f.write(raw)
    return path, len(out), len(palette), os.path.getsize(path), data["bounds"]


# ------------------------------------------------------------------ previews

def color_of(st):
    n = fortcheck.name(st)
    table = [("water", (50, 96, 170)), ("sand", (222, 208, 160)), ("grass", (96, 150, 64)), ("leaves", (50, 120, 40)), ("moss", (90, 130, 50)),
             ("dirt", (130, 96, 66)), ("podzol", (110, 80, 50)), ("path", (150, 124, 80)), ("gravel", (130, 126, 122)), ("mud", (140, 110, 86)),
             ("calcite", (230, 228, 220)), ("bone", (226, 222, 200)), ("diorite", (200, 200, 200)), ("magma", (200, 80, 30)), ("shroomlight", (250, 170, 80)),
             ("deepslate", (70, 70, 76)), ("blackstone", (50, 44, 50)), ("cobble", (120, 120, 120)), ("stone_brick", (126, 126, 126)), ("andesite", (136, 136, 138)),
             ("tuff", (110, 110, 100)), ("stone", (125, 125, 125)), ("dark_oak", (66, 44, 26)), ("spruce", (110, 80, 50)), ("oak", (160, 130, 80)),
             ("jungle", (150, 110, 70)), ("birch", (200, 190, 140)), ("mangrove", (120, 50, 50)), ("red_wool", (160, 39, 34)), ("black_wool", (20, 21, 25)),
             ("white_wool", (233, 236, 236)), ("blue_wool", (53, 57, 157)), ("yellow_wool", (240, 190, 40)), ("wool", (200, 200, 200)),
             ("terracotta", (170, 90, 70)), ("gold", (246, 208, 61)), ("doubloon", (240, 190, 60)), ("glass", (180, 210, 230)), ("iron", (160, 160, 170)),
             ("brick", (150, 80, 60)), ("cannon", (40, 40, 44)), ("lantern", (250, 200, 100)), ("campfire", (240, 120, 40)), ("carpet", (160, 40, 40)),
             ("log", (100, 74, 46)), ("planks", (150, 110, 70)), ("barrel", (120, 86, 50)), ("chest", (150, 110, 50)), ("hay", (200, 170, 50)),
             ("granite", (150, 106, 90)), ("ladder", (150, 120, 70)), ("chain", (60, 60, 70)), ("skull", (220, 220, 210)), ("scaffold", (200, 170, 100))]
    for k, c in table:
        if k in n:
            return c
    return mf.color_of(st)


def topdown(p, path, scale=4):
    from PIL import Image
    tops = {}
    for (x, y, z), st in p.b.items():
        if st == AIR or st == "minecraft:cave_air":
            continue
        if (x, z) not in tops or y > tops[(x, z)][0]:
            tops[(x, z)] = (y, st)
    n = 2 * N + 1
    img = Image.new("RGB", (n * scale, n * scale), (30, 70, 120))
    px = img.load()
    for (x, z), (y, st) in tops.items():
        c = color_of(st)
        k = 0.65 + 0.35 * min(1.0, max(0.0, (y + 10) / 70.0))
        cc = tuple(int(v * k) for v in c)
        for a in range(scale):
            for b in range(scale):
                px[(x + N) * scale + a, (z + N) * scale + b] = cc
    img.save(path)
    return path


def views(p, outdir="/tmp/tortuga"):
    import shipview
    os.makedirs(outdir, exist_ok=True)
    paths = [topdown(p, os.path.join(outdir, "top.png"))]
    # close views of districts (surface blocks only: what can be seen)
    vis = {}
    for (x, y, z), st in p.b.items():
        if st in (AIR, "minecraft:cave_air"):
            continue
        if y < -2:
            continue
        exposed = any(p.get(x + dx, y + dy, z + dz) in (AIR, WATER, "minecraft:cave_air") or fortcheck.is_open(p.get(x + dx, y + dy, z + dz))
                      for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, 0, 1), (0, 0, -1)))
        if exposed:
            vis[(x, y, z)] = st
    for name, box, yaw, pitch, sc in (("lair", (-40, -100, 40, -56), 200, 30, 6), ("market", (-50, -52, 35, -20), 200, 32, 6),
                                       ("harbour", (-50, -10, 50, 70), 200, 35, 4), ("skull", (-52, 72, -10, 112), 330, 15, 6),
                                       ("all", (-N, -N, N, N), 200, 40, 2)):
        cells = {k: v for k, v in vis.items() if box[0] <= k[0] <= box[2] and box[1] <= k[2] <= box[3]}
        path = os.path.join(outdir, name + ".png")
        shipview.render(cells, path, color_of, yaw=yaw, pitch=pitch, scale=sc)
        paths.append(path)
    # the cabaret cut open above its first floor, to see the stage
    cut = {}
    for (x, y, z), st in p.b.items():
        if -34 <= x <= -4 and -30 <= z <= -4 and 3 <= y <= 11 and st not in (AIR, "minecraft:cave_air"):
            cut[(x, y, z)] = st
    path = os.path.join(outdir, "cabaret_in.png")
    shipview.render(cut, path, color_of, yaw=20, pitch=50, scale=9)
    paths.append(path)
    cells = {k: v for k, v in vis.items() if -40 <= k[0] <= 0 and -32 <= k[2] <= 0}
    path = os.path.join(outdir, "cabaret.png")
    shipview.render(cells, path, color_of, yaw=20, pitch=28, scale=8)
    paths.append(path)
    return paths


if __name__ == "__main__":
    p, L, base = build()
    if "--nocheck" not in sys.argv:
        start = (0, 2, -6)
        probs, seen = check(p, start, L)
        print("problems:", len(probs))
        for x in probs[:80]:
            print("   ", x)
    print(export(p, base))
    if "--preview" in sys.argv:
        print(views(p))
