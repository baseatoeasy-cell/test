"""Three shots taken up again after the third draft: the jade dragon that brings a drake down, Varkhun who bites, the Chief who sweeps."""
import math,numpy as np
import anim as M, vivants as V, magie as X, pantin as PT, chef as CH
from plateau import wob,k01,front,ramp,wramp
from vivants import Being,Flier,gaze,jaw
import plans as Q, campagne as K
from plans import C,face,zone,lens,L0,fires,flash,sparks,clear,flat,drake,jade,spit,after_fire,ruin
from ciel import VK,AR,MA,LK
from geants import box,field
def limp(o,w,chains,grav=14.,whip=.55,lag=.035,stiff=1.):
    """What hangs, hangs: each link turns towards the ground, late, and is thrown about by what holds it."""
    def e(s,T,Q_,P):
        dt=T[1]-T[0]; a=M.gauss(np.gradient(np.gradient(s.root,axis=0),axis=0)/dt**2,.07/dt); g=np.array([0,0,-grav])-np.clip(a,-60,60)*whip; W=np.array([w(t) for t in T]); ix=s.sk.idx
        for c in chains:
            c=[q for q in c if q in ix]
            for i,(b,ch) in enumerate(zip(c[:-1],c[1:])):
                gl=np.stack([np.interp(T-lag*(i+1),T,g[:,k]) for k in range(3)],1); gl/=np.linalg.norm(gl,axis=1,keepdims=True); d=P[:,ix[ch]]-P[:,ix[b]]; d=d/(np.linalg.norm(d,axis=1,keepdims=True)+1e-9); ax=np.cross(d,gl); sn=np.linalg.norm(ax,axis=1); an=np.degrees(np.arctan2(sn,(d*gl).sum(1))); ax=ax/(sn[:,None]+1e-6); an=np.minimum(an,62.) if i else np.minimum(an,48.)
                M.turn(s.sk,Q_,P,b,ax,an*W*(.55+.45*min(1,i/2))*stiff)
        return Q_,P
    o.edits.append(e); return o
def shake(o,A,bones,lag=.03,roll=.0):
    """The neck that swings what it holds. A(t): degrees to his left."""
    def e(s,T,Q_,P):
        z=np.tile([0,0,1.],(len(T),1)); f=M.qr(s.yq,np.broadcast_to(s.sk.fwd,(len(T),3)))
        for i,b in enumerate(bones):
            a=np.array([A(t-lag*i) for t in T])/len(bones); M.turn(s.sk,Q_,P,b,z,a); M.turn(s.sk,Q_,P,b,f,a*roll)
        return Q_,P
    o.edits.append(e); return o
def lift(o,A,bones):
    """The neck goes up (degrees)."""
    def e(s,T,Q_,P):
        side=M.qr(s.yq,np.broadcast_to(np.cross(s.sk.fwd,[0,0,1.]),(len(T),3)))
        for b in bones: M.turn(s.sk,Q_,P,b,side,np.array([A(t) for t in T])/len(bones))
        return Q_,P
    o.edits.append(e); return o
NK=['neck0','neck1','neck2','neck3','skull']
class Prey(Flier):
    """Flies, is caught in the jaws of another, hangs there, and is thrown away."""
    def __init__(s,pred,before,tb,tr,vel,scale,ground,mouth=(0.,2.55,-.62),bank=25.,spin=(0.,0.,0.)): super().__init__('dragon_de_jade',[(-2,0,0,0),(9,0,0,0)],scale,glide=lambda t:k01(tb-.05,tb+.05,t)); s.pred=pred;s.before=before;s.tb=tb;s.tr=tr;s.v0=np.array(vel,float);s.gz=ground;s.mouth=np.array(mouth,float);s.bk0=bank;s.sp=spin;s.always=True
    def solve(s,T,G):
        p=s.pred; Q0,P0=p.solve(T,G); k=p.sk; i=k.idx['skull']; q=M.qm(Q0[:,i],M.qc(np.broadcast_to(k.rq[i],(len(T),4)))); m=P0[:,i]+M.qr(q,np.broadcast_to(s.mouth*p.scale,(len(T),3))); l=M.qr(q,np.broadcast_to([-1.,0,0],(len(T),3))); s.m=(T,m)
        at=lambda t:np.array([np.interp(t,T,m[:,j]) for j in range(3)]); b=C([k_ for k_ in s.before if k_[0]<s.tb-.02]+[(s.tb,*at(s.tb)),(s.tb+.5,*(at(s.tb)))])(np.minimum(T,s.tb)); w=M.sm(s.tb-.10,s.tb,T)[:,None]; pos=b*(1-w)+m*w; r0=at(s.tr); u=np.maximum(T-s.tr,0); fl=r0+s.v0*u[:,None]+np.array([0,0,-1.])*(9.4*u*u)[:,None]; gz=s.gz+.55*s.scale; hit=fl[:,2]<gz; il=int(np.argmax(hit)) if hit.any() else len(T)-1; s.tl=float(T[il]); ul=np.maximum(T-s.tl,0); sl=fl[il,:2]+s.v0[:2]*(1-np.exp(-3.2*ul))[:,None]/3.2*.62; fl[il:,:2]=sl[il:]; fl[il:,2]=gz+.9*s.scale*np.abs(np.sin(np.clip(ul[il:]/.34,0,1)*math.pi))*.55; pos=np.where((T>=s.tr)[:,None],fl,pos); s.c=lambda t:np.stack([np.interp(t,T,pos[:,j]) for j in range(3)],1)
        hd=np.unwrap(np.arctan2(l[:,1],l[:,0])); pt=np.arcsin(np.clip(l[:,2],-1,1)); jr=int(np.argmin(abs(T-s.tr))); hd=np.where(T>=s.tr,hd[jr]+np.radians(s.sp[0])*np.minimum(u,s.tl-s.tr+.25),hd); pt=np.where(T>=s.tr,pt[jr]*(1-M.sm(0,s.tl-s.tr,u)),pt); bk=np.where(T>=s.tr,s.bk0+(s.sp[2]-s.bk0)*M.ss(0,s.tl-s.tr+.05,u),s.bk0); W=M.sm(s.tb-.16,s.tb+.06,T); s.ori=lambda t:(math.degrees(np.interp(t,T,hd)),math.degrees(np.interp(t,T,pt)),float(np.interp(t,T,bk)),float(np.interp(t,T,W))); s.ground=lambda t:1. if t>s.tb else 0.
        return super().solve(T,G)
TAIL=['queue_%d'%i for i in range(1,11)]; COU=['poitrail','cou_1','cou_2','cou_3','tete']; AG=['aile_G','poignet_G','doigt_med_G','doigt2_med_G']; AD=['aile_D','poignet_D','doigt_med_D','doigt2_med_D']; PT_=[['arriere_G_haut','arriere_G_bas','arriere_G_pied'],['arriere_D_haut','arriere_D_bas','arriere_D_pied'],['avant_G_haut','avant_G_bas','avant_G_pied'],['avant_D_haut','avant_D_bas','avant_D_pied']]
def p25(S):
    """Varkhun. A dragon of jade stands up to the dark; the dark has jaws. It lands with its prey between its teeth, breaks it, and throws it to them."""
    L=S.L; scar=after_fire(S); y0=29.; x0=front(y0)-1; base=float(L.z(-8,24)); TB=1.30; TI=2.30; TR=4.72; S.smoke=.4; sc=1.28; g=S.g; clear(S,-44,34,-40,64); flat(S,x0-15,x0+15,y0-14,y0+14); base=L0(S,x0,y0); zf=base+1+112*sc/16
    ring=[(TI+.02+q*.32,x0+math.cos(a)*q*14,y0+math.sin(a)*q*14,2.4+2*(1-q)) for q in np.linspace(.55,1,8) for a in np.linspace(0,6.283,int(6+34*q),endpoint=False)]; s2=S.scorch(ring,1.0,tree=False); S.blaze(scar,S.T,.34,hold=60,box=(-30,20,48,66)); k_=(s2[1]>y0+3); S.blaze(tuple(v[k_] for v in s2),S.T,.14,hold=60,flame=.7); zone(S,(-30,30,-20,60,0,26),900); fires(S,[(front(y)-3.4,y) for y in (0,52,64)],2600)
    KV=[(-.9,x0+124,y0+58,base+66),(.1,x0+76,y0+34,base+42),(.8,x0+41,y0+17,base+27),(TB,x0+17.5,y0+7.5,base+20.5),(TB+.35,x0+8.5,y0+5.,base+18.5),(TI-.14,x0,y0+2.6,zf+5),(TI,x0,y0+.3,zf-.4),(TI+.22,x0,y0-.1,zf-.8),(TI+.8,x0,y0-.2,zf-.1)]+[(TI+1.2+.5*q,x0,y0-.2,zf) for q in range(14)]
    v=Flier('varkhun',KV,sc,rate=.8,glide=lambda t:1.,heave=.05); v.ground=lambda t:k01(TI-.25,TI,t); v.do(TB-.74,'bite',0,1.,1.25,fade=.25,out=.4); v.do(TI-.24,'land',1.0,1.1,1.25,fade=.22,out=.45); v.do(TI-.05,'idle',0,1.,loop=True,fade=.4,hold=True); v.L.sort(key=lambda l:l[0]); v.do(TR+.35,'roar',.25,.92,fade=.4,out=.6); v.ori=lambda t:(-164+74*k01(TB+.10,TI,t)+5*k01(TI,TI+1.8,t),-6*(1-k01(TI-.42,TI,t)),0,k01(TB-1.1,TB-.4,t)); v.always=True
    bf=[(-1.2,x0-50,-6,base+9),(-.4,x0-38,6,base+12),(.35,x0-23,17,base+16.),(.95,x0-8.,27.,base+18.6)]; pb=C(bf+[(TB,x0+.5,y0+3.,base+19.5),(9,x0+.5,y0+3.,base+19.5)]); gaze(v,lambda t:np.array([x0-14.,y0-1.,base+18.5]),lambda t:.45*k01(.1,.6,t)*(1-k01(TB+.05,TB+.4,t)),50)
    jaw(v,lambda t:.55*k01(.30,.95,t)-.07*k01(TB-.05,TB+.03,t)+.52*k01(TR-.10,TR-.02,t)-(.48+.52)*k01(TR+.25,TR+.5,t)*(t<TR+99),52); lift(v,lambda t:16*k01(TI+.45,TI+1.1,t)*(1-k01(TR-.1,TR+.4,t)),NK[:4])
    sw=PT.pchip([(-2,0),(TI+.75,0),(TI+1.05,44),(TI+1.40,-48),(TI+1.72,46),(TI+2.02,-34),(TR-.16,52),(TR+.10,-58),(TR+.45,-30),(TR+.9,0),(9,0)]); shake(v,lambda t:float(sw(np.array([t]))[0,0]),NK,.028,.35); V.planted(v,lambda t:k01(TI-.12,TI+.12,t),.4); S.beings.append(v)
    j=Prey(v,bf,TB,TR,(-18.5,-14.,-5.),1.30,base+1.,bank=72.,spin=(-120.,0,-18.)); held=lambda t:k01(TB,TB+.22,t); limp(j,lambda t:held(t)*(1-.55*k01(j.tl-.1,j.tl+.2,t)),[COU,TAIL]+PT_); limp(j,lambda t:.78*held(t)*(1-.15*k01(j.tl-.1,j.tl+.25,t)),[AG,AD],whip=.4); jaw(j,lambda t:k01(.2,.4,t)*(1-.35*k01(TB+.6,TB+1.2,t))); S.beings.append(j)
    aim=lambda t:np.array([x0+34-16*t,y0+14-7*t,base+27-5*t]); S.breath_=None
    def late(S):
        def mouth(t): m=j.where('bouche_fx',t); d=aim(t)-m; return m,d/np.linalg.norm(d)
        S.breath(mouth,.15,TB-.40,rate=1300,speed=56,size=(.3,2.4),life=.42,kind=3,spread=.07); at=lambda t:np.array([np.interp(t,j.m[0],j.m[1][:,q]) for q in range(3)]); p=at(TB); vb=np.array([-1.,-26.,-9.])
        n=420; q=g.normal(size=(n,3))*11; S.sim.add(n,t0=TB+g.random(n)*.06,life=.5+1.1*g.random(n),x=p[0],y=p[1],z=p[2],vx=q[:,0]+vb[0]*.6,vy=q[:,1]+vb[1]*.6,vz=q[:,2]+3,drag=1.2,rise=-4.,s0=.075,s1=.02,a=1.,kind=2,r=1.1,g=9.,b=5.6); flash(S,TB,p[0],p[1]-1,p[2],9,2.0,3)
        for t in np.arange(TB,TR+.05,.018):       # what the jaws let fall
            p=at(t); a=(TI+.7<t<TR); m=5 if not a else 13; q=g.normal(size=(m,3)); w=(at(t+.02)-at(t-.02))/.04; S.sim.add(m,t0=t,life=.6+.8*g.random(m),x=p[0]+q[:,0]*.7,y=p[1]+q[:,1]*.7,z=p[2]-.4,vx=w[0]*.35+q[:,0]*2.6,vy=w[1]*.35+q[:,1]*2.6,vz=w[2]*.5+q[:,2]*2,drag=.7,rise=-6.,s0=.06,s1=.022,a=1.,kind=2,r=.9,g=7.4,b=4.6,ground=base+1)
        S.lamp(lambda t:at(t)+np.array([0,-2.,.4]),lambda t:(52000*math.exp(-(t-TB)*6) if t>=TB else 0.)+(1500*(1-k01(TR,TR+.2,t)) if t>=TB else 0.),(.35,1.,.70),2.); a=j.tl; c=j.c(np.array([a]))[0]; S.dust(a,c[0],c[1],90,22,3.2,(.15,.16,.14),up=5,life=1.3,a=.32,ring=2); sparks(S,a,c[0],c[1],base+1.6,150,12.,(1.2,8.,5.)); S.lamp(lambda t:np.array([c[0],c[1]-1,base+4]),lambda t:0. if t<a else 9000*math.exp(-(t-a)*5),(.4,1.,.7),2.)
        for t in np.arange(a,a+.9,.03): p=j.c(np.array([t]))[0]; S.dust(t,p[0],p[1],6,6,2.2,(.15,.17,.15),up=2.5,life=1.1,a=.26)
        print('proie au sol',round(a,2),c.round(1),flush=True)
    S.late.append(late)
    S.dust(TI,x0,y0,130,52,3.6,(.11,.085,.075),up=1.6,life=.75,a=.24,ring=10); S.dust(TI+.04,x0,y0+9,60,24,3.4,(.12,.09,.08),up=10,life=.9,a=.2,ring=8); n=520; an=g.random(n)*6.28; sp=10+28*g.random(n); S.sim.add(n,t0=TI+g.random(n)*.06,life=.8+1.5*g.random(n),x=x0+np.cos(an)*6,y=y0+np.sin(an)*6,z=base+1.5,vx=np.cos(an)*sp,vy=np.sin(an)*sp,vz=6+16*g.random(n),drag=.9,rise=-5.,s0=.06,s1=.02,a=1.,kind=2,r=10.,g=3.,b=.5,ground=base+1)
    n=90; an=g.random(n)*6.28; S.sim.add(n,t0=TI+g.random(n)*.1,life=.6+.5*g.random(n),x=x0+np.cos(an)*8,y=y0+np.sin(an)*8,z=base+1.6,vx=np.cos(an)*24,vy=np.sin(an)*24,vz=4+7*g.random(n),drag=2.4,rise=2.,s0=.8,s1=3.4,heat=.95,a=.75,kind=0,ground=base+1)
    S.lamp(lambda t:np.array([x0,y0-9,base+4.]),lambda t:0. if t<TI else 70000*math.exp(-(t-TI)*4)+9000*(1+.2*wob(t,3,8)),(1,.36,.08),3.); S.lamp(lambda t:np.array([x0-5,y0-20,base+8.]),lambda t:0. if t<TI+.3 else 11000*k01(TI+.1,TI+.9,t),(1,.46,.24),3.)
    S.lamp(lambda t:np.array([x0-3,y0-19,base+15.]),lambda t:26000*(1-k01(TB+.5,TI-.1,t)),(1,.72,.52),3.)
    drake(S,[(-1,-52,96,base+40),(1,-26,74,base+38),(3,2,58,base+44),(5,34,40,base+48),(7.4,66,26,base+56)],1.2); drake(S,[(-1,70,104,base+52),(2,34,84,base+46),(4,8,72,base+48),(7.4,-34,60,base+54)],1.2); jade(S,[(-1,54,40,base+34),(1.4,34,60,base+40),(3.4,20,86,base+50),(7.4,-10,130,base+66)],1.15)
    S.dark=lambda t:1-.58*k01(.0,1.0,t)*(1-.75*k01(TI,TI+.8,t)); z=L0(S,x0-7,-10); film=wramp(S,[(-2,1.),(TB-.12,1.),(TB+.02,.30),(TB+.16,.36),(TB+.42,1.),(12,1.)]); FM=lambda k:C([(film(q[0]),*q[1:]) for q in k]); S.marks=dict(mord=TB,pose=TI,secoue=TI+.95,jette=TR,ecrase=5.62,rugit=TR+.6); z=L0(S,x0-8,-22); S.cam=FM([(0,x0-11.,-21.,z+2.6),(1.2,x0-10.,-22.,z+2.7),(TI,x0-8.6,-23.,z+2.8),(TI+.6,x0-8.,-24.,z+3.2),(TR-.3,x0-6.6,-20.5,z+3.6),(TR+.9,x0-5.4,-20.,z+3.8),(7.0,x0-2.4,-16.,z+4.4)]); S.to=FM([(0,x0-15,16,base+14),(.6,x0-6,25,base+17),(1.15,x0+4.5,31,base+18.5),(TB+.14,x0+5.,31,base+18.),(TI-.05,x0+.2,24,base+10.5),(TI+.5,x0+.2,22,base+10.4),(TI+1.3,x0,20,base+11.4),(TR-.3,x0-.4,19,base+11.2),(TR+.25,x0-2.6,17,base+9.4),(TR+.9,x0-1.0,19,base+12.4),(7.0,x0+.2,20,base+15.4)]); S.fov=lambda t:(lambda t:60.-7*k01(.7,1.3,t)+6*k01(TI-.4,TI,t)-12*k01(TR+.7,6.8,t))(S.clock(t)); S.shake=lambda t:(lambda t:.12+(1.2*math.exp(-(t-TB)*6) if t>=TB else .3*k01(.4,TB,t))+(2.6*math.exp(-(t-TI)*3.2) if t>=TI else 0)+.5*k01(TI+.8,TI+1.1,t)*(1-k01(TR-.1,TR+.2,t))+(1.5*math.exp(-(t-5.62)*4) if t>=5.62 else 0)+.55*k01(TR+.7,TR+1.,t))(S.clock(t))
    cor=lambda x,y:abs(x-(x0-8.6+(y+22)*.2))<2.4 and y<-4; cr=(x0-15.5,-1.)
    def b(w):
        K.eye(S,w,1.3); K.mess(w,(-15,14,-17,62),seed=25,skip=cor,step=2.2); K.shots(w,-12,62,17,seed=25,rows=3); w.blast(TI,x0,y0,16.5,13.,9.,side=None,speed=46,warn=1.15,m=99); w.boss(lambda t:(x0,y0-1) if t>TI-.05 else (x0,y0+500),1,9.,10,18.,50.,z=base+9.); w.blast(5.62,*cr,6.4,9.,7.,side=None,speed=30,warn=.7,m=99); w.boss(lambda t:(cr[0]-2.3*k01(5.62,6.4,t),cr[1]-2.8*k01(5.62,6.4,t)) if t>5.62 else (x0,y0+500),2,3.4,0,3.,.1)
    K.go(S,b,4.,flags=4)
def p22(S):
    """A drake comes down on them; the jade strikes it from above, rides it into the ground, and ploughs the field with it."""
    scar=after_fire(S,66,30); g=S.g; f=front(20)+3; clear(S,-60,50,-20,70); flat(S,f-10,f+22,2,40); base=L0(S,f+6,22); TH=1.32; TG=2.12; TS=3.25; S.blaze(scar,S.T,.34,hold=60,box=(-30,40,44,66)); zone(S,(-30,34,-10,70,1,34),800); fires(S,[(front(y)-3.4,y) for y in (46,60)]); zc=L0(S,f-1,-8)
    W0=np.array([f+.5,42.,base+19.5]); TT=np.arange(-1.2,5,1/120.); u=np.clip((TT-TH)/(TG-TH),0,1); sl=1-np.exp(-2.6*np.maximum(TT-TG,0)); G0=np.array([f+6.5,25.5,base+1.]); E=np.stack([W0[0]+(G0[0]-W0[0])*u,W0[1]+(G0[1]-W0[1])*u,W0[2]+(G0[2]-W0[2])*(u*.30+u*u*.70)],1); E[:,0]+=sl*2.4; E[:,1]-=sl*13.; E[:,2]+=.9*np.exp(-np.maximum(TT-TG,0)*3)*np.abs(np.sin(np.maximum(TT-TG,0)*9))*(TT>TG); e_=lambda T:np.stack([np.interp(T,TT,E[:,q]) for q in range(3)],1)
    dk=C([(-1.2,f+30,128,base+44),(-.2,f+20,92,base+33),(.6,f+9.5,66,base+25),(TH,*W0),(TH+.4,*e_(np.array([TH+.4]))[0])]); jk=C([(-1.2,f-62,104,base+70),(-.2,f-42,82,base+58),(.6,f-20,60,base+40),(1.05,f-6.6,48.5,base+28),(TH,*(W0+[-.7,1.2,3.1])),(TH+.4,*(e_(np.array([TH+.4]))[0]+[0,.6,3.0]))]); d_sc,j_sc=1.32,1.30; zb=.95*d_sc
    def dp(T): T=np.asarray(T,float); w=M.sm(TH-.03,TH+.12,T)[:,None]; c=e_(T); c[:,2]+=zb; return M.gauss(dk(np.minimum(T,TH+.4))*(1-w)+c*w,2.2)
    def jp(T): T=np.asarray(T,float); w=M.sm(TH-.03,TH+.12,T)[:,None]; c=e_(T)+np.array([0,.5,0])*1.; c[:,2]+=zb+2.05*j_sc-.45*np.exp(-np.maximum(T-TG,0)*5)*(T>TG); c[:,1]+=1.4*M.sm(TG,TG+.5,T); return M.gauss(jk(np.minimum(T,TH+.4))*(1-w)+c*w,2.2)
    d=drake(S,dp,d_sc,rate=lambda t:1.+1.4*k01(TH-.1,TH+.1,t)*(1-k01(TG,TG+.2,t)),glide=lambda t:.5*k01(-.2,.2,t)*(1-k01(TH-.1,TH,t))+k01(TG-.12,TG+.05,t)); d.ori=lambda t:(-86,-28*(1-k01(TG-.35,TG,t))+4,178*M.ss(TH-.04,TG-.10,t),float(M.ss(TH-.10,TH+.10,t))); d.ground=lambda t:k01(TH,TH+.1,t); d.always=True; j=jade(S,jp,j_sc,rate=lambda t:1.05+.9*k01(TH-.1,TH+.1,t),glide=lambda t:k01(-.2,.3,t)*(1-k01(TH-.35,TH-.12,t))); j.ori=lambda t:(-84,-30*(1-k01(TG-.25,TG+.1,t))+6*k01(TG,TG+.4,t),0,float(M.ss(TH-.22,TH+.08,t))); j.ground=lambda t:k01(TH,TH+.1,t); j.always=True; j.phase=.3
    nk=lambda t:dp(np.array([t]))[0]+np.array([.2,-4.0*d_sc,-.3]); jaw(j,lambda t:k01(TH-.5,TH-.15,t)*(1-.75*k01(TH+.02,TH+.12,t))+.72*k01(TG+.30,TG+.46,t)-.72*k01(TG+.55,TG+.62,t),44); gaze(j,nk,lambda t:.92*k01(TH-.3,TH,t)*(1-.45*k01(TG+.2,TG+.42,t)+.45*k01(TG+.48,TG+.60,t)),88); jaw(d,lambda t:.9*k01(-.05,.2,t)*(1-k01(TH-.3,TH-.1,t))+.9*k01(TH+.02,TH+.15,t)*(1-.5*k01(TG+.6,TG+.9,t))); aim=lambda t:np.array([f-19+9*t,40-5*t,base+1.]); gaze(d,aim,lambda t:.8*k01(-.3,.1,t)*(1-k01(TH-.12,TH,t)),70)
    def late(S):
        S.breath(lambda t:(lambda m:(m,(aim(t)-m)/np.linalg.norm(aim(t)-m)))(d.where('muzzle',t)),.15,TH-.30,rate=1500,speed=58,size=(.4,2.8),life=.6)
        for t in np.arange(TH+.3,TS,.03): p=j.where('bouche_fx',t); sparks(S,t,p[0],p[1],p[2],4,3.5,(11.,3.,.6))
    S.late.append(late); x,y,z_=W0; q=g.normal(size=(260,3))*12; n=260; S.sim.add(n,t0=TH+g.random(n)*.05,life=.4+1.*g.random(n),x=x,y=y,z=z_+2.6,vx=q[:,0]+6,vy=q[:,1]-10,vz=q[:,2]-3,drag=1.3,rise=-3.,s0=.075,s1=.02,a=1.,kind=2,r=np.where(g.random(n)<.5,11.,1.5),g=np.where(g.random(n)<.5,4.,9.),b=2.8); flash(S,TH,x,y,z_+2.4,28,3.6); flash(S,TH+.02,x,y,z_+2.4,18,3.,3); S.lamp(lambda t:np.array([x-3,y-5,z_+4]),lambda t:52000*math.exp(-(t-TH)*8) if t>=TH else 0.,(1,.75,.45),2.)
    a,b0=G0[0],G0[1]; S.dust(TG,a,b0,110,30,3.4,(.17,.14,.12),up=7,life=1.2,a=.34,ring=3); sparks(S,TG,a,b0,base+1.6,220,15.,(11.,3.6,.8)); S.lamp(lambda t:np.array([a,b0-5,base+4]),lambda t:0. if t<TG else 26000*math.exp(-(t-TG)*5)+2200*(1-k01(TS,TS+.6,t)),(1,.52,.22),2.5)
    for t in np.arange(TG,TS,.028): p=e_(np.array([t]))[0]; v=math.exp(-2.6*(t-TG)); S.dust(t,p[0]+g.normal()*2.6,p[1]-3.6,int(5+11*v),6+13*v,2.6,(.17,.14,.12),up=3+7*v,life=1.2,a=.30); sparks(S,t,p[0]+g.normal()*2.,p[1]-3.5,base+1.3,int(4+12*v),7.,(11.,3.4,.7))
    for i in range(46):       # clods thrown up by the plough
        t=TG+1.0*g.random()**1.6; p=e_(np.array([t]))[0]; v0=np.array([g.normal()*6,-3-9*g.random(),6+9*g.random()]); s0=.18+.34*g.random(); p0=np.array([p[0]+g.normal()*2.6,p[1]-3.4,base+1.2]); X.shard(S,lambda T,t=t,p0=p0,v0=v0:p0+v0*np.maximum(np.asarray(T)-t,0)[:,None]+np.array([0,0,-9.])*(np.maximum(np.asarray(T)-t,0)**2)[:,None],lambda T,s0=s0:np.full(len(T),s0),t,t+1.7,(.05,.032,.022) if i%3 else (.03,.16,.12),.12,'motte%d'%(i%3>0),6.) if False else S.debris.append((int(p0[0]),int(p0[1]),int(base),int(S.L.V[int(p0[0])-S.L.x0,int(p0[1])-S.L.y0,int(base)+S.L.base]) or 1,t,p0[0],p0[1]+3,.4)) if False else None
    S.cam=C([(0,f-2.6,-7.6,zc+2.1),(1.2,f-1.6,-7.2,zc+2.1),(TG,f-.2,-7.4,zc+2.2),(3.6,f+.6,-6.4,zc+2.5)]); S.to=C([(0,f+4,60,base+24),(.8,f+1.6,48,base+21.5),(TH,f+1.,42,base+20.5),(TG-.05,f+5.4,26,base+4.6),(TG+.5,f+6.8,18,base+3.8),(3.6,f+7.0,12.5,base+4.2)]); S.fov=lambda t:58.-6*k01(.4,1.3,t)+6*k01(TH+.2,TG,t); S.shake=lambda t:.14+(1.5*math.exp(-(t-TH)*6) if t>=TH else 0)+(2.6*math.exp(-(t-TG)*2.6) if t>=TG else 0); S.occ=[]
    def b(w):
        K.eye(S,w,1.2); K.mess(w,(-12,20,-5,64),seed=22,step=2.25,bias=2.); K.shots(w,-4,64,22,seed=22,rows=2); w.blast(TG,a,b0,8.,11.,8.,side=-1,speed=40,warn=.8,m=99)
        for t in np.arange(TG+.05,TS-.1,.06): p=e_(np.array([t]))[0]; w.blast(float(t),float(p[0]),float(p[1])-2.5,5.2,9.5*math.exp(-1.6*(t-TG))+2,6.,side=-1,speed=60,warn=.5,m=99,to=(0.,-1.2))
        w.boss(lambda t:tuple(map(float,e_(np.array([t]))[0][:2])) if t>TG else (f,500.),2,6.,0,3.,.1)
    K.go(S,b,4.,flags=4)
def p38(S):
    """They come at him from every side. Three strokes, and there is nobody left in front of him."""
    y0=10.; f,z=field(S,y0,9); ts=.70; mk0=dict(up=ts+.47,back=ts+1.85,down=ts+4.03); U,B_,D=mk0['up'],mk0['back'],mk0['down']
    # time of the film: it holds its breath on each stroke
    kt=[(-1,1.)]; t=0.; 
    film=wramp(S,[(-2,1.),(U-.16,1.),(U-.04,.30),(U+.10,.36),(U+.42,1.),(B_-.18,1.),(B_-.04,.26),(B_+.12,.34),(B_+.50,1.),(D-.20,1.),(D-.03,.22),(D+.14,.30),(D+.60,.9),(12,1.)])
    dist=PT.pchip([(-3,0),(-.9,0.),(ts-.15,.7),(ts+.55,1.2),(ts+1.95,2.3),(ts+3.05,3.2),(ts+4.15,3.9),(ts+5.05,4.0),(14,4.0)]); xs=f+2.6; path=lambda T:np.stack([xs-dist(np.atleast_1d(T))[:,0],np.full(len(np.atleast_1d(T)),y0)],1); yaw=lambda T:np.full(len(np.atleast_1d(T)),-90.); P={'R':[(-3,xs+.15,y0+.42,-98)],'L':[(-3,xs,y0-.42,-82)]}
    for t,d in ((-.40,'L'),(.30,'R'),(ts+.30,'L'),(ts+1.72,'R'),(ts+2.9,'R'),(ts+3.98,'L'),(ts+5.1,'R')): s=-1 if d=='L' else 1; x=xs-float(dist(np.array([t+.34]))[0,0]); P[d].append((t,x-(.34 if t>ts else 0),y0+.38*s,-90-9*s))
    c=CH.Chief(path,yaw,P,look=[(-9,0,4,0),(ts+.2,-16,6,0),(ts+.7,16,3,0),(ts+1.7,-4,4,0),(ts+2.2,-18,3,0),(ts+3.2,0,-4,0),(ts+4.1,0,14,0),(ts+5.4,0,5,0)]); c.z0=z; CH.strokes(c,ts); p=c.make(); S.beings.append(p); a,b=X.ends(p.sk,'espadon'); at=lambda t:tuple(map(float,np.asarray(path(np.array([t])))[0])); S.marks=dict(coup0=U,coup1=B_,coup2=D,cercle=D+.12)
    X.trail(S,X.blade(p,'espadon',a*.6+b*.4,b),U-.34,D+.18,.20,(1.,.05,.025),3.4,'lame'); X.trail(S,X.blade(p,'espadon',b,b+(b-a)*.75),U-.20,U+.20,.17,(1.,.05,.025),2.2,'lame2'); X.trail(S,X.blade(p,'espadon',b,b+(b-a)*.75),B_-.20,B_+.22,.17,(1.,.05,.025),2.2,'lame3'); X.trail(S,X.blade(p,'espadon',b,b+(b-a)*.75),D-.16,D+.06,.15,(1.,.05,.025),2.2,'lame4')
    x1,_=at(U); x2,_=at(B_); x3,_=at(D); l1=X.slash(S,x1-.4,y0,z+2.1,U-.05,224,84,3.6,19.,.62,.15,tilt=15,life=.80,strength=2.6); l2=X.slash(S,x2-.4,y0,z+1.45,B_-.05,66,226,3.6,24.,.70,.17,tilt=-5,life=.92,strength=2.6)
    def late(S):
        g=X.blade(p,'espadon',a,b); q=g(np.array([D+.03]))[1][0]; S.dust(D,q[0],q[1],60,20,2.3,(.15,.11,.09),up=4,life=.9,a=.22); sparks(S,D,q[0],q[1],z+.3,240,14.,(12.,2.6,.6)); flash(S,D,q[0],q[1],z+.6,12,2.)
        for t in np.arange(-.2,U-.12,.02): e=g(np.array([t]))[1][0]; (sparks(S,t,e[0],e[1],z+.08,3,2.6,(12.,2.6,.6)) if e[2]<z+.5 else None)
    S.late.append(late); wx=lambda r:.35*math.sin(r*.55); CR=[(D+.04+r/40.,x3-r,y0-.25+wx(r)-.0,1.35+.045*r) for r in np.arange(3.8,34,.85)]; s2=S.scorch(CR,1.7,tree=False); S.blaze(s2,S.Tw,.9,hold=2.6,flame=1.); g=S.g
    for i,(t,x,y,r) in enumerate(CR):
        n=16; q=g.normal(size=(n,3)); S.sim.add(n,t0=t+g.random(n)*.05,life=.35+.35*g.random(n),x=x+q[:,0]*.5,y=y+q[:,1]*.5,z=z+.1,vx=q[:,0]*2-4,vy=q[:,1]*3.4,vz=11+11*g.random(n),drag=1.9,rise=2.,s0=.35,s1=1.5+.8*g.random(n),heat=1.,a=.75,kind=0); sparks(S,t,x,y,z+.4,18,9.,(12.,2.8,.6)); S.dust(t,x,y,5,6,1.7,(.15,.11,.09),up=9,life=.8,a=.18)
        if i%4==0: S.lamp(lambda t_,x=x,y=y:np.array([x,y,z+2.]),lambda t_,t=t:0. if t_<t else 7600*math.exp(-(t_-t)*1.7),(1.,.36,.10),1.4)
    for tt,xx in ((U,x1),(B_,x2)): S.lamp(lambda q,xx=xx:np.array([xx-3.6,y0-3.4,z+3.2]),lambda q,tt=tt:0. if q<tt-.05 else 2600*math.exp(-(q-tt+.05)*5.5),(1.,.15,.06),1.6); S.lamp(lambda q,xx=xx,tt=tt:np.array([xx-4-15*float(np.clip((q-tt)/.6,0,1)),y0,z+2.6]),lambda q,tt=tt:0. if q<tt else 3600*(1-k01(tt+.35,tt+.8,q)),(1.,.12,.05),2.)
    S.lamp(lambda t:np.array([x3-3.4,y0-1.5,z+1.8]),lambda t:0. if t<D else 4200*math.exp(-(t-D)*4),(1.,.26,.08),1.4); lens(S,f-2,.5,z+4,600)
    def b_(w):
        K.eye(S,w,1.5); w.boss(at,1,1.7,18,5.2,46.); w.sight=5.; hole=lambda x,y:math.hypot(x-xs,y-y0)<4.2
        w.unit(VK+['gardien_espadon','gardien_gantelets'],0,box(f-22,f+1.,y0-11,y0+15,1.75,1.75,hole),90,[(-99,'fight')]); w.unit(VK,0,box(f-46,f-26,y0-9,y0+12,1.9,1.8),90,[(-99,'hold'),(.6,'charge',4.8)]); w.unit(AR,0,box(f-26,f-23,y0+13,y0+24),90,[(-99,'shoot')]); w.unit('golem_de_selenite',0,[(f-12,y0+9),(f-13,y0-6.5),(f-30,y0+3)],90,[(-99,'fight')]); w.unit(LK,1,box(f+7.5,f+18,y0-11,y0+16),-90,[(-99,'follow',.55)]); w.unit('titan_de_korvath',1,[(f+13,y0+10),(f+14,y0-8)],-90,[(-99,'follow',.55)])
        for t,xx,law,r1,a0,a1,v,up_ in ((U-.05,x1,l1,19.,70,282,11.,7.),(B_-.05,x2,l2,24.,48,312,13.,8.)): w.strike(t,xx-.4,y0,a0,a1,0.,r1,v,up_,.75,.9,1,warn=.5,m=99); w.ST[-1]['law']=law
        for t,x,y,r in CR: w.blast(t,x,y,r+1.1,8.,9.,side=1,speed=90,warn=.3,m=99)
        w.blast(D,x3-3.6,y0,4.6,10.,7.,side=1,speed=60,warn=.4,m=99)
    R=lambda t:S.clock(t); S.cam=C([(0,f-7.4,y0-12.6,z+3.6),(1.0,f-8.0,y0-12.2,z+3.3),(2.2,f-9.0,y0-12.6,z+3.6),(3.2,f-9.4,y0-13.2,z+4.2),(4.2,f-10.2,y0-12.6,z+4.0),(5.4,f-10.6,y0-10.8,z+3.0),(6.4,f-10.4,y0-10.6,z+2.8),(8.2,f-11.4,y0-12.4,z+4.0)]); S.to=C([(0,f+.2,y0,z+2.6),(1.0,f-1.2,y0,z+2.4),(2.2,f-3.6,y0+.6,z+2.2),(3.2,f-4.2,y0,z+2.3),(4.2,f-4.0,y0,z+2.5),(5.4,f-3.0,y0,z+3.0),(6.4,f-4.4,y0,z+2.1),(8.2,f-6.4,y0,z+2.0)]); S.fov=lambda t:60.; S.shake=lambda t:.10+sum(1.0*math.exp(-(S.clock(t)-h)*5) for h in (U,B_) if S.clock(t)>=h)+(2.0*math.exp(-(S.clock(t)-D)*3.4) if S.clock(t)>=D else 0)
    print('Chef: coups a',[round(film(h),2) for h in (U,B_,D)],'fin',round(S.Tw,2),flush=True)
    K.go(S,b_,2.6,flags=3)
