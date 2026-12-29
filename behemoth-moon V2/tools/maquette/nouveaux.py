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
