from croissant import commun, camp_plan as C
from croissant.radeau_plan import F
VIE, GENS, TOIT = C.VIE, C.GENS, C.TOIT
T = C.P(); O = []; FEU = (19,17)
def g(x, z, ox, oz, n):
    for _ in range(n): x, z = -z, x
    return x+ox, z+oz
def met(b, ox, oz, n, dedans=(), gens=()):
    for (x, y, z), k in gens: b.p(x, y, z, 'pnj:'+k, GENS)
    C.poser(T, b, ox, oz, n)
    for x0,y0,z0,x1,y1,z1 in dedans:
        (a, c), (d, e) = g(x0,z0,ox,oz,n), g(x1,z1,ox,oz,n); O.append((min(a,d),y0,min(c,e),max(a,d),y1,max(c,e)))
PET = [(1,1,1,3,2,3),(2,3,1,2,3,3)]; CAL = []          # bâche bombée : le robot ne sait pas lire une forme ronde
# les huit tentes, toutes tournées vers le feu, jamais alignées
met(C.grande(), 15, 3, 0, [(1,1,1,7,3,5),(2,4,1,6,4,5),(3,5,1,5,5,5)], [((3,1,2),'croissant_cartographe_1[geste=repos,t=1,yaw=180]')])
met(C.cuisine(), 7, 20, 3, [], [((3,1,2),'croissant_intendante_2[geste=mijoter,t=1,yaw=180]')])
met(C.voilerie(), 32, 14, 1, [], [((2,1,3),'croissant_voilier_3[geste=coudre,t=1,yaw=180]')])
met(C.petite('nuit','marche',2), 16, 29, 2, PET); met(C.petite('marche','nuit',1), 22, 30, 2, PET); met(C.petite('nuit','nuit',1,1), 8, 10, 3, PET); met(C.petite('marche','marche',2), 34, 20, 1, PET)
met(C.demontee(), 32, 27, 0)
# trois calèches : deux habitées, une chargée, l'avant tourné vers la sortie
met(C.caleche(), 31, 5, 1, CAL); met(C.caleche(), 4, 27, 3, CAL); met(C.caleche(5,'charge'), 29, 28, 2)
# le feu commun : quatre foyers, bancs, rondins et coussins dépareillés
p = T.p
for x in (18,19):
    for z in (16,17): p(x,1,z,F('feu_croissants',('south','east')[(x+z)%2],lit='true'),VIE)
for x, z, f in ((17,13,'south'),(20,12,'south'),(14,17,'east'),(23,16,'west'),(18,21,'north')): p(x,1,z,F('croissant_banc',f),VIE)
for x, z, a in ((15,14,'z'),(15,15,'z'),(22,20,'x'),(21,20,'x')): p(x,1,z,f'crescent_log[axis={a}]',VIE)
for x, z, f in ((22,14,'west'),(15,20,'east'),(23,18,'west')): p(x,1,z,F('croissant_pouf',f),VIE)
p(18,1,12,F('croissant_table','south'),VIE); p(18,2,12,F('croissant_pains','south'),VIE)
for x, z, k in ((16,16,'croissant_voyageur_1[geste=repos,t=1,yaw=280]'),(20,19,'croissant_enfant_2[geste=marche,t=0.3,yaw=120]'),(24,21,'croissant_voyageur_3[geste=charger,t=1.2,yaw=290]')): p(x,1,z,'pnj:'+k,GENS)
# l'enclos et le petit champ
def cloture(x0, z0, x1, z1, porte):
    for x in range(x0, x1+1):
        for z in range(z0, z1+1):
            if (x in (x0,x1) or z in (z0,z1)) and (x,z) != porte: p(x,1,z,'crescent_fence',VIE)
    p(*porte[:1],1,porte[1],F('crescent_fence_gate','east',in_wall='false',open='false'),VIE)
cloture(0,1,6,8,(6,5)); p(1,1,2,'crescent_leaves',VIE); p(2,1,2,'crescent_leaves',VIE); p(1,2,2,'crescent_leaves',VIE); p(1,1,7,'mangeoire_croissant[garnie=true]',VIE)
p(3,1,5,'pnj:sautefaille_du_croissant[geste=broute,t=1,yaw=60]',GENS); p(4,1,3,'pnj:sautefaille_du_croissant[geste=veille,t=1,yaw=200]',GENS)
cloture(0,12,5,18,(5,15))
for x in range(1,5):
    for z in range(13,18):
        if (x,z) == (2,15): p(x,0,z,'eau',VIE); continue
        p(x,0,z,'selenian_farmland[moisture=7]',VIE)
        if (x,z) != (4,15): p(x,1,z,'prunellier_du_croissant[age=4]' if z == 13 else f'culture_seigle_embruns[age={7-(x*z)%3}]',VIE)
# lampes méduses sur piquets, brouette et ballots près de la calèche qui part, poteau des départs
for x, z in ((13,11),(25,11),(13,23),(24,24),(6,22),(36,12)): p(x,1,z,'crescent_fence',VIE); p(x,2,z,'crescent_fence',VIE); p(x,3,z,'croissant_meduse',VIE)
T.deux('table_des_ballots', 23, 1, 27, 'east'); T.deux('croissant_brouette', 24, 1, 32, 'south'); p(31,1,30,F('croissant_fardeaux','west'),VIE); p(31,1,31,F('croissant_voiles','west'),VIE); p(24,1,30,F('croissant_tenture_route','south',part='0'),VIE) if 0 else None
p(28,1,32,'pnj:loup_des_iles[geste=assis,t=1,yaw=0]',GENS)
# les défenses : cinq pierres de garde autour, le carillon, le cercle de repli, le mage et son explorateur (01/01)
from croissant.lieu import pierre, cercle
for x, z in ((26,2),(1,21),(37,18),(20,35),(29,35)): pierre(T, x, z)
cercle(T, 12, 33); p(24,1,10,F('croissant_carillon','south'),VIE)
p(26,1,22,'pnj:crescent_mage[geste=repos,t=1,yaw=60]',GENS); p(25,1,19,'pnj:crescent_traveller_1[geste=parler,t=1,yaw=330]',GENS)
for q in [q for q in T if T[q][0].startswith('crescent_fence') and '[' not in T[q][0]]: T[q] = ('crescent_fence[east=false,north=false,south=false,waterlogged=false,west=false]', T[q][1])
import plan
S = plan.Plan(); S.b = dict(C.fini(T)); S.relier(lambda e: e.split('[')[0] in ('crescent_log','croissant_quai')); T = C.P(S.b)
# chemins usés : du feu à chaque entrée, puis vers la sortie au sud
import math, random
def trace():
    r = random.Random(7); c = {}
    def ligne(a, b, w=1.1):
        n = int(math.hypot(b[0]-a[0], b[1]-a[1])*3)+1; k = r.uniform(-1.2,1.2)
        for i in range(n+1):
            t = i/n; x = a[0]+(b[0]-a[0])*t+math.sin(t*math.pi)*k*(b[1]-a[1])/12; z = a[1]+(b[1]-a[1])*t+math.sin(t*math.pi)*k*(a[0]-b[0])/12
            for dx in (-1,0,1):
                for dz in (-1,0,1):
                    if math.hypot(dx, dz) <= w and r.random() < (.9 if not dx and not dz else .5): c[round(x)+dx, round(z)+dz] = 'croissant_gres'
    for x in range(12,27):
        for z in range(10,25):
            d = math.hypot(x-18.5, z-16.5)
            if d < 3.2 or d < 5.6 and r.random() < .75: c[x,z] = 'croissant_gres'
    for q in ((19,9),(11,17),(26,16),(14,25),(20,26),(12,8),(30,22),(25,6),(12,26),(7,5),(6,15)): ligne((18.5,16.5), q)
    ligne((20,21),(26,40),1.5); ligne((26,33),(28,30))
    return c
CH = trace()
commun.module(globals(), 'Le campement', 'Huit tentes, trois calèches', '<p>Un cartographe, une intendante, un voilier, des voyageurs et un enfant. Tout est tourné vers le grand feu.</p><p>Le détail à retenir : une tente est déjà démontée et sa calèche est chargée, l’avant vers la sortie. Il y en a toujours une prête à partir.</p>',
    C.fini(T), {}, (23,1,36), {}, {'feu': (17,1,14), 'table des cartes': (18,1,5), 'lit du cartographe': (21,1,5), 'marmite': g(3,2,7,20,3)[:1]+(1,)+g(3,2,7,20,3)[1:], 'table du voilier': (29,1,16), 'champ': (4,1,15), 'enclos': (5,1,5),
     **{f'tente {i+1}': (a,1,c) for i, (a, c) in enumerate((g(2,2,16,29,2), g(2,2,22,30,2), g(2,2,8,10,3), g(2,2,34,20,1)))}, 'calèche 1': (g(1,2,31,5,1)[0],2,g(1,2,31,5,1)[1]), 'calèche 2': (g(1,2,4,27,3)[0],2,g(1,2,4,27,3)[1]), 'calèche chargée': (g(1,3,29,28,2)[0],2,g(1,3,29,28,2)[1])},
    O, commun.Metiers('intendante','cartographe','voilier'), lieu='campement', sites=[dict(nom='Île', naturel=lambda p: lambda x,z: 1.4*math.sin(x*.14+1)*math.cos(z*.12)), dict(nom='Pente', naturel=lambda p: lambda x,z: -.25*(x-(p[0]+p[2])/2))])
VUES = [('Entrée',.35,.42,1.15),('Nord',3.3,.45,1.15),('Est',1.5,.4,1.1),('Ouest',-1.4,.4,1.1),('Le feu',.6,.35,.35),('Dessus',0,1.5,1.35)]
rue = lambda h: CH
