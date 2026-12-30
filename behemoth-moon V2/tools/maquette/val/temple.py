"""Le Temple du Jardin de Jade : la grande église du village d'arrivée. Nef à bas-côtés, transept, tour-lanterne, et au nord le cloître où vit le Grand Gardien."""
from val.style import *
TITRE, SOUS, METIER = 'Temple du Jardin de Jade', 'La grande église du Grand Gardien', None
FICHE = fiche("Le Grand Gardien, disciple d’Aelthir. Il ne reçoit pas dans la nef : il faut la traverser jusqu’au jardin, au cœur du Temple. Ses mages logent dans les tours, et l’aile ouest accueille ceux qui cherchent refuge.",
  "le mur des lanternes, au fond du jardin : une par éclaireuse. Il y a une place vide.", "la relève est rentrée ; on a compté les lanternes deux fois.",
  "suit les textes du mod : « il demeure dans le Jardin de Jade, au cœur de son Temple, entouré de ses mages ». La place vide sur le mur est celle de l’éclaireuse du gué. Rien n’y révèle le secret d’Aelthir.")
s = Maison(301); F = 3; H = F+1                                         # F : le sol du Temple, trois marches au-dessus de la rue ; H : les pieds
A, P, L = 'val_appareil', 'val_pierre', 'val_liseret_jade'
def clair(x,y,z): return A if y <= H else s.R.choices([P,'val_brique'],[6,1])[0]
mi = lambda x: 19-x                                                     # le Temple est symétrique autour de x = 9,5
def lancette(x,y,z,f,sujet):
    """vitrail de 2 x 5 ; (x,y,z) : le coin bas, à gauche vu du dehors"""
    d = DV[CCW[f]]
    for p in range(10): s.p(x+d[0]*(p%2), y+p//2, z+d[2]*(p%2), 'val_vitrail', facing=f, part=p, sujet=sujet)
def rose(x,y,z,f):
    d = DV[CCW[f]]
    for p in range(64): s.p(x+d[0]*(p%8), y+p//8, z+d[2]*(p%8), 'val_rose', facing=f, part=p)
def colonne(x,z,y0,y1):
    s.p(x,y0,z,'val_socle'); s.boite(x,y0+1,z,x,y1-1,z,'val_fut'); s.p(x,y1,z,'val_chapiteau')
def arc(x0,z0,x1,z1,y,m=A):
    """deux écoinçons en haut d'une ouverture droite"""
    f = ('west','east') if z0 == z1 else ('north','south'); s.marche(x0,y,z0,m,f[0],True); s.marche(x1,y,z1,m,f[1],True)
# ================= socle
s.g = BAS; Z = [(0,9,19,46),(-8,9,27,20),(-4,41,4,49),(15,41,23,49),(5,47,14,49),(2,50,17,53),(-4,-14,23,9),(4,-21,15,-14)]
pied = {(x,z) for a,b,c,d in Z for x in range(a-1,c+2) for z in range(b-1,d+2) if not (z == 54 and 2 <= x <= 17)}
for x,z in pied:
    bord = any((x+i,z+k) not in pied for i in (-1,0,1) for k in (-1,0,1))
    for y in range(-4 if bord else 0, F): s.p(x,y,z,s.pierre(x,y,z) if bord else 'lunar_stone_bricks')
    s.p(x,F,z,L if bord else 'val_pave')
for k in range(3):                                                      # le grand escalier
    for x in range(2,18):
        s.marche(x,F-k,54+k,'val_brique','north')
        for y in range(-3,F-k): s.p(x,y,54+k,'lunar_stone_bricks')
for x in (1,18):
    for z in (54,55,56): s.boite(x,-3,z,x,F-(z-54),z,'lunar_stone_bricks'); s.p(x,F-(z-54)+(0 if z > 54 else 0),z,L)
# ================= murs
def pan(x0,z0,x1,z1,y0,y1,m=clair):
    for x in range(min(x0,x1),max(x0,x1)+1):
        for z in range(min(z0,z1),max(z0,z1)+1): s.boite(x,y0,z,x,y1,z,m); s.colonnes[x,z] = m
for x in (0,19): pan(x,21,x,40,H,10)
for x in (4,15): pan(x,21,x,46,11,21)
pan(5,46,14,46,H,21)
for z in (9,20): pan(-8,z,27,z,H,21)
for x in (-8,27): pan(x,9,x,20,H,21)
for z in (9,20):                                                        # le transept : pilastres et cordons
    for x in (-4,0,19,23): s.boite(x,H,z,x,21,z,A)
    for x in range(-7,27):
        if x not in (-4,0,19,23) and not 4 <= x <= 15: s.p(x,10,z,L)
for x in (-8,27): s.boite(x,10,10,x,10,19,L)
# arcades de la nef
for x in (4,15):
    for z in (25,30,35,40): colonne(x,z,H,9); s.p(x,10,z,A); s.boite(x,11,z,x,21,z,A)
    for z in (21,26,31,36): arc(x,z,x,z+3,10); s.boite(x,14,z,x,14,z+3,L); s.p(x,12,z+1,'val_rosace'); s.p(x,12,z+2,'val_rosace')
    s.boite(x,H,41,x,10,45,clair)
# croisée : quatre piles et leurs grands arcs
for x in (4,15):
    for z in (9,20): s.boite(x,H,z,x,40,z,A)
s.vide(5,H,20,14,19,20); arc(5,20,14,20,19); s.boite(5,20,20,14,20,20,L)
for x in (4,15): s.vide(x,H,10,x,19,19); arc(x,10,x,19,19); s.boite(x,20,10,x,21,19,A); s.boite(x,20,10,x,20,19,L)
s.vide(1,H,20,3,9,20); s.vide(16,H,20,18,9,20)
for a in (1,16): arc(a,20,a+2,20,9)
s.vide(7,H,9,12,8,9); arc(7,9,12,9,8); s.boite(7,9,9,12,9,9,L)
# ================= tour-lanterne
pan(4,9,15,9,22,40); pan(4,20,15,20,22,40); pan(4,9,4,20,22,40); pan(15,9,15,20,22,40)
s.vide(5,20,10,14,40,19)
for x in (4,15):
    for z in (9,20): s.boite(x,22,z,x,40,z,A)
for k in (6,9,12):
    lancette(k,34,20,'south','lune'); lancette(k+1,34,9,'north','lune'); lancette(15,34,k+6,'east','lune'); lancette(4,34,k+5,'west','lune')
for y in (32,40):
    s.boite(5,y,9,14,y,9,L); s.boite(5,y,20,14,y,20,L); s.boite(4,y,10,4,y,19,L); s.boite(15,y,10,15,y,19,L)
# ================= toits
s.g = ETAGE; M = [1,2,1,2,2,2]; T1 = ((-4,0,41,4,99,49),(15,0,41,23,99,49)); CR = (4,0,9,15,99,20); tous = s.colonnes
s.toit(prisme(3,21,16,47,21,M,axe='z',mat='val_ecaille',rive=A,bouts=(False,True)), prisme(-9,8,28,21,21,M,axe='x',mat='val_ecaille',rive=A),
       prisme(-1,21,3,40,10,[1,1,1,1],'appentis',bas='west',mat='val_ecaille'), prisme(16,21,20,40,10,[1,1,1,1],'appentis',bas='east',mat='val_ecaille'), sauf=(CR,)+T1)
s.toit(prisme(3,8,16,21,41,[2,3,4,4,5,5],'croupe',mat='val_ecaille',faite=False))
s.g = TOIT
for z in list(range(21,48)): s.p(9,32,z,'val_faitage',facing='east'); s.p(10,32,z,'val_faitage',facing='east')
for x in list(range(-9,4))+list(range(16,29)): s.p(x,32,14,'val_faitage',facing='south'); s.p(x,32,15,'val_faitage',facing='south')
yt = max(y for (x,y,z) in s.b if (x,z) == (9,14))
for x,z in ((9,14),(10,14),(9,15),(10,15)): s.p(x,yt+1,z,L); s.perce |= {(x,y,z) for y in range(yt,yt+5)}
s.p(9,yt+2,14,'val_fleuron'); s.p(10,yt+2,15,'val_fleuron')
# contreforts et arcs-boutants
for m in (lambda x: x, mi):
    e, w = ('east','west') if m(0) == 0 else ('west','east')
    for z in (25,30,35):
        s.g = BAS; s.boite(m(-1),H,z,m(-1),9,z,A); s.boite(m(-2),-3,z,m(-2),8,z,A); s.marche(m(-2),9,z,A,e)
        s.g = TOIT; s.boite(m(-1),10,z,m(-1),14,z,A); s.p(m(-1),15,z,'val_fleuron')
        for i in range(4): s.marche(m(i),14+i,z,A,e); s.marche(m(i),13+i,z,A,w,True)
    for z in (9,20):                                                    # angles du transept
        s.g = BAS; k = -1 if z == 9 else 1; s.boite(m(-9),-3,z,m(-9),15,z,A); s.marche(m(-9),16,z,A,e)
# ================= voûtes
s.g = ETAGE; prof = [(20,'w'),(21,'w'),(22,'w'),(22,None),(23,None)]
def voute(i, t, axe):
    """un rang de voûte ; i : position le long de la nef, t(k) : case à k pas du mur, axe : sens de la nef"""
    nerf = i in (25,30,35,40) if axe == 'z' else i in (-4,0,19,23)
    for cote in (0,1):
        for k,(y,st) in enumerate(prof):
            u = t(k) if cote == 0 else t(9-k); q = (u,y,i) if axe == 'z' else (i,y,u); f = (('west','east') if axe == 'z' else ('north','south'))[cote]
            if st: s.marche(*q,'val_brique',f,True); s.p(q[0],y+1,q[2],P,force=False)
            else: s.p(*q,P)
            if nerf:
                b = (q[0],y-1,q[2]); s.p(*q,A)
                s.marche(*b,A,f,True) if k < 4 else s.p(*b,L)
for z in range(21,46): voute(z, lambda k: 5+k, 'z')
for x in list(range(-7,4))+list(range(16,27)): voute(x, lambda k: 10+k, 'x')
# ================= vitraux
s.g = BAS; suj = ['arbre','lanterne','lune','arbre']
for i,z in enumerate((21,26,31,36)):
    lancette(0,5,z+1,'west',suj[i]); lancette(19,5,z+2,'east',suj[(i+1)%3])
    lancette(4,15,z+1,'west',suj[(i+2)%3]); lancette(15,15,z+2,'east',suj[i%3])
rose(6,12,46,'south'); rose(-8,11,11,'west'); rose(27,11,18,'east'); rose(13,12,9,'north')
for x in (-6,24): lancette(x,14,20,'south','lune'); lancette(x+1,14,9,'north','arbre')
for x in (0,18): lancette(x,15,20,'south','arbre'); lancette(x+1,14,9,'north','lanterne')
# ================= façade
for x in range(8,12):
    for y in range(5): s.p(x,H+y,46,'air')
for x in (6,7,12,13): s.boite(x,H,46,x,9,46,A)
for p in range(20): s.p(8+p%4,H+p//4,46,'val_grande_porte',facing='south',part=p,open=True,mouvement=False)
s.boite(6,9,46,13,9,46,L); s.p(9,10,46,'val_rosace'); s.p(10,10,46,'val_rosace')
for x in (7,12): colonne(x,47,H,8); s.p(x,9,47,A)
for x in (6,13): colonne(x,48,H,8); s.p(x,9,48,A); s.p(x,9,47,A)
s.boite(8,10,47,11,10,47,A); arc(8,47,11,47,9); s.p(7,10,47,A); s.p(12,10,47,A)
s.g = ETAGE; s.p(9,23,46,'val_rosace'); s.p(10,23,46,'val_rosace'); s.p(9,25,46,'val_ogive',facing='south'); s.p(10,25,46,'val_ogive',facing='south')
# ================= tours
def aretes(x0,z0,x1,z1,y):
    """nervures claires sur les quatre arêtes d'une flèche"""
    for (x,h,z),(e,g) in list(s.b.items()):
        if g == TOIT and h >= y and x0 <= x <= x1 and z0 <= z <= z1:
            i = min(x-x0,x1-x,z-z0,z1-z)
            if i > 0 and min(x-x0,x1-x) == min(z-z0,z1-z): s.b[x,h,z] = (A if 'escalier' not in e else A,g)
def pinacles(x0,z0,x1,z1,y,h):
    s.g = TOIT
    for x in (x0,x1):
        for z in (z0,z1):
            s.boite(x,y,z,x,y+h-2,z,A); s.p(x,y+h-1,z,L); s.p(x,y+h,z,'val_fleuron'); s.perce |= {(x,k,z) for k in range(y,y+h+1)}
def lucarnes(x0,z0,x1,z1,y):
    """un gâble sur chaque face, au pied de la flèche"""
    s.g = TOIT; cx,cz = (x0+x1)//2,(z0+z1)//2; pair = (x0+x1)%2
    for f,(ex,ez) in {'north':(0,z0),'south':(0,z1),'west':(x0,0),'east':(x1,0)}.items():
        for k in range(-2,3+pair):
            d = abs(k-(.5 if pair else 0)); t = y+2-int(d) + (1 if d < 1 else 0); n = (cx+k,ez) if ez or f in ('north','south') else (ex,cz+k)
            for h in range(y-2,t+1): s.p(n[0],h,n[1],A if h == t or d > 1.6 else 'val_brique'); s.perce.add((n[0],h,n[1]))
        for k in ((0,) if not pair else (0,1)):
            n = (cx+k,ez) if f in ('north','south') else (ex,cz+k); s.p(n[0],y,n[1],'val_ogive',facing=f)
def tour(c, m):
    """c : centre ; m : miroir. Quatre niveaux de six blocs, escalier large le long des murs"""
    e, w = ('east','west') if m > 0 else ('west','east'); X = lambda k: c+m*k; cz = 45; s.g = BAS
    s.vide(c-3,H,cz-3,c+3,29,cz+3)
    for x in range(c-4,c+5):
        for z in range(cz-4,cz+5):
            if abs(x-c) == 4 or abs(z-cz) == 4:
                a = abs(x-c) == 4 and abs(z-cz) == 4; s.boite(x,H,z,x,29,z,A if a else clair); s.colonnes[x,z] = A if a else clair
                for y in (9,15,21,29): s.p(x,y,z,L if not a else A)
    for sx in (-1,1):                                                   # contreforts d'angle, qui s'affinent en montant
        for sz in (-1,1):
            for (a,b),hh,f in (((5*sx,4*sz),14,'east' if sx < 0 else 'west'),((4*sx,5*sz),14,'south' if sz < 0 else 'north')):
                x,z = c+a,cz+b
                if (x,z) in s.colonnes or 4 < x < 15 and z < 47: continue
                s.boite(x,-3,z,x,hh,z,A); s.marche(x,hh+1,z,A,f); s.colonnes.pop((x,z),None)
    s.boite(c-3,F,cz-3,c+3,F,cz+3,'val_boiserie'); s.g = ETAGE
    for y in (9,15,21): s.plancher(c-3,cz-3,c+3,cz+3,y)
    for n,y in enumerate((H,10,16)):
        r = 1 if n%2 == 0 else -1; mt = {1: ('north',e), -1: ('south',w)}[r]; q = lambda a,b: (X(a*r), cz+b*r)
        s.g = BAS if n == 0 else ETAGE
        for k,(a,b,f) in enumerate(((-3,1,mt[0]),(-3,0,mt[0]),(-3,-1,mt[0]),(-2,-3,mt[1]),(-1,-3,mt[1]),(0,-3,mt[1]))):
            x,z = q(a,b); s.vide(x,y+k,z,x,y+k+3,z); s.marche(x,y+k,z,'val_boiserie',f)
            if k: s.marche(x,y+k-1,z,'val_boiserie',OPP[f],True)
        for a,b in ((-3,-2),(-3,-3)): x,z = q(a,b); s.vide(x,y+3,z,x,y+6,z); s.p(x,y+2,z,'val_boiserie')
        s.g = ETAGE
        for a,b in ((-3,-1),(-3,-2),(-3,-3),(-2,-3),(-1,-3),(0,-3)): x,z = q(a,b); s.b.pop((x,y+5,z),None) if (a,b) != (0,-3) else None
        for a,b in ((-3,0),(-2,-1),(-2,-2),(-1,-2),(0,-2)): x,z = q(a,b); s.p(x,y+6,z,'jade_fence')
        x,z = q(-3,2); s.interdit |= {(x,y,z),(q(1,-3)[0],y+6,q(1,-3)[1]),(q(1,-2)[0],y+6,q(1,-2)[1])}
        s.lampe(c,y+4,cz) if n < 3 else None
    s.log(c-3,28,cz,c+3,28,cz,'x')
    # ouvertures
    s.g = BAS
    for y in (5,11,17):
        for k in (-1,0,1): s.fenetre(X(-4),y,cz+k,w,h=2 if k else 3,volets=False); s.fenetre(c+k,y,cz+4,'south',h=2 if k else 3,volets=False)
    s.g = ETAGE; s.fenetre(c,17,cz-4,'north',h=2,volets=False)
    for f,(dx,dz) in {'north':(0,-4),'south':(0,4),'west':(-4,0),'east':(4,0)}.items():       # la chambre haute, ouverte aux quatre vents
        for k in (-2,-1,0,1,2):
            x,z = c+dx+(k if dz else 0), cz+dz+(k if dx else 0); s.b.pop((x,22,z)); s.p(x,22,z,'val_balustre',facing=f); s.vide(x,23,z,x,27,z)
        a,b = (c+dx-(2 if dz else 0), cz+dz-(2 if dx else 0)), (c+dx+(2 if dz else 0), cz+dz+(2 if dx else 0)); arc(*a,*b,27)
        s.boite(c+dx,23,cz+dz,c+dx,26,cz+dz,'val_fut'); s.p(c+dx,27,cz+dz,'val_chapiteau'); s.p(c+dx,28,cz+dz,'val_rosace')
    s.g = ETAGE; t = {q: v for q,v in s.colonnes.items() if abs(q[0]-c) == 4 and abs(q[1]-cz) <= 4 or abs(q[1]-cz) == 4 and abs(q[0]-c) <= 4}; g = s.colonnes; s.colonnes = t
    s.toit(prisme(c-5,cz-5,c+5,cz+5,30,[2,4,4,5,5],'croupe',mat='val_ecaille',faite=False)); s.colonnes = g
    aretes(c-5,cz-5,c+5,cz+5,30); pinacles(c-4,cz-4,c+4,cz+4,30,6); lucarnes(c-4,cz-4,c+4,cz+4,32)
    h = max(y for (x,y,z) in s.b if (x,z) == (c,cz)); s.g = TOIT; s.p(c,h+1,cz,'val_fleuron'); s.perce.add((c,h+1,cz))
    # portes vers la nef et la tribune
    s.g = BAS; s.vide(X(4),H,43,X(4),H+2,43); s.g = ETAGE; s.vide(X(4),10,43,X(4),12,43)
tour(0,1); tour(19,-1)
aretes(3,8,16,21,41); pinacles(4,9,15,20,41,7); lucarnes(4,9,15,20,43)
# tribune au-dessus de l'entrée
s.g = ETAGE; s.boite(5,9,41,14,9,45,'val_boiserie')
for x in range(5,15): s.p(x,9,41,L); s.p(x,10,41,'val_balustre',facing='north')
for x in (6,13): colonne(x,41,H,8)
# ================= cloître et Jardin de Jade
s.g = BAS
for x in (-4,23): pan(x,-14,x,8,H,12)
pan(-4,-14,23,-14,H,12); s.boite(4,-21,-21,4,12,-14,'air') if 0 else None
COL = [(x,z) for x in (0,5,14,19) for z in (-10,5)]+[(x,z) for x in (0,19) for z in (-5,0)]
for x,z in COL: colonne(x,z,H,7)
for x in range(0,20):
    for z in (-10,5): s.p(x,8,z,L)
for z in range(-10,6):
    for x in (0,19): s.p(x,8,z,L)
for z in (-10,5):
    for a,b in ((1,4),(6,13),(15,18)): arc(a,z,b,z,7)
for x in (0,19):
    for a in (-9,-4,1): arc(x,a,x,a+3,7)
for x in (0,19):                                                        # balustrades, un passage au milieu de chaque côté
    for z in (-9,-8,-7,-6,1,2,3,4): s.p(x,H,z,'val_balustre',facing='west' if x == 0 else 'east')
for z in (-10,5):
    for x in (1,2,3,4,15,16,17,18): s.p(x,H,z,'val_balustre',facing='north' if z < 0 else 'south')
for x,k in ((-5,'east'),(24,'west')):                                    # contreforts du cloître
    for z in (-14,-9,-2,5): s.boite(x,-3,z,x,9,z,A); s.marche(x,10,z,A,k)
# le chœur du jardin : le mur des lanternes, sous son porche
for x in (4,15): pan(x,-21,x,-10,H,13)
pan(4,-21,15,-21,H,13); s.vide(5,H,-14,14,13,-14); [s.colonnes.pop((x,-14)) for x in range(5,15)]
for x in (4,15): s.vide(x,H,-13,x,7,-11); arc(x,-13,x,-11,7); colonne(x,-10,H,7); s.p(x,8,-10,A)
pan(5,-10,14,-10,9,13)
for x in (5,14): s.vide(x,H,-10,x,7,-10)
s.vide(5,H,-10,14,7,-10); arc(5,-10,14,-10,7)
s.g = ETAGE; cl = s.colonnes; s.colonnes = {q: v for q,v in cl.items() if q[1] < 9 and not (4 <= q[0] <= 15 and q[1] <= -10)}
CH = (4,0,-21,15,99,-10)
s.toit(prisme(-4,-14,1,8,8,[1]*5,'appentis',bas='east',mat='val_ecaille'), prisme(18,-14,23,8,8,[1]*5,'appentis',bas='west',mat='val_ecaille'),
       prisme(-4,4,23,8,8,[1]*5,'appentis',bas='north',mat='val_ecaille'), prisme(-4,-14,23,-9,8,[1]*5,'appentis',bas='south',mat='val_ecaille'), sauf=(CH,))
s.g = TOIT
for z in range(-14,9): s.p(-4,14,z,L); s.p(23,14,z,L); s.perce |= {(-4,14,z),(23,14,z)}
s.g = ETAGE
s.colonnes = {q: v for q,v in cl.items() if 4 <= q[0] <= 15 and q[1] <= -10}
s.toit(prisme(3,-22,16,-9,13,M,axe='z',mat='val_ecaille',rive=A)); s.colonnes = cl; s.g = TOIT
for z in range(-22,-8): s.p(9,24,z,'val_faitage',facing='east'); s.p(10,24,z,'val_faitage',facing='east')
s.g = BAS
for x in (6,9,12): lancette(x+1,8,-21,'north','lanterne')
lancette(9,13,-10,'south','lune'); lancette(6,10,-10,'south','arbre'); lancette(12,10,-10,'south','arbre')
for z in (-19,-17): pass
lancette(4,7,-19,'west','lune'); lancette(15,7,-18,'east','lune')
for z in (-6,1): lancette(-4,6,z,'west','arbre'); lancette(23,6,z+1,'east','arbre')
for x in (0,18): lancette(x+1,6,-14,'north','lune')
s.boite(5,H,-20,14,H+1,-20,'val_brique'); s.boite(5,H,-19,14,H,-19,'val_brique')
for x in range(5,15): s.p(x,H+2,-20,'lanterne_de_releve') if x != 11 else None; s.p(x,H+1,-19,'lanterne_de_releve')
s.p(7,H,-15,'banc_du_temple'); s.p(12,H,-15,'banc_du_temple'); s.p(9,H,-17,'val_vase'); s.p(10,H,-17,'val_vase')
for x in (5,14): s.tenture(x,H+1,-16,'jardin','east' if x == 5 else 'west')
s.g = ETAGE; s.log(5,13,-13,14,13,-13,'x'); s.log(5,13,-17,14,13,-17,'x'); s.g = BAS
for x in (7,12): s.lampe(x,12,-13); s.lampe(x,12,-17)
# le jardin : l'arbre de jade sur son île, l'eau autour
CX,CZ = 9.5,-2.5; s.g = JARDIN
for x in range(1,19):
    for z in range(-9,5):
        r = math.hypot(x-CX,z-CZ); s.p(x,F-1,z,'selenian_soil'); s.p(x,F,z,'selenian_grass_block')
        if r < 2.6: s.p(x,F,z,'jade_moss' if 0 else 'selenian_grass_block')
        elif r < 5: s.p(x,F-1,z,'val_pave'); s.p(x,F,z,'eau')
        elif r < 6.2 or x in (8,9,10,11) or z in (-3,-2): s.p(x,F,z,'val_pave' if r > 5.9 or (x+z)%3 else L)
for x,z,a in ((6,-4,3),(12,0,3),(7,1,2),(13,-5,2),(5,-2,3),(11,-6,3)):
    if s.b.get((x,F,z),('',))[0] == 'eau': s.p(x,F,z,f'lumen_frond[age={a}]')
for x,z in ((13,-3),(6,0),(12,-6),(8,1),(5,-3),(10,2)):
    if s.b.get((x,F,z),('',))[0] == 'eau': s.p(x,H,z,'val_nenuphar')
for x in (9,10):
    for z in (-3,-2): s.log(x,H,z,x,16,z)
for x,z,a in ((8,-3,'x'),(11,-2,'x'),(9,-4,'z'),(10,-1,'z')): s.log(x,H,z,x,H,z,a)
def houppe(X,Y,Z,r):
    for x in range(int(X-r),int(X+r)+2):
        for y in range(int(Y-r*.62),int(Y+r*.62)+2):
            for z in range(int(Z-r),int(Z+r)+2):
                d = math.hypot(x-X,(y-Y)/.62,z-Z)
                if d <= r and not (d > r-1 and s.R.random() < .28) and (x,y,z) not in s.b and 2 < x < 17 and -9 < z < 4: s.p(x,y,z,'jade_blossom_leaves' if s.R.random() < .16 else 'jade_leaves')
for x,y,z,X in ((8,13,-3,6),(11,14,-2,13)): s.log(min(x,X),y,z,max(x,X),y,z,'x')
for z,y,Q in ((-4,14,-6),(-1,13,1)): s.log(9,y,min(z,Q),9,y,max(z,Q),'z')
for q in ((9.5,18,-2.5,5),(6,15,-3,3.4),(13,16,-2,3.4),(9,16,-6,2.9),(9,15,1,2.9)): houppe(*q)
V = [(x,z) for x in range(4,16) for z in range(-7,3) if math.hypot(x-CX,z-CZ) > 2.6]; s.R.shuffle(V)
for x,z in V[:16]:
    y = min((y for (a,y,b),v in s.b.items() if a == x and b == z and 'leaves' in v[0]), default=None)
    if y and y > 10:
        n = s.R.choice([2,3,3,4]); s.log(x,y,z,x,y,z)                   # une liane pend d'un bout de branche, pas d'une feuille
        for i in range(1,n+1): s.p(x,y-i,z,'jade_vines',tip=i == n)
fl = ['jade_bell','moonbloom','dawn_tulip','selenite_rose','starpetal','jade_fern','lunar_lily']
for x in (1,2,3,16,17,18):
    for z in range(-9,5):
        if s.b[x,F,z][0] == 'selenian_grass_block' and s.R.random() < .55: s.p(x,H,z,s.R.choice(fl))
s.p(6,H,-8,'jardiniere_de_jade'); s.p(13,H,-8,'jardiniere_de_jade'); s.p(5,H,3,'jardiniere_de_jade') ; s.p(14,H,3,'jardiniere_de_jade')
for x,z in ((4,-9),(15,-9),(4,4),(15,4)): s.p(x,H,z,'val_borne',facing='south') if 0 else None
s.pnj(9,H,-8,'grand_gardien',0,'dialogue',1.2); s.pnj(3,H,-2,'soigneuse',80); s.pnj(16,H,-12,'prismiste_jade',200); s.pnj(-2,H,-3,'prismiste_ivoire',90)
# galeries : lampes sur chaque pile, bancs, tentures
s.g = ETAGE
for z in (-12,-7,-2,3): s.lampe(-2,10,z) if 0 else None
s.g = BAS
for x,f in ((-1,'west'),(20,'east')):
    for z in (-10,-5,0,5): s.log(-3 if x < 0 else 20,9,z,-1 if x < 0 else 22,9,z,'x','stripped_jade_log'); s.lampe(-2 if x < 0 else 21,8,z)
for x in (5,14):
    for z,Z0,Z1 in ((7,6,8),(-12,-13,-11)): s.log(x,9,Z0,x,9,Z1,'z','stripped_jade_log') if z > 0 else None; s.lampe(x,8,z) if z > 0 else None
for z in (-8,-1): s.meuble(-3,H,z,'val_banc','east'); s.meuble(22,H,z,'val_banc','west')
for z in (-4,3): s.tenture(-3,H+1,z,'ilun','east'); s.tenture(22,H+1,z,'ilun','west')
# ================= la nef meublée
for z in range(21,46):
    for x in range(1,19):
        if (x,F,z) in s.b and s.b[x,F,z][0] == 'val_pave' and x not in (4,15): s.p(x,F,z,L if x in (7,12) else A if x in (1,2,3,16,17,18) and (x+z)%2 else 'val_pave')
for z in range(10,20):
    for x in range(-7,27): s.p(x,F,z,A if (x+z)%2 and not 5 <= x <= 14 else 'val_pave')
for x in range(5,15):
    for z in range(10,20):
        r = math.hypot(x-9.5,z-14.5); s.p(x,F,z,'val_rosace' if r < 1 else 'polished_selenite' if r < 2.3 else L if 3.4 < r < 4.4 else 'val_pave')
for z in range(21,46): s.meuble(9,H,z,'val_tapis_ilun','south'); s.meuble(10,H,z,'val_tapis_ilun','south')
for z in range(23,40,2):
    for x in (5,6,7,12,13,14): s.meuble(x,H,z,'val_banc','north')
for z in (25,30,35):                                                       # couronnes de lumière
    s.g = ETAGE; s.boite(9,14,z,9,21,z,'jade_fence'); s.boite(7,14,z,12,14,z,'jade_fence'); s.p(10,21,z,'val_lampe_sel_haute')
    for x in (7,9,10,12): s.lampe(x,13,z)
    s.boite(9,14,z-1,9,14,z+1,'jade_fence'); s.lampe(9,13,z-1); s.lampe(9,13,z+1)
for x in (4,15):
    for z in (22,27,32,37): pass
s.g = BAS
for x in (2,17):
    for z in (25,30,35): s.log(x-1,11,z,x+1,11,z,'x','stripped_jade_log'); s.lampe(x,10,z)
for z in (24,29,34,39):
    s.p(1,H,z,'val_vase') if z%2 else s.meuble(1,H,z,'val_banc','east'); s.p(18,H,z,'val_vase') if z%2 == 0 else s.meuble(18,H,z,'val_banc','west')
for x,f in ((1,'east'),(18,'west')):
    for z in (25,30,35): s.tenture(x,H+2,z,'jardin' if z != 30 else 'ilun',f)
# croisée : le grand cristal, l'eau et la table des lunes
s.g = ETAGE; s.log(4,40,14,15,40,14,'x'); s.log(4,40,15,15,40,15,'x')
for x,z in ((9,14),(10,15)): s.boite(x,27,z,x,39,z,'jade_fence')
for x in (9,10):
    for z in (14,15): s.boite(x,20,z,x,26,z,'selenite')
for x,z,y in ((8,14,23),(11,15,22),(9,13,24),(10,16,21),(8,15,25),(11,14,25)): s.boite(x,y,z,x,y+1,z,'selenite')
for x in (9,10):
    for z in (14,15): s.p(x,19,z,'jade_spike',thickness='tip',vertical_direction='down',waterlogged='false')
for x,z,X,Z0 in ((6,14,8,14),(11,15,13,15)): s.boite(x,26,z,X,26,Z0,'jade_fence')
for z,Z0,x in ((11,13,9),(16,18,10)): s.boite(x,26,z,x,26,Z0,'jade_fence')
for x,z in ((6,14),(13,15),(9,11),(10,18)): s.p(x,25,z,'val_lampe_sel_haute')
s.g = BAS
for x,z in ((5,10),(14,10),(5,19),(14,19)): s.p(x,H,z,'val_brasero')
# aile ouest : le refuge
for z in (11,18):
    for x in (-6,-2): s.lit(x-1 if 0 else x,H,z,'west') if 0 else None
for i,x in enumerate((-6,-3,0)):
    for z,f in ((10,'north'),(19,'south')):
        if x == 0 and z == 19: continue                                 # le bas-côté débouche là
        s.lit(x,H,z,f); s.p(x+1,H,z,'val_caisse'); s.p(x+1,H+1,z,'val_lampe_miel' if (i+z)%2 else 'val_vase')
s.tablee(-5,H,14,'south',('north','south','east')); s.meuble(-7,H,13,'fourneau_auberge','east'); s.meuble(-7,H,14,'billot_auberge','east'); s.meuble(-7,H,15,'val_buffet','east'); s.meuble(-7,H,16,'val_archives','east')
for z in (13,14,15,16):
    for x in (-1,-2): s.meuble(x,H,z,'val_tapis_jardin','east')
for z,Z,d in ((10,11,1),(19,18,-1)):                                    # chaque lit a sa toile et sa poutre
    for i,x in enumerate((-7,-4,-1,2) if d > 0 else (-7,-4,-1)):
        s.log(x,H,Z+d,x,H+3,Z+d); s.log(x,H+4,z,x,H+4,Z+d,'z')
        for q in (z,Z): s.etoffe(x,H+3,q,('ilun','jade','miel','ecru')[(i+(d > 0))%4],'east',3)
    s.log(-7,H+4,Z+d,2 if d > 0 else -1,H+4,Z+d,'x')
    for x in (-5,-2,1)[:3 if d > 0 else 2]: s.lampe(x,H+3,Z+d)
s.p(-7,H+1,15,'val_vase'); s.p(3,H,10,'val_tonneau'); s.pnj(-3,H,17,'val_habitant_turquoise_echarpe',120)
# aile est : la source, les gardiens de pierre, et la porte de la ruelle
for z,f in ((11,'south'),(18,'north')):
    for y in (0,1): s.p(24,H+y,z,'val_dragon',facing=f,part=y); s.p(20,H+y,z,'val_valcorne',facing=f,part=y)
for y in (0,1): s.p(22,H+y,10,'val_source',facing='south',part=y)
s.meuble(17,H,10,'val_banc','south'); s.meuble(18,H,10,'val_banc','south'); s.meuble(17,H,19,'val_banc','north'); s.meuble(18,H,19,'val_banc','north')
for z,f in ((10,'south'),(19,'north')):
    for x in ((17,25) if z == 10 else (25,)): s.tenture(x,H+2,z,'ilun',f)
for z in (12,17): s.p(26,H,z,'val_brasero')
s.vide(27,H,13,27,8,16); arc(27,13,27,16,8); s.boite(27,9,13,27,9,16,L)
for x,(b_) in ((28,0),(29,1),(30,2)):
    for z in (13,14,15,16):
        s.marche(x+(0),F-b_,z,'val_brique','west')
        for y in range(-3,F-b_): s.p(x,y,z,'lunar_stone_bricks')
s.g = ETAGE
for x in (-4,0,19,23):
    s.boite(x,18,14,x,21,14,'jade_fence'); s.p(x,17,14,'val_lampe_miel_haute')
s.g = TOIT
for x in (4,15): s.p(x,23,43,'val_lampe_miel'); s.perce.add((x,23,43))
# parvis
s.g = JARDIN
for x,f in ((3,'south'),(16,'south')):
    s.p(x,H,52,'val_socle'); [s.p(x,H+1+y,52,'val_valcorne',facing=f,part=y) for y in (0,1)]
for x in (2,17): s.p(x,H,50,'val_brasero'); s.p(x,H,53,'val_vase')
s.pnj(6,H,50,'gardien_espadon',0,'repos_plante'); s.pnj(13,H,50,'gardien_gantelets',0); s.pnj(4,H,33,'lancier_ivoire',90); s.pnj(15,H,33,'lancier_jade',-90); s.pnj(11,H,28,'val_habitant_ivoire',180); s.pnj(6,H,30,'val_habitant_jade_echarpe',180) if 0 else None
# ================= les tours habitées
s.g = ETAGE; s.p(0,27,45,'val_cloche')
s.p(19,22,45,'val_brasero'); s.meuble(17,22,47,'val_banc','north'); s.meuble(21,22,43,'val_banc','west')
s.g = ETAGE; s.pnj(8,10,43,'val_musicien_lyre_ilun',180); s.pnj(11,10,43,'val_musicien_flute_ilun',180); s.meuble(7,10,44,'val_banc','north'); s.meuble(12,10,44,'val_banc','north'); s.lampe(7,8,43); s.lampe(12,8,43); s.lampe(9,18,44) if 0 else None
s.p(5,10,45,'val_lampe_miel'); s.p(14,10,45,'val_lampe_miel')
for c,m in ((0,1),(19,-1)):
    w = 'west' if m > 0 else 'east'
    s.lit(c+m*1,16,45,'south' if 0 else 'north') if 0 else None
    s.lit(c+m*2,16,45,'north'); s.lit(c+m*0,16,45,'north') if 0 else None
    s.meuble(c,10,45,'val_table','south'); s.p(c,11,45,'val_service',facing='south'); s.meuble(c-m,10,45,'val_chaise','east' if m > 0 else 'west')
    s.meuble(c,H,45,'val_table','south')
s.garnir(16,42,22,48,16,coffre='temple'); s.garnir(-3,42,3,48,16,coffre='temple'); s.garnir(-3,42,3,48,H,coffre='offrandes')
for c in (0,19): s.garnir(c-3,42,c+3,48,H,'reserve',.7); s.garnir(c-3,42,c+3,48,10,'salle',.85); s.garnir(c-3,42,c+3,48,16,'chambre',.8)
BAT = s.fini(); PARCELLE = (-11,-24,32,59); DEPART = (9,1,62); CENTRE = (9.5,16); RECUL = 85
rue = rue([(9,58),(33,15)], PARCELLE)
DEDANS = [(0,F,20,19,33,46),(-8,F,9,27,33,20),(4,20,9,15,70,20),(-4,F,41,4,52,49),(15,F,41,23,52,49)]
OUVERT = [(-4,F,-14,23,13,8),(4,F,-21,15,26,-10),(5,F,47,14,12,49)]; TERRASSES = [(1,F,-9,18,30,4)]
BAIES = [(x,y,9) for x in range(7,13) for y in range(H,9)]+[(27,y,z) for y in range(H,9) for z in range(13,17)]+[(c+d*4,y,45+k) for c in (0,19) for d in (-1,1) for k in range(-2,3) for y in range(22,28)]+[(c+k,y,45+d*4) for c in (0,19) for d in (-1,1) for k in range(-2,3) for y in range(22,28)]
PIECES = {'nef': (9,H,30), 'croisée': (7,H,12), 'refuge': (-3,H,14), 'aile de la source': (21,H,14), 'bas-côté ouest': (2,H,27), 'bas-côté est': (17,H,27), 'galerie du cloître': (-2,H,0), 'jardin': (9,H,-8), 'mur des lanternes': (9,H,-16), 'offrandes': (2,H,46),
 'tribune': (9,10,44), 'salle des mages ouest': (2,10,46), 'chambre ouest': (0,16,44), 'cloche': (1,22,46), 'salle des mages est': (17,10,46), 'chambre est': (19,16,44), 'veille': (18,22,44)}
BUTS = {'grande porte': (9,H,46), 'parvis': (9,H,52), 'porte de la ruelle': (27,H,14)}
VUES = [('Parvis',.45,.22,1.25),('Façade',0,.12,1.15),('Est',1.45,.3,1.3),('Jardin',2.75,.55,1.2),('Ouest',-1.4,.3,1.3),('Dessus',0,1.5,1.5)]
