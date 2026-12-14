"""
v2.26.0 - the Legion's clips authored for the mod (Alexandre 12/12): "the run is ridiculous", "the sword arm is bad
when it strikes", "the sword is not held right", "the block does nothing visible", the Briseur's sword too small, the
Cavalier's lance thrusts, the Titan's other blows, the Tusker's bite. Each function takes the mod's copy of a GLB
(the importer copies the delivery first) and writes its clips; the delivered files are never changed.

Model space: +X the creature's left, +Y up, +Z ahead. Angles in degrees.
"""
import numpy as np

import anim_author as A
from anim_author import euler, unit, rot, between

# ------------------------------------------------------------------ shared

SIN10, COS10 = np.sin(np.radians(10)), np.cos(np.radians(10))
# a one-handed sword in a closed fist: the blade leaves the thumb side, 100 deg from the forearm, edges in line with
# the knuckles (Legionnaire). In the epee bone, +Y is the blade (pommel -0.13, tip +1.13), +Z its width.
GRIP_B = unit([0, -SIN10, -COS10])
GRIP_Z = unit(np.array([0, 1, 0]) - GRIP_B * np.dot(GRIP_B, [0, 1, 0]))
GRIP = np.column_stack([np.cross(GRIP_B, GRIP_Z), GRIP_B, GRIP_Z])


def keys_loop(poses, period, easing="smooth"):
    """Key poses evenly spread over a looping cycle; the first one closes it."""
    n = len(poses)
    ks = [(period * i / n, p, easing) for i, p in enumerate(poses)]
    ks.append((period, poses[0], easing))
    return ks


def foot_path(phase, stance=0.34, ahead=0.30, behind=0.36, ankle=0.152, k=1.0):
    """Ankle (z, y) relative to the hip's ground point over a run cycle: planted from touch-down (phase 0) to toe-off,
    the heel lifting at the end; then the heel kicks up behind, the knee drives forward, the shin reaches out."""
    if phase < stance:
        f = phase / stance
        z = ahead + (-behind - ahead) * f
        y = ankle + max(0.0, f - 0.7) / 0.3 * 0.09 * k
        return z, y
    f = (phase - stance) / (1 - stance)
    pts = [(-behind, ankle + 0.09 * k), (-0.30 * k, ankle + 0.29 * k), (-0.02 * k, ankle + 0.37 * k), (0.30 * k, ankle + 0.21 * k),
           (ahead + 0.05 * k, ankle + 0.07 * k), (ahead, ankle)]
    seg = f * (len(pts) - 1)
    k = min(int(seg), len(pts) - 2)
    u = seg - k
    p0 = pts[max(k - 1, 0)]
    p1, p2 = pts[k], pts[k + 1]
    p3 = pts[min(k + 2, len(pts) - 1)]
    # Catmull-Rom through the control points
    out = []
    for c in range(2):
        a0, a1, a2, a3 = p0[c], p1[c], p2[c], p3[c]
        out.append(0.5 * ((2 * a1) + (-a0 + a2) * u + (2 * a0 - 5 * a1 + 4 * a2 - a3) * u * u + (-a0 + 3 * a1 - 3 * a2 + a3) * u ** 3))
    return out[0], out[1]


def toe_angle(phase, stance=0.34):
    """The foot's pitch (+ toes down): flat on the ground, pushing off at toe-off, toes up before the touch-down."""
    if phase < stance:
        f = phase / stance
        return 0.0 if f < 0.65 else (f - 0.65) / 0.35 * 26.0
    f = (phase - stance) / (1 - stance)
    if f < 0.35:
        return 26.0 - f / 0.35 * 16.0
    if f < 0.8:
        return 10.0 - (f - 0.35) / 0.45 * 22.0
    return -12.0 + (f - 0.8) / 0.2 * 12.0


# ------------------------------------------------------------------ Legionnaire de ligne

def legionnaire(path):
    r = A.Rig(path)
    # the grip: every clip, the blade out of the fist (it went on from the fingers, like a dagger held at its tip)
    A.set_channel_constant(r, "epee", "rotation", A.m2q(GRIP))
    base = r.local("garde", 0.0)
    W0 = r.world(base)
    ecu_local = A.q2m(base[r.idx("ecu")][1])
    ecu0 = W0[r.idx("ecu")][:3, :3]
    botD0 = W0[r.idx("botte.D")][:3, :3]
    botG0 = W0[r.idx("botte.G")][:3, :3]
    hipD = W0[r.idx("cuisse.D")][:3, 3]
    hipG = W0[r.idx("cuisse.G")][:3, 3]

    def sword(p, wrist, blade, pole=(-0.6, -0.5, -0.4)):
        E = r.ik(p, "bras.D", "avantbras.D", "main.D", wrist, pole)
        fore = unit(np.asarray(wrist) - E)
        Rb = A.frame(unit(blade), fore)
        r.set_world_rot(p, "main.D", Rb @ GRIP.T)

    def shield(p, wrist, turn=np.eye(3), pole=(0.7, -0.5, -0.3)):
        r.ik(p, "bras.G", "avantbras.G", "main.G", wrist, pole)
        r.set_world_rot(p, "main.G", turn @ ecu0 @ ecu_local.T)

    def legs(p, phase_d, phase_g, drop):
        for side, ph, hip, bot0, sx in (("D", phase_d, hipD, botD0, -1), ("G", phase_g, hipG, botG0, 1)):
            z, y = foot_path(ph)
            hz = r.pos(p, "cuisse." + side)[2]
            target = np.array([hip[0] + sx * 0.02, y, hz + z])
            r.ik(p, "cuisse." + side, "jambe." + side, "botte." + side, target, (sx * 0.15, 0.0, 1.0))
            r.set_world_rot(p, "botte." + side, rot((1, 0, 0), toe_angle(ph)) @ bot0)

    # ---- the guard and the walk keep their delivered motion; only the sword is aimed ahead (not up across the face)
    def reaim(clip, blade):
        d = r.duration(clip)
        ks = []
        for t in np.arange(0.0, d + 1e-6, 1.0 / 15):
            p = r.local(clip, float(min(t, d)))
            w = r.world(p)
            wrist, elbow = w[r.idx("main.D")][:3, 3], w[r.idx("avantbras.D")][:3, 3]
            r.set_world_rot(p, "main.D", A.frame(unit(blade), unit(wrist - elbow)) @ GRIP.T)
            ks.append((float(min(t, d)), p, "lin"))
        A.write_clip(r, clip, ks, d)

    reaim("garde", (-0.10, 0.42, 0.90))
    reaim("marche", (-0.10, 0.50, 0.86))
    base = r.local("garde", 0.0)

    # ---- the run: 0.62 s a cycle, 2 blocks a cycle (3.2 blocks/s), the body leaning in, the shield carried before the
    # chest, the sword up and ready at the hip; the feet planted (no sliding), the pelvis bobbing twice a cycle
    period = 0.62
    poses = []
    n = 12
    for i in range(n):
        ph = i / n
        p = A.copy(base)
        s = np.sin(2 * np.pi * ph)
        bob = 0.035 * np.cos(4 * np.pi * (ph - 0.17))
        r.move(p, "bassin", (0, -0.07 + bob, 0.0))
        r.turn(p, "bassin", euler(x=6, y=7 * s))
        r.turn(p, "torse", euler(x=12, y=-11 * s))
        r.turn(p, "cou", euler(x=-12, y=4 * s))
        legs(p, ph, (ph + 0.5) % 1.0, 0.0)
        # the tabard's flaps follow the thighs a little
        sh = r.pos(p, "bras.D")
        sword(p, sh + np.array([-0.10, -0.50, 0.20 + 0.06 * s]), (-0.08, 0.80, 0.58), pole=(-0.5, -0.6, -0.6))
        shg = r.pos(p, "bras.G")
        shield(p, shg + np.array([-0.12, -0.36, 0.34 - 0.03 * s]), euler(y=-8, x=-4))
        poses.append(p)
    A.write_clip(r, "course", keys_loop(poses, period, "lin"), period)

    # ---- the fighting poses: the feet stay where they stand (legs solved onto the guard's ankles)
    ankD, ankG = W0[r.idx("botte.D")][:3, 3].copy(), W0[r.idx("botte.G")][:3, 3].copy()

    def plant(p, d_shift=(0, 0, 0), g_shift=(0, 0, 0)):
        r.ik(p, "cuisse.D", "jambe.D", "botte.D", ankD + np.asarray(d_shift), (-0.15, 0, 1))
        r.set_world_rot(p, "botte.D", botD0)
        r.ik(p, "cuisse.G", "jambe.G", "botte.G", ankG + np.asarray(g_shift), (0.15, 0, 1))
        r.set_world_rot(p, "botte.G", botG0)

    def stance(pelvis=(0, 0, 0), lean=0.0, yaw=0.0, head=0.0, d_shift=(0, 0, 0), g_shift=(0, 0, 0)):
        p = A.copy(base)
        r.move(p, "bassin", pelvis)
        r.turn(p, "bassin", euler(y=yaw * 0.4))
        r.turn(p, "torse", euler(x=lean, y=yaw * 0.6))
        r.turn(p, "cou", euler(x=-lean * 0.6, y=-yaw * 0.7 + head))
        plant(p, d_shift, g_shift)
        return p

    shD0, shG0 = W0[r.idx("bras.D")][:3, 3], W0[r.idx("bras.G")][:3, 3]
    handG0 = W0[r.idx("main.G")][:3, 3]

    def guard():
        p = stance(pelvis=(0, -0.03, 0), lean=4)
        sword(p, r.pos(p, "bras.D") + np.array([-0.14, -0.56, 0.10]), (0.10, 0.64, 0.76))
        shield(p, r.pos(p, "bras.G") + np.array([0.04, -0.34, 0.26]))
        return p

    # ---- the cut: the sword drawn over the right shoulder, a diagonal blow down across the front (the hit at 0.62 s),
    # through to the left hip, back on guard; the hips and shoulders turn into it, the body drops into a short lunge
    g = guard()
    wind = stance(pelvis=(0.02, -0.05, -0.05), lean=-2, yaw=-28, head=12, d_shift=(0, 0, 0))
    sword(wind, r.pos(wind, "bras.D") + np.array([-0.10, 0.22, -0.16]), (-0.25, 0.45, -0.86), pole=(-0.7, 0.2, -0.6))
    shield(wind, r.pos(wind, "bras.G") + np.array([-0.06, -0.32, 0.32]), euler(y=-12))
    high = stance(pelvis=(0.02, -0.06, -0.04), lean=0, yaw=-22, head=10)
    sword(high, r.pos(high, "bras.D") + np.array([-0.06, 0.30, 0.02]), (0.05, 0.98, -0.20), pole=(-0.8, 0.3, -0.4))
    shield(high, r.pos(high, "bras.G") + np.array([-0.06, -0.32, 0.32]), euler(y=-12))
    over = stance(pelvis=(0.0, -0.08, 0.06), lean=10, yaw=0, head=0)
    sword(over, r.pos(over, "bras.D") + np.array([0.04, 0.10, 0.42]), (0.20, 0.55, 0.81), pole=(-0.8, 0.0, -0.3))
    shield(over, r.pos(over, "bras.G") + np.array([0.02, -0.36, 0.22]), euler(y=10))
    hit = stance(pelvis=(0.0, -0.11, 0.13), lean=18, yaw=26, head=-6)
    sword(hit, r.pos(hit, "bras.D") + np.array([0.30, -0.30, 0.42]), (0.55, -0.30, 0.78), pole=(-0.6, -0.5, -0.4))
    shield(hit, r.pos(hit, "bras.G") + np.array([0.08, -0.40, 0.06]), euler(y=24))
    through = stance(pelvis=(0.0, -0.11, 0.12), lean=20, yaw=34, head=-10)
    sword(through, r.pos(through, "bras.D") + np.array([0.44, -0.50, 0.24]), (0.70, -0.62, -0.20), pole=(-0.4, -0.7, -0.4))
    shield(through, r.pos(through, "bras.G") + np.array([0.10, -0.42, 0.02]), euler(y=30))
    A.write_clip(r, "taille", [(0.0, g, "smooth"), (0.30, wind, "smooth"), (0.44, high, "in"), (0.54, over, "lin"),
                               (0.62, hit, "out"), (0.76, through, "smooth"), (0.98, through, "smooth"), (1.40, g, "smooth")], 1.40)

    # ---- the block: the shield brought square across the front, chest to helmet, the body braced into it (the window
    # 0.31-0.76 s), the sword drawn back behind it, ready for the riposte
    blk = stance(pelvis=(0.0, -0.15, -0.02), lean=14, yaw=16, head=-10, g_shift=(0, 0, 0))
    sword(blk, r.pos(blk, "bras.D") + np.array([0.02, -0.42, -0.06]), (0.05, 0.55, 0.83), pole=(-0.7, -0.4, -0.5))
    shield(blk, r.pos(blk, "bras.G") + np.array([-0.24, -0.01, 0.46]), euler(x=-10, y=-30), pole=(0.8, -0.3, -0.2))
    blk2 = A.copy(blk)
    r.move(blk2, "bassin", (0, -0.015, -0.03))
    plant(blk2)
    sword(blk2, r.pos(blk2, "bras.D") + np.array([0.02, -0.42, -0.08]), (0.05, 0.55, 0.83), pole=(-0.7, -0.4, -0.5))
    shield(blk2, r.pos(blk2, "bras.G") + np.array([-0.24, -0.03, 0.43]), euler(x=-12, y=-30), pole=(0.8, -0.3, -0.2))
    A.write_clip(r, "blocage", [(0.0, g, "out"), (0.22, blk, "smooth"), (0.45, blk2, "smooth"), (0.76, blk, "smooth"),
                                (0.95, blk, "smooth"), (1.30, g, "smooth")], 1.30)

    # ---- the riposte: from behind the shield, the shield swept aside and a straight thrust at chest height (0.44 s)
    draw = stance(pelvis=(0.0, -0.10, -0.06), lean=6, yaw=-16, head=8)
    sword(draw, r.pos(draw, "bras.D") + np.array([-0.06, -0.40, -0.14]), (0.02, 0.10, 0.99), pole=(-0.6, -0.5, -0.6))
    shield(draw, r.pos(draw, "bras.G") + np.array([-0.22, -0.16, 0.40]), euler(x=-6, y=-28), pole=(0.8, -0.3, -0.2))
    lunge = stance(pelvis=(0.0, -0.13, 0.16), lean=14, yaw=22, head=-10)
    sword(lunge, r.pos(lunge, "bras.D") + np.array([0.16, -0.22, 0.56]), (0.08, 0.02, 1.0), pole=(-0.6, -0.6, -0.4))
    shield(lunge, r.pos(lunge, "bras.G") + np.array([0.18, -0.38, 0.06]), euler(y=36))
    A.write_clip(r, "riposte", [(0.0, blk, "smooth"), (0.22, draw, "in"), (0.44, lunge, "out"), (0.62, lunge, "smooth"),
                                (1.10, g, "smooth")], 1.10)
    A.save(r)
    return r


# ------------------------------------------------------------------ Briseur ecarlate

def scale_mesh(r, mesh_names, bone, axis_scale, side_scale, origin):
    """Grows weapon meshes in the bone's space: along -Y from 'origin' (the blade from the guard) and across it."""
    j, bin_ = r.j, r.bin
    skin = j["skins"][0]
    ibm = gp_acc(j, bin_, skin["inverseBindMatrices"]).reshape(-1, 4, 4).transpose(0, 2, 1)
    M = ibm[skin["joints"].index(r.idx(bone))]
    Mi = np.linalg.inv(M)
    for nd in j["nodes"]:
        if nd.get("name") not in mesh_names:
            continue
        for pr in j["meshes"][nd["mesh"]]["primitives"]:
            a = j["accessors"][pr["attributes"]["POSITION"]]
            bv = j["bufferViews"][a["bufferView"]]
            stride = bv.get("byteStride", 12)
            off = bv.get("byteOffset", 0) + a.get("byteOffset", 0)
            pts = np.array([np.frombuffer(bin_, "<f4", 3, off + i * stride) for i in range(a["count"])], float)
            loc = (M @ np.c_[pts, np.ones(len(pts))].T).T[:, :3]
            loc[:, 1] = origin + (loc[:, 1] - origin) * axis_scale
            loc[:, 0] *= side_scale
            loc[:, 2] *= side_scale
            new = (Mi @ np.c_[loc, np.ones(len(loc))].T).T[:, :3].astype(np.float32)
            for i in range(a["count"]):
                bin_[off + i * stride:off + i * stride + 12] = new[i].tobytes()
            a["min"] = [float(x) for x in new.min(0)]
            a["max"] = [float(x) for x in new.max(0)]


def gp_acc(j, bin_, i):
    import glb_preview as gp
    return gp.acc(j, bytes(bin_), i)


def briseur(path):
    r = A.Rig(path)
    # the great sword a third longer and broader (Alexandre: too small for the Breaker)
    scale_mesh(r, ["Épée · lame à filet écarlate"], "arme", 1.35, 1.2, -0.205)
    scale_mesh(r, ["Épée · garde"], "arme", 1.0, 1.15, -0.18)
    base = r.local("garde", 0.0)
    W0 = r.world(base)
    botD0, botG0 = W0[r.idx("botte.D")][:3, :3], W0[r.idx("botte.G")][:3, :3]
    ankD, ankG = W0[r.idx("botte.D")][:3, 3].copy(), W0[r.idx("botte.G")][:3, 3].copy()
    hipD, hipG = W0[r.idx("cuisse.D")][:3, 3], W0[r.idx("cuisse.G")][:3, 3]
    grip_gap = float(np.linalg.norm(base[r.idx("prise.G")][0]))

    def place(p, bone, P):
        i = r.idx(bone)
        Wp = r.world(p)[r.parent[i]]
        p[i][0] = (np.linalg.inv(Wp) @ np.append(np.asarray(P, float), 1.0))[:3]

    def wield(p, P, blade, edge, poleD=(-0.8, -0.6, -0.2), poleG=(0.8, -0.6, -0.2), left=True, leftAt=None):
        """The great sword's guard at P, its blade along 'blade', its edge toward 'edge'; both hands on the grip."""
        d = unit(blade)
        Ya = -d
        Za = unit(np.asarray(edge, float) - Ya * np.dot(edge, Ya))
        Ra = np.column_stack([np.cross(Ya, Za), Ya, Za])
        r.set_world_rot(p, "arme", Ra)
        place(p, "arme", P)
        r.ik(p, "bras.D", "avantbras.D", "main.D", P, poleD)
        r.set_world_rot(p, "main.D", Ra)
        if left:
            L = np.asarray(P, float) + grip_gap * Ya
            r.ik(p, "bras.G", "avantbras.G", "main.G", L, poleG)
            r.set_world_rot(p, "main.G", Ra)
        elif leftAt is not None:
            r.ik(p, "bras.G", "avantbras.G", "main.G", leftAt, poleG)

    def plant(p):
        r.ik(p, "cuisse.D", "jambe.D", "botte.D", ankD, (-0.2, 0, 1))
        r.set_world_rot(p, "botte.D", botD0)
        r.ik(p, "cuisse.G", "jambe.G", "botte.G", ankG, (0.2, 0, 1))
        r.set_world_rot(p, "botte.G", botG0)

    def stance(src=None, pelvis=(0, 0, 0), lean=0.0, yaw=0.0, head=0.0):
        p = A.copy(src if src is not None else base)
        r.move(p, "bassin", pelvis)
        r.turn(p, "bassin", euler(y=yaw * 0.4))
        r.turn(p, "torse", euler(x=lean, y=yaw * 0.6))
        r.turn(p, "cou", euler(x=-lean * 0.6, y=-yaw * 0.7 + head))
        plant(p)
        return p

    # ---- the guard: the plough - the guard at the waist ahead, the long grip down to the left hand by the hip, the
    # point toward the foe's face, the edge up; the delivered breathing kept
    G_P, G_D, G_E = np.array([-0.06, 1.20, 0.80]), (0.04, 0.48, 0.88), (0, 1, 0)

    def guard_from(clip, t, extra=None):
        p = r.local(clip, t)
        p = stance(p, pelvis=(0, -0.04, 0), lean=4)
        wield(p, G_P + (extra if extra is not None else 0), G_D, G_E)
        return p

    d = r.duration("garde")
    A.write_clip(r, "garde", [(float(t), guard_from("garde", float(t), np.array([0, 0.012 * np.sin(t / d * 2 * np.pi), 0])), "smooth")
                              for t in np.linspace(0, d, 8)], d)
    g = guard_from("garde", 0.0)

    # ---- the walk: the delivered legs and body, the sword held in the plough, rocking with the steps
    d = r.duration("marche")
    ks = []
    for t in np.linspace(0, d, 13):
        p = r.local("marche", float(t))
        sw = np.sin(t / d * 2 * np.pi)
        wield(p, np.array([-0.06 + 0.03 * sw, 1.20 + 0.02 * np.cos(t / d * 4 * np.pi), 0.80]), G_D, G_E)
        ks.append((float(t), p, "lin"))
    A.write_clip(r, "marche", ks, d)

    # ---- the run: the sword at port arms across the chest (point up by the left shoulder), the body pitched forward,
    # the heavy stride planted (0.72 s a cycle, 2.2 blocks)
    period = 0.72
    poses = []
    for i in range(12):
        ph = i / 12
        p = A.copy(base)
        s = np.sin(2 * np.pi * ph)
        bob = 0.04 * np.cos(4 * np.pi * (ph - 0.17))
        r.move(p, "bassin", (0, -0.09 + bob, 0.0))
        r.turn(p, "bassin", euler(x=6, y=6 * s))
        r.turn(p, "torse", euler(x=13, y=-8 * s))
        r.turn(p, "cou", euler(x=-13, y=3 * s))
        for side, phs, hip, bot0, sx in (("D", ph, hipD, botD0, -1), ("G", (ph + 0.5) % 1.0, hipG, botG0, 1)):
            z, y = foot_path(phs, ahead=0.37, behind=0.40, ankle=float(ankD[1]), k=1.22)
            hz = r.pos(p, "cuisse." + side)[2]
            r.ik(p, "cuisse." + side, "jambe." + side, "botte." + side, np.array([hip[0] + sx * 0.03, y, hz + z]), (sx * 0.15, 0, 1))
            r.set_world_rot(p, "botte." + side, rot((1, 0, 0), toe_angle(phs)) @ bot0)
        tor = r.pos(p, "torse")
        wield(p, tor + np.array([0.12, 0.20, 0.52 + 0.02 * s]), (0.50, 0.82, -0.26), (0.2, 0.1, 1.0))
        poses.append(p)
    A.write_clip(r, "course", keys_loop(poses, period, "lin"), period)

    # ---- the short cut: up behind the right shoulder, a diagonal blow down across the front (hit 0.70 s), through
    wind = stance(pelvis=(0, -0.05, -0.05), lean=-2, yaw=-30, head=14)
    wield(wind, r.pos(wind, "torse") + np.array([-0.40, 0.50, 0.10]), (-0.30, 0.72, -0.62), (-0.2, 0.3, 1.0), poleD=(-0.8, 0.1, -0.5))
    over = stance(pelvis=(0, -0.08, 0.06), lean=8, yaw=-8, head=4)
    wield(over, r.pos(over, "torse") + np.array([-0.18, 0.62, 0.42]), (0.05, 0.95, 0.30), (0.3, -0.3, 1.0), poleD=(-0.9, 0.0, -0.3))
    hit = stance(pelvis=(0, -0.14, 0.14), lean=20, yaw=24, head=-8)
    wield(hit, r.pos(hit, "torse") + np.array([0.12, -0.02, 0.78]), (0.45, -0.22, 0.86), (0.8, -0.5, -0.2))
    thr = stance(pelvis=(0, -0.15, 0.12), lean=22, yaw=34, head=-10)
    wield(thr, r.pos(thr, "torse") + np.array([0.34, -0.20, 0.52]), (0.80, -0.55, -0.15), (0.4, -0.8, 0.3))
    A.write_clip(r, "taille_courte", [(0.0, g, "smooth"), (0.40, wind, "in"), (0.58, over, "lin"), (0.70, hit, "out"),
                                      (0.86, thr, "smooth"), (1.05, thr, "smooth"), (1.50, g, "smooth")], 1.50)

    # ---- the charged blow: the sword raised slowly high over the head, point behind (charging, about a second), then
    # brought straight down ahead with the whole body (hit 1.38 s), held on the ground, back up
    up1 = stance(pelvis=(0, -0.02, -0.06), lean=-6, yaw=-6, head=8)
    wield(up1, r.pos(up1, "torse") + np.array([-0.05, 0.95, 0.12]), (0.0, 0.70, -0.71), (0, 0.7, 0.7), poleD=(-0.9, 0.2, -0.2), poleG=(0.9, 0.2, -0.2))
    up2 = stance(pelvis=(0, -0.04, -0.08), lean=-10, yaw=-4, head=10)
    wield(up2, r.pos(up2, "torse") + np.array([-0.04, 1.00, 0.02]), (0.0, 0.40, -0.92), (0, 0.9, 0.4), poleD=(-0.9, 0.2, -0.2), poleG=(0.9, 0.2, -0.2))
    mid = stance(pelvis=(0, -0.10, 0.06), lean=10, yaw=0)
    wield(mid, r.pos(mid, "torse") + np.array([-0.04, 0.75, 0.55]), (0.0, 0.98, 0.18), (0, -0.2, 1.0), poleD=(-0.9, 0.0, -0.2), poleG=(0.9, 0.0, -0.2))
    slam = stance(pelvis=(0, -0.22, 0.20), lean=30, yaw=0, head=-14)
    wield(slam, r.pos(slam, "torse") + np.array([-0.03, -0.20, 0.82]), (0.0, -0.50, 0.87), (0, -0.87, -0.5))
    A.write_clip(r, "frappe_chargee", [(0.0, g, "smooth"), (0.55, up1, "smooth"), (1.10, up2, "in"), (1.27, mid, "lin"),
                                       (1.38, slam, "out"), (1.85, slam, "smooth"), (2.73, g, "smooth")], 2.73)

    # ---- the double cut, the whirl, the hurt and the fall keep their delivered motion, faded in from the new guard and
    # back to it (no jump of the sword between two clips)
    for clip, fin, fout in (("double_frappe", 0.30, 0.40), ("tourbillon_360", 0.30, 0.40), ("impact", 0.15, 0.25), ("chute", 0.25, 0.0)):
        d = r.duration(clip)
        ks = []
        for t in np.arange(0.0, d + 1e-6, 1.0 / 20):
            t = float(min(t, d))
            p = r.local(clip, t)
            w = 1.0
            if t < fin:
                w = t / fin
            elif fout and t > d - fout:
                w = (d - t) / fout
            if w < 1.0:
                f = w * w * (3 - 2 * w)
                p = [[a[0] + (b[0] - a[0]) * f, A.qnorm(A.gp.slerp(a[1], b[1], f)), a[2] + (b[2] - a[2]) * f] for a, b in zip(g, p)]
            ks.append((t, p, "lin"))
        A.write_clip(r, clip, ks, d)
    A.save(r)
    return r


# ------------------------------------------------------------------ Cavalier de bronze

def cavalier(path):
    r = A.Rig(path)
    base = r.local("Veille", 0.0)
    W0 = r.world(base)
    lance_local = A.q2m(base[r.idx("cavalier.lance")][1])
    up_ref = W0[r.idx("cavalier.bassin")][:3, :3]

    # ---- a rider sits the gaits: the horse's pitch and roll mostly taken in the hips (Alexandre: the torso swayed far
    # too much at the walk, trot and gallop); his own sway halved
    for clip in ("Pas", "Trot", "Galop"):
        d = r.duration(clip)
        mean = r.local(clip, 0.0)
        ks = []
        for t in np.arange(0.0, d + 1e-6, 1.0 / 30):
            t = float(min(t, d))
            p = r.local(clip, t)
            Wb = r.wrot(p, "cavalier.bassin")
            target = A.q2m(A.gp.slerp(A.m2q(Wb), A.m2q(up_ref), 0.65))
            r.set_world_rot(p, "cavalier.bassin", target)
            for b in ("cavalier.torse", "cavalier.casque"):
                i = r.idx(b)
                p[i][1] = A.qnorm(A.gp.slerp(p[i][1], base[i][1], 0.5))
            ks.append((t, p, "lin"))
        A.write_clip(r, clip, ks, d)

    def lance(p, hand_off, direction, yaw=0.0, lean=0.0):
        r.turn(p, "cavalier.torse", euler(x=lean, y=yaw))
        tor = r.pos(p, "cavalier.torse")
        r.ik(p, "cavalier.bras.D", "cavalier.avantbras.D", "cavalier.main.D", tor + np.asarray(hand_off), (-0.8, -0.5, -0.3))
        R = A.frame(unit(direction), (0, 1, 0))
        # the lance's own roll kept: its +Y along the direction, the rest as at rest
        Rl0 = W0[r.idx("cavalier.lance")][:3, :3]
        R = between(Rl0[:, 1], unit(direction)) @ Rl0
        r.set_world_rot(p, "cavalier.main.D", R @ lance_local.T)

    g = A.copy(base)
    # ---- the thrust: the lance drawn back along the right flank, then driven ahead and down at a foe on foot
    # (hit 0.62 s, the point about 3 blocks ahead of the horse's chest)
    back = A.copy(base)
    lance(back, (-0.30, -0.12, -0.36), (-0.10, -0.30, 0.95), yaw=-22, lean=-6)
    thrust = A.copy(base)
    lance(thrust, (-0.24, -0.02, 0.58), (-0.12, -0.36, 0.92), yaw=16, lean=16)
    A.write_clip(r, "coup_de_lance", [(0.0, g, "smooth"), (0.36, back, "in"), (0.62, thrust, "out"), (0.80, thrust, "smooth"),
                                      (1.30, g, "smooth")], 1.30)
    # ---- the two jabs: short, fast, the second a little higher (hits 0.42 and 0.86 s)
    jab1 = A.copy(base)
    lance(jab1, (-0.24, -0.04, 0.46), (-0.10, -0.30, 0.95), yaw=10, lean=10)
    mid = A.copy(base)
    lance(mid, (-0.30, -0.08, -0.20), (-0.10, -0.24, 0.96), yaw=-14, lean=0)
    jab2 = A.copy(base)
    lance(jab2, (-0.22, 0.04, 0.50), (-0.10, -0.18, 0.98), yaw=12, lean=12)
    A.write_clip(r, "estocades", [(0.0, g, "smooth"), (0.26, back, "in"), (0.42, jab1, "out"), (0.64, mid, "in"),
                                  (0.86, jab2, "out"), (1.00, jab2, "smooth"), (1.45, g, "smooth")], 1.45)
    # v2.27.0 - a longer run (three more strides) and a longer lance (Alexandre 13/12)
    loop_insert(r, "Charge", 2.0, 0.8, 3)
    scale_lance(r)
    A.save(r)
    return r


# ------------------------------------------------------------------ Titan de Korvath

def titan(path):
    r = A.Rig(path)
    base = r.local("garde", 0.0)
    W0 = r.world(base)
    piedD0, piedG0 = W0[r.idx("pied.D")][:3, :3], W0[r.idx("pied.G")][:3, :3]
    ankD, ankG = W0[r.idx("pied.D")][:3, 3].copy(), W0[r.idx("pied.G")][:3, 3].copy()
    handD0, handG0 = W0[r.idx("main.D")][:3, :3], W0[r.idx("main.G")][:3, :3]

    def plant(p, d=None, g=None):
        r.ik(p, "cuisse.D", "jambe.D", "pied.D", ankD if d is None else d, (-0.2, 0, 1))
        r.set_world_rot(p, "pied.D", piedD0)
        r.ik(p, "cuisse.G", "jambe.G", "pied.G", ankG if g is None else g, (0.2, 0, 1))
        r.set_world_rot(p, "pied.G", piedG0)

    def body(pelvis=(0, 0, 0), lean=0.0, yaw=0.0, neck=0.0, d=None, g=None, src=None):
        p = A.copy(src if src is not None else base)
        r.move(p, "bassin", pelvis)
        r.turn(p, "bassin", euler(x=lean * 0.35, y=yaw * 0.4))
        r.turn(p, "torse", euler(x=lean * 0.65, y=yaw * 0.6))
        r.turn(p, "nuque", euler(x=neck))
        plant(p, d, g)
        return p

    def fists(p, d_at=None, g_at=None, turn=np.eye(3)):
        if d_at is not None:
            r.ik(p, "bras.D", "avantbras.D", "main.D", d_at, (-0.8, -0.3, -0.5))
            r.set_world_rot(p, "main.D", turn @ handD0)
        if g_at is not None:
            r.ik(p, "bras.G", "avantbras.G", "main.G", g_at, (0.8, -0.3, -0.5))
            r.set_world_rot(p, "main.G", turn @ handG0)

    g = A.copy(base)
    # ---- the double blow: both fists raised together over the head, brought down on the ground ahead (hit 0.95 s)
    up = body(pelvis=(0, 0.05, -0.12), lean=-14, neck=-16)
    tor = r.pos(up, "torse")
    fists(up, tor + np.array([-0.30, 1.75, 0.20]), tor + np.array([0.30, 1.75, 0.20]), euler(x=180))
    fall = body(pelvis=(0, -0.25, 0.20), lean=22, neck=6)
    tor = r.pos(fall, "torse")
    fists(fall, tor + np.array([-0.32, 0.90, 1.05]), tor + np.array([0.32, 0.90, 1.05]), euler(x=110))
    slam = body(pelvis=(0, -0.62, 0.30), lean=52, neck=14, d=ankD + [0, 0, 0.10], g=ankG + [0, 0, 0.10])
    fists(slam, np.array([-0.42, 0.30, 1.70]), np.array([0.42, 0.30, 1.70]), euler(x=80))
    A.write_clip(r, "double_frappe", [(0.0, g, "smooth"), (0.58, up, "in"), (0.82, fall, "lin"), (0.95, slam, "out"),
                                      (1.50, slam, "smooth"), (2.30, g, "smooth")], 2.30)

    # ---- the kick: the weight onto the left leg, the right knee drawn up, the heel driven straight ahead (hit 0.62 s)
    hipD = W0[r.idx("cuisse.D")][:3, 3]
    chamber = body(pelvis=(0.14, -0.04, -0.06), lean=-6, neck=4, d=np.array([-0.42, 1.05, 0.55]))
    r.set_world_rot(chamber, "pied.D", rot((1, 0, 0), -25) @ piedD0)
    fists(chamber, W0[r.idx("main.D")][:3, 3] + [0.05, 0.25, 0.30], W0[r.idx("main.G")][:3, 3] + [-0.05, 0.25, 0.30])
    kick = body(pelvis=(0.16, -0.02, -0.16), lean=-14, neck=8, d=np.array([-0.38, 1.25, 1.42]))
    r.set_world_rot(kick, "pied.D", rot((1, 0, 0), -70) @ piedD0)
    fists(kick, W0[r.idx("main.D")][:3, 3] + [0.0, 0.35, 0.10], W0[r.idx("main.G")][:3, 3] + [0.0, 0.35, 0.40])
    A.write_clip(r, "coup_de_pied", [(0.0, g, "smooth"), (0.36, chamber, "in"), (0.62, kick, "out"), (0.78, kick, "smooth"),
                                     (0.95, chamber, "smooth"), (1.40, g, "smooth")], 1.40)

    # ---- the headbutt: drawn up and back, then the horned head thrown down and ahead with the whole body (hit 0.58 s)
    rear = body(pelvis=(0, 0.04, -0.14), lean=-16, neck=-20)
    fists(rear, W0[r.idx("main.D")][:3, 3] + [-0.20, 0.30, -0.10], W0[r.idx("main.G")][:3, 3] + [0.20, 0.30, -0.10])
    butt = body(pelvis=(0, -0.20, 0.32), lean=34, neck=30, d=ankD + [0, 0, 0.05])
    fists(butt, W0[r.idx("main.D")][:3, 3] + [0.15, 0.15, 0.55], W0[r.idx("main.G")][:3, 3] + [-0.15, 0.15, 0.55])
    A.write_clip(r, "coup_de_tete", [(0.0, g, "smooth"), (0.34, rear, "in"), (0.58, butt, "out"), (0.76, butt, "smooth"),
                                     (1.30, g, "smooth")], 1.30)

    # ---- the fire breath: a deep breath, head back; the jaw opens and the fire pours out ahead, the head sweeping
    # left to right (0.75 to 1.95 s); the jaw shuts
    inhale = body(pelvis=(0, 0.04, -0.10), lean=-12, neck=-22)
    fists(inhale, W0[r.idx("main.D")][:3, 3] + [-0.15, 0.10, -0.15], W0[r.idx("main.G")][:3, 3] + [0.15, 0.10, -0.15])

    def breathe(yaw):
        p = body(pelvis=(0, -0.08, 0.10), lean=14, neck=10, yaw=yaw * 0.3)
        r.turn(p, "nuque", euler(y=yaw * 0.7))
        r.turn(p, "machoire", euler(x=30))
        fists(p, W0[r.idx("main.D")][:3, 3] + [-0.10, 0.05, 0.20], W0[r.idx("main.G")][:3, 3] + [0.10, 0.05, 0.20])
        return p

    A.write_clip(r, "souffle_feu", [(0.0, g, "smooth"), (0.48, inhale, "in"), (0.75, breathe(-22), "smooth"), (1.35, breathe(0), "smooth"),
                                    (1.95, breathe(22), "smooth"), (2.20, body(neck=4), "smooth"), (2.60, g, "smooth")], 2.60)
    A.save(r)
    return r


# ------------------------------------------------------------------ Tusker (its GLB looks along +X: pitch is about Z)

def tusker(path):
    r = A.Rig(path)
    base = r.local("tusker.repos", 0.0)

    def head(neck=0.0, hd=0.0, jaw=0.0, chest=0.0, yaw=0.0):
        p = A.copy(base)
        r.turn(p, "chest", rot((0, 0, 1), chest))
        r.turn(p, "neck", rot((0, 0, 1), neck) @ rot((0, 1, 0), yaw))
        r.turn(p, "head", rot((0, 0, 1), hd))
        r.turn(p, "jaw", rot((0, 0, 1), jaw))
        return p

    g = A.copy(base)
    # ---- the bite: the head drawn up, the jaws wide; the neck thrown down and ahead, the jaws snapping shut (hit 0.45 s),
    # then the tusks tossed up
    cock = head(neck=14, hd=10, jaw=-28, chest=3)
    snap = head(neck=-20, hd=-14, jaw=-4, chest=-3)
    toss = head(neck=-6, hd=18, jaw=-6, chest=0)
    A.write_clip(r, "tusker.morsure", [(0.0, g, "smooth"), (0.28, cock, "in"), (0.45, snap, "out"), (0.60, toss, "smooth"),
                                       (1.00, g, "smooth")], 1.00)
    # ---- the gore to the side: the head swung low to one side and the tusks raked across (hit 0.50 s)
    low = head(neck=-10, hd=-6, jaw=-10, yaw=-24)
    rake = head(neck=-4, hd=14, jaw=-4, yaw=26)
    A.write_clip(r, "tusker.coup_de_defenses", [(0.0, g, "smooth"), (0.30, low, "in"), (0.50, rake, "out"), (0.66, rake, "smooth"),
                                                (1.10, g, "smooth")], 1.10)
    # v2.27.0 - a longer charge: three more strides of its run between the start and the braking
    splice(r, "tusker.charge", [("tusker.charge", 0.0, 1.20), ("tusker.course", 0.0, 0.6), ("tusker.course", 0.0, 0.6),
                                ("tusker.course", 0.0, 0.6), ("tusker.charge", 1.70, r.duration("tusker.charge"))])
    A.save(r)
    return r


# ------------------------------------------------------------------ v2.27.0 - longer runs (Alexandre 13/12: the Cavalier
# and the Tusker charge further and longer)

def _all_nodes(r, clip):
    a = [a for a in r.j["animations"] if a["name"] == clip][0]
    return sorted(set(c["target"]["node"] for c in a["channels"]) | set(r.j["skins"][0]["joints"]))


def loop_insert(r, clip, t0, period, n, root="racine"):
    """The clip with n more cycles of its own loop inserted at t0 (the root goes on at the same pace)."""
    d = r.duration(clip)
    ri = r.idx(root)
    step = r.local(clip, t0 + period)[ri][0] - r.local(clip, t0)[ri][0]
    extra = n * period
    ks = []
    for t in np.arange(0.0, d + extra + 1e-6, 1.0 / 30):
        t = float(min(t, d + extra))
        if t < t0:
            p = r.local(clip, t)
        elif t < t0 + extra:
            k = int((t - t0) // period)
            p = r.local(clip, t0 + (t - t0) - k * period)
            p[ri][0] = p[ri][0] + step * k
        else:
            p = r.local(clip, t - extra)
            p[ri][0] = p[ri][0] + step * n
        ks.append((t, p, "lin"))
    A.write_clip(r, clip, ks, d + extra, bones=_all_nodes(r, clip))


def splice(r, name, parts, fade=0.12):
    """A clip made of pieces of others: [(clip, from, to)], each faded into the next."""
    frames = []
    t = 0.0
    for i, (c, a, b) in enumerate(parts):
        n = max(2, int(round((b - a) * 30)))
        for k in range(n):
            u = a + (b - a) * k / n
            frames.append((t + (u - a), c, u))
        t += b - a
    total = t
    ks = []
    starts = []
    acc = 0.0
    for c, a, b in parts:
        starts.append(acc)
        acc += b - a
    for time, c, u in frames + [(total, parts[-1][0], parts[-1][2])]:
        p = r.local(c, u)
        # fade from the end of the previous piece over the first 'fade' seconds of this one
        for i in range(1, len(parts)):
            s0 = starts[i]
            if s0 <= time < s0 + fade:
                pc, pa, pb = parts[i - 1]
                q = r.local(pc, pb)
                f = (time - s0) / fade
                f = f * f * (3 - 2 * f)
                p = [[x[0] + (y[0] - x[0]) * f, A.qnorm(A.gp.slerp(x[1], y[1], f)), x[2] + (y[2] - x[2]) * f] for x, y in zip(q, p)]
        ks.append((time, p, "lin"))
    A.write_clip(r, name, ks, total, bones=sorted(set(r.j["skins"][0]["joints"])))
    return total


def cavalier_charge(path):
    """The Cavalier's charge, three gallop strides longer (6.2 more blocks), and a longer lance (x1.3)."""
    r = A.Rig(path)
    loop_insert(r, "Charge", 2.0, 0.8, 3)
    scale_lance(r)
    A.save(r)


def scale_lance(r):
    j, bin_ = r.j, r.bin
    skin = j["skins"][0]
    ibm = gp_acc(j, bin_, skin["inverseBindMatrices"]).reshape(-1, 4, 4).transpose(0, 2, 1)
    M = ibm[skin["joints"].index(r.idx("cavalier.lance"))]
    Mi = np.linalg.inv(M)
    for nd in j["nodes"]:
        if "mesh" not in nd:
            continue
        for pr in j["meshes"][nd["mesh"]]["primitives"]:
            J = gp_acc(j, bin_, pr["attributes"]["JOINTS_0"]).astype(int)
            W = gp_acc(j, bin_, pr["attributes"]["WEIGHTS_0"])
            li = skin["joints"].index(r.idx("cavalier.lance"))
            on = [(J[v] == li)[W[v] > 0.5].any() for v in range(len(J))]
            if not any(on):
                continue
            a = j["accessors"][pr["attributes"]["POSITION"]]
            bv = j["bufferViews"][a["bufferView"]]
            stride = bv.get("byteStride", 12)
            off = bv.get("byteOffset", 0) + a.get("byteOffset", 0)
            pts = np.array([np.frombuffer(bin_, "<f4", 3, off + i * stride) for i in range(a["count"])], float)
            loc = (M @ np.c_[pts, np.ones(len(pts))].T).T[:, :3]
            for v in range(len(pts)):
                if on[v]:
                    loc[v, 1] *= 1.3
                    loc[v, 0] *= 1.15
                    loc[v, 2] *= 1.15
            new = (Mi @ np.c_[loc, np.ones(len(loc))].T).T[:, :3].astype(np.float32)
            for i in range(a["count"]):
                bin_[off + i * stride:off + i * stride + 12] = new[i].tobytes()
            a["min"] = [float(x) for x in new.min(0)]
            a["max"] = [float(x) for x in new.max(0)]


def tusker_charge(path):
    """The Tusker's charge: its start, three more strides of its run, then its braking (2.53 s -> 3.83 s)."""
    r = A.Rig(path)
    total = splice(r, "tusker.charge", [("tusker.charge", 0.0, 1.20), ("tusker.course", 0.0, 0.6), ("tusker.course", 0.0, 0.6),
                                        ("tusker.course", 0.0, 0.6), ("tusker.charge", 1.70, r.duration("tusker.charge"))])
    A.save(r)
    return total


# ------------------------------------------------------------------ v2.27.0 - Drake de Vesh: bigger, a smaller head on a
# heavier body, thick legs (Alexandre 13/12: "a T-Rex with wings, the head is huge")

def reshape_by_bone(r, rules):
    """Moves the vertices of each mesh in the space of its main bone: rules[bone] = (ax, ay, az) scales there."""
    j, bin_ = r.j, r.bin
    skin = j["skins"][0]
    joints = skin["joints"]
    ibm = gp_acc(j, bin_, skin["inverseBindMatrices"]).reshape(-1, 4, 4).transpose(0, 2, 1)
    done = set()
    for nd in j["nodes"]:
        if "mesh" not in nd or nd["mesh"] in done:
            continue
        done.add(nd["mesh"])
        for pr in j["meshes"][nd["mesh"]]["primitives"]:
            J = gp_acc(j, bin_, pr["attributes"]["JOINTS_0"]).astype(int)
            W = gp_acc(j, bin_, pr["attributes"]["WEIGHTS_0"])
            main = J[np.arange(len(J)), W.argmax(1)]
            a = j["accessors"][pr["attributes"]["POSITION"]]
            bv = j["bufferViews"][a["bufferView"]]
            stride = bv.get("byteStride", 12)
            off = bv.get("byteOffset", 0) + a.get("byteOffset", 0)
            pts = np.array([np.frombuffer(bin_, "<f4", 3, off + i * stride) for i in range(a["count"])], float)
            new = pts.copy()
            changed = False
            for v in range(len(pts)):
                name = r.names[joints[main[v]]]
                if name not in rules:
                    continue
                M = ibm[main[v]]
                loc = M @ np.append(pts[v], 1.0)
                loc[:3] *= np.asarray(rules[name], float)
                new[v] = (np.linalg.inv(M) @ loc)[:3]
                changed = True
            if not changed:
                continue
            new = new.astype(np.float32)
            for i in range(a["count"]):
                bin_[off + i * stride:off + i * stride + 12] = new[i].tobytes()
            a["min"] = [float(x) for x in new.min(0)]
            a["max"] = [float(x) for x in new.max(0)]


def scale_offset(r, bone, k):
    """Lengthens a bone's offset from its parent by k (at rest; the clips do not move these joints)."""
    nd = r.j["nodes"][r.idx(bone)]
    t = nd.get("translation", [0.0, 0.0, 0.0])
    nd["translation"] = [t[0] * k, t[1] * k, t[2] * k]


def drake(path, scale=1.45):
    """
    v2.28.0 (Alexandre 14/12: a tiny neck, a small head, an enormous chest, "a big fire chicken"; the legs better made;
    a potato underneath): the neck almost twice as long, the head and the jaw 1.4 times bigger, the chest and the belly
    slimmer, the legs more muscular; then (Alexandre: it should lie down and sleep) the clips "vesh.coucher",
    "vesh.sommeil" (a breathing loop) and "vesh.reveil". +X ahead; a turn about Z by a negative angle tips nose-down.
    """
    r = A.Rig(path)
    neck = 1.9
    rules = {"head": (1.4, 1.4, 1.4), "jaw": (1.4, 1.4, 1.4), "body": (0.86, 1.0, 0.86),
             "neck.01": (0.95, neck, 0.95), "neck.02": (0.92, neck, 0.92)}
    for sd in ("D", "G"):
        rules[f"cuisse.{sd}"] = (1.4, 1.0, 1.4)
        rules[f"tibia.{sd}"] = (1.3, 1.0, 1.3)
        rules[f"tarse.{sd}"] = (1.2, 1.0, 1.2)
        rules[f"pied.{sd}"] = (1.3, 1.0, 1.3)
        rules[f"doigts.{sd}"] = (1.25, 1.0, 1.25)
    reshape_by_bone(r, rules)
    scale_offset(r, "neck.02", neck)
    scale_offset(r, "head", neck)
    scale_offset(r, "jaw", 1.4)

    # ---- sleeping: down on its belly, the legs folded, the neck laid round to its side, the tail curled after it
    base = r.local("vesh.repos", 0.0)

    def lying(breath=0.0):
        q = A.copy(base)
        feet = {sd: (r.pos(base, f"tarse.{sd}"), r.pos(base, f"pied.{sd}")) for sd in ("D", "G")}
        r.move(q, "body", (0.0, -2.25 + breath, 0.0))
        for sd in ("D", "G"):
            ankle, foot = feet[sd]
            # the shank laid flat behind the foot, the knee up and forward
            r.ik(q, f"cuisse.{sd}", f"tibia.{sd}", f"tarse.{sd}", ankle + np.array([-0.9, -0.2, 0.0]), np.array([1.0, 0.6, 0.0]))
        # the neck round to its right (+Z), lowered; the head on the ground, turned back toward the body
        r.turn(q, "neck.01", rot((0, 1, 0), -38))
        r.turn(q, "neck.01", rot((0, 0, 1), -18))
        r.turn(q, "neck.02", rot((0, 1, 0), -40))
        r.turn(q, "neck.02", rot((0, 0, 1), -14))
        r.turn(q, "head", rot((0, 1, 0), -30))
        r.turn(q, "head", rot((0, 0, 1), 10))
        r.turn(q, "jaw", rot((0, 0, 1), 2))
        for k in range(1, 11):
            r.turn(q, f"tail.{k:02d}", rot((0, 1, 0), 9 if k > 1 else 4))
            if k <= 3:
                r.turn(q, f"tail.{k:02d}", rot((0, 0, 1), -8))
        return q

    asleep = lying()
    deep = lying(0.07)
    A.write_clip(r, "vesh.coucher", [(0.0, A.copy(base), "smooth"), (1.0, lying(-0.3), "in"), (2.0, asleep, "out")], 2.0)
    A.write_clip(r, "vesh.sommeil", [(0.0, asleep, "smooth"), (2.0, deep, "smooth"), (4.0, asleep, "smooth")], 4.0)
    A.write_clip(r, "vesh.reveil", [(0.0, asleep, "smooth"), (0.8, lying(0.4), "in"), (1.6, A.copy(base), "out")], 1.6)
    # its neck carried high on the ground, in an S, the head level (not thrust forward like a beast of the ground's)
    full = {"vesh.repos": 1.0, "vesh.braises": 1.0, "vesh.combat.queue": 1.0, "vesh.combat.morsure_sol": 0.5, "vesh.combat.souffle_sol": 0.5}
    for clip, k in full.items():
        bake_turns(r, clip, [("neck.01", (0, 0, 1), 24 * k), ("neck.02", (0, 0, 1), 10 * k), ("head", (0, 0, 1), -28 * k)])
    # the whole drake bigger (its tracks, read from the posed file, follow)
    A.set_channel_constant(r, "root", "scale", [scale, scale, scale])
    A.save(r)
    return r


def bake_turns(r, clip, turns, fps=30):
    """Rewrites a clip with model-space turns added to bones at every frame (a posture changed, the motion kept)."""
    dur = r.duration(clip)
    n = max(2, int(round(dur * fps)) + 1)
    keys = []
    for f in range(n):
        t = min(dur, f / fps)
        q = r.local(clip, t)
        for bone, axis, deg in turns:
            r.turn(q, bone, rot(axis, deg))
        keys.append((t, q, "lin"))
    A.write_clip(r, clip, keys, dur)


# ------------------------------------------------------------------ v2.27.0 - the Lava Golem's roar and its spit of fire
# (Alexandre 13/12: once awake, a roar, the ground shaking, fire spat; more aggressive). +Z ahead; a turn about X by a
# negative angle tips a bone back (the head up), about Z by a positive one swings the left arm out.

def golem(path):
    r = A.Rig(path)
    base = r.local("lava_golem.idle", 0.0)

    def pose(chest=0.0, head=0.0, arms=0.0, fore=0.0):
        p = A.copy(base)
        r.turn(p, "chest", rot((1, 0, 0), chest))
        r.turn(p, "head", rot((1, 0, 0), head))
        r.turn(p, "upper_arm_L", rot((0, 0, 1), arms))
        r.turn(p, "upper_arm_R", rot((0, 0, 1), -arms))
        r.turn(p, "forearm_L", rot((1, 0, 0), -fore))
        r.turn(p, "forearm_R", rot((1, 0, 0), -fore))
        return p

    g = A.copy(base)
    # the roar: it draws itself up, head thrown back, arms opening; then thrusts its chest and head at its foe, arms wide,
    # claws forward, and roars fire (1.0 to 1.9 s)
    gather = pose(chest=-16, head=-28, arms=35, fore=40)
    roar = pose(chest=16, head=8, arms=55, fore=60)
    roar2 = pose(chest=19, head=13, arms=50, fore=55)
    A.write_clip(r, "lava_golem.rugissement", [(0.0, g, "smooth"), (0.60, gather, "in"), (0.95, roar, "out"), (1.90, roar2, "smooth"),
                                               (2.60, g, "smooth")], 2.60)
    # the spit: the head drawn back, then thrust forward with the chest, fire from 0.55 to 1.30 s
    draw = pose(chest=-10, head=-18, arms=8, fore=15)
    spit = pose(chest=12, head=10, arms=12, fore=20)
    spit2 = pose(chest=14, head=12, arms=12, fore=22)
    A.write_clip(r, "lava_golem.crachat", [(0.0, g, "smooth"), (0.40, draw, "in"), (0.58, spit, "out"), (1.30, spit2, "smooth"),
                                           (1.70, g, "smooth")], 1.70)
    A.save(r)
    return r


# ------------------------------------------------------------------ v2.27.0 - the Fauchecendre's bite (Alexandre 13/12: the
# jaws as well as the claws). +X ahead: a turn about Z by a negative angle tips a bone nose-down (and opens the jaw).

def fauchecendre(path):
    r = A.Rig(path)
    base = r.local("fauchecendre.veille", 0.0)

    def head(body=0.0, neck=0.0, hd=0.0, jaw=0.0):
        p = A.copy(base)
        r.turn(p, "body", rot((0, 0, 1), body))
        r.turn(p, "neck", rot((0, 0, 1), neck))
        r.turn(p, "head", rot((0, 0, 1), hd))
        r.turn(p, "jaw", rot((0, 0, 1), jaw))
        return p

    g = A.copy(base)
    # the head drawn up and back, the jaws gaping; the neck lashed down and ahead, the jaws slamming shut (hit 0.36 s);
    # a wrench of the head upward, tearing
    cock = head(body=4, neck=14, hd=12, jaw=-34)
    snap = head(body=-6, neck=-20, hd=-12, jaw=-3)
    rip = head(body=-2, neck=-8, hd=14, jaw=-6)
    A.write_clip(r, "fauchecendre.morsure", [(0.0, g, "smooth"), (0.20, cock, "in"), (0.36, snap, "out"), (0.52, rip, "smooth"),
                                             (0.78, g, "smooth")], 0.78)
    A.save(r)
    return r


# ------------------------------------------------------------------ v2.27.0 - the Tarantula's threat (Alexandre 13/12: it
# raises its two front legs, and with them raised throws webs). +X ahead.

def tarantule(path):
    r = A.Rig(path)
    base = r.local("tarantule.veille", 0.0)

    def raised(lift=0.0, spread=0.0, fang=0.0):
        p = A.copy(base)
        for side, z in (("G", -1.0), ("D", 1.0)):
            tip = np.array([1.20, 1.70 + lift * (1 if side == "G" else -1), z * (0.78 + spread)])
            r.ik(p, "femur.1." + side, "tibia.1." + side, "tarsus.1." + side, tip, np.array([0.2, 1.0, z * 0.6]))
            w = r.wrot(p, "tarsus.1." + side)
            r.turn(p, "tarsus.1." + side, between(w[:, 1], unit([0.45, 0.80, z * 0.30])))
            # the second pair reaches forward a little, braced
            t2 = r.pos(base, "tarsus.2." + side) + np.array([0.18, 0.0, -z * 0.05])
            r.ik(p, "femur.2." + side, "tibia.2." + side, "tarsus.2." + side, t2, np.array([0.0, 1.0, z * 0.4]))
            r.turn(p, "fang." + side, rot((0, 0, 1), fang))
        r.turn(p, "abdomen", rot((0, 0, 1), -6))
        return p

    g = A.copy(base)
    up = raised(0.0, 0.0, 22)
    wave1 = raised(0.12, 0.05, 26)
    wave2 = raised(-0.12, 0.0, 18)
    # 0-0.45 s the front legs rise; held up, waving, it throws its webs (0.80 and 1.60 s); 2.0-2.4 s they come down
    A.write_clip(r, "tarantule.menace", [(0.0, g, "smooth"), (0.45, up, "out"), (0.80, wave1, "smooth"), (1.20, wave2, "smooth"),
                                         (1.60, wave1, "smooth"), (2.00, up, "smooth"), (2.40, g, "in")], 2.40)
    A.save(r)
    return r


# ------------------------------------------------------------------ v2.28.0 - GLB edits: a lift of the whole model, glowing eyes

def lift(r, dy, node="root"):
    """Raises the whole model by dy (blocks): the root's translation, in every clip and at rest."""
    import struct as _st
    j = r.j
    ni = r.names.index(node)
    nd = j["nodes"][ni]
    t = nd.get("translation", [0.0, 0.0, 0.0])
    nd["translation"] = [t[0], t[1] + dy, t[2]]
    done = set()
    for an in j.get("animations", []):
        for ch in an["channels"]:
            if ch["target"].get("node") == ni and ch["target"]["path"] == "translation":
                acc = an["samplers"][ch["sampler"]]["output"]
                if acc in done:
                    continue
                done.add(acc)
                a = j["accessors"][acc]
                bv = j["bufferViews"][a["bufferView"]]
                off = bv.get("byteOffset", 0) + a.get("byteOffset", 0)
                stride = bv.get("byteStride", 12)
                for k in range(a["count"]):
                    o = off + k * stride + 4
                    y = _st.unpack_from("<f", r.bin, o)[0]
                    _st.pack_into("<f", r.bin, o, y + dy)


def glow_eyes(r, meshes, color, base_tint=None, core=None):
    """
    Makes the named meshes glow (Alexandre 14/12: the Mosasaure's eyes a bright scarlet): their triangles in the atlas
    are painted in an emissive texture (black elsewhere: nothing else glows), added to the material, and tinted in the
    colour texture too.
    """
    import io
    import numpy as np
    from PIL import Image, ImageDraw
    import glb_preview as gp
    j = r.j
    mat = j["materials"][0]
    base_tex = mat["pbrMetallicRoughness"]["baseColorTexture"]["index"]
    img_i = j["textures"][base_tex]["source"]
    bv = j["bufferViews"][j["images"][img_i]["bufferView"]]
    data = bytes(r.bin[bv.get("byteOffset", 0):bv.get("byteOffset", 0) + bv["byteLength"]])
    base = Image.open(io.BytesIO(data)).convert("RGBA")
    W, H = base.size
    mask = Image.new("L", (W, H), 0)
    dr = ImageDraw.Draw(mask)
    names = [m.get("name") for m in j["meshes"]]
    for name in meshes:
        mi = names.index(name)
        for pr in j["meshes"][mi]["primitives"]:
            uv = gp.acc(j, bytes(r.bin), pr["attributes"]["TEXCOORD_0"])
            idx = gp.acc(j, bytes(r.bin), pr["indices"]).reshape(-1) if "indices" in pr else np.arange(len(uv))
            for t in range(0, len(idx), 3):
                pts = [(float(uv[int(i)][0]) * W, float(uv[int(i)][1]) * H) for i in idx[t:t + 3]]
                dr.polygon(pts, fill=255)
    mask = mask.point(lambda v: 255 if v > 0 else 0)
    emi = Image.new("RGBA", (W, H), (0, 0, 0, 255))
    glow = Image.new("RGBA", (W, H), tuple(color) + (255,))
    emi.paste(glow, (0, 0), mask)
    if base_tint is not None:
        base.paste(Image.new("RGBA", (W, H), tuple(base_tint) + (255,)), (0, 0), mask)
    if core is not None:
        for name, c in core.items():
            pass
    def add_image(im):
        buf = io.BytesIO()
        im.save(buf, "PNG")
        b = buf.getvalue()
        while len(r.bin) % 4:
            r.bin.append(0)
        j["bufferViews"].append({"buffer": 0, "byteOffset": len(r.bin), "byteLength": len(b)})
        r.bin.extend(b)
        return len(j["bufferViews"]) - 1
    j["images"][img_i]["bufferView"] = add_image(base)
    j["images"].append({"bufferView": add_image(emi), "mimeType": "image/png", "name": "glow"})
    tex = {"source": len(j["images"]) - 1}
    if "sampler" in j["textures"][base_tex]:
        tex["sampler"] = j["textures"][base_tex]["sampler"]
    j["textures"].append(tex)
    for m in j["materials"]:
        m["emissiveTexture"] = {"index": len(j["textures"]) - 1}
        m["emissiveFactor"] = [1.0, 1.0, 1.0]
    return int(np.array(mask).astype(bool).sum())


def mosasaure(path):
    """v2.28.0 - its eyes glow a bright scarlet; its body is lifted 1.3 blocks (it sank half into the sea floor)."""
    r = A.Rig(path)
    lift(r, 1.3)
    n = glow_eyes(r, ["Iris cuivre D", "Iris cuivre G", "Reflet D", "Reflet G"], (255, 36, 24), base_tint=(214, 22, 16))
    print("mosasaure eyes:", n, "texels")
    A.save(r)
    return r
