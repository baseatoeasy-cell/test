"""The shots of the battle, one function each. World time (S.clock) can be slowed; the camera lives in the time of the film."""
import math,numpy as np
import plateau as P, anim as M, vivants as V, blocs as B
from plateau import wob,k01,front
from vivants import Being,Flier,jaw,gaze
sm=M.sm; C=M.Curve
def face(dx,dy): return math.degrees(math.atan2(dx,-dy))
VAL=('lancier_jade','rempart_jade','archer_jade','prismiste_jade','eclaireuse_jade','soigneuse'); 
# clip, moment of contact, before, after
ATT={'lancier_jade':[('hast',.86,.45,.42),('hast',1.4,.42,.42),('hast',2.01,.45,.5)],'rempart_jade':[('riposte',1.51,.42,.5),('riposte',2.31,.5,.6),('double_riposte',.61,.42,.4)],'gardien_espadon':[('taille',.4,.4,.5),('fendant',.93,.6,.6),('triple_taille',2.01,.5,.42)],'gardien_gantelets':[('direct',.53,.42,.32),('crochet',.45,.42,.4),('uppercut',.85,.5,.45)],'eclaireuse_jade':[('assaut',.45,.4,.36),('assaut',.91,.4,.4),('duo',.5,.4,.4)],
 'legionnaire_de_ligne':[('taille',.61,.5,.5),('coup_ecu',.43,.4,.45),('riposte',.88,.45,.22)],'briseur_ecarlate':[('taille_courte',.66,.45,.6),('double_frappe',1.28,.45,.4),('frappe_chargee',1.33,.75,.65)]}
DEF={'rempart_jade':('parade',.26,1.),'legionnaire_de_ligne':('blocage',.32,1.)}
REACH={'lancier_jade':2.0,'briseur_ecarlate':1.85,'gardien_espadon':1.95,'gardien_gantelets':1.45}
class Kin(dict):
    """By kind of soldier, whatever the colours."""
    def __getitem__(s,n): return dict.__getitem__(s,V.base(n))
    def get(s,n,d=None): return dict.get(s,V.base(n),d)
    def __contains__(s,n): return dict.__contains__(s,V.base(n))
def sparks(S,t,x,y,z,n=24,v=3.8,col=(14.,8.,3.)):
    g=S.g; q=g.normal(size=(n,3))*v; S.sim.add(n,t0=t+g.random(n)*.03,life=.22+.4*g.random(n),x=x,y=y,z=z,vx=q[:,0],vy=q[:,1],vz=q[:,2]+2,drag=1.4,rise=-3.5,s0=.022,s1=.01,a=1.,kind=2,r=col[0],g=col[1],b=col[2])
ATT,DEF,REACH=Kin(ATT),Kin(DEF),Kin(REACH)
def flash(S,t,x,y,z,n=10,size=1.2,kind=0): g=S.g; q=g.normal(size=(n,3))*2; S.sim.add(n,t0=t+g.random(n)*.04,life=.2+.2*g.random(n),x=x,y=y,z=z,vx=q[:,0],vy=q[:,1],vz=q[:,2]+1,drag=3.,rise=1.,s0=size*.25,s1=size,heat=.95,a=.8,kind=kind)
TG=np.arange(-.5,8,.12)
def track(S,b):
    if getattr(b,'_t',None) is None: b._t=np.asarray(b.xy(TG))[:,:2]
    return b._t
def free(S,b,r=.95):
    """Is there room for that one, all along its way?"""
    a=track(S,b); k=TG<=S.Tw+.2
    if any((np.hypot(a[k,0]-x,a[k,1]-y)<q+.4*r).any() for x,y,q in S.occ): return False
    for o in S.beings:
        if hasattr(o,'c') or o is b: continue
        d=np.abs(track(S,o)-a)[k]
        if ((d[:,0]<r)&(d[:,1]<r)&(np.hypot(d[:,0],d[:,1])<r*(.5+.5*max(o.scale,b.scale)))).any(): return False
    return True
def duel(S,a,b,x,y,ang=0.,seed=0,first=None,dies=None,at=1e9,drift=(0.,0.),pace=1.,show=True,scale=(1.,1.),burnt=None,sep=0.,t0=-1.2):
    """Two fighters who really answer each other: strike, parry or recoil, breathe, strike back. dies: 'a' or 'b' at the time `at`."""
    nh=len(S.hits); g=np.random.default_rng(seed); u=np.array([math.cos(math.radians(ang)),math.sin(math.radians(ang))]); D=(REACH.get(a,1.6)*scale[0]+REACH.get(b,1.6)*scale[1])/2+sep+g.random()*.15; c=lambda T:np.stack([x+drift[0]*T,y+drift[1]*T],1); ka=[(t0-1,0.)];kb=[(t0-1,0.)]; A=Being(a,None,face(u[0],u[1]),scale[0],seed=seed); E=Being(b,None,face(-u[0],-u[1]),scale[1],seed=seed+1); t=t0+g.random()*.9; who=first if first is not None else int(g.integers(2)); end=S.Tw+1.; dead=False
    while t<end and not dead:
        at_,df=((A,E) if who==0 else (E,A)); kA,kD=(ka,kb) if who==0 else (kb,ka); q=ATT[at_.name]; cl,hit,le,ta=q[int(g.integers(len(q)))]; tc=t+le/pace; kill=(dies is not None and tc+.5>at and who==(1 if dies=='a' else 0))
        if dies is not None and kill: tc=max(tc,at)
        at_.do(tc-le/pace,cl,hit-le,pace,(le+ta)/pace,fade=.18,out=.26)
        for tt,v in ((tc-le/pace*.7,0.),(tc,.24+.08*g.random()),(tc+.5,.05)): 
            if tt>kA[-1][0]+.08: kA.append((tt,v))
        if kill: df.do(tc-.02,'chute',.10,1.05,hold=True,free=True,fade=.12); [kD.append((tt,v)) for tt,v in ((tc,0.),(tc+.5,-.45),(tc+3,-.5)) if tt>kD[-1][0]+.05]; dead=True
        else:
            d=DEF.get(df.name); 
            if d: df.do(tc-d[1],d[0],0.,1.,.62,fade=.14,out=.24)
            else: df.do(tc-.03,'impact',.02,.95,.42,fade=.08,out=.26,w=.62)
            for tt,v in ((tc-.12,-.02),(tc+.22,-.26-.1*g.random()),(tc+.8,-.02)):
                if tt>kD[-1][0]+.08: kD.append((tt,v))
        if show: p=c(np.array([tc]))[0]+u*(D*.06); S.hits.append((tc,p[0],p[1],1.25+.2*g.random()))
        t=tc+ta/pace*.75+.10+g.random()*.45; who=1-who if g.random()<.68 else who
    for k in (ka,kb): k.append((end+2,k[-1][1]))
    fa,fb=C(ka),C(kb); A.path=lambda T:c(T)+u*(-D/2+fa(T)); E.path=lambda T:c(T)-u*(-D/2+fb(T))
    if show!='sur' and not(free(S,A) and free(S,E)): S.hits=S.hits[:nh]; return None
    for q in (A,E): S.beings.append(q); burn(S,q,burnt)
    return A,E
def add(S,b,r=.85):
    if free(S,b,r): S.beings.append(b)
    return b
def burn(S,b,burnt,v=1.,up=1.):
    """Fire that reaches a fighter throws it."""
    if not burnt: return b
    g=np.random.default_rng(len(S.beings)*7+5); T=np.arange(-.5,S.Tw+.3,1/30.); X=b.xy(T); tb=np.array([burnt(x,y) for x,y in X[:,:2]]); k=T>=tb
    if k.any(): t=float(T[np.argmax(k)]); i=int(np.argmax(k)); d=burnt.push(X[i,0],X[i,1]) if hasattr(burnt,'push') else np.array([g.normal(),-1.]); d=d/(np.linalg.norm(d)+1e-6)*(3.5+4*g.random())*v+g.normal(size=2)*1.2; b.L=[l for l in b.L if l[0]<t]; b.blast(t+g.random()*.05,d,(5.+4*g.random())*up,(1 if g.random()<.5 else -1)*(170+200*g.random()),int(g.integers(1e6)))
    return b
class Burnt:
    """When the fire reaches a place, and which way it throws."""
    def __init__(s,scar,centre=None,way=(0,-1)): s.t={(math.floor(x),math.floor(y)):t for x,y,t in zip(*scar[:3])}; s.c=centre; s.w=way
    def __call__(s,x,y): return s.t.get((math.floor(x),math.floor(y)),1e6)
    def push(s,x,y): return np.array([x-s.c[0],y-s.c[1]]) if s.c else np.array([(x-front(y)+3.4)*.35+s.w[0],s.w[1]])
def melee(S,y0,y1,seed=0,rows=(-2.6,0,2.6),gap=2.7,burnt=None,skip=None,reserve=.8,lean=(0,0),kills=.25,heroes=.05,d0=None,sky=True,heavy=True,back=True):
    """The line where they meet, and behind it on both sides the units that wait, shoot and cast."""
    import armees as A
    rows=sorted(set([round(r,1) for r in rows]+([-1.3,1.3] if len(rows)>2 else []))); A.clash(S,y0,y1,seed,rows,min(gap,2.15),burnt,skip,kills,heroes=heroes)
    if not reserve: return
    d=d0 or max(abs(r) for r in rows)+2.6; kw=dict(burnt=burnt,skip=skip,heavy=heavy,back=back); a=A.host(S,0,y0,y1,d,seed,15.,4.,shoot=('loop','archerie'),cast=('loop','eclats'),ranks=(1,2),**kw); b=A.host(S,1,y0,y1,d,seed+1,15.,4.,shoot=('loop','salve'),cast=('loop','zone'),ranks=(1,2),**kw)
    if back: A.standards(S,a,0,y0,y1,d,15.,4.,seed); A.standards(S,b,1,y0,y1,d,15.,4.,seed); A.seals(S,b['mage'],-3,S.Tw+3,1.2)
    if sky: volleys(S,a['bow'],b['needle'],seed)
def volleys(S,bow,needle,seed=0,rate=1.):
    """Arrows of the Vale and needles of blood that cross over the heads."""
    import magie as X
    g=np.random.default_rng([seed,55]); A=[];N=[]
    for q in bow:
        for t in np.arange(-1.+3.4*g.random(),S.Tw,3.4):
            if g.random()<.55*rate: x,y=q['x'],q['y']; tx,ty=front(y)+7+10*g.random(),y+g.normal()*5; A.append((t,(x+.7,y,L0(S,x,y)+1.5),(tx,ty,L0(S,tx,ty)-.1),27+4*g.random(),3.+2*g.random()))
    for q in needle:
        for t in np.arange(-1.+2.7*g.random(),S.Tw,2.7):
            if g.random()<.5*rate:
                x,y=q['x'],q['y']; tx,ty=front(y)-7-7*g.random(),y+g.normal()*4
                for k in range(3): N.append((t+.07*k,(x-.7,y,L0(S,x,y)+1.6),(tx,ty+k*.5-.5,L0(S,tx,ty)),30.,1.4))
    if A: X.arrows(S,A[:170])
    if N: X.arrows(S,N[:150],(1.,.10,.05),'aiguille',(7.,.8,.3))
def travel(p,q,t0,v,ease=.5):
    """A run from p to q that starts and stops with weight; f(T)->(n,2)."""
    p,q=np.array(p,float),np.array(q,float); L=np.linalg.norm(q-p); d=L/v+ease
    def f(T):
        u=np.clip((np.asarray(T)-t0)/d,0,1); e=min(.45,ease/d); a=1/(1-e); s=np.where(u<e,a*u*u/(2*e),np.where(u>1-e,1-a*(1-u)**2/(2*e),a*(u-e/2))); return p+(q-p)*s[:,None]
    f.end=t0+d; return f
def run_in(S,n,p,q,t0,v=None,seed=0,burnt=None,then=None):
    g=np.random.default_rng(seed); v=v or {'briseur_ecarlate':3.1}.get(n,3.5)*(.95+.15*g.random()); 
    for k in range(9):           # looks for a way with nobody on it
        w=((k+1)//2)*(.55 if k%2 else -.55); d=np.array([q[0]-p[0],q[1]-p[1]],float); d/=np.linalg.norm(d)+1e-6; o=np.array([-d[1],d[0]])*w; b=Being(n,travel(np.array(p[:2],float)+o,np.array(q[:2],float)+o-d*.35*(k//3),t0,v),face(d[0],d[1]),seed=seed)
        if free(S,b,.9): S.beings.append(b); burn(S,b,burnt); return b
    return b
def stand(S,n,x,y,yaw,clip=None,t=-1.5,start=0.,speed=1.,scale=1.,loop=False,seed=None,**k):
    b=Being(n,(x,y),yaw,scale,seed=seed if seed is not None else int(S.g.integers(1e6)))
    if clip: b.do(t,clip,start,speed,loop=loop,**k)
    S.beings.append(b); return b
def zone(S,box,n=700): S.ashes(box,n)
def fires(S,pts,E=3000,z=1.6):
    for i,(x,y) in enumerate(pts): h=S.L.z(x,y)+z; S.lamp(lambda t,x=x,y=y,h=h:np.array([x,y,h]),lambda t,i=i,x=x:E*(1+.3*wob(t,i*3.1+x,6)))
def drake(S,keys,scale=1.2,**k): d=Flier('syrkha',keys,scale,**k); S.beings.append(d); return d
def jade(S,keys,scale=1.1,**k): d=Flier('dragon_de_jade',keys,scale,**k); S.beings.append(d); return d
def clear(S,x0,x1,y0,y1,up=3):
    """No tree here: the lens needs the room."""
    L=S.L; i,j=slice(int(x0)-L.x0,int(x1)-L.x0),slice(int(y0)-L.y0,int(y1)-L.y0); V=L.V[i,j]; V[(up>0)&np.isin(V,[B.ID[q] for q in('jlog','jleaf','jbloom','clog')])]=0; L.plants=[q for q in L.plants if not(up==0 and x0<=q[0]<x1 and y0<=q[1]<y1)]
def flat(S,x0,x1,y0,y1,h=None):
    """Level ground, so that heavy feet and a low lens meet."""
    L=S.L; i0,i1,j0,j1=int(x0)-L.x0,int(x1)-L.x0,int(y0)-L.y0,int(y1)-L.y0; R=L.h[i0:i1,j0:j1]; h=int(np.median(R)) if h is None else h
    for i in range(i0,i1):
        for j in range(j0,j1):
            o=L.h[i,j]; t=int(L.V[i,j,o+L.base]); u=int(L.V[i,j,o+L.base-1])
            if o==h: continue
            if h>o: L.V[i,j,o+L.base:h+L.base]=u
            else: L.V[i,j,h+L.base:o+L.base+1]=0
            L.V[i,j,h+L.base]=t; L.h[i,j]=h
    P=[]
    for x,y,z,n in L.plants:
        a,b=int(math.floor(x))-L.x0,int(math.floor(y))-L.y0
        if i0<=a<i1 and j0<=b<j1:
            if S.g.random()<.6: continue
            z=h+1+(1 if n.endswith('_top') else 0)
            if n.startswith('tall'): continue
        P.append((x,y,z,n))
    L.plants=P
def lens(S,x,y,z,E=900,col=(1.,.62,.40)):
    """A small warm light by the camera: dark armours keep their edges."""
    S.lights.append((lambda t:np.array([x,y,z]),lambda t:E,col,1.5))
def L0(S,x,y): return float(S.L.z(x,y))
def armies(S,y0,y1,dv,dl,seed=3,rows=4,gap=2.1,jit=.22,mv=None):
    """The two hosts in ranks, face to face. mv(side,x,y,g)->path or None."""
    g=np.random.default_rng(seed)
    for side in (0,1):
        for r in range(rows):
            y=y0+(r%2)*gap*.5
            while y<y1:
                f=front(y); x=f+(-(dv+r*1.9) if side==0 else dl+r*1.9)+g.normal()*jit; yy=y+g.normal()*jit
                if side==0: n=['rempart_jade','lancier_jade','lancier_jade','archer_jade','prismiste_jade'][min(r,4)] if g.random()<.93 else 'eclaireuse_jade'
                else: n='briseur_ecarlate' if g.random()<(.12 if r==0 else .34) else 'legionnaire_de_ligne'
                p=mv(side,x,yy,g,r) if mv else None; b=Being(n,p or (x,yy),(90 if side==0 else -90)+g.normal()*4,1.,seed=int(g.integers(1e6))); S.beings.append(b); y+=gap*(1.12 if side else 1.)
# ============================================================================ I. face to face
def p01(S):
    """Two worlds in arms, seen from the sky: every unit in its place."""
    import armees as A
    zone(S,(-50,50,-50,90,1,26),1300); a=A.host(S,0,-44,92,9.5,seed=0); b=A.host(S,1,-44,92,9.5,seed=1); A.unit(S,'cavalier_jade',0,30,-30,86,2,5.,5.,7); A.unit(S,'cavalier_de_bronze',1,29,-30,86,2,5.,5.,8); A.seals(S,b['mage'],-2,9,1.5); A.standards(S,a,0,-44,92,9.5); A.standards(S,b,1,-44,92,9.5)
    f=front(8); z=L0(S,f,-10); S.cam=C([(0,f-34,-52,z+34),(2.6,f-14,-38,z+24),(6.2,f+1.0,-20,z+5.4)]); S.to=C([(0,f-4,14,z-2),(2.6,f-1,18,z+0),(6.2,f+.5,30,z+2.6)]); S.fov=lambda t:60-4*k01(0,6,t); S.shake=lambda t:.08
def p02(S):
    """Along the faces of the Vale."""
    zone(S,(-20,8,-14,30,0,8),260); f=front(4); z=L0(S,f-6,4); g=np.random.default_rng(8); order=['lancier_jade','rempart_jade','gardien_espadon','rempart_jade','eclaireuse_jade','lancier_jade','rempart_jade','gardien_gantelets','lancier_jade','rempart_jade','soigneuse','lancier_jade','rempart_jade','lancier_jade']
    for i,n in enumerate(order): b=stand(S,n,front(-3+i*1.7)-7+g.normal()*.12,-3+i*1.7,90+g.normal()*5,scale=1.04 if 'gardien' in n else 1.)
    for i in range(16): y=-6+i*1.8; stand(S,['archer_jade','lancier_jade','prismiste_jade','archer_jade'][i%4],front(y)-9.4+g.normal()*.2,y+g.normal()*.2,90+g.normal()*5)
    for i in range(14): y=-6+i*2.1; stand(S,['lancier_jade','archer_jade'][i%2],front(y)-11.6+g.normal()*.2,y+g.normal()*.3,90)
    stand(S,'golem_de_selenite',front(12)-15.5,12,90,scale=1.25); stand(S,'golem_de_selenite',front(2)-16.5,0,90,scale=1.25); stand(S,'cavalier_jade',front(7)-14.5,6.4,90); stand(S,'cavalier_jade',front(18)-15,19,90)
    for i in range(6): y=-4+i*3.6; stand(S,'legionnaire_de_ligne',front(y)+9,y,-90)
    z1=L0(S,f-7,14); S.cam=C([(0,f-3.0,-2.6,z+1.9),(3.4,f-3.3,6.6,z1+1.95)]); S.to=C([(0,f-7.6,2.2,z+1.7),(3.4,f-7.8,12.2,z1+1.95)]); S.fov=lambda t:46.; S.shake=lambda t:.07; S.focus=(lambda t:5.6,1.1)
def p03(S):
    """The Legion answers: iron, embers, a horn-bearer on the ridge."""
    zone(S,(-4,30,-14,30,0,9),420); f=front(6); z=L0(S,f+7,4); g=np.random.default_rng(18); order=['legionnaire_de_ligne','legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne','legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne','legionnaire_de_ligne']
    for i in range(12): y=14-i*1.75; stand(S,order[i%8],front(y)+7+g.normal()*.12,y,-90+g.normal()*5)
    for r in (1,2,3):
        for i in range(12): y=15-i*1.9+r*.6; stand(S,order[(i*3+r)%8],front(y)+7+r*2.2+g.normal()*.2,y+g.normal()*.2,-90+g.normal()*5)
    stand(S,'titan_de_korvath',front(3)+16,3,-90,scale=1.3).do(1.0,'alerte',0,.8); stand(S,'titan_de_korvath',front(12)+16.5,12.5,-90,scale=1.3); stand(S,'cavalier_de_bronze',front(8)+15,8,-90); stand(S,'cavalier_de_bronze',front(-2)+15,-2,-90); stand(S,'molosse_de_garde_de_korvath',front(9)+5.0,10.4,-80,scale=1.).do(.5,'alerte',0,1.); lens(S,f+2.5,-3.5,z+3.5,900)
    fires(S,((front(10)+12,11),(front(-1)+12,-1)),2600,3.)
    S.cam=C([(0,f+1.2,-4.2,z+1.35),(3.4,f+2.6,-2.0,z+1.45)]); S.to=C([(0,f+8.5,5.4,z+2.1),(3.4,f+8.7,6.,z+2.35)]); S.fov=lambda t:52-5*k01(0,3.4,t); S.shake=lambda t:.08+.22*k01(1.3,1.8,t)*(1-k01(2.4,3.2,t)); S.focus=(lambda t:7.5,1.3)
def charge(S,y0,y1,gap0,tmeet,seed,rows=4,v=4.4):
    """Both hosts run and meet at tmeet on the border."""
    def mv(side,x,y,g,r):
        s=1 if side==0 else -1; vv=v*(.93+.14*g.random()); lag=.05*r+.1*g.random(); xe=front(y)-s*(.9+r*1.7+.3*g.random()); x0=x
        def f(T,x0=x0,xe=xe,vv=vv,lag=lag,y=y,s=s):
            T=np.asarray(T); tm=tmeet+lag; t0=tm-abs(xe-x0)/vv-.35; u=T-t0; run=np.where(u<0,0,np.where(u<.7,vv*u*u/1.4,vv*(u-.35))); d=np.minimum(run,abs(xe-x0)+.0); d=M.gauss(d,3.); return np.stack([x0+s*d,np.full(len(T),y)],1)
        return f
    armies(S,y0,y1,gap0,gap0,seed=seed,rows=rows,mv=mv)
def p04(S):
    """The Vale runs. We run with it."""
    g=S.g; clear(S,-46,0,-16,3); zone(S,(-30,14,-10,40,0,8),300); v=4.6; f=front(6); z=L0(S,f-16,4)
    for r in range(4):
        for i in range(13):
            y=-1+i*1.9+(r%2)*.9+g.normal()*.25; n=[['lancier_jade','rempart_jade','gardien_espadon','lancier_jade','rempart_jade','eclaireuse_jade'],['lancier_jade','eclaireuse_jade','rempart_jade'],['lancier_jade','archer_jade'],['lancier_jade','rempart_jade']][r]; n=n[i%len(n)]; x=f-21-r*2.3+g.normal()*.35; vv=v*(.96+.08*g.random()); b=Being(n,lambda T,x=x,y=y,vv=vv:np.stack([x+vv*(np.asarray(T)+.7),y+.12*np.sin(np.asarray(T)*1.3+y)],1),90+g.normal()*4,1.04 if 'gardien' in n else 1.,seed=int(g.integers(1e6))); S.beings.append(b)
    for y in (5.,15.): S.beings.append(Being('cavalier_jade',lambda T,y=y:np.stack([f-26+4.9*(np.asarray(T)+.7),np.full(len(T),y)],1),90,seed=3))
    S.beings.append(Being('golem_de_selenite',lambda T:np.stack([f-28+v*(np.asarray(T)+.7),np.full(len(T),10.)],1),90,1.2,seed=1))
    for q in range(60): t=-.4+q*.05; S.dust(t,f-21+v*(t+.7)-1.5-6*g.random(),24*g.random()-1,5,1.4,1.1,(.20,.20,.16),up=1.2,life=.9,a=.2)
    X=lambda t:f-21+v*(t+.7); S.cam=lambda t:np.array([X(t)+4.2-1.0*t,-6.6+.5*t,z+1.75+.10*math.sin(t*10.6)]); S.to=lambda t:np.array([X(t)-1.4-.3*t,4.2,z+1.45]); S.fov=lambda t:60.; S.shake=lambda t:.42
def p05(S):
    """The Legion runs at us."""
    g=S.g; zone(S,(-4,30,-10,30,0,8),400); v=4.0; f=front(4); z=L0(S,f+3,3)
    for r in range(5):
        for i in range(11):
            y=-7+i*1.9+(r%2)*.9+g.normal()*.25; n='briseur_ecarlate' if (i*7+r*3)%5==0 else 'legionnaire_de_ligne'; x=f+12.5+r*2.4+g.normal()*.4; vv=v*(.95+.1*g.random()); S.beings.append(Being(n,lambda T,x=x,y=y,vv=vv:np.stack([x-vv*(np.asarray(T)+.7),np.full(len(T),y)],1),-90+g.normal()*4,seed=int(g.integers(1e6))))
    for y,x in ((-1.4,15.2),(7.,17.)): S.beings.append(Being('cavalier_de_bronze',lambda T,y=y,x=x:np.stack([f+x-6.2*(np.asarray(T)+.7),np.full(len(T),y)],1),-90,seed=2))
    S.beings.append(Being('molosse_de_garde_de_korvath',lambda T:np.stack([f+14.-5.6*(np.asarray(T)+.7),np.full(len(T),6.6)],1),-90,seed=2)); lens(S,f-2,-1.5,z+3.4,1100); S.beings.append(Being('titan_de_korvath',lambda T:np.stack([f+22-3.*(np.asarray(T)+.7),np.full(len(T),9.)],1),-90,1.3,seed=2))
    for q in range(60): t=-.4+q*.05; S.dust(t,f+12.5-v*(t+.7)+1.5+7*g.random(),22*g.random()-8,5,1.4,1.2,(.26,.13,.09),up=1.2,life=.9,a=.2)
    S.cam=C([(0,f-2.6,.6,z+.85),(2.2,f-5.0,1.,z+.95)]); S.to=C([(0,f+8,1.6,z+1.6),(2.2,f+5,1.9,z+1.45)]); S.fov=lambda t:58.; S.shake=lambda t:.25+.5*k01(.6,2.1,t)
def p06(S):
    """The shock. Time holds its breath."""
    tm=.62; S.clock=lambda t:t if t<.55 else .55+(t-.55)*.24 if t<1.75 else .838+((t-1.75)-.38*(1-math.exp(-(t-1.75)*2.))*1.) ; S.Tw=S.clock(S.T); zone(S,(-14,14,-10,40,0,8),400); f=front(1); z=L0(S,f,-6); g=S.g; k=0
    for r in range(3):
        y=-1.2+r*1.3
        while y<46:
            q=r*.16+g.random()*.10; tt=tm+q+max(0,(y-4)*.006); a=['rempart_jade','lancier_jade','rempart_jade','lancier_jade','gardien_espadon'][k%5]; b='briseur_ecarlate' if k%4==2 else 'legionnaire_de_ligne'; fx_=front(y)+(-1.6,1.4,.2)[r]*(r>0)+g.normal()*.15; D=(REACH.get(a,1.55)+REACH.get(b,1.55))/2+.05
            for side,n in ((0,a),(1,b)):
                s=1 if side==0 else -1; vv=4.5; xe=fx_-s*D/2; push=g.normal()*.25+(.25 if side else -.18)
                def f_(T,xe=xe,tt=tt,s=s,vv=vv,y=y,push=push): T=np.asarray(T); u=T-tt; d=np.where(u<0,-vv*u,0); return np.stack([xe-s*d+(push-s*.32)*M.sm(0,.35,u)*np.where(u>0,1,0),np.full(len(T),y)],1)
                c=Being(n,f_,s*90+g.normal()*5,1.,seed=k*2+side); q0=ATT[n][int(g.integers(len(ATT[n])))]
                if side==(k%2): c.do(tt-q0[2],q0[0],q0[1]-q0[2],1.,q0[2]+q0[3],fade=.2,upper=False)
                else:
                    d=DEF.get(n); c.do(tt-(d[1] if d else .05),d[0] if d else 'impact',0,1.,.8,fade=.12,w=1. if d else .8)
                q1=ATT[n][int(g.integers(len(ATT[n])))]; c.do(tt+.95+.25*g.random()+(0 if side==(k%2) else -.2),q1[0],q1[1]-q1[2],1.,q1[2]+q1[3]); S.beings.append(c)
                if k in(1,2) and side==1 or k%5==4 and side==1 or k%7==5 and side==0: c.L=c.L[:0]; c.blast(tt,(s*-4.4,g.normal()-.6),4.8,240*(1 if k%2 else -1),k)
            sparks(S,tt,fx_,y,L0(S,fx_,y)+1.4,30,4.4); S.dust(tt,fx_,y,7,3,1.3,(.24,.19,.15),up=2.2,life=1.3,a=.26); k+=1; y+=2.05
    for r in range(3):
        for i in range(20):
            for s in (1,-1):
                y=-2+i*2.3+g.random(); x0=front(y)-s*(6.4+r*2.2+4.4*tm); xe=front(y)-s*(4.4+r*1.8); n=['lancier_jade','rempart_jade'][int(g.integers(2))] if s==1 else ['legionnaire_de_ligne','briseur_ecarlate'][int(g.random()<.25)]; add(S,Being(n,travel((x0-s*3,y),(xe,y),-1.4,4.4,.6),s*90,seed=int(g.integers(1e6))))
    S.cam=C([(0,f-.6,-10.6,z+2.9),(.6,f-.3,-9.6,z+2.6),(1.8,f+.4,-8.4,z+2.1),(3.4,f+.8,-7.8,z+1.9)]); S.to=C([(0,f,3,z+1.5),(1.6,f+.1,3,z+1.3),(3.4,f,3,z+1.3)]); S.fov=lambda t:56-6*k01(.4,1.7,t); S.shake=lambda t:.3+1.2*math.exp(-max(0,t-.62)*2.4)*(t>.6)
def hero_far(S,ys=(16,34),seed=2):
    for y in ys: colossus(S,front(y)+(-1 if y%4 else 1.2),y,seed+int(y))
def colossus(S,x,y,seed=0,ang=0,t0=-1.):
    """A golem and a titan who trade blows."""
    u=np.array([math.cos(math.radians(ang)),math.sin(math.radians(ang))]); g=np.random.default_rng(seed); G_=Being('golem_de_selenite',None,face(*u),1.25,seed=seed); T_=Being('titan_de_korvath',None,face(*-u),1.25,seed=seed+1); D=3.5; ka=[(-3,0.)];kb=[(-3,0.)]; t=t0; w=seed%2
    while t<S.Tw+1:
        if w==0: cl,h,le,ta=[('fracas',1.25,.9,.9),('revers',.5,.45,.7),('fracas',1.25,.9,.9)][int(g.integers(3))]; a,b,k,q=G_,T_,ka,kb
        else: cl,h,le,ta=[('double_frappe',.78,.65,.9),('coup_de_tete',.55,.5,.6)][int(g.integers(2))]; a,b,k,q=T_,G_,kb,ka
        tc=t+le; a.do(tc-le,cl,h-le,1.,le+ta,fade=.25,out=.35); b.do(tc-.02,'choc' if b is G_ else 'alerte',0,1. if b is G_ else 1.2,.6,fade=.1,out=.35,w=.8)
        for z in ((tc-le*.6,0.),(tc,.45),(tc+.7,.1)): 
            if z[0]>k[-1][0]+.1: k.append(z)
        for z in ((tc-.08,0.),(tc+.3,-.4),(tc+1.,0.)):
            if z[0]>q[-1][0]+.1: q.append(z)
        p=np.array([x,y])+u*.2; S.hits.append((tc,p[0],p[1],3.4)); S.dust(tc,x,y,16,4.5,1.8,(.24,.20,.17),up=2,life=1.3,a=.28); t=tc+ta*.7+.2+.3*g.random(); w=1-w
    [k.append((S.Tw+4,k[-1][1])) for k in (ka,kb)]; fa,fb=C(ka),C(kb); G_.path=lambda T:np.array([x,y])+u*(-D/2+fa(T)); T_.path=lambda T:np.array([x,y])-u*(-D/2+fb(T)); S.beings+=[G_,T_]; return G_,T_
# ============================================================================ II. the Vale holds
def p07(S):
    """Down the line of the fight: every blow has its answer."""
    zone(S,(-16,18,-12,50,0,9),450); f=front(0); z=L0(S,f,0); lane=lambda x,y:abs(x-(front(y)-2.9))<2.5 and y<10.5
    colossus(S,front(24)+3,25,4)
    f1=front(3.5); duel(S,'gardien_espadon','briseur_ecarlate',f1-.1,2.2,8,71,first=0,dies='b',at=1.55,scale=(1.05,1.)); duel(S,'rempart_jade','legionnaire_de_ligne',f1-5.0,3.6,-160,72); duel(S,'lancier_jade','legionnaire_de_ligne',front(8)-.5,7.4,20,73,first=1); duel(S,'eclaireuse_jade','legionnaire_de_ligne',front(9)-6.2,9.6,150,74,dies='b',at=2.4)
    melee(S,1.5,50,seed=11,gap=2.75,skip=lane,kills=.3)
    for q in range(26): S.dust(-.5+q*.18,f-6+12*S.g.random(),2+26*S.g.random(),6,2,1.5,(.24,.19,.16),up=1.2,life=1.5,a=.17)
    S.cam=C([(0,f-3.9,-6.6,z+2.3),(2.,f-3.5,-3.4,z+2.15),(4.,front(4)-3.7,-.8,z+2.25)]); S.to=C([(0,f-.6,3.,z+1.4),(2.,f-.9,6.,z+1.4),(4.,front(8)-1.0,10,z+1.6)]); S.fov=lambda t:58.; S.shake=lambda t:.30; lens(S,f-4,-4,z+4,700,(1.,.8,.62))
def p08(S):
    """The archers and the prisms: a sky of jade."""
    import magie as X
    clear(S,-30,2,-20,12); zone(S,(-24,20,-14,40,0,14),500); f=front(8); z=L0(S,f-9,2); g=S.g; A=[]
    for r in range(3):
        for i in range(13):
            y=-3+i*2.0+(r%2)*1.; x=front(y)-9.2-r*2.4; n='prismiste_jade' if r==2 and i%2==0 else 'archer_jade'; b=Being(n,(x,y),90+g.normal()*4,seed=i*7+r); tr=.95+.06*i+.05*g.random()-(.0 if r<2 else -.5); h=V.skel(n).length('archerie') if n=='archer_jade' else 0
            if n=='archer_jade': b.do(tr-SHOT,'archerie',0,1.,fade=.3); A.append((tr,(x+.7,y,z+1.45+(L0(S,x,y)-z)),(front(y)+8+9*g.random(),y+g.normal()*4,0),30+3*g.random(),3.4+g.random()*1.4)); 
            else: b.do(tr-1.1,'eclats',0,1.,fade=.3)
            S.beings.append(b)
    for q in range(46): x,y=front(4)-26-8*g.random(),-2+38*g.random(); A.append((1.0+.5*g.random(),(x,y,z+1.6),(front(y)+7+11*g.random(),y+g.normal()*4,0),31+3*g.random(),4.+2*g.random()))
    A=[(t,a,(b[0],b[1],L0(S,b[0],b[1])-.1),v,h) for t,a,b,v,h in A]; X.arrows(S,A); melee(S,-4,40,seed=23,rows=(0,2.6),gap=3.,reserve=0.)
    for i in range(44): y=-6+42*g.random(); x=front(y)+6.5+10*g.random(); run_in(S,'legionnaire_de_ligne' if g.random()<.75 else 'briseur_ecarlate',(x,y),(front(y)+4.6+1.2*g.random(),y),-1.5+2.4*g.random(),seed=i)
    for t,x,y in ((2.0,9,6),(2.15,12,16),(2.35,8,24),(2.5,13,9)):
        x=front(y)+x; zz=L0(S,x,y); S.dust(t,x,y,40,9,2.4,(.12,.20,.17),up=7,life=1.2,a=.4); flash(S,t,x,y,zz+1,46,3.4,3); sparks(S,t,x,y,zz+1,60,9,(1.2,9.,6.)); S.lamp(lambda t_,x=x,y=y,zz=zz:np.array([x,y,zz+2]),lambda t_,t=t:0. if t_<t else 16000*math.exp(-(t_-t)*5),(.3,1.,.7),1.5)
        for b in S.beings:
            if callable(b.path) and b.name in('legionnaire_de_ligne','briseur_ecarlate') and not b.fate:
                p=b.xy(np.array([t-.05,t]))[1]; d=p[:2]-np.array([x,y]); r=np.linalg.norm(d)
                if r<3.6: b.blast(t+r*.02,d/(r+.2)*5,6.5,260,int(b.phase*1e5))
    S.cam=C([(0,f-13.4,-7.2,z+2.6),(1.,f-12.8,-6.6,z+2.7),(3.2,f-9.8,-6.0,z+4.4)]); S.to=C([(0,f-7.4,4,z+1.7),(1.,f-6,5,z+2.3),(2.,f+3,10,z+3.6),(3.2,f+8,13,z+1.2)]); S.fov=lambda t:60.; S.shake=lambda t:.14+.8*math.exp(-max(0,t-2.0)*2.5)*(t>2)
SHOT=2.05
def p09(S):
    """Jade against bronze: the golem takes the blow and gives it back."""
    zone(S,(-14,16,-6,40,0,10),450); y0=9.; f=front(y0); z=L0(S,f,y0); G_=Being('golem_de_selenite',None,90,1.35,seed=3); T_=Being('titan_de_korvath',None,-90,1.35,seed=5)
    T_.do(.05,'double_frappe',.0,1.0,1.75,fade=.2,out=.3); G_.do(.62,'choc',0,1.,.62,fade=.08,out=.25); G_.do(1.15,'revers',0,1.,1.2,fade=.18,out=.3); T_.do(1.62,'alerte',.1,1.2,.5,fade=.08,out=.25,w=.7); G_.do(2.05,'fracas',.35,1.05,1.9,fade=.25,out=.5)
    ga=C([(-2,-2.0),(.5,-1.95),(.83,-1.8),(1.2,-2.25),(1.65,-1.55),(2.3,-1.6),(2.9,-1.0),(3.6,-1.0),(5,-1.)]); ta=C([(-2,2.4),(.3,2.3),(.83,1.7),(1.4,1.8),(1.68,2.0),(2.2,2.9),(2.9,3.0),(3.4,3.8),(5,4.)]); G_.path=lambda T:np.stack([f+ga(T)[:,0],np.full(len(T),y0)],1); T_.path=lambda T:np.stack([f+ta(T)[:,0],np.full(len(T),y0)],1)
    T_.blast(2.98,(5.5,1.2),3.2,-95,4); S.beings+=[G_,T_]
    for t,x,h,n in ((.83,-.4,3.7,70),(1.68,.9,3.6,70),(2.96,1.6,2.6,110)): sparks(S,t,f+x,y0,z+h,n,6.); flash(S,t,f+x,y0-.3,z+h,14,1.6); S.dust(t,f,y0,40,8,2.4,(.22,.19,.17),up=2.5,life=1.3,a=.3); S.lamp(lambda t_,x=x,h=h:np.array([f+x,y0-2.5,z+h]),lambda t_,t=t:0. if t_<t else 1500*math.exp(-(t_-t)*8),(1.,.8,.5),1.)
    melee(S,-1,44,seed=31,gap=2.7,skip=lambda x,y:(abs(x-front(y))<6.5 and y<14.5) ,reserve=.5)
    for i,(x,y,a) in enumerate(((-7.4,6.5,10),(7.6,6.,170),(-6.6,13.6,-20),(6.8,14.4,15))): duel(S,('rempart_jade','lancier_jade','eclaireuse_jade','rempart_jade')[i],'legionnaire_de_ligne',f+x,y,a,310+i)
    S.cam=C([(0,f-3.6,-1.4,z+1.0),(1.6,f-1.6,-1.0,z+1.0),(3.6,f+1.4,-.6,z+1.2)]); S.to=C([(0,f+.3,y0,z+3.1),(1.6,f+.2,y0,z+3.0),(3.6,f+1.0,y0,z+2.4)]); S.fov=lambda t:60.; S.shake=lambda t:.16+sum(1.5*math.exp(-(t-q)*5) for q in(.83,1.68,2.96) if t>=q); lens(S,f-3,0,z+5,1500,(.8,.95,1.))
def p10(S):
    """The guards of the crown break the line. Then a shadow."""
    zone(S,(-14,16,-10,34,0,10),450); y0=5.; f=front(y0); z=L0(S,f,y0); E=Being('gardien_espadon',None,90,1.08,seed=1); H=Being('gardien_gantelets',None,90,1.08,seed=2)
    ea=C([(-2,-3.2),(0,-2.9),(.5,-1.6),(1.1,-1.3),(1.7,.3),(2.3,1.1),(4.5,1.2)]); E.path=lambda T:np.stack([f+ea(T)[:,0],np.full(len(T),y0-1.2)],1); E.do(.02,'taille',0,1.,.95,fade=.15,out=.2); E.do(.95,'fendant',.2,1.05,1.3,fade=.2,out=.3); 
    ha=C([(-2,-3.4),(.3,-3.),(1.,-1.0),(1.6,-.5),(2.2,1.0),(4.5,1.3)]); H.path=lambda T:np.stack([f+ha(T)[:,0],np.full(len(T),y0+1.9)],1); H.do(.55,'direct',0,1.,.8,fade=.15); H.do(1.3,'uppercut',0.,1.,1.4,fade=.18,out=.3); up=lambda t:k01(2.35,2.8,t)
    for b in (E,H): gaze(b,lambda t:np.array([f+2,40.,z+30]),lambda t:.75*up(t),50); S.beings.append(b)
    def foe(n,x,y,t,v,u,sp,k): b=Being(n,None,-92,seed=k); a=C([(-2,x+2.2),(t-.5,x+.5),(t,x),(5,x)]); b.path=lambda T:np.stack([f+a(T)[:,0],np.full(len(T),y)],1); b.do(t-.75,'taille' if n[0]=='l' else 'taille_courte',0,1.,.9); b.blast(t,v,u,sp,k); S.beings.append(b); S.hits.append((t,f+x-.4,y,1.4)); S.hits.append((t+.03,f+x-.3,y,1.6))
    foe('legionnaire_de_ligne',.3,y0-1.6,.42,(5,-2.5),4.4,-220,1); foe('briseur_ecarlate',.9,y0-.6,.46,(6,1.),4.,-200,2); foe('briseur_ecarlate',2.6,y0-1.3,1.70,(4,.5),2.6,-95,3); foe('legionnaire_de_ligne',.55,y0+1.9,1.09,(7.5,.6),3.6,-260,4); foe('legionnaire_de_ligne',2.1,y0+2.1,2.13,(3.5,1.),7.5,-330,5)
    melee(S,8.5,46,seed=41,gap=2.7,reserve=.5); melee(S,-4,3,seed=43,rows=(6.,-6.5),gap=3.,reserve=0)
    for i in range(7): y=y0-2+i*1.1; run_in(S,'legionnaire_de_ligne' if i%3 else 'briseur_ecarlate',(f+11+i%3,y),(f+4.6+(i%2)*1.3,y),-.6+.3*i,seed=90+i)
    import scene
    d=np.array(scene.SKY['sun_dir'],float); d/=np.linalg.norm(d)
    for k,(t0,dx,h,v) in enumerate(((2.45,1.,30,40),(2.75,-12,38,38),(3.0,14,36,42))): b=drake(S,[(t0+q,f+dx+d[0]/d[2]*h,y0-v*q+d[1]/d[2]*h,h+z+2*math.sin(q*2+k)) for q in np.linspace(-3,2.5,7)],1.25,seed_=k) if False else drake(S,[(t0+q,f+dx+d[0]/d[2]*h,y0-v*q+d[1]/d[2]*h,h+z+2*math.sin(q*2+k)) for q in np.linspace(-3,2.5,7)],1.25); b.always=True
    S.dark=lambda t:1-.45*k01(2.3,2.6,t)*(1-k01(2.8,3.2,t)); S.cam=C([(0,f-3.4,-3.4,z+1.5),(1.4,f-1.4,-3.6,z+1.4),(2.4,f+.2,-3.4,z+1.2),(3.6,f+.6,-3.5,z+1.1)]); S.to=C([(0,f+.2,y0,z+1.5),(1.4,f+.8,y0,z+1.5),(2.3,f+1.6,y0+1,z+1.8),(3.,f+2.6,y0+3,z+5.4),(3.6,f+3.6,y0+4,z+9.4)]); S.fov=lambda t:62.; S.shake=lambda t:.25+.7*math.exp(-abs(t-1.7)*6)
# ============================================================================ III. wings
def fire_path(t0,t1,y0,y1,x=lambda y:front(y)-3.4,r=5.2,n=120): return [(t0+(t1-t0)*q,x(y0+(y1-y0)*q),y0+(y1-y0)*q,r) for q in np.linspace(0,1,n)]
def after_fire(S,y0=66,y1=-3.5): return S.scorch(fire_path(0,1,y0,y1),2.2,before=True)
def spit(S,d,aim,t0,t1,rate=1500,speed=62,size=(.4,3.4),life=.62,kind=0,spread=.09,bone=None,E=26000,col=(1.,.42,.10)):
    """The dragon d breathes on aim(t) from t0 to t1: jaw, neck, fire, light."""
    op=lambda t:k01(t0-.32,t0-.05,t)*(1-k01(t1,t1+.28,t)); jaw(d,op); gaze(d,aim,lambda t:.9*k01(t0-.7,t0-.1,t)*(1-k01(t1+.1,t1+.8,t)),80); d.always=True; bone=bone or ('bouche_fx' if d.name=='dragon_de_jade' else 'muzzle')
    def late(S):
        def mouth(t): m=d.where(bone,t); v=np.array(aim(np.clip(t,t0,t1)),float)-m; return m,v/np.linalg.norm(v)
        S.breath(mouth,t0,t1,rate=rate,speed=speed,size=size,life=life,kind=kind,spread=spread)
        n=int((t1-t0)*60); T=t0+(t1-t0)*S.g.random(n)
        S.lamp(lambda t:d.where(bone,t)*.4+.6*np.array(aim(np.clip(t,t0,t1)),float)+np.array([0,0,1.5]),lambda t:E*op(t)*(1+.25*wob(t,1,9)),col,2.5)
    S.late.append(late); return op
def path_of(keys): c=C(keys); return lambda t:c(np.array([t]))[0]
def p11(S):
    """The first drake comes down the line. The ground opens under its fire, up to the lens."""
    L=S.L; zone(S,(-24,22,-14,60,0,14),600); t0,t1=1.05,3.1; ya,yb=66,-3.5; path=fire_path(t0,t1,ya,yb); scar=S.scorch(path,2.2); bn=Burnt(scar); f=front(2); z=L0(S,f-5,-13); X=C([(t,x,y) for t,x,y,r in path[::8]]+[(t1+.25,front(-10)-3.4,-12)]); g0=lambda t:X(np.array([np.clip(t,t0-.2,t1+.2)]))[0]
    melee(S,3,62,seed=9,gap=2.6,burnt=bn,reserve=.6,kills=.2); base=L0(S,0,20)
    for n,x,y,yaw,c,st in (('archer_jade',-6.6,3.0,60,'archerie',.2),('prismiste_jade',-7.4,6.0,70,'eclats',.3)): burn(S,stand(S,n,f+x,y,yaw,c,start=st),bn)
    for i,(x,y,q) in enumerate(((-6.4,0.6,(-9.5,-13)),(-4.6,2.2,(-6.6,-13.5)),(-2.6,4.4,(-3.4,-13)))): b=run_in(S,('eclaireuse_jade','lancier_jade','archer_jade')[i],(f+x,y),(f+q[0],q[1]),.75+.12*i,4.4,seed=i); burn(S,b,bn)
    K=[]; lead=15.
    for t in np.linspace(-.9,4.6,15):
        x,y=g0(t) if t0<=t<=t1 else (g0(t0)+(g0(t0+.05)-g0(t0))/.05*(t-t0) if t<t0 else g0(t1)+(g0(t1)-g0(t1-.06))/.06*(t-t1)); K.append((t,x+1.2+5*(1-k01(0,1.2,t)),y+lead,base+12.5+36*(1-k01(-.4,1.35,t))+15*k01(3.0,4.4,t)))
    d=drake(S,K,1.3,glide=lambda t:k01(.2,.7,t)*(1-k01(2.9,3.2,t)),rate=1.05); aim=lambda t:np.array([*g0(t),L0(S,*g0(t))+.3]); spit(S,d,aim,t0,t1); S.blaze(scar,S.T,1.,hold=3.5)
    for q in np.linspace(.04,1,11):
        tt=t0+(t1-t0)*q; x,y=g0(tt); h=L0(S,x,y); S.lamp(lambda t,x=x,y=y,h=h:np.array([x,y,h+1.6]),lambda t,tt=tt,q=q:0. if t<tt else 5200*(1+.28*wob(t,q*40,7))*math.exp(-(t-tt)*.28)*k01(0,.12,t-tt))
    for q in np.linspace(0,1,34): tt=t0+(t1-t0)*q; x,y=g0(tt); S.dust(tt,x,y,12,9,3.2,(.13,.10,.085),up=7,life=1.6,a=.42)
    for k,(dx,dt) in enumerate(((22,.35),(-26,.8))): drake(S,[(t,front(20)+dx+3*math.sin(t+k),y0,base+h) for t,y0,h in ((-1+dt,150,66),(1+dt,86,34),(3+dt,18,24),(4.5+dt,-30,34))],1.2)
    S.cam=C([(0,f-5.2,-11.6,z+2.5),(1.6,f-5.0,-12.0,z+2.4),(3.0,f-4.8,-13.6,z+2.0),(4.2,f-4.6,-14.4,z+1.7)]); S.to=C([(0,f+3.5,66,z+22),(.8,f+1.5,50,z+13),(1.6,f-1.2,30,z+6.6),(2.5,f-2.2,16,z+5.2),(3.05,f-2.6,8,z+5.8),(4.2,f-3.,8,z+4.4)]); S.fov=lambda t:56+6*k01(1.5,3.,t); S.shake=lambda t:.12+.95*k01(1.5,3.05,t)*math.exp(-max(0,t-3.1)*1.6)
def p12(S):
    """Wing to wing with a drake over the burning field."""
    L=S.L; scar=after_fire(S); t0,t1=.55,2.5; path=fire_path(t0,t1,34,92,x=lambda y:front(y)-10.5,r=5.0); clear(S,-22,30,-20,150); s2=S.scorch(path,2.0); base=L.z(-14,40); zone(S,(-50,20,0,110,0,26),800); X=C([(t,x,y) for t,x,y,r in path[::8]]+[(t1+.25,front(100)-10.5,99.5)]); g0=lambda t:X(np.array([np.clip(t,t0-.2,t1+.2)]))[0]; bn=Burnt(s2,way=(0,1))
    melee(S,14,96,seed=21,rows=(1.6,4.2),gap=4.2,reserve=.6,burnt=bn,kills=.2)
    for i in range(14): y=30+i*4.4; run_in(S,['archer_jade','lancier_jade','rempart_jade'][i%3],(front(y)-6-3*(i%2),y),(front(y)-24,y+6),-.6+.1*i,4.2,seed=i,burnt=bn)
    v=(g0(1.5)-g0(1.4))/.1; at=lambda t:g0(t) if t0<=t<=t1 else g0(np.clip(t,t0,t1))+v*(t-np.clip(t,t0,t1)); K=[]
    for t in np.linspace(-.9,3.9,11): x,y=at(t); K.append((t,x+8.5+1.4*math.sin(t*1.3)+2.5*k01(2.4,3.5,t),y-12,base+13.5+1.6*math.sin(t*1.9+1)+9*k01(2.3,3.5,t)))
    d=drake(S,K,1.3,glide=lambda t:.85*k01(.2,.6,t)*(1-k01(1.35,1.6,t))+.5*k01(2.05,2.3,t)*(1-k01(2.4,2.6,t)),rate=1.1); spit(S,d,lambda t:np.array([*g0(t),L0(S,*g0(t))+.3]),t0,t1,rate=1300,speed=60,size=(.4,3.2),life=.6)
    S.blaze(s2,S.T,.9,hold=3.); S.blaze(scar,S.T,.38,hold=60,box=(-30,20,8,66),flame=.9); fires(S,[(front(y)-3.4,y) for y in (12,24,36,48,60)])
    for q in np.linspace(.05,1,7): tt=t0+(t1-t0)*q; x,y=g0(tt); h=L0(S,x,y); S.lamp(lambda t,x=x,y=y,h=h:np.array([x,y,h+1.8]),lambda t,tt=tt,q=q:0. if t<tt else 5200*(1+.28*wob(t,q*40,7))*k01(0,.12,t-tt))
    for q in np.linspace(0,1,30): tt=t0+(t1-t0)*q; x,y=g0(tt); S.dust(tt,x,y,10,8,3.,(.13,.10,.085),up=6,life=1.6,a=.4)
    for k,(dx,dy,h,dt) in enumerate(((30,14,20,0),(44,-22,30,.3),(12,48,27,.1))): drake(S,[(t,front(20)+dx+3*math.sin(t+k),20+dy+30*(t-dt),base+h+1.5*math.sin(t*1.7+k)) for t in (-1.2,.5,2,3.6,4.4)],1.2)
    F=path_of(K); S.cam=lambda t:np.array([F(min(t,2.4))[0]+22.-1.6*t,F(t*.97)[1]+15.-3.6*t,base+13.5+2.0*t+.35*wob(t,2)]); S.to=lambda t:np.array([F(t)[0]-3.5,F(t)[1]+3.5-1.5*k01(2.,3.,t),(base+12.4)*(1-k01(2.,2.8,t))+(F(t)[2]-.8)*k01(2.,2.8,t)]); S.fov=lambda t:63.; S.shake=lambda t:.18
def lock(S,th,where,k=1,seed=0,scale=1.,fall=(7.,9.,-3.),spin=150.,fromd=(8.,-58.,6.),fromj=(-44.,-34.,-20.)):
    """Jade against scarlet: the claws close, and they fall together, turning around each other, belly to belly."""
    w=np.array(where,float); R=3.7*scale; ph0=math.radians(200 if k>0 else -20); ce=lambda u:w+np.stack([fall[0]*k*u,fall[1]*u*np.exp(-.25*u),fall[2]*u-3.9*u*u*(u>0)],-1); ph=lambda u:ph0+math.radians(spin)*k*(u+.35*u*u)
    def mk(sign,fr):
        c=C([(th-3.2,*(w+np.array([fr[0]*k,fr[1],fr[2]])*1.45)),(th-1.9,*(w+np.array([fr[0]*k,fr[1],fr[2]])*.80)),(th-.85,*(w+np.array([fr[0]*k,fr[1],fr[2]])*.33)),(th-.12,*(w+np.array([math.cos(ph0)*sign*R*1.3,math.sin(ph0)*sign*R*1.3,-.6*sign]))),(th+.25,*(w+np.array([math.cos(ph(.25))*sign*R,math.sin(ph(.25))*sign*R,-.9])))])
        def f(T):
            T=np.asarray(T,float); u=T-th; a=c(np.minimum(T,th+.25)); up=np.maximum(u,0); b=ce(up)+np.stack([np.cos(ph(up))*sign*R,np.sin(ph(up))*sign*R,.8*sign*np.sin(ph(up)*.7)],-1); m=M.sm(-.10,.25,u)[:,None]; return M.gauss(a*(1-m)+b*m,3.5)
        def ori(t): u=max(0,t-th); h=math.degrees(ph(u))+(180 if sign>0 else 0); return h,52-10*u,18*sign*math.sin(u*2.4)+35*k*sign*M.sm(.6,1.8,u),float(M.ss(-.85,.12,t-th))
        return f,ori
    a,oa=mk(1,fromd); b,ob=mk(-1,fromj); d=drake(S,a,1.22*scale,rate=lambda t:1.+.9*k01(-.5,.1,t-th)); d.ori=oa; j=jade(S,b,1.18*scale,rate=lambda t:1.05+.75*k01(-.7,.1,t-th)); j.ori=ob; d.always=j.always=True; d.phase=.1+seed*.3; j.phase=.6+seed*.2
    jaw(j,lambda t:k01(-.5,-.15,t-th)*(1-.75*k01(.02,.14,t-th))); jaw(d,lambda t:k01(-.05,.18,t-th)*(1-.4*k01(.9,1.3,t-th)))
    def neck(o,p,bone): 
        def aim(S): pass
        return lambda t:ce(max(0,t-th))+np.array([math.cos(ph(max(0,t-th)))*p*R*.8,math.sin(ph(max(0,t-th)))*p*R*.8,3.2])
    gaze(j,neck(j,1,0),lambda t:.9*k01(-.8,-.1,t-th),80); gaze(d,neck(d,-1,0),lambda t:.55*k01(-.1,.4,t-th),70)
    g=S.g; x,y,z=w; n=170; q=g.normal(size=(n,3))*9; S.sim.add(n,t0=th+g.random(n)*.05,life=.4+.8*g.random(n),x=x,y=y,z=z+1,vx=q[:,0]+5*k,vy=q[:,1]+5,vz=q[:,2],drag=1.3,rise=-3.,s0=.06,s1=.02,a=1.,kind=2,r=np.where(g.random(n)<.5,11.,2.),g=np.where(g.random(n)<.5,4.,9.),b=2.5); flash(S,th,x,y,z+1,20,2.4)
    for i in range(16): u=i*.09; c=ce(np.array([u]))[0]; sparks(S,th+u,c[0],c[1],c[2]+1.5,8,5.,(9.,3.,.8) if i%2 else (1.,7.,4.))
    S.lamp(lambda t:np.array([x-3*k,y-2,z+4]),lambda t:22000*math.exp(-(t-th)*8) if t>=th else 0.,(1,.7,.35),2.); return d,j
def p13(S):
    """The dragons of jade come out of the trees and close on the drakes."""
    L=S.L; scar=after_fire(S); base=L.z(0,30); S.blaze(scar,S.T,.34,hold=60,box=(-30,20,-4,66)); zone(S,(-40,30,-10,80,4,40),800); fires(S,[(front(y)-3.4,y) for y in (4,18,32,46,60)])
    melee(S,-6,60,seed=31,rows=(2.6,),gap=4.,reserve=.7); lock(S,1.35,(-3,34,base+28),1,0); lock(S,2.35,(26,68,base+36),-1,2)
    j=jade(S,[(-1.2,-74,58,base+4),(.5,-46,64,base+14),(2,-24,72,base+20),(3.6,-4,84,base+24),(4.6,10,96,base+27)],1.18,rate=1.05); e=drake(S,[(-1.2,60,60,base+34),(.5,40,80,base+31),(2,18,94,base+30),(3.6,-8,104,base+33),(4.6,-24,100,base+36)],1.2); E=path_of([(-1.2,60,60,base+34),(.5,40,80,base+31),(2,18,94,base+30),(3.6,-8,104,base+33),(4.6,-24,100,base+36)]); spit(S,j,lambda t:E(t)+np.array([0,0,1.]),1.7,3.0,rate=700,kind=3,size=(.3,1.9),life=.6,spread=.05,E=9000,col=(.3,1.,.6))
    S.cam=C([(0,-20,2,base+17),(.8,-17.5,8,base+21),(1.35,-15.5,11,base+25),(2.2,-13.5,14,base+24),(3.6,-12.5,16,base+17)]); S.to=C([(0,-10,17,base+19),(.8,-6.5,27,base+26),(1.35,-2.6,35,base+28.5),(2.1,2.2,39,base+25.5),(2.8,7.2,44,base+17.5),(3.6,12.8,46,base+4.5)]); S.fov=lambda t:66-10*k01(.6,1.4,t); S.shake=lambda t:.15+1.3*math.exp(-max(0,t-1.35)*5)*(t>1.3)
def p14(S):
    """A chase between the spires: the hunter hunted."""
    L=S.L; scar=after_fire(S); base=float(L.z(20,40)); S.blaze(scar,S.T,.34,hold=60,box=(-30,20,-4,66)); fires(S,[(front(y)-3.4,y) for y in (4,18,32,46,60)]); zone(S,(-30,70,-20,110,4,44),900); melee(S,0,60,seed=37,rows=(2.6,),gap=4.2,reserve=.6)
    J=[(-1.,-34,-40,base+15),(-.2,-20,-22,base+17),(.6,-3,-3,base+19),(1.4,15,17,base+17.5),(2.1,31,36,base+20.5),(2.8,40,58,base+28),(3.6,34,82,base+38),(4.6,16,102,base+44)]; j=jade(S,J,1.2,rate=lambda t:1.15-.2*k01(1.7,2.2,t),roll=lambda t:-360*M.ss(.75,1.75,t)); jp=path_of(J)
    D=[(t+.62,x-1.5+(2.5 if i%2 else -1),y-2,z+3.) for i,(t,x,y,z) in enumerate(J[:6])]; D=[(-1.2,-50,-62,base+22)]+D+[(4.4,52,70,base+12),(5.2,58,84,base-2)]; d=drake(S,D,1.25,rate=1.25); spit(S,d,lambda t:jp(t+.02)+np.array([-1.,-3.,1.2]),.55,1.85,rate=1100,speed=70,size=(.35,2.6),life=.55,spread=.07,E=16000)
    # the other one was waiting
    J2=[(-1.,78,30,base+30),(.6,66,40,base+29),(1.7,52,45,base+27.5),(2.6,36,50,base+31),(3.6,14,62,base+40),(4.6,-6,76,base+46)]; j2=jade(S,J2,1.2,rate=1.1); dp=path_of(D); spit(S,j2,lambda t:dp(t)+np.array([0,0,1.5]),1.75,2.6,rate=1500,speed=66,kind=3,size=(.35,2.4),life=.55,spread=.05,E=14000,col=(.3,1.,.6)); jaw(d,lambda t:.8*k01(2.2,2.4,t)); d.roll=lambda t:150*M.ss(2.25,3.6,t)
    def late(S):
        g=S.g
        for i in range(60):
            t=2.05+i*.03; p=d.where('body',t); n=14; q=g.normal(size=(n,3)); S.sim.add(n,t0=t+g.random(n)*.03,life=.5+.5*g.random(n),x=p[0]+q[:,0]*1.6,y=p[1]+q[:,1]*1.6,z=p[2]+q[:,2]*1.,vx=0,vy=0,vz=1.5,drag=2.,rise=2.,s0=.7,s1=1.9,heat=.9,a=.7,kind=3 if i%3 else 0); S.sim.add(4,t0=t,life=1.4+g.random(4),x=p[0],y=p[1],z=p[2]+1,vx=g.normal(size=4),vy=g.normal(size=4),vz=1.,drag=1.,rise=1.,s0=.8,s1=3.2,a=.3,kind=1,r=.05,g=.05,b=.05)
    S.late.append(late)
    S.cam=lambda t:np.array(jp(t*.93-.30))+np.array([9.5-3.*t,-9.5-1.2*t,3.2+1.0*t]) if False else CAM14(t,jp); S.to=lambda t:jp(t+.10)*(1-.45*k01(1.9,2.5,t))+dp(t)*(.45*k01(1.9,2.5,t))+np.array([0,0,.6]); S.fov=lambda t:66.; S.shake=lambda t:.35+.5*math.exp(-abs(t-2.1)*5)
def CAM14(t,jp): q=C([(-.2,17.,5.,2.),(.8,18.5,3.,2.6),(1.6,17.5,-7,4.5),(2.4,2.,-23.,8.),(3.6,-8,-33,11.)])(np.array([t]))[0]; return jp(t*.97)+q
def p15(S):
    """Varkhun. The sky goes dark, it falls on them, and the ground rises."""
    L=S.L; scar=after_fire(S); y0=28.; x0=front(y0)-1; base=float(L.z(-8,24)); TI=1.75; S.smoke=.4
    ring=[(TI+.02+q*.32,x0+math.cos(a)*q*13,y0+math.sin(a)*q*13,2.6+2*(1-q)) for q in np.linspace(0,1,14) for a in np.linspace(0,6.283,int(6+34*q),endpoint=False)]; s2=S.scorch(ring,1.25,tree=False); bn=Burnt(s2,(x0,y0)); S.blaze(scar,S.T,.34,hold=60,box=(-30,20,44,66)); S.blaze(scar,S.T,.10,hold=60,box=(-30,20,8,44),flame=.5); q=(s2[1]>y0+3); S.blaze(tuple(v[q] for v in s2),S.T,.14,hold=60,flame=.7); zone(S,(-30,30,-20,60,0,26),900); fires(S,[(front(y)-3.4,y) for y in (0,48,62)],2600)
    melee(S,-3,58,seed=44,gap=3.2,reserve=.8,burnt=bn,skip=lambda x,y:math.hypot(x-x0,y-y0)<4.5 or (abs(x-(x0-7))<2.6 and y<2))
    lock(S,-.6,(-24,54,base+36),1,3) if False else None
    for k,(x,y,h,r) in enumerate(((-26,56,27,17),(28,64,33,20))):
        for n,o in (('syrkha',0.),('dragon_de_jade',2.6)): c=[(t,x+math.cos(o+t*1.2)*r*.55,y+math.sin(o+t*1.2)*r*.6,base+h+3*math.sin(t*2+o)) for t in np.linspace(-1.2,6.4,15)]; (drake if n=='syrkha' else jade)(S,c,1.2 if n=='syrkha' else 1.15)
    # its prey: a dragon of jade caught in the air and driven into the ground, and it stays there, under the claws, for all to see
    JJ=[(-1.2,x0-40,y0+18,base+34),(-.2,x0-22,y0+13,base+31),(.6,x0-9,y0+9,base+28.5),(1.15,x0-3.4,y0+4,base+21),(1.52,x0-2.2,y0-3.5,base+9),(TI,x0-2.4,y0-8.2,base+1.9),(TI+.2,x0-2.4,y0-8.6,base+1.6),(TI+.6,x0-2.4,y0-8.7,base+1.7),(7,x0-2.4,y0-8.7,base+1.7)]; j=jade(S,JJ,1.25,rate=lambda t:1.2*(1-k01(TI-.2,TI+.1,t))); j.ori=lambda t:(-60,-10+0*t,(150*k01(.95,TI,t)),k01(.75,1.35,t)); jaw(j,lambda t:k01(1.0,1.3,t)*(1-.4*k01(TI+.6,TI+1.4,t))); j.always=True; j.ground=lambda t:k01(TI-.3,TI,t); j.gl=lambda t:k01(TI-.35,TI+.1,t)
    zf=base+112*.84/16; V=[(-.9,x0+30,y0+128,base+152),(.3,x0+14,y0+68,base+100),(1.1,x0+4.5,y0+25,base+48),(TI-.13,x0,y0+3,zf+7),(TI,x0,y0+.3,zf-.4),(TI+.22,x0,y0-.1,zf-1.0),(TI+.8,x0,y0-.2,zf-.1),(TI+1.6,x0,y0-.2,zf),(8,x0,y0-.2,zf)]; v=Flier('varkhun',V,.84,rate=.8,glide=lambda t:1.,heave=.05); v.ground=lambda t:k01(TI-.25,TI,t); v.do(.25,'dive',.5,.7,1.5,fade=.35,out=.2); v.do(TI-.24,'land',1.0,1.1,1.25,fade=.22,out=.45); v.do(TI-.05,'idle',0,1.,loop=True,fade=.4,hold=True); v.L.sort(key=lambda l:l[0]); v.do(TI+1.0,'roar',.05,.90,fade=.45,out=.6); v.ori=lambda t:(-90+7*k01(TI,TI+1.8,t),-42*(1-k01(TI-.42,TI,t)),0,k01(TI-.7,TI-.1,t)); v.always=True; S.beings.append(v)
    S.dust(TI,x0,y0,120,50,3.6,(.11,.085,.075),up=1.6,life=.75,a=.24,ring=9); S.dust(TI+.04,x0,y0+9,60,24,3.4,(.12,.09,.08),up=10,life=.9,a=.2,ring=8)
    g=S.g; n=520; an=g.random(n)*6.28; sp=10+26*g.random(n); S.sim.add(n,t0=TI+g.random(n)*.06,life=.8+1.5*g.random(n),x=x0+np.cos(an)*5,y=y0+np.sin(an)*5,z=base+.5,vx=np.cos(an)*sp,vy=np.sin(an)*sp,vz=6+16*g.random(n),drag=.9,rise=-5.,s0=.06,s1=.02,a=1.,kind=2,r=10.,g=3.,b=.5,ground=base)
    n=90; an=g.random(n)*6.28; S.sim.add(n,t0=TI+g.random(n)*.1,life=.6+.5*g.random(n),x=x0+np.cos(an)*6,y=y0+np.sin(an)*6,z=base+.6,vx=np.cos(an)*24,vy=np.sin(an)*24,vz=4+7*g.random(n),drag=2.4,rise=2.,s0=.8,s1=3.4,heat=.95,a=.75,kind=0,ground=base)
    S.lamp(lambda t:np.array([x0,y0-8,base+3.]),lambda t:0. if t<TI else 70000*math.exp(-(t-TI)*4)+9000*(1+.2*wob(t,3,8)),(1,.36,.08),3.); S.lamp(lambda t:np.array([x0-4,y0-17,base+6.]),lambda t:0. if t<TI+.5 else 9000*k01(TI+.3,TI+1.2,t),(1,.40,.18),3.)
    S.dark=lambda t:1-.6*k01(.35,1.2,t)*(1-.8*k01(TI,TI+.7,t)); zc=L0(S,x0-7,-10); S.cam=C([(0,x0-7.5,-9.5,zc+2.0),(1.2,x0-7.0,-10.5,zc+2.0),(TI,x0-6.8,-11.2,zc+2.1),(TI+.5,x0-6.6,-12.6,zc+2.4),(3.6,x0-6.0,-11.0,zc+2.4),(5.4,x0-4.4,-4.0,zc+2.2)]); S.to=C([(0,x0-3,34,base+19),(.7,x0-1,38,base+31),(1.25,x0+1,30,base+27),(TI,x0,24,base+9),(TI+.5,x0,24,base+7.5),(3.,x0,24,base+8.6),(3.9,x0,22,base+9.6),(5.4,x0+.4,20,base+10.2)]); S.fov=lambda t:63.-13*k01(3.0,5.2,t); S.shake=lambda t:.12+(2.6*math.exp(-(t-TI)*3.2) if t>=TI else .25*k01(.6,TI,t))+.5*k01(TI+1.35,TI+1.7,t)*(1-k01(5.,5.4,t))
def p16(S):
    """Its breath. There is no line any more."""
    L=S.L; scar=after_fire(S); y0=30.; x0=front(y0)-1; base=float(L.z(-8,24)); clear(S,-34,4,-22,20); t0,t1=.55,2.75; A=lambda t:math.radians(-52-96*M.ss(t0-.1,t1,t)); R=lambda t:21+3*math.sin(t*3); X=lambda t:np.array([x0+math.cos(A(t))*R(t),y0-3+math.sin(A(t))*R(t)]); path=[(t,x0+math.cos(A(t))*r,y0-3+math.sin(A(t))*r,3.6) for t in np.linspace(t0,t1,70) for r in (11,14.5,18,21.5,25)]; s2=S.scorch(path,1.2); bn=S.bn=Burnt(s2,(x0,y0)); S.blaze(s2,S.T,.75,hold=3.2); S.blaze(scar,S.T,.3,hold=60,box=(-30,20,40,66)); zone(S,(-30,30,-20,60,0,26),900); fires(S,[(front(y)-3.4,y) for y in (48,62)],2600)
    v=Flier('varkhun',lambda T:np.tile([x0,y0,base+112*.84/16],(len(T),1)).astype(float),.84,glide=lambda t:1.,heave=0.); v.do(-3,'idle',0,1.,loop=True,hold=True,fade=.01); v.do(-.35,'flame',.25,1.,3.9,fade=.4,out=.5); v.ori=lambda t:(-86-6*k01(.4,2.6,t),0,0,1.); v.ground=lambda t:1.; S.beings.append(v); spit(S,v,lambda t:np.array([*X(np.clip(t,t0,t1)),base+.6]),t0,t1,rate=2300,speed=70,size=(.7,4.6),life=.66,spread=.08,E=52000)
    g=S.g
    for i in range(46):
        a=math.radians(-150+110*g.random()); r=9+15*g.random(); x,y=x0+math.cos(a)*r,y0-3+math.sin(a)*r; n=['rempart_jade','lancier_jade','archer_jade','eclaireuse_jade','lancier_jade','gardien_gantelets'][int(g.integers(6))]; d=np.array([-.55+g.normal()*.15,-1.]); d/=np.linalg.norm(d); run_in(S,n,(x,y),tuple(np.array([x,y])+d*(16+8*g.random())),-.3+.7*g.random(),3.9+.8*g.random(),seed=i,burnt=bn)
    for i in range(5): x=x0-13+i*2.0; stand(S,'rempart_jade',x,3.2+.4*(i%2),face(x0-x,y0-3),'parade',.2,hold=True,seed=i); burn(S,S.beings[-1],bn)
    for q in np.linspace(.05,1,8): tt=t0+(t1-t0)*q; x,y=X(tt); h=L0(S,x,y); S.lamp(lambda t,x=x,y=y,h=h:np.array([x,y,h+2.]),lambda t,tt=tt,q=q:0. if t<tt else 6500*(1+.28*wob(t,q*40,7))*k01(0,.12,t-tt)*math.exp(-(t-tt)*.2))
    for q in np.linspace(0,1,40): tt=t0+(t1-t0)*q; x,y=X(tt); S.dust(tt,x,y,9,10,3.2,(.13,.10,.085),up=7,life=1.5,a=.36)
    drake(S,[(-1,-40,90,base+40),(1,-14,70,base+34),(2.6,10,56,base+33),(4.4,40,50,base+42)],1.2); jade(S,[(-1,60,60,base+46),(1,34,66,base+42),(2.6,6,74,base+40),(4.4,-24,70,base+48)],1.15)
    z=L0(S,x0-9,-9); S.cam=C([(0,x0-10.,-7.5,z+2.2),(1.6,x0-10.6,-9.5,z+2.3),(3.4,x0-11.2,-12.5,z+2.6)]); S.to=C([(0,x0-1.,24,base+8.5),(1.4,x0-1.5,22,base+7.),(3.4,x0-3.,20,base+6.4)]); S.fov=lambda t:62.; S.shake=lambda t:.2+1.1*k01(.5,.9,t)*(1-k01(2.6,3.2,t))
# ============================================================================ IV. the right arm, the left arm, the Chief
def fallen(S,box,n,seed=0,side=None):
    import armees as A; return A.dead(S,box,n*2,seed,side)
def fallen_(S,box,n,seed=0,side=None):
    g=np.random.default_rng(seed)
    for i in range(n): b=Being([['lancier_jade','rempart_jade','archer_jade','eclaireuse_jade'],['legionnaire_de_ligne','briseur_ecarlate']][side if side is not None else int(g.random()<.35)][int(g.integers(2))],(box[0]+(box[1]-box[0])*g.random(),box[2]+(box[3]-box[2])*g.random()),360*g.random(),seed=i); b.do(-9,'chute',2.5,1e-6,hold=True,free=True,fade=.01); S.beings.append(b)
def ruin(S,keep=None,seed=1,flames=.32,spots=16,box=(-26,24,-20,70)):
    """The land after the dragons."""
    g=np.random.default_rng(seed); pa=fire_path(0,1,72,-24); far=lambda c:keep is None or not any(keep(c[1]+a,c[2]+b) for a in(-5,0,5) for b in(-4,0,4)); scar=S.scorch([c for c in pa if far(c)] or pa[:1],2.2,before=True); [S.scorch([c for c in pa if not far(c)],-1,before=True) if not all(far(c) for c in pa) else None]; pts=[]
    for i in range(spots):
        x,y,r=box[0]+(box[1]-box[0])*g.random(),box[2]+(box[3]-box[2])*g.random(),2.5+4*g.random()
        if keep and keep(x,y): continue
        pts.append((0.,x,y,r))
    s2=S.scorch(pts,1.0,before=True); 
    for q,d in ((scar,flames),(s2,flames*.7)):
        if keep: k=np.array([not keep(x,y) for x,y in zip(q[0],q[1])]); q=tuple(v[k] for v in q)
        S.blaze(q,S.Tw,d,hold=60,flame=.9)
    fires(S,[(x,y) for _,x,y,r in pts[:7]]+[(front(y)-3.4,y) for y in (28,50)],1800); return pts
def steps(S,b,E=1.,n=16):
    """Dust, a tremor and a mark in S.steps where the heavy feet land."""
    b.always=True
    def late(S):
        for d in 'RL':
            i=b.sk.roles['foot'+d]; z=b.Pw[:,i,2]-S.G(b.Pw[:,i,0],b.Pw[:,i,1]); low=z<z.min()+.10*b.scale; v=np.linalg.norm(np.gradient(b.Pw[:,i,:2],axis=0),axis=1)*60; on=low&(v<.5)
            for j in np.nonzero(on&~np.roll(on,1))[0]:
                t=b.Tw[j]
                if -.2<t<S.Tw and not any(abs(t-q)<.35 and w==d for q,w in S.steps): S.steps.append((float(t),d)); x,y=b.Pw[j,i,:2]; S.dust(t,x,y,int(n*E),4.2*E,1.5*E,(.17,.12,.10),up=1.6,life=1.2,a=.34); sparks(S,t,x,y,S.G(x,y)+.2,int(16*E),3.4*E,(9.,2.6,.4))
        print('steps',b.name,sorted(round(t,2) for t,_ in S.steps),flush=True)
    b.keep=True; S.late.append(late)
def tremor(S,base=.14,k=1.): return lambda t:base+k*sum(math.exp(-(t-q)*6) for q,_ in S.steps if t>=q)
def back(S,n,p,q,t0,v,yaw,seed=0,guard=None):
    """Steps back without turning its back."""
    b=Being(n,travel(p,q,t0,v,.4),yaw,seed=seed,guard=guard); S.beings.append(b); return b
def p17(S):
    """The ground knows before they do."""
    y0=24.; f=front(y0); flat(S,f-12,f+12,2,32); keep=lambda x,y:abs(x-f)<4.2 and -8<y<34; ruin(S,keep,2); zone(S,(-16,16,-6,40,0,8),600); v=1.51*1.4/1.8*1.12; k=Being('korvath',lambda T:np.stack([np.full(len(T),f+.4),y0-6-v*(np.asarray(T)+.7)],1),0,1.4,seed=3); k.hide='eclat|onde|aur|traine'; k.phase=.12; S.beings.append(k); steps(S,k,1.25)
    def late(S):
        i=k.sk.idx['marteau']
        for t in np.arange(-.3,S.Tw,.03):
            j=int(np.clip((t-k.Tw[0])*60,0,len(k.Tw)-1)); p=k.Pw[j,i]; S.dust(t,p[0],p[1]+.6,1,1.4,1.2,(.16,.11,.09),up=1.,life=1.1,a=.22); sparks(S,t,p[0],p[1]+.5,S.G(p[0],p[1])+.1,3,2.4,(11.,3.4,.5))
    S.late.append(late); fallen(S,(f-7,f-2.6,13,26),5,3,0); fallen(S,(f+2.6,f+8,13,26),4,4,1)
    z=L0(S,f,12); S.cam=C([(0,f-1.9,8.6,z+.55),(3.2,f-1.6,7.2,z+.6)]); S.to=C([(0,f+.5,y0-7,z+.95),(2.,f+.4,y0-9,z+1.0),(3.2,f+.3,y0-10,z+1.5)]); S.fov=lambda t:44.; S.shake=tremor(S,.08,.9); S.focus=(lambda t:C([(0,9.8),(3.2,6.6)])(np.array([t]))[0][0],1.6); lens(S,f-4,6,z+4,260)
def p18(S):
    """Out of the smoke: Korvath, the right arm."""
    y0=26.; f=front(y0); flat(S,f-14,f+14,2,34); keep=lambda x,y:abs(x-f)<6.5 and -8<y<34; ruin(S,keep,3); zone(S,(-18,18,-6,44,0,10),700); v=1.51*1.4/1.8*1.15; k=Being('korvath',lambda T:np.stack([np.full(len(T),f),y0-v*(np.asarray(T)+.7)],1),0,1.4,seed=3); k.hide='eclat|onde|aur|traine'; k.phase=.3; S.beings.append(k); steps(S,k,1.3); g=S.g
    n=460; T=-3+g.random(n)*(S.T+2.); x=f+(g.random(n)-.5)*24; y=y0-3.2+g.random(n)*7+0*T; d=np.abs(x-f); S.sim.add(n,t0=T,life=2.2+1.4*g.random(n),x=x,y=y,z=g.random(n)*1.6+L0(S,f,y0),vx=(x-f)*.10+g.normal(size=n)*.4,vy=-.5*g.random(n),vz=.8+1.6*g.random(n),drag=.5,rise=.7,s0=1.6,s1=3.6+2*g.random(n),a=.25,kind=1,r=.085,g=.060,b=.052)
    for i,(x,y,n_) in enumerate(((-3.9,14.4,'lancier_jade'),(-2.3,13.6,'rempart_jade'),(2.4,13.8,'rempart_jade'),(4.2,14.8,'lancier_jade'),(-5.9,16.,'archer_jade'),(6.1,16.2,'eclaireuse_jade'))): back(S,n_,(f+x,y),(f+x*1.12,y-4.2),.15+.12*i,1.25,face(-x*.06,1),seed=i)
    S.lamp(lambda t:np.array([f,y0+5,L0(S,f,y0)+5.]),lambda t:17000*(1+.15*wob(t,2,6)),(1.,.34,.10),3.); z=L0(S,f,9); S.cam=C([(0,f-1.2,5.6,z+1.9),(3.8,f-.4,4.2,z+1.5)]); S.to=C([(0,f,y0,z+3.6),(3.8,f,y0-4,z+4.0)]); S.fov=lambda t:47-3*k01(0,3.8,t); S.shake=tremor(S,.10,1.1)
def p19(S):
    """The golem stands in his way. Once."""
    y0=16.; f=front(y0); TI=1.74; flat(S,f-16,f+14,-4,28); keep=lambda x,y:abs(x-f)<13 and y<24; ruin(S,keep,4); zone(S,(-18,18,-6,44,0,10),600); G_=Being('golem_de_selenite',None,90,1.3,seed=3); K=Being('korvath',None,-90,1.4,seed=2); K.hide='eclat|onde|aur|traine'; K.always=G_.always=True
    kx=C([(-2,4.6),(0,3.9),(.8,3.3),(TI,2.9),(6,2.9)]); gx=C([(-2,-9.),(0,-5.2),(.7,-2.9),(1.2,-1.5),(TI,-1.2),(5,-1.2)]); K.path=lambda T:np.stack([f+kx(T)[:,0],np.full(len(T),y0)],1); G_.path=lambda T:np.stack([f+gx(T)[:,0],np.full(len(T),y0)],1); K.do(-.25,'seisme',2.66-TI-.25,1.,4.35-2.66+TI+.25,fade=.35,out=.6); G_.do(.95,'soulever',.35,1.1,1.2,fade=.25); G_.blast(TI+.01,(-6.5,-.4),1.6,95,6); S.beings+=[G_,K]
    ring=[(TI+.01+q*.42,f+.4+math.cos(a)*q*(15 if math.cos(a)<0 else 7),y0+math.sin(a)*q*9,1.7) for q in np.linspace(.05,1,13) for a in np.linspace(0,6.283,int(5+26*q),endpoint=False) if math.sin(a)*q*9>-3.2]; s2=S.scorch(ring,1.15); bn=Burnt(s2,(f+1,y0)); S.blaze(tuple(q[s2[1]>y0+1.5] for q in s2),S.T,.30,hold=2.5,flame=.8); g=S.g
    for i in range(17): a=math.radians(110+140*g.random()); r=6+7.*g.random(); x,y=f+math.cos(a)*r,y0+math.sin(a)*r*.8; b=back(S,['rempart_jade','lancier_jade','archer_jade','lancier_jade'][i%4],(x+1.4,y),(x-1.4,y),-.4+.5*g.random(),1.3,face(f+3-x,y0-y),seed=i); burn(S,b,bn,1.15)
    for i in range(12): y=y0-9+18*g.random(); stand(S,'legionnaire_de_ligne' if i%3 else 'briseur_ecarlate',f+9+5*g.random(),y,-90+g.normal()*8)
    n=240; an=g.random(n)*6.28; sp=6+18*g.random(n); z0=L0(S,f,y0); S.sim.add(n,t0=TI+g.random(n)*.05,life=.6+1.2*g.random(n),x=f+.4,y=y0,z=z0+.4,vx=np.cos(an)*sp,vy=np.sin(an)*sp,vz=4+12*g.random(n),drag=1.,rise=-5.,s0=.055,s1=.02,a=1.,kind=2,r=11.,g=3.2,b=.5,ground=z0); S.dust(TI,f,y0,90,26,3.2,(.13,.10,.085),up=4,life=1.1,a=.32,ring=2); flash(S,TI,f+.4,y0,z0+1,30,3.4)
    n=70; q=g.normal(size=(n,3)); S.sim.add(n,t0=TI+g.random(n)*.05,life=.7+g.random(n),x=f-1.,y=y0,z=z0+3,vx=-6+q[:,0]*5,vy=q[:,1]*5,vz=3+q[:,2]*4,drag=.8,rise=-5.,s0=.09,s1=.05,a=1.,kind=2,r=.8,g=5.5,b=4.)
    S.lamp(lambda t:np.array([f-.5,y0-3,z0+2.]),lambda t:0. if t<TI else 13000*math.exp(-(t-TI)*4.5)+2500,(1,.40,.10),2.); P.ramp(S,[(-1,1.),(TI-.15,1.),(TI+.25,.34),(TI+1.1,.42),(TI+2.2,1.),(9,1.)])
    z=L0(S,f,6); S.cam=C([(0,f-3.6,2.8,z+1.3),(TI,f-1.9,2.6,z+1.25),(4.4,f-3.4,.6,z+1.6)]); S.to=C([(0,f+1.0,y0,z+3.5),(1.2,f+.8,y0,z+3.7),(TI,f+.4,y0,z+2.4),(4.4,f+.3,y0,z+3.0)]); S.fov=lambda t:62.; S.shake=lambda t:.14+(2.2*math.exp(-(t-TI)*3.4) if t>=TI else 0)
HOV=4.4
def p20(S):
    """Then nothing moves. Ysmera, the left arm, comes down."""
    import magie as X
    y0=22.; f=front(y0)+3; keep=lambda x,y:abs(x-f)<7 and -10<y<30; ruin(S,keep,5,.26); g=S.g; z=L0(S,f,y0); zy=C([(-2,z+34),(0,z+22),(1.4,z+12),(2.6,z+HOV+.5),(3.6,z+HOV),(6,z+HOV)]); Y=Being('ysmera',lambda T:np.stack([np.full(len(T),f),np.full(len(T),y0),zy(T)[:,0]],1),-10,1.35,seed=1); Y.do(-3,'vol',0,.8,loop=True,hold=True,free=True,fade=.01); Y.always=True; S.beings.append(Y)
    n=700; S.sim.add(n,t0=-3+g.random(n)*6,life=5.,x=f-26+52*g.random(n),y=-10+50*g.random(n),z=z+16*g.random(n),vx=g.normal(size=n)*.10,vy=g.normal(size=n)*.10,vz=.10,drag=.2,rise=.05,s0=.03,s1=.03,a=1.,kind=2,r=7.,g=1.6,b=.5)
    # arrows that never arrive
    A=[]
    for i in range(22):
        a=math.radians(200+140*g.random()); e=math.radians(-35+60*g.random()); r=3.1+.8*g.random(); b=(f+math.cos(a)*r*math.cos(e),y0+math.sin(a)*r*math.cos(e),z+HOV+2.6+math.sin(e)*r); A.append((2.25+.35*g.random(),(f-9+15*g.random(),4+4*g.random(),z+1.5),b,34.,.6))
    X.arrows(S,A)
    for i in range(20): x=f-11+20*g.random(); y=6.5+7*g.random(); b=stand(S,['archer_jade','lancier_jade','rempart_jade','archer_jade','prismiste_jade'][i%5],x,y,face(f-x,y0-y)); gaze(b,lambda t:np.array([f,y0,zy(np.array([t]))[0,0]+3]),lambda t:.85*k01(.3,1.1,t),48); b.do(1.1+.3*g.random(),'archerie',.95,1.,1.6) if b.name=='archer_jade' else None
    R=lambda T,p,q:np.stack([np.stack([f+math.cos(p)*0+np.cos(T*q+p+k*2*math.pi/26)*(2.5+.25*np.sin(T+p)),y0+np.sin(T*q+p+k*2*math.pi/26)*(2.5+.25*np.sin(T+p)),zy(T)[:,0]+2.7+.9*np.sin(T*q+p*2+k*2*math.pi/26)*(1 if p<1 else -1)],1) for k in range(26)],1)
    X.chains(S,[(lambda T,p=p,q=q:R(np.asarray(T),p,q),lambda T:np.ones(len(T))*2,lambda T:.95*np.ones(len(T))) for p,q in ((0.,.7),(1.6,-.55))],size=.24,strength=4.)
    S.lamp(lambda t:np.array([f-1.5,y0-5,zy(np.array([t]))[0,0]+3.5]),lambda t:1100*k01(0,1.,t),(1.,.62,.45),1.5); S.lamp(lambda t:np.array([f,y0+3,zy(np.array([t]))[0,0]+5]),lambda t:6000,(1.,.16,.06),2.); S.dark=lambda t:1-.42*k01(0,1.,t); z1=L0(S,f,2); S.cam=C([(0,f-5.,-1.2,z1+2.6),(2.4,f-3.6,.6,z1+3.6),(4.4,f-2.2,2.6,z1+4.6)]); S.to=C([(0,f,y0,z+21.),(1.4,f,y0,z+13.5),(2.6,f,y0,z+HOV+4.6),(4.4,f,y0,z+HOV+5.0)]); S.fov=lambda t:52-13*k01(1.4,4.2,t); S.shake=lambda t:.05
def dangle(t0,t1,seed,amp=1.):
    """Lifted off its feet: arms and legs that search for a hold."""
    a=np.random.default_rng(seed).random(12)*6.28
    def e(s,T,Q,P):
        r=s.sk.roles; w=M.sm(t0,t0+.25,T)*(1-M.sm(t1,t1+.2,T))*amp; side=M.qr(s.yq,np.broadcast_to(np.array([1.,0,0]),(len(T),3))); fwd=M.qr(s.yq,np.broadcast_to(s.sk.fwd,(len(T),3)))
        for j,(b,am,o) in enumerate((('armR',34,-40),('armL',34,40),('thighR',26,8),('thighL',26,-4),('shinR',22,16),('shinL',22,16),('head',12,-18),('chest',9,-10))):
            if b in r: M.turn(s.sk,Q,P,r[b],side if 'arm' not in b else fwd,w*(o+am*np.sin(T*(6.2+j*.55)+a[j]))); M.turn(s.sk,Q,P,r[b],fwd if 'arm' not in b else side,w*am*.5*np.sin(T*(5.1+j*.4)+a[j]+1.7))
        return Q,P
    return e
def p21(S):
    """Her chains."""
    import magie as X
    y0=22.; f=front(y0)+2; keep=lambda x,y:abs(x-f)<9 and -10<y<30; ruin(S,keep,6,.28); g=S.g; z=L0(S,f,y0); zone(S,(-16,18,-6,34,0,12),350); Y=Being('ysmera',lambda T:np.stack([np.full(len(T),f),np.full(len(T),y0),z+HOV+.25*np.sin(np.asarray(T)*1.6)],1),-6,1.35,seed=1); Y.do(-3,'vol',0,1.,loop=True,hold=True,free=True,fade=.01); Y.do(-.55,'chaines',.2,1.15,2.6,fade=.35,out=.5); Y.always=Y.keep=True; S.beings.append(Y); L=[]; t0=.62
    for i,(x,y,n) in enumerate(((-6.2,10.5,'archer_jade'),(-4.4,8.0,'rempart_jade'),(2.4,9.8,'lancier_jade'),(4.4,7.6,'prismiste_jade'),(7.,10.8,'lancier_jade'),(-8.4,13.5,'eclaireuse_jade'))):
        tb=t0+.10*i; h=4.6+2.2*g.random(); th=tb+.42; q0=L0(S,f+x,y); zz=C([(-2,0.),(th-.05,0.),(th+.35,.9),(th+1.0,h),(th+1.7,h+.7),(th+2.02,h+.5),(th+2.32,.2),(6,.0)]); b=Being(n,lambda T,x=x,y=y,zz=zz,q0=q0,th=th:np.stack([f+x*(1-.10*M.sm(th,th+1.2,T)),np.full(len(T),y)+1.2*M.sm(th,th+1.2,T),q0+np.maximum(zz(T)[:,0],0)],1),face(-x,y0-y),seed=i+3); b.free.append((th-.03,1e9)); b.do(tb+.30,'impact',0,.7,.8); b.do(th+2.25,'chute',.95,1.3,hold=True,fade=.12); b.edits.append(dangle(th,th+2.2,i)); b.always=b.keep=True; S.beings.append(b)
        def pts(T,b=b,i=i,tb=tb,th=th):
            T=np.asarray(T); ix=np.clip((T-b.Tw[0])*60,0,len(b.Tw)-1).astype(int); e=b.Pw[ix,b.sk.roles['chest']]+np.array([0,0,.35]); hand=Y.Pw[ix,Y.sk.roles['handR' if i%2 else 'handL']]; u=np.linspace(0,1,38)[None,:,None]; k=1-M.sm(tb,th,T)[:,None,None]; side=np.array([math.cos(i*2.1),math.sin(i*1.3)*.4,.8]); m=hand[:,None]*(1-u)+e[:,None]*u; sag=np.sin(math.pi*u)*(side*(2.6*k+.35)+np.array([0,0,-.7])*(1-k)); wv=np.sin(u*16-T[:,None,None]*15+i)*np.sin(math.pi*u)*(.9*k+.10); return m+sag+wv*np.array([.6,.2,.6])
        L.append((pts,lambda T,tb=tb,th=th:M.sm(tb-.05,th,T)*1.1,lambda T,th=th:1-M.sm(th+2.1,th+2.5,T)))
        S.lamp(lambda t,b=b:b.Pw[int(np.clip((t-b.Tw[0])*60,0,len(b.Tw)-1)),b.sk.roles['chest']]+np.array([0,-1.2,.3]),lambda t,th=th:260*k01(th-.05,th+.1,t)*(1-k01(th+2.1,th+2.4,t)),(1.,.14,.06),.6); tt=th+2.32; S.dust(tt,f+x*.9,y+1.2,26,7,1.9,(.17,.12,.10),up=2.4,life=1.2,a=.34); sparks(S,tt,f+x*.9,y+1.2,q0+.4,26,5.,(10.,2.6,.5)); sparks(S,th,f+x,y,q0+1.4,20,4.,(12.,2.,.6))
    X.chains(S,L,size=.20,strength=5.)
    for i in range(16): x=f-11+22*g.random(); y=1.5+5*g.random(); back(S,['lancier_jade','archer_jade','rempart_jade'][i%3],(x,y),(x-.4,y-2.2),1.0+.6*g.random(),1.5,face(f-x,y0-y),seed=i)
    S.lamp(lambda t:np.array([f-1.5,y0-5,z+HOV+3.5]),lambda t:480,(1.,.62,.45),1.5); S.dark=lambda t:.62; z1=L0(S,f,-2); S.cam=C([(0,f-6.2,-2.6,z1+1.7),(1.6,f-5.0,-2.2,z1+1.6),(3.8,f-3.2,-2.8,z1+1.5)]); S.to=C([(0,f-.2,y0,z+HOV+.4),(1.2,f-.4,y0-6,z+HOV-.6),(2.4,f-.2,y0-8,z+6.),(3.2,f,12,z+3.4),(3.8,f,12,z+3.)]); S.fov=lambda t:60.; S.shake=lambda t:.12+.9*k01(3.,3.2,t)*math.exp(-max(0,t-3.2)*2.5)
def p22(S):
    """The sky burns at her word."""
    import magie as X
    y0=34.; f=front(16); keep=lambda x,y:abs(x-f)<13 and -6<y<30; ruin(S,keep,7,.3); g=S.g; z=L0(S,f,14); zone(S,(-24,18,-10,50,0,20),500); Y=Being('ysmera',lambda T:np.stack([np.full(len(T),f+7),np.full(len(T),y0),z+9+.25*np.sin(np.asarray(T)*1.6)],1),-20,1.5,seed=1); Y.do(-3,'vol',0,1.,loop=True,hold=True,free=True,fade=.01); Y.do(-.6,'feu_celeste',3.2,1.15,3.6,fade=.4,out=.5); Y.always=True; S.beings.append(Y); P_=[]
    for i in range(17): t=.72+i*.135+.05*g.random(); r=i/16; P_.append((t,f+9-21*((i*.618)%1)-2*r,26-20*r+2*g.normal()*.6,.55+.4*g.random()))
    path=[(t+.02+.05*q,x+math.cos(a)*q*1.6,y+math.sin(a)*q*1.6,1.5) for t,x,y,r in P_ for q in (0,1.) for a in ((0,) if q==0 else np.linspace(0,6.28,7,endpoint=False))]; s2=S.scorch(path,1.6); bn=Burnt(s2,None); S.blaze(s2,S.T,.75,hold=2.6)
    class Near:
        """Thrown away from the nearest column."""
        def __call__(s,x,y): return bn(x,y)
        def push(s,x,y): q=min(P_,key=lambda c:(c[1]-x)**2+(c[2]-y)**2); return np.array([x-q[1]+1e-3,y-q[2]])
    for t,x,y,r in P_:
        X.pillar(S,x,y,t,.75,r,a=.7); h=L0(S,x,y); flash(S,t,x,y,h+1,26,3.2); sparks(S,t,x,y,h+.6,50,8.,(11.,3.4,.6)); S.dust(t,x,y,22,10,2.4,(.14,.10,.085),up=6,life=1.2,a=.34); S.lamp(lambda t_,x=x,y=y,h=h:np.array([x,y,h+3]),lambda t_,t=t:0. if t_<t-.03 else 15000*math.exp(-(t_-t)*3.2),(1.,.40,.13),2.)
    for i in range(62):
        x,y=f+7-20*g.random(),2+24*g.random(); n=['rempart_jade','lancier_jade','archer_jade','prismiste_jade','eclaireuse_jade','lancier_jade'][int(g.integers(6))]; d=np.array([-.9,-.55+g.normal()*.3]); d/=np.linalg.norm(d); run_in(S,n,(x,y),tuple(np.array([x,y])+d*(9+8*g.random())),.1+.9*g.random(),3.6+.8*g.random(),seed=i,burnt=Near())
    S.dark=lambda t:.60; z1=L0(S,f-4,-8); S.cam=C([(0,f-6,-13,z1+7.2),(3.4,f-7.4,-10.6,z1+5.4)]); S.to=C([(0,f+1.5,y0-6,z+7.5),(1.0,f+.5,20,z+6.),(3.4,f-2.6,13,z+2.6)]); S.fov=lambda t:60.; S.shake=lambda t:.16+min(1.3,sum(.75*math.exp(-(t-q[0])*6) for q in P_ if t>=q[0]))
def p23(S):
    """The Legion opens. He walks."""
    y0=10.; f=front(y0); flat(S,f-10,f+34,y0-14,y0+14); keep=lambda x,y:abs(y-y0)<3.6 or x<f-4; ruin(S,keep,8,.36,22,(-4,34,-14,40)); zone(S,(-6,34,-8,28,0,10),700); v=1.98*1.35/2.0*1.12; C_=Being('chef_des_legions',lambda T:np.stack([f+12.5-v*(np.asarray(T)+.7),np.full(len(T),y0)],1),-90,1.35,seed=2); C_.phase=.2; C_.hide='etendard' if False else None; S.beings.append(C_); steps(S,C_,.8,12); g=S.g
    for s in (1,-1):
        for r in range(3):
            for i in range(12):
                x=f+2.8+i*1.75+(r%2)*.8; y=y0+s*(2.7+r*1.55)+g.normal()*.08; n='briseur_ecarlate' if (i+r)%4==1 else 'legionnaire_de_ligne'; b=stand(S,n,x,y,face(0,-s) if r==0 else face(-1,-s*.6)); tx=f+12.5; tm=(12.5-(x-f))/v-.7
                if r==0:      # the front rank steps aside as he comes, then salutes
                    b.path=C([(-2,x,y0+s*1.9),(tm-1.9,x,y0+s*1.9),(tm-1.1,x,y),(9,x,y)]) if tm>1.2 else (x,y)
                gaze(b,lambda t,v=v:np.array([f+12.5-v*(t+.7),y0,z0_+4.6]),lambda t:.55,42)
    z0_=L0(S,f+6,y0); globals()['z0_']=z0_
    for x,s in ((9,1),(9,-1),(16,1),(16,-1)): stand(S,'titan_de_korvath',f+x,y0+s*8.4,face(-1,-s*.5),scale=1.25)
    S.lamp(lambda t:np.array([f+16,y0+1.5,z0_+5]),lambda t:15000*(1+.15*wob(t,3,6)),(1.,.32,.09),3.); S.lamp(lambda t:np.array([f+12.5-v*(t+.7)-3.5,y0-2.5,z0_+2.2]),lambda t:420,(1.,.62,.45),1.); z=z0_; S.cam=C([(0,f-1.6,y0-.35,z+1.25),(5.,f-3.6,y0-.55,z+1.2)]); S.to=C([(0,f+9,y0+.1,z+2.8),(5.,f+4.6,y0+.1,z+4.0)]); S.fov=lambda t:48.; S.shake=tremor(S,.07,.55); S.focus=(lambda t:float(12.5-v*(t+.7)+1.6+.4*t),1.5)
def p24(S):
    """The guards of the crown go to him. One stroke."""
    import magie as X
    y0=10.; f=front(y0)-2; TI=1.72; flat(S,f-22,f+20,-10,32); clear(S,f-24,f+4,-14,30); keep=lambda x,y:math.hypot(x-f,y-y0)<12 or (y<y0+2 and abs(x-f)<13); ruin(S,keep,9,.34); zone(S,(-18,18,-8,34,0,10),600); g=S.g; z=L0(S,f,y0); K=Being('chef_des_legions',(f,y0),-90,1.35,seed=2); K.do(-.35,'garde',0,1.,1.,fade=.01); K.do(TI-1.45,'cercle',.25,1.,3.2,fade=.3,out=.6); K.always=True; S.beings.append(K)
    S.clock=lambda t:t if t<TI-.12 else TI-.12+(t-TI+.12)*.17 if t<TI+1.15 else TI-.12+1.27*.17+((t-TI-1.15)-(1-math.exp(-(t-TI-1.15)*2.2))/2.2*.83); S.Tw=S.clock(S.T)+.05
    for i,(a,n) in enumerate(((180,'gardien_espadon'),(150,'gardien_gantelets'),(212,'gardien_espadon'),(236,'gardien_gantelets'),(122,'gardien_espadon'),(262,'gardien_espadon'),(95,'gardien_gantelets'),(196,'lancier_jade'),(166,'rempart_jade'),(248,'lancier_jade'))):
        d=np.array([math.cos(math.radians(a)),math.sin(math.radians(a))]); r1=2.9+.35*(i%3)+(1.6 if i>6 else 0); r0=r1+7.6+.8*(i%2); tt=TI+.012*((a-95)%180)/18; b=Being(n,travel((f+d[0]*r0,y0+d[1]*r0),(f+d[0]*(r1-.5),y0+d[1]*(r1-.5)),TI-7.4/5.2-.12,5.2,.3),face(-d[0],-d[1]),1.08 if i<7 else 1.,seed=i); q=ATT[n][0]; b.do(TI-q[2]*.7,q[0],q[1]-q[2],1.,q[2]+q[3],fade=.2) if n!='gardien_gantelets' else b.do(TI-.62,'bond',.1,1.,1.4,fade=.15); dv=d if a<225 else np.array([-1.,.25]) if i%2 else np.array([-.9,.5]) if a<240 else np.array([1.,.35]); b.blast(tt,dv*(8.5+3*g.random())+(np.array([-d[1],d[0]])*2.5 if a<225 else 0),5.6+2.6*g.random(),(1 if i%2 else -1)*(210+130*g.random()),i+20); S.beings.append(b); S.hits.append((tt,f+d[0]*r1,y0+d[1]*r1,1.6)); sparks(S,tt,f+d[0]*r1,y0+d[1]*r1,z+1.6,40,6.,(13.,2.4,1.))
    X.sweep(S,f,y0,z+1.75,TI-.05,60,330,r0=3.0,r1=11.5,grow=.5,dur=.10,life=.40); path=[(TI+.04+q*.30,f+math.cos(a)*(3+q*11),y0+math.sin(a)*(3+q*11),1.1) for q in np.linspace(0,1,10) for a in np.radians(np.linspace(75,325,int(12+34*q)))]; s2=S.scorch(path,.7,tree=False); S.blaze(tuple(q[s2[1]>y0+1] for q in s2),S.Tw,.30,hold=2.); S.dust(TI,f,y0,80,24,2.6,(.15,.10,.09),up=1.5,life=.9,a=.28,ring=3)
    S.lamp(lambda t:np.array([f-3,y0-3,z+2.]),lambda t:0. if t<TI-.05 else 24000*math.exp(-(t-TI+.05)*6)+1500,(1.,.12,.05),2.); lens(S,f-2,1.,z+4,700)
    for i in range(12): stand(S,'legionnaire_de_ligne' if i%3 else 'briseur_ecarlate',f+9+4*g.random(),y0-7+14*g.random(),-90+g.normal()*8)
    z1=L0(S,f,-2); S.cam=C([(0,f-4.6,-5.4,z1+1.9),(TI,f-2.8,-3.6,z1+1.45),(TI+1.2,f-.6,-3.6,z1+1.3),(4.8,f+.4,-3.0,z1+1.5)]); S.to=C([(0,f-1.6,y0,z+2.4),(TI,f-.6,y0,z+2.5),(TI+1.2,f-.4,y0,z+2.9),(4.8,f,y0,z+2.9)]); S.fov=lambda t:60-6*k01(0,TI,t); S.shake=lambda t:.12+(1.5*math.exp(-(t-TI)*2.2) if t>=TI else 0)
def p25(S):
    """His face, and the fire in it."""
    y0=10.; f=front(y0)-2; flat(S,f-10,f+8,0,20); keep=lambda x,y:math.hypot(x-f,y-y0)<5 or x<f; ruin(S,keep,10,.5,20,(0,30,-6,34)); zone(S,(-8,24,0,24,1,10),500); g=S.g; z=L0(S,f,y0); K=Being('chef_des_legions',(f,y0),C([(-2,-118),(.5,-118),(2.2,-98),(5,-96)]),1.35,seed=4); K.do(-3,'garde',0,.8,loop=True,hold=True,fade=.01); K.always=K.keep=True; S.beings.append(K)
    n=120; S.sim.add(n,t0=-2+g.random(n)*(S.T+2),life=2.4,x=f-3+5*g.random(n),y=y0-2.5+5*g.random(n),z=z+2.6+3*g.random(n),vx=-.4+g.normal(size=n)*.4,vy=g.normal(size=n)*.4,vz=.5,drag=.3,rise=.3,s0=.016,s1=.012,a=1.,kind=2,r=8.,g=2.2,b=.3)
    for i in range(8): stand(S,'legionnaire_de_ligne',f+7+3*g.random(),y0-6+12*g.random(),-90)
    S.lamp(lambda t:np.array([f-2.8,y0-2.6,z+5.2]),lambda t:420*(1+.35*wob(t,5,7)),(1.,.46,.18),.6); S.lamp(lambda t:np.array([f+4,y0+3,z+6.]),lambda t:2600*(1+.2*wob(t,2,6)),(1.,.30,.08),1.); h=4.37*1.35; S.cam=C([(0,f-4.4,y0-1.2,z+4.25),(2.8,f-3.5,y0-.8,z+4.5)]); S.to=C([(0,f,y0+.1,z+4.95),(2.8,f,y0+.1,z+4.98)]); S.fov=lambda t:34.; S.shake=lambda t:.05; S.focus=(lambda t:4.0-1.*t/2.8,1.2)
# ============================================================================ V. those who are left
def lean(s_,k): 
    def e(s,T,Q,P):
        side=M.qr(s.yq,np.broadcast_to(np.array([1.,0,0]),(len(T),3))); fwd=M.qr(s.yq,np.broadcast_to(s.sk.fwd,(len(T),3))); M.turn(s.sk,Q,P,s.sk.roles['chest'],fwd,np.full(len(T),float(s_))); M.turn(s.sk,Q,P,s.sk.roles['chest'],side,np.full(len(T),float(k))); M.turn(s.sk,Q,P,s.sk.roles['head'],side,np.full(len(T),float(k))*.9); return Q,P
    return e
def p26(S):
    """The horn of the retreat. Nobody is left behind who can still walk."""
    f=front(6); keep=lambda x,y:x<f-9; ruin(S,keep,11,.42,18,(-8,24,-16,60)); zone(S,(-36,10,-10,40,0,10),600); clear(S,-40,-12,-14,14); clear(S,-44,0,-9,3.,0); g=S.g; v=2.7; X0=f-10; 
    for i in range(26): x=X0+3+13*g.random()-(i%3); y=3+20*g.random(); vv=v*(.95+.35*g.random()); n=['lancier_jade','archer_jade','rempart_jade','eclaireuse_jade','prismiste_jade','archer_jade'][i%6]; b=Being(n,lambda T,x=x,y=y,vv=vv:np.stack([x-vv*(np.asarray(T)+.7),np.full(len(T),y)],1),-90+g.normal()*7,seed=i); add(S,b)
    for k,(x,y) in enumerate(((X0+4.6,1.4),(X0+8.4,4.6),(X0+12.,2.2))):    # one carries the other
        for q,(n,dy,l,kk) in enumerate((('lancier_jade',0.,-7,12),('rempart_jade' if k%2 else 'archer_jade',.98,10,18))): b=Being(n,lambda T,x=x,y=y,dy=dy,q=q:np.stack([x-1.95*(np.asarray(T)+.7)+(.06*np.sin(np.asarray(T)*6.5) if q else 0),np.full(len(T),y+dy)],1),-90,seed=k*2,guard=None); b.phase=.3*k; b.edits.append(lean(l,kk)); S.beings.append(b)
    S.beings.append(Being('cavalier_jade',lambda T:np.stack([X0+13-3.*(np.asarray(T)+.7),np.full(len(T),9.)],1),-90,seed=5)); s_=Being('soigneuse',lambda T:np.stack([X0+6.4-2.0*(np.asarray(T)+.7),np.full(len(T),3.0)],1),-90,seed=5); S.beings.append(s_)
    for q in range(120): t=-.5+q*.04; S.sim.add(2,t0=t,life=1.3,x=X0+6.0-2.0*(t+.7)+g.normal(size=2)*.3,y=2.4+g.normal(size=2)*.4,z=L0(S,X0,3)+1.6+g.normal(size=2)*.3,vx=-1.6,vy=-.3,vz=.4,drag=.6,rise=.3,s0=.05,s1=.02,a=1.,kind=2,r=.6,g=5.,b=3.2)
    drake(S,[(-1,f+30,70,46),(1,f+8,46,38),(2.8,f-14,40,36),(4.6,f-34,60,42)],1.2); z=L0(S,X0-2,0); X=lambda t:X0-2.0*(t+.0); S.cam=lambda t:np.array([X(t)-2.4+.3*t,-6.4,z+1.7]); S.to=lambda t:np.array([X(t)+3.0+.4*t,4.4,z+1.75]); S.fov=lambda t:56.; S.shake=lambda t:.20
def p27(S):
    """The last shields."""
    y0=8.; f=front(y0)-11; keep=lambda x,y:x<f+6; ruin(S,keep,12,.5,22,(-6,26,-14,40)); zone(S,(-24,14,-8,30,0,9),600); flat(S,f-14,f+12,-4,20); clear(S,-44,-14,-16,30); clear(S,-44,10,-3,5.,0); g=S.g; z=L0(S,f,y0); w=.62; st=lambda T:np.where(np.asarray(T)<1.5,0,1)
    for i in range(7): y=y0-4.2+i*1.32; b=Being('rempart_jade',lambda T,y=y,i=i:np.stack([f-.12*(i-3)**2*.25-1.7*M.sm(1.5+.05*i,3.6,T),np.full(len(T),y)],1),90+(i-3)*-3.,seed=i); b.do(-2,'parade',.10,.55,.9,fade=.05,out=.3); [b.do(q+.03*i,'parade',.0,1.,.62,fade=.1,out=.25) for q in (.35,1.0,2.1)]; S.beings.append(b)
    E=Being('gardien_espadon',lambda T:np.stack([f-1.7-1.7*M.sm(1.5,3.6,T),np.full(len(T),y0-1.0)],1),90,1.08,seed=1); H=Being('gardien_gantelets',lambda T:np.stack([f-1.9-1.7*M.sm(1.5,3.6,T),np.full(len(T),y0+1.6)],1),90,1.08,seed=2); S.beings+=[E,H]
    for i in range(24): x=f+13+7*g.random(); y=y0-8+16*g.random(); n='briseur_ecarlate' if i%4==1 else 'legionnaire_de_ligne'; xe=f+1.75+.5*g.random() if i<7 else f+3.6+4*g.random(); y=y0-4.1+i*1.3 if i<7 else y; b=Being(n,travel((x if i>6 else f+7,y),(xe,y),-1.6+(.25*(i%3) if i<7 else g.random()),3.2,.5),-90,seed=i+40); S.beings.append(b)
    for i,b in enumerate([q for q in S.beings if q.name in('briseur_ecarlate','legionnaire_de_ligne')][:7]):
        for t in (.62+.09*(i%4),1.55+.07*i): q=ATT[b.name][0]; b.do(t-q[2],q[0],q[1]-q[2],1.,q[2]+q[3]); S.hits.append((t,f+.7,y0-4.1+i*1.3,1.4))
    n=60
    for t in np.arange(-.2,S.T,.12): S.sim.add(4,t0=t,life=1.,x=f+.5,y=y0-4.5+9*g.random(4),z=z+.4+1.8*g.random(4),vx=-.6,vy=0,vz=.7,drag=.8,rise=.4,s0=.04,s1=.02,a=1.,kind=2,r=.7,g=5.,b=3.4)
    lens(S,f-5,2,z+4,700,(.8,.95,1.)); S.lamp(lambda t:np.array([f+7,y0,z+4]),lambda t:9000*(1+.2*wob(t,1,6)),(1.,.36,.10),2.); S.cam=C([(0,f-1.2,y0-9.4,z+1.7),(3.4,f-3.6,y0-8.9,z+1.7)]); S.to=C([(0,f+.7,y0,z+1.5),(3.4,f-.8,y0,z+1.5)]); S.fov=lambda t:56.; S.shake=lambda t:.18+sum(.6*math.exp(-(t-q)*6) for q in(.65,1.6) if t>=q)
def p28(S):
    """The Vale is not dead: it goes back under its trees. Behind, four shadows before the blaze."""
    y0=16.; f=front(y0); keep=lambda x,y:x<f-7 or math.hypot(x-f-2,y-y0)<4.; S.smoke=.16; ruin(S,keep,13,.55,34,(-6,34,-24,64)); zone(S,(-40,30,-14,50,0,18),1100); g=S.g; z=L0(S,f,y0); cx=f-31; clear(S,cx-26,f-9,y0-17,y0+16); flat(S,f-16,f+14,y0-12,y0+12)
    K=Being('korvath',(f-1,y0-5.2),-96,1.4,seed=2); K.hide='eclat|onde|aur|traine'; Y=Being('ysmera',lambda T:np.stack([np.full(len(T),f+1.),np.full(len(T),y0+6.2),z+2.2+.3*np.sin(np.asarray(T)*1.4)],1),-88,1.35,seed=1); Y.do(-3,'vol',0,.9,loop=True,hold=True,free=True,fade=.01); C_=Being('chef_des_legions',C([(-2,f+3.,y0),(0,f+1.,y0),(2.6,f-2.4,y0),(9,f-2.6,y0)]),-90,1.4,seed=2); S.beings+=[K,Y,C_]
    vx,vy=f+17,y0+.5; [S.L.jade(int(cx+a),int(y0+b),H) for a,b,H in ((6,24,17),(4,-23,18),(-3,27,15),(-4,-27,15))]; v=Flier('varkhun',lambda T:np.tile([vx,vy,float(S.L.z(vx-4,vy))-1+112*1.08/16],(len(T),1)).astype(float),1.08,glide=lambda t:1.,heave=0.); v.do(-3,'idle',0,1.,loop=True,hold=True,fade=.01); v.do(2.5,'roar',.05,.85,fade=.6,out=.7); v.ori=lambda t:(180,0,0,1.); v.ground=lambda t:1.; v.always=True; S.beings.append(v)
    for k in range(4): drake(S,[(t,f+22+math.cos(k*1.6+t*.42)*(26+4*k),y0+6+math.sin(k*1.6+t*.42)*(30+3*k),z+28+5*k+3*math.sin(t+k)) for t in np.linspace(-1.5,9,12)],1.25)
    for r in range(3):
        for i in range(15): y=y0-20+i*2.8+g.normal()*.3; x=front(y)+5.5+r*2.4; 
        for i in range(15):
            y=y0-20+i*2.8+g.normal()*.3; x=f+6+r*2.4+g.normal()*.3
            if abs(y-y0)>1.8: stand(S,'briseur_ecarlate' if (i+r)%4==1 else 'legionnaire_de_ligne',x,y,-90+g.normal()*5)
    for i in range(30):
        x=cx+5+17*g.random(); y=y0-8+15*g.random(); vv=1.9+1.1*g.random(); n=['lancier_jade','archer_jade','rempart_jade','eclaireuse_jade','prismiste_jade','soigneuse'][i%6]; tx=-(0.18 if y>y0 else -.18); b=Being(n,lambda T,x=x,y=y,vv=vv,tx=tx:np.stack([x-vv*(np.asarray(T)+.7),y+(y-y0)*.03*(np.asarray(T)+.7)],1),-90+g.normal()*6,seed=i); b.always=True; add(S,b)
        if i%5==0: b.edits.append(lean(10,16))
    last=Being('gardien_espadon',C([(-2,cx+11,y0+2.6),(0,cx+9.6,y0+2.4),(1.6,cx+8.4,y0+2.3),(3.4,cx+8.2,y0+2.3),(4.4,cx+7.2,y0+2.4),(8,cx-2.5,y0+3.6)]),C([(-2,-90),(1.2,-90),(2.0,70),(3.3,70),(4.2,-90),(9,-90)]),1.08,seed=1); last.always=True; S.beings.append(last)
    S.lamp(lambda t:np.array([f+7,y0-13,z+4]),lambda t:26000*(1+.12*wob(t,3,5)),(1.,.33,.08),4.); S.lamp(lambda t:np.array([f+8,y0+14,z+4]),lambda t:26000*(1+.12*wob(t,4,5)),(1.,.30,.07),4.); zc=max(L0(S,cx,y0),L0(S,cx+4,y0)); S.dark=lambda t:.8; S.cam=C([(0,cx+1.4,y0-.5,zc+4.3),(3.0,cx+.2,y0-.6,zc+4.5),(7.4,cx-6.5,y0-1.,zc+9.5)]); S.to=C([(0,f,y0+.4,z+2.6),(3.0,f,y0+.4,z+4.6),(7.4,f,y0+.6,z+6.6)]); S.fov=lambda t:52-5*k01(.5,4,t); S.shake=lambda t:.07+.35*k01(3.1,3.5,t)*(1-k01(5.,5.8,t))
import ouverture as O, tenue as H, ailes as W, bras as R
PLANS={1:(6.2,p01),2:(3.6,O.p02),3:(3.6,O.p03),4:(3.4,O.p04),5:(3.8,O.p05),6:(2.6,O.p06),7:(3.2,O.p07),8:(3.2,O.p08),9:(3.2,O.p09),10:(2.4,O.p10),11:(2.4,O.p11),12:(3.6,O.p12),13:(4.0,H.p13),14:(3.6,H.p14),15:(4.0,H.p15),16:(3.6,H.p16),17:(5.2,H.p17),18:(3.6,H.p18),19:(4.2,W.p19),20:(3.8,W.p20),21:(3.2,W.p21),22:(3.6,W.p22),23:(4.2,W.p23),24:(3.6,W.p24),25:(7.5,W.p25),26:(3.4,W.p26),27:(2.8,W.p27),28:(2.8,R.p28),29:(3.8,R.p29),30:(4.3,R.p30),31:(3.6,R.p31),32:(4.4,R.p32),33:(4.4,R.p33),34:(3.8,R.p34),35:(3.8,R.p35),36:(3.4,R.p36),37:(4.8,R.p37),38:(8.2,R.p38),39:(4.9,R.p39),40:(2.8,R.p40),41:(4.4,R.p41),42:(3.6,R.p42),43:(3.8,R.p43),44:(3.4,R.p44),45:(7.4,R.p45)}
import essais as ES, combats as K, ciel as KC, geants as KG
PLANS.update({n:(PLANS[n][0],getattr(KG,"p%02d"%n)) for n in list(PLANS) if hasattr(KG,"p%02d"%n)})
PLANS.update({n:(PLANS[n][0],getattr(KC,"p%02d"%n)) for n in list(PLANS) if hasattr(KC,"p%02d"%n)})
PLANS.update({n:(PLANS[n][0],getattr(K,'p%02d'%n)) for n in list(PLANS) if hasattr(K,'p%02d'%n)})
import ciel2 as K2
PLANS.update({n:(PLANS[n][0],getattr(K2,'p%02d'%n)) for n in (22,25,38)})
PLANS.update({91:(8.0,ES.p91),92:(7.0,ES.p92)})
import essais2 as E2
PLANS.update({93:(3.0,E2.p93),94:(2.4,E2.p94)})
