# Béhémoon — Ciel v1 / cible 2.10.0

## Installation immédiate
Le dossier `resourcepack/` contient les chemins identiques au JAR. Installer le ZIP de resource pack fourni dans le dossier resourcepacks, ou copier les PNG sous `assets/behemothmoon/textures/environment/behemoon/` dans les ressources du mod. Ne pas modifier le code pour cette première vérification. Pack format 15 (Minecraft 1.20.1, confirmé dans le JAR). Les six textures auxiliaires sont reprises du JAR sans modification. Six textures changent : trois atlas, world, sun et nebula.

## Contrat des textures
- `moon_ilun`, `moon_kaelun`, `moon_vesh` : 512×256 RGBA, 4 colonnes × 2 lignes, cellules 128×128. Ordre natif : pleine, gibbeuse éclairée à droite, quartier droit, croissant droit, nouvelle, croissant gauche, quartier gauche, gibbeuse gauche. Le côté sombre devient transparent progressivement (choix DA pour réduire les disques noirs). Ne pas inverser les UV.
- `world.png` : 512×512 RGBA, conserver la position fixe et la nuit uniquement.
- `sun.png` : 128×128 RGBA, disque neutre partagé ; conserver la teinte, les tailles et les trajectoires par biome. Halo séparé natif.
- `nebula.png` : 1024×256 RGBA, bande horizontale avec bords fondus ; jonction U=0/1 transparente. Vérifier la couture, éviter le doublement d'intensité des étoiles.
- `galaxy`, `airglow`, `halo`, `line`, `star`, `streak` : natifs, inchangés. Les quatre constellations restent dessinées par le moteur, pas par des illustrations arbitraires.

## Jour / nuit par biome (option artistique, pas automatiquement lue)
Les 8 gradients 8×256 RGB et le JSON sous `references/` sont des LUT / références de couleur, pas des skyboxes ni des remplacements automatiques. Du bas vers le haut : horizon, milieu, zénith. Utiliser les valeurs pour interpoler les couleurs existantes si le résultat en jeu est validé. Terres et Mer écarlates partagent les mêmes soleils ; la mer a une ambiance légèrement plus froide (proposition, pas canon). Conserver le ciel dynamique et les transitions de temps/biome. Ne pas incruster les lunes ni le relief dans le fond. L'Overworld et les trois lunes restent visibles la nuit seulement. Les nuages, la météo et la brume restent gérés par le moteur/shader.

## Tests à effectuer
1. Charger le resource pack sur une copie de l'instance, sans shaders puis Complementary. Vérifier absence de carré opaque, de bord dur, de couture visible et de disque noir.
2. Observer les 8 phases de chaque lune, les deux soleils, l'Overworld fixe, les quatre constellations et les étoiles filantes.
3. Tester jour/aube/crépuscule/nuit dans chacun des 4 biomes puis traverser leurs frontières. Vérifier les teintes, fog, transitions et orientation à toutes les directions.
4. Les bandes de ciel sur les anciennes captures peuvent provenir de la géométrie ou du blending du renderer : si elles persistent, traiter ce point séparément ; ne pas compenser en incrustant un ciel fixe.
5. Comparer screenshots avant/après, sans changer le gameplay. Aucun test Minecraft effectué ici. Les noms, tailles, canaux et ordre UV sont vérifiés statiquement, pas le rendu en jeu.
