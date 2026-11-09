"""
Tiny toolkit for the mod's mobs: one Python description of a model (parts, cubes, materials, animations) gives

  * the texture (box UV, packed automatically) and its glow layer,
  * the Java LayerDefinition (HierarchicalModel) and the Java AnimationDefinitions (vanilla keyframe system),
  * 3D previews rendered with the exact same transforms, UVs and keyframe interpolation as Minecraft 1.20.1,
    so the model and its animations can be checked without starting the game.

Model space is Minecraft's: x = the mob's left, y = DOWN, z = BACK (the mob faces -z). Units are pixels (1/16 block).
Rotations are in degrees; a part rotates around its pivot in Z, Y, X order (Quaternionf.rotationZYX).
"""
import math
import zlib

import numpy as np
from PIL import Image, ImageDraw

# ============================================================================== model description

class Cube:
    def __init__(self, origin, size, mat, inflate=0.0, decal=None, seed=0):
        self.origin = tuple(float(v) for v in origin)
        self.size = tuple(int(v) for v in size)
        assert all(float(v).is_integer() for v in size), size
        self.mat = mat
        self.inflate = inflate
        self.decal = decal
        self.seed = seed
        self.uv = None


class Part:
    def __init__(self, name, pivot=(0, 0, 0), rot=(0, 0, 0), cubes=(), children=()):
        self.name = name
        self.pivot = tuple(float(v) for v in pivot)
        self.rot = tuple(float(v) for v in rot)
        self.cubes = list(cubes)
        self.children = list(children)

    def add(self, *parts):
        self.children.extend(parts)
        return self

    def walk(self):
        yield self
        for c in self.children:
            yield from c.walk()

    def find(self, name):
        for p in self.walk():
            if p.name == name:
                return p
        raise KeyError(name)


# ============================================================================== UV packing + painting

def region(c):
    w, h, d = c.size
    return 2 * (w + d), d + h


def pack(root, width):
    cubes = [c for p in root.walk() for c in p.cubes]
    order = sorted(cubes, key=lambda c: (-region(c)[1], -region(c)[0]))
    x = y = shelf = 0
    for c in order:
        rw, rh = region(c)
        if x + rw > width:
            x, y, shelf = 0, y + shelf, 0
        c.uv = (x, y)
        x += rw
        shelf = max(shelf, rh)
    used = y + shelf
    height = 16
    while height < used:
        height *= 2
    return height


FACES = ("top", "bottom", "right", "front", "left", "back")


def face_rect(c, face):
    u, v = c.uv
    w, h, d = c.size
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }[face]


def paint(root, materials, width):
    height = pack(root, width)
    color = np.zeros((height, width, 4), dtype=np.float64)
    glow = np.zeros((height, width, 4), dtype=np.float64)
    for p in root.walk():
        for i, c in enumerate(p.cubes):
            rng = np.random.default_rng(zlib.crc32(("%s/%d/%d" % (p.name, i, c.seed)).encode()))
            for face in FACES:
                x, y, w, h = face_rect(c, face)
                if w <= 0 or h <= 0:
                    continue
                rgb, gl = materials[c.mat](face, w, h, c, rng)
                if c.decal:
                    c.decal(face, rgb, gl, w, h)
                color[y:y + h, x:x + w] = rgb
                glow[y:y + h, x:x + w] = gl
    to_img = lambda a: Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8), "RGBA")
    return to_img(color), to_img(glow), height


# ============================================================================== Java generation

def f(v):
    s = ("%.4f" % v).rstrip("0").rstrip(".")
    if s in ("-0", ""):
        s = "0"
    return s + "F"


def rad(v):
    return f(math.radians(v))


def java_layer(root, tex_w, tex_h):
    lines = ["        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"]

    def emit(part, parent_var):
        var = part.name
        cubes = "CubeListBuilder.create()"
        for c in part.cubes:
            o, s = c.origin, c.size
            cubes += "\n                .texOffs(%d, %d).addBox(%s, %s, %s, %s, %s, %s, new CubeDeformation(%s))" % (
                c.uv[0], c.uv[1], f(o[0]), f(o[1]), f(o[2]), f(s[0]), f(s[1]), f(s[2]), f(c.inflate))
        px, py, pz = part.pivot
        rx, ry, rz = part.rot
        pose = "PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s)" % (f(px), f(py), f(pz), rad(rx), rad(ry), rad(rz))
        lines.append('        PartDefinition %s = %s.addOrReplaceChild("%s", %s,\n                %s);' % (var, parent_var, part.name, cubes, pose))
        for ch in part.children:
            emit(ch, var)

    emit(root, "root")
    lines.append("        return LayerDefinition.create(mesh, %d, %d);" % (tex_w, tex_h))
    return "\n".join(lines)


def java_animation(name, anim):
    """anim = {"length": s, "loop": bool, "bones": {bone: {"rot"|"pos": [(t, (x, y, z), "linear"|"smooth"), ...]}}}"""
    out = ["    public static final AnimationDefinition %s = AnimationDefinition.Builder.withLength(%s)%s" % (
        name, f(anim["length"]), ".looping()" if anim.get("loop") else "")]
    for bone, channels in anim["bones"].items():
        for kind, frames in channels.items():
            target = "ROTATION" if kind == "rot" else "POSITION"
            vec = "degreeVec" if kind == "rot" else "posVec"
            keys = []
            for t, (x, y, z), interp in frames:
                keys.append("new Keyframe(%s, KeyframeAnimations.%s(%s, %s, %s), AnimationChannel.Interpolations.%s)" % (
                    f(t), vec, f(x), f(y), f(z), "CATMULLROM" if interp == "smooth" else "LINEAR"))
            out.append('            .addAnimation("%s", new AnimationChannel(AnimationChannel.Targets.%s,\n                    %s))' % (
                bone, target, ",\n                    ".join(keys)))
    out.append("            .build();")
    return "\n".join(out)


# ============================================================================== keyframe sampling (same maths as vanilla)

def catmullrom(t, a, b, c, d):
    return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t)


def sample_channel(frames, seconds):
    n = len(frames)
    idx = n
    for k in range(n):
        if seconds <= frames[k][0]:
            idx = k
            break
    i = max(0, idx - 1)
    j = min(n - 1, i + 1)
    ti, tj = frames[i][0], frames[j][0]
    alpha = 0.0 if j == i else min(1.0, max(0.0, (seconds - ti) / (tj - ti)))
    interp = frames[j][2]
    if interp == "smooth":
        p0 = frames[max(0, i - 1)][1]
        p1, p2 = frames[i][1], frames[j][1]
        p3 = frames[min(n - 1, j + 1)][1]
        return tuple(catmullrom(alpha, p0[a], p1[a], p2[a], p3[a]) for a in range(3))
    a, b = frames[i][1], frames[j][1]
    return tuple(a[k] + (b[k] - a[k]) * alpha for k in range(3))


def pose_at(anims, t_by_anim, scale_by_anim=None):
    """Sum of every animation's offsets at its own time: {bone: (rot_xyz, pos_xyz)}."""
    pose = {}
    for name, anim in anims.items():
        t = t_by_anim.get(name)
        if t is None:
            continue
        sc = (scale_by_anim or {}).get(name, 1.0)
        if anim.get("loop"):
            t = t % anim["length"]
        for bone, channels in anim["bones"].items():
            r, p = pose.get(bone, ((0, 0, 0), (0, 0, 0)))
            if "rot" in channels:
                v = sample_channel(channels["rot"], t)
                r = tuple(r[k] + v[k] * sc for k in range(3))
            if "pos" in channels:
                v = sample_channel(channels["pos"], t)
                v = (v[0], -v[1], v[2])            # posVec flips y, like KeyframeAnimations.posVec
                p = tuple(p[k] + v[k] * sc for k in range(3))
            pose[bone] = (r, p)
    return pose


# ============================================================================== software renderer for previews

def rot_matrix(rx, ry, rz):
    """rotationZYX(z, y, x) = Rz * Ry * Rx, angles in degrees."""
    x, y, z = map(math.radians, (rx, ry, rz))
    Rx = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    Ry = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    Rz = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def cube_polygons(c):
    """The 6 quads of a cube with their UVs, exactly as ModelPart.Cube builds them."""
    x0, y0, z0 = c.origin
    w, h, d = c.size
    g = c.inflate
    x1, y1, z1 = x0 + w + g, y0 + h + g, z0 + d + g
    x0, y0, z0 = x0 - g, y0 - g, z0 - g
    v7, v, v1, v2 = (x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)
    v3, v4, v5, v6 = (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)
    u, vv = c.uv
    f6, f7, f8, f9 = u, u + d, u + d + w, u + d + w + w
    f10, f11 = u + d + w + d, u + d + w + d + w
    f12, f13, f14 = vv, vv + d, vv + d + h

    def poly(verts, u1, va, u2, vb):
        return list(zip(verts, [(u2, va), (u1, va), (u1, vb), (u2, vb)]))

    return [
        poly([v4, v3, v7, v], f7, f12, f8, f13),     # DOWN (model minY = visual top)
        poly([v1, v2, v6, v5], f8, f13, f9, f12),    # UP (visual bottom)
        poly([v7, v3, v6, v2], f6, f13, f7, f14),    # WEST (-x, the mob's right)
        poly([v, v7, v2, v1], f7, f13, f8, f14),     # NORTH (-z, front)
        poly([v4, v, v1, v5], f8, f13, f10, f14),    # EAST (+x, the mob's left)
        poly([v3, v4, v5, v6], f10, f13, f11, f14),  # SOUTH (+z, back)
    ]


def world_quads(root, pose):
    """Every textured quad of the posed model, in model space."""
    quads = []

    def visit(part, M, T):
        r_anim, p_anim = pose.get(part.name, ((0, 0, 0), (0, 0, 0)))
        pivot = np.array(part.pivot) + np.array(p_anim)
        rot = tuple(part.rot[k] + r_anim[k] for k in range(3))
        T2 = T + M @ pivot
        M2 = M @ rot_matrix(*rot)
        for c in part.cubes:
            for q in cube_polygons(c):
                pts = [T2 + M2 @ np.array(p) for p, _ in q]
                quads.append((pts, [uv for _, uv in q]))
        for ch in part.children:
            visit(ch, M2, T2)

    visit(root, np.eye(3), np.zeros(3))
    return quads


def render(root, tex, glow, pose, size=(520, 620), scale=8.0, yaw=-35.0, pitch=12.0, center=None,
           background=(26, 22, 34), extras=()):
    """Orthographic render. yaw > 0 turns the mob to show its left side."""
    W, H = size
    tex_a = np.asarray(tex.convert("RGBA")).astype(np.float64) / 255.0
    glow_a = np.asarray(glow.convert("RGBA")).astype(np.float64) / 255.0
    th, tw = tex_a.shape[:2]
    view = rot_matrix(pitch, 0, 0) @ rot_matrix(0, yaw, 0)
    light = np.array([0.35, -0.8, -0.5])
    light /= np.linalg.norm(light)
    img = np.zeros((H, W, 3))
    img[:] = np.array(background) / 255.0
    zbuf = np.full((H, W), np.inf)
    cx, cy = (W / 2, H * 0.93 - 24 * scale) if center is None else center

    quads = world_quads(root, pose) + list(extras)
    for item in quads:
        pts, uvs = item[0], item[1]
        solid = item[2] if len(item) > 2 else None
        P = [view @ p for p in pts]
        n = np.cross(P[1] - P[0], P[2] - P[0])
        if np.linalg.norm(n) < 1e-9:
            continue
        n /= np.linalg.norm(n)
        shade = 0.5 + 0.5 * max(0.0, -float(np.dot(n, light)))
        shade = max(shade, 0.62 + 0.38 * abs(float(np.dot(n, light))) * 0.4)
        S = [(cx + p[0] * scale, cy + p[1] * scale, p[2]) for p in P]
        for tri in ((0, 1, 2), (0, 2, 3)):
            (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = (S[i] for i in tri)
            uv = [uvs[i] for i in tri]
            minx, maxx = int(max(0, math.floor(min(x0, x1, x2)))), int(min(W - 1, math.ceil(max(x0, x1, x2))))
            miny, maxy = int(max(0, math.floor(min(y0, y1, y2)))), int(min(H - 1, math.ceil(max(y0, y1, y2))))
            if minx > maxx or miny > maxy:
                continue
            den = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
            if abs(den) < 1e-9:
                continue
            xs, ys = np.meshgrid(np.arange(minx, maxx + 1) + 0.5, np.arange(miny, maxy + 1) + 0.5)
            a = ((y1 - y2) * (xs - x2) + (x2 - x1) * (ys - y2)) / den
            b = ((y2 - y0) * (xs - x2) + (x0 - x2) * (ys - y2)) / den
            cc = 1 - a - b
            inside = (a >= -1e-6) & (b >= -1e-6) & (cc >= -1e-6)
            if not inside.any():
                continue
            z = a * z0 + b * z1 + cc * z2
            u = a * uv[0][0] + b * uv[1][0] + cc * uv[2][0]
            v = a * uv[0][1] + b * uv[1][1] + cc * uv[2][1]
            ui = np.clip(np.floor(u).astype(int), 0, tw - 1)
            vi = np.clip(np.floor(v).astype(int), 0, th - 1)
            if solid is not None:
                texel = np.zeros(ui.shape + (4,)) + np.array([*solid, 1.0])
                gl = np.zeros(ui.shape + (4,))
            else:
                texel = tex_a[vi, ui]
                gl = glow_a[vi, ui]
            sub = zbuf[miny:maxy + 1, minx:maxx + 1]
            ok = inside & (texel[..., 3] > 0.1) & (z < sub)
            if not ok.any():
                continue
            rgb = texel[..., :3] * shade + gl[..., :3] * gl[..., 3:4] * 0.9
            region_img = img[miny:maxy + 1, minx:maxx + 1]
            region_img[ok] = np.clip(rgb[ok], 0, 1)
            sub[ok] = z[ok]
    return Image.fromarray((img * 255).astype(np.uint8), "RGB")


def steve_quads(x_offset):
    """A 2-block-tall grey reference figure standing next to the mob (scale check)."""
    tex = None
    quads = []
    for (o, s) in (((x_offset - 4, -8, -4), (8, 8, 8)), ((x_offset - 4, 0, -2), (8, 12, 4)), ((x_offset - 4, 12, -2), (8, 12, 4))):
        c = Cube(o, s, "ref")
        c.uv = (0, 0)
        for q in cube_polygons(c):
            quads.append(([np.array(p) for p, _ in q], [(0.5, 0.5)] * 4, (0.55, 0.6, 0.66)))
    return quads
