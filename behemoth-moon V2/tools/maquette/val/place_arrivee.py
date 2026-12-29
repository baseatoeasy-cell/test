"""Place du village d'arrivée : l'autel, tel que le mod le bâtit, au centre d'une grande place ronde."""
from val.places import *
s = Maison(501); s.g = BAS; rond(s, 14)
# l'autel : mêmes blocs, mêmes hauteurs que BifrostTravel.buildAltar ; le ciel reste libre au-dessus
for x in range(-2,3):
    for z in range(-2,3): s.p(x,0,z,'polished_selenite'); s.p(x,-1,z,'lunar_stone')
for x in (-2,2):
    for z in (-2,2): s.boite(x,1,z,x,2,z,'selenite_pillar[axis=y]'); s.p(x,3,z,'selenite')
s.p(0,1,0,'selenian_altar',awake=True)
for x in range(-4,5):
    for z in range(-4,5):
        if 3.3 < math.hypot(x,z) < 4.6: s.p(x,0,z,'val_liseret_jade')
s.g = JARDIN
for sx in (-1,1):
    for sz in (-1,1):                                                   # quatre massifs en quart de cercle, leurs bancs et leurs lampes
        for x in range(4,9):
            for z in range(4,9):
                if 7.2 < math.hypot(x,z) < 9.6: s.p(sx*x,0,sz*z,'selenian_grass_block'); s.p(sx*x,1,sz*z,s.R.choice(['jade_bell','moonbloom','dawn_tulip','starpetal','selenite_rose']))
        lampadaire(s, sx*4, sz*9); lampadaire(s, sx*9, sz*4); s.meuble(sx*5,1,sz*4,'val_banc','north' if sz > 0 else 'south'); s.meuble(sx*4,1,sz*4,'val_banc','north' if sz > 0 else 'south')


s.pnj(8,1,-7,'val_habitant_ivoire',-90); s.pnj(3,1,6,'val_enfant_jade',200); s.pnj(4,1,7,'val_enfant_ivoire',30); s.pnj(-4,1,-7,'lancier_ivoire',160)
globals().update(module_place(s, 14, 'Place de l’autel', "Le premier endroit que voit un joueur en arrivant sur Béhémoon : il descend dans la lumière, au milieu du village.", "l’autel du mod, inchangé, et le ciel libre au-dessus de lui.", "les étals ont tourné leur toile vers la lumière ; on attend quelqu’un.", {'place': (0,1,5), 'pied de l’autel': (1,1,1)}))
