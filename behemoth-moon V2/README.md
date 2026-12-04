# Behemoth Moon — addon pour Enhanced Celestials (Forge 1.20.1) — v2.16.0

Ajoute **une 4ᵉ lune** à Enhanced Celestials, sans toucher aux siennes (Blood, Blue, Harvest et leurs versions « Super » restent intactes), un **Happy Day** le lendemain, et deux objets pour suivre les lunes.

## 🌗 Le cycle des lunes
**Chaque nuit, le ciel fait un tirage :**

| Résultat | Chance par nuit |
|---|---|
| Lune Béhémoth | 7 % |
| Une Super lune (Sang, Bleue, Moissons ou Super Lune) | 20 % (5 % chacune) |
| Une lune normale (Sang, Bleue ou Moissons) | 40 % (≈ 13,3 % chacune) |
| Nuit ordinaire | 33 % |

Le mod réécrit en continu les prévisions d'Enhanced Celestials pour suivre ce tirage. Les lunes forcées avec `/ec setLunarEvent` sont respectées. Section `moon_cycle` de la config : `moon_weights` (`behemothmoon:ordinary_night` = nuit ordinaire) et `roll_every_nights`.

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
- **La trêve** : pendant la Lune Béhémoth, ses monstres (et tout monstre hostile non apprivoisé) ne se ciblent jamais entre eux et ne se font aucun dégât, même par accident (projectiles, explosions, attaques de zone). Hors Lune Béhémoth, rien ne change.
- **La traque** : les monstres de la lune sentent les joueurs jusqu'à **64 blocs, à travers les murs**, choisissent une proie et **ne la lâchent plus de la nuit** (même sans la voir).
- **5 vagues** (une toutes les 2 min, annoncées par un titre + message + rugissement) ; chaque vague arrive **d'un coup** (le plafond est rempli immédiatement) :

  | Vague | Début | Vie / attaque | Mobs max / joueur | Un groupe toutes les |
  |---|---|---|---|---|
  | 1 | lever | +0 % | 10 | 4 s |
  | 2 | 2 min | +15 % | 15 | 3,4 s |
  | 3 | 4 min | +30 % | 20 | 2,8 s |
  | 4 | 6 min | +45 % | 25 | 2,2 s |
  | 5 | 8 min → aube | +60 % | 30 | 1,6 s |

  Le bonus s'applique aussi aux mobs déjà présents (vie actuelle mise à l'échelle).

## ☀ Le Happy Day — toujours après une Lune Béhémoth
Il démarre **dès que la lune se termine** (aube, `/time set day`, pluie… tous les cas) et dure jusqu'au crépuscule :
- **Tous les mobs de la lune disparaissent** dans un nuage de fumée, y compris ceux des chunks non chargés (au rechargement). Les mobs renommés avec une étiquette sont gardés.
- Message, carillon, **feux d'artifice**, **soin et faim restaurés**.
- **Célérité, Vitesse, Chance II, Héros du village** toute la journée.
- **Aucun mob hostile** ne spawn naturellement, **XP ×2**, **récoltes ×2**.
- **Fortune lunaire** : tout ce qu'un joueur mine tombe comme avec **Fortune III**, même avec un outil sans enchantement (sauf Toucher de soie, et les outils déjà en Fortune III ou plus). Réglage `fortune_iii`.
- **La Lune répare l'armure** portée, dès l'aube (ou à la connexion), selon les monstres de la lune abattus dans la nuit, avec un message dans le chat :

  | Palier | Monstres de la lune abattus | Réparation |
  |---|---|---|
  | 1 Survivant | 0 à 19 | +25 % |
  | 2 Combattant | 20 à 44 | +50 % |
  | 3 Champion | 45 à 79 | +75 % |
  | 4 Légende | 80 et plus | +100 % |

  (`armor_repair`, `kill_tiers`, `repair_percents`)
- **Le Marchand de la Lune** (nouveau) : à l'aube, il **tombe de la Lune Béhémoth comme une comète violette** à côté de **chaque joueur**, au milieu d'une **pluie d'étoiles filantes inoffensives** qui laissent des éclats du Béhémoth (lumineux) là où elles tombent. Il **flotte** : sur terre, au-dessus de l'eau, ou dans les airs à côté d'un joueur sans sol. Un joueur **sous terre** ne le reçoit pas tant qu'il n'est pas remonté ; un joueur en élytres, dès qu'il se pose. Il félicite le joueur dans le chat. Son menu (aux couleurs du mod) a deux onglets :
  - **Cadeau** : ses mots sur ta nuit, ton palier et le **cadeau**, qui grandit avec le palier : éclats (3 / 6 / 10 / 16), lingots de Béhémoth (palier 3+), livre lunaire (palier 2+), **Sceau de la Lune Béhémoth** (palier 4) et des **trésors rares des autres mods** tirés d'une liste par palier (diamants, matériaux d'Apotheosis, essences de Mystical Agriculture, métaux de Twilight Forest, sang de dragon, Draconium, Etherium, artefacts d'Artifacts, totem…). Un cadeau par joueur et par Jour Heureux.
  - **Boutique** : éclats, lingots et blocs de Béhémoth **contre des émeraudes**, sceaux vierges et sceaux de chaque lune **contre des éclats du Béhémoth**, et **un livre lunaire au choix** (niveau 3, 32 éclats), achetable **une seule fois** par Jour Heureux.
  - Il est intouchable, et repart vers la lune à la fin du Jour Heureux. Section `happy_day.moon_merchant` de la config.
- **Le Marchand du Happy Day** : un marchand ambulant au nom doré qui reste jusqu'au crépuscule. Il propose 3 offres garanties (fioles d'XP, pommes dorées, pomme de Notch) et **9 offres tirées au hasard** parmi plus de 40 objets de ton pack : Create, Mekanism, Mystical Agriculture, Ars Nouveau, Iron's Spells, Ice and Fire, Twilight Forest, Apotheosis, Enigmatic Legacy, Draconic Evolution, Occultism, Nature's Aura, Aether, Farmer's Delight… Ses prix n'augmentent pas et les stocks sont généreux. Il **ne vend plus aucun objet du mod** (c'est le Marchand de la Lune qui s'en charge). Il arrive partout (barque en mer, il flotte à côté de toi s'il n'y a pas de sol) sauf sous terre, est **protégé** (tourelles, monstres, pièges) et repart à la fin du Jour Heureux.

## 📖 Almanach lunaire
En main, c'est un **vrai tome en 3D** (cuir nuit semé d'étoiles, coins et fermoir d'argent lunaire, médaillon au croissant, nervures sur le dos, tranche de vélin, signet violet) ; pendant une Lune Béhémoth il **s'éveille** : son croissant et les runes du dos s'allument en magenta. Dans l'inventaire, une icône assortie.
Clic droit : ouvre un **grimoire ancien tombé de la lune** (reliure de cuir nuit semé d'étoiles, coins et fermoirs d'argent lunaire sertis de gemmes violettes, phases de la lune gravées, runes luisantes, pages de vélin vieilli tachées et jaunies sur les bords, cadres à l'encre violette passée, lune fantôme et constellations derrière le texte, signet de satin violet), double page, avec des marque-pages pour changer de chapitre. On tourne les pages avec les flèches, la molette ou les touches ← →.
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

**Chaque sceau a deux recettes de même difficulté** : une avec des objets de tes mods, et une 100 % vanilla (diamant à la place du saphir, bloc de redstone à la place de la carminite, etc.). L'almanach affiche les deux.

## ⚔ Arsenal du Béhémoth
Les mobs de la Lune Béhémoth tués par un joueur lâchent des **éclats de Béhémoth** : 60 % de chance, et plus de 1 éclat pour les gros mobs.
- **Lingot de Béhémoth** : 4 éclats + 1 lingot de netherite.
- **Épée** : 16 dégâts, 2800 de durabilité. Elle se forge autour d'une épée en netherite.
- **Marteau de guerre** : 25 dégâts, très lent. Chaque coup crée une **onde de choc** : 40 % des dégâts aux monstres à 3,5 blocs, qui sont repoussés.
- **Armure** : 7/16/12/7 (42 points), robustesse 7 par pièce, recul −15 %. Chaque pièce se forge autour de sa version netherite. Aucune pièce ne brûle. *Minecraft plafonne l'armure à 30 et la robustesse à 20, sauf si un mod relève ces limites.*
  - **Modèle 3D** : alliage violet cerclé d'or, incrustations de pierre de lune aux veines lumineuses, heaume à visière aux yeux brillants, cornes et crête de cristaux, cœur de lune sur le plastron, cristaux dans le dos, spallières à cristaux, brassards à runes, ceinture à cœur de lune, genouillères, bottes à griffes. Les cristaux, veines et runes **brillent dans le noir**, avec ou sans shaders (comme les cristaux des créatures). Visible sur les joueurs, les supports d'armure et les mobs humanoïdes. Les **garnitures d'armure** (*armor trims*) s'affichent proprement sur ses plaques, comme sur une armure vanilla. **Compatible Epic Fight** : quand Epic Fight anime le joueur (3ᵉ et 1ʳᵉ personne) ou un mob, la lueur suit exactement ses animations (plus de cristaux lumineux « figés » en double).
- **Bonus du set complet** : Force I et Résistance I pendant la Lune Béhémoth, +1 éclat par mob, brouillard plus léger. La première fois, un haut fait **ÉPIQUE** s'affiche avec titre à l'écran et fanfare.
- **Bloc de Béhémoth** : 4 éclats + 4 obsidiennes pleureuses + 1 bloc d'améthyste = 8 blocs (une pyramide complète = 21 crafts). Il ne se redécompose plus en lingots.

## 🌠 Phare météore
Il ressemble à une balise vanilla, aux couleurs de la Lune Béhémoth. Sur une **pyramide**, il projette un **rayon violet** jusqu'au ciel, et de ce rayon jaillissent des **étoiles filantes à tête chercheuse** qui fondent sur les monstres alentour. Il ne vise jamais les joueurs, les animaux ni les villageois.
- **Étages** : de 1 à 4, ils donnent une portée de 16 à 40 blocs et une cadence de 3 s à 1,2 s.
- **Matériaux** : la puissance est la moyenne des blocs. Fer ×1, or ×1,25, émeraude ×1,5, diamant ×2, netherite ×3, Béhémoth ×4. Dégâts par étoile = (2 + 1,5 × étages) × puissance. À partir de la netherite, il vise 2 monstres à la fois.
- **Clic droit** : un menu affiche la pyramide, la puissance, la portée, la cadence, les dégâts, les matériaux, avec un bouton allumer/éteindre et un bouton pour couper le son.
- Le verre laisse passer le rayon. Un toit plein l'arrête au plafond, mais le phare continue de tirer.
- **Craft** : balise + lingots + éclats + obsidienne pleureuse.

## ✨ Enchantements lunaires
Trois enchantements qu'aucune table d'enchantement ne propose. On les obtient :
- en **craftant** le livre (niveau I), puis en combinant deux livres à l'enclume pour monter aux niveaux II et III ;
- dans les **coffres** : livres enchantés aléatoires, plus une chance en plus dans les cités antiques, cités de l'End, bastions, bibliothèques de forteresse, manoirs, temples, donjons et puits de mine (`arsenal.lunar_book_chests`) ;
- chez les **bibliothécaires** et chez le **Marchand de la Lune** (un livre au choix, une fois par Jour Heureux), ou dans son cadeau.

- **Tueur de colosses** (épées, haches, tridents, armes de mêlée) : +15 % de dégâts par niveau contre les gros monstres (40 PV et plus), +25 % contre les mobs Béhémoth. Des étincelles écarlates jaillissent quand le bonus s'applique.
- **Chute d'étoiles** (armes de mêlée) : 8 % de chance par niveau qu'une étoile filante tombe sur la cible.
- **Égide lunaire** (plastron) : −4 % de dégâts par niveau face aux monstres, −10 % face aux mobs Béhémoth. Un éclat violet et un tintement montrent qu'elle a amorti le coup.

## 🌊🦅⛏ Nulle part où fuir : l'eau, les airs et les grottes
Pendant la Lune Béhémoth, les mobs s'adaptent à l'endroit où se trouve chaque joueur :
- **Dans l'eau ou sur l'eau** (nage, bateau, radeau) : uniquement des monstres marins, sous la surface autour de lui. Deeplings et Coralssus (Cataclysm), Thrashers (Upgrade Aquatic), Deep Ones (Alex's Caves), Maw, Anglerfish et Eel (Aquamirae), Gwib (Undergarden), Angler Fish (Deeper and Darker), Sirènes et Serpents de mer (Ice and Fire), Noyés et Gardiens. Liste : `spawns.sea_mobs`.
- **En hauteur** (vol en élytres, base dans le ciel, pilier, haute tour : 10 blocs ou plus au-dessus du sol alentour) : uniquement des monstres volants, à sa propre altitude et devant lui s'il vole. Oiseaux de Stymphale (Ice and Fire), Latchers et Whettleds (Saint's Dragons), Naga (Mowzie's Mobs), Vesper (Alex's Caves), Zéphyr (Aether), Spectres et Ghastguards (Twilight Forest), Phantoms et Blazes. Liste : `spawns.flying_mobs`. En plus, **à chaque vague, 1 à 2 Endgels** (Hedge's Bestiary) viennent pour chaque joueur en hauteur (`spawns.endgels_enabled`, `endgels_min`, `endgels_max`).
- **Sous terre** (pas de ciel au-dessus, 8 blocs ou plus sous la surface : grottes, mines, bunker) : uniquement des monstres souterrains, sur le sol de la grotte à 10-28 blocs. **Chaque monstre n'apparaît que là où il tient** : les petits se faufilent dans les tunnels étroits, les géants ne viennent que dans les grandes cavernes. Alex's Caves (Vallumraptors, Tremorsaurus, Underzealots, Watchers, Corrodents, Magnetrons, Teletors, Boundroids, Brainiacs, Caniacs, Licowitch, Forsaken), Deeper and Darker (Shattered, Sculk Centipede, Sludge, Stalker), Undergarden (Rotlings, Rotwalkers, Rotbeasts, Nargoyles, Munchers, Sploogies, Forgotten), Twilight Forest (Trolls, Minotaures, Roi araignée, Scarabées, Redcaps, Gobelins), Ice and Fire (Myrmex soldats et sentinelles, Goules, Serviteurs, Chevaliers et Scuttlers de l'effroi), Cataclysm (Crabes d'améthyste, Koboletons). Le Ravageur et sa meute descendent aussi dans la grotte si elle est assez grande. Liste : `spawns.cave_mobs`.
- **Sur la terre ferme** : rien ne change.

Les **deux marchands du Jour Heureux** suivent le joueur aussi : en barque (ou en lévitation) s'il est sur l'eau, sur sa plateforme ou en flottant à côté de lui s'il est en hauteur. S'il vole en élytres ou s'il est sous terre, ils attendent qu'il se pose ou remonte.

## 👁 Les Présences (visuel uniquement)

- **Le Grand Gardien** (*the Great Guardian*) : certains jours (1 sur 10), un sage colossal de jade et d'or (couronne de lumière, bâton à orbe de cristal tenu bien en main, petit orbe de lumière posé dans l'autre main, anneau de glyphes qui tourne derrière sa tête) se dresse au-delà de l'horizon et **observe le monde toute la journée**, même pendant un Jour Heureux. Message au lever du jour : *☀ You feel an ancient, wise gaze settle upon you...*
- **Le Chef des Légions** (*the Lord of the Legions*) : certaines nuits (1 sur 10), sous n'importe quelle lune (les lunes spéciales aussi, sans toucher à leurs effets), un tyran colossal en armure de plaques noircies cerclée de bronze terni (heaume cornu couronné de pointes rougeoyantes, yeux ardents, mains sur une grande épée **encore ruisselante de sang**, soleil noir cerclé d'un fin anneau écarlate derrière la tête) fait de même jusqu'à l'aube. Message : *☾ A cold, hateful gaze falls upon you. Something beyond the sky is watching...*
- Ils se dressent **haut dans le ciel**, très loin : les montagnes, les arbres et les nuages passent devant. Sous la taille, leur corps **se dissout dans la brume** (fondu progressif, aucune coupure nette, jamais « dans le sol »).
- **Ils te suivent du regard** : ils se tiennent à quelques centaines de blocs et glissent avec toi ; quand tu marches, leur tête tourne pour rester sur toi, leur corps suit lentement. Ils baissent les yeux vers toi.
- Ils apparaissent lentement (une douzaine de secondes), s'estompent à l'aube / au crépuscule, sous la pluie et dans le brouillard du Béhémoth.
- **Le son** : quand tu tournes les yeux vers eux, tu les entends (le Grand Gardien : un chœur céleste ; le Chef des Légions : un grondement, une respiration de géant et un cœur qui bat), de plus en plus fort à mesure que tu les regardes. **Si tu les fixes**, leurs yeux s'embrasent, ils se penchent vers toi et répondent (son unique). Sons originaux, catégorie « Ambiance ».
- **Yeux lumineux, avec ou sans shaders** (halo de lumière autour des yeux). Ils ne changent rien d'autre.
- Réglages : section `presences` (`enabled`, `dawn_chance`, `dusk_chance`). Test : `/behemothmoon presence dawn|dusk|none`.

## 👹 Créatures du Béhémoth
À chaque Lune Béhémoth, **autour de chaque joueur, une fois** : **1 Ravageur et une meute de 4 Traqueurs** arrivent entre 30 s et 2 min après le lever de la lune (ou après la connexion du joueur), uniquement sur la terre ferme. Ils s'ajoutent aux autres mobs de la lune sans leur prendre de place (`spawns.wave_ravagers` / `wave_stalkers`). Ailleurs : œufs (onglet créatif « Lune Béhémoth ») ou `/summon`. Ceux d'un œuf ou d'une commande ne disparaissent pas tout seuls.
- **Ravageur du Béhémoth** : golem de pierre violette et d'éclats de Béhémoth, environ 3,5 blocs de haut. 220 PV, armure 14, insensible au recul, dégâts des projectiles et explosions divisés par deux, pas de dégâts de chute. Il frappe en abattant ses deux poings (22 dégâts). Il déclenche aussi une **onde de choc** : il rugit, se dresse et frappe le sol, ce qui blesse et projette tout ce qui est à moins de 7 blocs. Un saut au bon moment permet de l'esquiver.
- **Traqueur du Béhémoth** : immense loup aux épines de cristal, très rapide. 60 PV, il sent les joueurs jusqu'à 64 blocs, même à travers les murs, et **hurle** quand il en repère un. Il **bondit** sur sa cible entre 4 et 14 blocs, griffes en avant (×1,5 dégâts), et mord au corps-à-corps.
- **Sbires du Ravageur** : petits golems de pierre noire mouchetée de violet, aux yeux carrés lumineux. Quand le Ravageur meurt, il éclate en **2 à 5 sbires** (environ 1,5 bloc, 40 PV, armure 10, rapides, frappe éclair), qui traquent sans relâche le joueur qui l'a tué. Ils ne l'oublient jamais (même après une déco ou une mort), ne disparaissent pas, et s'il les sème de plus de 40 blocs pendant 8 s, ils jaillissent du sol près de lui. Pas d'onde de choc, juste la frappe.
- **Fouisseur** (grottes, Lune Béhémoth seulement) : bête basse et trapue de pierre prune et de terre tassée, pattes-pelles à griffes de cristal, crête d'éclats lumineux sur le dos, yeux brillants. 35 PV, 5 dégâts, vitesse 0,40. Il **nage dans la roche sous le sol** de la grotte vers sa proie : seule sa crête dépasse, la terre se soulève sur son passage, et il est intouchable pendant ce temps. Près du joueur, il **surgit du sol et bondit** (bond surprise, ×1,6 dégâts). À sa mort, **1 à 2 Fragments de Fouisseur** se détachent de son corps : des morceaux vivants de sa pierre, avec un éclat planté dedans, deux yeux dépareillés et quatre pattes de crabe à griffes de cristal (10 PV, 2 dégâts, très rapides, sans butin).
- **Fouisseur des abysses** (grottes, Lune Béhémoth seulement) : brute colossale de pierre abyssale noire qui marche sur les poings, bras-pioches à griffes de cristal, corne-foreuse, défenses et grappes de cristaux sur le dos. 125 PV, 12 dégâts, vitesse 0,25, armure 12. **Bond dévastateur** (5 à 14 blocs) : il retombe en blessant et projetant tout dans un rayon de 4,5 blocs. Ses coups peuvent infliger **Fatigue de minage II** (10 s). Quand il n'y a pas de chemin, il **creuse à travers les blocs** pour atteindre sa proie (avec drop, jamais les conteneurs ni les blocs à inventaire, l'obsidienne ou la bedrock ; respecte `mobGriefing` ; `spawns.deep_burrower_digs`). **C'est le seul qui apparaît aussi hors Lune Béhémoth** : dans les grottes de l'Overworld, sous la couche Y 0, de jour comme de nuit, à peu près aussi souvent qu'un Enderman en grotte. Jamais dans les grottes spéciales d'autres mods (Alex's Caves, Deep Dark, grottes de Biomes O' Plenty / Regions Unexplored, Deeper and Darker, Undergarden). Réglages : `deep_burrower_natural_spawns`, `deep_burrower_max_y` (0), `deep_burrower_natural_chance` (1.0, à baisser pour le rendre plus rare), `deep_burrower_biome_blacklist`.
- **Les Fouisseurs ne quittent jamais les grottes** : au soleil ils se pétrifient et tombent en poussière ; la nuit, si le joueur remonte à la surface, ils s'arrêtent à l'entrée de la grotte et l'attendent, et s'ils se retrouvent dehors ils rentrent ou replongent sous terre. Poids parmi les mobs des grottes : `spawns.burrower_weight` (10) et `spawns.deep_burrower_weight` (4).
- **Butin** (tables de butin, quelle que soit la cause de la mort, lune ou pas) : le Ravageur, le Traqueur et le Fouisseur des abysses lâchent toujours **1 à 3 éclats** (+ Butin), le Fouisseur 0 à 1, un sbire 1 éclat environ une fois sur trois, un fragment rien. +1 avec l'armure complète.
- Leurs cristaux, leurs runes et leurs yeux brillent dans le noir. Ils comptent comme des mobs Béhémoth : Tueur de colosses, Égide lunaire, hauts faits de chasse.
- Modèles et animations : `tools/mobs/` (une description Python génère le modèle Java, les animations, les textures et des aperçus).

## 🏆 Hauts faits (progrès)
28 hauts faits dans l'écran des Progrès (nouveaux : *Un visiteur venu d'en haut*, *Le grimoire élu*, *Bien combattu*, *Réparé par la Lune*, *Nulle part où se cacher*, *Déterré*, *Tueur des abysses*) (touche L), classés par rareté : **Commun**, **Rare**, **Épique**, **Légendaire**. Le chat annonce chaque haut fait avec sa rareté en couleur. Les rares ont un carillon, les épiques et légendaires une fanfare. L'armure complète déclenche en plus un titre à l'écran et une gerbe de particules.
Exemples : voir une Lune Béhémoth se lever, y survivre, tuer 25 puis 100 mobs Béhémoth, forger chaque arme, porter l'armure complète, invoquer une lune avec un sceau, frapper 4 monstres d'une seule onde de choc, tuer un monstre avec une étoile, éveiller un Phare météore, compléter sa pyramide, réunir les trois livres.

## 🇫🇷 Langues
Tout le mod est en anglais et en français (fr_fr et fr_ca) : almanach, menus, objets, hauts faits, messages. Les textes de la config restés par défaut sont traduits automatiquement. Si tu les modifies, ton texte s'affiche tel quel. Le message de lever de lune reste en anglais, comme demandé.

---

## Compiler et installer
Même méthode que la v1.0 : remplace le contenu du dossier `behemoth-moon` de ton dépôt GitHub par celui-ci. Le fichier `.github/workflows/build.yml` à la racine du dépôt compile tout seul. Le jar est ensuite `behemothmoon-2.3.0.jar` (Actions → Artifacts).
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
| `/behemothmoon wave <n>` | Saute à la vague n (test) |
| `/behemothmoon presence <dawn\|dusk\|none>` | Fait venir (ou partir) la Présence du jour ou de la nuit en cours (test) |
| `/behemothmoon kills <n>` | Fixe ton nombre de monstres de la lune abattus (test des paliers, puis `/behemothmoon happyday start`) |

**Pour tester un cycle complet** : `/ec setLunarEvent behemothmoon:behemoth_moon` → `/time set night` → observe → `/time set day`. La lune se termine, les mobs disparaissent et le Happy Day démarre.

## Réglages principaux (`config/behemothmoon-common.toml`)
| Réglage | Défaut | Rôle |
|---|---|---|
| `moon_cycle.moon_weights` | liste | Poids de chaque lune (`"id, poids"`) |
| `arsenal.shard_drop_chance` | 0.6 | Chance de butin d'éclats |
| `arsenal.set_bonus` | true | Bonus du set complet |
| `arsenal.enchants_in_loot` / `enchants_in_trades` | true / true | Enchantements lunaires dans les coffres / chez les villageois |
| `arsenal.lunar_book_chests` | liste | `"table_de_butin, pourcentage"` : chance d'un livre en plus |
| `arsenal.merchant_sells_lunar_book` / `merchant_lunar_book_level` | true / 3 | Le marchand du Jour Heureux vend un livre lunaire, à ce niveau |
| `ground_mobs` / `flying_mobs` | listes | `"modid:mob, poids, groupe_min, groupe_max"` |
| `max_mobs_per_player` | 10 | Nombre de mobs de lune autour de chaque joueur |
| `flying_share` | 0.25 | Part maximale de volants |
| `spawn_interval_seconds` | 4 | Rythme des apparitions |
| `spawn_distance_min` / `max` | 24 / 48 | Distance d'apparition |
| `despawn_when_moon_ends` | true | Disparition des mobs à la fin de la lune |
| `waves_enabled` / `wave_count` / `wave_seconds` | true / 5 / 120 | Les vagues |
| `wave_stat_bonus` | 0.15 | +vie/+attaque par vague |
| `wave_spawn_boost` | 0.5 | +50 % de mobs max par vague |
| `wave_interval_cut` | 0.15 | Spawner −15 % d'intervalle par vague |
| `hunt_range` | 64 | Portée de la traque (0 = comportement normal) |
| `clear_skies` | true | Pas de pluie pendant une nuit de Lune Béhémoth |
| `cave_mobs` | liste | Monstres des grottes |
| `burrower_weight` / `deep_burrower_weight` / `deep_burrower_digs` | 10 / 4 / true | Les Fouisseurs |
| `happy_day.fortune_iii` / `armor_repair` | true / true | Fortune lunaire / réparation de l'armure |
| `happy_day.kill_tiers` / `repair_percents` | 20, 45, 80 / 25, 50, 75, 100 | Paliers et réparation |
| `happy_day.moon_merchant.*` | — | Marchand de la Lune : nom, pluie d'étoiles, offres, prix du livre, cadeaux par palier |
| `happy_day.merchant.*` | — | Nom, nombre d'offres, listes d'offres `"objet, quantité, prix_objet, prix_quantité, utilisations"` |
| `client.hourglass_actionbar` | true | Affichage du sablier au-dessus de la barre |

Tout s'applique **en direct**, sauf les réglages marqués `[WORLD RESTART]` (chance, phases, messages, couleurs, sommeil).

## À savoir
- **La lune chasse les nuages** : une nuit de Lune Béhémoth (dès le crépuscule), la pluie et l'orage sont annulés, car Enhanced Celestials cache toutes les lunes (et leur brouillard) quand il pleut. Réglage `clear_skies`.
- **Le marchand du Jour Heureux est protégé** : aucun mob ne peut le cibler et aucun dégât ne le touche (tourelles, flèches, explosions, feu…), sauf un coup d'épée direct d'un joueur et `/kill`.
- **Frostmaw** est un boss qui « dort » à son apparition et se réveille quand on l'approche ou le frappe. Retire-le de `ground_mobs` s'il ne te plaît pas.
- L'almanach et le sablier lisent les prévisions d'Enhanced Celestials. Si une future version d'EC change son fonctionnement, ils l'indiquent proprement au lieu de planter.

## 🌠 L'Émissaire sélénien (v2.5.0)

- **Lunes combattues** : chaque Lune Béhémoth où un joueur tue au moins **10 monstres** compte comme combattue, **à partir du palier Maître** du mod Paliers (sans Paliers : dès le début). L'almanach (première page et « Cette nuit ») affiche le **compteur de Lunes Béhémoth valides restantes** avant la venue de l'Émissaire, la règle (10 monstres) et, pendant une Lune Béhémoth, la progression de la nuit (X/10).
- **La 25ᵉ** : pendant la journée, une **grosse météorite turquoise** tombe à 24–44 blocs du joueur, sur un terrain naturel (jamais sur des constructions, des cultures, de l'eau, ni près du lit ou d'un village). Elle creuse un **cratère** avec une roche de **météorite sélénienne** et de la **sélénite** (de quoi bâtir l'autel), et un feu de camp d'âme sur le bord.
- **Les visiteurs** : l'**Émissaire sélénien** (guerrier-mage de jade et d'or, bâton de cristal) et deux **Explorateurs du Croissant** (capes violette et indigo, lanterne astrale) en sortent et **restent au cratère jusqu'au crépuscule**. Invulnérables. Clic droit : dialogue.
- **Les cadeaux** : l'Émissaire donne les **Chroniques de Béhémoon** (le livre d'histoire : Béhémoon, les Séléniens, le Peuple du Croissant, la Légion Écarlate, la guerre, ceux qui regardent, le chemin) et le **Cœur sélénien**. Si tu les perds, il les redonne.
- **L'autel** (4 couches, 4 blocs de haut aux coins) : **couche 1** = 25 sélénites polies en 5×5 ; **couche 2** = un pilier de sélénite sur chaque coin + l'**Autel sélénien** (fabriqué avec le Cœur) au centre ; **couche 3** = un 2ᵉ pilier sur chaque pilier ; **couche 4** = une sélénite brute sur chaque pilier. En tout : 25 sélénites polies, 8 piliers, 4 sélénites brutes, 1 autel. (Encastrer les piliers et l'autel dans la dalle marche aussi.) S'il manque quelque chose, le clic droit dit quel bloc et où, et des étincelles rouges montrent tous les blocs fautifs. La nuit, à ciel ouvert, clic droit : un **rayon turquoise** monte vers Béhémoon. *Le voyage s'ouvrira avec la dimension.*
- **Hauts faits** (cachés) : *Une étoile est tombée*, *Les Chroniques*, *Le Chemin de lumière*.
- **Commandes de test** : `/behemothmoon emissary` (compteur), `emissary fought <n>`, `emissary call` (la météorite tombe tout de suite), `emissary depart` (les visiteurs repartent tout de suite), `emissary reset`.
- **Config** (`[emissary]`) : `enabled`, `moons_fought` (25), `kills_per_moon` (10), `count_from_paliers_master` (true).

### v2.5.1
- **Le bâton** : l'Émissaire tient son bâton bien droit devant lui, le poing refermé dessus (il ne traverse plus son bras).
- **Le départ** : l'Émissaire prévient qu'il ne peut pas rester longtemps et invite le joueur à les rejoindre au plus vite (nouvelle page de dialogue). Une minute avant le **crépuscule** du jour de leur arrivée (au moins 5 minutes après), un message prévient ; puis un **faisceau turquoise** (le même que celui de l'autel) s'ouvre sur chacun des trois visiteurs, qui s'élèvent vers les étoiles et disparaissent. S'ils sont partis pendant ton absence, ils ont simplement disparu.
- **Les cadeaux** : si tu n'es jamais venu lui parler, l'Émissaire te laisse quand même les Chroniques et le Cœur à son départ (ou à ta prochaine connexion).
- **Chroniques en 3D** : un vrai tome en main, au sol et dans les cadres (cuir de jade pâle, coins et nervures d'or, cristal turquoise dans un soleil d'or) ; l'icône 2D reste dans l'inventaire.
- **Livre** : le titre « Chroniques de Béhémoon » s'affiche sur deux lignes, les liens longs du sommaire passent à la ligne, chaque schéma reste sur la même page que sa légende, et un nouveau **schéma de côté** montre la hauteur des piliers.
- **Autel** : il accepte les piliers et l'autel **posés sur la dalle ou encastrés dedans** (piliers de 2 ou 3 blocs) ; la fenêtre de nuit est élargie (12 500 → 23 500) et un message distinct dit quand le ciel est bouché.
- **Almanach** : *L'Émissaire t'attend à son cratère, jusqu'au crépuscule*, puis *L'Émissaire est reparti vers Béhémoon*.

### v2.5.2
- **Météorite** : la recherche d'un point de chute se fait en 3 passes de moins en moins exigeantes (24–44, puis 24–64, puis 24–80 blocs ; arbres au-dessus acceptés ; pente plus forte ; ruches et sable suspect ne bloquent plus ; plus loin du lit seulement au premier essai). En survie elle retente toutes les 5 s de jour, elle finit donc toujours par tomber. `emissary call` retire d'abord les anciens visiteurs.
- **Almanach** : compteur de Lunes Béhémoth valides restantes avant l'Émissaire, sur la première page et dans « Cette nuit » ; progression de la nuit pendant une Lune Béhémoth ; message clair si le palier Maître n'est pas encore atteint.
- **Autel** : les Chroniques expliquent la construction couche par couche (avec les numéros de couche sur le schéma de côté et la liste des blocs) ; l'autel indique le bloc manquant et ses coordonnées, et montre tous les blocs fautifs avec des étincelles rouges.

## 🏮 Les explorateurs du Croissant (v2.6.0, revus en v2.6.1)
- **Qui** : des **éclaireurs** du Peuple du Croissant, envoyés **par paires** dans tous les mondes par les anciens pour trouver une terre où vivre loin de la guerre (leurs camps des Mers de Régolithe tiennent encore… pour l'instant). Un **explorateur** (manteau violet usé et rapiécé, sabre-croissant d'argent lunaire au fourreau sur la hanche) et un **mage** (longue robe minuit à bande brodée de laiton, **vrai chapeau de mage** à large bord et pointe recourbée avec boucle en croissant et gemme violette, longs cheveux et barbe d'argent, bâton au croissant et à l'orbe, trois pierres-runes qui tournent autour de lui). L'explorateur tire la **brouette** du campement **à deux mains** derrière lui (poignées levées) ; quand il la lâche, elle se pose sur ses pieds.
- **Où et quand** : dans **toutes les dimensions sauf l'Overworld** (Nether, End, Aether, etc.), environ **tous les 2 à 4 jours** par joueur ; quand c'est l'heure et que tu es hors de l'Overworld, ils arrivent dans la minute ou les deux. **Chaque joueur a ses propres rencontres** : plusieurs paires peuvent errer sur le serveur en même temps, dans des dimensions différentes. Une fois sur deux près de toi (18–30 blocs), une fois sur deux au loin (60–96 blocs) avec un message de direction. Ils restent **1,5 jour** puis repartent : ils ne restent jamais immobiles longtemps, de peur que le **Chef des Légions** les retrouve.
- **Dialogue** (clic droit) : 3 pages chacun + **une page propre à chacune des 11 dimensions** du modpack : Nether, End, Aether, Twilight Forest, Undergarden, Bumblezone, Otherside, Eternal Starlight, Trias, Jurassique, Crétacé (et une page générique avec le nom du monde pour toute autre dimension).
- **Combat** (ils viennent de la zone endgame, plus forts qu'un Ravageur Béhémoth) — dégâts **propres au mod, identiques quelle que soit la difficulté** (ils blessent même en Paisible) :
  - **Explorateur** : 200 PV, armure 20 (robustesse 10), **26 dégâts** par coup, quasi insensible au recul. Il **dégaine** (le sabre passe du fourreau à la main), prend sa **garde**, **bondit** de loin, et enchaîne trois coups avec une vraie préparation : **taille diagonale** (touche aussi les monstres autour), **balayage horizontal** (idem), **estoc en fente**. Jamais deux fois le même coup d'affilée.
  - **Mage** : 280 PV, armure 12, garde ses distances, **traits astraux** (16 dégâts qui ignorent l'armure + lenteur II + faiblesse II ; volée de 3 tous les 3 sorts), **téléportation** quand on l'approche, **soin** de l'explorateur (+50 PV).
  - Ils se régénèrent hors combat (4 PV/s). Si l'explorateur meurt, la brouette se brise ; le mage finit le combat puis disparaît.
- **Les monstres** : tout monstre hostile qui chasse les joueurs chasse aussi les explorateurs (zombies, squelettes, blazes, ghasts, slimes…) ; eux tuent les monstres qui s'en prennent à eux. Les neutres (endermen, piglins zombifiés) ne sont pas concernés.
- **Sons** : l'explorateur a une voix de guerrier et un bruit de mailles sous son manteau quand il est touché ; le mage une voix de vieil homme et sa protection d'étoiles qui tinte.
- **Commandes de test** : `/behemothmoon explorers` (ou `near`), `travellers far` (marchent aussi dans l'Overworld pour tester), `travellers next`. Œufs : *Explorateur du Croissant* (groupe complet) et *Mage du Croissant*.
- **Config** (`[travellers]`) : `enabled`, `min_days_between` (2), `max_days_between` (4), `visit_days` (1.5), `excluded_dimensions` (Overworld, stockage spatial AE2, dimension de poche d'Iron's Spells, Flying Stuff).

### v2.6.2
- **Brouette** : côté client, elle est dessinée exactement derrière les mains de l'explorateur (même position lissée, même rotation du corps) : plus de décalage ni de brouette « à côté » quand il tourne.
- **Animations** : les coups et le bond s'arrêtent vraiment à la fin (avant, leur dernière pose — la garde — restait collée sur lui après le combat, d'où la marche bizarre et les poses fausses).
- **Dimensions** : les 11 dimensions du modpack ont chacune leur texte ; les dimensions techniques sont exclues (configurable).

### v2.6.3
- **Mage redessiné** : vrai chapeau de mage (large bord, couronne en 4 étages qui se recourbe vers l'arrière, bande de laiton, boucle en croissant avec gemme violette), longs cheveux d'argent, barbe en mèches. Plus de capuche (et donc plus de trou dans la pointe).
- **Plus de taches** : les étoiles et pièces posées au hasard sur les manteaux et la robe sont remplacées par des motifs réguliers (ourlet, piqûre de laiton, bande brodée sur le devant).
- **PV inversés** : le mage a 280 PV, l'explorateur 200.
- **Ils restent ensemble** : le mage suit l'explorateur de près (à moins de 3,5 blocs), ne voyage plus seul tant que l'explorateur est là, le rejoint par magie au-delà de 14 blocs ; en combat il ne s'éloigne jamais à plus de 6 blocs de lui et se téléporte **à côté de lui**. Chacun rejoint le combat de l'autre.

### v2.6.0 — le faisceau de l'autel
- Il ne disparaît plus quand on lève la tête (il n'est plus « coupé » quand l'autel sort de l'écran).
- Bien plus impressionnant : trois faisceaux l'un dans l'autre (halo turquoise large, faisceau, cœur blanc) qui respirent, des **anneaux de lumière** qui montent en tournant et se resserrent, une **double hélice** de particules, des particules aspirées depuis la dalle, des lueurs dans la hauteur, un bourdonnement, et une **onde de choc** de lumière + tonnerre au réveil. Le faisceau de départ de l'Émissaire utilise le même rendu.

### v2.6.4
- **PV** : les explorateurs déjà présents dans un monde gardaient les PV max enregistrés avec eux (version précédente) ; au chargement, leurs PV max sont maintenant remis aux valeurs actuelles (mage 280, explorateur 200).
- **Brouette** : après un combat, l'explorateur revient se placer **entre les poignées**, dos à la brouette, et ne la reprend qu'à ce moment-là ; elle glisse alors doucement dans ses mains (plus de téléportation).
- **Mage** : vraie animation de sort — il **arme son bâton** par-dessus l'épaule, puis le **pointe à l'horizontale vers l'ennemi** (la main glisse vers le pied du bâton pour ne pas traverser le bras), l'autre main ouverte ; il se tourne face à sa cible, reste immobile pendant qu'il vise, et le trait part **de l'orbe** au moment où le bâton pointe. Pour soigner l'explorateur, il pointe le bâton vers lui.
- **Arrivée de l'Émissaire** :
  - **en grotte** : il attend que tu sortes jusqu'à midi ; ensuite il descend quand même **à la surface au-dessus de toi** et un message t'indique la direction pour remonter ;
  - **dans les airs** (élytres, vol) : il descend normalement au sol sous toi (tu le vois tomber) ;
  - **sur l'eau** (bateau, nage loin du rivage, rien que la mer autour) : l'étoile tombe dans la mer et sa roche **fait surgir une île** ronde (tuf, gravier, terre) où le cratère, le rocher de sélénite et le camp sont installés ; un message t'indique la direction.

### v2.6.5
- **L'escorte de l'Émissaire** : les deux explorateurs du Croissant qui descendent avec lui sont maintenant **les mêmes éclaireurs que les explorateurs** des autres dimensions : même modèle (manteau, capuche, sabre au fourreau sur la hanche, sac et lanterne), mêmes **200 PV**.
- **4 skins** dans le thème du Croissant, partagés par l'explorateur explorateur et l'escorte : **violet** (l'original), **bleu nuit**, **prune** (écharpe cuivre, peau plus chaude), **cendre** (manteau lilas délavé par la route, peau plus grise). Chacun est tiré au hasard ; les deux explorateurs de l'escorte n'ont jamais le même.
- **L'Émissaire** : **300 PV** (texture inchangée).
- Les PV max enregistrés par une ancienne version sont remis aux valeurs actuelles au chargement (escorte comme explorateurs).

### v2.7.0
- **Nouveau nom : les explorateurs du Croissant** (ce ne sont pas des exilés : ce sont des éclaireurs, un explorateur et un mage, envoyés par leur peuple chercher une terre où s'établir). Renommage complet, en jeu et dans le code :
  - *Explorateur du Croissant / Crescent Explorer* (`behemothmoon:crescent_traveller`), *Mage du Croissant / Crescent Mage* (`behemothmoon:crescent_mage`), *Brouette des explorateurs* (`behemothmoon:crescent_cart`) ; œufs `crescent_traveller_spawn_egg` et `crescent_mage_spawn_egg` ;
  - commande `/behemothmoon explorers [near|far|next]`, section de config `[explorers]` ;
  - ⚠ les ids ont changé : ceux qui erraient dans un monde de test disparaissent (ils reviendront à la prochaine rencontre) ; les réglages de l'ancienne section `[exiles]` sont à recopier dans `[explorers]` si tu les avais modifiés.
- **Le Super Kaelun Merchant** (ancien Marchand de la Lune) : un marchand du Peuple du Croissant, plus doué que les autres marchands de son peuple car lui seul voyage aussi facilement entre Béhémoon et notre monde. **150 PV**. Quand le Jour Heureux s'achève, il repart **comme l'Émissaire** : un faisceau s'ouvre sur lui (**violet**, la couleur du Croissant, avec ses anneaux), il reste un instant dans la lumière puis s'élève vers les étoiles. L'ancien nom par défaut « Moon Merchant » de la config est reconnu et remplacé automatiquement.
- **Le portail (l'autel sélénien)** : un vrai **réveil** en deux temps.
  - **3 secondes de charge** : des fils de lumière descendent des quatre couronnes, des particules tournent en spirale vers l'autel, un grondement monte, le faisceau naît fin et vacillant et **tout ce qui est autour est lentement attiré** vers l'autel.
  - **L'explosion de lumière** : flash, tonnerre, souffle (sans dégâts), le faisceau **jaillit plus large** puis se stabilise, une **onde de choc lumineuse** roule sur le sol jusqu'à ~14 blocs, et **toutes les créatures et objets à moins de 12 blocs sont projetés en arrière** (moins fort de loin, joueurs compris sauf en vol créatif).
  - **L'aura** : un grand halo turquoise tourne lentement sur la dalle, avec un anneau de runes qui tourne dans l'autre sens à son bord et un cœur lumineux au centre, qui respirent avec le faisceau.
  - Les Chroniques préviennent : « Recule-toi : son réveil repousse tout ce qui l'entoure. »

### v2.8.0 — Béhémoon, le squelette de la dimension
- **La dimension `behemothmoon:behemoon`** : relief façon Overworld, roche de **pierre lunaire** partout en profondeur, grottes et canyons, 4 biomes :
  - **Val sélénien** (Séléniens) : herbe vert de jade, rivières **turquoise** sur sable blanc, ciel lumineux et **un second soleil** turquoise qui suit le premier sur sa propre trajectoire (visible seulement dans ce biome) ;
  - **Mers de Régolithe** (Croissant) : mers **violettes et translucides**, îles et dunes de **régolithe** (sable violet-gris qui tombe), ciel gris-orangé ; une bande de dunes sépare toujours les Séléniens de la Légion ;
  - **Terres écarlates** (Légion) : **cendre écarlate** sur pierre noire, ciel rouge sang, brouillard sombre, **lacs de lave**, cendres qui volent ;
  - **Mer écarlate** (Légion) : mer **rouge**.
  - Pas encore de mobs, d'arbres ni de structures : c'est le squelette (étapes suivantes : biome par biome).
- **Le voyage (façon Bifrost)** : reste **immobile 3 secondes** dans le faisceau d'un autel réveillé (barre de progression) ; la lumière te soulève, de plus en plus vite (≈ 65 blocs en 3,5 s), le champ de vision s'élargit, des traînées de lumière défilent, l'écran se remplit de turquoise puis de blanc… puis tu redescends lentement (chute lente) dans le faisceau de l'autel d'arrivée, titre « ☾ Behemoon ☾ ».
- **L'autel lunaire** : construit (déjà réveillé) dans le Val sélénien la première fois que quelqu'un arrive ; il ramène chacun **à l'autel d'où il est parti** (ou au spawn si cet autel n'existe plus). Après l'arrivée, il faut sortir du faisceau avant qu'il puisse te reprendre.
- **Aucune autre route** : tout autre changement de dimension vers ou depuis Béhémoon est annulé (**Waystones**, portails, commandes…), sauf pour un opérateur en mode créatif. Mourir là-haut te ramène à ton point de réapparition.
- 3 blocs : pierre lunaire (pioche), régolithe et cendre écarlate (pelle). Haut fait « Porté par la lumière » (32 hauts faits). Chroniques : le chemin explique le voyage.
- Commande de test : `/behemothmoon behemoon` (la lumière t'emporte tout de suite, aller ou retour).

### v2.16.0 — Lore v1.8, Astre du Passage, accès en Légende
- **Astre du Passage** (`behemothmoon:selenian_heart`, ancien Cœur sélénien, même id) : texture 32×32 et modèle de la DA, noms FR/FR-CA/EN. L'Émissaire ne remet plus que les Chroniques (dialogue, bouton, remise différée). Recette **provisoire** à la table de craft (bloc d'Ignitium, bras mécanique, bloc d'or ancien / tribut des Wilden, bloc de Béhémoth, bloc d'Insanium / bloc de structure SPS, stockage d'autocraft 256k, bloc de draconium éveillé), chargée seulement si les 8 mods sont présents (`forge:mod_loaded`) et si `star_of_passage_recipe = true` (condition `behemothmoon:star_of_passage_recipe`). Les Chroniques (« Le Chemin ») montrent la grille active, lue dans les recettes du jeu.
- **Voyage en Légende** : avec Paliers, le faisceau de l'autel n'emporte vers Béhémoon que les joueurs Légende (`altar_requires_legend = true`) ; le retour n'est jamais bloqué.
- **Lore v1.8** : Chroniques corrigées (seule la Légion convoite le pouvoir, Légion venue d'un autre monde, Croissant présent avant elle, Thalven nommé, Korvath et Ysmera soldats devenus redoutables).
- Progrès caché `kharzuul_first_victory` réservé (lu par Paliers 1.5.0 pour Héros astral ; rien ne le donne encore).

### v2.15.0 — Tables et coffres des bois, charbon lunaire, JEI, plus de pluie

- **Tables de craft et coffres** (simples et doubles) pour le jade, le bois-croissant et le calciné, aux textures de leur bois (serrure de la couleur du bois). Recettes : table = 2 planches sur 2 bûches ; coffre = 4 planches et 4 bûches (la recette du jeu, avec n'importe quelles planches, donne toujours ceux en chêne).
- **Charbon lunaire** : un objet à lui (bloc de nuit violet aux petites étoiles), brûle comme le charbon et sert aux torches et feux de camp.
- **JEI** : une page d'information sur les minerais (où, à quelle hauteur, quelle pioche), les matériaux, l'héliorite et son modèle, les sets d'armure, l'épée d'héliorite, les blocs des grottes, les tables et coffres ; les tables de la lune sont des postes de craft.
- **Plus de pluie ni de neige** sur Béhémoon : seulement le jour et la nuit, une seule température.
- **Modèle de forge d'héliorite** dans le style du jeu (le modèle netherite recoloré en ardoise et or) : modèle + pièce régionale + héliorite. Premier modèle : 4 éclats de Béhémoth, 4 diamants, 1 héliorite ; copie : 7 diamants + pierre lunaire profonde.
- **Explorateurs du Croissant** : ils n'apparaissent plus sur Béhémoon (ils y sont chez eux).
- **Sous les Mers de Régolithe** : plus de lave, de l'eau à la place (la lave reste à la Légion).
- **Héliorite** un peu moins rare (1 chance sur 6 par chunk, Y −62 à −38) et commande **`/behemothmoon heliorite [rayon]`** pour trouver la plus proche (avec un lien de téléportation).

### v2.14.0 — Minerai de Béhémoth, héliorite, armures qui brillent

- **Minerai de Béhémoth** (normal et profond) dans tous les biomes de Béhémoon, commun et lumineux : il donne des **éclats de Béhémoth** (Fortune, toucher de soie). Ceux qui tombent du ciel après la lune rouge viennent de là.
- **Tous les minerais de la lune** (Béhémoth, sélénite, argent lunaire, sanguinite, héliorite) demandent **au moins une pioche en netherite** (les pioches de la lune marchent aussi).
- **Armures** : leur lumière ne s'affichait pas sous **Epic Fight** (la compatibilité ne gérait que l'armure du Béhémoth) — corrigé ; et chaque set reçoit de petites pierres brillantes (brassards, bottes, genoux).
- **Héliorite** (kit ChatGPT) : minerai profond rare (Y −60 à −40, environ un gisement de 1-2 blocs pour 10 chunks, dans tous les biomes ; le réglage du kit, 1 pour 40 chunks, n'en donnait aucun sur ~800 chunks de test), éclat, bloc (balise de beacon), **armure asymétrique en 3D** (grande épaulière champagne à droite, visière et veine d'or), **5 outils** (épée 40 de dégâts à 1,5 coup/s), stats du kit (armure 80, robustesse 52, recul 23 %/pièce). Après un coup **à pleine charge**, une bande de lumière parcourt la lame de l'épée de la garde à la pointe (6 ticks, visible par les autres joueurs). Obtention : à la **table de forge**, une pièce régionale + une héliorite + un lingot de netherite (enchantements gardés).
- Chroniques : la page « sous les terres » parle des éclats de Béhémoth et de l'héliorite.

### v2.13.0 — Armures et outils refaits, lumières des bois, grandes grottes

- **Armures refaites** sur le système du Béhémoth (un modèle « extérieur » casque/plastron/bottes et un « intérieur » jambières) : jambes **entièrement couvertes**, ceinture qui ferme l'**entrejambe**, chaque couche à sa propre épaisseur (plus aucune face qui scintille, vérifié par le générateur). Plus de reliefs (ailerons et éclats de cristal de la sélénite, épaulière lourde et croissant lumineux de l'argent lunaire, cornes, pointes et fissures en fusion de la sanguinite), lumière qui « respire » la nuit (passe émissive, aussi sous shaders). Particules du set complet : lueurs turquoise (sélénite), poussière de lune lilas (argent lunaire), braises puis flammes au combat (sanguinite), et une traînée en marchant.
- **Outils, gemme, lingots, bruts, pépites et icônes d'armure redessinés** en 32×32 (contour, biseau en 5 tons, gemmes et fils lumineux). En main : un vrai **volume 3D** (garde, pommeau et gemmes en relief) et les parties lumineuses brillent dans le noir.
- **Portes, trappes et bateaux** : leurs motifs s'allument (turquoise pour le jade, violet pour le bois-croissant, braise pour le calciné) ; portes et trappes donnent une petite lumière.
- **Grandes grottes** : cavernes bien plus vastes (bruit des grottes élargi, plus des « salles géantes ») dans les trois terres.
  - **Val** : mousse de jade avec herbes, fougères et fleurs, lianes de jade aux bourgeons lumineux, piques de cristal de jade (stalagmites et stalactites), arbres de jade lumineux ; **plus de lave** (changée en eau).
  - **Croissant** : mousse violette, violettes de lune, lianes violettes, piques de cristal violet, géodes plus fréquentes aux **pousses qui brillent en violet**.
  - **Légion** : lacs de lave, plaques de magma écarlate, géodes et grappes de **cristal écarlate**, piques rouges.
  - **Minerais deux fois plus fréquents et lumineux** (ils éclairent et leurs éclats brillent de loin), **charbon** et **débris antiques** (netherite) dans toutes les roches.
- Chroniques : la page « sous les terres » parle des grottes.

### v2.12.0 — Sous les terres : pierres, minerais, grottes, armures, bois complets et bateaux (kit DA)

- **La coupure nette du ciel sous Complementary, la vraie cause** (lue dans le code de Complementary r5.10) : avec Oculus 1.8, Complementary traite **tout morceau de ciel texturé situé du côté du soleil comme le soleil lui-même** (contournement pour d'anciennes versions d'Iris). La bande de la galaxie, les galaxies et les constellations devenaient noires ou orange de ce côté, d'où la ligne droite. Sous shaders, ces couches passent maintenant par le programme du **reflet d'enchantement** du shader pack (texture × couleur, sans soleil, sans brouillard) ; les lunes, les soleils et les étoiles filantes gardent le rendu du shader pack. Sans shaders, rien ne change.
- **Pierres** : pierre lunaire (donne de la **pierre lunaire taillée**, toucher de soie : elle-même), polie, briques, briques craquelées, sculptée ; sous Y = 0 (fondu de −8 à +8), la **pierre lunaire profonde** et sa famille (taillée, polie, briques). Four et tailleur de pierre.
- **Minerais** (chacun sur la texture de sa roche, version profonde sous Y = 0) : **sélénite** (gemme `selenite_gem`, peu profond sous le Val), **argent lunaire** (sous les îles et les fonds des Mers de Régolithe), **sanguinite** (en profondeur sous les terres de la Légion, surtout vers la lave). Fortune, toucher de soie, fonte au four et au haut fourneau, pépites, lingots, blocs (balise de beacon). L'autel garde son bloc `selenite`.
- **Outils et armures** (3 × 5 outils, 3 × 4 pièces) aux valeurs validées : épée 19 (argent lunaire, 1,70/s), 21 (sélénite, 1,65/s), 24 (sanguinite, 1,50/s) ; armure 46 / 56 / 52, robustesse 8 / 10 / 9 par pièce, recul 64 / 72 / 84 %. Armures en **3D** comme celle du Béhémoth, détails lumineux dans le noir ; set complet de sélénite : quelques lueurs turquoise ; set complet de sanguinite : des braises au combat. Les objets en sanguinite ne brûlent pas s'ils tombent dans la lave (comme la netherite).
- **Grottes** : lichen de sélénite (turquoise, sous le Val, ciseaux), géodes du Croissant avec leurs pousses (toucher de soie), veines de braise près de la lave profonde.
- **Bois complets** (jade, bois-croissant, calciné) : bûches écorcées (hache), dalles, escaliers, barrières, portillons, portes, trappes, boutons, plaques de pression, panneaux et panneaux suspendus (éditables), **bateaux** (2 places) et **bateaux avec coffre** (1 place + 27 cases), modèles 3D du kit.
- Chroniques : une page « sous les terres ».

### v2.11.3 — La coupure du ciel, la cendre écarlate, le nom des terres

- **La coupure nette dans le ciel de nuit (sous Complementary)** : reproduite sur les captures automatiques avec Complementary r5.10, à la vue exacte d'Alexandre. C'était **la fin de la bande de la galaxie** : elle s'arrêtait à 110° du zénith de minuit, sa texture s'estompant là, mais Complementary ne tient pas compte de ce fondu et la fin apparaissait comme une coupure droite après le crépuscule. La bande fait maintenant **tout le tour du ciel**, sans fin.
- **Cendre écarlate** : la nouvelle texture de la 2.11.1 était réécrite par l'ancienne au moment de générer la dimension ; elle est enfin dans le jeu.
- **Le nom des terres** : en entrant dans une terre de Béhémoon (après 2 s), son nom s'affiche dans le lettrage du mod, aux couleurs de la terre, avec une ligne : « Val sélénien — Terre des Séléniens », « Mers de Régolithe — Les mers du Peuple du Croissant », « Terres écarlates — Domaine de la Légion écarlate », « Mer écarlate — Les eaux rouges de la Légion » (anglais ou français selon la langue du jeu). Jamais pendant le film de l'arrivée : le Val s'annonce juste après.

### v2.11.2 — Les mers du Croissant, le magma, l'arrivée après le chargement

- **Mers de Régolithe : surtout une mer**, avec des îles plus ou moins grosses (il n'y avait presque que des montagnes violettes). Seules les nouvelles zones changent.
- Dans ces mers : **récifs de Cristal du Croissant** (violet) et de **Cristal lumineux**, **bancs de sable pâle**, **cheminées de pierre lunaire** coiffées d'un **Évent lunaire** qui luit et souffle des bulles, et en surface des **Nénuphars de lune** qui luisent.
- **Magma écarlate** : brûle **4 fois plus** qu'un bloc de magma (4 dégâts au lieu de 1) ; accroupi, on ne brûle pas (même règle que le magma).
- **L'arrivée** n'ouvre sur le Val qu'une fois le monde vraiment affiché : plus aucun écran par-dessus (y compris un écran « chargement des chunks » d'un autre mod), les chunks autour reçus, et 0,7 s de stabilité. Le titre, la musique et le haut fait n'arrivent plus derrière un écran noir.
- **Galaxie sous Complementary** : les galaxies lointaines sont dessinées avant la bande, et la texture de galaxie n'a plus de couleur sous ses pixels transparents (piste de la coupure nette vue à côté de la galaxie orange).

### v2.11.1 — Retours d'Alexandre : l'arrivée, le Croissant et la Légion

- **L'arrivée avec un mod d'animation de téléportation** (TwilightTeleport) : ce mod joue son effet puis change de monde quelques secondes plus tard ; la lumière croyait le voyage refusé et ne lançait ni la descente, ni le film, ni le titre, ni la musique. Elle attend maintenant jusqu'à 30 s que le voyageur arrive vraiment, puis tout se déroule normalement (ralenti de chute posé dès le départ pour ne pas tomber pendant l'attente).
- **Hautes herbes du Val** : redessinées d'un seul tenant sur deux blocs (on voyait deux petites herbes empilées avec un trou au milieu).
- **Lunes sous shaders** : ajoutées au ciel au lieu d'être posées dessus, leur face non éclairée ne fait plus de disque sombre dans la brume de nuit de Complementary.
- **Mers de Régolithe** :
  - arbres violets aux **couronnes arrondies** (elles étaient toutes coupées à plat à la même hauteur) ;
  - **Violette lunaire** : petite fleur violette qui luit (lumière 9) sur le régolithe des îles ;
  - dans les mers : **Varech du Croissant** (violet), **Corail de régolithe** (lilas), **Anémone étoilée** (luit, 11) sur les fonds.
- **Terres écarlates** (et Mer écarlate) :
  - **Cendre écarlate** redessinée : cendre douce au style du jeu, sans rayures ni pointillés, sans raccord visible ;
  - **Magma écarlate** : roche encore en fusion sous la cendre, en petites plaques (lumière 12, brûle comme le magma) ;
  - **Fleur de braise** : fleur qui luit (10) sur la cendre ; de quoi voir les terres de la Légion la nuit.

### v2.11.0 — Le ciel de Béhémoon, version finale (kit DA), l'eau du Val et les lucioles
- **Ciel reconstruit avec le kit du directeur artistique** (`tools/art_kit`, textures dans `textures/environment/behemoon/`) :
  - **l'air** est un vrai dôme continu autour du joueur (18 anneaux plus serrés près de l'horizon × 48 tranches), coloré sommet par sommet à partir des **dégradés jour et nuit des 4 terres** (lus dans `gradients/*.png` et `sky/palettes.json` à chaque rechargement des ressources) : plus de disque, d'anneau, de bande ni de couture, de l'horizon au zénith ;
  - **aube et crépuscule** dans le dôme lui-même (lueur chaude vers les soleils), **lumière des soleils** autour d'eux le jour, pluie et orage grisent le ciel, éclairs ;
  - **la brume prend la couleur de l'horizon** dans la direction du regard : le relief se fond dans le ciel ;
  - **les 4 terres** (Val, Mers de Régolithe, Terres écarlates, **Mer écarlate** désormais distincte) se mélangent en douceur : 9 points mesurés autour du joueur, puis lissés sur quelques secondes (pas de saut en volant vite ou en se téléportant) ;
  - textures du kit : soleil, nébuleuse, Overworld, 3 atlas de lunes (8 phases, ordre natif, demi-texel de marge entre les cases) ; la **bande galactique** suit un arc de 220° qui se lève et se couche, bords fondus, plus intense sur les Mers de Régolithe, réchauffée chez la Légion ;
  - **lunes** : leur face éclairée regarde les soleils ; visibles seulement la nuit ; leur partie éclairée cache les étoiles ;
  - **soleils** : couleurs du kit par terre, le principal domine, ils s'effacent en se couchant ; sans shader, une **lueur douce de l'air** autour de chacun (dégradé qui s'éteint avant le bord du carré : pas d'anneau) ;
  - **étoiles** : 1 500, tailles et éclats variés, scintillement lent en 6 groupes ; constellations aux traits fins ; étoiles filantes et novas aux mêmes fréquences, plus douces ;
  - **performances** : tout ce qui est fixe (étoiles, galaxie, nébuleuse, constellations) est construit **une seule fois** sur la carte graphique ; seul le dôme (ses couleurs changent) et quelques carrés sont refaits à chaque image ;
  - **shaders (Oculus / Complementary)** : détectés par l'API d'Iris (vérifié avec Oculus 1.8.0 + Complementary Reimagined r5.9.3). Le shader peint lui-même l'air, avec les couleurs de ciel et de brume de chaque biome (alignées sur la palette) : le mod garde son dôme simple (en version texturée, Complementary le rendait en facettes). Un voile sur tout le ciel et une lueur d'horizon par-dessus ont été essayés puis retirés : Complementary dessinait le premier comme une **grande calotte sombre opaque** et le bord haut de la seconde comme un **cercle net** à 40° (vu sur les captures) ; sans eux, son ciel prend déjà les couleurs de chaque terre. Il laisse au shader ses étoiles, sa lueur et son bloom, et adoucit soleils et galaxie. Couleurs de ciel et de brume des biomes alignées sur la palette ;
  - **plus d'anneau ni de contour dur** : le shader de texture du jeu jette tout ce qui est en dessous de 10 % d'opacité, ce qui découpait un bord net dans les lueurs douces (l'anneau autour des soleils, le contour de la galaxie). Sans shader, le ciel utilise maintenant sa propre copie de ce shader qui garde ces pixels faibles (`shaders/core/sky_soft`) : lueurs et bords de la galaxie vraiment fondus ;
  - **nuages** : plus hauts que dans l'Overworld (240 au lieu de 192 : ils frôlaient la cime des grands arbres) ; ils s'effacent doucement à la tombée de la nuit (leurs blocs sombres découpaient des carrés dans les étoiles et la galaxie), reviennent à l'aube ; sous la pluie ils restent. Sous Complementary, ce sont les nuages du shader (réglables dans ses options).
- **Captures automatiques en jeu** : un outil de test (inactif en jeu normal, `-Dbehemothmoon.skyshots=true`) et le workflow GitHub « Sky screenshots » lancent le vrai jeu sur un écran virtuel, **sans shader puis avec Oculus + Complementary**, et photographient les 4 terres à l'aube, le jour, au crépuscule et la nuit, les 8 phases de chaque lune, l'Overworld, le titre et une vue sous l'eau.
- **L'eau du Val** : herbe aquatique sélénienne et corail d'opale (sans lumière), **frondes lumineuses** et **perles de lune** (elles éclairent l'eau) au fond des rivières.
- **Lucioles** (des lumières, pas des créatures) : la nuit, à ciel ouvert, au-dessus du Val ; elles clignotent doucement. Corrigé après les captures : elles cherchaient le sol avec une carte de hauteur que le jeu ne garde pas côté client, et **aucune ne naissait** ; elles cherchent maintenant le sol elles-mêmes (herbe, fleurs, ou eau des rivières), et sont plus grosses et plus lumineuses. **Bocal en verre** (1 planche au-dessus de 5 verres en U → 2 bocaux) : posé comme une lanterne, ou utilisé dans les airs parmi les lucioles pour en attraper → **bocal à lucioles** (lumière 14, lucioles qui volent dedans ; accroupi main vide pour les relâcher).
- **L'autel d'arrivée au cœur du Val** : il se dressait au bord du Val le plus proche du centre de la lune, collé aux Mers de Régolithe (leurs arbres violets en vue et leur ciel mêlé à celui du Val). Il est maintenant bâti là où le Val s'étend à au moins 160 blocs tout autour, **dans une clairière** (aucun grand arbre à moins de 12 blocs), et la lumière te dépose **tourné vers la vue la plus dégagée** sur le Val. Dans un monde où l'autel existe déjà au bord du Val, un nouveau est bâti au cœur du Val une seule fois ; l'ancien reste éveillé et ramène toujours chez soi.
- **L'arrivée sur Béhémoon, comme un court film** :
  - la lumière te dépose désormais **de 60 blocs de haut** (au-dessus des grands arbres de jade), en **une dizaine de secondes**, le regard un peu baissé vers le Val et son horizon ;
  - le blanc de la lumière **tient tant que le monde charge** (plus rien de raté derrière l'écran de chargement), puis **s'ouvre lentement sur le Val vu du ciel**, quelques dernières traînées de lumière ralentissent ;
  - **la musique du Val** monte (le Val a maintenant sa musique : celle de la cerisaie du jeu de base), puis **« Behemoon »** apparaît dans le lettrage du mod avec son accord de carillons, pendant la descente ;
  - **bandes de cinéma** en haut et en bas, et ni barre d'objets, ni cœurs, ni viseur, ni main pendant toute la descente (le chat, les sous-titres et F3 restent) ;
  - posé sur l'autel : des **lucioles s'élèvent** autour de toi et l'écran revient ;
  - les étincelles de la descente ne naissent plus devant tes yeux (elles masquaient le Val en grands carrés blancs) : seuls les autres joueurs les voient ;
  - la descente ne compte que le temps où tu descends vraiment : un jeu lent à charger la lune ne la coupe plus en plein ciel (vu sur les captures : le voyageur était lâché à 36 blocs de haut) ;
  - le retour vers l'Overworld garde l'ancienne lumière.
- **Rien ne s'ouvre par-dessus l'arrivée** : sur Béhémoon, le mod n'ouvre pas le menu de Paliers que celui-ci affiche de lui-même en entrant dans une nouvelle dimension (« nouvelle dimension ») ou en changeant de dimension avec un palier prêt (« prêt »). Rien n'est modifié dans Paliers : le menu s'ouvre toujours avec sa touche ou sa commande, et la lune compte toujours comme dimension visitée.
- **Plus de Behemoth Moon ni de Happy Day sur Béhémoon** : leurs messages, effets et brume ne concernent que les joueurs restés en bas ; l'icône de chute lente de la descente est masquée.
- **Traveler's Titles** n'affiche plus « ??? » en arrivant (son titre de dimension est laissé vide : c'est le titre du mod qui s'affiche) ; le nom du biome reste affiché.

### v2.10.0 — Le ciel retravaillé, les grands arbres du Val
- **Aucune autre route, dans les deux sens** :
  - si un mod fait changer de dimension sans passer par le jeu (une Waystone depuis Béhémoon, par exemple), le joueur est **renvoyé aussitôt** là où il était ;
  - mourir n'est pas un voyage, réapparaître ailleurs reste normal ;
  - **tout portail allumé sur Béhémoon s'éteint aussitôt**, quel que soit le mod qui l'allume.
- **Titre d'arrivée** : « Behemoon » dans le lettrage du mod (police Cinzel Decorative, licence OFL) avec deux croissants, qui apparaît, reste et s'efface, avec le sous-titre en dessous. Fini les « ??? ».
- **Ciel** :
  - **soleils** : disques nets avec une couronne douce, plus petits, halo léger. Sous shaders, ils sont adoucis et sans halo (le shader fait déjà briller) ;
  - **lunes et monde d'origine seulement la nuit** (plus de croissant en plein jour) ;
  - nouvelles textures : le monde a des océans, des déserts, de la glace aux pôles, des nuages, l'air bleu sur le bord éclairé et un reflet du soleil sur la mer ; les lunes ont des cratères plus doux, des mers sombres, et la face cachée qui masque les étoiles (les fissures de Vesh luisent même dans l'ombre) ;
  - **plus de carrés noirs** : les disques sombres séparés ont disparu ;
  - la bande de la galaxie s'estompe sur ses bords au lieu d'être coupée net ;
  - **lueur de l'air au-dessus de l'horizon, teintée par la terre**, de jour (léger) comme de nuit (fort) : turquoise (Val), violette (Régolithe), rouge (Légion). Elle se voit **aussi sous shaders** ;
  - sous shaders, le champ d'étoiles du mod laisse place à celui du shader ; les constellations, la galaxie, les lunes et le monde restent.
- **Grands arbres de jade** (dessinés par le mod, plus des copies d'arbres de la jungle) : 35 à 55 blocs, tronc de 6 à 8 blocs qui penche et s'affine, racines arquées, 5 à 8 grandes branches portant chacune un nuage de feuilles, une couronne, des rideaux de feuilles qui pendent et des **fleurs de jade qui luisent la nuit**.
- **Plus de fleurs dans le Val** : lys lunaire, clochette de jade, dentelle-étoile, tulipe d'aube, rose de sélénite (luit), orchidée de nuit, plus des **hautes herbes séléniennes** et la **lanterne-de-lune** (haute fleur lumineuse).
- Chroniques : les pages du ciel et des terres sont mises à jour.

### v2.9.1 — L'autel à toute heure
- L'autel sélénien s'éveille **de jour comme de nuit, quelle que soit la lune** (toujours à ciel ouvert). Config `[emissary] altar_any_time` (`false` = la nuit seulement, comme avant).
- Arrivée plus sûre : le terrain choisi pour l'autel lunaire n'est jamais sous un arbre, et la colonne au-dessus de l'autel est dégagée (feuilles, troncs, plantes) à chaque arrivée, pour que la lumière te pose sur l'autel et pas sur une branche. Si tu te poses sur autre chose, l'arrivée est quand même validée.
- Le voyage est noté dans le log (`[Behemoon] ... rides the light`, `landed`, ou pourquoi il a été refusé). Si un autre mod refuse le changement de dimension, un message le dit.

### v2.9.0 — Béhémoon prend forme : ciel, relief, blocs
- **Corrections du voyage** :
  - l'autel d'arrivée est toujours **en surface**, sur un terrain plat du Val sélénien (le terrain est généré avant d'être mesuré) ; un autel laissé sous terre par la v2.8.0 est reconstruit ailleurs automatiquement ;
  - la lumière te **pose en douceur sur l'autel**, centrée dans le faisceau ;
  - le titre et le haut fait arrivent **une fois posé** : plus de sons coupés par l'écran de chargement.
- **Plus aucune autre route**, même pour un opérateur en créatif : portails, Waystones et commandes sont annulés vers et depuis Béhémoon, et **aucun portail ne peut s'allumer** là-haut. Seuls la lumière des autels et `/behemothmoon behemoon` y mènent.
- **Le ciel**, entièrement redessiné :
  - **deux soleils dont la couleur change selon la terre** : blanc-or + turquoise (Séléniens), ambre + violet (Croissant), gros soleil rouge + braise (Légion), avec couronne et halo ;
  - **ton monde suspendu dans le ciel**, toujours au même endroit, pâle le jour et brillant la nuit ;
  - **3 lunes** avec leurs trajectoires et leurs phases : **Kaelun** (gris-violet), **Ilun** (turquoise), **Vesh** (rouge) ;
  - **1 500 étoiles qui scintillent**, dont quelques étoiles variables, la **bande de la galaxie** (nuages turquoise, violets et rouges, poussières), deux galaxies lointaines, **4 constellations** reliées par des traits fins (la **Grande Ourse**, la **Brouette**, la **Lanterne**, la **Faux**), des **étoiles filantes** (une pluie toutes les 7 nuits) et de temps en temps une **nova** ;
  - la nuit est la même partout mais **teintée** : turquoise (Val), violette (Mers de Régolithe), rouge (Légion), avec un fondu entre les terres ;
  - les aurores et crépuscules prennent la teinte de la terre ;
  - tout est fait de textures lumineuses (additives) : les shaders comme Complementary les gardent et les font briller.
- **Le relief de chaque terre** (même bruit que les biomes, donc tout concorde) :
  - **Val sélénien** : longues prairies, petites collines, rivières et rivages de **sable pâle** (blanc) ;
  - **Mers de Régolithe** : surtout de la mer, des îles petites et grandes qui montent en **petites montagnes** (falaises et sommets de pierre lunaire nue) ;
  - **Terres écarlates** : **grandes montagnes**, mer rouge, lacs de lave cerclés de roche calcinée.
- **Uniquement des blocs nouveaux** (21) : bloc d'herbe sélénienne, terre sélénienne, sable pâle, roche calcinée, socle lunaire (incassable), herbe sélénienne, fougère de jade, fleur-de-lune (luit), pétale-étoile, touffe violette, arbuste de braise (luit) ; bois de **jade** et de **bois-croissant** (bûche, feuilles, planches, pousse) ; bûche et planches **calcinées**.
- **Arbres** : petits arbres de jade et **arbres de jade immenses** (≈ 35 à 45 blocs), quelques arbres violets du Croissant sur les îles, **arbres morts calcinés** chez la Légion. Herbes et fleurs denses dans le Val.
- Bûche → 4 planches ; sable pâle → verre. Les planches comptent comme des planches (bâtons, établi…).
- Chroniques : le chapitre Béhémoon a 2 pages de plus (le ciel, les terres).
- ⚠ Le terrain de Béhémoon a changé : pour le voir, **supprime le dossier `dimensions/behemothmoon/behemoon` du monde** (ou prends un nouveau monde), sinon les anciens chunks restent tels quels.
- Pas encore de volcans : prévus en v2.10.0.

## 🗺 Feuille de route (idées notées pour plus tard)
- **La dimension Béhémoon** (endgame) : trois biomes aux transitions propres — Séléniens (plaines, forêts, rivières turquoise, deux soleils, Jardin de Jade et Temple du Grand Gardien, villages avec métiers, écuries, ateliers de magie, fermes, forges, mine), Peuple du Croissant (Mers de Régolithe violettes et transparentes, ciel gris/orange, arbres violets, camps sur îles, bateaux, marchés ; marchand, explorateur, assassin, mage ; l'ancien chef devenu monstre des grottes), Légion Écarlate (terre morne, ciel rouge, lacs de lave, dragons, arbres rouge sang, camps de guerre, navires sur une mer rouge, prisons de Séléniens, donjon de Korvath et Ysmera, château du Chef des Légions). Eau turquoise / violette / rouge. Cela veut dire : **nouveaux blocs, bois, arbres et pousses, minerais, mobs passifs et hostiles, nouvelles mécaniques**.
- **Khar'Zuul, le Cœur Noir** : île flottante, accessible après le Chef des Légions et ses deux bras (livre + carte).
- **Explorateurs du Croissant** : ✅ faits en v2.6.0 (à enrichir : textes propres à chacune des 11 dimensions du modpack).
- Lueur de l'armure sous Epic Fight (connu, non bloquant).
