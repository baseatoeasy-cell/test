"""Tour de garde de la côte. La mer est au sud, l'entrée au nord."""
from legion.style import *
import math
TITRE, SOUS, METIER = 'Tour de garde de la côte', 'Légion écarlate', None
FICHE = fiche("Une Vigie, tout en haut, qui ne descend jamais. Quatre Légionnaires : un à la baliste, un à l’entrée, deux en ronde sur la grève.",
  "le mur des prises, face à la mer. Un morceau de chaque bateau du Croissant arrêté, et une dernière chaîne vide.",
  "les deux soldats de ronde ont fini de dépecer un radeau échoué ; ses planches sont encore sur la grève.",
  "La Légion ferme la mer : elle arrête ceux qui approchent et ceux qui s’enfuient. Les Chroniques et les pages JEI de la Vigie et du Légionnaire seront à compléter.")
s = Fort(11); S = s.pierre; T = 5; G = 12                     # T : sol de la terrasse ; G : sol du guet
# ---------------------------------------------------------------- socle
s.g = BAS
s.fondation(-1,-1,11,11)
s.anneau(0,0,10,10,1,4,S)
for i in range(-1,12):                                        # pied taluté
    for q,f in (((i,-1),'south'),((i,11),'north'),((-1,i),'east'),((11,i),'west')): s.marche(q[0],1,q[1],R4,f)
for x in (1,5,9): s.contrefort(x,11,'north',1,4)
for z in (1,5,9): s.contrefort(11,z,'west',1,4)
s.contrefort(-1,9,'east',1,4)
for x,y,z,f in ((3,2,10,'south'),(7,3,10,'south'),(10,3,3,'east'),(10,3,7,'east'),(0,3,8,'west')): s.archere(x,y,z,f)
s.boite(6,1,10,8,2,10,BO); s.p(8,3,10,BO); s.p(7,1,10,'legion_plaque')            # brèche rebouchée
s.boite(1,T,1,9,T,9,PV); s.anneau(0,0,10,10,T,T,'legion_frise')
# entrée
s.vide(5,1,-1,7,1,-1); s.vide(5,1,0,7,3,0)
INVISIBLES = {(6,1+j,0): f'legion_herse[facing=north,mouvement=false,open=true,part={1+3*j}]' for j in (0,1)}      # cases vides de la herse levée : la maquette ne les dessine pas, le jeu en a besoin
for i in (0,2,3,5,6,7,8): s.p(7-i%3,1+i//3,0,'legion_herse',facing='north',part=i,open=True,mouvement=False)
s.o(8,2,0,'treuil','south',lit=True)
for x in (4,8): s.o(x,1,-1,'socle','north'); s.boite(x,2,-1,x,3,-1,S); s.o(x,4,-1,'chapiteau','north')
s.boite(5,4,-1,7,4,-1,BO); s.boite(4,5,-1,8,5,-1,R4+'_dalle',type='bottom'); s.o(6,5,-1,'tusker','north')
for x in (3,9): s.o(x,3,-1,'lanterne','north'); s.o(x,2,-1,'console','north')
# ---------------------------------------------------------------- fût
s.g = ETAGE
s.anneau(3,0,9,6,T+1,G-1,S)
for x in (3,9):
    for z in (0,6):
        for y in range(T+1,G): s.p(x,y,z,PV if y%2 else R4)
for z in (1,5): s.boite(10,T+1,z,10,8,z,S); s.marche(10,9,z,R4,'west')
for z in (0,2,3,4,6): s.marche(10,T+1,z,R4,'west')
for x,y,z,f in ((9,8,3,'east'),(3,9,3,'west'),(4,8,0,'north'),(8,8,0,'north')): s.archere(x,y,z,f)
s.vide(8,T+1,6,8,T+3,6); s.BAIES += [(8,y,6) for y in range(T+1,T+4)]
s.haut2(6,8,-1,'legion_banniere_chef','north')
# mur des prises
s.boite(3,8,6,7,10,6,BO)
for x in range(3,8): s.o(x,10,7,'anneaux')
s.haut2(3,8,7,'croissant_tenture_kaelun','south'); s.haut2(5,8,7,'croissant_tenture_veille','south')
for x in (4,6,7): s.o(x,9,7,'chaine')
s.p(4,8,7,'croissant_meduse_s'); s.p(6,8,7,'croissant_lanterne_s')
# parapet de la terrasse
def creneau(x,z,f):
    if (x+z)%2 == 0: s.p(x,T+1,z,R4); s.o(x,T+2,z,'merlon',f)
    else: s.p(x,T+1,z,R4+'_dalle',type='bottom')
for x in range(0,11): creneau(x,10,'south')
for z in range(0,10): creneau(0,z,'west')
for z in range(7,10): creneau(10,z,'east')
for x in (1,2): creneau(x,0,'north')
s.o(5,T+1,9,'baliste'); s.o(9,T+1,9,'caisse'); s.o(8,T+1,9,'baril'); s.o(1,T+1,1,'baril'); s.o(1,T+1,2,'caisse'); s.o(2,T+1,1,'caisse','east')
s.p(1,T+1,9,'legion_brasero',facing='south',lit=True); s.haut2(2,T+1,4,'legion_arsenal','west')
# ---------------------------------------------------------------- escaliers
s.g = BAS
def volee(l, f, plein=True):
    for k,(x,y,z) in enumerate(l):
        s.vide(x,y+1,z,x,y+3,z); s.marche(x,y,z,BO,f)
        if plein and k: s.marche(x,y-1,z,BO,OPP[f],True)
volee([(3+i,1+i,5) for i in range(5)],'east'); s.vide(4,T,5,6,T,5)
for i in range(5): s.marche(3+i,1+i,5,BO,'east')
for x,y in ((6,4),(9,4)): s.boite(x,1,6,x,y,6,'charred_log',axis='y')
s.boite(3,1,6,3,4,6,'charred_log',axis='y'); s.boite(1,4,6,9,4,6,'charred_log',axis='x')
s.g = ETAGE
s.anneau(2,-1,10,7,G,G,'legion_frise'); s.boite(3,G,0,9,G,6,BO)
s.boite(8,T+1,1,8,8,1,S); s.p(4,11,1,BO)
volee([(8,6,4),(8,7,3),(8,8,2)],'north'); volee([(7,9,1),(6,10,1),(5,11,1)],'west'); volee([(4,12,2)],'south',False)
s.vide(4,G,1,7,G,1); s.p(8,8,1,R4)
for x in (4,5,6): s.o(x,T+1,4,'bastingage',raccord=0)
# ---------------------------------------------------------------- guet
for x in (3,5,7,9): s.o(x,11,-1,'console','north'); s.o(x,11,7,'console','south')
for z in (1,3,5): s.o(2,11,z,'console','west'); s.o(10,11,z,'console','east')
P = [(2,-1),(6,-1),(10,-1),(2,3),(10,3),(2,7),(10,7)]
for x in range(2,11):
    for z in range(-1,8):
        if x in (2,10) or z in (-1,7):
            f = 'west' if x == 2 else 'east' if x == 10 else 'north' if z == -1 else 'south'
            if (x,z) in P:
                if x in (2,10) and z in (-1,7): s.log(x,G+1,z,x,G+4,z)
                else: [s.o(x,y,z,'mat',f) for y in range(G+1,G+5)]
            elif (x+z)%2: s.o(x,G+1,z,'bastingage',f,raccord=0)
            else: s.o(x,G+1,z,'merlon',f)
s.log(2,17,-1,10,17,-1,'x'); s.log(2,17,7,10,17,7,'x'); s.log(2,17,0,2,17,6,'z'); s.log(10,17,0,10,17,6,'z'); s.log(3,17,3,9,17,3,'x')
for x,z in P:                                                 # liens de charpente
    for d,v in DV.items():
        q = (x+v[0],z+v[2])
        if (q[0] in (2,10) and x == q[0] or q[1] in (-1,7) and z == q[1]) and 2 <= q[0] <= 10 and -1 <= q[1] <= 7 and q not in P: s.marche(q[0],16,q[1],BO,OPP[d],True)
for x in (5,6,7): s.o(x,G+1,2,'bastingage',raccord=0)
s.o(3,G+1,1,'bastingage','east',raccord=0); s.o(3,G+1,2,'bastingage','east',raccord=0)
s.haut2(6,G+1,6,'legion_longue_vue','south'); s.p(9,G+1,6,'legion_plaque'); s.p(9,G+2,6,'legion_fanal',facing='south',lit=True); s.p(9,G+1,0,'legion_gong',facing='north',lit=False); s.o(3,G+1,6,'baril')
s.o(6,16,3,'lanterne_haute')
# toit
C = toits.poser(s,[prisme(1,-2,11,8,17,[1,2,2,2],forme='croupe',mat=TU,rive=None,faite=False)]); s.g = TOIT
for (x,z),(h,f,fa,*_) in C.items():
    i = min(x-1,11-x,z+2,8-z); e = s.b[x,h,z][0]
    if i >= 2: s.boite(x,17+sum([1,2,2,2][:min(i,5)-1]),z,x,h-1,z,TU)      # la coque se tient par les faces
    if i == 0: s.p(x,h,z,e.replace(TU,BO))                     # rive en bois
    elif not fa and min(x-1,11-x) == min(z+2,8-z):              # arêtiers sombres
        for y in range(h-3,h+1):
            q = s.b.get((x,y,z))
            if q and q[1] == TOIT and TU in q[0]: s.p(x,y,z,q[0].replace(TU,R4))
s.p(6,25,3,R4); s.p(6,26,3,'legion_plaque'); s.o(6,27,3,'fleche')
# lumières
s.g = BAS; s.o(2,4,3,'lanterne_haute'); s.o(7,4,2,'lanterne_haute'); s.o(8,4,8,'lanterne_haute'); s.o(3,4,8,'lanterne_haute'); s.g = ETAGE; s.o(6,11,3,'lanterne_haute')
# ---------------------------------------------------------------- dedans
s.g = BAS
for x in (1,3,5,7): s.o(x,1,9,'paillasse','north')            # quatre paillasses pour cinq
for x in (2,6): s.o(x,1,9,'caisse','north')
s.o(2,2,9,'gamelle'); s.o(4,1,9,'tabouret'); s.coffre(9,1,9,'west','tour_de_garde'); s.o(9,1,8,'baril'); s.haut2(9,1,7,'legion_arsenal','west') if 0 else None
s.p(2,1,2,'legion_carte',facing='south',lit=False); s.o(2,1,3,'tabouret'); s.o(1,1,2,'tabouret'); s.o(3,1,2,'tabouret')
s.haut2(1,1,4,'legion_arsenal','east'); s.o(9,1,1,'baril'); s.o(9,1,2,'baril'); s.o(9,2,1,'baril'); s.o(9,1,3,'caisse','west')
s.haut2(9,2,4,'legion_banniere_chef','west'); s.o(7,1,5,'baril'); s.o(6,1,5,'caisse','north')
s.g = ETAGE
s.o(4,T+1,1,'caisse'); s.o(4,T+2,1,'caisse'); s.o(5,T+1,1,'caisse'); s.o(4,T+1,3,'tabouret'); s.haut2(6,T+1,1,'legion_arsenal','south')
# ---------------------------------------------------------------- dehors : appentis, radeau dépecé, piques
s.g = JARDIN
for z in range(2,8): s.p(-1,1,z,'air')
s.vide(-1,1,2,-1,1,7)
for z in range(2,8): s.p(-1,3,z,BO+'_dalle',type='top'); s.p(-2,3,z,BO+'_dalle',type='bottom'); s.p(-3,2,z,BO+'_dalle',type='top')
for z in (2,7): s.p(-3,1,z,'charred_fence')
for q in ((-1,1,2),(-1,1,3),(-1,2,2)): s.o(*q,'caisse','west')
s.o(-1,1,4,'baril'); s.o(-2,1,2,'baril'); s.p(-1,1,6,'charred_log',axis='x'); s.p(-1,1,7,'charred_log',axis='x'); s.p(-1,2,7,'charred_log',axis='x')
s.p(-3,1,-1,'legion_brasero',facing='north',lit=True); s.o(-4,1,0,'tabouret'); s.o(-3,1,-3,'tabouret')
D = 'croissant_quai_dalle'
for x,z in ((1,13),(2,13),(3,13),(1,14),(3,14),(4,14),(1,15),(2,15),(4,15),(5,15),(2,16),(3,16)): s.p(x,1,z,D,type='bottom')
s.p(2,1,14,'croissant_piquet'); s.p(2,2,14,'croissant_piquet'); s.p(5,1,14,'croissant_quai_escalier',facing='west',half='bottom',shape='straight')
s.c(6,1,15,'fardeaux','west'); s.c(6,1,13,'voiles','south'); s.p(0,1,15,'crescent_log',axis='z'); s.p(0,1,14,'crescent_log',axis='z')
s.haut2(9,1,13,'legion_arsenal','south') if 0 else None
for x,z,h in ((-5,16,2),(-4,16,1),(-3,16,1),(-2,16,2),(8,17,2),(9,17,1),(10,17,1),(11,17,2),(12,17,1),(13,17,1),(13,16,2)): s.boite(x,1,z,x,h,z,'charred_fence')      # clôture éventrée
# habitants
s.g = ETAGE; s.pnj(6,G+1,5,'vigie_des_cretes',0,'Veille'); s.pnj(5,T+1,7,'legionnaire_de_ligne',0,'garde')
s.g = JARDIN; s.pnj(3,1,-3,'legionnaire_de_ligne',180,'garde'); s.pnj(8,1,15,'legionnaire_de_ligne',90,'marche',.3); s.pnj(10,1,14,'legionnaire_de_ligne',90,'marche',.7)
s.barils('tour_de_garde',3); BAT = s.fini(); PARCELLE = (-5,-8,14,17); DEPART = (6,1,-7)
def rue(sol):
    r = random.Random(3); o = {}
    for z in range(-20,0):
        for x in range(4,9):
            c = 6+1.2*math.sin(z*.35)*(z < -2); d = abs(x-c)
            if d < 1.3 or d < 2.2 and r.random() < .5: o[x,z] = r.choices([PV,'scorched_rock',R4],[5,2,2])[0]
    for i in range(70):                                       # chemin usé par la ronde, autour de la tour
        a = i/70*2*math.pi; x, z = round(4.5+9*math.cos(a)), round(5+9.2*math.sin(a))
        if r.random() < .75: o.setdefault((x,z),'scorched_rock')
    for x in range(7,12): o[x,13] = 'scorched_rock'
    return o
DEDANS = [(0,0,1,10,4,10),(3,T,0,9,G-1,5)]; OUVERT = [(3,G,0,9,26,6)]; BAIES = s.BAIES+[(x,y,0) for x in (5,6,7) for y in (1,2,3)]+[(x,y,z) for x in range(2,11) for z in range(-1,8) for y in range(G+1,G+5) if x in (2,10) or z in (-1,7)]
PIECES = {'salle des soldats': (2,1,3), 'salle du fût': (6,T+1,3), 'guet': (6,G+1,4)}
BUTS = {'entrée': (6,1,0), 'terrasse': (3,T+1,8), 'servant de la baliste': (5,T+1,7), 'coursive ouest': (1,T+1,5), 'longue-vue': (5,G+1,6), 'appentis': (-2,1,4), 'grève': (8,1,13)}
bruit = lambda x,z: .8*math.sin(x*.21+1)*math.cos(z*.17)
SITES = [
  dict(nom='Grève', naturel=lambda p: lambda x,z: -8*lisse((z-p[3])/10)+(1.5*lisse((p[1]-z)/9)+bruit(x,z))*(z < p[3]-4), eau=-2),
  dict(nom='Côte haute', naturel=lambda p: lambda x,z: -10*lisse((z-p[3])/17)-.18*(x-5), eau=-5),
  dict(nom='Plat', naturel=lambda p: bruit),
]
VUES = [('Large',.45,.3,1.75),('Face mer',0,.12,1.6),('Est',1.5,.2,1.7),('Entrée',2.7,.25,1.7),('Ouest',-1.3,.25,1.7),('Dessus',0,1.45,2)]
