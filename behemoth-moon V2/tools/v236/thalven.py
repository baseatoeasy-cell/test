"""v2.36.0 - Thalven's files: his species (the film's clips at a fighter's pace, the tracks of his claw and hands), the traveller's, sounds, loot,
advancement, icons. After thalven_modele.py (which needs the film's sources)."""
import json, os, shutil, sys
import numpy as np
from PIL import Image
H = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(H, '..', 'glb'), H]
import icon, probe
from chef_butin import w, pool, kill
RES = os.path.join(H, '..', '..', 'src', 'main', 'resources'); A = os.path.join(RES, 'assets', 'behemothmoon'); D = os.path.join(RES, 'data', 'behemothmoon'); C = os.path.join(A, 'creatures') + '/'; B = os.path.join(RES, 'behemothmoon_creatures') + '/'; M = 'behemothmoon'
SRC = '/home/claude/in_v236/thalven/04-Base-Forge/addon/src/main/resources/assets/thalven/'

W = {  # [[time, time in the film's clip]...]
    'eveil': [[0, .15], [1.09, 1.09], [1.8, 1.8]], 'resonance': [[0, .1], [1.0, 1.0], [1.7, 1.8]], 'eclipse': [[0, .1], [1.0, 1.0], [1.7, 1.8]],
    'balayage': [[0, .95], [.36, 1.40], [.46, 1.55], [.58, 1.74], [.74, 1.96], [1.05, 2.32]],
    'remontee': [[0, .08], [.38, .54], [.60, .82], [.74, 1.02], [1.02, 1.36], [1.35, 1.8]],
    'faille': [[0, .28], [.28, .66], [.46, .88], [.62, 1.05], [1.0, 1.55], [1.3, 2.05]],
    'bond': [[0, .15], [.30, .57], [1.04, 1.46], [1.20, 1.68], [1.6, 2.28]],
    'breche': [[0, .55], [.28, 1.0], [.56, 1.38], [.72, 1.58], [.9, 1.8], [1.15, 2.2]],
    'geodes': [[0, .15], [.45, .75], [1.20, 1.40], [1.45, 1.69], [1.70, 2.0], [2.05, 2.34]],
    'rappel': [[0, .2], [.55, 1.0], [.75, 1.34], [1.42, 2.15], [1.9, 2.7]],
    'egide': [[0, 0], [.13, .34], [.30, .47], [.95, .66], [1.15, 1.0], [1.35, 1.36]],
    'croissant': [[0, 0], [2.26, 2.26]], 'constellation': [[0, 0], [2.16, 2.16]], 'charge': [[0, 0], [.14, .14], [.80, .81], [1.1, 1.12], [1.45, 1.52]],
    'onde': [[0, .1], [1.20, 1.38], [2.70, 3.04], [3.3, 3.7], [4.0, 4.4]]}
S = {'eveil': [(.05, 'eveil')], 'resonance': [(.05, 'eclipse')], 'eclipse': [(.05, 'eclipse'), (1.0, 'frappe')], 'balayage': [(.10, 'step'), (.40, 'griffe'), (.52, 'griffe')], 'remontee': [(.06, 'souffle'), (.54, 'griffe'), (.62, 'frappe')], 'faille': [(.05, 'souffle'), (.46, 'frappe'), (.56, 'cristal')],
     'bond': [(.05, 'souffle'), (.30, 'step'), (1.05, 'frappe')], 'breche': [(.30, 'griffe'), (.56, 'frappe')], 'geodes': [(.10, 'rappel')], 'rappel': [(.10, 'rappel'), (.75, 'cristal')], 'egide': [(.05, 'cristal')], 'croissant': [(.02, 'souffle'), (.20, 'griffe'), (1.10, 'griffe')],
     'constellation': [(.05, 'eclipse')], 'charge': [(.10, 'step'), (.26, 'step'), (.42, 'step'), (.58, 'step'), (.72, 'griffe'), (.80, 'frappe')], 'onde': [(.05, 'eclipse')], 'marche': [(.42, 'step'), (1.27, 'step')], 'course': [(.20, 'step'), (.68, 'step')]}


def tracks():
    z = np.load('/tmp/thal/path.npz'); fx = {}
    for n in z.files:
        if n.endswith('_pts') and n[:-4] in W:
            a = z[n]; t = a[:, 0]; p = a[:, 1:].reshape(len(a), -1, 3)
            for k, name in ((0, 'griffe0'), (1, 'griffe1'), (2, 'griffe2'), (3, 'paume')): fx[f'film.{n[:-4]}@{name}'] = [[round(float(q), 3)] + [round(float(x), 3) for x in p[i, k]] + [0, 0, 1] for i, q in enumerate(t)]
    a = z['liberation']; fx['thalven.liberation@paume'] = [[round(float(r[0]), 3)] + [round(float(x), 3) for x in r[2:5]] + [0, 0, 1] for r in a[::2]]
    return fx


def main():
    m = probe.M(C + 'thalven.glb'); clips = {c: round(m.dur(c), 4) for c in m.clips}
    kinds = ['step', 'souffle', 'griffe', 'eveil', 'frappe', 'cristal', 'rappel', 'eclipse', 'retour']; loops = {'thalven.' + k: [[t, s] for t, s in v] for k, v in S.items()}
    d = {'width': 1.7, 'height': 4.0, 'health': 1000, 'speed': 0.31, 'attack': 92, 'armor': 24, 'toughness': 12, 'knockback_resistance': 1.0, 'xp': [2200, 2600], 'category': 'monster', 'fire_immune': False,
         'idle': 'thalven.garde', 'walk': 'thalven.marche', 'walk_speed': 1.22, 'run': 'thalven.course', 'run_speed': 5.2, 'death': 'thalven.liberation', 'hurt': '', 'behavior': {'detect': 40, 'attacks': [], 'absorb': 0.33},
         'sheet': "Thalven, La griffe et l'eclipse (ChatGPT), v2.36.0", 'model': 'thalven', 'clips': clips, 'warps': {'thalven.' + n: ['film.' + n, k] for n, k in W.items()}, 'fx': tracks(),
         'sounds': {'events': {k: f'{M}:creature.thalven.{k}' for k in kinds}, 'clips': loops, 'interval': 0}}
    w(B + 'thalven.json', d, separators=(',', ':'))
    v = probe.M(C + 'thalven_voyageur.glb')
    w(B + 'thalven_voyageur.json', {'width': 0.7, 'height': 2.0, 'health': 40, 'speed': 0.2, 'attack': 0, 'armor': 0, 'toughness': 0, 'knockback_resistance': 1.0, 'xp': [0, 0], 'category': 'creature', 'yaw': -33, 'idle': 'voyageur.repos', 'walk': 'voyageur.repos', 'walk_speed': 1, 'hurt': '', 'behavior': {'attacks': []},
      'sheet': 'Thalven rendu a lui-meme (ChatGPT), v2.36.0', 'model': 'thalven_voyageur', 'clips': {c: round(v.dur(c), 4) for c in v.clips}, 'sounds': {'events': {'releve': f'{M}:creature.thalven_voyageur.releve'}, 'clips': {'voyageur.releve': [[0.05, 'releve']]}, 'interval': 0}}, separators=(',', ':'))
    os.makedirs(f'{A}/sounds/thalven', exist_ok=True)
    for s in ('eveil', 'frappe', 'cristal', 'rappel', 'eclipse', 'retour', 'voyageur'): shutil.copy(f'{SRC}sounds/{s}.ogg', f'{A}/sounds/thalven/{s}.ogg')
    f = lambda *n, **k: [{'name': f'{M}:{x}', 'attenuation_distance': 40, **k} for x in n]
    T = {'step': ('Des pas de pierre approchent', 'Stone steps draw near', f('chef/pas0', 'chef/pas1', 'chef/pas2', 'chef/pas3', pitch=.86)), 'souffle': ('Thalven gronde', 'Thalven growls', f('thalven/eveil', pitch=1.35, volume=.45)), 'griffe': ("La griffe de Thalven fend l'air", "Thalven's claw cuts the air", f('chef/taille0', 'chef/taille1', 'chef/taille2', 'chef/taille3', pitch=.82)),
         'eveil': ("Thalven s'éveille", 'Thalven wakes', f('thalven/eveil')), 'frappe': ('Le sol tremble', 'The ground shakes', f('thalven/frappe')), 'cristal': ("L'améthyste éclate", 'Amethyst shatters', f('thalven/cristal')), 'rappel': ('Des fils de lumière se tendent', 'Threads of light tighten', f('thalven/rappel')),
         'eclipse': ("Une éclipse s'ouvre", 'An eclipse opens', f('thalven/eclipse')), 'retour': ("La pierre lâche Thalven", 'The stone lets go of Thalven', f('thalven/retour'))}
    json.dump({'kinds': {'thalven': T, 'thalven_voyageur': {'releve': ('Un voyageur se relève', 'A traveller rises', f('thalven/voyageur'))}}, 'clips': {'thalven': loops, 'thalven_voyageur': {'voyageur.releve': [[0.05, 'releve']]}}, 'interval': {'thalven': 0, 'thalven_voyageur': 0}}, open(os.path.join(H, 'voix_thalven.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
    w(f'{D}/loot_tables/entities/thalven.json', {'type': 'minecraft:entity', 'pools': [pool('crescent_crystal', 24, 32), pool('heliorite', 6, 10), pool('behemoth_ingot', 8, 12), pool('lunar_silver_ingot', 16, 24), pool('selenite_gem', 10, 16)]})
    w(f'{D}/loot_tables/entities/thalven_voyageur.json', {'type': 'minecraft:entity', 'pools': []}); w(f'{A}/models/item/thalven_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'}); kill('thalven', 'astrolabe_des_routes_perdues')
    # his Astrolabe: ChatGPT's own icon
    Image.open(f'{SRC}textures/item/astrolabe.png').convert('RGBA').save(f'{A}/textures/item/astrolabe_des_routes_perdues.png'); w(f'{A}/models/item/astrolabe_des_routes_perdues.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/astrolabe_des_routes_perdues'}})
    # what his people left in the sanctuary
    e = lambda i, a, b, k: {'type': 'minecraft:item', 'name': i if ':' in i else f'{M}:{i}', 'weight': k, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': b}}]}
    w(f'{D}/loot_tables/chests/sanctuaire.json', {'type': 'minecraft:chest', 'pools': [{'rolls': {'type': 'minecraft:uniform', 'min': 5, 'max': 8}, 'entries': [e('ration_des_iles', 2, 5, 8), e('toile_du_croissant', 2, 4, 7), e('cordage_du_croissant', 2, 5, 8), e('lunar_silver_ingot', 3, 8, 7), e('crescent_crystal', 3, 8, 7), e('moon_pearls', 2, 6, 5), e('minecraft:map', 1, 3, 5), e('carte_cotiere', 1, 1, 4), e('minecraft:golden_apple', 1, 2, 3), e('behemoth_ingot', 1, 3, 3), e('compote_de_prunelles', 1, 3, 5)]},
      {'rolls': 1, 'entries': [e('behemoth_ingot', 2, 4, 3), e('minecraft:enchanted_golden_apple', 1, 1, 1)]},
      # v2.37.0 (Alexandre : pas d'héliorite dans ces coffres, ou vraiment 10 %)
      {'rolls': 1, 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.1}], 'entries': [e('heliorite', 1, 1, 1)]}]})
    print('Thalven written', os.path.getsize(B + 'thalven.json') // 1000, 'KB')


if __name__ == '__main__': main()
