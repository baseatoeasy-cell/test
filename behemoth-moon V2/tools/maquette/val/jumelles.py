"""Deux maisons mitoyennes sous le même toit, chacune sa porte, son auvent et sa couleur. Sans métier."""
from val.style import *
TITRE, SOUS, METIER = 'Maisons jumelles', 'Deux foyers sans métier', None
FICHE = fiche("Deux sœurs et leurs familles. Elles ont voulu la même maison, puis n’ont jamais été d’accord sur la couleur.",
  "un seul conduit de cheminée pour deux foyers, dans le mur du milieu.", "elles se parlaient encore d’une porte à l’autre.")
s = Maison(227)
P2 = [(0,0),(6,0),(12,0),(0,8),(6,8),(12,8)]
s.corps(0,0,6,8,2,haut=s.clair,pot=[q for q in P2 if q[0] < 7]); s.corps(6,0,12,8,2,haut='val_brique',pot=[q for q in P2 if q[0] > 5])
s.toit(prisme(-1,-1,13,9,7,[1,1,1,2],axe='x',mat='val_boiserie',rive='val_tuile'))
s.g = BAS; s.foyer(6,3,'west',mat='val_brique'); s.foyer(6,6,'east',mat='val_brique'); s.cheminee(6,4,5,14,mat='val_brique')
for k,(X,g,coul,fl,mod) in enumerate(((0,1,'miel','dawn_tulip','val_habitant_turquoise'),(12,-1,'violet','jade_bell','val_habitant_ivoire_echarpe'))):
    e = lambda x: X+g*x; O, E_ = ('west','east') if g > 0 else ('east','west'); u = lambda f: {'west':O,'east':E_}.get(f,f)
    s.g = BAS; s.entree(e(2),1,8,'south'); s.fenetre(e(4),2,8,'south',bac=fl); s.fenetre(e(0),2,5,O); s.fenetre(e(4),2,0,'north',volets=False)
    for x in (1,2,3): s.p(e(x),4,9,'val_auvent',couleur=coul,facing='south')
    s.g = ETAGE; s.fenetre(e(3),6,8,'south'); s.fenetre(e(0),6,3,O); s.fenetre(e(0),6,6,O,volets=False); s.fenetre(e(3),6,0,'north'); s.p(e(0),10,4,'val_ogive',facing=O)
    s.g = BAS; s.escalier_L(e(1),1,'north',E_,1)
    s.tablee(e(3),1,4,'south',('north','south')); s.meuble(e(5),1,7,'val_buffet',O) if k == 0 else s.meuble(e(5),1,1,'val_buffet',O); s.meuble(e(1),1,7,'val_tonneau') if 0 else s.p(e(1),1,6,'val_tonneau'); s.lampe(e(3),3,5)
    s.meuble(e(1),1,5,'fourneau_auberge',E_)
    s.g = ETAGE; s.lit(e(1),5,6,O); s.lit(e(1),5,7,O); s.meuble(e(1),5,5,'val_buffet',E_); s.p(e(1),6,5,'val_lampe_miel'); s.meuble(e(3),5,5,'val_tapis_ilun' if k == 0 else 'val_tapis_jardin','south'); s.meuble(e(3),5,6,'val_tapis_ilun' if k == 0 else 'val_tapis_jardin','south'); s.log(e(1),8,4,e(5),8,4,'x'); s.lampe(e(3),7,4)
    s.g = JARDIN; s.meuble(e(5),1,9,'val_banc','south'); s.pnj(e(3),1,11,mod,-90 if k == 0 else 90); s.fleurs([(e(0),9,'jade_fern'),(e(5),9,'starpetal'),(e(-1),6,'jade_fern'),(e(-1),2,fl)])
s.g = JARDIN; s.potence(6,11,'west'); s.p(6,1,9,'val_vase')
s.garnir(1,1,5,7,5,coffre='maison'); s.garnir(7,1,11,7,5,coffre='maison')
for a,b in ((1,5),(7,11)): s.garnir(a,1,b,7,1,'cuisine'); s.garnir(a,1,b,7,5,'chambre')
BAT = s.fini(); PARCELLE = (-3,-3,15,12); DEPART = (2,1,14); CENTRE = (6,3); RECUL = 35
rue = rue([(2,10),(10,10)], PARCELLE)
DEDANS = [(0,0,0,12,14,8)]; OUVERT = []; BAIES = []
PIECES = {'salle ouest': (4,1,6), 'chambre ouest': (3,5,3) if 0 else (4,5,3)}; BUTS = {'porte ouest': (2,1,8), 'porte est': (10,1,8), 'salle est': (8,1,3), 'chambre est': (8,5,3)}
