"""v2.46.0 - the new pictures of JEI's "step by step". python3 photos.py <folder of the captures>"""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'v245'))
import photos
V = 'q250effetsblason/plain_scarlet_q250_'
photos.PHOTOS = {'sort_thalven': (V + 'effet_thalven_6.jpg', 370, 135, 540), 'sort_korvath': (V + 'effet_korvath_6.jpg', 370, 150, 540), 'sort_ysmera': (V + 'effet_ysmera_13.jpg', 480, 330, 380), 'sort_legion': (V + 'effet_legion_9.jpg', 370, 150, 540),
                 'sort_khar_zuul': (V + 'effet_khar_zuul_6.jpg', 340, 200, 600), 'blason_roue': (V + 'blason_roue_0.jpg', 270, 140, 740), 'blason_change': (V + 'blason_1.jpg', 380, 170, 560)}
photos.main(sys.argv[1])
