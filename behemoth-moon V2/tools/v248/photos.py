"""v2.48.0 - the pictures of JEI's "step by step" for the arsenal. python3 photos.py <folder of the captures> <number of the feast>"""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'v245'))
import photos
A = lambda d, n: f'q252{d}/plain_scarlet_q252_{n}.jpg'
photos.PHOTOS = {'arme_marque': (A('armesvue', 'marque'), 400, 180, 720), 'dragon_souffle': (A('lamesvue', 'souffle_1'), 280, 50, 1000), 'katana_pas': (A('lamesvue', 'katana_1'), 250, 150, 740),
                 'reliques_curios': (A('reliques', 'reliques_curios'), 360, 195, 460), 'marteau_cadre': (A('marteau', 'marteau_cadre'), 170, 30, 950), 'festin_table': (A('festin', 'festin_6'), 400, 230, 480),
                 'festin_table2': (A('festin', 'festin_' + sys.argv[2]), 400, 230, 480), 'automate_rayon': (A('automate', 'automate_rayon_1'), 470, 130, 560), 'automate': (A('automate', 'automate_pres'), 310, 175, 680)}
photos.main(sys.argv[1])
