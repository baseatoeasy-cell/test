# Maquette 3D et robot des constructions de Béhémoon

Outils communs aux trois biomes. Faits et tenus par la conversation du Val (branche `constructions-val`). Python 3, Pillow, numpy ; Playwright seulement pour les images.

## Lancer (depuis ce dossier)

    python3 robot.py val/tisserand                         # contrôle : une ligne, le détail s'il y a un défaut (-v pour les pièges)
    python3 construire.py val/tisserand -o page.html -t "Titre"   # la maquette à ouvrir dans le navigateur ; plusieurs bâtiments possibles
    python3 photo.py page.html images.jpg '[{"bat":0,"v":[0.5,0.35,40,[24,18,26]]},{"marche":[21.5,17.1,26.5,-0.6,0]}]' 900 680 2
    python3 essais.py                                      # plante 25 défauts : le robot doit tous les trouver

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
- `escalier_L` (même fichier) : escalier tournant pour les pièces de 5 × 5. Il faut une case libre devant la première marche et une à l'arrivée.
- `ENCLOS = {nom: case}` : ce qui doit rester fermé portillons clos. `LIMITES` : si l'on marche plus loin que la parcelle (galeries de `val/mine.py`).
- Coffre : `s.coffre(x,y,z,côté,table)` ou `s.butin[x,y,z] = 'behemothmoon:chests/<peuple>/<lieu>'`. Le robot refuse un coffre sans table, coincé ou inatteignable. Modèle de tables : `butins.py`.
- Garder l'objet `s` (le plan) dans son module : `s.surface` et `s.perce` servent au robot pour voir ce qui dépasse d'un toit.
- `blocs.py`, `glb.py`, `formes.py` : lisent les modèles, les `.glb` et le code Java du mod (Val, Légion et Croissant).
- `nouveaux.py` : fabrique les blocs proposés pour le Val, pas encore dans le mod (`nouveaux/assets`).

Habitant ou bête dans la maquette : état `pnj:<nom du glb>[geste=repos,t=0,yaw=0]`. Il ne fait pas partie de la construction.

Petite structure isolée : `val/petites.py` (`petite(...)` donne un module complet, `sentier(...)` un chemin qui s'efface, `elaguer(s)` ôte les feuilles qui ne tiennent à rien).
Une rivière : `SITES` avec `lit` (voir `val/passeur.py`). Exemples : 47 pièces dans `val/` (très grand : `val/temple.py`).

## Ce que ça ne vérifie pas

La beauté, le vrai jeu, les terrains réels, Complementary, et le chemin réel des villageois (le robot fait avancer un corps de 0,6 × 1,95 qui ne saute pas et monte 0,6, comme un habitant ; c'est une simulation).
Montrés par une simple boîte (le nom le dit) : panneaux, lichen, statues en `.obj`. `LITS = ('…',)` dans le module : les blocs qui servent de lit chez son peuple.

## Refusé par le robot depuis le 29/12, 18h40

Un passage où il faut sauter, un linteau trop bas au-dessus d'une marche, un tapis contre une porte de deux blocs (l'habitant se cogne d'un seizième), une étagère à hauteur de tête dans le passage, une porte encombrée, une clôture qui ne ferme pas, un coffre sans butin, un nénuphar enfoncé dans l'eau.

## Assembler un village (`village.py`)

`python3 village.py -c` contrôle les six villages d'exemple, `python3 village.py -o page.html` en fait une maquette.

- `village(genre, forme, graine, relief, riviere)` : genre `arrivee`, `bourg`, `village`, `hameau` ; forme `croisee`, `rue`, `etoile`, `ronde`, `coteau`, `rive`.
- Le hasard passe par `Alea`, copie de `java.util.Random` : le portage Java devra redonner le même village pour la même graine.
- Ordre : place (et Temple), rues, maisons de l'eau, grands bâtiments, métiers, maisons dans les trous, champs, étals, chemins de porte, lampadaires, relief.
- Les rues sont réglées en demi-blocs : jamais plus d'un demi-bloc entre deux cases, donc on ne saute pas. Un village incomplet ou trop raide est retiré au sort (huit essais au plus).
- Un autre peuple peut reprendre la classe avec son catalogue (`METIERS`, `MAISONS`, `LOIN`, `TYPES`).

Pas de minerai ni de bloc précieux en décor (le robot le signale). Dans une mine seulement : `MINERAIS = True`, et peu de minerais.
