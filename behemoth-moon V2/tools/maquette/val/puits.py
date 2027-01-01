"""Puits couvert, au milieu de nulle part."""
from val.petites import *
s = Maison(719); s.g = BAS
for x in range(-1,6):
    for z in range(-1,6):
        if (x in (-1,5)) + (z in (-1,5)) < 2: s.p(x,0,z,'val_pave' if s.R.random() < .7 else 'cobbled_lunar_stone')
s.boite(1,-6,1,3,0,3,'lunar_stone_bricks')
for y in range(-5,-1): s.p(2,y,2,'eau')
s.p(2,-1,2,'air'); s.p(2,0,2,'air')
for x in (1,2,3):
    for z in (1,2,3):
        if (x,z) != (2,2): s.p(x,1,z,'val_pierre')
# le toit sur quatre poteaux, le treuil et le seau
for x,z in ((0,0),(4,0),(0,4),(4,4)): s.p(x,1,z,'val_socle'); s.log(x,2,z,x,4,z)
s.ceinture(0,0,4,4,5); s.g = ETAGE; s.toit(prisme(-1,-1,5,5,5,[1,1,2],'croupe',mat='val_tuile',faite=False)); top = max(y for (x,y,z) in s.b if (x,z) == (2,2)); s.perce.add((2,top+1,2)); s.p(2,top+1,2,'val_fleuron')
s.g = BAS; s.log(1,5,2,3,5,2,'x'); s.boite(2,3,2,2,4,2,'jade_fence'); s.p(2,2,2,'val_tonneau'); s.p(1,4,2,'val_lampe_miel_haute') if 0 else s.lampe(3,4,2)
# auge, banc, cruches
s.g = JARDIN; s.bassin(7,0,8,3); s.meuble(2,1,6,'val_banc','south'); s.p(4,1,6,'val_vase'); s.p(0,1,6,'val_tonneau')
s.pnj(6,1,4,'val_enfant_turquoise',100,'repos',.2) if 0 else s.pnj(2,1,-1,'val_habitant_jade',0,'repos',.4); s.pnj(9,1,2,'valcorne_petit',90,'broute',.6)
s.fleurs([(-2,1,'jade_fern'),(-2,3,'dawn_tulip'),(6,4,'jade_fern'),(6,-1,'jade_bell'),(-1,-1,'starpetal'),(-1,5,'jade_fern'),(9,4,'starpetal')])
globals().update(petite(s, 'Puits du chemin', fiche("Personne. Les bêtes le connaissent mieux que les gens.",
  "l’auge, à côté, est plus usée que le puits : on fait boire sa monture avant soi.", "quelqu’un a remonté le seau ; un petit Valcorne n’a pas attendu."),
  (-3,-3,11,8), (6,1,10), OUVERT=[(0,1,0,4,9,4)], PIECES={'margelle': (2,1,0)}, BUTS={'auge': (6,1,2)}, rue=sentier([(5,5),(6,8)],(-3,-3,11,8))))
