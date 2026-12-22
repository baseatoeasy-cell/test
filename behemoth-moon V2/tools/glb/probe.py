import sys,json; sys.path.insert(0,__import__('os').path.dirname(__import__('os').path.abspath(__file__))); import slim, numpy as np
def R(q):
    x,y,z,w=q; return np.array([[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]])
class M:
    def __init__(s,p):
        s.j,s.b=slim.load(p); s.names=[n.get('name') for n in s.j['nodes']]; s.par={c:i for i,n in enumerate(s.j['nodes']) for c in n.get('children',[])}
        s.clips={}
        for a in s.j.get('animations',[]):
            s.clips[a['name']]=[(c['target']['node'],c['target']['path'],slim.acc(s.j,s.b,a['samplers'][c['sampler']]['input'])[:,0].astype(float),slim.acc(s.j,s.b,a['samplers'][c['sampler']]['output']).astype(float)) for c in a['channels']]
    def dur(s,c): return max(x[2][-1] for x in s.clips[c])
    def world(s,clip,t):
        T=[(np.array(n.get('translation',[0,0,0]),float),np.array(n.get('rotation',[0,0,0,1]),float),np.array(n.get('scale',[1,1,1]),float)) for n in s.j['nodes']]
        T=[list(x) for x in T]
        for n,p,ti,v in s.clips.get(clip,[]):
            i=int(np.clip(np.searchsorted(ti,t)-1,0,len(ti)-1)); k=min(i+1,len(ti)-1); f=0 if k==i else np.clip((t-ti[i])/(ti[k]-ti[i]),0,1)
            a,b=v[i],v[k]
            if p=='rotation':
                if a@b<0:b=-b
                q=a+(b-a)*f; T[n][1]=q/np.linalg.norm(q)
            else: T[n][0 if p=='translation' else 2]=a+(b-a)*f
        W={}
        def w(i):
            if i in W:return W[i]
            m=np.eye(4); m[:3,:3]=R(T[i][1])*T[i][2]; m[:3,3]=T[i][0]
            if i in s.par:m=w(s.par[i])@m
            W[i]=m;return m
        return [w(i) for i in range(len(T))]
    def verts(s,clip,t):
        W=s.world(clip,t); sk=s.j['skins'][0]; ib=slim.acc(s.j,s.b,sk['inverseBindMatrices']).reshape(-1,4,4).transpose(0,2,1).astype(float)
        J=np.stack([W[n]@ib[k] for k,n in enumerate(sk['joints'])]); out=[]
        for m in s.j['meshes']:
            for p in m['primitives']:
                P=slim.acc(s.j,s.b,p['attributes']['POSITION']).astype(float); P=np.c_[P,np.ones(len(P))]; jo=slim.acc(s.j,s.b,p['attributes']['JOINTS_0']).astype(int); we=slim.acc(s.j,s.b,p['attributes']['WEIGHTS_0']).astype(float)
                out.append(np.einsum('vk,vkij,vj->vi',we,J[jo],P)[:,:3])
        return np.concatenate(out)
def gait(m,clip,feet):
    d=m.dur(clip); ts=np.arange(0,d,1/120); z={f:[] for f in feet}; y={f:[] for f in feet}
    for t in ts:
        W=m.world(clip,t)
        for f in feet: q=W[m.names.index(f)]; z[f].append(q[2,3]); y[f].append(q[1,3])
    sp=[]
    for f in feet:
        Z=np.array(z[f]);Y=np.array(y[f]); v=np.gradient(Z,1/120); g=Y<Y.min()+.15*(Y.max()-Y.min()); sp.append(-np.median(v[g]))
    return d,np.round(sp,3)
