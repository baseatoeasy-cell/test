"""Toits sans trou : on calcule la hauteur de chaque colonne, puis on pose la coque et on bouche jusqu'au voisin le plus bas."""
from plan import DV
def prisme(x0, z0, x1, z1, y, montees=None, forme='pignon', axe='z', mat='val_tuile', rive='val_brique', bouts=(True, True), faite=True, bas=None):
    """x0..z1 : emprise avec le débord ; y : hauteur de l'égout ; montees : hausse de chaque rang ; axe : sens du faîte ; bas : côté bas d'un appentis"""
    return dict(x0=x0, z0=z0, x1=x1, z1=z1, y=y, montees=montees or [], forme=forme, axe=axe, mat=mat, rive=rive, bouts=bouts, faite=faite, bas=bas)
def rang(p, x, z):
    g, d, n, s = x-p['x0'], p['x1']-x, z-p['z0'], p['z1']-z
    if p['forme'] == 'appentis': i = {'west': g, 'east': d, 'north': n, 'south': s}[p['bas']]; return i, {'west': 'east', 'east': 'west', 'north': 'south', 'south': 'north'}[p['bas']], False
    if p['forme'] == 'croupe':
        i = min(g, d, n, s)
        if i == g == d or i == n == s: return i, None, True
        f = 'east' if i == g and g < d else 'west' if i == d and d < g else 'south' if i == n and n < s else 'north' if i == s and s < n else None
        return i, f, f is None
    a, b = (g, d) if p['axe'] == 'z' else (n, s); i = min(a, b)
    if a == b: return i, None, True
    return i, ({True: 'east', False: 'west'} if p['axe'] == 'z' else {True: 'south', False: 'north'})[a < b], False
PLEIN = {'jade': 'jade_planks'}
def poser(s, prismes, sauf=(), groupe=1):
    """sauf : volumes (x0,y0,z0,x1,y1,z1) d'un corps plus haut où ce toit ne doit pas entrer"""
    C = {}; s.g = groupe
    for k, p in enumerate(prismes):
        for x in range(p['x0'], p['x1']+1):
            for z in range(p['z0'], p['z1']+1):
                i, f, fa = rang(p, x, z); M = p['montees']; h = p['y']; j = i-1 if fa else i
                h += sum(M[q] if q < len(M) else 1 for q in range(j))
                bout = p['forme'] == 'pignon' and p['rive'] and ((p['bouts'][0] and (z == p['z0'] if p['axe'] == 'z' else x == p['x0'])) or (p['bouts'][1] and (z == p['z1'] if p['axe'] == 'z' else x == p['x1'])))
                if any(a <= x <= A and c <= z <= Z and b <= h <= B for a,b,c,A,B,Z in sauf): continue
                if (x,z) not in C or h+fa*.5 > C[x,z][0]+C[x,z][2]*.5: C[x,z] = (h, f, fa, p['rive'] if bout else p['mat'], k, p)
    s.surface = {**getattr(s, 'surface', {}), **{q: max(v[0], getattr(s, 'surface', {}).get(q, -99)) for q, v in C.items()}}
    for (x,z), (h, f, fa, mat, k, p) in C.items():
        if fa:
            s.p(x, h, z, PLEIN.get(mat, mat))
            if p['faite']: s.p(x, h+1, z, 'val_faitage', facing='east' if (p['axe'] == 'z' if p['forme'] == 'pignon' else p['x1']-p['x0'] < p['z1']-p['z0']) else 'south')
        else: s.marche(x, h, z, mat, f)
        bas = h
        for d in DV.values():
            v = C.get((x+d[0], z+d[2]))
            if v and v[0] < h: bas = min(bas, v[0]+(1 if v[4] == k and not v[2] else 0))
        for y in range(bas, h): s.p(x, y, z, PLEIN.get(mat, mat), force=(x,y,z) not in s.b or s.b[x,y,z][1] == groupe)
    return C
def pignons(s, colonnes, groupe=2):
    """monte les murs jusque sous le toit ; colonnes : {(x,z): matière}"""
    s.g = groupe
    for (x,z), m in colonnes.items():
        h = max((y for (a,y,b), v in s.b.items() if a == x and b == z and v[1] != 1), default=None); t = [y for (a,y,b), v in s.b.items() if a == x and b == z and v[1] == 1 and (h is None or y > h)]
        if h is None or not t: continue
        for y in range(h+1, min(t)): s.p(x, y, z, m(x,y,z) if callable(m) else m)
