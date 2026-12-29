"""Maison du passeur des gués : sur pilotis, moitié rive, moitié rivière, avec son ponton et son fanal."""
from val.style import *
TITRE, SOUS, METIER = 'Maison du passeur', 'Le passeur des gués', 'passeur'
FICHE = fiche("Un passeur des gués. Il sonde l’eau depuis son ponton et allume le fanal quand la brume descend. Il dort en soupente, la tête du côté de la rivière.",
  "le fanal au bout du ponton, plus haut que la maison.", "il a posé deux pagaies contre la rambarde et mis la soupe à chauffer.")
s = Maison(71); RIVE = 8
mur = lambda *a: s.R.choices(['val_boiserie','jade_planks'],[7,0])[0]
s.g = BAS
for x in range(2,17):                                                                     # le plancher sur pilotis
    for z in range(-1,10): s.p(x,1,z,'jade_planks')
for x in (3,7,11,15):
    for z in (0,4,8): s.log(x,-3,z,x,0,z)
s.vide(2,1,-1,2,1,-1)
s.murs(3,0,11,8,2,5,lambda *a: 'val_brique' if a[1] == 2 else 'val_boiserie',[(3,0),(3,8),(11,0),(11,8),(7,0),(7,8)],'val_boiserie',fondation=False)
s.ceinture(3,0,11,8,1); s.g = ETAGE; s.plancher(4,1,6,7,5,'val_boiserie'); s.log(7,5,1,7,5,7,'z')
s.toit(prisme(2,-1,12,9,5,[1,1,1,1],axe='x',mat='val_tuile',rive='jade'))
# entrée, fenêtres
s.g = BAS; s.entree(5,2,8,'south'); s.fenetre(9,3,8,'south',bac=None); s.porte(11,2,4,'west'); s.p(11,4,4,'val_ogive',facing='east'); s.fenetre(11,3,2,'east',volets=False); s.fenetre(11,3,6,'east',volets=False); s.fenetre(5,3,0,'north'); s.fenetre(3,3,4,'west'); s.g = ETAGE; s.p(3,7,4,'val_ogive',facing='west'); s.p(11,7,4,'val_ogive',facing='east')
s.g = BAS
for x in (4,5,6): s.marche(x,1,10,'jade','north'); s.p(x,0,10,'cobbled_lunar_stone')
for x in list(range(2,4))+list(range(7,17)): s.p(x,2,9,'jade_fence')
for z in range(-1,10): s.p(2,2,z,'jade_fence')
for x in range(2,17): s.p(x,2,-1,'jade_fence')
for z in (0,1,2,6,7,8): s.p(16,2,z,'jade_fence')
# ponton et fanal
for x in range(17,24):
    for z in (3,4,5): s.p(x,1,z,'jade_planks')
for x in (19,23):
    for z in (3,5): s.log(x,-3,z,x,0,z); s.log(x,2,z,x,2,z)
s.log(23,3,3,23,9,3); s.log(23,9,4,23,9,5,'z'); s.lampe(23,8,5); s.console(23,8,4,'north'); s.p(23,10,3,'lanterne_de_releve',facing='south')
for i,(y,x) in enumerate(((1,20),(0,21))): pass
s.marche(20,0,6,'jade','north'); s.marche(20,-1,7,'jade','north'); s.log(20,-3,6,20,-1,6); s.p(20,-2,7,'cobbled_lunar_stone'); s.p(20,-3,7,'cobbled_lunar_stone')
s.p(21,2,4,'borne_gue',facing='west'); s.pnj(20,2,4,'val_passeur_turquoise',-90,'travail',.6)
s.pose((22,2,3,'val_tonneau'),(18,2,3,'val_caisse')); s.lampe(14,4,4) if 0 else None
# terrasse sur l'eau
s.tablee(14,2,6,'east',('west','east')); s.p(13,2,1,'val_tonneau'); s.p(13,2,0,'val_caisse'); s.p(14,2,0,'val_caisse'); s.p(13,3,0,'val_lampe_miel'); s.p(15,2,8,'val_vase')
# salle
s.escalier(10,2,2,'west',n=4); s.vide(10,2,1); s.p(8,2,2,'val_caisse'); s.p(7,2,2,'val_tonneau')
s.tablee(6,2,5,'south',('west','north','east')); s.meuble(10,2,7,'fourneau_auberge','north'); s.meuble(9,2,7,'billot_auberge','north'); s.meuble(8,2,7,'val_buffet','north'); s.etagere(10,4,6,'west','bocaux') if 0 else None; s.etagere(8,4,7,'north','vaisselle')
s.meuble(4,2,3,'fauteuil_des_memoires','east'); s.meuble(5,2,3,'val_tapis_jardin','east'); s.meuble(6,2,3,'val_tapis_jardin','east'); s.meuble(4,2,1,'val_archives','south'); s.meuble(5,2,1,'val_buffet','south'); s.p(5,3,1,'val_vase') if 0 else None
s.lampe(5,4,4); s.log(9,5,3,9,5,7,'z') if 0 else None; s.log(8,5,5,10,5,5,'x'); s.lampe(9,4,5)
s.g = ETAGE; s.lit(4,6,3,'west') if 0 else s.lit(4,6,4,'north'); s.meuble(4,6,2,'val_buffet','east') if 0 else None; s.p(6,6,6,'val_caisse'); s.p(5,6,6,'val_lampe_miel'); s.meuble(5,6,4,'val_tapis_ilun','south')
for z in range(3,7): s.p(7,6,z,'jade_fence')
s.p(7,6,2,'air'); s.vide(7,6,2)
# rive
s.g = JARDIN
s.pose((0,1,3,'val_tonneau'),(0,1,4,'val_caisse'),(1,1,-2,'jade_log[axis=x]'),(0,1,-2,'jade_log[axis=x]'),(0,2,-2,'jade_log[axis=x]')); s.potence(3,12,'east'); s.meuble(0,1,8,'val_banc','west')
s.fleurs([(1,3,'jade_fern'),(1,5,'dawn_tulip'),(2,10,'jade_fern'),(3,10,'starpetal'),(1,0,'moonbloom'),(1,1,'jade_fern'),(-1,6,'lunar_lily')])
for x,z in ((13,-5),(17,8),(12,11),(21,-3),(18,11)): s.p(x,0,z,'moon_lily')
for x in (0,1): s.p(x,0,10,'selenian_path')
# les murs encore nus
s.garnir(4,1,10,7,2,'cuisine')
BAT = s.fini(); PARCELLE = (-3,-7,25,12); DEPART = (5,1,14); CENTRE = (11,3); RECUL = 40
_r = rue([(5,11)], PARCELLE)
def rue(h): return {k: v for k, v in _r(h).items() if k[0] < RIVE+round(math.sin(k[1]*.4))}
FOND = lambda x,z: (-3 if x > RIVE+1+round(math.sin(z*.4)) else -2) if x >= RIVE+round(math.sin(z*.4)) else None
SITES = [dict(nom='Rivière', naturel=lambda p: lambda x,z: 1.0*math.sin(z*.2+1), eau=-1, lit=FOND, arbres=lambda p: ((p[0]-7,p[1]+2,7),(p[0]-6,p[3]-4,6)))]
DEDANS = [(3,1,0,11,12,8)]; OUVERT = []; BAIES = []
PIECES = {'salle': (6,2,4) if 0 else (8,2,4), 'soupente': (6,6,4), 'cuisine': (9,2,6)}
BUTS = {'porte': (5,2,8), 'terrasse': (14,2,3), 'ponton': (22,2,4), 'marches du bas': (20,1,6)}
