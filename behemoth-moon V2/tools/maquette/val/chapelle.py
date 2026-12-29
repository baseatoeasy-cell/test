"""Chapelle du village : une petite nef, un clocher carré sur le côté, un jardin du souvenir."""
from val.style import *
TITRE, SOUS, METIER = 'Chapelle', 'Une dans chaque village', None
FICHE = fiche("Personne n’y habite, tout le monde y passe. Chaque foyer y garde une lampe, et l’on sonne la cloche quand une éclaireuse rentre.",
  "le clocher qui dépasse les toits : on le voit avant le village.", "quelqu’un a changé les fleurs du jardin et laissé son panier sur le banc.",
  "la grande église n’est qu’au village d’arrivée ; ici, une lancette rappelle son Jardin de Jade. Aucun texte à changer.")
s = Maison(419); A = 'val_appareil'
mur = lambda x,y,z: A if y < 2 else s.clair()
s.g = BAS; s.murs(0,0,8,15,1,6,mur,sol='val_pave'); s.murs(-4,10,0,14,1,15,mur,sol='val_pave')
for x,z in ((0,0),(8,0),(8,15),(0,15),(0,5),(8,5),(8,10)): s.boite(x,1,z,x,6,z,A)
for x in (-4,0):
    for z in (10,14): s.boite(x,1,z,x,15,z,A)
co = s.colonnes; s.colonnes = {q: v for q, v in co.items() if q[0] >= 0 and not (q[0] == 0 and 10 <= q[1] <= 14)}
s.toit(prisme(-1,-1,9,16,6,[1,2,2,2,2],axe='z',mat='val_ecaille',rive=A), sauf=((-4,0,10,0,40,14),))
s.colonnes = {q: v for q, v in co.items() if q[0] <= 0 and 10 <= q[1] <= 14}
s.toit(prisme(-5,9,1,15,16,[2,3,4],'croupe',mat='val_ecaille',faite=False)); h = max(y for x,y,z in s.b if (x,z) == (-2,12)); s.g = TOIT; s.p(-2,h+1,12,'val_fleuron'); s.perce.add((-2,h+1,12)); s.colonnes = co
s.g = ETAGE
for y in (6,): s.boite(-4,y,10,0,y,10,'val_liseret_jade'); s.boite(-4,y,14,0,y,14,'val_liseret_jade'); s.boite(-4,y,11,-4,y,13,'val_liseret_jade')
for x,z,X,Z in ((-4,10,0,10),(-4,14,0,14),(-4,11,-4,13),(0,11,0,13)): s.boite(x,15,z,X,15,Z,'val_liseret_jade'); s.boite(x,10,z,X,10,Z,'val_liseret_jade')
# façade et vitraux
s.g = BAS; s.entree(4,1,15,'south'); s.vide(4,1,15,4,3,15); s.vide(3,1,15,5,3,15); s.marche(3,3,15,A,'west',True); s.marche(5,3,15,A,'east',True)
s.boite(3,4,15,5,4,15,'val_liseret_jade'); s.g = ETAGE; s.verriere(3,6,15,'south'); s.p(4,11,15,'val_ogive',facing='south')
s.g = BAS
for z,a,b in ((2,'arbre','lanterne'),(7,'lune','arbre'),(12,None,'lune')):
    if a: s.lancette(0,2,z,'west',a)
    s.lancette(8,2,z+1,'east',b)
s.lancette(4,3,0,'north','arbre') ; s.lancette(4,3,0,'north','lune') if 0 else None; s.lancette(2,2,0,'north','lanterne') ; s.lancette(7,2,0,'north','lune')
s.fenetre(-4,3,12,'west',h=2,volets=False); s.fenetre(-2,3,14,'south',h=2,volets=False); s.g = ETAGE; s.fenetre(-4,8,12,'west',volets=False); s.fenetre(-2,8,14,'south',volets=False)
# contreforts
for z in (0,5,10,15):
    s.g = BAS; s.boite(9,-3,z,9,3,z,A); s.marche(9,4,z,A,'west')
    if z in (0,5): s.boite(-1,-3,z,-1,3,z,A); s.marche(-1,4,z,A,'east')
# clocher : porte vers la nef, vis de bois, la cloche en haut
s.g = BAS; s.vide(0,1,13,0,2,13); s.vis(-2,12,1,10,depart=3)
for y in (3,6,9,10): s.p(-2,y,12,'lumen_crystal')                      # la lumière est dans le noyau de l'escalier
s.g = ETAGE
s.p(-3,10,11,'val_boiserie') if 0 else None
for f,(dx,dz) in {'north':(0,-2),'south':(0,2),'west':(-2,0),'east':(2,0)}.items():
    for k in (-1,0,1):
        x,z = -2+dx+(k if dz else 0), 12+dz+(k if dx else 0); s.vide(x,11,z,x,14,z); s.p(x,11,z,'val_balustre',facing=f)
    a,b = ((-3,12+dz),(-1,12+dz)) if dz else ((-2+dx,11),(-2+dx,13)); w = ('west','east') if dz else ('north','south'); s.marche(a[0],14,a[1],A,w[0],True); s.marche(b[0],14,b[1],A,w[1],True)
s.log(-3,15,12,-1,15,12,'x'); s.p(-2,14,12,'val_cloche')
for y in (4,8): s.p(-1,y,12,'air') if 0 else None
# nef
s.g = BAS
for z in range(1,15): s.meuble(4,1,z,'val_tapis_ilun','south') if z > 3 else None
for z in (6,8,10,12):
    for x in (2,3,5,6): s.meuble(x,1,z,'val_banc','north')
for x in range(1,8): s.p(x,0,1,A); s.p(x,0,2,A); s.p(x,0,3,'val_liseret_jade')
s.p(4,1,1,'val_socle'); s.p(4,2,1,'lumen_crystal'); s.p(2,1,1,'val_brasero'); s.p(6,1,1,'val_brasero')
for x,z in ((1,4),(7,4),(1,6),(7,6),(7,9)): s.p(x,1,z,'val_socle'); s.p(x,2,z,'val_lampe_miel' if z != 6 else 'val_vase')
s.g = ETAGE
for z in (4,9,13): s.log(1,7,z,7,7,z,'x'); s.boite(4,6,z,4,6,z,'jade_fence'); s.lampe(4,5,z)
s.g = BAS; s.tenture(1,2,9,'jardin','east') ; s.pnj(5,1,4,'val_habitant_ivoire_apparat',200)
# lierre sous les rives
s.g = JARDIN
for x,zz in ((9,(2,3,7,8,12)),(-1,(2,3,7))):
    for z in zz:
        n = s.R.choice([1,2,3])
        if (x,5,z) not in s.b:
            for i in range(n): s.p(x,5-i,z,'jade_vines',tip=i == n-1)
# jardin du souvenir
s.cloture(-8,-1,-1,8,sauf=[(-5,8)]); s.portillon(-5,8,'south',False)
s.semis(-7,0,-6,7,lambda x,z: s.R.choice(['moonbloom','selenite_rose','starpetal','jade_fern','dawn_tulip']) if s.R.random() < .8 else None,'selenian_grass_block'); s.semis(-3,0,-3,7,lambda x,z: s.R.choice(['jade_bell','moonbloom','jade_fern']) if s.R.random() < .8 else None,'selenian_grass_block')
for z in range(0,10): s.p(-5,0,z,'selenian_path'); s.p(-4,0,z,'selenian_path')
for z in (1,3,5): s.p(-6,0,z,'val_pave'); s.p(-6,1,z,'val_socle'); s.p(-6,2,z,'lanterne_de_releve')
s.meuble(-4,1,0,'val_banc','south'); s.meuble(-5,1,0,'val_banc','south'); s.potence(7,18,'west'); s.meuble(6,1,17,'val_banc','south'); s.fleurs([(1,16,'jade_fern'),(2,17,'moonbloom'),(7,16,'jade_fern'),(10,3,'starpetal'),(10,8,'jade_fern'),(-5,13,'jade_fern'),(-3,15,'moonbloom'),(10,13,'dawn_tulip')])
for x in (3,4,5): s.p(x,0,16,'val_pave'); s.p(x,0,17,'val_pave')
s.coffre(1,1,14,'east','chapelle')
BAT = s.fini(); PARCELLE = (-10,-4,12,19); DEPART = (4,1,21); CENTRE = (2,7); RECUL = 45
rue = rue([(4,18)], PARCELLE)
DEDANS = [(0,0,0,8,16,15),(-4,0,10,0,25,14)]; OUVERT = []
BAIES = [(x,y,15) for x in (3,4,5) for y in (1,2,3)]+[(-2+dx+(k if dz else 0),y,12+dz+(k if dx else 0)) for dx,dz in ((0,-2),(0,2),(-2,0),(2,0)) for k in (-1,0,1) for y in range(11,15)]
PIECES = {'nef': (4,1,11), 'pied du clocher': (-1,1,13), 'cloche': (-3,11,11)}; BUTS = {'porte': (4,1,15), 'jardin du souvenir': (-5,1,7)}; ENCLOS = {'jardin du souvenir': (-5,1,4)}
