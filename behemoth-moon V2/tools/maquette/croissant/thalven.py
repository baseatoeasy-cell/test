"""La grotte de Thalven. Surface (y = 0) : piliers brisés ; trois volées ; la rue engloutie (géodes fendues) ; le seuil des lampes ; la salle.
B : le sol de la salle, sous la surface. La pierre de veille est en (0, B, 0), encastrée : c'est le repère du code (Sanctuaires.pied)."""
import math, random
from croissant import commun
from croissant.style import *
s = Abri(31); R = random.Random(12); B = -38; b = B+1
def bruit(x, z, k=1): return math.sin(x*.23*k+.7)*math.cos(z*.19*k-1.1)+.5*math.sin(x*.41*k-z*.35*k+2)
def ray(x, z):
    a = math.atan2(z, x); return math.hypot(x, z)/(25*(1+.035*math.sin(3*a+.5)+.03*math.sin(7*a)))
def voute(x, z): r = min(1, ray(x, z)); return B+8+15*(1-r**3)**.62+bruit(x, z)*(.25 if r < .62 else .9)
AIR = set()
def creuse(x0,y0,z0,x1,y1,z1):
    for x in range(x0,x1+1):
        for y in range(y0,y1+1):
            for z in range(z0,z1+1): AIR.add((x,y,z))
for x in range(-28,29):
    for z in range(-28,29):
        if ray(x,z) < 1:
            for y in range(b, int(voute(x,z))+1): AIR.add((x,y,z))
# l'abside du fond, droite, pour la grande lune
def abside(x, y): return abs(x) <= 11 and y <= B+15+round(9*math.sqrt(max(0,1-(x/11.6)**2)))
for x in range(-11,12):
    for y in range(b,B+25):
        for z in range(-26,-13):
            if abside(x,y): AIR.add((x,y,z))
# ---- la porte et le seuil des lampes
SEUIL = (-9,31,9,43)
for z in range(20,31): creuse(-3,b,z,3,b+5,z); creuse(-2,b+6,z,2,b+6,z)
for x in range(-9,10):
    for z in range(31,44):
        for y in range(b, b+7+round(1.5*math.cos(x/9*1.4)*math.sin((z-30)/14*3.1))): AIR.add((x,y,z))
# ---- la rue engloutie : une grande crevasse
def cote(x): return 29+round(1.3*math.sin(x*.4)), 46+round(1.3*math.cos(x*.37))
creuse(10,b,35,12,b+4,39)
for x in range(13,44):
    z0, z1 = cote(x)
    for z in range(z0,z1+1):
        u = (z-(z0+z1)/2)/((z1-z0)/2+.6); t = min(1,(x-11.5)/4,(44.5-x)/4)
        for y in range(b, B+int(5+(7*math.sqrt(max(0,1-u*u))+1.2*bruit(x,z,1.5))*max(.25,t))+1): AIR.add((x,y,z))
# ---- trois volées, deux paliers
def volee(x0,x1,z0,z1,f,n,y):
    """n marches qui montent vers f ; (x0..x1, z0..z1) : la première marche ; y : le sol du bas"""
    d = DV[f]; o = []
    for i in range(n):
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                q = (x+d[0]*i, y+1+i, z+d[2]*i); o.append(q)
                for h in range(q[1], q[1]+6): h <= 0 and AIR.add((q[0],h,q[2]))
    return [(o, f)]
Y1, Y2 = B+12, B+25; MARCHES = volee(36,40,47,47,'south',12,B)+volee(31,31,61,65,'west',13,Y1)+volee(10,14,57,57,'north',13,Y2)
creuse(10,-9,45,14,0,54); [AIR.discard((x,y,z)) for (o,f) in MARCHES[2:] for (x,yy,z) in o for y in range(-9,yy)]      # la bouche est ouverte sur le ciel
creuse(36,b,45,40,b+6,46)
for x in range(32,46):
    for z in range(59,69):
        for y in range(Y1+1, Y1+6+round(1.3*math.sin((x-31)/15*3.1)+.6*bruit(x*2,z*2))): AIR.add((x,y,z))
for x in range(7,19):
    for z in range(58,69):
        for y in range(Y2+1, Y2+6+round(1.3*math.sin((x-6)/13*3.1)+.6*bruit(x*2,z*2))): AIR.add((x,y,z))
# ================================================================ dehors : ce que tout le monde peut voir
X, Z = 12, 45                                                          # la bouche de l'escalier (marche du haut en z = 45)
s.g = JARDIN; MUR = lambda: s.R.choices(['croissant_ruines','croissant_fissure'],[4,1])[0]
def pose(x, y, z, e, **k):
    if (x,y,z) not in s.b: s.p(x,y,z,e,**k)
for (o, f) in MARCHES:
    for (x,y,z) in o:
        s.p(x,y,z,'croissant_ruines_escalier',facing=f,half='bottom',shape='straight'); s.p(x,y-1,z,'croissant_ruines'); AIR.discard((x,y,z)); AIR.discard((x,y-1,z))
def pilier(x, z, y, h, bris=True, tete=None):
    """un gros pilier de 3 sur 3 ; les angles s'arrêtent plus bas quand il est cassé"""
    for dx in (-1,0,1):
        for dz in (-1,0,1):
            n = h if not bris else max(1, h-(abs(dx)+abs(dz))-s.R.randint(0,1))
            for i in range(n):
                q = (x+dx,y+i,z+dz)
                if q not in AIR and y < 0: continue
                coin = dx and dz; AIR.discard(q)
                s.p(*q, 'croissant_base' if i == 0 and coin else 'croissant_colonne' if coin and i < n-1 or coin and not bris else 'croissant_frise' if i in (0,5) and not coin else MUR() if i < 5 else s.R.choices(['croissant_gres','croissant_ruines','croissant_fissure'],[4,2,1])[0])
for x in range(5,20):                                                  # le dallage défoncé autour de la bouche
    for z in range(38,64):
        d = max(abs(x-12)-2, 0 if 45 <= z <= 55 else min(abs(z-45),abs(z-55)))
        if (x,0,z) not in AIR and (x,0,z) not in s.b and d <= 5 and R.random() < 1.12-d*.17: s.p(x,0,z,R.choice(['croissant_gres','croissant_ruines','croissant_fissure','croissant_gres']))
OUV = [(x,z) for x in range(5,20) for z in range(38,64) if (x,0,z) in AIR]
for x, z, h in ((6,41,11),(18,41,5),(6,60,4),(18,60,8)): pilier(x,z,1,h)
for z in range(46,56):                                                 # garde-corps le long de la trémie
    for x in (9,15):
        if z in (46,49,52,55): s.p(x,1,z,'croissant_ruines'); s.p(x,2,z,'croissant_meduse')
        elif R.random() < .8: s.p(x,1,z,'croissant_ruines_dalle',type='bottom')
        else: s.p(x,1,z,MUR())
for x in range(10,15): s.p(x,1,55,'croissant_ruines' if x % 2 else 'croissant_fissure')
for x in (12,): s.p(x,2,55,'croissant_meduse')
# ================================================================ la salle
def eclat(x, y, z, dx, dy, dz, L, r, g=ETAGE, dans=True, mini=None):
    """un grand cristal : part de la roche et s'amincit"""
    n = math.sqrt(dx*dx+dy*dy+dz*dz); dx, dy, dz = dx/n, dy/n, dz/n; vu = []
    for i in range(int(L*2)+1):
        t = i/2; w = r*(1-t/L)**.8+.35; cx, cy, cz = x+dx*t, y+dy*t, z+dz*t; k = math.ceil(w)
        for a in range(-k,k+1):
            for c in range(-k,k+1):
                for e in range(-k,k+1):
                    if a*a+c*c+e*e <= w*w:
                        q = (round(cx+a),round(cy+c),round(cz+e))
                        if q in vu or (dans and q not in AIR) or q in s.b or (mini and q[1] < mini): continue
                        vu.append(q)
    for q in vu: s.b[q] = ('lumen_crystal' if R.random() < .035 else 'crescent_crystal' if R.random() < .4 else 'crescent_geode', g); AIR.discard(q)
    return vu
s.g = JARDIN; s.p(0,B,0,'veille_de_thalven',facing='south',lit=True)
# dix piliers colossaux, quatre brisés, dont les morceaux servent d'abri
PIL = []
for i in range(10):
    a = math.radians(18+36*i); x, z = round(math.sin(a)*18.6), round(math.cos(a)*18.6); casse = i in (1,6,8)
    if i in (4,5): continue                                             # rien devant la grande lune
    PIL.append((x,z,casse))
    s.g = BAS; pilier(x,z,b,{1:6,4:4,6:8,8:5}.get(i,22),casse)
    if casse: eclat(x,b+{1:4,4:2,6:6,8:3}[i],z,R.uniform(-.5,.5),1,R.uniform(-.5,.5),5+R.random()*3,1.3,BAS)
for x, z, dx, dz, n in ((14,8,0,-1,5),(-9,-16,1,0,4),(-14,3,0,1,5),(9,15,-1,0,3)):      # tambours tombés, hauts de deux : on se cache derrière
    for i in range(n):
        for u in (0,1):
            for h in (0,1):
                q = (x+dx*i+(u if dz else 0), b+h, z+dz*i+(u if dx else 0))
                if h and i in (0,n-1) and u: continue
                if q in AIR and q not in s.b: s.b[q] = (R.choice(['croissant_gres','croissant_ruines','croissant_fissure']), BAS); AIR.discard(q)
# la gangue : un cocon ouvert vers la porte (le mod la fait voler en éclats à l'éveil : moins de 6 blocs, 8 de haut)
for i in range(150):
    a = math.pi+(R.random()-.5)*2*2.15; e = abs(a-math.pi)/2.15; h = 8*(1-e**2.2)*(.7+.35*R.random())+1
    for y in range(int(h)+1):
        d = 4.9-.028*y*y+R.uniform(-.3,.5); q = (round(math.sin(a)*d), b+y, round(math.cos(a)*d))
        if q in AIR and math.hypot(q[0],q[2]) < 5.9 and y < 8 and math.hypot(q[0],q[2]) > 2.9: s.b[q] = (R.choice(['crescent_geode','crescent_geode','crescent_crystal']), BAS)
for (x,y,z) in [q for q, v in s.b.items() if v[0] in ('crescent_geode','crescent_crystal') and math.hypot(q[0],q[2]) < 6]:
    if not any((x+dx,y+dy,z+dz) in s.b for dx,dy,dz in ((0,-1,0),(1,0,0),(-1,0,0),(0,0,1),(0,0,-1),(0,1,0))) and y > b: s.b.pop((x,y,z))
GANGUE = [q for q, v in s.b.items() if v[0] in ('crescent_geode','crescent_crystal') and math.hypot(q[0],q[2]) < 6]
# la lune brisée : un croissant géant sculpté dans le mur du fond
s.g = ETAGE; LY = B+14
for x in range(-11,12):
    for y in range(LY-10,LY+11):
        d = math.hypot(x,y-LY); e = math.hypot(x-3.6,y-LY-1.6)
        if d < 9.4 and e > 6.7 and not abs(x+6-(y-LY)*.3) < .6:                             # une fente la coupe en deux
            bord = d > 8.4 or e < 7.7
            for z in ((-26,-25,-24) if bord else (-26,-25)):
                AIR.discard((x,y,z)); s.b[x,y,z] = ('croissant_frise' if bord else 'croissant_gres' if R.random() < .85 else 'croissant_fissure', ETAGE)
        elif d < 9.4 and e > 6.7: AIR.discard((x,y,-26)); s.b[x,y,-26] = ('lumen_crystal', ETAGE)      # la lueur passe par la fente
for x, y in ((4,LY+2),(7,LY+5),(1,LY-1),(8,LY-1)): AIR.discard((x,y,-26)); s.b[x,y,-26] = ('lumen_crystal', ETAGE)       # et quatre étoiles entre ses cornes
# de grands cristaux percent les murs et la voûte
for i in range(17):
    a = math.radians(14+R.uniform(-5,5)+i*21.2)
    if abs(math.sin(a)) < .3 or math.cos(a) < -.86: continue
    y = b+R.choice([0,2,5,9]); x, z = math.sin(a)*25.5, math.cos(a)*25.5
    eclat(x,y,z,-math.sin(a)+R.uniform(-.5,.5),R.uniform(.35,1.3) if y < b+6 else R.uniform(-.5,.3),-math.cos(a)+R.uniform(-.5,.5),R.uniform(6,11),R.uniform(1.1,2.1),mini=b if y < b+3 else b+4)
for x, z, L in ((17,-7,8),(-17,5,8),(5,18,6),(16,9,7),(-16,-9,7),(-9,16,6)): eclat(x,voute(x,z)+1,z,R.uniform(-.25,.25),-1,R.uniform(-.25,.25),L,1.7)
# ================================================================ la porte, le seuil des lampes
s.g = BAS
for z in (26,30):                                                      # deux arcs de pierre, larges de sept
    for x in (-3,3):
        for y in range(6): AIR.discard((x,b+y,z)); s.p(x,b+y,z,'croissant_base' if y == 0 else 'croissant_colonne')
    for x, f in ((-2,'west'),(2,'east')): s.p(x,b+5,z,'croissant_arc',facing='south') if 0 else None
for z in (22,23,24):                                                   # la porte est bouchée par le cristal, sauf une brèche de trois
    for x in (-3,3,-2,2):
        for y in range(7):
            q = (x,b+y,z)
            if q in AIR and (abs(x) == 3 or y > 3+(z == 23) or R.random() < .25 and z != 23): s.b[q] = ('crescent_crystal' if R.random() < .35 else 'crescent_geode', BAS); AIR.discard(q)
    for x in (-1,0,1):
        for y in (4,5,6):
            if (x,b+y,z) in AIR and (y > 4 or R.random() < .5): s.b[x,b+y,z] = ('crescent_geode', BAS); AIR.discard((x,b+y,z))
# les lampes : personne n'est allé plus loin que la porte. Elles sont violettes, comme dehors ; une seule est passée de l'autre côté
s.g = JARDIN
def libre(x,y,z): return (x,y,z) in AIR and (x,y,z) not in s.b
for x in (-8,-7,-6,-5,-4,4,5,6,7,8):
    for z in range(31,36):
        if (z-31) <= 5-abs(abs(x)-6) and (x+z) % 2 == 0 and libre(x,b,z): s.p(x,b,z,R.choices(['croissant_meduse','croissant_lanterne'],[5,1])[0])
for x in (-6,6): s.p(x,b,32,'croissant_etal',facing='south'); s.p(x,b+1,32,'croissant_pains' if x < 0 else 'croissant_prunelles',facing='south')
for i in (0,1): s.p(-8,b+i,37,'croissant_memoire',facing='east',part=i)
s.p(-8,b,36,'croissant_meduse'); s.p(-8,b,38,'croissant_meduse')
s.m(-8,b,41,'natte','east'); s.m(-7,b,42,'fardeaux','north'); s.m(-5,b,42,'atlas','north'); s.m(-4,b,42,'table','north'); s.m(-4,b+1,42,'carte','north'); s.m(-3,b,42,'pouf','west')
for x in (-6,6): s.p(x,b,42,'crescent_chest',facing='north'); s.butin[x,b,42] = 'behemothmoon:chests/sanctuaire'      # la table existe déjà
s.m(5,b,42,'fardeaux','north'); s.m(7,b,42,'voiles','north'); s.m(4,b,42,'lanterne')
s.p(1,b,20,'croissant_meduse')                                         # celle qui est passée
# ================================================================ la rue engloutie
s.g = BAS; GEODES = []
def geode(x,y,z):
    s.b[x,y,z] = ('croissant_geode_fendue[eveillee=true]', JARDIN); GEODES.append((x,y,z))
def ruine(x0,x1,z0,z1,f,H,porte):
    """une maison éventrée ; f : le côté de la rue ; H : hauteur gardée de chaque mur"""
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            if x in (x0,x1) or z in (z0,z1):
                rue = z == (z1 if f == 'south' else z0); coin = x in (x0,x1) and z in (z0,z1)
                if rue and abs(x-porte) <= 1: 
                    if H > 4: s.b[x,b+3,z] = ('croissant_gres', BAS); AIR.discard((x,b+3,z))
                    continue
                h = max(1, round(H+1.6*bruit(x*3,z*3)-(0 if coin else .6)))
                for y in range(h):
                    q = (x,b+y,z)
                    if q not in AIR: continue
                    if rue and y == 1 and not coin and h > 3 and (x-x0) % 2 == 0: s.b[q] = (f'croissant_hublot[facing={f}]', BAS); continue
                    s.b[q] = ('stripped_crescent_log[axis=y]' if coin else 'croissant_frise' if y == 3 else MUR() if y < 1 else R.choice(['croissant_gres','croissant_gres','croissant_ruines','croissant_fissure']), BAS); AIR.discard(q)
            else: s.b[x,B,z] = ('croissant_quai' if R.random() < .75 else 'croissant_fissure', BAS)
MAISONS = ((14,20,30,34,'south',5.5,17),(23,29,30,34,'south',3.5,26),(33,39,30,34,'south',6,36),(14,20,41,45,'north',3.2,17),(23,30,41,45,'north',6,26))
for m in MAISONS: ruine(*m)
for x,y,z in ((18,b,31),(27,b,32),(35,b,31),(28,b,44),(42,b,38)): AIR.add((x,y,z)); geode(x,y,z)
s.g = JARDIN
def g(x,y,z,n,f=None,**k):
    if libre(x,y,z): s.m(x,y,z,n,f,**k)
g(15,b,31,'voiles','east'); g(16,b,31,'fardeaux','south'); g(19,b,33,'pouf','west'); g(24,b,31,'table','south'); g(24,b+1,31,'poissons','south'); g(25,b,31,'banc','south'); g(38,b,31,'atlas','south'); g(37,b,31,'atlas','south'); g(38,b,33,'fardeaux','west'); g(34,b,33,'couloir','south')
g(15,b,44,'natte','east'); g(16,b,44,'natte','east'); g(19,b,44,'fardeaux','west'); g(24,b,44,'voiles','north'); g(25,b,44,'fardeaux','north'); g(29,b,42,'pouf','west')
if libre(18,b,44): s.m(18,b,44,'barque','north')                       # un jouet, resté là
for x, z, k in ((21,34,'marche'),(22,34,'nuit'),(31,41,'nuit'),(32,41,'marche')):       # deux étals écrasés
    s.m(x,b,z,'etal','south' if z < 38 else 'north'); g(x,b+1,z,'prunelles' if x % 2 else 'pains','south')
for i in range(4): s.p(33+i//2,b,42+i%2,'croissant_roue',facing='west',part=i,pose='couchee')
g(35,b,42,'fardeaux','west'); g(35,b,43,'fardeaux','west')
for x, z in ((13,35),(22,40),(31,35),(41,41),(41,35)):                 # des lampadaires de l'ancienne rue
    if libre(x,b,z): s.p(x,b,z,'croissant_colonne'); s.p(x,b+1,z,'croissant_colonne'); s.p(x,b+2,z,'croissant_meduse')
for x, z, dx, dz, L in ((22,47,.3,-1,10),(32,28,-.4,1,8),(41,47,-1,-.6,6),(13,28,.6,1,6)): eclat(x,b+4,z,dx,.55,dz,L,1.5,mini=b+4)
for x, z in ((21,31),(31,45),(42,31),(42,45),(13,31),(13,44)): eclat(x,B,z,R.uniform(-.3,.3),1,R.uniform(-.3,.3),R.uniform(3,5.5),1.1,BAS)
for x, L in ((19,4),(28,5),(36,4)): eclat(x,B+13,37,.1,-1,.1,L,1.3,mini=b+5)
# les paliers : une barricade de meubles, abandonnée ; un poste de veille vide
geode(43,Y1+1,66); geode(9,Y2+1,67)
for q, k, f in (((34,Y1+1,60),'fardeaux','east'),((34,Y1+2,60),'fardeaux','east'),((34,Y1+1,59),'voiles','south'),((44,Y1+1,60),'atlas','west'),((44,Y1+1,61),'table','west'),((44,Y1+2,61),'carte','west'),((43,Y1+1,61),'pouf','east'),((44,Y1+1,63),'natte','south'),
                ((17,Y2+1,67),'fardeaux','west'),((17,Y2+1,59),'fardeaux','west'),((17,Y2+2,59),'poissons','west'),((8,Y2+1,59),'natte','south')): g(*q,k,f)
for x,y,z in ((33,Y1+1,67),(44,Y1+1,59),(41,Y1+1,59),(17,Y2+1,60),(8,Y2+1,64),(35,Y1+1,59)):
    if libre(x,y,z): s.p(x,y,z,'croissant_meduse')
for x,y,z,dx,dz in ((46,Y1+1,65,-1,-.2),(38,Y1,69,.1,-.6),(6,Y2+1,62,1,.2),(13,Y2,69,.2,-.7)): eclat(x,y,z,dx,.9,dz,4,1.1,BAS)
# niches de lumière dans les murs des escaliers
for (o, f) in MARCHES:
    lat = (0,2) if f == 'west' else (2,0); c = [q for q in o]; n = len(c)//5
    for i in range(2, n, 4):
        L = c[i*5:i*5+5]
        for q, sg in ((L[0],-1),(L[-1],1)):
            p = (q[0]+(sg if f != 'west' else 0), q[1]+2, q[2]+(sg if f == 'west' else 0))
            if p[1] < -1 and p not in AIR and p not in s.b: AIR.add(p); s.b[p] = ('croissant_meduse', JARDIN); s.b[p[0],p[1]-1,p[2]] = ('croissant_ruines', BAS)
# ================================================================ la roche autour, les sols, le ciel de Thalven
def coque():
    m = set(); V = [(a,c,e) for a in range(-2,3) for c in range(-2,3) for e in range(-2,3) if 0 < abs(a)+abs(c)+abs(e) <= 2]
    for (x,y,z) in AIR|{q for q in s.b if q[1] < 0 and '_escalier' in s.b[q][0]}:
        for a,c,e in V:
            q = (x+a,y+c,z+e)
            if q not in AIR and q not in s.b and q[1] <= 0: m.add(q)
    return m
CQ = coque()
for x in range(1,24):
    for z in range(34,70):
        for y in (-1,0): (x,y,z) not in AIR and (x,y,z) not in s.b and CQ.add((x,y,z))
# le ciel que Thalven a retracé : une barque et sa voile, sous un croissant (on le lit en regardant vers le nord)
ETO = [(-10,3),(-6,7),(6,7),(10,3),(0,3),(0,-12),(9,1),(-7,1),(-1,-10),(-13,-6),(-14,-10),(-11,-13),(-10,-9),(13,-9),(12,12),(-13,11),(3,13)]
ETO = [(x,-z) for x, z in ETO]
TRAITS = [(0,1),(1,2),(2,3),(3,0),(4,5),(5,6),(6,4),(7,8),(7,4),(9,10),(10,11),(11,12),(12,9)]
CIEL = {}
for i, j in TRAITS:
    (a,c),(d,e) = ETO[i],ETO[j]; n = max(abs(a-d),abs(c-e))*2
    for k in range(n+1): CIEL[round(a+(d-a)*k/n),round(c+(e-c)*k/n)] = 'crescent_crystal'
for x, z in ETO: CIEL[x,z] = 'chiseled_lunar_stone'
def dallage(x, z):
    d = math.hypot(x,z)+.25*bruit(x*2,z*2); a = math.degrees(math.atan2(x,z)) % 36
    if d > 22.6+bruit(x,z): return R.choice(['deep_lunar_stone[axis=y]','cobbled_deep_lunar_stone','croissant_fissure'])
    if R.random() < .03+.1*(bruit(x,z,1.7) > .8): return 'deep_lunar_stone[axis=y]'
    if 6.4 <= d < 7.4 or 14 <= d < 15 or 21 <= d < 22: return 'croissant_frise'
    if (a < 3.2 or a > 32.8) and d > 3: return 'croissant_gres'
    return 'croissant_fissure' if R.random() < .16 else 'croissant_gres' if d < 6.4 else 'croissant_ruines'
for (x,y,z) in CQ:
    salle = ray(x,z) < 1.14 and z < 27; libre_ = (x,y+1,z) in AIR; plaf = (x,y-1,z) in AIR; haut = y > (B+8 if y < B+18 and z < 58 else B+8)
    if salle and y == B and libre_: e = dallage(x,z)
    elif salle and plaf and y > B+9 and (x,z) in CIEL: e = CIEL[x,z]
    elif abs(x) <= 13 and z < -13 and y > B and (z <= -26 or abs(x) > 11 and z < -20) and not plaf: e = 'croissant_frise' if y in (b,b+7,b+8) else R.choices(['croissant_ruines','croissant_fissure','deep_lunar_stone[axis=y]'],[6,2,3 if y > B+9 else 0])[0]
    elif salle and plaf and math.hypot(x,z) < 17: e = 'deep_lunar_stone[axis=y]'
    elif salle and B < y <= B+8 and bruit(x+z,y*3) < 1.0: e = 'croissant_frise' if y in (b,b+7) else R.choices(['croissant_ruines','croissant_fissure','croissant_gres'],[6,2,1])[0]
    elif y == B and libre_ and abs(x) <= 9 and z >= 20 and x < 13: e = R.choices(['croissant_gres','croissant_ruines','croissant_fissure'],[4 if abs(x) < 3 or 35 <= z <= 39 else 1,3,1])[0]
    elif y == B and libre_ and x >= 10: e = R.choices(['croissant_gres','croissant_ruines','croissant_fissure','cobbled_deep_lunar_stone'],[6,2,2,1] if 34.4 < z < 40.6 or 36 <= x <= 40 else [0,2,1,4])[0]
    elif libre_ and y in (Y1,Y2): e = R.choices(['croissant_gres','croissant_ruines','croissant_fissure'],[2,3,2])[0]
    elif B < y < B+9 and abs(x) <= 12 and 20 <= z <= 46: e = MUR() if y < b+4 else R.choice(['croissant_ruines','deep_lunar_stone[axis=y]','croissant_fissure'])
    elif y > -3: e = 'crescent_moss' if y == 0 and R.random() < .8 else 'regolith'
    elif x > 5 and z > 44 and R.random() < .55 and not plaf: e = MUR()
    else: e = R.choices(['deep_lunar_stone[axis=y]','cobbled_deep_lunar_stone','lunar_stone','crescent_geode','deep_lunar_silver_ore'],[62,18,10,5,1])[0]
    s.b[x,y,z] = (e, ETAGE if haut and (salle or plaf or y > B+8) and y < 0 else BAS)
CQ = set(CQ)
def elague():
    """rien ne tient en l'air : on garde ce qui se rattache à la roche par une face"""
    G = {q for q, v in s.b.items() if v[0] != 'air'}; vus = {q for q in G if q in CQ or q[1] == 0}; pile = list(vus)
    while pile:
        x,y,z = pile.pop()
        for d in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
            n = (x+d[0],y+d[1],z+d[2])
            if n in G and n not in vus: vus.add(n); pile.append(n)
    for q in G-vus: s.b.pop(q); AIR.add(q)
elague()
while True:                                                            # derrière un cristal, la roche continue
    T = {(x+a,y+c,z+e) for (x,y,z), v in s.b.items() if y < 0 and (x,y,z) not in CQ for a,c,e in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)) if (x+a,y+c,z+e) not in s.b and (x+a,y+c,z+e) not in AIR and y+c < 0}
    if not T: break
    for q in T: s.b[q] = ('deep_lunar_stone[axis=y]', ETAGE if q[1] > B+8 else BAS); CQ.add(q)
# ================================================================ tentures en lambeaux, pointes, lianes, lanternes tombées
def plein(q): return q in s.b and s.b[q][0].split('[')[0] in ('croissant_ruines','croissant_fissure','croissant_gres','croissant_frise','deep_lunar_stone','cobbled_deep_lunar_stone','lunar_stone')
s.g = BAS; TENT = 0
for i in range(10):
    a = math.radians(36*i); vx, vz = math.sin(a), math.cos(a); f = ('west' if vx > 0 else 'east') if abs(vx) > abs(vz) else ('north' if vz > 0 else 'south'); d = DV[f]
    if i == 0: continue
    for dec in (-2,0,2):
        x, z = round(vx*19-(vz*dec if 1 else 0)), round(vz*19+vx*dec)
        while (x,b+3,z) in AIR and math.hypot(x,z) < 30: x -= d[0]; z -= d[2]
        x += d[0]; z += d[2]
        for h in ((5,3) if (i+dec) % 3 else (5,)):
            if all(libre(x,b+h+k,z) and plein((x-d[0],b+h+k,z-d[2])) for k in (0,1)): s.haut2('croissant_tenture_'+('kaelun','veille','route')[(i+dec//2) % 3],x,b+h,z,f); TENT += 1
for x, f in ((-9,'east'),(9,'west')):
    for z in (33,41):
        d = DV[f]
        if all(libre(x,b+2+k,z) and plein((x-d[0],b+2+k,z)) for k in (0,1)): s.haut2('croissant_tenture_kaelun',x,b+2,z,f); TENT += 1
CHEMIN = lambda x,z: abs(x) <= 2 and z > 0 or 34 < z < 41 and x > 8 or 36 <= x <= 40 and z > 40
for (x,y,z) in sorted(AIR):
    if (x,y,z) in s.b: continue
    bas = s.b.get((x,y-1,z),('',))[0].split('[')[0]; top = s.b.get((x,y+1,z),('',))[0].split('[')[0]; r = math.hypot(x,z)
    if bas in ('crescent_geode','crescent_crystal','cobbled_deep_lunar_stone','deep_lunar_stone') and R.random() < (.4 if bas[0] == 'c' and bas[1] == 'r' else .05) and not CHEMIN(x,z) and y < -1 and (r > 20 or bas != 'deep_lunar_stone') and (x,y+1,z) in AIR and not (z > 57 and bas[:2] != 'cr'): s.b[x,y,z] = ('crescent_spike[thickness=tip,vertical_direction=up,waterlogged=false]', JARDIN)
    elif top in ('crescent_geode','crescent_crystal','deep_lunar_stone','cobbled_deep_lunar_stone') and y > b+6 and y < -8 and r > 16 and R.random() < (.25 if top[:2] == 'cr' else .05): s.b[x,y,z] = ('crescent_spike[thickness=tip,vertical_direction=down,waterlogged=false]', ETAGE)
    elif top in ('deep_lunar_stone','cobbled_deep_lunar_stone','lunar_stone') and y > b+6 and r > 16 and z > -20 and R.random() < .045:
        n = R.randint(1,4)
        for i in range(n):
            q = (x,y-i,z)
            if q not in AIR or q in s.b or q[1] < b+5: break
            fin = i == n-1 or (x,y-i-1,z) not in AIR or (x,y-i-1,z) in s.b or y-i-1 < b+5; s.b[q] = ('violet_vines[tip=%s]' % ('true' if fin else 'false'), ETAGE)
s.g = JARDIN                                                           # au pied des piliers : ce que la cité avait de lumières
for x, z, casse in PIL:
    for dx, dz in ((2,0),(-2,0),(0,2),(0,-2)):
        if math.hypot(x+dx,z+dz) > 19 and libre(x+dx,b,z+dz): s.p(x+dx,b,z+dz,'croissant_meduse'); break
for x, z in ((8,43),(16,61),(7,57),(17,46),(5,44),(19,56)):             # dehors : le cristal remonte jusqu'ici
    eclat(x,1,z,R.uniform(-.5,.5),1,R.uniform(-.5,.5),R.uniform(2,4.5),.9,JARDIN,dans=False,mini=1)
elague()
# la lueur que les pierres ont gardée : on voit qui l'on combat (blocs de lumière invisibles, comme dans la salle actuelle)
for x in range(-20,21,5):
    for z in range(-20,21,5):
        if math.hypot(x,z) < 21 and libre(x,b+5,z): s.b[x,b+5,z] = ('light', ETAGE)
for x in range(-15,16,5):                                              # et sous le ciel de cristal
    for z in range(-15,16,5):
        y = int(voute(x,z))-1
        if math.hypot(x,z) < 17 and libre(x,y,z): s.b[x,y,z] = ('light', ETAGE)
for x, y, z in ((0,b+2,3),(-2,b+4,2),(2,b+4,2),(-7,LY+4,-22),(-7,LY-4,-22),(0,LY-8,-22),(5,LY-7,-22),(0,LY+7,-22),(5,LY+3,-22),(0,LY,-22)):
    if libre(x,y,z): s.b[x,y,z] = ('light', ETAGE)
for q in AIR:
    if q not in s.b: s.b[q] = ('air', BAS)
s.g = JARDIN; s.pnj(0,b,0,'thalven',0,'thalven.sommeil',1)
s.relier(lambda e: e.split('[')[0] in ('croissant_ruines','croissant_gres','croissant_quai'))
import plan
TITRE, SOUS, METIER = 'La grotte de Thalven', 'Là où l’ancien chef s’est enfermé', None
FICHE = ('<p>Quatre piliers brisés marquent la bouche. On descend trois escaliers, on traverse une rue de l’ancienne cité, écrasée sous la roche, puis on arrive à la porte.</p>'
 '<p>Le détail à retenir : son peuple est venu déposer des lampes devant la porte, et personne n’a osé entrer. Une seule lampe est passée de l’autre côté. Au plafond de la salle, Thalven a retracé en cristal le ciel qu’il ne voyait plus.</p>'
 '<p>Les géodes fendues de la rue et des escaliers font sortir les bêtes du Béhémoth. Dans la salle, il est seul.</p>')
for q, (e, g_) in list(s.b.items()):                                 # pas de minerai dans les murs : au joueur de miner (règle d'Alexandre, 30/12)
    if '_ore' in e: s.b[q] = ('deep_lunar_stone[axis=y]', g_)
BAT = s.b; PARCELLE = (1,34,23,69); LIMITES = (-30,-30,49,71); SOLS = plan.CROISSANT; DEPART = (12,1,40)
DEDANS = []; OUVERT = []; BAIES = []; PIECES = {}
BUTS = {'palier du haut': (12,Y2+1,63), 'palier du bas': (37,Y1+1,63), 'rue engloutie': (30,b,37), 'seuil des lampes': (0,b,38), 'salle': (0,b,14), 'fond de la salle': (0,b,-14), 'ouest de la salle': (-12,b,0), 'est de la salle': (12,b,-3)}
SITES = [dict(nom='Grotte seule', naturel=lambda p: lambda x,z: B-5, lit=lambda x,z: B-5), dict(nom='Sous l’île', naturel=lambda p: lambda x,z: 0)]
VUES = [('La salle',.0,.5,.75),('La rue et le seuil',.7,.7,1.1),('Tout',.5,.6,1.5),('Dessus',0,1.5,1.4)]; CENTRE = (4,B+4,8)
DEPARTS = [(0,b,34,3.14),(12,1,40,0)]
def audit():
    import blocs; M = {}
    def masque(e):
        if e not in M: M[e] = 0 if e == 'air' or e.startswith(('pnj:','eau')) else blocs.masque(blocs.etat(e))
        return M[e]
    o = []
    for q, (e, _) in s.b.items():
        if q[1] >= 0 or masque(e) == 63: continue
        for d in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
            n = (q[0]+d[0],q[1]+d[1],q[2]+d[2])
            if n not in s.b and n[1] < 0: o.append(f'trou dans la roche en {n}'); break
    for (x,y,z), (e, _) in s.b.items():
        if 'croissant_tenture' in e:
            d = DV[e.split('facing=')[1].split(',')[0].rstrip(']')]
            if masque(s.b.get((x-d[0],y,z-d[2]),('air',))[0]) != 63: o.append(f'tenture sans mur en {(x,y,z)}')
    # l'arène doit rester dégagée : rien d'autre que la gangue à moins de 9 blocs de la pierre
    for (x,y,z), (e, _) in s.b.items():
        if b <= y < b+6 and math.hypot(x,z) < 9 and e not in ('air','light') and not e.startswith('pnj') and (x,y,z) not in GANGUE and 'spike' not in e and 'meduse' not in e: o.append(f'arène encombrée en {(x,y,z)} : {e}')
    # un gros cristal ou un pilier ne doit tenir à rien d'autre qu'à la roche
    G = {q for q, v in s.b.items() if v[0] not in ('air','light') and not v[0].startswith('pnj')}; vus = {q for q in G if q in CQ}; pile = list(vus)
    while pile:
        x,y,z = pile.pop()
        for d in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
            n = (x+d[0],y+d[1],z+d[2])
            if n in G and n not in vus: vus.add(n); pile.append(n)
    o += [f'bloc sans appui en {q} : {s.b[q][0]}' for q in sorted(G-vus)]
    return o
