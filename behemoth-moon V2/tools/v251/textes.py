"""(français, anglais[, québécois]) — ajoutés ou corrigés par integrer.py"""
TEXTES = {}; OTER = []
def bloc(n, fr, en, jfr=(), jen=()):
    TEXTES['block.behemothmoon.'+n] = (fr, en)
    for i, (a, b) in enumerate(zip(jfr, jen)): TEXTES[f'jei.behemothmoon.info.{n}'+('' if i == 0 else f'.{i+1}')] = (a, b)
_l = lis(M+'/legion/nouveaux/textes.json')
for n, (a, b) in _l['noms'].items(): bloc(n, a, b, *_l['jei'].get(n, ((), ())))
bloc('val_lit', 'Lit du Val', 'Vale Bed', ["Un vrai lit : on y dort, et les villageois aussi. Un Sélénien sans lit à lui vient prendre celui-là.", "Les maisons du Val en ont un par habitant ; les naissances en demandent un libre."], ["A real bed: you can sleep in it, and so can villagers. A Selenian without a bed will claim it.", "The Vale's houses have one per inhabitant; children are only born where one is free."])
bloc('val_tonneau', 'Tonneau du Val', 'Vale Barrel', ["Un rangement de 27 cases. Dans les villages, certains gardent quelque chose."], ["Holds 27 slots. In the villages, some of them have something inside."])
bloc('val_caisse', 'Caisse du Val', 'Vale Crate', ["Un rangement de 18 cases, celui des quais et des greniers."], ["Holds 18 slots: the crate of the quays and the granaries."])
bloc('val_etagere', 'Étagère du Val', 'Vale Shelf', ["Une étagère de mur, avec 9 cases.", "Accroupi, la main vide : change ce qu'on y voit (pots, bocaux, vaisselle, étoffes)."], ["A wall shelf with 9 slots.", "Sneak with a bare hand: changes what stands on it (pots, jars, dishes, cloths)."])
bloc('val_auvent', 'Auvent du Val', 'Vale Awning', ["Une toile tendue devant une boutique. On tombe dessus sans se faire mal.", "Main vide : change de couleur."], ["Canvas stretched in front of a shop. Falling on it does not hurt.", "Bare hand: changes its colour."])
bloc('val_etoffe', 'Étoffe qui sèche', 'Drying Cloth', ["Les étoffes des tisserands, pendues à une poutre. Pose-les l'une sous l'autre : elles ne font qu'une, aussi longue que tu veux.", "Main vide : change de couleur."], ["The weavers' cloths, hung from a beam. Place them one below another: they become one, as long as you like.", "Bare hand: changes its colour."])
bloc('val_boiserie', 'Boiserie du Val', 'Vale Panelling', ["Le bois brun des meubles et des murs du Val. Existe en dalle et en escalier."], ["The brown wood of the Vale's furniture and walls. Comes as a slab and stairs."])
bloc('val_boiserie_dalle', 'Dalle de boiserie du Val', 'Vale Panelling Slab', ["Une demi-hauteur de boiserie."], ["Half a block of panelling."])
bloc('val_boiserie_escalier', 'Escalier de boiserie du Val', 'Vale Panelling Stairs', ["Des marches de boiserie."], ["Panelling steps."])
bloc('val_nenuphar', 'Nénuphar du Val', 'Vale Water Lily', ["Un nénuphar vert à fleur d'ivoire, qui flotte sur les eaux du Val. On marche dessus."], ["A green water lily with an ivory flower, afloat on the Vale's waters. You can walk on it."])
bloc('val_vitrail', 'Vitrail du Val', 'Vale Stained Glass', ["Une verrière de 2 blocs sur 5, celle des chapelles. Elle éclaire un peu.", "Accroupi, la main vide : change ce qu'elle raconte (l'arbre, la lune, la lanterne)."], ["A window 2 blocks wide and 5 tall, as in the chapels. It gives a little light.", "Sneak with a bare hand: changes what it tells (the tree, the moon, the lantern)."])
bloc('val_rose', 'Grande rose du Temple', "The Temple's Great Rose", ["La rosace du Temple du Jardin de Jade, 8 blocs sur 8 : les douze phases de la lune autour du lotus."], ["The rose window of the Temple of the Jade Garden, 8 by 8 blocks: the moon's twelve phases around the lotus."])
bloc('val_cloche', 'Cloche du Val', 'Vale Bell', ["À pendre sous une poutre. Un clic, une flèche ou un signal de redstone la fait sonner, et les villageois courent s'abriter."], ["Hang it under a beam. A click, an arrow or a redstone signal rings it, and villagers run for shelter."])
TEXTES.update({
 'jei.behemothmoon.info.legion_baril': ("Le tonnelet des navires et des places fortes de la Légion. Un rangement de 27 cases ; chez elle, certains sont pleins.", "The keg of the Legion's ships and strongholds. Holds 27 slots; in its places, some are full."),
 'jei.behemothmoon.info.legion_caisse': ("La caisse de la Légion. Un rangement de 27 cases.", "The Legion's crate. Holds 27 slots."),
 'entity.behemothmoon.corps_de_paille': ("Mannequin d'entraînement", "Training Dummy"),
 'entity.behemothmoon.baril_de_poudre': ("Baril de poudre", "Powder Keg"),
 'entity.behemothmoon.wagonnet_de_la_legion': ("Wagonnet de la Légion", "Legion Mine Cart"),
 'behemothmoon.mannequin.coup': ("Dégâts : %s (en tout : %s)", "Damage: %s (total: %s)"),
 'behemothmoon.prisonnier.libre': ("%s est libre, et s'enfuit.", "%s is free, and runs away."),
 'behemothmoon.prisonnier.merci.val': ("« Tu as ouvert la porte à l'un des nôtres. Il est rentré. Prends ceci, et reviens quand tu veux. »", "\"You opened the door for one of ours. He came home. Take this, and come back whenever you like.\""),
 'behemothmoon.prisonnier.merci.val.plusieurs': ("« %s des nôtres sont rentrés, et tous parlent de toi. Prends ceci, c'est de la part de tout le village. »", "\"%s of ours have come home, and they all speak of you. Take this, from the whole village.\""),
 'behemothmoon.prisonnier.merci.croissant': ("« Quelqu'un est revenu de chez eux, grâce à toi. Chez nous, ça se paie. Tiens. »", "\"Someone came back from that place, thanks to you. Among us, that is repaid. Here.\""),
 'behemothmoon.prisonnier.merci.croissant.plusieurs': ("« %s des nôtres sont revenus de chez eux, grâce à toi. Chez nous, ça se paie. Tiens. »", "\"%s of ours came back from that place, thanks to you. Among us, that is repaid. Here.\""),
 'behemothmoon.lieu.trouve': ("%s : %s (à %s blocs)", "%s: %s (%s blocks away)"),
 'behemothmoon.lieu.aucun': ("Aucun lieu de ce genre à portée.", "No such place within reach."),
 'behemothmoon.lieu.ailleurs': ("Il faut être sur Béhémoon.", "You must be on Behemoon."),
})
LIEUX = dict(arrivee=("Village d'arrivée","Village of arrival"), village=("Village","Village"), bourg=("Bourg","Town"), hameau=("Hameau","Hamlet"), chateau=("Château du Chef","The Chief's castle"), bagne=("Bagne","Prison"), bastion=("Bastion de Korvath","Korvath's bastion"),
  fuseau=("Fuseau d'Ysmera","Ysmera's Spindle"), fosse=("Grande Fosse","The Great Pit"), port=("Port de la Légion","Legion port"), camp=("Camp d'armée","Army camp"), mine=("Mine de la Légion","Legion mine"), mine_du_croissant=("Mine de la Légion, chez le Croissant","Legion mine, in the Crescent's lands"),
  avant_poste=("Avant-poste du col","Pass outpost"), puits=("Puits","Well"), puits_abandonne=("Puits de mine abandonné","Abandoned mine shaft"), tour=("Tour de garde de la côte","Coast watchtower"), navire=("Navire de guerre","Warship"),
  abri_voyageur=("Abri de voyageur","Traveller's shelter"), oratoire=("Oratoire de la lune","Moon shrine"), champ_abandonne=("Champ abandonné","Abandoned field"), bucheron=("Camp de bûcheron","Woodcutter's camp"), ferme_isolee=("Ferme isolée","Lonely farm"), estive=("Bergerie d'alpage","Summer pasture"),
  cabane_arbre=("Cabane de l'éclaireuse","Scout's treehouse"), moulin=("Moulin d'Ilun","Ilun mill"), cercle_pierres=("Cercle des pierres chantantes","Circle of singing stones"), tour_ruine=("Tour en ruine","Ruined tower"), ponton_de_peche=("Ponton de pêche du Val","Vale fishing pontoon"), ponton=("Ponton du Croissant","Crescent pontoon"), ferme_brulee=("Ferme brûlée","Burnt farm"))
for k, v in LIEUX.items(): TEXTES['behemothmoon.lieu.'+k] = v
_c = lis(M+'/croissant/nouveaux/textes.json')
for k in _c['fr_fr']: TEXTES[k] = (_c['fr_fr'][k], _c['en_us'][k], _c['fr_ca'][k])
for k, v in dict(thalven=("Grotte de Thalven","Thalven's cave"), refuge=("Refuge du Croissant","Crescent refuge"), grand_cercle=("Grand cercle du Croissant","Great circle of the Crescent"), campement=("Campement du Croissant","Crescent camp"), chantier=("Chantier du radeau","Raft yard"),
  caleche_brisee=("Calèche brisée","Broken cart"), halte=("Halte du Croissant","Crescent halt"), cercle_de_veille=("Cercle de veille","Watch circle"), lanternes=("Les lanternes","The lanterns"), champ_perdu=("Champ perdu","Lost field"),
  radeau_habite=("Radeau habité","Lived-in raft"), radeau_du_pecheur=("Radeau du pêcheur","Fisherman's raft"), radeau_double=("Les deux radeaux","The twin rafts"), radeau_epave=("Épave de radeau","Raft wreck")).items(): TEXTES['behemothmoon.lieu.'+k] = v
TEXTES.update({
 'behemothmoon.cercle.premier': ("Ce cercle est gravé dans la gemme. Touche l'autre avec elle.", "The gem remembers this circle. Touch the other one with it."),
 'behemothmoon.cercle.loin': ("Ces deux cercles sont trop loin l'un de l'autre (128 blocs au plus).", "These two circles are too far apart (128 blocks at most)."),
 'behemothmoon.cercle.lies': ("Les deux cercles se répondent. Reste immobile au milieu de l'un pour aller dans l'autre.", "The two circles answer each other. Stand still in the middle of one to reach the other."),
})
TEXTES.update({
 'dialogue.behemothmoon.thalven.refuge0': ("Ils ont posé des lampes devant ma porte. Tout ce temps. Je les ai comptées en sortant.", "They laid lamps before my door. All that time. I counted them on my way out."),
 'dialogue.behemothmoon.thalven.refuge1': ("Ici, chacun laisse sa lampe violette en haut. En bas, on a droit au feu. J'avais oublié la couleur du feu.", "Here, everyone leaves their violet lamp up above. Down below, we may have fire. I had forgotten the colour of fire."),
 'dialogue.behemothmoon.thalven.refuge2': ("L'arbre porte une lanterne pour chacun de ceux qu'on n'attend plus. Il y en avait une pour moi. Je l'ai décrochée moi-même.", "The tree bears a lantern for each of those no one waits for any more. There was one for me. I took it down myself."),
 'dialogue.behemothmoon.thalven.refuge3': ("Les enfants me demandent si j'ai peur de redescendre. Oui. J'y retourne quand même, pour les autres qui dorment encore.", "The children ask me whether I am afraid to go back down. I am. I go all the same, for the others who still sleep."),
 'dialogue.behemothmoon.thalven.cap': ("Tu repars ? Alors regarde par là : %s, à %s pas. Dis-leur que je vais bien.", "Leaving again? Then look that way: %s, %s paces off. Tell them I am well."),
})
