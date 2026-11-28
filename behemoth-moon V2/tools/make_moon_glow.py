"""
v2.13.0: the light of Behemoon's materials and caves (Alexandre: "faut que ce soit tout aussi intéressant et beau
au-dessus qu'en dessous").

  * ores: their specks (what differs from the host rock in the kit's textures) are drawn a second time, full-bright
    (forge_data block_light 15), so they can be seen from afar in the dark; the blocks also give light
  * the crescent buds glow violet; the doors, trapdoors and boats of the three woods get glowing inlays
    (jade turquoise, crescentwood violet, charred embers): their windows and lines are lit from within
  * the new cave blocks: coal in the lunar stone, jade and violet moss, glowing vines, crystal spikes (stalagmites and
    stalactites), the Legion's red crystal

Run after tools/apply_assets_kit.py (it calls this at its end).

    python tools/make_moon_glow.py
"""
import json
import os

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "src", "main", "resources", "assets", "behemothmoon")
BLOCK_TEX = os.path.join(ASSETS, "textures", "block")
ITEM_TEX = os.path.join(ASSETS, "textures", "item")
MODELS = os.path.join(ASSETS, "models")
STATES = os.path.join(ASSETS, "blockstates")
MOD = "behemothmoon"
VANILLA = json.load(open(os.path.join(HERE, "data", "vanilla_door_models.json")))
EMISSIVE = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}

WOOD_GLOW = {"jade": ((0.25, 0.95, 0.86), (0.85, 1.0, 0.97)),
             "crescent": ((0.72, 0.48, 1.0), (0.96, 0.9, 1.0)),
             "charred": ((1.0, 0.45, 0.1), (1.0, 0.88, 0.5))}


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def load(path):
    return np.asarray(Image.open(path).convert("RGBA")).astype(np.float64) / 255.0


def save(arr, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray((np.clip(arr, 0, 1) * 255).astype(np.uint8), "RGBA").save(path)


def elements_of(name):
    """The elements of a vanilla model, following its parents."""
    m = VANILLA[name]
    while "elements" not in m and "parent" in m:
        m = VANILLA[m["parent"].split("/")[-1]]
    return json.loads(json.dumps(m["elements"]))


def with_glow(elements, rename):
    """The elements again, on the glow textures, full-bright (an overlay on the same faces: drawn after, it wins)."""
    out = []
    for e in elements:
        g = json.loads(json.dumps(e))
        for face in g["faces"].values():
            face["texture"] = rename.get(face["texture"], face["texture"])
        g["forge_data"] = EMISSIVE
        g["shade"] = False
        out.append(g)
    return elements + out


# ------------------------------------------------------------------ ores

ORES = {"selenite_ore": "lunar_stone", "lunar_silver_ore": "lunar_stone", "sanguinite_ore": "lunar_stone",
        "deep_selenite_ore": "deep_lunar_stone", "deep_lunar_silver_ore": "deep_lunar_stone", "deep_sanguinite_ore": "deep_lunar_stone"}


HELIORITE_KIT = os.path.join(HERE, "art_kit_heliorite", "ressources", "assets", "behemothmoon")


def behemoth_ore(host, seed):
    """v2.14.0: shards of the Behemoth in the lunar stone - magenta crystal splinters, as the shards that fall from the
    sky after the red moon (item/behemoth_shard)."""
    a = load(os.path.join(BLOCK_TEX, host + ".png")).copy()
    pal = [hexc("#6d0d3f"), hexc("#c81f69"), hexc("#ff5fae"), hexc("#ffe3f2")]
    r = np.random.default_rng(seed)
    for cx, cy in ((3, 3), (11, 3), (7, 8), (12, 11), (3, 12)):
        cx, cy = cx + int(r.integers(-1, 2)), cy + int(r.integers(-1, 2))
        length = int(r.integers(2, 4))
        d = 1 if r.random() < 0.5 else -1
        for k in range(length):
            x, y = cx + k * d, cy - k
            if 0 <= x < 16 and 0 <= y < 16:
                a[y, x, :3] = pal[min(3, 1 + k)] if k else pal[1]
            if 0 <= x < 16 and 0 <= y + 1 < 16:
                a[y + 1, x, :3] = pal[0]
    return a


def ore_glow():
    # the Behemoth's shards, and the heliorite (kit Héliorite: its block and ore textures)
    save(behemoth_ore("lunar_stone", 41), os.path.join(BLOCK_TEX, "behemoth_ore.png"))
    save(behemoth_ore("deep_lunar_stone", 42), os.path.join(BLOCK_TEX, "deep_behemoth_ore.png"))
    for name in ("deep_heliorite_ore", "heliorite_block"):
        Image.open(os.path.join(HELIORITE_KIT, "textures", "block", name + ".png")).save(os.path.join(BLOCK_TEX, name + ".png"))
    write(os.path.join(MODELS, "block", "heliorite_block.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/heliorite_block"}})
    for name in ("behemoth_ore", "deep_behemoth_ore", "deep_heliorite_ore", "heliorite_block"):
        write(os.path.join(STATES, name + ".json"), {"variants": {"": {"model": f"{MOD}:block/{name}"}}})
        write(os.path.join(MODELS, "item", name + ".json"), {"parent": f"{MOD}:block/{name}"})
    for ore, host in list(ORES.items()) + [("behemoth_ore", "lunar_stone"), ("deep_behemoth_ore", "deep_lunar_stone"), ("deep_heliorite_ore", None)]:
        a = load(os.path.join(BLOCK_TEX, ore + ".png"))
        if host is None:   # heliorite: its gold veins
            mask = (a[..., 0] > 0.55) & (a[..., 0] - a[..., 2] > 0.22)
        else:
            b = load(os.path.join(BLOCK_TEX, host + ".png"))
            mask = np.abs(a[..., :3] - b[..., :3]).max(axis=2) > 0.12
        g = np.zeros_like(a)
        g[mask, :3] = np.clip(a[mask, :3] * 1.25, 0, 1)
        g[mask, 3] = 1.0
        save(g, os.path.join(BLOCK_TEX, ore + "_glow.png"))
        tex = {"particle": f"{MOD}:block/{ore}", "all": f"{MOD}:block/{ore}", "glow": f"{MOD}:block/{ore}_glow"}
        cube = {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#all", "cullface": d}
                                                                 for d in ("down", "up", "north", "south", "west", "east")}}
        write(os.path.join(MODELS, "block", ore + ".json"),
              {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tex,
               "elements": with_glow([cube], {"#all": "#glow"})})


def bud_glow():
    """The crescent buds: the cross drawn full-bright."""
    els = elements_of("cross")
    for e in els:
        e["forge_data"] = EMISSIVE
    write(os.path.join(MODELS, "block", "crescent_bud.json"),
          {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
           "textures": {"particle": f"{MOD}:block/crescent_bud", "cross": f"{MOD}:block/crescent_bud"}, "elements": els})


# ------------------------------------------------------------------ doors and trapdoors

def motif(tex, wood):
    """The lit parts of a door or trapdoor texture: its windows (darker than the wood) and its inlaid lines (lighter,
    or orange in the charred wood), inside the frame."""
    a = load(tex)
    rgb = a[..., :3]
    lum = rgb.mean(axis=2)
    inner = np.zeros(lum.shape, dtype=bool)
    inner[2:14, 2:14] = True
    ref = np.median(lum[inner & (a[..., 3] > 0.5)])
    dark = (lum < ref - 0.12) & inner & (a[..., 3] > 0.5)
    light = (lum > ref + 0.10) & inner & (a[..., 3] > 0.5)
    if wood == "charred":
        orange = (rgb[..., 0] > rgb[..., 2] + 0.2) & (rgb[..., 0] > 0.35)
        light |= orange & inner
        dark &= ~light
    base, hot = WOOD_GLOW[wood]
    g = np.zeros_like(a)
    g[dark, :3] = np.array(base) * (0.75 if wood != "charred" else 0.55)
    g[dark, 3] = 1.0
    g[light, :3] = hot
    g[light, 3] = 1.0
    return g


def doors():
    for wood in WOOD_GLOW:
        for part in ("top", "bottom"):
            save(motif(os.path.join(BLOCK_TEX, f"{wood}_door_{part}.png"), wood), os.path.join(BLOCK_TEX, f"{wood}_door_{part}_glow.png"))
        save(motif(os.path.join(BLOCK_TEX, f"{wood}_trapdoor.png"), wood), os.path.join(BLOCK_TEX, f"{wood}_trapdoor_glow.png"))
        for half in ("top", "bottom"):
            for hinge in ("left", "right"):
                for opened in ("", "_open"):
                    van = f"door_{half}_{hinge}{opened}"
                    write(os.path.join(MODELS, "block", f"{wood}_{van}.json"), {
                        "parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
                        "textures": {"particle": f"{MOD}:block/{wood}_door_{half}", "bottom": f"{MOD}:block/{wood}_door_bottom",
                                     "top": f"{MOD}:block/{wood}_door_top", "bottom_glow": f"{MOD}:block/{wood}_door_bottom_glow",
                                     "top_glow": f"{MOD}:block/{wood}_door_top_glow"},
                        "elements": with_glow(elements_of(van), {"#bottom": "#bottom_glow", "#top": "#top_glow"})})
        for kind in ("bottom", "top", "open"):
            van = f"template_trapdoor_{kind}"
            write(os.path.join(MODELS, "block", f"{wood}_trapdoor_{kind}.json"), {
                "parent": "minecraft:block/thin_block", "render_type": "minecraft:cutout",
                "textures": {"particle": f"{MOD}:block/{wood}_trapdoor", "texture": f"{MOD}:block/{wood}_trapdoor",
                             "glow": f"{MOD}:block/{wood}_trapdoor_glow"},
                "elements": with_glow(elements_of(van), {"#texture": "#glow"})})


# ------------------------------------------------------------------ boats: a glowing line along the gunwales

def face_rect(uv, size, face):
    u, v = uv
    w, h, d = size
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}[face]


def boats():
    kit = os.path.join(HERE, "art_kit2", "modeles", "bateaux")
    for wood in WOOD_GLOW:
        base, hot = WOOD_GLOW[wood]
        for chest in (False, True):
            name = f"{wood}_chest_boat" if chest else f"{wood}_boat"
            data = json.load(open(os.path.join(kit, name + ".cubes.json")))
            tex = load(os.path.join(ASSETS, "textures", "entity", "boats_3d", name + ".png"))
            g = np.zeros_like(tex)
            for part in data["parts"]:
                for c in part["cubes"]:
                    (x, y, z), (w, h, d) = c["origin"], c["size"]
                    w, h, d = int(round(w)), int(round(h)), int(round(d))
                    faces = []
                    if w <= 2 and d >= 12 and abs(x + w / 2) >= 6:       # side walls: their outer face
                        faces.append("left" if x > 0 else "right")
                    if d <= 2 and w >= 8 and abs(z + d / 2) >= 9:        # bow and stern
                        faces.append("front" if z < 0 else "back")
                    if part["name"] == "chest_lid" and w <= 2:           # the lock
                        faces.append("front")
                    for f in faces:
                        fx, fy, fw, fh = face_rect(c["uv"], (w, h, d), f)
                        if fw <= 0 or fh <= 0:
                            continue
                        row = fy + (1 if fh > 2 else 0)
                        for xx in range(int(fx), int(fx + fw)):
                            if 0 <= row < g.shape[0] and 0 <= xx < g.shape[1] and tex[row, xx, 3] > 0:
                                k = (xx - fx) % 4
                                col = hot if k == 0 else base
                                g[row, xx, :3] = col
                                g[row, xx, 3] = 1.0
                        if part["name"] == "chest_lid":
                            g[int(fy):int(fy + fh), int(fx):int(fx + fw), :3] = hot
                            g[int(fy):int(fy + fh), int(fx):int(fx + fw), 3] = 1.0
            save(g, os.path.join(ASSETS, "textures", "entity", "boats_3d", name + "_glow.png"))


# ------------------------------------------------------------------ cave blocks

RNG = np.random.default_rng(2130)


def noise(h=16, w=16, cell=4.0, seed=0):
    r = np.random.default_rng(seed)
    gh, gw = int(h / cell) + 3, int(w / cell) + 3
    grid = r.random((gh, gw))
    ys, xs = np.arange(h) / cell, np.arange(w) / cell
    y0, x0 = np.floor(ys).astype(int), np.floor(xs).astype(int)
    fy, fx = ys - y0, xs - x0
    fy, fx = fy * fy * (3 - 2 * fy), fx * fx * (3 - 2 * fx)
    a, b = grid[np.ix_(y0, x0)], grid[np.ix_(y0, x0 + 1)]
    c, d = grid[np.ix_(y0 + 1, x0)], grid[np.ix_(y0 + 1, x0 + 1)]
    top = a + (b - a) * fx[None, :]
    bot = c + (d - c) * fx[None, :]
    # tile it: blend with its own shifted copy
    n = top + (bot - top) * fy[:, None]
    return (n + np.roll(n, 8, axis=0) + np.roll(n, 8, axis=1) + np.roll(np.roll(n, 8, 0), 8, 1)) / 4


def ramp(t, cols):
    cols = [np.array(c) for c in cols]
    t = np.clip(t, 0, 0.999) * (len(cols) - 1)
    i = np.floor(t).astype(int)
    f = (t - i)[..., None]
    lo = np.stack([cols[k] for k in range(len(cols))])[i]
    hi = np.stack([cols[min(k + 1, len(cols) - 1)] for k in range(len(cols))])[i]
    return lo * (1 - f) + hi * f


def hexc(h):
    return [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]


def opaque(rgb):
    out = np.ones((rgb.shape[0], rgb.shape[1], 4))
    out[..., :3] = rgb
    return out


def moss(cols, seed, specks):
    n = noise(seed=seed) * 0.7 + noise(cell=2.0, seed=seed + 1) * 0.3
    rgb = ramp(n, [hexc(c) for c in cols])
    r = np.random.default_rng(seed)
    for _ in range(9):
        x, y = r.integers(0, 16, 2)
        rgb[y, x] = hexc(specks)
    for _ in range(14):
        x, y = r.integers(0, 16, 2)
        rgb[y, x] *= 0.78
    return opaque(rgb)


def coal(host, seed):
    a = load(os.path.join(BLOCK_TEX, host + ".png")).copy()
    r = np.random.default_rng(seed)
    for cx, cy in ((3, 3), (11, 4), (6, 9), (12, 12), (2, 13)):
        cx, cy = cx + r.integers(-1, 2), cy + r.integers(-1, 2)
        pts = [(cx, cy), (cx + 1, cy), (cx, cy + 1), (cx + 1, cy + 1), (cx + 2, cy + 1), (cx - 1, cy)]
        for k, (x, y) in enumerate(pts[: 3 + r.integers(0, 4)]):
            if 0 <= x < 16 and 0 <= y < 16:
                a[y, x, :3] = (0.09, 0.08, 0.09) if k else (0.30, 0.29, 0.31)
    return a


def vine(stem, leaf, bud, tip):
    a = np.zeros((16, 16, 4))
    xs = [7, 7, 8, 8, 8, 7, 7, 7, 8, 8, 8, 7, 7, 7, 8, 8]
    for y, x in enumerate(xs):
        a[y, x, :3], a[y, x, 3] = hexc(stem), 1
    for y in range(1, 16, 4):
        for dx, dy in ((-1, 0), (-2, 1), (1, 2), (2, 3)):
            x = xs[y] + dx
            yy = min(15, y + dy)
            a[yy, x, :3], a[yy, x, 3] = hexc(leaf), 1
    if tip:
        a[11:16] = 0
        for y in range(11, 13):
            a[y, 7, :3], a[y, 7, 3] = hexc(stem), 1
        for (x, y) in ((6, 13), (7, 13), (8, 13), (6, 14), (7, 14), (8, 14), (7, 15), (7, 12)):
            a[y, x, :3], a[y, x, 3] = hexc(bud), 1
        a[13, 6, :3] = [min(1, c * 1.3) for c in hexc(bud)]
    return a


def crystal_side(cols, seed, veins):
    """A faceted crystal: vertical facets, lighter towards the top, a few bright veins."""
    r = np.random.default_rng(seed)
    facet = np.repeat(np.array([0.2, 0.35, 0.55, 0.75, 0.9, 0.7, 0.5, 0.4, 0.6, 0.8, 0.95, 0.75, 0.55, 0.35, 0.25, 0.15])[None, :], 16, axis=0)
    v = (1 - np.arange(16) / 15)[:, None] * 0.25
    t = np.clip(facet * 0.75 + v + (r.random((16, 16)) - 0.5) * 0.08, 0, 1)
    rgb = ramp(t, [hexc(c) for c in cols])
    for _ in range(3):
        x, y = r.integers(1, 15), r.integers(0, 10)
        for k in range(r.integers(3, 6)):
            if 0 <= y + k < 16:
                rgb[y + k, x] = hexc(veins)
    return opaque(rgb)


def cluster(cols):
    """Three shards pointing up, for a cross model."""
    a = np.zeros((16, 16, 4))
    for (cx, top, half) in ((7.5, 1, 2.6), (3.5, 6, 1.8), (11.5, 5, 2.0)):
        for y in range(top, 16):
            w = half * min(1.0, (y - top + 1) / 4.0)
            for x in range(16):
                dx = x + 0.5 - cx
                if abs(dx) <= w:
                    t = 0.35 + 0.5 * (1 - (y - top) / (16 - top)) + (0.25 if dx < 0 else -0.05)
                    a[y, x, :3] = ramp(np.array([[t]]), [hexc(c) for c in cols])[0, 0]
                    a[y, x, 3] = 1
    return a


CAVE_COLS = {
    "jade": ["#0e3b33", "#1f6f5c", "#3fae8c", "#7fe8c4", "#d8fff0"],
    "crescent": ["#24113e", "#4a2a7a", "#7f52c2", "#b98cf2", "#f1e2ff"],
    "scarlet": ["#2a0508", "#601018", "#a3202a", "#e2503e", "#ffc49a"],
}


def spike_models(name):
    """Thickness models (box shaped, pointing up; the blockstate turns them for stalactites), full-bright."""
    widths = {"base": 12, "middle": 10, "frustum": 8}
    tex = f"{MOD}:block/{name}"

    def box(x0, y0, x1, y1):
        f = {d: {"uv": [x0, 16 - y1, x1, 16 - y0], "texture": "#side"} for d in ("north", "south", "west", "east")}
        f["up"] = {"uv": [x0, x0, x1, x1], "texture": "#top"}
        f["down"] = {"uv": [x0, x0, x1, x1], "texture": "#top"}
        return {"from": [x0, y0, x0], "to": [x1, y1, x1], "faces": f, "forge_data": {"block_light": 11, "sky_light": 11, "ambient_occlusion": False}}

    for thick, w in widths.items():
        x0 = (16 - w) / 2
        write(os.path.join(MODELS, "block", f"{name}_{thick}.json"), {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
            "textures": {"particle": tex, "side": tex, "top": tex + "_top"}, "elements": [box(x0, 0, 16 - x0, 16)]})
    write(os.path.join(MODELS, "block", f"{name}_tip.json"), {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
        "textures": {"particle": tex, "side": tex, "top": tex + "_top"},
        "elements": [box(5, 0, 11, 6), box(6, 6, 10, 10), box(7, 10, 9, 13), box(7.5, 13, 8.5, 15)]})
    variants = {}
    for d in ("up", "down"):
        for thick in ("tip_merge", "tip", "frustum", "middle", "base"):
            model = f"{MOD}:block/{name}_{'tip' if thick.startswith('tip') else thick}"
            v = {"model": model}
            if d == "down":
                v["x"] = 180
            variants[f"thickness={thick},vertical_direction={d}"] = v
    write(os.path.join(STATES, name + ".json"), {"variants": variants})
    write(os.path.join(MODELS, "item", name + ".json"), {"parent": f"{MOD}:block/{name}_tip"})


def vine_models(name):
    for tip in (False, True):
        model = name + ("_tip" if tip else "")
        els = elements_of("cross")
        if tip:
            for e in els:
                e["forge_data"] = EMISSIVE
        write(os.path.join(MODELS, "block", model + ".json"), {
            "parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
            "textures": {"particle": f"{MOD}:block/{model}", "cross": f"{MOD}:block/{model}"}, "elements": els})
    write(os.path.join(STATES, name + ".json"), {"variants": {
        "tip=false": {"model": f"{MOD}:block/{name}"}, "tip=true": {"model": f"{MOD}:block/{name}_tip"}}})
    write(os.path.join(MODELS, "item", name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/{name}_tip"}})


def cube_block(name, render=None):
    m = {"parent": "minecraft:block/cube_all", "textures": {"all": f"{MOD}:block/{name}"}}
    if render:
        m["render_type"] = render
    write(os.path.join(MODELS, "block", name + ".json"), m)
    write(os.path.join(STATES, name + ".json"), {"variants": {"": {"model": f"{MOD}:block/{name}"}}})
    write(os.path.join(MODELS, "item", name + ".json"), {"parent": f"{MOD}:block/{name}"})


def caves():
    save(coal("lunar_stone", 1), os.path.join(BLOCK_TEX, "lunar_coal_ore.png"))
    save(coal("deep_lunar_stone", 2), os.path.join(BLOCK_TEX, "deep_lunar_coal_ore.png"))
    cube_block("lunar_coal_ore")
    cube_block("deep_lunar_coal_ore")
    save(moss(["#123b30", "#1f6650", "#2e8f6c", "#4fc095", "#88e6bf"], 11, "#bafff0"), os.path.join(BLOCK_TEX, "jade_moss.png"))
    save(moss(["#2a1542", "#46276e", "#663a9c", "#8b5cc8", "#b48aee"], 12, "#efd9ff"), os.path.join(BLOCK_TEX, "crescent_moss.png"))
    cube_block("jade_moss")
    cube_block("crescent_moss")
    save(vine("#1c5a48", "#3fae8c", "#7ff7e0", False), os.path.join(BLOCK_TEX, "jade_vines.png"))
    save(vine("#1c5a48", "#3fae8c", "#7ff7e0", True), os.path.join(BLOCK_TEX, "jade_vines_tip.png"))
    save(vine("#3b2160", "#7f52c2", "#e2c6ff", False), os.path.join(BLOCK_TEX, "violet_vines.png"))
    save(vine("#3b2160", "#7f52c2", "#e2c6ff", True), os.path.join(BLOCK_TEX, "violet_vines_tip.png"))
    vine_models("jade_vines")
    vine_models("violet_vines")
    for name, cols, veins, seed in (("jade_spike", CAVE_COLS["jade"], "#e8fff6", 21), ("crescent_spike", CAVE_COLS["crescent"], "#ffffff", 22),
                                    ("scarlet_spike", CAVE_COLS["scarlet"], "#ffe08a", 23)):
        save(crystal_side(cols, seed, veins), os.path.join(BLOCK_TEX, name + ".png"))
        top = crystal_side(cols, seed + 100, veins)
        top[..., :3] *= 1.08
        save(top, os.path.join(BLOCK_TEX, name + "_top.png"))
        spike_models(name)
    save(crystal_side(CAVE_COLS["scarlet"], 31, "#ffd27a"), os.path.join(BLOCK_TEX, "scarlet_crystal_block.png"))
    cube_block("scarlet_crystal_block")
    save(cluster(CAVE_COLS["scarlet"]), os.path.join(BLOCK_TEX, "scarlet_crystal.png"))
    els = elements_of("cross")
    for e in els:
        e["forge_data"] = EMISSIVE
    write(os.path.join(MODELS, "block", "scarlet_crystal.json"), {
        "parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
        "textures": {"particle": f"{MOD}:block/scarlet_crystal", "cross": f"{MOD}:block/scarlet_crystal"}, "elements": els})
    rot = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}
    write(os.path.join(STATES, "scarlet_crystal.json"), {"variants": {
        f"facing={f},waterlogged={w}": dict({"model": f"{MOD}:block/scarlet_crystal"}, **r) for f, r in rot.items() for w in ("true", "false")}})
    write(os.path.join(MODELS, "item", "scarlet_crystal.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/scarlet_crystal"}})


def main():
    ore_glow()
    bud_glow()
    doors()
    boats()
    caves()
    print("moon glow: ores, buds, doors, trapdoors, boats and cave blocks written")


if __name__ == "__main__":
    main()
