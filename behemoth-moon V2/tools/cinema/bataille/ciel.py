"""IV: wings, and the armies that see them come."""
import math,numpy as np
import anim as M, vivants as V, magie as X, armees as A
from plateau import wob,k01,front,ramp
from vivants import Being,Flier,gaze,jaw
import plans as Q, campagne as K, ailes as W
from plans import C,face,zone,stand,lens,L0,fires,flash,sparks,clear,flat,drake,jade,spit,after_fire
VK=['rempart_jade','lancier_ivoire','rempart','lancier_jade','rempart_ivoire','lancier','eclaireuse_jade']; AR=['archer_jade','archer_ivoire','archer']; MA=['prismiste_jade','prismiste_ivoire','prismiste','soigneuse']; LK=['legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne']
def burning(path,last=.45):
    """Where it burns at the time t."""
    P=np.array([p[:4] for p in path],float)
    def f(t): k=(P[:,0]<=t)&(P[:,0]>t-last); q=P[k]; return [tuple(v) for v in q[::max(1,len(q)//24),1:4]]
    return f
def p19(S):
    """The first drake comes down the line."""
    with K.quiet(S): Q.p11(S)
    S.occ=[]; path=Q.fire_path(1.05,3.1,66,-3.5)
    def b(w): K.eye(S,w,1.); K.mess(w,(-10,9,-7,66),line=lambda y:front(y)+3.4,seed=19,soft=6.); K.shots(w,-6,66,10.5,line=lambda y:front(y)+3.4,seed=19); w.fire(burning(path),-1,.8)
    K.go(S,b,4.,flags=4,mid=62)
def p20(S):
    """Another lands in the middle of the spears. They close on it."""
    y0=17.; x0=front(y0)-6.5; TI=.98; TS=1.95; flat(S,x0-20,x0+20,-14,44); base=L0(S,x0,y0); clear(S,-60,x0+2,-26,0); zone(S,(-26,18,-12,46,0,14),700); sc=1.45; zf=base+2.41*sc; fl=lambda y:x0+12.
    KY=[(-.9,x0+34,y0+60,base+44),(.0,x0+18,y0+34,base+27),(.55,x0+6,y0+13,base+13),(TI-.10,x0,y0+1.6,zf+3.4),(TI,x0,y0+.2,zf+.05),(TI+.2,x0,y0,zf-.18),(TI+.7,x0,y0,zf)]+[(TI+.9+.3*q,x0,y0,zf) for q in range(16)]; d=drake(S,KY,sc,rate=1.2,glide=lambda t:k01(-.2,.2,t)); d.ground=lambda t:k01(TI-.2,TI,t); d.do(TI-.30,'land',.55,1.15,1.1,fade=.22,out=.35); d.do(TI+.02,'idle',0,1.,loop=True,fade=.35,hold=True); d.L.sort(key=lambda l:l[0]); d.do(TS,'sting',.0,1.15,2.1,fade=.25,out=.4); d.ori=lambda t:(-94+10*k01(TI,TI+1.6,t),-38*(1-k01(TI-.34,TI,t)),0,k01(TI-.6,TI-.1,t)); d.always=True; V.planted(d,lambda t:k01(TI-.12,TI+.10,t))
    S.dust(TI,x0,y0,90,30,2.8,(.20,.24,.21),up=2.4,life=.9,a=.26,ring=4); sparks(S,TI,x0,y0,base+.6,60,9.,(3.,8.,6.)); S.lamp(lambda t:np.array([x0-3,y0-7,base+4.6]),lambda t:1500,(1,.62,.40),2.)
    A0=lambda t:np.array([x0-4.6+9.6*np.clip((t-3.0)/1.2,0,1),y0-13.5,base+.5]); spit(S,d,A0,3.05,4.3,rate=1700,speed=52,size=(.4,3.),life=.6,E=20000)
    s2=S.scorch([(3.12+1.15*u,x0-4.6+9.6*u,y0-13.5+dy,2.) for u in np.linspace(0,1,16) for dy in (-1.5,1.,3.5)],-1,tree=False); S.blaze(s2,S.T,.7,hold=2.,flame=.9)
    for u in np.linspace(0,1,12): t=TS+.55+u*.42; a=math.radians(75-150*u); S.dust(t,x0+math.sin(a)*11,y0+math.cos(a)*11,10,9,2.,(.19,.21,.18),up=3,life=1.,a=.24)
    drake(S,[(t,front(20)+18+4*math.sin(t),y,base+h) for t,y,h in ((-1,96,46),(1,60,34),(2.6,30,30),(4.6,-14,38))],1.25)
    S.cam=C([(0,x0-6.4,-8.6,base+6.0),(TI,x0-6.0,-7.6,base+6.2),(TI+.5,x0-6.2,-8.4,base+6.4),(2.6,x0-7.4,-6.8,base+6.8),(4.2,x0-8.4,-5.6,base+7.2)]); S.to=C([(0,x0+3,y0+8,base+13),(.55,x0+1.4,y0+4,base+8.6),(TI,x0,y0,base+3.8),(TI+.4,x0,y0,base+3.2),(2.6,x0,y0,base+3.2),(4.2,x0,y0-1,base+2.8)]); S.fov=lambda t:58.; S.shake=lambda t:.14+(2.0*math.exp(-(t-TI)*3.4) if t>=TI else 0)+.5*k01(TS+.5,TS+.7,t)*(1-k01(TS+.9,TS+1.3,t))+.5*k01(3.05,3.2,t)
    def b(w):
        K.eye(S,w,1.); kw=dict(jit=.12); w.unit(VK,0,[(x0-13.5+i*1.75+.85*(j%2),-3.4+j*1.7) for i in range(16) for j in range(23)],90,[(-99,'fight')]); K.rows(w,AR,0,x0-21,-2,3,22,1.7,1.7,90,'shoot'); K.rows(w,MA,0,x0-24,-1,1,14,1,2.6,90,'shoot'); w.unit('golem_de_selenite',0,[(x0-9,y0+13.),(x0-10,y0-7)],90,[(-99,'fight')])
        K.mess(w,(-2,9,-8,56),line=fl,seed=20,bias=-1.); K.rows(w,LK,1,x0+22.,-8,4,34,1.7,1.7,-90,[(-99,'charge',2.6)]); w.boss(lambda t:(x0,y0) if t>TI-.05 else (x0,y0+400),1,5.4,14,12.,36.,z=base+4.6); w.sight=9.
        w.blast(TI,x0,y0,8.6,9.,6.,side=-1,speed=26,warn=1.15); w.strike(TS+.55,x0,y0,15,165,4.,14.5,9.,6.,.42,.25,1); w.fire(lambda t:[(A0(t)[0]+q*(x0-A0(t)[0]),A0(t)[1]+q*(y0-A0(t)[1]),2.7-1.2*q) for q in (0,.25,.5)]+[(A0(t)[0],A0(t)[1]-3,2.6)] if 3.12<t<4.35 else [],1,.7)
    K.go(S,b,3.,flags=4)
def p21(S):
    """Wing to wing with a drake; under it the bows run."""
    with K.quiet(S): Q.p12(S)
    S.occ=[]; path=Q.fire_path(.55,2.5,34,92,x=lambda y:front(y)-10.5,r=5.0)
    def b(w): K.army(w,0,8,112,3.4,{'shield':'fight','spear':'fight'},seed=0); K.mess(w,(-4,9,4,112),seed=21,step=2.4); K.army(w,1,8,112,11,seed=1,only=('seal','needle','titan')); w.fire(burning(path),-1,.8)
    K.go(S,b,3.,flags=6)
def ground(S,y0,y1,seed,pre=4.,**k):
    def b(w): K.mess(w,(-11,11,y0,y1),seed=seed,step=2.3); K.shots(w,y0,y1,15,seed=seed,rows=2)
    return K.go(S,b,pre,flags=6,**k)
def p22(S):
    with K.quiet(S): Q.p13(S)
    S.occ=[]; ground(S,-10,72,22)
def p23(S):
    """The dragon of jade falls on the Legion; where its breath passes, the ground grows teeth."""
    with K.quiet(S): W.p23(S)
    S.occ=[]; xl=lambda y:front(y)+9.5; t0,t1=.95,3.0; X_=C([(t0+(t1-t0)*q,xl(58-61*q),58-61*q) for q in np.linspace(0,1,14)]+[(t1+.3,xl(-12),-12)]); path=[(t+.10,*X_(np.array([t]))[0],4.4) for t in np.linspace(t0,t1,60)]
    def b(w): K.eye(S,w,1.); K.mess(w,(-9,3,-9,74),seed=23); K.army(w,1,-9,74,3.2,{'*':[(-99,'march',1.2)],'needle':'shoot','seal':'shoot','line':'fight'},seed=1); K.shots(w,-6,74,12,seed=23,sides=(0,)); w.fire(burning(path),1-1 if False else -1,.8)
    K.go(S,b,3.,flags=5)
def p24(S):
    with K.quiet(S): Q.p14(S)
    S.occ=[]; ground(S,-6,70,24)
def p25(S):
    """Varkhun falls on them. Those who are still standing shoot, and close their shields."""
    with K.quiet(S): Q.p15(S)
    v=[b for b in S.beings if b.name=='varkhun'][0]; V.planted(v,lambda t:k01(1.75-.12,1.75+.12,t),.4); S.occ=[]; y0=28.; x0=front(y0)-1; base=float(S.L.z(-8,24)); TI=1.75; cor=lambda x,y:abs(x-(x0-7))<2.2 and y<1
    def b(w):
        K.eye(S,w,1.2); K.mess(w,(-13,12,-4,60),seed=25,skip=cor,step=2.2); K.shots(w,-4,60,15,seed=25,rows=3); w.blast(TI,x0,y0,15.,13.,9.,side=None,speed=44,warn=1.15,m=99); w.boss(lambda t:(x0,y0-1) if t>TI-.05 else (x0,y0+500),1,6.4,12,15.,46.,z=base+8.); w.boss(lambda t:(x0-2.4,y0-8.7) if t>TI else (x0,y0+500),2,3.4,0,3.,.1)
    K.go(S,b,4.,flags=5)
def p26(S):
    """Its breath. There is no line any more."""
    with K.quiet(S): Q.p16(S)
    v=[b for b in S.beings if b.name=='varkhun'][0]; V.planted(v,lambda t:1.,.4); S.occ=[]; y0=30.; x0=front(y0)-1; base=float(S.L.z(-8,24)); z=L0(S,x0-9,-9); S.cam=C([(0,x0-9.,-11.5,z+4.6),(1.6,x0-9.6,-13.,z+4.7),(3.4,x0-10.2,-15.,z+5.2)]); S.to=C([(0,x0-1.,24,base+6.5),(1.4,x0-1.5,22,base+5.),(3.4,x0-3.,20,base+4.)]); t0,t1=.55,2.75; an=lambda t:math.radians(-52-96*float(M.ss(t0-.1,t1,t))); F=lambda t:[(x0+math.cos(an(t))*r,y0-3+math.sin(an(t))*r,3.5) for r in (9,13,17,21,25)] if t0+.05<t<t1+.1 else []
    def b(w):
        K.eye(S,w,1.2); w.boss(lambda t:(x0,y0),1,7.,0,17.,50.,z=base+9.); up=(0.,1.)
        w.unit(VK,0,[(x0-24+i*1.9+.9*(j%2),-5+j*1.9) for i in range(24) for j in range(13)],180,[(-99,'fight')],way=up); w.unit(AR,0,[(x0-22+i*1.9,-9.+j*1.8) for i in range(22) for j in range(2) if abs(x0-22+i*1.9-(x0-10.5))>3],180,[(-99,'shoot')],way=up); w.unit(MA,0,[(x0-30+j*2.,-4+i*2.8) for i in range(9) for j in range(2)],150,[(-99,'shoot')],way=up); K.rows(w,LK,1,x0+15,2,5,24,1.7,1.7,-90,[(-99,'march',1.4)]); w.fire(F,1,.85)
    K.go(S,b,3.,flags=4)
def p27(S):
    """They do not run: everything that is left goes for its legs. Both its fists come down."""
    y0=26.; x0=front(y0)-1; flat(S,x0-40,x0+30,y0-28,y0+28); base=L0(S,x0,y0); clear(S,-70,20,-40,6); scar=S.scorch([(0,x0+a,y0+b,r) for a,b,r in ((14,-16,5),(18,12,6),(-6,24,4),(10,22,5))],1.,before=True); S.blaze(scar,S.T,.4,hold=60); sc=.84; zf=base+112*sc/16; Tq=-.55; hit=Tq+1.68; zone(S,(-34,34,-26,60,0,26),700); hx=x0-8.
    v=Flier('varkhun',lambda T:np.tile([x0,y0,zf],(len(T),1)).astype(float),sc,glide=lambda t:1.,heave=0.); v.do(-3,'idle',0,1.,loop=True,hold=True,fade=.01); v.do(Tq,'quake',0.,1.,3.6,fade=.3,out=.5); v.ori=lambda t:(180.,0,0,1.); v.ground=lambda t:1.; v.always=True; S.beings.append(v)
    rg=[(hit+.03+q*.42,hx+math.cos(a)*q*17,y0+math.sin(a)*q*17,2.2) for q in np.linspace(.08,1,15) for a in np.linspace(0,6.283,int(8+36*q),endpoint=False)]; s2=S.scorch([q for q in rg if q[0]<hit+.22],1.1,tree=False)
    S.dust(hit,hx,y0,110,40,3.4,(.13,.13,.11),up=3,life=1.,a=.28,ring=6); sparks(S,hit,hx,y0,base+1,200,16.,(11.,3.2,.5)); S.lamp(lambda t:np.array([hx-2,y0-9,base+4]),lambda t:0. if t<hit else 60000*math.exp(-(t-hit)*4)+3000,(1,.38,.10),3.); fires(S,[(front(y)+9,y) for y in (48,62)],2600)
    S.cam=C([(0,x0-31,y0-22,base+8.4),(1.4,x0-32,y0-22.5,base+8.),(3.,x0-34,y0-23.5,base+8.4)]); S.to=C([(0,x0-7,y0-1,base+5.4),(1.2,x0-7.5,y0-1,base+4.2),(3.,x0-9,y0-1,base+4.4)]); S.fov=lambda t:54.; S.shake=lambda t:.16+(2.4*math.exp(-(t-hit)*3) if t>=hit else 0)
    def b(w):
        K.eye(S,w,1.5); w.boss(lambda t:(x0-1,y0),1,6.6,60,11.,60.,z=base+9.); w.sight=5.
        w.unit(VK,0,[(x0-11-i*1.7-.8*(j%2),y0-22+j*1.75) for i in range(8) for j in range(27)],90,[(-99,'fight')]); w.unit(AR,0,[(x0-26-i*1.8,y0-19+j*1.7) for i in range(3) for j in range(25)],90,[(-99,'shoot')]); w.unit(MA,0,[(x0-32,y0-18+j*2.6) for j in range(15)],90,[(-99,'shoot')]); w.unit('golem_de_selenite',0,[(x0-13,y0-13),(x0-12,y0-4.5),(x0-12.5,y0+5),(x0-13,y0+14)],90,[(-99,'fight')])
        K.rows(w,LK,1,x0+3,y0-24,4,7,1.7,1.7,-90,[(-99,'march',1.6)]); K.rows(w,LK,1,x0+3,y0+12,4,8,1.7,1.7,-90,[(-99,'march',1.6)]); w.blast(hit,hx,y0,15.,13.,9.,side=1,speed=42,warn=.5,m=99); w.strike(hit-1.0,x0,y0,100,260,0,1,1,1) if False else None
    K.go(S,b,2.2,flags=4)
