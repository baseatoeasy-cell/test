"""Camp de bûcheron."""
from val.petites import *
s = Maison(739)
# la cabane
s.corps(0,0,6,5,1,bas=lambda *a: s.pierre(*a) if a[1] < 2 else 'val_boiserie')
s.toit(prisme(-1,-1,7,6,3,[1,1,1,1],axe='x',mat='val_tuile',rive='val_boiserie'))
s.g = BAS; s.entree(3,1,5,'south'); s.fenetre(1,2,5,'south',bac='jade_fern'); s.fenetre(3,2,0,'north'); s.foyer(0,3,'east'); s.boite(-1,1,2,-1,3,4,s.pierre); s.cheminee(-1,3,4,8,mat=s.pierre)
s.g = BAS; s.log(3,4,1,3,4,4,'z'); s.lampe(3,3,2); s.lit(5,1,1,'north'); s.meuble(4,1,1,'val_buffet','south'); s.p(4,2,1,'val_lampe_miel') if 0 else s.p(4,2,1,'val_vase'); s.coffre(1,1,1,'south','bucheron'); s.etagere(2,3,1,'south','bocaux'); s.meuble(5,1,4,'val_table','west'); s.p(5,2,4,'val_service',facing='west'); s.meuble(4,1,4,'val_chaise','east')
s.meuble(2,1,3,'val_tapis_ilun','east')
# l'auvent de sciage
s.g = BAS; s.boite(8,0,0,13,0,4,lambda *a: s.R.choice(['selenian_path','val_pave','selenian_path']))
for x,z in ((8,0),(13,0),(8,4),(13,4)): s.log(x,1,z,x,3,z)
s.log(8,3,0,13,3,0,'x'); s.log(8,3,4,13,3,4,'x')
s.g = TOIT; s.toit(prisme(7,-1,14,5,3,[1,0,1,0,1,0],'appentis',bas='south',mat='val_boiserie',faite=False) if 0 else prisme(7,-1,14,5,3,[1,1,1,1],axe='x',mat='val_boiserie',rive='val_boiserie'),murs=False)
s.g = BAS; s.log(8,4,2,13,4,2,'x'); s.lampe(10,3,2)
tas(s,9,1,1,1); s.log(9,1,1,12,1,1,'x','stripped_jade_log'); s.log(9,2,1,11,2,1,'x','stripped_jade_log')
s.p(10,1,3,'jade_fence'); s.p(12,1,3,'jade_fence'); s.log(10,2,3,12,2,3,'x')                 # la chèvre et sa bûche
s.g = JARDIN; s.log(15,1,1,15,1,4,'z'); s.log(16,1,1,16,1,4,'z'); s.log(17,1,1,17,1,4,'z'); s.log(15,2,1,15,2,4,'z') if 0 else s.log(16,2,1,16,2,4,'z'); s.boite(8,1,-2,12,1,-2,'jade_planks'); s.boite(8,2,-2,11,2,-2,'jade_planks')
s.p(5,1,8,'jade_log',axis='y'); s.p(4,1,8,'val_caisse') if 0 else None; s.pnj(6,1,9,'val_habitant_turquoise_echarpe',150,'travail',.5) if 0 else s.pnj(6,1,9,'val_habitant_turquoise_echarpe',150,'repos',.5)
# les souches, et le jeune jade à côté de chacune
for x,z,a,b in ((1,10,2,11),(9,9,10,8),(14,9,13,10),(5,13,4,12),(11,13,12,12),(17,12,16,13)):
    s.p(x,0,z,'selenian_soil'); s.p(x,1,z,'jade_log',axis='y'); s.p(a,0,b,'selenian_grass_block'); s.p(a,1,b,'jade_sapling')
s.potence(-1,8,'east')
s.fleurs([(5,6,'jade_fern'),(7,6,'starpetal'),(0,7,'jade_fern'),(-1,5,'jade_fern'),(7,0,'jade_bell')])
s.garnir(1,1,5,4,1,'reserve',.4)
globals().update(petite(s, 'Camp de bûcheron', fiche("Un bûcheron et ses planches. Il descend au village quand la charrette est pleine.",
  "à côté de chaque souche, un jeune jade planté de sa main.", "il a posé sa hache pour regarder si les plants avaient pris."),
  (-3,-4,19,15), (3,1,17), DEDANS=[(0,0,0,6,8,5)], OUVERT=[(8,1,0,13,8,4)], PIECES={'cabane': (3,1,3)}, BUTS={'porte': (3,1,5), 'scierie': (11,1,2) if 0 else (9,1,2), 'souches': (7,1,11)}, rue=sentier([(3,6),(4,10),(3,15)],(-3,-4,19,15))))
