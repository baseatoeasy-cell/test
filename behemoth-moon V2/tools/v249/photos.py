"""v2.49.0 - the pictures of JEI's "step by step" for the last twelve bonds. python3 photos.py <folder of the captures>"""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'v245'))
import photos
A = lambda d, n: f'q253{d}/plain_scarlet_q253_{n}.jpg'
photos.PHOTOS = {
    'automate_gemmes': (A('automate', 'automate_gemmes'), 330, 95, 620), 'automate_rayon': (A('automate', 'automate_rayon_0'), 400, 215, 460), 'nickel_noir': (A('nickel', 'nickel_noir'), 280, 30, 760),
    'etoile_chute': (A('etoile', 'etoile_chute_3'), 330, 150, 560), 'etoile_au_sol': (A('etoile', 'etoile_au_sol'), 440, 265, 400), 'bruleur': (A('create', 'bruleur'), 400, 170, 540), 'bruleur_bassine': (A('create', 'bruleur_bassine'), 350, 110, 760),
    'glyphe_sang': (A('glyphes', 'glyphe_sang_0'), 390, 90, 620), 'glyphe_jade': (A('glyphes', 'glyphe_jade_0'), 330, 90, 700), 'glyphe_maree': (A('glyphes', 'glyphe_maree_0'), 300, 130, 720), 'serment': (A('serment', 'serment'), 360, 150, 620),
    'serviteur': (A('serment', 'serviteur_2'), 20, 270, 480), 'picore_epaule': (A('picore', 'picore_epaule'), 430, 290, 380), 'picore_minerai': (A('picore', 'picore_minerai_2'), 400, 190, 440), 'releves': (A('goety', 'releves'), 250, 150, 780),
    'soif_nova': (A('soif', 'soif_nova_0'), 200, 230, 820), 'voiles_croissant': (A('pirate', 'pirate_voiles_1'), 240, 180, 800), 'boulet_basalte': (A('pirate', 'pirate_boulet_0'), 400, 200, 480)}
if __name__ == '__main__': photos.main(sys.argv[1])
