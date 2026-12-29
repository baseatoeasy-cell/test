"""Le château du Chef des Légions : basse cour et enceinte au sud, haute cour sur une terrasse, grande salle du trône entre deux ailes, donjon au nord,
prison sous la salle, puits sous le donjon. On entre par le sud."""
from legion.style import *
from legion.pieces import *
TITRE, SOUS, METIER = 'Le château du Chef des Légions', 'Légion écarlate', None
FICHE = fiche("Le Chef des Légions, debout sur sa pierre devant un trône où il ne s’assied pas. Autour de lui, toute une garnison : gardes, Briseurs, Cavaliers, Graveurs, geôliers.",
  "le tabouret, au fond du puits. Le Chef y descend seul. Il y a là une lanterne, une pile de lettres jamais envoyées, et la même paroi sombre que dans la Grande Fosse.",
  "il a écrit une lettre de plus. Comme les autres, elle n’a pas de nom.",
  "Il fait creuser partout, et d’abord sous son propre trône. À ajouter : le château dans la page du Chef. On ne dit pas à qui il écrit, ni ce qu’il écoute.")
s = Fort(101); INVISIBLES = {}; S = s.pierre
T = 6                                                          # sol de la terrasse (on marche à 7)
F0 = -20                                                       # fond du puits
def pave(*a): return s.R.choices([PV,PV,R4],[7,3,1])[0]
# ================================================================ la terrasse
s.g = BAS
TX, TZ0, TZ1 = 30, -50, 14
for x in range(-TX,TX+1):
    for z in range(TZ0,TZ1+1):
        bord = x in (-TX,TX) or z in (TZ0,TZ1)
        s.boite(x,-7,z,x,-1,z,'scorched_rock'); s.boite(x,0,z,x,T-1,z,S if bord else 'scorched_rock'); s.p(x,T,z,'legion_frise' if bord else pave())
        if bord and not (z == TZ1 and abs(x) <= 6):
            if (x+z)%2 == 0: s.p(x,T+1,z,R4); s.o(x,T+2,z,'merlon','south' if z == TZ1 else 'north' if z == TZ0 else 'west' if x < 0 else 'east')
            else: s.p(x,T+1,z,R4+'_dalle',type='bottom')
for x in range(-26,27,5):
    for z,f in ((TZ1+1,'north'),(TZ0-1,'south')):
        if f == 'north' and abs(x) < 9: continue
        s.boite(x,-7,z,x,0,z,R4); s.contrefort(x,z,f,1,5)
for z in range(TZ0+5,TZ1-3,5):
    for x,f in ((-TX-1,'east'),(TX+1,'west')): s.boite(x,-7,z,x,0,z,R4); s.contrefort(x,z,f,1,5)
# le grand escalier
for i in range(6):
    z = TZ1+6-i
    for x in range(-5,6): s.boite(x,-1,z,x,i,z,R4) if i else s.p(x,0,z,PV); s.marche(x,1+i,z,PV,'north'); s.vide(x,2+i,z,x,T+8,z)
    for x in (-6,6): s.boite(x,0,z,x,min(T+1,2+i),z,R4)
for x in (-6,6):
    s.boite(x,0,TZ1+7,x,2,TZ1+7,R4); s.p(x,3,TZ1+7,'legion_plaque'); s.p(x,4,TZ1+7,'legion_brasero',facing='south',lit=True); s.boite(x,T+1,TZ1,x,T+2,TZ1,R4); s.p(x,T+3,TZ1,'legion_plaque'); s.p(x,T+4,TZ1,'legion_brasero',facing='south',lit=True)
# ================================================================ la grande salle et ses deux ailes
PX, PZ0, PZ1 = 21, -24, 8; NX = 10; E = [T,13,20,27]
s.anneau(-PX,PZ0,PX,PZ1,T+1,E[3],S)
for x in (-NX,NX): s.boite(x,T+1,PZ0,x,E[3]+3,PZ1,S)
s.boite(-NX,T+1,PZ1,NX,E[3]+3,PZ1,S); s.boite(-NX,T+1,PZ0,NX,E[3]+3,PZ0,S)
for x in range(-PX+1,PX):                                       # sols des ailes
    for z in range(PZ0+1,PZ1):
        if abs(x) > NX:
            for y in E[1:3]: s.p(x,y,z,BO)
            s.p(x,E[3],z,PV)
for y in E[1:4]: s.anneau(-PX,PZ0,PX,PZ1,y,y,'legion_frise')
for k in (-1,1):                                               # refends des ailes
    s.boite(min(k*11,k*20),T+1,-12,max(k*11,k*20),E[3]-1,-12,S)
    for y in E[:3]: s.vide(min(k*15,k*14),y+1,-12,max(k*15,k*14),y+3,-12); s.BAIES += [(k*x,y+j,-12) for x in (14,15) for j in (1,2,3)]
    for y in E[1:3]: s.p(k*14,y,-12,BO); s.p(k*15,y,-12,BO)
# portes des ailes sur la salle, tribunes au-dessus
for k in (-1,1):
    for z in (0,-18):
        s.vide(k*NX,T+1,z-1,k*NX,T+4,z+1); s.BAIES += [(k*NX,T+j,z+i) for i in (-1,0,1) for j in (1,2,3,4)]; s.boite(k*NX,T+5,z-1,k*NX,T+5,z+1,R4)
    for e in (1,2):
        for z in (3,-3,-9,-16,-21):
            s.vide(k*NX,E[e]+1,z-1,k*NX,E[e]+3,z+1); s.BAIES += [(k*NX,E[e]+j,z+i) for i in (-1,0,1) for j in (1,2,3)]
            for i in (-1,0,1): s.o(k*NX,E[e]+1,z+i,'bastingage','west' if k > 0 else 'east',raccord=0)
            s.marche(k*NX,E[e]+3,z-1,R4,'north',True); s.marche(k*NX,E[e]+3,z+1,R4,'south',True)
# piliers de la salle : de vraies piles, reliées par des arcs
for k in (-1,1):
    for z in (5,-1,-7,-13):
        s.boite(k*7,T+1,z,k*7,24,z,'legion_pilier',facing='south'); [s.p(k*7,y,z,R4) for y in (T+3,T+7,T+8)]; s.o(k*7,T+1,z,'socle','south'); s.p(k*7,24,z,R4); s.boite(min(k*8,k*9),24,z,max(k*8,k*9),24,z,R4); s.boite(k*6,25,z,k*6,25,z,R4)
        for x,y in ((6,24),(5,25),(4,26)): s.marche(k*x,y,z,R4,'east' if k > 0 else 'west',True)
        s.boite(min(k*7,k*9),25,z,max(k*7,k*9),29,z,R4); s.haut2(k*6,T+7,z,['legion_banniere_chef','legion_banniere_korvath' if k > 0 else 'legion_banniere_ysmera'][z%4 != 1],'west' if k > 0 else 'east')
        s.o(k*6,T+4,z,'lanterne'); s.o(k*6,T+3,z,'console','west' if k > 0 else 'east')
        s.boite(min(k*6,k*5),26,z,max(k*6,k*5),29,z,R4); s.boite(-4,27,z,4,27,z,'charred_log',axis='x'); s.boite(-4,28,z,4,28,z,'charred_log',axis='x') if 0 else None
for z in range(PZ0+1,PZ1): s.log(0,28,z,0,28,z,'z') if z not in (5,-1,-7,-13) else s.log(0,28,z,0,29,z)
# tapis, dais, trône
for z in range(-15,PZ1+1):
    for x in (-1,0,1): s.o(x,T+1,z,'tapis') if (x,z) != (0,-10) and z < PZ1 else None
s.boite(-5,T+1,-23,5,T+1,-19,R4); s.boite(-4,T+2,-23,4,T+2,-20,R4); s.boite(-3,T+3,-23,3,T+3,-21,PV)
for x in range(-5,6): s.marche(x,T+1,-18,R4,'north')
for x in range(-4,5): s.marche(x,T+2,-19,R4,'north')
for x in range(-3,4): s.marche(x,T+3,-20,R4,'north')
s.haut2(0,T+4,-22,'legion_siege','south')
s.boite(-2,T+4,-23,2,T+11,-23,R4); s.boite(-1,T+12,-23,1,T+13,-23,'legion_plaque'); s.boite(-2,T+4,-22,-2,T+7,-22,R4); s.boite(2,T+4,-22,2,T+7,-22,R4); s.o(-2,T+8,-22,'fleche'); s.o(2,T+8,-22,'fleche')
for x in (-1,1): s.p(x,T+4,-23,'sanguinite_block'); s.p(x,T+7,-23,'sanguinite_block')
s.o(0,T+9,-22,'tusker')
for x in (-3,3): s.p(x,T+4,-21,'legion_prisme',facing='south')
for x in (-6,6): s.p(x,T+1,-20,'legion_plaque'); s.p(x,T+2,-20,'legion_fanal',facing='south',lit=True)
for p in range(9): s.p(-1+p%3,T+15+p//3,-23,'legion_rosace',facing='south',part=p); s.p(-5+p%3,T+9+p//3,-23,'legion_voile',facing='south',part=p); s.p(3+p%3,T+9+p//3,-23,'legion_voile',facing='south',part=p)
s.p(0,T,-10,'veille_du_chef',facing='south',lit=True); s.pnj(0,T+1,-10,'chef_des_legions',0,'chef.garde',1.)
# la façade : grand portail, rosace, bannières
s.vide(-2,T+1,PZ1,2,T+5,PZ1); s.BAIES += [(x,T+j,PZ1) for x in range(-2,3) for j in range(1,6)]
s.marche(-2,T+5,PZ1,R4,'west',True); s.marche(2,T+5,PZ1,R4,'east',True); s.boite(-3,T+6,PZ1,3,T+6,PZ1,'legion_plaque')
for x in (-3,3): s.boite(x,T+1,PZ1+1,x,T+6,PZ1+1,R4); s.p(x,T+7,PZ1+1,'legion_brasero',facing='south',lit=True)
for x in (-7,7): s.pilastre(x,PZ1+1,'south',5) if 0 else None
for ox,oy in ((0,T+10),(0,T+14),(-4,T+12),(4,T+12)):
    for p in range(9): q = (ox-1+p%3,oy+p//3-1,PZ1); s.p(*q,'legion_rosace',facing='south',part=p); s.BAIES.append(q)
for x in (-7,7): s.haut2(x,T+8,PZ1+1,'legion_banniere_chef','south'); s.haut2(x,T+12,PZ1+1,'legion_banniere_chef','south')
for x in (-14,14):
    for y in (E[1]+2,E[2]+2): s.haut2(x,y,PZ1+1,'legion_banniere_korvath' if x > 0 else 'legion_banniere_ysmera','south')
# relief de la façade : pilastres, arc du portail, grand emblème sur le pignon
for x in (-10,-5,5,10):
    s.o(x,T+1,PZ1+1,'socle','south'); s.boite(x,T+2,PZ1+1,x,E[3]+2,PZ1+1,S); s.o(x,E[3]+3,PZ1+1,'chapiteau','south')
for y in (E[1],E[2],E[3]):
    for x in (-10,-5,5,10): s.p(x,y,PZ1+1,'legion_frise')
for x,y in ((-4,T+6),(4,T+6),(-4,T+7),(4,T+7),(-3,T+8),(3,T+8),(-2,T+8),(2,T+8),(-1,T+8),(0,T+8),(1,T+8)): s.p(x,y,PZ1+1,R4)
s.o(0,T+7,PZ1+1,'tusker')
EMB = ['....X....','X..XXX..X','XX.XXX.XX','XX..X..XX','XXX.X.XXX','.XXXXXXX.','..XXXXX..','...XXX...','....X....']
for j,l in enumerate(EMB):
    for i,ch in enumerate(l):
        if ch == 'X': s.p(i-4,E[3]+13-j,PZ1+1,'sanguinite_block')
# toit de la salle
s.anneau(-NX,PZ0,NX,PZ1,E[3]+3,E[3]+3,'legion_frise')
toits.poser(s,[prisme(-NX-1,PZ0,NX+1,PZ1+1,E[3]+4,[2,1,1,1,1,1,1,1,1,1,1],forme='pignon',bouts=(False,True),axe='z',mat=TU,rive=BO,faite=False)]); toits.pignons(s,{(x,z): S for x in range(-NX,NX+1) for z in (PZ0,PZ1)},ETAGE); s.g = ETAGE
s.boite(-NX+1,E[3]+3,PZ0+1,NX-1,E[3]+3,PZ1-1,BO) if 0 else None
# créneaux des ailes
s.g = ETAGE
for k in (-1,1):
    for z in range(PZ0,PZ1+1): s.creneau(k*PX,E[3]+1,z,'east' if k > 0 else 'west',z)
    for x in range(11,PX):
        for z,f in ((PZ0,'north'),(PZ1,'south')): s.creneau(k*x,E[3]+1,z,f,x)
# fenêtres des ailes, contreforts
for k in (-1,1):
    for y in E[:3]:
        for z in (4,-2,-8,-15,-20):
            if (y,z) != (E[0],99): s.o(k*PX,y+3,z,'barreaux','east' if k > 0 else 'west',raccord=0); s.BAIES.append((k*PX,y+3,z))
        for x in (13,17): s.archere(k*x,y+3,PZ1,'south')
    for z in (1,-5,-12,-18): s.contrefort(k*(PX+1),z,'west' if k > 0 else 'east',T+1,E[2]-1)
# escaliers des ailes
def volee2(X,z0,n,F,pas,bois=BO):
    """escalier droit de n marches ; garde-corps autour de la trémie à l'étage"""
    f = 'south' if pas > 0 else 'north'; s.volee([(x,F+1+i,z0+pas*i) for i in range(n) for x in X],f,m=bois)
    for i in range(n-4,n-1):
        for x in X: s.vide(x,F+n,z0+pas*i,x,F+n,z0+pas*i)
    zi = z0+pas*(n-5)
    for i in range(n-4,n): s.o(X[0]+(1 if X[0] < 0 else -1) if abs(X[0]) < abs(X[1]) else X[1]+(1 if X[1] < 0 else -1),F+n+1,z0+pas*i,'bastingage','east' if X[0] < 0 else 'west',raccord=0)
    for x in X: s.o(x,F+n+1,zi,'bastingage','north' if pas > 0 else 'south',raccord=0)
    c = (X[0]+(1 if X[0] < 0 else -1) if abs(X[0]) < abs(X[1]) else X[1]+(1 if X[1] < 0 else -1)); s.poteau(c,F+n+1,zi)
for k in (-1,1):
    X = (k*19,k*20); volee2(X,5,7,E[0],-1); volee2(X,-14,7,E[1],-1); volee2(X,5,7,E[2],-1)
# ================================================================ la prison, sous la salle
s.g = BAS
s.boite(-19,1,-11,19,5,5,'air'); s.boite(-19,0,-11,19,0,5,PV)
for z in (-6,0):
    for x in (-16,-8,0,8,16): s.boite(x,1,z,x,5,z,R4)
for z0,z1,f,zb in ((2,5,'north',1),(-11,-8,'south',-7)):       # deux rangs de cellules, un couloir au milieu
    for x in range(-19,20):
        if x in (-19,-14,-9,-4,1,6,11,16): s.boite(x,1,min(z0,z1),x,5,max(z0,z1),S)
        if x in (-14,-9,-4,1,6,11): s.boite(x,1,zb,x,5,zb,R4)
    for x in range(-13,16):
        if (x+14)%5 == 0: continue
        if (x+14)%5 == 2:
            for p in (0,1): s.p(x,1+p,zb,'legion_cachot',facing=f,part=p,open=False,mouvement=False)
            s.boite(x,3,zb,x,5,zb,R4)
        else:
            for y in (1,2,3): s.o(x,y,zb,'barreaux',f,raccord=0)
            s.boite(x,4,zb,x,5,zb,R4)
for z in (1,-7): s.boite(-19,1,z,-14,5,z,S); s.boite(16,1,z,19,5,z,S)
s.boite(-18,1,2,-15,5,5,S); s.boite(-18,1,-11,-15,5,-8,S); s.boite(17,1,2,19,5,5,S); s.boite(17,1,-11,19,5,-8,S)
for i,x in enumerate((-13,-8,-3,2,7,12)):
    for z,f in ((5,'north'),(-11,'south')): s.o(x,1,z,'paillasse',f); s.o(x+2,2,z,'anneaux',f) if i%2 else s.o(x+3,1,z,'gamelle')
s.p(-10,1,4,'moonbloom') if 0 else None; s.c(4,1,4,'fardeaux','north') if 0 else None; s.p(9,1,-9,'croissant_lanterne'); s.p(-6,1,3,'squelette_humain',facing='north') if 0 else None
for x in (-12,-4,4,12,17): s.o(x,5,-3,'lanterne_haute')
for x in (-12,-7,-2,3,8,13):
    for z in (4,-10): s.o(x,5,z,'lanterne_haute')
s.o(-16,5,-1,'lanterne_haute'); s.o(-15,1,0,'lanterne')
s.p(15,1,-3,'legion_registre',facing='west',lit=True); s.o(17,1,-5,'paillasse','west'); s.o(18,1,-1,'rayonnage','west'); s.coffre(18,1,-3,'west','chateau'); s.o(18,1,-2,'baril'); s.haut2(18,1,-4,'legion_arsenal','west'); s.pnj(13,1,-3,'briseur_ecarlate',-90,'garde'); s.pnj(-6,1,-3,'legionnaire_de_ligne',90,'marche',.3)
# l'escalier de la prison, dans l'aile ouest
s.boite(-14,1,-10,-11,5,-2,'air') if 0 else None
s.boite(-19,1,-6,-15,5,0,'air')
s.volee([(x,1+i,-5+i) for i in range(6) for x in (-18,-17)],'south'); s.boite(-19,1,-6,-19,5,0,S); [s.boite(-18,1,-5+i,-17,i-1,-5+i,S) for i in range(2,6)]; s.boite(-18,1,1,-17,5,1,S); s.vide(-18,T,-2,-17,T,-1); s.vide(-18,5,-3,-17,5,0) if 0 else None
for z in range(-3,1): s.o(-16,T+1,z,'bastingage','east',raccord=0)
for x in (-18,-17): s.o(x,T+1,-4,'bastingage','north',raccord=0)
s.poteau(-16,T+1,-4)
# ================================================================ le donjon
KX, KZ0, KZ1 = 10, -45, -25; K = [T,16,26,36,46]; KC = (0,-35)
s.g = ETAGE
s.anneau(-KX,KZ0,KX,KZ1,T+1,K[4],S); s.anneau(-KX+1,KZ0+1,KX-1,KZ1-1,T+1,K[4],S)
for y in K[1:]: s.boite(-KX+2,y,KZ0+2,KX-2,y,KZ1-2,BO if y < K[4] else PV); s.anneau(-KX,KZ0,KX,KZ1,y,y,'legion_frise')
for x in (-KX,KX):                                              # contreforts d'angle
    for z in (KZ0,KZ1): s.boite(x-1,T+1,z-1,x+1,K[3],z+1,S) if z == KZ0 else s.boite(x+(1 if x > 0 else -1),T+1,z,x+(1 if x > 0 else -1),K[3],z+1,S)
for y in K[:4]:
    for x in (-8,8): s.archere(x,y+4,KZ0,'north'); s.o(x,y+4,KZ0+1,'archere','north'); s.BAIES.append((x,y+4,KZ0+1))
    for z in (-39,-31):
        for x,f in ((-KX,'west'),(KX,'east')): s.archere(x,y+4,z,f); s.o(x+(1 if x < 0 else -1),y+4,z,'archere',f); s.BAIES.append((x+(1 if x < 0 else -1),y+4,z))
s.anneau(-KX-1,KZ0-1,KX+1,KZ1+1,K[4]-1,K[4]-1,R4+'_dalle',type='top') if 0 else None
for x in range(-KX-1,KX+2):
    for z in range(KZ0-1,KZ1+2):
        if x in (-KX-1,KX+1) or z in (KZ0-1,KZ1+1):
            f = 'west' if x == -KX-1 else 'east' if x == KX+1 else 'north' if z == KZ0-1 else 'south'
            s.p(x,K[4],z,'legion_frise'); s.o(x,K[4]-1,z,'console',f) if (x+z)%2 and not (abs(x) == KX+1 and z in (KZ0-1,KZ1+1)) and (x,K[4]-1,z) not in s.b else None; s.creneau(x,K[4]+1,z,f,x+z)
for x in (-KX-1,KX+1):
    for z in (KZ0-1,KZ1+1): s.boite(x,K[4]+1,z,x,K[4]+4,z,R4); s.p(x,K[4]+5,z,'legion_plaque'); s.p(x,K[4]+6,z,'legion_brasero',facing='south',lit=True)
for u in (-6,0,6):                                             # pilastres et grands étendards sur les faces libres du donjon
    for y0,y1 in ((T+1,K[4]-2),):
        s.o(u,y0,KZ0-1,'socle','north'); s.boite(u,y0+1,KZ0-1,u,y1-1,KZ0-1,S); s.o(u,y1,KZ0-1,'chapiteau','north')
        if u:
            for sx,f in ((-1,'west'),(1,'east')):
                x,z = sx*(KX+1),KC[1]+u; s.o(x,y0,z,'socle',f); s.boite(x,y0+1,z,x,y1-1,z,S); s.o(x,y1,z,'chapiteau',f)
for y in (K[2]+3,K[3]+3):
    for p in range(9):
        for u in (-3,3): s.p(u+1-p%3,y+p//3,KZ0-1,'legion_voile',facing='north',part=p)
        s.p(-KX-1,y+p//3,KC[1]-1+p%3,'legion_voile',facing='west',part=p); s.p(KX+1,y+p//3,KC[1]+1-p%3,'legion_voile',facing='east',part=p)
# passages entre la salle et le donjon, de part et d'autre du trône
for x in (-7,7):
    s.vide(x-1,T+1,-26,x+1,T+4,-24); s.BAIES += [(x+i,T+j,z) for i in (-1,0,1) for j in (1,2,3,4) for z in (-24,-25,-26)]; s.boite(x-1,T+5,-24,x+1,T+5,-24,'legion_plaque')
    s.boite(x-1,T,-26,x+1,T,-24,PV)
volee2((7,8),-29,10,K[0],-1); volee2((-8,-7),-41,10,K[1],1); volee2((7,8),-29,10,K[2],-1); volee2((-8,-7),-41,10,K[3],1)
# la tour haute, sur la terrasse du donjon
ax,az = KC
s.anneau(ax-4,az-4,ax+4,az+4,K[4]+1,K[4]+13,S); s.anneau(ax-4,az-4,ax+4,az+4,K[4]+9,K[4]+9,'legion_frise'); s.vide(ax-1,K[4]+1,az+4,ax+1,K[4]+3,az+4); s.BAIES += [(ax+i,K[4]+j,az+4) for i in (-1,0,1) for j in (1,2,3)]
for x in (ax-4,ax+4):
    for z in (az-4,az+4): s.log(x,K[4]+1,z,x,K[4]+13,z)
for p in range(9):
    for d,(f,cx,cz) in dict(n=('north',ax,az-4),e=('east',ax+4,az),o=('west',ax-4,az)).items():
        u = {'north':(-1,0),'east':(0,-1),'west':(0,1)}[f]; q = (cx+u[0]*(p%3-1),K[4]+4+p//3,cz+u[1]*(p%3-1)); s.p(*q,'legion_rosace',facing=f,part=p); s.BAIES.append(q)
s.boite(ax-3,K[4]+8,az-3,ax+3,K[4]+8,az+3,BO); s.boite(ax-3,K[4]+9,az-3,ax+3,K[4]+12,az+3,'scorched_rock')
s.boite(ax-6,K[4]+13,az-6,ax+6,K[4]+13,az+6,BO)
s.pavillon(ax-6,az-6,ax+6,az+6,K[4]+14,[1,3,4,4,3,2]); s.g = ETAGE
for x in (ax-4,ax+4): s.haut2(x,K[4]+10,az+5,'legion_banniere_chef','south') if 0 else None
# ---- le puits sous le donjon
s.g = BAS
cx,cz = KC
s.creuser(-7,F0,-42,18,F0+6,-28,lambda *a: s.R.choice(['scorched_rock','scorched_rock','scarlet_ash']),.0)
s.boite(cx-3,F0,cz-3,cx+3,T+3,cz+3,'air')
for x in range(cx-4,cx+5):
    for z in range(cz-4,cz+5):
        if max(abs(x-cx),abs(z-cz)) == 4:
            for y in range(F0+6,T): s.p(x,y,z,S() if y > -2 else s.roche())
            s.p(x,T,z,R4)
for x in range(6,20):                                           # ce qui affleure, à l'est de la salle
    for z in range(-43,-26):
        for y in range(F0-1,F0+8):
            if math.sqrt((x-22.5)**2+(y-F0+2)**2+((z-cz)*.95)**2) < 12.6:
                a = math.atan2(z-cz,22.5-x); pas = math.pi/8; q = abs((a/pas+.5+.12*math.sin(y*.6))%1-.5)*pas*math.hypot(x-22.5,z-cz)
                s.p(x,y,z,'legion_paroi',veine='lisse' if q > .5 else 'noeud' if y%7 == 2 else 'veine')
vis_de_puits(s,cx,cz,T+1,F0,cage=False)
for y in range(-2,T+4): s.o(cx,y,cz,'chaine')
s.p(cx,-3,cz,'legion_fanal',facing='south',lit=True); s.log(cx-4,T+4,cz,cx+4,T+4,cz,'x') if 0 else None
for y in (T-5,T-11,T-17,T-23): pass
for x,y,z in ((-3,-2,-34),(3,-8,-36),(-3,-14,-36)): pass
s.g = ETAGE; s.log(cx,T+4,cz,cx,K[1]-1,cz); s.g = BAS
for x in range(cx-4,cx+5):                                      # garde-corps autour de la bouche ; on entre par le sud, au coin ouest
    for z in range(cz-4,cz+5):
        if max(abs(x-cx),abs(z-cz)) == 4 and not (z == cz+4 and x in (cx-3,cx-2)): s.p(x,T+1,z,R4+'_muret' if 0 else 'charred_fence')
s.o(7,F0,cz,'tabouret','east'); s.o(7,F0,cz-2,'caisse'); s.o(7,F0+1,cz-2,'lanterne'); s.p(7,F0,cz+2,'legion_codex',facing='east',lit=False)
s.o(-6,F0,-30,'caisse'); s.haut2(5,F0,-29,'legion_arsenal','north'); s.haut2(4,F0,-29,'legion_arsenal','north'); s.wagon(5,F0,-31,'north','couche'); s.coffre(-5,F0,-29,'north','chateau_tresor'); s.o(-6,F0,-33,'baril')
for x,z in ((-6,-35),(5,-40),(1,-29),(11,-29)): s.boite(x,F0,z,x,F0+1,z,'charred_fence'); s.o(x,F0+2,z,'lanterne')
# ================================================================ les pièces meublées
s.g = ETAGE
def pose(L):
    for q in L:
        x,y,z,n,f = q[:5]
        if n in ('legion_arsenal','legion_siege','legion_sentinelle','legion_banniere_chef','legion_banniere_korvath','legion_banniere_ysmera'): s.haut2(x,y,z,n,f)
        elif n in ('caisse','baril','paillasse','tabouret','gamelle','rayonnage','bassin','prisme','tapis','lanterne_haute','lanterne','console','anneaux','laize'): s.o(x,y,z,n,f)
        elif n == 'feu': s.p(x,y,z,'legion_brasero',facing=f,lit=True)
        elif n in ('carte','codex','registre','autel'): s.p(x,y,z,'legion_'+n,facing=f,lit=bool(q[5]) if len(q) > 5 else False)
        elif n == 'table': s.p(x,y,z,BO+'_dalle',type='top')
        elif n == 'butin': s.tonneau(x,y,z,'chateau')
        elif n == 'coffre': s.coffre(x,y,z,f,q[5] if len(q) > 5 else 'chateau')
        elif n == 'sceau': s.o(x,y,z,'sceau',f,signe=q[5])
        else: s.p(x,y,z,n,**(dict(facing=f) if f else {}))
def plafond(y,L,bas=0):
    for x,z in L:
        for j in range(bas): s.o(x,y-j,z,'chaine')
        s.o(x,y-bas,z,'lanterne_haute')
a = E[0]+1
# aile ouest, bas : salle des gardes ; cuisine
pose([(-12,a,5,'legion_arsenal','north'),(-13,a,5,'legion_arsenal','north'),(-14,a,5,'legion_arsenal','north'),(-13,a,-4,'table','south'),(-13,a,-5,'table','south'),(-13,a,-6,'table','south'),(-13,a+1,-4,'gamelle','south'),(-13,a+1,-6,'gamelle','south'),(-12,a,-5,'tabouret','south'),(-14,a,-4,'tabouret','south'),(-14,a,-6,'tabouret','south'),(-11,a,-9,'butin','south'),(-11,a,-10,'baril','south'),(-20,a,-8,'paillasse','east'),(-20,a,-10,'paillasse','east'),(-18,a,-11,'coffre','south'),(-17,a,-11,'caisse','south')])
pose([(-20,a,-22,'fumoir_de_campagne',None) if 0 else (-20,a,-22,'baril','east'),(-20,a,-21,'baril','east'),(-20,a+1,-22,'baril','east'),(-20,a,-19,'butin','east'),(-16,a,-23,'feu','south'),(-15,a,-23,'bassin','south'),(-17,a,-23,'caisse','south'),(-13,a,-20,'table','south'),(-13,a,-19,'table','south'),(-13,a,-21,'table','south'),(-13,a+1,-20,'gamelle','south'),(-13,a+1,-21,'gamelle','south'),(-12,a,-23,'rayonnage','south'),(-11,a,-23,'rayonnage','south'),(-20,a,-14,'caisse','east'),(-20,a,-15,'caisse','east'),(-20,a+1,-14,'caisse','south'),(-16,a,-20,'raw_sanguinite_block',None) if 0 else (-17,a,-19,'tabouret','south')])
plafond(E[1]-1,[(18,-20),(12,-10),(-15,2),(-15,-5),(-13,-9),(-15,-16),(-14,-21),(15,2),(15,-5),(15,-16),(14,-21)])
# aile est, bas : la forge ; la chambre des ordres
s.boite(12,a,4,14,a,5,R4); s.p(13,a+1,5,'feu_legion',facing='north',lit=True); s.p(12,a+1,5,R4+'_dalle',type='bottom'); s.p(14,a+1,5,R4+'_dalle',type='bottom')
s.p(13,a,1,'enclume_sanguinite',facing='east',usure=0)
pose([(16,a,5,'bassin','north'),(11,a,-9,'legion_arsenal','west') if 0 else (20,a,-3,'legion_arsenal','west'),(20,a,-4,'legion_arsenal','west'),(20,a,-5,'legion_arsenal','west'),(20,a,-7,'sanguinite_block',None),(20,a,-8,'raw_sanguinite_block',None),(20,a+1,-8,'raw_sanguinite_block',None),(19,a,-8,'raw_sanguinite_block',None),(12,a,-10,'coffre','south'),(13,a,-11,'caisse','south'),(11,a,-8,'butin','west'),(17,a,-11,'baril','south'),(18,a,-11,'baril','south'),(15,a,-2,'legion_mannequin','south') if 0 else (15,a,-2,'tabouret','south')])
pose([(15,a,-18,'carte','south',1),(16,a,-18,'carte','south',0),(15,a,-17,'tabouret','south'),(16,a,-17,'tabouret','south'),(15,a,-20,'legion_siege','south'),(20,a,-22,'rayonnage','west'),(20,a,-21,'rayonnage','west'),(20,a+1,-22,'rayonnage','west'),(20,a+1,-21,'rayonnage','west'),(12,a,-23,'codex','south',1),(20,a,-15,'legion_sentinelle','west'),(18,a+1,-23,'legion_banniere_chef','south'),(16,a+1,-23,'legion_banniere_korvath','south'),(14,a+1,-23,'legion_banniere_ysmera','south'),(12,a,-14,'caisse','south')])
# premier étage : dortoirs à l'ouest, magasins à l'est
b = E[1]+1
for z in (5,3,1,-1,-8,-10): pose([(-11,b,z,'paillasse','west'),(-12,b,z,'gamelle','west') if z in (3,-8) else (-11,b,z-1,'caisse','west')])
pose([(-20,b,-8,'legion_arsenal','east'),(-20,b,-9,'legion_arsenal','east'),(-20,b,-10,'coffre','east'),(-15,b,-4,'feu','south'),(-14,b,-4,'tabouret','south'),(-15,b,-3,'tabouret','south'),(-16,b,-4,'tabouret','south'),(-13,b,5,'baril','north')])
for z in (-14,-16,-18,-20): pose([(-11,b,z,'paillasse','west')]); [s.o(-11,b+j,z-1,'laize','south') for j in (0,1)]
pose([(-14,b,-23,'rayonnage','south'),(-13,b,-23,'rayonnage','south'),(-14,b+1,-23,'rayonnage','south'),(-15,b,-19,'table','south'),(-16,b,-19,'table','south'),(-15,b+1,-19,'gamelle','south'),(-16,b,-18,'tabouret','south'),(-15,b,-20,'tabouret','south'),(-12,b,-23,'butin','south'),(-17,b,-23,'coffre','south')])
for x,z,h in ((12,4,3),(13,5,2),(12,5,3),(14,5,2),(12,-3,2),(12,-4,3),(13,-4,1),(18,-9,2),(19,-9,3),(20,-9,3),(20,-10,3),(18,-10,2),(14,-10,1),(15,0,1),(16,0,2),(16,1,1)):
    for j in range(h): s.o(x,b+j,z,s.R.choice(['caisse','baril','caisse']),s.R.choice(['south','west']))
pose([(12,b,-9,'coffre','south'),(16,b,-10,'butin','south'),(15,b,5,'butin','north')])
bobine(s,13,b,-21,2); bobine(s,18,b,-22,3) if 0 else None; bobine(s,13,b,-15,1); pose([(16,b,-22,'legion_soie',None),(17,b,-22,'legion_soie',None),(16,b+1,-22,'legion_soie',None),(16,b,-15,'autel','south',1),(16,b,-19,'caisse','south'),(17,b,-23,'legion_banniere_ysmera','south') if 0 else (18,b,-22,'legion_soie',None),(11,b,-18,'baril','south'),(11,b,-19,'butin','south')])
plafond(E[2]-1,[(-18,-21),(-15,1),(-15,-7),(-14,-16),(-14,-21),(15,2),(15,-7),(15,-17),(15,-21)])
# second étage : trophées et invités
c = E[2]+1
s.c(-12,c,4,'lunette','west') if 0 else None
pose([(-12,c,-3,'legion_plaque',None),(-12,c,-6,'legion_plaque',None),(-12,c,0,'legion_plaque',None),(-16,c,-9,'legion_plaque',None),(-19,c,-9,'legion_plaque',None),(-14,c,5,'legion_sentinelle','north')])
s.p(-12,c+1,-3,'croissant_lanterne'); s.p(-12,c+1,-6,'crescent_crystal'); s.p(-12,c+1,0,'moon_lantern' if 0 else 'selenite_block'); s.p(-16,c+1,-9,'crescent_geode' if 0 else 'behemoth_ore'); s.p(-19,c+1,-9,'jade_lantern' if 0 else 'lunar_silver_block')
s.c(-20,c,-10,'fardeaux','east'); s.c(-14,c,-5,'voiles','south') if 0 else None; pose([(-20,c,-11,'coffre','east') if 0 else (-18,c,-11,'coffre','south'),(-16,c,-2,'tabouret','south')])
pose([(-11,c,-14,'paillasse','west'),(-11,c,-16,'rayonnage','west') if 0 else (-11,c,-17,'paillasse','west'),(-12,c,-23,'rayonnage','south'),(-13,c,-23,'rayonnage','south'),(-13,c+1,-23,'rayonnage','south'),(-16,c,-19,'legion_siege','east'),(-14,c,-19,'carte','west',0),(-20,c,-22,'butin','east'),(-20,c,-21,'baril','east'),(-18,c,-23,'legion_sentinelle','south')])
pose([(15,c,-2,'carte','south',1),(16,c,-2,'carte','south',0),(15,c,-3,'carte','south',0),(16,c,-3,'carte','south',0),(14,c,-2,'tabouret','south'),(17,c,-3,'tabouret','south'),(12,c,-9,'codex','south',1),(12,c,4,'rayonnage','west') if 0 else (13,c,5,'rayonnage','north'),(12,c,5,'rayonnage','north'),(13,c+1,5,'rayonnage','north'),(12,c+1,5,'rayonnage','north'),(20,c,-9,'coffre','west'),(20,c,-10,'baril','west')])
s.haut2(14,c,5,'legion_longue_vue','north') if 0 else None
pose([(11,c,-14,'paillasse','east') if 0 else (12,c,-23,'paillasse','south'),(14,c,-23,'paillasse','south'),(16,c,-23,'paillasse','south'),(13,c,-23,'caisse','south'),(15,c,-23,'caisse','south'),(15,c,-18,'feu','south'),(14,c,-18,'tabouret','south'),(15,c,-17,'tabouret','south'),(12,c,-15,'butin','south'),(18,c,-23,'legion_arsenal','south')])
plafond(E[3]-1,[(17,-1),(-18,6),(12,6),(-15,1),(-15,-7),(-14,-16),(-14,-21),(15,2),(15,-7),(15,-17),(15,-21)])
# le donjon : salle du puits, conseil de guerre, archives, appartement
d = K[0]+1
for x,z in ((-6,-41),(6,-41),(-6,-29)): s.boite(x,d,z,x,d+1,z,R4) if 0 else s.boite(x,d,z,x,K[1]-1,z,'legion_pilier',facing='south')
pose([(-8,d,-43,'legion_arsenal','south'),(-7,d,-43,'legion_arsenal','south'),(4,d,-43,'butin','south'),(5,d,-43,'baril','south'),(-8,d,-36,'legion_sentinelle','east'),(-8,d,-34,'legion_sentinelle','east'),(0,d,-43,'autel','south',1),(2,d,-43,'legion_sentinelle','south'),(-2,d,-43,'legion_sentinelle','south')])
plafond(K[1]-1,[(6,-38),(-6,-35),(5,-30),(0,-41),(-4,-29)],3)
d = K[1]+1
for x in range(-3,4):
    for z in (-36,-35,-34): pose([(x,d,z,'carte','south',(x+z)%5 == 0)])
for x in (-3,-1,1,3): pose([(x,d,-33,'tabouret','south'),(x,d,-37,'tabouret','south')])
pose([(5,d,-35,'legion_siege','west') if 0 else (-5,d,-35,'legion_siege','east'),(-3,d,-43,'rayonnage','south'),(-2,d,-43,'rayonnage','south'),(3,d,-43,'rayonnage','south'),(2,d,-43,'rayonnage','south'),(0,d,-43,'codex','south',1),(5,d,-27,'coffre','north'),(4,d,-27,'butin','north'),(-7,d+1,-27,'legion_banniere_korvath','north'),(-5,d+1,-27,'legion_banniere_chef','north'),(-3,d+1,-27,'legion_banniere_ysmera','north'),(0,d,-27,'legion_sentinelle','north'),(6,d,-42,'registre','west',1)])
for z in range(-41,-27): pose([(0,d,z,'tapis','south')]) if z > -32 or z < -38 else None
plafond(K[2]-1,[(0,-35),(-4,-30),(4,-40),(-3,-40),(4,-30),(-6,-34)],3)
d = K[2]+1
for x in (-4,-1,2,5):
    for z in (-38,-37,-33,-32): 
        for j in (0,1,2): s.o(x,d+j,z,'rayonnage','east' if z%2 else 'west')
pose([(-8,d,-30,'rayonnage','east'),(-8,d,-31,'rayonnage','east'),(-8,d+1,-31,'rayonnage','east'),(-8,d+1,-30,'rayonnage','east'),(0,d,-41,'registre','south',1),(-3,d,-41,'codex','south',0),(3,d,-41,'codex','south',1),(0,d,-40,'tabouret','north'),(-5,d,-27,'coffre','north'),(-4,d,-27,'butin','north'),(2,d,-28,'carte','south',0),(2,d,-29,'tabouret','south')])
plafond(K[3]-1,[(0,-35),(-3,-29),(3,-41),(-3,-41),(4,-29),(6,-33)],3)
d = K[3]+1; s.o(-6,d,-43,'lanterne')
pose([(0,d,-42,'paillasse','south'),(1,d,-42,'paillasse','south'),(-1,d,-43,'caisse','south'),(2,d,-43,'caisse','south'),(0,d+2,-43,'legion_banniere_chef','south'),(-4,d,-35,'carte','east',1),(-5,d,-35,'legion_siege','east'),(4,d,-43,'legion_arsenal','south'),(5,d,-43,'legion_sentinelle','south'),(5,d,-27,'rayonnage','north'),(4,d,-27,'rayonnage','north'),(4,d+1,-27,'rayonnage','north'),(5,d+1,-27,'rayonnage','north'),(0,d,-27,'coffre','north','chateau_tresor'),(-3,d,-27,'coffre','north','chateau_tresor') if 0 else (-3,d,-27,'butin','north'),(1,d,-35,'feu','south'),(1,d,-33,'tabouret','south'),(-8,d,-29,'legion_sentinelle','east'),(3,d,-38,'codex','west',0)])
for x in range(-2,3):
    for z in range(-40,-36): pose([(x,d,z,'tapis','east')])
plafond(K[4]-1,[(0,-32),(-4,-39),(4,-39),(4,-30),(-4,-30)],3)
d = K[4]+1
s.haut2(0,d,-37,'legion_longue_vue','north'); pose([(3,d,-32,'baril','west'),(-3,d,-32,'coffre','east'),(-3,d,-37,'carte','south',1),(2,d,-38,'legion_siege','south')]); plafond(K[4]+7,[(0,-35)])
# ================================================================ tours de la haute cour
s.g = BAS
H = {}
for x in (-1,1):
    H[x] = tour_ronde(s,x*21,10,4,[(x*17,T,11),(x*25,T,11)],y0=T,sens=(x,-1),tourne=True)          # on traverse la tour pour passer derrière
    tour_ronde(s,x*TX,TZ0,3,[(x*26,T,TZ0+1)] if 0 else [(x*(TX-1),T,TZ0+4)],y0=T,sens=(-x,-1))
# ================================================================ la basse cour
WX, WZ0, WZ1 = 46, -18, 46; s.g = JARDIN
TOURS = [(-WX+1,WZ1-1),(WX-1,WZ1-1),(-24,WZ1-1),(24,WZ1-1),(-WX+1,WZ0),(WX-1,WZ0)]
pres = lambda x,z: any(math.hypot(x-a,z-b) <= 4.4 for a,b in TOURS) or abs(x) <= 6 and z >= WZ1-4 or abs(x) <= TX
for x in range(-WX+3,WX-2):
    for z in range(WZ0+1,WZ1-2):
        if abs(x) <= TX+1 and z <= TZ1+1: continue
        if (x,0,z) not in s.b: s.p(x,0,z,s.R.choices(['scarlet_ash',PV,'scorched_rock'],[7,1,1.2])[0])
s.g = BAS
mur(s,-WX,WZ1,WX,WZ1,'south',lambda x,z: any(math.hypot(x-a,z-b) <= 4.4 for a,b in TOURS) or abs(x) <= 6 and z >= WZ1-4)
for k,f in ((-1,'west'),(1,'east')): mur(s,k*WX,WZ0,k*WX,WZ1-3,f,pres)
for k in (-1,1): mur(s,min(k*(TX+1),k*WX),WZ0-2,max(k*(TX+1),k*WX),WZ0-2,'north',lambda x,z: any(math.hypot(x-a,z-b) <= 4.4 for a,b in TOURS) or abs(x) <= TX)
chatelet(s,WZ1-24,'chateau',INVISIBLES); s.g = BAS
for k in (-1,1):
    s.boite(min(7*k,10*k),1,WZ1-3,max(7*k,10*k),3,WZ1-3,S); s.boite(min(7*k,10*k),4,WZ1-3,max(7*k,10*k),4,WZ1-3,PV); s.boite(min(7*k,9*k),1,WZ1-4,max(7*k,9*k),3,WZ1-4,S) if 0 else None
    s.volee([(k*(15-i),1+i,WZ1-3) for i in range(4)],'east' if k < 0 else 'west'); s.p(k*11,4,WZ1-3,PV); s.boite(k*11,1,WZ1-3,k*11,3,WZ1-3,S)
    for x in range(7,12): s.o(k*x,5,WZ1-3,'bastingage','north',raccord=0)
def ouv(a,b):
    """portes d'une tour sur le chemin de ronde : cases de paroi qui touchent une courtine"""
    o = []
    for x,z in ((a-4,b),(a+4,b),(a,b-4),(a,b+4)):
        X,Z = x+(x > a)-(x < a),z+(z > b)-(z < b)
        if s.b.get((X,4,Z),('',))[0] == PV and (X,5,Z) not in s.b: o.append((x,4,z))
    return o
for a,b in TOURS: tour_ronde(s,a,b,1 if abs(a) == 24 else 2,ouv(a,b),y0=4,sens=(1,1) if abs(a) == 24 else (1 if a > 0 else -1,1 if b > 0 else -1),tourne=abs(a) == 24)
# bâtiments de la cour : écurie à l'ouest, caserne à l'est
s.g = ETAGE
def halle(x0,z0,x1,z1,ouvert):
    """longue halle de bois ; ouvert : le côté sans mur"""
    s.fondation(x0,z0,x1,z1,3)
    for x in range(x0,x1+1,5):
        for z in (z0,z1): s.log(x,1,z,x,4,z)
    for z in (z0,z1): s.log(x0,5,z,x1,5,z,'x')
    for x in (x0,x1): s.boite(x,1,z0,x,5,z1,BO); s.log(x,1,z0,x,4,z0); s.log(x,1,z1,x,4,z1)
    zc = z0 if ouvert == 'south' else z1
    s.boite(x0+1,1,zc,x1-1,4,zc,BO)
    for x in range(x0,x1+1,5): s.log(x,1,zc,x,4,zc); s.log(x,5,z0+1,x,5,z1-1,'z')
    toits.poser(s,[prisme(x0-1,z0-1,x1+1,z1+1,6,[1,1,1,1,1,1],forme='pignon',axe='x',mat=TU,rive=BO,faite=False)]); toits.pignons(s,{(x,z): BO for x in (x0,x1) for z in range(z0,z1+1)},ETAGE); s.g = JARDIN
halle(-42,20,-27,28,'south')
for i,x in enumerate((-37,-32)): s.boite(x,1,21,x,1,25,'charred_fence'); s.boite(x,2,21,x,2,21,'charred_fence'); s.p(x,2,25,'charred_fence')
for x in (-40,-35,-30): s.o(x,1,21,'bassin'); s.o(x+1,1,21,'baril')
s.pnj(-39,1,24,'cavalier_de_bronze',0,'Veille'); s.pnj(-34,1,24,'cavalier_de_bronze',0,'Veille',.5); s.pnj(-29,1,24,'tusker',0,'tusker.repos')
for x in (-37,-32): s.o(x,4,25,'lanterne_haute')
halle(27,20,42,28,'south')
for x in (28,30,33,35,38,40): s.o(x,1,21,'paillasse','south')
s.coffre(41,1,22,'west','chateau'); s.tonneau(41,1,23,'chateau'); s.haut2(41,1,25,'legion_arsenal','west'); s.haut2(41,1,26,'legion_arsenal','west')
for x in (32,33,34): s.p(x,1,25,BO+'_dalle',type='top'); s.o(x,2,25,'gamelle') if x != 33 else None
for x in (32,34): s.o(x,1,24,'tabouret'); s.o(x,1,26,'tabouret')
for x in (32,37): s.o(x,4,25,'lanterne_haute')
# la place d'armes
s.g = JARDIN
for x,z in ((-10,24),(10,24),(-10,34),(10,34),(-20,20),(20,20),(-22,36),(22,36),(-36,6),(36,6),(-36,-8),(36,-8),(-38,36),(38,36)): s.boite(x,1,z,x,2,z,'charred_fence'); s.o(x,3,z,'lanterne')
for k in (-1,1):
    for z in (26,32): s.boite(k*7-1,0,z-1,k*7+1,1,z+1,R4); s.boite(k*7,2,z,k*7,5,z,'legion_pilier',facing='south'); s.p(k*7,3,z,R4); s.p(k*7,4,z,R4); s.p(k*7,6,z,'legion_plaque'); s.p(k*7,7,z,'legion_fanal',facing='south',lit=True); s.haut2(k*7,3,z+1,'legion_banniere_chef','south')
for i,x in enumerate((-18,-16,-14)): s.pnj(x,1,30,'legionnaire_de_ligne',90,'garde',i*.2); s.pnj(x,1,32,'legionnaire_de_ligne',90,'garde',i*.3)
for i,x in enumerate((14,16,18)): s.pnj(x,1,30,'legionnaire_de_ligne',-90,'garde',i*.2); s.pnj(x,1,32,'legionnaire_de_ligne',-90,'garde',i*.3)
s.pnj(-11,1,31,'briseur_ecarlate',-90,'garde'); s.o(-40,1,38,'baliste','west') if 0 else None
s.tente(-37,-2,6,garnie=1); s.tente(32,-2,6,garnie=2); s.g = JARDIN; s.p(-36,1,8,'legion_brasero',facing='south',lit=True); s.p(36,1,9,'legion_brasero',facing='south',lit=True); s.o(-37,1,9,'tabouret'); s.o(37,1,10,'tabouret'); s.tas(39,1,14,1,('raw_sanguinite_block',),2)
for x,z in ((-39,12),(-38,12),(-39,13)): s.o(x,1,z,'caisse')
s.pnj(-3,1,WZ1+7,'legionnaire_de_ligne',0,'garde'); s.pnj(3,1,WZ1+7,'legionnaire_de_ligne',0,'garde'); s.pnj(-4,T+1,12,'legionnaire_de_ligne',0,'garde'); s.pnj(4,T+1,12,'legionnaire_de_ligne',0,'garde')
for x,z in ((-14,11),(14,11),(-25,-6),(25,-6),(-25,-30),(25,-30),(-15,-47),(15,-47),(-25,4),(25,4)): s.boite(x,T+1,z,x,T+2,z,'charred_fence'); s.o(x,T+3,z,'lanterne')
s.perce |= {q for q in s.b if q[2] == -24 and q[1] > E[3] and s.b[q][1] != TOIT}          # le donjon dépasse, exprès
s.barils('chateau',24); BAT = s.fini(); PARCELLE = (-WX-2,TZ0-7,WX+2,WZ1+8); DEPART = (0,1,WZ1+7)
def rue(sol):
    r = random.Random(4); o = {}
    for z in range(20,WZ1+26):
        for x in range(-6,7):
            q = abs(x-1.4*math.sin((z-WZ1-8)*.2)*(z > WZ1+8))
            if q < 2.6 or q < 4 and r.random() < .5: o[x,z] = r.choices([PV,'scorched_rock'],[4,1])[0]
    return o
DEDANS = [(-PX,T,PZ0,PX,E[3]-1,PZ1),(-NX,T,PZ0,NX,E[3]+3,PZ1),(-KX,T,KZ0,KX,K[4]-1,KZ1),(ax-4,K[4],az-4,ax+4,K[4]+8,az+4),(-19,0,-11,19,5,5)]
OUVERT = getattr(s,'VENT',[])+[(-8,F0,-43,19,T-1,-27)]+[(-42,0,20,-27,5,28),(27,0,20,42,5,28)]
TERRASSES = [(-TX,T,TZ0,TX,T+4,TZ1),(-PX,E[3],PZ0,PX,E[3]+4,PZ1),(-KX-1,K[4],KZ0-1,KX+1,K[4]+5,KZ1+1),(-WX,4,WZ0-3,WX,9,WZ1+4)]+s.VOL
BAIES = s.BAIES+[(x,y,z) for x in (-8,-7) for y in range(K[4]-2,K[4]+3) for z in range(-41,-30)]+[(k*x,y,z) for k in (-1,1) for x in (19,20) for y in range(E[3]-2,E[3]+3) for z in range(-2,6)]
PIECES = {'salle du trône': (0,T+1,3), 'gardes': (-13,T+1,1), 'cuisine': (-15,T+1,-17), 'forge': (16,T+1,0), 'ordres': (18,T+1,-18), 'dortoir': (-14,E[1]+1,2), 'chambrée': (-17,E[1]+1,-14) if 0 else (-13,E[1]+1,-18), 'magasin': (14,E[1]+1,-7), 'soie': (16,E[1]+1,-17), 'trophées': (-14,E[2]+1,-8), 'hôte': (-14,E[2]+1,-16), 'cartes': (14,E[2]+1,0), 'invités': (13,E[2]+1,-19), 'prison': (0,1,-3), 'puits (bord)': (-2,T+1,-30), 'fond du puits': (0,F0,-31), 'conseil': (5,K[1]+1,-32) if 0 else (4,K[1]+1,-39), 'archives': (0,K[2]+1,-30), 'appartement': (0,K[3]+1,-30), 'haut du donjon': (0,K[4]+1,-29), 'vigie': (0,K[4]+1,-34)}
BUTS = {'trône': (1,T+4,-21), 'place d’armes': (0,1,30), 'écurie': (-35,1,26), 'caserne': (36,1,24), 'chemin de ronde': (-20,5,WZ1-1), 'chemin de ronde est': (WX-1,5,20), 'chemin de ronde ouest': (-WX+1,5,20), 'porte': (0,6,WZ1), 'toit de l’aile ouest': (-15,E[3]+1,-5), 'toit de l’aile est': (15,E[3]+1,-5), 'arrière': (0,T+1,-48)}
SITES = [dict(nom='Plateau', naturel=lambda p: lambda x,z: 1.4*math.sin(x*.09+1)*math.cos(z*.08)+2.5*lisse((-z-50)/14))]
VUES = [('Entrée',.4,.4,1.25),('Façade',0,.2,1.15),('Est',1.4,.35,1.2),('Arrière',2.8,.4,1.25),('Ouest',-1.2,.35,1.2),('Dessus',0,1.45,1.35)]
