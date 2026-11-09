# Rottweiler Companions — Forge 1.20.1 (v1.1.0)

Mod compagnon pour Minecraft Forge 1.20.1 : une niche et un Rottweiler noir et feu animé en 3D par GeckoLib. Il grandit, obéit aux ordres et progresse en niveaux.

## Obtenir un chien

1. Fabrique la **Niche de Rottweiler** (planches et bûches de sapin, laine marron) et pose-la.
2. Fabrique un **Sceau de lignée** (table de craft) :

   |   |   |   |
   |---|---|---|
   |   | Lingot d'or |   |
   | Cuir | Rayon de miel | Cuir |
   |   | Os |   |
3. Clic droit sur la niche avec le sceau : un chiot apprivoisé arrive.

## Interactions

| Action | Effet |
|---|---|
| **Clic droit main vide** | Ouvre le menu du chien |
| **Maj + clic droit main vide** | Caresse (cœurs, queue qui remue) |
| Clic droit avec de la **viande** | Soigne 4 PV et fait grandir le chiot (+5 % par morceau, 20 pour l'âge adulte) |
| Clic droit avec un **Biscuit de dressage** | +30 XP de dressage, soigne 2 PV |

## Le menu

**Onglet Ordres** : quatre boutons, le mode actuel est encadré.
- **Suis** : il te suit et attaque les monstres hostiles.
- **Assis** : il reste sur place, ne se bat pas.
- **Couché** : il s'allonge (nouvelle animation), récupère 1 PV toutes les 3 s, ne se bat pas.
- **Garde** : il garde l'endroit où tu as donné l'ordre, chasse les monstres dans un rayon de 14 blocs, puis revient à son poste.

**Onglet Stats** : niveau, barre d'XP, points à dépenser et 4 statistiques (10 rangs max chacune, 1 point par rang).
- **Vitalité** : +3 PV max par rang
- **Force** : +0,8 dégât de morsure par rang
- **Robustesse** : +1,5 armure et +5 % de résistance au recul par rang
- **Agilité** : +3 % de vitesse par rang

Le chien gagne de l'XP en achevant des créatures (plus elles sont robustes, plus elles rapportent) et avec les biscuits. Chaque niveau donne 1 point, niveau max 40 (assez de points pour tout maxer).

À gauche du menu : aperçu 3D du chien, ses PV, sa croissance et son nombre de créatures tuées.

## Collier clouté (le chien n'est plus perdu à sa mort)

Quand ton Rottweiler meurt, tu récupères son **Collier clouté** (dans ton inventaire, sinon au sol). Il garde son nom, son âge, son niveau et ses stats. Clic droit sur une niche avec le collier : le chien revient avec la moitié de ses PV.

## Biscuit de dressage

Recette sans forme : 2 blé + 1 poudre d'os + 1 viande cuite (bœuf, porc, poulet, mouton ou lapin), ce qui donne 4 biscuits.

## Comportement

- Il ne s'attaque pas aux creepers (pas d'explosion à côté de toi), aux endermen ni aux piglins zombifiés, ni aux animaux apprivoisés de son maître.
- Il ne se reproduit plus avec du blé : les chiots viennent uniquement de la niche.
- Un Rottweiler sauvage (`/summon`) s'apprivoise avec de la viande, comme un loup.
- Le chiot ne combat pas, il a une voix plus aiguë.

## Sons

Les sons ont été entièrement refaits : aboiements graves (4 variantes), « bouf » contenu, grognements (3), jappements de douleur, gémissements, halètement après une course, reniflements, gros soupir quand il est couché. Ils ont des sous-titres.

Les fichiers sont dans `src/main/resources/assets/rottweilercompanions/sounds/`. Pour les remplacer par de vrais enregistrements, garde les mêmes noms de fichiers (`.ogg`, **mono**, 44,1 kHz) et recompile, sans toucher au code.

## Versions et dépendances

- Minecraft **1.20.1**, Forge **47.4.x** (testé sur 47.4.28 côté projet), Java **17**
- **GeckoLib 4.7.2** pour Forge 1.20.1 (obligatoire côté client et serveur)
- Recettes en objets vanilla uniquement.

## Compilation

Windows : lance `build.bat`. Linux / macOS : `bash build.sh`. Le jar se trouve ensuite dans `build/libs/rottweilercompanions-1.1.0.jar`. Mets ce jar et GeckoLib dans le dossier `mods` du client et du serveur.

## Compatibilité avec les mondes existants

Les chiens déjà présents gardent leur mode et leur croissance. Ils démarrent au niveau 0. Les anciens identifiants (`lineage_seal`, `rottweiler_kennel`) sont inchangés.
