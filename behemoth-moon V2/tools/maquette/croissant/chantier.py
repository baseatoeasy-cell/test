"""Le chantier du radeau : un petit campement au bord de l'eau, tout entier tourné vers un radeau qu'on construit."""
from croissant.lieu import *
L = Lieu(5); SITES_, bord = rive(25)
L.met(C.cuisine(), 10,6,0, [], [((3,1,2),'intendante_2[geste=mijoter,t=1,yaw=180]')], ('marmite',3,1,2)); L.petite(20,5,0,'tente de la famille','nuit','marche',2); L.petite(3,13,3,'tente du voyageur','marche','marche',1,1)
L.met(C.voilerie(), 30,13,1, [], [((2,1,3),'voilier_3[geste=coudre,t=1,yaw=180]')], ('table du voilier',2,1,3)); L.caleche(29,4,0,'calèche')
# le radeau : quatre rondins sur la grève, le pont à moitié posé, l'avant déjà dans l'eau
for x, a, b in ((12,16,27),(15,15,27),(18,16,27),(21,16,26)):
    for z in range(a,b+1):
        L.p(x,1,z,'crescent_log[axis=z]')
for z in (23,25):                                                          # la glissière : deux rondins sous la coque, moitié dans l'eau
    for x in range(11,23): L.p(x,0,z,'crescent_log[axis=x]')
for x in (13,14,16,17,19,20):
    for z in range(17, {13:24,14:24,16:22,17:22,19:20,20:19}[x]+1): L.p(x,1,z,'croissant_quai')
for z in (17,18): L.p(11,1,z,'croissant_quai_escalier[facing=east,half=bottom,shape=straight]')
# le premier meuble : la paillasse de l'enfant, une lampe, une barque miniature
L.T.lit(13,18,'north',2); L.p(14,2,18,'croissant_meduse'); L.p(14,2,19,'croissant_barque','south')
for y in range(2,8): L.p(17,y,19,'croissant_piquet')                       # le mât est dressé, sans voile
L.p(17,8,19,'croissant_meduse')
L.p(16,2,17,'croissant_voiles','south'); L.p(15,2,17,'croissant_voiles','south')
# les bois : pile, chevalet, planches, treuil
for i in range(4): L.p(24+i,1,20,'crescent_log[axis=z]'); L.p(24+i,1,21,'crescent_log[axis=z]')
for i in range(3): L.p(24+i,2,20,'crescent_log[axis=z]'); L.p(24+i,2,21,'crescent_log[axis=z]')
L.p(25,3,20,'crescent_log[axis=z]'); L.p(25,3,21,'crescent_log[axis=z]')
for z in (16,17,18): L.p(25,1,z,'stripped_crescent_log[axis=z]')
L.p(8,1,19,'croissant_quai'); L.p(8,1,20,'croissant_quai'); L.p(8,2,19,'croissant_quai_dalle[type=bottom]'); L.p(8,2,20,'croissant_quai_dalle[type=bottom]'); L.p(8,1,21,'croissant_fardeaux','east')
L.p(23,1,23,'treuil_du_croissant','west'); L.deux('croissant_brouette',28,1,18,'south')
L.gens((20,2,19,'voyageur_1','charger',40),(23,1,17,'voyageur_3','charger@1.4',90),(19,2,17,'voilier_1','repos',150),(14,2,21,'enfant_2','marche@.3',20),(10,1,15,'voyageur_2','hisser',250),(24,1,10,'loup_des_iles','repos',60),(3,1,20,'sautefaille_du_croissant','veille',250),(2,1,23,'picore_lune','picore',90))
# le coin du feu, entre la cuisine et le chantier
L.feu((13,11),(14,11)); L.place(13.5,11,2.4,5.2)
for x, z, f in ((10,11,'east'),(13,9,'south'),(17,11,'west')): L.p(x,1,z,'croissant_banc',f)
L.p(16,1,13,'croissant_pouf','north'); L.p(11,1,13,'croissant_pouf','north'); L.gens((15,1,13,'intendante_3','repos',160),(14,1,13,'enfant_3','repos',180))
L.garde((22,1),(1,8),(33,21)); L.p(18,1,9,'croissant_carillon','south'); L.gens((28,1,21,'crescent_mage','repos@1',0),(30,1,23,'crescent_traveller_3','garde@1',330))
# la pêche sèche sur la grève
L.deux('etendoir_du_croissant',5,1,20,'south'); L.p(6,1,23,'croissant_filet','south'); L.p(5,1,23,'croissant_filet','south'); L.p(4,1,23,'croissant_poissons','south')
L.lampes((7,12),(24,13),(22,8),(9,22),(27,23),(25,7))
for a, b in (((13,12),(13,16)),((13,11),(10,8)),((14,11),(20,8)),((12,11),(6,13)),((15,11),(27,13)),((14,11),(29,10)),((13,8),(14,-4)),((24,14),(23,19))): L.chemin(a,b)
L.finir(globals(), 'Le chantier du radeau', 'Trois tentes, un radeau qui naît', '<p>Une famille quitte la terre. Le voilier coud la voile, les voyageurs portent les bois, le mât est dressé mais encore nu. L’avant touche déjà l’eau.</p><p>Le détail à retenir : il manque la moitié du pont, et pourtant un lit est déjà à bord, celui de l’enfant, avec sa lampe et sa barque miniature.</p>',
    (14,1,-3), 'campement', ('intendante','voilier'), SITES_, {'feu': (14,1,10), 'pont du radeau': (16,2,20), 'lit de l’enfant': (14,2,20), 'étendoir': (5,1,22), 'tas de bois': (24,1,22)}, garde=lambda x, z: z < bord(x)-1)
