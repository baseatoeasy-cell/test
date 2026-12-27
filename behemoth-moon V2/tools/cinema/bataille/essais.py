"""Trials of the Chief alone: 91 the blade, 92 the hand."""
import math,numpy as np
import anim as M, vivants as V, pantin as PT, chef as CH, magie as X
from plateau import wob,k01,front
import plans as Q
from plans import C,zone,L0,flat,clear,ruin,sparks,flash
def land(S,y0):
    f=front(y0)-2; flat(S,f-30,f+24,-14,36); clear(S,f-70,f+4,-30,50); ruin(S,lambda x,y:math.hypot(x-f,y-y0)<15 or (y<y0+3 and abs(x-f)<20),9,.34); zone(S,(-26,20,-10,34,0,10),420); return f,L0(S,f,y0)
def fire_hand(S,p,t0,t1,rate=2300,reach=1.,E=5200):
    """The breath leaves the back of the mouth, along the muzzle, narrow between the teeth, wide further on."""
    def late(S):
        S.breath(lambda t:CH.throat(p,t)[:2],t0,t1,rate=rate,speed=60,size=(.10,3.0),life=.62*reach,spread=.055); S.breath(lambda t:CH.throat(p,t)[:2],t0,t1,rate=int(rate*.7),speed=70,size=(.07,1.2),life=.42*reach,spread=.022,smoke=False)
        for u,r in ((0,2.4),(1,8.),(2,16.)): S.lamp(lambda t,r=r:CH.throat(p,float(np.clip(t,t0,t1)))[2]+CH.throat(p,float(np.clip(t,t0,t1)))[1]*r+np.array([0,0,.6]),lambda t,r=r:(E*.35 if r<3 else E*(.6+r*.05))*k01(t0+r/60,t0+r/60+.12,t)*(1-k01(t1+r/70,t1+r/70+.22,t))*(1+.22*wob(t,r,9)),(1.,.42,.10),1.4)
    S.late.append(late)
def gather(S,p,t0,t1,E=160):
    g=S.g
    def late(S):
        for t in np.linspace(t0,t1,int((t1-t0)*60)):
            _,v,o=CH.throat(p,t); w=(t-t0)/(t1-t0); n=int(2+6*w); q=g.normal(size=(n,3)); q/=np.linalg.norm(q,axis=1,keepdims=True); r=.7+.7*g.random(n); S.sim.add(n,t0=t,life=.24,x=o[0]+q[:,0]*r,y=o[1]+q[:,1]*r,z=o[2]+q[:,2]*r,vx=-q[:,0]*r*4,vy=-q[:,1]*r*4,vz=-q[:,2]*r*4,drag=.1,rise=0.,s0=.026,s1=.018,a=1.,kind=2,r=11.,g=3.2,b=.5); m=max(1,int(3*w)); q=g.normal(size=(m,3))*.05; S.sim.add(m,t0=t,life=.14+.08*g.random(m),x=o[0]+q[:,0],y=o[1]+q[:,1],z=o[2]+q[:,2],vx=v[0]*.6,vy=v[1]*.6,vz=v[2]*.6+.4,drag=1.,rise=1.2,s0=.05+.09*w,s1=.05+.18*w,heat=1.,a=.8,kind=0)
    S.late.append(late); S.lamp(lambda t:CH.throat(p,t)[2]+CH.throat(p,t)[1]*.35,lambda t:E*k01(t0,t1,t)**2*(1+.3*wob(t,6,12))*(1-k01(t1+.05,t1+.2,t)),(1.,.40,.12),.25)
def p91(S):
    y0=10.; f,z=land(S,y0); dist=PT.pchip([(-3,0),(-1.2,0.),(1.9,3.0),(3.0,4.0),(4.1,5.0),(5.4,5.35),(6.4,5.4),(12,5.4)]); xs=f+3.; path=lambda T:np.stack([xs-dist(T)[:,0],np.full(len(np.atleast_1d(T)),y0)],1); yaw=lambda T:np.full(len(np.atleast_1d(T)),-90.); P={'R':[(-3,xs+.15,y0+.42,-98)],'L':[(-3,xs,y0-.42,-82)]}
    for t,d in ((-.55,'R'),(.15,'L'),(.90,'R'),(1.68,'L'),(2.95,'R'),(4.02,'L'),(5.9,'R')): s=-1 if d=='L' else 1; x=xs-float(dist(np.array([t+.34]))[0,0]); P[d].append((t,x-(.34 if t in(1.68,4.02,2.95) else 0),y0+.36*s,-90-9*s))
    c=CH.Chief(path,yaw,P,look=[(-9,0,4,0),(1.2,-6,4,0),(1.9,12,2,0),(3.0,-10,2,0),(4.,0,-6,0),(4.35,0,12,0),(6.0,0,6,0),(7,8,3,0)]); c.z0=z; mk=CH.strokes(c,1.45); p=c.make(); S.beings.append(p); a,b=X.ends(p.sk,'espadon'); X.trail(S,X.blade(p,'espadon',a*.6+b*.4,b),mk['up']-.3,mk['down']+.15,.13,(1.,.05,.025),2.6,'lame')
    def late(S):
        g=X.blade(p,'espadon',a,b)
        for t in np.arange(-.2,1.2,.02): q=g(np.array([t]))[1][0]; (sparks(S,t,q[0],q[1],z+.08,3,2.6,(12.,2.6,.6)) if q[2]<z+.5 else None)
        t=mk['down']; q=g(np.array([t+.03]))[1][0]; S.dust(t,q[0],q[1],60,17,2.4,(.15,.11,.09),up=3,life=1.1,a=.3); sparks(S,t,q[0],q[1],z+.3,110,9.,(12.,2.8,.6)); S.lamp(lambda t_,q=q:np.array([q[0],q[1],z+1.4]),lambda t_:0. if t_<t else 5200*math.exp(-(t_-t)*6),(1.,.22,.08),1.)
    S.late.append(late); Y=lambda t:xs-float(dist(np.array([t-.2]))[0,0])*.92; S.cam=lambda t:np.array([Y(t)-9.6+.35*t,y0-10.6+.3*t,z+2.5]); S.to=lambda t:np.array([Y(t)-1.3,y0+.1,z+2.95]); S.fov=lambda t:52.; S.shake=lambda t:.05+1.1*math.exp(-(t-mk['down'])*5)*(t>=mk['down'])
def p92(S):
    y0=10.; f,z=land(S,y0); P={'R':[(-3,f-.30,y0+.46,-106)],'L':[(-3,f+.28,y0-.40,-82)]}; one=lambda v:(lambda T:np.tile(np.array(v,float),(len(np.atleast_1d(T)),1))); c=CH.Chief(one((f,y0)),lambda T:np.full(len(np.atleast_1d(T)),-90.),P,look=[(-9,0,4,0),(1.0,0,5,0),(1.6,16,14,0),(2.6,10,4,0),(3.4,4,3,0)]); c.z0=z; CH.plant_sword(c,.6); c.key(12,(-.84,-.56,2.34),(.0,.02,-1.),(-8,-14,3,0,.03,.02)); c.left(-2,(1.04,-.04,1.80)); c.left(.6,(1.06,-.1,1.84)); ty=PT.pchip([(-3,2.),(3.6,2.),(4.6,3.5),(6.4,-3.2),(12,-3.2)]); tg=lambda T:np.stack([np.full(len(np.atleast_1d(T)),f-14.),y0+ty(T)[:,0],np.full(len(np.atleast_1d(T)),z+1.1)],1); c.aim=(tg,PT.pchip([(-1,0),(1.1,0),(2.2,1),(12,1)])); p=c.make(); p.edits.append(CH.beast(1.05,2.75,tg,lambda T:M.sm(3.0,3.45,np.asarray(T))*(1-M.sm(6.5,6.9,np.asarray(T))))); S.beings.append(p); gather(S,p,3.1,3.75); fire_hand(S,p,3.72,6.4)
    S.dust(.6,f-.8,y0+1.1,26,7,1.6,(.16,.12,.10),up=2,life=1.,a=.28); sparks(S,.6,f-.8,y0+1.1,z+.2,50,6.,(12.,2.8,.6)); S.lamp(lambda t:np.array([f-4.,y0-4.,z+5.]),lambda t:420,(1.,.60,.40),1.)
    S.cam=C([(0,f-6.6,y0-6.0,z+3.0),(2.6,f-6.2,y0-6.6,z+3.4),(4.2,f-6.6,y0-8.8,z+3.2),(7.,f-7.4,y0-10.,z+3.4)]); S.to=C([(0,f,y0,z+3.0),(2.6,f-.5,y0-.2,z+3.6),(4.2,f-2.6,y0,z+3.2),(7,f-3.4,y0,z+3.1)]); S.fov=lambda t:48.; S.shake=lambda t:.04+.6*math.exp(-abs(t-.62)*7)+.45*k01(3.7,3.85,t)*(1-k01(6.3,6.7,t))
