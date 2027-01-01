"""Le cercle de veille : un mage et son explorateur gardent le passage. On y voit toutes les défenses du Croissant."""
from croissant.lieu import *
L = Lieu(17); c = C.P(); c.tente(0, 7, 0, 4, 2, 'nuit', 'nuit')
c.deux('croissant_astrolabe', 3, 1, 1, 'south') if 0 else c.p(3,1,1,F('croissant_table','south'),VIE); c.p(3,2,1,F('croissant_carte','south'),VIE)
c.lit(1,1,'north',1); c.p(2,1,1,'croissant_meduse',VIE); c.p(5,1,1,F('croissant_atlas','south'),VIE); c.p(4,1,1,F('croissant_atlas','south'),VIE); c.p(5,1,2,F('croissant_voiles','west'),VIE); c.p(3,1,2,F('croissant_tapis','south'),VIE); c.p(3,1,3,F('croissant_tapis','south'),VIE)
L.met(c, 10,5,0, [(1,1,1,5,3,4),(2,4,1,4,4,4)], (), ('tente du mage',3,1,3))
L.cercle(10,12); L.garde((4,10),(16,10),(10,18)); L.p(14,1,6,'croissant_carillon','south'); L.feu((5,15)); L.p(3,1,15,'croissant_pouf','east'); L.p(5,1,17,'croissant_banc','north'); L.p(15,1,15,'croissant_fardeaux','west'); L.p(15,1,16,'croissant_prunelles','west')
L.place(10,12,2.2,4); L.chemin((10,12),(10,8)); L.chemin((10,14),(12,24)); L.chemin((9,13),(6,15))
L.gens((10,1,15,'crescent_mage','lancer@.6',318),(7,1,15,'crescent_traveller_1','garde@1',330),(16,1,13,'crescent_cart','repos',60),(5,1,13,'enfant_2','repos',20),(2,1,12,'loup_des_iles','repos',50))
L.finir(globals(), 'Le cercle de veille', 'Un mage, un explorateur', '<p>Un vieux mage et son explorateur gardent le passage. Les mages sont la seule vraie défense du peuple, avec ce qu’ils savent graver dans la pierre.</p><p><b>Pierre de garde</b> : elle frappe de traits astraux les bêtes et la Légion. Le mage la recharge.</p><p><b>Carillon de veille</b> : il sonne avant que le danger arrive, et les mages accourent.</p><p><b>Cercle de repli</b> : les habitants s’y réfugient et disparaissent le temps du combat.</p>',
    (12,1,21), None, None, buts={'cercle': (10,1,12), 'carillon': (14,1,7), 'feu': (6,1,15)})
