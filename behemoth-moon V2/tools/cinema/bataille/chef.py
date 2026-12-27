"""The Chief of the Legions, animated by hand. He never hurries; what he does starts in the hips and ends at the tip of the blade."""
import math,numpy as np
import anim as M, pantin as PT
from pantin import Puppet,Track,pchip,unit,ypr,walk_plants
SC=1.35
def lag(f,T,d): return f(np.asarray(T,float)-d)
def still(T,seed=0.,a=1.):
    """Breath and weight: he is never a statue."""
    T=np.asarray(T,float); return np.stack([.010*np.sin(T*.9+seed),.006*np.sin(T*1.3+seed*2),.013*np.sin(T*1.7+seed)],1)*a
# keys: t, hand in the frame of the chest (x left, -y front, z up from the ground), direction of the blade in the body frame
TRAIL=((-1.02,.10,1.92),(-.52,.76,-.47)); GARDE=((-.98,-.10,1.96),(-.34,-.80,-.52))
class Chief:
    """Collects strokes, steps and looks, then gives a Puppet."""
    def __init__(s,path,yaw,feet,look=None): s.path=path; s.yaw=yaw; s.feet=feet; s.z0=1.; s.h=[]; s.d=[]; s.bodyk=[]; s.look=look or [(-9,0,0,0)]; s.lh=[]; s.join=[(-9,0.),(-8,0.)]; s.aim=None
    def key(s,t,hand,blade,body=(0,0,0,0,0,0)):
        """body: hips yaw, chest yaw, pitch, roll, sink, forward."""
        s.h.append((t,*hand)); s.d.append((t,*unit(np.array(blade,float)))); s.bodyk.append((t,*body)); return s
    def left(s,t,hand,elbow=None): s.lh.append((t,*hand)); return s
    def make(s,soft=.05):
        H=Track(s.h); D=Track(s.d); B=pchip([(s.bodyk[0][0]-1,*s.bodyk[0][1:])]+s.bodyk+[(s.bodyk[-1][0]+1,*s.bodyk[-1][1:])]); LK=pchip(s.look+[(s.look[-1][0]+9,*s.look[-1][1:])]); J=pchip(s.join+[(s.join[-1][0]+9,s.join[-1][1])]); LH=Track(s.lh or [(-1,1.0,-.02,1.80),(9,1.0,-.02,1.80)])
        plants=s.feet; ev=sorted([(p[0],d) for d in 'RL' for p in plants[d]])
        def ctrl(T):
            T=np.asarray(T,float); n=len(T); dt=(T[1]-T[0]) if n>1 else 1/60.; G=lambda x,sec:M.gauss(x,sec/dt) if n>3 else x
            b=G(B(T),soft); early=G(B(T+.10),soft); pos=np.asarray(s.path(T))[:,:2]; yaw=np.asarray(s.yaw(T),float).reshape(n)
            # the weight goes over the foot that stands; it drops as each step lands
            wx=np.zeros(n); dz=np.zeros(n); nod=np.zeros(n)
            a=np.radians(yaw)
            for i,(t,d) in enumerate(ev):
                nxt=ev[i+1][0] if i+1<len(ev) else t+1.2; prev=ev[i-1][0] if i else t-1.2; q=[p for p in plants[d] if p[0]==t][0]; before=[p for p in plants[d] if p[0]<t]; mv=min(1.,math.hypot(q[1]-before[-1][1],q[2]-before[-1][2])/.6) if before else 0.; sg=1 if d=='L' else -1; c=t+.16; w=np.exp(-.5*((T-c-.14)/.26)**2); wx+=sg*.105*w*mv; u=T-t; dz-=np.where(u>-.05,.075*np.exp(-np.maximum(u,0)*5.5)*np.sin(np.clip((u+.05)*11,0,math.pi)),0)*mv; nod+=np.where(u>0,2.2*np.exp(-u*6)*np.sin(np.clip(u*14,0,math.pi)),0)*mv
            wx=G(wx,.07); dz=G(dz,.02); br=still(T)
            hips=np.stack([wx,-b[:,5]*1.,dz-b[:,4]-.035],1)+br*.6; twist=8.*np.gradient(G(wx,.05))/dt*.35
            hipsR=np.stack([early[:,0]+twist,b[:,2]*.28,b[:,3]*.35-wx*14],1); chest=np.stack([b[:,1]-twist*1.5,b[:,2]*.72+nod+1.5*np.sin(T*1.7),b[:,3]*.65+wx*10],1); look=LK(T); look=np.stack([look[:,0]+hipsR[:,0]*.35,look[:,1]+nod*.5,look[:,2]],1)
            hr=H(T)+br*.7; dr=unit(D(T-.045)); 
            hr[:,2]+=lag(lambda q:np.interp(q,T,dz),T,.09)*.8; j=J(T)[:,0:1]; hl=LH(T)+br*.8+np.stack([0*T,-twist*.006,0*T],1); 
            C=dict(pos=pos,yaw=yaw,hips=hips,hipsR=hipsR,chest=chest,look=look,handR=hr,handL=hl)
            if s.aim:       # the left arm reaches for the prey, a little bent, the shoulder behind it
                w=s.aim[1](T)[:,0:1]; tg=np.asarray(s.aim[0](T),float); r=np.stack([pos[:,0],pos[:,1],np.full(n,s.z0)],1); b_=M.qr(M.qc(M.qaxis((0,0,1),a)),tg-r)/SC; sh=np.array([.72,-.10,2.92])+hips*.8; dv=unit(b_-sh); C['handL']=hl*(1-w)+(sh+dv*1.10)*w; C['chestfixL']=1-w[:,0]
            C['gripR']=PT.sword(T,hr,dr,wide=(0,0,1.)) if n>3 else None; C['join']=j; C['bladeR']=dr; return C
        class P(Puppet):
            def solve(q,T,G):
                return super().solve(T,G)
        p=P('chef_des_legions',ctrl,s.feet,SC,swing=.56); p.lift=.17; return p
def strokes(c,t):
    """Three strokes that are one movement: up from the ground, back across, then down. t: when the first one starts."""
    k=c.key
    k(t-.9,(-1.02,.12,1.92),(-.50,.74,-.47),(-6,-8,2,0,0,0)); k(t-.35,(-1.06,.22,1.96),(-.40,.80,-.45),(-12,-16,4,-2,.05,0))
    k(t+.12,(-1.02,.10,2.02),(-.72,.50,-.36),(-14,-20,7,-3,.09,.02)); k(t+.34,(-.80,-.52,2.18),(-.80,-.62,-.12),(-2,-4,8,-2,.08,.07)); k(t+.47,(-.30,-.98,2.40),(-.05,-1.,.06),(12,12,7,2,.05,.12)); k(t+.60,(.22,-.92,2.68),(.80,-.62,.26),(22,24,4,4,.02,.13)); k(t+.84,(.50,-.62,2.92),(.94,.12,.42),(27,32,0,5,0,.10)); k(t+1.18,(.52,-.52,2.94),(.80,.50,.40),(27,33,-1,4,.01,.06))
    k(t+1.50,(.50,-.52,2.84),(.88,.40,.26),(25,32,2,3,.05,.05)); k(t+1.72,(.34,-.84,2.62),(.86,-.50,.08),(14,18,6,1,.08,.09)); k(t+1.85,(-.12,-1.06,2.50),(.12,-1.,.0),(0,0,8,-1,.08,.14)); k(t+1.98,(-.66,-.88,2.46),(-.76,-.65,-.02),(-14,-16,7,-3,.06,.15)); k(t+2.24,(-1.08,-.30,2.48),(-.97,.20,.10),(-22,-28,3,-4,.03,.11)); k(t+2.58,(-1.06,-.06,2.66),(-.72,.62,.36),(-20,-27,0,-3,.0,.06))
    k(t+2.98,(-.78,-.20,3.32),(-.30,.62,.74),(-12,-16,-5,-1,-.01,.0)); k(t+3.34,(-.40,-.30,3.74),(-.06,.62,.80),(-5,-7,-10,0,-.02,-.05)); k(t+3.62,(-.34,-.34,3.80),(-.02,.56,.86),(-3,-4,-12,0,-.02,-.06))
    k(t+3.84,(-.30,-.62,3.62),(.0,-.10,1.),(-2,-2,-4,0,.02,.02)); k(t+3.95,(-.26,-1.04,2.98),(.0,-.90,.44),(0,0,10,0,.12,.14)); k(t+4.03,(-.26,-1.08,2.30),(.0,-.94,-.34),(1,2,20,0,.22,.20)); k(t+4.16,(-.28,-1.02,2.06),(.0,-.90,-.44),(1,2,23,0,.27,.22)); k(t+4.65,(-.32,-1.0,2.04),(-.02,-.90,-.43),(1,2,22,0,.26,.21))
    k(t+5.25,(-.74,-.62,2.02),(-.26,-.84,-.48),(-1,-1,10,0,.12,.10)); k(t+5.95,GARDE[0],GARDE[1],(-4,-5,2,0,.02,.0)); k(t+7.5,GARDE[0],GARDE[1],(-4,-5,1,0,.01,0))
    c.left(t-1.5,(1.04,-.04,1.80)); c.left(t+.2,(1.08,-.24,1.90)); c.left(t+.62,(1.02,.26,1.96)); c.left(t+1.2,(1.0,.22,1.92)); c.left(t+1.88,(1.06,-.20,1.98)); c.left(t+2.4,(1.0,-.36,2.06)); c.left(t+3.0,(.62,-.50,2.7)); c.left(t+3.45,(.10,-.32,3.46)); c.left(t+3.64,(.02,-.30,3.60)); c.left(t+3.86,(-.02,-.50,3.62)); c.left(t+4.02,(.0,-.86,2.72)); c.left(t+4.2,(.02,-.82,2.40)); c.left(t+4.65,(.06,-.80,2.36)); c.left(t+5.3,(.80,-.44,2.02)); c.left(t+6.,(1.04,-.08,1.80)); c.left(t+8,(1.04,-.04,1.80))
    return dict(up=t+.47,back=t+1.85,down=t+4.03)

def plant_sword(c,t):
    """The blade goes into the ground beside him, and stays there under his hand."""
    k=c.key; k(t-1.15,GARDE[0],GARDE[1],(-4,-5,1,0,.01,0)); k(t-.62,(-.90,-.40,2.75),(-.16,-.62,-.77),(-3,-4,-2,0,-.01,0)); k(t-.30,(-.84,-.52,3.22),(-.03,-.14,-1.),(-3,-4,-4,0,-.02,0)); k(t-.14,(-.84,-.54,3.10),(-.01,-.05,-1.),(-3,-3,-1,0,.0,.0)); k(t,(-.84,-.58,2.42),(.0,.0,-1.),(-2,-2,9,0,.10,.05)); k(t+.10,(-.84,-.58,2.33),(.0,.02,-1.),(-2,-2,11,0,.12,.05)); k(t+.7,(-.84,-.56,2.34),(.0,.02,-1.),(-4,-8,3,0,.03,.02)); return t
def beast(t0,t1,target,opened):
    """The dragon leaves the shoulder, goes down over the chest and the belly, up the forearm, and closes on the fist: the hand is in its neck. target(T)->(n,3) world; opened(T)->0..1."""
    sg=None
    def e(s,T,Q,P):
        k=s.sk; n=len(T); d,mc,h,eb=k.idx['dragon'],k.idx['machoire'],k.idx['main_g'],k.idx['avant_bras_g']; sc=s.scale; dt=T[1]-T[0]; tq=M.qm(Q[:,k.idx['torse']],M.qc(np.broadcast_to(k.rq[k.idx['torse']],(n,4)))); tp=P[:,k.idx['torse']]; bod=lambda p:tp+M.qr(tq,np.broadcast_to((np.asarray(p,float)-k.rp[k.idx['torse']])*sc,(n,3))); up=np.array([0,0,1.])
        H,E=P[:,h],P[:,eb]; arm=unit(H-E); tg=np.asarray(target(T),float); f1=unit(tg-H); wr=H+f1*.02*sc       # where the nape sits
        # way of the nape: shoulder, chest, belly, elbow, forearm, fist
        c0=PT.NAPE; W=[bod(c0),bod((.55,-.50,3.42)),bod((-.05,-.80,3.12)),bod((-.52,-.78,2.72)),bod((-.18,-.86,2.30)),bod((.42,-.86,2.12)),E+np.array([0,0,-.10])*sc+unit(np.cross(arm,up))*.0,E*.45+H*.55+up*.16*sc,wr]; KT=[0,.14,.30,.45,.58,.70,.82,.92,1.]
        w=np.clip((T-t0)/(t1-t0),0,1); w=.75*w+.25*w*w*(3-2*w); g=np.zeros((n,3))
        for i in range(n):
            if w[i]<=0: g[i]=W[0][i]
            elif w[i]>=1: g[i]=W[-1][i]
            else: g[i]=M.Curve([(a,*W[j][i]) for j,a in enumerate(KT)])(np.array([w[i]]))[0]
        g=M.gauss(g,.03/dt); v=np.gradient(g-0*g,axis=0)/dt; on=M.sm(t0-.35,t0+.05,T)[:,None]; lk=M.sm(t1-.22,t1+.05,T)[:,None]
        q0=M.qm(M.qm(Q[:,d],M.qc(np.broadcast_to(k.rq[d],(n,4)))),np.broadcast_to(np.array([1.,0,0,0]),(n,4))); f0=M.qr(q0,np.broadcast_to(PT.HF,(n,3))); u0=M.qr(q0,np.broadcast_to(PT.HU,(n,3)))
        sp=np.linalg.norm(v,axis=1,keepdims=True); fv=np.where(sp>.15,v/(sp+1e-6),f1); out=unit((g-tp)*np.array([1,1,.15])); f=unit(M.gauss(unit(f0)*(1-on)+(fv*(1-lk)+f1*lk)*on,.05/dt)); u=unit(M.gauss(u0*(1-on)+((out*.8+up*.45)*(1-lk)+up*lk)*on,.06/dt)); q=PT.head_quat(f,u); p=g-M.qr(q,np.broadcast_to((PT.NAPE-k.rp[d])*sc,(n,3)))
        a=np.radians(np.asarray(opened(T),float)*31.); hinge=M.qaxis(PT.HL,a if np.dot(M.qr(M.qaxis(PT.HL,np.array([.3])),PT.HF[None])[0],PT.HU)<0 else -a); Q[:,d]=M.qm(q,np.broadcast_to(k.rq[d],(n,4))); P[:,d]=p; Q[:,mc]=M.qm(M.qm(q,hinge),np.broadcast_to(k.rq[mc],(n,4))); P[:,mc]=p+M.qr(q,np.broadcast_to((k.rp[mc]-k.rp[d])*sc,(n,3))); s.hq,s.hp,s.ht=q,p,T; return Q,P
    return e
def throat(p,t):
    """Place of the fire and its way: the back of the open mouth, along the muzzle."""
    f=np.clip((t-p.ht[0])/(p.ht[1]-p.ht[0]),0,len(p.ht)-1.001); i=int(f); q=M.nl(p.hq[i],p.hq[i+1],f-i); o=p.hp[i]*(1-f+i)+p.hp[i+1]*(f-i); k=p.sk; at=lambda r:o+M.qr(q,(np.asarray(r)-k.rp[k.idx['dragon']])*p.scale); v=M.qr(q,PT.HF); return at(PT.GORGE),v,at(PT.GORGE+PT.HF*.42)
