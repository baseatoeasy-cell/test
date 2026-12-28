# v2.43.0 - the links with the pack's other mods, first lot (liens/, tools/v243/liens.py): the words of each mod are its own
_I = "item.behemothmoon."
for _k, _fr, _en in (("lunar_silver", "d'argent lunaire", "Lunar Silver"), ("sanguinite", "de sanguinite", "Sanguinite")):
    NAMES.update({
        _I + "crushed_raw_" + _k: (("Argent lunaire brut concassé" if _k == "lunar_silver" else "Sanguinite brute concassée"), "Crushed Raw " + _en),
        _I + "dust_" + _k: ("Poussière " + _fr, _en + " Dust"),
        _I + "dirty_dust_" + _k: ("Poussière " + _fr + " sale", "Dirty " + _en + " Dust"),
        _I + "clump_" + _k: ("Amas " + _fr, _en + " Clump"),
        _I + "shard_" + _k: ("Fragment " + _fr, _en + " Shard"),
    })
NAMES.update({
    _I + "plaque_inachevee": ("Plaque inachevée", "Unfinished Plate"),
    _I + "behemoon_prediction": ("Prédiction généralisée de Béhémoon", "Generalized Behemoon Prediction"),
    "crop.behemothmoon.lunar_silver": ("Argent lunaire", "Lunar Silver"),
    "crop.behemothmoon.sanguinite": ("Sanguinite", "Sanguinite"),
    "crop.behemothmoon.selenite": ("Sélénite", "Selenite"),
    "crop.behemothmoon.heliorite": ("Héliorite", "Heliorite"),
    "crop.behemothmoon.drake_de_vesh": ("Drake de Vesh", "Drake of Vesh"),
    "crop.behemothmoon.lava_golem": ("Lava Golem", "Lava Golem"),
    "crop.behemothmoon.valcorne": ("Valcorne", "Valcorne"),
    "mobSoulType.behemothmoon.drake_de_vesh": ("Drake de Vesh", "Drake of Vesh"),
    "mobSoulType.behemothmoon.lava_golem": ("Lava Golem", "Lava Golem"),
    "mobSoulType.behemothmoon.valcorne": ("Valcorne", "Valcorne"),
    "entity.productivebees.jade_du_val_bee": ("Abeille de jade du Val", "Vale Jade Bee"),
    "entity.productivebees.lunar_silver_bee": ("Abeille d'argent lunaire", "Lunar Silver Bee"),
    "entity.productivebees.sanguinite_bee": ("Abeille de sanguinite", "Sanguinite Bee"),
    "entity.productivebees.heliorite_bee": ("Abeille d'héliorite", "Heliorite Bee"),
    "item.apotheosis.gem.behemothmoon:val": ("Gemme du Val", "Gem of the Vale"),
    "item.apotheosis.gem.behemothmoon:croissant": ("Gemme du Croissant", "Gem of the Crescent"),
    "item.apotheosis.gem.behemothmoon:legion": ("Gemme de la Légion", "Gem of the Legion"),
    "item.apotheosis.gem.behemothmoon:vesh": ("Gemme de Vesh", "Gem of Vesh"),
    "behemothmoon.trivia.tracker": ("Il ne te poursuit pas.\nIl t'attend là où tu vas.", "It does not chase you.\nIt waits where you are going."),
    "behemothmoon.trivia.legionnaire": ("Tombe, se relève, serre\nles rangs. La machine compte\nles pas, jamais les noms.", "Falls, rises, closes ranks.\nThe machine counts the steps,\nnever the names."),
    "behemothmoon.trivia.drake_de_vesh": ("Le modèle surchauffe quand\nil déploie ses ailes.\nC'est normal. Enfin, presque.", "The model overheats when\nit spreads its wings.\nThis is normal. Almost."),
    "behemothmoon.trivia.lava_golem": ("Du basalte, un cœur, et\nbeaucoup de rancune contre\nl'eau.", "Basalt, a heart, and\na long grudge against\nwater."),
})
_J = "jei.behemothmoon.liens."
NAMES.update({
    _J + "create": (
        "Create : les roues de concassage donnent de la matière concassée, 1,75 par minerai et 2,25 par minerai profond (ramasse-les avec Toucher de soie).\nLave-la ensuite avec un ventilateur derrière de l'eau : 9 pépites, et parfois une sélénite ou de la redstone en plus. Ou passe-la simplement au four.\nLa sélénite sort directement des roues, au même taux.",
        "Create: crushing wheels give crushed ore, 1.75 per ore and 2.25 per deep ore (gather them with Silk Touch).\nThen wash it with a fan behind water: 9 nuggets, and now and then a selenite gem or some redstone. Or simply smelt it.\nSelenite comes straight out of the wheels, at the same rate."),
    _J + "plaques": (
        "Create : une chaîne d'assemblage fabrique les plaques de trempe I, II et III, avec les mêmes matériaux que la presse de trempe et un peu de lave.\nDépôts ou tapis, déployeurs, bec verseur (lave) et presses, dans l'ordre que montre la recette (R sur la plaque). La plaque IV reste à la presse de trempe.",
        "Create: an assembly line makes tempering plates I, II and III, from the same materials as the temper press and a little lava.\nDepots or belts, deployers, a spout (lava) and presses, in the order the recipe shows (R on the plate). Plate IV still belongs to the temper press."),
    _J + "mekanism": (
        "Mekanism, à partir d'un minerai ramassé avec Toucher de soie :\n×2 dans la chambre d'enrichissement (poussière) ;\n×3 dans la chambre de purification avec de l'oxygène (amas) ;\n×4 dans la chambre d'injection chimique avec du chlorure d'hydrogène (fragments).\nPuis la chaîne habituelle : fragment, amas, poussière sale, poussière, four. La sélénite s'arrête à ×2.",
        "Mekanism, from an ore gathered with Silk Touch:\nx2 in the enrichment chamber (dust);\nx3 in the purification chamber with oxygen (clumps);\nx4 in the chemical injection chamber with hydrogen chloride (shards).\nThen the usual chain: shard, clump, dirty dust, dust, furnace. Selenite stops at x2."),
    _J + "antimatiere": (
        "Mekanism : aucune machine ne multiplie l'héliorite, sauf une.\nMets le minerai (Toucher de soie) dans la chambre d'injection chimique avec de l'antimatière : 2 héliorites au lieu d'une. L'antimatière sort d'un réacteur SPS.",
        "Mekanism: no machine multiplies heliorite, save one.\nPut the ore (Silk Touch) in the chemical injection chamber with antimatter: 2 heliorites instead of one. Antimatter comes from an SPS."),
    _J + "graines": (
        "Mystical Agriculture : l'argent lunaire, la sanguinite et la sélénite se cultivent.\nGraine : autel d'infusion, avec 4 matériaux et 4 essences de Supremium autour d'une base de graine de prospérité.\nRécolte : 8 essences en cercle rendent 2 lingots ou 2 gemmes.",
        "Mystical Agriculture: lunar silver, sanguinite and selenite can be grown.\nSeed: infusion altar, with 4 of the material and 4 supremium essences around a prosperity seed base.\nHarvest: 8 essences in a ring give back 2 ingots or 2 gems."),
    _J + "graines_heliorite": (
        "Mystical Agriculture et Agradditions : la graine d'héliorite.\nElle demande 4 essences d'Insanium, 2 blocs d'héliorite, un cristal de crête de Vesh (Drake de Vesh) et un cœur de Lava Golem.\nElle ne pousse que si un bloc d'héliorite est posé sous sa terre labourée, et quatre fois moins vite que les autres. 9 essences rendent 1 héliorite.",
        "Mystical Agriculture and Agradditions: the heliorite seed.\nIt asks for 4 insanium essences, 2 heliorite blocks, a Vesh crest crystal (Drake of Vesh) and a Lava Golem heart.\nIt only grows with a heliorite block under its farmland, and four times slower than the others. 9 essences give back 1 heliorite."),
    _J + "graines_creatures": (
        "Mystical Agriculture : trois créatures de Béhémoon se cultivent.\nTue-les avec une dague en Soulium, une jarre à âme vide dans l'inventaire : 4 Drakes de Vesh, 5 Lava Golems ou 8 Valcornes la remplissent (l'amélioration de la dague en demande moins).\nLa jarre pleine fait la graine à l'autel d'infusion. L'essence rend des écailles de Vesh, du basalte, des crins ou du cuir de Valcorne. Jamais ce qui vient d'un boss.",
        "Mystical Agriculture: three creatures of Behemoon can be grown.\nKill them with a soulium dagger, an empty soul jar in your inventory: 4 Drakes of Vesh, 5 Lava Golems or 8 Valcornes fill it.\nThe full jar makes the seed at the infusion altar. The essence gives Vesh scales, basalt, Valcorne mane or hide. Never what comes from a boss."),
    _J + "abeilles": (
        "Productive Bees : quatre abeilles de Béhémoon. Elles ne butinent que les fleurs du Val : clochette de jade, rose de sélénite, fougère de jade et feuilles de jade en fleurs.\nJade : pose un nid de pierre dans le Val et clique dessus avec du pollen de jade ; une abeille en sort au bout d'un jour, plus vite si tu recliques. Si c'est une autre abeille, clique sur elle avec du pollen de jade.\nPour les reproduire, donne 4 pépites de son métal à chacune, une par une.\nArgent lunaire : clique sur une abeille de jade avec un bloc d'argent lunaire.\nSanguinite : clique sur une abeille de jade avec un bloc de sanguinite.\nHéliorite : l'enfant d'une abeille d'argent lunaire et d'une abeille de sanguinite. Son rayon rend rarement (2 %) une héliorite.\nLes rayons passent à la centrifugeuse.",
        "Productive Bees: four bees of Behemoon. They only forage on the Vale's flowers: jade bell, selenite rose, jade fern and blossoming jade leaves.\nJade: set a stone nest down in the Vale and click it with jade pollen; a bee comes out after a day, sooner if you click again. If it is another bee, click it with jade pollen.\nTo breed them, feed each 4 nuggets of its metal, one at a time.\nLunar silver: click a jade bee with a block of lunar silver.\nSanguinite: click a jade bee with a block of sanguinite.\nHeliorite: the child of a lunar silver bee and a sanguinite bee. Its comb seldom (2%) gives a heliorite.\nCombs go to the centrifuge."),
    _J + "modeles": (
        "Hostile Neural Networks : quatre créatures de Béhémoon ont leur modèle de données, le Tracker du Béhémoth, le Légionnaire de ligne, le Drake de Vesh et le Lava Golem.\nClique sur la créature avec un cadre de modèle vide, puis fais-lui apprendre en la combattant. Aucun boss n'a de modèle.\n4 prédictions de Béhémoon et un objet ordinaire donnent de la pierre lunaire, du charbon lunaire, de l'argent lunaire brut ou de la sélénite.",
        "Hostile Neural Networks: four creatures of Behemoon have a data model, the Behemoth Tracker, the Line Legionnaire, the Drake of Vesh and the Lava Golem.\nClick the creature with an empty model framework, then teach it by fighting. No boss has a model.\n4 Behemoon predictions and an ordinary item give lunar stone, lunar coal, raw lunar silver or selenite."),
    _J + "pots": (
        "Botany Pots : l'orge d'Ilun, le seigle des embruns et le prunellier du Croissant poussent en pot, dans toute terre ou terre labourée.\nLe jade veut la terre du Val : terre, herbe ou terre labourée sélénienne. Dans un pot, la terre labourée sélénienne fait pousser 15 % plus vite.",
        "Botany Pots: Ilun barley, spray rye and the Crescent blackthorn grow in a pot, in any dirt or farmland.\nJade wants the Vale's soil: Selenian soil, grass or farmland. In a pot, Selenian farmland grows things 15% faster."),
    _J + "reseau": (
        "AE Infinity Booster : une deuxième façon de faire la carte de dimension, à côté de sa recette normale qui ne change pas.\n1 carte infinie, 4 gemmes de sélénite et 4 lingots d'argent lunaire : ni étoile du Nether, ni trois autres cartes infinies.\nDans un point d'accès sans fil d'Applied Energistics 2, elle ouvre ta base depuis n'importe quel monde, Béhémoon compris.",
        "AE Infinity Booster: a second way to make the dimension card, beside its usual recipe, which does not change.\n1 infinity card, 4 selenite gems and 4 lunar silver ingots: no nether star, no three other infinity cards.\nIn an Applied Energistics 2 wireless access point, it opens your base from any world, Behemoon included."),
    _J + "chaos": (
        "Draconic Evolution : ses recettes ne changent pas.\nEn plus, un Fragment du monde perdu de Khar'Zuul, passé à la fusion avec 4 lingots de draconium éveillé, 2 héliorites et 2 blocs de sanguinite, devient 2 éclats du chaos. Le Gardien du Chaos n'est plus le seul à en donner.",
        "Draconic Evolution: its recipes do not change.\nBesides, one of Khar'Zuul's Lost World Fragments, fused with 4 awakened draconium ingots, 2 heliorites and 2 sanguinite blocks, becomes 2 chaos shards. The Chaos Guardian is no longer the only one to give them."),
    _J + "gemmes": (
        "Apotheosis : quatre gemmes ne se trouvent que sur Béhémoon.\nVal (vie, soin, minage) : en minant les minerais du Val, sans Toucher de soie (1,5 %).\nCroissant (froid, arc, vitesse) : sur les bêtes qui t'attaquent dans les îles de Régolithe (4,5 %).\nLégion (percée, critique, armure) : sur les soldats et les bêtes des Terres écarlates (4,5 %).\nVesh (feu, coup fatal) : sur le Drake de Vesh (20 %), toujours épique ou mieux.\nPose-les dans un équipement à châsses, à la table de forge.",
        "Apotheosis: four gems are only found on Behemoon.\nVale (life, healing, mining): from the ores of the Vale, without Silk Touch (1.5%).\nCrescent (cold, bow, speed): on the beasts that attack you in the Regolith isles (4.5%).\nLegion (pierce, critical, armour): on the soldiers and beasts of the Scarlet Lands (4.5%).\nVesh (fire, last blow): on the Drake of Vesh (20%), always epic or better.\nSet them in socketed gear at the smithing table."),
})
