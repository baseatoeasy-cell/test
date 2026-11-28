"""The Admiral's preview film (Alexandre, 28/11): rest -> a few steps -> he spots a pirate and turns square to him,
drawing -> closes in -> the cleave and the backhand -> back in guard. Shown twice: from three-quarters, then from
behind. What is to be judged above all: the coat stays laid on his shoulders, its panels and empty sleeves react to the
blows and turns (lifting, overshooting a little, falling back with weight), and nothing cuts through the arms, the legs
or the sabre.

    python3 tools/blender/admiral_film.py RAW.blend OUTDIR [fps] [pass]      # pass: 34, back or both (default)

The coat: a spring per panel and segment (two angles each), driven like the game will drive it (AdmiralCloth): the
walk's drag, the turns of his body and of his chest (lag, then the cloth flaring out), the legs and arms swinging back
into it; stiffer near the shoulders, looser at the hem, a little under-damped. Frames as PNG; ffmpeg makes the MP4.
"""
import math
import os
import sys

import bpy  # noqa: E402
from mathutils import Matrix, Vector  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.dirname(HERE))
import admiral_preview as pv  # noqa: E402
from sealord_render import pose  # noqa: E402
import make_admiral as ma  # noqa: E402

ONLY = {int(f) for f in os.environ.get("FRAMES", "").split(",") if f}
CLOSE = bool(os.environ.get("CLOSE"))                 # (a check: close on the shoulders)

# (animation, ticks, fade in (ticks), motion, sabre drawn (False, True, or the tick it comes out))
SEQ = [
    ("idle", 40, 0, None, False),
    ("walk", 52, 8, ("walk", 2.9 / 40.0), False),
    ("turn_draw", 26, 3, ("turn", -90.0, 1, 9), 10),
    ("advance", 24, 4, ("advance", 3.6 / 24.0), True),
    ("cleave", 22, 3, ("step", 11, 14, 0.55), True),
    ("backhand", 22, 1, ("step", 4, 7, 0.3), True),
    ("stance", 40, 6, None, True),
]
PANELS = ["side_r", "back_r", "back_l", "side_l"]
SHARE = (0.5, 0.32, 0.26)                     # how the swing is shared down a panel (the segments add up)
STIFF = (60.0, 42.0, 30.0)                    # springs: stiffer at the shoulders, looser at the hem
DAMP = (8.0, 6.0, 4.6)                        # a little under-damped: the cloth overshoots, then settles


def smooth(u):
    u = max(0.0, min(1.0, u))
    return u * u * (3 - 2 * u)


def mix(a, b, u):
    out = {}
    for k in set(a) | set(b):
        x, y = a.get(k, (0, 0, 0)), b.get(k, (0, 0, 0))
        out[k] = tuple(x[i] + (y[i] - x[i]) * u for i in range(3))
    return out


class Cloth:
    """The coat's springs. Angles (rx: the hem back, rz: the hem to his right), per panel, per segment."""

    def __init__(self):
        self.a = {(p, k): [0.0, 0.0] for p in PANELS for k in range(3)}
        self.v = {(p, k): [0.0, 0.0] for p in PANELS for k in range(3)}
        self.sa = {(s, k): [0.0, 0.0] for s in "rl" for k in range(2)}
        self.sv = {(s, k): [0.0, 0.0] for s in "rl" for k in range(2)}

    def step(self, dt, speed, turn, rots):
        """speed: blocks a tick forward; turn: how fast his chest turns (radians a tick, + to his left)."""
        drag = max(0.0, min(0.4, speed * 2.6))
        turn = max(-0.3, min(0.3, turn))                # a fast turn lifts the cloth, never into a wing
        flare = min(0.38, abs(turn) * 1.5)
        lean = sum(rots.get(b, (0, 0, 0))[0] for b in ("pelvis", "torso", "chest"))
        arm = {s: rots.get("arm_" + s, (0, 0, 0)) for s in "rl"}
        thigh = {s: rots.get("thigh_" + s, (0, 0, 0))[0] for s in "rl"}
        for p in PANELS:
            side = p.startswith("side")
            s = p[-1]
            out = 1.0 if s == "r" else -1.0             # rz towards the outside of that side
            tx = drag * (0.75 if side else 1.0) + (0.0 if side else flare * 0.55)
            tz = -turn * 1.1 + (out * flare * (0.9 if side else 0.35))
            # the legs and arms swinging back push the cloth behind them
            tx += max(0.0, thigh[s]) * (0.25 if side else 0.6)
            if side:
                tx += max(0.0, arm[s][0]) * 0.7
                tz += out * max(0.0, out * arm[s][2]) * 0.6      # (an arm out to its side: + rz for the right one)
            for k in range(3):
                key = (p, k)
                gx, gz = tx * SHARE[k], tz * SHARE[k]
                if k == 0:
                    gx -= lean * 0.8                    # the cloth hangs down whatever his chest does
                for i, g in enumerate((gx, gz)):
                    f = STIFF[k] * (g - self.a[key][i]) - DAMP[k] * self.v[key][i]
                    self.v[key][i] += f * dt
                    self.a[key][i] += self.v[key][i] * dt
                # never in through the legs or the arms
                if not side:
                    self.a[key][0] = max(self.a[key][0], -0.06 * (k + 1) if k == 0 else -0.04)
                else:
                    self.a[key][1] = self.a[key][1] if out * self.a[key][1] > -0.05 else -0.05 * out
        for s in "rl":
            out = 1.0 if s == "r" else -1.0
            tx = drag * 0.9 + max(0.0, arm[s][0]) * 0.8 + flare * 0.3
            tz = -turn * 1.0 + out * flare * 0.7
            for k in range(2):
                key = (s, k)
                gx, gz = tx * (0.6, 0.4)[k], tz * (0.6, 0.4)[k]
                if k == 0:
                    gx -= lean * 0.8
                for i, g in enumerate((gx, gz)):
                    f = (50.0, 34.0)[k] * (g - self.sa[key][i]) - (7.0, 5.0)[k] * self.sv[key][i]
                    self.sv[key][i] += f * dt
                    self.sa[key][i] += self.sv[key][i] * dt

    def apply(self, rots):
        for p in PANELS:
            for k in range(3):
                ax, az = self.a[(p, k)]
                rots["coat_%s_%d" % (p, k)] = (ax, 0.0, az)
        for s in "rl":
            for k in range(2):
                ax, az = self.sa[(s, k)]
                rots["sleeve_%s_%d" % (s, k)] = (ax, 0.0, az)


def dummy(at):
    """A stand-in for the pirate he goes for: a plain figure of boxes."""
    m = bpy.data.materials.new("dummy")
    m.diffuse_color = (0.5, 0.42, 0.36, 1.0)
    obs = []
    for c, s in (((0, 0, 0.45), (0.5, 0.3, 0.9)), ((0, 0, 1.25), (0.55, 0.32, 0.75)), ((0, 0, 1.85), (0.42, 0.42, 0.42)),
                 ((-0.4, 0, 1.3), (0.2, 0.2, 0.7)), ((0.4, 0, 1.3), (0.2, 0.2, 0.7))):
        bpy.ops.mesh.primitive_cube_add(size=1.0, location=Vector(at) + Vector(c))
        ob = bpy.context.active_object
        ob.scale = s
        ob.data.materials.append(m)
        obs.append(ob)
    return obs


def smoke_pool(n=22):
    m = bpy.data.materials.new("smoke")
    m.diffuse_color = (0.86, 0.86, 0.88, 1.0)
    pool = []
    for i in range(n):
        bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=1.0)
        ob = bpy.context.active_object
        ob.data.materials.append(m)
        ob.hide_render = True
        pool.append(ob)
    return pool


def run(blend, out, fps, passes):
    bpy.ops.wm.open_mainfile(filepath=blend)
    body = bpy.data.objects["Admiral"]
    rig = bpy.data.objects["AdmiralRig"]
    cam = pv.setup((720, 840))
    ma.build_anims()
    sub = max(1, int(round(fps / 20)))
    dt = 1.0 / (20.0 * sub)
    # where the pirate stands: square to his right after the walk
    walk_len = 2.9 / 40.0 * (52 - 9)
    target = Vector((-6.2, -walk_len, 0.0))
    dummy((target.x, target.y, 0.0))
    puffs = smoke_pool()
    os.makedirs(out, exist_ok=True)
    frame = 0
    for cam_name, cam_off in (("34", -38.0), ("back", 160.0)):
        if passes not in ("both", cam_name):
            continue
        cloth = Cloth()
        pv.show_sabre(body, False)
        pos, yaw = Vector((0, 0, 0)), 0.0
        prev_pose, cur = {}, {}
        dist = {"walk": 0.0, "advance": 0.0}
        prev_twist = 0.0
        cam_yaw, cam_pos = yaw + cam_off, pos.copy()
        smoke = []                                       # (object, position, age)
        tick = 0.0
        drawn = False
        for name, n, fade, motion, sab in SEQ:
            snap = dict(cur)
            for fi in range(n * sub):
                i = fi / sub
                v = 0.0
                dyaw = 0.0
                if motion and motion[0] in ("walk", "advance"):
                    ramp = smooth(i / (8.0 if motion[0] == "walk" else 3.0)) * smooth((n - i) / (10.0 if motion[0] == "walk" else 6.0))
                    v = motion[1] * ramp
                    dist[motion[0]] += v / sub
                elif motion and motion[0] == "turn":
                    _, total, t0, t1 = motion
                    u0, u1 = smooth((i - t0) / (t1 - t0)), smooth((i + 1.0 / sub - t0) / (t1 - t0))
                    dyaw = total * (u1 - u0)
                elif motion and motion[0] == "step":
                    _, t0, t1, d = motion
                    u0, u1 = smooth((i - t0) / (t1 - t0)), smooth((i + 1.0 / sub - t0) / (t1 - t0))
                    v = d * (u1 - u0) * sub
                yaw += dyaw
                a = math.radians(yaw)
                fwd = Vector((math.sin(a), -math.cos(a), 0))       # he faces -y at yaw 0 (the rig turned by yaw)
                pos += fwd * (v / sub)
                # the pose: this action, faded in from where the last one was
                if name in ("walk", "advance"):
                    stride = 2.9 if name == "walk" else 3.6
                    length = ma.ANIMS[name]["length"]
                    rots, offs = ma.pose_at(name, dist[name] / stride * length)
                    if name == "walk":
                        idle_r, idle_o = ma.pose_at("idle", tick)
                        w = smooth(v / (2.9 / 40.0) * 1.4)
                        rots, offs = mix(idle_r, rots, w), mix(idle_o, offs, w)
                else:
                    rots, offs = ma.pose_at(name, i if not ma.ANIMS[name]["loop"] else tick)
                if fade and i < fade:
                    rots = mix(snap.get("rots", {}), rots, smooth(i / fade))
                    offs = mix(snap.get("offs", {}), offs, smooth(i / fade))
                cur = {"rots": rots, "offs": offs}
                rots = dict(rots)
                # an arm lifted high takes its shoulder up with it (and the cloth riding on it)
                for sd, sg in (("r", 1.0), ("l", -1.0)):
                    raise_ = smooth((-rots.get("arm_" + sd, (0, 0, 0))[0] - 1.1) / 1.3)
                    if raise_ > 0:
                        sh = list(rots.get("shoulder_" + sd, (0, 0, 0)))
                        sh[2] += sg * 0.32 * raise_
                        rots["shoulder_" + sd] = tuple(sh)
                # breathing on the chest
                r = list(rots.get("chest", (0, 0, 0)))
                r[0] -= math.sin(tick * 0.06) * 0.02
                rots["chest"] = tuple(r)
                # the sabre: in the hand from its tick
                want = sab if isinstance(sab, bool) else i >= sab
                if want != drawn:
                    drawn = want
                    pv.show_sabre(body, drawn)
                # the cloth, driven by his speed and how fast his chest turns (body + twist)
                twist = sum(rots.get(b, (0, 0, 0))[1] for b in ("pelvis", "torso", "chest"))
                turn = math.radians(dyaw) * sub + (twist - prev_twist) * sub * -1.0
                prev_twist = twist
                cloth.step(dt, v, turn, rots)
                cloth.apply(rots)
                pose(rig, rots, offs)
                rig.location = pos
                rig.rotation_euler = (0, 0, math.radians(yaw))
                bpy.context.view_layer.update()
                # the cigar's smoke: a thin thread of puffs rising from its tip
                if fi % (2 * sub) == 0:
                    tipb = rig.pose.bones["cigar"]
                    tip = rig.matrix_world @ tipb.tail
                    free = [o for o in puffs if all(o is not s[0] for s in smoke)]
                    if free:
                        smoke.append([free[0], tip.copy(), 0.0])
                keep = []
                for s in smoke:
                    ob, p, age = s
                    age += 1.0 / sub
                    p += Vector((0.006 * math.sin(age * 0.4 + frame * 0.01), 0.004, 0.028)) / sub
                    life = 26.0
                    if age < life:
                        r = 0.014 + 0.024 * (age / life) ** 0.7
                        r *= 1.0 - smooth((age - life * 0.6) / (life * 0.4))
                        ob.location = p
                        ob.scale = (r, r, r)
                        ob.hide_render = False
                        keep.append([ob, p, age])
                    else:
                        ob.hide_render = True
                smoke = keep
                # the camera: from three-quarters (or behind), following him and turning after him, a little late
                cam_yaw += ((yaw + cam_off) - cam_yaw) * (1.0 - 0.9 ** (1.0 / sub))
                cam_pos += (pos - cam_pos) * (1.0 - 0.85 ** (1.0 / sub))
                if CLOSE:
                    pv.look(cam, cam_yaw, (cam_pos.x, cam_pos.y, 3.3), 14.0, pitch=8.0, scale=3.2)
                else:
                    pv.look(cam, cam_yaw, (cam_pos.x, cam_pos.y, 2.25), 14.0, pitch=4.0, scale=6.8)
                if not ONLY or frame in ONLY:
                    pv.shot(os.path.join(out, "f%04d.png" % frame))
                frame += 1
                tick += 1.0 / sub
    print("frames", frame)


if __name__ == "__main__":
    blend, out = sys.argv[1], sys.argv[2]
    fps = int(sys.argv[3]) if len(sys.argv) > 3 else 60
    passes = sys.argv[4] if len(sys.argv) > 4 else "both"
    run(blend, out, fps, passes)
