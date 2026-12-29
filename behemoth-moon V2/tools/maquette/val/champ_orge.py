from val.champs import *
_s = champ(601, 14, 10, lambda x,z: f'orge_ilun_culture[age={random.Random(x*31+z).choice([5,6,7,7])}]', '')
globals().update(module_champ(_s, 14, 10, 'Champ d’orge d’Ilun'))
