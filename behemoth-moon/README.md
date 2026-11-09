# Behemoth Moon — addon pour Enhanced Celestials (Forge 1.20.1)

Ajoute **une 4ᵉ lune** à Enhanced Celestials, sans toucher aux siennes (Blood, Blue, Harvest et leurs versions « Super » restent intactes) :

## 🌑 La Lune Béhémoth
- Grosse lune **violet-écarlate fissurée** (texture maison), lumière de nuit teintée, **brouillard violet**.
- Au lever : message de chat **« The Heavy Hitters Are Out... »** + **rugissement de boss** + musique d'ambiance angoissante pendant toute la nuit.
- **Impossible de dormir.**
- Les mobs habituels ne spawnent plus. **Seuls** spawnent : Mutant Monsters, les plus forts de Born in Chaos et de Mowzie's Mobs, et les volants hostiles d'Ice and Fire / Saint's Dragons (pas les gros dragons).
- **Peu mais costauds** : le plafond de mobs hostiles est réduit (×0,35 par défaut).
- Les mobs de la lune donnent **XP ×2**, et **disparaissent dans un nuage de fumée à l'aube** (sauf s'ils ont un nom).
- Les joueurs voient l'effet « Behemoth Moon » tant qu'elle est levée.

## ☀ Le Happy Day (le lendemain)
- Message + carillon + **feux d'artifice** autour des joueurs, **soin et faim restaurés**.
- Toute la journée : **Célérité, Vitesse, Chance II, Héros du village** (réductions chez les villageois).
- **Aucun mob hostile** ne spawn naturellement (grottes comprises).
- **XP ×2** sur les mobs tués et **récoltes ×2** (cultures mûres uniquement).
- Un **marchand ambulant** vient rendre visite.
- L'effet « Happy Day » affiche le temps restant jusqu'au crépuscule.

Tout est réglable dans `config/behemothmoon-common.toml` (créé au premier lancement).

---

## 1. Obtenir le fichier .jar

Le projet est le code source du mod : il faut le compiler une fois. Deux méthodes :

### Méthode A — sans rien installer (GitHub, gratuit)
1. Crée un compte sur github.com, puis un **nouveau dépôt** (bouton « New »).
2. « uploading an existing file » → glisse **tout le contenu** du dossier `behemoth-moon` (y compris le dossier `.github`). Valide (« Commit changes »).
3. Onglet **Actions** → la compilation démarre toute seule (~5 min).
4. Clique sur l'exécution terminée (coche verte) → en bas, **Artifacts → behemothmoon-jar** → tu obtiens un zip contenant `behemothmoon-1.0.0.jar`.

> Si l'upload web ignore le dossier `.github` (dossier caché), crée-le à la main : « Add file → Create new file », nom `.github/workflows/build.yml`, et colle le contenu du fichier.

### Méthode B — sur ton PC
1. Installe **Java 17 (JDK)** (par ex. Temurin 17 sur adoptium.net).
2. Dans le dossier du projet : `gradlew build` (Windows) ou `./gradlew build` (Mac/Linux).
3. Le mod est dans `build/libs/behemothmoon-1.0.0.jar`.

## 2. Installer
Glisse `behemothmoon-1.0.0.jar` dans le dossier `mods` (client **et** serveur), à côté d'Enhanced Celestials (obligatoire).

## 3. Tester en jeu (opérateur)
| Commande | Effet |
|---|---|
| `/ec setLunarEvent behemothmoon:behemoth_moon` | Force la Lune Béhémoth cette nuit |
| `/ec lunarForecast` | Prévisions des prochaines lunes |
| `/ec lunarForecast recompute` | Recalcule les prévisions (à faire après installation ou changement de chance) |
| `/behemothmoon` | Aide |
| `/behemothmoon check` | Vérifie quels mobs de la liste existent dans ton modpack |
| `/behemothmoon mobs <modid>` | Liste tous les mobs d'un mod (clic = copier l'id) |
| `/behemothmoon status` | État de la lune / du Happy Day |
| `/behemothmoon happyday start` / `stop` | Teste le Happy Day |

## 4. Réglages principaux (`config/behemothmoon-common.toml`)
| Réglage | Défaut | Rôle |
|---|---|---|
| `chance` | 0.06 | Chance qu'une nuit éligible soit une Lune Béhémoth (les lunes d'EC sont à 0.1) |
| `min_nights_between` | 12 | Nuits minimum entre deux Lunes Béhémoth |
| `mobs` | liste | Mobs autorisés : `"modid:mob, poids, groupe_min, groupe_max"` |
| `monster_cap_multiplier` | 0.35 | Densité de mobs (1.0 = normal) |
| `block_sleeping` | true | Interdit de dormir |
| `rise_message` | The Heavy Hitters Are Out... | Message au lever |
| `xp_multiplier` / `despawn_at_dawn` | 2.0 / true | Récompense et disparition à l'aube |
| `happy_day.chance` | 1.0 | Chance d'avoir un Happy Day après la lune |
| `happy_day.effects` | haste, speed, luck II, hero | Effets de la journée |
| `happy_day.crop_multiplier` | 2.0 | Récoltes |
| `client.fog_distance_factor` | 0.4 | Épaisseur du brouillard (1.0 = aucun) |

Les réglages marqués **[WORLD RESTART]** (chance, mobs, couleurs, messages…) s'appliquent au **rechargement du monde** ; lance ensuite `/ec lunarForecast recompute`. Les réglages du Happy Day et du brouillard s'appliquent en direct.

## 5. À savoir
- **Pluie** : comme les lunes d'EC, la Lune Béhémoth ne se déclenche que par ciel dégagé (réglage d'EC `requires_clear_skies`).
- **IDs Saint's Dragons** : `saintsdragons:latcher` et `saintsdragons:whettled` sont des suppositions. Au démarrage, le log liste les ids réellement disponibles ; sinon utilise `/behemothmoon mobs saintsdragons` puis corrige la liste. Un id inconnu est simplement ignoré (aucun crash).
- **Frostmaw / Ferrous Wroughtnaut** : ce sont des boss avec un comportement d'éveil propre à Mowzie's Mobs ; ils sont en poids faible (2). Retire-les de la liste si leur comportement en spawn naturel ne te plaît pas.
- Le Happy Day et la détection de la lune ne concernent que l'**Overworld** (il faut au moins un joueur dans l'Overworld pendant la nuit).
- Le dossier `config/behemothmoon/generated_datapack/` est régénéré automatiquement : ne pas le modifier.

## Régénérer sons et textures (optionnel)
`python tools/make_sounds.py` et `python tools/make_textures.py` (Python 3 + numpy, scipy, Pillow, ffmpeg). Sons et textures sont 100 % synthétisés par ces scripts, sans échantillon externe.
