"""Lecture d'un modèle .glb du mod (meuble, habitant, bête) dans une pose donnée → triangles."""
import json, struct, io, functools
import numpy as np
from PIL import Image
CT = {5120: 'i1', 5121: 'u1', 5122: 'i2', 5123: 'u2', 5125: 'u4', 5126: 'f4'}; N = {'SCALAR': 1, 'VEC2': 2, 'VEC3': 3, 'VEC4': 4, 'MAT4': 16}

@functools.lru_cache(None)
def charge(f):
    b = open(f, 'rb').read(); n = struct.unpack('<I', b[12:16])[0]; J = json.loads(b[20:20+n]); return J, b[28+n:]
def acces(J, B, i):
    a = J['accessors'][i]; v = J['bufferViews'][a['bufferView']]; t = np.dtype('<'+CT[a['componentType']]); k = N[a['type']]; o = v.get('byteOffset',0)+a.get('byteOffset',0); s = v.get('byteStride') or t.itemsize*k
    if s == t.itemsize*k: r = np.frombuffer(B, t, a['count']*k, o).reshape(-1, k)
    else: r = np.stack([np.frombuffer(B, t, k, o+j*s) for j in range(a['count'])])
    r = r.astype('f8')
    if a.get('normalized'): r /= np.iinfo(t).max
    return r
def mat(t, q, s):
    x,y,z,w = q; R = np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
    M = np.eye(4); M[:3,:3] = R*np.array(s); M[:3,3] = t; return M
@functools.lru_cache(None)
def pose(f, clip=None, t=None):
    """[(9 sommets xyz, uv, indice d'image)] ; t=None : fin du geste"""
    J, B = charge(f); T = [dict(translation=n.get('translation',[0,0,0]), rotation=n.get('rotation',[0,0,0,1]), scale=n.get('scale',[1,1,1])) for n in J['nodes']]
    for a in J.get('animations', []):
        if a['name'] != clip: continue
        for c in a['channels']:
            p = c['target']['path']
            if p == 'weights': continue
            s = a['samplers'][c['sampler']]; k = acces(J,B,s['input'])[:,0]; v = acces(J,B,s['output']); u = k[-1] if t is None else min(t, k[-1])
            i = int(np.searchsorted(k, u, 'right'))-1; i = max(0, min(i, len(k)-1)); r = v[i]
            if s.get('interpolation','LINEAR') == 'LINEAR' and i+1 < len(k) and u > k[i]:
                w = v[i+1] if p != 'rotation' or np.dot(v[i],v[i+1]) >= 0 else -v[i+1]; e = (u-k[i])/(k[i+1]-k[i]); r = v[i]*(1-e)+w*e
            T[c['target']['node']][p] = r/np.linalg.norm(r) if p == 'rotation' else r
    M = [None]*len(T); par = {c: i for i, n in enumerate(J['nodes']) for c in n.get('children', [])}
    def monde(i):
        if M[i] is None:
            n = J['nodes'][i]; l = np.array(n['matrix']).reshape(4,4).T if 'matrix' in n else mat(T[i]['translation'], T[i]['rotation'], T[i]['scale']); M[i] = monde(par[i])@l if i in par else l
        return M[i]
    out = []
    for i, n in enumerate(J['nodes']):
        if 'mesh' not in n: continue
        for p in J['meshes'][n['mesh']]['primitives']:
            A = p['attributes']; P = np.c_[acces(J,B,A['POSITION']), np.ones(J['accessors'][A['POSITION']]['count'])]
            if 'skin' in n:
                S = J['skins'][n['skin']]; I = acces(J,B,S['inverseBindMatrices']).reshape(-1,4,4).transpose(0,2,1); G = np.stack([monde(j)@I[k] for k, j in enumerate(S['joints'])])
                W = acces(J,B,A['WEIGHTS_0']); W = W/W.sum(1, keepdims=True); K = acces(J,B,A['JOINTS_0']).astype(int); P = np.einsum('vk,vkij,vj->vi', W, G[K], P)
            else: P = P@monde(i).T
            ix = acces(J,B,p['indices'])[:,0].astype(int); m = J['materials'][p['material']].get('pbrMetallicRoughness', {}); tx = m.get('baseColorTexture')
            if tx is None or 'TEXCOORD_0' not in A:                     # pièce d'une seule couleur
                uv = np.full((len(P),2), .5); im = ('uni', *(int(round(255*max(0,min(1,c))**(1/2.2))) for c in m.get('baseColorFactor',[1,1,1,1])[:3]))
            else: uv = acces(J,B,A['TEXCOORD_0']); im = J['textures'][tx['index']]['source']
            for a in range(0, len(ix), 3): out.append((P[ix[a:a+3],:3], uv[ix[a:a+3]], im))
    return out
@functools.lru_cache(None)
def image(f, i, maxi=512):
    if isinstance(i, tuple): return Image.new('RGBA', (4,4), i[1:]+(255,))
    J, B = charge(f); v = J['bufferViews'][J['images'][i]['bufferView']]; o = v.get('byteOffset',0); im = Image.open(io.BytesIO(B[o:o+v['byteLength']])).convert('RGBA')
    return im.resize((maxi, im.height*maxi//im.width), 0) if im.width > maxi else im
