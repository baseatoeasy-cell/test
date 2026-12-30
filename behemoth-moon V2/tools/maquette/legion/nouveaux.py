"""Blocs proposés pour la Légion, avec les textures du mod. Écrit legion/nouveaux : modèles, états, recettes, noms et pages JEI (fr, en).
À brancher au moment de réunir le lot : une ligne dans ArchitectureLegion par bloc (longue_vue : DoubleHauteur, pente : Oriente), les textes dans les trois langues.
Longue-vue : clic droit = regarder dedans (zoom de la longue-vue du jeu) ; une Vigie postée à 3 blocs ou moins d'une longue-vue voit à 40 blocs au lieu de 18."""
import json, os
ICI = os.path.dirname(os.path.realpath(__file__)); N = ICI+'/nouveaux'; O = N+'/assets/behemothmoon'
for d in (O+'/blockstates', O+'/models/block/legion_neuf', N+'/data/behemothmoon/recipes/legion'): os.makedirs(d, exist_ok=True)
UV = lambda e: {d:[0,0,min(16,round(u,2)),min(16,round(v,2))] for d,(u,v) in (lambda w,h,l: dict(down=(w,l),up=(w,l),north=(w,h),south=(w,h),west=(l,h),east=(l,h)))(*[e['to'][i]-e['from'][i] for i in range(3)]).items()}
AXES = dict(up=(1,1),down=(1,0),south=(2,1),north=(2,0),east=(0,1),west=(0,0))
def detache(E, pas=.34):
    """deux faces du même côté et presque au même plan se disputent l'affichage : la seconde avance d'un tiers de pixel (ou recule, si elle touche le sol)"""
    for tour in range(80):
        bouge = False
        for i,a in enumerate(E):
            for c in E[:i]:
                if a.get('rotation') != c.get('rotation'): continue
                for d,(ax,s) in AXES.items():
                    k = 'to' if s else 'from'; e = a[k][ax]-c[k][ax]
                    if abs(e) >= .3 or d not in a['faces'] or d not in c['faces']: continue
                    r = [min(a['to'][j],c['to'][j])-max(a['from'][j],c['from'][j]) for j in range(3) if j != ax]
                    if min(r) <= .05 or r[0]*r[1] <= .3: continue
                    sol = d == 'down' and c[k][ax] <= 0 and not a.get('rotation'); sens = (1 if s else -1)*(-1 if sol else 1)
                    v = round(c[k][ax]+sens*pas,3)
                    if a['to'][ax] <= v if not s else a['from'][ax] >= v: continue
                    a[k][ax] = v; bouge = True
        if not bouge: break
    for e in E:
        if any(f['uv'] != [0,0,16,1] for f in e['faces'].values()):
            for d,q in UV(e).items():
                if d in e['faces']: e['faces'][d]['uv'] = q
    return E
def ecrit(f, o):
    if '/legion_neuf/' in f and 'elements' in o: o['elements'] = detache(json.loads(json.dumps(o['elements'])))
    json.dump(o, open(f, 'w'), ensure_ascii=False, indent=1)
def b(x,y,z,X,Y,Z,t,rot=None):
    e = {'from':[x,y,z],'to':[X,Y,Z],'faces':{}}
    for f,(u,v) in dict(down=(X-x,Z-z),up=(X-x,Z-z),north=(X-x,Y-y),south=(X-x,Y-y),west=(Z-z,Y-y),east=(Z-z,Y-y)).items(): e['faces'][f] = {'texture':'#'+t,'uv':[0,0,min(16,round(u,2)),min(16,round(v,2))]}
    if rot: e['rotation'] = dict(origin=rot[0], axis=rot[1], angle=rot[2])
    return e
def modele(n, els):
    T = sorted({f['texture'][1:] for e in els for f in e['faces'].values()})
    ecrit(f'{O}/models/block/legion_neuf/{n}.json', {'parent':'minecraft:block/block','render_type':'minecraft:solid','textures':{'particle':'behemothmoon:block/legion/'+T[0],**{t:'behemothmoon:block/legion/'+t for t in T}},'elements':els})
ref = lambda m, y=0: {'model':'behemothmoon:block/legion_neuf/'+m, **({'y':y} if y else {})}
R = dict(south=0, west=90, north=180, east=270)
# ---------------------------------------------------------------- longue-vue de guet, deux blocs de haut ; elle vise vers « facing »
P = [8,20,8]; pied = []
for ax, s in (('x',22.5),('x',-22.5),('z',22.5),('z',-22.5)):
    pied += [b(7,0,7,9,20,9,'bois',(P,ax,s)), b(6.6,-1.4,6.6,9.4,1.6,9.4,'fer',(P,ax,s)), b(6.7,9,6.7,9.3,10.4,9.3,'bronze',(P,ax,s))]
modele('longue_vue', pied+[b(7,7,7,9,16,9,'fer'), b(6.4,5,6.4,9.6,7.4,9.6,'or'), b(7.2,3.6,7.2,8.8,5,8.8,'sang'), b(5.6,13,5.6,10.4,14.6,10.4,'bronze')])
def tube(r, z, Z, t, cy=14.5): k = round(r*.6,2); return [b(8-r,cy-k,z,8+r,cy+k,Z,t), b(8-k,cy+k,z,8+k,cy+r,Z,t), b(8-k,cy-r,z,8+k,cy-k,Z,t)]       # trois morceaux qui ne se recouvrent pas
modele('longue_vue_1', [b(5,2,5,11,4.4,11,'fer'), b(5.6,4.4,5.6,10.4,6,10.4,'bronze'), b(2.2,6,6.2,13.8,8,9.8,'bronze'), b(2.2,8,6.6,3.8,17,9.4,'bronze'), b(12.2,8,6.6,13.8,17,9.4,'bronze'), b(1.5,13.4,7,2.2,15.6,9,'or'), b(13.8,13.4,7,14.5,15.6,9,'or'), b(7,0,7,9,2,9,'fer')]
  + tube(2.5,-5,-4,'or') + tube(1.8,-4,-1,'noir') + tube(2.6,-1,8,'cuir') + tube(3.2,1,2,'or') + tube(3.3,7,8.4,'or') + tube(3.1,8.4,17.4,'cuir') + tube(4,16.6,18,'or') + tube(3.8,18,26.4,'fer') + tube(4.2,21,22,'bronze') + tube(5,26.4,29.6,'bronze') + tube(3.9,29.4,29.9,'rubis') + tube(5.3,29,30,'or')[:0]
  + [b(7.3,18,19,8.7,19.8,25,'sang'), b(7.3,19.8,23.4,8.7,21,25,'or')])
ecrit(O+'/blockstates/legion_longue_vue.json', {'variants':{f'facing={f},part={p}':ref('longue_vue'+('_1' if p else ''),r) for f,r in R.items() for p in (0,1)}})
# ---------------------------------------------------------------- pan de tente rayé : haut au dos, descend vers « facing »
el = []
for i in range(8):
    for x,t in ((0,'rouge'),(8,'blanc')): el.append(b(x,max(0,10.8-2*i),2*i,x+8,16-2*i,2*i+2,t))
modele('pente', el)
# avec pignon : la toile descend jusqu'en bas dans le plan de la laize (au milieu du bloc), pour fermer le fond d'une tente sans jour
modele('pente_pignon', el+[b(7,0,2*i,9,max(0,10.8-2*i),2*i+2,'rouge') for i in range(6) if 10.8-2*i > 0])
ecrit(O+'/blockstates/legion_pente.json', {'variants':{f'facing={f},pignon={g}':ref('pente'+('_pignon' if g == 'true' else ''),r) for f,r in R.items() for g in ('false','true')}})
# ---------------------------------------------------------------- cible d'entraînement : bottes de paille cerclées, sur pieds
def disque(r, z, Z, tt, cx=8, cy=9): k = r*.72; q = r*.38; return [b(cx-r,cy-q,z,cx+r,cy+q,Z,tt)]+[b(cx-w,y,z,cx+w,Y,Z,tt) for w,y,Y in ((k,cy+q,cy+k),(k,cy-k,cy-q),(q,cy+k,cy+r),(q,cy-r,cy-k))]
modele('cible', [b(1.5,0,3,3.5,9,5,'bois'), b(12.5,0,3,14.5,9,5,'bois'), b(1.5,0,3,3.5,1.6,12,'bois'), b(12.5,0,3,14.5,1.6,12,'bois'), b(1,8,3.2,15,10,4.8,'bois')]
  + disque(7,5,6.2,'lin') + disque(7.4,6.2,7.2,'bronze') + disque(7,7.2,8.6,'lin') + disque(5.6,8.6,9,'rouge') + disque(4,9,9.4,'blanc') + disque(2.4,9.4,9.8,'rouge') + disque(1.1,9.8,10.2,'or')
  + [b(10.6,11,9,11,11.4,15,'bois'), b(10.3,10.7,14,11.3,11.7,15.6,'os'), b(5.4,7,9,5.8,7.4,14,'bois'), b(5.1,6.7,13,6.1,7.7,14.6,'os')])
ecrit(O+'/blockstates/legion_cible.json', {'variants':{f'facing={f}':ref('cible',r) for f,r in R.items()}})
# ---------------------------------------------------------------- mannequin d'entraînement, deux blocs : nu, ou habillé en soldat du Val
V = 'behemothmoon:block/val/'
def modele2(n, els):
    T = sorted({f['texture'][1:] for e in els for f in e['faces'].values()})
    ecrit(f'{O}/models/block/legion_neuf/{n}.json', {'parent':'minecraft:block/block','render_type':'minecraft:solid','textures':{'particle':'behemothmoon:block/legion/bois',**{t:(V+t[2:] if t.startswith('v_') else 'behemothmoon:block/legion/'+t) for t in T}},'elements':els})
pied = [b(3,0,7,13,1.6,9,'bois'), b(7,0,3,9,1.6,13,'bois'), b(7,1.6,7,9,16,9,'bois'), b(6.4,1.6,6.4,9.6,2.6,9.6,'fer')]
def buste(t, ceint, casque): return ([b(4.6,-3,5.6,11.4,8.6,10.4,t), b(4.4,-.6,5.4,11.6,.8,10.6,ceint), b(-2,5.4,7,18,7.6,9,'bois'), b(-2.4,5,6.6,-.6,8,9.4,'lin'), b(16.6,5,6.6,18.4,8,9.4,'lin'), b(7,8.6,7,9,10,9,'bois'), b(5.2,10,5.2,10.8,16,10.8,'lin'), b(5,13.4,5,11,14.2,11,'bois')]
  + ([b(4.8,14.2,4.8,11.2,17,11.2,'v_jade'), b(7.3,17,4.6,8.7,19.4,11.4,'v_nacre'), b(4.8,11,4.8,5.6,14.2,8,'v_jade'), b(10.4,11,4.8,11.2,14.2,8,'v_jade'), b(3.6,6.4,5,6.6,9.2,11,'v_jade_clair'), b(9.4,6.4,5,12.4,9.2,11,'v_jade_clair'), b(6.6,2.6,10.4,9.4,5.4,10.9,'v_or')] if casque else [b(5,2,10.4,6,5,10.8,'bois'), b(8.4,-1,10.4,9.4,3,10.8,'bois')])
  + [b(6,12,10.8,7,12.8,11.1,'noir'), b(9,12,10.8,10,12.8,11.1,'noir')])
bas = lambda t: pied+[b(4.6,9,5.6,11.4,16,10.4,t), b(5.2,6,6,10.8,9,10,t)]
entaille = [b(5.2,3.4,10.4,11,4.1,10.95,'noir'), b(5.6,-2,10.4,9.4,-1.4,10.95,'noir')]
modele2('mannequin', bas('lin')); modele2('mannequin_1', buste('lin','cuir',False))
modele2('mannequin_val', bas('v_jade')); modele2('mannequin_val_1', buste('v_jade','v_or',True)+entaille)
ecrit(O+'/blockstates/legion_mannequin.json', {'variants':{f'facing={f},part={p},tenue={h}':ref('mannequin'+('_val' if h == 'val' else '')+('_1' if p else ''),r) for f,r in R.items() for p in (0,1) for h in ('paille','val')}})
# ---------------------------------------------------------------- mine : voie, wagonnet, baril de poudre
def voie(y0=0): return [b(1,y0,z,15,y0+1.2,z+2.6,'bois') for z in (.7,4.7,8.7,12.7)]+[b(3,y0+1.2,0,4.4,y0+2.4,16,'fer'), b(11.6,y0+1.2,0,13,y0+2.4,16,'fer')]
modele('rail', voie())
# en pente : monte vers le nord, une marche de 4 pixels par traverse, rails en biais
modele('rail_pente', [e for i in range(4) for e in [b(1,12-4*i,1+4*i-1,15,13.2-4*i+2,3.4+4*i-1,'bois')]]+[b(3,7.4,-3.3,4.4,8.8,19.3,'fer',([8,8,8],'x',45)), b(11.6,7.4,-3.3,13,8.8,19.3,'fer',([8,8,8],'x',45))])
def courbe():
    """un quart de tour, de l'ouest vers le nord, centré sur le coin nord-ouest : cinq morceaux droits par rail, deux traverses rayonnantes"""
    import math
    E = [b(6.7,0,4.2,9.3,1.2,13.6,'bois',([0,0,0],'y',22.5)), b(4.2,0,6.7,13.6,1.2,9.3,'bois',([0,0,0],'y',-22.5))]
    E[0]['from'][0],E[0]['to'][0] = -1.3,1.3; E[1]['from'][2],E[1]['to'][2] = -1.3,1.3; E[0]['from'][2],E[0]['to'][2] = 4.2,13.6; E[1]['from'][0],E[1]['to'][0] = 4.2,13.6
    for r in (3.7,12.3):
        l = r*math.tan(math.radians(11.25)); a,c = r-.7,r+.7; o = [0,0,0]
        E += [b(0,1.2,a,l,2.4,c,'fer'), b(a,1.2,0,c,2.4,l,'fer'), b(-l,1.2,a,l,2.4,c,'fer',(o,'y',22.5)), b(-l,1.2,a,l,2.4,c,'fer',(o,'y',45)), b(a,1.2,-l,c,2.4,l,'fer',(o,'y',-22.5))]
    return E
modele('rail_courbe', courbe())
F = lambda m, y: ref(m, y)
ecrit(O+'/blockstates/legion_rail.json', {'variants':{'shape=north_south':F('rail',0),'shape=east_west':F('rail',90),'shape=ascending_north':F('rail_pente',0),'shape=ascending_east':F('rail_pente',90),'shape=ascending_south':F('rail_pente',180),'shape=ascending_west':F('rail_pente',270),
  'shape=north_west':F('rail_courbe',0),'shape=north_east':F('rail_courbe',90),'shape=south_east':F('rail_courbe',180),'shape=south_west':F('rail_courbe',270)}})
roues = [b(x,1.4,z,X,5.4,z+4,'noir') for x,X in ((2.4,4),(12,13.6)) for z in (1.6,10.4)]+[b(2.2,2.8,z+1.2,13.8,4.2,z+2.6,'fer') for z in (1.8,10.6)]
caisson = [b(2.4,4.4,.4,13.6,6,15.6,'fer'), b(1.4,6,0,2.8,14,16,'bois'), b(13.2,6,0,14.6,14,16,'bois'), b(2.8,6,0,13.2,14,1.4,'bois'), b(2.8,6,14.6,13.2,14,16,'bois')]+[b(1,y,-.3,15,y+1.2,.2,'bronze') for y in (7,12)]+[b(1,y,15.8,15,y+1.2,16.3,'bronze') for y in (7,12)]+[b(1,13.6,-.2,2.9,14.8,16.2,'fer'), b(13.1,13.6,-.2,15,14.8,16.2,'fer')]
modele('wagonnet', roues+caisson)
def modele3(n, els, tex):
    T = sorted({f['texture'][1:] for e in els for f in e['faces'].values()})
    ecrit(f'{O}/models/block/legion_neuf/{n}.json', {'parent':'minecraft:block/block','render_type':'minecraft:solid','textures':{'particle':'behemothmoon:block/legion/bois',**{t:tex.get(t,'behemothmoon:block/legion/'+t) for t in T}},'elements':els})
tas = [b(2.8,8,1.4,13.2,14.4,14.6,'m'), b(4,14.4,3,12,16.6,13,'m'), b(5.6,16.6,5,10,18.4,10,'m'), b(3.2,14.4,10,6,15.6,13.6,'m')]
modele3('wagonnet_sanguinite', roues+caisson+tas, {'m':'behemothmoon:block/raw_sanguinite_block'}); modele3('wagonnet_roche', roues+caisson+tas, {'m':'behemothmoon:block/scorched_rock'})
def coucher(els):                                                # renversé sur le flanc : (x,y) -> (16-y, x)
    r = []
    for e in els:
        (x,y,z),(X,Y,Z) = e['from'],e['to']; t = next(iter(e['faces'].values()))['texture'][1:]; r.append(b(16-Y,x-1,z,16-y,X-1,Z,t))
    return r
modele('wagonnet_couche', coucher(roues+caisson))
ecrit(O+'/blockstates/legion_wagonnet.json', {'variants':{f'charge={c},facing={f}':ref('wagonnet'+('' if c == 'vide' else '_'+c),r) for f,r in R.items() for c in ('vide','sanguinite','roche','couche')}})
def rond(r, k, y, Y, t): return [b(8-r,y,8-k,8+r,Y,8+k,t), b(8-k,y,8+k,8+k,Y,8+r,t), b(8-k,y,8-r,8+k,Y,8-k,t)]
modele('poudre', rond(6,4,0,1.4,'brai')+rond(6.4,4.3,1.4,2.8,'fer')+rond(6,4,2.8,4.6,'brai')+rond(6.35,4,4.6,9.4,'rouge')+rond(6,4,9.4,11,'brai')+rond(6.4,4.3,11,12.4,'fer')+rond(6,4,12.4,14,'brai')+rond(4.4,3,14,14.6,'bois')
  + [b(7.3,5.4,1.2,8.7,8.6,14.8,'blanc'), b(1.2,5.4,7.3,14.8,8.6,8.7,'blanc'), b(7.4,14.6,7.4,8.6,17.6,8.6,'lin'), b(7.2,17.6,7.2,8.8,18.6,8.8,'rouge')])
ecrit(O+'/blockstates/legion_poudre.json', {'variants':{'':ref('poudre')}})
# ---------------------------------------------------------------- la paroi que rien n'entame : lisse, sombre, des veines qui battent
from PIL import Image
import math, random
TX = O+'/textures/block/legion_neuf'; os.makedirs(TX, exist_ok=True)
def paroi():
    """trois faces : lisse, veine qui descend, nœud ; la même pierre dessous, pour que rien ne se voie entre deux blocs"""
    n = 24; r = random.Random(8); base = [[r.randint(-2,2)+round(2*math.sin((x+2*y)/16*2*math.pi)) for x in range(16)] for y in range(16)]
    def veines(sorte):
        V = {}
        if sorte in ('veine','noeud'):
            for y in range(16): V[int(7.5+2.2*math.sin(y/16*2*math.pi))%16,y] = 1
        if sorte == 'noeud':
            for x in range(16): V[x,int(7.5+1.6*math.sin(x/16*2*math.pi+math.pi))%16] = 1
        return V
    for sorte in ('lisse','veine','noeud'):
        V = veines(sorte); im = Image.new('RGB',(16,16*(n if V else 1)))
        for k in range(n if V else 1):
            p = k/n; coup = max(math.exp(-((p-.10)/.05)**2),.7*math.exp(-((p-.30)/.06)**2))                 # deux coups, puis un long silence
            for y in range(16):
                for x in range(16):
                    d = base[y][x]; c = [19+d,14+d,25+d]; pres = max([V.get(((x+a)%16,(y+b)%16),0)*(1 if (a,b) == (0,0) else .3) for a in (-1,0,1) for b in (-1,0,1)]) if V else 0
                    f = pres*(.36+.64*coup); im.putpixel((x,y+16*k),(min(255,int(c[0]+f*220)),min(255,int(c[1]+f*78)),min(255,int(c[2]+f*62))))
        im.save(f'{TX}/paroi_{sorte}.png')
        if V: json.dump({'animation':{'frametime':3,'interpolate':True}}, open(f'{TX}/paroi_{sorte}.png.mcmeta','w'))
paroi(); P0 = 'behemothmoon:block/legion_neuf/paroi_'
for old in ('paroi.png','paroi.png.mcmeta'):
    if os.path.exists(TX+'/'+old): os.remove(TX+'/'+old)
ecrit(O+'/models/block/legion_neuf/paroi_lisse.json', {'parent':'minecraft:block/cube_all','textures':{'all':P0+'lisse'}})
ecrit(O+'/models/block/legion_neuf/paroi_veine.json', {'parent':'minecraft:block/cube_column','textures':{'side':P0+'veine','end':P0+'noeud'}})
ecrit(O+'/models/block/legion_neuf/paroi_noeud.json', {'parent':'minecraft:block/cube_all','textures':{'all':P0+'noeud'}})
ecrit(O+'/blockstates/legion_paroi.json', {'variants':{f'veine={v}':ref('paroi_'+v) for v in ('lisse','veine','noeud')}})
# ---------------------------------------------------------------- le fil et la soie d'Ysmera
def soie():
    r = random.Random(5); im = Image.new('RGB',(16,16)); fl = Image.new('RGB',(16,16))
    for y in range(16):
        for x in range(16):
            k = math.sin((x+.45*y)*math.pi/2)*.5+math.sin((x*.5-y)*math.pi/4)*.35+r.uniform(-.18,.18); f = max(0,min(1,.5+.45*k))
            im.putpixel((x,y),(int(92+118*f),int(8+24*f),int(18+26*f)))
            g = .75+.25*math.sin(y*math.pi/2+x*.6); fl.putpixel((x,y),(int(214*g+30),int(26*g+8),int(38*g+10)))
    im.save(TX+'/soie.png'); fl.save(TX+'/fil.png')
soie(); FL = 'behemothmoon:block/legion_neuf/fil'
def brin(x,y,z,X,Y,Z,rot=None):
    e = {'from':[x,y,z],'to':[X,Y,Z],'shade':False,'faces':{d:{'uv':[0,0,16,1],'texture':'#f'} for d in ('north','south','east','west','up','down')}}
    if rot: e['rotation'] = {'origin':[8,8,8],'axis':rot[0],'angle':rot[1]}
    return e
H = 11.32; q, Q = 7.3, 8.7                                       # une diagonale mesure 22,6 : le brin va d'un coin à l'autre du bloc
FIL = {'x':[brin(0,q,q,16,Q,Q)], 'z':[brin(q,q,0,Q,Q,16)], 'y':[brin(q,0,q,Q,16,Q)], 'xz':[brin(8-H,q,q,8+H,Q,Q,('y',-45))], 'zx':[brin(8-H,q,q,8+H,Q,Q,('y',45))],
       'monte_est':[brin(8-H,q,q,8+H,Q,Q,('z',45))], 'monte_ouest':[brin(8-H,q,q,8+H,Q,Q,('z',-45))], 'monte_sud':[brin(q,q,8-H,Q,Q,8+H,('x',-45))], 'monte_nord':[brin(q,q,8-H,Q,Q,8+H,('x',45))],
       'noeud':[brin(0,q,q,16,Q,Q), brin(q,q,0,Q,Q,16), brin(8-H,q,q,8+H,Q,Q,('y',45)), brin(8-H,q,q,8+H,Q,Q,('y',-45)), brin(5.5,5.5,5.5,10.5,10.5,10.5)]}
BRINS = {'bas':[brin(q,0,q,Q,8,Q), brin(q-1,6.2,q-1,Q+1,7.3,Q+1)], 'haut':[brin(q,8,q,Q,16,Q), brin(q-1,8.7,q-1,Q+1,9.8,Q+1)]}      # le brin qui descend ou monte jusqu'à la soie, avec son nœud
VF = {}
for n,e in FIL.items():
    for ba in (0,1):
        for ha in (0,1):
            m = f"fil_{n}{'_bas' if ba else ''}{'_haut' if ha else ''}"; ecrit(f'{O}/models/block/legion_neuf/{m}.json', {'parent':'minecraft:block/block','ambientocclusion':False,'render_type':'minecraft:solid','textures':{'particle':FL,'f':FL},'elements':e+BRINS['bas']*ba+BRINS['haut']*ha})
            VF[f"bas={'true' if ba else 'false'},forme={n},haut={'true' if ha else 'false'}"] = ref(m)
ecrit(O+'/blockstates/legion_fil.json', {'variants':VF})
# ---------------------------------------------------------------- la brique émaillée : le rouge de la Légion, sans valeur
def email():
    im = Image.open(os.path.join(os.path.dirname(os.path.realpath(__file__)),'../../../src/main/resources/assets/behemothmoon/textures/block/legion/rempart.png')).convert('RGB'); L = [sum(p)/3 for p in im.getdata()]; lo,hi = min(L),max(L); r = random.Random(11); o = Image.new('RGB',im.size); W = im.width; D_ = []
    for i,v in enumerate(L):
        k = (v-lo)/(hi-lo or 1); g = .10 if (i%W+2*(i//W))%(W//2 or 1) == 0 and k > .45 else 0; k = min(1,k*.92+g+r.uniform(-.03,.03)); D_.append((int(44+112*k),int(6+24*k*k+50*g),int(11+26*k*k+50*g)))
    o.putdata(D_); o.save(TX+'/email.png')
email(); ecrit(O+'/models/block/legion_neuf/email.json', {'parent':'minecraft:block/cube_all','textures':{'all':'behemothmoon:block/legion_neuf/email'}}); ecrit(O+'/blockstates/legion_email.json', {'variants':{'':ref('email')}})
ecrit(O+'/models/block/legion_neuf/soie.json', {'parent':'minecraft:block/cube_all','textures':{'all':'behemothmoon:block/legion_neuf/soie'}}); ecrit(O+'/blockstates/legion_soie.json', {'variants':{'':ref('soie')}})
# ---------------------------------------------------------------- le brasier de levée : le générateur de soldats de la Légion
cage = [b(0,0,0,16,2,16,'basalte'), b(1,2,1,15,3.4,15,'fer')]+[b(x,3.4,z,x+2.2,13.4,z+2.2,'fer') for x in (.6,13.2) for z in (.6,13.2)]+[b(0,13.4,0,16,15,3,'noir'), b(0,13.4,13,16,15,16,'noir'), b(0,13.4,3,3,15,13,'noir'), b(13,13.4,3,16,15,13,'noir')]
cage += [b(x,3.4,1.2,x+.9,13.4,2.1,'acier') for x in (4.4,7.55,10.7)]+[b(x,3.4,13.9,x+.9,13.4,14.8,'acier') for x in (4.4,7.55,10.7)]+[b(1.2,3.4,z,2.1,13.4,z+.9,'acier') for z in (4.4,7.55,10.7)]+[b(13.9,3.4,z,14.8,13.4,z+.9,'acier') for z in (4.4,7.55,10.7)]
cage += [b(x,15,z,x+2.4,17.4,z+2.4,'bronze') for x in (.4,13.2) for z in (.4,13.2)]
vasque = lambda feu: [b(4,3.4,4,12,5,12,'bronze'), b(4.8,5,4.8,11.2,6,11.2,'lave' if feu else 'cendre')]
coeur = [b(6,7,6,10,12.4,10,'rubis',([8,9.7,8],'y',45)), b(7,5.9,7,9,14,9,'rubis',([8,9.7,8],'y',22.5)), b(5.2,8.6,5.2,10.8,10.6,10.8,'or',([8,9.7,8],'y',-22.5))]
modele('levee', cage+vasque(True)+coeur); modele('levee_eteinte', cage+vasque(False)+[b(6.4,6,6.4,9.6,8.6,9.6,'noir',([8,7,8],'y',22.5)), b(5,6,8,6.2,7.2,10,'noir')])
ecrit(O+'/blockstates/legion_levee.json', {'variants':{'lit=true':ref('levee'),'lit=false':ref('levee_eteinte')}})
# ---------------------------------------------------------------- recettes
def recette(n, motif, cle, nb=1): ecrit(f'{N}/data/behemothmoon/recipes/legion/{n}.json', {'type':'minecraft:crafting_shaped','category':'building','pattern':motif,'key':{k:{'item':v} for k,v in cle.items()},'result':{'item':'behemothmoon:legion_'+n,'count':nb}})
# lentille en cristal écarlate dans une longue-vue, tube de fer, pieds en bois calciné
recette('longue_vue', ['ICI',' S ','BBB'], dict(I='minecraft:iron_ingot', C='behemothmoon:scarlet_crystal', S='minecraft:spyglass', B='behemothmoon:charred_fence'))
# deux laizes écarlates, une laine blanche pour la rayure, un bâton pour la tendre
recette('pente', ['LW','LS'], dict(L='behemothmoon:legion_laize', W='minecraft:white_wool', S='minecraft:stick'), 4)
# disque de laine rouge et blanche sur botte de paille, deux bâtons pour les pieds
recette('cible', ['RWR','RHR','S S'], dict(R='minecraft:red_wool', W='minecraft:white_wool', H='minecraft:hay_block', S='minecraft:stick'))
# de la paille, un bâton en croix, une barrière calcinée pour pied
recette('mannequin', ['SHS',' H ',' B '], dict(S='minecraft:stick', H='minecraft:hay_block', B='behemothmoon:charred_fence'))
# des lingots de fer pour les rails, des planches calcinées pour les traverses
recette('rail', ['I I','IPI','I I'], dict(I='minecraft:iron_ingot', P='behemothmoon:charred_planks'), 16)
# une caisse de planches cerclée de fer, deux pépites pour les essieux
recette('wagonnet', ['P P','PIP','N N'], dict(P='behemothmoon:charred_planks', I='minecraft:iron_ingot', N='minecraft:iron_nugget'))
# un baril de cohorte rempli de poudre, une ficelle pour la mèche
recette('poudre', [' F ','GBG','GGG'], dict(F='minecraft:string', G='minecraft:gunpowder', B='behemothmoon:legion_baril'))
recette('fil', ['FFF','FCF','FFF'], dict(F='minecraft:string', C='behemothmoon:scarlet_crystal'), 16)
# un brasero de la Légion enfermé dans une cage, quatre cristaux écarlates pour le cœur
recette('levee', ['CIC','IBI','CIC'], dict(C='behemothmoon:scarlet_crystal', I='minecraft:iron_bars', B='behemothmoon:legion_brasero'))
recette('soie', ['FF','FF'], dict(F='behemothmoon:legion_fil'))
recette('email', ['RRR','RTR','RRR'], dict(R='behemothmoon:legion_rempart', T='minecraft:red_dye'), 8)
NOMS = dict(legion_email=('Brique émaillée écarlate','Scarlet Glazed Brick'), legion_levee=('Brasier de levée','Muster Brazier'), legion_fil=('Fil d’Ysmera','Ysmera’s Thread'), legion_soie=('Soie écarlate','Scarlet Silk'), legion_paroi=('???','???'), legion_rail=('Voie de mine','Mine Track'), legion_wagonnet=('Wagonnet de la Légion','Legion Mine Cart'), legion_poudre=('Baril de poudre','Powder Keg'), legion_cible=('Cible d’entraînement','Training Target'), legion_mannequin=('Mannequin d’entraînement','Training Dummy'), legion_longue_vue=('Longue-vue de guet','Watch Spyglass'), legion_pente=('Pan de tente de campagne','Campaign Tent Canvas'))
TEXTES = dict(
  legion_email=(['Le rouge de la Légion : une brique de rempart émaillée. Décor, sans sanguinite dedans.'],['The red of the Legion: a glazed rampart brick. Decorative, with no sanguinite in it.']),
  legion_levee=(['Tant qu’il brûle, des soldats de la Légion en sortent dès qu’un joueur approche à 20 blocs : quatre à la fois, douze en tout, puis il s’éteint.','Le casser y met fin pour de bon ; il ne rend que ses barreaux de fer, et les soldats levés ne portent pas de sanguinite. Fabriqué, il est éteint : un bloc de sanguinite brut le rallume pour une levée. À poser où tu veux te battre.'],['While it burns, Legion soldiers come out of it as soon as a player is within 20 blocks: four at a time, twelve in all, then it goes out.','Breaking it ends it for good; it only returns its iron bars, and mustered soldiers carry no sanguinite. A crafted one is unlit: a block of raw sanguinite lights it for one muster. Place it wherever you want a fight.']),
  legion_rail=(['De vrais rails : tous les wagonnets roulent dessus, celui de la Légion comme ceux du jeu. Virages et pentes comme les rails classiques.'],["Real rails: every minecart runs on them, the Legion's and the game's. Curves and slopes work like ordinary rails."]),
  legion_wagonnet=(['Un vrai wagonnet : posé sur des rails, il roule, se pousse et se laisse tirer. 27 cases, comme un coffre ; un entonnoir le vide.','Hors des rails il reste à l’arrêt, debout ou renversé. Chargé de minerai, son tas se voit.'],['A real minecart: on rails it rolls and can be pushed. 27 slots, like a chest; a hopper empties it.','Off the rails it stays parked, upright or overturned. When it carries ore, the heap shows.']),
  legion_poudre=(['Une charge de mine. Le feu, une flèche enflammée ou un signal de redstone l’allume.','Elle ouvre la roche mieux que la TNT et tout ce qu’elle casse tombe au sol, sans perte.'],['A mining charge. Fire, a flaming arrow or a redstone signal sets it off.','It opens rock better than TNT, and everything it breaks drops, nothing is lost.']),
  legion_cible=(['La cible des recrues. Une flèche qui la touche donne un signal de redstone, plus fort au centre, comme le bloc cible du jeu.'],["The recruits' target. An arrow that hits it gives a redstone signal, stronger at the centre, like the game's target block."]),
  legion_mannequin=(['Un mannequin de paille, haut de deux blocs. Frappe-le : il affiche les dégâts de ton coup, sans jamais casser.','Clic droit : l’habiller en soldat du Val, qui encaisse comme un joueur en armure.'],['A straw dummy, two blocks tall. Hit it: it shows the damage of your blow and never breaks.','Right-click to dress it as a Val soldier, which takes hits like an armoured player.']),
  legion_longue_vue=(['La grande longue-vue des Vigies, haute de deux blocs. Clic droit : regarder dedans.','Une Vigie postée à 3 blocs ou moins voit à 40 blocs au lieu de 18.'],["The Vigies' great spyglass, two blocks tall. Right-click to look through it.",'A Vigie posted within 3 blocks of it sees 40 blocks away instead of 18.']),
  legion_pente=(['La toile des tentes de la Légion : le haut au dos, la pente devant. Elle abrite de la pluie de cendre, et on tombe dessus sans se faire mal.','Clic droit avec une laize écarlate : ferme le triangle du fond.'],["The canvas of the Legion's tents: high at the back, sloping to the front. It shelters from the ash rain, and falling on it does not hurt.",'Right-click with a scarlet drape: closes the triangle at the back.']),
  legion_fil=(['Le fil d’Ysmera. Tendu, il coupe : un demi-cœur et un ralentissement à chaque passage, sauf pour la Légion. Il donne aussi un signal de redstone, comme un fil de détente.','Il se tend dans le sens où on le pose, droit, en travers ou en pente ; clic droit : changer de sens. Il se casse d’un coup, à la main, et tombe au sol ; aux cisailles, sans déclencher son signal.'],["Ysmera's thread. Once stretched, it cuts: half a heart and a slow each time you cross it, except for the Legion. It also gives a redstone signal, like a tripwire.",'It stretches the way you place it: straight, diagonal or sloping; right-click to turn it. It breaks in one hit by hand and drops; with shears, it breaks without setting off its signal.']),
  legion_soie=(['La soie des mages d’Ysmera. On tombe dessus sans se faire mal, et elle étouffe les bruits comme la laine.'],["The silk of Ysmera's mages. Falling on it does not hurt, and it muffles sounds like wool."]))
ecrit(N+'/textes.json', dict(noms=NOMS, jei=TEXTES))
if __name__ == '__main__': print('blocs :', ', '.join(NOMS))
