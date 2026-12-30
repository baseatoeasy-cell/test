"""v2.45.0 (Alexandre, 28/12: "Faut pas que t'oublies les succes pour tous les objets") - an advancement for everything the last three
packages brought (a tab of its own, "Behemoon and the other mods"), and for the older objects that still had none, each in its own tab.
What belongs to an absent mod is left out by its condition. python3 tools/v245/succes.py ; the words come through tools/v240/textes_245.py"""
import json, os, glob
HERE = os.path.dirname(os.path.abspath(__file__)); RES = os.path.join(HERE, '..', '..', 'src', 'main', 'resources'); D = RES + '/data/behemothmoon/advancements'; B = 'behemothmoon:'
ADV = []
MODELES = os.path.join(RES, 'assets/behemothmoon/models/item')


def obj(i, nbt=None): return {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [i if ':' in i else B + i], **({'nbt': nbt} if nbt else {})}]}}
def fait(e): return {'trigger': 'behemothmoon:event', 'conditions': {'event': e}}
def les(*l): return {i.split(':')[-1]: obj(i) for i in l}


def add(id, parent, icon, frame, crit, tous, frt, frd, ent, end, mods='', bg=None, xp=0, nbt=None): ADV.append((id, parent, icon, frame, crit, tous, frt, frd, ent, end, mods, bg, xp, nbt))


# ------------------------------------------------------------------ the tab of the other mods
add('autres_mods', None, 'prisme_des_mondes', 'task', {'a': {'trigger': 'minecraft:changed_dimension', 'conditions': {'to': 'behemothmoon:behemoon'}}}, False,
    'Béhémoon et les autres mods', 'Ce que Béhémoon permet de fabriquer avec les machines, la magie et les boss des autres mods.', 'Behemoon and the Other Mods', "What Behemoon lets you make with other mods' machines, magic and bosses.", bg='behemothmoon:textures/block/heliorite_block.png')
P = 'autres_mods'
# Create
add('minerai_concasse', P, 'crushed_raw_lunar_silver', 'task', les('crushed_raw_lunar_silver', 'crushed_raw_sanguinite'), True, 'Sous les roues', "Concasser de l'argent lunaire et de la sanguinite avec Create.", 'Under the Wheels', 'Crush lunar silver and sanguinite with Create.', 'create')
add('feuille_heliorite', 'minerai_concasse', 'feuille_heliorite', 'goal', les('feuille_heliorite'), True, 'Pliée trois fois', "Obtenir une feuille d'héliorite sur une chaîne d'assemblage de Create.", 'Folded Three Times', 'Get a heliorite sheet from a Create assembly line.', 'create')
# Mekanism
add('poussiere', P, 'dust_lunar_silver', 'task', les('dust_lunar_silver', 'dust_sanguinite'), True, 'Un minerai, deux lingots', "Obtenir de la poussière d'argent lunaire et de sanguinite avec Mekanism.", 'One Ore, Two Ingots', 'Get lunar silver dust and sanguinite dust with Mekanism.', 'mekanism')
add('amas', 'poussiere', 'clump_lunar_silver', 'task', les('clump_lunar_silver', 'clump_sanguinite', 'dirty_dust_lunar_silver', 'dirty_dust_sanguinite'), True, 'Un minerai, trois lingots', "Obtenir les amas et les poussières sales des deux métaux avec Mekanism.", 'One Ore, Three Ingots', 'Get the clumps and dirty dusts of both metals with Mekanism.', 'mekanism')
add('fragment', 'amas', 'shard_lunar_silver', 'goal', les('shard_lunar_silver', 'shard_sanguinite'), True, 'Un minerai, quatre lingots', "Obtenir un fragment d'argent lunaire et de sanguinite avec Mekanism.", 'One Ore, Four Ingots', 'Get a lunar silver shard and a sanguinite shard with Mekanism.', 'mekanism')
add('heliorite_chargee', 'poussiere', 'heliorite_chargee', 'goal', les('heliorite_chargee'), True, "Nourrie d'antimatière", "Obtenir une héliorite chargée au nucléosynthétiseur à antimatière.", 'Fed on Antimatter', 'Get a charged heliorite from the antiprotonic nucleosynthesizer.', 'mekanism')
# Applied Energistics 2, AE Infinity Booster
add('circuit_lunaire', P, 'circuit_lunaire', 'task', les('circuit_lunaire'), True, 'Gravé dans la sélénite', "Graver un circuit lunaire avec Applied Energistics 2.", 'Engraved in Selenite', 'Print a lunar circuit with Applied Energistics 2.', 'ae2')
add('processeur_lunaire', 'circuit_lunaire', 'processeur_lunaire', 'goal', les('processeur_lunaire'), True, 'Un réseau sous la lune', "Assembler un processeur lunaire.", 'A Network under the Moon', 'Assemble a lunar processor.', 'ae2')
add('carte_dimension', 'circuit_lunaire', 'aeinfinitybooster:dimension_card', 'goal', {'a': {'trigger': 'minecraft:recipe_crafted', 'conditions': {'recipe_id': 'behemothmoon:liens/aeinfinitybooster/dimension_card'}}}, True,
    "Le réseau te suit jusqu'ici", "Fabriquer une carte de dimension avec de la sélénite et de l'argent lunaire.", 'The Network Follows You Here', 'Craft a dimension card from selenite and lunar silver.', 'ae2 aeinfinitybooster')
# Ars Nouveau
add('ame_de_sanguinite', P, 'ame_de_sanguinite', 'goal', les('ame_de_sanguinite'), True, 'Le métal respire', "Obtenir une âme de sanguinite à l'appareil d'enchantement d'Ars Nouveau.", 'The Metal Breathes', "Get a sanguinite soul from Ars Nouveau's enchanting apparatus.", 'ars_nouveau')
# Mystical Agriculture
MA = 'mysticalagriculture:'
for c, frt, frd, ent, end in (('lunar_silver', "Un champ d'argent", "Obtenir des graines d'argent lunaire.", 'A Field of Silver', 'Get lunar silver seeds.'), ('sanguinite', 'Rouge en toute saison', 'Obtenir des graines de sanguinite.', 'Red in Every Season', 'Get sanguinite seeds.'),
        ('selenite', 'La lune en pot', 'Obtenir des graines de sélénite.', 'The Moon in a Pot', 'Get selenite seeds.'), ('drake_de_vesh', 'Des écailles au potager', 'Obtenir des graines de Drake de Vesh.', 'Scales in the Garden', 'Get Drake of Vesh seeds.'),
        ('lava_golem', 'Récolter du basalte', 'Obtenir des graines de Lava Golem.', 'Harvesting Basalt', 'Get Lava Golem seeds.'), ('valcorne', 'Sans déranger le troupeau', 'Obtenir des graines de Valcorne.', 'Without Troubling the Herd', 'Get Valcorne seeds.')):
    add('graine_' + c, P if c in ('lunar_silver', 'drake_de_vesh') else 'graine_drake_de_vesh' if c in ('lava_golem', 'valcorne') else 'graine_lunar_silver', MA + c + '_seeds', 'task', les(MA + c + '_seeds'), True, frt, frd, ent, end, 'mysticalagriculture')
add('graine_heliorite', 'graine_lunar_silver', MA + 'heliorite_seeds', 'goal', les(MA + 'heliorite_seeds'), True, 'Semer un soleil', "Obtenir des graines d'héliorite.", 'Sowing a Sun', 'Get heliorite seeds.', 'mysticalagriculture mysticalagradditions')
add('toutes_essences', 'graine_heliorite', MA + 'heliorite_essence', 'challenge', les(*(MA + c + '_essence' for c in ('lunar_silver', 'sanguinite', 'selenite', 'heliorite', 'drake_de_vesh', 'lava_golem', 'valcorne'))), True,
    'Sept récoltes', "Récolter l'essence des sept cultures de Béhémoon.", 'Seven Harvests', 'Harvest the essence of all seven crops of Behemoon.', 'mysticalagriculture mysticalagradditions', xp=300)
# Productive Bees
def rayon(b): return obj('productivebees:configurable_honeycomb', '{EntityTag:{type:"behemothmoon:%s"}}' % b)
for b, par, frame, frt, frd, ent, end in (('jade_du_val', P, 'task', 'Le miel du Val', "Récolter un rayon d'abeille de jade du Val.", 'Honey of the Vale', 'Harvest a comb from a Vale jade bee.'), ('lunar_silver', 'rayon_jade_du_val', 'task', 'Des ailes argentées', "Récolter un rayon d'abeille d'argent lunaire.", 'Silver Wings', 'Harvest a comb from a lunar silver bee.'),
        ('sanguinite', 'rayon_jade_du_val', 'task', 'Un miel couleur de sang', "Récolter un rayon d'abeille de sanguinite.", 'Honey the Colour of Blood', 'Harvest a comb from a sanguinite bee.'), ('heliorite', 'rayon_lunar_silver', 'goal', 'Fille de deux métaux', "Récolter un rayon d'abeille d'héliorite.", 'Daughter of Two Metals', 'Harvest a comb from a heliorite bee.')):
    add('rayon_' + b, par, 'productivebees:configurable_honeycomb', frame, {'a': rayon(b)}, True, frt, frd, ent, end, 'productivebees', nbt='{EntityTag:{type:"behemothmoon:%s"}}' % b)
# Hostile Neural Networks
MOD = ('tracker', 'legionnaire', 'drake_de_vesh', 'lava_golem'); mod = lambda m: obj('hostilenetworks:data_model', '{data_model:{id:"behemothmoon:%s"}}' % m)
add('modele', P, 'hostilenetworks:data_model', 'task', {m: mod(m) for m in MOD}, False, "Apprendre à la machine", "Obtenir le modèle de données d'une créature de Béhémoon.", 'Teaching the Machine', 'Get the data model of a creature of Behemoon.', 'hostilenetworks', nbt='{data_model:{id:"behemothmoon:tracker"}}')
add('tous_modeles', 'modele', 'hostilenetworks:data_model', 'goal', {m: mod(m) for m in MOD}, True, 'Quatre souvenirs de combat', 'Obtenir les modèles du Tracker du Béhémoth, du Légionnaire de ligne, du Drake de Vesh et du Lava Golem.', 'Four Fights on File', 'Get the models of the Behemoth Tracker, the Line Legionnaire, the Drake of Vesh and the Lava Golem.', 'hostilenetworks', nbt='{data_model:{id:"behemothmoon:drake_de_vesh"}}')
add('prediction', 'modele', 'behemoon_prediction', 'task', les('behemoon_prediction'), True, 'Prédire Béhémoon', 'Obtenir une prédiction de Béhémoon dans une chambre de simulation.', 'Predicting Behemoon', 'Get a Behemoon prediction from a simulation chamber.', 'hostilenetworks')
# Apotheosis
gem = lambda g: obj('apotheosis:gem', '{gem:"behemothmoon:%s"}' % g)
for g, frt, frd, ent, end in (('val', 'La paix se mine aussi', "Trouver une gemme du Val dans un minerai du Val sélénien.", 'Peace Can Be Mined', 'Find a gem of the Vale in an ore of the Selenian Vale.'), ('croissant', 'Prise sur le rivage', "Trouver une gemme du Croissant en combattant près des mers du Croissant.", 'Taken on the Shore', 'Find a gem of the Crescent by fighting near the seas of the Crescent.'),
        ('legion', 'Butin de guerre', "Trouver une gemme de la Légion sur un ennemi des terres écarlates.", 'Spoils of War', 'Find a gem of the Legion on an enemy of the scarlet lands.'), ('vesh', 'Sous les écailles', "Trouver une gemme de Vesh sur un Drake de Vesh.", 'Beneath the Scales', 'Find a gem of Vesh on a Drake of Vesh.')):
    add('gemme_' + g, P if g == 'val' else 'gemme_val', 'apotheosis:gem', 'goal' if g == 'vesh' else 'task', {'a': gem(g)}, True, frt, frd, ent, end, 'apotheosis', nbt='{gem:"behemothmoon:%s",affix_data:{rarity:"apotheosis:mythic"}}' % g)
# the alloy, the prism
add('alliage_des_arts', P, 'alliage_des_arts', 'challenge', les('alliage_des_arts'), True, 'Cinq mods, un lingot', "Obtenir l'alliage des cinq arts.", 'Five Mods, One Ingot', 'Get the alloy of the five arts.', xp=300)
add('prisme_des_mondes', 'alliage_des_arts', 'prisme_des_mondes', 'challenge', les('prisme_des_mondes'), True, 'Toutes les couleurs', 'Fabriquer le prisme des mondes.', 'Every Colour', 'Craft the prism of the worlds.', xp=300)
# the grafts
GR = (('thalven', 'La griffe rend deux fois', 'de Thalven', "The Claw Strikes Twice", "Thalven's graft"), ('korvath', 'Le poids du Verdict', 'de Korvath', 'The Weight of the Verdict', "Korvath's graft"), ('ysmera', 'Un soleil sur la lame', "d'Ysmera", 'A Sun on the Blade', "Ysmera's graft"),
      ('legion', "L'ordre passe par le fer", 'du Chef des Légions', 'The Order Runs through the Iron', 'the graft of the Lord of the Legions'), ('khar_zuul', 'Une part de nuit', 'de Khar\'Zuul', 'A Share of Night', "Khar'Zuul's graft"))
for k, frt, frd, ent, end in GR: add('greffon_' + k, P, 'greffon_' + k, 'goal', les('greffon_' + k), True, frt, f'Fabriquer le greffon {frd}.', ent, f'Craft {end}.')
add('tous_greffons', 'greffon_khar_zuul', 'greffon_khar_zuul', 'challenge', les(*('greffon_' + g[0] for g in GR)), True, 'Cinq pouvoirs en réserve', 'Fabriquer les cinq greffons.', 'Five Powers in Store', 'Craft all five grafts.', xp=500)
# v2.46.0: the crest of the five, the bosses' spells
add('blason_des_cinq', 'alliage_des_arts', 'blason_des_cinq', 'challenge', les('blason_des_cinq'), True, 'Cinq ennemis, un blason', 'Fabriquer le blason des cinq.', 'Five Enemies, One Crest', 'Craft the crest of the five.', xp=500)
add('blason_change', 'blason_des_cinq', 'thalven_chestplate', 'goal', {'a': fait('blason_change')}, True, "Changer de peau", "Changer ta tenue de boss avec le blason des cinq.", 'A Change of Skin', 'Change your boss suit with the crest of the five.')
add('cinq_tenues', 'blason_change', 'khar_zuul_chestplate', 'challenge', {'a': fait('cinq_tenues')}, True, 'Tour à tour', 'Porter les cinq tenues grâce au blason.', 'Each in Turn', 'Wear all five suits by means of the crest.', xp=500)
SORTS = (('thalven', 'thalven_geode', 'La lune répond', 'la Lune de Thalven', 'The Moon Answers', "Thalven's Moon"), ('korvath', 'korvath_ingot', 'Sentence écrite', 'le Verdict de Korvath', 'A Written Sentence', "Korvath's Verdict"),
         ('ysmera', 'ysmera_sun', 'Dans son grimoire', "le Rayon d'Ysmera", 'From Her Grimoire', "Ysmera's Ray"), ('legion', 'legion_scale', 'Trois ordres', 'les Croissants du Commandant', 'Three Orders', "Commander's Crescents"),
         ('khar_zuul', 'khar_zuul_meteor', 'Midi noir', 'le Soleil noir', 'Black Noon', 'Black Sun'))
SID = {'thalven': 'thalven_moon', 'korvath': 'korvath_verdict', 'ysmera': 'ysmera_ray', 'legion': 'legion_crescents', 'khar_zuul': 'khar_zuul_black_sun'}
add('sort_de_boss', P, 'irons_spellbooks:scroll', 'goal', {'a': fait('sort_de_boss')}, True, 'Mot pour mot', "Lancer le sort d'un boss avec Iron's Spells.", 'Word for Word', "Cast a boss's spell with Iron's Spells.", 'irons_spellbooks')
for k, ic, frt, frd, ent, end in SORTS: add('sort_' + k, 'sort_de_boss', ic, 'task', {'a': {'trigger': 'minecraft:recipe_crafted', 'conditions': {'recipe_id': 'behemothmoon:sorts/' + SID[k]}}}, True, frt, f'Écrire {frd} sur un parchemin.', ent, f'Write {end} on a scroll.', 'irons_spellbooks')
add('cinq_sorts', 'sort_de_boss', 'irons_spellbooks:legendary_ink', 'challenge', {'a': fait('cinq_sorts')}, True, 'La voix des cinq', 'Lancer le sort de chacun des cinq boss.', 'The Voice of the Five', 'Cast the spell of each of the five bosses.', 'irons_spellbooks', xp=500)
# the shard of memory
add('eclat_de_memoire', P, 'eclat_de_memoire', 'task', les('eclat_de_memoire'), True, 'De quoi se souvenir', 'Fabriquer un éclat de mémoire.', 'Something to Remember With', 'Craft a shard of memory.')
# the hearth of Vesh
add('foyer_de_vesh', P, 'foyer_de_vesh', 'goal', les('foyer_de_vesh'), True, 'Une braise dans la pierre', 'Fabriquer un foyer de Vesh.', 'An Ember in the Stone', 'Craft a Vesh hearth.')
add('foyer_allume', 'foyer_de_vesh', 'braise_de_vesh', 'goal', {'a': fait('foyer')}, True, 'Vesh fait tourner les machines', 'Allumer un foyer de Vesh.', 'Vesh Runs the Machines', 'Light a Vesh hearth.', xp=100)
# the rifts
add('faille', P, 'eclat_de_faille', 'goal', {'a': fait('faille')}, True, "Refermer la déchirure", 'Survivre aux trois vagues d\'une faille et la refermer.', 'Closing the Tear', 'Survive the three waves of a rift and close it.', xp=200)
add('eclat_de_faille', 'faille', 'eclat_de_faille', 'task', les('eclat_de_faille'), True, 'Un morceau de ciel cassé', 'Ramasser un éclat de faille.', 'A Piece of Broken Sky', 'Pick up a rift shard.')
add('cle_des_mondes', 'eclat_de_faille', 'cle_des_mondes', 'goal', les('cle_des_mondes'), True, 'Choisir la porte', 'Fabriquer une clé des mondes.', 'Choosing the Door', 'Craft a key of worlds.')
add('faille_trois', 'faille', 'cle_des_mondes', 'goal', {'a': fait('faille_trois')}, True, 'Trois mondes en visite', 'Refermer des failles de trois mondes différents.', 'Three Worlds Came Calling', 'Close rifts from three different worlds.', xp=400)
add('faille_cinq', 'faille_trois', 'cle_des_mondes', 'challenge', {'a': fait('faille_cinq')}, True, 'Carrefour des mondes', 'Refermer des failles de cinq mondes différents.', 'Crossroads of Worlds', 'Close rifts from five different worlds.', xp=1000)

# ------------------------------------------------------------------ the older objects that had none
# what the bosses leave
for id, par, it, frt, frd, ent, end in (('butin_korvath', 'korvath', 'korvath_ingot', 'Sentence rendue', 'Obtenir un lingot du Verdict sur Korvath.', 'Sentence Passed', 'Get a verdict ingot from Korvath.'), ('butin_thalven', 'thalven', 'thalven_geode', 'Ce que gardait le croissant', 'Obtenir une géode du Croissant sur Thalven.', 'What the Crescent Kept', 'Get a crescent geode from Thalven.'),
        ('butin_ysmera', 'ysmera', 'ysmera_sun', 'Le soleil change de mains', "Obtenir un soleil captif sur Ysmera.", 'The Sun Changes Hands', 'Get a captive sun from Ysmera.'), ('butin_legion', 'chef_des_legions', 'legion_scale', 'Plus personne pour commander', 'Obtenir une écaille de commandement sur le Chef des Légions.', 'No One Left to Command', 'Get a command scale from the Lord of the Legions.'),
        ('butin_khar_zuul', 'kharzuul_first_victory', 'khar_zuul_meteor', "Tout ce qu'il reste d'un monde", "Obtenir un fragment du monde perdu sur Khar'Zuul.", 'All That Is Left of a World', "Get a lost world fragment from Khar'Zuul.")):
    add(id, par, it, 'goal', les(it), True, frt, frd, ent, end)
add('statue_khar_zuul', 'kharzuul_first_victory', 'statue_de_khar_zuul', 'goal', les('statue_de_khar_zuul'), True, "Vaincu, mais debout", "Recevoir la statue de Khar'Zuul.", 'Beaten, but Standing', 'Receive the statue of Khar\'Zuul.')
add('boussole_du_fils', 'chef_des_legions', 'boussole_du_fils', 'task', les('boussole_du_fils'), True, 'Elle montre le trône', "Recevoir la boussole du Fils.", 'It Points to the Throne', "Receive the Son's compass.")
add('ecaille_de_vesh', 'drake_de_vesh', 'ecaille_de_vesh', 'task', les('ecaille_de_vesh'), True, 'Encore tiède', 'Ramasser une écaille de Vesh.', 'Still Warm', 'Pick up a Vesh scale.')
add('cristal_de_crete', 'drake_de_vesh', 'syrkha_crystal', 'goal', les('syrkha_crystal'), True, 'La crête du drake', 'Obtenir un cristal de crête de Vesh.', "The Drake's Crest", 'Get a Vesh crest crystal.')
add('reliques_varkhun', 'varkhun', 'varkhun_fang', 'goal', les('varkhun_fang', 'varkhun_scale'), True, 'Un croc et une écaille', 'Obtenir le croc et une écaille de Varkhûn.', 'A Fang and a Scale', "Get Varkhûn's fang and one of its scales.")
add('astre_du_passage', 'selenian_altar', 'selenian_heart', 'goal', les('selenian_heart'), True, 'De quoi passer', "Fabriquer un astre du Passage.", 'Enough to Cross', 'Craft a star of passage.')
add('tous_sceaux', 'seal_used', 'seal_blue_moon', 'challenge', les('seal_blue_moon', 'seal_harvest_moon', 'seal_super_moon', 'seal_super_blood_moon', 'seal_super_blue_moon', 'seal_super_harvest_moon', 'seal_blood_moon' if os.path.exists(MODELES + '/seal_blood_moon.json') else 'seal_behemoth_moon'), True,
    'Le ciel sur commande', 'Fabriquer le sceau de chaque lune.', 'The Sky to Order', 'Craft the seal of every moon.', xp=300)
add('sismographe_portatif', 'sismographe', 'sismographe_portatif', 'task', les('sismographe_portatif'), True, 'La terre dans la poche', 'Fabriquer un sismographe portatif.', 'The Earth in Your Pocket', 'Craft a portable seismograph.')
add('scorie', 'fumoir', 'scorie_vitrifiee', 'task', les('scorie_vitrifiee'), True, 'Rien ne se perd', 'Obtenir une scorie vitrifiée dans un bac à scories.', 'Nothing Goes to Waste', 'Get vitrified slag from a slag tray.')
add('sel_ecarlate', 'fumoir', 'sel_ecarlate', 'task', les('sel_ecarlate'), True, 'Le goût de la mer', 'Récolter du sel écarlate dans une saline de basalte.', 'A Taste of the Sea', 'Gather scarlet salt from a basalt salt pan.')
# the creatures
add('coeur_de_golem', 'vaincu_lava_golem', 'coeur_de_lava_golem', 'goal', les('coeur_de_lava_golem', 'fragment_de_basalte'), True, 'Il bat encore', 'Obtenir le cœur et un fragment de basalte de Lava Golem.', 'It Still Beats', "Get a Lava Golem's heart and a basalt fragment.")
add('envol_de_jade', 'vaincu_dragon_de_jade', 'plastron_envol_jade', 'goal', les('plastron_envol_jade'), True, 'Des ailes sur le dos', "Fabriquer un plastron d'Envol de jade.", 'Wings on Your Back', 'Craft a jade flight chestplate.')
add('sifflet_de_rappel', 'loup', 'sifflet_de_rappel', 'task', les('sifflet_de_rappel'), True, 'Au pied', 'Fabriquer un sifflet de rappel.', 'Here, Boy', 'Craft a recall whistle.')
add('harnais_du_croissant', 'loup', 'harnais_du_croissant', 'task', les('harnais_du_croissant'), True, 'Équipé pour la route', 'Fabriquer un harnais du Croissant.', 'Geared for the Road', 'Craft a crescent harness.')
add('mangeoire_croissant', 'loup', 'mangeoire_croissant', 'task', les('mangeoire_croissant'), True, 'À table, tout le monde', 'Fabriquer une mangeoire du Croissant.', 'Dinner for Everyone', 'Craft a crescent feeder.')
add('cor_patre', 'naissance_valcorne', 'cor_patre', 'task', les('cor_patre'), True, 'La voix du troupeau', 'Fabriquer un cor du pâtre.', 'Voice of the Herd', "Craft a herder's horn.")
add('rien_du_valcorne', 'naissance_valcorne', 'ramure_valcorne', 'goal', les('ramure_valcorne', 'peau_valcorne', 'criniere_valcorne'), True, 'Tout est bon dans le Valcorne', 'Obtenir un bois, une peau et un brin de crinière de Valcorne.', 'Nothing Wasted on a Valcorne', 'Get a Valcorne antler, hide and mane strand.')
MUES = ('eclat_de_mue', 'membrane_de_fendecume', 'membrane_de_voile', 'voile_nacre', 'paillette_voute', 'plaquette_resonance', 'membrane_mue_plieur')
add('mue', 'faune', 'eclat_de_mue', 'task', les(*MUES), False, "Ce qu'elles laissent derrière elles", "Ramasser ce qu'une créature paisible a laissé en muant ou en travaillant.", 'What They Leave Behind', 'Pick up something a peaceful creature shed or left at its work.')
add('toutes_mues', 'mue', 'voile_nacre', 'challenge', les(*MUES), True, 'Patience de naturaliste', "Ramasser ce que laissent les sept créatures paisibles.", "A Naturalist's Patience", 'Pick up what all seven peaceful creatures leave.', xp=300)
add('tendon_abyssal', 'vaincu_kraken_des_profondeurs', 'tendon_abyssal', 'task', les('tendon_abyssal'), True, 'Solide comme un câble', 'Obtenir un tendon abyssal du Kraken des profondeurs.', 'Strong as a Cable', 'Get an abyssal tendon from the kraken of the deep.')
# the Vale, the seas
add('miroir_aelthir', 'voyage', 'miroir_aelthir', 'goal', les('miroir_aelthir'), True, "De l'autre côté du verre", "Fabriquer un miroir d'Aelthir.", 'Beyond the Glass', "Craft an Aelthir's mirror.")
add('grappin_de_plongee', 'eaux_des_mers', 'grappin_de_plongee', 'task', les('grappin_de_plongee'), True, "Se hisser sous l'eau", 'Fabriquer un grappin de plongée.', 'Pulling Yourself Along', 'Craft a diving grapple.')
add('balise_de_plongee', 'eaux_des_mers', 'balise_de_plongee', 'task', les('balise_de_plongee'), True, 'Une lampe pour remonter', 'Fabriquer une balise de plongée.', 'A Light to Surface By', 'Craft a diving beacon.')
add('balise_echo', 'terre_du_val', 'balise_echo', 'task', les('balise_echo', 'clochette_jade'), True, 'Elle répond toujours', "Fabriquer une clochette de jade et une balise d'écho.", 'It Always Answers', 'Craft a jade bell and an echo beacon.')
add('poudre_ramure', 'terre_du_val', 'poudre_ramure', 'task', les('poudre_ramure'), True, 'De bon engrais', 'Obtenir de la poudre de ramure.', 'Good Fertiliser', 'Get antler powder.')
add('appat_seche', 'premiere_prise', 'appat_seche', 'task', les('appat_seche'), True, 'Ça va mordre', 'Préparer un appât séché.', "They'll Bite", 'Make dried bait.')
add('kit_de_radoub', 'bateau_crescent', 'kit_de_radoub', 'task', les('kit_de_radoub'), True, 'Une coque à toute épreuve', 'Obtenir un kit de radoub.', 'A Hull That Holds', 'Get a hull kit.')
add('lune_en_perles', 'terre_du_val', 'moon_pearls', 'task', les('moon_pearls', 'pollen_jade'), True, 'Petits trésors du Val', 'Ramasser des perles de lune et du pollen de jade.', 'Small Treasures of the Vale', 'Pick up moon pearls and jade pollen.')
# the people, their maps, their stones
add('cartes', 'peuple_du_val', 'carte_cotiere', 'task', les('carte_cotiere', 'carte_des_courants', 'carte_des_fonds', 'carte_des_ruines', 'carte_des_escales'), False, 'Ne plus se perdre', "Obtenir une carte d'un Cartographe du Croissant.", 'Lost No More', 'Get a chart from a Crescent Cartographer.')
add('toutes_cartes', 'cartes', 'carte_des_escales', 'challenge', les('carte_cotiere', 'carte_des_courants', 'carte_des_fonds', 'carte_des_ruines', 'carte_des_escales'), True, 'Le tour de Béhémoon', "Obtenir les cinq cartes du Cartographe.", 'All of Behemoon, Drawn', "Get all five of the Cartographer's charts.", xp=300)
add('statue_de_fenwillow', 'peuple_du_val', 'statue_de_fenwillow', 'task', les('statue_de_fenwillow'), True, 'La voyageuse de jade', 'Fabriquer la statue de Fenwillow.', 'The Jade Wanderer', 'Craft the statue of Fenwillow.')
# ------------------------------------------------------------------ v2.48.0: the arsenal
add('arme_des_peuples', P, 'peuples_lame', 'goal', les('peuples_lame', 'peuples_arc', 'peuples_marteau'), False, 'Trois peuples, une arme', "Fabriquer l'arme des trois peuples.", 'Three Peoples, One Weapon', 'Craft the Weapon of the Three Peoples.')
add('trois_formes', 'arme_des_peuples', 'peuples_marteau', 'task', {'a': fait('trois_formes')}, True, 'La paix par les trois bouts', "Prendre en main les trois formes de l'arme des trois peuples.", 'All Three Ends of Peace', 'Take all three shapes of the Weapon of the Three Peoples in hand.')
add('lame_des_dragons', P, 'lame_des_dragons', 'goal', les('lame_des_dragons'), True, 'Trois sangs mêlés', 'Fabriquer la lame des dragons.', 'Three Bloods Mingled', 'Craft the Blade of the Dragons.', 'iceandfire')
add('tueur_de_dragons', 'lame_des_dragons', 'varkhun_fang', 'challenge', {'a': fait('tueur_de_dragons')}, True, 'Leur propre sang', 'Achever un dragon avec la lame des dragons.', 'Their Own Blood', 'Finish a dragon with the Blade of the Dragons.', 'iceandfire', xp=200)
add('katana_khar_zuul', P, 'katana_khar_zuul', 'goal', les('katana_khar_zuul'), True, 'Le soleil au fourreau', "Forger le katana de Khar'Zuul.", 'The Sun in Its Sheath', "Forge Khar'Zuul's Katana.", 'lunardynasty')
add('cinq_soleils', 'katana_khar_zuul', 'khar_zuul_meteor', 'challenge', {'a': fait('cinq_soleils')}, True, 'Cinq éclipses', 'Tuer cinq ennemis à la suite avec le katana, sans laisser son soleil noir s\'éteindre.', 'Five Eclipses', 'Kill five foes in a row with the katana before its Black Sun goes out.', 'lunardynasty', xp=200)
add('alliages_cataclysme', P, 'ignitium_ecarlate', 'task', les('ignitium_ecarlate', 'cursium_lunaire'), False, 'Le feu sous la lune', "Fabriquer de l'ignitium écarlate ou du cursium lunaire.", 'Fire Beneath the Moon', 'Craft Scarlet Ignitium or Lunar Cursium.', 'cataclysm')
add('arme_plaquee', 'alliages_cataclysme', 'cursium_lunaire', 'goal', {'a': fait('arme_plaquee')}, True, 'Cataclysme amélioré', "Plaquer une arme de Cataclysm à l'enclume en héliorite.", 'A Better Cataclysm', 'Plate a Cataclysm weapon at the Heliorite Anvil.', 'cataclysm')
add('sceau_eternel', P, 'sceau_eternel', 'goal', les('sceau_eternel'), True, "La cire ne fond pas", 'Fabriquer un sceau éternel.', 'Wax That Does Not Melt', 'Craft an Eternal Seal.', 'forbidden_arcanus')
add('piece_eternelle', 'sceau_eternel', 'enclume_heliorite', 'challenge', {'a': fait('piece_eternelle')}, True, 'À jamais', 'Sceller une pièce de Béhémoon : elle ne casse plus et te suit après la mort.', 'Forever', 'Seal a piece of Behemoon gear: it no longer breaks, and follows you past death.', 'forbidden_arcanus', xp=300)
for r, frt, frd, ent, end, fr2, en2 in (('val', 'Un cœur de jade', 'Fabriquer la relique du Val.', 'A Heart of Jade', 'Craft the Relic of the Vale.', 'Le Val veille', 'The Vale Watches'), ('croissant', 'La lune en poche', 'Fabriquer la relique du Croissant.', 'The Moon in a Pocket', 'Craft the Relic of the Crescent.', 'Jamais deux fois au même endroit', 'Never Twice in One Place'),
        ('legion', "L'œil de la Légion", 'Fabriquer la relique de la Légion.', 'Eye of the Legion', 'Craft the Relic of the Legion.', 'Nourrie de batailles', 'Fed on Battles')):
    add('relique_' + r, P if r == 'val' else 'relique_val', 'relique_' + r, 'task', les('relique_' + r), True, frt, frd, ent, end, 'artifacts')
    add('relique_' + r + '_max', 'relique_' + r, 'relique_' + r, 'challenge', {'a': fait('relique_' + r + '_max')}, True, fr2, 'Mener cette relique au niveau 10 en combattant sur Béhémoon.', en2, 'Bring this relic to level 10 by fighting on Behemoon.', 'artifacts', xp=300)
add('anneau_coeur_noir', P, 'anneau_coeur_noir', 'goal', les('anneau_coeur_noir'), True, 'Il bat encore', "Fabriquer l'anneau du Cœur noir.", 'It Still Beats', 'Craft the Ring of the Black Heart.', 'enigmaticlegacy')
add('anneau_porte', 'anneau_coeur_noir', 'braise_de_vesh', 'challenge', {'a': fait('anneau_porte')}, True, 'Marché conclu', "Passer l'anneau du Cœur noir à son doigt.", 'A Deal Is a Deal', 'Put the Ring of the Black Heart on.', 'enigmaticlegacy', xp=100)
add('marteau_dore', P, 'marteau_dore', 'goal', les('marteau_dore'), True, "L'or de la vieille cité", "Fabriquer le marteau d'or ancien.", 'Gold of the Old City', 'Craft the Ancient Golden Hammer.', 'goldenwarden')
add('cinq_par_cinq', 'marteau_dore', 'goldenwarden:ancient_golden_pickaxe', 'task', {'a': fait('cinq_par_cinq')}, True, 'Vingt-cinq à la fois', "Casser 25 blocs d'un seul coup avec le marteau d'or ancien.", 'Twenty-Five at a Time', 'Break 25 blocks in one blow with the Ancient Golden Hammer.', 'goldenwarden')
add('trois_plats', P, 'plat_val', 'task', les('plat_val', 'plat_croissant', 'plat_legion'), True, 'Le tour des cuisines', "Cuisiner un plat de chaque peuple dans la marmite de Farmer's Delight.", 'A Tour of the Kitchens', "Cook a dish of each people in Farmer's Delight's pot.", 'farmersdelight')
add('festin', 'trois_plats', 'festin_des_trois_peuples', 'goal', {'a': fait('festin')}, True, 'Tous à la même table', 'Manger une part du festin des trois peuples.', 'All at One Table', 'Eat a helping of the Feast of the Three Peoples.', 'farmersdelight')
add('festin_partage', 'festin', 'festin_des_trois_peuples', 'challenge', {'a': fait('festin_partage')}, True, 'Plus on est de fous', 'Partager un festin à trois joueurs ou plus.', 'The More the Merrier', 'Share a feast between three players or more.', 'farmersdelight', xp=200)
add('tete_selenienne', P, 'tete_selenienne', 'task', les('tete_selenienne'), True, 'Une tête bien faite', "Fabriquer la tête de l'automate sélénien.", 'A Good Head', "Craft the Selenite Automaton's head.", 'behemoon_robotics')
add('automate', 'tete_selenienne', 'tete_selenienne', 'goal', {'a': fait('automate')}, True, 'Il ouvre les yeux', 'Assembler un automate sélénien.', 'It Opens Its Eyes', 'Assemble a Selenite Automaton.', 'behemoon_robotics')
add('golem_repare', 'automate', 'selenite_gem', 'task', {'a': fait('golem_repare')}, True, 'Comme neuf', 'Laisser votre automate remettre un golem ou un automate à neuf.', 'Good as New', 'Let your automaton make a golem or an automaton good as new.', 'behemoon_robotics')
# ------------------------------------------------------------------ v2.49.0: the last twelve bonds
add('nickel_noir', P, 'black_nickel_ingot', 'goal', les('black_nickel_ingot'), True, 'Tout en bas', 'Obtenir un lingot de nickel noir.', 'All the Way Down', 'Get a Black Nickel Ingot.')
add('verre_d_etoile', P, 'verre_d_etoile', 'task', les('verre_d_etoile'), True, 'Fais un vœu', "Ramasser du verre d'étoile sur Béhémoon.", 'Make a Wish', 'Pick up Star Glass on Behemoon.')
add('bruleur_de_vesh', 'nickel_noir', 'bruleur_de_vesh', 'goal', les('bruleur_de_vesh'), True, 'Plus chaud que le bleu', 'Fabriquer un brûleur de Vesh.', 'Hotter Than Blue', 'Craft a Vesh Burner.', 'create')
add('bruleur_allume', 'bruleur_de_vesh', 'bruleur_de_vesh', 'task', {'a': fait('bruleur_allume')}, True, 'Une heure devant soi', 'Nourrir un brûleur de Vesh.', 'An Hour to Spare', 'Feed a Vesh Burner.', 'create')
add('module_lunaire', 'nickel_noir', 'module_lunaire', 'goal', les('module_lunaire'), True, 'Homologué pour la lune', 'Fabriquer le module lunaire de la MekaSuit.', 'Moon Rated', "Craft the MekaSuit's Lunar Module.", 'mekanism')
add('module_lunaire_porte', 'module_lunaire', 'varkhun_scale', 'challenge', {'a': fait('module_lunaire_porte')}, True, 'Même pas chaud', "Arrêter le feu d'un dragon ou le Magma écarlate avec le module lunaire.", 'Not Even Warm', "Stop a dragon's fire or Scarlet Magma with the Lunar Module.", 'mekanism')
add('cellule_heliorite', 'nickel_noir', 'cellule_heliorite', 'goal', les('cellule_heliorite', 'cellule_heliorite_fluide'), False, 'Rangé pour la vie', 'Fabriquer une cellule en héliorite.', 'Storage for Life', 'Craft a heliorite cell.', 'ae2')
add('composant_heliorite', 'nickel_noir', 'composant_heliorite', 'task', les('composant_heliorite'), True, 'Un demi-milliard de tiroirs', 'Fabriquer un composant de stockage en héliorite.', 'Half a Billion Drawers', 'Craft a Heliorite Storage Component.', 'ae2')
add('disque_heliorite', 'nickel_noir', 'disque_heliorite', 'goal', les('disque_heliorite', 'disque_heliorite_fluide'), False, 'Le grand disque', 'Fabriquer un disque en héliorite.', 'The Big Disk', 'Craft a heliorite disk.', 'refinedstorage')
add('glyphes_de_behemoon', 'verre_d_etoile', 'glyph_maree_lunaire', 'goal', les('glyph_sceau_de_sang', 'glyph_lumiere_de_jade', 'glyph_maree_lunaire'), True, 'Trois peuples, trois mots', 'Obtenir les trois glyphes de Béhémoon.', 'Three Peoples, Three Words', 'Get the three glyphs of Behemoon.', 'ars_nouveau')
add('glyphe_de_behemoon', 'verre_d_etoile', 'glyph_sceau_de_sang', 'task', {'a': fait('glyphe_de_behemoon')}, True, 'Prononcé juste', 'Lancer un sort avec un glyphe de Béhémoon.', 'Well Said', 'Cast a spell with a glyph of Behemoon.', 'ars_nouveau')
add('serment_legionnaire', 'verre_d_etoile', 'serment_legionnaire', 'task', les('serment_legionnaire'), True, 'À signer ici', 'Obtenir un serment du légionnaire.', 'Sign Here', "Get a Legionnaire's Oath.", 'occultism')
add('serment', 'serment_legionnaire', 'legion_sword', 'challenge', {'a': fait('serment')}, True, 'Changer de camp', 'Prendre un légionnaire à votre service.', 'Switching Sides', 'Take a legionnaire into your service.', 'occultism')
add('sifflet_picore_lune', 'verre_d_etoile', 'sifflet_picore_lune', 'task', les('sifflet_picore_lune'), True, 'Trois petites notes', 'Obtenir le sifflet du picore-lune.', 'Three Little Notes', 'Get the Moonpecker Whistle.', 'occultism')
add('picore_familier', 'sifflet_picore_lune', 'sifflet_picore_lune', 'goal', {'a': fait('picore_familier')}, True, "Un ami sur l'épaule", 'Appeler votre picore-lune.', 'A Friend on Your Shoulder', 'Call your Moonpecker.', 'occultism')
add('focus_ecarlate', 'verre_d_etoile', 'focus_ecarlate', 'goal', les('focus_ecarlate'), True, 'Elle ne lâche jamais ses hommes', 'Fabriquer le focus écarlate.', 'It Never Lets Its Men Go', 'Craft the Scarlet Focus.', 'goety')
add('releve', 'focus_ecarlate', 'legion_helmet', 'challenge', {'a': fait('releve')}, True, 'Debout, soldat', 'Relever un soldat de la Légion que vous avez tué.', 'On Your Feet, Soldier', 'Raise a soldier of the Legion you have killed.', 'goety')
add('sang_ysmera', P, 'sang_ysmera', 'goal', les('sang_ysmera'), True, 'Jamais à sec', "Tirer le sang d'Ysmera.", 'Never Dry', "Draw Ysmera's Blood.", 'evilcraft')
add('soif_ysmera', 'sang_ysmera', 'soif_ysmera', 'goal', les('soif_ysmera'), True, 'Elle a soif', "Forger la Soif d'Ysmera.", 'It Is Thirsty', "Forge Ysmera's Thirst.", 'evilcraft')
add('soif_etanchee', 'soif_ysmera', 'soif_ysmera', 'challenge', {'a': fait('soif_etanchee')}, True, 'Tournée générale', "Toucher trois ennemis d'un coup avec le sang de la Soif d'Ysmera.", 'Drinks for Everyone', "Strike three foes at once with the blood of Ysmera's Thirst.", 'evilcraft')
add('aura_de_jade', P, 'jade_sapling', 'task', {'a': fait('aura_de_jade')}, True, "L'air du Val", "Se tenir près d'arbres de jade qui soufflent de l'aura.", 'The Air of the Vale', 'Stand near jade trees breathing out aura.', 'naturesaura')
add('quille_selenite', 'nickel_noir', 'quille_selenite', 'task', les('quille_selenite'), True, 'Vent de lune', 'Fabriquer une quille de sélénite.', 'Moon Wind', 'Craft a Selenite Keel.', 'immersive_aircraft')
NON = {'croissant_harnais'}


def famille(p):
    rec = set()
    for f in glob.glob(RES + '/data/behemothmoon/recipes/**/*.json', recursive=True):
        r = json.load(open(f)).get('result'); r = r.get('item') if isinstance(r, dict) else r
        if isinstance(r, str) and r.startswith(B + p): rec.add(r.split(':')[1])
    return sorted(rec - NON)


for p, par, ic, frt, frd, ent, end, frt2, frd2, ent2, end2 in (
        ('val_', 'peuple_du_val', 'val_pierre', 'Bâtir comme au Val', 'Fabriquer un bloc du peuple du Val.', 'Building like the Vale', 'Craft a block of the people of the Vale.', 'Maître bâtisseur du Val', 'Fabriquer chacun des blocs du peuple du Val.', 'Master Builder of the Vale', 'Craft every block of the people of the Vale.'),
        ('croissant_', 'peuple_du_val', 'croissant_gres', 'Bâtir comme au Croissant', 'Fabriquer un bloc du peuple du Croissant.', 'Building like the Crescent', 'Craft a block of the people of the Crescent.', 'Maître bâtisseur du Croissant', 'Fabriquer chacun des blocs du peuple du Croissant.', 'Master Builder of the Crescent', 'Craft every block of the people of the Crescent.'),
        ('legion_', 'legion', 'legion_rempart', 'Bâtir comme la Légion', 'Fabriquer un bloc de la Légion écarlate.', 'Building like the Legion', 'Craft a block of the Scarlet Legion.', 'Maître bâtisseur de la Légion', 'Fabriquer chacun des blocs de la Légion écarlate.', 'Master Builder of the Legion', 'Craft every block of the Scarlet Legion.')):
    f = famille(p); ic = ic if ic in f else f[0]
    add('batir_' + p.strip('_'), par, ic, 'task', les(*f), False, frt, frd, ent, end); add('batir_tout_' + p.strip('_'), 'batir_' + p.strip('_'), ic, 'challenge', les(*f), True, frt2, frd2, ent2, end2, xp=500)


def main():
    vus = {a[0] for a in ADV}; assert len(vus) == len(ADV), 'twice the same name'
    for f in glob.glob(D + '/*.json'):  # (never over an older one)
        if os.path.basename(f)[:-5] in vus and 'v245' not in json.load(open(f)).get('__comment', ''): raise SystemExit('exists already: ' + f)
    for id, par, ic, frame, crit, tous, frt, frd, ent, end, mods, bg, xp, nbt in ADV:
        if par and par not in vus and not os.path.exists(f'{D}/{par}.json'): raise SystemExit(f'{id}: no parent {par}')
        for i in [ic] + [x['items'][0] for c in crit.values() for x in c['conditions'].get('items', [])]:
            j = i.replace(B, '')
            if ':' not in j and not os.path.exists(f'{MODELES}/{j}.json'): raise SystemExit(f'{id}: no item {i}')
        o = {'__comment': 'tools/v245/succes.py'}
        if mods: o['conditions'] = [{'type': 'forge:mod_loaded', 'modid': m} for m in mods.split()]
        if par: o['parent'] = B + par
        o['display'] = {'icon': {'item': ic if ':' in ic else B + ic, **({'nbt': nbt} if nbt else {})}, 'title': {'translate': f'advancements.behemothmoon.{id}.title'}, 'description': {'translate': f'advancements.behemothmoon.{id}.description'},
                        'frame': frame, 'show_toast': par is not None, 'announce_to_chat': False, 'hidden': False, **({'background': bg} if bg else {})}
        o['criteria'] = crit; o['requirements'] = [[k] for k in crit] if tous else [list(crit)]
        if xp: o['rewards'] = {'experience': xp}
        json.dump(o, open(f'{D}/{id}.json', 'w', encoding='utf-8'), indent=1, ensure_ascii=False)
    # (for the test client: what each asks for)
    json.dump([{'id': a[0], 'items': [{'item': x['items'][0], **({'nbt': x['nbt']} if 'nbt' in x else {})} for c in a[4].values() for x in c['conditions'].get('items', [])]} for a in ADV], open(RES + '/behemothmoon_creatures/succes245.json', 'w'), indent=0)
    print(len(ADV), 'advancements')


def lang():
    o = {}
    for a in ADV: o[f'advancements.behemothmoon.{a[0]}.title'] = (a[6], a[8]); o[f'advancements.behemothmoon.{a[0]}.description'] = (a[7], a[9])
    return o


if __name__ == '__main__': main()
