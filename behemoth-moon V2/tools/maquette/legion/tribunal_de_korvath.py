"""Le Bastion de Korvath : une grande arène ronde sous des gradins raides, l'anneau des chenils et des geôles, le mur du marteau au nord. On entre par le sud, entre deux pylônes."""
from legion.style import *
from legion.pieces import *
TITRE, SOUS, METIER = 'Le Bastion de Korvath', 'Korvath, le Bourreau Écarlate', None
FICHE = fiche("Korvath, seul au milieu, un genou à terre : c’est ici qu’il attend les ordres du Chef. Tout le reste est là pour t’empêcher d’arriver jusqu’à lui : des levées de soldats devant la porte, dans l’anneau et sur les gradins, et les Molosses derrière les herses.",
  "son siège, tout en haut, face à l’arène. Il est neuf : Korvath attend debout ou un genou à terre, jamais assis.",
  "le scribe a relu le dernier ordre reçu du château. Il tient en un mot : « attends ».",
  "Les Chroniques disent qu’il attend sur sa pierre, un genou à terre : voici où. C’est sa base. Il y garde ses troupes et ses Molosses jusqu’au prochain ordre.")
s = Fort(17); INVISIBLES = {}; d_ = lambda x,z: math.hypot(x,z)
def S(x=0,y=9,z=0): return s.R.choices([R4,PV],[9,1.4 if y < 3 else .5])[0]
RA, RM, RG, RE = 26, 28, 39, 43                                 # arène ; mur de l'arène ; gradins jusque-là ; mur du dehors
HA = 9                                                          # plafond de l'anneau
GR = lambda d: 10+max(0,int((min(d,38.9)-RM)//2))
TOP = 24
ang = lambda x,z: math.degrees(math.atan2(z,x))%360
nord = lambda x,z: abs(x) <= 14 and z < 0
s.g = BAS
for x in range(-45,46):
    for z in range(-45,46):
        d = d_(x,z)
        if d > RE+.4: continue
        s.boite(x,-5,z,x,-1,z,'scorched_rock')
        if d <= RA-.4:
            g = 'scarlet_magma' if 23.7 <= d < 24.7 and not (abs(x) <= 6 or abs(z) <= 2) else R4 if 7.4 <= d < 8.4 or 15.4 <= d < 16.4 or 22.6 <= d < 23.7 or (d > 8 and min(abs(ang(x,z)%45),45-ang(x,z)%45)*d*math.pi/180 < .55) else s.R.choices([PV,'scorched_rock'],[13,1])[0]
            s.p(x,0,z,g)
            if d > RA-1.35 and abs(x) > 7 and abs(z) > 12 and s.R.random() < .75: pique(s,x,1,z)
            continue
        s.p(x,0,z,PV)
        if d < RM:
            s.boite(x,1,z,x,11,z,S); s.p(x,6,z,'legion_frise') if d < RA+.6 else None
            s.p(x,12,z,R4) if (x+z)%2 else s.p(x,12,z,R4+'_dalle',type='bottom')
            if (x+z)%2 and d < RA+.7: s.o(x,13,z,'fleche')
        elif d < RG:
            h = GR(d); s.boite(x,HA,z,x,h-1,z,'scorched_rock'); s.p(x,h,z,PV if int(d)%2 else BO)
        else:
            s.boite(x,1,z,x,TOP,z,S)
            if d > RE-.6: s.p(x,6,z,'legion_frise'); s.p(x,15,z,'legion_frise')
            s.p(x,TOP,z,'legion_frise' if d > RE-.6 or d < RG+.9 else PV)
            if d > RE-.6:
                if (x+z)%2 == 0: s.p(x,TOP+1,z,R4); s.p(x,TOP+2,z,R4); s.o(x,TOP+3,z,'fleche')
                else: s.p(x,TOP+1,z,R4+'_dalle',type='bottom')
for x in range(-41,42):                                         # une demi-marche au pied de chaque rang
    for z in range(-41,42):
        d = d_(x,z)
        if RM <= d < RG and any(d_(x+i,z+j) < RG and GR(d_(x+i,z+j)) == GR(d)+1 for i,j in ((1,0),(-1,0),(0,1),(0,-1))): s.p(x,GR(d)+1,z,BO+'_dalle',type='bottom')
for t in range(0,360,10):                                       # contreforts du dehors
    x,z = round((RE+1.4)*math.cos(math.radians(t))),round((RE+1.4)*math.sin(math.radians(t)))
    if abs(x) < 22 and abs(z) > 30: continue
    f = OPP[vers(x,z)]; s.boite(x,-5,z,x,0,z,R4); s.contrefort(x,z,f,1,14)
# grands étendards et lanternes au-dessus du dernier rang
for a in range(0,360,15):
    if 240 <= a <= 300 or 70 <= a <= 110: continue
    ca,sa = math.cos(math.radians(a)),math.sin(math.radians(a)); r = next(r/4 for r in range(170,120,-1) if d_(round(r/4*ca),round(r/4*sa)) < RG); x,z = round(r*ca),round(r*sa); f = OPP[vers(x,z)]
    b = (x-DV[f][0],20,z-DV[f][2])
    if b in s.b and d_(b[0],b[2]) >= RG:
        if a%30: s.o(x,19,z,'console',f); s.o(x,20,z,'lanterne')
        else: s.haut2(x,19,z,'legion_banniere_korvath',f)
# ---------------------------------------------------------------- l'entrée : deux pylônes, un passage long et haut
s.boite(-6,-5,24,6,-1,50,'scorched_rock'); s.boite(-6,0,24,6,0,50,PV); s.boite(-6,1,38,6,14,50,S); s.vide(-3,1,24,3,9,50)
s.boite(-5,1,27,-4,9,38,S); s.boite(4,1,27,5,9,38,S); s.boite(-5,10,26,5,10,38,R4)
for x in range(-5,6):
    for z in range(26,39):
        d = d_(x,z)
        if RM <= d < RG: h = GR(d); s.boite(x,10,z,x,max(10,h-1),z,'scorched_rock'); s.p(x,max(11,h),z,PV if int(d)%2 else BO)
for z in (25,37,49):                                            # arcs et dents de herse relevée
    for y in range(1,10): s.p(-3,y,z,R4); s.p(3,y,z,R4)
    s.boite(-2,9,z,2,9,z,'legion_plaque'); s.marche(-2,8,z,R4,'west',True); s.marche(2,8,z,R4,'east',True)
    for x in (-1,0,1): s.o(x,8,z,'barreaux','south',raccord=0)
for z in (30,43): s.o(-1,9,z,'lanterne_haute'); s.o(1,9,z,'lanterne_haute')
s.g = ETAGE
for k in (-1,1):
    cx,cz = 14*k,45
    for y in range(-5,49):
        r = 7 if y < 3 else 6.5 if y < 14 else 5.5 if y < 30 else 4.5
        for x in range(cx-7,cx+8):
            for z in range(cz-7,cz+8):
                m = max(abs(x-cx),abs(z-cz))
                if m <= r: s.p(x,y,z,'scorched_rock' if y < 0 else 'legion_frise' if y in (13,29,44) and m > r-1 else S(x,y,z))
        for (yy,rr) in ((3,7),(14,6),(30,5)):
            if y == yy:
                for x in range(cx-rr,cx+rr+1):
                    for z in range(cz-rr,cz+rr+1):
                        i,j = x-cx,z-cz
                        if max(abs(i),abs(j)) == rr: s.marche(x,y,z,R4,'north' if j == rr else 'south' if j == -rr else 'west' if i == rr else 'east')
    for x in range(cx-4,cx+5):
        for z in range(cz-4,cz+5):
            if max(abs(x-cx),abs(z-cz)) == 4: s.p(x,49,z,R4) if (x+z)%2 else s.p(x,49,z,R4+'_dalle',type='bottom')
            if max(abs(x-cx),abs(z-cz)) == 4 and (x+z)%2: s.o(x,50,z,'fleche')
    s.boite(cx-2,49,cz-2,cx+2,50,cz+2,R4); s.boite(cx-1,51,cz-1,cx+1,51,cz+1,'scarlet_magma')
    for i in (-1,0,1): s.p(cx+i,52,cz,'feu_legion',facing='south',lit=True)
    s.p(cx,52,cz-1,'feu_legion',facing='south',lit=True); s.p(cx,52,cz+1,'feu_legion',facing='south',lit=True)
    for y in (17,22): etendard(s,cx-3,y,cz+6,'south'); etendard(s,cx+3,y,cz+6,'south')
    for x in (cx-4,cx,cx+4): s.haut2(x,8,cz+7,'legion_banniere_korvath','south')
    s.boite(cx-1,5,cz+7,cx+1,5,cz+7,R4); s.p(cx,6,cz+7,'legion_brasero',facing='south',lit=True)
s.boite(-7,15,42,7,18,49,S); s.boite(-7,18,42,7,18,49,'legion_frise'); s.boite(-7,19,42,7,19,49,PV)
for x in range(-7,8): s.creneau(x,20,49,'south',x)
s.o(0,12,51,'tusker'); s.o(-2,12,51,'tusker'); s.o(2,12,51,'tusker'); s.boite(-4,10,51,4,10,51,'legion_frise') if 0 else None; rosace(s,0,14,50,'south')
# ---------------------------------------------------------------- le tribunal et le mur du marteau, au nord
s.g = BAS; PT = 9
s.boite(-15,-5,-47,15,-1,-24,'scorched_rock')
for x in range(-15,16):
    for z in range(-42,-22):
        if d_(x,z) >= RA-.4: s.vide(x,1,z,x,30,z); s.boite(x,0,z,x,PT-1,z,S); s.p(x,PT,z,PV if (x+z)%5 else R4)
for i in range(PT):
    z = -24-i
    for x in range(-5,6): s.vide(x,1,z,x,20,z); s.boite(x,0,z,x,i,z,R4); s.marche(x,1+i,z,R4,'north')
    for x in (-6,6): s.vide(x,1,z,x,14,z); s.boite(x,0,z,x,3+i,z,R4); s.o(x,4+i,z,'fleche') if i%2 == 0 else None
for x in (-6,6): s.p(x,3,-23,'legion_plaque'); s.boite(x,0,-23,x,2,-23,R4); s.p(x,4,-23,'feu_legion',facing='south',lit=True)
for x in list(range(-14,-6))+list(range(7,15)):
    z = next(z for z in range(-22,-43,-1) if d_(x,z) >= RA-.4); s.o(x,PT+1,z,'bastingage','south',raccord=0)
    if x in (-11,11): s.boite(x,PT-2,z+1,x,PT-1,z+1,R4) if 0 else None
s.g = ETAGE
for k in (-1,1): s.boite(15*k,1,-42,15*k,19,-30,S); s.boite(15*k,20,-42,15*k,20,-30,'legion_frise')
s.boite(-18,-5,-48,18,-1,-43,'scorched_rock')
for y in range(0,53):
    w = 18 if y < 24 else 16 if y < 34 else 13 if y < 44 else 9
    s.boite(-w,y,-47,w,y,-43,S)
    for x in range(-w,w+1,6 if w != 9 else 9): s.p(x,y,-42,R4) if abs(x) not in (0,) or y > 44 else None
    if y in (23,33,43,52): s.boite(-w,y,-47,w,y,-43,'legion_frise')
for w,w2,y in ((18,16,24),(16,13,34),(13,9,44)):
    for x in list(range(-w,-w2))+list(range(w2+1,w+1)): s.o(x,y,-43,'merlon','south'); s.o(x,y,-47,'merlon','north')
for x in range(-9,10): s.creneau(x,53,-43,'south',x); s.creneau(x,53,-47,'north',x)
s.boite(-2,53,-46,2,54,-44,R4); s.boite(-1,55,-45,1,55,-45,'scarlet_magma')
for x in (-1,0,1): s.p(x,56,-45,'feu_legion',facing='south',lit=True)
# le marteau : manche de trois, tête de dix-neuf
s.boite(-1,18,-42,1,33,-42,'charred_log',axis='y'); s.boite(-1,18,-41,1,18,-41,'legion_plaque'); s.boite(-1,26,-41,1,26,-41,'legion_plaque')
s.boite(-9,34,-42,9,42,-42,'legion_plaque'); s.boite(-8,35,-42,8,41,-42,'sanguinite_block'); s.boite(-9,34,-41,-7,42,-41,'legion_plaque'); s.boite(7,34,-41,9,42,-41,'legion_plaque'); s.boite(-2,36,-41,2,40,-41,'legion_plaque'); s.boite(-1,37,-41,1,39,-41,'sanguinite_block'); s.boite(-1,43,-42,1,44,-42,'legion_plaque')
for x in (-12,-6,6,12):
    if abs(x) == 6: s.boite(x,1,-42,x,33,-42,R4)
for x in (-9,9): etendard(s,x,20,-42,'south'); etendard(s,x,15,-42,'south')
for x in (-15,15): etendard(s,x-(1 if x > 0 else -1)*0,24,-42,'south') if 0 else None
# son siège, neuf, sur sept marches
s.g = BAS
for j in range(4):
    for x in range(-6+j,7-j):
        for z in range(-41,-36+0-j+1): s.p(x,PT+1+j,z,R4)
        s.marche(x,PT+1+j,-35-j,R4,'north')
    for k in (-1,1): s.boite(k*(6-j),PT+1+j,-41,k*(6-j),PT+1+j,-36-j,R4)
s.boite(-1,PT+5,-41,1,PT+7,-41,R4); s.haut2(0,PT+5,-40,'legion_siege','south')
for x in (-2,2): s.boite(x,PT+5,-41,x,PT+10,-41,R4); s.o(x,PT+11,-41,'fleche'); s.o(x,PT+5,-40,'prisme','south')
s.boite(-6,PT+1,-42,6,PT+4,-42,R4); s.boite(-2,PT+5,-42,2,PT+8,-42,R4)
for x in (-9,9): braise(s,x,PT+1,-38,3)
s.p(-8,PT+1,-31,'legion_registre',facing='south',lit=True); s.o(-8,PT+1,-33,'tabouret'); s.p(8,PT+1,-31,'legion_codex',facing='south',lit=False)
for x in (10,11,12): s.o(x,PT+1,-41,'rayonnage','south'); s.o(x,PT+2,-41,'rayonnage','south')
for x in (-14,14): s.haut2(x,PT+1,-36,'legion_sentinelle','east' if x < 0 else 'west'); s.haut2(x,PT+1,-40,'legion_sentinelle','east' if x < 0 else 'west')
s.coffre(-12,PT+1,-41,'south','korvath'); s.coffre(-10,PT+1,-41,'south','korvath') if 0 else None
s.pnj(-8,PT+1,-32,'graveur_des_sceaux',0,'graveur.attente')
levee(s,-12,PT+1,-33,'mage'); levee(s,12,PT+1,-33,'mage')
# ---------------------------------------------------------------- l'anneau : cloisons, chenils, geôles, salles de garde
bague = [(x,z) for x in range(-39,40) for z in range(-39,40) if RM <= d_(x,z) < RG and not (abs(x) <= 5 and z > 0) and not (abs(x) <= 15 and z < 0)]
def cloison(a):
    for x,z in bague:
        t = (ang(x,z)-a+180)%360-180; e = d_(x,z)*math.sin(math.radians(t))
        if abs(e) <= 1 and abs(t) < 60:
            if 32 <= d_(x,z) < 35.6: s.boite(x,5,z,x,HA-1,z,R4); s.BAIES += [(x,y,z) for y in (1,2,3,4)]
            else: s.boite(x,1,z,x,HA-1,z,S)
for a in (25,335,155,205): cloison(a)
A = lambda r,a: (round(r*math.cos(math.radians(a))),round(r*math.sin(math.radians(a))))
libre = lambda x,z,y=1: (x,y,z) not in s.b and (x,y-1,z) in s.b and RM <= d_(x,z) < RG
def pose(r,a,n,f=None,**k):
    x,z = A(r,a)
    if libre(x,z): s.o(x,1,z,n,f or OPP[vers(x,z)],**k); return True
for k in (-1,1):                                                # chenils : trois herses de chaque côté, sur l'arène
    for z0 in (-8,0,8):
        X = [x for x in range(22,30) for z in (z0-1,z0,z0+1) if RA-.4 < d_(x,z) < RM]
        for z in (z0-1,z0,z0+1):
            for x in range(20,30):
                if RA-.4 < d_(x,z) < RM: s.vide(k*x,1,z,k*x,3,z); s.BAIES += [(k*x,y,z) for y in (1,2,3)]
        xh = max(X)
        for z in (z0-1,z0,z0+1): s.p(k*xh,4,z,'legion_plaque'); s.boite(k*xh,1,z,k*xh,3,z,'air') if 0 else None
        herse(s,k*xh,1,(z0+1 if k > 0 else z0-1),'east' if k > 0 else 'west',False)
        s.o(k*(min(X)-1),6,z0,'tusker','west' if k > 0 else 'east') if (k*min(X),6,z0) in s.b else None
    for z in (-4,4):
        for x in range(28,35):
            if RM <= d_(x,z) < 35: s.p(k*x,1,z,R4); s.p(k*x,2,z,'charred_fence')
    for z in (-9,1,9): s.o(k*33,1,z,'gamelle')
    levee(s,k*31,1,-7,'bete'); levee(s,k*31,1,7,'bete'); s.o(k*36,1,-11,'bassin'); s.haut2(k*38,1,0,'legion_arsenal','west' if k > 0 else 'east'); s.haut2(k*38,1,1,'legion_arsenal','west' if k > 0 else 'east')
    for z in (-10,-3,4,11): s.o(k*35,HA-1,z,'lanterne_haute')
    s.tonneau(k*37,1,-6,'korvath'); s.o(k*37,1,-5,'baril'); s.p(k*37,1,6,'raw_sanguinite_block'); s.p(k*37,1,7,'ossements') if 0 else None
s.pnj(30,1,-10,'molosse_de_garde_de_korvath',-90,'garde'); s.pnj(30,1,1,'molosse_de_garde_de_korvath',-90,'garde',.6); s.pnj(-30,1,9,'molosse_de_garde_de_korvath',90,'garde',.3); s.pnj(-30,1,-1,'molosse_de_garde_de_korvath',90,'garde',.8)
# geôles au nord-ouest : des cages entre des piles
for cx,cz in ((-30,-19),(-25,-25)):
    for y in range(1,HA):
        for x in range(cx-2,cx+3):
            for z in range(cz-2,cz+3):
                if max(abs(x-cx),abs(z-cz)) != 2 or not RM <= d_(x,z) < RG: continue
                if abs(x-cx) == abs(z-cz): s.log(x,y,z,x,y,z)
                elif x == cx+2 and z == cz and y < 3: s.p(x,y,z,'legion_cachot',facing='east',part=y-1,open=False,mouvement=False)
                elif y < 6: s.o(x,y,z,'barreaux',vers(x-cx,z-cz),raccord=0)
                elif y == 6: s.p(x,y,z,R4)
    s.o(cx-1,1,cz-1,'paillasse','south'); s.o(cx,1,cz+1,'gamelle'); s.pnj(cx,1,cz,'croissant_voyageur_2' if cx == -30 else 'lancier_jade_nu',-90,'repos',.3); s.o(cx,5,cz,'lanterne_haute') if 0 else None
levee(s,*(lambda q: (q[0],1,q[1]))(A(33,214)),'ligne'); pose(37.5,216,'tabouret'); pose(37.5,232,'caisse'); pose(37.5,235,'baril')
x,z = A(37.6,240); s.coffre(x,1,z,'south','korvath')
# forge au nord-est
x,z = A(36,-40); s.boite(x-1,1,z-1,x+1,1,z,R4); s.p(x,2,z-1,'feu_legion',facing='south',lit=True); x,z = A(32,-42); s.p(x,1,z,'enclume_sanguinite',facing='east',usure=0)
for a in (-31,-34): x,z = A(37.4,a); s.haut2(x,1,z,'legion_arsenal','west')
for a in (-52,-55): x,z = A(37.4,a); s.haut2(x,1,z,'legion_arsenal','south')
pose(30,-55,'caisse'); pose(30,-58,'caisse'); pose(29.5,-34,'baril'); x,z = A(29.6,-50); s.p(x,1,z,'sanguinite_block'); x,z = A(37.6,-60); s.coffre(x,1,z,'south','korvath'); levee(s,*(lambda q: (q[0],1,q[1]))(A(33,-33)),'briseur')
for a in (-32,-44,-56,212,224,237,33,45,57,123,135,147,66,114): x,z = A(33.5,a); s.o(x,HA-1,z,'lanterne_haute') if (x,HA-1,z) not in s.b else None
for a in range(0,360,7):                                         # lanternes sur les deux murs de l'anneau
    for r0,pas,sens in ((38.9,-.25,1),(28.1,.25,-1)):
        if (a//7)%2 == (sens > 0): continue
        ca,sa = math.cos(math.radians(a)),math.sin(math.radians(a)); q = next((c for i in range(8) for c in [(round((r0+pas*i)*ca),round((r0+pas*i)*sa))] if libre(*c,1) or c in bague),None)
        if not q: continue
        f = OPP[vers(*q)] if sens > 0 else vers(*q); b = (q[0]-DV[f][0],3,q[1]-DV[f][2])
        if all((q[0],y,q[1]) not in s.b for y in (2,3,4,5)) and b in s.b and s.b[b][0] in (R4,PV): s.o(q[0],3,q[1],'console',f); s.o(q[0],4,q[1],'lanterne')
# salles de garde au sud : montées aux gradins, tables, levées
for k in (-1,1):
    s.vide(min(4*k,5*k),1,33,max(4*k,5*k),4,37); s.BAIES += [(x*k,y,z) for x in (4,5) for y in (1,2,3,4) for z in range(33,38)]
    monte2(s,(30,31),8*k,14,0,k,garde=False,axe='x')
    for i in range(9,14): s.p(k*(8+i),GR(d_(8+i,32))+1,32,'charred_fence') if (k*(8+i),GR(d_(8+i,32))+1,32) not in s.b else None
    M = lambda a: a if k > 0 else 180-a
    for a in (31,35,39): pose(37.6,M(a),'paillasse')
    pose(37.6,M(43),'caisse'); pose(37.6,M(46),'baril'); x,z = A(37.6,M(28)); s.coffre(x,1,z,'west' if k > 0 else 'east','korvath') if libre(x,z) else None
    x,z = A(33.5,M(38)); s.p(x,1,z,'legion_carte',facing='south',lit=False); s.o(x+k,1,z,'tabouret'); s.o(x,1,z+1,'tabouret')
    levee(s,*(lambda q: (q[0],1,q[1]))(A(30.5,M(33))),'ligne'); pose(29.4,M(29),'brasero',lit=True)
# levées sur les gradins : ceux qui tirent d'en haut
for a in (20,160,212,328):
    x,z = A(37.6,a); y = GR(d_(x,z))+1; s.b.pop((x,y,z),None); levee(s,x,y,z,'vigie')
for a in (38,142):
    x,z = A(37.6,a); y = GR(d_(x,z))+1; s.b.pop((x,y,z),None); s.o(x,y,z,'baliste',OPP[vers(x,z)])
# ---------------------------------------------------------------- l'arène
s.p(0,0,0,'veille_de_korvath',facing='south',lit=True); s.pnj(0,1,0,'korvath',0,'korvath.agenouille',2.)
for a in range(0,360,45): x,z = A(7,a+22); s.p(x,0,z,'legion_plaque')
for i,(a,h) in enumerate(((45,7),(135,4),(225,8),(315,3))):     # quatre piles brisées : de quoi s'abriter
    x,z = A(16,a)
    for u in range(-1,2):
        for w in range(-1,2): s.boite(x+u,1,z+w,x+u,max(1,h+s.R.randint(-2,1)),z+w,R4)
    for u in range(-2,3):
        for w in range(-2,3):
            if max(abs(u),abs(w)) == 2 and abs(u) != abs(w): s.marche(x+u,1,z+w,R4,OPP[vers(u,w)])
    s.p(x+3,1,z+1,R4+'_dalle',type='bottom'); s.p(x-3,1,z-1,PV+'_dalle',type='bottom')
# ---------------------------------------------------------------- l'avenue
s.g = JARDIN
for z in range(52,78):
    for k in (-1,1):
        s.p(k*9,0,z,R4); s.p(k*9,1,z,R4 if z%4 else 'legion_plaque')
        if z%4 == 2: s.boite(k*9,1,z,k*9,2,z,R4); s.o(k*9,3,z,'fleche')
        elif z%2: pique(s,k*9,2,z)
for k in (-1,1):
    for z in (56,66): gibet(s,k*13,z,'west' if k > 0 else 'east') if 0 else gibet(s,k*13,z,'east' if k > 0 else 'west')
    for z in (54,64,74): braise(s,k*6,1,z,2)
    s.boite(k*9-1,1,78,k*9+1,3,80,R4); s.boite(k*9-1,4,78,k*9+1,4,80,'legion_frise'); s.boite(k*9,5,79,k*9,8,79,R4); s.p(k*9,9,79,'legion_plaque'); s.p(k*9,10,79,'feu_legion',facing='south',lit=True); s.haut2(k*9,2,81,'legion_banniere_korvath','south')
    levee(s,k*7,1,69,'ligne'); levee(s,k*7,1,59,'briseur' if k > 0 else 'ligne')
s.pnj(-3,1,60,'briseur_ecarlate',0,'garde'); s.pnj(3,1,70,'legionnaire_de_ligne',0,'garde'); s.pnj(-4,1,72,'legionnaire_de_ligne',0,'garde',.4); s.pnj(5,1,55,'legionnaire_de_ligne',0,'garde',.7); s.pnj(20,1,16,'legionnaire_de_ligne',0,'garde') if 0 else None
s.pnj(-14,1,61,'titan_de_korvath',0,'garde'); s.pnj(14,1,61,'titan_de_korvath',0,'garde',.6)
s.barils('korvath',10); BAT = s.fini(); PARCELLE = (-46,-49,46,82); DEPART = (0,1,82)
def rue(sol):
    r = random.Random(4); o = {}
    for z in range(48,100):
        for x in range(-9,10):
            d = abs(x-1.4*math.sin((z-82)*.2)*(z > 82))
            if d < 4 or d < 6 and r.random() < .5: o[x,z] = r.choices([PV,'scorched_rock'],[3,1])[0]
    return o
DEDANS = []
OUVERT = [(-39,0,-39,39,HA,39)]; TERRASSES = [(-44,0,-48,44,60,52),(-26,1,-26,26,14,26)]
BAIES = s.BAIES
PIECES = {'arène': (0,1,8), 'garde sud-est': (22,1,22), 'garde sud-ouest': (-22,1,22), 'chenil est': (34,1,3), 'chenil ouest': (-34,1,3), 'geôles': A(33,218)[:1]+(1,)+A(33,218)[1:], 'forge': A(33,-48)[:1]+(1,)+A(33,-48)[1:]}
BUTS = {'tribunal': (0,PT+1,-34), 'siège': (0,PT+5,-39), 'gradin est': (38,16,4), 'gradin ouest': (-38,16,4), 'porte': (0,1,40), 'avenue': (0,1,65)}
SITES = [dict(nom='Plaine de cendre', naturel=lambda p: lambda x,z: 1.4*math.sin(x*.1+1)*math.cos(z*.09)), dict(nom='Pente', naturel=lambda p: lambda x,z: -.08*z)]
VUES = [('Entrée',.4,.4,1.25),('Façade',0,.2,1.1),('Est',1.4,.45,1.2),('Tribunal',2.9,.5,1.1),('Ouest',-1.2,.45,1.2),('Dessus',0,1.45,1.35)]
