"""Le Fuseau d'Ysmera : une haute tour ronde, fine à la taille, évasée en haut, tendue de fils rouges. L'arène est sur le sommet, à ciel ouvert. Entrée au sud."""
from legion.style import *
from legion.pieces import *
TITRE, SOUS, METIER = 'Le Fuseau d’Ysmera', 'Ysmera, la Tisseuse de Sang', None
FICHE = fiche("Ysmera, tout en haut, endormie sous la toile. Dans la tour, ses mages : deux Graveurs des sceaux, trois Aiguilleurs de sang, et six Légionnaires qui portent les écheveaux.",
  "le grand métier, sous l’arène. Elle y tisse l’étendard de la victoire. Il en est toujours au même rang.",
  "les fils défaits de cette nuit sont encore au pied du métier, bien roulés. Elle tisse le jour et défait la nuit, pour que la victoire ne soit jamais en retard.",
  "Les Chroniques disent qu’elle dort dans un cocon de sang : voici où. À ajouter si tu valides : l’étendard qu’elle défait chaque nuit, parce que la guerre s’enlise et que personne n’ose le dire.")
s = Fort(29)
E1,E2,E3,AR = 9,18,27,39                                       # sols des étages, sol de l'arène
def ray(y):
    """rayon dehors : large au pied, fin à la taille, évasé en haut"""
    if y <= 0: return 12.2
    if y < 10: return 12.2-2.9*(y/10)**.75
    if y < 22: return 9.3
    if y < 27: return 9.3+(y-22)*.5
    if y < 33: return 11.8+(y-27)*.28
    return 13.5+(y-33)*.5
d_ = lambda x,z: math.hypot(x,z)
SOLS_ = {0:PV,E1:BO,E2:BO,E3:BO,AR:PV}
s.g = BAS
for y in range(-6,AR+1):
    r = ray(y); s.g = BAS if y <= E1 else ETAGE
    for x in range(-18,19):
        for z in range(-18,19):
            d = d_(x,z)
            if d > r: continue
            if y < 0: s.p(x,y,z,'scorched_rock'); continue
            peau = d > r-1.15 or any(d_(x+i,z+j) > ray(y-1) and y > 0 for i,j in ((0,0),))
            if y in SOLS_ and not (d > r-1.15): s.p(x,y,z,SOLS_[y])
            elif peau: s.p(x,y,z,'legion_frise' if y in (E1,E2,E3,AR) and d > r-1.15 else s.pierre(x,y,z))
            elif y == AR-1: s.p(x,y,z,'scorched_rock')                                                   # l'arène pèse : deux blocs d'épaisseur
# côtes de pierre sombre, du pied au sommet : huit nervures
BOISE = lambda y: ('charred_log',dict(axis='y'))
for a in range(0,360,45):
    P = [(round((ray(y)+.75)*math.cos(math.radians(a))),y,round((ray(y)+.75)*math.sin(math.radians(a)))) for y in range(0,AR+1)]
    s.boite(P[0][0],-6,P[0][2],P[0][0],-1,P[0][2],'scorched_rock'); membre(s,P,BOISE,garde=lambda q: abs(q[0]) <= 3 and q[2] > 0 and q[1] < 8)
# ---------------------------------------------------------------- l'entrée
s.g = BAS
s.boite(-3,-6,9,3,-1,14,'scorched_rock'); s.boite(-3,0,9,3,0,14,PV); s.boite(-3,1,10,3,6,13,s.pierre); s.vide(-1,1,8,1,4,13); s.boite(-1,5,10,1,5,13,R4)
for x in (-3,3): s.pilastre(x,14,'south',6)
s.boite(-3,7,10,3,7,14,R4+'_dalle',type='bottom'); s.boite(-1,6,14,1,6,14,'legion_plaque'); s.boite(-3,6,14,3,6,14,'legion_plaque') if 0 else None; s.o(-2,4,14,'lanterne') if 0 else None
s.p(-1,4,13,R4+'_escalier',facing='west',half='top',shape='straight'); s.p(1,4,13,R4+'_escalier',facing='east',half='top',shape='straight')
for x in (-2,2): s.haut2(x,3,14,'legion_banniere_ysmera','south')
s.BAIES += [(x,y,13) for x in (-1,0,1) for y in (1,2,3,4)]
# ---------------------------------------------------------------- escaliers : est, ouest, est, puis le grand au bord
def monte(F,n,X,z0,pas):
    f = 'south' if pas > 0 else 'north'
    s.volee([(x,F+1+i,z0+pas*i) for i in range(n) for x in X],f)
    for i in range(n):
        for x in X:
            if i >= n-4: s.vide(x,F+n,z0+pas*i,x,F+n+2,z0+pas*i) if i < n-1 else None
    for i in range(n):                                          # garde-corps du trou, à l'étage
        xi = X[0]-1 if X[0] > 0 else X[-1]+1
        if i >= n-5 and i < n: s.o(xi,F+n+1,z0+pas*i,'bastingage','west' if X[0] > 0 else 'east',raccord=0)
    zf = z0+pas*(n-6)
    for x in X: s.o(x,F+n+1,zf,'bastingage','north' if pas > 0 else 'south',raccord=0)
    s.log(xi,F+n+1,zf,xi,F+n+1,zf); s.o(xi,F+n+2,zf,'lanterne')
monte(0,9,(5,6),4,-1); monte(E1,9,(-6,-5),-4,1); monte(E2,9,(5,6),4,-1); s.g = ETAGE; monte(E3,12,(9,10),5,-1)
# le trou de l'arène : un muret de pierre autour, ouvert au nord
for i in range(10):
    z = 4-i
# ---------------------------------------------------------------- fenêtres hautes
for F,h in ((0,3),(E1,4),(E2,4),(E3,3)):
    for x,z,f in ((0,1,'south'),(0,-1,'north'),(1,0,'east'),(-1,0,'west')):
        if F == 0 and z == 1: continue
        for y in (F+h,F+h+1):
            r = int(ray(y)); q = next(((x*k,y,z*k) for k in range(r+2,3,-1) if d_(x*k,z*k) <= ray(y) and d_(x*k,z*k) > ray(y)-1.15),None)
            if q:
                for k in (1,2):
                    v = (q[0]+x*k,y,q[2]+z*k)
                    if v in s.b and 'log' in s.b[v][0]: s.b.pop(v)
                s.o(*q,'barreaux',f,raccord=0); s.BAIES.append(q)
# rosaces d'Ysmera, à la taille de la tour
s.g = ETAGE
# ---------------------------------------------------------------- l'arène
for x in range(-17,18):
    for z in range(-17,18):
        d = d_(x,z)
        if d <= ray(AR) and d > ray(AR)-1.15: s.p(x,AR+1,z,R4); s.o(x,AR+2,z,'merlon',vers(x,z)) if (x+z)%2 == 0 else s.p(x,AR+2,z,R4+'_dalle',type='bottom')
        elif d <= ray(AR)-1.15 and (6.4 <= d < 7.4 or 11.6 <= d < 12.5) and s.b.get((x,AR,z),('',))[0] == PV: s.p(x,AR,z,'legion_soie' if d < 8 else R4)
s.p(0,AR,0,'veille_d_ysmera',facing='south',lit=True); s.pnj(0,AR+1,0,'ysmera',0,'ysmera.veille',1.)
# huit griffes qui montent et se referment, et la toile tendue entre elles
G = {}
for a in range(0,360,45):
    ca,sa = math.cos(math.radians(a)),math.sin(math.radians(a)); prec = None
    for h in range(0,25):
        r = 15.6+2.6*math.sin(math.pi*min(1,h/17))-(max(0,h-11)**1.55)*.23; x,z = round(r*ca),round(r*sa); y = AR+h
        for q in [] if 1 else ([(x,z)] if h > 13 else [(x,z),(x+(1 if ca > .4 else -1 if ca < -.4 else 0),z+(1 if sa > .4 else -1 if sa < -.4 else 0))]):
            s.p(q[0],y,q[1],'charred_log' if h < 14 else R4,**({'axis':'y'} if h < 14 else {}))
        if 0: s.p(prec[0],y,prec[1],'charred_log' if h < 14 else R4,**({'axis':'y'} if h < 14 else {})) ; s.p(x,y,prec[1],R4) if abs(prec[0]-x) and abs(prec[1]-z) else None
        G[a,h] = (x,y,z); prec = (x,z)
    for e in (0,1):                                             # deux blocs d'épaisseur en bas, un seul vers la pointe
        membre(s,[(G[a,h][0]+(e if ca > .4 else -e if ca < -.4 else 0),G[a,h][1],G[a,h][2]+(e if sa > .4 else -e if sa < -.4 else 0)) for h in range(0,25 if not e else 15)],lambda y: BOISE(y) if y < AR+14 else (R4,{}))
    x,y,z = G[a,24]; s.o(x,y+1,z,'fleche')
def rayons(h):
    """fils de griffe en griffe, en passant par le centre"""
    for a in range(0,180,45):
        A,B = G[a,h],G[a+180,h]
        n = max(abs(A[0]),abs(A[2])); ca,sa = [(1,0),(1,1),(0,1),(-1,1)][a//45]; m = min(max(abs(A[0]),abs(A[2])),max(abs(B[0]),abs(B[2])))
        corde(s,(ca*m,A[1],sa*m),(-ca*m,A[1],-sa*m))
rayons(16); rayons(20)
for h,k in ((16,7),(16,4),(20,5)):                              # deux tours de toile, en octogone
    y = AR+h; c = [(k,-(k//2)),(k,k//2)]
    P = [(k,0),(k,k)] if 0 else None
    corde(s,(k,y,-k+1),(k,y,k-1)); corde(s,(-k,y,-k+1),(-k,y,k-1)); corde(s,(-k+1,y,k),(k-1,y,k)); corde(s,(-k+1,y,-k),(k-1,y,-k))
for x,z,l in ((7,0,5),(-7,0,3),(0,7,4),(0,-7,6),(4,4,3),(-4,-4,5),(7,7,4),(-7,7,6),(4,-4,2),(-4,4,4)):   # fils qui pendent
    corde(s,(x,AR+15,z),(x,AR+15-l,z)); s.p(x,AR+14-l,z,'legion_soie')
# ---------------------------------------------------------------- les câbles du dehors : du col de la tour jusqu'aux bornes
s.g = JARDIN
for dx,dz in ((1,0),(-1,0),(0,-1)):
    for t in (-3,0,3):
        y0 = 22+abs(t)//3*2; r = next(k for k in range(20,5,-1) if (dx*k+(t if dz else 0),y0,dz*k+(t if dx else 0)) in s.b)+1
        a = (dx*r+(t if dz else 0),y0,dz*r+(t if dx else 0)); n = y0-2; b = (a[0]+dx*n,2,a[2]+dz*n)
        s.boite(b[0],-2,b[2],b[0],1,b[2],R4); s.p(b[0]+dx,1,b[2]+dz,R4); s.p(b[0]+dx,2,b[2]+dz,R4); s.o(b[0]+dx,3,b[2]+dz,'fleche'); corde(s,a,b)
# ---------------------------------------------------------------- rez-de-chaussée : le seuil
s.g = BAS
s.o(0,1,-6,'autel',lit=True); s.boite(-1,1,-8,1,1,-7,R4) if 0 else None; s.haut2(-2,1,-7,'legion_sentinelle','south'); s.haut2(2,1,-7,'legion_sentinelle','south')
for i,x in enumerate((-1,1)): s.o(x,1,-7,'sceau',signe=2)
for z in range(-4,8,1): s.o(0,1,z,'tapis')
for x,z in ((-4,-4),(-4,4),(4,-6),(4,6)):
    s.boite(x,1,z,x,E1-1,z,'legion_pilier',facing='south')
bobine(s,-7,1,1,3); bobine(s,-6,1,-3,2); s.o(-7,1,4,'caisse'); s.o(-6,1,5,'caisse','east'); s.o(-7,2,4,'baril') ; s.tonneau(-5,1,6,'ysmera'); s.coffre(-7,1,-5,'south','ysmera') if d_(-7,-5) < 9 else None
s.o(8,1,-2,'baril'); s.o(8,1,-1,'baril'); s.o(8,1,1,'caisse','west'); s.tonneau(8,1,0,'ysmera')
for x,z in ((-3,0),(3,-3),(0,-5),(0,5)): s.o(x,E1-1,z,'lanterne_haute')
s.pnj(-2,1,6,'legionnaire_de_ligne',0,'garde'); s.pnj(2,1,6,'legionnaire_de_ligne',0,'garde',.5); s.pnj(2,1,-3,'aiguilleur_de_sang',0,'aiguilleur.attente')
# ---------------------------------------------------------------- premier étage : les mages dorment et mangent
s.g = ETAGE; y = E1+1
for i,(x,z,f) in enumerate(((-3,-7,'south'),(0,-7,'south'),(3,-7,'south'),(-3,6,'north'),(0,6,'north'),(3,6,'north'))):
    s.o(x,y,z,'paillasse',f); s.o(x+1,y,z,'caisse',f); s.haut2(x,y+1,z+(-1 if f == 'south' else 1),'legion_banniere_ysmera',f) if 0 and (x,y+1,z+(-1 if f == 'south' else 1)) not in s.b and (x,y+1,z+(-2 if f == 'south' else 2)) in s.b else None
for x in (-1,2): 
    for z in (-7,6):
        for j in (0,1,2): s.o(x,y+j,z,'laize','east')
s.boite(-1,y,0,1,y,0,BO+'_dalle',type='top'); 
for x in (-1,1): s.o(x,y+1,0,'gamelle'); s.o(x,y,-1,'tabouret'); s.o(x,y,1,'tabouret')
s.p(0,y+1,0,'legion_codex',facing='south',lit=False) if 0 else s.o(0,y+1,0,'gamelle')
s.coffre(7,y,3,'west','ysmera'); s.o(7,y,4,'baril'); s.tonneau(7,y,2,'ysmera'); s.p(3,y,2,'legion_brasero',facing='west',lit=True); s.o(7,y,-4,'rayonnage','west'); s.o(7,y+1,-4,'rayonnage','west')
for x,z in ((0,3),(0,-4),(-4,0) if 0 else (3,-3)): s.o(x,E2-1,z,'lanterne_haute')
s.pnj(-2,y,-3,'aiguilleur_de_sang',60,'aiguilleur.attente',.7)
# ---------------------------------------------------------------- deuxième étage : l'atelier des sceaux
y = E2+1
for x in range(-3,4): s.o(x,y,-7,'rayonnage','south'); s.o(x,y+1,-7,'rayonnage','south'); s.o(x,y+2,-7,'rayonnage','south') if x%2 else None
for i,x in enumerate((-2,0,2)): s.boite(x,y,-3,x,y,-3,R4); s.o(x,y+1,-3,'sceau',signe=i)
s.o(-1,y,-3,'prisme'); s.o(1,y,-3,'prisme'); s.p(3,y,4,'legion_codex',facing='west',lit=True); s.p(3,y,6,'legion_registre',facing='north',lit=True); s.o(-1,y,6,'rayonnage','north'); s.o(0,y,6,'rayonnage','north'); s.o(1,y,6,'rayonnage','north'); s.o(0,y+1,6,'rayonnage','north')
s.coffre(-2,y,6,'north','ysmera'); s.o(0,y,-1,'tabouret','north'); s.p(0,y,2,'legion_carte',facing='south',lit=True); s.haut2(-7,y,0,'legion_siege','east') if 0 else None; bobine(s,-6,y,-5,1) if 0 else None; s.o(7,y,4,'caisse'); s.tonneau(7,y,2,'ysmera')
for x,z in ((0,0),(-3,-4),(3,-4),(2,5)): s.o(x,E3-1,z,'lanterne_haute')
s.pnj(-1,y,-1,'graveur_des_sceaux',180,'graveur.attente'); s.pnj(2,y,2,'graveur_des_sceaux',90,'graveur.attente',.8)
# ---------------------------------------------------------------- troisième étage : le grand métier
y = E3+1; zt = -6
for x in (-6,6): s.log(x,y,zt,x,y+7,zt); s.log(x,y,zt+2,x,y+1,zt+2) if 0 else None
s.log(-6,y+7,zt,6,y+7,zt,'x'); s.log(-6,y,zt,6,y,zt,'x')
for x in range(-5,6):
    for j in range(1,7):
        if j <= 3: s.p(x,y+j,zt,'legion_soie')
        else: s.p(x,y+j,zt,'legion_fil',forme='y')
for p in range(9): s.p(-1+p%3,y+1+p//3,zt+1,'legion_voile',facing='south',part=p)      # l'étendard, arrêté au même rang
for x in (-3,3): s.o(x,y,zt+2,'tabouret')
for x,z in ((-1,zt+3),(1,zt+3),(2,zt+3)): s.p(x,y,z,'legion_soie') if 0 else None
bobine(s,-1,y,-2,0); bobine(s,-4,y,-1,1) if 0 else None                                  # les fils défaits, roulés au pied du métier
bobine(s,-8,y,2,3); bobine(s,-7,y,6,2); bobine(s,-3,y,8,3); bobine(s,2,y,8,1); bobine(s,-9,y,-2,2)
s.haut2(0,y,3,'legion_siege','north'); s.coffre(5,y,8,'north','ysmera'); s.tonneau(6,y,7,'ysmera'); s.o(8,y,0,'caisse') ; s.o(4,y,2,'brasero',lit=True); s.p(-4,y,3,'legion_codex',facing='east',lit=False)
for x,z in ((0,0),(-5,4),(5,5),(-5,-3),(4,-3),(0,7)): s.o(x,AR-2,z,'lanterne_haute')
for x,z in ((-7,-4),(3,-1),(-5,1),(1,6),(7,8)): s.boite(x,y,z,x,y+1,z,'charred_fence'); s.o(x,y+2,z,'lanterne')
for x,z in ((-6,0),(6,0)): s.log(x,y,z,x,AR-2,z) if x < 0 else None
s.pnj(3,y,-3,'aiguilleur_de_sang',160,'aiguilleur.attente',.4)
# ---------------------------------------------------------------- dehors
s.g = JARDIN
for x,z in ((-4,17),(4,17),(-4,24),(4,24)): s.boite(x,1,z,x,2,z,'charred_fence'); s.o(x,3,z,'lanterne')
for x,z in ((-13,8),(-15,4),(13,9),(12,-12)): s.p(x,1,z,'scarlet_crystal_block'); s.p(x,2,z,'scarlet_crystal',facing='up',waterlogged=False)
s.o(7,1,15,'caisse'); s.o(8,1,15,'caisse','east'); s.o(8,2,15,'baril'); bobine(s,11,1,15,2)
s.pnj(-2,1,17,'legionnaire_de_ligne',0,'garde'); s.pnj(2,1,17,'legionnaire_de_ligne',0,'garde',.4)
s.barils('ysmera',8); BAT = s.fini(); PARCELLE = (-36,-36,36,26); DEPART = (0,1,26)
def rue(sol):
    r = random.Random(8); o = {}
    for z in range(14,42):
        for x in range(-6,7):
            d = abs(x-1.2*math.sin((z-15)*.2)*(z > 15))
            if d < 1.7 or d < 2.8 and r.random() < .5: o[x,z] = r.choices([PV,'scorched_rock'],[3,1])[0]
    return o
DEDANS = [(-11,0,-11,11,E1,11),(-10,E1,-10,10,E2,10),(-10,E2,-10,10,E3,10),(-13,E3,-13,13,AR-1,13)]; OUVERT = []; TERRASSES = [(-16,AR,-16,16,AR+20,16)]
BAIES = s.BAIES
PIECES = {'seuil': (0,1,3), 'dortoir': (3,E1+1,0) if 0 else (-3,E1+1,1), 'atelier': (0,E2+1,-5), 'métier': (0,E3+1,1), 'arène': (-4,AR+1,3)}
BUTS = {}
SITES = [dict(nom='Plaine de cendre', naturel=lambda p: lambda x,z: 1.4*math.sin(x*.1+1)*math.cos(z*.09)), dict(nom='Éperon', naturel=lambda p: lambda x,z: -.1*x+.8*math.sin(z*.2))]
VUES = [('Entrée',.45,.25,1.25),('Façade',0,.12,1.2),('Est',1.4,.3,1.2),('Arène',.5,.9,1.),('Ouest',-1.2,.3,1.2),('Dessus',0,1.45,1.25)]
