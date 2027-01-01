"""Auberge du Val : la grande salle et son comptoir, six chambres à l'étage, un balcon sur la rue, une cour où l'on mange dehors."""
from val.style import *
TITRE, SOUS, METIER, AUSSI = 'Auberge', 'Aubergiste', 'aubergiste', ('musicien',)
FICHE = fiche("L’aubergiste et ses voyageurs : l’éclaireuse de retour, le passeur qui attend l’eau calme, le joueur qui vient d’arriver. Tout ce qui se raconte dans le Val passe par ici.",
  "le balcon des voyageurs, au-dessus de la porte, et la musique qui descend jusqu’à la cour.", "une chope est restée pleine au bout du comptoir ; quelqu’un est monté se coucher plus tôt que prévu.",
  "un bon endroit pour entendre les rumeurs, avec les textes déjà écrits. Rien à changer.")
s = Maison(401)
ps = lambda *a: s.pierre(*a) if a[1] < 2 else s.clair()
P1 = [(0,0),(6,0),(12,0),(17,0),(17,5),(17,10),(12,10),(0,5)]; P2 = [(0,10),(8,10),(0,14),(8,14),(0,18),(8,18)]
s.corps(0,0,17,10,2,bas=ps,haut=s.clair,pot=P1+[(8,10),(0,10)]); s.corps(0,10,8,18,2,bas=ps,haut='val_boiserie',pot=P2)
s.g = BAS; s.vide(2,1,10,6,3,10); s.log(1,1,10,1,3,10); s.log(7,1,10,7,3,10)
s.g = ETAGE; s.vide(7,5,10,7,6,10); s.plancher(1,1,16,9,8); s.plancher(1,11,7,17,8)
s.toit(prisme(-1,-1,18,11,7,[1,1,1,1,2,2],axe='x',mat='val_tuile',rive='val_boiserie'), prisme(-1,5,9,19,7,[1,1,1,2,2],axe='z',mat='val_tuile',rive='val_boiserie',bouts=(False,True)))
# cheminées
s.g = BAS; s.boite(18,-1,4,18,3,6,s.pierre); s.boite(18,4,4,18,5,6,s.pierre); s.foyer(17,5,'west',mat='val_brique'); s.cheminee(18,5,6,17,mat=s.pierre)
# façades
s.g = BAS; s.entree(4,1,18,'south'); s.fenetre(2,2,18,'south',volets=False); s.fenetre(6,2,18,'south',volets=False); s.fenetre(0,2,12,'west',bac='dawn_tulip'); s.fenetre(0,2,16,'west'); s.fenetre(0,2,7,'west'); s.fenetre(8,2,16,'east',volets=False)
s.entree(11,1,10,'south'); s.fenetre(14,2,10,'south',bac='jade_bell'); s.fenetre(9,2,10,'south',volets=False); s.fenetre(17,2,2,'east'); s.fenetre(17,2,8,'east'); s.entree(14,1,0,'north',haut=False); s.fenetre(4,2,0,'north',volets=False); s.fenetre(7,2,0,'north',volets=False)
s.g = ETAGE
for x in (11,15): s.fenetre(x,6,10,'south',bac='dawn_tulip' if x == 15 else None)
for z,f,x in ((3,'west',0),(8,'west',0),(15,'west',0),(15,'east',8),(8,'east',17),(2,'east',17)): s.fenetre(x,6,z,f,bac='jade_bell' if (x,z) in ((0,8),(8,15)) else None)
for x in (3,7,10,14): s.fenetre(x,6,0,'north',volets=x in (3,14))
s.p(17,11,5,'val_ogive',facing='east'); s.p(0,11,5,'val_ogive',facing='west'); s.p(4,11,18,'val_ogive',facing='south')
# balcon des voyageurs
s.boite(0,4,19,8,4,20,'val_boiserie'); s.porte(2,5,18,'north'); s.porte(6,5,18,'north'); s.fenetre(4,6,18,'south',volets=False)
for x in range(0,9): s.p(x,5,20,'jade_fence')
for x in (0,8): s.p(x,5,19,'jade_fence')
s.g = BAS
for x in (0,8): s.log(x,1,20,x,3,20); s.p(x,0,20,'val_pave')
for x in range(1,8): s.p(x,0,19,'val_pave'); s.p(x,0,20,'val_pave')
s.lampe(2,3,19); s.lampe(6,3,19); s.meuble(1,1,19,'val_banc','south'); s.p(7,1,19,'val_tonneau')
s.g = ETAGE; s.bac(4,4,21,'south','moonbloom'); s.b.pop((4,4,21)); s.b.pop((4,5,21)); [s.b.pop((x,4,z),None) for x,z in ((3,21),(5,21),(4,22))]
# salle : comptoir et cuisine
s.g = BAS; s.meuble(2,1,3,'tireuse_auberge','south'); s.meuble(3,1,3,'comptoir_auberge','south'); s.meuble(4,1,3,'billot_auberge','south'); s.meuble(5,1,3,'val_buffet','south'); s.p(5,2,3,'val_vase')
for x in (1,2,3): s.p(x,1,1,'val_tonneau')
s.p(1,2,1,'val_tonneau'); s.meuble(4,1,1,'fourneau_auberge','south'); s.meuble(5,1,1,'val_buffet','south'); s.etagere(2,3,1,'south','vaisselle'); s.etagere(3,3,1,'south','bocaux'); s.pnj(3,1,2,'val_aubergiste_turquoise',0)
s.escalier(11,1,1,'west',larg=2,cote='south')
for x,z in ((4,2),(3,6),(8,6),(13,6),(14,2),(4,13),(4,16)): s.lampe(x,3,z)
s.tablee(3,1,6,'south',('west','east','south')); s.tablee(9,1,7,'south',('west','east','north')); s.tablee(13,1,7,'south',('west','east','south'))
for x in (14,15): s.meuble(x,1,4,'val_banc','east') if 0 else None
s.meuble(15,1,4,'val_tapis_ilun','west'); s.meuble(15,1,6,'val_tapis_ilun','west'); s.meuble(15,1,5,'val_tapis_ilun','west')
s.tablee(2,1,12,'south',('north','east','south')); s.tablee(6,1,12,'south',('north','west','south')); s.meuble(7,1,8,'val_tapis_jardin','south') if 0 else None
# la petite scène
s.boite(5,1,16,7,1,17,'val_boiserie_dalle',type='bottom'); s.p(6,2,17,'val_vase') if 0 else None; s.meuble(7,1,15,'tabouret_val','west'); s.pnj(2,1,16,'val_musicien_lyre_ilun',90); s.meuble(1,1,14,'val_banc','east')
s.pnj(12,1,7,'val_habitant_ivoire',90) if 0 else s.pnj(11,1,8,'val_habitant_ivoire_echarpe',140); s.pnj(7,1,5,'val_habitant_jade',200)
# étage : couloir et chambres
s.g = ETAGE; M = 'val_boiserie'
s.boite(5,5,1,5,7,4,M); s.boite(1,5,5,6,7,5,M); s.boite(6,5,5,6,7,9,M); s.boite(9,5,5,16,7,5,M); s.boite(9,5,6,9,7,9,M); s.boite(13,5,6,13,7,9,M)
s.boite(1,5,13,7,7,13,M); s.boite(4,5,14,4,7,17,M)
s.porte(5,5,2,'west'); s.porte(6,5,7,'west'); s.porte(11,5,5,'south'); s.porte(15,5,5,'south'); s.porte(2,5,13,'south'); s.porte(6,5,13,'south')
s.lit(1,5,2,'west'); s.lit(1,5,7,'west'); s.lit(1,5,8,'west'); s.lit(10,5,9,'south'); s.lit(12,5,9,'south'); s.lit(16,5,9,'south'); s.lit(14,5,9,'south'); s.lit(1,5,16,'west') if 0 else s.lit(1,5,15,'north'); s.lit(7,5,15,'north')
for x,z in ((3,3),(3,7),(11,7),(15,7),(8,4),(14,3),(4,11),(2,15),(6,15)): s.lampe(x,7,z)
for x in range(8,16,2): s.meuble(x,5,4,'val_tapis_ilun','east')
s.meuble(13,5,1,'val_archives','south'); s.meuble(14,5,1,'val_banc','south'); s.meuble(15,5,1,'val_banc','south'); s.meuble(1,5,11,'val_banc','east') ; s.meuble(3,5,12,'val_buffet','north') if 0 else None
# cour
s.g = JARDIN
for x in range(9,18):
    for z in range(11,19): s.p(x,0,z,s.R.choice(['val_pave','val_pave','cobbled_lunar_stone']))
for x,z,c in ((12,13,('west','east')),(15,16,('north','south','east')),(12,17,('west','north'))): s.tablee(x,1,z,'south',c)
for x in (10,13,16):                                                    # la treille : toiles tendues entre des poteaux
    s.boite(x,1,14,x,4,14,'jade_fence') if x != 13 else None
s.boite(10,4,14,16,4,14,'jade_fence')
for x,c in ((11,'miel'),(12,'ecru'),(14,'jade'),(15,'ilun')): s.etoffe(x,3,14,c,'south',1) if 0 else None
s.lampe(12,3,14); s.lampe(14,3,14)
s.p(17,1,12,'val_tonneau'); s.p(17,1,13,'val_tonneau'); s.p(17,2,13,'val_caisse'); s.p(9,1,11,'val_vase'); s.potence(18,18,'west'); s.potence(-1,21,'east'); s.meuble(16,1,11,'val_banc','south')
s.pnj(14,1,12,'val_habitant_turquoise_echarpe',200)
s.eau(12,-3,14,-3); s.pnj(16,1,-3,'valcorne_femelle',90); s.meuble(10,1,-1,'val_banc','north') if 0 else s.p(10,1,-1,'val_caisse'); s.p(9,1,-1,'bloc_frondes_sechees'); s.p(8,1,-1,'bloc_frondes_sechees'); s.p(9,2,-1,'bloc_frondes_sechees')
s.fleurs([(-1,14,'jade_fern'),(-1,10,'starpetal'),(-1,4,'dawn_tulip'),(-1,2,'jade_fern'),(2,-1,'jade_fern'),(4,-1,'starpetal'),(19,3,'jade_fern'),(19,8,'dawn_tulip'),(19,12,'jade_fern')])
s.interdit |= {(16,1,4),(16,1,5),(16,1,6),(3,5,15),(5,5,15),(6,5,12),(4,5,7),(3,5,2),(11,5,7),(15,5,7)}; s.garnir(1,1,16,9,1,coffre='auberge'); s.garnir(1,6,5,9,5,coffre='auberge')
s.garnir(1,1,16,9,1,'cuisine',.6); s.garnir(1,11,7,17,1,'salle',.5)
for a in ((1,1,4,4),(1,6,5,9),(10,6,12,9),(14,6,16,9),(1,14,3,17),(5,14,7,17),(1,11,7,12)): s.garnir(*a,5,'chambre',.7)
BAT = s.fini(); PARCELLE = (-3,-6,21,22); DEPART = (4,1,24); CENTRE = (8,8); RECUL = 45
rue = rue([(4,21),(12,20)], PARCELLE)
DEDANS = [(0,0,0,17,16,10),(0,0,10,8,16,18)]; OUVERT = [(0,0,19,8,3,20)]; TERRASSES = [(0,4,19,8,8,20)]; BAIES = []
PIECES = {'grande salle': (8,1,4), 'salle de la rue': (4,1,14), 'derrière le comptoir': (4,1,2), 'couloir': (8,5,7), 'chambre 1': (3,5,2), 'chambre de l’aubergiste': (4,5,7), 'chambre 2': (11,5,7), 'chambre 3': (15,5,7), 'palier': (6,5,12), 'chambre 4': (3,5,15), 'chambre 5': (5,5,15), 'balcon': (4,5,19)}
BUTS = {'porte': (4,1,18), 'porte de la cour': (11,1,10), 'cour': (14,1,14), 'porte de derrière': (14,1,0)}
