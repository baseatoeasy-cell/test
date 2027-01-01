# Les builds du peuple du Croissant (Mers de Régolithe)

Quinze lieux, tous validés en maquette par Alexandre le 01/01/2027. Rien n'est encore programmé ni essayé dans le vrai jeu.
Décisions, chiffres et lore : `claude/builds-croissant.md` et `claude/integration-builds-liste.md` (projet claude.ai).
Ce dossier s'utilise avec les outils communs de la branche `constructions-val` (dossier parent `tools/maquette`).

| Dossier ou fichier | Contenu |
|---|---|
| `structures/*.nbt` | les quinze lieux, prêts pour le jeu (air compris dans les deux grottes, `LootTable` dans les coffres) |
| `structures/*.json` | pour chaque lieu : où et comment le poser, l'ancre, les chemins, les habitants et les bêtes avec leur place |
| `assets/` | modèles et `blockstates` des 11 blocs nouveaux (aucune image nouvelle : textures déjà dans le mod) |
| `nouveaux/data/` | recettes, butin des blocs cassés, étiquettes (à fusionner dans celles du mod, pas à remplacer) |
| `nouveaux/assets/behemothmoon/models/item/` | les blocs dans l'inventaire |
| `nouveaux/assets/behemothmoon/creatures/thalven_voyageur.glb` | le même Thalven, avec `voyageur.marche` (boucle de 1,2 s) et `voyageur.baton` (1,1 s, touche vers 0,55 s) ; remplace celui du mod |
| `nouveaux/textes.json` | noms et pages JEI en `fr_fr`, `en_us`, `fr_ca` |
| `../../../src/main/resources/data/behemothmoon/loot_tables/chests/croissant/` | butin des coffres : `radeau`, `epave`, `campement`, `refuge` |

**Les recettes de `nouveaux/data` citent des blocs qui n'existent pas encore en Java : les copier dans `src/` en même temps que le code.**

## États des blocs nouveaux

- `croissant_matelas` : `facing` (du pied vers la tête), `part` = head, foot. Vrai lit (`#minecraft:beds`), à déclarer aussi comme lit des villageois.
- `croissant_roue` : `facing` (vers l'extérieur), `part` 0 à 3 (bit 1 : haut, bit 0 : case suivante), `pose` = montee (porte le bord de la caisse), seule, couchee.
- `croissant_ridelle`, `croissant_bache_flanc`, `croissant_bache_courbe`, `croissant_bache_dessus` : `facing`. `croissant_brancard` : `facing`, `bout`.
- `croissant_geode_fendue` : `eveillee`. `croissant_pierre_garde` : `facing`, `part` 0 et 1, `chargee`. `croissant_carillon` : `facing`. `croissant_cercle` : `part` 0 à 8 (x + 3 z).
- Collisions et lumières : `commun.py`.

## Commandes (depuis `tools/maquette`)

    python3 croissant/controle.py refuge thalven campement …   # robot
    python3 croissant/page.py page.html veilleur refuge …      # la maquette
    python3 croissant/exporter.py                              # refait les structures et les relit
    PYTHONPATH=. python3 croissant/nouveaux.py                 # refait recettes, objets, textes
    python3 croissant/butins.py ; python3 croissant/thalven_gestes.py

Les mages et les explorateurs (`crescent_mage`, `crescent_traveller`) existent déjà dans le mod, avec leurs animations ; `persos.py` lit leurs modèles Java pour la maquette.
