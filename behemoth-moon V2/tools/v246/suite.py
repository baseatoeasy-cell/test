"""v2.46.0 - the crest of the five and the bosses' scrolls: recipes, model. Nothing here gives another mod's own things but its scroll, that
only carries our spell: tools/ci/garde_paliers.py checks it. python3 suite.py"""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources'); B = 'behemothmoon:'
BOSS = ('thalven', 'korvath', 'ysmera', 'legion', 'khar_zuul')


def put(path, o): p = os.path.join(RES, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w', encoding='utf-8'), indent=1, ensure_ascii=False)
def it(i): return {'item': i if ':' in i else B + i}


# five transcended pieces, one of each boss, about a fragment of the lost world
def piece(b): return {'type': 'forge:partial_nbt', 'items': [f'{B}{b}_{p}' for p in ('helmet', 'chestplate', 'leggings', 'boots')], 'nbt': '{Transcende:1b}'}


put('data/behemothmoon/recipes/fusion/blason_des_cinq.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['TKO', 'HMH', 'YHL'],
    'key': {'T': piece('thalven'), 'K': piece('khar_zuul'), 'O': piece('korvath'), 'Y': piece('ysmera'), 'L': piece('legion'), 'M': it('khar_zuul_meteor'), 'H': it('heliorite_block')}, 'result': it('blason_des_cinq')})
put('assets/behemothmoon/models/item/blason_des_cinq.json', {'parent': 'item/generated', 'textures': {'layer0': B + 'item/liens/blason_des_cinq'}})
# the scrolls: what the boss leaves, heliorite, legendary ink (Iron's Spells' last ink), paper
SORT = {'thalven': ('thalven_geode', 'thalven_moon'), 'korvath': ('korvath_ingot', 'korvath_verdict'), 'ysmera': ('ysmera_sun', 'ysmera_ray'), 'legion': ('legion_scale', 'legion_crescents'), 'khar_zuul': ('khar_zuul_meteor', 'khar_zuul_black_sun')}
for b, (m, s) in SORT.items():
    put(f'data/behemothmoon/recipes/sorts/{s}.json', {'conditions': [{'type': 'forge:mod_loaded', 'modid': 'irons_spellbooks'}], 'type': 'behemothmoon:parchemin', 'boss': b, 'ingredients': [it(m), it('heliorite'), it('irons_spellbooks:legendary_ink'), it('minecraft:paper')]})
