"""Maisons en dur du Croissant (refuge) : briques du vieux port en bas, grès clair en haut, poteaux de bois-croissant, écailles de nuit."""
from val.style import Maison, prisme, DV, CCW, OPP, TOIT, ETAGE, BAS, JARDIN
BOIS = 'stripped_crescent_log'
class Abri(Maison):
    def m(s, x, y, z, n, f=None, **k): s.p(x, y, z, 'croissant_'+n if n[0] != ':' else n[1:], **({'facing': f} if f else {}), **k)
    def deux(s, n, x, y, z, f, **k):
        d = DV[CCW[f]]; s.p(x, y, z, n, facing=f, part=0, **k); s.p(x+d[0], y, z+d[2], n, facing=f, part=1, **k)
    def haut2(s, n, x, y, z, f):
        for i in (0,1): s.p(x, y+i, z, n, facing=f, part=i)
    def couche(s, x, y, z, f):
        d = DV[f]; s.p(x, y, z, 'croissant_matelas', facing=f, part='head'); s.p(x-d[0], y, z-d[2], 'croissant_matelas', facing=f, part='foot')
    def coffre(s, x, y, z, f, table='refuge'): s.p(x, y, z, 'crescent_chest', facing=f); s.butin[x,y,z] = f'behemothmoon:chests/croissant/{table}'
    def porte(s, x, y, z, f, g='left', ouverte=False):
        for i, h in enumerate(('lower','upper')): s.p(x, y+i, z, 'crescent_door', facing=f, half=h, hinge=g, open=ouverte, powered=False)
    def maison(s, x0, z0, x1, z1, b, porte, axe='x', fen=(), clair='croissant_gres', rive='croissant_quai'):
        """b : hauteur du sol ; porte : (x, z, côté dehors) ; fen : [(x, z, côté)]"""
        s.g = BAS; s.boite(x0, b-1, z0, x1, b-1, z1, 'croissant_ruines'); s.boite(x0, b, z0, x1, b, z1, 'croissant_ruines'); s.boite(x0+1, b, z0+1, x1-1, b, z1-1, 'croissant_quai')
        for x in range(x0, x1+1):
            for z in range(z0, z1+1):
                if x in (x0,x1) or z in (z0,z1):
                    bas = s.R.choices(['croissant_ruines','croissant_fissure'], [5,1])[0]; s.p(x, b+1, z, bas); s.p(x, b+2, z, clair); s.p(x, b+3, z, clair); s.colonnes[x,z] = clair
        for x in (x0,x1):
            for z in (z0,z1): s.log(x, b+1, z, x, b+3, z, bois=BOIS); s.colonnes[x,z] = clair
        x, z, f = porte; s.porte(x, b+1, z, OPP[f]); s.log(x, b+3, z, x, b+3, z, 'x' if f in ('north','south') else 'z', BOIS)
        for X, Z, F in fen: s.p(X, b+2, Z, 'croissant_hublot', facing=F)
        s.toit(prisme(x0-1, z0-1, x1+1, z1+1, b+3, axe=axe, mat='croissant_tuile', rive=rive, faite=False)); s.g = BAS
        if axe == 'x':                                             # une poutre et sa lanterne orange
            X = (x0+x1)//2; s.log(X, b+4, z0+1, X, b+4, z1-1, 'z', BOIS); s.p(X, b+3, (z0+z1)//2, 'croissant_lanterne_s')
        else: Z = (z0+z1)//2; s.log(x0+1, b+4, Z, x1-1, b+4, Z, 'x', BOIS); s.p((x0+x1)//2, b+3, Z, 'croissant_lanterne_s')
