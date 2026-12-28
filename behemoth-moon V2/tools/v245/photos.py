"""v2.45.0 - the pictures of JEI's "step by step": cut out of the captures of our own test client. python3 photos.py <folder of the captures>
Each: the capture, its corner, its width (the height follows: 64 x 38)."""
import os, sys
from PIL import Image, ImageEnhance
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'behemothmoon', 'textures', 'gui', 'guide')
PHOTOS = {
    'greffe_korvath': ('q247b/plain_scarlet_q247_greffe_korvath_0.jpg', 240, 165, 800), 'greffe_thalven': ('q247b/plain_scarlet_q247_greffe_thalven_0.jpg', 400, 200, 560), 'greffe_ysmera': ('q247b/plain_scarlet_q247_greffe_ysmera_1.jpg', 240, 165, 800),
    'greffe_legion': ('q247b/plain_scarlet_q247_greffe_legion_0.jpg', 280, 130, 760), 'greffe_khar_zuul': ('q247b/plain_scarlet_q247_greffe_khar_zuul_0.jpg', 160, 70, 960),
    'foyer': ('q249a/plain_scarlet_q249_foyer.jpg', 360, 150, 700), 'graines': ('q249jeigraines/plain_scarlet_q249_graines.jpg', 370, 180, 540), 'graine_heliorite': ('q249jeigraines/plain_scarlet_q249_graine_heliorite.jpg', 200, 160, 800),
    'faille': ('q249a/plain_scarlet_q249_faille_0.jpg', 430, 215, 420), 'faille_vague': ('q249failles/plain_scarlet_q249_faille_vague_2_2.jpg', 290, 200, 760), 'faille_butin': ('q249a/plain_scarlet_q249_faille_butin_0.jpg', 380, 290, 540), 'cle_sol': ('q249a/plain_scarlet_q249_faille_1.jpg', 430, 215, 420),
    'souvenir_choix': ('q247c/plain_scarlet_q247_niveaux_1.jpg', 200, 120, 880), 'souvenir_arene': ('q247c/plain_scarlet_q247_attente_1.jpg', 280, 150, 720), 'transcendance': ('q247b/plain_scarlet_q247_tenue_khar_zuul.jpg', 320, 215, 640),
}


def main(d):
    os.makedirs(OUT, exist_ok=True); n = 0
    for k, (f, x, y, w) in PHOTOS.items():
        f = os.path.join(d, f)
        if not os.path.exists(f): print('no', f); continue
        h = round(w * 38 / 64); im = Image.open(f).convert('RGB').crop((x, y, x + w, y + h)).resize((192, 114), Image.LANCZOS); im = ImageEnhance.Brightness(im).enhance(1.12)
        im.quantize(160, dither=Image.FLOYDSTEINBERG).save(os.path.join(OUT, k + '.png')); open(os.path.join(OUT, k + '.png.mcmeta'), 'w').write('{"texture":{"blur":true,"clamp":true}}'); n += 1
    print(n, 'pictures')


if __name__ == '__main__': main(sys.argv[1])
