"""La grande fosse : trois gradins taillés dans la roche, des rampes de bois sur pilotis, des grues à contrepoids, et ce qu'il y a au fond. On arrive par le sud."""
from legion.style import *
from legion.pieces import leve_ici
TITRE, SOUS, METIER = 'La Grande Fosse', 'Légion écarlate', None
FICHE = fiche("En haut, une quinzaine de soldats, un Briseur contremaître, un Graveur et deux Tuskers. Au premier gradin, deux Légionnaires. Plus bas, plus personne.",
  "le fond. Les dernières pioches y sont posées en rang, face à quelque chose de lisse et de sombre qu’elles n’ont pas rayé.",
  "le dernier contremaître a laissé son carnet ouvert au pied de la paroi. À la même page, l’ordre du Chef : « Creusez encore. »",
  "La plus profonde des fouilles de la Légion. Rien ne dit ce qu’elle a touché, et personne n’en est sûr. Dans le jeu, les veines battront lentement, et plus lentement encore quand un joueur approche.")
s = Fort(91)
R0, R1, R2 = 22, 17, 12; N1, N2, N3 = -8, -16, -25            # rayons des bords, blocs de sol des gradins
ong = lambda a, k: .9*math.sin(3*a+k)+.7*math.sin(5*a+2.1*k)+.4*math.sin(9*a+k*3.3)
def rayon(y, a):
    """bord du vide à la hauteur y : la paroi fuit un peu en montant"""
    r, k, b = (R0,0,N1) if y > N1 else (R1,1,N2) if y > N2 else (R2,2,N3)
    return r+ong(a,k)*.8+.3                 # parois droites : une corniche piégerait le joueur
CX, CY, CZ, CR = 0, -27, -19, 16.3                             # le centre de ce qui affleure
boule = lambda x,y,z: math.sqrt((x-CX)**2+(y-CY)**2+(z-CZ)**2)-CR
s.g = BAS
creux = set()
def battement(x,y,z):
    """les veines montent du fond vers le sommet, comme des méridiens"""
    a = math.atan2(x-CX,z-CZ)+.10*math.sin(y*.55); pas = math.pi/9; k = abs((a/pas+.5)%1-.5)*pas*math.hypot(x-CX,z-CZ)
    return 'lisse' if k > .5 else 'noeud' if (y*7+round(a/pas)*5)%11 == 0 else 'veine'
for x in range(-26,27):
    for z in range(-26,27):
        a, d = math.atan2(z,x), math.hypot(x,z)
        for y in range(N3+1,1):
            if d < rayon(y,a) and boule(x,y,z) > 0: creux.add((x,y,z))
def paroi_roche(x,y,z):
    b = (y+round(1.5*math.sin(x*.18+z*.13)))%11
    if b == 3: return s.R.choice(['scarlet_ash','scarlet_ash','scorched_rock'])
    if b == 7 and y > -20: return s.R.choices(['ember_vein','scorched_rock','deep_sanguinite_ore'],[3,8,1])[0]
    return s.R.choices(['scorched_rock','scarlet_ash','ember_vein','deep_sanguinite_ore'],[95,2,1,1])[0]
for q in creux:
    s.p(*q,'air')
    for dx,dy,dz in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
        v = (q[0]+dx,q[1]+dy,q[2]+dz)
        if v in creux or v in s.b or v[1] > 0: continue
        x,y,z = v
        if boule(*v) <= 0: s.p(*v,'legion_paroi',veine=battement(*v))
        elif dy == -1: s.p(*v,s.R.choices(['scorched_rock',PV if y > N2 else 'scarlet_ash','scarlet_ash'],[8,1,1.5])[0])
        else: s.p(*v,paroi_roche(*v))
vide_ = lambda x,z,y: (x,y,z) in creux
def bord(y):
    """les cases de sol qui longent le vide au niveau de marche y"""
    o = set()
    for x in range(-27,28):
        for z in range(-27,28):
            if vide_(x,z,y-1) or (y < 1 and not vide_(x,z,y)): continue
            if boule(x,y-1,z) <= 0: continue
            if any(vide_(x+i,z+j,y-1) for i in (-1,0,1) for j in (-1,0,1)): o.add((x,z))
    return o
# ---------------------------------------------------------------- les rampes sur pilotis
def pilotis(x,z,h):
    """un poteau du dessous du plancher jusqu'au sol"""
    y = h
    while (x,y,z) in creux and y > N3-1: s.log(x,y,z,x,y,z); y -= 1
def plancher(x0,z0,x1,z1,y):
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            if (x,y,z) in creux or y == 0: s.p(x,y,z,BO)
ECARTE = set()
def ecarte(x0,z0,x1,z1): ECARTE.update((x,z) for x in range(x0,x1+1) for z in range(z0,z1+1))
# du bord au premier gradin, à l'est, vers le sud
plancher(18,-7,24,-5,0); plancher(18,-7,24,-5,-1); ecarte(17,-7,26,-5)
s.volee([(x,-j,-4+j) for j in range(7,-1,-1) for x in (18,19)],'north'); s.vide(18,1,-7,24,3,-5)
for z,h in ((-7,-1),(-5,-1),(-2,-3),(1,-6)): pilotis(17,z,h+1); pilotis(20,z,h+1) if z > -6 else None; s.log(18,h-(z > -5),z,19,h-(z > -5),z,'x') if z < 0 else None
# du premier au second, à l'ouest, vers le nord
plancher(-19,5,-13,7,N1); ecarte(-22,5,-12,7)
s.volee([(x,N1-j,4-j) for j in range(7,-1,-1) for x in (-14,-13)],'south'); s.vide(-19,N1+1,5,-13,N1+3,7)
for z,h in ((7,-1),(5,-1),(2,-3),(-1,-6)): pilotis(-12,z,N1+h+1); pilotis(-15,z,N1+h+1); s.log(-14,N1+h-(z < 5),z,-13,N1+h-(z < 5),z,'x') if z > 0 else None
# du second au fond, au sud, vers l'est
plancher(-7,7,-5,14,N2); ecarte(-7,6,-5,16)
s.volee([(-4+j,N2-j,z) for j in range(8,-1,-1) for z in (7,8)],'west'); s.vide(-7,N2+1,7,-5,N2+3,14)
for x,h in ((-7,-1),(-5,-1),(-2,-3),(1,-6)): pilotis(x,6,N2+h+1); pilotis(x,9,N2+h+1)
# garde-corps : neufs en haut, de plus en plus rares en bas
for y,part in ((1,1.),(N1+1,.9),(N2+1,.45)):
    for x,z in sorted(bord(y)):
        if (x,z) in ECARTE: continue
        if part < 1 and s.R.random() > part: continue
        if (x,y,z) not in s.b or s.b[x,y,z][0] == 'air': s.p(x,y,z,'charred_fence')
# garde-corps des paliers et poteaux à lanterne
for l,y in (([(18,-7),(17,-7),(17,-6),(17,-5),(20,-4)],1),([(-13,7),(-12,7),(-12,6),(-12,5),(-15,4)],N1+1),([(-7,7),(-7,6),(-6,6),(-5,6),(-4,9)],N2+1)):
    for x,z in l:
        if s.b.get((x,y-1,z),('air',))[0] == 'air': s.log(x,y-2,z,x,y-1,z)
        s.p(x,y,z,'charred_fence')
s.p(17,2,-5,'charred_fence'); s.o(17,3,-5,'lanterne'); s.p(-12,N1+2,5,'charred_fence'); s.o(-12,N1+3,5,'lanterne')
# ---------------------------------------------------------------- les grues à contrepoids
def grue(x,z,f,h,bras,prof,charge):
    """mât carré, flèche vers f, contrepoids derrière, nacelle au bout de la chaîne"""
    dx,_,dz = DV[f]; px,pz = abs(dz),abs(dx); ax = 'x' if dx else 'z'; s.g = ETAGE
    for i in (-1,1):
        for j in (-1,1): s.log(x+i,1,z+j,x+i,h-1,z+j)
    for k in (4,h-1):
        for i in (-1,1): s.log(x-1,k,z+i,x+1,k,z+i,'x')
        for i in (-1,1): s.log(x+i,k,z,x+i,k,z,'z')
    s.boite(x-1,h,z-1,x+1,h,z+1,BO); s.log(x,h+1,z,x,h+4,z)
    for k in range(-6,bras+1): s.log(x+dx*k,h+1,z+dz*k,x+dx*k,h+1,z+dz*k,ax) if k else None
    for k,y in ((1,4),(2,4),(3,3),(4,3),(5,2),(6,2),(-1,4),(-2,3),(-3,3),(-4,2),(-5,2)):       # haubans de bois
        s.marche(x+dx*k,h+y,z+dz*k,BO,OPP[f] if k > 0 else f) if (k > 0 and k%2 == 0) or k in (-2,-4) else s.p(x+dx*k,h+y,z+dz*k,BO)
    for k in (-6,-5):
        for y in (h,h-1): s.p(x+dx*k,y,z+dz*k,R4); s.p(x+dx*k+px,y,z+dz*k+pz,R4+'_dalle',type='top' if y == h else 'bottom') if 0 else None
    s.p(x+dx*-6,h-2,z+dz*-6,'legion_plaque'); s.p(x+dx*-5,h-2,z+dz*-5,R4)
    s.p(x,h+5,z,BO+'_dalle',type='bottom')
    ex,ez = x+dx*bras,z+dz*bras
    for y in range(prof+3,h+1): s.o(ex,y,ez,'chaine')
    s.log(ex-px,prof+2,ez-pz,ex+px,prof+2,ez+pz,'z' if dx else 'x')
    for i in (-1,0,1):
        for j in (-1,0,1): s.p(ex+i,prof,ez+j,BO+'_dalle',type='top')
    for i in (-1,1): s.p(ex+px*i,prof+1,ez+pz*i,'charred_fence')
    s.p(ex,prof+1,ez,charge); s.o(x,2,z,'treuil',f,lit=False); s.log(x-dx,1,z-dz,x-dx,3,z-dz); s.o(x+px,3,z+pz,'lanterne_haute') if 0 else None
    s.o(x-dx*2,1,z-dz*2,'caisse') if 0 else None
grue(-26,-3,'east',8,11,-3,'legion_caisse[facing=south]')
grue(26,8,'west',9,13,-5,'legion_caisse[facing=south]') if 0 else grue(26,8,'west',9,13,-5,'legion_caisse[facing=south]')
grue(9,26,'north',7,10,2,'scorched_rock')
# ---------------------------------------------------------------- la tour de levage, au nord
s.g = ETAGE
for x in (-3,3):
    for z in (-29,-23): s.log(x,1 if z < -23 or 1 else 1,z,x,17,z)
for y in (6,12,17):
    for z in (-29,-23): s.log(-3,y,z,3,y,z,'x')
    for x in (-3,3): s.log(x,y,-28,x,y,-24,'z')
for z in (-29,-23):
    for y in (5,11,16): s.marche(-2,y,z,BO,'west',True); s.marche(2,y,z,BO,'east',True) if (y,z) != (5,-29) else None
s.boite(-2,6,-28,2,6,-24,BO); s.boite(-2,12,-28,2,12,-24,BO); s.boite(-3,0,-29,3,0,-23,PV)
s.volee([(2,1+j,-30+j) for j in range(6)],'south'); s.vide(2,6,-28,2,6,-26); s.b.pop((2,7,-29),None)
s.g = BAS
for k in range(-22,-14): s.log(0,17,k,0,17,k,'z')
s.log(0,17,-24,0,17,-24,'z'); s.log(-1,17,-24,-1,17,-24,'z') if 0 else None
for y in range(-3,17): s.o(0,y,-15,'chaine')
s.p(0,-5,-15,'raw_sanguinite_block'); s.log(-1,-4,-15,1,-4,-15,'x'); s.p(-1,-5,-15,'charred_fence'); s.p(1,-5,-15,'charred_fence')
for i in (-1,0,1): s.p(i,-6,-15,BO+'_dalle',type='top')
s.marche(0,16,-22,BO,'north',True); s.marche(0,16,-21,BO,'north',True) if 0 else None
s.pavillon(-5,-31,5,-21,18,[2,2,2,1,1]); s.g = ETAGE
s.o(-2,7,-26,'baril'); s.o(-2,7,-28,'caisse'); s.haut2(-1,7,-28,'legion_arsenal','south'); s.tonneau(-2,7,-24,'fosse'); s.o(0,11,-26,'lanterne_haute'); s.o(0,5,-26,'lanterne_haute')
s.o(-2,1,-29,'treuil','south',lit=True) if 0 else s.log(-2,1,-29,-2,3,-29); s.o(-2,2,-28,'treuil','south',lit=True); s.o(-2,1,-26,'caisse','east'); s.haut2(0,13,-28,'legion_banniere_chef','south') if 0 else None
for z in (-26,-27,-28): s.p(1,7,z,'charred_fence')
for x in (-2,-1,0,1,2): s.p(x,7,-23,'charred_fence')
for z in range(-28,-23): s.p(-3,7,z,'charred_fence'); s.p(3,7,z,'charred_fence')
for x in range(-2,3): s.p(x,7,-29,'charred_fence') if (x,7,-29) not in s.b else None
# ---------------------------------------------------------------- la baraque du contremaître, au sud-ouest
s.g = BAS
bx,bz = -24,17
s.boite(bx,0,bz,bx+8,0,bz+6,PV); s.boite(bx,1,bz,bx+8,4,bz+6,BO); s.vide(bx+1,1,bz+1,bx+7,4,bz+5)
for x in (bx,bx+4,bx+8):
    for z in (bz,bz+6): s.log(x,1,z,x,4,z)
s.log(bx,4,bz,bx+8,4,bz,'x'); s.log(bx,4,bz+6,bx+8,4,bz+6,'x')
toits.poser(s,[prisme(bx-1,bz-1,bx+9,bz+7,5,[2,1,1,1],forme='pignon',axe='x',mat=TU,rive=BO,faite=False)])
toits.pignons(s,{(x,z): BO for x in (bx,bx+8) for z in range(bz,bz+7)},ETAGE); s.g = BAS
s.vide(bx+8,1,bz+3,bx+8,3,bz+3); s.p(bx+8,1,bz+3,'charred_door',facing='west',half='lower',hinge='left',open=False,powered=False); s.p(bx+8,2,bz+3,'charred_door',facing='west',half='upper',hinge='left',open=False,powered=False); s.p(bx+8,3,bz+3,BO)
for x in (bx+2,bx+6): s.o(x,2,bz,'barreaux','north',raccord=0); s.BAIES.append((x,2,bz))
s.o(bx+2,2,bz+6,'barreaux','south',raccord=0); s.BAIES.append((bx+2,2,bz+6))
s.boite(bx+1,1,bz+1,bx+7,1,bz+1,'air')
s.o(bx+1,1,bz+2,'paillasse','south'); s.o(bx+1,1,bz+5,'rayonnage','north'); s.o(bx+1,2,bz+5,'rayonnage','north'); s.p(bx+4,1,bz+3,'legion_carte',facing='south',lit=False); s.o(bx+4,1,bz+4,'tabouret'); s.coffre(bx+3,1,bz+5,'north','fosse'); s.o(bx+5,1,bz+5,'rayonnage','north'); s.o(bx+6,1,bz+5,'baril'); s.o(bx+7,1,bz+1,'caisse','west'); s.o(bx+7,1,bz+5,'brasero','west',lit=True); s.log(bx+1,5,bz+3,bx+7,5,bz+3,'x'); s.o(bx+3,4,bz+3,'lanterne_haute'); s.p(bx+4,1,bz+1,'legion_codex',facing='south',lit=False); s.o(bx+6,1,bz+1,'tapis','south') if 0 else None
# ---------------------------------------------------------------- le chantier en haut
s.g = JARDIN
s.tente(-31,2,7,garnie=2); s.tente(-31,11,5,garnie=1); s.tente(22,-24,7,garnie=2); s.g = JARDIN
s.p(-24,1,12,'legion_brasero',facing='south',lit=True); s.o(-25,1,12,'tabouret'); s.o(-24,1,13,'tabouret'); s.o(-24,1,11,'tabouret'); s.o(-23,1,14,'baril')
for z in range(22,31): s.rail(16,1,z)
s.rail(16,1,21,'south_east')
for x in range(17,25): s.rail(x,1,21,'east_west')
s.wagon(16,1,26,'south','sanguinite'); s.wagon(20,1,21,'east','roche'); s.wagon(23,1,21,'east','vide')
s.tas(27,1,24,4,('scorched_rock','scorched_rock','scorched_rock','scarlet_ash'),5); s.tas(21,1,27,3,('raw_sanguinite_block','scorched_rock','scorched_rock'),3); s.tas(-26,1,-22,4,('scorched_rock','scorched_rock','scarlet_ash'),4)
for x,z in ((27,1),(28,1),(27,2)): s.o(x,1,z,'caisse',s.R.choice(['south','east']))
s.o(27,2,1,'caisse'); s.o(28,1,2,'baril'); s.o(28,1,3,'baril'); s.haut2(27,1,-2,'legion_arsenal','west'); s.haut2(27,1,-3,'legion_arsenal','west'); s.tonneau(28,1,-9,'fosse'); s.tonneau(29,1,-9,'fosse'); s.coffre(28,1,-11,'west','fosse'); s.o(29,1,-10,'caisse')
# poudre, à l'écart
for x in range(-16,-10):
    for z in range(-30,-25):
        if x in (-16,-11) or z in (-30,-26):
            if (x,z) != (-13,-26): s.p(x,1,z,'charred_fence')
            else: s.portillon(x,1,z,'south')
for q in ((-15,1,-29),(-14,1,-29),(-15,1,-28),(-15,2,-29),(-12,1,-29),(-12,1,-28)): s.p(*q,'legion_poudre')
s.log(-9,1,24,-9,4,24); s.log(-5,1,24,-5,4,24); s.log(-10,5,24,-4,5,24,'x'); s.p(-7,1,24,'legion_gong',facing='south',lit=False); s.boite(-10,6,24,-4,6,24,TU+'_dalle',type='bottom'); s.o(-7,4,24,'lanterne_haute')
for x,z in ((-3,24),(3,25),(-3,30),(4,31),(-12,25),(24,14),(25,-14),(-25,-10),(-19,-19),(18,-21),(-25,7),(12,30),(9,-26)):
    if (x,1,z) not in s.b: s.boite(x,1,z,x,2,z,'charred_fence'); s.o(x,3,z,'lanterne')
# ---------------------------------------------------------------- premier gradin : encore au travail
s.g = BAS; Y = N1+1
libre = lambda x,y,z: s.b.get((x,y,z),('',))[0] == 'air' and s.b.get((x,y-1,z),('air',))[0] != 'air'
def pose(x,y,z,n,f='south',**k):
    if libre(x,y,z): s.o(x,y,z,n,f,**k)
for x in range(-5,8): s.rail(x,Y,19,'east_west') if libre(x,Y,19) else None
s.wagon(-3,Y,19,'east','sanguinite'); s.wagon(4,Y,19,'east','roche')
for a in range(0,360,36):
    x,z = next(((i,j) for r in (22,21.4,20.8,20.2) for i,j in [(round(r*math.cos(math.radians(a+8))),round(r*math.sin(math.radians(a+8))))] if libre(i,Y,j)),(0,0))
    if libre(x,Y,z) and libre(x,Y+0,z): s.boite(x,Y,z,x,Y+1,z,'charred_fence'); s.o(x,Y+2,z,'lanterne')

for x in range(5,9):                                         # au pied de la paroi nord, là où il reste de la place devant
    zs = [z for z in range(-24,-15) if libre(x,Y,z)]
    if zs and libre(x,Y,zs[0]+1) and libre(x,Y,zs[0]+2): s.coffre(x,Y,zs[0],'south','fosse'); break
pose(-11,Y,-18,'caisse'); pose(-9,Y,-20,'baril'); pose(12,Y,-15,'caisse'); pose(13,Y,-14,'caisse'); s.tonneau(11,Y,-16,'fosse')
s.pnj(-19,Y,-3,'legionnaire_de_ligne',90,'taille',.4); s.pnj(10,Y,17,'legionnaire_de_ligne',-20,'taille',.1); s.p(12,Y,15,'legion_poudre'); s.tas(-13,Y,13,1,('raw_sanguinite_block','scorched_rock'),2)
# étais contre la paroi
for a in range(20,360,40):
    x,z = 21*math.cos(math.radians(a)),21*math.sin(math.radians(a))
    for r in (21,20.3,19.6):
        q = (round(r*math.cos(math.radians(a))),round(r*math.sin(math.radians(a))))
        if libre(q[0],Y,q[1]) and any((q[0]+i,Y,q[1]+j) not in creux for i,j in ((1,0),(-1,0),(0,1),(0,-1))): s.log(q[0],Y,q[1],q[0],Y+6,q[1]); break
# ---------------------------------------------------------------- second gradin : quitté
Y = N2+1
s.wagon(9,Y,12,'west','couche'); s.wagon(6,Y,13,'east','couche'); pose(13,Y,6,'caisse'); pose(14,Y,5,'caisse'); pose(13,Y,3,'baril'); s.p(14,Y,1,'legion_brasero',facing='west',lit=False); pose(14,Y,-1,'paillasse','west'); pose(13,Y,-3,'paillasse','west'); pose(12,Y,1,'tabouret'); s.coffre(14,Y,-4,'west','fosse') if libre(14,Y,-4) else None
s.tonneau(-9,Y,11,'fosse'); pose(-10,Y,11,'caisse'); s.haut2(-11,Y,10,'legion_arsenal','north') if libre(-11,Y,10) else None
for x,z in ((3,14),(14,-6),(-14,-6)):
    if libre(x,Y,z): s.boite(x,Y,z,x,Y+1,z,'charred_fence')            # poteaux sans lanterne
for q in ((-13,-7),(12,-7),(10,-9)): s.p(q[0],Y,q[1],BO+'_dalle',type='bottom') if libre(q[0],Y,q[1]) else None
# ---------------------------------------------------------------- le fond
Y = N3+1
for x in range(-6,7):                                          # les pioches posées en rang, au pied de la paroi
    zs = [z for z in range(-8,3) if (x,Y,z) in creux]
    if zs and x%3 == 0: s.haut2(x,Y,min(zs),'legion_arsenal','north') if 0 else s.haut2(x,Y,min(zs)+1,'legion_arsenal','north')
s.p(-1,Y,3,'legion_codex',facing='south',lit=False); s.o(-1,Y,5,'tabouret','north') if 0 else s.o(1,Y,3,'tabouret'); s.boite(-3,Y,3,-3,Y,3,'charred_fence'); s.o(-3,Y+1,3,'lanterne')
s.haut2(3,Y,2,'legion_banniere_chef','north') if 0 else None
s.coffre(-8,Y,4,'east','fosse') if libre(-8,Y,4) else None
s.wagon(7,Y,2,'south','couche'); pose(8,Y,3,'caisse'); s.p(-5,Y,6,'legion_brasero',facing='south',lit=False); pose(-7,Y,6,'paillasse','south')
# ---------------------------------------------------------------- habitants
s.pnj(-14,1,24,'briseur_ecarlate',-20,'garde'); s.pnj(3,1,27,'legionnaire_de_ligne',0,'garde'); s.pnj(-3,1,27,'legionnaire_de_ligne',0,'garde',.3); s.pnj(24,1,-10,'legionnaire_de_ligne',-60,'marche',.4); s.pnj(-22,1,11,'legionnaire_de_ligne',90,'garde',.5); s.pnj(14,1,29,'tusker',160,'tusker.repos'); s.pnj(28,1,5,'legionnaire_de_ligne',90,'garde',.7); s.pnj(-1,7,-25,'vigie_des_cretes',0,'garde')
# les brasiers de levée (30/12) : la place libre la plus proche
leve_ici(s,18,1,18,'ligne')
leve_ici(s,-20,1,-14,'briseur')
leve_ici(s,16,-7,14,'ligne')
leve_ici(s,-12,-15,10,'mage')
leve_ici(s,4,-24,3,'ligne')
s.barils('fosse',7); BAT = s.fini(); PARCELLE = (-32,-32,32,32); DEPART = (0,1,30)
def rue(sol):
    r = random.Random(6); o = {}
    for x in range(-31,32):
        for z in range(-31,48):
            d = math.hypot(x,z)
            if d < 23: continue
            if d < 27+2*math.sin(math.atan2(z,x)*5) and r.random() < .8 or abs(x-1.5*math.sin(z*.2)) < 2.6 and z > 24 and r.random() < .8 or d < 36 and r.random() < .22: o[x,z] = r.choices(['scorched_rock',PV],[7,1])[0]
    return o
DEDANS = [(bx,0,bz,bx+8,5,bz+6)]; OUVERT = [(-3,0,-29,3,17,-23)]; TERRASSES = [(-26,N3,-26,26,3,26)]
PIECES = {'baraque': (bx+5,1,bz+3)}
BUTS = {'palier de la tour': (1,7,-25), 'premier gradin': (0,N1+1,20), 'second gradin': (0,N2+1,14), 'fond': (0,N3+1,4), 'tour de levage': (0,7,-26), 'bord nord': (6,1,-25)}
BAIES = s.BAIES
SITES = [dict(nom='Plaine de cendre', naturel=lambda p: lambda x,z: 1.4*math.sin(x*.1+1)*math.cos(z*.09))]
VUES = [('Entrée',.35,.55,1.35),('Façade',0,.3,1.2),('Est',1.3,.6,1.3),('Ouest',-1.1,.6,1.3),('Dessus',0,1.45,1.5)]
