# Sentinelles

Tourelles de défense automatiques pour Forge 1.20.1, pensées pour un serveur multijoueur (3 à 5 joueurs).

**Installation** : le `.jar` va dans le dossier `mods` du serveur (Hosterfy) **et** dans celui de chaque joueur.
Le mod n'a aucune dépendance obligatoire.

## Les tourelles

| Tourelle | Branche | Ressource | Rôle |
|---|---|---|---|
| Arbalète | Début | Flèches (normales, à effets, spectrales) | Tourelle de départ, vraies flèches |
| Gatling | Create | Munitions | Tir très rapide, surchauffe |
| Mortier | Create | Obus | Tir en cloche par-dessus les murs, dégâts de zone, portée minimale 5 blocs |
| Flak | Create | Munitions (2/tir) | Anti-aérien uniquement, explosion autour de la cible |
| Tesla | Mekanism | Énergie FE | Éclair qui rebondit sur 4 cibles |
| Givre | Magie | Carburant arcanique | Ralentit et gèle en zone |
| Soutien | Magie | Carburant arcanique | Soigne les alliés, ne tire jamais |
| Sculk | Endgame | Énergie FE (25 000/tir) | Onde sonique : traverse les murs, ignore l'armure |

Carburant arcanique : lapis, éclat d'améthyste, gemme de Source (Ars Nouveau), essence arcanique (Iron's Spells)
= 4 charges ; bloc de lapis = 36 charges. Modifiable avec les tags `sentinelles:arcane_fuel` et
`sentinelles:arcane_fuel_rich` (data pack ou KubeJS).

## Le menu (clic droit)

- 4 emplacements de munitions / carburant (les hoppers, Create, AE2 et Refined Storage peuvent les remplir).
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
- Les kills des tourelles ne donnent **pas d'XP** ni le butin réservé aux joueurs (pas de ferme gratuite).
- 24 tourelles max par joueur, dont 3 tourelles sculk.
- Les tourelles ne cassent jamais de blocs.
- Les tourelles à tir instantané voient et tirent **à travers le verre** (pratique pour garder ses fenêtres) ;
  l'arbalète, qui tire de vraies flèches, a besoin d'un passage libre.

## Configuration

Fichier : `world/serverconfig/sentinelles-server.toml` sur le serveur (créé au premier lancement).
Pour l'appliquer aux nouveaux mondes, copiez-le dans `defaultconfigs/`. Forge l'envoie aux joueurs à la connexion.

Réglages : PvP autorisé ou non, intervalle de recherche de cible (performance), limites par joueur, protection,
volume, multiplicateur boss, XP / butin des kills, chauffe, et pour **chaque tourelle** : activée, dégâts,
portée, délai entre tirs, coût par tir.

## Recettes

Les recettes utilisent les objets de Create, Mekanism, Ars Nouveau, Iron's Spells et Deeper and Darker quand ces
mods sont présents ; sinon une recette vanilla prend le relais automatiquement. Voir JEI en jeu.

## Pour les développeurs

- Compilation : `./gradlew build` (Java 17), ou le workflow GitHub `Build Sentinelles`.
- `tools/make_assets.py` régénère textures, modèles et interface ; `tools/make_data.py` les recettes, tags et
  tables de butin.
