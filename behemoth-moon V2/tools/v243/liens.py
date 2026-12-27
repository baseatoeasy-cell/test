# v2.43.0 - the links with the pack's other mods, first lot (Alexandre, 27/12): the ores in the machines (Create, Mekanism), the seeds
# (Mystical Agriculture), the bees (Productive Bees), the data models (Hostile Neural Networks), the pots (Botany Pots) and the gems
# (Apotheosis). Every file asks for its mod: without it, nothing is loaded. The formats are those of each mod's own files.
import json, os, shutil
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources')
R = RES + '/data/behemothmoon/recipes/liens'
shutil.rmtree(R, ignore_errors=True)
B = 'behemothmoon:'
METAUX = ('lunar_silver', 'sanguinite')


def put(path, o):
    p = os.path.join(RES, path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(o, open(p, 'w', encoding='utf-8'), indent=1, ensure_ascii=False)


def mod(*m):
    return [{'type': 'forge:mod_loaded', 'modid': i} for i in m]


def rec(name, m, o):
    put(f'data/behemothmoon/recipes/liens/{name}.json', {'conditions': mod(*m.split('+')), **o})


def item(i, n=1, **k):
    return {'item': i, **({'count': n} if n > 1 else {}), **k}


def tag(t, vals, ns='forge', replace=False, kind='items'):
    put(f'data/{ns}/tags/{kind}/{t}.json', {'replace': replace, 'values': vals})


# ------------------------------------------------------------------ what every machine looks for: one tag per metal
for m in METAUX:
    tag(f'raw_materials/{m}', [f'{B}raw_{m}'])
    tag(f'nuggets/{m}', [f'{B}{m}_nugget'])
    tag(f'storage_blocks/{m}', [f'{B}{m}_block'])
    tag(f'storage_blocks/raw_{m}', [f'{B}raw_{m}_block'])
    for k in ('storage_blocks',):
        tag(f'{k}/{m}', [f'{B}{m}_block'], kind='blocks')
        tag(f'{k}/raw_{m}', [f'{B}raw_{m}_block'], kind='blocks')
    opt = lambda i: {'id': i, 'required': False}
    tag(f'dusts/{m}', [opt(f'{B}dust_{m}')])
    tag(f'dirty_dusts/{m}', [opt(f'{B}dirty_dust_{m}')], 'mekanism')
    tag(f'clumps/{m}', [opt(f'{B}clump_{m}')], 'mekanism')
    tag(f'shards/{m}', [opt(f'{B}shard_{m}')], 'mekanism')
tag('dusts', [{'id': f'#forge:dusts/{m}', 'required': False} for m in METAUX])
tag('dirty_dusts', [{'id': f'#mekanism:dirty_dusts/{m}', 'required': False} for m in METAUX], 'mekanism')
tag('clumps', [{'id': f'#mekanism:clumps/{m}', 'required': False} for m in METAUX], 'mekanism')
tag('shards', [{'id': f'#mekanism:shards/{m}', 'required': False} for m in METAUX], 'mekanism')
tag('crushed_raw_materials', [{'id': f'{B}crushed_raw_{m}', 'required': False} for m in METAUX], 'create')
tag('storage_blocks/heliorite', [B + 'heliorite_block'])
tag('storage_blocks/heliorite', [B + 'heliorite_block'], kind='blocks')
tag('storage_blocks/selenite', [B + 'selenite_block'])
tag('storage_blocks/selenite', [B + 'selenite_block'], kind='blocks')
tag('gems/heliorite', [B + 'heliorite'])
tag('ores/heliorite', [B + 'deep_heliorite_ore'])

# ------------------------------------------------------------------ 6. Create: wheels, water, furnace (x 1.75; x 2.25 for the deep ores)
XP = {'item': 'create:experience_nugget', 'chance': 0.75}
COBBLE, DEEP = B + 'cobbled_lunar_stone', B + 'cobbled_deep_lunar_stone'
for m in METAUX:
    c = f'{B}crushed_raw_{m}'
    cr = lambda ing, t, res: {'type': 'create:crushing', 'ingredients': [ing], 'processingTime': t, 'results': res}
    rec(f'create/crushing/{m}_ore', 'create', cr(item(f'{B}{m}_ore'), 300, [item(c), item(c, chance=0.75), XP, item(COBBLE, chance=0.125)]))
    rec(f'create/crushing/deep_{m}_ore', 'create', cr(item(f'{B}deep_{m}_ore'), 400, [item(c, 2), item(c, chance=0.25), XP, item(DEEP, chance=0.125)]))
    rec(f'create/crushing/raw_{m}', 'create', cr({'tag': f'forge:raw_materials/{m}'}, 400, [item(c), XP]))
    rec(f'create/crushing/raw_{m}_block', 'create', cr({'tag': f'forge:storage_blocks/raw_{m}'}, 400, [item(c, 9), {**XP, 'count': 9}]))
    rec(f'create/splashing/crushed_raw_{m}', 'create', {'type': 'create:splashing', 'ingredients': [item(c)], 'results': [
        item(f'{B}{m}_nugget', 9), item(B + 'selenite_gem', chance=0.05) if m == 'lunar_silver' else item('minecraft:redstone', chance=0.5)]})
    for t, n in (('smelting', 200), ('blasting', 100)):
        rec(f'create/{t}/{m}_from_crushed', 'create', {'type': 'minecraft:' + t, 'category': 'misc', 'cookingtime': n, 'experience': 0.1, 'ingredient': item(c), 'result': f'{B}{m}_ingot'})
for d, t, n in (('', 350, 1), ('deep_', 450, 2)):
    rec(f'create/crushing/{d}selenite_ore', 'create', {'type': 'create:crushing', 'ingredients': [item(f'{B}{d}selenite_ore')], 'processingTime': t,
        'results': [item(B + 'selenite_gem', n), item(B + 'selenite_gem', chance=0.75 if n == 1 else 0.25), XP, item(DEEP if d else COBBLE, chance=0.125)]})

# ------------------------------------------------------------------ 7. Create: the tempering plates I to III on a line, at the press's own price
IN = B + 'plaque_inachevee'
def plaque(n, start, *steps):
    seq = []
    for k in steps:
        st = {'press': ('create:pressing', [item(IN)])}.get(k) or (('create:filling', [item(IN), {'fluid': 'minecraft:lava', 'nbt': {}, 'amount': k}]) if isinstance(k, int) else ('create:deploying', [item(IN), item(B + k)]))
        seq.append({'type': st[0], 'ingredients': st[1], 'results': [item(IN)]})
    rec(f'create/plaque_trempe_{n}', 'create', {'type': 'create:sequenced_assembly', 'ingredient': item(B + start), 'loops': 1, 'results': [item(f'{B}plaque_trempe_{n}')], 'sequence': seq, 'transitionalItem': item(IN)})
plaque(1, 'sanguinite_ingot', 250, 'sanguinite_ingot', 'press', 'press')
plaque(2, 'sanguinite_ingot', 'fragment_de_basalte', 500, 'sanguinite_ingot', 'press', 'sanguinite_ingot', 'press', 'sanguinite_ingot', 'press')
plaque(3, 'sanguinite_block', 'coeur_de_lava_golem', 1000, 'press', 'ecaille_de_vesh', 'press', 'press')

# ------------------------------------------------------------------ 6. Mekanism: x2 enriched, x3 purified, x4 injected; heliorite x2, by antimatter only
def mek(kind, ing, out, n=1, amount=1, gas=None, ga=1):
    o = {'type': 'mekanism:' + kind}
    i = {**({'amount': amount} if amount > 1 else {}), 'ingredient': ing}
    if gas:
        o['chemicalInput'] = {'amount': ga, 'gas': 'mekanism:' + gas}
        o['itemInput'] = i
    else:
        o['input'] = i
    o['output'] = item(out, n)
    return o
for m in METAUX:
    T = lambda t: {'tag': t}
    ore, raw, blk = T(f'forge:ores/{m}'), T(f'forge:raw_materials/{m}'), T(f'forge:storage_blocks/raw_{m}')
    dust, dirty, clump, shard = (f'{B}{k}_{m}' for k in ('dust', 'dirty_dust', 'clump', 'shard'))
    P = f'mekanism/{m}/'
    rec(P + 'dust/from_ore', 'mekanism', mek('enriching', ore, dust, 2))
    rec(P + 'dust/from_raw_ore', 'mekanism', mek('enriching', raw, dust, 4, 3))
    rec(P + 'dust/from_raw_block', 'mekanism', mek('enriching', blk, dust, 12))
    rec(P + 'dust/from_dirty_dust', 'mekanism', mek('enriching', T(f'mekanism:dirty_dusts/{m}'), dust))
    rec(P + 'dust/from_ingot', 'mekanism', mek('crushing', T(f'forge:ingots/{m}'), dust))
    rec(P + 'dirty_dust/from_clump', 'mekanism', mek('crushing', T(f'mekanism:clumps/{m}'), dirty))
    rec(P + 'clump/from_ore', 'mekanism', mek('purifying', ore, clump, 3, 1, 'oxygen'))
    rec(P + 'clump/from_raw_ore', 'mekanism', mek('purifying', raw, clump, 2, 1, 'oxygen'))
    rec(P + 'clump/from_raw_block', 'mekanism', mek('purifying', blk, clump, 18, 1, 'oxygen', 2))
    rec(P + 'clump/from_shard', 'mekanism', mek('purifying', T(f'mekanism:shards/{m}'), clump, 1, 1, 'oxygen'))
    rec(P + 'shard/from_ore', 'mekanism', mek('injecting', ore, shard, 4, 1, 'hydrogen_chloride'))
    rec(P + 'shard/from_raw_ore', 'mekanism', mek('injecting', raw, shard, 8, 3, 'hydrogen_chloride'))
    rec(P + 'shard/from_raw_block', 'mekanism', mek('injecting', blk, shard, 24, 1, 'hydrogen_chloride', 2))
    for t, n in (('smelting', 200), ('blasting', 100)):
        rec(f'{P}ingot/{t}', 'mekanism', {'type': 'minecraft:' + t, 'category': 'misc', 'cookingtime': n, 'experience': 0.3, 'ingredient': T(f'forge:dusts/{m}'), 'result': f'{B}{m}_ingot'})
rec('mekanism/selenite_gem', 'mekanism', mek('enriching', {'tag': 'forge:ores/selenite'}, B + 'selenite_gem', 2))
rec('mekanism/heliorite', 'mekanism', mek('injecting', {'tag': 'forge:ores/heliorite'}, B + 'heliorite', 2, 1, 'antimatter'))

# ------------------------------------------------------------------ 16, 17. Mystical Agriculture (the crops themselves: liens/CulturesMystiques.java)
MA = 'mysticalagriculture:'
FULL = ['EEE', 'EEE', 'EEE']; RING = ['EEE', 'E E', 'EEE']; CROSS = [' E ', 'EEE', ' E ']; SQ = ['EE', 'EE']
def essence(crop, out, n, pat, m='mysticalagriculture'):
    rec(f'mysticalagriculture/essence/{out}', m, {'type': 'cucumber:shaped_no_mirror', 'pattern': pat, 'key': {'E': item(f'{MA}{crop}_essence')}, 'result': {'item': B + out, 'count': n}})
essence('lunar_silver', 'lunar_silver_ingot', 2, RING)
essence('sanguinite', 'sanguinite_ingot', 2, RING)
essence('selenite', 'selenite_gem', 2, RING)
essence('heliorite', 'heliorite', 1, FULL, 'mysticalagriculture+mysticalagradditions')
essence('drake_de_vesh', 'ecaille_de_vesh', 2, RING)
essence('lava_golem', 'fragment_de_basalte', 4, RING)
essence('valcorne', 'criniere_valcorne', 4, RING)
essence('valcorne', 'peau_valcorne', 3, CROSS)
# the seed of heliorite: insanium, two blocks, and what two great beasts of Behemoon leave
ins = item('mysticalagradditions:insanium_essence')
rec('mysticalagriculture/heliorite_seeds', 'mysticalagriculture+mysticalagradditions', {'type': MA + 'infusion', 'input': item(MA + 'prosperity_seed_base'),
    'ingredients': [item(B + 'heliorite_block'), ins, item(B + 'syrkha_crystal'), ins, item(B + 'heliorite_block'), ins, item(B + 'coeur_de_lava_golem'), ins], 'result': item(MA + 'heliorite_seeds')})
for c in ('lunar_silver', 'sanguinite', 'selenite', 'heliorite', 'drake_de_vesh', 'lava_golem', 'valcorne'):
    t = 'mob' if c in ('drake_de_vesh', 'lava_golem', 'valcorne') else 'resource'
    put(f'assets/mysticalagriculture/blockstates/{c}_crop.json', {'variants': {f'age={i}': {'model': f'{MA}block/mystical_{t}_crop_{i}' if i < 7 else f'{B}block/liens/{c}_crop'} for i in range(8)}})
    put(f'assets/behemothmoon/models/block/liens/{c}_crop.json', {'parent': f'{MA}block/mystical_{t}_crop_7', 'textures': {'flower': f'{B}block/flower/{c}_flower'}})
    for k, d in (('essence', 'essence'), ('seeds', 'seeds')):
        put(f'assets/mysticalagriculture/models/item/{c}_{k}.json', {'parent': 'item/generated', 'textures': {'layer0': f'{B}item/{d}/{c}_{k}'}})

# ------------------------------------------------------------------ 18. Productive Bees
PB = 'productivebees:'
put('data/behemothmoon/tags/blocks/fleurs_du_val.json', {'replace': False, 'values': [B + i for i in ('jade_bell', 'selenite_rose', 'jade_blossom_leaves', 'jade_fern')]})
put('data/behemothmoon/tags/worldgen/biome/val.json', {'replace': False, 'values': [B + 'selenian_vale']})
BEES = {
    'jade_du_val': dict(primaryColor='#3fbf8f', secondaryColor='#1d5c4a', particleColor='#8ff0c8', renderer='default_foliage', size=0.9, attributes={'productivity': 1, 'temper': 0, 'endurance': 1}, breedingItem=B + 'pollen_jade'),
    'lunar_silver': dict(primaryColor='#c9c5e6', secondaryColor='#5a5580', particleColor='#e8e4ff', size=0.8, attributes={'productivity': 1, 'temper': 1, 'endurance': 2}, breedingItem=B + 'lunar_silver_nugget', breedingItemCount=4),
    'sanguinite': dict(primaryColor='#c62f2f', secondaryColor='#3a0a10', particleColor='#ff8a5c', size=0.9, attributes={'productivity': 1, 'temper': 2, 'endurance': 2}, fireproof=True, breedingItem=B + 'sanguinite_nugget', breedingItemCount=4),
    'heliorite': dict(primaryColor='#f1d488', secondaryColor='#8a5a18', tertiaryColor='#d99a2b', particleColor='#fff2b8', renderer='default_crystal', size=0.7, attributes={'productivity': 0, 'temper': 2, 'endurance': 3}, breedingItem=B + 'heliorite', fireproof=True),
}
for b, o in BEES.items():
    put(f'data/behemothmoon/productivebees/{b}.json', {'conditions': mod('productivebees'), 'flowerTag': B + 'fleurs_du_val', **o})
ex = lambda *b: [{'type': PB + 'bee_exists', 'bee': B + i} for i in b]
def bee(name, o, *b):
    put(f'data/behemothmoon/recipes/liens/productivebees/{name}.json', {'conditions': mod('productivebees') + ex(*b), **o})
bee('jade_du_val_nid', {'type': PB + 'bee_spawning', 'ingredient': item(PB + 'stone_nest'), 'results': [{'bee': B + 'jade_du_val'}], 'spawn_item': item(B + 'pollen_jade'), 'biomes': '#behemothmoon:val'}, 'jade_du_val')
conv = lambda src, res, it: {'type': PB + 'bee_conversion', 'source': B + src, 'result': B + res, 'item': it}
bee('lunar_silver_conversion', conv('jade_du_val', 'lunar_silver', item(B + 'lunar_silver_block')), 'jade_du_val', 'lunar_silver')
bee('sanguinite_conversion', conv('jade_du_val', 'sanguinite', item(B + 'sanguinite_block')), 'jade_du_val', 'sanguinite')
bee('heliorite_naissance', {'type': PB + 'bee_breeding', 'parent1': B + 'lunar_silver', 'parent2': B + 'sanguinite', 'offspring': [B + 'heliorite']}, 'lunar_silver', 'sanguinite', 'heliorite')
def comb(b, *res):
    bee(f'centrifuge/{b}', {'type': PB + 'centrifuge', 'ingredient': {'type': 'forge:nbt', 'item': PB + 'configurable_honeycomb', 'nbt': {'EntityTag': {'type': B + b}}},
        'outputs': [*res, {'item': {'tag': 'forge:wax'}}, {'fluid': {'fluid': PB + 'honey'}, 'amount': 50}]}, b)
comb('jade_du_val', {'item': item(B + 'pollen_jade'), 'min': 1, 'max': 1, 'chance': 60}, {'item': item(B + 'jade_spike'), 'min': 1, 'max': 1, 'chance': 10})
comb('lunar_silver', {'item': item(B + 'lunar_silver_nugget'), 'min': 1, 'max': 3, 'chance': 70})
comb('sanguinite', {'item': item(B + 'sanguinite_nugget'), 'min': 1, 'max': 3, 'chance': 60})
comb('heliorite', {'item': item(B + 'heliorite'), 'min': 1, 'max': 1, 'chance': 2})

# ------------------------------------------------------------------ 19. Hostile Neural Networks
HN = 'hostilenetworks:'
def modele(name, entity, color, cost, drops, scale=1.0, y=0.0):
    put(f'data/behemothmoon/data_models/{name}.json', {'conditions': mod('hostilenetworks'), 'entity': entity, 'variants': [], 'name': 'entity.' + entity.replace(':', '.'), 'name_color': color, 'gui_scale': scale,
        'gui_x_offset': 0, 'gui_y_offset': y, 'gui_z_offset': 0, 'sim_cost': cost, 'input': item(HN + 'prediction_matrix'), 'base_drop': item(B + 'behemoon_prediction'),
        'trivia': f'behemothmoon.trivia.{name}', 'fabricator_drops': [item(i, n) for i, n in drops]})
modele('tracker', B + 'behemoth_stalker', '#8A5CFF', 1024, [(B + 'behemoth_shard', 2)], 0.8)
modele('legionnaire', B + 'legionnaire_de_ligne', '#B0221A', 1024, [(B + 'sanguinite_nugget', 8), ('minecraft:iron_ingot', 8)])
modele('drake_de_vesh', B + 'drake_de_vesh', '#E0482C', 3072, [(B + 'ecaille_de_vesh', 3), (B + 'syrkha_membrane', 1)], 0.35, -0.2)
modele('lava_golem', B + 'lava_golem', '#FF7A20', 2560, [(B + 'fragment_de_basalte', 6), (B + 'lunar_coal', 8)], 0.4, -0.2)
pr = item(B + 'behemoon_prediction')
def prediction(name, other, out, n):
    rec(f'hostilenetworks/{name}', 'hostilenetworks', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [pr] * 4 + [item(other)], 'result': {'item': out, 'count': n}})
prediction('pierre_lunaire', 'minecraft:cobblestone', B + 'cobbled_lunar_stone', 32)
prediction('charbon_lunaire', 'minecraft:coal', B + 'lunar_coal', 6)
prediction('argent_lunaire', 'minecraft:iron_nugget', B + 'raw_lunar_silver', 1)
prediction('selenite', 'minecraft:amethyst_shard', B + 'selenite_gem', 1)

# ------------------------------------------------------------------ 20. Botany Pots
def sol(b, cat, k):
    rec(f'botanypots/sol/{b}', 'botanypots', {'type': 'botanypots:soil', 'input': item(B + b), 'display': {'block': B + b}, 'categories': cat, 'growthModifier': k})
sol('selenian_soil', ['dirt', 'selenien'], 1.0)
sol('selenian_grass', ['dirt', 'grass', 'selenien'], 1.0)
sol('selenian_farmland', ['dirt', 'farmland', 'selenien'], 1.15)
def pot(name, seed, ticks, display, drops, cat=('dirt', 'farmland')):
    rec(f'botanypots/culture/{name}', 'botanypots', {'type': 'botanypots:crop', 'seed': item(B + seed), 'categories': list(cat), 'growthTicks': ticks, 'display': display,
        'drops': [{'chance': c, 'output': item(B + i), 'minRolls': a, 'maxRolls': b} for i, c, a, b in drops]})
age = lambda b: {'type': 'botanypots:aging', 'block': B + b}
pot('orge_ilun', 'graines_orge_ilun', 1400, age('orge_ilun_culture'), [('orge_ilun', 1.0, 1, 2), ('graines_orge_ilun', 0.05, 1, 1)])
pot('seigle_embruns', 'graines_seigle_embruns', 1400, age('culture_seigle_embruns'), [('seigle_embruns', 1.0, 1, 2), ('graines_seigle_embruns', 0.05, 1, 1)])
pot('prunellier', 'bouture_prunellier', 2000, age('prunellier_du_croissant'), [('prunelle_du_croissant', 1.0, 2, 3), ('bouture_prunellier', 0.05, 1, 1)])
pot('jade', 'jade_sapling', 2800, {'block': B + 'jade_sapling'}, [('jade_log', 1.0, 2, 4), ('jade_sapling', 0.10, 1, 1), ('jade_leaves', 0.35, 1, 2)], ['selenien'])

# ------------------------------------------------------------------ 24. Apotheosis: four gems, on Behemoon only
RARE = ('rare', 'epic', 'mythic', 'ancient')
def val(*v):
    return dict(zip(RARE[-len(v):], v))
CL = {'helmet': ['helmet'], 'chestplate': ['chestplate'], 'leggings': ['leggings'], 'boots': ['boots'], 'shield': ['shield'], 'light_weapon': ['sword', 'trident'], 'heavy_weapon': ['heavy_weapon'],
      'ranged_weapon': ['bow', 'crossbow'], 'pickaxe': ['pickaxe'], 'breaker': ['pickaxe', 'shovel']}
def attr(c, a, op, *v):
    return {'type': 'apotheosis:attribute', 'gem_class': {'key': c, 'types': CL[c]}, 'attribute': a, 'operation': op, 'values': val(*v)}
def eff(c, e, target, *v):
    return {'type': 'apotheosis:mob_effect', 'gem_class': {'key': c, 'types': CL[c]}, 'mob_effect': e, 'target': target, 'values': {r: dict(duration=d, amplifier=a, cooldown=k) for r, (d, a, k) in zip(RARE[-len(v):], v)}}
AL = 'attributeslib:'; MC = 'minecraft:generic.'
GEMS = {
    # the Val: to live, to mend, to dig
    'val': [attr('chestplate', AL + 'healing_received', 'ADDITION', .10, .15, .20, .30), attr('helmet', MC + 'max_health', 'ADDITION', 2, 4, 6, 10), attr('breaker', AL + 'mining_speed', 'MULTIPLY_TOTAL', .15, .25, .35, .50),
            eff('shield', 'minecraft:regeneration', "block_self", (100, 0, 600), (120, 0, 500), (140, 1, 500), (160, 1, 400)), attr('light_weapon', AL + 'life_steal', 'ADDITION', .04, .06, .08, .12)],
    # the Croissant: the tide, the cold, the far shot
    'croissant': [attr('light_weapon', AL + 'cold_damage', 'ADDITION', 4, 6, 8, 11), attr('ranged_weapon', AL + 'arrow_velocity', 'MULTIPLY_TOTAL', .10, .15, .20, .30), attr('boots', MC + 'movement_speed', 'MULTIPLY_TOTAL', .06, .09, .12, .18),
                  attr('leggings', 'forge:swim_speed', 'MULTIPLY_TOTAL', .25, .40, .55, .80), attr('helmet', AL + 'experience_gained', 'ADDITION', .10, .15, .20, .30)],
    # the Legion: armour, and what goes through armour
    'legion': [attr('heavy_weapon', AL + 'armor_pierce', 'ADDITION', 4, 6, 8, 12), attr('light_weapon', AL + 'crit_damage', 'ADDITION', .15, .20, .30, .45), attr('chestplate', MC + 'armor', 'ADDITION', 3, 4, 6, 9),
               attr('shield', MC + 'armor_toughness', 'ADDITION', 2, 3, 4, 6), attr('leggings', MC + 'knockback_resistance', 'ADDITION', .10, .15, .20, .30)],
    # Vesh: fire, and the last blow
    'vesh': [attr('heavy_weapon', AL + 'fire_damage', 'ADDITION', 8, 10.5, 14), attr('light_weapon', AL + 'current_hp_damage', 'ADDITION', .03, .045, .07), attr('ranged_weapon', AL + 'crit_chance', 'ADDITION', .10, .15, .22),
             attr('chestplate', AL + 'ghost_health', 'ADDITION', 4, 6, 10), eff('boots', 'minecraft:fire_resistance', "hurt_self", (160, 0, 600), (200, 0, 500), (300, 0, 400))],
}
for g, bonus in GEMS.items():
    put(f'data/behemothmoon/gems/{g}.json', {'conditions': mod('apotheosis'), 'weight': 8 if g != 'vesh' else 3, 'quality': 1.5, 'dimensions': [B + 'behemoon'], 'unique': True, 'min_rarity': 'rare' if g != 'vesh' else 'epic', 'bonuses': bonus})
    put(f'assets/apotheosis/models/item/gems/{g}.json', {'parent': 'item/generated', 'textures': {'layer0': f'{B}item/gems/{g}'}})

# ------------------------------------------------------------------ 13, 14. what replaces another mod's own recipe (liens/Recettes.java)
rec('remplace/aeinfinitybooster/dimension_card', 'aeinfinitybooster', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['RNR', 'NAN', 'RNR'],
    'key': {'R': item('aeinfinitybooster:infinity_card'), 'N': item('minecraft:nether_star'), 'A': item(B + 'selenian_heart')}, 'result': item('aeinfinitybooster:dimension_card')})
DE = 'draconicevolution:'
AWK = {'tag': 'forge:ingots/draconium_awakened'}; FRAG = item(B + 'khar_zuul_meteor')
for o in ('sword', 'pickaxe', 'axe', 'shovel', 'hoe', 'bow', 'chestpiece'):
    rec(f'remplace/draconicevolution/chaotic_{o}', 'draconicevolution', {'type': DE + 'fusion_crafting', 'catalyst': item(DE + 'draconic_' + o), 'tier': 'CHAOTIC', 'total_energy': 128000000,
        'ingredients': [AWK, item(DE + 'chaotic_core'), AWK, FRAG, AWK, AWK, item(DE + 'chaotic_energy_core'), AWK], 'result': item(f'{DE}chaotic_{o}')})
# (the staff made from a chaotic pickaxe, sword and shovel has paid already; the one raised from the draconic staff has not)
rec('remplace/draconicevolution/chaotic_staff_alt', 'draconicevolution', {'type': DE + 'fusion_crafting', 'catalyst': item(DE + 'draconic_staff'), 'tier': 'CHAOTIC', 'total_energy': 1024000000,
    'ingredients': [item(DE + 'medium_chaos_frag'), item(DE + 'chaotic_core'), item(DE + 'medium_chaos_frag'), item(DE + 'chaotic_energy_core'), item(DE + 'awakened_core'), item(DE + 'awakened_core'), item(DE + 'large_chaos_frag'),
                    item(DE + 'chaotic_energy_core'), item(DE + 'large_chaos_frag'), item(DE + 'chaotic_energy_core'), FRAG, FRAG, FRAG], 'result': item(DE + 'chaotic_staff')})

# ------------------------------------------------------------------ models of our own pieces
for m in METAUX:
    put(f'assets/behemothmoon/models/item/crushed_raw_{m}.json', {'parent': 'item/generated', 'textures': {'layer0': f'{B}item/liens/crushed_raw_{m}'}})
    for k in ('dust', 'dirty_dust', 'clump', 'shard'):
        put(f'assets/behemothmoon/models/item/{k}_{m}.json', {'parent': 'item/generated', 'textures': {'layer0': f'{B}item/liens/{k}_{m}'}})
put('assets/behemothmoon/models/item/plaque_inachevee.json', {'parent': 'item/generated', 'textures': {'layer0': B + 'item/liens/plaque_inachevee'}})
put('assets/behemothmoon/models/item/behemoon_prediction.json', {'parent': 'item/generated', 'textures': {'layer0': B + 'item/liens/behemoon_prediction'}})
print('liens: ' + str(sum(len(f) for _, _, f in os.walk(R))) + ' recipes')
