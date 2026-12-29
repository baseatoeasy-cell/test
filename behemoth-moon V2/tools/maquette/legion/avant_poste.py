"""Avant-poste du col : un donjon carré bâti à cheval sur la route. La cour est au sud."""
from legion.style import *
import math
TITRE, SOUS, METIER = 'Avant-poste du col', 'Légion écarlate', None
FICHE = fiche("Une Vigie dans la tourelle, un Briseur qui commande, cinq Légionnaires et un Cavalier de bronze. Ils tiennent la route : qui veut passer doit traverser leur donjon.",
  "la fleur de jade qui pousse dans la cellule. Un prisonnier l’a plantée là, et personne ne l’a arrachée.",
  "on a fouillé une brouette du Croissant ; elle est encore dans la cour, vidée.",
  "Les Chroniques disent que la Légion « tient les passages » : ce lieu le montre. À compléter : la page de la Légion, et celles de la Vigie, du Briseur et du Cavalier.")
s = Fort(23); S = s.pierre
E1, TO, GU = 6, 11, 17                                        # sol de l'étage, de la plate-forme, du guet
def pilastre(x,z,f,h=5): s.o(x,1,z,'socle',f); s.boite(x,2,z,x,h-1,z,S); s.o(x,h,z,'chapiteau',f)
# ---------------------------------------------------------------- bas : la route passe dessous
s.g = BAS
s.fondation(-7,-1,7,11)
s.anneau(-6,0,6,10,1,5,S); s.boite(-6,E1,0,6,E1,10,BO)
s.boite(-2,1,0,-2,5,10,S); s.boite(2,1,0,2,5,10,S); s.vide(-1,1,0,1,4,10); s.boite(-1,5,0,1,5,10,BO)
for z in (2,5,8): s.marche(-1,4,z,R4,'west',True); s.marche(1,4,z,R4,'east',True)
INVISIBLES = {}
for z,f,x0,d in ((10,'south',-1,1),(0,'north',1,-1)):
    s.boite(-1,4,z,1,4,z,'legion_plaque')
    for i in range(9):
        q = (x0+d*(i%3),1+i//3,z)
        if i in (1,4): INVISIBLES[q] = f'legion_herse[facing={f},mouvement=false,open=true,part={i}]'
        else: s.p(*q,'legion_herse',facing=f,part=i,open=True,mouvement=False)
for f,z in (('south',11),('north',-1)):
    for x in (-6,-2,2,6): pilastre(x,z,f)
    for a in (-5,-1,3):                                       # trois arcs par façade
        s.marche(a,5,z,R4,'west',True); s.marche(a+2,5,z,R4,'east',True); s.p(a+1,5,z,R4+'_dalle',type='top')
for f,x in (('west',-7),('east',7)):
    for z in (-1,3,7,11): pilastre(x,z,f)
    for a in (0,4,8): s.marche(x,5,a,R4,'north',True); s.marche(x,5,a+2,R4,'south',True); s.p(x,5,a+1,R4+'_dalle',type='top')
for x,z,f in ((-4,10,'south'),(4,10,'south'),(-4,0,'north'),(4,0,'north'),(6,2,'east'),(6,8,'east')): s.archere(x,3,z,f)
for x in (-3,3): s.o(x,3,11,'lanterne'); s.o(x,2,11,'console'); s.o(x,3,-1,'lanterne'); s.o(x,2,-1,'console','north')
# corps de garde à l'ouest, cachots à l'est
def passage(x,z): s.vide(x,1,z,x,3,z); s.BAIES.extend((x,y,z) for y in (1,2,3))
passage(-2,2); passage(2,5)
s.boite(3,1,3,5,5,3,S); s.boite(3,1,7,5,5,7,S)
for z,f in ((3,'south'),(7,'north')):
    for i in (0,1): s.p(4,1+i,z,'legion_cachot',facing=f,part=i,open=False,mouvement=False)
s.boite(3,3,3,5,3,3,R4); s.boite(3,3,7,5,3,7,R4)
s.p(5,0,8,'selenian_soil'); s.p(5,1,8,'moonbloom')
for z,f in ((3,'south'),(7,'north')):
    for x in (3,5):
        for y in (1,2): s.o(x,y,z,'barreaux',f,raccord=0)
s.p(5,1,9,'jade_fern'); s.p(5,0,9,'selenian_soil'); s.o(3,1,9,'paillasse','west'); s.o(4,1,9,'gamelle'); s.o(5,2,9,'anneaux','north') if 0 else None
s.o(3,1,1,'paillasse','west'); s.o(5,2,1,'anneaux','west'); s.p(5,1,5,'legion_registre',facing='west',lit=True); s.o(3,4,5,'lanterne_haute'); s.o(4,5,2,'lanterne_haute') if 0 else None
for z in (1,9): s.o(4,5,z,'lanterne_haute')
def volee(l, f, plein=True, m=BO):
    for k,(x,y,z) in enumerate(l):
        s.vide(x,y+1,z,x,y+3,z); s.marche(x,y,z,m,f)
        if plein and k: s.marche(x,y-1,z,m,OPP[f],True)
volee([(-5,1+i,9-i) for i in range(6)],'north')
s.haut2(-3,1,9,'legion_arsenal','west'); s.haut2(-3,1,8,'legion_arsenal','west'); s.p(-5,1,1,'legion_carte',facing='east',lit=False); s.o(-4,1,1,'tabouret'); s.o(-3,1,7,'baril'); s.o(-3,1,6,'caisse','west'); s.o(-3,2,6,'gamelle')
s.o(-3,5,4,'lanterne_haute'); s.o(-4,5,8,'lanterne_haute'); s.o(-4,5,1,'lanterne_haute'); s.o(0,4,3,'lanterne_haute'); s.o(0,4,7,'lanterne_haute'); s.o(-5,1,5,'baril'); s.p(-5,1,4,'charred_chest',facing='east')
# ---------------------------------------------------------------- étage : il s'élargit d'un bloc
s.g = ETAGE
s.anneau(-7,-1,7,11,E1,E1,'legion_frise'); s.anneau(-7,-1,7,11,E1+1,TO-1,S)
for x in (-7,7):
    for z in (-1,11):
        for y in range(E1+1,TO): s.p(x,y,z,PV if y%2 else R4)
s.boite(-7,TO,-1,7,TO,11,PV); s.anneau(-8,-2,8,12,TO,TO,'legion_frise')
for x in range(-7,8,2): s.o(x,TO-1,12,'console'); s.o(x,TO-1,-2,'console','north')
for z in range(0,12,2): s.o(-8,TO-1,z,'console','west'); s.o(8,TO-1,z,'console','east')
for x,z,f in ((-5,11,'south'),(5,11,'south'),(-5,-1,'north'),(0,-1,'north'),(5,-1,'north'),(7,3,'east'),(7,8,'east'),(-7,8,'west')): s.archere(x,8,z,f)
s.haut2(-3,8,12,'legion_banniere_korvath','south'); s.haut2(3,8,12,'legion_banniere_korvath','south'); s.o(0,8,12,'tusker')
s.haut2(-2,8,-2,'legion_banniere_chef','north'); s.haut2(2,8,-2,'legion_banniere_chef','north')
s.boite(4,7,11,6,7,11,BO); s.p(6,8,11,BO)                      # brèche rebouchée
# plate-forme
def creneau(x,z,f,k):
    if k%2 == 0: s.p(x,TO+1,z,R4); s.o(x,TO+2,z,'merlon',f)
    else: s.p(x,TO+1,z,R4+'_dalle',type='bottom')
for x in range(-8,9): creneau(x,12,'south',x); creneau(x,-2,'north',x)
for z in range(-1,12): creneau(-8,z,'west',z); creneau(8,z,'east',z)
for x in (-5,1): s.o(x,TO+1,11,'baliste')
s.boite(-5,TO+1,3,-3,TO+1,5,R4); s.boite(-4,TO+1,2,-4,TO+1,6,R4+'_escalier',facing='south',half='bottom',shape='straight') if 0 else None
s.p(-4,TO+1,4,'scarlet_magma'); 
for x,z,f in ((-4,3,'south'),(-4,5,'north'),(-5,4,'east'),(-3,4,'west')): s.p(x,TO+2,z,'legion_barreaux',facing=f,raccord=0)
s.p(-4,TO+2,4,'legion_brasero',facing='south',lit=True)
s.p(2,TO+1,4,'legion_gong',facing='south',lit=False); s.o(5,TO+1,10,'caisse'); s.o(6,TO+1,10,'caisse','east'); s.o(6,TO+2,10,'caisse'); s.o(-2,TO+1,10,'caisse'); s.o(6,TO+1,9,'baril')
# ---------------------------------------------------------------- escalier de bois et palier, à l'ouest
s.g = JARDIN
for i in range(6):
    for x in (-10,-9,-8):
        z = 11-i; s.marche(x,1+i,z,BO,'north')
        if i: s.boite(x,1,z,x,i,z,R4) if i < 3 else s.marche(x,i,z,BO,'south',True)
s.boite(-10,E1,2,-8,E1,5,BO)
for x,z in ((-10,2),(-10,5),(-8,2),(-8,5)): s.log(x,1,z,x,E1-1,z)
for z in range(2,6): s.o(-10,E1+1,z,'bastingage','west',raccord=0)
for x in (-9,-8): s.o(x,E1+1,2,'bastingage','north',raccord=0)
s.vide(-7,E1+1,3,-7,E1+3,4); s.BAIES += [(-7,y,z) for y in range(E1+1,E1+4) for z in (3,4)]
for z in (2,3): s.o(-9,1,z,'caisse','west')
s.o(-9,2,2,'caisse','south'); s.o(-9,1,4,'baril'); s.o(-8,1,2,'baril'); s.p(-8,1,3,'charred_log',axis='x'); s.p(-8,1,4,'charred_log',axis='x'); s.p(-8,2,3,'charred_log',axis='x')
# ---------------------------------------------------------------- salle de l'étage
s.g = ETAGE
for i in range(4): s.o(-6+i*2,E1+1,10,'paillasse','north')
for x in (-5,-1): s.o(x,E1+1,10,'caisse','north')
s.o(2,E1+1,10,'paillasse','north'); s.o(3,E1+1,10,'caisse','north')
s.o(3,E1+1,4,'tabouret'); s.o(5,E1+1,4,'tabouret'); s.p(4,E1+1,4,'legion_carte',facing='south',lit=False); s.o(4,E1+1,5,'tabouret')
s.p(6,E1+1,10,'charred_chest',facing='west'); s.o(6,E1+1,9,'baril'); s.haut2(6,E1+1,6,'legion_arsenal','west'); s.haut2(6,E1+1,5,'legion_arsenal','west')
s.o(6,E1+1,1,'baril'); s.o(5,E1+1,1,'baril'); s.o(6,E1+1,2,'caisse','west')
s.haut2(0,E1+2,10,'legion_banniere_korvath','north')
for x,z in ((-4,7),(0,8),(4,7),(-3,2),(4,3),(-6,1)): s.o(x,TO-1,z,'lanterne_haute')
for z in range(5,10): s.o(-4,E1+1,z,'bastingage','west',raccord=0) if z < 9 else None
s.log(-6,TO-1,5,6,TO-1,5,'x')
for x in (-2,2): s.log(x,E1+1,5,x,TO-2,5)
# ---------------------------------------------------------------- escalier de la plate-forme, sous un appentis de tuile
volee([(i,E1+1+i,0) for i in range(5)],'east')
s.boite(1,TO+1,-1,1,TO+2,1,S); s.boite(2,TO+1,1,3,TO+2,1,S); s.boite(2,TO+1,-1,3,TO+2,-1,S)
s.g = TOIT
for x in (0,1,2,3):
    s.marche(x,TO+3,-2,TU,'south'); s.marche(x,TO+3,2,TU,'north'); s.marche(x,TO+4,-1,TU,'south'); s.marche(x,TO+4,1,TU,'north'); s.p(x,TO+4,0,TU+'_dalle',type='double') if 0 else s.p(x,TO+5,0,TU+'_dalle',type='bottom')
    s.p(x,TO+3,-1,TU); s.p(x,TO+3,1,TU); s.p(x,TO+4,0,TU)
s.p(1,TO+3,0,S())
# ---------------------------------------------------------------- tourelle d'angle
s.g = ETAGE
s.anneau(4,-2,8,2,TO+1,GU-1,S)
for x in (4,8):
    for z in (-2,2):
        for y in range(TO+1,GU): s.p(x,y,z,PV if y%2 else R4)
s.vide(5,TO+1,-1,7,GU-1,1); s.vide(4,TO+1,0,4,TO+3,0); s.vide(6,TO+1,2,6,TO+3,2); s.BAIES += [(6,y,2) for y in range(TO+1,TO+4)]
s.boite(6,TO+1,0,6,GU-1,0,'charred_log',axis='y'); s.o(5,TO+4,1,'lanterne_haute') if 0 else s.p(6,TO+4,0,'legion_lanterne',facing='south'); s.p(6,TO+3,0,'legion_plaque')
s.anneau(3,-3,9,3,GU,GU,'legion_frise'); s.boite(4,GU,-2,8,GU,2,BO)
for x in (4,6,8): s.o(x,GU-1,3,'console'); s.o(x,GU-1,-3,'console','north')
for z in (-2,0,2): s.o(3,GU-1,z,'console','west'); s.o(9,GU-1,z,'console','east')
volee([(7,12,1)],'east',False); volee([(7,13,0),(7,14,-1)],'north'); volee([(6,15,-1),(5,16,-1)],'west')
s.p(6,GU,0,BO); s.vide(7,GU,-1,7,GU,0)
for y,z,x,f in ((15,2,8,'south') and (15,0,8,'east'),(14,0,4,'west')): s.archere(x,y,z,f)
for x in range(3,10):
    for z in range(-3,4):
        if x in (3,9) or z in (-3,3):
            f = 'west' if x == 3 else 'east' if x == 9 else 'north' if z == -3 else 'south'
            if x in (3,9) and z in (-3,3): s.log(x,GU+1,z,x,GU+4,z)
            elif (x+z)%2: s.o(x,GU+1,z,'merlon',f)
            else: s.o(x,GU+1,z,'bastingage',f,raccord=0)
s.log(3,GU+5,-3,9,GU+5,-3,'x'); s.log(3,GU+5,3,9,GU+5,3,'x'); s.log(3,GU+5,-2,3,GU+5,2,'z'); s.log(9,GU+5,-2,9,GU+5,2,'z'); s.log(4,GU+5,0,8,GU+5,0,'x')
s.o(6,GU+4,0,'lanterne_haute'); s.haut2(6,GU+1,2,'legion_longue_vue','south'); s.p(8,GU+1,2,'legion_plaque'); s.p(8,GU+2,2,'legion_fanal',facing='south',lit=True); s.o(4,GU+1,2,'baril')
s.o(6,GU+1,0,'bastingage','east',raccord=0)
C = toits.poser(s,[prisme(2,-4,10,4,GU+5,[1,2,2],forme='croupe',mat=TU,rive=None,faite=False)]); s.g = TOIT
for (x,z),(h,f,fa,*_) in C.items():
    i = min(x-2,10-x,z+4,4-z); e = s.b[x,h,z][0]
    if i >= 2: s.boite(x,GU+5+sum([1,2,2][:min(i,4)-1]),z,x,h-1,z,TU)
    if i == 0: s.p(x,h,z,e.replace(TU,BO))
    elif not fa and min(x-2,10-x) == min(z+4,4-z):
        for y in range(h-3,h+1):
            q = s.b.get((x,y,z))
            if q and q[1] == TOIT and TU in q[0]: s.p(x,y,z,q[0].replace(TU,R4))
Y = GU+5+5; s.p(6,Y+1,0,R4); s.p(6,Y+2,0,'legion_plaque'); s.o(6,Y+3,0,'fleche')
# ---------------------------------------------------------------- cour
s.g = JARDIN
r = s.R
for x,z in [(x,24) for x in range(-14,14)]+[(-14,z) for z in range(1,24)]+[(13,z) for z in range(1,24)]+[(x,1) for x in range(-13,-7)]+[(x,1) for x in range(8,13)]:
    if z == 24 and -1 <= x <= 1: continue
    h = 4 if (x*3+z*2)%7 == 0 else 2 if (x*5+z*3)%11 == 0 else 3; s.log(x,1,z,x,h,z)
    if h < 4 and (x+z)%2 == 0: s.p(x,h+1,z,'charred_fence')     # pointes
    if h == 4 and (x*3+z*2)%14: s.p(x,5,z,'charred_fence')
s.log(-2,1,24,-2,6,24); s.log(2,1,24,2,6,24); s.log(-3,5,24,3,5,24,'x'); s.o(0,6,24,'tusker')
for x in (-1,1): s.o(x,4,24,'lanterne_haute')
def tente(x0,z0,n):
    """tente à deux pans, faîte nord-sud, ouverte au sud : 6 de large, n de long"""
    for z in range(z0,z0+n):
        for k in range(3): s.o(x0+k,1+k,z,'pente','west'); s.o(x0+5-k,1+k,z,'pente','east')
    for k,h in ((1,1),(2,2),(3,2),(4,1)):
        for y in range(1,h+1): s.o(x0+k,y,z0,'laize')
    s.p(x0+2,1,z0+n-1,'charred_fence') if 0 else None
tente(6,14,5); tente(-13,14,5)
for x0 in (6,-13):
    for z in (15,16): s.o(x0+(1 if x0 > 0 else 4),1,z,'paillasse','south')
    s.o(x0+(4 if x0 > 0 else 1),1,15,'caisse','south'); s.o(x0+2,2,16,'lanterne') if 0 else None
s.p(-4,1,17,'legion_brasero',facing='south',lit=True)
for x,z in ((-6,17),(-4,19),(-3,15),(-5,15)): s.o(x,1,z,'tabouret')
s.haut2(3,1,13,'legion_arsenal','south'); s.haut2(4,1,13,'legion_arsenal','south'); s.haut2(5,1,13,'legion_arsenal','south')
for i in (0,1): s.p(4+0,1+i,21,'croissant_brouette',facing='south',part=i) if 0 else None
s.c(4,1,20,'fardeaux','west'); s.c(5,1,21,'voiles'); s.c(3,1,21,'prunelles'); s.c(5,1,20,'natte') if 0 else None
s.o(-5,1,22,'caisse'); s.o(-6,1,22,'caisse','east'); s.o(-6,2,22,'caisse'); s.o(-7,1,22,'baril'); s.o(-6,1,21,'baril')
for z in range(4,9): s.p(11,1,z,'charred_fence')                 # attache du Cavalier
s.p(11,2,4,'charred_fence'); s.p(11,2,8,'charred_fence'); s.o(12,1,5,'baril'); s.o(12,1,6,'baril')
# habitants
s.g = ETAGE; s.pnj(6,GU+1,1,'vigie_des_cretes',0,'Veille'); s.pnj(-5,TO+1,9,'legionnaire_de_ligne',0,'garde'); s.pnj(1,TO+1,9,'legionnaire_de_ligne',0,'garde')
s.g = JARDIN; s.pnj(-3,1,13,'legionnaire_de_ligne',0,'garde'); s.pnj(2,1,13,'legionnaire_de_ligne',0,'garde'); s.pnj(-6,1,19,'briseur_ecarlate',140,'garde'); s.pnj(9,1,6,'cavalier_de_bronze',0,'Veille'); s.pnj(3,1,26,'legionnaire_de_ligne',0,'garde')
BAT = s.fini(); PARCELLE = (-16,-6,15,27); DEPART = (0,1,27)
def rue(sol):
    r = random.Random(5); o = {}
    for z in range(-22,44):
        for x in range(-4,5):
            c = 1.5*math.sin((z-30)*.25)*(z > 28)+1.5*math.sin((z+8)*.3)*(z < -8); d = abs(x-c)
            if d < 1.6 or d < 2.7 and r.random() < .45: o[x,z] = r.choices([PV,'scorched_rock',R4],[6,2,2])[0]
    for x in range(-13,13):                                   # terre battue de la cour
        for z in range(12,24):
            k = min(math.hypot(x+4,z-17)/5, math.hypot(x-9,z-10)/4, math.hypot(x+9,z-13)/3)
            if k < 1 and r.random() < 1.15-k: o.setdefault((x,z),'scorched_rock')
    return o
DEDANS = [(-6,0,1,-2,5,9),(2,0,1,6,5,9),(-7,E1,-1,7,TO-1,11),(4,TO+1,-2,8,GU-1,1),(0,TO,-1,4,TO,1),(1,TO+1,-1,3,TO+5,1)]; OUVERT = [(-1,0,0,1,5,10),(4,GU,-2,8,GU+12,2)]
TERRASSES = [(-7,TO+1,-1,7,TO+3,11)]
BAIES = s.BAIES+[(x,y,z) for x in (-1,0,1) for y in (1,2,3,4) for z in (0,10)]+[(x,y,z) for x in range(3,10) for z in range(-3,4) for y in range(GU+1,GU+5) if x in (3,9) or z in (-3,3)]
PIECES = {'corps de garde': (-4,1,3), 'couloir des cachots': (4,1,5), 'salle': (-1,E1+1,7), 'plate-forme': (0,TO+1,7), 'guet': (5,GU+1,0)}
BUTS = {'passage nord': (0,1,0), 'passage sud': (0,1,10), 'palier': (-9,E1+1,4), 'baliste ouest': (-5,TO+1,9), 'baliste est': (1,TO+1,9), 'longue-vue': (6,GU+1,1), 'feu de cour': (-4,1,16), 'tente est': (9,1,17), 'tente ouest': (-10,1,17), 'attache': (10,1,6)}
PAR_DEHORS = {'palier': (-9,E1+1,4)}
bruit = lambda x,z: .8*math.sin(x*.21+1)*math.cos(z*.17)
def col(p): return lambda x,z: 9*lisse((abs(x)-15)/12)*(1-.3*math.cos(z*.2))+bruit(x,z)*.5
SITES = [dict(nom='Col', naturel=col), dict(nom='Pente', naturel=lambda p: lambda x,z: -.28*(z-10)-.1*x), dict(nom='Plat', naturel=lambda p: bruit)]
VUES = [('Route',.5,.3,1.5),('Façade',0,.15,1.4),('Est',1.45,.3,1.45),('Arrière',2.7,.3,1.5),('Ouest',-1.2,.35,1.45),('Dessus',0,1.45,1.9)]
