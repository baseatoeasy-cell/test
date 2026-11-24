"""The pirate island, planned block by block and checked like the forts (tools/fortcheck.py) before it goes in the game.

Plan space: y = 0 is the first layer above the sea (the water's top is y = -1), the sheltered bay opens to the south
(+z). The game turns the plan a random quarter per island and fills under it down to the sea floor (sandstone under
the land and the shelf). Exported to data/thieves_tides/islands/pirate_island.json, same format as the fort plans.

    python3 make_island.py [--preview]
"""
import json
import math
import os
import sys

import fortcheck
import make_forts as mf
from make_forts import AIR, CANNON, FENCE, HANG, LANTERN, SACK, CRATE, Plan, mod, pick

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "data", "thieves_tides", "islands")
SHIP = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "thieves_tides", "ships", "pirate_sloop.json")
MINY = -6
FAR = 10 ** 6            # no land around the island in the checker: only what the plan holds

SAND = "minecraft:sand"
SANDSTONE = "minecraft:sandstone"
GRASS = "minecraft:grass_block"
DIRT = "minecraft:dirt"
WATER = "minecraft:water"
PLANKS = "minecraft:spruce_planks"
DARK = "minecraft:dark_oak_planks"
LOG = "minecraft:spruce_log[axis=y]"
STRIPPED = "minecraft:stripped_spruce_log[axis=y]"
ROCK = [("minecraft:stone", 40), ("minecraft:andesite", 25), ("minecraft:cobblestone", 15), ("minecraft:mossy_cobblestone", 20)]
SHORE_ROCK = [("minecraft:sand", 70), ("minecraft:gravel", 15), ("minecraft:cobblestone", 15)]

# the parts of the island (plan boxes, x0, z0, x1, z1): nothing else is put inside
HOUSE = (-6, -19, 6, -10)
CAMP = (-6, -8, 6, -1)
TENTS = (-12, -8, -7, 6)
TAVERN = (8, -10, 16, -1)
STORE = (15, 1, 21, 7)
TOWER = (-15, -11, -11, -7)
HILL = (-13, -9)
PIER_X = (2, 4)
PIER_Z = (5, 27)
SHIP_X, SHIP_Z = 8, 20                     # the sloop's centre, bow to the south
X_SPOT = (-18, 9)
WRECK = (19, 8)
BATTERIES = [((22, -5), "east"), ((2, -23), "north"), ((-23, 3), "west")]


# ------------------------------------------------------------------ the land

def radius(a):
    return 24.0 * (1 + 0.09 * math.sin(3 * a + 0.7) + 0.06 * math.sin(5 * a + 2.1) + 0.04 * math.sin(7 * a + 0.3))


def in_bay(x, z):
    if z < 7:
        return False
    lo = -5 - (z - 7) * 0.25
    hi = 14 + (z - 7) * 0.15
    return lo <= x <= hi


def ratio(x, z):
    d = math.hypot(x, z)
    return d / radius(math.atan2(z, x))


def land(x, z):
    return ratio(x, z) < 1.0 and not in_bay(x, z)


def bay_dist(x, z, r=3):
    for k in range(r + 1):
        for dx in range(-k, k + 1):
            for dz in range(-k, k + 1):
                if max(abs(dx), abs(dz)) == k and in_bay(x + dx, z + dz) and ratio(x + dx, z + dz) < 1.15:
                    return k
    return r + 1


def heightmap():
    h = {}
    for x in range(-34, 35):
        for z in range(-34, 35):
            if not land(x, z):
                continue
            t = ratio(x, z)
            v = 0 if t > 0.84 else 1 if t > 0.74 else 2 if t > 0.64 else 3
            v = min(v, max(0, bay_dist(x, z) - 1))
            d = math.hypot(x - HILL[0], z - HILL[1])
            if d < 9:
                v = max(v, 3 + round(5 * (1 - d / 9)))
            h[(x, z)] = v
    return h


def pad(h, box, level):
    x0, z0, x1, z1 = box
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x, z) in h:
                h[(x, z)] = level


def terrain(p, h):
    for x in range(-40, 41):
        for z in range(-40, 41):
            if (x, z) in h:
                top = h[(x, z)]
                rocky = math.hypot(x - HILL[0], z - HILL[1]) < 7 and top >= 5
                beach = top == 0 or ratio(x, z) > 0.8
                for y in range(MINY, top + 1):
                    if y == top:
                        st = SAND if beach else (pick(ROCK, x, y, z, 3) if rocky and (x * 7 + z * 3) % 5 == 0 else GRASS)
                    elif rocky:
                        st = pick(ROCK, x, y, z, 4)
                    elif not beach and y >= top - 2:
                        st = DIRT
                    elif y >= -2:
                        st = SAND
                    else:
                        st = SANDSTONE
                    p.set(x, y, z, st)
            elif in_bay(x, z) and ratio(x, z) < 1.25:
                for y in range(MINY + 1, 0):
                    p.set(x, y, z, WATER)
                p.set(x, MINY, z, "minecraft:gravel" if (x * 5 + z * 7) % 6 == 0 else SAND)
            elif ratio(x, z) < 1.22:
                # the shallow shelf around the shore, under water
                for y in range(MINY, -1):
                    p.set(x, y, z, SAND if y >= -3 else SANDSTONE)


def surface(p, h, x, z, st):
    if (x, z) in h:
        p.set(x, h[(x, z)], z, st)


def path(p, h, a, b, width=2):
    (x0, z0), (x1, z1) = a, b
    n = max(abs(x1 - x0), abs(z1 - z0), 1)
    for i in range(n + 1):
        x = round(x0 + (x1 - x0) * i / n)
        z = round(z0 + (z1 - z0) * i / n)
        for dx in range(width):
            for dz in range(width):
                c = (x + dx, z + dz)
                if c in h and h[c] >= 1 and p.get(c[0], h[c] + 1, c[1]) == AIR:
                    p.set(c[0], h[c], c[1], "minecraft:dirt_path" if (c[0] + c[1]) % 5 else "minecraft:coarse_dirt")


# ------------------------------------------------------------------ the buildings

def captains_house(p):
    """Timber hall on a stone footing, tall enough for the captain (he stands 2.2 blocks): a doorway 2 wide and 3 high,
    the hall 5 blocks under the eaves. The treasure at the back, his bed, his charts."""
    x0, z0, x1, z1 = -5, -18, 5, -11
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p.set(x, 3, z, DARK if (x + z) % 3 else PLANKS)
            p.set(x, 2, z, pick([("minecraft:cobblestone", 60), ("minecraft:mossy_cobblestone", 40)], x, 2, z, 7))
            edge_x, edge_z = x in (x0, x1), z in (z0, z1)
            for y in range(4, 9):
                if edge_x and edge_z:
                    st = LOG
                elif edge_x or edge_z:
                    st = STRIPPED if y in (4, 8) else PLANKS
                else:
                    st = AIR
                p.set(x, y, z, st)
    for (x, z) in ((x0, -15), (x0, -14), (x1, -15), (x1, -14), (-3, z0), (3, z0), (-3, z1), (3, z1)):
        for y in (5, 6):
            p.set(x, y, z, "minecraft:glass_pane")
    # the doorway: 2 wide, 3 high, a lintel over it
    for x in (-1, 0):
        for y in (4, 5, 6):
            p.clear(x, y, z1)
    for x in (-2, 1):
        p.set(x, 7, z1 + 1, "minecraft:spruce_fence")
        p.set(x, 8, z1 + 1, "minecraft:spruce_planks")
    # roof: a gable over the long side, eaves overhanging
    for k in range(6):
        y = 8 + k
        zn, zs = z0 - 1 + k, z1 + 1 - k
        if zn > zs:
            break
        for x in range(x0 - 1, x1 + 2):
            if zn == zs:
                p.set(x, y, zn, "minecraft:dark_oak_slab[type=bottom]")
                continue
            p.set(x, y, zn, "minecraft:dark_oak_stairs[facing=south,half=bottom]")
            p.set(x, y, zs, "minecraft:dark_oak_stairs[facing=north,half=bottom]")
        if k >= 1:
            for z in range(zn + 1, zs):
                for x in (x0, x1):
                    p.set(x, y, z, PLANKS)
    # inside
    for z in range(-17, -11):
        p.set(-1, 4, z, "minecraft:red_carpet")
        p.set(0, 4, z, "minecraft:red_carpet")
    p.set(0, 4, -17, "minecraft:chest[facing=south]")
    p.mark(0, 4, -17, "#loot[treasure]")
    p.set(-1, 4, -17, "minecraft:gold_block")
    p.set(1, 4, -17, "minecraft:gold_block")
    p.set(-4, 4, -17, "minecraft:barrel[facing=up]")
    p.mark(-4, 4, -17, "#loot[supplies]")
    p.set(-4, 5, -17, "minecraft:skeleton_skull[rotation=8]")
    p.set(4, 4, -17, "minecraft:bookshelf")
    p.set(4, 5, -17, "minecraft:bookshelf")
    p.set(4, 4, -16, "minecraft:cartography_table")
    p.set(3, 4, -16, "minecraft:spruce_stairs[facing=east,half=bottom]")
    p.set(-4, 4, -13, "minecraft:red_bed[facing=west,part=head]")
    p.set(-3, 4, -13, "minecraft:red_bed[facing=west,part=foot]")
    p.set(-4, 4, -12, "minecraft:barrel[facing=up]")
    p.set(4, 4, -12, mod("supplementaries:globe[facing=west]", "minecraft:barrel[facing=up]"))
    p.set(0, 6, -18 + 1, "minecraft:black_wall_banner[facing=south]")
    p.mark(0, 4, -14, "#captain")
    p.target(0, 4, -16, "the captain's treasure")
    p.target(0, 4, -9, "the captain's door")


def camp(p):
    p.set(0, 4, -4, "minecraft:campfire[lit=true]")
    for x in (-1, 0, 1):
        p.set(x, 4, -2, "minecraft:stripped_spruce_log[axis=x]")
    for z in (-5, -4):
        p.set(-3, 4, z, "minecraft:stripped_spruce_log[axis=z]")
        p.set(3, 4, z, "minecraft:stripped_spruce_log[axis=z]")
    p.set(4, 4, -7, "minecraft:barrel[facing=up]")
    p.set(5, 4, -7, "minecraft:barrel[facing=up]")
    p.set(4, 5, -7, "minecraft:barrel[facing=up]")
    p.mark(5, 4, -7, "#loot[supplies]")
    for (x, z) in ((-5, -7), (5, -2), (-5, -1)):           # torches on poles round the fire
        p.set(x, 4, z, FENCE)
        p.set(x, 5, z, "minecraft:torch")
    p.mark(-2, 4, -4, "#pirate")
    p.mark(2, 4, -3, "#pirate")
    p.target(0, 4, -6, "the camp")


def tent(p, x0, z0, colour):
    """A ridge tent of striped canvas, open to the east, two bedrolls inside."""
    for z in range(z0, z0 + 5):
        stripe = "minecraft:%s_wool" % (colour if z % 2 else "white")
        p.set(x0, 4, z, stripe)
        p.set(x0 + 4, 4, z, stripe)
        p.set(x0 + 1, 5, z, stripe)
        p.set(x0 + 3, 5, z, stripe)
        p.set(x0 + 2, 6, z, stripe)
    for x in (x0 + 1, x0 + 2, x0 + 3):                     # closed at the back
        p.set(x, 4, z0, "minecraft:%s_wool" % colour)
    p.set(x0 + 2, 5, z0, "minecraft:%s_wool" % colour)
    p.set(x0 + 1, 4, z0 + 2, mod("comforts:sleeping_bag_%s[facing=north,part=head]" % colour, "minecraft:%s_carpet" % colour))
    p.set(x0 + 1, 4, z0 + 3, mod("comforts:sleeping_bag_%s[facing=north,part=foot]" % colour, "minecraft:%s_carpet" % colour))
    p.set(x0 + 3, 4, z0 + 2, mod("comforts:sleeping_bag_%s[facing=north,part=head]" % colour, "minecraft:%s_carpet" % colour))
    p.set(x0 + 3, 4, z0 + 3, mod("comforts:sleeping_bag_%s[facing=north,part=foot]" % colour, "minecraft:%s_carpet" % colour))


def tavern(p):
    """The open rum shack: posts, a thatched roof, a counter of barrels, tables and stools."""
    x0, z0, x1, z1 = 8, -9, 16, -2
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p.set(x, 3, z, PLANKS)
    for (x, z) in ((x0, z0), (x1, z0), (x0, z1), (x1, z1), (12, z0), (12, z1)):
        for y in range(4, 8):
            p.set(x, y, z, LOG)
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            p.set(x, 8, z, "minecraft:hay_block")
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            p.set(x, 9, z, "minecraft:hay_block")
    for x in range(x0 + 3, x1 - 2):
        for z in range(z0 + 3, z1 - 2):
            p.set(x, 10, z, "minecraft:hay_block")
    for z in range(z0 + 1, z0 + 6):                        # the counter
        p.set(14, 4, z, "minecraft:barrel[facing=east]")
    p.set(14, 5, z0 + 2, "minecraft:spruce_slab[type=bottom]")
    for z in (z0 + 1, z0 + 3, z0 + 5):
        p.set(16 - 1, 4, z, "minecraft:barrel[facing=up]")
        p.set(16 - 1, 5, z, "minecraft:barrel[facing=up]")
    p.mark(15, 4, z0 + 2, "#loot[supplies]") if False else None
    for (x, z) in ((10, -7), (10, -4)):                    # tables and stools
        p.set(x, 4, z, "minecraft:spruce_fence")
        p.set(x, 5, z, "minecraft:spruce_pressure_plate")
        p.set(x - 1, 4, z, "minecraft:spruce_stairs[facing=east,half=bottom]")
    p.mark(11, 4, -6, "#pirate")
    p.mark(12, 4, -3, "#pirate")
    p.target(12, 4, -5, "the tavern")


def storehouse(p):
    """The store by the pier: barrels, sacks, a chest of supplies; a doorway 3 high."""
    x0, z0, x1, z1 = 16, 2, 20, 6
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p.set(x, 1, z, PLANKS)
            edge = x in (x0, x1) or z in (z0, z1)
            corner = x in (x0, x1) and z in (z0, z1)
            for y in range(2, 6):
                p.set(x, y, z, LOG if corner else PLANKS if edge else AIR)
            p.set(x, 6, z, "minecraft:spruce_slab[type=bottom]")
    for z in (3, 4):
        for y in (2, 3, 4):
            p.clear(x0, y, z)
    for (x, z) in ((19, 3), (19, 4), (19, 5)):
        p.set(x, 2, z, CRATE if z != 4 else SACK)
    p.set(17, 2, 5, "minecraft:chest[facing=north]")
    p.mark(17, 2, 5, "#loot[supplies]")
    p.set(19, 3, 3, SACK)
    p.mark(18, 2, 4, "#pirate")
    p.target(18, 2, 4, "the storehouse")


def tower(p, h):
    """Lookout tower on the hill: four posts, a ladder, a railed platform, the black flag."""
    base = h[HILL]
    y0, top = base + 1, base + 8
    xs, zs = (-14, -12), (-10, -8)
    for x in range(xs[0], xs[1] + 1):
        for z in range(zs[0], zs[1] + 1):
            p.set(x, base, z, "minecraft:cobblestone")
            if x in xs and z in zs:
                for y in range(y0, top + 3):
                    p.set(x, y, z, LOG)
    foot = h[(-13, -6)] + 1                               # the ladder starts where you stand below it
    for y in range(foot, top):
        if p.get(-13, y, -8) == AIR:
            p.set(-13, y, -8, PLANKS)                      # the spine the ladder hangs on
        p.set(-13, y, -7, "minecraft:ladder[facing=south]")
    p.set(-13, top, -7, "minecraft:ladder[facing=south]")
    for x in range(xs[0] - 1, xs[1] + 2):
        for z in range(zs[0] - 1, zs[1] + 2):
            if (x, z) == (-13, -7):
                continue
            p.set(x, top, z, PLANKS)
            edge = x in (xs[0] - 1, xs[1] + 1) or z in (zs[0] - 1, zs[1] + 1)
            if edge and (x, z) not in ((-13, -7), (-12, -7), (-14, -7)) and not (x in xs and z in zs):
                p.set(x, top + 1, z, FENCE)
    for x in range(xs[0], xs[1] + 1):                      # a roof against the rain
        for z in range(zs[0], zs[1] + 1):
            p.set(x, top + 3, z, "minecraft:dark_oak_slab[type=bottom]")
    # the flag
    for y in range(top + 3, top + 9):
        p.set(-14, y, -10, FENCE)
    for dx in range(1, 5):
        for dy in range(0, 3):
            skull = (dx in (2, 3) and dy == 1) or (dx in (2, 3) and dy == 0 and False)
            p.set(-14 - dx, top + 6 + dy, -10, "minecraft:white_wool" if skull else "minecraft:black_wool")
    p.mark(-12, top + 1, -9, "#pirate_gunner")
    p.target(-12, top + 1, -9, "top of the lookout tower")


def battery(p, h, at, facing):
    """A gun on a plank platform behind sandbags, its powder barrel behind it."""
    (cx, cz) = at
    dx, dz = mf.DIRS[facing]
    side = (dz, dx)
    for a in range(-1, 3):
        for b in (-1, 0, 1):
            x, z = cx - dx * a + side[0] * b, cz - dz * a + side[1] * b
            p.set(x, 1, z, PLANKS)
            for y in range(MINY, 1):
                if p.get(x, y, z) in (AIR, WATER):
                    p.set(x, y, z, SAND)
            for y in (2, 3):
                if p.get(x, y, z) != AIR:
                    p.clear(x, y, z)
    mf.cannon(p, cx, 2, cz, facing)
    for b in (-1, 1):
        p.set(cx + side[0] * b, 2, cz + side[1] * b, SACK)
    p.set(cx - dx * 2 + side[0], 2, cz - dz * 2 + side[1], "minecraft:barrel[facing=up]")
    p.mark(cx - dx * 2 - side[0], 2, cz - dz * 2 - side[1], "#pirate_gunner")
    p.target(cx - dx * 2, 2, cz - dz * 2, "battery %s" % facing)


def pier(p):
    """Planks on piles from the shore out into the bay; bollards, lanterns; a T at the end."""
    x0, x1 = PIER_X
    for z in range(PIER_Z[0], PIER_Z[1] + 1):
        for x in range(x0, x1 + 1):
            p.set(x, 0, z, PLANKS)
            for y in range(MINY, 0):
                if p.get(x, y, z) == WATER:
                    p.clear(x, y, z)
        if z % 3 == 0:
            for x in (x0, x1):
                for y in range(MINY + 1, 0):
                    p.set(x, y, z, LOG)
    for z in range(PIER_Z[1] - 2, PIER_Z[1] + 1):           # the T: a landing for boats, to the west
        for x in range(x0 - 5, x0):
            p.set(x, 0, z, PLANKS)
            if z == PIER_Z[1] - 1 and x % 2 == 0:
                for y in range(MINY + 1, 0):
                    p.set(x, y, z, LOG)
    for z in range(PIER_Z[0] + 3, PIER_Z[1] - 2, 4):        # bollards on the west edge, some with a lantern
        p.set(x0, 1, z, FENCE)
        if z % 8 == 0:
            p.set(x0, 2, z, LANTERN)
    p.set(x0 - 5, 1, PIER_Z[1], FENCE)
    p.set(x0 - 5, 2, PIER_Z[1], LANTERN)
    for (x, y, z) in ((x0 - 4, 1, PIER_Z[1] - 2), (x0 - 3, 1, PIER_Z[1] - 2), (x0 - 4, 2, PIER_Z[1] - 2)):
        p.set(x, y, z, CRATE)
    p.mark(3, 1, 14, "#pirate")
    p.target(3, 1, PIER_Z[1], "the end of the pier")


def moored_sloop(p):
    """The sloop as she is built, lying alongside the pier (blocks only: she never sails). Her guns on the pier side
    give way to barrels; her hold is dry."""
    data = json.load(open(SHIP))
    pal = data["palette"]
    draft = data["draft"]
    blocks = data["blocks"]
    for i in range(0, len(blocks), 5):
        x, y, z, idx = blocks[i:i + 4]
        st = pal[idx]
        if st.endswith("|minecraft:air"):
            st = st.split("|")[0]
        px, py, pz = SHIP_X + x, y - draft, SHIP_Z + z
        if "pirate_cannon" in st and "facing=west" in st:
            st = "minecraft:barrel[facing=up]" if "part=head" in st else SACK
        p.set(px, py, pz, st)
        if st.startswith("minecraft:chest"):
            p.mark(px, py, pz, "#loot[ship]")
    dry = data["dry"]
    for i in range(0, len(dry), 3):
        x, y, z = dry[i:i + 3]
        px, py, pz = SHIP_X + x, y - draft, SHIP_Z + z
        if py < 0 and p.get(px, py, pz) in (AIR, WATER):
            p.set(px, py, pz, "minecraft:cave_air")
    # her gangway on the pier side stands open (no gate: the crew comes and goes)
    for i in range(0, len(blocks), 5):
        x, y, z, idx = blocks[i:i + 4]
        if "fence_gate" in pal[idx] and x < 0:
            p.clear(SHIP_X + x, y - draft, SHIP_Z + z)
    # the gangway: two steps from the pier up to the gap in her side
    gx, gy, gz = data["gangways"][0]
    gz += SHIP_Z
    p.set(PIER_X[1] - 1, 1, gz, "minecraft:spruce_stairs[facing=east,half=bottom]")
    p.set(PIER_X[1], 1, gz, PLANKS)
    p.set(PIER_X[1], 2, gz, "minecraft:spruce_stairs[facing=east,half=bottom]")
    p.flights.append((PIER_X[1], 2, gz, "east"))
    for (x, y, z) in data["deck_spots"][1:3]:
        p.mark(SHIP_X + x, y - draft, SHIP_Z + z, "#pirate")
    dx_, dy_, dz_ = data["deck_spots"][0]
    p.target(SHIP_X + dx_, dy_ - draft, SHIP_Z + dz_, "the sloop's deck")
    hx, hy, hz = data["helm"]
    p.target(SHIP_X + hx, hy - draft, SHIP_Z + hz, "the sloop's helm")
    return gz


def treasure_spot(p, h):
    """X marks the spot: a red cross in the sand, the chest two blocks under it; a skull on a post as a warning."""
    cx, cz = X_SPOT
    y = h[(cx, cz)]
    for k in range(-2, 3):
        for (x, z) in ((cx + k, cz + k), (cx + k, cz - k)):
            if (x, z) in h:
                p.set(x, h[(x, z)], z, "minecraft:red_sand")
    p.set(cx, y - 1, cz, SAND)
    p.set(cx, y - 2, cz, "minecraft:chest[facing=north]")
    p.mark(cx, y - 2, cz, "#loot[hoard]")
    p.set(cx + 3, y + 1, cz - 2, FENCE)
    p.set(cx + 3, y + 2, cz - 2, "minecraft:skeleton_skull[rotation=10]")


def wreck(p, h):
    """A longboat cast up on the beach, keel up, beside her broken mast."""
    cx, cz = WRECK
    y = h[(cx, cz)] + 1
    for z in range(cz - 2, cz + 3):
        p.set(cx, y, z, "minecraft:dark_oak_stairs[facing=east,half=top]")
        p.set(cx + 1, y, z, "minecraft:dark_oak_stairs[facing=west,half=top]")
    p.set(cx, y, cz - 3, "minecraft:dark_oak_slab[type=bottom]")
    p.set(cx + 1, y, cz + 3, "minecraft:dark_oak_slab[type=bottom]")
    for x in range(cx - 3, cx):
        p.set(x, y, cz + 2, "minecraft:stripped_spruce_log[axis=x]")
    p.set(cx - 1, y, cz - 1, "minecraft:barrel[facing=north]")


PALMS = [(12, -15), (17, -11), (-19, -3), (-17, 13), (-8, 14), (20, 13), (8, -21), (-6, -22), (23, 2), (-21, 8), (14, 11)]


def palms(p, h, busy):
    for i, (x, z) in enumerate(PALMS):
        if (x, z) not in h or any(b[0] - 2 <= x <= b[2] + 2 and b[1] - 2 <= z <= b[3] + 2 for b in busy):
            continue
        base = h[(x, z)]
        height = 5 + (i * 7) % 3
        lean = [(1, 0), (0, 1), (-1, 0), (0, -1)][i % 4]
        tx, tz = x, z
        for k in range(1, height + 1):
            if k > 2 and k % 2 == 1:
                p.set(tx, base + k, tz, "minecraft:jungle_log[axis=y]")   # the trunk bends: joined block to block
                tx, tz = tx + lean[0], tz + lean[1]
            p.set(tx, base + k, tz, "minecraft:jungle_log[axis=y]")
        cy = base + height + 1
        leaves = "minecraft:jungle_leaves[persistent=true]"
        p.set(tx, cy, tz, leaves)
        p.set(tx, cy + 1, tz, leaves)
        for (dx, dz) in mf.DIRS.values():
            for k in (1, 2, 3):
                p.set(tx + dx * k, cy, tz + dz * k, leaves)
            p.set(tx + dx * 3, cy - 1, tz + dz * 3, leaves)            # the fronds droop at their tips
            p.set(tx + dx + dz, cy, tz + dz + dx, leaves)
        # coconuts under the fronds
        for nm, (dx, dz) in list(mf.DIRS.items())[:2]:
            if p.get(tx + dx, cy - 1, tz + dz) == AIR:
                p.set(tx + dx, cy - 1, tz + dz, "minecraft:cocoa[age=2,facing=%s]" % mf.OPP[nm])


def plants(p, h):
    """Tufts of grass, ferns and flowers on the green, dead bushes and a few stones on the sand."""
    for (x, z), top in h.items():
        if any(p.get(x, y, z) != AIR for y in range(top + 1, top + 14)):
            continue                                       # nothing under a roof or the fronds
        r = (x * 73 + z * 151 + 17) % 100
        ground = p.get(x, top, z)
        if ground == GRASS:
            if r < 14:
                p.set(x, top + 1, z, "minecraft:grass")
            elif r < 18:
                p.set(x, top + 1, z, "minecraft:fern")
            elif r < 20:
                p.set(x, top + 1, z, ["minecraft:poppy", "minecraft:dandelion", "minecraft:azure_bluet"][r % 3])
        elif ground == SAND and top >= 0:
            if r < 2:
                p.set(x, top + 1, z, "minecraft:dead_bush")


def build():
    p = Plan()
    h = heightmap()
    pad(h, HOUSE, 3)
    pad(h, CAMP, 3)
    pad(h, (-12, -8, -6, 6), 3)
    pad(h, TAVERN, 3)
    pad(h, (STORE[0], STORE[1], STORE[2], STORE[3]), 0)
    pad(h, TOWER, h[HILL])
    for (at, f) in BATTERIES:
        pad(h, (at[0] - 2, at[1] - 2, at[0] + 2, at[1] + 2), 0)
    terrain(p, h)
    captains_house(p)
    camp(p)
    tent(p, -12, -8, "red")
    tent(p, -12, 0, "blue")
    p.mark(-10, 4, 3, "#pirate")
    tavern(p)
    storehouse(p)
    tower(p, h)
    for (at, f) in BATTERIES:
        battery(p, h, at, f)
    pier(p)
    moored_sloop(p)
    treasure_spot(p, h)
    wreck(p, h)
    # the ways between them
    path(p, h, (2, 5), (2, -1))
    path(p, h, (0, -1), (-1, -10))
    path(p, h, (3, -5), (8, -5))
    path(p, h, (-4, -4), (-7, -4))
    path(p, h, (-7, -6), (-12, -6))
    path(p, h, (4, 1), (15, 3))
    palms(p, h, [HOUSE, CAMP, TENTS, TAVERN, STORE, TOWER, (PIER_X[0] - 6, PIER_Z[0], 13, 33),
                 (X_SPOT[0] - 3, X_SPOT[1] - 3, X_SPOT[0] + 3, X_SPOT[1] + 3), (WRECK[0] - 4, WRECK[1] - 4, WRECK[0] + 3, WRECK[1] + 4)]
          + [(a[0] - 3, a[1] - 3, a[0] + 3, a[1] + 3) for a, _ in BATTERIES])
    plants(p, h)
    start = (3, 1, PIER_Z[1])
    mf.illuminate(p, start=start, land_z=FAR, covered_only=True)
    mf.settle_ground(p)
    mf.connect(p)
    return p, start


# ------------------------------------------------------------------ checks

class TallGrid(fortcheck.Grid):
    """The same walk, for someone three blocks tall (the captain: 2.2 blocks, hat and all)."""

    def _node(self, x, y, z):
        st = self.at(x, y, z)
        if fortcheck.is_ladder(st):
            return
        if fortcheck.low_floor(st):
            if all(fortcheck.is_open(self.at(x, y + k, z)) for k in (1, 2, 3)):
                self._add(x, y + 1, z, y + 0.5)
            return
        if not fortcheck.is_open(st):
            return
        h = fortcheck.support(self.at(x, y - 1, z))
        if h is None:
            return
        if fortcheck.is_open(self.at(x, y + 1, z)) and fortcheck.is_open(self.at(x, y + 2, z)):
            self._add(x, y, z, y - 1 + h)

    def head_room(self, x, f, z):
        top = math.floor(f + 3.79)
        return all(fortcheck.is_open(self.at(x, y, z)) for y in range(math.floor(f) + 1, top + 1))


def in_ship(x, z):
    return SHIP_X - 4 <= x <= SHIP_X + 4 and SHIP_Z - 13 <= z <= SHIP_Z + 12


def check(p, start):
    pr = fortcheck.check(p, land_z=FAR, start=start, covered_only=True, people=("#captain", "#pirate", "#pirate_gunner"))
    # the sloop is checked by shipcheck.py as she is built (rigging and sails hang on her masts, her boarding ladders on
    # her sides): only the way aboard matters here
    import re
    keep = []
    for line in pr:
        m = re.search(r"\((-?\d+), (-?\d+), (-?\d+)\)", line)
        if m and ("floating" in line or "hangs on nothing" in line) and in_ship(int(m.group(1)), int(m.group(3))):
            continue
        keep.append(line)
    pr = keep
    # the captain walks out of his house to the camp
    g = TallGrid(p, FAR)
    cap = next(k for k, m in p.markers.items() if m == "#captain")
    if cap not in g.nodes:
        pr.append("the captain cannot stand at %s" % (cap,))
    else:
        seen = g.reach(cap)
        if not any((x, y, z) in seen for x in range(-2, 3) for z in range(-6, -2) for y in (4, 5)):
            pr.append("the captain cannot get out of his house to the camp")
    return pr


# ------------------------------------------------------------------ export and preview

def export(p):
    os.makedirs(OUT, exist_ok=True)
    blocks = {k: v for k, v in p.b.items() if v != AIR}
    palette, index, out = [], {}, []
    for (x, y, z), st in sorted(blocks.items(), key=lambda kv: (kv[0][1], kv[0][0], kv[0][2])):
        if st not in index:
            index[st] = len(palette)
            palette.append(st)
        out.append([x, y, z, index[st]])
    cols = sorted({(x, z) for (x, y, z) in blocks if y == 0})
    xs = [k[0] for k in blocks]
    zs = [k[2] for k in blocks]
    top = max(k[1] for k in blocks)
    data = {"level": 0, "name": "pirate_island", "palette": palette, "blocks": out,
            "markers": [[x, y, z, m] for (x, y, z), m in sorted(p.markers.items())],
            "footprint": [list(c) for c in cols], "bounds": [min(xs), MINY, min(zs), max(xs), top, max(zs)],
            "cannons": sum(1 for v in blocks.values() if v.startswith(CANNON) and "part=head" in v)}
    path = os.path.join(OUT, "pirate_island.json")
    with open(path, "w") as f:
        json.dump(data, f, separators=(",", ":"))
    return path, len(out), data["bounds"], data["cannons"]


EXTRA = [("sand", (219, 207, 163)), ("red_sand", (190, 102, 33)), ("jungle_log", (85, 67, 25)), ("jungle_leaves", (48, 120, 30)),
         ("cocoa", (140, 80, 30)), ("hay", (200, 170, 50)), ("red_wool", (160, 39, 34)), ("blue_wool", (53, 57, 157)),
         ("white_wool", (233, 236, 236)), ("black_wool", (20, 21, 25)), ("gold_block", (246, 208, 61)), ("stone", (125, 125, 125)),
         ("sandstone", (216, 203, 155)), ("water", (50, 90, 200)), ("grass_block", (95, 150, 60)), ("dirt", (134, 96, 67))]


def color_of(st):
    n = fortcheck.name(st) if not st.startswith("#") else st
    for k, c in EXTRA:
        if n == k or n.startswith(k):
            return c
    return mf.color_of(st)


def preview(p, outdir="/tmp/island"):
    import shipview
    os.makedirs(outdir, exist_ok=True)
    blocks = {k: v for k, v in p.b.items() if v not in (AIR, "minecraft:cave_air") and k[1] >= -1}
    for x in range(-40, 41):
        for z in range(-40, 45):
            if (x, -1, z) not in blocks and not any((x, y, z) in blocks for y in range(0, 3)):
                blocks[(x, -1, z)] = WATER
    paths = []
    for yaw, tag in ((210, "a"), (30, "b")):
        path = os.path.join(outdir, "island_%s.png" % tag)
        shipview.render(blocks, path, color_of, yaw=yaw, pitch=38, scale=8)
        paths.append(path)
    return paths


if __name__ == "__main__":
    plan, start = build()
    problems = check(plan, start)
    print("problems:", len(problems))
    for x in problems:
        print("   ", x)
    print(export(plan))
    if "--preview" in sys.argv:
        print(preview(plan))
