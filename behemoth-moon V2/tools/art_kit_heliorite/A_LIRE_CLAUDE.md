# Héliorite · Béhémoon

Intégration dans **Minecraft Forge 1.20.1**, namespace `behemothmoon`. Prendre la version du mod sur laquelle les trois équipements régionaux et la pierre lunaire profonde sont déjà intégrés. Les planches de référence validées sont dans `references/`. Les planches `apercus/` montrent les textures et les volumes effectivement livrés.

| Dossier | Contenu |
| --- | --- |
| `ressources/assets/behemothmoon/` | Textures 16 × 16, modèles JSON statiques, blockstates, atlas 3D et masques émissifs |
| `modeles/armures/` | Armure asymétrique et ses quatre pièces, en Blockbench et en cubes avec pivots et UV |
| `modeles/outils/` | Épée, pioche, hache, pelle et houe. Sources Blockbench et géométrie équivalente |
| `integration/` | Valeurs jouables, paramètres de génération et traductions françaises à fusionner |

## Stats

| Pièce | Armure | Robustesse |
| --- | ---: | ---: |
| Casque | 15 | 13 |
| Plastron | 28 | 13 |
| Jambières | 22 | 13 |
| Bottes | 15 | 13 |
| **Set complet** | **80** | **52** |

- **Épée** · **40 points de dégâts** à pleine charge, côté joueur, avant armure, critique et enchantements.
- **Matériau d’outils** · **20** pour la vitesse de minage du matériau sur les blocs compatibles.
- Appliquer ces valeurs via le système d’attributs du modpack et mesurer les valeurs effectives sur un vrai combat de test.

### Paramètres proposés pour le premier test

| Outil | Dégâts bruts proposés | Attaques/s proposées |
| --- | ---: | ---: |
| Épée | **40, valeur fixée** | 1,50 |
| Hache | 32 | 1,05 |
| Pioche | 23 | 1,20 |
| Pelle | 19 | 1,00 |
| Houe | 12 | 2,00 |

Durabilité de départ proposée de 5 500 pour les outils et multiplicateur d’armure de 64. `integration/equilibrage.json` contient aussi les modificateurs si le bonus d’attaque du matériau est fixé à 10. Avec le calcul standard du joueur, l’épée donne **1 + 10 + 29 = 40**. Tester la valeur affichée et le coup réellement infligé avec le calcul du modpack.

## Armure et rendu

Utiliser l’armure asymétrique de `references/01_Armure_asymetrique_validee.png` comme référence. Garder la grande épaulière du côté droit du **porteur**, l’autre épaule compacte, la visière horizontale et la veine qui descend en diagonale du haut du plastron vers l’autre côté. Limiter le masque émissif aux fissures et à la visière pour garder les volumes de pierre lisibles. Les éclats champagne sont opaques et gardent leurs ombres.

- Les fichiers `*.bbmodel` embarquent leur atlas. Les `*.cubes.json` donnent les dimensions, les UV et les pivots locaux dans le repère Mojang. Créer chaque élément avec son `texOffs`, sa boîte et son groupe parent.
- Utiliser les os `head`, `hat`, `body`, `right_arm`, `left_arm`, `right_leg`, `left_leg`. Le champ `slot` désigne les sous-groupes visibles pour chaque pièce. Copier les poses de l’humanoïde sur le rendu normal et émissif.
- Les deux feuilles d’armure `heliorite_armor.png` et `heliorite_armor_glow.png` font **128 × 128**. Associer le masque fullbright à la même géométrie. Reprendre le principe de la couche d’armure lumineuse Béhémoth.
- Utiliser les sprites 16 × 16 livrés dans l’inventaire. Tester le casque et l’épaulette en rotation, en sprint et à la nage sur les deux largeurs de bras.

## Épée et outils en main

Les modèles JSON statiques utilisent les sprites livrés. Les cinq modèles éditables offrent le volume dédié pour les rendus en main. Garder les formes établies par les planches validées. L’épée a sa nervure centrale, la pioche ses deux pointes asymétriques, la hache son talon bronze, la pelle son fer nervuré et la houe son unique retour en L.

Pour la **pulsation de l’épée**, utiliser `heliorite_sword_voxel_glow.png` avec l’atlas de l’épée 3D. Déclencher l’effet après un coup qui touche à pleine charge. Lire la charge avant sa remise à zéro, puis transmettre l’événement visuel aux clients qui voient l’attaque. Parcourir la zone du masque de la garde à la pointe, sur environ **6 ticks** pour commencer. L’effet sert de retour visuel. La force du coup reste celle du matériau.

## Génération et progression

L’Héliorite apparaît naturellement dans **tous les biomes de Béhémoon**, sous les terres et sous les mers. Filtrer sur la dimension `behemothmoon:behemoon` pour appliquer la même règle aux biomes existants et aux ajouts futurs. Générer la pierre lunaire profonde avant le minerai. Remplacer précisément `behemothmoon:deep_lunar_stone` par `behemothmoon:deep_heliorite_ore`.

- Point de départ à mesurer en chunks neufs · **Y −58 à −48**, **une tentative sur 40 chunks** et **1 ou 2 blocs par gisement réussi**. Si le point choisi touche la roche hôte, choisir un voisin valide pour la taille 2. Ce réglage donne une tentative et peut échouer sur une cavité ou un autre bloc. Ajuster la fréquence après mesure.
- Utiliser `behemothmoon:heliorite` pour l’éclat et `behemothmoon:heliorite_block` pour la forme compactée. Le minerai, le bloc et l’éclat ont chacun leurs ressources.
- Proposition de progression · extraire un éclat avec une pioche régionale, puis améliorer une pièce ou un outil régional correspondant à la table de forge. Préserver les enchantements et les données de l’équipement lors du transfert. Valider la recette et les coûts en jeu.

Les modèles et textures se fusionnent avec les ressources existantes. Transcrire les données d’intégration dans les classes de registre, de génération et de rendu du mod. Vérifier la génération dans des chunks neufs, l’inventaire, les vues en main, les masques dans le noir et les valeurs de combat sur le serveur de test.
