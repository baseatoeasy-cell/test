"""Cabane d'éclaireuse dans un jade géant. On monte en tournant autour du tronc."""
from val.petites import *
from val.places import grand_arbre
s = Maison(761); F = 8                                                  # le plancher
s.g = ETAGE
for x in range(-5,7):
    for z in range(-5,7):
        if (x in (-5,6)) + (z in (-5,6)) + ((x,z) in ((-4,-5),(-5,-4),(5,-5),(6,-4),(-5,5),(-4,6),(6,5),(5,6))) < 2 and (x,z) not in ((0,0),(1,0),(0,1),(1,1)) and math.hypot(x-.5,z-.5) < 7.2: s.p(x,F,z,'jade_planks' if s.R.random() < .7 else 'val_boiserie')
# les poutres qui portent le plancher, tenues au tronc par des jambes de force
s.g = BAS
for a in (0,1):
    s.log(-5,F-1,a,-2,F-1,a,'x') if 0 else None
    s.log(3,F-1,a,6,F-1,a,'x'); s.log(a,F-1,3,a,F-1,6,'z')
s.log(-4,F-1,1,-3,F-1,1,'x'); s.log(1,F-1,-4,1,F-1,-3,'z')
# escalier : un tour complet
def pas(x,y,z,f): s.vide(x,y,z,x,y+3,z); s.marche(x,y,z,'val_boiserie',f); s.marche(x,y-1,z,'val_boiserie',OPP[f],True) if y > 1 else None
def plat(x,y,z): s.vide(x,y,z,x,y+3,z); s.p(x,y,z,'val_boiserie')
s.g = BAS; pas(0,1,2,'east'); pas(1,2,2,'east'); plat(2,2,2); pas(2,3,1,'north'); pas(2,4,0,'north'); plat(2,4,-1); pas(1,5,-1,'west'); pas(0,6,-1,'west'); plat(-1,6,-1); pas(-1,7,0,'south'); pas(-1,8,1,'south')
s.g = ETAGE; s.p(-1,F,2,'val_boiserie'); s.p(0,F,2,'jade_planks'); s.p(1,F,2,'jade_planks'); s.p(2,F,2,'jade_planks')
for x,z in ((2,1),(2,0)): s.p(x,F,z,'jade_planks')
s.p(2,F,-1,'jade_planks')
s.g = BAS
for x,y,z in ((0,1,3),(1,2,3),(2,3,3),(3,3,2),(3,4,1),(3,5,0),(3,5,-1),(2,5,-2),(1,6,-2),(0,7,-2)): s.p(x,y,z,'jade_fence')          # main courante
for x,y,z in ((2,2,3),(3,2,2),(3,3,1),(3,4,0),(3,4,-1),(2,4,-2),(1,5,-2),(0,6,-2),(1,1,3)): s.p(x,y,z,'jade_fence')
s.b.pop((0,1,3),None)
s.g = ETAGE
for x,z in ((1,-2),(0,-2),(-1,-2),(-2,-1),(-2,0),(2,-1)): s.p(x,F+1,z,'jade_fence')
s.p(-2,F+1,-2,'jade_fence')
# la cabane : un seul toit qui descend, à l'est du tronc
s.g = ETAGE; s.murs(3,1,7 if 0 else 6,5,F+1,F+3,lambda *a: 'val_boiserie' if a[1] < F+3 else 'jade_planks','coins',fondation=False); s.boite(3,F,1,6,F,5,'val_boiserie')
s.toit(prisme(2,0,7,6,F+3,[1,1,1],axe='z',mat='val_tuile',rive='val_boiserie'))
s.g = ETAGE; s.entree(4,F+1,5,'south') if 0 else s.entree(3,F+1,3,'west',haut=False); s.fenetre(6,F+2,3,'east',volets=False); s.fenetre(5,F+2,1,'north',volets=False); s.fenetre(4,F+2,5,'south',volets=False)
s.lit(5,F+1,2,'north') if 0 else s.lit(5,F+1,4,'south'); s.coffre(5,F+1,2,'west','eclaireuse'); s.lampe(4,F+3,3) if 0 else None; s.log(4,F+4,2,4,F+4,4,'z'); s.lampe(4,F+3,4); s.meuble(4,F+1,2,'val_archives','south')
# garde-corps, table des relevés, le bol
bord = [(x,z) for (x,y,z) in list(s.b) if y == F and any((x+a,F,z+b) not in s.b for a,b in ((1,0),(-1,0),(0,1),(0,-1)))]
for x,z in bord:
    if (x,F+1,z) not in s.b and max(abs(x-.5),abs(z-.5)) > 3 and not (3 <= x <= 6 and 1 <= z <= 5): s.p(x,F+1,z,'jade_fence')
s.meuble(-3,F+1,3,'val_table','south'); s.p(-3,F+2,3,'val_lampe_miel'); s.meuble(-3,F+1,4,'val_chaise','north'); s.p(-4,F+1,1,'val_tonneau'); s.p(-4,F+2,1,'val_service',facing='east')
s.pnj(-1,F+1,4,'eclaireuse_ivoire',30,'repos_calme',.3); s.pnj(-5+1,F+1,-2,'plieur_de_cime',-90,'perche',.3); s.p(-4,F+1,-2,'val_caisse') if 0 else None
_a = dict(s.b); grand_arbre(s,0,0,1,20,7); s.b.update(_a); elaguer(s); s.perce |= set(s.b)-set(_a)
s.g = JARDIN; s.meuble(4,1,5,'val_banc','south'); s.p(3,1,5,'val_tonneau'); s.p(-1,1,3,'val_lampe_miel') if 0 else s.potence(-2,4,'east')
s.fleurs([(-3,1,'jade_fern'),(-3,-1,'moonbloom'),(4,-2,'jade_fern'),(5,2,'starpetal'),(-2,-3,'jade_fern'),(2,5,'dawn_tulip')])
globals().update(petite(s, 'Cabane de l’éclaireuse', fiche("Une éclaireuse du Val. De là-haut elle voit venir la Légion avant le village, et on la voit, elle, très rarement.",
  "le bol posé sur la rambarde n’est pas pour elle : c’est celui d’un Plieur de cime, qui vient tous les soirs.", "elle notait un feu au loin ; le Plieur attend, le bol est vide."),
  (-7,-7,8,8), (0,1,10), CENTRE=(0,0), DEDANS=[(3,F,1,6,F+7,5)], TERRASSES=[(-5,0,-5,6,F+3,6)], PIECES={'plancher': (-2,F+1,2), 'cabane': (4,F+1,3)}, BUTS={'pied de l’escalier': (-1,1,2)}, rue=sentier([(-1,3),(0,7)],(-7,-7,8,8))))
