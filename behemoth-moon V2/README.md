# Behemoth Moon — addon pour Enhanced Celestials (Forge 1.20.1) — v1.2.0

Ajoute **une 4ᵉ lune** à Enhanced Celestials, sans toucher aux siennes (Blood, Blue, Harvest et leurs versions « Super » restent intactes), un **Happy Day** le lendemain, et deux objets pour suivre les lunes.

## 🌗 Le cycle des lunes
**Une nuit sur 3 pile est une lune spéciale.** Son type est tiré au sort selon des poids réglables :

| Lune | Chance par nuit |
|---|---|
| Lune Béhémoth | 10 % |
| Lune de Sang, Lune Bleue, Lune des Moissons | 6 % chacune |
| Super Lune de Sang, Super Lune Bleue, Super Lune des Moissons, Super Lune | 1,8 % chacune |
| Nuit ordinaire | 66,7 % |

Le mod réécrit en continu les prévisions d'Enhanced Celestials pour suivre ce cycle. Les lunes forcées avec `/ec setLunarEvent` sont respectées. Section `moon_cycle` de la config : `interval_nights` et `weights`. Mets `enabled = false` pour rendre la main à EC.

## 🌑 La Lune Béhémoth
- Grosse lune **violet-écarlate fissurée**, lumière de nuit teintée, **brouillard violet**.
- Au lever : message **« The Heavy Hitters Are Out... »**, **rugissement de boss**, musique angoissante toute la nuit.
- **Impossible de dormir.**
- **Spawn maison** : tous les spawns naturels sont bloqués. La lune fait apparaître elle-même ses mobs autour de chaque joueur (24 à 48 blocs) :
  - **terrestres** : Mutant Monsters, les plus forts de Born in Chaos, Umvuthana Raptor et Frostmaw de Mowzie's Mobs ;
  - **volants** : Stymphalian Bird (Ice and Fire), Latcher et Whettled (Saint's Dragons), Naga (Mowzie) ;
  - **10 mobs max par joueur, dont 25 % de volants au plus** (réglable).
- Les règles de spawn propres à chaque mod (biomes, chance de 5 % des Mutants…) ne s'appliquent plus : les terrestres apparaissent vraiment.
- Les mobs de la lune donnent **XP ×2**.

## ☀ Le Happy Day — toujours après une Lune Béhémoth
Il démarre **dès que la lune se termine** (aube, `/time set day`, pluie… tous les cas) et dure jusqu'au crépuscule :
- **Tous les mobs de la lune disparaissent** dans un nuage de fumée, y compris ceux des chunks non chargés (au rechargement). Les mobs renommés avec une étiquette sont gardés.
- Message, carillon, **feux d'artifice**, **soin et faim restaurés**.
- **Célérité, Vitesse, Chance II, Héros du village** toute la journée.
- **Aucun mob hostile** ne spawn naturellement, **XP ×2**, **récoltes ×2**.
- **Le Marchand du Happy Day** : un marchand ambulant au nom doré qui reste jusqu'au crépuscule. Il propose 3 offres garanties (fioles d'XP, pommes dorées, pomme de Notch) et **9 offres tirées au hasard** parmi plus de 40 objets de ton pack : Create, Mekanism, Mystical Agriculture, Ars Nouveau, Iron's Spells, Ice and Fire, Twilight Forest, Apotheosis, Enigmatic Legacy, Draconic Evolution, Occultism, Nature's Aura, Aether, Farmer's Delight… Ses prix n'augmentent pas et les stocks sont généreux.

## 📖 Almanach lunaire
Clic droit : ouvre un livre double page, avec des marque-pages pour changer de chapitre. On tourne les pages avec les flèches, la molette ou les touches ← →.
- **Sommaire**
- **Ce soir** : la situation actuelle et le temps restant, la prochaine lune spéciale et la prochaine Béhémoth, le rythme du cycle.
- **Calendrier** : les lunes à venir et passées (celles invoquées par un sceau sont marquées ✦), et les Happy Days.
- **Codex des lunes** : une page par lune, avec sa **chance par nuit** (barre et %), ses **effets réels**, un texte d'ambiance et sa prochaine date.
- **Le Jour Heureux** : son histoire et ses bénédictions, tirées de ta config.
- **Sceaux lunaires** : les règles, et **la recette de chaque sceau** affichée avec les vraies icônes (survole-les pour le nom).
- **Instruments** : l'almanach et le sablier, avec leurs recettes.

Pendant la Lune Béhémoth, le croissant de la couverture devient rose vif.

**Craft :**
```
 Améthyste   Longue-vue  Améthyste
 Poche d'encre lumineuse  Livre  Poche d'encre lumineuse
 Plaque de laiton  Horloge  Plaque de laiton
```
(**plaque de laiton de Create OU lingot d'or**, les deux marchent)

## ⏳ Sablier lunaire
- **En main** : affiche au-dessus de la barre d'outils le **temps restant** de la lune en cours ou du Happy Day (sinon : « La nuit tombe dans… » / « L'aube dans… »).
- **Clic droit** : la même chose dans le chat, plus la prochaine lune spéciale.
- Le sable **s'écoule en violet** pendant la Lune Béhémoth et **en or** pendant le Happy Day.

**Craft :**
```
 Plaque de laiton  Plaque de laiton  Plaque de laiton
 Verre             Sable             Verre
 Plaque de laiton  Améthyste         Plaque de laiton
```

Les deux objets se trouvent dans l'onglet créatif « Outils et utilitaires » et dans JEI.

## 🔮 Sceaux lunaires (invocation)
Un sceau par lune, 8 au total, plus le **Sceau lunaire vierge** qui sert de base.
- **S'utilise le jour** : la lune choisie se lève **la nuit suivante**, puis le sceau est consommé.
- **Un seul sceau par nuit.**
- La lune qui était prévue cette nuit-là n'est **pas perdue** : elle est **décalée d'une nuit**. Le reste du cycle n'est pas modifié.
- Une Lune Béhémoth invoquée donne aussi un Happy Day.

Les recettes vont de la plus simple à la plus dure, et toutes sont visibles dans l'almanach (chapitre Sceaux) et dans JEI :

| Sceau | Ingrédients principaux | Difficulté |
|---|---|---|
| Vierge (×2) | laiton ou or, poches d'encre lumineuse, améthyste | — |
| Super Lune | quartz, poudre lumineuse | ★ |
| Lune des Moissons | essence d'inferium (Mystical Agriculture), blé, citrouilles, botte de foin | ★ |
| Lune Bleue | lapis, saphirs (Ice and Fire), cristaux de prismarine | ★★ |
| Lune de Sang | carminite (Twilight Forest), larme de ghast, blocs d'os, œil d'araignée fermenté | ★★ |
| Super Lune des Moissons | sceau Moissons + éclats de prospérité, carottes dorées, pastèques scintillantes, diamant | ★★★ |
| Super Lune Bleue | sceau Bleu + gemmes de source (Ars Nouveau), diamants, cœur de la mer | ★★★★ |
| Super Lune de Sang | sceau Sang + crâne de wither squelette, débris de netherite, obsidienne pleureuse, sang de dragon de feu | ★★★★ |
| **Lune Béhémoth** | sceau Super Sang + étoile du Nether, éclats d'écho, matériaux épiques (Apotheosis), poussière astrale (Enigmatic Legacy) | ★★★★★ |

Chaque ingrédient moddé a un remplaçant vanilla si son mod est absent.

---

## Compiler et installer
Même méthode que la v1.0 : remplace le contenu du dossier `behemoth-moon` de ton dépôt GitHub par celui-ci. Le fichier `.github/workflows/build.yml` à la racine du dépôt compile tout seul. Le jar est ensuite `behemothmoon-1.1.0.jar` (Actions → Artifacts).
Sur PC : `gradlew build` dans le dossier, puis récupère le jar dans `build/libs/`.

Remplace l'ancien `behemothmoon-1.0.0.jar` dans `mods` (client **et** serveur).

**Config** : l'ancien `config/behemothmoon-common.toml` est corrigé automatiquement : les nouvelles options sont ajoutées avec leurs valeurs par défaut, les anciennes sont retirées. Pour repartir de zéro, supprime-le.

## Commandes (opérateur)
| Commande | Effet |
|---|---|
| `/ec setLunarEvent behemothmoon:behemoth_moon` | Force la Lune Béhémoth cette nuit |
| `/ec lunarForecast` | Prévisions d'Enhanced Celestials |
| `/behemothmoon check` | Mobs trouvés (terrestres/volants) + offres du marchand ignorées |
| `/behemothmoon mobs <modid>` | Liste les mobs d'un mod (clic = copier l'id) |
| `/behemothmoon status` | État de la lune / du Happy Day |
| `/behemothmoon happyday start` / `stop` | Teste le Happy Day (en journée) |
| `/behemothmoon sweep` | Retire les mobs de lune restants |

**Pour tester un cycle complet** : `/ec setLunarEvent behemothmoon:behemoth_moon` → `/time set night` → observe → `/time set day`. La lune se termine, les mobs disparaissent et le Happy Day démarre.

## Réglages principaux (`config/behemothmoon-common.toml`)
| Réglage | Défaut | Rôle |
|---|---|---|
| `moon_cycle.interval_nights` | 3 | Une lune spéciale toutes les N nuits |
| `moon_cycle.weights` | liste | Poids de chaque lune (`"id, poids"`) |
| `ground_mobs` / `flying_mobs` | listes | `"modid:mob, poids, groupe_min, groupe_max"` |
| `max_mobs_per_player` | 10 | Nombre de mobs de lune autour de chaque joueur |
| `flying_share` | 0.25 | Part maximale de volants |
| `spawn_interval_seconds` | 4 | Rythme des apparitions |
| `spawn_distance_min` / `max` | 24 / 48 | Distance d'apparition |
| `despawn_when_moon_ends` | true | Disparition des mobs à la fin de la lune |
| `happy_day.merchant.*` | — | Nom, nombre d'offres, listes d'offres `"objet, quantité, prix_objet, prix_quantité, utilisations"` |
| `client.hourglass_actionbar` | true | Affichage du sablier au-dessus de la barre |

Tout s'applique **en direct**, sauf les réglages marqués `[WORLD RESTART]` (chance, phases, messages, couleurs, sommeil).

## À savoir
- Comme les lunes d'EC, la Lune Béhémoth ne se lève que **par ciel dégagé** (`requires_clear_skies` d'EC).
- **Frostmaw** est un boss qui « dort » à son apparition et se réveille quand on l'approche ou le frappe. Retire-le de `ground_mobs` s'il ne te plaît pas.
- L'almanach et le sablier lisent les prévisions d'Enhanced Celestials. Si une future version d'EC change son fonctionnement, ils l'indiquent proprement au lieu de planter.
