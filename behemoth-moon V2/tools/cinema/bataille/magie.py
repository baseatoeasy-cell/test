"""Things made for the film: arrows, chains of light, columns of fire from the sky, the great sweep of the Chief."""
import bpy,math,numpy as np,anim as M,blocs as B
MAT={}
def glow(SC,name,col,strength=6.,opaque=False):
    if name in MAT: return MAT[name]
    m=bpy.data.materials.new(name); m.use_nodes=True; t=m.node_tree; t.nodes.clear(); n=SC.N(t); info=n('ShaderNodeObjectInfo'); a=n('ShaderNodeAttribute',attribute_name='a').outputs[2]; em=n('ShaderNodeEmission',{0:(*col,1.),1:strength}); al=n.m('MULTIPLY',info.outputs['Alpha'],a); tr=n('ShaderNodeBsdfTransparent'); s=n('ShaderNodeMixShader',{0:1. if opaque else al,1:tr.outputs[0],2:em.outputs[0]}); o=n('ShaderNodeOutputMaterial'); t.links.new(s.outputs[0],o.inputs[0]); m.cycles.emission_sampling='NONE'; MAT[name]=m; return m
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
def arrows(S,L,col=(.25,1.,.72)):
    """L: (t0, from, to, speed, arc). They fly, land, stay."""
    g=S.g
    for t0,a,b,v,arc in L:
        a,b=np.array(a,float),np.array(b,float); D=np.linalg.norm(b-a)/v; n=9; u=g.random(n); p=a+(b-a)*u[:,None]; p[:,2]+=4*arc*u*(1-u); S.sim.add(n,t0=t0+u*D,life=.25+.25*g.random(n),x=p[:,0],y=p[:,1],z=p[:,2],vx=(b-a)[0]/D*.12,vy=(b-a)[1]/D*.12,vz=0.,drag=1.,rise=-.6,s0=.03,s1=.008,a=.9,kind=2,r=.7,g=4.6,b=3.)
    def f(SC,fr,TW):
        m=glow(SC,'fleche',col,4.5,True); first=None
        for t0,a,b,v,arc in L:
            a,b=np.array(a,float),np.array(b,float); D=np.linalg.norm(b-a)/v; u=np.clip((TW-t0)/D,0,1); p=a+(b-a)*u[:,None]; p[:,2]+=4*arc*u*(1-u); d=np.repeat((b-a)[None],len(u),0); d[:,2]+=4*arc*(1-2*u)
            if first is None: first=mesh(SC,'fleche',box(-.012,.012,-.42,.30,-.012,.012)+box(-.03,.03,.30,.40,-.03,.03),m); o=first
            else: o=copy(first)
            keys(o,'location',fr,p); o.rotation_mode='QUATERNION'; keys(o,'rotation_quaternion',fr,along(d)); keys(o,'scale',fr,np.repeat((TW>=t0).astype(float)[:,None],3,1))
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
