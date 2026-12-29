"""Forge de sélénite : la halle ouverte autour de sa grande cheminée, la maison derrière."""
from val.style import *
TITRE, SOUS, METIER = 'Forge de sélénite', 'Le forgeron de sélénite', 'forgeron'
FICHE = fiche("Un forgeron de sélénite. La halle donne sur la rue pour que la chaleur sorte ; il trempe au bassin derrière et dort au-dessus de la réserve de charbon lunaire.",
  "la grande cheminée carrée au milieu du toit, qu’on voit de tout le village.", "il a posé une lame à refroidir et versé un seau dans la cour.")
s = Maison(53)
prof = lambda *a: s.R.choices(['deep_lunar_stone_bricks','cobbled_deep_lunar_stone','polished_deep_lunar_stone'],[6,2 if a[1] < 2 else .6,.6])[0]
# ---- halle : x 0..10, z 0..9
s.g = BAS; s.murs(0,0,10,9,1,4,prof,[(0,0),(10,0),(0,9),(10,9)],'val_pave'); s.vide(1,1,9,9,4,9); s.log(5,1,9,5,4,9); s.log(0,4,9,10,4,9,'x'); s.boite(1,0,9,9,0,9,'val_pave'); s.vide(0,1,5,0,3,7); s.log(0,1,8,0,4,8); s.log(0,1,4,0,4,4); s.boite(0,0,5,0,0,7,'val_pave')
for x,m in ((1,'west'),(4,'east'),(6,'west'),(9,'east')): s.console(x,3,9,m)
# ---- maison : x 11..18, z -3..5, deux niveaux
s.corps(11,-3,18,5,2,bas=prof,pot=[(11,-3),(18,-3),(18,5),(11,5)],pot2=[(11,-3),(18,-3),(18,5),(11,5),(18,1)])
s.toit(prisme(-1,-1,10,10,4,[1,1,1,1],'croupe',mat='val_tuile',faite=True) if 0 else prisme(-1,-1,11,10,4,[1,1,1],'croupe'), prisme(10,-4,19,6,7,[1,1,2],axe='x',rive='val_appareil'))
# ---- le foyer et sa cheminée, au milieu de la halle
s.g = BAS; s.vide(3,1,1,7,3,4)
for x in (3,7):
    for z in (1,4): s.boite(x,1,z,x,3,z,'val_appareil')
s.boite(3,1,1,7,3,1,'val_appareil'); s.boite(4,1,2,6,1,3,'polished_deep_lunar_stone')
s.p(4,2,2,'feu_val',facing='south',lit=True); s.p(5,2,2,'feu_val',facing='south',lit=True); s.p(6,2,2,'feu_val',facing='south',lit=True); s.pose((4,2,3,'lunar_coal_block'),(6,2,3,'lunar_coal_block'))
def tuyau(x,y,z): return 'val_appareil' if x in (3,7) or z in (1,4) else 'air'
s.g = ETAGE
for y in range(4,9):
    for x in range(3,8):
        for z in range(1,5):
            if x in (3,7) or z in (1,4): s.p(x,y,z,'val_appareil')
            else: s.vide(x,y,z)
            s.perce.add((x,y,z))
for x in range(3,8): s.marche(x,9,1,'val_appareil','south'); s.marche(x,9,4,'val_appareil','north'); s.perce |= {(x,9,1),(x,9,4)}
for y in range(7,14):
    for x in range(4,7):
        for z in (2,3): s.p(x,y,z,'val_appareil'); s.perce.add((x,y,z))
for z in (2,3): s.marche(3,9,z,'val_appareil','east'); s.marche(7,9,z,'val_appareil','west'); s.perce |= {(3,9,z),(7,9,z)}
for x in range(4,7):
    for z in (2,3): s.p(x,14,z,'feu_val' if x != 5 else 'val_appareil',**(dict(facing='north',lit=True) if x != 5 else {})); s.perce.add((x,14,z))
for x in (4,5,6): s.volet(x,14,1,'north'); s.volet(x,14,4,'south'); s.perce |= {(x,14,1),(x,14,4)}
for z in (2,3): s.volet(3,14,z,'west'); s.volet(7,14,z,'east'); s.perce |= {(3,14,z),(7,14,z)}
s.vide(4,4,2,6,6,3)
# ---- ouvertures
s.g = BAS; s.entree(14,1,5,'south'); s.fenetre(16,2,5,'south'); s.fenetre(18,2,1,'east'); s.entree(16,1,-3,'north')
s.vide(10,1,2,11,2,2); s.porte(10,1,2,'west'); s.fenetre(4,3,0,'north',volets=False) if 0 else None
s.entree(2,1,0,'north',haut=False)
for x in (13,14,15): s.marche(x,4,6,'val_tuile','north')
for x in (13,15): s.console(x,3,6,'north')
s.g = ETAGE; s.fenetre(14,6,5,'south',bac=None); s.fenetre(16,6,5,'south'); s.fenetre(18,6,-1,'east'); s.fenetre(18,6,3,'east'); s.fenetre(14,6,-3,'north'); s.p(18,10,1,'val_ogive',facing='east')
# ---- halle meublée
s.g = BAS; s.p(5,1,6,'enclume_selenite',facing='east',usure=0); s.pnj(5,1,7,'val_forgeron_turquoise',180,'travail',.5)
s.pose((9,1,1,'val_caisse'),(9,1,2,'air'),(8,1,1,'lunar_coal_block'),(9,2,1,'lunar_coal_block'),(1,1,1,'val_tonneau'),(9,1,7,'val_tonneau'),(9,1,6,'lunar_silver_block')); s.vide(9,1,2)
s.p(1,1,4,'presse_trempe',facing='east'); s.p(1,1,3,'val_caisse'); s.meuble(8,1,4,'val_buffet','south') if 0 else None
s.etagere(1,2,1,'east','bocaux') if 0 else None; s.lampe(2,3,7); s.lampe(8,3,7); s.lampe(2,3,2); s.lampe(8,3,3)
s.log(1,4,7,9,4,7,'x'); s.log(1,4,2,2,4,2,'x'); s.log(8,4,3,9,4,3,'x')
# ---- maison meublée
s.escalier(16,1,-2,'west') if 0 else s.escalier(17,1,3,'north'); s.p(17,1,1,'val_tonneau') if 0 else None
s.tablee(14,1,2,'south',('west','east','south')); s.foyer(11,-1,'east',mat='val_brique'); s.boite(10,-1,-2,10,3,0,prof); s.cheminee(10,-1,4,14,mat='val_brique'); s.g = BAS; s.meuble(12,1,4,'val_buffet','east'); s.p(12,2,4,'val_vase'); s.meuble(13,1,-2,'fourneau_auberge','south'); s.meuble(14,1,-2,'billot_auberge','south'); s.etagere(14,3,-2,'south','vaisselle'); s.etagere(13,3,-2,'south','bocaux') if 0 else None
s.meuble(14,1,0,'val_tapis_ilun','east'); s.meuble(15,1,0,'val_tapis_ilun','east'); s.lampe(14,3,1); s.lampe(16,3,3)
s.g = ETAGE; s.lit(12,5,3,'west'); s.meuble(12,5,2,'val_buffet','east'); s.p(12,6,2,'val_lampe_miel'); s.meuble(12,5,-2,'val_archives','south'); s.meuble(13,5,-2,'val_archives','south'); s.p(12,5,0,'val_caisse'); s.p(12,6,0,'bloc_mousse_douce'); s.meuble(14,5,2,'val_tapis_jardin','east'); s.meuble(14,5,1,'val_tapis_jardin','east'); s.p(15,5,4,'val_tonneau')
s.log(12,8,1,17,8,1,'x'); s.lampe(14,7,1)
# ---- cour
s.g = JARDIN; s.bassin(3,-6,7,-4); s.pose((1,1,-2,'lunar_coal_block'),(0,1,-2,'lunar_coal_block'),(0,2,-2,'lunar_coal_block'),(0,1,-3,'lunar_coal_block'),(8,1,-4,'val_tonneau'),(8,1,-5,'val_caisse'))
for x in range(2,17): s.p(x,0,-2 if x < 11 else -5,'val_pave' if x%4 else 'cobbled_lunar_stone')
for z in (-3,-4): s.p(9,0,z,'val_pave'); s.p(10,0,z,'val_pave'); s.p(2,0,z,'val_pave')
s.p(16,0,-4,'val_pave'); s.p(2,0,-1,'val_pave')
s.p(-1,1,0,'jade_fence'); s.cloture(-2,-8,20,-1,sauf=[(20,-5)]+[(x,-1) for x in range(0,19)]); s.portillon(20,-5,'east')
s.meuble(-1,1,6,'val_banc','west'); s.potence(12,8,'west'); s.p(14,1,6,'val_passage',facing='south'); s.fleurs([(16,6,'jade_fern'),(12,6,'dawn_tulip'),(17,6,'selenite_rose'),(19,2,'jade_fern'),(19,3,'dawn_tulip'),(-1,2,'jade_fern'),(11,6,'jade_fern')]); s.p(5,1,10,'val_tonneau'); s.p(0,1,10,'lunar_coal_block')
s.garnir(12,-2,17,4,5,coffre='forgeron')
# les murs encore nus
s.garnir(12,-2,17,4,1,'cuisine'); s.garnir(12,-2,17,4,5,'chambre'); s.garnir(1,1,9,8,1,'reserve',.5)
BAT = s.fini(); PARCELLE = (-3,-9,21,10); DEPART = (14,1,11); CENTRE = (9,2); RECUL = 38
rue = rue([(14,7),(3,10),(7,10)], PARCELLE)
DEDANS = [(11,0,-3,18,14,5)]; OUVERT = [(0,0,0,10,6,9)]; BAIES = []; ENCLOS = {'cour': (5,1,-2)}
PIECES = {'salle': (14,1,0), 'chambre': (14,5,3), 'halle': (5,1,7)}
BUTS = {'porte': (14,1,5), 'cour': (5,1,-2), 'bassin': (2,1,-4)}
