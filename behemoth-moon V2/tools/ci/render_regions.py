"""Top-down map of generated Behemoon chunks from .mca files: surface block colour, shaded by height."""
import glob, io, math, os, struct, sys, zlib
import numpy as np
import nbtlib
from PIL import Image

COL = {
 "selenian_grass_block": (80, 200, 150), "selenian_soil": (100, 95, 110), "pale_sand": (238, 242, 240),
 "scorched_rock": (45, 36, 38), "scarlet_ash": (100, 70, 62), "regolith": (150, 138, 172), "lunar_stone": (150, 158, 176),
 "water": (40, 200, 190), "lava": (255, 110, 20), "jade_leaves": (40, 150, 110), "jade_log": (60, 100, 90),
 "crescent_leaves": (150, 100, 230), "crescent_log": (60, 45, 90), "charred_log": (20, 18, 18),
 "selenian_grass": (90, 215, 160), "jade_fern": (70, 190, 120), "moonbloom": (60, 230, 210), "starpetal": (230, 235, 255),
 "violet_tuft": (140, 110, 210), "ember_shrub": (60, 30, 25), "lunar_bedrock": (30, 34, 54),
}
WATER_BY_BIOME = None

def heights(longs, n=256, bits=9):
    per = 64 // bits
    out = []
    for l in longs:
        v = int(l) & ((1 << 64) - 1)
        for k in range(per):
            out.append((v >> (k * bits)) & ((1 << bits) - 1))
            if len(out) == n:
                return out
    return out

def block_at(sections, x, y, z):
    sy = y >> 4
    s = sections.get(sy)
    if s is None:
        return "air"
    pal, data = s
    if data is None:
        return pal[0]
    bits = max(4, math.ceil(math.log2(len(pal))))
    per = 64 // bits
    idx = ((y & 15) * 256) + z * 16 + x
    v = int(data[idx // per]) & ((1 << 64) - 1)
    return pal[(v >> ((idx % per) * bits)) & ((1 << bits) - 1)]

def chunks(path):
    with open(path, "rb") as f:
        buf = f.read()
    for i in range(1024):
        off = struct.unpack(">I", b"\0" + buf[i * 4:i * 4 + 3])[0]
        if off == 0:
            continue
        o = off * 4096
        length = struct.unpack(">I", buf[o:o + 4])[0]
        comp = buf[o + 4]
        raw = zlib.decompress(buf[o + 5:o + 4 + length]) if comp == 2 else None
        if raw is None:
            continue
        yield nbtlib.File.parse(io.BytesIO(raw))

WATCHED = ("selenian_seagrass", "opal_coral", "lumen_frond", "moon_pearls", "jade_blossom_leaves", "moon_lantern", "moon_violet", "crescent_kelp", "regolith_coral", "star_anemone", "ember_bloom", "scarlet_magma", "crescent_leaves", "crescent_crystal", "lumen_crystal", "lunar_vent", "moon_lily", "pale_sand",
           "deep_lunar_stone", "selenite_ore", "deep_selenite_ore", "lunar_silver_ore", "deep_lunar_silver_ore", "sanguinite_ore",
           "deep_sanguinite_ore", "behemoth_ore", "deep_behemoth_ore", "deep_heliorite_ore", "lunar_coal_ore", "jade_spike", "selenite_lichen", "crescent_geode", "crescent_bud", "ember_vein")
WATCHED_COUNT = {}


def count_watched(pal, data):
    """How many blocks of the watched kinds are in a section (all 4096 of them, not only the surface)."""
    wanted = [i for i, name in enumerate(pal) if name in WATCHED]
    if not wanted:
        return
    if data is None:
        WATCHED_COUNT[pal[0]] = WATCHED_COUNT.get(pal[0], 0) + 4096
        return
    bits = max(4, math.ceil(math.log2(len(pal))))
    per = 64 // bits
    mask = (1 << bits) - 1
    hist = {}
    for idx in range(4096):
        v = int(data[idx // per]) & ((1 << 64) - 1)
        k = (v >> ((idx % per) * bits)) & mask
        hist[k] = hist.get(k, 0) + 1
    for i in wanted:
        if i in hist:
            WATCHED_COUNT[pal[i]] = WATCHED_COUNT.get(pal[i], 0) + hist[i]


def main(folder, out):
    data = {}
    for path in glob.glob(os.path.join(folder, "*.mca")):
        for c in chunks(path):
            if str(c.get("Status", "")) not in ("minecraft:full", "full"):
                continue
            cx, cz = int(c["xPos"]), int(c["zPos"])
            secs = {}
            for s in c["sections"]:
                bs = s.get("block_states")
                if bs is None:
                    continue
                pal = [str(p["Name"]).split(":")[1] for p in bs["palette"]]
                secs[int(s["Y"])] = (pal, bs.get("data"))
                count_watched(pal, bs.get("data"))
            hm = heights(c["Heightmaps"]["WORLD_SURFACE"])
            data[(cx, cz)] = (secs, hm)
    print("watched blocks (whole chunks):", WATCHED_COUNT)
    if not data:
        print("no chunks"); return
    # one map per group of neighbouring chunks
    left = set(data)
    groups = []
    while left:
        seed = left.pop()
        group, todo = {seed}, [seed]
        while todo:
            cx, cz = todo.pop()
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    k = (cx + dx, cz + dz)
                    if k in left:
                        left.remove(k); group.add(k); todo.append(k)
        groups.append(group)
    for i, group in enumerate(sorted(groups, key=len, reverse=True)):
        if len(group) >= 16:
            render({k: data[k] for k in group}, out.replace(".png", f"_{i}.png"))


def render(data, out):
    xs = [k[0] for k in data]; zs = [k[1] for k in data]
    x0, z0 = min(xs), min(zs)
    W, H = (max(xs) - x0 + 1) * 16, (max(zs) - z0 + 1) * 16
    img = np.zeros((H, W, 3)); hgt = np.full((H, W), np.nan)
    unknown = {}
    for (cx, cz), (secs, hm) in data.items():
        for z in range(16):
            for x in range(16):
                top = hm[z * 16 + x] - 64 - 1
                name = block_at(secs, x, top, z)
                c = COL.get(name)
                if c is None:
                    unknown[name] = unknown.get(name, 0) + 1
                    c = (255, 0, 255)
                img[(cz - z0) * 16 + z, (cx - x0) * 16 + x] = c
                hgt[(cz - z0) * 16 + z, (cx - x0) * 16 + x] = top
    shade = np.zeros_like(hgt); shade[1:, :] = np.nan_to_num(hgt[1:, :] - hgt[:-1, :])
    img = img * np.clip(1 + shade[..., None] * 0.08, 0.6, 1.3)
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8)).save(out)
    print("map", W, H, "origin", x0 * 16, z0 * 16, "height range", np.nanmin(hgt), np.nanmax(hgt), "unknown", unknown)
    # height histogram
    vals = hgt[~np.isnan(hgt)]
    print("height pct 5/25/50/75/95:", np.percentile(vals, [5, 25, 50, 75, 95]))

if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
