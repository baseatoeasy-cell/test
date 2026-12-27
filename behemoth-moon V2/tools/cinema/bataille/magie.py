"""Things made for the film: arrows, chains of light, columns of fire from the sky, the great sweep of the Chief."""
import bpy,math,numpy as np,anim as M,blocs as B
MAT={}
def glow(SC,name,col,strength=6.,opaque=False,rim=False):
    if name in MAT: return MAT[name]
    m=bpy.data.materials.new(name); m.use_nodes=True; t=m.node_tree; t.nodes.clear(); n=SC.N(t); info=n('ShaderNodeObjectInfo'); a=n('ShaderNodeAttribute',attribute_name='a').outputs[2]; em=n('ShaderNodeEmission',{0:(*col,1.),1:strength}); al=n.m('MULTIPLY',info.outputs['Alpha'],a); al=n.m('MULTIPLY',al,n.m('MULTIPLY_ADD',n.m('POWER',n('ShaderNodeLayerWeight',{0:.5}).outputs[1],2.2),.92,.08)) if rim else al; tr=n('ShaderNodeBsdfTransparent'); s=n('ShaderNodeMixShader',{0:1. if opaque else al,1:tr.outputs[0],2:em.outputs[0]}); o=n('ShaderNodeOutputMaterial'); t.links.new(s.outputs[0],o.inputs[0]); m.cycles.emission_sampling='NONE'; MAT[name]=m; return m
def mesh(SC,name,Q,mat,a=None):
    """Q (n,4,3); a (n,) strength per face."""
    Q=np.asarray(Q,np.float32); o=SC.quads(name,Q,np.zeros((len(Q),4,2),np.float32),mat,a=np.ones(len(Q)) if a is None else np.asarray(a,float)); return o
def box(x0,x1,y0,y1,z0,z1): p=lambda x,y,z:(x,y,z); return [[p(x0,y0,z1),p(x1,y0,z1),p(x1,y1,z1),p(x0,y1,z1)],[p(x0,y1,z0),p(x1,y1,z0),p(x1,y0,z0),p(x0,y0,z0)],[p(x1,y0,z0),p(x1,y1,z0),p(x1,y1,z1),p(x1,y0,z1)],[p(x0,y1,z0),p(x0,y0,z0),p(x0,y0,z1),p(x0,y1,z1)],[p(x1,y1,z0),p(x0,y1,z0),p(x0,y1,z1),p(x1,y1,z1)],[p(x0,y0,z0),p(x1,y0,z0),p(x1,y0,z1),p(x0,y0,z1)]]
def keys(o,path,fr,X):
    X=np.asarray(X,np.float32); X=X[:,None] if X.ndim==1 else X; ad=o.animation_data_create()
    if not ad.action: ac=bpy.data.actions.new('m'); sl=ac.slots.new('OBJECT','m'); ac.layers.new('l').strips.new(type='KEYFRAME').channelbag(sl,ensure=True); ad.action=ac; ad.action_slot=sl
    bag=ad.action.layers[0].strips[0].channelbags[0]; c=np.empty(len(fr)*2,np.float32); c[0::2]=fr
    for i in range(X.shape[1]): q=bag.fcurves.new(path,index=i); q.keyframe_points.add(len(fr)); c[1::2]=X[:,i]; q.keyframe_points.foreach_set('co',c); q.keyframe_points.foreach_set('interpolation',np.ones(len(fr),np.int32)); q.update()
def alpha(o,fr,a): a=np.asarray(a,float); keys(o,'color',fr,np.stack([np.ones(len(a))]*3+[a],1))
def copy(o): c=o.copy(); c.animation_data_clear(); bpy.context.collection.objects.link(c); return c
def along(d):
    """Turns that take +y on the direction d."""
    return M.cont(M.qmin(np.broadcast_to(np.array([0,1.,0]),d.shape),d))
def arrows(S,L,col=(.25,1.,.72),name='fleche',spark=(.7,4.6,3.)):
    """L: (t0, from, to, speed, arc). They fly, land, stay; with a sixth word, they are gone when they arrive."""
    g=S.g
    for t0,a,b,v,arc,*gone in L:
        a,b=np.array(a,float),np.array(b,float); D=np.linalg.norm(b-a)/v; n=9; u=g.random(n); p=a+(b-a)*u[:,None]; p[:,2]+=4*arc*u*(1-u); S.sim.add(n,t0=t0+u*D,life=.25+.25*g.random(n),x=p[:,0],y=p[:,1],z=p[:,2],vx=(b-a)[0]/D*.12,vy=(b-a)[1]/D*.12,vz=0.,drag=1.,rise=-.6,s0=.03,s1=.008,a=.9,kind=2,r=spark[0],g=spark[1],b=spark[2])
    def f(SC,fr,TW):
        m=glow(SC,name,col,4.5,True); first=None
        for t0,a,b,v,arc,*gone in L:
            a,b=np.array(a,float),np.array(b,float); D=np.linalg.norm(b-a)/v; u=np.clip((TW-t0)/D,0,1); p=a+(b-a)*u[:,None]; p[:,2]+=4*arc*u*(1-u); d=np.repeat((b-a)[None],len(u),0); d[:,2]+=4*arc*(1-2*u)
            if first is None: first=mesh(SC,'fleche',box(-.012,.012,-.42,.30,-.012,.012)+box(-.03,.03,.30,.40,-.03,.03),m); o=first
            else: o=copy(first)
            keys(o,'location',fr,p); o.rotation_mode='QUATERNION'; keys(o,'rotation_quaternion',fr,along(d)); keys(o,'scale',fr,np.repeat(((TW>=t0)&((TW<t0+D+.02) if gone else True)).astype(float)[:,None],3,1))
    S.fx.append(f)
def chains(S,L,col=(1.,.10,.04),size=.26,strength=5.):
    """L: (points(T)->(n,k,3) of the curve in time, reveal(T) 0..1, alpha(T)). Links of light along a living curve."""
    def f(SC,fr,TW):
        m=glow(SC,'chaine',col,strength); s=size; link=box(-s*.5,-s*.3,-s,s,-.05,.05)+box(s*.3,s*.5,-s,s,-.05,.05)+box(-s*.5,s*.5,-s,-s*.78,-.05,.05)+box(-s*.5,s*.5,s*.78,s,-.05,.05); first=None
        for pts,rev,al in L:
            C=pts(TW); n=C.shape[1]; R=rev(TW); A=al(TW); d=np.gradient(C,axis=1)
            for k in range(n):
                if first is None: first=mesh(SC,'maillon',link,m); o=first
                else: o=copy(first)
                q=along(d[:,k]); tw=M.qaxis((0,1,0),np.full(len(TW),(k%2)*math.pi/2)+TW*.8); keys(o,'location',fr,C[:,k]); o.rotation_mode='QUATERNION'; keys(o,'rotation_quaternion',fr,M.cont(M.qm(q,tw))); alpha(o,fr,A*M.sm(k/n-.02,k/n+.02,R)); on=(R>k/n-.03).astype(float); keys(o,'scale',fr,np.repeat((on*np.maximum(1,1+1.2*np.exp(-((R-k/n)/.05)**2)))[:,None],3,1))
    S.fx.append(f)
def pillar(S,x,y,t0,life=.9,r=1.1,H=60.,col=(1.,.22,.05),strength=9.,a=.85):
    """A column that falls from the sky."""
    z0=float(S.L.z(x,y))-1
    def f(SC,fr,TW):
        u=(TW-t0)/life
        for k,(q,st) in enumerate(((1.,.35),(.45,1.))):
            m=glow(SC,'colonne%d'%k,col if k==0 else (1.,.62,.30),strength*st); an=np.linspace(0,2*math.pi,13); Q=[[(math.cos(a),math.sin(a),0),(math.cos(b),math.sin(b),0),(math.cos(b),math.sin(b),1),(math.cos(a),math.sin(a),1)] for a,b in zip(an[:-1],an[1:])]; o=mesh(SC,'colonne',Q,m); w=r*q*(M.sm(0,.10,u)*(1-M.sm(.35,1.,u))+.02); drop=1-M.sm(-.22,0.,u); keys(o,'location',fr,np.stack([np.full(len(u),x),np.full(len(u),y),z0+H*drop],1)); keys(o,'scale',fr,np.stack([np.where(u<0,r*q*.35,w),np.where(u<0,r*q*.35,w),np.full(len(u),H)],1)); alpha(o,fr,np.where(u<-.22,0,np.where(u<0,.8*a,a*(1-M.sm(.3,1.,u)))*(1 if a>.3 else .5+.5*k)))
    S.fx.append(f)
def sweep(S,x,y,z,t0,a0,a1,r0=2.2,r1=17.,grow=.62,dur=.16,h=.55,col=(1.,.07,.03),strength=4.2,life=.85,tilt=0.):
    """The great cut: a crescent that opens from angle a0 to a1 (degrees) then runs outwards."""
    def f(SC,fr,TW):
        n=56; A=np.radians(np.linspace(a0,a1,n+1))
        for k,(w,hh,st,cc) in enumerate(((.16,1.,1.,col),(.05,.26,1.1,(1.,.42,.22)))):
            m=glow(SC,'taille%d'%k,cc,strength*st); Q=[];al=[]
            for i in range(n):
                p=(i+.5)/n; e=math.sin(math.pi*min(1,p*1.02))**.6; c0,s0,c1,s1=math.cos(A[i]),math.sin(A[i]),math.cos(A[i+1]),math.sin(A[i+1]); wi=w*e; hi=h*hh*e
                for ri in (1.,1-wi): Q.append([(c0*ri,s0*ri,-hi),(c1*ri,s1*ri,-hi),(c1*ri,s1*ri,hi),(c0*ri,s0*ri,hi)]); al.append(p)
                Q.append([(c0*(1-wi*2.2),s0*(1-wi*2.2),0),(c1*(1-wi*2.2),s1*(1-wi*2.2),0),(c1,s1,0),(c0,s0,0)]); al.append(p)
            for part in range(7):       # it opens piece by piece, as the blade passes
                sel=[i for i,p in enumerate(al) if part/7<=p<(part+1)/7]; o=mesh(SC,'taille',[Q[i] for i in sel],m); tb=t0+dur*part/7; u=np.maximum(TW-t0-dur*.6,0)/grow; R=r0+(r1-r0)*(1-(1-np.clip(u,0,1))**2.); keys(o,'location',fr,np.tile([x,y,z],(len(TW),1))); keys(o,'scale',fr,np.stack([R,R,np.full(len(TW),1.)*(1+.5*np.clip(u,0,1))],1)); o.rotation_euler=(tilt,0,0); alpha(o,fr,M.sm(tb,tb+.03,TW)*(1-M.sm(t0+life*.45,t0+life,TW)))
    S.fx.append(f)
def slash(S,x,y,z,t0,a0,a1,r0=3.,r1=16.,grow=.6,dur=.14,tilt=0.,col=(1.,.045,.02),strength=5.,life=.8,g=None,front=180.):
    """What the great blade lets go: a thin crescent of blood-light that leaves the edge and runs through the ranks. Gives the law r -> delay."""
    from plateau import k01
    ca,sa=math.cos(math.radians(front)),math.sin(math.radians(front)); TL=math.radians(tilt); law=lambda r:dur*.6+grow*(1-np.sqrt(np.clip(1-(np.asarray(r,float)-r0)/(r1-r0),0,1))); Rt=lambda T:r0+(r1-r0)*(1-(1-np.clip((T-t0-dur*.6)/grow,0,1))**2.)
    def lift(a,R): return R*math.sin(math.radians(a-front))*math.tan(TL)      # one end high, the other low
    def f(SC,fr,TW):
        n=72; A=np.linspace(a0,a1,n+1)
        for k,(w,h,st,cc,off) in enumerate(((.13,.035,.8,col,0.),(.022,.040,1.35,(1.,.34,.18),0.),(.26,.012,.35,col,-.05))):
            m=glow(SC,'entaille%d'%k,cc,strength*st); Q=[];al=[]
            for i in range(n):
                p=(i+.5)/n; e=math.sin(math.pi*min(1,p*1.01))**.55; wi=w*e; hi=h*e+.004; o=[]
                for a in (A[i],A[i+1]):
                    c,s=math.cos(math.radians(a)),math.sin(math.radians(a)); zz=lift(a,1.)*.5; o.append((c,s,zz))
                (c0,s0,z0),(c1,s1,z1)=o; R=1+off; I=1+off-wi
                Q+=[[(c0*R,s0*R,z0-hi),(c1*R,s1*R,z1-hi),(c1*R,s1*R,z1+hi),(c0*R,s0*R,z0+hi)],[(c0*I,s0*I,z0),(c1*I,s1*I,z1),(c1*R,s1*R,z1+hi),(c0*R,s0*R,z0+hi)],[(c0*I,s0*I,z0),(c1*I,s1*I,z1),(c1*R,s1*R,z1-hi),(c0*R,s0*R,z0-hi)]]; al+=[p]*3
            for part in range(9):
                sel=[i for i,p in enumerate(al) if part/9<=p<(part+1)/9]; o=mesh(SC,'entaille',[Q[i] for i in sel],m); tb=t0+dur*part/9; R=Rt(TW); keys(o,'location',fr,np.tile([x,y,z],(len(TW),1))); keys(o,'scale',fr,np.stack([R,R,np.minimum(R,r0*1.6)],1)); alpha(o,fr,M.sm(tb,tb+.025,TW)*(1-M.sm(t0+life*.55,t0+life,TW)))
    S.fx.append(f); g=S.g; T=np.linspace(t0+dur*.3,t0+dur*.6+grow*.95,26); lo,hi=min(a0,a1),max(a0,a1); zg=float(S.L.z(x,y))
    for t in T:
        R=float(Rt(np.array([t]))[0]); v=2*(r1-r0)/grow*(1-np.clip((t-t0-dur*.6)/grow,0,1)); m=int(16+R*2.2); a=np.radians(lo+(hi-lo)*g.random(m)); c,s=np.cos(a),np.sin(a); h=np.array([lift(math.degrees(q),min(R,r0*1.6))*.5 for q in a]); px,py=x+c*R,y+s*R
        S.sim.add(m,t0=t+g.random(m)*.02,life=.35+.55*g.random(m),x=px,y=py,z=z+h+g.normal(size=m)*.15,vx=c*v*.5+g.normal(size=m)*2,vy=s*v*.5+g.normal(size=m)*2,vz=g.normal(size=m)*2+1.5,drag=1.6,rise=-1.,s0=.05,s1=.015,a=1.,kind=2,r=13.,g=1.7,b=.6)
        q=m//2; S.sim.add(q,t0=t,life=.22+.22*g.random(q),x=px[:q],y=py[:q],z=z+h[:q],vx=c[:q]*v*.35,vy=s[:q]*v*.35,vz=1.+g.random(q),drag=2.,rise=2.,s0=.14,s1=.55+.35*g.random(q),heat=.55,a=.38,kind=0)
        q=m//2; S.sim.add(q,t0=t,life=.6+.6*g.random(q),x=px[:q],y=py[:q],z=zg+.2,vx=c[:q]*v*.55,vy=s[:q]*v*.55,vz=1.5+3*g.random(q),drag=2.4,rise=.5,s0=.3,s1=1.1+.7*g.random(q),a=.15,kind=1,r=.17,g=.12,b=.10)
    return law
def orb(S,pos,rad,t0,t1,col=(1.,.12,.04),strength=8.,name='orbe'):
    """A ball of light (blocky, like the rest). pos(T)->(n,3), rad(T)."""
    def f(SC,fr,TW):
        m=glow(SC,name,col,strength); Q=[]
        for i in range(-3,4):
            for j in range(-3,4):
                for k in range(-3,4):
                    if i*i+j*j+k*k<=10.5 and i*i+j*j+k*k>5.5: Q+=box((i-.5)/3.5,(i+.5)/3.5,(j-.5)/3.5,(j+.5)/3.5,(k-.5)/3.5,(k+.5)/3.5)
        o=mesh(SC,name,Q,m); keys(o,'location',fr,pos(TW)); r=rad(TW)*((TW>=t0)&(TW<=t1)); keys(o,'scale',fr,np.repeat(np.maximum(r,1e-4)[:,None],3,1)); o.rotation_mode='QUATERNION'; keys(o,'rotation_quaternion',fr,M.qaxis((.3,.5,1.),TW*2.)); alpha(o,fr,np.ones(len(TW)))
    S.fx.append(f)

def keep(S,x,y,r=6.): pass
def seal(S,pos,r,t0,t1,flat=True,yaw=0.,col=(1.,.10,.04),strength=5.,spin=.6,name='sceau',a=.9):
    """A blood seal: two broken rings and runes, that write themselves then turn. pos(T)->(n,3) or a point."""
    def f(SC,fr,TW):
        m=glow(SC,name,col,strength); g=np.random.default_rng(int(abs(r)*100)+7)
        def ring(q0,q1,gaps,n=48): 
            Q=[]
            for i in range(n):
                if gaps(i): continue
                a0,a1=2*math.pi*i/n,2*math.pi*(i+1)/n; Q.append([(math.cos(a0)*q0,math.sin(a0)*q0,0),(math.cos(a1)*q0,math.sin(a1)*q0,0),(math.cos(a1)*q1,math.sin(a1)*q1,0),(math.cos(a0)*q1,math.sin(a0)*q1,0)])
            return Q
        A=ring(.93,1.,lambda i:i%12==11)+ring(.60,.64,lambda i:i%6==5)
        for i in range(12):        # runes between the rings
            c,s=math.cos(i*math.pi/6),math.sin(i*math.pi/6)
            for q in range(4):
                u,v,w,h=.70+.13*g.random(),(g.random()-.5)*.20,.02+.10*g.random()*(q%2),.02+.10*g.random()*((q+1)%2); A.append([(c*(u+x)-s*(v+y),s*(u+x)+c*(v+y),0) for x,y in ((0,0),(w+.02,0),(w+.02,h+.02),(0,h+.02))])
        B=[]
        for k in range(2):         # a square star inside
            for i in range(4):
                a0=math.pi/2*i+k*math.pi/4; p=np.array([math.cos(a0),math.sin(a0)])*.58; q=np.array([math.cos(a0+math.pi/2),math.sin(a0+math.pi/2)])*.58; d=(q-p)/np.linalg.norm(q-p); e=np.array([-d[1],d[0]])*.018; B.append([(*(p-e),0),(*(q-e),0),(*(q+e),0),(*(p+e),0)])
        P=pos(TW) if callable(pos) else np.tile(np.array(pos,float),(len(TW),1)); u=M.sm(t0,t0+.45,TW)*(1-M.sm(t1-.35,t1,TW)); base=np.array([1.,0,0,0]) if flat else M.qm(M.qaxis((0,0,1),math.radians(yaw)),M.qaxis((1,0,0),math.pi/2))
        for Q,sp in ((A,spin),(B,-spin*1.4)):
            o=mesh(SC,name,Q,m); o.rotation_mode='QUATERNION'; keys(o,'location',fr,P); keys(o,'rotation_quaternion',fr,M.cont(M.qm(np.broadcast_to(base,(len(TW),4)),M.qaxis((0,0,1),TW*sp+(1-M.sm(t0,t0+.6,TW))*2.)))); keys(o,'scale',fr,np.repeat((r*(.55+.45*M.sm(t0,t0+.5,TW))*(u>.001)+1e-4)[:,None],3,1)); alpha(o,fr,a*u)
    S.fx.append(f)
def beam(S,A,B,t0,t1,w=.16,col=(.25,1.,.75),strength=7.,name='rai',sparks_=True,core=(.8,1.,.95)):
    """A ray from A(T) to B(T) (n,3)."""
    def f(SC,fr,TW):
        a,b=np.asarray(A(TW),float),np.asarray(B(TW),float); d=b-a; L=np.linalg.norm(d,axis=1); q=along(d/(L[:,None]+1e-9)); on=M.sm(t0,t0+.10,TW)*(1-M.sm(t1-.12,t1,TW)); fl=1+.22*np.sin(TW*61)+.12*np.sin(TW*97+1)
        for k,(ww,c,st,al) in enumerate(((1.,col,1.,.45),(.42,core,1.5,1.))):
            m=glow(SC,name+str(k),c,strength*st); o=mesh(SC,name,box(-.5,.5,0,1,-.5,.5),m); o.rotation_mode='QUATERNION'; keys(o,'location',fr,a); keys(o,'rotation_quaternion',fr,M.cont(M.qm(q,M.qaxis((0,1,0),TW*7)))); keys(o,'scale',fr,np.stack([w*ww*on*fl+1e-4,L*M.sm(t0,t0+.12,TW)+1e-3,w*ww*on*fl+1e-4],1)); alpha(o,fr,al*on)
    S.fx.append(f)
    if sparks_:
        g=S.g; n=int(130*(t1-t0)); T=t0+(t1-t0)*g.random(n); b=np.array([B(np.array([t]))[0] for t in T]); a=np.array([A(np.array([t]))[0] for t in T]); d=(a-b)/(np.linalg.norm(a-b,axis=1,keepdims=True)+1e-9); v=d*4+g.normal(size=(n,3))*3.4; S.sim.add(n,t0=T,life=.25+.45*g.random(n),x=b[:,0],y=b[:,1],z=b[:,2],vx=v[:,0],vy=v[:,1],vz=v[:,2]+1.5,drag=1.4,rise=-3.,s0=.035,s1=.01,a=1.,kind=2,r=col[0]*9,g=col[1]*7,b=col[2]*7)
def dome(S,x,y,r,t0,t1,col=(.16,.95,.72),strength=1.0,name='dome',hits=(),z=None):
    """A veil of jade over a unit: plates of light, that brighten where it is struck. hits: (t, angle, height 0..1)."""
    z0=float(S.L.z(x,y)) if z is None else z
    def f(SC,fr,TW):
        m=glow(SC,name,col,strength,rim=True); nu,nv=28,8; u=M.sm(t0,t0+.6,TW)*(1-M.sm(t1-.4,t1,TW))
        for i in range(nv):
            Q=[];al=[]
            for j in range(nu):
                e0,e1=math.pi/2*i/nv,math.pi/2*(i+.92)/nv; a0,a1=2*math.pi*(j+(i%2)*.5)/nu,2*math.pi*(j+(i%2)*.5+.94)/nu; Q.append([(math.cos(a)*math.cos(e),math.sin(a)*math.cos(e),math.sin(e)) for a,e in ((a0,e0),(a1,e0),(a1,e1),(a0,e1))]); al.append(.55+.45*((i*7+j*3)%5)/4)
            o=mesh(SC,name,Q,m,al); o.location=(x,y,z0); o.scale=(r,r,r*.62); pulse=.17+.05*np.sin(TW*3-i*.8)+.5*np.exp(-np.maximum(TW-t0-i*.06,0)*5)*(TW>t0+i*.06)
            for t,an,h in hits: pulse=pulse+np.where(TW>=t,.40*np.exp(-(TW-t)*7)*math.exp(-abs(h*nv-i)*1.1),0)
            alpha(o,fr,np.minimum(1,pulse)*M.sm(i*.05,i*.05+.2,u))
    S.fx.append(f)
def shard(S,pos,size,t0,t1,col=(.12,.72,.85),strength=1.7,name='eclat',spin=2.2,point=None):
    """A long crystal, cut in blocks, with a bright heart. pos(T)->(n,3); size(T); point(T)->(n,3) direction."""
    def f(SC,fr,TW):
        p=pos(TW); r=size(TW)*((TW>=t0)&(TW<=t1)); q=M.qaxis((.12,.08,1.),TW*spin)
        if point is not None: q=M.cont(M.qm(M.qmin(np.broadcast_to(np.array([0,0,1.]),p.shape),point(TW)),M.qaxis((0,0,1),TW*spin*3)))
        for nm,c,st,Q in ((name,col,strength,box(-.30,.30,-.30,.30,-.62,.62)+box(-.18,.18,-.18,.18,.62,1.)+box(-.18,.18,-.18,.18,-1.,-.62)),(name+'c',(.45,1.,1.),strength*1.3,box(-.31,-.12,-.31,-.12,-.3,.7)+box(.10,.31,.10,.31,-.7,.2))):
            o=mesh(SC,nm,Q,glow(SC,nm,c,st,True)); o.rotation_mode='QUATERNION'; keys(o,'location',fr,p); keys(o,'rotation_quaternion',fr,q); keys(o,'scale',fr,np.repeat(np.maximum(r,1e-4)[:,None],3,1))
    S.fx.append(f)
def trail(S,get,t0,t1,life=.16,col=(1.,.08,.03),strength=5.,name='sillage',n=22,core=(1.,.55,.30)):
    """The light a blade leaves: get(T)->(root,tip) in the world. Follows every turn of the wrist."""
    def f(SC,fr,TW):
        F=dict(zip(fr,TW)); obs=[]
        for k,(c,st) in enumerate(((col,1.),(core,1.5))):
            m=glow(SC,name+str(k),c,strength*st); o=mesh(SC,name,np.zeros((n*3,4,3)),m,np.repeat((1-np.arange(n)/n)**1.6,3)*np.tile([.35,.7,1.],n)); obs.append(o)
        def tick(fm):
            t=F[fm]; ts=t-np.linspace(0,life,n+1); A,B=get(np.clip(ts,t0,None)); w=float(M.sm(t0,t0+.06,t)*(1-M.sm(t1,t1+life,t)))
            for k,o in enumerate(obs):
                cut=(.35,.60,.82,1.) if k==0 else (.86,.92,.96,1.); L=[A+(B-A)*q for q in cut]; Q=np.stack([np.stack([L[j][:-1],L[j+1][:-1],L[j+1][1:],L[j][1:]],1) for j in range(3)],1).reshape(-1,3); o.data.vertices.foreach_set('co',Q.astype(np.float32).ravel()); o.data.update(); o.color=(1,1,1,.38*w if k==0 else .85*w)
        S.tick.append(tick)
    S.fx.append(f)
def blade(b,bone,a,c):
    """get() for trail: two points of a bone, given in its rest frame at the scale of the model."""
    k=b.sk; i=k.idx[bone]; va=M.qr(M.qc(k.rq[i]),np.array(a,float)-k.rp[i]); vc=M.qr(M.qc(k.rq[i]),np.array(c,float)-k.rp[i])
    def get(T):
        T=np.asarray(T); u=np.clip((T-b.Tw[0])*60,0,len(b.Tw)-1.001); j=u.astype(int); f=(u-j)[:,None]; q=M.nl(b.Qw[j,i],b.Qw[j+1,i],f); p=b.Pw[j,i]*(1-f)+b.Pw[j+1,i]*f; return p+M.qr(q,np.broadcast_to(va*b.scale,p.shape)),p+M.qr(q,np.broadcast_to(vc*b.scale,p.shape))
    return get
def ends(k,bone):
    """The two ends of what hangs on a bone (its long axis), from the mesh at rest: near the hand, then far."""
    import foule
    I,W,R=foule.weights(k); i=k.idx[bone]; m=I[:,0]==i; v=R[0][m]; w=M.qr(k.rq[i],v)+k.rp[i]; c=w.mean(0); u=np.linalg.svd(w-c,full_matrices=False)[2][0]; s=(w-c)@u; a,b=c+u*s.min(),c+u*s.max(); h=k.rp[i]; return (a,b) if np.linalg.norm(a-h)<np.linalg.norm(b-h) else (b,a)
