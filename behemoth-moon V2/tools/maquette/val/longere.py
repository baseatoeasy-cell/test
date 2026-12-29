"""Longère des anciens : tout au rez-de-chaussée, une galerie couverte sur la rue. Sans métier."""
from val.style import *
TITRE, SOUS, METIER = 'Longère des anciens', 'Les anciens du village', None
FICHE = fiche("Les deux plus vieux du village. Plus d’escalier à monter ; ils passent la journée sous la galerie, et rien de ce qui passe dans la rue ne leur échappe.",
  "les bancs de la galerie, toujours pris.", "l’un d’eux est rentré chercher une couverture.",
  "un endroit tout trouvé pour raconter les vieilles histoires : à remplir seulement avec les textes déjà écrits.")
s = Maison(233)
s.corps(0,0,14,6,1,bas=lambda *a: s.pierre(*a) if a[1] < 2 else 'val_pierre',pot=[(0,0),(14,0),(0,6),(14,6),(9,0),(9,6)])
s.toit(prisme(-1,-1,15,9,3,[1,1,1,1,1],axe='x',mat='val_tuile',rive='val_boiserie'))
s.g = BAS; s.boite(0,-1,7,14,-1,8,'cobbled_lunar_stone'); s.boite(0,0,7,14,0,8,'val_pave')
for x in (0,5,9,14): s.log(x,1,8,x,3,8)
s.g = BAS; s.boite(-1,-1,2,-1,3,4,s.pierre); s.foyer(0,3,'east'); s.cheminee(-1,3,4,10,mat=s.pierre)
s.g = BAS; s.entree(3,1,6,'south'); s.fenetre(6,2,6,'south',volets=False); s.fenetre(11,2,6,'south',volets=False); s.fenetre(14,2,3,'east'); s.fenetre(4,2,0,'north'); s.fenetre(11,2,0,'north'); s.entree(7,1,0,'north',haut=False); s.g = ETAGE; s.p(14,6,4,'val_ogive',facing='east')
s.g = BAS; s.boite(9,1,1,9,3,5,'val_boiserie'); s.porte(9,1,3,'east'); s.g = ETAGE
for z in range(1,6): s.boite(9,4,z,9,s.surface[9,z]-1,z,'val_boiserie',force=False)
s.log(5,4,1,5,4,5,'z'); s.log(3,4,1,3,4,5,'z') if 0 else None; s.log(11,4,1,11,4,5,'z')
s.g = BAS; s.lampe(5,3,3); s.lampe(11,3,3); s.tablee(4,1,3,'south',('west','east')); s.meuble(8,1,5,'fourneau_auberge','north'); s.meuble(7,1,5,'billot_auberge','north'); s.meuble(5,1,1,'val_buffet','south') ; s.etagere(7,3,5,'north','vaisselle')
s.lit(13,1,1,'east'); s.lit(13,1,2,'east'); s.meuble(13,1,4,'val_archives','west'); s.meuble(11,1,3,'val_tapis_ilun','south'); s.meuble(11,1,4,'val_tapis_ilun','south')
s.g = JARDIN; s.meuble(6,1,7,'val_banc','south'); s.meuble(7,1,7,'val_banc','south'); s.meuble(11,1,7,'val_banc','south'); s.p(12,1,7,'val_vase'); s.p(1,1,7,'val_tonneau'); s.pnj(8,1,7,'val_habitant_ivoire_echarpe',0); s.lampe(4,3,8) if 0 else None
s.g = ETAGE; s.log(3,4,7,3,4,8,'z') if 0 else None
s.g = JARDIN; s.semis(1,-3,5,-2,lambda x,z: s.R.choice(['dawn_tulip','jade_bell','selenite_rose','jade_fern']),'selenian_grass_block'); s.semis(9,-3,13,-2,lambda x,z: s.R.choice(['starpetal','moonbloom','jade_fern']),'selenian_grass_block'); s.potence(16,10,'west'); s.fleurs([(15,3,'jade_fern'),(15,5,'dawn_tulip'),(-2,3,'jade_fern'),(10,10,'starpetal')])
s.garnir(1,1,8,5,1,coffre='maison'); s.garnir(1,1,8,5,1,'cuisine'); s.garnir(10,1,13,5,1,'chambre')
BAT = s.fini(); PARCELLE = (-4,-5,18,11); DEPART = (3,1,13); CENTRE = (7,3); RECUL = 35
rue = rue([(3,9)], PARCELLE)
DEDANS = [(0,0,0,14,9,6)]; OUVERT = [(0,0,7,14,5,9)]; BAIES = []
PIECES = {'salle': (3,1,4), 'chambre': (11,1,4), 'galerie': (4,1,7)}; BUTS = {'porte': (3,1,6), 'porte de derrière': (7,1,0)}
