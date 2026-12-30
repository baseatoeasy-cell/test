"""Assembleur de villages du Val : rues, parcelles, relief. Tout le hasard passe par Alea, copie de java.util.Random : le jeu, avec la même graine, retrouvera le même village.
python3 village.py : contrôle des villages d'exemple ; python3 village.py -o page.html : leur maquette."""
import sys, os, math, collections, functools
sys.path[:0] = [os.path.dirname(os.path.realpath(__file__))]
import plan, blocs, maquette, construire
from plan import DV, CCW, OPP, lisse
class Alea:
    M = (1<<48)-1
    def __init__(s, g): s.s = (g ^ 0x5DEECE66D) & s.M
    def bits(s, n): s.s = (s.s*0x5DEECE66D+0xB) & s.M; v = s.s >> (48-n); return v-(1<<n) if n == 32 and v >= 1 << 31 else v
    def entier(s, n):
        if n & -n == n: return (n*s.bits(31)) >> 31
        while True:
            b = s.bits(31); v = b%n
            if b-v+n-1 < 1 << 31: return v
    def reel(s): return ((s.bits(26) << 27)+s.bits(27))*(1.0/(1 << 53))
    def entre(s, a, b): return a+(b-a)*s.reel()
    def melange(s, L):
        for i in range(len(L)-1, 0, -1): j = s.entier(i+1); L[i], L[j] = L[j], L[i]
        return L
# ---- rotation, comme StructureTemplate : k quarts de tour dans le sens des aiguilles (sud → ouest)
SUIV = {'south':'west','west':'north','north':'east','east':'south'}
def tour(x, z, k):
    for _ in range(k%4): x, z = -z, x
    return x, z
@functools.lru_cache(None)
def tourne_etat(e, k):
    k %= 4
    if not k: return e
    n, p = blocs.lire(e)
    if n.startswith('pnj:'): p['yaw'] = str(round((float(p.get('yaw',0))+90*k)%360, 1)); return n+'['+','.join(f'{a}={v}' for a, v in p.items())+']'
    if 'facing' in p and p['facing'] in SUIV:
        for _ in range(k): p['facing'] = SUIV[p['facing']]
    if k%2 and p.get('axis') in ('x','z'): p['axis'] = 'z' if p['axis'] == 'x' else 'x'
    if 'north' in p and 'east' in p:
        for _ in range(k): p.update(dict(zip(('west','north','east','south'), (p['south'],p['west'],p['north'],p['east']))))
    return plan.ecrire(n, p)
# ---- catalogue
METIERS = ['tisserand','cultivateur','patre','fleuriste','forgeron','veilleur','astronome','accordeur','soigneur','intendant','musicien']
EAU = ['passeur','pecheur']; MAISONS = ['chaumiere','famille','jumelles','haute','longere']; CHAMPS = ['champ_orge','champ_navet','verger']
LOIN = dict(auberge=.12, chapelle=.2, intendant=.25, haute=.2, jumelles=.35, forgeron=.4, tisserand=.35, fleuriste=.4, musicien=.45, accordeur=.5, soigneur=.5, famille=.45, magie=.75, astronome=.8, veilleur=.95, longere=.6, chaumiere=.7, patre=.95, cultivateur=.95, mine=1.1, champ_orge=1.05, champ_navet=.95, verger=.95)
@functools.lru_cache(None)
def piece(n):
    """emprise au sol (x0,z0,x1,z1), pas de porte (x, z), blocs"""
    m = construire.module('val/'+n); K = [q for q in m.BAT if q[1] >= -1]; x0,x1 = min(q[0] for q in K), max(q[0] for q in K); z0,z1 = min(q[2] for q in K), max(q[2] for q in K)
    corps = (x0,z0,x1,z1); g = getattr(m, 'LIMITES', None)            # des galeries passent dessous : on leur garde la place, à plat
    if g: x0, z0, x1 = g[0], g[1], g[2]
    return dict(m=m, boite=(x0,z0,x1,z1), corps=corps, porte=(m.DEPART[0], z1+1), bat=m.BAT)
class Village:
    TYPES = dict(arrivee=(9999, 80), bourg=(9, 66), village=(5, 54), hameau=(2, 42))                       # nombre de métiers, portée des rues
    def __init__(s, genre, forme, graine, relief=None, riviere=None, nom=''):
        s.genre, s.forme, s.graine, s.nom = genre, forme, graine, nom; s.R = Alea(graine); s.metiers, s.portee = s.TYPES[genre]
        s.relief = relief or (lambda x, z: 0); s.riviere = riviere; s.pieces = []; s.rues = []; s.route = {}; s.boites = []; s.manque = []; s.props = {}
        s.placer_centre(); s.tracer(); s.batir(); s.etals(); s.border(); s.hauteurs()
    # ---- eau : riviere(z) = abscisse de la rive ouest, 13 de large
    YW = -2
    def eau(s, x, z): return s.riviere is not None and 0 <= x-s.riviere(z) < 13
    def H(s, x, z):
        h = s.relief(x, z)
        if s.riviere is None: return h
        d = x-s.riviere(z); d = -d if d < 0 else d-12 if d > 12 else 0
        return h*lisse((d-3)/16)+(s.YW+1)*(1-lisse((d-3)/16))
    # ---- 1. la place, et le Temple au village d'arrivée
    def poser(s, n, x, z, k, y=None):
        """porte du bâtiment n amenée en (x,z), tourné de k quarts de tour"""
        p = piece(n); a, b = tour(*p['porte'], k); ox, oz = x-a, z-b; b0 = p['boite']; c = [tour(b0[i], b0[j], k) for i, j in ((0,1),(2,3))]
        bo = (min(c[0][0],c[1][0])+ox, min(c[0][1],c[1][1])+oz, max(c[0][0],c[1][0])+ox, max(c[0][1],c[1][1])+oz); return dict(n=n, o=(ox,oz), k=k, boite=bo, porte=(x,z), y=y)
    def placer_centre(s):
        s.place = 'place_arrivee' if s.genre == 'arrivee' else ['place_fontaine','place_arbre','place_halle'][s.R.entier(3)] if s.genre != 'hameau' else ['place_fontaine','place_arbre'][s.R.entier(2)]
        p = piece(s.place); b = p['boite']; s.rp = max(-b[0],b[2],-b[1],b[3])
        s.pieces.append(dict(n=s.place, o=(0,0), k=0, boite=(-s.rp,-s.rp,s.rp,s.rp), porte=(0,0), y=None)); s.boites.append((-s.rp,-s.rp,s.rp,s.rp))
        if s.genre == 'arrivee':
            q = s.poser('temple', 0, -s.rp-4, 0); s.pieces.append(q); s.boites.append(q['boite'])
    # ---- 2. les rues
    def marche(s, x, z, a, l, larg, nom, tenir=.10, pont=False):
        """une rue qui serpente depuis (x,z) dans la direction a (radians) ; s'arrête à l'eau, au bord, ou devant un bâtiment déjà là"""
        P = []; b = a; dern = None
        for i in range(int(l)):
            P.append((x, z)); b += (s.R.reel()-.5)*.30-(b-a)*tenir; X, Z = x+math.cos(b), z+math.sin(b)
            if s.eau(round(X+3*math.cos(b)), round(Z+3*math.sin(b))) and not pont: break
            if any(q[0]-3 <= X <= q[2]+3 and q[1]-3 <= Z <= q[3]+3 for q in s.boites[1:]): break
            x, z = X, Z
        if len(P) > 10: s.rues.append(dict(p=P, l=larg, nom=nom))
        return P
    def branche(s, a, l, larg=4, nom='rue', **k): return s.marche(math.cos(a)*(s.rp-1), math.sin(a)*(s.rp-1), a, l, larg, nom, **k)
    def ruelles(s, P, n, l, larg=3):
        """n ruelles qui partent de la rue P, en alternant les côtés"""
        for j in range(n):
            i = int(len(P)*(j+1.0)/(n+.35)); i = min(i, len(P)-6)
            if i < 8: continue
            a = math.atan2(P[i][1]-P[i-4][1], P[i][0]-P[i-4][0]); c = 1 if (j+s.graine)%2 else -1; s.marche(P[i][0], P[i][1], a+c*(math.pi/2+s.R.entre(-.22,.22)), l, larg, 'ruelle')
    def tracer(s):
        t = s.portee; f = s.forme; R = s.R; pi = math.pi
        if f == 'croisee':                                               # deux rues qui se coupent sur la place
            a0 = R.entre(-.25,.25); dirs = [a0, a0+pi/2, a0+pi]+([] if s.genre == 'arrivee' else [a0-pi/2])
            for i, a in enumerate(dirs): s.ruelles(s.branche(a+R.entre(-.18,.18), t*R.entre(.85,1.1)), 2 if t > 50 else 1, t*.42)
            if s.genre == 'arrivee':
                for c in (-1,1):                                         # une rue de chaque côté du Temple
                    P = next((r['p'] for r in s.rues if r['nom'] == 'rue' and c*r['p'][-1][0] > 30), None)
                    if P: i = min(range(len(P)), key=lambda i: abs(P[i][0]-c*31)); s.ruelles(s.marche(*P[i], -pi/2+R.entre(-.04,.04), 92, 4, 'rue du Temple', tenir=.3), 2, 30)
        elif f == 'rue':                                                 # un village-rue, tout en longueur
            a0 = R.entre(-.5,.5)+(pi/2 if R.entier(2) else 0)
            for a in (a0, a0+pi): s.ruelles(s.branche(a, t*1.5, tenir=.05), 3, t*.36)
        elif f == 'etoile':                                              # trois ou cinq rues en étoile
            n = 5 if t > 60 else 3; a0 = R.entre(0, 2*pi)
            for i in range(n): s.ruelles(s.branche(a0+i*2*pi/n+R.entre(-.12,.12), t*R.entre(.8,1.05)), 1 if n == 5 else 2, t*.38)
        elif f == 'ronde':                                               # une rue en anneau autour de la place, et des rayons
            r = s.rp+27+R.entier(5); a0 = R.entre(0, 2*pi); n = 4 if t > 60 else 3; w = R.entre(0,6)
            A = [((r*(1+.07*math.sin(3*q+w)))*math.cos(q), (r*(1+.07*math.sin(3*q+w)))*math.sin(q)) for q in [i*2*pi/int(2*pi*r) for i in range(int(2*pi*r)+1)]]
            s.rues.append(dict(p=[q for q in A if not s.eau(round(q[0]),round(q[1]))], l=4, nom='anneau'))
            for i in range(n):
                P = s.branche(a0+i*2*pi/n+R.entre(-.15,.15), t*1.1 if i%2 == 0 else r-s.rp, 4 if i%2 == 0 else 3)
                if i%2 == 0 and len(P) > 45: k = len(P)-14; a = math.atan2(P[k][1]-P[k-4][1], P[k][0]-P[k-4][0]); [s.marche(P[k][0], P[k][1], a+c*pi/2+R.entre(-.2,.2), 32, 3, 'ruelle') for c in (-1,1)]
        elif f == 'coteau':                                              # deux rues de niveau, reliées par des montées
            a0 = R.entre(-.12,.12)
            for a in (a0, a0+pi): s.branche(a, t)
            for c in (-1,):
                m = s.branche(-pi/2+R.entre(-.1,.1), 34, 3, 'montée')
                if m:
                    x, z = m[-1]
                    for a in (a0, a0+pi): s.marche(x, z, a, t*.8, 4, 'rue haute')
            s.branche(pi/2+R.entre(-.2,.2), t*.5, 3)
        elif f == 'rive':                                                # une rue le long de l'eau, des ruelles vers la berge, un pont
            for a in (pi/2, -pi/2): s.ruelles(s.branche(a+R.entre(-.08,.08), t*1.05), 2, t*.4)
            s.branche(pi, t*.8); s.marche(s.rp-1, 0, R.entre(-.05,.05), t*.95, 4, 'rue du pont', pont=True, tenir=.4)
        for r in s.rues:
            for i, (x, z) in enumerate(r['p']):
                q = r['l']/2+(.35 if i%7 < 3 else 0)
                for a in range(int(x-q)-1, int(x+q)+2):
                    for b in range(int(z-q)-1, int(z+q)+2):
                        if math.hypot(a-x, b-z) <= q and max(abs(a),abs(b)) > s.rp-2 and not any(c[0]-1 <= a <= c[2]+1 and c[1]-1 <= b <= c[3]+1 for c in s.boites[1:]): s.route[a,b] = r['nom']
        if s.genre == 'arrivee':                                         # le grand passage entre la place et l'escalier du Temple
            for x in range(-5,6):
                for z in range(-s.rp-5,-s.rp+3): s.route[x,z] = 'parvis'
    # ---- 3. les bâtiments le long des rues
    def libre(s, b, m=2):
        for q in s.boites:
            if b[0]-m <= q[2] and b[2]+m >= q[0] and b[1]-m <= q[3] and b[3]+m >= q[1]: return False
        h = [s.H(x, z) for x in (b[0],(b[0]+b[2])//2,b[2]) for z in (b[1],(b[1]+b[3])//2,b[3])]
        if max(h)-min(h) > 6: return False
        for x in range(b[0]-1, b[2]+2):
            for z in range(b[1]-1, b[3]+2):
                if (x,z) in s.route or s.eau(x,z): return False
        return True
    def lots(s):
        """tous les pas de porte possibles : (éloignement, x, z, quart de tour, sens vers la rue)"""
        L = []
        for r in s.rues:
            P = r['p']
            for i in range(3, len(P)-2, 2):
                tx, tz = P[i+2][0]-P[i-2][0], P[i+2][1]-P[i-2][1]; n = math.hypot(tx,tz) or 1; tx /= n; tz /= n
                for c in (-1,1):
                    nx, nz = -tz*c, tx*c; f = ('west' if nx > 0 else 'east') if abs(nx) > abs(nz) else ('north' if nz > 0 else 'south')          # la façade regarde la rue
                    if max(abs(nx),abs(nz)) < .74 and i%4: continue
                    L.append((math.hypot(*P[i])/s.portee, P[i][0], P[i][1], {'south':0,'west':1,'north':2,'east':3}[f], (nx,nz), r['l']))
        return L
    def placer(s, n, L):
        meil = None; but = LOIN.get(n, .5); p = piece(n)
        for (e, x, z, k, (nx,nz), l) in L:
            note = abs(e-but)+.22*s.R.reel()
            if meil and note >= meil[0]: continue
            f = DV[('south','west','north','east')[k]]
            for d in range(0, 5):
                X, Z = round(x-f[0]*(l/2+1.6+d)), round(z-f[2]*(l/2+1.6+d)); q = s.poser(n, X, Z, k)
                if s.libre(q['boite']): meil = (note, q); break
        if not meil: s.manque.append(n); return None
        s.pieces.append(meil[1]); s.boites.append(meil[1]['boite']); return meil[1]
    def batir(s):
        R = s.R; g = s.genre; q = []
        if s.riviere: s.batir_eau()
        met = R.melange(METIERS[:]); met = METIERS[:] if g == 'arrivee' else met[:s.metiers]
        q += (['auberge'] if g != 'hameau' else [])+(['chapelle'] if g != 'arrivee' else [])+met
        nm = dict(arrivee=10, bourg=8, village=6, hameau=5)[g]; mai = [MAISONS[i%5] for i in range(nm)]; R.melange(mai)
        q += mai+(['magie'] if g == 'arrivee' or g == 'bourg' or R.entier(3) == 0 else [])+(['mine'] if g in ('arrivee','bourg') or R.entier(3) == 0 else [])
        q += [CHAMPS[R.entier(3)] for _ in range(dict(arrivee=5, bourg=4, village=3, hameau=2)[g])]
        L = s.lots(); q.sort(key=lambda n: (0 if n in ('auberge','chapelle','mine') else 2 if n in MAISONS else 3 if n in CHAMPS else 1))          # les grands d'abord, les maisons dans les trous
        for n in q: s.placer(n, L)
        for n in ('chaumiere','haute','haute','chaumiere'):                # encore un trou au bord d'une rue ? une petite maison
            k = len(s.manque); s.placer(n, L); del s.manque[k:]
    def batir_eau(s):
        """le passeur et le pêcheur : façade au sud ou au nord, le côté est de la maison dans l'eau"""
        for n, rive in (('passeur', piece('passeur')['m'].RIVE), ('pecheur', piece('pecheur')['m'].RIVE)):
            meil = None; p = piece(n)
            for z in range(-s.portee, s.portee, 2):
                zz = z-(p['porte'][1]+0)//2; ox = round(s.riviere(z-6))-rive; q = s.poser(n, ox+p['porte'][0], z, 0); b = q['boite']
                bt = (b[0], b[1], ox+rive-1, b[3]); note = abs(abs(z)-(18 if n == 'pecheur' else 34))+3*s.R.reel()
                ec = max(abs(s.riviere(zc)-(ox+rive)) for zc in range(b[1], b[3]+1, 3))
                if ec > 1.6 or any(b[0]-1 <= c[2] and b[2]+1 >= c[0] and b[1]-1 <= c[3] and b[3]+1 >= c[1] for c in s.boites) or any((x,zc) in s.route for x in range(b[0]-1,b[2]+2) for zc in range(b[1]-1,b[3]+2)): continue
                if not meil or note < meil[0]: meil = (note, q)
            if not meil: s.manque.append(n); continue
            q = meil[1]; q['y'] = s.YW+1; s.pieces.append(q); s.boites.append(q['boite'])
            x, z = q['porte']                                    # un sentier de la porte jusqu'à la rue la plus proche
            mur = {(a,b) for o in s.boites for a in range(o[0],o[2]+1) for b in range(o[1],o[3]+1)}; de = {(x,z): None}; F = collections.deque([(x,z)]); fin = None
            while F:
                c = F.popleft()
                if c in s.route: fin = c; break
                for d in ((1,0),(-1,0),(0,1),(0,-1)):
                    v = (c[0]+d[0], c[1]+d[1])
                    if v not in de and v not in mur and max(abs(v[0]),abs(v[1])) < s.portee*1.6 and not s.eau(*v): de[v] = c; F.append(v)
            while fin:
                for v in (fin, (fin[0]-1, fin[1])):
                    if v not in mur and not s.eau(*v): s.route.setdefault(v, 'sentier')
                fin = de[fin]
    def etals(s):
        """les étals au bord de la place, tournés vers son centre, hors des rues et de leur prolongement"""
        p = piece(s.place)['bat']; plein = {(x,z) for (x,y,z), v in p.items() if y >= 1}; r = s.rp; pris = []
        axes = [(math.atan2(q['p'][0][1], q['p'][0][0])) for q in s.rues if abs(math.hypot(*q['p'][0])-r+1) < 1.5]+([-math.pi/2] if s.genre == 'arrivee' else [])
        rue = lambda x, z: (x,z) in s.route or any(x*math.cos(a)+z*math.sin(a) > 0 and abs(-x*math.sin(a)+z*math.cos(a)) < (3.2 if s.genre != 'arrivee' or a != -math.pi/2 else 6.5) for a in axes)
        C = []
        for k in range(4):
            for t in range(-r+3, r-2): x, z = tour(t, -r+2, k); C.append((x, z, k))
        s.R.melange(C); C.sort(key=lambda c: abs(c[0]) > r-5 and abs(c[1]) > r-5)
        n = dict(arrivee=5, bourg=3, village=2, hameau=1)[s.genre]
        for x, z, k in C:
            if len(pris) == n: break
            q = dict(n=f'etal_{len(pris)%4+1}', o=(x,z), k=k, porte=(x,z), y=None); cel = [(x+a, z+b) for i in range(-2,3) for j in range(-2,2) for a, b in (tour(i,j,k),)]
            if any(c in plein or rue(*c) or s.eau(*c) for c in cel) or any(abs(x-a)+abs(z-b) < 8 for a, b in pris) or any(b[0] <= c[0] <= b[2] and b[1] <= c[1] <= b[3] for b in s.boites[1:] for c in cel): continue
            X = [c[0] for c in cel]; Z = [c[1] for c in cel]; q['boite'] = (min(X),min(Z),max(X),max(Z)); q['etal'] = True; pris.append((x,z)); s.pieces.append(q)
    # ---- 4. chemins de porte, lampadaires, entrées, promeneurs
    def border(s):
        s.occupe = {(x,z) for b in s.boites for x in range(b[0]-1,b[2]+2) for z in range(b[1]-1,b[3]+2)}
        for q in s.pieces[1:]:
            if q['n'] == 'temple' or q['n'] in EAU or 'etal' in q: continue
            f = DV[('south','west','north','east')[q['k']]]; x, z = q['porte']; c = CCW[('south','west','north','east')[q['k']]]
            for i in range(9):
                if (x,z) in s.route and i: break
                s.route.setdefault((x,z), 'seuil'); w = (x+DV[c][0], z+DV[c][2])
                if w not in s.occupe or i == 0: s.route.setdefault(w, 'seuil')
                x += f[0]; z += f[2]
        n = 0
        for r in s.rues:
            P = r['p']
            for i in range(6, len(P)-3, 12):
                tx, tz = P[i+1][0]-P[i-1][0], P[i+1][1]-P[i-1][1]; t = math.hypot(tx,tz) or 1; c = 1 if n%2 else -1; n += 1
                for d in (r['l']/2+1.2, r['l']/2+2):
                    x, z = round(P[i][0]-tz/t*c*d), round(P[i][1]+tx/t*c*d)
                    if (x,z) not in s.route and (x,z) not in s.occupe and not s.eau(x,z): s.props[x,z] = 'lampadaire'; break
            if r['nom'] in ('rue','rue haute','rue du pont') and len(P) > 30:              # deux bornes et une sentinelle au bout de la rue
                i = len(P)-3; tx, tz = P[i+1][0]-P[i-1][0], P[i+1][1]-P[i-1][1]; t = math.hypot(tx,tz) or 1
                for c in (-1,1):
                    x, z = round(P[i][0]-tz/t*c*(r['l']/2+1.4)), round(P[i][1]+tx/t*c*(r['l']/2+1.4))
                    if (x,z) not in s.route and (x,z) not in s.occupe and not s.eau(x,z): s.props[x,z] = 'entree'
            for i in range(9, len(P)-4, 17): 
                if s.R.entier(3): s.props.setdefault((round(P[i][0]),round(P[i][1])), 'pnj')
    # ---- 5. le relief : chaque parcelle à plat, le reste en pente douce ; les rues ne montent jamais de plus d'un bloc par pas
    def hauteurs(s):
        W = {c: s.H(*c) for c in s.route if not s.eau(*c)}                # la rue seule, adoucie
        for _ in range(10): W = {(x,z): sum(v)/len(v) for (x,z) in W for v in [[W[x+a,z+b] for a in (-1,0,1) for b in (-1,0,1) if (x+a,z+b) in W]]}
        def devant(q):
            x, z = q['porte']; f = DV[('south','west','north','east')[q['k']]]
            for i in range(9):
                if s.route.get((x,z)) not in (None, 'seuil') and (x,z) in W: return W[x,z], i
                x += f[0]; z += f[2]
            return s.H(*q['porte']), 2
        for q in s.pieces:
            b = q['boite']
            if q['y'] is None:
                x, z = q['porte']; h = sorted(s.H(a, c) for a in range(b[0], b[2]+1, 2) for c in range(b[1], b[3]+1, 2)); m = h[len(h)//2]; h0, i = devant(q); q['y'] = int(math.floor(max(h0-min(1.2,i*.22), min(h0+min(1.2,i*.22), m))+.5)) if q['n'] != s.place else int(math.floor(m+.5))
        T = next(q for q in s.pieces if q['n'] == s.place)['y']
        for q in s.pieces:
            if q['n'] == 'temple' or 'etal' in q: q['y'] = T
        B = [(q['boite'], q['y']) for q in s.pieces if 'etal' not in q]; m = 9; s.T = {}; r = s.rayon = int(max(max(abs(v) for v in b) for b, _ in B))+10
        for x in range(-r, r+1):
            for z in range(-r, r+1):
                if s.eau(x, z): s.T[x,z] = s.YW-2; continue
                reste, haut, poids = 1.0, 0.0, 0.0; net = None
                for b, y in B:
                    d = math.hypot(max(b[0]-1-x,0,x-b[2]-1), max(b[1]-1-z,0,z-b[3]-1))
                    if d == 0: net = y; break
                    if d < m: w = 1-lisse(d/m); w = w/(d*d); reste *= lisse(d/m); haut += w*y; poids += w
                s.T[x,z] = float(net) if net is not None else s.H(x,z)*reste+(haut/poids if poids else 0)*(1-reste)
        for q in s.pieces:                                               # le pas de la porte est toujours au niveau de la maison
            if q['n'] != s.place and 'etal' not in q and q['porte'] in s.T: s.T[q['porte']] = float(q['y'])
        fixe = {(x,z) for b, _ in B for x in range(b[0]-1,b[2]+2) for z in range(b[1]-1,b[3]+2)}; s.fixe = fixe
        R = [c for c in s.route if c not in fixe and c in s.T and not s.eau(*c)]
        for c in s.route:
            if s.eau(*c): s.T[c] = s.YW+1
        for _ in range(14):                                              # les rues s'adoucissent
            N = {}
            for (x,z) in R:
                v = [s.T[x+a,z+b] for a in (-1,0,1) for b in (-1,0,1) if (x+a,z+b) in s.route and (x+a,z+b) in s.T or (x+a,z+b) in fixe]; N[x,z] = sum(v)/len(v)
            s.T.update(N)
        bord = collections.deque((x,z) for (x,z) in s.route if (x,z) in s.T); vu = set(bord)
        for _ in range(3):                                               # et l'herbe suit la rue
            N = {}
            for (x,z) in {(x+a,z+b) for (x,z) in s.route for a in range(-3,4) for b in range(-3,4)}:
                if (x,z) in s.T and (x,z) not in s.route and (x,z) not in fixe and not s.eau(x,z):
                    v = [s.T[x+a,z+b] for a in (-1,0,1) for b in (-1,0,1) if (x+a,z+b) in s.T and not s.eau(x+a,z+b)]; N[x,z] = sum(v)/len(v)
            s.T.update(N)
        demi = {c: int(math.floor(2*s.T[c]+.5)) for c in R}; s.T = {c: int(math.floor(v+.5)) for c, v in s.T.items()}
        # les rues se règlent en demi-blocs : jamais plus d'un demi-bloc entre deux cases, donc des rampes de dalles où l'on ne saute pas
        dur = {c: 2*s.T[c] for c in s.route if c in s.T and (c in fixe or s.eau(*c))}
        Rs = set(R); vois = lambda c: [(c[0]+a, c[1]+b) for a, b in ((1,0),(-1,0),(0,1),(0,-1))]
        for sens in (1,-1):                                              # d'abord on rabote, puis on comble
            haut = {c: sens*demi[c] for c in R}; F = collections.deque(list(dur)+R); g = lambda c: haut.get(c, sens*dur[c] if c in dur else None)
            while F:
                c = F.popleft(); h = g(c)
                if h is None: continue
                for v in vois(c):
                    if v in Rs and haut[v] > h+1: haut[v] = h+1; F.append(v)
            for c in R: demi[c] = sens*haut[c]
        g = lambda c: demi.get(c, dur.get(c)); s.raides = sum(1 for c in list(R)+list(dur) for v in vois(c) if g(v) is not None and abs(g(v)-g(c)) > 1)          # deux parcelles trop proches et trop inégales : village à refaire
        s.dalles = {c for c in R if demi[c]%2}
        for c in R: s.T[c] = demi[c]//2
        niv = {c: ((demi[c]+1)//2 if c in demi else s.T[c]) for c in s.route if c in s.T and not s.eau(*c)}; F = collections.deque((c, 0) for c in niv); vu = dict(niv)
        while F:                                                         # l'herbe à fleur de rue, puis au plus un bloc de talus par pas
            c, d = F.popleft()
            if d > 6: continue
            for v in vois(c):
                if v in vu or v not in s.T or v in fixe or s.eau(*v): continue
                h = vu[c]; vu[v] = h if d == 0 else max(h-1, min(h+1, s.T[v])); s.T[v] = vu[v]; F.append((v, d+1))
    # ---- 6. le monde
    def monde(s, graine=3):
        A = Alea(graine); r = s.rayon; prof = 13; ym = max(max(k[1] for k in piece(q['n'])['bat'])+q['y'] for q in s.pieces); lo = min(s.T.values()); o = (r, prof-min(0,lo), r); W = 2*r+1
        dim = [W, ym+o[1]+4, W]; m = {}; V = plan.VAL
        for (x,z), t in s.T.items():
            for y in range(t-4 if (x,z) not in s.fixe and max(abs(x),abs(z)) < r else -o[1], t+1): m[x+o[0], y+o[1], z+o[2]] = (V['roche'] if y < t-3 else V['terre'] if y < t or s.eau(x,z) else V['herbe'], 0)
            if s.eau(x,z):
                for y in range(t+1, s.YW+1): m[x+o[0], y+o[1], z+o[2]] = ('eau', 0)
        def met(x,y,z,e,g=0): m[x+o[0], y+o[1], z+o[2]] = (e, g)
        for (x,z), nm in s.route.items():
            if (x,z) not in s.T: continue
            y = s.T[x,z]; d = min((math.hypot(x-p[0],z-p[1])/r_['l'] for r_ in s.rues for p in r_['p'][::3] if abs(p[0]-x) < 6 and abs(p[1]-z) < 6), default=.3); v = A.reel()*.5+d*1.1
            if s.eau(x,z): met(x,y,z,'val_brique'); met(x,y-1,z,'val_brique' if round(s.riviere(z)-x)%4 == 0 else 'lunar_stone_bricks'); 
            else:
                net = nm in ('rue','rue haute','anneau','rue du pont'); met(x,y,z, 'val_pave' if nm in ('parvis',) or net and v < .52 or nm == 'seuil' and v < .45 else 'cobbled_lunar_stone' if v < (.74 if net else .45) else 'selenian_path')
                m.pop((x+o[0],y+1+o[1],z+o[2]), None)
        for (x,z) in s.route:                                            # parapets du pont
            if s.eau(x,z):
                for a,b,f in ((1,0,'east'),(-1,0,'west'),(0,1,'south'),(0,-1,'north')):
                    if s.eau(x+a,z+b) and (x+a,z+b) not in s.route: met(x+a,s.YW+1,z+b,'val_brique'); met(x+a,s.YW+2,z+b,'val_balustre[facing=%s]'%f)
        for (x,z) in s.dalles:
            if (x,z) not in s.occupe_bat(): met(x,s.T[x,z]+1,z,('val_pierre_dalle' if A.entier(4) else 'val_brique_dalle')+'[type=bottom,waterlogged=false]')
        for q in s.pieces:
            for (x,y,z), (e, g) in piece(q['n'])['bat'].items():
                a, b = tour(x, z, q['k']); X, Y, Z = a+q['o'][0]+o[0], y+q['y']+o[1], b+q['o'][1]+o[2]
                if not (0 <= X < W and 0 <= Z < W and 0 <= Y): continue
                if e == 'air': m.pop((X,Y,Z), None)
                else: m[X,Y,Z] = (tourne_etat(e, q['k']), g)
        if s.genre == 'arrivee':
            q = next((q for q in s.pieces if q['n'] == 'intendant'), None)
            for (x,y,z), (e, g) in (piece('intendant')['m'].MEMOIRES.items() if q else ()): a, b = tour(x, z, q['k']); met(a+q['o'][0], y+q['y'], b+q['o'][1], tourne_etat(e, q['k']), g)
        for (x,z), n in sorted(s.props.items()):
            if (x,z) not in s.T or (x,z) in s.fixe: continue
            y = s.T[x,z]
            if (x+o[0],y+1+o[1],z+o[2]) in m and n != 'pnj': continue
            if n == 'lampadaire': met(x,y+1,z,'val_socle',4); met(x,y+2,z,'jade_fence[east=false,north=false,south=false,west=false]',4); met(x,y+3,z,'jade_fence[east=false,north=false,south=false,west=false]',4); met(x,y+4,z,'val_lampe_miel',4)
            elif n == 'entree':
                for h in (1,2): met(x,y+h,z,'val_appareil',4)
                met(x,y+3,z,'val_liseret_jade',4); met(x,y+4,z,'val_brasero',4)
            elif (x+o[0],y+1+o[1],z+o[2]) not in m and (x,z) not in s.dalles: met(x,y+1,z,f"pnj:{['val_habitant_ivoire','val_habitant_jade','val_habitant_turquoise','val_habitant_jade_echarpe','val_habitant_ivoire_echarpe','val_enfant_jade','val_enfant_ivoire','val_habitant_turquoise_echarpe'][A.entier(8)]}[geste=repos,t=0,yaw={A.entier(12)*30}]",4)
        pris = {(k[0]-o[0],k[2]-o[2]) for k, v in m.items() if v[1]}; arbres = []
        for _ in range(int(W*W/60)):                                     # arbres loin des toits
            x, z = A.entier(W-10)-r+5, A.entier(W-10)-r+5
            if s.eau(x,z) or (x,z) in s.route or any(b[0]-5 <= x <= b[2]+5 and b[1]-5 <= z <= b[3]+5 for b in s.corps()) or any(math.hypot(x-a,z-b) < 7 for a,b in arbres) or any((x+a,z+b) in s.route for a in (-2,0,2) for b in (-2,0,2)): continue
            if math.hypot(x,z) < s.portee*.7 and A.entier(3): continue
            arbres.append((x,z)); bat = {(k[0]-o[0],k[1]-o[1],k[2]-o[2]) for k in ()}
            import random; plan.arbre(m, x+o[0], s.T[x,z]+1+o[1], z+o[2], 5+A.entier(3), random.Random(x*131+z), dim, {}, (0,0,0))
        for (x,z), t in s.T.items():
            X, Y, Z = x+o[0], t+1+o[1], z+o[2]
            if s.eau(x,z) or (X,Y,Z) in m or m.get((X,Y-1,Z), ('',))[0] != V['herbe']: continue
            v = A.reel()
            if v < .17: m[X,Y,Z] = (V['brin'], 0)
            elif v < .20: m[X,Y,Z] = (V['plantes'][A.entier(4)], 0)
            elif s.riviere is None and v > .9985: pass
        if s.riviere:
            for (x,z), t in s.T.items():
                if s.eau(x,z) and A.reel() < .02 and (x+o[0],s.YW+1+o[1],z+o[2]) not in m and m.get((x+o[0],s.YW+o[1],z+o[2]),('',))[0] == 'eau': met(x,s.YW+1,z,'val_nenuphar')
        s.o, s.dim = o, dim; s.peupler(m, met); return m
    # ---- 6 bis. la garde et les bêtes. Leur propre hasard : le plan du village ne change pas
    GARDE = dict(arrivee=['rempart_ivoire','archer_jade','cavalier_ivoire','eclaireuse_jade','archer_ivoire','rempart_jade'], bourg=['rempart_jade','archer_ivoire','cavalier_jade','eclaireuse_ivoire'], village=['archer_jade','eclaireuse_jade','rempart_ivoire'], hameau=['eclaireuse_ivoire','archer_ivoire'])
    def peupler(s, m, met):
        A = Alea(s.graine*31+7); o, r = s.o, s.rayon; V = plan.VAL; herbes = {V['brin'], *V['plantes']}; s.betes = []; pris = []
        def libre(x, z, l=0, h=2):
            if any((x+a,z+b) not in s.T or s.eau(x+a,z+b) or s.T[x+a,z+b] != s.T[x,z] for a in range(-l,l+1) for b in range(-l,l+1)) or (x,z) in s.dalles: return False
            return not any(m.get((x+a+o[0], s.T[x,z]+y+o[1], z+b+o[2]), (V['brin'],))[0] not in herbes for a in range(-l,l+1) for b in range(-l,l+1) for y in range(1,h+1))
        def pose(x, z, n, yaw, geste='repos', t=0, y=None): met(x, s.T[x,z]+1 if y is None else y, z, f'pnj:{n}[geste={geste},t={t},yaw={round(yaw)}]', 4); s.betes.append((n,x,z)); pris.append((x,z))
        loin = lambda x, z, d: all(math.hypot(x-a, z-b) >= d for a, b in pris)
        R = []                                                           # cases du milieu des rues, avec leur direction
        for q in s.rues:
            P = q['p']
            for i in range(4, len(P)-2, 2): R.append((round(P[i][0]), round(P[i][1]), -math.degrees(math.atan2(P[i+2][0]-P[i-2][0], P[i+2][1]-P[i-2][1])), q['l'], i == len(P)-3 or i == len(P)-4, q['nom']))
        A.melange(R); large = [c for c in R if c[3] >= 4 and libre(c[0], c[1], 1, 4)] or [c for c in R if libre(c[0], c[1], 1, 4)]
        # les golems : le premier près de la place, l'autre à l'autre bout du village
        s.golems = []
        for i in range(dict(arrivee=2, bourg=2).get(s.genre, 1)):
            if not large: break
            c = min(large, key=lambda c: abs(math.hypot(c[0],c[1])-s.rp-9)) if i == 0 else max(large, key=lambda c: min(math.hypot(c[0]-s.golems[0][0], c[1]-s.golems[0][1]), s.portee*1.1)-.3*abs(math.hypot(c[0],c[1])-s.portee*.6))
            s.golems.append(c[:2]); a = c[2]; f = (round(-math.sin(math.radians(a))*2), round(math.cos(math.radians(a))*2)); e = (c[0]+f[0], c[1]+f[1])
            if i == 0 and libre(*e): pose(*c[:2], 'golem_de_selenite', a, 'fleur', 2.4); pose(*e, 'val_enfant_ivoire', a+180)          # il tend sa fleur à un enfant
            else: pose(*c[:2], 'golem_de_selenite', a, 'marche', .4)
        # un lancier au bout de chaque grande rue, le reste de la garde en ronde
        for q in s.rues:
            P = q['p']
            if q['nom'] in ('rue','rue haute','rue du pont') and len(P) > 30:
                for i in range(len(P)-3, len(P)-12, -1):
                    x, z = round(P[i][0]), round(P[i][1])
                    if libre(x, z) and loin(x, z, 4): pose(x, z, ('lancier_ivoire','lancier_jade')[len(pris)%2], -math.degrees(math.atan2(P[i][0]-P[i-3][0], P[i][1]-P[i-3][1]))); break
        for n in s.GARDE[s.genre]:
            g = n.startswith('cavalier'); c = next((c for d in (16,10,6) for c in (large if g else R) if loin(c[0], c[1], d) and libre(c[0], c[1], 1 if g else 0, 4 if g else 3)), None)
            if c: pose(*c[:2], n, c[2]+(180 if A.entier(2) else 0), 'marche_calme' if n[:3] == 'ecl' else 'marche', .3+.1*A.entier(4))
        for b, n in (('soigneur','soigneuse_turquoise'),('magie','prismiste_turquoise' if os.path.exists(f"{blocs.ASSETS}/behemothmoon/creatures/prismiste_turquoise.glb") else 'prismiste_jade')):          # devant leur maison
            q = next((q for q in s.pieces if q['n'] == b), None)
            if not q: continue
            f = ('south','west','north','east')[q['k']]; g = DV[f]; h = DV[CCW[f]]; x, z = q['porte']
            c = next(((x+g[0]*i+h[0]*j, z+g[2]*i+h[2]*j) for i in (0,1,2) for j in (1,-1,2,-2) if libre(x+g[0]*i+h[0]*j, z+g[2]*i+h[2]*j)), None)
            if c: pose(*c, n, {'south':0,'west':90,'north':180,'east':-90}[f])
        # ---- les bêtes, dehors, à l'écart des rues
        B = [q['boite'] for q in s.pieces]; ecart = lambda x, z: min(math.hypot(max(b[0]-x,0,x-b[2]), max(b[1]-z,0,z-b[3])) for b in B)
        rue = [c for c in s.route if (c[0]+c[1])%3 == 0]; P = []
        for _ in range(700):
            x, z = A.entier(2*r-7)-r+4, A.entier(2*r-7)-r+4
            if libre(x, z, 1, 3) and (x,z) not in s.route: e = ecart(x, z); P.append((x, z, e, min(math.hypot(x-a, z-b) for a, b in rue)))
        def pre(e0, d0, d=7, l=99): return next((c for c in P if c[2] >= e0 and d0 <= c[3] <= l and loin(c[0], c[1], d)), None)
        c = pre(5, 5)
        if c:                                                            # une petite harde de valcornes
            for i, (n, a, b) in enumerate((('valcorne_male',0,0),('valcorne_femelle',3,1),('valcorne_petit',2,3),('valcorne_femelle',-2,3))):
                v = next(((c[0]+a+i_, c[1]+b+j_) for i_ in (0,1,-1) for j_ in (0,1,-1) if libre(c[0]+a+i_, c[1]+b+j_)), None)
                if v and v not in pris: pose(*v, n, A.entier(360), 'broute' if n != 'valcorne_petit' else 'repos', .4*i)
        c = max((c for c in P if loin(c[0], c[1], 14)), key=lambda c: min(c[2], c[3]), default=None)
        if c and min(c[2], c[3]) >= 9: pose(c[0], c[1], 'lynx_du_val', A.entier(360), 'repos-couche', .3)          # le plus loin possible des maisons : il attaque si l'on reste près de lui
        for _ in range(2):
            c = pre(3, 3, 12)
            if c:                                                        # un affleurement, et le sonde-roche dessus
                for a, b in ((0,0),(1,0),(0,1),(-1,0)): met(c[0]+a, s.T[c[0],c[1]]+1, c[1]+b, 'lunar_stone' if a or b else 'cobbled_lunar_stone')
                pose(c[0], c[1], 'sonde_roche', A.entier(360), 'veille', .3, y=s.T[c[0],c[1]]+2)
        c = pre(2, 4, 6); k = 0
        for (x, z, e, d) in sorted(P, key=lambda q: math.hypot(q[0]-c[0], q[1]-c[1])) if c else ():          # un groupe d'oriflammes au-dessus d'une prairie dégagée
            if k == 3: break
            h = (8,10,7)[k]
            if loin(x, z, 3) and not any((x+o[0]+a, s.T[x,z]+y+o[1], z+o[2]+b) in m for a in (-1,0,1) for b in (-1,0,1) for y in range(h-2,h+4)): pose(x, z, 'oriflamme_du_val', 40*k, 'flotte', .5*k, y=s.T[x,z]+h); k += 1
        cime = {}
        for (x,y,z), (e, g) in m.items():
            if e.startswith('jade_leaves') and g == 0: cime[x,z] = max(cime.get((x,z), 0), y)
        C = sorted((c, h) for c, h in cime.items() if (c[0],h+1,c[1]) not in m); A.melange(C); k = 0
        for (x,z), h in C:                                               # deux plieurs de cime sur les jades
            if k == 2: break
            if loin(x-o[0], z-o[2], 12): pose(x-o[0], z-o[2], 'plieur_de_cime', A.entier(360), 'perche', .3, y=h+1-o[1]); k += 1
        if s.riviere:
            E = A.melange([(x,z) for (x,z) in s.T if s.eau(x,z) and max(abs(x),abs(z)) < r-4 and all(s.eau(x+a,z+b) and m.get((x+a+o[0],s.YW-1+o[1],z+b+o[2]),('',))[0] == 'eau' for a in (-1,0,1) for b in (-1,0,1))]); prox = [c for c in E if math.hypot(*c) < s.portee*1.1] or E
            for n, k in (('poisson_de_jade',6),('deux_rames',4)):        # des bancs : chacun près du premier
                if not prox: break
                c = prox[A.entier(len(prox))]
                for v in [v for v in E if math.hypot(v[0]-c[0], v[1]-c[1]) < 5][:k]: pose(*v, n, 20+A.entier(40), 'stationnaire' if n[0] == 'p' else 'nage', .1*A.entier(9), y=s.YW-1)
            L = A.melange([(x,z) for (x,z) in s.T if not s.eau(x,z) and libre(x,z,0,3) and (s.eau(x+1,z) or s.eau(x-1,z)) and (x,z) not in s.route and s.T[x,z] <= s.YW+1])
            for (x,z) in L:
                if sum(b[0] == 'echassier_ilun' for b in s.betes) == 3: break
                if loin(x, z, 7) and ecart(x, z) > 2: pose(x, z, 'echassier_ilun', -90 if s.eau(x+1,z) else 90, ('veille','picore','lisse-plumes')[A.entier(3)], .5)
    def ronde(s, w):
        """le golem (1,65 de large, 3,41 de haut) peut-il aller au bout de chaque rue ? Part des points de rue qu'il approche à moins de trois blocs"""
        import robot; o = s.o; M = robot.Marcheur(w, (3, 3, s.dim[0]-4, s.dim[2]-4), saut=17, demi=13.2, haut=54.5, coin=8); g = s.golems[0]; x, z = g[0]+o[0], g[1]+o[2]; y = (s.T[g]+1+o[1])*16
        dep = next(((a, b, y+k) for k in (0,8,16) for a, b in ((x,z),(x-1,z),(x,z-1),(x-1,z-1)) if not M.touche(a*16+16, y+k, b*16+16)), None)
        if not dep: return 0, ['le golem est coincé où il se tient']
        pres = {(a+i+o[0], b+j+o[2]) for a, b in s.route for i in (-2,-1,0,1,2) for j in (-2,-1,0,1,2)} | {(a+o[0], b+o[2]) for a in range(-s.rp-1,s.rp+2) for b in range(-s.rp-1,s.rp+2)}; vu = {dep}; F = collections.deque([dep])
        while F:
            n = F.popleft()
            for d in DV:
                v = M.glisse(n, d)
                if v and (v[0],v[1]) in pres and v not in vu: vu.add(v); F.append(v)
        sol = {(v[0]-o[0], v[1]-o[2]) for v in vu}; tot = bon = 0; ko = []
        for q in s.rues:
            k = [any((round(p[0])+a, round(p[1])+b) in sol for a in range(-3,4) for b in range(-3,4)) for p in q['p'][::3]]; tot += len(k); bon += sum(k)
            if sum(k) < .9*len(k): ko.append(f"{q['nom']} vers ({round(q['p'][-1][0])}, {round(q['p'][-1][1])}) : {sum(k)}/{len(k)}")
        return round(100*bon/tot), ko
    def occupe_bat(s):
        if not hasattr(s, '_ob'): s._ob = {(tour(x,z,q['k'])[0]+q['o'][0], tour(x,z,q['k'])[1]+q['o'][1]) for q in s.pieces for (x,y,z) in piece(q['n'])['bat'] if y >= 0}
        return s._ob
    def corps(s):
        if not hasattr(s, '_co'):
            s._co = []
            for q in s.pieces: b = piece(q['n'])['corps']; c = [tour(b[i], b[j], q['k']) for i, j in ((0,1),(2,3))]; X = sorted((c[0][0],c[1][0])); Z = sorted((c[0][1],c[1][1])); s._co.append((X[0]+q['o'][0], Z[0]+q['o'][1], X[1]+q['o'][0], Z[1]+q['o'][1]))
        return s._co
    def compte(s): return collections.Counter(q['n'] for q in s.pieces)
    def noms(s):
        c = s.compte(); t = lambda n: piece(n)['m'].TITRE; return ', '.join(t(n)+(f' × {k}' if k > 1 else '') for n, k in c.items() if not n.startswith('etal'))
    def garde(s):
        c = collections.Counter(maquette.nom(f'pnj:{b[0]}[yaw=0]') for b in s.betes if not b[0].startswith('val_enfant')); return ', '.join(n+(f' × {k}' if k > 1 else '') for n, k in c.items())+('. Au Temple : les deux gardiens royaux. Sur le quai de l’intendant : le Gardien des mémoires.' if s.genre == 'arrivee' else '.')
    def portraits(s, w):
        """des vues toutes prêtes sur les golems et les autres : le village est grand"""
        o = s.o; L = []; V = lambda n, x, y, z, yaw, d, h: L.append(dict(n=n, v=[math.radians(-yaw)+.35, .22, d, [x+.5, y+h, z+.5]]))
        P = [(k, e) for k, (e, g) in w.items() if e.startswith('pnj:')]; g = [q for q in P if 'golem_de_selenite' in q[1]]
        for i, (k, e) in enumerate(g): V('Golem' if len(g) == 1 else f'Golem {i+1}', *k, float(blocs.lire(e)[1]['yaw']), 15, 1.6)
        for n, m, d, h in (('Cavalier','cavalier_',14,1.6),('Valcornes','valcorne_male',14,1),('Mémoires','gardien_des_memoires',11,1.2)):
            q = next((q for q in P if m in q[1]), None)
            if q: V(n, *q[0], float(blocs.lire(q[1])[1]['yaw']), d, h)
        return L
    def batiment(s):
        w = s.monde(); o = s.o; r = s.rayon; d = min(((x,z) for (x,z) in s.route if (x,z) in s.T), key=lambda c: abs(math.hypot(*c)-s.rp-9)+.01*c[0]); yaw = math.atan2(-d[0], -d[1]); T = {'arrivee':'Village d’arrivée','bourg':'Bourg','village':'Village','hameau':'Hameau'}[s.genre]
        F = dict(croisee='Deux rues qui se croisent sur la place.', rue='Un village-rue, tout en longueur.', etoile='Des rues en étoile autour de la place.', ronde='Une rue en anneau autour de la place, coupée de rayons.', coteau='Deux rues de niveau à flanc de colline, reliées par une montée.', rive='Une rue le long de l’eau, des ruelles et un pont.')[s.forme]
        dist = 2.1*r; vues = [('Vue',.5,.5),('Autre côté',.5+math.pi,.5),('Est',2.0,.4),('Ouest',-1.1,.4),('Dessus',0,1.5)]
        return dict(id=f'{s.genre}_{s.forme}_{s.graine}', nom=s.nom or T, sous=T+' · '+F, fiche=f'<section><h2>Ce qu’il y a là</h2><p>{sum('etal' not in q for q in s.pieces)} bâtiments et parcelles : {s.noms()}.</p></section><section><h2>Qui garde le village</h2><p>{s.garde()}</p></section>', scenes=[dict(nom='Jour', monde=w, tops=s.T, dim=s.dim, o=o, centre=[o[0], o[1]+6, o[2]], entree=[d[0]+o[0], s.T[d]+1.6+o[1], d[1]+o[2], yaw], vues=[dict(n=n, v=[a,b,dist*(1.15 if b > 1 else 1)]) for n,a,b in vues]+s.portraits(w))])
    # ---- 7. contrôle : un habitant part de la place et va dans chaque pièce de chaque bâtiment, sans sauter
    def controle(s):
        import robot; ko = []; w = s.monde(); o = s.o; r = s.rayon
        M = robot.Marcheur(w, (2, 2, s.dim[0]-3, s.dim[2]-3)); permis = {(x+a+o[0],z+b+o[2]) for (x,z) in s.route for a in (-1,0,1) for b in (-1,0,1)} | {(x+o[0],z+o[2]) for b in s.boites for x in range(b[0]-1,b[2]+2) for z in range(b[1]-1,b[3]+2)}
        q0 = s.pieces[0]; dep = piece(q0['n'])['m'].PIECES['halle' if q0['n'] == 'place_halle' else 'place']; x, z, y = dep[0]+o[0], dep[2]+o[2], (dep[1]+q0['y']+o[1])*16+9
        while not M.touche(x*16+8, y-.25, z*16+8) and y > 0: y -= .25
        d0 = (x, z, y); vu = {d0}; arr = collections.defaultdict(list); F = collections.deque([d0])
        while F:
            n = F.popleft()
            for d in DV:
                v = M.glisse(n, d)
                if v is None or (v[0],v[1]) not in permis: continue
                arr[v].append(n)
                if v not in vu: vu.add(v); F.append(v)
        ret = {d0}; F = collections.deque([d0])
        while F:
            for v in arr[F.popleft()]:
                if v not in ret: ret.add(v); F.append(v)
        ok = collections.defaultdict(list)
        for x, z, y in vu & ret: ok[x,z].append(y)
        n = 0
        for q in s.pieces:
            m = piece(q['n'])['m']; perdu = []
            for nom, (x,y,z) in {**m.PIECES, **m.BUTS}.items():
                if nom in getattr(m, 'EN_SAUTANT', ()): continue
                n += 1; a, b = tour(x, z, q['k']); h = (y+q['y']+o[1])*16
                if not any(abs(v-h) <= 9.7 for v in ok.get((a+q['o'][0]+o[0], b+q['o'][1]+o[2]), ())): perdu.append(nom)
            if perdu: ko.append(f"{q['n']} (tourné {q['k']}, porte {q['porte']}, sol {q['y']}) : {len(perdu)} endroits hors d'atteinte, dont {perdu[0]}")
        for (x,z) in s.route:                                            # la rue elle-même reste libre, de la place jusqu'au bout
            pass
        s.vus = ok; return n, ko
IMPORTANT = set(METIERS+['auberge','chapelle','magie'])
def village(genre, forme, graine, essais=8, **k):
    """tire jusqu'à huit fois, garde le premier village complet, sinon le moins incomplet"""
    meil = None
    for i in range(essais):
        v = Village(genre, forme, graine+i*7919, **k); n = len([m for m in v.manque if m in IMPORTANT])*10+('mine' in v.manque and genre != 'hameau')*5+len(v.manque)*.1+min(v.raides,1)*30; v.essai = i
        if meil is None or n < meil[0]: meil = (n, v)
        if n < 5: break
    return meil[1]
# ---- villages d'exemple
def colline(a, b, c): return lambda x, z: a*math.sin(x*.035+b)*math.cos(z*.031+c)+1.4*math.sin((x+z)*.09+b)
COTEAU = lambda x, z: -.16*z+1.2*math.sin(x*.05)+.8*math.sin(z*.13)
RIV = lambda z: 40+4*math.sin(z*.045+.6)
EXEMPLES = [dict(genre='arrivee', forme='croisee', graine=11, relief=colline(2.2,1,2), riviere=lambda z: 62+3*math.sin(z*.05), nom='Le village d’arrivée'),
            dict(genre='bourg', forme='ronde', graine=23, relief=colline(3,2,.5), nom='Bourg en anneau'),
            dict(genre='village', forme='rive', graine=31, relief=colline(2.5,.3,1), riviere=RIV, nom='Village de la rive'),
            dict(genre='village', forme='rue', graine=47, relief=colline(3,4,2), nom='Village-rue'),
            dict(genre='bourg', forme='etoile', graine=59, relief=colline(3,3,3), nom='Bourg en étoile'),
            dict(genre='hameau', forme='coteau', graine=67, relief=COTEAU, nom='Hameau du coteau')]
if __name__ == '__main__':
    import time
    V = []
    for e in EXEMPLES:
        t = time.time(); v = village(**e); V.append(v); print(f"{v.nom:24} {len(v.pieces):3} pièces, rayon {v.rayon}, manque {v.manque}, {time.time()-t:.1f} s")
    if '-c' in sys.argv:
        for v in V:
            t = time.time(); n, ko = v.controle(); print(f'{v.nom:24} {n} endroits à atteindre, {len(ko)} bâtiment(s) en défaut, {time.time()-t:.0f} s')
            for k in ko: print('   -', k)
            p, ko = v.ronde(v.monde()); c = collections.Counter(b[0] for b in v.betes); print(f'{"":24} golem : {p} % des rues à sa portée', *ko, sep='\n   - '); print('  ', ', '.join(f'{k} {n}' for k, n in c.items()))
    if '-o' in sys.argv:
        s = sys.argv[sys.argv.index('-o')+1]; h = maquette.page('Villages du Val', "Villages d'exemple du Val, assemblés avec les bâtiments validés du mod Béhémoon. Chaque graine donne une forme différente.", 'Villages du Val', [v.batiment() for v in V]); open(s, 'w').write(h); print(s, len(h)//1024, 'Ko')
