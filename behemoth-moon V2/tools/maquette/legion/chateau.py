"""Le château du Chef des Légions. Du sud au nord : douve de magma et châtelet, basse cour et enceinte, terrasse de douze blocs, grande salle du trône entre deux ailes,
donjon ; prison sous la salle, puits sous le donjon."""
from legion.style import *
from legion.pieces import *
import legion.caverne as antre
TITRE, SOUS, METIER = 'Le château du Chef des Légions', 'Légion écarlate', None
FICHE = fiche("Le Chef des Légions, debout sur sa pierre devant un trône où il ne s’assied pas. Autour de lui, toute une garnison, des mages sur chaque tour et des brasiers de levée à chaque passage. Sous la salle, une prison pleine. Et tout en bas, Varkhûn, qui dort.",
  "les trois colliers, au bord de l’île de Varkhûn. Chacun est plus grand que le précédent. Les trois sont brisés.",
  "les dresseurs ont posé une carcasse devant lui et sont repartis sans bruit. Ils veulent l’apprivoiser. Il ne s’est même pas réveillé.",
  "À ajouter : le château dans la page du Chef ; Varkhûn gardé sous le château, surveillé jour et nuit, trop fort pour être dressé. Il dort tant que personne ne le frappe. On ne dit pas à qui le Chef écrit, ni ce qu’il écoute au fond du puits.")
s = Fort(101); s.MINERAI = 0; INVISIBLES = {}; S = s.pierre
T, F0 = 12, -20                                                # sol de la terrasse ; fond du puits
TX, TZ0, TZ1 = 50, -106, 26
def pave(*a): return s.R.choices([PV,PV,R4],[7,3,1])[0]
def double(x0,z0,x1,z1,y0,y1,m=S):
    """mur de deux d'épaisseur ; x0..z1 : la face du dehors"""
    s.anneau(x0,z0,x1,z1,y0,y1,m); s.anneau(x0+1,z0+1,x1-1,z1-1,y0,y1,m)
def baie(x0,x1,y0,y1,z0,z1): s.vide(x0,y0,z0,x1,y1,z1); s.BAIES.extend((x,y,z) for x in range(x0,x1+1) for y in range(y0,y1+1) for z in range(z0,z1+1))
O = lambda k: 'east' if k > 0 else 'west'                       # vers le dehors, du côté k
D = lambda k: 'west' if k > 0 else 'east'
R_ = lambda k,a,b: (min(k*a,k*b),max(k*a,k*b))
# ================================================================ la terrasse
s.g = BAS
for x in range(-TX,TX+1):
    for z in range(TZ0,TZ1+1):
        bord = x in (-TX,TX) or z in (TZ0,TZ1)
        s.boite(x,-7,z,x,-1,z,'scorched_rock'); s.boite(x,0,z,x,T-1,z,S if bord else 'scorched_rock'); s.p(x,T,z,'legion_frise' if bord else pave())
        if bord:
            s.p(x,5,z,'legion_frise')
            if not (z == TZ1 and abs(x) <= 10):
                if (x+z)%2 == 0: s.p(x,T+1,z,R4); s.o(x,T+2,z,'merlon','south' if z == TZ1 else 'north' if z == TZ0 else 'west' if x < 0 else 'east')
                else: s.p(x,T+1,z,R4+'_dalle',type='bottom')
def appui(x,z,f):
    dx,_,dz = DV[f]; s.boite(x,-7,z,x,0,z,R4); s.contrefort(x,z,f,1,10); s.boite(x-dx,-7,z-dz,x-dx,0,z-dz,R4); s.contrefort(x-dx,z-dz,f,1,5)
for x in range(-36,37,6):
    if abs(x) > 14: appui(x,TZ1+1,'north')
    appui(x,TZ0-1,'south')
for z in range(-90,12,6): appui(-TX-1,z,'east'); appui(TX+1,z,'west')
for i in range(T):                                              # le grand escalier, dix-neuf de large
    z = TZ1+T-i
    for x in range(-9,10): s.boite(x,-1,z,x,i,z,R4) if i else s.p(x,0,z,PV); s.marche(x,1+i,z,PV,'north'); s.vide(x,2+i,z,x,T+8,z)
    for x in (-11,-10,10,11): s.boite(x,-1,z,x,min(T+1,2+i),z,R4)
for k in (-1,1):
    s.boite(min(k*10,k*12),-1,TZ1+T+1,max(k*10,k*12),2,TZ1+T+3,R4); braise(s,k*11,3,TZ1+T+2,2)
    s.boite(min(k*10,k*12),T+1,TZ1-1,max(k*10,k*12),T+2,TZ1+1,R4); s.boite(min(k*10,k*12),0,TZ1+1,max(k*10,k*12),T,TZ1+1,R4); braise(s,k*11,T+3,TZ1,2)
# ================================================================ la salle du trône : 49 de large, 70 de long
s.g = ETAGE
HX, HZ0, HZ1, HE = 26, -58, 14, 44                             # murs de deux ; égout du toit
E = [T,20,28,36]
double(-HX,HZ0,HX,HZ1,T+1,HE,S)
for y in (E[1],E[2],E[3],HE): s.anneau(-HX,HZ0,HX,HZ1,y,y,'legion_frise')
WX0, WX1, WZ0, WZ1, REF = 27, 45, -47, 1, -22                  # ailes : x de 27 à 43 dedans, mur du dehors double
for k in (-1,1):
    a,b = R_(k,WX0,WX1-2)
    for z in (WZ0,WZ1): s.boite(*(a,T+1,z),*(b,E[3],z),S)
    for x in (WX1-1,WX1): s.boite(k*x,T+1,WZ0,k*x,E[3],WZ1,S)
    s.boite(a,T+1,REF,b,E[3]-1,REF,S)
    for y in E[1:]:
        s.boite(a,y,WZ0+1,b,y,WZ1-1,BO if y < E[3] else PV)
        s.boite(k*WX1,y,WZ0,k*WX1,y,WZ1,'legion_frise'); s.boite(a,y,WZ0,b,y,WZ0,'legion_frise'); s.boite(a,y,WZ1,b,y,WZ1,'legion_frise')
    for y in E[:3]: baie(*R_(k,33,35),y+1,y+4,REF,REF)
    # vers la salle : portes en bas et sur la tribune, balcons au second
    for z in (-11,-33):
        for y in E[:2]: baie(*R_(k,25,26),y+1,y+4,z-1,z+1); s.boite(k*25,y+5,z-1,k*25,y+5,z+1,'legion_plaque')
    for z in (-1,-11,-21,-31,-41):
        if z == -21: continue
        baie(*R_(k,25,26),E[2]+1,E[2]+4,z-1,z+1)
        for i in (-1,0,1): s.o(k*25,E[2]+1,z+i,'bastingage',D(k),raccord=0)
        for x in (25,26): s.marche(k*x,E[2]+4,z-1,R4,'north',True); s.marche(k*x,E[2]+4,z+1,R4,'south',True)
    for z in (-1,-11,-21,-31,-41,9):                            # jour au-dessus des ailes
        s.vide(k*25,E[3]+2,z-1,k*25,E[3]+4,z+1); rosace(s,k*26,E[3]+2,z,O(k)); s.BAIES += [(k*25,E[3]+j,z+i) for j in (2,3,4) for i in (-1,0,1)]
    for z in (4,-6,-16,-26,-36,-46): s.contrefort(k*27,z,D(k),E[3]+1 if z < 1 else T+1,HE-1)
# piles, arcs et tribunes
PZ = (4,-6,-16,-26,-36); GZ0 = -45
for k in (-1,1):
    a,b = R_(k,16,24)
    s.boite(a,E[1],GZ0,b,E[1],HZ1-2,BO)
    s.boite(k*15,E[1],GZ0,k*15,E[1],HZ1-2,'legion_frise'); s.boite(k*14,E[1],GZ0,k*14,E[1],HZ1-2,R4+'_dalle',type='top')
    s.boite(k*15,E[1]-1,GZ0,k*15,E[1]-1,HZ1-2,R4)
    for z in range(GZ0,HZ1-1): s.o(k*15,E[1]+1,z,'bastingage',D(k),raccord=0)
    for x in range(a,b+1): s.o(x,E[1]+1,GZ0,'bastingage','north',raccord=0)
    s.poteau(k*15,E[1]+1,GZ0)
    for z in PZ:
        pile(s,k*15,z,T+1,E[1]-1,1,['legion_banniere_chef','legion_banniere_korvath' if k > 0 else 'legion_banniere_ysmera'][z%4 == 0],(D(k),),4)
        s.boite(k*14,E[1],z-1,k*16,E[1],z+1,'legion_frise')
        s.boite(k*14,E[1]+1,z-1,k*16,HE,z+1,R4); [s.boite(k*14,y,z-1,k*16,y,z+1,'legion_frise') for y in (30,)]
        etendard(s,k*13,E[1]+3,z,D(k)) if 0 else s.haut2(k*13,E[1]+5,z,'legion_banniere_chef',D(k)); s.haut2(k*13,E[1]+13,z,'legion_banniere_chef',D(k))
        s.o(k*13,E[1]+2,z,'console',D(k)); s.o(k*13,E[1]+3,z,'lanterne')
        for j,x in enumerate((13,12,11,10,9)):                  # l'arc qui porte la ferme
            s.boite(k*x,HE-4+j,z-1,k*x,HE,z+1,R4)
            for i in (-1,0,1): s.marche(k*x,HE-5+j,z+i,R4,O(k),True)
        s.boite(*(R_(k,17,24)[0],HE-1,z-1),*(R_(k,17,24)[1],HE,z+1),R4); s.o(k*17,E[1]+6,z,'lanterne') if 0 else None
    for z in (-1,-11,-21,-31,9,-41):                            # arcs entre les piles, sous la tribune
        n0,n1 = (6,HZ1-2) if z == 9 else (GZ0,-38) if z == -41 else (z-3,z+3)
        s.marche(k*15,E[1]-2,n0,R4,'north',True) if z != -41 else None; s.marche(k*15,E[1]-2,n1,R4,'south',True) if z != 9 else None
for z in PZ: s.boite(-14,HE,z-1,14,HE,z+1,R4); s.boite(-14,HE,z,14,HE,z,'legion_frise')
s.boite(-14,E[1],9,14,E[1],HZ1-2,BO); s.boite(-14,E[1],8,14,E[1],8,'legion_frise')    # tribune du fond, au-dessus de l'entrée
for x in range(-14,15): s.o(x,E[1]+1,8,'bastingage','north',raccord=0)
for k in (-1,1):
    for z in range(9,HZ1-1): s.p(k*15,E[1]+1,z,'air')
    s.poteau(k*15,E[1]+1,8)
# le sol du combat
CZ = -20                                                        # la pierre où il attend
for x in range(-24,25):
    for z in range(HZ0+2,HZ1-1):
        d = math.hypot(x,z-CZ); t = math.degrees(math.atan2(z-CZ,x))%45; e = min(t,45-t)*d*math.pi/180
        m = 'scarlet_magma' if 12.3 <= d < 13.3 and e > 1.6 or abs(x) == 5 and (5 < z < 12 or -44 < z < -34) and z%3 else 'scarlet_magma' if abs(x) in (20,21) and -44 < z < 6 and not any(abs(z-q) <= 2 for q in (-11,-33)) else 'sanguinite_block' if 11.3 <= d < 12.3 else R4 if 5.4 <= d < 6.4 or 12.3 <= d < 13.2 or 6 < d < 12 and e < .6 or abs(x) in (18,19,22) else 'legion_plaque' if d < 1.2 else s.R.choices([PV,'scorched_rock'],[16,1])[0]
        s.p(x,T,z,m)
s.p(0,T,CZ,'veille_du_chef',facing='south',lit=True); s.pnj(0,T+1,CZ,'chef_des_legions',0,'chef.garde',1.)
# le dais : six marches, puis le trône
DZ = -45
for i in range(6):
    z0 = DZ-1-i*(1 if i < 5 else 1); w = 11-i
    s.boite(-w,T+1+i,HZ0+2,w,T+1+i,z0-1,R4)
    for x in range(-w,w+1): s.marche(x,T+1+i,z0,R4 if i%2 else PV,'north')
    for k in (-1,1):
        for z in range(HZ0+2,z0+1): s.p(k*w,T+1+i,z,R4)
Y = T+7
s.boite(-5,Y-1,HZ0+2,5,Y-1,DZ-7,PV)
s.haut2(0,Y+1,-54,'legion_siege','south'); s.boite(-1,Y,-55,1,Y,-54,R4); [s.marche(x,Y,-53,R4,'north') for x in (-1,0,1)]
s.boite(-3,Y,-56,3,Y+13,-56,R4); s.boite(-1,Y+4,-56,1,Y+13,-56,'sanguinite_block'); s.boite(-4,Y,-56,-4,Y+9,-56,'charred_log',axis='y'); s.boite(4,Y,-56,4,Y+9,-56,'charred_log',axis='y')
for x,h in ((-4,10),(-3,14),(-2,15),(-1,16),(0,18),(1,16),(2,15),(3,14),(4,10)): s.boite(x,Y+10,-56,x,Y+h-1,-56,R4) if abs(x) == 4 and 0 else s.boite(x,min(Y+13,Y+h-1),-56,x,Y+h-1,-56,R4); s.o(x,Y+h,-56,'fleche')
s.o(0,Y+3,-55,'tusker'); s.o(0,Y+3,-56,'sentinelle') if 0 else None
for k in (-1,1):
    s.p(k*4,Y,-53,'legion_plaque'); s.p(k*4,Y+1,-53,'legion_fanal',facing='south',lit=True); s.p(k*3,Y,-52,'legion_prisme',facing='south')
    etendard(s,k*8,T+14,HZ0+2,'south'); etendard(s,k*8,T+17,HZ0+2,'south'); etendard(s,k*8,T+20,HZ0+2,'south'); etendard(s,k*18,T+14,HZ0+2,'south'); etendard(s,k*18,T+17,HZ0+2,'south')
    epee(s,k*18,T+1,-50,26); braise(s,k*12,T+1,-46,3); braise(s,k*22,T+1,-55,2)
    baie(*R_(k,12,14),T+1,T+5,HZ0,HZ0+1); s.boite(*(R_(k,12,14)[0],T+6,HZ0+1),*(R_(k,12,14)[1],T+6,HZ0+1),'legion_plaque')
for ox,oy in ((0,42),(-3,42),(3,42),(0,45),(0,39)): s.vide(ox-1,oy-1,HZ0+1,ox+1,oy+1,HZ0+1); rosace(s,ox,oy-1,HZ0,'north') if 0 else [s.p(ox-1+p%3,oy-1+p//3,HZ0+1,'legion_rosace',facing='south',part=p) for p in range(9)]
for k in (-1,1):                                                # les bas-côtés
    for z in (-1,-21): s.haut2(k*24,T+1,z,'legion_sentinelle',D(k)) if 0 else levee(s,k*23,T+1,z,'ligne' if z == -1 else 'briseur')
    levee(s,k*23,T+1,-42,'mage')
    for z in (6,-6,-16,-26,-38): s.haut2(k*24,T+1,z,'legion_sentinelle',D(k)); s.haut2(k*24,T+4,z,'legion_banniere_chef',D(k)) if z != -16 else None
    for z in (-1,-21,-41): s.o(k*24,T+4,z,'console',D(k)); s.o(k*24,T+5,z,'lanterne')
    for z in (9,-1,-11,-21,-31,-41): s.o(k*19,E[1]-1,z,'lanterne_haute')
    for z in (6,-6,-16,-21,-26,-37,-41): s.o(k*24,E[1]+4,z,'console',D(k)); s.o(k*24,E[1]+5,z,'lanterne'); s.o(k*19,E[1]+1,z-2,'lanterne') if z in (6,-16,-37) else None
    levee(s,k*23,E[1]+1,-23,'vigie'); levee(s,k*23,E[1]+1,2,'mage'); s.pnj(k*18,E[1]+1,-11,'vigie_de_sang' if 0 else 'legionnaire_de_ligne',D(k) == 'west' and 90 or -90,'garde'); s.o(k*23,E[1]+1,-30,'baril'); s.o(k*24,E[1]+1,-30,'caisse'); s.o(k*24,E[1]+1,-40,'caisse'); s.o(k*24,E[1]+1,-39,'baril')
    s.haut2(k*24,E[1]+1,7,'legion_arsenal',D(k)); s.haut2(k*24,E[1]+1,8,'legion_arsenal',D(k))
s.p(0,E[1]+1,11,'legion_gong',facing='north',lit=False)
for z in (-1,-11,-21,-31): lustre(s,0,HE+20,z,38+(z%4),3)
for z in (-41,-50): lustre(s,0,HE+20,z,30,2)
for k in (-1,1):
    for z in (-1,-11,-21,-31): lustre(s,k*8,HE+14,z,28,2)
# le toit
C = toits.poser(s,[prisme(-HX-1,HZ0-1,HX+1,HZ1+1,HE+1,[1]*27,forme='pignon',bouts=(False,True),axe='z',mat=TU,rive=BO,faite=False)])
toits.pignons(s,{(x,z): S for x in range(-HX,HX+1) for z in (HZ0,HZ0+1,HZ1-1,HZ1)},ETAGE); s.g = ETAGE
for z in PZ+(-46,):                                             # les fermes de bois
    for k in (-1,1):
        for i in range(0,24): q = (k*(24-i),HE+1+i,z); s.log(*q,q[0],q[1]+1,q[2]) if q not in s.b and (q[0],q[1]+1,q[2]) not in s.b else None
    s.log(-12,HE+12,z,12,HE+12,z,'x'); s.log(0,HE+13,z,0,HE+24,z)
s.log(0,HE+25,HZ0+2,0,HE+25,HZ1-2,'z')
for z in (-1,-11,-21,-31,-41,-50): s.boite(0,HE+21,z,0,HE+24,z,'legion_chaine',facing='south'); [s.boite(k*8,HE+15,z,k*8,HE+16,z,'legion_chaine',facing='south') for k in (-1,1) if z > -40]; None
for k in (-1,1):
    for z in range(-46,13): s.log(k*8,HE+17,z,k*8,HE+17,z,'z') if (k*8,HE+17,z) not in s.b else None
# la façade
baie(-4,4,T+1,T+7,HZ1-1,HZ1)
s.boite(-9,T+1,HZ1+1,9,T+19,HZ1+5,S)
for z,w,h in ((HZ1+1,4,11),(HZ1+2,5,12),(HZ1+3,5,12),(HZ1+4,6,13),(HZ1+5,6,13)):
    s.vide(-w,T+1,z,w,T+h,z); s.BAIES += [(x,y,z) for x in range(-w,w+1) for y in range(T+1,T+h+1)]
    for j,x in enumerate((w,w-1,w-2)):
        for k in (-1,1): s.boite(k*x,T+h-2+j,z,k*x,T+h,z,R4) if j else s.boite(k*x,T+h-2,z,k*x,T+h,z,R4); s.marche(k*x,T+h-3+j,z,R4,O(k),True)
s.boite(-4,T+8,HZ1,4,T+8,HZ1,'legion_plaque'); rosace(s,0,T+9,HZ1,'south') if 0 else None; s.o(0,T+9,HZ1+1,'tusker')
s.boite(-9,T+19,HZ1+1,9,T+19,HZ1+5,'legion_frise')
for x in range(-9,10): s.creneau(x,T+20,HZ1+5,'south',x)
for z in range(HZ1+1,HZ1+5): s.creneau(-9,T+20,z,'west',z); s.creneau(9,T+20,z,'east',z)
for k in (-1,1):
    fut(s,k*8,HZ1+6,T+1,T+12); s.p(k*8,T+13,HZ1+6,'legion_plaque'); s.p(k*8,T+14,HZ1+6,'legion_brasero',facing='south',lit=True)
    epee(s,k*15,T+1,HZ1+4,22); s.haut2(k*4,T+4,HZ1+2,'legion_banniere_chef',D(k)) if 0 else None
    for y in (T+22,T+26): etendard(s,k*13,y,HZ1+1,'south'); 
    etendard(s,k*20,T+16,HZ1+1,'south'); etendard(s,k*20,T+19,HZ1+1,'south'); rosace(s,k*13,T+13,HZ1,'south'); s.vide(k*13-1,T+13,HZ1-1,k*13+1,T+15,HZ1-1)
    s.o(k*5,T+4,HZ1+1,'console','south') if 0 else None
for i in (-1,0,1):                                              # la grande rose
    for j in (-1,0,1): s.vide(i*3-1,33+j*3,HZ1-1,i*3+1,35+j*3,HZ1-1); rosace(s,i*3,33+j*3,HZ1,'south')
for x in range(-6,7):
    for y in range(28,41):
        if max(abs(x),abs(y-34)) in (5,6) and (x,y,HZ1) in s.b: s.p(x,y,HZ1,'legion_frise' if max(abs(x),abs(y-34)) == 5 else R4)
EMB = ['....X....','X..XXX..X','XX.XXX.XX','XX..X..XX','XXX.X.XXX','.XXXXXXX.','..XXXXX..','...XXX...','....X....']
for j,l in enumerate(EMB):
    for i,ch in enumerate(l):
        if ch == 'X':
            for a in (0,1):
                for b in (0,1):
                    q = ((i-4)*2+a-(1 if i > 4 else 0) if i != 4 else a-0,HE+17-j*2-b,HZ1+1)
                    if i == 4 and a: q = (-1,q[1],q[2]); s.p(1,q[1],q[2],'sanguinite_block')
                    if (q[0],q[1],HZ1) in s.b: s.p(*q,'sanguinite_block')
for k in (-1,1): tourelle(s,k*29,15,5.4,T+1,58,ban='legion_banniere_chef')
# créneaux et fenêtres des ailes
s.g = ETAGE
for k in (-1,1):
    for z in range(WZ0,WZ1+1): s.creneau(k*WX1,E[3]+1,z,O(k),z)
    for x in range(WX0+1,WX1):
        for z,f in ((WZ0,'north'),(WZ1,'south')): s.creneau(k*x,E[3]+1,z,f,x)
    for y in E[:3]:
        for z in (-3,-9,-15,-19,-26,-32,-38,-43):
            for j in (3,4,5): s.o(k*WX1,y+j,z,'barreaux',O(k),raccord=0); s.p(k*(WX1-1),y+j,z,'air'); s.BAIES += [(k*WX1,y+j,z),(k*(WX1-1),y+j,z)]
        for x in (31,37): 
            for j in (3,4): s.archere(k*x,y+j,WZ1,'south'); s.archere(k*x,y+j,WZ0,'north')
    for z in (-6,-12,-22,-29,-35,-41,WZ0,WZ1): s.boite(k*(WX1+1),T+1,z,k*(WX1+1),T+2,z,R4) if 0 else s.contrefort(k*(WX1+1),z,D(k),T+1,E[3]-2); 
    for z in (-3,-15,-26,-38): s.haut2(k*(WX1+1),E[2]+6 if 0 else E[1]+6,z,'legion_banniere_korvath' if k > 0 else 'legion_banniere_ysmera',O(k)) if 0 else None
    for y in (E[1]+2,E[2]+2): etendard(s,k*34,y,WZ1+1,'south')
    X = R_(k,42,43); monte2(s,X,-4,8,E[0],-1); monte2(s,X,-27,8,E[1],-1); monte2(s,X,-4,8,E[2],-1)
# ================================================================ la prison, sous la salle
s.g = BAS
s.boite(-28,1,-11,28,6,5,'air'); s.boite(-28,0,-11,28,0,5,PV); s.boite(-28,7,-11,28,7,5,R4)
for z0,z1,f,zb in ((2,5,'north',1),(-11,-8,'south',-7)):
    s.boite(-28,1,zb,28,6,zb,S); s.boite(-28,6,z0,28,6,z1,'scorched_rock')
    for x in range(-27,29,5): s.boite(x,1,z0,x,5,z1,S)
    s.boite(-28,1,z0,-28,5,z1,S)
    for i in range(11):
        x = -25+5*i
        for p in (0,1): s.p(x,1+p,zb,'legion_cachot',facing=f,part=p,open=False,mouvement=False)
        for u in (x-1,x+1,x+2):
            for y in (1,2,3): s.o(u,y,zb,'barreaux',f,raccord=0)
        s.o(x+2 if f == 'north' else x-1,1,5 if f == 'north' else -11,'paillasse',f); s.o(x,1,5 if f == 'north' else -11,['gamelle','baril','anneaux','gamelle'][i%4] if i%4 != 2 else 'gamelle',f); s.o(x,5,3 if f == 'north' else -9,'lanterne_haute')
        if i%3 == 1: s.o(x+(0 if f == 'north' else 1),3,5 if f == 'north' else -11,'anneaux',f)
    for x in range(-27,29,5): s.o(x,4,zb+DV[f][2],'console',f); s.o(x,5,zb+DV[f][2],'lanterne')
# les prisonniers : vingt-deux cellules, tous les peuples mêlés, aucun voisin du même
CAPTIFS = ['val_forgeron_jade','croissant_voyageur_1','archer_nu','val_soigneur_ivoire_echarpe','croissant_cartographe_3',None,'rempart_ivoire_nu','val_musicien_lyre_rives','croissant_voyageur_2','prismiste_jade_nu','val_astronome_turquoise_apparat',
           'croissant_intendante_2','lancier_nu','val_aubergiste_ivoire','croissant_voilier_3','soigneuse','val_passeur_jade','eclaireuse_ivoire_nu','croissant_voyageur_3','val_veilleur_turquoise',None,'val_intendant_jade_apparat']
for i,q in enumerate(CAPTIFS):
    k = i//11; x = -25+5*(i%11); z = (-9,-10,-8)[i%3] if k else (3,4,2)[i%3]; u = x+(-1,1,0,1,-1)[i%5]
    if not q: s.p(x+1,1,-10 if k else 4,'squelette_humain',facing='south' if k else 'north'); continue
    if (u,1,z) in s.b and s.b[u,1,z][0] != 'air': u = x
    s.pnj(u,1,z,q,(0 if k else 180)+(20,-25,0,35)[i%4],'repos',round(.37*i%2,2))
for x,z,n in ((-24,4,'laize'),(-9,4,'caisse'),(6,-10,'caisse'),(21,-10,'laize'),(16,4,'baril')): s.o(x,1,z,n,'north' if z > 0 else 'south') if s.b.get((x,1,z),('air',))[0] == 'air' else None
for x in (-18,-3,12): s.boite(x,6,-6,x,6,0,'charred_log',axis='z')
s.p(-20,1,-10,'croissant_lanterne')
s.p(25,1,-6,'legion_registre',facing='south',lit=True); s.o(26,1,-6,'paillasse','south'); s.o(28,1,-3,'rayonnage','west'); s.coffre(28,1,-4,'west','chateau'); s.o(28,1,-5,'baril'); s.haut2(28,1,-6,'legion_arsenal','west'); s.pnj(24,1,-3,'briseur_ecarlate',-90,'garde'); s.pnj(-12,1,-2,'legionnaire_de_ligne',90,'marche',.3)
levee(s,-5,1,-5,'ligne'); levee(s,15,1,-1,'briseur')
s.boite(-37,1,-3,-29,5,2,'air'); s.boite(-37,0,-3,-29,0,2,PV); s.boite(-38,1,-3,-38,5,2,S); s.boite(-37,1,3,-29,5,3,S); s.boite(-28,1,-3,-28,4,0,'air'); s.boite(-29,1,-4,-29,5,-4,S)
monte2(s,(-34,-33),-4,12,0,-1); s.g = BAS
for x in range(-37,-29):
    if x not in (-34,-33): s.boite(x,1,-4,x,5,-4,S)
s.p(-35,5,-7,'air'); s.p(-35,4,-7,'air'); s.o(-35,4,-7,'console','east'); s.o(-35,5,-7,'lanterne'); s.p(-32,9,-11,'air'); s.p(-32,8,-11,'air'); s.o(-32,8,-11,'console','west'); s.o(-32,9,-11,'lanterne')
s.o(-36,3,2,'console','north'); s.o(-36,4,2,'lanterne'); s.o(-31,3,2,'console','north'); s.o(-31,4,2,'lanterne'); s.o(-37,1,1,'baril'); s.o(-37,1,0,'caisse')
# ================================================================ l'escalier de la bête et l'antre de Varkhûn
VX = 23; BY = -51                                              # tête de l'escalier ouvert ; niveau du balcon (où l'on marche)
SOLA = antre.creuse(s,BAS,garder=[(-26,-2,36,12),(-14,-20,-2,6)],degager=[(-22,-90,1,24,BY+7,9),(14,BY,-5,34,BY+9,9)])
s.g = BAS
def voute(x0,y0,z0,x1,y1,z1,sol=PV):
    """galerie maçonnée : x0..z1 l'air, murs, sol et voûte autour"""
    for x in range(x0-1,x1+2):
        for z in range(z0-1,z1+2):
            for y in range(y0-1,y1+2):
                q = (x,y,z); d = x0 <= x <= x1 and z0 <= z <= z1 and y0 <= y <= y1
                if d: s.p(*q,'air')
                elif s.b.get(q,('',))[0] != 'air' or y == y0-1: s.p(*q,sol if y == y0-1 else S())
def descente(xs,z0,n,pas,Y0,h_=7):
    """escalier droit de n marches entre deux murs ; Y0 : niveau de départ"""
    for i in range(n):
        z = z0+pas*i; y = Y0-1-i; h = h_-(y+h_+1 == 0)
        for x in range(xs[0]-1,xs[1]+2):
            if xs[0] <= x <= xs[1]: s.p(x,y-1,z,'scorched_rock'); s.marche(x,y,z,PV if (i//2)%2 else R4,'south' if pas < 0 else 'north'); s.vide(x,y+1,z,x,y+h,z); s.p(x,y+h+1,z,S())
            else: s.boite(x,y-1,z,x,y+h+1,z,S)
        if i%5 == 2:
            for x,f in ((xs[0],'east'),(xs[1],'west')): s.o(x,y+4,z,'console',f); s.o(x,y+5,z,'lanterne')
voute(31,1,-7,46,8,4)                                           # le vestibule : la porte de la bête
s.boite(29,1,-3,30,5,1,S); s.boite(29,1,-2,30,4,0,'air'); s.boite(28,0,-2,30,0,0,PV)
for z in (-6,3): fut(s,33,z,1,8); fut(s,43,z,1,8)
voute(36,-25,-41,46,-18,-34); voute(42,BY,-7,46,BY+8,0); voute(33,BY,-5,41,BY+7,0)
descente((36,40),-8,26,-1,1); descente((42,46),-33,26,1,-25)
s.boite(41,BY,-5,41,BY+6,0,'air'); s.boite(41,-25,-41,41,-19,-35,'air')
for x in range(36,41): s.p(x,0,-7,PV)
for x in (35,41): s.haut2(x,1,-7,'legion_sentinelle','south'); s.haut2(x,5,-6,'legion_banniere_korvath','south') if 0 else None
for x in (34,42): etendard(s,x,3,-7,'south')
s.boite(35,8,-7,41,8,-7,'legion_plaque'); s.o(38,7,-7,'tusker') if 0 else None
for x in (36,38,40): s.o(x,8,-6,'chaine'); s.o(x,7,-6,'lanterne_haute')
for z in (-5,2): s.o(46,3,z,'console','west'); s.o(46,4,z,'lanterne'); s.o(31,3,z,'console','east'); s.o(31,4,z,'lanterne')
levee(s,44,1,2,'briseur'); levee(s,33,1,-4 if 0 else 1,'ligne') if 0 else None
s.haut2(46,1,-1,'legion_arsenal','west'); s.haut2(46,1,0,'legion_arsenal','west'); s.o(39,1,4,'caisse'); s.o(40,1,4,'baril'); s.tonneau(41,1,4,'chateau'); s.p(38,1,3,'carcasse_de_bete') if 0 else None
for x,z in ((38,-41),(44,-41)): s.o(x,-22,z,'console','south'); s.o(x,-21,z,'lanterne')
s.haut2(46,-25,-38,'legion_sentinelle','west'); s.p(37,-25,-40,'legion_brasero',facing='south',lit=True); levee(s,41,-25,-39,'ligne')
s.o(44,BY+3,0,'console','north'); s.o(44,BY+4,0,'lanterne'); s.o(46,BY+3,-4,'console','west'); s.o(46,BY+4,-4,'lanterne')
for x in (39,37): s.o(x,BY+3,-5,'console','south'); s.o(x,BY+4,-5,'lanterne')
# le balcon : la première vue sur la bête
for x in range(20,33):
    for z in range(-5,9):
        s.p(x,BY-1,z,'legion_frise' if x == 20 or z in (-5,8) else PV); s.p(x,BY-2,z,R4) if x > 20 and -5 < z < 8 else None
        for j in range(3,3+max(0,(x-22)//1)): 
            if (x,BY-j,z) in s.b and s.b[x,BY-j,z][0] == 'air' and -4 < z < 7: s.p(x,BY-j,z,S())
for z in range(-5,9):
    if not 3 <= z <= 7: s.p(20,BY,z,R4); s.o(20,BY+1,z,'fleche') if z%2 else None
for x in range(21,33):
    for z in (-5,8):
        if s.b.get((x,BY,z),('air',))[0] == 'air': s.p(x,BY,z,R4); s.o(x,BY+1,z,'fleche') if x%2 else None
for z in (3,4,5,6,7): s.p(20,BY-1,z,PV)
s.haut2(22,BY,-2,'legion_longue_vue','west'); braise(s,22,BY,-4 if 0 else 1,2) if 0 else None; braise(s,29,BY,6,2); s.p(24,BY,-4,'legion_brasero',facing='south',lit=True); s.p(27,BY,-4,'legion_registre',facing='south',lit=True); s.coffre(30,BY,-4,'south','chateau')
s.pnj(24,BY,-1,'aiguilleur_de_sang',90,'aiguilleur.attente'); s.pnj(30,BY,2,'briseur_ecarlate',90,'garde')
# l'escalier ouvert : un viaduc de quarante-quatre marches le long de la paroi
for i in range(44):
    x = 19-i; y = BY-1-i
    for z in range(3,8): s.marche(x,y,z,PV if (i//2)%2 else R4,'east'); s.p(x,y-1,z,S()); s.p(x,y-2,z,S())
    for z in (2,8):
        s.boite(x,y-2,z,x,y,z,S); casse = z == 2 and 17 <= i <= 21
        if not casse: s.p(x,y+1,z,R4); s.p(x,y+2,z,R4) if i%4 == 0 else None; s.o(x,y+3,z,'lanterne') if i%4 == 0 else None
    p = min(i%11,10-i%11)                                       # arcs : pleins près des piles, vides au milieu
    for z in range(2,9):
        fond = SOLA.get((x,z),-95); bas = fond if p <= 1 else max(fond,y-2-(5-p)**2//2-1) if p < 5 else y-2
        for yy in range(min(bas,y-3),y-2): s.p(x,yy,z,S()) if s.b.get((x,yy,z),('air',))[0] == 'air' or p <= 1 and yy >= fond-1 else None
        if p <= 1: s.boite(x,fond-2,z,x,fond-1,z,'scorched_rock')
AY = -95
for x in range(-34,-24):                                        # le palier d'en bas
    for z in range(1,10): s.vide(x,AY,z,x,AY+4,z); s.p(x,AY-1,z,PV if s.R.random() < .7 else 'scorched_rock')
for z in range(3,8): s.p(-25,AY,z,'air')
def plat(x0,z0,x1,z1,m=None):
    for x in range(x0,x1+1):
        for z in range(z0,z1+1): s.vide(x,AY,z,x,AY+5,z); s.p(x,AY-1,z,(m or pave)()) 
plat(-34,-3,-6,1,lambda: s.R.choices([PV,'scorched_rock','scarlet_ash'],[3,3,1])[0])
for z in range(-16,-2):                                         # le pont sur le magma
    for x in range(-11,-4): s.p(x,AY-1,z,PV if x not in (-11,-5) else 'legion_frise'); s.p(x,AY-2,z,R4); s.vide(x,AY,z,x,AY+5,z)
    for x in (-11,-5): s.p(x,AY,z,R4+'_dalle',type='bottom') if (z*7+x)%5 else s.p(x,AY,z,R4)
for z,x in ((-16,-11),(-16,-5),(-3,-11),(-3,-5)): s.boite(x,AY,z,x,AY+2,z,R4); s.p(x,AY+3,z,'feu_legion',facing='south',lit=True)
# l'île : il dort au milieu ; on essaie de le dresser, rien n'a tenu (Alexandre, 30/12)
s.pnj(-8,AY,-44,'varkhun',180,'sleep')
for a in (25,155,215,325):
    x,z = round(-8+26*math.cos(math.radians(a))),round(-44+26*math.sin(math.radians(a)))
    s.boite(x-1,AY-1,z-1,x+1,AY+1,z+1,R4); s.boite(x-1,AY+2,z-1,x+1,AY+2,z+1,R4+'_dalle',type='bottom'); s.boite(x,AY+2,z,x,AY+6,z,'legion_plaque'); s.boite(x,AY+7,z,x,AY+7,z,R4)
    for i,j,f in ((2,0,'east'),(-2,0,'west'),(0,2,'south'),(0,-2,'north')): s.p(x+i,AY,z+j,'legion_anneaux',facing=f)
for x,z,l in ((-22,-34,22),(6,-34,17),(-24,-56,26),(9,-57,14),(-8,-66,19)):            # tronçons qui pendent encore de la voûte
    top = next((y for y in range(-80,-20) if s.b.get((x,y,z),('air',))[0] != 'air'),None)
    if top: s.boite(x,top-l,z,x,top-1,z,'legion_chaine',facing='south'); s.p(x,top-l-1,z,'legion_plaque')
def seme(L):
    for x,z,n,kw in L:
        if (x,z) in SOLA and s.b.get((x,SOLA[x,z],z),('',))[0] == 'air' and s.b.get((x,SOLA[x,z]-1,z),('',))[0] in ('scorched_rock','scarlet_ash',PV): s.p(x,SOLA[x,z],z,n,**kw)
[s.p(x,SOLA[x,z],z,'feu_legion',facing='south',lit=True) for x,z in ((-41,-103),(24,-100),(40,-60),(-60,-40),(30,-16),(38,-20),(41,-16),(34,-28)) if (x,z) in SOLA and s.b.get((x,SOLA[x,z],z),('',))[0] == 'air']
def collier(x0,z0,r,axe,trou):
    """collier forgé pour la bête, debout dans la cendre, brisé"""
    for a in range(0,360,3):
        if trou[0] <= a <= trou[1]: continue
        c = round(r*math.cos(math.radians(a))); h = round(r*math.sin(math.radians(a))); q = (x0+c,AY+r-2+h,z0) if axe == 'x' else (x0,AY+r-2+h,z0+c)
        if q[1] < AY-1: continue
        for e in (0,1): p = (q[0],q[1],q[2]+e) if axe == 'x' else (q[0]+e,q[1],q[2]); s.p(*p,'legion_plaque' if min((a-trou[1])%360,(trou[0]-a)%360) < 260//(r*2) else R4)
    for k_ in (-1,1):                                           # la pointe du fermoir, à terre
        x,z = (x0+k_*(r+2),z0) if axe == 'x' else (x0,z0+k_*(r+2)); s.p(x,AY,z,'legion_plaque') if s.b.get((x,AY,z),('',))[0] == 'air' and s.b.get((x,AY-1,z),('air',))[0] != 'air' else None
collier(-35,-45,3,'z',(60,120)); collier(18,-45,5,'z',(50,115)); collier(-3,-69,7,'x',(75,130))
for x,z in ((-10,-24),(-6,-23),(-12,-22),(-3,-25)): s.p(x,AY,z,'carcasse_de_bete',facing='south') if s.b.get((x,AY,z),('',))[0] == 'air' else None
for x,z in ((-14,-21),(-1,-22),(-17,-25),(3,-27)): s.p(x,AY,z,'ossements',facing='east') if s.b.get((x,AY,z),('',))[0] == 'air' else None
# le poste des dresseurs, au pied de l'escalier : ils le surveillent jour et nuit
plat(-47,-5,-35,5,lambda: s.R.choices([PV,'scorched_rock','scarlet_ash'],[3,2,2])[0])
s.g = JARDIN; s.tente(-46,-4,5,y=AY,garnie=1); s.g = BAS
for x in (-38,-37,-36): s.p(x,AY,4,BO+'_dalle',type='top'); s.o(x,AY,5,'tabouret','north')
s.p(-37,AY+1,4,'legion_codex',facing='north',lit=True); s.o(-38,AY+1,4,'gamelle'); s.haut2(-39,AY,-5,'legion_arsenal','south'); s.haut2(-38,AY,-5,'legion_arsenal','south')
for x,z,n in ((-36,-5,'caisse'),(-35,-5,'caisse'),(-35,-4,'baril'),(-41,5,'baril'),(-42,5,'caisse')): s.o(x,AY,z,n)
s.o(-36,AY+1,-5,'caisse'); s.p(-38,AY,0,'legion_brasero',facing='south',lit=True); s.boite(-40,AY,3,-40,AY+2,3,'legion_plaque')
for x,z in ((-43,4),(-44,4)): s.p(x,AY,z,'carcasse_de_bete',facing='east')
for x,z,w,q,g in ((-20,-3,180,'aiguilleur_de_sang','aiguilleur.attente'),(-15,-1,180,'aiguilleur_de_sang','aiguilleur.attente'),(-13,0,180,'briseur_ecarlate','garde'),(-35,2,-90,'graveur_des_sceaux','graveur.attente'),(-37,-2,-110,'legionnaire_de_ligne','garde'),(-26,0,160,'legionnaire_de_ligne','garde')): poste(s,x,AY,z,w,q,g)
leve_ici(s,-30,AY,-1,'mage'); leve_ici(s,-20,AY,0,'ligne')
s.coffre(-32,AY,8,'north','caverne'); s.coffre(-31,AY,-3 if 0 else 9,'north','caverne'); s.o(-33,AY,9,'caisse'); s.o(-33,AY,8,'baril')
for x,z in ((-33,2),(-16,-2),(3 if 0 else -7,2)): braise(s,x,AY,z,2)
# ================================================================ le donjon
KX, KZ0, KZ1 = 19, -97, -59; K = [T,25,38,51,64,77]; cx,cz = KC = (0,-78)
s.g = ETAGE
double(-KX,KZ0,KX,KZ1,T+1,K[5],S)
for y in K[1:]: s.boite(-KX+2,y,KZ0+2,KX-2,y,KZ1-2,BO if y < K[5] else PV); s.anneau(-KX,KZ0,KX,KZ1,y,y,'legion_frise')
for y in K[:5]:                                                 # hautes fentes
    for u in (-10,-3,3,10):
        for j in (4,5,6,7):
            s.archere(u,y+j,KZ0,'north'); s.p(u,y+j,KZ0+1,'air'); s.BAIES.append((u,y+j,KZ0+1))
            for k in (-1,1): s.archere(k*KX,y+j,cz+u,O(k)); s.p(k*(KX-1),y+j,cz+u,'air'); s.BAIES.append((k*(KX-1),y+j,cz+u))
for x in range(-KX-1,KX+2):                                    # mâchicoulis et créneaux
    for z in range(KZ0-1,KZ1+2):
        if x in (-KX-1,KX+1) or z in (KZ0-1,KZ1+1):
            f = 'west' if x == -KX-1 else 'east' if x == KX+1 else 'north' if z == KZ0-1 else 'south'
            coin = abs(x) == KX+1 and z in (KZ0-1,KZ1+1)
            s.p(x,K[5],z,'legion_frise')
            if (x+z)%2 and not coin: s.o(x,K[5]-1,z,'console',f)
            s.creneau(x,K[5]+1,z,f,x+z)
for u in (-6,6):                                                # pilastres et étendards
    for sx,sz,f in ((0,-1,'north'),(-1,0,'west'),(1,0,'east')):
        x,z = (u,KZ0-1) if sz else (sx*(KX+1),cz+u); s.o(x,T+1,z,'socle',f); s.boite(x,T+2,z,x,K[5]-3,z,S); s.o(x,K[5]-2,z,'chapiteau',f)
for y in (K[1]+2,K[2]+2,K[3]+2,K[4]+2):
    for j in (0,3): etendard(s,0,y+j,KZ0-1,'north'); [etendard(s,k*(KX+1),y+j,cz,O(k)) for k in (-1,1)]
for y in (K[5]-6,): [etendard(s,u,y,KZ1+1,'south') for u in (-9,0,9)]
for k in (-1,1): baie(*R_(k,12,14),T+1,T+5,KZ1-1,KZ1); s.boite(*(R_(k,12,14)[0],T,KZ1-1),*(R_(k,12,14)[1],T,HZ0+1),PV)
for k in (-1,1):
    for z in (-62,-94): tourelle(s,k*20,z,4.4,T+1,86,h=17)
s.g = ETAGE
for i in range(5):
    k = 1 if i%2 == 0 else -1; monte2(s,R_(k,15,16),cz+k*6,13,K[i],-k)
for i in range(5):
    for a in (-8,8):
        for b in (-8,8): pile(s,a,cz+b,K[i]+1,K[i+1]-1,1,['legion_banniere_chef',None,'legion_banniere_korvath',None,'legion_banniere_chef'][i],('south' if b < 0 else 'north',),4)
    for x,z in ((0,cz-13),(0,cz+13),(-13 if i%2 == 0 else 13,cz)): lustre(s,x,K[i+1]-1,z,4,2)
    if i: lustre(s,0,K[i+1]-1,cz,4,3)
# la tour haute
Q = K[5]; ax,az = KC
double(ax-8,az-8,ax+8,az+8,Q+1,Q+19,S)
for y in (Q+9,Q+19): s.anneau(ax-8,az-8,ax+8,az+8,y,y,'legion_frise')
baie(ax-1,ax+1,Q+1,Q+5,az+7,az+8); s.boite(ax-2,Q+6,az+8,ax+2,Q+6,az+8,'legion_plaque')
for f,i,j in (('north',0,-1),('east',1,0),('west',-1,0),('south',0,1)):
    for y in (Q+11,Q+14): 
        for p in range(9): u = {'north':(-1,0),'east':(0,-1),'west':(0,1),'south':(1,0)}[f]; q = (ax+i*8+u[0]*(p%3-1),y+p//3,az+j*8+u[1]*(p%3-1)); s.p(*q,'legion_rosace',facing=f,part=p); s.p(q[0]-i,q[1],q[2]-j,'air'); s.BAIES += [q,(q[0]-i,q[1],q[2]-j)]
s.boite(ax-11,Q+20,az-11,ax+11,Q+20,az+11,BO); s.anneau(ax-9,az-9,ax+9,az+9,Q+19,Q+19,R4)
s.pavillon(ax-11,az-11,ax+11,az+11,Q+21,[1,2,3,3,3,3,3,3,3,2,2]); s.g = ETAGE
for k in (-1,1):
    for z in (-1,1): tourelle(s,k*8+ax,az+z*8,2.3,Q+1,Q+24,h=11) if 0 else None
lustre(s,ax,Q+19,az,5,3)
# ---- le puits sous le donjon
s.g = BAS; dz = cz+35
s.creuser(-7,F0,-42+dz,18,F0+6,-28+dz,lambda *a: s.R.choice(['scorched_rock','scorched_rock','scarlet_ash']),.0)
s.boite(cx-3,F0,cz-3,cx+3,T+3,cz+3,'air')
for x in range(cx-4,cx+5):
    for z in range(cz-4,cz+5):
        if max(abs(x-cx),abs(z-cz)) == 4:
            for y in range(F0+6,T): s.p(x,y,z,S() if y > -2 else s.roche())
            s.p(x,T,z,R4)
for x in range(6,20):                                           # ce qui affleure, à l'est de la salle
    for z in range(-43+dz,-26+dz):
        for y in range(F0-1,F0+8):
            if math.sqrt((x-22.5)**2+(y-F0+2)**2+((z-cz)*.95)**2) < 12.6:
                a = math.atan2(z-cz,22.5-x); pas = math.pi/8; q = abs((a/pas+.5+.12*math.sin(y*.6))%1-.5)*pas*math.hypot(x-22.5,z-cz)
                s.p(x,y,z,'legion_paroi',veine='lisse' if q > .5 else 'noeud' if y%7 == 2 else 'veine')
vis_de_puits(s,cx,cz,T+1,F0,cage=False)
for y in range(-11,T+4): s.o(cx,y,cz,'chaine')
[s.p(cx,y,cz,'legion_fanal',facing='south',lit=True) for y in (-12,-3,6)]
s.g = ETAGE; s.boite(cx,T+4,cz,cx,K[1]-1,cz,'legion_chaine',facing='south'); s.g = BAS
for x in range(cx-4,cx+5):
    for z in range(cz-4,cz+5):
        if max(abs(x-cx),abs(z-cz)) == 4 and not (z == cz+4 and x in (cx-3,cx-2)): s.p(x,T+1,z,'charred_fence')
s.o(7,F0,cz,'tabouret','east'); s.o(7,F0,cz-2,'caisse'); s.o(7,F0+1,cz-2,'lanterne'); s.p(7,F0,cz+2,'legion_codex',facing='east',lit=False)
s.o(-6,F0,-30+dz,'caisse'); s.haut2(5,F0,-29+dz,'legion_arsenal','north'); s.haut2(4,F0,-29+dz,'legion_arsenal','north'); s.wagon(5,F0,-31+dz,'north','couche'); s.coffre(-5,F0,-29+dz,'north','chateau_tresor'); s.o(-6,F0,-33+dz,'baril')
for x,z in ((-6,-35),(5,-40),(1,-29),(11,-29)): s.boite(x,F0,z+dz,x,F0+1,z+dz,'charred_fence'); s.o(x,F0+2,z+dz,'lanterne')
# ================================================================ les pièces meublées
s.g = ETAGE
def pose(L):
    for q in L:
        x,y,z,n = q[:4]; f = q[4] if len(q) > 4 else 'south'
        if n in ('legion_arsenal','legion_siege','legion_sentinelle','legion_banniere_chef','legion_banniere_korvath','legion_banniere_ysmera'): s.haut2(x,y,z,n,f)
        elif n in ('caisse','baril','paillasse','tabouret','gamelle','rayonnage','bassin','prisme','tapis','console','anneaux','laize','sceau'): s.o(x,y,z,n,f)
        elif n == 'feu': s.p(x,y,z,'legion_brasero',facing=f,lit=True)
        elif n in ('carte','codex','registre','autel'): s.p(x,y,z,'legion_'+n,facing=f,lit=bool(q[5]) if len(q) > 5 else True)
        elif n == 'butin': s.tonneau(x,y,z,'chateau')
        elif n == 'coffre': s.coffre(x,y,z,f,q[5] if len(q) > 5 else 'chateau')
        elif n == 'levee': levee(s,x,y,z,f)
        else: s.p(x,y,z,n)
def mannequin(x,y,z,f): [s.p(x,y+i,z,'legion_mannequin',facing=f,part=i,tenue='val') for i in (0,1)]
def table(x0,z0,x1,z1,y,plats=True):
    """longue table, un tabouret tous les deux blocs de chaque côté"""
    for x in range(x0,x1+1):
        for z in range(z0,z1+1): s.p(x,y,z,BO+'_dalle',type='top'); s.o(x,y+1,z,'gamelle') if plats and (x+z)%3 == 0 else s.o(x,y+1,z,'lanterne') if plats and (x+z)%7 == 1 else None
    if x1-x0 >= z1-z0: [s.o(x,y,z,'tabouret') for x in range(x0,x1+1,2) for z in (z0-1,z1+1)]
    else: [s.o(x,y,z,'tabouret') for z in range(z0,z1+1,2) for x in (x0-1,x1+1)]
def lits(L,y,f):
    for i,(x,z) in enumerate(L):
        s.o(x,y,z,'paillasse',f); a,b = (x+1,z) if f in ('south','north') else (x,z+1)
        if (a,y,b) not in s.b: s.o(a,y,b,'caisse' if i%2 else 'baril',f)
def rayons(L,y,f,h=3): [s.o(x,y+j,z,'rayonnage',f) for x,z in L for j in range(h)]
def pilement(L,y): [s.o(x,y+j,z,s.R.choice(['caisse','baril','caisse']),s.R.choice(['south','west'])) for x,z,h in L for j in range(h)]
def feux(y,L,h=2): [(([s.o(x,y-j,z,'chaine') for j in range(h)]),s.o(x,y-h,z,'lanterne_haute')) for x,z in L]
a,b,c = E[0]+1,E[1]+1,E[2]+1
# aile ouest, bas : salle des gardes (l'escalier de la prison y débouche), cuisine et réfectoire
table(-39,-17,-37,-14,a); table(-31,-5,-30,-1,a)
pose([(x,a,0,'legion_arsenal','north') for x in range(-40,-35)]+[(-43,a,z,'legion_arsenal','east') for z in (-15,-16,-17,-18)]+[(-29,a,-21,'butin'),(-28,a,-21,'baril'),(-27,a,-20,'caisse'),(-38,a,-21,'coffre','south'),(-30,a,-18,'feu'),(-27,a,-5,'legion_sentinelle','east'),(-27,a,-16,'legion_sentinelle','east'),(-37,a,-8,'levee','ligne')])
table(-37,-40,-35,-29,a); table(-31,-29,-30,-26,a)
s.boite(-43,a,-46,-39,a,-46,R4); s.boite(-43,a,-45,-43,a,-42,R4)
pose([(-41,a+1,-46,'feu'),(-43,a+1,-43,'feu','east'),(-39,a+1,-46,'gamelle'),(-43,a+1,-45,'gamelle'),(-38,a,-46,'bassin'),(-37,a,-46,'bassin'),(-43,a,-40,'baril','east'),(-43,a,-39,'baril','east'),(-43,a+1,-40,'baril','east'),(-43,a,-38,'butin'),(-27,a,-46,'coffre','south'),(-28,a,-46,'caisse'),(-29,a,-46,'butin'),(-31,a,-43,'levee','ligne')])
rayons([(x,-46) for x in (-34,-33,-32,-31)],a,'south'); pilement([(-27,-40,2),(-27,-41,3),(-28,-41,1),(-27,-42,2)],a)
# aile est, bas : la forge ; la chambre des ordres
s.boite(29,a,-1,35,a,0,R4); s.boite(30,a+1,0,34,a+6,0,R4); s.boite(31,a+1,-1,33,a+1,-1,'feu_legion',facing='north',lit=True); s.boite(30,a+4,-1,34,a+4,-1,R4+'_dalle',type='top'); s.boite(29,a+1,0,29,a+3,0,R4); s.boite(35,a+1,0,35,a+3,0,R4)
for x in (30,34): s.p(x,a,-4,'enclume_sanguinite',facing='east',usure=0)
pose([(37,a,-1,'bassin','north'),(38,a,-1,'bassin','north'),(39,a,0,'legion_arsenal','north'),(40,a,0,'legion_arsenal','north'),(41,a,0,'legion_arsenal','north'),(43,a,-15,'legion_arsenal','west'),(43,a,-16,'legion_arsenal','west'),(43,a,-17,'legion_arsenal','west'),(27,a,-3,'sanguinite_block'),(27,a,-4,'raw_sanguinite_block'),(27,a+1,-3,'raw_sanguinite_block'),(27,a,-5,'raw_sanguinite_block'),(28,a,-3,'raw_sanguinite_block'),(29,a,-21,'coffre','south'),(28,a,-21,'butin'),(27,a,-20,'caisse'),(38,a,-20,'levee','briseur'),(37,a,-10,'tabouret')])
table(31,-15,35,-14,a,False); pose([(31,a+1,-15,'prisme'),(33,a+1,-14,'prisme'),(35,a+1,-15,'lanterne') if 0 else (35,a+1,-15,'gamelle')])
pose([(x,a,z,'carte','south',(x+z)%3 == 0) for x in range(33,38) for z in (-36,-35,-34)]+[(35,a,-39,'legion_siege','south'),(33,a,-32,'tabouret'),(35,a,-32,'tabouret'),(37,a,-32,'tabouret'),(28,a,-46,'codex','south'),(30,a,-46,'registre','south'),(32,a+1,-46,'legion_banniere_ysmera'),(35,a+1,-46,'legion_banniere_chef'),(38,a+1,-46,'legion_banniere_korvath'),(43,a,-44,'legion_sentinelle','west'),(43,a,-39,'legion_sentinelle','west'),(27,a,-27,'legion_sentinelle','east'),(41,a,-46,'coffre','south'),(42,a,-46,'butin'),(38,a,-26,'levee','mage')])
rayons([(27,z) for z in (-37,-38,-39,-40,-41)],a,'east')
# premier étage : dortoirs à l'ouest ; magasin et réserve de soie à l'est
for z in (-19,-16,-7,-4,-1): lits([(-27,z)],b,'west')
for x in (-40,-37,-34,-31): lits([(x,0)],b,'north')
for x in (-40,-37,-31,-29): lits([(x,-21)],b,'south')
for z in (-44,-41,-38,-29,-26): lits([(-27,z)],b,'west')
for x in (-42,-39,-36,-33,-30): lits([(x,-46)],b,'south')
table(-37,-12,-35,-9,b); table(-36,-38,-34,-34,b)
pose([(-43,b,z,'legion_arsenal','east') for z in (-15,-16,-17,-39,-40,-41)]+[(-32,b,-8,'feu'),(-31,b,-30,'feu'),(-43,b,-19,'coffre','east'),(-43,b,-43,'coffre','east'),(-32,b,-15,'levee','ligne'),(-31,b,-41,'levee','ligne'),(-38,b,-24,'laize'),(-38,b+1,-24,'laize')])
pilement([(27,0,3),(28,0,4),(29,0,2),(27,-1,2),(28,-1,1),(27,-5,3),(28,-5,2),(27,-6,1),(33,-1,2),(34,-1,3),(34,0,4),(35,0,3),(36,0,2),(35,-1,1),(43,-16,3),(43,-17,4),(42,-17,2),(43,-18,2),(33,-9,3),(34,-9,2),(33,-10,2),(34,-10,1),(37,-15,2),(38,-15,3),(38,-16,1),(28,-20,2),(27,-19,3),(27,-20,4),(30,-15,1),(30,-14,2)],b)
pose([(40,b,-1,'coffre','west'),(31,b,-21,'coffre','south'),(39,b,-21,'butin'),(31,b,-4,'butin'),(36,b,-19,'levee','ligne')])
for x,z,h in ((28,-44,3),(31,-44,4),(34,-44,2),(37,-44,3),(28,-39,1),(28,-28,4)): bobine(s,x,b,z,h)
for x,z,h in ((41,-45,2),(42,-45,3),(43,-45,3),(43,-44,2),(42,-44,1),(43,-40,2),(43,-39,3),(42,-40,1)): s.boite(x,b,z,x,b+h-1,z,'legion_soie')
table(33,-37,36,-36,b,False); pose([(34,b+1,-37,'legion_soie'),(36,b+1,-36,'lanterne') if 0 else (36,b+1,-36,'gamelle'),(39,b,-45,'autel','south'),(30,b,-35,'levee','mage'),(28,b,-33,'butin') if 0 else (28,b,-36,'butin'),(38,b,-24,'coffre','south')])
# second étage : trophées et chambres d'hôte à l'ouest ; cartes et salle d'armes à l'est
for i,(x,z,n) in enumerate(((-30,-4,'croissant_lanterne'),(-30,-9,'firefly_jar[hanging=false]'),(-30,-14,'croissant_lanterne'),(-36,-4,'firefly_jar[hanging=false]'),(-36,-9,'croissant_lanterne'),(-36,-14,'croissant_lanterne'))): s.boite(x-1,c,z-1,x+1,c,z+1,R4+'_dalle',type='bottom'); s.p(x,c,z,R4); s.p(x,c+1,z,'legion_plaque'); s.p(x,c+2,z,n)
s.c(-40,c,-20,'fardeaux','south'); s.c(-37,c,-20,'fardeaux','south')
pose([(-28,c,-21,'coffre','south'),(-43,c,-16,'legion_sentinelle','east'),(-43,c,-19,'legion_sentinelle','east'),(-33,c,0,'legion_sentinelle','north'),(-38,c,0,'legion_sentinelle','north'),(-33,c,-9,'tabouret'),(-33,c,-17,'levee','briseur')])
for z in (-44,-38,-28): pose([(-27,c,z,'paillasse','west'),(-27,c,z+1,'caisse','west'),(-29,c,z+3,'laize','north'),(-28,c,z+3,'laize','north'),(-27,c,z+3,'laize','north'),(-28,c+1,z+3,'laize','north'),(-27,c+1,z+3,'laize','north')]) if z != -28 else pose([(-27,c,z,'paillasse','west'),(-27,c,z+1,'caisse','west')])
rayons([(x,-46) for x in range(-40,-33)],c,'south'); table(-36,-35,-35,-29,c)
pose([(-31,c,-35,'feu'),(-42,c,-46,'coffre','south'),(-43,c,-42,'legion_siege','east'),(-41,c,-42,'carte','west'),(-43,c,-39,'butin'),(-32,c,-40,'levee','mage')])
pose([(x,c,z,'carte','south',(x*z)%3 == 0) for x in range(31,37) for z in (-9,-8,-7,-6)]+[(x,c,z,'tabouret') for x in (31,33,35) for z in (-11,-4)]+[(29,c,-7,'legion_siege','east'),(28,c,-20,'codex','south'),(30,c,-21,'registre','south'),(39,c,0,'coffre','north'),(38,c,0,'butin'),(38,c,-18,'levee','mage')]); rayons([(x,0) for x in range(28,35)],c,'north')
for x in (30,34,38): mannequin(x,c,-30,'south')
for x in (30,34,38): s.p(x,c+1,-46,'legion_cible',facing='south'); s.p(x,c,-46,'legion_plaque')
pose([(27,c,z,'legion_arsenal','east') for z in (-36,-37,-38,-39)]+[(43,c,z,'legion_arsenal','west') for z in (-24,-25,-43,-44,-45)]+[(43,c,-40,'coffre','west'),(43,c,-39,'butin'),(41,c,-24,'baril'),(42,c,-24,'baril'),(36,c,-36,'levee','ligne'),(31,c,-36,'levee','briseur') if 0 else (31,c,-35,'tabouret')])
for k in (-1,1):
    for e in range(3):
        x0,x1 = R_(k,27,43); appliques(s,x0,-21,x1,0,E[e],5,4,2); appliques(s,x0,-46,x1,-23,E[e],5,4,2)
        feux(E[e+1]-1,[(k*31,-7),(k*37,-7),(k*31,-15),(k*37,-17),(k*31,-29),(k*37,-29),(k*31,-39),(k*37,-39)],1)
# le donjon : salle du puits
d = K[0]+1
pose([(x,d,-95,'legion_arsenal','south') for x in (-14,-13,-12,12,13,14)]+[(k*17,d,z,'legion_sentinelle',D(k)) for k in (-1,1) for z in (-90,-66)]+[(0,d,-94,'autel','south'),(-2,d,-94,'legion_sentinelle'),(2,d,-94,'legion_sentinelle'),(-16,d,-87,'butin'),(-17,d,-86,'baril'),(-17,d,-87,'caisse'),(0,d,-63,'legion_sentinelle','north'),(-3,d,-66,'levee','briseur') if 0 else (-13,d,-78,'levee','briseur'),(9,d,-91,'levee','mage'),(4,d,-66,'levee','ligne')])
# conseil de guerre
d = K[1]+1
for x in range(-5,6):
    for z in range(-81,-75): s.p(x,d,z,'legion_carte',facing='south',lit=(x+z)%5 == 0)
for x in (-5,-3,-1,1,3,5): s.o(x,d,-74,'tabouret'); s.o(x,d,-83,'tabouret')
pose([(-8,d,-79,'legion_siege','east')]+[(0,d,-94,'codex','south'),(-3,d,-94,'registre','south'),(3,d,-94,'registre','south'),(-13,d,-62,'coffre','north'),(-14,d,-62,'butin'),(13,d,-94,'coffre','south'),(12,d,-93,'levee','mage'),(-13,d,-91,'levee','briseur'),(9,d,-65,'levee','ligne')]); rayons([(x,-95) for x in (-12,-11,-10,-9,9,10)],d,'south'); rayons([(x,-61) for x in (-8,-7,-6,6,7,8)],d,'north')
# archives
d = K[2]+1
for x in (-12,-4,4,12):
    for z0,z1 in ((-93,-88),(-68,-63)): [(s.o(x,d+j,z,'rayonnage','east' if x < 0 else 'west'),s.o(x-1 if x < 0 else x+1,d+j,z,'rayonnage','west' if x < 0 else 'east')) for z in range(z0,z1+1) for j in range(5)]
for z in (-82,-74): [(s.o(x,d+j,z,'rayonnage','south' if z < -78 else 'north'),s.o(x,d+j,z-1 if z < -78 else z+1,'rayonnage','north' if z < -78 else 'south')) for x in range(-3,4) for j in range(4)]
pose([(0,d,-78,'registre','south'),(-1,d,-76,'codex','north') if 0 else (-3,d,-78,'codex','east'),(3,d,-78,'codex','west'),(0,d,-91,'carte','south'),(0,d,-89,'tabouret'),(0,d,-65,'carte','south'),(0,d,-67,'tabouret'),(-10,d,-95,'coffre','south'),(16,d,-63,'butin'),(13,d,-76,'tabouret'),(-8,d,-91,'levee','mage'),(8,d,-65,'levee','mage')]); rayons([(17,z) for z in (-88,-89,-90,-66,-67)],d,'west')
# salle d'armes de la garde du Chef
d = K[3]+1
for x in (-14,-11,-5,-2,1,4): lits([(x,-95)],d,'south')
for x in (-13,-10,-4,-1,2,5): lits([(x,-61)],d,'north')
table(-2,-80,2,-76,d); s.p(-13,d,-71,'legion_mannequin',facing='south') if 0 else None
for x in (11,14): mannequin(x,d,-92,'west')
pose([(17,d,z,'legion_arsenal','west') for z in range(-70,-63)]+[(17,d,z,'legion_arsenal','west') for z in (-88,-89,-90)]+[(-17,d,-90,'coffre','east'),(-17,d,-89,'butin'),(12,d,-62,'coffre','north'),(-13,d,-88,'levee','briseur'),(12,d,-86,'levee','ligne'),(-12,d,-66,'levee','ligne')])
# l'appartement : une paillasse, comme les autres
d = K[4]+1
pose([(0,d,-94,'paillasse','south'),(1,d,-94,'caisse'),(-1,d,-94,'baril'),(0,d+2,-95,'legion_banniere_chef'),(-3,d,-94,'legion_sentinelle'),(3,d,-94,'legion_arsenal'),(-13,d,-78,'carte','east'),(-14,d,-78,'legion_siege','east'),(-13,d,-79,'carte','east',0),(13,d,-64,'coffre','north','chateau_tresor'),(14,d,-64,'butin'),(2,d,-78,'feu'),(2,d,-75,'tabouret'),(4,d,-78,'tabouret'),(-17,d,-66,'legion_sentinelle','east'),(17,d,-66,'legion_sentinelle','west'),(5,d,-90,'codex','west'),(-4,d,-62,'lanterne') if 0 else (-4,d,-62,'registre','north'),(12,d,-92,'levee','briseur'),(-12,d,-92,'levee','mage')]); rayons([(x,-61) for x in range(-3,4)],d,'north',4)
for x in range(-3,4):
    for z in range(-91,-85): s.o(x,d,z,'tapis','east') if (x,d,z) not in s.b else None
pose([(-17,d,z,'legion_arsenal','east') for z in (-69,-70,-71,-85,-86,-87)]+[(17,d,z,'legion_arsenal','west') for z in (-73,-74,-75)]+[(k*3,d,z,'legion_sentinelle',D(k)) for k in (-1,1) for z in (-68,)]+[(-10,d,-95,'baril'),(-11,d,-95,'caisse'),(9,d,-95,'butin'),(-14,d,-62,'baril')])
table(9,-80,11,-75,d); table(-1,-73,1,-70,d,False); s.o(0,d+1,-71,'prisme')
for k in (-1,1):
    for j in (3,6): etendard(s,k*10,d+j,-95,'south')
    for z in (-86,-70): etendard(s,k*17,d+7,z,D(k)) if 0 else None
for i in range(5): appliques(s,-17,-95,17,-61,K[i],5,4,2)
for i in range(5):
    for x in (-5,5):
        for z in (-70,-86):
            if all((x,K[i]+j,z) not in s.b for j in (1,2)): s.p(x,K[i]+1,z,'legion_brasero',facing='south',lit=True)
# la tour haute
d = Q+1
s.haut2(0,d,-84,'legion_longue_vue','north'); pose([(5,d,-73,'baril'),(-5,d,-73,'coffre','east','chateau_tresor'),(-4,d,-84,'carte','south'),(3,d,-84,'legion_siege','south'),(0,d,-78,'legion_gong') if 0 else (5,d,-80,'butin'),(-5,d,-79,'levee','vigie')]); appliques(s,-6,-84,6,-72,Q,4,4,2)
for k in (-1,1): levee(s,k*14,d,-64,'vigie'); levee(s,k*14,d,-92,'vigie')
# ================================================================ tours de la terrasse
s.g = BAS
for k in (-1,1):
    grosse_tour(s,k*47,23,2,T,portes=[(k*x,T,z) for x in (38,39,40,41) for z in (22,23,24)],k=k,ban='legion_banniere_chef')
    grosse_tour(s,k*47,-103,2,T,portes=[(k*x,T,z) for x in (38,39,40,41) for z in (-104,-103,-102)],k=k,ban='legion_banniere_chef')
s.g = JARDIN
for x,z in ((20,22),(33,22),(48,8),(48,-12),(48,-32),(48,-52),(30,-54),(30,-70),(48,-72),(30,-90),(48,-90),(0,-103),(24,-103)):
    for k in (-1,1): braise(s,k*x,T+1,z,2)
for k in (-1,1): levee(s,k*14,T+1,23,'ligne'); levee(s,k*36,T+1,18,'mage'); levee(s,k*48,T+1,-42,'ligne'); levee(s,k*38,T+1,-78,'cavalier'); levee(s,k*12,T+1,-102,'ligne')
for k in (-1,1):                                                # machines et bois derrière la salle
    for z in (-62,-84): s.boite(k*36-1,T+1,z-1,k*36+1,T+1,z+1,BO+'_dalle',type='bottom'); 
    pilement([(k*32,-58,2),(k*33,-58,3),(k*33,-59,1),(k*45,-64,2),(k*46,-64,1),(k*45,-65,3)],T+1); gibet_z = 0
# ================================================================ la basse cour
CX, CZ0, CZ1 = 72, -8, 88                                       # la ligne du dehors
TOURS = [(-CX+2,CZ1-2,-1,0),(CX-2,CZ1-2,1,0),(-49,CZ1-2,1,1),(49,CZ1-2,1,1),(-CX+2,40,-1,0),(CX-2,40,1,0),(-CX+2,CZ0+2,-1,0),(CX-2,CZ0+2,1,0)]
PORTE = [(-14,CZ1-2),(14,CZ1-2)]; H9 = 9
pris = lambda x,z: any(math.hypot(x-a,z-b) <= 8.4 for a,b,*_ in TOURS) or any(math.hypot(x-a,z-b) <= 8.4 for a,b in PORTE) or abs(x) <= 7 and z >= CZ1-9 or abs(x) <= TX and z <= TZ1
for x in range(-CX+5,CX-4):
    for z in range(CZ0+5,CZ1-4):
        if abs(x) <= TX+1 and z <= TZ1+1 or (x,0,z) in s.b: continue
        s.p(x,0,z,PV if abs(x-1.5*math.sin(z*.2)) < 7 and s.R.random() < .92 else s.R.choices(['scarlet_ash',PV,'scorched_rock'],[7,1,1.4])[0])
def courtine(x0,z0,x1,z1,f):
    """mur de cinq d'épaisseur et neuf de haut ; x0..z1 : la ligne du dehors"""
    dx,_,dz_ = DV[OPP[f]]; s.g = BAS
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            for e in range(5):
                X,Z = x+dx*e,z+dz_*e
                if pris(X,Z): continue
                s.boite(X,-7,Z,X,-1,Z,'scorched_rock'); s.p(X,0,Z,PV); s.boite(X,1,Z,X,H9-1,Z,S if e in (0,4) else 'scorched_rock')
                if e == 0:
                    s.p(X,4,Z,'legion_frise'); s.p(X,H9,Z,'legion_frise'); s.p(X,H9+1,Z,S())
                    if (x+z)%2 == 0: s.p(X,H9+2,Z,R4); s.o(X,H9+3,Z,'fleche' if (x+z)%4 else 'merlon',f)
                    else: s.p(X,H9+2,Z,R4+'_dalle',type='bottom') if 0 else None
                else: s.p(X,H9,Z,PV)
            if (x+z)%7 == 0:
                for e,h in ((-1,H9-1),(5,5)):
                    X,Z = x+dx*e,z+dz_*e
                    if not pris(X,Z) and not pris(x,z): s.boite(X,-7,Z,X,-1,Z,'scorched_rock'); s.p(X,0,Z,PV); s.contrefort(X,Z,OPP[f] if e < 0 else f,1,h)
courtine(-CX,CZ1,CX,CZ1,'south')
for k in (-1,1): courtine(k*CX,CZ0,k*CX,CZ1-5,O(k)); courtine(*(R_(k,TX+1,CX)[0],CZ0),*(R_(k,TX+1,CX)[1],CZ0),'north')
def portes(a,b,F,cotes):
    o = []
    for f in cotes:
        dx,_,dz_ = DV[f]
        for e in (7,8,9): o += [(a+dx*e+(i if dz_ else 0),F,b+dz_*e+(i if dx else 0)) for i in (-1,0,1)]
    return o
for a_,b_,k,t in TOURS:
    co = ['east','west'] if t else [c_ for c_ in (['west' if a_ > 0 else 'east'] if abs(b_-40) > 1 else [])+(['north'] if b_ > CZ0+10 else [])+(['south'] if b_ < CZ1-10 else [])]
    grosse_tour(s,a_,b_,1 if t else 2,H9,portes=portes(a_,b_,H9,co),k=k,tourne=bool(t),toit=not t and abs(b_-40) > 1,ban=None if t else 'legion_banniere_korvath' if a_ > 0 else 'legion_banniere_ysmera')
# le châtelet : deux grosses tours, un passage voûté de sept de large
for a_,b_ in PORTE: grosse_tour(s,a_,b_,2,H9,portes=portes(a_,b_,H9,['west' if a_ < 0 else 'east'])+portes(a_,b_,H9+8,['east' if a_ < 0 else 'west']),k=1,tourne=True)
s.g = BAS; G0,G1 = CZ1-9,CZ1+4
s.boite(-6,-7,G0,6,-1,G1,'scorched_rock'); s.boite(-6,0,G0,6,0,G1,PV); s.boite(-6,1,G0,6,16,G1,S); s.vide(-3,1,G0,3,9,G1); s.boite(-4,1,G0+2,-4,9,G1-3,R4); s.boite(4,1,G0+2,4,9,G1-3,R4)
s.boite(-6,H9+8,G0,6,H9+8,G1,PV); s.boite(-6,16,G1,6,16,G1,'legion_frise'); s.boite(-6,17,G1,6,17,G1,'legion_frise')
s.vide(-7,H9+9,CZ1-6,7,H9+12,CZ1+2) if 0 else None
for z in (G0,G0+6,G1-1):
    for k in (-1,1):
        for j in range(3): s.marche(k*3,7+j,z,R4,O(k),True) if j == 0 else s.p(k*3,7+j,z,R4)
        s.marche(k*2,8,z,R4,O(k),True); s.p(k*2,9,z,R4)
for z in (G1-3,G0+3): [s.o(x,y,z,'barreaux','south',raccord=0) for x in range(-3,4) for y in (8,9)]; [s.o(x,7,z,'fleche') for x in range(-3,4)] if 0 else None
for x in range(-6,7): s.creneau(x,H9+9,G1,'south',x); s.creneau(x,H9+9,G0,'north',x)
s.boite(-3,10,G1+1,3,10,G1+1,'legion_plaque'); s.o(0,12,G1+1,'tusker'); [etendard(s,x,12,G1+1,'south') for x in (-4,4)]
for z in (G0+4,G1-4): s.o(-3,5,z,'console','east'); s.o(-3,6,z,'lanterne'); s.o(3,5,z,'console','west'); s.o(3,6,z,'lanterne')
s.p(0,H9+9,CZ1-2,'legion_gong',facing='south',lit=False); levee(s,0,H9+9,G0+3,'vigie'); s.coffre(-5,H9+9,G0+1,'south','chateau'); s.tonneau(5,H9+9,G0+1,'chateau')
# montées au chemin de ronde
s.g = BAS
for k in (-1,1):
    s.boite(*(R_(k,57,58)[0],1,CZ1-5),*(R_(k,57,58)[1],H9-1,CZ1-5),S) if 0 else None
    for i in range(H9):
        x = k*(26+i); s.boite(x,1,CZ1-6,x,i,CZ1-5,S) if i else None; [(s.marche(x,1+i,z,R4,O(k)),s.vide(x,2+i,z,x,14,z)) for z in (CZ1-6,CZ1-5)]; s.p(x,0,CZ1-6,PV); s.p(x,0,CZ1-5,PV)
    s.boite(*(R_(k,35,35)[0],1,CZ1-6),k*35,H9-1,CZ1-5,S); s.boite(k*35,H9,CZ1-6,k*35,H9,CZ1-5,PV)
# la douve : magma au fond, pointes sur les bords, deux rampes pour en sortir
s.g = JARDIN; M0,M1 = CZ1+7,CZ1+17
for x in range(-CX,CX+1):
    for z in range(M0,M1+1):
        if abs(x) <= 4: continue
        fond = 'scarlet_magma' if M0+1 < z < M1-1 else 'scorched_rock'
        s.boite(x,-3,z,x,0,z,'air'); s.p(x,-4,z,fond)
        if fond == 'scorched_rock' and s.R.random() < .5 and abs(x) < CX-7 and z in (M0,M1): pique(s,x,-3,z)
    for z in (M0-1,M1+1): s.boite(x,-4,z,x,0,z,R4); s.p(x,1,z,R4+'_dalle',type='bottom') if x%2 and abs(x) > 5 and abs(x) < CX-3 else None
for k in (-1,1):
    s.boite(k*(CX+1),-4,M0-1,k*(CX+1),0,M1+1,R4)
    for i in range(4):                                          # rampe vers le dehors
        for z in (M1-1,M1): s.marche(k*(CX-3+i),-3+i,z,R4,O(k)); s.boite(k*(CX-3+i),-4,z,k*(CX-3+i),-4+i,z,R4)
    for z in range(M0,M1+1): s.p(k*(CX-4),-4,z,'scorched_rock'); s.p(k*(CX-5),-4,z,'scorched_rock')
s.boite(-4,-4,M0,4,-1,M1,R4); s.boite(-4,0,M0-1,4,0,M1+1,PV)
for k in (-1,1):
    for z in range(M0-1,M1+2): s.creneau(k*4,1,z,O(k),z)
    braise(s,k*5,1,M1+2,3); 
# ce qui remplit la cour
def halle(x0,z0,x1,z1,ouvert,pas=5):
    s.g = ETAGE; s.fondation(x0,z0,x1,z1,3)
    for z in (z0,z1): s.log(x0,6,z,x1,6,z,'x')
    for x in (x0,x1): s.boite(x,1,z0,x,6,z1,BO); s.log(x,1,z0,x,5,z0); s.log(x,1,z1,x,5,z1)
    zc = z0 if ouvert == 'south' else z1; s.boite(x0+1,1,zc,x1-1,5,zc,BO)
    for x in range(x0,x1+1,pas): s.log(x,1,z0,x,5,z0); s.log(x,1,z1,x,5,z1); s.log(x,6,z0+1,x,6,z1-1,'z')
    n = (z1-z0+3)//2; toits.poser(s,[prisme(x0-1,z0-1,x1+1,z1+1,7,[1]*(n+1),forme='pignon',axe='x',mat=TU,rive=BO,faite=False)]); toits.pignons(s,{(x,z): BO for x in (x0,x1) for z in range(z0,z1+1)},ETAGE); s.g = JARDIN
halle(-64,56,-39,66,'south'); halle(39,56,64,66,'south')
for x in (-59,-54,-49,-44): s.boite(x,1,57,x,1,62,'charred_fence'); s.boite(x,2,57,x,2,57,'charred_fence'); s.p(x,2,62,'charred_fence')
for x in (-62,-57,-52,-47,-42): s.o(x,1,57,'bassin'); s.o(x+1,1,57,'baril')
for i,x in enumerate((-61,-56,-51)): s.pnj(x,1,61,'cavalier_de_bronze',0,'Veille',i*.4)
s.pnj(-46,1,61,'tusker',0,'tusker.repos')
for x in (-59,-49,-44,44,49,54,59): s.o(x,5,61,'lanterne_haute')
lits([(x,57) for x in range(41,62,3)],1,'south'); table(44,62,52,62,1); pose([(63,1,58,'coffre','west'),(63,1,59,'butin'),(63,1,62,'legion_arsenal','west'),(63,1,63,'legion_arsenal','west'),(63,1,64,'legion_arsenal','west'),(58,1,62,'levee','ligne'),(-64+1,1,65,'coffre','east') if 0 else (-40,1,58,'coffre','west')])
for k in (-1,1):                                                # l'avenue : épées, feux, gibets
    for z in (46,58,70): braise(s,k*10,1,z,3)
    epee(s,k*14,1,52,18,'z'); epee(s,k*14,1,64,18,'z')
    gibet(s,k*20,46,O(k)); gibet(s,k*20,72,O(k)); levee(s,k*18,1,58,'ligne'); levee(s,k*32,1,48,'mage'); levee(s,k*32,1,70,'briseur'); levee(s,k*61,1,18,'ligne'); levee(s,k*58,1,48,'cavalier')
    for x,z in ((61,4),(61,28),(34,60),(26,40),(54,72),(36,76),(62,48)): s.boite(k*x,1,z,k*x,3,z,'charred_fence'); s.o(k*x,4,z,'lanterne')
    for z in (32,37): s.haut2(k*54 if 0 else k*30,1,z,'legion_arsenal','north') if z == 32 else None
for z in (30,20,10): s.tente(-60 if 0 else 57,z-2,6,garnie=1+z//10%2) if z != 10 else s.tente(57,z-4,6,garnie=1)
for z in (32,22,10): s.tente(-62,z-4,6,garnie=1+z//10%2)
s.g = JARDIN
for x in (-28,-25,-22): mannequin(x,1,54,'south')
for x in (22,25,28): s.p(x,1,53,'legion_cible',facing='south')
for i in range(4):
    for j in range(3): s.pnj(-30+i*3,1,63+j*3,'legionnaire_de_ligne',90,'garde',(i+j)*.2); s.pnj(21+i*3,1,63+j*3,'legionnaire_de_ligne',-90,'garde',(i*j)*.2)
s.pnj(-16,1,66,'briseur_ecarlate',-90,'garde'); s.pnj(17,1,68,'briseur_ecarlate',90,'garde',.5)
for x,z in ((-34,40),(-33,40),(-34,41),(35,41),(36,41),(36,42)): s.o(x,1,z,'caisse')
s.pnj(-3,1,M1+5,'legionnaire_de_ligne',0,'garde'); s.pnj(3,1,M1+5,'legionnaire_de_ligne',0,'garde',.3); s.pnj(-7,T+1,22,'briseur_ecarlate',0,'garde'); s.pnj(7,T+1,22,'briseur_ecarlate',0,'garde',.4)
s.pnj(-15,1,42,'titan_de_korvath',0,'garde'); s.pnj(15,1,42,'titan_de_korvath',0,'garde',.7); levee(s,-9,1,M1+6,'ligne'); levee(s,9,1,M1+6,'ligne')
s.perce |= {q for q,v in s.b.items() if v[1] != TOIT and q[1] > HE and (q[2] <= HZ0+1 or abs(q[0]) >= 22 and q[2] >= 9)}          # donjon et tourelles dépassent, exprès
for k in (-1,1): s.BAIES += [(k*x,y,z) for x in (42,43) for y in range(E[3]-4,E[3]+2) for z in range(-13,-3)]
s.o(0,T+12,HZ1+1,'lanterne_haute') if 0 else None
for k in (-1,1): s.o(k*4,T+4,HZ1-1,'console',D(k)) if 0 else None
s.BAIES += [(x,y,z) for x in (15,16) for y in range(K[5]-5,K[5]+2) for z in range(-86,-73)]
for x in (-12,-5,5,12): s.o(x,E[1]-1,10,'lanterne_haute')
for x in (-10,10): s.o(x,E[1]+4,12,'console','north'); s.o(x,E[1]+5,12,'lanterne')
for k in (-1,1):
    s.o(k*4,T+4,HZ1+1,'lanterne') if 0 else None
    for z in (-1,-11,-21,-31,-41): s.o(k*17,T+1,z,'socle') if 0 else None
    for z in PZ: s.p(k*15,T+3,z-2,'air') if 0 else [(s.o(k*15,T+4,z+e,'console','north' if e < 0 else 'south'),s.o(k*15,T+5,z+e,'lanterne')) for e in (-2,2)]
for z in range(HZ0+2,HZ1+1,2): q = next(y for y in range(HE+34,HE,-1) if (0,y-1,z) in s.b); s.o(0,q,z,'fleche'); s.perce.add((0,q,z))
for k in (-1,1):                                                # sur les ailes : feux et vigies
    for z in (-3,-15,-30,-43): braise(s,k*36,E[3]+1,z,2)
    levee(s,k*39,E[3]+1,-22,'vigie'); s.haut2(k*31,E[3]+1,-36,'legion_longue_vue','south') if 0 else None
    for z in (-9,-18,-32,-44): etendard(s,k*(WX1+1),E[1]+5,z,O(k)); etendard(s,k*(WX1+1),E[1]+8,z,O(k))
for x,z in ((0,-9),(0,-38),(0,8)): lustre(s,x,HE+20,z,36,2) if (x,HE+21,z) in s.b else None
for k in (-1,1):                                                # la salle : feux hauts entre les piles, abris pour le combat
    for z in (-1,-11,-31,-40): braise(s,k*12,T+1,z,2)
    for z in (6,-21): s.p(k*10,T+1,z,'legion_plaque') if 0 else None
for k in (-1,1):
    for x in (23,24,25,26):
        for z in range(6,13): [s.p(k*x,y,z,S()) for y in range(HE+1,HE+6) if (k*x,y,z) not in s.b and any((k*x,q,z) in s.b for q in range(y+1,y+5))]
    s.o(k*41,5,65,'lanterne_haute') if (k*41,6,65) in s.b else s.o(k*40,4,65,'lanterne') if 0 else None
    s.boite(k*66,1,67,k*66,2,67,'charred_fence') if 0 else None; s.o(k*62,5,61,'lanterne_haute') if (k*62,6,61) in s.b and (k*62,5,61) not in s.b else None; s.o(k*63,1,65,'lanterne') if (k*63,1,65) not in s.b else None
    s.boite(k*37,1,67,k*37,3,67,'charred_fence'); s.o(k*37,4,67,'lanterne')
for k in (-1,1): s.boite(k*26,47,9,k*26,47,10,TU); s.perce |= {(k*26,47,9),(k*26,47,10)}
s.g = ETAGE                                                    # les mages : ils tirent de loin, depuis chaque tour
for a_,b_,k,t_ in TOURS: mages(s,a_,b_,H9+(8 if t_ else 16)+1,(0,-45,45) if t_ else ([-90,0,-45] if k > 0 else [90,0,45]) if b_ > 60 else [-90 if k > 0 else 90,-135 if k > 0 else 135])
for a_,b_ in PORTE: mages(s,a_,b_,H9+17,(0,45 if a_ < 0 else -45))
for k in (-1,1): mages(s,k*47,23,T+17,(0,-90 if k > 0 else 90,-45 if k > 0 else 45)); mages(s,k*47,-103,T+17,(180,-90 if k > 0 else 90))
for x,z,w in ((-13,-62,30),(13,-62,-30),(-13,-94,150),(13,-94,-150)): poste(s,x,Q+1,z,w,'graveur_des_sceaux','graveur.attente',r=4)
antre.colmate(s)
s.barils('chateau',46); BAT = s.fini(); PARCELLE = (-CX-8,TZ0-13,CX+8,M1+12); DEPART = (0,1,M1+9)
def rue(sol):
    r = random.Random(4); o = {}
    for z in range(M1+1,M1+30):
        for x in range(-8,9):
            q = abs(x-1.4*math.sin((z-M1-8)*.2)*(z > M1+8))
            if q < 4 or q < 5.5 and r.random() < .5: o[x,z] = r.choices([PV,'scorched_rock'],[4,1])[0]
    return o
DEDANS = [(-WX1,T,WZ0,WX1,E[3]-1,WZ1),(-HX,T,HZ0,HX,HE+3,HZ1),(-KX,T,KZ0,KX,K[5]-1,KZ1),(ax-8,Q,az-8,ax+8,Q+19,az+8),(-38,0,-17,29,6,5),(-38,0,-17,-28,T,3)]
OUVERT = [(30,0,-42,48,9,5),(32,BY,-42,48,9,5),(-70,-95,-117,52,-34,29)]+getattr(s,'VENT',[])+[(-8,F0,-43+dz,19,T-1,-27+dz)]+[(-64,0,56,-39,6,66),(39,0,56,64,6,66),(-6,0,G0,6,9,G1)]
TERRASSES = [(-TX-6,T,TZ0-6,TX+6,T+4,TZ1),(-WX1,E[3],WZ0,WX1,E[3]+4,WZ1),(-KX-1,K[5],KZ0-1,KX+1,K[5]+5,KZ1+1),(-CX,H9,CZ0,CX,H9+5,CZ1),(-7,H9+8,G0,7,H9+13,G1)]+s.VOL
BAIES = s.BAIES
PIECES = {'porte de la bête': (38,1,1), 'palier': (43,-25,-37), 'balcon': (26,BY,3), 'antre': (-28,AY,5), 'pont': (-8,AY,-6), 'salle du trône': (0,T+1,3), 'tribune ouest': (-18,E[1]+1,-2), 'tribune est': (18,E[1]+1,-2), 'gardes': (-35,a,-19), 'réfectoire': (-33,a,-34), 'forge': (35,a,-18), 'ordres': (34,a,-28), 'dortoir': (-33,b,-18), 'chambrée': (-32,b,-33), 'magasin': (32,b,-18), 'soie': (33,b,-32), 'trophées': (-33,c,-11), 'hôtes': (-32,c,-30), 'cartes': (34,c,-15), 'salle d’armes': (34,c,-33), 'prison': (0,1,-3), 'puits (bord)': (-2,T+1,-71), 'fond du puits': (0,F0,-31+dz), 'conseil': (0,K[1]+1,-70), 'archives': (0,K[2]+1,-71), 'garde du Chef': (0,K[3]+1,-70), 'appartement': (0,K[4]+1,-66), 'haut du donjon': (0,Q+1,-65), 'vigie': (0,Q+1,-76)}
BUTS = {'trône': (0,T+7,-51), 'cour': (0,1,60), 'écurie': (-51,1,64), 'caserne': (50,1,64), 'ronde sud': (28,H9+1,CZ1-2), 'ronde est': (CX-2,H9+1,60), 'ronde ouest': (-CX+2,H9+1,60), 'ronde nord-est': (CX-2,H9+1,15), 'porte': (0,H9+9,CZ1-4), 'toit de l’aile ouest': (-35,E[3]+1,-25), 'toit de l’aile est': (35,E[3]+1,-25), 'arrière': (0,T+1,-102), 'cour ouest': (-58,1,0), 'cour est': (54,1,0)}
SITES = [dict(nom='Plateau', naturel=lambda p: lambda x,z: 1.4*math.sin(x*.09+1)*math.cos(z*.08)+2.5*lisse((-z-120)/14))]
VUES = [('Entrée',.4,.35,1.1),('Façade',0,.2,1.),('Est',1.4,.35,1.1),('Arrière',2.8,.4,1.1),('Ouest',-1.2,.35,1.1),('Dessus',0,1.45,1.2)]
