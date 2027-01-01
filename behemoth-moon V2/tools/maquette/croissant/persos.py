"""Le mage et l'explorateur du Croissant : modèles Java du mod (pas de .glb), lus tels quels, avec leurs vraies animations."""
import re, math, functools, numpy as np
import blocs, maquette
J = blocs.ASSETS+'/../../java/dev/behemothmoon/client/model/'
SKINS = {'crescent_mage': ('CrescentMageModel','crescent_mage'), **{f'crescent_traveller_{i}': ('CrescentTravellerModel','crescent_traveller'+(f'_{i}' if i else '')) for i in range(4)}, 'crescent_cart': ('CrescentCartModel','crescent_cart')}
GESTES = dict(repos='IDLE', lancer='CAST', saluer='GREET', parler='TALK', marche='WALK', garde='GUARD', tirer='PULL')
n = lambda s: float(s.strip().rstrip('F'))
@functools.lru_cache(None)
def lire(c):
    t = open(J+c+'.java').read(); P = {}
    for m in re.finditer(r'PartDefinition (\w+) = (\w+)\.addOrReplaceChild\("(\w+)", CubeListBuilder\.create\(\)(.*?),\s*PartPose\.offsetAndRotation\(([^)]*)\)\)', t, re.S):
        B = [(list(map(n, a.split(','))), list(map(n, b.split(','))), n(d)) for a, b, d in re.findall(r'texOffs\(([^)]*)\)\.addBox\((.*?), new CubeDeformation\(([^)]*)\)', m[4])]
        P[m[1]] = (m[2], B, list(map(n, m[5].split(','))))
    A = {}
    for m in re.finditer(r'AnimationDefinition (\w+) = (.*?)\.build\(\);', t, re.S):
        A[m[1]] = [(q[0], q[1], [(n(k), list(map(n, v.split(',')))) for k, v in re.findall(r'Keyframe\(([\d.]+F), KeyframeAnimations\.\w+\(([^)]*)\)', q[2])]) for q in re.findall(r'addAnimation\("(\w+)", new AnimationChannel\(AnimationChannel\.Targets\.(\w+),(.*?)(?=\.addAnimation|\Z)', m[2], re.S)]
    w, h = map(int, re.search(r'LayerDefinition\.create\(mesh, (\d+), (\d+)\)', t).groups()); return P, A, w, h
def rot(x, y, z):
    c, s = math.cos, math.sin; X = np.array([[1,0,0],[0,c(x),-s(x)],[0,s(x),c(x)]]); Y = np.array([[c(y),0,s(y)],[0,1,0],[-s(y),0,c(y)]]); Z = np.array([[c(z),-s(z),0],[s(z),c(z),0],[0,0,1]]); return Z@Y@X
def a_l_instant(k, t):
    for (a, u), (b, v) in zip(k, k[1:]):
        if a <= t <= b: e = (t-a)/(b-a) if b > a else 0; return [p+(q-p)*e for p, q in zip(u, v)]
    return k[-1][1] if t > k[0][0] else k[0][1]
@functools.lru_cache(None)
def faces(nom, geste, t, yaw):
    c, tex = SKINS[nom]; P, A, W, H = lire(c); D = {}
    for p, cible, k in A.get(GESTES.get(geste, ''), []): D.setdefault(p, {})[cible] = a_l_instant(k, t)
    cache = {'sheathed_hilt'} if geste == 'garde' else {'sabre'}; M = {}; mort = set()
    def monde(p):
        if p == 'root': return np.eye(4)
        if p not in M:
            par, _, (x,y,z,a,b,g) = P[p]; d = D.get(p, {}); r = d.get('ROTATION', [0,0,0]); q = d.get('POSITION', [0,0,0]); m = np.eye(4)
            m[:3,:3] = rot(a+math.radians(r[0]), b+math.radians(r[1]), g+math.radians(r[2])); m[:3,3] = (x+q[0], y-q[1], z+q[2]); M[p] = monde(par)@m
        return M[p]
    o = []; cy, sy = math.cos(math.radians(-yaw)), math.sin(math.radians(-yaw)); E = W/16, H/16
    for p, (par, B, _) in P.items():
        q = p; vu = True
        while q != 'root': vu &= q not in cache; q = P[q][0]
        if not vu: continue
        for (u, v), (x,y,z,w,h,d), i in B:
            x0,y0,z0,x1,y1,z1 = x-i,y-i,z-i,x+w+i,y+h+i,z+d+i
            V = [(x0,y0,z0),(x1,y0,z0),(x1,y1,z0),(x0,y1,z0),(x0,y0,z1),(x1,y0,z1),(x1,y1,z1),(x0,y1,z1)]; S = []
            for s in V: a = monde(p)@np.array([*s,1]); X, Y, Z = a[0], 24-a[1], -a[2]; S.append((X*cy+Z*sy+8, Y, -X*sy+Z*cy+8))        # le modèle regarde -z : on le tourne vers le sud
            f = [u, u+d, u+d+w, u+d+2*w, u+2*d+w, u+2*d+2*w]; g = [v, v+d, v+d+h]
            for ix, a, b, e, j in (((5,4,0,1),f[1],g[0],f[2],g[1]),((2,3,7,6),f[2],g[1],f[3],g[0]),((0,4,7,3),f[0],g[1],f[1],g[2]),((1,0,3,2),f[1],g[1],f[2],g[2]),((5,1,2,6),f[2],g[1],f[4],g[2]),((4,5,6,7),f[4],g[1],f[5],g[2])):
                uv = ((e,b),(a,b),(a,j),(e,j)); v4 = [(tuple(S[k]), r[0]/E[0], r[1]/E[1]) for k, r in zip(ix, uv)]
                p0, p1, p2 = (np.array(v4[k][0]) for k in (0,1,2)); N = np.cross(p1-p0, p2-p0); l = np.linalg.norm(N)
                if l < 1e-6: continue
                N = N/l; c0 = np.mean([np.array(s) for s in S], 0)
                if np.dot(N, p0-c0) < 0: N = -N; v4 = v4[::-1]
                o.append(dict(v=v4, t='entite:'+tex, d=blocs.dir_de(tuple(N)), plat=False, n=tuple(N), cull=None, lum=0, ombre=True, rt='cutout'))
    return tuple(o)
def installer():
    if hasattr(blocs, '_sans_perso'): return
    import glb, os; ch = glb.charge; N = os.path.dirname(os.path.realpath(__file__))+'/nouveaux/assets/behemothmoon/creatures/'
    glb.charge = lambda f: ch(N+os.path.basename(f) if os.path.exists(N+os.path.basename(f)) else f)        # Thalven libéré avec ses deux gestes nouveaux
    blocs._sans_perso = blocs.etat; im = blocs.image
    def etat(e):
        if not e.startswith('pnj:crescent_'): return blocs._sans_perso(e)
        m, p = blocs.lire(e); return faces(m[4:], p.get('geste','repos'), float(p.get('t',0)), float(p.get('yaw',0)))
    def image(nom, *a, **k):
        from PIL import Image
        return Image.open(f'{blocs.ASSETS}/behemothmoon/textures/entity/{nom[7:]}.png').convert('RGBA') if nom.startswith('entite:') else im(nom, *a, **k)
    blocs.etat = etat; blocs.image = image
    maquette.LANG.update({'entity.behemothmoon.crescent_mage': 'Mage du Croissant', 'entity.behemothmoon.crescent_cart': 'Brouette des explorateurs', **{f'entity.behemothmoon.crescent_traveller_{i}': 'Explorateur du Croissant' for i in range(4)}})
