"""The Admiral's third preview (Alexandre, 29/11: the second phase, at 40% of his life): in his guard, burning ->
he stands his ground, the fire gathering round him -> takes the cigar from his mouth, throws it down: it bursts ->
he erupts in flames from all over him (his life back to 80%) -> burning now, the Fangs faster (x1.25) -> his guard.
Shown from three-quarters in front (the cigar), the camera coming round to his side.

(Built on admiral_film2.py, the fire film.) The second preview (Alexandre, 29/11: "une épée de feu, des combos, des attaques de feu, très agressif"):
rest -> he spots his prey, turns and draws: the blade catches fire from the guard to the point -> the Mad Dog's Fangs
(cleave, backhand, sweep, chained) -> the Lava Bite (sinks low, the blade glowing hotter, then hurls himself five blocks
into a thrust, fire left on the ground) -> the Flame Tide (both hands, the sword raised high, brought down into the
ground: a line of fire geysers runs out) -> the Inferno Circle (a whole turn, the blade flat, a ring of fire spreading
round him) -> the guard. Twice: from three-quarters, then from behind (the coat).

    python3 tools/blender/admiral_film2.py RAW.blend OUTDIR [fps] [pass]

The fire is drawn in plain shapes (the film's: flames as tapering spikes in three colours, arcs of fire behind the
blade when it moves fast, embers); in the game it will be particles and glowing textures.
"""
import math
import os
import random
import sys

import bpy  # noqa: E402
import bmesh  # noqa: E402
from mathutils import Vector  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.dirname(HERE))
import admiral_preview as pv  # noqa: E402
import admiral_model as am  # noqa: E402
from admiral_film import Cloth, smooth, mix, smoke_pool  # noqa: E402
from sealord_render import pose  # noqa: E402
import make_admiral as ma  # noqa: E402

ONLY = {int(f) for f in os.environ.get("FRAMES", "").split(",") if f}
RNG = random.Random(7)

# (animation, ticks, fade in, motion, sword drawn (bool, or the tick it comes out))
SEQ = [
    ("stance", 18, 0, None, True),
    ("phase2", 84, 3, None, True),
    ("stance", 20, 6, None, True),
    ("cleave", 22, 3, ("step", 11, 14, 0.55), True),
    ("backhand", 10, 1, ("step", 4, 7, 0.3), True),
    ("sweep", 20, 2, ("step", 5, 8, 0.7), True),
    ("stance", 26, 6, None, True),
]
FAST = 1.25                                  # his moves in the second phase
RELEASE, LANDS = 47, 52                      # the cigar leaves his hand, bursts on the ground
# where the flames come out of him in the second phase: (bone, from head to tail 0..1)
BODY_FLAMES = [("epaulette_r", 0.5), ("epaulette_l", 0.5), ("arm_r", 0.5), ("arm_l", 0.5), ("forearm_r", 0.4), ("forearm_l", 0.4),
               ("chest", 0.9), ("chest", 0.3), ("torso", 0.5), ("coat", 0.1), ("coat_back_r_0", 0.6), ("coat_back_l_0", 0.6),
               ("thigh_r", 0.3), ("thigh_l", 0.3), ("neck", 1.0), ("hand_l", 0.5), ("shoulder_r", 0.6), ("shoulder_l", 0.6),
               ("coat_side_r_0", 0.5), ("coat_side_l_0", 0.5), ("shin_r", 0.2), ("shin_l", 0.2)]
HITS = {"cleave": 13, "backhand": 7, "sweep": 8, "lava_bite": 15, "flame_tide": 16, "inferno": 12}

FIRE = {"core": (1.0, 0.95, 0.55), "mid": (1.0, 0.62, 0.1), "out": (0.95, 0.3, 0.04)}
TRAIL = [(1.0, 0.95, 0.62), (1.0, 0.62, 0.1), (0.92, 0.28, 0.03)]


def material(name, rgb):
    m = bpy.data.materials.new(name)
    m.diffuse_color = (rgb[0], rgb[1], rgb[2], 1.0)
    return m


def spike_mesh():
    """A flame: a tapering four-sided spike, base round the origin, point up (z 1)."""
    me = bpy.data.meshes.new("spike")
    v = [(-0.5, -0.5, 0), (0.5, -0.5, 0), (0.5, 0.5, 0), (-0.5, 0.5, 0), (-0.3, -0.3, 0.45), (0.3, -0.3, 0.45),
         (0.3, 0.3, 0.45), (-0.3, 0.3, 0.45), (0, 0, 1)]
    f = [(0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7), (4, 5, 8), (5, 6, 8), (6, 7, 8), (7, 4, 8), (3, 2, 1, 0)]
    me.from_pydata(v, [], f)
    return me


class Pool:
    def __init__(self, mesh, mat, n):
        self.obs = []
        if not mesh.materials:
            mesh.materials.append(mat)
        for i in range(n):
            ob = bpy.data.objects.new("fx", mesh)
            bpy.context.scene.collection.objects.link(ob)
            ob.material_slots[0].link = "OBJECT"           # the mesh is shared: each flame has its own colour
            ob.material_slots[0].material = mat
            ob.hide_render = True
            self.obs.append(ob)
        self.used = 0

    def reset(self):
        self.used = 0

    def put(self, pos, d, length, width):
        if self.used >= len(self.obs) or length < 0.01:
            return
        ob = self.obs[self.used]
        self.used += 1
        ob.location = pos
        ob.rotation_mode = "QUATERNION"
        ob.rotation_quaternion = Vector(d).normalized().to_track_quat("Z", "Y")
        ob.scale = (width, width, length)
        ob.hide_render = False

    def finish(self):
        for ob in self.obs[self.used:]:
            ob.hide_render = True


def show(body, drawn, cigar):
    """The drawn sword or the sheathed hilt; the cigar in his mouth, in his left hand, or gone."""
    for mod in list(body.modifiers):
        if mod.type == "MASK":
            body.modifiers.remove(mod)
    hide = ["hilt_sheathed", "palm_r"] if drawn else ["sabre", "fist_r"]
    hide += {"mouth": ["cigar_held"], "hand": ["cigar"], "none": ["cigar", "cigar_held"]}[cigar]
    grp = body.vertex_groups.get("_hidden") or body.vertex_groups.new(name="_hidden")
    idx = {body.vertex_groups[n].index for n in hide if n in body.vertex_groups}
    grp.remove([v.index for v in body.data.vertices])
    grp.add([v.index for v in body.data.vertices if any(g.group in idx and g.weight > 0.5 for g in v.groups)], 1.0, "REPLACE")
    mask = body.modifiers.new("hide", "MASK")
    mask.vertex_group = "_hidden"
    mask.invert_vertex_group = True
    bpy.context.view_layer.objects.active = body
    while body.modifiers[0].name != "hide":
        bpy.ops.object.modifier_move_up(modifier="hide")


def flicker(t, k):
    return 0.62 + 0.22 * math.sin(t * 0.9 + k * 2.3) + 0.16 * math.sin(t * 2.3 + k * 1.1)


def run(blend, out, fps, passes):
    bpy.ops.wm.open_mainfile(filepath=blend)
    body = bpy.data.objects["Admiral"]
    rig = bpy.data.objects["AdmiralRig"]
    cam = pv.setup((720, 840))
    bpy.context.scene.display.shading.show_shadows = True
    bpy.context.scene.display.shading.shadow_intensity = 0.22
    ma.build_anims()
    sub = max(1, int(round(fps / 20)))
    dt = 1.0 / (20.0 * sub)
    # the ground
    bpy.ops.mesh.primitive_plane_add(size=300, location=(0, 0, 0))
    bpy.context.active_object.active_material = material("ground", (0.6, 0.6, 0.55))
    spike = spike_mesh()
    pools = {k: Pool(spike, material("fire_" + k, c), 260) for k, c in FIRE.items()}
    embers = Pool(spike, material("ember_fx", (1.0, 0.7, 0.2)), 140)
    puffs = smoke_pool()
    # the blade's points at rest (the sword's frame placed as in admiral_model.build_weapons), to follow the bone
    grip = am.sabre_grip()
    guard = grip + Vector((0.0, -am.GRIP_MID, 0.0))
    K = 16
    blade_rest = []
    for i in range(K + 1):
        u = 0.08 + 0.92 * i / K
        s, back, edge, t = am.blade_row(u)
        blade_rest.append((guard + Vector((0, -s, (back + edge) / 2)), guard + Vector((0, -s, back)), guard + Vector((0, -s, edge))))
    sab = rig.data.bones["sabre"]
    os.makedirs(out, exist_ok=True)
    frame = 0
    for cam_name, cam_off in (("34", -35.0),):
        if passes not in ("both", cam_name):
            continue
        cloth = Cloth()
        drawn, cigar = True, "mouth"
        show(body, drawn, cigar)
        after2 = False
        burn = 0.0
        flight = None
        pos, yaw = Vector((0, 0, 0)), 0.0
        cur = {}
        prev_twist = 0.0
        cam_yaw, cam_pos = yaw + cam_off, pos.copy()
        smoke, sparks, fires, hist = [], [], [], []
        prev_blade = None
        tick = 0.0
        ignite_at = -100.0
        heat = 1.0
        for name, n, fade, motion, sab_flag in SEQ:
            snap = dict(cur)
            if "rots" in snap and "pelvis" in snap["rots"]:
                rx, ry, rz = snap["rots"]["pelvis"]
                ry = math.atan2(math.sin(ry), math.cos(ry))          # a whole turn ends where it began
                snap["rots"] = dict(snap["rots"], pelvis=(rx, ry, rz))
            speed = FAST if after2 and name != "stance" else 1.0
            for fi in range(int(round(n / speed * sub))):
                i = fi / sub * speed
                v, dyaw = 0.0, 0.0
                if motion and motion[0] == "turn":
                    _, total, t0, t1 = motion
                    dyaw = total * (smooth((i + 1.0 / sub - t0) / (t1 - t0)) - smooth((i - t0) / (t1 - t0)))
                elif motion and motion[0] == "step":
                    _, t0, t1, d = motion
                    v = d * (smooth((i + speed / sub - t0) / (t1 - t0)) - smooth((i - t0) / (t1 - t0))) * sub
                yaw += dyaw
                a = math.radians(yaw)
                fwd = Vector((math.sin(a), -math.cos(a), 0))
                pos += fwd * (v / sub)
                rots, offs = ma.pose_at(name, i if not ma.ANIMS[name]["loop"] else tick)
                if fade and i < fade:
                    rots = mix(snap.get("rots", {}), rots, smooth(i / fade))
                    offs = mix(snap.get("offs", {}), offs, smooth(i / fade))
                cur = {"rots": rots, "offs": offs}
                rots = dict(rots)
                for sd, sg in (("r", 1.0), ("l", -1.0)):
                    raise_ = smooth((-rots.get("arm_" + sd, (0, 0, 0))[0] - 1.1) / 1.3)
                    if raise_ > 0:
                        sh = list(rots.get("shoulder_" + sd, (0, 0, 0)))
                        sh[2] += sg * 0.32 * raise_
                        rots["shoulder_" + sd] = tuple(sh)
                r = list(rots.get("chest", (0, 0, 0)))
                r[0] -= math.sin(tick * 0.06) * 0.02
                rots["chest"] = tuple(r)
                want_c = cigar
                if name == "phase2":
                    want_c = "mouth" if i < 30 else "hand" if i < RELEASE else "none"
                if want_c != cigar:
                    cigar = want_c
                    show(body, drawn, cigar)
                twist = sum(rots.get(b, (0, 0, 0))[1] for b in ("pelvis", "torso", "chest"))
                turn = math.radians(dyaw) * sub - (twist - prev_twist) * sub
                prev_twist = twist
                cloth.step(dt, v, turn, rots)
                cloth.apply(rots)
                pose(rig, rots, offs)
                rig.location = pos
                rig.rotation_euler = (0, 0, math.radians(yaw))
                bpy.context.view_layer.update()
                # ---- the heat: the blade roars while he gathers a fire attack
                target_heat = 1.0
                if name == "lava_bite" and 2 <= i <= 14:
                    target_heat = 1.8
                elif name == "flame_tide" and 5 <= i <= 17:
                    target_heat = 2.1
                elif name == "inferno" and 6 <= i <= 16:
                    target_heat = 1.5
                if name == "phase2":
                    target_heat = 1.3 + 0.5 * smooth((i - 4) / 30) + (1.2 if 52 <= i <= 70 else 0.0)
                elif after2:
                    target_heat = max(target_heat, 1.0) * 1.45
                heat += (target_heat - heat) * (1.0 - 0.8 ** (1.0 / sub))
                # how much he burns all over (the second phase): the eruption, then for good
                if name == "phase2":
                    want_b = 2.2 * smooth((i - 51) / 4) if i < 70 else 2.2 - 0.8 * smooth((i - 70) / 12)
                else:
                    want_b = 1.4 if after2 else 0.0
                burn += (want_b - burn) * (1.0 - 0.75 ** (1.0 / sub))
                # ---- the blade's points now
                for p in pools.values():
                    p.reset()
                embers.reset()
                M = rig.matrix_world @ rig.pose.bones["sabre"].matrix @ sab.matrix_local.inverted()
                blade = [(M @ m, M @ b, M @ e) for m, b, e in blade_rest]
                vel = [(blade[k][0] - prev_blade[k][0]) * sub if prev_blade else Vector() for k in range(len(blade))]
                body_v = fwd * v
                prev_blade = blade
                ign = 0.0 if ignite_at is None else smooth((tick - ignite_at) / 7.0)
                if drawn:
                    for k, (m, bk, ed) in enumerate(blade):
                        if ign * (K + 1) < k:
                            continue
                        vk = vel[k] - body_v
                        lean = Vector((math.sin(tick * 0.7 + k * 1.9), math.cos(tick * 0.6 + k * 2.7), 0)) * 0.3
                        d = Vector((0, 0, 1.0)) + lean - vk * 2.0
                        L = 0.34 * flicker(tick, k) * heat * (1.0 + min(1.5, vk.length) * 0.3) * (0.75 + 0.25 * k / K)
                        w = heat ** 0.5
                        pools["out"].put(m, d, L * 1.45, 0.2 * w)
                        pools["mid"].put(m.lerp(bk, 0.3), d, L * 1.05, 0.14 * w)
                        pools["core"].put(m.lerp(ed, 0.4), d, L * 0.6, 0.075 * w)
                    # embers shed by the blade
                    if fi % sub == 0 and RNG.random() < 0.5 * heat:
                        k = RNG.randrange(len(blade))
                        sparks.append([blade[k][0].copy(), vel[k] * 0.2 / sub + Vector((RNG.uniform(-0.01, 0.01), RNG.uniform(-0.01, 0.01), 0.03)) , 0.0, 18.0])
                # ---- the streak of fire behind a fast blade: flames laid along the arc it just swept, trailing,
                # shorter as they age
                hist.append(([blade[k][0].copy() for k in range(7, len(blade), 2)], [(vel[k] - body_v) for k in range(7, len(blade), 2)]))
                hist = hist[-(4 * sub):]
                if drawn:
                    for j, (pts, vs) in enumerate(hist[:-1]):
                        age = (len(hist) - 1 - j) / len(hist)
                        for q, (pt, vv) in enumerate(zip(pts, vs)):
                            sp = vv.length
                            if sp < 0.5:
                                continue
                            d = -vv + Vector((0, 0, 0.3))
                            L = min(0.9, 0.25 + sp * 0.35) * (1.0 - age)
                            pools["core" if age < 0.25 else "mid" if age < 0.6 else "out"].put(pt, d, L, 0.17 * (1.0 - 0.5 * age))
                # ---- the attacks' fire on the ground
                hit = HITS.get(name)
                if hit is not None and i - speed / sub < hit <= i + 1e-6:
                    tip = blade[-1][0]
                    for _ in range(26):
                        sparks.append([tip.copy(), Vector((RNG.uniform(-1, 1), RNG.uniform(-1, 1), RNG.uniform(0.2, 1.2))) * 0.12, 0.0, 16.0])
                if name == "lava_bite" and 12 <= i <= 17 and fi % sub == 0:
                    fires.append([pos.copy() - fwd * 0.4, tick, 26.0, 1.1, 5, 0.5])
                if name == "flame_tide" and i == 16 and fi % sub == 0:
                    for g in range(10):
                        fires.append([pos + fwd * (1.8 + g * 0.95), tick + g * 1.1, 20.0, 2.4 - g * 0.08, 8, 0.55])
                if name == "inferno" and 9 <= i <= 15 and fi % sub == 0:
                    rr = 1.6 + (i - 9) * 0.55
                    for g in range(20):
                        an = 2 * math.pi * g / 20 + i * 0.2
                        fires.append([pos + Vector((math.cos(an), math.sin(an), 0)) * rr, tick, 12.0, 1.6, 3, 0.3])
                if name == "phase2" and fi % sub == 0:
                    if 4 <= i <= 50:
                        # the fire gathering round him, rising
                        u = smooth((i - 4) / 40)
                        for g in range(3):
                            an = RNG.uniform(0, 2 * math.pi)
                            rr = RNG.uniform(1.3, 2.3)
                            fires.append([pos + Vector((math.cos(an), math.sin(an), 0)) * rr, tick, 10.0, 0.4 + 1.3 * u, 2, 0.2])
                    if i == RELEASE:
                        cg = rig.matrix_world @ rig.pose.bones["cigar_held"].head
                        left = Vector((-math.cos(math.radians(yaw)), -math.sin(math.radians(yaw)), 0))
                        land = pos + fwd * 1.9 + left * -0.5
                        flight = (cg.copy(), land, tick)
                    if i == LANDS and flight:
                        land = flight[1]
                        for _ in range(60):
                            sparks.append([land + Vector((0, 0, 0.1)), Vector((RNG.uniform(-1, 1), RNG.uniform(-1, 1), RNG.uniform(0.3, 1.5))) * 0.16, 0.0, 18.0])
                        fires.append([land, tick, 14.0, 2.6, 10, 0.5])
                        for g in range(16):
                            an = 2 * math.pi * g / 16
                            fires.append([land + Vector((math.cos(an), math.sin(an), 0)) * 0.9, tick + 1, 10.0, 1.1, 2, 0.15])
                        flight = None
                    if 52 <= i <= 58:
                        # the eruption: a ring of fire thrown out from his feet
                        rr = 1.2 + (i - 52) * 0.55
                        for g in range(18):
                            an = 2 * math.pi * g / 18 + i
                            fires.append([pos + Vector((math.cos(an), math.sin(an), 0)) * rr, tick, 12.0, 1.8, 2, 0.2])
                        for _ in range(10):
                            sparks.append([pos + Vector((RNG.uniform(-0.6, 0.6), RNG.uniform(-0.6, 0.6), RNG.uniform(0.5, 3.5))),
                                           Vector((RNG.uniform(-1, 1), RNG.uniform(-1, 1), RNG.uniform(0.5, 1.5))) * 0.12, 0.0, 20.0])
                if flight:
                    a0, a1, t0 = flight
                    u = min(1.0, (tick - t0) / (LANDS - RELEASE))
                    p = a0.lerp(a1, u) + Vector((0, 0, 0.9 * 4 * u * (1 - u)))
                    pools["core"].put(p, (0, 0, 1), 0.12, 0.07)
                    pools["mid"].put(p - (a1 - a0).normalized() * 0.05, (0, 0, 1), 0.2, 0.06)
                # the flames out of him
                if burn > 0.02:
                    for q, (bn, at) in enumerate(BODY_FLAMES):
                        pb = rig.pose.bones[bn]
                        pt = rig.matrix_world @ pb.head.lerp(pb.tail, at)
                        L = 0.62 * burn * flicker(tick, q * 3 + 1)
                        tl = Vector((math.sin(tick * 0.6 + q), math.cos(tick * 0.5 + q * 2), 3.0))
                        pools["out"].put(pt, tl, L * 1.3, 0.24 * min(1.6, burn))
                        pools["mid"].put(pt, tl, L, 0.16 * min(1.6, burn))
                        pools["core"].put(pt, tl, L * 0.55, 0.08 * min(1.6, burn))
                    if fi % sub == 0 and RNG.random() < 0.5 * burn:
                        bn, at = BODY_FLAMES[RNG.randrange(len(BODY_FLAMES))]
                        pb = rig.pose.bones[bn]
                        sparks.append([rig.matrix_world @ pb.head, Vector((RNG.uniform(-0.2, 0.2), RNG.uniform(-0.2, 0.2), 1.0)) * 0.05, 0.0, 22.0])
                keep = []
                for f in fires:
                    p0, t0, dur, peak, nfl, rad = f
                    u = (tick - t0) / dur
                    if u < 0:
                        keep.append(f)
                        continue
                    if u >= 1:
                        continue
                    h = peak * smooth(u / 0.22) * (1.0 - smooth((u - 0.45) / 0.55))
                    for g in range(nfl):
                        an = g * 2.4 + t0
                        off = Vector((math.cos(an), math.sin(an), 0)) * rad * (0.3 + 0.7 * ((g * 0.37) % 1))
                        hh = h * (0.6 + 0.6 * flicker(tick, g + t0)) * (0.7 + 0.3 * ((g * 0.61) % 1))
                        tl = Vector((math.sin(tick * 0.5 + g * 1.7), math.cos(tick * 0.45 + g * 2.1), 3.0))
                        pools["out"].put(p0 + off, tl, hh, 0.3)
                        pools["mid"].put(p0 + off * 0.85, tl, hh * 0.78, 0.2)
                        pools["core"].put(p0 + off * 0.7, tl, hh * 0.45, 0.11)
                    keep.append(f)
                fires = keep
                ks = []
                for s in sparks:
                    p, vv, age, life = s
                    age += 1.0 / sub
                    if age >= life:
                        continue
                    vv = vv * 0.97 ** (1.0 / sub) + Vector((0, 0, 0.004 / sub))
                    p = p + vv / sub
                    sz = 0.065 * (1.0 - age / life)
                    embers.put(p, vv if vv.length > 1e-4 else (0, 0, 1), sz * 2.2, sz)
                    ks.append([p, vv, age, life])
                sparks = ks
                for p in pools.values():
                    p.finish()
                embers.finish()
                # ---- the cigar's smoke
                if fi % (2 * sub) == 0 and cigar != "none":
                    tip = rig.matrix_world @ rig.pose.bones["cigar" if cigar == "mouth" else "cigar_held"].tail
                    free = [o for o in puffs if all(o is not s[0] for s in smoke)]
                    if free:
                        smoke.append([free[0], tip.copy(), 0.0])
                ksm = []
                for s in smoke:
                    ob, p, age = s
                    age += 1.0 / sub
                    p += Vector((0.006 * math.sin(age * 0.4 + frame * 0.01), 0.004, 0.028)) / sub
                    if age < 26.0:
                        r = (0.014 + 0.024 * (age / 26.0) ** 0.7) * (1.0 - smooth((age - 15.6) / 10.4))
                        ob.location, ob.scale, ob.hide_render = p, (r, r, r), False
                        ksm.append([ob, p, age])
                    else:
                        ob.hide_render = True
                smoke = ksm
                # ---- the camera
                goal_off = cam_off if name != "phase2" else cam_off + 25.0 * smooth((i - 20) / 30) - 40.0 * smooth((i - 52) / 25)
                cam_yaw += ((yaw + goal_off) - cam_yaw) * (1.0 - 0.95 ** (1.0 / sub))
                cam_pos += (pos - cam_pos) * (1.0 - 0.88 ** (1.0 / sub))
                pv.look(cam, cam_yaw, (cam_pos.x, cam_pos.y, 2.1), 18.0, pitch=9.0, scale=8.2)
                if not ONLY or frame in ONLY:
                    pv.shot(os.path.join(out, "f%04d.png" % frame))
                frame += 1
                tick += 1.0 / sub
            if name == "phase2":
                after2 = True
    print("frames", frame)


if __name__ == "__main__":
    blend, out = sys.argv[1], sys.argv[2]
    fps = int(sys.argv[3]) if len(sys.argv) > 3 else 60
    passes = sys.argv[4] if len(sys.argv) > 4 else "both"
    run(blend, out, fps, passes)
