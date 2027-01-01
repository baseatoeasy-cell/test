"""python3 croissant/page.py sortie.html campement radeau … : la page commune, avec le ciel et l'eau des Mers de Régolithe."""
import sys, os, re; sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.realpath(__file__))))
import blocs, maquette, construire
from croissant import commun
maquette.GROUPES = [None, 'Toits', 'Voile, voûte', 'Murs et meubles', 'Habitants, jardin']
_i = blocs.image
def image(n): return _i('#couleur/8E62EEB4' if n == EAU else n)          # l'eau violette du biome
def batiment(n):
    """une grotte se regarde d'en bas : le module peut donner CENTRE (x,y,z) et DEPARTS [(x,y,z,yaw)] par terrain"""
    m = construire.module('croissant/'+n); b = construire.batiment(m); c = getattr(m, 'CENTRE', None)
    for i, q in enumerate(b['scenes']):
        o = q['o']
        if c: q['centre'] = [c[0]+o[0]+.5, c[1]+o[1], c[2]+o[2]+.5]
        if hasattr(m, 'DEPARTS'): x,y,z,a = m.DEPARTS[i]; q['entree'] = [x+o[0], y+o[1], z+o[2], a]
    return b
def page(sortie, noms, titre='Les builds du Croissant'):
    h = maquette.page(titre, "Maquettes 3D des constructions du peuple du Croissant, mod Béhémoon : refuge, grotte de Thalven, campements, radeaux et petites structures. On en choisit une, on tourne autour, on marche dedans, on passe à la nuit et on pointe des blocs pour laisser des remarques.", 'croissant', [batiment(n) for n in noms])
    h = re.sub(r'"ciel":\{.*?\]\}', '"ciel":{"jour":["#E3B18E","#C9A3AE","#7F6E9C"],"nuit":["#4A3352","#221A3E","#0B0A1E"]}', h, count=1)
    for a, c in (('#0f2a33','#1d1530'),('#eef7f2','#f5effa'),('#a9cbc4','#c3b3d6'),('#2c515a','#4a3a68'),('#5fd3b0','#c79bff'),('#17363f','#2c2047'),('#20454f','#3a2b5c'),('#06231d','#1d1030'),('#0a1f26','#140e24')): h = h.replace(a, c)
    h = re.sub(r'("e":\s*"eau_chute")', r'\1,"eau":1', h)
    open(sortie,'w').write(h); print(sortie, len(h)//1024, 'Ko')
if __name__ == '__main__':
    EAU = blocs.etat('eau')[0]['t']; blocs.image = image; page(sys.argv[1], sys.argv[2:])
