"""Réglages du Croissant pour les outils communs : ses blocs nouveaux, sa mer, son ciel."""
import os, types, blocs, maquette, plan
ICI = os.path.dirname(os.path.realpath(__file__))
if ICI+'/assets' not in blocs.RACINES: blocs.RACINES.append(ICI+'/assets')
maquette.NOUVEAUX.update(croissant_matelas='Matelas du Croissant', croissant_roue='Roue de calèche', croissant_ridelle='Ridelle de calèche', croissant_bache_flanc='Flanc de bâche', croissant_bache_courbe='Bâche bombée', croissant_bache_dessus='Dessus de bâche', croissant_brancard='Brancard de calèche', croissant_geode_fendue='Géode fendue')
maquette.COLL.update(croissant_matelas=[(0,0,0,16,8,16)])
# boîtes face au sud (tournées par l'outil) : pièces de calèche
maquette.COLL.update(croissant_roue=[(0,0,0,16,16,6)], croissant_ridelle=[(0,0,0,16,12,3)], croissant_bache_flanc=[(0,0,0,16,16,2)], croissant_bache_courbe=[(0,12,0,16,16,16),(0,0,14,16,12,16)], croissant_bache_dessus=[(0,14,0,16,16,16)], croissant_brancard=[(6,8,0,10,13,16)])
maquette.ORIENTE.update({k: True for k in ('croissant_roue','croissant_ridelle','croissant_bache_flanc','croissant_bache_courbe','croissant_brancard')})
MER = [dict(nom='Au large', naturel=lambda p: lambda x, z: -5, eau=0, lit=lambda x, z: -5)]
class Metiers(str):
    """plusieurs métiers sous le même toit"""
    def __new__(c, *n): s = str.__new__(c, n[0]); s.n = n; return s
    def __eq__(s, o): return o in s.n
    def __ne__(s, o): return o not in s.n
    __hash__ = str.__hash__
def module(g, titre, sous, fiche, plan_, gens, depart, pieces, buts, ouvert=(), metier=None, y0=0, sites=None, lieu=None, **k):
    """lieu : table de butin des coffres, loot_tables/chests/croissant/<lieu>.json"""
    b = {(x,y-y0,z): (v[0], v[1] or 3) for (x,y,z), v in {**plan_, **gens}.items()}; c = [q for q, v in b.items() if not v[0].startswith('pnj')]; X = [q[0] for q in c]; Z = [q[2] for q in c]
    g.update(dict(TITRE=titre, SOUS=sous, FICHE=fiche, METIER=metier, BAT=b, PARCELLE=(min(X),min(Z),max(X),max(Z)), SOLS=plan.CROISSANT, SITES=sites or MER, DEDANS=[], BAIES=[], s=types.SimpleNamespace(surface={}, perce=set(), butin={q: 'behemothmoon:chests/croissant/'+lieu for q, v in b.items() if v[0].startswith('crescent_chest')} if lieu else {}), DEPART=depart, PIECES=pieces, BUTS=buts, OUVERT=list(ouvert),
        VUES=[('Avant',.55,.32,1.5),('Côté',1.5,.25,1.5),('Arrière',-2.5,.35,1.5),('Autre côté',-1,.3,1.5),('Dessus',0,1.5,1.9)]), **k)

# l'eau qui tombe : cube plein, sans l'espace de deux pixels en haut (dans le jeu : une source en haut, l'eau coule toute seule)
if not hasattr(blocs, '_sans_chute'):
    blocs._sans_chute = blocs.etat
    def _etat(e):
        if e == 'light': return tuple(dict(f, v=[((8,8,8), *r) for q, *r in f['v']]) for f in blocs._sans_chute('crescent_crystal')[:1])                    # le bloc de lumière invisible du jeu, déjà utilisé dans la salle de Thalven
        if e != 'eau_chute': return blocs._sans_chute(e)
        return tuple(dict(f, v=[((p[0], 16 if p[1] == 14 else p[1], p[2]), *r) for p, *r in f['v']]) for f in blocs._sans_chute('eau'))
    blocs.etat = _etat
maquette.NOUVEAUX['eau_chute'] = 'Cascade'

maquette.COLL['croissant_geode_fendue'] = [(0,0,0,16,8,16)]
maquette.LUM['croissant_geode_fendue'] = 10
maquette.LUM['light'] = 14; maquette.NOUVEAUX['light'] = 'Lumière invisible'; maquette.COLL['light'] = []
# les défenses magiques (voir magie.py), le mage et l'explorateur (voir persos.py)
maquette.NOUVEAUX.update(croissant_pierre_garde='Pierre de garde', croissant_carillon='Carillon de veille', croissant_cercle='Cercle de repli')
maquette.COLL.update(croissant_pierre_garde=[(2,0,2,14,16,14)], croissant_carillon=[(1,0,5,15,16,11)], croissant_cercle=[]); maquette.ORIENTE.update(croissant_carillon=True)
maquette.LUM.update(croissant_pierre_garde=12, croissant_cercle=7)
from croissant import persos; persos.installer()
