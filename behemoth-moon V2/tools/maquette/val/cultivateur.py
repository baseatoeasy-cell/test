"""Ferme du cultivateur d'Ilun : maison basse, grange, grenier sur pilotis, champ irrigué."""
from val.style import *
TITRE, SOUS, METIER = 'Ferme du cultivateur', 'Le cultivateur d’Ilun', 'cultivateur'
FICHE = fiche("Un cultivateur d’Ilun et sa famille. Il sème l’orge d’Ilun, le navet nacré et la fève de treille, dose ses semences au grainier dans la grange, et garde le grain au sec dans le grenier sur pilotis.",
  "les melons-lanternes qui éclairent le bord du champ la nuit, et l’épouvantail qui en porte un en guise de tête.", "il a laissé sa brassée d’orge au pied de l’escalier de la grange.")
s = Maison(41)
bois = lambda *a: 'val_boiserie'
# ---- maison basse
s.corps(0,0,10,8,1,bas=lambda *a: 'val_brique' if a[1] > 1 else s.pierre(*a),pot=[(0,0),(10,0),(0,8),(10,8),(5,8),(5,0)])
s.g = ETAGE; s.plancher(0,0,10,8,4); s.ceinture(0,0,10,8,4); s.murs(0,0,10,8,5,5,s.clair,((0,0),(10,0),(0,8),(10,8)))
# ---- grange
s.g = BAS; s.murs(11,-2,17,10,1,5,lambda *a: s.pierre(*a) if a[1] == 1 else 'val_boiserie',[(11,-2),(17,-2),(11,10),(17,10),(17,2),(17,6),(12,10),(16,10)],'val_pave')
s.vide(13,1,10,15,4,10); s.log(12,5,10,16,5,10,'x'); s.console(13,4,10,'west'); s.console(15,4,10,'east')
s.g = ETAGE; s.plancher(12,-1,16,2,4); s.log(12,4,2,16,4,2,'x')
s.toit(prisme(-1,-1,10,9,5,axe='x',bouts=(True,False)), prisme(10,-3,18,11,5,[1,2,2],mat='val_boiserie',rive='jade'))
# lucarne et ouvertures
s.g = BAS
s.entree(3,1,8,'south'); s.fenetre(7,2,8,'south',bac='dawn_tulip'); s.fenetre(1,2,8,'south',volets=False); s.fenetre(3,2,0,'north'); s.fenetre(0,2,5,'west'); s.entree(9,1,0,'north')
s.entree(10,1,4,'east',haut=False); s.passage(11,1,4)
for x in (2,3,4): s.marche(x,4,9,'val_boiserie','north')
s.g = ETAGE; s.fenetre(0,6,3,'west',h=1); s.fenetre(0,6,5,'west'); s.p(17,3,0,'val_ogive',facing='east'); s.p(17,3,4,'val_ogive',facing='east'); s.p(14,7,10,'val_ogive',facing='south'); s.p(14,8,10,'val_ogive',facing='south'); s.p(14,7,-2,'val_ogive',facing='north')
s.cheminee(-1,2,1,10,mat=s.pierre); s.g = BAS; s.boite(-1,-1,1,-1,4,3,s.pierre)
# ---- salle
s.foyer(0,2,'east'); s.escalier(8,1,1,'west'); s.p(6,1,1,'val_tonneau'); s.p(5,1,1,'val_caisse'); s.p(5,2,1,'val_vase')
s.meuble(3,1,5,'table_auberge','south'); s.meuble(4,1,5,'table_auberge','south')
for x,z,f in ((3,6,'north'),(4,6,'north'),(2,5,'east'),(5,5,'west')): s.meuble(x,1,z,'val_chaise',f)
s.meuble(9,1,7,'fourneau_auberge','west'); s.meuble(9,1,6,'billot_auberge','west'); s.meuble(8,1,7,'val_buffet','north'); s.etagere(9,3,6,'west','vaisselle'); s.etagere(9,3,7,'west','bocaux'); s.p(1,1,7,'val_tonneau')
s.meuble(3,1,2,'val_tapis_jardin','east'); s.meuble(3,1,3,'val_tapis_jardin','east'); s.meuble(1,1,4,'fauteuil_des_memoires','east')
s.lampe(3,3,4); s.lampe(7,3,5)
# ---- combles : deux lits
s.g = ETAGE; s.lit(1,5,4,'west'); s.lit(1,5,6,'west'); s.meuble(1,5,5,'val_buffet','east'); s.p(1,6,5,'val_lampe_miel')
s.meuble(3,5,4,'val_tapis_ilun','east'); s.meuble(3,5,5,'val_tapis_ilun','east'); s.meuble(9,5,4,'val_archives','west'); s.meuble(9,5,5,'val_buffet','west'); s.p(9,5,6,'val_caisse'); s.p(8,5,7,'bloc_mousse_douce'); s.p(9,5,7,'val_tonneau'); s.lampe(6,8,4) if 0 else None
s.log(5,8,3,5,8,5,'z'); s.lampe(5,7,4)
# ---- grange : le grainier, le foin, les sacs
s.g = BAS; s.p(15,1,0,'grainier_ilun',facing='south'); s.pnj(15,1,1,'val_cultivateur_jade',180,'travail',.8)
s.pose((12,1,-1,'val_tonneau'),(13,1,-1,'val_tonneau'),(12,2,-1,'val_tonneau'),(12,1,0,'val_caisse'),(12,1,7,'bloc_frondes_sechees'),(12,1,8,'bloc_frondes_sechees'),(12,2,8,'bloc_frondes_sechees'),(12,1,6,'val_caisse'),(16,1,8,'bloc_frondes_sechees'))
s.escalier(16,1,6,'north'); s.lampe(14,3,1); s.lampe(14,3,-1) if 0 else None
s.g = ETAGE
for x in range(12,16): s.p(x,5,2,'jade_fence')
s.pose((12,5,-1,'bloc_frondes_sechees'),(13,5,-1,'bloc_frondes_sechees'),(12,5,0,'bloc_frondes_sechees'),(12,6,-1,'bloc_frondes_sechees'),(14,5,-1,'bloc_frondes_sechees'),(12,6,0,'bloc_frondes_sechees'))
s.log(12,6,6,16,6,6,'x'); s.lampe(14,5,6); s.log(12,8,1,16,8,1,'x') if 0 else None
s.p(16,6,0,'val_tonneau') if 0 else s.p(16,5,-1,'val_tonneau')
s.lampe(14,8,0) if 0 else s.p(15,5,-1,'val_lampe_miel')
# ---- grenier sur pilotis
s.g = BAS; s.boite(21,0,-6,25,0,-2,'cobbled_lunar_stone')
for x in (21,25):
    for z in (-6,-2): s.log(x,1,z,x,2,z)
s.boite(21,3,-6,25,3,-2,'jade_planks'); s.murs(21,-6,25,-2,4,6,'val_boiserie','coins',vider=True)
s.porte(23,4,-2,'north'); s.p(25,5,-4,'val_ogive',facing='east')
for i,z in enumerate((1,0,-1)):
    s.marche(23,1+i,z,'jade','north'); s.boite(23,0,z,23,i,z,'cobbled_lunar_stone')
s.toit(prisme(20,-7,26,-1,6,[1,2],'croupe',mat='val_boiserie',faite=False)); s.p(23,10,-4,'val_fleuron'); s.g = BAS; s.lampe(23,2,-4)
s.g = BAS; s.pose((22,4,-5,'val_tonneau'),(23,4,-5,'val_caisse'),(24,4,-5,'val_tonneau'),(22,5,-5,'val_caisse'),(22,4,-4,'bloc_frondes_sechees')); s.p(24,4,-4,'val_lampe_miel'); s.pose((22,1,-4,'bloc_frondes_sechees'),(23,1,-4,'bloc_frondes_sechees'),(22,1,-5,'val_tonneau'))
# ---- champ
s.g = JARDIN; R = s.R
s.semis(-13,-5,-10,8,lambda x,z: f'orge_ilun_culture[age={R.choice([6,7,7,7])}]'); s.semis(-8,-5,-7,8,lambda x,z: f'navet_nacre_culture[age={R.choice([2,3,3])}]')
s.semis(-6,-5,-6,8,lambda x,z: None if z in (1,2) else f'feve_treille_culture[age=3]')
for z in range(-5,9):
    s.p(-9,0,z,'eau'); s.p(-9,-1,z,'selenian_soil'); s.p(-5,0,z,'selenian_path'); s.p(-4,0,z,'selenian_path') if z < 3 else None
    if z not in (1,2): s.p(-6,2,z,'feve_treille_haut[age=3]')
for z in (-6,9):
    for x in (-13,-10,-7): s.p(x,1,z,'melon_lanterne')
s.cloture(-15,-7,-3,10,sauf=[(-3,1),(-3,0)]); s.portillon(-3,1,'east'); s.p(-3,1,0,'jade_fence')
s.boite(-14,1,2,-14,2,2,'jade_fence'); s.p(-14,2,1,'jade_fence'); s.p(-14,2,3,'jade_fence'); s.p(-14,3,2,'melon_lanterne')
s.pnj(-5,1,4,'val_enfant_jade',90)
s.boite(-2,0,1,-1,0,1,'selenian_path')
s.p(18,1,8,'val_tonneau'); s.p(18,1,7,'bloc_frondes_sechees'); s.potence(12,13,'east'); s.meuble(5,1,9,'val_banc','south')
s.fleurs([(1,9,'jade_fern'),(9,9,'starpetal'),(-1,9,'dawn_tulip'),(18,1,'dawn_tulip'),(8,9,'jade_fern')]); s.p(3,1,9,'val_passage',facing='south')
for z in range(0,3): s.p(23,0,z+2,'selenian_path')
for x in range(18,24): s.p(x,0,3,'selenian_path')
for q in ((8,-1),(9,-1),(9,-2)): s.p(q[0],0,q[1],'selenian_path')
s.p(17,1,3,'jade_door') if 0 else None
s.garnir(12,-1,16,9,1,coffre='cultivateur')
# les murs encore nus
s.garnir(1,1,9,7,1,'cuisine'); s.garnir(1,1,9,7,5,'chambre',.6,haut=2)
BAT = s.fini(); PARCELLE = (-15,-8,27,13); DEPART = (3,1,14)
rue = rue([(3,9),(14,11)], PARCELLE)
DEDANS = [(0,0,0,10,14,8),(21,3,-6,25,10,-2)]; OUVERT = [(11,0,-2,17,14,10)]; BAIES = []; ENCLOS = {'champ': (-5,1,3)}
PIECES = {'salle': (3,1,7), 'cuisine': (8,1,6), 'chambre': (3,5,4), 'grange': (14,1,5), 'fenil': (14,5,1)}
BUTS = {'porte': (3,1,8), 'porte de derrière': (9,1,0), 'champ': (-5,1,3), 'grenier': (23,4,-3)}
