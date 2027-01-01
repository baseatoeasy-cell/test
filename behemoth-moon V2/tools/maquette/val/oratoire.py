"""Oratoire de la lune, au bord d'un chemin."""
from val.petites import *
s = Maison(709); s.g = BAS
for x in range(0,7):
    for z in range(0,7): s.p(x,-1,z,'cobbled_lunar_stone'); s.p(x,0,z,'val_pave'); s.p(x,1,z,'val_pierre' if 0 < x < 6 and 0 < z < 6 else 'air')
for x in range(1,6): s.marche(x,1,6,'val_pierre','north'); s.marche(x,1,0,'val_pierre','south')
for z in range(1,6): s.marche(0,1,z,'val_pierre','east'); s.marche(6,1,z,'val_pierre','west')
for x,z,f in ((0,0,'east'),(6,0,'west'),(0,6,'east'),(6,6,'west')): s.marche(x,1,z,'val_pierre',f)
for x,z in ((1,1),(5,1),(1,5),(5,5)): s.p(x,2,z,'val_socle'); s.boite(x,3,z,x,4,z,'val_fut'); s.p(x,5,z,'val_chapiteau')
s.ceinture(1,1,5,5,6); s.g = ETAGE
s.toit(prisme(0,0,6,6,6,[1,1,1],'croupe',mat='val_ecaille',faite=False)); s.perce.add((3,13,3))
top = max(y for (x,y,z) in s.b if (x,z) == (3,3)); s.p(3,top+1,3,'val_fleuron')
# la lune : une rosace dans un mur de pierre claire, face au chemin
s.g = BAS; s.boite(2,2,1,4,5,1,'val_pierre'); s.p(3,4,1,'val_rosace'); s.p(3,3,1,'polished_selenite'); s.p(3,5,1,'polished_selenite'); s.p(2,5,1,'val_brique'); s.p(4,5,1,'val_brique')
s.p(3,2,2,'val_vase'); s.p(2,3,1,'val_liseret_jade') if 0 else None; s.p(2,2,2,'val_vase'); s.p(4,2,2,'val_vase'); s.lampe(3,5,3) if 0 else None
s.log(3,6,2,3,6,4,'z'); s.p(3,5,3,'val_lampe_sel_haute')
# les bocaux de ceux qui sont passés
for x,z in ((2,5),(4,5) if 0 else (1,3),(5,3),(1,2),(5,4)): s.p(x,2,z,'firefly_jar',hanging=False)
s.g = JARDIN
for x,z in ((-1,1),(-1,2),(7,2),(7,4),(-1,5),(2,-1),(5,-1)): s.p(x,1,z,'firefly_jar',hanging=False)
s.meuble(8,1,7,'val_banc','south'); s.meuble(-2,1,7,'val_banc','south')
s.pnj(4,1,8,'val_habitant_ivoire_apparat',170,'repos',.3)
s.fleurs([(-1,3,'moonbloom'),(-1,4,'moonbloom'),(7,1,'moonbloom'),(7,3,'lunar_lily'),(7,5,'moonbloom'),(-1,0,'jade_fern'),(7,0,'jade_fern'),(1,-1,'lunar_lily'),(3,-1,'moonbloom'),(4,-1,'jade_fern'),(1,7,'starpetal'),(5,7,'starpetal')])
globals().update(petite(s, 'Oratoire de la lune', fiche("Personne n’y habite. On s’y arrête avant un long chemin, ou en rentrant.",
  "les bocaux de lucioles. Chacun en pose un pour quelqu’un qui est parti ; la nuit, l’oratoire se voit de loin.", "une vieille Sélénienne vient d’en déposer un, elle n’est pas encore repartie."),
  (-3,-2,9,8), (3,1,10), OUVERT=[(1,1,1,5,9,5)], PIECES={'sous le toit': (3,2,4)}, BUTS={'marches': (3,1,7)}, rue=sentier([(3,7),(3,8)],(-3,-2,9,8))))
