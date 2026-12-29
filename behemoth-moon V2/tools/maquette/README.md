# Maquette 3D et robot des constructions de Béhémoon

Outils communs aux trois biomes. Faits et tenus par la conversation du Val (branche `constructions-val`). Python 3, Pillow, numpy ; Playwright seulement pour les images.

## Lancer (depuis ce dossier)

    python3 robot.py val/tisserand                         # contrôle : une ligne, le détail s'il y a un défaut (-v pour les pièges)
    python3 construire.py val/tisserand -o page.html -t "Titre"   # la maquette à ouvrir dans le navigateur ; plusieurs bâtiments possibles
    python3 photo.py page.html images.jpg '[{"bat":0,"v":[0.5,0.35,40,[24,18,26]]},{"marche":[21.5,17.1,26.5,-0.6,0]}]' 900 680 2
    python3 essais.py                                      # plante 17 défauts : le robot doit tous les trouver

Dans une image : `v` = [tour, hauteur, distance, [x,y,z visé]] ; `marche` = [x, y, z, regard, hauteur du regard] ; `cacher` = [1] sans le toit, [1,2] sans l'étage ; `nuit`, `scene` (0 plat, 1 pente, 2 bord de l'eau).
Coordonnées de l'image = coordonnées du plan + `o` (voir `construire.scenes`).

## Écrire un bâtiment pour son biome

Un fichier dans son propre dossier (`legion/tour_de_garde.py`, `croissant/tente.py`, avec un `__init__.py` vide). Repère : x vers l'est, z vers le sud (la rue), y = 0 : le bloc du sol.
Il donne : `TITRE, SOUS, FICHE` (HTML), `METIER` (ou `None`), `BAT` (le plan terminé par `relier`), `PARCELLE`, `DEPART`, `PIECES` (reliées entre elles sans sortir), `BUTS`, `DEDANS`, `OUVERT`, `BAIES`, et si besoin `TERRASSES` (à ciel ouvert), `PAR_DEHORS`, `rue`, `SOLS`, `SITES`, `VUES`.
`SOLS` : les sols de son biome, `plan.VAL`, `plan.LEGION` ou `plan.CROISSANT` (à ajuster chez soi). Le sens de chaque liste est en tête de `robot.py`. Exemple complet : `val/tisserand.py`.

- `plan.py` : poser des blocs ; escaliers et barrières se relient comme dans le jeu ; terrains d'essai.
- `toits.py` : toits à pignon, à croupe, en appentis, qui se croisent sans trou. À utiliser plutôt que de poser les tuiles à la main.
- `val/style.py` : murs, escaliers intérieurs, fenêtres, meubles **du Val**. À copier et adapter chez soi, pas à modifier.
  `garnir(...)` y remplit les murs nus d'une pièce sans couper le passage.
- Garder l'objet `s` (le plan) dans son module : `s.surface` et `s.perce` servent au robot pour voir ce qui dépasse d'un toit.
- `blocs.py`, `glb.py`, `formes.py` : lisent les modèles, les `.glb` et le code Java du mod (Val, Légion et Croissant).
- `nouveaux.py` : fabrique les blocs proposés pour le Val, pas encore dans le mod (`nouveaux/assets`).

Habitant ou bête dans la maquette : état `pnj:<nom du glb>[geste=repos,t=0,yaw=0]`. Il ne fait pas partie de la construction.

Une rivière : `SITES` avec `lit` (voir `val/passeur.py`). Exemples : 13 maisons dans `val/`.

## Ce que ça ne vérifie pas

La beauté, le vrai jeu, les terrains réels, Complementary, et le chemin réel des villageois (le robot simule un corps de 0,6 × 1,95 qui monte un bloc).
Montrés par une simple boîte (le nom le dit) : panneaux, lichen, statues en `.obj`. `LITS = ('…',)` dans le module : les blocs qui servent de lit chez son peuple.
