"""v2.35.0 - Varkhûn's skin repainted (Alexandre, 21/12: "sa texture si tu juges qu'elle fait trop IA slop... ses yeux, il
a littéralement une bande noire dessus"). The delivered skin gave every cube the same stretched swatch with random red
cracks. Here every face of the 983 cubes has its own texels at one density, painted from where it stands on the body:
rows of scales running toward the tail, ash on the back, soot toward the claws, belly plates, horns and claws in rings,
membranes with veins; and the ember glow only where it makes sense - the furnace of the chest and throat showing between
the plates, the mouth, the eyes. Occlusion is cast by rays against the body's own boxes.

    python3 tools/varkhun/skin.py [preview only: --preview]
"""
import json, os, sys, copy
import numpy as np
from PIL import Image
from geo import *

SRC = os.path.join(HERE, "source")
D = 0.62            # texels per model pixel
TW, TH = 2048, 1024


def eyes(doc):
    """The eye fills its socket: the black slab behind it showed all around as a band."""
    g = doc["minecraft:geometry"][0]
    B = {b["name"]: b for b in g["bones"]}

    def grow(c, sx, sy, dz=0.0):
        x, y, z = c["size"]
        c["origin"] = [c["origin"][0] - (sx - x) / 2, c["origin"][1] - (sy - y) / 2, c["origin"][2] - dz]
        c["size"] = [sx, sy, z]
    for n in ("eyem1", "eye1"):
        grow(B[n]["cubes"][0], 28.4, 10.6, 0.5)
        grow(B[n]["cubes"][1], 1.9, 9.4, 0.55)
        # the slit slides back toward the middle of the eye (it sat against its front corner)
        c, p = B[n]["cubes"][1], B[n]["cubes"][0]
        s = 1 if n == "eyem1" else -1
        R = rzyx(np.radians(-p["rotation"][0]), np.radians(-p["rotation"][1]), np.radians(p["rotation"][2]))
        d = R @ np.array([-s * 2.3, 0, 0])            # along the eye, in the baked space (x mirrored)
        c["rotation"] = list(p["rotation"])
        ctr = np.array(p["pivot"], float) + np.array([-d[0], d[1], d[2]]) + (lambda v: np.array([-v[0], v[1], v[2]]))(R @ np.array([0, 0, -1.6]))
        c["pivot"] = ctr.tolist(); c["origin"] = (ctr - np.array(c["size"]) / 2).tolist()
    return doc


RAMP = {   # dark -> light
    "scale": ["#0d0a0e", "#17131a", "#211b22", "#2d252b", "#3b3135", "#4c3f40", "#60504c", "#77655c"],
    "plate": ["#0a090d", "#131219", "#1d1b24", "#292631", "#37333e", "#48434d", "#5d565d", "#776e70"],
    "belly": ["#1c0b0a", "#2e1210", "#431b15", "#5a271c", "#733525", "#8c4731", "#a35c40", "#b87553"],
    "horn": ["#14100f", "#221c19", "#342b26", "#4a3e36", "#64554a", "#83715f", "#a3907a", "#c2b096"],
    "bone": ["#2c211a", "#4b3a2c", "#6e5843", "#92795c", "#b1987a", "#cbb596", "#dfcdb1", "#eee2cb"],
    "flesh": ["#12040a", "#23070d", "#380b10", "#4f1013", "#681717", "#7f211b", "#962e21", "#ab3f2a"],
    "wing": ["#1a0509", "#2b080d", "#3f0c11", "#551115", "#6d1819", "#86231e", "#9f3323", "#b74a2c"],
    "void": ["#050305", "#080508", "#0c070a", "#12090c", "#190c0e", "#220f10", "#2d1312", "#3a1815"],
}
RAMP = {k: np.array([[int(h[i:i + 2], 16) for i in (1, 3, 5)] for h in v], float) for k, v in RAMP.items()}
HEAT = np.array([[0, 0, 0], [70, 6, 4], [150, 18, 6], [222, 52, 10], [255, 116, 24], [255, 184, 66], [255, 236, 158]], float)
ROWS = {0: "scale", 1: "plate", 2: "plate", 3: "scale", 4: "belly", 5: "plate", 6: "horn", 7: "bone", 8: "lava", 9: "gold", 10: "lava", 11: "void", 12: "eye", 13: "lava", 14: "wing", 15: "wing", 16: "wing"}
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0 - 0.47


def hsh(*a):
    h = np.zeros(np.broadcast(*a).shape, np.int64)
    for k, x in enumerate(a):
        h = (h ^ (np.asarray(x, np.int64) * [374761393, 668265263, 2147483647, 1274126177][k])) * 1103515245 & 0x7FFFFFFF
        h ^= h >> 13
    return (h & 0xFFFF) / 65535.0


def noise(p, s):
    """Value noise of 3D points, cells of s px."""
    q = p / s; i = np.floor(q).astype(int); f = q - i; f = f * f * (3 - 2 * f)
    o = 0
    for a in (0, 1):
        for b in (0, 1):
            for c in (0, 1):
                w = (f[:, 0] if a else 1 - f[:, 0]) * (f[:, 1] if b else 1 - f[:, 1]) * (f[:, 2] if c else 1 - f[:, 2])
                o = o + w * hsh(i[:, 0] + a, i[:, 1] + b, i[:, 2] + c)
    return o


def ramp(tab, v, dither):
    n = len(tab) - 1
    x = np.clip(v, 0, 1) * n
    return tab[np.clip(np.round(x + dither * 0.75).astype(int), 0, n)]


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def main():
    doc = eyes(json.load(open(os.path.join(SRC, "varkhun.geo.json"))))
    tmp = "/tmp/varkhun_src.geo.json"
    json.dump(doc, open(tmp, "w"))
    G = Geo(tmp)
    # --- the boxes and their neighbours, for the rays
    m = len(G.box)
    B = np.zeros((m, 15), np.float32)
    for i, (c, h, R, bi, _) in enumerate(G.box):
        B[i, :3] = c; B[i, 3:6] = h; B[i, 6:] = R.T.reshape(-1)
    rad = np.linalg.norm(B[:, 3:6], axis=1)
    REACH = 26.0
    dist = np.linalg.norm(B[:, None, :3] - B[None, :, :3], axis=2) - rad[:, None] - rad[None]
    bone = np.array([b[3] for b in G.box])
    near = [np.array([k for k in np.nonzero(dist[i] < REACH)[0] if k != i], np.int32) for i in range(m)]
    same = [np.array([k for k in n if bone[k] == bone[i]], np.int32) for i, n in enumerate(near)]

    def pack(l):
        mx = max(len(x) for x in l); a = np.zeros((m, mx), np.int32)
        for i, x in enumerate(l):
            a[i, :len(x)] = x
        return a, np.array([len(x) for x in l], np.int32), mx
    f = lambda x: x.ctypes.data_as(ctypes.c_void_p)

    def rays(P, own, l, n):
        a, c, mx = pack(l)
        P = np.ascontiguousarray(P, np.float32); own = np.ascontiguousarray(own, np.int32)
        o = np.zeros(len(P), np.float32); ins = np.zeros(len(P), np.float32)
        LIB.occlude(len(P), f(P), f(own), m, f(B), f(a), f(c), mx, n, ctypes.c_float(REACH), f(o), f(ins))
        return o, ins
    # --- texel grids of every face
    F = []
    for k in range(len(G.quad)):
        q = G.quad[k]
        w = max(1, int(round(np.linalg.norm(q[0] - q[1]) * D))); h = max(1, int(round(np.linalg.norm(q[2] - q[1]) * D)))
        i, j = np.meshgrid(np.arange(w), np.arange(h))
        fu, fv = (i.ravel() + 0.5) / w, (j.ravel() + 0.5) / h
        P = q[1] + fu[:, None] * (q[0] - q[1]) + fv[:, None] * (q[2] - q[1])
        F.append((w, h, i.ravel(), j.ravel(), P))
    allP = np.concatenate([x[4] for x in F]); own = np.concatenate([np.full(len(x[4]), G.qc[k]) for k, x in enumerate(F)])
    N = np.concatenate([np.repeat(G.nrm[k][None], len(x[4]), 0) for k, x in enumerate(F)])
    PN = np.concatenate([allP, N], 1)
    _, hid = rays(PN, own, same, 0)
    occ, _ = rays(PN, own, near, 40)
    gap, _ = rays(PN, own, same, 40)      # the glow shows between a part's own plates only (not in the armpits)
    at = np.cumsum([0] + [len(x[4]) for x in F])
    keep = [hid[at[k]:at[k + 1]].mean() < 0.985 for k in range(len(F))]
    area = sum(F[k][0] * F[k][1] for k in range(len(F)) if keep[k])
    print("faces kept", sum(keep), "of", len(F), "texels", area, "fill %.2f" % (area / TW / TH))
    # --- shelves
    order = sorted([k for k in range(len(F)) if keep[k]], key=lambda k: (-F[k][1], -F[k][0]))
    pos = {}; x = y = sh = 0
    for k in order:
        w, h = F[k][0], F[k][1]
        if x + w > TW:
            x = 0; y += sh; sh = 0
        if sh == 0:
            sh = h
        pos[k] = (x, y); x += w
    assert y + sh <= TH, (y + sh)
    img = np.zeros((TH, TW, 4), np.uint8); glow = np.zeros((TH, TW, 4), np.uint8)
    chest = np.array([0, 92, -78.0])
    for k in order:
        w, h, i, j, P = F[k]
        n = G.nrm[k]; bi = G.qb[k]; name = G.names[bi]; cube = G.box[G.qc[k]][4]; size = np.array(cube["size"])
        row = int(cube["uv"]["north"]["uv"][1] // 28); mat = ROWS.get(row, "scale")
        ao = occ[at[k]:at[k + 1]]; dth = BAYER[j % 4, i % 4]
        u = np.minimum(i, w - 1 - i); v = np.minimum(j, h - 1 - j); edge = np.minimum(u if w > 3 else 99, v if h > 3 else 99)
        grain = hsh(i + pos[k][0], j + pos[k][1]) - 0.5
        patina = noise(P, 34.0) * 0.6 + noise(P + 500, 13.0) * 0.4 - 0.5
        up = n[1]
        part = "neck" if name.startswith("neck") else "tail" if name.startswith("tail") else "head" if name in ("skull", "jaw", "eye1", "eyem1") else \
            "leg" if name[:3] in ("arm", "shi", "paw") else "wing" if name.startswith(("wing", "sweep")) else "body"
        light = 0.40 + 0.16 * up + 0.10 * patina * 2 + 0.05 * grain
        # the flow of the scales: toward the tail on the trunk, down the limbs, out along the wings
        flow = {"leg": (0, -1, 0.15), "wing": (np.sign(P[:, 0].mean()) or 1, 0, 0.2)}.get(part, (0, -0.12, 1.0))
        flow = np.array(flow, float); flow -= n * (flow @ n)
        if np.linalg.norm(flow) < 0.2:
            flow = np.array([0, -1.0, 0]) - n * -n[1]
        flow /= np.linalg.norm(flow) + 1e-9
        side = np.cross(n, flow)
        a, b = P @ flow, P @ side
        em = np.zeros(len(P)); col = None
        # the furnace: heat seen between the plates of chest, throat and belly, fading to nothing
        dc = np.linalg.norm((P - chest) * [1.0, 1.0, 0.72], axis=1)
        furnace = np.exp(-(dc / 62.0) ** 2) * 1.05
        if part in ("neck", "head"):
            furnace = furnace + 0.55 * smooth(0.1, -0.7, up) * (1 if part == "neck" else 0.35)
        crev = smooth(0.52, 0.88, gap[at[k]:at[k + 1]])
        if mat in ("scale", "plate", "belly"):
            big = min(w, h) >= 9
            if mat == "belly" or (up < -0.55 and part in ("body", "neck", "tail")):
                tab = RAMP["belly"]; light = light - 0.10
                pl = np.floor(a / 15.0); la = a / 15.0 - pl      # wide plates across the belly
                light = light + 0.16 * (la - 0.35) + 0.05 * (hsh(pl, pl * 0 + bi) - 0.5)
                light = np.where(la < 0.12, light - 0.24, light)
            else:
                tab = RAMP[mat]
                if big:
                    # rows of overlapping scales
                    hs, ws = (11.0, 13.0) if part in ("body", "leg") else (8.5, 10.0)
                    r = np.floor(a / hs); la = a / hs - r
                    bb = b / ws + 0.5 * (r % 2); c = np.floor(bb); lb = bb - c - 0.5
                    lip = la - (0.62 + 0.36 * np.sqrt(np.clip(1 - (2 * lb) ** 2, 0, 1)))     # the rounded lip of each scale
                    tone = hsh(r, c, r * 0 + bi) - 0.5
                    light = light + 0.13 * tone + 0.13 * (la - 0.4) - 0.20 * (np.abs(lip) < 0.085) + 0.06 * ((lip < -0.085) & (lip > -0.24)) - 0.10 * (lip > 0.085)
                else:
                    light = light + 0.08 * (hsh(np.full(len(P), G.qc[k]), np.zeros(len(P))) - 0.5) + 0.10 * (0.5 - j / max(h, 1))
            # worn edges, ash settled on the back, soot toward the claws
            light = light + np.where(edge == 0, 0.13 + 0.05 * up, 0) - np.where((edge == 1) & (min(w, h) > 6), 0.05, 0)
            if part in ("body", "neck", "tail", "head"):
                light = light + 0.10 * smooth(0.55, 1.0, np.full(len(P), up)) * (0.5 + noise(P + 90, 19.0))
            if part == "leg":
                light = light - 0.14 * smooth(46, 0, P[:, 1])
            # spikes and crests pale toward their tip
            if max(size) > 2.4 * min(size) and min(size) < 14 and mat != "belly":
                axis = np.array([0, G.pivot[bi][1], 0]) if part in ("body", "neck", "tail", "head") else G.pivot[bi]
                out = np.linalg.norm((P - axis) * ([1, 1, 0] if part in ("body", "neck", "tail", "head") else [1, 1, 1]), axis=1)
                if out.max() - out.min() > 6 and out.min() > 18:
                    light = light + 0.20 * smooth(out.min(), out.max(), out) ** 1.5
            light = light * 1.10 + 0.02
            light = light * (1 - 0.62 * smooth(0.18, 0.92, ao))
            col = ramp(tab, light, dth)
            warm = np.clip(furnace * 0.55, 0, 0.6)[:, None] * smooth(0.25, 0.8, ao)[:, None]
            col = col * (1 - warm) + np.array([92, 20, 10.0]) * warm
            em = np.clip(furnace * crev * 0.95 - 0.10 + 0.12 * grain, 0, 0.62)
        elif mat in ("horn", "bone"):
            # rings along the length, dark at the root, pale at the tip
            ax = int(np.argmax(size)); R = G.box[G.qc[k]][2]; c0, hh = G.box[G.qc[k]][0], G.box[G.qc[k]][1]
            lo = (P - c0) @ R[:, ax] / (hh[ax] + 1e-6)
            ref = {"head": np.array([0, 150, -180.0]), "leg": None}.get(part, np.array([0, 110, 0.0]))
            out = np.linalg.norm(P - ref, axis=1) if ref is not None else 60 - P[:, 1] * 4
            tip = smooth(np.percentile(out, 0) - 1, np.percentile(out, 100) + 1, out)
            light = 0.34 + 0.30 * tip + 0.08 * up - 0.10 * (np.floor(lo * hh[ax] / 4.5) % 2) * (1 - tip) + 0.05 * grain
            light = (light + np.where(edge == 0, 0.08, 0)) * (1 - 0.6 * smooth(0.2, 0.9, ao))
            col = ramp(RAMP[mat], light, dth)
        elif mat == "wing":
            if min(size) > 6:
                light = (0.30 + 0.10 * up + 0.10 * patina + 0.05 * grain + np.where(edge == 0, 0.10, 0)) * (1 - 0.55 * smooth(0.2, 0.9, ao)); col = ramp(RAMP["scale"], light, dth)
            else:
                # the membrane: thinner and brighter away from the arm, veins running with it, creases
                lead = smooth(-60, 230, P[:, 2]); s = np.abs(P[:, 0])
                vein = np.abs(((s + 0.30 * P[:, 2] + 7 * noise(P, 40.0)) / 27.0) % 1 - 0.5)
                fine = np.abs(((s - 0.55 * P[:, 2] + 9 * noise(P + 70, 22.0)) / 15.0) % 1 - 0.5)
                light = 0.34 + 0.26 * lead + 0.16 * patina + 0.05 * grain - 0.22 * (vein < 0.055) - 0.09 * (fine < 0.05) + 0.05 * ((vein > 0.055) & (vein < 0.12))
                light = light * (1 - 0.45 * smooth(0.3, 0.95, ao)) + (0.03 if up > 0 else -0.03)
                col = ramp(RAMP["wing"], light, dth)
        elif mat in ("lava", "gold"):
            # molten: bright in the middle, crusted at the rim
            e = np.minimum((i + 0.5) / w, 1 - (i + 0.5) / w) * w; e2 = np.minimum((j + 0.5) / h, 1 - (j + 0.5) / h) * h
            core = smooth(0.2, 3.2, np.minimum(e, e2) if min(w, h) > 2 else np.maximum(e, e2) * 0.3)
            fl = noise(P, 11.0)
            em = np.clip((0.40 if mat == "lava" else 0.62) + 0.28 * core + 0.34 * (fl - 0.5), 0.12, 1)
            em = em * (1 - 0.35 * smooth(0.6, 1.0, ao))
            col = np.repeat(np.array([[42, 9, 8.0]]), len(P), 0)
        elif mat == "eye":
            pass
        else:   # the mouth, the nostrils, the sockets: dark flesh lit from the throat
            light = 0.42 + 0.10 * up + 0.12 * patina + 0.06 * grain - 0.35 * smooth(0.3, 0.95, ao)
            col = ramp(RAMP["void"] if part != "head" else RAMP["flesh"], light * (0.8 if part == "head" else 1), dth)
            em = 0.10 * smooth(0.5, 0.9, ao) * (part == "head")
        if name in ("eye1", "eyem1"):
            fx, fy = (i + 0.5) / w - 0.5, (j + 0.5) / h - 0.5
            if mat == "eye" or size[0] > 10:
                # a molten iris: gold at the heart, orange, a dark red rim
                r = np.hypot(fx * 1.75, fy * 1.05) * 2
                em = np.clip(1.02 - 0.62 * r + 0.10 * (hsh(i, j) - 0.5), 0.30, 1); col = np.repeat(np.array([[60, 10, 6.0]]), len(P), 0)
            else:
                em = np.zeros(len(P)); col = np.repeat(np.array([[16, 4, 6.0]]), len(P), 0)      # the slit
        em = np.asarray(em, float) * np.ones(len(P))
        hx = np.clip(em, 0, 1) * (len(HEAT) - 1); hi = np.floor(hx).astype(int).clip(0, len(HEAT) - 2); hf = (hx - hi)[:, None]
        hot = HEAT[hi] * (1 - hf) + HEAT[hi + 1] * hf
        hot = np.where((em > 0.07)[:, None], hot, 0)
        x0, y0 = pos[k]
        base = np.clip(col + hot * 0.55, 0, 255)
        img[y0 + j, x0 + i, :3] = base; img[y0 + j, x0 + i, 3] = 255
        glow[y0 + j, x0 + i, :3] = hot; glow[y0 + j, x0 + i, 3] = np.where(hot.sum(1) > 24, 255, 0)
    # --- the geometry with its new faces
    k = 0
    g = doc["minecraft:geometry"][0]
    g["description"]["texture_width"], g["description"]["texture_height"] = TW, TH
    for b in g["bones"]:
        for c in b.get("cubes", []):
            uv = {}
            for fn in FACES:
                if fn in c["uv"]:
                    if keep[k]:
                        x0, y0 = pos[k]; uv[fn] = {"uv": [x0, y0], "uv_size": [F[k][0], F[k][1]]}
                    k += 1
            c["uv"] = uv
    json.dump(doc, open(os.path.join(RES, "geo", "varkhun.geo.json"), "w"), separators=(",", ":"))
    Image.fromarray(img).save(os.path.join(RES, "textures", "entity", "varkhun.png"))
    Image.fromarray(glow).save(os.path.join(RES, "textures", "entity", "varkhun_glowmask.png"))


def preview(out):
    G = Geo(); C = Clips(os.path.join(SRC, "varkhun.animation.json")); T, L = textures()
    W = G.matrices(*C.at("idle", 0)); im = []
    for a in (dict(yaw=35, pitch=10, span=56 * 16), dict(yaw=35, pitch=8, span=17 * 16, center=(0, 108, -170)), dict(yaw=38, pitch=2, span=5 * 16, center=(-20, 128, -225)),
              dict(yaw=65, pitch=4, span=12 * 16, center=(0, 108, -200)), dict(yaw=140, pitch=22, span=50 * 16, center=(0, 100, 60)), dict(yaw=90, pitch=0, span=30 * 16, center=(0, 100, 0))):
        im.append(G.render(W, tex=T, glow=L, size=(640, 420), **a))
    sheet(im, 3, out)


if __name__ == "__main__":
    if "--preview" not in sys.argv:
        main()
    preview("/tmp/vk1.jpg")
