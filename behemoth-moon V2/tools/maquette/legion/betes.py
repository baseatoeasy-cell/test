"""Ce que l'outil commun ne sait pas lire : Varkhûn (modèle GeckoLib, cubes et animations) et les soldats désarmés (même modèle, os de l'arme réduits à rien : pnj:lancier_nu)."""
import json, copy, functools, numpy as np
from PIL import Image
import glb, blocs, maquette
A = blocs.ASSETS+'/behemothmoon'; ARMES = ('lance','arc','fleche','etui','epee','pavois','dague','volume-1','volume1','runes-1','runes1','reliure','outil')
_charge, _pose, _image = glb.charge, glb.pose, glb.image
@functools.lru_cache(None)
def charge(f):
    if not f.endswith('_nu.glb'): return _charge(f)
    J, B = _charge(f.replace('_nu.glb','.glb')); J = copy.deepcopy(J); K = {i for i, n in enumerate(J['nodes']) if n.get('name') in ARMES}
    for i in K: J['nodes'][i]['scale'] = [1e-4]*3
    for a in J.get('animations', []): a['channels'] = [c for c in a['channels'] if not (c['target'].get('node') in K and c['target']['path'] == 'scale')]
    return J, B
glb.charge = charge
def R(ax, d):
    a = np.radians(d); c, s = np.cos(a), np.sin(a); M = np.eye(4); i, j = {'x':(1,2),'y':(2,0),'z':(0,1)}[ax]; M[i,i] = M[j,j] = c; M[i,j] = -s; M[j,i] = s; return M
def Tr(v): M = np.eye(4); M[:3,3] = v; return M
def autour(p, r): return Tr(p)@R('z', r[2])@R('y', r[1])@R('x', r[0])@Tr([-c for c in p])
def cle(v, t):
    """valeur d'une piste d'animation à l'instant t"""
    if not isinstance(v, dict): return [float(c) for c in (v if isinstance(v, list) else [v]*3)]
    g = lambda q: [float(c) for c in (q.get('vector', q.get('post', q.get('pre'))) if isinstance(q, dict) else q)]
    if 'vector' in v: return g(v)
    K = sorted((float(k), g(q)) for k, q in v.items()); a = [k for k in K if k[0] <= t] or K[:1]; b = [k for k in K if k[0] > t] or K[-1:]
    if b[0][0] <= a[-1][0]: return a[-1][1]
    w = (t-a[-1][0])/(b[0][0]-a[-1][0]); return [x*(1-w)+y*w for x, y in zip(a[-1][1], b[0][1])]
def gecko(nom, geste, t):
    g = json.load(open(f'{A}/geo/{nom}.geo.json'))['minecraft:geometry'][0]; an = json.load(open(f'{A}/animations/{nom}.animation.json'))['animations'].get(f'animation.{nom}.{geste}', {}).get('bones', {})
    W, H = g['description']['texture_width'], g['description']['texture_height']; B = {b['name']: b for b in g['bones']}; M = {}; o = []
    f = lambda p: [-p[0], p[1], p[2]]                                # GeckoLib retourne l'axe x, et les angles x et y
    def mat(n):
        if n not in M:
            b = B[n]; a = an.get(n, {}); p = f(b.get('pivot',[0,0,0])); r = np.array(b.get('rotation',[0,0,0]), float)+np.array(cle(a['rotation'],t) if 'rotation' in a else [0,0,0]); d = f(cle(a['position'],t) if 'position' in a else [0,0,0]); e = cle(a['scale'],t) if 'scale' in a else [1,1,1]
            L = Tr(d)@Tr(p)@R('z', r[2])@R('y', -r[1])@R('x', -r[0])@np.diag([*e,1])@Tr([-c for c in p]); M[n] = mat(b['parent'])@L if b.get('parent') else L
        return M[n]
    for b in g['bones']:
        for c in b.get('cubes', []):
            s = c['size']; i = c.get('inflate', 0); x0, y0, z0 = -(c['origin'][0]+s[0])-i, c['origin'][1]-i, c['origin'][2]-i; x1, y1, z1 = x0+s[0]+2*i, y0+s[1]+2*i, z0+s[2]+2*i
            m = mat(b['name'])
            if 'rotation' in c: r = c['rotation']; m = m@autour(f(c.get('pivot',[0,0,0])), (-r[0], -r[1], r[2]))
            F = dict(north=((x1,y1,z0),(x0,y1,z0),(x0,y0,z0),(x1,y0,z0)), south=((x0,y1,z1),(x1,y1,z1),(x1,y0,z1),(x0,y0,z1)), west=((x0,y1,z0),(x0,y1,z1),(x0,y0,z1),(x0,y0,z0)), east=((x1,y1,z1),(x1,y1,z0),(x1,y0,z0),(x1,y0,z1)), up=((x1,y1,z1),(x0,y1,z1),(x0,y1,z0),(x1,y1,z0)), down=((x1,y0,z0),(x0,y0,z0),(x0,y0,z1),(x1,y0,z1)))
            if not isinstance(c.get('uv'), dict): continue
            for k, q in c['uv'].items():
                (u, v), (w, h) = q['uv'], q['uv_size']; P = (m@np.c_[np.array(F[k],float), np.ones(4)].T).T[:,:3]/16; UV = np.array(((u,v),(u+w,v),(u+w,v+h),(u,v+h)))/(W,H)
                if k in ('west','east') or 1: P, UV = P[::-1], UV[::-1]
                o += [(P[[0,1,2]], UV[[0,1,2]], 0), (P[[0,2,3]], UV[[0,2,3]], 0)]
    return o
@functools.lru_cache(None)
def pose(f, clip=None, t=None):
    n = f.split('/')[-1][:-4]; return gecko(n, clip, t or 0) if n == 'varkhun' else _pose(f, clip, t)
@functools.lru_cache(None)
def image(f, i, maxi=512):
    if not f.endswith('varkhun.glb'): return _image(f, i, maxi)
    return Image.open(f'{A}/textures/entity/varkhun.png').convert('RGBA').resize((1024,512), Image.LANCZOS)
glb.pose, glb.image = pose, image
_nom = maquette.nom
def nom(e): return _nom(e.replace('_nu[','[').replace('garde_','garde_'))+' (désarmé)' if '_nu[' in e else _nom(e)
maquette.nom = nom
