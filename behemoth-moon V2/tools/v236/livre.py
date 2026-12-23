"""v2.36.0 - the Keeper's book: the turning leaf's two faces lay at the very same place (they flickered into one another,
the mod draws both sides) and rested exactly on the pages. The faces are set apart by a hair and the leaf rests above."""
import os, sys, json
import numpy as np
H = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(H, '..', 'glb'))
import slim, probe
P = os.path.join(H, '..', '..', 'src/main/resources/assets/behemothmoon/creatures/pupitre_des_memoires.glb')

def ray(m, clip, t, eps=0.0):
    V = m.verts(clip, t); j, b = m.j, m.b
    I = slim.acc(j, b, j['meshes'][0]['primitives'][0]['indices'])[:, 0].astype(int).reshape(-1, 3)
    jo = slim.acc(j, b, j['meshes'][0]['primitives'][0]['attributes']['JOINTS_0']).astype(int)[:, 0]
    leaf = np.array([m.names[k].startswith('folio') for k in j['skins'][0]['joints']])[jo]
    T = V[I]; lf = leaf[I].all(1); S, L = T[~lf], T[lf]
    out = []
    for tri in L:
        for w in ((1/3, 1/3, 1/3), (.6, .2, .2), (.2, .6, .2), (.2, .2, .6)):
            p = w[0]*tri[0]+w[1]*tri[1]+w[2]*tri[2]
            a, b2, c = S[:, 0], S[:, 1], S[:, 2]
            d = (b2[:, 0]-a[:, 0])*(c[:, 2]-a[:, 2])-(c[:, 0]-a[:, 0])*(b2[:, 2]-a[:, 2]); ok = np.abs(d) > 1e-9; d = np.where(ok, d, 1)
            u = ((p[0]-a[:, 0])*(c[:, 2]-a[:, 2])-(c[:, 0]-a[:, 0])*(p[2]-a[:, 2]))/d; v = ((b2[:, 0]-a[:, 0])*(p[2]-a[:, 2])-(p[0]-a[:, 0])*(b2[:, 2]-a[:, 2]))/d
            h = ok & (u >= 0) & (v >= 0) & (u+v <= 1)
            if h.any():
                y = (a[:, 1]+u*(b2[:, 1]-a[:, 1])+v*(c[:, 1]-a[:, 1]))[h]; out.append(p[1]-y.max())
    return np.array(out)

def lift(j, up=0.004):
    n = j['nodes']; kids = [i for i, x in enumerate(n) if x.get('name', '').startswith('folio')]
    n.append({'name': 'feuille', 'translation': [0, up, -up * 0.2], 'children': kids}); base = next(x for x in n if x.get('name') == 'base')
    base['children'] = [c for c in base['children'] if c not in kids] + [len(n) - 1]


def part_faces(gap=0.002):
    j, b = slim.load(P)
    if j['asset'].get('extras', {}).get('leaf'):
        return print('already done')
    a = j['meshes'][0]['primitives'][0]['attributes']; ac = j['accessors'][a['POSITION']]; bv = j['bufferViews'][ac['bufferView']]
    pos = slim.acc(j, b, a['POSITION']).astype(np.float32).copy(); nor = slim.acc(j, b, a['NORMAL']); jo = slim.acc(j, b, a['JOINTS_0']).astype(int)[:, 0]
    k = [j['nodes'][x]['name'].startswith('folio') for x in j['skins'][0]['joints']]
    for i in range(len(pos)):
        if k[jo[i]]:
            pos[i] += nor[i] * gap
    assert bv.get('byteStride', 12) == 12
    o = bv.get('byteOffset', 0) + ac.get('byteOffset', 0); raw = bytearray(b); raw[o:o+pos.nbytes] = pos.tobytes()
    j['asset'].setdefault('extras', {})['leaf'] = 1
    lift(j)
    import struct
    js = json.dumps(j, separators=(',', ':')).encode(); js += b' ' * (-len(js) % 4); raw += b'\0' * (-len(raw) % 4)
    open(P, 'wb').write(struct.pack('<III', 0x46546C67, 2, 28+len(js)+len(raw)) + struct.pack('<II', len(js), 0x4E4F534A) + js + struct.pack('<II', len(raw), 0x004E4942) + bytes(raw))


if __name__ == '__main__':
    part_faces()
    m = probe.M(P)
    for c in m.clips:
        d = m.dur(c); r = [ray(m, c, t) for t in np.linspace(0, d, 9)]
        print(c, round(d, 2), 'clearance min per moment', [round(float(x.min()), 4) if len(x) else None for x in r])
