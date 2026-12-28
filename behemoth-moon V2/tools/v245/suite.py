"""v2.45.0 - the data of the hearth of Vesh and of the rifts: models, blockstate, loot, tags, recipes. python3 tools/v245/suite.py
Every recipe asks for things of Behemoon and gives things of ours (tools/ci/garde_paliers.py checks it)."""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources'); B = 'behemothmoon:'


def put(path, o):
    p = os.path.join(RES, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w', encoding='utf-8'), indent=1, ensure_ascii=False)


def rec(name, o): put(f'data/behemothmoon/recipes/mondes/{name}.json', o)
def it(i): return {'item': i if ':' in i else B + i}


def cube(a, b, tex, faces='north south east west up down', rot=None, ombre=True):
    """A box; its faces read from its own place in the block, unless told."""
    x0, y0, z0 = a; x1, y1, z1 = b
    uv = {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0], 'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}
    f = {}
    for n in faces.split():
        t = tex.get(n, tex.get('*')) if isinstance(tex, dict) else tex
        u = [max(0, min(16, v)) for v in uv[n]]; f[n] = {'uv': u, 'texture': '#' + t}
        if n == 'down' and y0 == 0: f[n]['cullface'] = 'down'
    e = {'from': a, 'to': b, 'faces': f}
    if rot: e['rotation'] = rot
    if not ombre: e['shade'] = False
    return e


def modele(ardent):
    E = [cube([1, 0, 1], [15, 3, 15], 'pierre'), cube([2, 3, 2], [14, 4, 14], 'pierre', 'north south east west up'),
         cube([3, 4, 3], [13, 8, 13], {'north': 'sceau', '*': 'pierre'}, 'north south east west up')]
    E[-1]['faces']['north']['uv'] = [3, 3, 13, 10]; E[-1]['faces']['south']['uv'] = [3, 8, 13, 12]
    # the bowl: four walls, the embers between them
    E += [cube([1, 8, 1], [15, 11, 3], 'ardente'), cube([1, 8, 13], [15, 11, 15], 'ardente'), cube([1, 8, 3], [3, 11, 13], 'ardente', 'east west up down'), cube([13, 8, 3], [15, 11, 13], 'ardente', 'east west up down'),
          cube([3, 9, 3], [13, 9.5, 13], 'braises', 'up', ombre=not ardent)]
    # four claws that hold it, bent inward
    for x, z, axis, sens in ((0, 0, 'x', 1), (13, 13, 'x', -1), (13, 0, 'z', 1), (0, 13, 'z', -1)):
        E.append(cube([x, 0, z], [x + 3, 9, z + 3], 'griffe')); E[-1]['faces'] = {n: {'uv': [0, 7, 3, 16] if n not in ('up', 'down') else [0, 13, 3, 16], 'texture': '#griffe'} for n in E[-1]['faces']}
        cx, cz = (x + 0.5, z + 0.5); E.append({'from': [cx, 9, cz], 'to': [cx + 2, 14, cz + 2], 'rotation': {'origin': [cx + 1, 9, cz + 1], 'axis': axis, 'angle': 22.5 * (sens if axis == 'x' else sens)},
            'faces': {n: {'uv': [4, 2, 6, 7] if n not in ('up', 'down') else [4, 0, 6, 2], 'texture': '#griffe'} for n in ('north', 'south', 'east', 'west', 'up')}})
    if ardent:  # the flame: two sheets crossed, and a smaller pair turned
        for ang in (45, -45):
            E.append({'from': [0.5, 9.2, 8], 'to': [15.5, 24, 8], 'shade': False, 'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': ang, 'rescale': False}, 'faces': {n: {'uv': [0, 0, 16, 16], 'texture': '#flamme'} for n in ('north', 'south')}})
        E.append({'from': [3, 9.2, 8], 'to': [13, 19, 8], 'shade': False, 'faces': {n: {'uv': [16, 0, 0, 16], 'texture': '#flamme'} for n in ('north', 'south')}})
        E.append({'from': [8, 9.2, 3], 'to': [8, 19, 13], 'shade': False, 'faces': {n: {'uv': [16, 0, 0, 16], 'texture': '#flamme'} for n in ('east', 'west')}})
    s = '_ardent' if ardent else ''
    return {'parent': 'block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': not ardent, 'textures': {'particle': B + 'block/foyer_pierre', 'pierre': B + 'block/foyer_pierre', 'ardente': B + 'block/foyer_pierre' + ('_ardente' if ardent else ''), 'griffe': B + 'block/foyer_griffe',
            'sceau': B + 'block/foyer_sceau' + s, 'braises': B + 'block/foyer_braises' + ('_ardentes' if ardent else ''), 'flamme': B + 'block/foyer_flamme'}, 'elements': E}


put('assets/behemothmoon/models/block/foyer_de_vesh.json', modele(False)); put('assets/behemothmoon/models/block/foyer_de_vesh_ardent.json', modele(True))
put('assets/behemothmoon/models/item/foyer_de_vesh.json', {'parent': B + 'block/foyer_de_vesh_ardent', 'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, -1.6, 0], 'scale': [0.54, 0.54, 0.54]}}})
put('assets/behemothmoon/blockstates/foyer_de_vesh.json', {'variants': {f'facing={f},lit={str(l).lower()}': {'model': B + 'block/foyer_de_vesh' + ('_ardent' if l else ''), **({'y': y} if y else {})} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)) for l in (False, True)}})
put('data/behemothmoon/loot_tables/blocks/foyer_de_vesh.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': B + 'foyer_de_vesh'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
for t in ('mineable/pickaxe', 'needs_iron_tool'):
    p = f'data/minecraft/tags/blocks/{t}.json'; o = json.load(open(os.path.join(RES, p)))
    if B + 'foyer_de_vesh' not in o['values']: o['values'].append(B + 'foyer_de_vesh'); json.dump(o, open(os.path.join(RES, p), 'w'), indent=2, ensure_ascii=False)
rec('foyer_de_vesh', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['FEF', 'HCH', 'FSF'], 'key': {'F': it('fragment_de_basalte'), 'E': it('braise_de_vesh'), 'H': it('heliorite'), 'C': it('coeur_de_lava_golem'), 'S': it('sanguinite_block')}, 'result': it('foyer_de_vesh')})
rec('cle_des_mondes', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': [' F ', 'FHF', ' F '], 'key': {'F': it('eclat_de_faille'), 'H': it('heliorite')}, 'result': it('cle_des_mondes')})
for i in ('eclat_de_faille', 'cle_des_mondes'): put(f'assets/behemothmoon/models/item/{i}.json', {'parent': 'item/generated', 'textures': {'layer0': B + 'item/liens/' + i}})
put('data/behemothmoon/tags/entity_types/sans_faille.json', {'replace': False, 'values': [{'id': i, 'required': False} for i in ('aether:whirlwind', 'aether:evil_whirlwind')]})  # (nothing can beat a whirlwind)
print('v245: hearth and rifts')
