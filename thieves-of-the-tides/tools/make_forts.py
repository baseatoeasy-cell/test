"""
Navy forts, level 1 (outpost) to 10 (legendary fortress), each level built on top of the one before (v2, 24/11).

The site is laid out once for level 10 and every building has its own place, so a level never lands on another's
work: when a level replaces something (the palisade by stone walls, the hut by the commandery, the commandery by the
keep) it knocks the old one down first. Every level must pass tools/fortcheck.py: a 2-block-tall player walks in from
the land and reaches the officer, every tower top, every room, every wall-walk and every gun; every gun fires clear
out to sea; nothing floats.

Fort space: x east, z south, y up; y = 0 is the courtyard floor; the sea is NORTH (-z), the gate SOUTH.
Markers: "#officer", "#guard", "#reward", "#banner_wall[facing=..]", "#banner[rotation=..]".
Blocks of other mods: "mod:block[...]|minecraft:fallback" (the game uses the fallback when the mod is missing).

Usage: python3 make_forts.py [--preview]
"""
import json
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fortcheck  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
OUT = os.path.join(ROOT, "src/main/resources/data/thieves_tides/forts")
AIR = "minecraft:air"
CANNON = "thieves_tides:pirate_cannon"

NAMES = {1: "outpost", 2: "stockade", 3: "redoubt", 4: "fortlet", 5: "fortress", 6: "stronghold", 7: "citadel",
         8: "great_citadel", 9: "bastion_citadel", 10: "legendary"}


def h(x, y, z, salt=0):
    n = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ (salt * 2654435761)
    n = (n ^ (n >> 13)) * 1274126177
    return ((n ^ (n >> 16)) & 0xFFFFFF) / float(0xFFFFFF)


def pick(mix, x, y, z, salt=0):
    total = sum(w for _, w in mix)
    r = h(x, y, z, salt) * total
    for st, w in mix:
        r -= w
        if r <= 0:
            return st
    return mix[-1][0]


def mod(st, fallback):
    return st + "|" + fallback


STONE = [("minecraft:stone_bricks", 62), ("minecraft:mossy_stone_bricks", 10), ("minecraft:cracked_stone_bricks", 12),
         ("minecraft:andesite", 6), ("minecraft:cobblestone", 6), ("minecraft:tuff", 4)]
STONE_BASE = [("minecraft:cobblestone", 45), ("minecraft:mossy_cobblestone", 20), ("minecraft:stone_bricks", 20),
              ("minecraft:andesite", 15)]
DARK = [("minecraft:deepslate_bricks", 55), ("minecraft:cracked_deepslate_bricks", 15), ("minecraft:deepslate_tiles", 20),
        ("minecraft:polished_deepslate", 10)]
KEEP = [("minecraft:deepslate_bricks", 30), ("minecraft:stone_bricks", 40), ("minecraft:cracked_deepslate_bricks", 10),
        ("minecraft:polished_deepslate", 10), ("minecraft:mossy_stone_bricks", 10)]
# no soil a tree could take root in (worldgen decorates after the structures)
DIRT = [("minecraft:dirt_path", 40), ("minecraft:gravel", 25), ("minecraft:packed_mud", 25), ("minecraft:mud_bricks", 10)]
PAVE = [("minecraft:stone_bricks", 35), ("minecraft:cobblestone", 20), ("minecraft:polished_andesite", 20),
        ("minecraft:andesite", 10), ("minecraft:mossy_cobblestone", 8), ("minecraft:gravel", 7)]
DIRT_NAMES = [m for m, _ in DIRT]
PLANKS = "minecraft:spruce_planks"
LOG = "minecraft:spruce_log[axis=y]"
FENCE = "minecraft:spruce_fence"
SACK = mod("supplementaries:sack", "minecraft:barrel[facing=up]")
CRATE = "minecraft:barrel[facing=up]"
LANTERN = "minecraft:lantern[hanging=false]"
HANG = "minecraft:lantern[hanging=true]"

DIRS = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}


class Plan:
    def __init__(self):
        self.b = {}
        self.markers = {}
        self.targets = []       # (x, y, z, label): places the player must reach
        self.towers = {}        # name -> (args, kwargs): rebuilt over walls that are raised later
        self.soft = set()       # merlons, parapets, palisade tips: opened when a gun fires through them
        self.rings = {}         # name -> (cells, thickness, height)
        self.accesses = []      # (x, ring) columns going down from the inner wall-walk onto a bastion
        self.flights = []       # (x, y, z, facing): top steps of flights of stairs (the checker wants a landing ahead)
        self.guns = []          # (ring, positions, facing): wall guns put back each time a wall is raised
        self.fixtures = []      # lights put by illuminate(): {pos: state}, taken away when something is built there

    def copy(self):
        p = Plan()
        p.b = dict(self.b)
        p.markers = dict(self.markers)
        p.targets = list(self.targets)
        p.towers = dict(self.towers)
        p.soft = set(self.soft)
        p.rings = dict(self.rings)
        p.accesses = list(self.accesses)
        p.flights = list(self.flights)
        p.guns = list(self.guns)
        p.fixtures = [dict(f) for f in self.fixtures]
        return p

    def set(self, x, y, z, st):
        self.b[(x, y, z)] = st
        self.soft.discard((x, y, z))

    def get(self, x, y, z):
        return self.b.get((x, y, z), AIR)

    def clear(self, x, y, z):
        if (x, y, z) in self.b:
            self.b[(x, y, z)] = AIR
        self.soft.discard((x, y, z))

    def mark(self, x, y, z, m):
        self.markers[(x, y, z)] = m

    def target(self, x, y, z, label):
        self.targets.append((x, y, z, label))

    def drop_targets(self, word):
        self.targets = [t for t in self.targets if word not in t[3]]

    def fill(self, x0, y0, z0, x1, y1, z1, st=None, mix=None, salt=0):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, pick(mix, x, y, z, salt) if mix else st)

    def empty(self, x0, y0, z0, x1, y1, z1, keep=lambda st: False):
        """Knock down a volume (and its markers and targets)."""
        xa, xb, ya, yb, za, zb = min(x0, x1), max(x0, x1), min(y0, y1), max(y0, y1), min(z0, z1), max(z0, z1)
        for x in range(xa, xb + 1):
            for y in range(ya, yb + 1):
                for z in range(za, zb + 1):
                    if self.get(x, y, z) != AIR and not keep(self.get(x, y, z)):
                        self.clear(x, y, z)
                    self.markers.pop((x, y, z), None)
        self.targets = [t for t in self.targets if not (xa <= t[0] <= xb and ya <= t[1] <= yb and za <= t[2] <= zb)]

    def drop_fixtures(self, x0, y0, z0, x1, y1, z1):
        """Lights in the way of a new building come down (whole: a post with its lantern)."""
        keep = []
        for f in self.fixtures:
            if any(min(x0, x1) <= k[0] <= max(x0, x1) and min(y0, y1) <= k[1] <= max(y0, y1) and min(z0, z1) <= k[2] <= max(z0, z1)
                   for k in f):
                for k, st in f.items():
                    if self.get(*k) == st:
                        self.clear(*k)
            else:
                keep.append(f)
        self.fixtures = keep

    def assert_free(self, x0, y0, z0, x1, y1, z1, what):
        self.drop_fixtures(x0, y0, z0, x1, y1, z1)
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(max(1, min(y0, y1)), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    if self.get(x, y, z) != AIR:
                        raise AssertionError("%s: %s already at %s" % (what, self.get(x, y, z), (x, y, z)))

    def solid(self):
        return {k: v for k, v in self.b.items() if v != AIR}


# ------------------------------------------------------------------ shapes

def poly_cells(points):
    xs = [q[0] for q in points]
    zs = [q[1] for q in points]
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


def in_rings(p, x, z):
    return any((x, z) in cells for (cells, _, _) in p.rings.values())


def wall_at(p, x, z):
    for (cells, t, _) in p.rings.values():
        d = depth(cells)
        if (x, z) in d and d[(x, z)] <= t:
            return True
    return False


def wall(p, name, cells, thickness, height, mix=STONE, salt=0):
    """Curtain wall on the edge of an enclosure: solid to `height`, a wall-walk on top, merlons on the outer row."""
    p.rings[name] = (cells, thickness, height)
    d = depth(cells)
    for (x, z), k in d.items():
        if k > thickness:
            continue
        p.markers.pop((x, height + 1, z), None)
        p.set(x, 0, z, pick(STONE_BASE, x, 0, z, salt))
        for y in range(1, height + 1):
            p.set(x, y, z, pick(STONE_BASE if y == 1 else mix, x, y, z, salt))
        for y in range(height + 1, height + 5):
            p.clear(x, y, z)
        if k == 1 and (x + z) % 2 == 0:
            p.set(x, height + 1, z, pick(mix, x, height + 1, z, salt + 7))
            p.soft.add((x, height + 1, z))
    return d


def ground(p, cells, mix, salt=0):
    for (x, z) in cells:
        if p.get(x, 0, z) == AIR or p.get(x, 0, z).split("[")[0] in DIRT_NAMES:
            p.set(x, 0, z, pick(mix, x, 0, z, salt))


def tower(p, name, cx, cz, r, height, mix=STONE, roof=None, floors=(), salt=0, gun=None, door=True, batter=True):
    """A round tower: hollow, floors, a ladder against its wall from the ground to the top, a platform on top with merlons
    (or, with a roof, a loggia under a pointed roof), maybe a gun on top, a door towards the middle of the fort."""
    prev = p.towers.get(name)
    if prev:
        # the old roof (a smaller or lower tower before) comes off first
        _, pcx, pcz, pr, ph = prev[0]
        for (x, z) in circle(pcx, pcz, pr + 0.6):
            for y in range(ph + 1, ph + 4 + int(pr * 2) + 4):
                st = p.get(x, y, z)
                if prev[1].get("roof") and st.split("[")[0] == prev[1]["roof"] or st == FENCE:
                    p.clear(x, y, z)
            p.markers.pop((x, ph + 4 + int(pr * 2) + 2, z), None)
        for k in [k for k, m in p.markers.items() if m.startswith("#banner[") and (k[0] + 0.5 - pcx) ** 2 + (k[2] + 0.5 - pcz) ** 2 < 1.5]:
            del p.markers[k]
    p.towers[name] = ((name, cx, cz, r, height), dict(mix=mix, roof=roof, floors=floors, salt=salt, gun=gun, door=door, batter=batter))
    cells = circle(cx, cz, r)
    d = depth(cells)
    top = height
    for (x, z), k in d.items():
        for y in range(0, top + 1):
            if k == 1:
                p.set(x, y, z, pick(STONE_BASE if y <= 1 else mix, x, y, z, salt))
            else:
                p.set(x, y, z, pick(PAVE, x, y, z) if y == 0 else (PLANKS if y == top or y in floors else AIR))
        for y in range(top + 1, top + 14):
            p.clear(x, y, z)
            p.markers.pop((x, y, z), None)
    if roof:
        for (x, z), k in d.items():
            if k == 1 and (x + z) % 2 == 0:
                for y in (top + 1, top + 2):
                    p.set(x, y, z, pick(mix, x, y, z, salt + 5))
        conical_roof(p, top + 3, roof, cx, cz, r)
    else:
        for (x, z), k in d.items():
            if k == 1 and (x + z) % 2 == 0:
                p.set(x, top + 1, z, pick(mix, x, top + 1, z, salt + 3))
                p.soft.add((x, top + 1, z))
    # the way in: a door on the side facing the middle of the fort, a passage through any wall mass behind it
    ddx, ddz = (1 if cx < 0 else -1, 0) if abs(cx) >= abs(cz) else (0, 1 if cz < 0 else -1)
    if door:
        x, z = int(math.floor(cx)), int(math.floor(cz))
        while d.get((x, z), 0) > 1:
            x, z = x + ddx, z + ddz
        for _ in range(12):
            for y in (1, 2):
                p.clear(x, y, z)
            p.set(x, 0, z, pick(PAVE, x, 0, z))
            nx, nz = x + ddx, z + ddz
            if (nx, nz) not in d and not wall_at(p, nx, nz):
                break
            x, z = nx, nz
    lx, lz, face = ladder_spot(d, cx, cz, ddx if door else 0, ddz if door else 1)
    for y in range(1, top + 1):
        p.set(lx, y, lz, "minecraft:ladder[facing=%s]" % face)
    spots = [c for c, k in d.items() if k > 1 and c != (lx, lz)]
    if gun:
        gx, gz = DIRS[gun]
        rim = sorted((c for c, k in d.items() if k == 1), key=lambda c: -((c[0] + 0.5 - cx) * gx + (c[1] + 0.5 - cz) * gz))
        ring = foot = None
        for c in rim[:4]:
            f = (c[0] - gx, c[1] - gz)
            if d.get(f, 1) > 1 and f != (lx, lz):
                ring, foot = c, f
                break
        if ring:
            for y in (top + 1, top + 2):
                p.clear(ring[0], y, ring[1])
            cannon(p, ring[0], top + 1, ring[1], gun)
            for t in (1, 2):                         # an embrasure through the loggia or the merlons in front
                c = (ring[0] + gx * t, ring[1] + gz * t)
                if c in d:
                    for y in (top + 1, top + 2):
                        p.clear(c[0], y, c[1])
            spots = [c for c in spots if c != foot]
    if spots:
        far = max(spots, key=lambda c: (c[0] - lx) ** 2 + (c[1] - lz) ** 2)
        p.drop_targets("top of tower %s" % name)
        p.target(far[0], top + 1, far[1], "top of tower %s" % name)
        # a lookout post: supplies against the wall, a lantern
        side = [c for c in spots if c != far and any(d.get((c[0] + dx, c[1] + dz)) == 1 for dx, dz in DIRS.values())
                and abs(c[0] - lx) + abs(c[1] - lz) > 1]
        if len(spots) >= 6 and side:
            c = min(side, key=lambda c: (c[0] - far[0]) ** 2 + (c[1] - far[1]) ** 2 + 0.01 * (c[0] * 7 + c[1]))
            if c != far:
                p.set(c[0], top + 1, c[1], SACK if h(c[0], top, c[1]) > 0.5 else CRATE)
        if roof and r >= 3 and (int(math.floor(cx)), int(math.floor(cz))) != far:
            p.set(int(math.floor(cx)), top + 2, int(math.floor(cz)), HANG)
        else:
            merlons = sorted(c for c, k in d.items() if k == 1 and (c[0] + c[1]) % 2 == 0 and p.get(c[0], top + 1, c[1]) != AIR)
            if merlons:
                m = merlons[len(merlons) // 3]
                p.set(m[0], top + 2, m[1], LANTERN)
    if batter and r >= 2.2:
        for (x, z) in circle(cx, cz, r + 0.8):
            if (x, z) in cells or in_rings(p, x, z) or p.get(x, 1, z) != AIR or p.get(x, 0, z) != AIR:
                continue
            p.set(x, 0, z, pick(STONE_BASE, x, 0, z, salt + 1))
    return d


def ladder_spot(d, cx, cz, ddx, ddz):
    """An inner cell against the ring, on the far side from the door; the ladder faces into the tower."""
    best = None
    for (x, z), k in d.items():
        if k == 1:
            continue
        for nm, (dx, dz) in DIRS.items():
            if d.get((x + dx, z + dz)) == 1:
                score = -((x + 0.5 - cx) * ddx + (z + 0.5 - cz) * ddz) * 10 - abs(x + 0.5 - cx) - abs(z + 0.5 - cz)
                if best is None or score > best[0]:
                    best = (score, x, z, OPP[nm])
    return best[1], best[2], best[3]


def conical_roof(p, y0, mat, cx, cz, r):
    rr = r + 0.5
    y = y0
    last = None
    while rr > 0.45:
        course = circle(cx, cz, rr)
        if not course:
            break
        for (x, z) in course:                        # full courses: every course rests on the one below
            p.set(x, y, z, mat)
        last = min(course, key=lambda c: (c[0] + 0.5 - cx) ** 2 + (c[1] + 0.5 - cz) ** 2)
        rr -= 0.5
        y += 1
    x, z = last
    p.set(x, y, z, FENCE)
    p.set(x, y + 1, z, FENCE)
    p.mark(x, y + 2, z, "#banner[rotation=0]")


def walk_through(p, ring_name):
    """Wall-walks pass through the towers standing on them: a floor inside at wall height, doorways both sides."""
    cells, t, H = p.rings[ring_name]
    wd = depth(cells)
    for (args, kw) in p.towers.values():
        _, cx, cz, r, hgt = args
        tc = circle(cx, cz, r)
        td = depth(tc)
        if not any(c in wd and wd[c] <= t for c in tc) or hgt < H + 3:
            continue
        for (x, z), k in td.items():
            if k > 1 and not p.get(x, H, z).startswith("minecraft:ladder"):
                p.set(x, H, z, PLANKS)
        for (x, z), k in td.items():
            if k != 1:
                continue
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                o = (x + dx, z + dz)
                if o in tc or o not in wd or wd[o] > t or wd[o] < 2:
                    continue
                # march into the tower from the wall-walk, opening its wall until the inside
                path, c = [], (x, z)
                while c in td and td[c] == 1 and len(path) < 4:
                    path.append(c)
                    c = (c[0] - dx, c[1] - dz)
                if c not in td or td[c] == 1:
                    continue
                if any(holds_ladder(p, q[0], y, q[1]) for q in path for y in (H + 1, H + 2)):
                    continue
                for q in path:
                    p.set(q[0], H, q[1], pick(STONE, q[0], H, q[1]))
                    for y in (H + 1, H + 2):
                        p.clear(q[0], y, q[1])


def holds_ladder(p, x, y, z):
    """True if a ladder hangs on this block."""
    for nm, (dx, dz) in DIRS.items():
        st = p.get(x + dx, y, z + dz)
        if st.startswith("minecraft:ladder") and "facing=%s" % nm in st:
            return True
    return False


def cannon(p, x, y, z, facing):
    dx, dz = DIRS[facing]
    p.set(x, y, z, "%s[facing=%s,part=head]" % (CANNON, facing))
    p.set(x - dx, y, z - dz, "%s[facing=%s,part=foot]" % (CANNON, facing))


def wall_guns(p, ring_name, xs, facing="north"):
    """Guns on the wall-walk: muzzle in the merlon row, the tail behind it, the inner row left free to walk."""
    cells, t, H = p.rings[ring_name]
    d = depth(cells)
    dx, dz = DIRS[facing]
    for a in xs:
        line = [c for c, k in d.items() if k == 1 and (c[0] == a if dz else c[1] == a)]
        if not line:
            continue
        head = max(line, key=lambda c: c[0] * dx + c[1] * dz)
        foot = (head[0] - dx, head[1] - dz)
        if d.get(foot) != 2:
            continue
        for y in (H + 1, H + 2):
            p.clear(head[0], y, head[1])
            p.clear(foot[0], y, foot[1])
        cannon(p, head[0], H + 1, head[1], facing)


def wall_stairs(p, ring_name, x, z, direction):
    """Stairs up to the wall-walk along the inner face: `height` steps from (x, z) towards `direction`."""
    cells, t, H = p.rings[ring_name]
    dx, dz = DIRS[direction]
    for i in range(H):
        sx, sz = x + dx * i, z + dz * i
        y = 1 + i
        for yy in range(1, y):
            p.set(sx, yy, sz, pick(STONE, sx, yy, sz))
        p.set(sx, y, sz, "minecraft:stone_brick_stairs[facing=%s,half=bottom]" % direction)
        for yy in range(y + 1, y + 4):
            p.clear(sx, yy, sz)
    lx, lz = x + dx * (H - 1), z + dz * (H - 1)
    p.flights = [f for f in p.flights if (f[0], f[2]) != (lx, lz)]
    p.flights.append((lx, H, lz, direction))
    p.drop_targets("stairs %s %d" % (ring_name, x))
    p.target(lx, H + 1, lz, "stairs %s %d" % (ring_name, x))


def bastion_access(p):
    """From the inner wall-walk down onto the bastions: an opening in the merlons and steps down to the platform."""
    if not p.accesses or "inner" not in p.rings:
        return
    cells, t, H = p.rings["inner"]
    wd = depth(cells)
    for x in p.accesses:
        zk1 = min(z for (xx, z), k in wd.items() if xx == x and k == 1)
        for y in (H + 1, H + 2):
            p.clear(x, y, zk1)
        for i, y in enumerate(range(H, 3, -1)):
            z = zk1 - 1 - i
            for yy in range(1, y):
                p.set(x, yy, z, pick(STONE, x, yy, z))
            p.set(x, y, z, "minecraft:stone_brick_stairs[facing=south,half=bottom]")
            for yy in range(y + 1, y + 4):
                p.clear(x, yy, z)
        p.flights = [f for f in p.flights if (f[0], f[2]) != (x, zk1 - 1)]
        p.flights.append((x, H, zk1 - 1, "south"))


def open_fire_lines(p):
    """Merlons and parapets in front of a muzzle are taken away (an embrasure)."""
    for (x, y, z), st in list(p.b.items()):
        if not st.startswith(CANNON) or "part=head" not in st:
            continue
        f = st[st.index("facing=") + 7:].split(",")[0].split("]")[0]
        dx, dz = DIRS[f]
        for t in range(1, 70):
            c = (x + dx * t, y, z + dz * t)
            if c in p.soft:
                p.clear(*c)


def house(p, name, x0, z0, x1, z1, floors=1, lower=STONE, upper=PLANKS, frame="minecraft:stripped_spruce_log",
          roof="minecraft:spruce_stairs", roof_slab="minecraft:spruce_slab[type=bottom]", roof_block=PLANKS,
          door=("south", None), along="x", inside=None, floor=PLANKS, replace=False):
    """A house: stone ground floor, timber-framed floors above, windows, a door, a gable roof, a ladder upstairs."""
    fh = 4
    top = floors * fh
    roof_h = (min(x1 - x0, z1 - z0) + 1) // 2 + 2
    if replace:
        p.empty(x0 - 1, 1, z0 - 1, x1 + 1, top + roof_h, z1 + 1)
    else:
        p.assert_free(x0 - 1, 1, z0 - 1, x1 + 1, top + roof_h, z1 + 1, name)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            corner = x in (x0, x1) and z in (z0, z1)
            p.set(x, 0, z, floor if not edge else pick(STONE_BASE, x, 0, z))
            for y in range(1, top + 1):
                if not edge:
                    p.set(x, y, z, AIR if y % fh else floor)
                elif corner:
                    p.set(x, y, z, pick(lower, x, y, z) if y <= fh else frame + "[axis=y]")
                elif y <= fh:
                    p.set(x, y, z, pick(lower, x, y, z))
                elif y % fh == 0:
                    p.set(x, y, z, frame + ("[axis=x]" if z in (z0, z1) else "[axis=z]"))
                else:
                    p.set(x, y, z, upper)
    for y in [fh * f + 2 for f in range(floors)]:
        for x in range(x0 + 2, x1 - 1, 3):
            for z in (z0, z1):
                p.set(x, y, z, "minecraft:glass_pane")
        for z in range(z0 + 2, z1 - 1, 3):
            for x in (x0, x1):
                p.set(x, y, z, "minecraft:glass_pane")
    side, at = door
    if side in ("south", "north"):
        dz_ = z1 if side == "south" else z0
        dx_ = at if at is not None else (x0 + x1) // 2
        nx, nz = dx_ + 1, dz_
    else:
        dx_ = x1 if side == "east" else x0
        dz_ = at if at is not None else (z0 + z1) // 2
        nx, nz = dx_, dz_ + 1
    p.set(dx_, 1, dz_, "minecraft:spruce_door[facing=%s,half=lower,hinge=left,open=false]" % side)
    p.set(dx_, 2, dz_, "minecraft:spruce_door[facing=%s,half=upper,hinge=left,open=false]" % side)
    p.set(nx, 2, nz, mod("supplementaries:notice_board[facing=%s]" % side, "minecraft:spruce_planks"))
    if floors > 1:
        for y in range(1, top):
            p.set(x0 + 1, y, z0 + 1, "minecraft:ladder[facing=south]")
        for f in range(1, floors):
            p.target((x0 + x1) // 2 + 1, f * fh + 1, (z0 + z1) // 2, "upper floor %d of %s" % (f, name))
    p.target((x0 + x1) // 2, 1, (z0 + z1) // 2, "inside %s" % name)
    gable(p, x0, x1, z0, z1, top + 1, roof, roof_slab, roof_block, along=along)
    if inside:
        inside(p)


def gable(p, x0, x1, z0, z1, y0, mat, slab, block, along="x", overhang=1):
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
                    if x in (x0, x1):
                        for z in range(za + 1, zb):
                            p.set(x, y, z, block)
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
                    if z in (z0, z1):
                        for x in range(xa + 1, xb):
                            p.set(x, y, z, block)


def lantern_post(p, x, z, y=1, height=2):
    if y == 1 and p.get(x, 0, z) == AIR:
        p.set(x, 0, z, pick(STONE_BASE, x, 0, z))
    for yy in range(y, y + height):
        p.set(x, yy, z, FENCE)
    p.set(x, y + height, z, LANTERN)


def flagpole(p, x, z, y, height):
    for yy in range(y, y + height):
        p.set(x, yy, z, FENCE)
    p.mark(x, y + height, z, "#banner[rotation=8]")


def bastion(p, name, pts, top, guns, avoid):
    """A gun platform: solid stone to `top`, a parapet on its edge (embrasures opened by the guns)."""
    bc = poly_cells(pts) - avoid
    bd = depth(poly_cells(pts))
    for (x, z) in bc:
        k = bd.get((x, z), 1)
        for y in range(0, top + 1):
            p.set(x, y, z, pick(STONE_BASE if y <= 1 else STONE, x, y, z, 13))
        for y in range(top + 1, top + 4):
            p.clear(x, y, z)
        if k == 1:
            p.set(x, top + 1, z, pick(STONE, x, top + 1, z, 17) if (x + z) % 2 == 0 else "minecraft:stone_brick_wall")
            p.soft.add((x, top + 1, z))
    for (x, z) in bc:
        if any((x + dx, z + dz) in avoid for dx, dz in DIRS.values()) and (x, top + 1, z) in p.soft:
            p.clear(x, top + 1, z)                  # no parapet against the fort: you walk on from its wall
    for (x, z, f) in guns:
        cannon(p, x, top + 1, z, f)
    inner = sorted(c for c in bc if bd.get(c, 1) > 2)
    if inner:
        c = inner[len(inner) // 2]
        p.target(c[0], top + 1, c[1], "bastion %s" % name)
        p.mark(c[0], top + 1, c[1], "#guard")
    return bc


def stair_flight(p, x, z, direction, y0, steps, mat="minecraft:stone_brick_stairs", support=STONE):
    dx, dz = DIRS[direction]
    for i in range(steps):
        sx, sz = x + dx * i, z + dz * i
        y = y0 + i
        for yy in range(1, y):
            p.set(sx, yy, sz, pick(support, sx, yy, sz))
        p.set(sx, y, sz, "%s[facing=%s,half=bottom]" % (mat, direction))
        for yy in range(y + 1, y + 4):
            p.clear(sx, yy, sz)
    if steps > 1:
        p.flights.append((x + dx * (steps - 1), y0 + steps - 1, z + dz * (steps - 1), direction))


def crates(p, spots):
    kinds = [CRATE, SACK, "minecraft:barrel[facing=north]", "minecraft:hay_block", SACK]
    for i, (x, y, z) in enumerate(spots):
        p.set(x, y, z, kinds[i % len(kinds)])


def watchtower(p, tx, tz, hgt, ladder_side, name, roof="minecraft:spruce_stairs", roof_slab="minecraft:spruce_slab[type=bottom]",
               roof_block=PLANKS):
    """Wooden watchtower: four posts, a plank spine with the ladder on its outer face, a railed platform, a roof."""
    dx, dz = DIRS[ladder_side]
    for x in (tx - 1, tx + 1):
        for z in (tz - 1, tz + 1):
            for y in range(1, hgt + 3):
                p.set(x, y, z, LOG)
    sx, sz = tx + dx, tz + dz
    for y in range(1, hgt):
        p.set(sx, y, sz, PLANKS)
    lx, lz = sx + dx, sz + dz
    for y in range(1, hgt + 1):
        p.set(lx, y, lz, "minecraft:ladder[facing=%s]" % ladder_side)
    p.fill(tx - 1, hgt, tz - 1, tx + 1, hgt, tz + 1, PLANKS)
    for x in range(tx - 1, tx + 2):
        for z in range(tz - 1, tz + 2):
            if (x, z) in ((tx, tz), (sx, sz)) or (x in (tx - 1, tx + 1) and z in (tz - 1, tz + 1)):
                continue
            p.set(x, hgt + 1, z, FENCE)
    gable(p, tx - 1, tx + 1, tz - 1, tz + 1, hgt + 3, roof, roof_slab, roof_block)
    p.target(tx, hgt + 1, tz, "watchtower %s" % name)
    return (sx, sz)


# ------------------------------------------------------------------ the site

PALISADE = [(-11, -9), (7, -10), (11, -6), (11, 8), (5, 11), (-8, 11), (-12, 3)]
RING = [(-14, -12), (12, -13), (15, -10), (15, 11), (11, 14), (-11, 14), (-14, 10)]
OUTER = [(-26, -24), (17, -27), (27, -18), (27, 20), (14, 28), (-20, 27), (-27, 10)]
SEA_Z = -1      # the checker's land begins here (the sea is north of it)
WALL_GUNS = (-6, -2, 2, 6)


def level1(p):
    """Outpost: a log palisade on an irregular plan with a gun platform behind it, two watchtowers, the officer's hut, a camp."""
    cells = poly_cells(PALISADE)
    ground(p, cells, DIRT, 1)
    d = depth(cells)
    gate = {(x, z) for (x, z) in d if -2 <= x <= 0 and z >= 9}
    for (x, z), k in d.items():
        if k != 1 or (x, z) in gate:
            continue
        top = 3 + (1 if h(x, 0, z, 5) > 0.55 else 0)
        for y in range(1, top + 1):
            p.set(x, y, z, LOG if h(x, y, z, 2) > 0.25 else "minecraft:stripped_spruce_log[axis=y]")
        p.set(x, top + 1, z, FENCE)
        p.soft.add((x, top + 1, z))
    # gate posts and lintel
    for x in (-3, 1):
        for z in [zz for (xx, zz), k in d.items() if xx == x and k == 1 and zz >= 8]:
            for y in range(1, 6):
                p.set(x, y, z, LOG)
    for x in range(-2, 1):
        zs = [zz for (xx, zz), k in d.items() if xx == x and k == 1 and zz >= 8]
        for z in zs:
            p.set(x, 5, z, "minecraft:spruce_log[axis=x]")
            p.set(x, 0, z, "minecraft:dirt_path")
    lantern_post(p, -4, 13)
    lantern_post(p, 2, 13)

    # the gun platform behind the north palisade (the palisade lowered to a breastwork in front of the guns)
    p.fill(0, 1, -9, 6, 1, -6, PLANKS)
    stair_flight(p, 3, -5, "north", 1, 1, mat="minecraft:spruce_stairs", support=[(PLANKS, 1)])
    for gx in (1, 5):
        cannon(p, gx, 2, -9, "north")
        for x in range(gx - 1, gx + 2):
            for z in (-11, -10):
                if d.get((x, z)) == 1:
                    for y in range(2, 7):
                        p.clear(x, y, z)
    crates(p, [(6, 2, -6), (0, 2, -6)])
    watchtower(p, 8, -5, 6, "south", "north-east")
    watchtower(p, -8, 7, 5, "north", "south-west")

    def hut_inside(q):
        q.set(-7, 1, -6, "minecraft:lectern[facing=south]")
        q.set(-6, 1, -6, "minecraft:cartography_table")
        q.set(-4, 1, -6, mod("supplementaries:globe[facing=south]", "minecraft:bookshelf"))
        q.set(-4, 1, -4, "minecraft:chest[facing=west]")
        q.set(-6, 3, -4, HANG)
        q.mark(-7, 1, -5, "#officer")                         # at his lectern
    house(p, "the officer's hut", -8, -7, -3, -2, floors=1, lower=[(PLANKS, 70), ("minecraft:stripped_spruce_log[axis=y]", 30)],
          door=("south", -5), inside=hut_inside)

    # the camp: a fire, benches, sleeping bags, supplies, the flag
    p.set(3, 1, 3, "minecraft:campfire[lit=true]")
    for (x, z, f) in ((1, 3, "east"), (5, 3, "west")):
        p.set(x, 1, z, "minecraft:spruce_stairs[facing=%s,half=bottom]" % f)
    for (x, z) in ((2, 6), (4, 6)):
        p.set(x, 1, z, mod("comforts:sleeping_bag_blue[facing=north,part=head]", "minecraft:blue_carpet"))
        p.set(x, 1, z + 1, mod("comforts:sleeping_bag_blue[facing=north,part=foot]", "minecraft:blue_carpet"))
    crates(p, [(8, 1, 1), (8, 1, 2), (7, 1, 2), (8, 2, 2)])
    flagpole(p, -1, 0, 1, 7)
    for (x, z) in ((-2, 3), (4, -2), (-6, 1), (0, 6)):
        p.mark(x, 1, z, "#guard")
    p.mark(6, 1, 0, "#reward")


def level2(p):
    """Stockade: a fighting walk behind the palisade, a third watchtower in the east with a gun, supplies by the gate."""
    cells = poly_cells(PALISADE)
    d = depth(cells)
    for (x, z), k in d.items():
        if k != 2 or (z >= 7 and -4 <= x <= 2) or (z <= -8 and -1 <= x <= 7):
            continue
        if any(p.get(x, y, z) != AIR for y in (1, 2, 3, 4)):
            continue
        p.set(x, 2, z, "minecraft:spruce_slab[type=top]")
        if (x * 3 + z) % 4 == 0:
            p.set(x, 1, z, FENCE)
    stair_flight(p, -9, 0, "west", 1, 2, mat="minecraft:spruce_stairs", support=[(PLANKS, 1)])
    stair_flight(p, 9, 8, "north", 1, 2, mat="minecraft:spruce_stairs", support=[(PLANKS, 1)])
    p.target(-10, 3, -3, "west fighting walk")
    p.target(9, 3, 0, "east fighting walk")
    watchtower(p, 8, 4, 6, "west", "east", roof="minecraft:dark_oak_stairs", roof_slab="minecraft:dark_oak_slab[type=bottom]",
               roof_block="minecraft:dark_oak_planks")
    crates(p, [(4, 1, 8), (5, 1, 8), (4, 2, 8)])
    for k in ((8, 1, 2), (8, 2, 2), (7, 1, 2)):          # the way out from under the new watchtower
        p.clear(*k)
    for (x, z) in ((-3, 1), (5, -3)):
        lantern_post(p, x, z)
    # the north-east watchtower gets a gun towards the sea
    p.clear(8, 7, -6)
    cannon(p, 8, 7, -6, "north")
    p.drop_targets("watchtower north-east")
    p.target(8, 7, -4, "watchtower north-east")
    # and the south-west one a gun towards the land
    p.clear(-9, 6, 7)
    cannon(p, -9, 6, 7, "west")
    p.drop_targets("watchtower south-west")
    p.target(-8, 6, 6, "watchtower south-west")
    p.mark(-6, 1, 5, "#guard")


def demolish_wooden_works(p):
    """At the stone stage: the palisade, its walk, the wooden towers and the gun platform go (the hut and the camp stay)."""
    cells = poly_cells(PALISADE)
    d = depth(cells)
    for (x, z), k in d.items():
        if k <= 2:
            p.empty(x, 1, z, x, 7, z)
    for (tx, tz) in ((8, -5), (-8, 7), (8, 4)):
        p.empty(tx - 3, 1, tz - 3, tx + 3, 13, tz + 3)
    p.empty(-1, 1, -9, 7, 3, -5)
    p.empty(-10, 1, -1, -8, 3, 2)
    p.empty(8, 1, 6, 10, 3, 9)
    p.empty(-4, 1, 8, 2, 6, 14)
    p.drop_targets("walk")
    p.drop_targets("watchtower")


def gatehouse(p, H, height, roof=None, r=2.3):
    tower(p, "gate west", -4.5, 13.0, r, height, roof=roof, salt=4, door=False, batter=False)
    tower(p, "gate east", 3.5, 13.0, r, height, roof=roof, salt=5, door=False, batter=False)
    for x in range(-2, 1):
        for z in range(9, 18):
            for y in range(1, 4):
                p.clear(x, y, z)
            p.set(x, 0, z, pick(PAVE, x, 0, z))
        for z in range(11, 16):
            for y in range(4, H + 1):
                p.set(x, y, z, "minecraft:iron_bars" if (y == 4 and z == 15) else pick(STONE, x, y, z))
    p.mark(-2, 3, 16, "#banner_wall[facing=south]") if False else None


def raise_inner(p, H, stairs_w, stairs_e, salt):
    """(Re)build the inner wall at height H with its towers, gate, stairs, guns, bastion steps."""
    wall(p, "inner", poly_cells(RING), 3, H, salt=salt)
    for (args, kw) in list(p.towers.values()):
        tower(p, *args, **kw)
    gw = p.towers["gate west"]
    gatehouse(p, H, gw[0][4], roof=gw[1]["roof"], r=gw[0][3])
    walk_through(p, "inner")
    wall_stairs(p, "inner", -11, stairs_w, "north")
    wall_stairs(p, "inner", 11, stairs_e, "north")
    wall_guns(p, "inner", WALL_GUNS)
    for (ring, xs, facing) in p.guns:
        if ring == "inner":
            wall_guns(p, ring, xs, facing)
    bastion_access(p)
    p.drop_targets("over the gate")
    p.target(-1, H + 1, 12, "wall-walk over the gate")
    if "outer" in p.rings:
        walk_through(p, "outer")


def level3(p):
    """Redoubt: stone curtain walls replace the palisade: corner towers, a gatehouse with a portcullis, guns on the sea wall."""
    demolish_wooden_works(p)
    ground(p, poly_cells(RING), DIRT, 3)
    tower(p, "north-east", 12.0, -10.0, 3.2, 9, gun="north", salt=5)
    tower(p, "north-west", -11.0, -9.0, 2.8, 9, gun="north", salt=6)
    tower(p, "south-east", 12.5, 11.0, 2.6, 8, salt=7)
    gatehouse(p, 5, 8)
    raise_inner(p, 5, 6, 4, 1)
    for (x, z) in ((-2, 8), (7, 8), (-4, -9)):
        p.mark(x, 1, z, "#guard")
    p.mark(8, 1, 2, "#reward")
    lantern_post(p, 6, 8)
    lantern_post(p, -1, 6)


def level4(p):
    """Fortlet: the commandery (stone and timber, the officer moves in), barracks in the south-west, a well."""
    p.empty(-9, 1, -8, -2, 9, -1)                          # the hut comes down
    # two more guns: on the south-east tower (land side) and on the west wall
    args, kw = p.towers["south-east"]
    p.towers["south-east"] = (args, dict(kw, gun="east"))
    p.guns.append(("inner", (0,), "west"))

    def commandery_inside(q):
        q.set(-4, 1, -7, "minecraft:lectern[facing=south]")
        q.set(-5, 1, -7, "minecraft:cartography_table")
        q.set(-3, 1, -7, mod("supplementaries:globe[facing=south]", "minecraft:bookshelf"))
        q.set(-2, 1, -7, "minecraft:bookshelf")
        q.set(-2, 1, -4, "minecraft:chest[facing=west]")
        q.set(-4, 3, -5, HANG)
        q.set(-4, 5, -7, "minecraft:white_bed[facing=north,part=head]")
        q.set(-4, 5, -6, "minecraft:white_bed[facing=north,part=foot]")
        q.set(-2, 5, -7, "minecraft:chest[facing=south]")
        q.mark(-4, 1, -6, "#officer")
    house(p, "the commandery", -7, -8, -1, -3, floors=2, door=("south", -4), inside=commandery_inside,
          roof="minecraft:dark_oak_stairs", roof_slab="minecraft:dark_oak_slab[type=bottom]", roof_block="minecraft:dark_oak_planks")

    def barracks_inside(q):
        for z in (4, 6, 7):
            q.set(-7, 1, z, "minecraft:blue_bed[facing=west,part=head]")
            q.set(-6, 1, z, "minecraft:blue_bed[facing=west,part=foot]")
        q.set(-4, 1, 7, "minecraft:crafting_table")
        q.set(-4, 1, 4, CRATE)
        q.set(-5, 3, 5, HANG)
    house(p, "the barracks", -8, 3, -3, 8, floors=1, door=("east", 5), inside=barracks_inside, along="z")
    # the well (the camp moves aside)
    p.empty(0, 1, 2, 6, 3, 8)
    for (x, z) in ((3, 4), (4, 4), (3, 5), (4, 5)):
        p.set(x, 0, z, "minecraft:water")
        p.set(x, -1, z, "minecraft:cobblestone")
    for x in range(2, 6):
        for z in range(3, 7):
            if x in (2, 5) or z in (3, 6):
                p.set(x, 1, z, "minecraft:cobblestone_wall")
    for (x, z) in ((2, 3), (5, 6)):
        for y in (2, 3):
            p.set(x, y, z, FENCE)
    p.fill(2, 4, 3, 5, 4, 6, "minecraft:spruce_slab[type=bottom]")
    p.set(3, 3, 4, HANG)
    p.set(7, 1, 0, "minecraft:campfire[lit=true]")
    crates(p, [(8, 1, 6), (9, 1, 6), (8, 2, 6)])
    p.mark(0, 1, 3, "#guard")
    p.mark(-2, 1, 7, "#guard")
    raise_inner(p, 5, 6, 4, 1)


def level5(p):
    """Fortress: two artillery bastions out on the sea front, walls raised to 6, a paved courtyard, a stable."""
    for name in ("north-east", "north-west", "south-east", "gate west", "gate east"):
        args, kw = p.towers[name]
        p.towers[name] = (args[:4] + (10,), kw)
    cells = poly_cells(RING)
    taken = set(cells)
    for (args, _) in p.towers.values():
        taken |= circle(args[1], args[2], args[3] + 1)
    bastion(p, "north-west", [(-12, -13), (-14, -19), (-8, -23), (-3, -20), (-4, -14)], 3,
            [(-11, -18, "north"), (-6, -20, "north"), (-12, -15, "west")], taken)
    bastion(p, "north-east", [(0, -14), (1, -20), (6, -23), (10, -19), (8, -15)], 3,
            [(3, -20, "north"), (7, -19, "north"), (8, -17, "east")], taken)
    p.accesses = [-8, 4]
    raise_inner(p, 6, 7, 5, 11)
    d = depth(cells)
    for (x, z), k in d.items():
        if k > 3 and p.get(x, 0, z).split("[")[0] in DIRT_NAMES:
            p.set(x, 0, z, pick(PAVE, x, 0, z, 5))

    def stable_inside(q):
        for x in (4, 5):
            q.set(x, 1, -7, "minecraft:hay_block")
        q.set(6, 1, -7, "minecraft:water_cauldron[level=3]")
    house(p, "the stable", 3, -8, 7, -4, floors=1, door=("south", 5), inside=stable_inside,
          lower=[(PLANKS, 55), ("minecraft:stripped_spruce_log[axis=y]", 45)], replace=True)
    p.mark(8, 1, 1, "#reward")


def level6(p):
    """Stronghold: the towers rise under slate roofs with a loggia, a new south-west tower, banners."""
    for name, hgt in (("north-east", 13), ("north-west", 12), ("south-east", 11), ("gate west", 11), ("gate east", 11)):
        args, kw = p.towers[name]
        p.towers[name] = (args[:4] + (hgt,), dict(kw, roof="minecraft:deepslate_tiles"))
    tower(p, "south-west", -11.5, 11.5, 2.6, 11, roof="minecraft:dark_oak_planks", salt=8, gun="west")
    p.guns.append(("inner", (6,), "east"))
    raise_inner(p, 6, 7, 5, 11)
    wd = depth(poly_cells(RING))
    for x in (-4, 0, 8):
        zk1 = min(z for (xx, z), k in wd.items() if xx == x and k == 1)
        if p.get(x, 3, zk1 - 1) == AIR:
            p.mark(x, 3, zk1 - 1, "#banner_wall[facing=north]")


def level7(p):
    """Citadel: an outer wall all round with a barbican, the great north-east tower, inner walls raised to 7."""
    oc = poly_cells(OUTER)
    for (x, z) in oc:
        if p.get(x, 0, z) == AIR:
            p.set(x, 0, z, pick(DIRT, x, 0, z, 21))
    wall(p, "outer", oc, 3, 3, salt=21)
    tower(p, "barbican west", 1.5, 27.0, 2.3, 8, roof="minecraft:deepslate_tiles", door=False, batter=False, salt=22)
    tower(p, "barbican east", 9.0, 27.0, 2.3, 8, roof="minecraft:deepslate_tiles", door=False, batter=False, salt=23)
    for x in range(4, 7):
        for z in range(22, 31):
            for y in range(1, 4):
                p.clear(x, y, z)
            p.set(x, 0, z, pick(PAVE, x, 0, z))
        for z in (26, 27):
            p.set(x, 4, z, pick(STONE, x, 4, z))
    # the great tower replaces the north-east tower
    for (x, z) in circle(12.0, -10.0, 3.9):
        p.empty(x, 1, z, x, 26, z)
    del p.towers["north-east"]
    tower(p, "great tower", 12.0, -10.0, 4.2, 17, floors=(5,), roof="minecraft:deepslate_tiles", gun="north", salt=31,
          mix=[("minecraft:stone_bricks", 55), ("minecraft:deepslate_bricks", 20), ("minecraft:mossy_stone_bricks", 10),
               ("minecraft:cracked_stone_bricks", 15)])
    for name in ("north-west", "south-east", "south-west", "gate west", "gate east"):
        args, kw = p.towers[name]
        p.towers[name] = (args[:4] + (max(args[4], 11),), kw)
    raise_inner(p, 7, 8, 6, 33)
    # the gap between the two sea bastions is closed by the new wall: it becomes a gun terrace joining them
    ring = poly_cells(RING)
    terrace = set()
    for x in range(-9, 5):
        for z in range(-23, -12):
            if any(p.get(x, y, z) != AIR for y in range(1, 4)) or p.get(x, 0, z) == AIR:
                continue
            terrace.add((x, z))
            for y in range(1, 4):
                p.set(x, y, z, pick(STONE_BASE if y <= 1 else STONE, x, y, z, 13))
                m = p.markers.pop((x, y, z), None)
                if m and m.startswith("#banner_wall") and p.get(x, 5, z) == AIR:
                    p.mark(x, 5, z, m)               # the banner moves up the wall, over the terrace
    for (x, z) in terrace:
        for dx, dz in DIRS.values():
            c = (x + dx, 4, z + dz)
            if c in p.soft:
                p.clear(*c)
    p.target(-1, 4, -19, "gun terrace")
    wall_stairs(p, "outer", -24, 2, "north")
    wall_stairs(p, "outer", 23, 6, "north")
    wall_guns(p, "outer", (-18, -12, 12))
    # the outer wall defends the land sides too
    wall_guns(p, "outer", (-6, 14), "west")
    wall_guns(p, "outer", (0,), "east")
    wall_guns(p, "outer", (-10,), "south")
    for (x, z) in ((-18, 18), (18, 14), (-4, 20)):
        p.mark(x, 1, z, "#guard")
    p.mark(-18, 1, 4, "#reward")


def level8(p):
    """Great citadel: the outer bailey fills up: an armoury, a warehouse, a training yard; more guns on the outer wall."""
    def armoury_inside(q):
        q.set(-14, 1, 21, "minecraft:smithing_table")
        q.set(-12, 1, 21, "minecraft:anvil[facing=north]")
        q.set(-10, 1, 21, "minecraft:blast_furnace[facing=north]")
        q.set(-12, 3, 20, HANG)
        for x in (-14, -10):
            q.set(x, 1, 18, "minecraft:blue_bed[facing=%s,part=head]" % ("west" if x < -12 else "east"))
            q.set(x + (1 if x < -12 else -1), 1, 18, "minecraft:blue_bed[facing=%s,part=foot]" % ("west" if x < -12 else "east"))
    house(p, "the armoury", -15, 17, -9, 22, floors=1, door=("north", -12), inside=armoury_inside, along="x",
          roof="minecraft:dark_oak_stairs", roof_slab="minecraft:dark_oak_slab[type=bottom]", roof_block="minecraft:dark_oak_planks")

    def warehouse_inside(q):
        crates(q, [(20, 1, z) for z in range(-7, 2)] + [(20, 2, z) for z in range(-7, 2, 2)])
    house(p, "the warehouse", 17, -8, 21, 2, floors=1, door=("west", -3), inside=warehouse_inside, along="z",
          lower=[(PLANKS, 50), ("minecraft:stripped_spruce_log[axis=y]", 20), ("minecraft:cobblestone", 30)])
    for (x, z) in ((11, 20), (14, 20)):
        p.set(x, 1, z, "minecraft:hay_block")
        p.set(x, 2, z, "minecraft:target")
    for (x, z) in ((-21, -10), (19, 16), (-6, 22)):
        lantern_post(p, x, z, height=3)
    wall_guns(p, "outer", (-2, 9))
    wall_guns(p, "outer", (12,), "east")
    wall_guns(p, "outer", (4,), "west")
    p.mark(13, 1, 17, "#guard")


def level9(p):
    """Bastion citadel: gun bastions on the two sea corners of the outer wall, a beacon tower on the west wall."""
    oc = poly_cells(OUTER)
    taken = set(oc)
    for (args, _) in p.towers.values():
        taken |= circle(args[1], args[2], args[3] + 1)
    bastion(p, "far north-west", [(-26, -24), (-32, -28), (-27, -33), (-19, -30), (-18, -26)], 3,
            [(-26, -30, "north"), (-22, -29, "north"), (-30, -27, "west")], taken)
    bastion(p, "far north-east", [(17, -27), (20, -33), (28, -31), (31, -22), (27, -18)], 3,
            [(21, -30, "north"), (25, -29, "north"), (29, -24, "east")], taken)
    tower(p, "beacon", -25.0, -6.0, 2.6, 18, floors=(8, 13), salt=47, gun="north",
          mix=[("minecraft:stone_bricks", 60), ("minecraft:polished_andesite", 20), ("minecraft:mossy_stone_bricks", 20)])
    walk_through(p, "outer")


def level10(p):
    """Legendary fortress: the keep rises in place of the commandery (the officer's great hall), a grand gatehouse, banners."""
    x0, z0, x1, z1 = -8, -9, 1, 0
    p.empty(x0 - 1, 1, z0, x1 + 1, 16, z1 + 1)              # the commandery comes down
    H = 17
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            p.set(x, 0, z, "minecraft:polished_andesite" if not edge else pick(DARK, x, 0, z))
            for y in range(1, H + 1):
                if edge:
                    p.set(x, y, z, pick(KEEP, x, y, z, 51))
                else:
                    p.set(x, y, z, "minecraft:dark_oak_planks" if y % 6 == 0 or y == H else AIR)
            if edge and (x + z) % 2 == 0:
                p.set(x, H + 1, z, pick(DARK, x, H + 1, z))
    for y in range(1, H + 1):
        p.set(x0 + 2, y, z0 + 1, "minecraft:ladder[facing=south]")
    for y in (3, 9, 15):
        for x in range(x0 + 3, x1 - 1, 3):
            p.set(x, y, z0, "minecraft:iron_bars")
            p.set(x, y, z1, "minecraft:glass_pane")
        for z in range(z0 + 2, z1 - 1, 3):
            p.set(x0, y, z, "minecraft:glass_pane")
            p.set(x1, y, z, "minecraft:glass_pane")
    for x in (-4, -3):
        for y in (1, 2, 3):
            p.clear(x, y, z1)
        p.set(x, 0, z1 + 1, pick(PAVE, x, 0, z1 + 1))
    p.mark(-5, 4, z1 + 1, "#banner_wall[facing=south]")
    p.mark(-2, 4, z1 + 1, "#banner_wall[facing=south]")
    p.set(-4, 1, z0 + 1, "minecraft:lectern[facing=south]")
    p.set(-6, 1, z0 + 1, "minecraft:cartography_table")
    p.set(-2, 1, z0 + 1, "minecraft:bookshelf")
    p.set(-5, 1, z0 + 1, mod("supplementaries:globe[facing=south]", "minecraft:bookshelf"))
    for z in range(-6, 0):
        p.set(-4, 1, z, "minecraft:red_carpet")
        p.set(-3, 1, z, "minecraft:red_carpet")
    p.set(-4, 5, -4, HANG)
    p.set(-2, 7, -7, "minecraft:white_bed[facing=north,part=head]")
    p.set(-2, 7, -6, "minecraft:white_bed[facing=north,part=foot]")
    for k in [k for k, m in p.markers.items() if m == "#officer"]:
        del p.markers[k]
    p.mark(-4, 1, -7, "#officer")
    # the war table, by the officer (only the legendary fortress has one)
    p.set(0, 1, -6, "thieves_tides:war_table[facing=west,part=foot]")
    p.set(0, 1, -5, "thieves_tides:war_table[facing=west,part=head]")
    p.target(-1, 1, -5, "the war table")
    # bunks for the keep guard
    for z in (-3, -1):
        p.set(0, 7, z - 1, "minecraft:blue_bed[facing=north,part=head]")
        p.set(0, 7, z, "minecraft:blue_bed[facing=north,part=foot]")
    p.target(-3, 7, -4, "first floor of the keep")
    p.target(-3, 13, -4, "second floor of the keep")
    p.target(-3, H + 1, -4, "roof of the keep")
    flagpole(p, -5, -3, H + 1, 6)
    for (cx, cz) in ((x0 + 0.5, z0 + 0.5), (x1 + 0.5, z0 + 0.5), (x0 + 0.5, z1 + 0.5), (x1 + 0.5, z1 + 0.5)):
        for (x, z) in circle(cx, cz, 1.6):
            for y in range(H - 2, H + 3):
                p.set(x, y, z, pick(KEEP, x, y, z, 53))
        conical_roof(p, H + 3, "minecraft:deepslate_tiles", cx, cz, 1.6)
    for name in ("gate west", "gate east"):
        args, kw = p.towers[name]
        p.towers[name] = (args[:3] + (2.6, 13), dict(kw, roof="minecraft:deepslate_tiles", gun="south"))
    raise_inner(p, 7, 8, 6, 33)
    # two guns on the keep roof, over the sea front
    for gx in (-5, -2):
        p.set(gx, H + 1, z0 + 1, AIR)
        cannon(p, gx, H + 1, z0, "north")


# ------------------------------------------------------------------ light: no dark corner where monsters spawn

TORCH = "minecraft:wall_torch[facing=%s]"
OFFSETS = [(dx, dy, dz) for dx in range(-7, 8) for dy in range(-3, 4) for dz in range(-7, 8) if abs(dx) + abs(dy) + abs(dz) <= 8]


def _raise_light(lm, b, src, lv):
    """Spread a new light source into the light map (light only grows when a source is added)."""
    if lm.get(src, 0) >= lv:
        return
    lm[src] = lv
    todo = [src]
    while todo:
        k = todo.pop()
        v = lm[k] - 1
        if v <= 0:
            continue
        x, y, z = k
        for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            n = (x + d[0], y + d[1], z + d[2])
            if fortcheck.opaque(b.get(n)) or lm.get(n, 0) >= v:
                continue
            lm[n] = v
            todo.append(n)


def _light_options(p, c, protected):
    """Where a light could go to light cell c (feet of a monster): [(cells to set {pos: state}, source pos, level)]."""
    x, y, z = c
    out = []
    # 1. a lantern hanging from the ceiling (on a chain when the ceiling is high)
    for yy in range(y + 2, y + 13):
        st = p.get(x, yy, z)
        if st == AIR:
            continue
        n = fortcheck.name(st)
        hangs = fortcheck.support(st) == 1.0 or (n.endswith("_slab") and "type=top" not in st) or (n.endswith("_stairs") and "half=top" not in st)
        if hangs and yy - 1 >= y + 2 and not fortcheck.name(st).startswith(("ladder",)):
            cells = {}
            low = max(y + 2, yy - 1) if yy - 1 <= y + 4 else y + 3
            for q in range(low + 1, yy):
                cells[(x, q, z)] = "minecraft:chain[axis=y]"
            cells[(x, low, z)] = HANG
            if all(p.get(*k) == AIR for k in cells):
                out.append((cells, (x, low, z), 15))
        break
    # 2. a torch on a wall beside it (head height, or feet height against a merlon)
    for nm, (dx, dz) in DIRS.items():
        for yy in (y + 1, y):
            w = p.get(x + dx, yy, z + dz)
            if fortcheck.support(w) == 1.0 and fortcheck.opaque(w) and p.get(x, yy, z) == AIR and (x, yy, z) not in protected:
                out.append(({(x, yy, z): TORCH % OPP[nm]}, (x, yy, z), 14))
                break
    # 3. a lantern standing on a merlon or a crate beside it
    for nm, (dx, dz) in DIRS.items():
        nb = (x + dx, y, z + dz)
        if fortcheck.support(p.get(*nb)) == 1.0 and p.get(nb[0], y + 1, nb[2]) == AIR and p.get(nb[0], y + 2, nb[2]) == AIR \
                and not fortcheck.name(p.get(*nb)).endswith("cannon"):
            out.append(({(nb[0], y + 1, nb[2]): LANTERN}, (nb[0], y + 1, nb[2]), 15))
    # 4. a lantern post in the open
    if (x, y, z) not in protected and all(p.get(x + dx, yy, z + dz) == AIR for dx in (-1, 0, 1) for dz in (-1, 0, 1) for yy in (y, y + 1)) \
            and all(p.get(x, yy, z) == AIR for yy in (y + 2, y + 3)):
        out.append(({(x, y, z): FENCE, (x, y + 1, z): FENCE, (x, y + 2, z): LANTERN}, (x, y + 2, z), 15))
    return out


def illuminate(p, start=None, land_z=None, covered_only=False):
    """Lights the fort until no spot a monster could spawn on is dark: lanterns under ceilings, torches on walls,
    lanterns on merlons, lantern posts in the open (lesson 29)."""
    # lights of earlier levels that lost a block, or what they hang on, come down first
    keep = []
    for f in p.fixtures:
        ok = all(p.get(*k) == st for k, st in f.items())
        for (x, y, z), st in f.items():
            if not ok:
                break
            if st.startswith("minecraft:wall_torch"):
                fc = st[st.index("facing=") + 7:-1]
                dx, dz = DIRS[OPP[fc]]
                ok = fortcheck.support(p.get(x + dx, y, z + dz)) == 1.0
            elif st == HANG:
                ok = (x, y + 1, z) in f or fortcheck.support(p.get(x, y + 1, z)) is not None or p.get(x, y + 1, z) != AIR
            elif st == LANTERN or st == FENCE:
                ok = (x, y - 1, z) in f or p.get(x, y - 1, z) != AIR
        if ok:
            keep.append(f)
        else:
            for k, st in f.items():
                if p.get(*k) == st:
                    p.clear(*k)
    p.fixtures = keep
    g = fortcheck.Grid(p, SEA_Z if land_z is None else land_z)
    if start is None:
        start = next(((0, 1, z) for z in range(g.z1, g.z0, -1) if (0, 1, z) in g.nodes), None)
    seen = g.reach(start)
    fortcheck._COLS.clear()
    cells = fortcheck.spawn_cells(p, g, seen, covered_only)
    if not cells:
        return 0
    xs, ys, zs = [c[0] for c in cells], [c[1] for c in cells], [c[2] for c in cells]
    lm = fortcheck.light_map(p.b, ((min(xs) - 16, -2, min(zs) - 16), (max(xs) + 16, max(ys) + 20, max(zs) + 16)))
    protected = set(p.markers) | {(t[0], t[1], t[2]) for t in p.targets}
    for (x, y, z), st in p.b.items():                   # nothing in front of a muzzle
        if st.startswith(CANNON) and "part=head" in st:
            f = st[st.index("facing=") + 7:].split(",")[0].split("]")[0]
            dx, dz = DIRS[f]
            for t in range(1, 12):
                protected.add((x + dx * t, y, z + dz * t))
                protected.add((x + dx * t, y + 1, z + dz * t))
    dark = {c for c in cells if lm.get(c, 0) == 0}
    placed = 0
    for c in sorted(dark, key=lambda c: (-c[1], c[0], c[2])):
        if c not in dark:
            continue
        best = None
        for (cx, cy, cz) in [(c[0] + dx, c[1], c[2] + dz) for dx in range(-2, 3) for dz in range(-2, 3)]:
            if (cx, cy, cz) not in dark and (cx, cy, cz) != c:
                continue
            for i, (sets, src, lv) in enumerate(_light_options(p, (cx, cy, cz), protected)):
                if any(k in protected for k in sets):
                    continue
                score = sum(1 for o in OFFSETS if (src[0] + o[0], src[1] + o[1], src[2] + o[2]) in dark) - i * 6
                if best is None or score > best[0]:
                    best = (score, sets, src, lv)
        if best is None:
            continue
        _, sets, src, lv = best
        for k, st in sets.items():
            p.set(*k, st)
        p.fixtures.append(dict(sets))
        protected |= set(sets)
        _raise_light(lm, p.b, src, lv)
        dark = {d for d in dark if lm.get(d, 0) == 0 and d not in sets}
        placed += 1
    return placed


def settle_ground(p):
    """A path under a block turns to dirt in the game (and grass to dirt): put what the game would keep, so the fort reads
    100 % whole when nothing is broken."""
    for (x, y, z), st in list(p.b.items()):
        n = fortcheck.name(st)
        if n not in ("dirt_path", "grass_block"):
            continue
        above = p.get(x, y + 1, z)
        na = fortcheck.name(above) if above != AIR else "air"
        if na in ("air", "torch", "wall_torch", "ladder", "lever", "tripwire", "redstone_wire") or any(
                k in na for k in ("carpet", "banner", "button", "sign", "pressure_plate", "rail", "flower", "grass", "fern")):
            continue
        p.set(x, y, z, "minecraft:packed_mud" if n == "dirt_path" else "minecraft:dirt")


def gunner_posts(p):
    """Where a sailor stands to serve each gun (#gunner, beside the breech): the garrison mans the guns from there."""
    for k in [k for k, m in p.markers.items() if m == "#gunner"]:
        del p.markers[k]
    g = fortcheck.Grid(p, SEA_Z)
    start = next(((0, 1, z) for z in range(g.z1, g.z0, -1) if (0, 1, z) in g.nodes), None)
    seen = g.reach(start)
    for (x, y, z), st in sorted(p.b.items()):
        if not st.startswith(CANNON) or "part=head" not in st:
            continue
        f = st[st.index("facing=") + 7:].split(",")[0].split("]")[0]
        dx, dz = DIRS[f]
        fx, fz = x - dx, z - dz
        for (cx, cz) in ((fx - dx, fz - dz), (fx + dz, fz + dx), (fx - dz, fz - dx), (x + dz, z + dx), (x - dz, z - dx)):
            spot = next(((cx, yy, cz) for yy in (y, y - 1, y + 1) if (cx, yy, cz) in seen and (cx, yy, cz) not in p.markers), None)
            if spot:
                p.mark(*spot, "#gunner")
                break


LEVELS = [None, level1, level2, level3, level4, level5, level6, level7, level8, level9, level10]


# ------------------------------------------------------------------ connections (fences, walls, panes)

def _base(st):
    return st.split("|")[0].split("[")[0]


def _props(st):
    s = st.split("|")[0]
    if "[" not in s:
        return {}
    return dict(kv.split("=") for kv in s[s.index("[") + 1:-1].split(","))


def _with(st, props):
    tail = st[st.index("|"):] if "|" in st else ""
    return _base(st) + ("[" + ",".join("%s=%s" % kv for kv in sorted(props.items())) + "]" if props else "") + tail


def _full(st):
    if st == AIR or st.startswith("#"):
        return False
    b = _base(st)
    for k in ("fence", "_wall", "pane", "bars", "slab", "stairs", "door", "ladder", "lantern", "torch", "campfire", "bed",
              "chain", "carpet", "lectern", "pirate_cannon", "water", "cauldron", "anvil", "banner", "chest", "sleeping",
              "globe", "sack"):
        if k in b:
            return False
    return True


def connect(p):
    sides = (("north", 0, -1), ("east", 1, 0), ("south", 0, 1), ("west", -1, 0))
    out = {}
    for (x, y, z), st in p.b.items():
        b = _base(st)
        fence = b.endswith("_fence") and "gate" not in b
        wallb = b.endswith("_wall") and "torch" not in b and "banner" not in b
        pane = b.endswith("_pane") or b.endswith("iron_bars")
        if not (fence or wallb or pane):
            continue
        props = {k: v for k, v in _props(st).items() if k not in ("north", "east", "south", "west", "up")}
        conn = {}
        for nm, dx, dz in sides:
            n = p.get(x + dx, y, z + dz)
            nb = _base(n)
            if fence:
                ok = (nb.endswith("_fence") and "gate" not in nb) or nb.endswith("fence_gate") or _full(n)
            elif wallb:
                ok = (nb.endswith("_wall") and "torch" not in nb and "banner" not in nb) or nb.endswith("fence_gate") \
                     or nb.endswith("_pane") or nb.endswith("iron_bars") or _full(n)
            else:
                ok = nb.endswith("_pane") or nb.endswith("iron_bars") or (nb.endswith("_wall") and "torch" not in nb) or _full(n)
            conn[nm] = ok
        if wallb:
            above = p.get(x, y + 1, z)
            straight = (conn["north"] and conn["south"] and not conn["east"] and not conn["west"]) or \
                       (conn["east"] and conn["west"] and not conn["north"] and not conn["south"])
            for nm in conn:
                props[nm] = "low" if conn[nm] else "none"
            props["up"] = "false" if straight and above == AIR else "true"
        else:
            for nm in conn:
                props[nm] = "true" if conn[nm] else "false"
        out[(x, y, z)] = _with(st, props)
    p.b.update(out)


# ------------------------------------------------------------------ build, check, export

def build_all():
    plans = [Plan()]
    for n in range(1, 11):
        p = plans[-1].copy()
        # each level works on raw fence/wall states; connections are worked out again after it
        p.b = {k: (_base(v) + (v[v.index("|"):] if "|" in v else "") if _base(v).endswith(("_fence", "_wall", "_pane", "iron_bars"))
                   and "gate" not in v and "torch" not in v and "banner" not in v else v) for k, v in p.b.items()}
        LEVELS[n](p)
        open_fire_lines(p)
        illuminate(p)
        gunner_posts(p)
        settle_ground(p)
        connect(p)
        plans.append(p)
    return plans


def check_all(plans, levels=range(1, 11)):
    total = 0
    for n in levels:
        pr = fortcheck.check(plans[n], land_z=SEA_Z)
        total += len(pr)
        print("level %2d: %d problem(s)" % (n, len(pr)))
        for x in pr:
            print("    " + x)
    return total


# ------------------------------------------------------------------ war table upgrade: more guns on the legendary fortress

def _gun_spots(p):
    heads = {}
    for k, st in p.b.items():
        if st.startswith(CANNON) and "part=head" in st:
            heads[k] = st[st.index("facing=") + 7:].split(",")[0].split("]")[0]
    return heads


def extra_guns(p, ring_names, count, salt, banned=()):
    """Guns added by the war table: on the walls of these rings, spread round every side, each with a clear line out,
    away from the other guns and from stairs, posts and passages. Returns the new plan (checked by the caller)."""
    q = p.copy()
    heads = _gun_spots(q)
    busy = set()
    for (x, y, z), f in heads.items():
        dx, dz = DIRS[f]
        for t in range(-3, 4):
            for u in range(-3, 4):
                busy.add((x + t, z + u))
        for k in range(1, 17):                       # nothing in front of a muzzle
            busy.add((x + dx * k, z + dz * k))
    busy |= set(banned)
    protected = set(q.markers) | {(t[0], t[1], t[2]) for t in q.targets}
    placed = []
    sides = ["north", "east", "south", "west"]
    tries = []
    for ring in ring_names:
        cells, t, H = q.rings[ring]
        xs = sorted({c[0] for c in cells})
        zs = sorted({c[1] for c in cells})
        for f in sides:
            dx, dz = DIRS[f]
            line = range(xs[0], xs[-1] + 1) if dz else range(zs[0], zs[-1] + 1)
            for a in line:
                tries.append((((a * 7 + salt) * 31) % 97, ring, f, a))
    tries.sort()
    per_side = {}
    for _, ring, f, a in tries:
        if len(placed) >= count:
            break
        if per_side.get((ring, f), 0) >= max(1, count // 4 + 1):
            continue
        cells, t, H = q.rings[ring]
        d = depth(cells)
        dx, dz = DIRS[f]
        line = [c for c, k in d.items() if k == 1 and (c[0] == a if dz else c[1] == a)]
        if not line:
            continue
        head = max(line, key=lambda c: c[0] * dx + c[1] * dz)
        foot = (head[0] - dx, head[1] - dz)
        if d.get(foot) != 2 or head in busy or foot in busy:
            continue
        y = H + 1
        # the walk under them, nothing standing there now (stairs, posts, lights, people's spots)
        if fortcheck.support(q.get(head[0], H, head[1])) != 1.0 or fortcheck.support(q.get(foot[0], H, foot[1])) != 1.0:
            continue
        if q.get(foot[0], y, foot[1]) != AIR or q.get(foot[0], y + 1, foot[1]) != AIR or q.get(head[0], y + 1, head[1]) != AIR:
            continue
        if (head[0], y, head[1]) not in q.soft and q.get(head[0], y, head[1]) != AIR:
            continue
        if any((c[0], y, c[1]) in protected for c in (head, foot)):
            continue
        # a clear line out over the country
        if any(fortcheck.solid_line(q.get(head[0] + dx * k, y, head[1] + dz * k)) for k in range(1, 16)):
            continue
        cannon(q, head[0], y, head[1], f)
        placed.append((head, f))
        for k in range(1, 17):
            busy.add((head[0] + dx * k, head[1] + dz * k))
        per_side[(ring, f)] = per_side.get((ring, f), 0) + 1
        for t2 in range(-3, 4):
            for u in range(-3, 4):
                busy.add((head[0] + t2, head[1] + u))
    open_fire_lines(q)
    illuminate(q)
    gunner_posts(q)
    connect(q)
    return q, placed


def write_delta(before, after, path, level, title, markers=None):
    changed = {}
    for k in set(before.b) | set(after.b):
        a, b = before.b.get(k, AIR), after.b.get(k, AIR)
        if a != b:
            changed[k] = b
    palette, index, blocks = [], {}, []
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
    if markers is None:
        markers = [[x, y, z, m] for (x, y, z), m in sorted(after.markers.items())] \
            + [[x, y, z, "#patrol"] for (x, y, z) in sorted({(t[0], t[1], t[2]) for t in after.targets}) if (x, y, z) not in after.markers]
    data = {"level": level, "name": title, "palette": palette, "blocks": blocks, "markers": markers,
            "footprint": [list(c) for c in cols], "bounds": [min(xs), 0, min(zs), max(xs), top + 3, max(zs)],
            "cannons": sum(1 for v in solid.values() if v.startswith(CANNON) and "part=head" in v)}
    with open(path, "w") as f:
        json.dump(data, f, separators=(",", ":"))
    return len(blocks), data["cannons"], len(solid), data["bounds"]


def export_extras(plans):
    """fort_10_guns1.json, fort_10_guns2.json: the two ranks of "more artillery" at the war table (deltas over level 10)."""
    import re
    base = plans[10]

    def settle(before, rings, count, salt):
        banned = set()
        for _ in range(12):
            q, guns = extra_guns(before, rings, count, salt, banned)
            pr = fortcheck.check(q, land_z=SEA_Z)
            if not pr:
                return q, guns, pr
            # the gun nearest to a problem goes (and never comes back)
            spots = [tuple(int(v) for v in m) for line in pr for m in re.findall(r"\((-?\d+), (-?\d+), (-?\d+)\)", line)]
            worst = min(guns, key=lambda g: min(abs(g[0][0] - x) + abs(g[0][1] - z) for (x, _, z) in spots))
            banned.add(worst[0])
        return q, guns, pr
    q1, g1, _ = settle(base, ("inner", "outer"), 7, 5)
    q2, g2, _ = settle(q1, ("outer", "inner"), 7, 11)
    out = []
    for tier, (before, after, guns) in enumerate(((base, q1, g1), (q1, q2, g2)), 1):
        pr = fortcheck.check(after, land_z=SEA_Z)
        new = [[x, y, z, m] for (x, y, z), m in sorted(after.markers.items()) if m == "#gunner" and before.markers.get((x, y, z)) != "#gunner"]
        write_delta(before, after, os.path.join(OUT, "fort_10_guns%d.json" % tier), 10, "guns %d" % tier, markers=new)
        out.append((tier, len(guns), pr))
    return out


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
        palette, index, blocks = [], {}, []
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
                "markers": [[x, y, z, m] for (x, y, z), m in sorted(after.markers.items())]
                + [[x, y, z, "#patrol"] for (x, y, z) in sorted({(t[0], t[1], t[2]) for t in after.targets}) if (x, y, z) not in after.markers],
                "footprint": [list(c) for c in cols], "bounds": [min(xs), 0, min(zs), max(xs), top + 3, max(zs)],
                "cannons": sum(1 for v in solid.values() if v.startswith(CANNON) and "part=head" in v)}
        with open(os.path.join(OUT, "fort_%d.json" % n), "w") as f:
            json.dump(data, f, separators=(",", ":"))
        summary[n] = (len(blocks), data["cannons"], len(solid), data["bounds"])
    return summary


COLORS = [
    ("mud_brick", (140, 106, 80)), ("packed_mud", (142, 106, 79)), ("wall_torch", (250, 200, 60)), ("chain", (60, 60, 70)),
    ("pirate_cannon", (58, 60, 70)), ("deepslate_tile", (58, 58, 64)), ("deepslate", (72, 72, 78)), ("mossy_stone", (110, 122, 96)),
    ("mossy_cobble", (104, 118, 92)), ("cracked_stone", (118, 116, 114)), ("stone_brick", (128, 126, 124)),
    ("polished_andesite", (138, 140, 138)), ("andesite", (130, 132, 130)), ("cobblestone", (118, 116, 116)), ("tuff", (108, 108, 100)),
    ("stripped_spruce", (132, 98, 60)), ("spruce_log", (70, 50, 32)), ("spruce", (112, 82, 50)), ("dark_oak", (66, 44, 26)),
    ("coarse_dirt", (110, 80, 56)), ("dirt_path", (146, 120, 70)), ("gravel", (130, 124, 122)), ("packed_mud", (140, 106, 80)),
    ("water", (50, 90, 200)), ("glass", (190, 220, 230)), ("iron_bars", (90, 92, 96)), ("lantern", (240, 200, 90)),
    ("campfire", (220, 120, 40)), ("hay", (200, 170, 50)), ("barrel", (120, 86, 50)), ("sack", (170, 150, 110)), ("lectern", (150, 110, 70)),
    ("bed", (60, 80, 170)), ("sleeping_bag", (60, 80, 170)), ("target", (220, 220, 220)), ("chain", (60, 60, 70)),
    ("bookshelf", (120, 80, 50)), ("cartography", (120, 100, 70)), ("chest", (150, 108, 50)), ("globe", (60, 120, 170)),
    ("notice_board", (150, 110, 70)), ("ladder", (140, 110, 60)), ("carpet", (160, 40, 40)), ("anvil", (60, 60, 60)),
    ("smithing", (60, 50, 50)), ("blast", (90, 90, 90)), ("cauldron", (60, 60, 60)), ("crafting", (130, 90, 50)),
    ("#banner", (40, 60, 170)), ("grass_block", (90, 140, 60)),
]


def color_of(st):
    for k, c in COLORS:
        if k in st:
            return c
    return (200, 0, 200)


def preview(plans, levels=(1, 3, 5, 7, 10), outdir="/tmp/forts", scale=10):
    import shipview
    os.makedirs(outdir, exist_ok=True)
    paths = []
    for n in levels:
        p = plans[n]
        blocks = dict(p.solid())
        for k, m in p.markers.items():
            if m.startswith("#banner"):
                blocks[k] = "#banner"
        xs = [k[0] for k in blocks]
        zs = [k[2] for k in blocks]
        for x in range(min(xs) - 3, max(xs) + 4):
            for z in range(min(zs) - 3, max(zs) + 4):
                if (x, 0, z) not in blocks:
                    blocks[(x, -1, z)] = "minecraft:water" if z < SEA_Z else "minecraft:grass_block"
        for yaw, tag in ((210, "a"), (35, "b")):
            path = os.path.join(outdir, "fort_%02d_%s.png" % (n, tag))
            shipview.render(blocks, path, color_of, yaw=yaw, pitch=32, scale=scale)
            paths.append(path)
    return paths


if __name__ == "__main__":
    plans = build_all()
    bad = check_all(plans)
    print("TOTAL problems:", bad)
    s = export(plans)
    for n, (changed, guns, total, bounds) in s.items():
        print("level %2d %-16s changes %6d  blocks %6d  guns %2d  bounds %s" % (n, NAMES[n], changed, total, guns, bounds))
    for tier, n, pr in export_extras(plans):
        print("war table guns %d: %d guns, %d problem(s)" % (tier, n, len(pr)))
        for x in pr:
            print("    " + x)
    if "--preview" in sys.argv:
        print(preview(plans))
