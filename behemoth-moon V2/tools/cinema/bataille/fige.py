"""Who stands frozen in the picture? python fige.py shots...  : bodies that are seen large and do not move for a while."""
import sys,math,numpy as np
import plateau as P; sys.modules['plateau']=P
import bpy,scene as SC,plans
P.LEN.update({k:v[0] for k,v in plans.PLANS.items()}); SC.reset((64,64),1); SC.sky_group()
BIG='gros' in sys.argv
for n in [int(a) for a in sys.argv[1:] if a!='gros']:
    S=P.Shot(n); plans.PLANS[n][1](S); G=S.G=P.Ground(S.L); tr=getattr(S,'troops',None); F=np.arange(0,S.T,1/12.); TW=np.array([S.clock(t) for t in F]); CAM=[P.camera_at(S,t) for t in F]; T=np.arange(-.75,S.Tw+.45,1/60.); out=[]; nb=0
    def see(X):          # height in the picture (part of the frame), or 0 when out of it; X: (frames,3)
        h=[]
        for (m,fov),x in zip(CAM,X):
            d=(x-np.asarray(m)[:3,3])@np.asarray(m)[:3,:3]; z=-d[2]
            if z<.3: h.append(0); continue
            k=1/math.tan(math.radians(fov)/2) if fov>3.2 else 1/math.tan(fov/2); u=d[0]/z*k; v=d[1]/z*k; h.append(k/z if abs(u)<1.0 and abs(v)<.5 else 0)
        return np.array(h)
    def one(b,name,i,dead):
        Q,X=b.solve(T,G); k=sorted(set(v for v in b.sk.roles.values())) or list(range(X.shape[1])); k=k if len(k)>4 else list(range(X.shape[1])); Y=np.stack([[np.interp(TW,T,X[:,j,c]) for c in range(3)] for j in k]).transpose(2,0,1)/b.scale; hs=see(np.stack([np.interp(TW,T,X[:,k,c].mean(1)) for c in range(3)],1))*1.9*b.scale
        if BIG:
            if not any(q in name for q in('molosse','tusker','cavalier','golem','titan','valcorne')): return
            v=np.linalg.norm(np.gradient(X,axis=0),axis=2).max(1)*60/b.scale; Y=np.interp(TW,T,v); W=14; run=0; best=0; at=0
            for f in range(len(F)-W):
                still=hs[f:f+W].min()>.16 and TW[f]<dead-.1 and np.percentile(Y[f:f+W],85)<.75
                run=run+1 if still else 0
                if run>best: best,at=run,f
            if best: out.append((round((best+W-1)/12,2),name,i,round(float(hs[at]),2),'jusqu a %.1f'%F[min(len(F)-1,at+W)]))
            return
        W=9; run=0; best=0; at=0        # three quarters of a second
        for f in range(len(F)-W):
            still=hs[f:f+W].min()>.12 and TW[f]<dead-.1 and np.ptp(Y[f:f+W],axis=0).max()<.05
            run=run+1 if still else 0
            if run>best: best,at=run,f
        if best: out.append((round((best+W-1)/12,2),name,i,round(float(hs[at]),2),'jusqu a %.1f'%F[at]))
    if tr:
        for i in range(tr.N):
            X=np.array([tr.at(i,[t])[0] for t in TW[::3]]); x=np.stack([np.interp(F,F[::3],X[:,c]) for c in range(2)],1); x=np.c_[x,G(x[:,0],x[:,1])+1.]; h=see(x)
            if (h*1.9>.12).sum()>9: nb+=1; one(tr.being(i),tr.w.names[i],i,min(tr.w.dead[i],99))
    for j,b in enumerate(S.beings):
        try: one(b,'*'+b.name,j,b.fate[0] if b.fate else 99)
        except Exception as e: print('  ',b.name,repr(e)[:80])
    out.sort(reverse=True); print('== plan',n,'vus',nb,'+',len(S.beings),'figes',out[:7],flush=True)
