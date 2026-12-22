"""v2.35.0 - Varkhûn's movements, a new approach (Alexandre, 21/12: "une nouvelle approche pour fluidifier ses attaques,
ses mouvements"). The delivered clips key 45 bones ten times a second in straight lines. Here the dragon is a puppet:
a few strings (weight, neck, jaw, tail, wings, four paws held to the ground by IK) drawn as curves, each blow with its
wind-up, its strike and its follow-through, the neck, tail and wing joints following one another with a delay. The
clips are baked at 20 poses a second to behemothmoon_varkhun/moves.bin, which the game reads with Catmull-Rom; the game adds what
depends on the moment (the head on its prey, the tail trailing in the turns, the paws on the slope).

    python3 tools/varkhun/puppet.py [clip ...]     (clips named: preview only, /tmp/vk_<clip>.jpg)
"""
import os, struct, sys
import numpy as np
from geo import *

SRC = os.path.join(HERE, "source")
G = Geo(os.path.join(SRC, "varkhun.geo.json"))
OLD = Clips(os.path.join(SRC, "varkhun.animation.json"))
BASE = {b: np.array(v, float) for b, v in OLD.at("idle", 0)[0].items()}
S = 1 / 20.0
NECK = ["neck0", "neck1", "neck2", "neck3"]
TAIL = [f"tail{i}" for i in range(12)]
WING = ["wing%s0", "wing%s1", "wing%s2", "wing%s3", "wing%s4"]
STAND = {"fl": np.array([-60.0, 22.1, -72.0]), "fr": np.array([60.0, 22.1, -72.0]), "hl": np.array([-55.0, 22.1, 80.0]), "hr": np.array([55.0, 22.1, 80.0])}
LEG = {"fl": 1, "fr": 1, "hl": -1, "hr": -1}


def wingpose(clip, t):
    r = OLD.at(clip, t)[0]
    return {n: r.get(n, np.zeros(3)) for n in ["sweepl"] + [w % "l" for w in WING]}


W_FOLD, W_GLIDE, W_UP, W_DOWN = wingpose("idle", 0), wingpose("glide", 0), wingpose("flight", 0.5), wingpose("flight", 1.1)
W_ROAR = wingpose("roar", 1.2)


def curve(keys, t, loop=None):
    """Keys (t, v) or (t, v, 'cut'): a C1 curve (monotone tangents: no overshoot), looping if a period is given."""
    ts = np.array([k[0] for k in keys], float); vs = np.array([k[1] for k in keys], float)
    if len(ts) == 1:
        return vs[0]
    if loop:
        t = t % loop
        ts = np.concatenate([ts - loop, ts, ts + loop]); vs = np.concatenate([vs, vs, vs])
        k = np.concatenate([[True], np.diff(ts) > 1e-6]); ts, vs = ts[k], vs[k]
    if t <= ts[0]:
        return vs[0]
    if t >= ts[-1]:
        return vs[-1]
    i = int(np.searchsorted(ts, t) - 1)
    h = np.diff(ts); d = np.diff(vs) / h

    def tan(k):
        if k == 0 or k == len(ts) - 1:
            return 0.0
        a, b = d[k - 1], d[k]
        if a * b <= 0:
            return 0.0
        w1, w2 = 2 * h[k] + h[k - 1], h[k] + 2 * h[k - 1]
        return (w1 + w2) / (w1 / a + w2 / b)
    u = (t - ts[i]) / h[i]; m0, m1 = tan(i) * h[i], tan(i + 1) * h[i]
    return (2 * u ** 3 - 3 * u ** 2 + 1) * vs[i] + (u ** 3 - 2 * u ** 2 + u) * m0 + (-2 * u ** 3 + 3 * u ** 2) * vs[i + 1] + (u ** 3 - u ** 2) * m1


def leg(name, body, paw, pitch=0.0):
    """Two-bone IK of a leg: the paw's joint at `paw` (model px), its sole kept level but for `pitch`."""
    a, s, p = "arm" + name, "shin" + name, "paw" + name
    H, K, E = (G.pivot[G.at[b]] for b in (a, s, p))
    L1, L2 = H[1] - K[1], K[1] - E[1]
    t = np.linalg.inv(body) @ np.append(paw, 1); d = t[:3] - H
    phi = np.arctan2(d[0], -d[1]); r = np.hypot(d[0], d[1])
    D = min(np.hypot(r, d[2]), L1 + L2 - 0.6); D = max(D, abs(L1 - L2) + 4)
    al = np.arctan2(-d[2], r)
    b1 = np.arccos(np.clip((L1 * L1 + D * D - L2 * L2) / (2 * L1 * D), -1, 1)); b2 = np.arccos(np.clip((L2 * L2 + D * D - L1 * L1) / (2 * L2 * D), -1, 1))
    sg = LEG[name]
    th1, th2 = al - sg * b1, al + sg * b2
    bp = np.arctan2(body[2, 1], body[1, 1])           # the body's own pitch
    pw = np.radians(pitch) - th2 - bp
    yaw = -10 if name[1] == "l" else 10
    return {a: np.array([-np.degrees(th1), 0, np.degrees(phi)]), s: np.array([-np.degrees(th2 - th1), 0, 0]), p: np.array([-np.degrees(pw), yaw, -np.degrees(phi)])}


def pose(P, t):
    """The strings pulled at time t (P(name, t, default)) -> file rotations and positions."""
    rot, pos = {}, {}
    by, bz, bp, bya, br = (P(k, t, 0.0) for k in ("by", "bz", "bp", "byaw", "broll"))
    rot["body"] = np.array([-bp, bya, br]); pos["body"] = np.array([P("bx", t, 0.0), by, bz])
    lag = P("nlag", t, 0.028)
    fb, ft = [0.42, 0.30, 0.18, 0.10], [0.05, 0.20, 0.33, 0.42]
    for i, n in enumerate(NECK):
        u = t - lag * i
        up = P("nb", u, 0.0) * fb[i] + P("nt", u, 0.0) * ft[i]
        rot[n] = np.array([BASE[n][0] - up, P("ny", u, 0.0) * 0.25 + P("nw", u, 0.0) * [0.6, 0.3, -0.4, -0.5][i], P("nroll", u, 0.0) * 0.25])
    u = t - lag * 4
    rot["skull"] = np.array([12.0 - P("sp", u, 0.0), P("sy", u, 0.0), P("sroll", u, 0.0)])
    rot["jaw"] = np.array([3.0 + P("jaw", t, 0.0), 0, 0])
    tl = P("tlag", t, 0.045)
    for i, n in enumerate(TAIL):
        u = t - tl * i; f = i / 11.0
        up = P("tp", u, 0.0) * (0.30 if i < 3 else 0.03) + P("tc", u, 0.0) * (0.02 + 0.12 * f)
        up += (bp * 0.92 + max(0.0, -by) * 0.16) * [0.34, 0.28, 0.20, 0.18][i] if i < 4 else 0.0      # held off the ground when the body rears
        rot[n] = np.array([BASE[n][0] + up, P("ty", u, 0.0) * (0.10 + 0.07 * f) + P("tw", u, 0.0) * f, 0])
    wl = P("wlag", t, 0.03)
    for i, w in enumerate(["sweep%s"] + WING):
        u = t - wl * max(0, i - 1)
        k = w % "l"; ws, wu, wr = P("ws", u, 0.0), P("wu", u, 0.0), P("wr", u, 0.0)
        v = W_FOLD[k] * (1 - ws) + W_GLIDE[k] * ws
        v = v + (W_UP[k] - W_GLIDE[k]) * max(wu, 0) + (W_DOWN[k] - W_GLIDE[k]) * max(-wu, 0) + (W_ROAR[k] - W_FOLD[k]) * wr
        if i == 1:
            v = v + np.array([0, 0, -P("wlift", u, 0.0)])
        rot[k] = v; rot[w % "r"] = v * [1, -1, -1]
    M = np.eye(4); R = rzyx(np.radians(bp), np.radians(-bya), np.radians(br)); c = G.pivot[G.at["body"]]
    M[:3, :3] = R; M[:3, 3] = np.array([-pos["body"][0], by, bz]) + c - R @ c
    for n in STAND:
        o = np.array([P(n + "x", t, 0.0), P(n + "y", t, 0.0), P(n + "z", t, 0.0)])
        rot.update(leg(n, M, STAND[n] + o, P(n + "p", t, 0.0)))
    return rot, pos


class Move:
    def __init__(self, dur, tracks, loop=False, fn=None):
        self.dur, self.tr, self.loop, self.fn = dur, tracks, loop, fn or {}

    def P(self, k, t, d):
        if k in self.fn:
            v = self.fn[k](t)
            return v + (curve(self.tr[k], t, self.dur if self.loop else None) if k in self.tr else 0)
        return curve(self.tr[k], t, self.dur if self.loop else None) if k in self.tr else d

    def at(self, t):
        return pose(self.P, t)


sin = lambda a, per, ph=0.0, m=0.0: (lambda t: m + a * np.sin(2 * np.pi * (t / per - ph)))
summed = lambda *f: (lambda t: sum(g(t) for g in f))
M = {}

# --- at rest: weight, breath, a neck that never quite stops, the tail's slow swell
M["idle"] = Move(6.0, {}, True, {
    "by": sin(2.6, 3.0), "bz": sin(1.6, 6.0), "bp": sin(0.7, 3.0, 0.15), "broll": sin(0.9, 6.0, 0.1),
    "nb": sin(4.0, 3.0, 0.12, 3.0), "nt": sin(-3.5, 3.0, 0.2, -2.0), "ny": sin(7.0, 6.0, 0.05), "sp": sin(2.0, 3.0, 0.35), "sy": sin(4.0, 6.0, 0.2),
    "jaw": sin(1.8, 3.0, 0.1, 1.6), "ty": sin(16.0, 6.0), "tw": sin(5.0, 3.0, 0.1), "tc": sin(6.0, 6.0, 0.3), "tlag": lambda t: 0.11,
    "wlift": sin(1.8, 3.0, 0.1), "ws": sin(0.02, 3.0, 0.1, 0.02), "wlag": lambda t: 0.08})


def gait(dur, reach, lift, phases, duty, back=0.0):
    """Paw paths: on the ground from front to back at the body's speed, then lifted forward. Returns fn and the stride."""
    fn = {}
    for n, ph in phases.items():
        def path(t, ph=ph):
            u = (t / dur + ph) % 1.0
            if u < duty:
                return -reach + 2 * reach * u / duty, 0.0, 0.0
            v = (u - duty) / (1 - duty); e = v * v * (3 - 2 * v)
            return reach - 2 * reach * e, lift * np.sin(np.pi * v) ** 0.9, 26 * np.sin(np.pi * v) * (1 - 1.7 * v)
        fn[n + "z"] = lambda t, p=path: p(t)[0] + back
        fn[n + "y"] = lambda t, p=path: p(t)[1]
        fn[n + "p"] = lambda t, p=path: -p(t)[2]
    return fn, 2 * reach / duty / 16.0


# --- the walk: a heavy cat's (hind, fore, hind, fore), shoulders rolling, the head level
W_DUR = 1.6
fn, STRIDE_WALK = gait(W_DUR, 38, 24, {"hl": 0.0, "fl": 0.75, "hr": 0.5, "fr": 0.25}, 0.66)
fn.update({"by": sin(3.4, W_DUR / 2, 0.10, -4), "bp": sin(1.3, W_DUR / 2, 0.3), "broll": sin(2.6, W_DUR, 0.05), "byaw": sin(2.4, W_DUR, 0.2), "bx": sin(3.0, W_DUR, 0.05),
           "nb": sin(4.0, W_DUR / 2, 0.35, 2.0), "nt": sin(-5.0, W_DUR / 2, 0.40, -3.0), "ny": sin(-8.0, W_DUR, 0.22), "sp": sin(2.5, W_DUR / 2, 0.55), "sy": sin(2.0, W_DUR, 0.45),
           "ty": sin(20.0, W_DUR, 0.1), "tw": sin(4.0, W_DUR, 0.3), "tc": sin(6.0, W_DUR / 2, 0.2), "tlag": lambda t: 0.05, "wlift": sin(2.6, W_DUR / 2, 0.2), "jaw": sin(1.2, W_DUR, 0, 2)})
M["walk"] = Move(W_DUR, {}, True, fn)

# --- the charge: a gallop low on its paws, neck thrown forward, wings half open
R_DUR = 0.95
fn, STRIDE_RUN = gait(R_DUR, 45, 30, {"hl": 0.0, "hr": 0.90, "fl": 0.45, "fr": 0.35}, 0.44, 4)
fn.update({"by": sin(9.0, R_DUR, 0.05, -10), "bp": sin(5.5, R_DUR, 0.30, -1), "broll": sin(1.5, R_DUR, 0.1),
           "nb": sin(9.0, R_DUR, 0.55, -20), "nt": sin(-7.0, R_DUR, 0.60, 12), "sp": sin(4.0, R_DUR, 0.7, 6), "jaw": sin(4.0, R_DUR, 0.2, 14),
           "tp": sin(9.0, R_DUR, 0.45, 16), "tc": sin(12.0, R_DUR, 0.5), "ty": sin(10.0, R_DUR * 2 / 2, 0.1), "tlag": lambda t: 0.035,
           "wr": sin(0.10, R_DUR, 0.2, 0.42), "wlift": sin(8.0, R_DUR, 0.25, 4)})
M["run"] = Move(R_DUR, {}, True, fn)

# --- bite (contact 0.55 s): the neck coils back, the weight sinks on the hind legs; the whole body goes with the jaws
M["bite"] = Move(1.55, {
    "by": [(0, 0), (.40, 6), (.55, -22), (.75, -18), (1.55, 0)], "bz": [(0, 0), (.38, 26), (.55, -40), (.8, -30), (1.55, 0)],
    "bp": [(0, 0), (.38, 9), (.55, -9), (.8, -7), (1.55, 0)], "nb": [(0, 0), (.36, 46), (.42, 48), (.55, -34), (.72, -26), (1.55, 0)],
    "nt": [(0, 0), (.36, -58), (.42, -60), (.54, 16), (.72, 4), (1.55, 0)], "sp": [(0, 0), (.36, 20), (.46, 26), (.56, -14), (.75, -4), (1.55, 0)],
    "jaw": [(0, 0), (.30, 10), (.46, 44), (.53, 46), (.585, -2), (.9, 0), (1.55, 0)], "sroll": [(.55, 0), (.66, 16), (.78, -15), (.90, 9), (1.05, 0)],
    "sy": [(.55, 0), (.66, 9), (.78, -9), (.92, 0)], "ty": [(0, 0), (.4, -26), (.62, 40), (1.0, -12), (1.55, 0)], "tp": [(0, 0), (.36, -12), (.58, 26), (1.0, 6), (1.55, 0)],
    "wr": [(0, 0), (.40, .30), (.58, .12), (1.55, 0)], "wlift": [(0, 0), (.4, 7), (.58, -6), (1.0, 0)]})


def claw(s):
    """A rake of the forepaw (contact 0.55-0.68 s), the weight on the other three: s = 1 right paw, -1 left."""
    me, ot = ("fr", "fl") if s > 0 else ("fl", "fr")
    return Move(1.45, {
        "by": [(0, 0), (.36, 12), (.60, -10), (1.45, 0)], "bz": [(0, 0), (.36, 14), (.62, -26), (1.45, 0)], "bp": [(0, 0), (.36, 9), (.62, -5), (1.45, 0)],
        "byaw": [(0, 0), (.38, 15 * s), (.64, -15 * s), (.9, -11 * s), (1.45, 0)], "broll": [(0, 0), (.38, 8 * s), (.64, -7 * s), (1.45, 0)],
        me + "x": [(0, 0), (.36, 46 * s), (.44, 50 * s), (.64, -62 * s), (.80, -44 * s), (1.2, 0), (1.45, 0)],
        me + "y": [(0, 0), (.20, 40), (.40, 84), (.54, 40), (.62, 16), (.76, 18), (1.08, 16), (1.25, 0)],
        me + "z": [(0, 0), (.38, 4), (.55, -66), (.66, -64), (.82, -30), (1.2, 0)], me + "p": [(0, 0), (.22, -30), (.42, 34), (.56, 20), (.70, -34), (1.0, -10), (1.22, 0)],
        "nb": [(0, 0), (.36, 28), (.62, -4), (1.45, 0)], "nt": [(0, 0), (.36, -30), (.62, 4), (1.45, 0)], "ny": [(0, 0), (.38, -24 * s), (.64, 20 * s), (1.45, 0)],
        "sroll": [(0, 0), (.38, -8 * s), (.64, 10 * s), (1.2, 0)], "jaw": [(0, 0), (.38, 18), (.64, 28), (1.1, 4), (1.45, 0)],
        "ty": [(0, 0), (.38, 50 * s), (.66, -54 * s), (1.45, 0)], "wr": [(0, 0), (.40, .40), (.66, .18), (1.45, 0)], "wlift": [(0, 0), (.4, 10), (.66, -4), (1.2, 0)]})


M["claw_r"], M["claw_l"] = claw(1), claw(-1)

# --- the tail (contact 0.70-1.25 s; the body spins under it, the server turns it): wind-up, then the whip runs down its length
M["tail"] = Move(2.1, {
    "by": [(0, 0), (.45, -16), (.85, -10), (2.1, 0)], "byaw": [(0, 0), (.45, 16), (.85, -20), (1.3, -10), (2.1, 0)], "broll": [(0, 0), (.45, -5), (.85, 8), (1.4, 3), (2.1, 0)],
    "bp": [(0, 0), (.45, 3), (.85, -4), (2.1, 0)], "ty": [(0, 0), (.48, -74), (.56, -78), (.98, 104), (1.18, 90), (1.6, 18), (2.1, 0)], "tp": [(0, 0), (.45, 16), (.80, -3), (1.2, 0), (2.1, 0)],
    "tw": [(0, 0), (.48, -4), (.9, 5), (1.5, 0)], "tlag": [(0, .03)], "ny": [(0, 0), (.45, 60), (.95, -46), (1.4, -18), (2.1, 0)], "sy": [(0, 0), (.45, 12), (.95, -10), (1.6, 0)],
    "nb": [(0, 0), (.45, 18), (.95, 10), (2.1, 0)], "nt": [(0, 0), (.45, -22), (.95, -14), (2.1, 0)], "jaw": [(0, 0), (.6, 20), (.95, 24), (1.4, 0)],
    "wr": [(0, 0), (.45, .45), (1.0, .55), (1.5, .2), (2.1, 0)], "wlift": [(0, 0), (.45, 6), (.95, 12), (1.6, 0)]})

# --- the stomp (slam 1.30 s): up on its hind legs, wings open, held a breath, then all its weight
M["quake"] = Move(2.7, {
    "by": [(0, 0), (.30, -20), (.95, 56), (1.12, 60), (1.30, -26), (1.55, -12), (2.7, 0)], "bz": [(0, 0), (.30, 20), (.95, 40), (1.12, 40), (1.30, -20), (2.7, 0)],
    "bp": [(0, 0), (.30, -6), (.95, 38), (1.13, 41), (1.30, -10), (1.6, -4), (2.7, 0)],
    "fly": [(.40, 0), (.95, 118), (1.12, 126), (1.30, 0)], "fry": [(.36, 0), (.95, 126), (1.12, 134), (1.30, 0)], "flz": [(.40, 0), (.95, -34), (1.12, -40), (1.30, -14), (1.9, -14), (2.4, 0)],
    "frz": [(.36, 0), (.95, -20), (1.12, -26), (1.30, -14), (2.0, -14), (2.5, 0)], "flp": [(.4, 0), (.95, -34), (1.16, -20), (1.30, 0)], "frp": [(.4, 0), (.95, -34), (1.16, -20), (1.30, 0)],
    "nb": [(0, 0), (.30, 16), (.95, 20), (1.12, 26), (1.30, -20), (1.6, -8), (2.7, 0)], "nt": [(0, 0), (.95, -46), (1.12, -50), (1.32, 6), (2.7, 0)], "sp": [(0, 0), (.95, -14), (1.32, -6), (2.7, 0)],
    "jaw": [(0, 0), (.9, 26), (1.3, 38), (1.9, 6), (2.7, 0)], "tp": [(0, 0), (.95, -16), (1.30, 22), (1.8, 4), (2.7, 0)], "ty": [(0, 0), (.95, 18), (1.35, -14), (2.7, 0)],
    "wr": [(0, 0), (.30, .1), (.95, 1.0), (1.15, 1.05), (1.35, .55), (2.7, 0)], "wlift": [(0, 0), (.95, 20), (1.15, 24), (1.35, -10), (1.8, 0)]})

# --- the roar (blast 1.10 s): it gathers, then neck and wings open together, the jaw trembling
M["roar"] = Move(3.0, {
    "by": [(0, 0), (.55, -22), (1.05, 10), (2.2, 8), (3.0, 0)], "bz": [(0, 0), (.55, 22), (1.05, -10), (2.2, -6), (3.0, 0)], "bp": [(0, 0), (.55, -6), (1.05, 10), (2.2, 8), (3.0, 0)],
    "nb": [(0, 0), (.55, 30), (1.05, 30), (2.2, 26), (3.0, 0)], "nt": [(0, 0), (.55, -66), (1.05, 6), (2.2, 2), (3.0, 0)], "sp": [(0, 0), (.55, -18), (1.05, 10), (2.2, 6), (3.0, 0)],
    "jaw": [(0, 0), (.55, 2), (1.02, 48), (2.1, 42), (2.6, 4), (3.0, 0)], "wr": [(0, 0), (.55, -.05), (1.10, 1.0), (2.2, .9), (3.0, 0)], "wlift": [(0, 0), (.55, -6), (1.10, 22), (2.2, 16), (3.0, 0)],
    "tp": [(0, 0), (.55, 14), (1.1, 26), (2.2, 18), (3.0, 0)], "ty": [(0, 0), (.6, -30), (1.2, 30), (1.8, -20), (3.0, 0)]}, False, {
    "sroll": lambda t: 2.2 * np.sin(2 * np.pi * t * 7.5) * np.clip((t - 1.0) / .15, 0, 1) * np.clip((2.3 - t) / .4, 0, 1), "ny": lambda t: 14 * np.sin(2 * np.pi * (t - 1.0) / 1.3) * np.clip((t - 1.0) / .3, 0, 1) * np.clip((2.4 - t) / .5, 0, 1)})

# --- the breath (fire 1.0 to 4.4 s): the chest fills, the head goes back, then low and forward; it leans into the recoil
M["flame"] = Move(4.95, {
    "by": [(0, 0), (.80, 10), (1.08, -12), (4.3, -14), (4.95, 0)], "bz": [(0, 0), (.80, 24), (1.08, -14), (4.3, -10), (4.95, 0)], "bp": [(0, 0), (.80, 11), (1.08, -4), (4.3, -4), (4.95, 0)],
    "nb": [(0, 0), (.80, 44), (1.05, 2), (4.3, 0), (4.95, 0)], "nt": [(0, 0), (.80, -44), (1.05, 10), (4.3, 8), (4.95, 0)], "sp": [(0, 0), (.80, 16), (1.05, 2), (4.3, 2), (4.95, 0)],
    "jaw": [(0, 0), (.55, 4), (.98, 40), (1.2, 36), (4.3, 34), (4.6, 4), (4.95, 0)], "wr": [(0, 0), (.80, .55), (1.1, .38), (4.3, .34), (4.95, 0)], "wlift": [(0, 0), (.80, 12), (1.1, 2), (4.95, 0)],
    "tp": [(0, 0), (.80, -8), (1.1, 14), (4.3, 12), (4.95, 0)]}, False, {
    "sroll": lambda t: 1.0 * np.sin(2 * np.pi * t * 9) * np.clip((t - 1.0) / .1, 0, 1) * np.clip((4.4 - t) / .2, 0, 1), "by": lambda t: 1.2 * np.sin(2 * np.pi * t * 4.5) * np.clip((t - 1.0) / .1, 0, 1) * np.clip((4.4 - t) / .2, 0, 1),
    "ty": sin(18, 2.4), "bya": lambda t: 0})

# --- the Black Sun (spat 1.40 s)
M["orb"] = Move(2.6, {
    "by": [(0, 0), (1.15, 8), (1.40, -14), (1.7, -6), (2.6, 0)], "bz": [(0, 0), (1.15, 30), (1.40, -26), (1.75, 6), (2.6, 0)], "bp": [(0, 0), (1.15, 13), (1.40, -5), (1.7, 3), (2.6, 0)],
    "nb": [(0, 0), (1.15, 50), (1.40, 0), (1.7, 12), (2.6, 0)], "nt": [(0, 0), (1.15, -52), (1.40, 14), (1.7, -4), (2.6, 0)], "sp": [(0, 0), (1.15, 14), (1.40, 0), (1.62, 14), (2.6, 0)],
    "jaw": [(0, 0), (.4, 14), (1.15, 26), (1.38, 48), (1.9, 12), (2.6, 0)], "wr": [(0, 0), (1.15, .75), (1.45, .35), (2.6, 0)], "wlift": [(0, 0), (1.15, 16), (1.45, -4), (2.6, 0)],
    "tp": [(0, 0), (1.15, -10), (1.45, 24), (2.6, 0)], "ty": [(0, 0), (1.0, -24), (1.5, 22), (2.6, 0)]})

# --- the pounce (off the ground 0.50 s, down 1.10 s: the server flies it): crouch, spring, four paws forward
M["pounce"] = Move(2.0, {
    "by": [(0, 0), (.36, -44), (.46, -44), (.62, 6), (1.0, 0), (1.12, -40), (1.45, -18), (2.0, 0)], "bz": [(0, 0), (.36, 30), (.46, 30), (.62, -14), (1.12, -10), (2.0, 0)],
    "bp": [(0, 0), (.36, -6), (.50, 6), (.66, 17), (.95, -7), (1.12, -11), (1.45, -3), (2.0, 0)],
    "fly": [(.44, 0), (.66, 34), (.95, 30), (1.10, 0)], "fry": [(.44, 0), (.66, 40), (.95, 34), (1.10, 0)], "flz": [(.44, 0), (.62, -10), (.92, -64), (1.10, -40), (1.6, -40), (1.9, 0)], "frz": [(.44, 0), (.62, 4), (.92, -58), (1.10, -30), (1.5, -30), (1.8, 0)],
    "flp": [(.44, 0), (.7, -36), (.98, 26), (1.12, 0)], "frp": [(.44, 0), (.7, -36), (.98, 26), (1.12, 0)],
    "hly": [(.50, 0), (.66, 16), (.95, 30), (1.12, 0)], "hry": [(.50, 0), (.66, 12), (.95, 28), (1.12, 0)], "hlz": [(.46, 0), (.62, 66), (.90, 20), (1.12, -8), (1.9, 0)], "hrz": [(.46, 0), (.62, 72), (.92, 26), (1.12, -8), (1.9, 0)],
    "hlp": [(.46, 0), (.62, -46), (1.0, -10), (1.12, 0)], "hrp": [(.46, 0), (.62, -46), (1.0, -10), (1.12, 0)],
    "nb": [(0, 0), (.36, 22), (.62, -22), (.95, 8), (1.12, -22), (2.0, 0)], "nt": [(0, 0), (.36, -34), (.62, 22), (.95, -10), (1.12, 4), (2.0, 0)], "jaw": [(0, 0), (.45, 8), (.7, 40), (1.10, 42), (1.25, 2), (2.0, 0)],
    "tp": [(0, 0), (.36, 20), (.62, -14), (1.0, 30), (1.4, -4), (2.0, 0)], "wr": [(0, 0), (.36, .2), (.60, 1.0), (.95, .95), (1.2, .5), (2.0, 0)], "wlift": [(0, 0), (.36, 22), (.60, -14), (.90, 24), (1.15, -8), (1.6, 0)]})

# --- the spring back (off 0.30 s, down 0.80 s): a beat of wings throws it away from a prey under its belly
M["recoil"] = Move(1.4, {
    "by": [(0, 0), (.26, -34), (.46, 10), (.80, -28), (1.4, 0)], "bz": [(0, 0), (.26, -20), (.46, 14), (.80, 10), (1.4, 0)], "bp": [(0, 0), (.26, -7), (.46, 16), (.80, 6), (1.4, 0)],
    "fly": [(.22, 0), (.42, 44), (.80, 0)], "fry": [(.22, 0), (.42, 40), (.80, 0)], "flz": [(.22, 0), (.42, -26), (.80, 0)], "frz": [(.22, 0), (.42, -20), (.80, 0)], "flp": [(.22, 0), (.45, -34), (.8, 0)], "frp": [(.22, 0), (.45, -34), (.8, 0)],
    "hly": [(.30, 0), (.52, 22), (.78, 0)], "hry": [(.30, 0), (.52, 22), (.78, 0)], "hlz": [(.28, 0), (.44, -40), (.78, 0)], "hrz": [(.28, 0), (.44, -40), (.78, 0)],
    "nb": [(0, 0), (.26, 20), (.5, 34), (.9, 12), (1.4, 0)], "nt": [(0, 0), (.26, -20), (.5, -30), (.9, -12), (1.4, 0)], "jaw": [(0, 0), (.4, 26), (.9, 10), (1.4, 0)],
    "wr": [(0, 0), (.22, .9), (.46, .8), (.8, .6), (1.4, 0)], "wlift": [(0, 0), (.22, 40), (.44, -12), (.80, 12), (1.2, 0)], "tp": [(0, 0), (.26, -10), (.5, 30), (1.0, 0)]})

EVENT = {"stride_walk": STRIDE_WALK, "stride_run": STRIDE_RUN}


def old(clip, lag=True):
    """A delivered clip read again: Catmull-Rom, and its chains given the delay they lacked."""
    L = OLD.length(clip); loop = OLD.loops(clip); n = int(round(L / S))
    F = []
    for i in range(n + (0 if loop else 1)):
        t = i * S; r, p = OLD.at(clip, t); out = {b: np.array(v, float) for b, v in r.items()}
        if lag:
            for ch, d in ((NECK + ["skull"], .02), (TAIL, .035), ([w % "l" for w in WING], .028), ([w % "r" for w in WING], .028)):
                for k, b in enumerate(ch):
                    tt = t - d * k
                    if loop or tt > 0:
                        out[b] = np.array(OLD.at(clip, tt)[0].get(b, np.zeros(3)), float)
                    if not loop:      # ends where the clip ends
                        e = np.clip((t - (L - .35)) / .35, 0, 1); out[b] = out[b] * (1 - e) + np.array(r.get(b, np.zeros(3)), float) * e
        F.append((out, {b: np.array(v, float) for b, v in p.items()}))
    return F, loop


ORDER = ["idle", "walk", "lie", "sleep", "wake", "roar", "takeoff", "flight", "glide", "land", "bite", "tail", "flame", "orb", "quake", "dive", "death", "run", "claw_r", "claw_l", "pounce", "recoil"]


def frames(name):
    if name in M:
        m = M[name]; n = int(round(m.dur / S))
        return [m.at(i * m.dur / n) for i in range(n + (0 if m.loop else 1))], m.loop
    return old(name)


def bake():
    out = os.path.join(HERE, "..", "..", "src", "main", "resources", "behemothmoon_varkhun"); os.makedirs(out, exist_ok=True)
    b = bytearray(b"VKM1")
    b += struct.pack(">H", len(G.names))
    for i, n in enumerate(G.names):
        b += struct.pack(">B", len(n)) + n.encode() + struct.pack(">hfff", G.parent[i], *G.pivot[i])
    b += struct.pack(">ffH", STRIDE_WALK, STRIDE_RUN, len(ORDER))
    for c in ORDER:
        F, loop = frames(c)
        b += struct.pack(">B", len(c)) + c.encode() + struct.pack(">BH", loop, len(F))
        for r, p in F:
            b += struct.pack(">3h", *[int(round(np.clip(v, -500, 500) * 32)) for v in p.get("body", (0, 0, 0))])
            for n in G.names:
                b += struct.pack(">3h", *[int(round(((v + 180) % 360 - 180) * 128)) for v in r.get(n, (0, 0, 0))])
    open(os.path.join(out, "moves.bin"), "wb").write(b)
    print("moves.bin", len(b), "bytes; strides %.2f %.2f blocks" % (STRIDE_WALK, STRIDE_RUN), {c: len(frames(c)[0]) for c in ORDER})


def strip(name, n=8, **kw):
    F, loop = frames(name); T, L = textures(); g = Geo(); im, lb = [], []
    times = kw.pop("times", None) or [i * (len(F) - 1) / (n - 1) * S for i in range(n)]
    for t in times:
        r, p = M[name].at(t) if name in M else F[int(round(t / S))]
        W = g.matrices(r, p)
        a = dict(yaw=62, pitch=8, span=58 * 16, center=(0, 120, 60)); a.update(kw)
        im.append(g.render(W, tex=T, glow=L, size=(480, 290), **a)); lb.append("%s %.2f" % (name, t))
    sheet(im, 4, f"/tmp/vk_{name}.jpg", lb)


if __name__ == "__main__":
    if len(sys.argv) > 1:
        for c in sys.argv[1:]:
            strip(c)
    else:
        bake()
