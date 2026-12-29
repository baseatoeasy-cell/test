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
# ---------------------------------------------------------------- recettes
def recette(n, motif, cle, nb=1): ecrit(f'{N}/data/behemothmoon/recipes/legion/{n}.json', {'type':'minecraft:crafting_shaped','category':'building','pattern':motif,'key':{k:{'item':v} for k,v in cle.items()},'result':{'item':'behemothmoon:legion_'+n,'count':nb}})
# lentille en cristal écarlate dans une longue-vue, tube de fer, pieds en bois calciné
recette('longue_vue', ['ICI',' S ','BBB'], dict(I='minecraft:iron_ingot', C='behemothmoon:scarlet_crystal', S='minecraft:spyglass', B='behemothmoon:charred_fence'))
# deux laizes écarlates, une laine blanche pour la rayure, un bâton pour la tendre
recette('pente', ['LW','LS'], dict(L='behemothmoon:legion_laize', W='minecraft:white_wool', S='minecraft:stick'), 4)
NOMS = dict(legion_longue_vue=('Longue-vue de guet','Watch Spyglass'), legion_pente=('Pan de tente de campagne','Campaign Tent Canvas'))
TEXTES = dict(legion_longue_vue=(['La grande longue-vue des Vigies, haute de deux blocs. Clic droit : regarder dedans.','Une Vigie postée à 3 blocs ou moins voit à 40 blocs au lieu de 18.'],["The Vigies' great spyglass, two blocks tall. Right-click to look through it.",'A Vigie posted within 3 blocks of it sees 40 blocks away instead of 18.']),
  legion_pente=(['La toile rayée des tentes de la Légion : le haut au dos, la pente devant.'],["The striped canvas of the Legion's tents: high at the back, sloping to the front."]))
ecrit(N+'/textes.json', dict(noms=NOMS, jei=TEXTES))
if __name__ == '__main__': print('blocs :', ', '.join(NOMS))
