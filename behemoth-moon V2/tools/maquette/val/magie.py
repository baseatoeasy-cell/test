"""Atelier de magie : une salle du cercle ouverte sur sa bibliothèque, et la tour où l'on prépare et où l'on dort."""
from val.style import *
TITRE, SOUS, METIER = 'Atelier de magie', 'Une magicienne du Val, sans métier d’échange', None
FICHE = fiche("Une magicienne qui étudie la sélénite. Elle ne vend rien ; elle répare des sceaux, note ce que font les lunes, et laisse sa porte ouverte aux curieux.",
  "le grand cristal suspendu au-dessus du cercle, visible de la rue par la verrière.", "elle a laissé un livre ouvert à l’étage ; les fleurs du jardin de nuit viennent de s’ouvrir.",
  "aucun nom ni évènement de l’histoire ici. Une phrase sur les lunes pourra venir plus tard, à te montrer avant.")
s = Maison(251)
bas = lambda *a: 'val_appareil' if a[1] < 2 else s.R.choices(['val_pierre','val_brique'],[5,1])[0]
s.corps(0,0,10,8,2,bas=bas,pot=[(0,0),(0,8),(10,8),(10,0)])
s.corps(10,1,16,7,3,bas=bas,haut=lambda *a: 'val_appareil' if a[1] < 9 else 'val_brique',pot=[(10,1),(16,1),(10,7),(16,7)])
CO = s.colonnes; s.colonnes = {q: v for q, v in CO.items() if q[0] >= 10 and 1 <= q[1] <= 7}
s.toit(prisme(9,0,17,8,11,[1,2,2,3],'croupe',mat='val_ecaille',faite=False)); s.p(13,max(y for (x,y,z) in s.b if (x,z) == (13,4))+1,4,'val_fleuron')
s.colonnes = {q: v for q, v in CO.items() if q[0] < 10 or q[1] in (0,8)}
s.toit(prisme(-1,-1,11,9,7,[1,1,1,2],axe='x',mat='val_ecaille',rive='val_appareil',bouts=(True,False)),sauf=((10,0,1,16,40,7),(9,0,0,17,40,8)) if 0 else ((10,0,1,16,40,7),))
# ouvertures
s.g = BAS; s.entree(2,1,8,'south'); s.verriere(4,1,8,'south') if 0 else None; s.fenetre(0,2,4,'west'); s.fenetre(3,2,0,'north',volets=False); s.fenetre(7,2,0,'north',volets=False); s.fenetre(16,2,4,'east',volets=False); s.fenetre(13,2,7,'south',volets=False); s.entree(9,1,0,'north',haut=False) if 0 else None
s.verriere(5,1,8,'south')
for x in (1,2,3): s.marche(x,4,9,'val_ecaille','north')
for x in (1,3): s.console(x,3,9,'north')
s.g = ETAGE; s.fenetre(2,6,8,'south',bac='moonbloom'); s.fenetre(6,6,8,'south',volets=False); s.fenetre(8,6,8,'south',volets=False); s.fenetre(0,6,3,'west'); s.fenetre(0,6,6,'west'); s.fenetre(5,6,0,'north'); s.fenetre(16,6,4,'east'); s.fenetre(13,6,7,'south',bac='jade_bell'); s.fenetre(13,6,1,'north',volets=False)
for f,x,z in (('south',13,7),('east',16,4),('north',13,1)): s.fenetre(x,10,z,f)
s.p(0,10,4,'val_ogive',facing='west')
# salle du cercle, ouverte jusqu'au toit
s.g = BAS; CX,CZ = 6,4
for x in range(CX-3,CX+4):
    for z in range(CZ-3,CZ+4):
        r = math.hypot(x-CX,z-CZ)
        if r <= 3.2: s.p(x,0,z,'val_rosace' if r == 0 else 'polished_selenite' if 1 < r < 1.6 else 'val_liseret_jade' if r > 2.2 else 'val_pave')
for x,z in ((CX-3,CZ-3),(CX+3,CZ-3),(CX+3,CZ+3)): s.p(x,1,z,'val_socle'); s.p(x,2,z,'lumen_crystal')
s.g = ETAGE; s.vide(5,4,3,7,4,5)
for x in (4,5,6,7,8): s.p(x,5,2,'val_balustre',facing='north'); s.p(x,5,6,'val_balustre',facing='south')
for z in (3,4,5): s.p(4,5,z,'val_balustre',facing='west'); s.p(8,5,z,'val_balustre',facing='east')
s.log(1,9,4,9,9,4,'x'); s.boite(6,8,4,6,8,4,'jade_fence'); s.p(6,7,4,'selenite'); s.p(6,6,4,'selenite'); s.p(6,5,4,'jade_spike',thickness='tip',vertical_direction='down',waterlogged='false')
s.lampe(2,8,4); s.lampe(8,8,4)
# passages vers la tour
s.g = BAS; s.vide(10,1,4,10,2,4); s.porte(10,1,4,'east'); s.g = ETAGE; s.vide(10,5,4,10,6,4); s.porte(10,5,4,'east')
s.g = BAS; s.escalier_L(11,2,'north','east',1); s.g = ETAGE; s.escalier_L(15,6,'south','west',5)
# rez-de-chaussée
s.g = BAS; s.lampe(2,3,3); s.lampe(8,3,2) ; s.meuble(1,1,1,'val_archives','south'); s.meuble(2,1,1,'val_archives','south'); s.meuble(1,2,1,'val_archives','south'); s.meuble(1,1,5,'val_banc','east'); s.meuble(1,1,3,'val_buffet','east'); s.p(1,2,3,'val_vase')
s.pnj(4,1,4,'val_astronome_jade_apparat',-90)
# tour, bas : cuisine et réserve d'ingrédients
s.meuble(15,1,6,'fourneau_auberge','west'); s.meuble(15,1,5,'billot_auberge','west'); s.tablee(13,1,5,'south',('west',)); s.lampe(13,3,4); s.p(12,1,6,'val_tonneau')
# étage : bibliothèque tout autour du vide
s.g = ETAGE
for x in (2,3,7,8): s.meuble(x,5,1,'val_archives','south'); s.meuble(x,6,1,'val_archives','south')
for z in (1,2): s.meuble(1,5,z,'val_archives','east'); s.meuble(1,6,z,'val_archives','east')
s.meuble(1,5,5,'fauteuil_des_memoires','east'); s.meuble(2,5,4,'val_tapis_jardin','south'); s.meuble(2,5,5,'val_tapis_jardin','south'); s.meuble(2,5,6,'val_table','north'); s.p(2,6,6,'firefly_jar',hanging=False)
# tour, milieu : la table des mélanges
s.meuble(13,5,4,'val_table','south'); s.p(13,6,4,'glass_jar',hanging=False); s.meuble(12,5,4,'val_table','south') if 0 else None; s.meuble(15,5,2,'val_buffet','west') if 0 else None; s.lampe(13,7,3); s.p(12,5,6,'val_tonneau') if 0 else None
s.etagere(14,7,2,'south','bocaux'); s.etagere(15,7,3,'west','pots')
# tour, haut : la chambre
s.lit(15,9,3,'north'); s.meuble(15,9,5,'val_buffet','west'); s.p(15,10,5,'val_lampe_miel'); s.meuble(13,9,3,'val_tapis_ilun','south'); s.meuble(13,9,4,'val_tapis_ilun','south'); s.log(11,12,4,15,12,4,'x'); s.lampe(13,11,4); s.meuble(12,9,2,'val_archives','south')
# jardin de nuit : cristaux dressés et fleurs de lune
s.g = JARDIN
for x,z,h in ((3,-4,2),(8,-4,2),(5,-6,3)):
    s.p(x,0,z,'val_pave'); s.boite(x,1,z,x,h,z,'selenite_pillar[axis=y]'); s.p(x,h+1,z,'lumen_crystal')
s.semis(1,-7,2,-3,lambda x,z: s.R.choice(['moonbloom','night_orchid','star_anemone']),'selenian_grass_block'); s.semis(9,-7,10,-3,lambda x,z: s.R.choice(['moonbloom','selenite_rose','starlace']),'selenian_grass_block')
s.meuble(5,1,-1,'val_banc','north'); s.fleurs([(4,-3,'moonbloom'),(6,-3,'starlace'),(3,-6,'selenite_rose'),(7,-6,'moonbloom'),(0,9,'jade_fern'),(9,9,'moonbloom'),(-1,6,'jade_fern'),(17,3,'starlace'),(17,5,'jade_fern'),(12,8,'moonbloom'),(14,8,'jade_fern')])
s.potence(0,11,'east'); s.p(9,1,10,'val_vase') if 0 else None; s.meuble(9,1,10,'val_banc','south')
s.garnir(1,1,9,7,5,coffre='magie'); s.garnir(11,2,15,6,5,coffre='magie')
s.garnir(1,1,9,7,1,'atelier',.5); s.garnir(11,2,15,6,1,'cuisine'); s.garnir(1,1,9,7,5,'salle',.5); s.garnir(11,2,15,6,5,'atelier'); s.garnir(11,2,15,6,9,'chambre')
BAT = s.fini(); PARCELLE = (-3,-9,19,12); DEPART = (2,1,14); CENTRE = (8,3); RECUL = 40
rue = rue([(2,10)], PARCELLE)
DEDANS = [(0,0,0,10,14,8),(10,0,1,16,20,7)]; OUVERT = []; BAIES = []
PIECES = {'salle du cercle': (3,1,6), 'réserve': (13,1,3), 'bibliothèque': (3,5,4), 'mélanges': (13,5,5), 'chambre': (12,9,5)}; BUTS = {'porte': (2,1,8)}
