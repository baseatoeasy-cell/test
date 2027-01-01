"""Ponton de pêche, au bord d'une rivière."""
from val.petites import *
s = Maison(769); RIVE = 5
s.g = BAS
# la cabane à filets, sur la berge
s.corps(-6,0,-1,5,1,bas=lambda *a: s.pierre(*a) if a[1] < 2 else 'val_boiserie')
s.toit(prisme(-7,-1,0,6,3,[1,1,1],axe='x',mat='val_ecaille',rive='val_boiserie'))
s.g = BAS; s.entree(-3,1,5,'south'); s.fenetre(-1,2,2,'east',volets=False); s.fenetre(-6,2,2,'west',volets=False); s.p(-5,1,1,'val_tonneau'); s.p(-5,2,1,'val_tonneau'); s.p(-4,1,1,'val_caisse'); s.coffre(-2,1,1,'south','pecheur'); s.log(-4,4,1,-4,4,4,'z'); s.lampe(-4,3,3); s.etagere(-5,3,3,'east','pots'); s.p(-2,1,4,'bloc_frondes_sechees')
# le ponton
s.g = BAS
for x in range(2,14): s.boite(x,0,2,x,0,3,'jade_planks')
s.boite(12,0,1,15,0,4,'jade_planks')
for x in (6,9,12,15):
    for z in ((1,4) if x < 12 else (1,4)):
        s.log(x,-4,z,x,1 if x in (9,15) else 0,z)
for x,z in ((9,1),(15,4)): s.p(x,2,z,'val_lampe_miel')
s.boite(12,1,1,14,1,1,'jade_fence') ; s.p(14,1,4,'val_tonneau'); s.meuble(13,1,3,'val_chaise','south') if 0 else s.meuble(13,1,2,'val_banc','east')
# le poisson qui sèche
s.g = JARDIN; s.boite(2,1,-2,2,3,-2,'jade_fence'); s.boite(-2,1,-2,-2,3,-2,'jade_fence'); s.boite(-1,3,-2,1,3,-2,'jade_fence')
for x in (-1,1): s.etoffe(x,2,-2,'ecru','south',2)
s.log(-7,1,1,-7,1,3,'z'); s.p(0,1,1,'val_caisse'); s.p(0,1,0,'val_tonneau')
s.pnj(12,1,3,'val_pecheur_turquoise',-90,'travail',.6); s.pnj(15,1,3,'echassier_ilun',90,'veille',.4)
for x,z in ((11,-2),(8,7),(17,6),(18,-1),(10,8)): s.p(x,0,z,'val_nenuphar')
s.fleurs([(-7,5,'jade_fern'),(-5,6,'jade_fern'),(3,5,'lunar_lily'),(3,0,'starpetal')])
s.g = BAS; s.garnir(-5,1,-2,4,1,'reserve',.4)
FOND = lambda x,z: (-4 if x > RIVE+1+round(math.sin(z*.4)) else -3) if x >= RIVE+round(math.sin(z*.4)) else None
SITES = [dict(nom='Rivière', naturel=lambda p: lambda x,z: .9*math.sin(z*.2+1), eau=-1, lit=FOND, arbres=lambda p: ((p[0]-6,p[1]+2,7),(p[0]-5,p[3]+4,6)))]
_c = sentier([(1,3),(-1,6),(-3,7)],(-8,-3,16,7))
globals().update(petite(s, 'Ponton de pêche', fiche("Un vieux pêcheur vient là le matin ; il habite un village en aval.",
  "l’Échassier d’Ilun qui attend au bout du ponton. Il a sa part, tous les jours, et ne partage pas.", "la ligne vient de bouger. L’Échassier l’a vu avant lui."),
  (-8,-3,16,7), (-3,1,9), CENTRE=(4,2), RECUL=30, DEDANS=[(-6,0,0,-1,7,5)], PIECES={'cabane à filets': (-3,1,3)}, BUTS={'porte': (-3,1,5), 'ponton': (8,1,2), 'bout du ponton': (12,1,2)},
  rue=lambda h: {k: v for k, v in _c(h).items() if k[0] < RIVE-1}))
