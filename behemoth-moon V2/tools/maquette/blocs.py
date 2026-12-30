"""Lit les blockstates, modèles et textures du mod et en tire des faces prêtes à dessiner.
Même règles que le jeu : héritage des modèles, uv par défaut, rotations, uvlock, multipart, cullface."""
import json, os, math, io, base64, functools
from PIL import Image
ICI = os.path.dirname(os.path.realpath(__file__))
ASSETS = os.path.join(ICI, '../../src/main/resources/assets')
RACINES = [ASSETS, os.path.join(ICI, 'nouveaux/assets')]        # blocs proposés, pas encore dans le mod
def chemin(p):
    for r in RACINES:
        if os.path.exists(f'{r}/{p}'): return f'{r}/{p}'
    raise KeyError('fichier absent : ' + p)
def nouveau(n): return not os.path.exists(f'{ASSETS}/behemothmoon/blockstates/{n}.json') and os.path.exists(f'{RACINES[1]}/behemothmoon/blockstates/{n}.json')
# meubles dessinés depuis un .glb par le mod : (geste au repos, tour en plus)
GLB = {'fauteuil_des_memoires': (None,0), 'pupitre_des_memoires': ('lire',0,0), 'banc_du_temple': (None,0), 'table_du_val': ('projection',0), 'jardiniere_de_jade': ('floraison',0), 'lanterne_de_releve': ('rallumer',0),
       'billot_auberge': ('repos',180), 'fourneau_auberge': ('repos',180), 'tireuse_auberge': ('repos',180), 'table_auberge': ('dresse',180), 'comptoir_auberge': ('repos',180), 'tabouret_val': ('repos',180), 'phonographe_ilun': ('repos',180)}
ESCALES = {'table_des_cartes': 2, 'marmite_des_escales': 1, 'table_du_voilier': 2, 'etendoir_du_croissant': 2, 'treuil_du_croissant': 1, 'table_des_ballots': 2}      # largeur
BOITE = set()                                                  # blocs montrés par une simple boîte, faute de modèle lisible
TOUR = {'south': 0, 'west': -90, 'north': -180, 'east': -270}
DIRS = ['down', 'up', 'north', 'south', 'west', 'east']
VEC = {'down': (0,-1,0), 'up': (0,1,0), 'north': (0,0,-1), 'south': (0,0,1), 'west': (-1,0,0), 'east': (1,0,0)}
FACE = {'down': 'WDS WDN EDN EDS', 'up': 'WUN WUS EUS EUN', 'north': 'EUN EDN WDN WUN',
        'south': 'WUS WDS EDS EUS', 'west': 'WUN WDN WDS WUS', 'east': 'EUS EDS EDN EUN'}

def bx(a, b, tex, cull=True, only=None):
    f = {}
    for d in only or DIRS:
        f[d] = {'texture': tex[d] if isinstance(tex, dict) else tex}
        if cull: f[d]['cullface'] = d
    return {'from': a, 'to': b, 'faces': f}
def m(els, tex=None, **k): return dict(elements=els, textures=tex or {}, **k)
BST = {'down': '#bottom', 'up': '#top', **{d: '#side' for d in DIRS[2:]}}
COL = {'down': '#end', 'up': '#end', **{d: '#side' for d in DIRS[2:]}}
def croix():
    r = {'origin': [8,8,8], 'axis': 'y', 'angle': 45, 'rescale': True}
    return [{'from': [.8,0,8], 'to': [15.2,16,8], 'rotation': r, 'shade': False, 'faces': {d: {'uv': [0,0,16,16], 'texture': '#cross'} for d in ('north','south')}},
            {'from': [8,0,.8], 'to': [8,16,15.2], 'rotation': r, 'shade': False, 'faces': {d: {'uv': [0,0,16,16], 'texture': '#cross'} for d in ('west','east')}}]
def culture():
    o = []
    for v in (4, 12):
        o.append({'from': [v,-1,0], 'to': [v,15,16], 'shade': False, 'faces': {d: {'uv': [0,0,16,16], 'texture': '#crop'} for d in ('west','east')}})
        o.append({'from': [0,-1,v], 'to': [16,15,v], 'shade': False, 'faces': {d: {'uv': [0,0,16,16], 'texture': '#crop'} for d in ('north','south')}})
    return o
VANILLA = {
 'block/block': {}, 'block/thin_block': {},
 'block/cube': m([bx([0,0,0],[16,16,16], {d: '#'+d for d in DIRS})]),
 'block/cube_all': m([bx([0,0,0],[16,16,16], '#all')]),
 'block/cube_column': m([bx([0,0,0],[16,16,16], COL)]),
 'block/cube_column_horizontal': m([bx([0,0,0],[16,16,16], COL)]),
 'block/cube_bottom_top': m([bx([0,0,0],[16,16,16], BST)]),
 'block/orientable': m([bx([0,0,0],[16,16,16], {'down':'#top','up':'#top','north':'#front','south':'#side','west':'#side','east':'#side'})]),
 'block/slab': m([bx([0,0,0],[16,8,16], BST)]), 'block/slab_top': m([bx([0,8,0],[16,16,16], BST)]),
 'block/stairs': m([bx([0,0,0],[16,8,16], BST), bx([8,8,0],[16,16,16], BST)]),
 'block/outer_stairs': m([bx([0,0,0],[16,8,16], BST), bx([8,8,8],[16,16,16], BST)]),
 'block/inner_stairs': m([bx([0,0,0],[16,8,16], BST), bx([8,8,0],[16,16,16], BST), bx([0,8,8],[8,16,16], BST)]),
 'block/cross': m(croix(), render_type='cutout'), 'block/crop': m(culture(), render_type='cutout'),
 'block/carpet': m([bx([0,0,0],[16,1,16], '#wool')]),
 'block/dirt_path': m([bx([0,0,0],[16,15,16], BST)]), 'block/template_farmland': m([bx([0,0,0],[16,15,16], {'down':'#dirt','up':'#top',**{d:'#dirt' for d in DIRS[2:]}})]),
 'block/fence_post': m([bx([6,0,6],[10,16,10], '#texture')]),
 'block/fence_side': m([bx([7,12,0],[9,15,9], '#texture'), bx([7,6,0],[9,9,9], '#texture')]),
 'block/template_fence_gate': m([bx([0,5,7],[2,16,9],'#texture',0), bx([14,5,7],[16,16,9],'#texture',0), bx([6,6,7],[8,15,9],'#texture',0), bx([8,6,7],[10,15,9],'#texture',0),
     bx([2,6,7],[6,9,9],'#texture',0), bx([2,12,7],[6,15,9],'#texture',0), bx([10,6,7],[14,9,9],'#texture',0), bx([10,12,7],[14,15,9],'#texture',0)]),
 'block/template_fence_gate_open': m([bx([0,5,7],[2,16,9],'#texture',0), bx([14,5,7],[16,16,9],'#texture',0), bx([0,6,13],[2,15,15],'#texture',0), bx([14,6,13],[16,15,15],'#texture',0),
     bx([0,6,9],[2,9,13],'#texture',0), bx([0,12,9],[2,15,13],'#texture',0), bx([14,6,9],[16,9,13],'#texture',0), bx([14,12,9],[16,15,13],'#texture',0)]),
 'block/lily_pad': m([{'from':[0,.25,0],'to':[16,.25,16],'faces':{'up':{'uv':[0,0,16,16],'texture':'#texture'},'down':{'uv':[0,16,16,0],'texture':'#texture'}}}], render_type='cutout'),
 'block/button': m([bx([5,0,6],[11,2,10], '#texture', 0)]), 'block/pressure_plate_up': m([bx([1,0,1],[15,1,15], '#texture', 0)]),
}

@functools.lru_cache(None)
def modele(nom):
    if ':' not in nom: nom = 'minecraft:' + nom
    ns, p = nom.split(':')
    if ns == 'minecraft':
        if p not in VANILLA: raise KeyError('modèle vanilla non géré : ' + p)
        return VANILLA[p]
    d = json.load(open(chemin(f'{ns}/models/{p}.json')))
    if 'loader' in d: raise KeyError('modèle OBJ non géré : ' + nom)
    b = modele(d['parent']) if 'parent' in d else {}
    r = dict(b); r.update({k: v for k, v in d.items() if k != 'textures'})
    r['textures'] = {**b.get('textures', {}), **d.get('textures', {})}
    return r

def rot(v, axe, deg):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a); x, y, z = v
    if axe == 'x': return (x, y*c - z*s, y*s + z*c)
    if axe == 'y': return (x*c + z*s, y, -x*s + z*c)
    return (x*c - y*s, x*s + y*c, z)
def autour(v, o, axe, deg):
    r = rot([v[i]-o[i] for i in range(3)], axe, deg); return tuple(r[i]+o[i] for i in range(3))
def dir_de(n): return max(DIRS, key=lambda d: sum(n[i]*VEC[d][i] for i in range(3)))
def tourne_dir(d, X, Y): return dir_de(rot(rot(VEC[d], 'x', -X), 'y', -Y))
def uv_defaut(d, a, b):
    (x1,y1,z1), (x2,y2,z2) = a, b
    return {'down': (x1,16-z2,x2,16-z1), 'up': (x1,z1,x2,z2), 'north': (16-x2,16-y2,16-x1,16-y1),
            'south': (x1,16-y2,x2,16-y1), 'west': (z1,16-y2,z2,16-y1), 'east': (16-z2,16-y2,16-z1,16-y1)}[d]
def uv_monde(d, p):
    x, y, z = p
    return {'down': (x,16-z), 'up': (x,z), 'north': (16-x,16-y), 'south': (x,16-y), 'west': (z,16-y), 'east': (16-z,16-y)}[d]

@functools.lru_cache(None)
def image(nom):
    if nom.startswith('#couleur'):
        c = nom.split('/')[1]; im = Image.new('RGBA', (16,16), tuple(int(c[i:i+2],16) for i in range(0, len(c), 2)))
        px = im.load()
        for i in range(16):
            for j in range(16):
                k = 1 + .05*math.sin(i*.8+math.sin(j*.8)*1.5); r = px[i,j]; px[i,j] = tuple(min(255,int(q*k)) for q in r[:3]) + (r[3],)
        return im
    if nom.startswith('glb:'):
        import glb, ast; f, i = nom[4:].split('#'); return glb.image(f'{ASSETS}/behemothmoon/creatures/{f}.glb', ast.literal_eval(i))
    ns, p = nom.split(':') if ':' in nom else ('minecraft', nom)
    f = chemin(f'{ns}/textures/{p}.png'); im = Image.open(f).convert('RGBA')
    if os.path.exists(f + '.mcmeta') and 'animation' in open(f + '.mcmeta').read(): im = im.crop((0,0,im.width,im.width))
    return im

def faces(nom, X=0, Y=0, uvlock=False):
    M = modele(nom); T = M.get('textures', {}); out = []
    rt = (M.get('render_type') or 'solid').split(':')[-1]
    if not M.get('elements'): raise KeyError('aucune géométrie (dessiné par un renderer du mod) : ' + nom)
    def tex(t):
        while t.startswith('#'): t = T[t[1:]]
        return t
    for e in M['elements']:
        a, b = e['from'], e['to']; r = e.get('rotation')
        for d, f in e['faces'].items():
            if f['texture'].lstrip('#') not in T and f['texture'].startswith('#'): continue
            uv = f.get('uv') or uv_defaut(d, a, b); q = f.get('rotation', 0)//90; vs = []
            for i, c in enumerate(FACE[d].split()):
                p = (a[0] if c[0]=='W' else b[0], a[1] if c[1]=='D' else b[1], a[2] if c[2]=='N' else b[2])
                k = (i+q) % 4; u = uv[0] if k in (0,1) else uv[2]; v = uv[1] if k in (0,3) else uv[3]
                vs.append([p, u, v])
            n = VEC[d]
            if r and r['angle']:
                for w in vs:
                    p = autour(w[0], r['origin'], r['axis'], r['angle'])
                    if r.get('rescale'):
                        s = 1/math.cos(math.radians(abs(r['angle']))); o = r['origin']
                        p = tuple(p[i] if 'xyz'[i]==r['axis'] else (p[i]-o[i])*s+o[i] for i in range(3))
                    w[0] = p
                n = rot(n, r['axis'], r['angle'])
            for w in vs: w[0] = autour(autour(w[0], (8,8,8), 'x', -X), (8,8,8), 'y', -Y)
            n = rot(rot(n, 'x', -X), 'y', -Y); D = dir_de(n); plat = sum(n[i]*VEC[D][i] for i in range(3)) > .999
            if uvlock and plat and (X or Y):
                for w in vs: w[1], w[2] = uv_monde(D, w[0])
            c = f.get('cullface'); c = tourne_dir(c, X, Y) if c in DIRS else None
            fd = {**e.get('forge_data', {}), **f.get('forge_data', {})}
            out.append(dict(v=[(w[0], w[1], w[2]) for w in vs], t=tex(f['texture']), d=D, plat=plat, n=n, cull=c,
                            lum=fd.get('block_light', 0), ombre=e.get('shade', True), rt=rt))
    return out

def lire(etat):
    if '[' not in etat: return etat, {}
    n, r = etat[:-1].split('[', 1); return n, dict(kv.split('=') for kv in r.split(',') if kv)

@functools.lru_cache(None)
def etat(s):
    """« val_tuile_escalier[facing=east,half=bottom,shape=straight] » → liste de faces."""
    n, p = lire(s)
    if n == 'eau': return tuple([dict(f, t='#couleur/23A79BB8', rt='translucent', ombre=False) for f in cube_eau()])
    if n.startswith('pnj:'): return depuis_glb(n[4:], p.get('geste','repos'), float(p.get('t',0)), -float(p.get('yaw',0)), float(p.get('taille',1)), float(p.get('dx',0)), float(p.get('dy',0)), float(p.get('dz',0)))
    if n in GLB: g = GLB[n]; return depuis_glb(n, g[0], g[2] if len(g) > 2 else None, TOUR[p.get('facing','south')]+g[1])
    if n in ESCALES:
        f = p.get('facing','south'); c = {'north': (-1,0), 'west': (0,1), 'south': (1,0), 'east': (0,-1)}[f]
        if p.get('part','0') != '0': return (dict(v=[((8,8,8),0,0)]*4, t='behemothmoon:block/crescent_planks', d='up', plat=False, n=(0,1,0), cull=None, lum=0, ombre=True, rt='cutout'),)
        k = .5 if ESCALES[n] == 2 else 0; return depuis_glb('etendoir_'+p.get('poissons','2') if n.startswith('etendoir') else n, None, 0, TOUR[f]-180, dx=c[0]*k, dz=c[1]*k)
    if n.endswith('_chest'): return coffre(n[:-6], p.get('facing','south'))
    try: return etat_json(n, p, s)
    except KeyError as x:
        if 'aucune géométrie' not in str(x) and 'OBJ' not in str(x) and 'vanilla' not in str(x): raise
        if p.get('open') == 'true' and 'aucune' in str(x) or n == 'val_grande_porte' and p.get('open') == 'true': return (dict(v=[((8,8,8),0,0)]*4, t='behemothmoon:block/crescent_planks', d='up', plat=False, n=(0,1,0), cull=None, lum=0, ombre=True, rt='cutout'),)      # le vide au milieu d'une grande porte ouverte
        BOITE.add(n); from formes import COLL; b = (COLL.get(n) or [(0,0,0,16,16,16)])[0]; T = json.load(open(chemin(f'behemothmoon/models/block/{n}.json'))).get('textures', {}) if os.path.exists(f'{ASSETS}/behemothmoon/models/block/{n}.json') else {}
        t = next((v for v in T.values() if ':block/' in v and os.path.exists(f"{ASSETS}/behemothmoon/textures/{v.split(':')[1]}.png")), 'behemothmoon:block/jade_planks')
        return tuple(dict(v=[(((b[0] if c[0]=='W' else b[3]), (b[1] if c[1]=='D' else b[4]), (b[2] if c[2]=='N' else b[5])), 0 if i < 2 else 16, 0 if i in (0,3) else 16) for i, c in enumerate(FACE[d].split())], t=t, d=d, plat=True, n=VEC[d], cull=None, lum=0, ombre=True, rt='cutout') for d in DIRS)
def coffre(bois, f):
    """le coffre du mod, comme son renderer : une cuve, un couvercle, une serrure"""
    o = []; t = f'behemothmoon:entity/chest/{bois}'
    for (x,y,z,w,h,d), (U,V) in (((1,0,1,14,10,14),(0,19)), ((1,9,1,14,5,14),(0,0)), ((7,8,15,2,4,1),(0,0))):
        R = {'west': (U,V+d,d,h), 'south': (U+d,V+d,w,h), 'east': (U+d+w,V+d,d,h), 'north': (U+2*d+w,V+d,w,h), 'down': (U+d,V,w,d), 'up': (U+d+w,V,w,d)}
        for q, (a,b,l,k) in R.items():
            v = []
            for i, c in enumerate(FACE[q].split()):
                p = (x if c[0]=='W' else x+w, y if c[1]=='D' else y+h, z if c[2]=='N' else z+d); u = a if i < 2 else a+l; r = b+k if i in (0,3) else b
                v.append((autour(p, (8,8,8), 'y', TOUR[f]), u/4, r/4))
            n = rot(VEC[q], 'y', TOUR[f]); o.append(dict(v=v, t=t, d=dir_de(n), plat=True, n=n, cull=None, lum=0, ombre=True, rt='cutout'))
    return tuple(o)
def etat_json(n, p, s):
    B = json.load(open(chemin(f'behemothmoon/blockstates/{n}.json'))); out = []
    def met(a):
        a = a[0] if isinstance(a, list) else a
        out.extend(faces(a['model'], a.get('x',0), a.get('y',0), a.get('uvlock',False)))
    if 'variants' in B:
        ok = [k for k in B['variants'] if all(p.get(kv.split('=')[0]) == kv.split('=')[1] for kv in k.split(',') if '=' in kv)]
        if not ok: raise KeyError(f'état inconnu : {s} (exemples : {list(B["variants"])[:3]})')
        met(B['variants'][ok[0]])
    else:
        def vrai(w):
            if 'OR' in w: return any(vrai(x) for x in w['OR'])
            return all(p.get(k, 'false') in str(v).lower().split('|') for k, v in w.items())
        for q in B['multipart']:
            if 'when' not in q or vrai(q['when']): met(q['apply'])
    if not out: raise KeyError(f'état sans aucune pièce : {s} (propriétés possibles dans {n}.json)')
    return tuple(out)
def cube_eau():
    v = []
    for d in DIRS:
        v.append(dict(v=[((0 if c[0]=='W' else 16, 0 if c[1]=='D' else 14, 0 if c[2]=='N' else 16), 0 if i<2 else 16, 0 if i in(0,3) else 16) for i, c in enumerate(FACE[d].split())],
                      d=d, plat=True, n=VEC[d], cull=None if d=='up' else d, lum=0))
    return v

def masque(fs):
    """Bits des côtés entièrement couverts par des faces opaques au ras du bloc (lumière et faces cachées)."""
    M = 0
    for i, d in enumerate(DIRS):
        ax = [j for j in range(3) if VEC[d][j]][0]; bord = 16 if VEC[d][ax] > 0 else 0
        g = [[0]*16 for _ in range(16)]
        for f in fs:
            if f['d'] != d or not f['plat'] or f['rt'] == 'translucent' or any(abs(w[0][ax]-bord) > .01 for w in f['v']): continue
            if image(f['t']).getextrema()[3][0] < 250: continue
            o = [j for j in range(3) if j != ax]
            lo = [min(w[0][j] for w in f['v']) for j in o]; hi = [max(w[0][j] for w in f['v']) for j in o]
            for a in range(max(0,round(lo[0])), min(16,round(hi[0]))):
                for b in range(max(0,round(lo[1])), min(16,round(hi[1]))): g[a][b] = 1
        if all(all(r) for r in g): M |= 1 << i
    return M

def atlas(noms, large=4096, bord=8):
    """Une seule image ; chaque texture a une marge recopiée pour rester nette de loin."""
    noms = sorted(noms, key=lambda n: (-image(n).height, n)); x = y = h = 0; pos = {}
    for n in noms:
        im = image(n); w, H = im.width+2*bord, im.height+2*bord
        if x+w > large: x, y, h = 0, y+h, 0
        pos[n] = (x+bord, y+bord, im.width, im.height); x += w; h = max(h, H)
    haut = 16
    while haut < y+h: haut *= 2
    A = Image.new('RGBA', (large, haut))
    for n, (X, Y, w, H) in pos.items():
        im = image(n)
        for dx in (-1,0,1):
            for dy in (-1,0,1):
                if dx or dy:
                    c = im.crop((0 if dx<=0 else w-1, 0 if dy<=0 else H-1, w if dx==0 else (1 if dx<0 else w), H if dy==0 else (1 if dy<0 else H)))
                    c = c.resize((w if dx==0 else bord, H if dy==0 else bord))
                    A.paste(c, (X if dx==0 else (X-bord if dx<0 else X+w), Y if dy==0 else (Y-bord if dy<0 else Y+H)))
        A.paste(im, (X, Y))
    b = io.BytesIO(); A.save(b, 'PNG', optimize=True)
    return pos, A.size, 'data:image/png;base64,' + base64.b64encode(b.getvalue()).decode()

def depuis_glb(nom, geste, t, tour, taille=1, dx=0, dy=0, dz=0):
    import glb; o = []
    for P, uv, i in glb.pose(f'{ASSETS}/behemothmoon/creatures/{nom}.glb', geste, t):
        v = []
        for k in (0,1,2,2):
            q = rot([c*16*taille for c in P[k]], 'y', tour); v.append(((q[0]+8+dx*16, q[1]+dy*16, q[2]+8+dz*16), uv[k][0]*16, uv[k][1]*16))
        a = [v[1][0][j]-v[0][0][j] for j in range(3)]; b = [v[2][0][j]-v[0][0][j] for j in range(3)]
        n = (a[1]*b[2]-a[2]*b[1], a[2]*b[0]-a[0]*b[2], a[0]*b[1]-a[1]*b[0]); l = math.sqrt(sum(c*c for c in n)) or 1
        o.append(dict(v=v, t=f'glb:{nom}#{i}', d=dir_de(n), plat=False, n=tuple(c/l for c in n), cull=None, lum=0, ombre=True, rt='cutout'))
    return tuple(o)
