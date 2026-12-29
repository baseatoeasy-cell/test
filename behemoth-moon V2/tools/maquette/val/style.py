"""Boîte à outils des maisons du Val : murs, planchers, escaliers intérieurs, fenêtres, meubles. x : est, z : sud (la rue), y=0 : le sol."""
import random, os
from plan import *
import toits, blocs
from toits import prisme
D4 = ('north','south','west','east')
class Maison(Plan):
    def __init__(s, graine=1):
        super().__init__(); s.R = random.Random(graine); s.colonnes = {}; s.BAIES = []; s.perce = set(); s.butin = {}; s.interdit = set()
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
    def corps(s, x0,z0,x1,z1,n=2,bas=None,haut=None,pot='coins',pot2=None,sol='val_boiserie',h=3,bois='jade_log',tour=True):
        """un corps de bâtiment à n niveaux de h blocs ; rend la hauteur du dernier mur (l'égout du toit va à cette hauteur, un bloc dehors)"""
        s.g = BAS; s.murs(x0,z0,x1,z1,1,h,bas or s.pierre,pot,sol,bois); y = h
        for i in range(1,n):
            s.g = ETAGE; F = i*(h+1); s.plancher(x0,z0,x1,z1,F,sol)
            if tour: s.ceinture(x0,z0,x1,z1,F,bois)
            s.murs(x0,z0,x1,z1,F+1,F+h,haut or s.clair,pot2 or pot,bois=bois); y = F+h
        return y
    def poutres(s, x0,z0,x1,z1,y,axe,pas=3,bois='jade_log'):
        """poutres apparentes d'un mur à l'autre"""
        if axe == 'x':
            for z in range(z0,z1+1,pas): s.log(x0,y,z,x1,y,z,'x',bois)
        else:
            for x in range(x0,x1+1,pas): s.log(x,y,z0,x,y,z1,'z',bois)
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
        s.interdit |= {(x-d[0]+w[0]*l,y,z-d[2]+w[2]*l) for l in range(larg)} | {(q[0],F+1,q[1]) for q in sortie}
        if garde:
            for X,Z in trou:
                for e in DV.values():
                    q = (X+e[0], Z+e[2])
                    if q not in trou | bouts | sortie and (q[0],F,q[1]) in s.b and (q[0],F+1,q[1]) not in s.b: s.p(q[0],F+1,q[1],garde)
    def escalier_L(s, cx,cz,f1,f2,y, mat='val_boiserie', garde='jade_fence'):
        """escalier tournant pour les petites pièces : une marche vers f1, un palier dans l'angle (cx,cz), trois marches vers f2.
        Il faut libres : l'angle moins deux pas vers f1 (le départ) et l'angle plus quatre pas vers f2 (l'arrivée)."""
        a, b = DV[f1], DV[f2]; F = y+3; pt = lambda d,k: (cx+d[0]*k, cz+d[2]*k); trou = {(cx,cz), pt(b,1), pt(b,2)}
        for X,Z in trou: s.vide(X,y,Z,X,F+2,Z)
        X,Z = pt(a,-1); s.vide(X,y,Z,X,y+2,Z); s.marche(X,y,Z,mat,f1); s.p(cx,y,cz,'val_boiserie')
        for k in (1,2,3):
            X,Z = pt(b,k); s.vide(X,y+k,Z,X,max(F,y+k)+2,Z); s.marche(X,y+k,Z,mat,f2); s.marche(X,y+k-1,Z,mat,OPP[f2],True)
        s.vide(*(pt(a,-2)[0],y,pt(a,-2)[1])); libre = {pt(b,3), pt(b,4)}
        for X,Z in trou:
            for e in DV.values():
                q = (X+e[0], Z+e[2])
                if q not in trou | libre and (q[0],F,q[1]) in s.b and (q[0],F+1,q[1]) not in s.b: s.p(q[0],F+1,q[1],garde)
        s.interdit |= {(pt(a,-2)[0],y,pt(a,-2)[1]), (pt(b,4)[0],F+1,pt(b,4)[1])}
    def coffre(s, x,y,z,f,table):
        """coffre de jade ; f : le côté d'où on l'ouvre ; table : loot_tables/chests/val/<table>.json"""
        s.p(x,y,z,'jade_chest',facing=f); s.butin[x,y,z] = f'behemothmoon:chests/val/{table}'
    def vis(s, cx,cz,y,n, mat='val_boiserie', noyau='jade_log', depart=0):
        """escalier en vis dans une tour de 3 x 3 (centre cx,cz) : n marches, un palier plat à chaque angle ; pieds au départ à y. Rend le niveau d'arrivée."""
        T = [(-1,1),(-1,-1),(1,-1),(1,1)]; F = ('north','east','south','west'); s.log(cx,y,cz,cx,y+n-1,cz,bois=noyau)
        a,b = T[depart%4]; s.interdit.add((cx+a,y,cz+b)); trou = set()
        for k in range(n):
            q = (k+depart)%4; f = F[q]; (a,b),(c,d) = T[q],T[(q+1)%4]; s.marche(cx+(a+c)//2,y+k,cz+(b+d)//2,mat,f); s.p(cx+c,y+k,cz+d,mat)
        return y+n
    def lancette(s, x,y,z,f,sujet):
        """vitrail de 2 x 5 ; (x,y,z) : le coin bas, à gauche vu du dehors"""
        d = DV[CCW[f]]
        for p in range(10): s.p(x+d[0]*(p%2), y+p//2, z+d[2]*(p%2), 'val_vitrail', facing=f, part=p, sujet=sujet)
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
        g = s.g; s.boite(x,y0,z,x,y1,z,mat); s.perce |= {(x,y,z) for y in range(y0,y1+2)}; s.g = TOIT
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
    def pose(s, *q):
        """pose une liste (x,y,z,état)"""
        for x,y,z,e in q: s.p(x,y,z,e)
    def semis(s, x0,z0,x1,z1,plante,terre='selenian_farmland[moisture=7]'):
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                s.p(x,0,z,terre); p = plante(x,z) if callable(plante) else plante
                if p: s.p(x,1,z,p)
    def fleurs(s, l, y=1):
        for x,z,f in l:
            if (x,y,z) not in s.b: s.p(x,y,z,f)
    def console(s, x,y,z,mur):
        """console sculptée ; mur : le côté où elle s'accroche"""
        s.p(x,y,z,'val_arche',facing={'west':'south','north':'west','east':'north','south':'east'}[mur])
    def foyer(s, x,z,f,y=1,mat='val_brique',haut=3):
        """cheminée intérieure dans le mur : f regarde la pièce ; deux jambages, une hotte"""
        c = DV[CCW[f]]; d = DV[f]
        for k in (-1,0,1): s.boite(x+k*c[0],y,z+k*c[2],x+k*c[0],y+haut-1,z+k*c[2],mat)
        s.p(x,y,z,'feu_val',facing=f,lit=True); s.p(x+d[0],y+2,z+d[2],'val_corniche',facing=OPP[f]); s.p(x+d[0],y-1,z+d[2],'val_pave')
    def potence(s, x,z,f,h=3):
        s.boite(x,1,z,x,h,z,'jade_fence'); d = DV[f]; s.p(x+d[0],h,z+d[2],'jade_fence'); s.lampe(x+d[0],h-1,z+d[2])
    GARNI = {'salle': (['val_buffet','val_vase','val_archives','val_caisse'],['vaisselle','bocaux']), 'cuisine': (['val_tonneau','val_buffet','val_caisse','val_tonneau'],['vaisselle','bocaux','vaisselle']),
             'chambre': (['val_archives','val_buffet','val_vase','val_caisse'],['bocaux','etoffes']), 'atelier': (['val_tonneau','val_caisse','val_buffet'],['pots','bocaux','etoffes']), 'reserve': (['val_tonneau','val_caisse','bloc_frondes_sechees','val_caisse'],['pots','bocaux'])}
    def coupe(s, c, x0,z0,x1,z1,y):
        """poser quelque chose en c=(x,z) couperait-il la pièce en deux ? (portes, passages et pieds d'escalier compris)"""
        est = lambda q: s.b.get(q, ('',))[0]; mou = lambda e: not e or 'tapis' in e or 'pnj:' in e or '_door' in e or e == 'air'
        L = {(x,z) for x in range(x0-1,x1+2) for z in range(z0-1,z1+2) if mou(est((x,y,z))) and mou(est((x,y+1,z))) and est((x,y-1,z))}
        def morceaux(L):
            L = set(L); n = 0
            while L:
                n += 1; F = [L.pop()]
                while F:
                    a,b = F.pop()
                    for d in D4:
                        q = (a+DV[d][0], b+DV[d][2])
                        if q in L: L.remove(q); F.append(q)
            return n
        return c in L and morceaux(L-{c}) > morceaux(L)
    def garnir(s, x0,z0,x1,z1,y,theme='salle',plein=.75,haut=3,coffre=None):
        """remplit les murs nus d'une pièce (intérieur x0..x1, z0..z1, pieds à y) : meuble bas, étagère au-dessus ou tenture ; ne touche ni aux portes, ni aux marches, ni aux abords des lits et des postes"""
        import maquette
        g = s.g; s.g = BAS if y < 4 else ETAGE; sol, mur = s.GARNI[theme]; est = lambda q: s.b.get(q, ('',))[0]
        plein_ = lambda e: bool(e) and not e.startswith('pnj:') and blocs.masque(blocs.etat(e)) == 63
        cases = [(x,z) for x in range(x0,x1+1) for z in range(z0,z1+1)]
        if coffre: s.R.shuffle(cases)
        for x,z in cases:
            if True:
                if (x,y,z) in s.interdit or est((x,y,z)) or not est((x,y-1,z)) or 'escalier' in est((x,y-1,z)): continue
                v = [(d,(x+DV[d][0],z+DV[d][2])) for d in D4]
                voisins = [est((a,b,c)) for _,(a,c) in v for b in (y,y+1)]+[est((a,y-1,c)) for _,(a,c) in v]
                if any(e.startswith('jade_door') for a,c in ((x+2*DV[d][0],z+2*DV[d][2]) for d in D4) for e in [est((a,y,c))] if e and not est(((x+a)//2,y,(z+c)//2))) and s.R.random() < .7: continue
                if any(w in e for e in voisins for w in ('_door','escalier','_stairs','val_lit','pnj:','jade_fence','feu_','trapdoor')): continue
                if any(e.split('[')[0] in maquette.POSTES for e in voisins) or any(est((a,y,c)) == '' and not (x0 <= a <= x1 and z0 <= c <= z1) for _,(a,c) in v): continue
                murs = [d for d,(a,c) in v if not (x0 <= a <= x1 and z0 <= c <= z1) and est((a,y,c))]
                if not murs or not coffre and s.R.random() > plein: continue
                d = s.R.choice(murs); f = OPP[d]; a,c = x+DV[d][0], z+DV[d][2]; nu = [plein_(est((a,y+k,c))) and not est((x,y+k,z)) for k in range(haut)]+[False]*(3-haut); r = s.R.random()
                if coffre:
                    if est((x,y+1,z)) or est((x+DV[f][0],y,z+DV[f][2])) or s.coupe((x,z),x0,z0,x1,z1,y): continue
                    s.coffre(x,y,z,f,coffre); s.interdit.add((x+DV[f][0],y,z+DV[f][2])); s.g = g; return
                if nu[0] and nu[1] and nu[2] and r < .3 and theme != 'reserve' : s.tenture(x,y+1,z,s.R.choice(['ilun','jardin']),f); continue
                if r > .78:
                    if nu[2] and not est((x,y+1,z)): s.etagere(x,y+2,z,f,s.R.choice(mur))
                    continue
                m = s.R.choice(sol)
                if est((x,y+1,z)): continue
                # poser un meuble ici ne doit pas couper la pièce : les cases libres autour restent reliées entre elles
                tour = [(-1,-1),(0,-1),(1,-1),(1,0),(1,1),(0,1),(-1,1),(-1,0)]
                passe = lambda a,c: ('escalier' in est((a,y,c)) or 'escalier' in est((a,y-1,c)) or '_door' in est((a,y,c)) or not est((a,y,c)) or 'tapis' in est((a,y,c)) or 'pnj:' in est((a,y,c))) and bool(est((a,y-1,c)))
                L = [passe(x+i,z+k) for i,k in tour]
                if sum(L[i] and not L[(i+1)%8] for i in range(8)) > 1 or s.coupe((x,z),x0,z0,x1,z1,y): continue
                s.p(x,y,z,m,**({'facing':f} if m in ('val_buffet','val_archives') else {}))
                if m in ('val_caisse','val_tonneau') and s.R.random() < .3 and nu[1]: s.p(x,y+1,z,s.R.choice(['val_vase','val_caisse','bloc_mousse_douce']))
                elif m == 'val_buffet' and s.R.random() < .4: s.p(x,y+1,z,'val_vase')
                if nu[2] and s.R.random() < .6 and not est((x,y+2,z)): s.etagere(x,y+2,z,f,s.R.choice(mur))
        s.g = g
        assert not coffre, 'pas de place pour le coffre'
    def fini(s):
        # un tapis contre une porte de deux blocs relève l'habitant d'un seizième : sa tête touche le linteau
        est = lambda q: s.b.get(q, ('',))[0]
        for (x,y,z),v in list(s.b.items()):
            if '_door[' in v[0] and 'half=lower' in v[0]:
                for d in D4:
                    q = (x+DV[d][0],y,z+DV[d][2])
                    if est(q).startswith(('val_tapis','val_passage')): del s.b[q]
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
