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
        "redstone_wire", "cobweb", "light", "fishing_net", "bounty_poster") + THIN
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
    #: strict: the body's own height is checked when stepping half a block up or down (a step under a low lintel
    #: cannot be climbed: the head hits the lintel before the feet are on the step)
    strict = False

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

    def clear(self, x, f0, f1, z):
        """Open from the floor at f0 up to the height f1 in column (x, z)."""
        import math
        return all(is_open(self.at(x, y, z)) or is_ladder(self.at(x, y, z)) for y in range(math.floor(f0 + 0.01), math.floor(f1) + 1)
                   if not (y == math.floor(f0 + 0.01) and low_floor(self.at(x, y, z))))

    def head_room(self, x, f, z):
        """Room above the head to jump one block up (the head goes up to f + 2.8)."""
        import math
        top = math.floor(f + 2.79)
        return all(is_open(self.at(x, y, z)) for y in range(math.floor(f) + 1, top + 1))

    def succ(self, k, max_drop=3.5):
        """Where a player standing at node k can go in one move (drops up to max_drop blocks)."""
        x, y, z = k
        f, lad = self.nodes[k]
        out = []
        if lad:
            for dy in (-1, 1):
                n = (x, y + dy, z)
                if n in self.nodes:
                    out.append(n)
        else:
            # falling straight down a shaft (off a ladder top, through an opening)
            pass
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for (ny, nf, nl) in self.by_col.get((x + dx, z + dz), ()):
                n = (x + dx, ny, z + dz)
                d = nf - f
                ok = False
                if lad:
                    ok = -max_drop <= d <= 1.0
                elif nl:
                    ok = -1.0 <= d <= 1.0
                elif d <= 0.5:
                    ok = d >= -max_drop
                    if ok and self.strict and d > 0:
                        # half a block up: the body rises in the column it is leaving
                        ok = self.clear(x, f, nf + 1.79, z)
                    if ok and self.strict and d < 0:
                        # going down: the body is still at its old height when it enters the next column
                        ok = self.clear(x + dx, nf, f + 1.79, z + dz)
                    if ok and d < -1.0:
                        # a drop: the column in front must be open all the way down
                        ok = all(is_open(self.at(x + dx, yy, z + dz)) or is_ladder(self.at(x + dx, yy, z + dz))
                                 for yy in range(ny, y + 2))
                elif d <= 1.0:
                    ok = self.head_room(x, f, z)
                if ok:
                    out.append(n)
        return out

    def reach(self, start, max_drop=3.5):
        seen = {start}
        todo = [start]
        while todo:
            k = todo.pop()
            for n in self.succ(k, max_drop):
                if n not in seen:
                    seen.add(n)
                    todo.append(n)
        return seen

    def traps(self, start, region):
        """Places inside the fort a player (or a sailor) can get to, falling from anywhere, but cannot get out of."""
        fwd = self.reach(start, max_drop=64)
        back_edges = {}
        for k in fwd:
            for n in self.succ(k, max_drop=64):
                back_edges.setdefault(n, []).append(k)
        # the way out: back to the gate, or out over the edge of the fort to the open world (beach, sea)
        back = {start}
        for k in fwd:
            x, y, z = k
            if (x, z) not in region:
                continue
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                # over the edge of the fort: walk or fall out onto the beach, or into the sea
                if (x + dx, z + dz) not in region and is_open(self.at(x + dx, y, z + dz)) and is_open(self.at(x + dx, y + 1, z + dz)):
                    back.add(k)
                    break
        todo = list(back)
        while todo:
            k = todo.pop()
            for n in back_edges.get(k, ()):
                if n not in back:
                    back.add(n)
                    todo.append(n)
        return [k for k in fwd - back if (k[0], k[2]) in region]

    def dead_flights(self, flights):
        """Top steps of the fort's flights of stairs with nothing to step onto in front (you hop off the side)."""
        out = []
        for (x, y, z, f) in flights:
            if name(self.at(x, y, z) or AIR) and not name(self.at(x, y, z) or AIR).endswith("_stairs"):
                continue                       # the flight was built over since
            dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[f]
            # a landing level with the top of the last step, ahead or to a side (not back down the flight)
            if not any((x + ax, y + 1, z + az) in self.nodes and abs(self.nodes[(x + ax, y + 1, z + az)][0] - (y + 1)) < 0.01
                       for ax, az in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (ax, az) != (-dx, -dz)):
                out.append((x, y, z))
        return out

    def stair_jumps(self, seen):
        """Steps of a flight of stairs a player has to jump: the flight does not meet its landing."""
        out = []
        for k in seen:
            x, y, z = k
            f, lad = self.nodes[k]
            if lad:
                continue
            on_stair = name(self.at(x, y - 1, z) or AIR).endswith("_stairs") or (f % 1 == 0.5 and name(self.at(x, y, z) or AIR).endswith("_stairs"))
            if not on_stair:
                continue
            st = self.at(x, y - 1, z) if name(self.at(x, y - 1, z) or AIR).endswith("_stairs") else self.at(x, y, z)
            facing = props(st).get("facing")
            for n in self.succ(k):
                d = self.nodes[n][0] - f
                if 0.5 < d <= 1.0 and not self.nodes[n][1]:
                    mv = {(0, -1): "north", (0, 1): "south", (1, 0): "east", (-1, 0): "west"}[(n[0] - x, n[2] - z)]
                    if mv != facing:
                        out.append((k, n))
        return out


def check(plan, land_z=0, require_sea=True, start=None, covered_only=False, people=("#officer", "#guard", "#reward")):
    problems = []
    g = Grid(plan, land_z)
    for z in range(g.z1, g.z0, -1):
        if start is not None:
            break
        k = (0, 1, z)
        if k in g.nodes:
            start = k
            break
    if start is None:
        return ["no start outside the fort"]
    seen = g.reach(start)
    region = g.cols
    for size, k in groups(g.traps(start, region)):
        problems.append("trap of %d cell(s) at %s: who falls in there cannot get out" % (size, k))
    for (a, b) in g.stair_jumps(seen):
        if (a[0], a[2]) in region:
            problems.append("stairs at %s: a jump is needed to %s" % (a, b))
    for k in g.dead_flights(getattr(plan, "flights", [])):
        problems.append("stairs at %s lead nowhere: no landing straight ahead of the top step" % (k,))

    def reached_near(x, y, z, r=0, dy=1):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                for yy in range(y - dy, y + dy + 1):
                    if (x + dx, yy, z + dz) in seen:
                        return True
        return False

    for (x, y, z), m in plan.markers.items():
        if m in people:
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
    for size, k in groups(dark_spots(plan, g, seen, covered_only)):
        problems.append("%d dark cell(s) near %s: monsters can spawn there" % (size, k))
    return problems


def groups(cells):
    """Joined cells (neighbours, one up or down allowed) -> [(size, first cell)]."""
    left = set(cells)
    out = []
    while left:
        k = min(left)
        left.discard(k)
        comp = [k]
        i = 0
        while i < len(comp):
            x, y, z = comp[i]
            i += 1
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1), (0, 0)):
                for dy in (-1, 0, 1):
                    n = (x + dx, y + dy, z + dz)
                    if n in left:
                        left.discard(n)
                        comp.append(n)
        out.append((len(comp), k))
    return out


# ------------------------------------------------------------------ light (monsters spawn where block light is 0)

LIGHTS = {"lantern": 15, "soul_lantern": 10, "torch": 14, "wall_torch": 14, "campfire": 15, "glowstone": 15, "sea_lantern": 15,
          "jack_o_lantern": 15, "shroomlight": 15, "ochre_froglight": 15, "verdant_froglight": 15, "pearlescent_froglight": 15,
          "lava": 15, "fire": 15, "soul_torch": 10, "soul_wall_torch": 10, "end_rod": 14, "sconce_wall": 14, "sconce": 14,
          "brewing_stand": 1}
SEE_THROUGH = ("glass", "leaves", "chest", "lectern", "anvil", "cauldron", "bed", "door", "trapdoor", "cannon", "lantern",
               "chain", "iron_bars", "pane", "fence", "fence_gate", "wall", "banner", "carpet", "ladder", "campfire", "sleeping_bag",
               "flower_pot", "globe", "sack", "candle", "end_rod", "torch", "sign", "button", "pressure_plate", "rail", "lever",
               "brewing_stand", "enchanting_table", "stonecutter", "grindstone", "bell", "conduit", "scaffolding", "water", "war_table",
               "light", "tavern_table", "tavern_chair", "bar_stool", "tavern_bench", "copix_throne", "piano", "rum_barrel", "rope_coil", "hanging_cage",
               "fishing_net", "bounty_poster", "stairs", "slab", "jar", "awning", "bunting", "sconce", "trapdoor", "potted", "skull", "head",
               "hammock", "treasure_pile", "cannonball", "rope", "item_shelf", "notice_board", "cage")


def opaque(st):
    if st is None or st == AIR:
        return False
    n = name(st)
    if any(n == k or n.endswith("_" + k) or n.endswith(k) for k in SEE_THROUGH):
        return False
    return not is_open(st)


def emission(st):
    if st is None or st == AIR:
        return 0
    n = name(st)
    if n == "campfire" and props(st).get("lit") == "false":
        return 0
    if n == "light":
        return int(props(st).get("level", 15))
    if n.endswith("candle") and props(st).get("lit") == "true":
        return 3 * int(props(st).get("candles", 1))
    return LIGHTS.get(n, 0)


def light_map(b, box):
    """Block light everywhere in box ((x0,y0,z0),(x1,y1,z1)), as Minecraft spreads it (one less per block)."""
    (x0, y0, z0), (x1, y1, z1) = box
    level = {}
    buckets = [[] for _ in range(16)]
    for k, st in b.items():
        e = emission(st)
        if e:
            level[k] = e
            buckets[e].append(k)
    for lv in range(15, 1, -1):
        for k in buckets[lv]:
            if level.get(k, 0) != lv:
                continue
            x, y, z = k
            for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                n = (x + d[0], y + d[1], z + d[2])
                if not (x0 <= n[0] <= x1 and y0 <= n[1] <= y1 and z0 <= n[2] <= z1):
                    continue
                if opaque(b.get(n)):
                    continue
                if level.get(n, 0) < lv - 1:
                    level[n] = lv - 1
                    buckets[lv - 1].append(n)
    return level


def spawn_empty(st):
    if st is None or st == AIR:
        return True
    n = name(st)
    return n in ("torch", "wall_torch", "grass", "fern", "button", "lever", "tripwire") or n.endswith("_sign") or n.endswith("_button")


def spawn_floor(st):
    if support(st) != 1.0:
        return False
    n = name(st)
    if n.endswith("_slab"):
        return props(st).get("type") in ("top", "double")
    return not any(k in n for k in ("glass", "leaves", "ice", "barrier", "lantern", "glowstone", "froglight", "sea_lantern",
                                    "shroomlight", "jack_o_lantern", "magma", "slime", "honey", "soul_sand", "hopper", "_bed",
                                    "chest", "barrel", "lectern", "anvil", "cauldron", "cannon", "sack", "globe", "war_table",
                                    "tavern_", "bar_stool", "piano", "rum_barrel", "hanging_cage", "treasure_pile"))


def spawn_cells(plan, g, seen, covered_only=False):
    """Cells a monster could spawn in that the fort cares about: walked on, or under a roof."""
    b = plan.b
    out = []
    covered_cache = {}
    for (x, z) in g.cols:
        ys = sorted(k[1] for k in plan_column(plan, x, z))
        for y in range(1, (ys[-1] + 2) if ys else 2):
            if not spawn_floor(b.get((x, y - 1, z))):
                continue
            if not (spawn_empty(b.get((x, y, z))) and spawn_empty(b.get((x, y + 1, z)))):
                continue
            covered = any(not is_open(b.get((x, yy, z), AIR)) for yy in range(y + 2, y + 14))
            if covered or ((x, y, z) in seen and not covered_only):
                out.append((x, y, z))
    return out


_COLS = {}


def plan_column(plan, x, z):
    key = id(plan.b)
    if _COLS.get("key") != key:
        cols = {}
        for k, v in plan.b.items():
            if v != AIR:
                cols.setdefault((k[0], k[2]), []).append(k)
        _COLS.clear()
        _COLS["key"] = key
        _COLS["cols"] = cols
    return _COLS["cols"].get((x, z), [])


def dark_spots(plan, g, seen, covered_only=False):
    cells = spawn_cells(plan, g, seen, covered_only)
    if not cells:
        return []
    xs = [c[0] for c in cells]
    ys = [c[1] for c in cells]
    zs = [c[2] for c in cells]
    lm = light_map(plan.b, ((min(xs) - 16, -2, min(zs) - 16), (max(xs) + 16, max(ys) + 20, max(zs) + 16)))
    return [c for c in cells if lm.get(c, 0) == 0]
