"""(04/12) Preview of the Admiral at his desk (Alexandre: "montre-moi l'amiral assis, occupé sur le bureau"): his seat
and his desk built from their block models (tools/make_admiral_blocks.py, flat colours), the floor and the rug, the
wall behind him; he comes to stand before his seat, sits down, sits back a moment (the cigar's smoke rising), leans
over the chart and writes, dips the quill, writes on, slides a sheet over and reads it, looks up, and gets up.

    python3 tools/blender/admiral_sit_film.py /tmp/adm/v4.blend OUTDIR stills|film [fps]
"""
import json
import math
import os
import sys

import bpy  # noqa: E402
from mathutils import Matrix, Vector  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.dirname(HERE))
import admiral_preview as pv  # noqa: E402
from admiral_film import smooth, mix, smoke_pool  # noqa: E402
from admiral_film3 import show  # noqa: E402
from sealord_render import pose  # noqa: E402
import make_admiral as ma  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HERE))
MODELS = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides", "models", "block")
COL = {"w": (0.17, 0.1, 0.06), "v": (0.1, 0.14, 0.36), "g": (0.86, 0.64, 0.2), "l": (0.08, 0.13, 0.27), "p": (0.9, 0.86, 0.76),
       "k": (0.06, 0.06, 0.08), "o": (0.22, 0.42, 0.66), "f": (0.24, 0.15, 0.09), "c": (0.43, 0.26, 0.14), "e": (1.0, 0.45, 0.1)}
RANGE = tuple(int(v) for v in os.environ.get("RANGE", "0:100000").split(":"))
SIT_Z = 31.0 + 0.5 + 3.0 / 16.0           # where the game puts him on the seat (its centre, 3 px forward), MC z


def mat(name, rgb):
    m = bpy.data.materials.get(name) or bpy.data.materials.new(name)
    m.diffuse_color = (rgb[0], rgb[1], rgb[2], 1.0)
    m.roughness, m.metallic = 1.0, 0.0
    return m


def block_model(name, bx, by_, bz, turned=True, lift=0.0):
    """A block model (facing south: turned half round) as Blender boxes, in his frame (x to his left, -y before him)."""
    with open(os.path.join(MODELS, name + ".json")) as f:
        m = json.load(f)
    for k, el in enumerate(m["elements"]):
        (x0, y0, z0), (x1, y1, z1) = el["from"], el["to"]
        corners = [Vector((x, y, z)) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]
        rot = el.get("rotation")
        if rot:
            o = Vector(rot["origin"])
            ax = {"x": "X", "y": "Y", "z": "Z"}[rot["axis"]]
            R = Matrix.Rotation(math.radians(rot["angle"]), 3, ax)
            corners = [o + R @ (c - o) for c in corners]
        tex = next(iter(el["faces"].values()))["texture"].lstrip("#")
        pts = []
        for c in corners:
            px, py, pz = (16 - c.x, c.y + lift, 16 - c.z) if turned else (c.x, c.y + lift, c.z)
            X, Y, Z = bx + px / 16.0, bz + py / 16.0, by_ + pz / 16.0          # Minecraft world
            pts.append((X - 76.5, -(Z - SIT_Z), Y - 83.0))
        me = bpy.data.meshes.new("%s_%d" % (name, k))
        faces = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]
        me.from_pydata(pts, [], faces)
        me.validate()
        ob = bpy.data.objects.new(me.name, me)
        bpy.context.scene.collection.objects.link(ob)
        ob.data.materials.append(mat("blk_" + tex, COL.get(tex, (0.5, 0.5, 0.5))))


def room():
    block_model("admiral_seat", 76, 31, 83)
    block_model("admiral_seat_top", 76, 31, 84)
    block_model("admiral_desk", 76, 33, 83)

    def slab(name, x0, x1, y0, y1, z0, z1, rgb):
        me = bpy.data.meshes.new(name)
        v = [(x, y, z) for x in (x0, x1) for y in (y0, y1) for z in (z0, z1)]
        me.from_pydata(v, [], [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)])
        ob = bpy.data.objects.new(name, me)
        bpy.context.scene.collection.objects.link(ob)
        ob.data.materials.append(mat(name, rgb))

    def mc(x, z):
        return x - 76.5, -(z - SIT_Z)
    # the floor (spruce), the rug (gold border, navy), the wall behind him (quartz), the walls at his sides
    x0, y0 = mc(67, 42)
    x1, y1 = mc(86, 28)
    slab("floor", x0, x1, y0, y1, -0.1, 0.0, (0.42, 0.29, 0.17))
    rx0, ry0 = mc(70, 37)
    rx1, ry1 = mc(83, 29)
    slab("rug_border", rx0, rx1, ry0, ry1, 0.0, 0.03, (0.85, 0.66, 0.12))
    slab("rug", rx0 + 1, rx1 - 1, ry0 + 1, ry1 - 1, 0.0, 0.035, (0.12, 0.15, 0.42))
    wx0, wy = mc(67, 28)
    wx1, _ = mc(86, 28)
    slab("wall_n", wx0, wx1, wy, wy + 0.3, 0.0, 5.0, (0.88, 0.85, 0.8))
    slab("ceiling_band", wx0, wx1, wy - 0.02, wy, 4.4, 5.0, (0.1, 0.14, 0.42))


SEQ = [  # (animation, ticks, fade-in ticks, seated cigar smoke)
    ("idle", 14, 0),
    ("sit_down", 32, 4),
    ("sit", 70, 6),
    ("sit_work", 240, 16),
    ("sit", 36, 14),
    ("stand_up", 30, 6),
    ("idle", 16, 6),
]


def pose_for(name, t, rots_prev, offs_prev, fade_u):
    r, o = ma.pose_at(name, t)
    if name == "idle":
        o = dict(o)
        o["pelvis"] = (0.0, 0.0, -14.0)            # standing before his seat
    if fade_u < 1.0:
        r = mix(rots_prev, r, smooth(fade_u))
        o = mix(offs_prev, o, smooth(fade_u))
    return r, o


def run(blend, out, what, fps):
    bpy.ops.wm.open_mainfile(filepath=blend)
    body = bpy.data.objects["Admiral"]
    rig = bpy.data.objects["AdmiralRig"]
    cam = pv.setup((1000, 760))
    sc = bpy.context.scene
    sc.display.shading.show_shadows = True
    sc.display.shading.shadow_intensity = 0.25
    sc.camera.data.type = "PERSP"
    sc.camera.data.lens = 32
    room()
    ma.build_anims()
    os.makedirs(out, exist_ok=True)
    quill_hidden = [True]

    def set_quill(visible):
        # the quill is a part of the mesh: shown only while it is in his hand (the cigar stays in his mouth)
        show(body, False, "mouth")
        if not visible:
            grp = body.vertex_groups["_hidden"]
            if "quill" in body.vertex_groups:
                qi = body.vertex_groups["quill"].index
                grp.add([v.index for v in body.data.vertices if any(g.group == qi and g.weight > 0.5 for g in v.groups)], 1.0, "REPLACE")
        quill_hidden[0] = not visible

    def camera(yaw, pitch, dist, target=(0.0, -0.6, 2.0)):
        a, p = math.radians(yaw), math.radians(pitch)
        t = Vector(target)
        cam.location = t + Vector((math.sin(a) * math.cos(p), -math.cos(a) * math.cos(p), math.sin(p))) * dist
        cam.rotation_euler = (t - cam.location).to_track_quat("-Z", "Y").to_euler()

    if what == "stills":
        shots = [("sit", 0, False), ("sit_work", 13, True), ("sit_work", 80, True), ("sit_work", 170, True), ("sit_work", 215, True)]
        for name, t, quill in shots:
            set_quill(quill)
            r, o = ma.pose_at(name, t)
            pose(rig, r, o)
            for cy, cp, cd, tag in ((-20, 10, 6.5, "front"), (-78, 8, 6.0, "side"), (180, 58, 6.5, "back")):
                camera(cy, cp, cd)
                pv.shot(os.path.join(out, "%s_%03d_%s.png" % (name, t, tag)))
        return
    # the film
    sub = max(1, int(round(fps / 20)))
    puffs = smoke_pool()
    smoke = []
    frame = 0
    tick = 0.0
    r_prev, o_prev = {}, {}
    cam_yaw = -30.0
    for name, n, fade in SEQ:
        snap_r, snap_o = dict(r_prev), dict(o_prev)
        for fi in range(n * sub):
            i = fi / sub
            r, o = pose_for(name, i if not ma.ANIMS[name]["loop"] else (i if name != "idle" else tick), snap_r, snap_o,
                            1.0 if not fade else i / fade)
            r_prev, o_prev = r, o
            want_q = name == "sit_work"
            if want_q == quill_hidden[0]:
                set_quill(want_q)
            pose(rig, r, o)
            # the cigar's smoke
            if fi % (2 * sub) == 0:
                tip = rig.matrix_world @ rig.pose.bones["cigar"].tail
                free = [ob for ob in puffs if all(ob is not s[0] for s in smoke)]
                if free:
                    smoke.append([free[0], tip.copy(), 0.0])
            keep = []
            for s in smoke:
                ob, p, age = s
                age += 1.0 / sub
                p += Vector((0.006 * math.sin(age * 0.4), 0.004, 0.028)) / sub
                if age < 26.0:
                    rr = (0.014 + 0.024 * (age / 26.0) ** 0.7) * (1.0 - smooth((age - 15.6) / 10.4))
                    ob.location, ob.scale, ob.hide_render = p, (rr, rr, rr), False
                    keep.append([ob, p, age])
                else:
                    ob.hide_render = True
            smoke = keep
            # the camera: three-quarters in front, coming round to his side while he works, then back
            goal = -30.0
            if name == "sit_work":
                goal = -30.0 - 40.0 * smooth(i / 60.0) + 70.0 * smooth((i - 150) / 60.0)
            cam_yaw += (goal - cam_yaw) * (1.0 - 0.97 ** (1.0 / sub))
            camera(cam_yaw, 16.0, 10.5, (0.0, -0.7, 2.0))
            if RANGE[0] <= frame < RANGE[1]:
                pv.shot(os.path.join(out, "f%04d.png" % frame))
            frame += 1
            tick += 1.0 / sub
    print("frames", frame)


if __name__ == "__main__":
    run(sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4]) if len(sys.argv) > 4 else 60)
