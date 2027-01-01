"""Le grand cercle : plusieurs familles se retrouvent ; les calèches tournent le dos au dehors. Une place reste vide."""
from croissant.lieu import *
L = Lieu(11); CX, CZ = 24, 24
L.place(CX, CZ, 5.5, 11.5)
# le cercle, dans le sens de la montre depuis le nord
L.caleche(17,8,0,'calèche au nord'); L.met(C.cuisine(), 25,10,0, [], [((3,1,2),'intendante_1[geste=mijoter,t=1,yaw=180]')], ('marmite',3,1,2)); L.caleche(33,8,0,'calèche des petits')
L.caleche(41,17,1,'calèche à l’est'); L.met(C.voilerie(), 38,25,1, [], [((2,1,3),'voilier_1[geste=coudre,t=1,yaw=180]')], ('table du voilier',2,1,3)); L.caleche(41,33,1,'calèche du sud-est')
L.caleche(33,41,2,'calèche du sud'); L.petite(14,38,2,'tente du sud','marche','nuit',2)
L.caleche(7,31,3,'calèche à l’ouest'); L.met(C.grande(), 9,22,3, GRA, [((3,1,2),'cartographe_2[geste=repos,t=1,yaw=180]')], ('table des cartes',3,1,2)); L.petite(9,13,3,'tente du nord-ouest','nuit','nuit',2)
# la place vide : deux cales, une lampe allumée, un pain sous le linge
for x in (20,22): L.p(x,1,38,'crescent_log[axis=x]')
L.p(21,1,42,'croissant_meduse'); L.p(23,1,40,'croissant_etal','north'); L.p(23,2,40,'croissant_pains','north'); L.chemin((21,36),(21,46),1.5)
# le grand feu et le cercle des bancs
L.feu((23,23),(24,23),(25,23),(23,24),(24,24),(25,24),(24,25),(24,22))
for x, z, f in ((21,19,'south'),(24,18,'south'),(27,19,'south'),(29,22,'west'),(29,26,'west'),(19,22,'east'),(19,26,'east'),(21,29,'north'),(27,29,'north')): L.p(x,1,z,'croissant_banc',f)
for x, z, f in ((23,18,'south'),(29,24,'west'),(19,24,'east'),(24,29,'north'),(26,29,'north')): L.p(x,1,z,'croissant_pouf',f)
L.gens((22,1,20,'voyageur_1','saluer@.8',330),(26,1,20,'voilier_2','repos',30),(28,1,23,'enfant_1','repos',90),(28,1,25,'enfant_3','repos',80),(20,1,23,'intendante_3','repos',270),(20,1,25,'voyageur_2','repos@2',250),(22,1,28,'voilier_3','repos@1.5',200))
# deux étals face à face : on échange ce que chaque famille rapporte
for x, h in ((31,'croissant_prunelles'),(32,'croissant_poissons')): L.p(x,1,16,'croissant_etal','south'); L.p(x,2,16,h,'south')
for z, h in ((32,'croissant_pains'),(33,'croissant_carte')): L.p(15,1,z,'croissant_etal','east'); L.p(15,2,z,h,'east')
L.gens((32,1,15,'intendante_2','servir',0),(32,1,18,'voyageur_3','donner@.9',180),(14,1,33,'cartographe_1','donner@.7',270),(17,1,33,'cartographe_3','repos',90))
# la grande table, mise pour tout le monde
for z, h in ((20,'croissant_pains'),(21,'croissant_prunelles'),(22,'croissant_poissons'),(23,'croissant_pains')): L.p(33,1,z,'croissant_table','west'); L.p(33,2,z,h,'west'); L.p(32,1,z,'croissant_pouf','east') if z != 22 else None
L.gens((32,1,22,'voyageur_1','repos@1.3',270),(34,1,21,'intendante_1','servir@.9',90))
for x, z in ((29,31),(30,31),(31,31)): L.p(x,1,z,'croissant_tapis','south')      # le coin des petits
L.p(30,1,32,'croissant_barque','south'); L.gens((29,1,32,'enfant_2','repos@.7',240),(31,1,32,'enfant_3','repos@1.6',120))
# deux enfants qui courent, un loup qui regarde, les bêtes au frais dehors
L.gens((16,1,26,'enfant_2','marche@.3',215),(14,1,29,'enfant_1','marche@.55',215),(34,1,30,'loup_des_iles','assis',120))
L.cloture(39,40,48,48,(39,44),'east'); L.p(47,1,47,'crescent_leaves'); L.p(46,1,47,'crescent_leaves'); L.p(47,1,46,'crescent_leaves'); L.p(41,1,47,'mangeoire_croissant[garnie=true]'); L.p(47,1,41,'mangeoire_croissant[garnie=true]')
L.gens((44,1,43,'sautefaille_du_croissant','broute',60),(42,1,45,'sautefaille_du_croissant','repos-couche',200),(45,1,45,'sautefaille_du_croissant','veille',300),(37,1,43,'voyageur_2','charger',270))
L.p(37,1,45,'croissant_fardeaux','west'); L.p(37,1,46,'croissant_fardeaux','west'); L.deux('croissant_brouette',36,1,47,'south'); L.deux('table_des_ballots',13,1,16,'east'); L.p(13,1,20,'croissant_voiles','east')
# deux mages : l'un veille près du carillon, l'autre montre le cercle aux petits ; un éclaireur rentre avec sa brouette
L.garde((22,4),(45,25),(3,18),(14,45),(29,44)); L.p(21,1,14,'croissant_carillon','south'); L.cercle(26,33)
L.gens((22,1,16,'crescent_mage','repos@1',0),(23,1,33,'crescent_mage','parler@1',270),(26,1,31,'enfant_1','repos@1.2',0),(13,1,42,'crescent_traveller_2','saluer@.7',200),(11,1,42,'crescent_cart','repos',180))
L.lampes((13,18),(20,13),(37,13),(36,21),(35,37),(18,35),(13,26),(28,36),(38,38))
for q in ((17,13),(25,13),(33,13),(36,17),(35,25),(36,33),(33,36),(14,35),(12,31),(13,22),(12,13),(38,44)): L.chemin((CX,CZ), q)
L.finir(globals(), 'Le grand cercle', 'Six calèches, cinq tentes', '<p>Plusieurs familles se retrouvent pour quelques nuits. Deux mages veillent. On échange ce qu’on a trouvé, on recolle les cartes, les enfants courent. Les calèches font un mur contre les bêtes.</p><p>Le détail à retenir : le cercle a une place vide. Deux cales, une lampe allumée, du pain. Une famille n’est pas encore arrivée.</p>',
    (21,1,47), 'campement', ('intendante','cartographe','voilier'), buts={'grand feu': (22,1,20), 'étal des prunelles': (31,1,18), 'étal des pains': (17,1,32), 'enclos': (41,1,43), 'place vide': (21,1,40)})
