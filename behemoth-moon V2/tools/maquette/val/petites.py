"""Petites structures dispersées dans le Val : ce qui leur est commun."""
from val.style import *
def sentier(points, parcelle, graine=5, large=1.1):
    """petit chemin de terre qui passe par ces points et s'en va vers le sud ; il s'efface avec la distance"""
    x0,z0,x1,z1 = parcelle; a = points[-1]; P = list(points)+[(a[0]+2, z1+4), (a[0]-1, z1+10), (a[0]+5, z1+16)]
    def f(sol):
        r = random.Random(graine); o = {}
        for (a,b),(c,d) in zip(P, P[1:]):
            n = int(max(abs(c-a), abs(d-b))*2)+1
            for i in range(n+1):
                u, v = a+(c-a)*i/n+.4*math.sin(i*.5), b+(d-b)*i/n; loin = max(0, v-z1)/14
                for x in range(math.floor(u-1), math.ceil(u+1)+1):
                    for z in range(math.floor(v-1), math.ceil(v+1)+1):
                        if math.hypot(x-u, z-v) < large and (x,z) not in o: o[x,z] = 'selenian_path' if r.random() > .12+loin*.6 else None
        return {k: e for k, e in o.items() if e}
    return f
def elaguer(s):
    """retire les feuilles qui ne tiennent plus à l'arbre"""
    L = {q for q,(e,_) in s.b.items() if 'leaves' in e}; vu = set(); F = [q for q,(e,_) in s.b.items() if 'jade_log' in e]
    while F:
        x,y,z = F.pop()
        for d in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
            q = (x+d[0],y+d[1],z+d[2])
            if q in L and q not in vu: vu.add(q); F.append(q)
    for q in L-vu: del s.b[q]
def petite(s, titre, fiche_, parcelle, depart, sous='Dans la nature', **k):
    """le module d'une petite structure, avec ses valeurs par défaut"""
    x0,z0,x1,z1 = parcelle
    d = dict(s=s, BAT=s.fini(), TITRE=titre, SOUS=sous, FICHE=fiche_, METIER=None, PARCELLE=parcelle, DEPART=depart, CENTRE=((x0+x1)//2,(z0+z1)//2), RECUL=26, DEDANS=[], OUVERT=[], TERRASSES=[], BAIES=[], PIECES={}, BUTS={}, rue=None)
    d.update(k); return d
def tas(s, x,z,l,h,axe='x',bois='jade_log',y=1):
    """tas de bûches : l bûches de large, h rangs"""
    for j in range(h):
        for i in range(l-j): s.p(x+(i+j//2 if axe == 'z' else 0), y+j, z+(i+j//2 if axe == 'x' else 0), bois, axis=axe)
