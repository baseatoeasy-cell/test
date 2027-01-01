"""Le cercle des disparus : un croissant de pierre, une lanterne par absent."""
from croissant.lieu import *
L = Lieu(21); R1, R2 = 8.4, 6.6; DX = 3.4
sol = {}
for x in range(-9,10):
    for z in range(-9,10):
        d, e = math.hypot(x,z), math.hypot(x-DX,z)
        if d <= R1 and e > R2: sol[x,z] = d > R1-1.1 or e < R2+1.1
for x in range(-9,10):                                                  # la face sombre de la lune : de la mousse
    for z in range(-9,10):
        if math.hypot(x,z) <= R1 and (x,z) not in sol: L.T[x,0,z] = ('crescent_moss', VIE)
for (x,z), b in sol.items(): L.T[x,0,z] = ('croissant_gres', VIE)
# la stèle entre les cornes, tournée vers le croissant
for x, z in ((4,-1),(4,0),(4,1)): L.T[x,0,z] = ('croissant_gres', VIE)
L.p(4,1,0,'croissant_memoire','west',part=0); L.p(4,2,0,'croissant_memoire','west',part=1)
for z in (-1,1): L.p(4,1,z,'croissant_meduse')
L.p(3,1,-1,'croissant_prunelles','west')
# douze colonnes sur le bord, de plus en plus hautes vers le milieu : le dos de la lune
for i in range(9):
    a = math.radians(180+(i-4)*21); x, z = round(math.cos(a)*7.6), round(math.sin(a)*7.6); h = (1,1,2,3,3,3,2,1,1)[i]
    if (x,z) not in sol: continue
    for y in range(1,h+1): L.p(x,y,z,'croissant_base' if y == 1 and h > 1 else 'croissant_colonne')
    L.p(x,h+1,z,'croissant_meduse')
# les lanternes posées par terre, serrées, jamais en rang
r = random.Random(8); n = 0
for x, z in sorted(sol, key=lambda q: r.random()):
    if (x,1,z) in L.T or not (-7 <= x <= -1) or n >= 20 or any((x+a,1,z+c) in L.T for a, c in ((1,0),(-1,0),(0,1),(0,-1))): continue
    if abs(z) < 1: continue
    L.p(x,1,z,'croissant_meduse'); n += 1
L.p(1,1,0,'croissant_meduse'); L.p(1,1,1,'croissant_barque','west')    # à part, devant la stèle : un enfant
L.p(6,1,3,'croissant_banc','west'); L.p(1,1,-2,'croissant_natte','east')
L.gens((2,1,-2,'crescent_mage','saluer@.9',290),(-10,1,5,'picore_lune','picore',30))
for x, z in ((8,-6),(9,-5),(7,7),(-11,-4)): L.p(x,1,z,'crescent_leaves')
for x, z in ((-1,3),(0,-3),(2,4),(3,-4),(-1,-1),(5,-2),(2,5),(0,2)): L.p(x,1,z,'moon_violet' if x % 2 else 'violet_tuft')
L.chemin((9,3),(15,9),1.1)
L.finir(globals(), 'Les lanternes', 'Une par disparu', '<p>Un croissant de pierre, seul sur son île. On y pose une lanterne quand on n’attend plus quelqu’un. Vu de haut, c’est une lune.</p><p>Le détail à retenir : une lanterne est posée à part, devant la stèle, avec une barque miniature à côté.</p>',
    (9,1,6), None, None, buts={'stèle': (3,1,0), 'banc': (5,1,3), 'dos de la lune': (-6,1,0)}, vues=[('Dessus',.0,1.45,1.9),('Devant',1.5,.4,1.7),('Dos',-1.5,.35,1.7),('Côté',.3,.4,1.7)])
