"""python3 robot.py val/tisserand […] [-v] : contrôle chaque bâtiment sur chaque terrain. Une ligne par bâtiment, le détail seulement s'il y a un défaut.
Un bâtiment (module) donne : BAT, PARCELLE, DEPART, BUTS {nom: case}, PIECES {nom: case} (toutes reliées SANS SORTIR), DEDANS [(x0,y0,z0,x1,y1,z1)] volumes intérieurs murs compris,
OUVERT [volumes] parties ouvertes au vent (on n'y cherche que les trous du toit), LIMITES (x0,z0,x1,z1) si l'on marche plus loin que la parcelle (galeries), ENCLOS {nom: case} qui doit rester fermé, EN_SAUTANT (noms) où un habitant n'a pas à aller,
TERRASSES [volumes] à ciel ouvert où l'on circule, BAIES [cases] ouvertures voulues, METIER (ou None), AUSSI (autres métiers accueillis),
PAR_DEHORS {nom: case} facultatif : à atteindre sans passer par la maison (un escalier extérieur, par exemple)."""
import sys, os, collections, functools
import blocs, maquette, plan
from blocs import lire
from plan import DV, CCW, OPP
DEBUG = '-v' in sys.argv
POSTES = maquette.POSTES
FLEURS = {'moonbloom','starpetal','lunar_lily','jade_bell','dawn_tulip','selenite_rose','starlace','night_orchid','jade_fern','selenian_grass'}
SOLS = {'selenian_grass_block','selenian_soil','jade_moss','selenian_farmland','crescent_moss','bloc_mousse_douce'}
SOUS = {'val_lampe_miel_haute','val_lampe_sel_haute','jade_vines','violet_vines'}
SUR = {'val_lampe_miel','val_lampe_sel','val_passage','val_tapis_ilun','val_tapis_jardin','tapis_mousse_douce','val_vase','val_fleuron','val_faitage','val_banc','val_bassin','val_rive','val_angle','val_tonneau','val_caisse','val_lit','val_chaise','val_table','val_buffet','val_archives','val_service','table_du_val','table_auberge','tabouret_val'}
masque = functools.lru_cache(None)(lambda e: blocs.masque(blocs.etat(e)))
coll = functools.lru_cache(None)(lambda e: tuple(maquette.collision(e)))
V6 = [(0,-1,0),(0,1,0),(0,0,-1),(0,0,1),(-1,0,0),(1,0,0)]; OP = [1,0,3,2,5,4]

NENUPHARS = ('moon_lily', 'val_nenuphar')
class Marcheur:
    """Un vrai corps qui avance, pas une case : 0,6 de large, 1,95 de haut, comme un habitant. Il monte 0,6 sans sauter (une marche prise de face).
    Portes et portillons ouverts, sauf ferme=True. saut : hauteur qu'il franchit, en seizièmes."""
    def __init__(s, monde, limites, ferme=False, saut=9.6, demi=4.79, haut=31.2, coin=0):
        s.m, s.l, s.saut, s.cache = monde, limites, saut, {}; s.ferme = ferme; s.r, s.h, s.c = demi, haut, 8+coin          # coin=8 : une bête de deux cases de large, centrée sur l'angle de quatre cases
    def boites(s, c):
        if c in s.cache: return s.cache[c]
        e = s.m.get(c, (None,))[0]; r = ()
        if e and e != 'eau' and not e.startswith('pnj:'):
            if ('_door[' in e or '_fence_gate[' in e) and ('open=true' in e) == s.ferme: e = maquette.bascule(e)
            r = tuple((b[0]+16*c[0], b[1]+16*c[1], b[2]+16*c[2], b[3]+16*c[0], b[4]+16*c[1], b[5]+16*c[2]) for b in coll(e))
        s.cache[c] = r; return r
    def touche(s, x, y, z):
        a, b, c, d = x-s.r, x+s.r, z-s.r, z+s.r; h = y+s.h
        for i in range(int(a//16), int(b//16)+1):
            for k in range(int(c//16), int(d//16)+1):
                for j in range(int(y//16)-1, int(h//16)+1):
                    for q in s.boites((i,j,k)):
                        if q[0] < b and q[3] > a and q[2] < d and q[5] > c and q[1] < h and q[4] > y+.01: return True
        return False
    def glisse(s, n, d):
        x, z, y = n; px, pz = x*16+s.c, z*16+s.c; dx, dz = DV[d][0], DV[d][2]; chute = 0
        if not (s.l[0] <= x+dx <= s.l[2] and s.l[1] <= z+dz <= s.l[3]): return None
        for _ in range(8):
            qx, qz = px+2*dx, pz+2*dz
            if s.touche(qx, y, qz):
                for r in (1,2,4,8,8.25,s.saut):
                    if r <= s.saut and not s.touche(px, y+r, pz) and not s.touche(qx, y+r, qz): y += r; break
                else: return None
            px, pz = qx, qz
            for q in (4,1,.25):
                while chute < 50 and not s.touche(px, y-q, pz): y -= q; chute += q
        return None if chute >= 50 else (x+dx, z+dz, round(y*4)/4)
    def tout(s, dep):
        """cases atteintes, et cases d'où l'on revient"""
        vu = {dep}; F = collections.deque([dep]); arr = collections.defaultdict(list)
        while F:
            n = F.popleft()
            for d in DV:
                r = s.glisse(n, d)
                if r is None: continue
                arr[r].append(n)
                if r not in vu: vu.add(r); F.append(r)
        ret = {dep}; F = collections.deque([dep])
        while F:
            for r in arr[F.popleft()]:
                if r not in ret: ret.add(r); F.append(r)
        return vu, ret
def habitant(monde, o, m, ko):
    """tout ce qu'un habitant doit pouvoir faire sans sauter, et ce que les clôtures doivent tenir fermé"""
    x0,z0,x1,z1 = getattr(m, 'LIMITES', m.PARCELLE); L = (x0+o[0]-1, z0+o[2]-1, x1+o[0]+1, z1+o[2]+1); E = lambda q: monde.get(q, (None,))[0]
    pos = lambda c: (c[0]+o[0], c[2]+o[2], (c[1]+o[1])*16)
    def au_sol(M, c):
        x, z, y = pos(c); y += 9
        while not M.touche(x*16+8, y-.25, z*16+8) and y > 0: y -= .25
        return (x, z, y)
    M = Marcheur(monde, L); P = {**m.PIECES, **m.BUTS}; saute = getattr(m, 'EN_SAUTANT', ())
    if P:
        dep = au_sol(M, next(iter(P.values()))); vu, ret = M.tout(dep); ok = vu & ret; prox = collections.defaultdict(list)
        for x, z, y in ok: prox[x,z].append(y)
        va = lambda c, t=9.7: any(abs(y-(c[1]+o[1])*16) <= t for y in prox.get((c[0]+o[0], c[2]+o[2]), ()))
        for n, c in P.items():
            if n not in saute and not va(c): ko.append(f'un habitant ne peut pas aller à : {n} {c} (sans sauter)')
        d = m.DEPART; r = (min(max(d[0],x0),x1)+o[0], min(max(d[2],z0),z1)+o[2])
        if r not in prox: ko.append(f'un habitant ne peut pas sortir jusqu\'à la rue {(d[0], d[2])}')
        for q, v in monde.items():
            n = lire(v[0])[0]
            if v[1] and (n in POSTES or n == 'val_lit' or n.endswith('_chest')):
                l = (q[0]-o[0], q[1]-o[1], q[2]-o[2])
                if not any(va((l[0]+a, l[1]+h, l[2]+c)) for a in (-1,0,1) for c in (-1,0,1) for h in (0,-1)): ko.append(f'un habitant ne peut pas atteindre : {n} {l}')
        # une étagère à hauteur de tête ne doit pas pendre au-dessus d'une case où l'on marche
        for q, v in monde.items():
            if v[0].startswith(('val_etagere','val_corniche')) and not (E((q[0],q[1]-1,q[2])) and coll(E((q[0],q[1]-1,q[2])))) and coll(E((q[0],q[1]-2,q[2])) or 'eau') and not lire(E((q[0],q[1]-2,q[2])))[0].endswith(('_caisse','_tonneau','_buffet','_archives','_lit','_chest','_vase','_douce','_sechees')):
                y = (q[1]-1)*16
                if any(abs(h-y) < 2 for d in DV.values() for h in prox.get((q[0]+d[0], q[2]+d[2]), ())): ko.append(f'étagère à hauteur de tête, dans le passage : {(q[0]-o[0], q[1]-o[1], q[2]-o[2])}')
    if getattr(m, 'ENCLOS', None):
        C = Marcheur(monde, L, ferme=True, saut=20); vu, _ = C.tout(au_sol(C, (m.DEPART[0], 1, min(m.DEPART[2], z1))))
        for n, c in m.ENCLOS.items():
            if any(x == c[0]+o[0] and z == c[2]+o[2] for x, z, y in vu): ko.append(f'clôture ouverte : {n}, on entre et on sort portillons fermés')

def precieux(m):
    """Alexandre (30/12 et 1/1) : pas de minerai ni de bloc précieux en décor, le joueur doit miner. Dans une mine, `MINERAIS = True` accepte quelques minerais"""
    for q, (e, _) in m.BAT.items():
        n = e.split('[')[0]
        if n.endswith('_ore') and not getattr(m, 'MINERAIS', False) or n.startswith('raw_') or n in ('selenite_block','lunar_silver_block','lunar_steel_block','sanguinite_block','heliorite_block'): yield q, n
def controle(monde, dim, o, m):
    porte, buts = m.DEPART, {**m.PIECES, **m.BUTS}
    monde = {q: (('eau', 0) if v[0].startswith(('lumen_frond','selenian_seagrass')) else v) for q, v in monde.items()}
    W, H, L = dim; E = lambda q: monde.get(q, (None,0))[0]; ko = []
    loc = lambda q: (q[0]-o[0], q[1]-o[1], q[2]-o[2]); dit = lambda t, q: ko.append(f'{t} en {loc(q)} : {E(q)}')
    S = getattr(m, 'SOLS', plan.VAL); bat = [q for q, v in monde.items() if v[1] and not v[0].startswith('pnj:')]; pnj = [q for q, v in monde.items() if v[0].startswith('pnj:')]
    # 1. rien ne flotte : tout tient au sol par des faces, arêtes de toit comprises
    vus = set(q for q, v in monde.items() if not v[1] and v[0] != 'eau'); F = collections.deque(vus)
    bs = set(bat)
    while F:
        x,y,z = F.popleft()
        for dx in (-1,0,1):
            for dy in (-1,0,1):
                for dz in (-1,0,1):
                    n = abs(dx)+abs(dy)+abs(dz)
                    if n == 1 or n == 2 and dy and any(w in (E((x,y,z)) or '') for w in ('_escalier','_stairs')):
                        q = (x+dx,y+dy,z+dz)
                        if q in bs and q not in vus: vus.add(q); F.append(q)
    for q in bat:
        if q not in vus and not (E(q) in NENUPHARS and E((q[0],q[1]-1,q[2])) == 'eau'): dit('flotte', q)
    # rien ne doit crever le toit, sauf la cheminée et ce qui est voulu
    pl = getattr(m, 's', None)
    for q in bat if hasattr(pl, 'surface') else ():
        l = loc(q)
        if monde[q][1] != 1 and (l[0],l[2]) in pl.surface and l[1] >= pl.surface[l[0],l[2]] and l not in pl.perce and not E(q).startswith('val_fleuron'): dit('dépasse du toit', q)
    # 2. chaque pièce a son appui
    haut = lambda e: bool(e) and (masque(e) >> 1 & 1 or any(b[4] >= 15 for b in coll(e)))
    for q in bat:
        x,y,z = q; e = E(q); n, p = lire(e); b, h = E((x,y-1,z)), E((x,y+1,z)); vois = lambda d: E((x+DV[d][0],y,z+DV[d][2]))
        if n in FLEURS and lire(b or '')[0] not in SOLS | {S['herbe'], S['terre']}: dit('fleur sans terre', q)
        if n in SOUS and not (h and (masque(h) & 1 or lire(h)[0] == n or lire(h)[0] == 'jade_fence')): dit('suspension sans attache', q)
        if n in NENUPHARS and not (b == 'eau' and not any(E((x+a,y,z+c)) == 'eau' for a,c in ((1,0),(-1,0),(0,1),(0,-1)))): dit('nénuphar enfoncé dans l\'eau, il doit flotter dessus', q)
        if n in SUR and not b and lire(h or '')[0] != 'jade_fence': dit('posé dans le vide', q)
        if n == 'firefly_jar' and not (h if p['hanging'] == 'true' else b): dit('bocal sans appui', q)
        if n in ('val_arche','val_ogive') and n == 'val_arche' and not vois(CCW[OPP[p['facing']]] if False else {'south':'west','west':'north','north':'east','east':'south'}[p['facing']]): dit('console sans mur', q)
        if n.startswith('val_tenture'):
            t = q if p['part'] == '1' else (x,y+1,z)
            r = (t[0]+DV[OPP[p['facing']]][0], t[1], t[2]+DV[OPP[p['facing']]][2])
            if p['part'] == '1' and not (E((x,y+1,z)) or E(r)): dit('étoffe accrochée à rien', q)
            a = E((x, y+(1 if p['part']=='0' else -1), z))
            if not a or lire(a)[0] != n or lire(a)[1]['part'] == p['part']: dit('étoffe incomplète', q)
        if n == 'jade_door':
            a = E((x, y+(1 if p['half']=='lower' else -1), z))
            if not a or lire(a)[0] != n: dit('porte incomplète', q)
            if p['half'] == 'lower' and not haut(b): dit('porte sans seuil', q)
        if n == 'val_oculus':
            d = DV[CCW[p['facing']]]; k = int(p['part']); a = (x-d[0]*(k%3), y-k//3, z-d[2]*(k%3))
            for i in range(9):
                c = E((a[0]+d[0]*(i%3), a[1]+i//3, a[2]+d[2]*(i%3)))
                if not c or not c.startswith('val_oculus') or f'part={i}' not in c: dit('verrière incomplète', q); break
        if n in ('val_huis','val_grande_porte') and p.get('open') != 'true': dit("porte que les habitants n'ouvrent pas", q)
        if n in POSTES and POSTES[n] != m.METIER and POSTES[n] not in getattr(m, 'AUSSI', ()): dit("poste d'un autre métier", q)
        if n == 'val_lit':
            d = DV[p['facing']]; k = 1 if p['part'] == 'foot' else -1; a = E((x+k*d[0], y, z+k*d[2]))
            if not a or lire(a)[0] != n or lire(a)[1]['part'] == p['part'] or lire(a)[1]['facing'] != p['facing']: dit('lit en deux', q)
        if n == 'val_etoffe' and p['partie'] == 'haut' and not h: dit('étoffe accrochée à rien', q)
        if n == 'val_etoffe' and p['partie'] != 'haut' and lire(h or '')[0] != n: dit('étoffe coupée', q)
        if n.endswith('_fence') and monde[q][1] == 4 and loc(q)[1] == 1 and e.count('true') < 2 and b and masque(b) >> 1 & 1 and not h: dit('barrière qui ne se raccorde à rien', q)
        if n.endswith('_door') and p['half'] == 'lower':
            for d in (p['facing'], OPP[p['facing']]):
                for k in (0,1):
                    c = E((x+DV[d][0], y+k, z+DV[d][2]))
                    if c and coll(c) and 'escalier' not in c and '_stairs' not in c and max(b_[4]-b_[1] for b_ in coll(c)) > 2: dit(f'porte encombrée par {lire(c)[0]}', q)
        if n.endswith('_chest'):
            if h and masque(h) & 1: dit('coffre qui ne s\'ouvre pas', q)
            bt = getattr(getattr(m, 's', None), 'butin', {}).get(loc(q))
            if not bt: dit('coffre sans table de butin', q)
            elif not os.path.exists(f"{blocs.ASSETS}/../data/behemothmoon/loot_tables/{bt.split(':')[1]}.json"): dit(f'table de butin absente {bt}', q)
        if n in ('val_etagere','val_auvent') and not vois(OPP[p['facing']]): dit('meuble mural sans mur', q)
        if n.endswith('escalier') and (E((x,y+1,z)) or '').split('[')[0] in ('val_passage','val_tapis_ilun','val_tapis_jardin','tapis_mousse_douce'): dit('tapis sur une marche', q)
    # 3. marche : habitants de 1,95 bloc, portes ouvrables, pas de 0,6, saut d'un bloc
    def libre(x, y, z, h=1.95):
        """un corps de 0,6 de large au centre de la case, les pieds à y (en seizièmes)"""
        for j in range(y//16-1, (y+int(h*16))//16+1):
            e = E((x,j,z))
            if not e or '_door[' in e or '_fence_gate[' in e: continue
            for c in coll(e):
                if c[0] < 12.8 and c[3] > 3.2 and c[2] < 12.8 and c[5] > 3.2 and c[1]+16*j < y+h*16-.01 and c[4]+16*j > y+.01: return False
        return True
    @functools.lru_cache(None)
    def appuis(x, z):
        r = []
        if not (0 <= x < W and 0 <= z < L): return r
        for j in range(H):
            e = E((x,j,z))
            if e == 'eau' and E((x,j+1,z)) != 'eau' and libre(x, j*16+8, z): r.append(j*16+8)       # on nage
            if not e or e == 'eau' or '_door[' in e or e.startswith('feu_'): continue
            for t in {round(c[4]) for c in coll(e) if c[0] < 12.8 and c[3] > 3.2 and c[2] < 12.8 and c[5] > 3.2}:
                if libre(x, j*16+t, z) and E((x,(j*16+t)//16,z)) != 'eau': r.append(j*16+t)
        return sorted(set(r))
    # une marche d'escalier offre aussi son demi-niveau
    def voisins(x, y, z):
        for d, (dx,_,dz) in DV.items():
            for t in appuis(x+dx, z+dz):
                k = t-y
                if k > 20: continue                      # une chute, elle, n'a pas de limite : c'est ainsi qu'on trouve les fosses
                e = E((x+dx, (t-1)//16, z+dz)); saut = k > 10 and not (e and (e.endswith(']') and 'escalier' in e and lire(e)[1].get('facing') == d or 'stairs' in e))
                if saut and not libre(x, y+16, z, 1.8): continue
                if k < -10 and not libre(x+dx, t, z+dz, 1.95-k/16): continue      # on ne tombe pas à travers un plancher
                yield (x+dx, t, z+dz), k
    dep = (porte[0]+o[0], None, porte[2]+o[2]); dy = [t for t in appuis(dep[0], dep[2]) if t <= (porte[1]+o[1])*16+16]
    if not dy: return [f'départ impossible en {porte}'], {}
    dep = (dep[0], dy[-1], dep[2]); vu = {dep}; F = collections.deque([dep]); arr = collections.defaultdict(list)
    while F:
        q = F.popleft()
        for r, k in voisins(*q):
            arr[r].append(q)
            if r not in vu: vu.add(r); F.append(r)
    revient = {dep}; F = collections.deque([dep])
    while F:
        for r in arr[F.popleft()]:
            if r not in revient: revient.add(r); F.append(r)
    pieges = [q for q in vu if q not in revient]
    if DEBUG:
        for q in pieges: print('   piège', loc((q[0],q[1]/16,q[2])), 'depuis', [loc((a[0],a[1]/16,a[2])) for a in arr[q]])
    for q in pieges[:6]: ko.append(f'piège : on y entre sans pouvoir ressortir, {loc((q[0], q[1]//16, q[2]))}')
    for nom, (x,y,z) in buts.items():
        if not any(a == x+o[0] and c == z+o[2] and abs(t/16-(y+o[1])) < (4 if 'hors' in nom else .6) for a,t,c in vu): ko.append(f'inaccessible : {nom} {(x,y,z)}')
    # 4. circulation intérieure : de la première pièce à toutes les autres sans mettre un pied dehors
    dans = lambda q, V: any(a <= q[0]-o[0] <= A and b <= q[1]-o[1] <= B and c <= q[2]-o[2] <= C for a,b,c,A,B,C in V)
    tout = list(m.DEDANS)+list(getattr(m, 'OUVERT', ())); circule = tout+list(getattr(m, 'TERRASSES', ())); la = lambda c: [q for q in vu if q[0] == c[0]+o[0] and q[2] == c[2]+o[2] and abs(q[1]/16-(c[1]+o[1])) < .6]
    P = list(m.PIECES.items()); d0 = la(P[0][1]) if P else []
    if d0:
        ici = set(d0); F = collections.deque(d0)
        while F:
            q = F.popleft()
            for r, k in voisins(*q):
                if r not in ici and k > -20 and dans((r[0], -(-r[1]//16), r[2]), circule): ici.add(r); F.append(r)
        for n, c in P[1:]:
            if not any(q in ici for q in la(c)): ko.append(f"il faut sortir pour aller à : {n} {c}")
    # chemins du dehors : ces buts doivent s'atteindre sans traverser la maison (sinon un escalier extérieur bouché passe inaperçu)
    if getattr(m, 'PAR_DEHORS', None):
        ici = {dep}; F = collections.deque([dep])
        while F:
            q = F.popleft()
            for r, k in voisins(*q):
                if r not in ici and not dans((r[0], -(-r[1]//16), r[2]), tout): ici.add(r); F.append(r)
        for n, c in m.PAR_DEHORS.items():
            if not any(q in ici for q in la(c)): ko.append(f'chemin du dehors coupé : {n} {c}')
    # 5. trous : l'air des pièces ne doit pas atteindre le dehors, ni passer par le toit
    ferme = {(a+o[0],b+o[1],c+o[2]) for a,b,c in getattr(m, 'BAIES', ())}
    bouche = lambda q: q in ferme or bool(E(q)) and ('_door[' in E(q) or lire(E(q))[0] in ('val_ogive','val_oculus','val_vitrail','val_rose','val_grande_porte','croissant_hublot','croissant_traversee','legion_rosace'))
    couv = collections.defaultdict(int)
    for (x,y,z), (e, g) in monde.items():
        if g and 'leaves' not in e and not e.startswith(('pnj:','jade_vines','violet_vines')): couv[x,z] = max(couv[x,z], y)
    cols = {(x,z) for a,_,c,A,_,C in tout for x in range(a+o[0], A+o[0]+1) for z in range(c+o[2], C+o[2]+1)}
    dedans = {(a+o[0], c+o[2]) for a,b,c in [*m.PIECES.values(), *m.BUTS.values()]}; air = {(q[0], -(-q[1]//16), q[2]) for q in vu if (q[0],q[2]) in dedans and dans((q[0], -(-q[1]//16), q[2]), tout) and not bouche((q[0], -(-q[1]//16), q[2])) and couv[q[0],q[2]] > -(-q[1]//16)}; F = collections.deque(air); troues = {}; de = {}
    while F:
        q = F.popleft(); a = E(q)
        for d, v in enumerate(V6):
            r = (q[0]+v[0], q[1]+v[1], q[2]+v[2]); b = E(r)
            if r in air or a and masque(a) >> d & 1 or b and masque(b) >> OP[d] & 1 or bouche(r): continue
            if d > 1 and not dans(r, tout) and not dans(q, m.DEDANS): continue                  # sorti par le côté d'une partie ouverte
            if (r[0],r[2]) not in cols:
                if dans(q, m.DEDANS): troues.setdefault('mur percé', []).append(q)
                continue
            if couv[r[0],r[2]] < r[1] and dans(r, getattr(m, 'TERRASSES', ())): continue
            if couv[r[0],r[2]] < r[1]: de.setdefault(r, q); troues.setdefault('trou dans le toit', []).append(r); continue
            air.add(r); de[r] = q; F.append(r)
    if DEBUG:
        for n, l in troues.items():
            q = l[0]; c = [q]
            while q in de and len(c) < 14: q = de[q]; c.append(q)
            print('  ', n, [(loc(q), E(q)) for q in c])
    for n, l in troues.items():
        for q in sorted(set(l))[:4]: ko.append(f'{n} en {loc(q)}')
    # 6. ce qu'il faut pour vivre là : un lit, le poste, tous deux atteignables
    pres = lambda q: any((q[0]+dx, t, q[2]+dz) in vu for dx in (-1,0,1) for dz in (-1,0,1) for t in range(q[1]*16-8, q[1]*16+9))
    noms = collections.defaultdict(list)
    for q in bat: noms[lire(E(q))[0]].append(q)
    if m.METIER:                                                    # LITS : les blocs qui servent de lit chez ce peuple
        LITS = getattr(m, 'LITS', ('val_lit','croissant_matelas','croissant_duvet','legion_paillasse')); tous = [q for n in LITS for q in noms[n]]; lits = [q for q in tous if 'part=foot' not in E(q)]
        if not lits: ko.append('pas de lit')
        if not any(pres(q) for q in tous): ko.append('lit inaccessible') if lits else None
        ps = [q for n in POSTES if POSTES[n] == m.METIER for q in noms[n]]
        if len(ps) < 1: ko.append('pas de poste de travail')
        for q in ps:
            if not pres(q): dit('poste inaccessible', q)
    for q in pnj:
        if E((q[0],q[1]+1,q[2])) and coll(E((q[0],q[1]+1,q[2]))) or not E((q[0],q[1]-1,q[2])) and not any(v in E(q) for v in ('papillon','oriflamme')): dit('habitant mal placé', q)
    # 7. nuit : aucun sol couvert à lumière 0 (seuil d'apparition des monstres dans la dimension)
    lum = {}; F = collections.deque()
    for q, (e, _) in monde.items():
        l = maquette.lumiere(e)
        if l: lum[q] = l; F.append(q)
    while F:
        q = F.popleft(); l = lum[q]; a = E(q)
        if l < 2: continue
        for d, v in enumerate(V6):
            r = (q[0]+v[0], q[1]+v[1], q[2]+v[2])
            if not (0 <= r[0] < W and 0 <= r[1] < H and 0 <= r[2] < L): continue
            b = E(r)
            if a and masque(a) >> d & 1 and not maquette.lumiere(a) or b and masque(b) >> OP[d] & 1 or lum.get(r, 0) >= l-1: continue
            lum[r] = l-1; F.append(r)
    toits = {}
    for (x,y,z), (e, g) in monde.items():
        if g in (1,2): toits[x,z] = max(toits.get((x,z), 0), y)
    sombre = [q for q in vu if dans((q[0], -(-q[1]//16), q[2]), tout) and toits.get((q[0],q[2]), -9) > q[1]//16 and lum.get((q[0], -(-q[1]//16), q[2]), 0) == 0]
    for q in sombre[:6]: ko.append(f'coin sombre couvert : {loc((q[0], q[1]//16, q[2]))}')
    # 8. sol : pas de vide sous la parcelle
    for q in bat:
        if loc(q)[1] == 0 and masque(E(q)) and not E((q[0],q[1]-1,q[2])): dit('vide sous le sol', q)
    return ko, dict(cases=len(vu), blocs=len(bat))

def lancer(m, sites=None):
    import construire; i_fait = False; r = []; vus = set(); i = {}
    for s in construire.scenes(m, sites):
        ko, i = controle(s['monde'], s['dim'], s['o'], m)
        if not i_fait: i_fait = True; habitant(s['monde'], s['o'], m, ko)          # une fois, sur le premier terrain : la parcelle y est la même partout
        for k in ko:
            if k not in vus: vus.add(k); r.append(f"[{s['nom']}] {k}")
    r += [f'bloc précieux en décor en {q} : {n}' for q, n in precieux(m)]
    return r, i
if __name__ == '__main__':
    import construire; total = 0
    for n in [a for a in sys.argv[1:] if not a.startswith('-')]:
        m = construire.module(n); r, i = lancer(m); total += len(r); print(f"{n:20} {len(r)} défaut(s) · {i.get('blocs')} blocs")
        for k in r[:30]: print('   -', k)
    sys.exit(total > 0)
