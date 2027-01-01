"""Deux gestes de plus pour Thalven libéré : « voyageur.marche » (boucle de 1,2 s) et « voyageur.baton » (coup de bâton, 1,1 s).
Le squelette n'a pas d'articulations liées (151 os côte à côte) : on tourne chaque groupe d'os autour de la hanche ou de l'épaule, à partir de la pose de repos.
python3 croissant/thalven_gestes.py : lit creatures/thalven_voyageur.glb du mod, écrit nouveaux/assets/behemothmoon/creatures/thalven_voyageur.glb (même modèle, deux gestes en plus)."""
import json, struct, os, sys, math, numpy as np
ICI = os.path.dirname(os.path.realpath(__file__)); sys.path.insert(0, os.path.dirname(ICI))
import glb, blocs
SRC = f'{blocs.ASSETS}/behemothmoon/creatures/thalven_voyageur.glb'; DST = ICI+'/nouveaux/assets/behemothmoon/creatures/thalven_voyageur.glb'
JD, JG, PD, PG = {14,33}, {13,28,30,31,32}, {25}, {26,36}                     # jambes et pieds, droite (x > 0) et gauche
BATON, BRAS = {45,49,54,57,58,59,60}, {16,23}; BRASG = {27,21,34,50,63}
HD, HG, ED, EG = (.14,.72,0), (-.11,.72,.08), (.24,1.66,-.06), (-.18,1.62,.16); MAIN = (.51,1.4,.28)
def T(x, y, z): m = np.eye(4); m[:3,3] = x, y, z; return m
def R(axe, d):
    c, s = math.cos(math.radians(d)), math.sin(math.radians(d)); m = np.eye(4); i, j = dict(x=(1,2), y=(2,0), z=(0,1))[axe]; m[i,i] = m[j,j] = c; m[i,j] = -s; m[j,i] = s; return m
def autour(p, *r):
    m = T(*p)
    for q in r: m = m@q
    return m@T(*(-c for c in p))
def quat(m):
    w = math.sqrt(max(0, 1+m[0,0]+m[1,1]+m[2,2]))/2
    if w > 1e-3: q = [(m[2,1]-m[1,2])/(4*w), (m[0,2]-m[2,0])/(4*w), (m[1,0]-m[0,1])/(4*w), w]
    else:
        i = int(np.argmax([m[0,0],m[1,1],m[2,2]])); j, k = (i+1)%3, (i+2)%3; s = math.sqrt(1+m[i,i]-m[j,j]-m[k,k])*2; q = [0]*4; q[i] = s/4; q[j] = (m[j,i]+m[i,j])/s; q[k] = (m[k,i]+m[i,k])/s; q[3] = (m[k,j]-m[j,k])/s
    return np.array(q)/np.linalg.norm(q)
def marche(t):
    """t de 0 à 1 ; jambes opposées, le bâton avance avec la jambe gauche, le manteau suit"""
    a = 2*math.pi*t; s = math.sin(a); corps = T(0, .022*abs(math.cos(a))-.018, 0)@autour((0,.9,0), R('x', 2.5), R('y', 3*s))
    def jambe(h, k, pied):
        m = autour(h, R('x', -20*k)); leve = max(0, math.cos(a)*(1 if h is HD else -1))*.045      # la jambe qui revient vers l'avant se lève
        return T(0, leve, 0)@(m@autour((h[0], .1, h[2]), R('x', 9*k)) if pied else m)
    b = corps@autour(ED, R('x', 7*s)); return dict(corps=corps, jd=jambe(HD, s, False), pd=jambe(HD, s, True), jg=jambe(HG, -s, False), pg=jambe(HG, -s, True), bras=b, baton=T(0, .055*max(0, s), 0)@b@autour(MAIN, R('x', -5*s)), brasg=corps@autour(EG, R('x', -13*s)), bas=corps@autour((0,1,0), R('x', -3*s), R('z', 1.5*math.cos(a))))
CLES = [(0,(0,0,0,0,0)), (.22,(-38,-12,-12,-3,0)), (.4,(-62,-24,-20,-5,0)), (.52,(-8,48,14,7,.1)), (.6,(4,66,18,9,.13)), (.74,(2,60,15,8,.12)), (1.1,(0,0,0,0,0))]
def baton(t):
    """bras levé, bâton en arrière, puis le coup : (bras, bâton, torsion du corps, buste, pas en avant)"""
    for (a, u), (b, v) in zip(CLES, CLES[1:]):
        if a <= t <= b+1e-9: e = (t-a)/(b-a); e = e*e*(3-2*e); k = [p+(q-p)*e for p, q in zip(u, v)]; break
    br, ba, to, bu, pas = k; corps = T(0,0,pas*.5)@autour((0,.9,0), R('y', -to), R('x', bu)); b = corps@autour(ED, R('x', br)); pg = T(0,0,pas*1.1); return dict(corps=corps, jd=T(0,0,0), pd=T(0,0,0), jg=pg, pg=pg, bras=b, baton=b@autour(MAIN, R('x', ba)), brasg=corps@autour(EG, R('x', -br*.35)), bas=corps)
def groupe(i): return 'jd' if i in JD else 'jg' if i in JG else 'pd' if i in PD else 'pg' if i in PG else 'baton' if i in BATON else 'bras' if i in BRAS else 'brasg' if i in BRASG else None
def ajoute(src=SRC, dst=DST):
    J, B = glb.charge(src); B = bytearray(B[:J['buffers'][0]['byteLength']]); n = len(J['nodes']); base = {}
    a0 = next(a for a in J['animations'] if a['name'] == 'voyageur.repos'); P = {i: dict(translation=q.get('translation',[0,0,0]), rotation=q.get('rotation',[0,0,0,1]), scale=q.get('scale',[1,1,1])) for i, q in enumerate(J['nodes'])}; ech = {}
    for c in a0['channels']: P[c['target']['node']][c['target']['path']] = glb.acces(J, bytes(B), a0['samplers'][c['sampler']]['output'])[0]
    J['animations'] = [a for a in J['animations'] if a['name'] not in ('voyageur.marche','voyageur.baton')]; os_ = J['skins'][0]['joints']
    def acc(v, type_, court=False):
        v = np.asarray(v, 'f8'); b = np.round(v*32767).astype('<i2').tobytes() if court else v.astype('<f4').tobytes()
        while len(B) % 4: B.append(0)
        J['bufferViews'].append(dict(buffer=0, byteOffset=len(B), byteLength=len(b))); B.extend(b); d = dict(bufferView=len(J['bufferViews'])-1, componentType=5122 if court else 5126, count=len(v), type=type_)
        if court: d['normalized'] = True
        if type_ == 'SCALAR': d.update(min=[float(np.float32(v.min()))], max=[float(np.float32(v.max()))])
        J['accessors'].append(d); return len(J['accessors'])-1
    for nom, f, K in (('voyageur.marche', lambda t: marche(t/1.2), [1.2*i/12 for i in range(13)]), ('voyageur.baton', baton, [0,.11,.22,.31,.4,.46,.52,.56,.6,.74,.86,.98,1.1])):
        an = dict(name=nom, samplers=[], channels=[]); temps = acc(K, 'SCALAR'); S = [f(t) for t in K]
        for i in os_:
            if i == 0: continue
            p = P[i]; m0 = glb.mat(p['translation'], p['rotation'], [1,1,1]); g = groupe(i) or ('bas' if p['translation'][1] < .75 else 'corps'); tr, ro = [], []
            for s in S:
                m = s[g]@m0; q = quat(m); tr.append(m[:3,3]); ro.append(-q if ro and np.dot(ro[-1], q) < 0 else q)
            for chemin, sortie in (('translation', acc(tr,'VEC3')), ('rotation', acc(ro,'VEC4',True))):
                an['samplers'].append(dict(input=temps, output=sortie, interpolation='LINEAR')); an['channels'].append(dict(sampler=len(an['samplers'])-1, target=dict(node=i, path=chemin)))
            if np.abs(np.array(p['scale'])-1).max() > 1e-4: an['samplers'].append(dict(input=temps, output=acc([p['scale']]*len(K),'VEC3'), interpolation='LINEAR')); an['channels'].append(dict(sampler=len(an['samplers'])-1, target=dict(node=i, path='scale')))
        J['animations'].append(an)
    while len(B) % 4: B.append(0)
    J['buffers'][0]['byteLength'] = len(B); j = json.dumps(J, separators=(',',':')).encode(); j += b' '*(-len(j) % 4)
    os.makedirs(os.path.dirname(dst), exist_ok=True); open(dst, 'wb').write(struct.pack('<4sII', b'glTF', 2, 28+len(j)+len(B))+struct.pack('<I4s', len(j), b'JSON')+j+struct.pack('<I4s', len(B), b'BIN\0')+bytes(B)); return len(j)+len(B)
if __name__ == '__main__': print(ajoute()//1024, 'Ko')
