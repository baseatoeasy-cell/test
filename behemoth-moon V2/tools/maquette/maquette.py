"""monde {(x,y,z): (état, groupe)} → une page HTML autonome."""
import json, base64, struct, html, re, gzip, os
import blocs
LANG = json.load(open(blocs.ASSETS + '/behemothmoon/lang/fr_fr.json'))
from formes import LUM, COLL, ORIENTE, POSTES
COLL.update(val_lit=[(0,0,0,16,9,16)], val_tonneau=[(1,0,1,15,16,15)], val_etagere=[(0,1,0,16,14,7)], val_auvent=[(0,9,0,16,14,16)], val_etoffe=[]); ORIENTE.update(val_etagere=True, val_auvent=True)
NOUVEAUX = dict(val_lit='Lit du Val', val_tonneau='Tonneau du Val', val_caisse='Caisse du Val', val_etagere='Étagère du Val', val_auvent='Auvent de toile', val_etoffe='Étoffe à sécher', val_nenuphar='Nénuphar du Val', val_vitrail='Vitrail du Val', val_rose='Grande rose du Val', val_cloche='Cloche du Val', val_boiserie='Boiserie du Val', val_boiserie_dalle='Dalle de boiserie', val_boiserie_escalier='Escalier de boiserie')
GROUPES = ['Terrain', 'Toit', 'Étage', 'Bas', 'Jardin']
def nom(e):
    n = blocs.lire(e)[0]; 
    if n.startswith('pnj:') and (q := LANG.get('entity.behemothmoon.'+n[4:]) or LANG.get('entity.behemothmoon.garde_'+n[4:].split('_')[0])): return q
    if n.startswith('pnj:'): return LANG.get('entity.minecraft.villager.behemothmoon.'+'_'.join(n[4:].split('_')[:2])) or n[4:].replace('_', ' ').capitalize()
    if n in blocs.BOITE: return LANG.get('block.behemothmoon.'+n, n)+' (montré par une boîte)'
    return 'Eau' if n == 'eau' else NOUVEAUX[n]+' (bloc nouveau)' if n in NOUVEAUX else LANG.get('block.behemothmoon.' + n, n)
def lumiere(e):
    n, p = blocs.lire(e)
    if n in ('val_vitrail','val_rose'): return 9
    if n.endswith('_vines') and p.get('tip') == 'true': return 12
    if n.startswith('feu_') and p.get('lit') == 'true': return 15
    if n == 'foyer_de_vesh': return 15 if p.get('lit') == 'true' else 0
    if p.get('lit') == 'false': return 0
    return LUM.get(n, 0)

def tourne(d, B):
    """boîtes données face au sud, comme ArchitectureVal.boite"""
    o = []
    for x,y,z,X,Y,Z in B:
        o.append({'north': (16-X,y,16-Z,16-x,Y,16-z), 'west': (16-Z,y,x,16-z,Y,X), 'east': (z,y,16-X,Z,Y,16-x)}.get(d, (x,y,z,X,Y,Z)))
    return o
SANS = re.compile(r'(grass$|_tuft|violet$|bloom$|pearls|lily$|lantern$|vines|tulip|rose$|bell$|starp|starl|orchid|fern|sapling|lampe|tenture|frond$|culture|_haut$|coral|seagrass|eau|button|plate)')
def collision(e):
    """boîtes de collision en 1/16 : celles d'ArchitectureVal quand elles existent, sinon la forme du modèle"""
    n, p = blocs.lire(e)
    if n.startswith('pnj:'): return []
    if n in COLL: return tourne(p.get('facing'), COLL[n]) if ORIENTE.get(n) else COLL[n]
    if SANS.search(n) and n != 'selenian_grass_block': return []
    if n in ('val_vitrail','val_rose'): return tourne(p['facing'], [(0,0,7,16,16,9)])
    if n == 'val_cloche': return [(0,0,0,16,16,16)]
    if n == 'val_grande_porte': return [] if p.get('open') == 'true' else tourne(p['facing'], [(0,0,6,16,16,10)])
    if n == 'val_huis': return [] if p.get('open') == 'true' else tourne(p['facing'], [(0,0,6,16,16,10)])
    if n.endswith('_fence_gate'): return [] if p.get('open') == 'true' else [(0,0,6,16,24,10) if p['facing'] in ('north','south') else (6,0,0,10,24,16)]
    if n.endswith('_fence'):
        o = [(6,0,6,10,24,10)]
        for d, b in dict(north=(6,0,0,10,24,6), south=(6,0,10,10,24,16), west=(0,0,6,6,24,10), east=(10,0,6,16,24,10)).items():
            if p.get(d) == 'true': o.append(b)
        return o
    if n.endswith('_trapdoor'):
        if p['open'] == 'true': return [{'north': (0,0,13,16,16,16), 'south': (0,0,0,16,16,3), 'west': (13,0,0,16,16,16), 'east': (0,0,0,3,16,16)}[p['facing']]]
        return [(0,13,0,16,16,16) if p['half'] == 'top' else (0,0,0,16,3,16)]
    if n.endswith('_escalier') or n.endswith('_stairs'):
        h = p['half'] == 'top'; f = p['facing']; s = p['shape']; a = (0,8,0,16,16,16) if h else (0,0,0,16,8,16); y, Y = (0,8) if h else (8,16)
        avant = {'north': (0,0,16,8), 'south': (0,8,16,16), 'west': (0,0,8,16), 'east': (8,0,16,16)}; g = {'north':'west','west':'south','south':'east','east':'north'}; dr = {v:k for k,v in g.items()}
        c = avant[f]; o = [a]
        if s == 'straight': o.append((c[0],y,c[1],c[2],Y,c[3]))
        else:
            k = avant[(g if 'left' in s else dr)[f]]
            if 'outer' in s: o.append((max(c[0],k[0]),y,max(c[1],k[1]),min(c[2],k[2]),Y,min(c[3],k[3])))
            else: o += [(c[0],y,c[1],c[2],Y,c[3]), (k[0],y,k[1],k[2],Y,k[3])]
        return o
    fs = blocs.etat(e); V = [w[0] for f in fs for w in f['v']]
    return [tuple([max(0,min(v[i] for v in V)) for i in range(3)] + [min(16,max(v[i] for v in V)) for i in range(3)])]

def bascule(e):
    """l'autre état d'une porte, d'une trappe ou d'un portillon"""
    n, p = blocs.lire(e)
    if not re.search(r'_(door|trapdoor|fence_gate)$', n): return None
    p['open'] = 'false' if p['open'] == 'true' else 'true'; return n+'['+','.join(f'{k}={v}' for k, v in sorted(p.items()))+']'

def paquet(o): return base64.b64encode(gzip.compress(json.dumps(o, separators=(',',':'), ensure_ascii=False).encode(), 9)).decode()
def page(titre, resume, cle, batiments, gabarit=os.path.join(blocs.ICI, 'gabarit.html')):
    """batiments : [dict(id, nom, sous, fiche, scenes=[dict(nom, monde, dim, centre, entree, vues)])]"""
    etats = {e for b in batiments for s in b['scenes'] for e, _ in s['monde'].values()}; etats |= {bascule(e) for e in etats} - {None}
    # un habitant n'est écrit qu'une fois, de face ; la page le tourne elle-même
    face = {e: re.sub(r'yaw=[-\d.]+', 'yaw=0', e) for e in etats if e.startswith('pnj:')}; etats |= set(face.values())
    etats = sorted(etats); num = {e: i+1 for i, e in enumerate(etats)}
    pos, (AW, AH), url = blocs.atlas({f['t'] for e in etats for f in blocs.etat(face.get(e, e))})
    M = [None]; r = lambda v: round(v, 3)
    for e in etats:
        if face.get(e, e) != e: M.append(dict(r=num[face[e]], a=-float(blocs.lire(e)[1]['yaw']), n=nom(e), e=e)); continue
        fs = blocs.etat(e); Q = []; glb = any(f['t'].startswith('glb:') for f in fs)
        for f in fs:
            X, Y, w, h = pos[f['t']]
            q = [int(f['rt'] == 'translucent' and blocs.image(f['t']).getextrema()[3][0] < 250), blocs.DIRS.index(f['d']), blocs.DIRS.index(f['cull']) if f['cull'] else -1, f['lum'], int(bool(f['ombre'])), int(f['plat'] and bool(f['ombre']))]
            for (p, u, v) in f['v']: q += [r(p[0]), r(p[1]), r(p[2]), round((X+u/16*w)/AW, 5 if glb else 6), round((Y+v/16*h)/AH, 5 if glb else 6)]
            Q.append(q)
        V = [w[0] for f in fs for w in f['v']]; b = [min(v[i] for v in V)/16 for i in range(3)] + [max(v[i] for v in V)/16 for i in range(3)]
        a = bascule(e); M.append(dict(q=Q, m=blocs.masque(fs), l=lumiere(e), n=nom(e), e=e, b=[r(v) for v in b], c=[[round(v/16,4) for v in c] for c in collision(e)], **({'eau': 1} if e == 'eau' else {}), **({'alt': num[a]} if a else {})))
    out = []
    for bt in batiments:
        S = []
        for s in bt['scenes']:
            W, H, L = s['dim']; g = [0]*(W*H*L); gr = bytearray(W*H*L)
            for (x,y,z), (e, k) in s['monde'].items(): i = x+W*(z+L*y); g[i] = num[e]; gr[i] = k
            S.append(dict(nom=s['nom'], dim=s['dim'], z=base64.b64encode(gzip.compress(struct.pack(f'<{len(g)}H', *g)+bytes(gr), 9)).decode(), centre=s['centre'], entree=s['entree'], vues=s['vues']))
        out.append(dict(id=bt['id'], nom=bt['nom'], sous=bt['sous'], fiche=bt['fiche'], scenes=S))
    D = dict(cle=cle, batiments=out, groupes=GROUPES, ciel=dict(jour=["#BCEBDB","#86C9D8","#316A9B"], nuit=["#345B65","#182D48","#090F24"]))
    t = open(gabarit).read()
    for k, v in dict(TITRE=html.escape(titre), RESUME=html.escape(resume), DATA=json.dumps(D, separators=(',',':'), ensure_ascii=False).replace('</', '<\\/'), MODELES=paquet(M), ATLAS=url).items(): t = t.replace(f'__{k}__', v)
    return t
