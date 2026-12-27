"""Looks for what the eye would catch: jolts, feet that slide or tread on the spot, bodies in one another. python controle.py shots..."""
import sys,math,numpy as np
import plateau as P; sys.modules['plateau']=P
import bpy,scene as SC,plans,anim as M
P.LEN.update({k:v[0] for k,v in plans.PLANS.items()}); V=plans.V
for n in map(int,sys.argv[1:]):
    SC.FPS=60; SC.reset(); SC.sky_group(); V.SK.clear(); V.Z.Model.cache.clear(); V.Z.Wyvern.cache.clear(); V.MESH.clear(); S=P.Shot(n); plans.PLANS[n][1](S); G=P.Ground(S.L); S.G=G; T=np.arange(-.7,S.Tw+.4,1/60.); w=(T>=0)&(T<=S.Tw); J=[];SL=[];TR=[]; H=[]
    for k,b in enumerate(S.beings):
        if not P.seen(S,b,T,G): continue
        Q,X=b.solve(T,G); s=b.sk; acc=np.abs(np.linalg.norm(X[2:]-2*X[1:-1]+X[:-2],axis=2))/b.scale; ok=w[1:-1].copy()
        if b.fate: ok&=~((T[1:-1]>b.fate[0]-.06)&(T[1:-1]<b.fate[0]+.08))
        sk_=[v.name for v in s.model.mesh.vertex_groups] if s.kind!='gecko' else s.names
        if s.kind!='gecko' and not hasattr(s,'geo_'): u=set(g.group for v in s.model.mesh.data.vertices for g in v.groups if g.weight>.01); s.geo_={sk_[i] for i in u}
        big=[i for i in range(len(s.names)) if s.names[i]!='@' and (s.kind=='gecko' or s.names[i] in s.geo_) and (s.kind=='gecko' or b.sc[:,i].min()>.05)]; a=acc[:,big]*ok[:,None]; f,i=np.unravel_index(a.argmax(),a.shape); J.append((round(float(a.max()),3),b.name,s.names[big[i]],round(float(T[f+1]),2)))
        r=s.roles
        if 'footR' in r and 'hips' in r and not b.name.startswith('cavalier') and not b.fate and not b.free:
            hv=np.linalg.norm(np.gradient(X[:,r['hips'],:2],axis=0),axis=1)*60
            for d in 'RL':
                c=X[:,r['foot'+d]]; low=(c[:,2]-G(c[:,0],c[:,1])-s.rp[r['foot'+d]][2]*b.scale)<.05*b.scale; v=np.linalg.norm(np.gradient(c[:,:2],axis=0),axis=1)*60; m=low&w; SL.append((round(float(np.percentile(v[m],90)) if m.sum()>5 else 0,2),b.name,k))
                still=(hv<.08)&w; up=(~low)&still; TR.append((round(float(up.sum()/60),2),b.name,k))
        if not hasattr(b,'c'): H.append((k,b.name,X[:,r.get('hips',0),:2]))
    near=[]
    for i in range(len(H)):
        for j in range(i):
            d=np.linalg.norm(H[i][2]-H[j][2],axis=1)[w].min()
            if d<.55: near.append((round(float(d),2),H[i][1],H[j][1]))
    print('== plan',n,'\n saccades',sorted(J,reverse=True)[:6],'\n glisse',sorted(SL,reverse=True)[:4],'\n pied leve a l arret',sorted(TR,reverse=True)[:4],'\n corps confondus',len(near),sorted(near)[:3],flush=True)
