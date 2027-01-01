"""v2.50.0 - the pictures of JEI's "step by step": Lunar Module, Behemoon Ironworks. python3 photos.py <folder of the captures>"""
import os, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'v245'))
import photos
A = lambda d, n: f'q254{d}/plain_scarlet_q253_{n}.jpg'
photos.PHOTOS = {
    'fours_rangee': (A('fours', 'fours'), 300, 140, 680), 'lien_four': (A('fours', 'lien_message'), 380, 270, 520), 'coffres_rangee': (A('fours', 'coffres'), 280, 170, 720),
    'coffre_ecran': (A('coffres', 'coffre_ecran'), 340, 70, 570), 'module_station': (A('mek', 'station'), 470, 120, 560)}
if __name__ == '__main__': photos.main(sys.argv[1])
