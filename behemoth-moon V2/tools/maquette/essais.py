"""Le robot voit-il les défauts ? On en plante un à la fois dans la maison du tisserand ; tous doivent être trouvés."""
import types, robot, construire
M = construire.module('val/tisserand'); B0 = dict(M.BAT); P = lambda e: (e, 3); N = [0,0]
def essai(nom, f):
    b = dict(B0); f(b); m = types.SimpleNamespace(**{k: getattr(M, k) for k in dir(M) if not k.startswith('__')}); m.BAT = b
    ko, _ = robot.lancer(m, construire.SITES(M)[:1]); N[0] += bool(ko); N[1] += 1
    print('vu   ' if ko else 'RATÉ ', nom, '→', ko[:1])
pop = lambda *q: lambda b: [b.pop(c, None) for c in q]; met = lambda d: lambda b: b.update({q: P(e) for q, e in d.items()})
assert not robot.lancer(M, construire.SITES(M)[:1])[0], 'la maison saine doit être à 0'
essai('tuile manquante sur la maison', pop((2,11,4),(2,12,4)))
essai('tuile manquante sur la galerie', pop((12,10,2)))
essai('trou à la jonction des toits', pop((8,10,2),(8,9,2)))
essai('bloc de mur manquant', pop((3,5,0)))
essai('réserve murée de l’intérieur', met({(8,1,2):'val_brique',(8,2,2):'val_brique'}))
essai('escalier intérieur coupé', pop((4,2,1),(3,3,1)))
essai('bloc flottant', met({(20,6,5):'val_brique'}))
essai('escalier dehors bouché', met({(12,5,0):'val_brique'}))
essai('porte en deux', pop((1,2,8)))
essai('fosse', met({(5,y,5): 'air' for y in (0,-1,-2,-3)}))
essai('étage sans lumière', pop((5,7,4),(2,7,4),(1,6,5),(12,7,3),(6,3,6),(4,3,4)))
essai("poste d'un autre", met({(13,1,6):'vasque_frondes[facing=south]'}))
essai('sans lit', pop((1,5,3),(1,5,4)))
essai('lit en deux', pop((1,5,4)))
essai('poste muré', met({q:'val_brique' for q in ((4,5,7),(6,5,7),(5,5,6),(4,5,6),(6,5,6),(5,5,8),(4,5,8),(6,5,8))}))
essai('étoffe à rien', met({(20,2,5):'val_etoffe[couleur=ilun,facing=south,partie=haut]'}))
essai('verrière cassée', pop((5,6,9)))
print(N[0], 'défauts trouvés sur', N[1])
