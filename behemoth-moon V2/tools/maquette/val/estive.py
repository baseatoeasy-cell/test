"""Bergerie d'alpage : une cabane de pierre et son enclos, loin des villages."""
from val.petites import *
s = Maison(757)
s.corps(0,0,6,6,1,bas=s.pierre,pot=[(0,6),(6,6)],sol='val_pave')
s.toit(prisme(-1,-1,7,7,3,[1,1,1,1],axe='z',mat='val_ecaille',rive='val_pierre'))
s.g = BAS; s.entree(3,1,6,'south'); s.fenetre(6,2,3,'east'); s.fenetre(0,2,2,'west',volets=False); s.foyer(3,0,'south'); s.boite(2,1,-1,4,3,-1,s.pierre); s.cheminee(3,-1,4,9,mat=s.pierre)
s.g = BAS; s.log(1,4,3,5,4,3,'x'); s.lampe(3,3,3); s.lit(5,1,2,'north'); s.meuble(1,1,1,'val_buffet','south'); s.p(1,2,1,'val_vase'); s.tablee(1,1,4,'east',('south',)); s.coffre(5,1,5,'west','patre'); s.etagere(5,3,5,'north','bocaux') if 0 else None
s.meuble(3,1,2,'val_tapis_jardin','south')
s.g = JARDIN; s.cloture(8,-2,20,9,sauf=[(8,4)]); s.portillon(8,4,'west',False)
s.eau(16,-1+1,18,1); s.pose((9,1,-1,'bloc_frondes_sechees'),(10,1,-1,'bloc_frondes_sechees'),(9,2,-1,'bloc_frondes_sechees'))
# un toit de branches pour les bêtes
for x,z in ((10,6),(15,6),(10,8),(15,8)): s.boite(x,1,z,x,2,z,'jade_fence')
s.g = TOIT
for x in range(9,17):
    for z in range(5,10): s.p(x,3,z,'jade_slab',type='bottom') if z != 7 else s.p(x,3,z,'jade_planks')
s.g = JARDIN; s.lampe(12,2,7)
s.pnj(12,1,2,'valcorne_male',200,'broute',.4); s.pnj(15,1,3,'valcorne_femelle',80,'repos',.6); s.pnj(12,1,8,'valcorne_femelle',-90,'repos',.1) if 0 else s.pnj(18,1,5,'valcorne_femelle',-40,'broute',1.2); s.pnj(16,1,4,'valcorne_petit',60,'repos',.2)
s.pnj(6,1,8,'val_habitant_jade_echarpe',-60,'repos',.4)
s.meuble(5,1,7,'val_banc','south'); s.log(-1,1,1,-1,1,4,'z'); s.log(-1,2,2,-1,2,3,'z'); s.p(1,1,7,'val_tonneau')
for x,z in ((8,-2),(20,-2),(20,9),(8,9)): s.p(x,2,z,'firefly_jar',hanging=False)
s.fleurs([(0,7,'jade_fern'),(-1,6,'starpetal'),(7,1,'jade_fern'),(7,0,'dawn_tulip'),(-1,5,'jade_fern'),(6,9,'lunar_lily')])
s.garnir(1,1,5,5,1,'cuisine',.5)
globals().update(petite(s, 'Bergerie d’alpage', fiche("Un berger, seul toute la belle saison avec ses Valcornes. Il redescend pour le marché.",
  "son lit est sous la fenêtre qui donne sur l’enclos : il compte les bêtes sans se lever.", "il appelait la vieille femelle, qui fait semblant de ne pas entendre.",
  "les bêtes sauvages du Val rôdent la nuit : l’enclos reste fermé et éclairé."),
  (-3,-4,22,11), (3,1,13), DEDANS=[(0,0,0,6,8,6)], OUVERT=[(9,1,5,16,3,9)], PIECES={'cabane': (3,1,4)}, BUTS={'porte': (3,1,6), 'enclos': (10,1,3), 'abri des bêtes': (13,1,7)}, ENCLOS={'enclos': (10,1,3)}, rue=sentier([(7,4),(3,8),(3,10)],(-3,-4,22,11))))
