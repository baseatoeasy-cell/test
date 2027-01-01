"""Assembler un lieu du Croissant : on pose les pièces de camp_plan par leur centre, tournées ; clôtures, chemins usés, rives, module fini."""
import math, random
from croissant import commun, camp_plan as C
from croissant.radeau_plan import F
import plan
VIE, GENS, TOIT = C.VIE, C.GENS, C.TOIT
PET, GRA, VOI = [(1,1,1,3,2,3),(2,3,1,2,3,3)], [(1,1,1,7,3,5),(2,4,1,6,4,5),(3,5,1,5,5,5)], []
def g(x, z, ox, oz, n):
    for _ in range(n % 4): x, z = -z, x
    return x+ox, z+oz
def pierre(T, x, z, y=1, chargee=True):
    for i in (0,1): T.p(x,y+i,z,f'croissant_pierre_garde[chargee={str(chargee).lower()},facing=south,part={i}]',VIE)
def cercle(T, cx, cz, y=1):
    for i in range(9): T.p(cx-1+i%3,y,cz-1+i//3,f'croissant_cercle[part={i}]',VIE)
class Lieu:
    def __init__(s, graine=7): s.T = C.P(); s.O = []; s.buts = {}; s.ch = {}; s.r = random.Random(graine); s.exact = set()
    def p(s, x, y, z, k, f=None, **q): s.T.p(x, y, z, F(k, f, **q) if f else k, VIE)
    def deux(s, n, x, y, z, f): s.T.deux(n, x, y, z, f)
    def gens(s, *L):
        for x, y, z, n, geste, yaw in L:
            a, _, t = geste.partition('@'); s.T.p(x, y, z, f'pnj:{n if n[:2] in ("sa","lo","pi","re","th") or n[:9] == "crescent_" else "croissant_"+n}[geste={a},t={t or 1},yaw={yaw % 360}]', GENS)
    def met(s, b, cx, cz, n, dedans=(), gens=(), but=None, y=0):
        """b : la pièce, entrée au sud ; n : quarts de tour (0 : vers le sud, 1 : ouest, 2 : nord, 3 : est) ; (cx, cz) : son centre ; but : (nom, x, y, z) dans la pièce"""
        for (x, h, z), k in gens: b.p(x, h, z, 'pnj:croissant_'+k, GENS)
        q = [g(x, z, 0, 0, n) for x, _, z in b]; ox = cx-(min(a for a, _ in q)+max(a for a, _ in q))//2; oz = cz-(min(c for _, c in q)+max(c for _, c in q))//2
        C.poser(s.T, b, ox, oz, n, y)
        for x0,y0,z0,x1,y1,z1 in dedans:
            (a, c), (d, e) = g(x0,z0,ox,oz,n), g(x1,z1,ox,oz,n); s.O.append((min(a,d),y0+y,min(c,e),max(a,d),y1+y,max(c,e)))
        if but: a, c = g(but[1], but[3], ox, oz, n); s.buts[but[0]] = (a, but[2]+y, c)
        return lambda x, z: g(x, z, ox, oz, n)
    def caleche(s, cx, cz, n, nom, garnie='lits', gens=()): return s.met(C.caleche(5, garnie), cx, cz, n, (), gens, (nom, 1, 2, 2 if garnie == 'lits' else 3))
    def petite(s, cx, cz, n, nom, a='nuit', b='marche', lits=1, extra=0): return s.met(C.petite(a,b,lits,extra), cx, cz, n, PET, (), (nom, 2, 1, 2))
    def cloture(s, x0, z0, x1, z1, porte=None, f='east', ouvert=False, trous=()):
        for x in range(x0, x1+1):
            for z in range(z0, z1+1):
                if (x in (x0,x1) or z in (z0,z1)) and (x,z) != porte and (x,z) not in trous: s.p(x,1,z,'crescent_fence')
        if porte: s.p(porte[0],1,porte[1],'crescent_fence_gate',f,in_wall='false',open=str(ouvert).lower())
    def lampes(s, *L):
        for x, z in L: s.p(x,1,z,'crescent_fence'); s.p(x,2,z,'crescent_fence'); s.p(x,3,z,'croissant_meduse')
    def garde(s, *L):
        for x, z in L: pierre(s.T, x, z)
    def cercle(s, cx, cz): cercle(s.T, cx, cz)
    def feu(s, *L):
        for i, (x, z) in enumerate(L): s.p(x,1,z,'feu_croissants',('south','east')[(x+z)%2],lit='true')
    def chemin(s, a, b, w=1.1, garde=.9):
        n = int(math.hypot(b[0]-a[0], b[1]-a[1])*3)+1; k = s.r.uniform(-1.2,1.2)
        for i in range(n+1):
            t = i/n; u = math.sin(t*math.pi)*k/12; x = a[0]+(b[0]-a[0])*t+u*(b[1]-a[1]); z = a[1]+(b[1]-a[1])*t+u*(a[0]-b[0])
            for dx in (-1,0,1):
                for dz in (-1,0,1):
                    if math.hypot(dx, dz) <= w and s.r.random() < (garde if not dx and not dz else garde-.4): s.ch[round(x)+dx, round(z)+dz] = 'croissant_gres'
    def place(s, cx, cz, d0, d1):
        for x in range(int(cx-d1-1), int(cx+d1+2)):
            for z in range(int(cz-d1-1), int(cz+d1+2)):
                d = math.hypot(x-cx, z-cz)
                if d < d0 or d < d1 and s.r.random() < .75: s.ch[x,z] = 'croissant_gres'
    def finir(s, M, titre, sous, detail, depart, lieu=None, metiers=None, sites=None, buts=None, vues=None, garde=lambda x, z: True):
        for q, v in list(s.T.items()):
            if v[0] == 'crescent_fence': s.T[q] = ('crescent_fence[east=false,north=false,south=false,waterlogged=false,west=false]', v[1])
        S = plan.Plan(); S.b = dict(C.fini(s.T)); S.relier(lambda e: e.split('[')[0] in ('crescent_log','croissant_quai','croissant_colonne','croissant_ruines')); ch = {q: e for q, e in s.ch.items() if garde(*q)}
        commun.module(M, titre, sous, detail, C.fini(C.P(S.b)), {}, depart, {}, {**s.buts, **(buts or {})}, s.O, commun.Metiers(*metiers) if metiers else None, lieu=lieu, sites=sites or ILE)
        M['rue'] = lambda h: ch
        M['VUES'] = vues or [('Devant',.35,.42,1.25),('Derrière',3.3,.45,1.25),('Est',1.5,.4,1.25),('Ouest',-1.4,.4,1.25),('Dessus',0,1.5,1.5)]
ILE = [dict(nom='Île', naturel=lambda p: lambda x,z: 1.4*math.sin(x*.14+1)*math.cos(z*.12)), dict(nom='Pente', naturel=lambda p: lambda x,z: -.25*(x-(p[0]+p[2])/2))]
def rive(z0, fond=-4):
    """la mer au sud, à partir de z0 ; son eau est au niveau du sol, on en ressort à pied"""
    bord = lambda x: z0+round(1.2*math.sin(x*.33)); lit = lambda x, z: None if z < bord(x) else -1 if z < bord(x)+1 else -2 if z < bord(x)+3 else -3 if z < bord(x)+5 else fond
    return [dict(nom='Bord de mer', naturel=lambda p: lambda x,z: max(0, 1.3*math.sin(x*.13+1)*math.cos(z*.2)) if z < z0-9 else 0, eau=0, lit=lit)], bord
