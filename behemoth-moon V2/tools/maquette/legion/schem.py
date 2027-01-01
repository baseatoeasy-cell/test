"""python3 legion/schem.py legion/chateau … -o dossier : écrit un .schem (Sponge 2, Minecraft 1.20.1) par bâtiment, coffres et butins compris.
Le sol est rempli de roche sous y=0 là où le bâtiment ne dit rien, pour se poser partout ; les habitants ne sont pas dedans (pierres de ronde)."""
import sys, os, gzip, struct
sys.path[:0] = [os.path.dirname(os.path.dirname(os.path.realpath(__file__)))]
import construire
def nom(n): b = n.encode(); return struct.pack('>H',len(b))+b
def tag(v):
    if isinstance(v,bool): return 1, struct.pack('>b',v)
    if isinstance(v,Court): return 2, struct.pack('>h',v)
    if isinstance(v,int): return 3, struct.pack('>i',v)
    if isinstance(v,str): return 8, nom(v)
    if isinstance(v,bytes): return 7, struct.pack('>i',len(v))+v
    if isinstance(v,Entiers): return 11, struct.pack('>i',len(v))+b''.join(struct.pack('>i',i) for i in v)
    if isinstance(v,list): t = [tag(i) for i in v]; return 9, struct.pack('>bi',t[0][0] if t else 10,len(t))+b''.join(i[1] for i in t)
    if isinstance(v,dict): return 10, b''.join(bytes([tag(i)[0]])+nom(k)+tag(i)[1] for k,i in v.items())+b'\0'
class Court(int): pass
class Entiers(list): pass
def exporte(m, f):
    B = {q:v[0] for q,v in m.BAT.items() if not v[0].startswith('pnj:')}; B.update(getattr(m,'INVISIBLES',{})); butin = getattr(m.s,'butin',{}); leve = getattr(m.s,'LEVEES',{}); roche = getattr(m,'SOLS',dict(herbe='scarlet_ash',terre='scarlet_ash',roche='scorched_rock'))
    X,Y,Z = [(min(q[i] for q in B),max(q[i] for q in B)) for i in range(3)]; W,H,L = [b-a+1 for a,b in (X,Y,Z)]; P = {'minecraft:air':0}; d = bytearray(); E = []
    for y in range(Y[0],Y[1]+1):
        for z in range(Z[0],Z[1]+1):
            for x in range(X[0],X[1]+1):
                e = B.get((x,y,z)); e = (None if y > 0 else roche['herbe'] if y == 0 else roche['terre'] if y > -4 else roche['roche']) if e is None else None if e == 'air' else e
                e = 'minecraft:air' if e is None else 'minecraft:'+e if e == 'water' else 'behemothmoon:'+e
                i = P.setdefault(e,len(P))
                while i > 127: d.append(i&127|128); i >>= 7
                d.append(i)
                if (x,y,z) in leve: E.append({'Pos':Entiers([x-X[0],y-Y[0],z-Z[0]]),'Id':'behemothmoon:legion_levee','Troupe':leve[x,y,z]})
                if (x,y,z) in butin and '_chest' in e: E.append({'Pos':Entiers([x-X[0],y-Y[0],z-Z[0]]),'Id':'behemothmoon:'+e.split(':')[1].split('[')[0],'LootTable':butin[x,y,z]})
    S = {'Version':2,'DataVersion':3465,'Width':Court(W),'Height':Court(H),'Length':Court(L),'Offset':Entiers([X[0],Y[0],Z[0]]),'Metadata':{'WEOffsetX':X[0],'WEOffsetY':Y[0],'WEOffsetZ':Z[0]},'PaletteMax':len(P),'Palette':P,'BlockData':bytes(d),'BlockEntities':E}
    open(f,'wb').write(gzip.compress(b'\x0a'+nom('Schematic')+tag(S)[1])); return (W,H,L), len(P), len(E), [k for k in P if any(n in k for n in ('legion_levee','legion_fil','legion_soie','legion_paroi','legion_rail','legion_wagonnet','legion_poudre','legion_pente','legion_cible','legion_mannequin','legion_longue_vue'))]
if __name__ == '__main__':
    a = sys.argv[1:]; o = a[a.index('-o')+1] if '-o' in a else '.'; os.makedirs(o,exist_ok=True)
    for n in [i for i in a if i.startswith('legion/')]:
        r = exporte(construire.module(n),f"{o}/{n.split('/')[-1]}.schem"); print(n,'taille',r[0],'·',r[1],'états ·',r[2],'coffres · blocs pas encore dans le mod :',sorted({k.split(':')[1].split('[')[0] for k in r[3]}) or 'aucun')
