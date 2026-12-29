"""python3 legion/page.py legion/tour_de_garde -o page.html -t "Titre" : comme construire.py, avec le ciel et la mer des Terres écarlates (couleurs des biomes du mod)."""
import sys, os
sys.path[:0] = [os.path.dirname(os.path.dirname(os.path.realpath(__file__)))]
import blocs, maquette, construire
_etat = blocs.etat
def etat(e): return tuple(dict(f, t='#couleur/B0221ACC') for f in _etat(e)) if e == 'eau' else _etat(e)
blocs.etat = etat
def page(titre, noms):
    h = maquette.page(titre, "Maquette 3D d'un bâtiment de la Légion écarlate, avec les blocs et les textures du mod. On tourne autour, on enlève le toit, on marche dedans, on passe à la nuit et on pointe des blocs pour laisser des remarques.", titre, [construire.batiment(construire.module(n)) for n in noms])
    for a, b in (('"#BCEBDB", "#86C9D8", "#316A9B"','"#ED966E", "#C4624F", "#7A2F3A"'), ('"#345B65", "#182D48", "#090F24"','"#6B2E2C", "#3A1620", "#14070E"')):
        for x, y in ((a, b), (a.replace(', ', ','), b.replace(', ', ','))): h = h.replace(x, y)
    return h
if __name__ == '__main__':
    a = sys.argv[1:]; s = a[a.index('-o')+1]; t = a[a.index('-t')+1]; noms = [n for i, n in enumerate(a) if n not in ('-o','-t') and (i == 0 or a[i-1] not in ('-o','-t'))]
    h = page(t, noms); assert '#ED966E' in h; open(s, 'w').write(h); print(s, len(h)//1024, 'Ko')
