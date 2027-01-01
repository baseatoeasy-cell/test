"""La même épave que celle qui cache l'escalier du refuge, mais ici il n'y a que de la terre dessous."""
from croissant.lieu import *
L = Lieu(3); T = TOIT
for z in range(6):                                                     # bloc pour bloc celle de refuge.py : rien ne doit les distinguer du dehors
    for x, f in ((0,'west'),(4,'east')): L.p(x,1,z,'croissant_ridelle',f); L.p(x,2,z,'croissant_bache_flanc',f)
    L.p(3,3,z,'croissant_bache_courbe','east'); L.p(2,3,z,'croissant_bache_dessus','west'); L.p(1,3,z,'croissant_bache_courbe','west')
for x in (1,2,3):
    for y in (1,2): L.p(x,y,0,'croissant_toile_nuit','north',raccord=0)
for i in range(4): L.p(7+i//2,1,3+i%2,'croissant_roue','west',part=i,pose='couchee'); L.p(-2,1+i//2,6+i%2,'croissant_roue','west',part=i,pose='seule')
L.p(-1,1,6,'croissant_fardeaux','west'); L.p(-1,1,7,'croissant_fardeaux','west')
L.p(1,1,-2,'croissant_brancard','north',bout='true'); L.p(1,1,-1,'croissant_brancard','north',bout='false'); L.p(3,1,-1,'croissant_brancard','north',bout='true')
L.p(1,1,1,'crescent_chest','south'); L.p(3,1,1,'croissant_duvet','south'); L.p(2,1,1,'croissant_meduse'); L.p(3,1,2,'croissant_pains','west')
L.p(6,1,6,'croissant_voiles','east'); L.p(8,1,8,'croissant_fardeaux','south'); L.p(5,1,10,'croissant_prunelles','south')
for x, z in ((-3,-2),(-4,-1),(6,-1),(-4,8),(9,1)): L.p(x,1,z,'crescent_leaves')
L.gens((7,1,0,'picore_lune','picore',140),(4,1,9,'picore_lune','marche-sol@.3',230))
L.finir(globals(), 'La calèche brisée', 'Abandonnée', '<p>Elle ressemble à celle qui cache l’entrée du refuge, mais ici il n’y a que de la terre dessous. Il faut regarder dedans pour savoir.</p><p>Le détail à retenir : une lampe brûle encore et le pain est frais. Ceux qui passent laissent à manger pour le suivant.</p>',
    (2,1,10), 'epave', None, buts={'dans la calèche': (2,1,3), 'roue': (6,1,4)})
