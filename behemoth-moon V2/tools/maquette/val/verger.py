"""Verger de jade : jeunes arbres en rangs, une échelle de lumière le soir."""
from val.champs import *
s = Maison(607); s.g = JARDIN
for x in (2,7,12):
    for z in (2,7):
        s.log(x,1,z,x,4,z); s.p(x,0,z,'selenian_grass_block')
        for i in range(-2,3):
            for j in range(3,7):
                for k in range(-2,3):
                    if math.hypot(i,(j-4.6)*1.2,k) < 2.4 and (x+i,j,z+k) not in s.b: s.p(x+i,j,z+k,'jade_blossom_leaves' if s.R.random() < .25 else 'jade_leaves')
s.meuble(5,1,9,'val_banc','south'); s.p(9,1,9,'val_caisse'); s.p(10,1,9,'val_tonneau'); s.p(9,2,9,'val_vase'); s.fleurs([(4,4,'jade_bell'),(9,5,'starpetal'),(5,1,'jade_fern'),(10,3,'moonbloom'),(0,6,'jade_fern')])
globals().update(module_champ(s, 14, 9, 'Verger de jade')); ENCLOS = {}
PIECES = {'allée': (4,1,5)}; DEPART = (5,1,12)
