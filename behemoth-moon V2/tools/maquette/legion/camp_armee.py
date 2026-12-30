"""Camp d'armée : enceinte de pierre, donjon au centre, deux tours rondes de bois à des coins opposés, terrain d'entraînement à l'est."""
from legion.style import *
from legion.pieces import leve_ici
import math
TITRE, SOUS, METIER = 'Camp d’armée', 'Légion écarlate', None
FICHE = fiche("Une garnison entière : douze Légionnaires, deux Briseurs qui les entraînent, un Graveur des sceaux au conseil, un Titan et un Tusker. On dort sous la tente, on mange dehors, on s’entraîne du matin au soir.",
  "les mannequins du terrain d’entraînement. Ils sont habillés en soldats du Val.",
  "le conseil vient de quitter la grande table, en haut du donjon ; les pions sont restés du côté du Val.",
  "Les Chroniques parlent des « campements qui rassemblent les légions » : en voici un. À compléter : la page de la Légion, et celles du Légionnaire, du Briseur, du Titan et du Tusker.")
s = Fort(41); S = s.pierre
X0, X1, Z0, Z1 = -26, 26, -22, 24                             # ligne du mur
disque = lambda cx,cz,r,r0=-1: [(x,z) for x in range(int(cx-r)-1,int(cx+r)+2) for z in range(int(cz-r)-1,int(cz+r)+2) if (r0 < 0 or math.hypot(x-cx,z-cz) > r0) and math.hypot(x-cx,z-cz) <= r]
SE, NO = (24,22), (-24,-20); ronds = set(disque(*SE,4.4))|set(disque(*NO,4.4))
bastion = lambda x,z: -29 <= x <= -23 and 21 <= z <= 27 or 23 <= x <= 29 and -25 <= z <= -19
chatelet = lambda x,z: abs(x) <= 6 and z >= 20
# ---------------------------------------------------------------- sol de la cour
s.g = JARDIN
for x in range(X0+1,X1):
    for z in range(Z0+1,Z1): s.p(x,0,z,'scarlet_ash')
# ---------------------------------------------------------------- enceinte et chemin de ronde
s.g = BAS
tour = [(x,z,f) for x in range(X0,X1+1) for z,f in ((Z0,'north'),(Z1,'south'))]+[(x,z,f) for z in range(Z0+1,Z1) for x,f in ((X0,'west'),(X1,'east'))]
for x,z,f in tour:
    if (x,z) in ronds or bastion(x,z) or chatelet(x,z): continue
    s.boite(x,-7,z,x,-1,z,'scorched_rock'); s.p(x,0,z,PV); s.boite(x,1,z,x,3,z,S); s.p(x,4,z,'legion_frise'); s.p(x,5,z,S())
    if (x+z)%2 == 0: s.p(x,6,z,R4); s.o(x,7,z,'merlon',f)
for x in range(X0+1,X1):
    for z in range(Z0+1,Z1):
        if (x in (X0+1,X0+2,X1-1,X1-2) or z in (Z0+1,Z0+2,Z1-1,Z1-2)) and (x,z) not in ronds and not bastion(x,z) and not chatelet(x,z): s.p(x,4,z,BO)
for z in range(-13,21,5):
    for x in (X0+2,X1-2):
        if (x,z) not in ronds and not bastion(x,z): s.log(x,1,z,x,3,z)
for x in range(-18,22,5):
    for z in (Z0+2,Z1-2):
        if (x,z) not in ronds and not bastion(x,z) and not chatelet(x,z): s.log(x,1,z,x,3,z)
def contre(x,z,f):
    s.boite(x,-7,z,x,-1,z,'scorched_rock'); s.p(x,0,z,PV); s.contrefort(x,z,f,1,4)
for x in (-19,-14,-9,9,14): contre(x,Z1+1,'north')
for x in (-16,-10,-4,2,8,14,20): contre(x,Z0-1,'south')
for z in (-12,-6,0,6,12,18): contre(X0-1,z,'east')
for z in (-14,-8,-2,4,10,15): contre(X1+1,z,'west')
# coins carrés, avec une baliste
for x0,z0,sx,sz in ((-29,21,-1,1),(23,-25,1,-1)):
    s.boite(x0,-7,z0,x0+6,-1,z0+6,'scorched_rock'); s.boite(x0,0,z0,x0+6,0,z0+6,PV); s.boite(x0,1,z0,x0+6,3,z0+6,'scorched_rock'); s.anneau(x0,z0,x0+6,z0+6,1,3,S); s.boite(x0,4,z0,x0+6,4,z0+6,PV); s.anneau(x0,z0,x0+6,z0+6,4,4,'legion_frise')
    for x in range(x0,x0+7):
        for z in range(z0,z0+7):
            bx = x == (x0 if sx < 0 else x0+6); bz = z == (z0+6 if sz > 0 else z0)
            ox = x == (x0+6 if sx < 0 else x0) and (z >= z0+4 if sz > 0 else z <= z0+2); oz = z == (z0 if sz > 0 else z0+6) and (x <= x0+3 if sx < 0 else x >= x0+3)
            if bx or bz or ox or oz: s.creneau(x,5,z,'south' if z == z0+6 else 'north' if z == z0 else 'west' if x == x0 else 'east',x+z)
s.o(-26,5,25,'baliste','south'); s.o(26,5,-23,'baliste','north'); s.o(-28,5,23,'caisse'); s.o(28,5,-21,'caisse'); s.o(-27,5,23,'baril') if 0 else None
# montées au chemin de ronde
s.volee([(-13+i,1+i,21) for i in range(4)],'east'); s.p(-9,4,21,BO); s.volee([(13-i,1+i,-19) for i in range(4)],'west'); s.p(9,4,-19,BO)
for x in (-9,): s.log(x,1,21,x,3,21)
s.log(9,1,-19,9,3,-19)
# ---------------------------------------------------------------- châtelet d'entrée
s.boite(-6,-7,20,6,-1,27,'scorched_rock'); s.boite(-6,0,20,6,0,27,PV); s.boite(-6,1,20,6,3,27,S); s.boite(-6,4,20,6,4,27,'legion_frise'); s.boite(-6,5,20,6,5,27,PV)
s.vide(-1,1,20,1,4,27); s.vide(-2,1,22,2,4,25); s.boite(-2,5,20,2,5,27,BO)
INVISIBLES = {}
for z,f,x0,d in ((27,'south',-1,1),(20,'north',1,-1)):
    s.boite(-1,4,z,1,4,z,'legion_plaque')
    for i in range(9):
        q = (x0+d*(i%3),1+i//3,z)
        if i in (1,4): INVISIBLES[q] = f'legion_herse[facing={f},mouvement=false,open=true,part={i}]'
        else: s.p(*q,'legion_herse',facing=f,part=i,open=True,mouvement=False)
for x in (-6,-2,2,6):
    s.boite(x,-7,28,x,-1,28,'scorched_rock'); s.p(x,0,28,PV); s.pilastre(x,28,'south')
for x in (-4,4): s.o(x,3,28,'lanterne'); s.o(x,2,28,'console')
s.o(0,5,28,'tusker')
s.g = ETAGE
for x in range(-6,7):
    if abs(x) < 4: s.creneau(x,6,27,'south',x)
    s.creneau(x,6,20,'north',x)
for x,f in ((-6,'west'),(6,'east')):
    for z in (21,24): s.creneau(x,6,z,f,z)
    for z in (22,23): s.marche(x+(1 if x > 0 else -1),5,z,BO,'west' if x > 0 else 'east')
for x0 in (-6,4):
    s.boite(x0,6,25,x0+2,11,27,S); s.pavillon(x0-1,24,x0+3,28,11,[2,2]); s.haut2(x0+1,7,28,'legion_banniere_chef','south')
    s.archere(x0+1,9,27,'south') if 0 else None
s.p(0,6,23,'legion_gong',facing='south',lit=False); s.o(-2,6,21,'baril'); s.coffre(3,6,21,'south','camp_armee'); s.o(2,6,21,'caisse')
# ---------------------------------------------------------------- tours rondes
def ronde(cx,cz,k,portes):
    """k = 1 ou -1 : la même tour, tournée d'un demi-tour"""
    s.g = BAS
    for x,z in disque(cx,cz,4.4): s.boite(x,-7,z,x,-1,z,'scorched_rock'); s.p(x,0,z,PV); s.boite(x,1,z,x,3,z,'scorched_rock'); s.p(x,4,z,BO)
    s.g = ETAGE
    for x,z in disque(cx,cz,4.4,3.4): s.log(x,1,z,x,9,z); s.p(x,4,z,BO)
    for x,z in disque(cx,cz,4.4,3.4):
        if abs(x-cx) == 3 and abs(z-cz) == 3 or (x-cx,z-cz) in ((4*k,0),(0,4*k)): s.o(x,7,z,'barreaux','east' if x > cx else 'west',raccord=0) if x != cx else s.o(x,7,z,'barreaux','south',raccord=0); s.BAIES.append((x,7,z))
    for x,z in portes: s.vide(x,5,z,x,7,z); s.BAIES.extend((x,y,z) for y in (5,6,7))
    for x,z in disque(cx,cz,5.4,4.4): s.p(x,9,z,BO+'_dalle',type='top')
    for x,z in disque(cx,cz,5.4): s.p(x,10,z,BO)
    F = {1:'south',-1:'north'}[k]; W = {1:'west',-1:'east'}[k]; m = lambda a,b,c: (cx+k*a,c,cz+k*b)
    s.volee([m(2,-1,5),m(2,0,6),m(2,1,7),m(2,2,8)],F); s.volee([m(1,2,9),m(0,2,10)],W)
    bord = disque(cx,cz,5.4,4.55)
    for x,z in bord:
        a,b = x-cx,z-cz; f = ('east' if a > 0 else 'west') if abs(a) > abs(b) else ('south' if b > 0 else 'north')
        if (abs(a),abs(b)) in ((5,1),(1,5)) and (a*b > 0) or (abs(a),abs(b)) == (4,3): s.log(x,11,z,x,14,z)
        elif (a+b)%2: s.o(x,11,z,'merlon',f)
        else: s.o(x,11,z,'bastingage',f,raccord=0)
    for x,z in disque(cx,cz,5.4,4.55): s.p(x,15,z,BO)
    s.o(cx-k,14,cz,'lanterne_haute'); s.log(cx-4,15,cz,cx+4,15,cz,'x'); s.o(cx,9,cz-k,'lanterne_haute')
    s.haut2(cx-k,11,cz-3*k if 0 else cz+3*k,'legion_longue_vue',F)
    s.pnj(cx-k,11,cz+2*k,'vigie_des_cretes',0 if k > 0 else 180,'Veille')
    s.p(cx-3*k,11,cz-2*k,'legion_plaque'); s.p(cx-3*k,12,cz-2*k,'legion_fanal',facing=F,lit=True)
    s.g = TOIT; R = [6.1,5.45,4.8,4.15,3.5,2.95,2.4,1.9,1.45,1,.5]
    for i,q in enumerate(R):
        n = R[i+1] if i+1 < len(R) else 0
        for x,z in disque(cx,cz,q,n-1.1 if n > 2 else -1):
            m = BO if i == 0 else TU; plein = math.hypot(x-cx,z-cz) <= q-.33 or q < 1.5
            s.p(x,15+i,z,m if plein else m+'_dalle',force=(x,15+i,z) not in s.b,**({} if plein else dict(type='bottom')))
    y = 15+len(R); s.p(cx,y,cz,R4); s.p(cx,y+1,cz,'legion_plaque'); s.o(cx,y+2,cz,'fleche')
ronde(*SE,1,[(20,22),(20,23),(24,18),(25,18)]); ronde(*NO,-1,[(-20,-21),(-20,-20),(-25,-16),(-24,-16)])
# ---------------------------------------------------------------- donjon
E1, TO = 6, 11
s.g = BAS
s.fondation(-7,-11,7,3); s.anneau(-6,-10,6,2,1,5,S); s.boite(-6,E1,-10,6,E1,2,BO); s.anneau(-6,-10,6,2,E1,E1,'legion_frise')
s.vide(-5,1,-9,5,5,1); s.vide(-1,1,2,1,3,2); s.BAIES += [(x,y,2) for x in (-1,0,1) for y in (1,2,3)]
for x in (-3,3): s.pilastre(x,3,'south'); s.pilastre(x,-11,'north')
for z in (-7,-1):
    for x,f in ((-7,'west'),(7,'east')): s.pilastre(x,z,f)
for x in (-7,7):
    for z in (-11,3): s.o(x,1,z,'socle','south'); s.boite(x,2,z,x,TO-1,z,S)
s.boite(-2,4,3,2,4,3,BO); s.p(0,4,3,'legion_plaque')
for x in (-5,5): s.o(x,3,3,'lanterne'); s.o(x,2,3,'console')
for x,z,f in ((-4,-10,'north'),(0,-10,'north'),(4,-10,'north'),(-6,-4,'west'),(6,-4,'east')): s.archere(x,3,z,f)
s.volee([(5,1+i,-i) for i in range(6)],'north')
s.g = ETAGE
s.anneau(-6,-10,6,2,E1+1,TO-1,S); s.boite(-7,TO,-11,7,TO,3,PV); s.anneau(-7,-11,7,3,TO,TO,'legion_frise')
for x in range(-5,6,2): s.o(x,TO-1,3,'console'); s.o(x,TO-1,-11,'console','north')
for z in range(-9,3,2): s.o(-7,TO-1,z,'console','west'); s.o(7,TO-1,z,'console','east')
for x,z,f in ((-4,2,'south'),(4,2,'south'),(-4,-10,'north'),(0,-10,'north'),(4,-10,'north'),(-6,-6,'west'),(6,-1,'east')): s.archere(x,8,z,f)
s.haut2(-2,8,3,'legion_banniere_korvath','south'); s.haut2(2,8,3,'legion_banniere_ysmera','south'); s.haut2(0,8,3,'legion_banniere_chef','south')
for i in range(-7,8):
    if abs(i) < 7: s.creneau(i,TO+1,3,'south',i); s.creneau(i,TO+1,-11,'north',i)
for z in range(-10,3): s.creneau(-7,TO+1,z,'west',z); s.creneau(7,TO+1,z,'east',z)
for x in (-7,7):
    for z in (-11,3): s.boite(x,TO+1,z,x,TO+3,z,R4); s.p(x,TO+4,z,'legion_plaque'); s.o(x,TO+5,z,'fleche')
s.volee([(-3,7+i,-i) for i in range(5)],'north')
# salle du conseil, en haut
s.anneau(-4,-8,4,0,TO+1,TO+5,S)
for x in (-4,4):
    for z in (-8,0): s.log(x,TO+1,z,x,TO+5,z)
s.log(-3,TO+5,0,3,TO+5,0,'x'); s.log(-3,TO+5,-8,3,TO+5,-8,'x'); s.log(-4,TO+5,-7,-4,TO+5,-1,'z'); s.log(4,TO+5,-7,4,TO+5,-1,'z')
for i in range(9): s.p(-1+i%3,TO+2+i//3,0,'legion_rosace',facing='south',part=i); s.p(1-i%3,TO+2+i//3,-8,'legion_rosace',facing='north',part=i)
s.vide(4,TO+1,-5,4,TO+3,-4); s.BAIES += [(4,y,z) for y in range(TO+1,TO+4) for z in (-5,-4)]
s.o(4,TO+1,-3,'bastingage') if 0 else None
s.anneau(-4,-8,4,0,TO+6,TO+6,BO); s.pavillon(-5,-9,5,1,TO+6,[1,2,2,2])
s.g = ETAGE
s.log(-3,TO+6,-4,3,TO+6,-4,'x')
for z in (-5,-4,-3): s.p(1,TO+1,z,'legion_carte',facing='east',lit=False)
for z in (-5,-3): s.o(0,TO+1,z,'tabouret'); s.o(2,TO+1,z,'tabouret')
s.haut2(1,TO+1,-7,'legion_siege','south'); s.o(3,TO+1,-7,'rayonnage'); s.o(3,TO+2,-7,'rayonnage'); s.o(3,TO+1,-1,'caisse'); s.p(3,TO+2,-1,'legion_codex',facing='north',lit=True)
for z in (-1,-2,-3): s.o(-2,TO+1,z,'bastingage','east',raccord=0)
s.o(1,TO+5,-4,'lanterne_haute'); s.o(-2,TO+5,-4,'lanterne_haute'); s.haut2(-3,TO+2,-7,'legion_banniere_korvath','south'); s.haut2(3,TO+3,-1,'legion_banniere_ysmera','north') if 0 else None
s.pnj(-1,TO+1,-4,'graveur_des_sceaux',90,'graveur.attente')
# étage : le quartier des officiers
for x in (-4,-1,2,5): s.o(x,E1+1,-9,'paillasse','south')            # quatre alcôves fermées par des laizes
for x in (-3,0,3): s.o(x,E1+1,-9,'caisse')
for x in (-2,1,4):
    for z in (-9,-8):
        for y in (1,2): s.o(x,E1+y,z,'laize','east')
s.o(0,E1+2,-9,'gamelle'); s.p(3,E1+2,-9,'legion_registre',facing='south',lit=False)
for x in range(-4,5): s.o(x,E1+1,-6,'tapis','east')
s.haut2(3,E1+1,-3,'legion_siege','west'); s.haut2(-5,E1+2,-1,'legion_banniere_chef','east'); s.o(-1,E1+1,1,'rayonnage','north'); s.o(-1,E1+2,1,'rayonnage','north'); s.o(0,E1+2,1,'rayonnage','north'); s.o(1,E1+2,1,'gamelle')
s.o(3,E1+1,1,'baril'); s.o(4,E1+1,1,'baril'); s.o(3,E1+2,1,'baril'); s.haut2(5,E1+2,-7,'legion_banniere_korvath','west')
s.coffre(-5,E1+1,-8,'east','camp_armee'); s.o(-5,E1+1,-7,'baril'); s.haut2(-5,E1+1,-4,'legion_arsenal','east'); s.haut2(-5,E1+1,-3,'legion_arsenal','east')
s.p(1,E1+1,-3,'legion_carte',facing='south',lit=False); s.p(2,E1+1,-3,'legion_carte',facing='south',lit=False)
for x in (1,2): s.o(x,E1+1,-2,'tabouret'); s.o(x,E1+1,-4,'tabouret')
s.o(0,E1+1,1,'rayonnage','north'); s.o(1,E1+1,1,'rayonnage','north'); s.o(2,E1+1,1,'caisse','north')
for z in (-2,-3,-4): s.o(4,E1+1,z,'bastingage','west',raccord=0)
for x,z in ((3,-6),(-1,-6),(1,0),(-5,0),(-4,-4),(3,-1)): s.o(x,TO-1,z,'lanterne_haute')
# rez-de-chaussée : le magasin
s.g = BAS
for z in (-9,-8,-7): s.o(-5,1,z,'baril')
s.o(-5,2,-9,'baril'); s.o(-4,1,-9,'baril')
for x in (-2,-1,1,2): s.o(x,1,-9,'caisse')
s.o(-1,2,-9,'caisse'); s.o(2,2,-9,'caisse'); s.coffre(4,1,-9,'south','camp_armee')
for z in (-3,-2,0): s.haut2(-5,1,z,'legion_arsenal','east')
s.o(3,1,-8,'baril'); s.haut2(5,1,-7,'legion_arsenal','west'); s.haut2(5,1,-8,'legion_arsenal','west')
for q,n in (((-3,1,-4),'baril'),((-3,2,-4),'baril'),((-3,1,-5),'caisse'),((-4,1,-4),'baril'),((3,1,-4),'caisse'),((3,1,-5),'caisse'),((3,2,-4),'caisse'),((5,1,-5),'baril'),((5,2,-5),'baril'),((5,1,-4),'baril'),((4,1,-5),'caisse'),((-4,1,-7),'caisse'),((-4,2,-7),'gamelle')): s.o(*q,n,'south')
s.p(-3,1,-9,'raw_sanguinite_block'); s.p(-3,2,-9,'raw_sanguinite_block'); s.p(0,1,-9,'sanguinite_block')
for x in (-4,4): s.haut2(x,1,4,'legion_sentinelle','south')
s.haut2(-5,2,-5,'legion_banniere_chef','east'); s.o(2,1,1,'rayonnage','north'); s.p(3,1,1,'legion_carte',facing='north',lit=False); s.o(3,1,0,'tabouret')
for x in (-2,2): s.log(x,1,-4,x,4,-4)
s.log(-5,5,-4,4,5,-4,'x')
for x,z in ((0,-2),(-4,-6),(3,-7),(-3,0),(0,-7),(3,1)): s.o(x,5,z,'lanterne_haute')
# ---------------------------------------------------------------- tentes, à l'ouest
s.g = JARDIN
for i,(x0,z0) in enumerate((x,z) for z in (-8,0,8) for x in (-21,-14)): s.tente(x0,z0,5,garnie=1+i%2)
# le repas
for x in range(-20,-13): s.p(x,1,17,BO+'_dalle',type='top')
for x,f in ((-20,'west'),(-17,'south'),(-14,'east')): s.marche(x,1,17,BO,f,True)      # pieds de la table
for x in (-20,-17,-14): s.p(x,1,17,'charred_fence') if 0 else None
for x in (-20,-18,-16,-14): s.o(x,1,16,'tabouret'); s.o(x,1,18,'tabouret')
for x in (-19,-17,-15): s.o(x,2,17,'gamelle')
s.p(-10,1,16,'legion_brasero',facing='south',lit=True); s.o(-11,1,14,'tabouret'); s.o(-9,1,14,'tabouret'); s.o(-9,1,18,'tabouret') 
s.p(-12,1,18,'fumoir_de_campagne') if 0 else None
s.o(-21,1,14,'baril'); s.o(-20,1,14,'baril') if 0 else None; s.o(-21,1,20,'caisse'); s.o(-20,1,20,'caisse','east'); s.o(-21,2,20,'baril')
# ---------------------------------------------------------------- terrain d'entraînement, à l'est
def enclos(x0,z0,x1,z1,ouvert):
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            if x in (x0,x1) or z in (z0,z1): s.p(x,1,z,'charred_fence') if (x,z) not in ouvert else s.portillon(x,1,z,'east' if x in (x0,x1) else 'south')
enclos(9,-6,22,17,[(9,5),(9,6),(9,7),(15,-6),(16,-6)])
for i,z in enumerate((-3,0,3,6,9)):
    for p in (0,1): s.p(20,1+p,z,'legion_mannequin',facing='west',part=p,tenue='val' if i != 4 else 'paille')
for x in (12,15,18): s.o(x,1,16,'cible','north')
s.o(11,1,-5,'caisse'); s.o(12,1,-5,'caisse','east'); s.o(12,2,-5,'baril'); s.haut2(18,1,-5,'legion_arsenal','south'); s.haut2(19,1,-5,'legion_arsenal','south'); s.haut2(20,1,-5,'legion_arsenal','south')
for z in (-3,3): s.pnj(18,1,z,'legionnaire_de_ligne',-90,'taille',.5)
s.pnj(18,1,0,'legionnaire_de_ligne',-90,'garde')
for x in (12,14):
    for z in (3,5,7): s.pnj(x,1,z,'legionnaire_de_ligne',-90,'garde')
s.pnj(16,1,6,'briseur_ecarlate',90,'garde')
# ---------------------------------------------------------------- forge couverte, au nord-est
s.g = ETAGE
toits.poser(s,[prisme(9,-18,21,-9,5,forme='pignon',axe='x',mat=TU,rive=BO,faite=False)]); s.g = JARDIN
for x in (10,15,20):
    for z in (-17,-10): s.log(x,1,z,x,4,z)
for z in (-17,-10): s.log(11,5,z,14,5,z,'x') if 0 else None
s.boite(11,1,-17,14,3,-17,BO); s.boite(16,1,-17,19,3,-17,BO); s.log(11,4,-17,19,4,-17,'x'); s.log(11,4,-10,19,4,-10,'x')
for x in (10,20): s.log(x,4,-16,x,4,-11,'z')
s.boite(12,1,-16,14,1,-16,R4); s.p(13,2,-16,'feu_legion',facing='south',lit=True); s.p(12,2,-16,R4+'_dalle',type='bottom'); s.p(14,2,-16,R4+'_dalle',type='bottom')
s.p(13,1,-13,'enclume_sanguinite',facing='east',usure=0); s.o(16,1,-14,'bassin'); s.haut2(18,1,-16,'legion_arsenal','south'); s.haut2(19,1,-16,'legion_arsenal','south')
s.o(11,1,-15,'caisse'); s.o(11,2,-15,'caisse','east'); s.o(11,1,-14,'baril'); s.p(19,1,-12,'sanguinite_block'); s.p(19,1,-13,'raw_sanguinite_block'); s.p(18,1,-12,'raw_sanguinite_block')
s.o(13,3,-12,'lanterne_haute') if 0 else None
for x in (12,18): s.p(x,4,-13,'charred_log',axis='z'); s.log(x,4,-16,x,4,-11,'z'); s.o(x,3,-13,'lanterne_haute')
s.pnj(14,1,-12,'briseur_ecarlate',-160,'garde')
# ---------------------------------------------------------------- parc des bêtes, au nord-ouest
enclos(-20,-18,-9,-11,[(-14,-11),(-13,-11),(-12,-11)])
s.pnj(-15,1,-15,'tusker',60,'tusker.repos'); s.o(-10,1,-17,'bassin'); s.o(-11,1,-17,'baril'); s.p(-19,1,-17,'legion_caisse',facing='south'); s.p(-18,1,-17,'legion_caisse',facing='east'); s.p(-19,2,-17,'legion_baril',facing='south')
# route, lanternes sur piquets ; le Titan garde la cour en (6,1,13), l'outil ne sait pas encore l'afficher (couleurs sans texture)
for x,z in ((-3,17),(3,17),(-3,11),(3,11),(-3,6),(3,6),(-7,-12) if 0 else (-8,12),(8,-7),(-23,6),(-8,-9),(8,19),(-23,-9),(23,9),(23,-9)): s.boite(x,1,z,x,2,z,'charred_fence'); s.o(x,3,z,'lanterne')
for x in (-4,4): s.haut2(x,1,18,'legion_sentinelle','south') if 0 else None
s.pnj(-3,1,29,'legionnaire_de_ligne',0,'garde'); s.pnj(3,1,29,'legionnaire_de_ligne',0,'garde'); s.pnj(-17,1,19,'legionnaire_de_ligne',180,'garde') if 0 else None
s.g = ETAGE; s.pnj(-26,5,23,'legionnaire_de_ligne',0,'garde')
# les brasiers de levée (30/12) : la place libre la plus proche
leve_ici(s,-6,1,16,'ligne')
leve_ici(s,8,1,10,'briseur')
leve_ici(s,-13,1,-10,'cavalier')
leve_ici(s,14,1,-8,'mage')
leve_ici(s,-18,1,8,'ligne')
s.barils('camp_armee',10); BAT = s.fini(); PARCELLE = (-31,-27,31,30); DEPART = (0,1,30)
def rue(sol):
    r = random.Random(9); o = {}
    for z in range(25,48):
        for x in range(-4,5):
            c = 1.4*math.sin((z-31)*.25)*(z > 31); d = abs(x-c)
            if d < 1.6 or d < 2.7 and r.random() < .45: o[x,z] = r.choices([PV,'scorched_rock',R4],[6,2,2])[0]
    return o
# sol usé : là où l'on passe vraiment
r = random.Random(12)
def usure(x0,z0,x1,z1,larg,mats=(PV,'scorched_rock',R4),poids=(6,2,2),dens=1.):
    n = int(max(abs(x1-x0),abs(z1-z0)))+1
    for i in range(n+1):
        cx, cz = x0+(x1-x0)*i/n, z0+(z1-z0)*i/n
        for x in range(int(cx-larg)-1,int(cx+larg)+2):
            for z in range(int(cz-larg)-1,int(cz+larg)+2):
                d = math.hypot(x-cx,z-cz)
                if d <= larg-.6 or d <= larg and r.random() < .45*dens:
                    if s.b.get((x,0,z),('',))[0] == 'scarlet_ash' and X0+2 < x < X1-2 and Z0+2 < z < Z1-2: BAT[x,0,z] = (r.choices(mats,poids)[0] if r.random() < dens else 'scarlet_ash', JARDIN)
usure(0,19,0,3,2.1); usure(0,9,-10,14,1.3,('scorched_rock',PV),(3,1),.7); usure(2,6,9,6,1.4,('scorched_rock',PV),(3,1),.75); usure(-8,14,-8,-10,1.2,('scorched_rock',PV),(3,1),.6); usure(8,5,8,-8,1.2,('scorched_rock',PV),(3,1),.6); usure(8,-8,15,-9,1.3,('scorched_rock',PV),(3,1),.7); usure(-8,-9,-13,-11,1.2,('scorched_rock',PV),(3,1),.7); usure(19,-4,19,9,1.1,('scorched_rock',PV),(4,0),.7)
DEDANS = [(-6,0,-10,6,5,1),(-6,E1,-10,6,TO-1,2),(-4,TO,-8,4,TO+5,0)]+[(cx-3,4,cz-3,cx+3,9,cz+3) for cx,cz in (SE,NO)]; OUVERT = [(cx-4,10,cz-4,cx+4,28,cz+4) for cx,cz in (SE,NO)]
TERRASSES = [(-7,TO,-11,7,TO+3,3)]
ringe = lambda c: [(x,y,z) for x,z in disque(*c,5.4,4.4) for y in range(11,16)]
BAIES = s.BAIES+ringe(SE)+ringe(NO)
PIECES = {'magasin': (0,1,-2), 'officiers': (0,E1+1,-6), 'conseil': (2,TO+1,-6), 'terrasse': (5,TO+1,-2)}
BUTS = {'porte': (0,1,24), 'chemin de ronde sud': (-15,5,23), 'chemin de ronde nord': (0,5,-20), 'chemin de ronde est': (24,5,0), 'chemin de ronde ouest': (-24,5,0), 'châtelet': (0,6,24), 'baliste ouest': (-26,5,23), 'baliste est': (26,5,-21), 'tour est': (23,11,24), 'tour ouest': (-23,11,-22),
  'tente': (-18,1,3), 'table': (-17,1,15), 'entraînement': (15,1,2), 'forge': (14,1,-13), 'parc': (-13,1,-14), 'feu': (-10,1,15)}
bruit = lambda x,z: .8*math.sin(x*.21+1)*math.cos(z*.17)
SITES = [dict(nom='Plateau', naturel=lambda p: lambda x,z: bruit(x,z)+3.5*lisse((-z-24)/12)), dict(nom='Pente', naturel=lambda p: lambda x,z: -.16*z-.1*x)]
VUES = [('Entrée',.45,.4,1.25),('Façade',0,.2,1.1),('Est',1.4,.45,1.2),('Arrière',2.7,.4,1.25),('Ouest',-1.2,.45,1.2),('Dessus',0,1.45,1.35)]
