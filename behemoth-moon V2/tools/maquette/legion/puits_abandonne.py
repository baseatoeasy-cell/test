"""Puits abandonné de la Légion."""
from legion.style import *
import legion.puits as P
F = P.F
TITRE, SOUS, METIER = 'Puits abandonné', 'Légion écarlate', None
FICHE = fiche("Personne. Six soldats y travaillaient ; ils sont partis le même soir, sans courir et sans rien prendre.",
  "en bas, la table est mise pour six. Les gamelles sont pleines, les outils rangés, les lits faits.",
  "il a tout fait remonter, compté ses hommes, et donné l’ordre de laisser les outils.",
  "La Légion a creusé en beaucoup d’endroits avant de trouver le bon. Elle bouche rarement ses puits ratés, et n’en parle pas.")
s = Fort(31); s.croissant = False
sol = lambda *a: s.R.choices(['scorched_rock',PV,'scarlet_ash'],[8,1,2])[0]
P.puits(s,True,s.roche,sol); P.fond(s,sol)
# ------------------------------------------------- au bord
s.g = JARDIN
P.garde_corps(s)
# ce que la cassure a fait tomber
s.log(6,1,8,6,1,11,'z'); s.log(3,1,7,5,1,7,'x'); s.p(7,1,7,BO+'_dalle',type='bottom'); s.p(7,1,12,BO+'_dalle',type='bottom'); s.p(4,1,8,BO+'_dalle',type='bottom')
# la baraque, porte ouverte
s.boite(-14,1,-4,-9,3,1,BO); s.vide(-13,1,-3,-10,3,0); s.boite(-14,0,-4,-9,0,1,PV)
for x in (-14,-9):
    for z in (-4,1): s.log(x,1,z,x,3,z)
s.vide(-9,1,-2,-9,3,-1); s.log(-9,3,-2,-9,3,-1,'z') if 0 else None
toits.poser(s,[prisme(-15,-5,-8,2,3,forme='pignon',axe='z',mat=TU,rive=BO,faite=False)]); s.g = BAS
for z in (-4,1): s.log(-14,3,z,-9,3,z,'x') if 0 else None
s.o(-13,1,-3,'paillasse','east') if 0 else None
s.p(-13,1,-3,'legion_carte',facing='east',lit=False); s.o(-13,1,-1,'rayonnage','east'); s.o(-13,2,-1,'rayonnage','east'); s.coffre(-12,1,0,'north','mine'); s.o(-10,1,-3,'baril'); s.o(-11,3,-3,'laize','south') if 0 else None; s.o(-13,1,0,'caisse','east'); s.o(-13,2,0,'lanterne','east'); s.o(-14,2,-2,'barreaux','west',raccord=0); s.BAIES.append((-14,2,-2)); s.o(-12,3,-3,'lanterne_haute') if 0 else None
s.g = JARDIN
# la voie morte
for x in range(8,14): s.rail(x,1,4,'east_west') if x != 10 else None
s.wagon(13,1,4,'east','couche'); s.wagon(8,1,4,'east','vide')
s.tas(10,1,-6,3,('scorched_rock','scorched_rock','scorched_rock','scarlet_ash'),3); s.tas(-8,1,9,2,('scorched_rock',),2)
s.o(-6,1,6,'caisse'); s.o(-6,1,7,'caisse','east'); s.o(-6,2,6,'baril'); s.p(-7,1,-7,'legion_gong',facing='south',lit=False)
s.boite(-6,1,11,-6,2,11,'charred_fence'); s.o(-6,3,11,'lanterne')
for q in ((8,1,-1),(-10,1,5),(12,1,8),(-1,1,8)): s.p(*q,'ember_shrub') if q not in s.b else None
# ------------------------------------------------- en bas : la table mise
s.g = BAS
for x in (-8,-7,-6): s.p(x,F,-6,BO+'_dalle',type='top')
s.p(-8,F,-6,'charred_fence') if 0 else None
for x in (-8,-7,-6): s.o(x,F+1,-6,'gamelle')
for x in (-8,-7,-6): s.o(x,F,-7,'tabouret'); s.o(x,F,-5,'tabouret') if x != -7 else None
for x in (4,5,6,8,9): s.o(x,F,-9,'paillasse','south')
for z in (-8,-6): s.haut2(-10,F,z,'legion_arsenal','east')
s.haut2(-10,F,-4,'legion_arsenal','east'); s.p(-9,F,1,'legion_brasero',facing='north',lit=False)
s.coffre(10,F,-8,'west','mine'); s.tonneau(10,F,-6,'mine'); s.tonneau(10,F,-5,'mine'); s.o(10,F,-4,'caisse','west'); s.o(10,F+1,-4,'caisse','west')
for z in range(-6,3): s.rail(8,F,z) if z != -2 else None
s.wagon(8,F,2,'south','roche'); s.wagon(9,F,-1,'west','couche')
# le bout de galerie, muré de la main des soldats
s.creuser(-1,F,-12,1,F+3,-10,sol)
for x in (-1,0,1):
    for y in range(F,F+4): s.p(x,y,-12,s.R.choice([R4,PV,R4,'scorched_rock']))
s.o(0,F+1,-11,'laize','south') if 0 else None; s.boite(-2,F,-9,-2,F+1,-9,'charred_fence'); s.o(-2,F+2,-9,'lanterne'); s.o(1,F,-11,'caisse')
s.p(-10,F+3,1,'lanterne') if 0 else None
BAT = s.fini(); PARCELLE = (-15,-10,15,13); DEPART = (-3,1,12)
def rue(sol):
    r = random.Random(3); o = {}
    for z in range(4,30):
        for x in range(-7,4):
            c = -2.5*min(1,max(0,(12-z)/8)) if z < 12 else 1.4*math.sin((z-12)*.3)
            if abs(x-c) < 1.7 and r.random() < .72: o[x,z] = 'scorched_rock'
    for x in range(-13,13):
        for z in range(-9,11):
            if r.random() < .18: o.setdefault((x,z),'scorched_rock')
    return o
DEDANS = [(-14,0,-4,-9,3,1)]; OUVERT = [(-10,F,-9,10,F+4,-4),(-1,F,-11,1,F+3,-10)]; TERRASSES = [(-3,F,-3,3,1,3),(-10,F,-3,-4,F+4,3),(4,F,-3,10,F+4,3)]
PIECES = {'table': (-9,F,-7), 'lits': (5,F,-7), 'bout muré': (0,F,-10), 'palier': (-3,1,3)}
BUTS = {'baraque': (-11,1,-2), 'voie': (10,1,5)}
BAIES = s.BAIES+[(-9,1,-2),(-9,2,-2),(-9,3,-2),(-9,1,-1),(-9,2,-1),(-9,3,-1)]
SITES = [dict(nom='Lande', naturel=lambda p: lambda x,z: 1.8*math.sin(x*.14+1)*math.cos(z*.11)), dict(nom='Pente', naturel=lambda p: lambda x,z: -.22*z)]
VUES = [('Entrée',.45,.3,1.2),('Façade',0,.16,1.),('Est',1.2,.35,1.2),('Ouest',-1.1,.35,1.2),('Dessus',0,1.4,1.6)]
