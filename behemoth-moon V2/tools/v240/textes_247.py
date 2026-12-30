# v2.47.0 - the prism worn again, in a place of its own; the two turrets of Sentinelles made of Behemoon's materials
_F, _P, _J = "behemothmoon.fusion.", "behemothmoon.pas.", "jei.behemothmoon.liens."
NAMES.pop(_F + "prisme.sac", None)
NAMES.update({
    "curios.identifier.relic": ("Relique", "Relic"),
    "curios.modifiers.relic": ("Porté comme relique :", "When worn as relic:"),
    _F + "prisme.a": ("Portez-le dans l'emplacement Relique : chaque mod différent que vous portez vous rend plus fort", "Wear it in the Relic slot: each different mod you wear makes you stronger"),
    _F + "prisme.range": ("Pas porté : clic droit pour le mettre dans l'emplacement Relique", "Not worn: right click to put it in the Relic slot"),
    _F + "prisme.relique": ("Le prisme est dans l'emplacement Relique", "The prism is in the Relic slot"),
    _F + "prisme.relique.plein": ("Aucun emplacement Relique libre", "No free Relic slot"),
    _P + "prisme.1": ("Clic droit, ou inventaire Curios : il va dans l'emplacement Relique.", "Right click, or the Curios inventory: it goes in the Relic slot."),
    _P + "baliste": ("La tourelle baliste de la Légion", "The Legion Ballista Turret"),
    _P + "baliste.1": ("La baliste de la Légion, montée sur un châssis de tourelle.", "The Legion's ballista, set on a turret frame."),
    _P + "baliste.2": ("Donne-lui des carreaux de la Légion et un combustible.", "Feed it Legion bolts and any furnace fuel."),
    _P + "baliste.3": ("Un carreau traverse 5 ennemis en ligne. Tes alliés ne craignent rien.", "One bolt goes through 5 foes in a line. Your allies are safe."),
    _P + "soleil": ("La tourelle d'héliorite", "The Heliorite Turret"),
    _P + "soleil.1": ("Relie-la à un câble : 5 000 FE par impulsion, 2 par seconde.", "Connect a cable: 5,000 FE a pulse, two pulses a second."),
    _P + "soleil.2": ("Son rayon commence à 14 dégâts par impulsion.", "Its beam starts at 14 damage a pulse."),
    _P + "soleil.3": ("Après 5 s sur la même cible : 42 dégâts par impulsion.", "After 5 s on the same target: 42 damage a pulse."),
    _J + "prisme": (
        "Le Prisme des mondes se porte dans l'emplacement Relique de l'inventaire Curios : clic droit, il s'y met. Il compte les mods différents que tu portes (armure, objets en main, accessoires Curios). Minecraft lui-même ne compte pas, et un mod ne compte qu'une fois.\nChaque mod : +5 % de dégâts, -3 % de dégâts reçus. 8 mods au plus.\n3 mods : un coup annulé toutes les 20 secondes.\n5 mods : il te sauve de la mort, toutes les 5 minutes.\n8 mods : chaque coup touche aussi les ennemis à 3,5 blocs, à 30 %.",
        "The Prism of the Worlds is worn in the Relic slot of the Curios inventory: right click, and it goes there. It counts the different mods you wear (armour, items in hand, Curios trinkets). Minecraft itself does not count, and a mod counts once.\nEach mod: +5% damage, -3% damage taken. 8 mods at most.\n3 mods: one hit blocked every 20 seconds.\n5 mods: it saves you from death, every 5 minutes.\n8 mods: each hit also strikes the foes within 3.5 blocks, at 30%."),
    _J + "tourelles": (
        "Sentinelles : deux tourelles se font avec les matériaux de Béhémoon.\nTourelle baliste de la Légion : portée 44 blocs, 45 dégâts toutes les 3 secondes. Le carreau traverse jusqu'à 5 ennemis en ligne, les repousse et les ralentit. Il lui faut des carreaux de la Légion et un combustible de four.\nTourelle d'héliorite : portée 28 blocs, un rayon de 14 dégâts deux fois par seconde. Tant qu'il reste sur la même cible il prend de la force : 42 dégâts après 5 secondes. 5 000 FE par impulsion, 3 tourelles au plus par joueur.",
        "Sentinelles: two turrets are made of Behemoon's materials.\nLegion Ballista Turret: range 44 blocks, 45 damage every 3 seconds. The bolt goes through up to 5 foes in a line, pushes them back and slows them. It needs Legion bolts and any furnace fuel.\nHeliorite Turret: range 28 blocks, a beam of 14 damage twice a second. While it stays on the same target it gathers strength: 42 damage after 5 seconds. 5,000 FE a pulse, 3 turrets at most per player."),
    _J + "tourelles2": (
        "Les tourelles ordinaires ne font que 30 % de leurs dégâts aux créatures de 150 points de vie ou plus. Ces deux-là frappent à pleine force la Légion et les créatures communes de Béhémoon, même les plus grosses. Les boss gardent la règle des 30 %.\nComme toutes les tourelles, elles ne blessent pas Khar'Zuul.\nElles acceptent les modules de Sentinelles, comme les autres.",
        "Ordinary turrets only do 30% of their damage to creatures of 150 health or more. These two strike the Legion and the common creatures of Behemoon at full strength, even the biggest. Bosses keep the 30% rule.\nLike every turret, they do not hurt Khar'Zuul.\nThey take Sentinelles' modules, like the others."),
})
