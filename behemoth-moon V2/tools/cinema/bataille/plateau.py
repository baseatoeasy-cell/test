"""The stage: the land that burns, fire and dust, lights, camera, magic; the shots themselves are in plans.py.
python plateau.py <shot> <first> <last> <step> <scale%> <spp> <outdir>   (frames of the shot)"""
import sys,os,math,pickle,time
import numpy as np
import blocs as B, fx, anim as M
W=os.path.dirname(os.path.abspath(__file__))+'/'
FPS=int(os.environ.get('FPS','60')); RES=(1920,896)
sm=B.sm
LEN={}
def wob(t,seed,f=1.): return sum(math.sin(t*f*w+seed*p)*a for w,p,a in ((2.1,1.7,.5),(3.7,2.9,.3),(6.1,4.3,.2)))
def k01(a,b,t): return float(M.sm(a,b,t))
def front(y): return 9*(B.fbm(np.array([y/38.]),np.array([3.3]),5,3)[0]-.5)*2
class Shot:
    def __init__(s,n):
        s.n=n; s.L=B.battlefield(); s.T=LEN[n]; s.clock=lambda t:t; s.fx=[]; s.focus=None; s.sunk=1.; s.beings=[]; s.late=[]; s.hits=[]; s.steps=[]; s.smoke=1.; s.Tw=LEN[n]; s.L.dress_=None; s.sim=fx.Sim(); s.g=np.random.default_rng(100+n); s.lights=[]; s.debris=[]; s.cast=[]; s.shake=lambda t:0.; s.cam=None; s.tick=[]; s.occ=[]; import foule; s.crowd=foule.Crowd(s); s.fov=lambda t:55.; s.sunk=1.; s.dark=None
    # ---------------------------------------------------------------- burning the land
    def scorch(s,path,depth=1.6,before=False,tree=True):
        """path: (t,x,y,r). Columns within r burn when it passes; the middle is torn out."""
        L=s.L; nx,ny=L.h.shape; X,Y=np.meshgrid(np.arange(nx)+L.x0+.5,np.arange(ny)+L.y0+.5,indexing='ij'); t0=np.full((nx,ny),1e6); near=np.full((nx,ny),9.); cx=np.zeros((nx,ny));cy=np.zeros((nx,ny))
        jit=(B.fbm(X/3.,Y/3.,77,3)-.5)*2
        for t,x,y,r in path:
            d=np.hypot(X-x,Y-y)/r+jit*.55; m=(d<1); t0=np.where(m&(t<t0),t+np.maximum(d,0)*.12,t0); q=d<near; near=np.where(q,d,near); cx=np.where(q,x,cx); cy=np.where(q,y,cy)
        I,J=np.nonzero(t0<1e5); dep=np.floor(np.clip((.62-near)*depth*2.4,0,depth+.99)*(1+.5*jit)).astype(int)
        for i,j in zip(I,J):
            h=L.h[i,j]+L.base; t=-20. if before else t0[i,j]; L.burn[i,j,h-5:h+1]=np.minimum(L.burn[i,j,h-5:h+1],t)
            if tree: k=np.arange(h+1,L.H); L.burn[i,j,h+1:]=np.minimum(L.burn[i,j,h+1:],t+.25+(k-h)*.07)
            for q in range(max(0,dep[i,j])):
                k=h-q
                if L.V[i,j,k]==0 or L.V[i,j,min(k+1,L.H-1)]*(q==0): break
                if before: L.V[i,j,k]=0
                else: L.gone[i,j,k]=True; L.burn[i,j,k]=t+q*.05; s.debris.append((i+L.x0,j+L.y0,k-L.base,int(L.V[i,j,k]),t+q*.05+s.g.random()*.05,cx[i,j],cy[i,j],near[i,j]))
        if before:
            for i,j in zip(I,J):
                d=max(0,dep[i,j]); 
                if d and not L.V[i,j,L.h[i,j]+L.base]: L.h[i,j]-=d
        s.scar=(I+L.x0+.5,J+L.y0+.5,np.where(before,-20.,t0[I,J]),near[I,J])
        # trees touched by the fire burn whole
        return s.scar
    def lamp(s,pos,energy,color=(1.,.42,.10),r=1.2): s.lights.append((pos,energy,color,r))
    # ---------------------------------------------------------------- particles
    def ground(s,x,y): 
        L=s.L; i=np.clip(np.floor(x).astype(int)-L.x0,0,L.h.shape[0]-1); j=np.clip(np.floor(y).astype(int)-L.y0,0,L.h.shape[1]-1); return L.h[i,j]+1.
    def breath(s,mouth,t0,t1,rate=900,speed=46.,kind=0,size=(.35,2.6),spread=.09,life=.75,smoke=True):
        """mouth(t) -> (position, direction)."""
        n=int((t1-t0)*rate); T=t0+(t1-t0)*s.g.random(n); T.sort(); P=np.zeros((n,3)); D=np.zeros((n,3)); V0=np.zeros((n,3)); grid=np.linspace(t0-.02,t1+.02,int((t1-t0)*60)+3); mm=[mouth(t) for t in grid]; mp=np.array([m[0] for m in mm]); md=np.array([m[1] for m in mm])
        for k in range(3): P[:,k]=np.interp(T,grid,mp[:,k]); D[:,k]=np.interp(T,grid,md[:,k]); V0[:,k]=np.interp(T,grid,np.gradient(mp[:,k],grid))
        g=s.g; D+=g.normal(size=(n,3))*spread; v=D*(speed*(.75+.4*g.random(n)))[:,None]+V0*.35; hx=P+D*14; gz=s.ground(hx[:,0],hx[:,1])
        lf=life*(.6+.7*g.random(n)); s.sim.add(n,t0=T,life=lf,x=P[:,0],y=P[:,1],z=P[:,2],vx=v[:,0],vy=v[:,1],vz=v[:,2],drag=2.3,rise=2.2,s0=size[0],s1=size[1]*(.6+.7*g.random(n)),heat=1.,a=.75,kind=kind,ground=gz)
        m=n//2; i=g.integers(0,n,m); q=v[i]*(.8+.5*g.random((m,1)))+g.normal(size=(m,3))*5; c=(9,3.2,.6) if kind==0 else (1.2,8,4.6); s.sim.add(m,t0=T[i],life=.5+1.1*g.random(m),x=P[i,0],y=P[i,1],z=P[i,2],vx=q[:,0],vy=q[:,1],vz=q[:,2],drag=1.5,rise=.6,s0=.045,s1=.02,a=1.,kind=2,r=c[0],g=c[1],b=c[2],ground=gz[i])
    def blaze(s,scar,until,density=1.,hold=3.,box=None,flame=1.):
        """Flames, smoke and sparks that rise from burnt ground."""
        x,y,t,near=scar; 
        if box is not None: k=(x>box[0])&(x<box[1])&(y>box[2])&(y<box[3]); x,y,t,near=x[k],y[k],t[k],near[k]
        g=s.g; z=s.ground(x,y); n=len(x)
        def born(rate,hold,lo=0.):
            per=g.poisson(rate*np.clip(until-np.maximum(t,-1.5),0,hold)); i=np.repeat(np.arange(n),per); u=g.random(len(i)); st=np.maximum(t[i],-1.5); return i,st+u*np.clip(until-st,0,hold),len(i)
        pick=g.random(n)<min(1.,density*1.1); X_=(x,y,z,t,n); x,y,z,t=x[pick],y[pick],z[pick],t[pick]; n=len(x); i,T,m=born(5.5*max(density,.9),hold); age=np.clip((T-np.maximum(t[i],-1.5))/hold,0,1) if hold<50 else 0*T; big=np.where(g.random(m)<.12,1.9,1.)*(1-.55*age)*flame
        s.sim.add(m,t0=T,life=.45+.55*g.random(m),x=x[i]+g.random(m)-.5,y=y[i]+g.random(m)-.5,z=z[i]-.1,vx=g.normal(size=m)*.7,vy=g.normal(size=m)*.7,vz=2.2+2.2*g.random(m),drag=1.4,rise=2.8,s0=.42*big,s1=(.8+.8*g.random(m))*big,heat=.86,a=.72,kind=0,spin=0.,upright=1.)
        x,y,z,t,n=X_; i,T,m=born(.55*density*s.smoke,hold+1.); s.sim.add(m,t0=T+.15,life=2.2+1.6*g.random(m),x=x[i],y=y[i],z=z[i]+1.,vx=g.normal(size=m)*.8,vy=g.normal(size=m)*.8,vz=3+2*g.random(m),drag=.9,rise=2.4,s0=.9,s1=3.2+2.6*g.random(m),a=.34,kind=1,r=.055,g=.05,b=.05)
        i,T,m=born(1.2*density,hold+1.5); s.sim.add(m,t0=T,life=1.2+1.8*g.random(m),x=x[i]+g.random(m)-.5,y=y[i]+g.random(m)-.5,z=z[i]+.2,vx=g.normal(size=m)*1.6,vy=g.normal(size=m)*1.6,vz=4+5*g.random(m),drag=1.1,rise=2.2,s0=.035,s1=.012,a=1.,kind=2,r=9.,g=2.7,b=.4)
    def dust(s,t,x,y,n=60,v=6.,size=2.4,color=(.30,.24,.20),up=2.5,life=1.8,a=.4,ring=0.):
        g=s.g; an=g.random(n)*6.283; sp=v*(.35+.8*g.random(n)); z=s.ground(np.full(n,x),np.full(n,y)); s.sim.add(n,t0=t+g.random(n)*.08,life=life*(.6+.7*g.random(n)),x=x+np.cos(an)*ring,y=y+np.sin(an)*ring,z=z+.2,vx=np.cos(an)*sp,vy=np.sin(an)*sp,vz=up*(.2+g.random(n)),drag=2.2,rise=.5,s0=.35*size/2.4,s1=size*(.6+.7*g.random(n)),a=a,kind=1,r=color[0],g=color[1],b=color[2])
    def ashes(s,box,n=900):
        """Embers and flakes that float over the field."""
        g=s.g; T=g.random(n)*(s.T+3)-3; s.sim.add(n,t0=T,life=3.5+0*T,x=box[0]+g.random(n)*(box[1]-box[0]),y=box[2]+g.random(n)*(box[3]-box[2]),z=box[4]+g.random(n)*(box[5]-box[4]),vx=g.normal(size=n)*1.2,vy=g.normal(size=n)*1.2,vz=g.normal(size=n)*.6,drag=.25,rise=.35,s0=.022,s1=.022,a=1.,kind=2,r=6.,g=1.7,b=.25)

def ramp(S,K):
    """Time that slows and comes back without a jolt. K: (film time, speed)."""
    t=np.arange(-2.,S.T+3.,1/240.); kt=[k[0] for k in K]; i=np.clip(np.searchsorted(kt,t,side='right')-1,0,len(K)-2); u=np.clip((t-np.array(kt)[i])/(np.array(kt)[i+1]-np.array(kt)[i]),0,1); u=u*u*(3-2*u); v=np.array([k[1] for k in K]); sp=v[i]*(1-u)+v[i+1]*u; w=np.cumsum(sp)/240.; w-=np.interp(0,t,w); S.clock=lambda q:float(np.interp(q,t,w)); S.Tw=S.clock(S.T); return S.clock
def wramp(S,K):
    """The same, told in the time of the world: K (world time, speed). Gives film(world time)."""
    w=np.arange(-2.,S.T+6.,1/480.); kt=np.array([k[0] for k in K]); v=np.array([k[1] for k in K]); i=np.clip(np.searchsorted(kt,w,side='right')-1,0,len(K)-2); u=np.clip((w-kt[i])/(kt[i+1]-kt[i]),0,1); u=u*u*(3-2*u); sp=v[i]*(1-u)+v[i+1]*u; t=np.cumsum(1/sp)/480.; t-=np.interp(0,w,t); S.clock=lambda q:float(np.interp(q,t,w)); S.Tw=S.clock(S.T); return lambda x:float(np.interp(x,w,t))
class Ground:
    """Height of the land for feet: flat on each block, a short ramp at the steps."""
    def __init__(s,L): s.h=L.h; s.x0=L.x0; s.y0=L.y0
    def __call__(s,x,y):
        x=np.asarray(x,float); y=np.asarray(y,float); u=x-.5-s.x0; v=y-.5-s.y0; i=np.floor(u).astype(int); j=np.floor(v).astype(int); a=M.sm(.32,.68,u-i); b=M.sm(.32,.68,v-j); n,m=s.h.shape; h=lambda p,q:s.h[np.clip(p,0,n-1),np.clip(q,0,m-1)]
        return 1+(h(i,j)*(1-a)+h(i+1,j)*a)*(1-b)+(h(i,j+1)*(1-a)+h(i+1,j+1)*a)*b
# ==================================================================== building in Blender
def seen(S,b,T,G):
    """Is that being in front of the lens at some time?"""
    if getattr(b,'always',False): return True
    ts=np.linspace(0,S.T,9)
    try: P=np.array([b.c(t) if hasattr(b,'c') else [*b.xy(np.array([S.clock(t)-.01,S.clock(t)]))[1][:2],0] for t in ts],float)
    except Exception: return True
    if not hasattr(b,'c'): P[:,2]=G(P[:,0],P[:,1])+1
    for t,p in zip(ts,P):
        m,fov=camera_at(S,t); d=(p-m[:3,3])@m[:3,:3]; z=-d[2]; r=(9 if hasattr(b,'c') else 2.5)*b.scale+3
        if np.linalg.norm(d)<r+3: return True
        if z>0 and abs(d[0])<z*math.tan(math.radians(fov/2))*1.08+r and abs(d[1])<z*math.tan(math.radians(fov/2))*.56+r+3: return True
    return False
def build(n,scale,spp,frames):
    import bpy, scene as SC, betes as Z, vivants as V, plans
    from mathutils import Matrix,Quaternion,Vector
    SC.FPS=FPS; sc=SC.reset((RES[0]*scale//100//2*2,RES[1]*scale//100//2*2),spp); f0,f1=min(frames),max(frames); S=Shot(n); SC.sky_group(); plans.PLANS[n][1](S); SC.world(1.); sun=SC.sun(7.); SC.fill(); G=S.G=Ground(S.L); tw=lambda f:S.clock(f/FPS)
    B.atlas(W+'atlas'); P,U,BR,K=S.L.mesh(); mat=SC.block_material(W+'atlas',0,0); SC.quads('terre',P,U,mat,burn=BR,kind=K)
    t=time.time(); fr=sorted(set(q for f in frames for q in (f-1,f,f+1))); TW=np.array([tw(f) for f in fr]); T=np.arange(-.7,S.Tw+.4,1/60.); k=0
    for b in S.beings:
        if not seen(S,b,T,G): continue
        k+=1; Q,P=b.solve(T,G); V.write(b,T,fr,Q,P,TW); b.Tw,b.Qw,b.Pw=T,Q,P
        if not getattr(b,'keep',False): b.Qw=b.Pw=None
    print('beings',k,'/',len(S.beings),round(time.time()-t,1),flush=True)
    S.crowd.ready(fr,TW,G,SC); S.tick.append(S.crowd.tick)
    if getattr(S,'troops',None): S.troops.ready(fr,TW,G,SC); S.tick.append(S.troops.tick)
    for f in S.late: f(S)     # fire that needs a mouth: once the bodies are known
    cams_=[S.cam(q*S.T/4) for q in range(5)]
    for t_,x_,y_,z_ in S.hits:
        if -.3<t_<S.Tw+.1:
            r_=min(math.hypot(x_-c_[0],y_-c_[1]) for c_ in cams_)
            if r_<70: plans.sparks(S,t_,x_,y_,float(G(x_,y_))+z_,int((12+14*S.g.random())*(1 if r_<25 else .5)),3.4)
    debris(S,SC,mat,f0,f1)
    for f in S.fx: f(SC,fr,TW)
    A=np.arange(f0-1,f1+2)
    for i,(pos,en,col,r) in enumerate(S.lights):
        l=bpy.data.lights.new('feu','POINT'); l.color=col; l.shadow_soft_size=r; o=bpy.data.objects.new('feu',l); bpy.context.collection.objects.link(o)
        for f in A: l.energy=max(0.,float(en(tw(f)))); l.keyframe_insert('energy',frame=int(f)); o.location=pos(tw(f)); o.keyframe_insert('location',frame=int(f))
    for m in bpy.data.materials:
        for nd in (m.node_tree.nodes if m.use_nodes else ()):
            if nd.label=='temps':
                try: nd.outputs[0].driver_remove('default_value')
                except Exception: pass
                for f in A: nd.outputs[0].default_value=tw(f); nd.outputs[0].keyframe_insert('default_value',frame=int(f))
                an=m.node_tree.animation_data
                for fc in an.action.layers[0].strips[0].channelbags[0].fcurves: fc.keyframe_points.foreach_set('interpolation',np.ones(len(fc.keyframe_points),np.int32))
    if S.dark:
        bg=[x for x in sc.world.node_tree.nodes if x.type=='BACKGROUND'][0].inputs[1]
        for f in A: d=S.dark(tw(f)); sun.data.energy=7*d; sun.data.keyframe_insert('energy',frame=int(f)); bg.default_value=.45+.55*d; bg.keyframe_insert('default_value',frame=int(f))
    cam=SC.camera(); prev=None
    if S.focus: cam.data.dof.use_dof=True; cam.data.dof.aperture_fstop=S.focus[1]
    for f in A:
        m,fov=camera_at(S,f/FPS); cam.location=m[:3,3]; q=Matrix(m[:3,:3]).to_quaternion()
        if prev is not None and prev.dot(q)<0: q=-q
        prev=q; cam.rotation_quaternion=q; cam.data.angle=math.radians(fov); cam.keyframe_insert('location',frame=int(f)); cam.keyframe_insert('rotation_quaternion',frame=int(f)); cam.data.keyframe_insert('lens',frame=int(f))
        if S.focus: cam.data.dof.focus_distance=S.focus[0](f/FPS); cam.data.dof.keyframe_insert('focus_distance',frame=int(f))
    return S,sc
def camera_at(S,t):
    a,b=np.array(S.cam(t),float),np.array(S.to(t),float); k=S.shake(t); a=a+np.array([wob(t,1,3.1),wob(t,2,3.7),wob(t,3,4.3)])*k*.10; d=b-a; d/=np.linalg.norm(d); r=np.cross(d,(0,0,1)); r/=np.linalg.norm(r); u=np.cross(r,d)
    ax,ay,az=[math.radians(wob(t,q,w)*k*g) for q,w,g in ((5,7.3,1.15),(6,8.1,1.15),(7,5.9,1.5))]; d=d+r*ax+u*ay; d/=np.linalg.norm(d); r=np.cross(d,(0,0,1)); r/=np.linalg.norm(r); u=np.cross(r,d); r,u=r*math.cos(az)+u*math.sin(az),u*math.cos(az)-r*math.sin(az)
    M=np.eye(4); M[:3,0]=r;M[:3,1]=u;M[:3,2]=-d;M[:3,3]=a; return M,S.fov(t)
def debris(S,SC,mat,f0,f1):
    import bpy
    from mathutils import Quaternion,Vector
    if not S.debris: return
    g=np.random.default_rng(3); L=S.L; tab={}; F=[(q,f) for (_,f,q) in [((0,0,1),0,[(0,0,1),(1,0,1),(1,1,1),(0,1,1)]),((0,0,-1),2,[(0,1,0),(1,1,0),(1,0,0),(0,0,0)]),((1,0,0),1,[(1,0,0),(1,1,0),(1,1,1),(1,0,1)]),((-1,0,0),1,[(0,1,0),(0,0,0),(0,0,1),(0,1,1)]),((0,1,0),1,[(1,1,0),(0,1,0),(0,1,1),(1,1,1)]),((0,-1,0),1,[(0,0,0),(1,0,0),(1,0,1),(0,0,1)])]]
    co=bpy.context.collection; fr=np.arange(f0-2,f1+3); T=np.array([S.clock(f/FPS) for f in fr])
    def cube(b,t):
        key=(b,round(t*8)/8)
        if key not in tab:
            n=B.NAMES[b]; o=SC.quads('motte',np.array([q for q,_ in F],float)-.5,B.uv(np.array([B.TI[B.B[n][f]] for _,f in F])),mat,burn=np.full(6,key[1]+.05),kind=np.full(6,-1.)); tab[key]=o.data; bpy.data.objects.remove(o)
        return tab[key]
    def key(o,path,X,cst=False):
        X=np.asarray(X,np.float32); ad=o.animation_data_create()
        if not ad.action: ac=bpy.data.actions.new('m'); sl=ac.slots.new('OBJECT','m'); ac.layers.new('l').strips.new(type='KEYFRAME').channelbag(sl,ensure=True); ad.action=ac; ad.action_slot=sl
        bag=ad.action.layers[0].strips[0].channelbags[0]; c=np.empty(len(fr)*2,np.float32); c[0::2]=fr
        for i in range(X.shape[1]): q=bag.fcurves.new(path,index=i); q.keyframe_points.add(len(fr)); c[1::2]=X[:,i]; q.keyframe_points.foreach_set('co',c); q.keyframe_points.foreach_set('interpolation',np.full(len(fr),0 if cst else 1,np.int32)); q.update()
    n=0; TT=np.arange(0,8,1/120.)
    for num,(x,y,z,b,t0,cx,cy,near) in enumerate(S.debris):
        g=np.random.default_rng([3,num])       # the same flight whatever piece of the shot is being rendered
        if t0>T[-1]+.1: # not yet: a still cube
            o=bpy.data.objects.new('m',cube(b,t0)); co.objects.link(o); o.location=(x+.5,y+.5,z+.5); continue
        c=np.array([x+.5,y+.5,z+.5]); out=np.array([c[0]-cx,c[1]-cy]); out=out/(np.linalg.norm(out)+.3); u_=g.random(); parts=[(c,.8)] if u_<.05 else [(c+np.array(q)*.25,.20+.26*g.random()) for q in ((-1,-1,1),(1,-1,-1),(-1,1,-1),(1,1,1),(1,-1,1))[:int(1+4*g.random())]]
        if parts[0][1]!=1.:
            o=bpy.data.objects.new('m',cube(b,t0)); co.objects.link(o); o.location=c; key(o,'scale',np.repeat((T<t0).astype(float)[:,None],3,1),True)
        for p,s in parts:
            o=bpy.data.objects.new('m',cube(b,t0)); co.objects.link(o); o.rotation_mode='QUATERNION'; sp=(3+9*g.random())*(1.25-min(1,max(0,near))); v=np.array([out[0]*sp+g.normal()*2,out[1]*sp+g.normal()*2-1,7+9*g.random()])*(1.15 if s<1 else .9); ax=g.normal(size=3); ax/=np.linalg.norm(ax); w=(g.random()*9+3)
            fly=lambda u:np.stack([p[0]+v[0]*(1-np.exp(-.45*u))/.45,p[1]+v[1]*(1-np.exp(-.45*u))/.45,p[2]+v[2]*u-9*u*u],1)
            Y=fly(TT); low=(Y[:,2]<S.ground(Y[:,0],Y[:,1])+s*.42)&(TT>.12); ul=TT[int(np.argmax(low))] if low.any() else 8.
            u=np.clip(T-t0,0,ul); X=fly(u); a=w*u; Q=np.concatenate([np.cos(a/2)[:,None],ax[None]*np.sin(a/2)[:,None]],1); key(o,'location',X); key(o,'rotation_quaternion',Q)
            key(o,'scale',np.repeat(((T>=t0).astype(float) if s<1 else np.ones(len(T)))[:,None]*s,3,1),True); n+=1
    print('debris',len(S.debris),n)
def meta(S,frames):
    """What the painter needs, without Blender."""
    S.sim.done(); C={}; tw=lambda f:S.clock(f/FPS); L=[]
    for f in frames:
        m,fov=camera_at(S,f/FPS); m1,_=camera_at(S,(f+.5)/FPS); dt=max(1e-4,tw(f+.5)-tw(f)); C[f]=(m,fov,(m1[:3,3]-m[:3,3])/dt,tw(f),dt)
    LT={f:[(np.array(p(tw(f)),float),max(0.,float(e(tw(f)))),c) for p,e,c,_ in S.lights] for f in frames}; D={f:(S.dark(tw(f)) if S.dark else 1.) for f in frames}
    return dict(sim=S.sim.A,cam=C,lights=LT,dark=D)
if __name__=='__main__':
    n,a,b,st,scale,spp=[int(v) for v in sys.argv[1:7]]; out=sys.argv[7]; os.makedirs(out,exist_ok=True)
    sys.modules['plateau']=sys.modules['__main__']
    import bpy, plans
    LEN.update({k:v[0] for k,v in plans.PLANS.items()}); b=min(b,int(round(LEN[n]*FPS))-1); frames=list(range(a,b+1,st)); t=time.time()
    S,sc=build(n,scale,spp,frames); pickle.dump(meta(S,frames),open(out+'/s%02d_%04d.pkl'%(n,a),'wb')); print('built',round(time.time()-t,1),flush=True)
    for f in frames:
        p=out+'/s%02d_%04d.exr'%(n,f)
        if os.path.exists(p): continue
        t=time.time(); sc.frame_set(f); t1=time.time(); [h(f) for h in S.tick]; t1=time.time()-t1; sc.render.filepath=p; bpy.ops.render.render(write_still=True); print('image',f,round(time.time()-t,1),round(t1,2),flush=True)
