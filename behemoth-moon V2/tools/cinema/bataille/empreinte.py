"""The same shot, built twice in two processes, must be the same. python empreinte.py > a; ... > b; diff a b"""
import sys,hashlib,numpy as np
import plateau as P; sys.modules['plateau']=P
import scene as SC,plans
from collections import Counter
P.LEN.update({k:v[0] for k,v in plans.PLANS.items()}); V=plans.V
for n in sorted(plans.PLANS):
    SC.FPS=60; SC.reset(); SC.sky_group(); V.COUNT[0]=0; V.SK.clear(); V.Z.Model.cache.clear(); V.Z.Wyvern.cache.clear(); V.MESH.clear(); S=P.Shot(n); plans.PLANS[n][1](S); G=S.G=P.Ground(S.L); T=np.arange(-.7,S.Tw+.4,1/60.); h=hashlib.md5()
    for b in S.beings:
        if P.seen(S,b,T,G): Q,X=b.solve(T,G); h.update(np.round(X,4).tobytes())
        h.update(repr(round(b.phase,6)).encode())
    h.update(repr([tuple(np.round(np.array(d,float),4)) for d in S.debris]).encode())
    h.update(repr([(q['seg'][0][1].k.name,round(q['x'],4),round(q['y'],4),round(float(q['yaw']),3),round(q['seg'][0][2],4),[round(float(v),4) for v in np.ravel(q.get('fly',(0,(0,0),0))[1])]) for q in S.crowd.I]).encode())
    print('E',n,h.hexdigest()[:12],Counter(b.name for b in S.beings if b.nograine),flush=True)
