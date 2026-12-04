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
PX = 0.8
# his skeleton (tools/blender/admiral_model.py, define_bones), in the order AdmiralAnims refers to them
BONES = ["cigar_held", "pelvis", "torso", "chest", "neck", "head", "cigar", "shoulder_r", "arm_r", "epaulette_r", "forearm_r", "hand_r",
         "shoulder_l", "arm_l", "epaulette_l", "forearm_l", "hand_l", "thigh_r", "shin_r", "foot_r", "thigh_l", "shin_l", "foot_l",
         "palm_r", "fist_r", "sabre", "scabbard", "hilt_sheathed", "coat"] + \
    ["coat_%s_%d" % (p, k) for p in ("side_r", "back_r", "back_l", "side_l") for k in range(3)] + \
    ["sleeve_%s_%d" % (s, k) for s in "rl" for k in range(2)]          # his offsets against the Lord's (a block shorter)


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


# the hand on the hilt and the sword pulled out (tools/blender/admiral_reach.py, for HILT and SCAB_DIR of admiral_model)
REACH = {'torso': {1: -0.1, 0: 0.152}, 'chest': {1: -0.051, 0: 0.12}, 'shoulder_r': {1: -0.194, 2: -0.4}, 'pelvis': {1: -0.0}, 'arm_r': {0: -0.266, 1: 0.495, 2: -1.226}, 'forearm_r': {0: -0.887}, 'hand_r': {0: 1.264, 1: 2.112, 2: 0.907}}
# the left hand on the cigar at his mouth (phase 2): solved the same way (tools/blender/admiral_reach.py cigar)
TAKE = {"arm_l": {0: -1.49, 1: 0.225, 2: -1.0}, "forearm_l": {0: -1.935}, "hand_l": {0: 0.745, 1: 0.121, 2: 0.138}}
PULL_OUT = {'torso': {1: -0.04, 0: 0.12}, 'chest': {1: -0.1, 0: 0.021}, 'shoulder_r': {1: -0.45, 2: -0.141}, 'pelvis': {1: 0.001}, 'arm_r': {0: -1.237, 1: -0.756, 2: -0.821}, 'forearm_r': {0: -0.863}, 'hand_r': {0: 0.099, 1: 2.016, 2: 1.38}}


def with_solved(base, sol):
    """base with the solved bones put in (the head kept level: it takes back the lean)."""
    out = {b: list(v) for b, v in base.items()}
    for b, comps in sol.items():
        cur = out.setdefault(b, [0.0, 0.0, 0.0])
        for i, v in comps.items():
            cur[i] = v
    lean = out.get("torso", [0, 0, 0])[0] + out.get("chest", [0, 0, 0])[0]
    out["head"] = [-lean * 0.85, out.get("head", [0, 0, 0])[1], 0.0]
    return {b: tuple(v) for b, v in out.items()}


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
    # (29/11) the hand on the hilt of the slanted scabbard, the sword then pulled out along it: solved by
    # tools/blender/admiral_reach.py (the in-hand sword exactly on the sheathed one); the head kept on his prey
    reach = with_solved(reach, REACH)
    out = with_solved(reach, PULL_OUT)
    pull = dict(REST, torso=(-0.05, -0.25, 0), chest=(-0.08, -0.2, 0), head=(-0.12, -0.15, 0),
                arm_r=(-2.3, -0.35, -0.2), forearm_r=(-0.35, 0, 0), hand_r=(0.2, 0, 0.3), arm_l=(-0.2, 0, -0.2),
                thigh_r=(-0.35, 0.1, 0.12), shin_r=(0.4, 0, 0), thigh_l=(0.15, -0.1, -0.14), shin_l=(0.35, 0, 0))
    anim("turn_draw", 26, False, k([(0, REST), (3, look), (8, reach), (10, reach), (13, out), (17, pull), (26, stance())]),
         {"pelvis": [(0, (0, 0, 0)), (4, (0, 1.2, 0)), (10, (0, 1.0, 0)), (17, (0, 0.5, 0)), (26, (0, 1.6, 0))]})
    # putting it back (ten quiet seconds after the fight): the draw backwards, the blade raised out of the guard and
    # brought down into the scabbard (in it from tick 15), the hand leaving the hilt
    anim("sheathe", 26, False, k([(0, stance()), (7, pull), (11, out), (14, reach), (18, reach), (26, REST)]),
         {"pelvis": [(0, (0, 1.6, 0)), (8, (0, 0.5, 0)), (15, (0, 1.0, 0)), (26, (0, 0, 0))]})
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
    # 7. the second phase (29/11, Alexandre: at 40% of his life): he stops and stands his ground, the sword lowered at
    # his side, the fire gathering round him (breathing hard); he takes the cigar from his mouth (left hand, 26), looks
    # at it, raises it and throws it down before him (released at 46; it bursts on the ground); then he erupts, arms
    # out, chest up, roaring (52..70: flames from all over him, his life back to 80%), and falls back into his guard
    brace = P(pelvis=(0, 0.0, 0), torso=(0.12, 0.0, 0), chest=(0.1, 0.0, 0), head=(0.25, 0.0, 0),
              arm_r=(0.05, 0.05, 0.3), forearm_r=(-0.35, 0, 0), hand_r=(1.25, -0.3, 0.2), arm_l=(0.02, 0, -0.18), forearm_l=(-0.35, 0, 0), hand_l=(0, 0, 0),
              thigh_r=(-0.15, 0.1, 0.16), shin_r=(0.3, 0, 0), foot_r=(-0.15, 0, 0), thigh_l=(0.1, -0.1, -0.16), shin_l=(0.3, 0, 0), foot_l=(-0.2, 0, 0))
    breathe = P(brace, chest=(-0.06, 0.0, 0), head=(0.12, 0.0, 0), shoulder_r=(0, 0, 0.06), shoulder_l=(0, 0, -0.06))
    take = with_solved(P(brace, head=(0.05, 0.12, 0)), TAKE)
    look_c = P(brace, head=(0.38, 0.3, 0), arm_l=(-0.75, 0.35, 0.05), forearm_l=(-1.35, 0, 0), hand_l=(0.2, 0, 0.3))
    wind_c = P(brace, torso=(0.0, 0.25, 0), chest=(-0.08, 0.2, 0), head=(0.1, -0.1, 0),
               arm_l=(-2.6, 0.3, -0.35), forearm_l=(-1.0, 0, 0), hand_l=(0.4, 0, 0))
    throw_c = P(brace, torso=(0.25, -0.15, 0), chest=(0.15, -0.12, 0), head=(0.3, 0.15, 0),
                arm_l=(-0.65, -0.1, -0.12), forearm_l=(-0.15, 0, 0), hand_l=(-0.3, 0, 0))
    erupt = P(pelvis=(0, 0.0, 0), torso=(-0.12, 0.0, 0), chest=(-0.22, 0.0, 0), head=(-0.45, 0.0, 0),
              arm_r=(-0.35, -0.15, 1.05), forearm_r=(-0.3, 0, 0), hand_r=(1.0, -0.6, 0.2), arm_l=(-0.35, 0.15, -1.05), forearm_l=(-0.3, 0, 0),
              hand_l=(0, 0, 0), shoulder_r=(0, 0, 0.12), shoulder_l=(0, 0, -0.12),
              thigh_r=(-0.3, 0.1, 0.2), shin_r=(0.5, 0, 0), foot_r=(-0.2, 0, 0), thigh_l=(0.15, -0.1, -0.2), shin_l=(0.5, 0, 0), foot_l=(-0.35, 0, 0))
    roar = P(erupt, chest=(-0.28, 0.0, 0), head=(-0.55, 0.0, 0), arm_r=(-0.45, -0.2, 1.15), arm_l=(-0.45, 0.2, -1.15))
    anim("phase2", 84, False, k([(0, stance()), (6, brace), (12, breathe), (18, brace), (21, breathe), (26, take), (30, take),
                                 (36, look_c), (42, wind_c), (44, wind_c), (47, throw_c), (51, throw_c), (55, erupt), (62, roar),
                                 (70, roar), (84, stance())]),
         {"pelvis": [(0, (0, 1.6, 0)), (6, (0, 1.0, 0)), (47, (0, 1.6, 0)), (55, (0, 3.5, 0)), (70, (0, 3.5, 0)), (84, (0, 1.6, 0))]})
    # 8. (04/12) at his desk: sitting down (the feet planted in front of the seat, the hips going back and down, the
    # hands finding the armrests), seated on his throne, at work (writing a line, dipping the quill, writing on, sliding
    # a sheet over and reading it, looking up), getting up. Poses solved on his skeleton: tools/admiral_sit_poses.json
    # (tools/blender/admiral_sit_solve.py); the coat draped over the seat.
    sit_anims()
    # hurt and death: the Lord's (a jolt; he staggers, drops to one knee planting the sword, slumps), on his bones
    ms.build_anims()
    for n in ("hurt", "death"):
        a = ms.ANIMS[n]
        anim(n, a["length"], a["loop"], {b: v for b, v in a["keys"].items() if b in BONES},
             {b: v for b, v in a["offs"].items() if b in BONES})
    # his pelvis drops are the Lord's scaled to his size (the walks' come from his own legs)
    for n in ("stance", "turn_draw", "sheathe", "cleave", "backhand", "sweep", "lava_bite", "flame_tide", "inferno", "phase2", "death"):
        a = ANIMS[n]
        a["offs"]["pelvis"] = [(t, (v[0], v[1] * PX, v[2])) for t, v in a["offs"]["pelvis"]]


SIT_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "admiral_sit_poses.json")


def seated_coat(rots, offs, seated):
    """The coat when he sits (seated 0..1): its sides laid over his thighs and falling past the knees, the tails under
    him (he sits on them), the empty sleeves hanging straight from his shoulders."""
    out = dict(rots)
    lean = out.get("torso", (0, 0, 0))[0] + out.get("chest", (0, 0, 0))[0]
    for side, sg in (("r", 1.0), ("l", -1.0)):
        th = out.get("thigh_" + side, (0, 0, 0))[0]
        out["coat_side_%s_1" % side] = (seated * (th * 0.92 - lean), 0.0, sg * 0.12 * seated)
        out["coat_side_%s_2" % side] = (seated * -th * 0.7, 0.0, 0.0)
        # (he sits on the tails: along under his thighs, then down into the seat, hidden by it)
        out["coat_back_%s_1" % side] = (seated * (th * 0.95 - lean), 0.0, sg * 0.05 * seated)
        out["coat_back_%s_2" % side] = (seated * -th * 0.95, 0.0, 0.0)
        out["sleeve_%s_0" % side] = (-lean * 0.9, 0.0, sg * -0.08 * seated)
    return out


def sit_anims():
    import json
    if not os.path.exists(SIT_FILE):
        return
    with open(SIT_FILE) as f:
        S = json.load(f)
    k = ms.poses_to_keys

    def p(name, seated=1.0, **extra):
        r = {b: tuple(v) for b, v in S[name]["rots"].items()}
        r.update(extra)
        return seated_coat(r, None, seated)

    def o(name):
        return tuple(S[name]["offs"]["pelvis"])
    sit = p("sit")
    breathe = p("sit", chest=(-0.07, 0.0, 0.0), head=(0.02, 0.0, 0.0))
    anim("sit_down", 32, False, k([(0, p("stand_front", 0.0)), (11, p("bend", 0.4)), (22, p("lower", 0.9)), (32, sit)]),
         {"pelvis": [(0, o("stand_front")), (11, o("bend")), (22, o("lower")), (32, o("sit"))]})
    anim("stand_up", 30, False, k([(0, sit), (8, p("lower", 0.9)), (18, p("bend", 0.4)), (30, p("stand_front", 0.0))]),
         {"pelvis": [(0, o("sit")), (8, o("lower")), (18, o("bend")), (30, o("stand_front"))]})
    anim("sit", 120, True, k([(0, sit), (30, breathe), (50, p("sit", head=(0.0, 0.3, 0.0))), (70, breathe),
                              (90, p("sit", head=(0.05, -0.2, 0.0))), (120, sit)]),
         {"pelvis": [(0, o("sit")), (120, o("sit"))]})
    w = [p("write_%d" % i) for i in range(10)]
    keys = [(0, w[9]), (5, w[0]), (9, w[1]), (13, w[2]), (16, w[3]), (19, w[4]), (23, w[5]), (27, w[6]), (30, w[7]), (36, w[8]), (40, w[9]),
            (44, w[0]), (48, w[1]), (51, w[2]), (54, w[3]), (58, w[4]), (62, w[6]), (66, w[7]),
            (74, p("dip_up")), (80, p("dip")), (86, p("dip")), (92, p("dip_up")), (100, w[9]),
            (104, w[0]), (108, w[1]), (112, w[2]), (115, w[3]), (118, w[4]), (122, w[5]), (126, w[6]), (129, w[7]), (134, w[8]),
            (146, p("reach_paper")), (154, p("reach_paper")), (164, p("read")), (196, p("read", head=(0.3, 0.06, 0.0))),
            (206, p("look_up")), (226, p("look_up")), (240, w[9])]
    anim("sit_work", 240, True, k(keys), {"pelvis": [(0, o("sit")), (240, o("sit"))]})


def pose_at(name, t):
    a = ANIMS[name]
    rot = {b: ms.sample(kk, t, a["length"], a["loop"]) for b, kk in a["keys"].items()}
    off = {b: ms.sample(kk, t, a["length"], a["loop"]) for b, kk in a["offs"].items()}
    return rot, off


ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ORDER = ["idle", "walk", "advance", "stance", "turn_draw", "sheathe", "cleave", "backhand", "sweep", "lava_bite",
         "flame_tide", "inferno", "hurt", "death", "phase2", "sit_down", "sit", "sit_work", "stand_up"]


def java_anims():
    """AdmiralAnims.java: the keyframes, as SeaLordAnims (channels {bone, kind, keys, then t x y z per key})."""
    idx = {b: i for i, b in enumerate(BONES)}
    out = ["package dev.thievestides.client;", "",
           "/** Generated by tools/make_admiral.py: the Admiral's keyframes (rotations added to the rest pose, pivot offsets). */",
           "public final class AdmiralAnims {", "    private AdmiralAnims() {}", "",
           "    /** The bones the channels refer to (by index), by name: AdmiralModel finds them in the mesh's skeleton. */",
           "    public static final String[] BONES = {%s};" % ", ".join('"%s"' % b for b in BONES),
           "    public static final String[] NAMES = {%s};" % ", ".join('"%s"' % n for n in ORDER)]
    for i, n in enumerate(ORDER):
        out.append("    public static final int %s = %d;" % (n.upper(), i))
    out.append("    public static final int[] LENGTH = {%s};" % ", ".join(str(ANIMS[n]["length"]) for n in ORDER))
    out.append("    public static final boolean[] LOOP = {%s};" % ", ".join("true" if ANIMS[n]["loop"] else "false" for n in ORDER))
    out.append("    /** Per animation: channels {bone, kind (0 rotation, 1 offset), key count, then t, x, y, z per key} (text, read once). */")
    out.append("    public static final float[][] DATA = new float[%d][];" % len(ORDER))
    out.append("")
    out.append("    static {")
    for k, n in enumerate(ORDER):
        a = ANIMS[n]
        vals = []
        for kind, table in ((0, a["keys"]), (1, a["offs"])):
            for b, keys in table.items():
                if b not in idx:
                    continue                              # a bone of the Lord's he has not (the gait's fingers)
                vals += [idx[b], kind, len(keys)]
                for t, v in keys:
                    vals += [t, v[0], v[1], v[2]]
        text = ",".join(("%.4f" % v).rstrip("0").rstrip(".") for v in vals)
        if len(text) > 60000:
            raise SystemExit("animation %s too long for one string" % n)
        out.append('        DATA[%d] = floats("%s");' % (k, text))
    out += ["    }", "", "    private static float[] floats(String text) {", '        String[] parts = text.split(",");',
            "        float[] out = new float[parts.length];", "        for (int i = 0; i < parts.length; i++) out[i] = Float.parseFloat(parts[i]);",
            "        return out;", "    }", "}"]
    return "\n".join(out) + "\n"


def flame_texture():
    """textures/entity/admiral_flame.png: four frames (32 x 32 each, one above the other) of a tongue of fire, drawn
    glowing on the blade and over the fires (white-hot core, orange, red edge, black where there is none)."""
    from PIL import Image
    import random as _r
    rnd = _r.Random(11)
    W, H, F = 32, 32, 4
    img = Image.new("RGB", (W, H * F), (0, 0, 0))
    px = img.load()
    for f in range(F):
        ph = f * math.pi / 2
        for y in range(H):
            v = 1.0 - y / (H - 1.0)                       # 0 at the base (bottom), 1 at the top
            for x in range(W):
                u = (x + 0.5) / W - 0.5
                sway = 0.09 * math.sin(v * 5.5 + ph) * v
                width = 0.42 * (1.0 - v) ** 0.75 * (0.85 + 0.15 * math.sin(v * 9 + ph * 1.7)) + 0.02
                d = abs(u - sway) / max(1e-3, width)
                if d >= 1.0:
                    continue
                k = (1.0 - d * d) * (1.0 - v ** 1.6) * (0.85 + 0.15 * rnd.random())
                r, g, b = min(1.0, 1.6 * k), min(1.0, 1.25 * k * k), min(1.0, 0.9 * k ** 4)
                px[x, f * H + y] = (int(255 * r), int(255 * g), int(255 * b))      # row y: v = 1 at the top
    d = os.path.join(ROOT, "src", "main", "resources", "assets", "thieves_tides", "textures", "entity")
    img.save(os.path.join(d, "admiral_flame.png"))


def main():
    build_anims()
    jdir = os.path.join(ROOT, "src", "main", "java", "dev", "thievestides", "client")
    with open(os.path.join(jdir, "AdmiralAnims.java"), "w") as f:
        f.write(java_anims())
    flame_texture()
    for n in ORDER:
        a = ANIMS[n]
        print(n, a["length"], "loop" if a["loop"] else "", len(a["keys"]), "bones")


if __name__ == "__main__":
    main()
