"""v2.48.0 - lot 6: recipes, tags, loot, Epic Fight and Better Combat, Curios's places, the feast's picture. Every recipe asks for something won on Behemoon and
gives only our own things. python3 donnees.py"""
import json, os
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources'); B = 'behemothmoon:'


def put(path, o): p = os.path.join(RES, path); os.makedirs(os.path.dirname(p), exist_ok=True); json.dump(o, open(p, 'w', encoding='utf-8'), indent=1, ensure_ascii=False)
def it(i): return {'item': i if ':' in i else B + i}
def si(*m): return {'conditions': [{'type': 'forge:mod_loaded', 'modid': x} for x in m]} if m else {}
def R(n, o): put(f'data/behemothmoon/recipes/arsenal/{n}.json', o)
def shaped(n, pat, key, *mods, count=1): R(n, {**si(*mods), 'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pat, 'key': {k: it(v) for k, v in key.items()}, 'result': {**it(n), 'count': count}})


# the three peoples' own swords, melted with the alloy of the five arts
shaped('peuples_lame', ['VAC', 'HEH', ' L '], {'V': 'selenite_sword', 'C': 'lunar_silver_sword', 'L': 'sanguinite_sword', 'A': 'alliage_des_arts', 'E': 'braise_de_vesh', 'H': 'heliorite_block'})
shaped('lame_des_dragons', ['HVH', 'FSI', 'LDH'], {'H': 'heliorite', 'V': 'varkhun_scale', 'F': 'iceandfire:fire_dragon_blood', 'I': 'iceandfire:ice_dragon_blood', 'L': 'iceandfire:lightning_dragon_blood', 'S': 'heliorite_sword', 'D': 'syrkha_stinger'}, 'iceandfire')
R('katana_khar_zuul', {**si('lunardynasty'), 'type': 'minecraft:smithing_transform', 'template': it('heliorite_upgrade_smithing_template'), 'base': it('lunardynasty:behemoth_katana'), 'addition': it('khar_zuul_meteor'), 'result': it('katana_khar_zuul')})
for n, m, ours in (('ignitium_ecarlate', 'cataclysm:ignitium_ingot', 'sanguinite_ingot'), ('cursium_lunaire', 'cataclysm:cursium_ingot', 'lunar_silver_ingot')):
    shaped(n, ['SHS', 'SIS', 'SHS'], {'S': ours, 'H': 'heliorite', 'I': m}, 'cataclysm')
shaped('sceau_eternel', ['EHE', 'HSH', 'EHE'], {'E': 'braise_de_vesh', 'H': 'heliorite_block', 'S': 'forbidden_arcanus:eternal_stella'}, 'forbidden_arcanus')
shaped('relique_val', ['JGJ', 'GCG', 'JHJ'], {'J': 'etoffe_de_jade', 'G': 'selenite_gem', 'C': 'artifacts:crystal_heart', 'H': 'heliorite'}, 'artifacts')
shaped('relique_croissant', ['SGS', 'GCG', 'SHS'], {'S': 'lunar_silver_ingot', 'G': 'crescent_crystal', 'C': 'artifacts:cloud_in_a_bottle', 'H': 'heliorite'}, 'artifacts')
shaped('relique_legion', ['SBS', 'BCB', 'SHS'], {'S': 'sanguinite_ingot', 'B': 'fragment_de_basalte', 'C': 'artifacts:fire_gauntlet', 'H': 'heliorite'}, 'artifacts')
shaped('anneau_coeur_noir', [' H ', 'ETE', 'EBE'], {'H': 'khar_zuul_heart', 'E': 'enigmaticlegacy:evil_ingot', 'T': 'enigmaticlegacy:twisted_heart', 'B': 'braise_de_vesh'}, 'enigmaticlegacy')
shaped('marteau_dore', ['GCG', 'GPG', ' H '], {'G': 'goldenwarden:ancient_gold_block', 'C': 'coeur_de_lava_golem', 'P': 'goldenwarden:ancient_golden_pickaxe', 'H': 'heliorite_block'}, 'goldenwarden')
shaped('tete_selenienne', ['LHL', 'STS', 'LSL'], {'L': 'lunar_silver_ingot', 'H': 'heliorite', 'S': 'selenite_block', 'T': 'behemoon_robotics:technological_head'}, 'behemoon_robotics')
FD = 'farmersdelight:'
for n, l in (('plat_val', ('orge_ilun', 'navet_nacre', 'truite_ilun_cuit', FD + 'cabbage_leaf', 'clochette_jade')), ('plat_croissant', ('voilier_des_brisants_cuit', 'hareng_de_brume_cuit', 'seigle_embruns', FD + 'onion', FD + 'tomato')),
             ('plat_legion', ('viande_de_tusker_rotie', 'viande_de_tusker_rotie', 'anguille_des_events_cuit', FD + 'onion', 'minecraft:potato'))):
    R(n, {**si('farmersdelight'), 'type': FD + 'cooking', 'recipe_book_tab': 'meals', 'ingredients': [it(i) for i in l], 'result': it(n), 'container': it('minecraft:bowl'), 'experience': 5.0, 'cookingtime': 400})
shaped('festin_des_trois_peuples', ['VCL', 'VCL', 'SPS'], {'V': 'plat_val', 'C': 'plat_croissant', 'L': 'plat_legion', 'S': 'lunar_silver_ingot', 'P': 'minecraft:polished_deepslate_slab'}, 'farmersdelight')

# what falls from them
def drop(n, pools): put(f'data/behemothmoon/loot_tables/blocks/{n}.json', {'type': 'minecraft:block', 'pools': pools})
drop('tete_selenienne', [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': B + 'tete_selenienne'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}])
full = {'condition': 'minecraft:block_state_property', 'block': B + 'festin_des_trois_peuples', 'properties': {'parts': '6'}}
drop('festin_des_trois_peuples', [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': B + 'festin_des_trois_peuples', 'conditions': [full]}, {'type': 'minecraft:item', 'name': 'minecraft:polished_deepslate_slab'}]}],
                                          'conditions': [{'condition': 'minecraft:survives_explosion'}]}])

# tags
def tag(path, vals, opt=()):
    p = os.path.join(RES, 'data', path + '.json'); o = json.load(open(p, encoding='utf-8')) if os.path.exists(p) else {'replace': False, 'values': []}
    have = {v if isinstance(v, str) else v['id'] for v in o['values']}
    o['values'] += [v for v in vals if v not in have] + [{'id': v, 'required': False} for v in opt if v not in have]; put('data/' + path + '.json', o)
tag('minecraft/tags/items/swords', [B + x for x in ('peuples_lame', 'peuples_marteau', 'lame_des_dragons', 'katana_khar_zuul')]); tag('minecraft/tags/items/pickaxes', [B + 'marteau_dore']); tag('minecraft/tags/items/cluster_max_harvestables', [B + 'marteau_dore'])
tag('forge/tags/items/tools/bows', [B + 'peuples_arc']); tag('minecraft/tags/blocks/mineable/pickaxe', [B + 'tete_selenienne']); tag('minecraft/tags/blocks/mineable/axe', [B + 'festin_des_trois_peuples'])
IF = 'iceandfire:'
tag('behemothmoon/tags/entity_types/dragons', ['minecraft:ender_dragon'] + [B + x for x in ('drake_de_vesh', 'dragon_de_jade', 'varkhun')], [IF + x for x in ('fire_dragon', 'ice_dragon', 'lightning_dragon')] + ['#forge:dragons'])
RO = 'behemoon_robotics:'
tag('behemothmoon/tags/entity_types/se_repare', [B + 'automate_selenien'], [RO + x for x in ('create_robot', 'ars_robot', 'mekanism_robot')])
for place, i in (('necklace', 'relique_val'), ('belt', 'relique_croissant'), ('ring', 'relique_legion'), ('ring', 'anneau_coeur_noir')): tag(f'curios/tags/items/{place}', [B + i])
put('data/behemothmoon/curios/entities/heritages.json', {'entities': ['player'], 'slots': ['bracelet', 'relic', 'necklace', 'belt', 'ring']})

# Epic Fight, Better Combat
EF = {'peuples_lame': ('sword', 13, 3, 3, 'claymore', 3.2), 'peuples_marteau': ('greatsword', 18, 5.5, 4, 'hammer', 3.0), 'lame_des_dragons': ('greatsword', 15, 4, 4, 'claymore', 3.2), 'katana_khar_zuul': ('uchigatana', 14, 1.4, 3, 'katana', 3.2)}
for n, (t, neg, imp, hits, bc, r) in EF.items():
    put(f'data/behemothmoon/capabilities/weapons/{n}.json', {'type': 'epicfight:' + t, 'attributes': {'common': {'armor_negation': float(neg), 'impact': float(imp), 'max_strikes': hits}}})
    put(f'data/behemothmoon/weapon_attributes/{n}.json', {'parent': 'bettercombat:' + bc, 'attributes': {'attack_range': r}})
put('data/behemothmoon/capabilities/weapons/marteau_dore.json', {'type': 'epicfight:pickaxe'}); put('data/behemothmoon/weapon_attributes/marteau_dore.json', {'parent': 'bettercombat:hammer', 'attributes': {'attack_range': 2.5}})

# the feast's effect
rows = ["..................", "......kkkkkk......", "....kkGyyyyGkk....", "...kGyyYYYYyyGk...", "..kGyYxxxxxxYyGk..", "..kyYxxefaExxYyk..", ".kGyxxeEfEexxxyGk.", ".kyYxmkkkkkkkRYyk.", ".kyYxNmLlkoRBxYyk.", ".kyYxNNmlkRBBxYyk.", ".kGyxxNNmkBBxxyGk.",
        "..kyYxxxkkxxxYyk..", "..kGyYxxxxxxYyGk..", "...kGyyYYYYyyGk...", "....kkGyyyyGkk....", "......kkkkkk......", "..................", ".................."]
import sys; sys.path.insert(0, HERE)
from icones import PAL, hexa
im = Image.new('RGBA', (18, 18))
for y, l in enumerate(rows):
    for x, c in enumerate(l[:18]):
        if c != '.': im.putpixel((x, y), (*hexa(PAL[c]), 255))
im.save(os.path.join(RES, 'assets/behemothmoon/textures/mob_effect/festin.png'))
