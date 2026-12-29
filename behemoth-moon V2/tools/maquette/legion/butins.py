"""Butins de la Légion : python3 legion/butins.py. Que des objets qui existent dans le mod ou dans le jeu.
Règle d'Alexandre : plus c'est dangereux, meilleur c'est ; jamais d'équipement fini ni d'objet de boss ; l'héliorite reste très rare."""
import json, os, sys
sys.path[:0] = [os.path.dirname(os.path.dirname(os.path.realpath(__file__)))]
from butins import objet, D
def table(nom, *tas):
    f = f'{D}/loot_tables/chests/legion'; os.makedirs(f, exist_ok=True)
    json.dump({'type':'minecraft:chest','pools':[{'rolls':{'type':'minecraft:uniform','min':a,'max':b},'entries':[objet(e) for e in L]} for a,b,L in tas]}, open(f'{f}/{nom}.json','w'), indent=1)
VIVRES = [('viande_de_tusker_rotie',7,1,3),('viande_de_tusker_fumee',5,1,2),('hareng_de_braise_cuit',5,1,3),('gobie_des_scories_cuit',5,1,3),('ration_de_siege',2,1,1)]
SOLDE = [('sanguinite_nugget',8,2,7),('raw_sanguinite',6,1,3),('minecraft:gold_nugget',5,2,8)]
ARMES = [('minecraft:arrow',8,6,18),('minecraft:iron_ingot',6,1,4),('minecraft:leather',5,1,4),('minecraft:string',5,1,4)]
FEU = [('lunar_coal',9,2,8),('scorie_vitrifiee',4,1,3),('minecraft:gunpowder',5,1,5)]
if __name__ == '__main__':
    table('tour_de_garde', (2,3,VIVRES), (2,3,ARMES+FEU), (1,2,SOLDE))
    table('avant_poste', (2,3,VIVRES), (2,4,ARMES+FEU), (1,3,SOLDE), (0,1,[('minecraft:paper',5,1,3),('scarlet_crystal',3,1,2)]))
    table('camp_armee', (2,4,VIVRES), (3,4,ARMES+FEU), (2,3,SOLDE+[('sanguinite_ingot',4,1,3)]), (0,1,[('scarlet_crystal',5,1,3),('minecraft:diamond',2,1,1)]))
    table('mine', (1,3,VIVRES), (3,5,FEU+[('raw_sanguinite',9,2,6),('minecraft:rail',5,3,9),('scarlet_crystal',5,1,3),('sanguinite_nugget',7,3,9),('minecraft:tnt',3,1,3),('minecraft:raw_iron',5,2,5)]), (0,1,[('minecraft:diamond',4,1,2),('sanguinite_ingot',5,1,3)]))
    table('fosse', (1,2,VIVRES), (3,5,FEU+[('raw_sanguinite',9,3,8),('scarlet_crystal',7,2,5),('sanguinite_ingot',6,1,4),('minecraft:tnt',4,1,4),('minecraft:raw_gold',5,2,6)]), (1,2,[('minecraft:diamond',6,1,3),('sanguinite_ingot',6,2,5),('scarlet_crystal',5,2,6),('minecraft:ancient_debris',1,1,1)]))
    table('port', (2,4,VIVRES), (3,4,ARMES+FEU), (2,3,SOLDE+[('minecraft:paper',5,1,4),('minecraft:compass',2,1,1)]), (0,1,[('scarlet_crystal',5,1,3),('minecraft:diamond',3,1,2)]))
    table('navire', (2,3,VIVRES), (2,4,ARMES+FEU), (2,4,SOLDE+[('sanguinite_ingot',5,1,4)]), (1,1,[('scarlet_crystal',5,2,4),('minecraft:diamond',4,1,2),('minecraft:map',5,1,1)]))
    table('korvath', (1,2,VIVRES), (3,5,SOLDE+ARMES+[('sanguinite_ingot',8,2,6)]), (1,3,[('minecraft:diamond',6,1,4),('scarlet_crystal',6,2,6),('sanguinite_block',2,1,1),('minecraft:ancient_debris',2,1,2)]))
    table('ysmera', (3,5,SOLDE+[('minecraft:string',8,4,12),('scarlet_crystal',9,2,7),('sanguinite_ingot',6,2,5),('minecraft:book',5,1,3)]), (1,3,[('minecraft:diamond',6,1,4),('minecraft:experience_bottle',6,2,6),('sanguinite_block',2,1,1),('minecraft:ancient_debris',2,1,2)]))
    table('chateau', (1,3,VIVRES), (3,5,SOLDE+ARMES+FEU+[('sanguinite_ingot',9,2,7)]), (1,2,[('scarlet_crystal',7,2,6),('minecraft:diamond',5,1,3),('minecraft:experience_bottle',5,2,6)]))
    table('chateau_tresor', (4,6,[('sanguinite_ingot',9,4,10),('sanguinite_block',5,1,3),('minecraft:diamond',8,2,6),('minecraft:gold_ingot',7,4,12),('scarlet_crystal_block',5,1,3)]), (1,2,[('minecraft:ancient_debris',6,1,3),('minecraft:experience_bottle',6,6,16)]))
    print(len(os.listdir(f'{D}/loot_tables/chests/legion')), 'butins de la Légion')
