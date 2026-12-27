"""Living things of the film: a skeleton (anim.py), a path, layers of clips, a fate; baked once for the whole shot, keyed for the frames asked."""
import bpy,math,re,numpy as np
from mathutils import Matrix
import scene as S, betes as Z, anim as M
SK={}
def base(n):
    """The same soldier in the colours of another land."""
    m=re.match(r'(lancier|rempart|archer|prismiste|eclaireuse|cavalier|soigneuse)(_jade|_ivoire|_turquoise)?$',n); return n if not m else 'soigneuse' if m[1]=='soigneuse' else m[1]+'_jade'
def colour(n,c):
    if c=='jade': return n
    b=n.replace('_jade',''); return ('soigneuse_'+c) if b=='soigneuse' else b+('_ivoire' if c=='ivoire' else '')
WALK={'cavalier_de_bronze':'Pas','graveur_des_sceaux':'marche','vigie_des_cretes':'Ronde'}
RUN={'aiguilleur_de_sang':'marche','cavalier_de_bronze':'Galop','cavalier_jade':'trot','golem_de_selenite':'charge','titan_de_korvath':'marche','graveur_des_sceaux':'marche','vigie_des_cretes':'Ronde','korvath':'course','chef_des_legions':'course','ysmera':'marche'}
IDLE={'aiguilleur_de_sang':'attente','legionnaire_de_ligne':'garde','briseur_ecarlate':'garde','titan_de_korvath':'garde','molosse_de_garde_de_korvath':'garde','cavalier_de_bronze':'Veille','vigie_des_cretes':'Veille','graveur_des_sceaux':'attente','korvath':'veille','chef_des_legions':'garde','ysmera':'veille'}
def skel(n):
    if n in SK: return SK[n]
    if n in('syrkha','varkhun'):
        s=M.from_gecko(n); [M.harmonics(s,c,5) for c in ('flight','glide','hover') if c in s.clips]
    else:
        s=M.from_model(Z.get(n))
        if n=='dragon_de_jade': import jade; jade.cycles(s)
        if base(n) in('lancier_jade','rempart_jade','archer_jade','prismiste_jade','eclaireuse_jade','soigneuse','gardien_espadon','gardien_gantelets'):
            l=skel('legionnaire_de_ligne'); M.borrow(l,'chute',s); M.borrow(l,'impact',s)
            if 'course' not in s.clips: M.borrow(skel('eclaireuse_jade'),'course',s,arms=False)
    if base(n)=='cavalier_jade':       # the tail of the mount jumps in two clips: it follows the back, and sways
        t,q=s.idx['valcorne_tronc'],s.idx['valcorne_queue']; Q0,P0=[x[0] for x in s.clips['marche'][:2]]; c=M.qc(Q0[t]); qr_=M.qm(c,Q0[q]); pr=M.qr(c,P0[q]-P0[t]); bs0=np.array([0,1.05,1.55])
        for k in ('repos','salve'):
            Q,P,SC=s.clips[k]; u=np.arange(len(Q))/60.; L=max(.1,(len(Q)-1)/60.); w=M.qaxis((0,1,0),.10*np.sin(u*2*math.pi*round(L/1.6)/L)); Q1=M.qm(w,np.broadcast_to(qr_,w.shape)); P1=M.qr(w,np.broadcast_to(pr-bs0,(len(Q),3)))+bs0; Q[:,q]=M.qm(Q[:,t],Q1); P[:,q]=P[:,t]+M.qr(Q[:,t],P1); s.cyc.pop(k,None)
    SK[n]=s; return s
TIP=('espadon','epee','lance','arme','marteau','arbalete','cavalier.lance')
def hits(s,clip):
    """When the weapon is at its fastest: the moments of contact."""
    k='h_'+clip
    if k not in s.cyc:
        Q,P=s.world(*s.clips[clip][:2]); i=next((s.idx[n] for n in TIP if n in s.idx),s.roles.get('handR',s.roles.get('chest'))); reach=np.array([0,0,1.]); v0=M.qr(M.qc(s.rq[i]),s.fwd*1.2); tip=P[:,i]+M.qr(Q[:,i],np.broadcast_to(v0,(len(Q),3))); v=np.linalg.norm(np.gradient(tip,axis=0),axis=1)*60; v=M.gauss(v,2); pk=[f for f in range(4,len(v)-4) if v[f]==v[max(0,f-14):f+15].max() and v[f]>.55*v.max()]; s.cyc[k]=[f/60+.03 for f in pk]
    return s.cyc[k]
COUNT=[0]       # living things without a seed: the same phase in every piece of a shot
def fidget(s,T,Q,P,yaw,still):
    """A soldier who waits is no statue: he breathes, shifts his weight, looks along the line. Fades as soon as he does anything. s.jolt: (t,deg), the shock of a line that holds."""
    k=s.sk; r=k.roles
    if 'chest' not in r or 'footR' not in r or 'head' not in r or s.name in('korvath','ysmera'): return
    dt=T[1]-T[0]; v=np.linalg.norm(np.gradient(P,axis=0),axis=2).max(1)/dt/s.scale; w=still*(1-M.sm(.30,1.3,M.gauss(v,.10/dt)))
    if s.fate: w=w*(1-M.sm(s.fate[0]-.3,s.fate[0]-.05,T))
    if s.free: w=w*(T<min(a for a,_ in s.free)-.05)
    w=M.gauss(w,.14/dt); jo=getattr(s,'jolt',None)
    if w.max()<.03 and not jo: return
    g=np.random.default_rng([int(s.phase*1e7),31]); big=.55 if s.scale>1.1 or 'golem' in s.name or 'titan' in s.name else 1.; a=np.radians(yaw); fw=np.stack([np.sin(a),-np.cos(a),0*a],1); rt=np.stack([np.cos(a),np.sin(a),0*a],1); up=np.tile([0,0,1.],(len(T),1)); q=g.random(6)*6.283; b=.92+.35*g.random()
    pit=2.0*np.sin(6.283*b*T/2.4+q[0])+1.3*np.sin(1.31*T+q[1]); rol=2.4*np.sin(1.07*T+q[2])+1.1*np.sin(2.3*T+q[3]); yw=3.8*np.sin(.83*T+q[4])+1.8*np.sin(1.9*T+q[5])
    for ax,d in ((rt,pit),(fw,rol),(up,yw)): M.turn(k,Q,P,r['chest'],ax,d*w*big)
    t=-4.+g.random()*2; h=np.zeros(len(T)); c=0.; n=np.zeros(len(T)); c2=0.
    while t<T[-1]: y=0. if g.random()<.35 else float(np.clip(g.normal()*13,-24,24)); z=float(np.clip(g.normal()*4,-6,7)); u=M.sm(t,t+.24+abs(y-c)*.008,T); h+=(y-c)*u; n+=(z-c2)*u; c,c2=y,z; t+=.7+1.9*g.random()
    M.turn(k,Q,P,r['head'],up,h*w*big); M.turn(k,Q,P,r['head'],rt,n*w*big)
    if jo:
        for t0,d in jo: x=np.maximum(T-t0,0); M.turn(k,Q,P,r['chest'],rt,-d*(1-np.exp(-x*26))*np.exp(-x*3.4)*np.cos(x*9.5)*(1-M.sm(.05,.6,1-still)))
def rear(b,t0,t1,t2,t3,deg=42.,paw=0.):
    """A horse that rears: up from t0 to t1, down from t2 to t3. It stands on its hind hooves, beats the air with the others; the rider leans on its neck."""
    def e(s,T,Q,P):
        k=s.sk; w=M.ss(t0,t1,T)*(1-M.ss(t2,t3,T)); a=-deg*w; y=np.radians(s.yaw(T)); rt=np.stack([np.cos(y),np.sin(y),0*y],1); I=k.idx; hf=[I['destrier.arriere.%s.sabot'%c] for c in 'GD']; h0=P[:,hf].mean(1).copy(); t=lambda n,d:M.turn(k,Q,P,I[n],rt,d)
        t('racine',a)
        for c,q in (('G',0.),('D',1.9)):
            z=np.sin(11.*(T-t0)+q+paw); t('destrier.arriere.%s.haut'%c,-a*.35); t('destrier.arriere.%s.grasset'%c,-a*.45); t('destrier.arriere.%s.paturon'%c,-a*.20)
            t('destrier.avant.%s.haut'%c,w*(-34-13*z)); t('destrier.avant.%s.coude'%c,w*(66+20*z)); t('destrier.avant.%s.paturon'%c,w*26)
        t('destrier.enco',w*15); t('destrier.tete',w*(14+5*np.sin(7*(T-t0)))); t('cavalier.torse',-a*.62); t('destrier.queue',a*-.3); P+=(h0-P[:,hf].mean(1))[:,None]; return Q,P
    b.edits.append(e); b.free.append((t0,t3)); return b
class Being:
    def __init__(s,name,path,face=0.,scale=1.,guard=None,seed=None):
        """path: (x,y), or keys [(t,x,y)], or f(T)->(n,2|3). face: degrees (0 = towards -y for a walker), keys or f(T)."""
        s.name=name; s.sk=skel(name); s.scale=scale; s.path=path; s.face=face; s.L=[]; s.edits=[]; s.fate=None; s.guard=guard or IDLE.get(name,'repos'); s.free=[]; s.amount=1.; COUNT[0]+=1; s.nograine=seed is None; s.phase=float(np.random.default_rng([77,COUNT[0]] if seed is None else seed).random()); s.hide=None; s.off=0.; s.lift=None
    # ---- layers
    def do(s,t,clip,start=0.,speed=1.,length=None,fade=.16,out=.24,upper=False,free=False,loop=False,hold=False,w=1.):
        full=s.sk.length(clip); length=(full-start)/speed if length is None and not loop else (length or 99.); s.L.append((t,clip,start,speed,t+length,fade,out,upper,loop,hold,w)); 
        if free: s.free.append((t,t+length if not hold else 1e9))
        return s
    def edit(s,f): s.edits.append(f); return s
    def xy(s,T):
        if callable(s.path): p=np.asarray(s.path(T),float)
        elif np.ndim(s.path)==1: p=np.tile(np.asarray(s.path,float),(len(T),1))
        else: p=M.Curve(s.path)(T)
        return p
    def yaw(s,T):
        if callable(s.face): return np.asarray(s.face(T),float).reshape(len(T))
        if np.ndim(s.face)==0: return np.full(len(T),float(s.face))
        return M.Curve(s.face)(T)[:,0]
    # ---- the pose, frame after frame
    def solve(s,T,G):
        """T regular times. G(x,y): height of the ground. -> world Q,P,scale."""
        k=s.sk; dt=T[1]-T[0]; p=s.xy(T); yaw=s.yaw(T); v=np.gradient(p[:,:2],axis=0)/dt; sp=np.linalg.norm(v,axis=1); fw=np.stack([np.sin(np.radians(yaw)),-np.cos(np.radians(yaw))],1); sg=np.where((v*fw).sum(1)<-.15*sp,-1.,1.); sp=M.gauss(sp,.06/dt)
        idle=k.at(s.guard,T*.95+s.phase*k.length(s.guard),loop=True); w=WALK.get(s.name,'marche'); r=RUN.get(base(s.name),'course'); mv=np.zeros(len(T))
        if sp.max()>.12 and w in k.clips:
            a,pa,la=M.gait(k,w); b,pb,lb=M.gait(k,r); a*=s.scale; b*=s.scale; va,vb=a/la,b/lb; wr=np.zeros(len(T)) if r==w else M.sm(va*1.25,max(va*1.3+.3,va+.55*(vb-va)),sp); ph=np.cumsum(sg*sp*dt/(a*(1-wr)+b*wr))+s.phase; x=k.at(w,ph,True,True); y=k.at(r,ph+pb-pa,True,True) if wr.max()>0 else None
            if y is not None: x=blend(x,y,wr)
            mv=M.sm(.10,.55,sp); idle=blend(idle,x,mv)
        cur=idle
        for (t0,c,st,spd,t1,fi,fo,up,lp,hold,ww) in sorted(s.L,key=lambda l:l[0]):
            on=(T>=t0)&((T<=t1+fo) if not hold else True)
            if not on.any(): continue
            u=st+(T-t0)*spd; x=k.at(c,u,lp); wt=ww*M.sm(t0,t0+fi,T)*(1 if hold else 1-M.sm(t1-.02,t1+fo,T)); mask=None
            if up: mask=upper(k)
            cur=blend(cur,x,wt,mask)
        lq,lp,sc=cur; n=max(.3,getattr(s,'soft',.016)/dt); lq=M.qn(M.gauss(M.cont(lq),n));  
        Q,P=k.world(lq,lp); P=P*s.scale; yq=M.qaxis((0,0,1),np.radians(yaw+getattr(k,'turn',0.))); g0=G(p[:,0],p[:,1]); still=1-M.sm(.1,.5,sp); z=p[:,2] if p.shape[1]>2 else M.gauss(g0*(1-still)+np.round(g0)*still,.13/dt)
        root=np.stack([p[:,0],p[:,1],z+s.off],1); Q=M.qm(yq[:,None],Q); P=M.qr(yq[:,None],P)+root[:,None]; s.root,s.yq=root,yq
        fidget(s,T,Q,P,yaw,still*(1-mv))
        for e in s.edits: q=e(s,T,Q,P); Q,P=q if q is not None else (Q,P)
        s.sc=sc; on=np.ones(len(T))
        for a,b in s.free: on*=1-M.sm(a-.02,a+.08,T)*(1-M.sm(b-.05,b+.2,T) if b<1e8 else 1)
        if s.fate: on*=1-M.sm(s.fate[0]-.01,s.fate[0]+.04,T)
        if on.max()>0: M.legs(k,Q,P,T,G,on,s.scale,s.root)
        if s.fate: Q,P=s.thrown(T,Q,P,G)
        if k.chains: Q,P=M.follow(k,Q,P,T,s.root,s.amount)
        if s.hide: s.sc=s.sc.copy(); s.sc[:,[i for i,n in enumerate(k.names) if re.match(s.hide,n)]]=1e-3
        return Q,P
    def blast(s,t0,v,up,spin,seed=0): s.fate=(t0,np.array(v,float),up,spin,seed); return s
    def thrown(s,T,Q,P,G):
        t0,v,up,spin,seed=s.fate; k=s.sk; u=np.maximum(T-t0,0); g=np.random.default_rng(seed); r=k.roles; f=u>0
        if not f.any(): return Q,P
        i0=int(np.argmax(f)); w=M.sm(0,.10,u); a=g.random(12)*6.28
        # arms and legs flung about, then limp
        env=w*np.exp(-np.maximum(u-.75,0)*2.5)
        for j,(b,am) in enumerate((('armR',75),('armL',75),('thighR',42),('thighL',42),('shinR',-38),('shinL',-38),('head',22),('chest',16))):
            if b in r: side=M.qr(s.yq,np.broadcast_to(np.array([1.,0,0]),(len(T),3))); fwd=M.qr(s.yq,np.broadcast_to(k.fwd,(len(T),3))); M.turn(k,Q,P,r[b],side*math.cos(a[j])+fwd*math.sin(a[j])*.7,env*am*(.55+.45*np.sin(a[j]+u*(6+2*g.random())))*(1 if j%2 else -1))
        horse=k.kind!='gecko' and any(n.startswith(('valcorne','destrier')) for n in k.names[:4]); h=P[:,r.get('hips',k.idx.get('valcorne_tronc',k.idx.get('destrier.corps',0)))].copy(); e=(1-np.exp(-.6*u))/.6; d=np.zeros((len(T),3)); d[:,:2]=v[:2]*e[:,None]; z0=h[i0,2]; gz=G(h[:,0]+d[:,0],h[:,1]+d[:,1])+(.62 if horse else .24)*s.scale; fall=z0+up*u-9.2*u*u; land=np.argmax((fall<gz)&(u>.1)) if ((fall<gz)&(u>.1)).any() else len(T)-1; tl=u[land]; 
        slide=1-np.exp(-np.maximum(u-tl,0)*7); d[land:]=d[land]+np.concatenate([v[:2]*math.exp(-.6*tl)*.09,[0]])*slide[land:,None]; zz=np.where(np.arange(len(T))<land,fall,0); gz2=G(h[:,0]+d[:,0],h[:,1]+d[:,1])+(.62 if horse else .24)*s.scale; bounce=np.maximum(0,1.1*np.sin(np.clip((u-tl)/.26,0,1)*math.pi))*.16; zz=np.where(np.arange(len(T))<land,fall,M.gauss(gz2,.03/(T[1]-T[0]))+bounce)
        d[:,2]=np.where(f,zz-h[:,2],0); end=90*np.sign(spin)+180*round((spin*tl-90*np.sign(spin))/180); an=np.where(u<tl,spin*u,0); q=M.sm(tl*.35,tl,u); an=np.where(u<tl,an*(1-q)+end*q,end); ax=M.qr(s.yq,np.broadcast_to(np.array([1.,.25*math.sin(a[9]),0]) if not horse else k.fwd,(len(T),3))); R=np.concatenate([np.cos(np.radians(an)/2)[:,None],np.sin(np.radians(an)/2)[:,None]*ax/np.linalg.norm(ax,axis=1,keepdims=True)],1)
        P=h[:,None]+d[:,None]+M.qr(R[:,None],P-h[:,None]); Q=M.qm(R[:,None],Q); low=(P[...,2]-G(P[...,0],P[...,1])-.10*s.scale).min(1); P[...,2]-=(np.minimum(M.gauss(low,.04/(T[1]-T[0])),0)*M.sm(tl*.5,tl*.95,u)*f)[:,None]; s.root=s.root+d; return Q,P
    def bake(s,T,frames,G):
        """Keys the frames asked, from the whole shot."""
        Q,P=s.solve(T,G); write(s,T,frames,Q,P); return s
def blend(a,b,w,mask=None):
    """One way round for each fade: a turn never changes side half way."""
    w1=np.asarray(w,float); w1=np.broadcast_to(w1,(len(a[0]),)); w=w1[:,None,None]; qa,qb=M.cont(a[0]),M.cont(b[0]); d=(qa*qb).sum(-1); sg=np.where(d<0,-1.,1.)
    for i,j in M.runs((w1>.002)&(w1<.998)): sg[i:j+1]=np.where((d[i:j+1]*(w1[i:j+1]*(1-w1[i:j+1]))[:,None]).sum(0)<0,-1.,1.)
    qb=qb*sg[...,None]
    if mask is not None: w=w*mask[None,:,None]
    return M.qn(qa*(1-w)+qb*w),a[1]*(1-w)+b[1]*w,a[2]*(1-w)+b[2]*w
def upper(k):
    if 'up' not in k.cyc: m=np.zeros(len(k.names)); c=k.roles.get('chest'); m[M.branch(k,c)]=1.; k.cyc['up']=m
    return k.cyc['up']
# ------------------------------------------------------------------ fliers
class Flier(Being):
    """The path is flown: heading, climb and bank come from it; wings beat when it climbs or speeds up, and glide when it falls."""
    def __init__(s,name,keys,scale=1.,rate=1.,glide=None,bank=1.,roll=None,pitch=None,yaw=None,heave=.10):
        super().__init__(name,(0,0),scale=scale); s.c=keys if callable(keys) else M.Curve(keys); s.rate=rate;s.gl=glide;s.bank=bank;s.roll=roll;s.pt=pitch;s.yw=yaw;s.heave=heave; s.fl,s.pl=('vol','plane') if name=='dragon_de_jade' else ('flight','glide'); s.amount=1.; s.start=0.; s.ori=None; s.ground=None
    def solve(s,T,G):
        k=s.sk; dt=T[1]-T[0]; p=np.asarray(s.c(T),float); v=np.gradient(p,axis=0)/dt; v=M.gauss(v,.05/dt); sp=np.linalg.norm(v,axis=1)+1e-6; hd=np.unwrap(np.arctan2(v[:,1],v[:,0])); hd=M.gauss(hd,.07/dt); climb=np.arcsin(np.clip(v[:,2]/sp,-1,1)); climb=M.gauss(climb,.09/dt); om=np.gradient(hd)/dt; bk=-np.arctan(sp*om/9.8*.55)*s.bank; bk=M.gauss(np.clip(bk,-1.25,1.25),.12/dt)
        ev=lambda f:np.asarray([float(f(t)) for t in T]) if f is not None else np.zeros(len(T))
        gl=ev(s.gl) if s.gl is not None else (1-M.sm(-.32,-.06,climb))*.92; gl=M.gauss(gl,.10/dt); rate=ev(s.rate) if callable(s.rate) else np.full(len(T),float(s.rate)); rate=rate*(1-.55*gl); ph=np.cumsum(rate*dt)/k.length(s.fl)+s.phase+s.start; a=k.at(s.fl,ph,True,True); b=k.at(s.pl,T*.8+s.phase*3,True); cur=blend(a,b,gl)
        for (t0,c,st,spd,t1,fi,fo,up,lp,hold,ww) in sorted(s.L,key=lambda l:l[0]):
            x=k.at(c,st+(T-t0)*spd,lp); wt=ww*M.ss(t0,t0+fi,T)*(1 if hold else 1-M.ss(t1-.02,t1+fo,T)); cur=blend(cur,x,wt,bodymask(k) if up else None)
        lq,lp_,sc=cur; s.sc=sc; lq=M.qn(M.gauss(M.cont(lq),.022/dt)); lp_=M.gauss(lp_,.02/dt); Q,P=k.world(lq,lp_)
        # the body rises as the wings come down
        tip=[i for i,n in enumerate(k.names) if n in('wingl3','wingr3','doigt_med_G','doigt_med_D')]; body=k.idx.get('body',k.idx.get('corps',0)); h=(P[:,tip,2].mean(1)-P[:,body,2]); h=h-M.gauss(h,.45/dt); c0=P[:,body].mean(0); P=(P-c0)*s.scale; hv=-s.heave*h*s.scale
        pit=climb*.85+np.radians(ev(s.pt)); rl=bk+np.radians(ev(s.roll)); yw=(hd-math.pi/2 if k.fwd[1]>0 else hd+math.pi/2)+np.radians(ev(s.yw)); sgn=1 if k.fwd[1]>0 else -1
        q=M.qm(M.qm(M.qaxis((0,0,1),yw),M.qaxis((1,0,0),pit*sgn)),M.qaxis((0,1,0),rl*sgn))
        if s.ori:      # held another way: heading, nose up, bank (degrees), and how much
            O=np.array([s.ori(t) for t in T],float); w=M.gauss(O[:,3],.05/dt)[:,None]; h=np.radians(O[:,0])+(-math.pi/2 if sgn>0 else math.pi/2); q2=M.qm(M.qm(M.qaxis((0,0,1),h),M.qaxis((1,0,0),np.radians(O[:,1])*sgn)),M.qaxis((0,1,0),np.radians(O[:,2])*sgn)); q=M.qn(M.gauss(M.cont(M.slerp(M.cont(q),M.cont(q2)*np.where((M.cont(q)*M.cont(q2)*(w*(1-w)+1e-6)).sum()<0,-1.,1.),w)),.05/dt))
        if s.ground: hv=hv*(1-ev(s.ground))
        root=p.copy(); root[:,2]+=hv; Q=M.qm(q[:,None],Q); P=M.qr(q[:,None],P)+root[:,None]; s.root,s.yq=root,q
        for e in s.edits: r=e(s,T,Q,P); Q,P=r if r is not None else (Q,P)
        Q,P=M.follow(k,Q,P,T,root,s.amount); s.T,s.Q,s.P=T,Q,P; return Q,P
    def where(s,bone,t):
        f=np.clip((t-s.T[0])/(s.T[1]-s.T[0]),0,len(s.T)-1.001); i=int(f); j=s.sk.idx[bone]; return s.P[i,j]*(1-f+i)+s.P[i+1,j]*(f-i)
def bodymask(k):
    if 'bm' not in k.cyc: k.cyc['bm']=np.array([0. if n.startswith(('wing','sweep','aile','poignet','doigt')) else 1. for n in k.names])
    return k.cyc['bm']
def jaw(o,op,deg=36):
    """op(t) 0..1: opens the mouth."""
    def e(s,T,Q,P):
        b='jaw' if 'jaw' in s.sk.idx else 'machoire'; side=M.qr(s.yq,np.broadcast_to(np.array([1.,0,0]),(len(T),3))); i=s.sk.idx['skull' if b=='jaw' else 'tete']; side=M.qr(Q[:,i],np.broadcast_to(M.qr(M.qc(s.sk.rq[i]),np.array([1.,0,0])),(len(T),3))); M.turn(s.sk,Q,P,b,side,np.array([op(t) for t in T])*deg*(-1 if s.sk.fwd[1]>0 else 1)); return Q,P
    o.edits.append(e); return o
SOLE={'syrkha':.33,'varkhun':1.09}
def planted(o,on,sink=0.):
    """On the ground the paws bear the body: neither under it nor over it. on(t): 0..1."""
    def e(s,T,Q,P,G=None):
        G=s.G_; I=[i for i,n in enumerate(s.sk.names) if 'paw' in n]; z=(P[:,I,2]-G(P[:,I,0],P[:,I,1])-SOLE[s.name]*s.scale); d=M.gauss(-z.min(1)-sink,.05/(T[1]-T[0])); P[...,2]+=(d*np.array([on(t) for t in T]))[:,None]; return Q,P
    old=o.solve
    def solve(T,G): o.G_=G; return old(T,G)
    o.solve=solve; o.edits.insert(0,e); return o
NECK={'syrkha':(['neck0','neck1','neck2','neck3','neck4','skull'],'skull'),'varkhun':(['neck0','neck1','neck2','neck3','skull'],'skull'),'dragon_de_jade':(['cou_1','cou_2','cou_3','tete'],'tete')}
def gaze(o,target,w,limit=75):
    """target(t) in the world, w(t) 0..1."""
    def e(s,T,Q,P):
        c,t=NECK.get(s.name) or ([s.sk.names[s.sk.roles['head']]],s.sk.names[s.sk.roles['head']]); return M.aim(s.sk,Q,P,c,t,np.array([target(x) for x in T],float),np.array([w(x) for x in T]),limit=limit)
    o.edits.append(e); return o
# ------------------------------------------------------------------ into Blender
MESH={}
def pick(X,i,f): return X[i]*(1-f)+X[i+1]*f
def write(b,T,frames,Q,P,TW=None):
    k=b.sk; TW=np.array([f/S.FPS for f in frames]) if TW is None else TW; u=np.clip((TW-T[0])/(T[1]-T[0]),0,len(T)-1.001); ii=u.astype(int); g=u-ii; g1=g[:,None]; g3=g[:,None,None]; Q=M.nl(Q[ii],Q[ii+1],g3); P=pick(P,ii,g3); sc=pick(b.sc,ii,g3); root=pick(b.root,ii,g1); yq=M.nl(b.yq[ii],b.yq[ii+1],g1); fr=np.array(frames); co=np.empty(len(fr)*2,np.float32); co[0::2]=fr
    def bag(o): ac=bpy.data.actions.new('a'); sl=ac.slots.new('OBJECT','a'); g=ac.layers.new('l').strips.new(type='KEYFRAME').channelbag(sl,ensure=True); ad=o.animation_data_create(); ad.action=ac; ad.action_slot=sl; return g
    def curve(g,path,X):
        for i in range(X.shape[1]): fc=g.fcurves.new(path,index=i); fc.keyframe_points.add(len(fr)); co[1::2]=X[:,i]; fc.keyframe_points.foreach_set('co',co); fc.keyframe_points.foreach_set('interpolation',np.ones(len(fr),np.int32)); fc.update()
    col=bpy.context.collection
    if k.kind=='gecko':
        if k.name not in MESH: w=Z.Wyvern(k.name); MESH[k.name]=[o.data if o else None for o in w.ob]; [bpy.data.objects.remove(o) for o in w.ob if o]
        for i,me in enumerate(MESH[k.name]):
            if me is None: continue
            o=bpy.data.objects.new(k.names[i],me); col.objects.link(o); o.rotation_mode='QUATERNION'; g=bag(o); curve(g,'location',P[:,i]); curve(g,'rotation_quaternion',M.cont(Q[:,i])); curve(g,'scale',sc[:,i][:,[0,2,1]]*b.scale)
        return
    m=k.model; arm=m.arm.copy(); mesh=m.mesh.copy(); mesh.parent=arm
    for md in mesh.modifiers:
        if md.type=='ARMATURE': md.object=arm
    for o in (arm,mesh): col.objects.link(o); o.hide_render=False
    arm.hide_render=True; arm.rotation_mode='QUATERNION'; g=bag(arm); oq=M.cont(yq); op=root; curve(g,'location',op); curve(g,'rotation_quaternion',oq); arm.scale=[b.scale]*3
    q=M.qm(M.qc(oq)[:,None],Q); p=M.qr(M.qc(oq)[:,None],P-op[:,None])/b.scale
    for i in range(k.n):
        r=k.real[i]
        if r<0: lq,lp=q[:,i],p[:,i]
        else: c=M.qc(q[:,r]); lq=M.qm(c,q[:,i]); lp=M.qr(c,p[:,i]-p[:,r])
        c=M.qc(np.broadcast_to(k.lrq[i],lq.shape)); bq=M.cont(M.qn(M.qm(c,lq))); bl=M.qr(c,lp-k.lrp[i]); n=k.names[i]; path='pose.bones["%s"].'%n
        if np.abs(bl).max()>1e-5: curve(g,path+'location',bl)
        if np.abs(np.abs(bq[:,0])-1).max()>1e-7: curve(g,path+'rotation_quaternion',bq)
        if np.abs(sc[:,i]-1).max()>1e-3: curve(g,path+'scale',sc[:,i])
