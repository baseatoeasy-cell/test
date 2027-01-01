"""Pièces de calèche (blocs nouveaux, textures déjà dans le mod) : roue 2 × 2, ridelle, bâche (flanc, courbe, dessus), brancard.
Dessinées tournées vers l'ouest : « facing » = vers l'extérieur ; pour le brancard et le dessus, voir plus bas."""
import json, os, math
R = os.path.join(os.path.dirname(os.path.realpath(__file__)), 'assets/behemothmoon/')
TX = 'chene brun miel ecorce laiton fil ecru creme voile lilas'.split(); T21 = math.tan(math.radians(11.25))
def b(a, c, t, rot=None, sans=()):
    x,y,z = a; X,Y,Z = c; m = lambda u: [max(0, min(16, round(v, 2))) for v in u]
    d = dict(up=[x,z,X,Z], down=[x,z,X,Z], north=[16-X,16-Y,16-x,16-y], south=[x,16-Y,X,16-y], west=[z,16-Y,Z,16-y], east=[16-Z,16-Y,16-z,16-y]); f = {}
    for k, u in d.items():
        if k in sans: continue
        L, H = u[2]-u[0], u[3]-u[1]; u0, v0 = u[0] % 16 if 0 <= u[0] else 0, u[1] if 0 <= u[1] else 0
        u0 = min(u0, max(0, 16-L)); v0 = min(v0 % 16, max(0, 16-H)); f[k] = dict(texture='#'+t, uv=m([u0, v0, min(16,u0+L), min(16,v0+H)]))
    e = {'from': [round(v,3) for v in a], 'to': [round(v,3) for v in c], 'faces': f}
    if rot: e['rotation'] = dict(origin=list(rot[0]), axis=rot[1], angle=rot[2])
    return e
def bande(a, c, axe='z', **k):
    """un pan de bâche : écru, une bande violette au milieu, un liseré de chaque côté"""
    o = []
    for t, p, q in (('ecru',0,5), ('creme',5,5.6), ('voile',5.6,10.4), ('creme',10.4,11), ('ecru',11,16)):
        A, C = list(a), list(c); A[2], C[2] = p, q; o.append(b(A, C, t, **k))
    return o
def roue(part, seule=False):
    n, h = part % 2, part // 2; cz = 0 if n else 16; cy = -1 if h else 15; R0 = 15; x0, x1 = 9.5, 12.5; e = []; s = 1 if n else -1; v = 1 if h else -1; o = (11, cy, cz)
    l = R0*T21
    def jante(cote, ang, demi=None):
        """cote : 'v' haut/bas, 'h' avant/arrière ; tourné de ang autour du moyeu"""
        A, C = -l, l
        if demi: A, C = (0, l) if demi > 0 else (-l, 0)
        if cote == 'v': y = (cy+v*(R0-2.4), cy+v*R0); return b([x0, min(y), cz+A], [x1, max(y), cz+C], 'chene', rot=(o,'x',ang) if ang else None)
        z = (cz+s*(R0-2.4), cz+s*R0); return b([x0, cy+A, min(z)], [x1, cy+C, max(z)], 'chene', rot=(o,'x',ang) if ang else None)
    # le quart de roue : 0, 22,5, 45, 67,5 et 90 degrés
    sg = v*s                                                    # sens de rotation qui va du vertical vers l'horizontal du même quart
    e += [jante('v', 0, demi=s), jante('v', 22.5*sg), jante('v', 45*sg), jante('h', -22.5*sg), jante('h', 0, demi=v)]
    y = (cy+v*1.5, cy+v*(R0-2)); z = (cz+s*1.5, cz+s*(R0-2)); r = .9
    e += [b([10.2,min(y),cz-(r if n==0 else 0)], [11.8,max(y),cz+(r if n else 0)], 'brun'), b([10.2,cy-(r if h==0 else 0),min(z)], [11.8,cy+(r if h else 0),max(z)], 'brun'), b([10.2,min(y),cz-r], [11.8,max(y),cz+r], 'brun', rot=(o,'x',45*sg))]
    m = lambda k, w: ([k[0], min(cy, cy+v*w), min(cz, cz+s*w)], [k[1], max(cy, cy+v*w), max(cz, cz+s*w)])
    e += [b(*m((8.6,13.4), 2.6), 'laiton'), b(*m((7.9,14.2), 1.4), 'miel')]
    if h and not seule: e += planche()
    elif not h and not seule: e.append(b(*m((13.4,17), 1.2), 'ecorce'))
    return e
def planche():
    return [b([14,0,0],[16,4.6,16],'chene'), b([14.3,4.6,0],[16,5.2,16],'brun'), b([14,5.2,0],[16,10.2,16],'chene'), b([13.4,10.2,0],[16.4,12,16],'miel'), b([13.2,0,6.8],[14,10.2,9.2],'brun'), b([13,3.4,7.4],[13.4,4.4,8.6],'laiton'), b([13,7.4,7.4],[13.4,8.4,8.6],'laiton')]
def couchee(part):
    """la roue à plat par terre : on échange l'épaisseur et la hauteur ; case i%2 au sud, i//2 à l'est"""
    o = []
    for q in roue(part, True):
        a, c = q['from'], q['to']; t = next(iter(q['faces'].values()))['texture'][1:]; r = q.get('rotation')
        o.append(b([a[1], a[0]-7.9, a[2]], [c[1], c[0]-7.9, c[2]], t, rot=((r['origin'][1], r['origin'][0]-7.9, r['origin'][2]), 'y', -r['angle']) if r else None))
    return o
flanc = bande([16,-4,0],[17.4,16,0]) + [b([17.2,-4,14.8],[18.2,16,16],'chene'), b([17.2,-4,0],[18.2,16,1.2],'chene')]
def arc(x, cote, ang, demi=False):
    l = 16*T21; o = (16,0,8)
    if cote == 'v': A, C = [0, 0 if demi else -l, 0], [1.4, l, 16]
    else: A, C = [16-l, 14.6, 0], [16 if demi else 16+l, 16, 16]
    r = (o,'z',ang) if ang else None; q = bande(A, C, rot=r)
    for z0, z1 in ((0,1.2),(14.8,16)):                          # arceaux de bois, dessous
        a, c = list(A), list(C); a[2], c[2] = z0, z1
        if cote == 'v': a[0], c[0] = 1.4, 2.4
        else: a[1], c[1] = 13.6, 14.6
        q.append(b(a, c, 'chene', rot=r))
    return q
courbe = arc(0,'v',0,True)+arc(0,'v',-22.5)+arc(0,'v',-45)+arc(0,'h',22.5)+arc(0,'h',0,True)
dessus = bande([0,14.6,0],[16,16,0]) + [b([0,13.6,0],[16,14.6,1.2],'chene'), b([0,13.6,14.8],[16,14.6,16],'chene')]
brancard = [b([6.4,9.4,0],[9.6,12.4,16],'chene'), b([6.1,9.1,3],[9.9,12.7,4],'fil'), b([6.1,9.1,4.4],[9.9,12.7,5.4],'fil')]
bout = [b([6.4,9.4,1.6],[9.6,12.4,16],'chene'), b([6.1,9.1,0],[9.9,12.7,1.8],'laiton'), b([7,0,3.4],[9,9.4,5.4],'brun'), b([6.4,0,2.9],[9.6,1,5.9],'ecorce'), b([6.1,9.1,9],[9.9,12.7,10],'fil')]
P = {'bache_flanc': flanc, 'bache_courbe': courbe, 'bache_dessus': dessus, 'ridelle': planche(), 'brancard': brancard, 'brancard_bout': bout, **{f'roue_{i}': roue(i) for i in range(4)}, **{f'roue_seule_{i}': roue(i, True) for i in range(4)}, **{f'roue_couchee_{i}': couchee(i) for i in range(4)}}
Y = dict(west=0, north=90, east=180, south=270); YN = dict(north=0, east=90, south=180, west=270)
def ecrit(): 
    M = R+'models/block/croissant/'; os.makedirs(M, exist_ok=True); tx = {k: f'behemothmoon:block/croissant/{k}' for k in TX}
    for n, e in P.items(): json.dump({'parent':'minecraft:block/block','render_type':'minecraft:solid','textures':{**tx,'particle':tx['chene']},'elements':e}, open(M+n+'.json','w'))
    v = lambda m, y: dict(model='behemothmoon:block/croissant/'+m, **({'y': y} if y else {})); B = lambda n, d: json.dump({'variants': d}, open(R+f'blockstates/croissant_{n}.json','w'), indent=1)
    for n in ('bache_flanc','bache_courbe','bache_dessus','ridelle'): B(n, {f'facing={f}': v(n, y) for f, y in Y.items()})
    # pose : montee (avec le bord de la caisse), seule (debout, sans planche), couchee (à plat)
    B('roue', {f'facing={f},part={i},pose={p}': v(m+str(i), 0 if p == 'couchee' else y) for f, y in Y.items() for i in range(4) for p, m in (('montee','roue_'),('seule','roue_seule_'),('couchee','roue_couchee_'))})
    B('brancard', {f'bout={t},facing={f}': v('brancard'+('_bout' if t == 'true' else ''), y) for f, y in YN.items() for t in ('true','false')})
if __name__ == '__main__': ecrit(); print({k: len(e) for k, e in P.items()})
