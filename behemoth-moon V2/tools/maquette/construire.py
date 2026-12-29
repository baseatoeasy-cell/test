"""python3 construire.py val/tisserand [val/forgeron …] -o page.html [-t "Titre"] : une page avec ces bâtiments."""
import sys, os, importlib
sys.path[:0] = [os.path.dirname(os.path.realpath(__file__))]
import plan, maquette
def module(n): return importlib.import_module(n.replace('/', '.').removesuffix('.py'))
SITES = lambda m: getattr(m, 'SITES', None) or plan.SITES
def scenes(m, sites=None):
    o = []; x0,z0,x1,z1 = m.PARCELLE; M = 13; org = (M-x0, 12, M-z0); haut = max(k[1] for k in m.BAT)+org[1]+4; dim = [x1-x0+1+2*M, haut, z1-z0+1+2*M]
    c = [org[0]+(x0+x1)/2, org[1]+6, org[2]+(z0+z1)/2]; t = max(x1-x0, z1-z0, max(k[1] for k in m.BAT))
    vues = getattr(m, 'VUES', None) or [('Rue',.5,.35,1.75),('Façade',0,.15,1.6),('Est',1.45,.3,1.65),('Jardin',2.7,.45,1.75),('Ouest',-1.4,.3,1.65),('Dessus',0,1.5,2.2)]
    for q in sites or SITES(m):
        q = dict(q); q['naturel'] = q['naturel'](m.PARCELLE); q['arbres'] = q.get('arbres', lambda p: ())(m.PARCELLE) if getattr(m, 'SOLS', plan.VAL) is plan.VAL else ()          # arbres de jade : le Val seulement
        w, tops = plan.terrain(m.BAT, parcelle=m.PARCELLE, rue=getattr(m, 'rue', None), dim=dim, o=org, sols=getattr(m, 'SOLS', plan.VAL), **q)
        d = m.DEPART; o.append(dict(nom=q['nom'], monde=w, tops=tops, dim=dim, o=org, centre=c, entree=[d[0]+org[0], tops.get((d[0],d[2]),0)+1+org[1], d[2]+org[2], 3.0], vues=[dict(n=n, v=[a, b, k*t+4]) for n,a,b,k in vues]))
    return o
def batiment(m): return dict(id=m.__name__.split('.')[-1], nom=m.TITRE, sous=m.SOUS, fiche=m.FICHE, scenes=scenes(m))
if __name__ == '__main__':
    a = sys.argv[1:]; s = a[a.index('-o')+1] if '-o' in a else 'page.html'; ti = a[a.index('-t')+1] if '-t' in a else 'Maisons du Val'; noms = [n for i, n in enumerate(a) if n not in ('-o','-t') and (i == 0 or a[i-1] not in ('-o','-t'))]
    h = maquette.page(ti, "Maquettes 3D de bâtiments du mod Béhémoon, avec les blocs et les textures du mod. On en choisit un, on tourne autour, on enlève le toit, on marche dedans, on ouvre les portes, on passe à la nuit et on pointe des blocs pour laisser des remarques.", ti, [batiment(module(n)) for n in noms])
    open(s, 'w').write(h); print(s, len(h)//1024, 'Ko,', len(noms), 'bâtiment(s)')
