"""v2.44.0 - the data of the package "fusion": the five arts and their alloy, the grafts, the prism, the shard; their models and advancements.
Every recipe asks for things of Behemoon and gives things of ours: tools/ci/garde_paliers.py checks it."""
import json, os, shutil
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources'); R = RES + '/data/behemothmoon/recipes/fusion'; B = 'behemothmoon:'
shutil.rmtree(R, ignore_errors=True)


def put(path, o):
    p = os.path.join(RES, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w', encoding='utf-8'), indent=1, ensure_ascii=False)


def rec(name, mods, o): put(f'data/behemothmoon/recipes/fusion/{name}.json', {**({'conditions': [{'type': 'forge:mod_loaded', 'modid': m} for m in mods.split()]} if mods else {}), **o})
def it(i): return {'item': i if ':' in i else B + i}


# Create: a sheet of heliorite, folded three times with sanguinite and lava
U = it('feuille_heliorite_inachevee')
rec('feuille_heliorite', 'create', {'type': 'create:sequenced_assembly', 'ingredient': it('heliorite'), 'transitionalItem': U, 'loops': 3, 'results': [it('feuille_heliorite')], 'sequence': [
    {'type': 'create:pressing', 'ingredients': [U], 'results': [U]}, {'type': 'create:deploying', 'ingredients': [U, it('sanguinite_ingot')], 'results': [U]},
    {'type': 'create:filling', 'ingredients': [U, {'fluid': 'minecraft:lava', 'nbt': {}, 'amount': 500}], 'results': [U]}, {'type': 'create:pressing', 'ingredients': [U], 'results': [U]}]})
# Mekanism: heliorite that has drunk antimatter
rec('heliorite_chargee', 'mekanism', {'type': 'mekanism:nucleosynthesizing', 'duration': 600, 'gasInput': {'amount': 4, 'gas': 'mekanism:antimatter'}, 'itemInput': {'ingredient': it('heliorite')}, 'output': it('heliorite_chargee')})
# Applied Energistics 2: a processor engraved in selenite
rec('circuit_lunaire', 'ae2', {'type': 'ae2:inscriber', 'mode': 'inscribe', 'ingredients': {'top': it('ae2:engineering_processor_press'), 'middle': it('selenite_block')}, 'result': it('circuit_lunaire')})
rec('processeur_lunaire', 'ae2', {'type': 'ae2:inscriber', 'mode': 'press', 'ingredients': {'top': it('circuit_lunaire'), 'middle': it('ae2:fluix_crystal'), 'bottom': it('ae2:printed_silicon')}, 'result': it('processeur_lunaire')})
# Ars Nouveau: a soul called into sanguinite
rec('ame_de_sanguinite', 'ars_nouveau', {'type': 'ars_nouveau:enchanting_apparatus', 'keepNbtOfReagent': False, 'reagent': [it('sanguinite_block')], 'output': it('ame_de_sanguinite'), 'sourceCost': 5000,
    'pedestalItems': [{'item': it(x)} for x in ('ars_nouveau:source_gem', 'fragment_de_basalte', 'ars_nouveau:source_gem', 'ecaille_de_vesh', 'ars_nouveau:source_gem', 'fragment_de_basalte', 'ars_nouveau:source_gem', 'ecaille_de_vesh')]})
# Draconic Evolution brings them together, with an essence of Mystical Agriculture and an ember of Vesh
AWK = {'tag': 'forge:ingots/draconium_awakened'}
rec('alliage_des_arts', 'draconicevolution create mekanism ae2 ars_nouveau mysticalagriculture mysticalagradditions', {'type': 'draconicevolution:fusion_crafting', 'tier': 'DRACONIC', 'total_energy': 32000000, 'catalyst': it('selenite_block'),
    'ingredients': [it('feuille_heliorite'), it('heliorite_chargee'), it('processeur_lunaire'), it('ame_de_sanguinite'), it('mysticalagriculture:heliorite_essence'), it('braise_de_vesh'), AWK, AWK], 'result': it('alliage_des_arts')})
# the grafts, the prism, the shard
for t, mat, m in (('thalven', 'thalven_geode', 'lunar_silver_ingot'), ('korvath', 'korvath_ingot', 'sanguinite_ingot'), ('ysmera', 'ysmera_sun', 'sanguinite_ingot'), ('legion', 'legion_scale', 'sanguinite_ingot'), ('khar_zuul', 'khar_zuul_meteor', 'sanguinite_block')):
    rec('greffon_' + t, '', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['HMH', 'MBM', 'HMH'], 'key': {'H': it('heliorite'), 'M': it(m), 'B': it(mat)}, 'result': it('greffon_' + t)})
rec('prisme_des_mondes', '', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['SHL', 'HAH', 'RHC'], 'key': {'S': it('selenite_block'), 'L': it('lunar_silver_block'), 'R': it('sanguinite_block'), 'C': it('syrkha_crystal'), 'H': it('heliorite'), 'A': it('alliage_des_arts')}, 'result': it('prisme_des_mondes')})
rec('eclat_de_memoire', '', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SES', 'EFE', 'SES'], 'key': {'S': it('selenite_gem'), 'E': it('minecraft:echo_shard'), 'F': it('khar_zuul_meteor')}, 'result': {**it('eclat_de_memoire'), 'count': 3}})
rec('eclat_de_memoire_vide', '', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [it('eclat_de_memoire')], 'result': it('eclat_de_memoire')})

ITEMS = ['feuille_heliorite', 'feuille_heliorite_inachevee', 'heliorite_chargee', 'circuit_lunaire', 'processeur_lunaire', 'ame_de_sanguinite', 'alliage_des_arts', 'prisme_des_mondes', 'eclat_de_memoire'] + ['greffon_' + t for t in ('thalven', 'korvath', 'ysmera', 'legion', 'khar_zuul')]
for i in ITEMS: put(f'assets/behemothmoon/models/item/{i}.json', {'parent': 'item/generated', 'textures': {'layer0': B + 'item/liens/' + i}})
put('data/behemothmoon/curios/entities/heritages.json', {'entities': ['player'], 'slots': ['bracelet', 'charm']})
put('data/curios/tags/items/charm.json', {'replace': False, 'values': [B + 'prisme_des_mondes']})
for k in ('souvenirs', 'sans_souvenir'): put(f'data/behemothmoon/tags/entity_types/{k}.json', {'replace': False, 'values': []})
for k, parent, icon, frame, xp in (('greffe', 'heritage_objet', 'greffon_korvath', 'goal', 200), ('transcendance', 'greffe', 'alliage_des_arts', 'challenge', 1000), ('souvenir', 'kharzuul_first_victory', 'eclat_de_memoire', 'challenge', 500)):
    put(f'data/behemothmoon/advancements/{k}.json', {'parent': B + parent, 'display': {'icon': it(icon), 'title': {'translate': f'advancements.behemothmoon.{k}.title'}, 'description': {'translate': f'advancements.behemothmoon.{k}.description'}, 'frame': frame, 'show_toast': True, 'announce_to_chat': False, 'hidden': False},
        'criteria': {'fait': {'trigger': 'behemothmoon:event', 'conditions': {'event': k}}}, 'requirements': [['fait']], 'rewards': {'experience': xp}})
print('fusion:', len(os.listdir(R)), 'recipes')
