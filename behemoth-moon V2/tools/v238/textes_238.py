# v2.38.0 - Alexandre's message of 23/12 (18:46): the Lord speaks before the fight, the heritages' new strength, the bow, the bracelet at the wrist, the auras
_H = "behemothmoon.heritage."; _D = "dialogue.behemothmoon.chef_des_legions."
NAMES.update({
    # what he says, in the chat
    _D + "accueil": ("Tu viens pour les Séléniens. Parle, puisque tu es là.", "You come for the Selenians. Speak, since you are here."),
    _D + "aide": ("Ton aide ne leur sert à rien. Tu retardes leur chute, tu ne l'empêches pas.", "Your help is no use to them. You delay their fall, you do not prevent it."),
    _D + "cherche": ("Nous sommes venus chercher quelque chose. Si ce n'est pas moi qui le trouve, un autre le trouvera.", "We came here for something. If I am not the one who finds it, another will."),
    _D + "autre": ("Prends-le comme une menace. Mieux vaut que ce soit moi qu'un autre.", "Take it as a threat. Better me than another."),
    _D + "pas_encore": ("Pas encore. Il te reste à vaincre : %s. Reviens ensuite.", "Not yet. You still have to defeat: %s. Come back then."),
    _D + "echec": ("Je ne peux pas échouer.", "I cannot fail."),
    _D + "fin": ("Plutôt mourir que d'avouer à mon père que je n'ai pas réussi.", "I would rather die than tell my father that I failed."),
    # what one answers
    "behemothmoon.chef.choix.aide": ("J'aide les Séléniens.", "I am helping the Selenians."), "behemothmoon.chef.choix.cherche": ("Qu'êtes-vous venus faire ici ?", "Why did you come here?"),
    "behemothmoon.chef.choix.autre": ("Un autre ? C'est une menace ?", "Another? Is that a threat?"), "behemothmoon.chef.choix.combat": ("Je suis venu te battre.", "I came to fight you."),
    "behemothmoon.chef.choix.adieu": ("Je m'en vais.", "I am leaving."), "behemothmoon.chef.creatif": ("Passe en mode survie pour l'affronter.", "Switch to survival mode to fight him."),
    # the spoils in JEI
    "behemothmoon.butin_boss": ("Butin des boss", "Boss Spoils"), "behemothmoon.butin_boss.chance": ("Chance : %s", "Chance: %s"), "behemothmoon.butin_boss.joueur": ("À chaque victoire d'un joueur", "At each victory of a player"),
    "behemothmoon.butin_boss.encore": ("un de plus", "one more"), "behemothmoon.butin_boss.une_fois": ("une fois", "once"),
    # refusals and hints
    _H + "refus.cible": ("Personne à portée devant toi.", "No one within reach before you."), _H + "refus.fleche": ("Il te faut une flèche : n'importe laquelle.", "You need an arrow: any arrow."),
    _H + "rage": ("Rage du bourreau : +%s %% à ta prochaine compétence", "Executioner's rage: +%s%% to your next power"), _H + "vie": ("La mort t'a manqué. Relève-toi, roi déchu.", "Death missed you. Rise, fallen king."),
    _H + "poignet": ("Bracelet au poignet : clic droit sur une créature pour l'enchaîner.", "Bracelet on your wrist: right-click a creature to chain it."), _H + "poignet.plein": ("Aucun emplacement de bracelet libre.", "No free bracelet slot."),
    _H + "chaines": ("Les chaînes reviennent dans %s s.", "The chains are back in %s s."),
    # the suits: each its trade
    _H + "tenue.thalven": ("Tenue complète : Pas du Croissant (vitesse)", "Full suit: Step of the Crescent (speed)"), _H + "tenue.thalven.a": ("+25 % de vitesse, monte un bloc sans sauter", "+25% speed, steps over a block"),
    _H + "tenue.thalven.b": ("Aucun dégât de chute", "No fall damage"), _H + "tenue.thalven.c": ("Griffe et Astrolabe 30 % plus tôt, Vitesse II quand ils réussissent", "Claw and Astrolabe 30% sooner, Speed II when they succeed"),
    _H + "tenue.korvath": ("Tenue complète : Assise du bourreau (résistance)", "Full suit: Stance of the Executioner (endurance)"), _H + "tenue.korvath.a": ("+10 cœurs, aucun coup ne te fait reculer", "+10 hearts, no blow pushes you back"),
    _H + "tenue.korvath.b": ("Chaque coup reçu : +10 % à ta prochaine compétence (50 % au plus)", "Each blow taken: +10% to your next power (50% at most)"), _H + "tenue.korvath.c": ("Marteau et Cor 20 % plus tôt", "Hammer and Horn 20% sooner"),
    _H + "tenue.ysmera": ("Tenue complète : Voile de l'éclipse (magie)", "Full suit: Veil of the Eclipse (magic)"), _H + "tenue.ysmera.a": ("Magie subie : moitié moins", "Magic taken: half of it"),
    _H + "tenue.ysmera.b": ("Grimoire et Bracelet te soignent (5 % des dégâts)", "Grimoire and Bracelet heal you (5% of the damage)"), _H + "tenue.ysmera.c": ("Ils reviennent 40 % plus tôt ; plus de mana par pièce", "They are back 40% sooner; more mana from each piece"),
    _H + "tenue.legion": ("Tenue complète : Riposte du commandant (attaque)", "Full suit: Riposte of the Commander (attack)"), _H + "tenue.legion.a": ("+25 % de dégâts, +15 % de vitesse d'attaque", "+25% damage, +15% attack speed"),
    _H + "tenue.legion.b": ("Feu et lave sans effet ; qui te frappe brûle", "Fire and lava do nothing; who strikes you burns"), _H + "tenue.legion.c": ("Espadon et Dragon 30 % plus tôt ; 10 % de dégâts en moins", "Greatsword and Dragon 30% sooner; 10% less damage taken"),
    _H + "tenue.khar_zuul": ("Tenue complète : Seconde vie du roi (domination)", "Full suit: Second Life of the King (dominion)"), _H + "tenue.khar_zuul.a": ("+10 cœurs, 25 % de dégâts en moins", "+10 hearts, 25% less damage taken"),
    _H + "tenue.khar_zuul.b": ("Compétences +40 %, et elles te soignent", "Powers +40%, and they heal you"), _H + "tenue.khar_zuul.c": ("Un coup mortel te relève à mi-vie (toutes les 3 min)", "A deadly blow raises you at half life (every 3 min)"),
    # weapons and relics
    _H + "thalven_claw.b": ("Clic droit : la griffe remonte, 340 dégâts (5 s)", "Right-click: the claw rises, 340 damage (5 s)"),
    _H + "korvath_hammer.b": ("Clic droit maintenu puis relâché : lancer, 340 dégâts, 18 blocs (8 s)", "Hold right-click, let go: throw, 340 damage, 18 blocks (8 s)"), _H + "korvath_hammer.c": ("Clic droit dès qu'il revient : bond, 380 dégâts", "Right-click as it comes back: leap, 380 damage"),
    _H + "korvath_horn.b": ("Clic droit : 20 PV d'absorption et Force II, 15 s, pour toi et tes alliés", "Right-click: 20 HP of absorption and Strength II, 15 s, for you and your allies"), _H + "korvath_horn.c": ("Les ennemis proches : 120 dégâts, repoussés (20 s)", "Foes nearby: 120 damage, pushed back (20 s)"),
    _H + "ysmera_grimoire.b": ("Clic droit : rayon sur la créature visée, 350 dégâts, 28 blocs (9 s)", "Right-click: ray on the creature you aim at, 350 damage, 28 blocks (9 s)"), _H + "ysmera_grimoire.c": ("Accroupi : trois éclairs de 260 dégâts, 16 blocs", "Sneaking: three bolts of 260 damage, 16 blocks"),
    _H + "ysmera_bracelet.b": ("À porter dans un emplacement de bracelet (clic droit pour l'enfiler)", "Wear it in a bracelet slot (right-click to put it on)"), _H + "ysmera_bracelet.c": ("Clic droit sur une créature : enchaînée 5 s, 200 dégâts, 16 blocs (10 s)", "Right-click a creature: chained 5 s, 200 damage, 16 blocks (10 s)"),
    _H + "ysmera_bracelet.d": ("Un boss est ralenti de moitié", "A boss is slowed by half"),
    _H + "legion_sword.b": ("Clic droit : coupe de feu, 340 dégâts, et croissant, 240 à 18 blocs (5 s)", "Right-click: fire cut, 340 damage, and crescent, 240 at 18 blocks (5 s)"),
    _H + "legion_dragon.b": ("Clic droit maintenu : souffle de feu, 18 blocs, 5 s, 390 dégâts (10 s)", "Hold right-click: breath of fire, 18 blocks, 5 s, 390 damage (10 s)"),
    _H + "khar_zuul_bow.a": ("Tire n'importe quelle flèche, sans recharge", "Shoots any arrow, no recharge"), _H + "khar_zuul_bow.b": ("Une grande flèche qui se divise en trois : 3 × 60 dégâts", "One great arrow that splits into three: 3 × 60 damage"),
    _H + "khar_zuul_bow.c": ("Elles suivent la créature visée ; l'effet de la flèche est gardé", "They follow the creature you aim at; the arrow keeps its effect"),
    _H + "khar_zuul_heart.b": ("Clic droit maintenu : arrête 250 dégâts, 5 s", "Hold right-click: stops 250 damage, 5 s"), _H + "khar_zuul_heart.c": ("Relâche : il frappe à 8 blocs, 150 à 450 dégâts, et te soigne (12 s)", "Let go: it strikes within 8 blocks, 150 to 450 damage, and heals you (12 s)")})
for _k in ("refus.bouche", "tenue.reste"): NAMES.pop(_H + _k, None)

_fin = lambda i, n: (JEI[i][0].split("|")[-1], JEI[i][1].split("|")[-1]) if n else ("", "")
_TOUS = ("Elle touche tout le monde : monstres, bêtes, boss et joueurs (un cinquième des dégâts contre un joueur). Seuls tes animaux, ta monture et ton équipe sont épargnés.", "It strikes anyone: monsters, beasts, bosses and players (a fifth of the damage against a player). Only your own animals, your mount and your team are spared.")


def _o(i, fr, en, tous=True):
    a, b = _fin(i, True); page(i, fr + ([_TOUS[0]] if tous else []) + [a], en + ([_TOUS[1]] if tous else []) + [b])


_o("thalven_claw", ["26 de dégâts, 2 coups par seconde. Chaque coup balaie devant toi : ceux qui entourent ta cible en prennent 60 %.", "Clic droit : la griffe descend puis remonte. 340 dégâts à tous ceux qui sont devant toi (5 blocs), projetés en l'air. Recharge 5 s, 3,5 s avec la tenue du Croissant."],
   ["26 damage, 2 blows a second. Each blow sweeps before you: those around your target take 60% of it.", "Right-click: the claw dips, then rises. 340 damage to all those before you (5 blocks), thrown into the air. Recharges in 5 s, 3.5 s with the Crescent suit."])
_o("korvath_hammer", ["46 de dégâts, lent. Chaque coup ébranle le sol : 40 % à ce qui est à moins de 2,6 blocs de ta cible.", "Garde le clic droit une demi-seconde puis relâche : le marteau part à 18 blocs, 340 dégâts à ce qu'il touche, 140 autour, et revient.", "Dès qu'il est revenu, tu as 2 s pour un second clic droit : tu bondis, et ta chute frappe à 5 blocs (380 au centre), sans dégât de chute. Recharge 8 s, 6,4 s avec la tenue du bourreau."],
   ["46 damage, slow. Each blow shakes the ground: 40% to what is within 2.6 blocks of your target.", "Hold right-click half a second, then let go: the hammer flies 18 blocks, 340 damage to what it hits, 140 around, and comes back.", "As soon as it is back you have 2 s for a second right-click: you leap, and your landing strikes within 5 blocks (380 in the middle), with no fall damage. Recharges in 8 s, 6.4 s with the Executioner's suit."])
_o("korvath_horn", ["Clic droit : tu sonnes. Toi, les joueurs et tes bêtes à moins de 10 blocs gagnez 20 PV d'absorption et Force II pendant 15 s.", "Les ennemis à 10 blocs prennent 120 dégâts et reculent. Recharge 20 s, 16 s avec la tenue du bourreau."],
   ["Right-click: you sound it. You, players and your beasts within 10 blocks gain 20 HP of absorption and Strength II for 15 s.", "Foes within 10 blocks take 120 damage and are pushed back. Recharges in 20 s, 16 s with the Executioner's suit."], False)
_o("ysmera_grimoire", ["Clic droit sur une créature en vue (28 blocs) : le livre s'ouvre, puis un rayon la frappe six fois en une seconde, 58 chaque fois, soit 350 (magie). Un mur l'arrête. Pendant ce temps, tu prends 15 % de dégâts en moins.", "Accroupi, clic droit : un sceau s'allume sous trois créatures (16 blocs), celle que tu regardes d'abord, puis la foudre tombe, 260 chacune. Recharge 9 s pour les deux, 5,4 s avec la tenue de l'éclipse.", "Avec Ars Nouveau, l'un ou l'autre coûte 35 de mana ; sans lui, rien."],
   ["Right-click on a creature in sight (28 blocks): the book opens, then a ray strikes it six times in a second, 58 each time, 350 in all (magic). A wall stops it. Meanwhile you take 15% less damage.", "Sneak and right-click: a seal lights up under three creatures (16 blocks), the one you look at first, then lightning falls, 260 each. Recharges in 9 s for both, 5.4 s with the Eclipse suit.", "With Ars Nouveau, either costs 35 mana; without it, nothing."])
_o("ysmera_bracelet", ["À porter au poignet : mets-le dans un emplacement de bracelet de ton inventaire, ou fais un clic droit en le tenant. On le voit sur ton bras.", "Porté, un clic droit sur une créature (16 blocs) lui met les chaînes d'Ysmera : elle ne bouge plus pendant 5 s et perd 50 PV par seconde, 200 en tout. Un boss n'est pas arrêté, il est ralenti de moitié.",
      "La main peut être vide ou tenir une arme ; pour une bête paisible, elle doit être vide. Les villageois commercent toujours. Recharge 10 s, 6 s avec la tenue de l'éclipse : le bracelet s'affiche à côté de ta barre d'objets tant qu'il se recharge.", "Sans le mod Curios, il s'utilise depuis la main : clic droit, deux créatures enchaînées."],
   ["To wear on the wrist: put it in a bracelet slot of your inventory, or right-click while holding it. It shows on your arm.", "Once worn, a right-click on a creature (16 blocks) puts Ysmera's chains on it: it cannot move for 5 s and loses 50 HP a second, 200 in all. A boss is not stopped, he is slowed by half.",
    "Your hand may be empty or hold a weapon; for a peaceful beast it must be empty. Villagers always trade. Recharges in 10 s, 6 s with the Eclipse suit: the bracelet shows beside your hotbar while it recharges.", "Without the Curios mod, it works from the hand: right-click, two creatures chained."])
_o("legion_sword", ["48 de dégâts, 1,5 coup par seconde, un demi-bloc de portée en plus.", "Clic droit : la lame rougit puis s'abat. 340 dégâts à ceux qui sont devant toi, et un croissant de feu part à 18 blocs (240, il traverse les créatures, un mur l'arrête). Recharge 5 s, 3,5 s avec la tenue du commandant.", "Avec le Gantelet du dragon dans l'autre main : clic droit pour le souffle, accroupi et clic droit pour le croissant."],
   ["48 damage, 1.5 blows a second, half a block of extra reach.", "Right-click: the blade reddens, then falls. 340 damage to those before you, and a crescent of fire flies 18 blocks (240, it goes through creatures, a wall stops it). Recharges in 5 s, 3.5 s with the Commander's suit.", "With the Dragon Gauntlet in the other hand: right-click for the breath, sneak and right-click for the crescent."])
_o("legion_dragon", ["À porter dans la main secondaire. Garde le clic droit : le dragon souffle jusqu'à 5 s, à 18 blocs. 17 dégâts cinq fois par seconde, 390 en tout, et le feu. Relâche pour l'arrêter. Un mur l'arrête. Recharge 10 s, 7 s avec la tenue du commandant.", "Si tu portes le Plastron du commandant, le dragon quitte ton épaule quand il est à ta main."],
   ["To wear in the off hand. Hold right-click: the dragon breathes for up to 5 s, 18 blocks far. 17 damage five times a second, 390 in all, and fire. Let go to stop it. A wall stops it. Recharges in 10 s, 7 s with the Commander's suit.", "If you wear the Commander's Chestplate, the dragon leaves your shoulder when it is on your hand."])
_o("khar_zuul_bow", ["Il tire n'importe quelle flèche de ton inventaire, sans recharge. Bandé à fond (1 s), il lance une grande flèche qui se divise en trois après 7 blocs : 60 dégâts chacune, 180 en tout ; de plus près, la grande flèche fait les 180 d'un coup.",
      "Les trois se courbent vers la créature la plus proche de ton regard (60 blocs). Une flèche à effet ou spectrale garde son effet. Puissance, Flamme et Infinité fonctionnent. Un tir relâché plus tôt part moins fort."],
   ["It shoots any arrow of your inventory, with no recharge. Fully drawn (1 s), it looses one great arrow that splits into three after 7 blocks: 60 damage each, 180 in all; closer than that, the great arrow does the 180 at once.",
    "The three bend towards the creature nearest to where you look (60 blocks). A tipped or spectral arrow keeps its effect. Power, Flame and Infinity work. A shot let go sooner is weaker."])
_o("khar_zuul_heart", ["Garde le clic droit : un mur noir se dresse autour de toi (200°) pendant 5 s et arrête jusqu'à 250 dégâts. Rien ne te pousse.", "Quand tu relâches, ou quand il est plein, le cœur bat : 150 dégâts à 8 blocs, plus une fois et demie ce qu'il a pris (450 au plus), et il te rend un quart de ce qu'il a arrêté en vie (20 PV au plus). Recharge 12 s, 8,4 s avec la tenue du roi déchu."],
   ["Hold right-click: a black wall stands around you (200°) for 5 s and stops up to 250 damage. Nothing pushes you.", "When you let go, or when it is full, the heart beats: 150 damage within 8 blocks, plus one and a half times what it took (450 at most), and it gives you back a quarter of what it stopped as health (20 HP at most). Recharges in 12 s, 8.4 s with the Fallen King's suit."])

_S = {"thalven": (62, 11, "la vitesse", "speed", "Tenue complète, Pas du Croissant : 25 % de vitesse en plus, tu montes un bloc sans sauter, et aucune chute ne te blesse. Griffe et Astrolabe reviennent 30 % plus tôt ; quand l'ascension touche ou que l'Astrolabe pare, Vitesse II pendant 4 s. Avec Ars Nouveau, chaque pièce donne 10 de mana et 5 % de régénération.",
                  "Full suit, Step of the Crescent: 25% more speed, you step over a block, and no fall hurts you. Claw and Astrolabe are back 30% sooner; when the rise hits or the Astrolabe parries, Speed II for 4 s. With Ars Nouveau, each piece gives 10 mana and 5% of regeneration.",
                  "Des cristaux tournent autour de toi, une lune se lève dans ton dos, et tes pas laissent des croissants.", "Crystals turn about you, a moon rises at your back, and your steps leave crescents."),
      "korvath": (76, 12.5, "la résistance", "endurance", "Tenue complète, Assise du bourreau : 10 cœurs de plus, et plus aucun coup ne te fait reculer. Chaque coup reçu donne 10 % de force à ta prochaine compétence, 50 % au plus, pendant 10 s. Marteau et Cor reviennent 20 % plus tôt.",
                  "Full suit, Stance of the Executioner: 10 more hearts, and no blow pushes you back any more. Each blow you take adds 10% to your next power, 50% at most, for 10 s. Hammer and Horn are back 20% sooner.",
                  "Le sol se fend et rougeoie sous toi, le trident du bourreau brûle dressé dans ton dos, tes épaules sont en feu.", "The ground splits and glows under you, the Executioner's trident stands burning at your back, your shoulders are on fire."),
      "ysmera": (66, 11.5, "la magie", "magic", "Tenue complète, Voile de l'éclipse : la magie te fait moitié moins de dégâts. Grimoire et Bracelet te rendent 5 % de leurs dégâts en vie et reviennent 40 % plus tôt. Chaque pièce donne 60 de mana et 10 % de régénération avec Ars Nouveau, 100 de mana et 8 % de puissance des sorts avec Iron's Spells.",
                 "Full suit, Veil of the Eclipse: magic does you half its damage. Grimoire and Bracelet give you back 5% of their damage as health and are back 40% sooner. Each piece gives 60 mana and 10% of regeneration with Ars Nouveau, 100 mana and 8% spell power with Iron's Spells.",
                 "Son soleil tourne dans ton dos, trois fils de sang t'entourent, tes pas laissent des sceaux.", "Her sun turns at your back, three threads of blood surround you, your steps leave seals."),
      "legion": (95, 16, "l'attaque", "attack", "Tenue complète, Riposte du commandant : 25 % de dégâts en plus, 15 % de vitesse d'attaque, 10 % de dégâts subis en moins. Le feu et la lave ne te font rien, et qui te frappe de près prend feu. Espadon et Dragon reviennent 30 % plus tôt ; un croissant qui touche rend le souffle encore 3 s plus tôt.",
                 "Full suit, Riposte of the Commander: 25% more damage, 15% attack speed, 10% less damage taken. Fire and lava do nothing to you, and who strikes you up close catches fire. Greatsword and Dragon are back 30% sooner; a crescent that hits brings the breath back 3 s sooner still.",
                 "Tes épaules, ton dos et ton casque sont en feu, et chacun de tes pas s'enflamme.", "Your shoulders, your back and your helm are on fire, and each of your steps bursts into flame."),
      "khar_zuul": (107, 18, "la domination", "dominion", "Tenue complète, Seconde vie du roi : 10 cœurs de plus, 15 % de dégâts en plus, 25 % de dégâts subis en moins. Toutes les compétences d'héritage frappent environ 40 % plus fort et te rendent 3 % de leurs dégâts en vie. Un coup mortel ne te tue pas : tu te relèves à la moitié de ta vie et tout ce qui te menace à 8 blocs prend 300 dégâts. Une fois toutes les 3 minutes.",
                    "Full suit, Second Life of the King: 10 more hearts, 15% more damage, 25% less damage taken. Every heritage power strikes about 40% harder and gives you back 3% of its damage as health. A deadly blow does not kill you: you rise at half your life and everything that threatens you within 8 blocks takes 300 damage. Once every 3 minutes.",
                    "Un soleil noir se lève derrière ta tête, des éclats d'un monde perdu tournent autour de toi, et le sol s'assombrit sous tes pas.", "A black sun rises behind your head, shards of a lost world turn about you, and the ground darkens under your steps.")}
for _s, (_d, _r, _m, _me, _bf, _be, _af, _ae) in _S.items():
    for _k in ("helmet", "chestplate", "leggings", "boots"):
        _a, _b = JEI[f"{_s}_{_k}"][0].split("|"), JEI[f"{_s}_{_k}"][1].split("|")
        page(f"{_s}_{_k}", [f"Sa spécialité : {_m}. {_d} d'armure pour la tenue, {str(_r).replace('.', ',')} de robustesse par pièce. Insensible au feu. L'armure n'est plus plafonnée à 30 : chaque point compte.", _bf, _af + " (« heritage_auras » dans la configuration, pour les couper.)"] + _a[2:], [f"Its speciality: {_me}. {_d} armour for the suit, {_r} toughness a piece. Fireproof. Armour is no longer capped at 30: every point counts.", _be, _ae + " (\"heritage_auras\" in the configuration turns them off.)"] + _b[2:])

page("veille_du_chef", ["Le Chef des Légions s'y tient debout, les mains sur son espadon. Il ne s'éveille pas quand on approche : clic droit sur lui pour lui parler. Ses paroles s'affichent dans le chat, tes réponses dans un petit menu.",
                        "« Je suis venu te battre » lance le combat, comme un premier coup. Il refuse, même en créatif, tant que tu n'as pas libéré Thalven et vaincu Korvath et Ysmera (leurs trois succès), et te dit qui il te reste à vaincre. Jusque-là, rien ne le blesse.",
                        "Vaincu, la pierre s'éteint sept jours, puis il revient. Un bloc de sanguinite brûlé dessus (clic droit) la rallume tout de suite. Incassable en survie."],
     ["The Lord of the Legions stands on it, his hands on his greatsword. He does not wake when you come near: right-click him to speak to him. His words show in the chat, your answers in a small menu.",
      "\"I came to fight you\" begins the fight, as a first blow does. He refuses, even in creative, until you have freed Thalven and beaten Korvath and Ysmera (their three advancements), and tells you whom you still have to defeat. Until then nothing hurts him.",
      "Once he is beaten the stone goes out for seven days, then he returns. A block of sanguinite burnt on it (right-click) lights it again at once. Unbreakable in survival."])


def _r(i, *pairs):
    f, e = JEI[i]
    for a, b, c, d in pairs:
        assert a in f, (i, a); assert c in e, (i, c); f, e = f.replace(a, b), e.replace(c, d)
    JEI[i] = (f, e)


_P = (" Toutes les chances sont dans la page « Butin des boss ».", " All the chances are on the \"Boss Spoils\" page.")
_r("korvath_spawn_egg", (", 3 à 5 héliorites", "", ", 3 to 5 heliorite", "")); _r("ysmera_spawn_egg", (", 5 à 8 héliorites", "", ", 5 to 8 heliorite", "")); _r("thalven_spawn_egg", (", 6 à 10 héliorites", "", ", 6 to 10 heliorite", ""), ("le Chef des Légions ne se montre pas", "le Chef des Légions refuse le combat", "the Lord of the Legions does not show himself", "the Lord of the Legions refuses to fight"))
_r("chef_des_legions_spawn_egg", ("12 à 18 héliorites", "3 à 6 héliorites", "12 to 18 heliorite", "3 to 6 heliorite"))
for _i in ("korvath_spawn_egg", "ysmera_spawn_egg", "thalven_spawn_egg", "chef_des_legions_spawn_egg"): JEI[_i] = (JEI[_i][0] + _P[0], JEI[_i][1] + _P[1])
_f, _e = JEI["chef_des_legions_spawn_egg"]; _f, _e = _f.split("|"), _e.split("|")
_f[0] = "Le Chef des Légions, celui qui a fait tomber Thalven. Il veille debout sur sa pierre, les mains sur son espadon. Clic droit : on lui parle, puis on lance le combat. Sur sa pierre, il n'affronte que ceux qui ont déjà libéré Thalven et vaincu Korvath et Ysmera ; posé par son œuf, il se bat avec tout le monde."
_e[0] = "The Lord of the Legions, the one who brought Thalven down. He keeps vigil standing on his stone, his hands on his greatsword. Right-click: you speak to him, then you begin the fight. On his stone he only faces those who have already freed Thalven and beaten Korvath and Ysmera; set down by his egg, he fights anyone."
JEI["chef_des_legions_spawn_egg"] = ("|".join(_f), "|".join(_e))
_c = NAMES["behemothmoon.chronicles.legion.p5"]; _a, _b = "leur Chef ne se montre pas : sa pierre reste vide.", "leur Chef refuse le combat : il attend debout sur sa pierre, et l'on peut lui parler."
_g, _h = "their Chief does not show himself: his stone stays empty.", "their Chief refuses to fight: he waits standing on his stone, and one may speak to him."
assert _a in _c[0] and _g in _c[1]; NAMES["behemothmoon.chronicles.legion.p5"] = (_c[0].replace(_a, _b), _c[1].replace(_g, _h))
