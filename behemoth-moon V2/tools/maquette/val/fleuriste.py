"""Maison du fleuriste des cimes : une maison haute et étroite, sa serre, et le jardin suspendu sur la serre."""
from val.style import *
TITRE, SOUS, METIER = 'Maison du fleuriste', 'Le fleuriste des cimes', 'fleuriste'
FICHE = fiche("Une fleuriste des cimes et son enfant. Elle prend le pollen là-haut, repique dans la serre et vend ses bouquets sous l’auvent.",
  "le jardin suspendu, posé sur le toit de la serre.", "elle a coupé des tulipes d’aube ; il en reste une sur le comptoir.")
s = Maison(61); bas = lambda *a: s.pierre(*a) if a[1] == 1 else 'val_appareil'
s.corps(0,0,6,8,3,bas=bas,haut=lambda *a: 'val_pierre' if a[1] < 9 else 'val_appareil',pot=[(0,0),(6,0),(0,8),(6,8)])
s.toit(prisme(-1,-1,7,9,11,[2,2,1],mat='val_appareil',rive='jade'))
# serre : x 7..14, z 1..8 ; murs de verrières entre des poteaux
s.g = BAS; s.boite(7,-3,1,14,-1,8,'cobbled_lunar_stone'); s.boite(7,0,1,14,0,8,'val_pave')
for x in range(7,15):
    for z in range(1,9):
        if x == 14 or z in (1,8):
            s.p(x,1,z,'val_brique'); f = 'east' if x == 14 else 'south' if z == 8 else 'north'
            for y in (2,3): s.p(x,y,z,'val_ogive',facing=f)
for x,z in ((14,1),(14,8),(10,1),(10,8),(14,4),(7,1),(7,8)): s.log(x,1,z,x,3,z)
s.g = ETAGE; s.boite(7,4,1,14,4,8,'jade_planks'); s.log(7,4,8,14,4,8,'x'); s.log(7,4,1,14,4,1,'x'); s.log(14,4,2,14,4,7,'z')
# portes, fenêtres
s.g = BAS; s.entree(1,1,8,'south'); s.vide(3,2,8,4,3,8); s.BAIES += [(x,y,8) for x in (3,4) for y in (2,3)]
for x in (3,4): s.p(x,1,9,'jade_trapdoor',facing='south',half='top',open=False); s.p(x,4,9,'val_auvent',couleur='miel',facing='south')
for x in (2,5): s.p(x,4,9,'val_auvent',couleur='miel',facing='south')
s.p(3,2,9,'val_vase'); s.p(4,2,9,'val_vase')
s.entree(12,1,8,'south',haut=False); s.p(12,3,8,'val_ogive',facing='south'); s.vide(6,1,5,6,2,5); s.porte(6,1,5,'west'); s.fenetre(0,2,4,'west',bac='jade_bell'); s.fenetre(3,2,0,'north')
s.g = ETAGE; s.vide(6,5,4,6,6,4); s.porte(6,5,4,'west'); s.fenetre(3,6,8,'south',h=2,bac='dawn_tulip'); s.fenetre(0,6,5,'west',bac='lunar_lily'); s.fenetre(3,6,0,'north',bac='selenite_rose')
s.fenetre(3,10,8,'south',bac='jade_bell'); s.fenetre(0,10,5,'west',volets=True,bac='dawn_tulip'); s.fenetre(6,10,5,'east',bac='lunar_lily'); s.p(3,13,8,'val_ogive',facing='south'); s.p(3,13,0,'val_ogive',facing='north'); s.fenetre(3,10,0,'north')
# jardin suspendu
for x in range(7,15):
    for z in (1,8): s.p(x,5,z,'val_balustre',facing='south')
for z in range(2,8): s.p(14,5,z,'val_balustre',facing='east')
s.p(14,5,1,'val_brique'); s.p(14,5,8,'val_brique'); s.p(14,6,1,'val_lampe_miel'); s.p(14,6,8,'val_lampe_miel')
fl = ['dawn_tulip','lunar_lily','jade_bell','selenite_rose','starpetal','moonbloom']
for i,x in enumerate(range(8,14)):
    s.p(x,4,2,'selenian_grass_block'); s.p(x,5,2,fl[i]); s.p(x,3,2,'val_boiserie') if 0 else None
for i,x in enumerate((10,11,12,13)): s.p(x,4,7,'selenian_grass_block'); s.p(x,5,7,fl[(i*2+1)%6])
for x,z in ((9,3),(12,3),(9,6),(12,6)): s.boite(x,5,z,x,7,z,'jade_fence')                     # pergola
for x in range(9,13):
    for z in (3,6): s.p(x,8,z,'jade_leaves' if (x+z)%2 else 'jade_log',**({} if (x+z)%2 else {'axis':'x'}))
for x in (9,12):
    for z in (4,5): s.log(x,8,z,x,8,z,'z')
s.p(10,8,4,'jade_leaves'); s.p(11,8,5,'jade_blossom_leaves'); s.lampe(9,7,4) if 0 else None
s.tablee(11,5,5,'east',('north','west'),plat=True); s.p(12,7,4,'jade_vines',tip=True); s.p(9,7,5,'jade_vines',tip=True)
# rez : la boutique
s.g = BAS; s.escalier_L(5,1,'north','west',1); s.p(1,1,3,'val_tonneau'); s.p(1,1,4,'val_vase'); s.meuble(1,1,5,'val_buffet','east'); s.p(1,2,5,'val_vase'); s.etagere(5,2,7,'west','pots'); s.p(5,1,7,'val_caisse'); s.lampe(3,3,5); s.meuble(3,1,6,'val_tapis_jardin','south'); s.meuble(3,1,5,'val_tapis_jardin','south')
s.p(3,1,1,'val_caisse'); s.p(2,1,1,'val_tonneau')
# serre
s.p(10,1,4,'jardiniere_cimes',facing='south'); s.pnj(10,1,5,'val_fleuriste_jade',180,'travail',.6)
for i,x in enumerate((8,9,11,12,13)): s.p(x,0,2,'selenian_grass_block'); s.p(x,1,2,fl[i%6])
for i,z in enumerate((3,5,6)): s.p(13,0,z,'selenian_grass_block'); s.p(13,1,z,fl[(i+3)%6])
s.p(8,1,7,'val_tonneau'); s.p(9,1,7,'val_caisse'); s.p(9,2,7,'val_vase'); s.lampe(10,3,3); s.lampe(10,3,6); s.p(12,3,4,'jade_vines',tip=True); s.p(8,3,3,'violet_vines',tip=True)
# 1er étage : cuisine et table ; second : chambre
s.g = ETAGE; s.escalier(1,5,7,'north') if 0 else s.escalier(1,5,6,'north')
s.tablee(4,5,6,'south',('north','west')); s.meuble(5,5,2,'fourneau_auberge','west'); s.meuble(5,5,1,'billot_auberge','west') if 0 else None; s.meuble(4,5,7,'val_buffet','north'); s.etagere(5,7,2,'west','vaisselle'); s.lampe(3,7,5); s.p(5,5,7,'val_tonneau')
s.lit(5,9,2,'east') ; s.lit(5,9,4,'east') if 0 else None; s.meuble(5,9,3,'val_buffet','west'); s.p(5,10,3,'val_lampe_miel'); s.meuble(3,9,7,'val_archives','north'); s.meuble(4,9,7,'val_archives','north'); s.meuble(3,9,3,'val_tapis_ilun','east'); s.meuble(3,9,4,'val_tapis_ilun','east'); s.p(5,9,7,'val_vase'); s.lampe(3,11,4); s.log(1,12,4,5,12,4,'x')
# devant et jardin
s.g = JARDIN
for i,(x,z) in enumerate([(-1,8),(-1,7),(-1,3),(-1,2),(6,9),(7,9),(8,9),(9,9),(10,9),(14,9),(15,8),(15,6),(15,4),(15,2)]): s.fleurs([(x,z,fl[i%6])])
s.p(1,1,9,'val_passage',facing='south'); s.meuble(6,1,10,'val_banc','south'); s.potence(-1,10,'east') if 0 else s.potence(10,11,'east')
for i,z in enumerate((-3,-5,-7)):
    for x in range(1,13):
        if x not in (6,7): s.p(x,0,z,'selenian_grass_block'); s.p(x,1,z,fl[(i*2+x//4)%6])
    for x in range(0,14): s.p(x,0,z+1,'selenian_path')
for z in range(-8,0): s.p(6,0,z,'selenian_path'); s.p(7,0,z,'selenian_path')
s.bassin(14,-7,16,-5); s.cloture(-2,-9,18,0,sauf=[(18,-2)]+[(x,0) for x in range(0,15)]); s.p(15,1,1,'jade_fence'); s.portillon(18,-2,'east'); s.pnj(6,1,-4,'val_enfant_ivoire',30)
for x in range(14,20): s.p(x,0,-2,'selenian_path')
s.entree(5,1,0,'north',haut=False) if 0 else None
s.garnir(1,1,5,7,9,coffre='fleuriste')
# les murs encore nus
s.garnir(1,1,5,7,1,'atelier'); s.garnir(1,1,5,7,5,'cuisine'); s.garnir(1,1,5,7,9,'chambre')
BAT = s.fini(); PARCELLE = (-3,-10,19,12); DEPART = (1,1,13); CENTRE = (7,3); RECUL = 40
rue = rue([(1,9),(4,10),(12,9)], PARCELLE)
DEDANS = [(0,0,0,6,18,8),(7,0,1,14,4,8)]; OUVERT = []; TERRASSES = [(7,4,1,14,8,8)]; BAIES = s.BAIES; ENCLOS = {'jardin': (3,1,-2)}
PIECES = {'boutique': (3,1,4), 'serre': (10,1,6), 'cuisine': (3,5,4), 'jardin suspendu': (9,5,4), 'chambre': (3,9,5)}
BUTS = {'porte': (1,1,8), 'rangs de fleurs': (6,1,-6), 'devant le comptoir': (3,1,10)}
