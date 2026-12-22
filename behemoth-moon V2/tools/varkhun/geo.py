"""v2.35.0 - Varkhûn's skeleton as GeckoLib bakes it (x mirrored, rotations -x -y +z), its poses, and a preview renderer."""
import ctypes, json, os, subprocess
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "behemothmoon")
SO = "/tmp/rast.so"
subprocess.check_call(["gcc", "-O3", "-march=native", "-ffast-math", "-shared", "-fPIC", "-o", SO, os.path.join(HERE, "rast.c"), "-lm"])
LIB = ctypes.CDLL(SO)
FACES = ("west", "east", "north", "south", "up", "down")
NORMALS = {"west": (-1, 0, 0), "east": (1, 0, 0), "north": (0, 0, -1), "south": (0, 0, 1), "up": (0, 1, 0), "down": (0, -1, 0)}
# corners of a cube as (x+?, y+?, z+?) in GeckoLib's vertex order, face by face
CORNERS = {"west": [(0, 1, 1), (0, 1, 0), (0, 0, 0), (0, 0, 1)], "east": [(1, 1, 0), (1, 1, 1), (1, 0, 1), (1, 0, 0)],
           "north": [(0, 1, 0), (1, 1, 0), (1, 0, 0), (0, 0, 0)], "south": [(1, 1, 1), (0, 1, 1), (0, 0, 1), (1, 0, 1)],
           "up": [(0, 1, 1), (1, 1, 1), (1, 1, 0), (0, 1, 0)], "down": [(0, 0, 0), (1, 0, 0), (1, 0, 1), (0, 0, 1)]}


def rzyx(x, y, z):
    cx, sx, cy, sy, cz, sz = np.cos(x), np.sin(x), np.cos(y), np.sin(y), np.cos(z), np.sin(z)
    X = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Z @ Y @ X


class Geo:
    def __init__(self, path=None):
        self.path = path or os.path.join(RES, "geo", "varkhun.geo.json")
        self.doc = json.load(open(self.path))
        self.g = self.doc["minecraft:geometry"][0]
        self.bones = self.g["bones"]
        self.names = [b["name"] for b in self.bones]
        self.at = {n: i for i, n in enumerate(self.names)}
        self.parent = [self.at.get(b.get("parent"), -1) for b in self.bones]
        self.pivot = np.array([[-b["pivot"][0], b["pivot"][1], b["pivot"][2]] for b in self.bones], float)
        self.build()

    def build(self):
        """Every cube face in model space at rest: corners (n,4,3), normals, bone, cube index, face name, uv corners."""
        self.quad, self.nrm, self.qb, self.qc, self.qf, self.uv, self.box = [], [], [], [], [], [], []
        ci = 0
        for bi, b in enumerate(self.bones):
            for c in b.get("cubes", []):
                s = np.array(c["size"], float)
                o = np.array([-(c["origin"][0] + s[0]), c["origin"][1], c["origin"][2]], float)
                p = c.get("pivot", [0, 0, 0]); r = c.get("rotation", [0, 0, 0])
                p = np.array([-p[0], p[1], p[2]], float)
                R = rzyx(np.radians(-r[0]), np.radians(-r[1]), np.radians(r[2]))
                self.box.append((R @ (o + s / 2 - p) + p, s / 2, R, bi, c))
                for f in FACES:
                    if not isinstance(c["uv"], dict) or f not in c["uv"]:
                        continue
                    q = np.array([R @ (o + s * np.array(k) - p) + p for k in CORNERS[f]])
                    u, v = c["uv"][f]["uv"]; us, vs = c["uv"][f]["uv_size"]
                    self.quad.append(q); self.nrm.append(R @ np.array(NORMALS[f], float)); self.qb.append(bi); self.qc.append(ci); self.qf.append(f)
                    self.uv.append([(u + us, v), (u, v), (u, v + vs), (u + us, v + vs)])
                ci += 1
        self.quad = np.array(self.quad); self.nrm = np.array(self.nrm); self.qb = np.array(self.qb); self.qc = np.array(self.qc); self.uv = np.array(self.uv, float)

    def matrices(self, rot, pos=None):
        """World matrices of the bones: rot = {bone: (x, y, z) degrees as in the animation file}, pos = {bone: px}."""
        W = [None] * len(self.names)
        for i, n in enumerate(self.names):
            M = np.eye(4)
            r = rot.get(n, (0, 0, 0)); p = (pos or {}).get(n, (0, 0, 0))
            R = rzyx(np.radians(-r[0]), np.radians(-r[1]), np.radians(r[2]))
            t = np.array([-p[0], p[1], p[2]], float)
            M[:3, :3] = R
            M[:3, 3] = t + self.pivot[i] - R @ self.pivot[i]
            W[i] = M if self.parent[i] < 0 else W[self.parent[i]] @ M
        return W

    def point(self, W, bone, p):
        """A rest-pose model point carried by a bone (px)."""
        return (W[self.at[bone]] @ np.append(np.asarray(p, float), 1))[:3]

    def render(self, W, yaw=35, pitch=12, size=(420, 300), span=60 * 16, center=(0, 110, 60), tex=None, glow=None, bg=(120, 70, 60)):
        w, h = size
        V = np.stack(W)[self.qb]
        q = np.einsum("nij,nkj->nki", V[:, :3, :3], self.quad) + V[:, None, :3, 3]
        n = np.einsum("nij,nj->ni", V[:, :3, :3], self.nrm)
        a, b = np.radians(yaw), np.radians(pitch)
        # the camera looks from the front (-z) turned by yaw
        Ry = np.array([[np.cos(a), 0, np.sin(a)], [0, 1, 0], [-np.sin(a), 0, np.cos(a)]])
        Rx = np.array([[1, 0, 0], [0, np.cos(b), -np.sin(b)], [0, np.sin(b), np.cos(b)]])
        C = Rx @ Ry
        p = (q - np.array(center, float)) @ C.T
        s = w / span
        scr = np.empty(q.shape[:2] + (5,), np.float32)
        scr[..., 0] = w / 2 - p[..., 0] * s; scr[..., 1] = h / 2 - p[..., 1] * s; scr[..., 2] = p[..., 2]
        tw, th = tex.shape[1], tex.shape[0]
        k = np.array([tw / self.g["description"]["texture_width"], th / self.g["description"]["texture_height"]])
        scr[..., 3:] = self.uv * k
        L = np.array([0.35, 0.85, -0.4]); L /= np.linalg.norm(L)
        sh = (0.62 + 0.45 * np.clip(n @ L, -0.6, 1)).astype(np.float32)
        img = np.empty((h, w, 3), np.uint8); img[:] = bg
        gy = int(h / 2 + (center[1]) * s * np.cos(b))
        if 0 <= gy < h:
            img[gy:] = (img[gy:] * 0.8).astype(np.uint8)
        z = np.full((h, w), 1e9, np.float32)
        f = lambda x: np.ascontiguousarray(x).ctypes.data_as(ctypes.c_void_p)
        scr = np.ascontiguousarray(scr); tex = np.ascontiguousarray(tex); glow = np.ascontiguousarray(glow)
        LIB.draw(len(scr), f(scr), f(sh), f(tex), f(glow), tw, th, w, h, f(img), f(z))
        return Image.fromarray(img)


def textures(skin=None, glow=None):
    d = os.path.join(RES, "textures", "entity")
    return (np.array(Image.open(skin or os.path.join(d, "varkhun.png")).convert("RGBA")), np.array(Image.open(glow or os.path.join(d, "varkhun_glowmask.png")).convert("RGBA")))


class Clips:
    """The delivered clips (animation.json): sampled with Catmull-Rom between their keys."""
    def __init__(self, path=None):
        a = json.load(open(path or os.path.join(RES, "animations", "varkhun.animation.json")))["animations"]
        self.c = {k.split(".")[-1]: v for k, v in a.items()}

    def length(self, clip):
        return self.c[clip]["animation_length"]

    def loops(self, clip):
        return self.c[clip].get("loop") is True

    def at(self, clip, t):
        c = self.c[clip]; out = ({}, {})
        L = c["animation_length"]
        t = t % L if self.loops(clip) else min(max(t, 0), L)
        for b, ch in c["bones"].items():
            for k, name in ((0, "rotation"), (1, "position")):
                v = ch.get(name)
                if v is None:
                    continue
                if not isinstance(v, dict):
                    out[k][b] = np.array(v, float); continue
                if not hasattr(self, "_k"):
                    self._k = {}
                key = (clip, b, name)
                if key not in self._k:
                    ts = np.array([float(x) for x in v]); vs = np.array([x if not isinstance(x, dict) else x.get("post", x.get("vector")) for x in v.values()], float)
                    self._k[key] = (ts, vs)
                ts, vs = self._k[key]
                i = int(np.clip(np.searchsorted(ts, t) - 1, 0, max(0, len(ts) - 2)))
                if len(ts) == 1:
                    out[k][b] = vs[0]; continue
                u = np.clip((t - ts[i]) / (ts[i + 1] - ts[i]), 0, 1)
                p0, p1, p2, p3 = vs[max(i - 1, 0)], vs[i], vs[i + 1], vs[min(i + 2, len(ts) - 1)]
                out[k][b] = 0.5 * (2 * p1 + (p2 - p0) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u * u + (3 * p1 - p0 - 3 * p2 + p3) * u ** 3)
        return out


def sheet(imgs, cols, path, labels=None):
    from PIL import ImageDraw
    w, h = imgs[0].size; rows = (len(imgs) + cols - 1) // cols
    o = Image.new("RGB", (w * cols, h * rows))
    for k, i in enumerate(imgs):
        o.paste(i, ((k % cols) * w, (k // cols) * h))
        if labels:
            ImageDraw.Draw(o).text(((k % cols) * w + 4, (k // cols) * h + 3), labels[k], fill=(255, 240, 160))
    o.save(path, quality=88)
