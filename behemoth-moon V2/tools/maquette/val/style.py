"""Boîte à outils des maisons du Val : murs, planchers, escaliers intérieurs, fenêtres, meubles. x : est, z : sud (la rue), y=0 : le sol."""
import random
from plan import *
import toits, blocs
from toits import prisme
D4 = ('north','south','west','east')
class Maison(Plan):
    def __init__(s, graine=1):
        super().__init__(); s.R = random.Random(graine); s.colonnes = {}; s.DEDANS = []; s.OUVERT = []; s.BAIES = []
    # ---- matières
    def melange(s, noms, poids): return lambda *a: s.R.choices(noms, poids)[0]
    def pierre(s, *a): return s.R.choices(['lunar_stone_bricks','cobbled_lunar_stone','cracked_lunar_stone_bricks'], [6, 2.5 if a and a[1] < 2 else .8, 1.2])[0]
    def clair(s, *a): return s.R.choices(['val_pierre','val_brique'], [5, 1])[0]
    def log(s, x,y,z,X,Y,Z, a='y', bois='jade_log'): s.boite(x,y,z,X,Y,Z, bois, axis=a)
    # ---- gros œuvre
    def murs(s, x0,z0,x1,z1,y0,y1, mat, poteaux=(), sol=None, bois='jade_log', vider=True, fondation=True):
        """anneau de murs ; poteaux : [(x,z)] ou 'coins' ; sol : matière du plancher en y0-1"""
        if fondation and y0 == 1: s.boite(x0,-3,z0,x1,-1,z1,'cobbled_lunar_stone'); s.boite(x0,0,z0,x1,0,z1,'lunar_stone_bricks')
        if vider: s.vide(x0,y0,z0,x1,y1,z1)
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                if x in (x0,x1) or z in (z0,z1): s.boite(x,y0,z,x,y1,z,mat); s.colonnes[x,z] = mat
        if sol: s.boite(x0+1,y0-1,z0+1,x1-1,y0-1,z1-1,sol)
        if poteaux == 'coins': poteaux = [(x,z) for x in (x0,x1) for z in (z0,z1)]
        for x,z in poteaux: s.log(x,y0,z,x,y1,z,bois=bois)
    def ceinture(s, x0,z0,x1,z1,y, bois='jade_log'):
        """poutres horizontales tout autour"""
        s.log(x0,y,z0,x1,y,z0,'x',bois); s.log(x0,y,z1,x1,y,z1,'x',bois); s.log(x0,y,z0+1,x0,y,z1-1,'z',bois); s.log(x1,y,z0+1,x1,y,z1-1,'z',bois)
    def plancher(s, x0,z0,x1,z1,y, mat='val_boiserie'): s.boite(x0,y,z0,x1,y,z1,mat)
    def toit(s, *p, sauf=(), murs=True):
        g = s.g; toits.poser(s, p, sauf)
        if murs: toits.pignons(s, s.colonnes)
        s.g = g
    # ---- ouvertures
    def fenetre(s, x,y,z,f, h=1, volets=True, bac=None):
        for i in range(h): s.p(x,y+i,z,'val_ogive',facing=f)
        d = DV[f]; c = DV[CCW[f]]
        if volets:
            for k in (-1,1):
                for i in range(h):
                    q = (x+d[0]+k*c[0], y+i, z+d[2]+k*c[2])
                    if q not in s.b: s.volet(*q, f)
        if bac: s.bac(x+d[0], y-1, z+d[2], f, bac)
    def bac(s, x,y,z,f, fleur):
        """jardinière sous une fenêtre : terre tenue par une trappe et une console de bois"""
        s.p(x,y,z,'selenian_grass_block'); s.p(x,y+1,z,fleur); d = DV[f]
        for g in (f, CCW[f], OPP[CCW[f]]):
            q = (x+DV[g][0], y, z+DV[g][2])
            if q not in s.b: s.volet(*q, g)
    def entree(s, x,y,z,f, g='left', haut=True, ouverte=False):
        """f : le côté dehors"""
        s.porte(x,y,z,OPP[f],g,ouverte)
        if haut: s.p(x,y+2,z,'val_ogive',facing=f)
    def passage(s, x,y,z,h=2): s.vide(x,y,z,x,y+h-1,z)
    # ---- escalier intérieur : première marche en (x,y,z), monte vers f, perce le plancher et pose le garde-corps
    def escalier(s, x,y,z,f, n=4, mat='val_boiserie', garde='jade_fence', dessous=True, larg=1, cote=None):
        d = DV[f]; w = DV[cote] if cote else (0,0,0); F = y+n-1; trou = set()
        for l in range(larg):
            for k in range(n):
                X,Z = x+d[0]*k+w[0]*l, z+d[2]*k+w[2]*l
                s.vide(X,y+k,Z,X,max(F,y+k)+2,Z); s.marche(X,y+k,Z,mat,f)
                if dessous and k >= 1: s.marche(X,y+k-1,Z,mat,OPP[f],True)
                if k < n-1: trou.add((X,Z))
        sortie = {(x+d[0]*n+w[0]*l, z+d[2]*n+w[2]*l) for l in range(larg)}; bouts = {(x+d[0]*(n-1)+w[0]*l, z+d[2]*(n-1)+w[2]*l) for l in range(larg)}
        if garde:
            for X,Z in trou:
                for e in DV.values():
                    q = (X+e[0], Z+e[2])
                    if q not in trou | bouts | sortie and (q[0],F,q[1]) in s.b and (q[0],F+1,q[1]) not in s.b: s.p(q[0],F+1,q[1],garde)
    # ---- meubles et vie
    def lampe(s, x,y,z, sel=False): s.p(x,y,z,'val_lampe_sel_haute' if sel else 'val_lampe_miel_haute')
    def meuble(s, x,y,z,n,f='south',**k): s.p(x,y,z,n,facing=f,**k)
    def etagere(s, x,y,z,f,garni='pots'): s.p(x,y,z,'val_etagere',facing=f,garni=garni)
    def tablee(s, x,y,z,f='south',chaises=('north','south'),plat=True):
        s.p(x,y,z,'val_table',facing=f)
        if plat: s.p(x,y+1,z,'val_service',facing=f)
        for c in chaises: s.p(x+DV[c][0],y,z+DV[c][2],'val_chaise',facing=OPP[c])
    def etoffe(s, x,y,z,c,f='south',n=2):
        """y : le haut ; n : longueur en blocs"""
        for i in range(n): s.p(x,y-i,z,'val_etoffe',couleur=c,facing=f,partie='haut' if i == 0 else 'bas' if i == n-1 else 'milieu')
    def pnj(s, x,y,z,modele,yaw=0,geste='repos',t=0,**k): s.b[x,y,z] = (f'pnj:{modele}['+','.join(f'{a}={v}' for a,v in dict(geste=geste,t=t,yaw=yaw,**k).items())+']', s.g)
    def cheminee(s, x,z,y0,y1,mat='val_brique',feu=True):
        g = s.g; s.boite(x,y0,z,x,y1,z,mat); s.g = TOIT
        if feu:
            s.p(x,y1+1,z,'feu_val',facing='north',lit=True)
            for f,d in DV.items():
                if (x+d[0],y1+1,z+d[2]) not in s.b: s.volet(x+d[0],y1+1,z+d[2],f)
        s.g = g
    def cloture(s, x0,z0,x1,z1,y=1,sauf=(),mat='jade_fence'):
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                if (x in (x0,x1) or z in (z0,z1)) and (x,z) not in sauf and (x,y,z) not in s.b and (x,z) not in s.colonnes: s.p(x,y,z,mat)
    def portillon(s, x,z,f,ouvert=True): s.p(x,1,z,'jade_fence_gate',facing=f,in_wall=False,open=ouvert)
    def bassin(s, x0,z0,x1,z1,y=1):
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                h = 'west' if x == x0 else 'east' if x == x1 else None; v = 'north' if z == z0 else 'south' if z == z1 else None
                if h and v: s.p(x,y,z,'val_angle',facing={('west','north'):'north',('east','north'):'east',('east','south'):'south',('west','south'):'west'}[h,v])
                elif h or v: s.p(x,y,z,'val_rive',facing=h or v)
                else: s.p(x,y,z,'val_bassin')
                s.p(x,y-1,z,'val_pave')
    def eau(s, x0,z0,x1,z1,prof=1,fond='val_pave',bord='val_pave'):
        """bassin creusé dans le sol, plein d'eau"""
        for x in range(x0-1,x1+2):
            for z in range(z0-1,z1+2):
                b = x < x0 or x > x1 or z < z0 or z > z1
                for y in range(-prof-1, 1): s.p(x,y,z, bord if b and y == 0 else fond if b or y == -prof-1 else 'eau')
    def potence(s, x,z,f,h=3):
        s.boite(x,1,z,x,h,z,'jade_fence'); d = DV[f]; s.p(x+d[0],h,z+d[2],'jade_fence'); s.lampe(x+d[0],h-1,z+d[2])
    def fini(s):
        s.relier(lambda e: not e.startswith('pnj:') and blocs.masque(blocs.etat(e)) == 63 and 'leaves' not in e); return s.b
def rue(acces, parcelle, graine=7, largeur=5):
    """chemin de la rue (au sud de la parcelle) et accès aux portes ; acces : [(x, z)]"""
    x0,z0,x1,z1 = parcelle; b = z1+1
    def f(sol):
        r = random.Random(graine); o = {}; use = [(x, (z+b)/2, 2.4) for x,z in acces]+[(x0-8,b+2,2.2),(x1+6,b+3,2.6)]
        def mat(x,z):
            d = min(math.hypot(x-a, (z-c)*1.2)/q for a,c,q in use)+r.random()*.35
            return 'val_pave' if d < .85 else 'cobbled_lunar_stone' if d < 1.05 else 'selenian_path'
        for x in range(x0-14, x1+15):
            for z in range(b+round(.6*math.sin(x*.5)), b+largeur+round(.7*math.sin(x*.37+1))): o[x,z] = mat(x,z)
        for ax,az in acces:
            for z in range(az, b+1):
                for x in range(ax-1, ax+2):
                    if abs(x-ax) < 1 or r.random() < .55: o[x,z] = mat(x,z)
        return o
    return f
def fiche(qui, detail, avant, lore='rien à changer dans les textes.', neufs=''):
    p = lambda t: '<p>'+t+'</p>'
    return '<section><h2>Qui habite là</h2>'+p(qui)+p('Le détail à retenir : '+detail)+p('Il y a cinq minutes : '+avant)+'</section><section><h2>Lore</h2>'+p(lore[0].upper()+lore[1:])+'</section>'
