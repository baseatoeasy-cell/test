"""v2.35.0 - names, JEI pages and words (FR as delivered, EN) of the creatures, bosses, elders, mirror and trophies."""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__))
NAMES, JEI = {}, {}
def rd(f): return json.load(open(os.path.join(HERE, f), encoding="utf-8"))


# ------------------------------------------------------------------ the Keeper of Memories (FR: recits.json, untouched)
EN = {
 "lunes": ("The three moons", "Which one is Ilun?", "Come closer. The turquoise one, just above the binding, is Ilun. The grey one with violet gleams is called Kaelun. And that small red ember, over there, is Vesh.",
           "And the great light that does not move?", "Look through the window tonight. While our three moons cross the sky, your world stays in the same place. On the first evening, travellers from below often find it hard to take their eyes off it."),
 "soleils": ("Two suns", "Why does the sky change colour?", "Here, one of the suns is white like gold in the crucible. The other is turquoise. Take this drawing to a sailor of the Crescent and he will tell you I chose my inks badly.",
             "What does the sailor see from his island?", "Amber and violet over the Regolith Seas. On the Legion's side you will see a red sun, and the other like an ember. In the evening, look for the Lantern or the Scythe among the stars. The Astronomer will show them to you."),
 "accueil": ("Your arrival", "How do you already know my name?", "The Emissary told us about you. When the giants fell upon your world, you stayed standing. Do you see that name in the margin? I wrote it before you passed our gate.",
             "Who saw me fight?", "The Great Guardian noticed you during the Behemoth Moons. It was he who asked for your help. If you wish to meet him, his Temple stands in the Jade Garden."),
 "gue": ("By the ford", "Where can I watch the beasts of the river?", "Sit by the glowing fronds when day breaks. The Ilun Wader comes to pace the ford. You will see its beak come down before you make out a single fish.",
         "And when night falls?", "Look under the roots. The fish of the pools are not all those of running water. Then go back to the meadow with a glass jar. You can gather a few fireflies there."),
 "dragon": ("The great jade", "What should I do if the great jade growls?", "Stop. Under the roots of a great jade, the Dragon may have dug its den. If it warns you, leave it room.",
            "What can the smith do with its scales?", "With four scales and a selenite chestplate, he can shape the Jade Flight Chestplate. It is a piece the apprentices speak of a great deal. Few have ever held one."),
 "graines": ("From grain to herd", "What can I sow near the house?", "Search the tall grass of the Vale. You will mostly find Ilun barley. The hoe readies Selenian soil, and a fence is enough to help the trellis bean climb.",
             "Why does the herder keep barley?", "He makes fodder of it. Hold some in your hand and a Valcorne will follow you. Feed a male and a female, and soon you will have a little one to watch over. Beware of the adults if you frighten it."),
 "minerais": ("The three metals and gems", "Where should I look for selenite?", "Begin under the Vale, in the moonstone. If you see the turquoise lichen, take the time to look at the walls. Bring a netherite pickaxe or better.",
              "What is found beyond the Vale?", "Under the islands and the sea floor of the Crescent, lunar silver. At the very bottom of the Legion's lands, near the lava, sanguinite. For armour, I like our selenite. For the edge, the smiths will speak to you of the red."),
 "temple": ("The Jade Garden", "What does the Temple protect?", "I can tell you what the families saw. What the Great Guardian swore to keep, I do not know.",
            "And you, what do you keep?", "What people are willing to entrust to me. A road drawn by a ferryman. A bar of music that must be left empty. Even the name of a stranger who stood up to giants. I put no answer where a witness left a blank."),
 "croissant": ("Those who travelled", "Did the people of the Crescent live here?", "Long before the war, we traded food and stories. They knew how to travel from world to world. They had chosen to stay on Behemoon.",
               "Why these small camps?", "They often took to the road again in search of resources. The Legion destroyed their cities and drove them from their lands. They had to seek refuge. An explorer and his barrow, a mage at his side... You may already have met them elsewhere."),
 "chanson": ("The unfinished refrain", "Why does the lyre fall silent?", "The travellers of the Crescent sang the other half. Here, their place has been kept for them.",
             "Can you show me the bar?", "Put a finger on the last line. Listen to the strings, then the flute. When the drum leaves you alone with the sounds of the room, wait a moment longer. That is where a voice used to answer us."),
 "legion": ("The burnt lands", "Have these plains always burned?", "No. On the oldest maps, grass was drawn there. The Legion came from another world. It drained these lands. Today you know them by the lava and the dead trees.",
            "Who commands their armies?", "The Lord of the Legions. At his right, Korvath, the Scarlet Executioner, leads the titans and the war-hounds. At his left, Ysmera, the Bloodweaver, commands the mages. Look well at both names before you leave."),
 "place": ("My place in the Vale", "What does your register say about me?", "I have noted your services on this leaf. For the markets, look at the small slip in the corner of the page. The merchants report there the incidents that are still recent.",
           "Can I buy the Vale's trust?", "You can help a merchant become a master by trading with him. Here, I write down the services the people remember. If you hurt them, even a great name will not bring back your usual price at once."),
 "familles": ("The families' book", "Why this print of flour?", "That day, the baker was asked to sign. Her hands were full. I tried to clean the page. She looked at me as if I were going to erase her name.",
              "What did she write next?", "Nothing. The mark of her hand was enough for her. Since then, when a child asks me how to recognise her bread, I show the little finger that does not quite touch the paper."),
 "garde": ("The guard of the forecourt", "Why do the guardians go in pairs?", "Look at the one who carries the greatsword and the one whose fists are covered in jade. One needs room. The other can drive back those who come too close.",
           "How do I pass through their ranks?", "Wait for the salute of the forecourt. When the two guardians step aside, walk through the middle. Their weapons stay outside the path. Even the children who run ahead of their parents know it."),
 "thalven": ("A voice in the cave", "I spoke to Thalven. Did you know?", "I had been told that a creature prowled under the islands. You spoke to it. That is quite another story. Allow me to correct a line.",
             "What will you write?", "\"Thalven, former chief of the Crescent, answered.\" That is enough. He has the right to keep the rest to himself. If you go back to see him, know when to stop asking questions, too."),
 "aelthir": ("The margin of the Temple", "I met Aelthir. Let us read this page again.", "You have met the one these pages speak of? Then let us take up together the passage I did not understand.",
             "Why does the ink stop there?", "From what you say, Aelthir was the first of our people to use the buried power. He stopped as soon as he understood the danger. At last I understand what he entrusted to his disciple, the Great Guardian. Let us keep this margin between us."),
 "apres": ("The day after the war", "Why does the red moon return?", "You saw Khar'Zuul flee alone. Before leaving, he cast one last spell. The Behemoth Moons go on over your world. Be ready to find them fiercer.",
           "And the burnt lands?", "The patrols have fallen silent. Some of the Scarlet surrender, others stay within their walls. Our people have taken the road to the ravaged lands again. Healing will take time."),
 "refrain": ("The Crescent's answer", "This time, someone sang.", "I know. My quill was on the page when the voice rose. Look at this blot. For once, I am quite glad my hand shook.",
             "Will the travellers stay?", "They are coming back little by little. They will raise tents, fold them, leave again. When you find an empty place, remember that they know the way back."),
}
B = "behemothmoon.memoires."
for e in rd("recits.json"):
    en = EN[e["id"]]
    for k, v in zip(("nom", "titre", "bref", "relance", "detail"), en):
        NAMES[f"{B}{e['id']}.{k}"] = (e[k], v)
NAMES.update({
    B + "sommaire": ("Sommaire", "Contents"), B + "adieu": ("Au revoir.", "Farewell."), B + "resume": ("Revenir au résumé", "Back to the summary"), B + "voir": ("Voir aussi : %s", "See also: %s"),
    B + "noter": ("Poser le marque-page", "Leave the bookmark here"), B + "note": ("Marque-page posé ici", "Bookmark left here"), B + "marque": ("Marque-page : %s", "Bookmark: %s"),
    B + "rang": ("Ton rang dans le Val : %s.", "Your rank in the Vale: %s."), B + "prix": ("Aux marchés : ton prix habituel.", "At the markets: your usual price."),
    B + "hausse": ("Aux marchés : incident récent, prix en hausse de %s %%.", "At the markets: a recent incident, prices up by %s%%."),
    B + "rang.0": ("Voyageur", "Traveller"), B + "rang.1": ("Allié", "Ally"), B + "rang.2": ("Protecteur", "Protector"), B + "rang.3": ("Champion", "Champion"), B + "rang.4": ("Héros", "Hero"),
})

# ------------------------------------------------------------------ the Great Guardian (FR: dialogues_gardien.json)
G = "behemothmoon.gardien."
SC = rd("dialogues_gardien.json")["scenes"]
GEN = {
 "rencontre": ("The garden of the Vale", "Welcome to the garden. The watch came home last night, but one of our lanterns is still dark.", {"depart": "Who is missing?", "maitre": "Who entrusted this temple to you?"}),
 "maitre": ("Aelthir's disciple", "Aelthir entrusted me with this garden and with those who find shelter here. One day he will tell you his story himself.", {"depart": "Tell me about the watch.", "miroir": "And the mirror?"}),
 "miroir": ("The mirror", "If his face appears in the mirror, listen to him. Aelthir chose that reflection to speak to you.", {"depart": "Who is missing?"}),
 "depart": ("The scout of the ford", "A scout is missing. Do you see this bridge? The last time her patrol saw her, she was passing under the first arch.", {"indice": "How will I know her?"}),
 "reprise": ("The scout of the ford", "You are back. The river is still rising. If you wish to help our scout, I can light the way.", {"depart": "Let us look at the bridge again."}),
 "indice": ("The scout of the ford", "She wears a shard of jade at her belt. Under the arches, look for its gleam on the surface of the water.", {"depart": "Back to the watch"}),
 "attente": ("Under the porch", "Stay here, under my veil. When the flood goes down, the Ferryman will signal to you from the landing.", {}),
}
MORE = {("reprise", "maitre"): ("Qui vous a confié ce temple ?", "Who entrusted this temple to you?"), ("reprise", "attente"): ("Montrez-moi le chemin.", "Show me the way."), ("depart", "attente"): ("Montrez-moi le chemin.", "Show me the way."),
        ("indice", "attente"): ("Montrez-moi le chemin.", "Show me the way."), ("attente", "depart"): ("Revoyons le pont.", "Let us look at the bridge again."), ("attente", "maitre"): ("Qui vous a confié ce temple ?", "Who entrusted this temple to you?")}
for s, (t, w, c) in GEN.items():
    NAMES[f"{G}{s}.titre"] = (SC[s]["titre"], t); NAMES[f"{G}{s}.texte"] = (SC[s]["texte"], w)
    for x in SC[s]["choix"]:
        if x["action"] in c:
            NAMES[f"{G}{s}.{x['action']}"] = (x.get("texte") or x.get("libelle"), c[x["action"]])
for (s, a), v in MORE.items():
    NAMES[f"{G}{s}.{a}"] = v
NAMES[G + "pause"] = ("Je reviendrai.", "I will come back.")

# ------------------------------------------------------------------ Korvath, the mirror: as delivered
for f, e in (("korvath_fr.json", "korvath_en.json"), ("miroir_fr.json", "miroir_en.json")):
    fr, en = rd(f), rd(e)
    for k in fr:
        if not k.startswith(("jei.", "chroniques.")):
            NAMES[k] = (fr[k], en[k].replace("Grand Guardian", "Great Guardian"))

# ------------------------------------------------------------------ creatures, blocks
def egg(sid, fr, en, fr_egg=None):
    NAMES[f"entity.behemothmoon.{sid}"] = (fr, en); NAMES[f"item.behemothmoon.{sid}_spawn_egg"] = (f"Œuf d'apparition : {fr_egg or fr}", f"{en} Spawn Egg")


SOLD = [("garde_lancier", "Lancier d'Ilun", "Ilun Lancer"), ("garde_rempart", "Rempart du Val", "Vale Rampart"), ("garde_archer", "Archer des Cimes", "Treetop Archer"), ("garde_soigneuse", "Soigneuse du Jardin", "Garden Healer"),
        ("garde_prismiste", "Mage des Prismes", "Prism Mage"), ("garde_cavalier", "Cavalier du Val", "Vale Rider"), ("garde_eclaireuse", "Éclaireuse du Val", "Vale Scout")]
for s in SOLD:
    egg(*s)
egg("golem_de_selenite", "Golem de sélénite", "Selenite Golem"); egg("ysmera", "Ysmera, la Tisseuse de Sang", "Ysmera, the Bloodweaver", "Ysmera"); egg("gardien_des_memoires", "Gardien des mémoires", "Keeper of Memories"); egg("grand_gardien", "Grand Gardien", "Great Guardian")
NAMES["entity.behemothmoon.korvath"] = ("Korvath, le Bourreau Écarlate", "Korvath, the Scarlet Executioner")
NAMES["item.behemothmoon.korvath_spawn_egg"] = ("Œuf d'apparition : Korvath", "Korvath Spawn Egg")
NAMES.update({"entity.behemothmoon.spectre_infernal": ("Spectre infernal", "Infernal Wraith"), "entity.behemothmoon.trait_du_val": ("Trait du Val", "Vale Bolt"),
              "behemothmoon.golem.place": ("Pas assez de place pour le golem : il lui faut quatre blocs de haut et un peu d'espace autour.", "Not enough room for the golem: it needs four blocks of height and some space around.")})
for i, fr, en in (("fauteuil_des_memoires", "Fauteuil des mémoires", "Armchair of Memories"), ("pupitre_des_memoires", "Pupitre des mémoires", "Lectern of Memories"), ("banc_du_temple", "Banc du Temple", "Temple Bench"),
                  ("table_du_val", "Table du Val", "Table of the Vale"), ("jardiniere_de_jade", "Jardinière de jade", "Jade Planter"), ("lanterne_de_releve", "Lanterne de relève", "Watch Lantern"),
                  ("trophee_korvath", "Heaume de Korvath", "Korvath's Helm"), ("trophee_ysmera", "Masque d'Ysmera", "Ysmera's Mask")):
    NAMES["block.behemothmoon." + i] = (fr, en)


def page(i, fr, en): JEI[i] = ("|".join(fr), "|".join(en))


FRIEND = ("Pour l'instant seulement par cet œuf. Il garde la place où on l'a posé, y fait de courtes rondes et y revient après l'alerte. Il défend les Séléniens et les joueurs contre les monstres, la Légion et ce qui les chasse ; "
          "jamais un villageois, un animal apprivoisé ni un autre garde. Un joueur en survie qui frappe un Sélénien ou un garde devient son ennemi 30 s.",
          "For now only from this egg. Keeps the place where it was set down, makes short rounds there and comes back after an alarm. Defends the Selenians and the players against monsters, the Legion and whatever hunts them; "
          "never a villager, a tamed animal or another guard. A player in survival who strikes a Selenian or a guard becomes its foe for 30 s.")
LOOK = ("Trois apparences, tirées au sort et gardées.", "Three looks, drawn at random and kept.")
S = {
 "garde_lancier": (("Lancier d'Ilun : il tient le passage. Deux coups de lance à deux mains, à 3 blocs (16 puis 18).", "Valeurs d'essai : 180 PV, 14 d'armure."), ("Ilun Lancer: he holds the way. Two two-handed spear thrusts, 3 blocks of reach (16 then 18).", "Test values: 180 HP, 14 armour.")),
 "garde_rempart": (("Rempart du Val : son pavois arrête les coups venus de face (110°) quand il est levé, et parfois par réflexe ; une double riposte suit (14 puis 17). Frappe-le de côté ou de dos.", "Valeurs d'essai : 260 PV, 20 d'armure."),
                   ("Vale Rampart: his pavise stops blows from the front (110°) while raised, and sometimes by reflex; a double riposte follows (14 then 17). His sides and back are open.", "Test values: 260 HP, 20 armour.")),
 "garde_archer": (("Archer des Cimes : il tire de 5 à 22 blocs, une flèche qui porte loin (23), et recule quand on s'approche. Ses flèches traversent ses alliés sans les blesser.", "Valeurs d'essai : 130 PV, 10 d'armure."),
                  ("Treetop Archer: shoots from 5 to 22 blocks, a far-reaching arrow (23), and steps back when approached. His arrows pass through allies without hurting them.", "Test values: 130 HP, 10 armour.")),
 "garde_soigneuse": (("Soigneuse du Jardin : elle n'attaque pas. Elle soigne l'allié le plus blessé en vue, joueurs et animaux apprivoisés compris (8 PV ou 14 % de sa vie), et ouvre le Cercle du Jardin quand deux blessés ou plus sont à 4,5 blocs (6 PV ou 8 %, toutes les 7 s). Ses soins ôtent le poison et le wither. Elle fuit ce qui l'approche.", "Valeurs d'essai : 130 PV, 8 d'armure."),
                     ("Garden Healer: she does not attack. She mends the most wounded ally in sight, players and tamed animals included (8 HP or 14% of its life), and opens the Garden Circle when two or more wounded stand within 4.5 blocks (6 HP or 8%, every 7 s). Her care removes poison and wither. She runs from what comes near.", "Test values: 130 HP, 8 armour.")),
 "garde_prismiste": (("Mage des Prismes : trois éclats de sélénite de 5 à 18 blocs (11 chacun) ; la faille de cristal, neuf gerbes au sol jusqu'à 14 blocs qui blessent (18) et entravent 2,5 s, surtout contre un groupe ; le rayon prismatique jusqu'à 22 blocs. Approché, il disparaît d'un pas de brume et reparaît plus loin (toutes les 12 s).", "Valeurs d'essai : 130 PV, 8 d'armure."),
                     ("Prism Mage: three selenite shards from 5 to 18 blocks (11 each); the crystal fault, nine sprays along the ground up to 14 blocks that wound (18) and hold for 2.5 s, above all against a group; the prism ray up to 22 blocks. Approached, he vanishes in a step of mist and appears further away (every 12 s).", "Test values: 130 HP, 8 armour.")),
 "garde_cavalier": (("Cavalier du Val, sur son Valcorne : il tourne le flanc à sa cible et tire un lourd carreau par-dessus la selle, de 5 à 21 blocs (30). Il garde ses distances au trot.", "Valeurs d'essai : 260 PV, 14 d'armure."),
                    ("Vale Rider, on his Valcorne: he turns his flank to the target and shoots a heavy bolt over the saddle, from 5 to 21 blocks (30). He keeps his distance at a trot.", "Test values: 260 HP, 14 armour.")),
 "garde_eclaireuse": (("Éclaireuse du Val : elle voit venir de plus loin (28 blocs) et donne l'alerte aux gardes à 26 blocs. Épée et dague : trois coups enchaînés (10, 10, 15), l'assaut tournoyant en saut (27), le bond pour rattraper. Frappée de près, ou quand un coup part vers elle, elle roule de côté si le passage est libre.", "Valeurs d'essai : 140 PV, 10 d'armure."),
                      ("Vale Scout: she sees trouble from further away (28 blocks) and warns the guards within 26 blocks. Sword and dagger: three linked blows (10, 10, 15), the spinning leap (27), the bound to catch up. Struck at close range, or as a blow starts toward her, she rolls aside if the way is free.", "Test values: 140 HP, 10 armour.")),
}
for k, (fr, en) in S.items():
    page(k + "_spawn_egg", [fr[0], FRIEND[0], LOOK[0], fr[1]], [en[0], FRIEND[1], LOOK[1], en[1]])
page("golem_de_selenite_spawn_egg", [
    "Golem de sélénite : le protecteur du Val. Il se construit comme un golem de fer : quatre blocs de sélénite en T (deux au centre, un de chaque côté) et une citrouille sculptée posée en dernier, par un joueur. Il lui faut quatre blocs de haut et un peu d'espace.",
    "Il garde l'endroit où il est né (rondes de 12 blocs, poursuite de 24) contre les monstres, la Légion et ce qui chasse un Sélénien ou un joueur. Il ne se retourne jamais contre un joueur.",
    "Revers (22), soulèvement qui projette en l'air (28), fracas au sol contre un groupe (36). Une gemme de sélénite lui rend 30 PV (clic droit).",
    "Le jour, au calme, il tend sa fleur à un enfant du Val qui passe. 320 PV, 22 d'armure ; ni butin ni expérience."],
    ["Selenite Golem: the Vale's protector. It is built like an iron golem: four selenite blocks in a T (two in the middle, one on each side) and a carved pumpkin set last, by a player. It needs four blocks of height and some space.",
     "It guards the place where it was born (rounds of 12 blocks, pursuit of 24) against monsters, the Legion and whatever hunts a Selenian or a player. It never turns on a player.",
     "Back-hand (22), a lift that throws into the air (28), a crash on the ground against a group (36). A selenite gem gives it 30 HP back (right-click).",
     "By day, at peace, it holds its flower out to a passing child of the Vale. 320 HP, 22 armour; no loot, no experience."])
page("korvath_spawn_egg", [
    "Korvath, le Bourreau Écarlate : le bras droit du Chef des Légions. Pour l'instant seulement par cet œuf ; prévois une grande arène dégagée. Il attend : un clic droit ou un premier coup lance le défi.",
    "Trois phases. Au défi, à 60 % puis à 40 % de sa vie, son armure change, il gagne en vitesse, en force et en défense (+15, +30, +40 %) et appelle deux Titans. Il leur donne des ordres : charger, encercler, le protéger.",
    "Au marteau : balayage et revers, séisme dont l'onde s'écarte, bond annoncé, lancer du marteau qui suit sa cible et l'étourdit, parade suivie d'un contre, piétinement si tu restes collé à lui. Dès 60 % : rotation complète et Jugement écarlate. À 40 % : le Verdict des Légions, trois anneaux de feu à quitter avant leur éruption, puis une onde à sauter ; la caméra passe derrière toi le temps de la voir.",
    "Un bouclier levé arrête ses coups mais s'use et se bloque 5 s. Il peut briser la pierre et la terre ordinaires sur le trajet de son marteau (règle mobGriefing).",
    "760 PV, 20 d'armure à la base. Vaincu par un joueur : son Heaume, 4 à 6 blocs de sanguinite, 3 à 5 héliorites, 6 à 10 sanguinites brutes, 8 à 14 charbons lunaires, 1 000 à 1 200 XP."],
    ["Korvath, the Scarlet Executioner: the right hand of the Lord of the Legions. For now only from this egg; plan a large open arena. He waits: a right-click or a first blow is the challenge.",
     "Three phases. At the challenge, at 60% then at 40% of his life, his armour changes, he gains speed, strength and defence (+15, +30, +40%) and calls two Titans. He gives them orders: charge, surround, protect him.",
     "With the hammer: sweep and back-swing, a quake whose wave spreads, a leap he announces, a hammer throw that follows its target and stuns it, a parry followed by a counter, a stomp if you stay glued to him. From 60%: the full spin and the Scarlet Judgment. At 40%: the Verdict of the Legions, three rings of fire to leave before they erupt, then a wave to jump over; the camera moves behind you for as long as it lasts.",
     "A raised shield stops his blows but wears out and is locked for 5 s. He may break ordinary stone and earth on his hammer's path (mobGriefing rule).",
     "760 HP, 20 armour at base. Defeated by a player: his Helm, 4 to 6 sanguinite blocks, 3 to 5 heliorite, 6 to 10 raw sanguinite, 8 to 14 lunar coal, 1,000 to 1,200 XP."])
page("ysmera_spawn_egg", [
    "Ysmera, la Tisseuse de Sang : la main gauche du Chef des Légions, maîtresse de ses mages. Pour l'instant seulement par cet œuf ; prévois une grande arène à ciel ouvert. Elle attend : un clic droit ou un premier coup lance le défi.",
    "Trois tenues. Au défi, à 60 % puis à 40 % de sa vie, elle gagne en force (+15, +30, +40 %) et appelle un Graveur des sceaux et un Aiguilleur de sang. Pendant ses deux métamorphoses, rien ne peut la blesser.",
    "Rayon solaire : il suit celui qu'elle a choisi ; un mur ou un bouclier levé l'arrête, et son dôme la protège tant qu'il brille. Feu céleste : un sceau s'allume au sol une demi-seconde avant chaque chute, écarte-toi. Chaînes écarlates : tous ceux à moins de 16 blocs sont liés 20 s ; frappe tes propres chaînes (200 PV) pour te libérer plus tôt. Lames du gouffre : trois à cinq spectres ailés, 24 PV chacun, qui s'éteignent au bout de 24 s.",
    "Si plus personne ne la combat pendant 10 s, elle reprend sa première tenue et toute sa vie.",
    "900 PV, 16 d'armure à la base. Vaincue par un joueur : son Masque, 5 à 8 blocs de sanguinite, 5 à 8 héliorites, 10 à 16 charbons lunaires, 1 500 à 1 800 XP."],
    ["Ysmera, the Bloodweaver: the left hand of the Lord of the Legions, mistress of its mages. For now only from this egg; plan a large arena under the open sky. She waits: a right-click or a first blow is the challenge.",
     "Three attires. At the challenge, at 60% then at 40% of her life, she grows stronger (+15, +30, +40%) and calls a Seal Engraver and a Blood Needler. During her two metamorphoses, nothing can hurt her.",
     "Sun ray: it follows the one she chose; a wall or a raised shield stops it, and her dome protects her for as long as it shines. Celestial fire: a seal lights up on the ground half a second before each fall, step aside. Scarlet chains: everyone within 16 blocks is bound for 20 s; strike your own chains (200 HP) to break free sooner. Blades of the abyss: three to five flying wraiths, 24 HP each, that go out after 24 s.",
     "If no one fights her for 10 s, she takes back her first attire and all her life.",
     "900 HP, 16 armour at base. Defeated by a player: her Mask, 5 to 8 sanguinite blocks, 5 to 8 heliorite, 10 to 16 lunar coal, 1,500 to 1,800 XP."])
page("gardien_des_memoires_spawn_egg", [
    "Gardien des mémoires : l'ancien qui tient les archives du Val. Son œuf le pose avec son fauteuil et son pupitre s'il n'y en a pas autour et qu'il y a la place. Rien ne peut le blesser ; il ne vend rien.",
    "Clic droit sur lui ou sur son pupitre : il salue, puis ouvre son registre. Douze récits à l'arrivée ; d'autres pages s'ajouteront avec ce que tu auras vécu. Il retrouve ta dernière page et ton marque-page, propres à chaque joueur.",
    "Aux pages « Les trois lunes » et « Deux soleils », il tourne la feuille et fait lever les lunes au-dessus du livre. Seul, il se lève parfois pour marcher un peu."],
    ["Keeper of Memories: the elder who keeps the Vale's archives. His egg sets him down with his armchair and his lectern if there are none around and there is room. Nothing can hurt him; he sells nothing.",
     "Right-click him or his lectern: he greets you, then opens his register. Twelve tales on arrival; other pages will come with what you live through. He finds your last page and your bookmark again, kept for each player.",
     "On the pages \"The three moons\" and \"Two suns\", he turns the leaf and makes the moons rise over the book. Alone, he sometimes gets up for a short walk."])
page("grand_gardien_spawn_egg", [
    "Grand Gardien : le disciple d'Aelthir, gardien du Temple du Jardin de Jade. Rien ne peut le blesser. Clic droit pour lui parler ; il montre le pont sur sa table et ouvre son voile de lumière. La recherche de l'éclaireuse s'ouvrira avec le Temple.",
    "Sa journée, autour de l'endroit où il est posé : le matin il fait fleurir une jardinière de jade, le jour il se promène, le soir il fait sa ronde à la lanterne, la nuit il médite sur un banc du Temple (s'il les trouve à 16 blocs)."],
    ["Great Guardian: Aelthir's disciple, keeper of the Temple of the Jade Garden. Nothing can hurt him. Right-click to speak to him; he shows the bridge on his table and opens his veil of light. The search for the scout will open with the Temple.",
     "His day, around the place where he is set down: in the morning he makes a jade planter bloom, by day he strolls, in the evening he makes his round with the lantern, at night he meditates on a Temple bench (if he finds them within 16 blocks)."])
FUR = ("Mobilier des anciens du Val (créatif).", "Furniture of the Vale's elders (creative).")
page("fauteuil_des_memoires", [FUR[0], "Le Gardien des mémoires s'y installe quand un pupitre est posé juste devant. Sinon, on s'y assoit : clic droit, accroupi pour se lever."], [FUR[1], "The Keeper of Memories settles in it when a lectern stands just in front. Otherwise, you can sit on it: right-click, sneak to get up."])
page("pupitre_des_memoires", [FUR[0], "À poser juste devant le Fauteuil des mémoires, tourné comme lui. Clic droit pour parler au Gardien assis derrière."], [FUR[1], "To set just in front of the Armchair of Memories, facing the same way. Right-click to speak to the Keeper sitting behind it."])
page("banc_du_temple", [FUR[0], "On s'y assoit : clic droit, accroupi pour se lever. Le Grand Gardien y médite la nuit."], [FUR[1], "You can sit on it: right-click, sneak to get up. The Great Guardian meditates on it at night."])
page("table_du_val", [FUR[0], "La maquette du gué, avec son pont."], [FUR[1], "The model of the ford, with its bridge."])
page("jardiniere_de_jade", [FUR[0], "Le Grand Gardien la fait fleurir le matin."], [FUR[1], "The Great Guardian makes it bloom in the morning."])
page("lanterne_de_releve", [FUR[0], "Une lanterne par patrouille rentrée. Lumière 14."], [FUR[1], "One lantern for each patrol that came home. Light 14."])
page("trophee_korvath", ["Le heaume du Bourreau Écarlate, sur son socle : un trophée à poser. Tombe de Korvath, vaincu par un joueur.", "Ses yeux luisent dans le noir (lumière 5)."], ["The Scarlet Executioner's helm on its plinth: a trophy to set down. Dropped by Korvath, defeated by a player.", "Its eyes glow in the dark (light 5)."])
page("trophee_ysmera", ["Le masque de la Tisseuse de Sang, sur son socle : un trophée à poser. Tombe d'Ysmera, vaincue par un joueur.", "Ses yeux luisent dans le noir (lumière 5)."], ["The Bloodweaver's mask on its plinth: a trophy to set down. Dropped by Ysmera, defeated by a player.", "Its eyes glow in the dark (light 5)."])
page("miroir_aelthir", ["Pose le miroir sur un sol stable et laisse deux blocs libres en hauteur. Clic droit sur la glace pour observer ton reflet ; trois questions s'y posent. Après ta rencontre avec Aelthir, reviens lui parler. Chaque joueur voit son propre reflet.",
                        "La rencontre avec Aelthir n'existe pas encore dans le monde : d'ici là, le miroir montre Ilun et toi."],
     ["Place the mirror on solid ground with two free blocks above the ground. Right-click the glass to see your reflection; three questions can be asked. Return after meeting Aelthir to speak to him. Each player sees their own reflection.",
      "The meeting with Aelthir does not exist in the world yet: until then, the mirror shows Ilun and you."])

NAMES.update({
    "advancements.behemothmoon.korvath.title": ("Le Bourreau à genoux", "The Executioner Kneels"), "advancements.behemothmoon.korvath.description": ("Vaincre Korvath, le Bourreau Écarlate", "Defeat Korvath, the Scarlet Executioner"),
    "advancements.behemothmoon.ysmera.title": ("Le fil est rompu", "The Thread Is Cut"), "advancements.behemothmoon.ysmera.description": ("Vaincre Ysmera, la Tisseuse de Sang", "Defeat Ysmera, the Bloodweaver"),
    "advancements.behemothmoon.golem_de_selenite.title": ("Cœur de sélénite", "Heart of Selenite"), "advancements.behemothmoon.golem_de_selenite.description": ("Construire un golem de sélénite pour protéger le Val", "Build a selenite golem to protect the Vale"),
})

# ------------------------------------------------------------------ pages of older creatures that change with this version
CHANGES = [
    ("varkhun_spawn_egg",
     "Ses attaques : morsure (54), fouet de la queue",
     "Il tourne autour de sa proie à pas lents, la tête tournée vers elle, puis enchaîne deux à quatre attaques (davantage quand il est blessé) : morsure lancée (56), griffes, d'une patte puis de l'autre (44), bond de fauve de 16 à 34 blocs dont la chute frappe à 9 blocs (52), recul et griffe si tu te glisses sous son ventre, fouet de la queue",
     "Its attacks: bite (54), tail lash",
     "It prowls round its prey with slow steps, its head turned to it, then links two to four attacks (more when wounded): lunging bite (56), claws, one paw then the other (44), a pounce from 16 to 34 blocks whose landing strikes within 9 blocks (52), a recoil and a claw if you slip under its belly, tail lash"),
    ("varkhun_spawn_egg", "(34, projette loin)", "(38, projette loin)", "(34, throws far)", "(38, throws far)"),
    ("gardien_gantelets_spawn_egg",
     "Le grand coup de pied projette",
     "Si l'ennemi se tient à distance ou s'enfuit (4 à 15 blocs), il bondit sur lui et lui tombe dessus (48, toutes les 4 s), puis enchaîne ses poings.|Le grand coup de pied projette",
     "The great kick throws",
     "If the foe keeps its distance or runs (4 to 15 blocks), he leaps onto it and lands on it (48, every 4 s), then goes on with his fists.|The great kick throws"),
]


def apply(pages):
    for sid, fa, fb, ea, eb in CHANGES:
        fr, en = pages[sid]
        assert fa in fr and ea in en, (sid, fa in fr, ea in en)
        pages[sid] = (fr.replace(fa, fb, 1), en.replace(ea, eb, 1))
