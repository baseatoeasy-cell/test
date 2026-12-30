"""Butins des coffres du Val et recettes des blocs proposés.
Tables écrites directement dans le mod (elles ne citent que des objets existants) ; le reste attend dans nouveaux/data que les blocs soient en Java.
Règle : de quoi manger, les matières du métier, une curiosité de la région. Jamais d'équipement fini, rien des boss, pas de trésor de maître."""
import json, os
from blocs import ICI, ASSETS
D = os.path.join(ICI, '../../src/main/resources/data/behemothmoon'); N = os.path.join(ICI, 'nouveaux/data/behemothmoon')
connu = lambda i: i.startswith('minecraft:') or os.path.exists(f'{ASSETS}/behemothmoon/models/item/{i}.json')
def objet(e):
    i, poids, a, b = e; assert connu(i), 'objet inconnu : '+i
    q = {'type':'minecraft:item','name':i if ':' in i else 'behemothmoon:'+i,'weight':poids}
    if b > 1: q['functions'] = [{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':a,'max':b}}]
    return q
def table(nom, *tas):
    """tas : (tirages min, max, [(objet, poids, min, max)…])"""
    f = f'{D}/loot_tables/chests/val'; os.makedirs(f, exist_ok=True)
    json.dump({'type':'minecraft:chest','pools':[{'rolls':{'type':'minecraft:uniform','min':a,'max':b},'entries':[objet(e) for e in L]} for a,b,L in tas]}, open(f'{f}/{nom}.json','w'), indent=1)
REPAS = [('pain_ilun',8,1,3),('navet_nacre_roti',5,1,2),('tranche_melon_lanterne',5,1,4),('gousse_treille',4,1,3),('viande_valcorne_cuite',3,1,2)]
SOU = [('lunar_silver_nugget',6,1,5),('selenite_gem',2,1,2),('lunar_coal',5,1,4)]
T = {
 'tisserand': [('etoffe_de_jade',8,1,3),('etoffe_vert_mousse',8,1,3),('criniere_valcorne',7,1,4),('pollen_jade',5,1,3),('bobine_brume',2,1,1),('minecraft:string',6,2,6)],
 'cultivateur': [('graines_orge_ilun',9,2,6),('orge_ilun',8,2,6),('graines_melon_lanterne',5,1,3),('feve_treille',7,2,5),('navet_nacre',7,2,4),('mousse_douce',3,1,3)],
 'patre': [('fourrage_val',9,2,5),('criniere_valcorne',8,1,4),('peau_valcorne',6,1,3),('ramure_valcorne',4,1,2),('poudre_ramure',3,1,2),('viande_valcorne_cuite',5,1,3)],
 'fleuriste': [('jade_bell',7,1,3),('dawn_tulip',7,1,3),('moonbloom',6,1,2),('star_anemone',5,1,2),('pollen_jade',7,1,4),('jade_sapling',4,1,2),('selenite_rose',2,1,1)],
 'forgeron': [('raw_lunar_silver',8,1,4),('lunar_silver_ingot',5,1,3),('lunar_coal',9,2,7),('lunar_silver_nugget',7,2,8),('minecraft:iron_ingot',4,1,3)],
 'passeur': [('fronde_sechee',8,1,4),('goujon_fronde_cuit',7,1,3),('minecraft:string',6,1,4),('nacre_racines',3,1,2),('lanterne_ronde',4,1,1),('jade_planks',6,2,6)],
 'pecheur': [('truite_ilun_cru',7,1,3),('anguille_racines_cru',6,1,2),('deux_rames_cuit',6,1,2),('poisson_jade_cru',3,1,1),('nacre_racines',5,1,3),('fronde_sechee',6,1,4),('minecraft:string',6,1,4)],
 'veilleur': [('lunar_coal',9,2,6),('lanterne_ronde',6,1,2),('firefly_jar',4,1,1),('clochette_jade',4,1,1),('mousse_douce',5,1,3)],
 'astronome': [('minecraft:paper',8,1,5),('minecraft:glass',5,1,3),('paillette_voute',6,1,3),('selenite_gem',4,1,2),('lunar_silver_nugget',6,1,5),('star_anemone',5,1,2)],
 'accordeur': [('plaquette_resonance',7,1,2),('clochette_jade',7,1,2),('selenite_gem',4,1,2),('lunar_silver_nugget',6,2,6),('paillette_voute',4,1,2)],
 'soigneur': [('mousse_douce',8,1,4),('pollen_jade',7,1,3),('fronde_sechee',7,1,4),('poudre_ramure',4,1,2),('glass_jar',5,1,2),('ragout_treille',5,1,1)],
 'intendant': [('pain_ilun',7,2,5),('orge_ilun',7,2,6),('lunar_coal',6,2,6),('etoffe_vert_mousse',5,1,3),('feve_treille',6,2,6),('jade_planks',6,2,8),('lunar_silver_ingot',2,1,2)],
 'musicien': [('plaquette_resonance',6,1,1),('clochette_jade',7,1,2),('boisson_orge_mousseuse',6,1,2),('minecraft:string',6,1,4),('criniere_valcorne',5,1,3)],
 'maison': [('orge_ilun',6,1,4),('etoffe_vert_mousse',5,1,2),('lanterne_ronde',4,1,1),('jade_planks',6,1,5),('minecraft:string',5,1,3),('jade_bell',5,1,2),('clochette_jade',2,1,1)]}
if __name__ == '__main__':
    for n, L in T.items(): table(n, (2,4,L), (1,3,REPAS), (0,2,SOU))
    table('mine', (3,5,[('lunar_coal',9,2,7),('raw_lunar_silver',8,1,5),('selenite_gem',8,1,4),('lunar_silver_nugget',7,2,8),('lanterne_ronde',5,1,2),('jade_planks',6,2,8),('minecraft:rail',4,2,6)]), (1,2,REPAS))
    table('magie', (3,5,[('selenite_gem',8,1,4),('pollen_jade',7,1,4),('lumen_crystal',4,1,2),('glass_jar',6,1,2),('minecraft:paper',7,1,5),('minecraft:book',5,1,2),('moonbloom',6,1,3),('paillette_voute',5,1,3),('blank_lunar_seal',1,1,1)]), (1,2,REPAS))
    table('temple', (3,5,[('selenite_gem',8,1,4),('paillette_voute',6,1,3),('etoffe_de_jade',6,1,3),('lunar_silver_ingot',5,1,3),('clochette_jade',6,1,2),('minecraft:book',5,1,2),('minecraft:paper',6,1,4),('lanterne_ronde',5,1,1),('jade_blossom_leaves',4,1,4)]), (1,3,REPAS))
    table('auberge', (3,5,[('boisson_orge_mousseuse',8,1,3),('pain_ilun',8,1,4),('viande_valcorne_cuite',7,1,3),('ragout_treille',6,1,1),('truite_ilun_cuit',5,1,2),('orge_ilun',6,2,6),('lanterne_ronde',4,1,1),('minecraft:paper',3,1,2)]), (1,2,SOU))
    table('chapelle', (3,4,[('selenite_gem',6,1,2),('etoffe_de_jade',6,1,2),('clochette_jade',6,1,2),('moonbloom',6,1,3),('lunar_silver_nugget',7,2,6),('paillette_voute',4,1,2),('minecraft:book',4,1,1)]), (1,2,REPAS))
    table('offrandes', (4,6,[('pain_ilun',8,1,4),('orge_ilun',7,2,6),('feve_treille',7,2,6),('tranche_melon_lanterne',6,2,5),('jade_bell',6,1,3),('dawn_tulip',6,1,3),('lunar_silver_nugget',7,2,8),('etoffe_vert_mousse',5,1,3),('selenite_gem',4,1,2)]), (0,1,SOU))
    # petites structures dispersées
    table('voyageur', (2,4,[('minecraft:string',6,1,4),('jade_log',7,1,4),('lunar_coal',7,1,4),('lanterne_ronde',5,1,1),('etoffe_vert_mousse',5,1,2),('minecraft:paper',4,1,3),('mousse_douce',5,1,3)]), (1,3,REPAS), (0,1,SOU))
    table('bucheron', (3,5,[('jade_log',9,3,10),('jade_planks',8,4,12),('jade_sapling',7,1,3),('minecraft:stick',6,2,8),('lunar_coal',5,1,4),('mousse_douce',4,1,3)]), (1,2,REPAS), (0,1,SOU))
    table('moulin', (3,5,[('orge_ilun',9,4,12),('graines_orge_ilun',7,2,8),('pain_ilun',8,1,4),('feve_treille',5,2,5),('etoffe_vert_mousse',4,1,2),('jade_planks',4,1,4)]), (0,2,SOU))
    table('eclaireuse', (2,4,[('minecraft:paper',7,1,4),('minecraft:string',6,1,5),('lanterne_ronde',5,1,2),('jade_bell',5,1,2),('minecraft:arrow',6,2,8),('paillette_voute',4,1,2),('criniere_valcorne',4,1,2)]), (1,2,REPAS), (0,2,SOU))
    table('ruine', (3,5,[('selenite_gem',7,1,3),('raw_lunar_silver',6,1,4),('lunar_silver_nugget',7,2,8),('paillette_voute',5,1,3),('clochette_jade',4,1,1),('selenite_rose',3,1,1),('minecraft:book',3,1,1),('lunar_silver_ingot',3,1,2)]), (0,1,REPAS))
    # recettes, en attente du Java
    R = f'{N}/recipes'; os.makedirs(R, exist_ok=True); K = {'P':'jade_planks','B':'val_boiserie','L':'lunar_silver_nugget','E':'etoffe_de_jade','V':'etoffe_vert_mousse','S':'minecraft:stick','G':'glass_jar','C':'minecraft:string','D':'val_boiserie_dalle','J':'jade_bell','F':'jade_leaves','A':'minecraft:brown_dye','K':'jade_chest'}
    ident = lambda i: i if ':' in i else 'behemothmoon:'+i
    def craft(nom, *m, n=1): json.dump({'type':'minecraft:crafting_shaped','category':'building','pattern':list(m),'key':{c:{'item':ident(K[c])} for c in sorted(set(''.join(m))-{' '})},'result':{'item':'behemothmoon:'+nom,'count':n}}, open(f'{R}/{nom}.json','w'), indent=1)
    craft('val_boiserie','PPP','PAP','PPP',n=8); craft('val_boiserie_dalle','BBB',n=6); craft('val_boiserie_escalier','B  ','BB ','BBB',n=4)
    craft('val_lit','EVE','BBB'); craft('val_tonneau','BDB','L L','BDB'); craft('val_caisse','SBS','BKB','SBS'); craft('val_etagere','BBB','GLG','BBB',n=2)
    craft('val_auvent','VEV','S S',n=2); craft('val_etoffe','S','E','E',n=2); K.update(I='lunar_silver_ingot',O='minecraft:gold_ingot',J_='jade_log'); K['T'] = 'jade_log'; craft('val_cloche',' T ','III','OIO'); craft('val_nenuphar',' J ','FFF')
    # nénuphar du Val : rivières et mer du Val, par petites nappes
    W = f'{N}/worldgen'; os.makedirs(f'{W}/configured_feature/behemoon', exist_ok=True); os.makedirs(f'{W}/placed_feature/behemoon', exist_ok=True)
    json.dump({'type':'minecraft:random_patch','config':{'tries':14,'xz_spread':6,'y_spread':1,'feature':{'feature':{'type':'minecraft:simple_block','config':{'to_place':{'type':'minecraft:simple_state_provider','state':{'Name':'behemothmoon:val_nenuphar'}}}},'placement':[{'type':'minecraft:block_predicate_filter','predicate':{'type':'minecraft:all_of','predicates':[{'type':'minecraft:matching_blocks','blocks':'minecraft:air'},{'type':'minecraft:matching_fluids','offset':[0,-1,0],'fluids':'minecraft:water'}]}}]}}}, open(f'{W}/configured_feature/behemoon/val_nenuphar.json','w'), indent=1)
    json.dump({'feature':'behemothmoon:behemoon/val_nenuphar','placement':[{'type':'minecraft:rarity_filter','chance':3},{'type':'minecraft:in_square'},{'type':'minecraft:heightmap','heightmap':'WORLD_SURFACE_WG'},{'type':'minecraft:biome'}]}, open(f'{W}/placed_feature/behemoon/val_nenuphar.json','w'), indent=1)
    print(len(T)+11, 'butins,', len(os.listdir(R)), 'recettes en attente')
