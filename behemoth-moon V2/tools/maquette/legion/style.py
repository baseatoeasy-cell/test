"""Boîte à outils des constructions de la Légion : pierre calcinée, bois goudronné, tuiles de scorie. x : est, z : sud, y=0 : le sol."""
import random, re
from plan import *
import toits, blocs, maquette, os, json, math
import legion.betes
_N = os.path.join(os.path.dirname(os.path.realpath(__file__)), 'nouveaux')
if _N+'/assets' not in blocs.RACINES:                         # blocs proposés pour la Légion (legion/nouveaux.py)
    blocs.RACINES.append(_N+'/assets'); maquette.NOUVEAUX.update({k: v[0] for k, v in json.load(open(_N+'/textes.json'))['noms'].items()})
    maquette.COLL.update(legion_rail=[], legion_levee=[(0,0,0,16,16,16)], legion_fil=[], legion_wagonnet=[(1,0,0,15,15,16)], legion_poudre=[(2,0,2,14,14,14)], legion_longue_vue=[(3,0,3,13,16,13)], legion_cible=[(1,0,3,15,16,9)], legion_mannequin=[(4,0,5,12,16,11)], legion_pente=[(0,0,0,16,16,4),(0,0,4,16,12,8),(0,0,8,16,8,12),(0,0,12,16,4,16)]); maquette.ORIENTE.update(legion_wagonnet=True, legion_pente=True, legion_cible=True, legion_mannequin=True)
maquette.LUM.update(legion_levee=12, scarlet_magma=12, ember_vein=8)
from toits import prisme
R4, PV, BO, TU = 'legion_rempart', 'legion_pave', 'legion_bordage', 'legion_tuile'
SOLS = LEGION
class Fort(Plan):
    def __init__(s, graine=1): super().__init__(); s.R = random.Random(graine); s.BAIES = []; s.butin = {}; s.perce = set()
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
    def volee(s, l, f, plein=True, m=BO):
        """marches l = [(x,y,z)…] montant vers f, avec trois blocs libres au-dessus"""
        for k,(x,y,z) in enumerate(l):
            s.vide(x,y+1,z,x,y+3,z); s.marche(x,y,z,m,f)
            if plein and k: s.marche(x,y-1,z,m,OPP[f],True)
    def pilastre(s, x,z,f,h=5): s.o(x,1,z,'socle',f); s.boite(x,2,z,x,h-1,z,s.pierre); s.o(x,h,z,'chapiteau',f)
    def creneau(s, x,y,z,f,k):
        if k%2 == 0: s.p(x,y,z,R4); s.o(x,y+1,z,'merlon',f)
        else: s.p(x,y,z,R4+'_dalle',type='bottom')
    def tente(s, x0,z0,n=5,*,y=1,garnie=0):
        """six de large, n de long, faîte nord-sud, ouverte au sud"""
        for z in range(z0,z0+n):
            for k in range(3): s.o(x0+k,y+k,z,'pente','west',pignon=z == z0); s.o(x0+5-k,y+k,z,'pente','east',pignon=z == z0)
        for k,h in ((1,1),(2,2),(3,2),(4,1)):
            for j in range(h): s.o(x0+k,y+j,z0,'laize')
        if garnie:
            for z in (z0+1,z0+3): s.o(x0+(1 if garnie == 1 else 4),y,z,'paillasse','south')
            s.o(x0+(4 if garnie == 1 else 1),y,z0+1,['caisse','baril'][z0%2],'south'); s.o(x0+(4 if garnie == 1 else 1),y,z0+2,'gamelle')
    def pavillon(s, x0,z0,x1,z1,y,M,fleche=True):
        """toit à quatre pans raides, rive en bois, arêtiers sombres"""
        C = toits.poser(s,[prisme(x0,z0,x1,z1,y,M,forme='croupe',mat=TU,rive=None,faite=False)]); g = s.g; s.g = TOIT; n = min(x1-x0,z1-z0)//2
        for (x,z),(h,f,fa,*_) in C.items():
            i = min(x-x0,x1-x,z-z0,z1-z); e = s.b[x,h,z][0]
            if i >= 2: s.boite(x,y+sum(M[:min(i,n)-1]),z,x,h-1,z,TU)
            if i == 0: s.p(x,h,z,e.replace(TU,BO))
            elif not fa and min(x-x0,x1-x) == min(z-z0,z1-z):
                for j in range(h-3,h+1):
                    q = s.b.get((x,j,z))
                    if q and q[1] == TOIT and TU in q[0]: s.p(x,j,z,q[0].replace(TU,R4))
        if fleche: x, z, h = (x0+x1)//2, (z0+z1)//2, y+sum(M[:n-1]); s.p(x,h+1,z,R4); s.p(x,h+2,z,'legion_plaque'); s.o(x,h+3,z,'fleche')
        s.g = g
    def coffre(s, x,y,z,f,table): s.p(x,y,z,'charred_chest',facing=f); s.butin[x,y,z] = 'behemothmoon:chests/legion/'+table
    def tonneau(s, x,y,z,table): s.o(x,y,z,'baril'); s.butin[x,y,z] = 'behemothmoon:chests/legion/'+table      # baril à butin
    def barils(s, table, n):
        """met un butin dans n barils du décor (en tout), répartis dans le bâtiment"""
        deja = [q for q in s.butin if s.b.get(q,('',))[0].startswith('legion_baril')]; L = sorted(q for q,v in s.b.items() if v[0].startswith('legion_baril') and q not in s.butin and not s.b.get((q[0],q[1]+1,q[2]),('air',))[0].startswith(('legion_baril','legion_caisse')))
        n -= len(deja)
        for i in range(min(n,len(L))): s.butin[L[int((i+.5)*len(L)/n)] if n <= len(L) else L[i]] = 'behemothmoon:chests/legion/'+table
    def rampe(s, l, f):
        """garde-corps ; aux angles et aux bouts libres, un poteau de bois : deux garde-corps en équerre laissent un jour"""
        for x,y,z in l: s.o(x,y,z,'bastingage',f,raccord=0)
    def poteau(s, x,y,z,lampe=True):
        s.log(x,y,z,x,y,z)
        if lampe: s.o(x,y+1,z,'lanterne')
    def portillon(s, x,y,z,f='south'): s.p(x,y,z,'charred_fence_gate',facing=f,in_wall=False,open=False,powered=False)
    # ---- sous terre
    def vide(s, x0,y0,z0,x1,y1,z1):
        """sous le sol, vider une case veut dire y mettre de l'air, sinon la roche du terrain revient"""
        super().vide(x0,y0,z0,x1,y1,z1)
        if y0 <= 0: s.boite(x0,y0,z0,x1,min(y1,0),z1,'air')
    def roche(s, *a): return s.R.choices(['scorched_rock','deep_sanguinite_ore','ember_vein','scarlet_ash'],[93,1.2,1.8,4])[0]
    def creuser(s, x0,y0,z0,x1,y1,z1, sol=None, rude=0.):
        """salle taillée : air dedans, coque de roche autour ; rude : part de la paroi laissée en bosses"""
        for x in range(x0-1,x1+2):
            for y in range(y0-1,y1+2):
                for z in range(z0-1,z1+2):
                    q = (x,y,z)
                    if x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1:
                        bord = (x in (x0,x1)) + (z in (z0,z1)) + (y == y1)
                        if rude and bord and y > y0+2 and s.R.random() < rude*bord and s.b.get(q,('',))[0] != 'air': s.p(*q,s.roche())
                        else: s.p(*q,'air')
                    elif s.b.get(q,('',))[0] != 'air': s.p(*q,(sol or s.roche)(*q) if y == y0-1 else s.roche())
    def etai(s, a,b,y,h,axe='x',at=0,lampe=False):
        """cadre de mine : poteaux en a et b, poutre au-dessus, liens ; at : l'autre coordonnée"""
        P = (lambda k: (k,at)) if axe == 'x' else (lambda k: (at,k))
        for k,f in ((a,'east' if axe == 'x' else 'south'),(b,'west' if axe == 'x' else 'north')): s.log(P(k)[0],y,P(k)[1],P(k)[0],y+h-2,P(k)[1])
        s.log(*(P(a)[0],y+h-1,P(a)[1]),*(P(b)[0],y+h-1,P(b)[1]),axe)
        if b-a > 3:
            s.marche(P(a+1)[0],y+h-2,P(a+1)[1],BO,'west' if axe == 'x' else 'north',True); s.marche(P(b-1)[0],y+h-2,P(b-1)[1],BO,'east' if axe == 'x' else 'south',True)
        if lampe: q = P((a+b)//2 + (1 if lampe == 2 else 0)); s.o(q[0],y+h-2,q[1],'lanterne_haute')
    def rail(s, x,y,z,shape='north_south'): s.p(x,y,z,'legion_rail',shape=shape)
    def wagon(s, x,y,z,f='south',charge='vide'): s.p(x,y,z,'legion_wagonnet',facing=f,charge=charge)
    def tas(s, x,y,z,r,mats=('scorched_rock',),h=None):
        """tas de déblais"""
        h = h or r
        for a in range(-r,r+1):
            for b in range(-r,r+1):
                k = round(h*(1-math.hypot(a,b)/(r+.6))+s.R.random()*.7-.2)
                for j in range(k):
                    if (x+a,y+j,z+b) not in s.b or s.b[x+a,y+j,z+b][0] == 'air': s.p(x+a,y+j,z+b,s.R.choice(mats))
    MINERAI = 4                                                 # on garde un minerai sur quatre : c'est au joueur de miner (30/12)
    def sobre(s):
        """pas de richesse toute prête dans les murs (Alexandre, 30/12) : ni bloc de sanguinite, ni bloc brut, ni cristal ; les filons sont rares"""
        i = 0
        for q in sorted(s.b):
            e,g = s.b[q]; n = e.split('[')[0]
            if n == 'sanguinite_block': s.b[q] = ('legion_email',g)
            elif n in ('raw_sanguinite_block','scarlet_crystal_block'): s.b[q] = ('scorched_rock' if sum(q)%3 else 'scarlet_ash',g)
            elif n == 'raw_lunar_silver_block': s.b[q] = ('lunar_stone',g)
            elif n == 'scarlet_crystal': s.b[q] = ('scarlet_spike[thickness=tip,vertical_direction=up,waterlogged=false]',g)
            elif n == 'enclume_sanguinite': s.b[q] = (re.sub('usure=.','usure=2',e),g)
            elif n in ('deep_sanguinite_ore','sanguinite_ore','lunar_silver_ore','selenite_ore'):
                i += 1
                if not s.MINERAI or i%s.MINERAI: s.b[q] = ('lunar_stone' if n[0] in 'ls' and n != 'sanguinite_ore' else 'scorched_rock',g)
    def nouer(s):
        """les fils touchent ce qu'ils portent : un brin descend (bas) ou monte (haut) jusqu'à la soie ou au fil d'à côté"""
        for q in [q for q,v in s.b.items() if v[0] in ('legion_fil[forme=x]','legion_fil[forme=z]')]:      # un fil qui s'arrête dans le vide va jusqu'au mur
            e,g = s.b[q]; a = 0 if 'forme=x' in e else 2
            for d in (1,-1):
                L = []; c = list(q); c[a] += d
                while len(L) < 14 and s.b.get(tuple(c),('air',))[0] == 'air': L.append(tuple(c)); c[a] += d
                if L and len(L) < 14 and not s.b[tuple(c)][0].startswith('pnj'):
                    for i in L: s.b[i] = (e,g)
        F = {q for q,v in s.b.items() if v[0].startswith('legion_fil')}
        fo = lambda q: s.b[q][0].split('forme=')[1].rstrip(']').split(',')[0] if q in F else None
        P = {q: fo(q) for q in F}
        for q in F:
            f = P[q]; g = s.b[q][1]; o = {}
            for k,d in (('bas',-1),('haut',1)):
                v = (q[0],q[1]+d,q[2]); n = s.b.get(v,('',))[0].split('[')[0]; o[k] = f != 'y' and (P.get(v) == 'y' or n == 'legion_soie')
            s.b[q] = (f"legion_fil[bas={str(o['bas']).lower()},forme={f},haut={str(o['haut']).lower()}]",g)
    def fini(s): s.sobre(); s.nouer(); s.relier(lambda e: not e.startswith(('pnj:','air')) and blocs.masque(blocs.etat(e)) == 63); return s.b
def fiche(qui, detail, avant, lore):
    p = lambda t: '<p>'+t+'</p>'
    return '<section><h2>Qui vit là</h2>'+p(qui)+p('Le détail à retenir : '+detail)+p('Il y a cinq minutes : '+avant)+'</section><section><h2>Lore</h2>'+p(lore)+'</section>'
