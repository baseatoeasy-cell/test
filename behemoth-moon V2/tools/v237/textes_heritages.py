# v2.37.0 - the bosses' heritages: names, tooltips, JEI pages (page(), lines(), NAMES, JEI come from tools/v236/textes.py)
_L = "item.behemothmoon."; _H = "behemothmoon.heritage."
_SETS = {"thalven": (("Capuche", "Manteau", "Jambières", "Bottes", "du Croissant"), ("Crescent", "Hood", "Mantle", "Leggings", "Boots")),
         "korvath": (("Heaume", "Cuirasse", "Jambières", "Solerets", "du bourreau"), ("Executioner's", "Helm", "Plate", "Leggings", "Sabatons")),
         "ysmera": (("Masque", "Veste", "Jambières", "Bottes", "de l'éclipse"), ("Eclipse", "Mask", "Jacket", "Leggings", "Boots")),
         "legion": (("Heaume", "Plastron", "Jambières", "Solerets", "du commandant"), ("Commander's", "Helm", "Chestplate", "Leggings", "Sabatons")),
         "khar_zuul": (("Couronne", "Plastron", "Jambières", "Solerets", "du roi déchu"), ("Fallen King's", "Crown", "Chestplate", "Leggings", "Sabatons"))}
_SLOTS = ("helmet", "chestplate", "leggings", "boots")
for _s, (_f, _e) in _SETS.items():
    for _i, _k in enumerate(_SLOTS):
        NAMES[f"{_L}{_s}_{_k}"] = (f"{_f[_i]} {_f[4]}", f"{_e[0]} {_e[_i + 1]}")
NAMES.update({
    "itemGroup.behemothmoon.butin": ("Béhémoon • Héritages", "Behemoon • Heritages"),
    _L + "thalven_claw": ("Griffe d'améthyste", "Amethyst Claw"), _L + "thalven_geode": ("Géode du Croissant", "Crescent Geode"),
    _L + "korvath_hammer": ("Marteau du Verdict", "Hammer of Judgment"), _L + "korvath_horn": ("Cor de ralliement", "Rallying Horn"), _L + "korvath_ingot": ("Lingot du Verdict", "Verdict Ingot"),
    _L + "ysmera_grimoire": ("Grimoire solaire", "Solar Grimoire"), _L + "ysmera_bracelet": ("Bracelet des entraves", "Binding Bracelet"), _L + "ysmera_sun": ("Soleil captif", "Captive Sun"),
    _L + "legion_sword": ("Espadon des Légions", "Legion Greatsword"), _L + "legion_dragon": ("Gantelet du dragon", "Dragon Gauntlet"), _L + "legion_scale": ("Écaille de commandement", "Command Scale"),
    _L + "khar_zuul_bow": ("Arc des trois astres", "Bow of Three Stars"), _L + "khar_zuul_heart": ("Cœur noir", "Black Heart"), _L + "khar_zuul_meteor": ("Fragment du monde perdu", "Lost World Fragment"),
    _L + "astrolabe_des_routes_perdues.hint3": ("Chaque lecture lève un croissant : il arrête un projectile de face.", "Each reading raises a crescent: it stops one shot from the front."),
    "entity.behemothmoon.trait_heritage": ("Héritage", "Heritage"),
    # the refusals, the hints
    _H + "refus.cible": ("Aucun ennemi en vue.", "No foe in sight."), _H + "refus.mana": ("Pas assez de mana (35).", "Not enough mana (35)."), _H + "refus.bouche": ("Pas la place de tirer ici.", "No room to shoot here."),
    _H + "bond": ("Clic droit : bond du Verdict", "Right-click: leap of the Verdict"), _H + "vie": ("La seconde vie du roi te relève.", "The king's second life holds you up."),
    # the suits
    _H + "tenue.thalven": ("Tenue complète : Pas du Croissant", "Full suit: Step of the Crescent"), _H + "tenue.thalven.a": ("Une ascension réussie ou une parade : Vitesse II, 4 s", "A rising claw that hits, or a parry: Speed II, 4 s"),
    _H + "tenue.korvath": ("Tenue complète : Assise du bourreau", "Full suit: Stance of the Executioner"), _H + "tenue.korvath.a": ("Aucun coup ne te fait reculer", "No blow pushes you back"),
    _H + "tenue.ysmera": ("Tenue complète : Voile de l'éclipse", "Full suit: Veil of the Eclipse"), _H + "tenue.ysmera.a": ("Après un sort : la prochaine magie subie perd 25 %", "After a spell: the next magic you take loses 25%"),
    _H + "tenue.legion": ("Tenue complète : Riposte du commandant", "Full suit: Riposte of the Commander"), _H + "tenue.legion.a": ("Un croissant qui touche rend le dragon 3 s plus tôt", "A crescent that hits brings the dragon back 3 s sooner"),
    _H + "tenue.khar_zuul": ("Tenue complète : Seconde vie du roi", "Full suit: Second Life of the King"), _H + "tenue.khar_zuul.a": ("Sous 25 % de vie : 8 PV d'absorption (toutes les 90 s)", "Under 25% health: 8 HP of absorption (every 90 s)"),
    _H + "tenue.reste": ("%s %% de moins sur ce qui passe l'armure", "%s%% less of what gets through the armour"),
    # weapons and relics
    _H + "thalven_claw.a": ("Chaque coup balaie devant toi", "Each blow sweeps before you"), _H + "thalven_claw.b": ("Clic droit : la griffe remonte et soulève (5 s)", "Right-click: the claw rises and lifts (5 s)"),
    _H + "korvath_hammer.a": ("Chaque coup ébranle ceux qui entourent ta cible", "Each blow shakes those around your target"), _H + "korvath_hammer.b": ("Clic droit maintenu puis relâché : lancer, 18 blocs (8 s)", "Hold right-click, let go: throw, 18 blocks (8 s)"),
    _H + "korvath_hammer.c": ("Clic droit dès qu'il revient en main : bond et onde", "Right-click as it comes back: leap and shockwave"),
    _H + "korvath_horn.a": ("L'appel du bourreau", "The Executioner's call"), _H + "korvath_horn.b": ("Clic droit : 8 PV d'absorption pour toi et les joueurs proches", "Right-click: 8 HP of absorption for you and players nearby"), _H + "korvath_horn.c": ("Les ennemis proches sont repoussés (20 s)", "Foes nearby are pushed back (20 s)"),
    _H + "ysmera_grimoire.a": ("Le soleil d'Ysmera, à livre ouvert", "Ysmera's sun, an open book"), _H + "ysmera_grimoire.b": ("Clic droit : rayon sur l'ennemi visé, 22 blocs (9 s)", "Right-click: ray on the foe you aim at, 22 blocks (9 s)"), _H + "ysmera_grimoire.c": ("Accroupi : un éclair sur trois ennemis proches", "Sneaking: a bolt on three foes nearby"),
    _H + "ysmera_bracelet.a": ("Les chaînes d'Ysmera, à ton poignet", "Ysmera's chains, on your wrist"), _H + "ysmera_bracelet.b": ("Clic droit : enchaîne deux ennemis 3 s, 12 blocs (12 s)", "Right-click: chains two foes for 3 s, 12 blocks (12 s)"), _H + "ysmera_bracelet.c": ("Un boss est seulement ralenti", "A boss is only slowed"),
    _H + "legion_sword.a": ("La lame du Chef des Légions", "The blade of the Lord of the Legions"), _H + "legion_sword.b": ("Clic droit : coupe de feu et croissant, 12 blocs (5 s)", "Right-click: fire cut and crescent, 12 blocks (5 s)"), _H + "legion_sword.c": ("Avec le dragon dans l'autre main : accroupi + clic droit", "With the dragon in the other hand: sneak + right-click"),
    _H + "legion_dragon.a": ("Le dragon de son épaule, à ton poing", "The dragon of his shoulder, on your fist"), _H + "legion_dragon.b": ("Clic droit maintenu : souffle de feu, 10 blocs, 2 s (10 s)", "Hold right-click: breath of fire, 10 blocks, 2 s (10 s)"), _H + "legion_dragon.c": ("Fait pour la main secondaire, avec l'Espadon", "Made for the off hand, with the Greatsword"),
    _H + "khar_zuul_bow.a": ("Trois flèches à la fois, sans munitions", "Three arrows at once, no ammunition"), _H + "khar_zuul_bow.b": ("Bande à fond (1 s) : elles suivent l'ennemi visé, 36 blocs (3,5 s)", "Draw fully (1 s): they follow the foe you aim at, 36 blocks (3.5 s)"),
    _H + "khar_zuul_heart.a": ("Le bouclier du dernier roi", "The last king's shield"), _H + "khar_zuul_heart.b": ("Clic droit maintenu : arrête 40 dégâts de face, 2 s (18 s)", "Hold right-click: stops 40 damage from the front, 2 s (18 s)"), _H + "khar_zuul_heart.c": ("Relâche : il rend 60 % de ce qu'il a pris", "Let go: it gives back 60% of what it took"),
    # materials
    _H + "thalven_geode.a": ("Laissée par Thalven, libéré", "Left by Thalven, freed"), _H + "thalven_geode.b": ("Forge la tenue du Croissant", "Forges the Crescent suit"),
    _H + "korvath_ingot.a": ("Laissé par Korvath, vaincu", "Left by Korvath, defeated"), _H + "korvath_ingot.b": ("Forge la tenue du bourreau", "Forges the Executioner's suit"),
    _H + "ysmera_sun.a": ("Laissé par Ysmera, vaincue", "Left by Ysmera, defeated"), _H + "ysmera_sun.b": ("Tisse la tenue de l'éclipse", "Weaves the Eclipse suit"),
    _H + "legion_scale.a": ("Laissée par le Chef des Légions, vaincu", "Left by the Lord of the Legions, defeated"), _H + "legion_scale.b": ("Forge la tenue du commandant", "Forges the Commander's suit"),
    _H + "khar_zuul_meteor.a": ("Un éclat du monde de Khar'Zuul", "A splinter of Khar'Zuul's world"), _H + "khar_zuul_meteor.b": ("Forge la tenue du roi déchu", "Forges the Fallen King's suit"),
    # advancements
    "advancements.behemothmoon.heritage_objet.title": ("Ce qu'ils laissent", "What They Leave"), "advancements.behemothmoon.heritage_objet.description": ("Obtenir une arme ou une relique d'un boss de Béhémoon", "Obtain a weapon or a relic from a boss of Behemoon"),
    "advancements.behemothmoon.heritage_thalven.title": ("Sous le même croissant", "Under the Same Crescent"), "advancements.behemothmoon.heritage_thalven.description": ("Forger la tenue du Croissant complète", "Forge the whole Crescent suit"),
    "advancements.behemothmoon.heritage_korvath.title": ("L'habit du bourreau", "The Executioner's Garb"), "advancements.behemothmoon.heritage_korvath.description": ("Forger la tenue du bourreau complète", "Forge the whole Executioner's suit"),
    "advancements.behemothmoon.heritage_ysmera.title": ("Tissée d'éclipse", "Woven of Eclipse"), "advancements.behemothmoon.heritage_ysmera.description": ("Forger la tenue de l'éclipse complète", "Forge the whole Eclipse suit"),
    "advancements.behemothmoon.heritage_legion.title": ("À la tête des Légions", "At the Head of the Legions"), "advancements.behemothmoon.heritage_legion.description": ("Forger la tenue du commandant complète", "Forge the whole Commander's suit")})

_FIN = {"thalven": ("Thalven, libéré", "Thalven, freed"), "korvath": ("Korvath, vaincu par un joueur", "Korvath, defeated by a player"), "ysmera": ("Ysmera, vaincue par un joueur", "Ysmera, defeated by a player"),
        "legion": ("le Chef des Légions, vaincu par un joueur", "the Lord of the Legions, defeated by a player")}
_PASLA = ("Khar'Zuul n'est pas encore dans le monde : pour l'instant, on ne le trouve qu'en créatif.", "Khar'Zuul is not in the world yet: for now it is found in creative only.")


def _rare(s, one):
    if s == "khar_zuul": return _PASLA
    a, b = _FIN[s]
    return ((f"Laissé par {a}. À chaque victoire, une chance sur quatre d'avoir " + ("la Griffe." if one else "l'un de ses deux objets rares."), f"Left by {b}. One chance in four at each victory for " + ("the Claw." if one else "one of his two rare things." if s != "ysmera" else "one of her two rare things.")))


def _obj(i, s, fr, en, one=False):
    a, b = _rare(s, one); page(i, fr + [a], en + [b])


_obj("thalven_claw", "thalven", ["26 de dégâts, 2 coups par seconde. Chaque coup balaie devant toi : ceux qui entourent ta cible en prennent 60 %.", "Clic droit : la griffe descend puis remonte. 40 dégâts à tous ceux qui sont devant toi (4 blocs), projetés en l'air. Recharge 5 s."],
     ["26 damage, 2 blows a second. Each blow sweeps before you: those around your target take 60% of it.", "Right-click: the claw dips, then rises. 40 damage to all those before you (4 blocks), thrown into the air. Recharges in 5 s."], True)
_obj("korvath_hammer", "korvath", ["46 de dégâts, lent. Chaque coup ébranle le sol : 40 % aux ennemis à moins de 2,6 blocs de ta cible.", "Garde le clic droit une demi-seconde puis relâche : le marteau part à 18 blocs, 40 dégâts à ce qu'il touche, 20 autour, et revient.",
      "Dès qu'il est revenu, tu as 2 s pour un second clic droit : tu bondis, et ta chute frappe à 3,6 blocs (46 au centre), sans dégât de chute. Recharge 8 s."],
     ["46 damage, slow. Each blow shakes the ground: 40% to foes within 2.6 blocks of your target.", "Hold right-click half a second, then let go: the hammer flies 18 blocks, 40 damage to what it hits, 20 around, and comes back.",
      "As soon as it is back you have 2 s for a second right-click: you leap, and your landing strikes within 3.6 blocks (46 in the middle), with no fall damage. Recharges in 8 s."])
_obj("korvath_horn", "korvath", ["Clic droit : tu sonnes. Toi, les joueurs et tes bêtes à moins de 8 blocs gagnez 8 PV d'absorption pendant 8 s ; les ennemis à 5 blocs reculent d'environ deux blocs. Recharge 20 s."],
     ["Right-click: you sound it. You, players and your beasts within 8 blocks gain 8 HP of absorption for 8 s; foes within 5 blocks are pushed back about two blocks. Recharges in 20 s."])
_obj("ysmera_grimoire", "ysmera", ["Clic droit sur un ennemi en vue (22 blocs) : le livre s'ouvre, puis un rayon le frappe six fois en une seconde (9 chaque fois, magique). Un mur l'arrête. Pendant ce temps, tu prends 15 % de dégâts en moins.",
      "Accroupi, clic droit : un sceau s'allume sous trois ennemis au plus (12 blocs), puis la foudre tombe, 30 chacun. Recharge 9 s pour les deux.", "Avec Ars Nouveau, l'un ou l'autre coûte 35 de mana ; sans lui, rien."],
     ["Right-click on a foe in sight (22 blocks): the book opens, then a ray strikes six times in a second (9 each, magic). A wall stops it. Meanwhile you take 15% less damage.",
      "Sneak and right-click: a seal lights up under three foes at most (12 blocks), then lightning falls, 30 each. Recharges in 9 s for both.", "With Ars Nouveau, either costs 35 mana; without it, nothing."])
_obj("ysmera_bracelet", "ysmera", ["Clic droit : deux chaînes saisissent les deux ennemis les plus proches de ton regard (12 blocs). Ils ne bougent plus pendant 3 s, mais frappent encore ; 60 dégâts brisent la chaîne plus tôt.", "Un boss n'est pas arrêté : il marche 35 % moins vite. Recharge 12 s."],
     ["Right-click: two chains seize the two foes nearest to where you look (12 blocks). They cannot move for 3 s, but still strike; 60 damage breaks the chain sooner.", "A boss is not stopped: he walks 35% slower. Recharges in 12 s."])
_obj("legion_sword", "legion", ["48 de dégâts, 1,5 coup par seconde, un demi-bloc de portée en plus.", "Clic droit : la lame rougit puis s'abat. 60 dégâts à ceux qui sont devant toi, et un croissant de feu part à 12 blocs (40, il traverse les ennemis, un mur l'arrête). Recharge 5 s.",
      "Avec le Gantelet du dragon dans l'autre main : clic droit pour le souffle, accroupi et clic droit pour le croissant."],
     ["48 damage, 1.5 blows a second, half a block of extra reach.", "Right-click: the blade reddens, then falls. 60 damage to those before you, and a crescent of fire flies 12 blocks (40, it goes through foes, a wall stops it). Recharges in 5 s.",
      "With the Dragon Gauntlet in the other hand: right-click for the breath, sneak and right-click for the crescent."])
_obj("legion_dragon", "legion", ["À porter dans la main secondaire. Garde le clic droit : après un court instant, le dragon souffle jusqu'à 2 s (10 blocs, 7 dégâts huit fois au plus, et le feu). Relâche pour l'arrêter. Un mur l'arrête. Recharge 10 s.", "Si tu portes le Plastron du commandant, le dragon quitte ton épaule quand il est à ta main."],
     ["To wear in the off hand. Hold right-click: after a short moment the dragon breathes for up to 2 s (10 blocks, 7 damage eight times at most, and fire). Let go to stop it. A wall stops it. Recharges in 10 s.", "If you wear the Commander's Chestplate, the dragon leaves your shoulder when it is on your hand."])
_obj("khar_zuul_bow", "khar_zuul", ["Garde le clic droit une seconde entière, puis relâche : trois flèches partent ensemble et se courbent vers l'ennemi le plus proche de ton regard (36 blocs). 30 dégâts chacune. Sans ennemi, elles vont droit.", "Aucune munition. Puissance et Flamme fonctionnent. Recharge 3,5 s."],
     ["Hold right-click for a full second, then let go: three arrows leave together and bend towards the foe nearest to where you look (36 blocks). 30 damage each. With no foe, they fly straight.", "No ammunition. Power and Flame work. Recharges in 3.5 s."])
_obj("khar_zuul_heart", "khar_zuul", ["Garde le clic droit : un mur noir se dresse devant toi (120°) pendant 2 s et arrête jusqu'à 40 dégâts.", "Quand tu relâches, ou quand il est plein, il rend 60 % de ce qu'il a pris (24 au plus) à 4 blocs. S'il n'a rien arrêté, rien ne se passe. Recharge 18 s."],
     ["Hold right-click: a black wall stands before you (120°) for 2 s and stops up to 40 damage.", "When you let go, or when it is full, it gives back 60% of what it took (24 at most) within 4 blocks. If it stopped nothing, nothing happens. Recharges in 18 s."])

_MAT = {"thalven": ("thalven_geode", "Croissant", "Crescent", "argent lunaire", "lunar silver", "étoffe de jade et gemmes de sélénite", "jade cloth and selenite gems"),
        "korvath": ("korvath_ingot", "bourreau", "Executioner's", "sanguinite", "sanguinite", "écailles de Vesh et lingots de sanguinite", "Vesh scales and sanguinite ingots"),
        "ysmera": ("ysmera_sun", "éclipse", "Eclipse", "sélénite", "selenite", "étoffe de jade et pollen de jade", "jade cloth and jade pollen"),
        "legion": ("legion_scale", "commandant", "Commander's", "héliorite", "heliorite", "écailles de Vesh et lingots de sanguinite", "Vesh scales and sanguinite ingots"),
        "khar_zuul": ("khar_zuul_meteor", "roi déchu", "Fallen King's", "héliorite", "heliorite", "écailles de commandement et cœurs de Lava Golem", "Command Scales and Lava Golem hearts")}
_STAT = {"thalven": (62, 11), "korvath": (76, 12.5), "ysmera": (66, 11.5), "legion": (86, 14), "khar_zuul": (96, 15.5)}
_BONUS = {"thalven": ("Tenue complète, Pas du Croissant : quand l'ascension de la Griffe touche ou que l'Astrolabe pare un tir, Vitesse II pendant 4 s. Avec Ars Nouveau, chaque pièce donne 10 de mana et 5 % de régénération.",
                      "Full suit, Step of the Crescent: when the Claw's rise hits or the Astrolabe parries a shot, Speed II for 4 s. With Ars Nouveau, each piece gives 10 mana and 5% of regeneration."),
          "korvath": ("Tenue complète, Assise du bourreau : plus aucun coup ne te fait reculer. Elle protège un peu moins que l'héliorite, exprès.", "Full suit, Stance of the Executioner: no blow pushes you back any more. It protects a little less than heliorite, on purpose."),
          "ysmera": ("Tenue complète, Voile de l'éclipse : après un sort (grimoire, bracelet, ou un sort d'Ars Nouveau), la prochaine magie subie dans les 5 s perd 25 %. Repos 12 s. Avec Ars Nouveau, chaque pièce donne 20 de mana et 2,5 % de régénération.",
                     "Full suit, Veil of the Eclipse: after a spell (grimoire, bracelet, or an Ars Nouveau spell), the next magic you take within 5 s loses 25%. Rests 12 s. With Ars Nouveau, each piece gives 20 mana and 2.5% of regeneration."),
          "legion": ("Tenue complète, Riposte du commandant : 6 % de moins sur ce qui passe l'armure, et un croissant de l'Espadon qui touche rend le souffle du dragon 3 s plus tôt.", "Full suit, Riposte of the Commander: 6% less of what gets through the armour, and a crescent of the Greatsword that hits brings the dragon's breath back 3 s sooner."),
          "khar_zuul": ("Tenue complète, Seconde vie du roi : 12 % de moins sur ce qui passe l'armure ; quand ta vie descend sous 25 %, 8 PV d'absorption pendant 6 s, une fois toutes les 90 s.", "Full suit, Second Life of the King: 12% less of what gets through the armour; when your life falls under 25%, 8 HP of absorption for 6 s, once every 90 s.")}
for _s, (_m, _fr, _en, _bf, _be, _cf, _ce) in _MAT.items():
    _d, _r = _STAT[_s]
    _src = (_PASLA if _s == "khar_zuul" else (f"Laissé par {_FIN[_s][0]} : un à chaque victoire, et une chance sur quatre d'en avoir un second.", f"Left by {_FIN[_s][1]}: one at each victory, and one chance in four of a second."))
    page(_m, [_src[0], f"Une tenue en demande 11 : 2 pour le casque, 4 pour le torse, 3 pour les jambes, 2 pour les pieds. Il répare aussi les pièces de cette tenue."], [_src[1], "A suit takes 11: 2 for the helmet, 4 for the chest, 3 for the legs, 2 for the feet. It also repairs the pieces of that suit."])
    _pf = [f"{_d} d'armure pour la tenue, {str(_r).replace('.', ',')} de robustesse par pièce. Insensible au feu.", _BONUS[_s][0], f"Se fait à l'établi autour de la même pièce en {_bf}, avec {_cf}. Le nom, les enchantements et l'usure de la pièce de départ sont gardés."]
    _pe = [f"{_d} armour for the suit, {_r} toughness a piece. Fireproof.", _BONUS[_s][1], f"Made at the crafting table around the same piece in {_be}, with {_ce}. The name, enchantments and wear of the starting piece are kept."]
    if _s == "khar_zuul": _pf.append(_PASLA[0]); _pe.append(_PASLA[1])
    for _k in _SLOTS: page(f"{_s}_{_k}", _pf, _pe)

page("astrolabe_des_routes_perdues", [
    "Donné par Thalven à ceux qui l'ont libéré. Accroupi, clic droit : il retient l'endroit où tu te tiens.",
    "Clic droit : vision nocturne 60 s et chute lente 15 s ; dans le monde du lieu retenu, une flèche et la distance t'y ramènent. Une fois par minute.",
    "Chaque lecture lève aussi un croissant devant toi pendant une seconde et demie : il arrête le premier projectile venu de face. Recharge 12 s. Insensible au feu."],
    ["Given by Thalven to those who freed him. Sneak and right-click: it remembers where you stand.",
     "Right-click: night vision for 60 s and slow falling for 15 s; in the world of the remembered place, an arrow and the distance lead you back. Once a minute.",
     "Each reading also raises a crescent before you for a second and a half: it stops the first shot from the front. Recharges in 12 s. Fireproof."])
