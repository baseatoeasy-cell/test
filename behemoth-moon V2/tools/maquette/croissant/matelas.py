"""Matelas du Croissant : un vrai lit (tete / pied), textures deja dans le mod, 0 image ajoutee. Tete au nord."""
import json,os
R=os.path.join(os.path.dirname(os.path.realpath(__file__)),"assets/behemothmoon/")
T={k:f"behemothmoon:block/croissant/{k}" for k in "chene ecorce fil minuit ecru lilas lettrine creme turban".split()}
def b(a,c,t,**f):
    x,y,z=a;X,Y,Z=c
    d=dict(up=[x,z,X,Z],down=[x,z,X,Z],north=[16-X,16-Y,16-x,16-y],south=[x,16-Y,X,16-y],west=[z,16-Y,Z,16-y],east=[16-Z,16-Y,16-z,16-y])
    fa={}
    for k,u in d.items():
        if f.get(k,1) is None: continue
        fa[k]=dict(texture="#"+t,uv=f[k] if k in f else u)
    if y==0 and "down" in fa: fa["down"]["cullface"]="down"
    return {"from":a,"to":c,"faces":fa}
def cadre(z0,z1,trav):
    e=[]
    for x in(.6,13.2):
        n={} if z0>0 else {"north":None}
        s={} if z1<16 else {"south":None}
        e.append(b([x,1.6,z0],[x+2.2,4.4,z1],"chene",**n,**s))
        e.append(b([x-.25,1.35,trav-1.1],[x+2.45,4.65,trav-.3],"fil"));e.append(b([x-.25,1.35,trav+.3],[x+2.45,4.65,trav+1.1],"fil"))
    e.append(b([0,0,trav-1.2],[16,2.2,trav+1.2],"ecorce"))
    return e
P=dict(north=None);S=dict(south=None)
tete=cadre(.4,16,3)+[
 b([1.4,3.4,.8],[14.6,6.8,16],"minuit",**S),
 b([2.4,6.8,1.3],[13.6,9,6.3],"ecru"), b([5.2,6.7,1.2],[6.2,9.1,6.4],"lilas"), b([9.8,6.7,1.2],[10.8,9.1,6.4],"lilas"),
 b([1,4.4,8.4],[15,7.7,16],"lettrine",up=[0,8,16,16],south=None,west=[0,8,2,16],east=[0,8,2,16],down=None),
 b([.9,4.3,7.2],[15.1,8.2,9],"creme",down=None)]
pied=cadre(0,15.6,13)+[
 b([1.4,3.4,0],[14.6,6.8,15.2],"minuit",**P),
 b([1,4.4,0],[15,7.7,12.6],"lettrine",up=[0,0,16,12.6],north=None,west=[0,0,2,12],east=[0,0,2,12],down=None),
 b([.95,4.35,11.6],[15.05,7.9,12.7],"turban",down=None)]
os.makedirs(R+"models/block/croissant",exist_ok=True);os.makedirs(R+"blockstates",exist_ok=True)
for n,e in(("matelas_tete",tete),("matelas_pied",pied)):
    json.dump({"parent":"minecraft:block/block","render_type":"minecraft:solid","textures":{**T,"particle":T["minuit"]},"elements":e},open(R+f"models/block/croissant/{n}.json","w"),indent=1)
json.dump({"variants":{f"facing={f},part={p}":dict(model="behemothmoon:block/croissant/matelas_"+m,**({"y":y} if y else {})) for f,y in(("north",0),("east",90),("south",180),("west",270)) for p,m in(("head","tete"),("foot","pied"))}},open(R+"blockstates/croissant_matelas.json","w"),indent=1)
