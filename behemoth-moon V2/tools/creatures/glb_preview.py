"""
Offline preview of a creature GLB posed like the mod poses it (same TRS / skinning rules as client/glb/GlbPose):
orthographic front / side / top views, faces shaded by their normal and tinted by the colour texture.

    python3 tools/creatures/glb_preview.py <file.glb> <clip> <time s> <out.png> [--fix <corrections.json>]
"""
import io
import json
import struct
import sys

import numpy as np
from PIL import Image, ImageDraw


def load(path):
    b = open(path, "rb").read()
    n = struct.unpack("<I", b[12:16])[0]
    j = json.loads(b[20:20 + n])
    return j, b[20 + n + 8:]


def acc(j, bn, i):
    a = j["accessors"][i]
    bv = j["bufferViews"][a["bufferView"]]
    off = bv.get("byteOffset", 0) + a.get("byteOffset", 0)
    comps = {"SCALAR": 1, "VEC2": 2, "VEC3": 3, "VEC4": 4, "MAT4": 16}[a["type"]]
    dt = {5126: "<f4", 5123: "<u2", 5121: "u1", 5125: "<u4"}[a["componentType"]]
    arr = np.frombuffer(bn, dtype=dt, count=a["count"] * comps, offset=off).reshape(-1, comps).astype(np.float64)
    if a.get("normalized") and a["componentType"] == 5121:
        arr /= 255.0
    return arr


def quat_mat(q):
    x, y, z, w = q
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)],
                     [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)],
                     [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def slerp(a, b, f):
    a = np.array(a, float); b = np.array(b, float)
    d = np.dot(a, b)
    if d < 0:
        b, d = -b, -d
    if d > 0.9995:
        r = a + (b - a) * f
    else:
        th = np.arccos(d)
        r = (np.sin((1 - f) * th) * a + np.sin(f * th) * b) / np.sin(th)
    return r / np.linalg.norm(r)


def qmul(a, b):
    ax, ay, az, aw = a
    bx, by, bz, bw = b
    return [aw * bx + ax * bw + ay * bz - az * by, aw * by - ax * bz + ay * bw + az * bx,
            aw * bz + ax * by - ay * bx + az * bw, aw * bw - ax * bx - ay * by - az * bz]


def axis_angle(axis, deg):
    axis = np.array(axis, float) / np.linalg.norm(axis)
    h = np.radians(deg) / 2
    return list(axis * np.sin(h)) + [np.cos(h)]


def correction_axis(j, node, axis):
    """'child': the bone's own length (its first child's offset); otherwise a local vector."""
    if axis == "child":
        c = j["nodes"][node]["children"][0]
        return j["nodes"][c].get("translation", [0, 1, 0])
    return axis


def local_trs(j, bn, clip, t):
    """Local translation / rotation / scale of every node at time t of a clip (no corrections)."""
    return pose(j, bn, clip, t, (), local_only=True)


def pose(j, bn, clip, t, fixes=(), local_only=False):
    trs = []
    for n in j["nodes"]:
        trs.append([list(n.get("translation", [0, 0, 0])), list(n.get("rotation", [0, 0, 0, 1])), list(n.get("scale", [1, 1, 1]))])
    for a in j.get("animations", []):
        if a.get("name") != clip:
            continue
        for ch in a["channels"]:
            s = a["samplers"][ch["sampler"]]
            times = acc(j, bn, s["input"])[:, 0]
            vals = acc(j, bn, s["output"])
            path = ch["target"]["path"]
            if path == "weights":
                continue
            k = np.searchsorted(times, t) - 1
            k = max(0, min(k, len(times) - 1))
            k2 = min(k + 1, len(times) - 1)
            f = 0 if k2 == k or s.get("interpolation") == "STEP" else (t - times[k]) / (times[k2] - times[k])
            f = min(max(f, 0), 1)
            if t <= times[0]:
                k = k2 = 0; f = 0
            node = ch["target"]["node"]
            if path == "rotation":
                trs[node][1] = list(slerp(vals[k], vals[k2], f))
            else:
                trs[node][0 if path == "translation" else 2] = list(vals[k] + (vals[k2] - vals[k]) * f)
    if local_only:
        return trs
    names = [n.get("name") for n in j["nodes"]]
    dur = max((acc(j, bn, sm["input"])[:, 0].max() for a in j.get("animations", []) if a.get("name") == clip for sm in a["samplers"]), default=1)
    for fx in fixes:
        if clip not in fx["clips"]:
            continue
        w = 1.0
        if fx.get("ramp", {}).get(clip) == "in":
            w = min(1.0, t / dur)
        elif fx.get("ramp", {}).get(clip) == "out":
            w = 1.0 - min(1.0, t / dur)
        node = names.index(fx["bone"])
        trs[node][1] = qmul(trs[node][1], axis_angle(correction_axis(j, node, fx["axis"]), fx["angle"] * w))
    world = [None] * len(j["nodes"])

    def walk(i, parent):
        t_, r_, s_ = trs[i]
        m = np.eye(4)
        m[:3, :3] = quat_mat(r_) @ np.diag(s_)
        m[:3, 3] = t_
        world[i] = parent @ m
        for c in j["nodes"][i].get("children", []):
            walk(c, world[i])

    roots = j["scenes"][j.get("scene", 0)]["nodes"]
    for r in roots:
        walk(r, np.eye(4))
    return world


def mesh_triangles(j, bn, world):
    out = []
    texs = {}
    for ni, n in enumerate(j["nodes"]):
        if "mesh" not in n:
            continue
        for p in j["meshes"][n["mesh"]]["primitives"]:
            at = p["attributes"]
            pos = acc(j, bn, at["POSITION"])
            if "JOINTS_0" in at and "skin" in n:
                sk = j["skins"][n["skin"]]
                ibm = acc(j, bn, sk["inverseBindMatrices"]).reshape(-1, 4, 4).transpose(0, 2, 1)
                jm = np.array([world[jn] @ ibm[k] for k, jn in enumerate(sk["joints"])])
                J = acc(j, bn, at["JOINTS_0"]).astype(int)
                W = acc(j, bn, at["WEIGHTS_0"])
                hp = np.c_[pos, np.ones(len(pos))]
                v = np.zeros((len(pos), 4))
                for c in range(4):
                    v += W[:, c:c + 1] * np.einsum("nij,nj->ni", jm[J[:, c]], hp)
                v = v[:, :3]
            else:
                hp = np.c_[pos, np.ones(len(pos))]
                v = (world[ni] @ hp.T).T[:, :3]
            idx = acc(j, bn, p["indices"]).astype(int).reshape(-1, 3)
            uv = acc(j, bn, at["TEXCOORD_0"]) if "TEXCOORD_0" in at else np.zeros((len(pos), 2))
            mat = j["materials"][p["material"]]
            pbr = mat.get("pbrMetallicRoughness", {})
            if "baseColorTexture" not in pbr:
                # v2.25.0 - a plain material (the Titan's metals): its colour factor, as the mod draws it
                f = pbr.get("baseColorFactor", [1, 1, 1, 1])
                col = np.array([int(255 * min(1.0, c ** (1 / 2.2))) for c in f[:3]])
                idx = acc(j, bn, p["indices"]).astype(int).reshape(-1, 3)
                for a, b, c in idx:
                    out.append((v[[a, b, c]], col))
                continue
            ti = pbr["baseColorTexture"]["index"]
            if ti not in texs:
                im = j["images"][j["textures"][ti]["source"]]
                bv = j["bufferViews"][im["bufferView"]]
                texs[ti] = np.asarray(Image.open(io.BytesIO(bn[bv.get("byteOffset", 0):bv.get("byteOffset", 0) + bv["byteLength"]])).convert("RGB"))
            tex = texs[ti]
            for a, b, c in idx:
                u = uv[[a, b, c]].mean(0)
                col = tex[int(min(max(u[1], 0), 0.999) * tex.shape[0]), int(min(max(u[0], 0), 0.999) * tex.shape[1])]
                out.append((v[[a, b, c]], col))
    return out


def render(tris, axes, size=360):
    """axes: (horizontal axis index, sign, vertical axis index, sign, depth axis index, depth sign)"""
    h, hs, vv, vs, d, ds = axes
    pts = np.concatenate([t[0] for t in tris])
    lo, hi = pts.min(0), pts.max(0)
    span = max(hi[h] - lo[h], hi[vv] - lo[vv]) * 1.1
    cx, cy = (lo[h] + hi[h]) / 2, (lo[vv] + hi[vv]) / 2
    img = Image.new("RGB", (size, size), (40, 46, 52))
    dr = ImageDraw.Draw(img)
    order = sorted(tris, key=lambda t: ds * t[0][:, d].mean())
    for tri, col in order:
        n = np.cross(tri[1] - tri[0], tri[2] - tri[0])
        ln = np.linalg.norm(n)
        shade = 0.55 + 0.45 * abs(n[d]) / ln if ln > 0 else 0.6
        poly = [((p[h] - cx) * hs / span * size + size / 2, -(p[vv] - cy) * vs / span * size + size / 2) for p in tri]
        dr.polygon(poly, fill=tuple(int(c * shade) for c in col))
    return img


def main():
    path, clip, t, out = sys.argv[1], sys.argv[2], float(sys.argv[3]), sys.argv[4]
    j, bn = load(path)
    fixes = json.load(open(sys.argv[6])) if len(sys.argv) > 6 and sys.argv[5] == "--fix" else []
    tris = mesh_triangles(j, bn, pose(j, bn, clip, t, fixes))
    views = [render(tris, (0, 1, 1, 1, 2, 1)),     # front (+Z towards viewer)
             render(tris, (2, -1, 1, 1, 0, 1)),    # side
             render(tris, (0, 1, 2, -1, 1, 1))]    # top
    o = Image.new("RGB", (360 * 3, 360))
    for i, v in enumerate(views):
        o.paste(v, (i * 360, 0))
    o.save(out)


if __name__ == "__main__":
    main()
