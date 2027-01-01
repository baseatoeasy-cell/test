"""Mine de la Légion en pleine Mer de Régolithe : un puits sous chevalement, dans le sable blanc du Croissant."""
from legion.style import *
from legion.pieces import leve_ici
import legion.puits as P
F = P.F
TITRE, SOUS, METIER = 'Mine du Croissant', 'Légion écarlate, dans les Mers de Régolithe', None
SOLS = dict(herbe='regolith', terre='regolith', roche='lunar_stone', brin='regolith_coral', plantes=['regolith_coral'])
FICHE = fiche("Une Vigie, un Briseur et quatre Légionnaires, loin de chez eux. Ils ont tout apporté : le bois, les tentes, l’eau et même la braise.",
  "les piquets et les lanternes du Croissant, plantés tout autour du puits. Quelqu’un revient chaque nuit les rallumer, pour que personne ne tombe dedans.",
  "la Vigie a vu qui rallume les lanternes. Elle ne l’a pas dit au Briseur.",
  "La Légion creuse aussi chez le Croissant, loin des refuges. À ajouter : ce que les voyageurs en disent, avec la conversation du Croissant.")
s = Fort(52); s.croissant = True
gris = lambda *a: s.R.choices(['lunar_stone','cobbled_lunar_stone','lunar_silver_ore','selenite_ore'],[80,14,4,2])[0]
sol = lambda *a: s.R.choices(['lunar_stone','regolith',PV],[6,3,1])[0]
P.puits(s,False,gris,sol); P.fond(s,sol); s.g = JARDIN; P.garde_corps(s)
# un plateau de roulage autour de la bouche
for x in range(-6,7):
    for z in range(-6,8):
        if max(abs(x),abs(z)) > 4: s.p(x,0,z,s.R.choice([PV,PV,'regolith',R4]))
# voie, quai de tri
for x in range(8,15): s.rail(x,1,4,'east_west')
s.wagon(9,1,4,'east','roche'); s.wagon(13,1,4,'east','vide')
s.boite(8,1,6,14,1,9,BO); s.marche(7,1,7,BO,'east'); s.marche(7,1,8,BO,'east')
for x in (8,14): s.log(x,2,6,x,5,6); s.log(x,2,9,x,5,9); s.log(x,5,7,x,5,8,'z')
toits.poser(s,[prisme(7,5,15,10,5,forme='pignon',axe='x',mat=TU,rive=BO,faite=False)]); s.g = JARDIN
s.log(9,5,6,13,5,6,'x'); s.log(9,5,9,13,5,9,'x'); s.boite(8,6,7,8,6,8,BO); s.boite(14,6,7,14,6,8,BO)
s.coffre(13,2,9,'north','mine'); s.o(12,2,9,'caisse'); s.o(11,2,9,'caisse','east'); s.tonneau(9,2,9,'mine'); s.o(10,2,9,'baril'); s.o(11,4,8,'lanterne_haute') if 0 else None; s.p(10,2,6,'raw_lunar_silver_block')
s.log(9,5,8,13,5,8,'x'); s.o(11,4,8,'lanterne_haute')
s.haut2(-9,1,1,'legion_arsenal','east'); s.haut2(-9,1,2,'legion_arsenal','east')
# tentes, feu, abreuvoir
s.tente(-15,-9,8,garnie=1); s.tente(9,-10,7,garnie=2)
s.g = JARDIN; s.p(-10,1,6,'legion_brasero',facing='south',lit=True); s.o(-11,1,6,'tabouret'); s.o(-10,1,7,'tabouret'); s.o(-9,1,6,'tabouret'); s.o(-13,1,5,'baril'); s.o(-13,1,6,'baril'); s.o(-13,2,5,'baril'); s.o(-13,1,7,'caisse','east')
s.p(-12,1,2,'legion_gong',facing='south',lit=False) if 0 else None
# déblais blancs, argent brut
s.tas(-10,1,12,3,('lunar_stone','regolith','lunar_stone'),3); s.tas(11,1,14,2,('raw_lunar_silver_block','lunar_stone','lunar_silver_ore'),2)
for x in (-3,3): s.boite(x,1,14,x,3,14,'charred_fence'); s.o(x,4,14,'lanterne')
for x in (-3,3): s.haut2(x,2,15,'legion_banniere_chef','south') if 0 else None
# les piquets du Croissant, tout autour
for k in range(40):
    a = 2*math.pi*k/40; x,z = round(17.2*math.cos(a)),round(17.2*math.sin(a))+1
    if abs(x) < 4 and z > 0: continue
    if -15 <= x <= -10 and -9 <= z <= -2 or 9 <= x <= 14 and -10 <= z <= -4: continue
    s.p(x,1,z,'croissant_piquet') if k%4 else s.p(x,1,z,'croissant_lanterne')
s.p(16,1,-4,'croissant_fardeaux',facing='west')
s.pnj(-1,1,8,'briseur_ecarlate',0,'garde'); s.pnj(4,1,11,'legionnaire_de_ligne',30,'garde'); s.pnj(-12,1,9,'legionnaire_de_ligne',150,'garde',.4); s.pnj(6,1,3,'legionnaire_de_ligne',90,'marche',.2); s.pnj(-9,3,14,'vigie_des_cretes',200,'garde') if 0 else None
# ------------------------------------------------- en bas
s.g = BAS
for x in range(-9,10): s.rail(x,F,-7,'east_west')
for x in (-10,10): s.creuser(min(x,x+(9 if x > 0 else -9)),F,-8,max(x,x+(9 if x > 0 else -9)),F+3,-5,sol,.05)
s.vide(-11,F,-8,-9,F+3,-5); s.vide(9,F,-8,11,F+3,-5)
for x in list(range(-18,-9))+list(range(10,19)): s.rail(x,F,-7,'east_west')
for x in (-12,-16,12,16): s.etai(-8,-5,F,4,'z',x,2)
s.wagon(4,F,-7,'east','roche'); s.wagon(14,F,-7,'east','vide'); s.wagon(-12,F,-7,'west','roche'); s.wagon(-5,F,-9,'west','couche')
for z in range(-8,-4):
    for y in range(F,F+4): s.p(20,y,z,'raw_lunar_silver_block' if (y*3+z)%4 == 0 else 'lunar_silver_ore'); s.p(-20,y,z,'selenite_ore' if (y+z)%3 else 'lunar_stone')
s.p(19,F,-5,'raw_lunar_silver_block'); s.p(19,F,-8,'legion_poudre'); s.p(18,F,-8,'legion_poudre'); s.pnj(18,F,-6,'legionnaire_de_ligne',-90,'taille',.4); s.pnj(-17,F,-6,'legionnaire_de_ligne',90,'taille',.1)
for z in (-3,-1,1): s.o(10,F,z,'paillasse','west')
s.coffre(10,F,3,'north','mine'); s.tonneau(9,F,3,'mine'); s.coffre(8,F,3,'north','mine'); s.p(-9,F,1,'legion_brasero',facing='east',lit=True); s.o(-9,F,3,'tabouret'); s.o(-7,F,1,'tabouret') if 0 else None; s.o(-10,F,-2,'caisse','east'); s.o(-10,F+1,-2,'caisse','east'); s.tonneau(-10,F,-3,'mine'); s.haut2(-10,F,0,'legion_arsenal','east')
s.tas(6,F,1,1,('lunar_stone','lunar_silver_ore'),2)
for x,z in ((-5,-4),(5,-4)): s.boite(x,F,z,x,F+1,z,'charred_fence'); s.o(x,F+2,z,'lanterne')
# les brasiers de levée (30/12) : la place libre la plus proche
leve_ici(s,3,1,9,'ligne')
leve_ici(s,3,-14,-4,'ligne')
s.barils('mine',5); BAT = s.fini(); PARCELLE = (-18,-17,18,19); LIMITES = (-21,-17,21,19); DEPART = (0,1,18)
def rue(sol):
    r = random.Random(3); o = {}
    for z in range(8,36):
        for x in range(-6,7):
            c = 1.4*math.sin((z-12)*.25)
            if abs(x-c) < 1.8 and r.random() < .55: o[x,z] = r.choice(['pale_sand','lunar_stone'])
    return o
DEDANS = []; OUVERT = [(-10,F,-9,10,F+4,-4),(-19,F,-8,-11,F+3,-5),(11,F,-8,19,F+3,-5)]; TERRASSES = [(-3,F,-3,3,1,3),(-10,F,-3,-4,F+4,3),(4,F,-3,10,F+4,3)]
PIECES = {'salle': (0,F,-5), 'galerie est': (17,F,-6), 'galerie ouest': (-17,F,-6), 'lits': (8,F,-1), 'palier': (-3,1,3)}
BUTS = {'quai de tri': (11,2,7), 'tente ouest': (-12,1,-6), 'feu': (-10,1,5)}
BAIES = s.BAIES
SITES = [dict(nom='Mer de Régolithe', naturel=lambda p: lambda x,z: 1.6*math.sin(x*.12+1)*math.cos(z*.1)), dict(nom='Dune', naturel=lambda p: lambda x,z: -.2*z+1.2*math.sin(x*.2))]
VUES = [('Entrée',.45,.3,1.2),('Façade',0,.16,1.),('Est',1.2,.35,1.2),('Ouest',-1.1,.35,1.2),('Dessus',0,1.4,1.6)]
