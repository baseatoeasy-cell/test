"""The Lord of the Seas' ship, from Alexandre's schematic (tools/ships_src/sea_lord_ship.schem) to our ship design
(assets/thieves_tides/ships/sea_lord_ship.json, read by ShipDesign), with a preview.

    python3 tools/convert_lord_ship.py

The schematic (WorldEdit / Sponge v2, 40 x 87 x 96) is already in our frame: +z the bow (the goddess at z 94), +x
the port side, the keel at y 0, the centreline at x 19. Its two redstone blocks are only corner markers and the two
lapis blocks only mark the waterline (y 9 is sea: the draft is 10): all four go. Blocks of other mods keep a
vanilla fallback ("mod:block[...]|minecraft:block[...]") so that the ship still loads without them.

What the game needs on top of the blocks, found here:
  - the 42 cannons (40 of his, 2 added) (head blocks; side -1 starboard, +1 port, 2 the bow chasers) and a gunner's place behind each;
  - the three masts (from the deck up, with their yards, sails and rigging) that can fall, and where they break;
  - the wheel and the helm behind it, deck places for the crew, where fires catch;
  - the chests by depth (the deeper the richer), the barrels (junk), the captain's office (the two chests nearest the
    dragon's head: his own plunder), the four prison cells (Navy prisoners), the boarding ladders;
  - every open cell the sea cannot reach (no water in the hold), and the one block entity that holds something (the
    pedestal with the Incinerator in the office).
"""

import collections
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from schem import load  # noqa: E402

SRC = os.path.join(HERE, "ships_src", "sea_lord_ship.schem")
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "thieves_tides", "ships", "sea_lord_ship.json")
CX = 19            # the centreline
DRAFT = 10         # y 9 is under water
DECK = 14          # the weather deck's floor
PASSABLE_WORDS = ("fence", "stairs", "slab", "ladder", "lantern", "carpet", "cannon", "wheel", "chest", "bed", "pane", "bars", "chain", "torch", "pot", "anvil",
                  "pressure_plate", "lectern", "stand", "bell", "button", "campfire", "grindstone", "composter", "cauldron")

# mod block -> (vanilla fallback, properties it keeps)
TRAP = ("facing", "half", "open", "powered", "waterlogged")
FALLBACK = {
    "deeperdarker:bloom_trapdoor": ("minecraft:dark_oak_trapdoor", TRAP),
    "supplementaries:netherite_trapdoor": ("minecraft:iron_trapdoor", TRAP),
    "create:andesite_ladder": ("minecraft:ladder", ("facing", "waterlogged")),
    "create:train_door": ("minecraft:dark_oak_door", ("facing", "half", "hinge", "open", "powered")),
    "create:tiled_glass_pane": ("minecraft:glass_pane", ("north", "south", "east", "west", "waterlogged")),
    "supplementaries:sconce_wall_soul": ("minecraft:soul_wall_torch", ("facing",)),
    "supplementaries:sconce_soul": ("minecraft:soul_torch", ()),
    "supplementaries:blackstone_lamp": ("minecraft:shroomlight", ()),
    "supplementaries:candle_holder_blue": ("minecraft:blue_candle", ()),
    "supplementaries:clock_block": ("minecraft:dark_oak_planks", ()),
    "supplementaries:wind_vane": ("minecraft:lightning_rod", ()),
    "supplementaries:enderman_head": ("minecraft:skeleton_skull", ("rotation",)),
    "cataclysm:aptrgangr_head": ("minecraft:wither_skeleton_skull", ("rotation",)),
    "behemoon_robotics:technological_head": ("minecraft:skeleton_skull", ()),
    "ars_nouveau:source_gem_block": ("minecraft:amethyst_block", ()),
    "irons_spellbooks:inscription_table": ("minecraft:crafting_table", ()),
    "irons_spellbooks:brazier_soul": ("minecraft:soul_campfire", ()),
    "farmersdelight:stove": ("minecraft:smoker", ("facing",)),
    "farmersdelight:rice_bag": ("minecraft:white_wool", ()),
}
for crate in ("carrot", "tomato", "onion", "cabbage", "potato"):
    FALLBACK["farmersdelight:%s_crate" % crate] = ("minecraft:spruce_planks", ())


def props(state):
    if "[" not in state:
        return {}
    return dict(kv.split("=") for kv in state[state.index("[") + 1:-1].split(","))


def with_fallback(state):
    if state.startswith("thieves_tides:ship_wheel"):
        state = state.replace("thieves_tides:ship_wheel", "thieves_tides:lord_wheel")      # his own wheel
    name = state.split("[")[0]
    if name.startswith("minecraft:") or name.startswith("thieves_tides:"):
        return state
    fb, keep = FALLBACK.get(name, ("minecraft:air", ()))
    p = props(state)
    kept = ",".join("%s=%s" % (k, p[k]) for k in keep if k in p)
    return state + "|" + fb + ("[%s]" % kept if kept else "")


# Guns Alexandre forgot in his schematic (28/11): one each side on the poop deck, in the gap of the black bulwark by
# the sconce post, next to its pile of cannonballs. Added at the end of the blocks and of the cannons, so that every
# block, chest and gun keeps its number (the flagships already in his world keep their cargo and their missing guns).
ADDED_GUNS = [((7, 20, 20), "east"), ((-7, 20, 20), "west")]


def main():
    W, H, L, raw, bes, _ = load(SRC)
    cells = {}
    for (x, y, z), s in raw.items():
        name = s.split("[")[0]
        if name in ("minecraft:redstone_block", "minecraft:lapis_block"):
            continue
        cells[(x - CX, y, z)] = s
    zs = [c[2] for c in cells]
    zoff = (min(zs) + max(zs) + 1) // 2
    added = set()
    for (x, y, z), facing in ADDED_GUNS:
        fx = x - 1 if facing == "east" else x + 1
        assert (x, y, z) not in cells and (fx, y, z) not in cells, "the added gun's place is taken"
        cells[(x, y, z)] = "thieves_tides:pirate_cannon[barrel=true,facing=%s,part=head]" % facing
        cells[(fx, y, z)] = "thieves_tides:pirate_cannon[barrel=true,facing=%s,part=foot]" % facing
        added |= {(x, y, z), (fx, y, z)}

    def at(x, y, z):
        return cells.get((x, y, z))

    def name(c):
        s = cells.get(c)
        return None if s is None else s.split("[")[0].split(":")[1]

    # ---------------- cannons: the head (with its block entity), the foot behind it, a gunner behind that
    cannons, gunners, groups = [], [], {}
    for (x, y, z), s in sorted(cells.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
        if not s.startswith("thieves_tides:pirate_cannon") or props(s).get("part") != "head":
            continue
        facing = props(s)["facing"]
        dx, dz, side = {"west": (-1, 0, -1), "east": (1, 0, 1), "south": (0, 1, 2), "north": (0, -1, -2)}[facing]
        cannons.append([x, y, z, side])
    cannons.sort(key=lambda c: ((c[0], c[1], c[2]) in added, {-1: 0, 1: 1, 2: 2, -2: 3}[c[3]], c[1], c[2]))
    for k, (x, y, z, side) in enumerate(cannons):
        dx, dz = {-1: (-1, 0), 1: (1, 0), 2: (0, 1), -2: (0, -1)}[side]
        groups[(x, y, z)] = 100 + k
        if (at(x - dx, y, z - dz) or "").startswith("thieves_tides:pirate_cannon"):
            groups[(x - dx, y, z - dz)] = 100 + k
        gunners.append([x - 2 * dx, y, z - 2 * dz])

    # ---------------- masts: the logs at the centreline; what stands above the deck round each one falls with it
    runs = collections.defaultdict(list)
    for (x, y, z), s in cells.items():
        if x == 0 and ("stripped_dark_oak" in s or "dark_oak_log" in s) and "axis=y" in s:
            runs[z].append(y)
    # (a mast is spliced: its pieces stand side by side, a block apart along the ship)
    mast_z = []
    for z in sorted(z for z, ys in runs.items() if len(ys) >= 9):
        if mast_z and z - mast_z[-1][-1] <= 2:
            mast_z[-1].append(z)
        else:
            mast_z.append([z])
    mast_z = [max(zz, key=lambda z: len(runs[z])) for zz in mast_z if sum(len(runs[z]) for z in zz) >= 25]
    # (fore and main stand on the weather deck, the mizzen comes up through the sterncastle)
    masts = []          # (z, break height, zone from, zone to)
    bounds = [6] + [(a + b) / 2.0 for a, b in zip(mast_z, mast_z[1:])] + [74]
    for i, mz in enumerate(mast_z):
        brk = 24 if mz < 25 else 19
        masts.append((mz, brk, bounds[i], bounds[i + 1]))

    def bowsprit(y, z):
        return z >= 64 and y <= 15 + (z - 64) * 0.5 + 2

    for (x, y, z), s in cells.items():
        if (x, y, z) in groups:
            continue
        for i, (mz, brk, z0, z1) in enumerate(masts):
            if y >= brk and z0 < z <= z1 and not bowsprit(y, z):
                groups[(x, y, z)] = 1 + i
                break
    mast_bases = [[0, brk - 1, mz] for (mz, brk, _, _) in masts]

    # ---------------- where people stand
    nocol = ("carpet", "ladder", "lantern", "door", "pressure_plate", "chain", "torch", "sconce", "button", "rope_and_nail", "candle", "cobweb")
    nostand = ("fence", "pane", "bars", "lantern", "ladder", "carpet", "door", "chain", "cannon", "wheel", "flower_pot", "brewing", "cake", "lectern",
               "composter", "bed", "hammock", "sconce", "torch", "rope", "cobweb")

    def free(c):
        st = cells.get(c)
        return st is None or any(w in st for w in nocol)

    def stand(c):
        x, y, z = c
        here, below = cells.get(c), cells.get((x, y - 1, z))
        if here is not None and "stairs" in here:
            return free((x, y + 1, z)) and free((x, y + 2, z))
        return below is not None and not any(w in below for w in nostand) and free(c) and free((x, y + 1, z))

    def walk(start):
        seen, queue = {start}, collections.deque([start])
        while queue:
            x, y, z = queue.popleft()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                for dy in (0, 1, -1):
                    n = (x + dx, y + dy, z + dz)
                    if n not in seen and stand(n):
                        seen.add(n)
                        queue.append(n)
        return seen

    weather = sorted(c for c in cells if False)
    start = next(c for c in ((0, DECK + 1, z) for z in range(40, 60)) if stand(c))
    reach = walk(start)
    on_deck = sorted(c for c in reach if c[1] == DECK + 1)
    # crew places: spread over the weather deck (every third cell along and across), clear of the gunners
    deck_spots = [list(c) for c in on_deck if c[0] % 3 == 0 and c[2] % 3 == 0][:48]
    fire = [list(c) for c in on_deck if (c[0] + c[2]) % 2 == 0][:120]

    # the wheel and the helm behind it
    wheel = next([x, y, z] for (x, y, z), s in cells.items() if s.startswith("thieves_tides:ship_wheel") and props(s).get("half") == "lower")
    helm = [wheel[0], wheel[1], wheel[2] - 1]
    assert stand(tuple(helm)), "no room at the helm"
    head_room = sum(1 for dy in range(0, 6) if free((helm[0], helm[1] + dy, helm[2])))

    # the captain's office: round the dragon's head, up in the sterncastle
    dragon = next(c for c, s in cells.items() if s.startswith("minecraft:dragon_head"))
    cabin = min((c for c in reach if c[1] == dragon[1] - 1 or c[1] == dragon[1]), key=lambda c: (c[0] - dragon[0]) ** 2 + (c[2] - dragon[2] - 5) ** 2)

    # ---------------- containers: the deeper the richer; the office keeps his own plunder; barrels hold junk
    chests = []
    office = sorted((c for c, s in cells.items() if s.startswith("minecraft:chest") and c[1] >= 15 and c[2] < 26),
                    key=lambda c: (c[0] - dragon[0]) ** 2 + (c[2] - dragon[2]) ** 2)
    treasure_room = [c for c, s in cells.items() if s.split("[")[0] in ("minecraft:diamond_block", "minecraft:netherite_block", "minecraft:gold_block")]
    tz = max(c[2] for c in treasure_room) + 3
    for c, s in sorted(cells.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
        n = s.split("[")[0]
        if n == "minecraft:chest":
            x, y, z = c
            if c in office[:2]:
                kind = "lord_office"
            elif c in office or (y <= 8 and z <= tz):
                kind = "lord_treasure"
            elif y <= 8:
                kind = "lord_hold"
            else:
                kind = "lord_gundeck"
            chests.append([x, y, z, kind])
        elif n == "minecraft:barrel":
            chests.append([c[0], c[1], c[2], "lord_junk"])

    # ---------------- the prison cells: behind each iron door of the lower deck, the open floor of the cell
    prisoners = []
    for (x, y, z), s in sorted(cells.items()):
        if not s.startswith("minecraft:iron_door") or props(s).get("half") != "lower":
            continue
        inward = -1 if x < 0 else 1                 # the cells are outboard of the corridor
        first = (x + inward, y, z)
        if not stand(first):
            continue
        cell, queue = {first}, collections.deque([first])
        while queue:
            cx, cy, cz = queue.popleft()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                n = (cx + dx, cy, cz + dz)
                if n not in cell and stand(n) and (n[0] - x) * inward > 0 and len(cell) < 60:
                    cell.add(n)
                    queue.append(n)
        inner = sorted(cell, key=lambda c: (-abs(c[0] - x), c[2]))
        far = inner[0]
        other = max(inner, key=lambda c: (c[0] - far[0]) ** 2 + (c[2] - far[2]) ** 2)
        prisoners += [list(far), list(other)]

    # ---------------- boarding ladders: the ladders hung outside the hull, their top at the bulwark
    gangways = []
    for (x, y, z), s in cells.items():
        if "ladder" in s and abs(x) >= 12 and "ladder" not in (at(x, y - 1, z) or ""):
            top = y
            while "ladder" in (at(x, top + 1, z) or ""):
                top += 1
            if top - y >= 3:
                gangways.append([x, top + 1, z])

    # ---------------- what the sea can reach (the visible faces), and the dry cells inside
    xs = [c[0] for c in cells]
    ys = [c[1] for c in cells]
    lo = (min(xs) - 1, min(ys) - 1, min(zs) - 1)
    hi = (max(xs) + 1, max(ys) + 1, max(zs) + 1)

    def sealing(st):
        if st is None:
            return False
        n = st.split("[")[0]
        if "door" in n:
            return True
        return not any(w in n for w in PASSABLE_WORDS)

    flooded = set()
    stack = [lo]
    while stack:
        c = stack.pop()
        if c in flooded or any(c[i] < lo[i] or c[i] > hi[i] for i in range(3)) or sealing(cells.get(c)):
            continue
        flooded.add(c)
        x, y, z = c
        stack += [(x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)]

    palette, index, out, group_list = [], {}, [], []
    dirs = [(0, -1, 0), (0, 1, 0), (0, 0, -1), (0, 0, 1), (-1, 0, 0), (1, 0, 0)]
    for (x, y, z), st in sorted(cells.items(), key=lambda kv: (kv[0] in added, kv[0][1], kv[0][2], kv[0][0])):
        spec = with_fallback(st)
        if spec not in index:
            index[spec] = len(palette)
            palette.append(spec)
        mask = 0
        for i, (dx, dy, dz) in enumerate(dirs):
            if (x + dx, y + dy, z + dz) in flooded:
                mask |= 1 << i
        if (x, y, z) in flooded:
            mask |= 64
        out += [x, y, z - zoff, index[spec], mask]
        group_list.append(groups.get((x, y, z), 0))

    # below the waterline: every open cell the sea cannot reach is emptied when she anchors
    hi_sea = (hi[0], DRAFT - 1, hi[2])
    sea = set()
    stack = [lo]
    while stack:
        c = stack.pop()
        if c in sea or c in cells or any(c[i] < lo[i] or c[i] > hi_sea[i] for i in range(3)):
            continue
        sea.add(c)
        x, y, z = c
        stack += [(x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)]
    inside = {(x, y, z) for x in range(lo[0], hi[0] + 1) for y in range(lo[1], DRAFT) for z in range(lo[2], hi[2] + 1)
              if (x, y, z) not in sea and (x, y, z) not in cells}
    # and above it, the decks inside the hull (any water that gets in is pumped out)
    hull_x = 11
    above = {c for c in reach if abs(c[0]) <= hull_x and c[1] < DECK + 1} | {(c[0], c[1] + 1, c[2]) for c in reach if abs(c[0]) <= hull_x and c[1] < DECK + 1}
    above = {c for c in above if c not in cells}
    clear = [v for (x, y, z) in sorted(inside) for v in (x, y, z - zoff)]
    dry = [v for (x, y, z) in sorted(inside | above) for v in (x, y, z - zoff)]

    # the one block entity that keeps something: the pedestal in the office (and anything like it)
    nbt = []
    for (sx, sy, sz), be in bes.items():
        items = be.get("Items")
        if items is None or len(items) == 0:
            continue
        name_ = str(be["Id"])
        if name_ in ("minecraft:chest", "minecraft:barrel"):
            continue
        tag = {k: v for k, v in be.items() if k not in ("Pos", "Id")}
        import nbtlib
        nbt.append([sx - CX, sy, sz - zoff, nbtlib.Compound(tag).snbt()])

    def mv(v):
        return [v[0], v[1], v[2] - zoff] + list(v[3:]) if v else None

    data = dict(id="sea_lord_ship", length=max(zs) - min(zs) + 1, beam=2 * hull_x + 1, draft=DRAFT, deck=DECK, top=max(ys),
                minZ=min(zs) - zoff, maxZ=max(zs) - zoff, halfBeam=hull_x, palette=palette, blocks=out, clear=clear, dry=dry,
                helm=mv(helm), wheel=mv(wheel), cabin=mv(list(cabin)), cannons=[mv(c) for c in cannons], gunners=[mv(c) for c in gunners],
                deck_spots=[mv(c) for c in deck_spots], stalls=[], chests=[mv(c) for c in chests], fire=[mv(c) for c in fire],
                gangways=[mv(c) for c in gangways], groups=group_list, masts=[mv(m) for m in mast_bases], prisoners=[mv(c) for c in prisoners], nbt=nbt)
    with open(OUT, "w") as f:
        json.dump(data, f, separators=(",", ":"))

    vis = sum(1 for i in range(4, len(out), 5) if out[i])
    kinds = collections.Counter(c[3] for c in chests)
    print("sea_lord_ship: %d blocks (%d seen from outside), zoff %d, %d palette states" % (len(cells), vis, zoff, len(palette)))
    print("  cannons %d (starboard %d, port %d, bow %d); gunners free: %d" % (len(cannons), sum(c[3] == -1 for c in cannons), sum(c[3] == 1 for c in cannons),
                                                                          sum(c[3] == 2 for c in cannons), sum(stand(tuple(g)) for g in gunners)))
    print("  masts at z %s, blocks per mast %s" % (mast_z, [group_list.count(1 + i) for i in range(len(masts))]))
    print("  helm %s (head room %d), wheel %s, cabin %s" % (helm, head_room, wheel, cabin))
    print("  deck spots %d, fire spots %d, reachable %d" % (len(deck_spots), len(fire), len(reach)))
    print("  containers %s" % dict(kinds))
    print("  prisoners %s" % prisoners)
    print("  gangways %s" % gangways)
    print("  clear %d, dry %d, block entities kept %d" % (len(clear) // 3, len(dry) // 3, len(nbt)))
    return data, cells, groups, zoff


if __name__ == "__main__":
    main()
