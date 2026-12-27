"""The animation engine of the film. Every creature becomes one linked skeleton; clips are blended, steps follow the distance walked,
feet stay where they land, wings, necks, tails and cloth trail behind with their own weight. All arrays are (frames, bones, ...)."""
import math,json,os,re,numpy as np
A=os.environ.get('MOD_ASSETS','/tmp/bat/A')+'/'
# ------------------------------------------------------------------ quaternions (w,x,y,z)
def qm(a,b):
    aw,ax,ay,az=a[...,0],a[...,1],a[...,2],a[...,3]; bw,bx,by,bz=b[...,0],b[...,1],b[...,2],b[...,3]
    return np.stack([aw*bw-ax*bx-ay*by-az*bz,aw*bx+ax*bw+ay*bz-az*by,aw*by-ax*bz+ay*bw+az*bx,aw*bz+ax*by-ay*bx+az*bw],-1)
def qc(a): return a*np.array([1.,-1,-1,-1])
def qr(q,v):
    u=q[...,1:]; w=q[...,:1]; t=2*np.cross(np.broadcast_to(u,np.broadcast_shapes(u.shape,v.shape)),v); return v+w*t+np.cross(np.broadcast_to(u,t.shape),t)
def qn(q): return q/(np.linalg.norm(q,axis=-1,keepdims=True)+1e-12)
def qaxis(ax,ang):
    ax=np.asarray(ax,float); ang=np.asarray(ang,float)[...,None]; return np.concatenate([np.cos(ang/2),np.sin(ang/2)*(ax/np.linalg.norm(ax))],-1)
def qmin(a,b):
    """Shortest turn that takes direction a on direction b."""
    a=a/(np.linalg.norm(a,axis=-1,keepdims=True)+1e-9); b=b/(np.linalg.norm(b,axis=-1,keepdims=True)+1e-9); return qn(np.concatenate([1+1e-7+(a*b).sum(-1,keepdims=True),np.cross(a,b)],-1))
def nl(a,b,w):
    b=np.where((a*b).sum(-1,keepdims=True)<0,-b,b); return qn(a*(1-w)+b*w)
def slerp(a,b,w):
    d=(a*b).sum(-1,keepdims=True); th=np.arccos(np.clip(d,-.9999,1)); sn=np.sin(th); f=sn>1e-4; return qn(np.where(f,(np.sin((1-w)*th)*a+np.sin(w*th)*b)/np.where(f,sn,1),a*(1-w)+b*w))
def qpow(q,w): q=np.where(q[...,:1]<0,-q,q); return nl(np.broadcast_to(np.array([1.,0,0,0]),q.shape),q,w)
def cont(q):
    """Same sign all along, over the first axis."""
    if len(q)<2: return q
    s=np.where((q[1:]*q[:-1]).sum(-1,keepdims=True)<0,-1.,1.); s=np.concatenate([np.ones_like(s[:1]),np.cumprod(s,0)]); return q*s
def from_m(m):
    m=np.asarray(m,float); q=np.empty(m.shape[:-2]+(4,)); t=np.trace(m,axis1=-2,axis2=-1); K=np.zeros(m.shape[:-2]+(4,4))
    K[...,0,0]=t; K[...,0,1]=K[...,1,0]=m[...,2,1]-m[...,1,2]; K[...,0,2]=K[...,2,0]=m[...,0,2]-m[...,2,0]; K[...,0,3]=K[...,3,0]=m[...,1,0]-m[...,0,1]
    for i in range(3):
        for j in range(3): K[...,i+1,j+1]=m[...,i,j]+m[...,j,i]-(t if i==j else 0)
    w,v=np.linalg.eigh(K); return v[...,:,-1]
def sm(a,b,x): t=np.clip((np.asarray(x,float)-a)/(b-a),0,1); return t*t*(3-2*t)
def ss(a,b,x): t=np.clip((np.asarray(x,float)-a)/(b-a),0,1); return t*t*t*(t*(6*t-15)+10)
def gauss(x,s):
    """Smooths along the first axis; s in samples."""
    if s<.3: return x
    r=int(3*s)+1; k=np.exp(-.5*(np.arange(-r,r+1)/s)**2); k/=k.sum(); y=np.concatenate([np.repeat(x[:1],r,0),x,np.repeat(x[-1:],r,0)]); sh=y.shape; y=y.reshape(sh[0],-1); n=len(x); o=np.zeros((n,y.shape[1]))
    for i,w in enumerate(k): o+=w*y[i:i+n]
    return o.reshape((n,)+sh[1:])
class Curve:
    """Natural cubic spline: no jolt of speed or of acceleration at the keys."""
    def __init__(s,keys):
        K=np.array(keys,float); s.t=t=K[:,0]; s.y=y=K[:,1:]; n=len(t); h=np.diff(t); s.m=np.zeros_like(y)
        if n>2:
            M=np.zeros((n,n)); R=np.zeros_like(y); M[0,0]=M[-1,-1]=1
            for i in range(1,n-1): M[i,i-1]=h[i-1]; M[i,i]=2*(h[i-1]+h[i]); M[i,i+1]=h[i]; R[i]=6*((y[i+1]-y[i])/h[i]-(y[i]-y[i-1])/h[i-1])
            s.m=np.linalg.solve(M,R)
    def __call__(s,x):
        x=np.asarray(x,float); one=x.ndim==0; x=np.atleast_1d(x); t,y,m=s.t,s.y,s.m
        if len(t)==1: r=np.repeat(y,len(x),0); return r[0] if one else r
        i=np.clip(np.searchsorted(t,x,side='right')-1,0,len(t)-2); h=(t[i+1]-t[i])[:,None]; u=np.clip(x,t[0],t[-1]); a=(t[i+1]-u)[:,None]/h; b=1-a
        r=a*y[i]+b*y[i+1]+((a**3-a)*m[i]+(b**3-b)*m[i+1])*h*h/6
        v0=(y[1]-y[0])/(t[1]-t[0])-(t[1]-t[0])*(2*m[0]+m[1])/6; v1=(y[-1]-y[-2])/(t[-1]-t[-2])+(t[-1]-t[-2])*(m[-2]+2*m[-1])/6
        r=r+np.minimum(x-t[0],0)[:,None]*v0+np.maximum(x-t[-1],0)[:,None]*v1; return r[0] if one else r
# ------------------------------------------------------------------ skeleton
class Skel:
    def __init__(s,name,names,par,rq,rp,roles,chains):
        s.name=name;s.names=names;s.idx={n:i for i,n in enumerate(names)};s.par=np.array(par);s.rq=np.array(rq,float);s.rp=np.array(rp,float);s.roles=roles;s.chains=chains
        s.order=[]; done=set()
        while len(s.order)<len(names):
            for i in range(len(names)):
                if i not in done and (par[i]<0 or par[i] in done): s.order.append(i); done.add(i)
        s.lq,s.lp=s.local(s.rq[None],s.rp[None]); s.lq=s.lq[0]; s.lp=s.lp[0]; s.clips={}; s.cyc={}
        s.len=np.array([np.linalg.norm(s.lp[i]) for i in range(len(names))])
    def local(s,Q,P):
        lq=Q.copy(); lp=P.copy(); k=s.par>=0; p=s.par[k]; c=qc(Q[:,p]); lq[:,k]=qm(c,Q[:,k]); lp[:,k]=qr(c,P[:,k]-P[:,p]); return lq,lp
    def world(s,lq,lp):
        Q=lq.copy(); P=lp.copy()
        for i in s.order:
            p=s.par[i]
            if p>=0: Q[:,i]=qm(Q[:,p],lq[:,i]); P[:,i]=P[:,p]+qr(Q[:,p],lp[:,i])
        return Q,P
    def add(s,n,Q,P,SC): lq,lp=s.local(Q,P); s.clips[n]=(cont(qn(lq)),lp,SC); s.cyc.pop(n,None)
    def length(s,n): return (len(s.clips[n][0])-1)/60.
    def loop(s,n):
        """The clip as a cycle without a seam."""
        if n not in s.cyc:
            Q,P,C=s.clips[n]; q=np.abs((Q[0]*Q[-1]).sum(-1)).min(); gap=2*math.degrees(math.acos(min(1,q)))
            if gap>1.5 or np.abs(P[0]-P[-1]).max()>.02:
                f=max(4,min(int(len(Q)*.22),16)); w=sm(0,1,np.linspace(0,1,f))[:,None,None]; m=len(Q)-f; q=Q[:m].copy();p=P[:m].copy();c=C[:m].copy(); q[:f]=nl(Q[m:],Q[:f],w); p[:f]=P[m:]*(1-w)+P[:f]*w; c[:f]=C[m:]*(1-w)+C[:f]*w; Q,P,C=q,p,c
            else: Q,P,C=Q[:-1],P[:-1],C[:-1]
            s.cyc[n]=(cont(np.concatenate([Q,Q[:1]])),np.concatenate([P,P[:1]]),np.concatenate([C,C[:1]]))
        return s.cyc[n]
    def at(s,n,u,loop=False,cycle=None):
        """Local pose at the times u (seconds in the clip; cycle: u counts whole cycles)."""
        Q,P,C=s.loop(n) if loop else s.clips[n]; m=len(Q)-1; k=(np.asarray(u,float)*m if cycle else np.asarray(u,float)*60.); k=np.mod(k,m) if loop else np.clip(k,0,m); i=np.minimum(k.astype(int),m-1); f=(k-i)[:,None,None]
        return nl(Q[i],Q[i+1],f),P[i]*(1-f)+P[i+1]*f,C[i]*(1-f)+C[i+1]*f
def two(lq,lp,x,w,mask=None):
    """Blend towards the pose x by w (frames)."""
    w=np.asarray(w,float)[:,None,None]
    if mask is not None: w=w*mask[None,:,None]
    return nl(lq[0],x[0],w),lq[1]*(1-w)+x[1]*w,lq[2]*(1-w)+x[2]*w
# ------------------------------------------------------------------ who is who in a body
def pattern(names):
    R={}; low={n.lower().replace('.','').replace('_','').replace('-',''):n for n in names}
    def f(role,*k):
        for q in k:
            if q in low and role not in R: R[role]=names.index(low[q])
    f('chest','torse','plastron','buste'); f('head','casque','heaume','tete','masque','crane'); f('hips','bassin')
    for d,D in (('R','d'),('L','g')):
        f('arm'+d,'bras'+D,'epaule'+D); f('fore'+d,'avantbras'+D,'coude'+D,'avant'+D); f('hand'+d,'main'+D,'poing'+D,'poignet'+D); f('thigh'+d,'cuisse'+D,'cuissard'+D); f('shin'+d,'tibia'+D,'jambe'+D,'greve'+D,'genou'+D); f('foot'+d,'botte'+D,'pied'+D,'sabot'+D)
    return R
def link(names):
    """Parents for the skeletons whose parts are loose. '@' is the pelvis we add."""
    P={}
    for n in names:
        l=n.lower(); D=n[-1]
        if l in('buste','plastron','ceinture'): p='@'
        elif l in('tete','heaume'): p='buste|plastron'
        elif l=='cimier': p='heaume'
        elif re.match(r'pan_|tabard_|offrande',l): p='@'
        elif re.match(r'cape_|spaliere|etui|foulard',l): p='buste|plastron'
        elif re.match(r'queue',l): p='tete'
        elif re.match(r'(cuisse|cuissard)',l): p='@'
        elif re.match(r'(tibia|greve)',l): p='cuisse'+D+'|cuissard_'+D
        elif re.match(r'(botte|pied|sabot)',l): p='tibia'+D+'|greve_'+D
        elif re.match(r'(avantbras|avant_bras)',l): p='bras'+D+'|bras_'+D
        elif re.match(r'(main|poing)',l): p='avantbras'+D+'|avant_bras_'+D
        elif re.match(r'bras',l): p='buste|plastron'
        elif l in('lance','epee','espadon','fleche'): p='mainD|main_D'
        elif l in('pavois','arc','reliure','dague'): p='mainG'
        elif re.match(r'arc_aile|corde',l): p='arc'
        elif re.match(r'volume|runes',l): p='reliure'
        else: p='@'
        P[n]=next((q for q in p.split('|') if q in names or q=='@'),'@')
    return P
def golem_link(names):
    P={}
    for n in names:
        D=n[-1]; P[n]={'bassin':'@','torse':'bassin','noyau':'torse','tete':'torse','yeux':'tete','offrande':'torse'}.get(n) or {'epaule':'torse','bras':'epaule'+D,'coude':'bras'+D,'poing':'coude'+D,'cuisse':'bassin','jambe':'cuisse'+D,'pied':'jambe'+D}[n[:-1]]
    return P
def chains_of(names,par):
    """Rows of bones that trail: (indices, stiffness at the root, at the tip, damping, weight)."""
    out=[]; ch={}
    if 'selle' in names: return out
    for i,p in enumerate(par): ch.setdefault(p,[]).append(i)
    def run(i):
        r=[i]
        while len(ch.get(r[-1],[]))==1: r.append(ch[r[-1]][0])
        return r
    for i,n in enumerate(names):
        l=n.lower(); pl=names[par[i]].lower() if par[i]>=0 else ''
        def first(rx): return re.match(rx,l) and not re.match(rx,pl)
        if first(r'(queue_|queue\.|tail)\w*'): out.append((run(i),11.,4.6,.62,1.))
        elif first(r'(cou_|neck)'): out.append(([j for j in run(i) if re.match(r'cou_|neck|tete|skull',names[j].lower())],17.,13.,.8,.8))
        elif first(r'wing[lr]\d'): out.append((run(i),26.,13.,.72,1.))
        elif re.match(r'aile_',l): 
            for j in ch.get(i,[]):
                fg=ch.get(j,[]); md=[k for k in fg if 'med' in names[k]][:1]; out.append(([i,j]+[q for k in md for q in run(k)],26.,15.,.75,.8)); out+=[(run(k),17.,14.,.75,.8) for k in fg if k not in md]
        elif first(r'(cape|vague\d|criniere|petale|tabard|pan)'): out.append((run(i),13.,6.5,.7,1.))
    return out
# ------------------------------------------------------------------ building the skeletons
SIDE=('graveur_des_sceaux','aiguilleur_de_sang','tusker')      # modelled facing +x
def from_model(m):
    """m: betes.Model (Blender armature + clips sampled at 60 Hz)."""
    B=m.arm.data.bones; names=[b.name for b in B]; real=[names.index(b.parent.name) if b.parent else -1 for b in B]; n=len(names)
    rq=np.array([list(b.matrix_local.to_quaternion()) for b in B]); rp=np.array([list(b.matrix_local.translation) for b in B]); flat=max(real)<0 or m.name.startswith('gardien_espadon')
    lrq=rq.copy(); lrp=rp.copy()
    for i,p in enumerate(real):
        if p>=0: lrq[i]=qm(qc(rq[p]),rq[i]); lrp[i]=qr(qc(rq[p]),rp[i]-rp[p])
    N=list(names); par=list(real); RQ=rq; RP=rp; roles=pattern(names); H=None
    if flat and not m.name.startswith('cavalier'):
        L=golem_link(names) if m.name.startswith('golem') else link(names); N.append('@'); H=n; par=[N.index(L[q]) for q in names]+[-1]
        th=[roles['thighR'],roles['thighL']]; RQ=np.concatenate([rq,[[1.,0,0,0]]]); RP=np.concatenate([rp,[rp[th].mean(0)]]); roles['hips']=H
    if m.name=='tusker': roles={'hips':N.index('pelvis'),'chest':N.index('chest'),'head':N.index('head')}
    if m.name=='aiguilleur_de_sang': roles.update(hips=N.index('hips'),chest=N.index('spine'),head=N.index('head'))
    s=Skel(m.name,N,par,RQ,RP,roles,chains_of(N,par)); s.real=real; s.lrq=lrq; s.lrp=lrp; s.n=n; s.model=m; s.kind='glb'; s.turn=-90. if m.name in SIDE else 0.; s.fwd=np.array([1.,0,0]) if m.name in SIDE else np.array([0,-1.,0])
    order=[]; 
    while len(order)<n: order+= [i for i in range(n) if i not in order and (real[i]<0 or real[i] in order)]
    for c,d in m.clips.items():
        F=len(d); Q=np.zeros((F,len(N),4)); P=np.zeros((F,len(N),3)); SC=np.ones((F,len(N),3)); 
        for i in order:
            lq=qm(np.broadcast_to(lrq[i],(F,4)),d[:,i,3:7].astype(float)); lp=lrp[i]+qr(np.broadcast_to(lrq[i],(F,4)),d[:,i,:3].astype(float)); p=real[i]
            if p<0: Q[:,i]=lq;P[:,i]=lp
            else: Q[:,i]=qm(Q[:,p],lq); P[:,i]=P[:,p]+qr(Q[:,p],lp)
        SC[:,:n]=d[:,:,7:]
        if H is not None: P[:,H]=P[:,th].mean(1); Q[:,H,0]=1
        s.add(c.split('.')[-1] if c.split('.')[0] in('korvath','ysmera','chef','graveur','tusker','aiguilleur') else c,Q,P,SC)
    return s
C=np.array([[1,0,0],[0,0,-1],[0,1,0]],float)
def euler_m(r):
    """Gecko angles (..,3) in degrees -> Blender rotation matrices."""
    r=np.radians(np.asarray(r,float)); x,y,z=-r[...,0],-r[...,1],r[...,2]; cx,sx,cy,sy,cz,sz=np.cos(x),np.sin(x),np.cos(y),np.sin(y),np.cos(z),np.sin(z); o=np.zeros_like(x); e=np.ones_like(x)
    M=lambda *a: np.stack([np.stack(a[i:i+3],-1) for i in (0,3,6)],-2); R=M(cz,-sz,o,sz,cz,o,o,o,e)@M(cy,o,sy,o,e,o,-sy,o,cy)@M(e,o,o,o,cx,-sx,o,sx,cx); return C@R@C.T
def from_gecko(name):
    g=json.load(open(A+'geo/%s.geo.json'%name))['minecraft:geometry'][0]; an=json.load(open(A+'animations/%s.animation.json'%name))['animations']; names=[b['name'] for b in g['bones']]; par=[names.index(b['parent']) if b.get('parent') else -1 for b in g['bones']]
    rp=np.array([C@(np.array([-b['pivot'][0],b['pivot'][1],b['pivot'][2]],float)/16) for b in g['bones']]); rq=np.tile([1.,0,0,0],(len(names),1)); s=Skel(name,names,par,rq,rp,{},chains_of(names,par)); s.kind='gecko'; s.n=len(names); s.fwd=np.array([0,1.,0]); s.geo=g
    for c,a in an.items():
        L=a['animation_length']; F=int(round(L*60))+1; U=np.linspace(0,L,F); E=np.zeros((F,len(names),3)); O=np.zeros((F,len(names),3)); SC=np.ones((F,len(names),3))
        for b,ch in a['bones'].items():
            i=names.index(b)
            for k,X in (('rotation',E),('position',O),('scale',SC)):
                if k not in ch: continue
                v=ch[k]
                if isinstance(v,dict) and len(v)>2: kk=sorted((float(q),w) for q,w in v.items()); X[:,i]=Curve([(q,*w) for q,w in kk])(U)
                elif isinstance(v,dict): kk=sorted((float(q),w) for q,w in v.items()); X[:,i]=np.stack([np.interp(U,[q for q,_ in kk],[w[j] for _,w in kk]) for j in range(3)],-1)
                elif isinstance(v,list): X[:,i]=v
        lq=cont(from_m(euler_m(E))); lp=s.lp[None]+np.stack([-O[...,0],O[...,1],O[...,2]],-1)@C.T/16; s.clips[c.split('.')[-1]]=(lq,lp,SC)
    return s
def harmonics(s,clip,k=5):
    """A cycle kept to its first harmonics: perfectly smooth."""
    Q,P,C_=s.loop(clip); Q,P=Q[:-1],P[:-1]; f=np.fft.rfft(Q,axis=0); f[k:]=0; q=qn(np.fft.irfft(f,len(Q),axis=0)); f=np.fft.rfft(P,axis=0); f[k:]=0; p=np.fft.irfft(f,len(P),axis=0); s.cyc[clip]=(np.concatenate([q,q[:1]]),np.concatenate([p,p[:1]]),C_)
# ------------------------------------------------------------------ retargeting: a clip of one body played by another
BODY=('chest','head','armR','foreR','handR','armL','foreL','handL','thighR','shinR','footR','thighL','shinL','footL'); NEXT={'armR':'foreR','foreR':'handR','armL':'foreL','foreL':'handL','thighR':'shinR','shinR':'footR','thighL':'shinL','shinL':'footL'}
def borrow(src,clip,dst,name=None,arms=True,carry=.35):
    name=name or clip; Q,P=src.world(*src.clips[clip][:2]); F=len(Q); a,b=src.roles,dst.roles; g=lambda q,i:np.broadcast_to(q[i],(F,4)); k=dst.rp[b['hips']][2]/src.rp[a['hips']][2]
    LQ=np.broadcast_to(dst.lq,(F,)+dst.lq.shape).copy(); LP=np.broadcast_to(dst.lp,(F,)+dst.lp.shape).copy(); TQ={}
    for r in BODY:
        if r not in a or r not in b: continue
        if not arms and r[:-1] in('arm','fore','hand'): continue
        d=qm(Q[:,a[r]],qc(g(src.rq,a[r]))); c=np.array([1.,0,0,0]); q=r if r in NEXT else {'handR':'foreR','handL':'foreL'}.get(r)
        if q and NEXT[q] in a and NEXT[q] in b: c=qmin(dst.rp[b[NEXT[q]]]-dst.rp[b[q]],src.rp[a[NEXT[q]]]-src.rp[a[q]])
        if r[:-1]=='foot': c=np.array([1.,0,0,0])
        TQ[b[r]]=qm(d,np.broadcast_to(qm(c,dst.rq[b[r]]),(F,4)))
    hq=qm(Q[:,a['hips']],qc(g(src.rq,a['hips']))); hp=dst.rp[b['hips']]+(P[:,a['hips']]-src.rp[a['hips']])*k; TQ[b['hips']]=qm(hq,g(dst.rq,b['hips']))
    WQ=np.zeros_like(LQ); WP=np.zeros_like(LP)
    for i in dst.order:
        p=dst.par[i]
        if i==b['hips']: WQ[:,i]=TQ[i]; WP[:,i]=hp; continue
        if p<0: WQ[:,i]=LQ[:,i]; WP[:,i]=LP[:,i]; continue
        WP[:,i]=WP[:,p]+qr(WQ[:,p],LP[:,i]); WQ[:,i]=TQ.get(i,qm(WQ[:,p],LQ[:,i]))
    dst.add(name,WQ,WP,np.ones((F,len(dst.names),3)))
# ------------------------------------------------------------------ gait
STRIDE={('cavalier_de_bronze','Pas'):1.05,('cavalier_de_bronze','Galop'):3.4,('cavalier_de_bronze','Trot'):2.,('cavalier_jade','marche'):1.15,('cavalier_jade','trot'):3.3,('molosse_de_garde_de_korvath','marche'):.8,('molosse_de_garde_de_korvath','course'):3.,**{(n,'course'):1.75 for n in('lancier_jade','rempart_jade','archer_jade','prismiste_jade','soigneuse')}}
def gait(s,clip):
    """Metres a cycle covers, and the phase where the right foot lands."""
    key='g_'+clip
    if key in s.cyc: return s.cyc[key]
    import vivants as V_; known=STRIDE.get((V_.base(s.name),clip))
    Q,P=s.world(*s.loop(clip)[:2]); Q,P=Q[:-1],P[:-1]; L=(len(P))/60.; best=[]; ph=0.
    F=[i for i,n in enumerate(s.names) if re.search(r'(botte|pied|sabot|patte|hoof)',n.lower())]
    for i in F:
        z=P[:,i,2]; low=z<z.min()+.22*(np.ptp(z)+1e-6)+.004; v=np.gradient(np.concatenate([P[-1:,i],P[:,i],P[:1,i]])@(-s.fwd))[1:-1]*60; best.append(np.median(v[low])); 
        if i==s.roles.get('footR',F[0]): 
            on=np.nonzero(low&~np.roll(low,1))[0]; ph=(on[0]/len(P)) if len(on) else 0.
    s.cyc[key]=(known or max(.2,float(np.mean(best))*L),ph,L); return s.cyc[key]
# ------------------------------------------------------------------ trailing parts
def n_long(i): return len(i)>3
def follow(s,Q,P,T,root,amount=1.,wind=None):
    """Second order lag of every chain, in a frame that travels with the body. Q,P in the world."""
    dt=T[1]-T[0]; sub=max(1,int(round(dt*240))); h=dt/sub
    ac=np.gradient(np.gradient(root,axis=0),axis=0)/dt**2; ac=gauss(ac,.05/dt); ac=np.clip(ac,-60,60)
    for idx,w0,w1,ze,wt in s.chains:
        nm=s.names[idx[0]].lower(); lim=.75 if nm.startswith(('wing','aile','doigt')) else 1.1 if n_long(idx) else .7
        n=len(idx); D=P[:,idx]-root[:,None]; ln=np.array([s.len[j] for j in idx[1:]]+[s.len[idx[-1]] if n>1 else .4]); tipd=qr(Q[:,idx[-1]],np.broadcast_to(np.where(True,qr(qc(s.rq[idx[-1]]),(s.rp[idx[-1]]-s.rp[idx[-2]] if n>1 else np.array([0,0,-.4]))),0),(len(Q),3))); D=np.concatenate([D,(D[:,-1]+tipd)[:,None]],1)
        w=np.linspace(w0,w1,n+1); w=w/max(.55,amount); x=D[0].copy(); v=np.zeros_like(x); X=np.empty_like(D); X[0]=x; g=.012*np.linspace(0,1,n+1)[:,None]
        for f in range(1,len(D)):
            for q in range(sub):
                d=D[f-1]+(D[f]-D[f-1])*((q+1)/sub); a=w[:,None]**2*(d-x)-2*ze*w[:,None]*(v-(D[f]-D[f-1])/dt*.55)-ac[f]*g*w1*2; v=v+a*h; x=x+v*h
            x[0]=D[f][0]; X[f]=x
        cl=np.concatenate([[.1],np.cumsum(np.linalg.norm(np.diff(D[0],axis=0),axis=1))])[None,:,None]*.75+1e-3; E=X-D; en=np.linalg.norm(E,axis=2,keepdims=True)+1e-9; E*=cl*np.tanh(en/cl)/en
        X=D+E*wt; p=P[:,idx[0]].copy()
        for k,j in enumerate(idx):
            d0=D[:,k+1]-D[:,k]; d1=X[:,k+1]-X[:,k]; r=qmin(d0,d1); an=2*np.arccos(np.clip(np.abs(r[:,0]),0,1)); r=qpow(r,(lim*np.tanh(an/lim)/np.maximum(an,1e-4))[:,None]); P[:,j]=p; Q0=Q[:,j].copy(); Q[:,j]=qm(r,Q0); p=p+qr(r,d0)
            for c in np.nonzero(s.par==j)[0]:
                if k+1<n and c==idx[k+1]: continue
                drag(s,Q,P,c,j,Q0,D[:,k]+root)
    return Q,P
def drag(s,Q,P,c,j,Q0,P0):
    """Rigid move of the branch c when its parent j went from (Q0,P0) to its new place."""
    r=qm(Q[:,j],qc(Q0)); st=[c]
    while st:
        i=st.pop(); P[:,i]=P[:,j]+qr(r,P[:,i]-P0); Q[:,i]=qm(r,Q[:,i]); st+=list(np.nonzero(s.par==i)[0])
def branch(s,j):
    st=[j];o=[]
    while st: i=st.pop(); o.append(i); st+=list(np.nonzero(s.par==i)[0])
    return o
def aim(s,Q,P,chain,tip,target,w,fwd=None,limit=75):
    """Turns a neck so that the head looks at the target (world, frames x 3)."""
    fwd=s.fwd if fwd is None else fwd; n=len(chain)
    for k,j in enumerate(chain):
        i=s.idx[j]; t=s.idx[tip]; a=qr(Q[:,t],np.broadcast_to(qr(qc(s.rq[t]),fwd),(len(Q),3))); b=target-P[:,t]; r=qmin(a,b); an=2*np.degrees(np.arccos(np.clip(np.abs(r[:,0]),0,1))); k_=np.minimum(1,limit/np.maximum(an,1e-3)); r=qpow(r,(np.asarray(w)*k_/(n-k))[:,None]); c=P[:,i].copy()
        for q in branch(s,i): P[:,q]=c+qr(r,P[:,q]-c); Q[:,q]=qm(r,Q[:,q])
    return Q,P
def turn(s,Q,P,bone,ax,deg):
    """Adds a turn (degrees, frames) of a bone and all it carries, about axes of the body (frames x 3 or 3)."""
    i=s.idx[bone] if isinstance(bone,str) else bone; ax=np.broadcast_to(np.asarray(ax,float),(len(Q),3)); a=np.radians(np.broadcast_to(np.asarray(deg,float),(len(Q),)))[:,None]; r=np.concatenate([np.cos(a/2),np.sin(a/2)*ax/(np.linalg.norm(ax,axis=1,keepdims=True)+1e-9)],1); c=P[:,i].copy()
    for q in branch(s,i): P[:,q]=c+qr(r,P[:,q]-c); Q[:,q]=qm(r,Q[:,q])
# ------------------------------------------------------------------ feet
def runs(m):
    """First and last frame of every stretch of True."""
    d=np.diff(np.concatenate([[0],m.astype(int),[0]])); return list(zip(np.nonzero(d==1)[0],np.nonzero(d==-1)[0]-1))
def legs(s,Q,P,T,ground,on,scale=1.,root=None):
    """Feet that touch the ground stay where they are until they leave it; a body that drifts takes real steps; hips sink for a low step."""
    dt=T[1]-T[0]; r=s.roles; F=len(T)
    if 'hips' not in r or s.name.startswith('cavalier') or not all(k+d in r for k in('thigh','shin','foot') for d in 'RL'): return Q,P
    out={}; need=np.zeros(F); RZ=P[:,r['hips'],2]-s.rp[r['hips']][2]*scale if root is None else root[:,2]; RX=P[:,r['hips'],:2]
    for d in 'RL':
        a,b,c=r['thigh'+d],r['shin'+d],r['foot'+d]; hgt=s.rp[c][2]*scale; A=P[:,c].copy(); rel=A[:,2]-RZ-hgt; low=rel<.045*scale+.02; low|=np.convolve(low,np.ones(3),'same')>=2; I=[]
        for i,j in runs(low):
            if j-i<2: continue
            k=i; thr=(.40 if d=='R' else .30)*scale
            while True:           # a planted foot that the body drags too far takes a step
                e=np.linalg.norm(A[k:j+1,:2]-A[k,:2],axis=1); f=np.nonzero(e>thr)[0]
                if not len(f): I.append([k,j,0]); break
                m=k+int(f[0]); I.append([k,max(k,m-1),1]); k=m+max(2,int(.20/dt)); thr=.42*scale
                if k>=j: break
        O=np.zeros((F,3)); lift=np.zeros(F); W=np.zeros(F); prev=None
        for i,j,step in I:
            x=A[i:j+1,:2].mean(0); rx=RX[i:j+1].mean(0); g0=float(np.median(RZ[i:j+1])); g=float(ground(x[0],x[1])); 
            for q in (.25,.5,.75,.95):       # not half on a step: the foot comes back under the body
                if abs(g-g0)<.35: break
                y=x+(rx-x)*q; h=float(ground(y[0],y[1]))
                if abs(h-g0)<.35: x,g=y,h; break
            else: g=g0
            O[i:j+1,:2]=x-A[i:j+1,:2]; O[i:j+1,2]=g+hgt-A[i:j+1,2]+np.clip(rel[i:j+1],0,.05*scale)*.6; W[i:j+1]=1
            p0=prev[1] if prev else -1
            if prev and i-p0>1: u=np.arange(1,i-p0)/(i-p0); w=(u*u*(3-2*u))[:,None]; O[p0+1:i]=O[p0]*(1-w)+O[i]*w; lift[p0+1:i]=(np.sin(math.pi*u)*.13*scale if prev[2] else 0)
            elif not prev and i>0: n=min(i,int(.18/dt)); u=(np.arange(n)+1)/(n+1); w=(u*u*(3-2*u))[:,None]; O[i-n:i]=O[i]*w
            prev=(i,j,step)
        if prev and prev[1]<F-1: n=min(F-1-prev[1],int(.18/dt)); u=(np.arange(n)+1)/(n+1); w=(1-u*u*(3-2*u))[:,None]; O[prev[1]+1:prev[1]+1+n]=O[prev[1]]*w
        tgt=A+O; tgt[:,2]+=lift; gz=ground(tgt[:,0],tgt[:,1])+hgt; under=gauss(np.maximum(gz-tgt[:,2],0)*(np.abs(gz-hgt-RZ)<.45*scale+.2),.03/dt); tgt[:,2]+=under; tgt=gauss(tgt,.016/dt); tgt=A+(tgt-A)*on[:,None]
        H,K=P[:,a],P[:,b]; L=(np.linalg.norm(K-H,axis=1)+np.linalg.norm(A-K,axis=1))*.995; h=np.linalg.norm((tgt-H)[:,:2],axis=1); need=np.maximum(need,(H[:,2]-tgt[:,2])-np.sqrt(np.maximum(L*L-h*h,(.25*L)**2))); out[d]=(tgt,A)
    sink=gauss(np.clip(need,0,.42*scale),.05/dt)*on
    if sink.max()>1e-3: P[...,2]-=sink[:,None]
    for d in 'RL':
        a,b,c=r['thigh'+d],r['shin'+d],r['foot'+d]; tgt,A0=out[d]; H,K,A1=P[:,a].copy(),P[:,b].copy(),P[:,c].copy(); top=H[:,2]-.34*(np.linalg.norm(K-H,axis=1)+np.linalg.norm(A1-K,axis=1)); hi=np.maximum(top,A1[:,2]); tgt=tgt.copy(); tgt[:,2]=hi-softplus((hi-tgt[:,2])/.1,3.)*.1; l1=np.linalg.norm(K-H,axis=1); l2=np.linalg.norm(A1-K,axis=1); dv=tgt-H; dd=np.linalg.norm(dv,axis=1); lim=l1+l2; m=lim*(1-softplus((lim*.985-dd)/lim)); m=np.maximum(m,np.abs(l1-l2)*1.05+.02); dr=dv/(dd[:,None]+1e-9); tgt=H+dr*m[:,None]; x=(l1**2-l2**2+m**2)/(2*m+1e-9); y=np.sqrt(np.maximum(l1**2-x**2,1e-6))
        f0=qr(Q[:,r['hips']],np.broadcast_to(qr(qc(s.rq[r['hips']]),s.fwd),(F,3))); f0=f0-dr*(f0*dr).sum(1,keepdims=True); f0/=np.linalg.norm(f0,axis=1,keepdims=True)+1e-9; pole=(K-H)-dr*((K-H)*dr).sum(1,keepdims=True); side=(pole*f0).sum(1,keepdims=True); pole=pole-np.minimum(side,0)*f0+f0*.32*l1[:,None]; pole=gauss(pole,.045/dt); pole=pole-dr*(pole*dr).sum(1,keepdims=True); pole/=np.linalg.norm(pole,axis=1,keepdims=True)+1e-9; K1=H+dr*x[:,None]+pole*y[:,None]
        qf=Q[:,c].copy(); Q[:,a]=qm(qmin(K-H,K1-H),Q[:,a]); Q[:,b]=qm(qmin(A1-K,tgt-K1),Q[:,b]); P[:,b]=K1; P[:,c]=tgt; Q[:,c]=qf
    return Q,P
def softplus(x,k=60.): return np.logaddexp(0,k*x)/k
def pelvis(s,P,T,ground,pos): return pos
