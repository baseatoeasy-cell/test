"""IV: wings. Those of the Legion, those of the Vale, and the one that is bigger than all."""
import math,numpy as np
import anim as M, vivants as V, armees as A, magie as X, foule as F
from plateau import wob,k01,front
from vivants import Being,Flier,gaze,jaw
import plans as Q
from plans import C,face,zone,stand,lens,L0,fires,flash,sparks,clear,travel,ATT,free,run_in,colossus,drake,jade,spit,after_fire,Burnt,flat
class Wave:
    """When something that passes along a path reaches a place, and which way it throws. P: (t,x,y,r)."""
    def __init__(s,P,centre=None,way=None): s.P=np.array(P,float); s.c=centre; s.w=way
    def __call__(s,x,y): d=np.hypot(s.P[:,1]-x,s.P[:,2]-y); k=d<s.P[:,3]; return float(s.P[k,0].min()+.01*d[k].min()) if k.any() else 1e6
    def push(s,x,y):
        if s.c is not None: return np.array([x-s.c[0]+.01,y-s.c[1]])
        d=np.hypot(s.P[:,1]-x,s.P[:,2]-y); i=int(d.argmin()); o=np.array([x-s.P[i,1],y-s.P[i,2]]); o=o/(np.linalg.norm(o)+.3); return o+(np.array(s.w) if s.w is not None else 0)
def crystals(S,P,seed=0,size=1.,E=5000):
    """Pillars of jade that burst out of the ground along a path (t,x,y)."""
    g=np.random.default_rng([seed,8])
    for i,(t,x,y) in enumerate(P):
        z=L0(S,x,y); 
        for k in range(4):
            a=g.random()*6.28; r=.2+1.3*g.random()*(k>0); h=(2.6 if k==0 else 1.1+1.2*g.random())*size; d=np.array([math.cos(a)*r*.35,math.sin(a)*r*.35,1.]); d/=np.linalg.norm(d); p=np.array([x+math.cos(a)*r,y+math.sin(a)*r,z]); tt=t+.05*k
            X.shard(S,lambda T,p=p,d=d,h=h,tt=tt:p+d*(h*(-.9+1.35*np.minimum(1,np.maximum(0,(np.asarray(T)-tt)/.13))**.6))[:,None],lambda T,h=h:np.full(len(T),h),tt-.02,99,(.05,.55,.42),1.3,'jadepierre',0.,lambda T,d=d:np.tile(d,(len(T),1)))
        S.dust(t,x,y,14,7,2.,(.12,.22,.18),up=6,life=1.2,a=.32); sparks(S,t,x,y,z+1,34,8.,(1.,8.,4.6)); flash(S,t,x,y,z+.8,8,1.8,3); 
        if i%2==0: S.lamp(lambda t_,x=x,y=y,z=z:np.array([x,y,z+2.4]),lambda t_,t=t:0. if t_<t else E*(.12+math.exp(-(t_-t)*4)),(.25,1.,.6),1.2)
def p19(S):
    """The first drake comes down the line."""
    Q.p11(S); 
def p20(S):
    """Another lands in the middle of the spears."""
    y0=17.; x0=front(y0)-6.5; TI=.98; TS=1.86; flat(S,x0-14,x0+16,-8,40); base=L0(S,x0,y0); clear(S,-60,x0+2,-26,0); zone(S,(-26,18,-12,46,0,14),700); sc=1.45; zf=base+2.41*sc; g=S.g
    ring=[(TI+.03+q*.30,x0+math.cos(a)*q*8.4,y0+math.sin(a)*q*8.4,1.7) for q in np.linspace(.05,1,11) for a in np.linspace(0,6.283,int(6+26*q),endpoint=False)]; s2=S.scorch(ring,.9,tree=False)
    tail=[(TS+.55+u*.42,x0+math.sin(math.radians(75-150*u))*r,y0+math.cos(math.radians(75-150*u))*r,1.6) for u in np.linspace(0,1,14) for r in (7.,9.5,12.,14.)]; w=Wave([(t,x,y,r) for t,x,y,r in ring]+tail,(x0,y0))
    kw=dict(burnt=w,line=lambda y:x0+10); q1=A.unit(S,['rempart_jade','rempart_ivoire','rempart'],0,1.2,3,42,2,1.25,1.5,3,**kw); A.unit(S,['lancier_jade','lancier_ivoire','lancier'],0,4.4,4,42,6,1.35,1.5,4,**kw); A.unit(S,['archer_jade','archer_ivoire'],0,14.4,4,42,4,1.6,1.7,5,('loop','archerie'),**kw); A.standards(S,None,0,-4,9,12.,line=lambda y:x0+10); A.standards(S,None,0,26,42,12.,line=lambda y:x0+10); A.clash(S,-4,60,20,(-1.6,.6),2.1,line=lambda y:x0+13); A.host(S,1,-6,60,5.,3,15.,4.,line=lambda y:x0+13)
    K=[(-.9,x0+34,y0+60,base+44),(.0,x0+18,y0+34,base+27),(.55,x0+6,y0+13,base+13),(TI-.10,x0,y0+1.6,zf+3.4),(TI,x0,y0+.2,zf-.5),(TI+.2,x0,y0,zf-.55),(TI+.7,x0,y0,zf),(9,x0,y0,zf)]; d=drake(S,K,sc,rate=1.2,glide=lambda t:k01(-.2,.2,t)); d.ground=lambda t:k01(TI-.2,TI,t); d.do(TI-.30,'land',.55,1.15,1.1,fade=.22,out=.35); d.do(TI+.02,'idle',0,1.,loop=True,fade=.35,hold=True); d.L.sort(key=lambda l:l[0]); d.do(TS,'sting',.0,1.15,2.1,fade=.25,out=.4); d.ori=lambda t:(-94+10*k01(TI,TI+1.6,t),-38*(1-k01(TI-.34,TI,t)),0,k01(TI-.6,TI-.1,t)); d.always=True
    S.dust(TI,x0,y0,80,30,2.8,(.15,.13,.11),up=2.4,life=.9,a=.28,ring=4); sparks(S,TI,x0,y0,base+.6,140,11.,(11.,3.4,.6)); S.lamp(lambda t:np.array([x0,y0-4,base+2.6]),lambda t:0. if t<TI else 26000*math.exp(-(t-TI)*5)+1500,(1,.40,.12),2.)
    # it lifts its head and burns those in front, up to the lens
    A0=lambda t:np.array([x0-3.6+8.2*np.clip((t-3.0)/1.2,0,1),y0-13.5,base+.5]); op=spit(S,d,A0,3.05,4.3,rate=1700,speed=52,size=(.4,3.),life=.6,E=20000); S.blaze(s2,S.T,.10,hold=60,flame=.6)
    for u in np.linspace(0,1,12): t=TS+.55+u*.42; a=math.radians(75-150*u); S.dust(t,x0+math.sin(a)*11,y0+math.cos(a)*11,10,9,2.,(.17,.14,.12),up=3,life=1.,a=.26)
    drake(S,[(t,front(20)+18+4*math.sin(t),y,base+h) for t,y,h in ((-1,96,46),(1,60,34),(2.6,30,30),(4.6,-14,38))],1.25)
    S.flagfree=30.; S.cam=C([(0,x0-3.4,-7.6,base+3.4),(TI,x0-3.0,-6.2,base+3.5),(TI+.5,x0-3.2,-7.4,base+3.7),(2.6,x0-4.4,-5.4,base+4.0),(4.2,x0-5.6,-3.6,base+4.4)]); S.to=C([(0,x0+3,y0+8,base+13),(.55,x0+1.4,y0+4,base+8.6),(TI,x0,y0,base+4.4),(TI+.4,x0,y0,base+4.0),(2.6,x0,y0,base+4.2),(4.2,x0,y0,base+3.6)]); S.fov=lambda t:58.; S.shake=lambda t:.14+(2.0*math.exp(-(t-TI)*3.4) if t>=TI else 0)+.7*k01(TS+.5,TS+.7,t)*(1-k01(TS+.9,TS+1.3,t))+.7*k01(3.05,3.2,t)
def p21(S): Q.p12(S)
def p22(S): Q.p13(S)
def p23(S):
    """The dragon of jade falls on the Legion; where its breath passes, the ground grows teeth."""
    y1=60.; xl=lambda y:front(y)+9.5; f=front(2); z=L0(S,f+9,-10); base=L0(S,0,20); t0,t1=.95,3.0; zone(S,(-14,30,-14,60,0,14),500); S.sunk=1.
    X_=C([(t0+(t1-t0)*q,xl(58-61*q),58-61*q) for q in np.linspace(0,1,14)]+[(t1+.3,xl(-12),-12)]); g0=lambda t:X_(np.array([np.clip(t,t0-.2,t1+.2)]))[0]; T_=np.linspace(t0,t1,52); path=[(t+.10,*g0(t),4.6) for t in T_]; w=Wave(path,None,(0,-1.6))
    b=A.host(S,1,-9,74,3.4,23,15.,3.6,burnt=w,ranks=(3,3)); A.standards(S,b,1,-9,74,3.4,15.,3.6,1); A.clash(S,-6,74,23,(-2.2,-.4),2.1); A.host(S,0,-6,74,5.5,24,15.,4.,shoot=('loop','archerie'))
    crystals(S,[(t+.10,*(g0(t)+S.g.normal(size=2)*1.1)) for t in np.linspace(t0,t1,21)],3,1.15)
    K=[]; lead=14.
    for t in np.linspace(-.9,4.6,15):
        x,y=g0(t) if t0<=t<=t1 else (g0(t0)+(g0(t0+.05)-g0(t0))/.05*(t-t0) if t<t0 else g0(t1)+(g0(t1)-g0(t1-.06))/.06*(t-t1)); K.append((t,x-1.-7*(1-k01(0,1.2,t)),y+lead,base+12.+34*(1-k01(-.4,1.25,t))+16*k01(2.95,4.4,t)))
    d=jade(S,K,1.5,glide=lambda t:k01(.2,.6,t)*(1-k01(2.8,3.1,t)),rate=1.05); aim=lambda t:np.array([*g0(t),L0(S,*g0(t))+.3]); spit(S,d,aim,t0,t1,rate=1300,kind=3,size=(.4,3.),life=.6,speed=60,E=16000,col=(.3,1.,.6))
    for k,(dx,dt) in enumerate(((-24,.3),(16,.9))): jade(S,[(t,front(20)+dx+3*math.sin(t+k),y0,base+h) for t,y0,h in ((-1+dt,150,60),(1+dt,86,32),(3+dt,18,22),(4.5+dt,-30,32))],1.35)
    S.lamp(lambda t:np.array([*g0(t),base+4]),lambda t:9000*k01(t0,t0+.2,t)*(1-k01(t1,t1+.5,t)),(.3,1.,.65),2.)
    S.cam=C([(0,f+3.6,-14.6,z+2.0),(1.6,f+3.8,-14.8,z+2.1),(3.0,f+4.0,-15.8,z+1.9),(4.2,f+4.2,-16.2,z+1.7)]); S.to=C([(0,f+3.,66,z+20),(.8,f+5.5,50,z+12),(1.6,f+7.4,30,z+6.6),(2.5,f+8.2,16,z+5.6),(3.05,f+8.4,8,z+6.4),(4.2,f+8.,8,z+4.6)]); S.fov=lambda t:57+6*k01(1.5,3.,t); S.shake=lambda t:.12+.9*k01(1.4,2.95,t)*math.exp(-max(0,t-3.0)*1.6); lens(S,f+3,-14,z+4,500)
def p24(S): Q.p14(S)
def p25(S): Q.p15(S)
def p26(S):
    Q.p16(S); y0=30.; x0=front(y0)-1; A.mob(S,['rempart_jade','lancier_ivoire','archer','lancier_jade','prismiste_jade','rempart','eclaireuse_ivoire'],120,(x0-30,x0+10,-12,20),(-.5,-1.),4.3,26,S.bn); A.block(S,['lancier_jade','archer_ivoire','rempart'],x0-32,-6,10,12,1.6,1.7,150,burnt=S.bn)
def p27(S):
    """It turns, and its tail empties the field; then both fists."""
    L=S.L; scar=after_fire(S); y0=26.; x0=front(y0)-1; base=float(L.z(-8,24)); flat(S,x0-34,x0+30,y0-26,y0+26); base=L0(S,x0,y0); clear(S,-60,20,-40,6); sc=.84; zf=base+112*sc/16; T1=.30; Tq=1.95; zone(S,(-34,34,-26,60,0,26),700); g=S.g
    tl=[(T1+.44+u*.62,x0-math.cos(math.radians(74-140*u))*r*(-1)*-1,y0-math.sin(math.radians(74-140*u))*r*-1,2.2) for u in np.linspace(0,1,22) for r in (12.,15.,18.,21.,24.)]; hit=Tq+1.68
    rg=[(hit+.03+q*.42,x0-7+math.cos(a)*q*19,y0+math.sin(a)*q*19,2.3) for q in np.linspace(.08,1,15) for a in np.linspace(0,6.283,int(8+36*q),endpoint=False)]; w=Wave(tl+rg,(x0,y0)); s2=S.scorch([q for q in rg if q[0]<hit+.30],1.3,tree=False)
    sk=lambda x,y:math.hypot(x-x0,y-y0)<8.5; kw=dict(burnt=w,skip=sk,line=lambda y:x0-10); 
    for k in range(6): A.unit(S,[('rempart_jade','rempart_ivoire','rempart'),('lancier_jade','lancier_ivoire','lancier'),('archer_jade','archer_ivoire','archer')][min(2,k//2)],0,k*3.4,y0-26,y0+30,2,1.5,1.6,40+k,('loop','archerie') if k>3 else None,**kw)
    A.unit(S,'golem_de_selenite',0,5.,y0-20,y0+28,1,9.,1.,5,scale=1.3,burnt=None,skip=sk,line=lambda y:x0-10)
    A.unit(S,['legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne'],1,16,y0-24,y0+30,5,1.5,1.7,6,line=lambda y:x0); A.standards(S,None,1,y0-24,y0+30,20,line=lambda y:x0)
    v=Flier('varkhun',lambda T:np.tile([x0,y0,zf],(len(T),1)).astype(float),sc,glide=lambda t:1.,heave=0.); v.do(-3,'idle',0,1.,loop=True,hold=True,fade=.01); v.do(T1,'tail',.0,1.,1.7,fade=.2,out=.35); v.do(Tq,'quake',0.,1.,3.6,fade=.3,out=.5); hd=C([(-2,10),(.1,6),(1.5,-2),(2.4,-176),(9,-178)]); hd=C([(-2,6),(T1+1.2,2),(9,0)]); v.ori=lambda t:(180 if t>1e8 else 0+float(hd(np.array([t]))[0][0]),0,0,1.); v.ground=lambda t:1.; v.always=True; S.beings.append(v)
    for u in np.linspace(0,1,16): t=T1+.44+u*.62; a=math.radians(74-140*u); S.dust(t,x0-math.cos(a)*16,y0+math.sin(a)*16,16,13,2.8,(.15,.12,.10),up=4,life=1.1,a=.28)
    S.dust(hit,x0+6,y0,110,40,3.4,(.13,.10,.085),up=3,life=1.,a=.28,ring=6); sparks(S,hit,x0+6,y0,base+1,200,16.,(11.,3.2,.5)); S.lamp(lambda t:np.array([x0+4,y0-9,base+4]),lambda t:0. if t<hit else 60000*math.exp(-(t-hit)*4)+4000,(1,.38,.10),3.); fires(S,[(front(y)+9,y) for y in (48,62)],2600)
    S.cam=C([(0,x0-38,y0-17,base+13),(1.4,x0-37,y0-18.5,base+11.6),(3.,x0-36,y0-21,base+10.6)]); S.to=C([(0,x0-9,y0-1,base+4),(1.4,x0-9,y0-1,base+4),(3.,x0-5,y0,base+5)]); S.fov=lambda t:56.; S.shake=lambda t:.16+.8*k01(T1+.4,T1+.6,t)*(1-k01(T1+1.,T1+1.6,t))+(2.2*math.exp(-(t-hit)*3) if t>=hit else 0)
