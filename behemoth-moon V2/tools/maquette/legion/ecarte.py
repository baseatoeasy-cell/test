"""python3 legion/ecarte.py [--ecrit] : cherche dans TOUS les modèles de blocs du mod les faces du même côté à moins de 0,2 pixel (elles scintillent de loin), et avance la plus petite juste ce qu'il faut. Les uv et le reste ne changent pas.
Précision de la profondeur en jeu à 90 blocs : environ 0,15 pixel, d'où 0,2."""
import sys, os, json, glob
ICI = os.path.dirname(os.path.realpath(__file__)); sys.path[:0] = [os.path.dirname(ICI)]
import legion.textures as T
T.SEUIL = .2; PAS = .21
RACINE = os.path.join(ICI,'../../../src/main/resources/assets/behemothmoon/models/block')
import re
def paires(n): return [(m[1],int(m[2]),int(m[3]),float(m[4])) for l in T.controle_modele(n) for m in [re.match(r'faces (\w+) confondues, éléments (\d+) et (\d+), écart ([\d.]+)',l)] if m]
def aire(e,d): a = T.AX[d][0]; r = [e['to'][k]-e['from'][k] for k in range(3) if k != a]; return r[0]*r[1]
FORMES = [dict(separators=(',',': ')),dict(separators=(',',':')),dict(),dict(indent=1),dict(indent=2),dict(indent=4)]
def forme(J, brut):
    """la mise en page du fichier d'origine, pour que seules les valeurs changent"""
    return next((k for k in FORMES if json.dumps(J,ensure_ascii=False,**k) == brut.rstrip('\n')),FORMES[0])
if __name__ == '__main__':
    ecrit = '--ecrit' in sys.argv; tot = mal = reste = 0
    SEULS = [a for a in sys.argv[1:] if not a.startswith('--')]                # des noms de modèles : rien que ceux-là
    for f in (sorted(glob.glob(RACINE+'/**/*.json',recursive=True)) if not SEULS else [RACINE+'/'+a+'.json' for a in SEULS]):
        n = 'behemothmoon:block/'+os.path.relpath(f,RACINE)[:-5]; J = json.load(open(f)); tot += 1
        if 'elements' not in J: continue
        P = paires(n)
        if not P: continue
        mal += 1; brut = open(f).read(); FO = forme(J,brut); E = J['elements']; av = json.loads(json.dumps(E)); n0 = len(P)
        for tour in range(25):
            for d,i,j,g in P:
                A,B = E[i],E[j]                                  # même direction nommée pour B ; on n'avance que l'élément dont la face est la plus petite
                q = B if aire(B,d) <= aire(A,d) or A.get('rotation') != B.get('rotation') else A; o = A if q is B else B
                a,s = T.AX[d]; k = 'to' if s else 'from'; sg = 1 if s else -1
                if A.get('rotation') == B.get('rotation'): v = o[k][a]+sg*PAS
                else: v = q[k][a]+sg*.11
                if a == 1 and not s and v < 0 and min(o[k][a],q[k][a]) >= 0: v = o[k][a]-sg*PAS                # le dessous ne s'enfonce pas dans le sol
                if not -16 <= v <= 32: q, v = o, q[k][a]-sg*PAS                                  # le jeu refuse un modèle qui sort de -16..32 : c'est l'autre qui recule
                q[k][a] = round(v,3)
            open(f,'w').write(json.dumps(J,ensure_ascii=False,**FO)+('\n' if brut.endswith('\n') else '')); P = paires(n)
            if not P: break
        reste += bool(P); mx = max(abs(x-y) for a,b in zip(av,E) for k in ('from','to') for x,y in zip(a[k],b[k])); print(n.split('block/')[1],n0,'->',len(P),f'bouge de {mx:.2f} px au plus',P[:2] if P else '')
        if not ecrit: open(f,'w').write(brut)
    print(tot,'modèles,',mal,'à revoir,',reste,'pas réglés')
