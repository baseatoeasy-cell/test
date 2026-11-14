"""
Epic Fight pose checker: reproduces how Epic Fight 20.x poses its biped and draws held items, so items rendered under
Epic Fight are verified before a build (lesson 1 of the tracking doc, extended to Epic Fight).

  armature / animations : assets/epicfight/animmodels (row-major 4x4, translation in the last column, Blender Z-up;
                          the root gets the Blender -> Minecraft correction Rx(-90))
  item in hand          : pose = joint(Tool_R or Tool_L) @ correction @ ItemTransform(THIRD_PERSON_RIGHT_HAND) @ (-0.5) @ /16
                          correction = item_skins "transforms" for that joint, else the global one T(0, 0, -0.13) Rx(-90)
                          (RenderItemBase.getCorrectionMatrix / static init, read with javap). "minecraft:ranged" uses
                          the OFF_HAND joint (Tool_L) with THIRD_PERSON_RIGHT_HAND (RenderTwoHandedRangedWeapon).
Needs the Epic Fight jar unpacked in EF_DIR (default /tmp/ef).
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import posekit as pk  # noqa: E402
from art import rot_x, rot_y, rot_z, translate  # noqa: E402

EF_DIR = os.environ.get("EF_DIR", "/tmp/ef")
AM = os.path.join(EF_DIR, "assets", "epicfight", "animmodels")
B2M = rot_x(-math.pi / 2)


def _m(a):
    return np.array(a, float).reshape(4, 4)


class Armature:
    def __init__(self, name="biped"):
        d = json.load(open(os.path.join(AM, "entity", name + ".json")))
        self.raw = d
        arm = d["armature"]
        self.names = arm["joints"]
        self.local, self.parent, self.order = {}, {}, []

        def walk(nodes, parent):
            for j in nodes:
                self.local[j["name"]] = _m(j["transform"])
                self.parent[j["name"]] = parent
                self.order.append(j["name"])
                walk(j.get("children", []), j["name"])
        walk(arm["hierarchy"], None)
        self.bind = self.world({})
        self.inv_bind = {k: np.linalg.inv(v) for k, v in self.bind.items()}

    def world(self, local_pose):
        out = {}
        for n in self.order:
            m = local_pose.get(n, self.local[n])
            p = self.parent[n]
            out[n] = (out[p] @ m) if p else (B2M @ m)
        return out

    def mesh_tris(self, pose_world, parts=None):
        """Skinned triangles (Minecraft model space, blocks) as list of (3x3 points, part name)."""
        v = self.raw["vertices"]
        pos = np.array(v["positions"]["array"], float).reshape(-1, 3)
        vc = v["vcounts"]["array"]
        vi = v["vindices"]["array"]
        w = v["weights"]["array"]
        skin = {n: pose_world[n] @ self.inv_bind[n] for n in self.names}
        out_pos = np.zeros_like(pos)
        k = 0
        for i, c in enumerate(vc):
            acc = np.zeros(4)
            p4 = np.append(pos[i], 1.0)
            # vertex positions are bound in Minecraft space through the root correction
            p4 = B2M @ p4
            for _ in range(c):
                j, wi = vi[k], vi[k + 1]
                k += 2
                acc += w[wi] * (skin[self.names[j]] @ p4)
            out_pos[i] = acc[:3]
        tris = []
        for name, part in v["parts"].items():
            if parts and name not in parts:
                continue
            a = part["array"]
            for t in range(0, len(a), 9):
                tris.append((np.array([out_pos[a[t]], out_pos[a[t + 3]], out_pos[a[t + 6]]]), name))
        return tris


def load_anim(path, frame=0.0):
    """Local joint matrices of an animation at a fraction (0..1) of its length (nearest keyframe)."""
    if not os.path.isabs(path):
        path = os.path.join(AM, "animations", path)
    d = json.load(open(path))
    out = {}
    for j in d["animation"]:
        tr = j["transform"]
        i = min(len(tr) - 1, int(round(frame * (len(tr) - 1))))
        out[j["name"]] = _m(tr[i])
    return out


GLOBAL_TOOL = translate(0, 0, -0.13) @ rot_x(-math.pi / 2)


def skin_correction(skin, hand="mainhand", joint="Tool_R"):
    """Correction matrix of an item_skins JSON for a joint (translation, then Z, Y, X rotations, then scale)."""
    t = (skin or {}).get("transforms", {}).get(hand, {}).get(joint)
    if t is None:
        return GLOBAL_TOOL
    m = translate(*t.get("translation", [0, 0, 0]))
    r = t.get("rotation", [0, 0, 0])
    m = m @ rot_z(r[2] * pk.D) @ rot_y(r[1] * pk.D) @ rot_x(r[0] * pk.D)
    s = t.get("scale", [1, 1, 1])
    return m @ pk.scale(*s)


def item_matrix(pose_world, display_tp_right, skin=None):
    """Item model pixels -> model space, as Epic Fight draws a held item."""
    ranged = (skin or {}).get("renderer") == "minecraft:ranged"
    joint = "Tool_L" if ranged else "Tool_R"
    corr = skin_correction(skin, "offhand" if ranged else "mainhand", joint)
    return pose_world[joint] @ corr @ pk.item_transform(display_tp_right) @ pk.item_base()


def body_mesh(arm, pose_world, skin=(196, 150, 120), shirt=(60, 90, 140), legs=(50, 50, 70)):
    m = pk.Mesh()
    cols = {"head": skin, "hat": None, "torso": shirt, "jacket": None, "rightArm": skin, "leftArm": (170, 130, 100),
            "rightSleeve": None, "leftSleeve": None, "rightLeg": legs, "leftLeg": legs, "rightPants": None, "leftPants": None}
    for tri, name in arm.mesh_tris(pose_world):
        c = cols.get(name)
        if c is None:
            continue
        tex = np.zeros((1, 1, 4), np.uint8)
        tex[0, 0] = list(c) + [255]
        m.add(tri, [(0, 0)] * 3, tex)
    return m


def mask(name):
    return json.load(open(os.path.join(AM, "joint_mask", "biped", name + ".json")))["joints"]


def scene(anim, item_mesh=None, display=None, skin=None, frame=0.5, views=((2.2, 1.5, 1.8), (-2.2, 1.4, 1.4), (0.2, 1.3, -2.6)),
          size=(300, 300), arm=None, composite=None, joints=None):
    """composite: an animation layered over `anim` for the given joints only (Epic Fight composite layer)."""
    arm = arm or Armature()
    local = load_anim(anim, frame) if anim else {}
    if composite:
        over = load_anim(composite, frame)
        local.update({k: v for k, v in over.items() if k in joints})
    pw = arm.world(local)
    body = body_mesh(arm, pw)
    imgs = []
    full = pk.Mesh()
    full.extend(body)
    if item_mesh is not None:
        full.extend(item_mesh, item_matrix(pw, display, skin))
    for eye in views:
        v = pk.View(size[0], size[1], fov=40)
        v.draw(full, pk.look_at(eye, (0, 1.05, 0)))
        imgs.append(v.image())
    return imgs, pw


if __name__ == "__main__":
    from PIL import Image
    imgs, pw = scene("biped/living/idle.json")
    for n in ("Root", "Head", "Hand_R", "Tool_R", "Tool_L"):
        print(n, np.round(pw[n][:3, 3], 3))
    sheet = Image.new("RGB", (900, 300))
    for i, im in enumerate(imgs):
        sheet.paste(im, (i * 300, 0))
    sheet.save("/tmp/prev/ef_idle.png")


# ------------------------------------------------------------------ helpers for our items
ITEM_MODELS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "thieves_tides")


def our_item(name):
    """(mesh in model pixels, THIRD_PERSON_RIGHT_HAND display, item_skin or None) of one of our 3D items."""
    from art import tex_array
    from PIL import Image
    base = json.load(open(os.path.join(ITEM_MODELS, "models", "item", name + "_3d.json")))
    tex = {}
    for k, v in base.get("textures", {}).items():
        ns, path = v.split(":") if ":" in v else ("minecraft", v)
        root = ITEM_MODELS if ns == "thieves_tides" else os.path.join("/tmp/vref/assets/minecraft")
        tex[k] = tex_array(Image.open(os.path.join(root, "textures", path + ".png")))
    mesh = pk.json_mesh(base, tex)
    disp = base.get("display", {}).get("thirdperson_righthand")
    sp = os.path.join(ITEM_MODELS, "item_skins", name + ".json")
    skin = json.load(open(sp)) if os.path.exists(sp) else None
    return mesh, disp, skin


def vanilla_sprite(model_name, texture):
    from art import tex_array
    from PIL import Image
    d = json.load(open("/tmp/vref/assets/minecraft/models/item/%s.json" % model_name))
    return pk.sprite_mesh(Image.open("/tmp/vref/assets/minecraft/textures/item/%s.png" % texture)), d["display"]["thirdperson_righthand"]


def sheet(rows, path, cell=300):
    from PIL import Image
    h = len(rows)
    w = max(len(r) for r in rows)
    out = Image.new("RGB", (w * cell, h * cell))
    for i, r in enumerate(rows):
        for j, im in enumerate(r):
            out.paste(im, (j * cell, i * cell))
    out.save(path)


def decompose_skin(C):
    """Correction matrix -> item_skins joint entry (translation, rotation [x, y, z] applied Z then Y then X, scale)."""
    L = C[:3, :3]
    s = float(np.cbrt(np.linalg.det(L)))
    R = L / s
    # R = Rz(c) Ry(b) Rx(a)
    b = math.asin(max(-1.0, min(1.0, -R[2, 0])))
    a = math.atan2(R[2, 1], R[2, 2])
    c = math.atan2(R[1, 0], R[0, 0])
    out = {"translation": [round(float(v), 5) for v in C[:3, 3]],
           "rotation": [round(math.degrees(v), 3) for v in (a, b, c)],
           "scale": [round(s, 5)] * 3}
    assert np.allclose(skin_correction({"transforms": {"x": {"j": out}}}, "x", "j"), C, atol=1e-3), "skin decomposition failed"
    return out


def solve_correction(pose_world, joint, display, anchor_px, target_pos, forward, up, size):
    """Correction for `joint` so that the item (scaled to `size` in its display) puts anchor_px at target_pos with its
    -Z model axis along forward and +Y along up, in this pose."""
    import gunpose as gp
    T = translate(*target_pos) @ gp.frame(forward, up) @ pk.scale(size / 16.0) @ translate(*(-np.array(anchor_px, float)))
    D = pk.item_transform(display) @ pk.item_base()
    return np.linalg.inv(pose_world[joint]) @ T @ np.linalg.inv(D)
