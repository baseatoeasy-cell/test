"""V, VI, VII: the right arm, the left arm, and the Chief of the Legions."""
import math,numpy as np
import anim as M, vivants as V, armees as A, magie as X, foule as F
from plateau import wob,k01,front,ramp
from vivants import Being,Flier,gaze,jaw
import plans as Q
from plans import C,face,zone,stand,lens,L0,fires,flash,sparks,clear,travel,ATT,free,run_in,drake,jade,spit,Burnt,flat,ruin,steps,tremor,back,fallen,HOV
from ailes import Wave
VK=['rempart_jade','lancier_ivoire','rempart','lancier_jade','rempart_ivoire','lancier']; LK=['legionnaire_de_ligne','briseur_ecarlate','legionnaire_de_ligne']
def giant(S,n,path,yaw,scale,seed=2,soft=.034): b=Being(n,path,yaw,scale,seed=seed); b.hide='eclat|onde|aur|traine' if n=='korvath' else None; b.soft=soft; b.always=b.keep=True; S.beings.append(b); return b
def p28(S): Q.p17(S)
def p29(S):
    Q.p18(S); f=front(26); A.block(S,VK,f-9,1.0,13,4,1.45,1.5,180,('held','parade',.26,-1.,9.) if False else None,seed=29,skip=lambda x,y:abs(x-f)<2.6 or y>8) ; A.block(S,LK,f-16,31,22,4,1.5,1.7,0,seed=30,skip=lambda x,y:abs(x-f)<4.5); A.block(S,'titan_de_korvath',f-14,39,5,1,7.,1.,0,seed=31,scale=1.35); [__import__('etendard').plant(S,'korvath',f+x,30,0,6.,1.6,seed=x) for x in(-12,-6,6,12)]
def p30(S):
    """The hammer leaves his hand, crosses the ranks, and comes back."""
    y0=14.; f=front(y0)+7; flat(S,f-34,f+12,-6,36); keep=lambda x,y:abs(y-y0)<11 and x<f+4; ruin(S,keep,40,.34,14,(-30,30,-24,70)); base=L0(S,f,y0); clear(S,f-60,f-20,-30,60); zone(S,(-30,20,-6,40,0,10),500); g=S.g; ramp(S,[(-1,1.),(1.25,1.),(1.6,.62),(2.5,.80),(3.1,1.),(9,1.)]); T0=.15
    K=giant(S,'korvath',(f,y0),-90,1.4); K.do(-T0,'jugement',.10,1.,4.5,fade=.3,out=.5); k=K.sk; a,b=X.ends(k,'marteau'); i=k.idx['marteau']; c=b*.8+a*.2; v=M.qr(M.qc(k.rq[i]),c-k.rp[i]); tt=np.arange(1.2,3.7,1/60.); KQ,KP=K.solve(np.arange(-.7,S.Tw+.4,1/60.),F.FLAT); ix=((tt+.7)*60).astype(int); ix=ix[ix<len(KP)]; tt=tt[:len(ix)]; HP=KP[ix,i]+M.qr(KQ[ix,i],np.broadcast_to(v*1.4,(len(ix),3))); path=[(t,x,y,2.3) for t,(x,y,_) in zip(tt,HP) if x<f-3.5]; w=Wave(path,None,(-1.1,0)); 
    A.block(S,VK,f-31,y0-7,17,11,1.42,1.35,90,seed=30,burnt=w,skip=lambda x,y:x>f-7.2); A.block(S,['archer_jade','archer_ivoire'],f-39,y0-7,5,11,1.5,1.45,90,('loop','archerie'),seed=31,burnt=w); A.block(S,'golem_de_selenite',f-36,y0-14,3,1,8.,1.,90,seed=33,scale=1.3); A.block(S,LK,f+6,y0-10,6,14,1.6,1.5,-90,seed=32)
    def late(S):
        for t,(x,y,z) in list(zip(tt,HP))[::3]: sparks(S,t,x,y,base+z-.4,5,4.,(12.,3.4,.5)); S.dust(t,x,y,3,3,1.6,(.17,.13,.11),up=2,life=.9,a=.22) if x<f-4 else None
    S.late.append(late); X.trail(S,X.blade(K,'marteau',a*.3+b*.7,b),1.15,3.65,.17,(1.,.20,.05),3.6,'marteau'); S.lamp(lambda t:np.array([*HP[int(np.clip((t-tt[0])*60,0,len(HP)-1))][:2],base+3.]),lambda t:1500*k01(1.3,1.5,t)*(1-k01(3.4,3.6,t)),(1.,.42,.14),.8)
    S.lamp(lambda t:np.array([f+4,y0+4,base+5]),lambda t:9000*(1+.15*wob(t,2,6)),(1.,.34,.10),3.); S.shake=lambda t:.14+.5*k01(1.5,1.7,t)*(1-k01(2.8,3.3,t))+.9*math.exp(-abs(t-4.0)*6)
    S.cam=C([(0,f-7.4,y0-9.0,base+2.4),(1.2,f-9.6,y0-11.0,base+4.2),(2.5,f-14.5,y0-13.0,base+7.0),(4.3,f-9.,y0-11.4,base+4.2)]); S.to=C([(0,f,y0,base+4.0),(1.2,f-1,y0,base+3.9),(1.9,f-10,y0+1,base+2.4),(2.6,f-13,y0+1,base+2.),(3.4,f-4,y0,base+3.2),(4.3,f,y0,base+3.9)]); S.fov=lambda t:56.
def p31(S):
    """Among them: he turns, and everything around him flies."""
    y0=14.; f=front(y0)+2; flat(S,f-20,f+16,-10,40); keep=lambda x,y:math.hypot(x-f,y-y0)<13 or y<y0; ruin(S,keep,41,.36,14,(-30,30,-24,70)); base=L0(S,f,y0); clear(S,f-60,f-20,-30,60); zone(S,(-24,20,-6,40,0,10),500); g=S.g; ramp(S,[(-1,1.),(.8,1.),(1.25,.62),(2.4,.70),(3.0,1.),(9,1.)]); T0=.30
    px=C([(-2,4.4),(.0,3.0),(.8,1.6),(1.7,-1.2),(2.4,-2.6),(3.2,-3.0),(9,-3.0)]); spin=lambda T:-90-720*M.ss(.72,2.15,np.asarray(T)); K=giant(S,'korvath',lambda T:np.stack([f+px(T)[:,0],np.full(len(T),y0)],1),spin,1.4); K.do(-.15,'rotation',.15,1.,3.4,fade=.3,out=.5); K.free.append((.7,2.25)); k=K.sk; a,b=X.ends(k,'marteau')
    T=np.arange(-.7,S.Tw+.4,1/60.); KQ,KP=K.solve(T,F.FLAT); i=k.idx['marteau']; v=M.qr(M.qc(k.rq[i]),(b*.9+a*.1)-k.rp[i]); HP=KP[:,i]+M.qr(KQ[:,i],np.broadcast_to(v*1.4,(len(T),3))); on=(T>.72)&(T<2.3); path=[(t,x,y,2.1) for t,(x,y,_) in zip(T[on],HP[on])]
    class W2(Wave):
        def push(s,x,y): j=int(np.argmin(np.hypot(s.P[:,1]-x,s.P[:,2]-y))); c_=np.array([f+px(np.array([s.P[j,0]]))[0,0],y0]); o=np.array([x,y])-c_; o/=np.linalg.norm(o)+.1; return o*1.1+np.array([o[1],-o[0]])*.8
    w=W2(path); A.block(S,VK,f-15,y0-9,20,14,1.45,1.42,0,seed=31,burnt=w,turnto=(f+1,y0),skip=lambda x,y:math.hypot(x-f-3.2,y-y0)<3.0 or x>f+7.5 or (math.hypot(x-f,y-y0)<4 and x>f+.4))
    A.block(S,LK,f+9,y0-12,6,16,1.6,1.5,-90,seed=32); X.trail(S,X.blade(K,'marteau',a*.45+b*.55,b),.75,2.35,.20,(1.,.16,.04),3.6,'marteau')
    for t,(x,y,z) in list(zip(T[on],HP[on]))[::4]: S.dust(t,x,y,5,6,2.0,(.17,.13,.11),up=1.5,life=1.,a=.2); sparks(S,t,x,y,base+z-1.,4,5.,(12.,3.4,.5))
    S.lamp(lambda t:np.array([f+px(np.array([t]))[0,0],y0-3.6,base+2.6]),lambda t:1300*k01(.7,1.,t)*(1-k01(2.2,2.6,t)),(1.,.40,.14),1.); S.lamp(lambda t:np.array([f+7,y0+6,base+5]),lambda t:9000,(1.,.34,.10),3.); S.shake=lambda t:.14+.75*k01(.9,1.1,t)*(1-k01(2.6,3.2,t)); S.cam=C([(0,f-3.0,y0-13.8,base+5.0),(1.3,f-3.4,y0-13.0,base+6.4),(3.6,f-7.6,y0-11.0,base+4.6)]); S.to=C([(0,f+2.0,y0,base+3.2),(1.3,f-.2,y0,base+2.9),(3.6,f-3.0,y0,base+3.4)]); S.fov=lambda t:56.
def p32(S):
    Q.p19(S); f=front(16.); A.block(S,VK,f-24,2,8,14,1.45,1.5,90,seed=32,skip=lambda x,y:x>f-13); A.block(S,'golem_de_selenite',f-19,3,1,3,1.,9.,90,seed=33,scale=1.3); A.block(S,LK,f+15,0,8,16,1.6,1.6,-90,seed=34)
def p33(S):
    Q.p20(S); f=front(22.)+3; A.block(S,['lancier_jade','rempart_ivoire','archer','lancier','rempart_jade'],f-22,-1,28,6,1.5,1.5,0,seed=35,turnto=(f,22.),skip=lambda x,y:abs(x-f+4.4)<3.2 and y<4); A.block(S,['prismiste_jade','prismiste_ivoire','soigneuse'],f-14,9.5,9,1,2.4,1.,0,seed=36,turnto=(f,22.),skip=lambda x,y:False)
def p34(S):
    Q.p21(S); f=front(22.)+2; A.block(S,['lancier_jade','rempart_ivoire','archer','lancier','rempart_jade','archer_jade'],f-20,-1.5,27,5,1.5,1.45,0,seed=37,turnto=(f,22.),skip=lambda x,y:x>f-9 and x<f+7 and y<6 or abs(x-f+5)<2.6)
def p35(S):
    """Her ray: a line of blood that opens the veils and the ranks."""
    y0=30.; f=front(12); keep=lambda x,y:abs(x-f)<17 and -8<y<26; clear(S,f-70,f-18,-30,60); flat(S,f-22,f+16,-10,34); ruin(S,keep,42,.34,14,(-34,30,-24,76)); base=L0(S,f,12); zone(S,(-24,20,-6,44,0,16),420); g=S.g; hx,hy,hz=f+9,y0,base+7.6; Y=giant(S,'ysmera',lambda T:np.stack([np.full(len(T),hx),np.full(len(T),hy),hz+.22*np.sin(np.asarray(T)*1.6)],1),-26,1.5,1,.03); Y.do(-3,'vol',0,1.,loop=True,hold=True,free=True,fade=.01); Y.do(-.45,'rayon',.05,1.,4.6,fade=.35,out=.5); t0,t1=.78,3.35
    B_=C([(-1,f+6.5,11.,base+.1),(t0,f+6.5,11.,base+.1),(1.3,f+2.5,12.6,base+.1),(1.9,f-3.6,11.2,base+.1),(2.7,f-10.5,12.8,base+.1),(t1,f-16.5,11.4,base+.1),(9,f-17,11.4,base+.1)]); dom=(f-3.4,12.,4.6); td=1.62
    def hand(S,T): T=np.asarray(T); j=np.clip((T-Y.Tw[0])*60,0,len(Y.Tw)-1).astype(int); p=(Y.Pw[j,Y.sk.roles['handR']]+Y.Pw[j,Y.sk.roles['handL']])/2; d=B_(T)-p; return p+d/(np.linalg.norm(d,axis=1,keepdims=True)+1e-6)*.55
    X.beam(S,lambda T:hand(S,T),B_,t0,t1,.42,(1.,.07,.04),6.,'raiysmera',False,(1.,.60,.42)); X.seal(S,lambda T:hand(S,T)+np.array([-.2,-.6,-.2]),1.25,.15,t1+.2,False,-26,strength=5.,spin=2.6); X.orb(S,lambda T:hand(S,T),lambda T:.16+.34*M.sm(.1,t0,T)*(1-M.sm(t0,t0+.3,T)*.4),.1,t1,(1.,.20,.10),7.,'orbeysm')
    path=[(t,*B_(np.array([t]))[0][:2],1.75) for t in np.linspace(t0,t1,64)]; s2=S.scorch(path,1.2,tree=False); S.blaze(s2,S.T,.55,hold=2.6); w=Wave([(t+.03,x,y,2.6) for t,x,y,_ in path])
    A.block(S,['rempart_jade','rempart_ivoire','rempart'],f-17,8.2,20,1,1.3,1.,0,('held','parade',.26,-1.,9.),seed=38,burnt=w,turnto=(hx,hy)) if False else None
    A.block(S,VK+['archer','archer_jade'],f-19,6.4,19,7,1.45,1.5,0,seed=39,burnt=w,turnto=(hx,hy),skip=lambda x,y:math.hypot(x-dom[0],y-dom[1])<dom[2]+.4); 
    for i in range(3): b=stand(S,('prismiste_jade','prismiste','prismiste_ivoire')[i],dom[0]-1.9+1.9*i,dom[1]-.8,face(hx-dom[0],hy-dom[1]),seed=i); b.do(-.6,'geode',.8,.40,fade=.1,hold=True); Q.burn(S,b,w)
    for i in range(6): b=stand(S,('rempart_jade','rempart_ivoire')[i%2],dom[0]-2.4+i*1.0,dom[1]+1.8,face(hx-dom[0],hy-dom[1]),seed=i+9); b.do(-.5,'parade',.2,.02,fade=.05,hold=True); Q.burn(S,b,w)
    X.dome(S,*dom,-2,td+.32,hits=[(td-.25+.05*q,1.0+.1*q,.4) for q in range(6)],strength=1.4); n=220; q=g.normal(size=(n,3)); q/=np.linalg.norm(q,axis=1,keepdims=True); q[:,2]=np.abs(q[:,2]); S.sim.add(n,t0=td+.05*g.random(n),life=.6+.9*g.random(n),x=dom[0]+q[:,0]*dom[2],y=dom[1]+q[:,1]*dom[2],z=base+q[:,2]*dom[2]*.62,vx=q[:,0]*6,vy=q[:,1]*6-3,vz=q[:,2]*5+2,drag=1.,rise=-5.,s0=.10,s1=.05,a=1.,kind=2,r=.7,g=6.,b=4.6); flash(S,td,dom[0]+1,dom[1]+2,base+2,16,2.,3)
    for t in np.linspace(t0,t1,56): x,y,_=B_(np.array([t]))[0]; sparks(S,t,x,y,base+.3,12,8.,(12.,2.4,.6)); S.dust(t,x,y,5,8,2.2,(.15,.10,.09),up=6,life=1.2,a=.3); flash(S,t,x,y,base+.5,4,1.9)
    S.lamp(lambda t:B_(np.array([np.clip(t,t0,t1)]))[0]+np.array([0,-1,1.8]),lambda t:9000*k01(t0,t0+.1,t)*(1-k01(t1,t1+.2,t))*(1+.3*wob(t,5,11)),(1.,.28,.12),1.4); S.lamp(lambda t:np.array([hx-2,hy-5,hz+4]),lambda t:900,(1.,.62,.45),1.5); S.dark=lambda t:.62
    S.cam=C([(0,f-7.6,-4.6,base+2.6),(1.5,f-9.6,-4.4,base+3.0),(3.8,f-14.5,-3.6,base+3.6)]); S.to=C([(0,f+4.2,y0-6,base+6.6),(.9,f+3.6,y0-7,base+6.0),(1.8,f-.5,y0-12,base+4.0),(3.8,f-6.4,y0-14,base+3.4)]); S.fov=lambda t:58.; S.shake=lambda t:.10+.75*k01(t0,t0+.15,t)*(1-k01(t1,t1+.3,t))
def p36(S):
    Q.p22(S); f=front(16); A.mob(S,VK+['archer','prismiste','eclaireuse_jade'],110,(f-24,f+10,-4,26),(-.9,-.5),4.0,36,None)
def p37(S):
    Q.p23(S); y0=10.; f=front(y0); 
    for s in (1,-1): A.block(S,LK,f+2.8,y0+s*7.6 if s>0 else y0-7.6-4*1.5,15,5,1.6,1.5,0 if s>0 else 180,seed=40+s); A.block(S,'graveur_des_sceaux',f+3,y0+s*16,8,1,3.,1.,0 if s>0 else 180,seed=42+s)
    import etendard as E
    for x in (5.,9.,13.,17.): [E.plant(S,'chef',f+x,y0+s*6.9,-90,6.2,1.6,seed=x+s) for s in(1,-1)]
    S.flagfree=5.
# ---------------------------------------------------------------------------- the Chief
def chief(S,path,yaw,seed=2): return giant(S,'chef_des_legions',path,yaw,1.35,seed,.040)
def p38(S):
    """The crowns come at him from every side. Five strokes, one breath."""
    y0=10.; f=front(y0)-2; flat(S,f-26,f+22,-14,34); clear(S,f-60,f+4,-30,40); keep=lambda x,y:math.hypot(x-f,y-y0)<14 or (y<y0+2 and abs(x-f)<16); ruin(S,keep,9,.34); zone(S,(-22,18,-10,34,0,10),600); g=S.g; z=L0(S,f,y0); TA=.15; TC=3.02; ramp(S,[(-1,1.),(.6,1.),(1.0,.88),(2.3,.92),(3.2,1.05),(4.25,1.),(4.8,.28),(5.5,.32),(6.4,.8),(9,1.)])
    px=C([(-2,2.6),(0,2.2),(TA+.86,1.2),(TA+1.9,.1),(TA+2.6,-.8),(TC+1.0,-1.2),(TC+1.7,-1.6),(9,-1.7)]); K=chief(S,lambda T:np.stack([f+px(T)[:,0],np.full(len(T),y0)],1),C([(-2,-90),(1.,-90),(1.6,-100),(2.4,-84),(3.4,-90),(9,-92)])); K.do(-3,'garde',0,1.,loop=True,hold=True,fade=.01); K.do(TA-.30,'croissants',.0,1.,3.5,fade=.45,out=.6) if False else K.do(TA,'croissants',.02,1.,TC-TA+.1,fade=.40,out=.55); K.do(TC,'cercle',.10,1.,3.4,fade=.55,out=.6)
    hits=[TA+q-.02 for q in V.hits(K.sk,'croissants')]; hc=TC+1.60; S.marks={**{'coup%d'%i:h for i,h in enumerate(hits[:4])},'cercle':hc}; az=[-103,-135,-165,-86]        # where each stroke bites (his front = 0, degrees around)
    def foe(n,ang,r1,tt,seed,far=8.,v=5.4,dv=None,up=5.4):
        c=np.array([f+px(np.array([tt]))[0,0],y0]); d=np.array([math.cos(math.radians(ang)),math.sin(math.radians(ang))]); b=Being(n,travel(c+d*(r1+far),c+d*(r1-.35),tt-far/v-.10,v,.3),face(-d[0],-d[1]),1.08 if 'gardien' in n else 1.,seed=seed); q=ATT[n][0]; b.do(tt-q[2]*.75,q[0],q[1]-q[2],1.,q[2]+q[3],fade=.2); t_=np.array([-d[1],d[0]]); b.blast(tt,(dv if dv is not None else d*7.5+t_*3.)+g.normal(size=2)*.8,up+1.8*g.random(),(1 if seed%2 else -1)*(200+130*g.random()),seed+20); S.beings.append(b); S.hits.append((tt,c[0]+d[0]*r1,c[1]+d[1]*r1,1.7)); sparks(S,tt,c[0]+d[0]*r1,c[1]+d[1]*r1,z+1.7,34,6.,(13.,2.4,1.))
    N=['gardien_espadon','rempart_jade','gardien_gantelets','lancier_ivoire','gardien_espadon','eclaireuse_jade','lancier','rempart_ivoire']; k=0
    for w_,(h,angs) in enumerate(zip(hits,((180,198,162),(226,210),(172,150,188),(181,203,160)))):
        for j,a in enumerate(angs): foe(N[k%8],a+g.normal()*2,3.3+.35*(j%2),h+.02+.03*j,k,far=6.4+1.9*w_+.5*(j%2),dv=np.array([-6.5-2*g.random(),(-1 if (k%2) else 1)*(2+3*g.random())])); k+=1
    for j,a in enumerate(np.arange(88,300,19.)): foe(N[(j*3+1)%8],a,3.4+.4*(j%3),hc+.010*(j%11),k,far=14.4+1.3*(j%2),v=5.8,up=6.4); k+=1
    a,b=X.ends(K.sk,'espadon'); X.trail(S,X.blade(K,'espadon',a*.62+b*.38,b),hits[0]-.24,hc+.5,.17,(1.,.06,.03),3.4,'lame'); X.sweep(S,f-1.4,y0,z+1.9,hc-.07,60,330,r0=3.4,r1=8.2,h=.15,grow=.5,dur=.12,life=.42); path=[(hc+.05+q*.32,f-1.4+math.cos(a_)*(3+q*12),y0+math.sin(a_)*(3+q*12),1.1) for q in np.linspace(0,1,10) for a_ in np.radians(np.linspace(75,325,int(12+34*q)))]; s2=S.scorch(path,.7,tree=False); S.blaze(tuple(q[s2[1]>y0+1] for q in s2),S.Tw,.30,hold=2.); S.dust(hc,f-1.4,y0,80,24,2.6,(.15,.10,.09),up=1.5,life=.9,a=.26,ring=3)
    w=Wave([(t+.03,x,y,1.8) for t,x,y,_ in path if x<f-6],(f,y0)); A.block(S,VK,f-32,y0-10,9,15,1.5,1.45,90,seed=38,burnt=w); A.block(S,['archer_jade','archer_ivoire'],f-40,y0-10,5,15,1.6,1.45,90,('loop','archerie'),seed=39); A.block(S,LK,f+9,y0-10,7,15,1.6,1.5,-90,seed=40)
    S.lamp(lambda t:np.array([f-3,y0-3,z+2.]),lambda t:0. if t<hc-.05 else 20000*math.exp(-(t-hc+.05)*6)+900,(1.,.12,.05),2.); lens(S,f-3,.5,z+4,600)
    for h in hits: S.lamp(lambda t,h=h:np.array([f-1.6,y0-2.8,z+2.4]),lambda t,h=h:0. if t<h-.03 else 2600*math.exp(-(t-h+.03)*9),(1.,.16,.07),1.)
    S.cam=C([(0,f-7.8,y0-10.6,z+2.0),(1.4,f-5.4,y0-10.2,z+1.6),(3.2,f-3.0,y0-10.6,z+1.7),(5.1,f+.6,y0-10.8,z+1.7),(7.2,f+2.8,y0-9.8,z+2.1)]); S.to=C([(0,f+.4,y0,z+3.0),(1.4,f-.6,y0,z+2.8),(3.2,f-1.4,y0,z+2.9),(5.1,f-1.5,y0,z+2.7),(7.2,f-1.7,y0,z+3.2)]); S.fov=lambda t:57.; S.shake=lambda t:.12+sum(.5*math.exp(-(S.clock(t)-h)*7) for h in hits if S.clock(t)>=h)+(1.4*math.exp(-(S.clock(t)-hc)*5) if S.clock(t)>=hc else 0)
SNOUT=np.array([.95,-.30,-.05]); SNOUT/=np.linalg.norm(SNOUT)
def serpent(t0,t1,target):
    """The dragon leaves his shoulder, winds over his chest and belly, runs along the forearm and closes on the hand; from then on it looks at target(t)."""
    def e(s,T,Q_,P):
        k=s.sk; d,h=k.idx['dragon'],k.idx['main_g']; mc=k.idx['machoire']; fr=len(T); yq=np.broadcast_to(s.yq,(fr,4)); body=lambda p:s.root+M.qr(yq,np.broadcast_to(np.array(p,float)*s.scale,(fr,3)))
        chest=k.roles['chest']; ct=P[:,chest]-body(k.rp[chest])      # it follows the breath of the chest
        w=np.clip((T-t0)/(t1-t0),0,1); w=w*w*(3-2*w)*.55+w*.45; keys=[(0,.77,0,3.12),(.12,.80,-.42,3.34),(.30,.12,-.92,3.02),(.47,-.46,-.88,2.62),(.63,.02,-.98,2.22),(.80,.74,-1.02,2.16)]; hp=P[:,h]+M.qr(Q_[:,d],np.zeros((fr,3))); hb=M.qr(M.qc(yq),hp-s.root-ct)/s.scale; end=hb+np.array([.0,-.34,.02]); X_=np.zeros((fr,3))
        for f in range(fr): X_[f]=C(keys+[(1.0,*end[f])])(np.array([w[f]]))[0]
        clip=P[:,d].copy(); pos=s.root+ct+M.qr(yq,X_*s.scale); on=M.sm(t0-.02,t0+.10,T); lk=M.sm(t1-.06,t1+.14,T); p=clip*(1-on[:,None])+pos*on[:,None]; v=M.gauss(np.gradient(pos,axis=0)*60,3.); vb=v/(np.linalg.norm(v,axis=1,keepdims=True)+1e-6); tg=np.array([target(t) for t in T],float)-p; tg/=np.linalg.norm(tg,axis=1,keepdims=True)
        dr=vb*(1-lk[:,None])+tg*lk[:,None]; dr/=np.linalg.norm(dr,axis=1,keepdims=True)+1e-6; q0=M.qm(yq,np.broadcast_to(k.rq[d],(fr,4))); cur=M.qr(yq,np.broadcast_to(SNOUT,(fr,3))); 
        fl=np.stack([cur[:,0],cur[:,1],0*cur[:,2]],1); f2=np.stack([dr[:,0],dr[:,1],0*dr[:,2]],1); r1=M.qmin(fl,f2+1e-4); r2=M.qmin(M.qr(r1,cur),dr); q1=M.qm(M.qm(r2,r1),q0); q=M.slerp(M.cont(Q_[:,d]),M.cont(q1)*np.where((M.cont(Q_[:,d])*M.cont(q1)*(on*(1-on)+1e-6)[:,None]).sum()<0,-1.,1.),on[:,None]); q=M.qn(M.gauss(M.cont(q),3.))
        rel=M.qm(M.qc(Q_[:,d]),Q_[:,mc]); rp=M.qr(M.qc(Q_[:,d]),P[:,mc]-P[:,d]); Q_[:,d]=q; P[:,d]=p; Q_[:,mc]=M.qm(q,rel); P[:,mc]=p+M.qr(q,rp); return Q_,P
    return e
def snout(K,t):
    j=int(np.clip((t-K.Tw[0])*60,0,len(K.Tw)-1)); d=K.sk.idx['dragon']; q=M.qm(K.Qw[j,d],M.qc(K.sk.rq[d])); v=M.qr(q,SNOUT); return K.Pw[j,d]+v*.62*K.scale+M.qr(q,np.array([.16,-.08,-.16]))*K.scale,v
def coil(S,K,t0,t1,n=30,dt=.022):
    """What it drags behind: a body of ember, scale after scale, back to the shoulder it left."""
    def f(SC,fr,TW):
        m=X.glow(SC,'ecaille',(.85,.05,.02),1.1,True); m2=X.glow(SC,'ecaille2',(1.,.30,.07),2.4,True); d=K.sk.idx['dragon']; at=lambda T:K.Pw[np.clip((np.asarray(T)-K.Tw[0])*60,0,len(K.Tw)-1).astype(int),d]
        for i in range(1,n):
            tl=np.maximum(TW-i*dt,t0); p=at(tl); v=at(tl+.03)-at(tl-.03); v=v/(np.linalg.norm(v,axis=1,keepdims=True)+1e-6); s=(.30-.20*(i/n))*K.scale*M.sm(t0+i*dt*.6,t0+i*dt*.6+.1,TW)*(1-M.sm(t1+.10,t1+.55,TW-0*i)); s=s*(np.linalg.norm(p-at(TW),axis=1)>.10); o=X.mesh(SC,'ecaille',X.box(-.5,.5,-.34,.34,-.36,.36)+X.box(-.16,.16,-.2,.2,.36,.62),m if i%4 else m2); o.rotation_mode='QUATERNION'; X.keys(o,'location',fr,p-v*0.); X.keys(o,'rotation_quaternion',fr,X.along(v)); X.keys(o,'scale',fr,np.repeat(np.maximum(s,1e-4)[:,None],3,1))
    S.fx.append(f)
    def late(S):
        g=S.g; T=np.linspace(t0,t1+.1,70)
        for t in T: j=int((t-K.Tw[0])*60); p=K.Pw[j,K.sk.idx['dragon']]; n_=5; S.sim.add(n_,t0=t+g.random(n_)*.02,life=.5+.7*g.random(n_),x=p[0]+g.normal(size=n_)*.2,y=p[1]+g.normal(size=n_)*.2,z=p[2]+g.normal(size=n_)*.2,vx=g.normal(size=n_)*.8,vy=g.normal(size=n_)*.8,vz=.4+g.random(n_),drag=1.,rise=.8,s0=.03,s1=.012,a=1.,kind=2,r=10.,g=2.6,b=.4)
    S.late.append(late); d=K.sk.idx['dragon']; S.lamp(lambda t:K.Pw[int(np.clip((t-K.Tw[0])*60,0,len(K.Tw)-1)),d]+np.array([-.7,-.5,.1]),lambda t:75*k01(t0,t0+.2,t)*(1+.3*wob(t,4,9)),(1.,.30,.10),.25)
def glare(S,K,t0,t1,E=500):
    """The fire that gathers between the teeth."""
    g=S.g
    def late(S):
        for t in np.linspace(t0,t1,int((t1-t0)*60)):
            p,v=snout(K,t); w=(t-t0)/(t1-t0); n=int(2+7*w); q=g.normal(size=(n,3)); q/=np.linalg.norm(q,axis=1,keepdims=True); r=.9+.8*g.random(n); S.sim.add(n,t0=t,life=.22+0*r,x=p[0]+q[:,0]*r,y=p[1]+q[:,1]*r,z=p[2]+q[:,2]*r,vx=-q[:,0]*r*4.2,vy=-q[:,1]*r*4.2,vz=-q[:,2]*r*4.2,drag=.1,rise=0.,s0=.03,s1=.02,a=1.,kind=2,r=11.,g=3.4,b=.6)
            m=max(1,int(3*w)); q=g.normal(size=(m,3)); S.sim.add(m,t0=t,life=.16+.10*g.random(m),x=p[0]+q[:,0]*.10,y=p[1]+q[:,1]*.10,z=p[2]+q[:,2]*.08,vx=v[0]*.8,vy=v[1]*.8,vz=v[2]*.8+.6,drag=1.,rise=1.5,s0=.12+.18*w,s1=.30*w+.08,heat=1.,a=.8,kind=0)
    S.late.append(late); S.lamp(lambda t:snout(K,t)[0]+snout(K,t)[1]*.35,lambda t:E*k01(t0,t1,t)**2*(1+.3*wob(t,6,12))*(1-k01(t1+.1,t1+.3,t)),(1.,.42,.12),.35)
def p39(S):
    """The dragon wakes on his shoulder, goes down his chest and closes on his hand."""
    y0=10.; f=front(y0)-4; flat(S,f-20,f+14,-6,28); clear(S,f-60,f-14,-30,50); keep=lambda x,y:math.hypot(x-f,y-y0)<6 or x<f-4; ruin(S,keep,10,.5,20,(-10,30,-14,40)); zone(S,(-12,20,0,26,1,10),420); z=L0(S,f,y0); t0,t1=.95,2.85; K=chief(S,(f,y0),C([(-2,-98),(1.,-98),(3.,-92),(9,-92)])); K.do(-3,'garde',0,.8,loop=True,hold=True,fade=.01); K.do(.55,'gueule',.15,.86,5.,fade=.5,out=.5); K.edits.append(serpent(t0,t1,lambda t:np.array([f-16.,y0-1.5,z+1.6]))); coil(S,K,t0,t1); glare(S,K,3.55,4.9,230)
    A.block(S,LK,f+7,y0-9,6,13,1.6,1.5,-90,seed=41); [__import__('etendard').plant(S,'chef',f+6.,y0+s,-90,6.2,1.6,seed=s) for s in(-7,7,-13,13)]; S.flagfree=4.
    g=S.g; n=150; S.sim.add(n,t0=-2+g.random(n)*(S.T+2),life=2.6,x=f-4+7*g.random(n),y=y0-4+8*g.random(n),z=z+1.6+4*g.random(n),vx=-.3+g.normal(size=n)*.3,vy=g.normal(size=n)*.3,vz=.5,drag=.3,rise=.3,s0=.016,s1=.012,a=1.,kind=2,r=8.,g=2.2,b=.3)
    S.lamp(lambda t:np.array([f-3.6,y0-3.4,z+5.0]),lambda t:330,(1.,.55,.34),.8); S.lamp(lambda t:np.array([f+4,y0+3.4,z+6.]),lambda t:3000*(1+.2*wob(t,2,6)),(1.,.30,.08),1.); S.dark=lambda t:.72
    S.cam=C([(0,f-3.6,y0-3.4,z+4.9),(.95,f-3.9,y0-3.3,z+4.7),(2.0,f-5.6,y0-2.2,z+3.9),(2.9,f-6.2,y0-2.9,z+3.6),(4.9,f-6.6,y0-3.6,z+3.3)]); S.to=C([(0,f+.0,y0-.55,z+4.6),(.95,f-.1,y0-.5,z+4.35),(2.0,f-.4,y0-.1,z+3.6),(2.9,f-1.0,y0-.45,z+3.5),(4.9,f-1.2,y0-.45,z+3.65)]); S.fov=lambda t:47-3*k01(0,4.5,t); S.shake=lambda t:.05+.18*k01(3.6,4.8,t); S.focus=(lambda t:float(np.linalg.norm(np.array(S.cam(t))-np.array(S.to(t)))),2.2)
def ranks(S,f,y0,w=None,x1=-9.,seed=42):
    """The last formation of the Vale before him: shields, spears, bows, mages, golems."""
    kw=dict(burnt=w); A.block(S,['rempart_jade','rempart_ivoire','rempart'],f+x1-2.6,y0-9,2,16,1.3,1.22,90,('held','parade',.26,-.6,9.),seed=seed,**kw); A.block(S,['lancier_jade','lancier_ivoire','lancier'],f+x1-8.6,y0-9.3,4,15,1.45,1.32,90,seed=seed+1,**kw); A.block(S,['archer_jade','archer_ivoire','archer'],f+x1-14.6,y0-9.4,4,13,1.5,1.5,90,('loop','archerie'),seed=seed+2,**kw); A.block(S,['prismiste_jade','prismiste_ivoire','prismiste'],f+x1-17.,y0-9,1,9,1.,2.2,90,('loop','eclats'),seed=seed+3,**kw); A.block(S,'golem_de_selenite',f+x1-11.6,y0-14,1,2,1.,29.,90,seed=seed+4,scale=1.35)
def p40(S):
    """He chooses."""
    y0=10.; f=front(y0)-4; flat(S,f-34,f+14,-12,34); clear(S,f-70,f-36,-30,50); clear(S,f-36,f,-30,40); keep=lambda x,y:x<f+5; ruin(S,keep,11,.45,14,(6,34,-20,46)); zone(S,(-34,8,-6,30,0,9),380); z=L0(S,f,y0); tg=C([(-2,f-14,y0-8,z+1.7),(.35,f-14,y0-8,z+1.7),(1.5,f-14,y0+4.5,z+1.7),(2.1,f-13.5,y0-1,z+1.6),(9,f-13.5,y0-1,z+1.6)]); K=chief(S,(f,y0),lambda T:-90-.55*np.degrees(np.arctan2(tg(np.asarray(T))[:,1]-y0,14.)),3); K.do(-6,'gueule',2.6,.12,20.,fade=.01,hold=True); K.L=[(-6,'gueule',3.0,.10,99.,.01,.1,False,False,True,1.)]; K.edits.append(serpent(-9.,-8.,lambda t:tg(np.array([t]))[0])); glare(S,K,.9,2.8,420); ranks(S,f,y0)
    for i in range(5): S.beings.append(back(S,('rempart_jade','lancier_ivoire','lancier_jade')[i%3],(f-9.4-.4*(i%2),y0-3+i*1.5),(f-11.,y0-3+i*1.5),.9+.12*i,1.2,90,seed=i)) if False else None
    S.lamp(lambda t:np.array([f+.6,y0-3.8,z+5.6]),lambda t:620,(1.,.55,.36),.8); S.lamp(lambda t:np.array([f-3.2,y0-3.,z+2.6]),lambda t:240,(1.,.30,.12),.6); S.dark=lambda t:.78; S.cam=C([(0,f+1.6,y0-2.9,z+4.75),(2.8,f+.6,y0-2.7,z+4.45)]); S.to=C([(0,f-12,y0-1.2,z+1.7),(1.4,f-12,y0+1.2,z+1.7),(2.8,f-12,y0-.6,z+1.9)]); S.fov=lambda t:44-5*k01(0,2.8,t); S.shake=lambda t:.06+.2*k01(1.4,2.8,t); S.focus=(lambda t:3.4+11.*k01(.25,.95,t)-10.7*k01(1.75,2.25,t),2.)
def flames(S,K,tg,t0,t1,f,y0,z,rate=2600,R=(4.,30.)):
    """The hand breathes: the stream, the land that burns under it, those it carries away."""
    P0=np.array([f-2.,y0]); path=[]
    for t in np.linspace(t0,t1,int((t1-t0)*44)):
        a=tg(np.array([t]))[0][:2]-P0; a/=np.linalg.norm(a)
        for r in np.arange(R[0],R[1],2.1): path.append((t+r/52.,P0[0]+a[0]*r,P0[1]+a[1]*r,1.1+.085*r))
    s2=S.scorch(path,1.1); w=Burnt(s2,tuple(P0)); S.blaze(s2,S.T,.62,hold=3.4)
    def late(S):
        def mouth(t): p,v=snout(K,t); a=tg(np.array([t]))[0]-p; a/=np.linalg.norm(a); return p+a*.25,a
        S.breath(mouth,t0,t1,rate=rate,speed=66,size=(.30,3.6),life=.66,spread=.075); S.breath(mouth,t0,t1,rate=int(rate*.35),speed=74,size=(.18,1.5),life=.5,spread=.03,smoke=False)
        for u,r in ((.18,3.),(.5,10.),(.85,18.)): S.lamp(lambda t,r=r:np.array([*(P0+(tg(np.array([np.clip(t,t0,t1)]))[0][:2]-P0)/np.linalg.norm(tg(np.array([np.clip(t,t0,t1)]))[0][:2]-P0)*r),z+2.6]),lambda t,r=r:(5000+900*r)*k01(t0+r/60,t0+r/60+.12,t)*(1-k01(t1+r/60,t1+r/60+.25,t))*(1+.25*wob(t,r,9)),(1.,.42,.10),2.)
    S.late.append(late); return w
def p41(S):
    """The hand opens its jaws."""
    y0=10.; f=front(y0)-4; flat(S,f-34,f+14,-12,34); clear(S,f-70,f-30,-30,50); keep=lambda x,y:x<f+5 or y<y0; ruin(S,keep,11,.45,14,(6,34,-20,46)); zone(S,(-34,10,-8,34,0,12),600); z=L0(S,f,y0); t0,t1=.55,3.7; tg=C([(-2,f-14,y0+9,z+1.4),(t0,f-14,y0+9.,z+1.4),(1.5,f-14,y0+4.,z+1.5),(2.6,f-14,y0-3.,z+1.5),(t1,f-13,y0-9.5,z+1.5),(9,f-13,y0-10,z+1.5)]); K=chief(S,(f,y0),lambda T:-90-.60*np.degrees(np.arctan2(tg(np.asarray(T))[:,1]-y0,14.)),3); K.L=[(-6,'gueule',3.0,.10,99.,.01,.1,False,False,True,1.)]; K.edits.append(serpent(-9.,-8.,lambda t:tg(np.array([t]))[0])); w=flames(S,K,tg,t0,t1,f,y0,z); glare(S,K,-.2,t0,300); ranks(S,f,y0,w); A.block(S,LK,f+7,y0-6,6,16,1.6,1.5,-90,seed=45)
    S.lamp(lambda t:np.array([f-1.6,y0-4.6,z+4.6]),lambda t:420,(1.,.55,.32),1.); S.dark=lambda t:.80; S.cam=C([(0,f-5.2,y0-9.4,z+3.1),(1.2,f-6.4,y0-10.6,z+3.0),(2.6,f-8.8,y0-13.2,z+3.4),(4.4,f-10.5,y0-16.8,z+4.6)]); S.to=C([(0,f-1.4,y0,z+3.6),(1.2,f-3.4,y0,z+3.2),(2.6,f-6.4,y0,z+2.6),(4.4,f-7.5,y0,z+2.6)]); S.fov=lambda t:56+4*k01(.5,1.2,t); S.shake=lambda t:.10+.75*k01(t0,t0+.15,t)*(1-.7*k01(t1,t1+.5,t))
def p42(S):
    """From above: one man, and a field of fire."""
    y0=10.; f=front(y0)-4; flat(S,f-40,f+14,-18,40); clear(S,f-80,f-20,-40,60); keep=lambda x,y:x<f+5; ruin(S,keep,11,.45,14,(6,34,-20,46)); zone(S,(-40,10,-18,40,0,18),600); z=L0(S,f,y0); t0,t1=.15,3.0; tg=C([(-2,f-14,y0-10,z+.9),(t0,f-14,y0-10,z+.9),(1.5,f-15,y0-1,z+.9),(t1,f-14,y0+11.,z+.9),(9,f-14,y0+11,z+.9)]); K=chief(S,(f,y0),lambda T:-90-.60*np.degrees(np.arctan2(tg(np.asarray(T))[:,1]-y0,14.)),3); K.L=[(-6,'gueule',3.0,.10,99.,.01,.1,False,False,True,1.)]; K.edits.append(serpent(-9.,-8.,lambda t:tg(np.array([t]))[0])); w=flames(S,K,tg,t0,t1,f,y0,z,2600,(4.,33.)); ranks(S,f,y0,w,-9.,60); A.mob(S,VK+['archer','archer_jade','prismiste_ivoire'],90,(f-34,f-12,y0-20,y0+22),(-1,-.1),4.2,42,w)
    A.block(S,LK,f+7,y0-15,7,22,1.6,1.5,-90,seed=46); A.block(S,'titan_de_korvath',f+21,y0-12,1,4,1.,9.,-90,seed=47,scale=1.35); S.dark=lambda t:.82; S.cam=C([(0,f+5.,y0-20,z+17.),(3.6,f-3.,y0-25,z+22.)]); S.to=C([(0,f-9,y0-1,z+0),(3.6,f-13,y0+1.5,z+0)]); S.fov=lambda t:58.; S.shake=lambda t:.18+.25*k01(.2,.6,t)
# ---------------------------------------------------------------------------- those who are left
def p43(S):
    Q.p26(S); f=front(6); X0=f-10; A.mob(S,VK+['archer','archer_ivoire','prismiste','eclaireuse_ivoire','soigneuse_ivoire'],110,(X0-4,X0+26,8.,46),(-1,0),2.8,43); [S.beings.append(Being('golem_de_selenite',lambda T,x=x,y=y:np.stack([x-2.2*(np.asarray(T)+.7),np.full(len(T),y)],1),-90,1.3,seed=int(y))) for x,y in ((X0+9,14.),(X0+20,24.),(X0+4,31.))]; A.block(S,LK,f+14,-6,5,26,1.7,1.7,-90,seed=48)
def p44(S):
    Q.p27(S); y0=8.; f=front(y0)-11; A.block(S,LK,f+10.4,y0-8.6,7,22,1.6,1.6,-90,seed=49); A.block(S,'titan_de_korvath',f+23,y0-6,1,5,1.,8.,-90,seed=50,scale=1.35); [__import__('etendard').plant(S,'chef' if i%2 else 'korvath',f+12.,y0-6+i*6,-90,6.,1.6,seed=i) for i in range(6)]; A.mob(S,VK+['archer'],40,(f-22,f-6,y0+4,y0+24),(-1,0),2.8,44)
def p45(S):
    Q.p28(S); y0=16.; f=front(y0); A.block(S,LK,f+13,y0-34,9,44,1.75,1.6,-90,seed=51,skip=lambda x,y:abs(y-y0)<9 and x>f+9); A.block(S,'titan_de_korvath',f+19,y0-30,1,8,1.,8.5,-90,seed=52,scale=1.4,skip=lambda x,y:abs(y-y0)<11); A.block(S,'graveur_des_sceaux',f+11.6,y0-30,1,16,1.,4.,-90,seed=53); [__import__('etendard').plant(S,('chef','korvath','ysmera')[i%3],f+12.4,y0-30+i*5.,-90,7.,1.9,seed=i) for i in range(13) if abs(-30+i*5.)>7]; cx=f-31; A.mob(S,VK+['archer','archer_ivoire','prismiste','soigneuse'],90,(cx+4,cx+26,y0-26,y0+26),(-1,0),2.5,45)
