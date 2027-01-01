"""Maison de soin du soigneur des frondes : trois ailes basses autour d'un patio et de son bassin lumineux."""
from val.style import *
TITRE, SOUS, METIER = 'Maison de soin', 'Le soigneur des frondes', 'soigneur'
FICHE = fiche("Une soigneuse des frondes. Elle trempe les frondes, qui se mettent à luire, et les pose sur les blessures. Trois lits attendent les malades ; le sien est dans l’aile du fond.",
  "le bassin aux frondes lumineuses, au milieu du patio.", "un éclaireur vient de repartir ; son lit est encore défait.",
  "l’éclaireuse du gué a été frappée par la Légion : une phrase pourra dire que ses compagnes sont soignées ici. À écrire seulement quand la maison existera dans le monde.")
s = Maison(127); bas = lambda *a: 'val_appareil' if a[1] == 1 else 'val_pierre'
P = [(0,0),(16,0),(5,5),(11,5),(0,13),(5,13),(11,13),(16,13)]
s.g = BAS
s.murs(0,0,16,5,1,3,bas,'coins','val_boiserie'); s.murs(0,5,5,13,1,3,bas,'coins','val_boiserie',vider=False); s.murs(11,5,16,13,1,3,bas,'coins','val_boiserie',vider=False)
s.vide(1,1,1,15,3,4); s.vide(1,1,6,4,3,12); s.vide(12,1,6,15,3,12); s.boite(1,0,1,15,0,4,'val_boiserie'); s.boite(1,0,5,4,0,12,'val_boiserie'); s.boite(12,0,5,15,0,12,'val_boiserie')
s.vide(1,1,5,4,3,5); s.vide(12,1,5,15,3,5)                                               # les trois ailes communiquent
for x in range(1,5): s.colonnes.pop((x,5),None); s.colonnes.pop((x+11,5),None)
s.g = ETAGE; s.log(1,4,5,4,4,5,'x'); s.log(12,4,5,15,4,5,'x')
s.toit(prisme(-1,-1,17,5,4,[1,1],axe='x',mat='val_appareil',rive='val_tuile') , prisme(-1,2,5,14,4,[1,1],axe='z',mat='val_appareil',rive='val_tuile',bouts=(False,True)), prisme(11,2,17,14,4,[1,1],axe='z',mat='val_appareil',rive='val_tuile',bouts=(False,True)))
# patio : galerie de colonnes et bassin
s.g = BAS; s.boite(6,0,6,10,0,13,'val_pave')
s.eau(7,8,9,11,1); s.pose((7,-1,8,'lumen_frond[age=3]'),(9,-1,9,'lumen_frond[age=3]'),(8,-1,11,'lumen_frond[age=2]'),(7,-1,10,'lumen_frond[age=3]')); s.p(8,0,9,'moon_lily') if 0 else s.p(8,1,9,'air')
s.vide(8,1,9)
for x in (6,10): s.boite(x,1,13,x,3,13,'val_fut'); s.p(x,1,13,'val_socle'); s.p(x,3,13,'val_chapiteau')
s.g = ETAGE; s.boite(6,4,13,10,4,13,'val_liseret_jade'); s.p(8,4,13,'val_claveau'); s.p(8,5,13,'val_fleuron'); s.lampe(7,3,13); s.lampe(9,3,13)
s.surface = {q: v for q, v in s.surface.items() if q not in ((5,13),(11,13))}
s.g = BAS; s.porte(8,1,5,'north') ; s.p(8,3,5,'val_ogive',facing='south')
for x in (7,9): s.fenetre(x,2,5,'south',volets=False)
s.porte(5,1,8,'west'); s.p(5,3,8,'val_ogive',facing='east'); s.porte(11,1,8,'east'); s.p(11,3,8,'val_ogive',facing='west')
for z in (10,12): s.p(5,2,z,'val_ogive',facing='east'); s.p(11,2,z,'val_ogive',facing='west')
for x in (2,13): s.fenetre(x,2,13,'south',h=1,bac='jade_bell')
for z in (7,10): s.fenetre(0,2,z,'west',volets=z==7); s.fenetre(16,2,z,'east',volets=z==7)
for x in (3,13): s.fenetre(x,2,0,'north')
s.entree(8,1,0,'north'); s.p(14,2,13,'val_ogive',facing='south'); s.p(3,2,13,'val_ogive',facing='south')
# aile ouest : trois lits de malades
for z in (6,9,12):
    s.lit(1,1,z,'west')
    if z < 12: s.meuble(1,1,z+1,'val_buffet','east'); s.p(1,2,z+1,'val_lampe_miel' if z == 9 else 'val_vase')
for z in (7,8,10,11): s.meuble(3,1,z,'val_tapis_jardin','south')
s.etoffe(2,3,8,'ecru','south',2) if 0 else None; s.lampe(3,3,7); s.lampe(3,3,11)
s.log(1,3,8,2,3,8,'x'); s.log(1,3,11,2,3,11,'x'); s.etoffe(2,2,8,'ecru','south',2) if 0 else None
# aile est : l'atelier des frondes
s.p(13,1,8,'vasque_frondes',facing='west'); s.pnj(12,1,9,'air') if 0 else None; s.pnj(12,1,8,'val_soigneur_turquoise',-90,'travail',.6)
for z,g in ((6,'bocaux'),(7,'pots'),(9,'bocaux'),(11,'pots')): s.etagere(15,2,z,'west',g)
s.meuble(15,1,6,'val_buffet','west'); s.meuble(15,1,7,'val_buffet','west'); s.pose((15,1,9,'val_tonneau'),(15,1,11,'val_tonneau'),(15,1,12,'val_caisse'),(12,1,12,'bloc_frondes_sechees'),(12,2,12,'bloc_frondes_sechees')); s.meuble(13,1,11,'val_table','south'); s.p(13,2,11,'val_vase'); s.lampe(13,3,7); s.lampe(14,3,10)
# aile du fond : salle commune, cuisine, chambre
s.lit(1,1,2,'west'); s.meuble(1,1,1,'val_buffet','east'); s.p(1,2,1,'val_lampe_miel'); s.meuble(1,1,3,'val_archives','east'); s.meuble(3,1,2,'val_tapis_ilun','east'); s.p(4,1,1,'val_caisse') if 0 else None
s.boite(5,1,1,5,3,2,'val_boiserie'); s.vide(5,1,3,5,3,4); s.p(5,3,3,'val_boiserie'); s.p(5,3,4,'val_boiserie')
s.tablee(8,1,2,'south',('west','east')) if 0 else s.tablee(10,1,2,'south',('west','east','south')); s.meuble(13,1,1,'fourneau_auberge','south') if 0 else s.meuble(14,1,1,'fourneau_auberge','south'); s.meuble(15,1,1,'billot_auberge','west'); s.meuble(15,1,2,'val_buffet','west'); s.etagere(15,3,2,'west','vaisselle'); s.meuble(6,1,1,'val_archives','south'); s.meuble(6,1,2,'val_banc','east') if 0 else None
s.p(12,1,1,'val_tonneau'); s.lampe(3,3,3); s.lampe(8,3,3); s.lampe(13,3,3); s.meuble(8,1,4,'val_tapis_ilun','south')
s.g = ETAGE
for z in (7,11): s.log(1,4,z,4,4,z,'x')
for z in (7,10): s.log(12,4,z,15,4,z,'x')
for x in (3,8,13): s.log(x,4,1,x,4,4,'z')
# jardin de simples
s.g = JARDIN; fl = ['jade_bell','selenite_rose','jade_fern','moonbloom']
for i,x0 in enumerate((0,3,10,13)):
    for x in (x0,x0+1):
        for z in range(-6,-2): s.p(x,0,z,'selenian_grass_block'); s.p(x,1,z,fl[i])
for x in range(-1,17): s.p(x,0,-1,'selenian_path') if 4 < x < 12 else None
for z in range(-7,0): s.p(7,0,z,'selenian_path'); s.p(8,0,z,'selenian_path')
s.meuble(6,1,-4,'val_banc','east'); s.p(-1,1,0,'jade_fence'); s.p(17,1,0,'jade_fence'); s.cloture(-2,-8,18,-1,sauf=[(18,-2),(8,-1)]+[(x,-1) for x in range(0,17)]); s.portillon(18,-2,'east'); s.potence(5,15,'east') if 0 else s.potence(11,15,'west')
s.fleurs([(1,14,'jade_fern'),(4,14,'starpetal'),(12,14,'jade_fern'),(15,14,'dawn_tulip'),(-1,8,'jade_fern'),(17,8,'jade_fern'),(17,12,'starpetal')])
s.meuble(6,1,7,'val_banc','east') ; s.p(10,1,7,'val_vase')
s.garnir(1,5,4,12,1,coffre='soigneur')
# les murs encore nus
s.garnir(1,1,4,4,1,'chambre'); s.garnir(6,1,15,4,1,'cuisine'); s.garnir(1,5,4,12,1,'atelier',.8); s.garnir(12,5,15,12,1,'atelier')
BAT = s.fini(); PARCELLE = (-3,-9,19,16); DEPART = (8,1,17); CENTRE = (8,4); RECUL = 38
rue = rue([(8,14)], PARCELLE)
DEDANS = [(0,0,0,16,9,5),(0,0,5,5,9,13),(11,0,5,16,9,13)]; OUVERT = []; TERRASSES = [(5,0,5,11,4,13)]; BAIES = []; ENCLOS = {'jardin': (7,1,-4)}
PIECES = {'salle commune': (8,1,3), 'lits': (3,1,9), 'atelier des frondes': (13,1,9), 'chambre': (3,1,3), 'patio': (6,1,9) if 0 else (8,1,7)}
BUTS = {'jardin': (7,1,-4), 'porte du jardin': (8,1,0)}
