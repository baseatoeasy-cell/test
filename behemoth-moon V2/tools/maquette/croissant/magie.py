"""Défenses magiques du Croissant (blocs nouveaux, textures déjà dans le mod) : pierre de garde (2 de haut), carillon de veille, cercle de repli (3 × 3). python3 croissant/magie.py"""
import json, os, math
from croissant.caleche import b, R
M = R+'models/block/croissant/'
def socle(): return [b([1,0,1],[15,2,15],'basalte'), b([2,2,2],[14,4,14],'gres'), b([3,4,3],[13,5,13],'laiton')]
def pierre(part, active=True):
    if part == 0:
        e = socle()+[b([4,5,4],[12,16,12],'ardoise'), b([3.7,7.4,3.7],[12.3,8.2,12.3],'laiton'), b([3.7,12.8,3.7],[12.3,13.6,12.3],'laiton')]
        for s in (3.5,11.9):                                     # un petit croissant en relief sur chaque face
            for a, c, y0, y1 in ((7,9.4,8.9,9.7),(6.2,7.6,9.5,11.5),(7,9.4,11.3,12.1)): e += [b([a,y0,s],[c,y1,s+.6],'argent'), b([s,y0,a],[s+.6,y1,c],'argent')]
        for x in (4,11): e += [b([x-.3,5,3.7],[x+1.3,16,4.7],'argent'), b([x-.3,5,11.3],[x+1.3,16,12.3],'argent')]
        return e
    e = [b([4.5,0,4.5],[11.5,2,11.5],'ardoise'), b([3.8,2,3.8],[12.2,3,12.2],'laiton')]
    # deux cornes : le croissant qui tient le cristal
    for s, x in ((-1,3),(1,13)):
        X = lambda a, c: (min(8+s*a,8+s*c), max(8+s*a,8+s*c))
        for (a, c), y0, y1 in (((3,5),3,5),((4.6,6.4),4.6,8),((5.4,7),7.6,11.4),((4.6,6.2),11,13.6),((3.2,5),13.2,15)): p, q = X(a, c); e.append(b([p,y0,7],[q,y1,9],'argent'))
    if active: e += [b([6.4,5.4,6.4],[9.6,11.4,9.6],'cristal', rot=((8,8,8),'y',45)), b([7,4.2,7],[9,12.8,9],'cristal')]
    else: e += [b([6.4,3,6.4],[9.6,4.6,9.6],'sombre', rot=((8,3,8),'y',22.5))]
    return e
def carillon():
    e = [b([1,0,5],[15,1.4,11],'basalte')]
    for x in (1.6,12.8): e += [b([x,1.4,7.2],[x+1.6,14,8.8],'chene'), b([x-.3,4,6.9],[x+1.9,5,9.1],'laiton')]
    e += [b([0.6,13.4,6.9],[15.4,15,9.1],'chene'), b([7,15,7.5],[9,16,8.5],'argent')]
    for i, (x, l) in enumerate(((4.2,5),(6.2,7),(8.2,8.4),(10.2,6))): e += [b([x+.6,12.2,7.7],[x+1,13.4,8.3],'fil'), b([x,12.2-l,7.2],[x+1.6,12.2,8.8],'cristal')]
    return e
def dessin():
    """48 × 48 : deux anneaux, huit signes, un croissant au milieu"""
    G = [[None]*48 for _ in range(48)]
    for z in range(48):
        for x in range(48):
            u, v = x-23.5, z-23.5; d = math.hypot(u, v); a = math.degrees(math.atan2(v, u)) % 45
            if 21.6 <= d < 23.4 or 15 <= d < 16.2: G[z][x] = 'argent'
            elif 17.4 <= d < 20.6 and (abs(a-22.5)*d*.01745 < .8 or (abs(d-19) < .7 and abs(a-22.5)*d*.01745 < 2.4)): G[z][x] = 'cristal'
            elif 16.2 <= d < 21.6 and min(a, 45-a)*d*.01745 < .55: G[z][x] = 'argent'
            elif d < 10 and math.hypot(u-4.2, v) > 7.6: G[z][x] = 'cristal'
            elif abs(u-6)+abs(v) < 2.2: G[z][x] = 'laiton'
    return G
def cercle(part, actif=True):
    G = dessin(); ox, oz = part % 3*16, part//3*16; e = []; fini = set()
    for z in range(16):
        x = 0
        while x < 16:
            t = G[oz+z][ox+x]
            if not t or (x,z) in fini: x += 1; continue
            X = x
            while X < 16 and G[oz+z][ox+X] == t and (X,z) not in fini: X += 1
            Z = z+1
            while Z < 16 and all(G[oz+Z][ox+i] == t and (i,Z) not in fini for i in range(x, X)): Z += 1
            fini |= {(i,k) for i in range(x, X) for k in range(z, Z)}; e.append(b([x,0,z],[X,.7 if t != 'cristal' else 1,Z], t, sans=('down',))); x = X
    return e
TX = dict(basalte='croissant/basalte', gres='croissant/gres', ardoise='croissant/ardoise_sombre', frise='croissant/frise', laiton='croissant/laiton', argent='croissant/silver', fil='croissant/fil', chene='croissant/chene', sombre='croissant/aubergine', cristal='crescent_spike')
def ecrit():
    tx = {k: 'behemothmoon:block/'+v for k, v in TX.items()}; w = lambda n, e: json.dump({'parent':'minecraft:block/block','render_type':'minecraft:cutout','textures':{**tx,'particle':tx['ardoise']},'elements':e}, open(M+n+'.json','w'))
    v = lambda m, y=0: dict(model='behemothmoon:block/croissant/'+m, **({'y': y} if y else {})); B = lambda n, d: json.dump({'variants': d}, open(R+f'blockstates/croissant_{n}.json','w'), indent=1); Y = dict(south=0, west=90, north=180, east=270)
    w('pierre_garde_0', pierre(0)); w('pierre_garde_1', pierre(1)); w('pierre_garde_1_vide', pierre(1, False)); w('carillon', carillon())
    for i in range(9): w(f'cercle_{i}', cercle(i))
    B('pierre_garde', {f'chargee={c},facing={f},part={p}': v(f'pierre_garde_{p}'+('_vide' if p and c == 'false' else ''), y) for c in ('true','false') for f, y in Y.items() for p in (0,1)})
    B('carillon', {f'facing={f}': v('carillon', y) for f, y in Y.items()}); B('cercle', {f'part={i}': v(f'cercle_{i}') for i in range(9)})
if __name__ == '__main__': ecrit(); print(len(pierre(0)), len(pierre(1)), len(carillon()), [len(cercle(i)) for i in range(9)])
