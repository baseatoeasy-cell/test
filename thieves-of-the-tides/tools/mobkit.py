"""Model + texture kit for the humanoid mobs: part/cube descriptions, UV packing, face painting, Java export, preview."""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from art import Scene, box_quads, mix, ramp, rot_x, rot_y, rot_z, shade, translate  # noqa: E402

S = 2          # texture pixels per texel
TEX = 128      # logical texture size


class Cube:
    def __init__(self, name, x, y, z, w, h, d, grow=0.0, uv=None, mat=None):
        self.name, self.x, self.y, self.z, self.w, self.h, self.d = name, x, y, z, w, h, d
        self.grow = grow if isinstance(grow, tuple) else (grow, grow, grow)
        self.uv = uv
        self.mat = mat or name


class Part:
    def __init__(self, name, parent, pivot=(0, 0, 0), rot=(0, 0, 0), cubes=()):
        self.name, self.parent, self.pivot, self.rot, self.cubes = name, parent, pivot, rot, list(cubes)


def base_parts(jacket=0.3, boots=0.3, hat=0.5):
    return [
        Part("head", None, (0, 0, 0), cubes=[Cube("head", -4, -8, -4, 8, 8, 8, uv=(0, 0))]),
        Part("hat", None, (0, 0, 0), cubes=[Cube("hat", -4, -8, -4, 8, 8, 8, hat, uv=(32, 0))]),
        Part("body", None, (0, 0, 0), cubes=[Cube("body", -4, 0, -2, 8, 12, 4, uv=(16, 16)), Cube("jacket", -4, 0, -2, 8, 12, 4, jacket, uv=(16, 32))]),
        Part("right_arm", None, (-5, 2, 0), cubes=[Cube("right_arm", -3, -2, -2, 4, 12, 4, uv=(40, 16)), Cube("right_sleeve", -3, -2, -2, 4, 12, 4, jacket, uv=(40, 32))]),
        Part("left_arm", None, (5, 2, 0), cubes=[Cube("left_arm", -1, -2, -2, 4, 12, 4, uv=(32, 48)), Cube("left_sleeve", -1, -2, -2, 4, 12, 4, jacket, uv=(48, 48))]),
        Part("right_leg", None, (-1.9, 12, 0), cubes=[Cube("right_leg", -2, 0, -2, 4, 12, 4, uv=(0, 16)), Cube("right_boot", -2, 0, -2, 4, 12, 4, boots, uv=(0, 32))]),
        Part("left_leg", None, (1.9, 12, 0), cubes=[Cube("left_leg", -2, 0, -2, 4, 12, 4, uv=(16, 48)), Cube("left_boot", -2, 0, -2, 4, 12, 4, boots, uv=(0, 48))]),
    ]


def pack(parts):
    """Gives every cube without a fixed UV a place in the free part of the texture (right of and below the 64x64 skin)."""
    todo = [c for p in parts for c in p.cubes if c.uv is None]
    todo.sort(key=lambda c: -(c.d + c.h))
    regions = [[64, 0, 128, 64], [0, 64, 128, 128]]
    shelves = []  # (region index, x cursor, y, height)
    cursor = [(r[0], r[1], 0) for r in regions]
    for c in todo:
        w, h = 2 * c.d + 2 * c.w, c.d + c.h
        w, h = max(w, 1), max(h, 1)
        placed = False
        for sh in shelves:
            ri, x, y, sh_h = sh
            if h <= sh_h and x + w <= regions[ri][2]:
                c.uv = (x, y)
                sh[1] = x + w
                placed = True
                break
        if placed:
            continue
        for ri, r in enumerate(regions):
            y = r[1] + sum(s[3] for s in shelves if s[0] == ri)
            if y + h <= r[3] and r[0] + w <= r[2]:
                shelves.append([ri, r[0] + w, y, h])
                c.uv = (r[0], y)
                placed = True
                break
        if not placed:
            raise RuntimeError("texture full: " + c.name)


class Face:
    def __init__(self, skin, x0, y0, w, h, flip=False):
        self.skin, self.x0, self.y0, self.W, self.H, self.flip = skin, x0 * S, y0 * S, w * S, h * S, flip

    def put(self, x, y, c):
        x, y = int(x), int(y)
        if 0 <= x < self.W and 0 <= y < self.H and c is not None:
            if self.flip:
                x = self.W - 1 - x
            self.skin.px[self.x0 + x, self.y0 + y] = (c[0], c[1], c[2], c[3] if len(c) > 3 else 255)

    def get(self, x, y):
        if self.flip:
            x = self.W - 1 - x
        return self.skin.px[self.x0 + int(x), self.y0 + int(y)]

    def fill(self, c):
        self.rect(0, 0, self.W, self.H, c)

    def rect(self, x0, y0, x1, y1, c):
        for y in range(int(y0), int(y1)):
            for x in range(int(x0), int(x1)):
                self.put(x, y, c(x, y) if callable(c) else c)

    def clear(self, x0=0, y0=0, x1=None, y1=None):
        self.rect(x0, y0, self.W if x1 is None else x1, self.H if y1 is None else y1, (0, 0, 0, 0))

    def rows(self, lines, palette, ox=0, oy=0):
        for j, line in enumerate(lines):
            for i, ch in enumerate(line):
                if ch in palette and palette[ch] is not None:
                    self.put(ox + i, oy + j, palette[ch])


class Skin:
    def __init__(self, parts):
        self.img = Image.new("RGBA", (TEX * S, TEX * S), (0, 0, 0, 0))
        self.px = self.img.load()
        self.cubes = {c.name: c for p in parts for c in p.cubes}
        self.faces = []
        self.rng = np.random.default_rng(5)

    def has(self, cube):
        return cube in self.cubes

    def f(self, cube, face):
        c = self.cubes[cube]
        u, v = c.uv
        w, h, d = c.w, c.h, c.d
        spec = {
            "top": (u + d, v, w, d, False), "bottom": (u + d + w, v, w, d, False),
            "right": (u, v + d, d, h, True), "front": (u + d, v + d, w, h, False),
            "left": (u + d + w, v + d, d, h, False), "back": (u + d + w + d, v + d, w, h, False),
        }[face]
        fc = Face(self, spec[0], spec[1], spec[2], spec[3], spec[4])
        self.faces.append((fc, face))
        return fc

    def all(self, cube, fn, faces=("front", "back", "left", "right", "top", "bottom")):
        for name in faces:
            fn(self.f(cube, name), name)

    def noise(self, c, amt=4):
        d = int(self.rng.integers(-amt, amt + 1))
        return (max(0, min(255, c[0] + d)), max(0, min(255, c[1] + d)), max(0, min(255, c[2] + d)), 255)

    def finish(self):
        """Soft shading: lighter tops, darker undersides and a darker rim around every face / alpha shape."""
        a = np.array(self.img).astype(np.float32)
        done = set()
        for fc, name in self.faces:
            key = (fc.x0, fc.y0, fc.W, fc.H)
            if key in done or fc.W == 0 or fc.H == 0:
                continue
            done.add(key)
            sub = a[fc.y0:fc.y0 + fc.H, fc.x0:fc.x0 + fc.W]
            alpha = sub[:, :, 3] > 0
            if name == "top":
                gain = np.full((fc.H, fc.W), 1.06, np.float32)
            elif name == "bottom":
                gain = np.full((fc.H, fc.W), 0.74, np.float32)
            else:
                gain = np.linspace(1.05, 0.9, fc.H, dtype=np.float32)[:, None].repeat(fc.W, 1)
            edge = np.zeros_like(alpha)
            edge[0, :] = edge[-1, :] = True
            edge[:, 0] = edge[:, -1] = True
            pad = np.pad(alpha, 1, constant_values=True)
            edge |= ~pad[:-2, 1:-1] | ~pad[2:, 1:-1] | ~pad[1:-1, :-2] | ~pad[1:-1, 2:]
            if fc.W > 2 and fc.H > 2:
                gain = np.where(edge, gain * 0.86, gain)
            sub[:, :, :3] = np.clip(sub[:, :, :3] * gain[:, :, None], 0, 255)
        self.img = Image.fromarray(a.astype(np.uint8), "RGBA")
        return self.img


# ------------------------------------------------------------------ poses / preview
def part_matrix(parts, part, pose):
    chain = []
    p = part
    by = {q.name: q for q in parts}
    while p is not None:
        chain.append(p)
        p = by[p.parent] if p.parent else None
    m = np.eye(4)
    for q in reversed(chain):
        rx, ry, rz = pose.get(q.name, q.rot)
        m = m @ translate(*q.pivot) @ rot_z(rz) @ rot_y(ry) @ rot_x(rx)
    return m


def preview(parts, tex_img, pose=None, hidden=(), size=(300, 420), yaw=30, pitch=12, scale=9.6, center=(0, 5.5, 0)):
    pose = pose or {}
    tex = np.array(tex_img)
    sc = Scene()
    for p in parts:
        if p.name in hidden:
            continue
        hide = False
        q = p
        by = {r.name: r for r in parts}
        while q.parent:
            q = by[q.parent]
            if q.name in hidden:
                hide = True
        if hide:
            continue
        m = part_matrix(parts, p, pose)
        for c in p.cubes:
            box_quads(sc, m, c.x, c.y, c.z, c.w, c.h, c.d, c.uv[0], c.uv[1], tex, grow=c.grow, tex_scale=S)
    return sc.render(size[0], size[1], yaw, pitch, scale, center, up=(0, -1, 0))


# ------------------------------------------------------------------ Java export
def fnum(v):
    return ("%.3f" % v).rstrip("0").rstrip(".") + "F"


def java_layer(name, parts):
    out = ["    public static LayerDefinition %s() {" % name, "        MeshDefinition mesh = new MeshDefinition();",
           "        PartDefinition root = mesh.getRoot();"]
    var = {None: "root"}
    for i, p in enumerate(parts):
        v = "p%d" % i
        var[p.name] = v
        b = "CubeListBuilder.create()"
        for c in p.cubes:
            b += "\n                .texOffs(%d, %d).addBox(%s, %s, %s, %s, %s, %s, new CubeDeformation(%s, %s, %s))" % (
                c.uv[0], c.uv[1], fnum(c.x), fnum(c.y), fnum(c.z), fnum(c.w), fnum(c.h), fnum(c.d), fnum(c.grow[0]), fnum(c.grow[1]), fnum(c.grow[2]))
        if any(abs(r) > 1e-6 for r in p.rot):
            pose = "PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s)" % tuple(fnum(x) for x in (p.pivot + p.rot))
        else:
            pose = "PartPose.offset(%s, %s, %s)" % tuple(fnum(x) for x in p.pivot)
        out.append("        PartDefinition %s = %s.addOrReplaceChild(\"%s\", %s,\n                %s);" % (v, var[p.parent], p.name, b, pose))
    out.append("        return LayerDefinition.create(mesh, %d, %d);" % (TEX, TEX))
    out.append("    }")
    return "\n".join(out)
