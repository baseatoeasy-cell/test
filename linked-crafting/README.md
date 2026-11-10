# Linked Crafting (Forge 1.20.1)

**Établi relié** : une table de craft posée sur un coffre. Elle utilise directement le contenu des coffres,
tonneaux et stockages collés à elle (et des coffres collés à ces coffres).

- Recette : table de craft + coffre (sans forme).
- Panneau de stockage à gauche : recherche (`@mod`, `#tag`), tri (quantité / nom / mod), clic gauche = pile,
  clic droit = moitié, Maj+clic = vers l'inventaire, Maj+clic droit = un seul. Avec un objet en main, cliquer
  sur le panneau le range dans les coffres.
- Après chaque craft, les cases vidées de la grille sont re-remplies depuis les coffres : Maj+clic sur le
  résultat craft tant qu'il y a des ingrédients.
- JEI : le bouton « + » remplit la grille depuis les coffres (puis l'inventaire). R / U marchent sur le panneau.
- Boutons sous le résultat : vider la grille dans les coffres, ranger l'inventaire (barre rapide gardée).
- Crafting Tweaks : rotation / équilibrage / vidage sur la grille.

Config : `config/linkedcrafting-common.toml` (chaînage, distance, liste blanche / noire des blocs).
Tags pour datapacks / KubeJS : `#linkedcrafting:storage`, `#linkedcrafting:storage_blacklist`.

## Compiler

`./gradlew build` → `build/libs/linkedcrafting-<version>.jar`. GitHub Actions le fait à chaque push
(artefact `linkedcrafting-jar`), puis lance les game tests (`./gradlew runGameTestServer`).

Textures : `python3 tools/make_block_textures.py`, `python3 tools/make_gui.py`.
