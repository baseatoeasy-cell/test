"""Le port de la Légion : quai de pierre et longue jetée au nord, sur la mer ; cour, magasin et cale couverte ; muraille en arc et porte au sud."""
from legion.style import *
from legion.pieces import *
from legion.navire import navire
TITRE, SOUS, METIER = 'Le port', 'Légion écarlate', None
FICHE = fiche("Une trentaine de soldats et de marins, deux Briseurs, deux Vigies. Le maître du port tient les comptes à l’étage du magasin.",
  "la place vide, de l’autre côté de la jetée. Un navire en est parti vers le large il y a longtemps. On garde ses amarres prêtes et sa lanterne allumée.",
  "le maître du port a remis de l’huile dans la lanterne, comme tous les soirs. Personne ne le lui a demandé.",
  "Les navires sur la mer rouge sont déjà dans les Chroniques. À ajouter : le port d’où ils partent, et ce qu’ils cherchent au large. Un des navires n’est pas revenu ; on ne dit pas pourquoi.")
s = Fort(63); S = s.pierre; EAU = -2; CX, CZ, RI, RE = 0, -4, 32, 35; INVISIBLES = {}
r2 = lambda x,z: math.hypot(x-CX,z-CZ)
porte = lambda x,z: abs(x) <= 6 and z >= 25
# ---------------------------------------------------------------- la cour et le quai
s.g = BAS
for x in range(-35,36):
    for z in range(-5,32):
        d = r2(x,z)
        if d > RE or porte(x,z): continue
        if z >= -3 or d <= RE and z >= -5: s.p(x,0,z,s.R.choice([PV,PV,R4]) if z < 2 else s.R.choices(['scarlet_ash',PV,'scorched_rock'],[6,2.2,1.5])[0])
for x in range(-35,36):                                         # parement du quai, dans l'eau
    for z in (-5,-4): s.boite(x,-10,z,x,-1,z,S)
    s.p(x,0,-5,R4)
    if x%6 == 0 and abs(x) > 5: s.contrefort(x,-6,'south',-10,0) if 0 else s.boite(x,-10,-6,x,-1,-6,R4)
for x in range(-34,35,6):
    if abs(x) > 5 and not 6 <= x <= 16: s.o(x,1,-5,'amarre','north')
# ---------------------------------------------------------------- la jetée, et son feu
for x in range(-3,4):
    for z in range(-46,-5):
        s.p(x,0,z,PV if abs(x) < 3 else R4); s.boite(x,-10,z,x,-1,z,S if abs(x) == 3 or z == -46 else 'scorched_rock')
for z in range(-44,-6,6):
    for x,f in ((-4,'east'),(4,'west')): s.boite(x,-10,z,x,-1,z,R4)
    s.o(3,1,z,'amarre','east'); s.o(-3,1,z,'amarre','west')
for z in range(-41,-8,12): s.boite(-3,1,z,-3,2,z,'charred_fence'); s.o(-3,3,z,'lanterne')
s.boite(-2,1,-46,2,1,-43,R4); s.boite(-1,2,-45,1,5,-44,S); s.p(0,6,-45,'legion_plaque'); s.boite(-2,6,-46,2,6,-43,R4+'_dalle',type='bottom'); s.boite(-1,6,-45,1,6,-44,R4); s.p(0,7,-45,'legion_plaque'); s.p(0,8,-45,'legion_fanal',facing='north',lit=True); s.p(-1,7,-44,'legion_fleche',facing='south'); s.p(1,7,-44,'legion_fleche',facing='south')
s.haut2(0,3,-43,'legion_banniere_chef','south')
# ---------------------------------------------------------------- le navire, à l'est de la jetée
nx, nz = 10, -8
N = navire(s,nx,nz); s.g = BAS
gz = nz-13                                                     # la passerelle, à la hauteur du grand pont
w = [x for x in range(nx-5,nx) if s.b.get((x,3,gz),('',))[0] == 'legion_frise'][0]
for z in (gz,gz+1):
    s.b.pop((w,3,z)); s.b.pop((w,4,z)); s.marche(3,1,z,BO,'east'); s.b.pop((3,1,z),None); s.marche(2,1,z,BO,'east'); s.p(3,1,z,BO); s.marche(3,2,z,BO,'east')
    for x in range(4,w): s.p(x,2,z,BO)
for x in range(3,w): s.p(x,3 if x > 3 else 3,gz-1,'charred_fence') if 0 else None
# l'autre côté : la place vide
s.g = JARDIN
for z in (-20,-19): s.p(-3,1,z,BO+'_dalle',type='bottom'); s.p(-2,1,z,BO+'_dalle',type='bottom')
s.boite(-3,1,-23,-3,3,-23,'charred_log',axis='y'); s.p(-3,4,-23,'legion_fanal',facing='west',lit=True); s.o(-2,1,-23,'treuil','west',lit=False) if 0 else None; s.o(-2,1,-25,'baril'); s.o(-2,1,-26,'caisse'); s.o(-2,1,-24,'caisse','east')
s.pnj(-1,1,-22,'vigie_des_cretes',-90,'garde')
# ---------------------------------------------------------------- pontons bas et barques, au nord-ouest
s.g = BAS
for z in range(-24,-5):
    for x in (-12,-11): s.p(x,-1,z,BO+'_dalle',type='bottom')
    if z%5 == 0:
        for x in (-13,-10): s.log(x,-10,z,x,0,z)
for x in (-12,-11): s.p(x,0,-5,'air'); s.marche(x,-1,-5,BO,'south'); s.marche(x,0,-4,BO,'south')
for x in range(-17,-12): s.p(x,-1,-17,BO+'_dalle',type='bottom'); s.p(x,-1,-16,BO+'_dalle',type='bottom')
s.o(-10,1,-20,'lanterne'); s.o(-10,1,-10,'lanterne')
def barque(x,z,f):
    """cinq blocs sur trois, coque de marches renversées, posée sur l'eau"""
    for k in range(-2,3):
        for a in (-1,0,1):
            X,Zz = (x+a,z+k) if f == 'z' else (x+k,z+a)
            if abs(k) == 2 and a: continue
            if a == 0 and abs(k) < 2: s.p(X,EAU,Zz,BO); s.p(X,-1,Zz,BO+'_dalle',type='bottom') if k == 0 else None
            else: q = vers(X-x,Zz-z) if abs(k) == 2 or a == 0 else (('east' if a > 0 else 'west') if f == 'z' else ('south' if a > 0 else 'north')); s.marche(X,-1,Zz,BO,OPP[q],True) if 0 else s.p(X,-1,Zz,BO+'_dalle',type='bottom'); s.p(X,EAU,Zz,BO)
barque(-15,-21,'z'); barque(-8,-14,'z'); barque(-15,-13,'x')
s.o(-15,-1,-22,'baril') if 0 else None
# ---------------------------------------------------------------- la cale couverte, à l'ouest : une coque en chantier
hx0,hx1,hz0,hz1 = -33,-19,-18,-4; AV = copie(s)
for x in range(hx0,hx1+1):
    for z in range(hz0,hz1+1):
        s.boite(x,-10,z,x,-1,z,S if x in (hx0,hx1) or z == hz0 else 'scorched_rock'); s.p(x,0,z,PV)
s.g = ETAGE
for x in (hx0,hx1):
    for z in (hz0,-13,-9,hz1): s.log(x,1,z,x,7,z)
    s.log(x,7,hz0,x,7,hz1,'z')
for z in (hz0,hz1): s.log(hx0+1,7,z,hx1-1,7,z,'x')
s.boite(hx0,1,-12,hx0,4,-5,BO); s.boite(hx0,1,-17,hx0,4,-14,BO); s.log(hx0,1,-13,hx0,7,-13); s.log(hx0,1,-9,hx0,7,-9)
for z in (-11,-7,-15): s.o(hx0,3,z,'barreaux','west',raccord=0); s.BAIES.append((hx0,3,z))
for z in (-13,-9): s.log(hx0+1,7,z,hx1-1,7,z,'x')
toits.poser(s,[prisme(hx0-1,hz0-1,hx1+1,hz1+1,7,[2,1,1,1,1,1,1],forme='pignon',axe='z',mat=TU,rive=BO,faite=False)])
toits.pignons(s,{(x,z): BO for x in range(hx0+1,hx1) for z in (hz1,)},ETAGE)
s.g = BAS; c = (hx0+hx1)//2
for z in (-16,-12,-8): s.boite(c-1,1,z,c+1,1,z,'charred_log',axis='x')
s.log(c,2,-17,c,2,-7,'z')
for z in range(-16,-7):                                        # membrures, et bordé posé seulement vers l'arrière
    for a in (-1,1):
        if z%2 == 0: s.log(min(c+a,c+2*a),2,z,max(c+a,c+2*a),2,z,'x'); s.log(c+2*a,3,z,c+2*a,5 if z > -14 else 4,z)
        if z > -13: s.p(c+a,2,z,BO) if z%2 else None; s.p(c+2*a,3,z,BO) if z%2 else None
        if z > -11: s.p(c+2*a,4,z,BO) if z%2 else None
for z in range(-9,-7): s.p(c,3,z,BO)
s.boite(-32,1,-6,-32,2,-5,BO); s.o(-32,3,-6,'caisse','east') if 0 else None; s.boite(-32,1,-16,-32,1,-14,'charred_planks'); s.boite(-32,2,-16,-32,2,-15,BO+'_dalle',type='bottom'); s.haut2(-32,1,-11,'legion_arsenal','east'); s.haut2(-32,1,-10,'legion_arsenal','east'); s.o(-32,1,-8,'baril'); s.o(-32,1,-7,'caisse','east')
s.tonneau(-20,1,-15,'port'); s.o(-20,1,-14,'baril'); s.p(-21,1,-6,'legion_brasero',facing='west',lit=True); s.coffre(-32,1,-17,'east','port') if 0 else s.coffre(-20,1,-11,'west','port'); s.o(-24,6,-9,'lanterne_haute'); s.o(-28,6,-13,'lanterne_haute'); s.o(-28,6,-9,'lanterne_haute') if 0 else None
s.pnj(-23,1,-10,'legionnaire_de_ligne',90,'taille',.4); s.o(-32,3,-5,'lanterne')
for x,z in ((-30,-17),(-22,-17),(-30,-10)): s.boite(x,1,z,x,2,z,'charred_fence'); s.o(x,3,z,'lanterne')
deplace(s,AV,0,-6); hz0 -= 6; hz1 -= 6; s.g = BAS
for x in range(-28,-18):                                       # la chaussée du quai à la cale
    for z in range(-9,-5): s.boite(x,-10,z,x,-1,z,S if x in (-28,-19) else 'scorched_rock'); s.p(x,0,z,s.R.choice([PV,PV,R4]))
# ---------------------------------------------------------------- le magasin et le bureau du maître du port, à l'est
mx0,mx1,mz0,mz1 = 9,26,3,13; E1 = 6
s.fondation(mx0-1,mz0-1,mx1+1,mz1+1); s.anneau(mx0,mz0,mx1,mz1,1,5,S); s.boite(mx0,E1,mz0,mx1,E1,mz1,BO); s.anneau(mx0,mz0,mx1,mz1,E1,E1,'legion_frise')
s.vide(mx0+1,1,mz0+1,mx1-1,5,mz1-1)
for x in (mx0,mx0+6,mx0+11,mx1):
    for z,f in ((mz0-1,'north'),(mz1+1,'south')): s.contrefort(x,z,OPP[f],1,4)
s.vide(mx0+3,1,mz0,mx0+4,3,mz0); s.vide(mx0,1,8,mx0,3,9); s.BAIES += [(mx0+3,y,mz0) for y in (1,2,3)]+[(mx0+4,y,mz0) for y in (1,2,3)]+[(mx0,y,z) for y in (1,2,3) for z in (8,9)]
for x in (mx0+9,mx0+13): s.archere(x,3,mz0,'north'); s.archere(x,3,mz1,'south')
s.archere(mx1,3,6,'east'); s.archere(mx1,3,10,'east')
s.g = ETAGE; s.anneau(mx0,mz0,mx1,mz1,E1+1,E1+4,BO); s.vide(mx0+1,E1+1,mz0+1,mx1-1,E1+4,mz1-1)
for x in (mx0,mx0+6,mx0+11,mx1):
    for z in (mz0,mz1): s.log(x,E1+1,z,x,E1+4,z)
for z in (mz0,8,mz1):
    for x in (mx0,mx1): s.log(x,E1+1,z,x,E1+4,z)
s.log(mx0+1,E1+4,mz0,mx1-1,E1+4,mz0,'x'); s.log(mx0+1,E1+4,mz1,mx1-1,E1+4,mz1,'x')
for x in (mx0+3,mx0+8,mx0+14): 
    for z,f in ((mz0,'north'),(mz1,'south')): s.o(x,E1+2,z,'barreaux',f,raccord=0); s.BAIES.append((x,E1+2,z))
for x,f in ((mx0,'west'),(mx1,'east')):
    for z in (5,10): s.o(x,E1+2,z,'barreaux',f,raccord=0); s.BAIES.append((x,E1+2,z))
toits.poser(s,[prisme(mx0-1,mz0-1,mx1+1,mz1+1,E1+5,[1,2,1,1,1],forme='pignon',axe='x',mat=TU,rive=BO,faite=False)]); toits.pignons(s,{(x,z): BO for x in (mx0,mx1) for z in range(mz0,mz1+1)},ETAGE)
s.g = ETAGE
for x in (mx0+4,mx0+9,mx0+13): s.log(x,E1+5,mz0+1,x,E1+5,mz1-1,'z')
s.volee([(mx1-2-i,1+i,mz1-1) for i in range(6)],'west'); s.vide(mx1-6,E1,mz1-1,mx1-3,E1,mz1-1)
for x in range(mx1-6,mx1-1): s.o(x,E1+1,mz1-2,'bastingage','south',raccord=0)
s.haut2(mx0+2,3,mz0-1,'legion_banniere_chef','north'); s.haut2(mx0+5,3,mz0-1,'legion_banniere_chef','north'); s.o(mx0+2,5,mz0-1,'lanterne_haute') if 0 else None
# en bas : la marchandise, et ce qui a été pris au Croissant
s.g = BAS
for x,z,h in ((11,12,2),(12,12,1),(13,12,2),(14,12,1),(11,11,1),(17,4,2),(18,4,2),(19,4,1),(24,4,2),(25,4,1),(25,5,2),(25,6,1),(16,8,1),(17,8,2),(17,9,1)):
    for j in range(h): s.o(x,1+j,z,s.R.choice(['caisse','baril','caisse']),s.R.choice(['south','east']))
s.coffre(21,1,4,'south','port'); s.tonneau(20,1,4,'port'); s.tonneau(22,1,4,'port'); s.tonneau(15,1,12,'port'); s.tonneau(10,1,12,'port')
s.c(22,1,8,'fardeaux','west'); s.c(22,1,9,'fardeaux','south'); s.c(23,1,8,'voiles','west'); s.p(20,1,8,'crescent_log',axis='x'); s.p(21,1,8,'crescent_log',axis='x'); s.p(20,1,9,'crescent_log',axis='x')
for x,z in ((13,8),(19,6),(23,10),(13,5),(18,11)): s.o(x,5,z,'lanterne_haute')
for x in (mx0+6,mx0+11): s.log(x,1,8,x,5,8)
# en haut : le bureau, le dortoir des marins
s.g = ETAGE; y = E1+1
s.boite(mx0+7,y,mz0+1,mx0+7,y+3,mz1-1,BO); s.vide(mx0+7,y,8,mx0+7,y+2,8); s.p(mx0+7,y,8,'charred_door',facing='east',half='lower',hinge='left',open=False,powered=False); s.p(mx0+7,y+1,8,'charred_door',facing='east',half='upper',hinge='left',open=False,powered=False); s.p(mx0+7,y+2,8,BO)
s.p(12,y,7,'legion_carte',facing='south',lit=True); s.p(13,y,7,'legion_carte',facing='south',lit=False); s.haut2(12,y,5,'legion_siege','south'); s.p(10,y,9,'legion_registre',facing='east',lit=True) if 0 else s.p(10,y,9,'legion_codex',facing='east',lit=True); s.o(12,y,9,'tabouret'); s.o(13,y,9,'tabouret')
for z in (4,5): s.o(10,y,z,'rayonnage','east'); s.o(10,y+1,z,'rayonnage','east')
s.o(15,y,4,'rayonnage','south'); s.o(15,y+1,4,'rayonnage','south'); s.coffre(15,y,12,'north','port'); s.o(14,y,12,'caisse'); s.o(10,y,12,'paillasse','north'); s.haut2(10,y,7,'legion_longue_vue','west') if 0 else None; s.haut2(13,y+1,12,'legion_banniere_chef','north')
for x in range(18,26,2): s.o(x,y,4,'paillasse','south')
for x in (19,21,23): s.o(x,y,4,'caisse')
for x in (18,20): s.o(x,y,10,'tabouret')
s.p(19,y,10,BO+'_dalle',type='top'); s.o(19,y+1,10,'gamelle'); s.haut2(17,y,12,'legion_arsenal','north'); s.haut2(18,y,12,'legion_arsenal','north'); s.o(25,y,6,'baril'); s.o(25,y,7,'baril'); s.o(17,y,4,'caisse')
for x,z in ((13,8),(22,8),(18,8)): s.o(x,E1+4,z,'lanterne_haute')
for x in (13,22,18): s.log(x,E1+5,8,x,E1+5,8,'z')
# ---------------------------------------------------------------- grues du quai
grue(s,20,-2,'north',8,9,2,'legion_caisse[facing=south]',queue=4); grue(s,-8,1,'north',7,10,1,'legion_poudre')
# ---------------------------------------------------------------- la cour : tentes, marchandises, feu
s.g = JARDIN
s.tente(-26,4,6,garnie=1); s.tente(-18,4,6,garnie=2); s.tente(-20,13,5,garnie=2); s.tente(-13,13,5,garnie=1); s.g = JARDIN
s.p(-10,1,11,'legion_brasero',facing='south',lit=True)
for x,z in ((-11,11),(-10,10),(-10,12),(-9,11)): s.o(x,1,z,'tabouret')
for x,z,h in ((-4,-1,2),(-5,-1,1),(-4,0,1),(-15,0,2),(-16,0,1),(-16,1,1),(26,-2,2),(27,-2,1),(27,-1,2),(5,15,1),(6,15,2),(-6,17,1),(30,3,1),(30,4,2)):
    for j in range(h): s.o(x,1+j,z,s.R.choice(['caisse','baril']),s.R.choice(['south','east']))
s.p(4,1,8,'legion_bassin',facing='south'); s.haut2(-28,1,1,'legion_arsenal','south'); s.haut2(-27,1,1,'legion_arsenal','south'); s.tonneau(28,1,-2,'port'); s.p(28,1,-1,'legion_caisse',facing='west'); s.p(29,1,-1,'raw_sanguinite_block'); s.p(28,2,-1,'raw_sanguinite_block')
s.tente(13,17,5,garnie=1); s.g = JARDIN; s.o(20,1,17,'baliste','south'); s.o(22,1,17,'caisse')
for x,z in ((-5,3),(5,3),(-5,13),(5,12),(-5,21),(5,21),(-30,-1),(16,-2),(28,8),(-21,21),(13,23)): s.boite(x,1,z,x,2,z,'charred_fence'); s.o(x,3,z,'lanterne')
# ---------------------------------------------------------------- muraille en arc, tours, porte
s.g = BAS; TOURS = [(-33,-1),(-24,20),(24,20),(33,-1)]; pres = lambda x,z,r=4.4: any(math.hypot(x-a,z-b) <= r for a,b in TOURS)
for x in range(-36,37):
    for z in range(-1,33):
        d = r2(x,z)
        if not RI <= d <= RE+.4 or porte(x,z) or pres(x,z): continue
        s.boite(x,-7,z,x,-1,z,'scorched_rock'); s.p(x,0,z,PV); s.boite(x,1,z,x,3,z,S)
        if d > RE-.6:
            s.p(x,4,z,'legion_frise'); s.p(x,5,z,S())
            if (x+z)%2 == 0: s.p(x,6,z,R4); s.o(x,7,z,'merlon',vers(x-CX,z-CZ))
        else: s.p(x,4,z,PV)
for t in range(12,170,11):                                     # contreforts
    x,z = round((RE+1)*math.cos(math.radians(t))),round((RE+1)*math.sin(math.radians(t)))+CZ
    if not pres(x,z,6.6) and abs(x) > 9: f = OPP[vers(x-CX,z-CZ)]; s.boite(x,-7,z,x,-1,z,'scorched_rock'); s.p(x,0,z,PV); s.contrefort(x,z,f,1,4)
chatelet(s,5,'port',INVISIBLES); s.g = BAS
for k in (-1,1):                                               # montées au chemin de ronde, de chaque côté de la porte
    s.boite(min(7*k,10*k),1,24,max(7*k,10*k),3,28,S); s.boite(min(7*k,10*k),4,24,max(7*k,10*k),4,28,PV)
    s.volee([(k*(14-i),1+i,z) for z in (24,25) for i in range(4)],'east' if k < 0 else 'west')
    for x in range(7,11): s.o(k*x,5,24,'bastingage','north',raccord=0) if x > 7 else s.o(k*x,5,24,'bastingage','north',raccord=0)
G = [tour_ronde(s,-33,-1,2,[(-33,4,3),(-32,4,3)],y0=4,sens=(1,-1)), tour_ronde(s,-24,20,1,[(-26,4,17),(-21,4,22)],y0=4,sens=(1,-1)), tour_ronde(s,24,20,1,[(26,4,17),(21,4,22)],y0=4,sens=(-1,-1)), tour_ronde(s,33,-1,2,[(33,4,3),(32,4,3)],y0=4,sens=(-1,-1))]
for (a,b),h in zip(TOURS,G): s.g = ETAGE; s.pnj(a,h+1,b-1,'vigie_des_cretes',180 if b < 5 else 0,'Veille' if 0 else 'garde')
s.haut2(-33,17,-3,'legion_longue_vue','north'); s.haut2(33,17,-3,'legion_longue_vue','north'); s.o(-24,11,23,'baliste','south'); s.o(24,11,23,'baliste','south')
for a,b,y in ((-33,-1,5),(33,-1,5),(-33,-1,11),(33,-1,11),(-24,20,5),(24,20,5)):
    g = (1 if a < 0 else -1)*(1 if y == 5 else -1); s.o(a-2*g,y,b,'baril'); s.o(a-2*g,y,b-1,'caisse') if y == 5 else None; s.haut2(a-2*g,y,b+1,'legion_arsenal','east' if g > 0 else 'west')
# ---------------------------------------------------------------- habitants
s.g = JARDIN
s.pnj(-3,1,34,'legionnaire_de_ligne',0,'garde'); s.pnj(3,1,34,'legionnaire_de_ligne',0,'garde'); s.pnj(6,1,-2,'briseur_ecarlate',-30,'garde'); s.pnj(-7,1,-3,'legionnaire_de_ligne',60,'marche',.3); s.pnj(1,1,-13,'legionnaire_de_ligne',180,'marche',.6); s.pnj(-10,1,9,'legionnaire_de_ligne',-60,'garde'); s.pnj(-8,1,20,'tusker',150,'tusker.repos')
s.pnj(nx+1,7,nz-4,'briseur_ecarlate',160,'garde'); s.pnj(nx-1,3,nz-10,'legionnaire_de_ligne',40,'marche',.2); s.pnj(nx+2,3,nz-22,'legionnaire_de_ligne',-120,'garde'); s.pnj(12,E1+1,6,'aiguilleur_des_marches' if 0 else 'legionnaire_de_ligne',0,'garde') if 0 else None
# les brasiers de levée (30/12) : la place libre la plus proche
leve_ici(s,6,1,20,'ligne')
leve_ici(s,-8,1,6,'ligne')
leve_ici(s,26,1,2,'briseur')
leve_ici(s,0,1,-10,'mage')
BAT = s.fini(); PARCELLE = (-39,-47,39,36); DEPART = (0,1,36)
def rue(sol):
    r = random.Random(4); o = {}
    for z in range(33,56):
        for x in range(-6,7):
            d = abs(x-1.4*math.sin((z-36)*.2)*(z > 36))
            if d < 2 or d < 3.2 and r.random() < .5: o[x,z] = r.choices([PV,'scorched_rock'],[3,1])[0]
    return o
DEDANS = [(mx0,0,mz0,mx1,E1,mz1),(mx0,E1,mz0,mx1,E1+5,mz1)]; OUVERT = s.VENT+[(hx0,0,hz0,hx1,8,hz1)]+[(nx-4,2,nz-8,nx+4,6,nz)]
TERRASSES = [(-36,4,-6,36,9,33),(nx-5,-3,nz-34,nx+5,9,nz)]+s.VOL
BAIES = s.BAIES
PIECES = {'magasin': (16,1,10), 'dortoir': (21,E1+1,8), 'bureau': (12,E1+1,9)}
BUTS = {'quai': (0,1,-3), 'jetée': (0,1,-40), 'pont': (nx+1,3,nz-13), 'cabine': (nx+1,3,nz-6), 'dunette': (nx+1,7,nz-6), 'entrepont': (nx,-2,nz-15), 'gaillard': (nx-1,5,nz-29), 'ponton': (-12,0,-20), 'cale': (-22,1,-14), 'chemin de ronde': (-16,5,25), 'chemin de ronde est': (16,5,25), 'porte': (0,6,27), 'tour nord-ouest': (-33,17,1), 'tour nord-est': (33,17,1), 'tour sud-ouest': (-23,11,20), 'tour sud-est': (23,11,20), 'tente': (-23,1,6)}
def fond(x,z):
    """la côte : la terre au sud, la mer devant et sur les côtés du quai"""
    b = -6+2.2*math.sin(x*.11+1)+(max(0,abs(x)-38)*.12)
    return round(max(-10,min(0,(z-b)*.7-1))) if z < b+3 and not (abs(x) <= 36 and z >= -5) else None
SITES = [dict(nom='Côte écarlate', naturel=lambda p: lambda x,z: .9*math.sin(x*.13+1)*math.cos(z*.12)*(z > 6), eau=-2, lit=fond)]
VUES = [('Entrée',.4,.5,1.2),('De la mer',2.8,.35,1.2),('Est',1.4,.4,1.2),('Ouest',-1.3,.4,1.2),('Quai',3.6,.3,1.),('Dessus',0,1.45,1.35)]
