# Sentinelles

Tourelles de défense automatiques pour Forge 1.20.1, pensées pour un serveur multijoueur (3 à 5 joueurs).

**Installation** : le `.jar` va dans le dossier `mods` du serveur (Hosterfy) **et** dans celui de chaque joueur.
Le mod n'a aucune dépendance obligatoire.

## Les tourelles

| Tourelle | Branche | Ressource | Rôle |
|---|---|---|---|
| Arbalète | Début | Flèches (normales, à effets, spectrales) + combustible | Tourelle de départ, vraies flèches |
| Gatling | Create | Munitions + combustible | Tir très rapide, surchauffe |
| Mortier | Create | Obus + combustible | Tir très en cloche par-dessus les murs, vise jusqu'à 40 blocs plus haut, dégâts de zone, pas à moins de 5 blocs |
| Flak | Create | Munitions (2/tir) + combustible | Anti-aérien uniquement, explosion autour de la cible |
| Aquatique | Create | Harpons + énergie FE (250/tir) | Ne vise que ce qui est dans l'eau (nageurs, noyés, gardiens, passagers de bateaux), tire sous l'eau et attire sa cible |
| Tesla | Mekanism | Énergie FE | Éclair qui rebondit sur 4 cibles |
| Lance-flammes | Mekanism | Énergie FE (120/tir) | Cône de feu à 8 blocs, enflamme les mobs mais **jamais les blocs** ; ignore les mobs immunisés au feu et ceux dans l'eau |
| Givre | Magie | Carburant arcanique | Ralentit et gèle en zone |
| Soutien | Magie | Énergie FE (400/impulsion) | Soigne les alliés, ne tire jamais |
| Sculk | Endgame | Énergie FE (25 000/tir) | Onde sonique : traverse les murs, ignore l'armure |
| Baliste de la Légion (Behemoth Moon) | Béhémoon | Carreaux de la Légion + combustible | 44 blocs, 200 dégâts toutes les 3 s : le carreau traverse 5 cibles, les repousse et les ralentit |
| Héliorite (Behemoth Moon) | Béhémoon | Énergie FE (50 000 par impulsion, 2 par seconde) | Rayon de soleil : 60 dégâts, jusqu'à 180 après 5 s sur la même cible |

Les deux tourelles de Béhémoon n'ont de recette que si Behemoth Moon est installé. Elles frappent à pleine force les
grosses créatures de Béhémoon (tag `sentinelles:full_damage`) ; les boss (tag, ou 600 points de vie et plus) ne prennent que ce qu'elles leur faisaient en 1.6.0. 3 tourelles d'héliorite
au plus par joueur. Modèles et textures : `tools/make_behemoon.py`.

**Combustible** (arbalète, gatling, mortier, flak) : tout combustible de four, de n'importe quel mod (charbon,
bois, bâtons de Blaze, seau de lave...). Il ne brûle que quand la tourelle a une cible : une tourelle en veille ne
consomme rien. Consommation par tick de combat : 1 (arbalète, mortier) ou 2 (gatling, flak), soit 80 s ou 40 s de
combat par charbon.

**Eau** : toutes les tourelles se posent sous l'eau, mais seule l'aquatique voit et tire à travers l'eau. Les flèches
s'y arrêtent et les obus explosent à sa surface.

**Tir sûr** : une tourelle ne tire que si le tir va toucher. Ligne de vue dégagée pour les tirs instantanés,
trajectoire complète simulée pour les flèches et les obus (pas de mur, pas d'allié ni de passant sur le chemin).

Carburant arcanique (givre) : lapis, éclat d'améthyste, gemme de Source (Ars Nouveau), essence arcanique (Iron's Spells)
= 4 charges ; bloc de lapis = 36 charges. Modifiable avec les tags `sentinelles:arcane_fuel` et
`sentinelles:arcane_fuel_rich` (data pack ou KubeJS).

## L'armurier de sentinelles

Nouveau métier de villageois. Posez un **établi d'ingénieur** (fer, redstone, cuivre, établi, planches) près d'un
villageois sans emploi : il devient armurier de sentinelles (tablier de cuir, lunettes de soudeur, ceinture à outils).
Comme tout villageois, il propose 2 échanges tirés au hasard par niveau :

| Niveau | Échanges possibles |
|---|---|
| Novice | achète poudre à canon et fer, vend des munitions |
| Apprenti | achète du charbon, vend harpons et châssis de tourelle |
| Compagnon | achète de la redstone, vend obus et modules vierges |
| Expert | tourelles arbalète (20 émeraudes), gatling, aquatique (36), mortier, flak, lance-flammes (40), modules de portée et de cadence |
| Maître | Tesla (48), givre, soutien (44), modules de puissance et d'efficacité, **sculk (64 émeraudes + 4 éclats d'écho)** |

## Pose au sol, au plafond ou sur un mur

Une tourelle se colle à la face sur laquelle on la pose : au sol, au plafond (tête en bas) ou sur n'importe quel mur.
Le socle est toujours contre le bloc support et la tête vise dans le repère du socle. Le mortier tire ses obus en
s'éloignant du mur ; au plafond, il ne tire que s'il a de la place pour sa trajectoire.

## Le menu (clic droit)

- 4 emplacements de munitions / carburant et 2 de combustible (les hoppers, Create, AE2 et Refined Storage peuvent
  les remplir).
- 4 emplacements de **modules** : portée (+20 %), cadence (-20 % de délai), puissance (+25 %), efficacité.
- Boutons : **Hostiles / Passifs / Joueurs** (ce que la tourelle vise), **Cible** (proche, faible, fort),
  **Redstone** (ignorée, active avec un signal, ou éteinte par un signal).

## Propriétaire et équipes

La tourelle appartient au joueur qui la pose. Ses alliés sont les joueurs de **son équipe vanilla** :

```
/team add base
/team join base Alex Bob Charlie
```

Les alliés, leurs animaux apprivoisés, leurs Recruits et leurs invocations ne sont **jamais** visés. Seuls le
propriétaire, son équipe et les opérateurs peuvent ouvrir ou casser une tourelle. Une tourelle posée par une
machine (déployeur Create) appartient au premier joueur qui l'ouvre.

## Équilibrage anti-abus (par défaut)

- Dégâts × 0,3 contre les boss (tag `forge:bosses`, `sentinelles:bosses`, ou 150 PV max et plus).
- Les mobs tués par une tourelle lâchent **leur XP, leur équipement et leur butin** comme s'ils avaient été tués par un
  joueur (le kill est crédité au propriétaire s'il est connecté, sinon à un faux joueur).
- 24 tourelles max par joueur, dont 3 tourelles sculk.
- Les tourelles ne cassent jamais de blocs.
- Les tourelles à tir instantané voient et tirent **à travers le verre** (pratique pour garder ses fenêtres) ;
  l'arbalète, qui tire de vraies flèches, a besoin d'un passage libre.

## Succès

28 succès dans l'onglet « Sentinelles » : fabrication de chaque tourelle, des munitions et des modules, premiers
kills, creeper désamorcé, défense de raid, phantom abattu, boss achevé, onde sonique, arsenal complet...

## Langues

Tout le mod est traduit en français (`fr_fr`) et en anglais (`en_us`) : chaque joueur le voit dans la langue de son
jeu.

## Configuration

Fichier : `world/serverconfig/sentinelles-server.toml` sur le serveur (créé au premier lancement).
Pour l'appliquer aux nouveaux mondes, copiez-le dans `defaultconfigs/`. Forge l'envoie aux joueurs à la connexion.

Après une mise à jour qui change des valeurs par défaut (1.0 → 1.1 : soutien en FE, XP activée), supprimez l'ancien
fichier pour le régénérer.

Réglages : PvP autorisé ou non, combustible (multiplicateur et consommation par tourelle), intervalle de recherche de cible (performance), limites par joueur, protection,
volume, multiplicateur boss, XP / butin des kills, chauffe, et pour **chaque tourelle** : activée, dégâts,
portée, délai entre tirs, coût par tir.

## Recettes

Chaque tourelle a deux recettes : une avec les objets de Create, Mekanism, Ars Nouveau, Iron's Spells ou Deeper and
Darker, active quand ces mods sont là, et une recette **vanilla** qui prend le relais automatiquement s'il en manque
un. Un test automatique vérifie à chaque compilation que tout se fabrique sans aucun autre mod. Voir JEI en jeu.

| Tourelle | Avec les mods | En vanilla |
|---|---|---|
| Arbalète | (vanilla) | arbalète, distributeur, planches, fer |
| Gatling | laiton, mécanisme de précision, alliage d'andésite, boîtier en laiton (Create) | distributeur, redstone, bloc de fer |
| Mortier | alliage d'andésite, roues dentées, boîtier en andésite (Create) | chaudron, pistons, pierre lisse |
| Flak | laiton, mécanismes de précision, boîtier en laiton (Create) | longue-vue, distributeurs, blocs de fer |
| Aquatique | mécanisme de précision, boîtier en cuivre (Create) | coquille de nautile, distributeur |
| Tesla | alliage infusé, circuits, acier, tablette d'énergie (Mekanism) | blocs de cuivre et de redstone, diamant |
| Lance-flammes | alliage infusé, circuits, acier (Mekanism) + bâtons de blaze, boule de feu | blocs de magma, bâtons de blaze, bloc de redstone, boule de feu |
| Givre | bloc de gemme de Source (Ars) ou essence arcanique (Iron's) | bloc de lapis |
| Soutien | bloc de gemme de Source (Ars) ou essence arcanique (Iron's) | pomme dorée |
| Sculk | carapace du Warden, cœur des profondeurs (Deeper and Darker) | catalyseur sculk, étoile du Nether |

## Pour les développeurs

- Compilation : `./gradlew build` (Java 17), ou le workflow GitHub `Build Sentinelles`.
- Tests en jeu : `./gradlew runGameTestServer` lance un serveur Forge, joue les 18 scénarios de
  `SentinellesGameTests` (tirs réels, alliés épargnés, combustible, mur, eau, XP, recettes vanilla, échanges de
  l'armurier, villageois qui prend le métier, lance-flammes sans feu de blocs, blaze ignoré, tourelles au mur et au plafond) et s'arrête.
  Le workflow GitHub les lance à chaque compilation.
- `tools/make_assets.py` régénère textures, modèles et interface ; `tools/make_data.py` les recettes, tags et
  tables de butin.
