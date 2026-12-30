"""Le Bagne : trois ailes de cellules sur trois niveaux autour d'une tour de garde, dans une enceinte à huit tours. Entrée au sud, par un fossé et un double sas."""
from legion.style import *
from legion.pieces import *
TITRE, SOUS, METIER = 'Le Bagne', 'Prison de la Légion', None
FICHE = fiche("Des Séléniens à l’ouest, des gens du Croissant à l’est, des soldats désarmés au nord. Une aile chacun, pour qu’ils ne se parlent pas. Autour : des mages sur chaque tour, des molosses dans la cour, un Briseur à chaque étage.",
  "au bout de l’aile nord, les armes des soldats sont accrochées au mur, bien éclairées. Chacun les voit de sa cellule. Personne ne peut les atteindre.",
  "la ronde est passée. Un prisonnier a compté les pas, comme chaque nuit, et l’a gravé : il en manque un depuis hier.",
  "Les Chroniques disent que les prisons de la Légion « retiennent des Séléniens enchaînés » : voici la plus grande. À ajouter : elle garde aussi des gens du Croissant et des soldats pris vivants. La Légion les interroge tous sur la même chose, et personne ne sait quoi répondre.")
s = Fort(77); S = s.pierre; INVISIBLES = {}
CZ = -12; N3 = (0,8,16); HT = 24                                # centre du carrefour ; niveaux ; plafond
O = lambda k: 'east' if k > 0 else 'west'
D = lambda k: 'west' if k > 0 else 'east'
def pave(*a): return s.R.choices([PV,PV,R4],[7,3,1])[0]
def baies(x0,y0,z0,x1,y1,z1): s.vide(x0,y0,z0,x1,y1,z1); s.BAIES.extend((x,y,z) for x in range(x0,x1+1) for y in range(y0,y1+1) for z in range(z0,z1+1))
class Aile:
    """repère d'une aile : v s'éloigne du carrefour, u va vers la droite"""
    def __init__(a, f):
        a.f, a.dos = f, OPP[f]; dx,_,dz = DV[f]; a.w = (dx,dz); a.r = (-dz,dx); a.d = next(k for k,q in DV.items() if (q[0],q[2]) == a.r and q[1] == 0); a.g = OPP[a.d]
    def P(a, u,v): return a.w[0]*(13+v)+a.r[0]*u, CZ+a.w[1]*(13+v)+a.r[1]*u
    def b(a, u0,y0,v0,u1,y1,v1,m,**k): (x0,z0),(x1,z1) = a.P(u0,v0),a.P(u1,v1); s.boite(min(x0,x1),y0,min(z0,z1),max(x0,x1),y1,max(z0,z1),m,**k)
    def vide(a, u0,y0,v0,u1,y1,v1,baie=False): (x0,z0),(x1,z1) = a.P(u0,v0),a.P(u1,v1); q = (min(x0,x1),y0,min(z0,z1),max(x0,x1),y1,max(z0,z1)); baies(*q) if baie else s.vide(*q)
    def o(a, u,y,v,n,f='V',**k): x,z = a.P(u,v); s.o(x,y,z,n,a.F(f),**k)
    def F(a, f): return {'V':a.f,'-V':a.dos,'U':a.d,'-U':a.g}.get(f,f)
    def haut2(a, u,y,v,n,f): x,z = a.P(u,v); s.haut2(x,y,z,n,a.F(f))
    def p(a, u,y,v,n,**k): x,z = a.P(u,v); s.p(x,y,z,n,**{i: a.F(j) if i == 'facing' else j for i,j in k.items()})
    def yaw(a, f): return {'south':0,'west':90,'north':180,'east':-90}[a.F(f)]
W, E, N, SU = Aile('west'), Aile('east'), Aile('north'), Aile('south')
# ================================================================ le gros œuvre
s.g = BAS
def double(x0,z0,x1,z1,y0,y1,m=S): s.anneau(x0,z0,x1,z1,y0,y1,m); s.anneau(x0+1,z0+1,x1-1,z1-1,y0,y1,m)
s.boite(-12,-7,CZ-12,12,-1,CZ+12,'scorched_rock'); s.boite(-12,0,CZ-12,12,0,CZ+12,PV)
for A,L in ((W,31),(E,31),(N,31),(SU,17)):
    A.b(-13,-7,0,13,-1,L,'scorched_rock'); A.b(-13,0,0,13,0,L,PV)
    A.b(-13,1,0,-12,HT,L,S); A.b(12,1,0,13,HT,L,S); A.b(-13,1,L-1,13,HT,L,S)
    for y in (8,16,HT): A.b(-13,y,0,-13,y,L,'legion_frise'); A.b(13,y,0,13,y,L,'legion_frise'); A.b(-13,y,L,13,y,L,'legion_frise')
double(-12,CZ-12,12,CZ+12,1,HT+6)
s.g = ETAGE
for y in (8,16,HT): s.boite(-10,y,CZ-10,10,y,CZ+10,BO)
for y in (8,16):                                                 # le vide central, la plate-forme, ses deux ponts
    for x in range(-6,7):
        for z in range(-6,7):
            if 3 < max(abs(x),abs(z)) and not abs(x) <= 1: s.b.pop((x,y,CZ+z),None)
    for x in range(-7,8):
        for z in (-7,7):
            for q,f in (((x,CZ+z),'north' if z > 0 else 'south'),((z,CZ+x),'west' if z > 0 else 'east')):
                if abs(q[0]) == 7 and abs(q[1]-CZ) == 7: s.poteau(q[0],y+1,q[1])
                elif not (abs(q[0]) <= 1 and abs(q[1]-CZ) == 7): s.o(q[0],y+1,q[1],'bastingage',f,raccord=0)
    for i in range(-3,4):
        for j in (-3,3):
            for q,f in (((i,CZ+j),'south' if j > 0 else 'north'),((j,CZ+i),'east' if j > 0 else 'west')):
                if abs(q[0]) == 3 and abs(q[1]-CZ) == 3: s.poteau(q[0],y+1,q[1])
                elif not (abs(q[0]) <= 1 and abs(q[1]-CZ) == 3): s.o(q[0],y+1,q[1],'bastingage',f,raccord=0)
s.g = BAS; pile(s,0,CZ,1,7,1,'legion_banniere_korvath',('south','north','east','west'),4); s.g = ETAGE; pile(s,0,CZ,9,15,1,None,('east','west'),4); pile(s,0,CZ,17,HT-1,1,None,('east','west'),4)
for A in (W,E,N): 
    A.vide(-6,1,-2,6,22,0,True)
    for y in (8,16): A.b(-6,y,-2,6,y,0,BO)
    for k in (-1,1):
        for v in (-2,-1,0):
            for y in (7,15,22): A.p(k*6,y,v,R4+'_escalier',facing='U' if k > 0 else '-U',half='top',shape='straight')
SU.vide(-2,1,-2,2,6,0,True)
for y in (8,16): SU.vide(-1,y+1,-2,1,y+4,0,True)
# ================================================================ une aile : quinze cellules de chaque côté… sur trois niveaux
VAL = [f'val_{m}_{c}' for m,c in (('habitant','jade'),('cultivateur','ivoire'),('tisserand','turquoise'),('patre','jade'),('fleuriste','ivoire'),('forgeron','turquoise'),('habitant','ivoire'),('pecheur','jade'),('habitant','turquoise'),('passeur','turquoise'))]
CROI = ['croissant_voyageur_1','croissant_voilier_2','croissant_intendante_1','croissant_voyageur_3','croissant_cartographe_2','croissant_voyageur_2','croissant_intendante_3','croissant_voilier_1']
SOLD = ['lancier_nu','archer_ivoire_nu','rempart_nu','prismiste_nu','lancier_jade_nu','eclaireuse_nu','archer_nu','rempart_jade_nu','lancier_ivoire_nu','prismiste_ivoire_nu']
def cellules(A, qui, vides):
    n = 0
    for F in N3:
        s.g = BAS if F == 0 else ETAGE
        if F:
            for k in (-1,1): A.b(k*4,F,1,k*6,F,29,BO)
            A.b(-3,F,28,3,F,29,BO); A.b(-3,F,1,3,F,1,BO)
        for k in (-1,1):
            A.b(k*8,F+6,2,k*11,F+(8 if F < 16 else 7),29,'scorched_rock'); A.b(k*7,F+1,1,k*7,F+(8 if F < 16 else 7),29,S); A.b(k*7,F+8,1,k*7,F+8,29,'legion_frise') if F < 16 else None
            if F: A.b(k*8,F,2,k*11,F,29,PV)
            A.b(k*8,F+1,1,k*11,F+8,1,S)
            fc = '-U' if k > 0 else 'U'
            for i in range(6): A.b(k*8,F+1,2+5*i,k*11,F+5,2+5*i,S)
            A.b(k*8,F+1,28,k*11,F+5,29,S)
            for i in range(5):
                v = 4+5*i; ouverte = (n*7)%23 == 3
                for h in (0,1): A.p(k*7,F+1+h,v,'legion_cachot',facing=fc,part=h,open=ouverte,mouvement=False)
                for w in (v-1,v+1,v+2):
                    for h in (1,2,3): A.o(k*7,F+h,w,'barreaux',fc,raccord=0)
                x,z = A.P(k*12,v); f = A.F('U' if k > 0 else '-U'); x2,z2 = A.P(k*13,v); s.archere(x2,F+4,z2,f); s.p(x,F+4,z,'air'); s.BAIES.append((x,F+4,z))
                A.o(k*11,F+1,v-1,'paillasse',fc); A.o(k*11,F+1,v+2,['gamelle','baril','gamelle','caisse'][n%4],fc); A.o(k*9,F+5,v+1,'lanterne_haute')
                if n%3 == 1: A.o(k*11,F+3,v+1,'anneaux',fc)
                if n%7 in vides: A.p(k*10,F+1,v,'squelette_humain',facing=fc) if n%5 == 0 else None
                else: x,z = A.P(k*(8+n%2),v+(n%3 == 0)); s.pnj(x,F+1,z,qui[n%len(qui)],(A.yaw(fc)+[0,25,-30,8][n%4]+180)%360-180,'repos',round(.37*n%2,2))
                A.o(k*6,F+4,2+5*i,'console',fc); A.o(k*6,F+5,2+5*i,'lanterne',fc)
                n += 1
            if F:                                               # garde-corps de la galerie
                for v in range(1,30):
                    if v in (14,15,16) and F == 8 or v in (25,26,27) and F == 16 or v >= 28: continue
                    A.o(k*4,F+1,v,'bastingage',fc,raccord=0) if v != 1 else None
        if F:
            for u in range(-3,4): A.o(u,F+1,1,'bastingage','V',raccord=0); A.o(u,F+1,28,'bastingage','-V',raccord=0)
            for u in (-4,4): x,z = A.P(u,1); s.poteau(x,F+1,z)
            for u in (-4,4): x,z = A.P(u,28); s.poteau(x,F+1,z)
    for F,v0 in ((0,6),(8,17)):                                 # les deux volées, au milieu de la nef
        s.g = ETAGE; A.b(-3,F+8,v0+8,3,F+8,v0+10,BO)
        s.volee([(A.P(u,v0+i)[0],F+1+i,A.P(u,v0+i)[1]) for i in range(8) for u in (-1,0,1)],A.f)
        for u in (-3,-2,2,3): A.o(u,F+9,v0+8,'bastingage','-V',raccord=0); A.o(u,F+9,v0+10,'bastingage','V',raccord=0)
        if F: [A.o(u,F+9,v0+10,'bastingage','V',raccord=0) for u in (-1,0,1)]
    for F in N3:                                                # le mur du bout
        for u in (-3,0,3):
            for h in (3,4,5,6): x,z = A.P(u,31); s.o(x,F+h,z,'barreaux',A.f,raccord=0); x2,z2 = A.P(u,30); s.p(x2,F+h,z2,'air'); s.BAIES += [(x,F+h,z),(x2,F+h,z2)]
    for v in (4,12,20,28): A.b(-6,23,v,6,23,v,'charred_log',axis='x' if A.w[0] == 0 else 'z'); [(A.p(0,22-j,v,'legion_chaine',facing='south')) for j in range(3)]; A.o(0,19,v,'lanterne_haute')
    for v in (3,15,22): A.o(0,1,v,'tapis') if 0 else None
cellules(W,VAL,(2,5)); cellules(E,CROI,(1,4)); cellules(N,SOLD,(3,))
# ================================================================ les toits
s.g = ETAGE; m_ = [1]*16
for A in (W,E):
    a_,b_ = sorted((A.P(0,-1)[0],A.P(0,32)[0])); toits.poser(s,[prisme(a_,CZ-14,b_,CZ+14,HT+1,m_,forme='pignon',bouts=(A is W,A is E),axe='x',mat=TU,rive=BO,faite=False)])
toits.poser(s,[prisme(-14,CZ-13-32,14,CZ-12,HT+1,m_,forme='pignon',bouts=(True,False),axe='z',mat=TU,rive=BO,faite=False)]); toits.poser(s,[prisme(-14,CZ+12,14,CZ+13+18,HT+1,m_,forme='pignon',bouts=(False,True),axe='z',mat=TU,rive=BO,faite=False)])
toits.pignons(s,{q: S for A,L in ((W,31),(E,31),(N,31),(SU,17)) for u in range(-13,14) for v in (L-1,L) for q in (A.P(u,v),)},ETAGE)
# ================================================================ la tour de garde, au-dessus du carrefour
s.g = ETAGE
for q in [q for q in s.b if abs(q[0]) <= 12 and abs(q[2]-CZ) <= 12 and q[1] > HT and s.b[q][1] == TOIT]: s.b.pop(q)
double(-12,CZ-12,12,CZ+12,HT+1,HT+18)
for x in range(-12,13):                                         # retrait couvert d'un glacis
    for z in range(-12,13):
        d = max(abs(x),abs(z))
        if d >= 11: s.marche(x,HT+19,CZ+z,R4,'west' if x >= 11 and abs(x) >= abs(z) else 'east' if x <= -11 and abs(x) >= abs(z) else 'north' if z > 0 else 'south') if d == 12 else s.p(x,HT+19,CZ+z,R4)
double(-10,CZ-10,10,CZ+10,HT+1,HT+32); TN = [HT,HT+8,HT+16,HT+24,HT+32]
for y in TN[1:]: s.boite(-8,y,CZ-8,8,y,CZ+8,BO if y < TN[-1] else PV); s.anneau(-10,CZ-10,10,CZ+10,y,y,'legion_frise')
s.anneau(-12,CZ-12,12,CZ+12,HT+18,HT+18,'legion_frise')
monte2(s,(CZ+9,CZ+10),9,8,16,-1,axe='x')
s.boite(-10,HT+1,CZ+9,10,HT+6,CZ+10,'air'); s.boite(-10,HT+1,CZ-8,-9,HT+6,CZ+8,S); s.boite(-10,HT+1,CZ+8,10,HT+6,CZ+8,S); s.vide(-10,HT+1,CZ+9,10,HT+5,CZ+10); s.boite(-10,HT+6,CZ+9,10,HT+6,CZ+10,S); s.vide(-3,HT+1,CZ+8,0,HT+4,CZ+8)
for i in range(4): k = 1 if i%2 else -1; monte2(s,(7,8) if k > 0 else (-8,-7),CZ+k*3,8,TN[i],-k)
for y in TN[:4]:
    for u in (-4,0,4):
        for h in (3,4,5):
            for q,f,r_ in (((10,y+h,CZ+u),'east',(9,y+h,CZ+u)),((-10,y+h,CZ+u),'west',(-9,y+h,CZ+u)),((u,y+h,CZ-10),'north',(u,y+h,CZ-9)),((u,y+h,CZ+10),'south',(u,y+h,CZ+9))):
                if y < HT+16 or q[1] < 0: continue
                s.archere(*q,f); s.p(*r_,'air'); s.BAIES.append(r_)
for x in range(-11,12):
    for z in range(-11,12):
        if max(abs(x),abs(z)) == 11:
            f = 'west' if x == -11 else 'east' if x == 11 else 'north' if z == -11 else 'south'; s.p(x,TN[4],CZ+z,'legion_frise'); s.creneau(x,TN[4]+1,CZ+z,f,x+z)
            if (x+z)%2 and abs(x)+abs(z) < 22: s.o(x,TN[4]-1,CZ+z,'console',f)
s.boite(-8,TN[4],CZ-8,8,TN[4],CZ+8,PV) if 0 else None
s.boite(-2,TN[4]+1,CZ-2,2,TN[4]+2,CZ+2,R4); s.boite(-1,TN[4]+3,CZ-1,1,TN[4]+3,CZ+1,'legion_plaque')          # le feu qui ne s'éteint jamais
for x in (-1,0,1):
    for z in (-1,0,1): s.p(x,TN[4]+4,CZ+z,'feu_legion',facing='south',lit=True)
for x,z in ((-2,-2),(2,-2),(-2,2),(2,2)): s.boite(x,TN[4]+3,CZ+z,x,TN[4]+6,CZ+z,'charred_log',axis='y'); s.o(x,TN[4]+7,CZ+z,'fleche')
for k in (-1,1):
    for y in (HT+22,HT+25): etendard(s,k*11,y,CZ,O(k)); etendard(s,0,y,CZ+k*11,'south' if k > 0 else 'north')
    for z in (-11,-1): pass
for A in (W,E,N,SU):                                            # contreforts, bannières, feux du dehors
    L = 17 if A is SU else 31
    for k in (-1,1):
        for v in range(4,L,6): x,z = A.P(k*14,v+3 if v+3 < L else L); s.boite(x,-7,z,x,-1,z,'scorched_rock'); s.p(x,0,z,PV); s.contrefort(x,z,A.F('-U' if k > 0 else 'U'),1,HT-3)
        for v in range(4,L-2,12): A.o(k*14,12,v,'console','U' if k > 0 else '-U'); A.o(k*14,13,v,'lanterne')
        x,z = A.P(k*8,L+1); etendard(s,x,12,z,A.f); etendard(s,x,15,z,A.f)
# ================================================================ l'aile sud : greffe, dortoir de la garde, armurerie
s.g = BAS
SU.vide(-3,1,16,3,7,17,True); SU.b(-4,8,17,4,8,17,'legion_plaque'); s.o(0,10,CZ+31,'tusker'); [s.p(x,y,CZ+31,'legion_banniere_chef',facing='south',part=0) for x,y in ()]
for k in (-1,1): fut(s,k*5,CZ+31,1,7); s.p(k*5,8,CZ+31,'legion_plaque'); s.p(k*5,9,CZ+31,'legion_brasero',facing='south',lit=True); s.boite(k*5,-7,CZ+31,k*5,-1,CZ+31,'scorched_rock'); s.p(k*5,0,CZ+31,PV)
s.g = ETAGE
for y in (8,16): SU.b(-11,y,0,11,y,15,BO); SU.b(-11,y+1,1,11,HT if y == 16 else y+7,1,S); SU.vide(-1,y+1,1,1,y+4,1,True)
SU.b(-11,HT,0,11,HT,15,BO)
for k in (-1,1):
    SU.b(k*3,1,0,k*11,7,0,S)
    for y in (8,16): SU.b(k*2,y+1,0,k*11,y+(8 if y == 16 else 7),0,S)
for A in (W,E,N):
    for y in (7,15): [A.o(u,y,v,'lanterne_haute') for u in (-4,4) for v in (0,)]
    for F in N3:
        for u in (-5,5):
            if not (A is N and F == 0): A.o(u,F+4,29,'console','-V'); A.o(u,F+5,29,'lanterne')
SU.b(-2,7,0,2,7,0,S); SU.o(0,6,0,'lanterne_haute')
for x in (-9,-2): s.o(x,HT+1,CZ+10,'lanterne')
s.BAIES += [(x,y,CZ+z_) for x in (7,8) for y in range(TN[4]-5,TN[4]+2) for z_ in range(-5,4)]
s.g = BAS
SU.b(-11,1,1,11,7,1,S); SU.vide(-2,1,1,2,6,1,True)
for v in (5,11):
    for k in (-1,1): x,z = SU.P(k*6,v); pile(s,x,z,1,7,0,None,()); s.g = ETAGE; pile(s,x,z,9,15,0,None,()); pile(s,x,z,17,23,0,None,()); s.g = BAS
z = CZ+13                                                       # v = 0 → z
for x in range(-9,-3): s.p(x,1,z+9,BO+'_dalle',type='top')
s.p(-9,2,z+9,'legion_registre',facing='south',lit=True) if 0 else None; s.p(-4,1,z+12,'legion_registre',facing='east',lit=True); s.haut2(-6,1,z+6,'legion_siege','south') if 0 else None; s.o(-8,1,z+8,'tabouret','south'); s.o(-6,1,z+8,'tabouret','south'); s.o(-7,2,z+9,'lanterne'); s.p(-5,2,z+9,'legion_codex',facing='south',lit=True)
for x in range(-11,-4): [s.o(x,1+j,z+2,'rayonnage','south') for j in range(3)]
s.c(9,1,z+3,'fardeaux','south'); s.c(11,1,z+6,'fardeaux','west'); s.c(11,1,z+9,'fardeaux','west')                       # ce qu'on leur a pris
for x,zz,h in ((8,3,1),(10,3,2),(11,3,3),(11,4,2),(11,7,1),(11,8,2),(11,10,3),(10,10,1),(9,13,2),(10,13,3),(11,13,2)): [s.o(x,1+j,z+zz,s.R.choice(['caisse','baril','caisse']),'west') for j in range(h)]
s.coffre(9,1,z+7,'west','prison'); s.tonneau(9,1,z+8,'prison'); s.haut2(-11,1,z+12,'legion_arsenal','east'); s.haut2(-11,1,z+13,'legion_arsenal','east'); s.haut2(5,1,z+14,'legion_sentinelle','north') if 0 else None
for k in (-1,1): s.haut2(k*4,1,z+3,'legion_sentinelle','south')
s.pnj(-7,1,z+7,'graveur_des_sceaux',0,'graveur.attente'); s.pnj(4,1,z+13,'legionnaire_de_ligne',0,'garde'); s.pnj(-4,1,z+14,'legionnaire_de_ligne',0,'garde',.5); levee(s,0,1,z+7,'ligne') if 0 else levee(s,6,1,z+8,'briseur')
s.g = ETAGE
for x in (-10,-7,-4,3,6,9): s.o(x,9,z+14,'paillasse','north'); s.o(x+1,9,z+14,'caisse','north')
for zz in (4,7,10): s.o(-11,9,z+zz,'paillasse','east'); s.o(-11,9,z+zz+1,'baril','east')
for x in range(1,5): s.p(x,9,z+7,BO+'_dalle',type='top'); s.o(x,9,z+6,'tabouret','south'); s.o(x,9,z+8,'tabouret','north'); s.o(x,10,z+7,'gamelle') if x%2 else None
s.p(9,9,z+6,'legion_brasero',facing='west',lit=True); s.coffre(11,9,z+4,'west','prison'); s.o(11,9,z+5,'baril'); s.pnj(-2,9,z+8,'legionnaire_de_ligne',120,'garde',.2); levee(s,-3,9,z+5,'ligne')
for x in range(-11,12):
    if abs(x) not in (0,6): s.haut2(x,17,z+15,'legion_arsenal','north') if x%2 else None
for zz in range(3,14,2): s.haut2(-11,17,z+zz,'legion_arsenal','east'); s.haut2(11,17,z+zz,'legion_arsenal','west')
for x in (-3,3): s.p(x,17,z+8,'legion_mannequin',facing='south',part=0,tenue='val'); s.p(x,18,z+8,'legion_mannequin',facing='south',part=1,tenue='val')
s.coffre(-8,17,z+4,'south','prison'); s.tonneau(-9,17,z+4,'prison'); levee(s,0,17,z+11,'briseur')
for y in (1,9,17):
    appliques(s,-11,z+2,11,z+15,y-1,5,4,2)
    for x,zz in ((0,5),(0,11),(-9,8),(9,8)): s.o(x,y+6,z+zz,'lanterne_haute')
for F in (8,16):
    for u in (-7,0,7):
        for h in (3,4,5): s.archere(u,F+h,CZ+30,'south') ; s.p(u,F+h,CZ+29,'air'); s.BAIES.append((u,F+h,CZ+29))
for F in N3:
    for v in (6,12):
        for k in (-1,1): x,zz = SU.P(k*13,v); s.archere(x,F+4,zz,O(-k if SU.r[0] < 0 else k)); x2,_ = SU.P(k*12,v); s.p(x2,F+4,zz,'air'); s.BAIES.append((x2,F+4,zz))
# ================================================================ dans les ailes : la garde, et les armes hors de portée
s.g = BAS
for A,t in ((W,0),(E,.3),(N,.6)):
    s.g = BAS; x,zz = A.P(3,2); s.pnj(x,1,zz,'briseur_ecarlate',A.yaw('-V'),'garde',t); x,zz = A.P(-3,24); s.pnj(x,1,zz,'legionnaire_de_ligne',A.yaw('-V'),'marche',t); x,zz = A.P(3,18); levee(s,x,1,zz,'ligne'); x,zz = A.P(-3,29); s.o(x,1,zz,'caisse',A.dos); x,zz = A.P(3,29); s.tonneau(x,1,zz,'prison')
    s.g = ETAGE; x,zz = A.P(5,28); s.pnj(x,9,zz,'legionnaire_de_ligne',A.yaw('-V'),'garde',t+.2); x,zz = A.P(0,15); levee(s,*(x,9,zz),'mage') if 0 else None; x,zz = A.P(-5,29); levee(s,x,9,zz,'ligne'); x,zz = A.P(-5,29); levee(s,x,17,zz,'mage'); x,zz = A.P(5,20); s.pnj(x,17,zz,'aiguilleur_de_sang',A.yaw('-U'),'aiguilleur.attente',t)
x,zz = N.P(0,29)
for u in range(-6,7):
    if abs(u) not in (0,3): N.haut2(u,1,29,'legion_arsenal','-V') if N.P(u,29) != N.P(3,29) else None
for u in (-5,-1,1,5): N.o(u,5,29,'console','-V'); N.o(u,6,29,'lanterne')
for F in N3:                                                    # le carrefour
    s.g = BAS if F == 0 else ETAGE
    for x,z_ in ((-9,-9),(9,-9),(-9,9),(9,9)):
        if F == 16 and z_ == 9 : continue
        s.haut2(x,F+1,CZ+z_,'legion_sentinelle','south' if z_ < 0 else 'north') if F != 8 else s.p(x,F+1,CZ+z_,'legion_brasero',facing='south',lit=True)
    for x,z_ in ((-6,-6),(6,-6),(6,6),(-6,6)): s.o(x,F+7,CZ+z_,'lanterne_haute') if (x,F+8,CZ+z_) in s.b else None
    for x,z_ in ((-8,-8),(8,-8),(8,8),(-8,8)): s.o(x,F+7,CZ+z_,'lanterne_haute') if (x,F+8,CZ+z_) in s.b and (x,F+7,CZ+z_) not in s.b else None
s.g = BAS; levee(s,-6,1,CZ+5,'briseur'); levee(s,6,1,CZ-5,'ligne'); s.p(5,1,CZ+5,'legion_carte',facing='south',lit=True); s.pnj(-5,1,CZ-4,'briseur_ecarlate',0,'garde',.3); s.p(0,1,CZ+5,'legion_gong',facing='south',lit=False) if 0 else None
s.g = ETAGE; s.pnj(2,9,CZ+2,'aiguilleur_de_sang',0,'aiguilleur.attente'); s.pnj(-2,17,CZ-2,'graveur_des_sceaux',180,'graveur.attente'); levee(s,2,17,CZ+2,'mage')
# la tour : garde, chambre du geôlier, réserve, vigie
d = TN[0]+1; table_ = lambda x0,x1,z_,y: [(s.p(x,y,z_,BO+'_dalle',type='top'),s.o(x,y,z_-1,'tabouret','south'),s.o(x,y,z_+1,'tabouret','north'),s.o(x,y+1,z_,'gamelle') if x%2 else None) for x in range(x0,x1+1)]
table_(-2,2,CZ-2,d); s.haut2(8,d,CZ+6,'legion_arsenal','west'); s.haut2(8,d,CZ+7,'legion_arsenal','west') if (8,d,CZ+7) not in s.b else None; [s.o(x,d,CZ-8,'paillasse','south') for x in (-3,0,3)]; [s.o(x+1,d,CZ-8,'caisse','south') for x in (-3,0,3)]; levee(s,3,d,CZ+4,'ligne'); s.tonneau(8,d,CZ-8,'prison'); s.p(5,d,CZ-5,'legion_brasero',facing='south',lit=True)
d = TN[1]+1; s.o(-3,d,CZ-8,'paillasse','south'); s.o(-2,d,CZ-8,'caisse'); s.coffre(-8,d,CZ-8,'east','prison'); s.p(2,d,CZ-3,'legion_carte',facing='south',lit=True); s.p(3,d,CZ-3,'legion_carte',facing='south',lit=False); s.haut2(2,d,CZ-5,'legion_siege','south'); s.p(-3,d,CZ+3,'legion_registre',facing='north',lit=True); [s.o(x,d+j,CZ-8,'rayonnage','south') for x in range(1,6) for j in range(3)]; s.pnj(-1,d,CZ-2,'briseur_ecarlate',20,'garde'); s.p(-5,d,CZ+6,'legion_brasero',facing='south',lit=True); levee(s,3,d,CZ+4,'briseur')
d = TN[2]+1; [s.o(x,d+j,z_,s.R.choice(['caisse','baril']),'south') for x,z_,h in ((-4,CZ-8,2),(-3,CZ-8,3),(-2,CZ-8,1),(4,CZ-8,2),(5,CZ-8,2),(-4,CZ+7,1),(-3,CZ+8,3),(-2,CZ+8,2)) for j in range(h)]; s.p(0,d,CZ,'legion_gong',facing='south',lit=False); s.tonneau(3,d,CZ-8,'prison'); levee(s,3,d,CZ+4,'mage'); s.p(-4,d,CZ-3,'legion_brasero',facing='south',lit=True)
d = TN[3]+1; s.haut2(0,d,CZ-7,'legion_arsenal','south'); s.haut2(1,d,CZ-7,'legion_arsenal','south'); s.o(3,d,CZ-6,'baril'); s.o(4,d,CZ-6,'baril'); levee(s,-3,d,CZ+4,'vigie'); s.p(4,d,CZ+4,'legion_brasero',facing='south',lit=True); s.o(-3,d,CZ-7,'caisse')
for i in range(4): appliques(s,-8,CZ-8,8,CZ+8,TN[i],4,4,2); [s.o(x,TN[i+1]-1,CZ+z_,'lanterne_haute') for x,z_ in ((0,0),(-4,5),(4,-6)) if (x,TN[i+1]-1,CZ+z_) not in s.b]
d = TN[4]+1
for x,z_,w in ((-6,-6,150),(6,-6,-150),(-6,6,30),(6,6,-30),(0,7,0),(0,-7,180)): poste(s,x,d,CZ+z_,w,*(('graveur_des_sceaux','graveur.attente') if x == 0 else ('aiguilleur_de_sang','aiguilleur.attente')),t=.2*abs(x+z_)%2)
leve_ici(s,5,d,CZ+1,'mage'); s.haut2(-6,d,CZ,'legion_longue_vue','west')
# ================================================================ l'enceinte
CX, C0, C1, H = 68, -76, 46, 12
TOURS = [(-CX+2,C1-2,-1,0),(CX-2,C1-2,1,0),(-CX+2,C0+2,-1,0),(CX-2,C0+2,1,0),(-CX+2,-16,-1,0),(CX-2,-16,1,0),(-48,C1-2,1,1),(48,C1-2,1,1),(-24,C0+2,1,1),(24,C0+2,1,1)]
PORTE = [(-14,C1-2),(14,C1-2)]; pris = lambda x,z: any(math.hypot(x-a,z-b) <= 8.4 for a,b,*_ in TOURS) or any(math.hypot(x-a,z-b) <= 8.4 for a,b in PORTE) or abs(x) <= 7 and z >= C1-9
def courtine(x0,z0,x1,z1,f):
    dx,_,dz = DV[OPP[f]]; s.g = BAS
    for x in range(x0,x1+1):
        for z in range(z0,z1+1):
            for e in range(5):
                X,Z = x+dx*e,z+dz*e
                if pris(X,Z): continue
                s.boite(X,-7,Z,X,-1,Z,'scorched_rock'); s.p(X,0,Z,PV); s.boite(X,1,Z,X,H-1,Z,S if e in (0,4) else 'scorched_rock')
                if e == 0:
                    s.p(X,5,Z,'legion_frise'); s.p(X,H,Z,'legion_frise'); s.p(X,H+1,Z,S())
                    if (x+z)%2 == 0: s.p(X,H+2,Z,R4); s.o(X,H+3,Z,'fleche' if (x+z)%4 else 'merlon',f)
                else: s.p(X,H,Z,PV)
            if (x+z)%7 == 0:
                for e,h in ((-1,H-1),(5,6)):
                    X,Z = x+dx*e,z+dz*e
                    if not pris(X,Z) and not pris(x,z) and abs(X) != CX-5 or e == -1 and not pris(X,Z) and not pris(x,z): s.boite(X,-7,Z,X,-1,Z,'scorched_rock'); s.p(X,0,Z,PV); s.contrefort(X,Z,OPP[f] if e < 0 else f,1,h)
for x in range(-CX+5,CX-4):
    for z in range(C0+5,C1-4):
        if (x,0,z) not in s.b: s.p(x,0,z,PV if abs(x-1.3*math.sin(z*.2)) < 5 and z > 18 or s.R.random() < .1 else s.R.choices(['scarlet_ash','scorched_rock'],[4,1])[0])
courtine(-CX,C1,CX,C1,'south'); courtine(-CX,C0,CX,C0,'north')
for k in (-1,1): courtine(k*CX,C0+5,k*CX,C1-5,O(k))
def portes(a,b,F,cotes):
    o = []
    for f in cotes:
        dx,_,dz = DV[f]
        for e in (7,8,9): o += [(a+dx*e+(i if dz else 0),F,b+dz*e+(i if dx else 0)) for i in (-1,0,1)]
    return o
for a_,b_,k,t in TOURS:
    co = ['east','west'] if t else ['north','south'] if b_ == -16 else ['west' if a_ > 0 else 'east','north' if b_ > 0 else 'south']
    grosse_tour(s,a_,b_,1 if t or b_ == -16 else 2,H,portes=portes(a_,b_,H,co),k=k,tourne=bool(t),toit=not t and b_ != -16,ban=None if t or b_ == -16 else 'legion_banniere_korvath')
for a_,b_ in PORTE: grosse_tour(s,a_,b_,2,H,portes=portes(a_,b_,H,['west' if a_ < 0 else 'east'])+portes(a_,b_,H+8,['east' if a_ < 0 else 'west']),k=1,tourne=True,toit=False)
s.g = BAS; G0,G1 = C1-9,C1+4; HP = H+8                           # la porte : deux herses levées l'une derrière l'autre
s.boite(-6,-7,G0,6,-1,G1,'scorched_rock'); s.boite(-6,0,G0,6,0,G1,PV); s.boite(-6,1,G0,6,HP-1,G1,S); s.vide(-3,1,G0,3,8,G1); s.boite(-6,HP,G0,6,HP,G1,PV); s.boite(-6,HP,G1,6,HP,G1,'legion_frise')
for z in (G0+1,G0+7,G1-1):
    for k in (-1,1): s.marche(k*3,6,z,R4,O(k),True); s.p(k*3,7,z,R4); s.p(k*3,8,z,R4); s.marche(k*2,7,z,R4,O(k),True); s.p(k*2,8,z,R4)
for z in (G1-3,G0+4): [s.o(x,y,z,'barreaux','south',raccord=0) for x in range(-3,4) for y in (7,8)]
for x in range(-6,7): s.creneau(x,HP+1,G1,'south',x); s.creneau(x,HP+1,G0,'north',x)
s.boite(-3,9,G1+1,3,9,G1+1,'legion_plaque'); s.o(0,11,G1+1,'tusker'); [etendard(s,x,11,G1+1,'south') for x in (-4,4)]
for z in (G0+3,G1-5):
    for x,f in ((-3,'east'),(3,'west')): s.o(x,4,z,'console',f); s.o(x,5,z,'lanterne')
s.p(0,HP+1,C1-2,'legion_gong',facing='south',lit=False); levee(s,-3,HP+1,G0+4,'vigie')
for k in (-1,1):                                                # montées au chemin de ronde
    for i in range(H):
        x = k*(26+i)
        for z in (C1-6,C1-5): s.boite(x,1,z,x,i,z,S) if i else None; s.marche(x,1+i,z,R4,O(k)); s.vide(x,2+i,z,x,H+5,z); s.p(x,0,z,PV)
    s.boite(k*38,1,C1-6,k*38,H-1,C1-5,S); s.boite(k*38,H,C1-6,k*38,H,C1-5,PV); s.vide(k*38,H+1,C1-6,k*38,H+4,C1-5)
# le fossé : des pointes au fond, un pont, une rampe à chaque bout
s.g = JARDIN; M0,M1 = C1+7,C1+16
for x in range(-CX,CX+1):
    for z in range(M0,M1+1):
        if abs(x) <= 4: continue
        s.boite(x,-4,z,x,0,z,'air'); s.p(x,-5,z,'scorched_rock')
        if s.R.random() < .33 and abs(x) < CX-8 and M0 < z < M1 and abs(x) > 6: pique(s,x,-4,z)
    for z in (M0-1,M1+1): s.boite(x,-5,z,x,0,z,R4); s.p(x,1,z,R4+'_dalle',type='bottom') if x%2 and 5 < abs(x) < CX-3 else None
for k in (-1,1):
    s.boite(k*(CX+1),-5,M0-1,k*(CX+1),0,M1+1,R4)
    for i in range(5):
        for z in (M1-1,M1): s.marche(k*(CX-4+i),-4+i,z,R4,O(k)); s.boite(k*(CX-4+i),-5,z,k*(CX-4+i),-5+i,z,R4)
s.boite(-4,-5,M0,4,-1,M1,R4); s.boite(-4,0,M0-1,4,0,M1+1,PV)
for k in (-1,1):
    for z in range(M0-1,M1+2): s.creneau(k*4,1,z,O(k),z)
    braise(s,k*5,1,M1+2,3); gibet(s,k*10,M1+5,O(k))
# la cour de ronde : molosses, rangs de pointes, feux
for k in (-1,1):
    for z in (24,32): braise(s,k*8,1,z,3)
    for x,z in ((20,24),(34,26),(50,30),(52,8),(52,-36),(40,-46),(20,-64),(52,-60)): braise(s,k*x,1,z,2)
    for z in range(-34,14):                                     # une haie de pointes devant chaque aile, ouverte tous les huit blocs
        if z%8 not in (0,1,2): pique(s,k*56,1,z)
    for x,z,t in ((24,22,'bete'),(56,20,'ligne'),(54,-28,'bete'),(30,-48,'ligne'),(52,-66,'mage')): leve_ici(s,k*x,1,z,t)
    s.pnj(k*18,1,28,'molosse_de_garde_de_korvath',k*20,'garde',.4*(k > 0)); s.pnj(k*52,1,0,'molosse_de_garde_de_korvath',-k*90,'garde',.2); s.pnj(k*34,1,-50,'molosse_de_garde_de_korvath',180,'garde',.6)
    s.pnj(k*5,1,22,'legionnaire_de_ligne',0,'garde',.1); s.pnj(k*4,1,M1+5,'legionnaire_de_ligne',0,'garde',.3); s.pnj(k*30,1,22,'legionnaire_de_ligne',k*90,'marche',.5); gibet(s,k*36,20 if 0 else 34,O(-k))
    s.tente(k*50-3,14 if 0 else 22,6,garnie=1); s.haut2(k*44,1,26,'legion_arsenal','south')
s.pnj(-12,1,24,'titan_de_korvath',20,'garde'); s.pnj(0,1,-66,'titan_de_korvath',180,'garde',.5)
s.g = ETAGE
for a_,b_,k,t in TOURS:
    y = H+(8 if t or b_ == -16 else 16)+1; mages(s,a_,b_,y,(180,-135,135) if b_ < -60 and t else (0,-45,45) if t else (-90*k,-90*k-40,-90*k+40) if b_ == -16 else (-90*k,0 if b_ > 0 else 180))
for a_,b_ in PORTE: mages(s,a_,b_,H+17,(0,45 if a_ < 0 else -45))
s.perce |= {q for q,v in s.b.items() if v[1] != TOIT and q[1] > HT and abs(q[0]) <= 12 and abs(q[2]-CZ) <= 12}
s.barils('prison',18); BAT = s.fini(); PARCELLE = (-CX-6,C0-6,CX+6,M1+12); DEPART = (0,1,M1+8)
def rue(sol):
    r = random.Random(4); o = {}
    for z in range(M1+1,M1+28):
        for x in range(-8,9):
            q = abs(x-1.4*math.sin((z-M1-8)*.2)*(z > M1+8))
            if q < 4 or q < 5.5 and r.random() < .5: o[x,z] = r.choices([PV,'scorched_rock'],[4,1])[0]
    return o
DEDANS = [(-12,0,CZ-12,12,HT+6,CZ+12),(-10,HT,CZ-10,10,TN[4]-1,CZ+10),(-44,0,CZ-13,-12,HT-1,CZ+13),(12,0,CZ-13,44,HT-1,CZ+13),(-13,0,CZ-44,13,HT-1,CZ-12),(-13,0,CZ+12,13,HT-1,CZ+30)]
OUVERT = getattr(s,'VENT',[])+[(-6,0,G0,6,8,G1)]; TERRASSES = [(-11,TN[4],CZ-11,11,TN[4]+6,CZ+11),(-CX,H,C0,CX,H+5,C1),(-7,HP,G0,7,HP+5,G1)]+s.VOL
BAIES = s.BAIES
PIECES = {'greffe': (0,1,CZ+20), 'carrefour': (4,1,CZ+8), 'dortoir': (0,9,CZ+22), 'armurerie': (0,17,CZ+19), 'plate-forme': (2,9,CZ+3) if 0 else (0,9,CZ+3), 'garde': (0,TN[0]+1,CZ+3), 'geôlier': (0,TN[1]+1,CZ+3), 'réserve': (0,TN[2]+1,CZ+3), 'vigie': (0,TN[3]+1,CZ+2), 'feu': (4,TN[4]+1,CZ+5)}
for n_,A in (('ouest',W),('est',E),('nord',N)):
    for i,F in enumerate(N3): x,z = A.P(5,22); PIECES[f'aile {n_} {i}'] = (x,F+1,z)
BUTS = {'cour': (0,1,26), 'ronde sud': (32,H+1,C1-2), 'ronde nord': (0,H+1,C0+2), 'ronde ouest': (-CX+2,H+1,10), 'ronde est': (CX-2,H+1,10), 'porte': (3,HP+1,C1-4), 'cour nord': (10,1,-64)}
SITES = [dict(nom='Plaine de cendre', naturel=lambda p: lambda x,z: 1.5*math.sin(x*.08+1)*math.cos(z*.09))]
VUES = [('Entrée',.45,.35,1.1),('Façade',0,.2,1.),('Est',1.4,.35,1.1),('Arrière',2.8,.4,1.1),('Ouest',-1.2,.35,1.1),('Dessus',0,1.45,1.2)]
