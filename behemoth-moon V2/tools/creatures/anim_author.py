"""
v2.26.0 - authoring of the Legion's clips in the mod's copy of a GLB (Alexandre 12/12: the run, the cuts, the grip,
the block are not right). A clip is written from key poses; a key pose is the delivered rest pose of a base clip changed
by rotations given in model space (+X the creature's left, +Y up, +Z ahead), weapon placements solved with two-bone
IK for the arms and the legs, and pelvis moves. Between keys, each bone is slerped with an easing per segment.
The delivered files are never touched: the importer copies them, then calls the species' authoring function.
"""
import json
import struct

import numpy as np

import glb_preview as gp


# ---------------------------------------------------------------- small maths

def qnorm(q):
    q = np.asarray(q, float)
    return q / np.linalg.norm(q)


def q2m(q):
    return gp.quat_mat(qnorm(q))


def m2q(m):
    m = np.asarray(m, float)
    t = np.trace(m)
    if t > 0:
        s = np.sqrt(t + 1.0) * 2
        w, x, y, z = 0.25 * s, (m[2, 1] - m[1, 2]) / s, (m[0, 2] - m[2, 0]) / s, (m[1, 0] - m[0, 1]) / s
    elif m[0, 0] > m[1, 1] and m[0, 0] > m[2, 2]:
        s = np.sqrt(1.0 + m[0, 0] - m[1, 1] - m[2, 2]) * 2
        w, x, y, z = (m[2, 1] - m[1, 2]) / s, 0.25 * s, (m[0, 1] + m[1, 0]) / s, (m[0, 2] + m[2, 0]) / s
    elif m[1, 1] > m[2, 2]:
        s = np.sqrt(1.0 + m[1, 1] - m[0, 0] - m[2, 2]) * 2
        w, x, y, z = (m[0, 2] - m[2, 0]) / s, (m[0, 1] + m[1, 0]) / s, 0.25 * s, (m[1, 2] + m[2, 1]) / s
    else:
        s = np.sqrt(1.0 + m[2, 2] - m[0, 0] - m[1, 1]) * 2
        w, x, y, z = (m[1, 0] - m[0, 1]) / s, (m[0, 2] + m[2, 0]) / s, (m[1, 2] + m[2, 1]) / s, 0.25 * s
    return qnorm([x, y, z, w])


def rot(axis, deg):
    return q2m(gp.axis_angle(axis, deg))


def euler(x=0.0, y=0.0, z=0.0):
    """Model-space rotation: about X (pitch: + tips the top backward... see below), then Z (roll), then Y (yaw)."""
    return rot((0, 1, 0), y) @ rot((0, 0, 1), z) @ rot((1, 0, 0), x)


def between(a, b):
    """The smallest rotation taking direction a onto direction b."""
    a = np.asarray(a, float) / np.linalg.norm(a)
    b = np.asarray(b, float) / np.linalg.norm(b)
    v = np.cross(a, b)
    c = float(np.dot(a, b))
    if c < -0.999999:
        ax = np.cross(a, [1, 0, 0])
        if np.linalg.norm(ax) < 1e-6:
            ax = np.cross(a, [0, 1, 0])
        return rot(ax, 180.0)
    vx = np.array([[0, -v[2], v[1]], [v[2], 0, -v[0]], [-v[1], v[0], 0]])
    return np.eye(3) + vx + vx @ vx * (1.0 / (1.0 + c))


def frame(forward, up_hint):
    """A rotation whose +Y is 'forward' (a bone's length) and whose +Z leans toward up_hint."""
    y = np.asarray(forward, float); y /= np.linalg.norm(y)
    z = np.asarray(up_hint, float) - y * np.dot(up_hint, y); z /= np.linalg.norm(z)
    x = np.cross(y, z)
    return np.column_stack([x, y, z])


def unit(v):
    v = np.asarray(v, float)
    return v / np.linalg.norm(v)


# ---------------------------------------------------------------- the rig

class Rig:
    def __init__(self, path):
        self.path = path
        b = bytearray(open(path, "rb").read())
        n = struct.unpack("<I", b[12:16])[0]
        self.j = json.loads(b[20:20 + n])
        ln = struct.unpack("<I", b[20 + n:24 + n])[0]
        self.bin = bytearray(b[28 + n:28 + n + ln])
        self.names = [nd.get("name") for nd in self.j["nodes"]]
        self.parent = {}
        for i, nd in enumerate(self.j["nodes"]):
            for c in nd.get("children", []):
                self.parent[c] = i
        self.roots = self.j["scenes"][self.j.get("scene", 0)]["nodes"]

    def idx(self, name):
        return self.names.index(name)

    def clip_names(self):
        return [a["name"] for a in self.j["animations"]]

    def duration(self, clip):
        a = [a for a in self.j["animations"] if a["name"] == clip][0]
        return max(float(gp.acc(self.j, bytes(self.bin), s["input"])[:, 0].max()) for s in a["samplers"])

    def local(self, clip, t):
        """[translation, rotation (x y z w), scale] of every node at t of a clip."""
        trs = gp.local_trs(self.j, bytes(self.bin), clip, t)
        return [[np.array(a, float), qnorm(b), np.array(c, float)] for a, b, c in trs]

    def world(self, trs):
        """World 4x4 of every node (rotation without scale: the Legion's bones are not scaled)."""
        out = [None] * len(trs)

        def walk(i, parent):
            t_, r_, s_ = trs[i]
            m = np.eye(4)
            m[:3, :3] = q2m(r_) @ np.diag(s_)
            m[:3, 3] = t_
            out[i] = parent @ m
            for c in self.j["nodes"][i].get("children", []):
                walk(c, out[i])

        for r in self.roots:
            walk(r, np.eye(4))
        return out

    # ---- pose editing (always on a copy, the parents first)

    def turn(self, trs, bone, R):
        """Turns a bone (and what hangs on it) by R about its joint, R in model space at the current pose."""
        i = self.idx(bone)
        w = self.world(trs)
        Wi = w[i][:3, :3]
        trs[i][1] = qnorm(gp.qmul(trs[i][1], m2q(Wi.T @ R @ Wi)))

    def set_world_rot(self, trs, bone, Rw):
        i = self.idx(bone)
        w = self.world(trs)
        P = w[self.parent[i]][:3, :3] if i in self.parent else np.eye(3)
        trs[i][1] = m2q(P.T @ Rw)

    def move(self, trs, bone, d):
        """Moves a bone's joint by d in model space."""
        i = self.idx(bone)
        w = self.world(trs)
        P = w[self.parent[i]][:3, :3] if i in self.parent else np.eye(3)
        trs[i][0] = trs[i][0] + P.T @ np.asarray(d, float)

    def pos(self, trs, bone):
        return self.world(trs)[self.idx(bone)][:3, 3].copy()

    def wrot(self, trs, bone):
        return self.world(trs)[self.idx(bone)][:3, :3].copy()

    def ik(self, trs, upper, lower, end, target, pole):
        """Two-bone IK: the end joint onto target, the middle joint bent toward the pole direction."""
        w = self.world(trs)
        iu, il, ie = self.idx(upper), self.idx(lower), self.idx(end)
        S = w[iu][:3, 3]
        l1 = float(np.linalg.norm(trs[il][0] * trs[iu][2]))
        l2 = float(np.linalg.norm(trs[ie][0] * trs[il][2]))
        T = np.asarray(target, float)
        d = T - S
        dist = float(np.linalg.norm(d))
        dist = min(max(dist, abs(l1 - l2) + 1e-4), l1 + l2 - 1e-4)
        dn = d / np.linalg.norm(d)
        cos_a = (l1 * l1 + dist * dist - l2 * l2) / (2 * l1 * dist)
        a = np.arccos(np.clip(cos_a, -1, 1))
        p = np.asarray(pole, float) - dn * np.dot(pole, dn)
        p = p / np.linalg.norm(p)
        E = S + dn * np.cos(a) * l1 + p * np.sin(a) * l1
        Tr = S + dn * dist
        # upper bone: its child offset onto S->E (smallest turn from where it is: keeps its roll)
        Wu = w[iu][:3, :3]
        cur = Wu @ (trs[il][0] / np.linalg.norm(trs[il][0]))
        self.turn(trs, upper, between(cur, E - S))
        w = self.world(trs)
        Wl = w[il][:3, :3]
        cur = Wl @ (trs[ie][0] / np.linalg.norm(trs[ie][0]))
        self.turn(trs, lower, between(cur, Tr - E))
        return E

    def roll_toward(self, trs, upper, lower, pole):
        """Turns the bend plane of a solved chain about its own axis so the middle joint points to the pole."""
        pass


# ---------------------------------------------------------------- writing a clip

def ease(kind, f):
    if kind == "in":
        return f * f
    if kind == "out":
        return 1 - (1 - f) * (1 - f)
    if kind == "lin":
        return f
    return f * f * (3 - 2 * f)


def sample(keys, t, loop_len=None):
    """keys: [(time, trs, easing to the next)]. Slerp / lerp per node between the two keys around t."""
    if loop_len:
        t = t % loop_len
    for (t0, p0, e), (t1, p1, _) in zip(keys, keys[1:]):
        if t0 <= t <= t1:
            f = 0.0 if t1 == t0 else ease(e, (t - t0) / (t1 - t0))
            out = []
            for a, b in zip(p0, p1):
                out.append([a[0] + (b[0] - a[0]) * f, qnorm(gp.slerp(a[1], b[1], f)), a[2] + (b[2] - a[2]) * f])
            return out
    return [[a.copy(), b.copy(), c.copy()] for a, b, c in keys[-1][1]]


def write_clip(rig, name, keys, duration, fps=30, bones=None):
    """Writes (or replaces) a clip: every joint of the skin (or the bones given) keyed at fps."""
    j, bin_ = rig.j, rig.bin
    j["animations"] = [a for a in j["animations"] if a["name"] != name]
    if bones is None:
        skin = j["skins"][0]
        bones = sorted(set(skin["joints"]))
    times = np.arange(0.0, duration + 1e-6, 1.0 / fps, dtype=np.float32)
    if times[-1] < duration - 1e-4:
        times = np.append(times, np.float32(duration))
    frames = [sample(keys, float(t)) for t in times]

    def push(arr, typ, extra=None):
        while len(bin_) % 4:
            bin_.append(0)
        off = len(bin_)
        data = np.ascontiguousarray(arr, dtype=np.float32).tobytes()
        bin_.extend(data)
        j["bufferViews"].append({"buffer": 0, "byteOffset": off, "byteLength": len(data)})
        a = {"bufferView": len(j["bufferViews"]) - 1, "componentType": 5126, "count": len(arr), "type": typ}
        if extra:
            a.update(extra)
        j["accessors"].append(a)
        return len(j["accessors"]) - 1

    tin = push(times, "SCALAR", {"min": [float(times[0])], "max": [float(times[-1])]})
    ends = np.array([0.0, times[-1]], dtype=np.float32)
    tin2 = push(ends, "SCALAR", {"min": [0.0], "max": [float(times[-1])]})
    anim = {"name": name, "channels": [], "samplers": []}
    for node in bones:
        for k, path, typ in ((0, "translation", "VEC3"), (1, "rotation", "VEC4"), (2, "scale", "VEC3")):
            vals = np.array([fr[node][k] for fr in frames], dtype=np.float32)
            if path == "rotation":
                # one hemisphere along the track (no flips in the slerp of the mod)
                for q in range(1, len(vals)):
                    if np.dot(vals[q], vals[q - 1]) < 0:
                        vals[q] = -vals[q]
            if np.abs(vals - vals[0]).max() < 1e-5:
                # a channel that does not move: two keys only (the files stay light)
                out = push(np.array([vals[0], vals[0]], dtype=np.float32), typ)
                anim["samplers"].append({"input": tin2, "output": out, "interpolation": "LINEAR"})
                anim["channels"].append({"sampler": len(anim["samplers"]) - 1, "target": {"node": node, "path": path}})
                continue
            out = push(vals, typ)
            anim["samplers"].append({"input": tin, "output": out, "interpolation": "LINEAR"})
            anim["channels"].append({"sampler": len(anim["samplers"]) - 1, "target": {"node": node, "path": path}})
    j["animations"].append(anim)


def set_channel_constant(rig, bone, path, value, clips=None):
    """Every clip (or the ones given): the bone's channel held at one value (the weapon's grip in the hand)."""
    j, bin_ = rig.j, rig.bin
    node = rig.idx(bone)
    v = np.array(value, dtype=np.float32)
    for a in j["animations"]:
        if clips is not None and a["name"] not in clips:
            continue
        for ch in a["channels"]:
            if ch["target"]["node"] == node and ch["target"]["path"] == path:
                s = a["samplers"][ch["sampler"]]
                n = j["accessors"][s["input"]]["count"]
                while len(bin_) % 4:
                    bin_.append(0)
                off = len(bin_)
                data = np.ascontiguousarray(np.tile(v, (n, 1)), dtype=np.float32).tobytes()
                bin_.extend(data)
                j["bufferViews"].append({"buffer": 0, "byteOffset": off, "byteLength": len(data)})
                j["accessors"].append({"bufferView": len(j["bufferViews"]) - 1, "componentType": 5126, "count": n,
                                       "type": "VEC4" if path == "rotation" else "VEC3"})
                s["output"] = len(j["accessors"]) - 1
    nd = j["nodes"][node]
    nd[path] = [float(x) for x in v]


def compact(rig):
    """Takes out of the buffer the views no accessor, image nor mesh uses any more (the replaced clips)."""
    j = rig.j
    used_acc = set()
    for a in j.get("animations", []):
        for sm in a["samplers"]:
            used_acc.add(sm["input"])
            used_acc.add(sm["output"])
    for m in j.get("meshes", []):
        for pr in m["primitives"]:
            used_acc.update(pr["attributes"].values())
            if "indices" in pr:
                used_acc.add(pr["indices"])
            for tg in pr.get("targets", []):
                used_acc.update(tg.values())
    for sk in j.get("skins", []):
        if "inverseBindMatrices" in sk:
            used_acc.add(sk["inverseBindMatrices"])
    used_views = {j["accessors"][i]["bufferView"] for i in used_acc if "bufferView" in j["accessors"][i]}
    used_views.update(im["bufferView"] for im in j.get("images", []) if "bufferView" in im)
    # new accessors and views, in order
    acc_map, new_acc = {}, []
    for i in sorted(used_acc):
        acc_map[i] = len(new_acc)
        new_acc.append(j["accessors"][i])
    view_map, new_views, out = {}, [], bytearray()
    for v in sorted(used_views):
        bv = dict(j["bufferViews"][v])
        while len(out) % 4:
            out.append(0)
        start = bv.get("byteOffset", 0)
        data = rig.bin[start:start + bv["byteLength"]]
        bv["byteOffset"] = len(out)
        out.extend(data)
        view_map[v] = len(new_views)
        new_views.append(bv)
    for a in new_acc:
        if "bufferView" in a:
            a["bufferView"] = view_map[a["bufferView"]]
    for an in j.get("animations", []):
        for sm in an["samplers"]:
            sm["input"], sm["output"] = acc_map[sm["input"]], acc_map[sm["output"]]
    for m in j.get("meshes", []):
        for pr in m["primitives"]:
            pr["attributes"] = {k: acc_map[v] for k, v in pr["attributes"].items()}
            if "indices" in pr:
                pr["indices"] = acc_map[pr["indices"]]
            if "targets" in pr:
                pr["targets"] = [{k: acc_map[v] for k, v in tg.items()} for tg in pr["targets"]]
    for sk in j.get("skins", []):
        if "inverseBindMatrices" in sk:
            sk["inverseBindMatrices"] = acc_map[sk["inverseBindMatrices"]]
    for im in j.get("images", []):
        if "bufferView" in im:
            im["bufferView"] = view_map[im["bufferView"]]
    j["accessors"], j["bufferViews"] = new_acc, new_views
    rig.bin = out


def save(rig):
    compact(rig)
    j, bin_ = rig.j, rig.bin
    while len(bin_) % 4:
        bin_.append(0)
    j["buffers"][0]["byteLength"] = len(bin_)
    js = json.dumps(j, separators=(",", ":")).encode()
    js += b" " * ((4 - len(js) % 4) % 4)
    out = bytearray(b"glTF") + struct.pack("<I", 2) + b"\0\0\0\0" + struct.pack("<I", len(js)) + b"JSON" + js \
        + struct.pack("<I", len(bin_)) + b"BIN\0" + bin_
    out[8:12] = struct.pack("<I", len(out))
    open(rig.path, "wb").write(out)


def copy(trs):
    return [[a.copy(), b.copy(), c.copy()] for a, b, c in trs]
