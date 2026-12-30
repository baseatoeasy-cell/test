"""Le navire de guerre, seul, à l'ancre."""
from legion.style import *
from legion.pieces import leve_ici
from legion.navire import navire
TITRE, SOUS, METIER = 'Navire de guerre', 'Légion écarlate', None
FICHE = fiche("Un Briseur capitaine et huit marins. On le croise à quai dans un port, ou à l’ancre au large des Terres écarlates.",
  "la carte de la cabine. La côte y est dessinée avec soin ; plus loin, il n’y a plus qu’un trait rouge que chaque capitaine a prolongé d’un doigt.",
  "le capitaine vient de rallonger le trait, et il a refermé la porte.",
  "Les navires sur la mer rouge sont déjà dans les Chroniques ; en voici un, avec ses ponts, sa cabine et ses balistes.")
s = Fort(12); I = navire(s,0,16)
s.pnj(-1,3,2,'legionnaire_de_ligne',40,'marche',.3); s.pnj(2,3,-3,'legionnaire_de_ligne',-120,'garde'); s.pnj(1,7,12,'briseur_ecarlate',160,'garde'); s.pnj(0,5,-13,'legionnaire_de_ligne',180,'garde')
# les brasiers de levée (30/12) : la place libre la plus proche
leve_ici(s,0,3,1,'ligne')
s.barils('navire',5); BAT = s.fini(); PARCELLE = (-6,-25,6,18); DEPART = (0,3,3)
DEDANS = [(-4,2,8,4,6,16),(-4,-3,-16,4,1,15)]; OUVERT = []; TERRASSES = [(-5,2,-20,5,8,16)]
PIECES = {'pont': I['pont'], 'cabine': I['cabine'], 'dunette': I['dunette'], 'entrepont': I['entrepont'], 'gaillard': I['gaillard']}; BUTS = {}
BAIES = s.BAIES
SITES = [dict(nom='Au large', naturel=lambda p: lambda x,z: -10+.8*math.sin(x*.2)*math.cos(z*.15), eau=-2, lit=lambda x,z: round(-10+.8*math.sin(x*.2)*math.cos(z*.15)))]
VUES = [('Entrée',.6,.3,1.3),('Façade',0,.2,1.2),('Est',1.45,.2,1.3),('Avant',2.7,.3,1.3),('Ouest',-1.2,.3,1.3),('Dessus',0,1.4,1.5)]
