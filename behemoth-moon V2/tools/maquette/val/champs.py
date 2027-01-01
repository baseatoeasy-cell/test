"""Champs et verger : petites pièces du bord du village (aussi pour les structures dispersées)."""
from val.style import *
def champ(graine, L, P, plante, titre, bord=True):
    """L de large, P de profond ; une rigole d'eau au milieu ; clos, avec un portillon au sud"""
    s = Maison(graine); s.g = JARDIN; m = L//2
    s.cloture(0,0,L,P,sauf=[(m,P)]); s.portillon(m,P,'south',False)
    s.semis(1,1,L-1,P-1,plante)
    for z in range(1,P): s.p(m,0,z,'selenian_path'); s.b.pop((m,1,z),None)
    for z in range(2,P-1):
        for x in (m-3,m+3):
            if 1 < x < L-1: s.p(x,0,z,'eau'); s.p(x,-1,z,'selenian_soil'); s.b.pop((x,1,z),None)
    for x,z in ((0,0),(L,P)): s.p(x,2,z,'val_lampe_miel')
    return s
def module_champ(s, L, P, titre):
    m = L//2; return dict(s=s, BAT=s.fini(), PARCELLE=(-1,-1,L+1,P+1), DEPART=(m,1,P+3), CENTRE=(m,P//2), RECUL=24, METIER=None, DEDANS=[], OUVERT=[], BAIES=[], PIECES={'allée': (m,1,P//2)}, BUTS={}, ENCLOS={'champ': (m,1,P//2)}, rue=None, TITRE=titre, SOUS='Bord du village', FICHE='')
