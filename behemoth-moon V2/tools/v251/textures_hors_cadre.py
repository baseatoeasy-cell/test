"""python3 tools/v251/textures_hors_cadre.py [--ecrit] : une face sans « uv », sur un morceau qui dépasse son bloc, prend dans le jeu un bout de la texture d'à côté (la maquette, elle, répétait la
texture). Ces morceaux sont coupés aux limites des blocs, et chaque face reçoit son cadre, entre 0 et 16."""
import json, glob, os, sys, itertools, math
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/behemothmoon/models/block/')
def cadre(d, a, b):
    (x1,y1,z1),(x2,y2,z2) = a,b
    return {'down':[x1,16-z2,x2,16-z1],'up':[x1,z1,x2,z2],'north':[16-x2,16-y2,16-x1,16-y1],'south':[x1,16-y2,x2,16-y1],'west':[z1,16-y2,z2,16-y1],'east':[16-z2,16-y2,16-z1,16-y1]}[d]
def hors(uv): return any(v < -.001 or v > 16.001 for v in uv)
def range_(uv):
    o = []
    for i in (0,1):
        k = math.floor(min(uv[i],uv[i+2])/16+1e-6)*16; o.append(k)
    return [round(uv[i]-o[i%2],4) for i in range(4)]
COTES = {'down':(1,0),'up':(1,1),'north':(2,0),'south':(2,1),'west':(0,0),'east':(0,1)}
def coupe(e):                                     # (une rotation garde son origine : les morceaux tournent ensemble)
    a,b = e['from'],e['to']; L = []
    for k in range(3):
        c = [a[k]]+[16*n for n in range(-1,3) if a[k]+.01 < 16*n < b[k]-.01]+[b[k]]; L.append(list(zip(c,c[1:])) if b[k] > a[k] else [(a[k],b[k])])
    out = []
    for (x,y,z) in itertools.product(*L):
        f,t = [x[0],y[0],z[0]],[x[1],y[1],z[1]]; F = {}
        for d,v in e['faces'].items():
            k,s = COTES[d]
            if (t[k] if s else f[k]) != (b[k] if s else a[k]): continue
            v = dict(v); v['uv'] = range_(cadre(d,f,t)) if 'uv' not in v else v['uv']; F[d] = v
        if F: n = {k:v for k,v in e.items() if k not in('from','to','faces')}; n.update({'from':f,'to':t,'faces':F}); out.append(n)
    return out
if __name__ == '__main__':
    for p in sorted(glob.glob(R+'**/*.json',recursive=True)):
        t = open(p).read(); d = json.loads(t); E = d.get('elements')
        if not E: continue
        mal = [i for i,e in enumerate(E) if any('uv' not in v and hors(cadre(k,e['from'],e['to'])) for k,v in e['faces'].items())]
        dits = sum('uv' in v and hors(v['uv']) for e in E for v in e['faces'].values())
        if not mal and not dits: continue
        N = [n for i,e in enumerate(E) for n in (coupe(e) if i in mal and not any('uv' in v for v in e['faces'].values()) else [e])]
        reste = sum('uv' not in v and hors(cadre(k,e['from'],e['to'])) for e in N for k,v in e['faces'].items())
        print(p[len(R):], len(E), '->', len(N), 'faces restantes', reste, 'uv dits hors cadre', dits)
        if '--ecrit' in sys.argv and mal: d['elements'] = N; open(p,'w').write(json.dumps(d,ensure_ascii=False,separators=(',',':')))
