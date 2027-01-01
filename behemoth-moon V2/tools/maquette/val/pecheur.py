"""Maison du pêcheur des racines : on vit au-dessus de son hangar à barques, et l'on pêche par la trappe du salon."""
from val.style import *
TITRE, SOUS, METIER = 'Maison du pêcheur', 'Le pêcheur des racines', 'pecheur'
FICHE = fiche("Un pêcheur des racines et son fils. En bas, l’eau entre sous la maison jusqu’au quai ; en haut, on mange face à la rivière.",
  "la trappe dans le plancher de la salle : on y pêche sans sortir.", "la ligne était à l’eau, la trappe est encore ouverte.")
s = Maison(83); RIVE = 6
# bas : murs de pierre côté terre, arches côté rivière
s.g = BAS; s.boite(0,-3,0,10,-1,8,lambda x,y,z: 'cobbled_lunar_stone' if x < 6 else 'air'); s.vide(6,-3,0,10,-1,8)
s.murs(0,0,10,8,1,3,lambda x,y,z: s.pierre(x,y,z),[(0,0),(0,8)],None,fondation=False); s.boite(0,0,0,5,0,8,'val_pave')
for x in range(6,11):
    for z in range(1,8): s.p(x,0,z,'air')
s.vide(10,1,2,10,3,6); s.boite(6,-3,0,10,0,0,'cobbled_lunar_stone'); s.boite(6,-3,8,10,0,8,'cobbled_lunar_stone')
for z in (1,7): s.log(10,-3,z,10,3,z)
s.console(10,3,2,'north'); s.console(10,3,6,'south')
s.boite(5,-3,1,5,0,7,'lunar_stone_bricks'); s.boite(6,0,1,9,0,1,'jade_planks'); s.log(9,-3,1,9,-1,1)          # quai le long du mur nord
# étage
s.g = ETAGE; s.plancher(0,0,10,8,4); s.ceinture(0,0,10,8,4); s.plancher(11,0,13,8,4,'jade_planks'); s.murs(0,0,10,8,5,7,s.clair,[(0,0),(0,8),(10,0),(10,8),(5,0),(5,8),(10,4)])
for z in (0,8): s.console(11,3,z,'west')
s.log(13,-3,0,13,3,0); s.log(13,-3,8,13,3,8); s.log(13,4,1,13,4,7,'z')
for z in range(0,9): s.p(13,5,z,'jade_fence')
for x in (11,12): s.p(x,5,0,'jade_fence'); s.p(x,5,8,'jade_fence')
s.toit(prisme(-1,-1,11,9,7,[1,1,2],axe='x',mat='val_tuile',rive='val_boiserie'))
s.g = BAS; s.entree(2,1,8,'south'); s.fenetre(4,2,8,'south',volets=False); s.fenetre(0,2,4,'west'); s.fenetre(2,2,0,'north',volets=False)
for x in (1,2,3): s.marche(x,4,9,'val_tuile','north')
for x in (1,3): s.console(x,3,9,'north')
s.g = ETAGE; s.fenetre(2,6,8,'south') if 0 else None; s.fenetre(7,6,8,'south',bac='dawn_tulip'); s.fenetre(7,6,0,'north'); s.fenetre(2,6,0,'north'); s.fenetre(0,6,2,'west'); s.fenetre(0,6,6,'west'); s.porte(10,5,2,'west'); s.p(10,7,2,'val_ogive',facing='east'); s.fenetre(10,6,6,'east',volets=False); s.p(10,10,4,'val_ogive',facing='east'); s.p(0,10,4,'val_ogive',facing='west'); s.p(3,6,8,'val_ogive',facing='south')
# hangar
s.g = BAS; s.escalier(1,1,6,'north') ; s.p(3,1,1,'vivier_racines',facing='south',etat=2); s.pnj(3,1,2,'val_pecheur_jade',180,'travail',.7)
s.pose((1,1,1,'val_tonneau'),(5,1,1,'val_caisse') if 0 else (4,1,7,'val_caisse'),(5,1,7,'val_tonneau'),(5,2,7,'val_lampe_miel') if 0 else (4,2,7,'val_tonneau'),(4,1,6,'val_caisse')); s.lampe(3,3,4); s.lampe(8,3,2)
s.log(6,3,5,9,3,5,'x'); s.etoffe(7,2,5,'ecru','south',1) if 0 else None; s.meuble(8,1,1,'val_tonneau') if 0 else s.p(9,1,1,'val_tonneau')
s.marche(6,0,2,'jade','north') if 0 else None; s.marche(5,0,4,'val_brique','west'); s.p(6,-1,4,'cobbled_lunar_stone'); s.p(6,-2,4,'cobbled_lunar_stone'); s.p(6,-3,4,'cobbled_lunar_stone')
# salle du haut : la trappe
s.g = ETAGE; s.p(8,4,4,'jade_trapdoor',facing='north',half='top',open=True); s.p(9,5,4,'val_tonneau') if 0 else None; s.meuble(7,5,4,'val_banc','west') if 0 else None
for q in ((7,3),(9,3)): s.p(q[0],5,q[1],'jade_fence')
s.p(9,5,5,'val_tonneau'); s.p(9,6,5,'val_vase') if 0 else None; s.meuble(8,5,5,'val_banc','north')
s.tablee(5,5,6,'south',('west','east','north')); s.meuble(8,5,7,'val_buffet','north'); s.meuble(6,5,1,'fourneau_auberge','south'); s.meuble(7,5,1,'billot_auberge','south'); s.meuble(8,5,1,'val_buffet','south'); s.etagere(6,7,1,'south','bocaux') if 0 else s.etagere(8,7,1,'south','vaisselle')
s.lampe(5,7,4); s.log(1,8,4,9,8,4,'x'); s.lampe(8,7,3) if 0 else s.lampe(2,7,4)
s.boite(3,5,1,3,7,1,'val_boiserie') if 0 else None
s.lit(3,5,1,'west') if 0 else s.lit(4,5,2,'north'); s.lit(3,5,2,'north'); s.meuble(2,5,1,'val_buffet','south'); s.p(2,6,1,'val_lampe_miel'); s.meuble(3,5,4,'val_tapis_ilun','east'); s.meuble(4,5,4,'val_tapis_ilun','east'); s.etoffe(5,7,2,'ilun','east',2) if 0 else None
s.meuble(4,5,7,'val_archives','north') if 0 else None
s.meuble(12,5,4,'val_chaise','east'); s.meuble(12,5,6,'val_chaise','east'); s.p(12,5,5,'val_tonneau'); s.pnj(11,5,3,'val_enfant_turquoise',-90); s.lampe(12,3,4) if 0 else None
# dehors
s.g = JARDIN
for i,x in enumerate((12,16)): s.boite(x-14,1,-4,x-14,3,-4,'jade_fence')
s.boite(-1,3,-4,1,3,-4,'jade_fence')
for x,c in ((-1,'ecru'),(0,'ilun'),(1,'ecru')): s.etoffe(x,2,-4,c,'south',2)
s.pose((-1,1,2,'val_tonneau'),(-1,1,3,'val_tonneau'),(-1,2,2,'val_caisse'),(-1,1,6,'jade_log[axis=x]'),(-1,1,7,'jade_log[axis=x]'),(-1,2,7,'jade_log[axis=x]')); s.potence(4,11,'west'); s.meuble(4,1,9,'val_banc','south'); s.p(2,1,9,'val_passage',facing='south')
s.fleurs([(0,9,'jade_fern'),(5,9,'dawn_tulip'),(-1,8,'lunar_lily'),(3,-1,'jade_fern'),(4,-1,'starpetal'),(1,-1,'jade_bell')])
for x,z in ((15,-3),(12,11),(17,6),(9,-4),(16,3)): s.p(x,0,z,'val_nenuphar')
s.garnir(1,1,9,7,5,coffre='pecheur')
# les murs encore nus
s.garnir(1,1,5,7,1,'reserve'); s.garnir(1,1,9,7,5,'cuisine')
BAT = s.fini(); PARCELLE = (-4,-6,18,12); DEPART = (2,1,14); CENTRE = (6,3); RECUL = 36
_r = rue([(2,9)], PARCELLE)
def rue(h): return {k: v for k, v in _r(h).items() if k[0] < RIVE+round(math.sin(k[1]*.4))}
FOND = lambda x,z: (-4 if x > RIVE+1+round(math.sin(z*.4)) else -3) if x >= RIVE+round(math.sin(z*.4)) else None
SITES = [dict(nom='Rivière', naturel=lambda p: lambda x,z: 1.0*math.sin(z*.2+1), eau=-1, lit=FOND, arbres=lambda p: ((p[0]-7,p[1]+2,7),(p[0]-6,p[3]-4,6)))]
DEDANS = [(0,4,0,10,15,8)]; OUVERT = [(0,0,0,10,4,8)]; TERRASSES = [(11,4,0,13,8,8)]; BAIES = [(8,4,4)]
PIECES = {'hangar': (3,1,5), 'salle': (6,5,4), 'coin des lits': (5,5,3), 'balcon': (11,5,6)}
BUTS = {'porte': (2,1,8), 'quai': (8,1,1), 'étendoir': (0,1,-3)}
