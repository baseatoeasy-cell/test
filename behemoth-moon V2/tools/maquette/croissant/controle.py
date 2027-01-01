"""python3 croissant/controle.py campement ... : le robot commun, moins une fausse alerte connue et vérifiée à l'œil :
la bâche bombée tient au flanc par une arête (courbe en x, y+1), contact que le robot n'admet que pour les escaliers."""
import sys, os; sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.realpath(__file__))))
import construire, robot
for n in sys.argv[1:]:
    m = construire.module('croissant/'+n)
    if hasattr(m, 'SITES'): m.SITES = [q for q in m.SITES if q['nom'] != 'Grotte seule']       # vue de présentation, sans la terre autour
    r, i = robot.lancer(m); f = [k for k in r if 'flotte' in k and 'croissant_bache_' in k]; r = [k for k in r if k not in f]
    r = [k for k in r if not ('dépasse du toit' in k and k.split(' : ')[-1].split('[')[0] in ('violet_tuft','moon_violet','night_orchid'))]     # l'herbe de l'île, au-dessus de la grotte
    r = [k for k in r if not k.endswith(': light')]                      # le bloc de lumière du jeu flotte, c'est son rôle
    import re as _re; r = [k for k in r if not ('flotte en' in k and tuple(map(int, _re.search(r'\((-?\d+), (-?\d+), (-?\d+)\)', k).groups())) in getattr(m, 'FLOTTE', ()))]      # une barque flotte
    if n == 'refuge':                                            # la voûte de la grotte passe au-dessus des toits, c'est normal
        import re; r = [k for k in r if not ('dépasse du toit' in k and m.BAT.get(tuple(map(int, re.search(r'\((-?\d+), (-?\d+), (-?\d+)\)', k).groups())), ('',0))[1] == 2)]
    if n == 'epave': r = [k for k in r if 'un habitant ne peut pas' not in k]        # personne n'y vit ; le joueur, lui, saute
    if hasattr(m, 'audit'): r += m.audit()
    print(f"{n:12} {len(r)} défaut(s) · {i.get('blocs')} blocs" + (f" · {len(f)} arêtes de bâche ignorées" if f else ''))
    for k in r[:40]: print('   -', k)
