lines("chef_des_legions", ("Le Chef des Légions", "The Lord of the Legions"), {
    "reveil": ("Deux bras tombés pour arriver jusqu'ici. Approche, que je voie ton visage.", "Two arms fallen to get this far. Come closer, let me see your face."),
    "defi": ("J'ai brisé Thalven. J'ai brûlé ses cités. Et toi, qu'apportes-tu ?", "I broke Thalven. I burnt his cities. And you, what do you bring?"),
    "fureur": ("Enfin. Quelqu'un qui mérite que je me batte.", "At last. Someone worth fighting for."),
    "feu_noir": ("Tu as percé l'armure. Regarde ce qui brûlait dessous.", "You pierced the armour. Look at what was burning beneath."),
    "appel": ("Korvath. Ysmera. Une dernière fois.", "Korvath. Ysmera. One last time."),
    "dragon": ("Va. Dévore.", "Go. Devour."),
    "souffle": ("Brûle avec tes serments.", "Burn with your oaths."),
    "eclipse": ("Que les deux soleils s'éteignent !", "Let both suns go out!"),
    "execution": ("Reste à terre.", "Stay down."),
    "poigne": ("Viens là.", "Come here."),
    "contre": ("Trop lent.", "Too slow."),
    "foudre": ("Tu ne vois rien venir.", "You never see it coming."),
    "soin": ("Soigne-toi. J'aime gagner deux fois.", "Heal yourself. I like to win twice."),
    "fuite": ("Où irais-tu ? Cette terre est à moi.", "Where would you go? This land is mine."),
    "bouclier": ("Baisse ce bouclier et regarde-moi.", "Lower that shield and look at me."),
    "val": ("Ton Gardien t'envoie mourir à sa place.", "Your Guardian sends you to die in his place."),
    "mort": ("Qu'on l'emporte.", "Take this one away."),
    "fin": ("Je ne plie pas. Pas devant toi.", "I do not kneel. Not before you."),
    "mort1": ("Ce n'était… pas ma guerre.", "It was never… my war."),
    "mort2": ("Il t'a vu, maintenant. Et lui… il ne dort jamais.", "He has seen you now. And he… he never sleeps.")})
NAMES.update({
    "entity.behemothmoon.chef_des_legions": ("Le Chef des Légions", "The Lord of the Legions"), "item.behemothmoon.chef_des_legions_spawn_egg": ("Œuf d'apparition : le Chef des Légions", "Lord of the Legions Spawn Egg"),
    "entity.behemothmoon.ombre_de_korvath": ("Ombre de Korvath", "Shade of Korvath"), "entity.behemothmoon.ombre_d_ysmera": ("Ombre d'Ysmera", "Shade of Ysmera"),
    "block.behemothmoon.trophee_chef": ("Dragon du Chef des Légions", "The Lord's Dragon"),
    "advancements.behemothmoon.chef_des_legions.title": ("Le trône vide", "The Empty Throne"), "advancements.behemothmoon.chef_des_legions.description": ("Vaincre le Chef des Légions", "Defeat the Lord of the Legions")})
page("trophee_chef", ["Le dragon de l'épaulière du Chef des Légions, sur son socle : un trophée à poser. Tombe du Chef, vaincu par un joueur.", "Ses yeux luisent dans le noir (lumière 5)."],
     ["The dragon of the Lord's pauldron on its plinth: a trophy to set down. Dropped by the Lord of the Legions, defeated by a player.", "Its eyes glow in the dark (light 5)."])
page("chef_des_legions_spawn_egg", [
    "Le Chef des Légions, celui qui a fait tomber Thalven. Il veille debout sur sa pierre, les mains sur son espadon ; elle ne l'appelle que pour un joueur qui a déjà libéré Thalven et vaincu Korvath et Ysmera. Posé par son œuf, il attend un clic droit ou un premier coup, sans condition. Prévois une grande arène (30 blocs) avec du plafond.",
    "Trois formes : feu orange au défi, feu rouge à 60 % de sa vie, feu noir à 40 % (+15, +30, +40 % en force, armure et vitesse). Chaque changement repousse tout ce qui l'entoure.",
    "À l'espadon, il enchaîne deux à six coups : tailles, tour complet quand on est plusieurs, fendoir qui ouvre le sol sur 10 blocs devant lui (écarte-toi sur le côté), bond, et la foudre, un saut de 8 à 30 blocs. Levé devant lui, l'espadon arrête tout ce qui vient de face pendant une demi-seconde, puis il contre : attends qu'il baisse sa garde ou frappe de dos. Trop près, il saisit d'une main et projette.",
    "Dès 60 % : trois croissants de feu, le souffle de son dragon (un mur l'arrête), le cercle des cendres, et une seule fois les ombres de Korvath et d'Ysmera, un coup chacune. À 40 % : le dragon se libère et tombe à l'endroit marqué, l'exécution s'il te voit faible, et l'Éclipse des Légions, trois ondes à sauter l'une après l'autre.",
    "Il s'en prend à celui qui lui fait le plus de mal. 5 048 PV, 28 d'armure, 104 de dégâts à la base. Vaincu par un joueur : son Dragon, 10 à 14 blocs de sanguinite, 12 à 18 héliorites, 16 à 24 sanguinites brutes, 20 à 32 charbons lunaires, une Écaille de commandement (parfois deux), une fois sur quatre son Espadon ou son Gantelet du dragon, 2 600 à 3 000 XP. Tous les joueurs à 48 blocs gagnent son succès et le rang de Champion du Val."],
    ["The Lord of the Legions, the one who brought Thalven down. He keeps vigil standing on his stone, his hands on his greatsword; it only calls him for a player who has already freed Thalven and beaten Korvath and Ysmera. Set down by his egg, he waits for a right-click or a first blow, with no condition. Plan a large arena (30 blocks) with a high ceiling.",
     "Three forms: orange fire at the challenge, red fire at 60% of his life, black fire at 40% (+15, +30, +40% strength, armour and speed). Each change throws back everything around him.",
     "With the greatsword he links two to six blows: cuts, a full turn when there are several of you, a cleave that opens the ground 10 blocks ahead of him (step aside), a leap, and the lightning, a jump from 8 to 30 blocks. Raised before him, the sword stops everything coming from the front for half a second, then he counters: wait until he lowers his guard, or strike from behind. Too close, he seizes you with one hand and throws you.",
     "From 60%: three crescents of fire, the breath of his dragon (a wall stops it), the circle of ashes, and only once the shades of Korvath and Ysmera, one blow each. At 40%: the dragon breaks free and falls on the marked spot, the execution if he sees you weak, and the Eclipse of the Legions, three waves to jump one after the other.",
     "He goes for whoever hurts him most. 5,048 HP, 28 armour, 104 damage at base. Defeated by a player: his Dragon, 10 to 14 sanguinite blocks, 12 to 18 heliorite, 16 to 24 raw sanguinite, 20 to 32 lunar coal, a Command Scale (sometimes two), one time in four his Greatsword or his Dragon Gauntlet, 2,600 to 3,000 XP. Every player within 48 blocks earns his advancement and the rank of Champion of the Vale."])
