"""Place à la halle : un marché couvert, ouvert des quatre côtés, et son puits."""
from val.places import *
s = Maison(507); s.g = BAS; rond(s, 11)
X0,Z0,X1,Z1 = -6,-9,6,-1
for x in (X0,-2,2,X1):
    for z in (Z0,-5,Z1):
        if x in (X0,X1) or z in (Z0,Z1): s.p(x,0,z,'val_appareil'); s.p(x,1,z,'val_socle'); s.log(x,2,z,x,4,z)
s.g = ETAGE; s.ceinture(X0,Z0,X1,Z1,5)
for x in (X0,X1):
    for z in range(Z0,Z1+1): s.colonnes[x,z] = 'val_boiserie'
s.toit(prisme(X0-1,Z0-1,X1+1,Z1+1,5,[1,1,1,1,2],axe='x',mat='val_tuile',rive='val_boiserie'))
s.log(X0,5,-5,X1,5,-5,'x')
for x in (-4,0,4): s.lampe(x,4,-5)
s.g = BAS
for x,b in ((-5,['melon_lanterne','val_vase']),(-1,['bloc_mousse_douce','val_lampe_miel']),(3,['bloc_frondes_sechees','melon_lanterne'])):
    for k in (0,1): s.p(x+k,1,-7,'val_caisse' if k else 'val_tonneau'); s.p(x+k,2,-7,b[k])
for x in (-4,1,4): s.meuble(x,1,-3,'val_table','south'); s.p(x,2,-3,'val_vase' if x == 1 else 'val_service[facing=south]' if x < 0 else 'melon_lanterne')
s.p(5,1,-8,'val_tonneau'); s.p(5,1,-7,'val_tonneau'); s.p(5,2,-8,'val_caisse'); s.p(-5,1,-8,'val_caisse')
# le puits
s.boite(-1,-3,5,1,0,7,'lunar_stone_bricks'); s.p(0,-2,6,'eau'); s.p(0,-1,6,'eau'); s.p(0,0,6,'eau')
for x in (-1,0,1):
    for z in (5,6,7):
        if (x,z) != (0,6): s.p(x,1,z,'val_appareil')
for x in (-1,1): s.boite(x,2,6,x,3,6,'jade_fence')
for x in (-1,0,1): s.p(x,4,6,'val_tuile_dalle',type='bottom')
s.p(0,3,6,'jade_fence')
s.g = JARDIN
for x,z in ((-7,5),(7,5),(-8,-4),(8,-4)): lampadaire(s, x, z)
for x in (-5,5): s.meuble(x,1,3,'val_banc','south'); massif(s, *( (x-1,8,x,8) if x < 0 else (x,8,x+1,8)))
s.pnj(-4,1,-8,'val_habitant_jade',0); s.pnj(0,1,-8,'val_habitant_turquoise',0); s.pnj(-3,1,-5,'val_habitant_ivoire_echarpe',200); s.pnj(3,1,5,'val_habitant_ivoire',250); s.pnj(4,1,0,'val_enfant_turquoise',120)
globals().update(module_place(s, 11, 'Place à la halle', "Le marché du bourg. Chacun y a sa place, et personne ne l’a jamais écrite nulle part.", "la halle ouverte des quatre côtés, éclairée tard le soir.", "le dernier melon-lanterne vient d’être vendu.", {'halle': (0,1,-5), 'place': (4,1,6)}))
