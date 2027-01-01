"""python3 exporter.py [nom…] : écrit chaque bâtiment validé dans le mod, data/behemothmoon/lieux/<nom>.plan (gzip), lu par lieux/Plan.java.
Format : en-tête, palette d'états, colonnes de tronçons verticaux (un trou = on laisse le terrain, 'air' = on creuse), puis butins, levées, habitants."""
import sys, os, gzip, struct, io, re
sys.path[:0] = [os.path.dirname(os.path.realpath(__file__))]
import construire, blocs
ICI = os.path.dirname(os.path.realpath(__file__)); SORTIE = os.path.join(ICI, '../../src/main/resources/data/behemothmoon/lieux')
HORS = {'__init__','style','petites','places','champs'}
def liste():
    L = ['val/'+f[:-3] for f in sorted(os.listdir(ICI+'/val')) if f.endswith('.py') and f[:-3] not in HORS]
    L += ['legion/'+n for n in ('avant_poste','camp_armee','chateau','fuseau_d_ysmera','grande_fosse','mine','mine_du_croissant','navire_de_guerre','port','prison','puits_abandonne','tour_de_garde','tribunal_de_korvath')]
    try: from croissant.exporter import LIEUX
    except ImportError: return L
    return L+['croissant/'+m for m in LIEUX]
def var(n):
    o = bytearray()
    while n > 127: o.append(n&127|128); n >>= 7
    o.append(n); return bytes(o)
def utf(s): b = s.encode(); return struct.pack('>H', len(b))+b
def etat(e):
    if e == 'eau': return 'minecraft:water'
    return e if ':' in e.split('[')[0] else 'minecraft:'+e if e.split('[')[0] in ('air','water','lava') else 'behemothmoon:'+e
def boites(bat, depart, limites=None):
    """emprise au sol et corps, comme village.piece"""
    K = [q for q in bat if q[1] >= -1]; x0,x1 = min(q[0] for q in K), max(q[0] for q in K); z0,z1 = min(q[2] for q in K), max(q[2] for q in K)
    c = (x0,z0,x1,z1)
    if limites: x0, z0, x1 = limites[0], limites[1], limites[2]
    return (x0,z0,x1,z1), c, (depart[0], z1+1)
ET = lambda e, q, bat: etat(e)
def etat_croissant(e, q, bat):
    from croissant.exporter import etat as f
    n, p = f(e, q, bat); return n+('['+','.join(f'{a}={b}' for a, b in sorted(p.items()))+']' if p else '')
def ecrire(nom, bat, f, parcelle, depart, butin=(), levees=(), invisibles=None, limites=None, fonds=None):
    B = {}; P = []
    for q, v in bat.items():
        e = v[0]
        if e.startswith('pnj:'):
            n, p = blocs.lire(e); P.append((q, n[4:], p.get('geste','repos'), int(round(float(p.get('yaw',0))))%360))
        else: B[q] = ET(e, q, bat)
    for q, e in (invisibles or {}).items(): B[q] = etat(e if isinstance(e, str) else e[0])
    K = list(B)+[q for q, *_ in P]; lo = [min(q[i] for q in K) for i in range(3)]; hi = [max(q[i] for q in K) for i in range(3)]
    pal = {}; cols = {}
    for (x,y,z), e in B.items(): cols.setdefault((x,z), []).append((y, pal.setdefault(e, len(pal))))
    o = io.BytesIO(); w = o.write
    w(struct.pack('>i', 1)); w(struct.pack('>6h', *lo, *[b-a+1 for a, b in zip(lo, hi)])); w(struct.pack('>4h', *parcelle)); w(struct.pack('>3h', *depart)); bo, co, po = boites(bat, depart, limites); w(struct.pack('>10h', *bo, *co, *po))
    w(struct.pack('>H', len(pal))); [w(utf(e)) for e in pal]
    for z in range(lo[2], hi[2]+1):
        for x in range(lo[0], hi[0]+1):
            c = sorted(cols.get((x,z), ())); R = []
            for y, i in c:
                if R and R[-1][0]+R[-1][1] == y and R[-1][2] == i: R[-1][1] += 1
                else: R.append([y, 1, i])
            w(var(len(R))); fin = lo[1]
            for y, n, i in R: w(var(y-fin)+var(n)+var(i)); fin = y+n
    w(struct.pack('>H', len(butin)))
    for q, t in dict(butin).items(): w(struct.pack('>3h', *q)+utf(t))
    w(struct.pack('>H', len(levees)))
    for q, t in dict(levees).items(): w(struct.pack('>3h', *q)+utf(t))
    w(struct.pack('>H', len(P)))
    for q, n, g, y in P: w(struct.pack('>3h', *q)+utf(n)+utf(g)+struct.pack('>h', y))
    if fonds: # le fond imposé (quai, ponton) : un rectangle, -999 là où le terrain décide
        x0,z0,x1,z1 = parcelle[0]-12, parcelle[1]-12, parcelle[2]+12, parcelle[3]+12; w(struct.pack('>4h', x0, z0, x1-x0+1, z1-z0+1))
        for z in range(z0, z1+1):
            for x in range(x0, x1+1): v = fonds(x, z); w(struct.pack('>h', -999 if v is None else int(v)))
    else: w(struct.pack('>4h', 0, 0, 0, 0))
    os.makedirs(os.path.dirname(f), exist_ok=True); d = gzip.compress(o.getvalue(), 9, mtime=0); open(f, 'wb').write(d); return len(B), len(pal), len(P), len(d)
if __name__ == '__main__':
    tot = 0
    for n in sys.argv[1:] or liste():
        m = construire.module(n); s = getattr(m, 's', None); bat = m.BAT; lit = m.SITES[0]['lit'] if n in ('legion/port','val/ponton','val/passeur','val/pecheur','croissant/ponton','croissant/chantier') else None; ET = lambda e, q, bat: etat(e)
        if n.startswith('croissant/'):
            from croissant.exporter import LIEUX
            ET = etat_croissant; x0,z0,x1,z1 = m.PARCELLE; n = 'croissant/'+LIEUX[n.split('/')[1]][0]; bat = dict(bat)
            for (x,z), e in (m.rue(lambda *_: 0) if getattr(m,'rue',None) else {}).items():          # les chemins usés, au niveau du sol
                if isinstance(e, str) and x0 <= x <= x1 and z0 <= z <= z1 and (x,0,z) not in bat: bat[x,0,z] = (e, 0)
        r = ecrire(n, bat, f'{SORTIE}/{n}.plan', m.PARCELLE, m.DEPART, getattr(s,'butin',None) or {}, getattr(s,'LEVEES',None) or {}, getattr(m,'INVISIBLES',None), getattr(m,'LIMITES',None), lit); tot += r[3]
        print(n, *r)
        if n == 'val/intendant': r = ecrire(n, m.MEMOIRES, f'{SORTIE}/{n}_memoires.plan', m.PARCELLE, m.DEPART); print('  memoires', *r)
    print('total', tot)
