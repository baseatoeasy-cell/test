"""One order of battle for the whole film. Every unit has its place, its trade, and keeps both from shot to shot.
The Vale: shields, spears, archers, mages and healers; golems in the alleys; the crossbow riders on the wings, never in the front.
The Legion: line, breakers, needlers, engravers; beasts and titans in the alleys; lances of bronze behind."""
import os,math,numpy as np
import guerre as G, soldats as T, vivants as V, etendard as E, anim as M
from plateau import front
W_=os.path.dirname(os.path.abspath(__file__))+'/'
COL=('jade','ivoire','turquoise')
VAL=(('shield','rempart_jade',0.,2,1.25,1.5),('spear','lancier_jade',3.3,3,1.35,1.5),('bow','archer_jade',9.6,3,1.55,1.7),('mage','prismiste_jade',16.2,1,2.4,2.),('heal','soigneuse',18.2,1,5.,2.))
LEG=(('line','legionnaire_de_ligne',0.,3,1.25,1.45),('break','briseur_ecarlate',4.9,2,1.7,1.8),('seal','graveur_des_sceaux',9.8,1,3.6,2.),('needle','aiguilleur_de_sang',12.6,2,1.9,1.8))
FIGHT={'shield':'fight','spear':'fight','bow':'shoot','mage':'shoot','heal':'shoot','golem':'fight','line':'fight','break':'fight','needle':'shoot','seal':'shoot','beast':'fight','titan':'fight'}
def say(d,k):
    o=d.get(k,d.get('*')); o=FIGHT[k] if o is None else o; return [(-99,o)] if isinstance(o,str) else o
def army(w,side,y0,y1,d0=0.,orders=None,line=None,width=15.,alley=4.,skip=None,only=None,without=(),heavy=True,seed=0,way=None,jit=.05,shift=0.,cut=None):
    """line(y): x of the border. d0: from there to the first rank. orders: {kind: 'word' or [(t,word,speed)]}."""
    g=np.random.default_rng([seed,side,17]); s=1 if side==0 else -1; line=line or front; od=orders or {}; U={}; y=y0; k=0
    while y<y1:
        c=COL[(k+seed)%3]; e=min(y+width,y1); lx=line((y+e)/2)
        for kind,n,d,nr,gy,gx in (VAL if side==0 else LEG):
            if (only and kind not in only) or kind in without: continue
            nn=(V.colour(n,c) if side==0 else n); P=[]
            for r in range(nr):
                for yy in np.arange(y+(r%2)*gy*.5+(.4 if nr==1 else 0),e,gy):
                    x=lx-s*(d0+d+r*gx)+g.normal()*jit; y_=yy+g.normal()*jit
                    if not(skip and skip(x,y_)) and not(cut and cut(kind,x,y_)): P.append((x,y_))
            if P: U.setdefault(kind,[]).append(w.unit(nn,side,P,90*s,say(od,kind),way))
        if heavy:
            for kind,names,d in ((('golem',('golem_de_selenite',),2.2),('golem',('golem_de_selenite',),11.)) if side==0 else (('beast',('tusker','molosse_de_garde_de_korvath'),2.6),('titan',('titan_de_korvath',),11.))):
                if (only and kind not in only) or kind in without: continue
                x,y_=lx-s*(d0+d),e+alley/2
                if not(skip and skip(x,y_)): U.setdefault(kind,[]).append(w.unit(names[(k+seed)%len(names)],side,[(x,y_)],90*s,say(od,kind),way))
        y=e+alley; k+=1
    return U
def mess(w,box,line=None,step=2.15,soft=11.,seed=0,skip=None,val=('rempart_jade','lancier_jade','rempart_ivoire','lancier_ivoire','rempart','lancier','eclaireuse_jade'),leg=('legionnaire_de_ligne','legionnaire_de_ligne','briseur_ecarlate'),order=None,bias=0.,heavy=0.):
    """The battle once it is joined: everybody is in it. box: x from the line, y in the world."""
    g=np.random.default_rng([seed,23]); line=line or front; x0,x1,y0,y1=box; P=np.zeros((0,2)); n=int((x1-x0)*(y1-y0)/step**2*1.6); out=([],[])
    for _ in range(n*3):
        x,y=x0+(x1-x0)*g.random(),y0+(y1-y0)*g.random(); X=line(y)+x
        if len(P) and (np.hypot(P[:,0]-X,P[:,1]-y)<step*.86).any(): continue
        if skip and skip(X,y): continue
        P=np.concatenate([P,[[X,y]]]); out[int(g.random()<1/(1+math.exp(-(x-bias)/soft)))].append((X,y))
    w.unit(list(val),0,out[0],90,order or [(-99,'fight')]); w.unit(list(leg),1,out[1],-90,order or [(-99,'fight')]); return out
def shots(w,y0,y1,d=13.,line=None,seed=0,skip=None,sides=(0,1),mages=True,rows=3,step=1.6):
    """Behind the mess: those who shoot over it."""
    line=line or front; g=np.random.default_rng([seed,29])
    for s in sides:
        k=1 if s==0 else -1
        for r in range(rows): 
            n=('archer_jade','archer_ivoire','archer')[r%3] if s==0 else 'aiguilleur_de_sang'; P=[(line(y)-k*(d+r*1.8)+g.normal()*.1,y+g.normal()*.1) for y in np.arange(y0+(r%2)*step*.5,y1,step)]; w.unit(n,s,[p for p in P if not(skip and skip(*p))],90*k,[(-99,'shoot')])
        if mages: P=[(line(y)-k*(d+rows*1.8+1.)+g.normal()*.1,y) for y in np.arange(y0+1,y1,2.4 if s==0 else 3.4)]; w.unit(['prismiste_jade','prismiste_ivoire','prismiste','soigneuse'] if s==0 else 'graveur_des_sceaux',s,[p for p in P if not(skip and skip(*p))],90*k,[(-99,'shoot')])
def go(S,build,pre=8.,seed=0,post=.7,near=None,mid=None,arrows=True,scale=None,flags=0,dusty=.6,absent=(),**k):
    """Plays the war of this shot (or takes the one already played), and puts it on the stage."""
    w=G.War(S.n*10+seed); build(w); p=W_+'sim/%02d.npz'%S.n
    if os.environ.get('SIM')=='1' or not os.path.exists(p): w.play(-pre,S.Tw+post); w.save(p); print('guerre',S.n,w.stats(),flush=True)
    b=w.B; w.load(p); w.B=b; tr=T.Troops(S,w,scale,near or T.NEAR,mid or T.MID); tr.absent=set(absent)
    if arrows: T.traits(S,tr,**k)
    if flags: bearers(S,tr,flags)
    if dusty: dust(S,tr,dusty)
    return tr
def bearers(S,tr,n=5,h=5.6,sides=(0,1)):
    """Standards walk with someone who is still alive at the end."""
    w=tr.w; cam=np.array([S.cam(q*S.T/6)[:2] for q in range(7)])
    for s in sides:
        c=[i for i in range(tr.N) if w.side[i]==s and w.dead[i]>S.Tw and G.fam(w.names[i]) in('lancier','rempart','briseur_ecarlate','legionnaire_de_ligne','archer')]; got=[]
        if not c: continue
        p=np.array([tr.at(i,[S.Tw*.5])[0] for i in c]); dm=np.array([np.hypot(cam[:,0]-a[0],cam[:,1]-a[1]).min() for a in p]); mv=np.array([np.linalg.norm(np.diff(tr.at(i,np.linspace(0,S.Tw,9)),axis=0),axis=1).sum() for i in c]); score=mv+20*(dm<13)
        for j in np.argsort(score):
            if len(got)>=n or score[j]>=20: break
            if all(np.hypot(*(p[j]-p[q]))>9 for q in got): got.append(j)
        K=('ilun','jardin') if s==0 else ('chef','korvath','ysmera')
        for a,j in enumerate(got): i=c[j]; k=1 if s==0 else -1; E.plant(S,K[a%len(K)],0,0,90*k,h,1.55,path=lambda T_,i=i,k=k:tr.at(i,T_)-np.array([k*.42,-.35]),seed=a*3+s,wind=1.2)
def dust(S,tr,k=1.,col=((.21,.20,.17),(.25,.15,.11))):
    """What running feet raise."""
    g=np.random.default_rng([S.n,3]); ts=np.arange(-.8,S.Tw,.10); c=np.array(S.cam(S.T*.5))[:2]; A=[]
    for a,b in zip(ts[:-1],ts[1:]):
        for i in range(tr.N):
            pass
    X=np.stack([[np.interp(ts,tr.T,tr.P[:,i,q]) for q in (0,1)] for i in range(tr.N)],0); v=np.linalg.norm(np.diff(X,axis=2),axis=1)/.10; heavy=np.array([2.2 if G.fam(n) in G.HEAVY or G.fam(n)=='cavalier' else 1. for n in tr.w.names]); d=np.hypot(X[:,0,:-1]-c[0],X[:,1,:-1]-c[1]); al=tr.w.dead[:,None]>ts[None,:-1]; pr=np.clip((v-1.6)/3.,0,1)*k*heavy[:,None]*(d<70)*al*.55; I,J=np.nonzero(g.random(pr.shape)<pr); 
    if len(I)>5200: q=g.choice(len(I),5200,replace=False); I,J=I[q],J[q]
    if not len(I): return
    n=len(I); x,y=X[I,0,J],X[I,1,J]; co=np.array([col[int(q)] for q in tr.w.side[I]]); S.sim.add(n,t0=ts[J]+.1*g.random(n),life=.7+.6*g.random(n),x=x+g.normal(size=n)*.3,y=y+g.normal(size=n)*.3,z=S.ground(x,y)+.15,vx=g.normal(size=n)*.6,vy=g.normal(size=n)*.6,vz=.5+.6*g.random(n),drag=1.6,rise=.3,s0=.3*heavy[I]**.5,s1=(1.1+.8*g.random(n))*heavy[I]**.5,a=.17,kind=1,r=co[:,0],g=co[:,1],b=co[:,2])
def eye(S,w,r=1.15,n=9,low=3.4):
    """They leave room for the lens."""
    for q in range(n):
        c=np.array(S.cam(q*S.T/(n-1)))
        if c[2]-float(S.L.z(c[0],c[1]))<low: w.solid.append((float(c[0]),float(c[1]),r))

def rows(w,names,side,x0,y0,nx,ny,gx,gy,yaw,order,way=None,seed=0,skip=None,jit=.06):
    """Any formation. way: where they want to go; by default where they look."""
    g=np.random.default_rng([seed,nx,ny]); P=[(x0+(i+.5*(j%2))*gx+g.normal()*jit,y0+j*gy+g.normal()*jit) for i in range(nx) for j in range(ny)]; P=[p for p in P if not(skip and skip(*p))]; a=math.radians(yaw)
    return w.unit(names,side,P,yaw,[(-99,order)] if isinstance(order,str) else order,way or (math.sin(a),-math.cos(a))) if P else None
class quiet:
    """Runs an old staging for its heroes, its fire and its camera, without its soldiers."""
    NAMES=('melee','duel','run_in','volleys','armies','fallen','burn')
    CROWD=('unit','host','clash','block','mob','dead','standards','seals','shields_up','pair')
    def __init__(s,S,stand=False,back=True,scorch=True,burn=False): s.S=S; s.a=dict(stand=stand,back=back,scorch=scorch,burn=burn)
    def __enter__(s):
        import sys; s.old=[]; no=lambda *a,**k:s.Fake(); U=lambda *a,**k:dict(shield=[],spear=[],bow=[],mage=[],heal=[],heavy=[],needle=[])
        def put(m,n,f): s.old.append((m,n,getattr(m,n))); setattr(m,n,f)
        for m in [sys.modules[q] for q in('plans','ouverture','tenue','ailes','bras') if q in sys.modules]:
            for n in tuple(q for q in s.NAMES if q!='burn' or not s.a['burn'])+(('stand',) if not s.a['stand'] else ())+(('back',) if s.a['back'] else ()):
                if hasattr(m,n): put(m,n,no)
        import armees
        for n in s.CROWD: put(armees,n,U if n=='host' else (lambda *a,**k:[]))
        put(E,'plant',lambda *a,**k:None)
        if not s.a['scorch']: s.S.scorch=lambda *a,**k:tuple(np.zeros(0) for _ in range(4))
        return s
    def __exit__(s,*a):
        for m,n,f in reversed(s.old): setattr(m,n,f)
        s.S.__dict__.pop('scorch',None)
    class Fake(list):
        name='';edits=[];path=None;fate=None
        def __getattr__(s,k): return lambda *a,**q:s
HEROES=('korvath','ysmera','chef_des_legions','syrkha','varkhun','dragon_de_jade')
def heroes(S,extra=()):
    """Keeps only the great ones on the stage."""
    S.beings=[b for b in S.beings if b.name in HEROES or b.name in extra or hasattr(b,'ctrl')]; S.crowd.I=[]; S.occ=[]
