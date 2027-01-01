"""Étal des lampes : posé sur les places par l'assembleur, là où aucune rue n'arrive. Le client est au sud."""
from val.places import *
rue = None
s = Maison(703); s.g = JARDIN; etal(s, 0,0,'south',('val_ecaille', 'val_brique'),['val_lampe_miel', 'firefly_jar[hanging=false]', 'val_lampe_sel']); s.pnj(0,1,-2,'val_habitant_ivoire',0)
TITRE, SOUS, METIER, FICHE = 'Étal des lampes', 'Sur la place', None, ''
BAT = s.fini(); PARCELLE = (-4,-4,4,3); DEPART = (0,1,4); CENTRE = (0,0); RECUL = 16; DEDANS = OUVERT = BAIES = []; PIECES = {'devant l’étal': (0,1,1)}; BUTS = {}
