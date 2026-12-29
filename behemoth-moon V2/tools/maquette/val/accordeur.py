"""Maison de l'accordeur de pierre : pavillon carré, lanterne de toit, et les orgues de pierre du jardin."""
from val.style import *
TITRE, SOUS, METIER = 'Maison de l’accordeur', 'L’accordeur de pierre', 'accordeur'
FICHE = fiche("Un accordeur de pierre. Il écoute la pierre lunaire avant qu’on la taille, fait chanter le carillon d’écho et règle les orgues du jardin, une colonne à la fois.",
  "les orgues de pierre, rangées de la plus petite à la plus grande.", "il a fendu la septième colonne en l’accordant ; les éclats sont encore au pied.")
s = Maison(113); bas = lambda *a: 'val_pierre' if a[1] > 1 else 'lunar_stone_bricks'
s.corps(0,0,10,10,1,bas=bas,pot=[(0,0),(10,0),(0,10),(10,10)],h=4,sol='val_boiserie')
for x,z in ((3,0),(7,0),(3,10),(7,10),(0,3),(0,7),(10,3),(10,7)): s.boite(x,1,z,x,4,z,'val_appareil')
s.g = ETAGE; s.plancher(0,0,10,10,5); s.ceinture(0,0,10,10,5); s.vide(4,5,4,6,5,6)                              # œil au milieu du plafond
s.murs(0,0,10,10,6,6,'val_pierre',[(0,0),(10,0),(0,10),(10,10)])
s.toit(prisme(-1,-1,11,11,6,[1,1,1],'croupe',mat='val_tuile',faite=False))
# lanterne : on ouvre le haut du toit et on pose un petit clocher carré
s.g = TOIT
for x in range(3,8):
    for z in range(3,8):
        for y in range(6,20): s.b.pop((x,y,z),None)
s.g = ETAGE
for x in range(3,8):
    for z in range(3,8):
        if x in (3,7) or z in (3,7):
            s.p(x,9,z,'val_brique'); s.p(x,10,z,'val_liseret_jade'); c = x in (3,7) and z in (3,7)
            for y in (11,12): s.p(x,y,z,'val_brique') if c else s.p(x,y,z,'val_ogive',facing='west' if x == 3 else 'east' if x == 7 else 'north' if z == 3 else 'south')
s.toit(prisme(2,2,8,8,12,[1,2],'croupe',mat='val_tuile',faite=False),murs=False); s.p(5,16,5,'val_fleuron')
for x in range(3,8):
    for z in range(3,8):
        if x in (3,7) or z in (3,7): s.surface.pop((x,z),None); s.p(x,8,z,'val_brique',force=False)
s.surface = {q: v for q, v in s.surface.items() if not (2 <= q[0] <= 8 and 2 <= q[1] <= 8)}
# ouvertures
s.g = BAS; s.entree(5,1,10,'south'); s.p(4,1,10,'val_brique'); s.p(6,1,10,'val_brique'); s.fenetre(4,2,10,'south',h=2,volets=False); s.fenetre(6,2,10,'south',h=2,volets=False); s.entree(5,1,0,'north'); s.fenetre(10,2,5,'east',h=2); s.fenetre(0,2,5,'west',h=2); s.fenetre(1,2,10,'south',volets=False,bac='jade_bell'); s.fenetre(9,2,10,'south',volets=False,bac='moonbloom')
for x in (4,5,6): s.marche(x,4,11,'val_appareil','north')
for x in (4,6): s.console(x,3,11,'north')
# salle ronde : tout tourne autour du carillon
s.p(5,1,4,'carillon_echo',facing='south'); s.pnj(5,1,5,'val_accordeur_ivoire',180,'travail',.6)
for x in (4,5,6):
    for z in (5,6): s.meuble(x,1,z,'val_tapis_ilun','south') if (x,z) != (5,5) else None
for x,z,f in ((3,5,'east'),(7,5,'west')): s.meuble(x,1,z,'val_banc',f)
s.foyer(0,1,'east') if 0 else None
s.escalier(9,1,7,'north',n=5); s.p(9,1,4,'val_tonneau'); s.p(9,1,5,'val_caisse') if 0 else None
s.lit(1,1,2,'north') if 0 else None
s.meuble(1,1,1,'fourneau_auberge','south'); s.meuble(2,1,1,'billot_auberge','south'); s.meuble(3,1,1,'val_buffet','south'); s.etagere(3,3,1,'south','vaisselle'); s.etagere(2,3,1,'south','bocaux'); s.tablee(2,1,4,'south',('north','south'))
s.meuble(1,1,8,'val_archives','east'); s.meuble(1,1,9,'val_archives','east') if 0 else None; s.meuble(2,1,9,'val_archives','north'); s.meuble(3,1,9,'val_buffet','north'); s.p(3,2,9,'val_vase'); s.p(7,1,9,'chiseled_lunar_stone'); s.p(8,1,9,'polished_lunar_stone'); s.p(8,2,9,'val_lampe_miel'); s.p(7,1,1,'lunar_stone'); s.p(7,2,1,'chiseled_lunar_stone'); s.p(8,1,1,'val_caisse')
s.lampe(2,4,6); s.lampe(8,4,2); s.lampe(2,4,2); s.lampe(7,4,8)
# combles : une galerie en carré autour de l'œil
s.g = ETAGE
for x in (3,7):
    for z in range(3,8): s.p(x,6,z,'jade_fence')
for z in (3,7):
    for x in range(3,8): s.p(x,6,z,'jade_fence')
s.log(3,12,5,7,12,5,'x') if 0 else None; s.boite(5,10,5,5,14,5,'jade_fence'); s.p(5,9,5,'val_lampe_sel_haute')
s.lit(1,6,3,'north'); s.meuble(1,6,5,'val_buffet','east'); s.meuble(5,6,8,'val_archives','north') if 0 else s.p(5,6,9,'val_caisse'); s.p(2,6,9,'val_tonneau') if 0 else None; s.p(6,6,9,'val_tonneau'); s.lampe(2,8,8) if 0 else s.p(1,6,8,'val_lampe_miel'); s.p(8,6,1,'val_lampe_miel')
# les orgues de pierre
s.g = JARDIN
for i,h in enumerate((1,2,2,3,4,5,4,7)):
    x = -2+i*2; m = 'lunar_stone' if i%2 else 'polished_lunar_stone'
    s.boite(x,1,-6,x,h,-6,m if i != 6 else 'cracked_lunar_stone_bricks'); s.p(x,0,-6,'chiseled_lunar_stone')
    if i in (1,4,7): s.p(x,h+1,-6,'val_lampe_sel')
s.p(11,1,-6,'cobbled_lunar_stone'); s.p(9,1,-5,'cobbled_lunar_stone')
for x in range(-3,14): s.p(x,0,-4,'val_pave' if x%3 else 'cobbled_lunar_stone')
for z in (-3,-2,-1): s.p(5,0,z,'val_pave')
s.meuble(5,1,-3,'val_banc','north') if 0 else s.meuble(8,1,-3,'val_banc','north'); s.meuble(2,1,-3,'val_banc','north')
s.p(-1,1,0,'jade_fence'); s.p(11,1,0,'jade_fence'); s.cloture(-5,-8,15,-1,sauf=[(15,-4)]+[(x,-1) for x in range(0,11)]); s.portillon(15,-4,'east'); s.potence(8,13,'west'); s.p(5,1,11,'val_passage',facing='south')
s.fleurs([(3,11,'jade_fern'),(7,11,'jade_fern'),(2,11,'starpetal'),(0,11,'dawn_tulip'),(11,9,'jade_bell'),(11,7,'jade_fern'),(11,2,'moonbloom'),(-1,7,'jade_fern'),(-1,3,'lunar_lily'),(-3,-7,'starpetal'),(5,-7,'jade_bell'),(13,-7,'jade_fern')])
s.garnir(1,1,9,9,1,coffre='accordeur')
# les murs encore nus
s.garnir(1,1,9,9,1,'salle'); s.garnir(1,1,9,9,6,'chambre',.5,haut=2)
BAT = s.fini(); PARCELLE = (-6,-9,16,14); DEPART = (5,1,15); CENTRE = (5,3); RECUL = 40
rue = rue([(5,12)], PARCELLE)
DEDANS = [(0,0,0,10,20,10)]; OUVERT = []; BAIES = []; ENCLOS = {'jardin des orgues': (6,1,-4)}
PIECES = {'salle du carillon': (6,1,7) if 0 else (4,1,7), 'cuisine': (3,1,3), 'galerie du haut': (2,6,6), 'coin nuit': (2,6,3)}
BUTS = {'porte': (5,1,10), 'orgues': (6,1,-4), 'porte du jardin': (5,1,0)}
