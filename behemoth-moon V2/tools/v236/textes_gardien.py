"""The two elders, read again against the Chroniques (Alexandre, 22/12), and the scout of the ford."""
import json, os
G = "behemothmoon.gardien."
S = {
 "rencontre": (("Le jardin du Val", "The garden of the Vale"), ("Bienvenue au Jardin de Jade. La relève est rentrée cette nuit, mais l'une de nos lanternes reste éteinte.", "Welcome to the Jade Garden. The watch came home last night, but one of our lanterns is still dark."),
               {"depart": ("Qui manque à l'appel ?", "Who is missing?"), "maitre": ("Qui vous a confié ce temple ?", "Who entrusted this temple to you?")}),
 "reprise": (("Le jardin du Val", "The garden of the Vale"), ("Te revoilà. La lanterne est toujours éteinte, et je n'aime pas ce silence.", "You are back. The lantern is still dark, and I do not like this silence."),
             {"depart": ("Qui manque à l'appel ?", "Who is missing?"), "maitre": ("Qui vous a confié ce temple ?", "Who entrusted this temple to you?")}),
 "maitre": (("Le disciple d'Aelthir", "Aelthir's disciple"), ("Aelthir, mon maître. Il m'a appris à veiller, puis il m'a confié ce jardin et ceux qui y trouvent refuge. Le reste de son histoire, c'est à lui de te la raconter.",
             "Aelthir, my master. He taught me to keep watch, then he entrusted me with this garden and those who find shelter here. The rest of his story is his to tell."),
            {"depart": ("Parlez-moi de la relève.", "Tell me about the watch."), "miroir": ("Où puis-je lui parler ?", "Where can I speak to him?")}),
 "miroir": (("Le miroir", "The mirror"), ("De l'argent lunaire, de la sélénite, quelques planches de jade : façonne un miroir et pose-le chez toi. Appelle-le par son nom. La glace fera le reste.", "Lunar silver, selenite, a few jade planks: shape a mirror and set it in your home. Call him by his name. The glass will do the rest."),
            {"depart": ("Qui manque à l'appel ?", "Who is missing?")}),
 "depart": (("L'éclaireuse du gué", "The scout of the ford"), ("Une éclaireuse. Tu vois ce pont ? C'est là que finit sa ronde. Elle devait lever sa lanterne vers le Temple en le passant. Elle ne l'a pas fait.",
             "A scout. Do you see this bridge? That is where her round ends. She was to raise her lantern toward the Temple as she crossed it. She did not."),
            {"chemin": ("Montrez-moi le chemin.", "Show me the way."), "indice": ("Comment la reconnaître ?", "How will I know her?")}),
 "indice": (("L'éclaireuse du gué", "The scout of the ford"), ("À l'écharpe turquoise de nos éclaireuses, et à sa lanterne de ronde. Si tu ne trouvais que la lanterne, rapporte-la-moi.", "By the turquoise scarf of our scouts, and by her watch lantern. If you were to find only the lantern, bring it back to me."),
            {"chemin": ("Montrez-moi le chemin.", "Show me the way.")}),
 "chemin": (("Le chemin d'Ilun", "Ilun's way"), ("Regarde, Ilun trace la route. Une flèche te guidera jusqu'au pont. Et quoi que tu y trouves, reviens me voir.", "Look, Ilun draws the road. An arrow will guide you to the bridge. And whatever you find there, come back to me."), {}),
 "loin": (("Le chemin d'Ilun", "Ilun's way"), ("La lumière d'Ilun ne rencontre aucune rivière autour d'ici. Ce jardin est trop loin des eaux du Val.", "Ilun's light meets no river around here. This garden is too far from the Vale's waters."), {"maitre": ("Qui vous a confié ce temple ?", "Who entrusted this temple to you?")}),
 "en_route": (("L'éclaireuse du gué", "The scout of the ford"), ("Sa lanterne ne s'est pas rallumée. Suis la flèche : elle mène au pont où finissait sa ronde.", "Her lantern has not been lit again. Follow the arrow: it leads to the bridge where her round ended."), {"maitre": ("Qui vous a confié ce temple ?", "Who entrusted this temple to you?")}),
 "mains_vides": (("Auprès du Gardien", "With the Guardian"), ("Tu reviens du pont, et tu as les mains vides. Sa lanterne doit encore être auprès d'elle. Ne la laisse pas là-bas.", "You come back from the bridge, and your hands are empty. Her lantern must still be beside her. Do not leave it there."), {"maitre": ("Qui vous a confié ce temple ?", "Who entrusted this temple to you?")}),
 "retour": (("Auprès du Gardien", "With the Guardian"), ("Cette lanterne… Elle est froide. Dis-moi ce que tu as vu.", "This lantern... It is cold. Tell me what you saw."), {"verite": ("Elle est morte sur le pont.", "She died on the bridge.")}),
 "verite": (("La relève", "The watch"), ("Alors la relève ne sera plus jamais au complet. Laisse-moi un instant… Il y a quelque chose dans le verre. Approche-la de la lumière.", "Then the watch will never be complete again. Give me a moment... There is something in the glass. Bring it closer to the light."), {"eclat": ("Un éclat rouge. Une lame ?", "A red shard. A blade?")}),
 "eclat": (("L'éclat rouge", "The red shard"), ("De la sanguinite, trempée dans leur lave. Une seule armée forge ainsi : la Légion Écarlate. C'est elle qui a frappé notre éclaireuse.", "Sanguinite, tempered in their lava. Only one army forges this way: the Scarlet Legion. It is they who struck our scout."), {"guerre": ("Que faisait la Légion au Val ?", "What was the Legion doing in the Vale?")}),
 "guerre": (("La guerre approche", "The war draws near"), ("Le Val est une terre de paix. Nous partons nous battre loin d'ici pour qu'il le reste. Mais à force de mener sa guerre, la Légion pousse ses soldats toujours plus près de nos rives. La mort de notre éclaireuse en est la preuve : elle est déjà venue jusqu'à nos ponts.",
             "The Vale is a land of peace. We go to fight far from here so that it stays one. But as it wages its war, the Legion pushes its soldiers ever closer to our banks. Our scout's death is the proof: they have already come as far as our bridges."), {"serment": ("Qu'allez-vous faire ?", "What will you do?")}),
 "serment": (("Une lanterne de plus", "One more lantern"), ("Doubler les rondes. Et rallumer la sienne, ici, avec les autres. Tu l'as ramenée d'où personne ne revenait : le Val s'en souviendra. Prends ceci, elle aurait voulu que quelqu'un d'autre éclaire la route.",
              "Double the rounds. And light hers again, here, with the others. You brought it back from where no one was returning: the Vale will remember. Take this; she would have wanted someone else to light the road."), {"appel": ("Comment arrêter la Légion ?", "How can the Legion be stopped?")}),
 "appel": (("Les deux bras", "The two arms"), ("Leur Chef ne se lève pour personne tant que ses deux bras tiennent. À sa droite Korvath, le Bourreau. À sa gauche Ysmera, la Tisseuse de Sang. Je ne te demande pas d'y aller. Mais si tu y vas, tu n'iras pas seul : tout le Val marchera derrière ton nom.",
            "Their Lord rises for no one while his two arms stand. At his right Korvath, the Executioner. At his left Ysmera, the Bloodweaver. I do not ask you to go. But if you go, you will not go alone: the whole Vale will walk behind your name."), {"miroir": ("Aelthir pourrait-il nous aider ?", "Could Aelthir help us?")}),
 "souvenir": (("Après la relève", "After the watch"), ("Sa lanterne brûle avec les autres. Nos éclaireuses passent désormais ce pont par deux, et chacune lève la sienne vers le Temple.", "Her lantern burns with the others. Our scouts now cross that bridge in pairs, and each of them raises hers toward the Temple."),
              {"appel": ("Comment arrêter la Légion ?", "How can the Legion be stopped?"), "maitre": ("Qui vous a confié ce temple ?", "Who entrusted this temple to you?"), "miroir": ("Où puis-je parler à Aelthir ?", "Where can I speak to Aelthir?")})}
for s, (t, w, c) in S.items():
    NAMES[f"{G}{s}.titre"] = t; NAMES[f"{G}{s}.texte"] = w
    for k, v in c.items():
        NAMES[f"{G}{s}.{k}"] = v
NAMES[G + "partir"] = ("J'y vais.", "I am going.")

B = "behemothmoon.memoires."
NAMES.update({
    B + "aelthir.titre": ("J'ai parlé à Aelthir. Relisons cette page.", "I have spoken to Aelthir. Let us read this page again."),
    B + "aelthir.bref": ("Tu as entendu celui dont parlent ces pages ? Alors reprenons ensemble le passage que je ne comprenais pas.", "You have heard the one these pages speak of? Then let us take up together the passage I did not understand."),
    B + "aelthir.detail": ("À t'entendre, Aelthir a été le premier des nôtres à toucher la puissance enfouie. Il s'est arrêté dès qu'il a compris le danger. Je comprends enfin ce qu'il a confié à son disciple, le Grand Gardien. Cette marge, gardons-la entre nous.",
                           "From what you say, Aelthir was the first of our people to touch the buried power. He stopped as soon as he understood the danger. At last I understand what he entrusted to his disciple, the Great Guardian. Let us keep this margin between us."),
    B + "eclaireuse.nom": ("Une lanterne au pont", "A lantern at the bridge"), B + "eclaireuse.titre": ("Écriras-tu ce qui s'est passé sur le pont ?", "Will you write what happened on the bridge?"),
    B + "eclaireuse.bref": ("C'est déjà fait. « Une éclaireuse du Val est tombée sur le pont, sa lanterne à la main. » J'ai laissé la ligne d'après à sa famille.", "It is already done. \"A scout of the Vale fell on the bridge, her lantern in her hand.\" I left the next line to her family."),
    B + "eclaireuse.relance": ("Et la Légion ?", "And the Legion?"),
    B + "eclaireuse.detail": ("Sur cette carte, je marque d'un point rouge chaque endroit où l'on a vu ses soldats. Il n'y en avait jamais eu sur nos rivières. J'ai dû retailler ma plume pour poser celui-là.", "On this map, I mark with a red dot every place where its soldiers were seen. There had never been one on our rivers. I had to cut my quill again to set that one."),
    "item.behemothmoon.lanterne_eteinte": ("Lanterne éteinte de l'éclaireuse", "The Scout's Dead Lantern"),
    "item.behemothmoon.lanterne_eteinte.tooltip": ("Un éclat rouge est resté planté dans le verre. Le Grand Gardien doit la voir.", "A red shard is still stuck in the glass. The Great Guardian must see it."),
    "entity.behemothmoon.eclaireuse_tombee": ("L'éclaireuse du gué", "The Scout of the Ford"),
    "behemothmoon.eclaireuse.lanterne": ("Tu lui fermes les yeux et tu ramasses sa lanterne. Un éclat rouge est planté dans le verre.", "You close her eyes and pick up her lantern. A red shard is stuck in the glass."),
    "behemothmoon.eclaireuse.repos": ("Laisse-la reposer.", "Let her rest."),
    "behemothmoon.cap.1": ("Le pont du gué", "The ford bridge"), "behemothmoon.cap.2": ("Le Grand Gardien", "The Great Guardian"), "behemothmoon.cap.monde": ("La route d'Ilun est sur Béhémoon", "Ilun's way is on Behemoon"),
    "advancements.behemothmoon.eclaireuse_du_gue.title": ("La lanterne du pont", "The Lantern of the Bridge"), "advancements.behemothmoon.eclaireuse_du_gue.description": ("Rapporter au Grand Gardien la lanterne de l'éclaireuse", "Bring the scout's lantern back to the Great Guardian")})
page("grand_gardien_spawn_egg", [
    "Grand Gardien : le disciple d'Aelthir, gardien du Temple du Jardin de Jade. Rien ne peut le blesser. Clic droit pour lui parler.",
    "Sa quête, « L'éclaireuse du gué » : demande qui manque à l'appel, puis « Montrez-moi le chemin ». Une flèche s'affiche au-dessus de ta vie et mène à un pont du Val (à 620 blocs au plus ; s'il n'y en a pas, un pont est bâti sur la rivière la plus proche). Clic droit sur l'éclaireuse pour ramasser sa lanterne, puis rapporte-la-lui.",
    "Récompense : 4 pains d'Ilun, 2 boissons d'orge mousseuse, une Lanterne de relève, 60 XP, un haut fait, le rang d'Allié et une page de plus chez le Gardien des mémoires. Chaque joueur fait la quête pour son compte. Place le Gardien dans le Val, pas trop loin d'une rivière.",
    "Sa journée, autour de l'endroit où il est posé : le matin il fait fleurir une jardinière de jade, le jour il se promène, le soir il fait sa ronde à la lanterne, la nuit il médite sur un banc du Temple (s'il les trouve à 16 blocs)."],
    ["Great Guardian: Aelthir's disciple, keeper of the Temple of the Jade Garden. Nothing can hurt him. Right-click to speak to him.",
     "His quest, \"The scout of the ford\": ask who is missing, then \"Show me the way\". An arrow appears over your health and leads to a bridge of the Vale (620 blocks away at most; if there is none, a bridge is built over the nearest river). Right-click the scout to pick up her lantern, then bring it back to him.",
     "Reward: 4 breads of Ilun, 2 frothy barley drinks, a Watch Lantern, 60 XP, an advancement, the rank of Ally and one more page with the Keeper of Memories. Each player does the quest on their own. Set the Guardian in the Vale, not too far from a river.",
     "His day, around the place where he is set down: in the morning he makes a jade planter bloom, by day he strolls, in the evening he makes his round with the lantern, at night he meditates on a Temple bench (if he finds them within 16 blocks)."])
page("lanterne_eteinte", ["Se trouve auprès de l'éclaireuse, sur le pont où mène la quête du Grand Gardien. Rapporte-la-lui. Si tu l'as perdue, une autre t'attend au même endroit tant que la quête n'est pas finie."],
     ["Found beside the scout, on the bridge the Great Guardian's quest leads to. Bring it back to him. If you lost it, another waits in the same place until the quest is over."])
# the Keeper's register: one more leaf, after the families' book
_m = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "behemothmoon_creatures", "memoires.json")
_l = [e for e in json.load(open(_m, encoding="utf-8")) if e["id"] != "eclaireuse"]; _i = [e["id"] for e in _l].index("familles")
_l.insert(_i, {"id": "eclaireuse", "chapitre": "Mon histoire", "renvoi": "legion", "si": "eclaireuse"}); json.dump(_l, open(_m, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
