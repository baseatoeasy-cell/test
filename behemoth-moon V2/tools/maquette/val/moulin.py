"""Moulin à vent où l'on moud l'orge d'Ilun."""
from val.petites import *
s = Maison(751); T = 6; bas = s.pierre
haut = lambda *a: 'val_pierre' if a[1] < 9 or s.R.random() < .6 else 'val_brique'
s.corps(0,0,T,T,3,bas=bas,haut=haut,pot='coins')
# empattement de pierre
s.g = BAS
for k in range(0,7):
    for x,z,f in ((k,-1,'south'),(-1,k,'east'),(T+1,k,'west')): s.marche(x,1,z,'val_pierre',f)
for x in (0,1,5,6): s.marche(x,1,T+1,'val_pierre','north')
s.g = ETAGE; s.toit(prisme(-1,-1,T+1,T+1,11,[1,1,2,2],'croupe',mat='val_tuile',faite=False)); top = max(y for (x,y,z) in s.b if (x,z) == (3,3)); s.p(3,top+1,3,'val_fleuron'); s.perce.add((3,top+1,3))
s.g = BAS; s.entree(3,1,T,'south'); s.fenetre(T,2,3,'east',volets=False); s.fenetre(0,2,3,'west',volets=False)
s.g = ETAGE; s.fenetre(3,6,0,'north',bac='jade_fern'); s.fenetre(T,6,3,'east',volets=False); s.fenetre(0,6,3,'west',volets=False); s.fenetre(3,10,0,'north',volets=False); s.fenetre(T,10,3,'east',volets=False)
# escaliers tournants
s.g = BAS; s.escalier_L(1,1,'north','east',1); s.g = ETAGE; s.escalier_L(5,5,'south','west',5)
# l'arbre et les ailes, devant la façade sud : un treillis de volets de chaque côté d'un bras
Y,Z = 12,T+2; s.log(3,Y,3,3,Y,Z,'z'); s.perce |= {(3,Y,z) for z in range(3,Z+1)}
for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
    for i in range(1,9):
        x,y = 3+dx*i, Y+dy*i; s.p(x,y,Z,'stripped_jade_log',axis='x' if dx else 'y') if i < 3 else s.p(x,y,Z,'jade_fence')
        if i > 1:
            for k in (1,2) if i > 2 else (1,):
                q = (x-dy*k, y+dx*k)                                    # la toile est toujours du même côté du bras : le moulin tourne
                s.p(*q,Z,'val_etoffe',couleur='ecru',facing='south',partie='milieu') if 0 else s.p(*q,Z,'jade_trapdoor',facing='south',half='bottom',open=True)
s.g = ETAGE
# rez-de-chaussée : le grain et la vente
s.g = BAS; s.lampe(3,3,4); s.p(5,1,5,'val_caisse'); s.p(5,2,5,'val_caisse'); s.p(5,1,4,'val_tonneau'); s.p(1,1,5,'val_tonneau'); s.coffre(5,1,2,'west','moulin')
# premier : la meule, sous son arbre
s.g = ETAGE; s.log(3,6,3,3,11,3); s.p(3,5,3,'polished_lunar_stone'); s.lampe(4,7,4) if 0 else s.lampe(2,7,3); s.p(1,5,5,'bloc_frondes_sechees') if 0 else s.p(1,5,5,'val_caisse'); s.p(1,5,4,'val_tonneau')
s.p(3,8,3,'polished_lunar_stone')
# second : les engrenages, le lit du meunier
s.lit(1,9,1,'north') if 0 else s.lit(1,9,2,'north'); s.meuble(2,9,1,'val_buffet','south'); s.p(2,10,1,'val_lampe_miel'); s.meuble(5,9,1,'val_archives','west'); s.log(3,9,3,3,10,3) if 0 else None
s.g = JARDIN; s.pnj(5,1,9,'val_habitant_ivoire_echarpe',-20,'repos',.6); s.p(-2,1,3,'val_tonneau') if 0 else s.p(8,1,6,'val_caisse'); s.p(8,1,5,'val_caisse'); s.p(8,2,5,'val_tonneau'); s.meuble(-1,1,8,'val_banc','south')
s.semis(-9,1,-4,8,lambda x,z: f'orge_ilun_culture[age={s.R.choice([5,6,7,7])}]')
for z in range(1,9): s.p(-7,0,z,'selenian_path'); s.b.pop((-7,1,z),None)
s.fleurs([(-2,1,'jade_fern'),(-2,5,'dawn_tulip'),(8,2,'jade_fern'),(2,-2,'starpetal'),(5,-2,'jade_fern'),(9,8,'jade_bell')])
s.garnir(1,1,5,5,5,'reserve',.5); s.garnir(1,1,5,5,9,'chambre',.5)
globals().update(petite(s, 'Moulin d’Ilun', fiche("Un meunier seul, un peu sourd à force. Les fermes des environs lui portent leur orge.",
  "il dort au dernier étage, juste sous l’arbre des ailes : quand le vent se lève, il est réveillé le premier.", "il guettait le vent, assis sur son banc."),
  (-10,-3,11,11), (3,1,13), DEDANS=[(0,0,0,T,11,T)], PIECES={'grenier à grain': (3,1,4), 'meule': (4,5,2), 'chambre': (4,9,3)}, BUTS={'porte': (3,1,6), 'champ': (-7,1,4)}, rue=sentier([(3,7),(3,10)],(-10,-3,11,11))))
