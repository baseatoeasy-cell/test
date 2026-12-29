"""Tour du veilleur des tanières."""
from val.style import *
TITRE, SOUS, METIER = 'Tour du veilleur', 'Le veilleur des tanières', 'veilleur'
FICHE = fiche("Un veilleur des tanières. Il relève les sentiers, tourne la borne pour prévenir d’un Dragon de jade en chasse, et monte la garde là-haut avec son feu.",
  "le feu de veille au sommet, sous le toit pointu.", "il est descendu tourner la borne ; son bol fume encore à l’étage.",
  "à rapprocher des textes sur les tanières (« Arrête-toi. Sous les racines d’un jade géant… ») : rien à corriger, mais un veilleur pourra dire qu’on voit les tanières depuis sa tour.")
s = Maison(97); T = 6
haut = lambda *a: 'val_brique' if a[1] > 4 else s.pierre(*a)
s.corps(0,0,T,T,3,bas=s.pierre,haut=haut,pot=[(0,0),(T,0),(0,T),(T,T)])
# chambre de guet en surplomb
s.g = ETAGE; s.plancher(-1,-1,T+1,T+1,12); s.ceinture(-1,-1,T+1,T+1,12)
for k in (1,3,5): s.console(k,11,-1,'south'); s.console(k,11,T+1,'north'); s.console(-1,11,k,'east'); s.console(T+1,11,k,'west')
for x in range(-1,T+2):
    for z in range(-1,T+2):
        if x in (-1,T+1) or z in (-1,T+1): s.p(x,13,z,'val_pierre' if (x+z)%2 else 'val_boiserie')
for x,z in [(a,b) for a in (-1,T+1) for b in (-1,T+1)]+[(3,-1),(3,T+1),(-1,3),(T+1,3)]: s.log(x,13,z,x,15,z)
s.ceinture(-1,-1,T+1,T+1,16)
s.colonnes = {}                                                        # la chambre de guet reste ouverte : pas de mur jusqu'au toit
s.toit(prisme(-2,-2,T+2,T+2,16,[1,2,2,2],'croupe',mat='val_ecaille',faite=False)); s.p(3,24,3,'val_fleuron')
# logis bas accolé
s.corps(-7,1,-1,6,1,bas=lambda *a: s.pierre(*a) if a[1] < 2 else 'val_boiserie',pot=[(-7,1),(-7,6)]); s.g = BAS
s.toit(prisme(-8,0,-1,7,3,[1,1],'appentis',bas='west',mat='val_ecaille',faite=False) if 0 else prisme(-8,0,-1,8,3,[1,1,1],axe='x',mat='val_ecaille',rive='val_brique',bouts=(True,False)),sauf=((-1,0,1,20,30,6),) if 0 else ())
s.g = BAS; s.entree(3,1,T,'south'); s.p(1,2,T,'val_ogive',facing='south'); s.vide(-1,1,4,0,2,4); s.porte(0,1,4,'west'); s.fenetre(-4,2,6,'south'); s.fenetre(-7,2,3,'west'); s.fenetre(-4,2,1,'north',volets=False); s.fenetre(T,2,3,'east',volets=False)
s.g = ETAGE
for y in (6,10): s.fenetre(3,y,T,'south',volets=y==6,bac='dawn_tulip' if y == 6 else None); s.fenetre(T,y,3,'east',volets=False); s.fenetre(0,y,3,'west',volets=False); s.fenetre(3,y,0,'north',volets=False)
# escaliers en quinconce
s.g = BAS; s.escalier(1,1,1,'east'); s.g = ETAGE; s.escalier(5,5,5,'west'); s.escalier(1,9,1,'east')
# bas : corps de garde
s.g = BAS; s.p(5,1,5,'val_tonneau'); s.p(5,1,4,'val_caisse'); s.p(5,2,5,'val_lampe_miel'); s.p(4,1,1,'val_caisse') if 0 else None; s.p(1,1,5,'val_tonneau'); s.lampe(3,3,4); s.meuble(3,1,4,'val_tapis_jardin','south'); s.p(5,1,2,'lunar_silver_block'); s.p(5,2,2,'val_vase')
# logis : chambre et cuisine
s.lit(-6,1,3,'north') if 0 else s.lit(-6,1,2,'west') if 0 else s.lit(-6,1,3,'north'); s.meuble(-6,1,5,'val_buffet','east'); s.p(-6,2,5,'val_lampe_miel'); s.meuble(-2,1,2,'fourneau_auberge','south'); s.meuble(-3,1,2,'billot_auberge','south'); s.tablee(-3,1,5,'south',('west',)) ; s.meuble(-5,1,3,'val_tapis_ilun','south'); s.meuble(-5,1,4,'val_tapis_ilun','south'); s.lampe(-4,3,4) if 0 else None; s.log(-4,4,2,-4,4,5,'z'); s.lampe(-4,3,4); s.p(-5,1,2,'val_tonneau')
# 1er : salle des relevés ; 2e : réserve de guet ; sommet : le feu
s.g = ETAGE; s.p(1,5,3,'table_du_val',facing='east') if 0 else s.tablee(3,5,3,'south',('east',)); s.meuble(5,5,2,'val_archives','west'); s.meuble(5,5,1,'air') if 0 else None; s.meuble(1,5,4,'val_archives','east') if 0 else None; s.meuble(1,5,3,'val_buffet','east'); s.p(1,6,3,'val_vase') if 0 else None; s.lampe(3,7,2) if 0 else s.lampe(4,7,3)
s.pose((5,9,3,'val_tonneau'),(5,9,2,'val_caisse'),(5,10,2,'val_caisse')); s.meuble(5,9,4,'val_banc','west') if 0 else None; s.etagere(1,11,4,'east','bocaux') if 0 else None; s.lampe(3,11,3); s.meuble(3,9,3,'val_tapis_ilun','south')
s.p(3,13,3,'val_brasero'); s.meuble(3,13,5,'val_banc','north'); s.pose((0,13,0,'val_tonneau'),(6,13,0,'val_caisse'),(6,14,0,'val_lampe_miel'),(6,13,6,'val_caisse'),(0,13,6,'val_tonneau')); s.lampe(5,16,3) if 0 else None
# cour
s.g = JARDIN; s.p(8,1,8,'borne_tanieres',facing='south',etat=1); s.pnj(8,1,9,'val_veilleur_ivoire',180,'travail',.6)
for x in range(9,14): s.log(x,1,0,x,2+x%2,0) if 0 else None
for x,h in ((9,2),(10,3),(11,2),(12,3),(13,2)): s.log(x,1,-1,x,h,-1)                      # palissade
for z,h in ((0,3),(1,2),(2,3),(3,2)): s.log(13,1,z,13,h,z)
s.boite(11,1,1,11,2,1,'jade_fence'); s.p(11,3,1,'bloc_frondes_sechees'); s.p(10,2,1,'jade_fence'); s.p(12,2,1,'jade_fence')          # mannequin d'entraînement
s.pose((9,1,1,'bloc_frondes_sechees'),(8,1,1,'val_caisse')); s.potence(8,11,'west'); s.meuble(5,1,8,'val_banc','south'); s.p(3,1,7,'val_passage',facing='south')
s.fleurs([(1,7,'jade_fern'),(5,7,'dawn_tulip'),(7,5,'jade_fern'),(7,1,'jade_bell'),(-8,5,'jade_fern'),(-8,3,'starpetal'),(-6,8,'dawn_tulip'),(-2,8,'lunar_lily')])
# les murs encore nus
s.garnir(1,1,5,5,1,'reserve'); s.garnir(-6,2,-2,5,1,'cuisine'); s.garnir(1,1,5,5,5,'salle'); s.garnir(1,1,5,5,9,'reserve')
BAT = s.fini(); PARCELLE = (-10,-4,15,11); DEPART = (3,1,12); CENTRE = (1,3); RECUL = 48
rue = rue([(3,8),(8,10)], PARCELLE)
DEDANS = [(0,0,0,T,11,T),(-7,0,1,-1,8,6)]; OUVERT = [(-1,12,-1,T+1,26,T+1)]; BAIES = []
PIECES = {'corps de garde': (3,1,4), 'logis': (-4,1,4), 'relevés': (3,5,4), 'réserve': (3,9,3), 'chambre de guet': (3,13,4)}
BUTS = {'porte': (3,1,6), 'mannequin': (11,1,2)}
