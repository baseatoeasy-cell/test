"""Mine de la Légion : un grand cadre de bois dans la roche, une descente à rails, une salle et trois galeries. L'entrée est au sud."""
from legion.style import *
from legion.pieces import leve_ici
TITRE, SOUS, METIER = 'Mine de la Légion', 'Légion écarlate', None
FICHE = fiche("Un Briseur contremaître et cinq Légionnaires qui creusent. Ils dorment en bas, à côté du travail. Un Tusker tire les charges dehors.",
  "la galerie condamnée, au fond. On l’a barrée de planches, et les planches sont bombées vers nous.",
  "le contremaître a fait clouer deux planches de plus, puis il est remonté dans son bureau.",
  "« La Légion creuse », dit Khar’Zuul : son fils cherche une force vivante sous les terres de Béhémoon. Les Chroniques n’en parlent pas encore : une page à écrire. Ce qu’il y a derrière les planches ne doit être dit nulle part.")
s = Fort(77); F = -12                                          # F : hauteur où l'on marche, en bas
# ---------------------------------------------------------------- le rocher
s.g = BAS
for x in range(-13,14):
    for z in range(-15,1):
        k = (1-(abs(x)/13.5)**2.4)*min(1,.62+.16*-z)*(1 if z > -9 else max(0,1-(-z-9)/8)); h = round(10.5*k+1.1*math.sin(x*.9+z*.5)+s.R.random()*.6)
        for y in range(1,h+1): s.p(x,y,z,'scarlet_ash' if y == h and h > 2 and s.R.random() < .6 else 'scorched_rock')
sol = lambda *a: s.R.choices(['scorched_rock',PV,'scarlet_ash'],[8,2,1])[0]
s.creuser(-11,F,-36,11,-4,-18,sol,.10)
s.creuser(12,F,-29,25,-9,-25,sol,.06); s.creuser(-25,F,-26,-12,-9,-22,sol,.06); s.creuser(-1,F,-43,1,-10,-37)
s.vide(-13,F,-26,-10,-9,-22); s.vide(10,F,-29,13,-9,-25)
# ---------------------------------------------------------------- la descente
def boyau(z,w,h=5):
    """une tranche de galerie de cinq de large ; w : hauteur où l'on marche"""
    for x in range(-3,4):
        for y in range(w-1,w+h+1):
            q = (x,y,z)
            if abs(x) == 3 or y == w+h: s.p(*q,s.roche()) if s.b.get(q,('',))[0] != 'air' else None
            elif y == w-1: s.p(*q,s.R.choice(['scorched_rock',PV,R4]))
            else: s.p(*q,'air')
for z in range(1,-5,-1): boyau(z,1) if z < 1 else None
for i in range(13):
    z = -5-i; boyau(z,-i,6 if i < 6 else 5)
    for x in (-2,-1,1,2): s.marche(x,-i,z,R4,'south'); s.p(x,-i-1,z,'scorched_rock')
    s.p(0,-i-1,z,'scorched_rock'); s.rail(0,-i,z,'ascending_south')
for z in range(1,-5,-1): s.rail(0,1,z)
for z in (-3,-8,-12,-16):
    w = 1 if z > -5 else 5+z; w = w if z > -5 else -(-5-z)
    s.log(-2,w+(0 if z > -5 else 1),z,-2,w+3,z); s.log(2,w+(0 if z > -5 else 1),z,2,w+3,z); s.log(-2,w+4,z,2,w+4,z,'x'); s.o(-1,w+3,z,'lanterne_haute')
# ---------------------------------------------------------------- la salle
for z in (-18,): s.vide(-2,F,z,2,F+5,z)
for z in (-20,-27): s.etai(-6,6,F,9,'x',z)
for x in (-6,6): s.log(x,-4,-33,x,-4,-19,'z')
for x in (-6,6):
    for z in ((-20,-27) if x < 0 else (-20,)): s.o(x+(1 if x < 0 else -1),F+4,z,'lanterne'); s.o(x+(1 if x < 0 else -1),F+3,z,'console','east' if x < 0 else 'west')
for x,z in ((-6,-23),(6,-23),(-6,-30),(6,-30)): s.o(x,-5,z,'lanterne_haute')
# voie : tout droit, puis à l'est
for z in range(-18,-27,-1): s.rail(0,F,z)
s.rail(0,F,-27,'south_east')
for x in range(1,24): s.rail(x,F,-27,'east_west')
for x in range(-23,-6): s.rail(x,F,-24,'east_west')
s.p(6,F,-27,'legion_rail',shape='east_west'); s.wagon(0,F,-22,'south','sanguinite'); s.wagon(0,F,-24,'south','roche'); s.wagon(10,F,-27,'east','vide'); s.wagon(21,F,-27,'east','sanguinite'); s.wagon(-9,F,-24,'west','roche')
s.b.pop((6,F,-27)); s.log(6,F,-28,6,F+7,-28); s.rail(6,F,-27,'east_west'); s.vide(6,F+1,-27,6,F+3,-27); s.log(6,F+4,-27,6,F+7,-27)
# galerie de l'est : la bonne veine
for x in (14,18,22): s.etai(-29,-25,F,4,'z',x,2)
for z in range(-29,-24):
    for y in range(F,-8): s.p(26,y,z,'deep_sanguinite_ore' if (y*3+z)%4 else 'raw_sanguinite_block')
for q,m in (((25,F,-29),'raw_sanguinite_block'),((25,F+1,-29),'raw_sanguinite_block'),((25,F,-28),'raw_sanguinite_block'),((25,F,-25),'scarlet_crystal_block'),((24,F,-29),'raw_sanguinite_block')): s.p(*q,m)
s.p(25,F+1,-25,'scarlet_crystal',facing='up',waterlogged=False); s.p(24,F,-25,'legion_poudre'); s.p(23,F,-25,'legion_poudre'); s.haut2(20,F,-25,'legion_arsenal','north'); s.pnj(24,F,-26,'legionnaire_de_ligne',-90,'taille',.5)
s.coffre(16,F,-29,'south','mine')
# galerie de l'ouest : la faille
for x in (-14,-18): s.etai(-26,-22,F,4,'z',x,2)
for x in range(-23,-19):
    for z in range(-26,-21):
        if z != -24: s.p(x,F-1,z,'scarlet_magma' if (x*2+z)%5 else 'scorched_rock')
for x in range(-23,-19): s.p(x,F-1,-24,BO); s.p(x,F-1,-23,BO); s.p(x,F-1,-25,BO)
for z in range(-26,-21):
    for y in range(F,-8): s.p(-26,y,z,'ember_vein' if (y+z)%3 else 'deep_sanguinite_ore')
s.wagon(-25,F,-22,'north','couche'); s.o(-25,F,-26,'baril'); s.haut2(-16,F,-22,'legion_arsenal','north'); s.p(-24,F,-26,'raw_sanguinite_block'); s.pnj(-17,F,-25,'legionnaire_de_ligne',70,'marche',.4)
# galerie du nord : condamnée, planches bombées vers la salle
for y in range(F,-9):
    for x in (-1,0,1): s.p(x,y,-37,'charred_planks')
s.p(0,F+1,-36,'charred_planks'); s.p(0,F+2,-36,BO+'_dalle',type='bottom'); s.marche(-1,F+1,-36,BO,'east'); s.marche(1,F+1,-36,BO,'west'); s.marche(0,F,-36,BO,'north',True); s.p(-1,F,-36,'charred_planks'); s.p(1,F,-36,BO+'_dalle',type='bottom')
s.log(-2,F,-36,-2,F+3,-36); s.log(2,F,-36,2,F+3,-36); s.log(-2,F+3,-36,2,F+3,-36,'x')
for x in (-1,0,1):
    for y in range(F,-9): s.p(x,y,-44,'legion_paroi',veine='lisse' if x else 'veine')
s.p(0,F,-41,'legion_tabouret',facing='south')
s.o(-3,F,-35,'lanterne'); s.o(3,F,-35,'lanterne')
# coursive et bureau du contremaître
for x in range(-11,12):
    for z in (-36,-35,-34):
        if abs(x) > 2: s.p(x,F+3,z,BO)
for x in range(-2,3): s.p(x,F+3,-34,BO); s.p(x,F+3,-35,BO); s.p(x,F+3,-36,BO) if s.b.get((x,F+3,-36),('',))[0] != 'charred_log[axis=x]' else None
for x in (-8,-4,4,8): s.log(x,F,-34,x,F+2,-34)
s.volee([(x,F+i,-30-i) for i in range(4) for x in (-10,)],'north'); s.volee([(-11,F+i,-30-i) for i in range(4)],'north')
s.vide(-11,F+4,-34,-10,F+6,-34)
for x in range(-9,4): s.o(x,F+4,-34,'bastingage','south',raccord=0)
s.boite(4,F+4,-34,11,F+6,-34,BO); s.boite(4,F+4,-36,4,F+6,-35,BO); s.boite(4,F+7,-36,11,F+7,-34,BO+'_dalle',type='bottom'); s.vide(4,F+4,-35,4,F+6,-35)
for x in (7,9): s.o(x,F+5,-34,'barreaux','south',raccord=0); s.BAIES.append((x,F+5,-34))
s.o(10,F+4,-36,'paillasse','south'); s.p(7,F+4,-36,'legion_carte',facing='south',lit=False); s.o(7,F+4,-35,'tabouret') if 0 else None; s.coffre(11,F+4,-35,'west','mine'); s.o(8,F+4,-36,'rayonnage'); s.o(8,F+5,-36,'rayonnage'); s.o(5,F+6,-36,'lanterne_haute'); s.o(9,F+6,-36,'lanterne_haute'); s.o(5,F+4,-36,'baril'); s.pnj(-1,F+4,-35,'briseur_ecarlate',0,'garde')
# la vie en bas
for x,z in ((-3,-18),(-8,-31),(3,-31),(11,-24),(-11,-27),(3,-26)): s.boite(x,F,z,x,F+1,z,'charred_fence'); s.o(x,F+2,z,'lanterne')
for z in (-19,-21,-23): s.o(10,F,z,'paillasse','west'); s.o(10,F,z-1,'caisse','west') if z > -23 else None
s.o(10,F+1,-20,'gamelle'); s.p(-8,F,-20,'legion_brasero',facing='south',lit=True); s.o(-10,F,-20,'tabouret'); s.o(-8,F,-22,'tabouret') if 0 else None; s.o(-9,F,-18,'tabouret'); s.o(-7,F,-18,'tabouret'); s.tonneau(-11,F,-19,'mine'); s.tonneau(-11,F,-18,'mine'); s.o(-10,F,-18,'caisse')
s.tas(8,F,-32,2,('raw_sanguinite_block','scorched_rock','deep_sanguinite_ore'),2); s.tas(-7,F,-27,1,('scorched_rock',),2)
s.o(4,F,-19,'caisse'); s.o(4,F+1,-19,'caisse','east'); s.o(5,F,-19,'baril'); s.haut2(7,F,-18,'legion_arsenal','north')
s.pnj(3,F,-24,'legionnaire_de_ligne',90,'marche',.2)
# ---------------------------------------------------------------- le grand cadre de bois
s.g = ETAGE
for x in (-4,-3,3,4): s.log(x,1,1,x,7,1)
s.log(-6,8,1,6,8,1,'x'); s.log(-4,9,1,4,9,1,'x'); s.log(-6,7,1,-5,7,1,'x') if 0 else None
for x,f in ((-2,'west'),(2,'east')): s.marche(x,7,1,BO,f,True); s.marche(x,6,1,BO,f,True) if 0 else None
for x,f in ((-5,'east'),(5,'west')): s.marche(x,7,1,BO,f,True)
s.log(-2,6,0,2,6,0,'x'); s.boite(-1,7,1,1,7,1,BO); s.boite(-2,1,1,2,5,1,'air'); s.rail(0,1,1); s.p(-2,6,1,'air'); s.p(2,6,1,'air')
s.o(0,8,2,'tusker'); s.o(-1,6,1,'lanterne_haute'); s.o(1,6,1,'lanterne_haute'); s.haut2(-4,4,2,'legion_banniere_chef','south'); s.haut2(4,4,2,'legion_banniere_chef','south')
for x in (-3,3): s.o(x,2,2,'console'); s.o(x,3,2,'lanterne')
s.boite(-3,10,1,3,10,1,TU+'_dalle',type='bottom')
# ---------------------------------------------------------------- le carreau
s.g = JARDIN
for z in range(2,10): s.rail(0,1,z)
s.rail(0,1,10,'north_west')
for x in range(-1,-9,-1): s.rail(x,1,10,'east_west')
s.wagon(0,1,6,'south','sanguinite'); s.wagon(-5,1,10,'west','vide'); s.wagon(3,1,4,'east','couche')
# quai et grue
s.boite(-9,1,11,-3,1,14,BO); s.marche(-2,1,12,BO,'west'); s.marche(-2,1,13,BO,'west')
s.log(-8,2,13,-8,8,13); s.log(-10,8,13,-2,8,13,'x'); s.marche(-7,7,13,BO,'west',True); s.marche(-9,7,13,BO,'east',True); s.boite(-10,6,13,-10,7,13,'raw_sanguinite_block') if 0 else s.boite(-10,7,13,-10,7,13,R4)
for y in (7,6,5): s.o(-3,y,13,'chaine')
s.o(-3,4,13,'caisse'); s.o(-8,3,14,'treuil','south',lit=False)
s.o(-8,2,11,'caisse'); s.o(-7,2,11,'caisse','east'); s.o(-8,3,11,'baril'); s.o(-5,2,14,'baril'); s.p(-6,2,14,'raw_sanguinite_block'); s.o(-9,2,14,'caisse')
# remise
toits.poser(s,[prisme(6,2,14,9,4,forme='pignon',axe='z',mat=TU,rive=BO,faite=False)]); s.g = JARDIN
for x in (7,13):
    for z in (3,8): s.log(x,1,z,x,4,z)
    s.log(x,4,4,x,4,7,'z')
s.boite(8,1,3,12,3,3,BO); s.log(8,4,3,12,4,3,'x'); s.log(8,4,8,12,4,8,'x')
s.haut2(8,1,4,'legion_arsenal','south'); s.haut2(9,1,4,'legion_arsenal','south'); s.tonneau(11,1,4,'mine'); s.o(12,1,4,'baril'); s.o(12,2,4,'baril'); s.o(12,1,5,'caisse','west'); s.coffre(12,1,7,'west','mine'); s.o(10,4,6,'lanterne_haute') if 0 else s.log(8,4,6,12,4,6,'x') or s.o(10,3,6,'lanterne_haute')
# réserve de poudre, à l'écart, sous un petit toit
for x in range(-15,-10):
    for z in range(2,7):
        if x in (-15,-11) or z in (2,6): s.p(x,1,z,'charred_fence') if (x,z) != (-11,4) else s.portillon(x,1,z,'east')
for q in ((-14,1,3),(-13,1,3),(-14,1,4),(-14,2,3),(-14,1,5)): s.p(*q,'legion_poudre')
for x,z in ((-15,2),(-11,2),(-15,6),(-11,6)): s.boite(x,2,z,x,3,z,'charred_fence')
s.boite(-15,4,2,-11,4,6,BO+'_dalle',type='bottom')
# déblais, attelage, feu
s.tas(9,1,14,3,('scorched_rock','scorched_rock','scorched_rock','deep_sanguinite_ore'),3); s.tas(14,1,13,2,('raw_sanguinite_block','scorched_rock'),2); s.tas(-14,1,12,2,('scorched_rock',),2)
s.pnj(3,1,13,'tusker',90,'tusker.repos'); s.p(4,1,8,'legion_brasero',facing='south',lit=True) if 0 else None
for x,z in ((-4,3),(4,3),(3,16),(-3,16),(5,10)): s.boite(x,1,z,x,2,z,'charred_fence') if (x,z) not in ((-4,3),(4,3)) else None; s.o(x,3,z,'lanterne') if (x,z) not in ((-4,3),(4,3)) else None
s.p(-6,1,5,'charred_log',axis='y'); s.log(-8,1,5,-8,3,5); s.log(-6,1,5,-6,3,5); s.log(-8,4,5,-6,4,5,'x'); s.p(-7,3,5,'legion_gong',facing='south',lit=False) if 0 else None; s.p(-7,1,5,'legion_gong',facing='south',lit=False)
s.pnj(2,1,3,'legionnaire_de_ligne',0,'garde'); s.pnj(6,1,11,'legionnaire_de_ligne',120,'marche',.6)
# les brasiers de levée (30/12) : la place libre la plus proche
leve_ici(s,2,1,9,'ligne')
leve_ici(s,3,-12,-20,'briseur')
leve_ici(s,-12,-12,-24,'ligne')
s.barils('mine',6); BAT = s.fini(); PARCELLE = (-17,-15,17,18); LIMITES = (-27,-45,27,20); DEPART = (0,1,18)
def rue(sol):
    r = random.Random(6); o = {}
    for z in range(2,36):
        for x in range(-5,6):
            c = 1.6*math.sin((z-18)*.3)*(z > 18); d = abs(x-c)
            if d < 1.6 or d < 2.8 and r.random() < .5: o[x,z] = r.choices(['scorched_rock',PV],[4,1])[0]
    for x in range(-10,15):
        for z in range(2,16):
            if r.random() < .33: o.setdefault((x,z),'scorched_rock')
    return o
DEDANS = []; OUVERT = [(-11,F,-36,11,-4,-18),(12,F,-29,25,-9,-25),(-25,F,-26,-12,-9,-22),(-2,F,-17,2,6,0),(4,F+3,-36,11,F+7,-34)]
PIECES = {'salle': (3,F,-22), 'galerie est': (19,F,-28), 'galerie ouest': (-16,F,-23), 'coursive': (-6,F+4,-35), 'bureau': (6,F+4,-35)}
BUTS = {'entrée': (1,1,0), 'quai': (-5,2,12), 'remise': (10,1,6), 'bout de la veine': (24,F,-28), 'planches': (0,F,-34), 'paillasses': (9,F,-21), 'feu': (-8,F,-19)}
BAIES = s.BAIES
SITES = [dict(nom='Flanc de montagne', naturel=lambda p: lambda x,z: max(0,-.62*(z+13))+1.2*math.sin(x*.2)*(z < -14)), dict(nom='Plat', naturel=lambda p: lambda x,z: .8*math.sin(x*.16+1)*math.cos(z*.13))]
VUES = [('Entrée',.45,.3,1.2),('Façade',0,.16,1.),('Est',1.2,.35,1.2),('Ouest',-1.1,.35,1.2),('Dessus',0,1.4,1.6)]
