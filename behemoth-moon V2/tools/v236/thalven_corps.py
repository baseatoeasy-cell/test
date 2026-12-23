"""v2.36.0 - Thalven's body: the film's own geometry, frame by frame (his C++ drawing, run without its camera: work/thalven), turned
into a skinned model. The pieces that move together become one bone each; the colours become a texture with the film's grain.
 build(out_glb, clips, mats, ...) ; run by thalven.py."""
import io, json, math, struct, sys, os
import numpy as np
from PIL import Image
D = '/tmp/thal/out/'


def load(name):
    L = open(D + name + '.k').read().split('\n'); n, d, loop = L[0].split(); n = int(n); seg = list(map(int, L[1].split()))
    k = np.array([list(map(float, l.split())) for l in L[2:2 + n]]); v = np.fromfile(D + name + '.v', '<f4').reshape(n, -1, 3, 3)
    return v, k, float(d), bool(int(loop)), seg


def fit(A, B):
    """Similarity from the points A to each frame of B (F, n, 3): rotations, scales, translations."""
    a0 = A.mean(0); b0 = B.mean(1); X = A - a0; Y = B - b0[:, None]; H = np.einsum('ni,fnj->fij', X, Y); U, S, Vt = np.linalg.svd(H); d = np.sign(np.linalg.det(np.einsum('fji,fkj->fik', Vt, U)))
    E = np.ones((len(B), 3)); E[:, 2] = d; R = np.einsum('fji,fj,fkj->fik', Vt, E, U); s = (S * E).sum(1) / max(1e-12, (X * X).sum()); return R, s, b0 - np.einsum('f,fij,j->fi', s, R, a0)


def quats(R):
    q = np.zeros((len(R), 4)); m = R
    for i, r in enumerate(m):
        t = np.trace(r)
        if t > 0: s = math.sqrt(t + 1) * 2; q[i] = [(r[2, 1] - r[1, 2]) / s, (r[0, 2] - r[2, 0]) / s, (r[1, 0] - r[0, 1]) / s, s / 4]
        else:
            k = int(np.argmax(np.diag(r))); a, b, c = k, (k + 1) % 3, (k + 2) % 3; s = math.sqrt(max(1e-12, 1 + r[a, a] - r[b, b] - r[c, c])) * 2; q[i, a] = s / 4; q[i, b] = (r[a, b] + r[b, a]) / s; q[i, c] = (r[a, c] + r[c, a]) / s; q[i, 3] = (r[c, b] - r[b, c]) / s
        if i and q[i] @ q[i - 1] < 0: q[i] = -q[i]
    return q / np.linalg.norm(q, axis=1, keepdims=True)


def build(out, clips, mats, ref, groups, tol=0.022, maxbones=260, tile=32, grid=12, minarea=2e-6, ppu=27.3, prefix='thalven', order=None):
    """clips: [(name, V (F, T, 3, 3), duration, loop)]; groups: list of triangle boundaries with a bone prefix each."""
    T = clips[0][1].shape[1]; R0 = clips[ref][1][0]
    sub = [np.unique(np.linspace(0, len(c[1]) - 1, max(4, min(len(c[1]), int(c[2] * 9)))).astype(int)) for c in clips]; S = np.concatenate([c[1][i] for c, i in zip(clips, sub)])          # (f, T, 3, 3)
    area = np.linalg.norm(np.cross(S[:, :, 1] - S[:, :, 0], S[:, :, 2] - S[:, :, 0]), axis=-1).max(0) / 2; live = np.where(area > minarea)[0]; lab = np.zeros(T, int)
    for g, (_, a, b) in enumerate(groups): lab[a:b] = g
    P = S[:, live].reshape(len(S), -1, 3).transpose(1, 0, 2); key = np.round(P.reshape(len(P), -1) * 1500).astype(np.int32); key = np.concatenate([key, np.repeat(lab[live], 3)[:, None]], 1)
    _, first, inv = np.unique(key.view(np.dtype((np.void, key.dtype.itemsize * key.shape[1]))).ravel(), return_index=True, return_inverse=True); U = P[first]                                # the vertices, by their whole path
    tri = inv.reshape(-1, 3); par = np.arange(len(U))
    def f(a):
        while par[a] != a: par[a] = par[par[a]]; a = par[a]
        return a
    for a, b, c in tri: par[f(b)] = f(a); par[f(c)] = f(a)
    root = np.array([f(i) for i in range(len(U))]); pieces = {}
    for i, r in enumerate(root): pieces.setdefault(r, []).append(i)
    vl = np.zeros(len(U), int); vl[tri.reshape(-1)] = np.repeat(lab[live], 3); C0 = R0[live].reshape(-1, 3)[first]; bone = -np.ones(len(U), int); bones = []
    size = {r: np.ptp(C0[p], 0).sum() * math.sqrt(len(p)) for r, p in pieces.items()}; todo = sorted(pieces, key=lambda r: -size[r]); UT = U.transpose(1, 0, 2)
    ids = {r: np.array(p) for r, p in pieces.items()}; pv = np.zeros(len(U), int); num = {r: k for k, r in enumerate(todo)}
    for r in todo: pv[ids[r]] = num[r]
    done = np.zeros(len(todo), bool); small = np.array([np.ptp(C0[ids[r]], 0).max() for r in todo])
    for k, r in enumerate(todo):
        if done[k]: continue
        A = ids[r]; g = vl[A[0]]
        for it in range(2):
            Rm, s, t = fit(C0[A], UT[:, A]); cand = np.where((bone < 0) & (vl == g))[0]; E = np.linalg.norm(np.einsum('f,fij,nj->fni', s, Rm, C0[cand]) + t[:, None] - UT[:, cand], axis=-1).max(0)
            worst = np.zeros(len(todo)); np.maximum.at(worst, pv[cand], E); limit = tol + 0.03 * np.clip(small, 0, .6) if len(bones) < maxbones else np.full(len(todo), 9.0)
            ok = np.where((worst <= limit) & ~done & np.isin(np.arange(len(todo)), pv[cand]))[0]; ok = np.union1d(ok, [k]); A = np.concatenate([ids[todo[q]] for q in ok])
            if it == 0 and len(A) > 6000: A = A[::2]
        A = np.concatenate([ids[todo[q]] for q in ok]); done[ok] = True; bone[A] = len(bones); bones.append((g, A))
    print(prefix, 'triangles', len(live), 'of', T, '| pieces', len(todo), '| bones', len(bones), [sum(1 for g, _ in bones if g == q) for q in range(len(groups))])
    # one motion a bone, over every frame of every clip
    full = lambda V, i: V[:, live].reshape(len(V), -1, 3)[:, first][:, i]
    centre = [C0[A].mean(0) for _, A in bones]; anim = []; err = 0
    for (n, V, d, loop) in clips:
        Vu = V[:, live].reshape(len(V), -1, 3)[:, first]; tr = []
        for (g, A), c in zip(bones, centre):
            Rm, s, t = fit(C0[A], Vu[:, A]); w = np.einsum('f,fij,j->fi', s, Rm, c) + t; q = quats(Rm); err = max(err, float(np.linalg.norm(np.einsum('f,fij,nj->fni', s, Rm, C0[A]) + t[:, None] - Vu[:, A], axis=-1).max()))
            if loop:                                       # the hair and the cloths come back to where they began
                m = max(2, len(V) // 4); e = np.zeros(len(V)); e[-m:] = np.linspace(0, 1, m) ** 2; w = w + e[:, None] * (w[0] - w[-1]); q0 = q[0] if q[0] @ q[-1] > 0 else -q[0]; q = q + e[:, None] * (q0 - q[-1]); q /= np.linalg.norm(q, axis=1, keepdims=True); s = s + e * (s[0] - s[-1])
            tr.append((w, q, s))
        anim.append((n, d, len(V), tr))
    print('  worst distance to the film', round(err, 3))
    # colours: near ones together, each a tile with the film's grain
    m = mats[live]; col = np.round(np.c_[m[:, :3] / 6, m[:, 3] * 12]).astype(int); u, ci = np.unique(col, axis=0, return_inverse=True); ci = ci.reshape(-1); w = np.bincount(ci, area[live]); N = grid * grid
    from scipy.cluster.vq import kmeans2
    if len(u) > N:
        rng = np.random.default_rng(3); seed = u[np.argsort(-w)[:N]].astype(float); cen = seed.copy(); ff = u * np.array([1, 1, 1, 2.2])
        cen = cen * np.array([1, 1, 1, 2.2])
        for _ in range(12):
            a = np.linalg.norm(ff[:, None] - cen[None], axis=-1).argmin(1)
            for q in range(N):
                h = a == q
                if h.any(): cen[q] = np.average(ff[h], axis=0, weights=w[h] + 1e-9)
        ci = a[ci]; pal = np.array([np.average(m[ci == q], axis=0, weights=area[live][ci == q] + 1e-9) if (ci == q).any() else [0, 0, 0, 0, 1] for q in range(N)])
    else: pal = np.array([m[ci == q].mean(0) for q in range(len(u))])
    W = grid * tile; tex = np.zeros((W, W, 4), np.uint8); glow = np.zeros((W, W, 4), np.uint8); tex[..., 3] = 255; glow[..., 3] = 255
    for q, p in enumerate(pal):
        r = np.random.default_rng(q * 77 + 5); fine = r.random((tile, tile)); wide = np.repeat(np.repeat(r.random((tile // 4, tile // 4)), 4, 0), 4, 1); g = .916 + .15 * fine + .064 * (wide - .4) + .12 * (r.integers(0, 64, (tile, tile)) == 3) - .045 * (r.integers(0, 8, (tile, tile)) == 2)
        if p[4] < .001: g[:] = 1
        lit = 1.18 + .30 * min(1, p[3])       # (the film lights its colours; the game only has the time of day)
        c = np.clip(p[None, None, :3] * g[..., None] * lit, 0, 255); y, x = divmod(q, grid); tex[y * tile:(y + 1) * tile, x * tile:(x + 1) * tile, :3] = c
        if p[3] > .05: glow[y * tile:(y + 1) * tile, x * tile:(x + 1) * tile, :3] = np.clip(c * min(1, .25 + p[3] * .9), 0, 255)
    # the mesh: flat faces
    t0 = R0[live]; a, b, c = t0[:, 0], t0[:, 1], t0[:, 2]; n = np.cross(b - a, c - a); ln = np.linalg.norm(n, axis=1, keepdims=True); n = np.where(ln > 1e-10, n / np.maximum(ln, 1e-10), [0, 1, 0]); l1 = np.linalg.norm(b - a, axis=1); dt = ((b - a) * (c - a)).sum(1) / np.maximum(l1, 1e-7); l2 = np.sqrt(np.maximum(0, ((c - a) ** 2).sum(1) - dt ** 2))
    uv = np.stack([np.zeros((len(t0), 2)), np.c_[l1, np.zeros(len(t0))], np.c_[dt, l2]], 1); uv -= uv.min(1, keepdims=True); px = uv * ppu; big = px.max((1, 2)); px *= np.minimum(1, (tile - 2) / np.maximum(big, 1e-6))[:, None, None]
    rng = np.random.default_rng(9); room = np.maximum(0, tile - 1.5 - px.max(1)); off = np.floor(rng.random((len(t0), 2)) * room) + .75; px = px + off[:, None]; px[..., 0] += (ci % grid)[:, None] * tile; px[..., 1] += (ci // grid)[:, None] * tile; uv = px / W
    jb = bone[tri][:, 0]; pos = t0.reshape(-1, 3); nor = np.repeat(n, 3, 0); M = np.concatenate([pos, nor, uv.reshape(-1, 2), np.repeat(jb, 3)[:, None]], 1).astype('<f4'); V, iv = np.unique(np.round(M, 5), axis=0, return_inverse=True); iv = iv.reshape(-1)
    bn = bytearray(); views, acc = [], []
    def put(x, typ, ct, mm=False, norm=False):
        while len(bn) % 4: bn.append(0)
        views.append({'buffer': 0, 'byteOffset': len(bn), 'byteLength': x.nbytes}); bn.extend(x.tobytes()); e = {'bufferView': len(views) - 1, 'componentType': ct, 'count': len(x), 'type': typ}
        if mm: e['min'], e['max'] = np.atleast_1d(x.min(0)).tolist(), np.atleast_1d(x.max(0)).tolist()
        if norm: e['normalized'] = True
        acc.append(e); return len(acc) - 1
    J4 = np.zeros((len(V), 4), np.uint8); J4[:, 0] = V[:, 8]; W4 = np.zeros((len(V), 4), np.uint8); W4[:, 0] = 255
    at = {'POSITION': put(V[:, :3].astype('<f4').copy(), 'VEC3', 5126, True), 'NORMAL': put(V[:, 3:6].astype('<f4').copy(), 'VEC3', 5126), 'TEXCOORD_0': put(V[:, 6:8].astype('<f4').copy(), 'VEC2', 5126), 'JOINTS_0': put(J4, 'VEC4', 5121), 'WEIGHTS_0': put(W4, 'VEC4', 5121, norm=True)}
    ix = put(iv.astype('<u4' if len(V) > 65535 else '<u2'), 'SCALAR', 5125 if len(V) > 65535 else 5123); names = []; cnt = {}
    for g, _ in bones: cnt[g] = cnt.get(g, 0) + 1; names.append(f'{groups[g][0]}_{cnt[g]:02d}')
    nodes = [{'name': 'base', 'children': list(range(1, len(bones) + 1))}] + [{'name': nm, 'translation': [round(float(x), 5) for x in c]} for nm, c in zip(names, centre)] + [{'name': prefix, 'mesh': 0, 'skin': 0}]
    ib = np.repeat(np.eye(4)[None], len(bones), 0); ib[:, :3, 3] = -np.array(centre); ibm = put(ib.transpose(0, 2, 1).reshape(-1, 16).astype('<f4').copy(), 'MAT4', 5126); an = []
    for (n, d, F, tr) in anim:
        ti = put(np.linspace(0, d, F).astype('<f4')[:, None].copy(), 'SCALAR', 5126, True); sm, ch = [], []
        for k, (w, q, s) in enumerate(tr):
            for path, x, typ in (('translation', w, 'VEC3'), ('rotation', q, 'VEC4'), ('scale', np.repeat(s[:, None], 3, 1), 'VEC3')):
                if path == 'scale' and np.abs(s - 1).max() < 0.03: continue
                sm.append({'input': ti, 'output': put(x.astype('<f4').copy(), typ, 5126), 'interpolation': 'LINEAR'}); ch.append({'sampler': len(sm) - 1, 'target': {'node': k + 1, 'path': path}})
        an.append({'name': n, 'samplers': sm, 'channels': ch})
    im = []
    for x in (tex, glow):
        b = io.BytesIO(); Image.fromarray(x[..., :3]).quantize(255, dither=0).save(b, 'PNG') if False else Image.fromarray(x[..., :3]).save(b, 'PNG')
        while len(bn) % 4: bn.append(0)
        views.append({'buffer': 0, 'byteOffset': len(bn), 'byteLength': len(b.getvalue())}); bn.extend(b.getvalue()); im.append({'bufferView': len(views) - 1, 'mimeType': 'image/png'})
    while len(bn) % 4: bn.append(0)
    g = {'asset': {'version': '2.0', 'generator': 'behemothmoon thalven_corps'}, 'scene': 0, 'scenes': [{'nodes': [0, len(nodes) - 1]}], 'nodes': nodes, 'skins': [{'joints': list(range(1, len(bones) + 1)), 'inverseBindMatrices': ibm, 'skeleton': 0}], 'meshes': [{'primitives': [{'attributes': at, 'indices': ix, 'material': 0}]}],
         'materials': [{'name': prefix, 'doubleSided': True, 'pbrMetallicRoughness': {'baseColorTexture': {'index': 0}, 'metallicFactor': 0, 'roughnessFactor': 1}, 'emissiveTexture': {'index': 1}, 'emissiveFactor': [1, 1, 1]}], 'textures': [{'source': 0}, {'source': 1}], 'images': im, 'animations': an, 'bufferViews': views, 'accessors': acc, 'buffers': [{'byteLength': len(bn)}]}
    js = json.dumps(g, separators=(',', ':')).encode(); js += b' ' * (-len(js) % 4); open(out, 'wb').write(struct.pack('<III', 0x46546C67, 2, 28 + len(js) + len(bn)) + struct.pack('<II', len(js), 0x4E4F534A) + js + struct.pack('<II', len(bn), 0x004E4942) + bytes(bn)); print('  written', round(os.path.getsize(out) / 1e6, 2), 'MB', len(V), 'vertices')
