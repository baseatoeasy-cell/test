"""
Pose checker: reproduces Minecraft's transform chain for held items so placements are verified before a build.

  third person : LivingEntityRenderer (yaw, scale(-1,-1,1), 0.9375, -1.501) -> ModelPart.translateAndRotate (ZYX)
                 -> ItemInHandLayer (Rx -90, Ry 180, translate(+-1/16, 0.125, -0.625)) -> ItemTransform -> (-0.5) -> /16
  first person : ItemInHandRenderer.applyItemArmTransform (translate(+-0.56, -0.52, -0.72)) -> ItemTransform -> (-0.5) -> /16
                 camera at the origin looking down -Z, vertical FOV 70 (hand FOV never changes)

Meshes are lists of (points[n][3] in item model pixels 0..16, uvs, texture). Run this file for the self-test.
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from art import json_model_quads, rot_x, rot_y, rot_z, tex_array, translate  # noqa: E402

D = math.pi / 180


def scale(x, y=None, z=None):
    m = np.eye(4)
    m[0, 0], m[1, 1], m[2, 2] = x, x if y is None else y, x if z is None else z
    return m


def rot_xyz(x, y, z):
    """JOML rotationXYZ, as used by ItemTransform (degrees)."""
    return rot_x(x * D) @ rot_y(y * D) @ rot_z(z * D)


def item_transform(tr, left=False):
    """ItemTransform.apply: translate (x mirrored for the left hand), rotate XYZ (y, z negated for the left hand), scale."""
    if not tr:
        return np.eye(4)
    rx, ry, rz = tr.get("rotation", [0, 0, 0])
    tx, ty, tz = [max(-80.0, min(80.0, v)) / 16.0 for v in tr.get("translation", [0, 0, 0])]
    s = [max(-4.0, min(4.0, v)) for v in tr.get("scale", [1, 1, 1])]
    if left:
        ry, rz, tx = -ry, -rz, -tx
    return translate(tx, ty, tz) @ rot_xyz(rx, ry, rz) @ scale(*s)


def item_base():
    return translate(-0.5, -0.5, -0.5) @ scale(1 / 16.0)


# ------------------------------------------------------------------ meshes
class Mesh:
    def __init__(self):
        self.polys = []          # (pts Nx3, uvs, tex)

    def add(self, pts, uvs, tex):
        self.polys.append((np.array(pts, float), uvs, tex))

    def extend(self, other, m=None):
        for pts, uvs, tex in other.polys:
            p = pts if m is None else apply(m, pts)
            self.polys.append((p, uvs, tex))
        return self


def apply(m, pts):
    h = np.c_[pts, np.ones(len(pts))]
    return (m @ h.T).T[:, :3]


class _SceneShim:
    def __init__(self, mesh):
        self.mesh = mesh

    def add(self, pts, uvs, tex):
        self.mesh.add(pts, uvs, tex)


def json_mesh(model, textures):
    mesh = Mesh()
    json_model_quads(_SceneShim(mesh), model, textures)
    return mesh


def sprite_mesh(img):
    """item/generated, flattened to its two big faces (enough to read orientation)."""
    tex = tex_array(img)
    k = tex.shape[1] / 16.0
    mesh = Mesh()
    for z in (7.5, 8.5):
        pts = [(0, 16, z), (16, 16, z), (16, 0, z), (0, 0, z)]
        uvs = [(0, 0), (16 * k, 0), (16 * k, 16 * k), (0, 16 * k)]
        mesh.add(pts, uvs, tex)
    return mesh


def obj_mesh(path, textures, material_map=None):
    """Wavefront OBJ (v, vt, f, usemtl). Coordinates in block units -> converted to model pixels."""
    vs, vts, mesh, mat = [], [], Mesh(), None
    for line in open(path):
        p = line.split()
        if not p:
            continue
        if p[0] == "v":
            vs.append([float(x) * 16 for x in p[1:4]])
        elif p[0] == "vt":
            vts.append((float(p[1]), float(p[2])))
        elif p[0] == "usemtl":
            mat = p[1]
        elif p[0] == "f":
            idx = [q.split("/") for q in p[1:]]
            tex = textures[(material_map or {}).get(mat, mat)]
            th, tw = tex.shape[:2]
            pts = [vs[int(i[0]) - 1] for i in idx]
            uvs = [(vts[int(i[1]) - 1][0] * tw, (1 - vts[int(i[1]) - 1][1]) * th) for i in idx]
            mesh.add(pts, uvs, tex)
    return mesh


def box_mesh(m, x0, y0, z0, x1, y1, z1, color):
    """Plain coloured box (for body parts), coordinates already in the frame of m."""
    tex = np.zeros((1, 1, 4), np.uint8)
    tex[0, 0] = list(color) + [255]
    mesh = Mesh()
    c = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
    for f in ((0, 1, 2, 3), (4, 5, 6, 7), (0, 1, 5, 4), (3, 2, 6, 7), (0, 3, 7, 4), (1, 2, 6, 5)):
        mesh.add(apply(m, np.array([c[i] for i in f], float)), [(0, 0)] * 4, tex)
    return mesh


# ------------------------------------------------------------------ renderer (perspective, z-buffer)
class View:
    def __init__(self, w=480, h=270, fov=70.0, bg=(118, 150, 200)):
        self.w, self.h, self.fov = w, h, fov
        self.rgb = np.zeros((h, w, 3), np.float32)
        self.rgb[:] = bg
        self.z = np.full((h, w), -1e9, np.float32)

    def draw(self, mesh, cam=np.eye(4), light=(0.3, 0.8, 0.5)):
        ld = np.array(light, float)
        ld /= np.linalg.norm(ld)
        f = 1.0 / math.tan(self.fov * D / 2)
        aspect = self.w / self.h
        for pts, uvs, tex in mesh.polys:
            q = apply(cam, pts)
            if (q[:, 2] > -0.05).any():
                continue                                    # behind the near plane (Minecraft clips at 0.05)
            n = np.cross(q[1] - q[0], q[2] - q[0])
            ln = np.linalg.norm(n)
            if ln < 1e-12:
                continue
            n /= ln
            lit = 0.5 + 0.5 * abs(float(n @ ld))
            scr = []
            for v in q:
                x = v[0] * f / aspect / -v[2]
                y = v[1] * f / -v[2]
                scr.append(((x + 1) * self.w / 2, (1 - y) * self.h / 2, 1.0 / -v[2]))
            for i in range(1, len(scr) - 1):
                self._tri([scr[0], scr[i], scr[i + 1]], [uvs[0], uvs[i], uvs[i + 1]], tex, lit)

    def _tri(self, p, uv, tex, light):
        (x0, y0, z0), (x1, y1, z1), (x2, y2, z2) = p
        minx, maxx = int(max(0, math.floor(min(x0, x1, x2)))), int(min(self.w - 1, math.ceil(max(x0, x1, x2))))
        miny, maxy = int(max(0, math.floor(min(y0, y1, y2)))), int(min(self.h - 1, math.ceil(max(y0, y1, y2))))
        if minx > maxx or miny > maxy:
            return
        den = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2)
        if abs(den) < 1e-12:
            return
        xs, ys = np.meshgrid(np.arange(minx, maxx + 1) + 0.5, np.arange(miny, maxy + 1) + 0.5)
        a = ((y1 - y2) * (xs - x2) + (x2 - x1) * (ys - y2)) / den
        b = ((y2 - y0) * (xs - x2) + (x0 - x2) * (ys - y2)) / den
        c = 1 - a - b
        inside = (a >= -1e-6) & (b >= -1e-6) & (c >= -1e-6)
        if not inside.any():
            return
        depth = a * z0 + b * z1 + c * z2
        # perspective-correct texturing
        w = depth
        u = (a * uv[0][0] * z0 + b * uv[1][0] * z1 + c * uv[2][0] * z2) / np.maximum(w, 1e-9)
        v = (a * uv[0][1] * z0 + b * uv[1][1] * z1 + c * uv[2][1] * z2) / np.maximum(w, 1e-9)
        th, tw = tex.shape[:2]
        texel = tex[np.clip(np.floor(v).astype(int), 0, th - 1), np.clip(np.floor(u).astype(int), 0, tw - 1)]
        zsub = self.z[miny:maxy + 1, minx:maxx + 1]
        ok = inside & (depth > zsub) & (texel[:, :, 3] > 100)
        sub = self.rgb[miny:maxy + 1, minx:maxx + 1]
        sub[ok] = texel[:, :, :3][ok] * light
        zsub[ok] = depth[ok]

    def crosshair(self):
        cx, cy = self.w // 2, self.h // 2
        self.rgb[cy, cx - 6:cx + 7] = (255, 255, 255)
        self.rgb[cy - 6:cy + 7, cx] = (255, 255, 255)

    def image(self):
        return Image.fromarray(np.clip(self.rgb, 0, 255).astype(np.uint8), "RGB")


def look_at(eye, target, up=(0, 1, 0)):
    eye, target, up = np.array(eye, float), np.array(target, float), np.array(up, float)
    fwd = target - eye
    fwd /= np.linalg.norm(fwd)
    right = np.cross(fwd, up)
    right /= np.linalg.norm(right)
    u = np.cross(right, fwd)
    m = np.eye(4)
    m[0, :3], m[1, :3], m[2, :3] = right, u, -fwd
    return m @ translate(*(-eye))


# ------------------------------------------------------------------ humanoid
HUMANOID_ARMS = {"right": (-5.0, 2.0, 0.0), "left": (5.0, 2.0, 0.0)}


def part(pivot, xr=0.0, yr=0.0, zr=0.0):
    """ModelPart.translateAndRotate (pixels -> blocks, rotationZYX)."""
    return translate(pivot[0] / 16, pivot[1] / 16, pivot[2] / 16) @ rot_z(zr) @ rot_y(yr) @ rot_x(xr)


def entity_root(yaw=0.0, model_scale=0.9375):
    """LivingEntityRenderer up to the model: entity at the origin, facing +Z when yaw = 0."""
    return rot_y((180 - yaw) * D) @ scale(-1, -1, 1) @ scale(model_scale) @ translate(0, -1.501, 0)


POSES = {
    # name: (right arm (xRot, yRot, zRot), left arm)
    "idle": ((0.0, 0.0, 0.0), (0.0, 0.0, 0.0)),
    "item": ((-math.pi / 10, 0.0, 0.0), (0.0, 0.0, 0.0)),
    "crossbow_hold": ((-math.pi / 2 + 0.1, -0.3, 0.0), (-1.5, 0.6, 0.0)),
    "bow": ((-math.pi / 2, -0.1, 0.0), (-math.pi / 2, 0.5, 0.0)),
}


def humanoid(pose, root, skin=(196, 150, 120), shirt=(60, 90, 140), legs=(50, 50, 70), height=1.0):
    """Body boxes plus the two arm matrices (blocks) for a pose = (right (x,y,z), left (x,y,z))."""
    mesh = Mesh()
    s = 1 / 16
    mesh.extend(box_mesh(root @ part((0, 0, 0)), -4 * s, -8 * s, -4 * s, 4 * s, 0, 4 * s, skin))          # head
    mesh.extend(box_mesh(root @ part((0, 0, 0)), -4 * s, 0, -2 * s, 4 * s, 12 * s, 2 * s, shirt))        # body
    mesh.extend(box_mesh(root @ part((-1.9, 12, 0)), -2 * s, 0, -2 * s, 2 * s, 12 * s, 2 * s, legs))
    mesh.extend(box_mesh(root @ part((1.9, 12, 0)), -2 * s, 0, -2 * s, 2 * s, 12 * s, 2 * s, legs))
    (rx, ry, rz), (lx, ly, lz) = pose
    ra = root @ part(HUMANOID_ARMS["right"], rx, ry, rz)
    la = root @ part(HUMANOID_ARMS["left"], lx, ly, lz)
    mesh.extend(box_mesh(ra, -3 * s, -2 * s, -2 * s, 1 * s, 10 * s, 2 * s, skin))
    mesh.extend(box_mesh(la, -1 * s, -2 * s, -2 * s, 3 * s, 10 * s, 2 * s, skin))
    return mesh, ra, la


def held_item(arm_matrix, display, mesh, left=False):
    """ItemInHandLayer + ItemRenderer for one hand."""
    m = arm_matrix @ rot_x(-90 * D) @ rot_y(180 * D) @ translate((-1 if left else 1) / 16, 0.125, -0.625)
    m = m @ item_transform(display.get("thirdperson_lefthand" if left else "thirdperson_righthand"), left) @ item_base()
    return Mesh().extend(mesh, m)


def third_person(item, display, pose="item", views=((2.4, 1.4, 1.6), (-2.4, 1.3, 1.2), (0.3, 1.2, 2.8)), size=(320, 320),
                 extra=None):
    """Renders the player holding the item from a few camera positions (entity faces +Z)."""
    pose_v = POSES[pose] if isinstance(pose, str) else pose
    body, ra, _ = humanoid(pose_v, entity_root())
    scene = Mesh().extend(body).extend(held_item(ra, display, item))
    if extra:
        scene.extend(extra)
    out = Image.new("RGB", (size[0] * len(views), size[1]))
    for i, eye in enumerate(views):
        v = View(size[0], size[1], fov=50)
        v.draw(scene, look_at(eye, (0, 1.05, 0.2)))
        out.paste(v.image(), (i * size[0], 0))
    return out


def first_person_matrix(display, equip=0.0, left=False, arm=None):
    k = -1 if left else 1
    m = translate(k * 0.56, -0.52 + equip * -0.6, -0.72) if arm is None else arm
    return m @ item_transform(display.get("firstperson_lefthand" if left else "firstperson_righthand"), left) @ item_base()


def first_person(item, display, arm=None, size=(480, 270), fov=70):
    v = View(size[0], size[1], fov=fov)
    v.draw(Mesh().extend(item, first_person_matrix(display, arm=arm)))
    v.crosshair()
    return v.image()


def first_person_bounds(item, display, arm=None, w=16, h=9, fov=70):
    """Fraction of the item's vertices that land on screen, and its screen bounding box (-1..1)."""
    m = first_person_matrix(display, arm=arm)
    f = 1.0 / math.tan(fov * D / 2)
    pts = []
    for p, _, _ in item.polys:
        for v in apply(m, p):
            if v[2] < -0.05:
                pts.append((v[0] * f / (w / h) / -v[2], v[1] * f / -v[2]))
    a = np.array(pts)
    on = ((abs(a[:, 0]) <= 1) & (abs(a[:, 1]) <= 1)).mean()
    return on, a.min(0), a.max(0)


def hand_frame(display, left=False, pose=None):
    """Matrix from item model pixels to the right arm's ModelPart frame (pixels), for numeric checks."""
    m = rot_x(-90 * D) @ rot_y(180 * D) @ translate((-1 if left else 1) / 16, 0.125, -0.625)
    m = m @ item_transform(display.get("thirdperson_lefthand" if left else "thirdperson_righthand"), left) @ item_base()
    return scale(16) @ m


if __name__ == "__main__":
    # self-test with a sword-like arrow sprite: in third person the tip must point forward (+Z for this entity)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(16):
        img.putpixel((i, 15 - i), (220, 220, 230, 255))
        if i < 15:
            img.putpixel((i + 1, 15 - i), (220, 60, 60, 255))     # red = lower-right side of the diagonal
    handheld = {"thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4.0, 0.5], "scale": [0.85] * 3},
                "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68] * 3}}
    hf = hand_frame(handheld)
    tip = apply(entity_root() @ part(HUMANOID_ARMS["right"], *POSES["item"][0]) @ scale(1 / 16) @ hf, np.array([[16, 16, 8], [0, 0, 8]]))
    print("sword grip->tip (world):", np.round(tip[0] - tip[1], 3))
    side = apply(entity_root() @ part(HUMANOID_ARMS["right"], *POSES["item"][0]) @ scale(1 / 16) @ hf, np.array([[8, 8, 8], [12, 4, 8]]))
    print("lower-right side direction (world):", np.round(side[1] - side[0], 3))
    out = os.environ.get("TIDES_PREVIEW", "/tmp")
    third_person(sprite_mesh(img), handheld).save(os.path.join(out, "selftest_3p.png"))
    first_person(sprite_mesh(img), handheld).save(os.path.join(out, "selftest_1p.png"))
    print(first_person_bounds(sprite_mesh(img), handheld))
