"""Met les blocs nouveaux des trois peuples dans le mod : modèles, états, modèles d'objets, butins, recettes, étiquettes, textes. Se relance sans risque."""
import json, os, shutil, glob, sys
ICI = os.path.dirname(os.path.realpath(__file__)); M = ICI+'/../maquette'; R = ICI+'/../../src/main/resources'; A = R+'/assets/behemothmoon'; D = R+'/data/behemothmoon'; T = R+'/data/minecraft/tags'
def lis(f): return json.load(open(f, encoding='utf-8'))
def ecris(f, d): os.makedirs(os.path.dirname(f), exist_ok=True); open(f, 'w', encoding='utf-8').write(json.dumps(d, indent=2, ensure_ascii=False)+'\n')
SOURCES = [(M+'/nouveaux', ''), (M+'/legion/nouveaux', 'legion'), (M+'/croissant', 'croissant'), (M+'/croissant/nouveaux', 'croissant2')]
blocs = []
for s, peuple in SOURCES:
    if not os.path.isdir(s+'/assets'): continue
    for d, _, F in os.walk(s+'/assets/behemothmoon'):
        for f in F:
            if f.endswith(('.json','.png','.mcmeta')) and '/lang' not in d: o = A+d[len(s+'/assets/behemothmoon'):]+'/'+f; os.makedirs(os.path.dirname(o), exist_ok=True); ('/models/' in o and os.path.exists(o) and '--modeles' not in sys.argv) or shutil.copyfile(d+'/'+f, o) # (les modèles déjà là ont pu être écartés : legion/ecarte.py)
    for f in glob.glob(s+'/assets/behemothmoon/blockstates/*.json'): blocs.append(os.path.basename(f)[:-5])
    for d, _, F in os.walk(s+'/data/behemothmoon'):
        for f in F:
            if f.endswith('.json') and ('loot_tables' not in d or peuple == 'croissant2'): o = D+d[len(s+'/data/behemothmoon'):]+'/'+f; os.makedirs(os.path.dirname(o), exist_ok=True); shutil.copyfile(d+'/'+f, o)
# ---- modèles d'objets
def uv(f, a, b):
    (x,y,z), (X,Y,Z) = a, b
    return dict(north=[16-X,16-Y,16-x,16-y], south=[x,16-Y,X,16-y], west=[z,16-Y,Z,16-y], east=[16-Z,16-Y,16-z,16-y], up=[x,z,X,Z], down=[x,16-Z,X,16-z])[f]
def modele(n):
    m = lis(f"{A}/models/{n.split(':')[1]}.json"); return m
def compose(parts, rot=(16,200,0), ech=.85, rt=None):
    """plusieurs morceaux en un objet : (modèle, décalage en blocs), ramenés dans un cube"""
    E = []; tex = {}; lo = [1e9]*3; hi = [-1e9]*3; L = []
    for n, d in parts:
        m = modele(n); rt = rt or m.get('render_type')
        for e in m['elements']:
            a = [e['from'][i]+16*d[i] for i in range(3)]; b = [e['to'][i]+16*d[i] for i in range(3)]; L.append((m, d, e, a, b))
            for i in range(3): lo[i] = min(lo[i], a[i]); hi[i] = max(hi[i], b[i])
    k = min(1, 16/max(hi[i]-lo[i] for i in range(3))); c = [(lo[i]+hi[i])/2 for i in range(3)]; f = lambda v: [round((v[i]-c[i])*k+8, 4) for i in range(3)]
    for m, d, e, a, b in L:
        F = {}
        for s, q in e['faces'].items():
            t = q['texture'].lstrip('#'); v = m['textures'][t]
            while v.startswith('#'): v = m['textures'][v[1:]]
            nom = v.split('/')[-1]; tex[nom] = v; F[s] = {'texture':'#'+nom, 'uv':q.get('uv') or [round(max(0,min(16,w)),4) for w in uv(s, e['from'], e['to'])], **({'rotation':q['rotation']} if 'rotation' in q else {})}
        g = {'from':f(a), 'to':f(b), 'faces':F}
        if 'rotation' in e: g['rotation'] = {**e['rotation'], 'origin':f([e['rotation']['origin'][i]+16*d[i] for i in range(3)])}
        E.append(g)
    o = {'parent':'minecraft:block/block', 'textures':{'particle':next(iter(tex.values())), **tex}, 'elements':E, 'display':{'gui':{'rotation':list(rot),'translation':[0,0,0],'scale':[ech]*3}}}
    if rt: o['render_type'] = rt
    return o
VN = 'behemothmoon:block/val_neuf/'; LN = 'behemothmoon:block/legion_neuf/'; CN = 'behemothmoon:block/croissant_neuf/'
MULTI = {'val_lit':([(VN+'lit_tete',(0,0,0)),(VN+'lit_pied',(0,0,-1))],(28,155,0),.95), 'val_vitrail':([(VN+f'vitrail_arbre_{i}',(i%2,i//2,0)) for i in range(10)],(0,0,0),.95), 'val_rose':([(VN+f'rose_{i}',(i%8,i//8,0)) for i in range(64)],(0,0,0),.95),
  'legion_longue_vue':([(LN+'longue_vue',(0,0,0)),(LN+'longue_vue_1',(0,1,0))],(20,215,0),.95), 'legion_mannequin':([(LN+'mannequin',(0,0,0)),(LN+'mannequin_1',(0,1,0))],(12,200,0),1.)}
PLATS = {'val_nenuphar':'behemothmoon:block/val/nenuphar', 'legion_rail':None, 'legion_fil':None}
def premier(n):
    d = lis(f'{A}/blockstates/{n}.json'); v = d.get('variants') or {'':d['multipart'][0]['apply']}; q = next(iter(v.values())); q = q[0] if isinstance(q, list) else q; return q['model']
MODELE = {'val_boiserie_dalle':VN+'boiserie_dalle','val_boiserie_escalier':VN+'boiserie_escalier','legion_levee':LN+'levee','legion_fil':LN+'fil_xz'}
for n in blocs:
    f = f'{A}/models/item/{n}.json'
    if n.startswith('croissant_'): continue                          # déjà faits par la conversation du Croissant
    if n in MULTI: p, r, e = MULTI[n]; ecris(f, compose(p, r, e)); continue
    if n == 'legion_rail': t = lis(f"{A}/models/{premier(n).split(':')[1]}.json"); ecris(f, compose([(premier(n),(0,0,0))], (60,0,0), 1.) if 'elements' in t else {'parent':'minecraft:item/generated','textures':{'layer0':t['textures'].get('rail') or next(iter(t['textures'].values()))}}); continue
    if PLATS.get(n): ecris(f, {'parent':'minecraft:item/generated','textures':{'layer0':PLATS[n]}}); continue
    m = MODELE.get(n) or premier(n); t = modele(m)
    if n == 'val_cloche': ecris(f, {'parent':m, 'display':{'gui':{'rotation':[23,211,0],'translation':[0,2.6,0],'scale':[.3]*3}, 'ground':{'translation':[0,4,0],'scale':[.13]*3}, 'fixed':{'translation':[0,2,0],'scale':[.25]*3}, 'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,4,0],'scale':[.17]*3}, 'firstperson_righthand':{'rotation':[0,45,0],'translation':[0,3,0],'scale':[.2]*3}, 'firstperson_lefthand':{'rotation':[0,225,0],'translation':[0,3,0],'scale':[.2]*3}}}); continue # (trois blocs de large)
    ecris(f, {'parent':m} if 'elements' not in t else {'parent':m, 'display':{'gui':{'rotation':[23,211,0],'translation':[0,0,0],'scale':[.69]*3}}})
# ---- butins : tout se récupère à la main
def butin(n, objet=None, compte=None, prop=None, dalle=False):
    F = [{'function':'minecraft:explosion_decay'}]
    if compte: F.insert(0, {'function':'minecraft:set_count','count':compte})
    if dalle: F.insert(0, {'function':'minecraft:set_count','add':False,'count':2,'conditions':[{'condition':'minecraft:block_state_property','block':'behemothmoon:'+n,'properties':{'type':'double'}}]})
    e = {'type':'minecraft:item','name':objet or 'behemothmoon:'+n,'functions':F}
    if prop: e['conditions'] = [{'condition':'minecraft:block_state_property','block':'behemothmoon:'+n,'properties':prop}]
    return {'type':'minecraft:block','pools':[{'rolls':1.0,'entries':[e]}]}
SPECIAUX = {'val_lit':dict(prop={'part':'head'}), 'val_vitrail':dict(prop={'part':'0'}), 'val_rose':dict(prop={'part':'0'}), 'legion_longue_vue':dict(prop={'part':'0'}), 'legion_mannequin':dict(prop={'part':'0'}), 'val_boiserie_dalle':dict(dalle=True), 'legion_levee':dict(objet='minecraft:iron_bars', compte=4), **globals().get('BUTINS_CROISSANT', {})}
for n in blocs:
    if n == 'legion_paroi' or n.startswith('croissant_'): continue
    v = SPECIAUX.get(n, {}); ecris(f'{D}/loot_tables/blocks/{n}.json', v if 'pools' in v else butin(n, **v))
# ---- recettes qui manquaient : les verrières
def rec(f, n, pat, cle, c=1): ecris(f'{D}/recipes/{f}.json', {'type':'minecraft:crafting_shaped','category':'building','pattern':pat,'key':{k:{'item':v} for k, v in cle.items()},'result':{'item':'behemothmoon:'+n,'count':c}})
rec('val_vitrail', 'val_vitrail', ['GCG','GCG','AAA'], dict(G='minecraft:glass', C='behemothmoon:lunar_silver_nugget', A='behemothmoon:val_appareil'))
rec('val_rose', 'val_rose', ['VAV','ALA','VAV'], dict(V='behemothmoon:val_vitrail', A='behemothmoon:val_appareil', L='behemothmoon:jade_bell'))
# ---- étiquettes
def etiq(f, L):
    f = f'{T}/{f}.json'; d = lis(f) if os.path.exists(f) else {'replace':False,'values':[]}; V = d['values']
    for n in L:
        n = 'behemothmoon:'+n
        if n not in V: V.append(n)
    ecris(f, d)
for f in glob.glob(M+'/croissant/nouveaux/data/minecraft/tags/**/*.json', recursive=True): etiq(f.split('/tags/')[1][:-5], [v.split(':')[1] if isinstance(v, str) else v['id'].split(':')[1] for v in lis(f)['values']])
etiq('blocks/mineable/axe', ['val_boiserie','val_boiserie_dalle','val_boiserie_escalier','val_lit','val_tonneau','val_caisse','val_etagere','legion_mannequin','legion_poudre']+globals().get('HACHE', []))
etiq('blocks/mineable/pickaxe', ['legion_email','legion_levee','legion_wagonnet','legion_longue_vue','val_cloche','legion_rail']+globals().get('PIOCHE', []))
etiq('blocks/beds', ['val_lit']+['croissant_matelas']); etiq('items/beds', ['val_lit']+['croissant_matelas']); etiq('blocks/rails', ['legion_rail']); etiq('items/rails', ['legion_rail'])
etiq('blocks/wooden_slabs', ['val_boiserie_dalle']); etiq('blocks/wooden_stairs', ['val_boiserie_escalier']); etiq('items/wooden_slabs', ['val_boiserie_dalle']); etiq('items/wooden_stairs', ['val_boiserie_escalier'])
etiq('blocks/dampens_vibrations', ['legion_soie']); etiq('blocks/occludes_vibration_signals', ['legion_soie'])
# ---- textes
exec(open(ICI+'/textes.py', encoding='utf-8').read())
for l, i in (('fr_fr',0), ('fr_ca',0), ('en_us',1)):
    f = f'{A}/lang/{l}.json'; d = lis(f); n = 0
    for k, v in TEXTES.items():
        w = v if isinstance(v, str) else v[2] if l == 'fr_ca' and len(v) > 2 else v[i]
        if d.get(k) != w: d[k] = w; n += 1
    for k in OTER: d.pop(k, None)
    ecris(f, d); print(l, n, 'textes changés')
manque = [b for b in blocs if 'block.behemothmoon.'+b not in lis(f'{A}/lang/fr_fr.json')]; print(len(blocs), 'blocs ; sans nom :', manque)
