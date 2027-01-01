"""Ce qui accompagne les 11 blocs nouveaux du Croissant : modèles d'inventaire, recettes, butin des blocs cassés, noms et pages JEI (fr, en, fr_ca).
python3 croissant/nouveaux.py : écrit dans croissant/nouveaux/. À copier dans src/main/resources en même temps que le code Java, pas avant (les recettes citent des blocs qui n'existent pas encore)."""
import json, os, sys; ICI = os.path.dirname(os.path.realpath(__file__)); sys.path.insert(0, os.path.dirname(ICI))
from croissant import matelas, caleche, magie, geode
N = ICI+'/nouveaux/'; M = 'behemothmoon:'
def w(f, d): os.makedirs(os.path.dirname(N+f), exist_ok=True); json.dump(d, open(N+f,'w'), ensure_ascii=False, indent=1)
# ---------------------------------------------------------------- recettes
I = dict(T='toile_du_croissant', P='crescent_planks', B='crescent_log', E='stripped_crescent_log', A='lunar_silver_ingot', C='cordage_du_croissant', X='crescent_crystal', G='crescent_geode', D='deep_lunar_stone', O='croissant_colonne', R='croissant_rose_vents', S='minecraft:stick', F='minecraft:string'); id_ = lambda k: I[k] if ':' in I[k] else M+I[k]
FORME = dict(matelas=(['TTT','PPP'],1), roue=(['SBS','BAB','SBS'],1), ridelle=(['PPP','PPP',' C '],4), bache_dessus=(['TTT',' S '],4), brancard=(['E','C','E'],2), geode_fendue=(['XDX','DGD','XDX'],1), pierre_garde=(['AXA',' O ','D D'],1), carillon=(['PPP','F F','XXX'],1), cercle=(['AXA','XRX','AXA'],1))
def recettes():
    for n, (p, k) in FORME.items(): w(f'data/behemothmoon/recipes/croissant/{n}.json', {'type':'minecraft:crafting_shaped','category':'building','pattern':p,'key':{c: {'item': id_(c)} for c in sorted(set(''.join(p))-{' '})},'result':{'item':M+'croissant_'+n,'count':k}})
    for a, b in (('bache_dessus','bache_courbe'),('bache_courbe','bache_flanc'),('bache_flanc','bache_dessus')): w(f'data/behemothmoon/recipes/croissant/{b}_depuis_{a}.json', {'type':'minecraft:crafting_shapeless','category':'building','ingredients':[{'item':M+'croissant_'+a}],'result':{'item':M+'croissant_'+b,'count':1}})
# ---------------------------------------------------------------- butin : une seule case d'un meuble de plusieurs cases rend l'objet
CASE = dict(matelas=('part','head'), roue=('part','0'), pierre_garde=('part','0'), cercle=('part','0'))
BLOCS = ['matelas','roue','ridelle','bache_flanc','bache_courbe','bache_dessus','brancard','geode_fendue','pierre_garde','carillon','cercle']
def butin():
    for n in BLOCS:
        q = M+'croissant_'+n; e = {'type':'minecraft:item','name':q}; c = [{'condition':'minecraft:survives_explosion'}]
        if n in CASE: c.append({'condition':'minecraft:block_state_property','block':q,'properties':{CASE[n][0]: CASE[n][1]}})
        if n == 'geode_fendue': e = {'type':'minecraft:alternatives','children':[{**e,'conditions':[{'condition':'minecraft:match_tool','predicate':{'enchantments':[{'enchantment':'minecraft:silk_touch','levels':{'min':1}}]}}]},{'type':'minecraft:item','name':M+'crescent_crystal','functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':2,'max':4}}]}]}
        w(f'data/behemothmoon/loot_tables/blocks/croissant_{n}.json', {'type':'minecraft:block','pools':[{'rolls':1,'entries':[e],'conditions':c}]})
    w('data/minecraft/tags/blocks/mineable/axe.json', {'replace':False,'values':[M+'croissant_'+n for n in ('matelas','roue','ridelle','brancard','carillon')]}); w('data/minecraft/tags/blocks/mineable/pickaxe.json', {'replace':False,'values':[M+'croissant_'+n for n in ('geode_fendue','pierre_garde','cercle')]}); w('data/minecraft/tags/blocks/beds.json', {'replace':False,'values':[M+'croissant_matelas']})
# ---------------------------------------------------------------- objets dans l'inventaire : le meuble entier, réuni puis réduit
def reunit(cases, taille):
    """cases : [(éléments, dx, dy, dz)] ; recentré sur un cube, sans dépasser -16..32 (limite du jeu)"""
    o = []; d = [(16-t)/2 for t in taille]
    for E, *q in cases:
        for e in E:
            e = json.loads(json.dumps(e)); k = [q[i]+d[i] for i in range(3)]
            for c in ('from','to'): e[c] = [round(min(32, max(-16, v+k[i])), 3) for i, v in enumerate(e[c])]
            if 'rotation' in e: e['rotation']['origin'] = [round(v+k[i], 3) for i, v in enumerate(e['rotation']['origin'])]
            for f in e['faces'].values(): f.pop('cullface', None)
            o.append(e)
    return o
def objets():
    lit = lambda n: json.load(open(f'{ICI}/assets/behemothmoon/models/block/croissant/{n}.json'))
    def piece(n, cases, taille, face=(30,225,0)):
        L = [(lit(m), *q) for m, *q in cases]; s = round(.62*16/max(taille), 3); tx = {k: v for m, *_ in L for k, v in m['textures'].items()}
        w(f'assets/behemothmoon/models/item/croissant_{n}.json', {'parent':'minecraft:block/block','gui_light':'side','textures':tx,'elements':reunit([(m['elements'], *q) for m, *q in L], taille),
          'display':{'gui':{'rotation':list(face),'scale':[s]*3},'ground':{'translation':[0,3,0],'scale':[round(s*.5,3)]*3},'fixed':{'scale':[round(s*.9,3)]*3},'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[round(s*.6,3)]*3},'firstperson_righthand':{'rotation':[0,45,0],'scale':[round(s*.65,3)]*3},'firstperson_lefthand':{'rotation':[0,225,0],'scale':[round(s*.65,3)]*3}}})
    for n, m in (('ridelle','ridelle'),('bache_flanc','bache_flanc'),('bache_courbe','bache_courbe'),('bache_dessus','bache_dessus'),('brancard','brancard_bout'),('geode_fendue','geode_fendue_eteinte'),('carillon','carillon')): w(f'assets/behemothmoon/models/item/croissant_{n}.json', {'parent':M+'block/croissant/'+m})
    V = json.load(open(f'{ICI}/assets/behemothmoon/blockstates/croissant_matelas.json'))['variants']; m = lambda part: next(v['model'].split('/')[-1] for k, v in V.items() if f'part={part}' in k and 'y' not in v); f = next(k for k, v in V.items() if 'part=head' in k and 'y' not in v).split('facing=')[1].split(',')[0]
    dz = dict(north=((0,0,0),(0,0,16)), south=((0,0,16),(0,0,0)))[f]; piece('matelas', [(m('head'),*dz[0]),(m('foot'),*dz[1])], (16,8,32))
    piece('roue', [(f'roue_seule_{i}', 0, i//2*16, i%2*16) for i in range(4)], (22,32,32), (0,90,0)); piece('pierre_garde', [('pierre_garde_0',0,0,0),('pierre_garde_1',0,16,0)], (16,32,16)); piece('cercle', [(f'cercle_{i}', i%3*16, 0, i//3*16) for i in range(9)], (48,1,48), (60,0,0))
# ---------------------------------------------------------------- noms et pages JEI
NOMS = dict(matelas=('Matelas du Croissant','Crescent Bedroll'), roue=('Roue de calèche','Wagon Wheel'), ridelle=('Ridelle de calèche','Wagon Side Panel'), bache_flanc=('Flanc de bâche','Wagon Canvas Side'), bache_courbe=('Bâche bombée','Curved Wagon Canvas'), bache_dessus=('Dessus de bâche','Wagon Canvas Top'), brancard=('Brancard de calèche','Wagon Shaft'), geode_fendue=('Géode fendue','Cracked Geode'), pierre_garde=('Pierre de garde','Ward Stone'), carillon=('Carillon de veille','Watch Chime'), cercle=('Cercle de repli','Circle of Refuge'))
bache = ('Une pièce de bâche de calèche. À la table de craft, seule dans la grille, elle devient la pièce suivante : dessus, courbe, flanc.','A piece of wagon canvas. Alone in the crafting grid, it turns into the next piece: top, curve, side.')
JEI = dict(matelas=('Un vrai lit, large d’un bloc et long de deux. On y dort, et les habitants du Croissant aussi.','A real bed, one block wide and two long. You can sleep in it, and so can the Crescent folk.'),
 roue=('Une roue de deux blocs sur deux. Contre une caisse, elle se monte avec son bord ; posée au sol, elle se couche ; ailleurs, elle tient debout.','A two-by-two wheel. Against a wagon body it mounts with its side panel; placed on the ground it lies flat; elsewhere it stands.'),
 ridelle=('Le bord de la caisse d’une calèche.','The side of a wagon body.'), bache_flanc=bache, bache_courbe=bache, bache_dessus=bache, brancard=('Le bras de bois où l’on attelle la bête. Le dernier de la file porte son pied.','The wooden arm a beast is harnessed to. The last one in line has a prop.'),
 geode_fendue=('Éveillée, elle fait sortir des bêtes du Béhémoth dès qu’un joueur approche à 20 blocs : trois à la fois, huit en tout, puis elle s’éteint. La casser y met fin et rend des cristaux. Fabriquée, elle est éteinte : une gemme de sélénite la réveille.','Once awake, it lets Behemoth beasts out when a player comes within 20 blocks: three at a time, eight in all, then it goes dark. Breaking it ends this and yields crystals. A crafted one is dormant: a selenite gem wakes it.'),
 pierre_garde=('Les mages y gravent leur magie. Elle frappe d’un trait astral les bêtes du Béhémoth, la Légion et les monstres à 16 blocs, et un joueur seulement s’il a blessé un habitant. Après 32 traits, son cristal s’éteint : un mage la recharge la nuit, ou toi avec une gemme de sélénite. Trois pierres à moins de 32 blocs l’une de l’autre cachent le lieu à la Légion.','Mages carve their magic into it. It hurls an astral bolt at Behemoth beasts, the Legion and monsters within 16 blocks, and at a player only if they hurt a villager. After 32 bolts its crystal goes dark: a mage recharges it at night, or you can with a selenite gem. Three stones within 32 blocks of each other hide the place from the Legion.'),
 carillon=('Il sonne quand un ennemi arrive à 32 blocs. Les mages accourent, les habitants se mettent à l’abri. Il donne aussi un signal de redstone.','It rings when an enemy comes within 32 blocks. Mages rush over and villagers take shelter. It also gives a redstone signal.'),
 cercle=('À l’alerte, les habitants y courent et disparaissent ; ils reviennent 30 secondes après le calme. Deux cercles accordés avec la même gemme de sélénite, à 128 blocs au plus, mènent de l’un à l’autre.','When the alarm rings, villagers run to it and vanish; they return 30 seconds after things calm down. Two circles attuned with the same selenite gem, within 128 blocks, lead to one another.'))
def textes():
    o = {}
    for l, i in (('fr_fr',0),('en_us',1),('fr_ca',0)): o[l] = {**{f'block.behemothmoon.croissant_{n}': NOMS[n][i] for n in BLOCS}, **{f'jei.behemothmoon.info.croissant_{n}': JEI[n][i] for n in BLOCS}}
    w('textes.json', o)
if __name__ == '__main__':
    recettes(); butin(); objets(); textes(); R = f'{os.path.dirname(ICI)}/../../src/main/resources/'; L = json.load(open(R+'assets/behemothmoon/lang/fr_fr.json')); ko = [k for k in I.values() if ':' not in k and not (L.get('block.behemothmoon.'+k) or L.get('item.behemothmoon.'+k))]; assert not ko, ko
    # aucune recette du mod ne doit avoir la même forme avec les mêmes ingrédients
    def cle(d):
        if 'pattern' in d: return tuple(tuple(json.dumps(d['key'][c], sort_keys=True) if c != ' ' else '' for c in l) for l in d['pattern'])
        return tuple(sorted(json.dumps(i, sort_keys=True) for i in d.get('ingredients', [])))
    vu = {}
    for b in (R+'data/behemothmoon/recipes', N+'data/behemothmoon/recipes'):
        for r, _, F in os.walk(b):
            for f in F:
                d = json.load(open(f'{r}/{f}'))
                if 'crafting' in d.get('type',''): vu.setdefault(cle(d), []).append(f)
    print(sum(len(F) for _, _, F in os.walk(N)), 'fichiers ; recettes en double :', [v for v in vu.values() if len(v) > 1 and any(os.path.exists(f'{N}data/behemothmoon/recipes/croissant/{x}') for x in v)])
