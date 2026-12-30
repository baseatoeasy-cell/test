"""Ferme isolée : la maison, la grange, les champs et la grande table sous l'arbre."""
from val.petites import *
from val.places import grand_arbre
s = Maison(787); mur = lambda *a: s.pierre(*a) if a[1] < 3 else 'val_pierre'
# la maison : salle et chambre
s.corps(0,0,13,7,1,bas=mur,pot=[(0,0),(0,7),(13,0),(13,7),(8,0),(8,7)])
s.g = BAS; s.boite(8,1,1,8,3,6,'val_boiserie'); s.log(8,4,0,8,4,7,'z') if 0 else None
s.toit(prisme(-1,-1,14,8,3,[1,1,1,1],axe='x',mat='val_boiserie',rive='val_brique'),prisme(2,2,6,8,3,[2,1],axe='z',mat='val_boiserie',rive='val_brique',bouts=(False,True)) if 0 else prisme(-1,-1,14,8,3,[1,1,1,1],axe='x',mat='val_boiserie',rive='val_brique'))
s.g = BAS; s.entree(4,1,7,'south'); s.entree(8,1,4,'west',haut=False); s.fenetre(2,2,7,'south',bac='dawn_tulip'); s.fenetre(6,2,7,'south',bac='jade_fern'); s.fenetre(11,2,7,'south',bac='dawn_tulip'); s.fenetre(3,2,0,'north'); s.fenetre(11,2,0,'north'); s.fenetre(13,2,3,'east')
s.foyer(0,3,'east'); s.boite(-1,1,2,-1,3,4,s.pierre); s.cheminee(-1,3,4,10,mat=s.pierre)
s.g = BAS; s.log(4,4,1,4,4,6,'z'); s.lampe(4,3,3); s.log(11,4,1,11,4,6,'z'); s.lampe(11,3,4)
s.tablee(4,1,4,'south',('west','east','north')); s.meuble(6,1,1,'fourneau_auberge','south'); s.meuble(5,1,1,'billot_auberge','south'); s.etagere(6,3,1,'south','vaisselle'); s.p(7,1,1,'grainier_ilun',facing='south') if 0 else None
s.lit(12,1,1,'north') if 0 else s.lit(12,1,2,'north'); s.lit(11,1,2,'north') if 0 else s.lit(10,1,2,'north'); s.lit(12,1,6,'east'); s.meuble(9,1,6,'val_archives','north') if 0 else None; s.meuble(11,1,3,'val_tapis_ilun','south')
s.meuble(2,1,3,'val_tapis_jardin','east')
# la grange, ouverte au sud
s.g = BAS; s.murs(17,0,25,8,1,4,mur,[(17,0),(25,0),(17,8),(25,8),(21,0)],'val_pave'); s.vide(18,1,8,24,4,8); s.boite(17,0,8,25,0,8,'val_pave'); s.log(17,4,8,25,4,8,'x'); s.log(21,1,8,21,3,8); s.vide(17,1,6,17,2,6); s.p(17,0,6,'val_pave')
s.toit(prisme(16,-1,26,9,4,[1,1,1,1,1],axe='x',mat='val_boiserie',rive='val_tuile'))
s.g = BAS; s.fenetre(25,3,4,'east',volets=False); s.fenetre(19,3,0,'north',volets=False); s.fenetre(23,3,0,'north',volets=False)
s.p(19,1,1,'grainier_ilun',facing='south'); s.pose((22,1,1,'bloc_frondes_sechees'),(23,1,1,'bloc_frondes_sechees'),(24,1,1,'bloc_frondes_sechees'),(23,2,1,'bloc_frondes_sechees'),(24,2,1,'bloc_frondes_sechees'),(24,1,2,'bloc_frondes_sechees'),(18,1,3,'val_tonneau'),(18,1,4,'val_tonneau'),(18,2,3,'val_caisse'),(24,1,6,'val_caisse'),(24,1,5,'val_tonneau'))
s.log(21,5,1,21,5,7,'z'); s.lampe(21,4,3); s.pnj(19,1,2,'val_cultivateur_jade',180,'travail',.5); s.pnj(23,1,5,'valcorne_femelle',200,'repos',.3)
# les champs, fermés, chacun son portillon
s.g = JARDIN; s.cloture(12,12,26,21,sauf=[(19,12)]); s.portillon(19,12,'north',False)
s.semis(13,13,18,20,lambda x,z: f'orge_ilun_culture[age={s.R.choice([5,6,7,7])}]'); s.semis(20,13,25,20,lambda x,z: f'navet_nacre_culture[age={s.R.choice([2,3,3])}]')
for z in range(13,21): s.p(19,0,z,'selenian_path'); s.b.pop((19,1,z),None)
for x in (16,22):
    for z in range(14,20): s.p(x,0,z,'eau'); s.p(x,-1,z,'selenian_soil'); s.b.pop((x,1,z),None)
for x,z in ((12,12),(26,12),(12,21),(26,21)): s.p(x,2,z,'val_lampe_miel')
# la grande table sous l'arbre : toujours une place de plus
grand_arbre(s,-5,14,1,9,5); elaguer(s); s.g = JARDIN
for x in range(-1,4): s.meuble(x,1,15,'val_table','south'); s.p(x,2,15,'val_service',facing='south') if x%2 == 0 else s.p(x,2,15,'val_lampe_miel') if x == 1 else None
for x in range(-1,4): s.meuble(x,1,16,'val_chaise','north'); s.meuble(x,1,14,'val_chaise','south')
s.pnj(5,1,13,'val_habitant_ivoire_apparat',60,'repos',.2); s.pnj(6,1,10,'val_enfant_jade',-150,'repos',.7)
s.meuble(6,1,8,'val_banc','south') if 0 else None; s.p(1,1,9,'val_tonneau'); s.potence(8,10,'west'); s.p(4,1,8,'val_passage',facing='south')
s.log(-1,1,5,-1,1,7,'z'); s.log(-1,2,5,-1,2,6,'z')
s.fleurs([(0,8,'jade_fern'),(9,8,'jade_bell'),(13,8,'jade_fern'),(15,2,'jade_fern'),(15,4,'starpetal'),(-2,1,'jade_fern'),(27,3,'jade_fern'),(27,5,'dawn_tulip')])
s.garnir(1,1,7,6,1,'cuisine',.6); s.garnir(9,1,12,6,1,coffre='cultivateur'); s.garnir(9,1,12,6,1,'chambre',.6)
globals().update(petite(s, 'Ferme isolée', fiche("Un couple de cultivateurs et leur enfant, à une journée de marche du village.",
  "la grande table sous l’arbre. Elle est mise pour dix, ils sont trois : celui qui passe s’assoit.", "l’enfant courait prévenir que quelqu’un arrive par le chemin."),
  (-11,-3,28,23), (6,1,25), METIER='cultivateur', DEDANS=[(0,0,0,13,9,7)], OUVERT=[(17,0,0,25,11,8)], PIECES={'salle': (2,1,5), 'chambre': (10,1,4)}, BUTS={'porte': (4,1,7), 'grange': (21,1,5), 'champ': (19,1,17), 'grande table': (4,1,17)}, ENCLOS={'champ': (19,1,17)},
  rue=sentier([(19,11),(12,10),(5,10),(6,18),(6,23)],(-11,-3,28,23))))
