"""v2.48.0 - a small forge for things drawn in 3D: plates with a cutting edge, turned boxes, sheets painted at six texels to the sixteenth like the heritages';
one skinned mesh by thing, written as GLB (creatures/butin_<name>.glb), its bones free to move. Used by armes.py and automate.py."""
import io, json, math, os, struct
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon")
D = 6
P = {"jade": [(9, 44, 50), (22, 98, 98), (58, 168, 154), (138, 226, 200), (232, 255, 244)], "argent": [(38, 34, 60), (88, 82, 124), (142, 137, 182), (198, 193, 226), (250, 248, 255)],
     "sang": [(34, 5, 11), (84, 12, 21), (146, 28, 30), (204, 62, 44), (255, 156, 104)], "or": [(52, 28, 11), (112, 70, 26), (176, 124, 52), (228, 190, 112), (255, 246, 208)],
     "basalte": [(11, 10, 15), (24, 23, 31), (40, 39, 51), (62, 60, 75), (98, 96, 114)], "cuir": [(26, 12, 12), (50, 23, 21), (76, 38, 32), (102, 55, 44), (130, 78, 62)],
     "noir": [(6, 6, 10), (14, 13, 20), (26, 24, 36), (44, 41, 58), (84, 80, 104)], "os": [(58, 48, 44), (112, 98, 86), (162, 147, 126), (206, 193, 168), (244, 236, 216)],
     "vieil_or": [(66, 38, 9), (128, 82, 20), (192, 138, 40), (238, 196, 86), (255, 242, 184)], "sculk": [(5, 20, 28), (8, 42, 54), (14, 78, 90), (30, 140, 146), (120, 236, 226)],
     "indigo": [(16, 14, 40), (32, 28, 74), (56, 50, 116), (92, 86, 164), (150, 146, 214)]}
G = {"soleil": (255, 176, 48), "blanc": (255, 244, 206), "jade": (96, 255, 214), "sang": (255, 52, 40), "lune": (196, 184, 255), "feu": (255, 118, 28), "glace": (120, 216, 255), "foudre": (188, 118, 255),
     "lave": (255, 96, 22)}


def noise(w, h, seed, cell=7):
    """Two octaves of value noise, 0..1."""
    r = np.random.default_rng(seed); o = np.zeros((h, w)); tot = 0
    for c, k in ((cell, 1.0), (max(2, cell // 3), 0.6), (1, 0.5)):
        gw, gh = w // c + 3, h // c + 3; g = r.random((gh, gw)); x, y = np.arange(w) / c, np.arange(h) / c; xi, yi = x.astype(int), y.astype(int); fx, fy = x - xi, (y - yi)[:, None]
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy); a = g[yi][:, xi] * (1 - fx) + g[yi][:, xi + 1] * fx; b = g[yi + 1][:, xi] * (1 - fx) + g[yi + 1][:, xi + 1] * fx; o += k * (a * (1 - fy) + b * fy); tot += k
    return o / tot


def ramp(pal, t):
    p = np.array(P[pal] if isinstance(pal, str) else pal, float); t = np.clip(t, 0, 1) * (len(p) - 1); i = np.minimum(t.astype(int), len(p) - 2); f = (t - i)[..., None]; return p[i] * (1 - f) + p[i + 1] * f


class Sheet:
    """A painted rectangle: x to the right, y up, in sixteenths, from (x0, y0)."""

    def __init__(s, pal, x0, y0, w, h, seed=0, base=.42, amp=.42, brush=None, rim=.22, d=D):
        s.x0, s.y0, s.w, s.h, s.d = x0, y0, w, h, d; W, H = max(2, int(math.ceil(w * d))), max(2, int(math.ceil(h * d))); n = noise(W, H, seed)
        if brush == "v": n = .45 * n + .55 * noise(W, 1, seed + 1, 3).repeat(H, 0)
        if brush == "h": n = .45 * n + .55 * noise(1, H, seed + 1, 3).repeat(W, 1)
        t = base + amp * (n - .5) * 2
        if rim:  # a lighter upper-left edge, a darker lower-right one: the plate catches the light
            t[:1] += rim; t[:, :1] += rim * .7; t[-1:] -= rim; t[:, -1:] -= rim * .7
        s.t = t; s.rgb = ramp(pal, t); s.glow = np.zeros((H, W, 3)); s.at = None

    def grid(s):
        H, W = s.rgb.shape[:2]; return s.x0 + (np.arange(W) + .5) / s.d, (s.y0 + s.h - (np.arange(H) + .5) / s.d)[:, None]

    def paint(s, mask, pal, shift=0):
        s.rgb[mask] = ramp(pal, s.t + shift)[mask]; return s

    def shade(s, mask, k):
        s.rgb[mask] = np.clip(s.rgb[mask] * k, 0, 255); return s

    def light(s, mask, col, core=None, dim=.30):
        """Glowing where mask is true, a dying ember one texel about."""
        c = np.array(G[col] if isinstance(col, str) else col, float); m = mask.copy(); m[1:] |= mask[:-1]; m[:-1] |= mask[1:]; m[:, 1:] |= mask[:, :-1]; m[:, :-1] |= mask[:, 1:]; e = m & ~mask
        s.glow[e] = np.maximum(s.glow[e], c * dim); s.rgb[e] = s.rgb[e] * .55 + c * .22; s.glow[mask] = c; s.rgb[mask] = c * .75
        if core is not None: s.glow[core] = np.array(G["blanc"], float); s.rgb[core] = np.array(G["blanc"], float)
        return s

    def line(s, pts, r, col, core=0):
        s.light(s.near(pts) <= r, col, s.near(pts) <= core if core else None); return s

    def near(s, pts):
        x, y = s.grid(); d = np.full(s.rgb.shape[:2], 1e9)
        for (ax, ay), (bx, by) in zip(pts[:-1], pts[1:]):
            l = max(1e-9, (bx - ax) ** 2 + (by - ay) ** 2); t = np.clip(((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / l, 0, 1); d = np.minimum(d, np.hypot(x - ax - t * (bx - ax), y - ay - t * (by - ay)))
        return d

    def uv(s, x, y):
        return ((x - s.x0) * s.d, (s.y0 + s.h - y) * s.d)


def R(axis, deg):
    a = math.radians(deg); c, q = math.cos(a), math.sin(a)
    return np.array({"x": [[1, 0, 0], [0, c, -q], [0, q, c]], "y": [[c, 0, q], [0, 1, 0], [-q, 0, c]], "z": [[c, -q, 0], [q, c, 0], [0, 0, 1]]}[axis])


class Thing:
    def __init__(s, name):
        s.name, s.bones, s.sheets, s.q = name, {"root": (None, (0, 0, 0))}, [], []; s.clips = {}; s.seed = sum(map(ord, name)) * 7

    def bone(s, n, at, parent="root"): s.bones[n] = (parent, at); return n

    def sheet(s, *a, **k):
        s.seed += 13; k.setdefault("seed", s.seed); h = Sheet(*a, **k); s.sheets.append(h); return h

    def quad(s, pts, uvs, sh, bone="root"):
        pts = np.array(pts, float); n = np.cross(pts[1] - pts[0], pts[2] - pts[0]); l = np.linalg.norm(n)
        if l < 1e-9: n = np.cross(pts[2] - pts[0], pts[3] - pts[0]); l = np.linalg.norm(n)
        if l > 1e-9: s.q.append((pts, n / l, uvs, sh, bone))

    def flat(s, pts, pal, bone="root", **k):
        """A face with a sheet of its own."""
        p = np.array(pts, float); u = p[1] - p[0]; w = np.linalg.norm(u)
        if w < 1e-6: u = p[2] - p[3]; w = np.linalg.norm(u)
        if w < 1e-6: return None
        u /= w; n = np.cross(p[1] - p[0], p[2] - p[0]); n = np.cross(p[2] - p[0], p[3] - p[0]) if np.linalg.norm(n) < 1e-9 else n; n /= max(1e-9, np.linalg.norm(n)); v = np.cross(n, u)
        a = np.array([[(q - p[0]) @ u, (q - p[0]) @ v] for q in p]); lo, hi = a.min(0), a.max(0); sh = s.sheet(pal, lo[0], lo[1], max(.2, hi[0] - lo[0]), max(.2, hi[1] - lo[1]), **k); s.quad(p, [sh.uv(*x) for x in a], sh, bone); return sh

    def box(s, c, size, pal, rot=None, bone="root", chamfer=0, faces=None, **k):
        """A turned box (rot: list of (axis, degrees)); chamfer takes its long edges off in the x-y plane of its front. faces: {side: painter(sheet)}; sheets in the box's own axes, centred."""
        M = np.eye(3)
        for a, d in rot or []: M = R(a, d) @ M
        x, y, z = (np.array(size, float) / 2); c = np.array(c, float); T = lambda p: c + M @ np.array(p, float); f = chamfer
        ring = [(-x, -y + f), (-x + f, -y), (x - f, -y), (x, -y + f), (x, y - f), (x - f, y), (-x + f, y), (-x, y - f)] if f else [(-x, -y), (x, -y), (x, y), (-x, y)]
        for sg, side in ((1, "front"), (-1, "back")):
            sh = s.sheet(pal, -x, -y, 2 * x, 2 * y, **k); r = ring if sg > 0 else ring[::-1]; m = len(r)
            for i in range(0, m - 2, 2):  # a fan of quads
                a = [r[0], r[i + 1], r[i + 2], r[(i + 3) % m]]; s.quad([T((px, py, sg * z)) for px, py in a], [sh.uv(px * sg, py) for px, py in a], sh, bone)
            if faces and (side in faces or "face" in faces): faces.get(side, faces.get("face"))(sh)
        n = len(ring)
        for i in range(n):
            a, b = ring[i], ring[(i + 1) % n]; sh = s.flat([T((*b, z)), T((*a, z)), T((*a, -z)), T((*b, -z))][::1], pal, bone, **k)
            side = "top" if a[1] == b[1] == y else "bottom" if a[1] == b[1] == -y else "left" if a[0] == b[0] == -x else "right" if a[0] == b[0] == x else None
            if sh is not None and faces and faces.get(side):
                sh.x0, sh.y0 = -sh.w / 2, -sh.h / 2; faces[side](sh)  # (centred for the painter; its corners are written already)

    def blade(s, rows, th, edge, pal, bone="root", bevel=1.0, left=None, right=None, back=0.0, tip=True, **k):
        """rows: (y, xl, xr) from the hilt to the point; thickness th at the heart, edge at the cutting edge; bevel: how wide the edge is. Returns the two faces' sheets (front, back)."""
        ys = [r[0] for r in rows]; x0, x1 = min(r[1] for r in rows), max(r[2] for r in rows); out = []
        inn = [(y, a + min(bevel, (b - a) / 2 - .01), b - min(bevel, (b - a) / 2 - .01)) for y, a, b in rows]
        for sg in (1, -1):
            face = s.sheet(pal, x0, ys[0], x1 - x0, ys[-1] - ys[0], rim=0, **k); el = s.sheet(left or pal, x0, ys[0], x1 - x0, ys[-1] - ys[0], rim=0, base=k.get("base", .42) + .2, amp=k.get("amp", .42) * .8, brush=k.get("brush")); er = s.sheet(right or pal, x0, ys[0], x1 - x0, ys[-1] - ys[0], rim=0, base=k.get("base", .42) + .2, amp=k.get("amp", .42) * .8, brush=k.get("brush"))
            for (r0, i0), (r1, i1) in zip(zip(rows[:-1], inn[:-1]), zip(rows[1:], inn[1:])):
                def put(a, b, c, d, za, zb, zc, zd, sh):
                    p = [(a[0], a[1], sg * za), (b[0], b[1], sg * zb), (c[0], c[1], sg * zc), (d[0], d[1], sg * zd)]; u = [sh.uv(q[0], q[1]) for q in p]
                    s.quad(p if sg > 0 else p[::-1], u if sg > 0 else u[::-1], sh, bone)
                h, e = th / 2, edge / 2
                put((i0[1], r0[0]), (i0[2], r0[0]), (i1[2], r1[0]), (i1[1], r1[0]), h, h, h, h, face)
                put((r0[1], r0[0]), (i0[1], r0[0]), (i1[1], r1[0]), (r1[1], r1[0]), e, h, h, e, el); put((i0[2], r0[0]), (r0[2], r0[0]), (r1[2], r1[0]), (i1[2], r1[0]), h, e, e, h, er)
            out.append((face, el, er))
        for r0, r1 in zip(rows[:-1], rows[1:]):
            e = edge / 2; s.flat([(r0[1], r0[0], -e), (r0[1], r0[0], e), (r1[1], r1[0], e), (r1[1], r1[0], -e)], left or pal, bone, base=.75, rim=0); s.flat([(r0[2], r0[0], e), (r0[2], r0[0], -e), (r1[2], r1[0], -e), (r1[2], r1[0], e)], right or pal, bone, base=.75, rim=0)
        for r, i, dn in ((rows[0], inn[0], True), (rows[-1], inn[-1], False)):
            if r[2] - r[1] < .05: continue
            p = [(r[1], r[0], edge / 2), (r[1], r[0], -edge / 2), (r[2], r[0], -edge / 2), (r[2], r[0], edge / 2)]; q = [(i[1], r[0], th / 2), (i[1], r[0], -th / 2), (i[2], r[0], -th / 2), (i[2], r[0], th / 2)]
            for f in (q, [p[0], p[1], q[1], q[0]], [q[3], q[2], p[2], p[3]]): s.flat(f if dn else f[::-1], pal, bone, rim=0)
        return out

    def rod(s, y0, y1, r, pal, n=8, bone="root", c=(0, 0), r1=None, paint=None, **k):
        """An upright shaft with n sides (r at the bottom, r1 at the top)."""
        r1 = r if r1 is None else r1; w = 2 * math.pi * max(r, r1); sh = s.sheet(pal, 0, y0, w, y1 - y0, rim=0, **k); a = [2 * math.pi * (i + .5) / n for i in range(n + 1)]
        for i in range(n):
            p = [(c[0] + r * math.sin(a[i]), y0, c[1] + r * math.cos(a[i])), (c[0] + r * math.sin(a[i + 1]), y0, c[1] + r * math.cos(a[i + 1])), (c[0] + r1 * math.sin(a[i + 1]), y1, c[1] + r1 * math.cos(a[i + 1])), (c[0] + r1 * math.sin(a[i]), y1, c[1] + r1 * math.cos(a[i]))]
            u0, u1 = w * i / n, w * (i + 1) / n; s.quad(p, [sh.uv(u0, y0), sh.uv(u1, y0), sh.uv(u1, y1), sh.uv(u0, y1)], sh, bone)
        for y, q, up in ((y0, r, False), (y1, r1, True)):
            if q < .06: continue
            cap = s.sheet(pal, -q, -q, 2 * q, 2 * q, rim=0); ring = [(q * math.sin(t), q * math.cos(t)) for t in a[:-1]]; ring = ring if up else ring[::-1]
            for i in range(0, n - 2, 2):
                f = [ring[0], ring[i + 1], ring[i + 2], ring[(i + 3) % n]]; s.quad([(c[0] + x, y, c[1] + z) for x, z in f], [cap.uv(x, z) for x, z in f], cap, bone)
        if paint: paint(sh)
        return sh

    def gem(s, c, r, h, pal, glow, bone="root", rot=None, z=1.0):
        """A cut stone, its point outwards on both sides of the x-y plane."""
        M = np.eye(3)
        for a, d in rot or []: M = R(a, d) @ M
        c = np.array(c, float); ring = [(0, h), (r, 0), (0, -h), (-r, 0)]; g = np.array(G[glow], float)
        for sg in (1, -1):
            for i in range(4):
                a, b = ring[i], ring[(i + 1) % 4]; p = [c + M @ np.array((*a, 0.)), c + M @ np.array((0, 0, sg * z)), c + M @ np.array((0, 0, sg * z)), c + M @ np.array((*b, 0.))]; p = p if sg > 0 else p[::-1]
                sh = s.flat([p[3], p[0], p[1], p[2]] if sg < 0 else [p[3], p[0], p[1], p[2]], pal, bone, base=.6 + .15 * (i % 2), rim=0)
                if sh: sh.glow[:] = g * (.55 + .4 * noise(sh.rgb.shape[1], sh.rgb.shape[0], s.seed)[..., None]) * (1 if i % 2 else .8)

    # ------------------------------------------------------------ written down
    def pack(s):
        import itertools
        for W in (256, 512, 1024, 2048):
            x = y = row = 0; ok = True
            for h in sorted(s.sheets, key=lambda h: -h.rgb.shape[0]):
                H, w = h.rgb.shape[:2]
                if x + w + 1 > W: x, y, row = 0, y + row + 1, 0
                if y + H + 1 > W or w + 1 > W: ok = False; break
                h.at = (x, y); x += w + 1; row = max(row, H)
            if ok: break
        assert ok, "too much to paint"
        c, g = np.zeros((W, W, 4), "u1"), np.zeros((W, W, 4), "u1"); c[..., 3] = g[..., 3] = 255
        for h in s.sheets:
            x, y = h.at; H, w = h.rgb.shape[:2]
            for im, src in ((c, h.rgb), (g, h.glow)):
                v = np.clip(src, 0, 255).round().astype("u1"); im[y:y + H, x:x + w, :3] = v; im[y:y + H, x + w:x + w + 1, :3] = v[:, -1:]; im[y + H:y + H + 1, x:x + w, :3] = v[-1:]
        return W, c, g

    def write(s, path=None):
        W, col, glow = s.pack(); names = list(s.bones); J = {n: i for i, n in enumerate(names)}
        wp = {}
        for n in names: par, at = s.bones[n]; wp[n] = np.array(at, float)  # (given in the model's own space)
        P_, N_, U_, J_ = [], [], [], []; I = []
        for pts, n, uv, sh, b in s.q:
            k = len(P_); P_ += [p / 16 for p in pts]; N_ += [n] * 4; J_ += [(J[b], 0, 0, 0)] * 4; w, h = sh.rgb.shape[1], sh.rgb.shape[0]
            U_ += [((sh.at[0] + min(max(u, .02), w - .02)) / W, (sh.at[1] + min(max(v, .02), h - .02)) / W) for u, v in uv]; I += [k, k + 1, k + 2, k, k + 2, k + 3]
        P_, N_, U_ = (np.array(x, "<f4") for x in (P_, N_, U_)); J_ = np.array(J_, "u1"); w_ = np.zeros((len(P_), 4), "<f4"); w_[:, 0] = 1; ib = np.zeros((len(names), 16), "<f4")
        for i, n in enumerate(names): ib[i] = np.eye(4).ravel(); ib[i][12:15] = -wp[n] / 16
        views, acc, data = [], [], b""

        def add(raw):
            nonlocal data
            data += b"\0" * (-len(data) % 4); views.append({"buffer": 0, "byteOffset": len(data), "byteLength": len(raw)}); data += raw; return len(views) - 1

        def ac(a, t, typ, mm=False):
            o = {"bufferView": add(a.tobytes()), "componentType": t, "count": len(a), "type": typ}
            if mm: o["min"], o["max"] = [float(x) for x in np.min(a, 0).ravel()], [float(x) for x in np.max(a, 0).ravel()]
            acc.append(o); return len(acc) - 1

        def png(a):
            im = Image.fromarray(a[..., :3], "RGB"); n = im.getcolors(1 << 21); q = im.quantize(255, method=0, kmeans=0 if n and len(n) <= 255 else 2, dither=0); f = io.BytesIO(); q.save(f, "PNG", optimize=True); return f.getvalue()

        im = [add(png(col)), add(png(glow))]; at = {"POSITION": ac(P_, 5126, "VEC3", True), "NORMAL": ac(N_, 5126, "VEC3"), "TEXCOORD_0": ac(U_, 5126, "VEC2"), "JOINTS_0": ac(J_, 5121, "VEC4"), "WEIGHTS_0": ac(w_, 5126, "VEC4")}
        ind = ac(np.array(I, "<u4").reshape(-1, 1), 5125, "SCALAR"); inv = ac(ib, 5126, "MAT4"); nodes = [{"name": "rig_" + s.name, "children": [2]}, {"name": s.name, "mesh": 0, "skin": 0}]
        for n in names:
            par, at_ = s.bones[n]; o = {"name": n, "translation": [float(x) / 16 for x in (wp[n] - (wp[par] if par else 0))]}; ch = [2 + J[m] for m in names if s.bones[m][0] == n]
            if ch: o["children"] = ch
            nodes.append(o)
        an = []
        for cn, tracks in s.clips.items():
            sm, cs = [], []
            for (bn, path_), keys in tracks.items():
                t = np.array([[k[0]] for k in keys], "<f4"); v = np.array([k[1] for k in keys], "<f4"); sm.append({"input": ac(t, 5126, "SCALAR", True), "output": ac(v, 5126, "VEC4" if path_ == "rotation" else "VEC3"), "interpolation": "LINEAR"})
                cs.append({"sampler": len(sm) - 1, "target": {"node": 2 + J[bn], "path": path_}})
            an.append({"name": cn, "samplers": sm, "channels": cs})
        g = {"asset": {"generator": "Behemoon forge", "version": "2.0"}, "scene": 0, "scenes": [{"nodes": [0, 1]}], "nodes": nodes, "meshes": [{"name": s.name, "primitives": [{"attributes": at, "indices": ind, "material": 0, "mode": 4}]}],
             "skins": [{"joints": list(range(2, 2 + len(names))), "skeleton": 0, "inverseBindMatrices": inv}], "images": [{"mimeType": "image/png", "name": s.name + x + ".png", "bufferView": i} for x, i in zip(("", "_glowmask"), im)],
             "samplers": [{"magFilter": 9728, "minFilter": 9728, "wrapS": 33071, "wrapT": 33071}], "textures": [{"sampler": 0, "source": 0}, {"sampler": 0, "source": 1}],
             "materials": [{"name": s.name, "pbrMetallicRoughness": {"baseColorTexture": {"index": 0}, "metallicFactor": 0, "roughnessFactor": .83}, "emissiveTexture": {"index": 1}, "emissiveFactor": [1, 1, 1], "doubleSided": False}], "bufferViews": views, "accessors": acc}
        if an: g["animations"] = an
        data += b"\0" * (-len(data) % 4); g["buffers"] = [{"byteLength": len(data)}]; t = json.dumps(g, separators=(",", ":")).encode(); t += b" " * (-len(t) % 4)
        path = path or f"{A}/creatures/butin_{s.name}.glb"
        open(path, "wb").write(struct.pack("<III", 0x46546C67, 2, 28 + len(t) + len(data)) + struct.pack("<II", len(t), 0x4E4F534A) + t + struct.pack("<II", len(data), 0x004E4942) + data); return path, W, len(s.q), os.path.getsize(path)


def quat(axis, deg):
    a = math.radians(deg) / 2; v = [0, 0, 0]; v["xyz".index(axis)] = math.sin(a); return (*v, math.cos(a))


def icon64(path, out, yaw, pitch, roll, size=64, clip=None, t=0.0):
    """The thing's picture for the interfaces: drawn from its own model, with the thin dark outline of the others."""
    import sys; sys.path[:0] = [os.path.join(HERE, "..", "glb")]
    import icon
    v, uv, I, col, glow = icon.still(path, clip, t); M = R("z", roll); im = icon.render([(v @ M.T, uv, I, col, glow)], size - 4, yaw, pitch, ss=3)
    a = np.zeros((size, size, 4), "u1"); a[2:-2, 2:-2] = np.asarray(im); o = a[..., 3] >= 110; a[..., 3] = np.where(o, 255, 0); e = np.zeros_like(o); e[1:] |= o[:-1]; e[:-1] |= o[1:]; e[:, 1:] |= o[:, :-1]; e[:, :-1] |= o[:, 1:]; e &= ~o
    a[e] = (16, 12, 22, 255); a[~(o | e)] = 0; Image.fromarray(a, "RGBA").save(out, optimize=True)
