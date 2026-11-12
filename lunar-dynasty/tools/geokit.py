"""
Tiny toolkit for Lunar Dynasty's 3D models (armor and weapons), in the spirit of Behemoth Moon's tools/mobs/modelkit.py.

One Python description of a model (bones, cubes, materials) gives:
  * the texture (box UV, packed automatically) and its glow mask (AzureLib's "_glowmask" texture),
  * the AzureLib / Bedrock geometry file (.geo.json, format 1.12.0),
  * software previews rendered from the same cubes and UVs.

Model space is Bedrock's: units are pixels, y is UP, the model faces -z (north).
Like AzureLib, the renderer mirrors x (Bedrock +x is the wearer's left).
Every cube is axis-aligned (no cube rotations): flares and curves are built with 1px steps, so nothing depends on
rotation-sign conventions. Designs are kept left/right symmetric.
"""
import math
import zlib

import numpy as np
from PIL import Image, ImageFilter

FACES = ("top", "bottom", "right", "front", "left", "back")


class Cube:
    def __init__(self, origin, size, mat, inflate=0.0, seed=0):
        self.origin = tuple(float(v) for v in origin)
        self.size = tuple(float(v) for v in size)
        # AzureLib (like GeckoLib) floors sizes for box UV: geometry may be fractional, UV regions are whole pixels
        assert all(math.floor(v) >= 1 for v in size), size
        self.mat = mat
        self.inflate = float(inflate)
        self.seed = seed
        self.uv = None


class Bone:
    def __init__(self, name, pivot=(0, 0, 0), cubes=(), children=()):
        self.name = name
        self.pivot = tuple(float(v) for v in pivot)
        self.cubes = list(cubes)
        self.children = list(children)

    def add(self, *items):
        for it in items:
            (self.cubes if isinstance(it, Cube) else self.children).append(it)
        return self

    def box(self, origin, size, mat, inflate=0.0, seed=0):
        self.cubes.append(Cube(origin, size, mat, inflate, seed))
        return self

    def walk(self, parent=None):
        yield self, parent
        for c in self.children:
            yield from c.walk(self)


def mirror_x(origin, size):
    """Origin of the cube mirrored across x = 0."""
    return (-origin[0] - size[0], origin[1], origin[2])


def sym(bone, origin, size, mat, inflate=0.0, seed=0):
    """Adds a cube and its mirror image (one cube if it already straddles x = 0 symmetrically)."""
    bone.box(origin, size, mat, inflate, seed)
    m = mirror_x(origin, size)
    if abs(m[0] - origin[0]) > 1e-6:
        bone.box(m, size, mat, inflate, seed)
    return bone


# ============================================================================== UV packing + painting

def uv_size(c):
    """Whole-pixel UV extents. AzureLib floors fractional sizes; vanilla ModelPart cubes use the exact size,
    so models rendered by vanilla (the armor) are packed with ceil (set per cube by pack())."""
    rounding = getattr(c, "uv_round", "floor")
    if rounding == "ceil":
        return tuple(int(math.ceil(v - 1e-6)) for v in c.size)
    return tuple(int(math.floor(v + 1e-6)) for v in c.size)


def region(c):
    w, h, d = uv_size(c)
    return 2 * (w + d), d + h


def all_cubes(roots):
    for r in roots:
        for b, _ in r.walk():
            for c in b.cubes:
                yield b, c


def pack(roots, width, uv_round="floor"):
    cubes = [c for _, c in all_cubes(roots)]
    for c in cubes:
        c.uv_round = uv_round
    order = sorted(cubes, key=lambda c: (-region(c)[1], -region(c)[0]))
    x = y = shelf = 0
    for c in order:
        rw, rh = region(c)
        assert rw <= width, (rw, width)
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


def face_rect(c, face):
    u, v = c.uv
    w, h, d = uv_size(c)
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }[face]


def paint(roots, materials, width, height=None, uv_round="floor"):
    h_needed = pack(roots, width, uv_round)
    height = max(height or 0, h_needed)
    color = np.zeros((height, width, 4))
    glow = np.zeros((height, width, 4))
    for b, c in all_cubes(roots):
        rng = np.random.default_rng(zlib.crc32(("%s/%s/%s/%d" % (b.name, c.origin, c.size, c.seed)).encode()))
        for face in FACES:
            x, y, w, h = face_rect(c, face)
            if w <= 0 or h <= 0:
                continue
            rgb, gl = materials[c.mat](face, w, h, c, rng)
            color[y:y + h, x:x + w] = rgb
            glow[y:y + h, x:x + w] = gl
    to_img = lambda a: Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8), "RGBA")
    return to_img(color), to_img(glow), height


# ============================================================================== Bedrock / AzureLib geometry

def r4(v):
    v = round(float(v), 4)
    return int(v) if v.is_integer() else v


def export_geo(roots, identifier, tex_w, tex_h, bounds=(3, 4.5, (0, 1.75, 0))):
    bones = []
    for root in roots:
        for b, parent in root.walk():
            entry = {"name": b.name, "pivot": [r4(v) for v in b.pivot]}
            if parent is not None:
                entry["parent"] = parent.name
            if b.cubes:
                entry["cubes"] = []
                for c in b.cubes:
                    cube = {"origin": [r4(v) for v in c.origin], "size": [r4(v) for v in c.size], "uv": list(c.uv)}
                    if c.inflate:
                        cube["inflate"] = r4(c.inflate)
                    entry["cubes"].append(cube)
            bones.append(entry)
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry." + identifier,
                "texture_width": tex_w,
                "texture_height": tex_h,
                "visible_bounds_width": bounds[0],
                "visible_bounds_height": bounds[1],
                "visible_bounds_offset": list(bounds[2]),
            },
            "bones": bones,
        }],
    }


# ============================================================================== software renderer (previews)

def cube_quads(c):
    """(corners TL,TR,BR,BL as seen from outside, texture rect) for the 6 faces, following the box-UV net."""
    g = c.inflate
    x0, y0, z0 = (c.origin[i] - g for i in range(3))
    x1, y1, z1 = (c.origin[i] + c.size[i] + g for i in range(3))
    P = lambda x, y, z: np.array([x, y, z], dtype=float)
    faces = {
        "front": [P(x1, y1, z0), P(x0, y1, z0), P(x0, y0, z0), P(x1, y0, z0)],
        "back": [P(x0, y1, z1), P(x1, y1, z1), P(x1, y0, z1), P(x0, y0, z1)],
        "right": [P(x1, y1, z1), P(x1, y1, z0), P(x1, y0, z0), P(x1, y0, z1)],
        "left": [P(x0, y1, z0), P(x0, y1, z1), P(x0, y0, z1), P(x0, y0, z0)],
        "top": [P(x1, y1, z1), P(x0, y1, z1), P(x0, y1, z0), P(x1, y1, z0)],
        "bottom": [P(x1, y0, z0), P(x0, y0, z0), P(x0, y0, z1), P(x1, y0, z1)],
    }
    out = []
    for face, pts in faces.items():
        if c.uv is None:
            out.append((pts, None, face))
            continue
        u, v, w, h = face_rect(c, face)
        if w <= 0 or h <= 0:
            continue
        uvs = [(u, v), (u + w, v), (u + w, v + h), (u, v + h)]
        out.append((pts, uvs, face))
    return out


def rot_y(a):
    a = math.radians(a)
    return np.array([[math.cos(a), 0, math.sin(a)], [0, 1, 0], [-math.sin(a), 0, math.cos(a)]])


def rot_x(a):
    a = math.radians(a)
    return np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])


def rot_z(a):
    a = math.radians(a)
    return np.array([[math.cos(a), -math.sin(a), 0], [math.sin(a), math.cos(a), 0], [0, 0, 1]])


class Scene:
    """Collects textured quads (from models) and flat-coloured quads (reference mannequin)."""

    def __init__(self):
        self.items = []  # (pts, uvs, tex_index | None, solid_rgb | None)
        self.textures = []

    def add_model(self, roots, tex, glow, transform=None, offset=(0, 0, 0)):
        idx = len(self.textures)
        self.textures.append((np.asarray(tex.convert("RGBA")) / 255.0, np.asarray(glow.convert("RGBA")) / 255.0))
        M = np.eye(3) if transform is None else transform
        off = np.array(offset, dtype=float)
        mirror = np.diag([-1.0, 1.0, 1.0])  # Bedrock +x is the wearer's left: mirror like AzureLib does
        for _, c in all_cubes(roots):
            for pts, uvs, _ in cube_quads(c):
                self.items.append(([M @ (mirror @ p) + off for p in pts], uvs, idx, None))

    def add_solid_box(self, origin, size, rgb, inflate=0.0):
        c = Cube(origin, size, None, inflate)
        for pts, _, _ in cube_quads(c):
            self.items.append(([np.array([-p[0], p[1], p[2]]) for p in pts], None, None, rgb))

    def render(self, size=(520, 620), scale=12.0, yaw=-30.0, pitch=15.0, center=(0, 24, 0), background=(24, 22, 30),
               night=False, halo=True, with_alpha=False):
        W, H = size
        view = rot_x(pitch) @ rot_y(yaw)
        light = np.array([-0.45, 0.85, -0.55])
        light /= np.linalg.norm(light)
        bg = np.array(background) / 255.0
        img = np.zeros((H, W, 3)) + bg
        glow_buf = np.zeros((H, W, 3))
        zbuf = np.full((H, W), np.inf)
        cvec = view @ np.array(center, dtype=float)
        cx, cy = W / 2, H / 2
        ambient = 0.28 if night else 1.0
        for pts, uvs, tex_i, solid in self.items:
            P = [view @ p - cvec for p in pts]
            n = np.cross(P[1] - P[0], P[3] - P[0])
            if np.linalg.norm(n) < 1e-9:
                continue
            n /= np.linalg.norm(n)
            # world-space normal for lighting
            nw = np.cross(pts[1] - pts[0], pts[3] - pts[0])
            nw = nw / max(1e-9, np.linalg.norm(nw))
            shade = 0.55 + 0.45 * max(0.0, float(np.dot(nw, light)))
            if abs(nw[1]) > 0.9 and nw[1] > 0:
                shade = max(shade, 0.95)
            S = [(cx + p[0] * scale, cy - p[1] * scale, p[2]) for p in P]
            if tex_i is not None:
                tex_a, glow_a = self.textures[tex_i]
                th, tw = tex_a.shape[:2]
            for tri in ((0, 1, 2), (0, 2, 3)):
                (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = (S[i] for i in tri)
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
                if tex_i is not None:
                    uv = [uvs[i] for i in tri]
                    u = a * uv[0][0] + b * uv[1][0] + cc * uv[2][0]
                    v = a * uv[0][1] + b * uv[1][1] + cc * uv[2][1]
                    ui = np.clip(np.floor(u - 1e-6).astype(int), 0, tw - 1)
                    vi = np.clip(np.floor(v - 1e-6).astype(int), 0, th - 1)
                    texel = tex_a[vi, ui]
                    gl = glow_a[vi, ui]
                else:
                    texel = np.zeros(xs.shape + (4,)) + np.array([*solid, 1.0])
                    gl = np.zeros(xs.shape + (4,))
                sub = zbuf[miny:maxy + 1, minx:maxx + 1]
                ok = inside & (texel[..., 3] > 0.1) & (z < sub)
                if not ok.any():
                    continue
                ga = gl[..., 3:4]
                lit = texel[..., :3] * shade * ambient
                rgb = lit * (1 - ga) + texel[..., :3] * ga * (1.0 if night else 1.05)
                region_img = img[miny:maxy + 1, minx:maxx + 1]
                region_img[ok] = np.clip(rgb[ok], 0, 1)
                gb = glow_buf[miny:maxy + 1, minx:maxx + 1]
                gb[ok] = (texel[..., :3] * ga)[ok]
                sub[ok] = z[ok]
        out = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), "RGB")
        if with_alpha:
            alpha = Image.fromarray(((zbuf < np.inf) * 255).astype(np.uint8), "L")
            glow_img = Image.fromarray((np.clip(glow_buf, 0, 1) * 255).astype(np.uint8), "RGB")
            return out, alpha, glow_img
        if halo:
            g = Image.fromarray((np.clip(glow_buf, 0, 1) * 255).astype(np.uint8), "RGB")
            radius = max(2, scale * (0.9 if night else 0.35))
            blur = np.asarray(g.filter(ImageFilter.GaussianBlur(radius))) / 255.0
            base = np.asarray(out) / 255.0
            k = 0.85 if night else 0.22
            out = Image.fromarray((np.clip(base + blur * k, 0, 1) * 255).astype(np.uint8), "RGB")
        return out


def mannequin(scene, rgb=(0.52, 0.54, 0.58), arms=True, body=True, legs=False):
    """Grey player-sized figure to check the fit of armor."""
    scene.add_solid_box((-4, 24, -4), (8, 8, 8), tuple(v * 1.05 for v in rgb))
    if body:
        scene.add_solid_box((-4, 12, -2), (8, 12, 4), rgb)
    if arms:
        scene.add_solid_box((4, 12, -2), (4, 12, 4), tuple(v * 0.95 for v in rgb))
        scene.add_solid_box((-8, 12, -2), (4, 12, 4), tuple(v * 0.95 for v in rgb))
    if legs:
        scene.add_solid_box((-4, 0, -2), (4, 12, 4), tuple(v * 0.9 for v in rgb))
        scene.add_solid_box((0, 0, -2), (4, 12, 4), tuple(v * 0.9 for v in rgb))


def sheet(images, cols=None, pad=0, bg=(24, 22, 30), labels=None):
    cols = cols or len(images)
    rows = math.ceil(len(images) / cols)
    w = max(i.width for i in images)
    h = max(i.height for i in images)
    out = Image.new("RGB", (cols * w + (cols - 1) * pad, rows * h + (rows - 1) * pad), bg)
    for k, im in enumerate(images):
        out.paste(im, ((k % cols) * (w + pad), (k // cols) * (h + pad)))
    return out
