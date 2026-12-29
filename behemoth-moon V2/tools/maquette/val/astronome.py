"""Observatoire de l'astronome d'Ilun."""
from val.style import *
TITRE, SOUS, METIER = 'Observatoire', 'L’astronome d’Ilun', 'astronome'
FICHE = fiche("Une astronome d’Ilun. Elle dort le jour, relève les astres la nuit depuis la terrasse, et range ses cartes dans la bibliothèque du bas.",
  "le télescope sur la terrasse, au-dessus de tous les toits.", "elle vient de se coucher ; la lampe de la terrasse brûle encore.",
  "l’observatoire regarde les Lunes Béhémoth : à citer plus tard dans une phrase d’astronome, sans parler d’Aelthir ni de Khar’Zuul.")
s = Maison(101)
bas = lambda *a: 'val_appareil' if a[1] > 1 else s.pierre(*a)
A = s.corps(0,0,8,8,2,bas=bas,pot=[(0,0),(0,8),(8,0),(8,8)])
# tour : 7 x 7, trois niveaux et une terrasse
s.corps(9,1,15,7,3,bas=bas,haut=lambda *a: 'val_brique' if a[1] < 9 else 'val_appareil',pot=[(9,1),(15,1),(9,7),(15,7)])
s.toit(prisme(-1,-1,8,9,7,[1,2,1],axe='x',mat='val_tuile',rive='val_appareil',bouts=(True,False)))
s.g = ETAGE; s.plancher(8,0,16,8,12,'val_pierre'); s.boite(9,12,1,15,12,7,'val_pave')
for x in range(8,17):
    for z in range(0,9):
        if x in (8,16) or z in (0,8): s.p(x,13,z,'val_balustre',facing='south' if z in (0,8) else 'east'); s.p(x,12,z,'val_liseret_jade')
for x in (8,16):
    for z in (0,8): s.p(x,13,z,'val_socle'); s.p(x,14,z,'val_fut'); s.p(x,15,z,'val_chapiteau'); s.p(x,16,z,'val_lampe_sel')
for k in (2,4,6): s.console(9+k,11,0,'south'); s.console(9+k,11,8,'north'); s.console(16,11,1+k,'west') if k < 6 else None
s.perce |= {(x,y,z) for x in (8,) for y in range(8,30) for z in range(0,9)}
# ouvertures
s.g = BAS; s.entree(4,1,8,'south'); s.fenetre(2,2,8,'south',volets=False); s.fenetre(6,2,8,'south',volets=False); s.fenetre(0,2,4,'west',bac='moonbloom'); s.entree(3,1,0,'north'); s.vide(8,1,4,9,2,4); s.porte(8,1,4,'west'); s.fenetre(12,2,7,'south',volets=False); s.fenetre(15,2,4,'east',volets=False)
for x in (3,4,5): s.marche(x,4,9,'val_tuile','north')
for x in (3,5): s.console(x,3,9,'north')
s.g = ETAGE; s.fenetre(4,6,8,'south',h=1,bac='lunar_lily'); s.fenetre(4,6,0,'north'); s.fenetre(0,6,2,'west'); s.fenetre(0,6,6,'west'); s.p(0,10,4,'val_ogive',facing='west'); s.vide(8,5,4,9,6,4); s.porte(8,5,4,'west'); s.verriere(11,9,7,'south')
s.fenetre(12,6,7,'south',volets=False); s.fenetre(15,6,4,'east',volets=False); s.fenetre(15,10,4,'east',volets=False); s.fenetre(12,10,1,'north',volets=False)
# escaliers de la tour : 1 → 5 → 9 → 13
s.g = BAS; s.escalier_L(10,2,'north','east',1); s.g = ETAGE; s.escalier_L(14,6,'south','west',5); s.escalier_L(10,2,'north','east',9)
# édicule qui couvre l'arrivée de l'escalier sur la terrasse
s.g = ETAGE
for x in range(9,15):
    for z in (1,2,3):
        if x in (9,14) or z in (1,3): s.boite(x,13,z,x,15,z,'val_appareil')
s.porte(14,13,2,'west'); s.g = TOIT
for x in range(8,16):
    s.marche(x,16,1,'val_tuile','south'); s.marche(x,16,3,'val_tuile','north'); s.p(x,16,2,'val_tuile'); s.p(x,17,2,'val_faitage',facing='south')
    if x not in (8,15): s.p(x,15,0,'val_tuile_escalier',facing='south',half='bottom',shape='straight'); s.p(x,15,4,'val_tuile_escalier',facing='north',half='bottom',shape='straight')
s.g = ETAGE; s.lampe(12,15,2) if 0 else None
# bibliothèque
s.g = BAS
for z in (2,3,6): s.meuble(1,1,z,'val_archives','east'); s.meuble(1,2,z,'val_archives','east')
for x in (5,6,7): s.meuble(x,1,1,'val_archives','south'); s.meuble(x,2,1,'val_archives','south')
s.p(4,1,4,'table_du_val',facing='south'); s.meuble(4,1,5,'val_tapis_ilun','south'); s.meuble(1,1,1,'val_buffet','south') ; s.p(1,2,1,'val_vase'); s.meuble(7,1,7,'fauteuil_des_memoires','west') if 0 else s.meuble(7,1,7,'val_chaise','west'); s.p(7,1,6,'val_buffet',facing='west'); s.p(7,2,6,'val_lampe_miel'); s.p(1,1,7,'val_tonneau'); s.lampe(2,3,5); s.lampe(6,3,4)
s.p(14,1,6,'val_caisse'); s.p(13,1,6,'val_caisse'); s.p(14,2,6,'val_vase'); s.lampe(12,3,4); s.meuble(12,1,4,'val_tapis_ilun','east')
# chambre et cuisine à l'étage
s.g = ETAGE; s.lit(1,5,4,'west'); s.meuble(1,5,3,'val_buffet','east'); s.p(1,6,3,'val_lampe_miel'); s.meuble(1,5,5,'val_archives','east'); s.meuble(3,5,4,'val_tapis_ilun','east'); s.meuble(6,5,1,'fourneau_auberge','south'); s.meuble(7,5,1,'billot_auberge','south'); s.meuble(5,5,1,'val_buffet','south'); s.etagere(6,7,1,'south','vaisselle') if 0 else s.etagere(7,7,1,'south','vaisselle'); s.tablee(6,5,6,'south',('north','west')); s.log(1,8,4,7,8,4,'x'); s.lampe(5,7,4); s.lampe(2,7,4)
# cabinet des cartes, puis salle des étoiles
s.meuble(10,5,3,'val_archives','east') if 0 else s.meuble(12,5,5,'val_table','south'); s.p(12,6,5,'val_service',facing='south'); s.lampe(12,7,4)
s.p(14,9,4,'val_tonneau'); s.meuble(12,9,5,'val_banc','south'); s.lampe(12,11,4,sel=True); s.meuble(12,9,4,'val_tapis_ilun','south'); s.meuble(11,9,4,'val_tapis_ilun','south'); s.meuble(13,9,4,'val_tapis_ilun','south')
# terrasse
s.p(12,13,6,'cadran_ilun',facing='north'); s.pnj(12,13,5,'val_astronome_ivoire',0,'travail',.4); s.p(10,13,6,'val_caisse'); s.p(10,14,6,'val_lampe_sel'); s.meuble(15,13,6,'val_banc','west'); s.p(9,13,7,'val_vase')
# jardin de lune
s.g = JARDIN; s.eau(2,-6,6,-4); s.p(4,1,-5,'val_nenuphar'); s.p(3,1,-4,'val_nenuphar'); s.p(6,1,-6,'val_nenuphar')
for x in range(3,10): s.p(x,0,-2,'val_pave')
for z in (-1,): s.p(3,0,z,'val_pave')
s.meuble(8,1,-5,'val_banc','west'); s.p(-1,1,-4,'val_dragon',facing='south',part=0); s.p(-1,2,-4,'val_dragon',facing='south',part=1); s.potence(1,11,'east'); s.p(4,1,9,'val_passage',facing='south')
s.fleurs([(1,-8,'moonbloom'),(3,-8,'selenite_rose'),(5,-8,'moonbloom'),(7,-8,'selenite_rose'),(0,-5,'starpetal'),(2,9,'moonbloom'),(6,9,'selenite_rose'),(7,9,'jade_fern'),(1,9,'jade_fern'),(10,8,'moonbloom'),(12,8,'selenite_rose'),(14,8,'moonbloom'),(16,3,'jade_fern'),(16,5,'moonbloom'),(-1,6,'jade_fern'),(-1,2,'starpetal')])
s.p(-1,1,0,'jade_fence'); s.p(16,1,0,'jade_fence'); s.p(16,1,1,'jade_fence'); s.cloture(-3,-9,17,-1,sauf=[(17,-2)]+[(x,-1) for x in range(0,16)]); s.portillon(17,-2,'east')
for x in range(10,20): s.p(x,0,-2,'selenian_path')
s.garnir(10,2,14,6,9,coffre='astronome')
# les murs encore nus
s.garnir(1,1,7,7,1,'salle'); s.garnir(10,2,14,6,1,'reserve'); s.garnir(1,1,7,7,5,'chambre'); s.garnir(10,2,14,6,5,'salle'); s.garnir(10,2,14,6,9,'chambre')
BAT = s.fini(); PARCELLE = (-4,-10,18,12); DEPART = (4,1,13); CENTRE = (8,3); RECUL = 44
rue = rue([(4,9)], PARCELLE)
DEDANS = [(0,0,0,8,16,8),(9,0,1,15,12,7)]; OUVERT = []; BAIES = []; ENCLOS = {'jardin': (0,1,-2)}
PIECES = {'bibliothèque': (4,1,6), 'pied de la tour': (12,1,5), 'chambre': (3,5,5), 'cabinet des cartes': (12,5,4), 'salle des étoiles': (11,9,5), }
BUTS = {'terrasse': (10,13,5), 'porte': (4,1,8), 'mare': (4,1,-2)}
