"""python3 legion/controle.py legion/<bâtiment>… : les appuis et raccords des blocs de la Légion et du Croissant, que le robot commun ne regarde pas."""
import sys, os
sys.path[:0] = [os.path.dirname(os.path.dirname(os.path.realpath(__file__)))]
import construire, blocs, maquette
from formes import *
D6 = dict(north=(0,0,-1), south=(0,0,1), west=(-1,0,0), east=(1,0,0), up=(0,1,0), down=(0,-1,0))
OPP = dict(north='south', south='north', west='east', east='west'); AXE = dict(north='x', south='x', west='z', east='z')
MUR = ('legion_tusker','legion_anneaux','legion_banniere_','legion_console','croissant_tenture_','legion_treuil','legion_proue')
PLAFOND = ('legion_lanterne_haute','legion_chaine','croissant_lanterne_s','croissant_meduse_s'); LIBRE = ('pnj:','eau','air','ember_','scarlet_spike')
SOL = ('legion_lanterne','legion_tabouret','legion_paillasse','legion_baril','legion_caisse','legion_gamelle','legion_brasero','legion_arsenal','legion_siege','legion_carte','legion_tapis','legion_merlon','legion_fleche','legion_bastingage','legion_fanal','legion_gong','legion_baliste','legion_codex','legion_registre','legion_rayonnage','legion_bassin','legion_longue_vue','legion_mannequin','legion_cible','charred_chest','legion_wagonnet','legion_rail','legion_autel','legion_sentinelle')
def controle(n):
    M = construire.module(n); B = {q: v[0] for q, v in M.BAT.items()}; ko = []
    nom = lambda e: blocs.lire(e)[0]; prop = lambda e: blocs.lire(e)[1]
    plein = lambda q: q in B and not nom(B[q]).startswith(LIBRE) and B[q] != 'air'
    for (x,y,z), e in B.items():
        k, p = nom(e), prop(e); f = p.get('facing')
        if k.startswith(LIBRE): continue
        v = lambda d: (x+D6[d][0], y+D6[d][1], z+D6[d][2])
        if k.startswith(MUR) and f in OPP:
            q = v(OPP[f]); m = maquette.collision(B[q]) if plein(q) else []
            if not any(c[3]-c[0] >= 15 and c[5]-c[2] >= 4 or c[5]-c[2] >= 15 and c[3]-c[0] >= 4 for c in m): ko.append(('accroché à rien', (x,y,z), k, 'derrière : '+B.get(q,'vide')[:40]))
        elif k.startswith(PLAFOND) and not plein(v('up')): ko.append(('pendu à rien', (x,y,z), k))
        elif k.startswith(SOL) and k != 'legion_lanterne_haute' and p.get('part','0') == '0' and y > 1 and not plein(v('down')) and nom(B.get(v('up'),'')) != 'legion_chaine': ko.append(('posé sur rien', (x,y,z), k))
        if k == 'legion_pente' and f in OPP and y > 1:              # le bas de la toile touche le sol, ou continue un cran plus bas vers dehors
            a = v(f); bas_ = (a[0],y-1,a[2])
            if not plein(v('down')) and not nom(B.get(bas_,'')).startswith('legion_pente'): ko.append(('toile qui ne touche pas le sol', (x,y,z), k))
        if k == 'legion_pilier':                                    # un fût plus étroit que le bloc : il lui faut une base et une tête, pas un bloc plein
            for d,ok in (('down',('legion_socle','legion_pilier','legion_chapiteau')),('up',('legion_chapiteau','legion_pilier','legion_socle'))):
                if not nom(B.get(v(d),'')).startswith(ok): ko.append(('pilier sans '+('socle' if d == 'down' else 'chapiteau'), (x,y,z), B.get(v(d),'vide')[:30]))
        if k == 'legion_bastingage':
            for d in D6:
                q = v(d)
                if d not in ('up','down') and q in B and nom(B[q]) == k and AXE[prop(B[q])['facing']] != AXE[f] and (x,y,z) < q: ko.append(('angle ouvert entre deux garde-corps', (x,y,z), q))
    return ko
if __name__ == '__main__':
    for n in sys.argv[1:]:
        K = controle(n); print(f'{n:22} {len(K)} défaut(s) d\'appui')
        for k in K[:14]: print('   -', *k)
