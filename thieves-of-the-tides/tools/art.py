"""
Shared art toolkit for Thieves of the Tides: pixel-art helpers, a tiny software rasteriser used to preview
entity models and item/block JSON models, and colour ramps. Needs numpy and Pillow.
"""
import colorsys
import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "thieves_tides")


# ------------------------------------------------------------------ colours
def clamp(v, lo=0, hi=255):
    return max(lo, min(hi, v))


def shade(c, f):
    """Lighter (f>0) or darker (f<0), with a little hue shift like hand-made pixel art."""
    r, g, b = [x / 255.0 for x in c[:3]]
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    l2 = clamp(l + f * 0.5, 0.02, 0.98)
    h2 = (h + (0.04 if f < 0 else -0.02) * abs(f) * (1 if 0.1 < h < 0.75 else -1)) % 1.0
    s2 = clamp(s * (1 + (0.15 if f < 0 else -0.25) * abs(f)), 0, 1)
    r, g, b = colorsys.hls_to_rgb(h2, l2, s2)
    return (int(r * 255), int(g * 255), int(b * 255)) + tuple(c[3:])


def ramp(c, n=5, spread=0.55):
    return [shade(c, (i / (n - 1) - 0.5) * 2 * spread) for i in range(n)]


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def rgba(c, a=255):
    return (c[0], c[1], c[2], a)


_rng = np.random.default_rng(7)


def jitter(c, amount=5, rng=None):
    r = rng or _rng
    d = int(r.integers(-amount, amount + 1))
    return (clamp(c[0] + d), clamp(c[1] + d), clamp(c[2] + d), 255)


# ------------------------------------------------------------------ sprites
def sprite(size=32):
    return Image.new("RGBA", (size, size), (0, 0, 0, 0))


def outline(img, color=(24, 20, 28, 255), diagonal=False):
    """Adds a dark one-pixel outline around the opaque shape."""
    a = np.array(img)
    mask = a[:, :, 3] > 0
    grow = np.zeros_like(mask)
    grow[1:, :] |= mask[:-1, :]
    grow[:-1, :] |= mask[1:, :]
    grow[:, 1:] |= mask[:, :-1]
    grow[:, :-1] |= mask[:, 1:]
    if diagonal:
        grow[1:, 1:] |= mask[:-1, :-1]
        grow[:-1, :-1] |= mask[1:, 1:]
        grow[1:, :-1] |= mask[:-1, 1:]
        grow[:-1, 1:] |= mask[1:, :-1]
    edge = grow & ~mask
    a[edge] = color
    return Image.fromarray(a, "RGBA")


def upscale(img, k):
    return img.resize((img.width * k, img.height * k), Image.NEAREST)


def sheet(images, path, k=8, cols=6, bg=(58, 62, 72)):
    """Contact sheet of sprites (upscaled) for visual checking."""
    if not images:
        return
    w = max(i.width for i in images) * k + 8
    h = max(i.height for i in images) * k + 8
    rows = (len(images) + cols - 1) // cols
    out = Image.new("RGB", (w * min(cols, len(images)), h * rows), bg)
    for n, im in enumerate(images):
        big = upscale(im, k)
        out.paste(big, ((n % cols) * w + 4, (n // cols) * h + 4), big)
    out.save(path)


def save(img, *parts):
    path = os.path.join(ASSETS, "textures", *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    return path


# ------------------------------------------------------------------ rasteriser
class Canvas:
    def __init__(self, w, h, bg=(58, 62, 72)):
        self.w, self.h = w, h
        self.rgb = np.zeros((h, w, 3), np.float32)
        self.rgb[:] = bg
        self.z = np.full((h, w), -1e9, np.float32)

    def tri(self, p, uv, tex, light):
        (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = p
        minx, maxx = int(max(0, math.floor(min(x0, x1, x2)))), int(min(self.w - 1, math.ceil(max(x0, x1, x2))))
        miny, maxy = int(max(0, math.floor(min(y0, y1, y2)))), int(min(self.h - 1, math.ceil(max(y0, y1, y2))))
        if minx > maxx or miny > maxy:
            return
        den = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
        if abs(den) < 1e-9:
            return
        xs, ys = np.meshgrid(np.arange(minx, maxx + 1) + 0.5, np.arange(miny, maxy + 1) + 0.5)
        a = ((y1 - y2) * (xs - x2) + (x2 - x1) * (ys - y2)) / den
        b = ((y2 - y0) * (xs - x2) + (x0 - x2) * (ys - y2)) / den
        c = 1 - a - b
        inside = (a >= -1e-6) & (b >= -1e-6) & (c >= -1e-6)
        if not inside.any():
            return
        depth = a * z0 + b * z1 + c * z2
        u = a * uv[0][0] + b * uv[1][0] + c * uv[2][0]
        v = a * uv[0][1] + b * uv[1][1] + c * uv[2][1]
        th, tw = tex.shape[:2]
        ui = np.clip(np.floor(u).astype(int), 0, tw - 1)
        vi = np.clip(np.floor(v).astype(int), 0, th - 1)
        texel = tex[vi, ui]
        zsub = self.z[miny:maxy + 1, minx:maxx + 1]
        ok = inside & (depth > zsub) & (texel[:, :, 3] > 100)
        sub = self.rgb[miny:maxy + 1, minx:maxx + 1]
        sub[ok] = texel[:, :, :3][ok] * light
        zsub[ok] = depth[ok]

    def quad(self, pts, uvs, tex, light):
        self.tri([pts[0], pts[1], pts[2]], [uvs[0], uvs[1], uvs[2]], tex, light)
        self.tri([pts[0], pts[2], pts[3]], [uvs[0], uvs[2], uvs[3]], tex, light)

    def image(self):
        return Image.fromarray(np.clip(self.rgb, 0, 255).astype(np.uint8), "RGB")


def rot_x(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]], float)


def rot_y(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]], float)


def rot_z(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]], float)


def translate(x, y, z):
    m = np.eye(4)
    m[:3, 3] = (x, y, z)
    return m


class Scene:
    """Collects textured quads in world space, then draws them with an orthographic camera."""

    def __init__(self):
        self.quads = []

    def add(self, pts, uvs, tex):
        self.quads.append((np.array(pts, float), uvs, tex))

    def render(self, w, h, yaw, pitch, scale, center, up=(0, 1, 0), bg=(58, 62, 72)):
        cv = Canvas(w, h, bg)
        # camera basis: yaw around the up axis, then pitch
        sign = 1 if up[1] > 0 else -1
        view = rot_x(math.radians(pitch)) @ rot_y(math.radians(yaw))
        light_dir = np.array([0.35, 0.8, 0.5])
        light_dir /= np.linalg.norm(light_dir)
        for pts, uvs, tex in self.quads:
            p = pts - np.array(center)
            p[:, 1] *= sign
            if sign < 0:
                p[:, 0] *= -1  # keep a proper rotation (model space is drawn rotated 180° about z)
            q = (view[:3, :3] @ p.T).T
            n = np.cross(q[1] - q[0], q[2] - q[0])
            ln = np.linalg.norm(n)
            if ln < 1e-9:
                continue
            n /= ln
            if n[2] < 0:
                n = -n
            lit = 0.55 + 0.45 * abs(float(np.dot(n, light_dir)))
            scr = [(w / 2 + v[0] * scale, h / 2 - v[1] * scale, v[2]) for v in q]
            cv.quad(scr, uvs, tex, lit)
        return cv.image()


def box_quads(scene, m, x, y, z, w, h, d, u, v, tex, grow=0.0, mirror=False, tex_scale=1):
    """A ModelPart cube with Minecraft's UV layout. m: 4x4 transform of the part. tex_scale: texture pixels per texel."""
    gx, gy, gz = grow if isinstance(grow, (tuple, list)) else (grow, grow, grow)
    x0, y0, z0 = x - gx, y - gy, z - gz
    x1, y1, z1 = x + w + gx, y + h + gy, z + d + gz
    if mirror:
        x0, x1 = x1, x0
    V = {7: (x0, y0, z0), 0: (x1, y0, z0), 1: (x1, y1, z0), 2: (x0, y1, z0),
         3: (x0, y0, z1), 4: (x1, y0, z1), 5: (x1, y1, z1), 6: (x0, y1, z1)}
    f4, f5, f6, f7, f8, f9 = u, u + d, u + d + w, u + d + w + w, u + d + w + d, u + d + w + d + w
    f10, f11, f12 = v, v + d, v + d + h
    faces = [((4, 3, 7, 0), f5, f10, f6, f11), ((1, 2, 6, 5), f6, f11, f7, f10), ((7, 3, 6, 2), f4, f11, f5, f12),
             ((0, 7, 2, 1), f5, f11, f6, f12), ((4, 0, 1, 5), f6, f11, f8, f12), ((3, 4, 5, 6), f8, f11, f9, f12)]
    for idx, u0, v0, u1, v1 in faces:
        pts = [(m @ np.array(V[i] + (1,)))[:3] for i in idx]
        e = 0.001
        uu0, uu1 = (u0 + e, u1 - e) if u1 > u0 else (u0 - e, u1 + e)
        vv0, vv1 = (v0 + e, v1 - e) if v1 > v0 else (v0 - e, v1 + e)
        uvs = [(uu1 * tex_scale, vv0 * tex_scale), (uu0 * tex_scale, vv0 * tex_scale),
               (uu0 * tex_scale, vv1 * tex_scale), (uu1 * tex_scale, vv1 * tex_scale)]
        scene.add(pts, uvs, tex)


def json_model_quads(scene, model, textures, m=None, tex_px=None):
    """Adds the elements of a Minecraft JSON model. textures: {name: numpy RGBA}."""
    m = np.eye(4) if m is None else m
    for el in model.get("elements", []):
        x0, y0, z0 = el["from"]
        x1, y1, z1 = el["to"]
        em = np.eye(4)
        if "rotation" in el:
            r = el["rotation"]
            ang = math.radians(r["angle"])
            rm = {"x": rot_x, "y": rot_y, "z": rot_z}[r["axis"]](ang)
            o = r["origin"]
            em = translate(*o) @ rm @ translate(-o[0], -o[1], -o[2])
        mm = m @ em
        corners = {
            "north": [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
            "south": [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
            "west": [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
            "east": [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
            "up": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
            "down": [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
        }
        for name, face in el.get("faces", {}).items():
            tex = textures[face["texture"].lstrip("#")]
            k = tex.shape[1] / 16.0
            u0, v0, u1, v1 = face.get("uv", [0, 0, 16, 16])
            e = 0.01
            uvs = [((u0 + e) * k, (v0 + e) * k), ((u1 - e) * k, (v0 + e) * k), ((u1 - e) * k, (v1 - e) * k), ((u0 + e) * k, (v1 - e) * k)]
            pts = [(mm @ np.array(c + (1,)))[:3] for c in corners[name]]
            scene.add(pts, uvs, tex)


def tex_array(img):
    return np.array(img.convert("RGBA"))
