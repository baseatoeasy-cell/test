"""Abri de voyageur : trois murs, un toit, un feu. Il n'appartient à personne."""
from val.petites import *
s = Maison(701)
s.g = BAS; s.murs(0,0,8,5,1,3,s.pierre,'coins','val_pave'); s.boite(0,0,5,8,0,5,'val_pave'); s.vide(1,1,5,7,3,5)
s.boite(0,2,0,8,3,0,'val_boiserie'); s.boite(0,3,1,0,3,4,'val_boiserie'); s.boite(8,3,1,8,3,4,'val_boiserie')
for x,z in ((0,0),(8,0),(0,5),(8,5),(4,0)): s.log(x,1,z,x,3,z)
s.log(1,3,5,7,3,5,'x'); s.log(4,1,5,4,2,5) if 0 else None
s.toit(prisme(-1,-1,9,6,3,[1,1,1,1],axe='x',mat='val_boiserie',rive='val_tuile'))
s.g = BAS; s.fenetre(2,2,0,'north',volets=False); s.fenetre(6,2,0,'north',volets=False)
s.log(4,4,1,4,4,4,'z'); s.lampe(4,3,3)
# deux lits, un coffre où l'on laisse ce qu'on a en trop, le tas de bûches
s.lit(1,1,1,'north'); s.lit(2,1,1,'north'); s.coffre(3,1,1,'south','voyageur'); s.meuble(5,1,1,'val_buffet','south'); s.p(5,2,1,'val_vase'); s.p(6,1,1,'val_tonneau'); s.etagere(5,3,1,'south','bocaux')
s.log(7,1,1,7,1,3,'z'); s.log(7,2,1,7,2,2,'z'); s.meuble(3,1,3,'val_tapis_jardin','south')
# le feu, sous le ciel, et ses bancs
s.g = JARDIN
for x in range(2,7):
    for z in range(7,11):
        if math.hypot(x-4,z-8.6) < 2.6: s.p(x,0,z,'val_pave' if s.R.random() < .6 else 'cobbled_lunar_stone')
s.p(4,1,9,'feu_val',facing='south',lit=True)
s.meuble(2,1,9,'val_banc','east'); s.meuble(6,1,9,'val_banc','west'); s.meuble(4,1,11,'val_banc','north')
s.log(9,1,2,9,1,4,'z'); s.log(9,2,3,9,2,4,'z'); s.p(9,1,1,'val_tonneau'); s.potence(9,8,'west')
s.pnj(3,1,8,'eclaireuse_jade',-140,'repos_calme',.2); s.pnj(-3,1,8,'valcorne_male',-70,'broute',.8)
s.fleurs([(-1,1,'jade_fern'),(-1,3,'starpetal'),(1,6,'dawn_tulip'),(7,6,'jade_fern'),(10,5,'jade_bell'),(0,-1,'jade_fern')])
globals().update(petite(s, 'Abri de voyageur', fiche("Personne : il est à ceux qui passent. Une éclaireuse s’y arrête pour la nuit, son Valcorne broute à côté.",
  "le tas de bûches. Chacun en laisse une pour le suivant, il n’est jamais vide.", "l’éclaireuse venait d’allumer le feu."),
  (-5,-2,11,12), (7,1,14), DEDANS=[], OUVERT=[(0,0,0,8,8,5)], PIECES={'abri': (4,1,4)}, BUTS={'feu': (4,1,7)}, rue=sentier([(5,7),(8,11)],(-5,-2,11,12))))
