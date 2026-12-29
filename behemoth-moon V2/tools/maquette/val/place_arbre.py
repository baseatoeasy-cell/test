"""Place au grand arbre : un arbre de jade deux fois centenaire, un banc rond, des lampes dans les branches."""
from val.places import *
s = Maison(505); s.g = BAS; rond(s, 10)
for x in range(-4,6):
    for z in range(-4,6):
        d = math.hypot(x-.5,z-.5)
        if d < 3: s.p(x,0,z,'selenian_grass_block')
        elif d < 4.1: s.p(x,0,z,'val_liseret_jade')
grand_arbre(s, 0,0,1,11,6)
s.g = JARDIN
for x in (0,1): s.meuble(x,1,-3,'val_banc','north'); s.meuble(x,1,4,'val_banc','south')
for z in (0,1): s.meuble(-3,1,z,'val_banc','west'); s.meuble(4,1,z,'val_banc','east')
for x,z in ((-2,-2),(3,-2),(-2,3),(3,3)): s.p(x,0,z,'selenian_grass_block'); s.p(x,1,z,'jade_bell')
for sx,sz in ((-7,-6),(8,-6),(-7,7),(8,7)): lampadaire(s, sx, sz)
etal(s, -8,1,'east',('val_ecaille','val_pierre'),['melon_lanterne','val_vase','bloc_mousse_douce'])
s.pnj(-9,1,1,'val_habitant_ivoire',-90); s.pnj(3,1,6,'val_enfant_jade',200); s.pnj(6,1,1,'val_habitant_jade',90); s.pnj(2,1,-5,'val_habitant_turquoise_echarpe',190)
globals().update(module_place(s, 10, 'Place au grand arbre', "Le plus vieil arbre du village. Les maisons se sont mises autour de lui, pas l’inverse.", "les lianes qui s’allument le soir au-dessus des bancs.", "les anciens viennent de rentrer ; le banc est encore chaud.", {'place': (0,1,7), 'étal': (-6,1,1)}))
