"""The two hosts: who stands where. x: distance behind the border; every unit has its own arms, its own colours, its own order."""
import math,numpy as np
import anim as M, vivants as V, foule as F
from plateau import front
def level(S,x,y,r=1):
    L=S.L; i,j=int(math.floor(x))-L.x0,int(math.floor(y))-L.y0; h=L.h[max(0,i-r):i+r+1,max(0,j-r):j+r+1]; return h.size and h.max()==h.min()
def clear_of(S,x,y,r):
    """No hero comes by there."""
    import plans
    for o in S.beings:
        if hasattr(o,'c'): continue
        t=plans.track(S,o); k=plans.TG<=S.Tw+.2
        if (np.hypot(t[k,0]-x,t[k,1]-y)<r+.55*max(1,o.scale)).any(): return False
    return all(math.hypot(x-a,y-b)>r+q for a,b,q in S.occ)
HEAVY={'golem_de_selenite':1.6,'titan_de_korvath':1.7,'tusker':2.2,'cavalier_jade':1.5,'cavalier':1.5,'cavalier_ivoire':1.5,'cavalier_de_bronze':1.6,'molosse_de_garde_de_korvath':1.6}
def unit(S,name,side,d0,y0,y1,ranks=1,gy=1.25,gx=1.4,seed=0,act=None,skip=None,burnt=None,scale=1.,jit=.05,line=None,wedge=0.,phases=4,stag=.5,occ=True,yaw=0.):
    """A block of one kind. side 0: Vale (looks +x), 1: Legion. act: None (on guard) | ('run',v,t_start) | ('clip',name,t0,start,speed,spread) | ('loop',clip)."""
    g=np.random.default_rng([seed,side,len(name),ranks]); k=1 if side==0 else -1; names=[name] if isinstance(name,str) else name; out=[]; line=line or front
    for r in range(ranks):
        ys=np.arange(y0+(r%2)*gy*stag,y1,gy); mid=(y0+y1)/2
        for i,y in enumerate(ys):
            n=names[int(g.integers(len(names)))]; x=line(y)-k*(d0+r*gx+wedge*abs(y-mid))+g.normal()*jit; yy=y+g.normal()*jit; rad=HEAVY.get(n,.45)*scale
            if skip and skip(x,yy): continue
            if occ and not clear_of(S,x,yy,rad): continue
            yw=(90 if side==0 else -90)+yaw+g.normal()*2.; off=int(g.integers(phases))/phases
            if act is None: l=F.rest(n,scale=scale); q=S.crowd.add(l,x,yy,yw,off*l.len,burnt=burnt,name=n)
            elif act[0]=='loop': l=F.rest(n,act[1],scale); q=S.crowd.add(l,x,yy,yw,off*l.len,burnt=burnt,name=n)
            elif act[0]=='run':
                v=act[1]; l=F.run(n,v,scale); p=(lambda T,x=x,yy=yy,v=l.v,a=math.radians(yw):np.stack([x+math.sin(a)*v*np.asarray(T),yy-math.cos(a)*v*np.asarray(T)],1)); q=S.crowd.add(l,x,yy,yw,off*l.len,path=p,burnt=burnt,name=n)
            else:
                _,c,t0,st,sp,spread=act; l=F.once(n,c,st,sp,scale); q=S.crowd.add(l,x,yy,yw,.6,t0=t0+round(g.random()*spread*8)/8.,burnt=burnt,name=n)
            q['n']=n; q['u']=(r,i); out.append(q)
            if occ and (act is None or act[0]!='run'): S.occ.append((x,yy,rad))
    return out
PAIRS=[('rempart_jade','legionnaire_de_ligne'),('lancier_jade','legionnaire_de_ligne'),('lancier_jade','briseur_ecarlate'),('rempart_jade','briseur_ecarlate'),('eclaireuse_jade','legionnaire_de_ligne'),('lancier_ivoire','legionnaire_de_ligne'),('rempart_ivoire','legionnaire_de_ligne'),('lancier','legionnaire_de_ligne'),('rempart','legionnaire_de_ligne'),('lancier','briseur_ecarlate'),('gardien_espadon','briseur_ecarlate'),('gardien_gantelets','legionnaire_de_ligne')]
def pair(S,a,b,x,y,ang,v=0,dies=None,at=3.,off=0.,burnt=None,scale=(1.,1.),occ=True):
    """A duel taken from the rehearsed ones (v: which take)."""
    A,B,H=F.duel(a,b,40+v,dies,at,scale=scale); p=S.crowd.add(A,x,y,ang,off,burnt=burnt,name=a),S.crowd.add(B,x,y,ang,off,burnt=burnt,name=b); c,s=math.cos(math.radians(ang)),math.sin(math.radians(ang)); tb=burnt(x,y) if burnt else 1e9
    for u,hx,hy,hz in H:
        t=u-off
        if t<tb: S.hits.append((t,x+hx*c-hy*s,y+hx*s+hy*c,hz))
    if occ: S.occ.append((x,y,1.25))
    return p
def clash(S,y0,y1,seed=0,rows=(0.,),gap=2.1,burnt=None,skip=None,kills=.3,colour=None,line=None,ang=16,heroes=.05,at=(1.,4.5)):
    """The line where they meet: pairs shoulder to shoulder, at arm's length of their own ranks."""
    g=np.random.default_rng([seed,5]); line=line or front; n=0
    for r,dx in enumerate(rows):
        y=y0+(r%2)*gap*.5
        while y<y1:
            x=line(y)+dx+g.normal()*.18; yy=y+g.normal()*.12; y+=gap
            if (skip and skip(x,yy)) or not level(S,x,yy) or not clear_of(S,x,yy,1.15): continue
            q=g.random(); c=colour(y) if colour else ('jade','ivoire','turquoise')[int(g.integers(3))]
            if q<heroes: a,b=PAIRS[10+int(g.integers(2))]
            else: a=['rempart_jade','lancier_jade','rempart_jade','lancier_jade','eclaireuse_jade'][int(g.integers(5))]; a=V.colour(a,c); b='legionnaire_de_ligne' if g.random()<.66 else 'briseur_ecarlate'
            d=None if g.random()>kills else ('b' if g.random()<.6 else 'a'); pair(S,a,b,x,yy,g.normal()*ang,int(g.integers(2)),d,3.4,off=int(g.integers(5))*.55,burnt=burnt); n+=1
    return n
COL=('jade','ivoire','turquoise')
def host(S,side,y0,y1,d0=0.,seed=0,w=17.,alley=5.,back=True,act=None,burnt=None,skip=None,heavy=True,deep=1.,ranks=(2,3),shoot=None,cast=None,line=None,straight=True):
    """Columns of a host, each with its shields, its spears, its archers, its mages; the heavy ones stand in the alleys."""
    g=np.random.default_rng([seed,side,9]); y=y0; k=0; U=dict(shield=[],spear=[],bow=[],mage=[],heal=[],heavy=[],needle=[]); kw=dict(burnt=burnt,skip=skip,line=line)
    while y<y1:
        c=COL[(k+seed)%3]; e=min(y+w,y1); s=seed*100+k; md=(line or front)((y+e)/2); kw['line']=(lambda y_,md=md:md) if straight else line
        if side==0:
            U['shield']+=unit(S,V.colour('rempart_jade',c),0,d0,y,e,ranks[0],1.22,1.5,s,act,**kw); d=d0+ranks[0]*1.5+.3
            U['spear']+=unit(S,V.colour('lancier_jade',c),0,d,y,e,ranks[1],1.35,1.5,s+1,act,**kw); d+=ranks[1]*1.5+1.8
            if back:
                U['bow']+=unit(S,V.colour('archer_jade',c),0,d,y,e,3,1.55,1.7,s+2,shoot,**kw); d+=3*1.7+1.8
                U['mage']+=unit(S,V.colour('prismiste_jade',c),0,d,y+1,e,1,2.4,2.,s+3,cast,**kw); U['heal']+=unit(S,V.colour('soigneuse',c),0,d+2.2,y+2.2,e,1,5.,2.,s+4,None,**kw)
            if heavy: U['heavy']+=unit(S,'golem_de_selenite',0,d0+2.,e+alley/2-.1,e+alley/2,1,9.,1.,s+5,act,scale=1.25,**kw); U['heavy']+=unit(S,'golem_de_selenite',0,d0+9.,e+alley/2-.1,e+alley/2,1,9.,1.,s+6,act,scale=1.25,**kw)
        else:
            U['shield']+=unit(S,'legionnaire_de_ligne',1,d0,y,e,ranks[0]+1,1.22,1.45,s,act,**kw); d=d0+(ranks[0]+1)*1.45+.5
            U['spear']+=unit(S,'briseur_ecarlate',1,d,y,e,ranks[1]-1,1.7,1.8,s+1,act,**kw); d+=(ranks[1]-1)*1.8+1.8
            if back:
                U['mage']+=unit(S,'graveur_des_sceaux',1,d,y+1.5,e,1,3.6,2.,s+3,cast,scale=1.05,**kw); d+=2.7
                U['needle']+=unit(S,'aiguilleur_de_sang',1,d,y,e,2,1.9,1.8,s+2,shoot,**kw); d+=2*1.8+2.
            if heavy: U['heavy']+=unit(S,'tusker' if k%2==0 else 'molosse_de_garde_de_korvath',1,d0+2.4,e+alley/2-.1,e+alley/2,1,9.,1.,s+5,act,**kw); U['heavy']+=unit(S,'titan_de_korvath',1,d0+10.,e+alley/2-.1,e+alley/2,1,9.,1.,s+6,act,scale=1.25,**kw)
        y=e+alley; k+=1
    return U
def seals(S,U,t0,t1,r=1.25,every=1):
    """Under each graveur a seal on the ground."""
    import magie as X
    for i,q in enumerate(U[::every]): X.seal(S,(q['x'],q['y'],float(S.L.z(q['x'],q['y']))+.06),r,t0+.07*(i%6),t1,spin=.5 if i%2 else -.5)
def standards(S,U,side,y0,y1,d,w=17.,alley=5.,seed=0,h=5.6,path=None,line=None):
    """One for each column, beside its second rank."""
    import etendard as E
    y=y0;k=0; K=('ilun','jardin') if side==0 else ('chef','korvath','chef','ysmera')
    while y<y1:
        e=min(y+w,y1); m=(y+e)/2; f=(line or front)(m); s=-1 if side==0 else 1
        for q in (y+.8,e-.8): E.plant(S,K[(k+seed)%len(K)],f+s*(d+1.3),q+.6,90 if side==0 else -90,h,1.55,seed=k*3+q,path=path and path(f+s*(d+1.3),q+.6))
        y=e+alley;k+=1

def mob(S,names,n,box,way,v,seed=0,burnt=None,spread=8.,gap=1.15,vj=.12,side='v'):
    """Runners, each on its own way, none through another. box: x0,x1,y0,y1; way: (dx,dy)."""
    g=np.random.default_rng([seed,77]); P=[];out=[]; names=[names] if isinstance(names,str) else names; k=0
    while len(P)<n and k<n*14:
        k+=1; x,y=box[0]+(box[1]-box[0])*g.random(),box[2]+(box[3]-box[2])*g.random(); a=math.atan2(way[1],way[0])
        lat=-x*math.sin(a)+y*math.cos(a); al=x*math.cos(a)+y*math.sin(a)
        if any((abs(lat-p)<gap*.62 and abs(al-q)<3.2) or (abs(lat-p)<gap and abs(al-q)<1.6) for p,q in P): continue
        P.append((lat,al)); nm=names[int(g.integers(len(names)))]; vv=v*(1+vj*round(2*g.random()-1)); l=F.run(nm,vv); aa=a+math.radians(g.normal()*spread*.35); q=S.crowd.add(l,x,y,math.degrees(aa)+90,int(g.integers(6))/6*l.len,path=lambda T,x=x,y=y,c=math.cos(aa),s=math.sin(aa),v=l.v:np.stack([x+c*v*np.asarray(T),y+s*v*np.asarray(T)],1),burnt=burnt,name=nm); q['n']=nm; out.append(q)
    return out
def dead(S,box,n,seed=0,side=None,keep=None):
    g=np.random.default_rng([seed,31])
    for i in range(n):
        w=side if side is not None else int(g.random()<.4); nm=[['lancier_jade','rempart_ivoire','archer','eclaireuse_jade','lancier_ivoire'],['legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne','legionnaire_de_ligne']][w]; nm=nm[int(g.integers(len(nm)))]; x,y=box[0]+(box[1]-box[0])*g.random(),box[2]+(box[3]-box[2])*g.random()
        if (keep and keep(x,y)) or not level(S,x,y) or not clear_of(S,x,y,.9): continue
        l=F.fly(nm,int(g.integers(4)),int(g.integers(3))); q=S.crowd.add(l,x,y,360*g.random(),l.len); S.occ.append((x,y,.6))
def shields_up(S,U,t0,t1,spread=.3):
    """The Legion's shields go up together."""
    g=np.random.default_rng(4)
    for q in U:
        if q['n']!='legionnaire_de_ligne': continue
        k=V.skel('legionnaire_de_ligne'); l=held('legionnaire_de_ligne','blocage',.34,t1-t0); S.crowd.then(q,t0+round(g.random()*spread*12)/12.,l,0.)
def held(name,clip,at,L):
    """Goes to the pose `at` of the clip, holds it L seconds, comes back."""
    kk=('h',name,clip,at,round(L,1))
    if kk not in F.LOOPS:
        b=F.Being(name,(0.,0.),0.,1.,seed=1); b.phase=0.; b.do(.0,clip,0.,1.,at,fade=.2,out=.2); b.do(at-.05,clip,at,.02,L,fade=.15,out=.4); F.LOOPS[kk]=F.solved(b,np.arange(-6,int((L+at+.8)*60)+1)/60.,6)
    return F.LOOPS[kk]
def block(S,names,x0,y0,nx,ny,gx,gy,yaw,act=None,seed=0,burnt=None,skip=None,jit=.06,scale=1.,turnto=None):
    """Any formation, facing yaw (or turned to a point)."""
    g=np.random.default_rng([seed,nx,ny]); names=[names] if isinstance(names,str) else names; out=[]
    for i in range(nx):
        for j in range(ny):
            x,y=x0+(i+.5*(j%2))*gx+g.normal()*jit,y0+j*gy+g.normal()*jit; n=names[int(g.integers(len(names)))]
            if (skip and skip(x,y)) or not clear_of(S,x,y,HEAVY.get(n,.45)*scale): continue
            yw=yaw if turnto is None else math.degrees(math.atan2(turnto[0]-x,-(turnto[1]-y))); yw+=g.normal()*3; o=int(g.integers(4))/4
            if act is None: l=F.rest(n,scale=scale); q=S.crowd.add(l,x,y,yw,o*l.len,burnt=burnt,name=n)
            elif act[0]=='loop': l=F.rest(n,act[1],scale); q=S.crowd.add(l,x,y,yw,o*l.len,burnt=burnt,name=n)
            elif act[0]=='held': _,c,at,t0,L=act; l=held(n,c,at,L); q=S.crowd.add(l,x,y,yw,0.,t0=t0+int(g.integers(5))*.05,burnt=burnt,name=n)
            q['n']=n; out.append(q); S.occ.append((x,y,HEAVY.get(n,.45)*scale))
    return out
