"""(04/12) The Admiral at his desk: the poses solved on his skeleton (the model built at /tmp/adm/v4.blend), in the
game's convention, written to tools/admiral_sit_poses.json for make_admiral.py.

His seat (tools/make_admiral_blocks.py) is 16 px high; he sits 3 px forward of its centre; the desk (24 px high) stands
one block in front of the seat. Everything here in blocks, in the rig's frame: his feet's origin on the floor where the
game puts him on the seat, x to his left, -y in front of him, z up.

    - legs: feet flat on the floor, planted (the same spot from standing in front of the seat down to seated);
    - arms: the hands where they work: on the gilded fronts of the armrests (sitting back), the quill's nib on the
      chart, in the inkwell, the left hand flat on his papers.

    python3 tools/blender/admiral_sit_solve.py
"""
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.dirname(HERE))
import bpy  # noqa: E402
from mathutils import Vector  # noqa: E402
import numpy as np  # noqa: E402
from scipy.optimize import minimize  # noqa: E402

bpy.ops.wm.open_mainfile(filepath=os.environ.get("ADMIRAL_BLEND", "/tmp/adm/v4.blend"))
import admiral_model as am  # noqa: E402

B = {b.name: b for b in bpy.data.objects["AdmiralRig"].data.bones}
OUT = os.path.join(os.path.dirname(HERE), "admiral_sit_poses.json")

# ---------------------------------------------------------------- where things are (blocks, rig frame)
SEAT_TOP = 1.0                     # the cushion
HIP_SEATED = 1.25                  # his hip joints, seated on it (the seat of his trousers a quarter below)
DROP = (2.0 - HIP_SEATED) * 16     # the pelvis lowered, in pixels
DESK = 1.5                         # the desk's top; the blotter and the chart a little above
CHART = 1.54
FEET_Y = -0.86                     # his ankles, seated (and planted there from the start)
ARMREST = {"r": Vector((-1.28, -0.36, 1.58)), "l": Vector((1.28, -0.36, 1.58))}   # wrists on the gilded fronts
INKWELL = Vector((-0.78, -1.65, 1.63))


def hand_vectors(s):
    sx = -1 if s == "r" else 1
    wr = am.WR[s]
    tip = wr + (wr - am.EL[s]).normalized() * 0.3
    return am.hand_frame(sx, wr, tip)      # a: along the fingers, i: inwards (the palm), f: forward (the thumb)


HV = {s: hand_vectors(s) for s in "rl"}
PINCH_R = am.pinch_point_r()
QUILL = am.quill_axis()
NIB_R = PINCH_R + QUILL * 0.14


def base_body(lean=0.0, chest=0.0, head=0.0, head_turn=0.0, recline=0.0):
    """The seated body: pelvis down onto the seat, the spine leaning (forward +), the head (down +)."""
    r = {"pelvis": (-recline, 0.0, 0.0), "torso": (lean, 0.0, 0.0), "chest": (chest, 0.0, 0.0), "neck": (0.0, 0.0, 0.0),
         "head": (head, head_turn, 0.0)}
    o = {"pelvis": (0.0, DROP, 0.0)}
    return r, o


def solve(base_r, base_o, params, x0, bounds, cost_fn, seeds=6):
    def rots_of(x):
        r = {k: list(v) for k, v in base_r.items()}
        for (b, k), v in zip(params, x):
            r.setdefault(b, [0.0, 0.0, 0.0])[k] = float(v)
        return {k: tuple(v) for k, v in r.items()}

    def cost(x):
        return cost_fn(rots_of(x)) + 0.002 * float(np.sum((np.array(x) - x0) ** 2))
    best = None
    for seed in range(seeds):
        rng = np.random.default_rng(seed)
        st = np.clip(np.array(x0) + rng.normal(0, 0.35, len(x0)) * (seed > 0), [b[0] for b in bounds], [b[1] for b in bounds])
        res = minimize(cost, st, method="Powell", bounds=bounds, options={"maxiter": 30000, "xtol": 1e-4, "ftol": 1e-9})
        if best is None or res.fun < best.fun:
            best = res
    return rots_of(best.x), best.fun


def world(r, o, bone, rest_point):
    p, W = am.fk(B, r, o, bone)
    return p + W @ (Vector(rest_point) - B[bone].head_local), W


# ---------------------------------------------------------------- the legs: feet planted flat
LEG_P = lambda s: [("thigh_" + s, 0), ("thigh_" + s, 2), ("shin_" + s, 0), ("foot_" + s, 0)]


def legs(r, o, feet_y=FEET_Y):
    """Solves both legs for the body pose r, o: ankles at the floor spot, the feet flat (their rest slope)."""
    out = dict(r)
    for s, sx in (("r", -1), ("l", 1)):
        target = Vector((sx * 0.33, feet_y, am.AN[s].z))

        def cost(rr, s=s, target=target):
            pa, Wf = am.fk(B, rr, o, "foot_" + s)
            e = (pa - target).length ** 2 * 60
            fwd = Wf @ Vector((0, -1, 0))
            e += (fwd.z ** 2 + fwd.x ** 2) * 4                       # the foot flat and straight ahead
            pk, _ = am.fk(B, rr, o, "shin_" + s)
            e += max(0.0, 0.25 - (pk.z - target.z)) ** 2 * 10        # the knee above the ankle
            return e
        x0 = [-1.2, sx * -0.05, 1.2, 0.0]
        bnds = [(-2.4, 0.4), (-0.4, 0.4), (0.0, 2.6), (-1.0, 1.0)]
        out, _ = solve(out, o, LEG_P(s), x0, bnds, cost, seeds=4)
    return out


# ---------------------------------------------------------------- the arms
ARM_P = lambda s: [("arm_" + s, 0), ("arm_" + s, 1), ("arm_" + s, 2), ("forearm_" + s, 0), ("hand_" + s, 0), ("hand_" + s, 1), ("hand_" + s, 2)]
ARM_B = [(-3.0, 0.6), (-1.6, 1.6), (-1.4, 1.4), (-2.5, 0.0), (-1.6, 1.6), (-1.6, 1.6), (-1.6, 1.6)]


def arm(r, o, s, kind, target, extra=None):
    """kind: rest (wrist on the armrest front, fingers over it), flat (palm down on the desk), nib (the quill's nib at
    target, the quill leaning back over his hand), dip (the nib in the inkwell, the quill upright)."""
    sx = -1 if s == "r" else 1
    a0, i0, f0 = HV[s]

    def cost(rr):
        ph, Wh = am.fk(B, rr, o, "hand_" + s)
        a, i, f = Wh @ a0, Wh @ i0, Wh @ f0
        wr = ph
        if kind == "rest":
            e = (wr - target).length ** 2 * 40 + (a.z + 0.5) ** 2 + (a.y + 0.75) ** 2 * 0.5 + (i.z + 0.6) ** 2 * 0.5
        elif kind == "flat":
            tip = wr + a * 0.3
            e = (wr - target).length ** 2 * 40 + (i.z + 1.0) ** 2 * 2 + a.z ** 2 * 4 + max(0.0, DESK + 0.06 - tip.z) ** 2 * 50
            e += (a.y + 0.85) ** 2 * 0.5
        else:
            nib = wr + Wh @ (NIB_R - am.WR[s])
            q = Wh @ QUILL
            want = Vector((0.3, -0.45, -0.85)).normalized() if kind == "nib" else Vector((0.1, -0.2, -0.97)).normalized()
            e = (nib - target).length ** 2 * 60 + (q - want).length ** 2 * 2
            e += max(0.0, DESK + 0.07 - wr.z) ** 2 * 50 + (i.z + 0.5) ** 2 * 0.3
        pe, _ = am.fk(B, rr, o, "forearm_" + s)
        e += max(0.0, DESK + 0.15 - pe.z) ** 2 * 20 if pe.y < -1.0 else 0.0      # the elbow not into the desk
        e += max(0.0, abs(pe.x) - 1.25) ** 2 * 10 if kind != "rest" else 0.0
        e += max(0.0, 0.55 - abs(pe.x)) ** 2 * 10                                  # nor into his chest
        return e
    x0 = {"rest": [-0.35, 0.0, sx * 0.35, -0.9, 0.0, 0.0, 0.0], "flat": [-1.0, sx * -0.3, sx * 0.1, -1.2, 0.3, 0.0, sx * -1.2],
          "nib": [-0.9, -0.2, -0.1, -1.4, 0.5, 0.0, 0.8], "dip": [-1.0, -0.3, -0.2, -1.2, 0.3, 0.0, 0.6]}[kind]
    out, err = solve(r, o, ARM_P(s), x0, ARM_B, cost)
    return out, err


def report(name, r, o):
    msgs = []
    for s in "rl":
        pa, _ = am.fk(B, r, o, "foot_" + s)
        ph, Wh = am.fk(B, r, o, "hand_" + s)
        msgs.append("%s ankle %s wrist %s" % (s, tuple(round(c, 2) for c in pa), tuple(round(c, 2) for c in ph)))
    nib, _ = world(r, o, "hand_r", NIB_R)
    print(name, "; ".join(msgs), "nib", tuple(round(c, 2) for c in nib))


def rounded(r):
    return {b: [round(v, 4) for v in vals] for b, vals in r.items()}


def main():
    poses = {}
    # seated back, hands on the armrests' gilded fronts (his throne)
    r, o = base_body(lean=-0.04, chest=-0.03, head=0.0, recline=0.0)
    r = legs(r, o)
    for s in "rl":
        r, _ = arm(r, o, s, "rest", ARMREST[s])
    poses["sit"] = {"rots": rounded(r), "offs": o}
    report("sit", r, o)
    seated_legs = {b: r[b] for b in r if b.startswith(("thigh", "shin", "foot"))}

    # at work: leaning over the chart, the quill's nib on it, the left hand flat on his papers
    def work(nib_xy, lift=0.0, left=(0.48, -1.38), lean=0.27, head=0.14, turn=0.0, kind="nib", nib_z=None):
        r, o = base_body(lean=lean, chest=0.16, head=head, head_turn=turn)
        r.update(seated_legs)
        tgt = Vector((nib_xy[0], nib_xy[1], (CHART + 0.01 + lift) if nib_z is None else nib_z))
        r, e1 = arm(r, o, "r", kind, tgt)
        r, e2 = arm(r, o, "l", "flat", Vector((left[0], left[1], DESK + 0.1)))
        return r, o, e1, e2

    # the strokes of a line, left to right on the paper (to his right: -x), the pen lifted between words
    line = [(0.02, -1.58, 0.0), (-0.06, -1.6, 0.0), (-0.12, -1.57, 0.0), (-0.12, -1.57, 0.035), (-0.18, -1.6, 0.0),
            (-0.25, -1.57, 0.0), (-0.3, -1.6, 0.0), (-0.3, -1.6, 0.035), (0.02, -1.5, 0.035), (0.0, -1.5, 0.0)]
    for k, (x, y, lift) in enumerate(line):
        r, o, e1, e2 = work((x, y), lift)
        poses["write_%d" % k] = {"rots": rounded(r), "offs": o}
        report("write_%d (%.3f %.3f)" % (k, e1, e2), r, o)
    r, o, e1, e2 = work((INKWELL.x, INKWELL.y), kind="dip", nib_z=INKWELL.z, lean=0.3, head=0.18, turn=-0.25)
    poses["dip"] = {"rots": rounded(r), "offs": o}
    report("dip (%.3f %.3f)" % (e1, e2), r, o)
    r, o, e1, e2 = work((INKWELL.x + 0.05, INKWELL.y + 0.05), kind="dip", nib_z=INKWELL.z + 0.22, lean=0.3, head=0.16, turn=-0.25)
    poses["dip_up"] = {"rots": rounded(r), "offs": o}
    # sliding a sheet towards him with the left hand, reading it
    r, o, e1, e2 = work((-0.35, -1.45), lift=0.03, left=(0.7, -1.52), lean=0.38, head=0.12, turn=0.22)
    poses["reach_paper"] = {"rots": rounded(r), "offs": o}
    report("reach_paper", r, o)
    r, o, e1, e2 = work((-0.35, -1.45), lift=0.03, left=(0.42, -1.36), lean=0.22, head=0.24, turn=0.12)
    poses["read"] = {"rots": rounded(r), "offs": o}
    report("read", r, o)
    # looking up from his work (at whoever came in), the hands where they were
    r, o, e1, e2 = work((-0.35, -1.45), lift=0.03, left=(0.42, -1.36), lean=0.14, head=-0.12, turn=0.0)
    poses["look_up"] = {"rots": rounded(r), "offs": o}
    report("look_up", r, o)

    # sitting down: standing in front of the seat, feet planted where they will stay, the hips going back and down
    for name, drop_frac, back, lean in (("stand_front", 0.0, -14.0, 0.0), ("bend", 0.42, -8.5, 0.55), ("lower", 0.85, -2.5, 0.35)):
        r = {"pelvis": (0.0, 0.0, 0.0), "torso": (lean, 0.0, 0.0), "chest": (lean * 0.4, 0.0, 0.0), "head": (-lean * 0.7, 0.0, 0.0)}
        o = {"pelvis": (0.0, DROP * drop_frac, back)}
        r = legs(r, o)
        for s in "rl":
            if name == "lower":
                r, _ = arm(r, o, s, "rest", ARMREST[s] + Vector((0, 0.05, 0.05)))
            elif name == "bend":
                r, _ = arm(r, o, s, "rest", ARMREST[s] + Vector((0, -0.25, 0.35)))
        poses[name] = {"rots": rounded(r), "offs": o}
        report(name, r, o)
    with open(OUT, "w") as f:
        json.dump(poses, f, indent=1)
    print("written", OUT)


if __name__ == "__main__":
    main()
