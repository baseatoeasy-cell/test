# v2.46.0 - the creative tab of the other mods, the Heliorite anvil alone for the alloy and the grafts, the prism made simple, the crest, the spells
_I, _F, _H, _W, _P, _J, _S = "item.behemothmoon.", "behemothmoon.fusion.", "behemothmoon.heritage.tenue.", "behemothmoon.faille.", "behemothmoon.pas.", "jei.behemothmoon.liens.", "behemothmoon.sort."
for _k in ("prisme.actif", "prisme.rien", "prisme.magie", "prisme.machine", "prisme.aventure", "prisme.porte", "prisme.porte.plein"):
    NAMES.pop(_F + _k, None)
NAMES.update({
    "itemGroup.behemothmoon.autres_mods": ("Béhémoon et les autres mods", "Behemoon and the Other Mods"),
    # the anvil
    "behemothmoon.atelier.err.heliorite": ("Seule l'enclume en héliorite le permet", "Only the Heliorite Anvil can do this"),
    "behemothmoon.atelier.forge.fixe": ("Prix fixe", "Fixed Price"),
    "behemothmoon.atelier.err.forge": ("Cela se pose dans l'onglet Forge", "Set this in the Forge tab"),
    _F + "alliage.b": ("Enclume en héliorite, onglet Forge, sur une pièce d'armure de boss : elle devient transcendée (150 niveaux)", "Heliorite Anvil, Forge tab, on a piece of a boss's suit: it becomes transcended (150 levels)"),
    _F + "greffon.pose": ("Enclume en héliorite, onglet Forge, sur n'importe quelle arme de n'importe quel mod (60 niveaux)", "Heliorite Anvil, Forge tab, on any weapon of any mod (60 levels)"),
    # the suits
    _H + "mise": ("Tenue complète : %s", "Full suit: %s"),
    _H + "thalven.haut": ("+31 % de vitesse, monte un bloc sans sauter", "+31% speed, steps over a block"),
    _H + "korvath.haut": ("+12,5 cœurs, aucun coup ne te fait reculer", "+12.5 hearts, no blow pushes you back"),
    _H + "ysmera.haut": ("Magie subie : moitié moins", "Magic taken: half of it"),
    _H + "legion.haut": ("+31 % de dégâts, +19 % de vitesse d'attaque", "+31% damage, +19% attack speed"),
    _H + "khar_zuul.haut": ("+12,5 cœurs, 25 % de dégâts en moins", "+12.5 hearts, 25% less damage taken"),
    # the prism
    _F + "prisme.a": ("Gardez-le dans l'inventaire : chaque mod différent que vous portez vous rend plus fort", "Keep it in your inventory: each different mod you wear makes you stronger"),
    _F + "prisme.b": ("Comptent : armure, objets en main, accessoires. Pas Minecraft lui-même", "What counts: armour, items in hand, trinkets. Not Minecraft itself"),
    _F + "prisme.compte": ("Mods portés : %s sur %s", "Mods worn: %s of %s"),
    _F + "prisme.force": ("+%s %% de dégâts, -%s %% de dégâts reçus", "+%s%% damage, -%s%% damage taken"),
    _F + "prisme.garde": ("Annule un coup toutes les %s secondes", "Blocks one hit every %s seconds"),
    _F + "prisme.vie": ("Vous sauve de la mort toutes les %s minutes", "Saves you from death every %s minutes"),
    _F + "prisme.spectre": ("Chaque coup touche aussi les ennemis autour (%s %%)", "Each hit also strikes the foes around (%s%%)"),
    _F + "prisme.seuil": ("Avec %s mods : %s", "With %s mods: %s"),
    _F + "prisme.sauve": ("Le prisme vous a sauvé", "The prism saved you"),
    _F + "prisme.sac": ("Le Prisme des mondes n'a plus besoin d'emplacement : il est revenu dans votre inventaire et agit de là", "The Prism of the Worlds needs no slot any more: it is back in your inventory and works from there"),
    # the crest
    _I + "blason_des_cinq": ("Blason des cinq", "Crest of the Five"),
    "key.categories.behemothmoon": ("Behemoth Moon", "Behemoth Moon"),
    "key.behemothmoon.blason": ("Blason des cinq", "Crest of the Five"),
    _F + "blason.a": ("Change votre tenue de boss transcendée en celle d'un autre boss", "Turns your transcended boss suit into another boss's"),
    _F + "blason.b": ("Portez une tenue transcendée complète, puis clic droit. Enchantements, trempe et usure restent", "Wear a full transcended suit, then right click. Enchantments, temper and wear stay"),
    _F + "blason.absent": ("Il faut avoir le Blason des cinq sur soi", "You must carry the Crest of the Five"),
    _F + "blason.manque": ("Portez d'abord les quatre pièces transcendées d'un même boss", "First wear the four transcended pieces of one boss"),
    _F + "blason.repos": ("Le blason se repose encore %s s", "The crest rests for another %s s"),
    _F + "blason.porte": ("Portée", "Worn"),
    _F + "blason.aide": ("Clic ou touches 1 à 5 pour choisir", "Click, or keys 1 to 5, to choose"),
    _F + "blason.thalven": ("Thalven", "Thalven"), _F + "blason.korvath": ("Korvath", "Korvath"), _F + "blason.ysmera": ("Ysmera", "Ysmera"),
    _F + "blason.legion": ("Chef des Légions", "Lord of the Legions"), _F + "blason.khar_zuul": ("Khar'Zuul", "Khar'Zuul"),
    # the spells
    "spell.behemothmoon.thalven_moon": ("Lune de Thalven", "Thalven's Moon"),
    "spell.behemothmoon.korvath_verdict": ("Verdict de Korvath", "Korvath's Verdict"),
    "spell.behemothmoon.ysmera_ray": ("Rayon d'Ysmera", "Ysmera's Ray"),
    "spell.behemothmoon.legion_crescents": ("Croissants du Commandant", "Commander's Crescents"),
    "spell.behemothmoon.khar_zuul_black_sun": ("Soleil noir", "Black Sun"),
    "spell.behemothmoon.thalven_moon.guide": ("Une lune se lève sur la cible et retombe : dégâts en zone, ennemis ralentis et aveuglés.", "A moon rises over the target and falls: damage around it, enemies slowed and blinded."),
    "spell.behemothmoon.korvath_verdict.guide": ("Le sol éclate là où tu regardes : dégâts en zone, ennemis projetés en l'air.", "The ground breaks where you look: damage around it, enemies thrown into the air."),
    "spell.behemothmoon.ysmera_ray.guide": ("Un rayon qui ne lâche pas sa cible et la frappe six fois.", "A ray that holds on to its target and strikes it six times."),
    "spell.behemothmoon.legion_crescents.guide": ("Trois croissants de feu, l'un après l'autre, qui traversent les ennemis.", "Three crescents of fire, one after another, that pass through enemies."),
    "spell.behemothmoon.khar_zuul_black_sun.guide": ("Un soleil noir attire les ennemis, puis éclate sur eux.", "A black sun pulls enemies in, then bursts upon them."),
    _S + "thalven_moon": ("Ralentit et aveugle", "Slows and blinds"),
    _S + "korvath_verdict": ("Projette en l'air", "Throws into the air"),
    _S + "ysmera_ray": ("Suit sa cible", "Follows its target"),
    _S + "legion_crescents": ("Traverse et enflamme", "Passes through and burns"),
    _S + "khar_zuul_black_sun": ("Attire, puis éclate", "Pulls in, then bursts"),
    _S + "degats": ("%s dégâts", "%s Damage"),
    _S + "degats.fois": ("%s dégâts, %s fois", "%s Damage, %s times"),
    _S + "large": ("Rayon : %s blocs", "%s Block Radius"),
    _S + "personne": ("Aucune cible en vue", "No target in sight"),
    # JEI, step by step
    _P + "greffe.1": ("Enclume en héliorite, onglet Forge : arme, puis greffon. 60 niveaux.", "Heliorite Anvil, Forge tab: weapon, then graft. 60 levels."),
    _P + "transcendance.1": ("Enclume en héliorite, onglet Forge : pièce, puis alliage. 150 niveaux.", "Heliorite Anvil, Forge tab: piece, then alloy. 150 levels."),
    _P + "prisme.1": ("Garde-le n'importe où dans ton inventaire. Rien à équiper.", "Keep it anywhere in your inventory. Nothing to equip."),
    _P + "prisme.2": ("Il compte les mods portés : armure, mains, accessoires. Pas vanilla.", "It counts the mods you wear: armour, hands, trinkets. Not vanilla."),
    _P + "prisme.3": ("Chaque mod : +5 % de dégâts, -3 % de dégâts reçus. 8 mods au plus.", "Each mod: +5% damage, -3% damage taken. 8 mods at most."),
    _P + "prisme2": ("Ce qui s'ajoute avec plus de mods", "What More Mods Add"),
    _P + "prisme2.1": ("3 mods : un coup annulé toutes les 20 secondes.", "3 mods: one hit blocked every 20 seconds."),
    _P + "prisme2.2": ("5 mods : il te sauve de la mort, toutes les 5 minutes.", "5 mods: it saves you from death, every 5 minutes."),
    _P + "prisme2.3": ("8 mods : chaque coup touche aussi les ennemis autour, à 30 %.", "8 mods: each hit also strikes the foes around, at 30%."),
    _P + "blason": ("Changer de tenue en un clic", "Changing Suits in a Click"),
    _P + "blason.1": ("Une pièce transcendée par boss, un fragment, 3 blocs d'héliorite.", "A transcended piece of each boss, a fragment, 3 heliorite blocks."),
    _P + "blason.2": ("Porte une tenue transcendée complète. Clic droit : choisis un boss.", "Wear a full transcended suit. Right click: choose a boss."),
    _P + "blason.3": ("Tes 4 pièces changent. Enchantements et trempe restent.", "Your 4 pieces change. Enchantments and temper stay."),
    _P + "sorts": ("Les sorts des boss", "The Bosses' Spells"),
    _P + "sorts.1": ("Butin du boss, héliorite, encre légendaire et papier : son parchemin.", "Boss's loot, heliorite, legendary ink and paper: his scroll."),
    _P + "sorts.2": ("Lance-le depuis le parchemin, ou inscris-le dans un livre de sorts.", "Cast it from the scroll, or inscribe it in a spell book."),
    _P + "sorts.3": ("Enclume arcanique et encre légendaire : +1 niveau, 3 au plus.", "Arcane Anvil, with legendary ink: one level more. 3 at most."),
    _P + "sorts2": ("Ce que font les sorts (1/2)", "What the Spells Do (1/2)"),
    _P + "sorts2.1": ("Lune de Thalven : elle retombe sur eux, les ralentit, les aveugle.", "Thalven's Moon: it falls on them, slows them, blinds them."),
    _P + "sorts2.2": ("Verdict de Korvath : le sol éclate et projette tout en l'air.", "Korvath's Verdict: the ground breaks and throws all upward."),
    _P + "sorts2.3": ("Rayon d'Ysmera : il suit une cible et la frappe 6 fois.", "Ysmera's Ray: it follows one target and strikes 6 times."),
    _P + "sorts3": ("Ce que font les sorts (2/2)", "What the Spells Do (2/2)"),
    _P + "sorts3.1": ("Croissants du Commandant : trois lames de feu, l'une après l'autre.", "Commander's Crescents: three blades of fire, one after another."),
    _P + "sorts3.2": ("Soleil noir : il attire les ennemis, puis éclate.", "Black Sun: it pulls enemies in, then bursts."),
    _P + "sorts3.3": ("200 dégâts au niveau 1, 360 au 3, plus avec ta puissance.", "200 damage at level 1, 360 at level 3, more with your spell power."),
    _P + "faille.2": ("Trois vagues, 3 minutes chacune, avec ses seules créatures. Puis un Héraut.", "Three waves of that world's own creatures, 3 minutes each. A Herald last."),
    # JEI, the long pages
    _J + "prisme": (
        "Garde le Prisme des mondes n'importe où dans ton inventaire : il compte les mods différents que tu portes (armure, objets en main, accessoires Curios). Minecraft lui-même ne compte pas, et un mod ne compte qu'une fois.\nChaque mod : +5 % de dégâts, -3 % de dégâts reçus. 8 mods au plus.\n3 mods : un coup annulé toutes les 20 secondes.\n5 mods : il te sauve de la mort, toutes les 5 minutes.\n8 mods : chaque coup touche aussi les ennemis à 3,5 blocs, à 30 %.",
        "Keep the Prism of the Worlds anywhere in your inventory: it counts the different mods you wear (armour, items in hand, Curios trinkets). Minecraft itself does not count, and a mod counts once.\nEach mod: +5% damage, -3% damage taken. 8 mods at most.\n3 mods: one hit blocked every 20 seconds.\n5 mods: it saves you from death, every 5 minutes.\n8 mods: each hit also strikes the foes within 3.5 blocks, at 30%."),
    _J + "blason": (
        "Le Blason des cinq se fabrique avec une pièce d'armure transcendée de chaque boss (n'importe laquelle), un fragment du monde perdu et 3 blocs d'héliorite.\nPorte les quatre pièces transcendées d'un boss, garde le blason sur toi, puis clic droit : une roue s'ouvre et ta tenue devient celle du boss choisi. Ses dons et son aura changent avec elle.\nEnchantements, trempe, Braises de Vesh et usure restent. 5 secondes entre deux changements.\nUne touche peut l'ouvrir aussi : Options, Contrôles, Behemoth Moon.",
        "The Crest of the Five is made of one transcended piece of armour from each boss (any of them), a lost world fragment and 3 heliorite blocks.\nWear the four transcended pieces of one boss, keep the crest on you, then right click: a wheel opens and your suit becomes the chosen boss's. Its gifts and its aura change with it.\nEnchantments, temper, Embers of Vesh and wear stay. 5 seconds between two changes.\nA key can open it too: Options, Controls, Behemoth Moon."),
    _J + "sorts": (
        "Iron's Spells : chacun des cinq boss a son sort. Le parchemin se fabrique avec ce que le boss laisse, une héliorite, une encre légendaire et du papier. Il ne se trouve nulle part ailleurs.\n200 dégâts au niveau 1, 280 au niveau 2, 360 au niveau 3, multipliés par ta puissance des sorts et celle de l'école.\nNiveau suivant : le parchemin et une encre légendaire dans l'enclume arcanique.\nLune de Thalven (Ender), Verdict de Korvath (Évocation), Rayon d'Ysmera (Sang), Croissants du Commandant (Feu), Soleil noir de Khar'Zuul (Indicible).",
        "Iron's Spells: each of the five bosses has a spell. The scroll is made of what the boss leaves, a heliorite, legendary ink and paper. It is found nowhere else.\n200 damage at level 1, 280 at level 2, 360 at level 3, times your spell power and that of the school.\nNext level: the scroll and legendary ink in the Arcane Anvil.\nThalven's Moon (Ender), Korvath's Verdict (Evocation), Ysmera's Ray (Blood), Commander's Crescents (Fire), Khar'Zuul's Black Sun (Eldritch)."),
})


def _change(k, *paires):  # (an older long page, a few words of it)
    fr, en = NAMES[k]
    for a, b in paires:
        assert a in fr or a in en, (k, a)
        fr, en = fr.replace(a, b), en.replace(a, b)
    NAMES[k] = (fr, en)


_change(_J + "transcendance", ("À l'enclume : une pièce", "À l'enclume en héliorite, et à elle seule, onglet Forge : une pièce"), ("pour 35 niveaux", "pour 150 niveaux"), ("At an anvil: a piece", "At the Heliorite Anvil and nowhere else, Forge tab: a piece"), ("for 35 levels", "for 150 levels"))
_change(_J + "greffes", ("À l'enclume, pour 30 niveaux", "À l'enclume en héliorite, et à elle seule, onglet Forge, pour 60 niveaux"), ("At an anvil, for 30 levels", "At the Heliorite Anvil and nowhere else, Forge tab, for 60 levels"))
_change(_J + "failles", ("et chaque dimension installée.", "et chaque dimension installée qui a ses propres monstres."), ("Trois vagues de monstres de ce monde en sortent", "Trois vagues de créatures de ce monde, et de lui seul, en sortent"),
        ("and every dimension installed.", "and every dimension installed that has monsters of its own."), ("Three waves of that world's monsters come out", "Three waves of creatures of that world, and of no other, come out"))
