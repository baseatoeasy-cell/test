"""The Lord of the Seas' fighting moves, one after the other, as a grey film to judge before building them in the game.

    python3 tools/blender/sealord_moves.py RAW.blend OUTDIR [fps]

The sabre in hand all along. A sequence of actions (make_sealord's keyframes): the five-cut chain, the lunge, the
whirlwind, a parry and its riposte, a deflection, the water blade, the dash (charge, rush onto a target that jumps,
blow), the maelstrom and the start of the second phase. Between actions the pose fades from where it was into the
next one (as SeaLordModel will), quickly inside a chain, a little slower into and out of the guard. His own motion:
the lunge and the dash carry him forward, the maelstrom is a real jump. Workbench grey, the coat's springs as in
the game, the camera following from three-quarters. Frames as PNG (ffmpeg makes the MP4).
"""

import bpy  # noqa: F401  (before mathutils)
import math
import os
import sys

from mathutils import Vector

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))

import sealord_grey as g  # noqa: E402
from sealord_render import pose  # noqa: E402

# (action, ticks to play it, fade into it in ticks, forward motion (from tick, to tick, blocks), label)
SEQ = [
    ("stance", 30, 0, None),
    ("attack1", 12, 4, None), ("attack3", 10, 3, None), ("cut_diag", 10, 3, None), ("attack3", 10, 3, None),
    ("attack2", 28, 3, None),
    ("stance", 16, 6, None),
    ("lunge", 24, 5, (6, 11, 4.5)),
    ("stance", 14, 6, None),
    ("whirl", 24, 5, None),
    ("stance", 12, 6, None),
    ("parry", 9, 3, None), ("riposte", 16, 2, (2, 6, 0.8)),
    ("stance", 12, 6, None),
    ("deflect", 9, 3, None),
    ("stance", 12, 5, None),
    ("wave", 24, 5, None),
    ("stance", 16, 6, None),
    ("dash_charge", 26, 5, None), ("dash", 14, 3, "dash"), ("dash_hit", 18, 2, None),
    ("stance", 16, 6, None),
    ("maelstrom", 34, 5, "jump"),
    ("stance", 14, 6, None),
    ("phase2", 44, 6, None),
    ("stance", 30, 6, None),
]
DASH_DIST = 11.0
# (V4.4) the rum barrel: drunk twice, from his left front, then in profile (the head going back)
DRINK = [
    ("stance", 24, 0, None, 35),
    ("drink", 70, 6, None, 35),
    ("stance", 20, 6, None, 35),
    ("drink", 70, 6, None, 82),
    ("stance", 24, 6, None, 82),
]
# (V4.4) at the wheel: steady, put over to starboard, back, to port, back; from his left front, from behind, in profile
HELM = [
    ("helm", 120, 0, None, 35),
    ("helm_starboard", 50, 14, None, 35),
    ("helm", 40, 14, None, 160),
    ("helm_port", 50, 14, None, 160),
    ("helm", 70, 14, None, 80),
]
HELM_TURN = {"helm_starboard": 30.0, "helm_port": -30.0}
LORD_WHEEL_COLOURS = [(40, 42, 58), (22, 23, 32), (46, 54, 66), (150, 236, 170), (200, 255, 220), (16, 46, 30)]


def wheel_prop():
    """The giant's wheel (assets lord_wheel_stand / _head / _wheel), where it stands before him at the helm: the post
    from half a block above his feet (a double slab under it, a bottom slab under him), its rim a block ahead. Returns
    the turning part, pivoting on the hub."""
    import json
    models = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "thieves_tides", "models", "block")
    mats = []
    for k, c in enumerate(LORD_WHEEL_COLOURS):
        m = bpy.data.materials.new("wheel%d" % k)
        m.diffuse_color = (c[0] / 255.0, c[1] / 255.0, c[2] / 255.0, 1.0)
        mats.append(m)
    from mathutils import Matrix, Vector

    def to_blender(px, py, pz, up):
        return Vector((px / 16.0 - 0.5, -(0.85 + pz / 16.0), 0.5 + up + py / 16.0))

    hub = to_blender(8.0, 20.0, 2.0, 1.0)
    pivot = bpy.data.objects.new("wheel_pivot", None)
    bpy.context.scene.collection.objects.link(pivot)
    pivot.location = hub
    for name, up in (("lord_wheel_stand", 0.0), ("lord_wheel_head", 1.0), ("lord_wheel_wheel", 1.0)):
        d = json.load(open(os.path.join(models, name + ".json")))
        for e in d["elements"]:
            f, t = e["from"], e["to"]
            uv = next(iter(e["faces"].values()))["uv"]
            tile = int(uv[0] // 8) + 2 * int(uv[1] // 4)
            bpy.ops.mesh.primitive_cube_add(size=1.0)
            ob = bpy.context.active_object
            lo, hi = to_blender(f[0], f[1], f[2], up), to_blender(t[0], t[1], t[2], up)
            m = Matrix.Translation((lo + hi) / 2) @ Matrix.Diagonal(Vector((abs(hi.x - lo.x), abs(hi.y - lo.y), abs(hi.z - lo.z), 1.0)))
            ob.data.materials.append(mats[min(tile, len(mats) - 1)])
            if "rotation" in e and e["rotation"]["angle"]:
                r = e["rotation"]
                o = to_blender(r["origin"][0], r["origin"][1], r["origin"][2], up)
                axis = {"x": (1, 0, 0), "y": (0, 0, 1), "z": (0, -1, 0)}[r["axis"]]
                m = Matrix.Translation(o) @ Matrix.Rotation(math.radians(r["angle"]), 4, Vector(axis)) @ Matrix.Translation(-o) @ m
            if name == "lord_wheel_wheel":
                ob.parent = pivot
                ob.matrix_parent_inverse = Matrix.Translation(-hub)
            ob.matrix_basis = m if name != "lord_wheel_wheel" else m
    return pivot


ONLY = {int(f) for f in os.environ.get("FRAMES", "").split(",") if f}     # (a check: only these frames)
KEG_SHOWN = (10.5, 55.0)      # the barrel in his hand between these ticks of the drink
KEG_THROW = (0.2, 0.08, 0.15)  # then thrown away to his left and behind (blocks per tick, rig space), 0.04 gravity


def keg_object(body):
    """A copy of the barrel's faces as an object of its own, for its flight once thrown."""
    import bmesh
    kg = body.vertex_groups["keg"].index
    keep = {v.index for v in body.data.vertices if any(gg.group == kg and gg.weight > 0.5 for gg in v.groups)}
    bm = bmesh.new()
    bm.from_mesh(body.data)
    bm.verts.ensure_lookup_table()
    bmesh.ops.delete(bm, geom=[v for v in bm.verts if v.index not in keep], context="VERTS")
    me = bpy.data.meshes.new("keg_fly")
    bm.to_mesh(me)
    for m in body.data.materials:
        me.materials.append(m)
    ob = bpy.data.objects.new("keg_fly", me)
    bpy.context.scene.collection.objects.link(ob)
    ob.hide_render = True
    return ob


def smooth(u):
    u = max(0.0, min(1.0, u))
    return u * u * (3 - 2 * u)


def lerp_pose(a, b, w):
    out = {}
    for k in set(a) | set(b):
        x, y = a.get(k, (0, 0, 0)), b.get(k, (0, 0, 0))
        out[k] = tuple(x[i] + (y[i] - x[i]) * w for i in range(3))
    return out


def main():
    blend, out = sys.argv[1], sys.argv[2]
    fps = int(sys.argv[3]) if len(sys.argv) > 3 else 60
    film = sys.argv[4] if len(sys.argv) > 4 else "moves"
    seq = DRINK if film == "drink" else HELM if film == "helm" else SEQ
    bpy.ops.wm.open_mainfile(filepath=blend)
    body = bpy.data.objects["SeaLord"]
    rig = bpy.data.objects["SeaLordRig"]
    os.makedirs(out, exist_ok=True)
    cam = g.setup((640, 720))
    g.hide_sabre_in_hand(body, inhand="drink" if film == "drink" else "helm" if film == "helm" else True)
    wheel = wheel_prop() if film == "helm" else None
    wheel_angle = 0.0
    if film == "drink":
        # two masks: with the barrel shown, and with it hidden too
        kg = body.vertex_groups["keg"].index
        hid = body.vertex_groups["_hidden"]
        both = body.vertex_groups.new(name="_hidden_keg")
        both.add([v.index for v in body.data.vertices
                  if any((gg.group == hid.index or gg.group == kg) and gg.weight > 0.5 for gg in v.groups)], 1.0, "REPLACE")
        fly = keg_object(body)
        import sealord_model as sm
        global KEG_PIVOT
        KEG_PIVOT = tuple(sm.keg_frame()[0])
        fly_m, fly_v, fly_t = None, None, 0.0
    argv = sys.argv
    sys.argv = [argv[0]]
    import make_sealord as ms
    sys.argv = argv
    ms.build()
    ms.build_anims()

    # a target for the dash: a post where the rush ends, that jumps as he comes (the dash follows it)
    bpy.ops.mesh.primitive_cube_add(size=1.0)
    dummy = bpy.context.active_object
    dummy.scale = (0.6, 0.6, 1.8)
    dummy.data.materials.append(bpy.data.materials.new("dummy"))
    dummy.hide_render = True

    sub = max(1, int(round(fps / 20)))
    dt = 1.0 / (20.0 * sub)
    names = ["front_r", "front_l", "back_r", "back_l"]
    ax, az, vx, vz = [0.0] * 4, [0.0] * 4, [0.0] * 4, [0.0] * 4
    pos = Vector((0.0, 0.0, 0.0))
    last = None
    prev_x = 0.0
    frame = 0
    tick = 0.0
    drag = 0.0
    for k, entry in enumerate(seq):
        name, n, fade, motion = entry[:4]
        yaw = entry[4] if len(entry) > 4 else 35
        start_pose = last
        start_pos = pos.copy()
        dash_from = None
        for fi in range(n * sub):
            t = fi / sub
            a = ms.ANIMS[name]
            rots, offs = ms.pose_at(name, t % a["length"] if a["loop"] else min(t, a["length"]))
            rots, offs = dict(rots), dict(offs)
            # the fade from where he was
            if start_pose is not None and fade > 0 and t < fade:
                w = smooth(t / fade)
                rots = lerp_pose(start_pose[0], rots, w)
                offs = lerp_pose(start_pose[1], offs, w)
            # his own motion
            v = 0.0
            if isinstance(motion, tuple):
                t0, t1, dist = motion
                f0, f1 = smooth((t - t0) / (t1 - t0)), smooth((t + 1.0 / sub - t0) / (t1 - t0))
                pos = start_pos + Vector((0, -dist * f0, 0))
                v = dist * (f1 - f0) * sub
            elif motion == "dash":
                # the target jumps as he comes; the rush goes for where it is now, every tick
                tgt = start_pos + Vector((0, -DASH_DIST, 0))
                lift = 2.2 * math.sin(math.pi * min(1.0, t / 11.0)) if t < 11 else 0.0
                tgt.z = lift
                dummy.hide_render = False
                dummy.location = (tgt.x, tgt.y - 0.9, tgt.z + 0.9)
                u = smooth(t / 11.0)
                pos = start_pos.lerp(Vector((tgt.x, tgt.y, 0.0)), u)
                pos.z = lift * min(1.0, u * 1.4)
                v = DASH_DIST / 11.0
            elif motion == "jump":
                h = 2.2 * math.sin(math.pi * (t - 7) / 11) if 7 <= t <= 18 else 0.0
                pos = Vector((start_pos.x, start_pos.y, h))
            if name == "dash_hit" and t > 2:
                dummy.hide_render = True
            if name not in ("dash", "dash_hit") and not (name == "dash_charge"):
                dummy.hide_render = True
            # the epaulettes stay level; the breath
            for s in ("r", "l"):
                aa = rots.get("arm_" + s, (0, 0, 0))
                rots["epaulette_" + s] = (-aa[0] * 0.75, -aa[1] * 0.5, -aa[2] * 0.75)
            # a whole turn (the whirlwind) is no turn at all: what the next fade starts from is wrapped
            last = ({b: (r[0], math.remainder(r[1], 2 * math.pi), r[2]) for b, r in rots.items()}, dict(offs))
            breath = math.sin(tick * 0.065)
            r = list(rots.get("chest", (0, 0, 0)))
            r[0] -= breath * 0.02
            rots["chest"] = tuple(r)
            # the coat's springs: driven by his speed and by the twist of his body (the whirlwind)
            twist = rots.get("pelvis", (0, 0, 0))[1] + rots.get("torso", (0, 0, 0))[1]
            twist_rate = (twist - prev_x) / dt / 20.0
            prev_x = twist
            drag += (v * 6.0 - drag) * (1.0 - 0.75 ** (1.0 / sub))
            for p in range(4):
                front, right = p < 2, p % 2 == 0
                tx = drag * (0.55 if front else 1.0) + math.sin(tick / 20.0 * 1.3 + p * 1.7) * 0.03
                tz = max(-0.6, min(0.6, -twist_rate * 3.0)) * (0.8 if front else 1.1)
                if not front:
                    tz += (1.0 if right else -1.0) * (abs(tz) * 0.45 + abs(drag) * 0.15)
                for (arr, varr, target) in ((ax, vx, tx), (az, vz, tz)):
                    f = 55.0 * (target - arr[p]) - 8.0 * varr[p]
                    varr[p] += f * dt
                    arr[p] = max(-0.9, min(1.3, arr[p] + varr[p] * dt))
            lean = sum(rots.get(b, (0, 0, 0))[0] for b in ("pelvis", "torso", "chest", "neck", "head"))
            for p, nm in enumerate(names):
                for j in range(3):
                    share = 0.55 if j == 0 else 0.3 if j == 1 else 0.25
                    rx = ax[p] * share - (lean * 0.35 if j == 0 else 0.0)
                    rots["coat_%s_%d" % (nm, j)] = (rx, 0.0, az[p] * share)
            rots["hair_back"] = (-lean * 0.6 + drag * 0.35, 0, 0)
            rots["beard_mid"] = (-lean * 0.75, 0, 0)
            if film == "drink":
                shown = name == "drink" and KEG_SHOWN[0] <= t < KEG_SHOWN[1]
                body.modifiers["hide"].vertex_group = "_hidden" if shown else "_hidden_keg"
            pose(rig, rots, offs)
            rig.location = pos
            bpy.context.view_layer.update()
            if film == "drink":
                pb = rig.pose.bones["keg"]
                if name == "drink" and fly_m is None and t >= KEG_SHOWN[1]:
                    # let go: from where the hand held it, on its own
                    fly_m = rig.matrix_world @ pb.matrix @ pb.bone.matrix_local.inverted()
                    fly_v, fly_t = Vector(KEG_THROW), 0.0
                    fly.hide_render = False
                if fly_m is not None and not fly.hide_render:
                    from mathutils import Matrix
                    tt = fly_t
                    piv = fly_m @ Vector(KEG_PIVOT)
                    d = Vector((fly_v.x * tt, fly_v.y * tt, fly_v.z * tt - 0.02 * tt * tt))
                    spin = Matrix.Translation(piv + d) @ Matrix.Rotation(-0.32 * tt, 4, "Y") @ Matrix.Translation(-piv)
                    fly.matrix_world = spin @ fly_m
                    fly_t += 1.0 / sub
                    if piv.z + d.z < 0.5:
                        fly.hide_render = True      # it bursts on the deck (wood splinters in the game)
                if name != "drink":
                    fly_m = None
            if wheel is not None:
                # the wheel goes over as the ship turns, 30 degrees, his hands with it (MC +z rotation = -y here)
                target = HELM_TURN.get(name, 0.0)
                wheel_angle += (target - wheel_angle) * min(1.0, 1.0 / (sub * 5.0))
                wheel.rotation_euler = (0.0, math.radians(-wheel_angle), 0.0)
                wheel.location.x = pos.x
            if film == "drink":
                g.look(cam, yaw, (pos.x + 0.3, pos.y, 3.3), 16.0, pitch=6.0, scale=6.6)
            elif film == "helm":
                g.look(cam, yaw, (pos.x, pos.y - 0.6, 3.0), 16.0, pitch=10.0, scale=6.4)
            else:
                g.look(cam, 35, (pos.x, pos.y - 1.0, 2.9), 16.0, pitch=7.0, scale=8.2)
            if not ONLY or frame in ONLY:
                g.shot(os.path.join(out, "m%04d.png" % frame))
            frame += 1
            tick += 1.0 / sub
        print("move", k, name, "to frame", frame, flush=True)
    print("frames", frame)


if __name__ == "__main__":
    main()
