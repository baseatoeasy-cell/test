lines("thalven", ("Thalven", "Thalven"), {
    "reveil": ("Qui est là ? Remonte. Remonte tant que tu peux.", "Who is there? Go back up. Go back up while you can."),
    "defi": ("Recule. Je reconnais encore ton visage. Ça ne durera pas.", "Step back. I can still make out your face. It won't last."),
    "resonance": ("Cette griffe… je ne peux plus la retenir !", "This claw… I can't hold it back!"),
    "eclipse": ("Je connais encore un chemin. Regarde ma main.", "I still know a way out. Watch my hand."),
    "onde": ("Entre les deux traits d'or ! Vite !", "Between the two golden lines! Hurry!"),
    "retour": ("Ma main…", "My hand…"),
    "liberte": ("Je la sens de nouveau.", "I can feel it again."),
    "don": ("Tiens. Cet astrolabe m'a toujours ramené chez moi.", "Here. This astrolabe always led me home."),
    "parole0": ("Nous dessinions les étoiles sur les voiles de nos bateaux. Même sous terre, je les voyais quand je fermais les yeux.", "We painted stars on our sails. Even down here, I could see them with my eyes closed."),
    "parole1": ("Le Chef des Légions m'a vaincu. J'ai eu si peur de blesser les miens que j'ai laissé la roche se refermer sur moi.", "The Lord of the Legions defeated me. I was so afraid of hurting my people that I let the stone close over me."),
    "parole2": ("Si tu croises un éclaireur du Croissant, dis-lui que je sais encore lire les étoiles. Il comprendra.", "If you meet a Crescent scout, tell them I can still read the stars. They'll understand."),
    "soin": ("Oui. Bois. Tiens debout.", "Yes. Drink. Stay on your feet."),
    "fuite": ("C'est ça. Cours. Ne te retourne pas.", "That's it. Run. Don't look back."),
    "bouclier": ("Ton bouclier ne tiendra pas. Bouge !", "Your shield won't hold. Move!"),
    "val": ("Un soldat du Val, jusqu'ici… Ilun ne nous a donc pas oubliés.", "A soldier of the Vale, down here… So Ilun has not forgotten us."),
    "mort": ("Non. Pas encore un.", "No. Not another one."),
    "fin": ("Continue ! J'y suis presque !", "Keep going! I am almost there!")})
NAMES.update({
    "behemothmoon.locate.thalven.found": ("Sanctuaire de Thalven : l'escalier est en %s, à %s blocs. Suis la flèche.", "Thalven's sanctuary: the stair is at %s, %s blocks away. Follow the arrow."),
    "entity.behemothmoon.thalven": ("Thalven, ancien chef du Croissant", "Thalven, Former Leader of the Crescent"), "entity.behemothmoon.thalven_voyageur": ("Thalven", "Thalven"), "item.behemothmoon.thalven_spawn_egg": ("Œuf d'apparition : Thalven", "Thalven Spawn Egg"),
    "behemothmoon.thalven.phase1": ("Thalven  ·  Le chef déchu", "Thalven  ·  The Fallen Chief"), "behemothmoon.thalven.phase2": ("Thalven  ·  La résonance maudite", "Thalven  ·  Cursed Resonance"), "behemothmoon.thalven.phase3": ("Thalven  ·  L'éclipse intérieure", "Thalven  ·  The Eclipse Within"),
    "block.behemothmoon.veille_de_thalven": ("Pierre de veille de Thalven", "Thalven's Vigil Stone"), "behemothmoon.veille.libre": ("La pierre est froide. Plus rien n'y est retenu.", "The stone is cold. Nothing is held here any more."),
    "item.behemothmoon.astrolabe_des_routes_perdues": ("Astrolabe des routes perdues", "Astrolabe of Lost Paths"),
    "item.behemothmoon.astrolabe_des_routes_perdues.hint": ("Accroupi, clic droit : il retient ce lieu.", "Sneak, right-click: it remembers this place."),
    "item.behemothmoon.astrolabe_des_routes_perdues.hint2": ("Clic droit : il t'y ramène. Vision nocturne 60 s, chute lente 15 s.", "Right-click: it leads you back. Night vision 60 s, slow falling 15 s."),
    "behemothmoon.astrolabe.garde": ("L'astrolabe retient ce lieu : %s  %s  %s", "The astrolabe remembers this place: %s  %s  %s"), "behemothmoon.astrolabe.route": ("L'astrolabe se souvient du chemin.", "The astrolabe remembers the way."),
    "behemothmoon.astrolabe.ailleurs": ("Le lieu qu'il retient est dans un autre monde. Tu es en %s  %s  %s", "The place it remembers is in another world. You are at %s  %s  %s"), "behemothmoon.astrolabe.vide": ("Il ne retient encore aucun lieu. Tu es en %s  %s  %s", "It remembers no place yet. You are at %s  %s  %s"),
    "behemothmoon.cap.9": ("Vers ton foyer", "To your home"),
    "advancements.behemothmoon.thalven.title": ("Rendu aux étoiles", "Given Back to the Stars"), "advancements.behemothmoon.thalven.description": ("Libérer Thalven, sous une île du Croissant", "Free Thalven, under an isle of the Crescent")})
page("thalven_spawn_egg", [
    "Thalven menait le Peuple du Croissant. Vaincu par le Chef des Légions, il a laissé la roche se refermer sur lui pour ne blesser aucun des siens. Il dort dans un sanctuaire, sous une île des Mers de Régolithe : quatre piliers brisés en surface marquent l'escalier. La Carte des ruines (dernier échange du Cartographe, au rang Maître) y mène.",
    "Il s'éveille quand un joueur approche à moins de 11 blocs. Trois phases : le chef déchu, la résonance maudite à 60 % de sa vie (+16 %), l'éclipse intérieure à 30 % (+32 %). Il ne s'en prend qu'aux joueurs et à qui le frappe ; jamais aux gens du Croissant. Il ne casse ni coffre ni bloc qui contient quelque chose.",
    "La griffe : balayage, griffe qui remonte et lance en l'air (brise un bouclier), faille d'améthyste sur 14 blocs devant lui (un pas de côté suffit), bond avec onde à l'arrivée. Caché derrière un mur ? Il l'ouvre. Loin de lui ? Des fils de lumière te tirent ; un mur les coupe.",
    "Trois géodes tombent sur des marques qui ne bougent plus une fois tracées (0,85 s). L'égide lunaire arrête tout ce qui vient de face pendant 1 s : contourne-le. Dès 60 %, le croissant part à hauteur de tête (accroupis-toi) et revient au ras du sol (saute).",
    "À 30 % : cinq lances en éventail, la charge, et la double onde. Elle balaie toute la salle ; sa main libre te montre l'issue : place-toi entre les deux traits d'or, d'abord à sa gauche, puis à sa droite.",
    "Vaincu, il est libéré : le voyageur qu'il était se relève et reste là. Clic droit : il donne une fois son Astrolabe à chacun de ceux qui l'ont affronté, puis il parle. 1 000 PV dont 33 % de chaque coup se perdent, 24 d'armure, 92 de dégâts à la base. Butin : 24 à 32 cristaux du Croissant, 6 à 10 héliorites, 8 à 12 lingots de Béhémoth, argent lunaire, sélénite, une Géode du Croissant (parfois deux), une fois sur quatre sa Griffe, 2 200 à 2 600 XP. Aucune autre créature hostile n'entre dans sa salle ni dans son escalier. Sans lui, le Chef des Légions ne se montre pas."],
    ["Thalven led the People of the Crescent. Beaten by the Lord of the Legions, he let the stone close over him so as to hurt none of his own. He sleeps in a sanctuary under an isle of the Regolith Seas: four broken pillars at the surface mark the stair. The Chart of the Ruins (the Cartographer's last trade, at Master rank) leads there.",
     "He wakes when a player comes within 11 blocks. Three phases: the fallen chief, the cursed resonance at 60% of his life (+16%), the eclipse within at 30% (+32%). He only goes for players and whoever strikes him; never for the people of the Crescent. He breaks no chest, nor any block that holds something.",
     "The claw: a sweep, a rising claw that throws you up (it breaks a shield), an amethyst rift 14 blocks long ahead of him (one step aside is enough), a leap with a wave as he lands. Hidden behind a wall? He opens it. Far from him? Threads of light pull you in; a wall cuts them.",
     "Three geodes fall on marks that no longer move once drawn (0.85 s). The moon's aegis stops everything that comes from the front for 1 s: go round him. From 60%, the crescent leaves at head height (crouch) and comes back along the ground (jump).",
     "At 30%: five lances in a fan, the charge, and the double wave. It sweeps the whole hall; his free hand shows you the way out: stand between the two golden lines, first on his left, then on his right.",
     "Beaten, he is freed: the traveller he was gets up and stays there. Right-click: he gives his Astrolabe once to each of those who faced him, then he talks. 1,000 HP with 33% of every blow lost, 24 armour, 92 damage at base. Loot: 24 to 32 crescent crystals, 6 to 10 heliorite, 8 to 12 Behemoth ingots, lunar silver, selenite, a Crescent Geode (sometimes two), one time in four his Claw, 2,200 to 2,600 XP. No other hostile creature enters his hall or his stair. Until he is freed, the Lord of the Legions does not show himself."])
page("astrolabe_des_routes_perdues", [
    "Donné par Thalven à ceux qui l'ont libéré. Accroupi, clic droit : il retient l'endroit où tu te tiens.",
    "Clic droit : vision nocturne 60 s et chute lente 15 s ; dans le monde du lieu retenu, une flèche et la distance t'y ramènent. Recharge 60 s. Insensible au feu."],
    ["Given by Thalven to those who freed him. Sneak and right-click: it remembers where you stand.",
     "Right-click: night vision for 60 s and slow falling for 15 s; in the world of the remembered place, an arrow and the distance lead you back. Recharges in 60 s. Fireproof."])
page("veille_de_thalven", [
    "La pierre où dort Thalven, au milieu de son sanctuaire. À encastrer dans un sol (créatif) : elle l'appelle dès qu'un joueur est à moins de 48 blocs.",
    "Quand il est libéré, elle s'éteint pour de bon."],
    ["The stone Thalven sleeps on, in the middle of his sanctuary. To set into a floor (creative): it calls him as soon as a player is within 48 blocks.",
     "Once he is freed, it goes out for good."])
