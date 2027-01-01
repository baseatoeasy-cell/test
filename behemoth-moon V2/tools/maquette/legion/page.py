"""python3 legion/page.py legion/tour_de_garde -o page.html -t "Titre" : comme construire.py, avec le ciel et la mer des Terres écarlates (couleurs des biomes du mod)."""
import sys, os
sys.path[:0] = [os.path.dirname(os.path.dirname(os.path.realpath(__file__)))]
import blocs, maquette, construire
_etat = blocs.etat
def etat(e): return tuple(dict(f, t='#couleur/B0221ACC') for f in _etat(e)) if e == 'eau' else _etat(e)
blocs.etat = etat
# l'afficheur commun arrondit les positions à 1/64 de bloc : deux faces à moins d'un quart de pixel se mélangent (gamelle, 30/12). Les bits perdus vont dans les deux octets libres du sommet.
PRECISION = (("s[i]=Math.round(v[0]*64);s[i+1]=Math.round(v[1]*64);s[i+2]=Math.round(v[2]*64);", "const A=Math.round(v[0]*2048),B2=Math.round(v[1]*2048),C2=Math.round(v[2]*2048);s[i]=A>>5;s[i+1]=B2>>5;s[i+2]=C2>>5;u[i+3]=(A&31)|((B2&31)<<5)|((C2&31)<<10);"),
             ("[[0,3,gl.SHORT,false,0],", "[[0,3,gl.SHORT,false,0],[3,1,gl.UNSIGNED_SHORT,false,6],"),
             ("layout(location=2)in vec3 l;uniform mat4 m;uniform vec3 o;", "layout(location=2)in vec3 l;layout(location=3)in float f;uniform mat4 m;uniform vec3 o;"),
             ("vec3 q=p/64.;u=t;", "vec3 q=(p+vec3(mod(f,32.),mod(floor(f/32.),32.),floor(f/1024.))/32.)/64.;u=t;"))
# le château fait 250 blocs de long : la brume et le recul de la caméra vont plus loin
LOIN = (('marche?120:400','marche?230:1000'),('Math.min(160,cam.dist','Math.min(420,cam.dist'))
def page(titre, noms):
    h = maquette.page(titre, "Maquette 3D d'un bâtiment de la Légion écarlate, avec les blocs et les textures du mod. On tourne autour, on enlève le toit, on marche dedans, on passe à la nuit et on pointe des blocs pour laisser des remarques.", titre, [construire.batiment(construire.module(n)) for n in noms])
    for a, b in (('"#BCEBDB", "#86C9D8", "#316A9B"','"#ED966E", "#C4624F", "#7A2F3A"'), ('"#345B65", "#182D48", "#090F24"','"#6B2E2C", "#3A1620", "#14070E"')):
        for x, y in ((a, b), (a.replace(', ', ','), b.replace(', ', ','))): h = h.replace(x, y)
    for a, b in PRECISION+LOIN:
        if a in h: h = h.replace(a, b)
        else: print('afficheur changé, précision non corrigée :', a[:50])
    return h
if __name__ == '__main__':
    a = sys.argv[1:]; s = a[a.index('-o')+1]; t = a[a.index('-t')+1]; noms = [n for i, n in enumerate(a) if n not in ('-o','-t') and (i == 0 or a[i-1] not in ('-o','-t'))]
    h = page(t, noms); assert '#ED966E' in h; open(s, 'w').write(h); print(s, len(h)//1024, 'Ko')
