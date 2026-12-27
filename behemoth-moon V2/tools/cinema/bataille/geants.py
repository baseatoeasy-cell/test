"""V to VIII: the right arm, the left arm, the Chief, and those who are left. The armies attack them, shoot, jump aside, fall back; the Legion comes on behind."""
import math,numpy as np
import anim as M, vivants as V, magie as X, armees as A, pantin as PT, chef as CH
from plateau import wob,k01,front,ramp
from vivants import Being,Flier,gaze,jaw
import plans as Q, campagne as K, bras as R, foule as F, etendard as E
from plans import C,face,zone,stand,lens,L0,fires,flash,sparks,clear,flat,ruin,HOV
from essais import fire_hand,gather
from ciel import VK,AR,MA,LK,burning
from bras import giant
UP=(0.,1.); DOWN=(0.,-1.)
def box(x0,x1,y0,y1,sx=1.75,sy=1.75,skip=None): return [(x+.5*sx*(j%2),y) for j,y in enumerate(np.arange(y0,y1,sy)) for x in np.arange(x0,x1,sx) if not(skip and skip(x+.5*sx*(j%2),y))]
def p28(S):
    """The ground knows before they do."""
    with K.quiet(S): Q.p17(S)
    S.occ=[]; y0=24.; f=front(y0); v=1.51*1.4/1.8*1.12; ky=lambda t:y0-6-v*(t+.7)
    def b(w):
        K.eye(S,w,1.3); w.boss(lambda t:(f+.4,ky(t)),1,1.7,0,6.,40.); w.solid.append((f-.6,13.,.6)); w.unit(VK,0,box(f+3.4,f+12,11,18)+box(f-13,f-6.,12,18),180,[(-99,'fight')],way=UP); w.unit(LK,1,box(f-13,f+14,27,40,1.8,1.8,lambda x,y:abs(x-f)<1.6),0,[(-99,'march',v)],way=DOWN); w.unit('titan_de_korvath',1,[(f-7,34),(f+8,36)],0,[(-99,'march',v)],way=DOWN)
    K.go(S,b,2.5,flags=3)
def p29(S):
    """Out of the smoke: Korvath. The Legion walks behind him; the Vale shoots, and gives way."""
    with K.quiet(S): Q.p18(S)
    S.occ=[]; y0=26.; f=front(y0); v=1.51*1.4/1.8*1.15; ky=lambda t:y0-v*(t+.7)
    def b(w):
        K.eye(S,w,1.2); w.boss(lambda t:(f,ky(t)),1,1.9,3,7.5,40.); lane=lambda x,y:abs(x-f)<1.7
        w.unit(VK,0,box(f-11,f+11,8.,17.4,1.7,1.7,lane),180,[(-99,'fight')],way=UP); w.unit(AR,0,box(f-12,f-3,4.6,8,1.7,1.7)+box(f+3,f+12,4.6,8,1.7,1.7),180,[(-99,'shoot')],way=UP); w.unit(LK,1,box(f-20,f+20,30,42,1.7,1.8,lambda x,y:abs(x-f)<2.6),0,[(-99,'march',v)],way=DOWN); w.unit('titan_de_korvath',1,[(f+x,38) for x in(-14,-6,6,14)],0,[(-99,'march',v)],way=DOWN)
    K.go(S,b,2.,flags=5)
def hammer(S,k,T):
    """Where the head of the hammer is."""
    s=k.sk; a,b=X.ends(s,'marteau'); i=s.idx['marteau']; v=M.qr(M.qc(s.rq[i]),(b*.85+a*.15)-s.rp[i]); KQ,KP=k.solve(T,F.FLAT); return KP[:,i]+M.qr(KQ[:,i],np.broadcast_to(v*k.scale,(len(T),3))),a,b
def p30(S):
    """They go for him, all together. The hammer leaves his hand, crosses them, and comes back."""
    y0=14.; f=front(y0)+7; flat(S,f-38,f+16,-8,38); keep=lambda x,y:abs(y-y0)<13 and x<f+6; ruin(S,keep,40,.34,14,(-30,30,-24,70)); base=L0(S,f,y0); clear(S,f-60,f-20,-30,60); zone(S,(-30,20,-6,40,0,10),500); ramp(S,[(-1,1.),(1.25,1.),(1.6,.62),(2.5,.80),(3.1,1.),(9,1.)]); T0=.15
    k=giant(S,'korvath',(f,y0),-90,1.4); k.do(-T0,'jugement',.10,1.,4.5,fade=.3,out=.5); T=np.arange(-.7,S.Tw+.4,1/60.); HP,a,b=hammer(S,k,T); sel=[i for i in range(len(T)) if 1.2<T[i]<3.7 and HP[i,0]<f-3.2]; vel=np.gradient(HP,axis=0)*60
    def bt(w):
        K.eye(S,w,1.3); w.boss(lambda t:(f,y0),1,1.9,7,6.2,40.); w.unit(VK,0,box(f-27,f-6.5,y0-9,y0+12),90,[(-99,'fight')]); w.unit(AR,0,box(f-34,f-29,y0-10,y0+13),90,[(-99,'shoot')]); w.unit(MA,0,box(f-37,f-36,y0-9,y0+12,2,2.6),90,[(-99,'shoot')]); w.unit('golem_de_selenite',0,[(f-24,y0-9),(f-17,y0+13)],90,[(-99,'fight')])
        w.unit(LK,1,box(f+4.5,f+13,y0-11,y0+13),-90,[(-99,'follow',.7)]); w.unit(LK,1,box(f-2,f+5,y0+9,y0+20),-90,[(-99,'charge',2.6),(1.,'fight')]); w.unit('titan_de_korvath',1,[(f+9,y0+8),(f+9,y0-7)],-90,[(-99,'follow',.7)])
        for i in sel[::3]: u=vel[i,:2]/(np.linalg.norm(vel[i,:2])+1e-6); w.blast(float(T[i]),float(HP[i,0]),float(HP[i,1]),1.9,8.,5.5,side=1,speed=200,warn=.5 if i%2 else 0,to=tuple(u))
    def late(S):
        for i in sel[::3]: x,y,z=HP[i]; sparks(S,T[i],x,y,base+z-.4,5,4.,(12.,3.4,.5)); S.dust(T[i],x,y,3,3,1.6,(.17,.13,.11),up=2,life=.9,a=.22)
    S.late.append(late); X.trail(S,X.blade(k,'marteau',a*.3+b*.7,b),1.15,3.65,.17,(1.,.20,.05),3.6,'marteau'); at=lambda t:HP[int(np.clip((t+.7)*60,0,len(HP)-1))]; S.lamp(lambda t:np.array([*at(t)[:2],base+3.]),lambda t:1500*k01(1.3,1.5,t)*(1-k01(3.4,3.6,t)),(1.,.42,.14),.8)
    S.lamp(lambda t:np.array([f+4,y0+4,base+5]),lambda t:9000*(1+.15*wob(t,2,6)),(1.,.34,.10),3.); S.shake=lambda t:.14+.5*k01(1.5,1.7,t)*(1-k01(2.8,3.3,t))+.9*math.exp(-abs(t-4.0)*6)
    S.cam=C([(0,f-7.4,y0-11.0,base+4.4),(1.2,f-9.6,y0-13.0,base+6.2),(2.5,f-14.5,y0-15.0,base+8.4),(4.3,f-9.,y0-13.0,base+5.6)]); S.to=C([(0,f-1,y0,base+3.0),(1.2,f-2,y0,base+2.9),(1.9,f-9,y0+1,base+1.4),(2.6,f-11,y0+1,base+1.),(3.4,f-4,y0,base+2.6),(4.3,f-1,y0,base+3.0)]); S.fov=lambda t:56.
    K.go(S,bt,3.,flags=4)
def p31(S):
    """Among them: he turns, and everything around him flies."""
    y0=14.; f=front(y0)+2; flat(S,f-22,f+18,-10,40); keep=lambda x,y:math.hypot(x-f,y-y0)<14 or y<y0; ruin(S,keep,41,.36,14,(-30,30,-24,70)); base=L0(S,f,y0); clear(S,f-60,f-20,-30,60); zone(S,(-24,20,-6,40,0,10),500); ramp(S,[(-1,1.),(.8,1.),(1.25,.62),(2.4,.70),(3.0,1.),(9,1.)])
    px=C([(-2,4.4),(.0,3.0),(.8,1.6),(1.7,-1.2),(2.4,-2.6),(3.2,-3.0),(9,-3.0)]); spin=lambda T:-90-720*M.ss(.72,2.15,np.asarray(T)); k=giant(S,'korvath',lambda T:np.stack([f+px(T)[:,0],np.full(len(T),y0)],1),spin,1.4); k.do(-.15,'rotation',.15,1.,3.4,fade=.3,out=.5); k.free.append((.7,2.25)); T=np.arange(-.7,S.Tw+.4,1/60.); HP,a,b=hammer(S,k,T); on=[i for i in range(len(T)) if .72<T[i]<2.3]; pos=lambda t:(f+float(px(np.array([t]))[0,0]),y0)
    def bt(w):
        K.eye(S,w,1.3); w.boss(pos,1,1.8,16,5.4,40.); w.unit(VK+['gardien_espadon','gardien_gantelets'],0,box(f-14,f+7,y0-8,y0+15,1.8,1.8,lambda x,y:math.hypot(x-f-3.6,y-y0)<3.4 or x>f+3 and abs(y-y0)<4),0,[(-99,'fight')],way=(1.,0)); w.unit(AR,0,box(f-21,f-15.6,y0-9,y0+14),90,[(-99,'shoot')]); w.unit(LK,1,box(f+9,f+17,y0-10,y0+15),-90,[(-99,'charge',2.2),(.6,'fight')])
        for i in on[::4]: c=np.array(pos(T[i])); o=HP[i,:2]-c; o/=np.linalg.norm(o)+.1; w.blast(float(T[i]),float(HP[i,0]),float(HP[i,1]),2.0,8.5,5.6,side=1,speed=200,warn=.45 if i%8==0 else 0,to=(float(o[0]+o[1]*.8),float(o[1]-o[0]*.8)))
    X.trail(S,X.blade(k,'marteau',a*.45+b*.55,b),.75,2.35,.20,(1.,.16,.04),3.6,'marteau')
    for i in on[::4]: x,y,z=HP[i]; S.dust(T[i],x,y,5,6,2.0,(.17,.13,.11),up=1.5,life=1.,a=.2); sparks(S,T[i],x,y,base+z-1.,4,5.,(12.,3.4,.5))
    S.lamp(lambda t:np.array([pos(t)[0],y0-3.6,base+2.6]),lambda t:1300*k01(.7,1.,t)*(1-k01(2.2,2.6,t)),(1.,.40,.14),1.); S.lamp(lambda t:np.array([f+7,y0+6,base+5]),lambda t:9000,(1.,.34,.10),3.); S.shake=lambda t:.14+.75*k01(.9,1.1,t)*(1-k01(2.6,3.2,t)); S.cam=C([(0,f-3.0,y0-14.4,base+6.0),(1.3,f-3.4,y0-13.6,base+7.0),(3.6,f-7.6,y0-11.6,base+5.4)]); S.to=C([(0,f+1.6,y0,base+2.4),(1.3,f-.4,y0,base+2.1),(3.6,f-3.0,y0,base+2.8)]); S.fov=lambda t:56.
    K.go(S,bt,3.,flags=4,absent=(52,43))
def p32(S):
    """The golem stands in his way. Once."""
    with K.quiet(S): Q.p19(S)
    S.occ=[]; y0=16.; f=front(y0); TI=1.74
    def b(w):
        K.eye(S,w,1.3); w.boss(lambda t:(f+3.2,y0),1,2.0,5,7.,40.); w.solid+=[(f-2.6,y0,2.),(f-5.,y0,2.)]; hole=lambda x,y:abs(y-y0)<3. and x>f-12
        w.unit(VK,0,box(f-22,f-3.5,y0-10,y0+13,1.8,1.8,hole),90,[(-99,'fight')]); w.unit(AR,0,box(f-28,f-23,y0-10,y0+13),90,[(-99,'shoot')]); w.unit(LK,1,box(f+8,f+17,y0-11,y0+14),-90,[(-99,'follow',.8)]); w.unit('titan_de_korvath',1,[(f+11,y0+8)],-90,[(-99,'follow',.8)]); w.blast(TI,f+.4,y0,10.5,9.,7.5,side=1,speed=25,warn=.55)
    K.go(S,b,2.5,flags=4)
def ysm(S,y0,dx): return front(y0)+dx,y0
def p33(S):
    """Ysmera, the left arm, comes down. Every bow turns to her; no arrow arrives."""
    with K.quiet(S): Q.p20(S)
    S.occ=[]; y0=22.; f=front(y0)+3; z=L0(S,f,y0); zy=C([(-2,z+34),(0,z+22),(1.4,z+12),(2.6,z+HOV+.5),(3.6,z+HOV),(6,z+HOV)]); lane=lambda x,y:abs(x-f+4.2)<2. and y<5
    def b(w):
        K.eye(S,w,1.3); w.boss(lambda t:(f,y0),1,2.4,4,8.,50.,z=lambda t:float(zy(np.array([t]))[0,0])+2.8,veil=3.4); w.unit(VK,0,box(f-15,f+13,6,15,1.8,1.8,lane),180,[(-99,'fight')],way=UP); w.unit(AR,0,box(f-16,f+13,-1.5,5,1.7,1.7,lane),180,[(-99,'hold'),(-1.2,'volley'),(2.4,'shoot')],way=UP); w.unit(MA,0,box(f-14,f+12,-5,-4,2.6,2,lane),180,[(-99,'shoot')],way=UP); w.unit(LK,1,box(f-20,f+22,30,40,1.7,1.8),0,[(-99,'march',.8)],way=DOWN)
    K.go(S,b,2.,flags=0)
def p34(S):
    """Her chains."""
    with K.quiet(S): Q.p21(S)
    S.occ=[]; y0=22.; f=front(y0)+2; z=L0(S,f,y0); CA=[(-6.2,10.5),(-4.4,8.0),(2.4,9.8),(4.4,7.6),(7.,10.8),(-8.4,13.5)]
    def b(w):
        K.eye(S,w,1.3); w.solid+=[(f+x,y+.3,1.0) for x,y in CA]; hole=lambda x,y:any(math.hypot(x-f-a,y-c)<1.7 for a,c in CA) or abs(x-f+5)<2.2 and y<4
        w.boss(lambda t:(f,y0),1,2.6,5,9.5,50.,z=z+HOV+2.8,veil=3.4); w.unit(VK,0,box(f-15,f+13,4.5,14,1.8,1.8,hole),180,[(-99,'fight')],way=UP); w.unit(AR,0,box(f-15,f+13,-1.5,4,1.7,1.7,hole),180,[(-99,'shoot')],way=UP); w.unit(LK,1,box(f-20,f+22,27,38,1.7,1.8),0,[(-99,'march',.9)],way=DOWN)
        for i,(x,y) in enumerate(CA): w.blast(.62+.10*i+.42+2.32,f+x*.9,y+1.2,.9,2.,2.,side=1,warn=0)
    K.go(S,b,2.5,flags=0)
def p35(S):
    """Her ray opens the veils and the ranks. They shoot, they run, they come back."""
    with K.quiet(S,stand=True,burn=True): R.p35(S)
    S.occ=[]; y0=30.; f=front(12); base=L0(S,f,12); t0,t1=.78,3.35; B_=C([(-1,f+6.5,11.),(t0,f+6.5,11.),(1.3,f+2.5,12.6),(1.9,f-3.6,11.2),(2.7,f-10.5,12.8),(t1,f-16.5,11.4),(9,f-17,11.4)]); dom=(f-3.4,12.,4.6)
    def b(w):
        K.eye(S,w,1.3); w.solid.append((dom[0],dom[1],4.2)); w.boss(lambda t:(f+9,y0),1,2.6,0,12.,50.,z=base+10.); w.unit(VK,0,box(f-19,f+9,5.4,20,1.8,1.8,lambda x,y:math.hypot(x-dom[0],y-dom[1])<5.),150,[(-99,'fight')],way=(.4,1.)); w.unit(AR,0,box(f-19,f+8,.4,5,1.7,1.7),160,[(-99,'shoot')],way=UP); w.unit(LK,1,box(f+12,f+20,4,24),-90,[(-99,'charge',2.4),(1.5,'fight')])
        w.fire(lambda t:[(*map(float,B_(np.array([t-.03*q]))[0]),2.1) for q in range(4)] if t0<t<t1+.1 else [],1,.6)
    K.go(S,b,2.5,flags=0)
def p36(S):
    """The sky burns at her word."""
    rec=[]; old=X.pillar; X.pillar=lambda S,x,y,t,*a,**k:(rec.append((t,x,y)),old(S,x,y,t,*a,**k))[1]
    try:
        with K.quiet(S): Q.p22(S)
    finally: X.pillar=old
    S.occ=[]; f=front(16); z=L0(S,f,14)
    def b(w):
        K.eye(S,w,1.2); w.boss(lambda t:(f+7,34.),1,2.6,0,10.,60.,z=z+12.); w.unit(VK,0,box(f-20,f+9,1,26,1.95,1.95),170,[(-99,'fight')],way=UP); w.unit(AR+MA,0,box(f-20,f+6,-5,0,1.8,1.8,lambda x,y:abs(x-f+6.6)<3),180,[(-99,'shoot')],way=UP); w.unit(LK,1,box(f+13,f+22,0,28),-90,[(-99,'charge',2.6),(1.5,'fight')])
        w.fire(lambda t:[(x,y,2.4) for q,x,y in rec if q<t<q+.7],1,.55)
    K.go(S,b,2.5,flags=4)
# ---------------------------------------------------------------------------- the Chief
def walker(S,dist,y0,x0,t0,t1,per=1.42,turn=0.,look=None,drag=True):
    """He walks along -x, the blade in the dust. dist(T): how far."""
    path=lambda T:np.stack([x0-dist(np.atleast_1d(T))[:,0],np.full(len(np.atleast_1d(T)),y0)],1); yaw=lambda T:np.full(len(np.atleast_1d(T)),-90.+turn); P=PT.walk_plants(path,yaw,t0,t1,per,.36); a=np.asarray(path(np.array([t0-1.])))[0]
    for d,s in (('R',1),('L',-1)): P[d]=[(-9,a[0]+(.1 if d=='R' else -.1),y0+.38*s,-90-8*s)]+P[d]
    c=CH.Chief(path,yaw,P,look=look or [(-9,0,4,0),(t0+1,-7,4,0),(t0+2.2,8,3,0),(t0+3.4,0,3,0)]); c.z0=L0(S,x0,y0); H,D=CH.TRAIL if drag else CH.GARDE; c.key(-3,H,D,(-6,-9,3,0,.0,0)); c.key(20,H,D,(-6,-9,3,0,.0,0)); p=c.make(); S.beings.append(p)
    if drag:
        a_,b_=X.ends(p.sk,'espadon')
        def late(S):
            g=X.blade(p,'espadon',a_,b_)
            for t in np.arange(-.2,S.Tw,.03): q=g(np.array([t]))[1][0]; (sparks(S,t,q[0],q[1],c.z0+.08,3,2.6,(12.,2.6,.6)) if q[2]<c.z0+.6 else None)
        S.late.append(late)
    return p,P
def p37(S):
    """The Legion opens. He walks."""
    y0=10.; f=front(y0); v=1.45
    R.p37(S); S.beings=[b for b in S.beings if b.name!='chef_des_legions']; S.late=[]; S.steps=[]; dist=PT.pchip([(-3,0),(-.7,0.),(-.2,.45),(0.3,1.15),(8,1.15+v*7.7)]); x0=f+12.5; p,P=walker(S,lambda T:dist(T),y0,x0,-.35,S.Tw+1.2,1.42)
    ev=sorted(q[0] for d in 'RL' for q in P[d][1:])
    for t in ev: x=x0-float(dist(np.array([t+.2]))[0,0])-.3; S.dust(t,x,y0,10,3.,1.2,(.17,.12,.10),up=1.2,life=1.,a=.28); sparks(S,t,x,y0,L0(S,x,y0)+.15,8,2.4,(9.,2.6,.4))
    S.steps=[(t,'R') for t in ev]
    X_=lambda t:x0-float(dist(np.array([t]))[0,0]); S.shake=lambda t:.07+.5*sum(math.exp(-(t-q)*7) for q in ev if t>=q); S.focus=(lambda t:float(np.linalg.norm(np.array([X_(t),y0,p.c0 if hasattr(p,'c0') else 0])[:2]-np.array(S.cam(t))[:2])),1.6)
def field(S,y0,seed,x=30.):
    f=front(y0)-2; flat(S,f-44,f+24,-18,40); clear(S,f-80,f+4,-40,56); ruin(S,lambda x_,y:x_<f+7 and abs(y-y0)<19 or y<y0+3,seed,.36,14,(8,36,-20,50)); zone(S,(-30,20,-10,34,0,10),560); return f,L0(S,f,y0)
def p38(S):
    """They come at him from every side. Three strokes that are one."""
    y0=10.; f,z=field(S,y0,9); ts=.55; ramp(S,[(-1,1.),(3.9,1.),(4.45,.42),(5.0,.40),(5.8,.9),(9,1.)])
    dist=PT.pchip([(-3,0),(-.9,0.),(.4,.7),(1.1,1.2),(2.5,2.3),(3.6,3.2),(4.7,3.9),(5.6,4.0),(12,4.0)]); xs=f+2.6; path=lambda T:np.stack([xs-dist(np.atleast_1d(T))[:,0],np.full(len(np.atleast_1d(T)),y0)],1); yaw=lambda T:np.full(len(np.atleast_1d(T)),-90.); P={'R':[(-3,xs+.15,y0+.42,-98)],'L':[(-3,xs,y0-.42,-82)]}
    for t,d in ((-.55,'L'),(.15,'R'),(ts+.30,'L'),(ts+1.72,'R'),(ts+2.9,'R'),(ts+3.98,'L'),(ts+5.1,'R')): s=-1 if d=='L' else 1; x=xs-float(dist(np.array([t+.34]))[0,0]); P[d].append((t,x-(.34 if t>ts else 0),y0+.38*s,-90-9*s))
    c=CH.Chief(path,yaw,P,look=[(-9,0,4,0),(ts+.2,-16,6,0),(ts+.7,16,3,0),(ts+1.7,-4,4,0),(ts+2.2,-18,3,0),(ts+3.2,0,-4,0),(ts+4.1,0,14,0),(ts+5.4,0,5,0)]); c.z0=z; mk=CH.strokes(c,ts); p=c.make(); S.beings.append(p); a,b=X.ends(p.sk,'espadon'); up,bk,dn=mk['up'],mk['back'],mk['down']; S.marks=dict(coup0=up,coup1=bk,coup2=dn,cercle=dn+.12); X.trail(S,X.blade(p,'espadon',a*.6+b*.4,b),up-.3,dn+.15,.14,(1.,.05,.025),3.,'lame'); at=lambda t:np.asarray(path(np.array([t])))[0]
    def late(S):
        g=X.blade(p,'espadon',a,b); q=g(np.array([dn+.03]))[1][0]; S.dust(dn,q[0],q[1],60,17,2.4,(.15,.11,.09),up=3,life=1.1,a=.3); sparks(S,dn,q[0],q[1],z+.3,130,10.,(12.,2.8,.6))
        for t in np.arange(-.2,up-.1,.02): e=g(np.array([t]))[1][0]; (sparks(S,t,e[0],e[1],z+.08,3,2.6,(12.,2.6,.6)) if e[2]<z+.5 else None)
    S.late.append(late); cx,cy=at(dn); crack=[(dn+.05+r/46.,cx-r,cy+.5*math.sin(r*.7)-.25,1.25) for r in np.arange(4.2,27,.9)]; s2=S.scorch(crack,1.3,tree=False); S.blaze(s2,S.Tw,.8,hold=2.4)
    for t,x,y,_ in crack[::3]: S.lamp(lambda t_,x=x,y=y:np.array([x,y,z+1.4]),lambda t_,t=t:0. if t_<t else 3600*math.exp(-(t_-t)*1.6),(1.,.36,.10),1.); sparks(S,t,x,y,z+.4,26,8.,(12.,3.,.6)); S.dust(t,x,y,8,6,1.9,(.15,.11,.09),up=6,life=1.,a=.26)
    def b_(w):
        K.eye(S,w,1.4); w.boss(lambda t:tuple(map(float,at(t))),1,1.7,16,5.6,44.); w.sight=5.; hole=lambda x,y:math.hypot(x-xs,y-y0)<4.4 or (y<y0-5.5 and x>f-4)
        w.solid+=[(f+q,y0-7.6,3.) for q in(-10,-7,-4,-1,2)]+[(f+q,y0-11.,3.) for q in(-9,-6,-3)]; w.unit(VK+['gardien_espadon','gardien_gantelets'],0,box(f-22,f+1.5,y0-4,y0+15,1.8,1.8,hole),90,[(-99,'fight')]); w.unit(AR,0,box(f-29,f-23.5,y0-10,y0+13),90,[(-99,'shoot')]); w.unit(MA,0,box(f-32,f-31,y0-9,y0+13,2,2.6),90,[(-99,'shoot')]); w.unit('golem_de_selenite',0,[(f-14,y0+11),(f-15,y0-8)],90,[(-99,'fight')]); w.unit(LK,1,box(f+7.5,f+17,y0-9,y0+15),-90,[(-99,'follow',.75)]); w.unit(LK,1,box(f+1,f+7,y0+10,y0+20),-90,[(-99,'charge',2.4),(1.,'fight')])
        for t,(a0,a1),r,up_ in ((up,(285,95),5.3,5.),(bk,(80,275),5.5,4.6)): x,y=at(t); w.strike(t-.14,float(x),float(y),a0,a1,0.,r,9.,up_,.24,.45,1,warn=.45)
        for t,x,y,_ in crack[:]: w.blast(t,x,y,1.7,7.,8.,side=1,speed=90,warn=.3)
        x,y=at(dn); w.blast(dn,float(x)-3.4,float(y),2.6,8.,6.,side=1,speed=60,warn=.4)
    for t in (up,bk): x,y=at(t); S.lamp(lambda q,x=x:np.array([x-1.6,y0-2.8,z+2.4]),lambda q,t=t:0. if q<t-.05 else 1500*math.exp(-(q-t+.05)*8),(1.,.16,.07),1.)
    lens(S,f-2,.5,z+4,600); S.lamp(lambda t:np.array([cx-3.,cy-1.5,z+1.6]),lambda t:0. if t<dn else 5200*math.exp(-(t-dn)*5),(1.,.24,.08),1.); Y=lambda t:float(at(S.clock(t)-.2)[0]); S.cam=C([(0,f-4.8,y0-10.6,z+2.9),(1.4,f-5.4,y0-10.2,z+2.8),(3.2,f-5.2,y0-10.8,z+3.0),(5.1,f-5.6,y0-11.2,z+3.4),(6.4,f-6.6,y0-11.2,z+3.8)]); S.to=C([(0,f+.6,y0,z+2.6),(1.4,f-.6,y0,z+2.5),(3.2,f-1.4,y0,z+2.6),(5.1,f-3.6,y0,z+2.2),(6.4,f-4.6,y0,z+2.3)]); S.fov=lambda t:57.; S.shake=lambda t:.10+sum(.45*math.exp(-(S.clock(t)-h)*7) for h in (up,bk) if S.clock(t)>=h)+(1.5*math.exp(-(S.clock(t)-dn)*5) if S.clock(t)>=dn else 0)
    K.go(S,b_,2.6,flags=4)
def stander(S,f,z,y0,tg,seated=False,plant=None,beast=(1.05,2.75),opened=None,look=None,turn=None):
    """He stands, the blade in the ground under his right hand, the left arm reaching for his prey."""
    P={'R':[(-3,f-.30,y0+.46,-106)],'L':[(-3,f+.28,y0-.40,-82)]}; yaw=turn or (lambda T:np.full(len(np.atleast_1d(T)),-90.)); c=CH.Chief(lambda T:np.tile([f,y0],(len(np.atleast_1d(T)),1)).astype(float),yaw,P,look=look or [(-9,0,4,0),(9,0,4,0)]); c.z0=z
    if plant is None: c.key(-9,(-.84,-.56,2.34),(.0,.02,-1.),(-8,-14,3,0,.03,.02)); c.key(12,(-.84,-.56,2.34),(.0,.02,-1.),(-8,-14,3,0,.03,.02)); c.left(-9,(1.04,-.04,1.80)); c.left(12,(1.06,-.1,1.84)); c.aim=(tg,PT.pchip([(-9,1),(12,1)]))
    else: CH.plant_sword(c,plant); c.key(12,(-.84,-.56,2.34),(.0,.02,-1.),(-8,-14,3,0,.03,.02)); c.left(-2,(1.04,-.04,1.80)); c.left(plant,(1.06,-.1,1.84)); c.aim=(tg,PT.pchip([(-1,0),(beast[0]+.05,0),(beast[1]-.55,1),(12,1)]))
    p=c.make(); p.edits.append(CH.beast(*((-9.,-8.) if seated else beast),tg,opened or (lambda T:0*np.asarray(T,float)))); S.beings.append(p); return p
def last(w,f,y0,z,dare=9,ring=9.,back=True):
    """What is left of the Vale, and what comes behind him."""
    w.boss(lambda t:(f,y0),1,1.7,dare,ring,46.); w.sight=5.; w.unit(VK,0,box(f-23,f-9.5,y0-10,y0+13,1.8,1.7),90,[(-99,'fight')]); w.unit(AR,0,box(f-30,f-24.5,y0-11,y0+13),90,[(-99,'shoot')]); w.unit(MA,0,box(f-33,f-32,y0-10,y0+13,2,2.5),90,[(-99,'shoot')]); w.unit('golem_de_selenite',0,[(f-17,y0-9),(f-16,y0+12)],90,[(-99,'fight')])
    if back: w.unit(LK,1,box(f+8,f+19,y0-12,y0+16),-90,[(-99,'follow',.6)]); w.unit('titan_de_korvath',1,[(f+13,y0-9),(f+13,y0+11)],-90,[(-99,'follow',.6)])
def p39(S):
    """The blade goes into the ground. The dragon goes down over his chest and closes on his hand."""
    y0=10.; f,z=field(S,y0,10); tg=lambda T:np.stack([np.full(len(np.atleast_1d(T)),f-14.),np.full(len(np.atleast_1d(T)),y0+1.),np.full(len(np.atleast_1d(T)),z+1.3)],1); p=stander(S,f,z,y0,tg,False,.6,(1.05,2.75),lambda T:.9*M.sm(3.35,3.8,np.asarray(T)),[(-9,0,4,0),(1.0,0,5,0),(1.6,16,14,0),(2.6,10,4,0),(3.4,2,3,0)]); gather(S,p,3.35,4.95,150)
    S.dust(.6,f-.8,y0+1.1,26,7,1.6,(.16,.12,.10),up=2,life=1.,a=.28); sparks(S,.6,f-.8,y0+1.1,z+.2,50,6.,(12.,2.8,.6)); S.lamp(lambda t:np.array([f-4.,y0-4.,z+5.]),lambda t:420,(1.,.60,.40),1.); S.lamp(lambda t:np.array([f+4,y0+3.4,z+6.]),lambda t:3000*(1+.2*wob(t,2,6)),(1.,.30,.08),1.); S.dark=lambda t:.78
    S.cam=C([(0,f-6.0,y0-4.6,z+3.0),(1.0,f-5.9,y0-4.4,z+3.6),(2.6,f-6.0,y0-4.2,z+3.7),(4.9,f-6.6,y0-3.4,z+3.3)]); S.to=C([(0,f,y0,z+2.8),(1.0,f-.1,y0-.1,z+3.7),(2.6,f-.5,y0-.4,z+3.6),(4.9,f-1.2,y0-.7,z+3.5)]); S.fov=lambda t:46-6*k01(2.6,4.8,t); S.shake=lambda t:.04+.6*math.exp(-abs(t-.62)*7)+.15*k01(3.6,4.8,t); S.focus=(lambda t:float(np.linalg.norm(np.array(S.cam(t))-np.array(S.to(t)))),2.2)
    def b(w): w.unit(LK,1,box(f+7,f+18,y0-12,y0+16),-90,[(-99,'follow',.5)]); w.unit('titan_de_korvath',1,[(f+13,y0-6),(f+12,y0+9)],-90,[(-99,'follow',.5)])
    K.go(S,b,2.,flags=4,arrows=False)
def p40(S):
    """He chooses. They charge all the same."""
    y0=10.; f,z=field(S,y0,11); ty=PT.pchip([(-3,-8.),(.35,-8.),(1.5,5.),(2.1,-1.),(12,-1.)]); tg=lambda T:np.stack([np.full(len(np.atleast_1d(T)),f-13.),y0+ty(T)[:,0],np.full(len(np.atleast_1d(T)),z+1.4)],1); p=stander(S,f,z,y0,tg,True,None,opened=lambda T:.25+.75*M.sm(1.7,2.5,np.asarray(T)),look=[(-9,-14,4,0),(.35,-14,4,0),(1.5,12,4,0),(2.1,-2,3,0),(9,-2,3,0)]); gather(S,p,1.5,2.8,260)
    S.lamp(lambda t:np.array([f+.6,y0-3.8,z+5.6]),lambda t:620,(1.,.55,.36),.8); S.dark=lambda t:.80; S.cam=C([(0,f+2.7,y0-3.5,z+4.9),(2.8,f+1.7,y0-3.2,z+4.6)]); S.to=C([(0,f-10,y0-1.2,z+2.0),(1.4,f-10,y0+1.0,z+2.0),(2.8,f-10,y0-.4,z+2.1)]); S.fov=lambda t:52-6*k01(0,2.8,t); S.shake=lambda t:.06+.2*k01(1.4,2.8,t); S.focus=(lambda t:3.8+11.*k01(.25,.95,t)-10.6*k01(1.75,2.25,t),2.4)
    K.go(S,lambda w:last(w,f,y0,z,8,7.5,False),2.4,flags=4)
def breath_on(S,p,tg,t0,t1,f,y0,z,R1=30.):
    """The land that burns under the breath; where it is, for those who run."""
    P0=np.array([f-1.6,y0]); path=[]
    def way(t): a=tg(np.array([t]))[0][:2]-P0; return a/np.linalg.norm(a)
    for t in np.linspace(t0,t1,int((t1-t0)*40)):
        a=way(t)
        for r in np.arange(5.,R1,2.1): path.append((t+r/52.,P0[0]+a[0]*r,P0[1]+a[1]*r,.9+.07*r))
    s2=S.scorch(path,.9); S.blaze(s2,S.T,.62,hold=3.4)
    def fire(t):
        if not t0-.05<t<t1+.5: return []
        a=way(np.clip(t,t0,t1)); lo=max(3.,(t-t1)*52); hi=min(R1,(t-t0)*52); return [(float(P0[0]+a[0]*r),float(P0[1]+a[1]*r),1.0+.075*r) for r in np.arange(lo,hi,1.9)]
    return fire
def p41(S):
    """The hand opens its jaws."""
    y0=10.; f,z=field(S,y0,11); t0,t1=.55,3.7; ty=PT.pchip([(-3,8.5),(t0,8.5),(1.5,4.),(2.6,-3.),(t1,-9.),(12,-9.5)]); tg=lambda T:np.stack([np.full(len(np.atleast_1d(T)),f-14.),y0+ty(T)[:,0],np.full(len(np.atleast_1d(T)),z+1.0)],1); p=stander(S,f,z,y0,tg,True,None,opened=lambda T:M.sm(-.4,.3,np.asarray(T))*(1-M.sm(t1+.1,t1+.5,np.asarray(T))),look=[(-9,14,4,0),(t0,14,4,0),(2.6,-6,4,0),(t1,-16,4,0),(9,-16,4,0)],turn=lambda T:-90-.35*np.degrees(np.arctan2(ty(np.atleast_1d(T))[:,0],14.))); fire_hand(S,p,t0,t1,2500,1.15,5200); gather(S,p,-.2,t0,260); fi=breath_on(S,p,tg,t0,t1,f,y0,z)
    S.lamp(lambda t:np.array([f-1.6,y0-4.6,z+4.6]),lambda t:420,(1.,.55,.32),1.); S.dark=lambda t:.82; S.cam=C([(0,f-3.6,y0-9.6,z+4.0),(1.2,f-4.8,y0-11.4,z+4.4),(2.6,f-6.4,y0-14.2,z+5.6),(4.4,f-7.5,y0-17.4,z+7.2)]); S.to=C([(0,f-1.4,y0,z+3.0),(1.2,f-3.4,y0,z+2.4),(2.6,f-6.4,y0,z+1.4),(4.4,f-7.5,y0,z+1.2)]); S.fov=lambda t:56+4*k01(.5,1.2,t); S.shake=lambda t:.10+.75*k01(t0,t0+.15,t)*(1-.7*k01(t1,t1+.5,t))
    def b(w): K.eye(S,w,1.4); last(w,f,y0,z,10,8.); w.fire(fi,1,.65)
    K.go(S,b,2.6,flags=4)
def p42(S):
    """From above: one man, and a field of fire."""
    y0=10.; f,z=field(S,y0,11); t0,t1=.05,3.0; ty=PT.pchip([(-3,-10.),(t0,-10.),(1.5,-1.),(t1,10.),(12,10.5)]); tg=lambda T:np.stack([np.full(len(np.atleast_1d(T)),f-14.),y0+ty(T)[:,0],np.full(len(np.atleast_1d(T)),z+.8)],1); p=stander(S,f,z,y0,tg,True,None,opened=lambda T:1-M.sm(t1+.1,t1+.5,np.asarray(T)),look=[(-9,-16,4,0),(t0,-16,4,0),(t1,14,4,0),(9,14,4,0)],turn=lambda T:-90-.35*np.degrees(np.arctan2(ty(np.atleast_1d(T))[:,0],14.))); fire_hand(S,p,t0,t1,2600,1.35,6500); fi=breath_on(S,p,tg,t0,t1,f,y0,z,34.); S.dark=lambda t:.84; S.cam=C([(0,f+5.,y0-20,z+16.),(3.6,f-3.,y0-24,z+20.)]); S.to=C([(0,f-9,y0-1,z+0),(3.6,f-13,y0+1.5,z+0)]); S.fov=lambda t:58.; S.shake=lambda t:.18+.25*k01(.2,.6,t)
    def b(w): last(w,f,y0,z,12,8.); w.unit(VK,0,box(f-22,f-8,y0+13,y0+22,1.9,1.8)+box(f-22,f-8,y0-19,y0-10,1.9,1.8),90,[(-99,'fight')]); w.unit(LK,1,box(f+8,f+19,y0-22,y0-12)+box(f+8,f+19,y0+16,y0+24),-90,[(-99,'charge',2.2),(1.2,'fight')]); w.fire(fi,1,.7)
    K.go(S,b,2.6,flags=6,mid=64)
# ---------------------------------------------------------------------------- those who are left
def p43(S):
    """The horn of the retreat. The bows cover those who run; the Legion is on their heels."""
    old=Q.ruin; f=front(6); Q.ruin=lambda S,keep,*a,**k:old(S,lambda x,y:x<f+19,*a,**k)
    try:
        with K.quiet(S): Q.p26(S)
    finally: Q.ruin=old
    S.occ=[]; S.beings=[b for b in S.beings if b.name!='cavalier_jade']; f=front(6); X0=f-10; z=L0(S,X0-2,0); S.cam=lambda t:np.array([X0-2.*t-2.4+.3*t,-7.0,z+3.3]); S.to=lambda t:np.array([X0-2.*t+3.4+.4*t,5.4,z+1.3])
    def b(w):
        run=(-1.,0.); [w.boss(lambda t,x=x,y=y:(X0+x-1.95*(t+.7),y+.45),2,1.25,0,3.,.1) for x,y in ((4.6,1.4),(8.4,4.6),(12.,2.2),(6.4,3.0))]; w.unit(VK+['prismiste','soigneuse_ivoire'],0,box(X0-1,X0+13,7.,40,1.9,1.9),-90,[(-99,'flee',2.9)],way=run); w.unit(AR,0,box(X0+13.6,X0+17,6,40,1.7,1.8),90,[(-99,'shoot'),(1.0,'flee',3.2)],way=run); w.unit(VK,0,box(X0+18,X0+21.6,4,42,1.8,1.7),90,[(-99,'fight'),(2.2,'back',1.6)],way=(1.,0)); w.unit('golem_de_selenite',0,[(X0+18,9.),(X0+18,24.),(X0+18,38)],90,[(-99,'fight')],way=(1.,0)); w.unit(LK,1,box(X0+23.4,X0+38,2,44,1.8,1.7),-90,[(-99,'fight')])
    K.go(S,b,2.6,flags=4)
def p44(S):
    """The last shields."""
    with K.quiet(S): Q.p27(S)
    S.occ=[]; y0=8.; f=front(y0)-11
    def b(w):
        K.eye(S,w,1.2); w.solid+=[(f+q,y,1.5) for q in(-1.6,1.4,4.2) for y in np.arange(y0-4.2,y0+5.4,1.6)]; w.unit(LK,1,box(f+7.6,f+21,y0-9,y0+27,1.7,1.7),-90,[(-99,'follow',.9)]); w.unit(LK,1,box(f+1.5,f+7,y0+7,y0+27),-90,[(-99,'charge',2.6)]); w.unit(VK,0,box(f-5,f+1,y0+7,y0+26),90,[(-99,'fight'),(1.6,'back',1.1)]); w.unit(AR,0,box(f-12,f-6.5,y0-4,y0+24),90,[(-99,'shoot'),(2.0,'back',1.6)]); w.unit(VK,0,box(f-26,f-14,y0-6,y0+26,2.2,2.2),-90,[(-99,'flee',2.8)],way=(-1.,0)); w.unit('titan_de_korvath',1,[(f+17,y0-3),(f+17,y0+9),(f+17,y0+20)],-90,[(-99,'follow',.9)])
    K.go(S,b,2.,flags=5)
def p45(S):
    """The Vale is not dead. Behind, four shadows before the blaze."""
    R.p45(S); y0=16.; f=front(y0); S.beings=[b for b in S.beings if b.name!='chef_des_legions']; dist=PT.pchip([(-3,0),(-.8,0),(0,.9),(2.2,3.9),(2.9,4.5),(3.4,4.6),(12,4.6)]); walker(S,dist,y0,f+2.2,-.55,2.5,1.36,look=[(-9,0,4,0),(3.4,0,3,0),(4.6,0,-3,0),(9,0,-2,0)])
