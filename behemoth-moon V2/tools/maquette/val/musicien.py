"""Maison du musicien et son kiosque."""
from val.style import *
TITRE, SOUS, METIER = 'Maison du musicien', 'Le musicien', 'musicien'
FICHE = fiche("Un joueur de lyre. Il répète sous le kiosque ; les voisins s’assoient sur les bancs. Chez lui, un phonographe d’Ilun tourne même quand il dort.",
  "le kiosque à huit colonnes, ouvert à tous, au bord de la rue.", "il s’est levé pour accorder une corde ; un enfant a pris sa place sur le banc.")
s = Maison(149)
s.corps(0,0,7,8,2,bas=lambda *a: s.pierre(*a) if a[1] < 2 else 'val_brique',pot=[(0,0),(7,0),(0,8),(7,8)],pot2=[(0,0),(7,0),(0,8),(7,8),(0,4),(7,4)])
s.toit(prisme(-1,-1,8,9,7,[1,1,2],axe='x',mat='val_boiserie',rive='val_tuile'))
# kiosque : octogone, x 11..19, z 2..10
KX,KZ = 15,6; s.g = BAS; oct_ = lambda x,z,r=4: abs(x-KX) <= r and abs(z-KZ) <= r and abs(x-KX)+abs(z-KZ) <= r+2
for x in range(KX-4,KX+5):
    for z in range(KZ-4,KZ+5):
        if oct_(x,z): s.boite(x,-2,z,x,0,z,'cobbled_lunar_stone'); s.p(x,1,z,'val_rosace' if (x,z) == (KX,KZ) else 'val_pave' if oct_(x,z,3) else 'val_liseret_jade')
C = [(KX-4,KZ-2),(KX-4,KZ+2),(KX+4,KZ-2),(KX+4,KZ+2),(KX-2,KZ-4),(KX+2,KZ-4),(KX-2,KZ+4),(KX+2,KZ+4)]
for x,z in C: s.p(x,2,z,'val_socle'); s.boite(x,3,z,x,4,z,'val_fut'); s.p(x,5,z,'val_chapiteau')
s.g = ETAGE
for x in range(KX-4,KX+5):
    for z in range(KZ-4,KZ+5):
        if oct_(x,z) and not oct_(x,z,3): s.p(x,6,z,'val_liseret_jade')
for x,z in [(KX-3,KZ-3),(KX+3,KZ-3),(KX-3,KZ+3),(KX+3,KZ+3)]: s.p(x,6,z,'val_liseret_jade') if oct_(x,z) else None
for x,z in ((KX-4,KZ-1),(KX-4,KZ+1),(KX+4,KZ-1),(KX+4,KZ+1)): pass
s.toit(prisme(KX-5,KZ-5,KX+5,KZ+5,6,[1,1,1,2],'croupe',mat='val_tuile',faite=False),murs=False); s.p(KX,12,KZ,'val_fleuron')
s.g = BAS
for z in (KZ-1,KZ,KZ+1): s.p(KX+4,2,z,'val_balustre',facing='east')
for x in (KX-1,KX,KX+1): s.p(x,2,KZ-4,'val_balustre',facing='south')
for x,z in ((KX-3,KZ-3),(KX+3,KZ-3),(KX+3,KZ+3),(KX-3,KZ+3)): s.p(x,2,z,'val_vase')
for x in (KX-1,KX,KX+1): s.marche(x,1,KZ+5,'val_brique','north'); s.p(x,0,KZ+5,'cobbled_lunar_stone')
for z in (KZ-1,KZ,KZ+1): s.marche(KX-5,1,z,'val_brique','east'); s.p(KX-5,0,z,'cobbled_lunar_stone')
s.p(KX,2,KZ-2,'tabouret_val',facing='south'); s.p(KX+2,2,KZ-1,'tabouret_val',facing='west'); s.pnj(KX-1,2,KZ-1,'val_musicien_lyre_ilun',0,'repos',.4)
s.g = ETAGE; s.log(KX-4,7,KZ,KX+4,7,KZ,'x') if 0 else None; s.boite(KX,7,KZ,KX,10,KZ,'jade_fence'); s.p(KX,6,KZ,'val_lampe_miel_haute')
# maison : ouvertures
s.g = BAS; s.entree(2,1,8,'south'); s.fenetre(5,2,8,'south',h=2,bac='lunar_lily'); s.fenetre(0,2,4,'west'); s.porte(7,1,6,'west'); s.p(7,3,6,'val_ogive',facing='east'); s.fenetre(5,2,0,'north')
for x in (1,2,3): s.marche(x,4,9,'val_tuile','north')
for x in (1,3): s.console(x,3,9,'north')
s.g = ETAGE; s.fenetre(2,6,8,'south'); s.fenetre(5,6,8,'south',bac='dawn_tulip'); s.fenetre(7,6,2,'east'); s.fenetre(7,6,6,'east'); s.fenetre(0,6,2,'west'); s.fenetre(0,6,6,'west'); s.fenetre(4,6,0,'north'); s.p(0,10,4,'val_ogive',facing='west'); s.p(7,10,4,'val_ogive',facing='east')
# salon de musique
s.g = BAS; s.escalier(6,1,1,'west') if 0 else s.escalier(5,1,1,'west'); s.p(3,1,1,'val_tonneau'); s.p(2,1,1,'val_caisse'); s.foyer(0,6,'east') if 0 else None
s.p(6,1,3,'phonographe_ilun',facing='west') ; s.meuble(6,1,4,'val_archives','west'); s.meuble(3,1,4,'val_tapis_ilun','south'); s.meuble(4,1,4,'val_tapis_ilun','south'); s.meuble(3,1,5,'val_tapis_ilun','south'); s.meuble(4,1,5,'val_tapis_ilun','south'); s.meuble(1,1,3,'val_banc','east'); s.meuble(1,1,5,'fauteuil_des_memoires','east')
s.p(4,1,7,'pupitre_des_memoires',facing='north') if 0 else s.meuble(6,1,7,'val_buffet','north'); s.p(6,2,7,'val_vase'); s.meuble(1,1,7,'val_archives','east'); s.lampe(3,3,4); s.lampe(5,3,6); s.tenture(6,2,2,'ilun','west') if 0 else None
# étage
s.g = ETAGE; s.lit(1,5,5,'west'); s.meuble(1,5,4,'val_buffet','east'); s.p(1,5,6,'val_tonneau'); s.meuble(3,5,5,'val_tapis_jardin','east'); s.meuble(6,5,4,'fourneau_auberge','west'); s.meuble(6,5,3,'billot_auberge','west'); s.etagere(6,7,3,'west','vaisselle'); s.tablee(5,5,6,'south',('west','north')); s.p(6,5,7,'val_caisse'); s.meuble(3,5,7,'val_archives','north'); s.log(1,8,4,6,8,4,'x'); s.lampe(4,7,4); s.p(6,5,1,'val_tonneau')
# autour
s.g = JARDIN; s.meuble(KX-6 if 0 else 12,1,13,'val_banc','north'); s.meuble(18,1,13,'val_banc','north'); s.meuble(15,1,14,'val_banc','north') if 0 else None; s.pnj(18,1,14,'val_enfant_turquoise',180); s.pnj(11,1,13,'val_habitant_jade_echarpe',-160)
s.p(2,1,9,'val_passage',facing='south'); s.potence(7,12,'east'); s.fleurs([(0,9,'jade_fern'),(4,9,'starpetal'),(6,9,'jade_bell'),(-1,6,'dawn_tulip'),(-1,2,'jade_fern'),(10,2,'moonbloom'),(10,10,'selenite_rose'),(20,2,'moonbloom'),(20,10,'selenite_rose'),(20,6,'jade_fern'),(15,1,'jade_fern'),(13,0,'starpetal')])
for x in (8,9): s.p(x,0,6,'val_pave')
s.garnir(1,1,6,7,5,coffre='musicien')
# les murs encore nus
s.garnir(1,1,6,7,1,'salle'); s.garnir(1,1,6,7,5,'chambre')
BAT = s.fini(); PARCELLE = (-3,-3,22,14); DEPART = (2,1,16); CENTRE = (9,4); RECUL = 40
rue = rue([(2,10),(15,12)], PARCELLE)
DEDANS = [(0,0,0,7,15,8)]; OUVERT = [(KX-3,1,KZ-3,KX+3,14,KZ+3)]; BAIES = []
PIECES = {'salon': (3,1,6), 'chambre': (4,5,3) if 0 else (3,5,4)}
BUTS = {'porte': (2,1,8), 'kiosque': (KX,2,KZ+2)}
