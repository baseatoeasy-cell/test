"""The Admiral's base: Alexandre's Navy fortress (tools/structures_src/admiral_base.schem, 04/12/2026) made into a plan the
game raises in the open sea (world/NavyBasePiece.java), with what lives there.

    python3 tools/make_navy_base.py [--map DIR]

What it does to the build:
- the cell broken by an explosion (middle floor of the prison, first cell of the lower right row) is rebuilt as its
  neighbour (the next cell along, 7 blocks on);
- the 3 lapis blocks marking the Admiral's office give way to his desk and his seat (thieves_tides:admiral_desk, a
  three-part desk, and thieves_tides:admiral_seat), his back to the north wall, facing the stairs;
- the blocks of other mods fall back on vanilla blocks when the mod is not there ("mod:block|minecraft:block").
Its markers (plan space: x, z from the middle of the build, y from the sea's surface, y = 0 the first layer of air):
- navy_gun[post|wall]: a gun of the fort (crewed by the Navy): post = the towers and the pier at the back, each with its
  own gunner; wall = the ramparts and the quay, served when an enemy comes; gunner[post|wall]: where its gunner stands;
- patrol[ring,i]: the round on the ramparts (ring 0) and on the quay (ring 1), in order;
- guard: the front stairs and the pier; officer[yaw] / commander[yaw]: at their desks (sitting);
- jailer[swordsman|officer|commander,yaw]: the guard of each floor of the prison, at his desk;
- prisoner[pirate|gunner|captain|corsair]: in the cells (the lower the floor, the stronger); beast: the Behemoth
  Ravager, behind the netherite door; infirmary: the beds of the two rest rooms; admiral[yaw]: his seat (later);
- loot[navy|food|ammo]: chests and some barrels; nbt[...]: the data of a block (banners, signs, statues...).
Exported to data/thieves_tides/islands/navy_base.json.gz (TortugaPlan's format; the columns as runs that differ from
the sea: water below y 0, air above).
"""
import gzip
import json
import math
import os
import random
import sys
from collections import Counter

import nbtlib
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
SRC = os.path.join(HERE, "structures_src", "admiral_base.schem")
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "thieves_tides", "islands", "navy_base.json.gz")
SEA = 35                 # the schematic's first layer of air above the sea (its water reaches y 34)
CX, CZ = 76, 66          # the middle of the build (the Admiral's office and the prison's netherite cell are on x 76)
RNG = random.Random(1204)

FALLBACK = {
    "cfm:spruce_chair": "minecraft:spruce_stairs", "cfm:spruce_park_bench": "minecraft:spruce_stairs",
    "cfm:spruce_table": "minecraft:spruce_fence", "cfm:spruce_coffee_table": "minecraft:spruce_slab",
    "cfm:spruce_desk": "minecraft:spruce_planks", "cfm:stripped_spruce_desk": "minecraft:stripped_spruce_wood",
    "cfm:spruce_desk_cabinet": "minecraft:barrel", "cfm:spruce_cabinet": "minecraft:barrel",
    "cfm:stripped_spruce_bedside_cabinet": "minecraft:barrel", "cfm:spruce_kitchen_counter": "minecraft:spruce_planks",
    "cfm:spruce_kitchen_drawer": "minecraft:barrel", "cfm:brown_sofa": "minecraft:brown_wool", "cfm:white_sofa": "minecraft:white_wool",
    "farmersdelight:stove": "minecraft:smoker", "farmersdelight:rice_bag": "minecraft:hay_block",
    "irons_spellbooks:wisewood_bookshelf": "minecraft:bookshelf",
    "mcwholidays:half_cobweb": "minecraft:cobweb", "mcwholidays:triangle_cobweb": "minecraft:cobweb",
    "mcwholidays:hay_wheelbarrow": "minecraft:hay_block",
    "supplementaries:netherite_door": "minecraft:iron_door", "supplementaries:sconce_wall": "minecraft:wall_torch",
    "supplementaries:sconce_wall_soul": "minecraft:soul_wall_torch", "supplementaries:sconce": "minecraft:torch",
    "supplementaries:sconce_soul": "minecraft:soul_torch",
    "irons_spellbooks:wisewood_bookshelf": "minecraft:bookshelf",
}
FALLBACK_AIR = ("farmersdelight:", "irons_spellbooks:book_stack", "mcwholidays:", "supplementaries:")
# block entities whose data is kept (the rest are filled by the game: beds, empty furniture; chests get loot)
KEEP_DATA = ("minecraft:banner", "minecraft:sign", "supplementaries:statue", "supplementaries:notice_board",
             "supplementaries:globe", "supplementaries:clock_block", "supplementaries:hourglass", "supplementaries:key_lockable_tile")
PASSABLE = ("air", "lantern", "chain", "torch", "sconce", "carpet", "button", "sign", "banner", "cobweb", "skeleton", "bat_sleeping",
            "spider_wall", "candle", "flower", "pressure_plate", "light", "water")
DIRS = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
YAW = {"south": 0, "west": 90, "north": 180, "east": 270}
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}


def load():
    r = nbtlib.load(SRC)
    W, H, L = int(r["Width"]), int(r["Height"]), int(r["Length"])
    pal = {int(v): str(k) for k, v in r["Palette"].items()}
    data = bytes(np.array(r["BlockData"], dtype=np.int8).astype(np.uint8))
    out, i = [], 0
    while i < len(data):
        v = s = 0
        while True:
            b = data[i]
            i += 1
            v |= (b & 0x7F) << s
            s += 7
            if not b & 0x80:
                break
        out.append(v)
    a = np.array(out, dtype=np.int32).reshape(H, L, W)
    bes = {tuple(int(c) for c in be["Pos"]): be for be in r["BlockEntities"]}
    return W, H, L, pal, a, bes


class Build:
    def __init__(self):
        self.W, self.H, self.L, pal, self.a, self.bes = load()
        self.names = dict(pal)
        self.ids = {v: k for k, v in pal.items()}
        self.markers = []
        self.cell_cells = {}

    def name(self, x, y, z):
        if 0 <= x < self.W and 0 <= y < self.H and 0 <= z < self.L:
            return self.names[int(self.a[y, z, x])]
        return "minecraft:air"

    def set(self, x, y, z, state):
        if state not in self.ids:
            k = max(self.names) + 1
            self.names[k] = state
            self.ids[state] = k
        self.a[y, z, x] = self.ids[state]

    def passable(self, x, y, z):
        b = self.name(x, y, z).split("[")[0].split(":")[1]
        return any(p in b for p in PASSABLE) and "stairs" not in b

    def standable(self, x, y, z):
        below = self.name(x, y - 1, z).split("[")[0].split(":")[1]
        return (self.passable(x, y, z) and "water" not in self.name(x, y, z) and self.passable(x, y + 1, z)
                and not self.passable(x, y - 1, z) and not any(k in below for k in ("fence", "cannon", "bed", "wall")))

    def mark(self, x, y, z, kind, arg=""):
        self.markers.append((x - CX, y - SEA, z - CZ, "#" + kind + ("[" + arg + "]" if arg else "")))

    # ------------------------------------------------------------------ fixes

    def seal_sea(self):
        """(05/12: Alexandre's trenches in the sea) The schematic's border is air all round, down to its bottom: below
        the sea, every air block the open sea reaches (through air or water) is the sea."""
        from collections import deque
        W, L = self.W, self.L

        def fluid(x, y, z):
            n = self.name(x, y, z).split("[")[0]
            return n == "minecraft:air" or n in ("minecraft:water", "minecraft:seagrass", "minecraft:tall_seagrass", "minecraft:kelp", "minecraft:kelp_plant")
        seen, q = set(), deque()
        for y in range(SEA):
            for x in range(W):
                q.extend([(x, y, 0), (x, y, L - 1)])
            for z in range(L):
                q.extend([(0, y, z), (W - 1, y, z)])
        while q:
            p = q.popleft()
            x, y, z = p
            if p in seen or not (0 <= x < W and 0 <= z < L and 0 <= y < SEA) or not fluid(x, y, z):
                continue
            seen.add(p)
            q.extend([(x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)])
        n = 0
        for p in seen:
            if self.name(*p) == "minecraft:air":
                self.set(*p, "minecraft:water[level=0]")
                n += 1
        return n

    def clear_marks(self):
        """(08/12) The two redstone blocks Alexandre set at opposite corners to place the schematic: gone (air; the
        one under the sea becomes water with seal_sea)."""
        air = next(k for k, v in self.names.items() if v == "minecraft:air")
        n = 0
        for k, v in list(self.names.items()):
            if v == "minecraft:redstone_block":
                n += int((self.a == k).sum())
                self.a[self.a == k] = air
        return n

    def repair_cell(self):
        """The cell broken by an explosion: middle floor, lower right row, the first cell (x 94..100): its floor, door,
        walls and bed as the next cell's (x 101..107)."""
        for y in range(19, 22):
            for z in range(54, 65):
                for x in range(94, 101):
                    self.a[y, z, x] = self.a[y, z, x + 7]
        for (x, y, z), be in list(self.bes.items()):
            if 101 <= x <= 107 and 19 <= y <= 21 and 54 <= z <= 64:
                nb = nbtlib.Compound(be)
                nb["Pos"] = nbtlib.IntArray([x - 7, y, z])
                self.bes[(x - 7, y, z)] = nb

    def office(self):
        """The lapis (x 76, y 83..85, z 34) is where the Admiral sits: his seat at z 31, back to the north wall, his
        desk before him (x 75..77, z 33), facing south, the stairs and the rest of the room."""
        for y in (83, 84, 85):
            self.set(76, y, 34, "minecraft:air")
        self.set(76, 83, 31, "thieves_tides:admiral_seat[facing=south,half=lower]")
        self.set(76, 84, 31, "thieves_tides:admiral_seat[facing=south,half=upper]")
        for x, part in ((75, "right"), (76, "center"), (77, "left")):
            self.set(x, 83, 33, "thieves_tides:admiral_desk[facing=south,part=%s]" % part)
        self.mark(76, 83, 31, "admiral", "0")

    # the room (x 67..85, z 28..41, floor at y 82, 5 blocks high), the way down (the opening in the floor, x 71..75,
    # z 37..40): everything stands along the walls; the middle stays free for him (1.5 wide, 4.6 high) to get up, walk
    # round his desk and go down (office_check)
    OFFICE = (67, 85, 28, 41, 83)

    def office_furnish(self):
        """His office lived in: a Navy rug, bookshelves and charts, the wall of the wanted, a fireplace with two
        chairs, his sabres and guns on the wall, flags behind his seat, a sideboard with a globe and an hourglass,
        seized rum and doubloons, sea chests, plants; lit by sconces, hanging lanterns and candles."""
        y = 83
        self.set(79, y, 34, "minecraft:air")                                   # the lantern on the floor
        # the rug: gold border, navy field, from the seat to the visitors' chairs
        for x in range(70, 83):
            for z in range(29, 37):
                if self.name(x, y, z) != "minecraft:air":
                    continue
                below = self.name(x, y - 1, z)
                if any(k in below for k in ("stairs", "slab", "trapdoor", "air")):
                    continue                                   # (08/12) never on a step: the stairs up from below end here
                border = x in (70, 82) or z in (29, 36)
                self.set(x, y, z, "minecraft:yellow_carpet" if border else "minecraft:blue_carpet")
        # two chairs for his visitors, before the desk: the mod's own (players and the crews sit on them), facing him
        for x in (75, 77):
            self.set(x, y, 35, "thieves_tides:tavern_chair[facing=north]")
        # north wall, behind his seat: the Navy's flags, two seascapes, plants
        for x in (73, 79):
            self.set(x, 86, 28, "minecraft:blue_wall_banner[facing=south]")
            self.mark(x, 86, 28, "nbt", '{Patterns:[{Pattern:"bo",Color:4},{Pattern:"flo",Color:0},{Pattern:"bts",Color:4}]}')
        self.mark(69, 85, 28, "painting", "minecraft:sea,south")
        self.mark(83, 85, 28, "painting", "minecraft:sunset,south")
        for x, plant in ((67, "minecraft:potted_fern"), (85, "minecraft:potted_fern")):
            self.set(x, y, 28, plant)
        for x in (68, 69, 70):
            self.set(x, y, 28, "cfm:spruce_cabinet[facing=south]")
        self.set(68, 84, 28, "supplementaries:hourglass[facing=south]")
        self.set(70, 84, 28, "minecraft:blue_candle[candles=3,lit=true]")
        for x in (82, 83, 84):
            self.set(x, y, 28, "cfm:spruce_cabinet[facing=south]")
        self.set(82, 84, 28, "minecraft:white_candle[candles=2,lit=true]")
        self.set(84, 84, 28, "thieves_tides:treasure_pile[facing=south]")
        # west wall: his library, the charts (lectern, cartography table), the wall of the wanted, a sea chest
        for z in range(29, 34):
            for yy in (83, 84, 85):
                self.set(67, yy, z, "minecraft:bookshelf" if (z + yy) % 3 else "irons_spellbooks:wisewood_bookshelf")
        self.set(67, 86, 30, "minecraft:lantern[hanging=false]")
        self.set(67, 86, 32, "irons_spellbooks:book_stack")
        self.set(69, y, 31, "thieves_tides:tavern_chair[facing=west]")          # a chair to read in, by the shelves
        self.set(67, y, 35, "minecraft:lectern[facing=east]")
        self.set(67, y, 36, "minecraft:cartography_table")
        self.set(67, 84, 36, "minecraft:white_candle[candles=1,lit=true]")
        for z in (37, 38, 39, 40):
            for yy in (84, 85):
                self.set(67, yy, z, "thieves_tides:bounty_poster[facing=east]")
        self.set(67, y, 41, "minecraft:chest[facing=east]")
        self.mark(67, y, 41, "loot", "navy")
        self.set(68, y, 41, "minecraft:barrel[facing=up]")
        self.mark(68, y, 41, "loot", "ammo")
        self.set(69, y, 41, "minecraft:potted_azure_bluet")
        # east wall: the fireplace and its two chairs, a white rug, the sabres and the guns on the wall, a sea chest
        for z in (33, 36):
            for yy in (83, 84, 85):
                self.set(85, yy, z, "minecraft:polished_deepslate")
        for z in (34, 35):
            self.set(85, y, z, "minecraft:campfire[facing=west,lit=true,signal_fire=false]")
            self.set(85, 84, z, "minecraft:air")
            self.set(85, 85, z, "minecraft:polished_blackstone_bricks")
            self.set(84, y, z, "minecraft:white_carpet")
            self.set(82, y, z, "thieves_tides:tavern_chair[facing=east]")
        for z in range(33, 37):
            self.set(85, 86, z, "minecraft:deepslate_tile_slab[type=top]")
        self.set(85, 87, 34, "minecraft:blue_candle[candles=2,lit=true]")
        self.set(85, 87, 35, "supplementaries:clock_block[facing=west]")
        self.set(83, y, 34, "cfm:spruce_coffee_table")
        self.set(83, y, 35, "cfm:spruce_coffee_table")
        self.set(83, 84, 35, "minecraft:white_candle[candles=1,lit=true]")
        self.mark(85, 85, 30, "frame", "west,thieves_tides:great_saber")
        self.mark(85, 85, 31, "frame", "west,thieves_tides:navy_cutlass")
        self.mark(85, 85, 38, "frame", "west,thieves_tides:musket")
        self.mark(85, 85, 39, "frame", "west,thieves_tides:flintlock_pistol")
        self.set(85, y, 29, "minecraft:chest[facing=west]")
        self.mark(85, y, 29, "loot", "navy")
        self.set(85, y, 30, "thieves_tides:rope_coil[facing=west]")
        # south wall: the sideboard (a globe, an hourglass, candles, a bottle), the seized rum, a seascape above
        for x in range(79, 84):
            self.set(x, y, 41, "cfm:spruce_cabinet[facing=north]")
        self.set(79, 84, 41, "supplementaries:globe[facing=north]")
        self.set(81, 84, 41, "minecraft:blue_candle[candles=4,lit=true]")
        self.set(82, 84, 41, "supplementaries:hourglass[facing=north]")
        self.set(83, 84, 41, "minecraft:brewing_stand")
        self.mark(80, 86, 41, "painting", "minecraft:water,north")
        self.set(84, y, 41, "thieves_tides:rum_barrel[facing=north]")
        self.set(85, y, 41, "thieves_tides:rum_barrel[facing=west]")
        self.set(85, y, 40, "minecraft:barrel[facing=up]")
        self.mark(85, y, 40, "loot", "food")
        # light: sconces on the walls, lanterns hanging over the shelves and the sideboard (never over his way)
        for (x, yy, z, f) in ((67, 85, 34, "east"), (72, 85, 28, "south"), (80, 85, 28, "south"), (85, 84, 32, "west"),
                              (85, 84, 37, "west"), (77, 85, 41, "north"), (84, 85, 41, "north")):
            self.set(x, yy, z, "supplementaries:sconce_wall[facing=%s,lit=true]" % f)
        for (x, z) in ((68, 31), (81, 40)):
            self.set(x, 87, z, "minecraft:lantern[hanging=true]")

    def office_check(self):
        """Can he (1.5 wide: 2 by 2 blocks, 4.6 high: 5 blocks) get up from his seat, walk round his desk and reach the
        way down? A walk over 2 x 2 squares of the room whose 5 blocks above are free."""
        x0, x1, z0, z1, y = self.OFFICE
        soft = ("air", "carpet", "banner", "bounty_poster", "sconce")

        def free(x, z):
            for dx in (0, 1):
                for dz in (0, 1):
                    for yy in range(y, y + 5):
                        n = self.name(x + dx, yy, z + dz).split("[")[0].split(":")[1]
                        if not any(k in n for k in soft):
                            return False
            return True
        ok = {(x, z) for x in range(x0, x1) for z in range(z0, z1) if free(x, z)}
        starts = [(x, z) for (x, z) in ok if abs(x + 1 - 76.5) <= 3.6 and 29 <= z <= 32 and (x > 76 or x + 1 < 76)]
        assert starts, "no room to stand up beside the seat"
        seen, todo = set(starts), list(starts)
        while todo:
            x, z = todo.pop()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + dx, z + dz)
                if q in ok and q not in seen:
                    seen.add(q)
                    todo.append(q)
        down = [(x, z) for (x, z) in seen if self.name(x, y - 1, z) == "minecraft:air" and self.name(x + 1, y - 1, z + 1) == "minecraft:air"]
        assert down, "the way down cannot be reached"
        sides = {("west" if x < 76 else "east") for (x, z) in seen if 29 <= z <= 32}
        assert sides == {"west", "east"}, "he can only get round his desk by one side: %s" % sides
        return len(seen), len(down)

    def inspection(self):
        """(05/12, walked the whole way on 08/12) The Admiral's daily inspection, on foot from his desk: out of his
        office, down the stairs of the building to the main hall, out by the great door, round the courtyard (the
        training ground, the far side) and back the same way to his desk. The stairs and corridors are 4 blocks high
        and the Admiral 4.6: on his inspection he walks with a slimmer box (0.9 by 2.9, AdmiralEntity.getDimensions:
        a box of 3.9 caught on the ceiling of each flight as he went down it, AutoShot's trial of 08/12), his hat
        brushing the ceilings. Markers: route[adm,i] (every block of the way, 1 by 1 by 4 free, no lantern, chain
        or candle in it) and
        inspect_exit (his desk's front, where it starts and ends)."""
        from collections import deque
        H, L, W = self.a.shape
        pas = np.zeros(max(self.names) + 1, bool)
        for k, v in self.names.items():
            n = v.split("[")[0].split(":")[1]
            # (08/12) what he would knock his head or his shins on is in his way: lanterns, chains, candles
            pas[k] = any(q in n for q in PASSABLE) and "stairs" not in n and "water" not in v \
                and not any(q in n for q in ("lantern", "chain", "candle", "skeleton", "flower_pot", "cobweb"))
        P = pas[self.a]
        ok = P.copy()
        for dy in range(1, 4):
            ok[:-dy] &= P[dy:]
        ok[-3:] = False
        # (08/12) a floor to walk on: not his desk, his seat, a table, a chair, a bed, a barrel... (no climbing on the furniture)
        floor = np.zeros(max(self.names) + 1, bool)
        for k, v in self.names.items():
            n = v.split("[")[0]
            floor[k] = not pas[k] and not any(q in n for q in ("thieves_tides:", "cfm:", "table", "chair", "desk", "fence", "bed", "barrel",
                                                                "lectern", "chest", "anvil", "bench", "stove", "smoker", "furnace", "bookshelf", "crate",
                                                                "farmersdelight:", "supplementaries:", "pot", "cauldron", "lantern", "chain", "candle",
                                                                "skeleton", "cobweb", "carpet", "button", "sign", "banner", "torch"))
        F = floor[self.a]
        fl = np.zeros_like(P)
        fl[1:] = F[:-1]
        ok &= fl

        def nb(c):
            y, z, x = c
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                X, Z = x + dx, z + dz
                if not (0 <= X < W and 0 <= Z < L):
                    continue
                for dy in (0, 1, -1):
                    Y = y + dy
                    # (his box is 2.9 high on his way: stepping down, his head passes over the lower block at the
                    # height he leaves, which these 4 free blocks hold; the same stepping up)
                    if 0 <= Y < H - 4 and ok[Y, Z, X]:
                        yield (Y, Z, X)
                        break

        def path(a, b):
            prev, q = {a: None}, deque([a])
            while q:
                c = q.popleft()
                if c == b:
                    break
                for n in nb(c):
                    if n not in prev:
                        prev[n] = c
                        q.append(n)
            assert b in prev, "the Admiral cannot walk from %s to %s" % (a, b)
            out = [b]
            while prev[out[-1]] is not None:
                out.append(prev[out[-1]])
            return out[::-1]

        def near(x, y, z):
            best, bd = None, 1e9
            for Y in range(y - 2, y + 3):
                for Z in range(z - 6, z + 7):
                    for X in range(x - 6, x + 7):
                        if ok[Y, Z, X]:
                            d = (X - x) ** 2 + (Z - z) ** 2 + 4 * (Y - y) ** 2
                            if d < bd:
                                best, bd = (Y, Z, X), d
            assert best, "no room for the Admiral near %s" % ((x, y, z),)
            return best
        x0, x1, z0, z1, oy = self.OFFICE
        desk = near(76, oy, 32)                      # before his desk, between it and his seat
        stops = [desk] + [near(*t) for t in ((75, 48, 46), (75, 44, 64), (55, 44, 70), (75, 44, 73), (98, 44, 68), (75, 44, 64), (75, 48, 46))] + [desk]
        way = [stops[0]]
        for a, b in zip(stops, stops[1:]):
            way += path(a, b)[1:]
        pts = way                                    # every block of it: he walks it block by block
        for i, (y, z, x) in enumerate(pts):
            self.mark(x, y, z, "route", "adm,%d" % i)
        self.mark(desk[2], desk[0], desk[1], "inspect_exit")
        return len(pts), len(way)

    # ------------------------------------------------------------------ who lives there

    def guns(self):
        heads = []
        for (k, n) in list(self.names.items()):
            pass
        cid = [k for k, v in self.names.items() if "pirate_cannon" in v and "part=head" in v]
        ys, zs, xs = np.nonzero(np.isin(self.a, cid))
        rings = {0: [], 1: []}
        for x, y, z in zip(xs.tolist(), ys.tolist(), zs.tolist()):
            f = self.name(x, y, z).split("facing=")[1].split(",")[0].split("]")[0]
            dx, dz = DIRS[f]
            fx, fz = x - dx, z - dz
            cands = [(fx - dx, y, fz - dz), (fx + dz, y, fz - dx), (fx - dz, y, fz + dx), (x + dz, y, z - dx), (x - dz, y, z + dx)]
            spot = next((c for c in cands if self.standable(*c)), None)
            if spot is None:
                continue                                   # the cannons kept in the arsenal (no room to serve them)
            kind = "post" if y >= 59 or y == 42 else "wall"
            self.mark(x, y, z, "navy_gun", kind)
            self.mark(*spot, "gunner", kind)
            heads.append(((x, y, z), spot, kind))
            if kind == "wall":
                rings[0 if y >= 49 else 1].append(spot)
        self.wall_spots = rings[0] + rings[1]
        return heads

    # ------------------------------------------------------------------ (05/12) the life of the fortress

    ROOMS = {
        # kind: [(y, x0, x1, z0, z1)] -- what the seats of these rooms are for
        "eat": [(44, 28, 47, 34, 65), (44, 104, 124, 33, 67)],             # the two mess halls (and the kitchen's table)
        "study": [(58, 84, 105, 17, 34), (68, 84, 99, 19, 33)],            # the two classrooms
        "read": [(58, 47, 69, 16, 54), (58, 84, 105, 36, 54), (68, 53, 68, 36, 51)],   # the library, the study, the clerks' office
        "meet": [(68, 84, 99, 36, 49)],                                    # the war room
    }
    WORKSHOP = (48, 84, 105, 16, 56)

    def chair_yaw(self, x, y, z):
        n = self.name(x, y, z)
        if "facing=" not in n:
            return 0
        f = n.split("facing=")[1].split(",")[0].split("]")[0]
        return YAW[OPP[f]] if n.startswith("cfm:") else YAW[f]

    def sky(self, x, y, z):
        return all(self.passable(x, yy, z) for yy in range(y, min(self.H, y + 30)))

    def life(self, wall_spots):
        """Where the garrison lives: the seats of the mess halls, the classrooms, the library and the war room, the
        teachers' chairs, the dummies of the training ground, the workbenches of the armoury, the stoves, the beds of the
        dormitories, the benches of the courtyard; who lives there (residents, cooks, teachers); the rounds of the
        ramparts and of the prison's floors and who walks them; the gunners of the walls."""
        acts = Counter()
        chairs_used = set()

        def act(x, y, z, kind, yaw):
            self.mark(x, y, z, "act", "%s,%d" % (kind, yaw))
            acts[kind] += 1
        for kind, rooms in self.ROOMS.items():
            lists = []
            for (y, x0, x1, z0, z1) in rooms:
                chairs = [(x, y, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)
                          if any(k in self.name(x, y, z) for k in ("_chair", "sofa", "park_bench"))
                          and (kind == "eat" or "bench" not in self.name(x, y, z))]
                if not chairs:
                    continue
                if kind == "study":
                    # the teacher stands before his desk (the row of desks facing the class), facing his pupils; they
                    # take the seats nearest him first
                    desks = [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if "_desk" in self.name(x, y, z)]
                    if desks:
                        dx_ = sorted(d[0] for d in desks)[len(desks) // 2]
                        dz_ = min(d[1] for d in desks)
                        t = next(((dx_, y, dz_ - k) for k in (1, 2) if self.standable(dx_, y, dz_ - k)), None)
                        if t:
                            act(*t, "teach", 180)
                            chairs = [c for c in chairs if c[2] < dz_ - 1]          # not behind the teacher's desk
                            chairs.sort(key=lambda c: (c[0] - t[0]) ** 2 + (c[2] - t[2]) ** 2)
                lists.append(chairs)
            # the classes fill side by side (a pupil for one, a pupil for the other...); the rest room by room
            order = [c for k in range(max(map(len, lists), default=0)) for l in lists for c in l[k:k + 1]] if kind == "study" else [c for l in lists for c in l]
            if kind == "eat":
                # (08/12) the tables laid with food first (Farmer's Delight dishes on them): the rest only when they are full
                food = [(x, z) for (y, x0, x1, z0, z1) in rooms for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)
                        if "table" in self.name(x, y, z) and self.name(x, y + 1, z).startswith("farmersdelight:")]
                if food:
                    order.sort(key=lambda c: min((c[0] - f[0]) ** 2 + (c[2] - f[1]) ** 2 for f in food))
            for c in order:
                act(*c, kind, self.chair_yaw(*c))
                chairs_used.add(c)
        # the dummies of the training ground (a target, a hay bale on it): a man before each, facing it
        for y in range(SEA, self.H):
            for z in range(self.L):
                for x in range(self.W):
                    if "target" in self.name(x, y, z) and "hay_block" in self.name(x, y + 1, z):
                        for dx, dz in ((0, -2), (0, 2), (2, 0), (-2, 0)):
                            sy = next((yy for yy in (y - 1, y) if self.standable(x + dx, yy, z + dz)), None)
                            if sy is not None:
                                act(x + dx, sy, z + dz, "train", int(math.degrees(math.atan2(dx, -dz))) % 360)
                                break
        # the workbenches of the armoury and the stoves of the kitchen: a man at each, facing it, with his tool
        y0, x0, x1, z0, z1 = self.WORKSHOP
        tools = (("smithing_table", "minecraft:iron_ingot"), ("anvil", "minecraft:iron_ingot"), ("fletching_table", "minecraft:arrow"),
                 ("cartography_table", "minecraft:map"))
        for (x, y, z, kinds, what) in [(x, y0, z, tools, "work") for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)] + \
                [(x, 44, z, (("stove", "farmersdelight:skillet|minecraft:bowl"),), "cook") for x in range(100, 126) for z in range(30, 45)]:
            prop = next((t for k, t in kinds if k in self.name(x, y, z)), None)
            if prop is None:
                continue
            for dx, dz in DIRS.values():
                if self.standable(x + dx, y, z + dz):
                    self.mark(x + dx, y, z + dz, "act", "%s,%d,%s" % (what, int(math.degrees(math.atan2(dx, -dz))) % 360, prop))
                    acts[what] += 1
                    break
        # the dormitories' beds; the benches of the courtyard, then men chatting in pairs in the courtyard
        bid = [k for k, v in self.names.items() if v.startswith("minecraft:white_bed") and "part=head" in v]
        ys, zs, xs = np.nonzero(np.isin(self.a, bid))
        beds = [(x, y, z) for x, y, z in zip(xs.tolist(), ys.tolist(), zs.tolist()) if y >= SEA]
        for b in beds:
            act(*b, "sleep", 0)
        for y in (42, 44):
            for z in range(self.L):
                for x in range(self.W):
                    if "park_bench" in self.name(x, y, z) and (x, y, z) not in chairs_used:
                        act(x, y, z, "lounge", self.chair_yaw(x, y, z))
        yard = [(x, 44, z) for z in range(56, 92) for x in range(44, 110)
                if all(self.standable(x + dx, 44, z) and self.sky(x + dx, 46, z) for dx in (-2, -1, 0, 1, 2, 3))
                and all(self.standable(x, 44, z + dz) and self.sky(x, 46, z + dz) for dz in (-2, -1, 1, 2))]
        pairs = []
        for c in yard:
            if all(abs(c[0] - p[0]) + abs(c[2] - p[2]) > 7 for p in pairs):
                pairs.append(c)
        for (x, y, z) in pairs[:7]:
            act(x, y, z, "lounge", 270)                    # facing east, at his mate (yaw 270: +x)
            act(x + 1, y, z, "lounge", 90)
        # who lives there: residents (cooks and teachers among them), each with his bed
        teach = sum(1 for m in self.markers if m[3].startswith("#act[teach"))
        duties = ["cook"] * 3 + ["teach"] * teach + [""] * 20
        for i, duty in enumerate(duties):
            bx, by, bz = beds[(i * 4) % len(beds)]
            self.mark(bx, by, bz, "resident", "%d,%s" % (i, duty))
        n_res = len(duties)
        routes = self.routes(wall_spots)
        return acts, n_res, routes

    def route_of(self, cells_ok, start, hy=2):
        """The longest way through the walkable cells reached from start (two passes of a breadth-first walk), as
        waypoints every few blocks."""
        from collections import deque

        def bfs(src):
            prev, q = {src: None}, deque([src])
            last = src
            while q:
                c = q.popleft()
                last = c
                x, y, z = c
                for dx, dz in DIRS.values():
                    for dy in (0, 1, -1):
                        n = (x + dx, y + dy, z + dz)
                        if n not in prev and cells_ok(*n) and abs(n[1] - start[1]) <= hy:
                            prev[n] = c
                            q.append(n)
                            break
            return last, prev
        a, comp = bfs(start)
        self.last_comp = set(comp)
        b, prev = bfs(a)
        path = [b]
        while prev[path[-1]] is not None:
            path.append(prev[path[-1]])
        self.last_path = path
        return path[::5] + ([path[-1]] if (len(path) - 1) % 5 else []), len(path)

    def routes(self, wall_spots):
        """The rounds: along each stretch of rampart (open to the sky, at the height of its guns), and along each floor
        of the prison (its corridors, never into a cell). Half of the wall guns get a gunner of their own."""
        out = []
        used = set()
        spots = sorted(wall_spots)
        manned = []
        for sp in spots:
            if all(abs(sp[0] - m[0]) + abs(sp[2] - m[2]) > 11 or sp[1] != m[1] for m in manned):
                manned.append(sp)
        for sp in manned:
            self.mark(*sp, "gunner", "post")
        r = 0
        for sp in spots:
            if sp in used:
                continue
            ok = lambda x, y, z: self.standable(x, y, z) and self.sky(x, y + 2, z)
            if not ok(*sp):
                continue
            pts, length = self.route_of(ok, sp)
            covered = [w for w in spots if w in self.last_comp]
            used |= set(covered)
            if length < 12:
                continue
            for i, p in enumerate(pts):
                self.mark(*p, "route", "w%d,%d" % (r, i))
            for k in range(1 if length < 70 else 2):
                self.mark(*pts[(k * len(pts)) // 2], "patroller", "w%d,%d" % (r, k))
            out.append(("w%d" % r, length))
            r += 1
        # the prison: a round on each floor, from the guard's chair along the corridor
        for floor, (y, chair) in enumerate(((33, (76, 33, 50)), (20, (76, 20, 50)), (7, (76, 7, 51)))):
            start = next(((chair[0] + dx, y, chair[2] + dz) for dx, dz in ((0, 2), (0, -2), (2, 0), (-2, 0), (0, 3)) if self.standable(chair[0] + dx, y, chair[2] + dz)), None)
            if start is None:
                continue
            ok = lambda x, yy, z, y=y: yy == y and self.standable(x, yy, z) and (x, z) not in self.cell_cells.get(y, set())
            pts, length = self.route_of(ok, start, hy=0)
            for i, p in enumerate(pts):
                self.mark(*p, "route", "p%d,%d" % (floor, i))
            for k in range(2):
                self.mark(*pts[(k * len(pts)) // 2], "warden", "%d,%d" % (floor, k))
            out.append(("p%d" % floor, length))
        return out

    def seats(self):
        """The officers and commanders at their desks; the guards of the prison's floors."""
        def chair(x, y, z):
            n = self.name(x, y, z)
            f = n.split("facing=")[1].split(",")[0].split("]")[0]
            return YAW[OPP[f]]                              # a cfm chair's facing is its back: one sits facing the other way
        for (x, y, z) in ((64, 44, 79), (88, 44, 79), (56, 48, 20), (86, 48, 34)):
            self.mark(x, y, z, "officer", str(chair(x, y, z)))
        for (x, y, z) in ((66, 58, 22), (66, 68, 39)):
            self.mark(x, y, z, "commander", str(chair(x, y, z)))
        for rank, (x, y, z) in enumerate(((76, 33, 50), (76, 20, 50), (76, 7, 51))):
            self.mark(x, y, z, "jailer", "%d,%d" % (rank, chair(x, y, z)))      # the prison's guards: the deeper, the higher

    def guards(self):
        """Swordsmen on the front stairs and at the pier behind."""
        done = 0
        for (x, z) in ((73, 88), (79, 88), (73, 94), (79, 94), (70, 8), (84, 8)):
            for y in range(self.H - 2, SEA - 2, -1):
                if self.standable(x, y, z):
                    self.mark(x, y, z, "guard")
                    done += 1
                    break
        return done

    def prison(self):
        """Prisoners in the cells (found from their beds): pirates above, gunners and captains in the middle, Grand
        Corsairs at the bottom; the Behemoth Ravager in the cage behind the netherite door."""
        count = Counter()
        for level, kinds in ((33, ("pirate", "pirate", "gunner")), (20, ("captain", "gunner")), (7, ("corsair",))):
            bed = [k for k, v in self.names.items() if "_bed" in v and "part=foot" in v]
            ys, zs, xs = np.nonzero(np.isin(self.a[level:level + 1], bed))
            seen = set()
            for x, z in zip(xs.tolist(), zs.tolist()):
                if (x, z) in seen:
                    continue
                cell, todo = set(), [(x, z)]
                while todo and len(cell) < 300:
                    p = todo.pop()
                    if p in cell:
                        continue
                    px, pz = p
                    if not (self.passable(px, level, pz) or "_bed" in self.name(px, level, pz)):
                        continue
                    cell.add(p)
                    for dx, dz in DIRS.values():
                        todo.append((px + dx, pz + dz))
                if len(cell) >= 300:
                    continue                                 # not closed: the corridor
                seen |= cell
                self.cell_cells.setdefault(level, set()).update(cell)
                free = sorted(p for p in cell if self.standable(p[0], level, p[1]))
                if not free:
                    continue
                n = 2 if level == 7 else 1
                for i in range(n):
                    px, pz = free[RNG.randrange(len(free))]
                    kind = kinds[RNG.randrange(len(kinds))]
                    self.mark(px, level, pz, "prisoner", kind)
                    count[kind] += 1
        self.mark(76, 7, 66, "beast")
        return count

    def infirmary(self):
        bid = [k for k, v in self.names.items() if v.startswith("minecraft:white_bed") and "part=head" in v]
        ys, zs, xs = np.nonzero(np.isin(self.a, bid))
        for x, y, z in zip(xs.tolist(), ys.tolist(), zs.tolist()):
            if y >= SEA:
                self.mark(x, y, z, "infirmary")
        return len(xs)

    def blocks_data(self):
        loot = Counter()
        for (x, y, z), be in sorted(self.bes.items()):
            bid = str(be["Id"])
            n = self.name(x, y, z)
            if bid == "minecraft:chest":
                self.mark(x, y, z, "loot", "navy")
                loot["navy"] += 1
            elif bid == "minecraft:barrel" and RNG.random() < 0.3:
                k = "food" if RNG.random() < 0.6 else "ammo"
                self.mark(x, y, z, "loot", k)
                loot[k] += 1
            elif bid in KEEP_DATA and n != "minecraft:air":
                tag = nbtlib.Compound(be)
                for k in ("Pos", "Id", "id"):
                    if k in tag:
                        del tag[k]
                if len(tag):
                    self.mark(x, y, z, "nbt", tag.snbt(compact=True))
        return loot

    # ------------------------------------------------------------------ export

    def palette_entry(self, state):
        bid = state.split("[")[0]
        props = state[len(bid):]
        if bid in FALLBACK:
            return state + "|" + FALLBACK[bid] + props
        if not bid.startswith("minecraft:") and not bid.startswith("thieves_tides:") and bid.startswith(FALLBACK_AIR):
            return state + "|minecraft:air"
        return state

    def export(self):
        water = {k for k, v in self.names.items() if v.startswith("minecraft:water")}
        air = {k for k, v in self.names.items() if v == "minecraft:air"}
        palette, index = [], {}

        def pid(k):
            if k not in index:
                index[k] = len(palette)
                palette.append(self.palette_entry(self.names[k]))
            return index[k]
        cols = []
        for z in range(self.L):
            for x in range(self.W):
                col = self.a[:, z, x]
                runs, y = [], 0
                while y < self.H:
                    k = int(col[y])
                    default = (k in water) if y < SEA else (k in air)
                    if default:
                        y += 1
                        continue
                    n = 1
                    while y + n < self.H and int(col[y + n]) == k:
                        n += 1
                    runs += [y - SEA, pid(k), n]
                    y += n
                base = -1 if int(col[0]) in water or int(col[0]) in air else pid(int(col[0]))
                if runs or base >= 0:
                    cols.append([x - CX, z - CZ, base] + runs)
        top = int(max(y for y in range(self.H) if (~np.isin(self.a[y], list(air))).any())) - SEA
        data = {"name": "navy_base", "palette": palette, "cols": cols, "markers": [list(m) for m in self.markers],
                "bounds": [-CX, -SEA, -CZ, self.W - 1 - CX, top, self.L - 1 - CZ]}
        os.makedirs(os.path.dirname(OUT), exist_ok=True)
        with gzip.open(OUT, "wt", encoding="utf-8") as f:
            json.dump(data, f, separators=(",", ":"))
        return len(palette), len(cols), os.path.getsize(OUT)


def worldgen():
    """The structure, its rarity (rarer than Tortuga, never beside one) and its biomes; no monster spawns in it."""
    D = os.path.join(ROOT, "src", "main", "resources", "data", "thieves_tides")

    def w(path, obj):
        path = os.path.join(D, path)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            json.dump(obj, f, indent=2)
    w("worldgen/structure/navy_base.json", {
        "type": "thieves_tides:navy_base", "biomes": "#thieves_tides:has_navy_base", "step": "surface_structures",
        "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}}, "terrain_adaptation": "none"})
    w("worldgen/structure_set/navy_bases.json", {
        "structures": [{"structure": "thieves_tides:navy_base", "weight": 1}],
        "placement": {"type": "minecraft:random_spread", "spacing": 104, "separation": 44, "salt": 1720419385,
                      "exclusion_zone": {"other_set": "thieves_tides:tortugas", "chunk_count": 12}}})
    w("tags/worldgen/biome/has_navy_base.json", {"replace": False, "values": [
        "minecraft:ocean", "minecraft:deep_ocean", "minecraft:cold_ocean", "minecraft:deep_cold_ocean",
        "minecraft:lukewarm_ocean", "minecraft:deep_lukewarm_ocean", "minecraft:warm_ocean"]})
    w("tags/worldgen/structure/navy_base.json", {"replace": False, "values": ["thieves_tides:navy_base"]})


def main():
    worldgen()
    b = Build()
    print("marks cleared: %d" % b.clear_marks())
    b.repair_cell()
    sealed = b.seal_sea()
    b.office()
    b.office_furnish()
    walk = b.office_check()
    guns = b.guns()
    b.seats()
    g = b.guards()
    prisoners = b.prison()
    acts, n_res, routes = b.life(b.wall_spots)
    print("inspection: %d points, %d steps" % b.inspection())
    beds = b.infirmary()
    loot = b.blocks_data()
    np_, nc, size = b.export()
    kinds = Counter(m[3].split("[")[0] for m in b.markers)
    print("guns %d (posts %d), guards %d, prisoners %s, infirmary beds %d, loot %s" % (len(guns), sum(1 for g_ in guns if g_[2] == "post"), g,
                                                                                    dict(prisoners), beds, dict(loot)))
    print("markers", dict(kinds))
    print("office: %d squares where he can stand, %d over the way down" % walk)
    print("life: acts %s, residents %d, routes %s" % (dict(acts), n_res, routes))
    print("sea sealed: %d air blocks under the sea turned to water" % sealed)
    print("palette %d, columns %d, %d bytes" % (np_, nc, size))
    if "--map" in sys.argv:
        from PIL import Image
        d = sys.argv[sys.argv.index("--map") + 1]
        for level in (7, 20, 33):
            img = Image.new("RGB", (b.W, b.L))
            for z in range(b.L):
                for x in range(b.W):
                    img.putpixel((x, z), (30, 30, 30) if not b.passable(x, level, z) else (200, 200, 200))
            for mx, my, mz, m in b.markers:
                if my + SEA == level:
                    c = (255, 60, 60) if "prisoner" in m else (60, 160, 255) if "jailer" in m else (255, 0, 255)
                    img.putpixel((mx + CX, mz + CZ), c)
            img.resize((b.W * 5, b.L * 5), Image.NEAREST).save(os.path.join(d, "prison_%d.png" % level))


if __name__ == "__main__":
    main()
