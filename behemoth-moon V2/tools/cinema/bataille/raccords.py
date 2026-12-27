"""Does a piece end where the next one starts? (feet, limbs) python raccords.py size shots..."""
import sys,numpy as np
import plateau as P; sys.modules['plateau']=P
import scene as SC,plans,anim as M
P.LEN.update({k:v[0] for k,v in plans.PLANS.items()}); V=plans.V
for n in map(int,sys.argv[2:]):
    SC.FPS=60; SC.reset(); SC.sky_group(); V.SK.clear(); V.Z.Model.cache.clear(); V.Z.Wyvern.cache.clear(); V.MESH.clear(); S=P.Shot(n); plans.PLANS[n][1](S); G=P.Ground(S.L); S.G=G; L=round(P.LEN[n]*60); m=max(1,round(L/int(sys.argv[1]))); c=[round(i*L/m) for i in range(m+1)]; W=[]
    for b in S.beings:
        if not P.seen(S,b,None,G): continue
        prev=None
        for q in range(m):
            t1=S.clock(c[q+1]/60.); T=np.arange(-.7,t1+.4+1/60.,1/60.); Q,X=b.solve(T,G)
            if prev is not None: i=int((S.clock(c[q]/60.)+.7)*60); d=np.linalg.norm(X[i]-prev[i],axis=1); W.append((round(float(d.max()),3),b.name,b.sk.names[int(d.argmax())],c[q]))
            prev=X
    print(n,sorted(W,reverse=True)[:3],sum(w[0]>.04 for w in W),len(W),flush=True)
