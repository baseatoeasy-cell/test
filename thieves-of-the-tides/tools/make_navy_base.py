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
        for ring, spots in rings.items():
            spots.sort(key=lambda s: math.atan2(s[2] - 50, s[0] - CX))
            for i, s in enumerate(spots):
                self.mark(*s, "patrol", "%d,%d" % (ring, i))
        return heads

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
        for (x, y, z), who in (((76, 33, 50), "swordsman"), ((76, 20, 50), "officer"), ((76, 7, 51), "commander")):
            self.mark(x, y, z, "jailer", "%s,%d" % (who, chair(x, y, z)))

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
    b.repair_cell()
    b.office()
    guns = b.guns()
    b.seats()
    g = b.guards()
    prisoners = b.prison()
    beds = b.infirmary()
    loot = b.blocks_data()
    np_, nc, size = b.export()
    kinds = Counter(m[3].split("[")[0] for m in b.markers)
    print("guns %d (posts %d), guards %d, prisoners %s, infirmary beds %d, loot %s" % (len(guns), sum(1 for g_ in guns if g_[2] == "post"), g,
                                                                                    dict(prisoners), beds, dict(loot)))
    print("markers", dict(kinds))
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
