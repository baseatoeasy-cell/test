# v2.40.0 - the two versions in one (27/12): Khar'Zuul and his moon come into the mod's own texts, his spoils, the statue Fenwillow
import json as _j, os as _o
for _i, (_f, _e) in _j.load(open(_o.path.join(_o.path.dirname(_o.path.abspath(__file__)), "pages_khar_zuul.json"), encoding="utf-8")).items():
    page(_i, _f, _e)
_H = "block.behemothmoon.statue_de_fenwillow"
NAMES.update({
    _H: ("Statue de Fenwillow", "Fenwillow Statue"),
    _H + ".hint": ("Une vagabonde elfe, sculptée dans le jade", "An elven wanderer, carved in jade"),
    _H + ".credit": ("Sculpture : 6 (@Atahan3D), CC BY 4.0", "Sculpture: 6 (@Atahan3D), CC BY 4.0"),
    "item.behemothmoon.khar_zuul_spawn_egg": ("Œuf d'apparition de Khar'Zuul", "Khar'Zuul Spawn Egg"),
    "item.behemothmoon.ombre_khar_zuul_spawn_egg": ("Œuf d'apparition d'Ombre", "Shadow Spawn Egg"),
    "behemothmoon.kharzuul.butin": ("Khar'Zuul t'abandonne : %s", "Khar'Zuul leaves you: %s"),
    "behemothmoon.kharzuul.butin.rien": ("Khar'Zuul ne t'a rien laissé, cette fois.", "Khar'Zuul left you nothing, this time."),
    "behemothmoon.butin_boss.quand.premiere": ("Première victoire", "First victory"),
    "behemothmoon.butin_boss.quand.normal": ("Ensuite : trône ou Normal", "Then: throne or Normal"),
    "behemothmoon.butin_boss.quand.difficile": ("Revanche, Difficile", "Rematch, Hard"),
    "behemothmoon.butin_boss.quand.cauchemar": ("Revanche, Cauchemar", "Rematch, Nightmare"),
    "behemothmoon.butin_boss.chacun": ("Pour chaque joueur qui l'a vaincu", "For each player who beat him"),
    "behemothmoon.butin_boss.trone": ("sur son trône", "on his throne"),
    "advancements.behemothmoon.heritage_khar_zuul.title": ("Roi à la place du roi", "King in the King's Place"),
    "advancements.behemothmoon.heritage_khar_zuul.description": ("Forger la tenue du roi déchu complète", "Forge the whole suit of the Fallen King"),
})
page("statue_de_fenwillow", ["Une elfe vagabonde en jade, deux blocs de haut. Elle se tourne vers toi quand tu la poses. Il lui faut un sol plein et un bloc libre au-dessus. À la pioche ou à la main, elle se récupère entière.",
                             "D'après « FENWILLOW // The Meadowlight Wanderer », de 6 (@Atahan3D) sur Sketchfab, licence CC BY 4.0. Adaptée pour Béhémoon."],
     ["An elven wanderer in jade, two blocks high. She turns to you when you set her down. She needs solid ground and a free block above. With a pickaxe or by hand, she comes back whole.",
      "After \"FENWILLOW // The Meadowlight Wanderer\", by 6 (@Atahan3D) on Sketchfab, licence CC BY 4.0. Adapted for Behemoon."])
_A = ("Khar'Zuul n'est pas encore dans le monde : pour l'instant, on ne le trouve qu'en créatif.", "Khar'Zuul is not in the world yet: for now it is only found in creative.")
_N = 0
for _i in ("khar_zuul_meteor", "khar_zuul_bow", "khar_zuul_heart", "khar_zuul_helmet", "khar_zuul_chestplate", "khar_zuul_leggings", "khar_zuul_boots"):
    _f, _e = JEI[_i][0].split("|"), JEI[_i][1].split("|")
    _k = [n for n, x in enumerate(_f) if x == _A[0]]
    assert len(_k) == 1, (_i, _f, _e)
    if _i == "khar_zuul_meteor":
        _x = ("Laissé par Khar'Zuul, à chaque joueur qui l'a vaincu : un à la première victoire, puis 25 % de chances en Normal, 50 % en Difficile et 80 % en Cauchemar, où un second tombe 3 fois sur 10.",
              "Left by Khar'Zuul to each player who beat him: one at the first victory, then a 25% chance on Normal, 50% on Hard and 80% on Nightmare, where a second one falls 3 times in 10.")
    elif _i in ("khar_zuul_bow", "khar_zuul_heart"):
        _x = ("Très rare. Khar'Zuul laisse l'Arc des trois astres ou le Cœur noir, l'un des deux : 5 % de chances à la première victoire, 3 % en Normal, 8 % en Difficile, 15 % en Cauchemar.",
              "Very rare. Khar'Zuul leaves the Bow of Three Stars or the Black Heart, one of the two: a 5% chance at the first victory, 3% on Normal, 8% on Hard, 15% on Nightmare.")
    else:
        _x = ("Ses fragments viennent de Khar'Zuul : plus le combat est difficile, plus il en laisse. Toutes les chances sont dans la page « Butin des boss ».",
              "Its fragments come from Khar'Zuul: the harder the fight, the more of them he leaves. All the chances are on the \"Boss Spoils\" page.")
    _f[_k[0]], _e[_k[0]] = _x
    JEI[_i] = ("|".join(_f), "|".join(_e))
