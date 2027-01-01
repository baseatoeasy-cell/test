"""Champ abandonné, avec son cabanon effondré."""
from val.petites import *
s = Maison(733); s.g = JARDIN; L,P = 16,12
for x in range(1,L):
    for z in range(1,P):
        r = s.R.random(); rang_ = z%2
        s.p(x,0,z,'selenian_farmland[moisture=0]' if rang_ and r < .55 else 'selenian_soil' if r < .7 else 'selenian_grass_block')
        q = s.R.random(); t = s.b[x,0,z][0]
        if 'farmland' in t: pass
        elif q < .3: s.p(x,1,z,'selenian_grass')
        elif q < .38: s.p(x,1,z,s.R.choice(['jade_fern','starpetal','moonbloom','jade_fern']))
# ce qu'il reste des piquets : hauteurs inégales, plus aucune barrière
for x,z,h in ((0,0,2),(9,0,2),(L,5,2),(L,P,3),(11,P,2),(4,P,2),(0,P,2),(0,7,3)): s.boite(x,1,z,x,h,z,'jade_fence')
s.log(6,1,0,7,1,0,'x'); s.log(L,1,8,L,1,9,'z')
# le rang encore soigné : terre humide, navets, une lanterne au bout
for x in range(3,11): s.p(x,0,9,'selenian_farmland',moisture=7); s.p(x,1,9,'navet_nacre_culture',age=s.R.choice([2,3,3])); s.p(x,0,10,'selenian_path'); s.b.pop((x,1,10),None)
s.p(2,0,9,'val_pave'); s.p(2,1,9,'val_lampe_miel'); s.p(11,0,9,'val_pave'); s.p(11,1,9,'val_vase')
# épouvantail penché
s.b.pop((7,1,5),None); s.p(7,0,5,'selenian_soil'); s.boite(7,1,5,7,2,5,'jade_fence'); s.p(6,2,5,'jade_fence'); s.p(8,2,5,'jade_fence'); s.p(7,3,5,'bloc_frondes_sechees')
# cabanon : deux murs debout, la moitié du toit au sol
s.g = BAS; X,Z = 11,1
for x in range(X,X+5):
    for z in range(Z,Z+5): s.b.pop((x,1,z),None); s.p(x,0,z,'val_boiserie' if s.R.random() < .65 else 'selenian_grass_block')
s.boite(X,1,Z,X+4,3,Z,'val_boiserie'); s.vide(X+1,3,Z)
for k,h in enumerate((4,3,3,2,1)): s.boite(X+4,1,Z+k,X+4,h,Z+k,'val_boiserie')
for k,h in enumerate((3,1,0,0,2)): s.boite(X,1,Z+k,X,h,Z+k,'val_boiserie') if h else None
s.log(X,1,Z,X,3,Z); s.log(X+4,1,Z,X+4,4,Z); s.log(X,1,Z+4,X,2,Z+4)
s.g = TOIT                                                              # un coin de toit tient encore
for x in range(X+2,X+6): s.marche(x,3,Z-1,'val_tuile','south'); s.marche(x,4,Z,'val_tuile','south') if x > X+2 else None
s.marche(X+4,4,Z+1,'val_tuile','north'); s.marche(X+3,4,Z+1,'val_tuile','north')
s.g = BAS; s.p(X+1,1,Z+2,'val_tuile_dalle',type='bottom'); s.marche(X+2,1,Z+5,'val_tuile','west'); s.p(X+3,1,Z+1,'val_tonneau'); s.p(X+1,1,Z+1,'val_caisse'); s.p(X+3,0,Z+2,'selenian_grass_block'); s.p(X+3,1,Z+2,'jade_fern'); s.p(X+2,0,Z+3,'selenian_grass_block'); s.p(X+2,1,Z+3,'selenian_grass')
s.g = JARDIN; s.pnj(9,1,3,'valcorne_femelle',120,'broute',.4); s.pnj(5,1,3,'valcorne_petit',40,'broute',1.1); s.b.pop((5,1,3+0),None) if 0 else None
globals().update(petite(s, 'Champ abandonné', fiche("Plus personne. La famille est partie ; les Valcornes sauvages ont repris l’herbe.",
  "un seul rang de navets est encore soigné, avec une lanterne au bout. Quelqu’un revient.", "les Valcornes broutaient sans regarder l’épouvantail."),
  (-1,-1,17,13), (6,1,15), PIECES={'le rang': (6,1,10)}, BUTS={'cabanon': (12,1,4)}, rue=sentier([(6,10),(6,13)],(-1,-1,17,13))))
