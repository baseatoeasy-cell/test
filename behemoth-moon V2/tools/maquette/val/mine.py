"""Mine de sélénite : l'abri du puits, une descente large, une salle et trois galeries étayées."""
from val.style import *
TITRE, SOUS, METIER = 'Mine de sélénite', 'Lieu de travail, sans habitant fixe', None
FICHE = fiche("Personne n’y dort. Les habitants sans métier y descendent à tour de rôle, et le forgeron vient choisir ses éclats lui-même.",
  "la veine de sélénite laissée intacte au bout de la grande galerie : elle éclaire la salle, personne ne veut la tailler.", "une caisse pleine attend au pied de la descente ; on est allé chercher un second porteur.",
  "les minerais du mod affleurent dans les parois : sélénite, argent lunaire, charbon lunaire. On peut les miner.")
s = Maison(241)
def roche(*a): return s.R.choices(['lunar_stone','cobbled_lunar_stone','deep_lunar_stone[axis=y]','selenite_ore','lunar_coal_ore','lunar_silver_ore'],[60,16,14,3,4,3])[0]
def creuser(x0,y0,z0,x1,y1,z1,sol=None):
    """une salle taillée : coque de roche d'un bloc, air dedans"""
    for x in range(x0-1,x1+2):
        for y in range(y0-1,y1+2):
            for z in range(z0-1,z1+2):
                d = x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1; q = (x,y,z)
                if d: s.p(x,y,z,'air')
                elif s.b.get(q,('',))[0] != 'air': s.p(x,y,z,(sol or (lambda *a: s.R.choice(['cobbled_lunar_stone','lunar_stone','lunar_stone_bricks'])))(x,y,z) if y == y0-1 else roche())
def cadre(x,z,axe,l,y=-7,h=3):
    """étai : deux poteaux, une poutre ; axe : le sens de la poutre ; l : largeur libre entre les poteaux compris"""
    a,b = (1,0) if axe == 'x' else (0,1); X,Z = x+a*(l-1), z+b*(l-1)
    s.log(x,y,z,x,y+h-2,z); s.log(X,y,Z,X,y+h-2,Z); s.log(x,y+h-1,z,X,y+h-1,Z,axe)
# ---- sous terre
s.g = BAS; creuser(0,-7,-9,8,-4,-3); creuser(3,-7,-20,5,-5,-10); creuser(-10,-7,-7,-1,-5,-5); creuser(9,-7,-7,17,-5,-5)
# ---- l'abri
s.murs(0,0,8,8,1,3,lambda *a: s.pierre(*a),'coins','lunar_stone_bricks')
s.vide(3,1,8,5,3,8); s.log(2,1,8,2,3,8); s.log(6,1,8,6,3,8); s.vide(0,2,3,0,3,5); s.vide(8,2,3,8,3,5)
s.g = ETAGE; s.log(0,4,0,8,4,0,'x'); s.log(0,4,8,8,4,8,'x'); s.log(0,4,1,0,4,7,'z'); s.log(8,4,1,8,4,7,'z'); s.log(0,4,4,8,4,4,'x')
s.toit(prisme(-1,-1,9,9,4,[1,1,1,1],axe='z',mat='val_boiserie',rive='val_brique'));
# ---- la descente : trois blocs de large, une marche par bloc
s.g = BAS
for k in range(8):
    z = 5-k
    for x in range(2,7):
        for y in range(-k-2, min(0,-k+4)+1):
            if x in (2,6): s.p(x,y,z,'lunar_stone_bricks' if y > -k-1 else 'cobbled_lunar_stone',force=s.b.get((x,y,z),('',))[0] != 'air')
            elif y > -k:
                if not (z == 0 and y > -2): s.p(x,y,z,'air')
            elif y < -k: s.p(x,y,z,'cobbled_lunar_stone')
    for x in (3,4,5): s.marche(x,-k,z,'val_brique','south')
    if z < 0:
        for x in range(2,7): s.p(x,-k+4,z,'lunar_stone_bricks')
for x in (3,4,5): s.p(x,-7,-2,s.b[x,-7,-2][0]); s.p(x,-1,0,'lunar_stone_bricks')
for x in (3,4,5):
    for y in (-6,-5,-4): s.p(x,y,-2,'air')
# garde-corps autour de la trémie
s.g = BAS
for z in range(1,6): s.p(2,1,z,'jade_fence'); s.p(6,1,z,'jade_fence')
# ---- étais, lampes
for z in (-9,-3): cadre(0,z,'x',3,h=4) if 0 else None
for x in (2,6):
    s.log(x,-7,-9,x,-5,-9); s.log(x,-7,-3,x,-5,-3); s.log(x,-4,-9,x,-4,-3,'z')
for x,z in ((2,-8),(6,-8),(2,-4),(6,-4)): s.lampe(x,-5,z)
s.p(4,-1,-2,'air') if 0 else None
for z in (-12,-15,-18): s.log(3,-5,z,5,-5,z,'x') if 0 else s.log(2,-7,z,2,-5,z) or s.log(6,-7,z,6,-5,z) or s.log(2,-4,z,6,-4,z,'x') or s.lampe(4,-5,z)
for x in (-3,-7): s.log(x,-7,-8,x,-5,-8); s.log(x,-7,-4,x,-5,-4); s.log(x,-4,-8,x,-4,-4,'z'); s.lampe(x,-5,-6)
for x in (11,15): s.log(x,-7,-8,x,-5,-8); s.log(x,-7,-4,x,-5,-4); s.log(x,-4,-8,x,-4,-4,'z'); s.lampe(x,-5,-6)
# fronts de taille : un minerai par galerie
for x in (3,4,5):
    for y in (-7,-6,-5): s.p(x,y,-21,'selenite')
s.pose((3,-7,-20,'selenite'),(5,-7,-20,'selenite'),(5,-6,-20,'selenite'))
for z in (-7,-6,-5):
    for y in (-7,-6,-5): s.p(-11,y,z,'lunar_silver_ore' if (z+y)%2 else 'lunar_stone'); s.p(18,y,z,'lunar_coal_ore' if (z+y)%2 else 'cobbled_lunar_stone')
s.pose((-10,-7,-7,'cobbled_lunar_stone'),(17,-7,-5,'lunar_coal_block'),(17,-7,-7,'cobbled_lunar_stone'))
# matériel
s.pose((0,-7,-9,'val_caisse'),(1,-7,-9,'val_caisse'),(0,-6,-9,'val_caisse'),(0,-7,-3,'val_tonneau'),(8,-7,-9,'val_tonneau'),(8,-7,-8,'val_caisse'),(8,-7,-3,'val_caisse'),(7,-7,-3,'lunar_coal_block'))
s.meuble(0,-7,-7,'val_banc','east') if 0 else None; s.meuble(1,-7,-3,'val_banc','north') 
s.coffre(-10,-7,-5,'east','mine'); s.coffre(3,-7,-19,'east','mine') if 0 else s.coffre(5,-7,-19,'west','mine')
s.pnj(15,-7,-6,'val_habitant_jade',-90); s.pnj(4,-7,-7,'val_habitant_turquoise_echarpe',20)
# les bêtes des grottes du Val : des papillons aux lianes, un mousselet sur la mousse
for x,z,n in ((2,-6,2),(6,-6,1),(-5,-7,1)):
    for i in range(1,n+1): s.p(x,-4-i,z,'jade_vines',tip=i == n)
s.log(-5,-4,-7,-5,-4,-5,'z'); s.pnj(3,-5,-6,'papillon_des_voutes',90,'papillon.vol',.3); s.pnj(5,-5,-5,'papillon_des_voutes',200,'papillon.vol',.7)
for x in (-9,-8,-7): s.p(x,-8,-7,'bloc_mousse_douce')
s.p(-9,-7,-7,'jade_fern'); s.pnj(-8,-7,-7,'mousselet_des_corniches',60,'mousselet.pature',.6)
# abri : outils et treuil
s.g = BAS; s.pose((1,1,1,'val_caisse'),(1,1,2,'val_tonneau'),(7,1,1,'val_caisse'),(7,2,1,'val_caisse'),(1,1,7,'val_tonneau'),(7,1,7,'val_caisse')); s.lampe(2,3,4); s.lampe(6,3,4)
s.g = ETAGE; s.boite(4,3,4,4,3,4,'jade_fence'); s.p(4,2,4,'val_caisse') if 0 else s.lampe(4,2,4) if 0 else None; s.b.pop((4,3,4),None)
# carreau de la mine
s.g = JARDIN; s.pose((-2,1,2,'cobbled_lunar_stone'),(-2,1,3,'cobbled_lunar_stone'),(-3,1,3,'lunar_stone'),(-2,2,3,'cobbled_lunar_stone'),(-3,1,4,'cobbled_lunar_stone'),(-2,1,4,'lunar_stone'),(10,1,3,'val_caisse'),(10,1,4,'val_caisse'),(10,1,5,'lunar_coal_block'),(11,1,4,'val_caisse'),(10,2,4,'val_tonneau'))
s.potence(1,11,'east'); s.potence(7,11,'west'); s.meuble(10,1,8,'val_banc','south'); s.fleurs([(-1,8,'jade_fern'),(9,8,'starpetal'),(-1,-2,'jade_fern'),(9,-2,'moonbloom')])
for x in range(2,7): s.p(x,0,9,'cobbled_lunar_stone')
MINERAIS = True
# les minerais restent rares (Alexandre : le joueur doit miner, pas tout trouver dans les murs ; jamais de minerai en décor) : un sur quatre
_r = random.Random(7); _n = {}
for _q in sorted(s.b):
    _e = s.b[_q][0].split('[')[0]
    if _e.endswith('_ore'):
        _n[_e] = _n.get(_e, _r.randrange(4))+1
        if _n[_e] % 4: s.b[_q] = ('lunar_stone', s.b[_q][1])
BAT = s.fini(); PARCELLE = (-6,-4,14,12); LIMITES = (-12,-22,19,14); DEPART = (4,1,14); CENTRE = (4,-4); RECUL = 40
rue = rue([(4,10)], PARCELLE)
SITES = [dict(nom='Flanc de colline', naturel=lambda p: lambda x,z: max(0,-.45*(z+4))+.7*math.sin(x*.2), arbres=lambda p: ((p[2]+7,p[1]+6,6),(p[0]-7,p[1]+1,7))), plan_plat := dict(nom='Plat', naturel=lambda p: lambda x,z: .8*math.sin(x*.16+1), arbres=lambda p: ())]
DEDANS = []; OUVERT = [(0,1,0,8,9,8),(0,-7,-9,8,-4,-3),(3,-7,-20,5,-5,-10),(-10,-7,-7,-1,-5,-5),(9,-7,-7,17,-5,-5),(3,-7,-2,5,0,5)]; BAIES = []
PIECES = {'abri': (4,1,7), 'salle du fond': (4,-7,-6), 'grande galerie': (4,-7,-18), 'galerie ouest': (-8,-7,-6), 'galerie est': (14,-7,-6)}; BUTS = {}
