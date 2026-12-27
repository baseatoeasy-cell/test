"""v2.36.0 - names, JEI pages and words added or changed by Alexandre's message of 22/12 (after tools/v235/textes.py)."""
import json, os, glob
HERE = os.path.dirname(os.path.abspath(__file__))
NAMES, JEI = {}, {}


def page(i, fr, en):
    JEI[i] = ("|".join(fr), "|".join(en))


def lines(who, name, table):
    NAMES[f"dialogue.behemothmoon.{who}.nom"] = name
    for k, pair in table.items():
        NAMES[f"dialogue.behemothmoon.{who}.{k}"] = pair


# ------------------------------------------------------------------ Korvath, Ysmera: what they say
lines("korvath", ("Korvath", "Korvath"), {
    "reveil": ("On ne réveille pas le Bourreau pour rien.", "No one wakes the Executioner for nothing."),
    "defi": ("Tu oses défier le Bourreau des Légions ?", "You dare defy the Executioner of the Legions?"),
    "titans": ("Titans ! Debout !", "Titans! Rise!"),
    "charge": ("Hors de mon chemin !", "Out of my way!"),
    "force": ("Tu veux voir ma force ?", "You want to see my strength?"),
    "accord": ("Très bien.", "Very well."),
    "assez": ("Assez !", "Enough!"),
    "sentence": ("Que les Légions soient témoins de ton exécution !", "Let the Legions witness your execution!"),
    "verdict": ("À genoux !", "On your knees!"),
    "soin": ("Bois. Tu saigneras plus longtemps.", "Drink. You will bleed for longer."),
    "fuite": ("On ne fuit pas une sentence !", "No one outruns a sentence!"),
    "bouclier": ("Ton bouclier cédera avant mon bras.", "Your shield will give before my arm does."),
    "val": ("Le Val envoie encore des siens mourir ici.", "The Vale still sends its own to die here."),
    "mort": ("Au suivant.", "Next."),
    "fin": ("Je tiens encore debout. Frappe !", "I still stand. Strike!"),
    "pardon": ("Pardonnez-moi…", "Forgive me…"),
    "seigneur": ("Mon seigneur…", "My lord…")})
lines("ysmera", ("Ysmera", "Ysmera"), {
    "reveil": ("Tu as touché un fil. Je t'ai senti venir de loin.", "You touched a thread. I felt you coming from afar."),
    "defi": ("Un fil de plus. Voyons ce que vaut ton sang.", "One more thread. Let us see what your blood is worth."),
    "mages": ("Graveur, Aiguilleur : à vos places. Je dirige.", "Engraver, Needler: to your places. I lead."),
    "chaines": ("Ne bouge plus. Je couds.", "Hold still. I am sewing."),
    "rayon": ("Regarde-le bien, ce soleil. Il est rouge pour toi.", "Look well at this sun. It is red for you."),
    "feu": ("Le ciel aussi saigne.", "The sky bleeds too."),
    "spectres": ("Levez-vous. Vous me devez encore une bataille.", "Rise. You still owe me a battle."),
    "ascension": ("Tu as déchiré la toile. J'en tisserai une plus grande.", "You tore the web. I shall weave a greater one."),
    "eclipse": ("Assez. Je n'ai plus besoin de fil.", "Enough. I need no more thread."),
    "soin": ("Tu te recouds ? C'est mon métier, pas le tien.", "Mending yourself? That is my trade, not yours."),
    "fuite": ("Cours. Le fil est long.", "Run. The thread is long."),
    "bouclier": ("Cache-toi. Je passerai par les coutures.", "Hide. I will come through the seams."),
    "val": ("Un enfant du Val. Vos soigneuses ferment les plaies ; moi, je les ouvre.", "A child of the Vale. Your healers close wounds; I open them."),
    "mort": ("Un nœud, et c'est fini.", "One knot, and it is done."),
    "fin": ("Il me reste un fil. Un seul suffit.", "One thread left. One is enough."),
    "mort1": ("Le fil… s'arrête là.", "The thread… ends here."),
    "mort2": ("Il finira… l'ouvrage… sans moi.", "He will finish… the work… without me.")})

# ------------------------------------------------------------------ the vigil stones
NAMES.update({
    "block.behemothmoon.veille_de_korvath": ("Pierre de veille de Korvath", "Korvath's Vigil Stone"),
    "block.behemothmoon.veille_d_ysmera": ("Pierre de veille d'Ysmera", "Ysmera's Vigil Stone"),
    "block.behemothmoon.veille_du_chef": ("Pierre de veille du Chef des Légions", "Vigil Stone of the Lord of the Legions"),
    "behemothmoon.veille.eteinte": ("La pierre est froide. Un bloc de sanguinite la rallumerait.", "The stone is cold. A block of sanguinite would light it again."),
    "behemothmoon.veille.trone": ("Personne ne répond. À vaincre d'abord : %s.", "No one answers. First defeat: %s.")})
_V = (("À encastrer dans le sol d'un bâtiment (créatif) : le maître de la pierre y dort, tourné vers celui qui l'a posée. Entrer à moins de 9 blocs, en vue, le réveille ; un coup aussi. Si tout le monde meurt ou s'en va, il y revient dormir, soigné.",
       "Vaincu, la pierre s'éteint sept jours, puis il revient. Un bloc de sanguinite brûlé dessus (clic droit) la rallume tout de suite. Incassable en survie."),
      ("To set into the floor of a building (creative): the master of the stone sleeps on it, facing whoever placed it. Coming within 9 blocks, in sight, wakes him; so does a blow. If everyone dies or leaves, he goes back to sleep there, healed.",
       "Once he is beaten the stone goes out for seven days, then he returns. A block of sanguinite burnt on it (right-click) lights it again at once. Unbreakable in survival."))
page("veille_de_korvath", ["Korvath y attend, un genou à terre, appuyé sur son marteau."] + list(_V[0]), ["Korvath waits on it, one knee on the ground, leaning on his hammer."] + list(_V[1]))
page("veille_d_ysmera", ["Ysmera y dort dans un cocon de sang tendu par ses fils ; il éclate à ton arrivée."] + list(_V[0]), ["Ysmera sleeps on it in a cocoon of blood held by her threads; it bursts when you come."] + list(_V[1]))
page("veille_du_chef", ["Le Chef des Légions n'y paraît que si l'un des joueurs présents a déjà libéré Thalven et vaincu Korvath et Ysmera (leurs trois succès). Sinon la pierre reste vide, et te dit qui il te reste à vaincre."] + list(_V[0]),
     ["The Lord of the Legions only appears on it if one of the players there has already freed Thalven and beaten Korvath and Ysmera (their three advancements). Otherwise the stone stays empty, and tells you whom you still have to beat."] + list(_V[1]))

# ------------------------------------------------------------------ pages that change
page("golem_de_selenite_spawn_egg", [
    "Golem de sélénite : le protecteur du Val. Il se construit comme un golem de fer : quatre blocs de sélénite en T (deux au centre, un de chaque côté) et une citrouille sculptée posée en dernier, par un joueur. Il lui faut quatre blocs de haut et un peu d'espace.",
    "Il garde l'endroit où il est né (rondes de 12 blocs, poursuite de 32) contre les monstres, la Légion et ce qui chasse un Sélénien ou un joueur. Il ne se retourne jamais contre un joueur, et il attire sur lui la colère de la Légion.",
    "Un vrai rempart : 1 000 PV, 30 d'armure, et un tiers de chaque coup se perd dans la pierre. Au calme depuis 6 s, il se répare de 10 PV par seconde ; une gemme de sélénite lui en rend 80 (clic droit).",
    "Revers (34), soulèvement qui projette en l'air (43), fracas au sol contre un groupe (56). Le jour, au calme, il tend sa fleur à un enfant du Val qui passe. Ni butin ni expérience."],
    ["Selenite Golem: the Vale's protector. It is built like an iron golem: four selenite blocks in a T (two in the middle, one on each side) and a carved pumpkin set last, by a player. It needs four blocks of height and some space.",
     "It guards the place where it was born (rounds of 12 blocks, pursuit of 32) against monsters, the Legion and whatever hunts a Selenian or a player. It never turns on a player, and it draws the Legion's anger onto itself.",
     "A true rampart: 1,000 HP, 30 armour, and a third of every blow is lost in the stone. After 6 s of calm it mends 10 HP a second; a selenite gem gives it 80 back (right-click).",
     "Back-hand (34), a lift that throws into the air (43), a crash on the ground against a group (56). By day, at peace, it holds its flower out to a passing child of the Vale. No loot, no experience."])
page("korvath_spawn_egg", [
    "Korvath, le Bourreau Écarlate : le bras droit du Chef des Légions. Il veille sur sa pierre, un genou à terre ; posé par son œuf, il attend un clic droit ou un premier coup.",
    "Trois phases. Au défi, à 60 % puis à 40 % de sa vie, son armure change et il gagne en vitesse, en force et en défense (+15, +30, +40 %). Deux Titans se lèvent au défi, un autre à chaque phase, trois au plus ; ils se battent seuls.",
    "Il ne s'arrête presque jamais : trois à six coups de marteau enchaînés, charge à l'épaule de 5 à 20 blocs, bond, coup de pied qui brise la garde, lancer du marteau (écarte-toi quand il le lâche), parade suivie d'un contre si tu frappes sans réfléchir. Dès 60 % : tourbillon et Jugement écarlate. À 40 % : le Verdict des Légions, trois anneaux de feu à quitter avant leur éruption, puis une onde à sauter.",
    "Il s'en prend à celui qui lui fait le plus de mal, joueur, garde ou golem. Un bouclier arrête ses coups légers ; ses grands coups le brisent 5 s et passent à moitié. Il peut briser la pierre et la terre ordinaires sur son passage (règle mobGriefing).",
    "3 000 PV, 24 d'armure, 70 de dégâts à la base (jusqu'à 185 pour l'exécution de la troisième phase). Vaincu par un joueur : son Heaume, 4 à 6 blocs de sanguinite, 3 à 5 héliorites, 6 à 10 sanguinites brutes, 8 à 14 charbons lunaires, un Lingot du Verdict (parfois deux), une fois sur quatre son Marteau ou son Cor, 1 000 à 1 200 XP. Tous les joueurs à 48 blocs gagnent son succès."],
    ["Korvath, the Scarlet Executioner: the right hand of the Lord of the Legions. He keeps vigil on his stone, one knee on the ground; set down by his egg, he waits for a right-click or a first blow.",
     "Three phases. At the challenge, at 60% then at 40% of his life, his armour changes and he gains speed, strength and defence (+15, +30, +40%). Two Titans rise at the challenge, one more with each phase, three at most; they fight by themselves.",
     "He hardly ever stops: three to six hammer blows in a row, a shoulder charge from 5 to 20 blocks, a leap, a kick that breaks the guard, a hammer throw (step aside as it leaves his hand), a parry followed by a counter if you strike without thinking. From 60%: the whirl and the Scarlet Judgment. At 40%: the Verdict of the Legions, three rings of fire to leave before they erupt, then a wave to jump over.",
     "He goes for whoever hurts him most, player, guard or golem. A shield stops his light blows; his great ones break it for 5 s and go through by half. He may break ordinary stone and earth on his way (mobGriefing rule).",
     "3,000 HP, 24 armour, 70 damage at base (up to 185 for the third phase's execution). Defeated by a player: his Helm, 4 to 6 sanguinite blocks, 3 to 5 heliorite, 6 to 10 raw sanguinite, 8 to 14 lunar coal, a Verdict Ingot (sometimes two), one time in four his Hammer or his Horn, 1,000 to 1,200 XP. Every player within 48 blocks earns his advancement."])
page("ysmera_spawn_egg", [
    "Ysmera, la Tisseuse de Sang : la main gauche du Chef des Légions, maîtresse de ses mages. Elle dort sur sa pierre dans un cocon de sang ; posée par son œuf, elle attend un clic droit ou un premier coup. Prévois une grande arène à ciel ouvert.",
    "Trois tenues. Au défi, à 60 % puis à 40 % de sa vie, elle gagne en force (+15, +30, +40 %) et appelle un Graveur des sceaux et un Aiguilleur de sang. Pendant ses deux métamorphoses, rien ne peut la blesser.",
    "Rayon solaire (36 toutes les demi-secondes) : il suit celui qui lui fait le plus de mal ; un mur ou un bouclier levé l'arrête, et son dôme la protège tant qu'il brille. Feu céleste (80) : un sceau s'allume au sol une demi-seconde avant chaque chute, écarte-toi. Chaînes écarlates : tous les joueurs à moins de 16 blocs sont liés 20 s ; frappe tes propres chaînes (200 PV) pour te libérer plus tôt. Lames du gouffre : trois à cinq spectres ailés (24 PV, 15 de dégâts) qui s'éteignent au bout de 24 s.",
    "Si plus personne ne la combat pendant 10 s, elle reprend sa première tenue et toute sa vie.",
    "2 000 PV, 16 d'armure à la base ; moins solide que Korvath, elle frappe plus fort que lui, et ses dégâts montent de 15, 30 puis 40 %. Vaincue par un joueur : son Masque, 5 à 8 blocs de sanguinite, 5 à 8 héliorites, 10 à 16 charbons lunaires, un Soleil captif (parfois deux), une fois sur quatre son Grimoire ou son Bracelet, 1 500 à 1 800 XP. Tous les joueurs à 48 blocs gagnent son succès."],
    ["Ysmera, the Bloodweaver: the left hand of the Lord of the Legions, mistress of its mages. She sleeps on her stone in a cocoon of blood; set down by her egg, she waits for a right-click or a first blow. Plan a large arena under the open sky.",
     "Three attires. At the challenge, at 60% then at 40% of her life, she grows stronger (+15, +30, +40%) and calls a Seal Engraver and a Blood Needler. During her two metamorphoses, nothing can hurt her.",
     "Sun ray (36 every half second): it follows whoever hurts her most; a wall or a raised shield stops it, and her dome protects her for as long as it shines. Celestial fire (80): a seal lights up on the ground half a second before each fall, step aside. Scarlet chains: every player within 16 blocks is bound for 20 s; strike your own chains (200 HP) to break free sooner. Blades of the abyss: three to five flying wraiths (24 HP, 15 damage) that go out after 24 s.",
     "If no one fights her for 10 s, she takes back her first attire and all her life.",
     "2,000 HP, 16 armour at base; less sturdy than Korvath, she strikes harder than he does, and her damage rises by 15, 30 then 40%. Defeated by a player: her Mask, 5 to 8 sanguinite blocks, 5 to 8 heliorite, 10 to 16 lunar coal, a Captive Sun (sometimes two), one time in four her Grimoire or her Bracelet, 1,500 to 1,800 XP. Every player within 48 blocks earns her advancement."])

# further parts of this version bring their own words: tools/v236/textes_*.py
import importlib.util
for _f in sorted(glob.glob(os.path.join(HERE, "textes_*.py"))) + glob.glob(os.path.join(HERE, "..", "v237", "textes_*.py")) + glob.glob(os.path.join(HERE, "..", "v238", "textes_*.py")) + sorted(glob.glob(os.path.join(HERE, "..", "v240", "textes_*.py"))):
    _s = importlib.util.spec_from_file_location(os.path.basename(_f)[:-3] + "236", _f); _m = importlib.util.module_from_spec(_s); _m.page = page; _m.lines = lines; _m.NAMES = NAMES; _m.JEI = JEI; _s.loader.exec_module(_m)
