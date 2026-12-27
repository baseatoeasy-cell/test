"""The many. Bodies that share a pose share a mesh: hundreds of soldiers cost what a few dozen do. Every pose comes from the same
solver as the heroes (vivants.py): feet that hold the ground, blows that are answered. Units keep their place in their own formation."""
import math,re,numpy as np
import anim as M, vivants as V
from vivants import Being
FLAT=lambda x,y:np.ones(np.broadcast(np.asarray(x),np.asarray(y)).shape)
class Loop:
    """Poses of one body at 60 images a second, about its own place. cyc: it goes round."""
    def __init__(s,k,Q,P,sc,cyc=False,scale=1.,root=None): s.k,s.Q,s.P,s.sc,s.cyc,s.scale,s.root=k,Q.astype(np.float32),P.astype(np.float32),sc,cyc,scale,root
    @property
    def len(s): return (len(s.Q)-1)/60.
    def verts(s,u):
        u=u*60.; m=len(s.Q)-1; u=u%m if s.cyc else min(max(u,0.),m-1e-3); i=int(u); f=u-i; Q=M.nl(s.Q[i],s.Q[i+1],f); P=s.P[i]*(1-f)+s.P[i+1]*f; return skin(s.k,Q,P,s.sc[i],s.scale)
def weights(k):
    if not hasattr(k,'w_'):
        import bpy
        o=k.model.mesh; me=o.data; n=len(me.vertices); co=np.empty(n*3,np.float32); me.vertices.foreach_get('co',co); mw=np.array(k.model.arm.matrix_world.inverted()@o.matrix_world); co=co.reshape(-1,3)@mw[:3,:3].T+mw[:3,3]; names=[g.name for g in o.vertex_groups]; I=np.zeros((n,4),int); W=np.zeros((n,4))
        for v in me.vertices:
            q=sorted(((g.weight,k.idx.get(names[g.group],-1)) for g in v.groups if g.weight>1e-3),reverse=True)[:4]; q=[z for z in q if z[1]>=0]
            for j,(w,b) in enumerate(q): I[v.index,j]=b; W[v.index,j]=w
        W/=W.sum(1,keepdims=True)+1e-9; c=4
        while c>1 and W[:,c-1].max()<1e-3: c-=1
        k.w_=(I[:,:c],W[:,:c,None].astype(np.float32),[M.qr(M.qc(k.rq[I[:,j]]),co-k.rp[I[:,j]]).astype(np.float32) for j in range(c)])
    return k.w_
def mats(q):
    w,x,y,z=q[:,0],q[:,1],q[:,2],q[:,3]; return np.stack([np.stack([1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],-1),np.stack([2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],-1),np.stack([2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)],-1)],-2)
def skin(k,Q,P,sc,scale=1.):
    I,W,R=weights(k); m=mats(M.qn(Q)).astype(np.float32)*sc[:,None,:].astype(np.float32)*scale; o=0
    for j in range(W.shape[1]): o=o+W[:,j]*(np.einsum('nij,nj->ni',m[I[:,j]],R[j])+P[I[:,j]])
    return o
LOOPS={}
HV=('golem_de_selenite','titan_de_korvath','tusker','cavalier_jade','cavalier','cavalier_ivoire','cavalier_de_bronze','molosse_de_garde_de_korvath')
def solved(b,T,trim=0):
    Q,P=b.solve(T,FLAT); P=P-np.array([0,0,1.]); return Loop(b.sk,Q[trim:],P[trim:],b.sc[trim:],scale=b.scale)
def rest(name,clip=None,scale=1.,L=None,edit=None,key=None):
    """Standing on guard (or any clip as a cycle), facing -y."""
    kk=('r',name,clip,scale,key)
    if kk not in LOOPS:
        k=V.skel(name); c=clip or V.IDLE.get(name,'repos'); n=len(k.loop(c)[0])-1; T=np.arange(-60,n+1)/60.; b=Being(name,(0.,0.),0.,scale,seed=1); b.phase=0.; 
        if clip: b.do(-9,clip,0.,1.,loop=True,hold=True,fade=.01); 
        else: b.guard=c
        if edit: b.edits.append(edit)
        T=np.arange(0,2*n+1)/60./(1. if clip else .95); Q,P=b.solve(T,FLAT); sl=slice(n//2,n//2+n+1); l=Loop(k,Q[sl],P[sl]-np.array([0,0,1.]),b.sc[sl],True,scale); l.Q[-1]=l.Q[0]*np.where((l.Q[0]*l.Q[-1]).sum(-1,keepdims=True)<0,-1,1); l.P[-1]=l.P[0]; LOOPS[kk]=l
    return LOOPS[kk]
def once(name,clip,start=0.,speed=1.,scale=1.,L=None,pre=.6,guard=None,free=False):
    """From the guard to the clip and back; the clip starts at u=pre."""
    kk=('o',name,clip,start,speed,scale,L)
    if kk not in LOOPS:
        k=V.skel(name); L=L or (k.length(clip)-start)/speed+pre+.8; b=Being(name,(0.,0.),0.,scale,seed=1); b.phase=0.; b.do(pre,clip,start,speed,fade=.25,out=.35,free=free); LOOPS[kk]=solved(b,np.arange(-6,int(L*60)+1)/60.,6)
    return LOOPS[kk]
def run(name,v,scale=1.,clip=None):
    """A steady pace at v: one stride, and the ground goes by. Returns the loop and its true speed."""
    kk=('c',name,round(v,2),scale)
    if kk not in LOOPS:
        k=V.skel(name); w=V.WALK.get(name,'marche'); r=V.RUN.get(V.base(name),'course'); a,pa,la=M.gait(k,w); b_,pb,lb=M.gait(k,r); a*=scale;b_*=scale; va,vb=a/la,b_/lb; wr=0. if r==w else float(M.sm(va*1.25,max(va*1.3+.3,va+.55*(vb-va)),v)); st=a*(1-wr)+b_*wr; n=max(8,int(round(st/v*60))); v2=st/(n/60.); b=Being(name,lambda T:np.stack([np.zeros(len(T)),-v2*np.asarray(T)],1),0.,scale,seed=1); b.phase=0.; T=np.arange(0,n*4+1)/60.; Q,P=b.solve(T,FLAT); sl=slice(n*2,n*3+1); P=P-np.array([0,0,1.]); P[...,1]+=v2*T[:,None]; l=Loop(k,Q[sl],P[sl],b.sc[sl],True,scale); l.v=v2; l.Q[-1]=l.Q[0]*np.where((l.Q[0]*l.Q[-1]).sum(-1,keepdims=True)<0,-1,1); l.P[-1]=l.P[0]; LOOPS[kk]=l
    return LOOPS[kk]
class Mock:
    """A stage for two, to rehearse a duel."""
    def __init__(s,L): s.Tw=s.T=L; s.beings=[]; s.hits=[]; s.g=np.random.default_rng(1)
def duel(a,b,seed,dies=None,at=3.,L=8.6,scale=(1.,1.)):
    """The two halves of one long exchange, its contacts [(u,x,y,z)]. a on the left (-x), b on the right."""
    import plans
    kk=('d',a,b,seed,dies,at,scale)
    if kk not in LOOPS:
        m=Mock(L); plans.duel(m,a,b,0.,0.,0.,seed,dies=dies,at=at,show='sur',scale=scale,t0=0.); T=np.arange(0,int((L+.6)*60)+1)/60.; LOOPS[kk]=(solved(m.beings[0],T),solved(m.beings[1],T),m.hits)
    return LOOPS[kk]
def fly(name,q,j,scale=1.):
    """Thrown towards +y, the body turned by q quarters; lands and stays."""
    kk=('f',name,q,j,scale)
    if kk not in LOOPS:
        g=np.random.default_rng([q,j,len(name)]); b=Being(name,(0.,0.),90.*q,scale,seed=3+j); b.blast(.03,(g.normal()*.8,4.5+3.5*g.random()),4.6+3.8*g.random(),(1 if g.random()<.5 else -1)*(170+190*g.random()),int(g.integers(1e6))); LOOPS[kk]=solved(b,np.arange(0,220)/60.)
    return LOOPS[kk]
class Crowd:
    """All the bodies of a shot that share their poses."""
    def __init__(s,S): s.S=S; s.I=[]; s.hits=[]
    def add(s,loop,x,y,yaw,off=0.,path=None,z=None,rate=1.,t0=None,burnt=None,name=None,sc=1.):
        """x,y,yaw (degrees) of the origin of the loop; its time is off+rate*t (or rate*(t-t0) from t0 on). path(T)->(n,2) moves it."""
        q=dict(seg=[(-1e9,loop,off,rate,t0)],x=x,y=y,yaw=yaw,path=path,z=z,alt=None,sc=sc); s.I.append(q)
        if burnt: s.burn(q,burnt,name)
        return q
    def then(s,q,t,loop,off=0.,rate=1.,yaw=None): q['seg'].append((t,loop,off,rate,t)); q.setdefault('turns',[]).append((t,yaw)); return q
    def where(s,q,T):
        """Its body in the world (the middle of it), over the times T."""
        T=np.asarray(T,float); p=np.asarray(q['path'](T))[:,:2] if q['path'] else np.tile([q['x'],q['y']],(len(T),1)).astype(float); l=q['seg'][0][1]; c=np.median(l.P[0],0) if not l.cyc else np.zeros(3); a=math.radians(q['yaw']); return p+np.array([c[0]*math.cos(a)-c[1]*math.sin(a),c[0]*math.sin(a)+c[1]*math.cos(a)])
    def throw(s,q,t,d,name=None,j=None):
        """From t on, it flies along d."""
        g=np.random.default_rng([int(abs(q['x'])*97),int(abs(q['y'])*89),3]); name=name or q['seg'][0][1].k.name; t=round(t*15)/15.; p=s.where(q,[t-.001,t])[1]; a=math.degrees(math.atan2(-d[0],d[1])); f=fly(name,int(round((q['yaw']-a)/90.))%4,int(g.integers(3)) if j is None else j,q['seg'][0][1].scale); q['seg'].append((t,f,0.,1.,t)); q['fly']=(t,p,a); return q
    def burn(s,q,burnt,name=None):
        T=np.arange(-.6,s.S.Tw+.3,1/30.); X=s.where(q,T); tb=np.array([burnt(x,y) for x,y in X]) if q['path'] else np.full(len(T),burnt(*X[0])); k=T>=tb
        if k.any(): i=int(np.argmax(k)); d=burnt.push(*X[i]) if hasattr(burnt,'push') else (0,-1); s.throw(q,float(T[i]),np.asarray(d,float),name)
    def ready(s,fr,TW,G,SC):
        """Objects for the frames asked; tick(f) sets the poses."""
        import bpy,plateau
        S=s.S; col=bpy.context.collection; F={f:t for f,t in zip(fr,TW)}; s.F=F; s.M={}; s.O=[]; cams=[plateau.camera_at(S,f/plateau.FPS) for f in fr[::max(1,len(fr)//8)]]+[plateau.camera_at(S,fr[-1]/plateau.FPS)]; TC=np.array([S.clock(f/plateau.FPS) for f in fr[::max(1,len(fr)//8)]]+[S.clock(fr[-1]/plateau.FPS)]); n=0
        CP=np.array([np.array(S.cam(t),float) for t in np.linspace(0,S.T,13)]); tcp=np.array([S.clock(t) for t in np.linspace(0,S.T,13)])
        for q in s.I:
            Y=s.where(q,tcp); hc=CP[:,2]-G(Y[:,0],Y[:,1]); r0=(1.5 if q['seg'][0][1].k.name not in HV else 3.2)
            if not q.get('ok') and ((np.hypot(Y[:,0]-CP[:,0],Y[:,1]-CP[:,1])<r0)&(hc<3.2)).any(): continue
            X=s.where(q,TC); X3=np.concatenate([X,(G(X[:,0],X[:,1])+1)[:,None]],1); vis=False
            for p,(m,fov) in zip(X3,cams):
                d=(p-m[:3,3])@m[:3,:3]; z=-d[2]
                if np.linalg.norm(d)<9 or (z>0 and abs(d[0])<z*math.tan(math.radians(fov/2))*1.06+5 and abs(d[1])<z*math.tan(math.radians(fov/2))*.55+7): vis=True; break
            if not vis: continue
            n+=1; o=bpy.data.objects.new('foule',None) if False else None; s.O.append([q,None]); 
        for r in s.O:
            q=r[0]; l=q['seg'][0][1]; o=bpy.data.objects.new('foule',s.mesh(l,('x',id(l)))); col.objects.link(o); r[1]=o; p=np.asarray(q['path'](TW))[:,:2] if q['path'] else np.tile([q['x'],q['y']],(len(TW),1)).astype(float); 
            if q['z'] is not None: z=np.full(len(TW),float(q['z'])) if not callable(q['z']) else np.asarray(q['z'](TW),float)
            elif q['path']: z=M.gauss(G(p[:,0],p[:,1]),4.) if len(TW)>3 else G(p[:,0],p[:,1])
            else: z=np.full(len(TW),float(S.L.z(q['x'],q['y'])))
            yaw=np.full(len(TW),float(q['yaw'])) if not callable(q['yaw']) else np.asarray(q['yaw'](TW)); 
            if 'fly' in q: t,pf,a=q['fly']; k=TW>=t; p[k]=pf; z[k]=float(S.L.z(*pf)); yaw[k]=a
            r+= [p,z,np.radians(yaw)]; o.scale=[q['sc']]*3
            if q['path']: import magie; magie.keys(o,'location',fr,np.stack([p[:,0],p[:,1],z],1))
            else: o.location=(p[0,0],p[0,1],z[0])
        s.ix={f:i for i,f in enumerate(fr)}; print('foule',n,'/',len(s.I),flush=True)
    def mesh(s,l,key):
        if key not in s.M: me=l.k.model.mesh.data.copy(); s.M[key]=me
        return s.M[key]
    def tick(s,f):
        i=s.ix[f]; t=s.F[f]; used={}
        for q,o,p,z,yaw in s.O:
            for t0,l,off,rate,tb in q['seg'][::-1]:
                if t>=t0: break
            u=off+rate*(t-tb) if tb is not None else off+rate*t; m=len(l.Q)-1; w=round((u*60%m if l.cyc else min(max(u*60,0),m-1e-3))*8)/8.; k=(id(l),w)
            if k not in used: used[k]=(l,w)
            q['k_']=k
        free=s.__dict__.setdefault('pool',{}); done={}
        for k,(l,w) in used.items():        # one mesh a pose; meshes of a kind of body are used again from frame to frame
            P_=free.setdefault(l.k.name,[]); j=done.get(l.k.name,0); done[l.k.name]=j+1
            if j>=len(P_): P_.append(l.k.model.mesh.data.copy())
            me=P_[j]; me.vertices.foreach_set('co',l.verts(w/60.).astype(np.float32).ravel()); me.update(); used[k]=me
        for q,o,p,z,yaw in s.O:
            o.data=used[q['k_']]; o.rotation_euler=(0,0,yaw[i])
            if not q['path'] or 'fly' in q:
                if 'fly' in q and q['path'] and t>=q['fly'][0] and o.animation_data: o.animation_data_clear()
                if not o.animation_data: o.location=(p[i,0],p[i,1],z[i])
