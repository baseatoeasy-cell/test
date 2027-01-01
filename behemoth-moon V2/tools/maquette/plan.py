"""Outils de plan : poser, relier barrières et escaliers comme le jeu, terrains d'essai."""
import math, random
from blocs import lire
DV = {'north': (0,0,-1), 'south': (0,0,1), 'west': (-1,0,0), 'east': (1,0,0)}
CCW = {'north': 'west', 'west': 'south', 'south': 'east', 'east': 'north'}
OPP = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}
TOIT, ETAGE, BAS, JARDIN = 1, 2, 3, 4
def ecrire(n, p): return n + ('[' + ','.join(f'{k}={v}' for k, v in sorted(p.items())) + ']' if p else '')
def est_marche(e): return e and (lire(e)[0].endswith('_escalier') or lire(e)[0].endswith('_stairs'))

class Plan:
    def __init__(s): s.b = {}; s.g = BAS; s.doublons = []
    def p(s, x, y, z, e, force=True, **k):
        n, q = lire(e); q.update({a: str(v).lower() for a, v in k.items()})
        if not force and (x,y,z) in s.b: return
        s.b[x,y,z] = (ecrire(n, q), s.g)
    def boite(s, x, y, z, X, Y, Z, e, **k):
        for i in range(min(x,X), max(x,X)+1):
            for j in range(min(y,Y), max(y,Y)+1):
                for l in range(min(z,Z), max(z,Z)+1): s.p(i, j, l, e(i,j,l) if callable(e) else e, **k)
    def vide(s, x, y, z, X=None, Y=None, Z=None):
        for i in range(x, (x if X is None else X)+1):
            for j in range(y, (y if Y is None else Y)+1):
                for l in range(z, (z if Z is None else Z)+1): s.b.pop((i,j,l), None)
    def marche(s, x, y, z, m, f, haut=False, **k): s.p(x, y, z, m + ('_stairs' if m in ('jade','charred','crescent') else '_escalier'), facing=f, half='top' if haut else 'bottom', shape='straight', **k)
    def volet(s, x, y, z, f): s.p(x, y, z, 'jade_trapdoor', facing=f, half='bottom', open=True)
    def porte(s, x, y, z, f, g='left', ouverte=False):
        for i, h in enumerate(('lower','upper')): s.p(x, y+i, z, 'jade_door', facing=f, half=h, hinge=g, open=ouverte)
    def tenture(s, x, y, z, t, f):
        for i in (0,1): s.p(x, y+i, z, 'val_tenture_'+t, facing=f, part=i)
    def lit(s, x, y, z, f):
        """tête en (x,y,z) ; f : du pied vers la tête"""
        d = DV[f]; s.p(x, y, z, 'val_lit', facing=f, part='head'); s.p(x-d[0], y, z-d[2], 'val_lit', facing=f, part='foot')
    def verriere(s, x, y, z, f):
        d = DV[CCW[f]]
        for i in range(9): s.p(x+d[0]*(i%3), y+i//3, z+d[2]*(i%3), 'val_oculus', facing=f, part=i)
    def relier(s, plein):
        """formes d'escaliers et bras de barrières, calculés comme dans le jeu"""
        etat = lambda q: s.b.get(q, (None,))[0]
        for (x,y,z), (e, g) in list(s.b.items()):
            n, p = lire(e); v = lambda d: (x+DV[d][0], y, z+DV[d][2])
            if est_marche(e):
                f, h = p['facing'], p['half']; ax = lambda d: d in ('north','south')
                def libre(d):
                    o = etat(v(d)); 
                    if not est_marche(o): return True
                    q = lire(o)[1]; return q['facing'] != f or q['half'] != h
                sh = 'straight'; a = etat(v(f)); r = etat(v(OPP[f]))
                if est_marche(a) and lire(a)[1]['half'] == h and ax(lire(a)[1]['facing']) != ax(f) and libre(OPP[lire(a)[1]['facing']]): sh = 'outer_left' if lire(a)[1]['facing'] == CCW[f] else 'outer_right'
                elif est_marche(r) and lire(r)[1]['half'] == h and ax(lire(r)[1]['facing']) != ax(f) and libre(lire(r)[1]['facing']): sh = 'inner_left' if lire(r)[1]['facing'] == CCW[f] else 'inner_right'
                p['shape'] = sh
            elif n.endswith('_fence'):
                for d in DV:
                    o = etat(v(d)); m, q = lire(o) if o else ('', {})
                    p[d] = str(bool(o) and (m.endswith('_fence') or m.endswith('_fence_gate') and (q['facing'] in ('north','south')) == (d in ('east','west')) or plein(o))).lower()
            else: continue
            s.b[x,y,z] = (ecrire(n, p), g)

VAL = dict(herbe='selenian_grass_block', terre='selenian_soil', roche='lunar_stone', brin='selenian_grass', plantes=['starpetal','jade_fern','moonbloom','starlace'])   # une autre conversation passe ses propres sols
LEGION = dict(herbe='scarlet_ash', terre='scorched_rock', roche='scorched_rock', brin='ember_shrub', plantes=['ember_bloom'])
CROISSANT = dict(herbe='regolith', terre='regolith', roche='lunar_stone', brin='violet_tuft', plantes=['moon_violet','night_orchid'])
def lisse(t): t = max(0, min(1, t)); return t*t*(3-2*t)
def terrain(bat, nom, naturel, parcelle, marge=7, eau=None, dim=(48, 42, 46), o=(12, 13, 18), graine=4, arbres=(), rue=None, sols=VAL, lit=None):
    """lit(x, z) : hauteur imposée du fond (rivière), ou None"""
    """Pose le bâtiment dans un relief : le sol rejoint la parcelle en pente douce, comme l'adaptation de terrain des villages."""
    R = random.Random(graine); W, H, L = dim; m = {}; (x0,z0,x1,z1) = parcelle; tops = {}
    for X in range(W):
        for Z in range(L):
            x, z = X-o[0], Z-o[2]; d = math.hypot(max(x0-x, 0, x-x1), max(z0-z, 0, z-z1))
            t = max(4-o[1], round(naturel(x, z)*lisse(d/marge)))
            if lit and lit(x, z) is not None: t = lit(x, z)
            tops[x,z] = t
            for y in range(-o[1], t+1): m[X,y+o[1],Z] = (sols['roche'] if y < t-3 else sols['terre'] if y < t or (eau is not None and t < eau) else sols['herbe'], 0)
            if eau is not None:
                for y in range(t+1, eau+1): m[X,y+o[1],Z] = ('eau', 0)
    sol = lambda x, z: tops.get((x, z), 0)
    if rue:
        for (x, z), e in rue(sol).items():
            if (x,z) in tops and not (eau is not None and tops[x,z] < eau): m[x+o[0], tops[x,z]+o[1], z+o[2]] = (e, 0)
    occupe = {(x,z) for (x,y,z) in bat if y >= 0}
    for (x,z), t in tops.items():
        X, Y, Z = x+o[0], t+1+o[1], z+o[2]
        if (x,z) in occupe or (X,Y,Z) in m or m[X,Y-1,Z][0] != sols['herbe']: continue
        r = R.random(); dans = x0 <= x <= x1 and z0 <= z <= z1
        if r < (.10 if dans else .24): m[X,Y,Z] = (sols['brin'], JARDIN if dans else 0)
        elif r < (.115 if dans else .27): m[X,Y,Z] = (R.choice(sols['plantes']), JARDIN if dans else 0)
    for (x, z, h) in arbres:
        if eau is None or sol(x,z) >= eau: arbre(m, x+o[0], sol(x,z)+1+o[1], z+o[2], h, R, dim, bat, o)
    for (x,y,z), v in bat.items():
        if 0 <= x+o[0] < W and 0 <= z+o[2] < L: m[x+o[0], y+o[1], z+o[2]] = v
    m = {k: v for k, v in m.items() if v[0] != 'air' and 0 <= k[1] < H}
    # tout ce qui est enterré sans face visible ne change rien à l'image : on garde 5 couches sous le sol
    return m, tops
def arbre(m, X, Y, Z, h, R, dim, bat, o):
    """arbre de jade, port de cerisier comme dans le mod"""
    def met(x, y, z, e):
        if 0 <= x < dim[0] and 0 <= y < dim[1] and 0 <= z < dim[2] and (x-o[0],y-o[1],z-o[2]) not in bat and (e.startswith('jade_log') or m.get((x,y,z), ('',))[0] in ('', 'selenian_grass')): m[x,y,z] = (e, 0)
    for i in range(h): met(X, Y+i, Z, 'jade_log[axis=y]')
    for dx, dz in ((1,0), (-1,0), (0,1)):
        l = R.randint(2, 3)
        for i in range(1, l+1): met(X+dx*i, Y+h-2+(i==l), Z+dz*i, f'jade_log[axis={"x" if dx else "z"}]')
        boule(met, X+dx*l, Y+h, Z+dz*l, 3, R)
    boule(met, X, Y+h+1, Z, 3, R)
def boule(met, X, Y, Z, r, R):
    for y in range(-1, 3):
        q = r - (y == 2) - .3*(y == -1)
        for x in range(-r, r+1):
            for z in range(-r, r+1):
                k = math.hypot(x, z)
                if k <= q and not (k > q-.8 and R.random() < .3): met(X+x, Y+y, Z+z, 'jade_leaves')
# terrains d'essai communs ; p : la parcelle (x0,z0,x1,z1)
SITES = [
  dict(nom='Plat', naturel=lambda p: lambda x,z: 1.1*math.sin(x*.16+1)*math.cos(z*.13), arbres=lambda p: ((p[2]+7,p[1]+4,6),(p[0]-7,p[1]-1,7))),
  dict(nom='Pente', naturel=lambda p: lambda x,z: -.30*(x-(p[0]+p[2])/2)-.14*(z-(p[1]+p[3])/2), arbres=lambda p: ((p[2]+7,p[1]+4,6),(p[0]-7,p[1]-1,7))),
  dict(nom="Bord de l'eau", naturel=lambda p: lambda x,z: -7*lisse((x+z*.35-p[2]+1)/9)+.8*math.sin(z*.2), eau=-2, arbres=lambda p: ((p[0]-7,p[1]-1,7),(p[0]-6,p[3]-4,6))),
]
