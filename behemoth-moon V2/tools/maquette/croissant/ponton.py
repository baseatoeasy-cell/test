"""Un ponton et sa barque : on y attend quelqu'un."""
from croissant.lieu import *
L = Lieu(4); SITES_, bord = rive(4)
for x in (2,3):
    L.p(x,1,2,'croissant_quai_escalier[facing=south,half=bottom,shape=straight]')
    for z in range(3,15): L.p(x,1,z,'croissant_quai')
for x in range(0,6):
    for z in (13,14,15): (x,1,z) in L.T or L.p(x,1,z,'croissant_quai')
for x, z in ((1,6),(4,6),(1,10),(4,10),(0,16),(5,16)):                   # les pieux vont jusqu'au fond
    for y in range(-5,3 if z != 6 else 2): L.p(x,y,z,'crescent_log[axis=y]')
for x, z in ((0,16),(5,16),(1,10)): L.p(x,3,z,'croissant_meduse')
# la barque : un fond, des bords, une proue ; elle flotte
avant = set(L.T)
for z in range(6,13):
    for x in (6,7,8): L.p(x,0,z,'croissant_quai')
    for x, f in ((6,'east'),(8,'west')): L.p(x,1,z,'croissant_ridelle',f) if z not in (11,) or x == 8 else None      # on monte du côté du ponton
L.p(7,0,13,'croissant_quai_escalier[facing=north,half=bottom,shape=straight]'); L.p(7,0,5,'croissant_quai_dalle[type=top]')
for y in range(1,6): L.p(7,y,9,'croissant_piquet')                       # un mât court, une petite voile
for x in (6,7,8):
    L.p(x,2,10,'croissant_vergue','south')
    for y in (3,4,5): L.p(x,y,10,'croissant_toile_'+('nuit' if x == 7 else 'marche'),'south',raccord=0)
L.p(7,1,6,'croissant_fardeaux','south'); L.p(7,1,7,'croissant_poissons','south'); L.p(7,1,12,'croissant_meduse')
FLOTTE = set(L.T)-avant
L.p(5,2,13,'croissant_amarrage'); L.p(0,2,13,'croissant_amarrage'); L.p(0,2,14,'croissant_lunette','south')
L.p(3,2,15,'croissant_banc','south'); L.p(2,2,15,'croissant_banc','south')
# l'abri sur la berge
L.met(C.petite('marche','nuit',1), 8,-2,3, PET, (), ('tente',2,1,2)); L.feu((1,-2)); L.p(-1,1,-2,'croissant_pouf','east'); L.p(1,1,-4,'sechoir','south'); L.deux('etendoir_du_croissant',-3,1,1,'east')
L.place(1.5,-2,1.5,3.2); L.chemin((2,-2),(2,2)); L.chemin((2,-2),(5,-2)); L.chemin((1,-3),(-3,-9))
L.gens((3,2,13,'crescent_mage','repos@1',0),(-1,1,-1,'voyageur_3','repos',300),(6,1,1,'picore_lune','picore',200))
L.lampes((5,1)); L.p(4,2,15,'croissant_carillon','south')
L.finir(globals(), 'Le ponton', 'Deux bittes, une seule barque', '<p>Un vieux mage veille au bout du ponton, un voyageur prépare le poisson. Au bout, un banc et une longue-vue tournée vers le large.</p><p>Le détail à retenir : il y a deux bittes d’amarrage et une seule barque. L’autre n’est pas rentrée, et la lampe de son côté reste allumée.</p>',
    (-1,1,-7), None, None, SITES_, {'bout du ponton': (2,2,14), 'longue-vue': (1,2,14), 'étendoir': (-2,1,1), 'feu': (2,1,-2)}, garde=lambda x, z: z < bord(x)-1)
