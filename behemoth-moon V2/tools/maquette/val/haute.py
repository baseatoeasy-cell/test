"""Maison haute : trois niveaux sur un petit terrain, pour les rues serrées. Sans métier."""
from val.style import *
TITRE, SOUS, METIER = 'Maison haute', 'Habitants sans métier', None
FICHE = fiche("Un vieux couple qui a préféré monter que s’étaler. Elle dort tout en haut pour voir la planète se lever, lui a gardé le lit du milieu.",
  "le balcon du dernier étage, juste au-dessus de la rue.", "on a descendu un panier vide ; il attend au pied de l’escalier.")
s = Maison(229); T = 6
s.corps(0,0,T,T,3,haut=lambda *a: s.clair() if a[1] < 9 else 'val_boiserie',sol='val_boiserie')
s.toit(prisme(-1,-1,T+1,T+1,11,[1,2,2,2],'croupe',mat='val_tuile',faite=False)); s.p(3,17,3,'val_fleuron')
s.g = BAS; s.entree(3,1,T,'south'); s.fenetre(T,2,3,'east'); s.fenetre(0,2,4,'west',volets=False); s.fenetre(1,2,T,'south',volets=False); s.fenetre(5,2,T,'south',volets=False)
for x in (2,3,4): s.marche(x,4,T+1,'val_tuile','north')
for x in (2,4): s.console(x,3,T+1,'north')
s.g = ETAGE; s.fenetre(3,6,T,'south',bac='dawn_tulip'); s.fenetre(0,6,3,'west'); s.fenetre(T,6,2,'east'); s.fenetre(3,6,0,'north')
s.fenetre(0,10,3,'west'); s.fenetre(T,10,3,'east'); s.fenetre(3,10,0,'north')
# balcon du haut
s.boite(0,8,T+1,6,8,T+2,'jade_planks'); s.porte(1,9,T,'north'); s.fenetre(3,10,T,'south',volets=False); s.fenetre(5,10,T,'south',volets=False)
for x in range(0,7): s.p(x,9,T+2,'jade_fence')
for x in (0,6): s.p(x,9,T+1,'jade_fence'); s.console(x,7,T+1,'north')
s.g = BAS; s.escalier_L(1,1,'north','east',1); s.g = ETAGE; s.escalier_L(5,5,'south','west',5)
s.g = BAS; s.tablee(4,1,3,'south',('north','south')) if 0 else s.tablee(5,1,4,'south',('north',)); s.meuble(5,1,2,'fourneau_auberge','west'); s.p(1,1,5,'val_tonneau'); s.lampe(3,3,3); s.meuble(3,1,3,'val_tapis_jardin','south')
s.g = ETAGE; s.lit(1,5,2,'north') if 0 else s.lit(1,5,3,'west'); s.meuble(1,5,4,'val_buffet','east'); s.lampe(3,7,3)
s.lit(5,9,1,'east'); s.meuble(5,9,2,'val_buffet','west'); s.p(5,10,2,'val_lampe_miel'); s.meuble(3,9,3,'val_tapis_ilun','south'); s.meuble(3,9,2,'val_tapis_ilun','south'); s.log(1,12,3,5,12,3,'x'); s.lampe(3,11,3)
s.g = JARDIN; s.meuble(5,1,7,'val_banc','south'); s.potence(-1,8,'east'); s.fleurs([(1,7,'jade_fern'),(0,7,'starpetal'),(7,4,'jade_fern'),(7,2,'jade_bell'),(-1,3,'dawn_tulip')]); s.p(7,1,5,'val_tonneau'); s.p(7,1,6,'val_caisse'); s.pnj(1,1,9,'val_habitant_turquoise_echarpe',150)
s.garnir(1,1,5,5,9,coffre='maison'); s.garnir(1,1,5,5,1,'cuisine'); s.garnir(1,1,5,5,5,'salle'); s.garnir(1,1,5,5,9,'chambre')
BAT = s.fini(); PARCELLE = (-3,-3,9,9); DEPART = (3,1,11); CENTRE = (3,3); RECUL = 36
rue = rue([(3,8)], PARCELLE)
DEDANS = [(0,0,0,T,18,T)]; OUVERT = []; TERRASSES = [(0,8,T+1,6,12,T+2)]; BAIES = []
PIECES = {'salle': (3,1,4), 'chambre du milieu': (4,5,3), 'chambre du haut': (3,9,3), 'balcon': (3,9,7)}; BUTS = {'porte': (3,1,6)}
