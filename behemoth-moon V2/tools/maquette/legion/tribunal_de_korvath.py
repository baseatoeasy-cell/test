"""Le Tribunal de Korvath : une arène ronde sous des gradins, les chenils et les geôles dans l'anneau, le siège du juge au nord. On entre par le sud."""
from legion.style import *
from legion.pieces import *
TITRE, SOUS, METIER = 'Le Tribunal de Korvath', 'Korvath, le Bourreau Écarlate', None
FICHE = fiche("Korvath, seul au milieu, un genou à terre, appuyé sur son marteau. Autour, sous les gradins : quatre Molosses, un Titan, un dresseur, une dizaine de gardes.",
  "le siège du juge, tout en haut, face à l’arène. Il est neuf. Korvath ne s’y est jamais assis.",
  "le greffier a rouvert le registre à la même page. Le dernier nom inscrit est celui de Korvath, et la peine est écrite de sa main : « à genoux, jusqu’à ce qu’il appelle ».",
  "Les Chroniques disent qu’il attend sur sa pierre, un genou à terre : voici où, et pourquoi. À ajouter si tu valides : il s’est jugé lui-même. Rien d’autre ne change.")
s = Fort(17); INVISIBLES = {}
def S(x=0,y=9,z=0): return s.R.choices([R4,PV],[9,1.4 if y < 3 else .5])[0]
RA = 16; d_ = lambda x,z: math.hypot(x,z)
GR = lambda d: 5 if d < 19 else 6 if d < 21 else 7 if d < 23 else 8        # hauteur du gradin
sud = lambda x,z: abs(x) <= 3 and z > 0; nord = lambda x,z: abs(x) <= 8 and z < 0
s.g = BAS
for x in range(-29,30):
    for z in range(-29,30):
        d = d_(x,z)
        if d > 27.4: continue
        s.boite(x,-4,z,x,-1,z,'scorched_rock')
        if d <= RA-.4: s.p(x,0,z,R4 if 14 <= d < 15.1 or 6.6 <= d < 7.5 else 'legion_bordage' if False else s.R.choices([PV,'scorched_rock'],[12,1])[0]); continue
        s.p(x,0,z,PV)
        if d < 17.6: s.boite(x,1,z,x,5,z,S); s.p(x,6,z,R4+'_dalle',type='bottom')                # mur de l'arène
        elif d < 25:                                            # l'anneau, sous les gradins
            h = GR(d); s.boite(x,5,z,x,h,z,'scorched_rock'); s.p(x,h,z,PV if d%2 > .9 else BO)
        else:
            s.boite(x,1,z,x,9,z,S); s.p(x,5,z,'legion_frise') if d > 26.4 else None; s.p(x,10,z,'legion_frise' if d > 26.4 else PV)
            if d > 26.4:
                if (x+z)%2 == 0: s.p(x,11,z,R4); s.o(x,12,z,'merlon',vers(x,z))
                else: s.p(x,11,z,R4+'_dalle',type='bottom')
# marches de deux hauteurs entre les gradins : une demi-marche au pied de chaque rang
for x in range(-26,27):
    for z in range(-26,27):
        d = d_(x,z)
        for lim in (19,21,23):
            if lim-1 <= d < lim and any(d_(x+i,z+j) >= lim for i,j in ((1,0),(-1,0),(0,1),(0,-1))): s.p(x,GR(d)+1,z,BO+'_dalle',type='bottom')
        if 24 <= d < 25 and any(d_(x+i,z+j) >= 25 for i,j in ((1,0),(-1,0),(0,1),(0,-1))): s.p(x,9,z,BO+'_dalle',type='bottom')
# contreforts dehors
for t in range(0,360,15):
    x,z = round(28.2*math.cos(math.radians(t))),round(28.2*math.sin(math.radians(t)))
    if abs(x) < 10 and abs(z) > 20: continue
    f = OPP[vers(x,z)]; s.boite(x,-4,z,x,0,z,R4); s.contrefort(x,z,f,1,8)
# ---------------------------------------------------------------- l'entrée, au sud
s.boite(-4,0,14,4,0,31,PV); s.boite(-4,1,24,4,5,30,S); s.vide(-2,1,14,2,6,30); s.boite(-4,1,15,-3,5,24,S); s.boite(3,1,15,4,5,24,S)
for x in range(-2,3):
    for z in range(15,31): s.p(x,6,z,R4 if z < 25 else S())
for x in range(-4,5):                                           # au-dessus du passage : les gradins continuent
    for z in range(15,25):
        d = d_(x,z)
        if 17.6 <= d < 25: s.boite(x,6,z,x,max(7,GR(d)),z,'scorched_rock'); s.p(x,max(7,GR(d)),z,PV)
        elif d < 17.6: s.boite(x,6,z,x,7,z,S()); s.p(x,8,z,R4+'_dalle',type='bottom')
for x in range(-2,3): s.p(x,5,29,'legion_plaque') if abs(x) < 2 else None
s.boite(-2,1,29,-2,5,29,R4); s.boite(2,1,29,2,5,29,R4); s.boite(-1,4,29,1,5,29,'legion_plaque'); herse(s,-1,1,29,'south',True,INVISIBLES)
s.boite(-2,1,16,-2,5,16,R4); s.boite(2,1,16,2,5,16,R4); s.boite(-1,4,16,1,5,16,'legion_plaque'); herse(s,1,1,16,'north',True,INVISIBLES)
for z in (19,22,26): s.o(-2,3,z,'lanterne','east') if 0 else s.o(-2,5,z,'lanterne_haute'); s.o(2,5,z,'lanterne_haute')
# deux massifs carrés de part et d'autre, qui penchent un peu vers l'intérieur
s.g = ETAGE
for k in (-1,1):
    for y in range(0,19):
        r = 3 if y < 6 else 2.5 if y < 13 else 2; cx = 7*k
        for x in range(cx-3,cx+4):
            for z in range(25,32):
                if max(abs(x-cx),abs(z-28)) <= r: s.p(x,y,z,S(x,y,z)) if y%6 != 5 else s.p(x,y,z,'legion_frise')
    for x in range(cx-3,cx+4):
        for z in range(25,32):
            s.boite(x,-4,z,x,-1,z,'scorched_rock')
            if max(abs(x-cx),abs(z-28)) == 3: s.marche(x,6,z,R4,{(0,1):'north',(0,-1):'south',(1,0):'west',(-1,0):'east'}[(0,1 if z > 28 else -1) if abs(z-28) == 3 else (1 if x > cx else -1,0)])
    s.boite(cx-1,19,27,cx+1,19,29,R4); s.p(cx,20,28,'scarlet_magma'); s.p(cx,21,28,'feu_legion',facing='south',lit=True) if 0 else s.p(cx,21,28,'legion_brasero',facing='south',lit=True)
    for x,z in ((cx-1,27),(cx+1,27),(cx-1,29),(cx+1,29)): s.o(x,20,z,'merlon','south')
    for i,y in enumerate((8,)): 
        for p in range(2): s.p(cx,y+p,31,'legion_banniere_korvath',facing='south',part=p); s.p(cx-1,y+p,31,'legion_banniere_korvath',facing='south',part=p); s.p(cx+1,y+p,31,'legion_banniere_korvath',facing='south',part=p)
    s.o(cx,3,32,'lanterne'); s.o(cx,2,32,'console')
s.boite(-4,6,28,4,8,30,S); s.boite(-4,9,28,4,9,30,'legion_frise'); s.boite(-4,10,28,4,10,30,PV); s.o(0,7,31,'tusker')
for x in range(-4,5): s.creneau(x,11,30,'south',x)
# ---------------------------------------------------------------- le tribunal, au nord
s.g = BAS
s.boite(-8,1,-27,8,5,-14,S); s.vide(-3,1,-15,3,5,-14) if 0 else None
for x in range(-8,9):
    for z in range(-27,-13):
        if d_(x,z) < 15.7: s.b.pop((x,1,z),None); s.vide(x,1,z,x,12,z)
        else: s.vide(x,6,z,x,14,z); s.p(x,5,z,PV)
for i in range(5):
    for x in range(-3,4): s.vide(x,1+i,-13-i,x,9,-13-i); s.boite(x,1,-13-i,x,i,-13-i,R4) if i else None; s.marche(x,1+i,-13-i,R4,'north')
for x in (-4,4):                                                # rampants de l'escalier
    for i in range(5): s.boite(x,1,-13-i,x,2+i,-13-i,R4) if d_(x,-13-i) < 18.4 else None
    s.p(x,3,-13,'legion_plaque'); s.p(x,4,-13,'legion_brasero',facing='south',lit=True)
for x in list(range(-8,-4))+list(range(5,9)): 
    z = next(z for z in range(-14,-27,-1) if d_(x,z) >= 15.7); s.o(x,6,z,'bastingage','south',raccord=0)
s.boite(-8,6,-18,-8,9,-27,S) if 0 else None
# le mur du fond et le grand marteau
s.g = ETAGE
s.boite(-9,-4,-29,9,-1,-27,'scorched_rock'); s.boite(-9,0,-29,9,5,-27,S)
for y in range(6,24):
    w = 9 if y < 12 else 8 if y < 17 else 7 if y < 20 else 5
    s.boite(-w,y,-28,w,y,-27,S)
    for x in (-w,w): s.p(x,y,-26,R4) if y < 20 else None
for w,y in ((9,12),(8,17),(7,20),(5,24)):
    for x in range(-w,w+1): s.p(x,y,-28,'legion_frise') if y == 24 else s.p(x,y,-27,R4)
    if y < 24: s.o(-w,y,-27,'merlon','south'); s.o(w,y,-27,'merlon','south')
for x in range(-5,6): s.creneau(x,25,-28,'south',x)
s.boite(0,9,-26,0,16,-26,'charred_log',axis='y'); s.boite(-4,17,-26,4,20,-26,'legion_plaque'); s.boite(-3,18,-26,3,19,-26,'sanguinite_block'); s.boite(-5,17,-26,-5,20,-26,'sanguinite_block'); s.boite(5,17,-26,5,20,-26,'sanguinite_block'); s.p(0,21,-26,'legion_plaque'); s.boite(-4,17,-25,4,17,-25,R4+'_dalle',type='top') if 0 else None
for x in (-6,-3,3,6):
    s.haut2(x,9,-26,'legion_banniere_korvath','south')
for x in (-7,7): s.boite(x,6,-26,x,8,-25,R4); s.p(x,9,-25,'legion_brasero',facing='south',lit=True); s.p(x,9,-26,R4)
# le siège vide, sur trois marches, et le pupitre du greffier
s.boite(-2,6,-25,2,6,-24,R4); s.boite(-1,7,-25,1,7,-25,R4); s.boite(-1,8,-26,1,8,-26,R4); 
for x in range(-2,3): s.marche(x,6,-23,R4,'north')
for x in (-1,0,1): s.marche(x,7,-24,R4,'north')
s.haut2(0,8,-25,'legion_siege','south'); s.p(-1,8,-25,'legion_prisme',facing='south'); s.p(1,8,-25,'legion_prisme',facing='south')
s.p(-4,6,-20,'legion_registre',facing='south',lit=True); s.o(-4,6,-22,'tabouret'); s.p(4,6,-20,'legion_codex',facing='south',lit=False); s.o(5,6,-23,'rayonnage','south'); s.o(6,6,-23,'rayonnage','south'); s.o(5,7,-23,'rayonnage','south')
for z in range(-22,-17): s.o(0,6,z,'tapis','south')
s.coffre(-6,6,-24,'south','korvath'); s.haut2(-7,6,-22,'legion_sentinelle','east'); s.haut2(7,6,-22,'legion_sentinelle','west')
s.pnj(-4,6,-21,'graveur_des_sceaux',0,'graveur.attente')
# ---------------------------------------------------------------- quatre obélisques à feu, aux diagonales
for a in (45,135,225,315):
    ox,oz = round(21.5*math.cos(math.radians(a))),round(21.5*math.sin(math.radians(a)))
    for y in range(6,21):
        r = 1 if y < 17 else 0
        for x in range(ox-1,ox+2):
            for z in range(oz-1,oz+2):
                if y < 14 or (abs(x-ox)+abs(z-oz) <= 1 and y < 18): s.p(x,y,z,'legion_frise' if y == 13 else S(x,y,z))
    s.p(ox,18,oz,'scarlet_magma'); s.p(ox,19,oz,'legion_brasero',facing='south',lit=True)
    for i,j in ((1,0),(-1,0),(0,1),(0,-1)): s.o(ox+i,18,oz+j,'merlon',vers(i,j)); s.b.pop((ox+i,19,oz+j),None)
    for y in range(19,21): [s.b.pop((x,y,z),None) for x in range(ox-1,ox+2) for z in range(oz-1,oz+2) if (x,z) != (ox,oz) or y == 20]
    s.g = JARDIN; f = OPP[vers(ox,oz)] if 0 else ('north' if oz > 0 else 'south'); s.haut2(ox,9,oz+(-2 if oz > 0 else 2),'legion_banniere_korvath',f); s.g = ETAGE
# ---------------------------------------------------------------- montées aux gradins : deux escaliers dans l'anneau, au sud
s.g = BAS
for k in (-1,1):
    for z in (20,21):
        s.volee([(k*(5+i),1+i,z) for i in range(7)],'east' if k > 0 else 'west')
        for i in range(7): s.boite(k*(5+i),1,z,k*(5+i),i,z,'scorched_rock') if i > 1 else None
    s.vide(min(4*k,3*k),1,18,max(4*k,3*k),3,21); s.BAIES += [(3*k,y,z) for y in (1,2,3) for z in range(18,22)]; s.boite(min(4*k,3*k),4,17,max(4*k,3*k),4,22,R4) if 0 else None
    s.vide(min(5*k,4*k),4,20,max(5*k,4*k),5,21) if 0 else None
# ---------------------------------------------------------------- l'anneau : cloisons, chenils, geôles, salle de garde
bague = [(x,z) for x in range(-25,26) for z in range(-25,26) if 17.6 <= d_(x,z) < 25]
def cloison(a,porte=True):
    """mur rayonnant à l'angle a (degrés, 0 : est, 90 : sud), avec un passage de deux au milieu"""
    for x,z in bague:
        t = (math.degrees(math.atan2(z,x))-a+180)%360-180; e = d_(x,z)*math.sin(math.radians(t))
        if abs(e) <= .75 and abs(t) < 60:
            if porte and 20 <= d_(x,z) < 22.6: s.boite(x,4,z,x,4,z,R4); s.BAIES += [(x,y,z) for y in (1,2,3)]
            else: s.boite(x,1,z,x,4,z,S)
for a in (28,-28,152,208): cloison(a)
for a in (-62,242): cloison(a,False) if 0 else cloison(a)
def baie(x0,z0,f):                                              # herse sur l'arène
    herse(s,x0,1,z0,f,False)
# chenils : est et ouest, trois herses sur l'arène
for k in (-1,1):
    for z0 in (-6,-1,4):
        X = [x for x in range(15,19) if 15.6 <= d_(x,z0) < 17.6]
        for z in (z0-1,z0,z0+1):
            for x in range(14,20):
                if 15.6 <= d_(x,z) < 17.6: s.vide(k*x,1,z,k*x,3,z); s.BAIES += [(k*x,y,z) for y in (1,2,3)]
        xh = max(x for z in (z0-1,z0,z0+1) for x in range(14,20) if 15.6 <= d_(x,z) < 17.6)
        for z in (z0-1,z0,z0+1): s.p(k*xh,4,z,'legion_plaque')
        herse(s,k*xh,1,z0-1 if k < 0 else z0+1,'west' if k < 0 else 'east') if 0 else herse(s,k*xh,1,(z0+1 if k > 0 else z0-1),'east' if k > 0 else 'west',False)
    for z in (-4,1,6):                                          # bat-flancs entre les loges
        for x in range(18,22):
            if 17.6 <= d_(x,z) < 22: s.boite(k*x,1,z,k*x,2,z,'charred_fence') if 0 else s.boite(k*x,1,z,k*x,1,z,R4)
    for z in (-7,-2,3): s.o(k*20,1,z,'gamelle')
    s.o(k*23,1,-8,'bassin'); s.haut2(k*24,1,0,'legion_arsenal','west' if k > 0 else 'east'); s.o(k*23,4,-3,'lanterne_haute'); s.o(k*23,4,5,'lanterne_haute'); s.p(k*24,1,3,'raw_sanguinite_block') if 0 else s.o(k*24,1,3,'baril'); s.tonneau(k*24,1,-4,'korvath'); s.o(k*24,3,-6,'anneaux','west' if k > 0 else 'east') if d_(24,-6) < 25 and d_(25,-6) >= 25 else None
s.pnj(20,1,-5,'molosse_de_garde_de_korvath',-90,'garde'); s.pnj(20,1,0,'molosse_de_garde_de_korvath',-90,'garde',.6); s.pnj(-20,1,4,'molosse_de_garde_de_korvath',90,'garde',.3); s.pnj(-20,1,-1,'molosse_de_garde_de_korvath',90,'garde',.8); s.pnj(22,1,3,'legionnaire_de_ligne',-90,'garde')
# geôles au nord-ouest, armurerie au nord-est
for i,a in enumerate((222,232)):
    pass
A = lambda r,a: (round(r*math.cos(math.radians(a))),round(r*math.sin(math.radians(a))))
def pose(r,a,n,f=None,**k):
    x,z = A(r,a)
    if (x,1,z) not in s.b: s.o(x,1,z,n,f or OPP[vers(x,z)],**k); return (x,1,z)
for a in (212,218,224,230,236):                                 # geôles : barreaux, paillasse, anneaux
    pose(24,a,'paillasse' if a%4 else 'gamelle')
for x,z in bague:
    d,t = d_(x,z),math.degrees(math.atan2(z,x))%360
    if 211 < t < 239 and 22 <= d < 23 and (x,1,z) not in s.b: s.boite(x,1,z,x,4,z,'charred_fence') if 0 else None
for y in (1,2,3,4):                                             # la cage : des barreaux, un poteau à l'angle, une porte
    s.log(-17,y,-12,-17,y,-12)
    for x in (-20,-19,-18): s.o(x,y,-12,'barreaux','south',raccord=0)
    for z in range(-18,-12):
        if z != -15 or y > 2: s.o(-17,y,z,'barreaux','east',raccord=0)
        else: s.p(-17,y,z,'legion_cachot',facing='east',part=y-1,open=False,mouvement=False)
s.o(-21,2,-14,'anneaux','east'); s.o(-14,1,-17,'tabouret')
for x in (-9,9): s.boite(x,1,-26,x,5,-26,S)
for a in (-32,-36,-40): x,z = A(24,a); s.haut2(x,1,z,'legion_arsenal','west')
for a in (-45,-50): x,z = A(24,a); s.haut2(x,1,z,'legion_arsenal','south')
x,z = A(22,-36); s.p(x,1,z,'enclume_sanguinite',facing='east',usure=0); s.p(x-1,1,z-2,'sanguinite_block'); x,z = A(18.6,-40); s.o(x,1,z,'caisse'); pose(18.6,-50,'caisse'); pose(18.6,-55,'baril')
x,z = A(23.4,-57); s.coffre(x,1,z,'south','korvath'); x,z = A(23.4,238); s.coffre(x,1,z,'south','korvath')
for a in (-34,-48,214,228,40,60,75,105,120,140): x,z = A(21,a); s.o(x,4,z,'lanterne_haute') if (x,4,z) not in s.b else None
# salles de garde au sud-est et au sud-ouest : tables, paillasses
for k in (0,1):
    M = lambda a: a if not k else 180-a
    for a in (34,40,46,52): pose(24,M(a),'paillasse')
    x,z = A(20.4,M(44)); s.p(x,1,z,'legion_carte',facing='south',lit=False); 
    for i,j in ((1,0),(0,1)): s.o(x+(i if not k else -i),1,z+j,'tabouret')
    x,z = A(24,M(60)); s.coffre(x,1,z,'north','korvath'); pose(24,M(64),'baril'); pose(18.6,M(36),'caisse'); x,z = A(18.6,M(52)); s.tonneau(x,1,z,'korvath') if (x,1,z) not in s.b else None
    x,z = A(18.7,M(60)); s.o(x,1,z,'brasero',lit=True) if (x,1,z) not in s.b else None
# ---------------------------------------------------------------- l'arène
s.p(0,0,0,'veille_de_korvath',facing='south',lit=True); s.pnj(0,1,0,'korvath',0,'korvath.agenouille',2.)
for a in range(0,360,45):                                       # le cercle : huit marques de pierre claire autour de lui
    x,z = A(7,a); s.p(x,0,z,'legion_plaque')
for a in range(20,360,40):
    x,z = A(11+s.R.random()*3,a); s.p(x,0,z,'scorched_rock')
s.pnj(-1,1,33,'legionnaire_de_ligne',0,'garde'); s.pnj(2,1,33,'legionnaire_de_ligne',0,'garde',.4); s.pnj(-4,1,34,'briseur_ecarlate',0,'garde')
for x,z in ((-4,36),(4,36),(-11,33),(11,33)): s.boite(x,1,z,x,2,z,'charred_fence'); s.o(x,3,z,'lanterne')
s.barils('korvath',8); BAT = s.fini(); PARCELLE = (-30,-31,30,37); DEPART = (0,1,37)
def rue(sol):
    r = random.Random(4); o = {}
    for z in range(29,52):
        for x in range(-7,8):
            d = abs(x-1.4*math.sin((z-37)*.2)*(z > 37))
            if d < 2.4 or d < 4 and r.random() < .5: o[x,z] = r.choices([PV,'scorched_rock'],[3,1])[0]
    return o
DEDANS = []
OUVERT = [(-27,0,-27,27,5,27)]; TERRASSES = [(-27,0,-29,27,11,31),(-15,1,-15,15,12,15)]
BAIES = s.BAIES
PIECES = {'arène': (0,1,8), 'garde sud-est': (17,1,16), 'garde sud-ouest': (-17,1,16), 'chenil est': (22,1,1), 'chenil ouest': (-22,1,1), 'geôles': (-16,1,-14), 'armurerie': (16,1,-14)}
BUTS = {'tribunal': (0,6,-20), 'gradin est': (24,9,3), 'gradin ouest': (-24,9,3), 'porte': (0,1,24)}
SITES = [dict(nom='Plaine de cendre', naturel=lambda p: lambda x,z: 1.4*math.sin(x*.1+1)*math.cos(z*.09)), dict(nom='Pente', naturel=lambda p: lambda x,z: -.12*z)]
VUES = [('Entrée',.4,.45,1.25),('Façade',0,.2,1.1),('Est',1.4,.45,1.2),('Tribunal',2.9,.5,1.1),('Ouest',-1.2,.45,1.2),('Dessus',0,1.45,1.35)]
