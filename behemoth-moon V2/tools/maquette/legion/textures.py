"""python3 legion/textures.py legion/x … : contrôle les textures de tous les blocs réellement posés.
Deux faces tournées du même côté à moins de 0,3 pixel l'une de l'autre se disputent l'affichage (la gamelle à moitié métal vue par Alexandre le 30/12) ;
cherche aussi les textures absentes, les images de taille impaire et les uv hors de l'image."""
import sys, os, json, re, math
sys.path[:0] = [os.path.dirname(os.path.dirname(os.path.realpath(__file__)))]
import construire, blocs
from PIL import Image
AX = dict(up=(1,1),down=(1,0),south=(2,1),north=(2,0),east=(0,1),west=(0,0)); SEUIL = .3
def ch(k,t,ext):
    ns,p = k.split(':') if ':' in k else ('minecraft',k)
    try: return blocs.chemin(f'{ns}/{t}/{p}{ext}')
    except KeyError: return None
def tourne(p,r):
    if not r or not r.get('angle'): return list(p)
    a = math.radians(r['angle']); c,s = math.cos(a),math.sin(a); x,y,z = [p[i]-r['origin'][i] for i in range(3)]
    x,y,z = {'x':(x,y*c-z*s,y*s+z*c),'y':(x*c+z*s,y,-x*s+z*c),'z':(x*c-y*s,x*s+y*c,z)}[r['axis']]
    return [v+r['origin'][i] for i,v in enumerate((x,y,z))]
def modele(n):
    T, E, vus = {}, None, 0
    while n and vus < 12:
        f = ch(n,'models','.json')
        if not f or not os.path.exists(f): return T, E, n
        d = json.load(open(f)); T = {**d.get('textures',{}),**T}; E = E or d.get('elements'); n = d.get('parent'); vus += 1
        if n and n.split(':')[-1] in ('block/block','builtin/entity'): n = None
    return T, E, None
def controle_modele(n):
    T, E, manque = modele(n); o = []
    if manque and not manque.startswith('minecraft') : o.append('modèle absent '+manque)
    for k,v in T.items():
        while v.startswith('#') and v[1:] in T: v = T[v[1:]]
        if v.startswith('#') or v.startswith('minecraft') or ':' not in v: continue
        f = ch(v,'textures','.png')
        if not f or not os.path.exists(f): o.append('texture absente '+v); continue
        w,h = Image.open(f).size
        if w%16 or h%w: o.append(f'taille {w}×{h} {v}')
    F = []
    for i,e in enumerate(E or []):
        for d,f in e['faces'].items():
            uv = f.get('uv')
            if uv and (min(uv) < -.01 or max(uv) > 16.01): o.append(f'uv hors image, élément {i} {d}')
            a,s = AX[d]; p = e['to' if s else 'from'][a]; c = [(e['from'][k],e['to'][k]) if k != a else (p,p) for k in range(3)]
            P = [tourne([c[k][0]+(c[k][1]-c[k][0])*q for k,q in enumerate(g)],e.get('rotation')) for g in ((0,0,0),(1,0,0),(0,1,0),(0,0,1))]
            n = [0,0,0]; n[a] = 1 if s else -1; O = tourne([0,0,0],e.get('rotation')); n = [x-y for x,y in zip(tourne(n,e.get('rotation')),O)]
            U = [[x-y for x,y in zip(P[k+1],P[0])] for k in range(3) if k != a]; F.append((n,sum(x*y for x,y in zip(n,P[0])),P[0],U,i,d))
    pt = lambda u,v: sum(x*y for x,y in zip(u,v))
    for x in range(len(F)):
        for y in range(x):
            A,B = F[x],F[y]
            if A[4] == B[4] or pt(A[0],B[0]) < .999 or abs(A[1]-B[1]) >= SEUIL: continue
            ea,eb = E[A[4]],E[B[4]]
            if (ea['from'],ea['to'],ea.get('rotation')) == (eb['from'],eb['to'],eb.get('rotation')): continue            # calque lumineux posé exactement dessus : voulu
            n = 14; k = 0; la,lb = [pt(u,u) for u in A[3]],[pt(u,u) for u in B[3]]
            if min(la+lb) < 1e-6: continue
            for i in range(n):
                for j in range(n):
                    q = [A[2][m]+A[3][0][m]*(i+.5)/n+A[3][1][m]*(j+.5)/n-B[2][m] for m in range(3)]
                    w = [q[m]+B[2][m]+A[0][m]*.12 for m in range(3)]
                    if all(.01 < pt(q,B[3][h])/lb[h] < .99 for h in (0,1)) and not any(all(e['from'][m] < v[m] < e['to'][m] for m in range(3)) for h,e in enumerate(E) if h not in (A[4],B[4]) for v in [tourne(w,{**e['rotation'],'angle':-e['rotation']['angle']} if e.get('rotation') else None)]): k += 1      # recouvert par un autre morceau : invisible
            s = k/n/n*math.sqrt(la[0]*la[1])
            if s > .9: o.append(f'faces {A[5]} confondues, éléments {B[4]} et {A[4]}, écart {abs(A[1]-B[1]):.2f}, {s:.1f} px²')
    return o
def modeles_de(b):
    f = ch(b if ':' in b else 'behemothmoon:'+b,'blockstates','.json')
    if not f or not os.path.exists(f): return None
    d = json.load(open(f)); M = set(re.findall(r'"model":\s*"([^"]+)"',json.dumps(d))); return M
if __name__ == '__main__':
    B = {}
    for m in sys.argv[1:]:
        for v in construire.module(m).BAT.values():
            n = v[0].split('[')[0]
            if n != 'air' and ':' not in n: B.setdefault(n,set()).add(m.split('/')[-1])
    B.update({n[:-5]:set() for n in os.listdir(os.path.dirname(os.path.realpath(__file__))+'/nouveaux/assets/behemothmoon/blockstates')}); k = 0
    for n in sorted(B):
        M = modeles_de(n)
        if M is None: print(n,'sans blockstate'); continue
        for m in sorted(M):
            o = controle_modele(m)
            if o: k += 1; print(m.replace('behemothmoon:block/',''),'·',len(o),'·',' | '.join(o[:3]))
    print(len(B),'blocs,',k,'modèles à revoir')
