"""Blocs proposés pour la Légion, avec les textures du mod. Écrit legion/nouveaux : modèles, états, recettes, noms et pages JEI (fr, en).
À brancher au moment de réunir le lot : une ligne dans ArchitectureLegion par bloc (longue_vue : DoubleHauteur, pente : Oriente), les textes dans les trois langues.
Longue-vue : clic droit = regarder dedans (zoom de la longue-vue du jeu) ; une Vigie postée à 3 blocs ou moins d'une longue-vue voit à 40 blocs au lieu de 18."""
import json, os
ICI = os.path.dirname(os.path.realpath(__file__)); N = ICI+'/nouveaux'; O = N+'/assets/behemothmoon'
for d in (O+'/blockstates', O+'/models/block/legion_neuf', N+'/data/behemothmoon/recipes/legion'): os.makedirs(d, exist_ok=True)
def ecrit(f, o): json.dump(o, open(f, 'w'), ensure_ascii=False, indent=1)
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
def tube(r, z, Z, t, cy=14.5): k = r*.68; return [b(8-r,cy-k,z,8+r,cy+k,Z,t), b(8-k,cy-r,z,8+k,cy+r,Z,t)]
modele('longue_vue_1', [b(5,2,5,11,4.4,11,'fer'), b(5.6,4.4,5.6,10.4,6,10.4,'bronze'), b(2.2,6,6.2,13.8,8,9.8,'bronze'), b(2.2,8,6.6,3.8,17,9.4,'bronze'), b(12.2,8,6.6,13.8,17,9.4,'bronze'), b(1.5,13.4,7,2.2,15.6,9,'or'), b(13.8,13.4,7,14.5,15.6,9,'or'), b(7,0,7,9,2,9,'fer')]
  + tube(2.5,-5,-4,'or') + tube(1.8,-4,-1,'noir') + tube(2.6,-1,8,'cuir') + tube(3.2,1,2,'or') + tube(3.3,7,8.4,'or') + tube(3.1,8.4,17.4,'cuir') + tube(4,16.6,18,'or') + tube(3.8,18,26.4,'fer') + tube(4.2,21,22,'bronze') + tube(5,26.4,29.6,'bronze') + tube(3.9,29.4,29.9,'rubis') + tube(5.3,29,30,'or')[:0]
  + [b(7.3,18,19,8.7,19.8,25,'sang'), b(7.3,19.8,23.4,8.7,21,25,'or')])
ecrit(O+'/blockstates/legion_longue_vue.json', {'variants':{f'facing={f},part={p}':ref('longue_vue'+('_1' if p else ''),r) for f,r in R.items() for p in (0,1)}})
# ---------------------------------------------------------------- pan de tente rayé : haut au dos, descend vers « facing »
el = []
for i in range(8):
    for x,t in ((0,'rouge'),(8,'blanc')): el.append(b(x,max(0,10.8-2*i),2*i,x+8,16-2*i,2*i+2,t))
el += [b(0,12.6,0,16,13.8,1.4,'bois')]
modele('pente', el); ecrit(O+'/blockstates/legion_pente.json', {'variants':{f'facing={f}':ref('pente',r) for f,r in R.items()}})
# ---------------------------------------------------------------- cible d'entraînement : bottes de paille cerclées, sur pieds
def disque(r, z, Z, tt, cx=8, cy=9): k = r*.7; q = r*.4; return [b(cx-r,cy-q,z,cx+r,cy+q,Z,tt), b(cx-k,cy-k,z,cx+k,cy+k,Z,tt), b(cx-q,cy-r,z,cx+q,cy+r,Z,tt)]
modele('cible', [b(1.5,0,3,3.5,9,5,'bois'), b(12.5,0,3,14.5,9,5,'bois'), b(1.5,0,3,3.5,1.6,12,'bois'), b(12.5,0,3,14.5,1.6,12,'bois'), b(1,8,3.2,15,10,4.8,'bois')]
  + disque(7,5,8.6,'lin') + disque(7,6.4,7.2,'bronze') + disque(5.6,8.6,9,'rouge') + disque(4,9,9.3,'blanc') + disque(2.4,9.3,9.6,'rouge') + disque(1,9.6,9.9,'or')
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
NOMS = dict(legion_cible=('Cible d’entraînement','Training Target'), legion_mannequin=('Mannequin d’entraînement','Training Dummy'), legion_longue_vue=('Longue-vue de guet','Watch Spyglass'), legion_pente=('Pan de tente de campagne','Campaign Tent Canvas'))
TEXTES = dict(legion_cible=(['La cible des recrues de la Légion. Une flèche qui la touche donne un signal de redstone, plus fort au centre, comme le bloc cible du jeu.'],["The Legion recruits' target. An arrow that hits it gives a redstone signal, stronger at the centre, like the game's target block."]),
  legion_mannequin=(['Un mannequin de paille, haut de deux blocs. Clic droit : l’habiller en soldat du Val, ou lui retirer sa tenue.'],['A straw dummy, two blocks tall. Right-click to dress it as a Val soldier, or to undress it.']),
  legion_longue_vue=(['La grande longue-vue des Vigies, haute de deux blocs. Clic droit : regarder dedans.','Une Vigie postée à 3 blocs ou moins voit à 40 blocs au lieu de 18.'],["The Vigies' great spyglass, two blocks tall. Right-click to look through it.",'A Vigie posted within 3 blocks of it sees 40 blocks away instead of 18.']),
  legion_pente=(['La toile rayée des tentes de la Légion : le haut au dos, la pente devant.'],["The striped canvas of the Legion's tents: high at the back, sloping to the front."]))
ecrit(N+'/textes.json', dict(noms=NOMS, jei=TEXTES))
if __name__ == '__main__': print('blocs :', ', '.join(NOMS))
