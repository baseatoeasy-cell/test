"""
Checks a fort plan the way a player would find it (lesson 7: everything reachable without breaking a block).

A player is 1 x 2 blocks. He starts outside the fort on the land side (south; the sea is north and not walkable) and
walks, steps up half blocks (slabs, stairs), jumps one block where his head has room, drops up to 3 blocks, opens doors
and climbs ladders. Then:
  - every target must be reached: the officer's post, guard posts, the spoils spot, each tower top, each room,
    each wall-walk, and a place to stand beside each gun;
  - every gun has a clear line of fire out of the fort (nothing solid in front of its muzzle), and none faces the land;
  - no block floats (every piece of the fort is joined to the ground);
  - ladders hang on a solid block, doors and beds have both halves.

check(plan) -> list of problems (strings). Plan: .b {(x,y,z): state}, .markers {(x,y,z): marker},
.targets [(x,y,z, label)] extra places to reach (tower tops, rooms, walks).
"""

AIR = "minecraft:air"


def base(st):
    return st.split("|")[0].split("[")[0]


def props(st):
    s = st.split("|")[0]
    if "[" not in s:
        return {}
    return dict(kv.split("=") for kv in s[s.index("[") + 1:-1].split(","))


THIN = ("carpet", "sleeping_bag", "pressure_plate", "rail", "doormat")
OPEN = ("air", "ladder", "door", "torch", "flower", "grass", "sapling", "button", "lever", "sign", "banner", "tripwire",
        "redstone_wire", "cobweb") + THIN
LOW_FLOOR = ("_slab", "_stairs")


def name(st):
    return base(st).split(":")[-1]


def is_open(st):
    if st is None or st == AIR:
        return True
    n = name(st)
    if "trapdoor" in n:
        return False
    if n.endswith("_slab") and props(st).get("type") == "top":
        return False
    return any(n == k or n.endswith(k) or n.endswith("_" + k) for k in OPEN) or n.endswith("_door")


def is_ladder(st):
    return st is not None and name(st) == "ladder"


def low_floor(st):
    """Blocks you stand *in*: bottom slabs and stairs (half a block up)."""
    if st is None or st == AIR:
        return False
    n = name(st)
    if n.endswith("_slab"):
        return props(st).get("type", "bottom") == "bottom"
    return n.endswith("_stairs")


def support(st):
    """Height of the top of a block you stand on (None if you cannot stand on it)."""
    if st is None or st == AIR or is_open(st):
        return None
    n = name(st)
    if n.endswith("_fence") or n.endswith("_wall") or n.endswith("fence_gate") or n.endswith("_pane") or n == "iron_bars":
        return None                         # 1.5 high: not a floor
    if low_floor(st):
        return None                         # handled as "standing in it"
    if n in ("water", "lava") or n.endswith("cannon") or n == "campfire" or n.endswith("lantern") or n == "chain":
        return None
    return 1.0


def solid_line(st):
    """Something a cannon ball would hit."""
    if st is None or st == AIR:
        return False
    n = name(st)
    if n in ("water",) or any(n.endswith(k) for k in THIN) or n in ("torch", "wall_torch", "ladder"):
        return False
    return True


class Grid:
    def __init__(self, plan, land_z):
        self.b = {k: v for k, v in plan.b.items() if v != AIR}
        xs = [k[0] for k in self.b] or [0]
        zs = [k[2] for k in self.b] or [0]
        ys = [k[1] for k in self.b] or [0]
        self.x0, self.x1 = min(xs) - 6, max(xs) + 6
        self.z0, self.z1 = min(zs) - 6, max(zs) + 6
        self.ytop = max(ys) + 4
        self.cols = {(k[0], k[2]) for k in self.b if k[1] == 0}
        # land around the fort on the landward side (the sea side is water: not walked on)
        for x in range(self.x0, self.x1 + 1):
            for z in range(self.z0, self.z1 + 1):
                if (x, 0, z) not in self.b and z >= land_z:
                    self.b[(x, 0, z)] = "minecraft:grass_block"
        self.nodes = {}
        self.by_col = {}
        for x in range(self.x0, self.x1 + 1):
            for z in range(self.z0, self.z1 + 1):
                for y in range(0, self.ytop + 1):
                    self._node(x, y, z)

    def at(self, x, y, z):
        return self.b.get((x, y, z))

    def _add(self, x, y, z, f, ladder=False):
        self.nodes[(x, y, z)] = (f, ladder)
        self.by_col.setdefault((x, z), []).append((y, f, ladder))

    def _node(self, x, y, z):
        st = self.at(x, y, z)
        if is_ladder(st):
            self._add(x, y, z, float(y), True)
            return
        if low_floor(st):
            if is_open(self.at(x, y + 1, z)) and is_open(self.at(x, y + 2, z)):
                self._add(x, y + 1, z, y + 0.5)
            return
        if not is_open(st):
            return
        below = self.at(x, y - 1, z)
        h = support(below)
        if h is None:
            return
        if is_open(self.at(x, y + 1, z)):
            self._add(x, y, z, y - 1 + h)

    def head_room(self, x, f, z):
        """Room above the head to jump one block up (the head goes up to f + 2.8)."""
        import math
        top = math.floor(f + 2.79)
        return all(is_open(self.at(x, y, z)) for y in range(math.floor(f) + 1, top + 1))

    def reach(self, start):
        seen = {start}
        todo = [start]
        while todo:
            k = todo.pop()
            x, y, z = k
            f, lad = self.nodes[k]
            if lad:
                for dy in (-1, 1):
                    n = (x, y + dy, z)
                    if n in self.nodes and n not in seen and (self.nodes[n][1] or dy == 1 or True):
                        seen.add(n)
                        todo.append(n)
                # a node standing on top of the ladder column
                n = (x, y + 1, z)
                if n in self.nodes and n not in seen:
                    seen.add(n)
                    todo.append(n)
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                for (ny, nf, nl) in self.by_col.get((x + dx, z + dz), ()):
                    n = (x + dx, ny, z + dz)
                    if n in seen:
                        continue
                    d = nf - f
                    ok = False
                    if lad:
                        ok = -3.5 <= d <= 1.0
                    elif nl:
                        ok = -1.0 <= d <= 1.0
                    elif d <= 0.5:
                        ok = d >= -3.5
                    elif d <= 1.0:
                        ok = self.head_room(x, f, z)
                    if ok:
                        seen.add(n)
                        todo.append(n)
        return seen


def check(plan, land_z=0, require_sea=True):
    problems = []
    g = Grid(plan, land_z)
    start = None
    for z in range(g.z1, g.z0, -1):
        k = (0, 1, z)
        if k in g.nodes:
            start = k
            break
    if start is None:
        return ["no start outside the fort"]
    seen = g.reach(start)

    def reached_near(x, y, z, r=0, dy=1):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                for yy in range(y - dy, y + dy + 1):
                    if (x + dx, yy, z + dz) in seen:
                        return True
        return False

    for (x, y, z), m in plan.markers.items():
        if m in ("#officer", "#guard", "#reward"):
            if (x, y, z) not in seen:
                problems.append("%s at %s not reachable" % (m, (x, y, z)))
        elif m.startswith("#banner_wall"):
            f = props(m.replace("#banner_wall", "x"))["facing"]
            dx, dz = {"north": (0, 1), "south": (0, -1), "east": (-1, 0), "west": (1, 0)}[f]
            if support(plan.b.get((x + dx, y, z + dz))) is None and not low_floor(plan.b.get((x + dx, y, z + dz), AIR)):
                problems.append("wall banner at %s hangs on nothing" % ((x, y, z),))
            if plan.b.get((x, y, z), AIR) != AIR:
                problems.append("wall banner at %s is inside a block" % ((x, y, z),))
        elif m.startswith("#banner"):
            if plan.b.get((x, y - 1, z), AIR) == AIR:
                problems.append("banner at %s stands on nothing" % ((x, y, z),))
    for (x, y, z, label) in getattr(plan, "targets", []):
        if not reached_near(x, y, z):
            problems.append("%s at %s not reachable" % (label, (x, y, z)))

    # guns: a place to stand beside, a clear line of fire, towards the sea
    for (x, y, z), st in plan.b.items():
        if not base(st).endswith("pirate_cannon") or props(st).get("part") != "head":
            continue
        f = props(st)["facing"]
        dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[f]
        if require_sea and f == "south":
            problems.append("gun at %s faces the land" % ((x, y, z),))
        for t in range(1, 80):
            c = (x + dx * t, y, z + dz * t)
            if not (g.x0 <= c[0] <= g.x1 and g.z0 <= c[2] <= g.z1):
                break
            if solid_line(plan.b.get(c, AIR)):
                problems.append("gun at %s (%s) fires into %s at %s" % ((x, y, z), f, name(plan.b[c]), c))
                break
        fx, fz = x - dx, z - dz
        ok = False
        for (cx, cz) in ((fx - dx, fz - dz), (fx + dz, fz + dx), (fx - dz, fz - dx), (x + dz, z + dx), (x - dz, z - dx)):
            for yy in (y - 1, y, y + 1):
                if (cx, yy, cz) in seen:
                    ok = True
        if not ok:
            problems.append("gun at %s: nowhere to stand beside it" % ((x, y, z),))

    # ladders, doors, beds
    for (x, y, z), st in plan.b.items():
        n = name(st)
        if n == "ladder":
            f = props(st).get("facing", "north")
            dx, dz = {"north": (0, 1), "south": (0, -1), "east": (-1, 0), "west": (1, 0)}[f]
            if support(plan.b.get((x + dx, y, z + dz))) is None:
                problems.append("ladder at %s hangs on nothing" % ((x, y, z),))
        elif n.endswith("_door") and props(st).get("half") == "lower":
            if name(plan.b.get((x, y + 1, z), AIR)) != n:
                problems.append("door at %s has no upper half" % ((x, y, z),))
            if support(plan.b.get((x, y - 1, z))) is None:
                problems.append("door at %s stands on nothing" % ((x, y, z),))
        elif (n.endswith("_bed") or "sleeping_bag" in n) and props(st).get("part") == "head":
            f = props(st)["facing"]
            dx, dz = {"north": (0, 1), "south": (0, -1), "east": (-1, 0), "west": (1, 0)}[f]
            if name(plan.b.get((x + dx, y, z + dz), AIR)) != n:
                problems.append("bed at %s has no foot" % ((x, y, z),))

    # floating pieces: every block joined to the ground (y <= 0) through its neighbours
    solid = {k for k, v in plan.b.items() if v != AIR}
    seen_s = set()
    for k in solid:
        if k in seen_s:
            continue
        comp = [k]
        seen_s.add(k)
        i = 0
        grounded = False
        while i < len(comp):
            x, y, z = comp[i]
            i += 1
            if y <= 0:
                grounded = True
            for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                n = (x + d[0], y + d[1], z + d[2])
                if n in solid and n not in seen_s:
                    seen_s.add(n)
                    comp.append(n)
        if not grounded:
            problems.append("%d floating block(s) near %s (%s)" % (len(comp), comp[0], name(plan.b[comp[0]])))
    return problems
