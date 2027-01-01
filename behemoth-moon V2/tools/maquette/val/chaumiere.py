"""Petite maison de pierre : une seule pièce, une cheminée, un potager. Sans métier."""
from val.style import *
TITRE, SOUS, METIER = 'Petite maison', 'Habitant sans métier', None
FICHE = fiche("Quelqu’un qui vit seul et rend service à tout le monde : un coup de main au champ, une course au Croissant, un toit à réparer.",
  "le potager plus grand que la maison.", "il a laissé la porte du potager bien fermée ; les navets, eux, sont pour la soupe.")
s = Maison(211)
s.corps(0,0,8,6,1,bas=lambda *a: s.pierre(*a) if a[1] < 3 else 'val_pierre')
s.toit(prisme(-1,-1,9,7,3,[1,1,1,1],axe='x',mat='val_boiserie',rive='val_brique'))
s.g = BAS; s.foyer(8,3,'west'); s.boite(9,1,2,9,3,4,s.pierre); s.cheminee(9,3,4,9,mat=s.pierre)
s.g = BAS; s.entree(2,1,6,'south'); s.fenetre(5,2,6,'south',bac='dawn_tulip'); s.fenetre(0,2,3,'west'); s.fenetre(3,2,0,'north'); s.entree(6,1,0,'north',haut=False)
s.g = ETAGE; s.p(0,5,3,'val_ogive',facing='west')
s.log(4,4,1,4,4,5,'z'); s.log(2,4,1,2,4,5,'z'); s.g = BAS; s.lampe(4,3,3)
s.lit(1,1,1,'west'); s.meuble(1,1,2,'val_buffet','east'); s.p(1,2,2,'val_vase'); s.tablee(4,1,3,'south',('west','east')); s.meuble(7,1,5,'fourneau_auberge','north'); s.meuble(6,1,5,'billot_auberge','north'); s.etagere(6,3,5,'north','vaisselle')
s.meuble(2,1,3,'val_tapis_jardin','south'); s.pnj(6,1,3,'val_habitant_ivoire',90)
# potager fermé, avec son portillon
s.g = JARDIN; s.cloture(-1,-9,7,-3,sauf=[(7,-6)]); s.portillon(7,-6,'east',False)
s.semis(0,-8,2,-4,lambda x,z: f'navet_nacre_culture[age={s.R.choice([2,3,3])}]'); s.semis(4,-8,5,-4,lambda x,z: f'orge_ilun_culture[age={s.R.choice([5,6,7])}]')
for z in range(-8,-3): s.p(3,0,z,'selenian_path'); s.p(6,0,z,'selenian_path')
for x in (4,5): s.p(x,0,-6,'selenian_path'); s.b.pop((x,1,-6),None)
for z in range(-6,0): s.p(8,0,z,'selenian_path')
s.p(7,0,-6,'selenian_path'); s.p(7,0,-1,'selenian_path'); s.p(6,0,-1,'selenian_path')
s.meuble(4,1,7,'val_banc','south'); s.p(8,1,8,'val_tonneau') if 0 else s.p(7,1,7,'val_tonneau'); s.potence(0,8,'east')
s.fleurs([(1,7,'jade_fern'),(3,7,'starpetal'),(8,7,'jade_fern'),(-1,4,'dawn_tulip'),(-1,2,'jade_fern')])
s.garnir(1,1,7,5,1,coffre='maison'); s.garnir(1,1,7,5,1,'cuisine',.6)
BAT = s.fini(); PARCELLE = (-3,-11,11,9); DEPART = (2,1,11); CENTRE = (4,1); RECUL = 30
rue = rue([(2,8)], PARCELLE)
DEDANS = [(0,0,0,8,8,6)]; OUVERT = []; BAIES = []; ENCLOS = {'potager': (3,1,-6)}
PIECES = {'pièce': (3,1,4)}; BUTS = {'porte': (2,1,6), 'porte du potager': (6,1,0), 'potager': (6,1,-6)}
