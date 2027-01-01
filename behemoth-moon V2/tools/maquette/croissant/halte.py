"""Une famille en route, arrêtée par une roue cassée."""
from croissant.lieu import *
L = Lieu(9); c = C.caleche()
for q in [q for q, v in c.items() if 'croissant_roue' in v[0] and 'facing=east' in v[0] and q[2] >= 3]: del c[q]          # la roue arrière de droite manque
c.p(3,1,3,'crescent_log[axis=x]',VIE); c.p(3,1,4,'crescent_log[axis=x]',VIE)                                             # deux rondins tiennent la caisse
for z in (3,4): c.p(3,2,z,F('croissant_ridelle','east'),VIE)                     # la roue portait le bord : sans elle, il faut le remettre
L.met(c, 5,6,0, (), (), ('calèche',1,2,2))
for i in range(4): L.p(10,1+i//2,9+i%2,'croissant_roue','west',part=i,pose='seule')             # la neuve, debout contre un ballot
L.p(11,1,9,'croissant_fardeaux','west'); L.p(11,1,10,'croissant_fardeaux','west')
for i in range(4): L.p(7+i//2,1,11+i%2,'croissant_roue','west',part=i,pose='couchee')           # l'ancienne, fendue, à plat
for i in range(2): L.p(9+i,1,5,'crescent_log[axis=x]')
L.met(C.petite('marche','nuit',2), 16,4,1, PET, (), ('tente',2,1,2))
L.feu((12,13)); L.place(12,13,1.8,4)
L.p(9,1,14,'croissant_banc','east'); L.p(12,1,16,'croissant_pouf','north'); L.p(15,1,13,'croissant_pouf','west'); L.p(15,1,14,'croissant_table','west'); L.p(15,2,14,'croissant_pains','west')
L.gens((8,1,8,'voilier_2','sangler',90),(13,1,9,'crescent_mage','repos@1',320),(13,1,15,'intendante_1','repos',160),(18,1,11,'enfant_1','saluer@.8',60),(20,1,11,'sautefaille_du_croissant','repos-couche',90),(2,1,14,'loup_des_iles','assis',330))
L.garde((21,6),(1,7)); L.p(21,1,14,'mangeoire_croissant[garnie=true]'); L.p(8,1,16,'croissant_voiles','south'); L.lampes((8,2),(20,8),(6,16))
for a, b in (((-4,18),(6,14)),((6,14),(12,13)),((12,13),(13,5)),((6,14),(5,11)),((12,13),(26,14)),((12,12),(9,8))): L.chemin(a,b)
L.finir(globals(), 'La halte', 'Une famille en route', '<p>Un voilier, une intendante, leur enfant et un vieux mage qui les escorte. Ils ne devaient pas s’arrêter là.</p><p>Le détail à retenir : une roue a cassé. La calèche tient sur deux rondins, la roue neuve attend debout, et pendant ce temps l’enfant parle à la bête qui se repose.</p>',
    (5,1,16), None, None, buts={'feu': (11,1,14), 'roue neuve': (9,1,9), 'mangeoire': (20,1,14)})
