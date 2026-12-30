"""v2.47.0 - the pictures of JEI's "step by step" for the turrets and the prism's place. python3 photos.py <folder of the captures>"""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'v245'))
import photos
T, P = 'q251tourelles/plain_scarlet_q251_', 'q251prisme/plain_scarlet_q251_'
photos.PHOTOS = {'tourelle_baliste': (T + sys.argv[2] + '.jpg', 165, 235, 640), 'tourelle_soleil_1': (T + 'soleil_1.jpg', 330, 285, 420), 'tourelle_soleil_2': (T + 'soleil_2.jpg', 330, 285, 420),
                 'prisme_relique': (P + 'prisme_curios.jpg', 322, 336, 240)}
photos.main(sys.argv[1])
