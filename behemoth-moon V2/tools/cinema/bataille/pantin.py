"""A body animated by hand, without the clips of the mod: planted feet, hips that lead, a chest that follows, arms and a blade on smooth arcs.
Body frame: origin on the ground under him, -y forward, +x to his left, in units of the model."""
import math,numpy as np
import anim as M
from vivants import Being
qm,qr,qc,qn=M.qm,M.qr,M.qc,M.qn
def ypr(a):
    """yaw, pitch (forward), roll (to his left), degrees (n,3)."""
    a=np.radians(np.asarray(a,float)); return qm(qm(M.qaxis((0,0,1),a[:,0]),M.qaxis((1,0,0),a[:,1])),M.qaxis((0,1,0),a[:,2]))
def unit(v): return v/(np.linalg.norm(v,axis=-1,keepdims=True)+1e-9)
def frame(f,u):
    """Turns whose columns are: x=side, y=back, z=up, for a thing that looks along f with u up."""
    f=unit(np.asarray(f,float)); y=-f; x=unit(np.cross(y,u)); z=np.cross(x,y); return M.from_m(np.stack([x,y,z],-1))
class Track:
    """Smooth through its keys [(t,*v)]; ends are flat."""
    def __init__(s,keys): K=[tuple(map(float,k)) for k in keys]; s.c=M.Curve([(K[0][0]-1.,*K[0][1:])]+K+[(K[-1][0]+1.,*K[-1][1:])]); s.a,s.b=K[0][0]-1,K[-1][0]+1
    def __call__(s,T): return s.c(np.clip(np.asarray(T,float),s.a,s.b))
def pchip(keys):
    """Through the keys without ever overshooting them: for weights and small angles."""
    K=np.array(keys,float); t,y=K[:,0],K[:,1:]; h=np.diff(t)[:,None]; d=np.diff(y,axis=0)/h; m=np.zeros_like(y)
    for i in range(1,len(t)-1): a,b=d[i-1],d[i]; w1,w2=2*h[i]+h[i-1],h[i]+2*h[i-1]; ok=a*b>0; m[i]=np.where(ok,(w1+w2)/(w1/np.where(ok,a,1)+w2/np.where(ok,b,1)),0)
    def f(T):
        T=np.clip(np.atleast_1d(np.asarray(T,float)),t[0],t[-1]); i=np.clip(np.searchsorted(t,T,side='right')-1,0,len(t)-2); H=h[i]; u=((T-t[i])[:,None])/H; return y[i]*(1+2*u)*(1-u)**2+m[i]*H*u*(1-u)**2+y[i+1]*u*u*(3-2*u)+m[i+1]*H*u*u*(u-1)
    return f
def walk_plants(path,yaw,t0,t1,per=1.5,wide=.34,stance=.62,first='L',lead=.10):
    """Where and when the feet land for a walk along path(T): {'R':[(t_land,x,y,yaw)],...}, in world units."""
    out={'R':[],'L':[]}; k=0; t=t0
    while t<=t1:
        d=first if k%2==0 else ('R' if first=='L' else 'L'); tm=t+stance*per*.5-lead; p=np.asarray(path(np.array([tm])))[0]; a=math.radians(float(yaw(np.array([tm]))[0])); s=1 if d=='L' else -1; out[d].append((t,p[0]+math.cos(a)*wide*s,p[1]+math.sin(a)*wide*s,math.degrees(a)+s*7.)); t+=per/2; k+=1
    return out
class Puppet(Being):
    """ctrl(T) gives the arrays that hold the strings. feet: plants in the world, {'R':[(t,x,y,yaw[,swing])],'L':[...]}."""
    def __init__(s,name,ctrl,feet,scale=1.35,swing=.52):
        super().__init__(name,(0,0),scale=scale,seed=1); s.ctrl=ctrl; s.feet=feet; s.swing=swing; k=s.sk; s.xy=lambda T:np.asarray(ctrl(np.atleast_1d(np.asarray(T,float)))['pos'])[:,:2]; s.path=s.xy; s.always=s.keep=True; s.lift=.20
        if name=='chef_des_legions' and not any(k.names[c[0][0]].startswith('etendard') for c in k.chains): k.chains=[c if not k.names[c[0][0]].startswith('cape') else (c[0],9.5,4.2,.62,1.) for c in k.chains]+[([k.idx['etendard_%d'%i] for i in range(7)],12.,5.5,.6,1.)]
        s.B={b:np.array(M.branch(k,k.idx[b])) for b in ('bassin','abdomen','torse','dos','cou','heaume','clavicule_d','bras_d','avant_bras_d','main_d','clavicule_g','bras_g','avant_bras_g','main_g','cuisse_d','tibia_d','pied_d','cuisse_g','tibia_g','pied_g') if b in k.idx}
    def rot(s,Q,P,b,q,c=None):
        B=s.B[b]; c=P[:,s.sk.idx[b]].copy() if c is None else c; P[:,B]=c[:,None]+qr(q[:,None],P[:,B]-c[:,None]); Q[:,B]=qm(q[:,None],Q[:,B])
    def limb(s,Q,P,a,b,c,tgt,pole):
        """Two bones: a (root), b (elbow or knee), c (end) goes to tgt; the joint points to pole."""
        k=s.sk; A,Bk,C=k.idx[a],k.idx[b],k.idx[c]; H,K,E=P[:,A].copy(),P[:,Bk].copy(),P[:,C].copy(); l1=np.linalg.norm(K-H,axis=1); l2=np.linalg.norm(E-K,axis=1); d=tgt-H; L=np.linalg.norm(d,axis=1); lim=(l1+l2); m=lim*(1-M.softplus((lim*.985-L)/lim,40.)); m=np.maximum(m,np.abs(l1-l2)+.12); dr=unit(d); x=(l1**2-l2**2+m**2)/(2*m); y=np.sqrt(np.maximum(l1**2-x**2,1e-6)); p=np.broadcast_to(np.asarray(pole,float),d.shape); p=p-dr*(p*dr).sum(1,keepdims=True)
        if a.startswith('bras') and len(d)>9: p=M.gauss(p,5.); p=p-dr*(p*dr).sum(1,keepdims=True); p=M.gauss(unit(p),4.); p=p-dr*(p*dr).sum(1,keepdims=True)
        p=unit(p); K1=H+dr*x[:,None]+p*y[:,None]; E1=H+dr*m[:,None]
        s.rot(Q,P,a,M.qmin(K-H,K1-H)); s.rot(Q,P,b,M.qmin(P[:,C]-P[:,Bk],E1-P[:,Bk])); return E1
    def foot(s,d,T,G):
        """Place, turn and pitch of a foot in the world."""
        K=sorted(s.feet[d]); n=len(T); pos=np.zeros((n,3)); yaw=np.zeros(n); pit=np.zeros(n); g=lambda p:float(G(np.array([p[1]]),np.array([p[2]]))[0]); 
        for i,q in enumerate(K):
            t=q[0]; nx=K[i+1] if i+1<len(K) else None; on=(T>=t) if i else np.ones(n,bool); pos[on]=(q[1],q[2],g(q)); yaw[on]=q[3]; pit[on]=0
            if i:
                p=K[i-1]; sw=q[4] if len(q)>4 else s.swing; sw=min(sw,t-p[0]-.02); a=(T>=t-sw)&(T<t); u=(T[a]-(t-sw))/sw; e=u*u*u*(u*(6*u-15)+10); D=math.hypot(q[1]-p[1],q[2]-p[2]); h=s.lift*s.scale*min(1.,.25+D/(1.1*s.scale)); 
                if D<.03 and abs(q[3]-p[3])<2: continue
                up=np.sin(math.pi*np.minimum(1,u*1.03))**1.15*(1-.35*u); g0,g1=g(p),g(q); pos[a]=np.stack([p[1]+(q[1]-p[1])*e,p[2]+(q[2]-p[2])*e,g0+(g1-g0)*e+h*up],1); yaw[a]=p[3]+(q[3]-p[3])*e; pit[a]=34*np.sin(math.pi*np.minimum(1,u*2.1))*(u<.476)*min(1,D/s.scale)-15*M.sm(.5,.92,u)*min(1,D/s.scale); b=(T>=t)&(T<t+.12); pit[b]=-15*(1-M.sm(0,.12,T[b]-t))*min(1,D/s.scale); c=(T>=t-sw-.16)&(T<t-sw); pit[c]=0
        return pos,yaw,M.gauss(pit,1.2)
    def solve(s,T,G):
        k=s.sk; n=len(T); C=s.ctrl(T); z=np.zeros((n,3)); sc=s.scale; Q=np.broadcast_to(k.rq,(n,)+k.rq.shape).copy(); P=np.broadcast_to(k.rp,(n,)+k.rp.shape).copy(); yaw=np.asarray(C['yaw'],float).reshape(n); yq=M.qaxis((0,0,1),np.radians(yaw)); xy=np.asarray(C['pos'])[:,:2]; gz=M.gauss(G(xy[:,0],xy[:,1]),8.); root=np.stack([xy[:,0],xy[:,1],gz],1); inv=qc(yq); loc=lambda W:qr(inv,W-root)/sc
        # feet first: the hips are carried by them
        F={d:s.foot(d,T,G) for d in 'RL'}; ank=k.rp[k.idx['pied_d']][2]; L={}
        for d in 'RL': p,fy,fp=F[d]; L[d]=(loc(p),fy-yaw,fp)
        hp=np.asarray(C.get('hips',z),float).copy(); hr=np.asarray(C.get('hipsR',z),float)
        for d,b in (('R','cuisse_d'),('L','cuisse_g')):      # never further than the legs reach
            hj=k.rp[k.idx[b]]+hp; a=L[d][0]+np.array([0,0,ank]); r=np.hypot(a[:,0]-hj[:,0],a[:,1]-hj[:,1]); mx=np.sqrt(np.maximum(1.66**2-r**2,.3)); over=hj[:,2]-a[:,2]-mx; hp[:,2]-=M.gauss(M.softplus(over,18.),4.)*(over>-.4)
        P+=hp[:,None]; hq=ypr(hr); s.rot(Q,P,'bassin',hq)
        ch=np.asarray(C.get('chest',z),float); q3=ypr(ch/3.); 
        for b in ('abdomen','torse','dos'): h=qm(Q[:,k.idx['bassin']],qc(np.broadcast_to(k.rq[k.idx['bassin']],(n,4)))); s.rot(Q,P,b,qm(qm(h,q3),qc(h)))
        # the look: where the face points, in the body frame
        lk=np.asarray(C.get('look',z),float); ht=ypr(lk); hc=qm(Q[:,k.idx['heaume']],qc(np.broadcast_to(k.rq[k.idx['heaume']],(n,4)))); dl=qm(ht,qc(hc)); s.rot(Q,P,'cou',M.qpow(dl,np.full((n,1),.45))); hc=qm(Q[:,k.idx['heaume']],qc(np.broadcast_to(k.rq[k.idx['heaume']],(n,4)))); s.rot(Q,P,'heaume',qm(ht,qc(hc)))
        cq=qm(Q[:,k.idx['dos']],qc(np.broadcast_to(k.rq[k.idx['dos']],(n,4)))); cp=P[:,k.idx['dos']].copy(); s.chest=(cq,cp)
        def arm(side,D):
            h=np.asarray(C['hand'+side],float); base=k.rp[k.idx['dos']]; w=np.asarray(C.get('chestfix'+side,np.ones(n)),float).reshape(n,1); a=cp+qr(cq,h-base); tgt=a*w+h*(1-w); up=np.clip((tgt[:,2]-3.0)/1.2,0,1)*14; sg=-1 if side=='R' else 1; s.rot(Q,P,'clavicule_'+D,M.qaxis((0,1,0),-np.radians(up)*sg)); hi=M.sm(2.2,3.2,tgt[:,2]-cp[:,2]+base[2])[:,None]; cx=M.sm(.35,-.35,tgt[:,0]*sg)[:,None] if False else M.sm(-.45,.25,-(qr(qc(cq),tgt-cp)[:,0]*sg))[:,None]; pole=np.asarray(C.get('elbow'+side,np.array([.75*sg,.55,-.45])*(1-hi)*(1-cx)+np.array([.62*sg,-.80,.05])*hi+np.array([.55*sg,-.25,-.85])*cx*(1-hi)),float); pole=M.gauss(pole,.13/(T[1]-T[0])); s.limb(Q,P,'bras_'+D,'avant_bras_'+D,'main_'+D,tgt,qr(cq,pole))
            g=C.get('grip'+side)
            if g is not None:
                i=k.idx['main_'+D]; dq=qm(qm(np.asarray(g),np.broadcast_to(k.rq[i],(n,4))),qc(Q[:,i])); dq=dq*np.where(dq[:,:1]<0,-1,1)
                ax=unit(P[:,i]-P[:,k.idx['avant_bras_'+D]]); tw=(dq[:,1:]*ax).sum(1); th=2*np.arctan2(tw,dq[:,0]); th=(th+math.pi)%(2*math.pi)-math.pi; tq=np.concatenate([np.cos(th*.25)[:,None],np.sin(th*.25)[:,None]*ax],1); s.rot(Q,P,'avant_bras_'+D,tq); s.rot(Q,P,'main_'+D,qm(qm(np.asarray(g),np.broadcast_to(k.rq[i],(n,4))),qc(Q[:,i])))
        for side,D in (('R','d'),('L','g')):
            if 'hand'+side in C: arm(side,D)
        for d,D in (('R','d'),('L','g')):
            p,fy,fp=L[d]; fa=np.radians(fy); f=np.stack([np.sin(fa),-np.cos(fa),0*fa],1); pr=np.radians(fp); toe=np.maximum(np.sin(pr),0)*.22; heel=np.maximum(-np.sin(pr),0)*.10; tgt=p+np.array([0,0,ank])+np.stack([0*fa,0*fa,toe+heel],1)+f*(np.maximum(np.sin(pr),0)*.05)[:,None]; sg=-1 if d=='R' else 1; hf=qr(hq,np.broadcast_to(np.array([0.,-1,0]),(n,3))); pole=f*.7+hf*.5+np.array([.10*sg,0,.05]); s.limb(Q,P,'cuisse_'+D,'tibia_'+D,'pied_'+D,tgt,pole); i=k.idx['pied_'+D]; w=qm(M.qaxis((0,0,1),fa),M.qaxis((1,0,0),pr)); s.rot(Q,P,'pied_'+D,qm(qm(w,np.broadcast_to(k.rq[i],(n,4))),qc(Q[:,i])))
        P=root[:,None]+qr(yq[:,None],P*sc); Q=qm(yq[:,None],Q); s.root,s.yq=root,yq; s.sc=np.ones((n,len(k.names),3))
        for e in s.edits: r=e(s,T,Q,P); Q,P=r if r is not None else (Q,P)
        if k.chains: Q,P=M.follow(k,Q,P,T,s.root,s.amount)
        s.late=(Q,P); return Q,P
# ------------------------------------------------------------------ the blade
def sword(T,hand,dir_,wide=(1.,0,0),length=3.5,flip=0.):
    """Turns of the grip so that the blade (rest: -y, its breadth along `wide`) points along dir_ and cuts with its edge. hand, dir_: (n,3) in the body frame."""
    d=unit(M.gauss(dir_,1.5)); dt=T[1]-T[0]; tip=hand+d*length; v=M.gauss(np.gradient(tip,axis=0)/dt,2.); n=len(T)
    u=np.zeros((n,3)); r=np.cross(d[0],(0,0,1.)); r=r if np.linalg.norm(r)>.2 else np.array([1.,0,0]); u[0]=unit(r-d[0]*(r@d[0]))
    for i in range(1,n): q=M.qmin(d[i-1],d[i]); w=qr(q,u[i-1]); u[i]=unit(w-d[i]*(w@d[i]))
    w=np.cross(d,u); e=v-d*(v*d).sum(1,keepdims=True); sp=np.linalg.norm(e,axis=1); th=np.arctan2((e*w).sum(1),(e*u).sum(1)); e0=np.array([0,0,1.])-d*d[:,2:3]; b_=np.array([1.,0,0])-d*d[:,0:1]; k0=M.sm(.97,.80,np.abs(d[:,2]))[:,None]; e0=unit(unit(e0)*k0+unit(b_)*(1-k0)); t0_=np.arctan2((e0*w).sum(1),(e0*u).sum(1)); c,s_=np.cos(2*th),np.sin(2*th); W=(sp/12)**2*M.sm(1.2,3.,sp); f=.10/dt; pr=.02     # a blade at rest keeps its edge down: it never turns by itself
    c,s_=M.gauss(c*W+np.cos(2*t0_)*pr,f),M.gauss(s_*W+np.sin(2*t0_)*pr,f); th=.5*np.unwrap(np.arctan2(s_,c)); th=M.gauss(th,.04/dt)+flip
    e=u*np.cos(th)[:,None]+w*np.sin(th)[:,None]; x0=np.array(wide,float); y0=np.array([0.,1,0]); z0=np.cross(x0,y0); R0=np.stack([x0,y0,z0],-1); R=np.stack([e,-d,np.cross(e,-d)],-1); return M.cont(M.from_m(R@R0.T))
# ------------------------------------------------------------------ the head of the dragon (axes read on the mesh)
HF=np.array([.80,-.53,-.28]); HF/=np.linalg.norm(HF); HL=np.array([.54,.84,-.05]); HL-=HF*(HL@HF); HL/=np.linalg.norm(HL); HU=np.cross(HF,HL); HU=HU if HU[2]>0 else -HU
NAPE=np.array([.94,-.05,3.2])-HF*.30-HU*.10; GORGE=np.array([1.00,-.20,2.985])
def head_quat(f,u):
    """World turn of the head (from rest) that sends its muzzle along f, its crown towards u."""
    f=unit(np.asarray(f,float)); u=np.broadcast_to(np.asarray(u,float),f.shape); u=unit(u-f*(u*f).sum(-1,keepdims=True)); l=np.cross(u,f); R0=np.stack([HF,HU,np.cross(HU,HF)],-1); R=np.stack([f,u,l],-1); return M.cont(M.from_m(R@R0.T))
