"""Maison de famille : trois lits à l'étage, la grande table en bas, le linge derrière. Sans métier."""
from val.style import *
TITRE, SOUS, METIER = 'Maison de famille', 'Habitants sans métier', None
FICHE = fiche("Deux parents et leur enfant. L’un aide aux récoltes, l’autre garde les petits du voisinage ; la grande table sert à tous.",
  "le linge des trois couleurs du Val qui sèche derrière.", "l’enfant a filé au jardin en laissant sa chaise tirée.")
s = Maison(223); T = 9
s.corps(0,0,T,8,2,pot=[(0,0),(T,0),(0,8),(T,8)],pot2=[(0,0),(T,0),(0,8),(T,8),(0,4),(T,4)])
s.toit(prisme(-1,-1,T+1,9,7,[1,1,1,2],axe='x',mat='val_tuile',rive='val_boiserie'))
s.g = BAS; s.boite(-1,-1,3,-1,4,5,s.pierre); s.cheminee(-1,4,5,14,mat=s.pierre)
s.g = BAS; s.entree(3,1,8,'south'); s.fenetre(6,2,8,'south',bac='jade_bell'); s.fenetre(1,2,8,'south',volets=False); s.fenetre(T,2,5,'east'); s.fenetre(5,2,0,'north',volets=False); s.entree(8,1,0,'north',haut=False)
for x in (2,3,4): s.marche(x,4,9,'val_tuile','north')
for x in (2,4): s.console(x,3,9,'north')
s.g = ETAGE; s.fenetre(3,6,8,'south',bac='dawn_tulip'); s.fenetre(7,6,8,'south'); s.fenetre(T,6,2,'east'); s.fenetre(T,6,6,'east'); s.fenetre(0,6,6,'west',volets=False); s.fenetre(6,6,0,'north'); s.p(T,10,4,'val_ogive',facing='east')
# salle
s.g = BAS; s.foyer(0,4,'east'); s.escalier(6,1,1,'west'); s.p(4,1,1,'val_tonneau'); s.p(3,1,1,'val_caisse')
s.tablee(5,1,5,'south',('west','east','north','south')); s.meuble(8,1,4,'fourneau_auberge','west'); s.meuble(8,1,5,'billot_auberge','west'); s.meuble(8,1,6,'val_buffet','west'); s.etagere(8,3,4,'west','vaisselle'); s.lampe(5,3,4); s.lampe(2,3,6)
s.meuble(2,1,4,'val_tapis_ilun','east'); s.meuble(3,1,4,'val_tapis_ilun','east'); s.pnj(6,1,3,'val_habitant_jade',60)
# chambres : les parents à l'est, l'enfant à l'ouest
s.g = ETAGE; s.lit(8,5,6,'east'); s.lit(8,5,7,'east'); s.meuble(8,5,5,'val_buffet','west'); s.p(8,6,5,'val_lampe_miel'); s.lit(1,5,7,'west'); s.meuble(1,5,6,'val_buffet','east'); s.p(1,6,6,'val_vase')
s.boite(5,5,4,5,7,7,'val_boiserie'); s.boite(6,5,4,8,7,4,'val_boiserie') ; s.porte(5,5,5,'east') if 0 else s.porte(6,5,4,'south'); s.p(6,7,4,'val_boiserie')
s.meuble(7,5,6,'val_tapis_ilun','east') if 0 else None; s.meuble(3,5,5,'val_tapis_jardin','south'); s.meuble(3,5,6,'val_tapis_jardin','south'); s.log(1,8,4,8,8,4,'x'); s.lampe(3,7,4); s.log(6,8,5,6,8,6,'z'); s.lampe(6,7,6)
# derrière : le linge et le jardin clos
s.g = JARDIN; s.cloture(-1,-8,T+1,0,sauf=[(x,0) for x in range(0,T+1)]+[(T+1,-3)]); s.portillon(T+1,-3,'east',False)
s.boite(1,1,-5,1,3,-5,'jade_fence'); s.boite(6,1,-5,6,3,-5,'jade_fence'); s.boite(1,3,-5,6,3,-5,'jade_fence')
for x,c in ((2,'ilun'),(3,'miel'),(4,'jade'),(5,'ecru')): s.etoffe(x,2,-5,c,'south',2)
for x in (8,): s.p(x,0,-1,'val_pave'); s.p(x,0,-2,'selenian_path'); s.p(x,0,-3,'selenian_path'); s.p(9,0,-3,'selenian_path'); s.p(10,0,-3,'selenian_path')
s.meuble(3,1,-1,'val_banc','north'); s.pnj(4,1,-3,'val_enfant_turquoise',30); s.p(6,1,-1,'val_tonneau'); s.semis(1,-7,7,-7,lambda x,z: s.R.choice(['jade_bell','dawn_tulip','starpetal','jade_fern']),'selenian_grass_block')
s.meuble(7,1,9,'val_banc','south'); s.potence(0,10,'east'); s.fleurs([(1,9,'jade_fern'),(5,9,'starpetal'),(9,9,'jade_fern'),(10,3,'dawn_tulip'),(10,5,'jade_fern'),(-1,7,'jade_fern')])
s.garnir(1,1,8,7,5,coffre='maison'); s.garnir(1,1,8,7,1,'cuisine'); s.garnir(1,1,4,7,5,'chambre'); s.garnir(6,5,8,7,5,'chambre',.6)
BAT = s.fini(); PARCELLE = (-3,-10,12,11); DEPART = (3,1,13); CENTRE = (5,2); RECUL = 35
rue = rue([(3,10)], PARCELLE)
DEDANS = [(0,0,0,T,14,8)]; OUVERT = []; BAIES = []; ENCLOS = {'jardin': (3,1,-3)}
PIECES = {'salle': (4,1,3), 'chambre de l’enfant': (3,5,4), 'chambre des parents': (6,5,6)}; BUTS = {'porte': (3,1,8), 'jardin': (8,1,-3)}
