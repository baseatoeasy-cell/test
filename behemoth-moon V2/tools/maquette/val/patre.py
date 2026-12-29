"""Bergerie du pâtre des Valcornes : la maison et l'étable sous un même grand toit de bois."""
from val.style import *
TITRE, SOUS, METIER = 'Bergerie du pâtre', 'Le pâtre des Valcornes', 'patre'
FICHE = fiche("Un pâtre des Valcornes. Il dort sous le même toit que ses bêtes, sonne le cor au-dessus de l’abreuvoir et garde les crinières de mue pour le tisserand.",
  "la lucarne à foin au-dessus de l’étable, avec sa botte pendue à la potence.", "il descendait une botte de frondes ; le petit Valcorne n’a pas attendu.")
s = Maison(17); mur = lambda *a: s.pierre(*a) if a[1] < 3 else 'val_pierre'
s.corps(0,0,7,8,1,bas=mur,pot=[(0,0),(0,8),(7,0),(7,8)])
s.g = ETAGE; s.plancher(0,0,7,8,4); s.ceinture(0,0,7,8,4); s.murs(0,0,7,8,5,5,s.clair,((0,0),(0,8),(7,0),(7,8)))
s.g = BAS; s.murs(8,0,16,8,1,5,mur,[(16,0),(16,8),(12,0)],'val_pave'); s.vide(9,1,8,15,5,8); s.log(8,1,8,8,5,8); s.log(12,1,8,12,5,8); s.boite(8,0,8,16,0,8,'val_pave')
s.log(8,5,8,16,5,8,'x'); s.console(9,4,8,'west'); s.console(11,4,8,'east'); s.console(13,4,8,'west'); s.console(15,4,8,'east')
s.g = ETAGE; s.plancher(8,0,16,3,5,'val_boiserie'); s.log(8,5,3,16,5,3,'x')                       # le fenil
s.toit(prisme(-1,-1,17,9,5,[1,1,1,1],'croupe',mat='val_boiserie'), prisme(9,3,15,9,8,[1,1],axe='z',mat='val_boiserie',rive='val_brique',bouts=(False,True)))
# lucarne à foin
s.g = ETAGE
for x in range(10,15): s.boite(x,6,8,x,9 if abs(x-12) < 2 else 8,8,'val_pierre')
for x in (10,14): s.log(x,6,8,x,8,8)
s.vide(12,6,8,12,7,8); s.log(12,8,8,12,8,10,'z'); s.p(12,7,10,'jade_fence'); s.p(12,6,10,'bloc_frondes_sechees')
# ouvertures
s.g = BAS; s.entree(3,1,8,'south'); s.fenetre(5,2,8,'south',volets=False,bac='dawn_tulip'); s.fenetre(1,2,8,'south',volets=False); s.fenetre(0,2,6,'west'); s.fenetre(3,2,0,'north'); s.fenetre(10,3,0,'north',volets=False); s.fenetre(14,3,0,'north',volets=False); s.fenetre(16,3,3,'east',volets=False)
s.entree(7,1,6,'east',haut=False); s.passage(8,1,6)
for x in (2,3,4): s.marche(x,4,9,'val_tuile','north')
for x in (2,4): s.console(x,3,9,'north')
s.g = BAS; s.boite(-1,-1,1,-1,4,3,s.pierre); s.cheminee(-1,2,5,11,mat=s.pierre)
# salle
s.foyer(0,2,'east'); s.escalier(5,1,1,'west'); s.p(3,1,1,'val_tonneau'); s.p(2,1,1,'val_caisse')
s.tablee(3,1,5,'south',('west','east','north')); s.meuble(1,1,7,'val_buffet','north'); s.meuble(6,1,3,'fourneau_auberge','west'); s.meuble(6,1,4,'billot_auberge','west'); s.etagere(6,3,3,'west','vaisselle'); s.etagere(6,3,4,'west','bocaux'); s.p(6,1,7,'val_tonneau') if 0 else None
s.lampe(3,3,4); s.meuble(2,1,3,'val_tapis_jardin','east'); s.meuble(3,1,3,'val_tapis_jardin','east')
# combles
s.g = ETAGE; s.lit(1,5,5,'west'); s.meuble(1,5,4,'val_buffet','east'); s.p(1,6,4,'val_vase'); s.meuble(3,5,5,'val_tapis_ilun','east'); s.meuble(6,5,6,'val_archives','west'); s.p(5,5,7,'val_tonneau'); s.pose((6,5,7,'bloc_mousse_douce')); s.log(3,8,3,3,8,5,'z'); s.lampe(3,7,4)
s.entree(7,5,5,'east',haut=False) if 0 else None
# étable
s.g = BAS; s.p(10,1,5,'abreuvoir',facing='south'); s.pnj(10,1,6,'val_patre_ivoire',180,'travail',.7); s.pnj(14,1,5,'valcorne_femelle',160,'broute',1.2)
s.pose((9,1,1,'bloc_frondes_sechees'),(10,1,1,'bloc_frondes_sechees'),(9,2,1,'bloc_frondes_sechees'),(15,1,1,'val_tonneau'),(14,1,1,'val_tonneau'),(15,1,2,'val_caisse'))
s.boite(12,1,1,12,1,2,'jade_fence'); s.lampe(10,4,6) if 0 else None; s.lampe(12,4,2); s.log(8,5,6,12,5,6,'x'); s.lampe(10,4,6)
s.escalier(9,1,6,'north',n=5) if 0 else None
# échelle de meunier vers le fenil, depuis les combles de la maison
s.g = ETAGE; s.vide(7,5,2,8,7,2); s.marche(7,5,2,'val_boiserie','east'); s.p(8,5,2,'val_boiserie')
s.pose((9,6,1,'bloc_frondes_sechees'),(10,6,1,'bloc_frondes_sechees'),(11,6,1,'bloc_frondes_sechees'),(15,6,2,'bloc_frondes_sechees'),(14,6,1,'bloc_frondes_sechees'))
for x in range(9,16): s.p(x,6,3,'jade_fence')
s.p(13,6,2,'val_lampe_miel')
# enclos
s.g = JARDIN; s.cloture(8,9,24,19,sauf=[(15,19),(8,14)]+[(x,9) for x in range(9,24)]); s.cloture(17,0,24,9,sauf=[(17,z) for z in range(1,10)]+[(x,9) for x in range(17,24)]); s.portillon(8,14,'west',False)
s.portillon(15,19,'south',False)
s.pnj(20,1,13,'valcorne_male',60,'broute',.8); s.pnj(17,1,16,'valcorne_petit',-40,'repos',.3)
s.pose((22,1,2,'bloc_frondes_sechees'),(23,1,2,'bloc_frondes_sechees'),(22,2,2,'bloc_frondes_sechees'),(23,1,3,'bloc_frondes_sechees')); s.eau(20,4,22,5); s.boite(9,0,9,15,0,10,'selenian_soil')
for x,z in ((24,9),(24,19),(8,19)): s.p(x,2,z,'firefly_jar',hanging=False)
s.meuble(5,1,10,'val_banc','south'); s.p(3,1,9,'val_passage',facing='south'); s.fleurs([(1,9,'jade_fern'),(5,9,'starpetal'),(-1,6,'dawn_tulip'),(-1,8,'jade_fern'),(7,9,'jade_bell')])
for z,h in ((5,2),(6,1)): s.boite(-1,1,z,-1,h,z,'jade_log',axis='x')
s.fleurs([(-1,5,'jade_fern')])
s.garnir(1,1,6,7,5,coffre='patre')
# les murs encore nus
s.garnir(1,1,6,7,1,'cuisine'); s.garnir(1,1,6,7,5,'chambre',.6,haut=2)
BAT = s.fini(); PARCELLE = (-3,-3,25,20); DEPART = (3,1,21)
rue = rue([(3,9),(15,20)], PARCELLE)
DEDANS = [(0,0,0,7,14,8)]; OUVERT = [(8,0,0,16,14,9)]; BAIES = []; ENCLOS = {'enclos des Valcornes': (18,1,12), 'étable': (11,1,4)}
PIECES = {'salle': (3,1,7), 'chambre': (3,5,5), 'fenil': (12,6,2) , 'étable': (11,1,4)}
BUTS = {'porte': (3,1,8), 'enclos': (18,1,12), 'mare': (19,1,5)}
