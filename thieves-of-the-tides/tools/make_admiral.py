"""The Admiral's animations ("the Mad Dog"), in the game's convention (per bone (rx, ry, rz) about the model axes,
Minecraft's ZYX order, offsets in sixteenths of a block), from the same tools as the Lord's (make_sealord: keyframe
sampling, the walk from placed feet with the legs by IK, the Lord's sword poses as a start).

His manner (Alexandre, 28/11): a heavy, sure step on patrol; on sighting a pirate he turns square to him and closes in
fast; his blows start from firm footing, shoulders and chest in them, and chain with short recoveries, but each one has
a wind-up you can read.

    import make_admiral as ma; ma.build_anims(); ma.pose_at("walk", t)
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
_argv = sys.argv
sys.argv = [sys.argv[0]]
import make_sealord as ms  # noqa: E402
sys.argv = _argv

# his legs (tools/blender/admiral_model.py): hip (2.0) to knee (1.12, 0.03 forward), knee to ankle (0.32, 0.05 back)
LEG = dict(LEG_L1=math.hypot(0.03, 0.88), LEG_L2=math.hypot(0.05, 0.8), ANKLE_H=0.32, HIP_H=2.0)
LEG["LEG_REST_THIGH"] = math.atan2(0.03, 0.88)
LEG["LEG_REST_BEND"] = math.atan2(0.03, 0.88) + math.atan2(0.05, 0.8)

ANIMS = {}
PX = 0.8          # his offsets against the Lord's (a block shorter)


def anim(name, length, loop, keys, offs=None):
    ANIMS[name] = {"length": length, "loop": loop, "keys": keys, "offs": offs or {}}


def gait(**kw):
    """make_sealord.gait with his legs."""
    saved = {k: getattr(ms, k) for k in LEG}
    for k, v in LEG.items():
        setattr(ms, k, v)
    try:
        return ms.gait(**kw)
    finally:
        for k, v in saved.items():
            setattr(ms, k, v)


REST = {"arm_r": (0.03, 0, 0.05), "arm_l": (0.03, 0, -0.05), "forearm_r": (-0.15, 0, 0), "forearm_l": (-0.15, 0, 0),
        "thigh_r": (0, 0, 0.03), "thigh_l": (0, 0, -0.03)}


def stance():
    """His guard, sabre drawn: square to the foe more than the Lord's, feet planted wide, the right foot forward, knees
    bent, the sabre forward and a little high on his right, the left fist by his hip."""
    return {
        "pelvis": (0.0, 0.1, 0.0), "torso": (0.08, 0.08, 0.0), "chest": (0.06, 0.06, 0.0), "head": (-0.1, -0.16, 0.0),
        "thigh_r": (-0.4, 0.1, 0.12), "shin_r": (0.45, 0, 0), "foot_r": (-0.05, 0, 0),
        "thigh_l": (0.18, -0.12, -0.16), "shin_l": (0.38, 0, 0), "foot_l": (-0.5, 0, 0),
        "arm_r": (-0.55, 0.1, 0.12), "forearm_r": (-0.6, 0, 0), "hand_r": (0.45, 0, 0),
        "arm_l": (-0.1, -0.05, -0.12), "forearm_l": (-0.55, 0, 0), "hand_l": (0.1, 0, 0.05),
    }


def P(base=None, **bones):
    out = dict(base if base is not None else stance())
    out.update(bones)
    return out


def build_anims():
    ANIMS.clear()
    k = ms.poses_to_keys
    # idle: still and heavy, the chest rising slowly, the head turning a little as he watches
    i0 = dict(REST)
    i1 = dict(REST, chest=(-0.03, 0, 0), head=(0.03, 0.12, 0), arm_r=(0.02, 0, 0.07), arm_l=(0.02, 0, -0.07),
              shoulder_r=(0, 0, -0.03), shoulder_l=(0, 0, 0.03))
    i2 = dict(REST, chest=(-0.01, 0, 0), head=(0.0, -0.1, 0))
    anim("idle", 90, True, k([(0, i0), (30, i1), (60, i2), (90, i0)]))
    # walk: the heavy patrol step, the feet set down flat and long on the ground, the shoulders rolling with each step
    kw, ow = gait(stride=2.9, beta=0.58, front=0.55, lift=0.18, leg=1.672, arm=0.26, elbow=0.14, lean=0.07, twist=0.11, sway=0.7)
    # the shoulders roll: the chest tips a little towards the standing leg
    kw["chest"] = [(t, (rx, ry, 0.045 * math.sin(2 * math.pi * t / 40 + math.pi / 2))) for t, (rx, ry, rz) in kw["chest"]]
    anim("walk", 40, True, kw, ow)
    # closing in, sabre ready: the same step, longer and faster, the guard's arms, leaning in
    ka, oa = gait(stride=3.6, beta=0.45, front=0.7, lift=0.24, leg=1.66, arm=0.0, elbow=0.0, lean=0.14, twist=0.08, sway=0.5, length=24, step=4)
    st = stance()
    for b in ("arm_r", "forearm_r", "hand_r", "arm_l", "forearm_l", "hand_l", "head"):
        ka[b] = [(t, st[b]) for t, _ in ka["arm_r"]]
    anim("advance", 24, True, ka, oa)
    # the guard, breathing, the point stirring
    s0 = stance()
    s1 = P(chest=(0.09, 0.08, 0.0), arm_r=(-0.6, 0.14, 0.12), hand_r=(0.5, 0.05, 0.0))
    s2 = P(chest=(0.07, 0.05, 0.0), arm_r=(-0.52, 0.06, 0.12), hand_r=(0.4, -0.05, 0.0))
    anim("stance", 60, True, k([(0, s0), (20, s1), (40, s2), (60, s0)]),
         {"pelvis": [(0, (0, 1.6, 0)), (20, (0, 2.0, 0)), (40, (0, 1.8, 0)), (60, (0, 1.6, 0))]})
    # spotting a pirate: he turns square to him (the body turned by the game, 90 degrees in 8 ticks) and draws on the
    # way round; the sabre leaves the scabbard at tick 10
    look = dict(REST, head=(0.0, -0.45, 0), chest=(0.0, -0.2, 0), torso=(0.0, -0.12, 0))
    reach = dict(REST, torso=(0.1, 0.3, 0), chest=(0.06, 0.22, 0), head=(0.05, -0.3, 0),
                 arm_r=(-0.45, 0.1, -0.85), forearm_r=(-0.95, 0, 0), hand_r=(0.9, 0, 0.3), arm_l=(-0.2, 0, -0.1),
                 thigh_r=(-0.25, 0.1, 0.1), shin_r=(0.35, 0, 0), thigh_l=(0.15, -0.1, -0.12), shin_l=(0.3, 0, 0))
    pull = dict(REST, torso=(-0.05, -0.25, 0), chest=(-0.08, -0.2, 0), head=(-0.12, -0.15, 0),
                arm_r=(-2.3, -0.35, -0.2), forearm_r=(-0.35, 0, 0), hand_r=(0.2, 0, 0.3), arm_l=(-0.2, 0, -0.2),
                thigh_r=(-0.35, 0.1, 0.12), shin_r=(0.4, 0, 0), thigh_l=(0.15, -0.1, -0.14), shin_l=(0.35, 0, 0))
    anim("turn_draw", 26, False, k([(0, REST), (3, look), (8, reach), (10, reach), (16, pull), (26, stance())]),
         {"pelvis": [(0, (0, 0, 0)), (4, (0, 1.2, 0)), (10, (0, 1.0, 0)), (16, (0, 0.5, 0)), (26, (0, 1.6, 0))]})
    # 1. the cleave: the sabre drawn up high over his right shoulder, the chest turned away, the weight on the back
    # foot (held: you see it coming), then down across him to the left with a step in, the shoulders and chest
    # turning through; hit at 13; the follow-through low on his left
    gather = P(pelvis=(0, 0.12, 0), torso=(-0.05, 0.2, 0), chest=(-0.06, 0.14, 0), head=(-0.08, -0.25, 0),
               arm_r=(-1.7, 0.5, 0.35), forearm_r=(-0.7, 0, 0), hand_r=(0.9, -0.8, 0), arm_l=(-0.4, -0.15, -0.1), forearm_l=(-0.9, 0, 0))
    wind = P(pelvis=(0, 0.2, 0), torso=(-0.14, 0.34, 0), chest=(-0.12, 0.24, 0), head=(-0.12, -0.45, 0),
             arm_r=(-2.75, 0.75, 0.55), forearm_r=(-0.55, 0, 0), hand_r=(0.9, -1.0, 0), arm_l=(-0.6, -0.25, -0.12), forearm_l=(-1.1, 0, 0),
             thigh_r=(-0.3, 0.12, 0.12), shin_r=(0.35, 0, 0), thigh_l=(0.28, -0.12, -0.16), shin_l=(0.55, 0, 0), foot_l=(-0.6, 0, 0))
    cleave = P(pelvis=(0, -0.14, 0), torso=(0.2, -0.28, 0), chest=(0.12, -0.2, 0), head=(-0.15, 0.4, 0),
               arm_r=(-0.75, -0.6, -0.25), forearm_r=(-0.2, 0, 0), hand_r=(1.1, -1.3, 0), arm_l=(-0.35, 0.15, -0.08), forearm_l=(-1.2, 0, 0),
               thigh_r=(-0.8, 0.05, 0.12), shin_r=(0.9, 0, 0), thigh_l=(0.4, -0.05, -0.12), shin_l=(0.45, 0, 0), foot_l=(-0.5, 0, 0))
    low = P(cleave, torso=(0.24, -0.36, 0), chest=(0.14, -0.26, 0), arm_r=(-0.45, -0.85, -0.45), forearm_r=(-0.5, 0, 0), hand_r=(1.15, -1.2, 0))
    anim("cleave", 24, False, k([(0, stance()), (4, gather), (10, wind), (11, wind), (13, cleave), (16, low), (24, low)]),
         {"pelvis": [(0, (0, 1.6, 0)), (10, (0, 0.6, 0)), (13, (0, 3.4, 0)), (16, (0, 3.6, 0)), (24, (0, 3.0, 0))]})
    # 2. the backhand, rising from low on his left to high on his right, a half-step back in (hit at 7), and the guard
    coil = P(low, torso=(0.24, -0.45, 0), chest=(0.14, -0.32, 0), head=(-0.08, 0.45, 0), arm_r=(-0.55, -1.0, -0.5))
    rise = P(pelvis=(0, 0.16, 0), torso=(-0.1, 0.3, 0), chest=(-0.08, 0.22, 0), head=(-0.1, -0.35, 0),
             arm_r=(-2.35, 0.6, 0.45), forearm_r=(-0.15, 0, 0), hand_r=(1.0, -1.2, 0), arm_l=(-0.45, -0.2, -0.1), forearm_l=(-1.1, 0, 0),
             thigh_r=(-0.55, 0.1, 0.12), shin_r=(0.55, 0, 0), thigh_l=(0.25, -0.12, -0.16), shin_l=(0.45, 0, 0))
    anim("backhand", 22, False, k([(0, low), (4, coil), (7, rise), (10, P(rise, arm_r=(-2.6, 0.75, 0.55))), (22, stance())]),
         {"pelvis": [(0, (0, 3.0, 0)), (4, (0, 3.4, 0)), (7, (0, 0.8, 0)), (22, (0, 1.6, 0))]})
    # 3. the sweep (the combo's third blow): from high on his right, drawn back flat at shoulder height (read it),
    # then across him to the left with a long step in and the whole chest turning through (hit at 8)
    blade = (1.3, -1.45, 0)                                    # the hand turned so the sword lies along the forearm
    flat_r = P(pelvis=(0, 0.3, 0), torso=(0.0, 0.42, 0), chest=(-0.05, 0.3, 0), head=(-0.05, -0.45, 0),
               arm_r=(-1.3, 1.0, 0.3), forearm_r=(-0.35, 0, 0), hand_r=blade, arm_l=(-0.5, -0.2, -0.1), forearm_l=(-1.1, 0, 0),
               thigh_r=(-0.35, 0.1, 0.12), shin_r=(0.45, 0, 0), thigh_l=(0.25, -0.12, -0.16), shin_l=(0.5, 0, 0))
    across = P(pelvis=(0, -0.3, 0), torso=(0.12, -0.5, 0), chest=(0.08, -0.36, 0), head=(0.0, 0.5, 0),
               arm_r=(-1.5, -0.55, 0.0), forearm_r=(-0.05, 0, 0), hand_r=(1.35, -1.45, 0), arm_l=(-0.45, 0.2, -0.08), forearm_l=(-1.2, 0, 0),
               thigh_r=(-0.75, 0.0, 0.12), shin_r=(0.8, 0, 0), thigh_l=(0.45, -0.05, -0.12), shin_l=(0.4, 0, 0), foot_l=(-0.5, 0, 0))
    anim("sweep", 22, False, k([(0, P(rise, arm_r=(-2.6, 0.75, 0.55))), (5, flat_r), (6, flat_r), (8, across),
                                (11, P(across, arm_r=(-1.2, -0.95, -0.25), torso=(0.15, -0.62, 0))), (22, stance())]),
         {"pelvis": [(0, (0, 0.8, 0)), (5, (0, 1.0, 0)), (8, (0, 3.6, 0)), (11, (0, 3.6, 0)), (22, (0, 1.6, 0))]})
    # 4. the lava bite: he sinks low, the sword drawn back at his right hip, point forward, the left hand aimed at his
    # prey (held: the blade glows hotter, 2..11), then he hurls himself forward five blocks (12..16, the server moves
    # him) and runs him through; fire left on the ground behind him
    coil = P(pelvis=(0, 0.35, 0), torso=(0.25, 0.42, 0), chest=(0.05, 0.3, 0), head=(-0.3, -0.42, 0),
             arm_r=(0.35, 0.65, 0.3), forearm_r=(-1.45, 0, 0), hand_r=(1.45, -1.5, 0), arm_l=(-1.45, 0.15, -0.15), forearm_l=(-0.1, 0, 0),
             thigh_r=(-0.2, 0.1, 0.08), shin_r=(1.0, 0, 0), foot_r=(-0.4, 0, 0), thigh_l=(0.5, -0.1, -0.1), shin_l=(1.0, 0, 0), foot_l=(-0.7, 0, 0))
    thrust = P(pelvis=(0, -0.2, 0), torso=(0.4, -0.2, 0), chest=(0.15, -0.15, 0), head=(-0.4, 0.3, 0),
               arm_r=(-1.6, 0.0, 0.0), forearm_r=(0.0, 0, 0), hand_r=(1.55, -1.5, 0), arm_l=(0.6, -0.1, -0.2), forearm_l=(-0.4, 0, 0),
               thigh_r=(-1.1, 0.0, 0.05), shin_r=(1.0, 0, 0), foot_r=(0.1, 0, 0), thigh_l=(0.8, 0, -0.05), shin_l=(0.2, 0, 0), foot_l=(-0.6, 0, 0))
    anim("lava_bite", 30, False, k([(0, stance()), (5, coil), (11, coil), (14, thrust), (19, thrust), (30, stance())]),
         {"pelvis": [(0, (0, 1.6, 0)), (5, (0, 6.5, 0)), (11, (0, 7.0, 0)), (14, (0, 6.5, 0)), (19, (0, 6.5, 0)), (30, (0, 1.6, 0))]})
    # 5. the flame tide: the sword raised high behind his head in both hands, the flames roaring (held 6..14), then
    # brought down into the ground in front of him (hit at 16): a line of fire geysers runs out from the blow
    raise_ = P(pelvis=(0, 0.0, 0), torso=(-0.28, 0.0, 0), chest=(-0.22, 0.0, 0), head=(-0.15, 0.0, 0),
               arm_r=(-3.05, 0.25, 0.25), forearm_r=(-0.8, 0, 0), hand_r=(-0.2, 0, 0), arm_l=(-3.0, -0.25, -0.35), forearm_l=(-0.9, 0, 0),
               thigh_r=(-0.45, 0.1, 0.12), shin_r=(0.5, 0, 0), thigh_l=(0.3, -0.12, -0.16), shin_l=(0.45, 0, 0))
    slam = P(pelvis=(0, 0.0, 0), torso=(0.55, 0.0, 0), chest=(0.3, 0.0, 0), head=(-0.45, 0.0, 0),
             arm_r=(-1.0, -0.1, 0.05), forearm_r=(-0.1, 0, 0), hand_r=(1.0, 0, 0), arm_l=(-1.0, 0.35, 0.0), forearm_l=(-0.35, 0, 0),
             thigh_r=(-1.0, 0.1, 0.12), shin_r=(1.5, 0, 0), foot_r=(-0.5, 0, 0), thigh_l=(0.25, -0.1, -0.12), shin_l=(1.35, 0, 0), foot_l=(-0.9, 0, 0))
    anim("flame_tide", 36, False, k([(0, stance()), (6, raise_), (14, P(raise_, arm_r=(-3.15, 0.25, 0.25), torso=(-0.32, 0, 0))),
                                     (16, slam), (22, slam), (36, stance())]),
         {"pelvis": [(0, (0, 1.6, 0)), (6, (0, -1.0, 0)), (14, (0, -1.5, 0)), (16, (0, 9.0, 0)), (22, (0, 9.0, 0)), (36, (0, 1.6, 0))]})
    # 6. the inferno circle: the blade swung out flat and a whole turn on his feet (8..16), the fire going out round
    # him in a ring; the guard
    B = math.pi
    spin0 = P(flat_r, pelvis=(0, 0.6, 0), arm_r=(-1.45, 0.9, 0.35))
    flat = dict(arm_r=(-1.5, 0.0, 0.25), forearm_r=(-0.05, 0, 0), hand_r=blade, arm_l=(-0.4, 0.0, -0.5), forearm_l=(-1.0, 0, 0),
                thigh_r=(-0.3, 0, 0.1), shin_r=(0.55, 0, 0), thigh_l=(0.1, 0, -0.1), shin_l=(0.55, 0, 0))
    keys = [(0, stance()), (6, spin0), (7, spin0)]
    for n_, t in enumerate((9, 11, 13, 15)):
        keys.append((t, P(pelvis=(0, 0.6 - (n_ + 1) * (2 * B + 0.6) / 4, 0), torso=(0.12, 0.15, 0), chest=(0.06, 0.1, 0), head=(0, -0.1, 0), **flat)))
    keys += [(18, P(pelvis=(0, -2 * B, 0), torso=(0.12, -0.2, 0), arm_r=(-1.2, -0.6, 0.1), hand_r=blade)), (28, P(pelvis=(0, -2 * B, 0)))]
    anim("inferno", 28, False, k(keys), {"pelvis": [(0, (0, 1.6, 0)), (6, (0, 3.5, 0)), (12, (0, 3.0, 0)), (28, (0, 1.6, 0))]})
    # his pelvis drops are the Lord's scaled to his size (the walks' come from his own legs)
    for n in ("stance", "turn_draw", "cleave", "backhand", "sweep", "lava_bite", "flame_tide", "inferno"):
        a = ANIMS[n]
        a["offs"]["pelvis"] = [(t, (v[0], v[1] * PX, v[2])) for t, v in a["offs"]["pelvis"]]


def pose_at(name, t):
    a = ANIMS[name]
    rot = {b: ms.sample(kk, t, a["length"], a["loop"]) for b, kk in a["keys"].items()}
    off = {b: ms.sample(kk, t, a["length"], a["loop"]) for b, kk in a["offs"].items()}
    return rot, off


if __name__ == "__main__":
    build_anims()
    for n, a in ANIMS.items():
        print(n, a["length"], "loop" if a["loop"] else "", len(a["keys"]), "bones")
