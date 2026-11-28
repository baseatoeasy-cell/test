# Béhémoon · Intégration dans Forge 1.20.1

Base de travail `behemothmoon-2.11.1.jar`. Namespace `behemothmoon`. Les planches validées se trouvent dans `references/`. Les rendus dans `apercus/` proviennent des géométries et textures livrées.

| Dossier | Usage |
| --- | --- |
| `ressources/assets/behemothmoon/` | Textures, modèles statiques et blockstates à fusionner avec les ressources du mod |
| `modeles/armures/` | 3 sources Blockbench et géométries à convertir en `LayerDefinition` |
| `modeles/bateaux/` | 3 coques et leurs 3 variantes avec coffre, à relier aux entités et aux renderers |
| `modeles/outils/` | 15 sources voxel éditables, à partir des sprites livrés |
| `equilibrage/stats.json` | Valeurs de référence et cibles des trois matériaux |

## Armures, inventaire et lumière

Reprendre `BehemothArmorModel`, `BehemothArmorModels`, `BehemothArmorItem` et `BehemothArmorGlowLayer` de la 2.11.1. Les modèles Blockbench contiennent leurs textures. Les fichiers `*.cubes.json` donnent les pivots, les boîtes et les UV dans le repère Mojang Y descendant. Transcrire chaque pivot local avec `PartPose.offset(...)` et chaque boîte avec `CubeListBuilder.texOffs(...).addBox(...)`. Les groupes racines suivent `HumanoidModel`. Le champ `slot` indique la pièce qui possède chaque sous-groupe. [Format Blockbench](https://blockbench.net/wiki/docs/bbmodel/)

- Copier la pose du joueur dans les passes normale et émissive. Afficher le sous-groupe du slot équipé, y compris avec une armure mélangée. Les deux pans de l’argent lunaire suivent les jambes.
- Superposer `*_armor_glow.png` sur la même géométrie que `*_armor.png`. Garder les atlas 128 × 128 et les UV synchronisés. Reprendre la passe fullbright du Béhémoth pour que les pixels du masque restent visibles dans le noir. Tester aussi les garnitures et le reflet d’enchantement avec cette géométrie.
- **Sélénite.** Gemme du torse, front et liserés turquoise des épaules. Quelques particules autour du porteur avec les quatre pièces.
- **Argent lunaire.** Diadème et fermoir lilas, épaulière gauche plus marquée, deux pans courts. L’émission reste sur les deux motifs.
- **Sanguinite.** Visière, épaulières à pointes courtes et fissures orange. Quelques braises pendant le combat avec le set complet.
- Les particules sont visuelles. Utiliser les icônes 16 × 16 livrées dans l’inventaire. Les modèles statiques d’outils utilisent l’extrusion native des sprites. Les sources voxel sont éditables si Claude veut un volume dédié en main.

Utiliser `*_layer_1.png` et `*_layer_2.png` pour un rendu humanoïde standard. Vérifier la pose des épaulières et la visibilité des pièces en sprint, en nage, en bateau et sur les modèles de bras classique et fin.

## Progression

| Set | Armure par pièce | Armure totale | Robustesse / pièce | Recul du set | Épée, dégâts / cadence |
| --- | --- | ---: | ---: | ---: | --- |
| Béhémoth 2.11.1 | 7 / 16 / 12 / 7 | 42 | 7 | 60 % | 16 / 1,60 |
| Argent lunaire | 8 / 17 / 13 / 8 | 46 | 8 | 64 % | 19 / 1,70 |
| Sélénite | 10 / 20 / 16 / 10 | 56 | 10 | 72 % | 21 / 1,65 |
| Sanguinite | 9 / 19 / 15 / 9 | 52 | 9 | 84 % | 24 / 1,50 |

Ordre des pièces : casque, plastron, jambières, bottes. Les dégâts d’épée sont ceux du coup entièrement chargé avant armure, critique et enchantements. La cadence est exprimée en attaques par seconde. Appliquer les valeurs d’armure et de robustesse directement dans le calcul du modpack. Contrôler la valeur réellement appliquée en combattant avec les quatre sets sous les mêmes conditions. Pour l’épée, vérifier le résultat après addition du bonus du matériau, du modificateur de l’arme et de la valeur de base du joueur.

La sélénite protège le mieux. La sanguinite frappe le plus fort et résiste le mieux au recul. L’argent lunaire dépasse le Béhémoth avec une protection inférieure à celle des deux autres nouveaux sets. Pour conserver l’étape endgame, une recette d’amélioration à partir de l’équipement Béhémoth est une option à tester. La fréquence des gisements et le coût des recettes se règlent séparément.

## Pierres, minerais et grottes

La 2.11.1 génère déjà la dimension `behemothmoon:behemoon` avec `lunar_stone`, de Y = −64 à Y = 319. Dans le `surface_rule` de la dimension, introduire une transition autour de **Y = 0**. Un dégradé de placement entre Y = −8 et Y = +8 est un point de départ. Garder la règle du socle lunaire prioritaire et le traitement des surfaces par biome. Contrôler les galeries, les fonds marins et les cavités de lave en chunks neufs.

| Ressource | Biome | Emplacement |
| --- | --- | --- |
| Sélénite, gemme | `behemothmoon:selenian_vale` | Peu profond sous le Val |
| Argent lunaire, métal | `behemothmoon:regolith_seas` | Sous les îles et les fonds des Mers de Régolithe |
| Sanguinite, métal | `behemothmoon:scarlet_wastes` et sous `behemothmoon:scarlet_sea` | En profondeur, de préférence près de la lave |

Générer la pierre profonde avant les filons. Définir deux cibles par minerai avec correspondance exacte de la roche. `lunar_stone` reçoit `<minerai>_ore` et `deep_lunar_stone` reçoit `deep_<minerai>_ore`. Placer le lichen à plat par petites plaques, les pousses autour des géodes du Croissant et les veines de braise près de la lave. Associer `deep_lunar_stone` à l’état `axis`, `crescent_bud` à `facing` et le lichen à un bloc multiface.

Le bloc d’autel `behemothmoon:selenite` garde son identifiant et ses recettes. Créer la gemme sous `behemothmoon:selenite_gem` et utiliser son modèle d’objet livré, qui pointe sur `item/selenite.png`. Le bloc compacté est `behemothmoon:selenite_block`. Les deux autres blocs compactés sont `lunar_silver_block` et `sanguinite_block`. Vérifier les trois faces validées sur de grands murs et sols. [Types de rendu Forge 1.20.1](https://docs.minecraftforge.net/en/1.20.1/rendering/modelextensions/rendertypes/)

## Bois, panneaux et bateaux

Enregistrer les familles sous les préfixes `jade`, `crescent` et `charred`. Associer dalles, escaliers, barrières, portillons, boutons et plaques de pression aux planches de leur famille. Installer les modèles à découpe d’alpha des portes et trappes et vérifier leurs orientations. Les panneaux muraux et suspendus doivent être rattachés au type d’entité de bloc correspondant. Utiliser les atlas `entity/signs/`, `entity/signs/hanging/` et les fonds de saisie `gui/hanging_signs/`.

- Prévoir **deux places dans un bateau simple**, **une place et l’inventaire dans la variante avec coffre**.
- Dans les modèles, l’avant est vers −Z, le coffre vers +Z. Les pivots `left_paddle` et `right_paddle` commandent les rames. Le verrou suit le groupe articulé `chest_lid`. Utiliser `water_patch` pour la passe d’occlusion de l’eau à l’intérieur de la coque.
- Utiliser `entity/boats_3d/` avec les géométries livrées. Les atlas auxiliaires `entity/boat/` (128 × 64) et `entity/chest_boat/` (128 × 128) correspondent aux coques standard.
- Tester en jeu la place du passager, le coffre, la sauvegarde de son contenu après reconnexion, la casse et le sens de nage des rames.

## Vérification avant publication

1. Générer des chunks neufs dans les trois régions. Comparer les fonds des variantes de minerais et la transition de profondeur.
2. Poser les trois blocs compactés en murs et sols continus. Ouvrir les portes et trappes et éditer les panneaux.
3. Tester les douze pièces seules et par set complet, à la lumière et dans le noir. Mesurer les dégâts reçus et infligés.
4. Essayer les six bateaux avec deux joueurs et vérifier les inventaires après reconnexion.
5. Lancer un serveur dédié pour contrôler les registres, les recettes et le chargement des ressources.

Le raccordement aux registres, aux renderers, aux classes de blocs, aux recettes et à la génération se fait dans les sources du mod.
