"""Le Fuseau d'Ysmera : une tour ronde immense, fine à la taille, évasée en haut, tendue de fils rouges. L'arène est au sommet, à ciel ouvert, entre huit griffes. Entrée au sud."""
from legion.style import *
from legion.pieces import *
TITRE, SOUS, METIER = 'Le Fuseau d’Ysmera', 'Ysmera, la Tisseuse de Sang', None
FICHE = fiche("Ysmera, tout en haut, endormie sous la toile. Il faut monter jusqu’à elle : à chaque étage, des brasiers lèvent ses mages et leurs gardes, et des fils tendus en travers donnent l’alerte.",
  "le grand métier, sous l’arène. Elle y tisse l’étendard de la victoire. Il en est toujours au même rang.",
  "les fils défaits de cette nuit sont encore au pied du métier, bien roulés. Elle tisse le jour et défait la nuit, pour que la victoire ne soit jamais en retard.",
  "Les Chroniques disent qu’elle dort dans un cocon de sang : voici où. À ajouter si tu valides : l’étendard qu’elle défait chaque nuit, parce que la guerre s’enlise et que personne n’ose le dire.")
s = Fort(29); d_ = lambda x,z: math.hypot(x,z)
E1,E2,E3,AR = 14,28,42,58
def ray(y):
    """rayon dehors : large au pied, fin à la taille, évasé en haut"""
    if y <= 0: return 22
    if y < 18: return 22-6.6*(y/18)**.7
    if y < 34: return 15.4
    if y < 42: return 15.4+(y-34)*.8
    if y < 49: return 21.8+(y-42)*.16
    return 22.9+(y-49)*.45
EP = 1.4                                                        # épaisseur du mur
SOLS_ = {0:PV,E1:BO,E2:BO,E3:BO,AR:PV}; NIV = (0,E1,E2,E3)
for y in range(-7,AR+1):
    r = ray(y); s.g = BAS if y <= E1 else ETAGE
    for x in range(-28,29):
        for z in range(-28,29):
            d = d_(x,z)
            if d > r: continue
            if y < 0: s.p(x,y,z,'scorched_rock')
            elif d > r-EP: s.p(x,y,z,'legion_frise' if y in (E1,E2,E3,AR) or y == 21 else s.pierre(x,y,z))
            elif y in SOLS_: s.p(x,y,z,SOLS_[y])
            elif y >= AR-2: s.p(x,y,z,'scorched_rock')
BOISE = lambda y: ('charred_log',dict(axis='y'))
NERV = [a for a in range(0,360,30)]
for a in NERV:                                                  # douze nervures de pierre sombre, du pied au sommet
    P = [(round((ray(y)+.8)*math.cos(math.radians(a))),y,round((ray(y)+.8)*math.sin(math.radians(a)))) for y in range(0,AR+1)]
    s.boite(P[0][0],-7,P[0][2],P[0][0],-1,P[0][2],'scorched_rock'); membre(s,P,BOISE,garde=lambda q: abs(q[0]) <= 7 and q[2] > 0 and q[1] < 15)
for x,z in disque(0,0,24.4,22):                                 # empattement
    if (x,1,z) in s.b or (abs(x) <= 7 and z > 0): continue
    H = 3 if d_(x,z) < 23.2 else 1; s.boite(x,-7,z,x,0,z,R4); s.boite(x,1,z,x,H,z,R4); s.marche(x,H+1,z,R4,OPP[vers(x,z)])
# ---------------------------------------------------------------- l'entrée : un porche profond, deux contreforts à feu
s.g = BAS
s.boite(-7,-7,17,7,-1,30,'scorched_rock'); s.boite(-7,0,18,7,0,30,PV); s.boite(-7,1,20,7,12,29,s.pierre); s.vide(-2,1,18,2,8,29); s.boite(-2,9,20,2,9,29,R4)
for x in (-2,2): s.marche(x,8,29,R4,'west' if x < 0 else 'east',True); s.marche(x,8,21,R4,'west' if x < 0 else 'east',True)
s.boite(-7,12,20,7,12,29,'legion_frise')
for x in range(-7,8): s.creneau(x,13,29,'south',x)
for z in range(21,29): s.creneau(-7,13,z,'west',z); s.creneau(7,13,z,'east',z)
rosace(s,0,9,30,'south') if 0 else None
for p in range(9): s.p(-1+p%3,9+p//3,29,'legion_rosace',facing='south',part=p)
for x in (-7,7): fut(s,x,30,1,8); s.p(x,9,30,'legion_plaque'); s.p(x,10,30,'legion_brasero',facing='south',lit=True)
for x in (-5,5): s.haut2(x,4,30,'legion_banniere_ysmera','south'); s.haut2(x,8,30,'legion_banniere_ysmera','south')
s.BAIES += [(x,y,29) for x in range(-2,3) for y in range(1,9)]
for z in (22,27): s.o(0,8,z,'lanterne_haute')
corde(s,(-2,2,24),(2,2,24)); corde(s,(-2,5,26),(2,5,26)); corde(s,(-2,3,20),(2,7,20))
# ---------------------------------------------------------------- escaliers
def monte(F,n,X,z0,pas): monte2(s,X,z0,n,F,pas)
monte(0,14,(9,10),7,-1); s.g = ETAGE; monte(E1,14,(-10,-9),-7,1); monte(E2,14,(9,10),7,-1); monte(E3,16,(16,17),8,-1)
# ---------------------------------------------------------------- fenêtres hautes
for F in NIV:
    for x,z,f in ((0,1,'south'),(0,-1,'north'),(1,0,'east'),(-1,0,'west')):
        if F == 0 and z == 1: continue
        for w in (-1,1) if F in (0,E3) else (0,):
            for y in range(F+4,F+8):
                r = ray(y); K = [k for k in range(int(r)+3,3,-1) if r-EP < d_(x*k+(w*3 if z else 0),z*k+(w*3 if x else 0)) <= r]
                for j,k in enumerate(K):
                    q = (x*k+(w*3 if z else 0),y,z*k+(w*3 if x else 0)); s.o(*q,'barreaux',f,raccord=0) if j == 0 else s.p(*q,'air'); s.BAIES.append(q)
# ---------------------------------------------------------------- l'arène
RA = ray(AR)-EP
for x in range(-29,30):
    for z in range(-29,30):
        d = d_(x,z)
        if RA < d <= ray(AR):
            s.p(x,AR+1,z,R4); s.p(x,AR+2,z,R4) if (x+z)%2 else s.p(x,AR+2,z,R4+'_dalle',type='bottom')
            if (x+z)%2: s.o(x,AR+3,z,'fleche')
        elif d <= RA and s.b.get((x,AR,z),('',))[0] == PV:
            t = math.degrees(math.atan2(z,x))%45; e = min(t,45-t)*d*math.pi/180
            s.p(x,AR,z,'legion_soie' if 7.6 <= d < 8.6 or 18.4 <= d < 19.4 or (8 < d < 19 and e < .5) else R4 if d > RA-1.1 or 12.6 < d < 13.4 else PV)
s.p(0,AR,0,'veille_d_ysmera',facing='south',lit=True); s.pnj(0,AR+1,0,'ysmera',0,'ysmera.veille',1.)
G = {}
for a in range(0,360,45):                                       # huit griffes qui montent et se referment
    ca,sa = math.cos(math.radians(a)),math.sin(math.radians(a)); H = 42
    for h in range(0,H+1):
        r = 25.8+4.6*math.sin(math.pi*min(1,h/28))-(max(0,h-18)**1.5)*.155; G[a,h] = (round(r*ca),AR+h,round(r*sa))
    for e,m in ((0,H),(1,30),(2,16)):
        for u,w in ((0,0),(1,0),(0,1)) if e < 2 else ((0,0),):
            i = (e+u if ca > .4 else -e-u if ca < -.4 else 0); j = (e+w if sa > .4 else -e-w if sa < -.4 else 0)
            membre(s,[(G[a,h][0]+i,G[a,h][1],G[a,h][2]+j) for h in range(0,min(H,m+(H-m)*(1 if not (u or w) else .6))+1 if 0 else m-(6 if u or w else 0)+1)],lambda y: BOISE(y) if y < AR+24 else (R4,{}))
    x,y,z = G[a,H]; s.o(x,y+1,z,'fleche')
def rayons(h):
    """fils de griffe en griffe, en passant par le centre"""
    for a in range(0,180,45):
        A,B = G[a,h],G[a+180,h]; m = min(max(abs(A[0]),abs(A[2])),max(abs(B[0]),abs(B[2]))); ca,sa = [(1,0),(1,1),(0,1),(-1,1)][a//45]
        corde(s,(ca*m,A[1],sa*m),(-ca*m,A[1],-sa*m))
for h in (24,30,36): rayons(h)
for h,k in ((24,16),(24,11),(24,6),(30,12),(30,7),(36,8)):      # tours de toile
    y = AR+h; corde(s,(k,y,-k+1),(k,y,k-1)); corde(s,(-k,y,-k+1),(-k,y,k-1)); corde(s,(-k+1,y,k),(k-1,y,k)); corde(s,(-k+1,y,-k),(k-1,y,-k))
for x,z,l in ((11,0,8),(-11,0,5),(0,11,6),(0,-11,9),(6,6,4),(-6,-6,8),(11,11,6),(-11,11,10),(6,-6,3),(-6,6,5),(16,0,9),(-16,0,12),(0,16,7),(0,-16,10),(16,16,5),(-16,-16,9),(16,-16,12),(-11,-11,4)):
    corde(s,(x,AR+23,z),(x,AR+23-l,z)); s.boite(x,AR+21-l,z,x,AR+22-l,z,'legion_soie')
for a in (22,67,112,157,202,247,292,337):                       # au bord : bobines pour s'abriter, brasiers de mages
    x,z = round(20.5*math.cos(math.radians(a))),round(20.5*math.sin(math.radians(a)))
    if a%2: bobine(s,x,AR+1,z,3)
    elif (x,AR,z) in s.b: levee(s,x,AR+1,z,'mage')
# ---------------------------------------------------------------- les câbles du dehors
s.g = JARDIN
for dx,dz in ((1,0),(-1,0),(0,-1)):
    for t in (-6,-2,2,6):
        y0 = 34+abs(t); r = next(k for k in range(34,5,-1) if (dx*k+(t if dz else 0),y0,dz*k+(t if dx else 0)) in s.b)+1
        a = (dx*r+(t if dz else 0),y0,dz*r+(t if dx else 0)); n = y0-4; b = (a[0]+dx*n,4,a[2]+dz*n)
        s.boite(b[0]-1,-3,b[2]-1,b[0]+1,2,b[2]+1,R4); s.p(b[0],3,b[2],'legion_plaque'); corde(s,a,b)
        for i,j in ((-1,-1),(-1,1),(1,-1),(1,1)): s.o(b[0]+i,3,b[2]+j,'fleche')
for y0 in (9,17,25,33):                                          # feux et bannières au dehors, entre les nervures
    for a in range(15,375,30):
        ca,sa = math.cos(math.radians(a)),math.sin(math.radians(a))
        for k in range(110,30,-1):
            q = (round(k/4*ca),round(k/4*sa)); f = vers(*q); b = (q[0]-DV[f][0],y0,q[1]-DV[f][2])
            if (q[0],y0,q[1]) not in s.b and b in s.b and s.b[b][0] in (R4,PV) and (q[0],y0+1,q[1]) not in s.b and not (abs(q[0]) <= 8 and q[1] > 0 and y0 < 14):
                s.o(q[0],y0,q[1],'console',f); s.o(q[0],y0+1,q[1],'lanterne'); break
# ---------------------------------------------------------------- rez-de-chaussée : le seuil
def tour_lampes(F,h,pas=30,dec=15):
    """lanternes au mur, tout autour de la pièce"""
    for a in range(dec,360+dec,pas):
        ca,sa = math.cos(math.radians(a)),math.sin(math.radians(a))
        for k in range(int((ray(F+h)-EP)*4)+3,20,-1):
            q = (round(k/4*ca),round(k/4*sa)); f = OPP[vers(*q)]; b = (q[0]-DV[f][0],F+h,q[1]-DV[f][2])
            if (q[0],F+h,q[1]) not in s.b and d_(*q) <= ray(F+h)-EP:
                if b in s.b and s.b[b][0] in (R4,PV) and all((q[0],y,q[1]) not in s.b for y in range(F+1,F+h+2)): s.o(q[0],F+h,q[1],'console',f); s.o(q[0],F+h+1,q[1],'lanterne')
                break
s.g = BAS
for x,z in ((-6,-9),(6,-9),(-6,9),(6,9),(-12,0),(13,-9) if 0 else (-12,-8)): pile(s,x,z,1,E1-1,0,None,())
for x,z,f in ((-6,-9,'south'),(6,-9,'south'),(-6,9,'north'),(6,9,'north')): s.haut2(x,6,z+DV[f][2],'legion_banniere_ysmera',f)
s.boite(-3,1,-15,3,1,-12,R4); s.o(0,2,-13,'autel',lit=True); s.haut2(-3,2,-14,'legion_sentinelle','south'); s.haut2(3,2,-14,'legion_sentinelle','south')
for x in range(-3,4): s.marche(x,1,-11,R4,'north')
for z in range(-10,20): [s.o(x,1,z,'tapis') for x in (-1,0,1) if (x,1,z) not in s.b]
levee(s,-10,1,5,'ligne'); levee(s,5,1,-3,'mage'); levee(s,-9,1,-6,'ligne'); levee(s,-3,1,14,'briseur') if 0 else None
bobine(s,-15,1,3,4); bobine(s,-14,1,7,3); bobine(s,-15,1,-4,5); bobine(s,15,1,-6,4)
for x,z in ((-13,11),(-12,12),(-11,13),(14,6),(14,7),(15,5)): s.o(x,1,z,s.R.choice(['caisse','baril']),s.R.choice(['south','east']))
s.o(-13,2,11,'baril'); s.coffre(-16,1,0,'east','ysmera'); s.tonneau(15,1,3,'ysmera'); s.tonneau(15,1,2,'ysmera')
for y,z in ((3,2),(5,-6)): corde(s,(-12,y,z),(8,y,z)) if 0 else None
tour_lampes(0,4,20); tour_lampes(0,9,30,0)
for x,z in ((-4,0),(4,3),(0,-7),(0,9)): 
    for j in range(5): s.o(x,E1-1-j,z,'chaine')
    s.o(x,E1-6,z,'lanterne_haute')
s.pnj(-3,1,13,'legionnaire_de_ligne',0,'garde'); s.pnj(3,1,13,'legionnaire_de_ligne',0,'garde',.5); s.pnj(3,1,-7,'aiguilleur_de_sang',0,'aiguilleur.attente')
# ---------------------------------------------------------------- premier étage : les mages dorment et mangent
s.g = ETAGE; y = E1+1
for i,x in enumerate(range(-6,8,3)):
    s.o(x,y,-12,'paillasse','south'); s.o(x+1,y,-12,'caisse','south'); [s.o(x+2,y+j,-12,'laize','east') for j in (0,1,2)] if x < 6 else None
for i,x in enumerate(range(-3,7,3)):
    s.o(x,y,12,'paillasse','north'); s.o(x+1,y,12,'caisse','north')
for x in range(-3,4): s.p(x,y,0,BO+'_dalle',type='top'); s.o(x,y+1,0,'gamelle') if x%2 else None
for x in (-3,-1,1,3): s.o(x,y,-1,'tabouret'); s.o(x,y,1,'tabouret')
s.coffre(12,y,3,'west','ysmera'); s.o(12,y,4,'baril'); s.tonneau(12,y,2,'ysmera'); s.p(5,y,3,'legion_brasero',facing='west',lit=True); s.o(12,y,-4,'rayonnage','west'); s.o(12,y+1,-4,'rayonnage','west'); s.o(12,y,-5,'rayonnage','west'); s.o(12,y,5,'caisse','west')
levee(s,5,y,-6,'mage'); levee(s,-3,y,6,'mage'); levee(s,8,y,8,'ligne')
tour_lampes(E1,4,24)
for x,z in ((0,4),(0,-5),(5,-2)): 
    for j in range(5): s.o(x,E2-1-j,z,'chaine')
    s.o(x,E2-6,z,'lanterne_haute')
s.pnj(-4,y,-4,'aiguilleur_de_sang',60,'aiguilleur.attente',.7)
# ---------------------------------------------------------------- deuxième étage : l'atelier des sceaux
y = E2+1
for x in range(-5,6):
    for j in range(3 if x%2 else 4): s.o(x,y+j,-12,'rayonnage','south')
for i,x in enumerate((-4,-1,2)): s.boite(x,y,-6,x,y,-6,R4); s.o(x,y+1,-6,'sceau',signe=i); s.o(x+1,y,-6,'prisme')
for x in range(-4,5):
    for j in range(2): s.o(x,y+j,12,'rayonnage','north')
s.p(-3,y,2,'legion_carte',facing='south',lit=True); s.p(-2,y,2,'legion_carte',facing='south',lit=False); s.o(-3,y,4,'tabouret','north'); s.p(4,y,5,'legion_codex',facing='west',lit=True); s.p(4,y,7,'legion_registre',facing='west',lit=True)
s.coffre(-12,y,-4,'east','ysmera'); s.tonneau(-12,y,-5,'ysmera'); s.o(-12,y,-3,'caisse','east'); s.o(-13,y,0,'caisse','east'); s.o(-13,y,1,'baril')
levee(s,-6,y,8,'mage'); levee(s,4,y,-1,'mage'); levee(s,-8,y,-7,'ligne')
tour_lampes(E2,5,24)
for x,z in ((0,0),(-5,-3),(4,-9),(2,8)): 
    for j in range(5): s.o(x,E3-1-j,z,'chaine')
    s.o(x,E3-6,z,'lanterne_haute')
s.pnj(-1,y,-3,'graveur_des_sceaux',180,'graveur.attente'); s.pnj(1,y,4,'graveur_des_sceaux',90,'graveur.attente',.8)
# ---------------------------------------------------------------- troisième étage : le grand métier
y = E3+1; zt = -13
for x in (-13,13): s.log(x,y,zt,x,y+12,zt); s.log(x,y,zt+1,x,y+1,zt+1)
s.log(-13,y+12,zt,13,y+12,zt,'x'); s.log(-13,y,zt,13,y,zt,'x')
for x in range(-12,13):
    for j in range(1,12):
        if j <= 6: s.p(x,y+j,zt,'legion_soie')
        else: s.p(x,y+j,zt,'legion_fil',forme='y')
for cx in (-6,0,6): etendard(s,cx,y+1,zt+1,'south'); etendard(s,cx,y+4,zt+1,'south')          # l'étendard, arrêté au même rang
for x in (-9,-3,3,9): s.o(x,y,zt+3,'tabouret')
for x in (-10,-7,7,10): bobine(s,x,y,zt+4,0)                    # les fils défaits, roulés au pied du métier
for x,z,h in ((-16,3,5),(-15,8,4),(-11,13,6),(-6,16,3),(4,16,5),(9,14,2),(-17,-4,3)): bobine(s,x,y,z,h)
s.haut2(0,y,2,'legion_siege','north'); s.p(-3,y,2,'legion_codex',facing='east',lit=False); s.coffre(12,y,12,'west','ysmera'); s.coffre(-14,y,-6,'east','ysmera'); s.tonneau(12,y,11,'ysmera'); s.o(13,y,-6,'caisse')
levee(s,-8,y,4,'mage'); levee(s,8,y,4,'mage'); levee(s,0,y,12,'ligne'); levee(s,-12,y,-2,'briseur')
for x,z in ((-10,10),(-10,-8),(4,11),(12,-10)): pile(s,x,z,y,AR-3,0,None,())
for i,(z,h) in enumerate(((-4,2),(6,3),(9,6))): corde(s,(-14 if z < 9 else -12,y+h,z),(12 if z < 9 else 10,y+h,z))
tour_lampes(E3,4,18,9); tour_lampes(E3,10,30,15)
for x,z in ((0,0),(-7,-2),(7,-2),(0,8),(-13,-10),(13,-10)): 
    for j in range(4): s.o(x,AR-3-j,z,'chaine')
    s.o(x,AR-7,z,'lanterne_haute')
for x in (-10,-4,4,10): s.boite(x,y,zt+5,x,y+1,zt+5,'charred_fence'); s.o(x,y+2,zt+5,'lanterne')
s.pnj(5,y,-6,'aiguilleur_de_sang',160,'aiguilleur.attente',.4); s.pnj(-5,y,-7,'aiguilleur_de_sang',200,'aiguilleur.attente',.1)
# ---------------------------------------------------------------- dehors : le parvis
s.g = JARDIN
for k in (-1,1):
    for z in (34,42,50): braise(s,k*7,1,z,3)
    for z in (38,46): s.boite(k*7,1,z,k*7,7,z,'charred_log',axis='y'); s.p(k*7,8,z,'legion_plaque'); s.o(k*7,9,z,'fleche')
    corde(s,(k*7,7,39),(k*7,7,45)); levee(s,k*10,1,40,'ligne'); levee(s,k*10,1,48,'mage')
for z in (38,46): corde(s,(-6,6,z),(6,6,z)); [s.boite(x,4,z,x,5,z,'legion_soie') for x in (-3,3)]
for x,z in ((-24,14),(-27,8),(25,16),(22,-22),(-20,-24),(28,-3) if 0 else (18,30),(-17,32)): s.boite(x,1,z,x,s.R.randint(1,3),z,'scarlet_crystal_block'); q = next(y for y in range(1,6) if (x,y,z) not in s.b); s.p(x,q,z,'scarlet_crystal',facing='up',waterlogged=False)
s.o(12,1,33,'caisse'); s.o(13,1,33,'caisse','east'); s.o(13,2,33,'baril'); bobine(s,16,1,34,3)
s.pnj(-3,1,33,'legionnaire_de_ligne',0,'garde'); s.pnj(3,1,33,'legionnaire_de_ligne',0,'garde',.4); s.pnj(4,1,44,'aiguilleur_de_sang',0,'aiguilleur.attente'); s.pnj(-4,1,47,'legionnaire_de_ligne',0,'garde',.2)
s.BAIES += [(x,y,z) for x in (16,17) for y in range(AR-4,AR+2) for z in range(-9,2)]
for x,z in ((15,10),(18,3),(15,3),(18,8)): s.o(x,E3+1,z,'lanterne') if (x,E3+1,z) not in s.b else None
for j in (3,4,5): s.o(14,AR-j,0,'chaine')
s.o(14,AR-6,0,'lanterne_haute')
for x,z in ((-6,-3),(-8,2)): s.o(x,E1+1,z,'lanterne') if (x,E1+1,z) not in s.b else None
for x,z in [(round(18*math.cos(math.radians(a))),round(18*math.sin(math.radians(a)))) for a in range(0,360,18)]+[(-9,-15),(-3,-15),(3,-15),(9,-15),(-13,11),(12,13),(13,-15),(-13,-15)]:
    if all((x,E3+j,z) not in s.b for j in (1,2)) and s.b.get((x,E3,z),('',))[0] == BO: s.o(x,E3+1,z,'lanterne')
s.g = BAS
for a in range(7,367,15):                                       # au pied du mur, là où il s'écarte
    x,z = round(18.6*math.cos(math.radians(a))),round(18.6*math.sin(math.radians(a)))
    if (x,1,z) not in s.b and (x,2,z) not in s.b and not (abs(x) < 4 and z > 0): s.o(x,1,z,'lanterne')
s.barils('ysmera',10); BAT = s.fini(); PARCELLE = (-64,-64,64,54); DEPART = (0,1,54)
def rue(sol):
    r = random.Random(8); o = {}
    for z in range(29,72):
        for x in range(-9,10):
            d = abs(x-1.2*math.sin((z-54)*.2)*(z > 54))
            if d < 3.2 or d < 5 and r.random() < .5: o[x,z] = r.choices([PV,'scorched_rock'],[3,1])[0]
    return o
DEDANS = [(-14,0,-14,14,E1,14),(-15,E1,-15,15,E2,15),(-10,E2,-10,10,E3,10),(-14,E3,-14,14,AR-1,14)]; OUVERT = [(14,E3,-10,18,AR-1,10)]; TERRASSES = [(-28,AR,-28,28,AR+46,28)]
BAIES = s.BAIES
PIECES = {'seuil': (0,1,3), 'dortoir': (0,E1+1,5), 'atelier': (0,E2+1,-9), 'métier': (0,E3+1,5), 'arène': (-8,AR+1,5)}
BUTS = {'parvis': (0,1,42)}
SITES = [dict(nom='Plaine de cendre', naturel=lambda p: lambda x,z: 1.4*math.sin(x*.1+1)*math.cos(z*.09))]
VUES = [('Entrée',.45,.2,1.25),('Façade',0,.12,1.2),('Est',1.4,.3,1.2),('Arène',.5,.9,1.),('Ouest',-1.2,.3,1.2),('Dessus',0,1.45,1.25)]
