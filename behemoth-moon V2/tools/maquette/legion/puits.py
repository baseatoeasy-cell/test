"""Un puits de la Légion : chevalement de bois, escalier qui tourne autour de la cage, salle au fond. Sert au puits abandonné et à la mine du Croissant."""
from legion.style import *
F = -14                                                        # hauteur où l'on marche, au fond
def puits(s, ruine, roche, sol):
    R = s.R; s.roche = roche; bois = lambda: BO if not ruine or R.random() < .7 else 'charred_planks'
    s.g = BAS
    s.creuser(-10,F,-9,10,F+4,3,sol,.08); s.creuser(-3,F,-3,3,0,3,sol); s.vide(-3,F,-3,3,F+4,3); s.vide(-4,1,-4,4,3,4)
    # margelle et bouche du puits
    for x in range(-4,5):
        for z in range(-4,5):
            if max(abs(x),abs(z)) == 4: s.p(x,0,z,R4)
    # l'escalier : trois marches par côté, un palier à chaque coin
    COINS = [(-3,2),(2,2),(2,-3),(-3,-3)]; w = 1; k = 0
    def palier(c,w):
        for a in (0,1):
            for b in (0,1): s.p(c[0]+a,w-1,c[1]+b,bois())
    palier(COINS[0],1); palier(COINS[0],0)
    while w > F:
        i = k%4; c = COINS[i]
        for j in range(3):
            y = w-1-j
            for e in (0,1):
                x,z = [(-1+j,2+e),(2+e,1-j),(1-j,-3+e),(-3+e,-1+j)][i]; f = ['west','south','east','north'][i]
                s.vide(x,y+1,z,x,min(y+4,3),z); s.marche(x,y,z,BO,f)
                if y > F: s.marche(x,y-1,z,BO,OPP[f],True)
        w -= 3; k += 1
        if w > F: palier(COINS[k%4],w)
    # la cage au milieu : quatre poteaux, des claires-voies, la nacelle
    for x in (-1,1):
        for z in (-1,1): s.log(x,F,z,x,4,z)
    for x,z in ((0,-1),(0,1),(-1,0),(1,0)):
        s.boite(x,F+4,z,x,2,z,'charred_fence')
        for y in range(F+4,3,5): s.log(x,y,z,x,y,z,'x' if x == 0 else 'z')
        s.log(x,3,z,x,3,z,'x' if x == 0 else 'z')
    s.boite(0,F,0,0,-1,0,'air')
    haut = 14
    bas = F if ruine else 1
    for y in range(bas+2,haut): s.o(0,y,0,'chaine')
    s.p(0,bas,0,'raw_lunar_silver_block' if s.croissant else 'raw_sanguinite_block') if not ruine else None; s.p(0,bas+1,0,'legion_caisse',facing='north') if not ruine else s.p(0,F+2,0,'legion_chaine')
    if ruine: s.boite(0,F,0,0,F+3,0,'air'); s.marche(0,F,0,BO,'east')
    # le chevalement
    s.g = ETAGE
    for z in (-5,5):                                            # deux grands A de bois
        for a in (-1,1):
            for r,(y0,y1) in zip((6,5,4,3,2,1),((1,3),(3,5),(5,7),(7,9),(9,11),(11,13))):
                if ruine and z > 0 and (y0 > 5 if a > 0 else y0 > 8): continue
                s.log(a*r,y0,z,a*r,y1,z); s.marche(a*(r-1),y1-1,z,BO,'east' if a > 0 else 'west',True) if r > 1 and not (ruine and z > 0) else None
        if ruine and z > 0: s.log(-5,5,z,3,5,z,'x'); s.marche(3,6,z,BO,'east'); continue
        s.log(-4,5,z,4,5,z,'x'); s.log(-2,10,z,2,10,z,'x')
        s.log(0,11,z,0,14,z)
    for a in (-1,1):                                            # sablières entre les deux A
        s.log(a*5,5,-4,a*5,5,4 if not (ruine and a > 0) else -1,'z')
        s.log(a*2,10,-4,a*2,10,4 if not ruine else (1 if a < 0 else -2),'z')
    s.log(0,14,-6,0,14,6 if not ruine else 1,'z'); s.log(0,15,-6,0,15,6 if not ruine else -2,'z') if 0 else None
    if ruine:
        s.o(0,13,0,'chaine')
        ROUE = [(9,8),(9,9),(9,10),(13,8),(13,9),(13,10),(10,7),(11,7),(12,7),(10,11),(11,11)]
        for x,z in ROUE: s.p(x,1,z,BO)
        s.p(11,1,9,'legion_plaque'); s.log(10,1,9,10,1,9,'x'); s.log(11,1,8,11,1,8,'z'); s.log(11,1,10,11,1,10,'z'); s.p(12,1,9,BO+'_dalle',type='bottom')
    else:
        for y in (13,): s.o(0,y,0,'chaine')
        s.log(0,14,-2,0,14,2,'z')
        for x,y in ((-1,12),(1,12),(-1,16),(1,16),(-2,13),(-2,15),(2,13),(2,15),(0,16),(-2,14),(2,14)): s.p(x,y,0,BO)
        s.p(0,14,0,'legion_plaque'); s.log(-1,14,0,-1,14,0,'x'); s.log(1,14,0,1,14,0,'x'); s.log(0,15,0,0,15,0)
        toits.poser(s,[prisme(-2,-7,2,7,19,forme='pignon',axe='z',mat=TU,rive=BO,faite=False)]) if 0 else None
        s.boite(-1,15,-6,1,15,-4,TU+'_dalle',type='bottom'); s.boite(-1,15,4,1,15,6,TU+'_dalle',type='bottom')
    return s
def fond(s, mat):
    """la voie et les étais de la salle du bas"""
    s.g = BAS
    for x in (-7,7): s.etai(-8,2,F,5,'z',x,2)
    s.etai(-9,9,F,5,'x',-5,2)
def garde_corps(s):
    """barrière autour de la bouche ; on entre par le sud, au coin ouest"""
    for x in range(-4,5):
        for z in range(-4,5):
            if max(abs(x),abs(z)) == 4 and (x,z) not in ((-3,4),(-2,4)): s.p(x,1,z,'charred_fence')
    for x in (-4,-1): s.p(x,2,4,'charred_fence'); s.o(x,3,4,'lanterne') if x == -4 else None
