"""Les quinze lieux du Croissant → structures .nbt (1.20.1, DataVersion 3465) et une fiche .json par lieu (ancre, terrain, habitants, chemins, cases à surveiller).
python3 croissant/exporter.py : écrit croissant/structures/<lieu>.nbt et .json, puis relit chaque .nbt et le compare au plan."""
import gzip, struct, io, json, os, re, sys, math; ICI = os.path.dirname(os.path.realpath(__file__)); sys.path.insert(0, os.path.dirname(ICI))
from importlib import import_module
import blocs
M = 'behemothmoon:'; OUT = ICI+'/structures/'
LIEUX = {  # module : (nom du lieu, où il se pose)
 'radeau': ('radeau_habite','mer'), 'pecheur': ('radeau_du_pecheur','mer'), 'double': ('radeau_double','mer'), 'epave': ('radeau_epave','mer'),
 'campement': ('campement','ile'), 'rassemblement': ('grand_cercle','ile'), 'veilleur': ('cercle_de_veille','ile'), 'halte': ('halte','ile'), 'lanternes': ('lanternes','ile'), 'caleche_brisee': ('caleche_brisee','ile'), 'champ_perdu': ('champ_perdu','ile'),
 'chantier': ('chantier_du_radeau','rive'), 'ponton': ('ponton','rive'), 'refuge': ('refuge','sous_ile'), 'thalven': ('grotte_de_thalven','sous_ile')}
OU = dict(mer='y = 0 du plan : la couche de la surface de l’eau. Au large, fond à 5 blocs ou plus ; prolonger la perche jusqu’au fond.', ile='y = 0 du plan : le bloc du sol. Suivre le relief comme dans la maquette (plan.terrain), jamais dans l’eau.', rive='y = 0 du plan : le bloc du sol et la surface de l’eau. La mer est au sud (+z) ; tourner la structure selon la côte.', sous_ile='y = 0 du plan : le bloc du sol, à l’entrée. Le reste est sous terre ; la coque de roche est comprise et l’air creuse la grotte.')
def etiquette(v):
    s = lambda t: struct.pack('>H', len(t.encode()))+t.encode()
    if isinstance(v, int): return 3, struct.pack('>i', v)
    if isinstance(v, str): return 8, s(v)
    if isinstance(v, list): q = [etiquette(x) for x in v]; return 9, struct.pack('>bi', q[0][0] if q else 0, len(q))+b''.join(b for _, b in q)
    o = b''
    for k, x in v.items(): t, b = etiquette(x); o += struct.pack('>b', t)+s(k)+b
    return 10, o+b'\0'
def relis(b):
    b = io.BytesIO(b); u = lambda f: struct.unpack('>'+f, b.read(struct.calcsize('>'+f)))[0]; st = lambda: b.read(u('H')).decode()
    def p(t):
        if t == 3: return u('i')
        if t == 8: return st()
        if t == 9: s = u('b'); return [p(s) for _ in range(u('i'))]
        d = {}
        while (k := u('b')): n = st(); d[n] = p(k)
        return d
    u('b'); st(); return p(10)
ROUGES = {}
def etat(e, q, B):
    """bloc de la maquette → bloc du jeu"""
    if e == 'air': return 'minecraft:air', {}
    if e == 'light': return 'minecraft:light', {'level':'14','waterlogged':'false'}
    if e == 'eau': return 'minecraft:water', {'level':'0'}
    if e == 'eau_chute': return ('minecraft:water', {'level':'0'}) if B.get((q[0],q[1]+1,q[2]),('',))[0] != 'eau_chute' else ('minecraft:air', {})      # une source en haut, l'eau descend toute seule
    n, p = blocs.lire(e); p = {k: str(v).lower() for k, v in p.items()}
    if n == 'crescent_chest': p = {**p, 'type':'single', 'waterlogged':'false'}
    vanille = not os.path.exists(f'{blocs.ASSETS}/behemothmoon/blockstates/{n}.json') and not os.path.exists(f'{ICI}/assets/behemothmoon/blockstates/{n}.json'); return ('minecraft:' if vanille else M)+n, p
def exporte(mod):
    m = import_module('croissant.'+mod); nom, ou = LIEUX[mod]; B = {q: v for q, v in m.BAT.items() if not v[0].startswith('pnj:')}; G = [(q, v[0]) for q, v in m.BAT.items() if v[0].startswith('pnj:')]
    if ou == 'sous_ile':
        for q, _ in G: B.setdefault(q, ('air',0))                    # la case d'un habitant est vide
    o = [min(q[i] for q in B) for i in range(3)]; T = [max(q[i] for q in B)-o[i]+1 for i in range(3)]; pal, num, bl = [], {}, []; butin = getattr(m.s, 'butin', {})
    for q in sorted(B, key=lambda q: (q[1],q[2],q[0])):
        n, p = etat(B[q][0], q, B); k = (n, tuple(sorted(p.items())))
        if k not in num: num[k] = len(pal); pal.append({'Name': n, **({'Properties': p} if p else {})})
        e = {'pos': [q[i]-o[i] for i in range(3)], 'state': num[k]}
        if n == M+'crescent_chest': e['nbt'] = {'id': M+'chest', 'LootTable': butin[q]}
        bl.append(e)
    os.makedirs(OUT, exist_ok=True); f = OUT+nom+'.nbt'; open(f,'wb').write(gzip.compress(b'\x0a\0\0'+etiquette({'DataVersion':3465,'size':T,'palette':pal,'blocks':bl,'entities':[]})[1], 9, mtime=0))
    r = relis(gzip.open(f).read()); R = {tuple(b['pos'][i]+o[i] for i in range(3)): r['palette'][b['state']] for b in r['blocks']}; ok = len(R) == len(B) and all((R[q]['Name'], R[q].get('Properties',{})) == etat(B[q][0], q, B) for q in B)
    H = []
    for (x,y,z), e in G:
        n, p = blocs.lire(e); k = re.match(r'croissant_(\w+)_(\d)$', n); d = dict(pos=[x-o[0],y-o[1],z-o[2]], regard=int(float(p.get('yaw',0))), geste=p.get('geste','repos'))
        d.update(dict(entite='minecraft:villager', type=M+'croissant_'+k[2], metier=k[1]) if k else dict(entite=M+re.sub(r'^(crescent_traveller)_\d$', r'\1', n), **({'apparence': int(n[-1])} if n.startswith('crescent_traveller_') else {})))
        if n == 'thalven_voyageur': d['condition'] = 'seulement après sa libération (voir claude/builds-croissant.md)'
        if n == 'thalven': d['condition'] = 'né de la pierre de veille : ne pas le poser, il est montré endormi'
        H.append(d)
    F = dict(lieu=nom, titre=m.TITRE, module='croissant/'+mod, terrain=ou, pose=OU[ou], taille=T, ancre=[-v for v in o], note_ancre='position, dans la structure, de la case (0, 0, 0) du plan', coffres=sum('nbt' in b for b in bl), blocs=sum(r['palette'][b['state']]['Name'] != 'minecraft:air' for b in r['blocks']),
        chemins=[dict(x=x-o[0], z=z-o[2], bloc=M+e) for (x,z), e in sorted((m.rue(lambda *_: 0) if getattr(m,'rue',None) else {}).items()) if isinstance(e, str)], note_chemins='remplace le bloc du sol ; peut sortir un peu de la structure', habitants=H)
    if mod == 'caleche_brisee': F['note'] = 'à faire apparaître plus souvent que le refuge, dont elle cache l’entrée'
    json.dump(F, open(OUT+nom+'.json','w'), ensure_ascii=False, indent=1); return f'{nom:20} {str(T):16} {F["blocs"]:6} blocs · {len(H):2} habitants ou bêtes · {F["coffres"]} coffre(s) · identique au plan : {"oui" if ok else "NON"}', {p['Name'] for p in pal if p['Name'].startswith('minecraft:')}
if __name__ == '__main__':
    V = set()
    for k in LIEUX: l, v = exporte(k); V |= v; print(l)
    print('blocs du jeu de base utilisés :', sorted(V))
