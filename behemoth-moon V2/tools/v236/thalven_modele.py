"""v2.36.0 - Thalven's two models: the fallen chief (his fights and his release) and the traveller he becomes. Needs /tmp/thal/out (work/thalven)."""
import os, sys
import numpy as np
H = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(H, '..', 'glb'), H]
import slim
import thalven_corps as c
OUT = os.path.join(H, '..', '..', 'src/main/resources/assets/behemothmoon/creatures/')
ARMS, LEFT = 7861, 1104
TRAVEL = {'balayage': 1, 'bond': 1, 'breche': 1, 'charge': 1}
NAMES = "garde sommeil marche course eveil balayage faille bond remontee resonance breche geodes rappel egide croissant eclipse constellation charge onde".split()


def smooth(x, dt, sigma):
    n = int(4 * sigma / dt); k = np.exp(-.5 * (np.arange(-n, n + 1) * dt / sigma) ** 2); k /= k.sum(); p = np.concatenate([np.repeat(x[:1], n, 0), x, np.repeat(x[-1:], n, 0)]); return np.stack([np.convolve(p[:, i], k, 'valid') for i in range(x.shape[1])], 1)


def main():
    clips = []; path = {}; mats = np.fromfile(c.D + 'mats', '<f4').reshape(-1, 5); seg = None
    for n in NAMES:
        v, k, d, loop, s = c.load(n); seg = seg or s; t = k[:, 0]; p = np.zeros((len(k), 3)); r = k[:, [1, 3]]
        if n in TRAVEL: q = smooth(r, t[1], .13)
        elif loop: q = np.zeros_like(r)
        else: q = r[0] + (r[-1] - r[0]) * (t / t[-1])[:, None]
        p[:, [0, 2]] = q
        if n == 'bond': p[:, 1] = 3.157 * k[:, -1]
        v = v - p[:, None, None, :].astype('<f4'); path[n] = np.column_stack([t, p]); pts = k[:, 4:-1].reshape(len(k), -1, 3) - p[:, None]; path[n + '_pts'] = np.column_stack([t, pts.reshape(len(k), -1)]); clips.append((('thalven.' if loop else 'film.') + n, v, d, loop))
    # his release: the same body, the arms drawn in the other order
    v, k, d, loop, s = c.load('liberation'); m2 = np.fromfile(c.D + 'liberation.mats', '<f4').reshape(-1, 5); path['liberation'] = k
    legs = 0; body = seg[0]; order = np.arange(body)
    # (the left arm comes first in the fights, last here: 1104 triangles, found by the colours)
    order = np.r_[0:ARMS, body - LEFT:body, ARMS:body - LEFT]; assert np.abs(m2[order, :3] - mats[:body, :3]).max() < 1.5
    w = np.zeros((len(v), len(mats), 3, 3), '<f4'); w[:, :body] = v[:, order]; w[:, body:] = v[:, order[:1], :1]; clips.append(('thalven.liberation', w, d, False))
    np.savez('/tmp/thal/path.npz', **path); return clips, mats, seg


if __name__ == '__main__':
    clips, mats, seg = main(); g = OUT + 'thalven.glb'
    c.build(g, clips, mats, 0, [('os', 0, seg[0]), ('gangue', seg[0], seg[1]), ('couronne', seg[1], seg[2])]); slim.slim(g, g, rot=0.08, pos=0.009); print(os.path.getsize(g) / 1e6)
    a, k, d, loop, s = c.load('repos'); b, k2, d2, _, _ = c.load('releve'); m = np.fromfile(c.D + 'releve.mats', '<f4').reshape(-1, 5); g = OUT + 'thalven_voyageur.glb'
    c.build(g, [('voyageur.repos', a, d, False), ('voyageur.releve', b, d2, False)], m, 0, [('os', 0, len(m))], tol=0.012, prefix='voyageur', ppu=40, minarea=1e-6); slim.slim(g, g, rot=0.05, pos=0.003); print(os.path.getsize(g) / 1e6)
