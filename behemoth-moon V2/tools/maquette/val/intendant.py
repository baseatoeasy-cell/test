"""Comptoir de l'intendant des départs : l'entrepôt, son quai à auvents et le bureau."""
from val.style import *
TITRE, SOUS, METIER = 'Comptoir de l’intendant', 'L’intendant des départs', 'intendant'
FICHE = fiche("Un intendant des départs. Rien ne quitte le village sans son cachet : il compte les caisses sur le quai, les range par destination et tient le registre au bureau.",
  "le quai aux auvents rayés, plein de caisses prêtes à partir.", "il a cacheté un envoi pour le Croissant ; la cire est encore molle.",
  "un envoi vers le peuple du Croissant : à dire à Alexandre avant d’écrire un texte, car il touche deux peuples.")
s = Maison(131)
# entrepôt : x 0..10, z 0..10, plancher relevé d'un bloc
s.g = BAS; s.boite(0,-3,0,10,-1,12,'cobbled_lunar_stone'); s.boite(0,0,0,10,0,12,'lunar_stone_bricks'); s.boite(0,1,0,10,1,12,'lunar_stone_bricks'); s.boite(1,1,1,9,1,9,'val_boiserie'); s.boite(0,1,11,10,1,12,'jade_planks')
s.murs(0,0,10,10,2,6,lambda *a: 'val_brique' if a[1] < 4 else 'val_boiserie',[(0,0),(10,0),(0,10),(10,10),(3,10),(7,10),(0,5),(10,5)],None,fondation=False)
s.vide(4,2,10,6,5,10); s.log(3,6,10,7,6,10,'x'); s.console(4,5,10,'west'); s.console(6,5,10,'east')
s.g = ETAGE; s.plancher(1,1,9,4,6,'val_boiserie'); s.log(1,6,4,9,6,4,'x')
s.toit(prisme(-1,-1,11,11,6,[1,2,1,2],mat='val_boiserie',rive='val_brique'))
# bureau : x -6..-1, z 1..7, deux niveaux
s.corps(-7,1,-1,7,2,pot=[(-7,1),(-7,7),(-1,7),(-1,1)])
s.colonnes = {q: v for q, v in s.colonnes.items() if q[0] <= -1}
s.toit(prisme(-8,0,-1,8,7,[1,1,2],axe='x',mat='val_tuile',rive='val_brique',bouts=(True,False)),sauf=((0,0,0,30,40,30),))
# quai
s.g = BAS
for x in range(0,11): s.p(x,5,11,'val_auvent',couleur='ilun',facing='south') if x not in (4,5,6) else s.p(x,6,11,'val_auvent',couleur='miel',facing='south')
s.log(0,2,12,0,4,12) if 0 else None
for x in (4,5,6): s.marche(x,1,13,'val_brique','north'); s.p(x,0,13,'cobbled_lunar_stone')
s.pose((1,2,11,'val_caisse'),(2,2,11,'val_caisse'),(1,3,11,'val_caisse'),(9,2,11,'val_tonneau'),(8,2,11,'val_caisse'),(9,2,12,'bloc_mousse_douce'),(0,2,12,'jade_fence'),(10,2,12,'jade_fence'),(1,2,12,'jade_fence'),(2,2,12,'val_lampe_miel'),(10,2,11,'jade_fence'),(0,2,11,'jade_fence'))
s.g = ETAGE; s.log(5,11,11,5,11,13,'z'); s.p(5,10,13,'jade_fence'); s.p(5,9,13,'jade_fence'); s.p(5,8,13,'val_caisse'); s.p(5,8,10,'val_ogive',facing='south'); s.p(5,9,10,'val_ogive',facing='south'); s.p(5,9,0,'val_ogive',facing='north')
# ouvertures
s.g = BAS; s.fenetre(0,4,8,'west',volets=False) ; s.fenetre(10,4,3,'east',volets=False); s.fenetre(10,4,7,'east',volets=False); s.porte(2,2,0,'south'); s.marche(2,1,-1,'val_brique','south')
s.entree(-4,1,7,'south'); s.fenetre(-6,2,7,'south',volets=False); s.fenetre(-2,2,7,'south',volets=False,bac='dawn_tulip'); s.fenetre(-7,2,4,'west')
s.vide(-1,1,4,0,3,4); s.porte(-1,1,4,'west'); s.p(-1,3,4,'lunar_stone_bricks'); s.vide(0,1,4,0,3,4); s.p(0,4,4,'val_boiserie'); s.marche(1,1,4,'val_boiserie','east'); s.interdit |= {(1,2,4),(2,2,4)}
for x in (-5,-4,-3): s.marche(x,4,8,'val_tuile','north')
for x in (-5,-3): s.console(x,3,8,'north')
s.g = ETAGE; s.fenetre(-4,6,7,'south',bac='jade_bell'); s.fenetre(-6,6,1,'north'); s.fenetre(-3,6,1,'north'); s.fenetre(-7,6,4,'west'); s.p(-7,10,4,'val_ogive',facing='west')
# entrepôt rangé par destinations
s.g = BAS
for x,z,h in ((1,1,3),(2,1,2) if 0 else (3,1,2),(4,1,3),(5,1,2),(7,1,2),(9,1,3),(9,2,2),(9,3,1),(1,8,2),(1,9,3),(2,9,1),(9,8,2),(9,9,3)):
    for y in range(2,2+h): s.p(x,y,z,s.R.choice(['val_caisse','val_caisse','val_tonneau','bloc_frondes_sechees']))
s.escalier(8,2,7,'north',n=5) if 0 else s.escalier(9,2,7,'north',n=5) if 0 else None
s.escalier(8,2,8,'north',n=5); s.pose((9,2,4,'val_caisse'),(9,2,5,'val_caisse'),(9,2,6,'val_tonneau'),(9,2,7,'val_caisse'))
s.p(4,2,4,'val_caisse'); s.p(5,2,4,'val_caisse'); s.p(4,3,4,'val_lampe_miel'); s.meuble(5,2,6,'val_tapis_jardin','south'); s.meuble(5,2,7,'val_tapis_jardin','south'); s.meuble(5,2,8,'val_tapis_jardin','south')
s.lampe(2,5,3); s.lampe(7,5,3); s.log(1,6,7,7,6,7,'x'); s.lampe(3,5,7); s.lampe(7,5,7) if 0 else s.lampe(6,5,7)
s.g = ETAGE
for x in (1,2,3,4,5,6,9): s.p(x,7,4,'jade_fence')
s.pose((1,7,1,'val_caisse'),(2,7,1,'val_tonneau'),(1,7,2,'val_caisse'),(7,7,1,'bloc_mousse_douce'),(4,7,1,'val_caisse'),(5,7,1,'val_lampe_miel'),(6,7,2,'bloc_frondes_sechees'))
# bureau : le registre et le cachet
s.g = BAS; s.p(-4,1,3,'pupitre_departs',facing='south'); s.pnj(-4,1,4,'val_intendant_jade',180,'travail',.7)
s.meuble(-2,1,2,'val_archives','west'); s.meuble(-2,2,2,'val_archives','west'); s.meuble(-6,1,6,'val_buffet','east'); s.p(-6,2,6,'val_vase'); s.meuble(-4,1,5,'val_tapis_ilun','south') ; s.meuble(-4,1,6,'val_tapis_ilun','south'); s.lampe(-4,3,5); s.meuble(-6,1,5,'val_banc','east')
s.escalier(-2,1,5,'north',n=4) if 0 else s.escalier(-5,1,2,'east') if 0 else None
s.escalier(-2,1,6,'north') if 0 else None
s.g = BAS
s.escalier_L(-6,2,'north','east',1)
s.vide(-1,1,4,-1,2,4); s.porte(-1,1,4,'west')
# logement
s.g = ETAGE; s.lit(-6,5,5,'west'); s.meuble(-6,5,4,'val_buffet','east'); s.p(-6,6,4,'val_lampe_miel') if 0 else None; s.meuble(-4,5,5,'val_tapis_ilun','east'); s.meuble(-2,5,6,'fourneau_auberge','west'); s.meuble(-2,5,5,'billot_auberge','west'); s.tablee(-3,5,4,'south',('west',)) if 0 else s.meuble(-3,5,6,'val_buffet','north'); s.etagere(-2,7,5,'west','vaisselle'); s.p(-6,5,6,'val_tonneau'); s.log(-6,8,4,-2,8,4,'x'); s.lampe(-4,7,4); s.meuble(-2,5,4,'val_chaise','west') if 0 else None
# cour
s.g = JARDIN; s.pose((12,1,3,'val_caisse'),(12,1,4,'val_caisse'),(12,2,3,'val_tonneau'),(12,1,6,'val_tonneau'),(12,1,7,'bloc_frondes_sechees')); s.p(-4,1,8,'val_passage',facing='south'); s.potence(-1,11,'west'); s.meuble(-6,1,9,'val_banc','south')
s.fleurs([(-7,8,'jade_fern'),(-6,8,'dawn_tulip'),(-2,8,'jade_fern'),(-8,5,'jade_fern'),(-8,3,'starpetal'),(11,1,'jade_fern'),(11,9,'dawn_tulip'),(11,10,'jade_fern')])
s.pnj(7,2,12,'val_habitant_turquoise',20) if 0 else s.pnj(3,2,12,'val_habitant_turquoise',20)
s.garnir(1,1,9,9,2,coffre='intendant')
# les murs encore nus
s.garnir(-6,2,-2,6,1,'salle'); s.garnir(-6,2,-2,6,5,'cuisine'); s.garnir(1,1,9,9,2,'reserve',.7)
# dans le village d'arrivée seulement : le Gardien des mémoires tient son registre au bout du quai couvert, là où passent les arrivants (il ne loge pas au Temple, ses paroles le disent)
MEMOIRES = {(8,2,11): ('fauteuil_des_memoires[facing=south]', JARDIN), (9,2,11): ('val_archives[facing=south]', JARDIN), (9,2,12): ('pupitre_des_memoires[facing=west]', JARDIN), (8,2,12): ('pnj:gardien_des_memoires[geste=expliquer,t=0.8,yaw=30]', JARDIN), (6,2,12): ('pnj:val_enfant_jade[geste=repos,t=0,yaw=-90]', JARDIN)}
BAT = s.fini(); PARCELLE = (-9,-3,14,15); DEPART = (5,1,16); CENTRE = (2,5); RECUL = 40
rue = rue([(5,14),(-4,9)], PARCELLE)
DEDANS = [(-7,0,1,-1,14,7)]; OUVERT = [(0,1,0,10,20,10)]; TERRASSES = [(0,1,11,10,5,12)]; BAIES = []
PIECES = {'bureau': (-3,1,5), 'logement': (-4,5,6), 'entrepôt': (5,2,5), 'soupente': (4,7,2), 'quai': (5,2,11)}
BUTS = {'porte du bureau': (-4,1,7), 'porte de derrière': (2,2,0)}
