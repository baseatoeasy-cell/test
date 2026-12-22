"""v2.35.0 - makes a GLB lighter without touching its look: keys that the neighbours already give (LINEAR / slerp) are
dropped within a tolerance, rotations are kept as normalised shorts (the mod's reader and glTF both know them), key times
are shared. The mesh and the textures are copied byte for byte. clips_from: the clips are the ones of another model of
the same skeleton (same nodes, same order), which the game then reads from that model (asset.extras.clips).

  python slim.py in.glb out.glb [--rot 0.03] [--pos 0.0004] [--clips-from NAME reference.glb] [--drop-images]
"""
import json, struct, sys, argparse
import numpy as np

CT = {5120: 'i1', 5121: 'u1', 5122: '<i2', 5123: '<u2', 5125: '<u4', 5126: '<f4'}
NC = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4, 'MAT4': 16}


def load(p):
    b = open(p, 'rb').read()
    n = struct.unpack('<I', b[12:16])[0]
    return json.loads(b[20:20 + n]), b[20 + n + 8:]


def acc(j, bn, i):
    a = j['accessors'][i]; bv = j['bufferViews'][a['bufferView']]
    dt = np.dtype(CT[a['componentType']]); nc = NC[a['type']]
    off = bv.get('byteOffset', 0) + a.get('byteOffset', 0); st = bv.get('byteStride', 0) or dt.itemsize * nc
    if st == dt.itemsize * nc:
        v = np.frombuffer(bn, dt, a['count'] * nc, off).reshape(a['count'], nc)
    else:
        v = np.stack([np.frombuffer(bn, dt, nc, off + k * st) for k in range(a['count'])])
    if a.get('normalized'):
        v = np.maximum(v / np.iinfo(dt).max, -1.0)
    return v


def lerp(v, a, b, t, i, rot):
    f = ((t[i] - t[a]) / max(1e-9, t[b] - t[a]))[:, None]
    if not rot:
        return v[a] + (v[b] - v[a]) * f
    p, q = v[a], v[b]
    d = float(p @ q)
    if d < 0:
        q, d = -q, -d
    if d > 0.99995:
        r = p + (q - p) * f
    else:
        th = np.arccos(min(1.0, d)); r = (np.sin((1 - f) * th) * p + np.sin(f * th) * q) / np.sin(th)
    return r / np.linalg.norm(r, axis=1, keepdims=True)


def err(v, w, rot):
    if rot:
        return 2 * np.arccos(np.clip(np.abs((v * w).sum(1)), 0, 1))
    return np.abs(v - w).max(1)


def keep(t, v, tol, rot):
    """Indices of the keys to keep (greedy, from the coarsest: Douglas-Peucker along time)."""
    n = len(t); out = {0, n - 1}; st = [(0, n - 1)]
    while st:
        a, b = st.pop()
        if b - a < 2:
            continue
        i = np.arange(a + 1, b)
        e = err(v[i], lerp(v, a, b, t, i, rot), rot); k = int(e.argmax())
        if e[k] > tol:
            m = a + 1 + k; out.add(m); st += [(a, m), (m, b)]
    return sorted(out)


def slim(src, dst, rot=0.03, pos=0.0004, clips_from=None, ref=None):
    j, bn = load(src)
    out = bytearray(); views = []; accs = []; cache = {}

    def put(arr, typ, comp, norm=False, target=None, mm=False):
        raw = arr.tobytes(); key = (raw, typ, comp)
        if key in cache:
            return cache[key]
        while len(out) % 4:
            out.append(0)
        views.append({'buffer': 0, 'byteOffset': len(out), 'byteLength': len(raw), **({'target': target} if target else {})}); out.extend(raw)
        a = {'bufferView': len(views) - 1, 'componentType': comp, 'count': len(arr), 'type': typ}
        if norm:
            a['normalized'] = True
        if mm:
            f = arr.reshape(len(arr), -1).astype(float); a['min'] = f.min(0).tolist(); a['max'] = f.max(0).tolist()
        accs.append(a); cache[key] = len(accs) - 1
        return cache[key]

    def copy(i, target=None):
        a = j['accessors'][i]; bv = j['bufferViews'][a['bufferView']]
        dt = np.dtype(CT[a['componentType']]); v = acc(j, bn, i) if not a.get('normalized') else None
        if v is None:
            b2 = dict(a); b2.pop('normalized'); j['accessors'][i] = b2; v = acc(j, bn, i); j['accessors'][i] = a
        k = put(np.ascontiguousarray(v), a['type'], a['componentType'], a.get('normalized', False), target, 'min' in a)
        return k

    for m in j['meshes']:
        for p in m['primitives']:
            p['attributes'] = {k: copy(i, 34962) for k, i in p['attributes'].items()}
            if 'indices' in p:
                p['indices'] = copy(p['indices'], 34963)
            for t in p.get('targets', []):
                for k in t:
                    t[k] = copy(t[k])
    for s in j.get('skins', []):
        if 'inverseBindMatrices' in s:
            s['inverseBindMatrices'] = copy(s['inverseBindMatrices'])
    keys = [0, 0]
    if clips_from:
        j.pop('animations', None)
        j.setdefault('asset', {}).setdefault('extras', {})['clips'] = clips_from
        if ref:
            r, rb = load(ref)
            assert [n.get('name') for n in r['nodes']] == [n.get('name') for n in j['nodes']], 'different skeletons'
    else:
        for a in j.get('animations', []):
            ch2, sm2 = [], []
            dur = max(float(acc(j, bn, s['input']).max()) for s in a['samplers'])
            longest = False
            for c in a['channels']:
                s = a['samplers'][c['sampler']]; t = acc(j, bn, s['input'])[:, 0].astype(float); v = acc(j, bn, s['output']).astype(float)
                path = c['target']['path']; step = s.get('interpolation') == 'STEP'; r = path == 'rotation'
                keys[0] += len(t)
                if step or path == 'weights' or len(t) < 3:
                    k = list(range(len(t)))
                else:
                    if r:
                        v = v / np.linalg.norm(v, axis=1, keepdims=True)
                    k = keep(t, v, np.radians(rot) if r else pos if path == 'translation' else 0.0005, r)
                node = j['nodes'][c['target']['node']]
                rest = np.array(node.get(path, {'translation': [0, 0, 0], 'rotation': [0, 0, 0, 1], 'scale': [1, 1, 1]}.get(path, [0])), float)
                if path != 'weights' and len(k) == 2 and err(v[k], np.repeat(v[k][:1], 2, 0), r).max() < (np.radians(rot) if r else pos):
                    # a still channel: one key, or none when it is the rest pose
                    if err(v[k][:1], rest[None], r).max() < (np.radians(rot) if r else pos):
                        continue
                    k = [0]
                keys[1] += len(k)
                longest |= abs(t[k[-1]] - dur) < 1e-5
                ti = put(np.ascontiguousarray(t[k].astype('<f4')), 'SCALAR', 5126, mm=True)
                if r:
                    oi = put(np.ascontiguousarray(np.round(np.clip(v[k], -1, 1) * 32767).astype('<i2')), 'VEC4', 5122, True)
                else:
                    oi = put(np.ascontiguousarray(v[k].astype('<f4')), j['accessors'][s['output']]['type'], 5126)
                sm2.append({'input': ti, 'output': oi, 'interpolation': s.get('interpolation', 'LINEAR')})
                ch2.append({'sampler': len(sm2) - 1, 'target': c['target']})
            if not longest:   # keep the clip's length (it is read from its last key)
                n0 = a['channels'][0]['target']['node']; node = j['nodes'][n0]
                tr = np.array([node.get('scale', [1, 1, 1])] * 2, '<f4')
                sm2.append({'input': put(np.array([0, dur], '<f4'), 'SCALAR', 5126, mm=True), 'output': put(tr, 'VEC3', 5126), 'interpolation': 'LINEAR'})
                if any(c['target']['node'] == n0 and c['target']['path'] == 'scale' for c in ch2):
                    raise SystemExit('no free channel for the length of ' + a['name'])
                ch2.append({'sampler': len(sm2) - 1, 'target': {'node': n0, 'path': 'scale'}})
            a['channels'], a['samplers'] = ch2, sm2
    for im in j.get('images', []):
        bv = j['bufferViews'][im['bufferView']]; raw = bn[bv.get('byteOffset', 0):bv.get('byteOffset', 0) + bv['byteLength']]
        while len(out) % 4:
            out.append(0)
        views.append({'buffer': 0, 'byteOffset': len(out), 'byteLength': len(raw)}); out.extend(raw); im['bufferView'] = len(views) - 1
    while len(out) % 4:
        out.append(0)
    j['bufferViews'], j['accessors'], j['buffers'] = views, accs, [{'byteLength': len(out)}]
    js = json.dumps(j, separators=(',', ':')).encode(); js += b' ' * (-len(js) % 4)
    with open(dst, 'wb') as f:
        f.write(struct.pack('<III', 0x46546C67, 2, 28 + len(js) + len(out)) + struct.pack('<II', len(js), 0x4E4F534A) + js + struct.pack('<II', len(out), 0x004E4942) + bytes(out))
    print(dst.split('/')[-1], f'keys {keys[0]} -> {keys[1]}, {len(out) / 1e6:.2f} MB')


def skin(dst, base, pngs):
    """A model that wears another one's body in its own textures (pngs: in the order of the base's glTF textures)."""
    out = bytearray(); views = []
    for p in pngs:
        raw = p if isinstance(p, bytes) else open(p, 'rb').read()
        views.append({'buffer': 0, 'byteOffset': len(out), 'byteLength': len(raw)}); out.extend(raw)
        while len(out) % 4:
            out.append(0)
    j = {'asset': {'version': '2.0', 'extras': {'base': base}}, 'nodes': [], 'meshes': [], 'images': [{'bufferView': i, 'mimeType': 'image/png'} for i in range(len(pngs))],
         'textures': [{'source': i} for i in range(len(pngs))], 'bufferViews': views, 'accessors': [], 'buffers': [{'byteLength': len(out)}]}
    js = json.dumps(j, separators=(',', ':')).encode(); js += b' ' * (-len(js) % 4)
    with open(dst, 'wb') as f:
        f.write(struct.pack('<III', 0x46546C67, 2, 28 + len(js) + len(out)) + struct.pack('<II', len(js), 0x4E4F534A) + js + struct.pack('<II', len(out), 0x004E4942) + bytes(out))
    print(dst.split('/')[-1], 'wears', base, f'{len(out) / 1e6:.2f} MB')


def images(p):
    """The PNGs of a GLB, by glTF texture index."""
    j, bn = load(p); r = []
    for t in j['textures']:
        bv = j['bufferViews'][j['images'][t['source']]['bufferView']]; o = bv.get('byteOffset', 0); r.append(bn[o:o + bv['byteLength']])
    return r


if __name__ == '__main__':
    ap = argparse.ArgumentParser(); ap.add_argument('src'); ap.add_argument('dst'); ap.add_argument('--rot', type=float, default=0.03)
    ap.add_argument('--pos', type=float, default=0.0004); ap.add_argument('--clips-from', nargs=2)
    a = ap.parse_args()
    slim(a.src, a.dst, a.rot, a.pos, *(a.clips_from or (None, None)))
