from val.champs import *
_s = champ(603, 10, 8, lambda x,z: f'navet_nacre_culture[age={random.Random(x*31+z).choice([1,2,3,3])}]', '')
globals().update(module_champ(_s, 10, 8, 'Champ de navets nacrés'))
