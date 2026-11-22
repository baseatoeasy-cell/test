"""
Procedural ship designs: hull, decks, cabins, hold, masts, sails, cannons, crew stations.
Writes assets/thieves_tides/ships/<id>.json (read by ShipDesign on both sides) and previews.
Local frame: +z = bow, +x = port, y = 0 keel. Run: python tools/make_ships.py
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from art import ASSETS  # noqa: E402

PREV = os.environ.get("TIDES_PREVIEW", "")
MC = "minecraft:"

PALETTES = {
    "pirate": dict(lower="dark_oak_planks", hull="dark_oak_planks", band="black_terracotta", band2="red_terracotta", deck="spruce_planks", wall="dark_oak_planks",
                   trim="stripped_dark_oak_log", fence="dark_oak_fence", stairs="spruce_stairs", slab="spruce_slab", door="dark_oak_door", trapdoor="dark_oak_trapdoor",
                   sail=["black_wool"], flag=["black_wool", "white_wool"], carpet="red_carpet", bed="red_bed", figure="gold_block", mast="stripped_spruce_log",
                   emblem="skull", hammock="comforts:hammock_red|minecraft:red_bed", wale="dark_oak_slab", gallery="stripped_dark_oak_log"),
    "corsair": dict(lower="dark_oak_planks", hull="mangrove_planks", band="black_terracotta", band2="gold_block", deck="spruce_planks", wall="mangrove_planks",
                    trim="stripped_mangrove_log", fence="mangrove_fence", stairs="dark_oak_stairs", slab="dark_oak_slab", door="mangrove_door", trapdoor="mangrove_trapdoor",
                    sail=["black_wool", "red_wool"], flag=["red_wool", "black_wool"], carpet="black_carpet", bed="black_bed", figure="gold_block", mast="stripped_dark_oak_log",
                    emblem="skull", hammock="comforts:hammock_black|minecraft:black_bed", wale="dark_oak_slab", gallery="gold_block"),
    "navy": dict(lower="dark_oak_planks", hull="black_terracotta", band="yellow_terracotta", band2="yellow_terracotta", deck="birch_planks", wall="oak_planks",
                 trim="blue_terracotta", fence="spruce_fence", stairs="birch_stairs", slab="birch_slab", door="spruce_door", trapdoor="spruce_trapdoor",
                 sail=["white_wool"], flag=["blue_wool", "white_wool"], carpet="blue_carpet", bed="blue_bed", figure="gold_block", mast="stripped_oak_log",
                 emblem=None, wale="smooth_sandstone_slab", gallery="yellow_terracotta", ensign="navy"),
    "merchant": dict(lower="spruce_planks", hull="spruce_planks", band="white_terracotta", band2="green_terracotta", deck="oak_planks", wall="spruce_planks",
                     trim="stripped_spruce_log", fence="oak_fence", stairs="oak_stairs", slab="oak_slab", door="oak_door", trapdoor="oak_trapdoor",
                     sail=["white_wool", "white_wool", "orange_wool"], flag=["lime_wool", "yellow_wool"], carpet="green_carpet", bed="green_bed", figure=None,
                     mast="stripped_oak_log", emblem=None, wale="spruce_slab", gallery="stripped_spruce_log"),
}

SPECS = {
    "pirate_sloop": dict(L=19, B=5, draft=2, deck=4, gun=None, quarter=(5, 1), fore=0, masts=[(0.50, 13)], guns_main=2, guns_low=0, pal="pirate", rig="sloop"),
    "pirate_brig": dict(L=27, B=7, draft=2, deck=4, gun=None, quarter=(7, 3), fore=0, masts=[(0.36, 15), (0.68, 17)], guns_main=3, guns_low=0, pal="pirate"),
    "pirate_frigate": dict(L=35, B=9, draft=3, deck=7, gun=4, quarter=(9, 3), fore=(6, 3), masts=[(0.24, 15), (0.50, 19), (0.76, 17)], guns_main=2, guns_low=5,
                           pal="pirate", band2=True),
    "pirate_man_of_war": dict(L=45, B=11, draft=3, deck=7, gun=4, quarter=(13, 3), poop=6, fore=(8, 3), masts=[(0.22, 17), (0.50, 23), (0.77, 20)], guns_main=4,
                              guns_low=7, pal="corsair", band2=True),
    "merchant_ship": dict(L=31, B=9, draft=3, deck=5, gun=None, quarter=(9, 3), fore=(5, 2), masts=[(0.30, 14), (0.60, 17)], guns_main=0, guns_low=0, pal="merchant",
                          band2=True, stalls=True),
    "navy_frigate": dict(L=35, B=9, draft=3, deck=7, gun=4, quarter=(9, 3), fore=(6, 3), masts=[(0.24, 15), (0.50, 19), (0.76, 17)], guns_main=2, guns_low=5, pal="navy"),
    "navy_man_of_war": dict(L=45, B=11, draft=3, deck=7, gun=4, quarter=(13, 3), poop=6, fore=(8, 3), masts=[(0.22, 17), (0.50, 23), (0.77, 20)], guns_main=4,
                            guns_low=7, pal="navy"),
}

OPPOSITE = {"north": "south", "south": "north", "east": "west", "west": "east"}
PASSABLE_WORDS = ("fence", "stairs", "slab", "ladder", "lantern", "carpet", "cannon", "wheel", "chest", "bed", "pane", "bars", "chain", "torch", "pot", "anvil",
                  "pressure_plate", "lectern", "stand", "bell", "button", "campfire", "grindstone", "composter", "cauldron")


EMBLEMS = {
    # Jolly Roger for the pirates' main course: skull over crossed bones (w = white)
    "skull": ["..www..", ".w.w.w.", ".wwwww.", "..www..", "w.w.w.w", ".w...w."],
}


def emblem_pixel(name, x, y, yc, col):
    rows = EMBLEMS[name]
    h, w = len(rows), len(rows[0])
    r, c = int(round(yc + h / 2 - 0.5 - y)), x + w // 2
    if 0 <= r < h and 0 <= c < w and rows[r][c] == "w":
        return "white_wool"
    return col


def state(name, **props):
    full = name if ":" in name else MC + name
    if props:
        full += "[" + ",".join("%s=%s" % (k, v) for k, v in sorted(props.items())) + "]"
    return full


class Ship:
    def __init__(self, sid, spec):
        self.id, self.s = sid, spec
        self.p = dict(PALETTES[spec["pal"]])
        self.b = {}
        self.interior = set()
        self.L, self.B = spec["L"], spec["B"]
        self.hb = (self.B - 1) // 2
        self.deck, self.gun, self.draft = spec["deck"], spec["gun"], spec["draft"]
        self.marks = dict(cannons=[], gunners=[], deck=[], stalls=[], chests=[], fire=[], gangways=[], helm=None, wheel=None, lookout=None, cabin=None,
                          prisoners=[])
        self.mast_floor = []
        self.sail_rows = []
        self.mast_top = []
        self.reserved = set()     # walkways (stairs, landings, doorways): never furnished
        self.group = 0            # parts that can go: 1+i = mast i (falls when badly hit), 100+k = cannon k (can be removed)
        self.groups = {}
        self.build()

    # ---------- helpers
    def put(self, x, y, z, s):
        self.b[(x, y, z)] = s if ":" in s else MC + s
        self.interior.discard((x, y, z))
        if self.group:
            self.groups[(x, y, z)] = self.group
        else:
            self.groups.pop((x, y, z), None)

    def air(self, x, y, z):
        self.b.pop((x, y, z), None)

    def get(self, x, y, z):
        return self.b.get((x, y, z))

    def r(self, z, y):
        """Half width of the hull at this section and height, -1 where there is no hull."""
        if z < 0 or z >= self.L:
            return -1
        t = z / (self.L - 1)
        if t < 0.1:
            f = 0.74 + 0.26 * (t / 0.1)
        elif t <= 0.6:
            f = 1.0
        else:
            f = 1.0 - ((t - 0.6) / 0.4) ** 1.9
        top = self.deck
        rise = 0
        if t > 0.86:
            rise = int((t - 0.86) / 0.14 * top * 0.55)
        if t < 0.05:
            rise = 1
        if y < rise:
            return -1
        g = 1.0
        if y == 0:
            g = 0.0 if self.hb <= 3 else 0.3
        elif y == 1:
            g = 0.62
        w = self.hb * f * g
        return max(0, int(math.floor(w + 0.5)))

    def rtop(self, z):
        return self.r(z, self.deck)

    def is_hull(self, x, y, z):
        if y < 0 or y > self.deck + 1:
            return False
        r = self.r(z, min(y, self.deck))
        return r >= 0 and abs(x) <= r

    # ---------- construction
    def build(self):
        s, p = self.s, self.p
        L, deck, draft = self.L, self.deck, self.draft
        yb = deck + 1
        # hull shell
        for z in range(L):
            for y in range(0, yb + 1):
                r = self.r(z, min(y, deck))
                if r < 0:
                    continue
                for x in range(-r, r + 1):
                    shell = abs(x) == r
                    for dx, dy, dz in ((0, -1, 0), (0, 0, 1), (0, 0, -1)):
                        if not self.is_hull(x + dx, y + dy, z + dz):
                            shell = True
                    if not shell:
                        self.interior.add((x, y, z))
                        continue
                    if y < draft:
                        m = p["lower"]
                    elif y == deck - 1 or (self.gun and y == self.gun + 1):
                        m = p["band2"] if s.get("band2") and y == deck - 1 else p["band"]
                    elif y == yb:
                        m = p["trim"]
                    else:
                        m = p["hull"]
                    self.put(x, y, z, m)
        # decks
        levels = [1] + ([self.gun] if self.gun else []) + [deck]
        for yd in levels:
            for (x, y, z) in list(self.interior):
                if y == yd:
                    self.put(x, y, z, p["deck"] if yd > 1 else "spruce_planks")
        self.open_deck = [(x, z) for (x, y, z) in self.interior if y == yb]
        self.mast_z = [int(round(t * (self.L - 1))) for (t, h) in s["masts"]]
        self.castles()
        self.masts()
        self.stairwells()
        self.guns()
        self.furnish()
        self.details()
        self.decorate()
        self.embellish()
        self.pane_fix()
        self.fence_fix()
        self.stations()

    def wall(self, x, y, z, window=False):
        self.put(x, y, z, "glass_pane" if window else self.p["wall"])

    def pane_fix(self):
        for (x, y, z), st in list(self.b.items()):
            if st == MC + "glass_pane":
                c = {}
                for d, (dx, dz) in (("east", (1, 0)), ("west", (-1, 0)), ("south", (0, 1)), ("north", (0, -1))):
                    n = self.get(x + dx, y, z + dz)
                    c[d] = "true" if n and not any(w in n for w in ("fence", "ladder", "carpet", "lantern", "stairs", "slab")) else "false"
                self.b[(x, y, z)] = state("glass_pane", **c)

    def castle(self, z0, z1, base, height, stern):
        """Raised deck over a cabin between z0 and z1 (inclusive). Returns the deck level."""
        p = self.p
        roof = base + height
        inner = z1 if stern else z0          # the end facing the waist
        for z in range(z0, z1 + 1):
            r = self.rtop(z)
            if r < 0:
                continue
            for y in range(base + 1, roof):
                for x in range(-r, r + 1):
                    edge = abs(x) == r
                    end = (z == inner) or (z == z0 and stern) or (z == z1 and not stern) or self.rtop(z + (-1 if stern else 1)) < 0
                    if edge or end:
                        win = (y == base + 2 if height > 2 else y == base + 1) and ((edge and (z - z0) % 3 == 1 and z != inner) or (end and z != inner and abs(x) % 2 == 1 and abs(x) < r))
                        self.wall(x, y, z, win)
                    else:
                        self.air(x, y, z)
            for x in range(-r, r + 1):
                self.put(x, roof, z, p["trim"] if abs(x) == r or z == inner else p["deck"])
                rail = abs(x) == r or (z == z0 and stern) or (z == z1 and not stern)
                if rail:
                    self.put(x, roof + 1, z, p["fence"])
        if height >= 3:
            # door in the bulkhead
            # off the centre line when a mast stands near the door, inside or outside (the crew walked into it and stuck)
            near = any(abs(inner - m) <= 3 for m in self.mast_z)
            # (narrow castles have their single staircase on the +x side: the door goes to the other side)
            dx = (2 if self.rtop(inner) >= 4 else -1) if near else 0
            self.put(dx, base + 1, inner, state(p["door"], facing="south" if stern else "north", half="lower", hinge="left", open="false"))
            self.put(dx, base + 2, inner, state(p["door"], facing="south" if stern else "north", half="upper", hinge="left", open="false"))
            for k in (-2, -1, 1, 2):
                for yy in (base + 1, base + 2):
                    self.reserved.add((dx, yy, inner + k))
        # stairs up from the waist on both sides (only one where the hull is narrow: two would box in the door)
        dz = 1 if stern else -1
        for side in ((-1, 1) if self.rtop(inner) > 3 else (1,)):
            r = self.rtop(inner)
            x = side * (r - 1) if r >= 2 else side * r
            for k in range(height + 3):
                for yy in range(base + 1, base + height + 3):
                    self.reserved.add((x, yy, inner + dz * k))
            for i in range(height):
                y = base + 1 + i
                z = inner + dz * (height - i)
                self.put(x, y, z, state(p["stairs"], facing="north" if stern else "south", half="bottom", shape="straight"))
                for yy in range(base + 1, y):
                    self.put(x, yy, z, p["wall"])
            # gap in the rail at the top of the stairs
            self.air(x, roof + 1, inner)
            if r >= 3:
                self.air(x, roof + 1, inner)
        # rail along the inner edge, except above the stairs
        r = self.rtop(inner)
        sx = r - 1 if r >= 2 else r
        for x in range(-r, r + 1):
            if not (abs(x) == sx and (r > 3 or x > 0)):
                self.put(x, roof + 1, inner, p["fence"])
        if height < 3:
            # too low for a cabin: a solid raised deck (no closed-off space nobody can enter)
            for z in range(z0, z1 + 1):
                rr = self.rtop(z)
                for x in range(-rr, rr + 1):
                    for y in range(base + 1, roof):
                        if self.get(x, y, z) is None:
                            self.put(x, y, z, p["deck"])
        return roof

    def castles(self):
        s = self.s
        self.q_roof = self.deck
        self.q_len = 0
        self.f_start = self.L
        self.poop_roof = None
        if s.get("quarter"):
            ql, qh = s["quarter"]
            self.q_len = ql
            if qh >= 2:
                self.q_roof = self.castle(0, ql - 1, self.deck, qh, True)
            else:
                # low raised deck without a cabin (sloop)
                for z in range(0, ql):
                    r = self.rtop(z)
                    for x in range(-r, r + 1):
                        if abs(x) < r:
                            self.put(x, self.deck + 1, z, self.p["deck"])
                        self.put(x, self.deck + 2, z, self.p["fence"]) if (abs(x) == r or z == 0) else None
                        if abs(x) == r:
                            self.put(x, self.deck + 1, z, self.p["trim"])
                for side in (-1, 1):
                    self.put(side * max(1, self.rtop(ql) - 1), self.deck + 1, ql, state(self.p["stairs"], facing="north", half="bottom", shape="straight"))
                self.q_roof = self.deck + 1
            if s.get("poop"):
                self.poop_roof = self.castle(0, s["poop"] - 1, self.q_roof, 3, True)
        if s.get("fore"):
            fl, fh = s["fore"]
            z0 = self.L - fl
            while self.rtop(z0) < 2:
                z0 -= 1
            self.f_start = z0
            # only where the hull is still wide enough
            z1 = max(z for z in range(self.L) if self.rtop(z) >= 1)
            self.f_roof = self.castle(z0, z1, self.deck, fh, False)

    def masts(self):
        s, p = self.s, self.p
        sails = p["sail"]
        deck = self.deck
        for i, (t, h) in enumerate(s["masts"]):
            z = self.mast_z[i]
            top = deck + h
            floor = max(deck, self.q_roof if z < self.q_len else deck, getattr(self, "f_roof", deck) if z >= self.f_start else deck) + 1
            self.mast_floor.append(floor)
            for y in range(1, top + 1):
                self.group = 1 + i if y > floor else 0
                self.put(0, y, z, state(p["mast"], axis="y"))
            self.group = 1 + i
            main = h == max(m[1] for m in s["masts"])
            # sails and yards always clear the castles (and the stairs up to them) with head room to spare
            base = max(deck, self.q_roof, getattr(self, "f_roof", deck), self.poop_roof or deck) + 4
            if s.get("rig") == "sloop":
                boom = int(self.L * 0.4)
                for k in range(1, boom + 1):
                    self.put(0, base, z - k, state("stripped_spruce_log", axis="z"))
                for y in range(base + 1, top - 1):
                    f = (y - base) / max(1, top - 2 - base)
                    for k in range(1, int(round(boom * (1 - 0.5 * f))) + 1):
                        self.put(0, y, z - k, sails[0])
                rows = []
            else:
                span = top - 1 - base
                n = 3 if span >= 15 else 2
                rh = span // n
                rows = [(base + k * rh, base + (k + 1) * rh - 2) for k in range(n)]
                rows[-1] = (rows[-1][0], top - 2)
            self.sail_rows.append(rows)
            self.mast_top.append(top)
            for k, (y0, y1) in enumerate(rows):
                hw = int(round((self.hb + 2) * (1 - 0.22 * k)))
                for x in range(-hw - 1, hw + 2):
                    self.put(x, y1 + 1, z, state("stripped_spruce_log", axis="x"))
                emblem = main and k == len(rows) // 2 and p.get("emblem")
                for y in range(y0, y1 + 1):
                    v = (y1 - y) / max(1, y1 - y0)            # 0 under the yard, 1 at the foot of the sail
                    for x in range(-hw, hw + 1):
                        u = x / (hw + 0.5)
                        # the wind fills the sail: a smooth belly, deepest low and in the middle
                        bulge = 2.3 * (1 - u * u) * math.sin(math.pi * (0.18 + 0.62 * v))
                        col = sails[(k if len(sails) < 3 else (x + hw) // 2) % len(sails)]
                        if emblem:
                            col = emblem_pixel(p["emblem"], x, y, (y0 + y1) / 2.0, col)
                        self.put(x, y, z + 1 + int(round(bulge)), col)
            # crow's nest with a ladder up the after side of the mast
            if h >= 15 and main:
                ny = top - 3
                for dx in (-1, 0, 1):
                    for dz in (-1, 0, 1):
                        if (dx, dz) == (0, 0) or (dx, dz) == (0, -1):
                            continue
                        self.put(dx, ny, z + dz, state(p["slab"], type="bottom"))
                        self.put(dx, ny + 1, z + dz, p["fence"])
                self.put(0, ny + 1, z - 1, p["fence"])
                start = (self.q_roof if z < self.q_len else deck) + 1
                for y in range(start, ny + 1):
                    if self.get(0, y, z - 1) is None:
                        self.put(0, y, z - 1, state("ladder", facing="north"))
            if main:
                f1, f2 = p["flag"]
                for k in range(1, 5):
                    for hh in (1, 2, 3):
                        self.put(0, top + hh - 1 + 1, z - k, f2 if (k in (2, 3) and hh == 2) else f1)
                self.put(0, top + 1, z, state(p["mast"], axis="y"))
                self.put(0, top + 2, z, state(p["mast"], axis="y"))
                self.put(0, top + 3, z, state(p["mast"], axis="y"))
            self.group = 0
        # bowsprit and jib
        zmax = self.L - 1
        y = (getattr(self, "f_roof", self.deck) if self.s.get("fore") else self.deck) + 1
        n = max(3, self.L // 6)
        tip = None
        for k in range(1, n + 1):
            yy = y + k // 2
            self.put(0, yy, zmax + k - 1, state("stripped_spruce_log", axis="z"))
            tip = (yy, zmax + k - 1)
        self.bowsprit_tip = tip
        fz = self.mast_z[-1]
        ftop = self.deck + s["masts"][-1][1] - 2
        for z in range(fz + 3, tip[1]):
            f = (z - fz) / (tip[1] - fz)
            ytop = int(round(ftop + (tip[0] + 1 - ftop) * f))
            ybot = tip[0] + 1 + max(0, int((tip[1] - z) * 0.35))
            for yy in range(ybot, ytop + 1):
                if self.get(0, yy, z) is None:
                    self.put(0, yy, z, sails[0])
        if p.get("figure"):
            self.put(0, y - 1, zmax + 1, p["figure"]) if self.get(0, y - 1, zmax + 1) is None else None

    def stairwell(self, x, ytop, z0, dz, n):
        st = self.p["stairs"]
        for i in range(n):
            z = z0 + dz * i
            self.put(x, ytop - i, z, state(st, facing="north" if dz > 0 else "south", half="bottom", shape="straight"))
            for yy in range(ytop - i + 1, ytop + 1):
                self.air(x, yy, z)
                self.interior.add((x, yy, z))
            for yy in range(ytop - i, ytop - i + 3):
                self.reserved.add((x, yy, z))
        # landing at the bottom and the approach at the top stay clear (two cells each, full head room)
        bottom = ytop - n + 1
        # the deck is open above the landing too: stepping off the last stair (its back is a full block) the head
        # passes under the deck edge, and between two decks only 2 blocks are free
        land = z0 + dz * n
        for yy in range(bottom, ytop + 1):
            self.air(x, yy, land)
            self.interior.add((x, yy, land))
        for k in (1, 2):
            for yy in range(bottom, bottom + 3):
                self.reserved.add((x, yy, z0 + dz * (n - 1 + k)))
                self.reserved.add((x - 1, yy, z0 + dz * (n - 1 + k)) if k == 1 else (x, yy, z0 + dz * (n - 1 + k)))
        for yy in range(ytop + 1, ytop + 4):
            self.reserved.add((x, yy, z0 - dz))

    def free_z(self, lo, hi, need=4):
        """A stretch of the centre section clear of masts."""
        for z in range(lo, hi - need):
            if all(abs(z + k - m) > 1 for k in range(-1, need + 1) for m in self.mast_z):
                return z
        return lo

    def stairwells(self):
        deck = self.deck
        mid0 = self.q_len + 4
        mid1 = self.f_start - 2
        x = 1 if self.hb >= 3 else 0
        if self.gun:
            z = self.free_z(mid0, mid1)
            self.stairwell(x, deck, z, 1, deck - self.gun)
            self.hatch1 = (x, z)
            z2 = self.free_z(z + 6, mid1)
            self.stairwell(-x, self.gun, z2, 1, self.gun - 1)
        else:
            z = self.free_z(mid0, mid1)
            if self.hb >= 3:
                self.stairwell(x, deck, z, 1, deck - 1)
            else:
                # small ship: a hatch and a ladder against the hull side, the middle of the hold stays a free corridor
                x = -1
                self.put(x, deck, z, state(self.p["trapdoor"], facing="east", half="top", open="false"))
                for y in range(2, deck):
                    self.put(x, y, z, state("ladder", facing="east"))
                for yy in range(2, deck + 1):
                    for dz in (-1, 0, 1):
                        self.reserved.add((0, yy, z + dz))
                        self.reserved.add((x, yy, z + dz))
            self.hatch1 = (x, z)

    def guns(self):
        s = self.s
        deck = self.deck
        lo, hi = self.q_len + 2, self.f_start - 2
        can = "thieves_tides:pirate_cannon"

        def spots(n, lo, hi):
            if n <= 0:
                return []
            if n == 1:
                return [(lo + hi) // 2]
            return [int(round(lo + (hi - lo) * k / (n - 1))) for k in range(n)]

        hatch = getattr(self, "hatch1", None)
        for z0 in spots(s["guns_main"], lo + 1, hi - 1):
            for side in (-1, 1):
                for z in (z0, z0 + 1, z0 - 1, z0 + 2, z0 - 2, z0 + 3):   # the breech (foot) lies inboard: the gun is two blocks long
                    r = self.rtop(z)
                    x = side * r                                  # muzzle end in the gunport of the bulwark: it sticks out
                    xf = x - side
                    free = all((c, deck + 1, z) not in self.reserved and (c, deck + 2, z) not in self.reserved for c in (x, xf, xf - side))
                    if free and self.get(xf, deck + 1, z) is None and self.get(xf - side, deck + 1, z) is None and (xf, z) != hatch \
                            and (xf - side, z) != hatch and self.get(xf, deck, z) is not None and abs(xf) >= 1:
                        break
                else:
                    continue
                fac = "east" if side > 0 else "west"
                self.group = 100 + len(self.marks["cannons"])
                self.put(x, deck + 1, z, state(can, facing=fac, barrel="true", part="head"))
                self.put(xf, deck + 1, z, state(can, facing=fac, barrel="true", part="foot"))
                self.group = 0
                self.marks["cannons"].append([x, deck + 1, z, side])
                self.marks["gunners"].append([xf - side, deck + 1, z])
        if self.gun:
            g = self.gun + 1
            for z in spots(s["guns_low"], lo - 2, hi + 1):
                for side in (-1, 1):
                    r = self.r(z, g)
                    x = side * r
                    xf = x - side
                    if self.get(xf, g, z) is not None or any((c, g, z) in self.reserved for c in (x, xf, xf - side)):
                        continue
                    fac = "east" if side > 0 else "west"
                    self.group = 100 + len(self.marks["cannons"])
                    self.put(x, g, z, state(can, facing=fac, barrel="true", part="head"))
                    self.put(xf, g, z, state(can, facing=fac, barrel="true", part="foot"))
                    self.group = 0
                    self.marks["cannons"].append([x, g, z, side])
                    self.marks["gunners"].append([xf - side, g, z])

    def box_free(self, x, y, z):
        return self.get(x, y, z) is None and (x, y, z) not in self.reserved

    def furnish(self):
        p = self.p
        deck = self.deck
        pirate = self.s["pal"] in ("pirate", "corsair")
        loot = pirate
        # ---- captain's cabin under the quarterdeck
        ql, qh = self.s["quarter"]
        if qh >= 3:
            y = deck + 1
            zc = max(2, ql // 2)
            self.marks["cabin"] = [0, y, zc]
            for z in range(1, ql - 1):
                r = self.rtop(z) - 1
                for x in range(-r + 1, r):
                    if self.box_free(x, y, z) and abs(x) <= 1:
                        self.put(x, y, z, p["carpet"])
            r = self.rtop(1) - 1
            if r >= 2:
                self.put(-r, y, 1, state("chest", facing="east") if loot else "barrel")
                self.put(r, y, 1, state("chest", facing="west") if loot else "bookshelf")
                if loot:
                    self.marks["chests"] += [[-r, y, 1, "treasure"], [r, y, 1, "treasure"]]
            r2 = self.rtop(2) - 1
            if ql >= 7 and r2 >= 2:
                self.put(r2, y, 3, state(p["bed"], part="head", facing="north"))
                self.put(r2, y, 4, state(p["bed"], part="foot", facing="north"))
                self.put(-r2, y, 3, "cartography_table")
                self.put(-r2, y, 4, "bookshelf" if not pirate else "barrel")
                self.put(-r2, y + 1, 4, "lantern[hanging=false]") if False else None
            self.put(0, deck + qh - 1, zc, state("lantern", hanging="true"))
            if self.s["pal"] == "navy":
                self.put(0, y, 1, state("lectern", facing="south"))
            elif pirate and ql >= 9:
                self.put(0, y, 1, "gold_block")
        if self.poop_roof:
            y = self.q_roof + 1
            r = self.rtop(1) - 1
            self.put(-r, y, 1, state("chest", facing="east") if loot else "bookshelf")
            self.put(r, y, 1, "gold_block" if loot else "cartography_table")
            self.put(0, y, 1, "raw_gold_block" if loot else state("lectern", facing="south"))
            if loot:
                self.marks["chests"].append([-r, y, 1, "treasure"])
            self.put(0, self.poop_roof - 1, 2, state("lantern", hanging="true"))
        # ---- hold: stores against the hull, treasure aft
        y = 2
        k = 0
        for z in range(2, self.L - 3):
            inside = [abs(x) for x in range(-self.hb, self.hb + 1) if (x, y, z) in self.interior and (x, y + 1, z) in self.interior]
            r = max(inside) if inside else 0
            if r < 1 or any(abs(z - m) <= 1 for m in self.mast_z):
                continue
            for side in (-1, 1):
                x = side * r
                if not self.box_free(x, y, z) or not self.box_free(x, y + 1, z) or (x, y, z) not in self.interior:
                    continue
                k += 1
                if z <= 3 and loot:
                    self.put(x, y, z, state("chest", facing="west" if side > 0 else "east"))
                    self.marks["chests"].append([x, y, z, "treasure"])
                    continue
                kind = k % 5
                if self.s.get("stalls"):
                    self.put(x, y, z, ["barrel", "hay_block", "barrel", "melon", "bookshelf"][kind])
                    if kind in (0, 2):
                        self.marks["chests"].append([x, y, z, "cargo"])
                elif kind in (0, 1, 3):
                    self.put(x, y, z, "barrel")
                    self.marks["chests"].append([x, y, z, ["ammo", "food", "", "supplies"][kind]])
                elif kind == 2:
                    self.put(x, y, z, "hay_block")
        if loot and self.hb >= 3:
            self.put(0, 2, 2, "gold_block")
            self.put(0, 3, 2, "raw_gold_block") if self.box_free(0, 3, 2) else None
            self.put(1, 2, 2, "raw_gold_block") if self.box_free(1, 2, 2) else None
        # lanterns below decks
        for yl, zs in ((self.gun - 1 if self.gun else deck - 1, range(5, self.L - 5, 6)), (deck - 1 if self.gun else None, range(4, self.L - 5, 5))):
            if yl is None:
                continue
            for z in zs:
                if self.box_free(-1, yl, z) and (-1, yl, z) in self.interior:
                    self.put(-1, yl, z, state("lantern", hanging="true"))
        # ---- merchant stalls on the weather deck
        if self.s.get("stalls"):
            colors = ["orange", "magenta", "light_blue", "yellow", "lime"]
            zs = [z for z in range(self.q_len + 3, self.f_start - 3, 5) if all(abs(z - m) > 1 and abs(z + 1 - m) > 1 for m in self.mast_z)]
            for n, z in enumerate(zs[:4]):
                side = 1 if n % 2 == 0 else -1
                r = self.rtop(z)
                x = side * (r - 1)
                c = colors[n % len(colors)]
                if (x, z) == getattr(self, "hatch1", None) or not self.box_free(x, deck + 1, z):
                    continue
                for dz in (0, 1):
                    self.put(x, deck + 1, z + dz, ["barrel", "composter", "loom", "bookshelf"][(n + dz) % 4])
                    self.put(x - side, deck + 3, z + dz, c + "_wool")
                    self.put(x, deck + 3, z + dz, "white_wool")
                    self.put(x - 2 * side, deck + 3, z + dz, "white_wool")
                self.put(x, deck + 2, z, ["flower_pot", "lantern", "cake", "brewing_stand"][n % 4] if n % 4 != 2 else "lantern")
                self.put(x - 2 * side, deck + 1, z, p["fence"])
                self.put(x - 2 * side, deck + 2, z, p["fence"])
                self.put(x - 2 * side, deck + 1, z + 1, "hay_block" if n % 2 else "melon")
                self.marks["stalls"].append([x - side, deck + 1, z])

    def details(self):
        p = self.p
        deck = self.deck
        # wheel on the quarterdeck, the helmsman stands aft of it
        zq = max(1, self.q_len - 3) if self.q_len else 2
        if self.poop_roof:
            zq = self.q_len - 3
        y = self.q_roof + 1
        if not self.box_free(0, y, zq) or not self.box_free(0, y + 1, zq) or any(abs(zq - m) <= 1 for m in self.mast_z):
            zq -= 2
        self.put(0, y, zq, state("thieves_tides:ship_wheel", facing="north", half="lower"))
        self.put(0, y + 1, zq, state("thieves_tides:ship_wheel", facing="north", half="upper"))
        self.marks["wheel"] = [0, y, zq]
        self.marks["helm"] = [0, y, zq - 1]
        # stern lanterns and rudder
        r = self.rtop(0)
        ytop = (self.poop_roof or self.q_roof) + 2
        for side in (-1, 1):
            self.put(side * r, ytop, 0, state("lantern", hanging="false"))
        for yy in range(0, self.draft + 1):
            self.put(0, yy, -1, p["lower"])
        # boarding ladders amidships with a gap in the bulwark
        z = self.free_z(self.q_len + 2, self.f_start - 2, 1)
        for side in (-1, 1):
            r = self.rtop(z)
            if self.get(side * (r - 1), deck + 1, z) is not None:
                z += 1
                r = self.rtop(z)
            for yy in range(self.draft - 1, deck + 2):
                if self.r(z, yy) == r:
                    self.put(side * (r + 1), yy, z, state("ladder", facing="east" if side > 0 else "west", waterlogged="true" if yy < self.draft else "false"))
            # a gate in the bulwark: players open it, the crew cannot walk out into the sea
            self.put(side * r, deck + 1, z, state(p["fence"].replace("fence", "fence_gate"), facing="east" if side > 0 else "west", open="false", in_wall="false", powered="false"))
            self.marks["gangways"].append([side * (r + 1), deck + 1, z])
        # capstan, deck cargo
        zc = self.free_z(self.q_len + 2, self.f_start - 2, 1)
        if self.hb >= 3 and self.box_free(0, deck + 1, zc + 2) and not self.s.get("stalls"):
            self.put(0, deck + 1, zc + 2, "barrel")
            self.marks["chests"].append([0, deck + 1, zc + 2, "ammo"])
        # anchor at the bow
        zb = max(z for z in range(self.L) if self.rtop(z) >= 1)
        for side in (-1, 1):
            r = self.rtop(zb - 1)
            self.put(side * (r + 1), deck, zb - 1, state("chain", axis="y"))
            self.put(side * (r + 1), deck - 1, zb - 1, "iron_bars")

    # ---------- life aboard: cargo, cannonballs, galley, bell, cabin trinkets, a brig with prisoners (big pirate ships)
    # Mod blocks are written "mod:block|fallback": the game uses the first one that exists. Every addition is checked
    # with tools/shipcheck.py and undone if it blocks a passage or a container.
    def access_ok(self):
        import shipcheck
        a = shipcheck.Access(self)
        ok, rooms, problems = a.report([tuple(g) for g in self.marks["gangways"]])
        return not problems and not [r for r in rooms if len(r) >= 2 and max(c[1] for c in r) > min(c[1] for c in r)], len(ok)

    def try_add(self, cells, baseline):
        before = {c: self.b.get(c) for c, _ in cells}
        for c, st in cells:
            if self.b.get(c) is not None or c in self.reserved:
                return False
        for c, st in cells:
            self.put(c[0], c[1], c[2], st)
        good, n = self.access_ok()
        if not good or n < baseline[0] - 6 * len(cells):
            for c, old in before.items():
                if old is None:
                    self.air(*c)
                else:
                    self.put(c[0], c[1], c[2], old)
            return False
        baseline[0] = n
        return True

    def decorate(self):
        p = self.p
        deck = self.deck
        pirate = self.s["pal"] in ("pirate", "corsair")
        good, n = self.access_ok()
        base = [n]
        balls = "supplementaries:cannonball[balls=4]|minecraft:air"
        crates = ["farmersdelight:potato_crate|minecraft:hay_block", "farmersdelight:carrot_crate|minecraft:hay_block", "farmersdelight:cabbage_crate|minecraft:melon",
                  "farmersdelight:rice_bag|minecraft:white_wool", "supplementaries:sack|minecraft:brown_wool", "farmersdelight:onion_crate|minecraft:pumpkin"]
        # cannonball piles by the guns
        for k, (x, y, z, side) in enumerate(self.marks["cannons"]):
            xf = x - side
            for dz in (1, -1):
                if self.try_add([((xf, y, z + dz), balls)], base):
                    break
        # cargo against the bulwark on the weather deck, away from the guns, ladders and hatches
        y = deck + 1
        busy = {(c[0], c[2]) for c in self.marks["cannons"]} | {(g[0] - (1 if g[0] > 0 else -1), g[2]) for g in self.marks["gangways"]}
        k = 0
        for z in range(self.q_len + 2, self.f_start - 1, 3):
            for sd in (-1, 1):
                r = self.rtop(z)
                x = sd * (r - 1)
                if any((x, zz) in busy or (x - sd, zz) in busy for zz in (z - 1, z, z + 1)):
                    continue
                st = ["barrel", crates[k % len(crates)], "barrel"][k % 3]
                if self.try_add([((x, y, z), st)], base):
                    if st == "barrel":
                        self.marks["chests"].append([x, y, z, "supplies"])
                    k += 1
        # the hold: crates and sacks between the barrels
        for (x, y, z), st in list(self.b.items()):
            if y == 2 and st == MC + "hay_block":
                self.put(x, y, z, crates[(x + z) % len(crates)])
        # ship's bell by the wheel
        if self.marks["wheel"]:
            wx, wy, wz = self.marks["wheel"]
            for dx in (2, -2, 1, -1):
                if self.try_add([((wx + dx, wy, wz + 1), state("bell", attachment="floor", facing="east"))], base):
                    break
        # galley on the big ships: stove, water and stores on the gun deck
        if self.gun:
            yg = self.gun + 1
            for z in range(self.L // 2 - 4, self.L // 2 + 6):
                r = self.r(z, yg) - 1
                x = -r
                cells = [((x, yg, z), state("smoker", facing="east", lit="true")), ((x, yg, z + 1), state("water_cauldron", level="3")),
                         ((x, yg, z + 2), "barrel")]
                if all((c[0][0], c[0][1], c[0][2]) in self.interior for c in cells) and self.try_add(cells, base):
                    self.marks["chests"].append([x, yg, z + 2, "food"])
                    break
        # captain's cabin: globe, candles, a jar
        cab = self.marks["cabin"]
        if cab:
            cx, cy, cz = cab
            for (x, y, z), st in list(self.b.items()):
                if st == MC + "cartography_table" and self.b.get((x, y + 1, z)) is None:
                    self.try_add([((x, y + 1, z), "supplementaries:globe[facing=south]|minecraft:air")], base)
                if st in (MC + "bookshelf", MC + "gold_block") and y == cy and self.b.get((x, y + 1, z)) is None:
                    self.try_add([((x, y + 1, z), "supplementaries:candle_holder[candles=3,face=floor,facing=north,lit=true]|minecraft:candle[candles=3,lit=true]")], base)
        # pirates: treasure piled in the cabin and a brig with prisoners in the hold of the big ships
        self.berths(base)
        if pirate:
            for (x, y, z), st in list(self.b.items()):
                if "chest" in st and y == deck + 1 and z <= 2:
                    for dz in (1,):
                        if self.try_add([((x, y, z + dz), state("chest", facing="east" if x < 0 else "west"))], base):
                            self.marks["chests"].append([x, y, z + dz, "treasure"])
            # the stern end of the hold is the pirates' strongroom: its first barrels become treasure chests
            hold = sorted(((z, x) for (x, y, z), st in self.b.items() if y == 2 and st == MC + "barrel"))
            for z, x in hold[:3 if self.L >= 35 else 2]:
                if self.b.get((x, 3, z)) is None:
                    self.put(x, 2, z, state("chest", facing="west" if x > 0 else "east"))
                    self.marks["chests"] = [c for c in self.marks["chests"] if c[:3] != [x, 2, z]] + [[x, 2, z, "treasure"]]
            if self.L >= 35:
                self.brig(base)

    # ---------- relief and life on the outside (never where anybody walks: checked against the reachable cells)
    def embellish(self):
        import shipcheck
        p = self.p
        deck = self.deck
        acc = shipcheck.Access(self)
        ok = acc.reach([tuple(g) for g in self.marks["gangways"]])
        walk = {(x, y + k, z) for (x, y, z) in ok for k in (0, 1, 2)}
        gang = {(g[0], g[2]) for g in self.marks["gangways"]}

        # nothing in front of a muzzle (ropes, wales, lids): the line of fire stays clear
        fire = {(cx + sd * k, cy + dy, cz + dz) for (cx, cy, cz, sd) in self.marks["cannons"] for k in (1, 2, 3, 4) for dy in (0, 1) for dz in (-1, 0, 1)}

        def add(c, st, group=None):
            if self.b.get(c) is not None or c in walk or c in self.reserved or c in fire:
                return False
            old = self.group
            if group is not None:
                self.group = group
            self.put(c[0], c[1], c[2], st)
            self.group = old
            return True

        # gunport lids raised above the lower ports (a horizontal plate sticking out of the hull)
        for (x, y, z, sd) in self.marks["cannons"]:
            if self.gun and y == self.gun + 1:
                add((x + sd, y + 1, z), state(p["trapdoor"], facing="east" if sd > 0 else "west", half="bottom", open="false"))
        # navy chequer: painted ports between the real ones on the yellow band
        if self.s["pal"] == "navy" and self.gun:
            g = self.gun + 1
            guns = {(c[0], c[2]) for c in self.marks["cannons"]}
            for z in range(2, self.L - 2):
                r = self.r(z, g)
                for sd in (-1, 1):
                    c = (sd * r, g, z)
                    if self.b.get(c) == MC + p["band"] and z % 3 == 1 and not any((sd * r, z + dz) in guns for dz in (-1, 0, 1)):
                        self.b[c] = MC + "black_terracotta"
        # wales: mouldings along the hull under the main deck and at the waterline
        rows = [deck] + ([self.draft] if deck - self.draft >= 2 else [])     # the painted bands stay visible between them
        for y in rows:
            for z in range(self.L):
                r = self.r(z, y)
                if r < 1:
                    continue
                for sd in (-1, 1):
                    if (sd * (r + 1), z) not in gang:
                        add((sd * (r + 1), y, z), state(p["wale"], type="top"))
        # quarter galleries (glazed boxes on the stern quarters) and a stern walk with its rail
        ql, qh = self.s["quarter"]
        if qh >= 3:
            for z in range(1, min(4, ql - 1)):
                r = self.rtop(z)
                for sd in (-1, 1):
                    x = sd * (r + 1)
                    add((x, deck + 1, z), p["gallery"])
                    for y in range(deck + 2, self.q_roof):
                        add((x, y, z), "glass_pane")
                    add((x, self.q_roof, z), state(p["wale"], type="bottom"))
            r = self.rtop(0)
            for x in range(-r + 1, r):
                if add((x, deck, -1), state(p["wale"], type="top")):
                    add((x, deck + 1, -1), p["fence"])
            for x in range(-r, r + 1):
                if self.b.get((x, self.q_roof - 1, 0)) not in (None,) and "glass" not in (self.b.get((x, self.q_roof - 1, 0)) or ""):
                    self.b[(x, self.q_roof - 1, 0)] = MC + p["gallery"] if ":" not in p["gallery"] else p["gallery"]
        # rigging: shrouds from the lowest yard down to the ship's side behind each mast, stays forward between masts
        rope = p["fence"]
        for i, z in enumerate(self.mast_z):
            rows = self.sail_rows[i]
            ya = rows[0][1] + 1 if rows else self.mast_top[i] - 2
            yb = self.mast_floor[i]
            for sd in (-1, 1):
                for dzk in (-1, -2, -3):
                    zb = z + dzk
                    r = self.r(zb, min(yb, self.deck))
                    if r < 1:
                        continue
                    self.line((sd, ya, z), (sd * (r + 1), yb, zb), rope, add, 1 + i)
            if i + 1 < len(self.mast_z):
                nz = self.mast_z[i + 1]
                nrows = self.sail_rows[i + 1]
                ny = nrows[0][1] + 1 if nrows else self.mast_top[i + 1] - 4
                self.line((0, self.mast_top[i], z + 1), (0, ny, nz - 1), rope, add, 1 + i)
        if getattr(self, "bowsprit_tip", None) and self.mast_z:
            ty, tz = self.bowsprit_tip
            z = self.mast_z[-1]
            self.line((0, self.mast_top[-1], z + 1), (0, ty + 1, tz), rope, add, len(self.mast_z))
        # fighting tops on the big ships (platform just above the lowest yard)
        if self.L >= 27:
            for i, z in enumerate(self.mast_z):
                rows = self.sail_rows[i]
                if not rows:
                    continue
                y = rows[0][1] + 2
                for dx in (-1, 0, 1):
                    for dz in (-1, 0, 1):
                        if (dx, dz) != (0, 0):
                            add((dx, y, z + dz), state(p["slab"], type="bottom"), 1 + i)
        # pennants on every masthead, the colours at the stern
        f1, f2 = p["flag"]
        for i, z in enumerate(self.mast_z):
            top = self.mast_top[i]
            if self.b.get((0, top + 1, z)) is None:
                add((0, top + 1, z), state(p["mast"], axis="y"), 1 + i)
                for k in range(1, 4):
                    add((0, top + 1, z - k), f1 if k % 2 else f2, 1 + i)
        roof = self.poop_roof or self.q_roof
        if roof > deck:
            pole = [(0, roof + 2, 0), (0, roof + 3, 0), (0, roof + 4, 0)]
            if all(self.b.get(c) is None for c in pole):
                for c in pole:
                    add(c, p["fence"])
                for k in range(1, 4):
                    for hh in (3, 4):
                        add((0, roof + hh, -k), f2 if (hh + k) % 2 else f1)

    def line(self, a, b, st, add, group):
        """Rope between two points: the cells along the segment (one per step), skipping occupied ones."""
        n = int(max(abs(b[i] - a[i]) for i in range(3)) * 1.6) + 1
        seen = set()
        for k in range(n + 1):
            t = k / n
            c = tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))
            if c not in seen:
                seen.add(c)
                add(c, st, group)

    def berths(self, base):
        """Bunks for the crew to rest and heal: beds (Navy, merchants), hammocks (pirates, Comforts mod, beds without it)."""
        want = {19: 2, 27: 3, 31: 4, 35: 5, 45: 7}.get(self.L, max(2, self.L // 7))
        pirate = self.s["pal"] in ("pirate", "corsair")
        kind = self.p.get("hammock") if pirate else None
        levels = [2] + ([self.gun + 1] if self.gun else [])
        gunners = {(g[0], g[1], g[2]) for g in self.marks["gunners"]}
        placed = 0
        for y in levels:
            for z in range(3, self.L - 4):
                if placed >= want:
                    return
                if any(abs(z - m) <= 1 or abs(z + 1 - m) <= 1 for m in self.mast_z):
                    continue
                for sd in (-1, 1):
                    inside = [abs(x) for x in range(-self.hb, self.hb + 1) if (x, y, z) in self.interior and (x, y, z + 1) in self.interior]
                    if not inside:
                        continue
                    r = max(inside)
                    for x in (sd * r, sd * (r - 1)):
                        foot, head = (x, y, z), (x, y, z + 1)
                        if foot in gunners or head in gunners or abs(x) < 1:
                            continue
                        if kind:
                            fs = "|".join(o + "[facing=south,part=foot]" for o in kind.split("|"))
                            hs = "|".join(o + "[facing=south,part=head]" for o in kind.split("|"))
                        else:
                            fs = state(self.p["bed"], facing="south", part="foot")
                            hs = state(self.p["bed"], facing="south", part="head")
                        if self.try_add([(foot, fs), (head, hs)], base):
                            placed += 1
                            break
                    if placed >= want:
                        return

    def brig(self, base):
        """A cell of iron bars with a door, against the hull in the hold, towards the bow."""
        y = 2
        for z0 in range(int(self.L * 0.62), int(self.L * 0.4), -1):
            for sd in (1, -1):
                inside = [abs(x) for x in range(-self.hb, self.hb + 1) if (x, y, z0) in self.interior or (self.b.get((x, y, z0)) or "").endswith("barrel")]
                r = max(inside) if inside else 0
                if r < 2:
                    continue
                inner = [(sd * r, z0), (sd * r, z0 + 1), (sd * (r - 1), z0), (sd * (r - 1), z0 + 1)]
                # bars all round, corners included (the open corners left holes you could see and slip through)
                ring = [(sd * r, z0 - 1), (sd * (r - 1), z0 - 1), (sd * (r - 2), z0 - 1), (sd * r, z0 + 2), (sd * (r - 1), z0 + 2),
                        (sd * (r - 2), z0 + 2), (sd * (r - 2), z0 + 1)]
                door_x, door_z = sd * (r - 2), z0
                cargo = ("barrel", "hay_block", "_crate", "rice_bag", "sack", "melon", "pumpkin", "wool")

                def clearable(x, z):
                    st = self.b.get((x, y, z))
                    return (st is None or any(w in st for w in cargo)) and self.box_free(x, y + 1, z) and (x, y, z) not in self.reserved \
                        and ((x, y, z) in self.interior or st is not None)
                if not all(clearable(x, z) for x, z in inner + ring + [(door_x, door_z)]):
                    continue
                for x, z in inner + ring + [(door_x, door_z)]:
                    if self.b.get((x, y, z)) is not None:
                        self.air(x, y, z)
                        self.interior.add((x, y, z))
                        self.marks["chests"] = [c for c in self.marks["chests"] if c[:3] != [x, y, z]]
                cells = []
                for x, z in ring:
                    cells += [((x, y, z), "iron_bars"), ((x, y + 1, z), "iron_bars")]
                fac = "east" if sd > 0 else "west"
                # an iron door (prisoners cannot open it) and a lever outside, under the deck beams
                cells += [((door_x, y, door_z), state("iron_door", facing=fac, half="lower", hinge="left", open="false", powered="false")),
                          ((door_x, y + 1, door_z), state("iron_door", facing=fac, half="upper", hinge="left", open="false", powered="false")),
                          ((door_x - sd, y + 1, door_z), state("lever", face="ceiling", facing="east" if sd > 0 else "west", powered="false"))]
                cells.append(((sd * r, y, z0 + 1), "supplementaries:sack|minecraft:brown_wool"))
                if self.try_add(cells, base):
                    self.marks["prisoners"] += [[sd * (r - 1), y, z0], [sd * (r - 1), y, z0 + 1]]
                    self.pane_fix_bars()
                    return

    def pane_fix_bars(self):
        for (x, y, z), st in list(self.b.items()):
            if st.split("[")[0] == MC + "iron_bars":
                c = {}
                for d, (dx, dz) in (("east", (1, 0)), ("west", (-1, 0)), ("south", (0, 1)), ("north", (0, -1))):
                    n = self.get(x + dx, y, z + dz)
                    nn = (n or "").split("[")[0]
                    c[d] = "true" if n and ("bars" in nn or not any(w in nn for w in PASSABLE_WORDS + ("door",))) else "false"
                self.b[(x, y, z)] = state("iron_bars", **c)

    def fence_fix(self):
        for (x, y, z), st in list(self.b.items()):
            name = st.split("[")[0]
            if not name.endswith("_fence"):
                continue
            c = {}
            for d, (dx, dz) in (("east", (1, 0)), ("west", (-1, 0)), ("south", (0, 1)), ("north", (0, -1))):
                n = self.get(x + dx, y, z + dz)
                nn = n.split("[")[0] if n else ""
                solid = bool(n) and not any(w in nn for w in PASSABLE_WORDS) and "door" not in nn and "glass" not in nn
                c[d] = "true" if (nn.endswith("_fence") or solid) else "false"
            self.b[(x, y, z)] = state(name, **c)

    def stations(self):
        deck = self.deck
        taken = set()
        for (x, z) in sorted(self.open_deck, key=lambda c: (abs(c[0]), c[1])):
            if self.q_len and z < self.q_len and self.s["quarter"][1] >= 2:
                continue
            if z >= self.f_start:
                continue
            y = deck + 1
            if self.get(x, y, z) is None and self.get(x, y + 1, z) is None and self.get(x, deck, z) is not None and "stairs" not in self.get(x, deck, z):
                if abs(x) <= max(1, self.rtop(z) - 2) and (x, z) not in taken and all((x + dx, z + dz) not in taken for dx in (-1, 0, 1) for dz in (-1, 0, 1)):
                    self.marks["deck"].append([x, y, z])
                    taken.add((x, z))
                self.marks["fire"].append([x, y, z])
        # extra places on the quarterdeck
        y = self.q_roof + 1
        for z in range(1, max(1, self.q_len - 1)):
            for x in (-2, 2, -1, 1):
                if abs(x) < self.rtop(z) and self.get(x, y, z) is None and self.get(x, y - 1, z) is not None and len(self.marks["deck"]) < 40:
                    if (x + z) % 2 == 0:
                        self.marks["deck"].append([x, y, z])
        self.marks["fire"] = self.marks["fire"][::3]

    def reachable(self):
        """Cells a crew member can walk to from the first deck spot (stairs and doors included)."""
        import collections
        b = self.b
        nocol = ("carpet", "ladder", "lantern", "door", "pressure_plate", "chain")
        nostand = ("fence", "pane", "bars", "lantern", "ladder", "carpet", "door", "chain", "cannon", "wheel", "flower_pot", "brewing", "cake", "lectern", "composter")

        def free(c):
            st = b.get(c)
            return st is None or any(w in st for w in nocol)

        def stand(c):
            x, y, z = c
            here, below = b.get(c), b.get((x, y - 1, z))
            if here is not None and "stairs" in here:
                return free((x, y + 1, z)) and free((x, y + 2, z))
            return below is not None and not any(w in below for w in nostand) and free(c) and free((x, y + 1, z))

        if not self.marks["deck"]:
            return set()
        start = tuple(self.marks["deck"][len(self.marks["deck"]) // 2])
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

    # ---------- export
    def export(self):
        ok = self.reachable()
        self.marks["deck"] = [c for c in self.marks["deck"] if tuple(c) in ok]
        zoff = self.L // 2
        cells = self.b
        xs = [c[0] for c in cells]
        ys = [c[1] for c in cells]
        zs = [c[2] for c in cells]
        lo = (min(xs) - 1, min(ys) - 1, min(zs) - 1)
        hi = (max(xs) + 1, max(ys) + 1, max(zs) + 1)

        def sealing(st):
            if st is None:
                return False
            name = st.split("[")[0]
            if "door" in name:   # doors and trapdoors (closed)
                return True
            return not any(w in name for w in PASSABLE_WORDS)

        flooded = set()
        stack = [lo]
        while stack:
            c = stack.pop()
            if c in flooded:
                continue
            if any(c[i] < lo[i] or c[i] > hi[i] for i in range(3)):
                continue
            if sealing(cells.get(c)):
                continue
            flooded.add(c)
            x, y, z = c
            stack += [(x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)]
        palette, index, out, groups = [], {}, [], []
        dirs = [(0, -1, 0), (0, 1, 0), (0, 0, -1), (0, 0, 1), (-1, 0, 0), (1, 0, 0)]
        for (x, y, z), st in sorted(cells.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
            if st not in index:
                index[st] = len(palette)
                palette.append(st)
            mask = 0
            for i, (dx, dy, dz) in enumerate(dirs):
                if (x + dx, y + dy, z + dz) in flooded:
                    mask |= 1 << i
            if (x, y, z) in flooded:
                mask |= 64
            out += [x, y, z - zoff, index[st], mask]
            groups.append(self.groups.get((x, y, z), 0))
        # Below the waterline, every open cell the sea cannot reach must be emptied of the ocean's water when she
        # anchors: flood from outside the hull through open cells (water does not climb, so only below the
        # waterline) and clear whatever stays dry. (Using the "interior" list alone left a few cells of sea water
        # inside the hold, under stairs and beside the hatches, which flooded the floor.)
        xs = [c[0] for c in cells] or [0]
        zs = [c[2] for c in cells] or [0]
        ys = [c[1] for c in cells] or [0]
        lo = (min(xs) - 1, min(ys) - 1, min(zs) - 1)
        hi = (max(xs) + 1, self.draft - 1, max(zs) + 1)
        sea = set()
        stack = [lo]
        while stack:
            c = stack.pop()
            if c in sea or c in cells or any(c[i] < lo[i] or c[i] > hi[i] for i in range(3)):
                continue
            sea.add(c)
            x, y, z = c
            stack += [(x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)]
        inside = set()
        for x in range(lo[0], hi[0] + 1):
            for y in range(lo[1], hi[1] + 1):
                for z in range(lo[2], hi[2] + 1):
                    if (x, y, z) not in sea and (x, y, z) not in cells:
                        inside.add((x, y, z))
        clear = []
        for (x, y, z) in sorted(inside | {c for c in self.interior if c[1] < self.draft and c not in cells}):
            clear += [x, y, z - zoff]

        # every cell inside the hull: the game pumps any water out of them while she lies at anchor
        dry = []
        for (x, y, z) in sorted(inside | {c for c in self.interior if abs(c[0]) <= self.hb + 1}):
            dry += [x, y, z - zoff]

        def mv(v):
            return [v[0], v[1], v[2] - zoff] + list(v[3:]) if v else None

        m = self.marks
        data = dict(id=self.id, length=self.L, beam=self.B, draft=self.draft, deck=self.deck, top=max(ys), minZ=min(zs) - zoff, maxZ=max(zs) - zoff,
                    halfBeam=self.hb, palette=palette, blocks=out, clear=clear, dry=dry, helm=mv(m["helm"]), wheel=mv(m["wheel"]), cabin=mv(m["cabin"]),
                    cannons=[mv(c) for c in m["cannons"]], gunners=[mv(c) for c in m["gunners"]], deck_spots=[mv(c) for c in m["deck"]],
                    stalls=[mv(c) for c in m["stalls"]], chests=[mv(c) for c in m["chests"]], fire=[mv(c) for c in m["fire"]], gangways=[mv(c) for c in m["gangways"]],
                    groups=groups, masts=[mv([0, self.mast_floor[i], self.mast_z[i]]) for i in range(len(self.mast_z))], prisoners=[mv(c) for c in m["prisoners"]])
        path = os.path.join(ASSETS, "ships", self.id + ".json")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w") as f:
            json.dump(data, f, separators=(",", ":"))
        vis = sum(1 for i in range(4, len(out), 5) if out[i])
        return len(cells), vis, len(m["deck"]), len(m["cannons"])


# ------------------------------------------------------------------ preview
COLORS = [("dark_oak", (66, 43, 21)), ("mangrove", (117, 54, 48)), ("spruce", (114, 84, 48)), ("birch", (196, 178, 122)), ("oak", (162, 130, 78)),
          ("black_wool", (20, 21, 25)), ("red_wool", (160, 39, 34)), ("white_wool", (233, 236, 236)), ("orange_wool", (240, 118, 19)), ("blue_wool", (53, 57, 157)),
          ("lime_wool", (112, 185, 25)), ("yellow_wool", (248, 198, 39)), ("magenta_wool", (189, 68, 179)), ("light_blue_wool", (58, 175, 217)),
          ("black_terracotta", (37, 22, 16)), ("red_terracotta", (143, 61, 46)), ("yellow_terracotta", (186, 133, 35)), ("blue_terracotta", (74, 59, 91)),
          ("white_terracotta", (209, 178, 161)), ("green_terracotta", (76, 83, 42)), ("gold", (246, 208, 61)), ("glass", (170, 210, 230)), ("lantern", (250, 200, 80)),
          ("cannon", (60, 60, 70)), ("wheel", (150, 100, 50)), ("barrel", (130, 96, 56)), ("chest", (160, 110, 40)), ("hay", (200, 170, 40)), ("melon", (110, 150, 40)),
          ("carpet", (150, 40, 40)), ("bed", (160, 50, 50)), ("ladder", (150, 120, 70)), ("chain", (70, 74, 86)), ("iron", (130, 130, 136)), ("book", (130, 90, 50))]


def color_of(st):
    for key, c in COLORS:
        if key in st:
            return c
    return (150, 110, 70)


def iso(ship, path, scale=7, flip=False, cut=None):
    cells = {k: v for k, v in ship.b.items() if cut is None or k[1] <= cut}
    order = sorted(cells, key=lambda c: ((-c[0] if flip else c[0]) + c[2], c[1]))
    xs = [c[0] for c in cells]
    zs = [c[2] for c in cells]
    ys = [c[1] for c in cells]
    W = int((max(zs) - min(zs) + max(xs) - min(xs) + 6) * scale)
    H = int(((max(zs) - min(zs) + max(xs) - min(xs)) * 0.5 + (max(ys) - min(ys)) + 6) * scale)
    img = Image.new("RGB", (W, H), (120, 170, 220))
    d = ImageDraw.Draw(img)
    for (x, y, z) in order:
        c = color_of(cells[(x, y, z)])
        xx = -x if flip else x
        sx = (z - min(zs) - (xx - (min(xs) if not flip else -max(xs)))) * scale + (max(xs) - min(xs) + 2) * scale
        sy = H - 3 * scale - ((y - min(ys)) * scale) - ((z - min(zs)) + (xx - (min(xs) if not flip else -max(xs)))) * scale * 0.5
        top = [(sx, sy - scale), (sx + scale, sy - scale * 0.5), (sx, sy), (sx - scale, sy - scale * 0.5)]
        left = [(sx - scale, sy - scale * 0.5), (sx, sy), (sx, sy + scale), (sx - scale, sy + scale * 0.5)]
        right = [(sx, sy), (sx + scale, sy - scale * 0.5), (sx + scale, sy + scale * 0.5), (sx, sy + scale)]
        d.polygon(top, fill=tuple(min(255, int(v * 1.1)) for v in c))
        d.polygon(left, fill=tuple(int(v * 0.72) for v in c))
        d.polygon(right, fill=tuple(int(v * 0.88) for v in c))
    img.save(path)


def side(ship, path, scale=7, half=False):
    cells = {k: v for k, v in ship.b.items() if not half or k[0] <= 0}
    zs = [c[2] for c in cells]
    ys = [c[1] for c in cells]
    xs = [c[0] for c in cells]
    W, H = (max(zs) - min(zs) + 3) * scale, (max(ys) - min(ys) + 3) * scale
    TW = (max(xs) - min(xs) + 3) * scale
    img = Image.new("RGB", (W + TW, H), (120, 170, 220))
    d = ImageDraw.Draw(img)
    for (x, y, z) in sorted(cells, key=lambda c: c[0]):
        c = color_of(cells[(x, y, z)])
        f = 0.7 + 0.3 * (x - min(xs)) / max(1, max(xs) - min(xs))
        px, py = (z - min(zs) + 1) * scale, H - (y - min(ys) + 2) * scale
        d.rectangle([px, py, px + scale - 1, py + scale - 1], fill=tuple(int(v * f) for v in c))
    wl = H - (ship.draft - min(ys) + 1) * scale
    d.line([0, wl, W, wl], fill=(20, 60, 160))
    for (x, y, z) in sorted(ship.b, key=lambda c: c[1]):
        c = color_of(ship.b[(x, y, z)])
        px, py = W + (x - min(xs) + 1) * scale, (max(zs) - z + 1) * scale * H // (W) if False else (max(zs) - z + 1) * scale
        if py < H:
            d.rectangle([px, py, px + scale - 1, py + scale - 1], fill=c)
    img.save(path)


def plan(ship, y, path, scale=10):
    cells = ship.b
    xs = [c[0] for c in cells]
    zs = [c[2] for c in cells]
    img = Image.new("RGB", ((max(zs) - min(zs) + 3) * scale, (max(xs) - min(xs) + 3) * scale), (120, 170, 220))
    d = ImageDraw.Draw(img)
    for yy in (y - 1, y):
        for (x, cy, z), st in cells.items():
            if cy != yy:
                continue
            c = color_of(st)
            if yy < y:
                c = tuple(int(v * 0.6) for v in c)
            px, py = (z - min(zs) + 1) * scale, (x - min(xs) + 1) * scale
            d.rectangle([px, py, px + scale - 1, py + scale - 1], fill=c)
    img.save(path)


def main():
    for sid, spec in SPECS.items():
        ship = Ship(sid, spec)
        info = ship.export()
        print(sid, "blocks %d visible %d deck spots %d cannons %d" % info, "helm", ship.marks["helm"])
        if PREV:
            side(ship, os.path.join(PREV, "ship_%s.png" % sid), scale=7)
            side(ship, os.path.join(PREV, "half_%s.png" % sid), scale=9, half=True)
            if sid in ("pirate_frigate", "merchant_ship"):
                iso(ship, os.path.join(PREV, "ship_%s_cut.png" % sid), scale=7, cut=ship.deck + 2)
                plan(ship, ship.deck + 1, os.path.join(PREV, "plan_%s_deck.png" % sid))
                plan(ship, (ship.gun or 1) + 1, os.path.join(PREV, "plan_%s_low.png" % sid))


if __name__ == "__main__":
    main()
