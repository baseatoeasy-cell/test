"""Renders Minecraft block models (JSON elements) to images, for visual reviews without the game: orthographic,
textured faces with the game's shading, painter's order. Usage: blockmodel.py out.png model[:yaw] ... [--size N]"""
import json, math, os, sys
import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets")
VANILLA = {"minecraft:block/block", "block/block", "minecraft:block/cube_all", "minecraft:block/thin_block"}
_tex = {}


def res(ref, kind):
    ns, path = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
    return os.path.join(ASSETS, ns, kind, path)


def load_model(ref):
    if ref in VANILLA:
        if ref.endswith("cube_all"):
            return {"textures": {}, "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {d: {"texture": "#all"} for d in ("north", "south", "east", "west", "up", "down")}}]}
        return {"textures": {}}
    m = json.load(open(res(ref, "models") + ".json"))
    if "parent" in m:
        p = load_model(m["parent"])
        tex = dict(p.get("textures", {}))
        tex.update(m.get("textures", {}))
        m["textures"] = tex
        m.setdefault("elements", p.get("elements"))
    return m


def texture(ref, tex):
    seen = 0
    while ref.startswith("#") and seen < 8:
        ref = tex.get(ref[1:], "missing")
        seen += 1
    if ref not in _tex:
        try:
            im = Image.open(res(ref, "textures") + ".png").convert("RGBA")
            im = im.crop((0, 0, im.width, im.width))
        except Exception:
            im = Image.new("RGBA", (16, 16), (255, 0, 255, 255))
        # v2.31.0 - keep high-resolution textures (ChatGPT's 512 atlases) at up to 256 texels a side
        n = max(64, min(256, im.width))
        _tex[ref] = im.resize((n, n), Image.NEAREST)
    return _tex[ref]


def corners(f, t, d):
    x0, y0, z0 = f
    x1, y1, z1 = t
    # (origin at uv 0,0 ; point at u=1 ; point at v=1)
    return {"north": ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)), "south": ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)),
            "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0)), "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)),
            "up": ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)), "down": ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0))}[d]


def default_uv(f, t, d):
    x0, y0, z0 = f
    x1, y1, z1 = t
    if d in ("north", "south"):
        return [x0, 16 - y1, x1, 16 - y0]
    if d in ("east", "west"):
        return [z0, 16 - y1, z1, 16 - y0]
    return [x0, z0, x1, z1]


NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}


def rot_pt(p, r):
    if not r:
        return p
    o = np.array(r["origin"], float)
    a = math.radians(r["angle"])
    v = np.array(p, float) - o
    c, s = math.cos(a), math.sin(a)
    ax = r["axis"]
    if ax == "y":
        v = np.array([v[0] * c + v[2] * s, v[1], -v[0] * s + v[2] * c])
    elif ax == "x":
        v = np.array([v[0], v[1] * c - v[2] * s, v[1] * s + v[2] * c])
    else:
        v = np.array([v[0] * c - v[1] * s, v[0] * s + v[1] * c, v[2]])
    return tuple(v + o)


def render(model_ref, yaw=225, pitch=-30, size=256, extra=None):
    m = load_model(model_ref)
    tex = m.get("textures", {})
    ya, pa = math.radians(yaw), math.radians(pitch)
    # camera basis (the game's gui view: yaw then pitch)
    def view(p):
        x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
        x, z = x * math.cos(ya) - z * math.sin(ya), x * math.sin(ya) + z * math.cos(ya)
        y, z = y * math.cos(pa) - z * math.sin(pa), y * math.sin(pa) + z * math.cos(pa)
        return np.array([x, y, z])
    faces = []
    for e in (m.get("elements") or []) + (extra or []):
        r = e.get("rotation")
        for d, fc in e.get("faces", {}).items():
            n = np.array(NORMALS[d], float)
            if r:
                n = np.array(rot_pt(tuple(n + np.array(r["origin"])), r)) - np.array(r["origin"])
            nv = view(tuple(n + 8)) - view((8, 8, 8))
            if nv[2] > -1e-6:
                continue  # facing away
            c = [view(rot_pt(p, r)) for p in corners(e["from"], e["to"], d)]
            depth = sum(q[2] for q in c) / 3 + (c[1][2] - c[0][2] + c[2][2] - c[0][2]) / 2 * 0
            faces.append((depth, c, fc, d))
    img = np.zeros((size, size, 4), np.uint8)
    zbuf = np.full((size, size), np.inf)
    pts = np.array([q for f in faces for q in f[1]]) if faces else np.zeros((1, 3))
    lo, hi = pts.min(0), pts.max(0)
    ext = max(28.0, (hi[0] - lo[0]) * 1.15, (hi[1] - lo[1]) * 1.15)
    k = size / ext
    shift = np.array([-(lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2]) * k
    ys, xs = np.mgrid[0:size, 0:size]
    for depth, c, fc, d in faces:
        tx = np.array(texture(fc.get("texture", "#missing"), tex))
        uv = fc.get("uv") or [0, 0, 16, 16]
        R = tx.shape[0] if hasattr(tx, "shape") else tx.size[0]
        u0, v0, u1, v1 = [q * R / 16 for q in uv]
        P0 = np.array([c[0][0], -c[0][1]]) * k + size / 2 + shift
        Pu = (np.array([c[1][0], -c[1][1]]) * k + size / 2 + shift) - P0
        Pv = (np.array([c[2][0], -c[2][1]]) * k + size / 2 + shift) - P0
        Mx = np.array([[Pu[0], Pv[0]], [Pu[1], Pv[1]]])
        if abs(np.linalg.det(Mx)) < 1e-6:
            continue
        inv = np.linalg.inv(Mx)
        dx, dy = xs + 0.5 - P0[0], ys + 0.5 - P0[1]
        a = inv[0, 0] * dx + inv[0, 1] * dy
        b = inv[1, 0] * dx + inv[1, 1] * dy
        inside = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
        if not inside.any():
            continue
        z = c[0][2] + a * (c[1][2] - c[0][2]) + b * (c[2][2] - c[0][2])
        u = np.clip((u0 + a * (u1 - u0)).astype(int), 0, R - 1)
        v = np.clip((v0 + b * (v1 - v0)).astype(int), 0, R - 1)
        texel = tx[v, u]
        ok = inside & (texel[:, :, 3] > 8) & (z < zbuf - 1e-4)
        shade = SHADE[d]
        img[ok, :3] = (texel[ok, :3] * shade).astype(np.uint8)
        img[ok, 3] = 255
        zbuf[ok] = z[ok]
    img = Image.fromarray(img)
    return img


if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    size = 256
    if "--size" in sys.argv:
        size = int(sys.argv[sys.argv.index("--size") + 1])
        args = [a for a in args if a != str(size)]
    out, refs = args[0], args[1:]
    sheet = Image.new("RGBA", (size * len(refs), size), (48, 40, 56, 255))
    for i, ref in enumerate(refs):
        yaw = 225
        if "@" in ref:
            ref, yaw = ref.split("@")
            yaw = float(yaw)
        im = render(ref, yaw=yaw, size=size)
        sheet.paste(im, (i * size, 0), im)
    sheet.save(out)
