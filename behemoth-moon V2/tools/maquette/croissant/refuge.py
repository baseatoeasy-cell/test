"""Le refuge : un village caché dans une grande grotte. Entrée sous une calèche brisée. B : le sol de la place, sous la surface (y = 0)."""
import math, random, types
from croissant import commun, camp_plan as C
from croissant.style import *
s = Abri(77); R = random.Random(5); B = -28
def bruit(x, z, k=1): return math.sin(x*.21*k+1.3)*math.cos(z*.17*k-.6)+.5*math.sin(x*.43*k-z*.37*k)
def ray(x, z):
    a = math.atan2(z, x); return math.hypot(x/30, z/24)/(1+.06*math.sin(3*a+1)+.045*math.sin(5*a+.4)+.03*math.sin(9*a))
LAC = lambda x, z: math.hypot((x-17)/9.5, (z-2)/9.8)+.08*math.sin(math.atan2(z-2, x-17)*4+1)
def sol(x, z):
    """hauteur du dernier bloc de sol"""
    l = LAC(x, z)
    if TERRE(x, z) or z <= -7 and x >= 12: return B
    if l < 1: return B-1-round(3.2*(1-l*l))
    if z <= -8 and x < 12: return B+3
    return B
def voute(x, z):
    r = min(1, ray(x, z)); return B+3+17*(1-r**3)**.6+1.3*bruit(x, z)
ILOT = (15,-2); TERRE = lambda x, z: math.hypot(x-ILOT[0], (z-ILOT[1])*1.05)+.25*bruit(x*3,z*3) < 2.7        # l'îlot de l'arbre
PILIERS = [(23,14,2.2),(-19,14,1.8),(25,-8,2.3)]
def pilier(x, y, z):
    for a, b, r in PILIERS:
        h = (y-B)/16; e = r*(.62+1.5*(h-.45)**2)+.35*bruit(x*2+y, z*2)
        if math.hypot(x-a, z-b) < e+.3: return True
    return False
# ---------------------------------------------------------------- l'air
AIR = set()
for x in range(-36, 37):
    for z in range(-30, 31):
        if ray(x, z) < 1:
            for y in range(sol(x, z)+1, int(voute(x, z))+1):
                if not pilier(x, y, z): AIR.add((x,y,z))
for q in [q for q in AIR if q[0] <= -23 and -9 <= q[2] <= 5 or q[0] >= 25-(q[1] % 3 == 0)-(abs(q[2]-2) < 2) and -3 <= q[2] <= 6]: AIR.discard(q)      # la falaise de la maison creusée, et celle de la cascade
def creuse(x0,y0,z0,x1,y1,z1):
    for x in range(x0,x1+1):
        for y in range(y0,y1+1):
            for z in range(z0,z1+1): AIR.add((x,y,z))
# puits de lumière au-dessus du lac
for y in range(int(voute(20,6))-1, 1):
    for x in range(15,26):
        for z in range(1,12):
            if math.hypot(x-20-.7*math.sin(min(y,-3)*.5), z-6-.6*math.cos(min(y,-3)*.4)) < 2.3+.35*math.sin(min(y,-3)*1.1+x): AIR.add((x,y,z))
# l'escalier d'entrée (trois de large), le belvédère, l'escalier qui longe la paroi
BEL = -17
for k in range(17): creuse(-1, -k, 38-k, 1, 0 if 38-k >= 34 else min(-2, -k+4), 38-k)
creuse(-4, BEL+1, 15, 4, BEL+4, 21)
for k in range(11): creuse(-5-k, BEL+1-k, 18, -5-k, BEL+5-k, 19)
creuse(-18, B+1, 17, -15, B+4, 20)
# ---------------------------------------------------------------- les maisons
def place(x0,z0,x1,z1,b,h=9): creuse(x0-1, b+1, z0-1, x1+1, b+h, z1+1)
place(-15,0,-5,8,B,10); place(5,8,11,13,B,8) ; place(2,-18,9,-12,B+3); place(-8,-18,-2,-13,B+3); place(-18,-17,-12,-12,B+3)
s.maison(-15,0,-5,8,B,(-5,4,'east'),'x',[(-12,8,'south'),(-8,8,'south'),(-12,0,'north'),(-8,0,'north'),(-5,2,'east'),(-5,6,'east')])
s.maison(5,8,11,13,B,(7,8,'north'),'x',[(9,8,'north'),(11,10,'east'),(5,11,'west')], rive='croissant_ruines')
s.maison(2,-18,9,-12,B+3,(5,-12,'south'),'z',[(3,-12,'south'),(7,-12,'south'),(9,-15,'east'),(2,-15,'west')])
s.maison(-8,-18,-2,-13,B+3,(-5,-13,'south'),'x',[(-7,-13,'south'),(-3,-13,'south'),(-2,-16,'east')], rive='croissant_ruines')
s.maison(-18,-17,-12,-12,B+3,(-15,-12,'south'),'x',[(-17,-12,'south'),(-13,-12,'south'),(-12,-15,'east')])
# la maison dans la roche : une façade, une pièce creusée
creuse(-29,B+1,-4,-24,B+4,2); creuse(-22,B+1,-6,-18,B+6,4)
s.g = BAS
for z in range(-6,5):
    for y in range(B+1,B+6): s.p(-23,y,z,s.R.choices(['croissant_ruines','croissant_fissure'],[4,1])[0] if y < B+5 else 'croissant_frise')
for z in (-5,-2,1,3): s.log(-23,B+1,z,-23,B+4,z,bois=BOIS) if z != -1 else None
s.porte(-23,B+1,-1,'west'); s.p(-23,B+2,-4,'croissant_hublot',facing='east'); s.p(-23,B+2,2,'croissant_hublot',facing='east')
s.boite(-29,B,-4,-24,B,2,'croissant_quai'); s.log(-26,B+4,-4,-26,B+4,2,'z',BOIS); s.p(-26,B+3,-1,'croissant_lanterne_s'); s.p(-29,B+1,2,'croissant_lanterne')
for q, v in list(s.b.items()):
    if v[1] == ETAGE: s.b[q] = (v[0], BAS)
# ---- dedans : la maison commune
b = B+1
for x in (-12,-11,-10,-9): s.m(x,b,4,'table','south')
s.m(-12,b+1,4,'pains','south'); s.m(-10,b+1,4,'poissons','south'); s.m(-9,b+1,4,'lanterne')
for x in (-12,-10,-9): s.m(x,b,3,'banc','south'); s.m(x,b,5,'banc','north')
s.p(-14,b,4,'marmite_des_escales',facing='east'); s.m(-14,b,3,'poissons','east'); s.m(-14,b,5,'prunelles','east'); s.m(-14,b,6,'fardeaux','east'); s.m(-14,b,7,'lanterne')
s.couche(-13,b,1,'west') if 0 else s.couche(-14,b,1,'west'); s.coffre(-11,b,1,'south'); s.m(-10,b,1,'atlas','south'); s.m(-7,b,1,'fardeaux','south'); s.m(-6,b,1,'lanterne'); s.m(-6,b,7,'pouf','west'); s.m(-7,b,7,'voiles','north'); s.m(-11,b,7,'prunelles','north'); s.m(-10,b,7,'pains','north')
s.m(-7,b,4,'couloir','east')
# l'atelier du voilier
s.deux('table_du_voilier',8,b,12,'north'); s.m(6,b,12,'voiles','north'); s.m(6,b,11,'voiles','east'); s.m(10,b,12,'voiles','west'); s.couche(10,b,9,'north'); s.m(6,b,10,'fardeaux','east')
# la maison des cartes
c = B+4
s.deux('table_des_cartes',5,c,-17,'south'); s.m(3,c,-17,'atlas','south'); s.m(4,c,-17,'atlas','south'); s.m(7,c,-17,'carte','south'); s.m(3,c,-15,'atlas','east'); s.m(3,c,-13,'lanterne'); s.couche(8,c,-16,'north') if 0 else s.couche(8,c,-17,'north'); s.m(8,c,-13,'pouf','west'); s.p(5,B+3,-15,'croissant_rose_vents',facing='south'); s.m(8,c,-14,'table','west'); s.m(8,c+1,-14,'pains','west')
# les deux petites maisons
s.couche(-7,c,-17,'north'); s.couche(-6,c,-17,'north'); s.m(-3,c,-17,'voiles','south'); s.m(-4,c,-17,'fardeaux','south'); s.m(-7,c,-14,'lanterne'); s.m(-3,c,-14,'pouf','west'); s.m(-5,c,-15,'tapis','south'); s.m(-4,c,-15,'tapis','south')
s.couche(-17,c,-16,'north'); s.couche(-15,c,-16,'north'); s.m(-16,c,-16,'duvet','south'); s.m(-13,c,-16,'table','south'); s.m(-13,c+1,-16,'barque','south'); s.m(-13,c,-13,'lanterne'); s.m(-17,c,-13,'pouf','east'); s.m(-15,c,-14,'natte','south')
# la maison dans la roche
s.couche(-29,b,-4,'west'); s.couche(-29,b,-2,'west'); s.couche(-29,b,0,'west'); s.m(-24,b,2,'fardeaux','west'); s.m(-25,b,2,'table','north'); s.m(-25,b+1,2,'prunelles','north'); s.m(-24,b,-4,'voiles','west'); s.m(-25,b,-1,'couloir','east')
# ---- les murs : tentures des cités perdues et guirlandes
for x,y,z,t,f in ((-14,b+1,2,'kaelun','east'),(-14,b+1,6,'veille','east'),(-13,b+1,7,'route','north'),(-9,b+1,7,'kaelun','north'),(-9,b+1,1,'veille','south'),
                  (10,b+1,11,'route','west'),(6,b+1,9,'veille','south'),(5,c+1,-17,'route','south'),(6,c+1,-17,'kaelun','south'),(3,c+1,-16,'veille','east'),(8,c+1,-16,'route','west'),
                  (-5,c+1,-17,'veille','south'),(-7,c+1,-15,'route','east'),(-14,c+1,-16,'kaelun','south'),(-17,c+1,-14,'veille','east'),(-29,b+1,-3,'route','east'),(-29,b+1,-1,'kaelun','east'),(-29,b+1,1,'veille','east')):
    if any((x,y+i,z) in s.b and s.b[x,y+i,z][0] != 'air' for i in (0,1)): print('tenture gênée', x,y,z); continue
    s.haut2('croissant_tenture_'+t,x,y,z,f)
GUIR = []
def tendre(x0,x1,z0,z1,y):
    for x in range(x0,x1+1):
        for z in range(z0,z1+1): s.p(x,y,z,'croissant_guirlande',facing='south' if z0 == z1 else 'east'); GUIR.append((x,y,z))
tendre(-14,-6,2,2,b+3); tendre(-14,-6,6,6,b+3); tendre(3,8,-14,-14,c+3); tendre(6,10,11,11,b+3)
s.m(-10,b,6,'tapis','south'); s.m(-9,b,6,'tapis','south')
# ---------------------------------------------------------------- belvédère, escaliers
s.g = JARDIN
def massif(x0,z0,x1,z1,haut):
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            for y in range(B,haut+1): AIR.discard((x,y,z)); s.p(x,y,z,'croissant_frise' if y == haut-1 and z == z0 else s.R.choices(['croissant_ruines','croissant_fissure'],[6,1])[0] if y < haut else 'croissant_gres')
massif(-4,15,4,21,BEL)
for x in range(-1,2):
    for y in range(B+1,B+5):
        if not (y == B+4 and x): AIR.add((x,y,15)); s.b.pop((x,y,15),None)      # niche au pied du belvédère, avec la stèle
for i in (0,1): s.p(0,B+1+i,15,'croissant_memoire',**{'facing':'north','part':i})
s.p(-1,B+1,15,'croissant_lanterne'); s.p(1,B+1,15,'croissant_lanterne')
for x in (-3,3): s.haut2('croissant_tenture_kaelun',x,BEL-4,14,'north')
for x in range(-4,5):
    if x in (-4,4): s.p(x,BEL+1,15,'croissant_ruines'); s.p(x,BEL+2,15,'croissant_lanterne')
    else: s.p(x,BEL+1,15,'croissant_filet',facing='north')
for z in (16,17,20,21): s.p(4,BEL+1,z,'croissant_filet',facing='east') if z < 20 else None
# le détail : on laisse sa lampe violette ici, on prend une lanterne orange
for i, z in enumerate((18,19,20)): s.p(4,BEL+1,z,'croissant_etal',facing='west'); s.p(4,BEL+2,z,'croissant_meduse')
for z in (20,): s.p(-4,BEL+1,z,'croissant_etal',facing='east'); s.p(-4,BEL+2,z,'croissant_lanterne')
for k in range(17):                                                    # on descend vers le nord
    for x in (-1,0,1):
        s.p(x,-k,38-k,'croissant_ruines_escalier',facing='south',half='bottom',shape='straight'); s.p(x,-k-1,38-k,'croissant_ruines'); AIR.discard((x,-k,38-k))
    if k > 5 and k % 4 == 2:
        for x in (-2,2): s.p(x,-k+2,38-k,'croissant_meduse'); AIR.add((x,-k+2,38-k)); s.p(x,-k+1,38-k,'croissant_ruines')
for k in range(11):                                                    # puis vers l'ouest, le long de la paroi
    for z in (18,19):
        s.p(-5-k,BEL-k,z,'croissant_ruines_escalier',facing='east',half='bottom',shape='straight'); AIR.discard((-5-k,BEL-k,z))
        for y in range(B,BEL-k): s.p(-5-k,y,z,'croissant_ruines'); AIR.discard((-5-k,y,z))
    for y in range(B,BEL-k+1): s.p(-5-k,y,17,'croissant_ruines'); AIR.discard((-5-k,y,17))
    if (-5-k,BEL-k+1,17) in AIR or 1: s.p(-5-k,BEL-k+1,17,'croissant_filet' if k % 5 else 'croissant_ruines',**({'facing':'north'} if k % 5 else {})); AIR.add((-5-k,BEL-k+1,17))
    if k % 5 == 0: s.p(-5-k,BEL-k+2,17,'croissant_lanterne'); AIR.add((-5-k,BEL-k+2,17))
# ---------------------------------------------------------------- terrasse du nord : mur, murets, escalier
for x in range(-22,12):
    if ray(x,-8) >= 1: continue
    for y in (B+1,B+2,B+3): s.p(x,y,-8,s.R.choices(['croissant_ruines','croissant_fissure'],[5,1])[0]) if (x,B+4,-8) in AIR or 1 else None
    if x not in (-1,0,1): s.p(x,B+4,-8,'croissant_ruines'); (x % 6 == 0) and s.p(x,B+5,-8,'croissant_lanterne')
for i, z in enumerate((-5,-6,-7)):
    for x in (-1,0,1): s.p(x,B+1+i,z,'croissant_ruines_escalier',facing='north',half='bottom',shape='straight'); [s.p(x,y,z,'croissant_ruines') for y in range(B+1,B+1+i)]
    for x in (-2,2): [s.p(x,y,z,'croissant_ruines') for y in range(B+1,B+2+i)]
for x in (-2,2): s.p(x,B+2,-5,'croissant_lanterne')
# ---------------------------------------------------------------- la place : grand feu, bancs, étals
for x, z in ((0,3),(1,3),(0,4),(1,4)): s.p(x,b,z,'feu_croissants',facing='south',lit=True)
for x, z, f in ((0,0,'south'),(1,0,'south'),(-3,3,'east'),(4,4,'west')): s.m(x,b,z,'banc',f)
for x, z, f in ((-2,1,'east'),(3,1,'west'),(4,2,'west'),(-3,5,'east')): s.m(x,b,z,'pouf',f)
for x in (-1,0,1): s.m(x,b,8,'table','south'); s.m(x,b,7,'banc','south'); s.m(x,b,9,'banc','north')              # la grande table
s.m(-1,b+1,8,'pains','south'); s.m(0,b+1,8,'lanterne'); s.m(1,b+1,8,'poissons','south')
for x, z in ((-3,-2),(5,-2),(-3,10),(4,10)):
    for y in range(4): s.m(x,b+y,z,'piquet')
tendre(-2,4,-2,-2,b+3); tendre(-2,3,10,10,b+3); tendre(-3,-3,-1,9,b+3)
def etal(x, z, k, garni):
    for i in range(3): s.m(x+i,b,z,'etal','south'); s.m(x+i,b+3,z,'pente_'+(k if i % 2 == 0 else 'nuit'),'south'); s.p(x+i,b+3,z-1,'croissant_quai_dalle',type='bottom') if 0 else None; s.m(x+i,b+3,z-1,'pente_'+(k if i % 2 == 0 else 'nuit'),'north')
    for X in (x,x+2): s.m(X,b+1,z,garni[0 if X == x else 1],'south'); [s.m(X,b+j,z-1,'piquet') for j in range(3)]
    s.m(x+1,b+1,z,'lanterne')
etal(-12,-4,'marche',('prunelles','pains')); etal(-8,-4,'nuit',('voiles','atlas')); etal(3,-5,'marche',('poissons','carte'))
for x, z, k, f in ((-13,-5,'fardeaux','south'),(-9,-6,'fardeaux','south'),(-5,-6,'prunelles','south'),(6,-6,'fardeaux','south'),(7,-6,'voiles','west'),(3,-7,'fardeaux','south'),(5,-7,'fardeaux','south')): s.m(x,b,z,k,f)
for x in (3,5): s.m(x,b+1,-7,'fardeaux','south')
# des colonnes contre le mur de la terrasse, pour casser la grande façade ; entre elles, une cave et des bannières
for x in (-22,-18,-14,-8,-4,4,8):
    if (x,B+1,-7) in AIR and (x,B+1,-7) not in s.b:
        for y in (1,2,3): s.m(x,B+y,-7,'colonne')
for x, t in ((-16,'route'),(-6,'kaelun'),(6,'veille')):
    if (x,B+3,-7) in AIR: s.haut2('croissant_tenture_'+t,x,B+2,-7,'south')
creuse(-12,B+1,-11,-9,B+2,-9)
for x in (-11,-10):
    for y in (1,2): s.b.pop((x,B+y,-8),None); AIR.add((x,B+y,-8))
for x, z, k, f in ((-12,-11,'fardeaux','south'),(-11,-11,'prunelles','south'),(-10,-11,'fardeaux','south'),(-9,-11,'poissons','south'),(-12,-10,'pains','east'),(-9,-9,'lanterne',None),(-12,-9,'fardeaux','east')): s.m(x,b,z,k,f)
# ---- la famille qui vient d'arriver : la tente à peine montée, la lampe violette encore allumée
def poser(p, ox, oz, n):
    for (x,y,z), (k, g) in C.fini(C.tourner(p, n)).items(): s.b[x+ox,y+B,z+oz] = (k, TOIT if g == C.TOIT else JARDIN)
creuse(-15,B+1,10,-8,B+6,16); poser(C.petite('marche','nuit',2), -14, 14, 3)
s.m(-9,b,11,'fardeaux','west'); s.m(-9,b,12,'fardeaux','west'); s.m(-9,b+1,12,'voiles','west'); s.m(-9,b,15,'meduse'); s.m(-12,b,15,'fardeaux','north')
# ---- le chantier : une maison de plus, à moitié montée
creuse(13,B+1,-17,21,B+7,-9); s.boite(14,B,-15,20,B,-10,'croissant_ruines'); s.boite(15,B,-14,19,B,-12,'croissant_quai')
for x in range(14,21):
    for z in range(-15,-9):
        if (x in (14,20) or z in (-15,-10)) and not (z == -10 and x in (16,17)):
            h = 1 if z == -10 else {0:3,1:2,2:2,3:1}.get((x+z*2) % 5, 1)
            for y in range(1,h+1): s.p(x,B+y,z,'croissant_ruines' if y == 1 else 'croissant_gres')
for x, z in ((14,-15),(20,-15),(14,-10),(20,-10)): s.log(x,B+1,z,x,B+4,z,bois=BOIS)
s.log(14,B+5,-15,20,B+5,-15,'x',BOIS); s.log(14,B+5,-14,14,B+5,-10,'z',BOIS)
for x in (15,16,17): s.p(x,B+3,-14,'croissant_quai_dalle',type='top')                              # l'échafaudage
for x in (15,17):
    for y in (1,2): s.m(x,B+y,-14,'piquet')
s.p(16,B+4,-14,'croissant_tuile'); s.p(19,b,-12,'treuil_du_croissant',facing='west')
for q, k in (((12,b,-13),'crescent_log[axis=z]'),((12,b,-12),'crescent_log[axis=z]'),((12,b+1,-13),'crescent_log[axis=z]'),((18,b,-9),'croissant_gres'),((19,b,-9),'croissant_gres'),((18,b+1,-9),'croissant_gres'),((21,b,-11),'croissant_tuile'),((21,b,-12),'croissant_tuile')): AIR.add(q); s.p(*q,k)
# ---- l'enclos
creuse(13,B+1,12,20,B+5,17)
for x in range(13,21):
    for z in range(13,18):
        if x in (13,20) or z in (13,17): s.p(x,b,z,'crescent_fence' if (x,z) != (13,15) else 'crescent_fence_gate[facing=east,in_wall=false,open=false,powered=false]')
s.p(21,b,16,'cobbled_lunar_stone'); s.p(18,b,16,'mangeoire_croissant[garnie=true]'); s.p(19,b,14,'crescent_leaves')
# ---- la terrasse : bancs, ballots, plates-bandes et volets
for x, z, k, f in ((-11,-10,'banc','south'),(-10,-10,'banc','south'),(10,-10,'pouf','west'),(-19,-10,'fardeaux','south'),(-10,-13,'fardeaux','south'),(-10,-14,'voiles','south')): s.m(x,c,z,k,f)
s.m(10,c,-9,'lunette','south')
for x0, z1, x1, h, trous in ((-18,-12,-12,B+3,(-15,)),(-8,-13,-2,B+3,(-5,)),(2,-12,9,B+3,(5,)),(-15,8,-5,B,())):
    z = z1+1
    for x in range(x0+1,x1):
        if min([abs(x-t) for t in trous] or [9]) > 1 and (x,h+1,z) in AIR and (x,h+1,z) not in s.b: s.p(x,h,z,'crescent_moss'); s.p(x,h+1,z,R.choice(['moon_violet','lunar_lily','violet_tuft','violet_tuft']))
for x, z, f, h in ((-17,-12,'south',c),(-13,-12,'south',c),(-7,-13,'south',c),(-3,-13,'south',c),(3,-12,'south',c),(7,-12,'south',c),(9,8,'north',b)):
    for a in (-1,1):
        q = (x+a,h+1,z+DV[f][2])
        if q in AIR and q not in s.b and s.b.get((x+a,h+1,z),('',))[0].split('_')[0] == 'croissant': s.p(*q,'crescent_trapdoor',facing=f,half='bottom',open=True,powered=False,waterlogged=False)
# ---------------------------------------------------------------- le lac : passerelle, îlot et son arbre, ponton, radeau, cascade
def pilotis(x, z, lampe=True):
    for y in (B-2,B-1,B): s.p(x,y,z,'crescent_log[axis=y]')
    s.p(x,B+1,z,'croissant_piquet'); lampe and s.p(x,B+2,z,'croissant_lanterne')
for x in range(7,14):
    for z in (-3,-2):
        if not TERRE(x,z) and LAC(x,z) < 1.1: s.p(x,B,z,'croissant_quai')
for x, z in ((8,-4),(12,-4),(8,-1),(12,-1)): pilotis(x,z,z == -4)
for x in range(7,12):
    for z in (4,5): s.p(x,B,z,'croissant_quai')
pilotis(12,4); s.p(12,B,5,'croissant_quai'); s.m(8,b,4,'amarrage'); s.m(9,b,4,'poissons','south'); s.m(10,b,4,'barque','south'); s.p(6,b,6,'sechoir',facing='east')
s.p(12,B,6,'croissant_quai')
for z in range(7,12):                                                  # un petit radeau, revenu de la pêche
    for x in (12,14): s.p(x,B,z,'crescent_log[axis=z]')
    s.p(13,B,z,'croissant_quai')
for y in range(5): s.m(13,b+y,10,'piquet')
for x in (12,13,14):
    for y in (2,3,4): s.p(x,b+y,11,'croissant_toile_'+('nuit' if x != 13 else 'marche'),facing='south',raccord=0)
    s.m(x,b+1,11,'vergue','south')
s.m(14,b,8,'fardeaux','west'); s.m(14,b,9,'poissons','west')
X, Z = ILOT                                                            # l'arbre de la mémoire
for y in range(B+1,B+8): s.p(X,y,Z,'crescent_log[axis=y]')
for dx, dz, y in ((1,0,5),(2,0,6),(-1,0,6),(0,1,5),(0,-1,6),(0,-2,6)): s.p(X+dx,B+y,Z+dz,f"crescent_log[axis={'x' if dx else 'z'}]")
for x in range(X-4,X+5):
    for z in range(Z-4,Z+5):
        for y in range(B+5,B+11):
            d = math.sqrt((x-X)**2+(z-Z)**2+((y-B-7.4)*1.25)**2)
            if d < 3.5+.5*bruit(x*4,z*4+y) and (x,y,z) in AIR and (x,y,z) not in s.b and not (y == B+5 and d < 2.6): s.p(x,y,z,'crescent_leaves')
for x, z in ((X-2,Z-1),(X+2,Z+1),(X-1,Z+2),(X+1,Z-2),(X-3,Z+1),(X+3,Z-1)):   # une lanterne par disparu
    y = next((y for y in range(B+3,B+9) if s.b.get((x,y,z),('',))[0] == 'crescent_leaves'), None)
    if y: s.p(x,y-1,z,'croissant_lanterne_s',force=False)
for i in (0,1): s.p(X-1,b+i,Z+1,'croissant_memoire',facing='west',part=i)
s.p(X-2,b,Z-1,'croissant_prunelles',facing='west'); s.p(X+1,b,Z+1,'moon_violet'); s.p(X,b,Z-1,'lunar_lily'); s.p(X+1,b,Z-1,'moon_violet')
for z in (1,2):                                                        # la cascade sort d'un trou de la falaise et coule contre la roche
    x = max(x for x in range(18,30) if (x,B+3,z) in AIR); haut = B+12
    for y in range(B,haut+1): AIR.add((x,y,z)); s.b[x,y,z] = ('eau_chute', JARDIN)
    for X1 in range(x+1,x+4):
        for y in (haut,haut+1): AIR.add((X1,y,z))
        s.b[X1,haut,z] = ('eau', JARDIN)
    AIR.add((x,haut+1,z))
# ---------------------------------------------------------------- petits champs, éclairés à l'orange
for x in range(-24,-17):
    for z in range(7,12):
        if (x,B+1,z) not in AIR or pilier(x,B+1,z) or (x,B+1,z) in s.b: continue
        if (x,z) in ((-21,9),): s.p(x,B,z,'eau'); continue
        s.p(x,B,z,'selenian_farmland[moisture=7]'); s.p(x,b,z,'prunellier_du_croissant[age=4]' if z < 9 else f'culture_seigle_embruns[age={7-(x+z)%2}]')
# ---------------------------------------------------------------- lanternes au bout de cordes, lianes, cristaux
def suspendre(x, z, bas, quoi='croissant_lanterne_s'):
    s.g = ETAGE; y = int(voute(x, z)) 
    if (x,y,z) not in AIR or (x,z) in s.surface: return
    while y > bas: s.p(x,y,z,'croissant_hauban',force=False); y -= 1
    s.p(x,bas,z,quoi,force=False)
for x, z, y in ((-6,-5,B+7),(5,1,B+7),(9,7,B+7),(20,0,B+5),(-11,-6,B+9),(17,-11,B+7),(21,9,B+6),(-19,-3,B+7),(-20,9,B+5),(-1,-11,B+10),(-10,-11,B+10),(10,-6,B+7),(17,14,B+5),(8,15,B+5),(-12,12,B+7),(-17,5,B+7)): suspendre(x,z,y)
def coque():
    """la roche autour de l'air : deux blocs d'épaisseur ; le haut dans le groupe 2 (« Voile, voûte ») pour pouvoir l'enlever"""
    m = {}; F = list(AIR)
    for (x,y,z) in F:
        for dx in (-2,-1,0,1,2):
            for dy in (-2,-1,0,1,2):
                for dz in (-2,-1,0,1,2):
                    if abs(dx)+abs(dy)+abs(dz) <= 2: q = (x+dx,y+dy,z+dz); q not in AIR and q not in s.b and q[1] <= 0 and m.setdefault(q, 0)
    return m
CH = {}
def ligne(a, c, w=1.0):
    n = int(math.hypot(c[0]-a[0], c[1]-a[1])*3)+1
    for i in range(n+1):
        x, z = a[0]+(c[0]-a[0])*i/n, a[1]+(c[1]-a[1])*i/n
        for dx in (-1,0,1):
            for dz in (-1,0,1):
                if math.hypot(dx,dz) <= w and R.random() < (.95 if not dx and not dz else .6): CH[round(x)+dx,round(z)+dz] = 1
for c0 in ((-4,4),(4,8),(0,-4),(-16,17),(6,4),(7,-2),(-21,-1),(-18,6),(0,14),(-11,-2),(-11,-7)): ligne((0,3.5) if c0 != (-16,17) else (-3,9), c0)
for a, c0 in (((0,-9),(5,-11)),((0,-9),(-5,-12)),((0,-9),(-15,-10)),((-3,9),(0,5)),((-15,-10),(-15,-11)),((4,6),(4,15)),((4,15),(12,15)),((7,-6),(12,-8)),((12,-8),(16,-9)),((-3,9),(-10,13))): ligne(a, c0)
for x in range(-5,7):
    for z in range(-2,9):
        if math.hypot(x-.5,z-3.5) < 4.6: CH[x,z] = 1
# des lanternes partout où l'on marche : jamais plus de 6 blocs jusqu'à la suivante
LUMI = [q for q, v in s.b.items() if v[0].startswith(('croissant_lanterne','feu_croissants'))]
def loin(x,y,z,d): return all(math.dist((x,y,z), q) > d for q in LUMI)
def pose_libre(x,z):
    y = sol(x,z)+1
    if sum((x+a,y,z+c0) in AIR and (x+a,y,z+c0) not in s.b and LAC(x+a,z+c0) > 1 for a in (-1,0,1) for c0 in (-1,0,1)) < 8: return False       # jamais dans un passage étroit
    return ray(x,z) < .93 and (x,y,z) in AIR and (x,y+1,z) in AIR and (x,y+2,z) in AIR and all((x,y+i,z) not in s.b for i in (0,1)) and (x,z) not in s.surface and LAC(x,z) > 1.08 and not (x,y-1,z) in s.b and not (-1 <= x <= 1 and -10 <= z <= -4)
s.g = JARDIN
BORD = sorted({(x+a,z+c) for x,z in CH for a in (-1,0,1) for c in (-1,0,1)} - set(CH))
for tour, dist in ((BORD,4.3), ([(x,z) for x in range(-30,31) for z in range(-24,25)],5.6)):
    for x, z in tour:
        if pose_libre(x,z) and not any((x+a,z+c) in s.colonnes and '_door' in s.b.get((x+a,sol(x+a,z+c)+1,z+c),('',))[0] for a in (-2,-1,0,1,2) for c in (-2,-1,0,1,2)):
            y = sol(x,z)+1
            if loin(x,y+1,z,dist): s.p(x,y,z,'croissant_piquet'); s.p(x,y+1,z,'croissant_lanterne'); LUMI.append((x,y+1,z))
for x, z in ((14,-9),(20,-9)): (x,b,z) in AIR and (x,b,z) not in s.b and s.p(x,b,z,'croissant_lanterne')
for x, z in ((-22,-2),(-22,0)): s.b[x,b,z] = ('croissant_piquet', JARDIN); s.b[x,b+1,z] = ('croissant_lanterne', JARDIN)      # deux lanternes de chaque côté de la porte creusée
s.p(16,b,-11,'croissant_lanterne',force=False); s.p(-10,b,14,'croissant_lanterne',force=False)
CQ = coque()
for x in range(-7,8):
    for z in range(31,43):
        for y in (-1,0): (x,y,z) not in AIR and (x,y,z) not in s.b and CQ.setdefault((x,y,z),0)
for (x,y,z) in CQ:
    haut = y > B+7; libre = (x,y+1,z) in AIR; plaf = (x,y-1,z) in AIR
    if libre and y <= B+3 and not haut: 
        eau_ici = LAC(x,z) < 1 and z > -9
        n = bruit(x,z,1.4)+R.uniform(-.25,.25); e = 'regolith' if eau_ici else ('croissant_gres' if R.random() < .88 else 'croissant_ruines') if (x,z) in CH else 'crescent_moss' if n > .05 else 'regolith' if n > -.75 else 'lunar_stone'
    elif y > -4: e = 'regolith'
    elif plaf and y > B+5: e = R.choices(['lunar_stone','deep_lunar_stone[axis=y]','lumen_crystal','regolith'],[70,14,2.2,10])[0]
    else: e = R.choices(['lunar_stone','cobbled_lunar_stone','deep_lunar_stone[axis=y]','lunar_silver_ore'],[66,18,12,1.5])[0]
    s.b[x,y,z] = (e, ETAGE if haut else BAS)
# l'eau du lac
for x in range(4,31):
    for z in range(-12,17):
        if LAC(x,z) < 1 and ray(x,z) < 1:
            for y in range(sol(x,z)+1, B+1):
                if (x,y,z) in AIR and (x,y,z) not in s.b: s.b[x,y,z] = ('eau', JARDIN)
# lianes au plafond et le long des parois hautes, touffes et fleurs au sol
for (x,y,z) in sorted(AIR):
    if y > B+7 and (x,y+1,z) not in AIR and (x,y+1,z) in s.b and s.b[x,y+1,z][0].split('[')[0] in ('lunar_stone','deep_lunar_stone','regolith','lumen_crystal') and (x,z) not in s.surface and not (-6 <= x <= 5 and z > 13) and R.random() < (.16 if bruit(x,z,2) > .2 else .04):
        n = R.randint(1,5)
        for i in range(n):
            q = (x,y-i,z)
            if q not in AIR or q in s.b: break
            s.b[q] = ('violet_vines[tip=%s]' % ('true' if i == n-1 or (x,y-i-1,z) not in AIR or (x,y-i-1,z) in s.b else 'false'), ETAGE)
    elif (x,y-1,z) in s.b and s.b[x,y-1,z][0] == 'crescent_moss' and (x,y,z) not in s.b and (x,z) not in CH and R.random() < .2: s.b[x,y,z] = (R.choices(['violet_tuft','moon_violet','lunar_lily'],[8,2,1])[0], JARDIN)
# ---------------------------------------------------------------- à la surface : une calèche brisée, posée par terre
s.g = ETAGE; cal = C.P()
for z in range(34,40):
    for x, f in ((-2,'west'),(2,'east')): s.p(x,1,z,'croissant_ridelle',facing=f); s.p(x,2,z,'croissant_bache_flanc',facing=f)
    s.p(1,3,z,'croissant_bache_courbe',facing='east'); s.p(0,3,z,'croissant_bache_dessus',facing='west'); s.p(-1,3,z,'croissant_bache_courbe',facing='west')
for x in (-1,0,1):
    for y in (1,2): s.p(x,y,34,'croissant_toile_nuit',facing='north',raccord=0)
for i in range(4): s.p(5+i//2,1,37+i%2,'croissant_roue',facing='west',part=i,pose='couchee')          # une roue à plat dans l'herbe
for i in range(4): s.p(-4,1+i//2,40+i%2,'croissant_roue',facing='west',part=i,pose='seule')           # l'autre debout, contre deux ballots
s.m(-3,1,40,'fardeaux','west'); s.m(-3,1,41,'fardeaux','west')
s.p(-1,1,32,'croissant_brancard',facing='north',bout=True); s.p(-1,1,33,'croissant_brancard',facing='north',bout=False); s.p(1,1,33,'croissant_brancard',facing='north',bout=True)
s.m(3,1,35,'fardeaux','south'); s.m(3,1,36,'voiles','east'); s.m(4,1,40,'fardeaux','west')
for x, z in ((-5,33),(-6,34),(5,33),(6,41)): s.p(x,1,z,'crescent_leaves')
s.p(-5,2,33,'crescent_leaves')
# margelle naturelle du puits de lumière
for x in range(14,27):
    for z in range(0,13):
        d = math.hypot(x-20,z-6)
        if (x,0,z) not in AIR and d < 5 and any((x+a,0,z+c) in AIR for a in (-1,0,1) for c in (-1,0,1)): s.p(x,1,z,'cobbled_lunar_stone' if R.random() < .6 else 'lunar_stone'); s.p(x,2,z,'cobbled_lunar_stone' if R.random() < .5 else 'lunar_stone')
for q in AIR:
    if q not in s.b: s.b[q] = ('air', BAS)
# ---------------------------------------------------------------- habitants
s.g = JARDIN
GENS = (
    (-13,b,3,'intendante_3',90,'mijoter',1),(8,b,11,'voilier_2',0,'coudre',1),(5,c,-16,'cartographe_2',180,'tracer',1),            # au travail
    (2,b,2,'voyageur_3',50,'saluer',.6),(-2,b,2,'voyageur_1',280,'repos',1),(-2,b,4,'enfant_1',265,'repos',2),(3,b,5,'intendante_1',120,'repos',3),(-1,b,5,'enfant_2',215,'repos',1),   # le conteur et ceux qui écoutent
    (-11,b,-5,'intendante_2',0,'servir',1),(-11,b,-3,'voyageur_2',180,'donner',.8),(-7,b,-5,'voilier_1',0,'repos',1),(-6,b,-3,'cartographe_1',150,'repos',2),(4,b,-6,'voyageur_1',0,'donner',.5),   # le marché
    (-10,b,13,'voyageur_2',60,'charger',1.2),(-9,b,14,'enfant_3',190,'saluer',.5),(-8,b,13,'intendante_1',90,'saluer',.7),       # ceux qui viennent d'arriver
    (18,b,-13,'voilier_3',270,'hisser',1),(17,b,-9,'voyageur_3',180,'charger',.8),                                               # le chantier
    (10,b,5,'voyageur_1',200,'sangler',1),(13,b,8,'voilier_1',30,'charger',1),(13,b,-1,'cartographe_3',290,'repos',1),            # le lac et l'îlot
    (15,b,15,'voyageur_3',250,'donner',1),(-18,b,7,'intendante_3',90,'charger',.6),                                              # les bêtes, le champ
    (9,c,-9,'cartographe_1',300,'observer',1),(-9,c,-9,'voyageur_1',20,'repos',2),(-4,c,-11,'enfant_1',90,'marche',.3),(-7,c,-11,'enfant_3',270,'marche',.6),   # la terrasse
    (-3,BEL+1,18,'voyageur_3',200,'saluer',.4),(-24,b,0,'voilier_1',90,'repos',1))
for x,y,z,n,yaw,g,t in GENS: s.pnj(x,y,z,'croissant_'+n,yaw,g,t)
for x,y,z,n,yaw,g,t in ((17,b,14,'sautefaille_du_croissant',60,'broute',1),(15,b,16,'sautefaille_du_croissant',150,'repos-couche',1),(18,b,15,'picore_lune',120,'picore',.3),(19,b,16,'picore_lune',200,'marche-sol',.3),(-1,b,2,'loup_des_iles',300,'assis',1),(11,b,16,'picore_lune',30,'marche-sol',.2)): s.pnj(x,y,z,n,yaw,g,t)
# les défenses : deux pierres de garde et le carillon au belvédère, un cercle de repli sur la place, trois mages (01/01)
for x in (-3,3):
    for i in (0,1): s.p(x,BEL+1+i,16,'croissant_pierre_garde',chargee=True,facing='south',part=i)
s.p(0,BEL+1,16,'croissant_carillon',facing='south')
for i in range(9): s.p(i%3,b,-3+i//3,'croissant_cercle',part=i)
for x,y,z,n,yaw,g,t in ((2,BEL+1,19,'crescent_mage',150,'repos',1),(4,b,-2,'crescent_mage',90,'parler',1),(-1,b,-2,'croissant_enfant_2',270,'repos',1),(-4,b,-2,'crescent_traveller_2',290,'parler',1),(-16,c,-9,'crescent_mage',330,'repos',1)):
    if s.b.get((x,y,z),('air',))[0] == 'air': s.pnj(x,y,z,n,yaw,g,t)
if (14,b,0) in AIR: s.pnj(14,b,0,'thalven_voyageur',75,'voyageur.repos',1)      # Thalven libéré : seulement après sa libération, au pied de l'arbre des disparus
for q in [q for q, v in s.b.items() if v[0] == 'crescent_fence']: s.b[q] = ('crescent_fence[east=false,north=false,south=false,waterlogged=false,west=false]', s.b[q][1])
s.relier(lambda e: e.split('[')[0] in ('croissant_quai','croissant_ruines','croissant_gres','lunar_stone','stripped_crescent_log','crescent_log'))
import plan
TITRE, SOUS, METIER = 'Le refuge', 'Un village caché sous la terre', commun.Metiers('intendante','voilier','cartographe')
FICHE = '<p>C’est ici que le peuple se cache. On y entre par une calèche brisée, abandonnée exprès : l’escalier est dedans.</p><p>Le détail à retenir : au belvédère, chacun laisse sa lampe violette et prend une lanterne orange. En bas, la Légion ne peut pas les voir, alors toutes les lumières sont chaudes.</p><p>Pour voir le village d’en haut, enlève « Voile, voûte ». Pour voir dans les maisons, enlève aussi « Toits ».</p><p>Sur l’îlot, au pied de l’arbre des disparus, on peut croiser Thalven : il n’y vient qu’une fois libéré et remis sur pied. La maquette le montre ; dans le jeu, sa place reste vide jusque-là.</p>'
for q, (e, g_) in list(s.b.items()):                                 # pas de minerai dans les murs : au joueur de miner (règle d'Alexandre, 30/12)
    if '_ore' in e: s.b[q] = ('lunar_stone', g_)
BAT = s.b; PARCELLE = (-9,-6,24,43); LIMITES = (-34,-29,34,45); SOLS = plan.CROISSANT; DEPART = (0,1,43)
DEDANS = [(-30,B,-5,-23,B+5,3),(-13,B,-12,-8,B+3,-8),(-15,B,0,-5,B+6,8),(5,B,8,11,B+6,13),(2,B+3,-18,9,B+11,-12),(-8,B+3,-18,-2,B+10,-13),(-18,B+3,-17,-12,B+10,-12)]; OUVERT = []; BAIES = [(x,B+y,-8) for x in (-11,-10) for y in (1,2)]
PIECES = {}; BUTS = {'belvédère': (0,BEL+1,18), 'place': (-2,b,3), 'maison commune': (-8,b,4), 'marmite': (-13,b,4), 'lit de l’intendante': (-13,b,2), 'atelier': (8,b,11), 'lit du voilier': (9,b,10), 'maison des cartes': (5,c,-15), 'lit du cartographe': (7,c,-16), 'petite maison': (-5,c,-15), 'maison de l’enfant': (-14,c,-14), 'maison dans la roche': (-26,b,-1), 'ponton': (11,b,5), 'îlot': (13,b,-3), 'radeau': (13,b,8), 'champ': (-20,b,6), 'étal 1': (-11,b,-3), 'étal 2': (-7,b,-3), 'étal 3': (4,b,-4), 'cave': (-10,b,-10), 'tente': (-12,b,12), 'chantier': (17,b,-12), 'enclos': (15,b,14), 'terrasse': (9,c,-10), 'pied du belvédère': (0,b,13)}
SITES = [dict(nom='Grotte seule', naturel=lambda p: lambda x,z: B-6, lit=lambda x,z: B-6), dict(nom='Sous l’île', naturel=lambda p: lambda x,z: 0)]
VUES = [('La place',.5,.5,.55),('Tout le village',.4,.75,1.0),('Vers le lac',-1.2,.45,.6),('Vers les terrasses',.1,.35,.6),('Dessus',0,1.5,1.1)]; CENTRE = (0,B+3,2)
DEPARTS = [(0,BEL+1,17,3.14),(0,1,43,3.14)]

# ---------------------------------------------------------------- mes contrôles en plus du robot : trous dans la roche, décor sans appui
def audit():
    import blocs
    M = {}
    def masque(e):
        if e not in M: M[e] = 0 if e == 'air' or e.startswith(('pnj:','eau')) else blocs.masque(blocs.etat(e))
        return M[e]
    plein = lambda q: q in s.b and masque(s.b[q][0]) == 63
    o = []
    for q, (e, g) in s.b.items():
        if q[1] >= 0 or masque(e) == 63: continue
        for d in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
            n = (q[0]+d[0],q[1]+d[1],q[2]+d[2])
            if n not in s.b and n[1] < 0: o.append(f'trou dans la roche en {n}'); break
    for (x,y,z), (e, g) in s.b.items():
        if 'croissant_tenture' in e:
            d = DV[re_face(e)]
            if not plein((x-d[0],y,z-d[2])): o.append(f'tenture sans mur en {(x,y,z)}')
    G = set(GUIR)
    for (x,y,z) in GUIR:
        e = s.b.get((x,y,z),('',))[0]
        if not e.startswith('croissant_guirlande'): o.append(f'guirlande coupée en {(x,y,z)} par {e}'); continue
        for d in (-1,1):
            q = (x+d,y,z) if 'south' in e else (x,y,z+d)
            if q not in G and s.b.get(q,('air',))[0] == 'air': o.append(f'guirlande sans appui en {q}')
    return o
def re_face(e): return e.split('facing=')[1].split(',')[0].rstrip(']')
