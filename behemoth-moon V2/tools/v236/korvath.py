"""v2.36.0 - Korvath's new moves (Alexandre, 22/12: too slow, not fluid): a real run with the hammer carried low, a shoulder
charge, the vigil on one knee with both hands on the planted hammer, and how he rises from it. Written by posing his own
skeleton (his grip of the "revers" clip kept, arms and legs solved), into the mod's copy of the model."""
import os, sys
import numpy as np
H = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(H, '..', 'creatures'), os.path.join(H, '..', 'glb')]
import anim_author as aa, slim
aa.gp.acc = slim.acc  # (the slimmed models keep their rotations as shorts)
GLB = os.path.join(H, '..', '..', 'src/main/resources/assets/behemothmoon/creatures/korvath.glb')
E = aa.euler
CAPE = [f'cape_{i}_{k}' for i in range(9) for k in range(3)]
HIDE = [f'{a}_{i}' for a, n in (('onde', 3), ('eclat', 14), ('aur', 20), ('traine', 10)) for i in range(n)]


class Pose:
    """A pose out of a few numbers, from the guard (revers at 0.62 s)."""

    def __init__(s, rig):
        s.r = rig; s.g = rig.local('korvath.revers', 0.62); w = rig.world(s.g); ix = rig.idx
        s.H = w[ix('marteau')]; inv = np.linalg.inv(s.H); s.rel = {k: inv @ w[ix('main_' + k)] for k in 'dg'}
        s.W = {n: w[ix(n)].copy() for n in ('bassin', 'torse', 'casque', 'pied_d', 'pied_g')}
        s.HT = np.linalg.inv(w[ix('torse')]) @ s.H  # the hammer as the chest carries it
        r = rig.local('korvath.repos', 0.0)
        for n in HIDE:
            s.g[ix(n)] = [x.copy() for x in r[ix(n)]]

    def __call__(s, hip=(0, 0, 0), tilt=(0, 0, 0), chest=(0, 0, 0), head=(0, 0, 0), feet=None, hammer=None, cape=0.0, flare=0.0, tabard=0.0, elbows=None):
        r, ix = s.r, s.r.idx; t = aa.copy(s.g)
        r.move(t, 'bassin', np.array(hip, float)); r.set_world_rot(t, 'bassin', E(*tilt) @ np.eye(3))
        r.set_world_rot(t, 'torse', E(*tilt) @ E(*chest)); r.set_world_rot(t, 'casque', E(*tilt) @ E(*chest) @ E(*head))
        for k, sx in (('d', -1), ('g', 1)):
            pos, pitch, yaw = (feet or {}).get(k, ((sx * 0.42, 0.21, 0.0), 0, -sx * 8)); w = r.world(t); hipj = w[ix('cuisse_' + k)][:3, 3]
            R = E(0, yaw, 0) @ E(pitch, 0, 0); pole = E(*tilt) @ np.array([sx * 0.12, 0.25, 1.0])
            r.ik(t, 'cuisse_' + k, 'jambe_' + k, 'pied_' + k, pos, pole); r.set_world_rot(t, 'pied_' + k, R)
        w = r.world(t); M = w[ix('torse')] @ s.HT if hammer is None else hammer(w[ix('torse')]) if callable(hammer) else hammer
        i = ix('marteau'); t[i][0] = M[:3, 3].copy(); t[i][1] = aa.m2q(M[:3, :3])
        for k, sx in (('d', -1), ('g', 1)):
            T = M @ s.rel[k]; pole = (elbows or {}).get(k, np.array([sx * 0.9, -0.5, -0.55])); pole = w[ix('torse')][:3, :3] @ np.array(pole, float)
            r.ik(t, 'bras_' + k, 'coude_' + k, 'main_' + k, T[:3, 3], pole); r.set_world_rot(t, 'main_' + k, T[:3, :3])
        # the cape: turned about its clasp in the chest's frame, more toward its hem
        if cape or flare:
            for n in CAPE:
                i = ix(n); d = int(n.split('_')[1]); a = (cape + flare * np.sin(d * 0.8)) * (0.55 + 0.45 * d / 8.0); R = E(a, 0, 0); piv = np.array([0, 1.16, -0.2])
                t[i][0] = piv + R @ (t[i][0] - piv); t[i][1] = aa.qnorm(aa.m2q(R @ aa.q2m(t[i][1])))
        if tabard:
            for k in range(6):
                i = ix(f'tabard_{k}'); R = E(tabard, 0, 0); piv = np.array([0, 0.05, 0.42]); t[i][0] = piv + R @ (t[i][0] - piv); t[i][1] = aa.qnorm(aa.m2q(R @ aa.q2m(t[i][1])))
        return t


def m4(R, p):
    M = np.eye(4); M[:3, :3] = R; M[:3, 3] = p; return M


def foot(u, reach, lift, duty, back=0.0, y0=0.2):
    """Where a running foot is at phase u: on the ground it goes straight back, in the air it is thrown forward."""
    if u < duty:
        f = u / duty; return reach * (1 - 2 * f) + back, y0 + 0.06 * max(0, f - 0.72) / 0.28, (-10 * (1 - f / 0.25) if f < 0.25 else 34 * max(0, f - 0.6) / 0.4)
    f = (u - duty) / (1 - duty); e = f * f * (3 - 2 * f)
    return -reach + 2 * reach * e + back, y0 + 0.06 * (1 - f) + lift * np.sin(np.pi * min(1, f * 1.06)) ** 1.2, 34 + 26 * np.sin(np.pi * f) - 44 * f ** 1.5


def run(P, dur, reach, lift, duty, lean, turn, drop, bob, cape, n=24, shoulder=0.0, hammer=None):
    keys = []
    for i in range(n + 1):
        u = i / n; w = 2 * np.pi * u; ft = {}
        for k, ph, sx in (('d', 0.0, -1), ('g', 0.5, 1)):
            z, y, p = foot((u + ph) % 1.0, reach, lift, duty, 0.16); ft[k] = ((sx * 0.30, y, z), p, 0)
        hip = (0.05 * np.cos(w), -drop + bob * np.cos(2 * w + 0.9), 0.06); s = np.cos(w)
        keys.append((dur * u, P(hip, (lean * 0.45, -turn * 0.6 * s, 1.5 * np.sin(w)), (lean * 0.55, turn * 1.5 * s + shoulder, -shoulder * 0.12), (-lean * 0.75, -turn * s - shoulder * 0.8, 0), ft,
                                cape=cape + 5 * np.sin(2 * w), flare=5 * np.sin(2 * w + 1.4), tabard=-10 + 12 * np.sin(2 * w), hammer=hammer), 'lin'))
    return keys


def carried(P, pitch, up=0.0, back=0.0):
    """The hammer as the chest carries it, lifted by a turn about the hands."""
    def f(T):
        M = T @ P.HT; piv = M[:3, 3] - M[:3, 1] * 0.25; R = E(-pitch, 0, 0); N = np.eye(4); N[:3, :3] = R @ M[:3, :3]; N[:3, 3] = piv + R @ (M[:3, 3] - piv) + np.array([0, up, back]); return N
    return f


def vigil(P, breath=0.0, rise=0.0):
    """On the right knee, head down, both hands on the hammer planted before him."""
    k = rise; m = lambda a, b: a + (b - a) * k
    ft = {'g': ((0.40, 0.2, m(0.62, 0.35)), 0, 6), 'd': ((-0.40, m(0.34, 0.2), m(-0.78, -0.30)), m(62, 0), -4)}
    hammer = m4(E(0, m(176, 176), 0) @ E(m(0, 0), 0, 0), np.array([0.02, 2.1, m(1.12, 1.0)]))
    return P((0, m(-0.86, -0.12) + breath * 0.02, m(-0.10, 0.02)), (m(6, 4), 0, 0), (m(20, 8) - breath * 1.6, 0, 0), (m(20, 2) - breath, 0, 0), ft, hammer=hammer, cape=m(-6, 3), elbows={'d': (-1, -0.55, -0.1), 'g': (1, -0.55, -0.1)})


def main():
    rig = aa.Rig(GLB); P = Pose(rig)
    aa.write_clip(rig, 'korvath.course', run(P, 0.72, 0.80, 0.55, 0.36, 24, 7, 0.24, 0.07, 30, hammer=carried(P, 24, 0.05, -0.12)), 0.72)
    aa.write_clip(rig, 'korvath.epaule', run(P, 0.52, 0.92, 0.42, 0.36, 40, 5, 0.42, 0.05, 44, shoulder=-38, hammer=carried(P, 62, 0.25, -0.25)), 0.52)
    n = 12
    aa.write_clip(rig, 'korvath.agenouille', [(4.0 * i / n, vigil(P, 0.5 - 0.5 * np.cos(2 * np.pi * i / n)), 'lin') for i in range(n + 1)], 4.0, fps=12)
    ks = [(0.0, 0.0), (0.35, 0.0), (0.7, 0.12), (1.05, 0.55), (1.4, 0.92), (1.6, 1.0), (2.0, 1.0)]; g = P()
    ts = np.linspace(0, 1.75, 36); rise = np.interp(ts, *zip(*ks)); keys = [(t, vigil(P, 0, r), 'lin') for t, r in zip(ts, rise)]
    aa.write_clip(rig, 'korvath.releve', keys + [(2.25, g, 'smooth')], 2.25)
    aa.save(rig); slim.slim(GLB, GLB)
    print([(c, round(rig.duration(c), 2)) for c in ('korvath.course', 'korvath.epaule', 'korvath.agenouille', 'korvath.releve')], round(os.path.getsize(GLB) / 1e6, 2), 'MB')


if __name__ == '__main__':
    main()
