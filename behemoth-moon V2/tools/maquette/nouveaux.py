"""Blocs proposés pour le Val, faits seulement avec les textures du mod. Écrit nouveaux/assets (blockstates et modèles).
À brancher en Java au moment de réunir le lot : lit (BedBlock + poste « maison » des villageois), tonneau, caisse et étagère (rangement)."""
import json, os
from blocs import RACINES
O = RACINES[1]+'/behemothmoon'; [os.makedirs(f'{O}/{d}', exist_ok=True) for d in ('blockstates','models/block/val_neuf')]
F = ('down','up','north','south','west','east')
def b(x,y,z,X,Y,Z,t,rot=None,**autre):
    """boîte ; t : texture, autre : up='x' pour une face différente"""
    e = {'from':[x,y,z],'to':[X,Y,Z],'faces':{}}
    for f in F:
        q = {'texture':'#'+autre.get(f,t)}; bord = {'down':y==0,'up':Y==16,'north':z==0,'south':Z==16,'west':x==0,'east':X==16}[f]
        if bord and not rot: q['cullface'] = f
        e['faces'][f] = q
    if rot: e['rotation'] = rot
    return e
def modele(n, els, rt='cutout'):
    T = {f['texture'][1:] for e in els for f in e['faces'].values()}
    json.dump({'parent':'minecraft:block/block','render_type':'minecraft:'+rt,'textures':{'particle':f'behemothmoon:block/val/{sorted(T)[0]}',**{t:f'behemothmoon:block/val/{t}' for t in sorted(T)}},'elements':els}, open(f'{O}/models/block/val_neuf/{n}.json','w'), separators=(',',':'))
R = {'south':0,'west':90,'north':180,'east':270}
def etats(n, v): json.dump({'variants':v}, open(f'{O}/blockstates/{n}.json','w'), indent=1)
def ref(m, y=0): return {'model':f'behemothmoon:block/val_neuf/{m}', **({'y':y} if y else {})}

# ---- boiserie : le bois brun des meubles du Val, en planches, dalle et escalier
tx = 'behemothmoon:block/val/boiserie'; md = lambda n, p, T: json.dump({'parent':'minecraft:block/'+p,'textures':T}, open(f'{O}/models/block/val_neuf/{n}.json','w'))
md('boiserie','cube_all',{'all':tx}); T3 = {'bottom':tx,'top':tx,'side':tx}
for n,p in (('boiserie_dalle','slab'),('boiserie_dalle_haut','slab_top'),('boiserie_escalier','stairs'),('boiserie_escalier_inner','inner_stairs'),('boiserie_escalier_outer','outer_stairs')): md(n,p,T3)
etats('val_boiserie', {'':ref('boiserie')}); etats('val_boiserie_dalle', {'type=bottom':ref('boiserie_dalle'),'type=top':ref('boiserie_dalle_haut'),'type=double':ref('boiserie')})
S = json.dumps(json.load(open(RACINES[0]+'/behemothmoon/blockstates/val_tuile_escalier.json'))).replace('block/val/tuile_escalier','block/val_neuf/boiserie_escalier'); open(f'{O}/blockstates/val_boiserie_escalier.json','w').write(S)

# ---- lit : modèle tête au sud, pied au nord de la pièce ; facing = du pied vers la tête, comme en vanilla
cadre = [b(0,3,0,1.5,7,16,'brun'), b(14.5,3,0,16,7,16,'brun'), b(1.5,3,0,14.5,5,16,'ecorce')]
modele('lit_tete', cadre+[b(1.5,5,0,14.5,8.5,14,'lin'), b(1.2,8,0,14.8,9.4,3,'voile'), b(1.2,7.9,3,14.8,9.7,4.2,'or'), b(3,8.5,7,13,11,12.8,'ivoire'), b(3.4,8.7,6.6,12.6,10.6,7,'fleur'),
  b(0,0,14,16,15,16,'brun'), b(0,15,13.6,16,16,16,'bronze'), b(2,8,13.5,14,14,14,'ocean'), b(7,10,13.2,9,12,13.5,'or'), b(6,10.7,13.3,10,11.3,13.6,'or'), b(0,0,12.6,2,3,14,'ecorce'), b(14,0,12.6,16,3,14,'ecorce')])
modele('lit_pied', cadre+[b(1.5,5,1.5,14.5,8,16,'lin'), b(1.2,7.4,1.4,14.8,9.4,16,'voile'), b(.9,4.4,2,1.5,9,16,'voile'), b(14.5,4.4,2,15.1,9,16,'voile'), b(1.1,9.4,5,14.9,9.6,6,'or'), b(1.1,9.4,8,14.9,9.6,9,'or'), b(6,9.4,11,10,9.65,15,'champagne'),
  b(0,0,0,16,10,1.6,'brun'), b(0,10,0,16,11,2,'bronze'), b(3,4,-.2,13,9,0,'ocean'), b(0,0,1.6,2,3,3,'ecorce'), b(14,0,1.6,16,3,3,'ecorce')])
etats('val_lit', {f'facing={f},part={p}':ref('lit_'+q,r) for f,r in R.items() for p,q in (('head','tete'),('foot','pied'))})

# ---- tonneau
modele('tonneau', [b(3,0,2,13,16,14,'boiserie',up='ecorce',down='ecorce'), b(2,0,3,14,16,13,'boiserie',up='ecorce',down='ecorce'), b(1.4,3,3.4,14.6,13,12.6,'boiserie'), b(3.4,3,1.4,12.6,13,14.6,'boiserie'), b(2,3,2,14,13,14,'boiserie'),
  b(1.1,3.4,3.1,14.9,4.8,12.9,'bronze'), b(3.1,3.4,1.1,12.9,4.8,14.9,'bronze'), b(1.8,3.4,1.8,14.2,4.8,14.2,'bronze'), b(1.1,11.2,3.1,14.9,12.6,12.9,'bronze'), b(3.1,11.2,1.1,12.9,12.6,14.9,'bronze'), b(1.8,11.2,1.8,14.2,12.6,14.2,'bronze'),
  b(4,15.4,4,12,15.6,12,'miel'), b(7,16,7,9,16.6,9,'or')])
etats('val_tonneau', {'':ref('tonneau')})
# ---- caisse
cad = [b(a,0,c,a+2,16,c+2,'brun') for a in (0,14) for c in (0,14)]+[b(2,y,c,14,y+2,c+2,'brun') for y in (0,14) for c in (0,14)]+[b(a,y,2,a+2,y+2,14,'brun') for y in (0,14) for a in (0,14)]
modele('caisse', cad+[b(1,1,1,15,15,15,'boiserie'), b(6,6,.3,10,10,1,'laque'), b(7,7,.1,9,9,.4,'or'), b(6,6,15,10,10,15.7,'laque'), b(7,7,15.6,9,9,15.9,'or')])
etats('val_caisse', {'':ref('caisse')})
# ---- étagère murale : dos au nord quand elle regarde au sud
pl = [b(0,1,0,16,2.4,7,'brun'), b(0,8.6,0,16,10,7,'brun')]+[b(a,-.0,0,a+1.4,1,5,'bronze') for a in (2,12.6)]+[b(a,7,0,a+1.4,8.6,5,'bronze') for a in (2,12.6)]
def pot(x,y,z,l,h,t,bouchon='bronze'): return [b(x,y,z,x+l,y+h,z+l,t), b(x+.7,y+h,z+.7,x+l-.7,y+h+.8,z+l-.7,bouchon)]
G = {'pots': pot(1.5,2.4,1.6,4,4,'jade','voile')+pot(6.4,2.4,2,3.4,3,'or','miel')+pot(10.6,2.4,1.4,4.2,4,'indigo','fleur')+pot(2,10,2,3.4,3.4,'livre')+pot(6.6,10,1.6,4,4.6,'nacre','ocean')+pot(11.8,10,2.2,3,3,'pousse'),
     'bocaux': pot(1.4,2.4,2,3.2,4.4,'verre')+pot(5.4,2.4,2.2,3,3.6,'miel','champagne')+pot(9,2.4,1.8,3.4,4.6,'lueur')+[b(13,2.4,1,14.4,7,5.6,'livre')]+[b(1.2+i*1.7,10,1,2.7+i*1.7,14+i%2*.8,5.8,c) for i,c in enumerate(('ocean','livre','indigo','champagne'))]+pot(9.4,10,1.8,4,3.6,'pousse','ambre'),
     'vaisselle': [b(1.5+i*4.4,2.4,1.2,5.1+i*4.4,6,1.8,'nacre') for i in range(3)]+[b(2.3+i*4.4,3.2,1.8,4.3+i*4.4,5.2,2,'jade') for i in range(3)]+pot(1.6,10,2,3,3,'miel')+[b(6,10,1.6,10.4,11.4,6,'nacre'), b(6.4,11.4,2,10,12.6,5.6,'nacre')]+pot(12,10,2.4,2.6,2.6,'jade_clair'),
     'etoffes': [b(1.2+i*4.8,2.4,.8,5.4+i*4.8,6.4,6.4,c) for i,c in enumerate(('voile','champagne','indigo'))]+[b(1.6,10,1,7.4,12,6.4,'livre'), b(1.9,12,1.2,7.1,13.8,6.2,'ivoire'), b(9,10,1,14.6,12.2,6.4,'mousse'), b(9.4,12.2,1.2,14.2,13.6,6,'ocean')]}
for g,e in G.items(): modele('etagere_'+g, pl+e)
etats('val_etagere', {f'facing={f},garni={g}':ref('etagere_'+g,r) for f,r in R.items() for g in G})
# ---- auvent de toile : accroché au nord, descend vers le sud
COUL = {'ilun':('ocean','lin'),'miel':('miel','champagne'),'jade':('mousse','ivoire'),'violet':('indigo','nacre')}
for c,(p,s) in COUL.items():
    r = {'origin':[8,11,8],'axis':'x','angle':22.5}
    modele('auvent_'+c, [b(i*4,10.6,-.7,i*4+4,11.4,16.7,p if i%2==0 else s,r) for i in range(4)]+[b(i*4,4.6,15.2,i*4+4,7.9 if i%2 else 8.1,15.9,p if i%2==0 else s) for i in range(4)]+[b(0,7.4,14.7,16,8.2,15.3,'brun'), b(0,13.6,0,16,15,1,'brun')])
etats('val_auvent', {f'couleur={c},facing={f}':ref('auvent_'+c,r) for f,r in R.items() for c in COUL})
# ---- étoffe qui sèche : longues laizes à plis, au centre du bloc, sous une poutre ou une autre étoffe
for c,(p,s) in {'ilun':('ocean','champagne'),'miel':('ambre','livre'),'jade':('mousse','nacre'),'violet':('indigo','champagne'),'ecru':('lin','ombre')}.items():
    pli = [(0.6,7.2),(3.3,8),(6,7.4),(8.7,8.2),(11.4,7.5),(14,8)]
    for part in ('haut','milieu','bas'):
        e = [b(x,2.5 if part=='bas' else 0,z,min(x+2.7,15.4),16,z+.7,p) for x,z in pli]
        if part == 'haut': e += [b(0,14.6,6.9,16,16,9.1,'brun')]
        if part == 'bas': e += [b(x,.9,z,min(x+2.7,15.4),2.5,z+.75,s) for x,z in pli]
        modele(f'etoffe_{c}_{part}', e)
etats('val_etoffe', {f'couleur={c},facing={f},partie={q}':ref(f'etoffe_{c}_{q}',r) for f,r in R.items() for c in ('ilun','miel','jade','violet','ecru') for q in ('haut','milieu','bas')})

# ---- nénuphar du Val : feuille de jade, fleur d'ivoire au coeur d'or (celui du Croissant est violet)
from PIL import Image
os.makedirs(f'{O}/textures/block/val', exist_ok=True)
src = Image.open(RACINES[0]+'/behemothmoon/textures/block/moon_lily.png').convert('RGBA'); L = sorted({p for p in src.get_flattened_data() if p[3]}, key=sum)
TEINTE = [(38,104,88),(58,142,112),(92,184,142),(196,172,104),(232,212,160),(246,236,208),(255,250,235)]
im = src.copy(); im.putdata([(*TEINTE[min(len(TEINTE)-1, L.index(p)*len(TEINTE)//len(L))],255) if p[3] else (0,0,0,0) for p in src.get_flattened_data()]); im.save(f'{O}/textures/block/val/nenuphar.png')
json.dump({'parent':'minecraft:block/lily_pad','render_type':'minecraft:cutout','textures':{k:'behemothmoon:block/val/nenuphar' for k in ('texture','particle')}}, open(f'{O}/models/block/val_neuf/nenuphar.json','w'))
etats('val_nenuphar', {'':ref('nenuphar')})

# ---- église : vitraux (2 de large, 5 de haut, trois sujets), grande rose 8 x 8, cloche. Lignes de plomb calculées sur les frontières des couleurs.
import math
from PIL import ImageDraw
TV = RACINES[0]+'/behemothmoon/textures/block/val/'; PIERRE = Image.open(TV+'pierre.png').convert('RGBA')
PLOMB = (34,38,48,255); VERRES = dict(nuit=(28,58,120), ciel=(52,118,176), lagon=(48,176,176), jade=(64,170,120), sapin=(28,104,84), or_=(236,184,72), miel=(222,134,52), ivoire=(244,234,206), rose=(196,104,150), prune=(104,64,146), lune=(214,232,240), rouge=(176,62,64))
def verre(w, h, sujet, S=6):
    """sujet(x, y) → (nom de verre, morceau) en pixels, ou None pour la pierre ; un trait de plomb à chaque changement de morceau"""
    im = Image.new('RGBA', (w,h)); px = im.load(); P = PIERRE.load(); L = {(x,y): sujet(x+.5, y+.5) for x in range(-1,w+1) for y in range(-1,h+1)}
    for x in range(w):
        for y in range(h):
            v = L[x,y]
            if v is None: px[x,y] = P[x%PIERRE.width, y%PIERRE.height]; continue
            if L[x+1,y] != v and (L[x+1,y] is None or x < w-1) or L[x,y+1] != v and (L[x,y+1] is None or y < h-1) or L[x-1,y] is None or L[x,y-1] is None: px[x,y] = PLOMB; continue
            c = VERRES[v[0]]; k = 1+.13*math.sin(x*.9+hash(v[1])%7)*math.cos(y*.7+hash(v[1])%5)+((hash(str(v))%9)-4)*.022; px[x,y] = tuple(min(255,max(0,int(q*k))) for q in c)+(255,)
    return im
os.environ.setdefault('PYTHONHASHSEED','0')
def h_(s): return sum(ord(c)*(i*7+3) for i,c in enumerate(str(s)))
hash = h_                                                              # toujours les mêmes nuances d'une fois à l'autre
def lancette(dessin):
    def f(x,y):
        d = abs(x-16); r = 26; haut = 25-math.sqrt(max(0, r*r-(d+r-15)**2)) if d < 15 else 99                  # tête en ogive
        if d > 14.6 or y > 78.5 or y < haut: return None
        if d > 12 or y > 75.5 or y < haut+3: return ('sapin' if int(y//6)%2 else 'or_', f'b{int(y//6)}{x>16}{d>12}')
        return dessin(x-16,y)
    return f
def fond(x,y,c=('nuit','ciel')): i,j = int((x+y*.55+60)//7), int((y-x*.45+60)//9); return (c[(i+j)%2], f'{i},{j}')
def s_arbre(x,y):
    if y > 66: return ('sapin' if int((x+30)//6)%2 else 'jade', f's{int((x+30)//6)}')
    if abs(x) < 1.8+max(0,y-52)*.18 and y > 34: return ('miel', f't{int(y//8)}')
    for i,(a,b,r) in enumerate(((0,22,7),(-6,30,5.5),(6,30,5.5),(-5,40,4.6),(5,40,4.6),(0,34,5))):
        if math.hypot(x-a,y-b) < r: return (('jade','lagon','jade','sapin','jade','lagon')[i], f'f{i}{x>a}')
    return fond(x,y,('ciel','lagon'))
def s_lune(x,y):
    r = math.hypot(x,y-27)
    if r < 8.5: return ('lune' if math.hypot(x+3.4,y-25) > 6.6 else 'ivoire', f'l{math.hypot(x+3.4,y-25) > 6.6}')
    if r < 11.2: return ('or_', f'o{int((math.atan2(y-27,x)+math.pi)/math.pi*5)}')
    for i,(b,q) in enumerate(((46,4.6),(57,3.7),(66.5,2.9))):
        if math.hypot(x,y-b) < q: return ('lune' if (x < (i-1)*2.4) else 'prune', f'p{i}{x < (i-1)*2.4}')
    return fond(x,y,('nuit','prune'))
def s_lanterne(x,y):
    if abs(x) < 6-abs(y-26)*.1 and 20 < y < 38:
        return ('ivoire','fl') if abs(x) < 2.4 and 24 < y < 35 else ('or_', f'v{x>0}{y>29}')
    if abs(x) < 7.5 and (17.5 < y <= 20 or 38 <= y < 41): return ('sapin', f'c{y>30}')
    if math.hypot(x,y-15.5) < 2.6: return ('miel','an')
    if y > 44 and abs(x-3.5*math.sin(y*.16)) < 3.4: return ('lagon' if int(y//7)%2 else 'ciel', f'r{int(y//7)}')
    a = int((math.atan2(y-29,x)+math.pi)/math.pi*7); return (('miel','rouge') if y < 44 else ('jade','sapin'))[a%2], f'ra{a}{math.hypot(x,y-29) > 17}'
SUJETS = {'arbre': s_arbre, 'lune': s_lune, 'lanterne': s_lanterne}
V_ = Image.new('RGBA', (96,96), PLOMB)
for i,n in enumerate(SUJETS): V_.paste(verre(32,80,lancette(SUJETS[n])), (i*32,0))
V_.save(f'{O}/textures/block/val/vitraux.png')
def rose(x,y):
    x -= 64; y -= 64; r = math.hypot(x,y); a = (math.atan2(y,x)/math.tau+1+1/48)%1; s = lambda n,d=0: int((a*n+d)%n); ang = lambda n,d=0: ((a*n+d)%1-.5)
    if r > 62.5: return None
    if r > 57: return ('or_' if s(48)%2 else 'sapin', f'z{s(48)}')
    if r < 9: return ('lune' if math.hypot(x+3.5,y-2.5) > 6.4 else 'ivoire', f'c{math.hypot(x+3.5,y-2.5) > 6.4}')
    if r < 12.5: return ('or_', f'd{s(12)}')
    if r < 32:                                                         # lotus de jade, douze pétales
        k = ang(12); l = .5*math.sin(math.pi*min(1,(r-12.5)/19.5))**.75
        return ('jade' if s(12)%2 else 'lagon', f'e{s(12)}{k>0}') if abs(k) < l else ('nuit', f'f{s(12,.5)}')
    if r < 35: return ('or_', f'g{s(24)}')
    if r < 57:                                                         # douze médaillons : la lune qui croît et décroît
        q = s(12); t = (q+.5)/12*math.tau-math.tau/48; mx,my = 46*math.cos(t), 46*math.sin(t); e = math.hypot(x-mx,y-my)
        if e < 7.4: p = (q-6)/6*7.4*1.9; return ('lune' if math.hypot(x-mx-p,y-my) > 7.4 else 'prune', f'h{q}{math.hypot(x-mx-p,y-my) > 7.4}')
        if e < 9.6: return ('miel', f'i{q}{x>mx}')
        return ('ciel' if r > 46 else 'nuit', f'j{s(12,.5)}{r>46}')
R_ = verre(128,128,rose); R_.save(f'{O}/textures/block/val/rose.png')
def panneau(n, tex, u, v, T):
    """une case de verre de 2 pixels d'épaisseur ; u, v : la case dans l'image, T : côté de l'image en cases"""
    k = 16/T; g = lambda a: [round(q,4) for q in a]; F_ = {'south': {'texture':'#v','uv':g([u*k,v*k,(u+1)*k,(v+1)*k])}, 'north': {'texture':'#v','uv':g([(u+1)*k,v*k,u*k,(v+1)*k])}}
    json.dump({'parent':'minecraft:block/block','render_type':'minecraft:cutout','textures':{'particle':f'behemothmoon:block/val/{tex}','v':f'behemothmoon:block/val/{tex}'},'elements':[{'from':[0,0,7],'to':[16,16,9],'faces':F_}]}, open(f'{O}/models/block/val_neuf/{n}.json','w'), separators=(',',':'))
E_ = {}
for i,n in enumerate(SUJETS):
    for p in range(10): panneau(f'vitrail_{n}_{p}','vitraux',i*2+p%2,4-p//2,6)
    for f,r in R.items():
        for p in range(10): E_[f'facing={f},part={p},sujet={n}'] = ref(f'vitrail_{n}_{p}',r)
etats('val_vitrail', E_)
for p in range(64): panneau(f'rose_{p}','rose',p%8,7-p//8,8)
etats('val_rose', {f'facing={f},part={p}': ref(f'rose_{p}',r) for f,r in R.items() for p in range(64)})
# cloche : pend sous une poutre, déborde de son bloc (3 de large)
def rond(y,Y,r,t): return [b(8-r,y,8-r*.5,8+r,Y,8+r*.5,t), b(8-r*.5,y,8-r,8+r*.5,Y,8+r,t), b(8-r*.82,y,8-r*.82,8+r*.82,Y,8+r*.82,t)]
modele('cloche', rond(-16,-12.5,16,'or')+rond(-12.5,-8,14.4,'bronze')+rond(-8,0,12.6,'bronze')+rond(0,1.6,13,'or')+rond(1.6,7,11.4,'bronze')+rond(7,10,8.6,'bronze')+rond(10,11.6,6,'or')+[b(6.5,11.6,6.5,9.5,16,9.5,'brun'), b(7,-19 if 0 else -16,7,9,-6,9,'ecorce')])
etats('val_cloche', {'':ref('cloche')})
'''un cierge de sélénite sert déjà : val_lampe_sel_haute'''
