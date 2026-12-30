"""v2.49.0 - lot 7: recipes (each asks for something won on Behemoon and gives only our own things), tags, loot, the ore's place in the ground, Epic Fight and Better
Combat. python3 donnees.py"""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources'); B = 'behemothmoon:'


def put(path, o): p = os.path.join(RES, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w', encoding='utf-8'), indent=1, ensure_ascii=False)
def it(i, n=None): o = {'tag': i[1:]} if i[0] == '#' else {'item': i if ':' in i else B + i}; return o if n is None else {**o, 'count': n}
def si(*m): return {'conditions': [{'type': 'forge:mod_loaded', 'modid': x} for x in m]} if m else {}
def R(n, o): put(f'data/behemothmoon/recipes/alliances/{n}.json', o)
def shaped(n, pat, key, *mods, count=1): R(n, {**si(*mods), 'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pat, 'key': {k: it(v) for k, v in key.items()}, 'result': it(n, count)})
def shapeless(n, out, ing, *mods, count=1): R(n, {**si(*mods), 'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [it(i) for i in ing], 'result': it(out, count)})


# ------------------------------------------------------------------ black nickel
for k, t in (('smelting', 200), ('blasting', 100)):
    for s in ('raw_black_nickel', 'black_nickel_ore'): R(f'black_nickel_{k}_{s}', {'type': 'minecraft:' + k, 'category': 'misc', 'ingredient': it(s), 'result': B + 'black_nickel_ingot', 'experience': 2.0, 'cookingtime': t})
shaped('black_nickel_block', ['NNN'] * 3, {'N': 'black_nickel_ingot'}); shapeless('black_nickel_ingot_from_block', 'black_nickel_ingot', ['black_nickel_block'], count=9)
R('create/black_nickel_ore', {**si('create'), 'type': 'create:crushing', 'ingredients': [it('black_nickel_ore')], 'processingTime': 400, 'results': [it('raw_black_nickel', 2), {**it('raw_black_nickel'), 'chance': 0.25}, {**it('create:experience_nugget'), 'chance': 0.75}]})
R('mekanism/black_nickel_ore', {**si('mekanism'), 'type': 'mekanism:enriching', 'input': {'ingredient': it('black_nickel_ore')}, 'output': it('raw_black_nickel', 2)})

# ------------------------------------------------------------------ the neighbours
shaped('bruleur_de_vesh', ['NEN', 'SBS', 'NCN'], {'N': 'black_nickel_ingot', 'E': 'braise_de_vesh', 'S': 'sanguinite_block', 'B': 'create:blaze_burner', 'C': 'coeur_de_lava_golem'}, 'create')
def feu(n, ing, out, k, t=200, *mods): R('feu/' + n, {**si('create', *mods), 'type': B + 'feu_de_vesh', 'ingredients': [it(i, c) for i, c in ing], 'result': it(out, k), 'time': t})
feu('black_nickel', [('raw_black_nickel', 2), ('lunar_coal', 1)], 'black_nickel_ingot', 5); feu('lunar_silver', [('raw_lunar_silver', 4), ('lunar_coal', 1)], 'lunar_silver_ingot', 14); feu('sanguinite', [('raw_sanguinite', 4), ('lunar_coal', 1)], 'sanguinite_ingot', 14)
feu('ignitium', [('cataclysm:ignitium_ingot', 1), ('sanguinite_ingot', 4), ('heliorite', 1)], 'ignitium_ecarlate', 2, 400, 'cataclysm'); feu('cursium', [('cataclysm:cursium_ingot', 1), ('lunar_silver_ingot', 4), ('heliorite', 1)], 'cursium_lunaire', 2, 400, 'cataclysm')

shaped('module_lunaire', ['AVA', 'NMN', 'AEA'], {'A': 'mekanism:alloy_atomic', 'V': 'verre_d_etoile', 'N': 'black_nickel_ingot', 'M': 'mekanism:module_base', 'E': 'ecaille_de_vesh'}, 'mekanism')
shaped('composant_heliorite', ['CNC', 'NPN', 'CHC'], {'C': 'ae2:cell_component_256k', 'N': 'black_nickel_ingot', 'P': 'processeur_lunaire', 'H': 'heliorite_block'}, 'ae2')
shapeless('cellule_heliorite', 'cellule_heliorite', ['composant_heliorite', 'ae2:item_cell_housing'], 'ae2'); shapeless('cellule_heliorite_fluide', 'cellule_heliorite_fluide', ['composant_heliorite', 'ae2:fluid_cell_housing'], 'ae2')
for n, c in (('disque_heliorite', '64k_storage_part'), ('disque_heliorite_fluide', '4096k_fluid_storage_part')):
    shaped(n, ['CNC', 'NPN', 'CHC'], {'C': 'refinedstorage:' + c, 'N': 'black_nickel_ingot', 'P': 'refinedstorage:advanced_processor', 'H': 'heliorite_block'}, 'refinedstorage')
AN = 'ars_nouveau:'
for n, l in (('sceau_de_sang', ('verre_d_etoile', 'sanguinite_block', 'legion_scale', AN + 'fire_essence', AN + 'fire_essence')), ('lumiere_de_jade', ('verre_d_etoile', 'etoffe_de_jade', 'etoffe_de_jade', AN + 'water_essence', AN + 'abjuration_essence')),
             ('maree_lunaire', ('verre_d_etoile', 'crescent_crystal', 'crescent_crystal', AN + 'water_essence', AN + 'manipulation_essence'))):
    R('glyph_' + n, {**si('ars_nouveau'), 'type': AN + 'glyph', 'count': 1, 'exp': 160, 'inputItems': [{'item': it(i)} for i in l], 'output': B + 'glyph_' + n})
OC = 'occultism:'
def rite(n, livre, pentacle, l): R('rituel/' + n, {**si('occultism'), 'type': OC + 'ritual', 'ritual_type': OC + 'craft', 'activation_item': it(OC + 'book_of_binding_bound_' + livre), 'pentacle_id': OC + 'craft_' + pentacle, 'duration': 60, 'ritual_dummy': it(n), 'ingredients': [it(i) for i in l], 'result': it(n)})
rite('serment_legionnaire', 'afrit', 'afrit', ['sanguinite_ingot', 'sanguinite_ingot', 'sanguinite_ingot', 'fragment_de_basalte', 'verre_d_etoile', 'minecraft:chain'])
rite('sifflet_picore_lune', 'foliot', 'foliot', ['lunar_silver_ingot', 'lunar_silver_ingot', 'crescent_crystal', 'verre_d_etoile', 'graines_seigle_embruns', 'minecraft:feather'])
R('focus_ecarlate', {**si('goety'), 'type': 'goety:ritual', 'ritual_type': 'goety:craft', 'activation_item': it('goety:empty_focus'), 'craftType': 'necroturgy', 'soulCost': 5, 'duration': 30,
                     'ingredients': [it(i) for i in ('sanguinite_block', 'sanguinite_block', 'verre_d_etoile', 'black_nickel_ingot', 'fragment_de_basalte', 'legion_scale', 'goety:ectoplasm', 'goety:ectoplasm')], 'result': it('focus_ecarlate')})
R('sang_ysmera', {**si('evilcraft'), 'type': 'evilcraft:blood_infuser', 'item': B + 'ysmera_sun', 'fluid': {'fluid': 'evilcraft:blood', 'amount': 10000}, 'result': it('sang_ysmera'), 'duration': 600, 'xp': 20.0})
shaped('soif_ysmera', [' V ', 'PFP', 'NSN'], {'V': 'verre_d_etoile', 'P': 'evilcraft:dark_power_gem', 'F': 'sang_ysmera', 'S': 'heliorite_sword', 'N': 'black_nickel_ingot'}, 'evilcraft')
shaped('quille_selenite', ['  G', 'NPG', 'BN '], {'G': 'selenite_gem', 'B': 'selenite_block', 'N': 'black_nickel_ingot', 'P': 'immersive_aircraft:enhanced_propeller'}, 'immersive_aircraft')
put('data/behemothmoon/aircraft_upgrades/quille_selenite.json', {'engineSpeed': 0.3, 'fuel': -0.1, 'durability': 0.2, 'wind': -0.25})

# ------------------------------------------------------------------ what falls from the blocks
def drop(n, pools): put(f'data/behemothmoon/loot_tables/blocks/{n}.json', {'type': 'minecraft:block', 'pools': pools})
silk = {'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}; solid = [{'condition': 'minecraft:survives_explosion'}]
fort = {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}
def ou(n, other, f): return [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': B + n, 'conditions': [silk]}, {'type': 'minecraft:item', 'name': B + other, 'functions': f}]}]}]
drop('black_nickel_ore', ou('black_nickel_ore', 'raw_black_nickel', [fort, {'function': 'minecraft:explosion_decay'}]))
drop('etoile_tombee', ou('etoile_tombee', 'verre_d_etoile', [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 4}}, {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:uniform_bonus_count', 'parameters': {'bonusMultiplier': 1}}]))
for n in ('black_nickel_block', 'bruleur_de_vesh'): drop(n, [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': B + n}], 'conditions': solid}])

# ------------------------------------------------------------------ tags
def tag(path, vals, opt=()):
    p = os.path.join(RES, 'data', path + '.json'); o = json.load(open(p, encoding='utf-8')) if os.path.exists(p) else {'replace': False, 'values': []}
    have = {v if isinstance(v, str) else v['id'] for v in o['values']}
    o['values'] += [v for v in vals if v not in have] + [{'id': v, 'required': False} for v in opt if v not in have]; put('data/' + path + '.json', o)
for k in ('blocks', 'items'):
    tag(f'forge/tags/{k}/ores', [B + 'black_nickel_ore']); tag(f'forge/tags/{k}/ores/black_nickel', [B + 'black_nickel_ore']); tag(f'forge/tags/{k}/storage_blocks/black_nickel', [B + 'black_nickel_block']); tag(f'forge/tags/{k}/storage_blocks', [B + 'black_nickel_block'])
tag('forge/tags/items/ingots/black_nickel', [B + 'black_nickel_ingot']); tag('forge/tags/items/ingots', [B + 'black_nickel_ingot']); tag('forge/tags/items/raw_materials/black_nickel', [B + 'raw_black_nickel']); tag('forge/tags/items/raw_materials', [B + 'raw_black_nickel'])
tag('minecraft/tags/blocks/mineable/pickaxe', [B + x for x in ('black_nickel_ore', 'black_nickel_block', 'etoile_tombee')], [B + 'bruleur_de_vesh']); tag('forge/tags/blocks/needs_netherite_tool', [B + 'black_nickel_ore']); tag('minecraft/tags/blocks/needs_diamond_tool', [B + 'black_nickel_block'])
tag('minecraft/tags/items/swords', [B + 'soif_ysmera']); tag('minecraft/tags/items/beacon_payment_items', [B + 'black_nickel_ingot']); tag('minecraft/tags/blocks/beacon_base_blocks', [B + 'black_nickel_block'])
tag('behemothmoon/tags/entity_types/asservissables', [B + 'legionnaire_de_ligne']); tag('behemothmoon/tags/entity_types/relevables', [B + 'legionnaire_de_ligne', B + 'briseur_ecarlate'])
tag('create/tags/blocks/wrench_pickup', [], [B + 'bruleur_de_vesh'])

# ------------------------------------------------------------------ in the ground: the very bottom of the scarlet lands, three small veins a chunk
put('data/behemothmoon/worldgen/configured_feature/behemoon/black_nickel_ore.json', {'type': 'minecraft:ore', 'config': {'size': 4, 'discard_chance_on_air_exposure': 0.5,
    'targets': [{'target': {'predicate_type': 'minecraft:block_match', 'block': B + 'deep_lunar_stone'}, 'state': {'Name': B + 'black_nickel_ore'}}]}})
put('data/behemothmoon/worldgen/placed_feature/behemoon/black_nickel_ore.json', {'feature': B + 'behemoon/black_nickel_ore', 'placement': [{'type': 'minecraft:count', 'count': 4}, {'type': 'minecraft:in_square'},
    {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': -62}, 'max_inclusive': {'absolute': -44}}}, {'type': 'minecraft:biome'}]})
for b in ('scarlet_sea', 'scarlet_wastes'):
    p = os.path.join(RES, f'data/behemothmoon/worldgen/biome/{b}.json'); s = open(p, encoding='utf-8').read(); a = '"behemothmoon:behemoon/sanguinite_ore_deep",'
    if 'black_nickel_ore' not in s:
        assert s.count(a) == 1, b; i = s.index(a); ind = s[s.rindex('\n', 0, i):i]; s = s.replace(a, a + ind + '"behemothmoon:behemoon/black_nickel_ore",'); open(p, 'w', encoding='utf-8').write(s)

# ------------------------------------------------------------------ Epic Fight, Better Combat
put('data/behemothmoon/capabilities/weapons/soif_ysmera.json', {'type': 'epicfight:longsword', 'attributes': {'common': {'armor_negation': 15.0, 'impact': 2.0, 'max_strikes': 3}}})
put('data/behemothmoon/weapon_attributes/soif_ysmera.json', {'parent': 'bettercombat:claymore', 'attributes': {'attack_range': 3.1}})
