"""Solves the Admiral's left hand on his cigar (phase 2): the pinch between thumb and fingers on the middle of the
cigar where it sits in his mouth, the fingers across it and up, from the phase's own body pose. Prints TAKE for
make_admiral.py (the model built at /tmp/adm/v3.blend). The cigar he then holds (bone cigar_held) is built by
admiral_model.py from this pose, so it is exactly where the one in his mouth was at the moment he takes it.

    python3 tools/blender/admiral_take.py
"""
import json
import math
import sys

sys.path.insert(0, 'tools/blender')
sys.path.insert(0, 'tools')
import bpy  # noqa: E402
from mathutils import Vector  # noqa: E402
import numpy as np  # noqa: E402
from scipy.optimize import minimize  # noqa: E402

bpy.ops.wm.open_mainfile(filepath='/tmp/adm/v3.blend')
import make_admiral as ma  # noqa: E402
import admiral_model as am  # noqa: E402

ma.build_anims()
B = {b.name: b for b in bpy.data.objects['AdmiralRig'].data.bones}
base_r, base_o = ma.pose_at('phase2', 26)
PARAMS = [('arm_l', 0), ('arm_l', 1), ('arm_l', 2), ('forearm_l', 0), ('hand_l', 0), ('hand_l', 1), ('hand_l', 2)]
x0 = np.array([-2.2, -0.6, 0.3, -1.6, 0.3, 0.0, 0.0])
cig_mid = am.hx(am.CIGAR_ROOT + am.CIGAR_DIR * am.CIGAR_LEN * 0.5)
cig_dir_rest = am.CIGAR_DIR
pinch = am.pinch_point()
a_rest = am.hand_frame(1, am.WR['l'], am.WR['l'] + (am.WR['l'] - am.EL['l']).normalized() * 0.3)[0]


def rots_of(x):
    r = {k: list(v) for k, v in base_r.items()}
    for (b, k), v in zip(PARAMS, x):
        r.setdefault(b, [0, 0, 0])[k] = v
    return {k: tuple(v) for k, v in r.items()}


def cost(x, verbose=False):
    r = rots_of(x)
    pc, Wc = am.fk(B, r, base_o, 'cigar')
    tgt = pc + Wc @ (cig_mid - B['cigar'].head_local)
    cdir = Wc @ cig_dir_rest
    ph, Wh = am.fk(B, r, base_o, 'hand_l')
    p = ph + Wh @ (pinch - B['hand_l'].head_local)
    a = Wh @ a_rest
    e = (p - tgt).length ** 2 * 40 + a.dot(cdir) ** 2 * 0.5 + max(0.0, 0.4 - a.z) ** 2 * 2
    if verbose:
        print('pinch error', round((p - tgt).length, 3), 'across', round(a.dot(cdir), 2), 'up', round(a.z, 2))
    return e + 0.01 * np.sum((x - x0) ** 2)


bnds = [(-3.2, 0.5), (-1.6, 1.6), (-1.0, 1.4), (-2.5, 0.0), (-1.6, 1.6), (-1.6, 1.6), (-1.6, 1.6)]
best = None
for seed in range(10):
    rng = np.random.default_rng(seed)
    st = np.clip(x0 + rng.normal(0, 0.5, len(x0)) * (seed > 0), [b[0] for b in bnds], [b[1] for b in bnds])
    res = minimize(cost, st, method='Powell', bounds=bnds, options={'maxiter': 20000, 'xtol': 1e-4, 'ftol': 1e-8})
    if best is None or res.fun < best.fun:
        best = res
cost(best.x, True)
out = {}
for (b, k), v in zip(PARAMS, best.x):
    out.setdefault(b, {})[k] = round(float(v), 3)
print(json.dumps(out))
