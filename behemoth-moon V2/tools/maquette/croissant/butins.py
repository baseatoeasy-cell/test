"""Butin modeste du Croissant (quantités validées par Alexandre le 29/12) : vivres, toile, cordage, argent lunaire. python3 croissant/butins.py"""
import sys, os, json; sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.realpath(__file__))))
from butins import objet, D
VIVRES = [('poisson_seche',8,1,3),('pain_des_embruns',7,1,3),('prunelle_du_croissant',7,2,5)]
T = {'radeau': [(3,5,VIVRES+[('cordage_du_croissant',6,1,3),('toile_du_croissant',4,1,2),('appat_des_chenaux',4,2,4)])],
 'epave': [(4,6,[('cordage_du_croissant',8,1,4),('toile_du_croissant',8,1,3),('poisson_seche',5,1,2),('carte_cotiere',3,1,1),('minecraft:string',5,1,4),('kit_de_radoub',2,1,1)]),(1,1,[('lunar_silver_ingot',3,2,4),('ration_des_iles',2,1,2)])],
 'campement': [(3,5,VIVRES+[('toile_du_croissant',6,1,3),('cordage_du_croissant',6,1,3),('graines_seigle_embruns',5,2,5),('seigle_embruns',4,2,5)]),(0,1,[('lunar_silver_ingot',1,1,2)])],
 'refuge': [(4,6,VIVRES+[('compote_de_prunelles',4,1,1),('toile_du_croissant',6,1,3),('cordage_du_croissant',6,1,3),('ration_des_iles',3,1,2),('carte_cotiere',2,1,1)]),(1,2,[('lunar_silver_ingot',4,1,4),('lunar_silver_nugget',5,2,7),('moon_pearls',2,1,2)])]}
d = f'{D}/loot_tables/chests/croissant'; os.makedirs(d, exist_ok=True)
for n, tas in T.items(): json.dump({'type':'minecraft:chest','pools':[{'rolls':{'type':'minecraft:uniform','min':a,'max':b},'entries':[objet(e) for e in L]} for a,b,L in tas]}, open(f'{d}/{n}.json','w'), indent=1)
print(len(T), 'tables')
