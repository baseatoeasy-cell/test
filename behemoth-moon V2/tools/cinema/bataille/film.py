"""The battle, test phase. python film.py <shot> <first> <last> <step> <scale%> <spp> <outdir>   (frames of the shot, 30 a second)"""
import sys,os,math,pickle,time
import numpy as np
import blocs as B, fx
W=os.path.dirname(os.path.abspath(__file__))+'/'
FPS=30; RES=(1920,896); LEN={1:3.6,2:4.0,3:2.6,4:3.4,5:5.2}
sm=B.sm
def spline(keys):
    K=np.array(keys,float); T=K[:,0]; X=K[:,1:]; n=len(T); M=np.zeros_like(X)
    for i in range(n):
        a,b=max(0,i-1),min(n-1,i+1); M[i]=(X[b]-X[a])/max(1e-6,T[b]-T[a])
    def f(t):
        if t<=T[0]: return X[0]+M[0]*(t-T[0])
        if t>=T[-1]: return X[-1]+M[-1]*(t-T[-1])
        i=int(np.clip(np.searchsorted(T,t,side='right')-1,0,n-2)); h=T[i+1]-T[i]; s=(t-T[i])/h; s2=s*s;s3=s2*s
        return (2*s3-3*s2+1)*X[i]+(s3-2*s2+s)*h*M[i]+(-2*s3+3*s2)*X[i+1]+(s3-s2)*h*M[i+1]
    return f
def wob(t,seed,f=1.): return sum(math.sin(t*f*w+seed*p)*a for w,p,a in ((2.1,1.7,.5),(3.7,2.9,.3),(6.1,4.3,.2)))
class Shot:
    def __init__(s,n):
        s.n=n; s.L=B.battlefield(); s.T=LEN[n]; s.sim=fx.Sim(); s.g=np.random.default_rng(100+n); s.lights=[]; s.debris=[]; s.cast=[]; s.shake=lambda t:0.; s.cam=None; s.fov=lambda t:55.; s.sunk=1.; s.dark=None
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
        x,y,z,t,n=X_; i,T,m=born(.55*density,hold+1.); s.sim.add(m,t0=T+.15,life=2.2+1.6*g.random(m),x=x[i],y=y[i],z=z[i]+1.,vx=g.normal(size=m)*.8,vy=g.normal(size=m)*.8,vz=3+2*g.random(m),drag=.9,rise=2.4,s0=.9,s1=3.2+2.6*g.random(m),a=.34,kind=1,r=.055,g=.05,b=.05)
        i,T,m=born(1.2*density,hold+1.5); s.sim.add(m,t0=T,life=1.2+1.8*g.random(m),x=x[i]+g.random(m)-.5,y=y[i]+g.random(m)-.5,z=z[i]+.2,vx=g.normal(size=m)*1.6,vy=g.normal(size=m)*1.6,vz=4+5*g.random(m),drag=1.1,rise=2.2,s0=.035,s1=.012,a=1.,kind=2,r=9.,g=2.7,b=.4)
    def dust(s,t,x,y,n=60,v=6.,size=2.4,color=(.30,.24,.20),up=2.5,life=1.8,a=.4,ring=0.):
        g=s.g; an=g.random(n)*6.283; sp=v*(.35+.8*g.random(n)); z=s.ground(np.full(n,x),np.full(n,y)); s.sim.add(n,t0=t+g.random(n)*.08,life=life*(.6+.7*g.random(n)),x=x+np.cos(an)*ring,y=y+np.sin(an)*ring,z=z+.2,vx=np.cos(an)*sp,vy=np.sin(an)*sp,vz=up*(.2+g.random(n)),drag=2.2,rise=.5,s0=.35*size/2.4,s1=size*(.6+.7*g.random(n)),a=a,kind=1,r=color[0],g=color[1],b=color[2])
    def ashes(s,box,n=900):
        """Embers and flakes that float over the field."""
        g=s.g; T=g.random(n)*(s.T+3)-3; s.sim.add(n,t0=T,life=3.5+0*T,x=box[0]+g.random(n)*(box[1]-box[0]),y=box[2]+g.random(n)*(box[3]-box[2]),z=box[4]+g.random(n)*(box[5]-box[4]),vx=g.normal(size=n)*1.2,vy=g.normal(size=n)*1.2,vz=g.normal(size=n)*.6,drag=.25,rise=.35,s0=.022,s1=.022,a=1.,kind=2,r=6.,g=1.7,b=.25)
# ==================================================================== choreography
def front(y): return 9*(B.fbm(np.array([y/38.]),np.array([3.3]),5,3)[0]-.5)*2
class Way:
    """Feet on the ground."""
    def __init__(s,S,pos,yaw): s.S=S;s.pos=pos;s.yaw=yaw
    def z(s,x,y):
        L=s.S.L; x0,y0=x-.5,y-.5; i,j=math.floor(x0),math.floor(y0); fx_,fy_=x0-i,y0-j; q=lambda f: float(sm(.3,.7,np.array(f))); fx_,fy_=q(fx_),q(fy_); h=lambda a,b:float(L.h[np.clip(a-L.x0,0,L.h.shape[0]-1),np.clip(b-L.y0,0,L.h.shape[1]-1)])
        return 1+(h(i,j)*(1-fx_)+h(i+1,j)*fx_)*(1-fy_)+(h(i,j+1)*(1-fx_)+h(i+1,j+1)*fx_)*fy_
    def __call__(s,t):
        x,y=s.pos(t) if callable(s.pos) else s.pos; w=s.yaw(t) if callable(s.yaw) else s.yaw; return (x,y,s.z(x,y),w,0,0)
class Blast:
    """Stands, then thrown by the fire."""
    def __init__(s,way,t0,v,up,spin,h=1.05): s.way=way;s.t0=t0;s.v=v;s.up=up;s.spin=spin;s.h=h
    def __call__(s,t):
        x,y,z,w,p,r=s.way(min(t,s.t0)); u=t-s.t0
        if u<=0: return s.way(t)
        e=(1-math.exp(-.7*u))/.7; X,Y=x+s.v[0]*e,y+s.v[1]*e; zz=z+s.up*u-8.5*u*u; g=s.way.z(X,Y); land=max(g,zz); T=(s.up+math.sqrt(s.up**2+34*max(0,z-g+.01)))/17.
        a=s.spin*min(u,T); end=(90 if s.spin>0 else -90)+360*round((s.spin*T-(90 if s.spin>0 else -90))/360) if T>0 else 90; k=float(sm(T*.45,T,np.array(u))); a=a*(1-k)+end*k
        # turned about the waist
        A=math.radians(a); lift=s.h*(1-math.cos(A)); back=s.h*math.sin(A); yw=math.radians(w); fx_,fy_=math.sin(yw),-math.cos(yw)  # forward of a GLB at that yaw
        low=.22+(s.h-.22)*abs(math.cos(A)); cz=max(zz+s.h,g+low); return (X-fx_*(-back)*-1,Y-fy_*(-back)*-1,cz-s.h*math.cos(A),w,a,0)
def flail(S,a,t0,names,seed):
    g=np.random.default_rng(seed)
    for n in names:
        if n not in a.m.bones: continue
        p=g.random(3)*6; am=70 if 'bras' in n else 38
        a.add[n]=lambda t,p=p,am=am:(0,0,0) if t<t0 else (am*float(sm(0,.25,np.array(t-t0)))*math.sin(p[0]+(t-t0)*9)*math.exp(-max(0,t-t0-.6)*2.2),25*math.sin(p[1]+(t-t0)*7)*math.exp(-max(0,t-t0-.6)*2),0)
LIMBS=['brasD','brasG','cuisseD','cuisseG','tibiaD','tibiaG','tete','bras.D','bras.G','cuisse.D','cuisse.G','casque','bras_D','bras_G','cuissard_D','cuissard_G']
class Flight:
    """Heading, pitch and bank from the path itself. glb: faces -Y, wyvern: +Y."""
    def __init__(s,keys,glb=False,bank=1.,nose=0.,roll=None,pitch=None): s.p=spline(keys);s.glb=glb;s.bank=bank;s.nose=nose;s.roll=roll;s.pt=pitch
    def head(s,t):
        d=s.p(t+.06)-s.p(t-.06); return math.degrees(math.atan2(d[1],d[0])),math.degrees(math.atan2(d[2],math.hypot(d[0],d[1])))
    def __call__(s,t):
        x,y,z=s.p(t); h,p=s.head(t); h1,_=s.head(t+.12); h0,_=s.head(t-.12); turn=((h1-h0+180)%360-180)/.24; r=np.clip(-turn*.55*s.bank,-65,65); p=p*.8+s.nose+(s.pt(t) if s.pt else 0)
        if s.roll: r=r+s.roll(t)
        return (x,y,z,h+90,-p,-r) if s.glb else (x,y,z,h-90,p,r)
def cast_line(S,Z,y0,y1,seed=1,near=0.,dens=1.,see=None,burnt=None,reach=1.):
    """The two armies along the border between y0 and y1. burnt(x,y) -> time the fire reaches that place (or 1e6)."""
    g=np.random.default_rng(seed); out=[]
    def add(n,x,y,yaw,plays,move=None,side=0,scale=1.):
        if see is not None and not see(x,y): return
        a=Z.Actor(n,scale); w=Way(S,move if move else (x,y),yaw)
        for p in plays: a.play(*p[:1],p[1],**p[2])
        tb=burnt(x,y) if burnt else 1e6
        if tb<S.T+.5 and tb>-5:
            v=g.random()*4+5; dx=(-1 if side==0 else 1)*(.5+g.random()); w=Blast(w,tb+g.random()*.06,(dx*v,-3-g.random()*7),6+g.random()*5,(1 if g.random()<.5 else -1)*(190+g.random()*240)); flail(S,a,tb,LIMBS,int(g.integers(1e6))); w.hit=tb
        out.append((a,w)); return a
    y=y0; k=0
    while y<y1:
        f=front(y); y+=(1.9+g.random()*.9)/dens; o=g.random()*3; q=g.random(); lp=dict(loop=True)
        e=g.random()*.8-.4
        if q<.38: add('rempart_jade',f-1.0+e,y,90+g.normal()*8,[(-9,'parade' if g.random()<.5 else 'riposte',dict(start=o,loop=True,speed=.9+g.random()*.3))])
        elif q<.78: add('lancier_jade',f-1.35+e,y,90+g.normal()*8,[(-9,'hast',dict(start=o,loop=True,speed=1.1+g.random()*.4))])
        elif q<.90: add('gardien_gantelets',f-1.1+e,y,90+g.normal()*10,[(-9,'crochet' if g.random()<.5 else 'direct',dict(start=o,loop=True))])
        else: add('gardien_espadon',f-1.4+e,y,90+g.normal()*10,[(-9,'triple_taille',dict(start=o,loop=True))])
        q=g.random(); u=y+g.normal()*.3
        if q<.62: add('legionnaire_de_ligne',f+1.0+e,u,-90+g.normal()*10,[(-9,['taille','blocage','coup_ecu','riposte'][g.integers(4)],dict(start=o,loop=True,speed=.9+g.random()*.3))],side=1)
        else: add('briseur_ecarlate',f+1.5+e,u,-90+g.normal()*10,[(-9,['frappe_chargee','double_frappe','taille_courte'][g.integers(3)],dict(start=o,loop=True))],side=1)
        # the ranks behind
        if g.random()<.75*reach:
            d=4+g.random()*2.5; n=['archer_jade','archer_jade','prismiste_jade','lancier_jade'][g.integers(4)]; add(n,f-d,y+g.random(),90+g.normal()*7,[(-9,{'archer_jade':'archerie','prismiste_jade':'eclats','lancier_jade':'repos'}[n],dict(start=o,loop=True))])
        if g.random()<.8*reach:
            d=3.6+g.random()*7; n='legionnaire_de_ligne' if g.random()<.7 else 'briseur_ecarlate'; sp=2.2; add(n,f+d,u+g.random(),-90+g.normal()*9,[(-9,'course',dict(start=o,loop=True))],side=1,move=lambda t,x=f+d,yy=u:(x-sp*max(0,min(t,(x-f-2.2)/sp)),yy))
        k+=1
    return out
# -------------------------------------------------------------------- the shots
def shot1(S,Z):
    """The Vale holds: along the clash, then shadows pass and heads rise."""
    L=S.L; S.ashes((-22,26,-14,50,0,14)); f0=front(-4)
    for a,w in cast_line(S,Z,4.5,58,seed=4,dens=.85): S.cast.append((a,w))
    ytr=lambda t:2.0+0*t
    # close to the lens
    y=-1.2; f=front(y)
    a=Z.Actor('gardien_espadon'); a.play(-1,'fendant',start=.0,speed=1.); a.play(1.0,'triple_taille',start=.35); S.cast.append((a,Way(S,lambda t:(f-1.55+.5*float(sm(.2,.9,np.array(t))),y),78)))
    b=Z.Actor('briseur_ecarlate'); b.play(-1,'frappe_chargee',start=.2); b.play(.75,'impact'); b.play(1.15,'chute',fade=.12); S.cast.append((b,Way(S,lambda t:(f+1.15+1.5*float(sm(.75,1.4,np.array(t))),y+.2),-98)))
    for n,x,yy,yaw,c,st in (('rempart_jade',-1.25,1.6,92,'parade',0),('legionnaire_de_ligne',.95,1.7,-90,'taille',.3),('lancier_jade',-2.3,.6,86,'hast',.4),('lancier_jade',-4.6,2.6,84,'marche',.3),('legionnaire_de_ligne',3.6,-1.4,-84,'course',.1),('legionnaire_de_ligne',4.9,1.2,-92,'course',.4)):
        a=Z.Actor(n); a.play(-9,c,start=st,loop=True); mv=(lambda t,x=x,yy=yy,s=(1 if x<0 else -1):(f+x+s*.9*t,yy)) if c in('marche','course') else (f+x,yy); S.cast.append((a,Way(S,mv,yaw)))
        if n in('rempart_jade','lancier_jade'):
            up=lambda t:(-34*float(sm(2.35,2.9,np.array(t))),0,0); a.add['tete']=up
    # the golem and a titan behind
    for n,x,yy,yaw,c,st in (('golem_de_selenite',-2.2,16,85,'revers',.1),('titan_de_korvath',1.9,16.3,-95,'double_frappe',.6),('titan_de_korvath',6.5,33,-90,'marche',0),('golem_de_selenite',-3,36,90,'fracas',.5),('cavalier_jade',-9,9,75,'salve',.3),('cavalier_jade',-11,22,80,'salve',1.1),('cavalier_de_bronze',9,24,-100,'Charge',.2)):
        a=Z.Actor(n,1.15 if 'titan' in n or 'golem' in n else 1.); a.play(-9,c,start=st+4,loop=True); S.cast.append((a,Way(S,(front(yy)+x,yy),yaw)))
    for i,(t,x,yy) in enumerate([(-.2,1,16),(.55,.6,1.6),(.98,1.2,-1),(1.7,.5,12),(2.1,1,5)]): S.dust(t,f+x,yy,18,2.6,1.3,(.30,.17,.12) if i%2 else (.24,.24,.20),life=1.2,a=.25)
    g=S.g
    for t,x,yy in ((.02,.1,1.65),(.62,.1,1.65),(.72,.4,-1.1),(1.55,.4,-1.1),(1.0,0,5.4),(1.9,.2,8.2)):   # steel on steel
        n=26; v=g.normal(size=(n,3))*3.6; S.sim.add(n,t0=t+g.random(n)*.03,life=.25+.35*g.random(n),x=f+x,y=yy,z=L.z(f+x,yy)+1.35,vx=v[:,0],vy=v[:,1],vz=v[:,2]+2,drag=1.5,rise=-3.,s0=.022,s1=.01,a=1.,kind=2,r=14.,g=8.,b=3.)
    # the drakes come over, their shadows first
    from mathutils import Vector
    import scene
    d=np.array(scene.SKY['sun_dir'],float); d/=np.linalg.norm(d)
    for k,(t0,dx,h,v) in enumerate(((2.15,0,30,46),(2.65,-13,38,44),(2.95,15,36,48))):
        keys=[(t0+q,f0+dx+d[0]/d[2]*h,4-v*q+d[1]/d[2]*h,h+L.z(f0,0)+3*math.sin(q*2+k)) for q in np.linspace(-3,2.5,8)]; w=Z.Wyvern('syrkha',1.15); w.play(-9,'flight',start=k*.4,loop=True); w.play(t0-.4,'glide',loop=True); S.cast.append((w,Flight(keys)))
    z=L.z(f0-3,-9); S.cam=spline([(0,f0-3.0,-8.2,z+2.0),(1.4,f0-2.0,-6.6,z+1.85),(2.4,f0-1.9,-5.9,z+1.75),(3.6,f0-2.3,-6.2,z+1.6)]); S.to=spline([(0,f0+.6,4,z+1.5),(1.5,f0+.2,4,z+1.5),(2.3,f0+.1,4,z+2.0),(3.0,f0-.2,4,z+6.3),(3.6,f0-.4,4,z+8.6)]); S.fov=lambda t:58.; S.shake=lambda t:.10+.25*math.exp(-abs(t-.98)*7)+.25*float(sm(2.2,3.,np.array(t)))
def fire_path(t0,t1,y0,y1,x=lambda y:front(y)-3.4,r=5.2):
    return [(t0+(t1-t0)*q,x(y0+(y1-y0)*q),y0+(y1-y0)*q,r) for q in np.linspace(0,1,120)]
def shot2(S,Z):
    """The first drake dives along the line, its fire tears the ground open up to the lens."""
    L=S.L; S.ashes((-24,22,-14,60,0,14),700); t0,t1=.95,3.0; ya,yb=66,-3.5; path=fire_path(t0,t1,ya,yb); scar=S.scorch(path,2.2); P=spline([(t,x,y) for t,x,y,r in path[::12]]+[(path[-1][0]+.01,path[-1][1],path[-1][2]-.3)])
    tm={}; X=scar
    for x,y,t in zip(X[0],X[1],X[2]): tm[(math.floor(x),math.floor(y))]=t
    S.cast+=cast_line(S,Z,5,64,seed=9,dens=.95,burnt=lambda x,y:tm.get((math.floor(x),math.floor(y)),1e6))
    f=front(2)
    for n,x,yy,yaw,c,st in (('archer_jade',-6.8,3.2,60,'archerie',.9),('rempart_jade',-1.6,1.0,88,'parade',.2),('legionnaire_de_ligne',.7,1.2,-92,'taille',.1),('lancier_jade',-4.6,-.2,50,'marche',.1),('eclaireuse_jade',-7.6,-2.6,205,'course',.1)):
        a=Z.Actor(n); a.play(-9,c,start=st,loop=True); tb=tm.get((math.floor(f+x),math.floor(yy)),1e6); mv=(lambda t:(f-7.6-1.2*t*0,-1.5-3.2*t)) if n=='eclaireuse_jade' else (f+x,yy); w=Way(S,mv,yaw)
        if tb<9: w=Blast(w,tb,((-1 if x<0 else 1)*6,-9),8,-260); flail(S,a,tb,LIMBS,int(yy*10+99))
        a.add.setdefault('tete',lambda t:(-28*float(sm(.9,1.4,np.array(t))),0,0)) if n!='legionnaire_de_ligne' else None; S.cast.append((a,w))
    # the drake: ahead of its fire by the reach of the breath
    base=L.z(0,20); lead=15.
    def pos(t): x,y=P(np.clip(t,t0,t1)) if t0<=t<=t1 else (P(t0)+(P(t0+.05)-P(t0))/.05*(t-t0) if t<t0 else P(t1-.06)+(P(t1-.06)-P(t1-.12))/.06*(t-t1+.06)); return x,y
    keys=[]
    for t in np.linspace(-.6,4.4,14):
        x,y=pos(t); h=12.5+34*float(1-sm(-.3,1.15,np.array(t)))+13*float(sm(3.0,4.2,np.array(t))); keys.append((t,x+1.2+5*float(1-sm(0,1.2,np.array(t))),y+lead,base+h))
    F=Flight(keys,nose=0); w=Z.Wyvern('syrkha',1.25); w.play(-9,'flight',start=.2,loop=True,speed=1.05); w.play(.25,'glide',loop=True,fade=.4); w.play(3.0,'flight',loop=True,start=.3,fade=.3)
    op=lambda t:float(sm(t0-.35,t0-.05,np.array(t))*(1-sm(t1,t1+.3,np.array(t))))
    w.add={'jaw':lambda t:np.array([36*op(t),0,0]),'neck1':lambda t:np.array([10*op(t)-9*float(sm(.3,.62,np.array(t))*(1-sm(.62,.9,np.array(t)))),0,0]),'neck3':lambda t:np.array([12*op(t),0,0]),'skull':lambda t:np.array([10*op(t),0,0]),
           **{'tail%d'%i:(lambda t,i=i:np.array([2.2*math.sin(t*3.2-i*.45),4.5*math.sin(t*2.3-i*.5),0])) for i in range(13)}}
    S.cast.append((w,F)); w.way=F
    def mouth(t): m=w.at('muzzle',t)[:3,3]; x,y=P(np.clip(t,t0,t1)); d=np.array([x,y,L.z(x,y)])-m; return m,d/np.linalg.norm(d)
    S.breath(mouth,t0,t1,rate=1500,speed=62,size=(.4,3.4),life=.62); S.blaze(scar,S.T,1.,hold=3.5)
    S.lamp(lambda t:mouth(np.clip(t,t0,t1))[0]*.35+.65*np.array([*P(np.clip(t,t0,t1)),L.z(*P(np.clip(t,t0,t1)))+2.2]),lambda t:26000*op(t)*(1+.25*wob(t,1,9)),r=2.5)
    for q in np.linspace(.04,1,11):
        tt=t0+(t1-t0)*q; x,y=P(tt); S.lamp(lambda t,x=x,y=y:np.array([x,y,L.z(x,y)+1.6]),lambda t,tt=tt,q=q:0. if t<tt else 5200*(1+.28*wob(t,q*40,7))*math.exp(-(t-tt)*.28)*float(sm(0,.12,np.array(t-tt))))
    for q in np.linspace(0,1,34): tt=t0+(t1-t0)*q; x,y=P(tt); S.dust(tt,x,y,12,9,3.2,(.13,.10,.085),up=7,life=1.6,a=.42)
    # two more behind
    for k,(dx,dt) in enumerate(((22,.35),(-26,.8))):
        ks=[(t,front(y0)+dx,y0,base+h) for t,y0,h in ((-1+dt,150,66),(1+dt,86,34),(3+dt,18,24),(4.5+dt,-30,34))]; e=Z.Wyvern('syrkha',1.15); e.play(-9,'flight',start=k*.5,loop=True); S.cast.append((e,Flight(ks)))
    z=L.z(f-5,-13); S.cam=spline([(0,f-5.2,-11.6,z+2.5),(1.6,f-5.0,-12.0,z+2.4),(3.0,f-4.8,-13.6,z+2.0),(4.,f-4.6,-14.4,z+1.6)]); S.to=spline([(0,f+3.5,66,z+22),(.8,f+1.5,50,z+13),(1.6,f-1.2,30,z+6.6),(2.5,f-2.2,16,z+5.2),(3.05,f-2.6,8,z+5.8),(4.,f-3.,8,z+4.4)]); S.fov=lambda t:56+6*float(sm(1.5,3.,np.array(t)))
    S.shake=lambda t:.10+.9*float(sm(1.4,2.95,np.array(t)))*math.exp(-max(0,t-3.0)*1.6)
def after_fire(S): return S.scorch(fire_path(0,1,66,-3.5),2.2,before=True)
def shot3(S,Z):
    """Beside a drake that skims the burning field."""
    L=S.L; scar=after_fire(S); t0,t1=.75,2.6; path=fire_path(t0,t1,34,92,x=lambda y:front(y)-10.5,r=5.0)
    X=np.arange(L.V.shape[0])+L.x0; k0=L.base+3; hall=(X>-19.5)&(X<30); V=L.V[hall][:,:,k0:]; V[np.isin(V,[B.ID[q] for q in ('jlog','jleaf','jbloom','clog')])]=0; L.V[np.ix_(np.nonzero(hall)[0],np.arange(L.V.shape[1]),np.arange(k0,L.H))]=V; s2=S.scorch(path,2.0); base=L.z(-14,40); S.ashes((-50,20,0,110,0,26),900)
    P=spline([(t,x,y) for t,x,y,r in path[::12]]+[(path[-1][0]+.01,path[-1][1],path[-1][2]+.3)])
    S.cast+=cast_line(S,Z,18,96,seed=21,dens=.55,reach=.7,see=lambda x,y:not(-6<x-front(y)<-.4 and y<66) )
    v=(P(1.5)-P(1.4))/.1; at=lambda t:P(t) if t0<=t<=t1 else P(np.clip(t,t0,t1))+v*(t-np.clip(t,t0,t1))
    ks=[]
    for t in np.linspace(-.6,3.8,13): x,y=at(t); ks.append((t,x+8.5+1.5*math.sin(t*1.3)+8*float(sm(2.5,3.4,np.array(t))),y-12,base+13.5+1.6*math.sin(t*2.2+1)+11*float(sm(2.4,3.4,np.array(t)))))
    w=Z.Wyvern('syrkha',1.25); w.play(-9,'flight',loop=True,start=.1); w.play(.55,'glide',loop=True); w.play(1.5,'flight',loop=True,speed=1.1); op=lambda t:float(sm(t0-.3,t0-.05,np.array(t))*(1-sm(t1,t1+.25,np.array(t))))
    w.add={'jaw':lambda t:np.array([36*op(t),0,0]),'neck1':lambda t:np.array([12*op(t),0,0]),'neck3':lambda t:np.array([14*op(t),0,0]),'skull':lambda t:np.array([14*op(t),0,0]),**{'tail%d'%i:(lambda t,i=i:np.array([2.6*math.sin(t*3.-i*.45),5*math.sin(t*2.1-i*.5),0])) for i in range(13)}}
    F=Flight(ks); w.way=F; S.cast.append((w,F))
    def mouth(t): m=w.at('muzzle',t)[:3,3]; x,y=P(np.clip(t,t0,t1)); d=np.array([x,y,L.z(x,y)])-m; return m,d/np.linalg.norm(d)
    S.breath(mouth,t0,t1,rate=1300,speed=60,size=(.4,3.2),life=.6); S.blaze(s2,S.T,.9,hold=3.); S.blaze(scar,S.T,.38,hold=60,box=(-30,20,8,66),flame=.9)
    S.lamp(lambda t:mouth(np.clip(t,t0,t1))[0]*.4+.6*np.array([*P(np.clip(t,t0,t1)),L.z(*P(np.clip(t,t0,t1)))+2.]),lambda t:24000*op(t)*(1+.25*wob(t,1,9)),r=2.5)
    for q in np.linspace(.05,1,7):
        tt=t0+(t1-t0)*q; x,y=P(tt); S.lamp(lambda t,x=x,y=y:np.array([x,y,L.z(x,y)+1.8]),lambda t,tt=tt,q=q:0. if t<tt else 5200*(1+.28*wob(t,q*40,7))*float(sm(0,.12,np.array(t-tt))))
    for y in (12,24,36,48,60): x=front(y)-3.4; S.lamp(lambda t,x=x,y=y:np.array([x,y,L.z(x,y)+1.6]),lambda t,y=y:3000*(1+.3*wob(t,y,6)))
    for q in np.linspace(0,1,30): tt=t0+(t1-t0)*q; x,y=P(tt); S.dust(tt,x,y,10,8,3.,(.13,.10,.085),up=6,life=1.6,a=.4)
    for k,(dx,dy,h,dt) in enumerate(((30,14,20,0),(44,-22,30,.3),(12,48,27,.1))):
        ks2=[(t,front(20)+dx+3*math.sin(t+k),20+dy+30*(t-dt),base+h) for t in (-1,.5,2,3.6,4.4)]; e=Z.Wyvern('syrkha',1.15); e.play(-9,'flight',start=k*.4,loop=True); S.cast.append((e,Flight(ks2)))
    S.cam=lambda t:np.array([F.p(min(t,2.5))[0]+22.5-1.6*t,F.p(t*.97)[1]+15.-3.6*t,base+13.+2.0*t+.4*wob(t,2)]); S.to=lambda t:np.array([F.p(t)[0]-3.5,F.p(t)[1]+3.5,base+12.2+5.*float(sm(2.0,3.0,np.array(t)))]); S.fov=lambda t:64.; S.shake=lambda t:.16+.1*op(t)
def duel(S,Z,t_hit,where,base,seed=0,scale=1.,dir=1):
    """A jade dragon strikes a drake in the flank, they fall turning. where: place of the hit."""
    x,y,z=where; k=dir
    A=[(t_hit-2.6,x+2,y-62,z+3),(t_hit-1.6,x+1,y-38,z+1),(t_hit-.7,x+.3,y-16,z),(t_hit,x,y,z),(t_hit+.5,x+5*k,y+7,z-1.),(t_hit+1.1,x+10*k,y+11,z-6),(t_hit+1.9,x+14*k,y+13,z-16)]
    J=[(t_hit-2.6,x-46*k,y-44,z-18),(t_hit-1.6,x-30*k,y-27,z-12),(t_hit-.7,x-13.5*k,y-10.5,z-4.6),(t_hit,x-3.6*k,y+.6,z-.6),(t_hit+.5,x+1.8*k,y+7.,z+.3),(t_hit+1.1,x+7.2*k,y+11,z-4.2),(t_hit+1.9,x+11.5*k,y+13,z-14)]
    w=Z.Wyvern('syrkha',1.2*scale); w.play(-9,'flight',loop=True,start=seed*.3); w.play(t_hit-.1,'hover',loop=True,speed=1.7,fade=.25); sp=lambda t:float(sm(0,1.7,np.array(t-t_hit)))
    w.add={'jaw':lambda t:np.array([34*float(sm(-.1,.2,np.array(t-t_hit))),0,0]),'neck1':lambda t:np.array([-14*sp(t),34*k*float(sm(0,.35,np.array(t-t_hit))),0]),'neck3':lambda t:np.array([0,30*k*float(sm(.05,.4,np.array(t-t_hit))),0]),**{'tail%d'%i:(lambda t,i=i:np.array([5*math.sin(t*6-i*.5)*float(sm(0,.3,np.array(t-t_hit))),(3+6*float(sm(0,.3,np.array(t-t_hit))))*math.sin(t*3.4-i*.5),0])) for i in range(13)}}
    S.cast.append((w,Flight(A,roll=lambda t:-55*k*float(sm(0,.5,np.array(t-t_hit)))-150*k*sp(t),pitch=lambda t:18*float(sm(0,.4,np.array(t-t_hit))))))
    j=Z.Actor('dragon_de_jade',1.12*scale); j.fade=.25; j.play(-9,'vol',loop=True,start=seed*.4,speed=1.25); j.play(t_hit-.62,'morsure',speed=.9,fade=.2); j.play(t_hit+.45,'vol',loop=True,speed=1.7,fade=.3)
    j.add={'machoire':lambda t:(-0*t,0,0)}
    S.cast.append((j,Flight(J,glb=True,bank=.6,roll=lambda t:-30*k*float(sm(0,.6,np.array(t-t_hit)))-120*k*sp(t))))
    g=S.g; n=150; v=g.normal(size=(n,3))*9; S.sim.add(n,t0=t_hit+g.random(n)*.05,life=.4+.8*g.random(n),x=x,y=y,z=z+1,vx=v[:,0]+5*k,vy=v[:,1]+8,vz=v[:,2],drag=1.3,rise=-3.,s0=.06,s1=.02,a=1.,kind=2,r=np.where(g.random(n)<.5,11.,2.),g=np.where(g.random(n)<.5,4.,9.),b=2.5)
    m=26; v=g.normal(size=(m,3))*5; S.sim.add(m,t0=t_hit+g.random(m)*.05,life=.35+.3*g.random(m),x=x,y=y,z=z+1,vx=v[:,0],vy=v[:,1]+6,vz=v[:,2],drag=3.,rise=1.,s0=.6,s1=2.4,heat=.95,a=.8,kind=0)
    m=30; v=g.normal(size=(m,3))*4; S.sim.add(m,t0=t_hit+.05+g.random(m)*.1,life=1.+g.random(m),x=x,y=y,z=z+1,vx=v[:,0],vy=v[:,1]+5,vz=v[:,2],drag=2.,rise=.4,s0=.6,s1=2.6,a=.16,kind=1,r=.12,g=.10,b=.09)
    S.lamp(lambda t:np.array([x-2*k,y+1,z+3]),lambda t:30000*math.exp(-max(0,t-t_hit)*9) if t>=t_hit else 0.,(1,.7,.35),2.)
    return A,J
def shot4(S,Z):
    """The dragons of jade come out of the trees and take the drakes in the flank."""
    L=S.L; scar=after_fire(S); base=L.z(0,30); S.blaze(scar,S.T,.34,hold=60,box=(-30,20,-4,66)); S.ashes((-40,30,-10,80,4,40),900)
    for y in (4,18,32,46,60): x=front(y)-3.4; S.lamp(lambda t,x=x,y=y:np.array([x,y,L.z(x,y)+1.6]),lambda t,y=y:3000*(1+.3*wob(t,y,6)))
    S.cast+=cast_line(S,Z,-6,60,seed=31,dens=.5,reach=.6,see=lambda x,y:not(-6<x-front(y)<-.4))
    H=(-3,34,base+27); duel(S,Z,1.35,H,base); duel(S,Z,2.15,(24,66,base+34),base,seed=2,scale=1.); 
    # a third one spits its green fire at another drake
    ks=[(t,x,y,base+h) for t,x,y,h in ((-1,-70,60,6),(.5,-46,64,13),(2,-24,72,19),(3.4,-4,84,23),(4.4,10,96,26))]; j=Z.Actor('dragon_de_jade',1.12); j.play(-9,'vol',loop=True,speed=1.2); j.play(1.2,'souffle-vert',start=.9,speed=.8,fade=.3); F=Flight(ks,glb=True); S.cast.append((j,F))
    kd=[(t,x,y,base+h) for t,x,y,h in ((-1,60,60,34),(.5,40,80,31),(2,18,94,30),(3.4,-8,104,33),(4.4,-24,100,36))]; e=Z.Wyvern('syrkha',1.15); e.play(-9,'flight',loop=True); FD=Flight(kd); S.cast.append((e,FD))
    def mouth(t): p=F(t); a=F.p(t); h=math.radians(F.head(t)[0]); m=a+np.array([math.cos(h)*7.5,math.sin(h)*7.5,3.4]); d=FD.p(t)-m; return m,d/np.linalg.norm(d)
    S.breath(mouth,1.6,2.9,rate=700,speed=62,kind=3,size=(.3,1.9),life=.6,spread=.05)
    S.cam=spline([(0,-20,4,base+17),(.8,-17.5,10,base+21),(1.35,-15.5,14,base+24.5),(2.2,-13,17,base+24),(3.4,-11,19,base+20)]); S.to=spline([(0,-9,17,base+20.5),(.8,-5.5,27,base+25.5),(1.35,-2.6,35,base+27),(1.9,2.5,43,base+24.5),(2.6,7.5,46,base+20),(3.4,10,48,base+15.5)]); S.fov=lambda t:66-10*float(sm(.6,1.4,np.array(t))); S.shake=lambda t:.15+1.3*math.exp(-max(0,t-1.35)*5)*(t>1.3)
def shot5(S,Z):
    """Varkhun. The sky goes dark, it falls on them, and the ground rises."""
    L=S.L; scar=after_fire(S); y0=26.; x0=front(y0)-1; base=L.z(-8,24); TI=1.75
    ring=[(TI+.02+q*.32,x0+math.cos(a)*q*13,y0+math.sin(a)*q*13,2.6+2*(1-q)) for q in np.linspace(0,1,14) for a in np.linspace(0,6.283,int(6+34*q),endpoint=False)]; s2=S.scorch(ring,2.0,tree=False)
    S.blaze(scar,S.T,.34,hold=60,box=(-30,20,40,66)); S.blaze(scar,S.T,.10,hold=60,box=(-30,20,6,40),flame=.55); q=(s2[1]>y0-4)|(np.abs(s2[0]-x0)>8); S.blaze(tuple(v[q] for v in s2),S.T,.10,hold=60,flame=.6); S.ashes((-30,30,-20,60,0,26),900)
    for y in (0,46,60): x=front(y)-3.4; S.lamp(lambda t,x=x,y=y:np.array([x,y,L.z(x,y)+1.6]),lambda t,y=y:2600*(1+.3*wob(t,y,6)))
    tm={(math.floor(a),math.floor(b)):t for a,b,t in zip(s2[0],s2[1],s2[2])}
    S.cast+=cast_line(S,Z,-4,58,seed=44,dens=.6,reach=.7,see=lambda x,y:not(-6<x-front(y)<-.4) and math.hypot(x-x0,y-y0)>5,burnt=lambda x,y:tm.get((math.floor(x),math.floor(y)),1e6))
    for k,(x,y,h,r) in enumerate(((-24,52,25,17),(26,60,31,20))):   # still fighting above
        for n,o in (('syrkha',0.),('dragon_de_jade',2.6)):
            ks=[(t,x+math.cos(o+t*1.35)*r*.55,y+math.sin(o+t*1.35)*r*.6,base+h+3*math.sin(t*2+o)) for t in np.linspace(-1,6,16)]
            a=Z.Wyvern('syrkha',1.15) if n=='syrkha' else Z.Actor(n,1.1); a.play(-9,'flight' if n=='syrkha' else 'vol',loop=True,start=k*.5); S.cast.append((a,Flight(ks,glb=n!='syrkha',bank=.7)))
    # the one it crushes: a drake's prey turned towards us, then nothing but the paw
    ks=[(-1,x0-26,y0+30,base+26),(.4,x0-9,y0+13,base+20),(1.1,x0-3,y0+2,base+15),(1.55,x0-1.5,y0-4,base+7),(1.75,x0-1.5,y0-5.5,base+1.4),(1.8,x0-1.5,y0-5.5,base+1.2),(6,x0-1.5,y0-5.5,base+1.2)]; j=Z.Actor('dragon_de_jade',1.12); j.play(-9,'vol',loop=True,speed=1.4); j.play(1.25,'chute',start=.2,speed=1.5); pj=spline(ks)
    S.cast.append((j,lambda t:(*pj(t),150,(25*float(sm(1.2,1.7,np.array(t)))),70*float(sm(1.25,1.72,np.array(t))))))
    v=Z.Wyvern('varkhun',.80); v.fade=.3; v.play(-9,'glide',loop=True,start=.4); v.play(.3,'dive',start=.5,speed=.7); v.play(TI-.22,'land',start=1.0,speed=1.15,fade=.22); v.play(TI+.95,'roar',start=.05,speed=.92,fade=.35)
    zf=base+112*.8/16; pv=spline([(-.8,x0+26,y0+120,base+150),(.3,x0+13,y0+66,base+100),(1.1,x0+4,y0+24,base+48),(TI-.12,x0,y0+3,zf+7),(TI,x0,y0,zf-.6),(TI+.25,x0,y0-.3,zf-.9),(TI+.8,x0,y0-.4,zf-.1),(6,x0,y0-.4,zf)])
    st=lambda t:float(1-sm(TI-.5,TI,np.array(t))); v.add={**{'tail%d'%i:(lambda t,i=i:np.array([2.*math.sin(t*2.2-i*.5),4*math.sin(t*1.6-i*.5),0])) for i in range(12)}}
    S.cast.append((v,lambda t:(*pv(t),180+9*float(sm(TI,TI+1.6,np.array(t))),-38*st(t),0)))
    S.dust(TI,x0,y0,240,44,4.4,(.11,.085,.075),up=4,life=1.15,a=.34,ring=7); S.dust(TI+.04,x0,y0,70,24,3.4,(.12,.09,.08),up=12,life=1.0,a=.26,ring=7)
    g=S.g; n=520; an=g.random(n)*6.28; sp=10+26*g.random(n); S.sim.add(n,t0=TI+g.random(n)*.06,life=.8+1.5*g.random(n),x=x0+np.cos(an)*5,y=y0+np.sin(an)*5,z=base+.5,vx=np.cos(an)*sp,vy=np.sin(an)*sp,vz=6+16*g.random(n),drag=.9,rise=-5.,s0=.06,s1=.02,a=1.,kind=2,r=10.,g=3.,b=.5,ground=base)
    n=90; an=g.random(n)*6.28; S.sim.add(n,t0=TI+g.random(n)*.1,life=.6+.5*g.random(n),x=x0+np.cos(an)*6,y=y0+np.sin(an)*6,z=base+.6,vx=np.cos(an)*24,vy=np.sin(an)*24,vz=4+7*g.random(n),drag=2.4,rise=2.,s0=.8,s1=3.4,heat=.95,a=.75,kind=0,ground=base)
    S.lamp(lambda t:np.array([x0,y0-7,base+3.]),lambda t:0. if t<TI else 90000*math.exp(-(t-TI)*4)+9000*(1+.2*wob(t,3,8)),(1,.36,.08),3.)
    S.lamp(lambda t:np.array([x0-3,y0-15,base+5.]),lambda t:0. if t<TI+.9 else 16000*float(sm(TI+.5,TI+1.5,np.array(t))),(1,.34,.12),3.)
    S.dark=lambda t:1-.62*float(sm(.35,1.2,np.array(t))*(1-.75*sm(TI,TI+.9,np.array(t))))
    zc=L.z(x0-7,-10); S.cam=spline([(0,x0-7.5,-9.5,zc+1.6),(1.2,x0-7.0,-10.5,zc+1.5),(TI,x0-6.8,-11.2,zc+1.5),(TI+.5,x0-6.6,-12.6,zc+1.5),(3.6,x0-6.0,-11.6,zc+1.45),(5.2,x0-4.4,-5.0,zc+1.7)]); S.to=spline([(0,x0-2,34,base+17),(.7,x0+2,38,base+33),(1.25,x0+2,30,base+30),(TI,x0,24,base+9),(TI+.5,x0,24,base+7.5),(3.,x0,24,base+8.6),(3.9,x0,22,base+9.6),(5.2,x0+.4,19,base+10.6)]); S.fov=lambda t:62.-14*float(sm(3.0,5.0,np.array(t))); S.shake=lambda t:.12+(2.6*math.exp(-(t-TI)*3.2) if t>=TI else .25*float(sm(.6,TI,np.array(t))))+(.5*float(sm(TI+1.35,TI+1.7,np.array(t))) )
SHOTS={1:shot1,2:shot2,3:shot3,4:shot4,5:shot5}
# ==================================================================== building in Blender
def build(n,scale,spp,frames):
    import bpy, scene as SC, betes as Z
    from mathutils import Matrix,Quaternion,Vector
    sc=SC.reset((RES[0]*scale//100,RES[1]*scale//100),spp); SC.sky_group(); SC.world(1.); sun=SC.sun(7.); SC.fill(); S=Shot(n); SHOTS[n](S,Z); f0,f1=min(frames),max(frames)
    B.atlas(W+'atlas'); P,U,BR,K=S.L.mesh(); mat=SC.block_material(W+'atlas',0,0); SC.quads('terre',P,U,mat,burn=BR,kind=K)
    for a,w in S.cast: a.bake(w,f0,f1)
    debris(S,SC,mat,f0,f1)
    fr=np.arange(f0-1,f1+2); L=[]
    for i,(pos,en,col,r) in enumerate(S.lights):
        l=bpy.data.lights.new('feu','POINT'); l.color=col; l.shadow_soft_size=r; o=bpy.data.objects.new('feu',l); bpy.context.collection.objects.link(o)
        E=[max(0.,float(en(f/FPS))) for f in fr]; Q=[pos(f/FPS) for f in fr]
        for f,e,p in zip(fr,E,Q): l.energy=e; l.keyframe_insert('energy',frame=int(f)); o.location=p; o.keyframe_insert('location',frame=int(f))
    if S.dark:
        for f in fr: sun.data.energy=7*S.dark(f/FPS); sun.data.keyframe_insert('energy',frame=int(f)); bg=[x for x in sc.world.node_tree.nodes if x.type=='BACKGROUND'][0].inputs[1]; bg.default_value=.45+.55*S.dark(f/FPS); bg.keyframe_insert('default_value',frame=int(f))
    cam=SC.camera()
    for f in range(f0-1,f1+2):
        M,fov=camera_at(S,f/FPS); cam.location=M[:3,3]; q=Matrix(M[:3,:3]).to_quaternion(); 
        if f>f0-1 and prev.dot(q)<0: q=-q
        prev=q; cam.rotation_quaternion=q; cam.data.angle=math.radians(fov); cam.keyframe_insert('location',frame=f); cam.keyframe_insert('rotation_quaternion',frame=f); cam.data.keyframe_insert('lens',frame=f)
    return S,sc
def camera_at(S,t):
    a,b=np.array(S.cam(t)),np.array(S.to(t)); k=S.shake(t); a=a+np.array([wob(t,1,3.1),wob(t,2,3.7),wob(t,3,4.3)])*k*.10; d=b-a; d/=np.linalg.norm(d); r=np.cross(d,(0,0,1)); r/=np.linalg.norm(r); u=np.cross(r,d)
    ax,ay,az=[math.radians(wob(t,q,w)*k*g) for q,w,g in ((5,7.3,1.15),(6,8.1,1.15),(7,5.9,1.5))]; d=d+r*ax+u*ay; d/=np.linalg.norm(d); r=np.cross(d,(0,0,1)); r/=np.linalg.norm(r); u=np.cross(r,d); r,u=r*math.cos(az)+u*math.sin(az),u*math.cos(az)-r*math.sin(az)
    M=np.eye(4); M[:3,0]=r;M[:3,1]=u;M[:3,2]=-d;M[:3,3]=a; return M,S.fov(t)
def debris(S,SC,mat,f0,f1):
    import bpy
    from mathutils import Quaternion,Vector
    if not S.debris: return
    g=np.random.default_rng(3); L=S.L; tab={}; F=[(q,f) for (_,f,q) in [((0,0,1),0,[(0,0,1),(1,0,1),(1,1,1),(0,1,1)]),((0,0,-1),2,[(0,1,0),(1,1,0),(1,0,0),(0,0,0)]),((1,0,0),1,[(1,0,0),(1,1,0),(1,1,1),(1,0,1)]),((-1,0,0),1,[(0,1,0),(0,0,0),(0,0,1),(0,1,1)]),((0,1,0),1,[(1,1,0),(0,1,0),(0,1,1),(1,1,1)]),((0,-1,0),1,[(0,0,0),(1,0,0),(1,0,1),(0,0,1)])]]
    co=bpy.context.collection; fr=np.arange(f0-2,f1+3); T=fr/FPS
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
    n=0
    for x,y,z,b,t0,cx,cy,near in S.debris:
        if t0>T[-1]+.1: # not yet: a still cube
            o=bpy.data.objects.new('m',cube(b,t0)); co.objects.link(o); o.location=(x+.5,y+.5,z+.5); continue
        c=np.array([x+.5,y+.5,z+.5]); out=np.array([c[0]-cx,c[1]-cy]); out=out/(np.linalg.norm(out)+.3); parts=[(c,1.)] if g.random()<.45 else [(c+np.array(q)*.25,.5) for q in ((-1,-1,1),(1,-1,-1),(-1,1,-1),(1,1,1),(1,-1,1))]
        if len(parts)>1:
            o=bpy.data.objects.new('m',cube(b,t0)); co.objects.link(o); o.location=c; key(o,'scale',np.repeat((T<t0).astype(float)[:,None],3,1),True)
        for p,s in parts:
            o=bpy.data.objects.new('m',cube(b,t0)); co.objects.link(o); o.rotation_mode='QUATERNION'; sp=(3+9*g.random())*(1.25-min(1,max(0,near))); v=np.array([out[0]*sp+g.normal()*2,out[1]*sp+g.normal()*2-1,7+9*g.random()])*(1.15 if s<1 else .9); ax=g.normal(size=3); ax/=np.linalg.norm(ax); w=(g.random()*9+3)
            u=np.maximum(T-t0,0); e=(1-np.exp(-.45*u))/.45; X=p[None]+v[None]*e[:,None]; X[:,2]=p[2]+v[2]*u-9*u*u; gz=S.ground(X[:,0],X[:,1])+s*.42; k=np.argmax((X[:,2]<gz)&(u>.12)) if ((X[:,2]<gz)&(u>.12)).any() else len(T)-1
            X[k:]=X[k]; X[k:,2]=gz[k] if ((X[:,2]<=gz)&(u>.12)).any() else X[k,2]; a=w*np.minimum(u,u[k]); Q=np.concatenate([np.cos(a/2)[:,None],ax[None]*np.sin(a/2)[:,None]],1); key(o,'location',X); key(o,'rotation_quaternion',Q)
            key(o,'scale',np.repeat(((T>=t0).astype(float) if s<1 else np.ones(len(T)))[:,None]*s,3,1),True); n+=1
    print('debris',len(S.debris),n)
def meta(S,frames):
    """What the painter needs, without Blender."""
    S.sim.done(); C={}
    for f in frames:
        M,fov=camera_at(S,f/FPS); M1,_=camera_at(S,(f+.5)/FPS); C[f]=(M,fov,(M1[:3,3]-M[:3,3])/(.5/FPS))
    LT={f:[(np.array(p(f/FPS),float),max(0.,float(e(f/FPS))),c) for p,e,c,_ in S.lights] for f in frames}; D={f:(S.dark(f/FPS) if S.dark else 1.) for f in frames}
    return dict(sim=S.sim.A,cam=C,lights=LT,dark=D)
if __name__=='__main__':
    n,a,b,st,scale,spp=[int(v) for v in sys.argv[1:7]]; out=sys.argv[7]; os.makedirs(out,exist_ok=True); b=min(b,int(LEN[n]*FPS)-1); frames=list(range(a,b+1,st)); t=time.time()
    import bpy
    S,sc=build(n,scale,spp,frames); pickle.dump(meta(S,frames),open(out+'/s%d_%04d.pkl'%(n,a),'wb')); print('built',round(time.time()-t,1),'cast',len(S.cast),flush=True)
    for f in frames:
        p=out+'/s%d_%04d.exr'%(n,f)
        if os.path.exists(p): continue
        t=time.time(); sc.frame_set(f); sc.render.filepath=p; bpy.ops.render.render(write_still=True); print('image',f,round(time.time()-t,1),flush=True)
