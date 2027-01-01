"""Étal des mousses : posé sur les places par l'assembleur, là où aucune rue n'arrive. Le client est au sud."""
from val.places import *
rue = None
s = Maison(702); s.g = JARDIN; etal(s, 0,0,'south',('val_boiserie', 'val_pierre'),['bloc_mousse_douce', 'val_vase', 'bloc_mousse_douce']); s.pnj(0,1,-2,'val_habitant_turquoise',0)
TITRE, SOUS, METIER, FICHE = 'Étal des mousses', 'Sur la place', None, ''
BAT = s.fini(); PARCELLE = (-4,-4,4,3); DEPART = (0,1,4); CENTRE = (0,0); RECUL = 16; DEDANS = OUVERT = BAIES = []; PIECES = {'devant l’étal': (0,1,1)}; BUTS = {}
