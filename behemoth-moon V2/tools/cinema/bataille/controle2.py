"""The soldiers of the war: jolts, sliding feet, bodies in one another, idle ones. python controle2.py shots..."""
import sys,math,numpy as np
import plateau as P; sys.modules['plateau']=P
import bpy,scene as SC,plans,anim as M,guerre as GU
P.LEN.update({k:v[0] for k,v in plans.PLANS.items()}); V=plans.V; SC.reset((64,64),1); SC.sky_group()
for n in map(int,sys.argv[1:]):
    S=P.Shot(n); plans.PLANS[n][1](S); tr=S.troops; G=P.Ground(S.L); T=np.arange(-.75,S.Tw+.45,1/60.); w=(T>=0)&(T<=S.Tw); cam=np.array(S.cam(S.T*.5))[:2]; d=[np.linalg.norm(tr.at(i,[S.Tw*.5])[0]-cam) for i in range(tr.N)]; J=[];SL=[]
    for i in np.argsort(d)[:45]:
        b=tr.being(i); Q,X=b.solve(T,G); s=b.sk; ok=w[1:-1].copy(); 
        if b.fate: ok&=~((T[1:-1]>b.fate[0]-.06)&(T[1:-1]<b.fate[0]+.12))
        r=s.roles; k=[v for q,v in r.items()] or list(range(X.shape[1])); a=np.linalg.norm(X[2:,k]-2*X[1:-1,k]+X[:-2,k],axis=2)*ok[:,None]/b.scale; f,j=np.unravel_index(a.argmax(),a.shape); J.append((round(float(a.max()),3),b.name,s.names[k[j]],round(float(T[f+1]),2),int(i)))
        if 'footR' in r and not b.name.startswith('cavalier') and not b.fate and tr.w.dead[i]>S.Tw+1:
            for q in 'RL': c=X[:,r['foot'+q]]; low=(c[:,2]-G(c[:,0],c[:,1])-s.rp[r['foot'+q]][2]*b.scale)<.05*b.scale; v=np.linalg.norm(np.gradient(c[:,:2],axis=0),axis=1)*60; m=low&w; SL.append((round(float(np.percentile(v[m],90)) if m.sum()>5 else 0,2),round(float(np.mean(v[m]>.6)) if m.any() else 0,2),b.name,int(i)))
    J.sort(reverse=True); SL.sort(reverse=True); print('== plan',n,'\n saccades',J[:5],'mediane',J[len(J)//2][0],'\n glisse',SL[:5],'mediane',SL[len(SL)//2][:2] if SL else '','\n',tr.w.stats() if hasattr(tr.w,'stats') else '',flush=True)
