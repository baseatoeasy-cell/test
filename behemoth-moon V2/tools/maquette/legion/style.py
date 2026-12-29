"""Boîte à outils des constructions de la Légion : pierre calcinée, bois goudronné, tuiles de scorie. x : est, z : sud, y=0 : le sol."""
import random
from plan import *
import toits, blocs, maquette, os, json
_N = os.path.join(os.path.dirname(os.path.realpath(__file__)), 'nouveaux')
if _N+'/assets' not in blocs.RACINES:                         # blocs proposés pour la Légion (legion/nouveaux.py)
    blocs.RACINES.append(_N+'/assets'); maquette.NOUVEAUX.update({k: v[0] for k, v in json.load(open(_N+'/textes.json'))['noms'].items()})
    maquette.COLL.update(legion_longue_vue=[(3,0,3,13,16,13)], legion_pente=[(0,0,0,16,16,4),(0,0,4,16,12,8),(0,0,8,16,8,12),(0,0,12,16,4,16)]); maquette.ORIENTE.update(legion_pente=True)
from toits import prisme
R4, PV, BO, TU = 'legion_rempart', 'legion_pave', 'legion_bordage', 'legion_tuile'
SOLS = LEGION
class Fort(Plan):
    def __init__(s, graine=1): super().__init__(); s.R = random.Random(graine); s.BAIES = []
    def pierre(s, x=0, y=9, z=0): return s.R.choices([R4, PV], [9, 1.3 if y < 3 else .5])[0]
    def log(s, x,y,z,X,Y,Z, a='y'): s.boite(x,y,z,X,Y,Z, 'charred_log', axis=a)
    def o(s, x,y,z,n,f='south',**k): s.p(x,y,z,'legion_'+n,facing=f,**k)
    def c(s, x,y,z,n,f='south',**k): s.p(x,y,z,'croissant_'+n,facing=f,**k)
    def haut2(s, x,y,z,n,f):
        for i in (0,1): s.p(x,y+i,z,n,facing=f,part=i)
    def fondation(s, x0,z0,x1,z1,prof=7): s.boite(x0,-prof,z0,x1,-1,z1,'scorched_rock'); s.boite(x0,0,z0,x1,0,z1,PV)
    def anneau(s, x0,z0,x1,z1,y0,y1,mat):
        for x in range(x0,x1+1):
            for z in range(z0,z1+1):
                if x in (x0,x1) or z in (z0,z1): s.boite(x,y0,z,x,y1,z,mat)
    def archere(s, x,y,z,f): s.o(x,y,z,'archere',f); s.BAIES.append((x,y,z))
    def contrefort(s, x,z,f,y0,y1):
        """pile qui s'appuie au mur ; f : vers le mur"""
        s.o(x,y0,z,'socle',OPP[f]); s.boite(x,y0+1,z,x,y1-1,z,s.pierre) if y1-1 > y0 else None; s.marche(x,y1,z,R4,f)
    def pnj(s, x,y,z,modele,yaw=0,geste='garde',t=0,**k): s.b[x,y,z] = (f'pnj:{modele}['+','.join(f'{a}={v}' for a,v in dict(geste=geste,t=t,yaw=yaw,**k).items())+']', s.g)
    def fini(s): s.relier(lambda e: not e.startswith('pnj:') and blocs.masque(blocs.etat(e)) == 63); return s.b
def fiche(qui, detail, avant, lore):
    p = lambda t: '<p>'+t+'</p>'
    return '<section><h2>Qui vit là</h2>'+p(qui)+p('Le détail à retenir : '+detail)+p('Il y a cinq minutes : '+avant)+'</section><section><h2>Lore</h2>'+p(lore)+'</section>'
