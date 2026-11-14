"""
Player accessibility check of the ship designs (anchored ships are real blocks: everything must be reachable without breaking
anything). Movement model: walk, step up stairs/slabs, jump one block (with head room), drop up to 3, climb ladders,
open doors and trapdoors. Reports the rooms nobody can enter and the containers nobody can open.
"""
import math
import collections

OPENABLE = ("door", "trapdoor", "fence_gate")
THIN = ("carpet", "pressure_plate", "torch", "button", "rail", "snow", "lever")


def name(st):
    return st.split("[")[0].split(":")[-1] if st else ""


def passable(st):
    if st is None:
        return True
    n = name(st)
    return any(w in n for w in OPENABLE) or any(w in n for w in THIN) or n == "ladder" or "ladder" in n


def floor_ok(st):
    """Can stand on top of this block."""
    if st is None:
        return False
    n = name(st)
    if any(w in n for w in THIN) or n.endswith("ladder"):
        return False
    if "door" in n and "trapdoor" not in n:
        return False
    if "trapdoor" in n:
        return "half=top" in st and "open=false" in st
    if any(w in n for w in ("fence", "pane", "bars", "wall", "lantern", "chain", "flag")):
        return False
    return True


class Access:
    def __init__(self, ship):
        self.ship = ship
        self.b = ship.b

    def g(self, c):
        return self.b.get(c)

    def stand(self, c):
        x, y, z = c
        here, head, below = self.g(c), self.g((x, y + 1, z)), self.g((x, y - 1, z))
        if not passable(head):
            return False
        n = name(here)
        if n.endswith("stairs") or (n.endswith("slab") and "type=bottom" in here):
            return passable(self.g((x, y + 2, z)))          # feet at +0.5: a player needs 1.8 blocks above that
        if not passable(here):
            return False
        if "ladder" in n:
            return True
        return floor_ok(below) or "ladder" in name(below)

    def height(self, c):
        """Feet height bonus: 0.5 when standing in a stairs or bottom slab cell."""
        n = name(self.g(c))
        return 0.5 if (n.endswith("stairs") or (n.endswith("slab") and "type=bottom" in (self.g(c) or ""))) else 0.0

    def top(self, c):
        """Highest level the feet reach on this cell: the full back of a stair counts (walking over it)."""
        n = name(self.g(c))
        return c[1] + (1.0 if n.endswith("stairs") else self.height(c))

    def neighbours(self, c):
        x, y, z = c
        here = name(self.g(c))
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1, -2, -3):
                n = (x + dx, y + dy, z + dz)
                if not self.stand(n):
                    continue
                if dy == 1:
                    # step onto stairs/slab, or jump with head room above our head
                    rise = 1 + self.height(n) - self.height(c)
                    if rise > 0.6 and not passable(self.g((x, y + 2, z))):
                        continue
                    if rise > 1.25:
                        continue
                elif dy < 0:
                    # falling: the cells we pass through must be free
                    if any(not passable(self.g((x + dx, y + k, z + dz))) for k in range(dy + 1, 2)):
                        continue
                # head room while crossing: the body (1.8 high) is at the higher of the two levels until it steps
                # down or after it steps up, so both columns must be clear up to there (a deck above a staircase
                # must be open over every step a player's head passes under)
                if dy != 0 or self.top(c) != self.top(n):
                    top = int(math.floor(max(self.top(c), self.top(n)) + 1.79))
                    if any(not passable(self.g((n[0], k, n[2]))) for k in range(n[1] + 1, top + 1)):
                        continue
                    if any(not passable(self.g((x, k, z))) for k in range(y + 1, top + 1)):
                        continue
                yield n
        if "ladder" in here or "ladder" in name(self.g((x, y - 1, z))):
            for dy in (1, -1):
                n = (x, y + dy, z)
                if (self.stand(n) or "ladder" in name(self.g(n))) and passable(self.g(n)):
                    yield n

    def reach(self, starts):
        seen = set(s for s in starts if self.stand(s))
        q = collections.deque(seen)
        while q:
            c = q.popleft()
            for n in self.neighbours(c):
                if n not in seen:
                    seen.add(n)
                    q.append(n)
        return seen

    def report(self, starts):
        ok = self.reach(starts)
        ship = self.ship
        # rooms = connected interior air cells
        free = {c for c in ship.interior if passable(self.g(c))}
        rooms, done = [], set()
        for c in free:
            if c in done:
                continue
            comp, st = set(), [c]
            while st:
                d = st.pop()
                if d in comp or d not in free:
                    continue
                comp.add(d)
                x, y, z = d
                st += [(x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)]
            done |= comp
            rooms.append(comp)
        bad_rooms = [r for r in rooms if len(r) >= 2 and not (r & ok)]
        # containers: a reachable spot next to it (or one block lower/higher), and room to open a chest
        bad_boxes = []
        for (x, y, z), st in self.b.items():
            n = name(st)
            if not (n.endswith("chest") or n == "barrel" or n.endswith("_crate") or n == "sack"):
                continue
            near = any((x + dx, y + dy, z + dz) in ok for dx in (-1, 0, 1) for dz in (-1, 0, 1) for dy in (-1, 0, 1) if (dx or dz))
            if not near:
                near = (x, y + 1, z) in ok
            lid = not n.endswith("chest") or passable(self.g((x, y + 1, z)))
            if not near or not lid:
                bad_boxes.append(((x, y, z), n, "no access" if not near else "lid blocked"))
        # every stair must be usable from both ends, every door from both sides
        bad_ways = []
        for (x, y, z), st in self.b.items():
            n = name(st)
            if n.endswith("stairs") and "half=bottom" in st:
                if (x, y, z) not in ok:
                    bad_ways.append(((x, y, z), n, "stair unreachable"))
                else:
                    # in the direction it climbs: the low side and the top must both be open (not just a way in from the side)
                    f = st.split("facing=")[1].split(",")[0].split("]")[0]
                    dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[f]
                    low, hi = (x - dx, y, z - dz), (x + dx, y + 1, z + dz)
                    if not (low in ok or name(self.g(low)).endswith("stairs")):
                        bad_ways.append(((x, y, z), n, "stair foot blocked"))
                    if not (hi in ok or name(self.g(hi)).endswith("stairs")):
                        bad_ways.append(((x, y, z), n, "stair top blocked"))
            if n.endswith("_door") and "half=lower" in st:
                f = st.split("facing=")[1].split(",")[0].split("]")[0]
                dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[f]
                a_ok = (x + dx, y, z + dz) in ok
                b_ok = (x - dx, y, z - dz) in ok
                if not (a_ok and b_ok):
                    bad_ways.append(((x, y, z), n, "door side blocked"))
        # every place you can get to, you must be able to leave (no one-way drops into a hold or a cabin)
        rev = collections.defaultdict(set)
        for c in ok:
            for n in self.neighbours(c):
                rev[n].add(c)
        back = set(s for s in starts if s in ok)
        q = collections.deque(back)
        while q:
            c = q.popleft()
            for p in rev[c]:
                if p not in back:
                    back.add(p)
                    q.append(p)
        # (only aboard: outside the hull, a ledge you drop onto from a gangway just leads to the sea)
        traps = [(c, name(self.g(c)), "no way back") for c in ok if c not in back and 0 <= c[2] < ship.L and abs(c[0]) <= max(0, ship.rtop(c[2]))]
        return ok, bad_rooms, bad_boxes + bad_ways + traps
